package com.pico.theelectricfactory.vibelab.content

import android.content.Context
import android.media.MediaPlayer
import androidx.annotation.RawRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.pico.theelectricfactory.vibelab.R

/** An alarm the user can pick: the name shown in the Customize panel and the audio file in `res/raw`. */
internal class AlarmSound(@StringRes val nameRes: Int, @RawRes val raw: Int)

/**
 * The alarms on offer, one per row of the Customize panel, in order. The files are the three in
 * `res/raw`; their names are the `sound_` strings of `res/values` and `res/values-zh`.
 */
internal val ALARM_SOUNDS =
    listOf(
        AlarmSound(R.string.sound_classic_ring, R.raw.done),
        AlarmSound(R.string.sound_soft_chime, R.raw.done_1),
        AlarmSound(R.string.sound_bright_ding, R.raw.done_2),
    )

/**
 * Plays alarm sounds, one at a time: starting one stops the one before. Used both for the previews in
 * the Customize panel and for the alarm when a countdown ends, so a preview never talks over it.
 */
internal class AlarmPlayer(private val context: Context) {
    /** Index into [ALARM_SOUNDS] of the sound playing right now, or -1. */
    var playingIndex by mutableIntStateOf(-1)
        private set

    private var player: MediaPlayer? = null

    fun play(index: Int) {
        stop()
        val sound = ALARM_SOUNDS.getOrNull(index) ?: return
        val mediaPlayer = MediaPlayer.create(context, sound.raw) ?: return
        mediaPlayer.setOnCompletionListener {
            if (player === it) {
                player = null
                playingIndex = -1
            }
            it.release()
        }
        player = mediaPlayer
        playingIndex = index
        mediaPlayer.start()
    }

    /** Plays [index], or stops it if it is the one already playing. */
    fun toggle(index: Int) {
        if (playingIndex == index) stop() else play(index)
    }

    fun stop() {
        player?.let {
            it.setOnCompletionListener(null)
            runCatching { it.stop() }
            it.release()
        }
        player = null
        playingIndex = -1
    }
}

/** The [AlarmPlayer], released when the composition leaves. */
@Composable
internal fun rememberAlarmPlayer(): AlarmPlayer {
    val context = LocalContext.current.applicationContext
    val player = remember { AlarmPlayer(context) }
    DisposableEffect(player) { onDispose { player.stop() } }
    return player
}
