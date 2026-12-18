package com.deckcore.emu

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.BitmapFactory
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.BatteryManager
import android.os.Bundle
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

data class ConsoleGameItem(
    val id: String,
    val title: String,
    val badge: String,
    val description: String,
    val sizeInfo: String,
    val targetFps: Int,
    val iconAsset: String,
    val bgAsset: String,
    val glowColor: Color
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Полноэкранный режим без системной шторки и боковых полос (Immersive Sticky)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.hide(WindowInsetsCompat.Type.systemBars())
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE

        setContent {
            DeckCoreConsoleApp()
        }
    }
}

@Composable
fun DeckCoreConsoleApp() {
    val context = LocalContext.current
    val focusRequester = remember { FocusRequester() }
    val toneGen = remember {
        try { ToneGenerator(AudioManager.STREAM_SYSTEM, 45) } catch (e: Exception) { null }
    }

    fun playNavSound() {
        try { toneGen?.startTone(ToneGenerator.TONE_PROP_BEEP, 22) } catch (_: Exception) {}
    }

    fun playConfirmSound() {
        try { toneGen?.startTone(ToneGenerator.TONE_PROP_ACK, 40) } catch (_: Exception) {}
    }

    // Состояния интерфейса
    var topSection by remember { mutableIntStateOf(0) } // 0 = Игры, 1 = Мультимедиа, 2 = Настройки
    var selectedGameIdx by remember { mutableIntStateOf(0) }
    var settingsCatIdx by remember { mutableIntStateOf(0) }

    // Телеметрия и настройки эмулятора
    var batteryTemp by remember { mutableFloatStateOf(34.0f) }
    var batteryPct by remember { mutableIntStateOf(80) }
    var freeRamGb by remember { mutableFloatStateOf(4.2f) }
    var clockStr by remember { mutableStateOf("14:20") }

    var thermalLimit39 by remember { mutableStateOf(true) }
    var session4010 by remember { mutableStateOf(true) }
    var fsrUpscale by remember { mutableStateOf(true) }
    var virtualPad by remember { mutableStateOf(false) }
    var isRunning by remember { mutableStateOf(false) }
    var runSec by remember { mutableIntStateOf(0) }

    val games = remember {
        listOf(
            ConsoleGameItem(
                id = "rdr2",
                title = "Red Dead Redemption 2",
                badge = "MALI-G720 • FSR 600P • 30 FPS LOCK",
                description = "Сюжетная кампания • Сжатый образ 60 ГБ • Кэш шейдеров предзагружен",
                sizeInfo = "60.2 ГБ",
                targetFps = 30,
                iconAsset = "icon_rdr2.png",
                bgAsset = "bg_rdr2.png",
                glowColor = Color(0xFFB71C1C)
            ),
            ConsoleGameItem(
                id = "gtav",
                title = "Grand Theft Auto V",
                badge = "ONLINE READY • DXVK-MALI • 60 FPS",
                description = "Полная версия с поддержкой онлайна • Оптимизация под 8 ГБ ОЗУ",
                sizeInfo = "70.0 ГБ",
                targetFps = 60,
                iconAsset = "icon_gtav.png",
                bgAsset = "bg_gtav.png",
                glowColor = Color(0xFF1B5E20)
            ),
            ConsoleGameItem(
                id = "library",
                title = "Библиотека игр и .exe",
                badge = "DECKCORE HUB • AUTO-COVERS",
                description = "Сканер папок, автозагрузка обложек и настройка профилей Vulkan",
                sizeInfo = "107 ГБ свободно",
                targetFps = 30,
                iconAsset = "",
                bgAsset = "",
                glowColor = Color(0xFF0D47A1)
            )
        )
    }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    LaunchedEffect(isRunning) {
        val fmt = SimpleDateFormat("HH:mm", Locale.getDefault())
        while (true) {
            val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            batteryTemp = (intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 340) ?: 340) / 10.0f
            batteryPct = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, 80) ?: 80
            freeRamGb = readFreeRamGb(context)
            clockStr = fmt.format(Date())
            if (isRunning) runSec++
            delay(1000L)
        }
    }

    val currentGame = games[selectedGameIdx]
    val bgBitmap = remember(currentGame.bgAsset) { loadBitmapFromAssets(context, currentGame.bgAsset) }

    // Обработка физических кнопок и геймпада
    fun moveLeft() {
        playNavSound()
        if (topSection == 0 && selectedGameIdx > 0) selectedGameIdx--
        else if (topSection > 0) topSection--
    }

    fun moveRight() {
        playNavSound()
        if (topSection == 0 && selectedGameIdx < games.size - 1) selectedGameIdx++
        else if (topSection < 2) topSection++
    }

    fun moveUp() {
        playNavSound()
        if (topSection == 2 && settingsCatIdx > 0) settingsCatIdx--
        else if (topSection > 0) topSection = 0
    }

    fun moveDown() {
        playNavSound()
        if (topSection == 2 && settingsCatIdx < 4) settingsCatIdx++
    }

    fun pressAction() {
        playConfirmSound()
        if (topSection == 0) {
            isRunning = !isRunning
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF05070B))
            .focusRequester(focusRequester)
            .focusable()
            .onKeyEvent { event ->
                if (event.nativeKeyEvent.action == KeyEvent.ACTION_DOWN) {
                    when (event.nativeKeyEvent.keyCode) {
                        KeyEvent.KEYCODE_DPAD_LEFT -> { moveLeft(); true }
                        KeyEvent.KEYCODE_DPAD_RIGHT -> { moveRight(); true }
                        KeyEvent.KEYCODE_DPAD_UP -> { moveUp(); true }
                        KeyEvent.KEYCODE_DPAD_DOWN -> { moveDown(); true }
                        KeyEvent.KEYCODE_BUTTON_A, KeyEvent.KEYCODE_ENTER -> { pressAction(); true }
                        KeyEvent.KEYCODE_BUTTON_B, KeyEvent.KEYCODE_ESCAPE -> {
                            if (topSection != 0) { topSection = 0; playNavSound(); true } else false
                        }
                        else -> false
                    }
                } else false
            }
    ) {
        // 1. Живой анимированный фон (как волны/частицы в XMB и консольных меню)
        AnimatedAmbientBackdrop(
            bgBitmap = if (topSection == 0) bgBitmap else null,
            accentColor = if (topSection == 0) currentGame.glowColor else Color(0xFF1565C0)
        )

        // 2. Основной слой интерфейса
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 36.dp, vertical = 22.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Верхняя системная панель (чистая, без нагромождения текста)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Вкладки слева: Игры | Мультимедиа
                Row(
                    horizontalArrangement = Arrangement.spacedBy(28.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    listOf("Игры", "Мультимедиа").forEachIndexed { idx, label ->
                        val active = topSection == idx
                        Text(
                            text = label,
                            color = if (active) Color.White else Color.White.copy(alpha = 0.5f),
                            fontSize = 18.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            modifier = Modifier.clickable {
                                playNavSound()
                                topSection = idx
                            }
                        )
                    }
                }

                // Справа: компактная телеметрия + иконки как на консоли
                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val tempColor = when {
                        batteryTemp >= 39.0f -> Color(0xFFFF5252)
                        batteryTemp >= 37.5f -> Color(0xFFFFD740)
                        else -> Color(0xFF69F0AE)
                    }

                    // Компактные чипы температуры и ОЗУ
                    StatusChip(
                        icon = Icons.Rounded.Thermostat,
                        text = String.format("%.1f°C", batteryTemp),
                        tint = tempColor
                    )
                    StatusChip(
                        icon = Icons.Rounded.Memory,
                        text = String.format("%.1f ГБ", freeRamGb),
                        tint = Color.White
                    )

                    // Иконка экранного геймпада
                    TopIconButton(
                        icon = Icons.Rounded.SportsEsports,
                        active = virtualPad,
                        onClick = { playNavSound(); virtualPad = !virtualPad }
                    )

                    // Иконка системных настроек (открывает полноценное меню настроек как в видео)
                    TopIconButton(
                        icon = Icons.Rounded.Settings,
                        active = topSection == 2,
                        onClick = {
                            playNavSound()
                            topSection = if (topSection == 2) 0 else 2
                        }
                    )

                    // Аватар профиля
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(Color(0xFF2979FF), Color(0xFF00E5FF)))),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("D", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Black)
                    }

                    // Батарея и часы в одну ровную строку
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.BatteryChargingFull,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "$batteryPct%   $clockStr",
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1
                        )
                    }
                }
            }

            // Центральная область с плавной сменой экранов
            AnimatedContent(
                targetState = topSection,
                transitionSpec = { fadeIn(tween(260)) togetherWith fadeOut(tween(200)) },
                modifier = Modifier.weight(1f),
                label = "screen_switch"
            ) { section ->
                when (section) {
                    0 -> GamesHomeSection(
                        context = context,
                        games = games,
                        selectedIdx = selectedGameIdx,
                        isRunning = isRunning,
                        runSec = runSec,
                        batteryTemp = batteryTemp,
                        onSelectGame = { idx ->
                            playNavSound()
                            selectedGameIdx = idx
                        },
                        onPlayToggle = {
                            playConfirmSound()
                            isRunning = !isRunning
                        }
                    )
                    1 -> MediaHubSection()
                    2 -> SettingsMenuSection(
                        selectedCat = settingsCatIdx,
                        onSelectCat = { playNavSound(); settingsCatIdx = it },
                        thermalLimit39 = thermalLimit39,
                        onToggleThermal = { playConfirmSound(); thermalLimit39 = !thermalLimit39 },
                        session4010 = session4010,
                        onToggleSession = { playConfirmSound(); session4010 = !session4010 },
                        fsrUpscale = fsrUpscale,
                        onToggleFsr = { playConfirmSound(); fsrUpscale = !fsrUpscale },
                        virtualPad = virtualPad,
                        onTogglePad = { playConfirmSound(); virtualPad = !virtualPad },
                        onBack = { playNavSound(); topSection = 0 }
                    )
                }
            }
        }

        // 3. Полупрозрачный экранный геймпад (не перекрывает текст)
        if (virtualPad) {
            ConsoleVirtualController(
                onUp = { moveUp() },
                onDown = { moveDown() },
                onLeft = { moveLeft() },
                onRight = { moveRight() },
                onConfirm = { pressAction() },
                onBack = {
                    playNavSound()
                    if (topSection != 0) topSection = 0 else virtualPad = false
                }
            )
        }
    }
}

@Composable
fun AnimatedAmbientBackdrop(bgBitmap: ImageBitmap?, accentColor: Color) {
    val infiniteTransition = rememberInfiniteTransition(label = "waves")
    val phase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(9000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wave_phase"
    )

    Box(modifier = Modifier.fillMaxSize()) {
        Crossfade(targetState = bgBitmap, animationSpec = tween(500), label = "art_crossfade") { bmp ->
            if (bmp != null) {
                Image(
                    bitmap = bmp,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.radialGradient(
                                colors = listOf(accentColor.copy(alpha = 0.55f), Color(0xFF05070B)),
                                radius = 1400f
                            )
                        )
                )
            }
        }

        // Кинематографичная виньетка и затемнение слева под текст
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0.0f to Color(0xEB05070B),
                        0.50f to Color(0x9905070B),
                        1.0f to Color(0x3305070B)
                    )
                )
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color(0xAA05070B),
                        0.25f to Color.Transparent,
                        0.72f to Color(0xAA05070B),
                        1.0f to Color(0xF005070B)
                    )
                )
        )

        // Тонкие светящиеся шелковые волны на фоне (как в меню консоли)
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            for (line in 0..2) {
                val path = Path()
                val baseY = h * (0.58f + line * 0.06f)
                path.moveTo(0f, baseY)
                var x = 0f
                while (x <= w) {
                    val y = baseY + sin((x / w) * 4f + phase + line * 0.9f) * 26f +
                            cos((x / w) * 2.5f - phase * 0.7f) * 14f
                    path.lineTo(x, y)
                    x += 24f
                }
                drawPath(
                    path = path,
                    color = Color.White.copy(alpha = 0.06f - line * 0.015f),
                    style = Stroke(width = 2.dp.toPx())
                )
            }
        }
    }
}

@Composable
fun GamesHomeSection(
    context: Context,
    games: List<ConsoleGameItem>,
    selectedIdx: Int,
    isRunning: Boolean,
    runSec: Int,
    batteryTemp: Float,
    onSelectGame: (Int) -> Unit,
    onPlayToggle: () -> Unit
) {
    val active = games[selectedIdx]

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 12.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        // Ряд плиток игр
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            itemsIndexed(games) { idx, item ->
                val isSelected = idx == selectedIdx
                val cardSize by animateDpAsState(
                    targetValue = if (isSelected) 128.dp else 88.dp,
                    animationSpec = spring(dampingRatio = 0.75f, stiffness = 350f),
                    label = "card_anim"
                )
                val bmp = remember(item.iconAsset) { loadBitmapFromAssets(context, item.iconAsset) }

                Box(
                    modifier = Modifier
                        .size(cardSize)
                        .clip(RoundedCornerShape(22.dp))
                        .background(Color(0xFF141923))
                        .border(
                            width = if (isSelected) 3.dp else 1.dp,
                            color = if (isSelected) Color.White else Color.White.copy(alpha = 0.22f),
                            shape = RoundedCornerShape(22.dp)
                        )
                        .clickable { onSelectGame(idx) },
                    contentAlignment = Alignment.Center
                ) {
                    if (bmp != null) {
                        Image(
                            bitmap = bmp,
                            contentDescription = item.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                imageVector = Icons.Rounded.GridView,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(30.dp)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text("Библиотека", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // Информация об активной игре и кнопки снизу
        Column(modifier = Modifier.fillMaxWidth()) {
            Text(
                text = active.badge,
                color = Color(0xFF64B5F6),
                fontSize = 11.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.5.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = active.title,
                color = Color.White,
                fontSize = 34.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "${active.description}  •  ${active.sizeInfo}",
                color = Color.White.copy(alpha = 0.78f),
                fontSize = 13.sp
            )

            Spacer(modifier = Modifier.height(20.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = onPlayToggle,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = Color.Black
                        ),
                        shape = CircleShape,
                        modifier = Modifier
                            .height(48.dp)
                            .width(210.dp)
                    ) {
                        Text(
                            text = if (isRunning) "Остановить (${runSec / 60} мин)" else "Играть",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.16f))
                            .clickable { },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.MoreHoriz, contentDescription = null, tint = Color.White)
                    }
                }

                Text(
                    text = if (batteryTemp >= 39.0f) "⚠ Достигнут порог 39°C — включен авто-FSR"
                           else "Vortek Mali Vulkan • Готов к работе",
                    color = if (batteryTemp >= 39.0f) Color(0xFFFF5252) else Color.White.copy(alpha = 0.65f),
                    fontSize = 12.sp
                )
            }
        }
    }
}

@Composable
fun SettingsMenuSection(
    selectedCat: Int,
    onSelectCat: (Int) -> Unit,
    thermalLimit39: Boolean,
    onToggleThermal: () -> Unit,
    session4010: Boolean,
    onToggleSession: () -> Unit,
    fsrUpscale: Boolean,
    onToggleFsr: () -> Unit,
    virtualPad: Boolean,
    onTogglePad: () -> Unit,
    onBack: () -> Unit
) {
    val categories = listOf(
        Pair("Термоконтроль и батарея", Icons.Rounded.Thermostat),
        Pair("Графика и драйвер Mali", Icons.Rounded.GraphicEq),
        Pair("Память и сжатие (8 ГБ ОЗУ)", Icons.Rounded.Memory),
        Pair("Управление и геймпад", Icons.Rounded.SportsEsports),
        Pair("Обложки и библиотека", Icons.Rounded.PhotoLibrary)
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(top = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Настройки DeckCore",
                color = Color.White,
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold
            )
            TextButton(onClick = onBack) {
                Text("← Назад к играм", color = Color(0xFF64B5F6), fontSize = 14.sp)
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            // Левый список категорий (как в системных настройках консоли)
            LazyColumn(
                modifier = Modifier.width(270.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                itemsIndexed(categories) { idx, (name, icon) ->
                    val active = idx == selectedCat
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (active) Color.White.copy(alpha = 0.14f) else Color.Transparent)
                            .border(
                                width = if (active) 1.5.dp else 0.dp,
                                color = if (active) Color.White else Color.Transparent,
                                shape = RoundedCornerShape(12.dp)
                            )
                            .clickable { onSelectCat(idx) }
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                        Text(
                            text = name,
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }

            // Правая панель параметров выбранной категории
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color.White.copy(alpha = 0.06f))
                    .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(18.dp))
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                when (selectedCat) {
                    0 -> {
                        SettingSwitchRow(
                            title = "Лимит нагрева батареи 39.0°C",
                            subtitle = "Автоматически снижает нагрузку на GPU при приближении к 39°C без вылетов",
                            checked = thermalLimit39,
                            onToggle = onToggleThermal
                        )
                        SettingSwitchRow(
                            title = "Таймер бережных сессий 40 / 10",
                            subtitle = "Напоминание об отдыхе через 40 минут игры для сохранения ресурса батареи",
                            checked = session4010,
                            onToggle = onToggleSession
                        )
                    }
                    1 -> {
                        SettingSwitchRow(
                            title = "Апскейлинг AMD FSR (600p → FHD+)",
                            subtitle = "Повышает чёткость и сохраняет стабильные 30 FPS на чипах Mali-G720",
                            checked = fsrUpscale,
                            onToggle = onToggleFsr
                        )
                        SettingInfoRow("Активный враппер", "Vortek Vulkan Layer + DXVK-Mali 2.4")
                    }
                    2 -> {
                        SettingInfoRow("Профиль памяти", "8 ГБ ОЗУ (агрессивная очистка кэша текстур + ASTC)")
                        SettingInfoRow("Поддержка сжатых образов", "SquashFS / Zstd (RDR2 ~60 ГБ)")
                    }
                    3 -> {
                        SettingSwitchRow(
                            title = "Экранный контроллер DualSense",
                            subtitle = "Полупрозрачные кнопки поверх интерфейса и игры",
                            checked = virtualPad,
                            onToggle = onTogglePad
                        )
                        SettingInfoRow("Физические геймпады", "Поддержка DualSense, Xbox и USB/Bluetooth (D-Pad + X/O)")
                    }
                    4 -> {
                        SettingInfoRow("Автопоиск обложек", "Включён (SteamGridDB / RAWG API по названию .exe)")
                        SettingInfoRow("Локальный кэш артов", "Сохраняется автоматически при добавлении игры")
                    }
                }
            }
        }
    }
}

@Composable
fun MediaHubSection() {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.CenterStart) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "Мультимедиа и захваты",
                color = Color.White,
                fontSize = 28.sp,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Здесь будут отображаться ваши скриншоты из RDR2 и GTA V, записи геймплея и статистика сессий.",
                color = Color.White.copy(alpha = 0.7f),
                fontSize = 14.sp
            )
        }
    }
}

@Composable
fun SettingSwitchRow(title: String, subtitle: String, checked: Boolean, onToggle: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = 0.05f))
            .clickable { onToggle() }
            .padding(14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(text = title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
            Spacer(modifier = Modifier.height(2.dp))
            Text(text = subtitle, color = Color.White.copy(alpha = 0.65f), fontSize = 12.sp)
        }
        Switch(checked = checked, onCheckedChange = { onToggle() })
    }
}

@Composable
fun SettingInfoRow(title: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = 0.05f))
            .padding(14.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
        Text(text = value, color = Color(0xFF64B5F6), fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun StatusChip(icon: ImageVector, text: String, tint: Color) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.10f))
            .padding(horizontal = 10.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(14.dp))
        Text(text = text, color = tint, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
    }
}

@Composable
fun TopIconButton(icon: ImageVector, active: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(if (active) Color.White else Color.White.copy(alpha = 0.12f))
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = if (active) Color.Black else Color.White,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
fun ConsoleVirtualController(
    onUp: () -> Unit,
    onDown: () -> Unit,
    onLeft: () -> Unit,
    onRight: () -> Unit,
    onConfirm: () -> Unit,
    onBack: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 18.dp)
    ) {
        // Крестовина слева снизу (не перекрывает карточки сверху)
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .padding(bottom = 58.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            PadGlassBtn("▲", onClick = onUp)
            Row(horizontalArrangement = Arrangement.spacedBy(26.dp)) {
                PadGlassBtn("◀", onClick = onLeft)
                PadGlassBtn("▶", onClick = onRight)
            }
            PadGlassBtn("▼", onClick = onDown)
        }

        // Кнопки действий справа снизу
        Column(
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(bottom = 58.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            PadGlassBtn("△", onClick = {})
            Row(horizontalArrangement = Arrangement.spacedBy(26.dp)) {
                PadGlassBtn("□", onClick = {})
                PadGlassBtn("○", onClick = onBack)
            }
            PadGlassBtn("✕", onClick = onConfirm)
        }
    }
}

@Composable
fun PadGlassBtn(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.10f))
            .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(text = label, color = Color.White.copy(alpha = 0.75f), fontSize = 14.sp, fontWeight = FontWeight.Bold)
    }
}

fun loadBitmapFromAssets(context: Context, name: String): ImageBitmap? {
    if (name.isBlank()) return null
    return try {
        context.assets.open(name).use { BitmapFactory.decodeStream(it)?.asImageBitmap() }
    } catch (_: Exception) {
        null
    }
}

fun readFreeRamGb(context: Context): Float {
    val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
    val info = ActivityManager.MemoryInfo()
    am.getMemoryInfo(info)
    return info.availMem / (1024f * 1024f * 1024f)
}
