package com.deckcore.emu

import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.delay
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

val SstFontFamily = FontFamily.SansSerif

data class TrophyItem(
    val id: String,
    val title: String,
    val description: String,
    val tier: String,
    val unlocked: Boolean,
    val rarityPercent: String = "12.4%"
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
    val id: String,
    val title: String,
    val genre: String,
    val sizeInfo: String,
    val coverUrl: String,
    val heroUrl: String,
    val exeHint: String
)

object DeckCoreStorage {
    private const val PREF_NAME = "deckcore_library_v2"
    private const val KEY_GAMES = "saved_games_json"

    fun loadGames(context: Context): List<GameEntry> {
        val raw = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(KEY_GAMES, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            List(arr.length()) { i ->
                val obj = arr.getJSONObject(i)
                GameEntry(
                    id = obj.optString("id", "game_$i"),
                    title = obj.optString("title", "PC Game"),
                    subtitle = obj.optString("subtitle", "Готово к запуску"),
                    coverUrl = obj.optString("coverUrl", ""),
                    heroUrl = obj.optString("heroUrl", ""),
                    exePath = obj.optString("exePath", ""),
                    storyPercent = obj.optInt("storyPercent", 0),
                    currentChapter = obj.optString("currentChapter", "Готово к запуску"),
                    trophiesUnlocked = obj.optInt("trophiesUnlocked", 0),
                    trophiesTotal = obj.optInt("trophiesTotal", 12),
                    playTimeHours = obj.optString("playTimeHours", "0.0 ч"),
                    trophies = emptyList()
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveGames(context: Context, games: List<GameEntry>) {
        val arr = JSONArray()
        games.forEach { g ->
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
            .edit()
            .putString(KEY_GAMES, arr.toString())
            .apply()
    }
}

class Ps5AudioEngine(private val context: Context) {
    private val soundPool: SoundPool
    private val soundMap = mutableMapOf<String, Int>()
    private var ambientPlayer: MediaPlayer? = null

    init {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        soundPool = SoundPool.Builder()
            .setMaxStreams(6)
            .setAudioAttributes(attrs)
            .build()

        val names = listOf(
            "deck_ui_navigation",
            "deck_ui_tab_transition_01",
            "deck_ui_show_modal",
            "deck_ui_hide_modal",
            "deck_ui_into_game_detail",
            "deck_ui_launch_game",
            "deck_ui_toast"
        )
        names.forEach { name ->
            val resId = context.resources.getIdentifier(name, "raw", context.packageName)
            if (resId != 0) {
                soundMap[name] = soundPool.load(context, resId, 1)
            }
        }
    }

    private fun play(name: String, volume: Float = 0.85f) {
        val id = soundMap[name] ?: return
        soundPool.play(id, volume, volume, 1, 0, 1.0f)
    }

    fun focusChange() = play("deck_ui_navigation", 0.75f)
    fun focusMove() = focusChange()
    fun tabChange() = play("deck_ui_tab_transition_01", 0.8f)
    fun tabSwitch() = tabChange()
    fun showModal() = play("deck_ui_show_modal", 0.85f)
    fun hideModal() = play("deck_ui_hide_modal", 0.8f)
    fun intoDetail() = play("deck_ui_into_game_detail", 0.9f)
    fun launchGame() = play("deck_ui_launch_game", 1.0f)
    fun toast() = play("deck_ui_toast", 0.8f)

    fun startAmbient() {
        if (ambientPlayer != null) return
        val resId = context.resources.getIdentifier("ambient", "raw", context.packageName)
        if (resId != 0) {
            ambientPlayer = MediaPlayer.create(context, resId)?.apply {
                isLooping = true
                setVolume(0.32f, 0.32f)
                start()
            }
        }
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
    private var audioEngine: Ps5AudioEngine? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val engine = Ps5AudioEngine(this)
        audioEngine = engine
        engine.startAmbient()

        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
                DeckCorePS5Shell(
                    audio = engine,
                    onTrimMemoryForGame = {
                        engine.release()
                        audioEngine = null
                        finish()
                    }
                )
            }
        }
    }

    override fun onDestroy() {
        audioEngine?.release()
        super.onDestroy()
    }
}

@Composable
fun DeckCorePS5Shell(
    audio: Ps5AudioEngine,
    onTrimMemoryForGame: () -> Unit
) {
    val context = LocalContext.current
    var topTab by remember { mutableIntStateOf(0) }
    var selectedGameIndex by remember { mutableIntStateOf(0) }
    var showTrophiesModal by remember { mutableStateOf(false) }
    var showSettingsModal by remember { mutableStateOf(false) }
    var showGameMenu by remember { mutableStateOf(false) }
    var validationReport by remember { mutableStateOf<ValidationReport?>(null) }
    var launchingGame by remember { mutableStateOf<GameEntry?>(null) }
    var clockText by remember { mutableStateOf("12:30") }
    var steamNick by remember { mutableStateOf(DeckCoreEngineBridge.getSteamNickname(context)) }

    LaunchedEffect(Unit) {
        val fmt = SimpleDateFormat("HH:mm", Locale.getDefault())
        while (true) {
            clockText = fmt.format(Date())
            delay(15_000L)
        }
    }

    val games = remember {
        mutableStateListOf<GameEntry>().apply {
            addAll(Ps5SystemApps.getSystemTiles())
            addAll(DeckCoreStorage.loadGames(context))
        }
    }

    val exePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            val resolved = DeckCoreEngineBridge.resolveExeFromUri(context, uri)
            val existingIdx = games.indexOfFirst { it.id == resolved.id }
            if (existingIdx >= 0) {
                games[existingIdx] = resolved
                selectedGameIndex = existingIdx
            } else {
                games.add(resolved)
                selectedGameIndex = games.lastIndex
            }
            DeckCoreStorage.saveGames(context, games.drop(2))
            audio.toast()
            Toast.makeText(context, "Добавлено: ${resolved.title}", Toast.LENGTH_SHORT).show()
        }
    }

    val currentGame = games.getOrElse(selectedGameIndex) { games.first() }

    LaunchedEffect(launchingGame) {
        val target = launchingGame ?: return@LaunchedEffect
        audio.launchGame()
        delay(2400L)
        DeckCoreEngineBridge.launchGameEngine(context, target.title, target.exePath)
        onTrimMemoryForGame()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF060913))
    ) {
        AsyncImage(
            model = currentGame.heroUrl,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        listOf(
                            Color(0xB3050811),
                            Color(0x55050811),
                            Color(0xEE050811)
                        )
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 24.dp, vertical = 12.dp)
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
                    listOf("Игры", "Мультимедиа", "Каталог", "Сообщество").forEachIndexed { idx, label ->
                        val active = topTab == idx
                        DeckCoreText(
                            text = label,
                            fontSize = 18.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                            color = if (active) Color.White else Color(0x99FFFFFF),
                            isSelected = active,
                            modifier = Modifier.clickable {
                                if (topTab != idx) {
                                    topTab = idx
                                    audio.tabSwitch()
                                }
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
                            audio.showModal()
                            exePicker.launch(arrayOf("*/*"))
                        },
                        modifier = Modifier
                            .size(36.dp)
                            .background(Color(0x33FFFFFF), CircleShape)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Добавить игру", tint = Color.White)
                    }

                    IconButton(
                        onClick = {
                            audio.intoDetail()
                            showTrophiesModal = true
                        },
                        modifier = Modifier
                            .size(36.dp)
                            .background(Color(0x33FFFFFF), CircleShape)
                    ) {
                        Icon(Icons.Rounded.EmojiEvents, contentDescription = "Призы", tint = Color(0xFFFFD54F))
                    }

                    IconButton(
                        onClick = {
                            audio.intoDetail()
                            showSettingsModal = true
                        },
                        modifier = Modifier
                            .size(36.dp)
                            .background(Color(0x33FFFFFF), CircleShape)
                    ) {
                        Icon(Icons.Rounded.Settings, contentDescription = "Настройки", tint = Color.White)
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color(0x332979FF))
                            .clickable {
                                audio.showModal()
                                DeckCoreEngineBridge.openSteamLogin(context)
                            }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .background(Color(0xFF2979FF), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.Person,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                        DeckCoreText(
                            text = steamNick,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White
                        )
                    }

                    DeckCoreText(
                        text = clockText,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color.White
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            when (topTab) {
                0 -> {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        contentPadding = PaddingValues(vertical = 4.dp)
                    ) {
                        itemsIndexed(games) { index, item ->
                            val isFocused = index == selectedGameIndex
                            val scale by animateFloatAsState(
                                targetValue = if (isFocused) 1.06f else 0.94f,
                                animationSpec = tween(180),
                                label = "tileScale"
                            )
                            val tileSize = if (isFocused) 104.dp else 78.dp

                            Box(
                                modifier = Modifier
                                    .size(tileSize)
                                    .scale(scale)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0xFF141B2D))
                                    .border(
                                        width = if (isFocused) 2.dp else 1.dp,
                                        color = if (isFocused) Color.White else Color(0x33FFFFFF),
                                        shape = RoundedCornerShape(6.dp)
                                    )
                                    .clickable {
                                        if (selectedGameIndex != index) {
                                            selectedGameIndex = index
                                            audio.focusMove()
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                if (Ps5SystemApps.isSystemTile(item)) {
                                    Ps5SystemApps.SystemTileIcon(item)
                                } else {
                                    AsyncImage(
                                        model = DeckCoreEngineBridge.getSafeSteamCoverUrl(item.id, item.coverUrl),
                                        contentDescription = item.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    if (Ps5SystemApps.isSystemTile(currentGame)) {
                        Ps5SystemApps.SystemTileHeroOverlay(
                            game = currentGame,
                            onAddGameClick = { exePicker.launch(arrayOf("*/*")) }
                        )
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 14.dp),
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                DeckCoreText(
                                    text = currentGame.title,
                                    fontSize = 30.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                DeckCoreText(
                                    text = currentGame.subtitle,
                                    fontSize = 14.sp,
                                    color = Color(0xCCFFFFFF)
                                )
                                Spacer(modifier = Modifier.height(14.dp))

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Button(
                                        onClick = { launchingGame = currentGame },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color.White,
                                            contentColor = Color.Black
                                        ),
                                        shape = RoundedCornerShape(24.dp),
                                        contentPadding = PaddingValues(horizontal = 32.dp, vertical = 12.dp)
                                    ) {
                                        DeckCoreText(
                                            text = "Играть",
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color.Black
                                        )
                                    }

                                    Box {
                                        IconButton(
                                            onClick = {
                                                audio.showModal()
                                                showGameMenu = true
                                            },
                                            modifier = Modifier
                                                .size(46.dp)
                                                .background(Color(0x33FFFFFF), CircleShape)
                                        ) {
                                            Icon(
                                                Icons.Rounded.MoreHoriz,
                                                contentDescription = "Параметры игры",
                                                tint = Color.White
                                            )
                                        }

                                        DropdownMenu(
                                            expanded = showGameMenu,
                                            onDismissRequest = { showGameMenu = false }
                                        ) {
                                            DropdownMenuItem(
                                                text = { Text("Проверить целостность (SHA-256)") },
                                                onClick = {
                                                    showGameMenu = false
                                                    audio.intoDetail()
                                                    val dir = File(currentGame.exePath).parentFile
                                                        ?: File("/storage/emulated/0/Games/RDR2")
                                                    validationReport = GameIntegrityValidator.validateGameDirectory(dir)
                                                }
                                            )
                                            DropdownMenuItem(
                                                text = { Text("Удалить из библиотеки") },
                                                onClick = {
                                                    showGameMenu = false
                                                    if (selectedGameIndex >= 2) {
                                                        games.removeAt(selectedGameIndex)
                                                        selectedGameIndex = (selectedGameIndex - 1).coerceAtLeast(0)
                                                        DeckCoreStorage.saveGames(context, games.drop(2))
                                                    }
                                                }
                                            )
                                        }
                                    }
                                }
                            }

                            Surface(
                                color = Color(0x660D1322),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, Color(0x33FFFFFF))
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    DeckCoreText(
                                        text = "Прогресс: ${currentGame.storyPercent}% • ${currentGame.currentChapter}",
                                        fontSize = 13.sp,
                                        color = Color.White
                                    )
                                    DeckCoreText(
                                        text = "Призы: ${currentGame.trophiesUnlocked}/${currentGame.trophiesTotal} • Время: ${currentGame.playTimeHours}",
                                        fontSize = 12.sp,
                                        color = Color(0xB3FFFFFF)
                                    )
                                }
                            }
                        }
                    }
                }

                1 -> {
                    Ps5SystemApps.SystemTileHeroOverlay(
                        game = games[1],
                        onAddGameClick = { exePicker.launch(arrayOf("*/*")) }
                    )
                }

                2 -> {
                    LiveSteamCatalogTab(
                        audio = audio,
                        onAddGame = { newEntry ->
                            if (games.none { it.id == newEntry.id }) {
                                games.add(newEntry)
                                DeckCoreStorage.saveGames(context, games.drop(2))
                            }
                            selectedGameIndex = games.indexOfFirst { it.id == newEntry.id }.coerceAtLeast(0)
                            topTab = 0
                            audio.toast()
                        }
                    )
                }

                3 -> {
                    CommunityForumTab(steamNick = steamNick)
                }
            }
        }

        if (showTrophiesModal) {
            AlertDialog(
                onDismissRequest = {
                    audio.hideModal()
                    showTrophiesModal = false
                },
                containerColor = Color(0xFF101726),
                title = {
                    Text("Призы • ${currentGame.title}", color = Color.White, fontWeight = FontWeight.Bold)
                },
                text = {
                    Text(
                        "Достижения разблокируются во время прохождения. Прогресс: ${currentGame.trophiesUnlocked} из ${currentGame.trophiesTotal}.",
                        color = Color(0xCCFFFFFF)
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        audio.hideModal()
                        showTrophiesModal = false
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
                containerColor = Color(0xFF101726),
                title = {
                    Text("Настройки DeckCore • Poco X7 Pro", color = Color.White, fontWeight = FontWeight.Bold)
                },
                text = {
                    Text(
                        "Профиль графики: PS5 Quality Lite (Текстуры High, Свет/Тени Medium, FSR 2.0 Quality, лимит 30 FPS).\nРежим памяти: Zero-RAM (выгрузка UI при старте игры).",
                        color = Color(0xCCFFFFFF)
                    )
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

        validationReport?.let { report ->
            AlertDialog(
                onDismissRequest = {
                    audio.hideModal()
                    validationReport = null
                },
                containerColor = Color(0xFF101726),
                title = {
                    Text(
                        if (report.isHealthy) "Целостность подтверждена" else "Отчёт проверки файлов",
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    LazyColumn(modifier = Modifier.heightIn(max = 260.dp)) {
                        item {
                            Text("Папка: ${report.resolvedRootPath}", color = Color(0x99FFFFFF), fontSize = 12.sp)
                            Spacer(modifier = Modifier.height(8.dp))
                        }
                        items(report.items) { item ->
                            Text(
                                text = "${if (item.ok) "[OK]" else "[!]"} ${item.relativePath} — ${item.status}",
                                color = if (item.ok) Color(0xFF81C784) else Color(0xFFE57373),
                                fontSize = 12.sp
                            )
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        audio.hideModal()
                        validationReport = null
                    }) {
                        Text("Закрыть", color = Color.White)
                    }
                }
            )
        }

        AnimatedVisibility(
            visible = launchingGame != null,
            enter = fadeIn(tween(350)),
            exit = fadeOut(tween(250))
        ) {
            launchingGame?.let { target ->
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
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }
    }
}

@Composable
fun LiveSteamCatalogTab(
    audio: Ps5AudioEngine,
    onAddGame: (GameEntry) -> Unit
) {
    val catalog = remember {
        listOf(
            StoreEntry(
                id = "1174180",
                title = "Red Dead Redemption 2",
                genre = "Экшен • Открытый мир",
                sizeInfo = "72.5 ГБ • PS5 Quality Lite",
                coverUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/1174180/library_600x900.jpg",
                heroUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/1174180/library_hero.jpg",
                exeHint = "/storage/emulated/0/Games/RDR2/RDR2.exe"
            ),
            StoreEntry(
                id = "271590",
                title = "Grand Theft Auto V",
                genre = "Экшен • Криминал",
                sizeInfo = "68.0 ГБ • 30 FPS Профиль",
                coverUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/271590/library_600x900.jpg",
                heroUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/271590/library_hero.jpg",
                exeHint = "/storage/emulated/0/Games/GTAV/GTA5.exe"
            ),
            StoreEntry(
                id = "268910",
                title = "Cuphead",
                genre = "Платформер • Инди",
                sizeInfo = "4.2 ГБ • 60 FPS Стабильно",
                coverUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/268910/header.jpg",
                heroUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/268910/library_hero.jpg",
                exeHint = "/storage/emulated/0/Games/Cuphead/Cuphead.exe"
            )
        )
    }

    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxSize().padding(top = 8.dp)
    ) {
        items(catalog) { entry ->
            Surface(
                color = Color(0x99101726),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, Color(0x33FFFFFF)),
                modifier = Modifier.width(260.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    AsyncImage(
                        model = DeckCoreEngineBridge.getSafeSteamCoverUrl(entry.id, entry.coverUrl),
                        contentDescription = entry.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                            .clip(RoundedCornerShape(8.dp))
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    Text(entry.title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Text(entry.genre, color = Color(0x99FFFFFF), fontSize = 12.sp)
                    Text(entry.sizeInfo, color = Color(0xFF64B5F6), fontSize = 12.sp)
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = {
                            audio.toast()
                            onAddGame(
                                GameEntry(
                                    id = entry.id,
                                    title = entry.title,
                                    subtitle = entry.sizeInfo,
                                    coverUrl = entry.coverUrl,
                                    heroUrl = entry.heroUrl,
                                    exePath = entry.exeHint,
                                    storyPercent = 0,
                                    currentChapter = "Готово к запуску",
                                    trophiesUnlocked = 0,
                                    trophiesTotal = 44,
                                    playTimeHours = "0.0 ч",
                                    trophies = emptyList()
                                )
                            )
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = Color.Black
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Выбрать пакет", color = Color.Black, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
fun CommunityForumTab(steamNick: String) {
    Column(
        modifier = Modifier.fillMaxSize().padding(top = 8.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            color = Color(0x99101726),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, Color(0x33FFFFFF)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("$steamNick • Poco X7 Pro (Dimensity 8400 Ultra • 8 ГБ)", color = Color.White, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    "Тестируем пресет PS5 Quality Lite в Red Dead Redemption 2: высокие текстуры, мягкий свет и стабильные 30 FPS с технологией Zero-RAM.",
                    color = Color(0xCCFFFFFF),
                    fontSize = 13.sp
                )
            }
        }
    }
}
