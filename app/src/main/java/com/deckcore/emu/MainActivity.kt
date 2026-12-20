package com.deckcore.emu

import android.content.Intent
import android.net.Uri
import android.os.Bundle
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
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material.icons.filled.Person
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            DeckCorePs5Shell()
        }
    }
}

@Composable
fun DeckCorePs5Shell() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val audio = remember { Ps5AudioEngine(context) }

    DisposableEffect(Unit) {
        audio.startAmbient()
        onDispose {
            audio.stopAmbient()
            audio.release()
        }
    }

    var activeTopTab by remember { mutableIntStateOf(0) } // 0 = Игры, 1 = Каталог, 2 = Сообщество
    val games = remember {
        mutableStateListOf<GameEntry>().apply {
            addAll(Ps5SystemApps.getSystemEntries())
            addAll(DeckCoreStorage.loadGames(context))
        }
    }
    var selectedGameIndex by remember { mutableIntStateOf(0) }
    var isLaunchingCleanArt by remember { mutableStateOf(false) }
    var showControlCenter by remember { mutableStateOf(false) }
    var showIntegrityModal by remember { mutableStateOf(false) }
    var integrityReport by remember { mutableStateOf<ValidationReport?>(null) }
    var showTrophiesSettings by remember { mutableStateOf(false) }
    var modalInitialTab by remember { mutableIntStateOf(0) }

    var currentTime by remember { mutableStateOf("") }
    LaunchedEffect(Unit) {
        val sdf = SimpleDateFormat("HH:mm", Locale.getDefault())
        while (true) {
            currentTime = sdf.format(Date())
            delay(10000L)
        }
    }

    val exePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: Exception) {
            }
            val resolved = SmartGameResolver.resolveFromUri(context, uri)
            val existingIdx = games.indexOfFirst { it.id == resolved.id }
            if (existingIdx >= 0) {
                selectedGameIndex = existingIdx
            } else {
                games.add(resolved)
                DeckCoreStorage.saveGames(context, games.filterNot { Ps5SystemApps.isSystemApp(it.id) })
                selectedGameIndex = games.lastIndex
            }
            audio.play("deck_ui_toast.wav")
        }
    }

    val currentGame = games.getOrNull(selectedGameIndex) ?: games.first()
    val isSystemTile = Ps5SystemApps.isSystemApp(currentGame.id)

    val uiAlpha by animateFloatAsState(
        targetValue = if (isLaunchingCleanArt) 0f else 1f,
        animationSpec = tween(450),
        label = "uiAlpha"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF060911))
    ) {
        // Полноэкранный фон (арт выбранной игры или системный фон PS5)
        if (isSystemTile || currentGame.heroUrl.isBlank()) {
            AsyncImage(
                model = R.drawable.background_static,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            AsyncImage(
                model = currentGame.heroUrl,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }

        // Фирменное затемнение PS5 для читаемости текста
        Box(
            modifier = Modifier
                .fillMaxSize()
                .alpha(uiAlpha)
                .background(
                    Brush.verticalGradient(
                        0.0f to Color(0x99050810),
                        0.45f to Color(0x33050810),
                        1.0f to Color(0xEE050810)
                    )
                )
        )

        // Весь интерфейс PS5 (скрывается при 2.4-сек заставке чистого арта перед запуском игры)
        Column(
            modifier = Modifier
                .fillMaxSize()
                .alpha(uiAlpha)
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 28.dp, vertical = 14.dp)
        ) {
            // Верхняя панель PS5: слева 3 вкладки (Игры • Каталог • Сообщество), справа иконки и часы
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val tabs = listOf("Игры", "Каталог", "Сообщество")
                    tabs.forEachIndexed { index, title ->
                        val selected = activeTopTab == index
                        Text(
                            text = title,
                            fontFamily = SstFontFamily,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Light,
                            fontSize = 18.sp,
                            color = if (selected) Color.White else Color.White.copy(alpha = 0.55f),
                            modifier = Modifier.clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                activeTopTab = index
                                audio.play("deck_ui_tab_change_01.wav")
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
                                activeTopTab = 1
                                audio.play("deck_ui_navigation.wav")
                            }
                    )
                    Icon(
                        imageVector = Icons.Default.Settings,
                        contentDescription = "Настройки",
                        tint = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier
                            .size(21.dp)
                            .clickable {
                                modalInitialTab = 1
                                showTrophiesSettings = true
                                audio.play("deck_ui_into_game_detail.wav")
                            }
                    )
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF1D4ED8))
                            .border(1.5.dp, Color.White.copy(alpha = 0.75f), CircleShape)
                            .clickable {
                                modalInitialTab = 0
                                showTrophiesSettings = true
                                audio.play("deck_ui_into_game_detail.wav")
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Person,
                            contentDescription = "Профиль",
                            tint = Color.White,
                            modifier = Modifier.size(17.dp)
                        )
                    }
                    Text(
                        text = currentTime,
                        fontFamily = SstFontFamily,
                        fontWeight = FontWeight.Light,
                        fontSize = 16.sp,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            when (activeTopTab) {
                0 -> {
                    // Ряд компактных плиток PS5 + кнопка '+' в конце ряда
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        itemsIndexed(games) { index, item ->
                            val isSelected = index == selectedGameIndex
                            val tileSize = if (isSelected) 72.dp else 56.dp
                            Box(
                                modifier = Modifier
                                    .size(tileSize)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color(0xFF121826))
                                    .border(
                                        width = if (isSelected) 2.5.dp else 1.dp,
                                        color = if (isSelected) Color.White else Color.White.copy(alpha = 0.2f),
                                        shape = RoundedCornerShape(14.dp)
                                    )
                                    .clickable {
                                        selectedGameIndex = index
                                        audio.play("deck_ui_navigation.wav")
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                if (Ps5SystemApps.isSystemApp(item.id)) {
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

                        item {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(Color.White.copy(alpha = 0.12f))
                                    .border(1.dp, Color.White.copy(alpha = 0.3f), RoundedCornerShape(14.dp))
                                    .clickable {
                                        audio.play("deck_ui_message_toast.wav")
                                        exePickerLauncher.launch(arrayOf("*/*"))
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

                    // Нижний блок выбранной плитки (название, подзаголовок, кнопки Играть и •••)
                    if (isSystemTile) {
                        Ps5SystemApps.SystemHubContent(
                            game = currentGame,
                            onOpenSettings = {
                                modalInitialTab = 1
                                showTrophiesSettings = true
                                audio.play("deck_ui_into_game_detail.wav")
                            }
                        )
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(bottom = 12.dp)
                        ) {
                            Text(
                                text = currentGame.subtitle.uppercase(),
                                fontFamily = SstFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 11.sp,
                                letterSpacing = 1.5.sp,
                                color = Color(0xFF60A5FA)
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = currentGame.title,
                                fontFamily = SstFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 28.sp,
                                color = Color.White
                            )
                            Spacer(modifier = Modifier.height(14.dp))

                            Row(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Button(
                                    onClick = {
                                        if (!isLaunchingCleanArt) {
                                            isLaunchingCleanArt = true
                                            audio.play("deck_ui_launch_game.wav")
                                            scope.launch {
                                                delay(2400L)
                                                audio.stopAmbient()
                                                val intent = Intent(context, DeckCoreEngineActivity::class.java).apply {
                                                    putExtra("GAME_TITLE", currentGame.title)
                                                    putExtra("GAME_EXE_PATH", currentGame.exePath)
                                                }
                                                context.startActivity(intent)
                                                delay(400L)
                                                isLaunchingCleanArt = false
                                            }
                                        }
                                    },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color.White,
                                        contentColor = Color.Black
                                    ),
                                    shape = RoundedCornerShape(24.dp),
                                    contentPadding = PaddingValues(horizontal = 32.dp, vertical = 12.dp)
                                ) {
                                    Text(
                                        text = "Играть",
                                        fontFamily = SstFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp
                                    )
                                }

                                Box(
                                    modifier = Modifier
                                        .size(46.dp)
                                        .clip(CircleShape)
                                        .background(Color.White.copy(alpha = 0.16f))
                                        .border(1.dp, Color.White.copy(alpha = 0.3f), CircleShape)
                                        .clickable {
                                            audio.play("deck_ui_into_game_detail.wav")
                                            val targetPath = currentGame.exePath.ifBlank {
                                                "/storage/emulated/0/Games/RDR2/RDR2.exe"
                                            }
                                            integrityReport = GameIntegrityValidator.validateDirectory(targetPath)
                                            showIntegrityModal = true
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
                    }
                }

                1 -> {
                    LiveSteamCatalogTab(
                        existingGames = games,
                        onAddCatalogGame = { newEntry ->
                            val existingIdx = games.indexOfFirst { it.id == newEntry.id }
                            if (existingIdx >= 0) {
                                selectedGameIndex = existingIdx
                            } else {
                                games.add(newEntry)
                                DeckCoreStorage.saveGames(context, games.filterNot { Ps5SystemApps.isSystemApp(it.id) })
                                selectedGameIndex = games.lastIndex
                            }
                            activeTopTab = 0
                            audio.play("deck_ui_toast.wav")
                        },
                        modifier = Modifier.weight(1f)
                    )
                }

                2 -> {
                    CommunityForumTab(
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Нижняя таблетка ^ Control Center
            Box(
                modifier = Modifier.fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = Color.White.copy(alpha = 0.14f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                    modifier = Modifier.clickable {
                        showControlCenter = !showControlCenter
                        audio.play("deck_ui_navigation.wav")
                    }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowUp,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = "Control Center",
                            fontFamily = SstFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.sp,
                            color = Color.White
                        )
                    }
                }
            }
        }

        // Выезжающий Control Center PS5
        AnimatedVisibility(
            visible = showControlCenter && !isLaunchingCleanArt,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 14.dp),
                shape = RoundedCornerShape(22.dp),
                color = Color(0xEE101726),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f))
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "DeckCore Control Center • PS5 Quality Lite (30 FPS / ≤39°C)",
                            fontFamily = SstFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 14.sp,
                            color = Color.White
                        )
                        TextButton(onClick = { showControlCenter = false }) {
                            Text("Закрыть", color = Color(0xFF60A5FA))
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Button(
                            onClick = {
                                showControlCenter = false
                                modalInitialTab = 0
                                showTrophiesSettings = true
                                audio.play("deck_ui_into_game_detail.wav")
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E293B))
                        ) {
                            Text("Призы", color = Color.White)
                        }
                        Button(
                            onClick = {
                                showControlCenter = false
                                modalInitialTab = 1
                                showTrophiesSettings = true
                                audio.play("deck_ui_into_game_detail.wav")
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E293B))
                        ) {
                            Text("Настройки ядра", color = Color.White)
                        }
                        Button(
                            onClick = {
                                showControlCenter = false
                                val targetPath = currentGame.exePath.ifBlank {
                                    "/storage/emulated/0/Games/RDR2/RDR2.exe"
                                }
                                integrityReport = GameIntegrityValidator.validateDirectory(targetPath)
                                showIntegrityModal = true
                                audio.play("deck_ui_into_game_detail.wav")
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E293B))
                        ) {
                            Text("Проверка RDR2", color = Color.White)
                        }
                    }
                }
            }
        }

        if (showIntegrityModal) {
            IntegrityCheckModal(
                gameTitle = currentGame.title,
                report = integrityReport,
                onClose = {
                    showIntegrityModal = false
                    audio.play("deck_ui_out_of_game_detail.wav")
                }
            )
        }

        if (showTrophiesSettings) {
            TrophiesAndSettingsModal(
                selectedGame = currentGame,
                initialTab = modalInitialTab,
                audio = audio,
                onClose = {
                    showTrophiesSettings = false
                    audio.play("deck_ui_out_of_game_detail.wav")
                }
            )
        }
    }
}
