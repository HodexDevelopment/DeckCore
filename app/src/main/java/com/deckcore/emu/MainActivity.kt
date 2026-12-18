package com.deckcore.emu

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class Ps5GameItem(
    val shortTag: String,
    val title: String,
    val edition: String,
    val presetInfo: String,
    val targetFps: Int,
    val bgTop: Color,
    val bgBottom: Color,
    val accent: Color
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            Ps5LauncherScreen()
        }
    }
}

@Composable
fun Ps5LauncherScreen() {
    val context = LocalContext.current
    var batteryTemp by remember { mutableFloatStateOf(34.0f) }
    var batteryPct by remember { mutableIntStateOf(80) }
    var freeRamGb by remember { mutableFloatStateOf(4.2f) }
    var currentTime by remember { mutableStateOf("12:00") }
    var selectedTab by remember { mutableIntStateOf(0) }
    var selectedGameIndex by remember { mutableIntStateOf(0) }
    var guardMode4010 by remember { mutableStateOf(true) }
    var isPlaying by remember { mutableStateOf(false) }
    var playSeconds by remember { mutableIntStateOf(0) }

    val games = remember {
        listOf(
            Ps5GameItem(
                shortTag = "RDR2",
                title = "Red Dead Redemption 2",
                edition = "PC • MALI-G720 VORTEK • FSR 600P",
                presetInfo = "Профиль 8 ГБ ОЗУ • Сюжет (60 ГБ)",
                targetFps = 30,
                bgTop = Color(0xFF5A0B0B),
                bgBottom = Color(0xFF0A0C10),
                accent = Color(0xFFFF5252)
            ),
            Ps5GameItem(
                shortTag = "GTA V",
                title = "Grand Theft Auto V",
                edition = "PC • ONLINE READY • DXVK-MALI",
                presetInfo = "Сбалансированный профиль • 60 FPS",
                targetFps = 60,
                bgTop = Color(0xFF0D3B26),
                bgBottom = Color(0xFF0A0C10),
                accent = Color(0xFF69F0AE)
            ),
            Ps5GameItem(
                shortTag = "+ EXE",
                title = "Добавить ПК-игру",
                edition = "АВТОНАСТРОЙКА КОНТЕЙНЕРА",
                presetInfo = "Выбрать .exe или сжатый образ .img",
                targetFps = 30,
                bgTop = Color(0xFF0F294A),
                bgBottom = Color(0xFF0A0C10),
                accent = Color(0xFF40C4FF)
            )
        )
    }

    LaunchedEffect(isPlaying) {
        val timeFormat = SimpleDateFormat("HH:mm", Locale.getDefault())
        while (true) {
            val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            batteryTemp = (intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 340) ?: 340) / 10.0f
            batteryPct = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, 80) ?: 80
            freeRamGb = getAvailableRamGb(context)
            currentTime = timeFormat.format(Date())
            if (isPlaying) playSeconds++
            delay(1000L)
        }
    }

    val activeGame = games[selectedGameIndex]
    val animatedTopColor by animateColorAsState(targetValue = activeGame.bgTop, animationSpec = tween(500), label = "bg")

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.radialGradient(
                    colors = listOf(animatedTopColor, activeGame.bgBottom),
                    radius = 1200f
                )
            )
            .padding(horizontal = 28.dp, vertical = 20.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                    listOf("Игры", "Производительность", "Сеть").forEachIndexed { idx, tabTitle ->
                        Text(
                            text = tabTitle,
                            color = if (selectedTab == idx) Color.White else Color(0xFF8E96A4),
                            fontSize = 16.sp,
                            fontWeight = if (selectedTab == idx) FontWeight.Bold else FontWeight.Normal,
                            modifier = Modifier.clickable { selectedTab = idx }
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    val tempColor = when {
                        batteryTemp >= 39.0f -> Color(0xFFFF5252)
                        batteryTemp >= 37.5f -> Color(0xFFFFD740)
                        else -> Color(0xFF69F0AE)
                    }
                    Ps5Pill(text = String.format("%.1f°C / 39°C", batteryTemp), textColor = tempColor)
                    Ps5Pill(text = String.format("ОЗУ: %.1f ГБ", freeRamGb), textColor = Color.White)
                    Ps5Pill(
                        text = if (guardMode4010) "40/10 ВКЛ" else "40/10 ВЫКЛ",
                        textColor = if (guardMode4010) Color(0xFF69F0AE) else Color(0xFF8E96A4),
                        onClick = { guardMode4010 = !guardMode4010 }
                    )
                    Text(
                        text = "$batteryPct%  $currentTime",
                        color = Color.White,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Column(modifier = Modifier.fillMaxWidth()) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    itemsIndexed(games) { index, item ->
                        val isSelected = index == selectedGameIndex
                        val tileSize = if (isSelected) 128.dp else 94.dp
                        Box(
                            modifier = Modifier
                                .size(tileSize)
                                .clip(RoundedCornerShape(22.dp))
                                .background(
                                    Brush.linearGradient(
                                        listOf(item.bgTop.copy(alpha = 0.9f), Color(0xFF141820))
                                    )
                                )
                                .border(
                                    width = if (isSelected) 3.dp else 1.dp,
                                    color = if (isSelected) Color.White else Color.White.copy(alpha = 0.15f),
                                    shape = RoundedCornerShape(22.dp)
                                )
                                .clickable { selectedGameIndex = index },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = item.shortTag,
                                color = Color.White,
                                fontSize = if (isSelected) 22.sp else 16.sp,
                                fontWeight = FontWeight.Black
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(22.dp))

                Text(
                    text = activeGame.edition,
                    color = activeGame.accent,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.2.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = activeGame.title,
                    color = Color.White,
                    fontSize = 30.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = activeGame.presetInfo,
                    color = Color(0xFFB0B8C4),
                    fontSize = 13.sp
                )
            }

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
                            .width(190.dp)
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
                            .background(Color.White.copy(alpha = 0.14f))
                            .clickable { },
                        contentAlignment = Alignment.Center
                    ) {
                        Text(text = "•••", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }

                Text(
                    text = if (batteryTemp >= 39.0f) "Термоконтроль 39°C активен: FSR снижен" else "Готово к запуску • ${activeGame.targetFps} FPS Lock",
                    color = if (batteryTemp >= 39.0f) Color(0xFFFF5252) else Color(0xFF9AA4B2),
                    fontSize = 12.sp
                )
            }
        }
    }
}

@Composable
fun Ps5Pill(text: String, textColor: Color, onClick: (() -> Unit)? = null) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(Color.White.copy(alpha = 0.12f))
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
            .padding(horizontal = 12.dp, vertical = 5.dp)
    ) {
        Text(text = text, color = textColor, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
    }
}

fun getAvailableRamGb(context: Context): Float {
    val actManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
    val memInfo = ActivityManager.MemoryInfo()
    actManager.getMemoryInfo(memInfo)
    return memInfo.availMem / (1024f * 1024f * 1024f)
}
