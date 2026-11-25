package com.pico.theelectricfactory.vibelab.content

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import com.pico.theelectricfactory.vibelab.R

/**
 * The Customize panel, docked beside the timer panel: which 3D model shows and which sound plays when
 * the time is up.
 *
 * Every choice applies the moment it is tapped and is remembered ([AppSettings]), so there is no Save
 * button. A model tile swaps the 3D object right away. A sound row selects that sound and plays it, so
 * the choice is made by ear; its play button replays or stops it.
 *
 * While a countdown is under way [enabled] is false: the tiles and rows are dimmed and ignore taps;
 * the close button and the language picker still work. Content only — the look comes from `PanelStyle.kt`.
 */
@Composable
internal fun CustomizePanel(
    settings: AppSettings,
    alarm: AlarmPlayer,
    enabled: Boolean,
    modifier: Modifier = Modifier,
) {
    GlassPanel(modifier = modifier) {
        PanelHeader(
            title = stringResource(R.string.customize_title),
            dimmed = !enabled,
            end = {
                PanelIconButton(
                    painter = painterResource(R.drawable.ic_close),
                    contentDescription = stringResource(R.string.cd_close),
                    onClick = { settings.openCustomize(false) },
                )
            },
        )

        PanelSectionHeading(stringResource(R.string.customize_timer_model), dimmed = !enabled)
        PanelCardRow {
            for (choice in TimerModelChoice.entries) {
                ModelTile(
                    painter = painterResource(choice.thumbnail),
                    label = stringResource(choice.labelRes),
                    selected = settings.model == choice,
                    onClick = { settings.selectModel(choice) },
                    enabled = enabled,
                )
            }
        }

        PanelSectionBreak()
        PanelSectionHeading(stringResource(R.string.customize_alarm_sound), dimmed = !enabled)
        ALARM_SOUNDS.forEachIndexed { index, sound ->
            val selected = settings.soundIndex == index
            SoundRow(
                title = stringResource(sound.nameRes),
                subtitle = stringResource(if (selected) R.string.sound_selected_hint else R.string.sound_unselected_hint),
                selected = selected,
                playing = alarm.playingIndex == index,
                onSelect = {
                    settings.selectSound(index)
                    alarm.play(index)
                },
                onPreview = { alarm.toggle(index) },
                playPainter = painterResource(R.drawable.ic_play),
                pausePainter = painterResource(R.drawable.ic_pause),
                checkPainter = painterResource(R.drawable.ic_check),
                enabled = enabled,
            )
        }

        PanelSectionBreak()
        // The language stays changeable while the timer runs: unlike the model and the sound, it has
        // nothing to do with the session under way.
        PanelChoiceRow(label = stringResource(R.string.customize_language)) {
            for (language in AppLanguage.entries) {
                ChoiceChip(
                    text = stringResource(language.nameRes),
                    selected = settings.language == language,
                    onClick = { settings.selectLanguage(language) },
                )
            }
        }

        // Only while locked: why the tiles and rows do not respond. That changes apply at once needs no
        // saying; it shows.
        if (!enabled) PanelSectionLabel(stringResource(R.string.customize_locked), dimmed = true)
    }
}
