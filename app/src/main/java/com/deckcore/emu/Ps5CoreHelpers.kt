package com.deckcore.emu

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

val SstFontFamily = FontFamily(
    Font(R.font.sst_light, FontWeight.Light),
    Font(R.font.sst_light, FontWeight.Normal),
    Font(R.font.sst_medium, FontWeight.Medium),
    Font(R.font.sst_medium, FontWeight.Bold)
)

data class TrophyItem(
    val id: String,
    val title: String,
    val description: String,
    val rarity: String,
    val unlocked: Boolean
)

data class GameEntry(
    val id: String,
    val title: String,
    val subtitle: String,
    val coverUrl: String,
    val heroUrl: String,
    val exePath: String,
    val storyPercent: Int,
    val currentChapter: String,
    val trophiesUnlocked: Int,
    val trophiesTotal: Int,
    val playTimeHours: String,
    val trophies: List<TrophyItem>,
    val musicUrl: String = ""
)

data class StoreEntry(
    val appId: String,
    val title: String,
    val genre: String,
    val sizeInfo: String,
    val coverUrl: String,
    val heroUrl: String
)

class Ps5AudioEngine(private val context: Context) {
    private val soundPool: SoundPool
    private val soundIds = mutableMapOf<String, Int>()
    private var ambientPlayer: MediaPlayer? = null
    private var themePlayer: MediaPlayer? = null
    var sfxEnabled: Boolean = true
    var ambientEnabled: Boolean = true

    init {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        soundPool = SoundPool.Builder()
            .setMaxStreams(6)
            .setAudioAttributes(attrs)
            .build()

        val names = listOf(
            "deck_ui_navigation", "deck_ui_tab_transition_01", "deck_ui_launch_game",
            "deck_ui_show_modal", "deck_ui_hide_modal", "deck_ui_into_game_detail",
            "deck_ui_out_of_game_detail", "deck_ui_toast", "deck_ui_default_activation",
            "deck_ui_side_menu_fly_in", "deck_ui_side_menu_fly_out", "deck_ui_bumper_end_02"
        )
        for (name in names) {
            val resId = context.resources.getIdentifier(name, "raw", context.packageName)
            if (resId != 0) soundIds[name] = soundPool.load(context, resId, 1)
        }
    }

    fun play(name: String) {
        if (!sfxEnabled) return
        val id = soundIds[name] ?: soundIds["deck_ui_navigation"] ?: return
        soundPool.play(id, 0.85f, 0.85f, 1, 0, 1.0f)
    }

    fun startAmbient() {
        if (!ambientEnabled) return
        if (ambientPlayer == null) {
            val resId = context.resources.getIdentifier("ambient", "raw", context.packageName)
            if (resId != 0) {
                ambientPlayer = MediaPlayer.create(context, resId)?.apply {
                    isLooping = true
                    setVolume(0.28f, 0.28f)
                }
            }
        }
        runCatching { if (ambientPlayer?.isPlaying == false) ambientPlayer?.start() }
    }

    fun updateGameTheme(musicUrl: String) {
        if (musicUrl.isBlank()) {
            runCatching { themePlayer?.stop(); themePlayer?.release() }
            themePlayer = null
            if (ambientEnabled) runCatching { ambientPlayer?.setVolume(0.28f, 0.28f); if (ambientPlayer?.isPlaying == false) ambientPlayer?.start() }
            return
        }
        runCatching { ambientPlayer?.setVolume(0.03f, 0.03f) }
    }

    fun pauseAll() {
        runCatching { if (ambientPlayer?.isPlaying == true) ambientPlayer?.pause() }
        runCatching { if (themePlayer?.isPlaying == true) themePlayer?.pause() }
    }

    fun release() {
        runCatching { soundPool.release() }
        runCatching { ambientPlayer?.release() }
        runCatching { themePlayer?.release() }
    }
}

object DeckCoreStorage {
    private const val PREFS = "deckcore_ps5_prefs"
    private const val KEY_GAMES = "saved_games_v2"
    private const val KEY_STEAM = "steam_nick"

    fun getSteamNickname(context: Context): String =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_STEAM, "") ?: ""

    fun saveSteamNickname(context: Context, nick: String) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_STEAM, nick).apply()
    }

    fun saveGames(context: Context, games: List<GameEntry>) {
        val arr = JSONArray()
        for (g in games) {
            val obj = JSONObject().apply {
                put("id", g.id)
                put("title", g.title)
                put("subtitle", g.subtitle)
                put("coverUrl", g.coverUrl)
                put("heroUrl", g.heroUrl)
                put("exePath", g.exePath)
                put("storyPercent", g.storyPercent)
                put("currentChapter", g.currentChapter)
                put("trophiesUnlocked", g.trophiesUnlocked)
                put("trophiesTotal", g.trophiesTotal)
                put("playTimeHours", g.playTimeHours)
            }
            arr.put(obj)
        }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY_GAMES, arr.toString()).apply()
    }

    fun loadGames(context: Context): List<GameEntry> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY_GAMES, null) ?: return emptyList()
        val list = mutableListOf<GameEntry>()
        runCatching {
            val arr = JSONArray(raw)
            for (i in 0 until arr.length()) {
                val o = arr.getJSONObject(i)
                list.add(
                    GameEntry(
                        id = o.optString("id"),
                        title = o.optString("title"),
                        subtitle = o.optString("subtitle"),
                        coverUrl = o.optString("coverUrl"),
                        heroUrl = o.optString("heroUrl"),
                        exePath = o.optString("exePath"),
                        storyPercent = o.optInt("storyPercent", 0),
                        currentChapter = o.optString("currentChapter", "Готово к запуску"),
                        trophiesUnlocked = o.optInt("trophiesUnlocked", 0),
                        trophiesTotal = o.optInt("trophiesTotal", 40),
                        playTimeHours = o.optString("playTimeHours", "0.0 ч"),
                        trophies = emptyList()
                    )
                )
            }
        }
        return list
    }
}

object SmartGameResolver {
    fun resolveFromUri(context: Context, uri: Uri): GameEntry {
        var displayName = ""
        runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst()) displayName = c.getString(0) ?: ""
            }
        }
        val rawPath = uri.path ?: ""
        val cleanPath = when {
            rawPath.contains("/storage/emulated/0/") -> rawPath.substring(rawPath.indexOf("/storage/emulated/0/"))
            rawPath.contains("primary:") -> "/storage/emulated/0/" + rawPath.substringAfter("primary:")
            displayName.equals("RDR2.exe", ignoreCase = true) -> "/storage/emulated/0/Games/RDR2/RDR2.exe"
            displayName.isNotBlank() -> "/storage/emulated/0/Games/$displayName"
            else -> rawPath
        }
        val fileName = if (displayName.isNotBlank()) displayName else File(cleanPath).name
        return resolveFromPath(cleanPath, fileName)
    }

    fun resolveFromPath(exePath: String, overrideName: String = ""): GameEntry {
        val name = (overrideName.ifBlank { File(exePath).name }).lowercase()
        return when {
            name.contains("rdr2") || exePath.lowercase().contains("rdr2") -> GameEntry(
                id = "1174180",
                title = "Red Dead Redemption 2",
                subtitle = "Сжатый мобильный пакет (~72.5 ГБ) • PS5 Quality Lite",
                coverUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/1174180/library_600x900.jpg",
                heroUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/1174180/library_hero.jpg",
                exePath = if (exePath.contains("msf:")) "/storage/emulated/0/Games/RDR2/RDR2.exe" else exePath,
                storyPercent = 0,
                currentChapter = "Пролог: Колтер",
                trophiesUnlocked = 0,
                trophiesTotal = 51,
                playTimeHours = "0.0 ч",
                trophies = listOf(
                    TrophyItem("rdr_1", "Грязь в грязь", "Завершить главу 1 в Колтере.", "Бронза", false),
                    TrophyItem("rdr_2", "Легенда Дикого Запада", "Открыть все призы Red Dead Redemption 2.", "Платина", false)
                )
            )
            name.contains("gta5") || name.contains("gtav") -> GameEntry(
                id = "271590",
                title = "Grand Theft Auto V",
                subtitle = "Локальная сборка • Vulkan / DXVK",
                coverUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/271590/library_600x900.jpg",
                heroUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/271590/library_hero.jpg",
                exePath = exePath,
                storyPercent = 0,
                currentChapter = "Пролог: Людендорф",
                trophiesUnlocked = 0,
                trophiesTotal = 77,
                playTimeHours = "0.0 ч",
                trophies = emptyList()
            )
            else -> {
                val cleanTitle = File(overrideName.ifBlank { exePath }).nameWithoutExtension
                    .replace("_", " ").replace("-", " ")
                    .ifBlank { "PC Application" }
                GameEntry(
                    id = "local_${cleanTitle.hashCode()}",
                    title = cleanTitle,
                    subtitle = "Локальный исполняемый файл (.exe)",
                    coverUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/1174180/header.jpg",
                    heroUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/1174180/library_hero.jpg",
                    exePath = exePath,
                    storyPercent = 0,
                    currentChapter = "Готово к запуску",
                    trophiesUnlocked = 0,
                    trophiesTotal = 10,
                    playTimeHours = "0.0 ч",
                    trophies = emptyList()
                )
            }
        }
    }
}
