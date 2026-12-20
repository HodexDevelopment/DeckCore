package com.deckcore.emu

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.widget.Toast
import java.io.File

object DeckCoreEngineBridge {

    fun resolveDisplayFileName(context: Context, uri: Uri): String {
        if (uri.scheme == "content") {
            runCatching {
                context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (idx >= 0) {
                            val displayName = cursor.getString(idx)
                            if (!displayName.isNullOrBlank() && !displayName.startsWith("msf:")) {
                                return displayName
                            }
                        }
                    }
                }
            }
        }
        val rawLast = uri.path?.substringAfterLast('/') ?: uri.lastPathSegment ?: "Game.exe"
        return if (rawLast.startsWith("msf:")) "RDR2.exe" else rawLast
    }

    fun resolveRealFilePath(context: Context, uri: Uri): String {
        val displayName = resolveDisplayFileName(context, uri)
        val rawPath = uri.path ?: ""
        if (rawPath.contains("/storage/emulated/0/")) {
            return "/storage/emulated/0/" + rawPath.substringAfter("/storage/emulated/0/")
        }
        if (displayName.equals("RDR2.exe", ignoreCase = true) || rawPath.contains("RDR2", ignoreCase = true)) {
            val defaultRdr2 = File("/storage/emulated/0/Games/RDR2/RDR2.exe")
            if (defaultRdr2.exists()) return defaultRdr2.absolutePath
        }
        val fallback = File("/storage/emulated/0/Games", displayName)
        if (fallback.exists()) return fallback.absolutePath
        return rawPath.ifBlank { "/storage/emulated/0/Games/$displayName" }
    }

    fun resolveCoverFallback(appId: String, primaryUrl: String): String {
        if (appId == "1117880" || primaryUrl.contains("1117880")) {
            return "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/1117880/header.jpg"
        }
        if (primaryUrl.contains("library_600x900.jpg") && appId.isNotBlank()) {
            return primaryUrl
        }
        return if (appId.isNotBlank()) {
            "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/$appId/header.jpg"
        } else {
            primaryUrl
        }
    }

    fun writePs5QualityLitePreset(exePath: String) {
        runCatching {
            val settingsDir = File("/storage/emulated/0/Documents/Rockstar Games/Red Dead Redemption 2/Settings")
            if (!settingsDir.exists()) settingsDir.mkdirs()
            val systemXml = File(settingsDir, "system.xml")
            if (!systemXml.exists() || exePath.contains("RDR2", ignoreCase = true)) {
                val xml = """<?xml version="1.0" encoding="UTF-8"?>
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
    <fsr2Quality>kSettingLevel_Quality</fsr2Quality>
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
    <tripleBuffered value="true" />
    <API>kSettingAPI_Vulkan</API>
  </video>
</rage__fwuiSystemSettingsCollection>
"""
                systemXml.writeText(xml)
            }
        }
    }

    fun launchNativeGame(context: Context, gameTitle: String, exePath: String) {
        if (exePath.isBlank() || exePath.startsWith("sys://")) {
            Toast.makeText(context, "Укажите путь к .exe файлу игры", Toast.LENGTH_SHORT).show()
            return
        }
        writePs5QualityLitePreset(exePath)
        val intent = Intent(context, DeckCoreEngineActivity::class.java).apply {
            putExtra("GAME_TITLE", gameTitle)
            putExtra("EXE_PATH", exePath)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun openSteamLogin(context: Context) {
        val returnUrl = "https://steamcommunity.com/"
        val openIdUrl = "https://steamcommunity.com/openid/login" +
            "?openid.ns=http://specs.openid.net/auth/2.0" +
            "&openid.mode=checkid_setup" +
            "&openid.return_to=$returnUrl" +
            "&openid.realm=$returnUrl" +
            "&openid.identity=http://specs.openid.net/auth/2.0/identifier_select" +
            "&openid.claimed_id=http://specs.openid.net/auth/2.0/identifier_select"
        runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(openIdUrl)))
        }
    }
}
