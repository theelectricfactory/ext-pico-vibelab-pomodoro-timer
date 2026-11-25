package com.pico.theelectricfactory.vibelab.content

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.pico.theelectricfactory.vibelab.R

/**
 * A small card explaining what a Pomodoro timer is: an aside for the curious, not part of using the
 * app. It stands above the 3D timer, clear of both panels, so nothing has to be done with it before
 * using the timer. Its close button puts it away, and it stays away until the info button in the
 * timer panel's header brings it back (see [AppSettings.introDismissed]).
 * Content only — the look comes from `PanelStyle.kt`.
 */
@Composable
internal fun IntroCard(onClose: () -> Unit, modifier: Modifier = Modifier) {
    GlassPanel(modifier = modifier, width = INTRO_CARD_WIDTH, minHeight = INTRO_CARD_MIN_HEIGHT) {
        PanelHeader(
            title = stringResource(R.string.intro_title),
            end = {
                PanelIconButton(
                    painter = painterResource(R.drawable.ic_close),
                    contentDescription = stringResource(R.string.cd_close),
                    onClick = onClose,
                )
            },
        )
        PanelBodyText(stringResource(R.string.intro_origin))
        PanelBodyText(stringResource(R.string.intro_how))
    }
}
