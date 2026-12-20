package com.deckcore.emu

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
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
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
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
import coil.request.ImageRequest

@Composable
fun LiveSteamCatalogTab(
    existingGames: List<GameEntry>,
    audio: Ps5AudioEngine,
    onAddGame: (GameEntry) -> Unit
) {
    val context = LocalContext.current
    val catalog = remember {
        listOf(
            GameEntry(
                title = "Red Dead Redemption 2",
                subtitle = "Оптимизирован под PS5 Quality Lite • Vulkan",
                exePath = "/storage/emulated/0/Games/RDR2/RDR2.exe",
                coverUrl = "https://cdn.akamai.steamstatic.com/steam/apps/1174180/library_600x900.jpg",
                heroArtUrl = "https://cdn.akamai.steamstatic.com/steam/apps/1174180/library_hero.jpg",
                steamAppId = 1174180,
                trophiesUnlocked = 0,
                trophiesTotal = 51
            ),
            GameEntry(
                title = "Grand Theft Auto V",
                subtitle = "Проверенный профиль • 30–40 FPS",
                exePath = "/storage/emulated/0/Games/GTAV/GTA5.exe",
                coverUrl = "https://cdn.akamai.steamstatic.com/steam/apps/271590/library_600x900.jpg",
                heroArtUrl = "https://cdn.akamai.steamstatic.com/steam/apps/271590/library_hero.jpg",
                steamAppId = 271590,
                trophiesUnlocked = 0,
                trophiesTotal = 77
            ),
            GameEntry(
                title = "Cuphead",
                subtitle = "Платформер • Стабильные 60 FPS",
                exePath = "/storage/emulated/0/Games/Cuphead/Cuphead.exe",
                coverUrl = "https://cdn.akamai.steamstatic.com/steam/apps/268910/header.jpg",
                heroArtUrl = "https://cdn.akamai.steamstatic.com/steam/apps/268910/library_hero.jpg",
                steamAppId = 268910,
                trophiesUnlocked = 0,
                trophiesTotal = 42
            ),
            GameEntry(
                title = "The Witcher 3: Wild Hunt",
                subtitle = "DX11 / DXVK-Sarek • 30 FPS",
                exePath = "/storage/emulated/0/Games/Witcher3/bin/x64/witcher3.exe",
                coverUrl = "https://cdn.akamai.steamstatic.com/steam/apps/292030/library_600x900.jpg",
                heroArtUrl = "https://cdn.akamai.steamstatic.com/steam/apps/292030/library_hero.jpg",
                steamAppId = 292030,
                trophiesUnlocked = 0,
                trophiesTotal = 78
            )
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            text = "Каталог DeckCore • Проверенные профили для Mali-G720",
            color = Color.White,
            fontFamily = SstFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 18.sp,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(catalog) { item ->
                val alreadyInLibrary = existingGames.any {
                    it.title.equals(item.title, ignoreCase = true) ||
                        (item.steamAppId > 0 && it.steamAppId == item.steamAppId)
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(112.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xCC111827))
                        .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(8.dp))
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(item.coverUrl)
                            .crossfade(true)
                            .build(),
                        contentDescription = item.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .width(68.dp)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFF1F2937))
                    )

                    Spacer(modifier = Modifier.width(12.dp))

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
                                fontSize = 14.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = item.subtitle,
                                color = Color.White.copy(alpha = 0.68f),
                                fontFamily = SstFontFamily,
                                fontSize = 11.sp,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Button(
                            onClick = {
                                if (!alreadyInLibrary) {
                                    audio.play("deck_ui_toast.wav")
                                    onAddGame(item)
                                }
                            },
                            enabled = !alreadyInLibrary,
                            shape = RoundedCornerShape(20.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = if (alreadyInLibrary) Color(0xFF374151) else Color.White,
                                contentColor = if (alreadyInLibrary) Color.White.copy(alpha = 0.75f) else Color(0xFF0A0F1A),
                                disabledContainerColor = Color(0xFF374151),
                                disabledContentColor = Color.White.copy(alpha = 0.75f)
                            ),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 4.dp),
                            modifier = Modifier.height(30.dp)
                        ) {
                            Text(
                                text = if (alreadyInLibrary) "В библиотеке" else "Добавить пакет",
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
fun CommunityForumTab(audio: Ps5AudioEngine) {
    val posts = remember {
        listOf(
            Triple(
                "HodexDev • Poco X7 Pro (Dimensity 8400 Ultra / 8 ГБ)",
                "RDR2 — Профиль PS5 Quality Lite (30 FPS / ≤39°C)",
                "Текстуры High, объёмный свет и тени Medium, FSR 2.0 Quality + DXVK_FRAME_RATE=30. В Прологе ровная линия 30 кадров без мыла."
            ),
            Triple(
                "MaliGamer_RU • Dimensity 8400 / Mali-G720",
                "GTA V — Полное прохождение на 35 FPS",
                "Zero-RAM выгрузка лаунчера освобождает 420 МБ ОЗУ — ни одного вылета за 3 часа дороги."
            ),
            Triple(
                "CupheadRunner • Android 15 ARM64",
                "Cuphead — Идеальные 60 FPS без нагрева",
                "Температура батареи не поднимается выше 34.5°C, расход всего 9% в час."
            )
        )
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            text = "Сообщество DeckCore • Отчёты производительности",
            color = Color.White,
            fontFamily = SstFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 18.sp,
            modifier = Modifier.padding(bottom = 12.dp)
        )

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(posts) { (author, heading, body) ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color(0xCC111827))
                        .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(8.dp))
                        .clickable { audio.play("deck_ui_navigation.wav") }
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
                        text = heading,
                        color = Color.White,
                        fontFamily = SstFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 15.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = body,
                        color = Color.White.copy(alpha = 0.78f),
                        fontFamily = SstFontFamily,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}

@Composable
fun IntegrityCheckModal(
    game: GameEntry,
    onDismiss: () -> Unit
) {
    val results = remember(game.exePath) {
        GameIntegrityValidator.validateGameDirectory(game.exePath)
    }
    val allOk = results.isNotEmpty() && results.all { it.ok }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xD9050811))
            .clickable { onDismiss() },
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.78f)
                .fillMaxHeight(0.84f)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF0F172A))
                .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(12.dp))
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
                        text = "Проверка целостности: ${game.title}",
                        color = Color.White,
                        fontFamily = SstFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 17.sp
                    )
                    Text(
                        text = if (allOk) "Все ключевые архивы подтверждены [OK]" else "Обнаружены замечания по структуре файлов",
                        color = if (allOk) Color(0xFF4ADE80) else Color(0xFFFBBF24),
                        fontFamily = SstFontFamily,
                        fontSize = 12.sp
                    )
                }

                OutlinedButton(onClick = onDismiss) {
                    Text("Закрыть", color = Color.White, fontFamily = SstFontFamily)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(results) { item ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFF1E293B))
                            .padding(horizontal = 12.dp, vertical = 8.dp),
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
                                text = item.message,
                                color = Color.White.copy(alpha = 0.72f),
                                fontFamily = SstFontFamily,
                                fontSize = 11.sp
                            )
                        }

                        Text(
                            text = if (item.ok) "[OK]" else "[ВНИМАНИЕ]",
                            color = if (item.ok) Color(0xFF4ADE80) else Color(0xFFF87171),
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
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("deckcore_prefs", Context.MODE_PRIVATE) }
    var steamNick by remember { mutableStateOf(prefs.getString("steam_nick", "Не привязан") ?: "Не привязан") }
    var ps5LiteEnabled by remember { mutableStateOf(prefs.getBoolean("ps5_quality_lite", true)) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xD9050811))
            .clickable { onDismiss() },
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.76f)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF0F172A))
                .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(12.dp))
                .clickable(enabled = false) {}
                .padding(20.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Призы и Настройки системы DeckCore",
                    color = Color.White,
                    fontFamily = SstFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 18.sp
                )
                OutlinedButton(onClick = onDismiss) {
                    Text("Закрыть", color = Color.White, fontFamily = SstFontFamily)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (selectedGame != null) {
                Text(
                    text = "Призы игры: ${selectedGame.title} (${selectedGame.trophiesUnlocked} / ${selectedGame.trophiesTotal})",
                    color = Color(0xFFFACC15),
                    fontFamily = SstFontFamily,
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.sp
                )
                Text(
                    text = "Достижения разблокируются автоматически во время прохождения.",
                    color = Color.White.copy(alpha = 0.72f),
                    fontFamily = SstFontFamily,
                    fontSize = 12.sp
                )
                Spacer(modifier = Modifier.height(14.dp))
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF1E293B))
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Профиль графики: PS5 Quality Lite (30 FPS / ≤39°C)",
                        color = Color.White,
                        fontFamily = SstFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 14.sp
                    )
                    Text(
                        text = "Текстуры High, свет/тени Medium, FSR 2.0 Quality для Dimensity 8400 Ultra",
                        color = Color.White.copy(alpha = 0.68f),
                        fontFamily = SstFontFamily,
                        fontSize = 11.sp
                    )
                }
                Button(
                    onClick = {
                        ps5LiteEnabled = !ps5LiteEnabled
                        prefs.edit().putBoolean("ps5_quality_lite", ps5LiteEnabled).apply()
                        audio.play("deck_ui_toast.wav")
                    },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (ps5LiteEnabled) Color(0xFF2563EB) else Color(0xFF374151)
                    )
                ) {
                    Text(
                        text = if (ps5LiteEnabled) "Активен" else "Выкл",
                        color = Color.White,
                        fontFamily = SstFontFamily,
                        fontSize = 12.sp
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFF1E293B))
                    .padding(12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Аккаунт Steam: $steamNick",
                        color = Color.White,
                        fontFamily = SstFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 14.sp
                    )
                    Text(
                        text = "Синхронизация обложек, часов в игре и достижений",
                        color = Color.White.copy(alpha = 0.68f),
                        fontFamily = SstFontFamily,
                        fontSize = 11.sp
                    )
                }
                Button(
                    onClick = {
                        audio.play("deck_ui_toast.wav")
                        steamNick = "HodexPlayer (Steam)"
                        prefs.edit().putString("steam_nick", steamNick).apply()
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://steamcommunity.com/openid/login"))
                        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        runCatching { context.startActivity(intent) }
                        Toast.makeText(context, "Открыта авторизация Steam OpenID", Toast.LENGTH_SHORT).show()
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White)
                ) {
                    Text(
                        text = "Войти через Steam",
                        color = Color(0xFF0A0F1A),
                        fontFamily = SstFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}
