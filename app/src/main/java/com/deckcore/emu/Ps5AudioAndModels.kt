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
                ambientPlayer = MediaPlayer.create(context, R.raw.ambient)?.apply {
                    isLooping = true
                    setVolume(0.35f, 0.35f)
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

    private fun playRes(resId: Int, volume: Float = 0.95f) {
        try {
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

    fun focusChange() = playRes(R.raw.focus_change, 0.85f)
    fun bumperEnd() = playRes(R.raw.bumper_end, 0.85f)
    fun tabChange() = playRes(R.raw.tab_change, 0.90f)
    fun select() = playRes(R.raw.select, 0.95f)
    fun back() = playRes(R.raw.back, 0.85f)
    fun sideMenuIn() = playRes(R.raw.side_menu_fly_in, 0.95f)
    fun sideMenuOut() = playRes(R.raw.side_menu_fly_out, 0.85f)
    fun switchOn() = playRes(R.raw.switch_toggle_on, 0.90f)
    fun switchOff() = playRes(R.raw.switch_toggle_off, 0.90f)
    fun showModal() = playRes(R.raw.show_modal, 0.90f)
    fun hideModal() = playRes(R.raw.hide_modal, 0.85f)
    fun typing() = playRes(R.raw.typing, 0.65f)
    fun toast() = playRes(R.raw.toast, 0.95f)
    fun trophy() = playRes(R.raw.achievement_toast, 1.0f)
    fun launchGame() = playRes(R.raw.launch_game, 1.0f)

    fun releaseAll() {
        stopAmbientAndRelease()
    }
}
