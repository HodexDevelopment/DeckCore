package com.deckcore.emu

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage

data class CatalogGameItem(
    val appId: String,
    val title: String,
    val studio: String,
    val genre: String,
    val coverUrl: String,
    val heroUrl: String,
    val defaultExePath: String,
    val compatibilityBadge: String
)

private val DefaultCatalogItems = listOf(
    CatalogGameItem(
        appId = "1174180",
        title = "Red Dead Redemption 2",
        studio = "Rockstar Games",
        genre = "Action • Open World",
        coverUrl = "https://shared.fastly.steamstatic.com/store_item_assets/steam/apps/1174180/library_600x900.jpg",
        heroUrl = "https://shared.fastly.steamstatic.com/store_item_assets/steam/apps/1174180/library_hero.jpg",
        defaultExePath = "/storage/emulated/0/Games/RDR2/RDR2.exe",
        compatibilityBadge = "PS5 Quality Lite • 30 FPS"
    ),
    CatalogGameItem(
        appId = "271590",
        title = "Grand Theft Auto V",
        studio = "Rockstar North",
        genre = "Action • Crime",
        coverUrl = "https://shared.fastly.steamstatic.com/store_item_assets/steam/apps/271590/library_600x900.jpg",
        heroUrl = "https://shared.fastly.steamstatic.com/store_item_assets/steam/apps/271590/library_hero.jpg",
        defaultExePath = "/storage/emulated/0/Games/GTAV/GTA5.exe",
        compatibilityBadge = "Vulkan DXVK • 60 FPS"
    ),
    CatalogGameItem(
        appId = "268910",
        title = "Cuphead",
        studio = "Studio MDHR",
        genre = "Platformer • Indie",
        coverUrl = "https://shared.fastly.steamstatic.com/store_item_assets/steam/apps/268910/header.jpg",
        heroUrl = "https://shared.fastly.steamstatic.com/store_item_assets/steam/apps/268910/library_hero.jpg",
        defaultExePath = "/storage/emulated/0/Games/Cuphead/Cuphead.exe",
        compatibilityBadge = "Native Smooth • 60 FPS"
    ),
    CatalogGameItem(
        appId = "1091500",
        title = "Cyberpunk 2077",
        studio = "CD PROJEKT RED",
        genre = "RPG • Sci-Fi",
        coverUrl = "https://shared.fastly.steamstatic.com/store_item_assets/steam/apps/1091500/library_600x900.jpg",
        heroUrl = "https://shared.fastly.steamstatic.com/store_item_assets/steam/apps/1091500/library_hero.jpg",
        defaultExePath = "/storage/emulated/0/Games/Cyberpunk2077/bin/x64/Cyberpunk2077.exe",
        compatibilityBadge = "Low Preset • 25-30 FPS"
    ),
    CatalogGameItem(
        appId = "292030",
        title = "The Witcher 3: Wild Hunt",
        studio = "CD PROJEKT RED",
        genre = "RPG • Fantasy",
        coverUrl = "https://shared.fastly.steamstatic.com/store_item_assets/steam/apps/292030/library_600x900.jpg",
        heroUrl = "https://shared.fastly.steamstatic.com/store_item_assets/steam/apps/292030/library_hero.jpg",
        defaultExePath = "/storage/emulated/0/Games/Witcher3/bin/x64/witcher3.exe",
        compatibilityBadge = "DX11 Sarek • 35 FPS"
    ),
    CatalogGameItem(
        appId = "1245620",
        title = "ELDEN RING",
        studio = "FromSoftware",
        genre = "Action RPG",
        coverUrl = "https://shared.fastly.steamstatic.com/store_item_assets/steam/apps/1245620/library_600x900.jpg",
        heroUrl = "https://shared.fastly.steamstatic.com/store_item_assets/steam/apps/1245620/library_hero.jpg",
        defaultExePath = "/storage/emulated/0/Games/EldenRing/Game/eldenring.exe",
        compatibilityBadge = "Vulkan • 30 FPS"
    )
)

@Composable
fun LiveSteamCatalogTab(
    existingGames: List<GameEntry>,
    onAddCatalogGame: (GameEntry) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val audio = remember { Ps5AudioEngine(context) }
    var searchQuery by remember { mutableStateOf("") }

    val filteredItems = remember(searchQuery) {
        if (searchQuery.isBlank()) DefaultCatalogItems
        else DefaultCatalogItems.filter {
            it.title.contains(searchQuery, ignoreCase = true) ||
                it.genre.contains(searchQuery, ignoreCase = true) ||
                it.studio.contains(searchQuery, ignoreCase = true)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 36.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "PlayStation Store • Steam Catalog",
                    fontFamily = SstFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 24.sp,
                    color = Color.White
                )
                Text(
                    text = "Проверенные профили запуска для Dimensity 8400 Ultra / Mali-G720",
                    fontFamily = SstFontFamily,
                    fontWeight = FontWeight.Light,
                    fontSize = 13.sp,
                    color = Color(0xFFA8BDD8)
                )
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                singleLine = true,
                placeholder = {
                    Text(
                        text = "Поиск по каталогу...",
                        fontFamily = SstFontFamily,
                        fontSize = 13.sp,
                        color = Color(0xFF7D93B2)
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Search,
                        contentDescription = null,
                        tint = Color(0xFF9AB4D6)
                    )
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color(0xFF3E92FF),
                    unfocusedBorderColor = Color.White.copy(alpha = 0.2f),
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    cursorColor = Color(0xFF3E92FF)
                ),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier.width(280.dp)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(filteredItems, key = { it.appId }) { item ->
                val alreadyAdded = remember(existingGames, item.title, item.defaultExePath) {
                    existingGames.any {
                        it.title.equals(item.title, ignoreCase = true) ||
                            it.exePath.equals(item.defaultExePath, ignoreCase = true)
                    }
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xCC111927),
                    border = BorderStroke(
                        width = 1.dp,
                        color = if (alreadyAdded) Color(0x664ADE80) else Color.White.copy(alpha = 0.14f)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(110.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF0A0F18))
                        ) {
                            AsyncImage(
                                model = item.coverUrl,
                                contentDescription = item.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize()
                            )
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(8.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0xCC0A111D))
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Text(
                                    text = item.compatibilityBadge,
                                    fontFamily = SstFontFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 10.sp,
                                    color = Color(0xFF60A5FA)
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(10.dp))

                        Text(
                            text = item.title,
                            fontFamily = SstFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 15.sp,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${item.studio} • ${item.genre}",
                            fontFamily = SstFontFamily,
                            fontWeight = FontWeight.Light,
                            fontSize = 12.sp,
                            color = Color(0xFF94A8C4),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        Button(
                            onClick = {
                                if (!alreadyAdded) {
                                    audio.play("deck_ui_default_activation.wav")
                                    onAddCatalogGame(
                                        GameEntry(
                                            id = "steam_${item.appId}",
                                            title = item.title,
                                            subtitle = item.studio,
                                            coverUrl = item.coverUrl,
                                            heroUrl = item.heroUrl,
                                            exePath = item.defaultExePath,
                                            storyPercent = 0,
                                            currentChapter = "Готово к запуску",
                                            playTimeHours = "0 ч",
                                            trophiesUnlocked = 0,
                                            trophiesTotal = 52
                                        )
                                    )
                                }
                            },
                            enabled = !alreadyAdded,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (alreadyAdded) Color(0x334ADE80) else Color.White,
                                contentColor = if (alreadyAdded) Color(0xFF86EFAC) else Color(0xFF0A0F1A),
                                disabledContainerColor = Color(0x264ADE80),
                                disabledContentColor = Color(0xFF86EFAC)
                            ),
                            shape = RoundedCornerShape(20.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = if (alreadyAdded) Icons.Rounded.CheckCircle else Icons.Rounded.Add,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = if (alreadyAdded) "В библиотеке ✓" else "Добавить в библиотеку",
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
}

@Composable
fun CommunityForumTab(modifier: Modifier = Modifier) {
    val posts = remember {
        listOf(
            Triple(
                "Poco X7 Pro • Dimensity 8400 Ultra",
                "Оптимальный профиль PS5 Quality Lite для Red Dead Redemption 2: 1280x720, Vulkan, 30 FPS Lock, DXVK-Sarek.",
                "Официальный пресет DeckCore"
            ),
            Triple(
                "Grand Theft Auto V (Build 3889)",
                "Стабильные 60 FPS при включенном Box64 Dynarec и кэшировании шейдеров в локальном хранилище.",
                "Проверено сообществом"
            ),
            Triple(
                "Cuphead • Studio MDHR",
                "Мгновенный старт без настройки, полная поддержка DualSense и Xbox геймпадов по Bluetooth.",
                "Идеальная совместимость"
            )
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 36.dp, vertical = 12.dp)
    ) {
        Text(
            text = "Сообщество DeckCore • База профилей Mali-G720",
            fontFamily = SstFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 24.sp,
            color = Color.White
        )
        Text(
            text = "Советы по запуску, готовые конфиги и статусы совместимости",
            fontFamily = SstFontFamily,
            fontWeight = FontWeight.Light,
            fontSize = 13.sp,
            color = Color(0xFFA8BDD8)
        )

        Spacer(modifier = Modifier.height(16.dp))

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(posts) { (title, body, badge) ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xCC111927),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = title,
                                fontFamily = SstFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 16.sp,
                                color = Color.White
                            )
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0x333E92FF)
                            ) {
                                Text(
                                    text = badge,
                                    fontFamily = SstFontFamily,
                                    fontSize = 11.sp,
                                    color = Color(0xFF93C5FD),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = body,
                            fontFamily = SstFontFamily,
                            fontWeight = FontWeight.Light,
                            fontSize = 13.sp,
                            color = Color(0xFFCBD5E1)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun IntegrityCheckModal(
    gameTitle: String,
    isChecking: Boolean,
    report: ValidationReport?,
    onClose: () -> Unit
) {
    Dialog(onDismissRequest = onClose) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Color(0xF20E1522),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(modifier = Modifier.padding(22.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "Проверка целостности файлов",
                            fontFamily = SstFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 18.sp,
                            color = Color.White
                        )
                        Text(
                            text = gameTitle,
                            fontFamily = SstFontFamily,
                            fontWeight = FontWeight.Light,
                            fontSize = 13.sp,
                            color = Color(0xFF93C5FD)
                        )
                    }
                    IconButton(onClick = onClose) {
                        Icon(Icons.Rounded.Close, contentDescription = "Закрыть", tint = Color.White)
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                if (isChecking) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(vertical = 20.dp)
                    ) {
                        CircularProgressIndicator(
                            color = Color(0xFF3E92FF),
                            strokeWidth = 3.dp,
                            modifier = Modifier.size(26.dp)
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Text(
                            text = "Анализ заголовков PE/EXE, RPF8 и контрольных сумм...",
                            fontFamily = SstFontFamily,
                            fontSize = 14.sp,
                            color = Color(0xFFE2E8F0)
                        )
                    }
                } else {
                    val itemsList: List<val itemsList: List<ValidationItem> = report?.items ?: emptyList()> =
                        report?.items ?: emptyList()

                    if (itemsList.isEmpty()) {
                        Text(
                            text = "Файлы игры не обнаружены по указанному пути.",
                            fontFamily = SstFontFamily,
                            fontSize = 14.sp,
                            color = Color(0xFFFCA5A5)
                        )
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.heightIn(max = 260.dp)
                        ) {
                            items(itemsList) { item ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color.White.copy(alpha = 0.05f))
                                        .padding(10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = item.fileName,
                                            fontFamily = SstFontFamily,
                                            fontWeight = FontWeight.Medium,
                                            fontSize = 13.sp,
                                            color = Color.White
                                        )
                                        Text(
                                            text = item.detail,
                                            fontFamily = SstFontFamily,
                                            fontWeight = FontWeight.Light,
                                            fontSize = 11.sp,
                                            color = Color(0xFF94A8C4)
                                        )
                                    }
                                    Text(
                                        text = if (item.isValid) "[OK]" else "[ERR]",
                                        fontFamily = SstFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        color = if (item.isValid) Color(0xFF4ADE80) else Color(0xFFF87171)
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Button(
                    onClick = onClose,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = Color(0xFF0A0F1A)
                    ),
                    shape = RoundedCornerShape(20.dp),
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text(
                        text = "Готово",
                        fontFamily = SstFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.sp
                    )
                }
            }
        }
    }
}

@Composable
fun TrophiesAndSettingsModal(
    selectedGame: GameEntry?,
    initialTab: Int = 0,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val audio = remember { Ps5AudioEngine(context) }
    val prefs = remember { context.getSharedPreferences("deckcore_ps5_prefs", Context.MODE_PRIVATE) }

    var activeTab by remember { mutableIntStateOf(initialTab) }
    var fpsLimit by remember { mutableIntStateOf(prefs.getInt("fps_limit", 30)) }
    var qualityPreset by remember {
        mutableStateOf(prefs.getString("quality_preset", "PS5 Quality Lite") ?: "PS5 Quality Lite")
    }

    Dialog(onDismissRequest = onClose) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Color(0xF20E1522),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f)),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
        ) {
            Column(modifier = Modifier.padding(22.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        listOf("Призы", "Настройки ядра").forEachIndexed { index, label ->
                            val selected = activeTab == index
                            Surface(
                                shape = RoundedCornerShape(18.dp),
                                color = if (selected) Color.White else Color.White.copy(alpha = 0.08f),
                                modifier = Modifier.clickable {
                                    audio.play("deck_ui_tab_transition_01.wav")
                                    activeTab = index
                                }
                            ) {
                                Text(
                                    text = label,
                                    fontFamily = SstFontFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 13.sp,
                                    color = if (selected) Color(0xFF0A0F1A) else Color.White,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }

                    IconButton(onClick = onClose) {
                        Icon(Icons.Rounded.Close, contentDescription = "Закрыть", tint = Color.White)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                if (activeTab == 0) {
                    val title = selectedGame?.title ?: "Red Dead Redemption 2"
                    val unlocked = selectedGame?.trophiesUnlocked ?: 0
                    val total = selectedGame?.trophiesTotal ?: 52

                    Text(
                        text = title,
                        fontFamily = SstFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 18.sp,
                        color = Color.White
                    )
                    Text(
                        text = "Получено призов: $unlocked из $total",
                        fontFamily = SstFontFamily,
                        fontWeight = FontWeight.Light,
                        fontSize = 13.sp,
                        color = Color(0xFF93C5FD)
                    )

                    Spacer(modifier = Modifier.height(12.dp))

                    val sampleTrophies = listOf(
                        Triple("Вне закона на Западе", "Завершите Главу 1", "Бронза"),
                        Triple("Легенда Дикого Запада", "Получите все призы в игре", "Платина"),
                        Triple("Золотая лихорадка", "Заработайте 70 золотых медалей", "Золото")
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        sampleTrophies.forEach { (tName, tDesc, tier) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color.White.copy(alpha = 0.05f))
                                    .padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = tName,
                                        fontFamily = SstFontFamily,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 14.sp,
                                        color = Color.White
                                    )
                                    Text(
                                        text = tDesc,
                                        fontFamily = SstFontFamily,
                                        fontWeight = FontWeight.Light,
                                        fontSize = 12.sp,
                                        color = Color(0xFF94A8C4)
                                    )
                                }
                                Text(
                                    text = tier,
                                    fontFamily = SstFontFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 12.sp,
                                    color = Color(0xFFFBBF24)
                                )
                            }
                        }
                    }
                } else {
                    val specsText = listOf(
                        "Чипсет: MediaTek Dimensity 8400 Ultra",
                        "Графика: Mali-G720 MC7 • Vulkan 1.3 + DXVK-Sarek",
                        "Транслятор: Box64 ARM64 Dynarec + Wine",
                        "Активный профиль: $qualityPreset ($fpsLimit FPS)"
                    ).joinToString("\n")

                    Text(
                        text = specsText,
                        fontFamily = SstFontFamily,
                        fontWeight = FontWeight.Light,
                        fontSize = 13.sp,
                        color = Color(0xFFCBD5E1)
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Text(
                        text = "Целевой лимит кадров (FPS):",
                        fontFamily = SstFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.sp,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(30, 40, 60).forEach { fps ->
                            val isSel = fpsLimit == fps
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSel) Color(0xFF3E92FF) else Color.White.copy(alpha = 0.08f),
                                modifier = Modifier.clickable {
                                    audio.play("deck_ui_default_activation.wav")
                                    fpsLimit = fps
                                    prefs.edit().putInt("fps_limit", fps).apply()
                                }
                            ) {
                                Text(
                                    text = "$fps FPS",
                                    fontFamily = SstFontFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 12.sp,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    Button(
                        onClick = {
                            audio.play("deck_ui_default_activation.wav")
                            val intent = Intent(
                                Intent.ACTION_VIEW,
                                Uri.parse("https://steamcommunity.com/openid/login")
                            )
                            runCatching { context.startActivity(intent) }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF1B2838),
                            contentColor = Color.White
                        ),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Rounded.AccountCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "Подключить аккаунт Steam (OpenID)",
                            fontFamily = SstFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }
    }
}
