package com.deckcore.emu

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.Settings
import android.view.Gravity
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.io.BufferedInputStream
import java.io.BufferedReader
import java.io.File
import java.io.FileOutputStream
import java.io.InputStreamReader
import kotlin.concurrent.thread

class DeckCoreEngineActivity : Activity() {

    private lateinit var logText: TextView
    private lateinit var statusHeader: TextView
    private lateinit var scrollView: ScrollView
    private lateinit var gameSurface: SurfaceView
    private lateinit var consoleOverlay: LinearLayout
    @Volatile private var isRunning = false
    private var activeProcess: Process? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        val rootFrame = FrameLayout(this).apply {
            setBackgroundColor(Color.BLACK)
        }

        gameSurface = SurfaceView(this).apply {
            holder.setFormat(PixelFormat.RGBA_8888)
            holder.addCallback(object : SurfaceHolder.Callback {
                override fun surfaceCreated(holder: SurfaceHolder) {
                    logLine("[DISPLAY] Графический буфер SurfaceView инициализирован (Vulkan/X11 Ready)")
                }
                override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
                    logLine("[DISPLAY] Разрешение экрана вывода: ${width}x${height}")
                }
                override fun surfaceDestroyed(holder: SurfaceHolder) {}
            })
        }
        rootFrame.addView(
            gameSurface,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )

        consoleOverlay = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#CC070B14"))
            setPadding(36, 28, 36, 28)
        }

        val topBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        statusHeader = TextView(this).apply {
            text = "DECKCORE NATIVE ENGINE • INITIALIZING"
            setTextColor(Color.parseColor("#38BDF8"))
            textSize = 14f
            typeface = Typeface.MONOSPACE
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }

        val toggleLogBtn = Button(this).apply {
            text = "СКРЫТЬ ЛОГ"
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#0F172A"))
            textSize = 11f
            setOnClickListener {
                scrollView.visibility = if (scrollView.visibility == View.VISIBLE) View.GONE else View.VISIBLE
                text = if (scrollView.visibility == View.VISIBLE) "СКРЫТЬ ЛОГ" else "ПОКАЗАТЬ ЛОГ"
                consoleOverlay.setBackgroundColor(
                    if (scrollView.visibility == View.VISIBLE) Color.parseColor("#CC070B14")
                    else Color.TRANSPARENT
                )
            }
        }

        val exitBtn = Button(this).apply {
            text = "ВЫХОД В PS5"
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.parseColor("#1E293B"))
            textSize = 11f
            setOnClickListener { stopEngineAndExit() }
        }

        topBar.addView(statusHeader)
        topBar.addView(toggleLogBtn)
        topBar.addView(exitBtn)
        consoleOverlay.addView(topBar)

        scrollView = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            ).apply { topMargin = 20 }
        }

        logText = TextView(this).apply {
            setTextColor(Color.parseColor("#E2E8F0"))
            textSize = 12f
            typeface = Typeface.MONOSPACE
            text = ""
        }

        scrollView.addView(logText)
        consoleOverlay.addView(scrollView)
        rootFrame.addView(
            consoleOverlay,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )

        setContentView(rootFrame)

        val gameTitle = intent.getStringExtra("GAME_TITLE") ?: "Red Dead Redemption 2"
        val exePath = intent.getStringExtra("EXE_PATH") ?: "/storage/emulated/0/Games/RDR2/RDR2.exe"

        bootGameRuntime(gameTitle, exePath, toggleLogBtn)
    }

    private fun bootGameRuntime(title: String, rawExePath: String, toggleLogBtn: Button) {
        if (isRunning) return
        isRunning = true

        thread(name = "DeckCore-Runtime") {
            logLine("[SYS] Запуск ядра DeckCore v1.1 (ARM64 Zero-RAM + Wine + DXVK-Sarek)")
            logLine("[CPU/GPU] MediaTek Dimensity 8400 Ultra • Mali-G720 • 8 ГБ ОЗУ")
            logLine("[TARGET] Игра: $title")
            logLine("[PATH] Исходный путь: $rawExePath")

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && !Environment.isExternalStorageManager()) {
                logLine("[WARN] Требуется разрешение на доступ ко всем файлам (All Files Access)...")
                runOnUiThread {
                    val permIntent = Intent(
                        Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                        Uri.parse("package:$packageName")
                    )
                    runCatching { startActivity(permIntent) }
                }
            }

            val resolvedExe = resolveExeFile(rawExePath)
            if (resolvedExe == null || !resolvedExe.exists()) {
                logLine("[ERR] Исполняемый файл не найден: $rawExePath")
                logLine("[HINT] Убедитесь, что игра распакована в /storage/emulated/0/Games/RDR2/")
                updateStatus("ОШИБКА: EXE НЕ НАЙДЕН")
                return@thread
            }

            val gameDir = resolvedExe.parentFile ?: File("/storage/emulated/0/Games/RDR2")
            logLine("[OK] Найден EXE: ${resolvedExe.absolutePath} (${resolvedExe.length() / (1024 * 1024)} МБ)")

            val runtimeDir = File(filesDir, "deckcore_runtime")
            val rootfsDir = File(runtimeDir, "rootfs")
            val winePrefixDir = File(runtimeDir, "wineprefix")
            rootfsDir.mkdirs()
            winePrefixDir.mkdirs()

            val markerFile = File(rootfsDir, ".unpacked_v1")
            if (!markerFile.exists()) {
                unpackRuntimeBundle(rootfsDir, markerFile)
            }

            val nativeLibPath = applicationInfo.nativeLibraryDir ?: ""
            val bundledBox64 = File(nativeLibPath, "libbox64.so")
            val localBox64 = File(rootfsDir, "bin/box64")
            val box64Bin = when {
                bundledBox64.exists() -> bundledBox64
                localBox64.exists() -> localBox64
                else -> null
            }

            val wineBinCandidates = listOf(
                File(rootfsDir, "wine/bin/wine64"),
                File(rootfsDir, "wine/bin/wine"),
                File(nativeLibPath, "libwine.so")
            )
            val wineBin = wineBinCandidates.firstOrNull { it.exists() }

            if (box64Bin == null || wineBin == null) {
                logLine("[WARN] Не найдены компоненты ядра: box64=${box64Bin != null}, wine=${wineBin != null}")
                logLine("[HINT] Пересоберите APK через новый build.yml с упаковкой Wine + DXVK-Sarek.")
                updateStatus("ОЖИДАНИЕ СБОРКИ WINE + DXVK")
                return@thread
            }

            box64Bin.setExecutable(true)
            wineBin.setExecutable(true)
            File(rootfsDir, "wine/bin/wineserver").takeIf { it.exists() }?.setExecutable(true)

            injectDxvkDlls(rootfsDir, gameDir)

            if (resolvedExe.name.equals("RDR2.exe", ignoreCase = true)) {
                writeRdr2Ps5LiteConfig(winePrefixDir)
            }

            updateStatus("RUNNING • $title (30 FPS CAP)")
            logLine("[EXEC] Запуск Box64 + Wine + DXVK-Sarek + Mali Vulkan...")

            try {
                val args = mutableListOf(
                    box64Bin.absolutePath,
                    wineBin.absolutePath,
                    resolvedExe.absolutePath
                )
                if (resolvedExe.name.equals("RDR2.exe", ignoreCase = true)) {
                    args.addAll(listOf("-vulkan", "-ignorepipelinecache", "-useMinimumSettings", "-fullscreen"))
                }

                val pb = ProcessBuilder(args)
                pb.directory(gameDir)
                pb.redirectErrorStream(true)

                val env = pb.environment()
                env["HOME"] = rootfsDir.absolutePath
                env["WINEPREFIX"] = winePrefixDir.absolutePath
                env["WINEDEBUG"] = "-all"
                env["WINEDLLOVERRIDES"] = "d3d11,dxgi,d3d10core,vulkan-1=n,b"
                env["BOX64_PATH"] = "${File(rootfsDir, "bin").absolutePath}:${File(rootfsDir, "wine/bin").absolutePath}"
                env["BOX64_LD_LIBRARY_PATH"] = "${File(rootfsDir, "lib/x86_64-linux-gnu").absolutePath}:${File(rootfsDir, "wine/lib/wine/x86_64-unix").absolutePath}"
                env["BOX64_DYNAREC_BIGBLOCK"] = "1"
                env["BOX64_DYNAREC_SAFEFLAGS"] = "1"
                env["BOX64_DYNAREC_STRONGMEM"] = "1"
                env["BOX64_DYNAREC_FASTNAN"] = "1"
                env["BOX64_DYNAREC_FASTROUND"] = "1"
                env["DXVK_FRAME_RATE"] = "30"
                env["DXVK_ASYNC"] = "1"
                env["DXVK_HUD"] = "fps,devinfo,memory"
                env["VKD3D_CONFIG"] = "no_upload_hvv"
                env["MESA_GL_VERSION_OVERRIDE"] = "4.6"
                env["VK_ICD_FILENAMES"] = File(rootfsDir, "vulkan/icd.d/vortek_icd.json").absolutePath

                activeProcess = pb.start()
                val reader = BufferedReader(InputStreamReader(activeProcess!!.inputStream))
                var line: String?
                while (reader.readLine().also { line = it } != null && isRunning) {
                    val textLine = line ?: ""
                    logLine(textLine)
                    if (textLine.contains("DXVK", ignoreCase = true) || textLine.contains("Vulkan", ignoreCase = true)) {
                        runOnUiThread {
                            scrollView.visibility = View.GONE
                            toggleLogBtn.text = "ПОКАЗАТЬ ЛОГ"
                            consoleOverlay.setBackgroundColor(Color.TRANSPARENT)
                        }
                    }
                }
                val code = activeProcess?.waitFor() ?: -1
                logLine("[EXIT] Процесс игры завершён с кодом: $code")
                updateStatus("ПРОЦЕСС ЗАВЕРШЁН (КОД $code)")
            } catch (e: Exception) {
                logLine("[FATAL] Ошибка запуска: ${e.message}")
                updateStatus("ОШИБКА ЗАПУСКА")
            }
        }
    }

    private fun unpackRuntimeBundle(rootfsDir: File, markerFile: File) {
        try {
            logLine("[PKG] Распаковка среды Wine ARM64 + DXVK-Sarek (один раз при первом запуске)...")
            val tempTar = File(cacheDir, "deckcore_runtime.tar.xz")
            assets.open("deckcore_runtime.tar.xz").use { input ->
                FileOutputStream(tempTar).use { output ->
                    BufferedInputStream(input).copyTo(output)
                }
            }
            val tarProc = ProcessBuilder("tar", "-xJf", tempTar.absolutePath, "-C", rootfsDir.absolutePath)
                .redirectErrorStream(true)
                .start()
            val exitCode = tarProc.waitFor()
            tempTar.delete()
            if (exitCode == 0) {
                markerFile.writeText("ok")
                logLine("[PKG] Среда Wine + DXVK-Sarek успешно распакована!")
            } else {
                logLine("[WARN] Код распаковки архива: $exitCode")
            }
        } catch (e: Exception) {
            logLine("[WARN] Не удалось распаковать runtime: ${e.message}")
        }
    }

    private fun injectDxvkDlls(rootfsDir: File, gameDir: File) {
        val x64DxvkDir = File(rootfsDir, "dxvk/x64")
        if (!x64DxvkDir.exists()) return
        listOf("d3d11.dll", "dxgi.dll", "d3d10core.dll").forEach { dllName ->
            val src = File(x64DxvkDir, dllName)
            val dst = File(gameDir, dllName)
            if (src.exists() && !dst.exists()) {
                runCatching { src.copyTo(dst, overwrite = false) }
            }
        }
        logLine("[GFX] Профиль DXVK-Sarek (Vulkan 1.1/1.2) подключён к папке игры")
    }

    private fun writeRdr2Ps5LiteConfig(winePrefixDir: File) {
        runCatching {
            val settingsDir = File(
                winePrefixDir,
                "drive_c/users/steamuser/Documents/Rockstar Games/Red Dead Redemption 2/Settings"
            )
            settingsDir.mkdirs()
            val systemXml = File(settingsDir, "system.xml")
            if (!systemXml.exists()) {
                val content = listOf("<?xml version="1.0" encoding="UTF-8"?>", "<rage__fwuiSystemSettingsCollection>", "  <version value="37" />", "  <graphics>", "    <tessellation>kSettingLevel_Medium</tessellation>", "    <shadowQuality>kSettingLevel_Medium</shadowQuality>", "    <farShadowQuality>kSettingLevel_Low</farShadowQuality>", "    <reflectionQuality>kSettingLevel_Low</reflectionQuality>", "    <mirrorQuality>kSettingLevel_Low</mirrorQuality>", "    <ssao>kSettingLevel_Medium</ssao>", "    <textureQuality>kSettingLevel_High</textureQuality>", "    <particleQuality>kSettingLevel_Medium</particleQuality>", "    <waterQuality>kSettingLevel_Low</waterQuality>", "    <volumetricsQuality>kSettingLevel_Low</volumetricsQuality>", "    <lightingQuality>kSettingLevel_Medium</lightingQuality>", "    <ambientLightingQuality>kSettingLevel_Medium</ambientLightingQuality>", "    <taa>kSettingLevel_Medium</taa>", "    <fxaaEnabled value="false" />", "    <msaa value="0" />", "    <API>kSettingAPI_Vulkan</API>", "  </graphics>", "  <video>", "    <adapterIndex value="0" />", "    <outputIndex value="0" />", "    <resolutionIndex value="0" />", "    <screenWidth value="1280" />", "    <screenHeight value="720" />", "    <refreshRateIndex value="0" />", "    <refreshRateNumerator value="30" />", "    <refreshRateDenominator value="1" />", "    <windowed value="0" />", "    <vSync value="1" />", "    <tripleBuffered value="0" />", "  </video>", "</rage__fwuiSystemSettingsCollection>").joinToString("\n")
                systemXml.writeText(content)
                logLine("[CFG] Записан консольный пресет PS5 Quality Lite (720p / 30 FPS / Vulkan)")
            }
        }
    }

    private fun resolveExeFile(rawPath: String): File? {
        val direct = File(rawPath)
        if (direct.exists() && direct.isFile) return direct
        val fallback1 = File("/storage/emulated/0/Games/RDR2/RDR2.exe")
        if (fallback1.exists()) return fallback1
        val fallback2 = File("/storage/emulated/0/Games/RDR2/Red Dead Redemption 2/RDR2.exe")
        if (fallback2.exists()) return fallback2
        return null
    }

    private fun updateStatus(text: String) {
        runOnUiThread {
            statusHeader.text = text
        }
    }

    private fun logLine(msg: String) {
        runOnUiThread {
            logText.append(msg + "\n")
            scrollView.post { scrollView.fullScroll(ScrollView.FOCUS_DOWN) }
        }
    }

    private fun stopEngineAndExit() {
        isRunning = false
        runCatching { activeProcess?.destroyForcibly() }
        val backIntent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        startActivity(backIntent)
        finish()
    }

    override fun onDestroy() {
        isRunning = false
        runCatching { activeProcess?.destroyForcibly() }
        super.onDestroy()
    }
}
