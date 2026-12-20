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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.deckcore.emu.GameIntegrityValidator.ValidationItem
import com.deckcore.emu.GameIntegrityValidator.ValidationReport

data class CatalogSteamItem(
    val appId: String,
    val title: String,
    val genre: String,
    val coverUrl: String,
    val heroUrl: String,
    val defaultExe: String,
    val compatBadge: String
)

private val FeaturedCatalogItems = listOf(
    CatalogSteamItem(
        appId = "1174180",
        title = "Red Dead Redemption 2",
        genre = "Экшен • Открытый мир • Rockstar",
        coverUrl = "https://cdn.cloudflare.steamstatic.com/steam/apps/1174180/library_600x900_2x.jpg",
        heroUrl = "https://cdn.cloudflare.steamstatic.com/steam/apps/1174180/library_hero.jpg",
        defaultExe = "/storage/emulated/0/Games/RDR2/RDR2.exe",
        compatBadge = "PS5 Quality Lite • Vulkan"
    ),
    CatalogSteamItem(
        appId = "271590",
        title = "Grand Theft Auto V",
        genre = "Экшен • Криминал • Rockstar",
        coverUrl = "https://cdn.cloudflare.steamstatic.com/steam/apps/271590/library_600x900_2x.jpg",
        heroUrl = "https://cdn.cloudflare.steamstatic.com/steam/apps/271590/library_hero.jpg",
        defaultExe = "/storage/emulated/0/Games/GTAV/GTA5.exe",
        compatBadge = "60 FPS • DXVK-Sarek"
    ),
    CatalogSteamItem(
        appId = "268910",
        title = "Cuphead",
        genre = "Платформер • Инди • Studio MDHR",
        coverUrl = "https://cdn.cloudflare.steamstatic.com/steam/apps/268910/header.jpg",
        heroUrl = "https://cdn.cloudflare.steamstatic.com/steam/apps/268910/page_bg_generated_v6b.jpg",
        defaultExe = "/storage/emulated/0/Games/Cuphead/Cuphead.exe",
        compatBadge = "Идеально • 60 FPS"
    ),
    CatalogSteamItem(
        appId = "292030",
        title = "The Witcher 3: Wild Hunt",
        genre = "RPG • Фэнтези • CD PROJEKT RED",
        coverUrl = "https://cdn.cloudflare.steamstatic.com/steam/apps/292030/library_600x900_2x.jpg",
        heroUrl = "https://cdn.cloudflare.steamstatic.com/steam/apps/292030/library_hero.jpg",
        defaultExe = "/storage/emulated/0/Games/Witcher3/bin/x64/witcher3.exe",
        compatBadge = "30 FPS • DXVK 1.10"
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
        if (searchQuery.isBlank()) FeaturedCatalogItems
        else FeaturedCatalogItems.filter {
            it.title.contains(searchQuery, ignoreCase = true) ||
                it.genre.contains(searchQuery, ignoreCase = true)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 44.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "Каталог Steam & DeckCore",
                    fontFamily = SstFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 24.sp,
                    color = Color.White
                )
                Text(
                    text = "Проверенные профили запуска под Mali-G720 / Dimensity 8400 Ultra",
                    fontFamily = SstFontFamily,
                    fontWeight = FontWeight.Light,
                    fontSize = 13.sp,
                    color = Color(0xFFB8C7E0)
                )
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                singleLine = true,
                placeholder = {
                    Text(
                        "Поиск игры...",
                        fontFamily = SstFontFamily,
                        fontSize = 13.sp,
                        color = Color(0xFF8FA3C4)
                    )
                },
                leadingIcon = {
                    Icon(Icons.Default.Search, contentDescription = null, tint = Color.White)
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Color(0xFF4DA6FF),
                    unfocusedBorderColor = Color(0x33FFFFFF),
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    cursorColor = Color(0xFF4DA6FF)
                ),
                shape = RoundedCornerShape(24.dp),
                modifier = Modifier
                    .width(280.dp)
                    .height(50.dp)
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 220.dp),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(filteredItems, key = { it.appId }) { item ->
                val alreadyAdded = remember(existingGames, item.appId, item.title) {
                    existingGames.any {
                        it.id == "steam_${item.appId}" ||
                            it.title.equals(item.title, ignoreCase = true) ||
                            it.exePath.equals(item.defaultExe, ignoreCase = true)
                    }
                }

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xCC111827),
                    border = BorderStroke(
                        1.dp,
                        if (alreadyAdded) Color(0xFF38BDF8) else Color(0x28FFFFFF)
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(106.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF0A0F1A))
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
                                    .padding(6.dp)
                                    .background(Color(0xCC0B1324), RoundedCornerShape(8.dp))
                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                            ) {
                                Text(
                                    text = item.compatBadge,
                                    fontFamily = SstFontFamily,
                                    fontSize = 10.sp,
                                    color = Color(0xFF7DD3FC)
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
                            text = item.genre,
                            fontFamily = SstFontFamily,
                            fontWeight = FontWeight.Light,
                            fontSize = 11.sp,
                            color = Color(0xFF9FB0CC),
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
                                            subtitle = item.genre,
                                            coverUrl = item.coverUrl,
                                            heroUrl = item.heroUrl,
                                            exePath = item.defaultExe,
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
                                containerColor = Color.White,
                                contentColor = Color.Black,
                                disabledContainerColor = Color(0x3338BDF8),
                                disabledContentColor = Color(0xFF7DD3FC)
                            ),
                            shape = RoundedCornerShape(20.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(34.dp)
                        ) {
                            Icon(
                                imageVector = if (alreadyAdded) Icons.Default.Check else Icons.Default.Add,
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
                "Оптимальный профиль RDR2 (720p / 30 FPS Lock)",
                "Используем режим PS5 Quality Lite: DXVK-Sarek + Vortek Vulkan, тени Low, текстуры Medium, лимит 30 FPS — стабильный фреймтайм без перегрева."
            ),
            Triple(
                "Grand Theft Auto V • Build 3889",
                "Настройка кэша шейдеров и DXVK-Sarek",
                "После первой компиляции шейдеров фризы пропадают, на Mali-G720 держит ровные 45–60 FPS в городе и на трассе."
            ),
            Triple(
                "Cuphead • Studio MDHR",
                "Идеальная совместимость на ARM64",
                "Запускается мгновенно в 60 FPS без дополнительных правок конфигов и почти не расходует заряд батареи."
            )
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 44.dp, vertical = 12.dp)
    ) {
        Text(
            text = "Сообщество DeckCore",
            fontFamily = SstFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 24.sp,
            color = Color.White
        )
        Text(
            text = "Конфиги запуска, тесты драйверов Mali-G720 и отчёты игроков",
            fontFamily = SstFontFamily,
            fontWeight = FontWeight.Light,
            fontSize = 13.sp,
            color = Color(0xFFB8C7E0)
        )

        Spacer(modifier = Modifier.height(14.dp))

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(posts) { (tag, title, body) ->
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xCC111827),
                    border = BorderStroke(1.dp, Color(0x28FFFFFF)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text(
                            text = tag,
                            fontFamily = SstFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 11.sp,
                            color = Color(0xFF38BDF8)
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = title,
                            fontFamily = SstFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 16.sp,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = body,
                            fontFamily = SstFontFamily,
                            fontWeight = FontWeight.Light,
                            fontSize = 13.sp,
                            color = Color(0xFFD0DCF0)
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
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xCC050811))
            .clickable { onClose() },
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Color(0xF0101726),
            border = BorderStroke(1.dp, Color(0x40FFFFFF)),
            modifier = Modifier
                .width(600.dp)
                .heightIn(max = 400.dp)
                .clickable(enabled = false) {}
        ) {
            Column(modifier = Modifier.padding(22.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.Security,
                            contentDescription = null,
                            tint = Color(0xFF38BDF8),
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = "Проверка целостности: $gameTitle",
                            fontFamily = SstFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 18.sp,
                            color = Color.White
                        )
                    }
                    IconButton(onClick = onClose) {
                        Icon(Icons.Default.Close, contentDescription = "Закрыть", tint = Color.White)
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                if (isChecking || report == null) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(vertical = 24.dp)
                    ) {
                        CircularProgressIndicator(
                            color = Color(0xFF38BDF8),
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(24.dp)
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Text(
                            text = "Сканирование заголовков PE64, RPF8 (8FPR) и контрольных сумм...",
                            fontFamily = SstFontFamily,
                            fontSize = 14.sp,
                            color = Color(0xFFD0DCF0)
                        )
                    }
                } else {
                    val itemsList: List<ValidationItem> = report.items
                    val allPassed = itemsList.isNotEmpty() && itemsList.all { it.isValid }

                    Text(
                        text = if (allPassed) "Все ключевые архивы и исполняемые файлы в порядке [OK]"
                        else "Обнаружены замечания по структуре файлов игры",
                        fontFamily = SstFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.sp,
                        color = if (allPassed) Color(0xFF4ADE80) else Color(0xFFFACC15)
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        items(itemsList) { item: ValidationItem ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(Color(0x18FFFFFF), RoundedCornerShape(10.dp))
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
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
                                        fontSize = 11.sp,
                                        color = Color(0xFF9FB0CC)
                                    )
                                }
                                Text(
                                    text = if (item.isValid) "[OK]" else "[WARN]",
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
    var activeSection by remember { mutableIntStateOf(initialTab) }
    val prefs = remember { context.getSharedPreferences("deckcore_prefs", Context.MODE_PRIVATE) }
    var steamId by remember { mutableStateOf(prefs.getString("steam_id", "") ?: "") }

    LaunchedEffect(Unit) {
        audio.play("deck_ui_into_game_detail.wav")
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xCC050811))
            .clickable { onClose() },
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(22.dp),
            color = Color(0xF2101726),
            border = BorderStroke(1.dp, Color(0x40FFFFFF)),
            modifier = Modifier
                .width(620.dp)
                .heightIn(max = 420.dp)
                .clickable(enabled = false) {}
        ) {
            Column(modifier = Modifier.padding(22.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FilterChip(
                            selected = activeSection == 0,
                            onClick = {
                                audio.play("deck_ui_tab_transition_01.wav")
                                activeSection = 0
                            },
                            label = { Text("Призы", fontFamily = SstFontFamily) },
                            leadingIcon = { Icon(Icons.Default.EmojiEvents, null, Modifier.size(16.dp)) }
                        )
                        FilterChip(
                            selected = activeSection == 1,
                            onClick = {
                                audio.play("deck_ui_tab_transition_01.wav")
                                activeSection = 1
                            },
                            label = { Text("Настройки и Steam", fontFamily = SstFontFamily) },
                            leadingIcon = { Icon(Icons.Default.Settings, null, Modifier.size(16.dp)) }
                        )
                    }
                    IconButton(onClick = onClose) {
                        Icon(Icons.Default.Close, contentDescription = "Закрыть", tint = Color.White)
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                if (activeSection == 0) {
                    val gameTitle = selectedGame?.title ?: "Общая коллекция"
                    val unlocked = selectedGame?.trophiesUnlocked ?: 0
                    val total = selectedGame?.trophiesTotal ?: 52

                    Text(
                        text = "Призы: $gameTitle ($unlocked / $total)",
                        fontFamily = SstFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 18.sp,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "Синхронизация достижений Steam и локального прогресса Box64/Wine активна.",
                        fontFamily = SstFontFamily,
                        fontSize = 13.sp,
                        color = Color(0xFFB8C7E0)
                    )
                } else {
                    val specsText = listOf(
                        "Активный профиль: PS5 Quality Lite (720p • 30 FPS • Vulkan)",
                        "Графический стек: Box64 ARM64 + Wine + DXVK-Sarek + Vortek",
                        "Целевое устройство: Poco X7 Pro (Dimensity 8400 Ultra • Mali-G720)"
                    ).joinToString("\n")

                    Text(
                        text = specsText,
                        fontFamily = SstFontFamily,
                        fontSize = 13.sp,
                        color = Color(0xFFD0DCF0)
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(Icons.Default.Person, contentDescription = null, tint = Color(0xFF38BDF8))
                        Text(
                            text = if (steamId.isNotBlank()) "Steam подключён: $steamId" else "Аккаунт Steam не привязан",
                            fontFamily = SstFontFamily,
                            fontSize = 14.sp,
                            color = Color.White,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = {
                                audio.play("deck_ui_default_activation.wav")
                                val loginUrl = "https://steamcommunity.com/openid/login?openid.ns=http://specs.openid.net/auth/2.0&openid.mode=checkid_setup&openid.return_to=https://deckcore.local/auth&openid.realm=https://deckcore.local&openid.identity=http://specs.openid.net/auth/2.0/identifier_select&openid.claimed_id=http://specs.openid.net/auth/2.0/identifier_select"
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(loginUrl)))
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = Color.Black
                            ),
                            shape = RoundedCornerShape(18.dp)
                        ) {
                            Text(
                                text = "Войти через Steam",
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
