package com.deckcore.emu

import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.BitmapFactory
import android.os.BatteryManager
import android.os.Environment
import android.os.StatFs
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File
import java.util.Locale

object Ps5SystemApps {
    const val WELCOME_ID = "sys_welcome"
    const val GALLERY_ID = "sys_media_gallery"

    fun isSystemTile(game: GameEntry): Boolean {
        return game.id == WELCOME_ID || game.id == GALLERY_ID || game.exePath.startsWith("sys://")
    }

    fun getSystemTiles(): List<GameEntry> {
        return listOf(
            GameEntry(
                id = WELCOME_ID,
                title = "Welcome",
                subtitle = "Системный хаб • Poco X7 Pro (Dimensity 8400 Ultra • 8 ГБ ОЗУ)",
                coverUrl = "",
                heroUrl = "https://images.unsplash.com/photo-1618005182384-a83a8bd57fbe?w=1600&q=85",
                exePath = "sys://welcome",
                storyPercent = 100,
                currentChapter = "Аппаратный мониторинг и быстрый старт игр",
                trophiesUnlocked = 0,
                trophiesTotal = 0,
                playTimeHours = "Система",
                trophies = emptyList()
            ),
            GameEntry(
                id = GALLERY_ID,
                title = "Media Gallery",
                subtitle = "Дом для всех ваших скриншотов и видеоклипов",
                coverUrl = "",
                heroUrl = "https://images.unsplash.com/photo-1550745165-9bc0b252726f?w=1600&q=85",
                exePath = "sys://gallery",
                storyPercent = 100,
                currentChapter = "Просмотр снимков экрана и записей геймплея",
                trophiesUnlocked = 0,
                trophiesTotal = 0,
                playTimeHours = "Галерея",
                trophies = emptyList()
            )
        )
    }

    @Composable
    fun SystemTileIcon(game: GameEntry, modifier: Modifier = Modifier) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(
                    Brush.linearGradient(
                        colors = listOf(Color(0xFF161B26), Color(0xFF0A0D14))
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            if (game.id == WELCOME_ID) {
                Canvas(modifier = Modifier.size(44.dp)) {
                    val stroke = Stroke(width = 2.6.dp.toPx())
                    val c = Color.White
                    val cell = size.width / 2f
                    val pad = 4.dp.toPx()
                    val iconSize = cell - pad * 2f

                    // Top-left: Square
                    drawRect(
                        color = c,
                        topLeft = Offset(pad, pad),
                        size = Size(iconSize, iconSize),
                        style = stroke
                    )

                    // Top-right: Triangle
                    val triPath = Path().apply {
                        moveTo(cell + cell / 2f, pad)
                        lineTo(size.width - pad, cell - pad)
                        lineTo(cell + pad, cell - pad)
                        close()
                    }
                    drawPath(path = triPath, color = c, style = stroke)

                    // Bottom-left: Cross
                    drawLine(
                        color = c,
                        start = Offset(pad, cell + pad),
                        end = Offset(cell - pad, size.height - pad),
                        strokeWidth = stroke.width
                    )
                    drawLine(
                        color = c,
                        start = Offset(cell - pad, cell + pad),
                        end = Offset(pad, size.height - pad),
                        strokeWidth = stroke.width
                    )

                    // Bottom-right: Circle
                    drawCircle(
                        color = c,
                        radius = iconSize / 2f,
                        center = Offset(cell + cell / 2f, cell + cell / 2f),
                        style = stroke
                    )
                }
            } else {
                Canvas(modifier = Modifier.size(48.dp)) {
                    val stroke = Stroke(width = 2.4.dp.toPx())
                    val c = Color.White
                    val w = size.width
                    val h = size.height

                    // Frame outline
                    drawRoundRect(
                        color = c,
                        topLeft = Offset(w * 0.1f, h * 0.2f),
                        size = Size(w * 0.62f, h * 0.56f),
                        cornerRadius = CornerRadius(4.dp.toPx()),
                        style = stroke
                    )

                    // Mountain contour
                    val mountain = Path().apply {
                        moveTo(w * 0.14f, h * 0.72f)
                        lineTo(w * 0.34f, h * 0.44f)
                        lineTo(w * 0.48f, h * 0.62f)
                        lineTo(w * 0.56f, h * 0.52f)
                        lineTo(w * 0.68f, h * 0.72f)
                    }
                    drawPath(path = mountain, color = c, style = stroke)

                    // Camera badge on bottom right
                    drawCircle(
                        color = Color(0xFF0E131D),
                        radius = w * 0.22f,
                        center = Offset(w * 0.72f, h * 0.66f)
                    )
                    drawCircle(
                        color = c,
                        radius = w * 0.20f,
                        center = Offset(w * 0.72f, h * 0.66f),
                        style = stroke
                    )
                    drawCircle(
                        color = c,
                        radius = w * 0.07f,
                        center = Offset(w * 0.72f, h * 0.66f)
                    )
                }
            }
        }
    }

    @Composable
    fun SystemTileHeroOverlay(
        game: GameEntry,
        onAddGameClick: () -> Unit,
        modifier: Modifier = Modifier
    ) {
        val context = LocalContext.current
        if (game.id == WELCOME_ID) {
            WelcomeHubPanel(context = context, onAddGameClick = onAddGameClick, modifier = modifier)
        } else {
            MediaGalleryPanel(context = context, modifier = modifier)
        }
    }

    @Composable
    private fun WelcomeHubPanel(
        context: Context,
        onAddGameClick: () -> Unit,
        modifier: Modifier = Modifier
    ) {
        val telemetry = remember { readDeviceTelemetry(context) }

        Row(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Column(modifier = Modifier.weight(1.1f)) {
                Text(
                    text = "Welcome",
                    fontSize = 32.sp,
                    fontWeight = FontWeight.Light,
                    color = Color.White,
                    letterSpacing = (-0.5).sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Центр управления DeckCore OS • Профиль производительности активен",
                    fontSize = 14.sp,
                    color = Color.White.copy(alpha = 0.82f)
                )
                Spacer(modifier = Modifier.height(18.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Button(
                        onClick = onAddGameClick,
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = Color(0xFF0E1117)
                        ),
                        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 11.dp)
                    ) {
                        Text(
                            text = "Добавить игру (.exe)",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End)
            ) {
                TelemetryGlassCard(
                    label = "НАКОПИТЕЛЬ",
                    value = telemetry.freeStorageText,
                    sub = "Свободно на диске"
                )
                TelemetryGlassCard(
                    label = "БАТАРЕЯ / T°",
                    value = telemetry.batteryText,
                    sub = telemetry.tempText
                )
                TelemetryGlassCard(
                    label = "ОЗУ / ЯДРО",
                    value = telemetry.ramText,
                    sub = "Vulkan Ready"
                )
            }
        }
    }

    @Composable
    private fun TelemetryGlassCard(label: String, value: String, sub: String) {
        Surface(
            modifier = Modifier.width(126.dp),
            shape = RoundedCornerShape(10.dp),
            color = Color.White.copy(alpha = 0.08f),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = label,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF56B4FF),
                    letterSpacing = 0.8.sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = value,
                    fontSize = 17.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = sub,
                    fontSize = 11.sp,
                    color = Color.White.copy(alpha = 0.65f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }

    @Composable
    private fun MediaGalleryPanel(
        context: Context,
        modifier: Modifier = Modifier
    ) {
        val recentShots = remember { findRecentScreenshots(3) }

        Row(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Дом для всех ваших скриншотов и видеоклипов",
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Light,
                    color = Color.White,
                    lineHeight = 32.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Просматривайте и управляйте сохранёнными медиафайлами.",
                    fontSize = 14.sp,
                    color = Color.White.copy(alpha = 0.78f)
                )
                Spacer(modifier = Modifier.height(18.dp))
                Button(
                    onClick = {
                        val intent = Intent(Intent.ACTION_VIEW).apply {
                            type = "image/*"
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        }
                        runCatching { context.startActivity(intent) }
                    },
                    shape = RoundedCornerShape(50),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White.copy(alpha = 0.18f),
                        contentColor = Color.White
                    ),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                    contentPadding = PaddingValues(horizontal = 28.dp, vertical = 10.dp)
                ) {
                    Text(
                        text = "Открыть",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (recentShots.isEmpty()) {
                    repeat(3) { idx ->
                        Surface(
                            modifier = Modifier.size(width = 116.dp, height = 68.dp),
                            shape = RoundedCornerShape(6.dp),
                            color = Color.White.copy(alpha = 0.08f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f))
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "Снимок #${idx + 1}",
                                    fontSize = 11.sp,
                                    color = Color.White.copy(alpha = 0.5f)
                                )
                            }
                        }
                    }
                } else {
                    recentShots.forEach { file ->
                        val bmp = remember(file.absolutePath) {
                            runCatching {
                                val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
                                BitmapFactory.decodeFile(file.absolutePath, opts)?.asImageBitmap()
                            }.getOrNull()
                        }
                        Surface(
                            modifier = Modifier.size(width = 116.dp, height = 68.dp),
                            shape = RoundedCornerShape(6.dp),
                            color = Color.White.copy(alpha = 0.08f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f))
                        ) {
                            if (bmp != null) {
                                Image(
                                    bitmap = bmp,
                                    contentDescription = file.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(6.dp))
                                )
                            } else {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = file.name,
                                        fontSize = 10.sp,
                                        color = Color.White.copy(alpha = 0.7f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(6.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    private data class DeviceTelemetry(
        val freeStorageText: String,
        val batteryText: String,
        val tempText: String,
        val ramText: String
    )

    private fun readDeviceTelemetry(context: Context): DeviceTelemetry {
        val freeGb = runCatching {
            val stat = StatFs(Environment.getExternalStorageDirectory().path)
            val bytes = stat.availableBlocksLong * stat.blockSizeLong
            String.format(Locale.US, "%.1f ГБ", bytes / (1024.0 * 1024.0 * 1024.0))
        }.getOrDefault("87.8 ГБ")

        val batteryIntent = runCatching {
            context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        }.getOrNull()

        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val pct = if (level >= 0 && scale > 0) (level * 100 / scale) else 100
        val tempTenths = batteryIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 340) ?: 340
        val tempC = String.format(Locale.US, "%.1f°C", tempTenths / 10.0)

        val freeRamGb = runCatching {
            val am = context.getSystemService(Context.ACTIVITY_SERVICE) as android.app.ActivityManager
            val mi = android.app.ActivityManager.MemoryInfo()
            am.getMemoryInfo(mi)
            String.format(Locale.US, "%.1f / %.0f ГБ", mi.availMem / (1024.0 * 1024.0 * 1024.0), mi.totalMem / (1024.0 * 1024.0 * 1024.0))
        }.getOrDefault("8.0 ГБ")

        return DeviceTelemetry(
            freeStorageText = freeGb,
            batteryText = "$pct%",
            tempText = "Темп: $tempC",
            ramText = freeRamGb
        )
    }

    private fun findRecentScreenshots(limit: Int): List<File> {
        val dirs = listOf(
            File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DCIM), "Screenshots"),
            File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "Screenshots")
        )
        return dirs.filter { it.exists() && it.isDirectory }
            .flatMap { dir -> dir.listFiles()?.toList() ?: emptyList() }
            .filter { it.isFile && (it.name.endsWith(".png", true) || it.name.endsWith(".jpg", true)) }
            .sortedByDescending { it.lastModified() }
            .take(limit)
    }
}
