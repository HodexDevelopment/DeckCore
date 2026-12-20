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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage

private val CardSurface = Color(0xFF131A29)
private val AccentBlue = Color(0xFF0072CE)

@Composable
fun LiveSteamCatalogTab(
    audio: Ps5AudioEngine,
    existingGames: List<GameEntry>,
    onAddGame: (GameEntry) -> Unit
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }

    val catalogItems = remember {
        listOf(
            GameEntry(
                id = "steam_1174180",
                title = "Red Dead Redemption 2",
                subtitle = "Оптимизировано • PS5 Quality Lite (30 FPS • Mali-G720)",
                coverUrl = "https://cdn.akamai.steamstatic.com/steam/apps/1174180/library_600x900.jpg",
                heroUrl = "https://cdn.akamai.steamstatic.com/steam/apps/1174180/library_hero.jpg",
                exePath = "/storage/emulated/0/Games/RDR2/RDR2.exe",
                storyPercent = 0,
                currentChapter = "Глава 1 • Колтер",
                trophiesUnlocked = 0,
                trophiesTotal = 52
            ),
            GameEntry(
                id = "steam_271590",
                title = "Grand Theft Auto V",
                subtitle = "Поддерживается • Box64 + DXVK-Sarek",
                coverUrl = "https://cdn.akamai.steamstatic.com/steam/apps/271590/library_600x900.jpg",
                heroUrl = "https://cdn.akamai.steamstatic.com/steam/apps/271590/library_hero.jpg",
                exePath = "/storage/emulated/0/Games/GTAV/GTA5.exe",
                storyPercent = 0,
                currentChapter = "Пролог • Северный Янктон",
                trophiesUnlocked = 0,
                trophiesTotal = 78
            ),
            GameEntry(
                id = "steam_268910",
                title = "Cuphead",
                subtitle = "Идеально 60 FPS • Низкое энергопотребление",
                coverUrl = "https://cdn.akamai.steamstatic.com/steam/apps/268910/header.jpg",
                heroUrl = "https://cdn.akamai.steamstatic.com/steam/apps/268910/library_hero.jpg",
                exePath = "/storage/emulated/0/Games/Cuphead/Cuphead.exe",
                storyPercent = 0,
                currentChapter = "Чернильный остров I",
                trophiesUnlocked = 0,
                trophiesTotal = 42
            ),
            GameEntry(
                id = "steam_1245620",
                title = "ELDEN RING",
                subtitle = "Тяжёлый профиль • 8 ГБ ОЗУ + Zero-RAM",
                coverUrl = "https://cdn.akamai.steamstatic.com/steam/apps/1245620/library_600x900.jpg",
                heroUrl = "https://cdn.akamai.steamstatic.com/steam/apps/1245620/library_hero.jpg",
                exePath = "/storage/emulated/0/Games/EldenRing/eldenring.exe",
                storyPercent = 0,
                currentChapter = "Замогилье",
                trophiesUnlocked = 0,
                trophiesTotal = 42
            )
        )
    }

    val filtered = remember(searchQuery) {
        if (searchQuery.isBlank()) catalogItems
        else catalogItems.filter { it.title.contains(searchQuery, ignoreCase = true) }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { DeckCoreText("Поиск в каталоге DeckCore...", color = Color(0xFF9AA7BD)) },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = Color(0xFF9AA7BD)) },
            singleLine = true,
            shape = CircleShape,
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = AccentBlue,
                unfocusedBorderColor = Color(0x33FFFFFF),
                focusedContainerColor = CardSurface,
                unfocusedContainerColor = CardSurface,
                focusedTextColor = Color.White,
                unfocusedTextColor = Color.White
            ),
            modifier = Modifier.fillMaxWidth().height(54.dp)
        )

        Spacer(modifier = Modifier.height(14.dp))

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(filtered) { item ->
                val alreadyAdded = existingGames.any {
                    it.id == item.id || it.title.equals(item.title, ignoreCase = true)
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(CardSurface)
                        .border(1.dp, Color(0x22FFFFFF), RoundedCornerShape(8.dp))
                        .padding(12.dp)
                ) {
                    AsyncImage(
                        model = item.coverUrl,
                        contentDescription = item.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(width = 64.dp, height = 84.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFF1D273B))
                    )
                    Spacer(modifier = Modifier.width(14.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        DeckCoreText(item.title, size = 16.sp, weight = FontWeight.Medium)
                        Spacer(modifier = Modifier.height(4.dp))
                        DeckCoreText(item.subtitle, size = 12.sp, color = Color(0xFF9AA7BD))
                        Spacer(modifier = Modifier.height(4.dp))
                        DeckCoreText("Путь: ${item.exePath}", size = 11.sp, color = Color(0xFF6B7B96))
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Button(
                        onClick = {
                            if (!alreadyAdded) {
                                audio.play("deck_ui_toast.wav")
                                onAddGame(item)
                            } else {
                                Toast.makeText(context, "Уже в вашей библиотеке", Toast.LENGTH_SHORT).show()
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (alreadyAdded) Color(0xFF28344B) else Color.White,
                            contentColor = if (alreadyAdded) Color(0xFF9AA7BD) else Color(0xFF0A0F1A)
                        ),
                        shape = CircleShape
                    ) {
                        DeckCoreText(
                            text = if (alreadyAdded) "В библиотеке" else "Добавить",
                            size = 13.sp,
                            weight = FontWeight.Medium,
                            color = if (alreadyAdded) Color(0xFF9AA7BD) else Color(0xFF0A0F1A)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CommunityForumTab(audio: Ps5AudioEngine) {
    val context = LocalContext.current
    val posts = remember { DeckCoreStorage.loadPosts(context) }
    var newComment by remember { mutableStateOf("") }
    var postsState by remember { mutableStateOf(posts) }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth()
        ) {
            OutlinedTextField(
                value = newComment,
                onValueChange = { newComment = it },
                placeholder = { DeckCoreText("Поделиться настройками FPS или отчётом...", color = Color(0xFF9AA7BD), size = 13.sp) },
                singleLine = true,
                shape = CircleShape,
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = AccentBlue,
                    unfocusedBorderColor = Color(0x33FFFFFF),
                    focusedContainerColor = CardSurface,
                    unfocusedContainerColor = CardSurface,
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White
                ),
                modifier = Modifier.weight(1f).height(52.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Button(
                onClick = {
                    if (newComment.isNotBlank()) {
                        audio.play("deck_ui_toast.wav")
                        val updated = listOf(
                            ForumPost(
                                id = "post_${System.currentTimeMillis()}",
                                author = "DeckCore Player",
                                device = "Poco X7 Pro • Dimensity 8400 Ultra",
                                gameTag = "Red Dead Redemption 2 • 30 FPS",
                                body = newComment.trim(),
                                likes = 1
                            )
                        ) + postsState
                        postsState = updated
                        DeckCoreStorage.savePosts(context, updated)
                        newComment = ""
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = AccentBlue, contentColor = Color.White),
                shape = CircleShape
            ) {
                DeckCoreText("Опубликовать", size = 13.sp, weight = FontWeight.Medium)
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(postsState) { post ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(CardSurface)
                        .border(1.dp, Color(0x22FFFFFF), RoundedCornerShape(8.dp))
                        .padding(14.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        DeckCoreText(post.author, size = 15.sp, weight = FontWeight.Medium)
                        Spacer(modifier = Modifier.width(8.dp))
                        DeckCoreText("• ${post.device}", size = 12.sp, color = Color(0xFF8BB8E8))
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    DeckCoreText(post.gameTag, size = 11.sp, color = Color(0xFF4ADE80))
                    Spacer(modifier = Modifier.height(6.dp))
                    DeckCoreText(post.body, size = 13.sp, color = Color(0xFFE2E8F0))
                }
            }
        }
    }
}

@Composable
fun IntegrityCheckModal(
    game: GameEntry,
    audio: Ps5AudioEngine,
    onDismiss: () -> Unit
) {
    val results = remember(game.exePath) {
        GameIntegrityValidator.validateGameDirectory(game.exePath)
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xCC060911))
            .clickable {
                audio.play("deck_ui_out_of_game_detail.wav")
                onDismiss()
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.78f)
                .fillMaxHeight(0.82f)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF101726))
                .border(1.dp, Color(0x44FFFFFF), RoundedCornerShape(12.dp))
                .clickable(enabled = false) {}
                .padding(20.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    DeckCoreText("Проверка целостности файлов", size = 18.sp, weight = FontWeight.Medium)
                    DeckCoreText(game.title, size = 12.sp, color = Color(0xFF9AA7BD))
                }
                IconButton(onClick = {
                    audio.play("deck_ui_out_of_game_detail.wav")
                    onDismiss()
                }) {
                    Icon(Icons.Rounded.Close, contentDescription = "Закрыть", tint = Color.White)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                items(results) { item ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFF172033))
                            .padding(10.dp)
                    ) {
                        Icon(
                            imageVector = if (item.isValid) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                            contentDescription = null,
                            tint = if (item.isValid) Color(0xFF4ADE80) else Color(0xFFF87171),
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            DeckCoreText(item.name, size = 13.sp, weight = FontWeight.Medium)
                            DeckCoreText(item.detail, size = 11.sp, color = Color(0xFF9AA7BD))
                        }
                        DeckCoreText(
                            text = if (item.isValid) "[OK]" else "[ОШИБКА]",
                            size = 12.sp,
                            weight = FontWeight.Medium,
                            color = if (item.isValid) Color(0xFF4ADE80) else Color(0xFFF87171)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TrophiesAndSettingsModal(
    mode: String,
    game: GameEntry,
    audio: Ps5AudioEngine,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("deckcore_steam", Context.MODE_PRIVATE) }
    val steamNickname = remember { prefs.getString("steam_nick", "") ?: "" }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xCC060911))
            .clickable {
                audio.play("deck_ui_out_of_game_detail.wav")
                onDismiss()
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.75f)
                .clip(RoundedCornerShape(12.dp))
                .background(Color(0xFF101726))
                .border(1.dp, Color(0x44FFFFFF), RoundedCornerShape(12.dp))
                .clickable(enabled = false) {}
                .padding(20.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                DeckCoreText(
                    text = if (mode == "trophies") "Призы • ${game.title}" else "Настройки системы DeckCore",
                    size = 18.sp,
                    weight = FontWeight.Medium
                )
                IconButton(onClick = {
                    audio.play("deck_ui_out_of_game_detail.wav")
                    onDismiss()
                }) {
                    Icon(Icons.Rounded.Close, contentDescription = "Закрыть", tint = Color.White)
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            if (mode == "trophies") {
                DeckCoreText(
                    text = "Открыто призов: ${game.trophiesUnlocked} из ${game.trophiesTotal}",
                    size = 14.sp,
                    color = Color(0xFF8BB8E8)
                )
                Spacer(modifier = Modifier.height(8.dp))
                DeckCoreText(
                    text = "Достижения разблокируются автоматически во время прохождения игры.",
                    size = 13.sp,
                    color = Color(0xFF9AA7BD)
                )
            } else {
                DeckCoreText(
                    text = "Профиль графики: PS5 Quality Lite (30 FPS • Mali-G720 • ≤39°C)",
                    size = 14.sp,
                    color = Color(0xFF4ADE80)
                )
                Spacer(modifier = Modifier.height(6.dp))
                DeckCoreText(
                    text = "Режим памяти: Zero-RAM (полная выгрузка интерфейса перед запуском игры)",
                    size = 13.sp,
                    color = Color(0xFF9AA7BD)
                )
                Spacer(modifier = Modifier.height(16.dp))
                Button(
                    onClick = {
                        audio.play("deck_ui_toast.wav")
                        val openIdUrl = "https://steamcommunity.com/openid/login" +
                            "?openid.ns=http://specs.openid.net/auth/2.0" +
                            "&openid.mode=checkid_setup" +
                            "&openid.return_to=https://deckcore.emu/auth" +
                            "&openid.realm=https://deckcore.emu" +
                            "&openid.identity=http://specs.openid.net/auth/2.0/identifier_select" +
                            "&openid.claimed_id=http://specs.openid.net/auth/2.0/identifier_select"
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(openIdUrl)))
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = AccentBlue, contentColor = Color.White),
                    shape = CircleShape
                ) {
                    DeckCoreText(
                        text = if (steamNickname.isNotEmpty()) "Steam: $steamNickname (Сменить)" else "Войти через Steam OpenID",
                        size = 14.sp,
                        weight = FontWeight.Medium
                    )
                }
            }
        }
    }
}
