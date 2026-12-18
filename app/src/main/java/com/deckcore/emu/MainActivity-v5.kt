package com.deckcore.emu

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
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.Forum
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Stop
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
import coil.request.ImageRequest
import kotlinx.coroutines.delay
import java.net.URLEncoder

data class GameItem(
    val id: String,
    val title: String,
    val genre: String,
    val tagline: String,
    val rating: String,
    val isInstalled: Boolean,
    val accentColor: Color,
    val coverUrl: String,
    val heroUrl: String
)

data class ForumTopic(
    val author: String,
    val gameTag: String,
    val questionOrTip: String,
    val repliesCount: Int,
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

    // Главные разделы платформы: 0 = Моя библиотека, 1 = Магазин и Топ, 2 = Форум игроков
    var currentTab by remember { mutableIntStateOf(0) }
    var selectedLibraryIndex by remember { mutableIntStateOf(0) }
    var searchText by remember { mutableStateOf("") }
    var selectedGenreFilter by remember { mutableStateOf("Все") }

    // Привязка Steam
    var steamConnected by remember { mutableStateOf(false) }
    var showSteamDialog by remember { mutableStateOf(false) }
    var steamLoginInput by remember { mutableStateOf("") }

    // Форум: поле нового поста
    var newPostText by remember { mutableStateOf("") }

    // Скрытая шторка комфорта и экранный геймпад
    var showComfortDrawer by remember { mutableStateOf(false) }
    var showGamepad by remember { mutableStateOf(false) }
    var longBatteryMode by remember { mutableStateOf(true) }
    var coolDeviceMode by remember { mutableStateOf(true) }
    var breakReminder4010 by remember { mutableStateOf(false) }

    var batteryLevel by remember { mutableIntStateOf(80) }
    var isPlaying by remember { mutableStateOf(false) }
    var downloadingId by remember { mutableStateOf<String?>(null) }
    var downloadPercent by remember { mutableFloatStateOf(0f) }

    val libraryGames = remember {
        mutableStateListOf(
            GameItem(
                id = "rdr2",
                title = "Red Dead Redemption 2",
                genre = "Открытый мир",
                tagline = "Эпическая история Дикого Запада • Оптимизировано для смартфона",
                rating = "9.8",
                isInstalled = true,
                accentColor = Color(0xFFE11D48),
                coverUrl = "https://shared.fastly.steamstatic.com/store_item_assets/steam/apps/1174180/header.jpg",
                heroUrl = "https://shared.fastly.steamstatic.com/store_item_assets/steam/apps/1174180/library_hero.jpg"
            ),
            GameItem(
                id = "gtav",
                title = "Grand Theft Auto V",
                genre = "Экшен",
                tagline = "Лос-Сантос и GTA Online в твоём кармане",
                rating = "9.6",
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
                genre = "RPG",
                tagline = "Выбор недели • Огромный мир и сотни квестов",
                rating = "9.9",
                isInstalled = false,
                accentColor = Color(0xFFF59E0B),
                coverUrl = "https://shared.fastly.steamstatic.com/store_item_assets/steam/apps/292030/header.jpg",
                heroUrl = "https://shared.fastly.steamstatic.com/store_item_assets/steam/apps/292030/library_hero.jpg"
            ),
            GameItem(
                id = "cyberpunk",
                title = "Cyberpunk 2077",
                genre = "RPG",
                tagline = "Топ по загрузкам • Найт-Сити без границ",
                rating = "9.5",
                isInstalled = false,
                accentColor = Color(0xFFEAB308),
                coverUrl = "https://shared.fastly.steamstatic.com/store_item_assets/steam/apps/1091500/header.jpg",
                heroUrl = "https://shared.fastly.steamstatic.com/store_item_assets/steam/apps/1091500/library_hero.jpg"
            ),
            GameItem(
                id = "skyrim",
                title = "The Elder Scrolls V: Skyrim",
                genre = "Открытый мир",
                tagline = "Легендарная RPG • Идеальна для долгих поездок",
                rating = "9.7",
                isInstalled = false,
                accentColor = Color(0xFF38BDF8),
                coverUrl = "https://shared.fastly.steamstatic.com/store_item_assets/steam/apps/489830/header.jpg",
                heroUrl = "https://shared.fastly.steamstatic.com/store_item_assets/steam/apps/489830/library_hero.jpg"
            ),
            GameItem(
                id = "mafia",
                title = "Mafia: Definitive Edition",
                genre = "Экшен",
                tagline = "Кинематографичный сюжет про мафию 30-х годов",
                rating = "9.4",
                isInstalled = false,
                accentColor = Color(0xFFEF4444),
                coverUrl = "https://shared.fastly.steamstatic.com/store_item_assets/steam/apps/1030840/header.jpg",
                heroUrl = "https://shared.fastly.steamstatic.com/store_item_assets/steam/apps/1030840/library_hero.jpg"
            ),
            GameItem(
                id = "daysgone",
                title = "Days Gone",
                genre = "Выживание",
                tagline = "Рекомендуем после RDR2 • Байк и открытый мир",
                rating = "9.3",
                isInstalled = false,
                accentColor = Color(0xFF2DD4BF),
                coverUrl = "https://shared.fastly.steamstatic.com/store_item_assets/steam/apps/1259420/header.jpg",
                heroUrl = "https://shared.fastly.steamstatic.com/store_item_assets/steam/apps/1259420/library_hero.jpg"
            ),
            GameItem(
                id = "metro",
                title = "Metro Exodus",
                genre = "Шутер",
                tagline = "Атмосферное путешествие через постапокалипсис",
                rating = "9.5",
                isInstalled = false,
                accentColor = Color(0xFFF97316),
                coverUrl = "https://shared.fastly.steamstatic.com/store_item_assets/steam/apps/412020/header.jpg",
                heroUrl = "https://shared.fastly.steamstatic.com/store_item_assets/steam/apps/412020/library_hero.jpg"
            )
        )
    }

    val forumTopics = remember {
        mutableStateListOf(
            ForumTopic(
                author = "HodexDev",
                gameTag = "Red Dead Redemption 2",
                questionOrTip = "Ребят, прошёл уже 3-ю главу! Игра идёт плавно и телефон почти не греется. Кто ещё играет — делитесь впечатлениями!",
                repliesCount = 18,
                likes = 64
            ),
            ForumTopic(
                author = "Artem_Play",
                gameTag = "Что выбрать?",
                questionOrTip = "Прошёл GTA V и RDR2, посоветуйте что скачать следующим из каталога с крутым сюжетом?",
                repliesCount = 12,
                likes = 31
            ),
            ForumTopic(
                author = "Vika_RPG",
                gameTag = "The Witcher 3",
                questionOrTip = "Бери Ведьмака 3 из топа! Качается прямо через Steam за один клик, затягивает на десятки часов.",
                repliesCount = 9,
                likes = 47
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
                    genre = "Моя коллекция",
                    tagline = "Добавлено с устройства",
                    rating = "★",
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

    LaunchedEffect(Unit) {
        while (true) {
            batteryLevel = readBatteryPercent(context)
            delay(3000L)
        }
    }

    // Прямая загрузка игры из каталога / Steam в библиотеку
    LaunchedEffect(downloadingId) {
        if (downloadingId != null) {
            downloadPercent = 0.08f
            while (downloadPercent < 1f && downloadingId != null) {
                delay(220L)
                downloadPercent = (downloadPercent + 0.09f).coerceAtMost(1f)
            }
            val item = discoverCatalog.find { it.id == downloadingId }
            if (item != null && libraryGames.none { it.id == item.id }) {
                libraryGames.add(item.copy(isInstalled = true))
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

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF06080D))
    ) {
        // Живой кинематографичный фон выбранной игры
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

        // Глубокая тень слева и по бокам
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
            // ВЕРХНЯЯ ПАНЕЛЬ ИГРОВОЙ ПЛАТФОРМЫ (НИКАКИХ ТЕХНИЧЕСКИХ КНОПОК!)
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

                // Справа: Прямой вход в Steam + компактный заряд и шестерёнка
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .clip(CircleShape)
                            .background(if (steamConnected) Color(0xFF1B2838) else Color(0xFF2563EB))
                            .border(
                                1.dp,
                                if (steamConnected) Color(0xFF38BDF8) else Color.Transparent,
                                CircleShape
                            )
                            .clickable {
                                clickSound()
                                if (steamConnected) {
                                    steamConnected = false
                                } else {
                                    showSteamDialog = true
                                }
                            }
                            .padding(horizontal = 13.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            imageVector = if (steamConnected) Icons.Rounded.CheckCircle else Icons.Rounded.CloudDownload,
                            contentDescription = null,
                            tint = if (steamConnected) Color(0xFF38BDF8) else Color.White,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (steamConnected) "Steam: ${steamLoginInput.ifBlank { "Активен" }}" else "Привязать Steam",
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
                            .background(if (showGamepad) Color(0xFF2DD4BF) else Color.White.copy(alpha = 0.14f))
                            .clickable { clickSound(); showGamepad = !showGamepad },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SportsEsports,
                            contentDescription = null,
                            tint = if (showGamepad) Color(0xFF05070B) else Color.White,
                            modifier = Modifier.size(16.dp)
                        )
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

            // СОДЕРЖИМОЕ РАЗДЕЛОВ
            when (currentTab) {
                0 -> {
                    // 0: МОИ ИГРЫ (ЧИСТЫЙ КОНСОЛЬНЫЙ ЭКРАН БЕЗ СПАМА НАСТРОЙКАМИ)
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        Column(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth()
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = activeGame.genre.uppercase(),
                                    color = accentAnimated,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 1.4.sp
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Icon(Icons.Rounded.Star, null, tint = Color(0xFFFBBF24), modifier = Modifier.size(14.dp))
                                Spacer(modifier = Modifier.width(3.dp))
                                Text(
                                    text = activeGame.rating,
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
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
                                    onClick = {
                                        clickSound()
                                        isPlaying = !isPlaying
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = if (isPlaying) Color(0xFFEF4444) else Color.White
                                    ),
                                    shape = CircleShape,
                                    contentPadding = PaddingValues(horizontal = 30.dp, vertical = 14.dp),
                                    modifier = Modifier.shadow(16.dp, CircleShape)
                                ) {
                                    Icon(
                                        imageVector = if (isPlaying) Icons.Rounded.Stop else Icons.Rounded.PlayArrow,
                                        contentDescription = null,
                                        tint = if (isPlaying) Color.White else Color(0xFF05070B),
                                        modifier = Modifier.size(22.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = if (isPlaying) "ВЫЙТИ ИЗ ИГРЫ" else "ИГРАТЬ",
                                        color = if (isPlaying) Color.White else Color(0xFF05070B),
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
                                                    isPlaying = false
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
                    // 1: МАГАЗИН, ПОИСК, РЕКОМЕНДАЦИИ И ТОП ИГР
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
                                Icon(Icons.Rounded.LocalFireDepartment, null, tint = Color(0xFFF59E0B), modifier = Modifier.size(22.dp))
                                Text(
                                    text = "Рекомендации и Топ",
                                    color = Color.White,
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Black
                                )
                                Spacer(modifier = Modifier.width(8.dp))

                                listOf("Все", "Открытый мир", "RPG", "Экшен").forEach { genre ->
                                    val active = selectedGenreFilter == genre
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(if (active) Color(0xFF2DD4BF) else Color.White.copy(alpha = 0.1f))
                                            .clickable { clickSound(); selectedGenreFilter = genre }
                                            .padding(horizontal = 11.dp, vertical = 5.dp)
                                    ) {
                                        Text(
                                            text = genre,
                                            color = if (active) Color(0xFF05070B) else Color.White,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }

                            OutlinedTextField(
                                value = searchText,
                                onValueChange = { searchText = it },
                                placeholder = { Text("Найти игру...", color = Color(0xFF94A3B8), fontSize = 12.sp) },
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
                                    .width(240.dp)
                                    .height(46.dp)
                            )
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        val filteredGames = discoverCatalog.filter { game ->
                            val matchesSearch = game.title.contains(searchText, ignoreCase = true) ||
                                game.tagline.contains(searchText, ignoreCase = true)
                            val matchesGenre = selectedGenreFilter == "Все" || game.genre.equals(selectedGenreFilter, ignoreCase = true)
                            matchesSearch && matchesGenre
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
                                        .height(92.dp)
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
                                            text = game.tagline,
                                            color = Color(0xFF94A3B8),
                                            fontSize = 11.sp,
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
                                                            if (!steamConnected) {
                                                                showSteamDialog = true
                                                            } else {
                                                                downloadingId = game.id
                                                            }
                                                        }
                                                    }
                                                    .padding(horizontal = 12.dp, vertical = 5.dp)
                                            ) {
                                                Text(
                                                    text = when {
                                                        inLibrary -> "В библиотеке"
                                                        isDownloading -> "Скачивание ${(downloadPercent * 100).toInt()}%"
                                                        else -> "Скачать из Steam"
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
                    // 2: ФОРУМ ИГРОКОВ И ВЗАИМОПОМОЩЬ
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
                                    text = "Форум игроков — советы и рекомендации",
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
                                    placeholder = { Text("Написать вопрос или совет...", color = Color(0xFF94A3B8), fontSize = 11.sp) },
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
                                                        author = steamLoginInput.ifBlank { "Игрок DeckCore" },
                                                        gameTag = activeGame.title,
                                                        questionOrTip = newPostText.trim(),
                                                        repliesCount = 0,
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
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(topic.author, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                            Spacer(Modifier.width(8.dp))
                                            Box(
                                                modifier = Modifier
                                                    .clip(CircleShape)
                                                    .background(Color(0xFF38BDF8).copy(alpha = 0.18f))
                                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                                            ) {
                                                Text(topic.gameTag, color = Color(0xFF38BDF8), fontSize = 10.sp, fontWeight = FontWeight.Bold)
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

        // ОКНО БЫСТРОЙ ПРИВЯЗКИ АККАУНТА STEAM
        if (showSteamDialog) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xCC04060A)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .width(380.dp)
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
                        Text("Привязка аккаунта Steam", color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Black)
                        Box(
                            modifier = Modifier
                                .size(28.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.1f))
                                .clickable { clickSound(); showSteamDialog = false },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Close, null, tint = Color.White, modifier = Modifier.size(16.dp))
                        }
                    }

                    Text(
                        text = "Войди один раз, чтобы скачивать свои купленные игры напрямую на телефон без ПК.",
                        color = Color(0xFF94A3B8),
                        fontSize = 12.sp
                    )

                    OutlinedTextField(
                        value = steamLoginInput,
                        onValueChange = { steamLoginInput = it },
                        placeholder = { Text("Логин Steam", color = Color(0xFF64748B), fontSize = 12.sp) },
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

                    Button(
                        onClick = {
                            clickSound()
                            steamConnected = true
                            showSteamDialog = false
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB)),
                        shape = CircleShape,
                        modifier = Modifier.fillMaxWidth().height(44.dp)
                    ) {
                        Text("Подключить библиотеку Steam", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        }

        // ВЫДВИЖНАЯ ШТОРКА КОМФОРТА (ПО НАЖАТИЮ ИКОНКИ)
        AnimatedVisibility(
            visible = showComfortDrawer,
            enter = fadeIn(tween(200)),
            exit = fadeOut(tween(180)),
            modifier = Modifier.align(Alignment.CenterEnd)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(320.dp)
                    .background(Color(0xF7080C14))
                    .border(1.dp, Color.White.copy(alpha = 0.12f))
                    .padding(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Комфорт и батарея", color = Color.White, fontSize = 15.sp, fontWeight = FontWeight.Black)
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
                        CleanToggleRow("Долгая работа от батареи", "До 4 часов игры в дороге", longBatteryMode) {
                            clickSound(); longBatteryMode = it
                        }
                    }
                    item {
                        CleanToggleRow("Защита от нагрева", "Смартфон остаётся прохладным", coolDeviceMode) {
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

        // ЭКРАННЫЙ ГЕЙМПАД
        if (showGamepad) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp, vertical = 18.dp)
            ) {
                Column(
                    modifier = Modifier.align(Alignment.BottomStart),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    PadButton("▲") { clickSound() }
                    Row(horizontalArrangement = Arrangement.spacedBy(28.dp)) {
                        PadButton("◀") {
                            clickSound()
                            selectedLibraryIndex = (selectedLibraryIndex - 1 + libraryGames.size) % libraryGames.size
                        }
                        PadButton("▶") {
                            clickSound()
                            selectedLibraryIndex = (selectedLibraryIndex + 1) % libraryGames.size
                        }
                    }
                    PadButton("▼") { clickSound() }
                }

                Column(
                    modifier = Modifier.align(Alignment.BottomEnd),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    PadButton("△") { clickSound() }
                    Row(horizontalArrangement = Arrangement.spacedBy(28.dp)) {
                        PadButton("□") { clickSound() }
                        PadButton("○") { clickSound(); isPlaying = false }
                    }
                    PadButton("×") { clickSound(); isPlaying = !isPlaying }
                }
            }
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

fun readBatteryPercent(context: Context): Int {
    val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    val level = intent?.getIntExtra(BatteryManager.EXTRA_LEVEL, 80) ?: 80
    val scale = intent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
    return if (scale > 0) (level * 100) / scale else 80
}
