package com.deckcore.emu

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage

private data class CatalogItem(
    val id: String,
    val title: String,
    val genre: String,
    val coverUrl: String,
    val fallbackUrl: String,
    val heroUrl: String,
    val defaultExe: String
)

@Composable
fun LiveSteamCatalogTab(
    existingGames: List<GameEntry>,
    onAddCatalogGame: (GameEntry) -> Unit,
    audio: Ps5AudioEngine
) {
    val catalog = remember {
        listOf(
            CatalogItem(
                id = "rdr2_1174180",
                title = "Red Dead Redemption 2",
                genre = "Экшен • Открытый мир • PS5 Quality Lite",
                coverUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/1174180/library_600x900.jpg",
                fallbackUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/1174180/header.jpg",
                heroUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/1174180/library_hero.jpg",
                defaultExe = "/storage/emulated/0/Games/RDR2/RDR2.exe"
            ),
            CatalogItem(
                id = "gtav_271590",
                title = "Grand Theft Auto V",
                genre = "Экшен • Rockstar Games",
                coverUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/271590/library_600x900.jpg",
                fallbackUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/271590/header.jpg",
                heroUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/271590/library_hero.jpg",
                defaultExe = "/storage/emulated/0/Games/GTAV/GTA5.exe"
            ),
            CatalogItem(
                id = "cuphead_268910",
                title = "Cuphead",
                genre = "Платформер • Studio MDHR",
                coverUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/268910/header.jpg",
                fallbackUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/268910/capsule_616x353.jpg",
                heroUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/268910/library_hero.jpg",
                defaultExe = "/storage/emulated/0/Games/Cuphead/Cuphead.exe"
            ),
            CatalogItem(
                id = "witcher3_292030",
                title = "The Witcher 3: Wild Hunt",
                genre = "RPG • CD PROJEKT RED",
                coverUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/292030/library_600x900.jpg",
                fallbackUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/292030/header.jpg",
                heroUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/292030/library_hero.jpg",
                defaultExe = "/storage/emulated/0/Games/Witcher3/bin/x64/witcher3.exe"
            )
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 36.dp, vertical = 16.dp)
    ) {
        Text(
            text = "Каталог PlayStation / Steam • Проверенные профили Mali-G720",
            fontFamily = SstFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 20.sp,
            color = Color.White
        )
        Spacer(modifier = Modifier.height(14.dp))
        LazyVerticalGrid(
            columns = GridCells.Fixed(4),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(catalog) { item ->
                val alreadyAdded = existingGames.any {
                    it.id == item.id || it.title.equals(item.title, ignoreCase = true)
                }
                var imageUrl by remember(item.id) { mutableStateOf(item.coverUrl) }

                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color(0xCC121722))
                        .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(14.dp))
                        .padding(10.dp)
                ) {
                    AsyncImage(
                        model = imageUrl,
                        contentDescription = item.title,
                        contentScale = ContentScale.Crop,
                        onError = {
                            if (imageUrl != item.fallbackUrl) {
                                imageUrl = item.fallbackUrl
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(130.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF1C2333))
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = item.title,
                        fontFamily = SstFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 14.sp,
                        color = Color.White,
                        maxLines = 1
                    )
                    Text(
                        text = item.genre,
                        fontFamily = SstFontFamily,
                        fontWeight = FontWeight.Light,
                        fontSize = 11.sp,
                        color = Color(0xFFB0BAC9),
                        maxLines = 1
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(
                        onClick = {
                            if (!alreadyAdded) {
                                audio.play("deck_ui_default_activation")
                                onAddCatalogGame(
                                    GameEntry(
                                        id = item.id,
                                        title = item.title,
                                        subtitle = item.genre,
                                        coverUrl = imageUrl,
                                        heroUrl = item.heroUrl,
                                        exePath = item.defaultExe,
                                        storyPercent = 0,
                                        currentChapter = "Пролог",
                                        playTimeHours = "0 ч",
                                        trophiesUnlocked = 0,
                                        trophiesTotal = 52,
                                        trophies = emptyList()
                                    )
                                )
                            }
                        },
                        enabled = !alreadyAdded,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (alreadyAdded) Color(0xFF263042) else Color.White,
                            contentColor = if (alreadyAdded) Color(0xFF8E9BB0) else Color.Black
                        ),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(34.dp)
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
}

@Composable
fun CommunityForumTab(audio: Ps5AudioEngine) {
    val posts = remember {
        listOf(
            Triple(
                "Hodex • Poco X7 Pro (Dimensity 8400 Ultra)",
                "Red Dead Redemption 2 • Профиль PS5 Quality Lite",
                "Текстуры High, тени и объёмный свет Medium, FSR 2.0 Quality + лимит 30 FPS. Стабильная линия кадров и температура 38.5°C."
            ),
            Triple(
                "MaliVortek_Dev • Mali-G720 MC7",
                "Калибровка Box64 Dynarec для RAGE Engine",
                "BOX64_DYNAREC_BIGBLOCK=1 и SAFEFLAGS=1 убирают статтеры при въезде в Валентайн и Сен-Дени."
            ),
            Triple(
                "ArthurMorgan_PS5 • Сообщество DeckCore",
                "Совет по экономии батареи на 4 часа в дороге",
                "Включайте режим Zero-RAM перед запуском и 60 Гц экрана в системе — экономит до 18% заряда аккумулятора."
            )
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 36.dp, vertical = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(posts) { (author, title, body) ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xCC121722))
                    .border(1.dp, Color(0x2EFFFFFF), RoundedCornerShape(14.dp))
                    .clickable { audio.play("deck_ui_navigation") }
                    .padding(16.dp)
            ) {
                Text(
                    text = author,
                    fontFamily = SstFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 12.sp,
                    color = Color(0xFF64B5F6)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = title,
                    fontFamily = SstFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 16.sp,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = body,
                    fontFamily = SstFontFamily,
                    fontWeight = FontWeight.Light,
                    fontSize = 13.sp,
                    color = Color(0xFFD0D7E2)
                )
            }
        }
    }
}

@Composable
fun IntegrityCheckModal(
    gameTitle: String,
    report: GameIntegrityValidator.ValidationReport?,
    onClose: () -> Unit,
    audio: Ps5AudioEngine
) {
    val items = report?.items ?: emptyList()
    val allOk = items.isNotEmpty() && items.all { it.isValid }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xCC060910))
            .clickable {
                audio.play("deck_ui_hide_modal")
                onClose()
            },
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .width(620.dp)
                .heightIn(max = 420.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xF2121824))
                .border(1.dp, Color(0x44FFFFFF), RoundedCornerShape(18.dp))
                .clickable(enabled = false) {}
                .padding(22.dp)
        ) {
            Text(
                text = "Проверка целостности: $gameTitle",
                fontFamily = SstFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 19.sp,
                color = Color.White
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (allOk) "Статус: Все архивы RPF8 и исполняемые файлы в норме" else "Результат сканирования директории игры",
                fontFamily = SstFontFamily,
                fontWeight = FontWeight.Light,
                fontSize = 13.sp,
                color = if (allOk) Color(0xFF69F0AE) else Color(0xFFFFD54F)
            )
            Spacer(modifier = Modifier.height(12.dp))
            LazyColumn(
                modifier = Modifier.weight(1f, fill = false),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(items) { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0x22FFFFFF))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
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
                                color = Color(0xFFB0BAC9)
                            )
                        }
                        Text(
                            text = if (item.isValid) "[OK]" else "[!]",
                            fontFamily = SstFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = if (item.isValid) Color(0xFF69F0AE) else Color(0xFFFF5252)
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            Button(
                onClick = {
                    audio.play("deck_ui_hide_modal")
                    onClose()
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.align(Alignment.End)
            ) {
                Text("Закрыть", fontFamily = SstFontFamily, fontWeight = FontWeight.Medium)
            }
        }
    }
}

@Composable
fun TrophiesAndSettingsModal(
    selectedGame: GameEntry?,
    onClose: () -> Unit,
    audio: Ps5AudioEngine
) {
    val context = LocalContext.current
    var steamNick by remember { mutableStateOf(DeckCoreStorage.loadSteamUser(context) ?: "Не привязан") }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xCC060910))
            .clickable {
                audio.play("deck_ui_hide_modal")
                onClose()
            },
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .width(560.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(Color(0xF2121824))
                .border(1.dp, Color(0x44FFFFFF), RoundedCornerShape(18.dp))
                .clickable(enabled = false) {}
                .padding(22.dp)
        ) {
            Text(
                text = "Призы и настройки DeckCore PS5",
                fontFamily = SstFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 19.sp,
                color = Color.White
            )
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Игра: ${selectedGame?.title ?: "Система PS5"} • Прогресс призов: ${selectedGame?.trophiesUnlocked ?: 0}/${selectedGame?.trophiesTotal ?: 52}",
                fontFamily = SstFontFamily,
                fontWeight = FontWeight.Light,
                fontSize = 13.sp,
                color = Color(0xFFD0D7E2)
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Графический пресет: PS5 Quality Lite (Текстуры High, Свет/Тени Medium, FSR 2.0 Quality, 30 FPS ≤39°C)",
                fontFamily = SstFontFamily,
                fontWeight = FontWeight.Light,
                fontSize = 13.sp,
                color = Color(0xFF69F0AE)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Аккаунт Steam: $steamNick",
                    fontFamily = SstFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.sp,
                    color = Color.White
                )
                Button(
                    onClick = {
                        audio.play("deck_ui_toast")
                        DeckCoreStorage.saveSteamUser(context, "Steam_Player_PS5")
                        steamNick = "Steam_Player_PS5"
                        SmartGameResolver.launchSteamOpenId(context)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1B2838), contentColor = Color.White),
                    shape = RoundedCornerShape(18.dp)
                ) {
                    Text("Войти через Steam", fontFamily = SstFontFamily, fontSize = 12.sp)
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            Button(
                onClick = {
                    audio.play("deck_ui_hide_modal")
                    onClose()
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.align(Alignment.End)
            ) {
                Text("Готово", fontFamily = SstFontFamily, fontWeight = FontWeight.Medium)
            }
        }
    }
}
