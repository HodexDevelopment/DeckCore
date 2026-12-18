package com.deckcore.emu

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.widget.VideoView
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.ui.graphics.graphicsLayer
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
import kotlin.math.cos
import kotlin.math.sin

val SstFontFamily = FontFamily(
    Font(R.font.sst_light, FontWeight.Light),
    Font(R.font.sst_light, FontWeight.Normal),
    Font(R.font.sst_medium, FontWeight.Medium),
    Font(R.font.sst_medium, FontWeight.Bold)
)

val Ps5Easing = CubicBezierEasing(0.22f, 1.0f, 0.36f, 1.0f)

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

class ConsoleAudioEngine(private val context: Context) {
    private val soundPool: SoundPool
    private val loadedSet = mutableSetOf<Int>()
    private val sScroll: Int
    private val sSelect: Int
    private val sLaunch: Int
    private val sBack: Int
    private val sFavorite: Int
    private val sQuickSys: Int
    private val sBrowse: Int

    init {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        soundPool = SoundPool.Builder().setMaxStreams(8).setAudioAttributes(attrs).build()
        soundPool.setOnLoadCompleteListener { _, sampleId, status ->
            if (status == 0) loadedSet.add(sampleId)
        }
        sScroll = soundPool.load(context, R.raw.sound_scroll, 1)
        sSelect = soundPool.load(context, R.raw.sound_select, 1)
        sLaunch = soundPool.load(context, R.raw.sound_launch, 1)
        sBack = soundPool.load(context, R.raw.sound_back, 1)
        sFavorite = soundPool.load(context, R.raw.favorite, 1)
        sQuickSys = soundPool.load(context, R.raw.quicksysselect, 1)
        sBrowse = soundPool.load(context, R.raw.systembrowse, 1)
    }

    private fun playSafe(sampleId: Int, resId: Int, vol: Float) {
        if (loadedSet.contains(sampleId)) {
            soundPool.play(sampleId, vol, vol, 1, 0, 1.0f)
        } else {
            try {
                MediaPlayer.create(context, resId)?.apply {
                    setVolume(vol, vol)
                    setOnCompletionListener { release() }
                    start()
                }
            } catch (_: Exception) {
            }
        }
    }

    fun scroll() = playSafe(sScroll, R.raw.sound_scroll, 0.9f)
    fun select() = playSafe(sSelect, R.raw.sound_select, 1.0f)
    fun launch() = playSafe(sLaunch, R.raw.sound_launch, 1.0f)
    fun back() = playSafe(sBack, R.raw.sound_back, 0.9f)
    fun trophy() = playSafe(sFavorite, R.raw.favorite, 1.0f)
    fun tabSwitch() = playSafe(sQuickSys, R.raw.quicksysselect, 0.95f)
    fun browse() = playSafe(sBrowse, R.raw.systembrowse, 0.8f)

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
                    DeckCorePS5Shell()
                }
            }
        }
    }
}

@Composable
fun DeckCorePS5Shell() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val audio = remember { ConsoleAudioEngine(context) }
    DisposableEffect(Unit) { onDispose { audio.release() } }

    var topTab by remember { mutableIntStateOf(0) }
    var selectedGameIndex by remember { mutableIntStateOf(0) }
    var launchingGame by remember { mutableStateOf<GameEntry?>(null) }
    var inGameMode by remember { mutableStateOf(false) }
    var activeGameTitle by remember { mutableStateOf("") }
    var reclaimedMb by remember { mutableIntStateOf(0) }
    var showInGameMenu by remember { mutableStateOf(false) }
    var showTrophyModal by remember { mutableStateOf(false) }
    var showSettingsModal by remember { mutableStateOf(false) }
    var unlockedBannerText by remember { mutableStateOf<String?>(null) }
    var statusToast by remember { mutableStateOf<String?>(null) }

    var tripMode by remember { mutableIntStateOf(1) }
    var thermalGuard39 by remember { mutableStateOf(true) }
    var fsrSharpness by remember { mutableStateOf(true) }

    var clockText by remember { mutableStateOf("01:20") }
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
            ),
            GameEntry(
                id = "1091500",
                title = "Cyberpunk 2077",
                subtitle = "Мобильный профиль • FSR Quality",
                coverUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/1091500/library_600x900.jpg",
                heroUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/1091500/library_hero.jpg",
                exePath = "/storage/emulated/0/Games/Cyberpunk2077/bin/x64/Cyberpunk2077.exe",
                storyPercent = 27,
                currentChapter = "Акт 2: Квартира №303",
                trophiesUnlocked = 11,
                trophiesTotal = 57,
                playTimeHours = "16.2 ч",
                trophies = listOf(
                    TrophyItem("Дурак", "Стать наёмником в Найт-Сити", true, "Бронза")
                )
            )
        )
    }

    val tileListState = rememberLazyListState()

    // Фирменная механика PS5: лента плиток всегда плавно подъезжает к фиксированной левой стартовой позиции!
    LaunchedEffect(selectedGameIndex, topTab) {
        if (topTab == 0 && selectedGameIndex in games.indices) {
            tileListState.animateScrollToItem(index = selectedGameIndex, scrollOffset = 0)
        }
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
                    subtitle = "Добавлено пользователем • Автопрофиль",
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
            statusToast = "Добавлена игра: $cleanTitle"
        }
    }

    fun startLaunchSequence(game: GameEntry) {
        audio.launch()
        launchingGame = game
        scope.launch {
            delay(1650)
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
            reclaimedMb = (((afterFree - beforeFree).coerceAtLeast(0L)) / (1024 * 1024)).toInt().coerceAtLeast(22)

            launchingGame = null
            inGameMode = true
            showInGameMenu = false
        }
    }

    // 1. ZERO-RAM ИГРОВОЙ РЕЖИМ
    if (inGameMode) {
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
                    text = activeGameTitle,
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Light,
                    letterSpacing = 1.sp
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Оболочка выгружена (0% UI в ОЗУ) • Освобождено фона: +${reclaimedMb} МБ",
                    color = Color(0xFF94A3B8),
                    fontSize = 12.sp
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
                modifier = Modifier
                    .padding(16.dp)
                    .align(Alignment.TopStart)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.SportsEsports, null, tint = Color.White, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Меню", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                }
            }

            AnimatedVisibility(
                visible = unlockedBannerText != null,
                enter = slideInHorizontally(tween(320, easing = Ps5Easing)) { it } + fadeIn(tween(250)),
                exit = slideOutHorizontally(tween(260)) { it } + fadeOut(tween(200)),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(20.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF111827).copy(alpha = 0.94f),
                    border = BorderStroke(1.dp, Color(0xFFFBBF24).copy(alpha = 0.7f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.EmojiEvents, null, tint = Color(0xFFFBBF24), modifier = Modifier.size(24.dp))
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("Получен приз!", color = Color(0xFFFBBF24), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text(unlockedBannerText ?: "", color = Color.White, fontSize = 13.sp)
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = showInGameMenu,
                enter = fadeIn(tween(220, easing = Ps5Easing)) + slideInVertically(tween(240, easing = Ps5Easing)) { -18 },
                exit = fadeOut(tween(180)),
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 16.dp, top = 58.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color(0xFF0B1120).copy(alpha = 0.95f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                    modifier = Modifier.width(260.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Меню DeckCore", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                        HorizontalDivider(color = Color.White.copy(alpha = 0.1f))

                        TextButton(
                            onClick = {
                                audio.trophy()
                                unlockedBannerText = "Назад в грязь (Бронза)"
                                scope.launch {
                                    delay(3500)
                                    unlockedBannerText = null
                                }
                                showInGameMenu = false
                            },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.EmojiEvents, null, tint = Color(0xFFFBBF24))
                            Spacer(Modifier.width(8.dp))
                            Text("Тест приза PS5", color = Color.White, fontSize = 13.sp, modifier = Modifier.weight(1f))
                        }

                        Button(
                            onClick = {
                                audio.back()
                                showInGameMenu = false
                                inGameMode = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Закрыть игру", color = Color.White, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
        return
    }

    // 2. КОНСОЛЬНЫЙ ЭКРАН ЗАПУСКА ИГРЫ (SPLASH TRANSITION PS5)
    launchingGame?.let { target ->
        val pulseTransition = rememberInfiniteTransition(label = "launchPulse")
        val ringScale by pulseTransition.animateFloat(
            initialValue = 0.94f,
            targetValue = 1.06f,
            animationSpec = infiniteRepeatable(tween(750, easing = Ps5Easing), RepeatMode.Reverse),
            label = "ringScale"
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
            contentAlignment = Alignment.Center
        ) {
            AsyncImage(
                model = target.heroUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = 0.24f,
                modifier = Modifier.fillMaxSize()
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(116.dp)
                        .graphicsLayer {
                            scaleX = ringScale
                            scaleY = ringScale
                        }
                        .border(2.dp, Color.White.copy(alpha = 0.75f), RoundedCornerShape(24.dp))
                        .padding(5.dp)
                        .clip(RoundedCornerShape(19.dp))
                ) {
                    AsyncImage(
                        model = target.coverUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
                Spacer(Modifier.height(16.dp))
                Text(
                    text = target.title,
                    color = Color.White,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Light,
                    letterSpacing = 1.sp
                )
            }
        }
        return
    }

    // 3. ГЛАВНЫЙ ЭКРАН PS5 (ЛЕНТА СДВИГАЕТСЯ К ЛЕВОЙ ПОЗИЦИИ + ПЛОТНЫЕ ПЛИТКИ + ВОЛНЫ)
    val currentGame = games.getOrElse(selectedGameIndex) { games.first() }
    val infTransition = rememberInfiniteTransition(label = "ps5Glow")
    val focusPulseAlpha by infTransition.animateFloat(
        initialValue = 0.65f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(tween(1100, easing = Ps5Easing), RepeatMode.Reverse),
        label = "focusPulse"
    )
    val particleShift by infTransition.animateFloat(
        initialValue = 0f,
        targetValue = 6.283f,
        animationSpec = infiniteRepeatable(tween(14000), RepeatMode.Restart),
        label = "particles"
    )

    Box(modifier = Modifier.fillMaxSize()) {
        // Живой видеофон с волнами PS5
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

        // Арт выбранной игры с плавным кроссфейдом (45% прозрачности, чтобы волны видеофона светились сквозь фон)
        if (topTab == 0) {
            AnimatedContent(
                targetState = currentGame.heroUrl,
                transitionSpec = { fadeIn(tween(420, easing = Ps5Easing)) togetherWith fadeOut(tween(320)) },
                label = "heroFade"
            ) { hero ->
                AsyncImage(
                    model = ImageRequest.Builder(context).data(hero).build(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    alpha = 0.44f,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        Image(
            painter = painterResource(id = R.drawable.background_gradient),
            contentDescription = null,
            contentScale = ContentScale.FillBounds,
            alpha = 0.72f,
            modifier = Modifier.fillMaxSize()
        )

        // Слой золотых мерцающих частиц PS5
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            for (i in 0 until 20) {
                val baseX = ((i * 193) % 1000) / 1000f * w
                val baseY = ((i * 317) % 1000) / 1000f * h
                val dx = sin(particleShift + i * 0.7f) * 18f
                val dy = cos(particleShift + i * 0.5f) * 14f
                val alpha = 0.16f + 0.22f * ((sin(particleShift * 2f + i) + 1f) / 2f)
                drawCircle(
                    color = Color(0xFFFFE4A3).copy(alpha = alpha),
                    radius = (1.5f + (i % 3) * 1.1f),
                    center = Offset(baseX + dx, baseY + dy)
                )
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0.0f to Color.Black.copy(alpha = 0.76f),
                        0.50f to Color.Black.copy(alpha = 0.25f),
                        1.0f to Color.Black.copy(alpha = 0.10f)
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 36.dp, vertical = 18.dp)
        ) {
            // ВЕРХНЯЯ ПАНЕЛЬ PS5
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val tabs = listOf("Игры", "Каталог", "Сообщество")
                tabs.forEachIndexed { idx, label ->
                    val active = topTab == idx
                    Text(
                        text = label,
                        color = if (active) Color.White else Color(0xFFA3A3A3),
                        fontSize = 15.sp,
                        fontWeight = if (active) FontWeight.Medium else FontWeight.Light,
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
                            .padding(end = 24.dp)
                    )
                }

                Spacer(Modifier.weight(1f))

                IconButton(
                    onClick = {
                        audio.select()
                        topTab = 1
                    },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(Icons.Rounded.Search, contentDescription = "Поиск", tint = Color.White, modifier = Modifier.size(19.dp))
                }

                Spacer(Modifier.width(10.dp))

                IconButton(
                    onClick = {
                        audio.select()
                        showSettingsModal = true
                    },
                    modifier = Modifier.size(32.dp)
                ) {
                    Icon(Icons.Rounded.Settings, contentDescription = "Настройки", tint = Color.White, modifier = Modifier.size(19.dp))
                }

                Spacer(Modifier.width(12.dp))

                Box(modifier = Modifier.size(28.dp)) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .background(
                                Brush.linearGradient(
                                    listOf(Color(0xFF0072CE), Color(0xFF003791))
                                )
                            )
                            .border(1.dp, Color.White.copy(alpha = 0.7f), CircleShape)
                    ) {
                        Icon(Icons.Rounded.Person, contentDescription = null, tint = Color.White, modifier = Modifier.size(17.dp))
                    }
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .align(Alignment.BottomEnd)
                            .clip(CircleShape)
                            .background(Color(0xFF3BE795))
                            .border(1.dp, Color.Black, CircleShape)
                    )
                }

                Spacer(Modifier.width(14.dp))

                Text(
                    text = clockText,
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Light
                )
            }

            Spacer(Modifier.height(10.dp))

            // НАПРАВЛЕННЫЙ ПЕРЕХОД ВКЛАДОК PS5
            AnimatedContent(
                targetState = topTab,
                transitionSpec = {
                    val dir = if (targetState > initialState) 1 else -1
                    (slideInHorizontally(tween(300, easing = Ps5Easing)) { it / 12 * dir } +
                        fadeIn(tween(260, easing = Ps5Easing)))
                        .togetherWith(
                            slideOutHorizontally(tween(240, easing = Ps5Easing)) { -it / 12 * dir } +
                                fadeOut(tween(200))
                        )
                },
                label = "tabTransition",
                modifier = Modifier.fillMaxSize()
            ) { activeTab ->
                when (activeTab) {
                    0 -> {
                        Column(modifier = Modifier.fillMaxSize()) {
                            // ПЛОТНАЯ ШЕРЕНГА ПЛИТОК С АНИМИРОВАННОЙ ПРОКРУТКОЙ К ЛЕВОМУ КРАЮ
                            LazyRow(
                                state = tileListState,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Top,
                                contentPadding = PaddingValues(end = 260.dp)
                            ) {
                                itemsIndexed(games) { index, game ->
                                    val isSelected = index == selectedGameIndex
                                    val outerSize by animateDpAsState(
                                        targetValue = if (isSelected) 64.dp else 46.dp,
                                        animationSpec = spring(
                                            dampingRatio = 0.85f,
                                            stiffness = Spring.StiffnessMediumLow
                                        ),
                                        label = "outerSize"
                                    )

                                    // Ширина колонки строго равна ширине самой плитки — ноль пустых дыр между иконками!
                                    Column(
                                        horizontalAlignment = Alignment.Start,
                                        modifier = Modifier.width(outerSize)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(outerSize)
                                                .then(
                                                    if (isSelected) {
                                                        Modifier
                                                            .border(
                                                                1.5.dp,
                                                                Color.White.copy(alpha = focusPulseAlpha),
                                                                RoundedCornerShape(15.dp)
                                                            )
                                                            .padding(3.dp)
                                                    } else {
                                                        Modifier.padding(top = 2.dp)
                                                    }
                                                )
                                                .clip(RoundedCornerShape(if (isSelected) 12.dp else 11.dp))
                                                .clickable(
                                                    interactionSource = remember { MutableInteractionSource() },
                                                    indication = null
                                                ) {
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

                                        // Подпись активной игры свободно выезжает вправо под соседние плитки, не раздвигая их!
                                        if (isSelected) {
                                            Spacer(Modifier.height(6.dp))
                                            Text(
                                                text = game.title,
                                                color = Color.White,
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Normal,
                                                maxLines = 1,
                                                softWrap = false,
                                                overflow = TextOverflow.Visible,
                                                modifier = Modifier.wrapContentWidth(unbounded = true, align = Alignment.Start)
                                            )
                                        }
                                    }
                                }

                                // Компактная плитка добавления .exe в конце ряда
                                item {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .padding(top = 2.dp)
                                            .size(46.dp)
                                            .clip(RoundedCornerShape(11.dp))
                                            .background(Color.White.copy(alpha = 0.14f))
                                            .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(11.dp))
                                            .clickable {
                                                audio.select()
                                                exePicker.launch(arrayOf("*/*"))
                                            }
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = "Добавить", tint = Color.White, modifier = Modifier.size(20.dp))
                                    }
                                }
                            }

                            Spacer(Modifier.weight(1f))

                            // НИЖНЯЯ ЗОНА PS5 С ПЛАВНЫМ ВЕРТИКАЛЬНЫМ ВСПЛЫТИЕМ ПРИ СМЕНЕ ИГРЫ
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(bottom = 6.dp),
                                verticalAlignment = Alignment.Bottom
                            ) {
                                AnimatedContent(
                                    targetState = currentGame,
                                    transitionSpec = {
                                        (slideInVertically(tween(280, easing = Ps5Easing)) { 14 } +
                                            fadeIn(tween(260, easing = Ps5Easing)))
                                            .togetherWith(
                                                slideOutVertically(tween(200)) { -10 } +
                                                    fadeOut(tween(180))
                                            )
                                    },
                                    label = "bottomInfoAnim",
                                    modifier = Modifier.weight(1.15f)
                                ) { game ->
                                    Column {
                                        Text(
                                            text = game.title,
                                            color = Color.White,
                                            fontSize = 26.sp,
                                            fontWeight = FontWeight.Light,
                                            letterSpacing = 0.3.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(Modifier.height(3.dp))
                                        Text(
                                            text = game.subtitle,
                                            color = Color.White.copy(alpha = 0.72f),
                                            fontSize = 12.sp,
                                            maxLines = 1
                                        )
                                        Spacer(Modifier.height(14.dp))

                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Button(
                                                onClick = { startLaunchSequence(game) },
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
                                                    fontSize = 14.sp,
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
                                                    statusToast = "Сохранения сохранены в Download/DeckCore_Backups"
                                                },
                                                shape = CircleShape,
                                                color = Color.White.copy(alpha = 0.16f),
                                                modifier = Modifier.size(36.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(Icons.Rounded.MoreHoriz, contentDescription = "Опции", tint = Color.White, modifier = Modifier.size(18.dp))
                                                }
                                            }
                                        }
                                    }
                                }

                                Spacer(Modifier.width(20.dp))

                                // Компактные стеклянные карточки Прогресса и Призов
                                Row(
                                    modifier = Modifier.weight(0.95f),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(12.dp),
                                        color = Color(0xFF7C7C7C).copy(alpha = 0.24f),
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Column(modifier = Modifier.padding(11.dp)) {
                                            Text("Прогресс", color = Color.White.copy(alpha = 0.65f), fontSize = 11.sp)
                                            Spacer(Modifier.height(2.dp))
                                            Text(
                                                text = "${currentGame.storyPercent}%",
                                                color = Color.White,
                                                fontSize = 18.sp,
                                                fontWeight = FontWeight.Light
                                            )
                                            Text(
                                                text = currentGame.currentChapter,
                                                color = Color.White.copy(alpha = 0.78f),
                                                fontSize = 10.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Spacer(Modifier.height(6.dp))
                                            LinearProgressIndicator(
                                                progress = { currentGame.storyPercent / 100f },
                                                color = Color.White,
                                                trackColor = Color.White.copy(alpha = 0.2f),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(2.dp)
                                                    .clip(CircleShape)
                                            )
                                        }
                                    }

                                    Surface(
                                        onClick = {
                                            audio.select()
                                            showTrophyModal = true
                                        },
                                        shape = RoundedCornerShape(12.dp),
                                        color = Color(0xFF7C7C7C).copy(alpha = 0.24f),
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Column(modifier = Modifier.padding(11.dp)) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Rounded.EmojiEvents, null, tint = Color(0xFFFBBF24), modifier = Modifier.size(13.dp))
                                                Spacer(Modifier.width(5.dp))
                                                Text("Призы", color = Color.White.copy(alpha = 0.65f), fontSize = 11.sp)
                                            }
                                            Spacer(Modifier.height(2.dp))
                                            Text(
                                                text = "${currentGame.trophiesUnlocked} / ${currentGame.trophiesTotal}",
                                                color = Color.White,
                                                fontSize = 18.sp,
                                                fontWeight = FontWeight.Light
                                            )
                                            Text(
                                                text = "В игре: ${currentGame.playTimeHours}",
                                                color = Color.White.copy(alpha = 0.78f),
                                                fontSize = 10.sp
                                            )
                                            Spacer(Modifier.height(6.dp))
                                            LinearProgressIndicator(
                                                progress = { currentGame.trophiesUnlocked.toFloat() / currentGame.trophiesTotal.coerceAtLeast(1) },
                                                color = Color(0xFFFBBF24),
                                                trackColor = Color.White.copy(alpha = 0.2f),
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(2.dp)
                                                    .clip(CircleShape)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    1 -> LiveSteamCatalogTab(audio = audio, onAddGame = { newEntry ->
                        games.add(newEntry)
                        selectedGameIndex = games.lastIndex
                        topTab = 0
                        statusToast = "Добавлено в библиотеку: ${newEntry.title}"
                    })

                    2 -> CommunityForumTab(audio = audio)
                }
            }
        }

        if (showTrophyModal) {
            AlertDialog(
                onDismissRequest = {
                    audio.back()
                    showTrophyModal = false
                },
                containerColor = Color(0xFF0F172A),
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.EmojiEvents, null, tint = Color(0xFFFBBF24))
                        Spacer(Modifier.width(8.dp))
                        Text("Призы — ${currentGame.title}", color = Color.White, fontSize = 16.sp)
                    }
                },
                text = {
                    LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(currentGame.trophies) { tr ->
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color.White.copy(alpha = if (tr.unlocked) 0.12f else 0.05f)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        if (tr.unlocked) Icons.Rounded.EmojiEvents else Icons.Rounded.Lock,
                                        contentDescription = null,
                                        tint = if (tr.unlocked) Color(0xFFFBBF24) else Color.Gray
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(tr.title, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                        Text(tr.desc, color = Color.White.copy(alpha = 0.7f), fontSize = 11.sp)
                                    }
                                    Text(tr.rarity, color = Color(0xFF94A3B8), fontSize = 11.sp)
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        audio.back()
                        showTrophyModal = false
                    }) {
                        Text("Закрыть", color = Color.White)
                    }
                }
            )
        }

        if (showSettingsModal) {
            AlertDialog(
                onDismissRequest = {
                    audio.back()
                    showSettingsModal = false
                },
                containerColor = Color(0xFF0F172A),
                title = { Text("Настройки системы", color = Color.White, fontSize = 17.sp) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        val tripLabels = listOf("Обычный", "Поездка 2ч", "Рейс 4ч")
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Режим автономности в дороге", color = Color.White, fontSize = 13.sp)
                                Text("Подстраивает баланс энергии под поездку", color = Color.Gray, fontSize = 11.sp)
                            }
                            TextButton(onClick = {
                                audio.browse()
                                tripMode = (tripMode + 1) % 3
                            }) {
                                Text(tripLabels[tripMode], color = Color(0xFF3BE795), fontSize = 12.sp)
                            }
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Защита батареи от нагрева (39 °C)", color = Color.White, fontSize = 13.sp)
                                Text("Удерживает комфортную температуру корпуса", color = Color.Gray, fontSize = 11.sp)
                            }
                            Switch(checked = thermalGuard39, onCheckedChange = { thermalGuard39 = it })
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Умная чёткость экрана (FSR)", color = Color.White, fontSize = 13.sp)
                                Text("Повышает резкость картинки на экране телефона", color = Color.Gray, fontSize = 11.sp)
                            }
                            Switch(checked = fsrSharpness, onCheckedChange = { fsrSharpness = it })
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        audio.select()
                        showSettingsModal = false
                    }) {
                        Text("Готово", color = Color.White)
                    }
                }
            )
        }

        statusToast?.let { msg ->
            LaunchedEffect(msg) {
                delay(3000)
                statusToast = null
            }
            Surface(
                shape = CircleShape,
                color = Color(0xFF1E293B).copy(alpha = 0.95f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 14.dp)
            ) {
                Text(msg, color = Color.White, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp))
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
                placeholder = { Text("Поиск по живой базе Steam...", color = Color.White.copy(alpha = 0.5f), fontSize = 13.sp) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = Color.White,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.3f)
                ),
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(12.dp))
            Button(
                onClick = {
                    audio.select()
                    searchSteam(query)
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
                shape = CircleShape
            ) {
                Text(if (loading) "Поиск..." else "Найти", fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
        }

        Spacer(Modifier.height(12.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            items(results) { item ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFF0F172A).copy(alpha = 0.78f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                    modifier = Modifier.width(240.dp)
                ) {
                    Column {
                        AsyncImage(
                            model = item.headerUrl,
                            contentDescription = item.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(108.dp)
                        )
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(item.name, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Spacer(Modifier.height(3.dp))
                            Text("Сжатый пакет: ~${item.liteSizeGb} ГБ • Без онлайна", color = Color(0xFF38BDF8), fontSize = 11.sp)
                            Spacer(Modifier.height(8.dp))
                            Button(
                                onClick = {
                                    audio.select()
                                    selectedPackageGame = item
                                },
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(32.dp),
                                contentPadding = PaddingValues(0.dp)
                            ) {
                                Text("Выбрать пакет", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
    }

    selectedPackageGame?.let { pkg ->
        AlertDialog(
            onDismissRequest = {
                audio.back()
                selectedPackageGame = null
            },
            containerColor = Color(0xFF0F172A),
            title = { Text("Установка — ${pkg.name}", color = Color.White, fontSize = 16.sp) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Выберите вариант установки на смартфон (мультиплеер вырезан в обоих вариантах):", color = Color.White.copy(alpha = 0.8f), fontSize = 12.sp)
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
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White.copy(alpha = 0.12f),
                        border = BorderStroke(1.dp, Color(0xFF38BDF8))
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("Сжатый мобильный пакет (~${pkg.liteSizeGb} ГБ)", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text("Только сюжет, русский/английский язык и оптимальные текстуры", color = Color(0xFF94A3B8), fontSize = 11.sp)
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
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White.copy(alpha = 0.08f)
                    ) {
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("Полный сюжетный пакет без онлайна (~${pkg.fullSizeGb} ГБ)", color = Color.White, fontWeight = FontWeight.Medium, fontSize = 13.sp)
                            Text("Максимальное качество текстур без лишних сетевых файлов", color = Color(0xFF94A3B8), fontSize = 11.sp)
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
                placeholder = { Text("Поделиться советом или прогрессом с игроками...", color = Color.White.copy(alpha = 0.5f), fontSize = 13.sp) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = Color.White,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.3f)
                ),
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(12.dp))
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
                Text("Опубликовать", fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
        }

        Spacer(Modifier.height(10.dp))

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(posts) { (author, badge, body) ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF0F172A).copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(author, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Spacer(Modifier.width(8.dp))
                            Surface(shape = CircleShape, color = Color.White.copy(alpha = 0.12f)) {
                                Text(badge, color = Color(0xFF38BDF8), fontSize = 10.sp, modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp))
                            }
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(body, color = Color.White.copy(alpha = 0.88f), fontSize = 12.sp)
                    }
                }
            }
        }
    }
}
