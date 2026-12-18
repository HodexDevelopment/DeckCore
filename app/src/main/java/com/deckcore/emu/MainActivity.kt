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
                    Text(
                        text = activeGame.title,
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (reclaimedRamMb > 0) {
                        Text(
                            text = "Расчищено фона: +$reclaimedRamMb МБ",
                            color = Color(0xFF69F0AE),
                            fontSize = 10.sp
                        )
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.1f))
                            .clickable { clickSound(); showGamepad = !showGamepad }
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.SportsEsports, null, tint = Color.White, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = if (showGamepad) "Скрыть кнопки" else "Экранные кнопки",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Button(
                        onClick = {
                            clickSound()
                            showInGameMiniMenu = false
                            isGameRunning = false
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444)),
                        shape = CircleShape,
                        modifier = Modifier.fillMaxWidth().height(34.dp),
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Text("Выйти из игры", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Black)
                    }
                }
            }

            if (showGamepad) {
                GamepadOverlay(
                    onLeft = { clickSound() },
                    onRight = { clickSound() },
                    onBack = { clickSound(); isGameRunning = false },
                    onAction = { clickSound() }
                )
            }
        }
        return
    }

    // =========================================================================
    // ОБЫЧНЫЙ РЕЖИМ ПЛАТФОРМЫ DECKCORE (КОГДА ИГРА НЕ ЗАПУЩЕНА)
    // =========================================================================
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF06080D))
    ) {
        AsyncImage(
            model = ImageRequest.Builder(context)
                .data(activeGame.heroUrl)
                .crossfade(true)
                .build(),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            alpha = if (currentTab == 0) 0.88f else 0.24f,
            modifier = Modifier.fillMaxSize()
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0.0f to Color(0xF605070B),
                        0.36f to Color(0xA605070B),
                        0.72f to Color(0x2805070B),
                        1.0f to Color(0x9005070B)
                    )
                )
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0.0f to Color(0xCC05070B),
                        0.22f to Color.Transparent,
                        0.58f to Color.Transparent,
                        1.0f to Color(0xFA05070B)
                    )
                )
        )

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 26.dp, vertical = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "DECKCORE",
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 2.sp
                    )
                    Spacer(modifier = Modifier.width(6.dp))

                    PlatformTab("Мои игры", currentTab == 0) { clickSound(); currentTab = 0 }
                    PlatformTab("Магазин и Топ", currentTab == 1) { clickSound(); currentTab = 1 }
                    PlatformTab("Форум игроков", currentTab == 2) { clickSound(); currentTab = 2 }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val tripLabels = listOf("Обычный", "Поездка 2ч", "Рейс 4ч")
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(Color(0xFF10B981).copy(alpha = 0.2f))
                            .border(1.dp, Color(0xFF10B981).copy(alpha = 0.5f), CircleShape)
                            .clickable {
                                clickSound()
                                tripModeIndex = (tripModeIndex + 1) % tripLabels.size
                            }
                            .padding(horizontal = 11.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Rounded.DirectionsCar, null, tint = Color(0xFF69F0AE), modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = tripLabels[tripModeIndex],
                            color = Color(0xFF69F0AE),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (linkedStoreName != null) Color(0xFF1B2838) else Color(0xFF2563EB))
                            .border(
                                1.dp,
                                if (linkedStoreName != null) Color(0xFF38BDF8) else Color.Transparent,
                                CircleShape
                            )
                            .clickable {
                                clickSound()
                                if (linkedStoreName != null) {
                                    linkedStoreName = null
                                } else {
                                    showStoreDialog = true
                                }
                            }
                            .padding(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = if (linkedStoreName != null) Icons.Rounded.CheckCircle else Icons.Rounded.CloudDownload,
                            contentDescription = null,
                            tint = if (linkedStoreName != null) Color(0xFF38BDF8) else Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = linkedStoreName ?: "Steam / Epic / GOG",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.BatteryChargingFull, null, tint = Color(0xFF69F0AE), modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(3.dp))
                        Text("$batteryLevel%", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }

                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(if (showComfortDrawer) Color.White else Color.White.copy(alpha = 0.14f))
                            .clickable { clickSound(); showComfortDrawer = !showComfortDrawer },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = null,
                            tint = if (showComfortDrawer) Color(0xFF05070B) else Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            when (currentTab) {
                0 -> {
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "${activeGame.genre.uppercase()}  •  ${activeGame.storeSource.uppercase()}",
                                    color = accentAnimated,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 1.4.sp
                                )
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.Star, null, tint = Color(0xFFFBBF24), modifier = Modifier.size(14.dp))
                                    Spacer(modifier = Modifier.width(3.dp))
                                    Text(activeGame.rating, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }

                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = activeGame.title,
                                color = Color.White,
                                fontSize = 32.sp,
                                fontWeight = FontWeight.Black,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = activeGame.tagline,
                                color = Color(0xFFCBD5E1),
                                fontSize = 12.sp
                            )

                            Spacer(modifier = Modifier.height(16.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(18.dp)
                            ) {
                                Button(
                                    onClick = { launchGameWithMemoryReclaim() },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                                    shape = CircleShape,
                                    contentPadding = PaddingValues(horizontal = 30.dp, vertical = 14.dp),
                                    modifier = Modifier.shadow(16.dp, CircleShape)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.PlayArrow,
                                        contentDescription = null,
                                        tint = Color(0xFF05070B),
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "ИГРАТЬ",
                                        color = Color(0xFF05070B),
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.Black,
                                        letterSpacing = 1.sp
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .width(1.dp)
                                        .height(44.dp)
                                        .background(Color.White.copy(alpha = 0.2f))
                                )

                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    itemsIndexed(libraryGames) { index, game ->
                                        val isSelected = index == selectedLibraryIndex
                                        val scale by animateFloatAsState(
                                            targetValue = if (isSelected) 1.05f else 0.95f,
                                            label = "scale"
                                        )
                                        Box(
                                            modifier = Modifier
                                                .scale(scale)
                                                .width(142.dp)
                                                .height(72.dp)
                                                .clip(RoundedCornerShape(12.dp))
                                                .border(
                                                    width = if (isSelected) 2.dp else 1.dp,
                                                    color = if (isSelected) Color.White else Color.White.copy(alpha = 0.22f),
                                                    shape = RoundedCornerShape(12.dp)
                                                )
                                                .clickable {
                                                    clickSound()
                                                    selectedLibraryIndex = index
                                                }
                                        ) {
                                            AsyncImage(
                                                model = game.coverUrl,
                                                contentDescription = game.title,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        }
                                    }

                                    item {
                                        Box(
                                            modifier = Modifier
                                                .size(54.dp)
                                                .clip(CircleShape)
                                                .background(Color.White.copy(alpha = 0.14f))
                                                .border(1.dp, Color.White.copy(alpha = 0.28f), CircleShape)
                                                .clickable {
                                                    clickSound()
                                                    exePickerLauncher.launch(arrayOf("*/*"))
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Add,
                                                contentDescription = null,
                                                tint = Color.White,
                                                modifier = Modifier.size(24.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    Column(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(Icons.Rounded.LocalFireDepartment, null, tint = Color(0xFFF59E0B), modifier = Modifier.size(20.dp))
                                Text(
                                    text = "Магазин и Топ",
                                    color = Color.White,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Black
                                )

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(Color(0xFF2DD4BF).copy(alpha = 0.2f))
                                        .border(1.dp, Color(0xFF2DD4BF).copy(alpha = 0.55f), CircleShape)
                                        .padding(horizontal = 11.dp, vertical = 5.dp)
                                ) {
                                    Icon(Icons.Rounded.AutoAwesome, null, tint = Color(0xFF2DD4BF), modifier = Modifier.size(14.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = "Онлайн-режимы (RDO) вырезаны автоматически",
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }

                            OutlinedTextField(
                                value = searchText,
                                onValueChange = { searchText = it },
                                placeholder = { Text("Поиск игр...", color = Color(0xFF94A3B8), fontSize = 12.sp) },
                                leadingIcon = {
                                    Icon(Icons.Rounded.Search, null, tint = Color(0xFF94A3B8), modifier = Modifier.size(18.dp))
                                },
                                singleLine = true,
                                shape = CircleShape,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White,
                                    focusedBorderColor = Color(0xFF2DD4BF),
                                    unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                                    focusedContainerColor = Color(0xFF0E141F),
                                    unfocusedContainerColor = Color(0xFF0E141F)
                                ),
                                modifier = Modifier
                                    .width(230.dp)
                                    .height(46.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        val filteredGames = discoverCatalog.filter { game ->
                            game.title.contains(searchText, ignoreCase = true) ||
                                game.genre.contains(searchText, ignoreCase = true) ||
                                game.storeSource.contains(searchText, ignoreCase = true)
                        }

                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            items(filteredGames) { game ->
                                val isDownloading = downloadingId == game.id
                                val inLibrary = libraryGames.any { it.id == game.id }

                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(94.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Color(0xE60B101B))
                                        .border(1.dp, Color.White.copy(alpha = 0.1f), RoundedCornerShape(14.dp))
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    AsyncImage(
                                        model = game.coverUrl,
                                        contentDescription = game.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .width(120.dp)
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(10.dp))
                                    )

                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = game.title,
                                            color = Color.White,
                                            fontSize = 14.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Text(
                                            text = "${game.storeSource} • Сжатый ${game.liteSizeGb} ГБ / Полный ${game.fullNoOnlineSizeGb} ГБ",
                                            color = Color(0xFF2DD4BF),
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Rounded.Star, null, tint = Color(0xFFFBBF24), modifier = Modifier.size(14.dp))
                                                Spacer(Modifier.width(3.dp))
                                                Text(game.rating, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                            }

                                            Box(
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .background(
                                                        when {
                                                            inLibrary -> Color(0xFF10B981).copy(alpha = 0.25f)
                                                            isDownloading -> Color(0xFF38BDF8).copy(alpha = 0.25f)
                                                            else -> Color.White
                                                        }
                                                    )
                                                    .clickable {
                                                        clickSound()
                                                        if (!inLibrary && !isDownloading) {
                                                            if (linkedStoreName == null) {
                                                                showStoreDialog = true
                                                            } else {
                                                                gamePendingDownload = game
                                                            }
                                                        }
                                                    }
                                                    .padding(horizontal = 12.dp, vertical = 5.dp)
                                            ) {
                                                Text(
                                                    text = when {
                                                        inLibrary -> "В библиотеке"
                                                        isDownloading -> "Загрузка ${(downloadPercent * 100).toInt()}%"
                                                        else -> "Скачать"
                                                    },
                                                    color = if (inLibrary || isDownloading) Color.White else Color(0xFF05070B),
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Black
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    Column(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Forum, null, tint = Color(0xFF2DD4BF), modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = "Форум и достижения игроков",
                                    color = Color.White,
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.Black
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = newPostText,
                                    onValueChange = { newPostText = it },
                                    placeholder = { Text("Поделиться советом или прогрессом...", color = Color(0xFF94A3B8), fontSize = 11.sp) },
                                    singleLine = true,
                                    shape = CircleShape,
                                    colors = OutlinedTextFieldDefaults.colors(
                                        focusedTextColor = Color.White,
                                        unfocusedTextColor = Color.White,
                                        focusedBorderColor = Color(0xFF2DD4BF),
                                        unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                                        focusedContainerColor = Color(0xFF0E141F),
                                        unfocusedContainerColor = Color(0xFF0E141F)
                                    ),
                                    modifier = Modifier
                                        .width(260.dp)
                                        .height(44.dp)
                                )
                                Box(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF2DD4BF))
                                        .clickable {
                                            if (newPostText.isNotBlank()) {
                                                clickSound()
                                                forumTopics.add(
                                                    0,
                                                    ForumTopic(
                                                        author = storeLoginInput.ifBlank { "Игрок DeckCore" },
                                                        deviceBadge = "Poco X7 Pro",
                                                        progressBadge = "В игре",
                                                        gameTag = activeGame.title,
                                                        questionOrTip = newPostText.trim(),
                                                        likes = 1
                                                    )
                                                )
                                                newPostText = ""
                                            }
                                        },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Send, null, tint = Color(0xFF05070B), modifier = Modifier.size(16.dp))
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            items(forumTopics) { topic ->
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Color(0xE60B101B))
                                        .border(1.dp, Color.White.copy(alpha = 0.09f), RoundedCornerShape(14.dp))
                                        .padding(14.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text(topic.author, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                            Box(
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .background(Color.White.copy(alpha = 0.1f))
                                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                                            ) {
                                                Text(topic.deviceBadge, color = Color(0xFFCBD5E1), fontSize = 10.sp)
                                            }
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .background(Color(0xFFF59E0B).copy(alpha = 0.2f))
                                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                                            ) {
                                                Icon(Icons.Rounded.EmojiEvents, null, tint = Color(0xFFFBBF24), modifier = Modifier.size(11.dp))
                                                Spacer(Modifier.width(3.dp))
                                                Text(topic.progressBadge, color = Color(0xFFFBBF24), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Rounded.ThumbUp, null, tint = Color(0xFF69F0AE), modifier = Modifier.size(13.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("${topic.likes}", color = Color(0xFF69F0AE), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                    Spacer(modifier = Modifier.height(5.dp))
                                    Text(topic.questionOrTip, color = Color(0xFFE2E8F0), fontSize = 12.sp)
                                }
                            }
                        }
                    }
                }
            }
        }

        // ОКНО ВЫБОРА ВАРИАНТА СКАЧИВАНИЯ: СЖАТЫЙ ИЛИ ПОЛНЫЙ (БЕЗ RDO)
        val pending = gamePendingDownload
        if (pending != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xCC04060A)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .width(430.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0xFF101826))
                        .border(1.dp, Color(0xFF2DD4BF).copy(alpha = 0.5f), RoundedCornerShape(20.dp))
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Выбор пакета: ${pending.title}", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Black, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.1f))
                                .clickable { clickSound(); gamePendingDownload = null },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Close, null, tint = Color.White, modifier = Modifier.size(16.dp))
                        }
                    }

                    Text(
                        text = "В обоих вариантах мультиплеер (RDO) уже вырезан, чтобы не занимать лишнее место на телефоне:",
                        color = Color(0xFF94A3B8),
                        fontSize = 11.sp
                    )

                    // Вариант 1: Сжатый мобильный пакет
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color(0xFF2DD4BF).copy(alpha = 0.16f))
                            .border(1.dp, Color(0xFF2DD4BF), RoundedCornerShape(14.dp))
                            .clickable {
                                clickSound()
                                smartLiteDownload = true
                                downloadingId = pending.id
                                gamePendingDownload = null
                            }
                            .padding(12.dp)
                    ) {
                        Text("Сжатый мобильный пакет • ${pending.liteSizeGb} ГБ (Рекомендуется)", color = Color(0xFF2DD4BF), fontSize = 12.sp, fontWeight = FontWeight.Black)
                        Text("Только сюжет, русская/английская дорожка и текстуры под 8 ГБ ОЗУ.", color = Color.White, fontSize = 11.sp)
                    }

                    // Вариант 2: Полный сюжетный без RDO
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(Color.White.copy(alpha = 0.08f))
                            .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(14.dp))
                            .clickable {
                                clickSound()
                                smartLiteDownload = false
                                downloadingId = pending.id
                                gamePendingDownload = null
                            }
                            .padding(12.dp)
                    ) {
                        Text("Полный сюжетный пакет (без RDO) • ${pending.fullNoOnlineSizeGb} ГБ", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Black)
                        Text("Оригинальные текстуры максимального качества без файлов онлайна.", color = Color(0xFFCBD5E1), fontSize = 11.sp)
                    }
                }
            }
        }

        // ОКНО ПРИВЯЗКИ STEAM / EPIC GAMES / GOG
        if (showStoreDialog) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xCC04060A)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .width(410.dp)
                        .clip(RoundedCornerShape(20.dp))
                        .background(Color(0xFF101826))
                        .border(1.dp, Color(0xFF38BDF8).copy(alpha = 0.45f), RoundedCornerShape(20.dp))
                        .padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Подключить аккаунт", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Black)
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.1f))
                                .clickable { clickSound(); showStoreDialog = false },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Close, null, tint = Color.White, modifier = Modifier.size(16.dp))
                        }
                    }

                    Text(
                        text = "Магазины используются только для скачивания файлов. Во время игры в фоне ничего не висит и ОЗУ не тратится.",
                        color = Color(0xFF94A3B8),
                        fontSize = 11.sp
                    )

                    OutlinedTextField(
                        value = storeLoginInput,
                        onValueChange = { storeLoginInput = it },
                        placeholder = { Text("Никнейм или логин", color = Color(0xFF64748B), fontSize = 12.sp) },
                        singleLine = true,
                        shape = RoundedCornerShape(12.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedTextColor = Color.White,
                            unfocusedTextColor = Color.White,
                            focusedBorderColor = Color(0xFF38BDF8),
                            unfocusedBorderColor = Color.White.copy(alpha = 0.2f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = {
                                clickSound()
                                linkedStoreName = "Steam: ${storeLoginInput.ifBlank { "Активен" }}"
                                showStoreDialog = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB)),
                            shape = CircleShape,
                            modifier = Modifier.weight(1f).height(40.dp)
                        ) {
                            Text("Steam", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }

                        Button(
                            onClick = {
                                clickSound()
                                linkedStoreName = "Epic: ${storeLoginInput.ifBlank { "Активен" }}"
                                showStoreDialog = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF334155)),
                            shape = CircleShape,
                            modifier = Modifier.weight(1f).height(40.dp)
                        ) {
                            Text("Epic", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }

                        Button(
                            onClick = {
                                clickSound()
                                linkedStoreName = "GOG: ${storeLoginInput.ifBlank { "Активен" }}"
                                showStoreDialog = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF6D28D9)),
                            shape = CircleShape,
                            modifier = Modifier.weight(1f).height(40.dp)
                        ) {
                            Text("GOG", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        // ШТОРКА КОМФОРТА И ПАМЯТИ
        AnimatedVisibility(
            visible = showComfortDrawer,
            enter = fadeIn(tween(200)),
            exit = fadeOut(tween(180)),
            modifier = Modifier.align(Alignment.CenterEnd)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(330.dp)
                    .background(Color(0xF7080C14))
                    .border(1.dp, Color.White.copy(alpha = 0.12f))
                    .padding(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Комфорт и память", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Black)
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.1f))
                            .clickable { clickSound(); showComfortDrawer = false },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Close, null, tint = Color.White, modifier = Modifier.size(16.dp))
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))
                HorizontalDivider(color = Color.White.copy(alpha = 0.1f))
                Spacer(modifier = Modifier.height(12.dp))

                LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    item {
                        CleanToggleRow(
                            "Расчистка фона Android + Zero-RAM",
                            "Провоцирует систему выгрузить фоновые приложения и оставляет только мини-кнопку «Меню»",
                            true
                        ) {
                            clickSound()
                        }
                    }
                    item {
                        CleanToggleRow("Защита от нагрева", "Смартфон остаётся прохладным в дороге", coolDeviceMode) {
                            clickSound(); coolDeviceMode = it
                        }
                    }
                    item {
                        CleanToggleRow("Напоминание об отдыхе", "Мягкий сигнал каждые 40 минут", breakReminder4010) {
                            clickSound(); breakReminder4010 = it
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GamepadOverlay(onLeft: () -> Unit, onRight: () -> Unit, onBack: () -> Unit, onAction: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 18.dp)
    ) {
        Column(
            modifier = Modifier.align(Alignment.BottomStart),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            PadButton("▲") { onAction() }
            Row(horizontalArrangement = Arrangement.spacedBy(28.dp)) {
                PadButton("◀") { onLeft() }
                PadButton("▶") { onRight() }
            }
            PadButton("▼") { onAction() }
        }

        Column(
            modifier = Modifier.align(Alignment.BottomEnd),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            PadButton("△") { onAction() }
            Row(horizontalArrangement = Arrangement.spacedBy(28.dp)) {
                PadButton("□") { onAction() }
                PadButton("○") { onBack() }
            }
            PadButton("×") { onAction() }
        }
    }
}

@Composable
fun PlatformTab(title: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(if (selected) Color.White else Color.White.copy(alpha = 0.09f))
            .clickable { onClick() }
            .padding(horizontal = 14.dp, vertical = 6.dp)
    ) {
        Text(
            text = title,
            color = if (selected) Color(0xFF05070B) else Color(0xFFE2E8F0),
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold
        )
    }
}

@Composable
fun CleanToggleRow(title: String, subtitle: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(text = title, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            Text(text = subtitle, color = Color(0xFF94A3B8), fontSize = 10.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color(0xFF05070B),
                checkedTrackColor = Color(0xFF2DD4BF)
            )
        )
    }
}

@Composable
fun PadButton(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(Color(0xFF090D16).copy(alpha = 0.85f))
            .border(1.dp, Color.White.copy(alpha = 0.3f), CircleShape)
            .clickable { onClick() },
        contentAlignment = Alignment.Center
    ) {
        Text(text = label, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
    }
}

fun getFileNameFromUri(context: Context, uri: Uri): String {
    var result = "Game.exe"
    if (uri.scheme == "content") {
        context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
            if (cursor.moveToFirst()) {
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0) {
                    result = cursor.getString(idx)
                }
            }
        }
    } else {
        result = uri.lastPathSegment ?: "Game.exe"
    }
    return result
}

fun getAvailableRamMb(context: Context): Int {
    val actManager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
    val memInfo = ActivityManager.MemoryInfo()
    actManager.getMemoryInfo(memInfo)
    return (memInfo.availMem / (1024L * 1024L)).toInt()
}

fun readBatteryPercent(context: Context): Int {
    val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, 80) ?: 80
    val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
    return if (scale > 0) (level * 100) / scale else 80
}
