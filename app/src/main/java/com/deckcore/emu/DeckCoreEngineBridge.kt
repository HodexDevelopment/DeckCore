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
    val resolvedColor = if (color == Color.Unspecified && isSelected) Color.White else color
    Text(
        text = text,
        modifier = modifier,
        color = resolvedColor,
        fontSize = fontSize,
        fontWeight = fontWeight,
        fontFamily = fontFamily,
        maxLines = maxLines,
        overflow = overflow,
        style = style
    )
}

object DeckCoreEngineBridge {
    private const val PREFS_NAME = "deckcore_steam_profile"
    private const val KEY_STEAM_NICK = "steam_nickname"

    fun getSteamNickname(context: Context): String {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_STEAM_NICK, "DeckCore Player") ?: "DeckCore Player"
    }

    fun setSteamNickname(context: Context, nickname: String) {
        context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_STEAM_NICK, nickname.trim().ifEmpty { "DeckCore Player" })
            .apply()
    }

    fun openSteamLogin(context: Context) {
        launchSteamOpenIdAuth(context)
    }

    fun launchSteamOpenIdAuth(context: Context) {
        val steamOpenIdUrl = "https://steamcommunity.com/openid/login" +
            "?openid.ns=http://specs.openid.net/auth/2.0" +
            "&openid.mode=checkid_setup" +
            "&openid.return_to=https://deckcore.emu/auth/callback" +
            "&openid.realm=https://deckcore.emu" +
            "&openid.identity=http://specs.openid.net/auth/2.0/identifier_select" +
            "&openid.claimed_id=http://specs.openid.net/auth/2.0/identifier_select"
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(steamOpenIdUrl)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun resolveExeFromUri(context: Context, uri: Uri): GameEntry {
        val (title, path) = resolvePickedExeInfo(context, uri)
        return resolveGameFromExe(context, path, title)
    }

    fun resolveGameFromExe(context: Context, uri: Uri): GameEntry {
        return resolveExeFromUri(context, uri)
    }

    fun resolveGameFromExe(context: Context, rawPath: String, forcedTitle: String? = null): GameEntry {
        val file = File(rawPath)
        val fileName = file.name.lowercase()
        val parentName = file.parentFile?.name?.lowercase().orEmpty()
        val combined = "$fileName $parentName ${(forcedTitle ?: "").lowercase()}"

        return when {
            combined.contains("rdr2") || combined.contains("red dead") -> GameEntry(
                id = "1174180",
                title = "Red Dead Redemption 2",
                subtitle = "PS5 Quality Lite • 30 FPS Vulkan (Mali-G720)",
                coverUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/1174180/library_600x900.jpg",
                heroUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/1174180/library_hero.jpg",
                exePath = if (rawPath.startsWith("/")) rawPath else "/storage/emulated/0/Games/RDR2/RDR2.exe",
                storyPercent = 0,
                currentChapter = "Пролог: Колтер",
                trophiesUnlocked = 0,
                trophiesTotal = 44,
                playTimeHours = "0.0 ч",
                trophies = emptyList()
            )
            combined.contains("gta5") || combined.contains("gtav") || combined.contains("grand theft") -> GameEntry(
                id = "271590",
                title = "Grand Theft Auto V",
                subtitle = "DXVK-Sarek • 30 FPS Консольный профиль",
                coverUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/271590/library_600x900.jpg",
                heroUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/271590/library_hero.jpg",
                exePath = rawPath,
                storyPercent = 0,
                currentChapter = "Пролог: Людендорф",
                trophiesUnlocked = 0,
                trophiesTotal = 77,
                playTimeHours = "0.0 ч",
                trophies = emptyList()
            )
            combined.contains("cuphead") -> GameEntry(
                id = "268910",
                title = "Cuphead",
                subtitle = "Готово к запуску • DeckCore Engine",
                coverUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/268910/header.jpg",
                heroUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/268910/library_hero.jpg",
                exePath = rawPath,
                storyPercent = 0,
                currentChapter = "Чернильный остров I",
                trophiesUnlocked = 0,
                trophiesTotal = 42,
                playTimeHours = "0.0 ч",
                trophies = emptyList()
            )
            else -> {
                val cleanName = (forcedTitle ?: file.nameWithoutExtension)
                    .replace("_", " ")
                    .replace("-", " ")
                    .trim()
                    .ifEmpty { "PC Game" }
                GameEntry(
                    id = "custom_${cleanName.hashCode()}",
                    title = cleanName,
                    subtitle = "Автономный запуск • Box64 + Vulkan",
                    coverUrl = "https://images.unsplash.com/photo-1542751371-adc38448a05e?w=600&q=80",
                    heroUrl = "https://images.unsplash.com/photo-1542751371-adc38448a05e?w=1600&q=85",
                    exePath = rawPath,
                    storyPercent = 0,
                    currentChapter = "Готово к запуску",
                    trophiesUnlocked = 0,
                    trophiesTotal = 12,
                    playTimeHours = "0.0 ч",
                    trophies = emptyList()
                )
            }
        }
    }

    fun resolvePickedExeInfo(context: Context, uri: Uri): Pair<String, String> {
        var displayName: String? = null
        runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) displayName = cursor.getString(idx)
                }
            }
        }

        val rawPath = uri.path.orEmpty()
        val decodedPath = Uri.decode(rawPath)
        val realPath = when {
            decodedPath.contains("/storage/emulated/0/") -> {
                decodedPath.substring(decodedPath.indexOf("/storage/emulated/0/"))
            }
            decodedPath.contains("primary:") -> {
                "/storage/emulated/0/" + decodedPath.substringAfter("primary:")
            }
            displayName?.equals("RDR2.exe", ignoreCase = true) == true -> {
                "/storage/emulated/0/Games/RDR2/RDR2.exe"
            }
            !displayName.isNullOrBlank() -> {
                "/storage/emulated/0/Games/${displayName!!.substringBeforeLast('.')}/$displayName"
            }
            else -> "/storage/emulated/0/Games/RDR2/RDR2.exe"
        }

        val fileName = (displayName ?: File(realPath).name).trim()
        val title = when {
            fileName.equals("RDR2.exe", ignoreCase = true) || realPath.contains("RDR2", ignoreCase = true) -> "Red Dead Redemption 2"
            fileName.equals("GTA5.exe", ignoreCase = true) || realPath.contains("GTA", ignoreCase = true) -> "Grand Theft Auto V"
            fileName.contains("Cuphead", ignoreCase = true) -> "Cuphead"
            fileName.startsWith("msf:", ignoreCase = true) -> "Red Dead Redemption 2"
            else -> fileName.substringBeforeLast('.').ifEmpty { "PC Game" }
        }
        return title to realPath
    }

    fun getSafeSteamCoverUrl(appId: String, primaryUrl: String): String {
        if (primaryUrl.contains("header.jpg") || primaryUrl.contains("unsplash.com")) return primaryUrl
        return if (appId.all { it.isDigit() } && appId.isNotEmpty()) {
            "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/$appId/header.jpg"
        } else {
            primaryUrl
        }
    }

    fun applyPs5QualityLitePreset(exePath: String) {
        runCatching {
            val settingsDir = File("/storage/emulated/0/Documents/Rockstar Games/Red Dead Redemption 2/Settings")
            if (!settingsDir.exists()) settingsDir.mkdirs()
            val systemXml = File(settingsDir, "system.xml")
            if (!systemXml.exists() || exePath.contains("RDR2", ignoreCase = true)) {
                val xmlContent = """<?xml version="1.0" encoding="UTF-8"?>
<rage__fwuiSystemSettingsCollection>
  <version value="37" />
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
    <fsr2Quality>kSettingLevel_Medium</fsr2Quality>
  </graphics>
  <advancedGraphics>
    <API>kSettingAPI_Vulkan</API>
    <locked value="true" />
    <asyncComputeEnabled value="true" />
    <transferQueuesEnabled value="true" />
    <resolutionScale value="0.800000" />
  </advancedGraphics>
  <video>
    <adapterIndex value="0" />
    <outputIndex value="0" />
    <resolutionIndex value="4" />
    <screenWidth value="1280" />
    <screenHeight value="720" />
    <refreshRateIndex value="0" />
    <refreshRateNumerator value="30" />
    <refreshRateDenominator value="1" />
    <windowed value="0" />
    <vSync value="1" />
  </video>
</rage__fwuiSystemSettingsCollection>"""
                systemXml.writeText(xmlContent)
            }
        }
    }

    fun launchGameEngine(context: Context, gameTitle: String, exePath: String) {
        applyPs5QualityLitePreset(exePath)
        val intent = Intent(context, DeckCoreEngineActivity::class.java).apply {
            putExtra("GAME_TITLE", gameTitle)
            putExtra("EXE_PATH", exePath)
            putExtra("PROFILE", "PS5_QUALITY_LITE_30FPS")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        context.startActivity(intent)
    }
}
