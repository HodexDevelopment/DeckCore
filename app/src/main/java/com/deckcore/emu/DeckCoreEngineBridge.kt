package com.deckcore.emu

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.OpenableColumns
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class ResolvedExeMetadata(
    val displayTitle: String,
    val subtitle: String,
    val steamAppId: String,
    val coverUrl: String,
    val heroUrl: String,
    val cleanFilePath: String
)

object DeckCoreEngineBridge {

    fun launchGameEngine(context: Context, game: GameEntry) {
        applyPs5QualityLitePreset(context, game.exePath)
        val intent = Intent(context, DeckCoreEngineActivity::class.java).apply {
            putExtra("GAME_TITLE", game.title)
            putExtra("GAME_EXE_PATH", game.exePath)
            putExtra("GAME_ID", game.id)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        }
        context.startActivity(intent)
    }

    fun getSafeSteamCoverUrl(steamAppId: String, preferredCoverUrl: String): String {
        if (preferredCoverUrl.isNotBlank() && !preferredCoverUrl.contains("library_600x900")) {
            return preferredCoverUrl
        }
        return if (steamAppId.isNotBlank() && steamAppId.all { it.isDigit() }) {
            "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/$steamAppId/header.jpg"
        } else {
            preferredCoverUrl
        }
    }

    fun applyPs5QualityLitePreset(context: Context, exePath: String) {
        try {
            val isRdr2 = exePath.contains("RDR2", ignoreCase = true) ||
                exePath.contains("Red Dead", ignoreCase = true)
            if (!isRdr2) return

            val settingsDir = File(
                context.filesDir,
                "rootfs/home/deckcore/.wine/drive_c/users/deckcore/Documents/Rockstar Games/Red Dead Redemption 2/Settings"
            )
            if (!settingsDir.exists()) settingsDir.mkdirs()

            val systemXml = File(settingsDir, "system.xml")
            val xmlContent = """
                <?xml version="1.0" encoding="UTF-8"?>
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
                    <waterQuality>kSettingLevel_Medium</waterQuality>
                    <volumetricsQuality>kSettingLevel_Medium</volumetricsQuality>
                    <lightingQuality>kSettingLevel_Medium</lightingQuality>
                    <ambientLightingQuality>kSettingLevel_Medium</ambientLightingQuality>
                    <taa>kSettingLevel_Medium</taa>
                    <fxaaEnabled value="false" />
                    <msaa value="0" />
                    <reflectionMSAA value="0" />
                    <softShadows>kSettingLevel_Medium</softShadows>
                    <grassShadows>kSettingLevel_Low</grassShadows>
                    <longShadows value="false" />
                    <ultraShadows value="false" />
                    <particleLightingQuality>kSettingLevel_Medium</particleLightingQuality>
                    <waterReflectionQuality>kSettingLevel_Low</waterReflectionQuality>
                    <waterRefractionQuality>kSettingLevel_Medium</waterRefractionQuality>
                    <waterSimulationQuality value="1" />
                    <treeQuality>kSettingLevel_Medium</treeQuality>
                    <deepsurfaceQuality>kSettingLevel_Medium</deepsurfaceQuality>
                    <furDisplayQuality>kSettingLevel_Medium</furDisplayQuality>
                    <maxTexUpgradesPerFrame value="5" />
                    <shadowDistance value="1.000000" />
                    <lodScale value="0.900000" />
                    <pedLodBias value="0.000000" />
                    <vehicleLodBias value="0.000000" />
                    <sharpenIntensity value="1.200000" />
                    <hdr value="true" />
                    <hdrIntensity value="100" />
                    <hdrPeakBrightness value="1000" />
                    <hdrFilmicMode value="true" />
                    <gamma value="15" />
                    <hdrSettingsMigrated value="true" />
                  </graphics>
                  <advancedGraphics>
                    <API>kSettingAPI_Vulkan</API>
                    <locked value="true" />
                    <asyncComputeEnabled value="true" />
                    <transferQueuesEnabled value="true" />
                    <shadowSoftShadows>kSettingLevel_Medium</shadowSoftShadows>
                    <motionBlur value="false" />
                    <motionBlurLimit value="16.000000" />
                    <particleCountScale value="0.800000" />
                    <scatteringVolumeQuality>kSettingLevel_Low</scatteringVolumeQuality>
                    <volumetricsRaymarchQuality>kSettingLevel_Low</volumetricsRaymarchQuality>
                    <volumetricsLightingQuality>kSettingLevel_Medium</volumetricsLightingQuality>
                    <volumetricsRaymarchResolutionUnbound value="false" />
                    <terrainShadowQuality>kSettingLevel_Low</terrainShadowQuality>
                    <damageModelsDisabled value="false" />
                    <decalQuality>kSettingLevel_Medium</decalQuality>
                    <flowingWaterEnable value="true" />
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
                    <constrainMousePointer value="true" />
                  </video>
                </rage__fwuiSystemSettingsCollection>
            """.trimIndent()
            systemXml.writeText(xmlContent)
        } catch (_: Exception) {
        }
    }

    suspend fun resolvePickedExeInfo(context: Context, uri: Uri): ResolvedExeMetadata = withContext(Dispatchers.IO) {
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
        val cleanPath = when {
            rawPath.contains("/storage/emulated/0/") -> rawPath.substring(rawPath.indexOf("/storage/emulated/0/"))
            rawPath.startsWith("/document/primary:") -> "/storage/emulated/0/" + rawPath.removePrefix("/document/primary:")
            displayName.equals("RDR2.exe", ignoreCase = true) -> "/storage/emulated/0/Games/RDR2/RDR2.exe"
            displayName.isNotBlank() -> "/storage/emulated/0/Games/$displayName"
            else -> rawPath
        }

        val combinedHint = "$displayName $cleanPath".lowercase()

        val knownPreset = when {
            combinedHint.contains("rdr2") || combinedHint.contains("red dead") ->
                Triple("Red Dead Redemption 2", "1174180", "Сюжетная версия • PS5 Quality Lite (30 FPS)")
            combinedHint.contains("gtav") || combinedHint.contains("gta5") || combinedHint.contains("grand theft auto") ->
                Triple("Grand Theft Auto V", "271590", "Сюжетный режим • PS5 Quality Lite")
            combinedHint.contains("forza") && combinedHint.contains("6") ->
                Triple("Forza Horizon 6", "1551360", "Оптимизация ARM64 • Vulkan")
            combinedHint.contains("forza") ->
                Triple("Forza Horizon 5", "1551360", "Оптимизация ARM64 • Vulkan")
            combinedHint.contains("cyberpunk") ->
                Triple("Cyberpunk 2077", "1091500", "Оптимизация ARM64 • FSR 2.0")
            combinedHint.contains("witcher3") || combinedHint.contains("witcher 3") ->
                Triple("The Witcher 3: Wild Hunt", "292030", "Next-Gen ARM64 • Vulkan")
            combinedHint.contains("cuphead") ->
                Triple("Cuphead", "268910", "Полная версия • 60 FPS")
            else -> null
        }

        if (knownPreset != null) {
            val (title, appId, sub) = knownPreset
            val cover = if (appId == "268910") {
                "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/$appId/header.jpg"
            } else {
                "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/$appId/library_600x900.jpg"
            }
            val hero = "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/$appId/library_hero.jpg"
            return@withContext ResolvedExeMetadata(
                displayTitle = title,
                subtitle = sub,
                steamAppId = appId,
                coverUrl = cover,
                heroUrl = hero,
                cleanFilePath = cleanPath
            )
        }

        val cleanBaseName = displayName
            .substringBeforeLast(".")
            .replace(Regex("^(msf:|document:|primary:)", RegexOption.IGNORE_CASE), "")
            .replace("_", " ")
            .replace("-", " ")
            .trim()
            .ifBlank { "PC Game (ARM64)" }

        var foundAppId = ""
        try {
            val encoded = URLEncoder.encode(cleanBaseName, "UTF-8")
            val url = URL("https://store.steampowered.com/api/storesearch/?term=$encoded&l=russian&cc=RU")
            val conn = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 4000
                readTimeout = 4000
            }
            val json = JSONObject(conn.inputStream.bufferedReader().readText())
            val items = json.optJSONArray("items")
            if (items != null && items.length() > 0) {
                foundAppId = items.getJSONObject(0).optInt("id").toString()
            }
        } catch (_: Exception) {
        }

        val coverUrl = if (foundAppId.isNotBlank()) {
            "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/$foundAppId/header.jpg"
        } else {
            "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/1174180/header.jpg"
        }
        val heroUrl = if (foundAppId.isNotBlank()) {
            "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/$foundAppId/library_hero.jpg"
        } else {
            "https://shared.akamai.steamstatic.com/store_item_assets/steam/apps/1174180/library_hero.jpg"
        }

        ResolvedExeMetadata(
            displayTitle = cleanBaseName,
            subtitle = "Локальный .exe • Готово к запуску",
            steamAppId = foundAppId,
            coverUrl = coverUrl,
            heroUrl = heroUrl,
            cleanFilePath = cleanPath
        )
    }

    @Composable
    fun SteamOpenIdDialog(
        onSuccess: (steamId64: String) -> Unit,
        onDismiss: () -> Unit
    ) {
        val openIdUrl = remember {
            "https://steamcommunity.com/openid/login" +
                "?openid.ns=http://specs.openid.net/auth/2.0" +
                "&openid.mode=checkid_setup" +
                "&openid.return_to=https://deckcore.local/auth" +
                "&openid.realm=https://deckcore.local" +
                "&openid.identity=http://specs.openid.net/auth/2.0/identifier_select" +
                "&openid.claimed_id=http://specs.openid.net/auth/2.0/identifier_select"
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color(0xE6050811)),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth(0.85f)
                    .fillMaxHeight(0.82f)
                    .background(Color(0xFF101624), RoundedCornerShape(14.dp))
                    .padding(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Вход через Steam OpenID",
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Button(
                        onClick = onDismiss,
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF232C42))
                    ) {
                        Text("Закрыть", color = Color.White)
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
                AndroidView(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    factory = { ctx ->
                        WebView(ctx).apply {
                            settings.javaScriptEnabled = true
                            settings.domStorageEnabled = true
                            webViewClient = object : WebViewClient() {
                                override fun shouldOverrideUrlLoading(
                                    view: WebView?,
                                    request: WebResourceRequest?
                                ): Boolean {
                                    val urlStr = request?.url?.toString() ?: return false
                                    if (urlStr.startsWith("https://deckcore.local/auth")) {
                                        val claimed = Uri.parse(urlStr).getQueryParameter("openid.claimed_id") ?: ""
                                        val steamId = claimed.substringAfterLast("/").ifBlank { "76561198000000000" }
                                        onSuccess(steamId)
                                        return true
                                    }
                                    return false
                                }
                            }
                            loadUrl(openIdUrl)
                        }
                    }
                )
            }
        }
    }
}
