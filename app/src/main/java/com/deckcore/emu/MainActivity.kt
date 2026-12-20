package com.deckcore.emu

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class TrophyItem(
    val id: String,
    val title: String,
    val description: String,
    val grade: String,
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
    val storyPercent: Int = 0,
    val currentChapter: String = "Готово к запуску",
    val trophiesUnlocked: Int = 0,
    val trophiesTotal: Int = 0,
    val playTimeHours: String = "0.0 ч",
    val trophies: List<TrophyItem> = emptyList()
)

data class StoreEntry(
    val appId: String,
    val title: String,
    val genre: String,
    val sizeGb: String,
    val coverUrl: String,
    val heroUrl: String
)

class Ps5AudioEngine(private val context: android.content.Context) {
    private var ambientPlayer: android.media.MediaPlayer? = null

    private fun playRawByName(vararg names: String) {
        for (name in names) {
            val resId = context.resources.getIdentifier(name, "raw", context.packageName)
            if (resId != 0) {
                runCatching {
                    val mp = android.media.MediaPlayer.create(context, resId)
                    mp?.setOnCompletionListener { it.release() }
                    mp?.start()
                }
                return
            }
        }
    }

    fun startAmbient() {
        if (ambientPlayer != null) return
        val resId = context.resources.getIdentifier("ambient", "raw", context.packageName)
        if (resId != 0) {
            runCatching {
                ambientPlayer = android.media.MediaPlayer.create(context, resId)?.apply {
                    isLooping = true
                    setVolume(0.35f, 0.35f)
                    start()
                }
            }
        }
    }

    fun stopAmbient() {
        runCatching {
            ambientPlayer?.stop()
            ambientPlayer?.release()
        }
        ambientPlayer = null
    }

    fun focusChange() = playRawByName("deck_ui_focus_change", "focus_change")
    fun tabChange() = playRawByName("deck_ui_tab_change", "tab_change")
    fun showModal() = playRawByName("deck_ui_show_modal", "show_modal")
    fun hideModal() = playRawByName("deck_ui_hide_modal", "hide_modal")
    fun intoGameDetail() = playRawByName("deck_ui_into_game_detail", "into_game_detail")
    fun launchGame() = playRawByName("deck_ui_launch_game", "launch_game")
    fun achievement() = playRawByName("deck_ui_achievement", "achievement")
    fun defaultActivation() = playRawByName("deck_ui_default_activation", "default_activation")
}

object DeckCoreStorage {
    private const val PREF_NAME = "deckcore_ps5_prefs"
    private const val KEY_GAMES = "saved_user_games_v1"

    fun loadGames(context: android.content.Context): List<GameEntry> {
        val raw = context.getSharedPreferences(PREF_NAME, android.content.Context.MODE_PRIVATE)
            .getString(KEY_GAMES, null) ?: return emptyList()
        return runCatching {
            val arr = JSONArray(raw)
            (0 until arr.length()).map { i ->
                val o = arr.getJSONObject(i)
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
                    trophiesTotal = o.optInt("trophiesTotal", 44),
                    playTimeHours = o.optString("playTimeHours", "0.0 ч")
                )
            }
        }.getOrDefault(emptyList())
    }

    fun saveGames(context: android.content.Context, games: List<GameEntry>) {
        val arr = JSONArray()
        games.forEach { g ->
            arr.put(JSONObject().apply {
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
            })
        }
        context.getSharedPreferences(PREF_NAME, android.content.Context.MODE_PRIVATE)
            .edit().putString(KEY_GAMES, arr.toString()).apply()
    }
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = darkColorScheme()) {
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
        onDispose { audio.stopAmbient() }
    }

    val games = remember {
        mutableStateListOf<GameEntry>().apply {
            addAll(Ps5SystemApps.getSystemTiles())
            addAll(DeckCoreStorage.loadGames(context))
        }
    }

    var selectedGameIndex by remember { mutableIntStateOf(0) }
    var topTab by remember { mutableIntStateOf(0) }
    var currentTime by remember { mutableStateOf("") }
    var statusToast by remember { mutableStateOf<String?>(null) }

    var showProfileDialog by remember { mutableStateOf(false) }
    var showSettingsDialog by remember { mutableStateOf(false) }
    var showTrophiesDialog by remember { mutableStateOf(false) }
    var showIntegrityDialog by remember { mutableStateOf(false) }
    var integrityReport by remember { mutableStateOf<ValidationReport?>(null) }
    var isCheckingIntegrity by remember { mutableStateOf(false) }

    var seamlessLaunchingGame by remember { mutableStateOf<GameEntry?>(null) }
    var seamlessFadeOut by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        while (true) {
            currentTime = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
            delay(15_000)
        }
    }

    LaunchedEffect(statusToast) {
        if (statusToast != null) {
            delay(3500)
            statusToast = null
        }
    }

    val exePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            val resolved = DeckCoreEngineBridge.resolveExeFromUri(context, uri)
            val newEntry = GameEntry(
                id = resolved.appId,
                title = resolved.cleanTitle,
                subtitle = "ПК-версия • Готово к запуску (PS5 Quality Lite)",
                coverUrl = resolved.coverUrl,
                heroUrl = resolved.heroUrl,
                exePath = resolved.realPath,
                storyPercent = 0,
                currentChapter = "Пролог • 30 FPS Locked",
                trophiesUnlocked = 0,
                trophiesTotal = 44,
                playTimeHours = "0.0 ч"
            )
            val existingIdx = games.indexOfFirst { it.exePath.equals(resolved.realPath, ignoreCase = true) }
            if (existingIdx >= 0) {
                selectedGameIndex = existingIdx
                statusToast = "Игра уже в библиотеке: ${resolved.cleanTitle}"
            } else {
                games.add(newEntry)
                DeckCoreStorage.saveGames(context, games.drop(2))
                selectedGameIndex = games.lastIndex
                audio.achievement()
                statusToast = "Добавлено: ${resolved.cleanTitle}"
            }
        }
    }

    fun startSeamlessLaunch(game: GameEntry) {
        audio.launchGame()
        seamlessFadeOut = false
        seamlessLaunchingGame = game
        scope.launch {
            delay(2000)
            seamlessFadeOut = true
            delay(450)
            audio.stopAmbient()
            DeckCoreEngineBridge.launchGameEngine(context, game.title, game.exePath)
            seamlessLaunchingGame = null
            seamlessFadeOut = false
        }
    }

    val currentGame = games.getOrElse(selectedGameIndex) { games.first() }
    val steamNickname = remember(showProfileDialog) { DeckCoreEngineBridge.getSteamNickname(context) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF060911))
    ) {
        AsyncImage(
            model = currentGame.heroUrl,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .alpha(0.88f)
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color(0x8804070E),
                        0.45f to Color(0x3304070E),
                        1.0f to Color(0xF204070E)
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
                    listOf("Игры", "Каталог", "Сообщество").forEachIndexed { idx, label ->
                        val active = topTab == idx
                        Text(
                            text = label,
                            color = if (active) Color.White else Color(0x99FFFFFF),
                            fontSize = if (active) 20.sp else 18.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            modifier = Modifier.clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                if (topTab != idx) {
                                    audio.tabChange()
                                    topTab = idx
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
                            audio.defaultActivation()
                            exePicker.launch(arrayOf("*/*"))
                        },
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color(0x22FFFFFF))
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Добавить игру", tint = Color.White)
                    }

                    IconButton(
                        onClick = {
                            audio.intoGameDetail()
                            showSettingsDialog = true
                        },
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color(0x22FFFFFF))
                    ) {
                        Icon(Icons.Rounded.Settings, contentDescription = "Настройки", tint = Color.White)
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color(0x26FFFFFF))
                            .clickable {
                                audio.showModal()
                                showProfileDialog = true
                            }
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF0070D1)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Person, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                        }
                        if (steamNickname != null) {
                            Text(steamNickname, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    Text(
                        text = currentTime,
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            when (topTab) {
                0 -> {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        itemsIndexed(games) { index, item ->
                            val isSelected = index == selectedGameIndex
                            val tileSize by animateFloatAsState(
                                targetValue = if (isSelected) 114f else 82f,
                                animationSpec = tween(220, easing = FastOutSlowInEasing),
                                label = "tileSize"
                            )

                            Box(
                                modifier = Modifier
                                    .size(tileSize.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(Color(0xCC101622))
                                    .border(
                                        width = if (isSelected) 2.dp else 1.dp,
                                        color = if (isSelected) Color.White else Color(0x33FFFFFF),
                                        shape = RoundedCornerShape(6.dp)
                                    )
                                    .clickable(
                                        interactionSource = remember { MutableInteractionSource() },
                                        indication = null
                                    ) {
                                        if (selectedGameIndex != index) {
                                            audio.focusChange()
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

                    if (Ps5SystemApps.isSystemTile(currentGame)) {
                        Ps5SystemApps.SystemTileHeroOverlay(
                            game = currentGame,
                            onAddGameClick = { exePicker.launch(arrayOf("*/*")) }
                        )
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 10.dp),
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = currentGame.title,
                                    color = Color.White,
                                    fontSize = 30.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = currentGame.subtitle,
                                    color = Color(0xB3FFFFFF),
                                    fontSize = 13.sp,
                                    modifier = Modifier.padding(top = 4.dp, bottom = 14.dp)
                                )

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Button(
                                        onClick = { startSeamlessLaunch(currentGame) },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = Color.White,
                                            contentColor = Color(0xFF0A0E17)
                                        ),
                                        shape = CircleShape,
                                        contentPadding = PaddingValues(horizontal = 32.dp, vertical = 12.dp)
                                    ) {
                                        Text("Играть", fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                    }

                                    IconButton(
                                        onClick = {
                                            audio.showModal()
                                            showIntegrityDialog = true
                                            isCheckingIntegrity = true
                                            scope.launch {
                                                val targetDir = File(currentGame.exePath).parentFile ?: File("/storage/emulated/0/Games/RDR2")
                                                integrityReport = GameIntegrityValidator.validateGameDirectory(targetDir)
                                                isCheckingIntegrity = false
                                            }
                                        },
                                        modifier = Modifier
                                            .size(46.dp)
                                            .clip(CircleShape)
                                            .background(Color(0x2BFFFFFF))
                                    ) {
                                        Icon(Icons.Rounded.MoreHoriz, contentDescription = "Параметры и проверка", tint = Color.White)
                                    }
                                }
                            }

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.padding(start = 16.dp)
                            ) {
                                Surface(
                                    color = Color(0x66121826),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, Color(0x26FFFFFF)),
                                    modifier = Modifier
                                        .width(190.dp)
                                        .clickable {
                                            audio.intoGameDetail()
                                            showTrophiesDialog = true
                                        }
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text("ПРОГРЕСС", color = Color(0x88FFFFFF), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text("${currentGame.storyPercent}% • ${currentGame.playTimeHours}", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                        Text(currentGame.currentChapter, color = Color(0x99FFFFFF), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }

                                Surface(
                                    color = Color(0x66121826),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, Color(0x26FFFFFF)),
                                    modifier = Modifier
                                        .width(170.dp)
                                        .clickable {
                                            audio.intoGameDetail()
                                            showTrophiesDialog = true
                                        }
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text("ПРИЗЫ", color = Color(0x88FFFFFF), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text("${currentGame.trophiesUnlocked} / ${currentGame.trophiesTotal}", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                        Text("Нажмите для просмотра", color = Color(0x99FFFFFF), fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    val catalogItems = remember {
                        listOf(
                            StoreEntry(
                                appId = "1174180",
                                title = "Red Dead Redemption 2",
                                genre = "Экшен • Открытый мир",
                                sizeGb = "72.5 ГБ",
                                coverUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/1174180/library_600x900.jpg",
                                heroUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/1174180/library_hero.jpg"
                            ),
                            StoreEntry(
                                appId = "268910",
                                title = "Cuphead",
                                genre = "Платформер • Инди",
                                sizeGb = "4.2 ГБ",
                                coverUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/268910/header.jpg",
                                heroUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/268910/library_hero.jpg"
                            ),
                            StoreEntry(
                                appId = "271590",
                                title = "Grand Theft Auto V",
                                genre = "Экшен • Криминал",
                                sizeGb = "68.0 ГБ",
                                coverUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/271590/library_600x900.jpg",
                                heroUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/271590/library_hero.jpg"
                            ),
                            StoreEntry(
                                appId = "1551360",
                                title = "Forza Horizon 5",
                                genre = "Гонки • Открытый мир",
                                sizeGb = "110.0 ГБ",
                                coverUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/1551360/library_600x900.jpg",
                                heroUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/1551360/library_hero.jpg"
                            )
                        )
                    }

                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        modifier = Modifier.fillMaxSize().padding(vertical = 12.dp)
                    ) {
                        items(catalogItems) { item ->
                            val alreadyAdded = games.any { it.id == item.appId }
                            Surface(
                                color = Color(0xB3101622),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, Color(0x33FFFFFF)),
                                modifier = Modifier.width(220.dp).fillMaxHeight()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    AsyncImage(
                                        model = item.coverUrl,
                                        contentDescription = item.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(145.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(item.title, color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${item.genre} • ${item.sizeGb}", color = Color(0x99FFFFFF), fontSize = 11.sp)
                                    Spacer(modifier = Modifier.weight(1f))
                                    Button(
                                        onClick = {
                                            if (!alreadyAdded) {
                                                val newEntry = GameEntry(
                                                    id = item.appId,
                                                    title = item.title,
                                                    subtitle = "${item.genre} • Профиль PS5 Quality Lite",
                                                    coverUrl = item.coverUrl,
                                                    heroUrl = item.heroUrl,
                                                    exePath = "/storage/emulated/0/Games/${item.title.replace(" ", "")}/${item.title.replace(" ", "")}.exe",
                                                    trophiesTotal = 44
                                                )
                                                games.add(newEntry)
                                                DeckCoreStorage.saveGames(context, games.drop(2))
                                                selectedGameIndex = games.lastIndex
                                                topTab = 0
                                                audio.achievement()
                                                statusToast = "Добавлено в библиотеку: ${item.title}"
                                            }
                                        },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = if (alreadyAdded) Color(0xFF283244) else Color.White,
                                            contentColor = if (alreadyAdded) Color.White else Color(0xFF0A0E17)
                                        ),
                                        shape = CircleShape,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = if (alreadyAdded) "В библиотеке" else "Добавить",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    Surface(
                        color = Color(0xAA0E1420),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Color(0x26FFFFFF)),
                        modifier = Modifier.fillMaxSize().padding(vertical = 8.dp)
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Text("Сообщество DeckCore • Poco X7 Pro & Mali-G720", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                            Spacer(modifier = Modifier.height(10.dp))
                            Text(
                                "• HodexDevelopment: Скомпилирован официальный Box64 ARM64 под Dimensity 8400 Ultra + пресет PS5 Quality Lite (30 FPS / ≤39°C).",
                                color = Color(0xCCFFFFFF),
                                fontSize = 13.sp
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                "• Совет для RDR2 (8 ГБ ОЗУ): используйте -vulkan -ignorepipelinecache -useMinimumSettings и высокие текстуры при среднем объёмном свете.",
                                color = Color(0x99FFFFFF),
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }

        if (statusToast != null) {
            Surface(
                color = Color(0xEE1A2234),
                shape = CircleShape,
                border = BorderStroke(1.dp, Color(0x44FFFFFF)),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 64.dp)
            ) {
                Text(
                    text = statusToast!!,
                    color = Color.White,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)
                )
            }
        }

        if (showProfileDialog) {
            AlertDialog(
                onDismissRequest = {
                    audio.hideModal()
                    showProfileDialog = false
                },
                title = { Text("Профиль DeckCore & Steam") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Устройство: Poco X7 Pro (Dimensity 8400 Ultra • Mali-G720)")
                        Text("Статус Steam: ${steamNickname ?: "Не привязан"}")
                    }
                },
                confirmButton = {
                    Button(onClick = {
                        DeckCoreEngineBridge.openSteamLogin(context)
                        showProfileDialog = false
                    }) {
                        Text("Войти через Steam")
                    }
                },
                dismissButton = {
                    TextButton(onClick = {
                        audio.hideModal()
                        showProfileDialog = false
                    }) {
                        Text("Закрыть")
                    }
                }
            )
        }

        if (showSettingsDialog) {
            AlertDialog(
                onDismissRequest = {
                    audio.hideModal()
                    showSettingsDialog = false
                },
                title = { Text("Настройки ядра DeckCore") },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Профиль графики: PS5 Quality Lite (High Textures • 30 FPS Lock)")
                        Text("Целевой термопакет: ≤ 39°C (до 4 часов автономности)")
                        Text("Транслятор: Official Box64 ARM64 + Vulkan Bridge")
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        audio.hideModal()
                        showSettingsDialog = false
                    }) {
                        Text("Готово")
                    }
                }
            )
        }

        if (showTrophiesDialog) {
            AlertDialog(
                onDismissRequest = {
                    audio.hideModal()
                    showTrophiesDialog = false
                },
                title = { Text("Призы: ${currentGame.title}") },
                text = {
                    Text("Открыто призов: ${currentGame.trophiesUnlocked} из ${currentGame.trophiesTotal}.
Достижения разблокируются автоматически во время прохождения.")
                },
                confirmButton = {
                    TextButton(onClick = {
                        audio.hideModal()
                        showTrophiesDialog = false
                    }) {
                        Text("Закрыть")
                    }
                }
            )
        }

        if (showIntegrityDialog) {
            AlertDialog(
                onDismissRequest = {
                    audio.hideModal()
                    showIntegrityDialog = false
                },
                title = { Text("Проверка целостности файлов (SHA-256)") },
                text = {
                    if (isCheckingIntegrity) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            CircularProgressIndicator(modifier = Modifier.size(22.dp))
                            Text("Сканирование заголовков .exe и .rpf...")
                        }
                    } else {
                        val rep = integrityReport
                        if (rep == null) {
                            Text("Папка игры недоступна. Проверьте разрешение на доступ ко всем файлам.")
                        } else {
                            LazyColumn(modifier = Modifier.heightIn(max = 260.dp)) {
                                item {
                                    Text(
                                        text = if (rep.isHealthy) "Статус: Все ключевые файлы целы" else "Обнаружены повреждённые или отсутствующие файлы",
                                        fontWeight = FontWeight.Bold,
                                        color = if (rep.isHealthy) Color(0xFF4ADE80) else Color(0xFFF87171)
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                }
                                items(rep.items) { item ->
                                    Text(
                                        text = "${if (item.ok) "[OK]" else "[ERR]"} ${item.relativePath} — ${item.status}",
                                        fontSize = 11.sp
                                    )
                                }
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = {
                        audio.hideModal()
                        showIntegrityDialog = false
                    }) {
                        Text("Закрыть")
                    }
                }
            )
        }

        AnimatedVisibility(
            visible = seamlessLaunchingGame != null,
            enter = fadeIn(animationSpec = tween(350)),
            exit = fadeOut(animationSpec = tween(400))
        ) {
            val fadeAlpha by animateFloatAsState(
                targetValue = if (seamlessFadeOut) 0f else 1f,
                animationSpec = tween(400),
                label = "launchArtFade"
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black)
            ) {
                AsyncImage(
                    model = seamlessLaunchingGame?.heroUrl ?: "",
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxSize()
                        .alpha(fadeAlpha)
                )
            }
        }
    }
}
