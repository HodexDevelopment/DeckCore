package com.deckcore.emu

import android.content.Context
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
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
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
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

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
    var showControlCenter by remember { mutableStateOf(false) }

    var integrityReport by remember { mutableStateOf<ValidationReport?>(null) }
    var isCheckingIntegrity by remember { mutableStateOf(false) }

    var seamlessLaunchingGame by remember { mutableStateOf<GameEntry?>(null) }
    var seamlessFadeOut by remember { mutableStateOf(false) }

    val currentGame = games.getOrElse(selectedGameIndex) { games.first() }
    val isSystemTile = Ps5SystemApps.isSystemTile(currentGame)

    LaunchedEffect(isSystemTile, topTab) {
        if (topTab == 0 && !isSystemTile) {
            audio.stopAmbient()
        } else {
            audio.startAmbient()
        }
    }

    DisposableEffect(Unit) {
        onDispose { audio.stopAmbient() }
    }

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
            val resolved = SmartGameResolver.resolveFromUri(context, uri)
            val existingIdx = games.indexOfFirst {
                it.exePath.equals(resolved.exePath, ignoreCase = true) ||
                it.title.equals(resolved.title, ignoreCase = true)
            }
            if (existingIdx >= 0) {
                selectedGameIndex = existingIdx
                topTab = 0
                audio.play("deck_ui_focus_change.wav")
                statusToast = "Игра уже добавлена: ${resolved.title}"
            } else {
                games.add(resolved)
                DeckCoreStorage.saveGames(context, games.drop(2))
                selectedGameIndex = games.lastIndex
                topTab = 0
                audio.play("deck_ui_achievement_01.wav")
                statusToast = "Добавлено: ${resolved.title}"
            }
        }
    }

    fun startSeamlessLaunch(game: GameEntry) {
        audio.play("deck_ui_launch_game.wav")
        seamlessFadeOut = false
        seamlessLaunchingGame = game
        scope.launch {
            delay(2000)
            seamlessFadeOut = true
            delay(450)
            audio.stopAmbient()
            val intent = Intent(context, DeckCoreEngineActivity::class.java).apply {
                putExtra("EXE_PATH", game.exePath)
                putExtra("GAME_TITLE", game.title)
                putExtra("GRAPHICS_PRESET", "PS5_QUALITY_LITE")
            }
            context.startActivity(intent)
            seamlessLaunchingGame = null
            seamlessFadeOut = false
        }
    }

    val steamNickname = remember(showProfileDialog) {
        context.getSharedPreferences("deckcore_steam_prefs", Context.MODE_PRIVATE)
            .getString("steam_nickname", null)
    }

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
                            fontFamily = SstFontFamily,
                            color = if (active) Color.White else Color(0x99FFFFFF),
                            fontSize = if (active) 20.sp else 18.sp,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                            modifier = Modifier.clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                if (topTab != idx) {
                                    audio.play("deck_ui_tab_transition_01.wav")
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
                            audio.play("deck_ui_default_activation.wav")
                            topTab = 1
                        },
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(Color(0x22FFFFFF))
                    ) {
                        Icon(Icons.Rounded.Search, contentDescription = "Поиск", tint = Color.White)
                    }

                    IconButton(
                        onClick = {
                            audio.play("deck_ui_into_game_detail.wav")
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
                                audio.play("deck_ui_show_modal.wav")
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
                            Text(steamNickname, fontFamily = SstFontFamily, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    Text(
                        text = currentTime,
                        fontFamily = SstFontFamily,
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
                                targetValue = if (isSelected) 92f else 66f,
                                animationSpec = tween(220, easing = FastOutSlowInEasing),
                                label = "tileSize"
                            )

                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Box(
                                    modifier = Modifier
                                        .size(tileSize.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color(0xCC101622))
                                        .border(
                                            width = if (isSelected) 2.dp else 1.dp,
                                            color = if (isSelected) Color.White else Color(0x33FFFFFF),
                                            shape = RoundedCornerShape(8.dp)
                                        )
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null
                                        ) {
                                            if (selectedGameIndex != index) {
                                                audio.play("deck_ui_focus_change.wav")
                                                selectedGameIndex = index
                                            }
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
                                    Text(
                                        text = item.title,
                                        fontFamily = SstFontFamily,
                                        color = Color(0xCCFFFFFF),
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(top = 4.dp).widthIn(max = 96.dp)
                                    )
                                }
                            }
                        }

                        item {
                            Box(
                                modifier = Modifier
                                    .size(66.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0x55121826))
                                    .border(1.dp, Color(0x44FFFFFF), RoundedCornerShape(8.dp))
                                    .clickable {
                                        audio.play("deck_ui_default_activation.wav")
                                        exePicker.launch(arrayOf("*/*"))
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Add, contentDescription = "Добавить .exe", tint = Color.White, modifier = Modifier.size(26.dp))
                            }
                        }
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    if (isSystemTile) {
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
                                    fontFamily = SstFontFamily,
                                    color = Color.White,
                                    fontSize = 30.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = currentGame.subtitle,
                                    fontFamily = SstFontFamily,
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
                                        Text("Играть", fontFamily = SstFontFamily, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                                    }

                                    IconButton(
                                        onClick = {
                                            audio.play("deck_ui_show_modal.wav")
                                            showIntegrityDialog = true
                                            isCheckingIntegrity = true
                                            scope.launch {
                                                val targetDir = File(currentGame.exePath).parentFile ?: File("/storage/emulated/0/Games/RDR2")
                                                integrityReport = GameIntegrityValidator.validateGameDirectory(targetDir.absolutePath)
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
                                            audio.play("deck_ui_into_game_detail.wav")
                                            showTrophiesDialog = true
                                        }
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text("ПРОГРЕСС", fontFamily = SstFontFamily, color = Color(0x88FFFFFF), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text("${currentGame.storyPercent}% • ${currentGame.playTimeHours}", fontFamily = SstFontFamily, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                        Text(currentGame.currentChapter, fontFamily = SstFontFamily, color = Color(0x99FFFFFF), fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                }

                                Surface(
                                    color = Color(0x66121826),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, Color(0x26FFFFFF)),
                                    modifier = Modifier
                                        .width(170.dp)
                                        .clickable {
                                            audio.play("deck_ui_into_game_detail.wav")
                                            showTrophiesDialog = true
                                        }
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text("ПРИЗЫ", fontFamily = SstFontFamily, color = Color(0x88FFFFFF), fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text("${currentGame.trophiesUnlocked} / ${currentGame.trophiesTotal}", fontFamily = SstFontFamily, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                        Text("Нажмите для просмотра", fontFamily = SstFontFamily, color = Color(0x99FFFFFF), fontSize = 11.sp)
                                    }
                                }
                            }
                        }
                    }
                }

                1 -> {
                    LiveSteamCatalogTab(
                        existingGames = games,
                        onAddCatalogGame = { newGame ->
                            val already = games.any {
                                it.id == newGame.id || it.title.equals(newGame.title, ignoreCase = true)
                            }
                            if (already) {
                                statusToast = "Игра уже в библиотеке: ${newGame.title}"
                            } else {
                                games.add(newGame)
                                DeckCoreStorage.saveGames(context, games.drop(2))
                                selectedGameIndex = games.lastIndex
                                topTab = 0
                                audio.play("deck_ui_achievement_01.wav")
                                statusToast = "Добавлено в библиотеку: ${newGame.title}"
                            }
                        }
                    )
                }

                2 -> {
                    CommunityForumTab()
                }
            }
        }

        Surface(
            color = Color(0x99121826),
            shape = CircleShape,
            border = BorderStroke(1.dp, Color(0x33FFFFFF)),
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(bottom = 8.dp)
                .clickable {
                    audio.play("deck_ui_show_modal.wav")
                    showControlCenter = !showControlCenter
                }
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)
            ) {
                Icon(
                    imageVector = if (showControlCenter) Icons.Rounded.KeyboardArrowDown else Icons.Rounded.KeyboardArrowUp,
                    contentDescription = "Control Center",
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
                Text("Control Center", fontFamily = SstFontFamily, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium)
            }
        }

        if (showControlCenter) {
            Surface(
                color = Color(0xF00B101B),
                shape = RoundedCornerShape(topStart = 18.dp, topEnd = 18.dp),
                border = BorderStroke(1.dp, Color(0x33FFFFFF)),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = 48.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(onClick = { showControlCenter = false }) {
                        Text("Главная PS5", fontFamily = SstFontFamily, color = Color.White)
                    }
                    TextButton(onClick = {
                        showControlCenter = false
                        audio.play("deck_ui_into_game_detail.wav")
                        showSettingsDialog = true
                    }) {
                        Text("Пресет: PS5 Quality Lite (30 FPS)", fontFamily = SstFontFamily, color = Color(0xFF60A5FA))
                    }
                    TextButton(onClick = {
                        showControlCenter = false
                        audio.play("deck_ui_show_modal.wav")
                        showProfileDialog = true
                    }) {
                        Text("Профиль и Steam", fontFamily = SstFontFamily, color = Color.White)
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
                    fontFamily = SstFontFamily,
                    color = Color.White,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp)
                )
            }
        }

        if (showProfileDialog) {
            AlertDialog(
                onDismissRequest = {
                    audio.play("deck_ui_hide_modal.wav")
                    showProfileDialog = false
                },
                title = { Text("Профиль DeckCore & Steam", fontFamily = SstFontFamily) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Устройство: Poco X7 Pro (Dimensity 8400 Ultra • Mali-G720)", fontFamily = SstFontFamily)
                        Text("Статус Steam: ${steamNickname ?: "Не привязан"}", fontFamily = SstFontFamily)
                    }
                },
                confirmButton = {
                    Button(onClick = {
                        val steamUrl = "https://steamcommunity.com/openid/login?openid.ns=http://specs.openid.net/auth/2.0&openid.mode=checkid_setup&openid.return_to=https://deckcore.emu/auth&openid.realm=https://deckcore.emu&openid.identity=http://specs.openid.net/auth/2.0/identifier_select&openid.claimed_id=http://specs.openid.net/auth/2.0/identifier_select"
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(steamUrl)))
                        }
                        showProfileDialog = false
                    }) {
                        Text("Войти через Steam", fontFamily = SstFontFamily)
                    }
                },
                dismissButton = {
                    TextButton(onClick = {
                        audio.play("deck_ui_hide_modal.wav")
                        showProfileDialog = false
                    }) {
                        Text("Закрыть", fontFamily = SstFontFamily)
                    }
                }
            )
        }

        if (showSettingsDialog || showTrophiesDialog) {
            TrophiesAndSettingsModal(
                selectedGame = currentGame,
                initialTab = if (showTrophiesDialog) 0 else 1,
                onClose = {
                    audio.play("deck_ui_hide_modal.wav")
                    showSettingsDialog = false
                    showTrophiesDialog = false
                }
            )
        }

        if (showIntegrityDialog) {
            IntegrityCheckModal(
                gameTitle = currentGame.title,
                isChecking = isCheckingIntegrity,
                report = integrityReport,
                onClose = {
                    audio.play("deck_ui_hide_modal.wav")
                    showIntegrityDialog = false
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
