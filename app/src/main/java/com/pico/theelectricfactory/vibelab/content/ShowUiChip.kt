package com.pico.theelectricfactory.vibelab.content

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.pico.theelectricfactory.vibelab.R

/**
 * The chip left in minimal mode, when the panels are hidden: tap it to bring them back.
 *
 * Idle or paused it is just the eye. While a countdown runs it also shows the time left, so the panel
 * is not needed to check progress. [glow] pulses it when the session ends while the UI is hidden.
 * Content only — the look comes from `PanelStyle.kt`.
 */
@Composable
internal fun ShowUiChip(
    timeLeft: String?,
    glow: Float,
    onShowUi: () -> Unit,
    modifier: Modifier = Modifier,
) {
    PanelChip(onClick = onShowUi, glow = glow, modifier = modifier) {
        ChipIcon(painter = painterResource(R.drawable.ic_show_ui), contentDescription = stringResource(R.string.cd_show_ui))
        if (timeLeft != null) ChipText(timeLeft)
    }
}
