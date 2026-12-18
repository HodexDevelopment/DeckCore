package com.deckcore.emu

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.BitmapFactory
import android.os.BatteryManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class Ps5GameEntry(
    val id: String,
    val title: String,
    val subtitle: String,
    val tag: String,
    val targetFps: Int,
    val iconAssetName: String,
    val bgAssetName: String,
    val fallbackTop: Color,
    val accent: Color
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            Ps5ProDashboard()
        }
    }
}

@Composable
fun Ps5ProDashboard() {
    val context = LocalContext.current
    var batteryTemp by remember { mutableFloatStateOf(34.0f) }
    var batteryPct by remember { mutableIntStateOf(85) }
    var freeRamGb by remember { mutableFloatStateOf(4.4f) }
    var timeStr by remember { mutableStateOf("13:45") }

    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedIdx by remember { mutableIntStateOf(0) }
    var guard4010 by remember { mutableStateOf(true) }
    var showVirtualPad by remember { mutableStateOf(false) }
    var isPlaying by remember { mutableStateOf(false) }
    var playSeconds by remember { mutableIntStateOf(0) }

    val games = remember {
        listOf(
            Ps5GameEntry(
                id = "rdr2",
                title = "Red Dead Redemption 2",
                subtitle = "Сюжет • Сжатый образ 60 ГБ • Mali-G720 Vortek + FSR 600p",
                tag = "PS5 / PC • 30 FPS LOCK",
                targetFps = 30,
                iconAssetName = "icon_rdr2.png",
                bgAssetName = "bg_rdr2.png",
                fallbackTop = Color(0xFF7A1212),
                accent = Color(0xFFFF5252)
            ),
            Ps5GameEntry(
                id = "gtav",
                title = "Grand Theft Auto V",
                subtitle = "Online Ready • 70 ГБ • DXVK-Mali Balanced",
                tag = "PS5 / PC • 60 FPS CAP",
                targetFps = 60,
                iconAssetName = "icon_gtav.png",
                bgAssetName = "bg_gtav.png",
                fallbackTop = Color(0xFF134E32),
                accent = Color(0xFF69F0AE)
            ),
            Ps5GameEntry(
                id = "add",
                title = "Библиотека и добавление .exe",
                subtitle = "Автонастройка Vulkan-враппера и кэша шейдеров",
                tag = "SYSTEM • DECKCORE",
                targetFps = 30,
                iconAssetName = "",
                bgAssetName = "",
                fallbackTop = Color(0xFF102A4C),
                accent = Color(0xFF40C4FF)
            )
        )
    }

    LaunchedEffect(isPlaying) {
        val fmt = SimpleDateFormat("HH:mm", Locale.getDefault())
        while (true) {
            val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            batteryTemp = (intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 340) ?: 340) / 10.0f
            batteryPct = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, 85) ?: 85
            freeRamGb = getFreeRam(context)
            timeStr = fmt.format(Date())
            if (isPlaying) playSeconds++
            delay(1000L)
        }
    }

    val activeGame = games[selectedIdx]
    val bgBitmap = remember(activeGame.bgAssetName) { loadAssetBitmap(context, activeGame.bgAssetName) }

    Box(modifier = Modifier.fillMaxSize().background(Color(0xFF07090D))) {
        // Полноэкранный фон выбранной игры с плавной сменой
        Crossfade(targetState = bgBitmap, animationSpec = tween(450), label = "bg_fade") { bmp ->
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
                                listOf(activeGame.fallbackTop, Color(0xFF07090D)),
                                radius = 1300f
                            )
                        )
                )
            }
        }

        // Кинематографичное затемнение слева и снизу как на PS5, чтобы текст и кнопки читались идеально
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0.0f to Color(0xE606080C),
                        0.55f to Color(0x8806080C),
                        1.0f to Color(0x2206080C)
                    )
                )
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color(0xAA06080C),
                        0.3f to Color.Transparent,
                        0.75f to Color(0x9906080C),
                        1.0f to Color(0xEE06080C)
                    )
                )
        )

        // Основной интерфейс PS5
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 32.dp, vertical = 18.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Верхний бар PS5 + наша телеметрия
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(26.dp)) {
                    listOf("Игры", "Мультимедиа", "Настройки").forEachIndexed { i, name ->
                        Text(
                            text = name,
                            color = if (selectedTab == i) Color.White else Color(0xFF9AA4B2),
                            fontSize = 16.sp,
                            fontWeight = if (selectedTab == i) FontWeight.Bold else FontWeight.Normal,
                            modifier = Modifier.clickable { selectedTab = i }
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val tempColor = when {
                        batteryTemp >= 39.0f -> Color(0xFFFF5252)
                        batteryTemp >= 37.5f -> Color(0xFFFFD740)
                        else -> Color(0xFF69F0AE)
                    }
                    GlassPill(String.format("%.1f°C / 39°C", batteryTemp), tempColor)
                    GlassPill(String.format("ОЗУ %.1f ГБ", freeRamGb), Color.White)
                    GlassPill(
                        text = if (guard4010) "40/10 ВКЛ" else "40/10 ВЫКЛ",
                        color = if (guard4010) Color(0xFF69F0AE) else Color(0xFFB0B8C4),
                        onClick = { guard4010 = !guard4010 }
                    )
                    GlassPill(
                        text = if (showVirtualPad) "Геймпад: ВКЛ" else "Геймпад: ВЫКЛ",
                        color = if (showVirtualPad) Color(0xFF40C4FF) else Color.White,
                        onClick = { showVirtualPad = !showVirtualPad }
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "$batteryPct%  $timeStr",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // Верхний ряд квадратных плиток PS5 + описание выбранной игры
            Column(modifier = Modifier.fillMaxWidth()) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    itemsIndexed(games) { index, item ->
                        val isSelected = index == selectedIdx
                        val sizeDp by animateDpAsState(
                            targetValue = if (isSelected) 122.dp else 86.dp,
                            animationSpec = tween(220),
                            label = "tile_size"
                        )
                        val iconBmp = remember(item.iconAssetName) { loadAssetBitmap(context, item.iconAssetName) }

                        Box(
                            modifier = Modifier
                                .size(sizeDp)
                                .clip(RoundedCornerShape(22.dp))
                                .background(Color(0xFF161B24))
                                .border(
                                    width = if (isSelected) 3.dp else 1.dp,
                                    color = if (isSelected) Color.White else Color.White.copy(alpha = 0.25f),
                                    shape = RoundedCornerShape(22.dp)
                                )
                                .clickable { selectedIdx = index },
                            contentAlignment = Alignment.Center
                        ) {
                            if (iconBmp != null) {
                                Image(
                                    bitmap = iconBmp,
                                    contentDescription = item.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Text(
                                    text = "+ EXE",
                                    color = Color.White,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                Text(
                    text = activeGame.tag,
                    color = activeGame.accent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.4.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = activeGame.title,
                    color = Color.White,
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = activeGame.subtitle,
                    color = Color(0xFFD0D7DE),
                    fontSize = 13.sp
                )
            }

            // Нижняя панель PS5: белая овальная кнопка «Играть» + троеточие
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Button(
                        onClick = { isPlaying = !isPlaying },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = Color.Black
                        ),
                        shape = CircleShape,
                        modifier = Modifier
                            .height(46.dp)
                            .width(200.dp)
                    ) {
                        Text(
                            text = if (isPlaying) "Стоп (${playSeconds / 60} мин)" else "Играть",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.18f))
                            .clickable { },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = "•••", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }

                Text(
                    text = if (batteryTemp >= 39.0f) "⚠ Порог 39°C: активен FSR-сброс разрешения" else "DeckCore Mali Engine • Готов к запуску",
                    color = if (batteryTemp >= 39.0f) Color(0xFFFF5252) else Color(0xFFB0B8C4),
                    fontSize = 12.sp
                )
            }
        }

        // Оверлей экранного геймпада в стиле DualSense (как на видео PS5 Simulator)
        if (showVirtualPad) {
            DualSenseOverlay(onSelectPress = { isPlaying = !isPlaying })
        }
    }
}

@Composable
fun DualSenseOverlay(onSelectPress: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 20.dp)
    ) {
        // L1 / R1 сверху
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.TopCenter)
                .padding(top = 42.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            PadShoulder("L1")
            PadShoulder("R1")
        }

        // Крестовина слева и кнопки △ ○ × □ справа
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.Center),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // D-Pad
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                PadRoundBtn("▲")
                Row(horizontalArrangement = Arrangement.spacedBy(26.dp)) {
                    PadRoundBtn("◀")
                    PadRoundBtn("▶")
                }
                PadRoundBtn("▼")
            }

            // Action Buttons
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                PadRoundBtn("△")
                Row(horizontalArrangement = Arrangement.spacedBy(26.dp)) {
                    PadRoundBtn("□")
                    PadRoundBtn("○")
                }
                PadRoundBtn("✕", onClick = onSelectPress)
            }
        }

        // Нижние стики и кнопка PS
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(36.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.14f))
                    .border(1.5.dp, Color.White.copy(alpha = 0.35f), CircleShape)
            )
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.2f)),
                contentAlignment = Alignment.Center
            ) {
                Text("PS", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
            }
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.14f))
                    .border(1.5.dp, Color.White.copy(alpha = 0.35f), CircleShape)
            )
        }
    }
}

@Composable
fun PadShoulder(label: String) {
    Box(
        modifier = Modifier
            .width(64.dp)
            .height(28.dp)
            .clip(RoundedCornerShape(8.dp))
            .background(Color.White.copy(alpha = 0.15f))
            .border(1.dp, Color.White.copy(alpha = 0.3f), RoundedCornerShape(8.dp)),
        contentAlignment = Alignment.Center
    ) {
        Text(label, color = Color.White.copy(alpha = 0.8f), fontSize = 12.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun PadRoundBtn(symbol: String, onClick: () -> Unit = {}) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.15f))
            .border(1.dp, Color.White.copy(alpha = 0.3f), CircleShape)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(symbol, color = Color.White.copy(alpha = 0.85f), fontSize = 15.sp, fontWeight = FontWeight.Bold)
    }
}

@Composable
fun GlassPill(text: String, color: Color, onClick: (() -> Unit)? = null) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.45f))
            .border(1.dp, Color.White.copy(alpha = 0.18f), CircleShape)
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
            .padding(horizontal = 11.dp, vertical = 5.dp)
    ) {
        Text(text = text, color = color, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
    }
}

fun loadAssetBitmap(context: Context, assetName: String): ImageBitmap? {
    if (assetName.isBlank()) return null
    return try {
        context.assets.open(assetName).use { stream ->
            BitmapFactory.decodeStream(stream)?.asImageBitmap()
        }
    } catch (e: Exception) {
        null
    }
}

fun getFreeRam(context: Context): Float {
    val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
    val info = ActivityManager.MemoryInfo()
    am.getMemoryInfo(info)
    return info.availMem / (1024f * 1024f * 1024f)
}
