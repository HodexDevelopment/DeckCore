package com.deckcore.emu

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
    val exeDefaultPath: String,
    val presetTag: String
)

@Composable
fun LiveSteamCatalogTab(
    audio: Ps5AudioEngine,
    existingIds: Set<String>,
    onAddGame: (GameEntry) -> Unit
) {
    val items = remember {
        listOf(
            CatalogItem(
                id = "1174180",
                title = "Red Dead Redemption 2",
                subtitle = "Rockstar Games • Профиль PS5 Quality Lite (30 FPS)",
                coverUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/1174180/library_600x900.jpg",
                heroUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/1174180/library_hero.jpg",
                exeDefaultPath = "/storage/emulated/0/Games/RDR2/RDR2.exe",
                presetTag = "Vulkan • Mali-G720"
            ),
            CatalogItem(
                id = "268910",
                title = "Cuphead",
                subtitle = "Studio MDHR • Идеально 60 FPS на Dimensity 8400 Ultra",
                coverUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/268910/header.jpg",
                heroUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/268910/library_hero.jpg",
                exeDefaultPath = "/storage/emulated/0/Games/Cuphead/Cuphead.exe",
                presetTag = "DirectX 11 • 60 FPS"
            ),
            CatalogItem(
                id = "271590",
                title = "Grand Theft Auto V",
                subtitle = "Rockstar North • Vulkan / DXVK-Sarek (30–45 FPS)",
                coverUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/271590/library_600x900.jpg",
                heroUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/271590/library_hero.jpg",
                exeDefaultPath = "/storage/emulated/0/Games/GTAV/GTA5.exe",
                presetTag = "RAGE Engine • Vulkan"
            )
        )
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(3),
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 36.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        items(items) { item ->
            val alreadyAdded = existingIds.contains(item.id)
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color(0xCC111722),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f))
            ) {
                Column(modifier = Modifier.padding(12.dp)) {
                    AsyncImage(
                        model = item.coverUrl,
                        contentDescription = item.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(110.dp)
                            .clip(RoundedCornerShape(6.dp))
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = item.title,
                        color = Color.White,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = item.presetTag,
                        color = Color(0xFF60A5FA),
                        fontSize = 11.sp
                    )
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = {
                            if (!alreadyAdded) {
                                audio.playClick()
                                onAddGame(
                                    GameEntry(
                                        id = item.id,
                                        title = item.title,
                                        subtitle = item.subtitle,
                                        coverUrl = item.coverUrl,
                                        heroUrl = item.heroUrl,
                                        exePath = item.exeDefaultPath,
                                        storyPercent = 0,
                                        currentChapter = "Готово к запуску",
                                        trophiesUnlocked = 0,
                                        trophiesTotal = 40,
                                        playTimeHours = "0.0 ч",
                                        trophies = emptyList()
                                    )
                                )
                            }
                        },
                        enabled = !alreadyAdded,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = Color.Black,
                            disabledContainerColor = Color.White.copy(alpha = 0.16f),
                            disabledContentColor = Color.White.copy(alpha = 0.65f)
                        ),
                        shape = CircleShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(34.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp)
                    ) {
                        Text(
                            text = if (alreadyAdded) "В библиотеке" else "Добавить пакет",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CommunityForumTab() {
    val posts = remember {
        listOf(
            Triple("Arthur_Omsk55 • Poco X7 Pro (8 ГБ)", "RDR2 • Профиль PS5 Quality Lite", "Пролог в Колтере идёт ровными 30 FPS в Vulkan, температура батареи 37.8°C. Главное — не трогать объёмный туман выше Medium."),
            Triple("MaliVulkanDev • Dimensity 8400 Ultra", "Оптимизация RPF8 и шейдерного кэша", "Флаг -ignorepipelinecache убирает статтеры при первой компиляции шейдеров на Mali-G720."),
            Triple("CupheadRunner • Android 15", "Cuphead + DLC на DeckCore", "Стабильные 60 кадров без единой просадки, расход 6% заряда за час игры.")
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 36.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        items(posts) { (author, tag, body) ->
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color(0xCC111722),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(author, color = Color.White, fontWeight = FontWeight.Medium, fontSize = 14.sp)
                        Text(tag, color = Color(0xFF60A5FA), fontSize = 12.sp)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text(body, color = Color.White.copy(alpha = 0.85f), fontSize = 13.sp)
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
    val report = remember(game.exePath) {
        GameIntegrityValidator.validate(game.exePath)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.78f))
            .clickable { onDismiss() },
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = Color(0xF0111722),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
            modifier = Modifier
                .width(560.dp)
                .heightIn(max = 340.dp)
                .clickable(enabled = false) {}
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Проверка целостности: ${game.title}",
                        color = Color.White,
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Text(
                        text = if (report.allPassed) "ВСЕ ФАЙЛЫ ЦЕЛЫ" else "ТРЕБУЕТСЯ ВНИМАНИЕ",
                        color = if (report.allPassed) Color(0xFF4ADE80) else Color(0xFFFBBF24),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.height(12.dp))
                LazyColumn(
                    modifier = Modifier.weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(report.items) { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color.White.copy(alpha = 0.05f), RoundedCornerShape(6.dp))
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.fileName, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                Text(item.detail, color = Color.White.copy(alpha = 0.65f), fontSize = 11.sp)
                            }
                            Text(
                                text = if (item.isValid) "[OK]" else "[!]",
                                color = if (item.isValid) Color(0xFF4ADE80) else Color(0xFFF87171),
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Button(
                    onClick = onDismiss,
                    colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
                    shape = CircleShape,
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text("Закрыть", fontWeight = FontWeight.Medium)
                }
            }
        }
    }
}

@Composable
fun TrophiesAndSettingsModal(
    title: String,
    game: GameEntry,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val steamUser = remember { DeckCoreStorage.getSteamUser(context) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.78f))
            .clickable { onDismiss() },
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = Color(0xF0111722),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
            modifier = Modifier
                .width(520.dp)
                .clickable(enabled = false) {}
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text(title, color = Color.White, fontSize = 18.sp, fontWeight = FontWeight.Medium)
                Spacer(Modifier.height(10.dp))
                Text(
                    text = "Профиль графики: PS5 Quality Lite (Текстуры High, Свет/Тени Medium, FSR 2.0 Quality, 30 FPS Lock, термопорог ≤39°C)",
                    color = Color(0xFF93C5FD),
                    fontSize = 13.sp
                )
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "Призы (${game.title}): ${game.trophiesUnlocked} / ${game.trophiesTotal} — достижения разблокируются автоматически во время прохождения.",
                    color = Color.White.copy(alpha = 0.85f),
                    fontSize = 13.sp
                )
                Spacer(Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = {
                            val authUrl = "https://steamcommunity.com/openid/login?openid.ns=http://specs.openid.net/auth/2.0&openid.mode=checkid_setup&openid.return_to=https://deckcore.emu/auth&openid.realm=https://deckcore.emu&openid.identity=http://specs.openid.net/auth/2.0/identifier_select&openid.claimed_id=http://specs.openid.net/auth/2.0/identifier_select"
                            runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(authUrl))) }
                        },
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
                        shape = CircleShape
                    ) {
                        Text(
                            text = if (steamUser != null) "Steam: $steamUser" else "Войти через Steam OpenID",
                            color = Color.White,
                            fontSize = 12.sp
                        )
                    }
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = Color.White, contentColor = Color.Black),
                        shape = CircleShape
                    ) {
                        Text("Готово", fontWeight = FontWeight.Medium)
                    }
                }
            }
        }
    }
}
