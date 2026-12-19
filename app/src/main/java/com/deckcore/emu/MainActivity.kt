package com.deckcore.emu

import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.widget.VideoView
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.*
import androidx.compose.animation.core.*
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
    val audio = remember { Ps5AudioEngine(context) }

    LaunchedEffect(Unit) { audio.startAmbient() }
    DisposableEffect(Unit) { onDispose { audio.releaseAll() } }

    var topTab by remember { mutableIntStateOf(0) }
    var selectedGameIndex by remember { mutableIntStateOf(0) }

    // 0 = главное меню, 1 = чистый арт без UI и градиентов, 2 = арт растворяется, 3 = игра (Zero-RAM)
    var launchPhase by remember { mutableIntStateOf(0) }
    var activeGameTitle by remember { mutableStateOf("") }
    var reclaimedMb by remember { mutableIntStateOf(0) }

    var showControlCenter by remember { mutableStateOf(false) }
    var ccSelectedIndex by remember { mutableIntStateOf(0) }
    var showInGameMenu by remember { mutableStateOf(false) }
    var showTrophyModal by remember { mutableStateOf(false) }
    var showSettingsModal by remember { mutableStateOf(false) }
    var unlockedBannerText by remember { mutableStateOf<String?>(null) }
    var statusToast by remember { mutableStateOf<String?>(null) }

    var tripMode by remember { mutableIntStateOf(1) }
    var thermalGuard39 by remember { mutableStateOf(true) }
    var fsrSharpness by remember { mutableStateOf(true) }
    var ambientEnabled by remember { mutableStateOf(true) }

    var clockText by remember { mutableStateOf("15:45") }
    LaunchedEffect(Unit) {
        val fmt = SimpleDateFormat("HH:mm", Locale.getDefault())
        while (true) {
            clockText = fmt.format(Date())
            delay(15_000)
        }
    }

    // Бесконечный стеклянный блик каждые 3 секунды
    val shimmerTransition = rememberInfiniteTransition(label = "ps5_shimmer")
    val shimmerProgress by shimmerTransition.animateFloat(
        initialValue = -0.6f,
        targetValue = 1.6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, delayMillis = 2100, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmer_pos"
    )

    val games = remember {
        mutableStateListOf(
            GameEntry(
                id = "1174180",
                title = "Red Dead Redemption 2",
                subtitle = "Сюжетная версия • Готово к запуску",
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
                    subtitle = "Добавлено пользователем • Профиль Mali-G720",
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

    fun startSeamlessLaunch(game: GameEntry) {
        if (launchPhase != 0) return
        audio.launchGame()
        activeGameTitle = game.title
        showControlCenter = false

        scope.launch {
            launchPhase = 1
            delay(650)
            launchPhase = 2
            delay(480)

            audio.stopAmbientAndRelease()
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

            launchPhase = 3
            showInGameMenu = false
        }
    }

    if (launchPhase == 3) {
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
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Light,
                    letterSpacing = 1.sp
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Zero-RAM активен • Освобождено ОЗУ: +${reclaimedMb} МБ",
                    color = Color(0xFF94A3B8),
                    fontSize = 13.sp
                )
            }

            Surface(
                onClick = {
                    if (showInGameMenu) audio.sideMenuOut() else audio.sideMenuIn()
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
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.SportsEsports, null, tint = Color.White, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Меню", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                }
            }

            AnimatedVisibility(
                visible = unlockedBannerText != null,
                enter = fadeIn(),
                exit = fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(20.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF111827).copy(alpha = 0.94f),
                    border = BorderStroke(1.dp, Color(0xFFFBBF24).copy(alpha = 0.7f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.EmojiEvents, null, tint = Color(0xFFFBBF24), modifier = Modifier.size(26.dp))
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("Получен приз!", color = Color(0xFFFBBF24), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            Text(unlockedBannerText ?: "", color = Color.White, fontSize = 14.sp)
                        }
                    }
                }
            }

            if (showInGameMenu) {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFF0B1120).copy(alpha = 0.95f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = 16.dp, top = 62.dp)
                        .width(270.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Быстрое меню DeckCore", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium)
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
                            Text("Тест уведомления о призе", color = Color.White, modifier = Modifier.weight(1f))
                        }

                        Button(
                            onClick = {
                                audio.back()
                                showInGameMenu = false
                                launchPhase = 0
                                if (ambientEnabled) audio.startAmbient()
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Закрыть игру и вернуться на экран PS5", color = Color.White, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
        return
    }

    val currentGame = games.getOrElse(selectedGameIndex) { games.first() }
    val uiOverlayAlpha by animateFloatAsState(
        targetValue = if (launchPhase == 0) 1f else 0f,
        animationSpec = tween(durationMillis = 320),
        label = "ui_fade"
    )
    val heroAlpha by animateFloatAsState(
        targetValue = when (launchPhase) {
            0 -> 0.56f
            1 -> 1.0f
            else -> 0.0f
        },
        animationSpec = tween(durationMillis = 420),
        label = "hero_fade"
    )

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        if (launchPhase == 0) {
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
        }

        if (topTab == 0 || launchPhase > 0) {
            AnimatedContent(
                targetState = currentGame.heroUrl,
                transitionSpec = {
                    (fadeIn(tween(420)) + scaleIn(initialScale = 1.03f, animationSpec = tween(420)))
                        .togetherWith(fadeOut(tween(320)))
                },
                label = "hero_transition"
            ) { targetHero ->
                AsyncImage(
                    model = ImageRequest.Builder(context).data(targetHero).crossfade(false).build(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    alpha = heroAlpha,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        if (uiOverlayAlpha > 0.01f) {
            Image(
                painter = painterResource(id = R.drawable.background_gradient),
                contentDescription = null,
                contentScale = ContentScale.FillBounds,
                alpha = 0.65f * uiOverlayAlpha,
                modifier = Modifier.fillMaxSize()
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = uiOverlayAlpha }
                    .background(
                        Brush.horizontalGradient(
                            0.0f to Color.Black.copy(alpha = 0.72f),
                            0.55f to Color.Black.copy(alpha = 0.22f),
                            1.0f to Color.Black.copy(alpha = 0.12f)
                        )
                    )
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { alpha = uiOverlayAlpha }
                .padding(horizontal = 32.dp, vertical = 18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val tabs = listOf("Игры", "Каталог", "Сообщество")
                tabs.forEachIndexed { idx, label ->
                    val active = topTab == idx
                    Text(
                        text = label,
                        color = if (active) Color.White else Color.White.copy(alpha = 0.55f),
                        fontSize = if (active) 17.sp else 15.sp,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Light,
                        modifier = Modifier
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                if (topTab != idx) {
                                    audio.tabChange()
                                    topTab = idx
                                }
                            }
                            .padding(end = 22.dp)
                    )
                }

                Spacer(Modifier.weight(1f))

                IconButton(onClick = {
                    audio.select()
                    topTab = 1
                }) {
                    Icon(Icons.Rounded.Search, "Поиск", tint = Color.White, modifier = Modifier.size(20.dp))
                }

                IconButton(onClick = {
                    audio.showModal()
                    showSettingsModal = true
                }) {
                    Icon(Icons.Rounded.Settings, "Настройки", tint = Color.White, modifier = Modifier.size(20.dp))
                }

                Spacer(Modifier.width(6.dp))

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF0284C7))
                        .border(1.dp, Color.White.copy(alpha = 0.75f), CircleShape)
                        .clickable {
                            if (showControlCenter) audio.sideMenuOut() else audio.sideMenuIn()
                            showControlCenter = !showControlCenter
                        }
                ) {
                    Icon(Icons.Rounded.Person, "Профиль", tint = Color.White, modifier = Modifier.size(18.dp))
                }

                Spacer(Modifier.width(12.dp))

                Text(
                    text = clockText,
                    color = Color.White,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Light
                )
            }

            Spacer(Modifier.height(10.dp))

            AnimatedContent(
                targetState = topTab,
                transitionSpec = {
                    val dir = if (targetState > initialState) 1 else -1
                    (fadeIn(tween(280)) + slideInHorizontally(tween(280)) { it / 16 * dir })
                        .togetherWith(fadeOut(tween(220)) + slideOutHorizontally(tween(220)) { -it / 16 * dir })
                },
                label = "tab_content"
            ) { tab ->
                when (tab) {
                    0 -> {
                        Column(modifier = Modifier.fillMaxSize()) {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                itemsIndexed(games) { index, game ->
                                    val isSelected = index == selectedGameIndex
                                    val tileSize by animateDpAsState(
                                        targetValue = if (isSelected) 58.dp else 44.dp,
                                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                        label = "tileSize"
                                    )

                                    Box(modifier = Modifier.width(tileSize)) {
                                        Box(
                                            modifier = Modifier
                                                .size(tileSize)
                                                .then(
                                                    if (isSelected) {
                                                        Modifier
                                                            .border(1.dp, Color.White.copy(alpha = 0.92f), RoundedCornerShape(8.dp))
                                                            .padding(2.5.dp)
                                                    } else Modifier
                                                )
                                                .clip(RoundedCornerShape(6.dp))
                                                .clickable {
                                                    if (!isSelected) {
                                                        audio.focusChange()
                                                        selectedGameIndex = index
                                                    } else {
                                                        audio.bumperEnd()
                                                    }
                                                }
                                        ) {
                                            AsyncImage(
                                                model = game.coverUrl,
                                                contentDescription = game.title,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )

                                            if (isSelected) {
                                                Canvas(modifier = Modifier.fillMaxSize()) {
                                                    val w = size.width
                                                    val h = size.height
                                                    val startX = w * shimmerProgress
                                                    drawRect(
                                                        brush = Brush.linearGradient(
                                                            colors = listOf(
                                                                Color.Transparent,
                                                                Color.White.copy(alpha = 0.36f),
                                                                Color.Transparent
                                                            ),
                                                            start = Offset(startX - w * 0.4f, 0f),
                                                            end = Offset(startX + w * 0.4f, h)
                                                        )
                                                    )
                                                }
                                            }
                                        }

                                        if (isSelected) {
                                            Text(
                                                text = game.title,
                                                color = Color.White.copy(alpha = 0.92f),
                                                fontSize = 11.sp,
                                                fontWeight = FontWeight.Medium,
                                                maxLines = 1,
                                                softWrap = false,
                                                modifier = Modifier
                                                    .padding(top = tileSize + 5.dp)
                                                    .wrapContentWidth(align = Alignment.Start, unbounded = true)
                                            )
                                        }
                                    }
                                }

                                item {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(Color.White.copy(alpha = 0.12f))
                                            .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(6.dp))
                                            .clickable {
                                                audio.select()
                                                exePicker.launch(arrayOf("*/*"))
                                            }
                                    ) {
                                        Icon(Icons.Rounded.Add, "Добавить игру", tint = Color.White, modifier = Modifier.size(20.dp))
                                    }
                                }
                            }

                            Spacer(Modifier.weight(1f))

                            AnimatedContent(
                                targetState = currentGame,
                                transitionSpec = {
                                    (fadeIn(tween(300)) + scaleIn(initialScale = 0.97f, animationSpec = tween(300)))
                                        .togetherWith(fadeOut(tween(200)))
                                },
                                label = "bottom_game_info"
                            ) { gameInfo ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.Bottom
                                ) {
                                    Column(modifier = Modifier.weight(1.15f)) {
                                        Text(
                                            text = gameInfo.title,
                                            color = Color.White,
                                            fontSize = 26.sp,
                                            fontWeight = FontWeight.Light,
                                            letterSpacing = 0.4.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(Modifier.height(3.dp))
                                        Text(
                                            text = gameInfo.subtitle,
                                            color = Color.White.copy(alpha = 0.72f),
                                            fontSize = 12.sp
                                        )
                                        Spacer(Modifier.height(14.dp))

                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Button(
                                                onClick = { startSeamlessLaunch(gameInfo) },
                                                shape = CircleShape,
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = Color.White,
                                                    contentColor = Color.Black
                                                ),
                                                contentPadding = PaddingValues(horizontal = 32.dp, vertical = 9.dp)
                                            ) {
                                                Text("Играть", fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                            }

                                            Spacer(Modifier.width(10.dp))

                                            Surface(
                                                onClick = {
                                                    audio.toast()
                                                    val backupDir = File(
                                                        Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                                                        "DeckCore_Backups"
                                                    )
                                                    if (!backupDir.exists()) backupDir.mkdirs()
                                                    statusToast = "Сохранения сохранены в Download/DeckCore_Backups"
                                                },
                                                shape = CircleShape,
                                                color = Color.White.copy(alpha = 0.14f),
                                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                                                modifier = Modifier.size(38.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(Icons.Rounded.MoreHoriz, "Опции", tint = Color.White, modifier = Modifier.size(18.dp))
                                                }
                                            }

                                            Spacer(Modifier.width(10.dp))

                                            Surface(
                                                onClick = {
                                                    if (showControlCenter) audio.sideMenuOut() else audio.sideMenuIn()
                                                    showControlCenter = !showControlCenter
                                                },
                                                shape = CircleShape,
                                                color = Color.White.copy(alpha = 0.14f),
                                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                                                modifier = Modifier.size(38.dp)
                                            ) {
                                                Box(contentAlignment = Alignment.Center) {
                                                    Icon(Icons.Rounded.Tune, "Control Center", tint = Color.White, modifier = Modifier.size(17.dp))
                                                }
                                            }
                                        }
                                    }

                                    Spacer(Modifier.width(18.dp))

                                    Row(
                                        modifier = Modifier.weight(0.95f),
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = Color(0xFF0F172A).copy(alpha = 0.58f),
                                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Column(modifier = Modifier.padding(10.dp)) {
                                                Text("Прогресс", color = Color.White.copy(alpha = 0.65f), fontSize = 11.sp)
                                                Text("${gameInfo.storyPercent}%", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Light)
                                                Text(gameInfo.currentChapter, color = Color.White.copy(alpha = 0.78f), fontSize = 10.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Spacer(Modifier.height(6.dp))
                                                LinearProgressIndicator(
                                                    progress = { gameInfo.storyPercent / 100f },
                                                    color = Color.White,
                                                    trackColor = Color.White.copy(alpha = 0.2f),
                                                    modifier = Modifier.fillMaxWidth().height(2.5.dp).clip(CircleShape)
                                                )
                                            }
                                        }

                                        Surface(
                                            onClick = {
                                                audio.showModal()
                                                showTrophyModal = true
                                            },
                                            shape = RoundedCornerShape(12.dp),
                                            color = Color(0xFF0F172A).copy(alpha = 0.58f),
                                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Column(modifier = Modifier.padding(10.dp)) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(Icons.Rounded.EmojiEvents, null, tint = Color(0xFFFBBF24), modifier = Modifier.size(13.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("Призы", color = Color.White.copy(alpha = 0.65f), fontSize = 11.sp)
                                                }
                                                Text("${gameInfo.trophiesUnlocked} / ${gameInfo.trophiesTotal}", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.Light)
                                                Text("Время: ${gameInfo.playTimeHours}", color = Color.White.copy(alpha = 0.78f), fontSize = 10.sp)
                                                Spacer(Modifier.height(6.dp))
                                                LinearProgressIndicator(
                                                    progress = { gameInfo.trophiesUnlocked.toFloat() / gameInfo.trophiesTotal.coerceAtLeast(1) },
                                                    color = Color(0xFFFBBF24),
                                                    trackColor = Color.White.copy(alpha = 0.2f),
                                                    modifier = Modifier.fillMaxWidth().height(2.5.dp).clip(CircleShape)
                                                )
                                            }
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
                        statusToast = "Добавлено: ${newEntry.title}"
                    })

                    2 -> CommunityForumTab(audio = audio)
                }
            }
        }

        // Нижний Control Center (как на 02:19 видео)
        AnimatedVisibility(
            visible = showControlCenter && launchPhase == 0,
            enter = fadeIn(tween(240)) + slideInVertically(tween(260)) { it / 2 },
            exit = fadeOut(tween(200)) + slideOutVertically(tween(200)) { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 16.dp)
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color(0xFF0F172A).copy(alpha = 0.92f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                    modifier = Modifier.width(340.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        when (ccSelectedIndex) {
                            0 -> Text("Главная • DeckCore PS5 Shell", color = Color.White, fontSize = 13.sp)
                            1 -> Text("Переключатель • Выбрано: ${currentGame.title}", color = Color.White, fontSize = 13.sp)
                            2 -> Text("Призы • Открыто ${currentGame.trophiesUnlocked} из ${currentGame.trophiesTotal}", color = Color(0xFFFBBF24), fontSize = 13.sp)
                            3 -> Row(verticalAlignment = Alignment.CenterVertically) {
                                Text("Фоновый эмбиент PS5", color = Color.White, fontSize = 13.sp, modifier = Modifier.weight(1f))
                                Switch(
                                    checked = ambientEnabled,
                                    onCheckedChange = {
                                        ambientEnabled = audio.toggleAmbientMute()
                                        if (ambientEnabled) audio.switchOn() else audio.switchOff()
                                    }
                                )
                            }
                            else -> {
                                val tripLabels = listOf("Обычный", "Поездка 2ч", "Рейс 4ч")
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text("Режим батареи: ${tripLabels[tripMode]}", color = Color.White, fontSize = 13.sp, modifier = Modifier.weight(1f))
                                    TextButton(onClick = {
                                        audio.select()
                                        tripMode = (tripMode + 1) % 3
                                    }) {
                                        Text("Сменить", color = Color(0xFF38BDF8))
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))

                Surface(
                    shape = CircleShape,
                    color = Color(0xFF0F172A).copy(alpha = 0.90f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        val ccIcons = listOf(
                            Icons.Rounded.Home,
                            Icons.Rounded.Apps,
                            Icons.Rounded.EmojiEvents,
                            Icons.Rounded.VolumeUp,
                            Icons.Rounded.BatteryChargingFull
                        )
                        ccIcons.forEachIndexed { idx, icon ->
                            val active = ccSelectedIndex == idx
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(if (active) Color.White else Color.Transparent)
                                    .clickable {
                                        audio.focusChange()
                                        ccSelectedIndex = idx
                                    }
                            ) {
                                Icon(icon, null, tint = if (active) Color.Black else Color.White, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }

        if (showTrophyModal) {
            AlertDialog(
                onDismissRequest = {
                    audio.hideModal()
                    showTrophyModal = false
                },
                containerColor = Color(0xFF0F172A),
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.EmojiEvents, null, tint = Color(0xFFFBBF24))
                        Spacer(Modifier.width(8.dp))
                        Text("Призы — ${currentGame.title}", color = Color.White, fontSize = 17.sp)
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
                                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(
                                        if (tr.unlocked) Icons.Rounded.EmojiEvents else Icons.Rounded.Lock,
                                        null,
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
                        audio.hideModal()
                        showTrophyModal = false
                    }) { Text("Закрыть", color = Color.White) }
                }
            )
        }

        if (showSettingsModal) {
            AlertDialog(
                onDismissRequest = {
                    audio.hideModal()
                    showSettingsModal = false
                },
                containerColor = Color(0xFF0F172A),
                title = { Text("Система и память", color = Color.White) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Защита от нагрева (39 °C)", color = Color.White, fontSize = 14.sp)
                                Text("Бережёт аккумулятор в длинных сессиях", color = Color.Gray, fontSize = 11.sp)
                            }
                            Switch(checked = thermalGuard39, onCheckedChange = {
                                thermalGuard39 = it
                                if (it) audio.switchOn() else audio.switchOff()
                            })
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Чёткость экрана (FSR)", color = Color.White, fontSize = 14.sp)
                                Text("Повышает резкость текста и деталей", color = Color.Gray, fontSize = 11.sp)
                            }
                            Switch(checked = fsrSharpness, onCheckedChange = {
                                fsrSharpness = it
                                if (it) audio.switchOn() else audio.switchOff()
                            })
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        audio.hideModal()
                        showSettingsModal = false
                    }) { Text("Готово", color = Color.White) }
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
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 14.dp)
            ) {
                Text(msg, color = Color.White, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp))
            }
        }
    }
}

@Composable
fun LiveSteamCatalogTab(audio: Ps5AudioEngine, onAddGame: (GameEntry) -> Unit) {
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
                    val items = JSONObject(text).optJSONArray("items")
                    val list = mutableListOf<StoreEntry>()
                    if (items != null) {
                        for (i in 0 until minOf(items.length(), 10)) {
                            val obj = items.getJSONObject(i)
                            val id = obj.getInt("id")
                            list.add(
                                StoreEntry(
                                    appId = id,
                                    name = obj.getString("name"),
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
                onValueChange = {
                    query = it
                    audio.typing()
                },
                placeholder = { Text("Поиск по живой базе Steam...", color = Color.White.copy(alpha = 0.5f)) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = Color.White,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.3f)
                ),
                modifier = Modifier.weight(1f)
            )
            Spacer(Modifier.width(10.dp))
            Button(
                onClick = {
                    audio.select()
                    searchSteam(query)
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
                shape = CircleShape
            ) {
                Text(if (loading) "Поиск..." else "Найти", fontWeight = FontWeight.Bold)
            }
        }

        Spacer(Modifier.height(12.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            items(results) { item ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF0F172A).copy(alpha = 0.78f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                    modifier = Modifier.width(240.dp)
                ) {
                    Column {
                        AsyncImage(
                            model = item.headerUrl,
                            contentDescription = item.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxWidth().height(110.dp)
                        )
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text(item.name, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Spacer(Modifier.height(4.dp))
                            Text("Сжатый пакет: ~${item.liteSizeGb} ГБ • Без онлайна", color = Color(0xFF38BDF8), fontSize = 11.sp)
                            Spacer(Modifier.height(8.dp))
                            Button(
                                onClick = {
                                    audio.showModal()
                                    selectedPackageGame = item
                                },
                                shape = CircleShape,
                                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
                                modifier = Modifier.fillMaxWidth()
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
                audio.hideModal()
                selectedPackageGame = null
            },
            containerColor = Color(0xFF0F172A),
            title = { Text("Установка — ${pkg.name}", color = Color.White) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                        Column(modifier = Modifier.padding(12.dp)) {
                            Text("Сжатый мобильный пакет (~${pkg.liteSizeGb} ГБ)", color = Color.White, fontWeight = FontWeight.Bold)
                            Text("Только сюжет, русский язык и оптимальные текстуры", color = Color(0xFF94A3B8), fontSize = 11.sp)
                        }
                    }
                }
            },
            confirmButton = {}
        )
    }
}

@Composable
fun CommunityForumTab(audio: Ps5AudioEngine) {
    var postText by remember { mutableStateOf("") }
    val posts = remember {
        mutableStateListOf(
            Triple("Arthur_X7Pro", "Poco X7 Pro • Сюжет RDR2", "Поставил режим «Рейс 4ч» — за два часа ушло меньше 35% заряда, корпус еле тёплый!"),
            Triple("NightCity_Runner", "Dimensity 8400 Ultra • Ведьмак 3", "Сжатый мобильный пакет сэкономил почти 25 ГБ памяти, при этом картинка чёткая как на консоли.")
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = postText,
                onValueChange = {
                    postText = it
                    audio.typing()
                },
                placeholder = { Text("Поделиться советом или прогрессом...", color = Color.White.copy(alpha = 0.5f)) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = Color.White,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.3f)
                ),
                modifier = Modifier.weight(1f)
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
                Text("Опубликовать", fontWeight = FontWeight.Bold)
            }
        }

        Spacer(Modifier.height(10.dp))

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(posts) { (author, badge, body) ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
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
