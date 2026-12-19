package com.deckcore.emu

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.Settings
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ScrollView
import android.widget.TextView
import android.graphics.Color
import android.graphics.Typeface
import java.io.BufferedReader
import java.io.File
import java.io.InputStreamReader
import kotlin.concurrent.thread

class DeckCoreEngineActivity : Activity() {

    private lateinit var logView: TextView
    private lateinit var scrollView: ScrollView
    @Volatile private var gameProcess: Process? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        val root = FrameLayout(this).apply {
            setBackgroundColor(Color.BLACK)
        }

        val surfaceView = SurfaceView(this).apply {
            holder.addCallback(object : SurfaceHolder.Callback {
                override fun surfaceCreated(holder: SurfaceHolder) {}
                override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {}
                override fun surfaceDestroyed(holder: SurfaceHolder) {}
            })
        }
        root.addView(surfaceView)

        scrollView = ScrollView(this).apply {
            setPadding(48, 36, 48, 36)
        }
        logView = TextView(this).apply {
            setTextColor(Color.parseColor("#E6F1FF"))
            textSize = 13f
            typeface = Typeface.MONOSPACE
        }
        scrollView.addView(logView)
        root.addView(scrollView)
        setContentView(root)

        val exePath = intent.getStringExtra("EXE_PATH") ?: "/storage/emulated/0/Games/RDR2/RDR2.exe"
        val gameTitle = intent.getStringExtra("GAME_TITLE") ?: "Red Dead Redemption 2"

        appendLog("=== DeckCore Native Engine (:engine isolated process) ===")
        appendLog("Инициализация: $gameTitle")
        appendLog("Цель: $exePath")

        if (!hasAllFilesAccess()) {
            appendLog("[!] Запрос разрешения MANAGE_EXTERNAL_STORAGE...")
            requestAllFilesAccess()
            return
        }

        launchIsolatedRuntime(exePath)
    }

    private fun hasAllFilesAccess(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else true
    }

    private fun requestAllFilesAccess() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching {
                val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION).apply {
                    data = Uri.parse("package:$packageName")
                }
                startActivity(intent)
            }
        }
    }

    private fun launchIsolatedRuntime(exePath: String) {
        thread(name = "DeckCore-Box64-Runner") {
            try {
                val exeFile = File(exePath)
                if (!exeFile.exists()) {
                    appendLog("[ОШИБКА] Исполняемый файл не найден: $exePath")
                    return@thread
                }

                val rootfsDir = File(filesDir, "rootfs").apply { mkdirs() }
                val tmpDir = File(rootfsDir, "tmp").apply { mkdirs() }
                val winePrefix = File(rootfsDir, "wineprefix").apply { mkdirs() }
                val nativeLibDir = applicationInfo.nativeLibraryDir

                val box64Bin = resolveBinary(nativeLibDir, rootfsDir, "libbox64.so", "bin/box64")
                val wineBin = resolveBinary(nativeLibDir, rootfsDir, "libwine.so", "bin/wine64")

                if (box64Bin == null || wineBin == null) {
                    appendLog("[СТАТУС] Ожидание пакета ядра ARM64 (Box64 + Wine + Vortek)...")
                    appendLog("nativeLibraryDir: $nativeLibDir")
                    appendLog("Следующий шаг: подключить авто-упаковку ядра в build.yml.")
                    return@thread
                }

                val args = mutableListOf(box64Bin.absolutePath, wineBin.absolutePath, exeFile.absolutePath)
                if (exeFile.name.equals("RDR2.exe", ignoreCase = true)) {
                    args.addAll(listOf("-vulkan", "-ignorepipelinecache", "-useMinimumSettings", "-fullscreen"))
                }

                val pb = ProcessBuilder(args).apply {
                    directory(exeFile.parentFile)
                    redirectErrorStream(true)
                    environment().apply {
                        put("HOME", rootfsDir.absolutePath)
                        put("TMPDIR", tmpDir.absolutePath)
                        put("WINEPREFIX", winePrefix.absolutePath)
                        put("WINEDEBUG", "-all")
                        put("BOX64_PATH", "${rootfsDir.absolutePath}/bin")
                        put("BOX64_LD_LIBRARY_PATH", "${rootfsDir.absolutePath}/lib/x86_64-linux-gnu:${nativeLibDir}")
                        put("BOX64_DYNAREC_BIGBLOCK", "1")
                        put("BOX64_DYNAREC_SAFEFLAGS", "1")
                        put("BOX64_DYNAREC_STRONGMEM", "1")
                        put("BOX64_DYNAREC_FASTROUND", "1")
                        put("DXVK_FRAME_RATE", "30")
                        put("DXVK_STATE_CACHE_PATH", tmpDir.absolutePath)
                        put("VKD3D_CONFIG", "no_upload_hvv")
                        put("MESA_VK_WSI_PRESENT_MODE", "mailbox")
                    }
                }

                appendLog("[OK] Запуск в термопрофиле 30 FPS (Dimensity 8400 Ultra / Mali-G720)...")
                val proc = pb.start()
                gameProcess = proc

                BufferedReader(InputStreamReader(proc.inputStream)).use { reader ->
                    var line: String?
                    while (reader.readLine().also { line = it } != null) {
                        appendLog(line ?: "")
                    }
                }
                val code = proc.waitFor()
                appendLog("[EXIT] Процесс завершён с кодом: $code")
            } catch (e: Exception) {
                appendLog("[FATAL] ${e.message}")
            }
        }
    }

    private fun resolveBinary(nativeLibDir: String, rootfsDir: File, soName: String, relPath: String): File? {
        val fromJni = File(nativeLibDir, soName)
        if (fromJni.exists()) return fromJni
        val fromRootfs = File(rootfsDir, relPath)
        if (fromRootfs.exists()) {
            fromRootfs.setExecutable(true)
            return fromRootfs
        }
        return null
    }

    private fun appendLog(msg: String) {
        runOnUiThread {
            logView.append("$msg
")
            scrollView.post { scrollView.fullScroll(ScrollView.FOCUS_DOWN) }
        }
    }

    override fun onDestroy() {
        gameProcess?.destroyForcibly()
        super.onDestroy()
    }
}
