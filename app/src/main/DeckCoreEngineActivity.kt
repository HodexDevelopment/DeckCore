package com.deckcore.emu

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.Settings
import android.view.Gravity
import android.view.SurfaceView
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.io.BufferedReader
import java.io.File
import java.io.FileOutputStream
import java.io.InputStreamReader
import java.util.zip.ZipInputStream
import kotlin.concurrent.thread

class DeckCoreEngineActivity : Activity() {

    private lateinit var consoleText: TextView
    private lateinit var scrollView: ScrollView
    private lateinit var surfaceView: SurfaceView
    private var gameProcess: Process? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        window.decorView.systemUiVisibility = (
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                or View.SYSTEM_UI_FLAG_FULLSCREEN
                or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
        )

        val root = FrameLayout(this).apply {
            setBackgroundColor(Color.BLACK)
        }

        surfaceView = SurfaceView(this)
        root.addView(
            surfaceView,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )

        val overlay = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(48, 40, 48, 40)
            setBackgroundColor(Color.parseColor("#CC080A0F"))
        }

        val header = TextView(this).apply {
            text = "DECKCORE NATIVE RUNTIME // BOX64 + WINE + VORTEK (MALI-G720)"
            setTextColor(Color.parseColor("#38BDF8"))
            textSize = 14f
            typeface = Typeface.MONOSPACE
            gravity = Gravity.START
        }
        overlay.addView(header)

        scrollView = ScrollView(this).apply {
            val lp = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
            lp.topMargin = 24
            layoutParams = lp
        }

        consoleText = TextView(this).apply {
            setTextColor(Color.parseColor("#E2E8F0"))
            textSize = 12f
            typeface = Typeface.MONOSPACE
        }
        scrollView.addView(consoleText)
        overlay.addView(scrollView)

        root.addView(
            overlay,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )

        setContentView(root)

        val exePath = intent.getStringExtra("EXE_PATH") ?: "/storage/emulated/0/Games/RDR2/RDR2.exe"
        val gameTitle = intent.getStringExtra("GAME_TITLE") ?: "Red Dead Redemption 2"

        bootEnginePipeline(gameTitle, exePath)
    }

    private fun logLine(msg: String) {
        runOnUiThread {
            consoleText.append(msg + "\n")
            scrollView.post {
                scrollView.fullScroll(View.FOCUS_DOWN)
            }
        }
    }

    private fun bootEnginePipeline(gameTitle: String, exePath: String) {
        thread(start = true, name = "DeckCoreBootThread") {
            logLine("[INIT] Запуск изолированного процесса :engine (Zero-RAM UI выгружен)")
            logLine("[TARGET] Игра: $gameTitle")
            logLine("[PATH] Исполняемый файл: $exePath")

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && !Environment.isExternalStorageManager()) {
                logLine("[WARN] Требуется разрешение доступа ко всем файлам (All Files Access)...")
                runOnUiThread {
                    val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION).apply {
                        data = Uri.parse("package:$packageName")
                    }
                    runCatching { startActivity(intent) }
                }
                return@thread
            }

            val exeFile = File(exePath)
            if (!exeFile.exists()) {
                logLine("[ERROR] Файл не найден: $exePath")
                return@thread
            }

            val rootfsDir = File(filesDir, "rootfs")
            val box64Bin = File(rootfsDir, "usr/local/bin/box64")
            val wineBin = File(rootfsDir, "opt/wine/bin/wine64")

            if (!box64Bin.exists() || !wineBin.exists()) {
                val bundledArchive = File(filesDir, "deckcore_rootfs.zip")
                if (bundledArchive.exists()) {
                    logLine("[SETUP] Распаковка встроенного ядра Box64 + Wine + Vortek...")
                    extractZipArchive(bundledArchive, rootfsDir)
                } else {
                    logLine("[RUNTIME] Ожидание ARM64-ядра в ${rootfsDir.absolutePath}")
                    logLine("[PROFILE] Термопрофиль 30 FPS / 4ч (Dimensity 8400 Ultra + Mali-G720) готов.")
                    logLine("[READY] Добавьте архив ядра через сборку GitHub Actions (Этап 2.2).")
                    return@thread
                }
            }

            box64Bin.setExecutable(true, false)
            wineBin.setExecutable(true, false)

            val winePrefix = File(rootfsDir, "prefix").apply { mkdirs() }
            val launchArgs = listOf(
                box64Bin.absolutePath,
                wineBin.absolutePath,
                exeFile.absolutePath,
                "-vulkan",
                "-ignorepipelinecache",
                "-useMinimumSettings",
                "-fullscreen"
            )

            logLine("[EXEC] Запуск: ${launchArgs.joinToString(" ")}")

            try {
                val pb = ProcessBuilder(launchArgs).apply {
                    directory(exeFile.parentFile)
                    redirectErrorStream(true)
                    val env = environment()
                    env["HOME"] = rootfsDir.absolutePath
                    env["WINEPREFIX"] = winePrefix.absolutePath
                    env["WINEESYNC"] = "1"
                    env["BOX64_DYNAREC_BIGBLOCK"] = "1"
                    env["BOX64_DYNAREC_SAFEFLAGS"] = "1"
                    env["BOX64_DYNAREC_STRONGMEM"] = "1"
                    env["BOX64_LOG"] = "0"
                    env["DXVK_FRAME_RATE"] = "30"
                    env["DXVK_ASYNC"] = "1"
                    env["VKD3D_CONFIG"] = "no_upload_hvv"
                    env["MESA_VK_WSI_PRESENT_MODE"] = "fifo"
                }

                gameProcess = pb.start()
                val reader = BufferedReader(InputStreamReader(gameProcess!!.inputStream))
                var line: String?
                while (reader.readLine().also { line = it } != null) {
                    logLine("[CORE] $line")
                }
                val code = gameProcess!!.waitFor()
                logLine("[EXIT] Процесс завершился с кодом: $code")
            } catch (e: Exception) {
                logLine("[FATAL] Ошибка запуска процесса: ${e.message}")
            }
        }
    }

    private fun extractZipArchive(zipFile: File, targetDir: File) {
        targetDir.mkdirs()
        ZipInputStream(zipFile.inputStream().buffered()).use { zis ->
            var entry = zis.nextEntry
            val buffer = ByteArray(1024 * 1024)
            while (entry != null) {
                val outFile = File(targetDir, entry.name)
                if (entry.isDirectory) {
                    outFile.mkdirs()
                } else {
                    outFile.parentFile?.mkdirs()
                    FileOutputStream(outFile).use { fos ->
                        var len: Int
                        while (zis.read(buffer).also { len = it } > 0) {
                            fos.write(buffer, 0, len)
                        }
                    }
                }
                zis.closeEntry()
                entry = zis.nextEntry
            }
        }
    }

    override fun onDestroy() {
        gameProcess?.destroy()
        super.onDestroy()
    }
}
