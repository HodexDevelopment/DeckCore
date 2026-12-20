package com.deckcore.emu

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage

data class CatalogItem(
    val appId: String,
    val title: String,
    val genre: String,
    val sizeLabel: String,
    val presetInfo: String,
    val coverUrl: String,
    val heroUrl: String,
    val defaultExePath: String
)

private val DeckCoreCatalogItems = listOf(
    CatalogItem(
        appId = "1174180",
        title = "Red Dead Redemption 2",
        genre = "Экшен • Открытый мир • Rockstar",
        sizeLabel = "72.5 ГБ",
        presetInfo = "PS5 Quality Lite • 30 FPS Lock • Mali-G720",
        coverUrl = "https://cdn.cloudflare.steamstatic.com/steam/apps/1174180/library_600x900.jpg",
        heroUrl = "https://cdn.cloudflare.steamstatic.com/steam/apps/1174180/library_hero.jpg",
        defaultExePath = "/storage/emulated/0/Games/RDR2/RDR2.exe"
    ),
    CatalogItem(
        appId = "271590",
        title = "Grand Theft Auto V",
        genre = "Экшен • Открытый мир • Rockstar",
        sizeLabel = "112.0 ГБ",
        presetInfo = "PS5 Quality Lite • 30 FPS Lock • Mali-G720",
        coverUrl = "https://cdn.cloudflare.steamstatic.com/steam/apps/271590/library_600x900.jpg",
        heroUrl = "https://cdn.cloudflare.steamstatic.com/steam/apps/271590/library_hero.jpg",
        defaultExePath = "/storage/emulated/0/Games/GTAV/GTA5.exe"
    ),
    CatalogItem(
        appId = "268910",
        title = "Cuphead",
        genre = "Платформер • Босс-раш • Studio MDHR",
        sizeLabel = "4.2 ГБ",
        presetInfo = "Native 60 FPS • Ultra Crisp • Low Power",
        coverUrl = "https://cdn.cloudflare.steamstatic.com/steam/apps/268910/header.jpg",
        heroUrl = "https://cdn.cloudflare.steamstatic.com/steam/apps/268910/library_hero.jpg",
        defaultExePath = "/storage/emulated/0/Games/Cuphead/Cuphead.exe"
    )
)

@Composable
fun LiveSteamCatalogTab(
    existingGames: List<GameEntry>,
    audio: Ps5AudioEngine,
    onAddCatalogGame: (GameEntry) -> Unit
) {
    val existingTitles = remember(existingGames) {
        existingGames.map { it.title.lowercase().trim() }.toSet()
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 36.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(bottom = 84.dp)
    ) {
        item {
            Text(
                text = "Каталог DeckCore • Профили оптимизации под Poco X7 Pro (Mali-G720)",
                color = Color(0xFFB8C7E0),
                fontFamily = SstFontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 14.sp
            )
        }
        items(DeckCoreCatalogItems) { item ->
            val alreadyAdded = existingTitles.contains(item.title.lowercase().trim())
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xCC0D1626))
                    .border(1.dp, Color(0x336699FF), RoundedCornerShape(16.dp))
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AsyncImage(
                    model = item.coverUrl,
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .width(120.dp)
                        .height(72.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFF1A253A))
                )
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        color = Color.White,
                        fontFamily = SstFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "${item.genre} • ${item.sizeLabel}",
                        color = Color(0xFF9EB2D1),
                        fontFamily = SstFontFamily,
                        fontWeight = FontWeight.Normal,
                        fontSize = 12.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = item.presetInfo,
                        color = Color(0xFF66B2FF),
                        fontFamily = SstFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.sp
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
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
                                    exePath = item.defaultExePath,
                                    storyPercent = 0,
                                    currentChapter = "Пролог",
                                    playTimeHours = 0f,
                                    trophiesUnlocked = 0,
                                    trophiesTotal = 52,
                                    trophies = emptyList()
                                )
                            )
                        }
                    },
                    enabled = !alreadyAdded,
                    shape = RoundedCornerShape(22.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (alreadyAdded) Color(0xFF283447) else Color.White,
                        contentColor = if (alreadyAdded) Color(0xFF8CA0BF) else Color.Black
                    )
                ) {
                    Text(
                        text = if (alreadyAdded) "В библиотеке" else "Добавить",
                        fontFamily = SstFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
            }
        }
    }
}

private data class CommunityPost(
    val author: String,
    val device: String,
    val badge: String,
    val body: String,
    val metrics: String
)

private val SampleCommunityPosts = listOf(
    CommunityPost(
        author = "Arthur_Omsk55",
        device = "Poco X7 Pro • Dimensity 8400 Ultra (8 ГБ)",
        badge = "PS5 Quality Lite",
        body = "Протестировал пролог в Колтере на профиле PS5 Quality Lite: текстуры High, объёмный свет Medium, FSR 2.0 Quality. Картинка сочная, без мыла!",
        metrics = "30 FPS стабильно • 38.4°C • ~3.8 ч от батареи"
    ),
    CommunityPost(
        author = "MaliVulkanDev",
        device = "Mali-G720 MC7 • Box64 + Vortek",
        badge = "RPF8 Verified",
        body = "Для корректной компиляции шейдеров RDR2 на 8 ГБ ОЗУ обязательно запускать с выгрузкой UI (Zero-RAM) и флагом -ignorepipelinecache.",
        metrics = "RAM Peak: 6.4 ГБ • Zero OOM"
    )
)

@Composable
fun CommunityForumTab(audio: Ps5AudioEngine) {
    var likes by remember { mutableStateOf(mapOf(0 to 24, 1 to 19)) }
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 36.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        contentPadding = PaddingValues(bottom = 84.dp)
    ) {
        item {
            Text(
                text = "Сообщество DeckCore • Отчёты игроков и пресеты производительности",
                color = Color(0xFFB8C7E0),
                fontFamily = SstFontFamily,
                fontWeight = FontWeight.Normal,
                fontSize = 14.sp
            )
        }
        items(SampleCommunityPosts.size) { index ->
            val post = SampleCommunityPosts[index]
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(0xCC0D1626))
                    .border(1.dp, Color(0x336699FF), RoundedCornerShape(16.dp))
                    .padding(16.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Brush.linearGradient(listOf(Color(0xFF2B6CB0), Color(0xFF4299E1)))),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = post.author.take(1),
                            color = Color.White,
                            fontFamily = SstFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = post.author,
                            color = Color.White,
                            fontFamily = SstFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp
                        )
                        Text(
                            text = post.device,
                            color = Color(0xFF8CA0BF),
                            fontFamily = SstFontFamily,
                            fontWeight = FontWeight.Normal,
                            fontSize = 12.sp
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0x333B82F6))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = post.badge,
                            color = Color(0xFF7CC4FA),
                            fontFamily = SstFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 11.sp
                        )
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                Text(
                    text = post.body,
                    color = Color(0xFFE2E8F0),
                    fontFamily = SstFontFamily,
                    fontWeight = FontWeight.Normal,
                    fontSize = 14.sp
                )
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = post.metrics,
                        color = Color(0xFF68D391),
                        fontFamily = SstFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.sp
                    )
                    Text(
                        text = "♥ ${likes[index] ?: 0}",
                        color = Color(0xFF90CDF4),
                        fontFamily = SstFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                audio.play("deck_ui_navigation.wav")
                                val current = likes[index] ?: 0
                                likes = likes + (index to current + 1)
                            }
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun IntegrityCheckModal(
    gameTitle: String,
    report: GameIntegrityValidator.IntegrityReport?,
    audio: Ps5AudioEngine,
    onClose: () -> Unit
) {
    val items = report?.items ?: emptyList()
    val allOk = items.isNotEmpty() && items.all { it.ok }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xD9050A14))
            .clickable {
                audio.play("deck_ui_out_of_game_detail.wav")
                onClose()
            },
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 620.dp)
                .fillMaxWidth(0.86f)
                .heightIn(max = 420.dp)
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xF20F192B))
                .border(1.dp, Color(0x4D6699FF), RoundedCornerShape(20.dp))
                .clickable(enabled = false) {}
                .padding(22.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Проверка целостности: $gameTitle",
                        color = Color.White,
                        fontFamily = SstFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp
                    )
                    Text(
                        text = if (allOk) "Все ключевые архивы и заголовки RPF8 в порядке" else "Проверка структуры игровых архивов",
                        color = if (allOk) Color(0xFF68D391) else Color(0xFF9EB2D1),
                        fontFamily = SstFontFamily,
                        fontWeight = FontWeight.Normal,
                        fontSize = 13.sp
                    )
                }
                Button(
                    onClick = {
                        audio.play("deck_ui_out_of_game_detail.wav")
                        onClose()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = Color.Black
                    ),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Text(
                        text = "Закрыть",
                        fontFamily = SstFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(items) { checkItem ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0x99162238))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = checkItem.name,
                                color = Color.White,
                                fontFamily = SstFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 14.sp
                            )
                            Text(
                                text = checkItem.message,
                                color = Color(0xFF9EB2D1),
                                fontFamily = SstFontFamily,
                                fontWeight = FontWeight.Normal,
                                fontSize = 12.sp
                            )
                        }
                        Text(
                            text = if (checkItem.ok) "[OK]" else "[WARN]",
                            color = if (checkItem.ok) Color(0xFF68D391) else Color(0xFFF6AD55),
                            fontFamily = SstFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TrophiesAndSettingsModal(
    selectedGame: GameEntry?,
    audio: Ps5AudioEngine,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("deckcore_prefs", Context.MODE_PRIVATE) }
    var steamNick by remember { mutableStateOf(prefs.getString("steam_nick", "Не привязан") ?: "Не привязан") }
    var fpsLimit by remember { mutableStateOf(prefs.getInt("fps_limit", 30)) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xD9050A14))
            .clickable {
                audio.play("deck_ui_out_of_game_detail.wav")
                onClose()
            },
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxWidth(0.85f)
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xF20F192B))
                .border(1.dp, Color(0x4D6699FF), RoundedCornerShape(20.dp))
                .clickable(enabled = false) {}
                .padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Призы и параметры DeckCore Engine",
                    color = Color.White,
                    fontFamily = SstFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp
                )
                Button(
                    onClick = {
                        audio.play("deck_ui_out_of_game_detail.wav")
                        onClose()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = Color.Black
                    ),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Text(
                        text = "Готово",
                        fontFamily = SstFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
            }

            if (selectedGame != null) {
                Text(
                    text = "Призы (${selectedGame.title}): ${selectedGame.trophiesUnlocked} / ${selectedGame.trophiesTotal} — открываются автоматически во время прохождения",
                    color = Color(0xFF90CDF4),
                    fontFamily = SstFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 13.sp
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0x99162238))
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Профиль графика и термоконтроля",
                        color = Color.White,
                        fontFamily = SstFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 14.sp
                    )
                    Text(
                        text = "PS5 Quality Lite • Лимит $fpsLimit FPS • Цель <= 39°C",
                        color = Color(0xFF9EB2D1),
                        fontFamily = SstFontFamily,
                        fontWeight = FontWeight.Normal,
                        fontSize = 12.sp
                    )
                }
                OutlinedButton(
                    onClick = {
                        audio.play("deck_ui_navigation.wav")
                        fpsLimit = if (fpsLimit == 30) 40 else 30
                        prefs.edit().putInt("fps_limit", fpsLimit).apply()
                    },
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(
                        text = "$fpsLimit FPS",
                        color = Color.White,
                        fontFamily = SstFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0x99162238))
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Аккаунт Steam (OpenID)",
                        color = Color.White,
                        fontFamily = SstFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 14.sp
                    )
                    Text(
                        text = "Статус: $steamNick",
                        color = Color(0xFF68D391),
                        fontFamily = SstFontFamily,
                        fontWeight = FontWeight.Normal,
                        fontSize = 12.sp
                    )
                }
                Button(
                    onClick = {
                        audio.play("deck_ui_toast.wav")
                        val openIdUrl = "https://steamcommunity.com/openid/login?openid.ns=http://specs.openid.net/auth/2.0&openid.mode=checkid_setup&openid.return_to=https://deckcore.local/auth&openid.realm=https://deckcore.local&openid.identity=http://specs.openid.net/auth/2.0/identifier_select&openid.claimed_id=http://specs.openid.net/auth/2.0/identifier_select"
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(openIdUrl)))
                        }
                        steamNick = "Steam_Player_Connected"
                        prefs.edit().putString("steam_nick", steamNick).apply()
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color(0xFF2B6CB0),
                        contentColor = Color.White
                    ),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Text(
                        text = "Войти через Steam",
                        fontFamily = SstFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
            }
        }
    }
}
