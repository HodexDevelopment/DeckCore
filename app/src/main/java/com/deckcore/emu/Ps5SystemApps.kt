package com.deckcore.emu

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.BitmapFactory
import android.os.BatteryManager
import android.os.Environment
import android.os.StatFs
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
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
    const val WELCOME_ID = "sys_ps5_welcome"
    const val GALLERY_ID = "sys_ps5_media_gallery"

    fun isSystemTile(game: GameEntry): Boolean {
        return game.id == WELCOME_ID || game.id == GALLERY_ID
    }

    fun getSystemTiles(): List<GameEntry> = listOf(
        GameEntry(
            id = WELCOME_ID,
            title = "Добро пожаловать",
            subtitle = "Системный хаб DeckCore • Poco X7 Pro",
            coverUrl = "",
            heroUrl = "",
            exePath = "sys://welcome",
            storyPercent = 100,
            currentChapter = "Телеметрия устройства и быстрый запуск",
            trophiesUnlocked = 0,
            trophiesTotal = 0,
            playTimeHours = "Система",
            trophies = emptyList()
        ),
        GameEntry(
            id = GALLERY_ID,
            title = "Галерея мультимедиа",
            subtitle = "Дом для всех ваших скриншотов и видеоклипов",
            coverUrl = "",
            heroUrl = "",
            exePath = "sys://gallery",
            storyPercent = 100,
            currentChapter = "Просматривайте и делитесь сохранёнными материалами",
            trophiesUnlocked = 0,
            trophiesTotal = 0,
            playTimeHours = "Галерея",
            trophies = emptyList()
        )
    )

    @Composable
    fun SystemTileIcon(game: GameEntry, modifier: Modifier = Modifier) {
        Box(
            modifier = modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF1A2234), Color(0xFF0B0F19))
                    )
                ),
            contentAlignment = Alignment.Center
        ) {
            if (game.id == WELCOME_ID) {
                Canvas(modifier = Modifier.size(44.dp)) {
                    val stroke = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    val color = Color.White
                    val pad = size.width * 0.14f
                    val cell = size.width * 0.28f

                    // Верхний левый: Квадрат
                    drawRect(
                        color = color,
                        topLeft = Offset(pad, pad),
                        size = Size(cell, cell),
                        style = stroke
                    )

                    // Верхний правый: Треугольник
                    val tx = size.width - pad - cell / 2f
                    val ty = pad
                    val triPath = Path().apply {
                        moveTo(tx, ty)
                        lineTo(tx + cell / 2f, ty + cell)
                        lineTo(tx - cell / 2f, ty + cell)
                        close()
                    }
                    drawPath(triPath, color = color, style = stroke)

                    // Нижний левый: Крест (X)
                    val bx = pad
                    val by = size.height - pad - cell
                    drawLine(color, Offset(bx, by), Offset(bx + cell, by + cell), stroke.width, StrokeCap.Round)
                    drawLine(color, Offset(bx + cell, by), Offset(bx, by + cell), stroke.width, StrokeCap.Round)

                    // Нижний правый: Круг
                    val cx = size.width - pad - cell / 2f
                    val cy = size.height - pad - cell / 2f
                    drawCircle(color = color, radius = cell / 2f, center = Offset(cx, cy), style = stroke)
                }
            } else if (game.id == GALLERY_ID) {
                Canvas(modifier = Modifier.size(46.dp)) {
                    val stroke = Stroke(width = 2.3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    val color = Color.White
                    val w = size.width
                    val h = size.height

                    // Рамка пейзажа (как на скриншоте PS5 Media Gallery)
                    val framePath = Path().apply {
                        moveTo(w * 0.48f, h * 0.72f)
                        lineTo(w * 0.14f, h * 0.72f)
                        lineTo(w * 0.14f, h * 0.24f)
                        lineTo(w * 0.76f, h * 0.24f)
                        lineTo(w * 0.76f, h * 0.44f)
                    }
                    drawPath(framePath, color = color, style = stroke)

                    // Горный хребет внутри рамки
                    val mountain = Path().apply {
                        moveTo(w * 0.16f, h * 0.64f)
                        lineTo(w * 0.34f, h * 0.44f)
                        lineTo(w * 0.48f, h * 0.58f)
                        lineTo(w * 0.56f, h * 0.50f)
                    }
                    drawPath(mountain, color = color, style = stroke)

                    // Корпус камеры справа снизу
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(w * 0.52f, h * 0.50f),
                        size = Size(w * 0.36f, h * 0.26f),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx()),
                        style = stroke
                    )
                    // Объектив камеры
                    drawCircle(
                        color = color,
                        radius = w * 0.075f,
                        center = Offset(w * 0.70f, h * 0.63f),
                        style = stroke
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
        } else if (game.id == GALLERY_ID) {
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
                .padding(horizontal = 48.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Column(modifier = Modifier.weight(1.1f)) {
                Text(
                    text = "Добро пожаловать в DeckCore",
                    color = Color.White,
                    fontSize = 34.sp,
                    fontWeight = FontWeight.Light,
                    letterSpacing = (-0.5).sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Poco X7 Pro • Dimensity 8400 Ultra • Mali-G720 MC7 • Режим Zero-RAM готов",
                    color = Color(0xFFB8C4D8),
                    fontSize = 14.sp
                )
                Spacer(modifier = Modifier.height(22.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                    Button(
                        onClick = onAddGameClick,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = Color(0xFF0E121B)
                        ),
                        shape = RoundedCornerShape(24.dp),
                        contentPadding = PaddingValues(horizontal = 28.dp, vertical = 12.dp)
                    ) {
                        Text(
                            text = "Добавить .exe игры",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(28.dp))

            // Стеклянные виджеты телеметрии PS5 Welcome
            Row(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TelemetryCard(
                    title = "ПАМЯТЬ",
                    value = String.format(Locale.US, "%.1f ГБ", telemetry.freeStorageGb),
                    subtitle = "Свободно на диске",
                    modifier = Modifier.weight(1f)
                )
                TelemetryCard(
                    title = "ОЗУ (RAM)",
                    value = String.format(Locale.US, "%.1f / %.1f ГБ", telemetry.availRamGb, telemetry.totalRamGb),
                    subtitle = "Доступно для игр",
                    modifier = Modifier.weight(1f)
                )
                TelemetryCard(
                    title = "БАТАРЕЯ",
                    value = "${telemetry.batteryPct}% • ${String.format(Locale.US, "%.1f°C", telemetry.batteryTempC)}",
                    subtitle = "Термоконтроль",
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }

    @Composable
    private fun TelemetryCard(
        title: String,
        value: String,
        subtitle: String,
        modifier: Modifier = Modifier
    ) {
        Column(
            modifier = modifier
                .clip(RoundedCornerShape(10.dp))
                .background(Color(0x55161E2E))
                .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(10.dp))
                .padding(14.dp)
        ) {
            Text(
                text = title,
                color = Color(0xFF7FA6EE),
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 1.sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = value,
                color = Color.White,
                fontSize = 17.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = subtitle,
                color = Color(0xFF9AA8BE),
                fontSize = 11.sp,
                maxLines = 1
            )
        }
    }

    @Composable
    private fun MediaGalleryPanel(
        context: Context,
        modifier: Modifier = Modifier
    ) {
        val recentScreenshots = remember { loadRecentScreenshots() }

        Row(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 48.dp, vertical = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Дом для всех ваших скриншотов
и видеоклипов",
                    color = Color.White,
                    fontSize = 30.sp,
                    lineHeight = 36.sp,
                    fontWeight = FontWeight.Light
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Просматривайте и делитесь сохранёнными материалами.",
                    color = Color(0xFFB8C4D8),
                    fontSize = 14.sp
                )
                Spacer(modifier = Modifier.height(20.dp))
                Button(
                    onClick = {
                        val intent = Intent(Intent.ACTION_VIEW).apply { type = "image/*" }
                        runCatching { context.startActivity(intent) }
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0x33FFFFFF),
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(24.dp),
                    contentPadding = PaddingValues(horizontal = 34.dp, vertical = 11.dp)
                ) {
                    Text(
                        text = "Открыть",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Spacer(modifier = Modifier.width(24.dp))

            // Стеклянная сетка последних снимков экрана (как на 1-м скрине PS5)
            Row(
                modifier = Modifier.weight(1.1f),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (recentScreenshots.isEmpty()) {
                    repeat(3) { idx ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(104.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0x28FFFFFF))
                                .border(1.dp, Color(0x22FFFFFF), RoundedCornerShape(8.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "Снимок #${idx + 1}",
                                color = Color(0x88FFFFFF),
                                fontSize = 12.sp
                            )
                        }
                    }
                } else {
                    recentScreenshots.take(3).forEach { file ->
                        val bmp = remember(file.absolutePath) {
                            runCatching {
                                val opts = BitmapFactory.Options().apply { inSampleSize = 4 }
                                BitmapFactory.decodeFile(file.absolutePath, opts)?.asImageBitmap()
                            }.getOrNull()
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(104.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0x331B2436))
                                .border(1.dp, Color(0x44FFFFFF), RoundedCornerShape(8.dp))
                                .clickable {
                                    val intent = Intent(Intent.ACTION_VIEW).apply { type = "image/*" }
                                    runCatching { context.startActivity(intent) }
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (bmp != null) {
                                Image(
                                    bitmap = bmp,
                                    contentDescription = file.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Text(
                                    text = file.name,
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(8.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    private data class DeviceTelemetry(
        val freeStorageGb: Double,
        val availRamGb: Double,
        val totalRamGb: Double,
        val batteryPct: Int,
        val batteryTempC: Float
    )

    private fun readDeviceTelemetry(context: Context): DeviceTelemetry {
        val stat = StatFs(Environment.getExternalStorageDirectory().path)
        val freeStorageGb = (stat.availableBlocksLong * stat.blockSizeLong) / (1024.0 * 1024.0 * 1024.0)

        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am.getMemoryInfo(memInfo)
        val availRamGb = memInfo.availMem / (1024.0 * 1024.0 * 1024.0)
        val totalRamGb = memInfo.totalMem / (1024.0 * 1024.0 * 1024.0)

        val batIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val pct = if (level >= 0 && scale > 0) (level * 100) / scale else 100
        val tempTenths = batIntent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 320) ?: 320

        return DeviceTelemetry(
            freeStorageGb = freeStorageGb,
            availRamGb = availRamGb,
            totalRamGb = totalRamGb,
            batteryPct = pct,
            batteryTempC = tempTenths / 10f
        )
    }

    private fun loadRecentScreenshots(): List<File> {
        val dirs = listOf(
            File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DCIM), "Screenshots"),
            File(Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES), "Screenshots")
        )
        return dirs.filter { it.exists() && it.isDirectory }
            .flatMap { dir -> dir.listFiles()?.toList().orEmpty() }
            .filter { it.isFile && (it.extension.equals("png", true) || it.extension.equals("jpg", true) || it.extension.equals("jpeg", true)) }
            .sortedByDescending { it.lastModified() }
            .take(3)
    }
}
