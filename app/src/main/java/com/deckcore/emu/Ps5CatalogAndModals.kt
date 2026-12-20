package com.deckcore.emu

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Memory
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VerifiedUser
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
import coil.compose.AsyncImage

data class CatalogItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val coverUrl: String,
    val heroUrl: String,
    val fpsTarget: String,
    val defaultExeHint: String
)

@Composable
fun LiveSteamCatalogTab(
    existingGames: List<GameEntry>,
    audio: Ps5AudioEngine,
    onAddCatalogGame: (GameEntry) -> Unit,
    modifier: Modifier = Modifier
) {
    val catalogItems = remember {
        listOf(
            CatalogItem(
                id = "rdr2_steam_1174180",
                title = "Red Dead Redemption 2",
                subtitle = "Rockstar Games • PS5 Quality Lite (30 FPS)",
                coverUrl = "https://cdn.akamai.steamstatic.com/steam/apps/1174180/library_600x900_2x.jpg",
                heroUrl = "https://cdn.akamai.steamstatic.com/steam/apps/1174180/library_hero.jpg",
                fpsTarget = "30 FPS • Mali-G720",
                defaultExeHint = "/storage/emulated/0/Games/RDR2/RDR2.exe"
            ),
            CatalogItem(
                id = "gtav_steam_271590",
                title = "Grand Theft Auto V",
                subtitle = "Rockstar North • Высокие + 30/40 FPS",
                coverUrl = "https://cdn.akamai.steamstatic.com/steam/apps/271590/library_600x900_2x.jpg",
                heroUrl = "https://cdn.akamai.steamstatic.com/steam/apps/271590/library_hero.jpg",
                fpsTarget = "30–40 FPS • Mali-G720",
                defaultExeHint = "/storage/emulated/0/Games/GTAV/GTA5.exe"
            ),
            CatalogItem(
                id = "cuphead_steam_268910",
                title = "Cuphead",
                subtitle = "Studio MDHR • Идеально 60 FPS",
                coverUrl = "https://cdn.akamai.steamstatic.com/steam/apps/268910/header.jpg",
                heroUrl = "https://cdn.akamai.steamstatic.com/steam/apps/268910/library_hero.jpg",
                fpsTarget = "60 FPS • Ultra Light",
                defaultExeHint = "/storage/emulated/0/Games/Cuphead/Cuphead.exe"
            ),
            CatalogItem(
                id = "witcher3_steam_292030",
                title = "The Witcher 3: Wild Hunt",
                subtitle = "CD PROJEKT RED • DXVK-Sarek",
                coverUrl = "https://cdn.akamai.steamstatic.com/steam/apps/292030/library_600x900_2x.jpg",
                heroUrl = "https://cdn.akamai.steamstatic.com/steam/apps/292030/library_hero.jpg",
                fpsTarget = "30 FPS • Balanced",
                defaultExeHint = "/storage/emulated/0/Games/Witcher3/bin/x64/witcher3.exe"
            )
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 36.dp, vertical = 12.dp)
    ) {
        Text(
            text = "Каталог игр DeckCore",
            color = Color.White,
            fontFamily = SstFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 26.sp
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Готовые профили оптимизации под Poco X7 Pro (Dimensity 8400 Ultra • Mali-G720)",
            color = Color(0xFFB0BEC5),
            fontFamily = SstFontFamily,
            fontWeight = FontWeight.Light,
            fontSize = 14.sp
        )
        Spacer(modifier = Modifier.height(18.dp))

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(bottom = 84.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(catalogItems) { item ->
                val alreadyAdded = remember(existingGames, item.title, item.id) {
                    existingGames.any {
                        it.id == item.id || it.title.equals(item.title, ignoreCase = true)
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(136.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(Color(0xCC121722))
                        .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(18.dp))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AsyncImage(
                        model = item.coverUrl,
                        contentDescription = item.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .width(86.dp)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFF1E2636))
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = item.title,
                                color = Color.White,
                                fontFamily = SstFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 16.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = item.subtitle,
                                color = Color(0xFFB0BEC5),
                                fontFamily = SstFontFamily,
                                fontWeight = FontWeight.Light,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = item.fpsTarget,
                                color = Color(0xFF64B5F6),
                                fontFamily = SstFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 11.sp
                            )
                        }

                        Button(
                            onClick = {
                                if (!alreadyAdded) {
                                    audio.play("deck_ui_default_activation.wav")
                                    onAddCatalogGame(
                                        GameEntry(
                                            id = item.id,
                                            title = item.title,
                                            subtitle = item.subtitle,
                                            coverUrl = item.coverUrl,
                                            heroUrl = item.heroUrl,
                                            exePath = item.defaultExeHint,
                                            storyPercent = 0,
                                            currentChapter = "Готово к запуску",
                                            playTimeHours = "0 ч",
                                            trophiesUnlocked = 0,
                                            trophiesTotal = 52
                                        )
                                    )
                                } else {
                                    audio.play("deck_ui_bumper_end_02.wav")
                                }
                            },
                            enabled = !alreadyAdded,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (alreadyAdded) Color(0x334CAF50) else Color.White,
                                contentColor = if (alreadyAdded) Color(0xFF81C784) else Color.Black,
                                disabledContainerColor = Color(0x334CAF50),
                                disabledContentColor = Color(0xFF81C784)
                            ),
                            shape = RoundedCornerShape(50),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                            modifier = Modifier.height(32.dp)
                        ) {
                            Icon(
                                imageVector = if (alreadyAdded) Icons.Rounded.Check else Icons.Rounded.Add,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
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
    }
}

@Composable
fun CommunityForumTab(
    audio: Ps5AudioEngine,
    modifier: Modifier = Modifier
) {
    val posts = remember {
        listOf(
            Triple(
                "Arthur_Morgan_KZ • Poco X7 Pro (8/256)",
                "Профиль PS5 Quality Lite для RDR2 (720p + FSR 2.0 Quality)",
                "Текстуры Ultra, тени и свет Medium, ограничение 30 FPS в system.xml + DXVK-Sarek. В Валентайне держит ровные 30 кадров без троттлинга."
            ),
            Triple(
                "HodexDevelopment • Архитектор DeckCore",
                "Этап 1: Нативное ядро Box64 + Wine + DXVK-Sarek",
                "Режим Zero-RAM выгружает оболочку PS5 при старте игры, оставляя максимум свободной памяти из 8 ГБ под RDR2 и GTA V."
            ),
            Triple(
                "MaliRunner_8400 • Dimensity 8400 Ultra",
                "Совет по стабильности Vulkan на Mali-G720",
                "Используйте только Vulkan API в настройках RDR2 (-vulkan -ignorepipelinecache) — DirectX 12 на Mali даёт сильные просадки."
            )
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 36.dp, vertical = 12.dp)
    ) {
        Text(
            text = "Сообщество DeckCore",
            color = Color.White,
            fontFamily = SstFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 26.sp
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Проверенные пресеты, новости сборки и советы владельцев Mali-G720",
            color = Color(0xFFB0BEC5),
            fontFamily = SstFontFamily,
            fontWeight = FontWeight.Light,
            fontSize = 14.sp
        )
        Spacer(modifier = Modifier.height(16.dp))

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 84.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(posts) { post ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xCC121722))
                        .border(1.dp, Color(0x2BFFFFFF), RoundedCornerShape(16.dp))
                        .clickable { audio.play("deck_ui_navigation.wav") }
                        .padding(16.dp)
                ) {
                    Text(
                        text = post.first,
                        color = Color(0xFF64B5F6),
                        fontFamily = SstFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = post.second,
                        color = Color.White,
                        fontFamily = SstFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 16.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = post.third,
                        color = Color(0xFFD0D7DE),
                        fontFamily = SstFontFamily,
                        fontWeight = FontWeight.Light,
                        fontSize = 13.sp,
                        lineHeight = 18.sp
                    )
                }
            }
        }
    }
}

@Composable
fun IntegrityCheckModal(
    gameTitle: String,
    report: GameIntegrityValidator.ValidationReport,
    audio: Ps5AudioEngine,
    onDismiss: () -> Unit
) {
    val itemsList: List<GameIntegrityValidator.ValidationItem> = report.items
    val allValid = itemsList.isNotEmpty() && itemsList.all { it.isValid }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xD905080F))
            .clickable {
                audio.play("deck_ui_out_of_game_detail.wav")
                onDismiss()
            }
            .padding(horizontal = 48.dp, vertical = 28.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.86f)
                .fillMaxHeight(0.88f)
                .clip(RoundedCornerShape(22.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF151C2B), Color(0xFF0C101A))
                    )
                )
                .border(1.dp, Color(0x44FFFFFF), RoundedCornerShape(22.dp))
                .clickable(enabled = false) {}
                .padding(22.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.VerifiedUser,
                        contentDescription = null,
                        tint = if (allValid) Color(0xFF66BB6A) else Color(0xFFFFB74D),
                        modifier = Modifier.size(26.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Проверка целостности: $gameTitle",
                            color = Color.White,
                            fontFamily = SstFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 18.sp
                        )
                        Text(
                            text = report.summary,
                            color = if (allValid) Color(0xFF81C784) else Color(0xFFFFCC80),
                            fontFamily = SstFontFamily,
                            fontWeight = FontWeight.Light,
                            fontSize = 12.sp
                        )
                    }
                }

                IconButton(
                    onClick = {
                        audio.play("deck_ui_out_of_game_detail.wav")
                        onDismiss()
                    },
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color(0x26FFFFFF))
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Закрыть",
                        tint = Color.White
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(itemsList) { checkItem: GameIntegrityValidator.ValidationItem ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0x1AFFFFFF))
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = checkItem.fileName,
                                color = Color.White,
                                fontFamily = SstFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 14.sp
                            )
                            Text(
                                text = checkItem.detail,
                                color = Color(0xFFB0BEC5),
                                fontFamily = SstFontFamily,
                                fontWeight = FontWeight.Light,
                                fontSize = 12.sp
                            )
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = if (checkItem.isValid) "[OK]" else "[ВНИМАНИЕ]",
                            color = if (checkItem.isValid) Color(0xFF66BB6A) else Color(0xFFFFB74D),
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
    initialTab: Int,
    audio: Ps5AudioEngine,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var activeSection by remember { mutableIntStateOf(initialTab) }
    val prefs = remember { context.getSharedPreferences("deckcore_prefs", Context.MODE_PRIVATE) }
    var steamUser by remember {
        mutableStateOf(prefs.getString("steam_nickname", "DeckCore Player") ?: "DeckCore Player")
    }

    val specsLines = remember {
        listOf(
            "Устройство: Xiaomi Poco X7 Pro",
            "Процессор: MediaTek Dimensity 8400 Ultra (8x Cortex-A725)",
            "Графика: ARM Mali-G720 MC7 (Vulkan 1.3 + DXVK-Sarek)",
            "Пресет RDR2: PS5 Quality Lite (720p, FSR 2.0 Quality, 30 FPS)"
        ).joinToString("
")
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xDE05080F))
            .clickable {
                audio.play("deck_ui_out_of_game_detail.wav")
                onDismiss()
            }
            .padding(horizontal = 48.dp, vertical = 26.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.88f)
                .fillMaxHeight(0.88f)
                .clip(RoundedCornerShape(22.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xFF171F30), Color(0xFF0C101A))
                    )
                )
                .border(1.dp, Color(0x44FFFFFF), RoundedCornerShape(22.dp))
                .clickable(enabled = false) {}
                .padding(22.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    val tabs = listOf(
                        Triple(0, "Призы", Icons.Rounded.EmojiEvents),
                        Triple(1, "Настройки ядра", Icons.Rounded.Settings),
                        Triple(2, "Профиль Steam", Icons.Rounded.Person)
                    )
                    tabs.forEach { (idx, label, icon) ->
                        val selected = activeSection == idx
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .background(if (selected) Color.White else Color(0x22FFFFFF))
                                .clickable {
                                    audio.play("deck_ui_tab_change.wav")
                                    activeSection = idx
                                }
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = if (selected) Color.Black else Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = label,
                                color = if (selected) Color.Black else Color.White,
                                fontFamily = SstFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 13.sp
                            )
                        }
                    }
                }

                IconButton(
                    onClick = {
                        audio.play("deck_ui_out_of_game_detail.wav")
                        onDismiss()
                    },
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color(0x26FFFFFF))
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Закрыть",
                        tint = Color.White
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            when (activeSection) {
                0 -> {
                    val title = selectedGame?.title ?: "Red Dead Redemption 2"
                    val unlocked = selectedGame?.trophiesUnlocked ?: 0
                    val total = selectedGame?.trophiesTotal ?: 52

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0x1CFFFFFF))
                            .padding(18.dp)
                    ) {
                        Text(
                            text = "Призы • $title",
                            color = Color.White,
                            fontFamily = SstFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 18.sp
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Открыто $unlocked из $total призов (синхронизация со Steam Achievements)",
                            color = Color(0xFFB0BEC5),
                            fontFamily = SstFontFamily,
                            fontWeight = FontWeight.Light,
                            fontSize = 13.sp
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Text(
                            text = "Достижения разблокируются автоматически во время прохождения сюжетных миссий в эмуляторе DeckCore.",
                            color = Color(0xFF90CAF9),
                            fontFamily = SstFontFamily,
                            fontWeight = FontWeight.Light,
                            fontSize = 13.sp
                        )
                    }
                }

                1 -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0x1CFFFFFF))
                            .padding(18.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                imageVector = Icons.Rounded.Memory,
                                contentDescription = null,
                                tint = Color(0xFF64B5F6),
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "Аппаратный профиль DeckCore Engine",
                                color = Color.White,
                                fontFamily = SstFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 17.sp
                            )
                        }
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = specsLines,
                            color = Color(0xFFD0D7DE),
                            fontFamily = SstFontFamily,
                            fontWeight = FontWeight.Light,
                            fontSize = 13.sp,
                            lineHeight = 20.sp
                        )
                    }
                }

                else -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(Color(0x1CFFFFFF))
                            .padding(18.dp)
                    ) {
                        Text(
                            text = "Аккаунт: $steamUser",
                            color = Color.White,
                            fontFamily = SstFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 18.sp
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Войдите через официальный Steam OpenID для синхронизации аватара и списка достижений.",
                            color = Color(0xFFB0BEC5),
                            fontFamily = SstFontFamily,
                            fontWeight = FontWeight.Light,
                            fontSize = 13.sp
                        )
                        Spacer(modifier = Modifier.height(14.dp))
                        Button(
                            onClick = {
                                audio.play("deck_ui_default_activation.wav")
                                val openIdUrl = "https://steamcommunity.com/openid/login" +
                                    "?openid.ns=http://specs.openid.net/auth/2.0" +
                                    "&openid.mode=checkid_setup" +
                                    "&openid.return_to=https://steamcommunity.com" +
                                    "&openid.realm=https://steamcommunity.com" +
                                    "&openid.identity=http://specs.openid.net/auth/2.0/identifier_select" +
                                    "&openid.claimed_id=http://specs.openid.net/auth/2.0/identifier_select"
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(openIdUrl)))
                                }
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color.White,
                                contentColor = Color.Black
                            ),
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = "Войти через Steam OpenID",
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
