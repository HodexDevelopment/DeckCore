package com.deckcore.emu

import android.content.Context
import android.content.Intent
import android.net.Uri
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
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Verified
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

data class CatalogItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val coverUrl: String,
    val heroUrl: String,
    val defaultExePath: String,
    val trophiesTotal: Int,
    val sizeInfo: String
)

private val DEFAULT_CATALOG = listOf(
    CatalogItem(
        id = "rdr2",
        title = "Red Dead Redemption 2",
        subtitle = "Rockstar Games • PS5 Quality Lite (30 FPS)",
        coverUrl = "https://shared.fastly.steamstatic.com/store_item_assets/steam/apps/1174180/library_600x900.jpg",
        heroUrl = "https://shared.fastly.steamstatic.com/store_item_assets/steam/apps/1174180/library_hero.jpg",
        defaultExePath = "/storage/emulated/0/Games/RDR2/RDR2.exe",
        trophiesTotal = 52,
        sizeInfo = "72.5 ГБ • RPF8"
    ),
    CatalogItem(
        id = "gtav",
        title = "Grand Theft Auto V",
        subtitle = "Rockstar North • DirectX 11 / DXVK",
        coverUrl = "https://shared.fastly.steamstatic.com/store_item_assets/steam/apps/271590/library_600x900.jpg",
        heroUrl = "https://shared.fastly.steamstatic.com/store_item_assets/steam/apps/271590/library_hero.jpg",
        defaultExePath = "/storage/emulated/0/Games/GTAV/GTA5.exe",
        trophiesTotal = 78,
        sizeInfo = "68.0 ГБ • RPF7"
    ),
    CatalogItem(
        id = "cuphead",
        title = "Cuphead",
        subtitle = "Studio MDHR • 60 FPS Native",
        coverUrl = "https://shared.fastly.steamstatic.com/store_item_assets/steam/apps/268910/header.jpg",
        heroUrl = "https://shared.fastly.steamstatic.com/store_item_assets/steam/apps/268910/library_hero.jpg",
        defaultExePath = "/storage/emulated/0/Games/Cuphead/Cuphead.exe",
        trophiesTotal = 42,
        sizeInfo = "4.2 ГБ • Unity"
    ),
    CatalogItem(
        id = "witcher3",
        title = "The Witcher 3: Wild Hunt",
        subtitle = "CD PROJEKT RED • Next-Gen DX11",
        coverUrl = "https://shared.fastly.steamstatic.com/store_item_assets/steam/apps/292030/library_600x900.jpg",
        heroUrl = "https://shared.fastly.steamstatic.com/store_item_assets/steam/apps/292030/library_hero.jpg",
        defaultExePath = "/storage/emulated/0/Games/Witcher3/bin/x64/witcher3.exe",
        trophiesTotal = 78,
        sizeInfo = "54.1 ГБ • REDengine"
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

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 28.dp, vertical = 12.dp)
    ) {
        Text(
            text = "Каталог DeckCore • Оптимизировано для Mali-G720",
            color = Color.White,
            fontFamily = SstFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 20.sp
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Нажмите на карточку, чтобы добавить профиль игры в библиотеку PS5",
            color = Color(0xFFA8B3C5),
            fontFamily = SstFontFamily,
            fontWeight = FontWeight.Light,
            fontSize = 13.sp
        )
        Spacer(modifier = Modifier.height(14.dp))

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(DEFAULT_CATALOG, key = { it.id }) { item ->
                val alreadyAdded = existingGames.any {
                    it.id.equals(item.id, ignoreCase = true) ||
                        it.title.equals(item.title, ignoreCase = true) ||
                        it.exePath.equals(item.defaultExePath, ignoreCase = true)
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(112.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xCC121926))
                        .border(
                            width = 1.dp,
                            color = if (alreadyAdded) Color(0x664ADE80) else Color(0x33FFFFFF),
                            shape = RoundedCornerShape(16.dp)
                        )
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AsyncImage(
                        model = item.coverUrl,
                        contentDescription = item.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .width(68.dp)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF1E293B))
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.title,
                            color = Color.White,
                            fontFamily = SstFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 14.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = item.sizeInfo,
                            color = Color(0xFF93C5FD),
                            fontFamily = SstFontFamily,
                            fontWeight = FontWeight.Light,
                            fontSize = 11.sp
                        )
                        Spacer(modifier = Modifier.weight(1f))
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(
                                    if (alreadyAdded) Color(0x334ADE80) else Color.White
                                )
                                .clickable(enabled = !alreadyAdded) {
                                    audio.achievement()
                                    onAddCatalogGame(
                                        GameEntry(
                                            id = item.id,
                                            title = item.title,
                                            subtitle = item.subtitle,
                                            coverUrl = item.coverUrl,
                                            heroUrl = item.heroUrl,
                                            exePath = item.defaultExePath,
                                            storyPercent = 0,
                                            currentChapter = "Пролог",
                                            playTimeHours = "0 ч",
                                            trophiesUnlocked = 0,
                                            trophiesTotal = item.trophiesTotal
                                        )
                                    )
                                }
                                .padding(horizontal = 14.dp, vertical = 5.dp)
                        ) {
                            Text(
                                text = if (alreadyAdded) "В библиотеке ✓" else "+ Добавить",
                                color = if (alreadyAdded) Color(0xFF86EFAC) else Color(0xFF0A0F1A),
                                fontFamily = SstFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 11.sp
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun CommunityForumTab(
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val audio = remember { Ps5AudioEngine(context) }

    val posts = remember {
        listOf(
            Triple(
                "Arthur_X7Pro • Poco X7 Pro (Dimensity 8400 Ultra)",
                "Пресет PS5 Quality Lite держит стабильные 30 FPS в Валентайне при 38.4°C",
                "Box64 ARM64 + DXVK-Sarek + FSR 2.0 Quality. Текстуры Ultra, тени Medium."
            ),
            Triple(
                "DeckCore_Dev • Официальный канал сборки",
                "Валидатор RPF8 обновлён: поддержка 8FPR и контрольных сумм RDR2",
                "Проверяйте целостность файлов через кнопку ••• рядом с кнопкой «Играть»."
            ),
            Triple(
                "GhostOfSaintDenis • 42 ч в игре",
                "Автономность на 6000 мАч при лимите 30 FPS составляет ~3 ч 50 мин",
                "Рекомендуем включить режим Zero-RAM перед запуском тяжёлых сцен."
            )
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 28.dp, vertical = 12.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = Icons.Default.Forum,
                contentDescription = null,
                tint = Color(0xFF60A5FA),
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Сообщество DeckCore • Отчёты и пресеты",
                color = Color.White,
                fontFamily = SstFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 19.sp
            )
        }
        Spacer(modifier = Modifier.height(12.dp))

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(posts) { (author, headline, body) ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xCC121926))
                        .border(1.dp, Color(0x26FFFFFF), RoundedCornerShape(14.dp))
                        .clickable { audio.focusChange() }
                        .padding(14.dp)
                ) {
                    Text(
                        text = author,
                        color = Color(0xFF93C5FD),
                        fontFamily = SstFontFamily,
                        fontWeight = FontWeight.Light,
                        fontSize = 11.sp
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = headline,
                        color = Color.White,
                        fontFamily = SstFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 14.sp
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = body,
                        color = Color(0xFFCBD5E1),
                        fontFamily = SstFontFamily,
                        fontWeight = FontWeight.Light,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}

@Composable
fun IntegrityCheckModal(
    gameTitle: String,
    isChecking: Boolean = false,
    report: GameIntegrityValidator.ValidationReport?,
    onClose: () -> Unit
) {
    val itemsList: List<GameIntegrityValidator.ValidationItem> = report?.items ?: emptyList()
    val allPassed = itemsList.isNotEmpty() && itemsList.all { it.isValid }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xD9050811))
            .clickable(onClick = onClose)
            .padding(28.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.86f)
                .fillMaxHeight(0.86f)
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xFF0F172A))
                .border(1.dp, Color(0x40FFFFFF), RoundedCornerShape(20.dp))
                .clickable(enabled = false) {}
                .padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Default.Verified,
                    contentDescription = null,
                    tint = if (allPassed) Color(0xFF4ADE80) else Color(0xFFFBBF24),
                    modifier = Modifier.size(22.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Проверка целостности: $gameTitle",
                        color = Color.White,
                        fontFamily = SstFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 17.sp
                    )
                    Text(
                        text = if (isChecking) {
                            "Сканирование архивов игры..."
                        } else if (allPassed) {
                            "Все ключевые архивы и сигнатуры RPF8 подтверждены"
                        } else {
                            "Отчёт валидатора файлов игры"
                        },
                        color = Color(0xFF94A3B8),
                        fontFamily = SstFontFamily,
                        fontWeight = FontWeight.Light,
                        fontSize = 12.sp
                    )
                }
                IconButton(onClick = onClose) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Закрыть",
                        tint = Color.White
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            if (isChecking) {
                Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(color = Color.White)
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(items = itemsList) { checkItem: GameIntegrityValidator.ValidationItem ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF1E293B))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = if (checkItem.isValid) {
                                    Icons.Default.CheckCircle
                                } else {
                                    Icons.Default.ErrorOutline
                                },
                                contentDescription = null,
                                tint = if (checkItem.isValid) Color(0xFF4ADE80) else Color(0xFFF87171),
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = checkItem.fileName,
                                    color = Color.White,
                                    fontFamily = SstFontFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 13.sp
                                )
                                Text(
                                    text = checkItem.detail,
                                    color = Color(0xFFCBD5E1),
                                    fontFamily = SstFontFamily,
                                    fontWeight = FontWeight.Light,
                                    fontSize = 11.sp
                                )
                            }
                            Text(
                                text = if (checkItem.isValid) "[OK]" else "[ERR]",
                                color = if (checkItem.isValid) Color(0xFF4ADE80) else Color(0xFFF87171),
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
fun TrophiesAndSettingsModal(
    selectedGame: GameEntry?,
    initialTab: Int = 0,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val audio = remember { Ps5AudioEngine(context) }
    var tab by remember { mutableIntStateOf(initialTab) }
    val prefs = remember { context.getSharedPreferences("deckcore_steam_prefs", Context.MODE_PRIVATE) }
    var steamName by remember {
        mutableStateOf(prefs.getString("steam_nickname", "Гость DeckCore") ?: "Гость DeckCore")
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xD9050811))
            .clickable(onClick = onClose)
            .padding(28.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.84f)
                .fillMaxHeight(0.82f)
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xFF0F172A))
                .border(1.dp, Color(0x40FFFFFF), RoundedCornerShape(20.dp))
                .clickable(enabled = false) {}
                .padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    listOf("Призы PS5", "Настройки ядра", "Профиль Steam").forEachIndexed { idx, label ->
                        val active = tab == idx
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (active) Color.White else Color(0xFF1E293B))
                                .clickable {
                                    audio.tabChange()
                                    tab = idx
                                }
                                .padding(horizontal = 14.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = label,
                                color = if (active) Color(0xFF0F172A) else Color.White,
                                fontFamily = SstFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.weight(1f))
                IconButton(onClick = onClose) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Закрыть",
                        tint = Color.White
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            when (tab) {
                0 -> {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Default.EmojiEvents,
                            contentDescription = null,
                            tint = Color(0xFFFBBF24),
                            modifier = Modifier.size(28.dp)
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = selectedGame?.title ?: "Библиотека призов DeckCore",
                                color = Color.White,
                                fontFamily = SstFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 16.sp
                            )
                            Text(
                                text = "Открыто призов: ${selectedGame?.trophiesUnlocked ?: 0} из ${selectedGame?.trophiesTotal ?: 52}. Достижения разблокируются автоматически во время прохождения.",
                                color = Color(0xFF94A3B8),
                                fontFamily = SstFontFamily,
                                fontWeight = FontWeight.Light,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
                1 -> {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Settings,
                                contentDescription = null,
                                tint = Color(0xFF60A5FA),
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Пресет графики: PS5 Quality Lite (30 FPS / ≤39°C)",
                                color = Color.White,
                                fontFamily = SstFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 15.sp
                            )
                        }
                        val specsText = listOf(
                            "• Транслятор CPU: Box64 ARM64 (скомпилирован под Cortex-A725)",
                            "• Рендер GPU: DXVK-Sarek + Vortek Vulkan (Mali-G720 MC7)",
                            "• Апскейл: AMD FSR 2.0 Quality • Лимит кадров: 30 FPS",
                            "• Память: режим Zero-RAM (полная выгрузка UI при запуске игры)"
                        ).joinToString("\\n")
                        Text(
                            text = specsText,
                            color = Color(0xFFCBD5E1),
                            fontFamily = SstFontFamily,
                            fontWeight = FontWeight.Light,
                            fontSize = 13.sp,
                            lineHeight = 20.sp
                        )
                    }
                }
                2 -> {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Default.Person,
                                contentDescription = null,
                                tint = Color(0xFF38BDF8),
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Аккаунт: $steamName",
                                color = Color.White,
                                fontFamily = SstFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 15.sp
                            )
                        }
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(Color.White)
                                .clickable {
                                    audio.defaultActivation()
                                    val openIdUrl = "https://steamcommunity.com/openid/login" +
                                        "?openid.ns=http://specs.openid.net/auth/2.0" +
                                        "&openid.mode=checkid_setup" +
                                        "&openid.return_to=https://deckcore.emu/auth" +
                                        "&openid.realm=https://deckcore.emu" +
                                        "&openid.identity=http://specs.openid.net/auth/2.0/identifier_select" +
                                        "&openid.claimed_id=http://specs.openid.net/auth/2.0/identifier_select"
                                    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(openIdUrl))
                                    context.startActivity(intent)
                                }
                                .padding(horizontal = 18.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = "Войти через Steam OpenID",
                                color = Color(0xFF0F172A),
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
}
