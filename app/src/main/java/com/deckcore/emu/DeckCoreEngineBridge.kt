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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.io.File

data class PickedExeInfo(
    val displayTitle: String,
    val realPath: String,
    val steamAppId: String,
    val coverUrl: String,
    val heroUrl: String
)

object DeckCoreEngineBridge {

    fun launchGameEngine(context: Context, game: GameEntry) {
        applyPs5QualityLiteProfile(game.exePath)
        DeckCoreEngineActivity.launch(context, game.title, game.exePath)
    }

    fun launchGameEngine(context: Context, title: String, exePath: String) {
        applyPs5QualityLiteProfile(exePath)
        DeckCoreEngineActivity.launch(context, title, exePath)
    }

    fun resolvePickedExeInfo(context: Context, uri: Uri): PickedExeInfo {
        var fileName = ""
        runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) fileName = cursor.getString(idx) ?: ""
                }
            }
        }
        val rawPath = uri.path ?: ""
        if (fileName.isBlank() || fileName.startsWith("msf:", ignoreCase = true)) {
            fileName = rawPath.substringAfterLast('/').substringAfterLast(':')
        }
        val cleanBaseName = fileName.removeSuffix(".exe").removeSuffix(".EXE").trim()
        val lower = (cleanBaseName + " " + rawPath).lowercase()

        val realPath = when {
            rawPath.contains("/storage/emulated/0/") -> "/storage/emulated/0/" + rawPath.substringAfter("/storage/emulated/0/")
            rawPath.contains("primary:") -> "/storage/emulated/0/" + rawPath.substringAfter("primary:")
            lower.contains("rdr2") -> "/storage/emulated/0/Games/RDR2/RDR2.exe"
            else -> "/storage/emulated/0/Games/$cleanBaseName/$fileName"
        }

        return when {
            lower.contains("rdr2") || lower.contains("red dead") -> PickedExeInfo(
                displayTitle = "Red Dead Redemption 2",
                realPath = realPath,
                steamAppId = "1174180",
                coverUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/1174180/library_600x900.jpg",
                heroUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/1174180/library_hero.jpg"
            )
            lower.contains("gtav") || lower.contains("gta5") || lower.contains("grand theft auto") -> PickedExeInfo(
                displayTitle = "Grand Theft Auto V",
                realPath = realPath,
                steamAppId = "271590",
                coverUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/271590/library_600x900.jpg",
                heroUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/271590/library_hero.jpg"
            )
            lower.contains("forzahorizon6") || lower.contains("forza horizon 6") -> PickedExeInfo(
                displayTitle = "Forza Horizon 6",
                realPath = realPath,
                steamAppId = "2440510",
                coverUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/2440510/header.jpg",
                heroUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/2440510/library_hero.jpg"
            )
            lower.contains("forzahorizon5") || lower.contains("forza horizon 5") -> PickedExeInfo(
                displayTitle = "Forza Horizon 5",
                realPath = realPath,
                steamAppId = "1551360",
                coverUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/1551360/library_600x900.jpg",
                heroUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/1551360/library_hero.jpg"
            )
            lower.contains("cyberpunk") -> PickedExeInfo(
                displayTitle = "Cyberpunk 2077",
                realPath = realPath,
                steamAppId = "1091500",
                coverUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/1091500/library_600x900.jpg",
                heroUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/1091500/library_hero.jpg"
            )
            lower.contains("witcher") -> PickedExeInfo(
                displayTitle = "The Witcher 3: Wild Hunt",
                realPath = realPath,
                steamAppId = "292030",
                coverUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/292030/library_600x900.jpg",
                heroUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/292030/library_hero.jpg"
            )
            lower.contains("cuphead") -> PickedExeInfo(
                displayTitle = "Cuphead",
                realPath = realPath,
                steamAppId = "268910",
                coverUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/268910/header.jpg",
                heroUrl = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/268910/library_hero.jpg"
            )
            else -> {
                val prettyTitle = cleanBaseName.ifBlank { "PC Game" }
                PickedExeInfo(
                    displayTitle = prettyTitle,
                    realPath = realPath,
                    steamAppId = "custom",
                    coverUrl = "https://images.unsplash.com/photo-1542751371-adc38448a05e?w=600&q=80",
                    heroUrl = "https://images.unsplash.com/photo-1542751371-adc38448a05e?w=1600&q=85"
                )
            }
        }
    }

    fun getSafeSteamCoverUrl(appId: String, rawUrl: String): String {
        val cleanId = appId.trim()
        return when {
            cleanId == "268910" || cleanId == "1117850" || rawUrl.contains("1117850") ->
                "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/268910/header.jpg"
            rawUrl.startsWith("http") -> rawUrl
            cleanId.all { it.isDigit() } && cleanId.isNotEmpty() ->
                "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/$cleanId/header.jpg"
            else -> "https://images.unsplash.com/photo-1542751371-adc38448a05e?w=600&q=80"
        }
    }

    fun launchSteamOpenIdAuth(context: Context) {
        val openIdUrl = "https://steamcommunity.com/openid/login" +
            "?openid.ns=http://specs.openid.net/auth/2.0" +
            "&openid.mode=checkid_setup" +
            "&openid.return_to=https://deckcore.app/steam/callback" +
            "&openid.realm=https://deckcore.app" +
            "&openid.identity=http://specs.openid.net/auth/2.0/identifier_select" +
            "&openid.claimed_id=http://specs.openid.net/auth/2.0/identifier_select"
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(openIdUrl)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        }
    }

    fun getSavedSteamNickname(context: Context): String {
        val prefs = context.getSharedPreferences("deckcore_steam_prefs", Context.MODE_PRIVATE)
        return prefs.getString("steam_nickname", "HodexPlayer") ?: "HodexPlayer"
    }

    fun openSteamLogin(context: Context) = launchSteamOpenIdAuth(context)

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
    <reflectionMSAA value="0" />
    <sharpenIntensity value="1.250000" />
    <motionBlur value="false" />
    <fsrEnabled value="true" />
    <fsrMode>kSettingLevel_Quality</fsrMode>
  </graphics>
  <advancedGraphics>
    <API>kSettingAPI_Vulkan</API>
    <locked value="true" />
    <asyncComputeEnabled value="true" />
    <transferQueuesEnabled value="true" />
    <shadowSoftShadows>kSettingLevel_Medium</shadowSoftShadows>
    <particleLightingQuality>kSettingLevel_Low</particleLightingQuality>
    <waterReflectionQuality>kSettingLevel_Low</waterReflectionQuality>
    <waterRefractionQuality>kSettingLevel_Low</waterRefractionQuality>
    <waterSimulationQuality value="1" />
    <scatteringVolumeQuality>kSettingLevel_Low</scatteringVolumeQuality>
    <volumetricsRaymarchResolutionUnclamped value="false" />
    <terrainShadowQuality>kSettingLevel_Low</terrainShadowQuality>
    <damageModelsDisabled value="false" />
    <decalQuality>kSettingLevel_Medium</decalQuality>
    <pedLodBias value="-0.200000" />
    <vehicleLodBias value="-0.200000" />
    <sharpenIntensity value="1.250000" />
    <treeQuality>kSettingLevel_Medium</treeQuality>
    <deepsurfaceQuality>kSettingLevel_Low</deepsurfaceQuality>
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
</rage__fwuiSystemSettingsCollection>
"""
            systemXml.writeText(xmlContent)
        }
    }
}

@Composable
fun DeckCoreText(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = Color.White,
    fontSize: TextUnit = 14.sp,
    fontWeight: FontWeight = FontWeight.Normal,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    style: TextStyle = TextStyle.Default
) {
    Text(
        text = text,
        modifier = modifier,
        color = color,
        fontSize = fontSize,
        fontWeight = fontWeight,
        maxLines = maxLines,
        overflow = overflow,
        style = style
    )
}

@Composable
fun GameIntegrityModal(
    game: GameEntry,
    onDismiss: () -> Unit
) {
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color(0xFF0E131F),
        titleContentColor = Color.White,
        textContentColor = Color(0xFFD0D8E8),
        title = {
            Text(
                text = "Проверка целостности: ${game.title}",
                fontWeight = FontWeight.SemiBold,
                fontSize = 18.sp
            )
        },
        text = {
            val report = GameIntegrityValidator.validateGameDirectory(File(game.exePath).parentFile ?: File(game.exePath))
            Text(
                text = if (report.isHealthy) {
                    "Файлы проверены (${report.files.size} объектов). Заголовки MZ / RPF7 / RPF8 и SHA-256 в норме."
                } else {
                    "Найдено файлов: ${report.files.size}. Проверьте путь: ${game.exePath}"
                },
                fontSize = 13.sp,
                modifier = Modifier.padding(top = 4.dp)
            )
        },
        confirmButton = {
            androidx.compose.material3.TextButton(onClick = onDismiss) {
                Text("Закрыть", color = Color(0xFF3B82F6), fontWeight = FontWeight.Bold)
            }
        }
    )
}
