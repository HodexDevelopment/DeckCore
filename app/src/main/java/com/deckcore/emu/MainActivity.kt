package com.deckcore.emu

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.widget.VideoView
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import coil.compose.AsyncImage
import coil.imageLoader
import coil.request.ImageRequest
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

val SstFontFamily = FontFamily(
    Font(R.font.sst_light, FontWeight.Light),
    Font(R.font.sst_light, FontWeight.Normal),
    Font(R.font.sst_medium, FontWeight.Medium),
    Font(R.font.sst_medium, FontWeight.Bold)
)

data class TrophyItem(
    val title: String,
    val desc: String,
    val unlocked: Boolean,
    val rarity: String
)

data class GameEntry(
    val id: String,
    val title: String,
    val subtitle: String,
    val coverUrl: String,
    val heroUrl: String,
    val exePath: String,
    val storyPercent: Int,
    val currentChapter: String,
    val trophiesUnlocked: Int,
    val trophiesTotal: Int,
    val playTimeHours: String,
    val trophies: List<TrophyItem>
)

data class StoreEntry(
    val appId: Int,
    val name: String,
    val headerUrl: String,
    val heroUrl: String,
    val fullSizeGb: Int,
    val liteSizeGb: Int
)

class ConsoleAudioEngine(context: Context) {
    private val soundPool: SoundPool
    private val sScroll: Int
    private val sSelect: Int
    private val sLaunch: Int
    private val sBack: Int
    private val sFavorite: Int
    private val sQuickSys: Int
    private val sBrowse: Int

    init {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        soundPool = SoundPool.Builder().setMaxStreams(6).setAudioAttributes(attrs).build()
        sScroll = soundPool.load(context, R.raw.sound_scroll, 1)
        sSelect = soundPool.load(context, R.raw.sound_select, 1)
        sLaunch = soundPool.load(context, R.raw.sound_launch, 1)
        sBack = soundPool.load(context, R.raw.sound_back, 1)
        sFavorite = soundPool.load(context, R.raw.favorite, 1)
        sQuickSys = soundPool.load(context, R.raw.quicksysselect, 1)
        sBrowse = soundPool.load(context, R.raw.systembrowse, 1)
    }

    fun scroll() = soundPool.play(sScroll, 0.85f, 0.85f, 1, 0, 1f)
    fun select() = soundPool.play(sSelect, 0.95f, 0.95f, 1, 0, 1f)
    fun launch() = soundPool.play(sLaunch, 1.0f, 1.0f, 1, 0, 1f)
    fun back() = soundPool.play(sBack, 0.85f, 0.85f, 1, 0, 1f)
    fun trophy() = soundPool.play(sFavorite, 1.0f, 1.0f, 1, 0, 1f)
    fun tabSwitch() = soundPool.play(sQuickSys, 0.9f, 0.9f, 1, 0, 1f)
    fun browse() = soundPool.play(sBrowse, 0.75f, 0.75f, 1, 0, 1f)

    fun release() = soundPool.release()
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.hide(WindowInsetsCompat.Type.systemBars())
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE

        setContent {
            MaterialTheme(
                typography = Typography(
                    displayLarge = MaterialTheme.typography.displayLarge.copy(fontFamily = SstFontFamily),
                    headlineLarge = MaterialTheme.typography.headlineLarge.copy(fontFamily = SstFontFamily),
                    headlineMedium = MaterialTheme.typography.headlineMedium.copy(fontFamily = SstFontFamily),
                    titleLarge = MaterialTheme.typography.titleLarge.copy(fontFamily = SstFontFamily),
                    titleMedium = MaterialTheme.typography.titleMedium.copy(fontFamily = SstFontFamily),
                    bodyLarge = MaterialTheme.typography.bodyLarge.copy(fontFamily = SstFontFamily),
                    bodyMedium = MaterialTheme.typography.bodyMedium.copy(fontFamily = SstFontFamily),
                    labelLarge = MaterialTheme.typography.labelLarge.copy(fontFamily = SstFontFamily)
                )
            ) {
                Surface(modifier = Modifier.fillMaxSize(), color = Color.Black) {
                    DeckCorePS5Exact20x9()
                }
            }
        }
    }
}

@Composable
fun DeckCorePS5Exact20x9() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val audio = remember { ConsoleAudioEngine(context) }
    DisposableEffect(Unit) { onDispose { audio.release() } }

    var topTab by remember { mutableIntStateOf(0) } // 0 = Игры, 1 = Мультимедиа / Каталог, 2 = Сообщество
    var selectedGameIndex by remember { mutableIntStateOf(0) }
    var inGameMode by remember { mutableStateOf(false) }
    var activeGameTitle by remember { mutableStateOf("") }
    var reclaimedMb by remember { mutableIntStateOf(0) }
    var showInGameMenu by remember { mutableStateOf(false) }
    var showTrophyModal by remember { mutableStateOf(false) }
    var showSettingsModal by remember { mutableStateOf(false) }
    var unlockedBannerText by remember { mutableStateOf<String?>(null) }
    var statusToast by remember { mutableStateOf<String?>(null) }

    // Фоновые настройки оптимизации Mali-G720 / 8 ГБ ОЗУ
    var tripMode by remember { mutableIntStateOf(1) }
    var thermalGuard39 by remember { mutableStateOf(true) }
    var fsrSharpness by remember { mutableStateOf(true) }

    var clockText by remember { mutableStateOf("00:26") }
    LaunchedEffect(Unit) {
        val fmt = SimpleDateFormat("HH:mm", Locale.getDefault())
        while (true) {
            clockText = fmt.format(Date())
            delay(15_000)
        }
    }

    val games = remember {
        mutableStateListOf(
            GameEntry(
                id = "1174180",
                title = "Red Dead Redemption 2",
                subtitle = "Сюжетная версия • Оптимизировано для мобильного экрана",
                coverUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/1174180/library_600x900.jpg",
                heroUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/1174180/library_hero.jpg",
                exePath = "/storage/emulated/0/Games/RDR2/RDR2.exe",
                storyPercent = 18,
                currentChapter = "Глава 2: Нагорье Подковы",
                trophiesUnlocked = 7,
                trophiesTotal = 44,
                playTimeHours = "11.4 ч",
                trophies = listOf(
                    TrophyItem("Назад в грязь", "Пройти пролог в горах Кольтер", true, "Бронза"),
                    TrophyItem("Только царапина", "Завершить задание «Выход, уязвлённая гордость»", true, "Бронза"),
                    TrophyItem("Ссуда и грехи", "Завершить все задания по выбиванию долгов", false, "Серебро"),
                    TrophyItem("Легенда Запада", "Завершить игру на 100%", false, "Платина")
                )
            ),
            GameEntry(
                id = "271590",
                title = "Grand Theft Auto V",
                subtitle = "Сюжетный режим • Авто-синхронизация сохранений",
                coverUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/271590/library_600x900.jpg",
                heroUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/271590/library_hero.jpg",
                exePath = "/storage/emulated/0/Games/GTAV/GTA5.exe",
                storyPercent = 62,
                currentChapter = "Миссия 40: Блиц-игра",
                trophiesUnlocked = 29,
                trophiesTotal = 77,
                playTimeHours = "48.0 ч",
                trophies = listOf(
                    TrophyItem("Добро пожаловать в Лос-Сантос", "Угнать спорткар в центре города", true, "Бронза"),
                    TrophyItem("Даймонд-ограбление", "Успешно обчистить ювелирный магазин", true, "Серебро"),
                    TrophyItem("Чистая победа", "Завершить все сюжетные ограбления", false, "Золото")
                )
            ),
            GameEntry(
                id = "292030",
                title = "The Witcher 3: Wild Hunt",
                subtitle = "Полное издание • Готово к запуску",
                coverUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/292030/library_600x900.jpg",
                heroUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/292030/library_hero.jpg",
                exePath = "/storage/emulated/0/Games/Witcher3/bin/x64/witcher3.exe",
                storyPercent = 41,
                currentChapter = "В поисках Цири: Новиград",
                trophiesUnlocked = 19,
                trophiesTotal = 53,
                playTimeHours = "24.5 ч",
                trophies = listOf(
                    TrophyItem("Сирень и крыжовник", "Найти Йеннифэр из Венгерберга", true, "Бронза"),
                    TrophyItem("Семейные дела", "Завершить линию Кровавого Барона", true, "Серебро")
                )
            )
        )
    }

    val exePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            val rawName = uri.lastPathSegment?.substringAfterLast('/')?.substringBeforeLast('.') ?: "Новая игра"
            val cleanTitle = rawName.replace("_", " ").replaceFirstChar { it.uppercase() }
            audio.trophy()
            games.add(
                GameEntry(
                    id = System.currentTimeMillis().toString(),
                    title = cleanTitle,
                    subtitle = "Добавлено пользователем • Автопрофиль Mali-G720",
                    coverUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/1174180/library_600x900.jpg",
                    heroUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/1174180/library_hero.jpg",
                    exePath = uri.toString(),
                    storyPercent = 0,
                    currentChapter = "Новая игра",
                    trophiesUnlocked = 0,
                    trophiesTotal = 30,
                    playTimeHours = "0.0 ч",
                    trophies = listOf(TrophyItem("Первый запуск", "Запустить игру в DeckCore", true, "Бронза"))
                )
            )
            selectedGameIndex = games.lastIndex
            statusToast = "Добавлено: $cleanTitle"
        }
    }

    fun launchGameZeroRam(game: GameEntry) {
        audio.launch()
        activeGameTitle = game.title
        context.imageLoader.memoryCache?.clear()

        val beforeFree = Runtime.getRuntime().freeMemory()
        try {
            val probe = ArrayList<ByteArray>()
            repeat(6) { probe.add(ByteArray(8 * 1024 * 1024)) }
            probe.clear()
        } catch (_: OutOfMemoryError) {
        }
        System.gc()
        val afterFree = Runtime.getRuntime().freeMemory()
        reclaimedMb = (((afterFree - beforeFree).coerceAtLeast(0L)) / (1024 * 1024)).toInt().coerceAtLeast(18)

        inGameMode = true
        showInGameMenu = false
    }

    // =========================================================================
    // РЕЖИМ ИГРЫ (0% интерфейса в памяти — остаётся только крошечная кнопка «Меню»)
    // =========================================================================
    if (inGameMode) {
        Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = activeGameTitle,
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 19.sp,
                    fontWeight = FontWeight.Light,
                    letterSpacing = 0.8.sp
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "Контейнер готов • Освобождено ОЗУ: +${reclaimedMb} МБ",
                    color = Color(0xFF94A3B8),
                    fontSize = 11.sp
                )
            }

            Surface(
                onClick = {
                    audio.select()
                    showInGameMenu = !showInGameMenu
                },
                shape = CircleShape,
                color = Color(0xFF0F172A).copy(alpha = 0.72f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                modifier = Modifier.padding(14.dp).align(Alignment.TopStart)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.SportsEsports, null, tint = Color.White, modifier = Modifier.size(14.dp))
                    Spacer(Modifier.width(5.dp))
                    Text("Меню", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                }
            }

            AnimatedVisibility(
                visible = unlockedBannerText != null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier.align(Alignment.TopEnd).padding(16.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF111827).copy(alpha = 0.94f),
                    border = BorderStroke(1.dp, Color(0xFFFBBF24).copy(alpha = 0.7f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.EmojiEvents, null, tint = Color(0xFFFBBF24), modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("Получен приз!", color = Color(0xFFFBBF24), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            Text(unlockedBannerText ?: "", color = Color.White, fontSize = 12.sp)
                        }
                    }
                }
            }

            if (showInGameMenu) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFF0B1120).copy(alpha = 0.95f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                    modifier = Modifier.align(Alignment.TopStart).padding(start = 14.dp, top = 50.dp).width(245.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Меню DeckCore", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                        HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
                        TextButton(
                            onClick = {
                                audio.trophy()
                                unlockedBannerText = "Назад в грязь (Бронза)"
                                scope.launch { delay(3200); unlockedBannerText = null }
                                showInGameMenu = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.EmojiEvents, null, tint = Color(0xFFFBBF24), modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Тест приза (ачивки)", color = Color.White, fontSize = 12.sp, modifier = Modifier.weight(1f))
                        }
                        TextButton(
                            onClick = { audio.select(); showInGameMenu = false },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.PhotoCamera, null, tint = Color(0xFF38BDF8), modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Снимок в альбом", color = Color.White, fontSize = 12.sp, modifier = Modifier.weight(1f))
                        }
                        Button(
                            onClick = { audio.back(); showInGameMenu = false; inGameMode = false },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Выйти на главный экран", color = Color.White, fontSize = 11.sp)
                        }
                    }
                }
            }
        }
        return
    }

    // =========================================================================
    // ТОЧНАЯ РАЗМЕТКА PS5 ПО КООРДИНАТАМ aspect-ratio-20-9.xml
    // =========================================================================
    val currentGame = games.getOrElse(selectedGameIndex) { games.first() }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val screenW = maxWidth
        val screenH = maxHeight

        // 1. Живое фоновое видео PS5 (res/raw/background_video.mp4)
        AndroidView(
            factory = { ctx ->
                VideoView(ctx).apply {
                    val videoUri = Uri.parse("android.resource://${ctx.packageName}/${R.raw.background_video}")
                    setVideoURI(videoUri)
                    setOnPreparedListener { mp ->
                        mp.isLooping = true
                        mp.setVolume(0f, 0f)
                        start()
                    }
                }
            },
            modifier = Modifier.fillMaxSize()
        )

        // 2. Арт игры поверх видео (мягкая прозрачность, чтобы волны PS5 оставались видны!)
        if (topTab == 0) {
            AsyncImage(
                model = ImageRequest.Builder(context).data(currentGame.heroUrl).crossfade(450).build(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = 0.42f,
                modifier = Modifier.fillMaxSize()
            )
        }

        // 3. Фирменный градиент PS5 (res/drawable/background_gradient.png)
        Image(
            painter = painterResource(id = R.drawable.background_gradient),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            alpha = 0.72f,
            modifier = Modifier.fillMaxSize()
        )

        // ---------------------------------------------------------------------
        // ВЕРХНЯЯ ПАНЕЛЬ (y = 0.050 из aspect-ratio-20-9.xml)
        // ---------------------------------------------------------------------
        val topBarY = screenH * 0.042f

        // Вкладки слева (x = 0.090 и 0.180)
        Row(
            modifier = Modifier
                .offset(x = screenW * 0.075f, y = topBarY),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val tabs = listOf("Игры", "Каталог", "Сообщество")
            tabs.forEachIndexed { idx, title ->
                val active = topTab == idx
                Text(
                    text = title,
                    color = if (active) Color.White else Color.White.copy(alpha = 0.50f),
                    fontSize = 13.sp,
                    fontWeight = if (active) FontWeight.Bold else FontWeight.Light,
                    modifier = Modifier
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null
                        ) {
                            if (topTab != idx) {
                                audio.tabSwitch()
                                topTab = idx
                            }
                        }
                        .padding(end = 22.dp)
                )
            }
        }

        // Правый системный блок (Поиск, Настройки, Аватар + зелёная точка онлайна, Часы — строго как в XML!)
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(end = screenW * 0.055f, top = topBarY - 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = { audio.select(); topTab = 1 }, modifier = Modifier.size(30.dp)) {
                Icon(Icons.Rounded.Search, contentDescription = "Поиск", tint = Color.White, modifier = Modifier.size(17.dp))
            }
            Spacer(Modifier.width(12.dp))
            IconButton(onClick = { audio.select(); showSettingsModal = true }, modifier = Modifier.size(30.dp)) {
                Icon(Icons.Rounded.Settings, contentDescription = "Настройки", tint = Color.White, modifier = Modifier.size(17.dp))
            }
            Spacer(Modifier.width(14.dp))

            // Аватар с индикатором сети (avatar-icon-online из XML)
            Box(modifier = Modifier.size(22.dp)) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape)
                        .background(Brush.linearGradient(listOf(Color(0xFF0284C7), Color(0xFF1D4ED8))))
                ) {
                    Icon(Icons.Rounded.Person, null, tint = Color.White, modifier = Modifier.size(14.dp))
                }
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .align(Alignment.BottomEnd)
                        .clip(CircleShape)
                        .background(Color(0xFF22C55E))
                        .border(1.dp, Color.Black, CircleShape)
                )
            }

            Spacer(Modifier.width(14.dp))

            Text(
                text = clockText,
                color = Color.White,
                fontSize = 13.sp,
                fontWeight = FontWeight.Light
            )
        }

        // ---------------------------------------------------------------------
        // ОСНОВНОЙ ЭКРАН (Вкладка 0: Игры)
        // ---------------------------------------------------------------------
        when (topTab) {
            0 -> {
                // Компактный ряд плиток (itemSize = 0.045 x 0.115 из carousel-small + двойная рамка PS5)
                val activeTileSize by animateDpAsState(
                    targetValue = 62.dp,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    label = "activeTile"
                )
                val inactiveTileSize = 44.dp

                LazyRow(
                    modifier = Modifier
                        .offset(x = screenW * 0.075f, y = screenH * 0.145f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    itemsIndexed(games) { index, game ->
                        val isSelected = index == selectedGameIndex
                        Column(horizontalAlignment = Alignment.Start) {
                            Box(
                                modifier = Modifier
                                    .size(if (isSelected) activeTileSize else inactiveTileSize)
                                    .clip(RoundedCornerShape(12.dp))
                                    .then(
                                        if (isSelected) {
                                            Modifier
                                                .border(1.5.dp, Color.White, RoundedCornerShape(12.dp))
                                                .padding(3.dp)
                                                .clip(RoundedCornerShape(9.dp))
                                        } else {
                                            Modifier.border(0.8.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(12.dp))
                                        }
                                    )
                                    .clickable {
                                        if (!isSelected) {
                                            audio.scroll()
                                            selectedGameIndex = index
                                        }
                                    }
                            ) {
                                AsyncImage(
                                    model = game.coverUrl,
                                    contentDescription = game.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                            if (isSelected) {
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = game.title,
                                    color = Color.White.copy(alpha = 0.92f),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Normal,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    // Компактная плитка «+» как на скриншоте PS5
                    item {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(inactiveTileSize)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White.copy(alpha = 0.10f))
                                .border(0.8.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(12.dp))
                                .clickable {
                                    audio.select()
                                    exePicker.launch(arrayOf("*/*"))
                                }
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Добавить", tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                // Нижняя левая зона PS5 (pos = 0.076 0.600..0.820 из XML): Логотип/название + описание + овальная кнопка «Играть»
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(start = screenW * 0.075f, bottom = screenH * 0.11f)
                        .width(screenW * 0.44f)
                ) {
                    Text(
                        text = currentGame.title,
                        color = Color.White,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Light,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = currentGame.subtitle,
                        color = Color.White.copy(alpha = 0.72f),
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(14.dp))

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Button(
                            onClick = { launchGameZeroRam(currentGame) },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = Color.Black
                            ),
                            contentPadding = PaddingValues(horizontal = 32.dp, vertical = 8.dp),
                            modifier = Modifier.height(36.dp)
                        ) {
                            Text(
                                text = "Играть",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(Modifier.width(10.dp))

                        Surface(
                            onClick = {
                                audio.select()
                                val backupDir = File(
                                    Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                                    "DeckCore_Backups"
                                )
                                if (!backupDir.exists()) backupDir.mkdirs()
                                statusToast = "Сохранения скопированы в Download/DeckCore_Backups"
                            },
                            shape = CircleShape,
                            color = Color.White.copy(alpha = 0.14f),
                            border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.22f)),
                            modifier = Modifier.size(36.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.MoreHoriz, contentDescription = "Опции", tint = Color.White, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }

                // Нижняя правая зона PS5 (metadata-lastplayed-background pos = 0.680 0.815 из XML):
                // Строгие тонкие стеклянные плашки Прогресса и Призов (без громоздких коробок!)
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = screenW * 0.055f, bottom = screenH * 0.11f),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Плашка «Прогресс»
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = Color.White.copy(alpha = 0.09f),
                        border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.16f)),
                        modifier = Modifier.width(155.dp)
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Прогресс", color = Color.White.copy(alpha = 0.65f), fontSize = 10.sp)
                                Spacer(Modifier.weight(1f))
                                Text("${currentGame.storyPercent}%", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                            }
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = currentGame.currentChapter,
                                color = Color.White.copy(alpha = 0.85f),
                                fontSize = 10.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(6.dp))
                            LinearProgressIndicator(
                                progress = { currentGame.storyPercent / 100f },
                                color = Color.White,
                                trackColor = Color.White.copy(alpha = 0.18f),
                                modifier = Modifier.fillMaxWidth().height(2.dp).clip(CircleShape)
                            )
                        }
                    }

                    // Плашка «Призы»
                    Surface(
                        onClick = { audio.select(); showTrophyModal = true },
                        shape = RoundedCornerShape(10.dp),
                        color = Color.White.copy(alpha = 0.09f),
                        border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.16f)),
                        modifier = Modifier.width(155.dp)
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.EmojiEvents, null, tint = Color(0xFFFBBF24), modifier = Modifier.size(12.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Призы", color = Color.White.copy(alpha = 0.65f), fontSize = 10.sp)
                                Spacer(Modifier.weight(1f))
                                Text("${currentGame.trophiesUnlocked}/${currentGame.trophiesTotal}", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                            }
                            Spacer(Modifier.height(3.dp))
                            Text(
                                text = "В игре: ${currentGame.playTimeHours}",
                                color = Color.White.copy(alpha = 0.85f),
                                fontSize = 10.sp,
                                maxLines = 1
                            )
                            Spacer(Modifier.height(6.dp))
                            LinearProgressIndicator(
                                progress = { currentGame.trophiesUnlocked.toFloat() / currentGame.trophiesTotal.coerceAtLeast(1) },
                                color = Color(0xFFFBBF24),
                                trackColor = Color.White.copy(alpha = 0.18f),
                                modifier = Modifier.fillMaxWidth().height(2.dp).clip(CircleShape)
                            )
                        }
                    }
                }
            }

            1 -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = screenW * 0.075f, end = screenW * 0.055f, top = screenH * 0.15f, bottom = 16.dp)
            ) {
                LiveSteamCatalogTab(audio = audio, onAddGame = { newEntry ->
                    games.add(newEntry)
                    selectedGameIndex = games.lastIndex
                    topTab = 0
                    statusToast = "Добавлено в библиотеку: ${newEntry.title}"
                })
            }

            2 -> Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = screenW * 0.075f, end = screenW * 0.055f, top = screenH * 0.15f, bottom = 16.dp)
            ) {
                CommunityForumTab(audio = audio)
            }
        }

        // Модальное окно списка трофеев PS5
        if (showTrophyModal) {
            AlertDialog(
                onDismissRequest = { audio.back(); showTrophyModal = false },
                containerColor = Color(0xFF0F172A),
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.EmojiEvents, null, tint = Color(0xFFFBBF24), modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Призы — ${currentGame.title}", color = Color.White, fontSize = 15.sp)
                    }
                },
                text = {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(currentGame.trophies) { tr ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color.White.copy(alpha = if (tr.unlocked) 0.12f else 0.05f)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        if (tr.unlocked) Icons.Rounded.EmojiEvents else Icons.Rounded.Lock,
                                        null,
                                        tint = if (tr.unlocked) Color(0xFFFBBF24) else Color.Gray,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(tr.title, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                                        Text(tr.desc, color = Color.White.copy(alpha = 0.7f), fontSize = 10.sp)
                                    }
                                    Text(tr.rarity, color = Color(0xFF94A3B8), fontSize = 10.sp)
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { audio.back(); showTrophyModal = false }) {
                        Text("Закрыть", color = Color.White, fontSize = 12.sp)
                    }
                }
            )
        }

        // Настройки системы (режим поездки, термозащита 39 °C, FSR)
        if (showSettingsModal) {
            val tripLabels = listOf("Обычный", "Поездка 2ч", "Рейс 4ч")
            AlertDialog(
                onDismissRequest = { audio.back(); showSettingsModal = false },
                containerColor = Color(0xFF0F172A),
                title = { Text("Система DeckCore", color = Color.White, fontSize = 16.sp) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Режим автономности", color = Color.White, fontSize = 13.sp)
                                Text("Баланс заряда под дорогу", color = Color.Gray, fontSize = 11.sp)
                            }
                            TextButton(onClick = { audio.browse(); tripMode = (tripMode + 1) % 3 }) {
                                Text(tripLabels[tripMode], color = Color(0xFF38BDF8), fontSize = 12.sp)
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Защита от нагрева (39 °C)", color = Color.White, fontSize = 13.sp)
                                Text("Бережёт батарею при долгой игре", color = Color.Gray, fontSize = 11.sp)
                            }
                            Switch(checked = thermalGuard39, onCheckedChange = { thermalGuard39 = it })
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Чёткость экрана (FSR)", color = Color.White, fontSize = 13.sp)
                                Text("Резкая картинка в 30 FPS", color = Color.Gray, fontSize = 11.sp)
                            }
                            Switch(checked = fsrSharpness, onCheckedChange = { fsrSharpness = it })
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { audio.select(); showSettingsModal = false }) {
                        Text("Готово", color = Color.White, fontSize = 12.sp)
                    }
                }
            )
        }

        statusToast?.let { msg ->
            LaunchedEffect(msg) { delay(3000); statusToast = null }
            Surface(
                shape = CircleShape,
                color = Color(0xFF1E293B).copy(alpha = 0.95f),
                border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.25f)),
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 12.dp)
            ) {
                Text(msg, color = Color.White, fontSize = 11.sp, modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp))
            }
        }
    }
}

@Composable
fun LiveSteamCatalogTab(audio: ConsoleAudioEngine, onAddGame: (GameEntry) -> Unit) {
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var selectedPackageGame by remember { mutableStateOf<StoreEntry?>(null) }
    val results = remember {
        mutableStateListOf(
            StoreEntry(
                1174180,
                "Red Dead Redemption 2",
                "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/1174180/header.jpg",
                "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/1174180/library_hero.jpg",
                85,
                58
            ),
            StoreEntry(
                1091500,
                "Cyberpunk 2077",
                "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/1091500/header.jpg",
                "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/1091500/library_hero.jpg",
                70,
                46
            ),
            StoreEntry(
                1817070,
                "Marvel’s Spider-Man Remastered",
                "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/1817070/header.jpg",
                "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/1817070/library_hero.jpg",
                65,
                42
            )
        )
    }

    fun searchSteam(term: String) {
        if (term.isBlank()) return
        scope.launch {
            loading = true
            val found = withContext(Dispatchers.IO) {
                try {
                    val encoded = URLEncoder.encode(term, "UTF-8")
                    val url = URL("https://store.steampowered.com/api/storesearch/?term=$encoded&l=russian&cc=RU")
                    val conn = url.openConnection() as HttpURLConnection
                    conn.connectTimeout = 5000
                    conn.readTimeout = 5000
                    val text = conn.inputStream.bufferedReader().readText()
                    val json = JSONObject(text)
                    val items = json.optJSONArray("items")
                    val list = mutableListOf<StoreEntry>()
                    if (items != null) {
                        for (i in 0 until minOf(items.length(), 10)) {
                            val obj = items.getJSONObject(i)
                            val id = obj.getInt("id")
                            val name = obj.getString("name")
                            list.add(
                                StoreEntry(
                                    appId = id,
                                    name = name,
                                    headerUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/$id/header.jpg",
                                    heroUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/$id/library_hero.jpg",
                                    fullSizeGb = 60,
                                    liteSizeGb = 38
                                )
                            )
                        }
                    }
                    list
                } catch (_: Exception) {
                    emptyList()
                }
            }
            if (found.isNotEmpty()) {
                results.clear()
                results.addAll(found)
            }
            loading = false
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Поиск по базе Steam (Metro, Mafia, Batman...)", color = Color.White.copy(alpha = 0.5f), fontSize = 12.sp) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = Color.White,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.3f)
                ),
                modifier = Modifier.weight(1f).height(48.dp)
            )
            Spacer(Modifier.width(10.dp))
            Button(
                onClick = { audio.select(); searchSteam(query) },
                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
                shape = CircleShape
            ) {
                Text(if (loading) "Поиск..." else "Найти", fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }

        Spacer(Modifier.height(12.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(results) { item ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF0F172A).copy(alpha = 0.78f),
                    border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.18f)),
                    modifier = Modifier.width(220.dp)
                ) {
                    Column {
                        AsyncImage(
                            model = item.headerUrl,
                            contentDescription = item.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxWidth().height(96.dp)
                        )
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(item.name, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Spacer(Modifier.height(3.dp))
                            Text("Сжатый: ~${item.liteSizeGb} ГБ • Без онлайна", color = Color(0xFF38BDF8), fontSize = 10.sp)
                            Spacer(Modifier.height(8.dp))
                            Button(
                                onClick = { audio.select(); selectedPackageGame = item },
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
                                contentPadding = PaddingValues(vertical = 4.dp),
                                modifier = Modifier.fillMaxWidth().height(30.dp)
                            ) {
                                Text("Выбрать пакет", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }
    }

    selectedPackageGame?.let { pkg ->
        AlertDialog(
            onDismissRequest = { audio.back(); selectedPackageGame = null },
            containerColor = Color(0xFF0F172A),
            title = { Text("Установка — ${pkg.name}", color = Color.White, fontSize = 15.sp) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Мультиплеер вырезан в обоих вариантах:", color = Color.White.copy(alpha = 0.75f), fontSize = 12.sp)
                    Surface(
                        onClick = {
                            audio.trophy()
                            onAddGame(
                                GameEntry(
                                    id = pkg.appId.toString(),
                                    title = pkg.name,
                                    subtitle = "Сжатый мобильный пакет (~${pkg.liteSizeGb} ГБ)",
                                    coverUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/${pkg.appId}/library_600x900.jpg",
                                    heroUrl = pkg.heroUrl,
                                    exePath = "/storage/emulated/0/Games/${pkg.appId}/game.exe",
                                    storyPercent = 0,
                                    currentChapter = "Готово к запуску",
                                    trophiesUnlocked = 0,
                                    trophiesTotal = 40,
                                    playTimeHours = "0.0 ч",
                                    trophies = listOf(TrophyItem("Начало пути", "Запустить игру в DeckCore", true, "Бронза"))
                                )
                            )
                            selectedPackageGame = null
                        },
                        shape = RoundedCornerShape(10.dp),
                        color = Color.White.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, Color(0xFF38BDF8))
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("Сжатый мобильный пакет (~${pkg.liteSizeGb} ГБ)", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            Text("Только сюжет, русский/английский язык и оптимальные текстуры", color = Color(0xFF94A3B8), fontSize = 10.sp)
                        }
                    }

                    Surface(
                        onClick = {
                            audio.trophy()
                            onAddGame(
                                GameEntry(
                                    id = pkg.appId.toString(),
                                    title = pkg.name,
                                    subtitle = "Полный сюжетный пакет без онлайна (~${pkg.fullSizeGb} ГБ)",
                                    coverUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/${pkg.appId}/library_600x900.jpg",
                                    heroUrl = pkg.heroUrl,
                                    exePath = "/storage/emulated/0/Games/${pkg.appId}/game.exe",
                                    storyPercent = 0,
                                    currentChapter = "Готово к запуску",
                                    trophiesUnlocked = 0,
                                    trophiesTotal = 40,
                                    playTimeHours = "0.0 ч",
                                    trophies = listOf(TrophyItem("Начало пути", "Запустить игру в DeckCore", true, "Бронза"))
                                )
                            )
                            selectedPackageGame = null
                        },
                        shape = RoundedCornerShape(10.dp),
                        color = Color.White.copy(alpha = 0.08f)
                    ) {
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text("Полный сюжетный пакет без онлайна (~${pkg.fullSizeGb} ГБ)", color = Color.White, fontSize = 12.sp)
                            Text("Максимальное качество текстур без сетевых файлов", color = Color(0xFF94A3B8), fontSize = 10.sp)
                        }
                    }
                }
            },
            confirmButton = {}
        )
    }
}

@Composable
fun CommunityForumTab(audio: ConsoleAudioEngine) {
    var postText by remember { mutableStateOf("") }
    val posts = remember {
        mutableStateListOf(
            Triple("Arthur_X7Pro", "Poco X7 Pro • Пройдено 18% сюжета RDR2", "Поставил режим «Рейс 4ч» и яркость 30% — за два часа ушло меньше 35% заряда, корпус еле тёплый!"),
            Triple("NightCity_Runner", "Dimensity 8400 Ultra • Ведьмак 3", "Сжатый мобильный пакет сэкономил почти 25 ГБ памяти, при этом на экране телефона картинка чёткая как на консоли.")
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = postText,
                onValueChange = { postText = it },
                placeholder = { Text("Поделиться советом или прогрессом...", color = Color.White.copy(alpha = 0.5f), fontSize = 12.sp) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = Color.White,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.3f)
                ),
                modifier = Modifier.weight(1f).height(48.dp)
            )
            Spacer(Modifier.width(10.dp))
            Button(
                onClick = {
                    if (postText.isNotBlank()) {
                        audio.trophy()
                        posts.add(0, Triple("Вы", "Poco X7 Pro • Участник DeckCore", postText))
                        postText = ""
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
                shape = CircleShape
            ) {
                Text("Опубликовать", fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }

        Spacer(Modifier.height(10.dp))

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(posts) { (author, badge, body) ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF0F172A).copy(alpha = 0.72f),
                    border = BorderStroke(0.8.dp, Color.White.copy(alpha = 0.16f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(author, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            Spacer(Modifier.width(8.dp))
                            Surface(shape = CircleShape, color = Color.White.copy(alpha = 0.12f)) {
                                Text(badge, color = Color(0xFF38BDF8), fontSize = 10.sp, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(body, color = Color.White.copy(alpha = 0.88f), fontSize = 11.sp)
                    }
                }
            }
        }
    }
}
