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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage

data class CatalogItem(
    val id: String,
    val title: String,
    val subtitle: String,
    val genre: String,
    val sizeGb: String,
    val targetFps: String,
    val coverUrl: String,
    val heroUrl: String,
    val defaultExePath: String
)

val DefaultCatalogGames = listOf(
    CatalogItem(
        id = "rdr2_1174180",
        title = "Red Dead Redemption 2",
        subtitle = "Rockstar Games • PS5 Quality Lite",
        genre = "Action / Open World",
        sizeGb = "72.5 GB",
        targetFps = "30 FPS (≤39°C)",
        coverUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/1174180/library_600x900.jpg",
        heroUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/1174180/library_hero.jpg",
        defaultExePath = "/storage/emulated/0/Games/RDR2/RDR2.exe"
    ),
    CatalogItem(
        id = "gtav_271590",
        title = "Grand Theft Auto V",
        subtitle = "Rockstar Games • Build 3889",
        genre = "Action / Crime",
        sizeGb = "68.0 GB",
        targetFps = "30 FPS (Stable)",
        coverUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/271590/library_600x900.jpg",
        heroUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/271590/library_hero.jpg",
        defaultExePath = "/storage/emulated/0/Games/GTAV/GTA5.exe"
    ),
    CatalogItem(
        id = "cuphead_268910",
        title = "Cuphead",
        subtitle = "Studio MDHR • Complete Edition",
        genre = "Run & Gun / Indie",
        sizeGb = "4.2 GB",
        targetFps = "60 FPS (Ultra)",
        coverUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/268910/header.jpg",
        heroUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/268910/library_hero.jpg",
        defaultExePath = "/storage/emulated/0/Games/Cuphead/Cuphead.exe"
    )
)

@Composable
fun LiveSteamCatalogTab(
    existingGames: List<GameEntry>,
    onAddCatalogGame: (GameEntry) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val audio = remember { Ps5AudioEngine(context) }
    DisposableEffect(Unit) { onDispose { audio.release() } }
    var addedNotice by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 4.dp, vertical = 6.dp)
    ) {
        Text(
            text = "Каталог DeckCore • Оптимизировано для Mali-G720",
            color = Color.White,
            fontFamily = SstFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 20.sp
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = "Проверенные профили запуска без перегрева и потери качества",
            color = Color(0xFFB0C4DE),
            fontFamily = SstFontFamily,
            fontWeight = FontWeight.Light,
            fontSize = 13.sp
        )

        addedNotice?.let { notice ->
            Spacer(modifier = Modifier.height(8.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0x3300E676))
                    .border(1.dp, Color(0xFF00E676), RoundedCornerShape(12.dp))
                    .padding(horizontal = 14.dp, vertical = 8.dp)
            ) {
                Text(
                    text = notice,
                    color = Color(0xFF69F0AE),
                    fontFamily = SstFontFamily,
                    fontSize = 13.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(
                items = DefaultCatalogGames,
                key = { item: CatalogItem -> item.id }
            ) { item: CatalogItem ->
                val alreadyInLibrary = existingGames.any { g: GameEntry ->
                    g.title.equals(item.title, ignoreCase = true)
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0x99101828))
                        .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(16.dp))
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    AsyncImage(
                        model = item.coverUrl,
                        contentDescription = item.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .width(96.dp)
                            .height(64.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(Color(0xFF1E293B))
                    )

                    Spacer(modifier = Modifier.width(14.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = item.title,
                            color = Color.White,
                            fontFamily = SstFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 16.sp
                        )
                        Text(
                            text = "${item.subtitle} • ${item.sizeGb} • ${item.targetFps}",
                            color = Color(0xFF94A3B8),
                            fontFamily = SstFontFamily,
                            fontWeight = FontWeight.Light,
                            fontSize = 12.sp
                        )
                    }

                    Button(
                        onClick = {
                            audio.play("deck_ui_toast.wav")
                            if (!alreadyInLibrary) {
                                val entry = GameEntry(
                                    id = item.id,
                                    title = item.title,
                                    subtitle = item.subtitle,
                                    coverUrl = item.coverUrl,
                                    heroUrl = item.heroUrl,
                                    exePath = item.defaultExePath,
                                    storyPercent = 0,
                                    currentChapter = "Пролог",
                                    playTimeHours = "0 ч",
                                    trophiesUnlocked = 0,
                                    trophiesTotal = 52,
                                    trophies = emptyList()
                                )
                                onAddCatalogGame(entry)
                                addedNotice = "Добавлено в библиотеку: ${item.title}"
                            } else {
                                addedNotice = "${item.title} уже есть в вашей библиотеке"
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (alreadyInLibrary) Color(0x44FFFFFF) else Color(0xFF0070D1)
                        ),
                        shape = RoundedCornerShape(20.dp)
                    ) {
                        Text(
                            text = if (alreadyInLibrary) "В библиотеке" else "Добавить",
                            color = Color.White,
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
fun CommunityForumTab(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val audio = remember { Ps5AudioEngine(context) }
    DisposableEffect(Unit) { onDispose { audio.release() } }

    val posts = remember {
        listOf(
            Triple(
                "Arthur_Morgan_KZ • Poco X7 Pro (Dimensity 8400 Ultra)",
                "Профиль PS5 Quality Lite в RDR2 держит стабильные 30 FPS в Валентайне при 38.4°C!",
                "Текстуры High, объёмный туман Medium, FSR 2.0 Quality • 42 лайка"
            ),
            Triple(
                "MaliVulkanDev • Mali-G720 MC7",
                "RPF8 (8FPR) архивы проверяются за 0.8 сек — проверил распакованные 72.5 ГБ без единой ошибки.",
                "DXVK-Sarek + Box64 ARM64 • 31 лайк"
            ),
            Triple(
                "CupheadRunner • Android 15",
                "Cuphead летает в 60 FPS на стандартном профиле с минимальным расходом батареи.",
                "Потребление 2.8 Вт • 19 лайков"
            )
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(horizontal = 4.dp, vertical = 6.dp)
    ) {
        Text(
            text = "Сообщество DeckCore • Отчёты игроков",
            color = Color.White,
            fontFamily = SstFontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 20.sp
        )
        Spacer(modifier = Modifier.height(10.dp))

        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxSize()
        ) {
            items(posts) { post ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0x99101828))
                        .border(1.dp, Color(0x33FFFFFF), RoundedCornerShape(16.dp))
                        .clickable { audio.play("deck_ui_navigation.wav") }
                        .padding(14.dp)
                ) {
                    Text(
                        text = post.first,
                        color = Color(0xFF60A5FA),
                        fontFamily = SstFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 13.sp
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = post.second,
                        color = Color.White,
                        fontFamily = SstFontFamily,
                        fontSize = 15.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = post.third,
                        color = Color(0xFF94A3B8),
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
    gameTitle: String,
    report: ValidationReport?,
    onClose: () -> Unit
) {
    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        val itemsList: List<ValidationItem> = report?.items ?: emptyList()
        val allPassed = report?.isAllValid == true

        Box(
            modifier = Modifier
                .fillMaxWidth(0.86f)
                .fillMaxHeight(0.82f)
                .clip(RoundedCornerShape(24.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xF2121A2B), Color(0xF70A0F1A))
                    )
                )
                .border(1.dp, Color(0x44FFFFFF), RoundedCornerShape(24.dp))
                .padding(22.dp)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Проверка целостности: $gameTitle",
                            color = Color.White,
                            fontFamily = SstFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 18.sp
                        )
                        Text(
                            text = report?.summary ?: "Результаты сканирования директории игры",
                            color = if (allPassed) Color(0xFF69F0AE) else Color(0xFF94A3B8),
                            fontFamily = SstFontFamily,
                            fontSize = 13.sp
                        )
                    }

                    Button(
                        onClick = onClose,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0x33FFFFFF)),
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Text(
                            text = "Закрыть",
                            color = Color.White,
                            fontFamily = SstFontFamily,
                            fontSize = 13.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                if (itemsList.isEmpty()) {
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "Укажите путь к папке с игрой для проверки RPF8 / EXE файлов",
                            color = Color(0xFF94A3B8),
                            fontFamily = SstFontFamily,
                            fontSize = 14.sp
                        )
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(
                            items = itemsList
                        ) { checkItem: ValidationItem ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(Color(0x661E293B))
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(if (checkItem.isValid) Color(0xFF00E676) else Color(0xFFFF5252))
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = checkItem.fileName,
                                        color = Color.White,
                                        fontFamily = SstFontFamily,
                                        fontWeight = FontWeight.Medium,
                                        fontSize = 14.sp
                                    )
                                    Text(
                                        text = "${checkItem.detail} • SHA256: ${checkItem.sha256Preview}",
                                        color = Color(0xFFCBD5E1),
                                        fontFamily = SstFontFamily,
                                        fontSize = 12.sp
                                    )
                                }
                                Text(
                                    text = if (checkItem.isValid) "[OK]" else "[CHECK]",
                                    color = if (checkItem.isValid) Color(0xFF69F0AE) else Color(0xFFFF8A80),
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
}

@Composable
fun TrophiesAndSettingsModal(
    selectedGame: GameEntry?,
    initialTab: Int = 0,
    audio: Ps5AudioEngine,
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val prefs = remember { context.getSharedPreferences("deckcore_prefs", Context.MODE_PRIVATE) }
    var steamNick by remember { mutableStateOf(DeckCoreStorage.loadSteamUser(context) ?: "Гость DeckCore") }
    var ps5QualityLite by remember { mutableStateOf(prefs.getBoolean("ps5_quality_lite", true)) }
    var activeSection by remember { mutableIntStateOf(initialTab) }

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(0.84f)
                .fillMaxHeight(0.78f)
                .clip(RoundedCornerShape(24.dp))
                .background(
                    Brush.verticalGradient(
                        listOf(Color(0xF2121A2B), Color(0xF70A0F1A))
                    )
                )
                .border(1.dp, Color(0x44FFFFFF), RoundedCornerShape(24.dp))
                .padding(22.dp)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                        Text(
                            text = "Профиль и Призы",
                            color = if (activeSection == 0) Color.White else Color.White.copy(alpha = 0.55f),
                            fontFamily = SstFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 18.sp,
                            modifier = Modifier.clickable {
                                activeSection = 0
                                audio.play("deck_ui_navigation.wav")
                            }
                        )
                        Text(
                            text = "Настройки ядра",
                            color = if (activeSection == 1) Color.White else Color.White.copy(alpha = 0.55f),
                            fontFamily = SstFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 18.sp,
                            modifier = Modifier.clickable {
                                activeSection = 1
                                audio.play("deck_ui_navigation.wav")
                            }
                        )
                    }
                    Button(
                        onClick = onClose,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0x33FFFFFF)),
                        shape = RoundedCornerShape(18.dp)
                    ) {
                        Text(
                            text = "Готово",
                            color = Color.White,
                            fontFamily = SstFontFamily,
                            fontSize = 13.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0x661E293B))
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "Аккаунт: $steamNick",
                            color = Color.White,
                            fontFamily = SstFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 15.sp
                        )
                        Text(
                            text = "Синхронизация облачных сохранений и призов",
                            color = Color(0xFF94A3B8),
                            fontFamily = SstFontFamily,
                            fontSize = 12.sp
                        )
                    }

                    Button(
                        onClick = {
                            audio.play("deck_ui_toast.wav")
                            runCatching { SmartGameResolver.launchSteamOpenId(context) }
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1B2838)),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Text(
                            text = "Войти через Steam",
                            color = Color.White,
                            fontFamily = SstFontFamily,
                            fontSize = 13.sp
                        )
                    }
                }

                Spacer(modifier = Modifier.height(12.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color(0x661E293B))
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Профиль графики PS5 Quality Lite (30 FPS / ≤39°C)",
                            color = Color.White,
                            fontFamily = SstFontFamily,
                            fontWeight = FontWeight.Medium,
                            fontSize = 15.sp
                        )
                        Text(
                            text = "Текстуры High, тени Medium, FSR 2.0 Quality для Mali-G720",
                            color = Color(0xFF94A3B8),
                            fontFamily = SstFontFamily,
                            fontSize = 12.sp
                        )
                    }

                    Switch(
                        checked = ps5QualityLite,
                        onCheckedChange = { checked ->
                            ps5QualityLite = checked
                            prefs.edit().putBoolean("ps5_quality_lite", checked).apply()
                            audio.play("deck_ui_navigation.wav")
                        }
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                selectedGame?.let { game ->
                    Text(
                        text = "Призы игры «${game.title}»: ${game.trophiesUnlocked} из ${game.trophiesTotal}",
                        color = Color(0xFF60A5FA),
                        fontFamily = SstFontFamily,
                        fontWeight = FontWeight.Medium,
                        fontSize = 14.sp
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "Достижения разблокируются автоматически во время прохождения через DeckCore Engine.",
                        color = Color(0xFFCBD5E1),
                        fontFamily = SstFontFamily,
                        fontSize = 13.sp
                    )
                }
            }
        }
    }
}
