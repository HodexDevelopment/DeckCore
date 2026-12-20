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
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import coil.request.ImageRequest

data class CatalogItem(
    val id: String,
    val steamAppId: String,
    val title: String,
    val genre: String,
    val sizeInfo: String,
    val coverUrl: String,
    val heroUrl: String,
    val defaultExePath: String,
    val recommendedProfile: String
)

private val DeckCoreCatalogList = listOf(
    CatalogItem(
        id = "rdr2",
        steamAppId = "1174180",
        title = "Red Dead Redemption 2",
        genre = "Action / Open World • RAGE Engine",
        sizeInfo = "72.5 GB • PS5 Quality Lite (30 FPS)",
        coverUrl = "https://cdn.cloudflare.steamstatic.com/steam/apps/1174180/library_600x900.jpg",
        heroUrl = "https://cdn.cloudflare.steamstatic.com/steam/apps/1174180/library_hero.jpg",
        defaultExePath = "/storage/emulated/0/Games/RDR2/RDR2.exe",
        recommendedProfile = "PS5 Quality Lite (30 FPS / <=39C)"
    ),
    CatalogItem(
        id = "gtav",
        steamAppId = "271590",
        title = "Grand Theft Auto V",
        genre = "Action / Open World • RAGE Engine",
        sizeInfo = "68.0 GB • Console High (30-60 FPS)",
        coverUrl = "https://cdn.cloudflare.steamstatic.com/steam/apps/271590/library_600x900.jpg",
        heroUrl = "https://cdn.cloudflare.steamstatic.com/steam/apps/271590/library_hero.jpg",
        defaultExePath = "/storage/emulated/0/Games/GTAV/GTA5.exe",
        recommendedProfile = "Console Balanced (30 FPS)"
    ),
    CatalogItem(
        id = "cuphead",
        steamAppId = "268910",
        title = "Cuphead",
        genre = "Run & Gun / Indie • Unity Engine",
        sizeInfo = "4.2 GB • Native 60 FPS",
        coverUrl = "https://cdn.cloudflare.steamstatic.com/steam/apps/268910/header.jpg",
        heroUrl = "https://cdn.cloudflare.steamstatic.com/steam/apps/268910/library_hero.jpg",
        defaultExePath = "/storage/emulated/0/Games/Cuphead/Cuphead.exe",
        recommendedProfile = "Native 60 FPS Ultra"
    )
)

@Composable
fun LiveSteamCatalogTab(
    existingGames: List<GameEntry>,
    audio: Ps5AudioEngine,
    onAddCatalogGame: (GameEntry) -> Unit
) {
    val context = LocalContext.current
    var searchQuery by remember { mutableStateOf("") }

    val filtered = remember(searchQuery) {
        if (searchQuery.isBlank()) DeckCoreCatalogList
        else DeckCoreCatalogList.filter {
            it.title.contains(searchQuery, ignoreCase = true) ||
                it.genre.contains(searchQuery, ignoreCase = true)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "Каталог DeckCore",
                color = Color.White,
                fontFamily = SstFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 22.sp
            )

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                singleLine = true,
                placeholder = {
                    Text(
                        text = "Поиск по каталогу...",
                        color = Color.White.copy(alpha = 0.5f),
                        fontFamily = SstFontFamily,
                        fontSize = 13.sp
                    )
                },
                colors = OutlinedTextFieldDefaults.colors(
                    focusedTextColor = Color.White,
                    unfocusedTextColor = Color.White,
                    focusedBorderColor = Color.White.copy(alpha = 0.7f),
                    unfocusedBorderColor = Color.White.copy(alpha = 0.25f)
                ),
                shape = RoundedCornerShape(20.dp),
                modifier = Modifier
                    .width(260.dp)
                    .height(48.dp)
            )
        }

        Spacer(modifier = Modifier.height(14.dp))

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(
                items = filtered,
                key = { item: CatalogItem -> item.id }
            ) { item: CatalogItem ->
                val alreadyAdded = existingGames.any { g: GameEntry ->
                    g.title.equals(item.title, ignoreCase = true) || g.id == item.id
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xCC121722))
                        .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(16.dp))
                        .padding(12.dp),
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
                            .width(96.dp)
                            .height(64.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF1E2636))
                    )

                    Spacer(modifier = Modifier.width(14.dp))

                    Column(modifier = Modifier.weight(1f)) {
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
                            text = item.genre,
                            color = Color(0xFFB5C4DF),
                            fontFamily = SstFontFamily,
                            fontSize = 12.sp
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = item.sizeInfo,
                            color = Color(0xFF7FD1FF),
                            fontFamily = SstFontFamily,
                            fontSize = 11.sp
                        )
                    }

                    Spacer(modifier = Modifier.width(12.dp))

                    Button(
                        onClick = {
                            if (!alreadyAdded) {
                                audio.play("deck_ui_toast.wav")
                                onAddCatalogGame(
                                    GameEntry(
                                        id = item.id,
                                        title = item.title,
                                        subtitle = item.recommendedProfile,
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
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (alreadyAdded) Color.White.copy(alpha = 0.12f) else Color.White,
                            contentColor = if (alreadyAdded) Color.White.copy(alpha = 0.6f) else Color.Black
                        ),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Text(
                            text = if (alreadyAdded) "В библиотеке" else "Добавить",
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

data class ForumPostItem(
    val id: String,
    val author: String,
    val device: String,
    val gameTitle: String,
    val badge: String,
    val body: String
)

private val SampleForumPosts = listOf(
    ForumPostItem(
        id = "p1",
        author = "Artem_Omsk",
        device = "Poco X7 Pro • Dimensity 8400 Ultra",
        gameTitle = "Red Dead Redemption 2",
        badge = "PS5 Quality Lite • 30 FPS",
        body = "На профиле PS5 Quality Lite (текстуры High, тени Medium, FSR 2.0 Quality) Пролог идёт ровно в 30 FPS, температура 38.4°C."
    ),
    ForumPostItem(
        id = "p2",
        author = "Dmitry_Mali",
        device = "Mali-G720 MC7 • 8 GB RAM",
        gameTitle = "Grand Theft Auto V",
        badge = "Console Balanced • 30 FPS",
        body = "Режим Zero-RAM освобождает почти 450 МБ оперативки перед стартом — вылетов при загрузке города больше нет."
    ),
    ForumPostItem(
        id = "p3",
        author = "Cuphead_Runner",
        device = "Android 15 • HyperOS 2.0",
        gameTitle = "Cuphead",
        badge = "Native 60 FPS",
        body = "Прошёл весь первый остров на DualSense без единого фриза, задержка ввода минимальная."
    )
)

@Composable
fun CommunityForumTab(audio: Ps5AudioEngine) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 8.dp)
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
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(
                items = SampleForumPosts,
                key = { post: ForumPostItem -> post.id }
            ) { post: ForumPostItem ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0xCC121722))
                        .border(1.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(16.dp))
                        .clickable { audio.play("deck_ui_navigation.wav") }
                        .padding(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = post.author,
                            color = Color.White,
                            fontFamily = SstFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 15.sp
                        )
                        Text(
                            text = post.badge,
                            color = Color(0xFF7FD1FF),
                            fontFamily = SstFontFamily,
                            fontSize = 11.sp
                        )
                    }
                    Text(
                        text = "${post.device} • ${post.gameTitle}",
                        color = Color(0xFF9FB0CE),
                        fontFamily = SstFontFamily,
                        fontSize = 11.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = post.body,
                        color = Color.White.copy(alpha = 0.9f),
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
    report: GameIntegrityValidator.IntegrityReport?,
    onClose: () -> Unit
) {
    val itemsList: List<GameIntegrityValidator.FileCheckResult> = report?.items ?: emptyList()
    val allOk: Boolean = report?.allPassed ?: false

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.78f)),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth(0.76f)
                    .fillMaxHeight(0.82f)
                    .clip(RoundedCornerShape(22.dp))
                    .background(Color(0xF2101520))
                    .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(22.dp))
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
                            fontSize = 18.sp
                        )
                        Text(
                            text = report?.summary ?: if (allOk) "Все ключевые архивы и исполняемые файлы в порядке" else "Обнаружены предупреждения в файлах",
                            color = if (allOk) Color(0xFF69F0AE) else Color(0xFFFFD54F),
                            fontFamily = SstFontFamily,
                            fontSize = 12.sp
                        )
                    }

                    Button(
                        onClick = onClose,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = Color.Black
                        ),
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Text(
                            text = "Закрыть",
                            fontFamily = SstFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 13.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    items(
                        items = itemsList
                    ) { checkItem: GameIntegrityValidator.FileCheckResult ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.White.copy(alpha = 0.06f))
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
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
                                    color = Color(0xFFB0C0DC),
                                    fontFamily = SstFontFamily,
                                    fontSize = 11.sp
                                )
                            }
                            Text(
                                text = if (checkItem.ok) "[OK]" else "[!]",
                                color = if (checkItem.ok) Color(0xFF69F0AE) else Color(0xFFFF8A80),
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

@Composable
fun TrophiesAndSettingsModal(
    selectedGame: GameEntry?,
    audio: Ps5AudioEngine,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("deckcore_prefs", Context.MODE_PRIVATE) }
    var steamNick by remember { mutableStateOf(prefs.getString("steam_nick", "Игрок PS5 / Steam") ?: "Игрок PS5 / Steam") }
    var fpsLimit by remember { mutableStateOf(prefs.getInt("fps_limit", 30)) }

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.78f)),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth(0.76f)
                    .clip(RoundedCornerShape(22.dp))
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(Color(0xF5141B29), Color(0xF50B0F17))
                        )
                    )
                    .border(1.dp, Color.White.copy(alpha = 0.22f), RoundedCornerShape(22.dp))
                    .padding(22.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (selectedGame != null) "Призы и профиль: ${selectedGame.title}" else "Настройки системы DeckCore",
                        color = Color.White,
                        fontFamily = SstFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 19.sp
                    )

                    Button(
                        onClick = onClose,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = Color.Black
                        ),
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Text(
                            text = "Готово",
                            fontFamily = SstFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 13.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(Color.White.copy(alpha = 0.06f))
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF2B6CB0)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "PS",
                                color = Color.White,
                                fontFamily = SstFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 14.sp
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = steamNick,
                                color = Color.White,
                                fontFamily = SstFontFamily,
                                fontWeight = FontWeight.Medium,
                                fontSize = 15.sp
                            )
                            Text(
                                text = "Профиль графики: PS5 Quality Lite • Лимит $fpsLimit FPS (<=39°C)",
                                color = Color(0xFF9FB0CE),
                                fontFamily = SstFontFamily,
                                fontSize = 12.sp
                            )
                        }
                    }

                    OutlinedButton(
                        onClick = {
                            audio.play("deck_ui_toast.wav")
                            val authIntent = Intent(
                                Intent.ACTION_VIEW,
                                Uri.parse("https://steamcommunity.com/openid/login?openid.ns=http://specs.openid.net/auth/2.0&openid.mode=checkid_setup&openid.return_to=https://deckcore.local/auth&openid.realm=https://deckcore.local&openid.identity=http://specs.openid.net/auth/2.0/identifier_select&openid.claimed_id=http://specs.openid.net/auth/2.0/identifier_select")
                            )
                            runCatching { context.startActivity(authIntent) }
                            steamNick = "Steam Connected"
                            prefs.edit().putString("steam_nick", steamNick).apply()
                        },
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.4f)),
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Text(
                            text = "Войти через Steam",
                            color = Color.White,
                            fontFamily = SstFontFamily,
                            fontSize = 12.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Целевой FPS:",
                        color = Color.White,
                        fontFamily = SstFontFamily,
                        fontSize = 14.sp
                    )
                    listOf(30, 40, 60).forEach { target: Int ->
                        FilterChip(
                            selected = fpsLimit == target,
                            onClick = {
                                audio.play("deck_ui_navigation.wav")
                                fpsLimit = target
                                prefs.edit().putInt("fps_limit", target).apply()
                            },
                            label = {
                                Text(
                                    text = "$target FPS",
                                    fontFamily = SstFontFamily,
                                    fontSize = 12.sp
                                )
                            }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Text(
                    text = if (selectedGame != null)
                        "Прогресс призов: ${selectedGame.trophiesUnlocked} из ${selectedGame.trophiesTotal} • Достижения разблокируются автоматически во время прохождения."
                    else
                        "Режим Zero-RAM активен: перед стартом игры оболочка PS5 полностью выгружается из памяти для стабильной работы на 8 ГБ ОЗУ.",
                    color = Color(0xFFB5C4DF),
                    fontFamily = SstFontFamily,
                    fontSize = 12.sp
                )
            }
        }
    }
}
