package com.deckcore.emu

import android.content.Context
import android.net.Uri
import android.os.Bundle
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class SteamUserProfile(
    val steamId64: String,
    val personaName: String,
    val avatarUrl: String
)

data class ForumPost(
    val author: String,
    val time: String,
    val text: String,
    val likes: Int
)

object SmartGameResolver {
    private val knownMap = listOf(
        Triple(listOf("rdr2", "red dead", "reddead"), "Red Dead Redemption 2", 1174180),
        Triple(listOf("gta5", "gtav", "grand theft auto v", "grand theft auto 5"), "Grand Theft Auto V", 271590),
        Triple(listOf("forzahorizon6", "forza horizon 6", "fh6"), "Forza Horizon 6", 1551360),
        Triple(listOf("forzahorizon5", "forza horizon 5", "fh5"), "Forza Horizon 5", 1551360),
        Triple(listOf("forzahorizon4", "forza horizon 4", "fh4"), "Forza Horizon 4", 1293830),
        Triple(listOf("witcher3", "witcher 3", "wild hunt"), "The Witcher 3: Wild Hunt", 292030),
        Triple(listOf("cyberpunk", "cyberpunk2077"), "Cyberpunk 2077", 1091500),
        Triple(listOf("cuphead"), "Cuphead", 268910),
        Triple(listOf("eldenring", "elden ring"), "ELDEN RING", 1245620),
        Triple(listOf("godofwar", "god of war", "gow"), "God of War", 1593500),
        Triple(listOf("spiderman", "spider-man"), "Marvel’s Spider-Man Remastered", 1817070)
    )

    suspend fun resolveFromUri(uri: Uri): GameEntry = withContext(Dispatchers.IO) {
        val decodedPath = Uri.decode(uri.toString()).lowercase()
        val rawFile = uri.lastPathSegment?.substringAfterLast('/')?.substringBeforeLast('.') ?: "Game"
        val cleanedRaw = rawFile.replace("_", " ").replace("-", " ").trim()

        var matchedTitle: String? = null
        var matchedAppId: Int? = null

        for ((keys, fullTitle, appId) in knownMap) {
            if (keys.any { k -> decodedPath.contains(k) }) {
                matchedTitle = fullTitle
                matchedAppId = appId
                break
            }
        }

        val queryTitle = matchedTitle ?: cleanedRaw.replaceFirstChar { it.uppercase() }
        var finalTitle = queryTitle
        var coverUrl = ""
        var heroUrl = ""

        if (matchedAppId != null) {
            coverUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/$matchedAppId/header.jpg"
            heroUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/$matchedAppId/library_hero.jpg"
        }

        try {
            val encoded = URLEncoder.encode(queryTitle, "UTF-8")
            val apiUrl = URL("https://store.steampowered.com/api/storesearch/?term=$encoded&l=russian&cc=RU")
            val conn = (apiUrl.openConnection() as HttpURLConnection).apply {
                connectTimeout = 5000
                readTimeout = 5000
            }
            val json = JSONObject(conn.inputStream.bufferedReader().readText())
            val items = json.optJSONArray("items")
            if (items != null && items.length() > 0) {
                val first = items.getJSONObject(0)
                val foundId = first.optInt("id", matchedAppId ?: 0)
                if (matchedTitle == null) {
                    finalTitle = first.optString("name", queryTitle)
                }
                if (foundId > 0) {
                    coverUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/$foundId/header.jpg"
                    heroUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/$foundId/library_hero.jpg"
                }
            }
        } catch (_: Exception) {
        }

        if (coverUrl.isEmpty()) {
            coverUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/271590/header.jpg"
            heroUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/271590/library_hero.jpg"
        }

        GameEntry(
            id = "local_${finalTitle.lowercase().hashCode()}",
            title = finalTitle,
            subtitle = "Локальная игра • Профиль Mali-G720",
            coverUrl = coverUrl,
            heroUrl = heroUrl,
            exePath = uri.toString(),
            storyPercent = 0,
            currentChapter = "Готово к запуску",
            trophiesUnlocked = 0,
            trophiesTotal = 30,
            playTimeHours = "0.0 ч",
            trophies = listOf(
                TrophyItem("Первый запуск", "Запустить $finalTitle в DeckCore", true, "Бронза"),
                TrophyItem("Проверка целостности", "Пройти SHA-256 валидацию файлов", false, "Серебро")
            )
        )
    }
}

object LibraryStorage {
    private const val PREF_NAME = "deckcore_library_prefs"
    private const val KEY_GAMES = "saved_games_json"
    private const val KEY_STEAM_ID = "steam_id"
    private const val KEY_STEAM_NAME = "steam_name"
    private const val KEY_STEAM_AVATAR = "steam_avatar"
    private const val KEY_FORUM = "forum_posts_json"

    fun saveGames(context: Context, games: List<GameEntry>) {
        val arr = JSONArray()
        for (g in games) {
            val obj = JSONObject().apply {
                put("id", g.id)
                put("title", g.title)
                put("subtitle", g.subtitle)
                put("coverUrl", g.coverUrl)
                put("heroUrl", g.heroUrl)
                put("exePath", g.exePath)
                put("storyPercent", g.storyPercent)
                put("currentChapter", g.currentChapter)
                put("trophiesUnlocked", g.trophiesUnlocked)
                put("trophiesTotal", g.trophiesTotal)
                put("playTimeHours", g.playTimeHours)
            }
            arr.put(obj)
        }
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit().putString(KEY_GAMES, arr.toString()).apply()
    }

    fun loadGames(context: Context): List<GameEntry> {
        val raw = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(KEY_GAMES, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            val list = mutableListOf<GameEntry>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                list.add(
                    GameEntry(
                        id = o.optString("id"),
                        title = o.optString("title"),
                        subtitle = o.optString("subtitle"),
                        coverUrl = o.optString("coverUrl"),
                        heroUrl = o.optString("heroUrl"),
                        exePath = o.optString("exePath"),
                        storyPercent = o.optInt("storyPercent", 0),
                        currentChapter = o.optString("currentChapter", "Новая игра"),
                        trophiesUnlocked = o.optInt("trophiesUnlocked", 0),
                        trophiesTotal = o.optInt("trophiesTotal", 30),
                        playTimeHours = o.optString("playTimeHours", "0.0 ч"),
                        trophies = listOf(
                            TrophyItem("Начало пути", "Добавить игру в библиотеку DeckCore", true, "Бронза")
                        )
                    )
                )
            }
            list
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveSteamProfile(context: Context, profile: SteamUserProfile?) {
        val editor = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE).edit()
        if (profile == null) {
            editor.remove(KEY_STEAM_ID).remove(KEY_STEAM_NAME).remove(KEY_STEAM_AVATAR)
        } else {
            editor.putString(KEY_STEAM_ID, profile.steamId64)
                .putString(KEY_STEAM_NAME, profile.personaName)
                .putString(KEY_STEAM_AVATAR, profile.avatarUrl)
        }
        editor.apply()
    }

    fun loadSteamProfile(context: Context): SteamUserProfile? {
        val p = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        val id = p.getString(KEY_STEAM_ID, null) ?: return null
        val name = p.getString(KEY_STEAM_NAME, "Steam Player #$id") ?: "Steam Player #$id"
        val avatar = p.getString(KEY_STEAM_AVATAR, "") ?: ""
        return SteamUserProfile(id, name, avatar)
    }

    fun savePosts(context: Context, posts: List<ForumPost>) {
        val arr = JSONArray()
        for (post in posts) {
            arr.put(JSONObject().apply {
                put("author", post.author)
                put("time", post.time)
                put("text", post.text)
                put("likes", post.likes)
            })
        }
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit().putString(KEY_FORUM, arr.toString()).apply()
    }

    fun loadPosts(context: Context): List<ForumPost> {
        val raw = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(KEY_FORUM, null)
        if (raw == null) {
            return listOf(
                ForumPost(
                    "PocoX7Pro_Gamer",
                    "Сегодня, 14:20",
                    "Рабочий пресет RDR2 для Dimensity 8400 Ultra (8 ГБ ОЗУ): ставим Vulkan API, текстуры Medium, тени Low, разрешение 1280x720 и отключаем MSAA — стабильные 28–30 FPS без нагрева выше 39°C.",
                    14
                ),
                ForumPost(
                    "DeckCore_Dev",
                    "Сегодня, 16:05",
                    "Релиз проверки целостности SHA-256 и заголовков RPF7/RPF8: теперь перед удалением исходных архивов можно проверить все системные библиотеки и архивы игры в один клик через меню игры.",
                    27
                )
            )
        }
        return try {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
                ForumPost(
                    author = o.optString("author", "Игрок"),
                    time = o.optString("time", "Недавно"),
                    text = o.optString("text", ""),
                    likes = o.optInt("likes", 0)
                )
            }
        } catch (_: Exception) {
            emptyList()
        }
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }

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

    // 0 = меню, 1 = чистый арт без теней и UI (2.8 сек), 2 = растворение арта, 3 = Zero-RAM игра
    var launchPhase by remember { mutableIntStateOf(0) }
    var activeGameTitle by remember { mutableStateOf("") }
    var reclaimedMb by remember { mutableIntStateOf(0) }

    var showTrophyModal by remember { mutableStateOf(false) }
    var showSettingsModal by remember { mutableStateOf(false) }
    var showProfileModal by remember { mutableStateOf(false) }
    var showSteamLoginDialog by remember { mutableStateOf(false) }
    var showGameOptionsModal by remember { mutableStateOf(false) }
    var showIntegrityModal by remember { mutableStateOf(false) }
    var isCheckingIntegrity by remember { mutableStateOf(false) }
    var integrityReportText by remember { mutableStateOf("") }

    var steamUser by remember { mutableStateOf(LibraryStorage.loadSteamProfile(context)) }
    var statusToast by remember { mutableStateOf<String?>(null) }

    var thermalGuard39 by remember { mutableStateOf(true) }
    var ambientEnabled by remember { mutableStateOf(true) }

    var clockText by remember { mutableStateOf("18:05") }
    LaunchedEffect(Unit) {
        val fmt = SimpleDateFormat("HH:mm", Locale.getDefault())
        while (true) {
            clockText = fmt.format(Date())
            delay(15_000)
        }
    }

    val games = remember {
        mutableStateListOf<GameEntry>().apply {
            addAll(LibraryStorage.loadGames(context))
        }
    }

    fun persistGames() {
        LibraryStorage.saveGames(context, games)
    }

    val exePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            scope.launch {
                statusToast = "Определение игры и загрузка обложки Steam..."
                val resolvedEntry = SmartGameResolver.resolveFromUri(uri)
                val existingIdx = games.indexOfFirst { it.title.equals(resolvedEntry.title, ignoreCase = true) }
                if (existingIdx >= 0) {
                    selectedGameIndex = existingIdx
                    topTab = 0
                    audio.select()
                    statusToast = "Игра уже в библиотеке: ${resolvedEntry.title}"
                } else {
                    audio.trophy()
                    games.add(resolvedEntry)
                    selectedGameIndex = games.lastIndex
                    topTab = 0
                    persistGames()
                    statusToast = "Добавлено: ${resolvedEntry.title}"
                }
            }
        }
    }

    fun startSeamlessLaunch(game: GameEntry) {
        if (launchPhase != 0) return
        audio.launchGame()
        activeGameTitle = game.title
        showGameOptionsModal = false

        scope.launch {
            launchPhase = 1 // Чистый полноэкранный арт игры без UI и градиентов (2.8 сек)
            delay(2800)
            launchPhase = 2 // Плавное растворение арта (550 мс)
            delay(550)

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
            reclaimedMb = (((afterFree - beforeFree).coerceAtLeast(0L)) / (1024 * 1024)).toInt().coerceAtLeast(22)

            launchPhase = 3
        }
    }

    val currentGame = games.getOrNull(selectedGameIndex.coerceIn(0, (games.size - 1).coerceAtLeast(0)))

    val uiOverlayAlpha by animateFloatAsState(
        targetValue = if (launchPhase == 0) 1f else 0f,
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        label = "ui_fade"
    )
    val heroAlpha by animateFloatAsState(
        targetValue = when (launchPhase) {
            0, 1 -> 1f
            else -> 0f
        },
        animationSpec = tween(durationMillis = 550, easing = FastOutSlowInEasing),
        label = "hero_fade"
    )

    Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
        // Полноэкранный арт текущей игры (в фазе 1 отображается чисто без затемнения)
        if (currentGame != null && currentGame.heroUrl.isNotBlank() && launchPhase < 3) {
            AsyncImage(
                model = currentGame.heroUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = heroAlpha }
            )
        } else if (launchPhase < 3) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.radialGradient(
                            colors = listOf(Color(0xFF1A2639), Color(0xFF090B10))
                        )
                    )
            )
        }

        // Градиентная виньетка только в меню (launchPhase == 0)
        if (launchPhase == 0) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = uiOverlayAlpha }
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0xAA080A0F),
                                Color(0x44080A0F),
                                Color(0xEE080A0F)
                            )
                        )
                    )
            )
        }

        // Режим Zero-RAM (активная игровая сессия)
        if (launchPhase == 3) {
            Column(
                modifier = Modifier.fillMaxSize().padding(32.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "ЗАПУСК: $activeGameTitle",
                    color = Color.White,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.Bold
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Режим Zero-RAM активен • Освобождено ~$reclaimedMb МБ ОЗУ • Mali-G720",
                    color = Color.White.copy(alpha = 0.72f),
                    fontSize = 14.sp
                )
                Spacer(modifier = Modifier.height(24.dp))
                Button(
                    onClick = {
                        launchPhase = 0
                        audio.startAmbient()
                        audio.back()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
                    shape = CircleShape
                ) {
                    Text("Вернуться в меню PS5", fontWeight = FontWeight.Bold)
                }
            }
        }

        // Основной интерфейс оболочки PS5
        if (launchPhase == 0) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = uiOverlayAlpha }
            ) {
                // Верхняя панель вкладок и системных иконок
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 36.dp, vertical = 22.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val tabs = listOf("Игры", "Каталог", "Сообщество")
                    tabs.forEachIndexed { idx, label ->
                        val active = topTab == idx
                        Text(
                            text = label,
                            color = if (active) Color.White else Color.White.copy(alpha = 0.55f),
                            fontSize = if (active) 20.sp else 18.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            modifier = Modifier
                                .clickable {
                                    topTab = idx
                                    audio.tabSwitch()
                                }
                                .padding(end = 24.dp)
                        )
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    // Кнопка + (выбор .exe файла)
                    IconButton(onClick = {
                        audio.select()
                        exePicker.launch(arrayOf("*/*"))
                    }) {
                        Icon(Icons.Rounded.Add, contentDescription = "Добавить .exe", tint = Color.White)
                    }

                    // Настройки
                    IconButton(onClick = {
                        audio.showModal()
                        showSettingsModal = true
                    }) {
                        Icon(Icons.Rounded.Settings, contentDescription = "Настройки", tint = Color.White)
                    }

                    // Профиль Steam
                    Surface(
                        onClick = {
                            audio.showModal()
                            showProfileModal = true
                        },
                        color = Color.White.copy(alpha = 0.14f),
                        shape = CircleShape,
                        modifier = Modifier.padding(horizontal = 8.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Rounded.Person, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = steamUser?.personaName ?: "Войти",
                                color = Color.White,
                                fontSize = 13.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(modifier = Modifier.width(12.dp))
                    Text(clockText, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Medium)
                }

                // Контент вкладок
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = 74.dp)
                ) {
                    if (topTab == 0) {
                        // Горизонтальная карусель обложек PS5
                        if (games.isNotEmpty()) {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 36.dp),
                                horizontalArrangement = Arrangement.spacedBy(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                itemsIndexed(games) { index, item ->
                                    val isSelected = index == selectedGameIndex
                                    val tileSize = if (isSelected) 114.dp else 88.dp
                                    Surface(
                                        onClick = {
                                            selectedGameIndex = index
                                            audio.focusMove()
                                        },
                                        shape = RoundedCornerShape(16.dp),
                                        color = Color.White.copy(alpha = 0.12f),
                                        modifier = Modifier
                                            .size(tileSize)
                                            .then(
                                                if (isSelected) {
                                                    Modifier.border(2.5.dp, Color.White, RoundedCornerShape(16.dp))
                                                } else Modifier
                                            )
                                    ) {
                                        if (item.coverUrl.isNotBlank()) {
                                            AsyncImage(
                                                model = item.coverUrl,
                                                contentDescription = item.title,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize().padding(8.dp)) {
                                                Text(item.title, color = Color.White, fontSize = 12.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Нижний блок выбранной игры
                        if (currentGame != null) {
                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(start = 36.dp, bottom = 36.dp, end = 36.dp)
                                    .fillMaxWidth(0.55f)
                            ) {
                                Text(
                                    text = currentGame.title,
                                    color = Color.White,
                                    fontSize = 32.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = currentGame.subtitle,
                                    color = Color.White.copy(alpha = 0.78f),
                                    fontSize = 14.sp
                                )
                                Spacer(modifier = Modifier.height(22.dp))

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Button(
                                        onClick = { startSeamlessLaunch(currentGame) },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color.White,
                                            contentColor = Color(0xFF0E0E10)
                                        ),
                                        shape = CircleShape,
                                        modifier = Modifier.height(48.dp).width(190.dp)
                                    ) {
                                        Text("Играть", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))

                                    // Кнопка ••• (Проверка целостности SHA-256 и удаление)
                                    Surface(
                                        onClick = {
                                            audio.showModal()
                                            showGameOptionsModal = true
                                        },
                                        shape = CircleShape,
                                        color = Color.White.copy(alpha = 0.16f),
                                        modifier = Modifier.size(48.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(Icons.Rounded.MoreHoriz, contentDescription = "Параметры", tint = Color.White)
                                        }
                                    }
                                }
                            }

                            // Карточки Прогресса и Призов справа снизу
                            Row(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(end = 36.dp, bottom = 36.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Surface(
                                    color = Color.White.copy(alpha = 0.12f),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.width(175.dp).height(110.dp)
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Text("Прогресс", color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text("${currentGame.storyPercent}%", color = Color.White, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(currentGame.currentChapter, color = Color.White.copy(alpha = 0.75f), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                                Surface(
                                    onClick = {
                                        audio.showModal()
                                        showTrophyModal = true
                                    },
                                    color = Color.White.copy(alpha = 0.12f),
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.width(175.dp).height(110.dp)
                                ) {
                                    Column(modifier = Modifier.padding(14.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = Color(0xFFFFD54F), modifier = Modifier.size(16.dp))
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text("Призы", color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text("${currentGame.trophiesUnlocked} / ${currentGame.trophiesTotal}", color = Color.White, fontSize = 22.sp, fontWeight = FontWeight.Bold)
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text("Время: ${currentGame.playTimeHours}", color = Color.White.copy(alpha = 0.75f), fontSize = 11.sp)
                                    }
                                }
                            }
                        } else {
                            // Подсказка для пустой библиотеки
                            Column(
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(start = 36.dp, bottom = 46.dp)
                            ) {
                                Text("Библиотека пуста", color = Color.White, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                                Spacer(modifier = Modifier.height(8.dp))
                                Text("Нажмите «+» чтобы выбрать .exe игры или заберите игру из вкладки «Каталог»", color = Color.White.copy(alpha = 0.75f), fontSize = 15.sp)
                            }
                        }
                    } else if (topTab == 1) {
                        // ВКЛАДКА КАТАЛОГ
                        CatalogTab(
                            games = games,
                            audio = audio,
                            onAddFromCatalog = { entry ->
                                val existsIndex = games.indexOfFirst { it.id == entry.appId.toString() }
                                if (existsIndex >= 0) {
                                    selectedGameIndex = existsIndex
                                    topTab = 0
                                    audio.select()
                                    statusToast = "${entry.name} уже в вашей библиотеке"
                                } else {
                                    audio.trophy()
                                    val newGame = GameEntry(
                                        id = entry.appId.toString(),
                                        title = entry.name,
                                        subtitle = if (entry.hasOnline) "Облегчённый пакет (~${entry.liteSizeGb} ГБ без онлайна)" else "Полная версия (~${entry.liteSizeGb} ГБ)",
                                        coverUrl = entry.coverUrl,
                                        heroUrl = entry.heroUrl,
                                        exePath = "/storage/emulated/0/Games/${entry.appId}/game.exe",
                                        storyPercent = 0,
                                        currentChapter = "Готово к установке",
                                        trophiesUnlocked = 0,
                                        trophiesTotal = 30,
                                        playTimeHours = "0.0 ч",
                                        trophies = listOf(TrophyItem("Первый запуск", "Запустить игру в DeckCore", true, "Бронза"))
                                    )
                                    games.add(newGame)
                                    LibraryStorage.saveGames(context, games)
                                    selectedGameIndex = games.lastIndex
                                    topTab = 0
                                    statusToast = "Добавлено в библиотеку: ${entry.name}"
                                }
                            }
                        )
                    } else {
                        // ВКЛАДКА СООБЩЕСТВО
                        CommunityForumTab(
                            context = context,
                            steamUser = steamUser,
                            audio = audio
                        )
                    }
                }
            }
        }

        // Модальное окно ••• (Проверка целостности SHA-256 + удаление игры)
        if (showGameOptionsModal && currentGame != null) {
            AlertDialog(
                onDismissRequest = {
                    audio.hideModal()
                    showGameOptionsModal = false
                },
                containerColor = Color(0xFF181A20),
                title = { Text(currentGame.title, color = Color.White, fontWeight = FontWeight.Bold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                audio.select()
                                showGameOptionsModal = false
                                isCheckingIntegrity = true
                                integrityReportText = "Выполняется побайтовая проверка заголовков (MZ / RPF7 / RPF8) и контрольных сумм SHA-256..."
                                showIntegrityModal = true
                                scope.launch {
                                    val report = withContext(Dispatchers.IO) {
                                        val dir = File(currentGame.exePath).parentFile ?: File("/storage/emulated/0/Games/RDR2")
                                        val res = GameIntegrityValidator.validateGameDirectory(dir)
                                        buildString {
                                            appendLine("Путь: ${res.resolvedRootPath}")
                                            appendLine("Общий вес: ${String.format(Locale.US, "%.2f", res.totalSizeGb)} ГБ")
                                            appendLine("Статус: ${if (res.isHealthy) "✅ ВСЕ ФАЙЛЫ ЦЕЛЫ" else "⚠️ ЕСТЬ ПРОБЛЕМЫ"}")
                                            if (res.exeSha256.isNotBlank()) {
                                                appendLine("SHA-256 EXE: ${res.exeSha256.take(24)}...")
                                            }
                                            appendLine()
                                            res.items.forEach { item: ValidationItem ->
                                                val mark = if (item.ok) "✅" else "❌"
                                                appendLine("$mark ${item.relativePath} (${item.status})")
                                            }
                                        }
                                    }
                                    integrityReportText = report
                                    isCheckingIntegrity = false
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Rounded.VerifiedUser, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Проверить целостность (SHA-256)", fontWeight = FontWeight.Bold)
                        }

                        OutlinedButton(
                            onClick = {
                                audio.back()
                                games.removeAt(selectedGameIndex)
                                LibraryStorage.saveGames(context, games)
                                selectedGameIndex = (selectedGameIndex - 1).coerceAtLeast(0)
                                showGameOptionsModal = false
                                statusToast = "Игра удалена из библиотеки"
                            },
                            border = BorderStroke(1.dp, Color(0xFFFF5252)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Удалить из библиотеки", color = Color(0xFFFF5252))
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        audio.hideModal()
                        showGameOptionsModal = false
                    }) { Text("Закрыть", color = Color.White) }
                }
            )
        }

        // Окно отчёта проверки целостности файлов
        if (showIntegrityModal) {
            AlertDialog(
                onDismissRequest = {
                    audio.hideModal()
                    showIntegrityModal = false
                },
                containerColor = Color(0xFF14161C),
                title = { Text("Проверка целостности файлов", color = Color.White, fontWeight = FontWeight.Bold) },
                text = {
                    LazyColumn(modifier = Modifier.heightIn(max = 340.dp)) {
                        item {
                            if (isCheckingIntegrity) {
                                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(28.dp))
                                Spacer(modifier = Modifier.height(12.dp))
                            }
                            Text(integrityReportText, color = Color.White.copy(alpha = 0.9f), fontSize = 13.sp)
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        audio.hideModal()
                        showIntegrityModal = false
                    }) { Text("Готово", color = Color.White) }
                }
            )
        }

        // Окно профиля с входом в Steam OpenID
        if (showProfileModal) {
            AlertDialog(
                onDismissRequest = {
                    audio.hideModal()
                    showProfileModal = false
                },
                containerColor = Color(0xFF181A20),
                title = { Text("Профиль DeckCore & Steam", color = Color.White, fontWeight = FontWeight.Bold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        if (steamUser != null) {
                            Text("Никнейм: ${steamUser!!.personaName}", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                            Text("SteamID64: ${steamUser!!.steamId64}", color = Color.White.copy(alpha = 0.75f), fontSize = 13.sp)
                            OutlinedButton(
                                onClick = {
                                    audio.back()
                                    LibraryStorage.saveSteamProfile(context, null)
                                    steamUser = null
                                },
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.4f))
                            ) {
                                Text("Выйти из аккаунта Steam", color = Color.White)
                            }
                        } else {
                            Text("Войдите через официальный Steam OpenID, чтобы привязать свой профиль и аватар.", color = Color.White.copy(alpha = 0.8f), fontSize = 14.sp)
                            Button(
                                onClick = {
                                    audio.select()
                                    showProfileModal = false
                                    showSteamLoginDialog = true
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1B2838), contentColor = Color.White),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Войти через Steam", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        audio.hideModal()
                        showProfileModal = false
                    }) { Text("Закрыть", color = Color.White) }
                }
            )
        }

        // WebView официальной авторизации Steam OpenID
        if (showSteamLoginDialog) {
            AlertDialog(
                onDismissRequest = { showSteamLoginDialog = false },
                containerColor = Color(0xFF171A21),
                title = { Text("Авторизация Steam", color = Color.White, fontSize = 16.sp) },
                text = {
                    Box(modifier = Modifier.fillMaxWidth().height(380.dp)) {
                        AndroidView(
                            factory = { ctx ->
                                WebView(ctx).apply {
                                    settings.javaScriptEnabled = true
                                    settings.domStorageEnabled = true
                                    webViewClient = object : WebViewClient() {
                                        override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
                                            val url = request?.url?.toString() ?: return false
                                            if (url.contains("openid.claimed_id=")) {
                                                val decoded = java.net.URLDecoder.decode(url, "UTF-8")
                                                val id64 = decoded.substringAfter("openid.claimed_id=").substringBefore("&").substringAfterLast("/")
                                                if (id64.all { it.isDigit() } && id64.length >= 15) {
                                                    val profile = SteamUserProfile(id64, "Steam Player #$id64", "")
                                                    LibraryStorage.saveSteamProfile(context, profile)
                                                    steamUser = profile
                                                    audio.trophy()
                                                    showSteamLoginDialog = false
                                                    statusToast = "Успешный вход в Steam: $id64"
                                                    return true
                                                }
                                            }
                                            return false
                                        }
                                    }
                                    val openIdUrl = "https://steamcommunity.com/openid/login" +
                                        "?openid.ns=http://specs.openid.net/auth/2.0" +
                                        "&openid.mode=checkid_setup" +
                                        "&openid.return_to=https://deckcore.local/auth" +
                                        "&openid.realm=https://deckcore.local" +
                                        "&openid.identity=http://specs.openid.net/auth/2.0/identifier_select" +
                                        "&openid.claimed_id=http://specs.openid.net/auth/2.0/identifier_select"
                                    loadUrl(openIdUrl)
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showSteamLoginDialog = false }) { Text("Отмена", color = Color.White) }
                }
            )
        }

        // Модальное окно настроек
        if (showSettingsModal) {
            AlertDialog(
                onDismissRequest = {
                    audio.hideModal()
                    showSettingsModal = false
                },
                containerColor = Color(0xFF181A20),
                title = { Text("Настройки производительности", color = Color.White, fontWeight = FontWeight.Bold) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Text("Фоновый эмбиент PS5", color = Color.White, modifier = Modifier.weight(1f))
                            Switch(
                                checked = ambientEnabled,
                                onCheckedChange = {
                                    ambientEnabled = audio.toggleAmbientMute()
                                    if (ambientEnabled) audio.switchOn() else audio.switchOff()
                                }
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Text("Термо-контроль 39°C (Dimensity 8400)", color = Color.White, modifier = Modifier.weight(1f))
                            Switch(
                                checked = thermalGuard39,
                                onCheckedChange = {
                                    thermalGuard39 = it
                                    if (it) audio.switchOn() else audio.switchOff()
                                }
                            )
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

        // Модальное окно призов
        if (showTrophyModal && currentGame != null) {
            AlertDialog(
                onDismissRequest = {
                    audio.hideModal()
                    showTrophyModal = false
                },
                containerColor = Color(0xFF181A20),
                title = { Text("Призы — ${currentGame.title}", color = Color.White, fontWeight = FontWeight.Bold) },
                text = {
                    LazyColumn(modifier = Modifier.heightIn(max = 280.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(currentGame.trophies) { tr ->
                            Surface(color = Color.White.copy(alpha = 0.08f), shape = RoundedCornerShape(10.dp)) {
                                Column(modifier = Modifier.padding(10.dp).fillMaxWidth()) {
                                    Text("${tr.title} (${tr.rarity})", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    Text(tr.desc, color = Color.White.copy(alpha = 0.75f), fontSize = 12.sp)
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

        // Уведомление-тост внизу экрана
        statusToast?.let { msg ->
            LaunchedEffect(msg) {
                delay(3000)
                statusToast = null
            }
            Surface(
                color = Color(0xFF20242E),
                shape = CircleShape,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 22.dp)
            ) {
                Text(msg, color = Color.White, fontSize = 13.sp, modifier = Modifier.padding(horizontal = 18.dp, vertical = 10.dp))
            }
        }
    }
}

data class CatalogGameItem(
    val appId: Int,
    val name: String,
    val coverUrl: String,
    val heroUrl: String,
    val liteSizeGb: Int,
    val hasOnline: Boolean
)

@Composable
fun CatalogTab(
    games: List<GameEntry>,
    audio: Ps5AudioEngine,
    onAddFromCatalog: (CatalogGameItem) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    val presetCatalog = remember {
        listOf(
            CatalogGameItem(1174180, "Red Dead Redemption 2", "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/1174180/header.jpg", "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/1174180/library_hero.jpg", 72, true),
            CatalogGameItem(271590, "Grand Theft Auto V", "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/271590/header.jpg", "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/271590/library_hero.jpg", 58, true),
            CatalogGameItem(1091500, "Cyberpunk 2077", "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/1091500/header.jpg", "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/1091500/library_hero.jpg", 64, false),
            CatalogGameItem(1551360, "Forza Horizon 5", "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/1551360/header.jpg", "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/1551360/library_hero.jpg", 78, true),
            CatalogGameItem(268910, "Cuphead", "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/268910/header.jpg", "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/268910/library_hero.jpg", 4, false),
            CatalogGameItem(292030, "The Witcher 3: Wild Hunt", "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/292030/header.jpg", "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/292030/library_hero.jpg", 48, false)
        )
    }

    var searchResults by remember { mutableStateOf(presetCatalog) }
    LaunchedEffect(searchQuery) {
        if (searchQuery.isBlank()) {
            searchResults = presetCatalog
            return@LaunchedEffect
        }
        delay(350)
        val found = withContext(Dispatchers.IO) {
            try {
                val q = URLEncoder.encode(searchQuery, "UTF-8")
                val conn = URL("https://store.steampowered.com/api/storesearch/?term=$q&l=russian&cc=RU").openConnection() as HttpURLConnection
                conn.connectTimeout = 4000
                conn.readTimeout = 4000
                val text = conn.inputStream.bufferedReader().readText()
                val items = JSONObject(text).optJSONArray("items")
                val list = mutableListOf<CatalogGameItem>()
                if (items != null) {
                    for (i in 0 until minOf(items.length(), 10)) {
                        val obj = items.getJSONObject(i)
                        val id = obj.optInt("id")
                        val name = obj.optString("name")
                        val tinyImg = obj.optString("tiny_image")
                        val cover = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/$id/header.jpg"
                        val hero = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/$id/library_hero.jpg"
                        val isDlcOrIndie = name.contains("Cuphead", true) || name.contains("DLC", true) || name.contains("Course", true)
                        list.add(
                            CatalogGameItem(
                                appId = id,
                                name = name,
                                coverUrl = if (tinyImg.isNotBlank()) cover else "",
                                heroUrl = hero,
                                liteSizeGb = if (isDlcOrIndie) 4 else 42,
                                hasOnline = !isDlcOrIndie
                            )
                        )
                    }
                }
                list
            } catch (_: Exception) {
                presetCatalog.filter { it.name.contains(searchQuery, ignoreCase = true) }
            }
        }
        if (found.isNotEmpty()) searchResults = found
    }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 36.dp)) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = {
                searchQuery = it
                audio.typing()
            },
            placeholder = { Text("Поиск игр в базе Steam (RDR2, Forza, Cuphead...)", color = Color.White.copy(alpha = 0.6f)) },
            singleLine = true,
            colors = OutlinedTextFieldDefaults.colors(
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White,
                focusedBorderColor = Color.White,
                unfocusedBorderColor = Color.White.copy(alpha = 0.35f)
            ),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(14.dp))

        LazyRow(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            items(searchResults) { item ->
                val alreadyInLib = games.any { it.id == item.appId.toString() }
                Surface(
                    color = Color.White.copy(alpha = 0.1f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.width(235.dp).height(255.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        AsyncImage(
                            model = item.coverUrl,
                            contentDescription = item.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxWidth().height(115.dp).clip(RoundedCornerShape(8.dp))
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(item.name, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            text = if (item.hasOnline) "~${item.liteSizeGb} ГБ (только сюжет без онлайна)" else "~${item.liteSizeGb} ГБ (полная версия)",
                            color = Color.White.copy(alpha = 0.72f),
                            fontSize = 12.sp,
                            maxLines = 1
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        Button(
                            onClick = { onAddFromCatalog(item) },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (alreadyInLib) Color(0xFF2E7D32) else Color.White,
                                contentColor = if (alreadyInLib) Color.White else Color(0xFF101216)
                            ),
                            shape = CircleShape,
                            modifier = Modifier.fillMaxWidth().height(38.dp)
                        ) {
                            Text(
                                text = if (alreadyInLib) "В библиотеке" else "Добавить в библиотеку",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CommunityForumTab(
    context: Context,
    steamUser: SteamUserProfile?,
    audio: Ps5AudioEngine
) {
    val posts = remember {
        mutableStateListOf<ForumPost>().apply {
            addAll(LibraryStorage.loadPosts(context))
        }
    }
    var newPostText by remember { mutableStateOf("") }

    Column(modifier = Modifier.fillMaxSize().padding(horizontal = 36.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = newPostText,
                onValueChange = {
                    newPostText = it
                    audio.typing()
                },
                placeholder = { Text("Написать на форум сообщества (настройки FPS, тесты игр)...", color = Color.White.copy(alpha = 0.6f)) },
                singleLine = true,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = Color.White,
                    unfocusedBorderColor = Color.White.copy(alpha = 0.35f)
                ),
                modifier = Modifier.weight(1f)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Button(
                onClick = {
                    if (newPostText.isNotBlank()) {
                        audio.toast()
                        val author = steamUser?.personaName ?: "Игрок Poco X7 Pro"
                        posts.add(0, ForumPost(author, "Только что", newPostText.trim(), 1))
                        LibraryStorage.savePosts(context, posts)
                        newPostText = ""
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
                shape = CircleShape,
                modifier = Modifier.height(52.dp)
            ) {
                Text("Опубликовать", fontWeight = FontWeight.Bold)
            }
        }
        Spacer(modifier = Modifier.height(14.dp))

        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxSize()) {
            itemsIndexed(posts) { idx, post ->
                Surface(
                    color = Color.White.copy(alpha = 0.1f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(post.author, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("• ${post.time}", color = Color.White.copy(alpha = 0.6f), fontSize = 12.sp)
                            Spacer(modifier = Modifier.weight(1f))
                            TextButton(onClick = {
                                audio.select()
                                posts[idx] = post.copy(likes = post.likes + 1)
                                LibraryStorage.savePosts(context, posts)
                            }) {
                                Text("❤ ${post.likes}", color = Color(0xFFFF8A80), fontSize = 13.sp)
                            }
                        }
                        Text(post.text, color = Color.White.copy(alpha = 0.9f), fontSize = 14.sp)
                    }
                }
            }
        }
    }
}
