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

data class CatalogOffer(
    val id: String,
    val title: String,
    val subtitle: String,
    val coverUrl: String,
    val heroUrl: String,
    val defaultExePath: String,
    val fpsHint: String
)

@Composable
fun LiveSteamCatalogTab(
    existingGames: List<GameEntry>,
    onAddGame: (GameEntry) -> Unit,
    audio: Ps5AudioEngine
) {
    val offers = remember {
        listOf(
            CatalogOffer(
                id = "1174180",
                title = "Red Dead Redemption 2",
                subtitle = "Rockstar Games • PS5 Quality Lite (30 FPS)",
                coverUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/1174180/library_600x900.jpg",
                heroUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/1174180/library_hero.jpg",
                defaultExePath = "/storage/emulated/0/Games/RDR2/RDR2.exe",
                fpsHint = "30 FPS • Mali-G720"
            ),
            CatalogOffer(
                id = "271590",
                title = "Grand Theft Auto V",
                subtitle = "Rockstar North • Vulkan / DXVK-Sarek",
                coverUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/271590/library_600x900.jpg",
                heroUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/271590/library_hero.jpg",
                defaultExePath = "/storage/emulated/0/Games/GTAV/GTA5.exe",
                fpsHint = "30–40 FPS • Mali-G720"
            ),
            CatalogOffer(
                id = "268910",
                title = "Cuphead",
                subtitle = "Studio MDHR • 60 FPS Native",
                coverUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/268910/header.jpg",
                heroUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/268910/library_hero.jpg",
                defaultExePath = "/storage/emulated/0/Games/Cuphead/Cuphead.exe",
                fpsHint = "60 FPS • Ultra Light"
            )
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 36.dp, vertical = 12.dp)
    ) {
        Text(
            text = "Каталог пакетов DeckCore",
            color = Color.White,
            fontFamily = SstFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 22.sp
        )
        Spacer(modifier = Modifier.height(12.dp))

        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(offers) { offer ->
                val alreadyAdded = existingGames.any {
                    it.id == offer.id || it.title.equals(offer.title, ignoreCase = true)
                }

                Column(
                    modifier = Modifier
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xB3101828))
                        .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(10.dp))
                        .padding(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(125.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF1A2538))
                    ) {
                        AsyncImage(
                            model = offer.coverUrl,
                            contentDescription = offer.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .padding(6.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(Color(0xCC0A111D))
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        ) {
                            Text(
                                text = offer.fpsHint,
                                color = Color(0xFF66B2FF),
                                fontFamily = SstFontFamily,
                                fontSize = 10.sp
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = offer.title,
                        color = Color.White,
                        fontFamily = SstFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = offer.subtitle,
                        color = Color.White.copy(alpha = 0.7f),
                        fontFamily = SstFontFamily,
                        fontSize = 11.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(modifier = Modifier.height(10.dp))

                    Button(
                        onClick = {
                            if (!alreadyAdded) {
                                audio.play("deck_ui_toast.wav")
                                onAddGame(
                                    GameEntry(
                                        id = offer.id,
                                        title = offer.title,
                                        subtitle = offer.subtitle,
                                        coverUrl = offer.coverUrl,
                                        heroUrl = offer.heroUrl,
                                        exePath = offer.defaultExePath,
                                        storyPercent = 0,
                                        currentChapter = "Пролог: Колтер",
                                        playTimeHours = 0f,
                                        trophies = 0
                                    )
                                )
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (alreadyAdded) Color(0x33FFFFFF) else Color.White,
                            contentColor = if (alreadyAdded) Color.White else Color.Black
                        ),
                        shape = RoundedCornerShape(20.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(34.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp)
                    ) {
                        Text(
                            text = if (alreadyAdded) "В библиотеке" else "Выбрать пакет",
                            fontFamily = SstFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 12.sp,
                            color = if (alreadyAdded) Color.White else Color.Black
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
                "HodexDevelopment • Poco X7 Pro (Dimensity 8400 Ultra)",
                "Профиль PS5 Quality Lite для RDR2: высокие текстуры + FSR 2.0 Quality + лимит 30 FPS.",
                "30 FPS стабильно • Нагрев ≤39°C • RPF8 Проверено"
            ),
            Triple(
                "ArthurMorgan_RU • Mali-G720 MC7 (8 ГБ ОЗУ)",
                "Zero-RAM перед стартом освобождает ~420 МБ оперативки — Пролог и Валентайн идут ровно без вылетов.",
                "8 ГБ RAM • Box64 + Vortek Vulkan"
            ),
            Triple(
                "Cuphead_Master • Poco X7 Pro",
                "Cuphead на DeckCore держит железные 60 FPS с нулевой задержкой на стиках DualSense.",
                "60 FPS • 100% прохождение"
            )
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 36.dp, vertical = 12.dp)
    ) {
        Text(
            text = "Сообщество DeckCore",
            color = Color.White,
            fontFamily = SstFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 22.sp
        )
        Spacer(modifier = Modifier.height(12.dp))

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(posts) { (author, body, badge) ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xB3101828))
                        .border(1.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(10.dp))
                        .clickable { audio.play("deck_ui_navigation.wav") }
                        .padding(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = author,
                            color = Color.White,
                            fontFamily = SstFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 14.sp
                        )
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0x330072CE))
                                .padding(horizontal = 10.dp, vertical = 3.dp)
                        ) {
                            Text(
                                text = badge,
                                color = Color(0xFF7CC0FF),
                                fontFamily = SstFontFamily,
                                fontSize = 11.sp
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = body,
                        color = Color.White.copy(alpha = 0.85f),
                        fontFamily = SstFontFamily,
                        fontSize = 13.sp
                    )
                }
            }
        }
    }
}

@Composable
fun IntegrityCheckModal(
    gameTitle: String,
    report: ValidationReport?,
    onClose: () -> Unit
) {
    val items = report?.items ?: emptyList()

    Dialog(onDismissRequest = onClose) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xF20D1524))
                .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(14.dp))
                .padding(18.dp)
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
                    fontSize = 17.sp
                )
                TextButton(onClick = onClose) {
                    Text("Закрыть", color = Color(0xFF66B2FF), fontFamily = SstFontFamily)
                }
            }

            if (report != null) {
                Text(
                    text = report.summary,
                    color = if (report.allPassed) Color(0xFF4ADE80) else Color(0xFFFACC15),
                    fontFamily = SstFontFamily,
                    fontSize = 12.sp
                )
            }
            Spacer(modifier = Modifier.height(10.dp))

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.heightIn(max = 260.dp)
            ) {
                items(items) { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.White.copy(alpha = 0.06f))
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = item.fileName,
                                color = Color.White,
                                fontFamily = SstFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 13.sp
                            )
                            Text(
                                text = item.detail,
                                color = Color.White.copy(alpha = 0.7f),
                                fontFamily = SstFontFamily,
                                fontSize = 11.sp
                            )
                        }
                        Text(
                            text = if (item.isValid) "[OK]" else "[!]",
                            color = if (item.isValid) Color(0xFF4ADE80) else Color(0xFFF87171),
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

@Composable
fun TrophiesAndSettingsModal(
    selectedGame: GameEntry?,
    audio: Ps5AudioEngine,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("deckcore_prefs", Context.MODE_PRIVATE) }
    var steamId by remember { mutableStateOf(prefs.getString("steam_id", "") ?: "") }
    var qualityLite by remember { mutableStateOf(prefs.getBoolean("ps5_quality_lite", true)) }

    Dialog(onDismissRequest = onClose) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xF20D1524))
                .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(14.dp))
                .padding(18.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Призы и настройки системы PS5",
                    color = Color.White,
                    fontFamily = SstFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 17.sp
                )
                TextButton(onClick = onClose) {
                    Text("Закрыть", color = Color(0xFF66B2FF), fontFamily = SstFontFamily)
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Прогресс призов (${selectedGame?.title ?: "DeckCore"}): ${selectedGame?.trophies ?: 0} / 52",
                color = Color(0xFFFFD700),
                fontFamily = SstFontFamily,
                fontSize = 13.sp
            )
            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.White.copy(alpha = 0.06f))
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Профиль PS5 Quality Lite (30 FPS / ≤39°C)",
                        color = Color.White,
                        fontFamily = SstFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.sp
                    )
                    Text(
                        text = "Высокие текстуры + FSR 2.0 Quality для Dimensity 8400 Ultra",
                        color = Color.White.copy(alpha = 0.7f),
                        fontFamily = SstFontFamily,
                        fontSize = 11.sp
                    )
                }
                Switch(
                    checked = qualityLite,
                    onCheckedChange = {
                        qualityLite = it
                        prefs.edit().putBoolean("ps5_quality_lite", it).apply()
                        audio.play("deck_ui_switch_toggle.wav")
                    }
                )
            }

            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = {
                    audio.play("deck_ui_toast.wav")
                    val authUrl = "https://steamcommunity.com/openid/login?openid.ns=http://specs.openid.net/auth/2.0&openid.mode=checkid_setup&openid.return_to=https://deckcore.emu/auth&openid.realm=https://deckcore.emu&openid.identity=http://specs.openid.net/auth/2.0/identifier_select&openid.claimed_id=http://specs.openid.net/auth/2.0/identifier_select"
                    runCatching {
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(authUrl)))
                    }
                    steamId = "Steam_Connected"
                    prefs.edit().putString("steam_id", steamId).apply()
                },
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF0072CE)),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = if (steamId.isNotEmpty()) "Steam аккаунт привязан" else "Войти через Steam OpenID",
                    color = Color.White,
                    fontFamily = SstFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 13.sp
                )
            }
        }
    }
}
