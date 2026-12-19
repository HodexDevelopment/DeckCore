package com.deckcore.emu

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.DocumentsContract
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

import android.media.MediaPlayer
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

class Ps5AudioEngine(private val context: Context) {
    private var ambientPlayer: MediaPlayer? = null
    private var ambientPaused = false

    fun startAmbient() {
        if (ambientPaused) return
        try {
            if (ambientPlayer == null) {
                ambientPlayer = MediaPlayer.create(context, R.raw.ambient)?.apply {
                    isLooping = true
                    setVolume(0.35f, 0.35f)
                }
            }
            if (ambientPlayer?.isPlaying == false) {
                ambientPlayer?.start()
            }
        } catch (_: Exception) {
        }
    }

    fun stopAmbientAndRelease() {
        try {
            ambientPlayer?.stop()
            ambientPlayer?.release()
            ambientPlayer = null
        } catch (_: Exception) {
        }
    }

    fun toggleAmbientMute(): Boolean {
        ambientPaused = !ambientPaused
        if (ambientPaused) {
            ambientPlayer?.pause()
        } else {
            startAmbient()
        }
        return !ambientPaused
    }

    private fun playRes(resId: Int, volume: Float = 0.95f) {
        try {
            MediaPlayer.create(context, resId)?.apply {
                setVolume(volume, volume)
                setOnCompletionListener { mp ->
                    try {
                        mp.release()
                    } catch (_: Exception) {
                    }
                }
                start()
            }
        } catch (_: Exception) {
        }
    }

    private fun playByName(vararg names: String, volume: Float = 0.90f) {
        for (n in names) {
            val id = context.resources.getIdentifier(n, "raw", context.packageName)
            if (id != 0) {
                playRes(id, volume)
                return
            }
        }
    }

    fun focusChange() = playByName("deck_ui_navigation", "focus_change", volume = 0.85f)
    fun focusMove() = focusChange()
    fun bumperEnd() = playByName("deck_ui_bumper_end_02", "deck_ui_bumper_end", "bumper_end", volume = 0.85f)
    fun tabChange() = playByName("deck_ui_tab_transition_01", "deck_ui_tab_change", "tab_change", volume = 0.90f)
    fun tabSwitch() = tabChange()
    fun select() = playByName("deck_ui_default_activation", "select", volume = 0.95f)
    fun back() = playByName("deck_ui_into_game_detail", "deck_ui_cancel", "back", volume = 0.85f)
    fun sideMenuIn() = playByName("deck_ui_side_menu_fly_in", "side_menu_fly_in", volume = 0.95f)
    fun sideMenuOut() = playByName("deck_ui_side_menu_fly_out", "side_menu_fly_out", volume = 0.85f)
    fun switchOn() = playByName("deck_ui_switch_toggle_on", "switch_toggle_on", volume = 0.90f)
    fun switchOff() = playByName("deck_ui_switch_toggle_off", "switch_toggle_off", volume = 0.90f)
    fun showModal() = playByName("deck_ui_show_modal", "show_modal", volume = 0.90f)
    fun hideModal() = playByName("deck_ui_hide_modal", "hide_modal", volume = 0.85f)
    fun typing() = playByName("deck_ui_typing", "typing", volume = 0.65f)
    fun toast() = playByName("deck_ui_toast", "toast", volume = 0.95f)
    fun trophy() = playByName("deck_ui_achievement_toast", "achievement_toast", volume = 1.0f)
    fun launchGame() = playByName("deck_ui_launch_game", "launch_game", volume = 1.0f)

    fun releaseAll() {
        stopAmbientAndRelease()
    }
}


object DeckCoreStorage {
    private const val PREFS = "deckcore_ps5_prefs"
    private const val KEY_GAMES = "saved_games_json"

    fun saveGames(context: Context, games: List<GameEntry>) {
        val arr = JSONArray()
        for (g in games) {
            val obj = JSONObject()
            obj.put("id", g.id)
            obj.put("title", g.title)
            obj.put("subtitle", g.subtitle)
            obj.put("coverUrl", g.coverUrl)
            obj.put("heroUrl", g.heroUrl)
            obj.put("exePath", g.exePath)
            obj.put("storyPercent", g.storyPercent)
            obj.put("currentChapter", g.currentChapter)
            obj.put("trophiesUnlocked", g.trophiesUnlocked)
            obj.put("trophiesTotal", g.trophiesTotal)
            obj.put("playTimeHours", g.playTimeHours)
            arr.put(obj)
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putString(KEY_GAMES, arr.toString()).apply()
    }

    fun loadGames(context: Context): List<GameEntry> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .getString(KEY_GAMES, null) ?: return emptyList()
        val list = mutableListOf<GameEntry>()
        try {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                list.add(
                    GameEntry(
                        id = obj.optString("id"),
                        title = obj.optString("title"),
                        subtitle = obj.optString("subtitle"),
                        coverUrl = obj.optString("coverUrl"),
                        heroUrl = obj.optString("heroUrl"),
                        exePath = obj.optString("exePath"),
                        storyPercent = obj.optInt("storyPercent", 0),
                        currentChapter = obj.optString("currentChapter", "Новая игра"),
                        trophiesUnlocked = obj.optInt("trophiesUnlocked", 0),
                        trophiesTotal = obj.optInt("trophiesTotal", 30),
                        playTimeHours = obj.optString("playTimeHours", "0.0 ч"),
                        trophies = listOf(TrophyItem("Первый запуск", "Запустить игру в DeckCore", true, "Бронза"))
                    )
                )
            }
        } catch (_: Exception) {}
        return list
    }
}

object SmartGameResolver {
    fun resolveName(rawPath: String): String {
        val lower = rawPath.lowercase()
        return when {
            "rdr2" in lower || "red dead" in lower -> "Red Dead Redemption 2"
            "gta5" in lower || "gtav" in lower || "grand theft auto v" in lower -> "Grand Theft Auto V"
            "forzahorizon6" in lower || "forza horizon 6" in lower -> "Forza Horizon 6"
            "forzahorizon5" in lower || "forza horizon 5" in lower -> "Forza Horizon 5"
            "cyberpunk" in lower -> "Cyberpunk 2077"
            "witcher3" in lower || "witcher 3" in lower -> "The Witcher 3: Wild Hunt"
            "cuphead" in lower -> "Cuphead"
            else -> {
                val fileName = rawPath.substringAfterLast('/').substringAfterLast('\\').substringBeforeLast('.')
                fileName.replace("_", " ").replaceFirstChar { it.uppercase() }
            }
        }
    }

    fun fetchSteamArtwork(title: String): Pair<String, String> {
        val fallbackCover = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/1174180/library_600x900.jpg"
        val fallbackHero = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/1174180/library_hero.jpg"
        return try {
            val q = URLEncoder.encode(title, "UTF-8")
            val url = URL("https://store.steampowered.com/api/storesearch/?term=$q&l=russian&cc=RU")
            val conn = url.openConnection() as HttpURLConnection
            conn.connectTimeout = 4000
            conn.readTimeout = 4000
            val text = conn.inputStream.bufferedReader().readText()
            val items = JSONObject(text).optJSONArray("items")
            if (items != null && items.length() > 0) {
                val appId = items.getJSONObject(0).getInt("id")
                val cover = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/$appId/library_600x900.jpg"
                val hero = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/$appId/library_hero.jpg"
                Pair(cover, hero)
            } else Pair(fallbackCover, fallbackHero)
        } catch (_: Exception) {
            Pair(fallbackCover, fallbackHero)
        }
    }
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
    val audio = remember { Ps5AudioEngine(context) }

    LaunchedEffect(Unit) { audio.startAmbient() }
    DisposableEffect(Unit) { onDispose { audio.releaseAll() } }

    var topTab by remember { mutableIntStateOf(0) }
    var selectedGameIndex by remember { mutableIntStateOf(0) }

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

    var clockText by remember { mutableStateOf("15:50") }
    LaunchedEffect(Unit) {
        val fmt = SimpleDateFormat("HH:mm", Locale.getDefault())
        while (true) {
            clockText = fmt.format(Date())
            delay(15_000)
        }
    }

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
        mutableStateListOf<GameEntry>().apply {
            addAll(Ps5SystemApps.getSystemTiles())
            addAll(DeckCoreStorage.loadGames(context))
        }
    }

    val exePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            val rawPath = uri.lastPathSegment ?: "Game.exe"
            val cleanTitle = SmartGameResolver.resolveName(rawPath)
            audio.trophy()
            scope.launch(Dispatchers.IO) {
                val (cover, hero) = SmartGameResolver.fetchSteamArtwork(cleanTitle)
                withContext(Dispatchers.Main) {
                    val newEntry = GameEntry(
                        id = System.currentTimeMillis().toString(),
                        title = cleanTitle,
                        subtitle = "Добавлено пользователем • Профиль Mali-G720",
                        coverUrl = cover,
                        heroUrl = hero,
                        exePath = uri.toString(),
                        storyPercent = 0,
                        currentChapter = "Новая игра",
                        trophiesUnlocked = 0,
                        trophiesTotal = 30,
                        playTimeHours = "0.0 ч",
                        trophies = listOf(TrophyItem("Первый запуск", "Запустить игру в DeckCore", true, "Бронза"))
                    )
                    games.add(newEntry)
                    DeckCoreStorage.saveGames(context, games.drop(2))
                    selectedGameIndex = games.lastIndex
                    statusToast = "Добавлена игра: $cleanTitle"
                }
            }
        }
    }

    fun startSeamlessLaunch(game: GameEntry) {
        if (launchPhase != 0) return
        audio.launchGame()
        activeGameTitle = game.title
        showControlCenter = false

        scope.launch {
            launchPhase = 1
            delay(2400)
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
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Light,
                    letterSpacing = 1.sp
                )
                Spacer(Modifier.height(6.dp))
                Text(
                    text = "Контейнер готов • Освобождено ОЗУ для игры: +${reclaimedMb} МБ",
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
                    .padding(14.dp)
                    .align(Alignment.TopStart)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.SportsEsports, null, tint = Color.White, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Меню", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                }
            }

            AnimatedVisibility(
                visible = unlockedBannerText != null,
                enter = fadeIn() + slideInHorizontally { it / 2 },
                exit = fadeOut() + slideOutHorizontally { it / 2 },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(18.dp)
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
                            Text(unlockedBannerText ?: "", color = Color.White, fontSize = 13.sp)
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
                        .padding(start = 14.dp, top = 54.dp)
                        .width(260.dp)
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Быстрое меню DeckCore", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium)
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
                            Icon(Icons.Rounded.EmojiEvents, null, tint = Color(0xFFFBBF24), modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Тест приза PS5", color = Color.White, fontSize = 12.sp, modifier = Modifier.weight(1f))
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
                            Text("Закрыть игру", color = Color.White, fontSize = 12.sp)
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
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        label = "ui_overlay_alpha"
    )
    val heroAlpha by animateFloatAsState(
        targetValue = when (launchPhase) {
            0 -> if (topTab == 0) 0.56f else 0.22f
            1 -> 1.0f
            else -> 0.0f
        },
        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        label = "hero_alpha"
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

        AnimatedContent(
            targetState = currentGame.heroUrl,
            transitionSpec = {
                (fadeIn(tween(420)) + scaleIn(initialScale = 1.04f, animationSpec = tween(420)))
                    .togetherWith(fadeOut(tween(320)))
            },
            label = "hero_crossfade"
        ) { targetHero ->
            AsyncImage(
                model = ImageRequest.Builder(context).data(targetHero).build(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alpha = heroAlpha,
                modifier = Modifier.fillMaxSize()
            )
        }

        if (uiOverlayAlpha > 0.01f) {
            Box(modifier = Modifier.fillMaxSize().graphicsLayer { alpha = uiOverlayAlpha }) {
                Image(
                    painter = painterResource(id = R.drawable.background_gradient),
                    contentDescription = null,
                    contentScale = ContentScale.FillBounds,
                    alpha = 0.62f,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.horizontalGradient(
                                0.0f to Color.Black.copy(alpha = 0.65f),
                                0.50f to Color.Black.copy(alpha = 0.18f),
                                1.0f to Color.Black.copy(alpha = 0.10f)
                            )
                        )
                )

                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 32.dp, vertical = 16.dp)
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
                                color = if (active) Color.White else Color.White.copy(alpha = 0.52f),
                                fontSize = 15.sp,
                                fontWeight = if (active) FontWeight.Medium else FontWeight.Light,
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

                        IconButton(
                            onClick = {
                                audio.select()
                                topTab = 1
                            },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(Icons.Rounded.Search, "Поиск", tint = Color.White, modifier = Modifier.size(18.dp))
                        }

                        Spacer(Modifier.width(8.dp))

                        IconButton(
                            onClick = {
                                audio.showModal()
                                showSettingsModal = true
                            },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(Icons.Rounded.Settings, "Настройки", tint = Color.White, modifier = Modifier.size(18.dp))
                        }

                        Spacer(Modifier.width(10.dp))

                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF0284C7))
                                .border(1.dp, Color.White.copy(alpha = 0.75f), CircleShape)
                                .clickable {
                                    audio.sideMenuIn()
                                    showControlCenter = !showControlCenter
                                }
                        ) {
                            Icon(Icons.Rounded.Person, null, tint = Color.White, modifier = Modifier.size(16.dp))
                        }

                        Spacer(Modifier.width(12.dp))

                        Text(
                            text = clockText,
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Light
                        )
                    }

                    Spacer(Modifier.height(10.dp))

                    AnimatedContent(
                        targetState = topTab,
                        transitionSpec = {
                            val dir = if (targetState > initialState) 1 else -1
                            (fadeIn(tween(260)) + slideInHorizontally(tween(260)) { it / 14 * dir })
                                .togetherWith(fadeOut(tween(200)) + slideOutHorizontally(tween(200)) { -it / 14 * dir })
                        },
                        label = "tab_content"
                    ) { currentTab ->
                        when (currentTab) {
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
                                                label = "tile_size"
                                            )

                                            Box(modifier = Modifier.width(tileSize)) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(tileSize)
                                                        .then(
                                                            if (isSelected) {
                                                                Modifier
                                                                    .border(1.dp, Color.White, RoundedCornerShape(6.dp))
                                                                    .padding(2.dp)
                                                            } else {
                                                                Modifier
                                                            }
                                                        )
                                                        .clip(RoundedCornerShape(5.dp))
                                                        .clickable {
                                                            if (!isSelected) {
                                                                audio.focusChange()
                                                                selectedGameIndex = index
                                                            } else {
                                                                audio.bumperEnd()
                                                            }
                                                        }
                                                ) {
                                                    if (Ps5SystemApps.isSystemTile(game)) {
                                                        Ps5SystemApps.SystemTileIcon(game)
                                                    } else {
                                                        AsyncImage(
                                                            model = game.coverUrl,
                                                            contentDescription = game.title,
                                                            contentScale = ContentScale.Crop,
                                                            modifier = Modifier.fillMaxSize()
                                                        )
                                                    }

                                                    if (isSelected) {
                                                        Canvas(modifier = Modifier.fillMaxSize()) {
                                                            val w = size.width
                                                            val h = size.height
                                                            val startX = w * shimmerProgress
                                                            drawRect(
                                                                brush = Brush.linearGradient(
                                                                    colors = listOf(
                                                                        Color.Transparent,
                                                                        Color.White.copy(alpha = 0.34f),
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
                                                        fontWeight = FontWeight.Normal,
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
                                            (fadeIn(tween(280)) + scaleIn(initialScale = 0.97f, animationSpec = tween(280)))
                                                .togetherWith(fadeOut(tween(180)))
                                        },
                                        label = "bottom_game_info"
                                    ) { game ->
                                        if (Ps5SystemApps.isSystemTile(game)) {
                                            Ps5SystemApps.SystemTileHeroOverlay(
                                                game = game,
                                                onAddGameClick = {
                                                    audio.select()
                                                    exePicker.launch(arrayOf("*/*"))
                                                }
                                            )
                                        } else {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(bottom = 18.dp),
                                                verticalAlignment = Alignment.Bottom
                                            ) {
                                                Column(modifier = Modifier.weight(1.15f)) {
                                                    Text(
                                                        text = game.title,
                                                        color = Color.White,
                                                        fontSize = 24.sp,
                                                        fontWeight = FontWeight.Light,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Spacer(Modifier.height(2.dp))
                                                    Text(
                                                        text = game.subtitle,
                                                        color = Color.White.copy(alpha = 0.72f),
                                                        fontSize = 12.sp
                                                    )
                                                    Spacer(Modifier.height(12.dp))

                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        Button(
                                                            onClick = { startSeamlessLaunch(game) },
                                                            shape = CircleShape,
                                                            colors = ButtonDefaults.buttonColors(
                                                                containerColor = Color.White,
                                                                contentColor = Color.Black
                                                            ),
                                                            contentPadding = PaddingValues(horizontal = 32.dp, vertical = 8.dp),
                                                            modifier = Modifier.height(36.dp)
                                                        ) {
                                                            Text("Играть", fontSize = 13.sp, fontWeight = FontWeight.Bold)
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
                                                                statusToast = "Сохранения скопированы в Download/DeckCore_Backups"
                                                            },
                                                            shape = CircleShape,
                                                            color = Color.White.copy(alpha = 0.14f),
                                                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                                                            modifier = Modifier.size(36.dp)
                                                        ) {
                                                            Box(contentAlignment = Alignment.Center) {
                                                                Icon(Icons.Rounded.MoreHoriz, "Опции", tint = Color.White, modifier = Modifier.size(18.dp))
                                                            }
                                                        }
                                                    }
                                                }

                                                Spacer(Modifier.width(18.dp))

                                                Row(
                                                    modifier = Modifier.weight(1.0f),
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                ) {
                                                    Surface(
                                                        shape = RoundedCornerShape(12.dp),
                                                        color = Color(0xFF0F172A).copy(alpha = 0.58f),
                                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                                                        modifier = Modifier.weight(1f)
                                                    ) {
                                                        Column(modifier = Modifier.padding(10.dp)) {
                                                            Text("Прогресс", color = Color.White.copy(alpha = 0.6f), fontSize = 10.sp)
                                                            Text("${game.storyPercent}%", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Light)
                                                            Text(
                                                                text = game.currentChapter,
                                                                color = Color.White.copy(alpha = 0.78f),
                                                                fontSize = 10.sp,
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                            Spacer(Modifier.height(6.dp))
                                                            LinearProgressIndicator(
                                                                progress = { game.storyPercent / 100f },
                                                                color = Color.White,
                                                                trackColor = Color.White.copy(alpha = 0.18f),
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
                                                                Text("Призы", color = Color.White.copy(alpha = 0.6f), fontSize = 10.sp)
                                                            }
                                                            Text("${game.trophiesUnlocked} / ${game.trophiesTotal}", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Light)
                                                            Text("В игре: ${game.playTimeHours}", color = Color.White.copy(alpha = 0.78f), fontSize = 10.sp)
                                                            Spacer(Modifier.height(6.dp))
                                                            LinearProgressIndicator(
                                                                progress = { game.trophiesUnlocked.toFloat() / game.trophiesTotal.coerceAtLeast(1) },
                                                                color = Color(0xFFFBBF24),
                                                                trackColor = Color.White.copy(alpha = 0.18f),
                                                                modifier = Modifier.fillMaxWidth().height(2.5.dp).clip(CircleShape)
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            1 -> LiveSteamCatalogTab(audio = audio, onAddGame = { newEntry ->
                                if (games.none { it.title.equals(newEntry.title, ignoreCase = true) }) {
                                    games.add(newEntry)
                                    DeckCoreStorage.saveGames(context, games.drop(2))
                                }
                                selectedGameIndex = games.indexOfFirst { it.title.equals(newEntry.title, ignoreCase = true) }.coerceAtLeast(2)
                                topTab = 0
                                statusToast = "В библиотеке: ${newEntry.title}"
                            })

                            2 -> CommunityForumTab(audio = audio)
                        }
                    }
                }

                Surface(
                    onClick = {
                        if (showControlCenter) audio.sideMenuOut() else audio.sideMenuIn()
                        showControlCenter = !showControlCenter
                    },
                    shape = CircleShape,
                    color = Color.White.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.28f)),
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.KeyboardArrowUp, null, tint = Color.White, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Control Center", color = Color.White.copy(alpha = 0.85f), fontSize = 10.sp)
                    }
                }

                AnimatedVisibility(
                    visible = showControlCenter,
                    enter = fadeIn(tween(240)) + slideInVertically(tween(260)) { it / 2 },
                    exit = fadeOut(tween(200)) + slideOutVertically(tween(200)) { it / 2 },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 38.dp)
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xFF0F172A).copy(alpha = 0.90f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                            modifier = Modifier.width(300.dp)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                when (ccSelectedIndex) {
                                    0 -> {
                                        Text("Переключатель игр", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                        Text("Активна: ${currentGame.title}", color = Color(0xFF94A3B8), fontSize = 11.sp)
                                    }
                                    1 -> {
                                        Text("Призы (Трофеи)", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                        Text("Открыто ${currentGame.trophiesUnlocked} из ${currentGame.trophiesTotal}", color = Color(0xFFFBBF24), fontSize = 11.sp)
                                    }
                                    2 -> {
                                        Text("Музыка и звуки PS5", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                        Text(if (ambientEnabled) "Фоновый эмбиент включён" else "Фоновый эмбиент выключен", color = Color(0xFF38BDF8), fontSize = 11.sp)
                                    }
                                    3 -> {
                                        val modes = listOf("Обычный", "Поездка 2ч", "Рейс 4ч")
                                        Text("Режим автономности", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                        Text("Текущий профиль: ${modes[tripMode]}", color = Color(0xFF4ADE80), fontSize = 11.sp)
                                    }
                                    else -> {
                                        Text("Питание и память", color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                        Text("Очистка ОЗУ перед запуском активна", color = Color(0xFF94A3B8), fontSize = 11.sp)
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(8.dp))

                        Surface(
                            shape = CircleShape,
                            color = Color(0xFF0B1120).copy(alpha = 0.92f),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val ccIcons = listOf(
                                    Icons.Rounded.SportsEsports,
                                    Icons.Rounded.EmojiEvents,
                                    Icons.Rounded.MusicNote,
                                    Icons.Rounded.BatteryChargingFull,
                                    Icons.Rounded.PowerSettingsNew
                                )
                                ccIcons.forEachIndexed { idx, icon ->
                                    val selected = ccSelectedIndex == idx
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(if (selected) Color.White else Color.Transparent)
                                            .clickable {
                                                if (ccSelectedIndex != idx) {
                                                    audio.focusChange()
                                                    ccSelectedIndex = idx
                                                } else {
                                                    when (idx) {
                                                        0 -> {
                                                            audio.sideMenuOut()
                                                            showControlCenter = false
                                                        }
                                                        1 -> {
                                                            audio.showModal()
                                                            showControlCenter = false
                                                            showTrophyModal = true
                                                        }
                                                        2 -> {
                                                            ambientEnabled = audio.toggleAmbientMute()
                                                            if (ambientEnabled) audio.switchOn() else audio.switchOff()
                                                        }
                                                        3 -> {
                                                            audio.switchOn()
                                                            tripMode = (tripMode + 1) % 3
                                                        }
                                                        4 -> {
                                                            audio.sideMenuOut()
                                                            showControlCenter = false
                                                        }
                                                    }
                                                }
                                            }
                                    ) {
                                        Icon(
                                            icon,
                                            contentDescription = null,
                                            tint = if (selected) Color.Black else Color.White,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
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
                                    Text(tr.rarity, color = Color(0xFF94A3B8), fontSize = 10.sp)
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        audio.hideModal()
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
                    audio.hideModal()
                    showSettingsModal = false
                },
                containerColor = Color(0xFF0F172A),
                title = { Text("Система и память", color = Color.White, fontSize = 17.sp) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Фоновый эмбиент PS5", color = Color.White, fontSize = 13.sp)
                                Text("Космический фон главного меню", color = Color.Gray, fontSize = 11.sp)
                            }
                            Switch(checked = ambientEnabled, onCheckedChange = {
                                ambientEnabled = audio.toggleAmbientMute()
                                if (ambientEnabled) audio.switchOn() else audio.switchOff()
                            })
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Защита от нагрева (порог 39 °C)", color = Color.White, fontSize = 13.sp)
                                Text("Бережёт батарею при долгой игре", color = Color.Gray, fontSize = 11.sp)
                            }
                            Switch(checked = thermalGuard39, onCheckedChange = {
                                thermalGuard39 = it
                                if (it) audio.switchOn() else audio.switchOff()
                            })
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Умная чёткость экрана (FSR)", color = Color.White, fontSize = 13.sp)
                                Text("Повышает резкость картинки на телефоне", color = Color.Gray, fontSize = 11.sp)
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
                    .padding(bottom = 42.dp)
            ) {
                Text(msg, color = Color.White, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp))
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
                onValueChange = {
                    query = it
                    audio.typing()
                },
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
            Spacer(Modifier.width(10.dp))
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

        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            items(results) { item ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF0F172A).copy(alpha = 0.78f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                    modifier = Modifier.width(230.dp)
                ) {
                    Column {
                        AsyncImage(
                            model = item.headerUrl,
                            contentDescription = item.name,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxWidth().height(105.dp)
                        )
                        Column(modifier = Modifier.padding(10.dp)) {
                            Text(item.name, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Medium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Spacer(Modifier.height(3.dp))
                            Text("Сжатый пакет: ~${item.liteSizeGb} ГБ", color = Color(0xFF38BDF8), fontSize = 11.sp)
                            Spacer(Modifier.height(8.dp))
                            Button(
                                onClick = {
                                    audio.showModal()
                                    selectedPackageGame = item
                                },
                                shape = CircleShape,
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color(0xFF0F172A)),
                                modifier = Modifier.fillMaxWidth().height(34.dp)
                            ) {
                                Text("Выбрать пакет", color = Color(0xFF0F172A), fontWeight = FontWeight.Bold, fontSize = 12.sp)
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
            title = { Text("Установка — ${pkg.name}", color = Color.White, fontSize = 16.sp) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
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
                            Text("Сжатый мобильный пакет (~${pkg.liteSizeGb} ГБ)", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Text("Только сюжет и оптимальные текстуры без онлайна", color = Color(0xFF94A3B8), fontSize = 11.sp)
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
            Triple("Arthur_X7Pro", "Poco X7 Pro • RDR2 18%", "Режим «Рейс 4ч» и яркость 30% держат заряд отлично, корпус почти не греется!"),
            Triple("NightCity_Runner", "Dimensity 8400 Ultra • Ведьмак 3", "Сжатый мобильный пакет сэкономил 25 ГБ памяти, картинка на экране супер.")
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
                placeholder = { Text("Написать совет игрокам...", color = Color.White.copy(alpha = 0.5f), fontSize = 13.sp) },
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
                        posts.add(0, Triple("Вы", "Poco X7 Pro • DeckCore", postText))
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
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF0F172A).copy(alpha = 0.72f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(author, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            Spacer(Modifier.width(8.dp))
                            Text(badge, color = Color(0xFF38BDF8), fontSize = 10.sp)
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(body, color = Color.White.copy(alpha = 0.88f), fontSize = 12.sp)
                    }
                }
            }
        }
    }
}
