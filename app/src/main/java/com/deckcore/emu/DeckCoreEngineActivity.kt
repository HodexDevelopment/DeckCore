package com.deckcore.emu

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.Settings
import android.view.SurfaceHolder
import android.view.SurfaceView
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.BufferedReader
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import java.io.InputStreamReader
import java.nio.charset.StandardCharsets
import java.util.zip.GZIPInputStream

class DeckCoreEngineActivity : ComponentActivity() {

    private var activeProcess: Process? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        val gameTitle = intent.getStringExtra("GAME_TITLE") ?: "Red Dead Redemption 2"
        val exePath = intent.getStringExtra("EXE_PATH") ?: "/storage/emulated/0/Games/RDR2/RDR2.exe"
        val presetName = intent.getStringExtra("PRESET_NAME") ?: "PS5 Quality Lite (720p / 30 FPS / Vulkan)"

        setContent {
            val logs = remember { mutableStateListOf<String>() }
            val listState = rememberLazyListState()
            val scope = rememberCoroutineScope()
            var showLogOverlay by remember { mutableStateOf(true) }
            var showControlCenter by remember { mutableStateOf(false) }

            fun appendLog(msg: String) {
                scope.launch(Dispatchers.Main) {
                    logs.add(msg)
                    if (logs.size > 250) logs.removeAt(0)
                    if (logs.isNotEmpty()) {
                        listState.scrollToItem(logs.lastIndex)
                    }
                }
            }

            LaunchedEffect(Unit) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && !Environment.isExternalStorageManager()) {
                    appendLog("[WARN] Запрашиваем системное разрешение 'Доступ ко всем файлам'...")
                    try {
                        val intentPerm = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION).apply {
                            data = Uri.parse("package:$packageName")
                        }
                        startActivity(intentPerm)
                    } catch (_: Exception) {
                        startActivity(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION))
                    }
                    var waited = 0
                    while (!Environment.isExternalStorageManager() && waited < 25) {
                        delay(1000)
                        waited++
                    }
                    if (Environment.isExternalStorageManager()) {
                        appendLog("[OK] Разрешение 'Доступ ко всем файлам' успешно выдано!")
                    } else {
                        appendLog("[WARN] Разрешение не выдано вовремя — запись system.xml может быть ограничена.")
                    }
                }

                withContext(Dispatchers.IO) {
                    runEnginePipeline(
                        gameTitle = gameTitle,
                        exePath = exePath,
                        presetName = presetName,
                        onLog = { appendLog(it) },
                        onGraphicsReady = {
                            scope.launch(Dispatchers.Main) { showLogOverlay = false }
                        }
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
            ) {
                AndroidView(
                    factory = { ctx ->
                        SurfaceView(ctx).apply {
                            holder.addCallback(object : SurfaceHolder.Callback {
                                override fun surfaceCreated(holder: SurfaceHolder) {
                                    appendLog("[SURFACE] Vulkan/X11 SurfaceView готов (${width}x${height}).")
                                }
                                override fun surfaceChanged(holder: SurfaceHolder, format: Int, width: Int, height: Int) {}
                                override fun surfaceDestroyed(holder: SurfaceHolder) {}
                            })
                        }
                    },
                    modifier = Modifier.fillMaxSize()
                )

                if (showLogOverlay) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color(0xD9060913))
                            .padding(horizontal = 24.dp, vertical = 18.dp)
                    ) {
                        Column(modifier = Modifier.fillMaxSize()) {
                            Text(
                                text = "VULKAN / DXVK-SAREK ACTIVE // 30 FPS CAP // MAX 39°C",
                                color = Color(0xFF4ADE80),
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                fontFamily = FontFamily.Monospace
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            LazyColumn(
                                state = listState,
                                modifier = Modifier
                                    .weight(1f)
                                    .fillMaxWidth()
                            ) {
                                items(logs) { line ->
                                    val lineColor = when {
                                        line.startsWith("[OK]") || line.startsWith("[SUCCESS]") -> Color(0xFF4ADE80)
                                        line.startsWith("[WARN]") || line.startsWith("[ERR]") -> Color(0xFFFBBF24)
                                        line.startsWith("[HINT]") -> Color(0xFF38BDF8)
                                        else -> Color(0xFFE2E8F0)
                                    }
                                    Text(
                                        text = line,
                                        color = lineColor,
                                        fontSize = 12.sp,
                                        fontFamily = FontFamily.Monospace,
                                        lineHeight = 16.sp
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(48.dp))
                        }
                    }
                }

                Box(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 14.dp)
                        .clip(CircleShape)
                        .background(Color(0xCC111827))
                        .border(1.dp, Color(0x66FFFFFF), CircleShape)
                        .clickable { showControlCenter = !showControlCenter }
                        .padding(horizontal = 20.dp, vertical = 7.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "PS",
                        color = Color.White,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 1.sp
                    )
                }

                AnimatedVisibility(
                    visible = showControlCenter,
                    enter = slideInVertically { it },
                    exit = slideOutVertically { it },
                    modifier = Modifier.align(Alignment.BottomCenter)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color(0xF00B1120), Color(0xFF050811))
                                )
                            )
                            .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                            .padding(horizontal = 24.dp, vertical = 18.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "Центр управления PS5 • $gameTitle",
                            color = Color(0xFF94A3B8),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            ControlCenterCard(
                                title = "Главная",
                                subtitle = "Экран PS5",
                                onClick = {
                                    stopEngine()
                                    finish()
                                }
                            )
                            ControlCenterCard(
                                title = "Переключатель",
                                subtitle = "Закрыть игру",
                                onClick = {
                                    stopEngine()
                                    finish()
                                }
                            )
                            ControlCenterCard(
                                title = if (showLogOverlay) "Скрыть лог" else "Консоль ядра",
                                subtitle = "Вывод Vulkan",
                                onClick = {
                                    showLogOverlay = !showLogOverlay
                                    showControlCenter = false
                                }
                            )
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun ControlCenterCard(title: String, subtitle: String, onClick: () -> Unit) {
        Column(
            modifier = Modifier
                .width(150.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0x331E293B))
                .border(1.dp, Color(0x44FFFFFF), RoundedCornerShape(14.dp))
                .clickable { onClick() }
                .padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Text(text = title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(2.dp))
            Text(text = subtitle, color = Color(0xFF94A3B8), fontSize = 11.sp)
        }
    }

    private fun runEnginePipeline(
        gameTitle: String,
        exePath: String,
        presetName: String,
        onLog: (String) -> Unit,
        onGraphicsReady: () -> Unit
    ) {
        onLog("[INIT] Подготовка изолированной среды запуска...")
        onLog("[1/4] Запуск ядра для: $gameTitle")
        onLog("[PATH] Исполняемый файл: $exePath")

        val exeFile = File(exePath)
        if (!exeFile.exists()) {
            onLog("[WARN] Файл не найден по пути: $exePath")
            onLog("[HINT] Проверьте путь к игре в хранилище устройства.")
            return
        }

        val runtimeDir = File(filesDir, "runtime").apply { mkdirs() }
        val winePrefixDir = File(filesDir, "wineprefix").apply { mkdirs() }

        onLog("[2/4] Проверка бинарников Box64 ARM64 + Wine + DXVK-Sarek...")

        val nativeBox64 = File(applicationInfo.nativeLibraryDir, "libbox64.so")
        var box64Bin = File(runtimeDir, "bin/box64")
        if (nativeBox64.exists()) {
            box64Bin = nativeBox64
        }

        var wineBin = findExecutableRecursive(File(runtimeDir, "wine"), setOf("wine64", "wine"))
        if (!box64Bin.exists() || wineBin == null) {
            extractNativeTarGz(runtimeDir, onLog)
            if (nativeBox64.exists()) {
                box64Bin = nativeBox64
            } else {
                box64Bin = findExecutableRecursive(runtimeDir, setOf("box64")) ?: box64Bin
            }
            wineBin = findExecutableRecursive(File(runtimeDir, "wine"), setOf("wine64", "wine"))
        }

        if (box64Bin.exists()) {
            box64Bin.setExecutable(true, false)
            onLog("[OK] Box64 ARM64 готов: ${box64Bin.absolutePath}")
        } else {
            onLog("[ERR] Модуль Box64 не найден.")
            return
        }

        val gameDir = exeFile.parentFile ?: File("/storage/emulated/0/Games/RDR2")
        val dxvkX64Dir = findDirectoryRecursive(File(runtimeDir, "dxvk"), "x64")
        if (dxvkX64Dir != null && dxvkX64Dir.exists()) {
            listOf("d3d11.dll", "dxgi.dll", "d3d10core.dll").forEach { dllName ->
                val srcDll = File(dxvkX64Dir, dllName)
                val dstDll = File(gameDir, dllName)
                if (srcDll.exists() && !dstDll.exists()) {
                    try {
                        srcDll.copyTo(dstDll, overwrite = false)
                        onLog("[OK] DXVK подключен: $dllName")
                    } catch (_: Exception) {
                    }
                }
            }
        }

        onLog("[3/4] Запись профиля графики $presetName...")
        try {
            val settingsDir = File(gameDir, "Settings").apply { mkdirs() }
            val systemXml = File(settingsDir, "system.xml")
            val xmlContent = """
                <?xml version="1.0" encoding="UTF-8"?>
                <rage__fwuiSystemSettingsCollection>
                  <version value="37" />
                  <graphics>
                    <tessellation value="kSettingLevel_Low" />
                    <shadowQuality value="kSettingLevel_Low" />
                    <farShadowQuality value="kSettingLevel_Low" />
                    <reflectionQuality value="kSettingLevel_Low" />
                    <mirrorQuality value="kSettingLevel_Low" />
                    <ssao value="kSettingLevel_Off" />
                    <textureQuality value="kSettingLevel_Medium" />
                    <particleQuality value="kSettingLevel_Low" />
                    <waterQuality value="kSettingLevel_Low" />
                    <volumetricsQuality value="kSettingLevel_Low" />
                    <lightingQuality value="kSettingLevel_Low" />
                    <ambientLightingQuality value="kSettingLevel_Low" />
                  </graphics>
                  <advancedGraphics>
                    <API>kSettingAPI_Vulkan</API>
                    <locked value="true" />
                    <asyncComputeEnabled value="true" />
                    <transferQueuesEnabled value="true" />
                  </advancedGraphics>
                  <video>
                    <screenWidth value="1280" />
                    <screenHeight value="720" />
                    <refreshRateNumerator value="30" />
                    <refreshRateDenominator value="1" />
                    <vSync value="1" />
                  </video>
                </rage__fwuiSystemSettingsCollection>
            """.trimIndent()
            systemXml.writeText(xmlContent)
            onLog("[OK] Профиль system.xml (720p / 30 FPS / Vulkan) записан.")
        } catch (e: Exception) {
            onLog("[WARN] Не удалось записать system.xml: ${e.message}")
        }

        if (wineBin == null || !wineBin.exists()) {
            onLog("[WARN] Бинарник Wine x86_64 не найден в ${runtimeDir.absolutePath}/wine")
            return
        }
        wineBin.setExecutable(true, false)
        onLog("[OK] Wine x86_64 готов: ${wineBin.absolutePath}")

        onLog("[4/4] Запуск Box64 + Wine + DXVK-Sarek...")
        try {
            val cmd = listOf(
                box64Bin.absolutePath,
                wineBin.absolutePath,
                exeFile.absolutePath,
                "-vulkan",
                "-ignorepipelinecache",
                "-useMinimumSettings",
                "-fullscreen"
            )
            val pb = ProcessBuilder(cmd).apply {
                directory(gameDir)
                redirectErrorStream(true)
                val env = environment()
                env["WINEPREFIX"] = winePrefixDir.absolutePath
                env["WINEDEBUG"] = "-all"
                env["WINEDLLOVERRIDES"] = "d3d11,dxgi,d3d10core=n,b"
                env["DXVK_FRAME_RATE"] = "30"
                env["DXVK_ASYNC"] = "1"
                env["DXVK_STATE_CACHE"] = "1"
                env["MESA_VK_WSI_PRESENT_MODE"] = "fifo"
                env["BOX64_DYNAREC"] = "1"
                env["BOX64_DYNAREC_BIGBLOCK"] = "1"
                env["BOX64_DYNAREC_STRONGMEM"] = "1"
                env["BOX64_DYNAREC_FASTNAN"] = "1"
                env["BOX64_DYNAREC_FASTROUND"] = "1"
                env["BOX64_MALI"] = "1"
            }

            activeProcess = pb.start()
            onLog("[SUCCESS] Процесс ${exeFile.name} запущен! Инициализация Vulkan...")

            val reader = BufferedReader(InputStreamReader(activeProcess!!.inputStream))
            var line: String?
            var notified = false
            while (reader.readLine().also { line = it } != null) {
                val clean = line?.trim() ?: continue
                if (clean.isNotEmpty()) {
                    onLog("[EMU] $clean")
                    if (!notified && (clean.contains("Vulkan", ignoreCase = true) || clean.contains("DXVK", ignoreCase = true))) {
                        notified = true
                        onGraphicsReady()
                    }
                }
            }
            val code = activeProcess?.waitFor() ?: -1
            onLog("[EXIT] Процесс завершён с кодом: $code")
        } catch (e: Exception) {
            onLog("[ERR] Ошибка запуска движка: ${e.message}")
        }
    }

    private fun extractNativeTarGz(targetDir: File, onLog: (String) -> Unit) {
        val assetNames = assets.list("") ?: emptyArray()
        val archiveName = assetNames.firstOrNull { it.startsWith("deckcore_runtime") }
        if (archiveName == null) {
            onLog("[WARN] Архив среды выполнения не найден в assets.")
            return
        }
        onLog("[UNPACK] Нативная распаковка $archiveName через GZIPInputStream...")
        var extractedFiles = 0
        var paxNextPath: String? = null

        try {
            assets.open(archiveName).use { rawStream ->
                val gzStream = GZIPInputStream(BufferedInputStream(rawStream, 65536))
                val header = ByteArray(512)
                while (readFully(gzStream, header)) {
                    if (header.all { it == 0.toByte() }) break

                    val rawName = parseTarString(header, 0, 100)
                    val mode = parseTarOctal(header, 100, 8)
                    val size = parseTarOctal(header, 124, 12)
                    val typeFlag = header[156].toInt().toChar()
                    val prefix = parseTarString(header, 345, 155)

                    val entryPath = paxNextPath ?: if (prefix.isNotEmpty()) "$prefix/$rawName" else rawName
                    paxNextPath = null

                    if (typeFlag == 'x' || typeFlag == 'g') {
                        val paxBytes = readExactBytes(gzStream, size)
                        skipTarPadding(gzStream, size)
                        if (typeFlag == 'x') {
                            val paxText = String(paxBytes, StandardCharsets.UTF_8)
                            paxText.lines().forEach { line ->
                                val idx = line.indexOf(" path=")
                                if (idx != -1) {
                                    paxNextPath = line.substring(idx + 6).trim()
                                }
                            }
                        }
                        continue
                    }

                    val cleanRel = entryPath.removePrefix("./").trimStart('/')
                    if (cleanRel.isEmpty()) {
                        skipTarBytesAndPadding(gzStream, size)
                        continue
                    }

                    val outFile = File(targetDir, cleanRel)
                    if (typeFlag == '5' || cleanRel.endsWith("/")) {
                        outFile.mkdirs()
                        skipTarBytesAndPadding(gzStream, size)
                    } else if (typeFlag == '2') {
                        val linkTarget = parseTarString(header, 157, 100)
                        skipTarBytesAndPadding(gzStream, size)
                        outFile.parentFile?.mkdirs()
                        try {
                            ProcessBuilder("ln", "-sf", linkTarget, outFile.absolutePath).start().waitFor()
                        } catch (_: Exception) {
                        }
                    } else {
                        outFile.parentFile?.mkdirs()
                        FileOutputStream(outFile).use { fos ->
                            copyExactBytes(gzStream, fos, size)
                        }
                        skipTarPadding(gzStream, size)
                        if ((mode and 64L) != 0L || cleanRel.contains("/bin/")) {
                            outFile.setExecutable(true, false)
                        }
                        extractedFiles++
                    }
                }
            }
            onLog("[OK] Нативно распаковано файлов: $extractedFiles")
        } catch (e: Exception) {
            onLog("[ERR] Ошибка нативной распаковки: ${e.message}")
        }
    }

    private fun readFully(input: InputStream, buf: ByteArray): Boolean {
        var offset = 0
        while (offset < buf.size) {
            val r = input.read(buf, offset, buf.size - offset)
            if (r <= 0) return false
            offset += r
        }
        return true
    }

    private fun readExactBytes(input: InputStream, size: Long): ByteArray {
        val len = size.toInt().coerceAtLeast(0)
        val out = ByteArray(len)
        var offset = 0
        while (offset < len) {
            val r = input.read(out, offset, len - offset)
            if (r <= 0) break
            offset += r
        }
        return out
    }

    private fun copyExactBytes(input: InputStream, out: FileOutputStream, size: Long) {
        val buf = ByteArray(32768)
        var remaining = size
        while (remaining > 0) {
            val toRead = minOf(buf.size.toLong(), remaining).toInt()
            val r = input.read(buf, 0, toRead)
            if (r <= 0) break
            out.write(buf, 0, r)
            remaining -= r
        }
    }

    private fun skipTarPadding(input: InputStream, size: Long) {
        val rem = size % 512L
        if (rem != 0L) {
            skipExact(input, 512L - rem)
        }
    }

    private fun skipTarBytesAndPadding(input: InputStream, size: Long) {
        if (size > 0) skipExact(input, size)
        skipTarPadding(input, size)
    }

    private fun skipExact(input: InputStream, count: Long) {
        var remaining = count
        val discard = ByteArray(4096)
        while (remaining > 0) {
            val toRead = minOf(discard.size.toLong(), remaining).toInt()
            val r = input.read(discard, 0, toRead)
            if (r <= 0) break
            remaining -= r
        }
    }

    private fun parseTarString(buf: ByteArray, offset: Int, length: Int): String {
        var end = offset
        val limit = offset + length
        while (end < limit && buf[end] != 0.toByte()) {
            end++
        }
        return String(buf, offset, end - offset, StandardCharsets.UTF_8).trim()
    }

    private fun parseTarOctal(buf: ByteArray, offset: Int, length: Int): Long {
        val str = parseTarString(buf, offset, length).trim()
        if (str.isEmpty()) return 0L
        return try {
            str.toLong(8)
        } catch (_: Exception) {
            0L
        }
    }

    private fun findExecutableRecursive(root: File, names: Set<String>): File? {
        if (!root.exists()) return null
        root.walkTopDown().forEach { f ->
            if (f.isFile && f.name in names) {
                return f
            }
        }
        return null
    }

    private fun findDirectoryRecursive(root: File, dirName: String): File? {
        if (!root.exists()) return null
        root.walkTopDown().forEach { f ->
            if (f.isDirectory && f.name == dirName) {
                return f
            }
        }
        return null
    }

    private fun stopEngine() {
        try {
            activeProcess?.destroy()
            activeProcess = null
        } catch (_: Exception) {
        }
    }

    override fun onDestroy() {
        stopEngine()
        super.onDestroy()
    }
}
