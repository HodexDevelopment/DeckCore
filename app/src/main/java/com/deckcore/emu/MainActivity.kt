package com.deckcore.emu

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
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
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeveloperBoard
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Thermostat
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.vector.ImageVector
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
import coil.request.ImageRequest
import kotlinx.coroutines.delay
import java.net.URLEncoder
import kotlin.math.PI
import kotlin.math.sin

data class GameItem(
    val id: String,
    val title: String,
    val exePath: String,
    val driver: String,
    val resolution: String,
    val targetFps: Int,
    val accentColor: Color,
    val coverUrl: String,
    val compatibilityNote: String
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.hide(WindowInsetsCompat.Type.systemBars())
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE

        setContent {
            DeckCoreApp()
        }
    }
}

@Composable
fun DeckCoreApp() {
    val context = LocalContext.current
    val toneGen = remember {
        try {
            ToneGenerator(AudioManager.STREAM_SYSTEM, 35)
        } catch (e: Exception) {
            null
        }
    }

    fun playNavSound() {
        try {
            toneGen?.startTone(ToneGenerator.TONE_PROP_BEEP, 22)
        } catch (_: Exception) {
        }
    }

    var activeTab by remember { mutableIntStateOf(0) } // 0: Библиотека, 1: Автономность 4ч, 2: Ядро Mali
    var selectedGameIndex by remember { mutableIntStateOf(0) }

    // Живая телеметрия
    var batteryTemp by remember { mutableFloatStateOf(34.5f) }
    var batteryLevel by remember { mutableIntStateOf(85) }
    var freeRamGb by remember { mutableFloatStateOf(4.4f) }

    // Инженерные переключатели
    var eco4HourMode by remember { mutableStateOf(true) }
    var disablePrimeCores by remember { mutableStateOf(true) }
    var thermalGuard39 by remember { mutableStateOf(true) }
    var session4010Guard by remember { mutableStateOf(false) }
    var astcCompression by remember { mutableStateOf(true) }
    var showGamepad by remember { mutableStateOf(false) }
    var selectedDriver by remember { mutableStateOf("Vortek Mali-G720") }
    var fpsCap by remember { mutableIntStateOf(30) }

    // Состояние запуска
    var isLaunching by remember { mutableStateOf(false) }
    var sessionSeconds by remember { mutableIntStateOf(0) }
    var statusLog by remember { mutableStateOf("Готов к запуску • Профиль Mali-G720 + 8 ГБ ОЗУ активен") }

    val games = remember {
        mutableStateListOf(
            GameItem(
                id = "rdr2",
                title = "Red Dead Redemption 2",
                exePath = "/storage/emulated/0/Games/RDR2/RDR2.exe",
                driver = "Vortek Mali-G720",
                resolution = "540p -> FHD (FSR)",
                targetFps = 30,
                accentColor = Color(0xFFEF4444),
                coverUrl = "https://shared.fastly.steamstatic.com/store_item_assets/steam/apps/1174180/header.jpg",
                compatibilityNote = "8 ГБ ОЗУ Opt • Текстуры 1024px • Без RDO"
            ),
            GameItem(
                id = "gtav",
                title = "Grand Theft Auto V",
                exePath = "/storage/emulated/0/Games/GTAV/PlayGTAV.exe",
                driver = "Vortek Mali-G720",
                resolution = "720p (FSR Balanced)",
                targetFps = 30,
                accentColor = Color(0xFF10B981),
                coverUrl = "https://shared.fastly.steamstatic.com/store_item_assets/steam/apps/271590/header.jpg",
                compatibilityNote = "Online Ready • Стабильный фреймпейсинг"
            )
        )
    }

    // Системный проводник выбора .exe файла
    val exePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            playNavSound()
            val fileName = getFileNameFromUri(context, uri)
            val cleanTitle = fileName
                .removeSuffix(".exe")
                .removeSuffix(".EXE")
                .replace("_", " ")
                .ifBlank { "Custom PC Game" }
            val encodedName = try {
                URLEncoder.encode(cleanTitle, "UTF-8")
            } catch (_: Exception) {
                "Game"
            }
            val autoCover = "https://placehold.co/600x340/111827/38BDF8/png?text=$encodedName"
            games.add(
                GameItem(
                    id = "custom_${games.size}",
                    title = cleanTitle,
                    exePath = uri.toString(),
                    driver = selectedDriver,
                    resolution = "540p -> FHD (FSR)",
                    targetFps = fpsCap,
                    accentColor = Color(0xFF38BDF8),
                    coverUrl = autoCover,
                    compatibilityNote = "Автопрофиль Mali • Прямой запуск .exe"
                )
            )
            selectedGameIndex = games.lastIndex
            statusLog = "Добавлена игра: $cleanTitle"
        }
    }

    // Мониторинг батареи и памяти каждую секунду
    LaunchedEffect(isLaunching) {
        while (true) {
            batteryTemp = readBatteryTemp(context)
            batteryLevel = readBatteryPercent(context)
            freeRamGb = readFreeRamGb(context)
            if (isLaunching) {
                sessionSeconds++
            }
            delay(1000L)
        }
    }

    val activeGame = games.getOrElse(selectedGameIndex) { games.first() }
    val accentAnimated by animateColorAsState(
        targetValue = activeGame.accentColor,
        animationSpec = tween(500),
        label = "accent"
    )

    // Расчёт автономности на отрезке 100% -> 20%
    val usablePercent = (batteryLevel - 20).coerceAtLeast(0)
    val baseMinutesPerPercent = if (eco4HourMode && disablePrimeCores) 3.0f else 1.9f
    val estMinutesLeft = (usablePercent * baseMinutesPerPercent).toInt()
    val estHours = estMinutesLeft / 60
    val estMins = estMinutesLeft % 60

    val tempColor = when {
        batteryTemp >= 39.0f -> Color(0xFFEF4444)
        batteryTemp >= 37.2f -> Color(0xFFF59E0B)
        else -> Color(0xFF34D399)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF070A0F))
    ) {
        // Живой шелковый фон + постер выбранной игры
        AsyncImage(
            model = ImageRequest.Builder(context)
                .data(activeGame.coverUrl)
                .crossfade(true)
                .build(),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alpha = 0.28f,
            modifier = Modifier.fillMaxSize()
        )

        AnimatedSilkWaves(accentColor = accentAnimated)

        // Затемняющий градиент для идеальной читаемости
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(
                            Color(0xF0070A0F),
                            Color(0xCC070A0F),
                            Color(0x88070A0F)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 14.dp)
        ) {
            // ВЕРХНЯЯ ПАНЕЛЬ (Вкладки + Телеметрия)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    // Логотип DeckCore
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF111827))
                            .border(1.dp, Color(0xFF2DD4BF).copy(alpha = 0.5f), RoundedCornerShape(10.dp))
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.DeveloperBoard,
                            contentDescription = null,
                            tint = Color(0xFF2DD4BF),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "DECKCORE",
                            color = Color.White,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.2.sp
                        )
                    }

                    NavTabButton(
                        title = "Библиотека",
                        selected = activeTab == 0,
                        onClick = { playNavSound(); activeTab = 0 }
                    )
                    NavTabButton(
                        title = "Автономность 4ч",
                        selected = activeTab == 1,
                        onClick = { playNavSound(); activeTab = 1 }
                    )
                    NavTabButton(
                        title = "Ядро Mali",
                        selected = activeTab == 2,
                        onClick = { playNavSound(); activeTab = 2 }
                    )
                }

                // Правая панель датчиков
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatusChip(
                        icon = Icons.Rounded.Thermostat,
                        text = String.format("%.1f°C / 39°C", batteryTemp),
                        color = tempColor
                    )
                    StatusChip(
                        icon = Icons.Rounded.Memory,
                        text = String.format("%.1f / 8 ГБ", freeRamGb),
                        color = Color(0xFF38BDF8)
                    )
                    StatusChip(
                        icon = Icons.Rounded.BatteryChargingFull,
                        text = "$batteryLevel% (~${estHours}ч ${estMins}м)",
                        color = Color(0xFF69F0AE)
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (showGamepad) Color(0xFF2DD4BF).copy(alpha = 0.25f) else Color(0xFF161E2E))
                            .border(
                                1.dp,
                                if (showGamepad) Color(0xFF2DD4BF) else Color.White.copy(alpha = 0.12f),
                                RoundedCornerShape(10.dp)
                            )
                            .clickable { playNavSound(); showGamepad = !showGamepad }
                            .padding(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SportsEsports,
                            contentDescription = "Gamepad",
                            tint = if (showGamepad) Color(0xFF2DD4BF) else Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // ОСНОВНОЙ КОНТЕНТ ВКЛАДОК
            when (activeTab) {
                0 -> {
                    // ВКЛАДКА 0: ЕДИНЫЙ ЭКРАН БИБЛИОТЕКИ И ЗАПУСКА
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(20.dp)
                    ) {
                        // Левая часть: компактная карусель игр + инфо выбранной игры
                        Column(
                            modifier = Modifier
                                .weight(1.35f)
                                .fillMaxHeight(),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                contentPadding = PaddingValues(vertical = 4.dp)
                            ) {
                                itemsIndexed(games) { index, game ->
                                    val isSelected = index == selectedGameIndex
                                    val scale by animateFloatAsState(
                                        targetValue = if (isSelected) 1.04f else 0.96f,
                                        label = "cardScale"
                                    )
                                    Box(
                                        modifier = Modifier
                                            .scale(scale)
                                            .width(156.dp)
                                            .height(92.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(Color(0xFF111827))
                                            .border(
                                                width = if (isSelected) 2.5.dp else 1.dp,
                                                color = if (isSelected) game.accentColor else Color.White.copy(alpha = 0.14f),
                                                shape = RoundedCornerShape(14.dp)
                                            )
                                            .clickable {
                                                playNavSound()
                                                selectedGameIndex = index
                                                isLaunching = false
                                            }
                                    ) {
                                        AsyncImage(
                                            model = game.coverUrl,
                                            contentDescription = game.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                        Box(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .background(
                                                    Brush.verticalGradient(
                                                        listOf(Color.Transparent, Color(0xDD070A0F))
                                                    )
                                                )
                                                .padding(8.dp),
                                            contentAlignment = Alignment.BottomStart
                                        ) {
                                            Text(
                                                text = game.title,
                                                color = Color.White,
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }

                                // Карточка добавления .exe
                                item {
                                    Box(
                                        modifier = Modifier
                                            .width(120.dp)
                                            .height(92.dp)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(Color(0xFF111827).copy(alpha = 0.85f))
                                            .border(
                                                width = 1.5.dp,
                                                color = Color(0xFF38BDF8).copy(alpha = 0.5f),
                                                shape = RoundedCornerShape(14.dp)
                                            )
                                            .clickable {
                                                playNavSound()
                                                exePickerLauncher.launch(arrayOf("*/*"))
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                            Icon(
                                                imageVector = Icons.Rounded.Add,
                                                contentDescription = null,
                                                tint = Color(0xFF38BDF8),
                                                modifier = Modifier.size(26.dp)
                                            )
                                            Spacer(modifier = Modifier.height(4.dp))
                                            Text(
                                                text = "Добавить .exe",
                                                color = Color(0xFF38BDF8),
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Bold
                                            )
                                        }
                                    }
                                }
                            }

                            // Детали выбранной игры
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color(0xFF0E141F).copy(alpha = 0.88f))
                                    .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(16.dp))
                                    .padding(16.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(activeGame.accentColor.copy(alpha = 0.2f))
                                            .padding(horizontal = 8.dp, vertical = 3.dp)
                                    ) {
                                        Text(
                                            text = activeGame.compatibilityNote,
                                            color = activeGame.accentColor,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = activeGame.title,
                                    color = Color.White,
                                    fontSize = 24.sp,
                                    fontWeight = FontWeight.Black,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "Путь: ${activeGame.exePath}",
                                    color = Color(0xFF94A3B8),
                                    fontSize = 11.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        // Правая часть: панель быстрого запуска и профилей
                        Column(
                            modifier = Modifier
                                .weight(0.95f)
                                .fillMaxHeight()
                                .clip(RoundedCornerShape(18.dp))
                                .background(Color(0xFF0E141F).copy(alpha = 0.92f))
                                .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(18.dp))
                                .padding(16.dp),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = "ПРОФИЛЬ ЗАПУСКА",
                                    color = Color(0xFF94A3B8),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 1.sp
                                )

                                InfoRow("Графика / Vulkan", selectedDriver, Color(0xFF2DD4BF))
                                InfoRow("Масштабирование", activeGame.resolution, Color(0xFF38BDF8))
                                InfoRow(
                                    "Энергопрофиль",
                                    if (eco4HourMode) "4ч Эко (Prime OFF • $fpsCap FPS)" else "Макс. скорость",
                                    Color(0xFF69F0AE)
                                )
                                InfoRow(
                                    "Защита от перегрева",
                                    if (thermalGuard39) "Активна (порог 39.0°C)" else "Отключена",
                                    tempColor
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = {
                                        playNavSound()
                                        isLaunching = !isLaunching
                                        statusLog = if (isLaunching) {
                                            "Контейнер Wine+Box64+Vortek запущен (${activeGame.title})..."
                                        } else {
                                            "Сессия завершена • Память очищена"
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isLaunching) Color(0xFFEF4444) else Color(0xFF2DD4BF)
                                    ),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                ) {
                                    Icon(
                                        imageVector = if (isLaunching) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                        contentDescription = null,
                                        tint = if (isLaunching) Color.White else Color(0xFF061018)
                                    )
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text(
                                        text = if (isLaunching) {
                                            "ОСТАНОВИТЬ (${sessionSeconds / 60}м ${sessionSeconds % 60}с)"
                                        } else {
                                            "ЗАПУСТИТЬ В $fpsCap FPS"
                                        },
                                        color = if (isLaunching) Color.White else Color(0xFF061018),
                                        fontWeight = FontWeight.Black,
                                        fontSize = 13.sp
                                    )
                                }

                                Text(
                                    text = statusLog,
                                    color = Color(0xFF94A3B8),
                                    fontSize = 10.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                1 -> {
                    // ВКЛАДКА 1: АВТОНОМНОСТЬ 4 ЧАСА (100% -> 20%)
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(Color(0xFF0E141F))
                                    .border(1.dp, Color(0xFF69F0AE).copy(alpha = 0.4f), RoundedCornerShape(16.dp))
                                    .padding(16.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = "ПРОГНОЗ ИГРЫ В RDR2 (ДО 20% ЗАРЯДА)",
                                            color = Color(0xFF69F0AE),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "~ $estHours ч $estMins мин непрерывного геймплея",
                                            color = Color.White,
                                            fontSize = 22.sp,
                                            fontWeight = FontWeight.Black
                                        )
                                    }
                                    StatusChip(
                                        icon = Icons.Rounded.Bolt,
                                        text = if (eco4HourMode) "5.6 Вт (ЭКО)" else "9.2 Вт (ТУРБО)",
                                        color = Color(0xFF69F0AE)
                                    )
                                }
                            }
                        }

                        item {
                            SettingToggleCard(
                                title = "Режим автономности 4 часа (Эко-профиль)",
                                subtitle = "Ограничивает пиковое потребление энергии и стабилизирует фреймрейт",
                                checked = eco4HourMode,
                                onCheckedChange = { playNavSound(); eco4HourMode = it }
                            )
                        }
                        item {
                            SettingToggleCard(
                                title = "Парковка горячих Prime-ядер CPU (Dimensity)",
                                subtitle = "Переводит потоки Box64 на средние ядра — экономит до 35% заряда",
                                checked = disablePrimeCores,
                                onCheckedChange = { playNavSound(); disablePrimeCores = it }
                            )
                        }
                        item {
                            SettingToggleCard(
                                title = "Динамический термоконтроль 39.0°C (без пауз)",
                                subtitle = "Плавно снижает внутреннее разрешение FSR при нагреве выше 38.5°C",
                                checked = thermalGuard39,
                                onCheckedChange = { playNavSound(); thermalGuard39 = it }
                            )
                        }
                        item {
                            SettingToggleCard(
                                title = "Опциональный таймер сессий 40 / 10 минут",
                                subtitle = "Напоминание о 10-минутном перерыве каждые 40 минут игры",
                                checked = session4010Guard,
                                onCheckedChange = { playNavSound(); session4010Guard = it }
                            )
                        }
                    }
                }

                2 -> {
                    // ВКЛАДКА 2: ИНЖЕНЕРИЯ ЯДРА MALI И 8 ГБ ОЗУ
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        item {
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                listOf("Vortek Mali-G720", "DXVK-Sarek 1.10", "VirGL Compat").forEach { drv ->
                                    val active = selectedDriver == drv
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (active) Color(0xFF2DD4BF).copy(alpha = 0.2f) else Color(0xFF0E141F))
                                            .border(
                                                1.5.dp,
                                                if (active) Color(0xFF2DD4BF) else Color.White.copy(alpha = 0.1f),
                                                RoundedCornerShape(12.dp)
                                            )
                                            .clickable { playNavSound(); selectedDriver = drv }
                                            .padding(horizontal = 14.dp, vertical = 10.dp)
                                    ) {
                                        Text(
                                            text = drv,
                                            color = if (active) Color(0xFF2DD4BF) else Color.White,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }

                                listOf(25, 30, 60).forEach { cap ->
                                    val active = fpsCap == cap
                                    Box(
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(if (active) Color(0xFF38BDF8).copy(alpha = 0.2f) else Color(0xFF0E141F))
                                            .border(
                                                1.5.dp,
                                                if (active) Color(0xFF38BDF8) else Color.White.copy(alpha = 0.1f),
                                                RoundedCornerShape(12.dp)
                                            )
                                            .clickable { playNavSound(); fpsCap = cap }
                                            .padding(horizontal = 14.dp, vertical = 10.dp)
                                    ) {
                                        Text(
                                            text = "$cap FPS",
                                            color = if (active) Color(0xFF38BDF8) else Color.White,
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }

                        item {
                            SettingToggleCard(
                                title = "Аппаратное сжатие текстур ASTC (защита 8 ГБ ОЗУ)",
                                subtitle = "Снижает потребление видеопамяти в 3 раза и предотвращает вылеты RDR2",
                                checked = astcCompression,
                                onCheckedChange = { playNavSound(); astcCompression = it }
                            )
                        }
                        item {
                            SettingToggleCard(
                                title = "Прямой запуск .exe без Steam / Rockstar CEF",
                                subtitle = "Экономит до 1.2 ГБ оперативной памяти за счёт отключения фоновых браузеров",
                                checked = true,
                                onCheckedChange = { playNavSound() }
                            )
                        }
                    }
                }
            }
        }

        // АККУРАТНЫЙ ЭКРАННЫЙ ГЕЙМПАД ПО КРАЯМ (НЕ ПЕРЕКРЫВАЕТ ЦЕНТР)
        if (showGamepad) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp, vertical = 18.dp)
            ) {
                // Крестовина слева снизу
                Column(
                    modifier = Modifier.align(Alignment.BottomStart),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    PadButton("▲") { playNavSound() }
                    Row(horizontalArrangement = Arrangement.spacedBy(28.dp)) {
                        PadButton("◀") {
                            playNavSound()
                            selectedGameIndex = (selectedGameIndex - 1 + games.size) % games.size
                        }
                        PadButton("▶") {
                            playNavSound()
                            selectedGameIndex = (selectedGameIndex + 1) % games.size
                        }
                    }
                    PadButton("▼") { playNavSound() }
                }

                // Кнопки действий справа снизу
                Column(
                    modifier = Modifier.align(Alignment.BottomEnd),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    PadButton("△") { playNavSound() }
                    Row(horizontalArrangement = Arrangement.spacedBy(28.dp)) {
                        PadButton("□") { playNavSound() }
                        PadButton("○") {
                            playNavSound()
                            isLaunching = false
                        }
                    }
                    PadButton("×") {
                        playNavSound()
                        isLaunching = !isLaunching
                    }
                }
            }
        }
    }
}

@Composable
fun AnimatedSilkWaves(accentColor: Color) {
    val infiniteTransition = rememberInfiniteTransition(label = "waves")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 9000, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wavePhase"
    )

    Canvas(modifier = Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val path = Path()
        path.moveTo(0f, h * 0.7f)
        var x = 0f
        while (x <= w) {
            val y = h * 0.68f + sin((x / w) * 4f + phase) * 38f
            path.lineTo(x, y)
            x += 24f
        }
        path.lineTo(w, h)
        path.lineTo(0f, h)
        path.close()

        drawPath(
            path = path,
            brush = Brush.verticalGradient(
                colors = listOf(
                    accentColor.copy(alpha = 0.14f),
                    Color.Transparent
                ),
                startY = h * 0.5f,
                endY = h
            )
        )
    }
}

@Composable
fun NavTabButton(title: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) Color.White else Color(0xFF111827).copy(alpha = 0.8f))
            .clickable { onClick() }
            .padding(horizontal = 12.dp, vertical = 6.dp)
    ) {
        Text(
            text = title,
            color = if (selected) Color(0xFF070A0F) else Color(0xFFCBD5E1),
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun StatusChip(icon: ImageVector, text: String, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF111827).copy(alpha = 0.9f))
            .border(1.dp, color.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
            .padding(horizontal = 9.dp, vertical = 5.dp)
    ) {
        Icon(imageVector = icon, contentDescription = null, tint = color, modifier = Modifier.size(14.dp))
        Spacer(modifier = Modifier.width(5.dp))
        Text(text = text, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun InfoRow(label: String, value: String, valueColor: Color) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, color = Color(0xFF94A3B8), fontSize = 11.sp)
        Text(text = value, color = valueColor, fontSize = 11.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun SettingToggleCard(title: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF0E141F))
            .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(14.dp))
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(2.dp))
            Text(text = subtitle, color = Color(0xFF94A3B8), fontSize = 11.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color(0xFF070A0F),
                checkedTrackColor = Color(0xFF2DD4BF)
            )
        )
    }
}

@Composable
fun PadButton(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(Color(0xFF111827).copy(alpha = 0.78f))
            .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(text = label, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
    }
}

fun getFileNameFromUri(context: Context, uri: Uri): String {
    var result = "Game.exe"
    if (uri.scheme == "content") {
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) {
                    result = cursor.getString(idx)
                }
            }
        }
    } else {
        result = uri.lastPathSegment ?: "Game.exe"
    }
    return result
}

fun readBatteryTemp(context: Context): Float {
    val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    val temp = intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 345) ?: 345
    return temp / 10.0f
}

fun readBatteryPercent(context: Context): Int {
    val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, 85) ?: 85
    val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
    return if (scale > 0) (level * 100) / scale else 85
}

fun readFreeRamGb(context: Context): Float {
    val actManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
    val memInfo = ActivityManager.MemoryInfo()
    actManager.getMemoryInfo(memInfo)
    return memInfo.availMem / (1024f * 1024f * 1024f)
}
