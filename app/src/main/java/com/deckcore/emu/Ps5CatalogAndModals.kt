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
import androidx.compose.material.icons.filled.*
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
import androidx.compose.ui.window.Dialog
import coil.compose.AsyncImage

data class CatalogItem(
    val appId: String,
    val title: String,
    val subtitle: String,
    val coverUrl: String,
    val heroUrl: String,
    val defaultExePath: String,
    val trophiesTotal: Int
)

data class ForumPost(
    val id: String,
    val author: String,
    val device: String,
    val gameTitle: String,
    val progress: String,
    val fpsInfo: String,
    val text: String,
    val likes: Int
)

@Composable
fun LiveSteamCatalogTab(
    audio: Ps5AudioEngine,
    existingGames: List<GameEntry>,
    onAddGame: (GameEntry) -> Unit
) {
    val catalog = remember {
        listOf(
            CatalogItem(
                appId = "1174180",
                title = "Red Dead Redemption 2",
                subtitle = "Rockstar Games • Профиль PS5 Quality Lite (30 FPS)",
                coverUrl = "https://cdn.cloudflare.steamstatic.com/steam/apps/1174180/library_600x900.jpg",
                heroUrl = "https://cdn.cloudflare.steamstatic.com/steam/apps/1174180/library_hero.jpg",
                defaultExePath = "/storage/emulated/0/Games/RDR2/RDR2.exe",
                trophiesTotal = 51
            ),
            CatalogItem(
                appId = "271590",
                title = "Grand Theft Auto V",
                subtitle = "Rockstar North • Поддержка Vortek Vulkan (30–40 FPS)",
                coverUrl = "https://cdn.cloudflare.steamstatic.com/steam/apps/271590/library_600x900.jpg",
                heroUrl = "https://cdn.cloudflare.steamstatic.com/steam/apps/271590/library_hero.jpg",
                defaultExePath = "/storage/emulated/0/Games/GTAV/PlayGTAV.exe",
                trophiesTotal = 77
            ),
            CatalogItem(
                appId = "268910",
                title = "Cuphead",
                subtitle = "Studio MDHR • Идеальная совместимость (60 FPS)",
                coverUrl = "https://cdn.cloudflare.steamstatic.com/steam/apps/268910/header.jpg",
                heroUrl = "https://cdn.cloudflare.steamstatic.com/steam/apps/268910/page_bg_generated_v6b.jpg",
                defaultExePath = "/storage/emulated/0/Games/Cuphead/Cuphead.exe",
                trophiesTotal = 42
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
                text = "Каталог DeckCore • Оптимизировано для Poco X7 Pro (Mali-G720)",
                fontFamily = SstFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 18.sp,
                color = Color.White
            )
            Spacer(modifier = Modifier.height(6.dp))
        }
        items(catalog) { item ->
            val alreadyAdded = existingGames.any { it.title.equals(item.title, ignoreCase = true) }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0x66121A2B))
                    .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(10.dp))
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                AsyncImage(
                    model = item.coverUrl,
                    contentDescription = item.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .size(width = 72.dp, height = 92.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFF1E293B))
                )
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = item.title,
                        fontFamily = SstFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        color = Color.White
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = item.subtitle,
                        fontFamily = SstFontFamily,
                        fontWeight = FontWeight.Normal,
                        fontSize = 13.sp,
                        color = Color(0xFFB8C4D8)
                    )
                }
                Button(
                    onClick = {
                        if (!alreadyAdded) {
                            audio.play(Ps5Sound.LAUNCH)
                            onAddGame(
                                GameEntry(
                                    id = "cat_${item.appId}",
                                    title = item.title,
                                    subtitle = item.subtitle,
                                    coverUrl = item.coverUrl,
                                    heroUrl = item.heroUrl,
                                    exePath = item.defaultExePath,
                                    storyPercent = 0,
                                    currentChapter = "Готово к запуску • Профиль PS5 Quality Lite",
                                    trophiesUnlocked = 0,
                                    trophiesTotal = item.trophiesTotal,
                                    playTimeHours = "0.0 ч",
                                    trophies = emptyList()
                                )
                            )
                        }
                    },
                    enabled = !alreadyAdded,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (alreadyAdded) Color(0xFF283244) else Color.White,
                        contentColor = if (alreadyAdded) Color(0xFF94A3B8) else Color.Black,
                        disabledContainerColor = Color(0xFF283244),
                        disabledContentColor = Color(0xFF94A3B8)
                    )
                ) {
                    Text(
                        text = if (alreadyAdded) "В библиотеке" else "Добавить",
                        fontFamily = SstFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = if (alreadyAdded) Color(0xFF94A3B8) else Color.Black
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
            ForumPost(
                id = "p1",
                author = "HodexDevelopment",
                device = "Poco X7 Pro • Dimensity 8400 Ultra • 8 ГБ ОЗУ",
                gameTitle = "Red Dead Redemption 2",
                progress = "Прогресс: 12% • Глава 1 (Колтер)",
                fpsInfo = "30 FPS Lock • 38.4°C • PS5 Quality Lite",
                text = "Проверил RPF8-архивы через валидатор DeckCore — все 72.5 ГБ целые. С текстурами High и FSR 2.0 Quality картинка почти как на PS5, без мыла!",
                likes = 48
            ),
            ForumPost(
                id = "p2",
                author = "MaliVulkan_Tester",
                device = "Poco X7 Pro • Mali-G720 MC7",
                gameTitle = "Cuphead",
                progress = "Прогресс: 84% • 35/42 призов",
                fpsInfo = "60 FPS • 34.1°C • Автономность ~5.5 ч",
                text = "Идёт идеально плавно с первого запуска, управление DualSense по Bluetooth подхватывается мгновенно.",
                likes = 31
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
                text = "Сообщество игроков DeckCore • Отчёты и профили",
                fontFamily = SstFontFamily,
                fontWeight = FontWeight.Medium,
                fontSize = 18.sp,
                color = Color.White
            )
            Spacer(modifier = Modifier.height(6.dp))
        }
        items(posts) { post ->
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0x66121A2B))
                    .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(10.dp))
                    .padding(14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Default.AccountCircle,
                        contentDescription = null,
                        tint = Color(0xFF60A5FA),
                        modifier = Modifier.size(32.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = post.author,
                            fontFamily = SstFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = Color.White
                        )
                        Text(
                            text = post.device,
                            fontFamily = SstFontFamily,
                            fontWeight = FontWeight.Normal,
                            fontSize = 12.sp,
                            color = Color(0xFF93C5FD)
                        )
                    }
                    Surface(
                        color = Color(0x3322C55E),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = post.fpsInfo,
                            fontFamily = SstFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            color = Color(0xFF86EFAC),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "${post.gameTitle} • ${post.progress}",
                    fontFamily = SstFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = Color(0xFFE2E8F0)
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = post.text,
                    fontFamily = SstFontFamily,
                    fontWeight = FontWeight.Normal,
                    fontSize = 13.sp,
                    color = Color(0xFFCBD5E1)
                )
            }
        }
    }
}

@Composable
fun IntegrityCheckModal(
    game: GameEntry,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var isScanning by remember { mutableStateOf(true) }
    var report by remember { mutableStateOf<GameIntegrityReport?>(null) }

    LaunchedEffect(game.exePath) {
        isScanning = true
        report = GameIntegrityValidator.validateGameDirectory(context, game.exePath)
        isScanning = false
    }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xF00E1525))
                .border(1.dp, Color(0x44FFFFFF), RoundedCornerShape(14.dp))
                .padding(20.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.VerifiedUser,
                    contentDescription = null,
                    tint = Color(0xFF38BDF8),
                    modifier = Modifier.size(26.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Проверка целостности: ${game.title}",
                    fontFamily = SstFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    color = Color.White,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onDismiss) {
                    Icon(Icons.Default.Close, contentDescription = "Закрыть", tint = Color.White)
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            if (isScanning) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color.White, strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = "Проверка заголовков RPF8 / PE64 и контрольных сумм...",
                        fontFamily = SstFontFamily,
                        fontSize = 13.sp,
                        color = Color(0xFFCBD5E1)
                    )
                }
            } else {
                val currentReport = report
                if (currentReport != null) {
                    Text(
                        text = currentReport.summary,
                        fontFamily = SstFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = if (currentReport.allPassed) Color(0xFF4ADE80) else Color(0xFFFBBF24)
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                    LazyColumn(
                        modifier = Modifier.heightIn(max = 220.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(currentReport.items) { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(Color(0x331E293B))
                                    .padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (item.ok) "[OK]" else "[!]",
                                    fontFamily = SstFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = if (item.ok) Color(0xFF4ADE80) else Color(0xFFF87171)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.name,
                                        fontFamily = SstFontFamily,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.sp,
                                        color = Color.White,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = item.message,
                                        fontFamily = SstFontFamily,
                                        fontSize = 11.sp,
                                        color = Color(0xFF94A3B8)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TrophiesAndSettingsModal(
    game: GameEntry,
    audio: Ps5AudioEngine,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val steamName = remember { DeckCoreStorage.loadSteamUser(context) }

    Dialog(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .clip(RoundedCornerShape(14.dp))
                .background(Color(0xF00E1525))
                .border(1.dp, Color(0x44FFFFFF), RoundedCornerShape(14.dp))
                .padding(20.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.EmojiEvents,
                    contentDescription = null,
                    tint = Color(0xFFFACC15),
                    modifier = Modifier.size(26.dp)
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = "Призы и настройки PS5",
                    fontFamily = SstFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 17.sp,
                    color = Color.White,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = {
                    audio.play(Ps5Sound.BACK)
                    onDismiss()
                }) {
                    Icon(Icons.Default.Close, contentDescription = "Закрыть", tint = Color.White)
                }
            }
            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = "Профиль графики: PS5 Quality Lite (Текстуры High • Свет/Тени Medium • FSR 2.0 Quality • 30 FPS Lock)",
                fontFamily = SstFontFamily,
                fontSize = 13.sp,
                color = Color(0xFF93C5FD)
            )
            Spacer(modifier = Modifier.height(12.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = {
                        audio.play(Ps5Sound.SELECT)
                        val steamLoginUrl = "https://steamcommunity.com/openid/login" +
                            "?openid.ns=http://specs.openid.net/auth/2.0" +
                            "&openid.mode=checkid_setup" +
                            "&openid.return_to=https://deckcore.emu/auth" +
                            "&openid.realm=https://deckcore.emu" +
                            "&openid.identity=http://specs.openid.net/auth/2.0/identifier_select" +
                            "&openid.claimed_id=http://specs.openid.net/auth/2.0/identifier_select"
                        runCatching {
                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(steamLoginUrl)))
                        }.onFailure {
                            Toast.makeText(context, "Не удалось открыть браузер для входа в Steam", Toast.LENGTH_SHORT).show()
                        }
                    },
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1D4ED8))
                ) {
                    Text(
                        text = if (steamName.isNotBlank()) "Steam: $steamName" else "Войти через Steam OpenID",
                        fontFamily = SstFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = Color.White
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "Открыто призов (${game.title}): ${game.trophiesUnlocked} / ${game.trophiesTotal}. Достижения разблокируются автоматически во время прохождения.",
                fontFamily = SstFontFamily,
                fontSize = 12.sp,
                color = Color(0xFFCBD5E1)
            )
        }
    }
}
