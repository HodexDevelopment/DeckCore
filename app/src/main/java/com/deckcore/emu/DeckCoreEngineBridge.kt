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
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import java.io.File

@Composable
fun DeckCoreText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
    fontSize: TextUnit = TextUnit.Unspecified,
    fontStyle: FontStyle? = null,
    fontWeight: FontWeight? = null,
    fontFamily: FontFamily? = SstFontFamily,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    textDecoration: TextDecoration? = null,
    textAlign: TextAlign? = null,
    lineHeight: TextUnit = TextUnit.Unspecified,
    overflow: TextOverflow = TextOverflow.Clip,
    softWrap: Boolean = true,
    maxLines: Int = Int.MAX_VALUE,
    minLines: Int = 1,
    onTextLayout: (TextLayoutResult) -> Unit = {},
    style: TextStyle = LocalTextStyle.current,
    isSelected: Boolean = false
) {
    Text(
        text = text,
        modifier = modifier,
        color = color,
        fontSize = fontSize,
        fontStyle = fontStyle,
        fontWeight = fontWeight,
        fontFamily = fontFamily,
        letterSpacing = letterSpacing,
        textDecoration = textDecoration,
        textAlign = textAlign,
        lineHeight = lineHeight,
        overflow = overflow,
        softWrap = softWrap,
        maxLines = maxLines,
        minLines = minLines,
        onTextLayout = onTextLayout,
        style = style
    )
}

object DeckCoreEngineBridge {

    private const val PREFS_NAME = "deckcore_prefs"
    private const val KEY_STEAM_NICK = "steam_nickname"

    fun getSteamNickname(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_STEAM_NICK, "HodexPlayer") ?: "HodexPlayer"
    }

    fun openSteamLogin(context: Context) {
        val url = "https://steamcommunity.com/openid/login" +
            "?openid.ns=http://specs.openid.net/auth/2.0" +
            "&openid.mode=checkid_setup" +
            "&openid.return_to=https://deckcore.local/auth" +
            "&openid.realm=https://deckcore.local" +
            "&openid.identity=http://specs.openid.net/auth/2.0/identifier_select" +
            "&openid.claimed_id=http://specs.openid.net/auth/2.0/identifier_select"
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun getSafeSteamCoverUrl(appId: String, preferHero: Boolean = false): String {
        val cleanId = appId.trim()
        if (cleanId.isEmpty() || !cleanId.all { it.isDigit() }) {
            return "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/1174180/library_600x900.jpg"
        }
        return if (preferHero) {
            "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/$cleanId/library_hero.jpg"
        } else {
            "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/$cleanId/header.jpg"
        }
    }

    fun resolvePickedExeInfo(context: Context, uri: Uri): Pair<String, String> {
        var displayName = ""
        runCatching {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (idx >= 0 && cursor.moveToFirst()) {
                    displayName = cursor.getString(idx) ?: ""
                }
            }
        }
        val rawPath = uri.path ?: ""
        val cleanFileName = when {
            displayName.isNotBlank() -> displayName
            rawPath.contains("/") -> rawPath.substringAfterLast("/")
            else -> "RDR2.exe"
        }
        val resolvedPath = when {
            rawPath.startsWith("/storage/") && File(rawPath).exists() -> rawPath
            rawPath.contains(":") -> {
                val sub = rawPath.substringAfter(":")
                val candidate = "/storage/emulated/0/$sub"
                if (File(candidate).exists()) candidate else "/storage/emulated/0/Games/RDR2/$cleanFileName"
            }
            else -> "/storage/emulated/0/Games/RDR2/$cleanFileName"
        }
        val title = mapExeToGameTitle(cleanFileName, resolvedPath)
        return Pair(title, resolvedPath)
    }

    fun resolveGameFromExe(context: Context, uri: Uri): GameEntry {
        val (title, path) = resolvePickedExeInfo(context, uri)
        return buildGameEntry(title, path)
    }

    fun resolveGameFromExe(context: Context, filePath: String): GameEntry {
        val fileName = filePath.substringAfterLast("/")
        val title = mapExeToGameTitle(fileName, filePath)
        return buildGameEntry(title, filePath)
    }

    private fun mapExeToGameTitle(fileName: String, fullPath: String): String {
        val lower = (fileName + " " + fullPath).lowercase()
        return when {
            lower.contains("rdr2") || lower.contains("red dead") -> "Red Dead Redemption 2"
            lower.contains("gta5") || lower.contains("gtav") || lower.contains("grand theft auto v") -> "Grand Theft Auto V"
            lower.contains("gta4") || lower.contains("gtaiv") -> "Grand Theft Auto IV"
            lower.contains("cyberpunk") -> "Cyberpunk 2077"
            lower.contains("witcher3") -> "The Witcher 3: Wild Hunt"
            lower.contains("forza") -> "Forza Horizon 6"
            lower.contains("cuphead") -> "Cuphead"
            else -> fileName.substringBeforeLast(".").ifBlank { "PC Game" }
        }
    }

    private fun buildGameEntry(title: String, exePath: String): GameEntry {
        val lower = title.lowercase()
        val appId = when {
            lower.contains("red dead") -> "1174180"
            lower.contains("grand theft auto v") -> "271590"
            lower.contains("grand theft auto iv") -> "12210"
            lower.contains("cyberpunk") -> "1091500"
            lower.contains("witcher 3") -> "292030"
            lower.contains("cuphead") -> "268910"
            else -> "1174180"
        }
        val cover = if (appId == "268910") {
            "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/268910/header.jpg"
        } else {
            "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/$appId/library_600x900.jpg"
        }
        return GameEntry(
            id = appId,
            title = title,
            subtitle = "PS5 Quality Lite • 30 FPS (Mali-G720)",
            coverUrl = cover,
            heroUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/$appId/library_hero.jpg",
            exePath = exePath,
            storyPercent = 0,
            currentChapter = "Пролог: Колтер",
            trophiesUnlocked = 0,
            trophiesTotal = 44,
            playTimeHours = "0.0 ч",
            trophies = emptyList()
        )
    }

    fun applyPs5QualityLitePreset(exePath: String) {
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
    <fsr2Enabled value="true" />
    <fsr2Mode>kSettingFsr2_Quality</fsr2Mode>
    <maxFrameRate value="30" />
    <API>kSettingAPI_Vulkan</API>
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
  </video>
</rage__fwuiSystemSettingsCollection>
"""
            systemXml.writeText(xmlContent)
        }
    }

    fun launchGameEngine(context: Context, game: GameEntry) {
        applyPs5QualityLitePreset(game.exePath)
        val intent = Intent(context, DeckCoreEngineActivity::class.java).apply {
            putExtra("GAME_TITLE", game.title)
            putExtra("EXE_PATH", game.exePath)
            putExtra("PROFILE", "PS5_QUALITY_LITE")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        context.startActivity(intent)
    }

    fun launchGameEngine(context: Context, title: String, exePath: String) {
        applyPs5QualityLitePreset(exePath)
        val intent = Intent(context, DeckCoreEngineActivity::class.java).apply {
            putExtra("GAME_TITLE", title)
            putExtra("EXE_PATH", exePath)
            putExtra("PROFILE", "PS5_QUALITY_LITE")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        context.startActivity(intent)
    }
}
