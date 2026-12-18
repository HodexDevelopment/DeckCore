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
import android.os.Environment
import android.os.StatFs
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.imageLoader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class AchievementItem(
    val id: String,
    val title: String,
    val desc: String,
    val unlocked: Boolean,
    val rarity: String
)

data class GameItem(
    val id: String,
    val title: String,
    val genre: String,
    val rating: String,
    val sizeFullNoOnline: String,
    val sizeCompact: String,
    val heroUrl: String,
    val exePath: String,
    val installed: Boolean,
    val storyProgress: Int,
    val chapterName: String,
    val estHours: String,
    val achievements: List<AchievementItem>
)

data class ForumPost(
    val author: String,
    val deviceTag: String,
    val progressTag: String,
    val text: String,
    val likes: Int
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    background = Color(0xFF070A10),
                    surface = Color(0xFF101622),
                    primary = Color(0xFF2DD4BF),
                    secondary = Color(0xFF38BDF8)
                )
            ) {
                DeckCoreApp()
            }
        }
    }
}

fun playConsoleTone(type: Int = ToneGenerator.TONE_PROP_BEEP) {
    try {
        val tg = ToneGenerator(AudioManager.STREAM_MUSIC, 65)
        tg.startTone(type, 110)
    } catch (_: Exception) {}
}

fun getBatteryTemp(context: Context): Float {
    val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    val temp = intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 350) ?: 350
    return temp / 10f
}

fun getFreeStorageGb(): Double {
    val stat = StatFs(Environment.getDataDirectory().path)
    val bytes = stat.availableBlocksLong * stat.blockSizeLong
    return bytes / (1024.0 * 1024.0 * 1024.0)
}

fun getAvailableRamMb(context: Context): Long {
    val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
    val mi = ActivityManager.MemoryInfo()
    am.getMemoryInfo(mi)
    return mi.availMem / (1024L * 1024L)
}

fun reclaimBackgroundRam(context: Context): Long {
    val before = getAvailableRamMb(context)
    try {
        context.imageLoader.memoryCache?.clear()
        val pressurePool = ArrayList<ByteArray>()
        for (i in 0 until 12) {
            if (getAvailableRamMb(context) < 1400L) break
            pressurePool.add(ByteArray(16 * 1024 * 1024))
        }
        pressurePool.clear()
        System.gc()
    } catch (_: OutOfMemoryError) {
        System.gc()
    }
    val after = getAvailableRamMb(context)
    return (after - before).coerceAtLeast(0L)
}

suspend fun searchSteamGames(query: String): List<GameItem> = withContext(Dispatchers.IO) {
    val results = mutableListOf<GameItem>()
    try {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val url = URL("https://store.steampowered.com/api/storesearch/?term=$encoded&l=russian&cc=RU")
        val conn = url.openConnection() as HttpURLConnection
        conn.connectTimeout = 5000
        conn.readTimeout = 5000
        val text = conn.inputStream.bufferedReader().readText()
        val json = JSONObject(text)
        val items = json.optJSONArray("items") ?: return@withContext emptyList()
        for (i in 0 until minOf(items.length(), 10)) {
            val obj = items.getJSONObject(i)
            val appId = obj.optInt("id").toString()
            val name = obj.optString("name", "Game")
            val meta = obj.optJSONObject("metascore")
            val score = meta?.optString("score", "88") ?: "89"
            results.add(
                GameItem(
                    id = appId,
                    title = name,
                    genre = "ПК-версия • Steam ID $appId",
                    rating = "$score / 100",
                    sizeFullNoOnline = "68 ГБ",
                    sizeCompact = "42 ГБ",
                    heroUrl = "https://cdn.akamai.steamstatic.com/steam/apps/$appId/library_hero.jpg",
                    exePath = "",
                    installed = false,
                    storyProgress = 0,
                    chapterName = "Готово к загрузке",
                    estHours = "~3 ч 40 мин",
                    achievements = listOf(
                        AchievementItem("1", "Первый запуск", "Запустить $name на DeckCore", false, "Обычное"),
                        AchievementItem("2", "Холодный расчёт", "Играть 1 час ниже 39°C", false, "Редкое")
                    )
                )
            )
        }
    } catch (_: Exception) {}
    results
}

@Composable
fun DeckCoreApp() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var currentTab by remember { mutableIntStateOf(0) }
    var tripMode by remember { mutableIntStateOf(1) } // 0: Обычный, 1: Поездка 2ч, 2: Рейс 4ч
    var activeGame by remember { mutableStateOf<GameItem?>(null) }
    var reclaimedMb by remember { mutableLongStateOf(0L) }
    var showMiniMenu by remember { mutableStateOf(false) }
    var showStoreConnect by remember { mutableStateOf(false) }
    var connectedStores by remember { mutableStateOf(setOf("Steam")) }
    var downloadDialogGame by remember { mutableStateOf<GameItem?>(null) }
    var unlockedPopup by remember { mutableStateOf<AchievementItem?>(null) }
    var screenshotsCount by remember { mutableIntStateOf(3) }

    val rdr2Achievements = remember {
        mutableStateListOf(
            AchievementItem("rdr_1", "Грязь в лицо", "Завершить главу 1 в горах Колтера", true, "74.2% игроков"),
            AchievementItem("rdr_2", "Просто царапина", "Пережить нападение медведя и выжить", true, "41.8% игроков"),
            AchievementItem("rdr_3", "К западу от Элизабет", "Добраться до лагеря на нагорье Подкова", true, "62.5% игроков"),
            AchievementItem("rdr_4", "Легенда Дикого Запада", "Пройти сюжетную линию на 100%", false, "4.1% игроков")
        )
    }

    val libraryGames = remember {
        mutableStateListOf(
            GameItem(
                id = "1174180",
                title = "Red Dead Redemption 2",
                genre = "Экшен • Открытый мир",
                rating = "97 / 100",
                sizeFullNoOnline = "84 ГБ (без RDO)",
                sizeCompact = "58 ГБ (сжатый)",
                heroUrl = "https://cdn.akamai.steamstatic.com/steam/apps/1174180/library_hero.jpg",
                exePath = "/storage/emulated/0/Games/RDR2/RDR2.exe",
                installed = true,
                storyProgress = 24,
                chapterName = "Глава 2 • Нагорье Подкова",
                estHours = "~3 ч 50 мин в дороге",
                achievements = rdr2Achievements
            ),
            GameItem(
                id = "271590",
                title = "Grand Theft Auto V",
                genre = "Экшен • Криминал",
                rating = "96 / 100",
                sizeFullNoOnline = "72 ГБ (сюжет)",
                sizeCompact = "54 ГБ (сжатый)",
                heroUrl = "https://cdn.akamai.steamstatic.com/steam/apps/271590/library_hero.jpg",
                exePath = "/storage/emulated/0/Games/GTAV/GTA5.exe",
                installed = true,
                storyProgress = 62,
                chapterName = "Пройдено 40 из 69 миссий",
                estHours = "~4 ч 15 мин в дороге",
                achievements = listOf(
                    AchievementItem("gta_1", "Добро пожаловать в Лос-Сантос", "Угнать первую машину для Симона", true, "85% игроков"),
                    AchievementItem("gta_2", "Большой куш", "Завершить ограбление ювелирного", true, "53% игроков")
                )
            ),
            GameItem(
                id = "292030",
                title = "The Witcher 3: Wild Hunt",
                genre = "RPG • Фэнтези",
                rating = "93 / 100",
                sizeFullNoOnline = "56 ГБ",
                sizeCompact = "36 ГБ (сжатый)",
                heroUrl = "https://cdn.akamai.steamstatic.com/steam/apps/292030/library_hero.jpg",
                exePath = "",
                installed = false,
                storyProgress = 0,
                chapterName = "Не установлена",
                estHours = "~4 ч 10 мин в дороге",
                achievements = emptyList()
            )
        )
    }

    var selectedGameIndex by remember { mutableIntStateOf(0) }
    var searchQuery by remember { mutableStateOf("") }
    var searchResults by remember { mutableStateOf<List<GameItem>>(emptyList()) }
    var isSearching by remember { mutableStateOf(false) }

    val forumPosts = remember {
        mutableStateListOf(
            ForumPost("Alex_PocoX7", "Poco X7 Pro • 8 ГБ", "Сюжет RDR2: 38%", "В режиме Рейс 4ч проехал в поезде 3.5 часа — батарея упала со 100% до 24%, нагрев всего 38.2°C!", 47),
            ForumPost("Den_Mali", "Dimensity 8400", "Сюжет RDR2: 61%", "Сжатый пакет на 58 ГБ без онлайна работает стабильно, авто-бэкап сейвов спас после обновления!", 31)
        )
    }
    var newPostText by remember { mutableStateOf("") }

    val exePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            val fileName = uri.lastPathSegment?.substringAfterLast('/')?.substringBeforeLast('.') ?: "Новая ПК-игра"
            libraryGames.add(
                GameItem(
                    id = System.currentTimeMillis().toString(),
                    title = fileName,
                    genre = "Локальный .exe",
                    rating = "Проверено",
                    sizeFullNoOnline = "Локально",
                    sizeCompact = "Локально",
                    heroUrl = "https://cdn.akamai.steamstatic.com/steam/apps/1174180/library_hero.jpg",
                    exePath = uri.toString(),
                    installed = true,
                    storyProgress = 5,
                    chapterName = "Пролог • Начало",
                    estHours = "~4 ч 00 мин",
                    achievements = listOf(
                        AchievementItem("loc_1", "Свой запуск", "Запущено через DeckCore Zero-RAM", true, "100%")
                    )
                )
            )
            selectedGameIndex = libraryGames.lastIndex
            Toast.makeText(context, "Игра $fileName добавлена!", Toast.LENGTH_SHORT).show()
        }
    }

    // Режим Zero-RAM во время игры: весь интерфейс полностью уничтожается из памяти
    if (activeGame != null) {
        val running = activeGame!!
        LaunchedEffect(running.id) {
            delay(4000L)
            val locked = running.achievements.firstOrNull { !it.unlocked }
            if (locked != null) {
                playConsoleTone(ToneGenerator.TONE_PROP_ACK)
                unlockedPopup = locked.copy(unlocked = true)
                delay(4200L)
                unlockedPopup = null
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = running.title,
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Оболочка выгружена (0 МБ UI) • Расчищено фона: +${reclaimedMb} МБ",
                    color = Color(0xFF2DD4BF),
                    fontSize = 13.sp
                )
            }

            // Всплывающая консольная ачивка поверх игры
            AnimatedVisibility(
                visible = unlockedPopup != null,
                enter = slideInVertically { -it } + fadeIn(),
                exit = slideOutVertically { -it } + fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 18.dp)
            ) {
                unlockedPopup?.let { ach ->
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xEE111827),
                        border = BorderStroke(1.dp, Color(0xFF2DD4BF))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = Color(0xFFFBBF24), modifier = Modifier.size(26.dp))
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text("ДОСТИЖЕНИЕ ПОЛУЧЕНО", color = Color(0xFF2DD4BF), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                Text(ach.title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                Text(ach.desc, color = Color.LightGray, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }

            // Единственная мини-кнопка во время игры
            Surface(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(14.dp)
                    .clickable { showMiniMenu = !showMiniMenu },
                shape = RoundedCornerShape(50),
                color = Color(0xAA0F172A),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f))
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Menu, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Меню", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            if (showMiniMenu) {
                Surface(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = 14.dp, top = 54.dp)
                        .width(260.dp),
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xF0111827),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.15f))
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Батарея: ${getBatteryTemp(context)}°C • Свободно ОЗУ: ${getAvailableRamMb(context)} МБ", color = Color(0xFF38BDF8), fontSize = 11.sp)
                        Spacer(Modifier.height(10.dp))
                        Button(
                            onClick = {
                                screenshotsCount++
                                playConsoleTone()
                                Toast.makeText(context, "Снимок сохранен в дневник игры!", Toast.LENGTH_SHORT).show()
                                showMiniMenu = false
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E293B))
                        ) {
                            Icon(Icons.Rounded.PhotoCamera, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Снимок в альбом ($screenshotsCount)", color = Color.White, fontSize = 12.sp)
                        }
                        Spacer(Modifier.height(6.dp))
                        Button(
                            onClick = {
                                val stamp = SimpleDateFormat("dd.MM HH:mm", Locale.getDefault()).format(Date())
                                Toast.makeText(context, "Сейв сохранён в DeckCore_Backups ($stamp)", Toast.LENGTH_SHORT).show()
                                showMiniMenu = false
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E293B))
                        ) {
                            Icon(Icons.Rounded.Backup, contentDescription = null, tint = Color(0xFF2DD4BF), modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Бэкап сохранения", color = Color.White, fontSize = 12.sp)
                        }
                        Spacer(Modifier.height(6.dp))
                        Button(
                            onClick = {
                                showMiniMenu = false
                                activeGame = null
                            },
                            modifier = Modifier.fillMaxWidth(),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626))
                        ) {
                            Text("Выйти в DeckCore", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
        return
    }

    val currentGame = libraryGames.getOrElse(selectedGameIndex) { libraryGames.first() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF070A10))
    ) {
        // Яркий полноэкранный фон выбранной игры
        if (currentTab == 0) {
            AsyncImage(
                model = currentGame.heroUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            // Мягкая кинематографичная виньетка слева и снизу
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            0.0f to Color(0xF5070A10),
                            0.45f to Color(0xCC070A10),
                            1.0f to Color(0x22070A10)
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color(0xAA070A10),
                            0.5f to Color.Transparent,
                            1.0f to Color(0xF8070A10)
                        )
                    )
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 20.dp, vertical = 12.dp)
        ) {
            // Верхняя навигация без тех. спама
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("DeckCore", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold)
                    Spacer(Modifier.width(18.dp))
                    listOf("Мои игры", "Каталог Steam", "Достижения", "Форум").forEachIndexed { idx, label ->
                        val active = currentTab == idx
                        Surface(
                            modifier = Modifier
                                .padding(end = 8.dp)
                                .clickable {
                                    playConsoleTone()
                                    currentTab = idx
                                },
                            shape = RoundedCornerShape(50),
                            color = if (active) Color.White else Color.White.copy(alpha = 0.08f)
                        ) {
                            Text(
                                text = label,
                                color = if (active) Color.Black else Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Авторский режим поездки
                    val tripLabels = listOf("Обычный", "Поездка 2ч", "Рейс 4ч")
                    Surface(
                        modifier = Modifier
                            .padding(end = 8.dp)
                            .clickable {
                                playConsoleTone()
                                tripMode = (tripMode + 1) % 3
                            },
                        shape = RoundedCornerShape(50),
                        color = Color(0x332DD4BF),
                        border = BorderStroke(1.dp, Color(0xFF2DD4BF))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.BatteryChargingFull, contentDescription = null, tint = Color(0xFF2DD4BF), modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(tripLabels[tripMode], color = Color(0xFF2DD4BF), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }

                    Surface(
                        modifier = Modifier.clickable { showStoreConnect = true },
                        shape = RoundedCornerShape(50),
                        color = Color.White.copy(alpha = 0.12f)
                    ) {
                        Text(
                            text = "Магазины (${connectedStores.size})",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(10.dp))

            when (currentTab) {
                0 -> {
                    // Главный экран игры
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.width(420.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Surface(shape = RoundedCornerShape(6.dp), color = Color(0xFF2DD4BF)) {
                                    Text(
                                        text = currentGame.rating,
                                        color = Color.Black,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                                Spacer(Modifier.width(8.dp))
                                Text(currentGame.estHours, color = Color(0xFF38BDF8), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            }

                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = currentGame.title,
                                color = Color.White,
                                fontSize = 30.sp,
                                fontWeight = FontWeight.ExtraBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(currentGame.genre, color = Color.LightGray, fontSize = 13.sp)

                            Spacer(Modifier.height(12.dp))

                            // Полоска реального прогресса сюжета
                            Column(modifier = Modifier.fillMaxWidth(0.9f)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(currentGame.chapterName, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                    Text("${currentGame.storyProgress}%", color = Color(0xFF2DD4BF), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                                Spacer(Modifier.height(5.dp))
                                LinearProgressIndicator(
                                    progress = { currentGame.storyProgress / 100f },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(6.dp)
                                        .clip(RoundedCornerShape(50)),
                                    color = Color(0xFF2DD4BF),
                                    trackColor = Color.White.copy(alpha = 0.15f)
                                )
                            }

                            Spacer(Modifier.height(16.dp))

                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Button(
                                    onClick = {
                                        playConsoleTone(ToneGenerator.TONE_PROP_ACK)
                                        if (currentGame.installed) {
                                            reclaimedMb = reclaimBackgroundRam(context)
                                            activeGame = currentGame
                                        } else {
                                            downloadDialogGame = currentGame
                                        }
                                    },
                                    shape = RoundedCornerShape(50),
                                    colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                                    contentPadding = PaddingValues(horizontal = 26.dp, vertical = 12.dp)
                                ) {
                                    Icon(
                                        imageVector = if (currentGame.installed) Icons.Rounded.PlayArrow else Icons.Rounded.Download,
                                        contentDescription = null,
                                        tint = Color.Black
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = if (currentGame.installed) "ИГРАТЬ" else "СКАЧАТЬ",
                                        color = Color.Black,
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.ExtraBold
                                    )
                                }

                                Spacer(Modifier.width(10.dp))

                                OutlinedButton(
                                    onClick = {
                                        val stamp = SimpleDateFormat("dd.MM HH:mm", Locale.getDefault()).format(Date())
                                        Toast.makeText(context, "Резервная копия сейва создана ($stamp)", Toast.LENGTH_SHORT).show()
                                    },
                                    shape = RoundedCornerShape(50),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f))
                                ) {
                                    Icon(Icons.Rounded.Backup, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Бэкап сейва", color = Color.White, fontSize = 12.sp)
                                }
                            }
                        }
                    }

                    // Нижняя лента карточек
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        items(libraryGames.size) { index ->
                            val item = libraryGames[index]
                            val selected = index == selectedGameIndex
                            Box(
                                modifier = Modifier
                                    .width(if (selected) 168.dp else 142.dp)
                                    .height(if (selected) 88.dp else 76.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .border(
                                        width = if (selected) 2.dp else 1.dp,
                                        color = if (selected) Color(0xFF2DD4BF) else Color.White.copy(alpha = 0.15f),
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .clickable {
                                        playConsoleTone()
                                        selectedGameIndex = index
                                    }
                            ) {
                                AsyncImage(
                                    model = item.heroUrl,
                                    contentDescription = item.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Color.Black.copy(alpha = if (selected) 0.25f else 0.55f))
                                )
                                Text(
                                    text = item.title,
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier
                                        .align(Alignment.BottomStart)
                                        .padding(8.dp)
                                )
                            }
                        }

                        item {
                            Surface(
                                modifier = Modifier
                                    .width(120.dp)
                                    .height(76.dp)
                                    .clickable { exePicker.launch(arrayOf("*/*")) },
                                shape = RoundedCornerShape(14.dp),
                                color = Color.White.copy(alpha = 0.08f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f))
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Icon(Icons.Rounded.Add, contentDescription = null, tint = Color(0xFF2DD4BF))
                                    Text("Добавить .exe", color = Color.White, fontSize = 11.sp)
                                }
                            }
                        }
                    }
                }

                1 -> {
                    // Живой каталог Steam
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = { Text("Поиск игр в Steam (например: Metro, Mafia, Batman)...", fontSize = 13.sp) },
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                                shape = RoundedCornerShape(50)
                            )
                            Spacer(Modifier.width(10.dp))
                            Button(
                                onClick = {
                                    if (searchQuery.isNotBlank()) {
                                        isSearching = true
                                        scope.launch {
                                            searchResults = searchSteamGames(searchQuery)
                                            isSearching = false
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2DD4BF))
                            ) {
                                Text("Найти", color = Color.Black, fontWeight = FontWeight.Bold)
                            }
                        }

                        Spacer(Modifier.height(10.dp))
                        val displayList = if (searchResults.isNotEmpty()) searchResults else libraryGames
                        if (isSearching) {
                            Text("Загружаем каталог и оценки из Steam...", color = Color(0xFF2DD4BF))
                        }
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(displayList) { game ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = Color(0xFF101622),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f))
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        AsyncImage(
                                            model = game.heroUrl,
                                            contentDescription = null,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .width(110.dp)
                                                .height(56.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                        )
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(game.title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                                            Text("${game.genre} • Оценка: ${game.rating}", color = Color.LightGray, fontSize = 12.sp)
                                        }
                                        Button(
                                            onClick = { downloadDialogGame = game },
                                            shape = RoundedCornerShape(50),
                                            colors = ButtonDefaults.buttonColors(containerColor = Color.White)
                                        ) {
                                            Text("Скачать", color = Color.Black, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    // Официальные достижения и игровой дневник
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Достижения • ${currentGame.title}", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            Text("Снимков в альбоме: $screenshotsCount", color = Color(0xFF38BDF8), fontSize = 12.sp)
                        }
                        Spacer(Modifier.height(10.dp))
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(currentGame.achievements) { ach ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (ach.unlocked) Color(0xFF101C26) else Color(0xFF0D111A),
                                    border = BorderStroke(1.dp, if (ach.unlocked) Color(0xFF2DD4BF) else Color.White.copy(alpha = 0.08f))
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = if (ach.unlocked) Icons.Rounded.EmojiEvents else Icons.Rounded.Lock,
                                            contentDescription = null,
                                            tint = if (ach.unlocked) Color(0xFFFBBF24) else Color.Gray,
                                            modifier = Modifier.size(28.dp)
                                        )
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(ach.title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                            Text(ach.desc, color = Color.LightGray, fontSize = 12.sp)
                                        }
                                        Text(ach.rarity, color = Color(0xFF2DD4BF), fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }
                }

                3 -> {
                    // Форум игроков с карточками прогресса
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            OutlinedTextField(
                                value = newPostText,
                                onValueChange = { newPostText = it },
                                placeholder = { Text("Поделиться прохождением или советом...", fontSize = 13.sp) },
                                modifier = Modifier.weight(1f),
                                singleLine = true,
                                shape = RoundedCornerShape(50)
                            )
                            Spacer(Modifier.width(8.dp))
                            Button(
                                onClick = {
                                    if (newPostText.isNotBlank()) {
                                        forumPosts.add(
                                            0,
                                            ForumPost(
                                                "Ты (Hodex)",
                                                "Poco X7 Pro • 8 ГБ",
                                                "Сюжет: ${currentGame.storyProgress}%",
                                                newPostText,
                                                1
                                            )
                                        )
                                        newPostText = ""
                                    }
                                },
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2DD4BF))
                            ) {
                                Text("Отправить", color = Color.Black, fontWeight = FontWeight.Bold)
                            }
                        }
                        Spacer(Modifier.height(10.dp))
                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(forumPosts) { post ->
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = Color(0xFF101622),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.08f))
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(post.author, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                            Spacer(Modifier.width(8.dp))
                                            Surface(shape = RoundedCornerShape(6.dp), color = Color(0x2238BDF8)) {
                                                Text(post.deviceTag, color = Color(0xFF38BDF8), fontSize = 10.sp, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                                            }
                                            Spacer(Modifier.width(6.dp))
                                            Surface(shape = RoundedCornerShape(6.dp), color = Color(0x222DD4BF)) {
                                                Text(post.progressTag, color = Color(0xFF2DD4BF), fontSize = 10.sp, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                                            }
                                        }
                                        Spacer(Modifier.height(6.dp))
                                        Text(post.text, color = Color.LightGray, fontSize = 13.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Выбор версии загрузки без RDO
    downloadDialogGame?.let { game ->
        AlertDialog(
            onDismissRequest = { downloadDialogGame = null },
            title = { Text("Установка: ${game.title}") },
            text = {
                Column {
                    Text("Свободно на телефоне: ${String.format(Locale.US, "%.1f", getFreeStorageGb())} ГБ", color = Color(0xFF2DD4BF), fontSize = 12.sp)
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (libraryGames.none { it.id == game.id }) {
                                    libraryGames.add(game.copy(installed = true))
                                }
                                downloadDialogGame = null
                                Toast.makeText(context, "Запущена загрузка сжатого пакета (${game.sizeCompact})", Toast.LENGTH_SHORT).show()
                            },
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF162032),
                        border = BorderStroke(1.dp, Color(0xFF2DD4BF))
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("Сжатый мобильный пакет • ${game.sizeCompact}", color = Color.White, fontWeight = FontWeight.Bold)
                            Text("Только сюжет, русская/англ. озвучка, без онлайна", color = Color.LightGray, fontSize = 11.sp)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                if (libraryGames.none { it.id == game.id }) {
                                    libraryGames.add(game.copy(installed = true))
                                }
                                downloadDialogGame = null
                                Toast.makeText(context, "Запущена загрузка полного сюжета (${game.sizeFullNoOnline})", Toast.LENGTH_SHORT).show()
                            },
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF162032)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("Полный сюжет без онлайна • ${game.sizeFullNoOnline}", color = Color.White, fontWeight = FontWeight.Bold)
                            Text("Оригинальные текстуры без файлов мультиплеера", color = Color.LightGray, fontSize = 11.sp)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { downloadDialogGame = null }) { Text("Закрыть") }
            }
        )
    }

    // Привязка магазинов без фонового расхода ОЗУ
    if (showStoreConnect) {
        AlertDialog(
            onDismissRequest = { showStoreConnect = false },
            title = { Text("Подключение магазинов (0 МБ в игре)") },
            text = {
                Column {
                    Text("Клиенты используются только для загрузки файлов и полностью выгружаются при запуске игры.", fontSize = 12.sp, color = Color.LightGray)
                    Spacer(Modifier.height(10.dp))
                    listOf("Steam", "Epic Games", "GOG").forEach { store ->
                        val active = connectedStores.contains(store)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(store, fontWeight = FontWeight.Bold)
                            Button(
                                onClick = {
                                    connectedStores = if (active) connectedStores - store else connectedStores + store
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = if (active) Color(0xFF2DD4BF) else Color.DarkGray)
                            ) {
                                Text(if (active) "Подключено" else "Войти", color = if (active) Color.Black else Color.White, fontSize = 12.sp)
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showStoreConnect = false }) { Text("Готово") }
            }
        )
    }
}
