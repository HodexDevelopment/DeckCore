package com.deckcore.emu

import android.app.Activity
import android.graphics.Color
import android.graphics.Typeface
import android.os.Bundle
import android.os.Process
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
import java.io.BufferedReader
import java.io.File
import java.io.FileOutputStream
import java.io.InputStreamReader
import kotlin.concurrent.thread

class DeckCoreEngineActivity : Activity(), SurfaceHolder.Callback {

    private lateinit var surfaceView: SurfaceView
    private lateinit var logOverlay: LinearLayout
    private lateinit var logTextView: TextView
    private lateinit var logScrollView: ScrollView
    private lateinit var toggleLogButton: Button
    private lateinit var statusBadge: TextView

    private var activeProcess: java.lang.Process? = null
    @Volatile private var isRunning = false
    private var isLogVisible = true

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        @Suppress("DEPRECATION")
        window.decorView.systemUiVisibility = (
            View.SYSTEM_UI_FLAG_FULLSCREEN
                or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
        )

        val root = FrameLayout(this).apply {
            setBackgroundColor(Color.BLACK)
        }

        surfaceView = SurfaceView(this).apply {
            holder.addCallback(this@DeckCoreEngineActivity)
        }
        root.addView(
            surfaceView,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )

        logOverlay = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.argb(215, 8, 12, 22))
            setPadding(36, 36, 36, 36)
        }

        val headerRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }

        statusBadge = TextView(this).apply {
            text = "DECKCORE ENGINE // PS5 QUALITY LITE (MALI-G720)"
            setTextColor(Color.rgb(90, 200, 255))
            textSize = 14f
            typeface = Typeface.MONOSPACE
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        headerRow.addView(statusBadge)
        logOverlay.addView(headerRow)

        logScrollView = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            ).apply {
                topMargin = 20
                bottomMargin = 20
            }
        }

        logTextView = TextView(this).apply {
            setTextColor(Color.rgb(220, 235, 250))
            textSize = 12f
            typeface = Typeface.MONOSPACE
            text = "[INIT] Подготовка изолированной среды запуска...\n"
        }
        logScrollView.addView(logTextView)
        logOverlay.addView(logScrollView)

        root.addView(
            logOverlay,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )

        val controlsBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.END
            setPadding(24, 24, 24, 24)
        }

        toggleLogButton = Button(this).apply {
            text = "СКРЫТЬ ЛОГ"
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.argb(180, 30, 42, 68))
            textSize = 12f
            setOnClickListener {
                isLogVisible = !isLogVisible
                logOverlay.visibility = if (isLogVisible) View.VISIBLE else View.GONE
                text = if (isLogVisible) "СКРЫТЬ ЛОГ" else "ПОКАЗАТЬ ЛОГ"
            }
        }

        val exitButton = Button(this).apply {
            text = "ВЫЙТИ В PS5"
            setTextColor(Color.WHITE)
            setBackgroundColor(Color.argb(190, 175, 45, 55))
            textSize = 12f
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT
            ).apply {
                leftMargin = 16
            }
            setOnClickListener {
                stopEngineAndExit()
            }
        }

        controlsBar.addView(toggleLogButton)
        controlsBar.addView(exitButton)

        root.addView(
            controlsBar,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT,
                FrameLayout.LayoutParams.WRAP_CONTENT,
                Gravity.TOP or Gravity.END
            )
        )

        setContentView(root)

        val exePath = intent.getStringExtra("EXE_PATH")
            ?: "/storage/emulated/0/Games/RDR2/RDR2.exe"
        val gameTitle = intent.getStringExtra("GAME_TITLE") ?: "Red Dead Redemption 2"

        startEnginePipeline(gameTitle, exePath)
    }

    private fun appendLog(line: String) {
        runOnUiThread {
            logTextView.append(line + "\n")
            logScrollView.post {
                logScrollView.fullScroll(View.FOCUS_DOWN)
            }
            if (line.contains("DXVK", ignoreCase = true) || line.contains("Vulkan", ignoreCase = true)) {
                statusBadge.text = "VULKAN / DXVK-SAREK ACTIVE // 30 FPS CAP"
                statusBadge.setTextColor(Color.rgb(110, 245, 150))
            }
        }
    }

    private fun startEnginePipeline(gameTitle: String, exePath: String) {
        if (isRunning) return
        isRunning = true

        thread(name = "DeckCoreRuntimeThread") {
            try {
                appendLog("[1/4] Запуск ядра для: $gameTitle")
                appendLog("[PATH] Исполняемый файл: $exePath")

                val exeFile = File(exePath)
                if (!exeFile.exists()) {
                    appendLog("[WARN] Файл не найден по пути: $exePath")
                    appendLog("[HINT] Проверьте путь к игре в хранилище устройства.")
                    return@thread
                }

                val gameDir = exeFile.parentFile ?: File("/storage/emulated/0/Games/RDR2")
                val runtimeDir = File(filesDir, "runtime")
                if (!runtimeDir.exists()) runtimeDir.mkdirs()

                appendLog("[2/4] Проверка бинарников Box64 ARM64 + Wine + DXVK-Sarek...")
                extractAssetIfNeeded("box64", File(runtimeDir, "box64"))
                extractRuntimeArchiveIfPresent(runtimeDir)

                appendLog("[3/4] Запись профиля графики PS5 Quality Lite (720p / 30 FPS / Vulkan)...")
                writePs5QualityLiteConfig()

                val box64Bin = File(runtimeDir, "box64")
                val wineBin = findWineBinary(runtimeDir)

                if (!box64Bin.exists()) {
                    appendLog("[ERR] Не найден бинарник box64 в ${runtimeDir.absolutePath}")
                    return@thread
                }
                box64Bin.setExecutable(true)

                val winePrefix = File(filesDir, "wineprefix").apply { mkdirs() }
                val cmd = if (wineBin != null && wineBin.exists()) {
                    wineBin.setExecutable(true)
                    appendLog("[4/4] Старт связки Box64 -> Wine -> DXVK-Sarek (Vortek Mali-G720)...")
                    listOf(
                        box64Bin.absolutePath,
                        wineBin.absolutePath,
                        exeFile.absolutePath,
                        "-vulkan",
                        "-ignorepipelinecache",
                        "-useMinimumSettings",
                        "-fullscreen"
                    )
                } else {
                    appendLog("[4/4] Wine runtime ещё не распакован, тестовый прогон Box64...")
                    listOf(box64Bin.absolutePath, "--version")
                }

                val pb = ProcessBuilder(cmd).apply {
                    directory(gameDir)
                    redirectErrorStream(true)
                    val env = environment()
                    env["HOME"] = filesDir.absolutePath
                    env["WINEPREFIX"] = winePrefix.absolutePath
                    env["WINEDEBUG"] = "-all"
                    env["WINEDLLOVERRIDES"] = "d3d11,dxgi,d3d10core,vulkan-1=n,b"
                    env["DXVK_HUD"] = "fps,devinfo,gpuload"
                    env["DXVK_FRAME_RATE"] = "30"
                    env["DXVK_STATE_CACHE"] = "1"
                    env["MESA_VK_WSI_PRESENT_MODE"] = "mailbox"
                    env["BOX64_DYNAREC"] = "1"
                    env["BOX64_DYNAREC_BIGBLOCK"] = "1"
                    env["BOX64_DYNAREC_SAFEFLAGS"] = "1"
                    env["BOX64_DYNAREC_FASTNAN"] = "1"
                    env["BOX64_DYNAREC_FASTROUND"] = "1"
                    env["BOX64_DYNAREC_STRONGMEM"] = "0"
                    env["BOX64_LOG"] = "1"
                    env["LD_LIBRARY_PATH"] = "${runtimeDir.absolutePath}/lib:${applicationInfo.nativeLibraryDir}"
                }

                val proc = pb.start()
                activeProcess = proc

                BufferedReader(InputStreamReader(proc.inputStream)).use { reader ->
                    var line: String?
                    while (reader.readLine().also { line = it } != null && isRunning) {
                        appendLog(line ?: "")
                    }
                }

                val exitCode = proc.waitFor()
                appendLog("[EXIT] Процесс завершён с кодом: $exitCode")
            } catch (e: Exception) {
                appendLog("[EXCEPTION] ${e.javaClass.simpleName}: ${e.message}")
            }
        }
    }

    private fun extractAssetIfNeeded(assetName: String, targetFile: File) {
        try {
            if (targetFile.exists() && targetFile.length() > 1024) return
            assets.open(assetName).use { input ->
                FileOutputStream(targetFile).use { output ->
                    input.copyTo(output)
                }
            }
            targetFile.setExecutable(true)
            appendLog("[OK] Извлечён модуль: $assetName (${targetFile.length() / 1024} КБ)")
        } catch (e: Exception) {
            appendLog("[INFO] Модуль $assetName не найден в assets: ${e.message}")
        }
    }

    private fun extractRuntimeArchiveIfPresent(runtimeDir: File) {
        val marker = File(runtimeDir, ".runtime_ready")
        if (marker.exists()) return
        try {
            val archiveFile = File(runtimeDir, "deckcore_runtime.tar.xz")
            assets.open("deckcore_runtime.tar.xz").use { input ->
                FileOutputStream(archiveFile).use { output ->
                    input.copyTo(output)
                }
            }
            appendLog("[UNPACK] Распаковка Wine + DXVK-Sarek (${archiveFile.length() / (1024 * 1024)} МБ)...")
            val unpackProc = ProcessBuilder("tar", "-xf", archiveFile.absolutePath, "-C", runtimeDir.absolutePath)
                .redirectErrorStream(true)
                .start()
            unpackProc.waitFor()
            archiveFile.delete()
            marker.writeText("ok")
            appendLog("[OK] Wine + DXVK-Sarek успешно распакованы.")
        } catch (e: Exception) {
            appendLog("[INFO] Внешний архив runtime не упакован или пропущен: ${e.message}")
        }
    }

    private fun findWineBinary(runtimeDir: File): File? {
        val direct = File(runtimeDir, "wine/bin/wine64")
        if (direct.exists()) return direct
        val alt = File(runtimeDir, "bin/wine64")
        if (alt.exists()) return alt
        return runtimeDir.walkTopDown().firstOrNull {
            it.isFile && (it.name == "wine64" || it.name == "wine")
        }
    }

    private fun writePs5QualityLiteConfig() {
        try {
            val settingsDir = File(
                "/storage/emulated/0/Documents/Rockstar Games/Red Dead Redemption 2/Settings"
            )
            if (!settingsDir.exists()) settingsDir.mkdirs()
            val systemXml = File(settingsDir, "system.xml")
            val xmlLines = listOf(
                "<?xml version=\"1.0\" encoding=\"UTF-8\"?>",
                "<rage__fwuiSystemSettingsCollection>",
                "  <version value=\"37\" />",
                "  <configSource>kSettingsConfig_Auto</configSource>",
                "  <graphics>",
                "    <tessellation>kSettingLevel_Low</tessellation>",
                "    <shadowQuality>kSettingLevel_Medium</shadowQuality>",
                "    <farShadowQuality>kSettingLevel_Low</farShadowQuality>",
                "    <reflectionQuality>kSettingLevel_Low</reflectionQuality>",
                "    <mirrorQuality>kSettingLevel_Low</mirrorQuality>",
                "    <ssao>kSettingLevel_Low</ssao>",
                "    <textureQuality>kSettingLevel_High</textureQuality>",
                "    <particleQuality>kSettingLevel_Low</particleQuality>",
                "    <waterQuality>kSettingLevel_Low</waterQuality>",
                "    <volumetricsQuality>kSettingLevel_Low</volumetricsQuality>",
                "    <lightingQuality>kSettingLevel_Medium</lightingQuality>",
                "    <ambientLightingQuality>kSettingLevel_Low</ambientLightingQuality>",
                "    <anisotropicFiltering>4</anisotropicFiltering>",
                "    <taa>kSettingLevel_Medium</taa>",
                "    <fxaaEnabled value=\"false\" />",
                "    <msaa>0</msaa>",
                "    <graphicsAPI>kSettingAPI_Vulkan</graphicsAPI>",
                "  </graphics>",
                "  <video>",
                "    <adapterIndex value=\"0\" />",
                "    <outputIndex value=\"0\" />",
                "    <resolutionIndex value=\"0\" />",
                "    <screenWidth value=\"1280\" />",
                "    <screenHeight value=\"720\" />",
                "    <refreshRateIndex value=\"0\" />",
                "    <refreshRateNumerator value=\"30\" />",
                "    <refreshRateDenominator value=\"1\" />",
                "    <windowed value=\"0\" />",
                "    <vSync value=\"1\" />",
                "    <tripleBuffered value=\"true\" />",
                "  </video>",
                "</rage__fwuiSystemSettingsCollection>"
            )
            systemXml.writeText(xmlLines.joinToString("\n"))
            appendLog("[OK] Профиль system.xml (720p / 30 FPS / Vulkan) записан.")
        } catch (e: Exception) {
            appendLog("[WARN] Не удалось записать system.xml: ${e.message}")
        }
    }

    override fun surfaceCreated(holder: SurfaceHolder) {
        appendLog("[SURFACE] Vulkan/X11 SurfaceView инициализирован (${holder.surfaceFrame.width()}x${holder.surfaceFrame.height()}).")
    }

    override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {
    }

    override fun surfaceDestroyed(holder: SurfaceHolder) {
    }

    private fun stopEngineAndExit() {
        isRunning = false
        try {
            activeProcess?.destroyForcibly()
        } catch (_: Exception) {
        }
        finish()
        Process.killProcess(Process.myPid())
    }

    override fun onDestroy() {
        isRunning = false
        try {
            activeProcess?.destroyForcibly()
        } catch (_: Exception) {
        }
        super.onDestroy()
    }
}
