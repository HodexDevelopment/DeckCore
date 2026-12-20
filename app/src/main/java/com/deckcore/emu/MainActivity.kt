package com.deckcore.emu

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.provider.OpenableColumns
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import coil.request.ImageRequest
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
import java.util.*

val SstFontFamily = try {
    FontFamily(
        Font(R.font.sst_light, FontWeight.Light),
        Font(R.font.sst_regular, FontWeight.Normal),
        Font(R.font.sst_medium, FontWeight.Medium),
        Font(R.font.sst_bold, FontWeight.Bold)
    )
} catch (_: Exception) {
    FontFamily.SansSerif
}

data class TrophyItem(
    val id: String,
    val title: String,
    val description: String,
    val tier: String,
    val unlocked: Boolean,
    val unlockedDate: String = ""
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
    val appId: String,
    val title: String,
    val genre: String,
    val sizeGb: String,
    val coverUrl: String,
    val heroUrl: String,
    val releaseDate: String,
    val rating: String,
    val playersCount: String
)

object DeckCoreStorage {
    private const val PREFS_NAME = "deckcore_ps5_prefs"
    private const val KEY_GAMES = "saved_games_v2"
    private const val KEY_STEAM_NAME = "steam_nickname"

    fun loadGames(context: Context): List<GameEntry> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getString(KEY_GAMES, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            val list = mutableListOf<GameEntry>()
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                val tArr = o.optJSONArray("trophies") ?: JSONArray()
                val trophies = mutableListOf<TrophyItem>()
                for (j in 0 until tArr.length()) {
                    val to = tArr.getJSONObject(j)
                    trophies.add(
                        TrophyItem(
                            id = to.optString("id"),
                            title = to.optString("title"),
                            description = to.optString("description"),
                            tier = to.optString("tier", "Bronze"),
                            unlocked = to.optBoolean("unlocked", false),
                            unlockedDate = to.optString("unlockedDate", "")
                        )
                    )
                }
                list.add(
                    GameEntry(
                        id = o.optString("id"),
                        title = o.optString("title"),
                        subtitle = o.optString("subtitle"),
                        coverUrl = o.optString("coverUrl"),
                        heroUrl = o.optString("heroUrl"),
                        exePath = o.optString("exePath"),
                        storyPercent = o.optInt("storyPercent", 0),
                        currentChapter = o.optString("currentChapter", "Готово к запуску"),
                        trophiesUnlocked = o.optInt("trophiesUnlocked", 0),
                        trophiesTotal = o.optInt("trophiesTotal", 0),
                        playTimeHours = o.optString("playTimeHours", "0.0 ч"),
                        trophies = trophies
                    )
                )
            }
            list
        }.getOrDefault(emptyList())
    }

    fun saveGames(context: Context, games: List<GameEntry>) {
        val arr = JSONArray()
        for (g in games) {
            val tArr = JSONArray()
            for (t in g.trophies) {
                tArr.put(
                    JSONObject().apply {
                        put("id", t.id)
                        put("title", t.title)
                        put("description", t.description)
                        put("tier", t.tier)
                        put("unlocked", t.unlocked)
                        put("unlockedDate", t.unlockedDate)
                    }
                )
            }
            arr.put(
                JSONObject().apply {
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
                    put("trophies", tArr)
                }
            )
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).edit().putString(KEY_GAMES, arr.toString()).apply()
    }

    fun getSteamName(context: Context): String {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE).getString(KEY_STEAM_NAME, "DeckCore Player") ?: "DeckCore Player"
    }

    fun openSteamLogin(context: Context) {
        val returnUrl = "https://steamcommunity.com/"
        val openIdUrl = "https://steamcommunity.com/openid/login" +
            "?openid.ns=" + URLEncoder.encode("http://specs.openid.net/auth/2.0", "UTF-8") +
            "&openid.mode=checkid_setup" +
            "&openid.return_to=" + URLEncoder.encode(returnUrl, "UTF-8") +
            "&openid.realm=" + URLEncoder.encode(returnUrl, "UTF-8") +
            "&openid.identity=" + URLEncoder.encode("http://specs.openid.net/auth/2.0/identifier_select", "UTF-8") +
            "&openid.claimed_id=" + URLEncoder.encode("http://specs.openid.net/auth/2.0/identifier_select", "UTF-8")
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(openIdUrl)).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
    }

    fun resolveExeNameAndPath(context: Context, uri: Uri): Pair<String, String> {
        var displayName = ""
        runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) displayName = cursor.getString(idx).orEmpty()
                }
            }
        }
        val pathStr = uri.path.orEmpty()
        if (displayName.isBlank() || displayName.startsWith("msf:", true)) {
            val fromPath = pathStr.substringAfterLast('/').substringAfterLast(':')
            if (fromPath.isNotBlank() && !fromPath.all { it.isDigit() }) {
                displayName = fromPath
            }
        }
        val lower = (displayName + " " + pathStr).lowercase()
        val resolvedPath = when {
            lower.contains("rdr2") || lower.contains("red dead") -> "/storage/emulated/0/Games/RDR2/RDR2.exe"
            lower.contains("gta5") || lower.contains("grand theft") -> "/storage/emulated/0/Games/GTAV/GTA5.exe"
            pathStr.contains("/storage/emulated/0/") -> pathStr.substring(pathStr.indexOf("/storage/emulated/0/"))
            pathStr.contains("primary:") -> "/storage/emulated/0/" + pathStr.substringAfter("primary:")
            displayName.isNotBlank() -> "/storage/emulated/0/Games/$displayName"
            else -> "/storage/emulated/0/Games/RDR2/RDR2.exe"
        }
        val cleanFile = File(resolvedPath).nameWithoutExtension
        val niceTitle = when {
            lower.contains("rdr2") || lower.contains("red dead") -> "Red Dead Redemption 2"
            lower.contains("gta5") || lower.contains("grand theft") -> "Grand Theft Auto V"
            lower.contains("forzahorizon6") || lower.contains("forza horizon 6") -> "Forza Horizon 6"
            lower.contains("cuphead") -> "Cuphead"
            lower.contains("cyberpunk") -> "Cyberpunk 2077"
            cleanFile.isNotBlank() && !cleanFile.startsWith("msf", true) -> cleanFile
            else -> "Red Dead Redemption 2"
        }
        return niceTitle to resolvedPath
    }
}

class Ps5AudioEngine(private val context: Context) {
    private val soundPool: SoundPool
    private val sounds = mutableMapOf<String, Int>()
    private var ambientPlayer: MediaPlayer? = null
    private var isMuted = false

    init {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        soundPool = SoundPool.Builder()
            .setMaxStreams(8)
            .setAudioAttributes(attrs)
            .build()

        val soundKeys = listOf(
            "nav" to listOf("deck_ui_navigation", "navigation"),
            "focus" to listOf("deck_ui_misc_01", "deck_ui_focus_change", "focus"),
            "select" to listOf("deck_ui_into_game_detail", "deck_ui_confirmation", "confirmation"),
            "detail" to listOf("deck_ui_into_game_detail", "deck_ui_show_modal", "show_modal"),
            "back" to listOf("deck_ui_out_of_game_detail", "deck_ui_hide_modal", "hide_modal"),
            "tab" to listOf("deck_ui_tab_transition_01", "tab_transition"),
            "launch" to listOf("deck_ui_launch_game", "launch_game"),
            "toast" to listOf("deck_ui_toast", "toast"),
            "trophy" to listOf("deck_ui_achievement_unlocked", "achievement_unlocked")
        )
        for ((key, candidates) in soundKeys) {
            for (resName in candidates) {
                val resId = context.resources.getIdentifier(resName, "raw", context.packageName)
                if (resId != 0) {
                    sounds[key] = soundPool.load(context, resId, 1)
                    break
                }
            }
        }
    }

    fun startAmbient() {
        if (isMuted) return
        runCatching {
            if (ambientPlayer == null) {
                val resId = context.resources.getIdentifier("ambient", "raw", context.packageName)
                if (resId != 0) {
                    ambientPlayer = MediaPlayer.create(context, resId)?.apply {
                        isLooping = true
                        setVolume(0.28f, 0.28f)
                        start()
                    }
                }
            } else if (ambientPlayer?.isPlaying == false) {
                ambientPlayer?.start()
            }
        }
    }

    fun pauseAmbient() {
        runCatching {
            if (ambientPlayer?.isPlaying == true) ambientPlayer?.pause()
        }
    }

    fun setMuted(muted: Boolean) {
        isMuted = muted
        if (muted) pauseAmbient() else startAmbient()
    }

    fun play(key: String) {
        if (isMuted) return
        val id = sounds[key] ?: return
        soundPool.play(id, 0.85f, 0.85f, 1, 0, 1.0f)
    }

    fun release() {
        runCatching {
            ambientPlayer?.stop()
            ambientPlayer?.release()
            ambientPlayer = null
            soundPool.release()
        }
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    background = Color(0xFF050811),
                    surface = Color(0xFF0B1120),
                    primary = Color(0xFF0070D1),
                    onBackground = Color.White,
                    onSurface = Color.White
                )
            ) {
                DeckCorePS5Shell()
            }
        }
    }
}

@Composable
fun DeckCorePS5Shell() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val audio = remember { Ps5AudioEngine(context) }

    DisposableEffect(Unit) {
        audio.startAmbient()
        onDispose { audio.release() }
    }

    val games = remember {
        mutableStateListOf<GameEntry>().apply {
            addAll(Ps5SystemApps.getSystemTiles())
            addAll(DeckCoreStorage.loadGames(context))
        }
    }

    var selectedGameIndex by remember { mutableIntStateOf(if (games.size > 2) 2 else 0) }
    var topTab by remember { mutableIntStateOf(0) }
    var showControlCenter by remember { mutableStateOf(false) }
    var showTrophyModal by remember { mutableStateOf(false) }
    var showSettingsModal by remember { mutableStateOf(false) }
    var validationReport by remember { mutableStateOf<ValidationReport?>(null) }
    var launchingGame by remember { mutableStateOf<GameEntry?>(null) }
    var statusToast by remember { mutableStateOf<String?>(null) }
    var isAudioMuted by remember { mutableStateOf(false) }
    var steamUserName by remember { mutableStateOf(DeckCoreStorage.getSteamName(context)) }

    var currentTime by remember { mutableStateOf(SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())) }
    LaunchedEffect(Unit) {
        while (true) {
            currentTime = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
            delay(15000L)
        }
    }

    LaunchedEffect(statusToast) {
        if (statusToast != null) {
            delay(3200L)
            statusToast = null
        }
    }

    fun startSeamlessLaunch(game: GameEntry) {
        audio.play("launch")
        launchingGame = game
        scope.launch {
            delay(2400L)
            audio.pauseAmbient()
            launchingGame = null
            val intent = Intent(context, DeckCoreEngineActivity::class.java).apply {
                putExtra("GAME_TITLE", game.title)
                putExtra("GAME_EXE_PATH", game.exePath)
            }
            context.startActivity(intent)
        }
    }

    val exePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val (niceTitle, resolvedPath) = DeckCoreStorage.resolveExeNameAndPath(context, uri)
            val appId = when {
                niceTitle.contains("Red Dead", true) -> "1174180"
                niceTitle.contains("Grand Theft", true) -> "271590"
                niceTitle.contains("Cuphead", true) -> "268910"
                niceTitle.contains("Cyberpunk", true) -> "1091500"
                else -> "1174180"
            }
            val coverUrl = if (appId == "268910") {
                "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/268910/header.jpg"
            } else {
                "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/$appId/library_600x900.jpg"
            }
            val heroUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/$appId/library_hero.jpg"

            val newEntry = GameEntry(
                id = appId,
                title = niceTitle,
                subtitle = "PS5 Quality Lite • 30 FPS Vulkan",
                coverUrl = coverUrl,
                heroUrl = heroUrl,
                exePath = resolvedPath,
                storyPercent = 0,
                currentChapter = if (niceTitle.contains("Red Dead", true)) "Пролог: Колтер" else "Готово к запуску",
                trophiesUnlocked = 0,
                trophiesTotal = 44,
                playTimeHours = "0.0 ч",
                trophies = emptyList()
            )
            val existingIdx = games.indexOfFirst { it.title.equals(niceTitle, ignoreCase = true) }
            if (existingIdx >= 2) {
                games[existingIdx] = newEntry
                selectedGameIndex = existingIdx
            } else {
                games.add(newEntry)
                selectedGameIndex = games.lastIndex
            }
            DeckCoreStorage.saveGames(context, games.drop(2))
            audio.play("toast")
            statusToast = "Добавлено: $niceTitle"
        }
    }

    val activeGame = games.getOrElse(selectedGameIndex) { games.first() }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF050811))
    ) {
        AsyncImage(
            model = ImageRequest.Builder(context)
                .data(activeGame.heroUrl)
                .crossfade(500)
                .build(),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color(0xCC050811),
                        0.38f to Color(0x66050811),
                        0.72f to Color(0xD9050811),
                        1.0f to Color(0xFA050811)
                    )
                )
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0.0f to Color(0xE6050811),
                        0.55f to Color(0x66050811),
                        1.0f to Color(0x33050811)
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 28.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(24.dp)
                ) {
                    val tabs = listOf("Игры", "Мультимедиа", "Каталог", "Форум")
                    tabs.forEachIndexed { idx, label ->
                        val selected = topTab == idx
                        Text(
                            text = label,
                            fontFamily = SstFontFamily,
                            fontSize = 18.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                            color = if (selected) Color.White else Color.White.copy(alpha = 0.55f),
                            modifier = Modifier.clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                audio.play("tab")
                                topTab = idx
                            }
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    IconButton(
                        onClick = {
                            audio.play("select")
                            exePicker.launch(arrayOf("*/*"))
                        },
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.10f))
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Добавить игру", tint = Color.White, modifier = Modifier.size(18.dp))
                    }

                    IconButton(
                        onClick = {
                            audio.play("detail")
                            showSettingsModal = true
                        },
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.10f))
                    ) {
                        Icon(Icons.Rounded.Settings, contentDescription = "Настройки", tint = Color.White, modifier = Modifier.size(18.dp))
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.10f))
                            .clickable {
                                audio.play("select")
                                DeckCoreStorage.openSteamLogin(context)
                            }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF0070D1)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Person, contentDescription = null, tint = Color.White, modifier = Modifier.size(14.dp))
                        }
                        Text(
                            text = steamUserName,
                            fontFamily = SstFontFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White
                        )
                    }

                    Text(
                        text = currentTime,
                        fontFamily = SstFontFamily,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            when (topTab) {
                0, 1 -> {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        itemsIndexed(games) { index, item ->
                            val isSelected = index == selectedGameIndex
                            val tileSize by animateDpAsState(
                                targetValue = if (isSelected) 76.dp else 56.dp,
                                animationSpec = tween(220, easing = FastOutSlowInEasing),
                                label = "tileSize"
                            )
                            val shape = RoundedCornerShape(6.dp)
                            Box(
                                modifier = Modifier
                                    .size(tileSize)
                                    .clip(shape)
                                    .background(Color(0xFF101829))
                                    .border(
                                        width = if (isSelected) 1.5.dp else 1.dp,
                                        color = if (isSelected) Color.White else Color.White.copy(alpha = 0.18f),
                                        shape = shape
                                    )
                                    .clickable {
                                        if (selectedGameIndex != index) {
                                            audio.play("focus")
                                            selectedGameIndex = index
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                if (Ps5SystemApps.isSystemTile(item)) {
                                    Ps5SystemApps.SystemTileIcon(game = item, isSelected = isSelected)
                                } else {
                                    AsyncImage(
                                        model = item.coverUrl,
                                        contentDescription = item.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    if (Ps5SystemApps.isSystemTile(activeGame)) {
                        Ps5SystemApps.SystemTileHeroOverlay(
                            game = activeGame,
                            onAddGameClick = { exePicker.launch(arrayOf("*/*")) }
                        )
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 18.dp),
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = activeGame.title,
                                    fontFamily = SstFontFamily,
                                    fontSize = 30.sp,
                                    fontWeight = FontWeight.Light,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = activeGame.subtitle,
                                    fontFamily = SstFontFamily,
                                    fontSize = 13.sp,
                                    color = Color.White.copy(alpha = 0.72f)
                                )
                                Spacer(modifier = Modifier.height(14.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Button(
                                        onClick = { startSeamlessLaunch(activeGame) },
                                        shape = CircleShape,
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color.White,
                                            contentColor = Color.Black
                                        ),
                                        contentPadding = PaddingValues(horizontal = 32.dp, vertical = 11.dp)
                                    ) {
                                        Text(
                                            text = "Играть",
                                            fontFamily = SstFontFamily,
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }

                                    IconButton(
                                        onClick = {
                                            audio.play("detail")
                                            validationReport = GameIntegrityValidator.validateGameDirectory(activeGame.exePath)
                                        },
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = 0.14f))
                                            .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                                    ) {
                                        Icon(Icons.Rounded.MoreHoriz, contentDescription = "Проверить файлы", tint = Color.White)
                                    }
                                }
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color(0xB30F172A),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.15f)),
                                    modifier = Modifier
                                        .width(205.dp)
                                        .clickable {
                                            audio.play("detail")
                                            showTrophyModal = true
                                        }
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text("Прогресс", fontFamily = SstFontFamily, fontSize = 11.sp, color = Color.White.copy(alpha = 0.6f))
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text("${activeGame.storyPercent}% • ${activeGame.currentChapter}", fontFamily = SstFontFamily, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = Color(0xB30F172A),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.15f)),
                                    modifier = Modifier
                                        .width(185.dp)
                                        .clickable {
                                            audio.play("detail")
                                            showTrophyModal = true
                                        }
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text("Призы", fontFamily = SstFontFamily, fontSize = 11.sp, color = Color.White.copy(alpha = 0.6f))
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text("${activeGame.trophiesUnlocked}/${activeGame.trophiesTotal} • ${activeGame.playTimeHours}", fontFamily = SstFontFamily, fontSize = 13.sp, fontWeight = FontWeight.Medium, color = Color.White)
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    LiveSteamCatalogTab(
                        audio = audio,
                        onAddGame = { newEntry ->
                            val exists = games.any { it.id == newEntry.id || it.title.equals(newEntry.title, ignoreCase = true) }
                            if (exists) {
                                audio.play("toast")
                                statusToast = "Уже в библиотеке: ${newEntry.title}"
                            } else {
                                games.add(newEntry)
                                DeckCoreStorage.saveGames(context, games.drop(2))
                                selectedGameIndex = games.lastIndex
                                topTab = 0
                                audio.play("toast")
                                statusToast = "Добавлено: ${newEntry.title}"
                            }
                        }
                    )
                }

                3 -> {
                    CommunityForumTab(audio = audio, userName = steamUserName)
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.12f))
                        .clickable {
                            audio.play("detail")
                            showControlCenter = !showControlCenter
                        }
                        .padding(horizontal = 18.dp, vertical = 5.dp)
                ) {
                    Text(
                        text = "PS • Центр управления",
                        fontFamily = SstFontFamily,
                        fontSize = 11.sp,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
            }
        }

        if (showControlCenter) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xCC04070F))
                    .clickable {
                        audio.play("back")
                        showControlCenter = false
                    },
                contentAlignment = Alignment.BottomCenter
            ) {
                Surface(
                    shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                    color = Color(0xF0101829),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(enabled = false) {}
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text("Центр управления DeckCore", fontFamily = SstFontFamily, fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Button(
                                onClick = {
                                    isAudioMuted = !isAudioMuted
                                    audio.setMuted(isAudioMuted)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.14f))
                            ) {
                                Text(if (isAudioMuted) "Звук: Выкл" else "Звук: Вкл", color = Color.White)
                            }
                            Button(
                                onClick = {
                                    showControlCenter = false
                                    showTrophyModal = true
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.14f))
                            ) {
                                Text("Призы", color = Color.White)
                            }
                            Button(
                                onClick = {
                                    showControlCenter = false
                                    showSettingsModal = true
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color.White.copy(alpha = 0.14f))
                            ) {
                                Text("Настройки", color = Color.White)
                            }
                        }
                    }
                }
            }
        }

        if (showTrophyModal) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xD904070F))
                    .clickable {
                        audio.play("back")
                        showTrophyModal = false
                    },
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color(0xFF0E1628),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                    modifier = Modifier
                        .fillMaxWidth(0.75f)
                        .clickable(enabled = false) {}
                ) {
                    Column(modifier = Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Призы • ${activeGame.title}", fontFamily = SstFontFamily, fontSize = 20.sp, fontWeight = FontWeight.Light, color = Color.White)
                        Text("Прогресс: ${activeGame.trophiesUnlocked} из ${activeGame.trophiesTotal}", fontFamily = SstFontFamily, fontSize = 13.sp, color = Color.White.copy(alpha = 0.7f))
                        Text("Достижения разблокируются автоматически во время прохождения через DeckCore Engine.", fontFamily = SstFontFamily, fontSize = 13.sp, color = Color.White.copy(alpha = 0.85f))
                        Button(
                            onClick = {
                                audio.play("back")
                                showTrophyModal = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black)
                        ) {
                            Text("Закрыть", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        if (showSettingsModal) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xD904070F))
                    .clickable {
                        audio.play("back")
                        showSettingsModal = false
                    },
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color(0xFF0E1628),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                    modifier = Modifier
                        .fillMaxWidth(0.75f)
                        .clickable(enabled = false) {}
                ) {
                    Column(modifier = Modifier.padding(22.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Text("Настройки системы DeckCore", fontFamily = SstFontFamily, fontSize = 20.sp, fontWeight = FontWeight.Light, color = Color.White)
                        Text("Профиль графики: PS5 Quality Lite (30 FPS • High Textures • FSR 2.0)", fontFamily = SstFontFamily, fontSize = 13.sp, color = Color.White.copy(alpha = 0.85f))
                        Text("Режим памяти: Zero-RAM (полная выгрузка интерфейса при старте игры)", fontFamily = SstFontFamily, fontSize = 13.sp, color = Color.White.copy(alpha = 0.85f))
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Button(
                                onClick = {
                                    if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.R && !Environment.isExternalStorageManager()) {
                                        runCatching {
                                            val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION, Uri.parse("package:${context.packageName}"))
                                            context.startActivity(intent)
                                        }
                                    } else {
                                        statusToast = "Доступ ко всем файлам уже выдан"
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0070D1))
                            ) {
                                Text("Доступ к файлам", color = Color.White)
                            }
                            Button(
                                onClick = {
                                    audio.play("back")
                                    showSettingsModal = false
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black)
                            ) {
                                Text("Готово", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }

        validationReport?.let { report ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xE004070F))
                    .clickable {
                        audio.play("back")
                        validationReport = null
                    },
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = Color(0xFF0E1628),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                    modifier = Modifier
                        .fillMaxWidth(0.76f)
                        .fillMaxHeight(0.78f)
                        .clickable(enabled = false) {}
                ) {
                    Column(modifier = Modifier.padding(20.dp)) {
                        Text("Отчёт проверки файлов", fontFamily = SstFontFamily, fontSize = 20.sp, fontWeight = FontWeight.Light, color = Color.White)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(report.summary, fontFamily = SstFontFamily, fontSize = 12.sp, color = Color(0xFF60A5FA))
                        Spacer(modifier = Modifier.height(10.dp))
                        LazyColumn(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(report.files) { item ->
                                Text(
                                    text = "${if (item.isValid) "[OK]" else "[!]"} ${item.fileName} — ${item.detail} [${item.sha256Preview}]",
                                    fontFamily = SstFontFamily,
                                    fontSize = 12.sp,
                                    color = if (item.isValid) Color(0xFF6EE7B7) else Color(0xFFFCA5A5)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Button(
                            onClick = {
                                audio.play("back")
                                validationReport = null
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black)
                        ) {
                            Text("Закрыть", fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        launchingGame?.let { splashGame ->
            Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
                AsyncImage(
                    model = splashGame.heroUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        statusToast?.let { msg ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = 56.dp, end = 24.dp),
                contentAlignment = Alignment.TopEnd
            ) {
                Surface(
                    shape = CircleShape,
                    color = Color.White,
                    shadowElevation = 8.dp
                ) {
                    Text(
                        text = msg,
                        fontFamily = SstFontFamily,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun LiveSteamCatalogTab(audio: Ps5AudioEngine, onAddGame: (GameEntry) -> Unit) {
    val catalog = remember {
        listOf(
            StoreEntry(
                appId = "1174180",
                title = "Red Dead Redemption 2",
                genre = "Открытый мир • Вестерн",
                sizeGb = "72.5 ГБ",
                coverUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/1174180/library_600x900.jpg",
                heroUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/1174180/library_hero.jpg",
                releaseDate = "2019",
                rating = "97%",
                playersCount = "128 400 в сети"
            ),
            StoreEntry(
                appId = "271590",
                title = "Grand Theft Auto V",
                genre = "Экшен • Открытый мир",
                sizeGb = "68.0 ГБ",
                coverUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/271590/library_600x900.jpg",
                heroUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/271590/library_hero.jpg",
                releaseDate = "2015",
                rating = "94%",
                playersCount = "184 200 в сети"
            ),
            StoreEntry(
                appId = "268910",
                title = "Cuphead & The Delicious Last Course",
                genre = "Платформер • Run & Gun",
                sizeGb = "4.2 ГБ",
                coverUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/268910/header.jpg",
                heroUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/268910/library_hero.jpg",
                releaseDate = "2017",
                rating = "96%",
                playersCount = "14 900 в сети"
            )
        )
    }

    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 12.dp)
    ) {
        items(catalog) { item ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0xCC0E1628),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                modifier = Modifier.width(260.dp)
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    AsyncImage(
                        model = item.coverUrl,
                        contentDescription = item.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(130.dp)
                            .clip(RoundedCornerShape(8.dp))
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(item.title, fontFamily = SstFontFamily, fontSize = 15.sp, fontWeight = FontWeight.Medium, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text("${item.genre} • ${item.sizeGb}", fontFamily = SstFontFamily, fontSize = 11.sp, color = Color.White.copy(alpha = 0.65f))
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = {
                            audio.play("select")
                            val defaultExe = when (item.appId) {
                                "1174180" -> "/storage/emulated/0/Games/RDR2/RDR2.exe"
                                "271590" -> "/storage/emulated/0/Games/GTAV/GTA5.exe"
                                else -> "/storage/emulated/0/Games/${item.title}/${item.title}.exe"
                            }
                            onAddGame(
                                GameEntry(
                                    id = item.appId,
                                    title = item.title,
                                    subtitle = "PS5 Quality Lite • ${item.sizeGb}",
                                    coverUrl = item.coverUrl,
                                    heroUrl = item.heroUrl,
                                    exePath = defaultExe,
                                    storyPercent = 0,
                                    currentChapter = "Готово к запуску",
                                    trophiesUnlocked = 0,
                                    trophiesTotal = 44,
                                    playTimeHours = "0.0 ч",
                                    trophies = emptyList()
                                )
                            )
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Выбрать пакет", fontFamily = SstFontFamily, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun CommunityForumTab(audio: Ps5AudioEngine, userName: String) {
    val posts = remember {
        mutableStateListOf(
            "HodexDevelopment • Poco X7 Pro (Dimensity 8400 Ultra): Профиль PS5 Quality Lite даёт ровные 30 FPS в Прологе RDR2 на Vulkan!",
            "Arthur_Morgan_RU • 64% сюжета • Закат в Валентайне с высокими текстурами и FSR 2.0 выглядит как на PS5."
        )
    }
    var draft by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 8.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = it },
                placeholder = { Text("Поделиться настройками FPS или отзывом...", fontSize = 12.sp) },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = {
                    if (draft.isNotBlank()) {
                        audio.play("toast")
                        posts.add(0, "$userName • Poco X7 Pro: ${draft.trim()}")
                        draft = ""
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black)
            ) {
                Text("Опубликовать", fontWeight = FontWeight.Bold)
            }
        }

        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.height(170.dp)) {
            items(posts) { post ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xB30E1628),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = post,
                        fontFamily = SstFontFamily,
                        fontSize = 12.sp,
                        color = Color.White,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }
    }
}
