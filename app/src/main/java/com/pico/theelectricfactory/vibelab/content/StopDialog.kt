package com.pico.theelectricfactory.vibelab.content

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.pico.theelectricfactory.vibelab.R

/**
 * Asks before stopping a countdown, since stopping throws away the time already counted. It stands
 * just in front of the timer panel, cut out from it by a soft halo; Stop is the lit-up choice, Cancel
 * leaves the countdown as it was.
 * Content only — the look comes from `PanelStyle.kt`.
 */
@Composable
internal fun StopDialog(onCancel: () -> Unit, onConfirm: () -> Unit, modifier: Modifier = Modifier) {
    PanelHalo {
        GlassPanel(modifier = modifier, width = DIALOG_WIDTH, minHeight = DIALOG_MIN_HEIGHT) {
            PanelTitle(stringResource(R.string.stop_title))
            PanelSubtitle(stringResource(R.string.stop_message))
            PanelCardRow {
                HalfPanelCard(onClick = onCancel) { CardTitle(stringResource(R.string.stop_cancel)) }
                HalfPanelCard(onClick = onConfirm, selected = true) { CardTitle(stringResource(R.string.stop_confirm)) }
            }
        }
    }
}
