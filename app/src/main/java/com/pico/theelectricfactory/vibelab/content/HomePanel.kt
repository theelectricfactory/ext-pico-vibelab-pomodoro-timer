package com.pico.theelectricfactory.vibelab.content

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.pico.theelectricfactory.vibelab.R

/**
 * The app's main panel: the header, the countdown, the duration wheels and the stop/start cards.
 *
 * The header's buttons open the Customize panel and the intro card (each lit up while it shows) and
 * hide the UI. The wheels are locked while a countdown is running or paused. While a dialog stands
 * in front of it ([dimmed]) the whole panel shows the same disabled look as a locked Customize panel:
 * glass unchanged, content faded, nothing tappable. Content only — the look comes from
 * `PanelStyle.kt`. Stateless; the state lives in [TimerState] and [AppSettings].
 */
@Composable
fun HomePanel(
    timer: TimerState,
    customizeOpen: Boolean,
    onToggleCustomize: () -> Unit,
    introOpen: Boolean,
    onToggleIntro: () -> Unit,
    onHideUi: () -> Unit,
    onRequestStop: () -> Unit,
    modifier: Modifier = Modifier,
    dimmed: Boolean = false,
) {
    GlassPanel(modifier = modifier) {
        PanelHeader(
            title = stringResource(R.string.timer_title),
            dimmed = dimmed,
            start = {
                PanelIconButton(
                    painter = painterResource(R.drawable.ic_customize),
                    contentDescription = stringResource(R.string.cd_customize),
                    onClick = onToggleCustomize,
                    active = customizeOpen,
                    enabled = !dimmed,
                )
            },
            sideSlots = 2,
            end = {
                PanelIconButton(
                    painter = painterResource(R.drawable.ic_info),
                    contentDescription = stringResource(R.string.cd_intro),
                    onClick = onToggleIntro,
                    active = introOpen,
                    enabled = !dimmed,
                )
                PanelIconButton(
                    painter = painterResource(R.drawable.ic_hide_ui),
                    contentDescription = stringResource(R.string.cd_hide_ui),
                    onClick = onHideUi,
                    enabled = !dimmed,
                )
            },
        )
        PanelTimeDisplay(formatTime(timer.displaySeconds), dimmed = dimmed)
        PanelSubtitle(stringResource(R.string.timer_session), dimmed = dimmed)
        PanelSectionLabel(stringResource(R.string.timer_adjust_duration), dimmed = timer.isActive || dimmed)
        PanelTimeWheels(
            initialHours = timer.hours,
            initialMinutes = timer.minutes,
            initialSeconds = timer.seconds,
            locked = timer.isActive,
            onHoursChange = { timer.hours = it },
            onMinutesChange = { timer.minutes = it },
            onSecondsChange = { timer.seconds = it },
            onHoursLive = { timer.hoursLive = it },
            onMinutesLive = { timer.minutesLive = it },
            onSecondsLive = { timer.secondsLive = it },
            hoursUnit = stringResource(R.string.wheel_hours),
            minutesUnit = stringResource(R.string.wheel_minutes),
            secondsUnit = stringResource(R.string.wheel_seconds),
        )
        PanelCardRow {
            HalfPanelCard(
                onClick = onRequestStop,
                enabled = timer.isActive && !dimmed,
                disabledAlpha = if (dimmed) LOCKED_CONTENT_ALPHA else DISABLED_CARD_ALPHA,
            ) {
                CardTitle(stringResource(R.string.action_stop))
            }
            HalfPanelCard(onClick = timer::toggle, enabled = !dimmed, disabledAlpha = LOCKED_CONTENT_ALPHA) {
                CardTitle(
                    stringResource(
                        when {
                            timer.isRunning -> R.string.action_pause
                            timer.isActive -> R.string.action_resume
                            else -> R.string.action_start
                        }
                    )
                )
            }
        }
    }
}
