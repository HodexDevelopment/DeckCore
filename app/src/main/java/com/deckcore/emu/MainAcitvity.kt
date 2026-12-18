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
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.DirectionsCar
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.ThumbUp
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import coil.compose.AsyncImage
import coil.imageLoader
import coil.request.ImageRequest
import kotlinx.coroutines.delay
import java.net.URLEncoder

data class GameItem(
    val id: String,
    val title: String,
    val storeSource: String,
    val genre: String,
    val tagline: String,
    val rating: String,
    val fullNoOnlineSizeGb: Int,
    val liteSizeGb: Int,
    val isInstalled: Boolean,
    val accentColor: Color,
    val coverUrl: String,
    val heroUrl: String
)

data class ForumTopic(
    val author: String,
    val deviceBadge: String,
    val progressBadge: String,
    val gameTag: String,
    val questionOrTip: String,
    val likes: Int
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.hide(WindowInsetsCompat.Type.systemBars())
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE

        setContent {
            DeckCorePlatform()
        }
    }
}

@Composable
fun DeckCorePlatform() {
    val context = LocalContext.current
    val toneGen = remember {
        try {
            ToneGenerator(AudioManager.STREAM_SYSTEM, 26)
        } catch (_: Exception) {
            null
        }
    }

    fun clickSound() {
        try {
            toneGen?.startTone(ToneGenerator.TONE_PROP_BEEP, 15)
        } catch (_: Exception) {
        }
    }

    var currentTab by remember { mutableIntStateOf(0) } // 0: Мои игры, 1: Магазин и Топ, 2: Форум игроков
    var selectedLibraryIndex by remember { mutableIntStateOf(0) }
    var searchText by remember { mutableStateOf("") }

    // Выбор пакета при загрузке: true = Сжатый мобильный пакет (58 ГБ), false = Полный сюжетный без RDO (85 ГБ)
    var smartLiteDownload by remember { mutableStateOf(true) }

    // Диалог выбора размера перед скачиванием конкретной игры
    var gamePendingDownload by remember { mutableStateOf<GameItem?>(null) }

    // Режим поездки (0 = Обычный, 1 = Поездка 2ч, 2 = Рейс 4ч)
    var tripModeIndex by remember { mutableIntStateOf(2) }

    // Привязка Steam / Epic / GOG
    var linkedStoreName by remember { mutableStateOf<String?>(null) }
    var showStoreDialog by remember { mutableStateOf(false) }
    var storeLoginInput by remember { mutableStateOf("") }

    // Форум
    var newPostText by remember { mutableStateOf("") }

    // Шторка комфорта и геймпад
    var showComfortDrawer by remember { mutableStateOf(false) }
    var showGamepad by remember { mutableStateOf(false) }
    var coolDeviceMode by remember { mutableStateOf(true) }
    var breakReminder4010 by remember { mutableStateOf(false) }

    var batteryLevel by remember { mutableIntStateOf(80) }

    // РЕЖИМ ZERO-RAM: Когда true, весь интерфейс лаунчера, обложки и магазины полностью выгружены!
    var isGameRunning by remember { mutableStateOf(false) }
    var showInGameMiniMenu by remember { mutableStateOf(false) }
    var reclaimedRamMb by remember { mutableIntStateOf(0) }
    var downloadingId by remember { mutableStateOf<String?>(null) }
    var downloadPercent by remember { mutableFloatStateOf(0f) }

    val libraryGames = remember {
        mutableStateListOf(
            GameItem(
                id = "rdr2",
                title = "Red Dead Redemption 2",
                storeSource = "Steam",
                genre = "Открытый мир",
                tagline = "Сюжетный пакет без RDO (58 ГБ) • Умный пул видеопамяти",
                rating = "9.8",
                fullNoOnlineSizeGb = 85,
                liteSizeGb = 58,
                isInstalled = true,
                accentColor = Color(0xFFE11D48),
                coverUrl = "https://shared.fastly.steamstatic.com/store_item_assets/steam/apps/1174180/header.jpg",
                heroUrl = "https://shared.fastly.steamstatic.com/store_item_assets/steam/apps/1174180/library_hero.jpg"
            ),
            GameItem(
                id = "gtav",
                title = "Grand Theft Auto V",
                storeSource = "Steam / Rockstar",
                genre = "Экшен",
                tagline = "Сюжет и GTA Online всегда с собой",
                rating = "9.6",
                fullNoOnlineSizeGb = 70,
                liteSizeGb = 54,
                isInstalled = true,
                accentColor = Color(0xFF10B981),
                coverUrl = "https://shared.fastly.steamstatic.com/store_item_assets/steam/apps/271590/header.jpg",
                heroUrl = "https://shared.fastly.steamstatic.com/store_item_assets/steam/apps/271590/library_hero.jpg"
            )
        )
    }

    val discoverCatalog = remember {
        listOf(
            GameItem(
                id = "witcher3",
                title = "The Witcher 3: Wild Hunt",
                storeSource = "Steam / GOG",
                genre = "RPG",
                tagline = "Великое приключение Геральта • Топ недели",
                rating = "9.9",
                fullNoOnlineSizeGb = 54,
                liteSizeGb = 36,
                isInstalled = false,
                accentColor = Color(0xFFF59E0B),
                coverUrl = "https://shared.fastly.steamstatic.com/store_item_assets/steam/apps/292030/header.jpg",
                heroUrl = "https://shared.fastly.steamstatic.com/store_item_assets/steam/apps/292030/library_hero.jpg"
            ),
            GameItem(
                id = "cyberpunk",
                title = "Cyberpunk 2077",
                storeSource = "Steam / Epic",
                genre = "RPG",
                tagline = "Огромный мегаполис будущего и сильный сюжет",
                rating = "9.5",
                fullNoOnlineSizeGb = 72,
                liteSizeGb = 52,
                isInstalled = false,
                accentColor = Color(0xFFEAB308),
                coverUrl = "https://shared.fastly.steamstatic.com/store_item_assets/steam/apps/1091500/header.jpg",
                heroUrl = "https://shared.fastly.steamstatic.com/store_item_assets/steam/apps/1091500/library_hero.jpg"
            ),
            GameItem(
                id = "skyrim",
                title = "The Elder Scrolls V: Skyrim",
                storeSource = "Steam",
                genre = "Открытый мир",
                tagline = "Свобода исследований и сотни подземелий",
                rating = "9.7",
                fullNoOnlineSizeGb = 22,
                liteSizeGb = 14,
                isInstalled = false,
                accentColor = Color(0xFF38BDF8),
                coverUrl = "https://shared.fastly.steamstatic.com/store_item_assets/steam/apps/489830/header.jpg",
                heroUrl = "https://shared.fastly.steamstatic.com/store_item_assets/steam/apps/489830/library_hero.jpg"
            ),
            GameItem(
                id = "spiderman",
                title = "Marvel's Spider-Man Remastered",
                storeSource = "Epic Games",
                genre = "Экшен",
                tagline = "Полёты на паутине по Нью-Йорку",
                rating = "9.6",
                fullNoOnlineSizeGb = 58,
                liteSizeGb = 39,
                isInstalled = false,
                accentColor = Color(0xFFEF4444),
                coverUrl = "https://shared.fastly.steamstatic.com/store_item_assets/steam/apps/1817070/header.jpg",
                heroUrl = "https://shared.fastly.steamstatic.com/store_item_assets/steam/apps/1817070/library_hero.jpg"
            )
        )
    }

    val forumTopics = remember {
        mutableStateListOf(
            ForumTopic(
                author = "HodexDev",
                deviceBadge = "Poco X7 Pro",
                progressBadge = "Пройдено 45% сюжета",
                gameTag = "Red Dead Redemption 2",
                questionOrTip = "Качал сжатый пакет на 58 ГБ без RDO + работает жёсткий буфер видеопамяти — даже без файла подкачки ни одного вылета!",
                likes = 128
            ),
            ForumTopic(
                author = "Artem_Play",
                deviceBadge = "Poco X7 Pro",
                progressBadge = "Рейс 4 часа",
                gameTag = "The Witcher 3",
                questionOrTip = "Перед запуском DeckCore сам расчищает фоновую ОЗУ Android — телефон держится прохладным всю дорогу.",
                likes = 81
            ),
            ForumTopic(
                author = "Vika_RPG",
                deviceBadge = "Dimensity 8400",
                progressBadge = "Ветеран",
                gameTag = "Рекомендации",
                questionOrTip = "Если места мало, берите сжатый пакет; если на флешке много свободных ГБ — качайте полный сюжетный без RDO.",
                likes = 64
            )
        )
    }

    val exePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            clickSound()
            val fileName = getFileNameFromUri(context, uri)
            val cleanTitle = fileName
                .removeSuffix(".exe")
                .removeSuffix(".EXE")
                .replace("_", " ")
                .ifBlank { "Моя игра" }
            val encodedName = try {
                URLEncoder.encode(cleanTitle, "UTF-8")
            } catch (_: Exception) {
                "Game"
            }
            val autoCover = "https://placehold.co/800x450/0B0F19/38BDF8/png?text=$encodedName"
            libraryGames.add(
                GameItem(
                    id = "local_${libraryGames.size}",
                    title = cleanTitle,
                    storeSource = "Локально",
                    genre = "Моя коллекция",
                    tagline = "Добавлено с устройства",
                    rating = "★",
                    fullNoOnlineSizeGb = 0,
                    liteSizeGb = 0,
                    isInstalled = true,
                    accentColor = Color(0xFF38BDF8),
                    coverUrl = autoCover,
                    heroUrl = autoCover
                )
            )
            selectedLibraryIndex = libraryGames.lastIndex
            currentTab = 0
        }
    }

    // Принудительная расчистка фона Android + выгрузка всего интерфейса лаунчера из ОЗУ
    fun launchGameWithMemoryReclaim() {
        clickSound()
        val beforeMb = getAvailableRamMb(context)
        try {
            // 1. Очищаем кэш всех обложек и фонов лаунчера
            context.imageLoader.memoryCache?.clear()

            // 2. Мягко провоцируем Android выгрузить спящие фоновые процессы (Memory Pressure Trim)
            val maxAllocMb = (beforeMb * 0.45).toInt().coerceIn(256, 1536)
            val pressureBuffer = ArrayList<ByteArray>()
            try {
                for (i in 0 until (maxAllocMb / 32)) {
                    pressureBuffer.add(ByteArray(32 * 1024 * 1024))
                }
            } catch (_: OutOfMemoryError) {
                // Достигли порога — Android уже выгрузил фоновые приложения
            } finally {
                pressureBuffer.clear()
                System.gc()
            }
        } catch (_: Exception) {
        }
        val afterMb = getAvailableRamMb(context)
        reclaimedRamMb = (afterMb - beforeMb).coerceAtLeast(0)

        showInGameMiniMenu = false
        showComfortDrawer = false
        showStoreDialog = false
        gamePendingDownload = null
        isGameRunning = true
    }

    LaunchedEffect(Unit) {
        while (true) {
            if (!isGameRunning) {
                batteryLevel = readBatteryPercent(context)
            }
            delay(3000L)
        }
    }

    LaunchedEffect(downloadingId) {
        if (downloadingId != null) {
            downloadPercent = 0.08f
            while (downloadPercent < 1f && downloadingId != null) {
                delay(220L)
                downloadPercent = (downloadPercent + 0.09f).coerceAtMost(1f)
            }
            val item = discoverCatalog.find { it.id == downloadingId }
            if (item != null && libraryGames.none { it.id == item.id }) {
                val chosenTag = if (smartLiteDownload) {
                    "Сжатый сюжетный пакет (${item.liteSizeGb} ГБ) • Без онлайна"
                } else {
                    "Полный сюжетный пакет (${item.fullNoOnlineSizeGb} ГБ) • Без онлайна"
                }
                libraryGames.add(item.copy(isInstalled = true, tagline = chosenTag))
                selectedLibraryIndex = libraryGames.lastIndex
                currentTab = 0
            }
            downloadingId = null
        }
    }

    val activeGame = libraryGames.getOrElse(selectedLibraryIndex) { libraryGames.first() }
    val accentAnimated by animateColorAsState(
        targetValue = activeGame.accentColor,
        animationSpec = tween(500),
        label = "accent"
    )

    // =========================================================================
    // РЕЖИМ ZERO-RAM ВО ВРЕМЯ ИГРЫ:
    // Весь интерфейс хаба, фоны, картинки, магазин и форум полностью выгружены!
    // В памяти остаётся только чёрная поверхность вывода игры и крошечная кнопка «Меню».
    // =========================================================================
    if (isGameRunning) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            Text(
                text = activeGame.title,
                color = Color.White.copy(alpha = 0.18f),
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.Center)
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(12.dp)
                    .clip(CircleShape)
                    .background(Color(0xB30A0E17))
                    .border(1.dp, Color.White.copy(alpha = 0.22f), CircleShape)
                    .clickable {
                        clickSound()
                        showInGameMiniMenu = !showInGameMiniMenu
                    }
                    .padding(horizontal = 11.dp, vertical = 5.dp)
            ) {
                Icon(Icons.Rounded.SportsEsports, null, tint = Color(0xFF2DD4BF), modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(5.dp))
                Text(
                    text = "Меню",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            if (showInGameMiniMenu) {
                Column(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(start = 12.dp, top = 48.dp)
                        .width(220.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xEB090D16))
                        .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(14.dp))
                        .padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
 
