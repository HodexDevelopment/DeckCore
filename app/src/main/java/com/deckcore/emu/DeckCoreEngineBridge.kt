package com.deckcore.emu

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import java.io.File

@Composable
fun DeckCoreText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontWeight: FontWeight? = null,
    fontFamily: FontFamily? = null,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    style: TextStyle = LocalTextStyle.current,
    isSelected: Boolean = false
) {
    Text(
        text = text,
        modifier = modifier,
        color = color,
        fontSize = fontSize,
        fontWeight = fontWeight,
        fontFamily = fontFamily,
        maxLines = maxLines,
        overflow = overflow,
        style = style
    )
}

object DeckCoreEngineBridge {

    private const val PREFS_NAME = "deckcore_steam_prefs"
    private const val KEY_STEAM_NICK = "steam_nickname"

    fun getSteamNickname(context: Context): String? {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getString(KEY_STEAM_NICK, null)
    }

    fun saveSteamNickname(context: Context, nickname: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_STEAM_NICK, nickname)
            .apply()
    }

    fun openSteamLogin(context: Context) {
        launchSteamOpenIdAuth(context)
    }

    fun launchSteamOpenIdAuth(context: Context) {
        val url = "https://steamcommunity.com/openid/login" +
            "?openid.ns=http://specs.openid.net/auth/2.0" +
            "&openid.mode=checkid_setup" +
            "&openid.return_to=https://deckcore.local/auth" +
            "&openid.realm=https://deckcore.local" +
            "&openid.identity=http://specs.openid.net/auth/2.0/identifier_select" +
            "&openid.claimed_id=http://specs.openid.net/auth/2.0/identifier_select"
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            })
        }
    }

    fun getSafeSteamCoverUrl(appId: String): String {
        return when (appId) {
            "268910", "1117850" -> "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/$appId/header.jpg"
            else -> "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/$appId/library_600x900.jpg"
        }
    }

    fun resolvePickedExeInfo(context: Context, uri: Uri): Pair<String, String> {
        var displayName = ""
        runCatching {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val nameIndex = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (nameIndex >= 0 && cursor.moveToFirst()) {
                    displayName = cursor.getString(nameIndex) ?: ""
                }
            }
        }
        val rawPath = uri.path ?: ""
        val cleanPath = when {
            rawPath.contains("/storage/emulated/0/") ->
                rawPath.substring(rawPath.indexOf("/storage/emulated/0/"))
            rawPath.contains("primary:") ->
                "/storage/emulated/0/" + rawPath.substringAfter("primary:")
            displayName.equals("RDR2.exe", ignoreCase = true) ->
                "/storage/emulated/0/Games/RDR2/RDR2.exe"
            else -> rawPath
        }
        val fileName = displayName.ifBlank { File(cleanPath).name }
        val prettyTitle = when {
            fileName.contains("rdr2", ignoreCase = true) || cleanPath.contains("RDR2", ignoreCase = true) ->
                "Red Dead Redemption 2"
            fileName.contains("gta5", ignoreCase = true) || fileName.contains("playgtav", ignoreCase = true) ->
                "Grand Theft Auto V"
            fileName.contains("forza", ignoreCase = true) ->
                "Forza Horizon 6"
            fileName.contains("cyberpunk", ignoreCase = true) ->
                "Cyberpunk 2077"
            fileName.contains("cuphead", ignoreCase = true) ->
                "Cuphead"
            else -> fileName.removeSuffix(".exe").removeSuffix(".EXE").ifBlank { "PC Game" }
        }
        return Pair(prettyTitle, cleanPath)
    }

    fun resolveGameFromExe(context: Context, uri: Uri): GameEntry {
        val (title, path) = resolvePickedExeInfo(context, uri)
        return buildGameEntry(title, path)
    }

    fun resolveGameFromExe(context: Context, path: String): GameEntry {
        val fileName = File(path).name
        val title = when {
            fileName.contains("rdr2", ignoreCase = true) || path.contains("RDR2", ignoreCase = true) ->
                "Red Dead Redemption 2"
            fileName.contains("gta5", ignoreCase = true) || fileName.contains("playgtav", ignoreCase = true) ->
                "Grand Theft Auto V"
            else -> fileName.removeSuffix(".exe").removeSuffix(".EXE").ifBlank { "PC Game" }
        }
        return buildGameEntry(title, path)
    }

    private fun buildGameEntry(title: String, path: String): GameEntry {
        val appId = when {
            title.contains("Red Dead Redemption 2", ignoreCase = true) -> "1174180"
            title.contains("Grand Theft Auto V", ignoreCase = true) -> "271590"
            title.contains("Cyberpunk 2077", ignoreCase = true) -> "1091500"
            title.contains("Cuphead", ignoreCase = true) -> "268910"
            else -> "1174180"
        }
        return GameEntry(
            id = appId,
            title = title,
            subtitle = "Профиль PS5 Quality Lite • 30 FPS",
            coverUrl = getSafeSteamCoverUrl(appId),
            heroUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/$appId/library_hero.jpg",
            exePath = path,
            storyPercent = 0,
            currentChapter = "Готово к запуску",
            trophiesUnlocked = 0,
            trophiesTotal = 44,
            playTimeHours = "0.0 ч",
            trophies = emptyList()
        )
    }

    fun applyPs5QualityLiteProfile() {
        runCatching {
            val settingsDir = File("/storage/emulated/0/Documents/Rockstar Games/Red Dead Redemption 2/Settings")
            if (!settingsDir.exists()) settingsDir.mkdirs()
            val systemXml = File(settingsDir, "system.xml")
            val xmlContent = """<?xml version="1.0" encoding="UTF-8"?>
<rage__fwuiSystemSettingsCollection>
  <version value="37" />
  <configSource>kSettingsConfig_Auto</configSource>
  <graphics>
    <tessellation>kSettingLevel_Low</tessellation>
    <shadowQuality>kSettingLevel_Medium</shadowQuality>
    <farShadowQuality>kSettingLevel_Low</farShadowQuality>
    <reflectionQuality>kSettingLevel_Low</reflectionQuality>
    <mirrorQuality>kSettingLevel_Low</mirrorQuality>
    <ssao>kSettingLevel_Medium</ssao>
    <textureQuality>kSettingLevel_High</textureQuality>
    <particleQuality>kSettingLevel_Low</particleQuality>
    <waterQuality>kSettingLevel_Low</waterQuality>
    <volumetricsQuality>kSettingLevel_Low</volumetricsQuality>
    <lightingQuality>kSettingLevel_Medium</lightingQuality>
    <ambientLightingQuality>kSettingLevel_Medium</ambientLightingQuality>
    <taa>kSettingLevel_Medium</taa>
    <fxaaEnabled value="false" />
    <msaa value="0" />
    <graphicsAPI>kSettingAPI_Vulkan</graphicsAPI>
    <maxFrameRate value="30" />
    <fsr2Quality>kSettingLevel_Medium</fsr2Quality>
  </graphics>
  <video>
    <adapterIndex value="0" />
    <outputIndex value="0" />
    <resolutionIndex value="0" />
    <screenWidth value="1280" />
    <screenHeight value="720" />
    <refreshRateIndex value="0" />
    <refreshRateNumerator value="30" />
    <refreshRateDenominator value="1" />
    <windowed value="0" />
    <vSync value="1" />
    <tripleBuffered value="false" />
    <pauseOnFocusLoss value="false" />
    <constrainMousePointer value="false" />
  </video>
</rage__fwuiSystemSettingsCollection>"""
            systemXml.writeText(xmlContent)
        }
    }

    fun launchGameEngine(context: Context, gameTitle: String, exePath: String) {
        if (exePath.contains("RDR2", ignoreCase = true) || gameTitle.contains("Red Dead", ignoreCase = true)) {
            applyPs5QualityLiteProfile()
        }
        val intent = Intent(context, DeckCoreEngineActivity::class.java).apply {
            putExtra("GAME_TITLE", gameTitle)
            putExtra("EXE_PATH", exePath)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }
}
