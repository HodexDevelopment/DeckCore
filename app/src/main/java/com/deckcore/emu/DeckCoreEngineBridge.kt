package com.deckcore.emu

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File

@Composable
fun DeckCoreText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.White,
    fontSize: Int = 14,
    fontWeight: FontWeight = FontWeight.Normal,
    isSelected: Boolean = false
) {
    Text(
        text = text,
        color = if (isSelected) Color.White else color,
        fontSize = fontSize.sp,
        fontWeight = if (isSelected) FontWeight.Bold else fontWeight,
        modifier = modifier
    )
}

object DeckCoreEngineBridge {

    fun getSteamNickname(context: Context): String {
        val prefs = context.getSharedPreferences("deckcore_steam_prefs", Context.MODE_PRIVATE)
        return prefs.getString("steam_nickname", "HodexDevelopment") ?: "HodexDevelopment"
    }

    fun launchSteamOpenIdAuth(context: Context) {
        val openIdUrl = "https://steamcommunity.com/openid/login" +
            "?openid.ns=http://specs.openid.net/auth/2.0" +
            "&openid.mode=checkid_setup" +
            "&openid.return_to=https://deckcore.local/auth" +
            "&openid.realm=https://deckcore.local" +
            "&openid.identity=http://specs.openid.net/auth/2.0/identifier_select" +
            "&openid.claimed_id=http://specs.openid.net/auth/2.0/identifier_select"
        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(openIdUrl)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        runCatching { context.startActivity(intent) }
    }

    fun openSteamLogin(context: Context) = launchSteamOpenIdAuth(context)

    fun getSafeSteamCoverUrl(appId: String, primaryUrl: String?): String {
        if (appId == "268910" || appId.contains("cuphead", ignoreCase = true)) {
            return "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/268910/header.jpg"
        }
        if (!primaryUrl.isNullOrBlank() && !primaryUrl.contains("null")) {
            return primaryUrl
        }
        return if (appId.all { it.isDigit() } && appId.isNotEmpty()) {
            "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/$appId/header.jpg"
        } else {
            "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/1174180/header.jpg"
        }
    }

    fun resolvePickedExeInfo(context: Context, uri: Uri): Pair<String, String> {
        var displayName = ""
        runCatching {
            context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (nameIdx >= 0 && cursor.moveToFirst()) {
                    displayName = cursor.getString(nameIdx) ?: ""
                }
            }
        }
        val rawPath = uri.path ?: ""
        val cleanPath = when {
            rawPath.contains("/storage/emulated/0/") -> {
                "/storage/emulated/0/" + rawPath.substringAfter("/storage/emulated/0/")
            }
            rawPath.contains("primary:") -> {
                "/storage/emulated/0/" + rawPath.substringAfter("primary:")
            }
            displayName.equals("RDR2.exe", ignoreCase = true) -> {
                "/storage/emulated/0/Games/RDR2/RDR2.exe"
            }
            else -> rawPath.ifBlank { displayName }
        }
        val fileName = displayName.ifBlank { File(cleanPath).name }
        val niceTitle = when {
            fileName.contains("rdr2", ignoreCase = true) || cleanPath.contains("rdr2", ignoreCase = true) ->
                "Red Dead Redemption 2"
            fileName.contains("gta5", ignoreCase = true) || cleanPath.contains("grand theft auto v", ignoreCase = true) ->
                "Grand Theft Auto V"
            fileName.contains("forza", ignoreCase = true) ->
                "Forza Horizon 6"
            fileName.contains("cyberpunk", ignoreCase = true) ->
                "Cyberpunk 2077"
            fileName.contains("witcher3", ignoreCase = true) ->
                "The Witcher 3: Wild Hunt"
            fileName.startsWith("msf:", ignoreCase = true) ->
                "Red Dead Redemption 2"
            else -> fileName.removeSuffix(".exe").removeSuffix(".EXE").ifBlank { "PC Game" }
        }
        val finalPath = if (niceTitle == "Red Dead Redemption 2" && cleanPath.startsWith("msf:")) {
            "/storage/emulated/0/Games/RDR2/RDR2.exe"
        } else {
            cleanPath
        }
        return Pair(niceTitle, finalPath)
    }

    fun resolveGameFromExe(context: Context, uri: Uri): GameEntry {
        val (title, path) = resolvePickedExeInfo(context, uri)
        val appId = when {
            title.contains("Red Dead", ignoreCase = true) -> "1174180"
            title.contains("Grand Theft Auto", ignoreCase = true) -> "271590"
            title.contains("Cyberpunk", ignoreCase = true) -> "1091500"
            title.contains("Witcher 3", ignoreCase = true) -> "292030"
            else -> "1174180"
        }
        return GameEntry(
            id = appId,
            title = title,
            subtitle = "PS5 Quality Lite • Box64 + Vulkan",
            coverUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/$appId/library_600x900.jpg",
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

    fun resolveGameFromExe(context: Context, path: String): GameEntry {
        return resolveGameFromExe(context, Uri.fromFile(File(path)))
    }

    fun applyPs5QualityLiteProfile(exePath: String) {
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
    <particleQuality>kSettingLevel_Medium</particleQuality>
    <waterQuality>kSettingLevel_Low</waterQuality>
    <volumetricsQuality>kSettingLevel_Low</volumetricsQuality>
    <lightingQuality>kSettingLevel_Medium</lightingQuality>
    <ambientLightingQuality>kSettingLevel_Medium</ambientLightingQuality>
    <anisotropicFiltering value="4" />
    <taa>kSettingLevel_Medium</taa>
    <fxaaEnabled value="false" />
    <msaa value="0" />
    <graphicsAPI>kSettingAPI_Vulkan</graphicsAPI>
    <resolutionScale value="0.800000" />
  </graphics>
  <advancedGraphics>
    <API>kSettingAPI_Vulkan</API>
    <locked value="true" />
    <asyncComputeEnabled value="true" />
    <transferQueuesEnabled value="true" />
    <shadowSoftShadows>kSettingLevel_Medium</shadowSoftShadows>
    <motionBlur value="false" />
    <motionBlurLimit value="0.000000" />
    <particleLightingQuality>kSettingLevel_Low</particleLightingQuality>
    <waterReflectionQuality>kSettingLevel_Low</waterReflectionQuality>
    <waterRefractionQuality>kSettingLevel_Low</waterRefractionQuality>
    <waterSimulationQuality value="1" />
    <scatteringVolumeQuality>kSettingLevel_Low</scatteringVolumeQuality>
    <volumetricsRaymarchResolutionUnbounded value="false" />
    <terrainShadowQuality>kSettingLevel_Low</terrainShadowQuality>
    <damageModelsDisabled value="false" />
    <decalQuality>kSettingLevel_Medium</decalQuality>
    <grassQuality>kSettingLevel_Low</grassQuality>
    <treeQuality>kSettingLevel_Medium</treeQuality>
    <pedLodBias value="0.000000" />
    <vehicleLodBias value="0.000000" />
    <sharpenIntensity value="0.650000" />
    <treeTessellationEnabled value="false" />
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
    <tripleBuffered value="true" />
    <pauseOnFocusLoss value="false" />
    <constrainMousePointer value="false" />
  </video>
</rage__fwuiSystemSettingsCollection>"""
            systemXml.writeText(xmlContent)
        }
    }

    fun launchGameEngine(context: Context, gameTitle: String, exePath: String) {
        val resolvedExe = if (exePath.isBlank() || exePath.startsWith("msf:")) {
            "/storage/emulated/0/Games/RDR2/RDR2.exe"
        } else {
            exePath
        }
        applyPs5QualityLiteProfile(resolvedExe)
        val intent = Intent(context, DeckCoreEngineActivity::class.java).apply {
            putExtra("GAME_TITLE", gameTitle)
            putExtra("EXE_PATH", resolvedExe)
            putExtra("PROFILE", "PS5_QUALITY_LITE")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        context.startActivity(intent)
    }
}
