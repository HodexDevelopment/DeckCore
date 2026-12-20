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
import coil.request.ImageRequest

data class CatalogOffer(
    val id: String,
    val title: String,
    val subtitle: String,
    val genre: String,
    val rating: String,
    val sizeInfo: String,
    val coverUrl: String,
    val heroUrl: String,
    val defaultExePath: String
)

private val CATALOG_OFFERS = listOf(
    CatalogOffer(
        id = "rdr2_steam_1174180",
        title = "Red Dead Redemption 2",
        subtitle = "Rockstar Games • PS5 Quality Lite Ready",
        genre = "Action / Open World",
        rating = "97% • Ultra",
        sizeInfo = "119.4 GB",
        coverUrl = "https://cdn.cloudflare.steamstatic.com/steam/apps/1174180/library_600x900.jpg",
        heroUrl = "https://cdn.cloudflare.steamstatic.com/steam/apps/1174180/library_hero.jpg",
        defaultExePath = "/storage/emulated/0/Games/RDR2/RDR2.exe"
    ),
    CatalogOffer(
        id = "gtav_steam_271590",
        title = "Grand Theft Auto V",
        subtitle = "Rockstar North • Vulkan DXVK-Sarek",
        genre = "Action / Sandbox",
        rating = "96% • 60 FPS",
        sizeInfo = "110.2 GB",
        coverUrl = "https://cdn.cloudflare.steamstatic.com/steam/apps/271590/library_600x900.jpg",
        heroUrl = "https://cdn.cloudflare.steamstatic.com/steam/apps/271590/library_hero.jpg",
        defaultExePath = "/storage/emulated/0/Games/GTAV/PlayGTAV.exe"
    ),
    CatalogOffer(
        id = "cuphead_steam_268910",
        title = "Cuphead",
        subtitle = "Studio MDHR • 60 FPS Locked",
        genre = "Run & Gun / Indie",
        rating = "98% • 60 FPS",
        sizeInfo = "4.1 GB",
        coverUrl = "https://cdn.cloudflare.steamstatic.com/steam/apps/268910/header.jpg",
        heroUrl = "https://cdn.cloudflare.steamstatic.com/steam/apps/268910/library_hero.jpg",
        defaultExePath = "/storage/emulated/0/Games/Cuphead/Cuphead.exe"
    ),
    CatalogOffer(
        id = "witcher3_steam_292030",
        title = "The Witcher 3: Wild Hunt",
        subtitle = "CD PROJEKT RED • DX11 Vortek",
        genre = "RPG / Open World",
        rating = "97% • 30 FPS",
        sizeInfo = "56.8 GB",
        coverUrl = "https://cdn.cloudflare.steamstatic.com/steam/apps/292030/library_600x900.jpg",
        heroUrl = "https://cdn.cloudflare.steamstatic.com/steam/apps/292030/library_hero.jpg",
        defaultExePath = "/storage/emulated/0/Games/Witcher3/bin/x64/witcher3.exe"
    )
)

@Composable
fun LiveSteamCatalogTab(
    existingGames: List<GameEntry>,
    audio: Ps5AudioEngine,
    onAddCatalogGame: (GameEntry) -> Unit
) {
    val context = LocalContext.current
    var selectedGenre by remember { mutableStateOf("Все") }
    val genres = listOf("Все", "Action / Open World", "Run & Gun / Indie", "RPG / Open World")

    val filtered = remember(selectedGenre) {
        if (selectedGenre == "Все") CATALOG_OFFERS
        else CATALOG_OFFERS.filter { it.genre == selectedGenre }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 28.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column {
                Text(
                    text = "Каталог DeckCore Store",
                    fontFamily = SstFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 22.sp,
                    color = Color.White
                )
                Text(
                    text = "Проверенные профили под Dimensity 8400 Ultra • Mali-G720",
                    fontFamily = SstFontFamily,
                    fontWeight = FontWeight.Light,
                    fontSize = 12.sp,
                    color = Color(0xFFA8B5C8)
                )
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                genres.forEach { genre ->
                    val active = genre == selectedGenre
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (active) Color.White else Color(0x331B263B),
                        border = BorderStroke(1.dp, if (active) Color.White else Color(0x44FFFFFF)),
                        modifier = Modifier.clickable {
                            audio.play("deck_ui_tab_transition_01.wav")
                            selectedGenre = genre
                        }
                    ) {
                        Text(
                            text = genre,
                            fontFamily = SstFontFamily,
                            fontWeight = if (active) FontWeight.Medium else FontWeight.Light,
                            fontSize = 11.sp,
                            color = if (active) Color(0xFF0A111F) else Color.White,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(filtered) { offer ->
                val alreadyInLibrary = existingGames.any {
                    it.id == offer.id || it.title.equals(offer.title, ignoreCase = true)
                }

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xCC0D1626),
                    border = BorderStroke(1.dp, Color(0x33FFFFFF)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        AsyncImage(
                            model = ImageRequest.Builder(context)
                                .data(offer.coverUrl)
                                .crossfade(true)
                                .build(),
                            contentDescription = offer.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .size(width = 74.dp, height = 104.dp)
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color(0xFF1A253A))
                        )

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = offer.title,
                                fontFamily = SstFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 15.sp,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = offer.subtitle,
                                fontFamily = SstFontFamily,
                                fontWeight = FontWeight.Light,
                                fontSize = 11.sp,
                                color = Color(0xFF9FB0C7),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "${offer.rating}  •  ${offer.sizeInfo}",
                                fontFamily = SstFontFamily,
                                fontWeight = FontWeight.Light,
                                fontSize = 11.sp,
                                color = Color(0xFF6EC1FF)
                            )
                            Spacer(modifier = Modifier.height(8.dp))

                            Button(
                                onClick = {
                                    if (!alreadyInLibrary) {
                                        audio.play("deck_ui_toast.wav")
                                        val entry = GameEntry(
                                            id = offer.id,
                                            title = offer.title,
                                            subtitle = offer.subtitle,
                                            coverUrl = offer.coverUrl,
                                            heroUrl = offer.heroUrl,
                                            exePath = offer.defaultExePath,
                                            storyPercent = 0,
                                            currentChapter = "Пролог • Готов к запуску",
                                            playTimeHours = 0.0f,
                                            trophiesUnlocked = 0,
                                            trophiesTotal = 52,
                                            trophies = emptyList()
                                        )
                                        onAddCatalogGame(entry)
                                    }
                                },
                                enabled = !alreadyInLibrary,
                                shape = RoundedCornerShape(50),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (alreadyInLibrary) Color(0x33FFFFFF) else Color.White,
                                    contentColor = Color(0xFF0A111F),
                                    disabledContainerColor = Color(0x26FFFFFF),
                                    disabledContentColor = Color(0xFFAAB8CC)
                                ),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                                modifier = Modifier.height(30.dp)
                            ) {
                                Text(
                                    text = if (alreadyInLibrary) "В библиотеке" else "Добавить в библиотеку",
                                    fontFamily = SstFontFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 11.sp,
                                    color = if (alreadyInLibrary) Color(0xFFAAB8CC) else Color(0xFF0A111F)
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
fun CommunityForumTab(audio: Ps5AudioEngine) {
    val posts = remember {
        listOf(
            Triple(
                "HodexDevelopment • Poco X7 Pro (8/256)",
                "Профиль PS5 Quality Lite для RDR2: текстуры High, тени Medium, FSR 2.0 Quality и лимит 30 FPS — держит ≤39°C без троттлинга.",
                "Vulkan / Vortek • 30 FPS"
            ),
            Triple(
                "Artem_MaliG720 • Dimensity 8400 Ultra",
                "Проверил RPF8 архивы RDR2 (72.5 ГБ) через встроенный валидатор DeckCore — все 11 пакетов подтверждены по SHA-256.",
                "RPF8 Verified • 0 ошибок"
            ),
            Triple(
                "Kira_PS5UI • DualSense Wireless",
                "Переход с плитки игры через 2.4 сек чистого арта и выгрузку интерфейса Zero-RAM экономит почти 420 МБ ОЗУ перед стартом.",
                "Zero-RAM Mode • Active"
            )
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 28.dp, vertical = 8.dp)
    ) {
        Text(
            text = "Сообщество DeckCore",
            fontFamily = SstFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 22.sp,
            color = Color.White
        )
        Text(
            text = "Проверенные пресеты, отчёты совместимости и конфигурации игроков",
            fontFamily = SstFontFamily,
            fontWeight = FontWeight.Light,
            fontSize = 12.sp,
            color = Color(0xFFA8B5C8)
        )
        Spacer(modifier = Modifier.height(12.dp))

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(posts) { (author, body, badge) ->
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0xCC0D1626),
                    border = BorderStroke(1.dp, Color(0x33FFFFFF)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { audio.play("deck_ui_navigation.wav") }
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = author,
                                fontFamily = SstFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 13.sp,
                                color = Color.White
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color(0x334DA6FF),
                                border = BorderStroke(1.dp, Color(0x664DA6FF))
                            ) {
                                Text(
                                    text = badge,
                                    fontFamily = SstFontFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 10.sp,
                                    color = Color(0xFF8CC8FF),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = body,
                            fontFamily = SstFontFamily,
                            fontWeight = FontWeight.Light,
                            fontSize = 12.sp,
                            color = Color(0xFFD4DFEE)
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
    report: GameIntegrityValidator.ValidationReport?,
    audio: Ps5AudioEngine,
    onClose: () -> Unit
) {
    val items = report?.items ?: emptyList()
    val allOk = items.isNotEmpty() && items.all { it.isValid }

    Dialog(onDismissRequest = onClose) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color(0xF20B1322),
            border = BorderStroke(1.dp, Color(0x44FFFFFF)),
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 420.dp)
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(
                    text = "Проверка целостности: $gameTitle",
                    fontFamily = SstFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 17.sp,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (allOk) "Все ключевые архивы подтверждены • Готово к запуску"
                    else (report?.summary ?: "Проверка структуры файлов игры..."),
                    fontFamily = SstFontFamily,
                    fontWeight = FontWeight.Light,
                    fontSize = 12.sp,
                    color = if (allOk) Color(0xFF69F0AE) else Color(0xFFA8B5C8)
                )
                Spacer(modifier = Modifier.height(12.dp))

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f, fill = false)
                ) {
                    items(items) { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(8.dp))
                                .background(Color(0x22FFFFFF))
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = item.fileName,
                                    fontFamily = SstFontFamily,
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 12.sp,
                                    color = Color.White
                                )
                                Text(
                                    text = item.detail,
                                    fontFamily = SstFontFamily,
                                    fontWeight = FontWeight.Light,
                                    fontSize = 11.sp,
                                    color = Color(0xFF9FB0C7)
                                )
                            }
                            Text(
                                text = if (item.isValid) "[OK]" else "[CHECK]",
                                fontFamily = SstFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 11.sp,
                                color = if (item.isValid) Color(0xFF69F0AE) else Color(0xFFFFD54F)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Button(
                        onClick = {
                            audio.play("deck_ui_modal_hide.wav")
                            onClose()
                        },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = Color(0xFF0A111F)
                        )
                    ) {
                        Text(
                            text = "Закрыть",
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
    val prefs = remember { context.getSharedPreferences("deckcore_profile", Context.MODE_PRIVATE) }
    var steamUser by remember { mutableStateOf(prefs.getString("steam_nick", "") ?: "") }
    var qualityPreset by remember { mutableStateOf(prefs.getString("quality_preset", "PS5 Quality Lite (30 FPS / ≤39°C)") ?: "PS5 Quality Lite (30 FPS / ≤39°C)") }

    Dialog(onDismissRequest = onClose) {
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color(0xF20B1322),
            border = BorderStroke(1.dp, Color(0x44FFFFFF)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp)) {
                Text(
                    text = "Профиль, призы и настройки ядра",
                    fontFamily = SstFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 18.sp,
                    color = Color.White
                )
                Spacer(modifier = Modifier.height(10.dp))

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0x22FFFFFF),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = if (steamUser.isNotBlank()) "Аккаунт Steam: $steamUser" else "Аккаунт Steam: не привязан",
                            fontFamily = SstFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 13.sp,
                            color = Color.White
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Button(
                            onClick = {
                                audio.play("deck_ui_toast.wav")
                                val openIdUrl = "https://steamcommunity.com/openid/login?openid.ns=http://specs.openid.net/auth/2.0&openid.mode=checkid_setup&openid.return_to=https://deckcore.emu/auth&openid.realm=https://deckcore.emu&openid.identity=http://specs.openid.net/auth/2.0/identifier_select&openid.claimed_id=http://specs.openid.net/auth/2.0/identifier_select"
                                runCatching {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(openIdUrl)))
                                }
                            },
                            shape = RoundedCornerShape(50),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = Color(0xFF1B74E4),
                                contentColor = Color.White
                            ),
                            modifier = Modifier.height(32.dp)
                        ) {
                            Text(
                                text = "Войти через Steam OpenID",
                                fontFamily = SstFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 11.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = Color(0x22FFFFFF),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "Профиль графики: $qualityPreset",
                            fontFamily = SstFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 13.sp,
                            color = Color(0xFF69F0AE)
                        )
                        Text(
                            text = "Текстуры High • Освещение/Тени Medium • FSR 2.0 Quality • Zero-RAM",
                            fontFamily = SstFontFamily,
                            fontWeight = FontWeight.Light,
                            fontSize = 11.sp,
                            color = Color(0xFFA8B5C8)
                        )
                        if (selectedGame != null) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Призы (${selectedGame.title}): ${selectedGame.trophiesUnlocked}/${selectedGame.trophiesTotal} • Прогресс ${selectedGame.storyPercent}%",
                                fontFamily = SstFontFamily,
                                fontWeight = FontWeight.Light,
                                fontSize = 11.sp,
                                color = Color(0xFFFFD54F)
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Button(
                        onClick = {
                            audio.play("deck_ui_modal_hide.wav")
                            onClose()
                        },
                        shape = RoundedCornerShape(50),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = Color(0xFF0A111F)
                        )
                    ) {
                        Text(
                            text = "Готово",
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
