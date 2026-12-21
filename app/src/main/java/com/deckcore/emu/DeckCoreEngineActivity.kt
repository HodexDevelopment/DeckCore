package com.deckcore.emu

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.os.Process
import android.provider.Settings
import android.util.TypedValue
import android.view.Gravity
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.view.View
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView
import java.io.File
import java.io.FileOutputStream

class DeckCoreEngineActivity : Activity() {

    private lateinit var logTextView: TextView
    private lateinit var logScrollView: ScrollView
    private lateinit var controlCenterOverlay: LinearLayout
    private lateinit var surfaceView: SurfaceView
    private var engineProcess: java.lang.Process? = null
    private var isLogVisible = true
    private var isControlCenterOpen = false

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

        surfaceView = SurfaceView(this)
        surfaceView.holder.addCallback(object : SurfaceHolder.Callback {
            override fun surfaceCreated(holder: SurfaceHolder) {
                appendLog("[SURFACE] Vulkan/X11 SurfaceView готов (${surfaceView.width}x${surfaceView.height}).")
            }
            override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {}
            override fun surfaceDestroyed(holder: SurfaceHolder) {}
        })
        root.addView(
            surfaceView,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )

        val consoleBox = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.parseColor("#B3060A12"))
            setPadding(36, 28, 36, 96)
        }

        val headerText = TextView(this).apply {
            text = "VULKAN / DXVK-SAREK ACTIVE // 30 FPS CAP"
            setTextColor(Color.parseColor("#6EE7B7"))
            typeface = Typeface.MONOSPACE
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
        }
        consoleBox.addView(headerText)

        logScrollView = ScrollView(this).apply {
            layoutParams = LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                0,
                1f
            )
        }

        logTextView = TextView(this).apply {
            setTextColor(Color.parseColor("#E2E8F0"))
            typeface = Typeface.MONOSPACE
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            setPadding(0, 14, 0, 14)
        }
        logScrollView.addView(logTextView)
        consoleBox.addView(logScrollView)

        root.addView(
            consoleBox,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )

        controlCenterOverlay = buildPs5ControlCenter(consoleBox)
        root.addView(
            controlCenterOverlay,
            FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
            )
        )

        val psDock = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(0, 0, 0, 18)
        }
        val psPillBg = GradientDrawable().apply {
            setColor(Color.parseColor("#CC141B29"))
            cornerRadius = 48f
            setStroke(2, Color.parseColor("#55FFFFFF"))
        }
        val psBtn = TextView(this).apply {
            text = "PS"
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 14f)
            gravity = Gravity.CENTER
            background = psPillBg
            setPadding(42, 12, 42, 12)
            setOnClickListener {
                toggleControlCenter()
            }
        }
        psDock.addView(psBtn)

        val dockParams = FrameLayout.LayoutParams(
            FrameLayout.LayoutParams.WRAP_CONTENT,
            FrameLayout.LayoutParams.WRAP_CONTENT,
            Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
        )
        root.addView(psDock, dockParams)

        setContentView(root)

        val gameTitle = intent.getStringExtra("GAME_TITLE") ?: "Red Dead Redemption 2"
        val exePath = intent.getStringExtra("EXE_PATH")
            ?: "/storage/emulated/0/Games/RDR2/RDR2.exe"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && !Environment.isExternalStorageManager()) {
            appendLog("[PERM] Запрашиваем разрешение 'Доступ ко всем файлам' для чтения RDR2.exe...")
            try {
                val permIntent = Intent(
                    Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                    Uri.parse("package:$packageName")
                )
                startActivity(permIntent)
            } catch (_: Exception) {
                startActivity(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION))
            }
        }

        Thread {
            startEnginePipeline(gameTitle, exePath)
        }.start()
    }

    private fun buildPs5ControlCenter(consoleBox: LinearLayout): LinearLayout {
        val backdrop = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.BOTTOM or Gravity.CENTER_HORIZONTAL
            setBackgroundColor(Color.parseColor("#B8050811"))
            visibility = View.GONE
            setPadding(48, 48, 48, 120)
            setOnClickListener {
                toggleControlCenter(false)
            }
        }

        val cardBg = GradientDrawable().apply {
            setColor(Color.parseColor("#EE161E2E"))
            cornerRadius = 36f
            setStroke(2, Color.parseColor("#44FFFFFF"))
        }

        val panel = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            background = cardBg
            setPadding(28, 22, 28, 22)
            setOnClickListener { }
        }

        fun makeCcTile(title: String, subtitle: String, onClick: () -> Unit): LinearLayout {
            val tileBg = GradientDrawable().apply {
                setColor(Color.parseColor("#26FFFFFF"))
                cornerRadius = 24f
            }
            return LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                background = tileBg
                setPadding(30, 18, 30, 18)
                val lp = LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ).apply {
                    setMargins(12, 0, 12, 0)
                }
                layoutParams = lp
                addView(TextView(this@DeckCoreEngineActivity).apply {
                    text = title
                    setTextColor(Color.WHITE)
                    typeface = Typeface.DEFAULT_BOLD
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
                })
                addView(TextView(this@DeckCoreEngineActivity).apply {
                    text = subtitle
                    setTextColor(Color.parseColor("#94A3B8"))
                    setTextSize(TypedValue.COMPLEX_UNIT_SP, 11f)
                })
                setOnClickListener { onClick() }
            }
        }

        panel.addView(makeCcTile("Главная", "Экран PS5") {
            returnToPs5Shell()
        })
        panel.addView(makeCcTile("Переключатель", "Закрыть игру") {
            returnToPs5Shell()
        })
        panel.addView(makeCcTile("Консоль", "Лог ядра") {
            isLogVisible = !isLogVisible
            consoleBox.visibility = if (isLogVisible) View.VISIBLE else View.GONE
            toggleControlCenter(false)
        })

        backdrop.addView(panel)
        return backdrop
    }

    private fun toggleControlCenter(forceState: Boolean? = null) {
        isControlCenterOpen = forceState ?: !isControlCenterOpen
        controlCenterOverlay.visibility = if (isControlCenterOpen) View.VISIBLE else View.GONE
    }

    private fun startEnginePipeline(gameTitle: String, exePath: String) {
        appendLog("[INIT] Подготовка изолированной среды запуска...")
        appendLog("[1/4] Запуск ядра для: $gameTitle")
        appendLog("[PATH] Исполняемый файл: $exePath")

        val exeFile = File(exePath)
        if (!exeFile.exists()) {
            appendLog("[WARN] Файл не найден: $exePath")
            appendLog("[HINT] Включите 'Доступ ко всем файлам' для DeckCore и перезапустите игру.")
            return
        }

        val nativeBox64 = File(applicationInfo.nativeLibraryDir, "libbox64.so")
        val runtimeDir = File(filesDir, "runtime").apply { mkdirs() }
        val binDir = File(runtimeDir, "bin").apply { mkdirs() }
        val box64Target = File(binDir, "box64")

        appendLog("[2/4] Проверка бинарников Box64 ARM64 + Wine + DXVK-Sarek...")

        val archiveAsset = File(filesDir, "deckcore_runtime.tar.xz")
        val wineBin = File(runtimeDir, "wine/bin/wine64")
        if (!wineBin.exists() || !box64Target.exists()) {
            try {
                assets.open("deckcore_runtime.tar.xz").use { input ->
                    FileOutputStream(archiveAsset).use { output ->
                        input.copyTo(output)
                    }
                }
                appendLog("[UNPACK] Распаковка ядра (${archiveAsset.length() / (1024 * 1024)} МБ)...")
                val tarProc = ProcessBuilder("tar", "-xJf", archiveAsset.absolutePath, "-C", runtimeDir.absolutePath)
                    .redirectErrorStream(true)
                    .start()
                tarProc.waitFor()
                archiveAsset.delete()
            } catch (e: Exception) {
                appendLog("[WARN] Распаковка архива: ${e.message}")
            }
        }

        if (!box64Target.exists() && nativeBox64.exists()) {
            nativeBox64.copyTo(box64Target, overwrite = true)
        }
        if (box64Target.exists()) {
            box64Target.setExecutable(true, false)
            appendLog("[OK] Box64 ARM64 готов: ${box64Target.absolutePath}")
        } else {
            appendLog("[ERR] Не найден бинарник box64 в ${nativeBox64.absolutePath} и ${box64Target.absolutePath}")
            return
        }

        val dxvkDir = File(runtimeDir, "dxvk/x64")
        val gameDir = exeFile.parentFile
        if (dxvkDir.exists() && gameDir != null) {
            listOf("d3d11.dll", "dxgi.dll", "d3d10core.dll").forEach { dllName ->
                val srcDll = File(dxvkDir, dllName)
                val dstDll = File(gameDir, dllName)
                if (srcDll.exists() && !dstDll.exists()) {
                    try {
                        srcDll.copyTo(dstDll, overwrite = true)
                        appendLog("[DXVK] Установлен $dllName в папку игры")
                    } catch (_: Exception) {
                    }
                }
            }
        }

        appendLog("[3/4] Запись профиля графики PS5 Quality Lite (720p / 30 FPS / Vulkan)...")
        writePs5QualityLiteConfig()

        val wineExec = when {
            File(runtimeDir, "wine/bin/wine64").exists() -> File(runtimeDir, "wine/bin/wine64")
            File(runtimeDir, "wine/bin/wine").exists() -> File(runtimeDir, "wine/bin/wine")
            else -> null
        }

        if (wineExec == null) {
            appendLog("[WARN] Бинарник Wine x86_64 не найден в ${runtimeDir.absolutePath}/wine/bin/")
            appendLog("[HINT] Пересоберите APK с новым build.yml (кэш v3), чтобы вшить Wine + DXVK-Sarek.")
            return
        }
        wineExec.setExecutable(true, false)

        val prefixDir = File(runtimeDir, "wineprefix").apply { mkdirs() }
        val tmpDir = File(runtimeDir, "tmp").apply { mkdirs() }

        appendLog("[4/4] Запуск RDR2.exe через Box64 + Wine + DXVK-Sarek...")

        try {
            val pb = ProcessBuilder(
                box64Target.absolutePath,
                wineExec.absolutePath,
                exeFile.absolutePath,
                "-vulkan",
                "-ignorepipelinecache",
                "-useMinimumSettings",
                "-fullscreen"
            )
            pb.directory(gameDir)
            pb.redirectErrorStream(true)

            val env = pb.environment()
            env["HOME"] = runtimeDir.absolutePath
            env["TMPDIR"] = tmpDir.absolutePath
            env["WINEPREFIX"] = prefixDir.absolutePath
            env["WINEESYNC"] = "1"
            env["WINEDLLOVERRIDES"] = "d3d11,dxgi,d3d10core=n,b;winemenubuilder.exe=d"
            env["DXVK_FRAME_RATE"] = "30"
            env["DXVK_ASYNC"] = "1"
            env["DXVK_HUD"] = "fps,gpuload,memory"
            env["BOX64_DYNAREC"] = "1"
            env["BOX64_DYNAREC_BIGBLOCK"] = "1"
            env["BOX64_DYNAREC_STRONGMEM"] = "0"
            env["BOX64_DYNAREC_FASTNAN"] = "1"
            env["BOX64_DYNAREC_FASTROUND"] = "1"
            env["BOX64_LOG"] = "1"
            env["MESA_GL_VERSION_OVERRIDE"] = "4.6"

            engineProcess = pb.start()
            val reader = engineProcess!!.inputStream.bufferedReader()
            var line: String?
            while (reader.readLine().also { line = it } != null) {
                val textLine = line ?: continue
                appendLog(textLine)
            }
            val exitCode = engineProcess!!.waitFor()
            appendLog("[EXIT] Процесс завершён с кодом: $exitCode")
        } catch (e: Exception) {
            appendLog("[ERR] Сбой запуска процесса: ${e.message}")
        }
    }

    private fun writePs5QualityLiteConfig() {
        try {
            val docsDir = File(
                Environment.getExternalStorageDirectory(),
                "Documents/Rockstar Games/Red Dead Redemption 2/Settings"
            )
            if (!docsDir.exists()) docsDir.mkdirs()
            val sysXml = File(docsDir, "system.xml")
            val xmlLines = listOf(
                "<?xml version=\"1.0\" encoding=\"UTF-8\"?>",
                "<rage__fwuiSystemSettingsCollection>",
                "  <version value=\"37\" />",
                "  <graphics>",
                "    <tessellation value=\"kSettingLevel_Low\" />",
                "    <shadowQuality value=\"kSettingLevel_Low\" />",
                "    <farShadowQuality value=\"kSettingLevel_Low\" />",
                "    <reflectionQuality value=\"kSettingLevel_Low\" />",
                "    <mirrorQuality value=\"kSettingLevel_Low\" />",
                "    <ssao value=\"kSettingLevel_Low\" />",
                "    <textureQuality value=\"kSettingLevel_Medium\" />",
                "    <particleQuality value=\"kSettingLevel_Low\" />",
                "    <waterQuality value=\"kSettingLevel_Low\" />",
                "    <volumetricsQuality value=\"kSettingLevel_Low\" />",
                "    <lightingQuality value=\"kSettingLevel_Low\" />",
                "    <ambientLightingQuality value=\"kSettingLevel_Low\" />",
                "    <API>kSettingAPI_Vulkan</API>",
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
                "    <tripleBuffered value=\"1\" />",
                "    <pauseOnFocusLoss value=\"0\" />",
                "  </video>",
                "</rage__fwuiSystemSettingsCollection>"
            )
            sysXml.writeText(xmlLines.joinToString("\n"))
            appendLog("[OK] Профиль system.xml (720p / 30 FPS / Vulkan) записан.")
        } catch (e: Exception) {
            appendLog("[WARN] Не удалось записать system.xml: ${e.message}")
        }
    }

    private fun appendLog(msg: String) {
        runOnUiThread {
            logTextView.append("$msg\n")
            logScrollView.post {
                logScrollView.fullScroll(View.FOCUS_DOWN)
            }
        }
    }

    private fun returnToPs5Shell() {
        try {
            engineProcess?.destroyForcibly()
        } catch (_: Exception) {
        }
        val intent = Intent(this, MainActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        startActivity(intent)
        finish()
        Process.killProcess(Process.myPid())
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        toggleControlCenter()
    }

    override fun onDestroy() {
        try {
            engineProcess?.destroyForcibly()
        } catch (_: Exception) {
        }
        super.onDestroy()
    }
}
