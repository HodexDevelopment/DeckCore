package com.deckcore.emu

import android.content.Context
import android.media.MediaPlayer
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight

val SstFontFamily = FontFamily(
    Font(R.font.sst_light, FontWeight.Light),
    Font(R.font.sst_light, FontWeight.Normal),
    Font(R.font.sst_medium, FontWeight.Medium),
    Font(R.font.sst_medium, FontWeight.Bold)
)

data class TrophyItem(
    val title: String,
    val desc: String,
    val unlocked: Boolean,
    val rarity: String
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
    val trophies: List<TrophyItem>
)

data class StoreEntry(
    val appId: Int,
    val name: String,
    val headerUrl: String,
    val heroUrl: String,
    val fullSizeGb: Int,
    val liteSizeGb: Int
)

class Ps5AudioEngine(private val context: Context) {
    private var ambientPlayer: MediaPlayer? = null
    private var ambientPaused = false

    fun startAmbient() {
        if (ambientPaused) return
        try {
            if (ambientPlayer == null) {
                val resId = context.resources.getIdentifier("ambient", "raw", context.packageName)
                if (resId != 0) {
                    ambientPlayer = MediaPlayer.create(context, resId)?.apply {
                        isLooping = true
                        setVolume(0.35f, 0.35f)
                    }
                }
            }
            if (ambientPlayer?.isPlaying == false) {
                ambientPlayer?.start()
            }
        } catch (_: Exception) {
        }
    }

    fun stopAmbientAndRelease() {
        try {
            ambientPlayer?.stop()
            ambientPlayer?.release()
            ambientPlayer = null
        } catch (_: Exception) {
        }
    }

    fun toggleAmbientMute(): Boolean {
        ambientPaused = !ambientPaused
        if (ambientPaused) {
            ambientPlayer?.pause()
        } else {
            startAmbient()
        }
        return !ambientPaused
    }

    private fun playByName(primaryName: String, fallbackName: String = "deck_ui_default_activation", volume: Float = 0.90f) {
        try {
            var resId = context.resources.getIdentifier(primaryName, "raw", context.packageName)
            if (resId == 0) {
                resId = context.resources.getIdentifier(fallbackName, "raw", context.packageName)
            }
            if (resId != 0) {
                MediaPlayer.create(context, resId)?.apply {
                    setVolume(volume, volume)
                    setOnCompletionListener { mp ->
                        try {
                            mp.release()
                        } catch (_: Exception) {
                        }
                    }
                    start()
                }
            }
        } catch (_: Exception) {
        }
    }

    fun focusChange() = playByName("deck_ui_navigation", "deck_ui_misc_01", 0.85f)
    fun focusMove() = focusChange()
    fun bumperEnd() = playByName("deck_ui_bumper_end_02", "deck_ui_navigation", 0.85f)
    fun tabChange() = playByName("deck_ui_tab_transition_01", "deck_ui_navigation", 0.90f)
    fun select() = playByName("deck_ui_default_activation", "deck_ui_into_game_detail", 0.95f)
    fun back() = playByName("deck_ui_out_of_game_detail", "deck_ui_hide_modal", 0.85f)
    fun sideMenuIn() = playByName("deck_ui_side_menu_fly_in", "deck_ui_show_modal", 0.95f)
    fun sideMenuOut() = playByName("deck_ui_side_menu_fly_out", "deck_ui_hide_modal", 0.85f)
    fun switchOn() = playByName("deck_ui_switch_toggle_on", "deck_ui_default_activation", 0.90f)
    fun switchOff() = playByName("deck_ui_switch_toggle_off", "deck_ui_default_activation", 0.90f)
    fun showModal() = playByName("deck_ui_show_modal", "deck_ui_side_menu_fly_in", 0.90f)
    fun hideModal() = playByName("deck_ui_hide_modal", "deck_ui_side_menu_fly_out", 0.85f)
    fun typing() = playByName("deck_ui_typing", "deck_ui_navigation", 0.65f)
    fun toast() = playByName("deck_ui_toast", "deck_ui_achievement_toast", 0.95f)
    fun trophy() = playByName("deck_ui_achievement_toast", "deck_ui_toast", 1.0f)
    fun launchGame() = playByName("deck_ui_launch_game", "deck_ui_default_activation", 1.0f)

    fun releaseAll() {
        stopAmbientAndRelease()
    }
}
