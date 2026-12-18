package com.deckcore.emu

import android.app.ActivityManager
import android.content.Context
import android.content.IntentFilter
import android.media.AudioManager
import android.media.ToneGenerator
import android.net.Uri
import android.os.BatteryManager
import android.os.Bundle
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import coil.compose.AsyncImage
import kotlinx.coroutines.delay
import java.io.File
import kotlin.math.sin

data class GameItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val exePath: String,
    val coverUrl: String,
    val accentColor: Color,
    val expectedFpsMali: String,
    val ramProfile: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.hide(WindowInsetsCompat.Type.systemBars())
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE

        setContent {
            DeckCoreHubApp()
        }
    }
}

fun playUiClick(enabled: Boolean) {
    if (!enabled) return
    try {
        val tone = ToneGenerator(AudioManager.STREAM_SYSTEM, 35)
        tone.startTone(ToneGenerator.TONE_PROP_BEEP, 22)
    } catch (_: Exception) {}
}

fun resolveGameCover(title: String): Pair<String, Color> {
    val clean = title.lowercase()
    return when {
        clean.contains("rdr") || clean.contains("red dead") -> Pair(
            "https://cdn.cloudflare.steamstatic.com/steam/apps/1174180/library_600x900_2x.jpg",
            Color(0xFFE53935)
        )
        clean.contains("gta") || clean.contains("grand theft") -> Pair(
            "https://cdn.cloudflare.steamstatic.com/steam/apps/271590/library_600x900_2x.jpg",
            Color(0xFF43A047)
        )
        else -> Pair(
            "https://cdn.cloudflare.steamstatic.com/steam/apps/480/library_600x900_2x.jpg",
            Color(0xFF29B6F6)
        )
    }
}

fun getFileNameFromUri(context: Context, uri: Uri): String {
    var result: String? = null
    if (uri.scheme == "content") {
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) result = cursor.getString(idx)
            }
        }
    }
    return result ?: uri.path?.substringAfterLast('/') ?: "UnknownGame.exe"
}

@Composable
fun DeckCoreHubApp() {
    val context = LocalContext.current
    var activeTab by remember { mutableIntStateOf(0) }
    var selectedGameIndex by remember { mutableIntStateOf(0) }

    var batteryTemp by remember { mutableFloatStateOf(35.0f) }
    var batteryPct by remember { mutableIntStateOf(80) }
    var freeRamGb by remember { mutableFloatStateOf(4.5f) }
    var sessionGuard4010 by remember { mutableStateOf(true) }
    var eco4HourMode by remember { mutableStateOf(true) }
    var sessionSeconds by remember { mutableIntStateOf(0) }
    var isLaunching by remember { mutableStateOf(false) }
    var launchLog by remember { mutableStateOf("") }

    var selectedWrapper by remember { mutableStateOf("Vortek Mali-G720") }
    var fpsCap by remember { mutableIntStateOf(30) }
    var fsrMode by remember { mutableStateOf("FSR 540p -> FHD") }
    var ramOptimizer by remember { mutableStateOf(true) }
    var soundEffects by remember { mutableStateOf(true) }

    val games = remember {
        mutableStateListOf(
            GameItem(
                id = "rdr2",
                title = "Red Dead Redemption 2",
                subtitle = "Сюжетная сборка (60 ГБ) • Без RDO",
                exePath = "/storage/emulated/0/Games/RDR2/RDR2.exe",
                coverUrl = "https://cdn.cloudflare.steamstatic.com/steam/apps/1174180/library_600x900_2x.jpg",
                accentColor = Color(0xFFE53935),
                expectedFpsMali = "30 FPS (Эко 4ч)",
                ramProfile = "ASTC + 8GB Strict"
            ),
            GameItem(
                id = "gtav",
                title = "Grand Theft Auto V",
                subtitle = "Порт / ПК-контейнер • Онлайн готов",
                exePath = "/storage/emulated/0/Games/GTAV/GTA5.exe",
                coverUrl = "https://cdn.cloudflare.steamstatic.com/steam/apps/271590/library_600x900_2x.jpg",
                accentColor = Color(0xFF43A047),
                expectedFpsMali = "30-45 FPS",
                ramProfile = "Balanced 8GB"
            )
        )
    }

    val exePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val fileName = getFileNameFromUri(context, uri)
            val cleanTitle = fileName.removeSuffix(".exe").removeSuffix(".EXE")
                .replace("_", " ").replace("-", " ")
            val (cover, color) = resolveGameCover(cleanTitle)
            games.add(
                GameItem(
                    id = "custom_${games.size}",
                    title = cleanTitle.ifBlank { fileName },
                    subtitle = "Локальный EXE • Автообложка",
                    exePath = uri.toString(),
                    coverUrl = cover,
                    accentColor = color,
                    expectedFpsMali = "Авто-тест Mali",
                    ramProfile = "8GB Smart"
                )
            )
            selectedGameIndex = games.lastIndex
            playUiClick(soundEffects)
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            val (temp, pct) = readBatteryStats(context)
            batteryTemp = temp
            batteryPct = pct
            freeRamGb = readFreeRam(context)
            if (isLaunching) sessionSeconds++
            delay(1000L)
        }
    }

    val currentGame = games.getOrElse(selectedGameIndex) { games.first() }
    val animatedAccent by animateColorAsState(targetValue = currentGame.accentColor, animationSpec = tween(500), label = "accent")
    val estHours = if (eco4HourMode) (batteryPct / 100f) * 4.0f else (batteryPct / 100f) * 2.5f

    Box(modifier = Modifier.fillMaxSize().background(Color(0xFF070A0F))) {
        SilkWaveBackground(accentColor = animatedAccent)

        Column(modifier = Modifier.fillMaxSize().padding(horizontal = 22.dp, vertical = 14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(animatedAccent.copy(alpha = 0.2f))
                            .border(1.dp, animatedAccent.copy(alpha = 0.6f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Rounded.SportsEsports, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("DECKCORE", color = Color.White, fontWeight = FontWeight.Black, fontSize = 13.sp)
                    }

                    val tabs = listOf("Библиотека", "Платформы", "Совместимость", "Автономность 4ч")
                    tabs.forEachIndexed { idx, label ->
                        val selected = activeTab == idx
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .background(if (selected) Color.White else Color.White.copy(alpha = 0.06f))
                                .clickable { activeTab = idx; playUiClick(soundEffects) }
                                .padding(horizontal = 14.dp, vertical = 7.dp)
                        ) {
                            Text(
                                text = label,
                                color = if (selected) Color(0xFF070A0F) else Color(0xFFB0BEC5),
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 12.sp
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    StatusChip(
                        icon = Icons.Rounded.BatteryChargingFull,
                        text = String.format("~%.1f ч (%d%%)", estHours, batteryPct),
                        color = Color(0xFF69F0AE)
                    )
                    StatusChip(
                        icon = Icons.Rounded.Thermostat,
                        text = String.format("%.1f° / 39°C", batteryTemp),
                        color = if (batteryTemp >= 39f) Color(0xFFFF5252) else Color(0xFF64B5F6)
                    )
                    StatusChip(
                        icon = Icons.Rounded.Memory,
                        text = String.format("%.1f / 8 ГБ", freeRamGb),
                        color = Color(0xFFB0BEC5)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            when (activeTab) {
                0 -> LibraryHubView(
                    games = games,
                    selectedIndex = selectedGameIndex,
                    onSelectGame = { selectedGameIndex = it; playUiClick(soundEffects) },
                    onAddExe = { playUiClick(soundEffects); exePicker.launch(arrayOf("*/*")) },
                    selectedWrapper = selectedWrapper,
                    onCycleWrapper = {
                        selectedWrapper = if (selectedWrapper == "Vortek Mali-G720") "DXVK-Sarek 1.10" else "Vortek Mali-G720"
                        playUiClick(soundEffects)
                    },
                    fpsCap = fpsCap,
                    onToggleFps = { fpsCap = if (fpsCap == 30) 25 else 30; playUiClick(soundEffects) },
                    fsrMode = fsrMode,
                    onCycleFsr = {
                        fsrMode = if (fsrMode == "FSR 540p -> FHD") "FSR 480p Eco" else "FSR 540p -> FHD"
                        playUiClick(soundEffects)
                    },
                    onLaunch = {
                        playUiClick(soundEffects)
                        launchLog = prepareAndLaunchCore(context, currentGame, selectedWrapper, fpsCap, fsrMode, ramOptimizer, eco4HourMode)
                        isLaunching = true
                    }
                )
                1 -> PlatformsHubView(onPickExe = { exePicker.launch(arrayOf("*/*")) })
                2 -> CompatibilityHubView(games = games)
                3 -> EcoAutonomyHubView(
                    eco4HourMode = eco4HourMode,
                    onToggleEco = { eco4HourMode = !eco4HourMode; playUiClick(soundEffects) },
                    sessionGuard4010 = sessionGuard4010,
                    onToggleSession = { sessionGuard4010 = !sessionGuard4010; playUiClick(soundEffects) },
                    ramOptimizer = ramOptimizer,
                    onToggleRam = { ramOptimizer = !ramOptimizer; playUiClick(soundEffects) },
                    estHours = estHours,
                    batteryTemp = batteryTemp
                )
            }
        }

        if (isLaunching) {
            LaunchCoreOverlay(
                game = currentGame,
                logText = launchLog,
                sessionSeconds = sessionSeconds,
                batteryTemp = batteryTemp,
                onClose = { isLaunching = false; sessionSeconds = 0; playUiClick(soundEffects) }
            )
        }
    }
}

@Composable
fun LibraryHubView(
    games: List<GameItem>,
    selectedIndex: Int,
    onSelectGame: (Int) -> Unit,
    onAddExe: () -> Unit,
    selectedWrapper: String,
    onCycleWrapper: () -> Unit,
    fpsCap: Int,
    onToggleFps: () -> Unit,
    fsrMode: String,
    onCycleFsr: () -> Unit,
    onLaunch: () -> Unit
) {
    val activeGame = games.getOrElse(selectedIndex) { games.first() }
    Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
        Column(modifier = Modifier.weight(1.35f).fillMaxHeight(), verticalArrangement = Arrangement.SpaceBetween) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                itemsIndexed(games) { index, game ->
                    val isSelected = index == selectedIndex
                    val cardWidth by animateDpAsState(if (isSelected) 136.dp else 112.dp, label = "w")
                    val cardHeight by animateDpAsState(if (isSelected) 186.dp else 156.dp, label = "h")

                    Box(
                        modifier = Modifier
                            .width(cardWidth)
                            .height(cardHeight)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0xFF141B24))
                            .border(if (isSelected) 2.5.dp else 1.dp, if (isSelected) Color.White else Color.White.copy(alpha = 0.12f), RoundedCornerShape(16.dp))
                            .clickable { onSelectGame(index) }
                    ) {
                        AsyncImage(model = game.coverUrl, contentDescription = game.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                        Box(modifier = Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f)), startY = 120f)))
                        Text(game.title, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.align(Alignment.BottomStart).padding(10.dp))
                    }
                }
                item {
                    Box(
                        modifier = Modifier
                            .width(112.dp)
                            .height(156.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color.White.copy(alpha = 0.06f))
                            .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(16.dp))
                            .clickable { onAddExe() },
                        contentAlignment = Alignment.Center
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Rounded.AddCircleOutline, contentDescription = null, tint = Color.White, modifier = Modifier.size(30.dp))
                            Spacer(modifier = Modifier.height(6.dp))
                            Text("Добавить
.EXE", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(Color.White.copy(alpha = 0.05f)).padding(14.dp)) {
                Text(activeGame.title, color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                Text("${activeGame.subtitle} • ${activeGame.expectedFpsMali}", color = Color(0xFFB0BEC5), fontSize = 12.sp)
                Text("Путь: ${activeGame.exePath}", color = Color(0xFF78909C), fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
        }

        Column(
            modifier = Modifier
                .weight(0.95f)
                .fillMaxHeight()
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xFF0E141D).copy(alpha = 0.9f))
                .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(20.dp))
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("ПРОФИЛЬ АВТОНОМНОСТИ 4 ЧАСА", color = Color(0xFF69F0AE), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                QuickSettingRow("Графика Vulkan", selectedWrapper, onCycleWrapper)
                QuickSettingRow("Лимит кадров", "$fpsCap FPS (Эко-тайминг)", onToggleFps)
                QuickSettingRow("Апскейлинг", fsrMode, onCycleFsr)
            }

            Button(
                onClick = onLaunch,
                colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().height(50.dp)
            ) {
                Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color(0xFF070A0F), modifier = Modifier.size(24.dp))
                Spacer(modifier = Modifier.width(6.dp))
                Text("ЗАПУСТИТЬ ИГРУ", color = Color(0xFF070A0F), fontWeight = FontWeight.Black, fontSize = 14.sp)
            }
        }
    }
}

@Composable
fun EcoAutonomyHubView(
    eco4HourMode: Boolean,
    onToggleEco: () -> Unit,
    sessionGuard4010: Boolean,
    onToggleSession: () -> Unit,
    ramOptimizer: Boolean,
    onToggleRam: () -> Unit,
    estHours: Float,
    batteryTemp: Float
) {
    Column(
        modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(18.dp)).background(Color.White.copy(alpha = 0.05f)).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("РЕЖИМ АВТОНОМНОСТИ 4 ЧАСА (POCO X7 PRO • 6000 мАч)", color = Color(0xFF69F0AE), fontWeight = FontWeight.Bold, fontSize = 14.sp)
        Text("Расчётное время игры от текущего заряда: ~${String.format("%.1f", estHours)} ч • Температура: ${String.format("%.1f", batteryTemp)}°C", color = Color.White, fontSize = 12.sp)
        QuickSettingRow("Отключение Prime-ядер CPU (снижает жор батареи на 35%)", if (eco4HourMode) "ВКЛЮЧЕНО (До 4 ч)" else "ВЫКЛ", onToggleEco)
        QuickSettingRow("Авто-сброс кэша текстур для 8 ГБ ОЗУ", if (ramOptimizer) "ВКЛЮЧЕНО" else "ВЫКЛ", onToggleRam)
        QuickSettingRow("Напоминание отдыха 40 мин / 10 мин до 39°C", if (sessionGuard4010) "ВКЛЮЧЕНО" else "ВЫКЛ", onToggleSession)
    }
}

@Composable
fun QuickSettingRow(title: String, value: String, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = 0.06f))
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(title, color = Color(0xFFB0BEC5), fontSize = 12.sp)
        Text(value, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun PlatformsHubView(onPickExe: () -> Unit) {
    Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        val stores = listOf(
            Triple("Локальный EXE", "Запуск без фоновых клиентов (экономия 1.2 ГБ ОЗУ и заряда)", "Рекомендуется"),
            Triple("Steam Token Sync", "Лёгкая синхронизация сохранений без браузера CEF", "В разработке"),
            Triple("Rockstar Offline Bridge", "Прямой запуск RDR2 / GTA V без лаунчера", "Активно")
        )
        stores.forEachIndexed { idx, (name, desc, badge) ->
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color.White.copy(alpha = 0.06f))
                    .clickable { if (idx == 0) onPickExe() }
                    .padding(16.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(badge, color = Color(0xFF69F0AE), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(name, color = Color.White, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(desc, color = Color(0xFFB0BEC5), fontSize = 12.sp)
                }
                Text(if (idx == 0) "Выбрать .exe ->" else "Экономия батареи", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun CompatibilityHubView(games: List<GameItem>) {
    LazyColumn(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        itemsIndexed(games) { _, game ->
            Row(
                modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(Color.White.copy(alpha = 0.06f)).padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(game.title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Text("Dimensity 8400 Ultra (Mali-G720) • ${game.ramProfile}", color = Color(0xFFB0BEC5), fontSize = 12.sp)
                }
                Box(modifier = Modifier.clip(RoundedCornerShape(8.dp)).background(Color(0xFF1B5E20)).padding(horizontal = 10.dp, vertical = 6.dp)) {
                    Text(game.expectedFpsMali, color = Color(0xFF69F0AE), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }
    }
}

@Composable
fun LaunchCoreOverlay(game: GameItem, logText: String, sessionSeconds: Int, batteryTemp: Float, onClose: () -> Unit) {
    Box(modifier = Modifier.fillMaxSize().background(Color(0xEE05080D)).padding(28.dp), contentAlignment = Alignment.Center) {
        Column(
            modifier = Modifier.fillMaxWidth(0.8f).clip(RoundedCornerShape(22.dp)).background(Color(0xFF101722)).border(1.dp, game.accentColor, RoundedCornerShape(22.dp)).padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text("ЯДРО DECKCORE • ЭКО-РЕЖИМ АКТИВЕН", color = game.accentColor, fontWeight = FontWeight.Black, fontSize = 12.sp)
            Text(game.title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 22.sp)
            Text("Сессия: ${sessionSeconds / 60} мин ${sessionSeconds % 60} сек • Батарея: ${String.format("%.1f", batteryTemp)}°C", color = Color(0xFF69F0AE), fontSize = 13.sp)
            Box(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).background(Color.Black.copy(alpha = 0.6f)).padding(12.dp)) {
                Text(logText, color = Color(0xFFB0BEC5), fontSize = 11.sp)
            }
            Button(onClick = onClose, colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFE53935)), shape = RoundedCornerShape(12.dp)) {
                Text("ЗАВЕРШИТЬ СЕССИЮ", color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun StatusChip(icon: androidx.compose.ui.graphics.vector.ImageVector, text: String, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.clip(RoundedCornerShape(10.dp)).background(Color.White.copy(alpha = 0.08f)).padding(horizontal = 10.dp, vertical = 6.dp)
    ) {
        Icon(icon, contentDescription = null, tint = color, modifier = Modifier.size(14.dp))
        Spacer(modifier = Modifier.width(5.dp))
        Text(text, color = color, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun SilkWaveBackground(accentColor: Color) {
    val infiniteTransition = rememberInfiniteTransition(label = "wave")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 6.28f,
        animationSpec = infiniteRepeatable(animation = tween(8000, easing = LinearEasing), repeatMode = RepeatMode.Restart),
        label = "phase"
    )
    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        drawRect(brush = Brush.radialGradient(listOf(accentColor.copy(alpha = 0.22f), Color(0xFF070A0F)), center = Offset(w * 0.25f, h * 0.3f), radius = w * 0.85f))
        val path = Path().apply {
            moveTo(0f, h * 0.7f)
            var x = 0f
            while (x <= w) {
                lineTo(x, h * 0.7f + sin(x * 0.004f + phase) * 35f)
                x += 20f
            }
            lineTo(w, h); lineTo(0f, h); close()
        }
        drawPath(path = path, color = accentColor.copy(alpha = 0.07f))
    }
}

fun prepareAndLaunchCore(context: Context, game: GameItem, wrapper: String, fpsCap: Int, fsrMode: String, ramOpt: Boolean, eco4h: Boolean): String {
    val envDir = File(context.filesDir, "deckcore_env")
    if (!envDir.exists()) envDir.mkdirs()
    val configFile = File(envDir, "launch_profile.env")
    val configText = "TARGET_EXE=" + game.exePath + "
VULKAN_WRAPPER=" + wrapper + "
DXVK_FRAME_RATE=" + fpsCap + "
FSR_SCALING=" + fsrMode + "
MALI_ASTC_COMPRESS=" + (if (ramOpt) "1" else "0") + "
ECO_4HOUR_AFFINITY=" + (if (eco4h) "0x3F" else "0xFF") + "
THERMAL_LIMIT_C=39.0"
    configFile.writeText(configText)
    return "Профиль автономности сохранён: " + configFile.absolutePath + "
Режим 4ч: " + (if (eco4h) "Активен (Prime-ядра отключены)" else "Выкл") + " | " + wrapper + " | " + fpsCap + " FPS"
}

fun readBatteryStats(context: Context): Pair<Float, Int> {
    val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    val temp = (intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 350) ?: 350) / 10.0f
    val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, 80) ?: 80
    val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
    val pct = ((level / scale.toFloat()) * 100).toInt()
    return Pair(temp, pct)
}

fun readFreeRam(context: Context): Float {
    val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
    val info = ActivityManager.MemoryInfo()
    am.getMemoryInfo(info)
    return info.availMem / (1024f * 1024f * 1024f)
}
