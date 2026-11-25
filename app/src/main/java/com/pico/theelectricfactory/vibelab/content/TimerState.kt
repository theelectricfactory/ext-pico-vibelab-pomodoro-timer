package com.pico.theelectricfactory.vibelab.content

import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlin.math.ceil
import kotlinx.coroutines.delay

/**
 * The timer's state: the configured duration (what the wheels show) and the running countdown.
 *
 * Owned by [HomeVolume]; the panels only read it and call [toggle] and [stop]. The countdown is measured
 * against the clock rather than by counting ticks, so it does not drift.
 */
class TimerState internal constructor() {
    var hours by mutableIntStateOf(0)
    var minutes by mutableIntStateOf(DEFAULT_MINUTES)
    var seconds by mutableIntStateOf(0)

    /** The wheels' positions *while they scroll* (fractional); equal to the values above once they settle. */
    var hoursLive by mutableFloatStateOf(0f)
    var minutesLive by mutableFloatStateOf(DEFAULT_MINUTES.toFloat())
    var secondsLive by mutableFloatStateOf(0f)

    /** The countdown is ticking. */
    var isRunning by mutableStateOf(false)
        private set

    /** A countdown exists: running, or paused part-way. Cleared by [stop] and when it finishes. */
    var isActive by mutableStateOf(false)
        private set

    private var remainingSeconds by mutableIntStateOf(0)

    /** Called once when a countdown reaches zero on its own — not when it is restarted by hand. */
    var onFinished: (() -> Unit)? = null

    /** How many countdowns have run out so far; a change is the cue for the "time is up" effects. */
    var finishCount by mutableIntStateOf(0)
        private set

    private val configuredSeconds: Int
        get() = hours * 3600 + minutes * 60 + seconds

    /** What the display shows: the countdown while one exists, the configured time otherwise. */
    val displaySeconds: Int
        get() = if (isActive) remainingSeconds else configuredSeconds

    /** What the 3D dial points at: the countdown while one exists, the wheels' live position otherwise. */
    val dialSeconds: Float
        get() = if (isActive) remainingSeconds.toFloat() else hoursLive * 3600f + minutesLive * 60f + secondsLive

    /** Start when idle, pause while running, resume when paused. */
    fun toggle() {
        when {
            isRunning -> isRunning = false
            isActive -> isRunning = true
            configuredSeconds > 0 -> {
                remainingSeconds = configuredSeconds
                isActive = true
                isRunning = true
            }
        }
    }

    /** Resets to the time the user configured and does not start; also called when the countdown finishes. */
    fun stop() {
        isRunning = false
        isActive = false
    }

    internal suspend fun runCountdown() {
        val endAt = SystemClock.elapsedRealtime() + remainingSeconds * 1000L
        while (true) {
            val left = ceil((endAt - SystemClock.elapsedRealtime()) / 1000.0).toInt()
            remainingSeconds = left.coerceAtLeast(0)
            if (left <= 0) {
                stop()
                finishCount++
                onFinished?.invoke()
                return
            }
            delay(TICK_MS)
        }
    }
}

/**
 * Creates the [TimerState] and drives its countdown; the effect is cancelled when it stops.
 * [onFinished] runs once each time a countdown reaches zero on its own.
 */
@Composable
fun rememberTimerState(onFinished: () -> Unit): TimerState {
    val state = remember { TimerState() }
    SideEffect { state.onFinished = onFinished }
    LaunchedEffect(state.isRunning) { if (state.isRunning) state.runCountdown() }
    return state
}

fun formatTime(totalSeconds: Int): String =
    "%02d:%02d:%02d".format(totalSeconds / 3600, totalSeconds / 60 % 60, totalSeconds % 60)

/** mm:ss, with the minutes running past 59 for long timers — what the chip shows when the panels are hidden. */
fun formatMinutesSeconds(totalSeconds: Int): String = "%02d:%02d".format(totalSeconds / 60, totalSeconds % 60)

private const val DEFAULT_MINUTES = 25
private const val TICK_MS = 100L
