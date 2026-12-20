package com.deckcore.emu

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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

@Composable
fun LiveSteamCatalogTab(
    existingGames: List<GameEntry>,
    audio: Ps5AudioEngine,
    onAddCatalogGame: (GameEntry) -> Unit
) {
    val catalogItems = remember {
        listOf(
            GameEntry(
                id = "rdr2_steam",
                title = "Red Dead Redemption 2",
                subtitle = "Rockstar Games • PS5 Quality Lite (30 FPS / Vulkan)",
                coverUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/1174180/library_600x900.jpg",
                heroUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/1174180/library_hero.jpg",
                exePath = "/storage/emulated/0/Games/RDR2/RDR2.exe",
                storyPercent = 0,
                currentChapter = "Глава 1: Колтер",
                playTimeHours = 0.0f,
                trophiesUnlocked = 0,
                trophiesTotal = 52,
                trophies = emptyList()
            ),
            GameEntry(
                id = "gtav_steam",
                title = "Grand Theft Auto V",
                subtitle = "Rockstar North • DirectX 11 / DXVK-Sarek",
                coverUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/271590/library_600x900.jpg",
                heroUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/271590/library_hero.jpg",
                exePath = "/storage/emulated/0/Games/GTAV/GTA5.exe",
                storyPercent = 0,
                currentChapter = "Пролог: Людендорф",
                playTimeHours = 0.0f,
                trophiesUnlocked = 0,
                trophiesTotal = 78,
                trophies = emptyList()
            ),
            GameEntry(
                id = "cuphead_steam",
                title = "Cuphead",
                subtitle = "Studio MDHR • 60 FPS / Ultra Low Power",
                coverUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/268910/header.jpg",
                heroUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/268910/library_hero.jpg",
                exePath = "/storage/emulated/0/Games/Cuphead/Cuphead.exe",
                storyPercent = 0,
                currentChapter = "Чернильный остров I",
                playTimeHours = 0.0f,
                trophiesUnlocked = 0,
                trophiesTotal = 42,
                trophies = emptyList()
            )
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 36.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "Каталог оптимизированных игр для Poco X7 Pro (Mali-G720)",
                color = Color.White,
                fontFamily = SstFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 18.sp
            )
        }
        items(catalogItems) { item ->
            val alreadyAdded = existingGames.any {
                it.title.equals(item.title, ignoreCase = true) || it.id == item.id
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0x26FFFFFF))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AsyncImage(
                    model = item.coverUrl,
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(width = 96.dp, height = 56.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xFF141B29))
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        color = Color.White,
                        fontFamily = SstFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = item.subtitle,
                        color = Color(0xB3FFFFFF),
                        fontFamily = SstFontFamily,
                        fontWeight = FontWeight.Light,
                        fontSize = 12.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Button(
                    onClick = {
                        if (!alreadyAdded) {
                            audio.play("deck_ui_toast.wav")
                            onAddCatalogGame(item)
                        }
                    },
                    enabled = !alreadyAdded,
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (alreadyAdded) Color(0x33FFFFFF) else Color.White,
                        contentColor = if (alreadyAdded) Color.White else Color.Black
                    )
                ) {
                    Text(
                        text = if (alreadyAdded) "В библиотеке" else "Добавить",
                        fontFamily = SstFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}

@Composable
fun CommunityForumTab(audio: Ps5AudioEngine) {
    val posts = remember {
        listOf(
            Triple(
                "Hodex • Poco X7 Pro (Dimensity 8400 Ultra)",
                "Red Dead Redemption 2 • Профиль PS5 Quality Lite",
                "Текстуры High, объёмный свет и тени Medium, FSR 2.0 Quality + лимит 30 FPS. Без мыла, температура до 39°C."
            ),
            Triple(
                "MaliVulkanDev • ARM64 Testing",
                "Box64 + Vortek Vulkan Bridge для Mali-G720",
                "Флаги -vulkan -ignorepipelinecache убирают статтеры при первой загрузке Колтера на 8 ГБ ОЗУ."
            ),
            Triple(
                "ArthurMorgan_RU • DeckCore Community",
                "Cuphead • Энергосберегающий профиль",
                "Стабильные 60 FPS при минимальном нагреве батареи в дороге."
            )
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 36.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(
                text = "Сообщество DeckCore • Отчёты производительности и профили",
                color = Color.White,
                fontFamily = SstFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 18.sp
            )
        }
        items(posts) { (author, title, body) ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0x22FFFFFF))
                    .padding(14.dp)
            ) {
                Text(
                    text = author,
                    color = Color(0xFF60A5FA),
                    fontFamily = SstFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 12.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = title,
                    color = Color.White,
                    fontFamily = SstFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 15.sp
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = body,
                    color = Color(0xCCFFFFFF),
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
    report: GameIntegrityValidator.IntegrityReport?,
    audio: Ps5AudioEngine,
    onClose: () -> Unit
) {
    val itemsList: List<GameIntegrityValidator.FileCheckResult> = report?.results ?: emptyList()
    val allOk = itemsList.isNotEmpty() && itemsList.all { it.ok }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xCC050811))
            .clickable {
                audio.play("deck_ui_out_of_game_detail.wav")
                onClose()
            },
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.76f)
                .fillMaxHeight(0.82f)
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xFF0E1422))
                .clickable(enabled = false) {}
                .padding(20.dp)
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
                        fontWeight = FontWeight.Medium,
                        fontSize = 17.sp
                    )
                    Text(
                        text = if (allOk) "Все ключевые архивы и исполняемые файлы в норме" else (report?.summary ?: "Выполняется анализ файлов..."),
                        color = if (allOk) Color(0xFF4ADE80) else Color(0xFFFBBF24),
                        fontFamily = SstFontFamily,
                        fontWeight = FontWeight.Light,
                        fontSize = 12.sp
                    )
                }
                TextButton(onClick = {
                    audio.play("deck_ui_out_of_game_detail.wav")
                    onClose()
                }) {
                    Text("Закрыть", color = Color.White, fontFamily = SstFontFamily)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(itemsList) { checkItem ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0x18FFFFFF))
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
                                fontSize = 13.sp
                            )
                            Text(
                                text = checkItem.message,
                                color = Color(0xB3FFFFFF),
                                fontFamily = SstFontFamily,
                                fontWeight = FontWeight.Light,
                                fontSize = 11.sp
                            )
                        }
                        Text(
                            text = if (checkItem.ok) "[OK]" else "[ВНИМАНИЕ]",
                            color = if (checkItem.ok) Color(0xFF4ADE80) else Color(0xFFF87171),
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
fun TrophiesAndSettingsModal(
    selectedGame: GameEntry?,
    audio: Ps5AudioEngine,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("deckcore_prefs", Context.MODE_PRIVATE) }
    var steamNick by remember { mutableStateOf(prefs.getString("steam_nick", "DeckCore Player") ?: "DeckCore Player") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xCC050811))
            .clickable {
                audio.play("deck_ui_out_of_game_detail.wav")
                onClose()
            },
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.72f)
                .clip(RoundedCornerShape(20.dp))
                .background(Color(0xFF0E1422))
                .clickable(enabled = false) {}
                .padding(22.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Профиль, Призы и Настройки ядра",
                    color = Color.White,
                    fontFamily = SstFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 18.sp
                )
                TextButton(onClick = {
                    audio.play("deck_ui_out_of_game_detail.wav")
                    onClose()
                }) {
                    Text("Закрыть", color = Color.White, fontFamily = SstFontFamily)
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0x1AFFFFFF))
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Аккаунт: $steamNick",
                        color = Color.White,
                        fontFamily = SstFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 14.sp
                    )
                    Text(
                        text = "Уровень призов: 1 • Прогресс ${selectedGame?.title ?: "RDR2"}: ${selectedGame?.trophiesUnlocked ?: 0}/${selectedGame?.trophiesTotal ?: 52}",
                        color = Color(0xB3FFFFFF),
                        fontFamily = SstFontFamily,
                        fontWeight = FontWeight.Light,
                        fontSize = 12.sp
                    )
                }
                Button(
                    onClick = {
                        audio.play("deck_ui_toast.wav")
                        val authUrl = "https://steamcommunity.com/openid/login?openid.ns=http://specs.openid.net/auth/2.0&openid.mode=checkid_setup&openid.return_to=https://deckcore.emu/auth&openid.realm=https://deckcore.emu&openid.identity=http://specs.openid.net/auth/2.0/identifier_select&openid.claimed_id=http://specs.openid.net/auth/2.0/identifier_select"
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(authUrl)))
                        }
                    },
                    shape = RoundedCornerShape(20.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2563EB))
                ) {
                    Text("Войти через Steam", color = Color.White, fontFamily = SstFontFamily, fontSize = 12.sp)
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0x1AFFFFFF))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "Активный профиль графики: PS5 Quality Lite (Mali-G720)",
                    color = Color(0xFF4ADE80),
                    fontFamily = SstFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.sp
                )
                Text(
                    text = "• Текстуры: High | Освещение и тени: Medium | FSR 2.0 Quality
• Лимит кадров: 30 FPS | Целевая температура: ≤39°C | Zero-RAM: Вкл.",
                    color = Color(0xCCFFFFFF),
                    fontFamily = SstFontFamily,
                    fontWeight = FontWeight.Light,
                    fontSize = 12.sp
                )
            }
        }
    }
}
