package com.deckcore.emu

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import coil.compose.AsyncImage
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    background = Color(0xFF060911),
                    surface = Color(0xFF0D1424),
                    primary = Color.White,
                    onPrimary = Color(0xFF060911)
                ),
                typography = Typography().copy(
                    displayLarge = Typography().displayLarge.copy(fontFamily = SstFontFamily),
                    headlineLarge = Typography().headlineLarge.copy(fontFamily = SstFontFamily),
                    headlineMedium = Typography().headlineMedium.copy(fontFamily = SstFontFamily),
                    titleLarge = Typography().titleLarge.copy(fontFamily = SstFontFamily),
                    titleMedium = Typography().titleMedium.copy(fontFamily = SstFontFamily),
                    bodyLarge = Typography().bodyLarge.copy(fontFamily = SstFontFamily),
                    bodyMedium = Typography().bodyMedium.copy(fontFamily = SstFontFamily),
                    labelLarge = Typography().labelLarge.copy(fontFamily = SstFontFamily)
                )
            ) {
                Surface(modifier = Modifier.fillMaxSize(), color = Color(0xFF060911)) {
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

    val games = remember {
        mutableStateListOf<GameEntry>().apply {
            addAll(Ps5SystemApps.getSystemTiles())
            addAll(DeckCoreStorage.loadGames(context))
        }
    }

    var selectedGameIndex by remember { mutableIntStateOf(if (games.size > 2) 2 else 0) }
    var topTab by remember { mutableIntStateOf(0) }
    var activeModal by remember { mutableStateOf<String?>(null) }
    var showControlCenter by remember { mutableStateOf(false) }
    var launchingGame by remember { mutableStateOf<GameEntry?>(null) }
    var statusToast by remember { mutableStateOf<String?>(null) }
    var clockText by remember { mutableStateOf("12:00") }

    var validationReport by remember { mutableStateOf<List<ValidationItem>>(emptyList()) }
    var validationSummary by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        while (true) {
            clockText = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
            delay(15_000L)
        }
    }

    LaunchedEffect(statusToast) {
        if (statusToast != null) {
            delay(3200L)
            statusToast = null
        }
    }

    val safeIndex = selectedGameIndex.coerceIn(0, (games.size - 1).coerceAtLeast(0))
    val currentGame = games.getOrNull(safeIndex)

    val exePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val resolved = SmartGameResolver.resolveFromUri(context, uri)
            if (games.none { it.title.equals(resolved.title, ignoreCase = true) }) {
                games.add(resolved)
                DeckCoreStorage.saveGames(context, games.drop(2))
                selectedGameIndex = games.lastIndex
                topTab = 0
                audio.play("deck_ui_toast")
                statusToast = "В библиотеке: ${resolved.title}"
            } else {
                statusToast = "${resolved.title} уже в библиотеке"
            }
        }
    }

    fun startSeamlessLaunch(game: GameEntry) {
        scope.launch {
            audio.play("deck_ui_launch_game")
            launchingGame = game
            delay(2400L)
            val intent = Intent(context, DeckCoreEngineActivity::class.java).apply {
                putExtra("GAME_TITLE", game.title)
                putExtra("GAME_EXE_PATH", game.exePath)
            }
            context.startActivity(intent)
            delay(300L)
            launchingGame = null
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(Color(0xFF060911))) {
        Image(
            painter = painterResource(id = R.drawable.background_static),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        if (currentGame != null && topTab == 0) {
            AsyncImage(
                model = currentGame.heroUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        Box(
            modifier = Modifier.fillMaxSize().background(
                Brush.horizontalGradient(
                    0.0f to Color(0xE8050811),
                    0.45f to Color(0x99050811),
                    1.0f to Color(0x33050811)
                )
            )
        )
        Box(
            modifier = Modifier.fillMaxSize().background(
                Brush.verticalGradient(
                    0.0f to Color(0xB3050811),
                    0.35f to Color(0x22050811),
                    1.0f to Color(0xF0050811)
                )
            )
        )

        AnimatedVisibility(
            visible = launchingGame == null,
            enter = fadeIn(tween(300)),
            exit = fadeOut(tween(450))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 32.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(26.dp), verticalAlignment = Alignment.CenterVertically) {
                        val tabs = listOf("Игры", "Каталог", "Сообщество")
                        tabs.forEachIndexed { idx, label ->
                            val active = topTab == idx
                            Text(
                                text = label,
                                color = if (active) Color.White else Color.White.copy(alpha = 0.52f),
                                fontSize = if (active) 20.sp else 18.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                                modifier = Modifier.clickable {
                                    audio.play("deck_ui_tab_transition_01")
                                    topTab = idx
                                }
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = {
                            audio.play("deck_ui_into_game_detail")
                            activeModal = "settings"
                        }, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Rounded.Search, contentDescription = "Поиск", tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(20.dp))
                        }
                        IconButton(onClick = {
                            audio.play("deck_ui_into_game_detail")
                            activeModal = "settings"
                        }, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Rounded.Settings, contentDescription = "Настройки", tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(20.dp))
                        }
                        Box(
                            modifier = Modifier
                                .size(30.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF1A6BFF))
                                .clickable {
                                    audio.play("deck_ui_into_game_detail")
                                    activeModal = "profile"
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Person, contentDescription = "Профиль", tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                        Text(
                            text = clockText,
                            color = Color.White.copy(alpha = 0.9f),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }

                when (topTab) {
                    0 -> {
                        Column(modifier = Modifier.fillMaxWidth().weight(1f), verticalArrangement = Arrangement.SpaceBetween) {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(top = 10.dp)
                            ) {
                                itemsIndexed(games) { index, item ->
                                    val isSelected = index == safeIndex
                                    val tileSize = if (isSelected) 64.dp else 54.dp
                                    Column(horizontalAlignment = Alignment.Start) {
                                        Box(
                                            modifier = Modifier
                                                .size(tileSize)
                                                .clip(RoundedCornerShape(6.dp))
                                                .background(Color(0xFF12192B))
                                                .border(
                                                    width = if (isSelected) 1.5.dp else 0.dp,
                                                    color = if (isSelected) Color.White else Color.Transparent,
                                                    shape = RoundedCornerShape(6.dp)
                                                )
                                                .clickable {
                                                    audio.play("deck_ui_navigation")
                                                    selectedGameIndex = index
                                                },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (Ps5SystemApps.isSystemTile(item)) {
                                                Ps5SystemApps.SystemTileIcon(game = item)
                                            } else {
                                                AsyncImage(
                                                    model = item.coverUrl,
                                                    contentDescription = item.title,
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.fillMaxSize()
                                                )
                                            }
                                        }
                                        if (isSelected) {
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                text = item.title,
                                                color = Color.White.copy(alpha = 0.85f),
                                                fontSize = 11.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.width(120.dp)
                                            )
                                        }
                                    }
                                }

                                item {
                                    Box(
                                        modifier = Modifier
                                            .size(54.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(Color.White.copy(alpha = 0.12f))
                                            .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(6.dp))
                                            .clickable {
                                                audio.play("deck_ui_default_activation")
                                                exePicker.launch(arrayOf("*/*"))
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Rounded.Add, contentDescription = "Добавить .exe", tint = Color.White, modifier = Modifier.size(24.dp))
                                    }
                                }
                            }

                            if (currentGame != null) {
                                if (Ps5SystemApps.isSystemTile(currentGame)) {
                                    Ps5SystemApps.SystemTileHeroOverlay(
                                        game = currentGame,
                                        onAddGameClick = { exePicker.launch(arrayOf("*/*")) }
                                    )
                                } else {
                                    Row(
                                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.Bottom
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
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                text = currentGame.subtitle,
                                                color = Color.White.copy(alpha = 0.72f),
                                                fontSize = 13.sp
                                            )
                                            Spacer(Modifier.height(14.dp))
                                            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                                Button(
                                                    onClick = { startSeamlessLaunch(currentGame) },
                                                    colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color(0xFF060911)),
                                                    shape = CircleShape,
                                                    contentPadding = PaddingValues(horizontal = 36.dp, vertical = 11.dp)
                                                ) {
                                                    Text("Играть", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                                }
                                                Box(
                                                    modifier = Modifier
                                                        .size(42.dp)
                                                        .clip(CircleShape)
                                                        .background(Color.White.copy(alpha = 0.14f))
                                                        .clickable {
                                                            audio.play("deck_ui_into_game_detail")
                                                            val gameDir = File(currentGame.exePath).parentFile ?: File("/storage/emulated/0/Games/RDR2")
                                                            val report = GameIntegrityValidator.validateDirectory(gameDir)
                                                            validationReport = report
                                                            val okCount = report.count { it.isValid }
                                                            validationSummary = "Проверено файлов: ${report.size} • Успешно: $okCount"
                                                            activeModal = "integrity"
                                                        },
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(Icons.Rounded.MoreHoriz, contentDescription = "Проверка файлов", tint = Color.White)
                                                }
                                            }
                                        }

                                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            Surface(
                                                color = Color(0x8810182A),
                                                shape = RoundedCornerShape(10.dp),
                                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                                                modifier = Modifier.width(128.dp)
                                            ) {
                                                Column(modifier = Modifier.padding(12.dp)) {
                                                    Text("Прогресс", color = Color.White.copy(alpha = 0.65f), fontSize = 11.sp)
                                                    Spacer(Modifier.height(4.dp))
                                                    Text("${currentGame.storyPercent}%", color = Color.White, fontSize = 20.sp, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                            Surface(
                                                color = Color(0x8810182A),
                                                shape = RoundedCornerShape(10.dp),
                                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
                                                modifier = Modifier.width(142.dp).clickable {
                                                    audio.play("deck_ui_into_game_detail")
                                                    activeModal = "trophies"
                                                }
                                            ) {
                                                Column(modifier = Modifier.padding(12.dp)) {
                                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                        Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = Color(0xFFFFD54F), modifier = Modifier.size(14.dp))
                                                        Text("Призы", color = Color.White.copy(alpha = 0.65f), fontSize = 11.sp)
                                                    }
                                                    Spacer(Modifier.height(4.dp))
                                                    Text("${currentGame.trophiesUnlocked} / ${currentGame.trophiesTotal}", color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Bold)
                                                    Text("В игре: ${currentGame.playTimeHours}", color = Color.White.copy(alpha = 0.55f), fontSize = 10.sp)
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    1 -> {
                        Box(modifier = Modifier.weight(1f).padding(vertical = 12.dp)) {
                            LiveSteamCatalogTab(audio = audio) { newGame ->
                                if (games.none { it.title.equals(newGame.title, ignoreCase = true) }) {
                                    games.add(newGame)
                                    DeckCoreStorage.saveGames(context, games.drop(2))
                                    selectedGameIndex = games.lastIndex
                                    topTab = 0
                                    statusToast = "В библиотеке: ${newGame.title}"
                                } else {
                                    statusToast = "${newGame.title} уже в библиотеке"
                                }
                            }
                        }
                    }
                    2 -> {
                        Box(modifier = Modifier.weight(1f).padding(vertical = 12.dp)) {
                            CommunityForumTab(audio = audio)
                        }
                    }
                }

                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    Surface(
                        color = Color(0xAA0F172A),
                        shape = CircleShape,
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f)),
                        modifier = Modifier.clickable {
                            audio.play("quicksysselect")
                            showControlCenter = !showControlCenter
                        }
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = null, tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(16.dp))
                            Text("Control Center", color = Color.White.copy(alpha = 0.85f), fontSize = 12.sp)
                        }
                    }
                }
            }
        }

        if (showControlCenter) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0x9903060D))
                    .clickable { showControlCenter = false },
                contentAlignment = Alignment.BottomCenter
            ) {
                Surface(
                    color = Color(0xF20D1526),
                    shape = RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 48.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(20.dp).fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val ccItems = listOf(
                            Icons.Rounded.Home to "Домой",
                            Icons.Rounded.GridView to "Карточки",
                            Icons.Rounded.Notifications to "Уведомления",
                            Icons.Rounded.SportsEsports to "Геймпад",
                            Icons.Rounded.VolumeUp to "Звук",
                            Icons.Rounded.Settings to "Настройки"
                        )
                        ccItems.forEach { (icon, label) ->
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                modifier = Modifier.clickable {
                                    audio.play("deck_ui_default_activation")
                                    showControlCenter = false
                                    if (label == "Настройки") activeModal = "settings"
                                }
                            ) {
                                Box(
                                    modifier = Modifier.size(44.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.12f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(icon, contentDescription = label, tint = Color.White)
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(label, color = Color.White.copy(alpha = 0.75f), fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }

        when (activeModal) {
            "integrity" -> IntegrityCheckModal(
                gameTitle = currentGame?.title ?: "Red Dead Redemption 2",
                items = validationReport,
                summary = validationSummary,
                onClose = {
                    audio.play("deck_ui_hide_modal")
                    activeModal = null
                }
            )
            "trophies", "settings", "profile" -> TrophiesAndSettingsModal(
                game = currentGame,
                audio = audio,
                onClose = {
                    audio.play("deck_ui_hide_modal")
                    activeModal = null
                }
            )
        }

        statusToast?.let { msg ->
            Box(modifier = Modifier.fillMaxSize().padding(bottom = 52.dp), contentAlignment = Alignment.BottomCenter) {
                Surface(
                    color = Color(0xE6111B30),
                    shape = CircleShape,
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f))
                ) {
                    Text(msg, color = Color.White, fontSize = 12.sp, modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp))
                }
            }
        }

        launchingGame?.let { game ->
            Box(modifier = Modifier.fillMaxSize().background(Color.Black)) {
                AsyncImage(
                    model = game.heroUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }
    }
}
