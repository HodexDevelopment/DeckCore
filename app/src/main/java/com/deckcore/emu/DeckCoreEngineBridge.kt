package com.deckcore.emu

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import java.io.File
import java.net.URLEncoder

object DeckCoreEngineBridge {

    fun resolvePickedExeInfo(context: Context, uri: Uri): Pair<String, String> {
        var displayName = ""
        runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) displayName = cursor.getString(idx) ?: ""
                }
            }
        }
        val rawPath = uri.path ?: ""
        val cleanPath = when {
            rawPath.contains("/document/primary:") -> "/storage/emulated/0/" + rawPath.substringAfter("/document/primary:")
            rawPath.startsWith("/storage/") -> rawPath
            displayName.equals("RDR2.exe", ignoreCase = true) -> "/storage/emulated/0/Games/RDR2/RDR2.exe"
            displayName.isNotBlank() -> "/storage/emulated/0/Games/$displayName"
            else -> rawPath
        }
        val fileName = if (displayName.isNotBlank()) displayName else File(cleanPath).name
        val niceTitle = when {
            fileName.contains("rdr2", ignoreCase = true) || cleanPath.contains("rdr2", ignoreCase = true) -> "Red Dead Redemption 2"
            fileName.contains("gta5", ignoreCase = true) || fileName.contains("gtav", ignoreCase = true) -> "Grand Theft Auto V"
            fileName.contains("forza", ignoreCase = true) -> "Forza Horizon 5"
            fileName.contains("cyberpunk", ignoreCase = true) -> "Cyberpunk 2077"
            fileName.contains("witcher3", ignoreCase = true) -> "The Witcher 3: Wild Hunt"
            fileName.contains("cuphead", ignoreCase = true) -> "Cuphead"
            fileName.isNotBlank() -> fileName.substringBeforeLast(".")
            else -> "PC Game"
        }
        return niceTitle to cleanPath
    }

    fun getSafeSteamCoverUrl(appId: String, primaryUrl: String): String {
        if (primaryUrl.contains("header.jpg")) return primaryUrl
        return "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/$appId/header.jpg"
    }

    fun launchSteamOpenIdAuth(context: Context) {
        val returnUrl = URLEncoder.encode("https://steamcommunity.com/", "UTF-8")
        val url = "https://steamcommunity.com/openid/login?openid.ns=http://specs.openid.net/auth/2.0&openid.mode=checkid_setup&openid.return_to=$returnUrl&openid.realm=$returnUrl&openid.identity=http://specs.openid.net/auth/2.0/identifier_select&openid.claimed_id=http://specs.openid.net/auth/2.0/identifier_select"
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            })
        }
    }

    fun applyPs5QualityLiteConfig(exePath: String) {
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
    <volumetricsQuality>kSettingLevel_Medium</volumetricsQuality>
    <lightingQuality>kSettingLevel_Medium</lightingQuality>
    <ambientLightingQuality>kSettingLevel_Medium</ambientLightingQuality>
    <taa>kSettingLevel_Medium</taa>
    <fxaaEnabled value="false" />
    <msaa value="0" />
    <fsrEnabled value="true" />
    <fsrQuality>kSettingLevel_High</fsrQuality>
    <sharpenIntensity value="0.650000" />
    <motionBlur value="false" />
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
    <waterPhysicsQuality value="1" />
    <directionalScreenSpaceShadowQuality>kSettingLevel_Low</directionalScreenSpaceShadowQuality>
    <deepsurfaceQuality>kSettingLevel_Medium</deepsurfaceQuality>
    <treeTessellationEnabled value="false" />
  </advancedGraphics>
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
    <tripleBuffered value="true" />
    <pauseOnFocusLoss value="false" />
    <constrainMousePointer value="false" />
  </video>
</rage__fwuiSystemSettingsCollection>"""
            systemXml.writeText(xmlContent)
        }
    }

    fun launchGameEngine(context: Context, title: String, exePath: String) {
        if (title.contains("Red Dead", ignoreCase = true) || exePath.contains("RDR2", ignoreCase = true)) {
            applyPs5QualityLiteConfig(exePath)
        }
        val intent = Intent(context, DeckCoreEngineActivity::class.java).apply {
            putExtra("GAME_TITLE", title)
            putExtra("EXE_PATH", exePath)
            putExtra("PROFILE", "PS5_QUALITY_LITE_30FPS")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        context.startActivity(intent)
    }
}
