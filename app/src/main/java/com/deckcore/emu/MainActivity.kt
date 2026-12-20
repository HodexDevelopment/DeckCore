package com.deckcore.emu

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Environment
import android.provider.Settings
import android.view.View
import android.view.WindowInsets
import android.view.WindowInsetsController
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableImmersiveFullscreen()
        requestAllFilesPermissionIfNeeded()

        setContent {
            MaterialTheme {
                DeckCorePs5HomeScreen()
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) enableImmersiveFullscreen()
    }

    private fun enableImmersiveFullscreen() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            window.setDecorFitsSystemWindows(false)
            window.insetsController?.let { controller ->
                controller.hide(WindowInsets.Type.statusBars() or WindowInsets.Type.navigationBars())
                controller.systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            }
        } else {
            @Suppress("DEPRECATION")
            window.decorView.systemUiVisibility = (
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                    or View.SYSTEM_UI_FLAG_FULLSCREEN
                    or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                    or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
            )
        }
    }

    private fun requestAllFilesPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R && !Environment.isExternalStorageManager()) {
            runCatching {
                val intent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION).apply {
                    data = Uri.parse("package:$packageName")
                }
                startActivity(intent)
            }
        }
    }
}

@Composable
fun DeckCorePs5HomeScreen() {
    val context = LocalContext.current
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

    var selectedTab by remember { mutableIntStateOf(0) } // 0 = Игры, 1 = Каталог, 2 = Сообщество
    var selectedIndex by remember { mutableIntStateOf(0) }
    var isLaunchingArt by remember { mutableStateOf(false) }
    var showControlCenter by remember { mutableStateOf(false) }
    var showTrophiesSettings by remember { mutableStateOf(false) }
    var integrityReport by remember { mutableStateOf<ValidationReport?>(null) }
    var integrityGameTitle by remember { mutableStateOf("") }
    var currentTime by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        val fmt = SimpleDateFormat("HH:mm", Locale.getDefault())
        while (true) {
            currentTime = fmt.format(Date())
            delay(10_000L)
        }
    }

    val safeIndex = selectedIndex.coerceIn(0, (games.size - 1).coerceAtLeast(0))
    val currentGame = games.getOrNull(safeIndex)

    val exePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            audio.play("deck_ui_toast.wav")
            val resolved = SmartGameResolver.resolveFromUri(context, uri)
            val existingIdx = games.indexOfFirst { it.title.equals(resolved.title, ignoreCase = true) }
            if (existingIdx >= 0) {
                games[existingIdx] = resolved
                selectedIndex = existingIdx
            } else {
                games.add(resolved)
                selectedIndex = games.lastIndex
            }
            DeckCoreStorage.saveGames(context, games.drop(2))
            selectedTab = 0
        }
    }

    LaunchedEffect(isLaunchingArt) {
        if (isLaunchingArt && currentGame != null && !Ps5SystemApps.isSystemTile(currentGame)) {
            audio.stopAmbient()
            delay(2400L)
            val intent = Intent(context, DeckCoreEngineActivity::class.java).apply {
                putExtra("GAME_TITLE", currentGame.title)
                putExtra("EXE_PATH", currentGame.exePath)
            }
            context.startActivity(intent)
            isLaunchingArt = false
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF060B14))
    ) {
        // Динамический фон: чистый арт выбранной игры или штатный фон PS5
        if (currentGame != null && !Ps5SystemApps.isSystemTile(currentGame) && currentGame.heroUrl.isNotEmpty()) {
            AsyncImage(
                model = currentGame.heroUrl,
                contentDescription = currentGame.title,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            Image(
                painter = painterResource(id = R.drawable.background_static),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Кинематографическое затемнение под UI PS5 (исчезает во время 2.4с заставки запуска)
        val uiAlpha by animateFloatAsState(
            targetValue = if (isLaunchingArt) 0f else 1f,
            animationSpec = tween(durationMillis = 450),
            label = "uiAlpha"
        )

        if (uiAlpha > 0.01f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .alpha(uiAlpha)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color(0x88040812),
                                Color(0x33040812),
                                Color(0xCC040812)
                            )
                        )
                    )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(top = 18.dp, bottom = 12.dp)
                ) {
                    // ВЕРХНЯЯ ПАНЕЛЬ PS5: строго 3 вкладки слева + иконки и часы справа
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 36.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(26.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            val tabs = listOf("Игры", "Каталог", "Сообщество")
                            tabs.forEachIndexed { idx, label ->
                                val active = selectedTab == idx
                                Text(
                                    text = label,
                                    color = if (active) Color.White else Color.White.copy(alpha = 0.55f),
                                    fontFamily = SstFontFamily,
                                    fontWeight = if (active) FontWeight.Medium else FontWeight.Light,
                                    fontSize = 18.sp,
                                    modifier = Modifier.clickable {
                                        audio.play("deck_ui_tab_transition.wav")
                                        selectedTab = idx
                                    }
                                )
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(18.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "Поиск",
                                tint = Color.White.copy(alpha = 0.85f),
                                modifier = Modifier
                                    .size(21.dp)
                                    .clickable {
                                        audio.play("deck_ui_navigation.wav")
                                        selectedTab = 1
                                    }
                            )
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = "Настройки",
                                tint = Color.White.copy(alpha = 0.85f),
                                modifier = Modifier
                                    .size(21.dp)
                                    .clickable {
                                        audio.play("deck_ui_into_game_detail.wav")
                                        showTrophiesSettings = true
                                    }
                            )
                            Image(
                                painter = painterResource(id = R.drawable.default_avatar),
                                contentDescription = "Профиль",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .border(1.dp, Color.White.copy(alpha = 0.6f), CircleShape)
                                    .clickable {
                                        audio.play("deck_ui_into_game_detail.wav")
                                        showTrophiesSettings = true
                                    }
                            )
                            Text(
                                text = currentTime,
                                color = Color.White,
                                fontFamily = SstFontFamily,
                                fontWeight = FontWeight.Light,
                                fontSize = 16.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    when (selectedTab) {
                        0 -> {
                            // КОМПАКТНЫЙ РЯД ПЛИТОК PS5 + КНОПКА "+" В КОНЦЕ РЯДА
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 36.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                itemsIndexed(games) { index, item ->
                                    val isSelected = index == safeIndex
                                    val scale by animateFloatAsState(
                                        targetValue = if (isSelected) 1.12f else 1.0f,
                                        animationSpec = tween(180),
                                        label = "tileScale"
                                    )
                                    Box(
                                        modifier = Modifier
                                            .scale(scale)
                                            .size(if (isSelected) 64.dp else 54.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Color(0xCC121B2E))
                                            .border(
                                                width = if (isSelected) 2.dp else 1.dp,
                                                color = if (isSelected) Color.White else Color.White.copy(alpha = 0.2f),
                                                shape = RoundedCornerShape(8.dp)
                                            )
                                            .clickable {
                                                audio.play("deck_ui_navigation.wav")
                                                selectedIndex = index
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
                                }

                                // Кнопка "+" в конце ряда плиток для добавления .exe
                                item {
                                    Box(
                                        modifier = Modifier
                                            .size(54.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Color(0x88121B2E))
                                            .border(1.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(8.dp))
                                            .clickable {
                                                audio.play("deck_ui_navigation.wav")
                                                exePicker.launch(arrayOf("*/*"))
                                            },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Add,
                                            contentDescription = "Добавить игру",
                                            tint = Color.White,
                                            modifier = Modifier.size(24.dp)
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.weight(1f))

                            // НИЖНИЙ HERO-БЛОК ВЫБРАННОЙ ПЛИТКИ
                            if (currentGame != null) {
                                if (Ps5SystemApps.isSystemTile(currentGame)) {
                                    Box(modifier = Modifier.padding(horizontal = 36.dp)) {
                                        Ps5SystemApps.SystemTileHeroOverlay(
                                            game = currentGame,
                                            onAddGameClick = { exePicker.launch(arrayOf("*/*")) }
                                        )
                                    }
                                } else {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 36.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.Bottom
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = currentGame.title,
                                                color = Color.White,
                                                fontFamily = SstFontFamily,
                                                fontWeight = FontWeight.Medium,
                                                fontSize = 28.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = currentGame.subtitle,
                                                color = Color.White.copy(alpha = 0.78f),
                                                fontFamily = SstFontFamily,
                                                fontWeight = FontWeight.Light,
                                                fontSize = 13.sp
                                            )
                                            Spacer(modifier = Modifier.height(14.dp))

                                            Row(
                                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Button(
                                                    onClick = {
                                                        audio.play("deck_ui_launch_game.wav")
                                                        isLaunchingArt = true
                                                    },
                                                    colors = ButtonDefaults.buttonColors(
                                                        containerColor = Color.White,
                                                        contentColor = Color.Black
                                                    ),
                                                    shape = RoundedCornerShape(24.dp),
                                                    modifier = Modifier
                                                        .width(168.dp)
                                                        .height(42.dp)
                                                ) {
                                                    Text(
                                                        text = "Играть",
                                                        fontFamily = SstFontFamily,
                                                        fontWeight = FontWeight.Medium,
                                                        fontSize = 15.sp
                                                    )
                                                }

                                                // Кнопка "..." -> Проверка целостности файлов RDR2
                                                Box(
                                                    modifier = Modifier
                                                        .size(42.dp)
                                                        .clip(CircleShape)
                                                        .background(Color.White.copy(alpha = 0.16f))
                                                        .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                                                        .clickable {
                                                            audio.play("deck_ui_into_game_detail.wav")
                                                            integrityGameTitle = currentGame.title
                                                            integrityReport = GameIntegrityValidator.validateGame(currentGame.exePath)
                                                        },
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.MoreHoriz,
                                                        contentDescription = "Параметры и проверка файлов",
                                                        tint = Color.White
                                                    )
                                                }
                                            }
                                        }

                                        // Карточка прогресса и призов PS5 справа снизу
                                        Column(
                                            modifier = Modifier
                                                .width(230.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(Color(0x990D1524))
                                                .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(10.dp))
                                                .clickable {
                                                    audio.play("deck_ui_into_game_detail.wav")
                                                    showTrophiesSettings = true
                                                }
                                                .padding(12.dp)
                                        ) {
                                            Text(
                                                text = "Прогресс • ${currentGame.storyPercent}%",
                                                color = Color.White,
                                                fontFamily = SstFontFamily,
                                                fontWeight = FontWeight.Medium,
                                                fontSize = 12.sp
                                            )
                                            Text(
                                                text = currentGame.currentChapter,
                                                color = Color.White.copy(alpha = 0.72f),
                                                fontFamily = SstFontFamily,
                                                fontSize = 11.sp
                                            )
                                            Spacer(modifier = Modifier.height(6.dp))
                                            Text(
                                                text = "Призы: ${currentGame.trophies} / 52",
                                                color = Color(0xFFFFD700),
                                                fontFamily = SstFontFamily,
                                                fontSize = 12.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        1 -> {
                            LiveSteamCatalogTab(
                                existingGames = games,
                                onAddGame = { newGame ->
                                    games.add(newGame)
                                    DeckCoreStorage.saveGames(context, games.drop(2))
                                    selectedIndex = games.lastIndex
                                    selectedTab = 0
                                },
                                audio = audio
                            )
                        }

                        2 -> {
                            CommunityForumTab(audio = audio)
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // НИЖНЯЯ ТАБЛЕТКА "^ Control Center"
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(16.dp))
                                .background(Color(0x990E1626))
                                .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(16.dp))
                                .clickable {
                                    audio.play("deck_ui_slider_up.wav")
                                    showControlCenter = !showControlCenter
                                }
                                .padding(horizontal = 18.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = "^ Control Center",
                                color = Color.White.copy(alpha = 0.9f),
                                fontFamily = SstFontFamily,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }
        }

        // Выезжающая панель Control Center PS5
        AnimatedVisibility(
            visible = showControlCenter && !isLaunchingArt,
            enter = slideInVertically { it } + fadeIn(),
            exit = slideOutVertically { it } + fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 36.dp, vertical = 38.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xEA0C1322))
                    .border(1.dp, Color.White.copy(alpha = 0.24f), RoundedCornerShape(14.dp))
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val quickItems = listOf(
                    "Домой" to { selectedTab = 0; showControlCenter = false },
                    "Каталог" to { selectedTab = 1; showControlCenter = false },
                    "Призы" to { showControlCenter = false; showTrophiesSettings = true },
                    "Настройки" to { showControlCenter = false; showTrophiesSettings = true }
                )
                quickItems.forEach { (title, action) ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color.White.copy(alpha = 0.1f))
                            .clickable {
                                audio.play("deck_ui_into_game_detail.wav")
                                action()
                            }
                            .padding(horizontal = 18.dp, vertical = 10.dp)
                    ) {
                        Text(
                            text = title,
                            color = Color.White,
                            fontFamily = SstFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }

        if (integrityReport != null) {
            IntegrityCheckModal(
                gameTitle = integrityGameTitle,
                report = integrityReport,
                onClose = { integrityReport = null }
            )
        }

        if (showTrophiesSettings) {
            TrophiesAndSettingsModal(
                selectedGame = currentGame,
                audio = audio,
                onClose = { showTrophiesSettings = false }
            )
        }
    }
}
