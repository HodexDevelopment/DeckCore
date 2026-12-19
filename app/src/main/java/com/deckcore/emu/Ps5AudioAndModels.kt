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

    private fun resolveRawId(vararg names: String): Int {
        for (name in names) {
            val id = context.resources.getIdentifier(name, "raw", context.packageName)
            if (id != 0) return id
        }
        return 0
    }

    fun startAmbient() {
        if (ambientPaused) return
        try {
            if (ambientPlayer == null) {
                val resId = resolveRawId("ambient", "deck_ui_ambient", "ps5_ambient")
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

    private fun playByNames(volume: Float, vararg names: String) {
        try {
            val resId = resolveRawId(*names)
            if (resId == 0) return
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
        } catch (_: Exception) {
        }
    }

    fun focusChange() = playByNames(0.85f, "deck_ui_navigation", "focus_change", "deck_ui_default_activation")
    fun focusMove() = focusChange()
    fun nav() = focusChange()

    fun bumperEnd() = playByNames(0.85f, "deck_ui_bumper_end_02", "deck_ui_bumper_end", "bumper_end", "deck_ui_navigation")
    fun tabChange() = playByNames(0.90f, "deck_ui_tab_transition_01", "deck_ui_tab_change", "tab_change", "deck_ui_navigation")
    fun tabSwitch() = tabChange()

    fun select() = playByNames(0.95f, "deck_ui_default_activation", "select", "deck_ui_into_game_detail")
    fun confirm() = select()
    fun activate() = select()

    fun back() = playByNames(0.85f, "deck_ui_out_of_game_detail", "deck_ui_hide_modal", "back")
    fun cancel() = back()

    fun sideMenuIn() = playByNames(0.95f, "deck_ui_side_menu_fly_in", "side_menu_fly_in", "deck_ui_show_modal")
    fun sideMenuOut() = playByNames(0.85f, "deck_ui_side_menu_fly_out", "side_menu_fly_out", "deck_ui_hide_modal")

    fun switchOn() = playByNames(0.90f, "deck_ui_switch_toggle_on", "switch_toggle_on", "deck_ui_default_activation")
    fun switchOff() = playByNames(0.90f, "deck_ui_switch_toggle_off", "switch_toggle_off", "deck_ui_default_activation")

    fun showModal() = playByNames(0.90f, "deck_ui_show_modal", "show_modal", "deck_ui_side_menu_fly_in")
    fun hideModal() = playByNames(0.85f, "deck_ui_hide_modal", "hide_modal", "deck_ui_side_menu_fly_out")

    fun typing() = playByNames(0.65f, "deck_ui_typing", "typing", "deck_ui_navigation")
    fun toast() = playByNames(0.95f, "deck_ui_toast", "toast", "deck_ui_achievement_toast")
    fun trophy() = playByNames(1.0f, "deck_ui_achievement_toast", "achievement_toast", "deck_ui_toast")
    fun achievement() = trophy()

    fun launchGame() = playByNames(1.0f, "deck_ui_launch_game", "launch_game", "deck_ui_into_game_detail")
    fun launch() = launchGame()

    fun releaseAll() {
        stopAmbientAndRelease()
    }
}
