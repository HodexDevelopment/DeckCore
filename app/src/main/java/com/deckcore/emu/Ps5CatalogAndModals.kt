package com.deckcore.emu

import android.content.Context
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage
import java.net.URLDecoder

data class StoreGameItem(
    val appId: String,
    val title: String,
    val genre: String,
    val coverUrl: String,
    val heroUrl: String,
    val recommendedPath: String
)

private val curatedCatalog = listOf(
    StoreGameItem(
        appId = "1174180",
        title = "Red Dead Redemption 2",
        genre = "Action / Open World • Rockstar",
        coverUrl = "https://shared.fastly.steamstatic.com/store_item_assets/steam/apps/1174180/library_600x900.jpg",
        heroUrl = "https://shared.fastly.steamstatic.com/store_item_assets/steam/apps/1174180/library_hero.jpg",
        recommendedPath = "/storage/emulated/0/Games/RDR2/RDR2.exe"
    ),
    StoreGameItem(
        appId = "271590",
        title = "Grand Theft Auto V",
        genre = "Action / Open World • Rockstar",
        coverUrl = "https://shared.fastly.steamstatic.com/store_item_assets/steam/apps/271590/library_600x900.jpg",
        heroUrl = "https://shared.fastly.steamstatic.com/store_item_assets/steam/apps/271590/library_hero.jpg",
        recommendedPath = "/storage/emulated/0/Games/GTAV/GTA5.exe"
    ),
    StoreGameItem(
        appId = "268910",
        title = "Cuphead",
        genre = "Run & Gun / Indie • Studio MDHR",
        coverUrl = "https://shared.fastly.steamstatic.com/store_item_assets/steam/apps/268910/header.jpg",
        heroUrl = "https://shared.fastly.steamstatic.com/store_item_assets/steam/apps/268910/library_hero.jpg",
        recommendedPath = "/storage/emulated/0/Games/Cuphead/Cuphead.exe"
    ),
    StoreGameItem(
        appId = "1091500",
        title = "Cyberpunk 2077",
        genre = "RPG / Sci-Fi • CD PROJEKT RED",
        coverUrl = "https://shared.fastly.steamstatic.com/store_item_assets/steam/apps/1091500/library_600x900.jpg",
        heroUrl = "https://shared.fastly.steamstatic.com/store_item_assets/steam/apps/1091500/library_hero.jpg",
        recommendedPath = "/storage/emulated/0/Games/Cyberpunk2077/bin/x64/Cyberpunk2077.exe"
    ),
    StoreGameItem(
        appId = "292030",
        title = "The Witcher 3: Wild Hunt",
        genre = "Action RPG • CD PROJEKT RED",
        coverUrl = "https://shared.fastly.steamstatic.com/store_item_assets/steam/apps/292030/library_600x900.jpg",
        heroUrl = "https://shared.fastly.steamstatic.com/store_item_assets/steam/apps/292030/library_hero.jpg",
        recommendedPath = "/storage/emulated/0/Games/Witcher3/bin/x64/witcher3.exe"
    ),
    StoreGameItem(
        appId = "1245620",
        title = "ELDEN RING",
        genre = "Action RPG • FromSoftware",
        coverUrl = "https://shared.fastly.steamstatic.com/store_item_assets/steam/apps/1245620/library_600x900.jpg",
        heroUrl = "https://shared.fastly.steamstatic.com/store_item_assets/steam/apps/1245620/library_hero.jpg",
        recommendedPath = "/storage/emulated/0/Games/EldenRing/Game/eldenring.exe"
    )
)

@Composable
fun LiveSteamCatalogTab(
    existingGames: List<GameEntry>,
    onAddCatalogGame: (GameEntry) -> Unit
) {
    val context = LocalContext.current
    val audio = remember { Ps5AudioEngine(context) }
    var searchQuery by remember { mutableStateOf("") }

    val filteredGames = remember(searchQuery) {
        if (searchQuery.isBlank()) curatedCatalog
        else curatedCatalog.filter {
            it.title.contains(searchQuery, ignoreCase = true) ||
                it.genre.contains(searchQuery, ignoreCase = true)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 42.dp, vertical = 14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "PlayStation Store / Steam Каталог",
                    color = Color.White,
                    fontFamily = SstFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 24.sp
                )
                Text(
                    text = "Проверенные профили для Dimensity 8400 Ultra • Mali-G720",
                    color = Color(0xFFA8B8D8),
                    fontFamily = SstFontFamily,
                    fontWeight = FontWeight.Light,
                    fontSize = 13.sp
                )
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                singleLine = true,
                placeholder = {
                    Text(
                        text = "Поиск по каталогу...",
                        color = Color(0xFF7B8BA8),
                        fontSize = 13.sp
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Default.Search,
                        contentDescription = null,
                        tint = Color(0xFF9DB2D6)
                    )
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color(0xFF3A82F6),
                    unfocusedBorderColor = Color(0x33FFFFFF),
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White
                ),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.width(280.dp)
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 250.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(filteredGames) { item ->
                val alreadyAdded = existingGames.any {
                    it.title.equals(item.title, ignoreCase = true) ||
                        it.exePath.equals(item.recommendedPath, ignoreCase = true)
                }

                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xCC111827))
                        .border(
                            1.dp,
                            if (alreadyAdded) Color(0x6634D399) else Color(0x26FFFFFF),
                            RoundedCornerShape(16.dp)
                        )
                        .padding(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(118.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF0A0F1A))
                    ) {
                        AsyncImage(
                            model = item.heroUrl,
                            contentDescription = item.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    Text(
                        text = item.title,
                        color = Color.White,
                        fontFamily = SstFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 16.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = item.genre,
                        color = Color(0xFF94A3B8),
                        fontFamily = SstFontFamily,
                        fontWeight = FontWeight.Light,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    Button(
                        onClick = {
                            if (!alreadyAdded) {
                                audio.play("deck_ui_toast.wav")
                                onAddCatalogGame(
                                    GameEntry(
                                        id = "steam_${item.appId}",
                                        title = item.title,
                                        subtitle = item.genre,
                                        coverUrl = item.coverUrl,
                                        heroUrl = item.heroUrl,
                                        exePath = item.recommendedPath,
                                        storyPercent = 0,
                                        currentChapter = "Готово к запуску • PS5 Quality Lite",
                                        playTimeHours = "0 ч",
                                        trophies = emptyList()
                                    )
                                )
                            }
                        },
                        enabled = !alreadyAdded,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (alreadyAdded) Color(0x3310B981) else Color(0xFF2563EB),
                            disabledContainerColor = Color(0x3310B981)
                        ),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(36.dp)
                    ) {
                        Text(
                            text = if (alreadyAdded) "В библиотеке ✓" else "Добавить в библиотеку",
                            color = if (alreadyAdded) Color(0xFF6EE7B7) else Color.White,
                            fontFamily = SstFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CommunityForumTab() {
    val posts = remember {
        listOf(
            Triple(
                "PS5 Quality Lite • Red Dead Redemption 2 (Mali-G720)",
                "Оптимальный профиль: 1280x720, Vulkan + DXVK-Sarek, лок 30 FPS. Файлы RPF8 / 8FPR проверяются автоматически перед стартом.",
                "Официальный пресет DeckCore"
            ),
            Triple(
                "Совет по охлаждению на Dimensity 8400 Ultra",
                "Перед запуском тяжёлых сцен в Сен-Дени закрывайте фоновые приложения — лаунчер PS5 выгружается автоматически (Zero-RAM).",
                "Сообщество DeckCore"
            ),
            Triple(
                "Интеграция Steam & Epic Games",
                "В настройках профиля доступна авторизация Steam OpenID для синхронизации аватара, прогресса и обложек.",
                "Обновление системы"
            )
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 42.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "Сообщество и профили производительности",
                color = Color.White,
                fontFamily = SstFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 24.sp
            )
        }
        items(posts) { (title, body, badge) ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xCC111827))
                    .border(1.dp, Color(0x26FFFFFF), RoundedCornerShape(16.dp))
                    .padding(16.dp)
            ) {
                Text(
                    text = badge,
                    color = Color(0xFF60A5FA),
                    fontFamily = SstFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 11.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = title,
                    color = Color.White,
                    fontFamily = SstFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 17.sp
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = body,
                    color = Color(0xFFCBD5E1),
                    fontFamily = SstFontFamily,
                    fontWeight = FontWeight.Light,
                    fontSize = 13.sp
                )
            }
        }
    }
}

@Composable
fun IntegrityCheckModal(
    gameTitle: String,
    isChecking: Boolean,
    report: GameIntegrityValidator.IntegrityReport?,
    onClose: () -> Unit
) {
    Dialog(onDismissRequest = onClose) {
        Column(
            modifier = Modifier
                .width(560.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(Color(0xF00B111E))
                .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(22.dp))
                .padding(22.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Проверка файлов: $gameTitle",
                    color = Color.White,
                    fontFamily = SstFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 19.sp
                )
                IconButton(onClick = onClose) {
                    Icon(Icons.Default.Close, contentDescription = null, tint = Color.White)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (isChecking) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(vertical = 24.dp)
                ) {
                    CircularProgressIndicator(
                        color = Color(0xFF3B82F6),
                        modifier = Modifier.size(26.dp)
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Text(
                        text = "Проверка заголовков RPF8 / 8FPR и исполняемых модулей...",
                        color = Color(0xFFCBD5E1),
                        fontSize = 14.sp
                    )
                }
            } else if (report != null) {
                Text(
                    text = report.summary,
                    color = if (report.allOk) Color(0xFF34D399) else Color(0xFFFBBF24),
                    fontFamily = SstFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.sp
                )
                Spacer(modifier = Modifier.height(10.dp))
                LazyColumn(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 260.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(report.items) { checkItem: GameIntegrityValidator.FileCheckResult ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0x1AFFFFFF))
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = checkItem.name,
                                    color = Color.White,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 13.sp
                                )
                                Text(
                                    text = checkItem.message,
                                    color = Color(0xFF94A3B8),
                                    fontSize = 11.sp
                                )
                            }
                            Text(
                                text = if (checkItem.ok) "[OK]" else "[WARN]",
                                color = if (checkItem.ok) Color(0xFF34D399) else Color(0xFFFBBF24),
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Button(
                onClick = onClose,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB)),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.align(Alignment.End)
            ) {
                Text("Закрыть", color = Color.White, fontSize = 13.sp)
            }
        }
    }
}

@Composable
fun TrophiesAndSettingsModal(
    selectedGame: GameEntry,
    initialTab: Int = 0,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("deckcore_prefs", Context.MODE_PRIVATE) }
    var currentTab by remember { mutableIntStateOf(initialTab) }
    var steamId by remember { mutableStateOf(prefs.getString("steam_id", "") ?: "") }
    var showSteamLogin by remember { mutableStateOf(false) }

    Dialog(onDismissRequest = onClose) {
        Column(
            modifier = Modifier
                .width(600.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(Color(0xF20B111E))
                .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(22.dp))
                .padding(22.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    listOf("Призы PS5", "Настройки и Аккаунты").forEachIndexed { idx, label ->
                        val active = currentTab == idx
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .background(if (active) Color.White else Color(0x1AFFFFFF))
                                .clickable { currentTab = idx }
                                .padding(horizontal = 16.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = label,
                                color = if (active) Color.Black else Color.White,
                                fontFamily = SstFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
                IconButton(onClick = onClose) {
                    Icon(Icons.Default.Close, contentDescription = null, tint = Color.White)
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            if (currentTab == 0) {
                Text(
                    text = "Призы: ${selectedGame.title}",
                    color = Color.White,
                    fontFamily = SstFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 18.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
                val list = selectedGame.trophies
                if (list.isEmpty()) {
                    Text(
                        text = "Запустите игру через движок DeckCore, чтобы синхронизировать трофеи.",
                        color = Color(0xFF94A3B8),
                        fontSize = 13.sp
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 240.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(list) { trophy ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0x1AFFFFFF))
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Default.EmojiEvents,
                                    contentDescription = null,
                                    tint = if (trophy.unlocked) Color(0xFFFBBF24) else Color(0xFF64748B)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column {
                                    Text(
                                        text = trophy.name,
                                        color = Color.White,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 14.sp
                                    )
                                    Text(
                                        text = trophy.description,
                                        color = Color(0xFF94A3B8),
                                        fontSize = 12.sp
                                    )
                                }
                            }
                        }
                    }
                }
            } else {
                val specsText = listOf(
                    "Графический профиль: PS5 Quality Lite (720p • 30 FPS Lock)",
                    "Бэкенд: Box64 ARM64 + Wine + DXVK-Sarek + Vortek (Mali-G720)",
                    "Режим памяти: Zero-RAM (выгрузка оболочки при старте игры)"
                ).joinToString("\n")

                Text(
                    text = specsText,
                    color = Color(0xFFCBD5E1),
                    fontFamily = SstFontFamily,
                    fontWeight = FontWeight.Light,
                    fontSize = 13.sp
                )

                Spacer(modifier = Modifier.height(14.dp))

                if (showSteamLogin) {
                    AndroidView(
                        factory = { ctx ->
                            WebView(ctx).apply {
                                settings.javaScriptEnabled = true
                                webViewClient = object : WebViewClient() {
                                    override fun shouldOverrideUrlLoading(view: WebView?, url: String?): Boolean {
                                        if (url != null && url.contains("openid.claimed_id=")) {
                                            val decoded = URLDecoder.decode(url, "UTF-8")
                                            val id = decoded.substringAfterLast("/")
                                            if (id.isNotBlank()) {
                                                steamId = id
                                                prefs.edit().putString("steam_id", id).apply()
                                                showSteamLogin = false
                                            }
                                            return true
                                        }
                                        return false
                                    }
                                }
                                loadUrl(
                                    "https://steamcommunity.com/openid/login" +
                                        "?openid.ns=http://specs.openid.net/auth/2.0" +
                                        "&openid.mode=checkid_setup" +
                                        "&openid.return_to=https://deckcore.local/auth" +
                                        "&openid.realm=https://deckcore.local" +
                                        "&openid.identity=http://specs.openid.net/auth/2.0/identifier_select" +
                                        "&openid.claimed_id=http://specs.openid.net/auth/2.0/identifier_select"
                                )
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(240.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = if (steamId.isNotBlank()) "Steam подключён (ID: $steamId)" else "Аккаунт Steam не привязан",
                            color = if (steamId.isNotBlank()) Color(0xFF34D399) else Color.White,
                            fontSize = 14.sp
                        )
                        Button(
                            onClick = { showSteamLogin = true },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB)),
                            shape = RoundedCornerShape(20.dp)
                        ) {
                            Text(
                                text = if (steamId.isNotBlank()) "Сменить Steam" else "Войти через Steam",
                                color = Color.White,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
            }
        }
    }
}
