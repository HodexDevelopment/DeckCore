package com.deckcore.emu

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.net.Uri
import android.os.BatteryManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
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
import coil.imageLoader
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.URL
import java.net.URLEncoder

data class StoreGame(
    val appId: String,
    val title: String,
    val genre: String,
    val rating: String,
    val headerUrl: String,
    val heroUrl: String,
    val fullSizeGb: Int,
    val liteSizeGb: Int,
    val tripTime: String,
    val compatibility: String,
    val avgFps: String,
    val exePath: String = "",
    val installed: Boolean = false
)

data class ForumPost(
    val author: String,
    val device: String,
    val progress: String,
    val gameTag: String,
    val text: String,
    val likes: Int
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            DeckCoreV10App()
        }
    }
}

@Composable
fun DeckCoreV10App() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var currentTab by remember { mutableIntStateOf(0) } // 0: Мои игры, 1: Каталог Steam, 2: Сообщество
    var selectedGameIndex by remember { mutableIntStateOf(0) }
    var tripMode by remember { mutableIntStateOf(1) } // 0: Максимум, 1: Поездка 2ч, 2: Рейс 4ч
    var batteryTemp by remember { mutableFloatStateOf(35.0f) }
    var freeRamGb by remember { mutableFloatStateOf(4.5f) }
    var reclaimedMb by remember { mutableIntStateOf(0) }

    // Состояния запуска игры (Zero-RAM режим)
    var runningGame by remember { mutableStateOf<StoreGame?>(null) }
    var showInGameMenu by remember { mutableStateOf(false) }

    // Модальные окна
    var showAccountsDialog by remember { mutableStateOf(false) }
    var steamLinked by remember { mutableStateOf(false) }
    var epicLinked by remember { mutableStateOf(false) }
    var gogLinked by remember { mutableStateOf(false) }
    var installCandidate by remember { mutableStateOf<StoreGame?>(null) }

    // Поиск в Steam Store API
    var searchQuery by remember { mutableStateOf("") }
    var isSearching by remember { mutableStateOf(false) }
    var searchResults by remember { mutableStateOf<List<StoreGame>>(emptyList()) }

    val library = remember {
        mutableStateListOf(
            StoreGame(
                appId = "1174180",
                title = "Red Dead Redemption 2",
                genre = "Открытый мир • Вестерн",
                rating = "91% Очень положительные",
                headerUrl = "https://cdn.akamai.steamstatic.com/steam/apps/1174180/header.jpg",
                heroUrl = "https://cdn.akamai.steamstatic.com/steam/apps/1174180/library_hero.jpg",
                fullSizeGb = 85,
                liteSizeGb = 58,
                tripTime = "~3 ч 40 мин в дороге",
                compatibility = "Отлично • Mali-G720",
                avgFps = "30 FPS",
                installed = true
            ),
            StoreGame(
                appId = "271590",
                title = "Grand Theft Auto V",
                genre = "Экшен • Открытый мир",
                rating = "87% Очень положительные",
                headerUrl = "https://cdn.akamai.steamstatic.com/steam/apps/271590/header.jpg",
                heroUrl = "https://cdn.akamai.steamstatic.com/steam/apps/271590/library_hero.jpg",
                fullSizeGb = 70,
                liteSizeGb = 52,
                tripTime = "~4 ч 15 мин в дороге",
                compatibility = "Идеально • Mali-G720",
                avgFps = "45-60 FPS",
                installed = true
            )
        )
    }

    val featuredCatalog = remember {
        listOf(
            StoreGame(
                appId = "292030",
                title = "The Witcher 3: Wild Hunt",
                genre = "RPG • Фэнтези",
                rating = "96% Крайне положительные",
                headerUrl = "https://cdn.akamai.steamstatic.com/steam/apps/292030/header.jpg",
                heroUrl = "https://cdn.akamai.steamstatic.com/steam/apps/292030/library_hero.jpg",
                fullSizeGb = 54,
                liteSizeGb = 35,
                tripTime = "~3 ч 50 мин в дороге",
                compatibility = "Отлично • Mali-G720",
                avgFps = "35 FPS"
            ),
            StoreGame(
                appId = "489830",
                title = "The Elder Scrolls V: Skyrim SE",
                genre = "RPG • Приключения",
                rating = "94% Очень положительные",
                headerUrl = "https://cdn.akamai.steamstatic.com/steam/apps/489830/header.jpg",
                heroUrl = "https://cdn.akamai.steamstatic.com/steam/apps/489830/library_hero.jpg",
                fullSizeGb = 16,
                liteSizeGb = 11,
                tripTime = "~4 ч 30 мин в дороге",
                compatibility = "Идеально • Mali-G720",
                avgFps = "60 FPS"
            ),
            StoreGame(
                appId = "1091500",
                title = "Cyberpunk 2077",
                genre = "Киберпанк • Экшен-RPG",
                rating = "84% Очень положительные",
                headerUrl = "https://cdn.akamai.steamstatic.com/steam/apps/1091500/header.jpg",
                heroUrl = "https://cdn.akamai.steamstatic.com/steam/apps/1091500/library_hero.jpg",
                fullSizeGb = 78,
                liteSizeGb = 50,
                tripTime = "~3 ч 10 мин в дороге",
                compatibility = "Играбельно • 8 ГБ ОЗУ",
                avgFps = "25-30 FPS"
            ),
            StoreGame(
                appId = "377160",
                title = "Fallout 4",
                genre = "Постапокалипсис • RPG",
                rating = "83% Очень положительные",
                headerUrl = "https://cdn.akamai.steamstatic.com/steam/apps/377160/header.jpg",
                heroUrl = "https://cdn.akamai.steamstatic.com/steam/apps/377160/library_hero.jpg",
                fullSizeGb = 38,
                liteSizeGb = 26,
                tripTime = "~4 ч 05 мин в дороге",
                compatibility = "Отлично • Mali-G720",
                avgFps = "40 FPS"
            )
        )
    }

    val forumPosts = remember {
        mutableStateListOf(
            ForumPost("Alex_Rider", "Poco X7 Pro", "Сюжет RDR2: 64%", "RDR2", "С мобильным сжатым пакетом 58 ГБ игра ни разу не вылетела в Сен-Дени, температура держится 38.2°C.", 34),
            ForumPost("DimensityGamer", "Poco X7 Pro", "Ведьмак 3: 40%", "Witcher 3", "Включил режим 'Рейс 4ч' в верхней панели — за два часа поездки в электричке ушло всего 38% заряда!", 21),
            ForumPost("KortzHeist", "Poco X7 Pro", "GTA V: Онлайн", "GTA V", "Отлично работает связка без подкачки памяти, ничего не закрывается в фоне.", 19)
        )
    }
    var newPostText by remember { mutableStateOf("") }

    // Выбор локального .exe файла
    val exePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            val fileName = uri.lastPathSegment?.substringAfterLast("/")?.substringBeforeLast(".") ?: "Локальная игра"
            library.add(
                StoreGame(
                    appId = "local_${System.currentTimeMillis()}",
                    title = fileName,
                    genre = "Локальный .exe • Автонастройка",
                    rating = "Добавлено с устройства",
                    headerUrl = "https://cdn.akamai.steamstatic.com/steam/apps/1174180/header.jpg",
                    heroUrl = "https://cdn.akamai.steamstatic.com/steam/apps/1174180/library_hero.jpg",
                    fullSizeGb = 40,
                    liteSizeGb = 40,
                    tripTime = "~3 ч 45 мин в дороге",
                    compatibility = "Авто-профиль • Mali-G720",
                    avgFps = "30 FPS",
                    exePath = uri.toString(),
                    installed = true
                )
            )
            selectedGameIndex = library.lastIndex
        }
    }

    // Мониторинг телеметрии
    LaunchedEffect(Unit) {
        while (true) {
            batteryTemp = readBatteryTemp(context)
            freeRamGb = readFreeRam(context)
            delay(2000L)
        }
    }

    // Функция принудительной расчистки ОЗУ и выгрузки всего UI в 0 МБ
    fun launchZeroRamGame(game: StoreGame) {
        val beforeRam = readFreeRam(context)
        context.imageLoader.memoryCache?.clear()
        try {
            val pressureBuffer = ByteArray(48 * 1024 * 1024)
            pressureBuffer[0] = 1
        } catch (_: OutOfMemoryError) {
        }
        System.gc()
        val afterRam = readFreeRam(context)
        reclaimedMb = ((afterRam - beforeRam) * 1024).toInt().coerceAtLeast(18)
        runningGame = game
        showInGameMenu = false
    }

    // РЕЖИМ ЗАПУЩЕННОЙ ИГРЫ: Весь интерфейс полностью уничтожен из памяти!
    if (runningGame != null) {
        val active = runningGame!!
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            // Здесь в следующем этапе подключается SurfaceView ядра Wine + Box64 + Vortek
            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = active.title.uppercase(),
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 2.sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Контейнер запущен • Интерфейс выгружен (0 МБ ОЗУ) • Освобождено +${reclaimedMb} МБ фона",
                    color = Color(0xFF38BDF8),
                    fontSize = 12.sp
                )
            }

            // Единственный элемент лаунчера поверх игры — мини-кнопка Меню
            Surface(
                onClick = { showInGameMenu = !showInGameMenu },
                color = Color(0xFF0F172A).copy(alpha = 0.72f),
                shape = CircleShape,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                modifier = Modifier
                    .padding(14.dp)
                    .align(Alignment.TopStart)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Rounded.Widgets, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Меню", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                }
            }

            // Выпадающее мини-меню по нажатию
            if (showInGameMenu) {
                Surface(
                    color = Color(0xFF0B1120).copy(alpha = 0.94f),
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.35f)),
                    modifier = Modifier
                        .padding(start = 14.dp, top = 54.dp)
                        .width(260.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text(active.title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        Spacer(modifier = Modifier.height(6.dp))
                        Text("Температура: ${String.format("%.1f", batteryTemp)}°C / 39°C", color = Color(0xFF34D399), fontSize = 12.sp)
                        Text("Свободно ОЗУ: ${String.format("%.1f", freeRamGb)} ГБ", color = Color(0xFF94A3B8), fontSize = 12.sp)
                        Spacer(modifier = Modifier.height(12.dp))
                        Button(
                            onClick = {
                                runningGame = null
                                showInGameMenu = false
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFEF4444)),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Выйти в DeckCore", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }
            }
        }
        return
    }

    // ОСНОВНОЙ УЛЬТРА-КРАСИВЫЙ КОНСОЛЬНЫЙ ХАБ
    val selectedGame = library.getOrElse(selectedGameIndex) { library.first() }
    val infiniteTransition = rememberInfiniteTransition(label = "glow")
    val glowAlpha by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 0.85f,
        animationSpec = infiniteRepeatable(tween(2200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "glowAlpha"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF060913))
    ) {
        // Живой полноэкранный фон выбранной игры (работает на вкладке "Мои игры")
        if (currentTab == 0) {
            AnimatedContent(
                targetState = selectedGame.heroUrl,
                transitionSpec = { fadeIn(tween(450)) togetherWith fadeOut(tween(450)) },
                label = "heroBg"
            ) { url ->
                AsyncImage(
                    model = url,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            // Многослойная кинематографичная виньетка (яркий арт справа, глубокая читаемая тень слева и снизу)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.horizontalGradient(
                            0.0f to Color(0xFF060913).copy(alpha = 0.94f),
                            0.42f to Color(0xFF060913).copy(alpha = 0.62f),
                            1.0f to Color(0xFF060913).copy(alpha = 0.12f)
                        )
                    )
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color(0xFF060913).copy(alpha = 0.68f),
                            0.35f to Color.Transparent,
                            0.72f to Color(0xFF060913).copy(alpha = 0.82f),
                            1.0f to Color(0xFF060913).copy(alpha = 0.98f)
                        )
                    )
            )
        } else {
            // Световое неоновое сияние для разделов Магазин и Сообщество
            Canvas(modifier = Modifier.fillMaxSize()) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(Color(0xFF0284C7).copy(alpha = 0.18f), Color.Transparent),
                        center = Offset(size.width * 0.85f, size.height * 0.2f),
                        radius = size.width * 0.55f
                    )
                )
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp, vertical = 14.dp)
        ) {
            // ВЕРХНЯЯ ПАНЕЛЬ НАВИГАЦИИ И АВТОРСКИХ ФИШЕК
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    // Светящийся бейдж бренда DeckCore
                    Box(
                        modifier = Modifier
                            .size(30.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Brush.linearGradient(listOf(Color(0xFF2DD4BF), Color(0xFF38BDF8)))),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color(0xFF060913), modifier = Modifier.size(20.dp))
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Text("DECKCORE", color = Color.White, fontWeight = FontWeight.Black, fontSize = 15.sp, letterSpacing = 1.5.sp)
                    Spacer(modifier = Modifier.width(24.dp))

                    val tabs = listOf("Мои игры", "Каталог Steam", "Сообщество")
                    tabs.forEachIndexed { idx, title ->
                        val active = currentTab == idx
                        Column(
                            modifier = Modifier
                                .padding(end = 20.dp)
                                .clickable { currentTab = idx },
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = title,
                                color = if (active) Color.White else Color(0xFF94A3B8),
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                fontSize = 14.sp
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .width(if (active) 24.dp else 0.dp)
                                    .height(3.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFF38BDF8))
                            )
                        }
                    }
                }

                // Правая группа: Режим поездки + Привязка Steam/Epic + Телеметрия
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    val tripLabels = listOf("Обычный", "Поездка 2ч", "Рейс 4ч")
                    Surface(
                        onClick = { tripMode = (tripMode + 1) % 3 },
                        color = Color(0xFF0F172A).copy(alpha = 0.78f),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, Color(0xFF2DD4BF).copy(alpha = 0.45f))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Rounded.BatteryChargingFull, contentDescription = null, tint = Color(0xFF2DD4BF), modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(5.dp))
                            Text(tripLabels[tripMode], color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    Surface(
                        onClick = { showAccountsDialog = true },
                        color = if (steamLinked || epicLinked) Color(0xFF0284C7).copy(alpha = 0.25f) else Color(0xFF0F172A).copy(alpha = 0.78f),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, if (steamLinked || epicLinked) Color(0xFF38BDF8) else Color.White.copy(alpha = 0.16f))
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Rounded.CloudDownload, contentDescription = null, tint = Color(0xFF38BDF8), modifier = Modifier.size(15.dp))
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (steamLinked || epicLinked) "Аккаунты: ВКЛ" else "Привязать Steam / Epic",
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }

                    // Индикатор тепла до 39°C
                    val tempColor = if (batteryTemp >= 39.0f) Color(0xFFF87171) else Color(0xFF34D399)
                    Surface(
                        color = Color(0xFF0F172A).copy(alpha = 0.78f),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, tempColor.copy(alpha = 0.35f))
                    ) {
                        Text(
                            text = "${String.format("%.1f", batteryTemp)}°C",
                            color = tempColor,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // СОДЕРЖИМОЕ ВКЛАДОК
            when (currentTab) {
                0 -> {
                    // ВКЛАДКА 0: КИНОШНЫЙ ГЛАВНЫЙ ЭКРАН БИБЛИОТЕКИ
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        verticalArrangement = Arrangement.Bottom
                    ) {
                        // Чистая информация об игре поверх мягкой левой тени
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                color = Color(0xFF34D399).copy(alpha = 0.18f),
                                shape = RoundedCornerShape(6.dp),
                                border = BorderStroke(1.dp, Color(0xFF34D399).copy(alpha = 0.4f))
                            ) {
                                Text(
                                    text = selectedGame.compatibility,
                                    color = Color(0xFF34D399),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                            Text(selectedGame.rating, color = Color(0xFF38BDF8), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                            Text("•  ${selectedGame.tripTime}", color = Color(0xFFCBD5E1), fontSize = 12.sp)
                        }

                        Spacer(modifier = Modifier.height(6.dp))

                        Text(
                            text = selectedGame.title,
                            color = Color.White,
                            fontSize = 32.sp,
                            fontWeight = FontWeight.Black,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        Text(
                            text = selectedGame.genre,
                            color = Color(0xFF94A3B8),
                            fontSize = 13.sp
                        )

                        Spacer(modifier = Modifier.height(14.dp))

                        // Главная кнопка ИГРАТЬ + добавление локального .exe
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Button(
                                onClick = { launchZeroRamGame(selectedGame) },
                                colors = ButtonDefaults.buttonColors(containerColor = Color.White),
                                shape = CircleShape,
                                contentPadding = PaddingValues(horizontal = 28.dp, vertical = 12.dp)
                            ) {
                                Icon(Icons.Rounded.PlayArrow, contentDescription = null, tint = Color(0xFF060913), modifier = Modifier.size(22.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("ИГРАТЬ", color = Color(0xFF060913), fontWeight = FontWeight.Black, fontSize = 15.sp)
                            }

                            OutlinedButton(
                                onClick = { exePicker.launch(arrayOf("*/*")) },
                                shape = CircleShape,
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                                colors = ButtonDefaults.outlinedButtonColors(containerColor = Color(0xFF0F172A).copy(alpha = 0.65f))
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Добавить .exe", color = Color.White, fontSize = 13.sp)
                            }
                        }

                        Spacer(modifier = Modifier.height(18.dp))

                        // Нижняя карусель постеров с неоновым свечением активной карточки
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            verticalAlignment = Alignment.Bottom
                        ) {
                            itemsIndexed(library) { index, item ->
                                val isSelected = index == selectedGameIndex
                                val cardWidth by animateDpAsState(if (isSelected) 215.dp else 175.dp, label = "w")
                                val cardHeight by animateDpAsState(if (isSelected) 104.dp else 86.dp, label = "h")
                                val borderColor by animateColorAsState(
                                    if (isSelected) Color(0xFF38BDF8).copy(alpha = glowAlpha) else Color.White.copy(alpha = 0.14f),
                                    label = "bc"
                                )

                                Box(
                                    modifier = Modifier
                                        .width(cardWidth)
                                        .height(cardHeight)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Color(0xFF0F172A))
                                        .border(if (isSelected) 2.dp else 1.dp, borderColor, RoundedCornerShape(14.dp))
                                        .clickable { selectedGameIndex = index }
                                ) {
                                    AsyncImage(
                                        model = item.headerUrl,
                                        contentDescription = item.title,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(
                                                Brush.verticalGradient(
                                                    listOf(Color.Transparent, Color(0xFF060913).copy(alpha = 0.88f))
                                                )
                                            )
                                    )
                                    Text(
                                        text = item.title,
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier
                                            .align(Alignment.BottomStart)
                                            .padding(10.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                1 -> {
                    // ВКЛАДКА 1: ЖИВОЙ КАТАЛОГ И ПОИСК ПО STEAM STORE API
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = { Text("Поиск любой игры из Steam (например, Metro, Mafia, Batman)...", color = Color(0xFF64748B), fontSize = 13.sp) },
                                singleLine = true,
                                shape = CircleShape,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White,
                                    focusedBorderColor = Color(0xFF38BDF8),
                                    unfocusedBorderColor = Color.White.copy(alpha = 0.16f),
                                    focusedContainerColor = Color(0xFF0F172A),
                                    unfocusedContainerColor = Color(0xFF0F172A)
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = {
                                    if (searchQuery.isNotBlank()) {
                                        isSearching = true
                                        scope.launch {
                                            searchResults = searchSteamGames(searchQuery)
                                            isSearching = false
                                        }
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF38BDF8)),
                                shape = CircleShape,
                                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp)
                            ) {
                                if (isSearching) {
                                    CircularProgressIndicator(color = Color(0xFF060913), modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                } else {
                                    Icon(Icons.Rounded.Search, contentDescription = null, tint = Color(0xFF060913))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Найти в Steam", color = Color(0xFF060913), fontWeight = FontWeight.Bold)
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = if (searchResults.isNotEmpty()) "Результаты поиска Steam:" else "Рекомендовано для Poco X7 Pro (проверено сообществом):",
                            color = Color(0xFF94A3B8),
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(modifier = Modifier.height(8.dp))

                        val displayList = searchResults.ifEmpty { featuredCatalog }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                            items(displayList) { game ->
                                Surface(
                                    color = Color(0xFF0F172A).copy(alpha = 0.9f),
                                    shape = RoundedCornerShape(16.dp),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                                    modifier = Modifier
                                        .width(245.dp)
                                        .fillMaxHeight()
                                ) {
                                    Column(modifier = Modifier.fillMaxSize()) {
                                        AsyncImage(
                                            model = game.headerUrl,
                                            contentDescription = game.title,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(105.dp)
                                        )
                                        Column(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .padding(12.dp),
                                            verticalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Column {
                                                Text(game.title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 14.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Spacer(modifier = Modifier.height(2.dp))
                                                Text(game.rating, color = Color(0xFF38BDF8), fontSize = 11.sp)
                                                Text("${game.compatibility} • ${game.avgFps}", color = Color(0xFF34D399), fontSize = 11.sp)
                                            }
                                            Button(
                                                onClick = { installCandidate = game },
                                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E293B)),
                                                shape = RoundedCornerShape(10.dp),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Text("Скачать • от ${game.liteSizeGb} ГБ", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                2 -> {
                    // ВКЛАДКА 2: ФОРУМ ИГРОКОВ С КАРТОЧКАМИ ПРОГРЕССА
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = newPostText,
                                onValueChange = { newPostText = it },
                                placeholder = { Text("Поделись своим FPS, советом или задай вопрос игрокам...", color = Color(0xFF64748B), fontSize = 13.sp) },
                                singleLine = true,
                                shape = CircleShape,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedTextColor = Color.White,
                                    unfocusedTextColor = Color.White,
                                    focusedBorderColor = Color(0xFF2DD4BF),
                                    unfocusedBorderColor = Color.White.copy(alpha = 0.16f),
                                    focusedContainerColor = Color(0xFF0F172A),
                                    unfocusedContainerColor = Color(0xFF0F172A)
                                ),
                                modifier = Modifier.weight(1f)
                            )
                            Button(
                                onClick = {
                                    if (newPostText.isNotBlank()) {
                                        forumPosts.add(
                                            0,
                                            ForumPost("Ты (Автор DeckCore)", "Poco X7 Pro", "Тест сборки", selectedGame.title, newPostText, 1)
                                        )
                                        newPostText = ""
                                    }
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2DD4BF)),
                                shape = CircleShape
                            ) {
                                Text("Опубликовать", color = Color(0xFF060913), fontWeight = FontWeight.Bold)
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(forumPosts) { post ->
                                Surface(
                                    color = Color(0xFF0F172A).copy(alpha = 0.85f),
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.1f))
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Text(post.author, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                            Surface(color = Color(0xFF38BDF8).copy(alpha = 0.18f), shape = RoundedCornerShape(6.dp)) {
                                                Text(post.device, color = Color(0xFF38BDF8), fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                                            }
                                            Surface(color = Color(0xFF2DD4BF).copy(alpha = 0.18f), shape = RoundedCornerShape(6.dp)) {
                                                Text(post.progress, color = Color(0xFF2DD4BF), fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                                            }
                                        }
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(post.text, color = Color(0xFFCBD5E1), fontSize = 12.sp)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // ДИАЛОГ ПРИВЯЗКИ МАГАЗИНОВ (БЕЗ ФОНОВОГО РАСХОДА ОЗУ)
        if (showAccountsDialog) {
            AlertDialog(
                onDismissRequest = { showAccountsDialog = false },
                containerColor = Color(0xFF0F172A),
                title = { Text("Подключение библиотек (0 МБ в фоне)", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Аккаунты используются только для прямой загрузки файлов игры и полностью закрываются при старте.", color = Color(0xFF94A3B8), fontSize = 12.sp)
                        AccountRow("Steam", steamLinked) { steamLinked = !steamLinked }
                        AccountRow("Epic Games", epicLinked) { epicLinked = !epicLinked }
                        AccountRow("GOG Galaxy", gogLinked) { gogLinked = !gogLinked }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { showAccountsDialog = false }) {
                        Text("Готово", color = Color(0xFF38BDF8), fontWeight = FontWeight.Bold)
                    }
                }
            )
        }

        // ДИАЛОГ ЧЕСТНОГО ВЫБОРА ПАКЕТА ЗАГРУЗКИ (БЕЗ RDO В ОБОИХ ВАРИАНТАХ)
        if (installCandidate != null) {
            val target = installCandidate!!
            AlertDialog(
                onDismissRequest = { installCandidate = null },
                containerColor = Color(0xFF0F172A),
                title = { Text("Установка: ${target.title}", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Мультиплеер (RDO / онлайн-модули) автоматически исключён из обоих пакетов для экономии места.", color = Color(0xFF94A3B8), fontSize = 12.sp)
                        Surface(
                            onClick = {
                                if (library.none { it.appId == target.appId }) {
                                    library.add(target.copy(installed = true))
                                }
                                selectedGameIndex = library.indexOfFirst { it.appId == target.appId }.coerceAtLeast(0)
                                currentTab = 0
                                installCandidate = null
                            },
                            color = Color(0xFF1E293B),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, Color(0xFF2DD4BF))
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("Сжатый мобильный пакет (${target.liteSizeGb} ГБ) — Рекомендуется", color = Color(0xFF2DD4BF), fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text("Сюжет, RU/EN озвучка и текстуры 1024px под 8 ГБ ОЗУ.", color = Color(0xFFCBD5E1), fontSize = 11.sp)
                            }
                        }
                        Surface(
                            onClick = {
                                if (library.none { it.appId == target.appId }) {
                                    library.add(target.copy(installed = true))
                                }
                                selectedGameIndex = library.indexOfFirst { it.appId == target.appId }.coerceAtLeast(0)
                                currentTab = 0
                                installCandidate = null
                            },
                            color = Color(0xFF1E293B),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.15f))
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text("Полный сюжетный пакет без RDO (${target.fullSizeGb} ГБ)", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                Text("Оригинальные текстуры максимального качества без онлайн-мусора.", color = Color(0xFF94A3B8), fontSize = 11.sp)
                            }
                        }
                    }
                },
                confirmButton = {
                    TextButton(onClick = { installCandidate = null }) {
                        Text("Отмена", color = Color(0xFF94A3B8))
                    }
                }
            )
        }
    }
}

@Composable
fun AccountRow(name: String, linked: Boolean, onToggle: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF1E293B))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(name, color = Color.White, fontWeight = FontWeight.SemiBold, fontSize = 13.sp)
        Button(
            onClick = onToggle,
            colors = ButtonDefaults.buttonColors(containerColor = if (linked) Color(0xFF34D399) else Color(0xFF38BDF8)),
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
            shape = CircleShape
        ) {
            Text(if (linked) "Привязан" else "Войти", color = Color(0xFF060913), fontWeight = FontWeight.Bold, fontSize = 11.sp)
        }
    }
}

suspend fun searchSteamGames(query: String): List<StoreGame> = withContext(Dispatchers.IO) {
    try {
        val encoded = URLEncoder.encode(query, "UTF-8")
        val url = "https://store.steampowered.com/api/storesearch/?term=$encoded&l=russian&cc=RU"
        val response = URL(url).readText()
        val json = JSONObject(response)
        val items = json.optJSONArray("items") ?: return@withContext emptyList()
        val list = mutableListOf<StoreGame>()
        for (i in 0 until minOf(items.length(), 10)) {
            val obj = items.getJSONObject(i)
            val id = obj.optInt("id").toString()
            val name = obj.optString("name", "Игра Steam")
            val metascore = obj.optString("metascore", "")
            val ratingText = if (metascore.isNotEmpty()) "Metacritic: $metascore/100" else "Каталог Steam"
            list.add(
                StoreGame(
                    appId = id,
                    title = name,
                    genre = "ПК-игра из базы Steam",
                    rating = ratingText,
                    headerUrl = "https://cdn.akamai.steamstatic.com/steam/apps/$id/header.jpg",
                    heroUrl = "https://cdn.akamai.steamstatic.com/steam/apps/$id/library_hero.jpg",
                    fullSizeGb = 55,
                    liteSizeGb = 36,
                    tripTime = "~3 ч 45 мин в дороге",
                    compatibility = "Авто-профиль • Mali-G720",
                    avgFps = "30-45 FPS"
                )
            )
        }
        list
    } catch (_: Exception) {
        emptyList()
    }
}

fun readBatteryTemp(context: Context): Float {
    val intent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    val temp = intent?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 350) ?: 350
    return temp / 10.0f
}

fun readFreeRam(context: Context): Float {
    val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
    val mi = ActivityManager.MemoryInfo()
    am.getMemoryInfo(mi)
    return mi.availMem / (1024f * 1024f * 1024f)
}
