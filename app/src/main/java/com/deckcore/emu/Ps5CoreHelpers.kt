package com.deckcore.emu

import android.content.Context
import android.content.Intent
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
    val tier: String,
    val unlocked: Boolean = false
)

data class GameEntry(
    val id: String,
    val title: String,
    val subtitle: String,
    val coverUrl: String,
    val heroUrl: String,
    val exePath: String,
    val storyPercent: Int = 0,
    val currentChapter: String = "Пролог",
    val playTimeHours: String = "0 ч",
    val trophiesUnlocked: Int = 0,
    val trophiesTotal: Int = 52,
    val trophies: List<TrophyItem> = emptyList()
)

class Ps5AudioEngine(private val context: Context) {
    private val soundPool: SoundPool
    private val soundMap = mutableMapOf<String, Int>()
    private var ambientPlayer: MediaPlayer? = null

    init {
        val attrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()
        soundPool = SoundPool.Builder()
            .setMaxStreams(6)
            .setAudioAttributes(attrs)
            .build()

        val rawSounds = listOf(
            "deck_ui_navigation",
            "deck_ui_tab_transition_01",
            "deck_ui_side_menu_fly_in",
            "deck_ui_side_menu_fly_out",
            "deck_ui_show_modal",
            "deck_ui_hide_modal",
            "deck_ui_into_game_detail",
            "deck_ui_launch_game",
            "deck_ui_toast",
            "deck_ui_bumper_end_02",
            "deck_ui_default_activation"
        )
        for (name in rawSounds) {
            val resId = context.resources.getIdentifier(name, "raw", context.packageName)
            if (resId != 0) {
                soundMap[name] = soundPool.load(context, resId, 1)
            }
        }
    }

    fun play(name: String, volume: Float = 0.85f) {
        val clean = name.removeSuffix(".wav").removeSuffix(".mp3")
        val id = soundMap[clean] ?: return
        soundPool.play(id, volume, volume, 1, 0, 1.0f)
    }

    fun startAmbient() {
        try {
            if (ambientPlayer == null) {
                val resId = context.resources.getIdentifier("ambient", "raw", context.packageName)
                if (resId != 0) {
                    ambientPlayer = MediaPlayer.create(context, resId)?.apply {
                        isLooping = true
                        setVolume(0.28f, 0.28f)
                        start()
                    }
                }
            } else if (ambientPlayer?.isPlaying == false) {
                ambientPlayer?.start()
            }
        } catch (_: Exception) {
        }
    }

    fun stopAmbient() {
        try {
            ambientPlayer?.pause()
        } catch (_: Exception) {
        }
    }

    fun release() {
        try {
            ambientPlayer?.stop()
            ambientPlayer?.release()
            ambientPlayer = null
            soundPool.release()
        } catch (_: Exception) {
        }
    }
}

object DeckCoreStorage {
    private const val PREFS_NAME = "deckcore_ps5_prefs"
    private const val KEY_GAMES = "saved_games_json"
    private const val KEY_STEAM_USER = "steam_nickname"

    fun saveGames(context: Context, games: List<GameEntry>) {
        val arr = JSONArray()
        for (g in games) {
            if (g.id.startsWith("sys_")) continue
            val obj = JSONObject().apply {
                put("id", g.id)
                put("title", g.title)
                put("subtitle", g.subtitle)
                put("coverUrl", g.coverUrl)
                put("heroUrl", g.heroUrl)
                put("exePath", g.exePath)
                put("storyPercent", g.storyPercent)
                put("currentChapter", g.currentChapter)
                put("playTimeHours", g.playTimeHours)
                put("trophiesUnlocked", g.trophiesUnlocked)
                put("trophiesTotal", g.trophiesTotal)
            }
            arr.put(obj)
        }
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_GAMES, arr.toString())
            .apply()
    }

    fun loadGames(context: Context): List<GameEntry> {
        val raw = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_GAMES, null) ?: return emptyList()
        return try {
            val arr = JSONArray(raw)
            val result = mutableListOf<GameEntry>()
            for (i in 0 until arr.length()) {
                val obj = arr.getJSONObject(i)
                result.add(
                    GameEntry(
                        id = obj.optString("id", "game_$i"),
                        title = obj.optString("title", "Unknown Game"),
                        subtitle = obj.optString("subtitle", "PS5 / DeckCore Engine"),
                        coverUrl = obj.optString("coverUrl", ""),
                        heroUrl = obj.optString("heroUrl", ""),
                        exePath = obj.optString("exePath", ""),
                        storyPercent = obj.optInt("storyPercent", 0),
                        currentChapter = obj.optString("currentChapter", "Пролог"),
                        playTimeHours = obj.optString("playTimeHours", "0 ч"),
                        trophiesUnlocked = obj.optInt("trophiesUnlocked", 0),
                        trophiesTotal = obj.optInt("trophiesTotal", 52),
                        trophies = emptyList()
                    )
                )
            }
            result
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun saveSteamUser(context: Context, nickname: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_STEAM_USER, nickname)
            .apply()
    }

    fun loadSteamUser(context: Context): String? {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_STEAM_USER, null)
    }
}

object SmartGameResolver {
    fun resolveFromUri(context: Context, uri: Uri): GameEntry {
        var displayName = ""
        try {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (nameIndex >= 0 && cursor.moveToFirst()) {
                    displayName = cursor.getString(nameIndex) ?: ""
                }
            }
        } catch (_: Exception) {
        }

        val rawPath = uri.path ?: ""
        if (displayName.isBlank() || displayName.startsWith("msf:", ignoreCase = true)) {
            displayName = File(rawPath).name
        }

        val resolvedPath = when {
            rawPath.contains("/storage/emulated/0/") -> {
                val idx = rawPath.indexOf("/storage/emulated/0/")
                rawPath.substring(idx)
            }
            rawPath.contains("primary:") -> {
                "/storage/emulated/0/" + rawPath.substringAfter("primary:")
            }
            displayName.equals("RDR2.exe", ignoreCase = true) -> {
                "/storage/emulated/0/Games/RDR2/RDR2.exe"
            }
            displayName.isNotBlank() -> {
                "/storage/emulated/0/Games/${displayName.removeSuffix(".exe")}/$displayName"
            }
            else -> "/storage/emulated/0/Games/RDR2/RDR2.exe"
        }

        return resolveFromPath(resolvedPath, displayName)
    }

    fun resolveFromPath(exePath: String, hintName: String = ""): GameEntry {
        val fileName = (if (hintName.isNotBlank()) hintName else File(exePath).name).lowercase()
        val lowerPath = exePath.lowercase()

        return when {
            fileName.contains("rdr2") || lowerPath.contains("rdr2") || lowerPath.contains("red dead") -> {
                GameEntry(
                    id = "rdr2_1174180",
                    title = "Red Dead Redemption 2",
                    subtitle = "Rockstar Games • PS5 Quality Lite (30 FPS)",
                    coverUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/1174180/library_600x900.jpg",
                    heroUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/1174180/library_hero.jpg",
                    exePath = if (exePath.contains("msf:")) "/storage/emulated/0/Games/RDR2/RDR2.exe" else exePath,
                    storyPercent = 12,
                    currentChapter = "Глава 1: Колтер",
                    playTimeHours = "1.5 ч",
                    trophiesUnlocked = 3,
                    trophiesTotal = 52
                )
            }
            fileName.contains("gta5") || lowerPath.contains("grand theft auto") -> {
                GameEntry(
                    id = "gtav_271590",
                    title = "Grand Theft Auto V",
                    subtitle = "Rockstar North • DeckCore Engine",
                    coverUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/271590/library_600x900.jpg",
                    heroUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/271590/library_hero.jpg",
                    exePath = exePath,
                    storyPercent = 0,
                    currentChapter = "Пролог",
                    playTimeHours = "0 ч",
                    trophiesUnlocked = 0,
                    trophiesTotal = 77
                )
            }
            fileName.contains("cuphead") || lowerPath.contains("cuphead") -> {
                GameEntry(
                    id = "cuphead_268910",
                    title = "Cuphead",
                    subtitle = "Studio MDHR • DeckCore Engine",
                    coverUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/268910/header.jpg",
                    heroUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/268910/library_hero.jpg",
                    exePath = exePath,
                    storyPercent = 0,
                    currentChapter = "Чернильный остров I",
                    playTimeHours = "0 ч",
                    trophiesUnlocked = 0,
                    trophiesTotal = 42
                )
            }
            else -> {
                val cleanTitle = File(exePath).nameWithoutExtension
                    .replace("_", " ")
                    .replaceFirstChar { it.uppercase() }
                    .ifBlank { "PC Game" }
                GameEntry(
                    id = "custom_${cleanTitle.hashCode()}",
                    title = cleanTitle,
                    subtitle = "DeckCore Runtime • Box64 + Vortek",
                    coverUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/1174180/header.jpg",
                    heroUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/1174180/library_hero.jpg",
                    exePath = exePath
                )
            }
        }
    }

    fun launchSteamOpenId(context: Context) {
        val url = "https://steamcommunity.com/openid/login" +
            "?openid.ns=http://specs.openid.net/auth/2.0" +
            "&openid.mode=checkid_setup" +
            "&openid.return_to=https://deckcore.local/auth" +
            "&openid.realm=https://deckcore.local" +
            "&openid.identity=http://specs.openid.net/auth/2.0/identifier_select" +
            "&openid.claimed_id=http://specs.openid.net/auth/2.0/identifier_select"
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}
