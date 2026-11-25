package com.pico.theelectricfactory.vibelab.content

import android.graphics.BlurMaskFilter
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.remember
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pico.spatial.ui.design.Icon
import com.pico.spatial.ui.design.PicoTheme
import com.pico.spatial.ui.design.Text
import com.pico.spatial.ui.design.WheelPicker
import com.pico.spatial.ui.design.rememberWheelState
import com.pico.spatial.ui.foundation.haptic.controllerHapticFeedback
import com.pico.spatial.ui.foundation.hover.spatialHoverEffect
import com.pico.spatial.ui.foundation.layout.offset
import com.pico.spatial.ui.foundation.material.backgroundMaterial
import com.pico.spatial.ui.platform.LocalAudioEffectPlayer
import com.pico.spatial.ui.platform.Material
import com.pico.spatial.ui.platform.SpatialAudioEffectPlayer
import com.pico.spatial.ui.platform.SpatialSoundEffect
import com.pico.theelectricfactory.vibelab.R
import com.pico.theelectricfactory.vibelab.theme.OnestFontFamily
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first

/*
 * The single place the panels' look is defined.
 *
 * Nothing below is specific to one panel: every panel is a [GlassPanel], every tappable thing on one
 * is a [PanelCard], and both read the constants here. Change a value or a modifier chain in this file
 * and every panel in the app follows — that is the point. Panel files hold content and nothing else.
 */

// ---------------------------------------------------------------------------------------------
// Tokens
// ---------------------------------------------------------------------------------------------

/**
 * Panels share one width, and a minimum height, so they line up when placed side by side: panels are
 * placed by their centre, so equal heights are what keeps their tops aligned.
 */
internal val PANEL_WIDTH = 560.dp
internal val PANEL_MIN_HEIGHT = 630.dp

/** The extra space a [PanelSectionBreak] adds between sections. */
internal val PANEL_SECTION_GAP = 12.dp

/** The intro card: narrower than a panel and only as tall as its text. */
internal val INTRO_CARD_WIDTH = 600.dp
internal val INTRO_CARD_MIN_HEIGHT = 0.dp

/** The confirmation dialog: narrower still, and only as tall as its content. */
internal val DIALOG_WIDTH = 460.dp
internal val DIALOG_MIN_HEIGHT = 0.dp

/** The halo around a dialog: how far it spills, how soft it is, how thick and strong the light. */
internal val HALO_MARGIN = 36.dp
internal val HALO_BLUR = 22.dp
internal val HALO_STROKE = 10.dp
internal const val HALO_ALPHA = 0.7f

internal val PANEL_CORNER_RADIUS = 28.dp
internal val PANEL_CARD_CORNER_RADIUS = 18.dp
internal val FLOATING_CARD_Z_OFFSET = 16.dp

/** A disabled card is dimmed, loses its hover highlight and ignores taps. */
internal const val DISABLED_CARD_ALPHA = 0.4f

/** The title of a panel whose controls are disabled: muted, but still readable as the panel's name. */
internal const val DIMMED_TITLE_ALPHA = 0.6f

/**
 * Opacity of light content (white text and pictures on the glass) that is disabled: the tiles, the
 * rows, and the captions beside them. Higher than [DISABLED_CARD_ALPHA] on purpose. The locked time
 * wheels are dark numbers on light glass and stay readable at 0.4; the same 0.4 on white text on light
 * glass all but vanishes, so the two only *read* alike if this one is higher.
 */
internal const val LOCKED_CONTENT_ALPHA = 0.65f

internal val PANEL_MATERIAL = Material.Thin
internal val SUBPANEL_MATERIAL = Material.Regular

/**
 * The accent colour of the model on show — tomato red, pumpkin orange or egg white. It is the colour
 * of everything that glows or marks a selection: the text halos, the edge glows, the selected tile and
 * sound row, the active button, the check badges and the chip's pulse.
 *
 * - [base] tints and fills (the selection tint, the check badge) and tints the text halos.
 * - [glow] is the edge glow, a touch more saturated than [base]: at the low alpha the glow is drawn
 *   with, over grey glass, [base] would read as washed out.
 * - [onBase] is for what is drawn on a [base] fill (the check), dark on the white accent.
 */
@androidx.compose.runtime.Immutable
internal class AccentColors(
    val base: Color,
    val glow: Color,
    val onBase: Color,
    /**
     * How hard the accent is pushed where it marks a selection or a halo: it scales the selection tint,
     * the thickness of the glow around a selected card or active button, and the text halo. 1 is as
     * designed; a pale accent like white needs more to stand out on the glass.
     */
    val strength: Float = 1f,
)

internal val TomatoAccent = AccentColors(Color(0xFFFF4B3E), Color(0xFFFF2A1A), Color.White)
internal val PumpkinAccent = AccentColors(Color(0xFFFF9A3C), Color(0xFFFF8A1F), Color.White)
internal val EggAccent = AccentColors(Color(0xFFFFF8EC), Color.White, Color(0xFF4A3B2A), strength = 1.8f)

internal val LocalAccent = androidx.compose.runtime.compositionLocalOf { TomatoAccent }

/**
 * Provides [accent] to everything inside, easing from the previous accent to the new one when it
 * changes. Each `AttachmentPanel` is its own composition, so each wraps its content in this.
 */
@Composable
internal fun ProvideAccent(accent: AccentColors, content: @Composable () -> Unit) {
    val spec = androidx.compose.animation.core.tween<Color>(ACCENT_FADE_MILLIS)
    val base by androidx.compose.animation.animateColorAsState(accent.base, spec)
    val glow by androidx.compose.animation.animateColorAsState(accent.glow, spec)
    val onBase by androidx.compose.animation.animateColorAsState(accent.onBase, spec)
    val strength by
        androidx.compose.animation.core.animateFloatAsState(
            accent.strength,
            androidx.compose.animation.core.tween(ACCENT_FADE_MILLIS),
        )
    val animated = remember(base, glow, onBase, strength) { AccentColors(base, glow, onBase, strength) }
    androidx.compose.runtime.CompositionLocalProvider(LocalAccent provides animated, content = content)
}

private const val ACCENT_FADE_MILLIS = 250

internal val PANEL_BACKGROUND_TINT = Color(0xFFFFC6B3).copy(alpha = 0.1f)
internal val SUBPANEL_BACKGROUND_TINT = Color(0xFFFFC6B3).copy(alpha = 0.1f)

internal val PANEL_BORDER_WIDTH = 1.dp
internal const val PANEL_BORDER_ALPHA = 0.35f

/** The cards' accent-coloured glow: how far it blurs, how thick the stroke being blurred is, and how strong it starts. */
internal val CARD_GLOW_BLUR = 16.dp
internal val CARD_GLOW_STROKE = 6.dp
internal const val CARD_GLOW_ALPHA = 0.55f

/** A selected card (or an active icon button) glows harder and takes a faint accent tint. */
internal const val SELECTED_GLOW_ALPHA = 0.95f
internal const val SELECTED_TINT_ALPHA = 0.2f

internal val ICON_BUTTON_SIZE = 48.dp
internal val HEADER_BUTTON_GAP = 8.dp
internal val ICON_SIZE = 24.dp
internal val CARD_SMALL_PADDING = PaddingValues(12.dp)

internal val TIME_DISPLAY_FONT_SIZE = 68.sp

internal val PANEL_TEXT_SHADOW =
    Shadow(color = Color.Black.copy(alpha = 0.25f), offset = Offset(0f, 1f), blurRadius = 2f)

internal fun TextStyle.withPanelTextShadow(): TextStyle = copy(shadow = PANEL_TEXT_SHADOW)

/** The soft halo behind headings and card labels, in the accent colour. */
@Composable
internal fun TextStyle.withTextGlow(): TextStyle =
    LocalAccent.current.let { accent ->
        copy(
            shadow =
                Shadow(
                    color = accent.base.copy(alpha = (0.7f * accent.strength).coerceAtMost(1f)),
                    offset = Offset.Zero,
                    blurRadius = 14f,
                )
        )
    }

// ---------------------------------------------------------------------------------------------
// Building blocks
// ---------------------------------------------------------------------------------------------

/**
 * A soft glow hugging the inside of the edge: a real gaussian blur, the same kind the countdown's
 * text glow uses, so the two read as one light.
 *
 * It is a stroke along the card's outline drawn through a [BlurMaskFilter]. The stroke is centred on
 * the edge, so the half that would spill outside is cut by the `clip` before it — which is why this
 * must come after `clip` — and what is left is a halo fading inward, with no visible end or corners.
 */
private fun Modifier.cardGlow(
    color: Color,
    cornerRadius: Dp,
    alpha: Float = CARD_GLOW_ALPHA,
    thickness: Float = 1f,
): Modifier = drawBehind {
    val paint =
        android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            style = android.graphics.Paint.Style.STROKE
            strokeWidth = CARD_GLOW_STROKE.toPx() * thickness
            this.color = color.copy(alpha = alpha).toArgb()
            maskFilter = BlurMaskFilter(CARD_GLOW_BLUR.toPx(), BlurMaskFilter.Blur.NORMAL)
        }
    val radius = cornerRadius.toPx()
    drawIntoCanvas { it.nativeCanvas.drawRoundRect(0f, 0f, size.width, size.height, radius, radius, paint) }
}

/**
 * The glass surface every panel is built on.
 *
 * The recipe, in this order: `clip` first so the material and the tint follow the rounded corners,
 * then [backgroundMaterial] for the blur, then the tint on top of it, then `padding` so the content
 * clears the edge. Swapping the order flattens the glass.
 */
@Composable
internal fun GlassPanel(
    modifier: Modifier = Modifier,
    width: Dp = PANEL_WIDTH,
    minHeight: Dp = PANEL_MIN_HEIGHT,
    content: @Composable ColumnScope.() -> Unit,
) {
    val borderColor = LocalAccent.current.base.copy(alpha = PANEL_BORDER_ALPHA)
    Column(
        modifier =
            modifier
                .width(width)
                .heightIn(min = minHeight)
                .clip(RoundedCornerShape(PANEL_CORNER_RADIUS))
                .backgroundMaterial(true, PANEL_MATERIAL)
                .background(PANEL_BACKGROUND_TINT)
                .border(PANEL_BORDER_WIDTH, borderColor, RoundedCornerShape(PANEL_CORNER_RADIUS))
                .padding(30.dp, 30.dp, 30.dp, 26.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        content = content,
    )
}

/**
 * A panel's heading. [dimmed] is for a panel whose controls are disabled: the heading loses its glow,
 * which would otherwise make it the brightest thing on a panel that is meant to read as switched off,
 * and fades back.
 */
@Composable
internal fun PanelTitle(text: String, modifier: Modifier = Modifier.fillMaxWidth(), dimmed: Boolean = false) {
    Text(
        text = text,
        style =
            if (dimmed) PicoTheme.typography.titleLarge.withPanelTextShadow()
            else PicoTheme.typography.titleLarge.withTextGlow(),
        color = PicoTheme.colorScheme.labelPrimary,
        textAlign = TextAlign.Center,
        modifier = modifier.alpha(if (dimmed) DIMMED_TITLE_ALPHA else 1f),
    )
}

/**
 * A panel's header: the title centred between an optional button on each side. Both sides reserve the
 * same width whether or not they hold buttons, so the title stays centred either way. [dimmed] mutes
 * the title, not the buttons: they decide what stays usable.
 */
@Composable
internal fun PanelHeader(
    title: String,
    start: (@Composable RowScope.() -> Unit)? = null,
    end: (@Composable RowScope.() -> Unit)? = null,
    dimmed: Boolean = false,
    sideSlots: Int = 1,
) {
    // Each side reserves room for [sideSlots] buttons, so the title stays centred even when one side
    // holds more buttons than the other.
    val sideWidth = ICON_BUTTON_SIZE * sideSlots + HEADER_BUTTON_GAP * (sideSlots - 1)
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.width(sideWidth),
            horizontalArrangement = Arrangement.spacedBy(HEADER_BUTTON_GAP, Alignment.Start),
        ) {
            start?.invoke(this)
        }
        PanelTitle(title, modifier = Modifier.weight(1f), dimmed = dimmed)
        Row(
            modifier = Modifier.width(sideWidth),
            horizontalArrangement = Arrangement.spacedBy(HEADER_BUTTON_GAP, Alignment.End),
        ) {
            end?.invoke(this)
        }
    }
}

/**
 * A small caption introducing a group of controls, aligned to the panel's left edge. [dimmed] fades it
 * with the controls it introduces when they are disabled.
 */
@Composable
internal fun PanelSectionHeading(text: String, dimmed: Boolean = false) {
    Text(
        text = text,
        style = PicoTheme.typography.bodyMedium.withPanelTextShadow(),
        color = PicoTheme.colorScheme.labelSecondary,
        modifier = Modifier.fillMaxWidth().alpha(if (dimmed) LOCKED_CONTENT_ALPHA else 1f),
    )
}

/**
 * Extra air between two sections of a panel, on top of the panel's usual gap between items, so each
 * section reads as its own group.
 */
@Composable
internal fun PanelSectionBreak() {
    Spacer(modifier = Modifier.height(PANEL_SECTION_GAP))
}

/**
 * A soft halo around a panel, in the accent colour, that cuts it out from whatever is behind it — for
 * a dialog standing in front of another panel. The halo spills [HALO_MARGIN] past the panel's edge, so
 * this adds that much transparent room around it: a blurred stroke along the panel's outline.
 */
@Composable
internal fun PanelHalo(content: @Composable () -> Unit) {
    val glow = LocalAccent.current.glow
    Box(
        modifier =
            Modifier.drawBehind {
                    val margin = HALO_MARGIN.toPx()
                    val radius = PANEL_CORNER_RADIUS.toPx()
                    val paint =
                        android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
                            style = android.graphics.Paint.Style.STROKE
                            strokeWidth = HALO_STROKE.toPx()
                            color = glow.copy(alpha = HALO_ALPHA).toArgb()
                            maskFilter = BlurMaskFilter(HALO_BLUR.toPx(), BlurMaskFilter.Blur.NORMAL)
                        }
                    drawIntoCanvas {
                        it.nativeCanvas.drawRoundRect(
                            margin,
                            margin,
                            size.width - margin,
                            size.height - margin,
                            radius,
                            radius,
                            paint,
                        )
                    }
                }
                .padding(HALO_MARGIN)
    ) {
        content()
    }
}

/** A paragraph of reading text on a panel, such as the intro card's explanation. */
@Composable
internal fun PanelBodyText(text: String) {
    Text(
        text = text,
        style = PicoTheme.typography.bodyMedium.withPanelTextShadow(),
        color = PicoTheme.colorScheme.labelPrimary,
        modifier = Modifier.fillMaxWidth(),
    )
}

/** The line of text right under the big time readout. */
@Composable
internal fun PanelSubtitle(text: String, dimmed: Boolean = false) {
    Text(
        text = text,
        style = PicoTheme.typography.bodyLarge.withPanelTextShadow(),
        color = PicoTheme.colorScheme.labelPrimary,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().alpha(if (dimmed) LOCKED_CONTENT_ALPHA else 1f),
    )
}

/** The small caption introducing a group of controls, centred; [dimmed] fades it with controls that are disabled. */
@Composable
internal fun PanelSectionLabel(text: String, dimmed: Boolean = false) {
    Text(
        text = text,
        style = PicoTheme.typography.bodyMedium.withPanelTextShadow(),
        color = PicoTheme.colorScheme.labelSecondary,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().alpha(if (dimmed) LOCKED_CONTENT_ALPHA else 1f),
    )
}

/**
 * The card recipe every tappable thing on a panel repeats. Prefer this over SpatialUI's `Button`,
 * which reads as a flat control next to the glass.
 *
 * Tap works with no input plumbing anywhere: PICO OS delivers controller/hand ray hits on the
 * WindowContainer as ordinary pointer events, and each `AttachmentPanel` is a real `ComposeView`, so
 * from here on it is plain Compose click handling. The three spatial touches are [spatialHoverEffect]
 * (the hover highlight), `indication = LocalIndication.current` (SpatialUI's press glow) and
 * [controllerHapticFeedback] (controller rumble on press).
 *
 * PICO OS composites the hover highlight outside the app process, so any interactor — ray, hand, eye
 * — triggers it without the app ever learning where the user is looking. Order in the chain matters:
 * `clip` comes first so the material, the tint and the highlight all follow the rounded corners, and
 * [spatialHoverEffect] goes before `clickable` so it covers the same area the click does.
 */
@Composable
internal fun PanelCard(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    selected: Boolean = false,
    disabledAlpha: Float = DISABLED_CARD_ALPHA,
    contentPadding: PaddingValues = PaddingValues(20.dp, 16.dp),
    content: @Composable RowScope.() -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val accent = LocalAccent.current
    Row(
        modifier =
            modifier
                .fillMaxWidth()
                .alpha(if (enabled) 1f else disabledAlpha)
                // Real depth: the card sits proud of the panel's glass surface.
                .offset(z = FLOATING_CARD_Z_OFFSET)
                .clip(RoundedCornerShape(PANEL_CARD_CORNER_RADIUS))
                .backgroundMaterial(true, SUBPANEL_MATERIAL)
                .background(
                    if (selected) accent.base.copy(alpha = (SELECTED_TINT_ALPHA * accent.strength).coerceAtMost(1f))
                    else SUBPANEL_BACKGROUND_TINT
                )
                .cardGlow(
                    accent.glow,
                    PANEL_CARD_CORNER_RADIUS,
                    if (selected) SELECTED_GLOW_ALPHA else CARD_GLOW_ALPHA,
                    thickness = if (selected) accent.strength else 1f,
                )
                .then(if (enabled) Modifier.spatialHoverEffect() else Modifier)
                .clickable(
                    enabled = enabled,
                    interactionSource = interactionSource,
                    indication = LocalIndication.current,
                    role = Role.Button,
                    onClick = onClick,
                )
                .controllerHapticFeedback(interactionSource = interactionSource)
                .padding(contentPadding),
        verticalAlignment = Alignment.CenterVertically,
        content = content,
    )
}

/**
 * A round icon button — the header's Customize / Hide UI / Close. The same glass recipe as a
 * [PanelCard], in a circle; [active] (the panel it opens is showing) lights it up in the accent colour.
 */
@Composable
internal fun PanelIconButton(
    painter: Painter,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    enabled: Boolean = true,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val accent = LocalAccent.current
    Box(
        modifier =
            modifier
                .size(ICON_BUTTON_SIZE)
                .alpha(if (enabled) 1f else LOCKED_CONTENT_ALPHA)
                .offset(z = FLOATING_CARD_Z_OFFSET)
                .clip(CircleShape)
                .backgroundMaterial(true, SUBPANEL_MATERIAL)
                .background(
                    if (active) accent.base.copy(alpha = (SELECTED_TINT_ALPHA * accent.strength).coerceAtMost(1f))
                    else SUBPANEL_BACKGROUND_TINT
                )
                .cardGlow(
                    accent.glow,
                    ICON_BUTTON_SIZE / 2,
                    if (active) SELECTED_GLOW_ALPHA else CARD_GLOW_ALPHA,
                    thickness = if (active) accent.strength else 1f,
                )
                .then(if (enabled) Modifier.spatialHoverEffect() else Modifier)
                .clickable(
                    enabled = enabled,
                    interactionSource = interactionSource,
                    indication = LocalIndication.current,
                    role = Role.Button,
                    onClick = onClick,
                )
                .controllerHapticFeedback(interactionSource = interactionSource),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painter,
            contentDescription = contentDescription,
            modifier = Modifier.size(ICON_SIZE),
            tint = PicoTheme.colorScheme.labelPrimary,
        )
    }
}

/**
 * The pill that stays when the panels are hidden: an eye, plus the time left while a countdown runs.
 * [glow] pulses it in the accent colour (0 = resting, 1 = full) to signal the session has ended while the UI is hidden.
 */
@Composable
internal fun PanelChip(
    onClick: () -> Unit,
    glow: Float,
    modifier: Modifier = Modifier,
    content: @Composable RowScope.() -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val accent = LocalAccent.current
    val shape = RoundedCornerShape(percent = 50)
    Row(
        modifier =
            modifier
                .clip(shape)
                .backgroundMaterial(true, PANEL_MATERIAL)
                .background(SUBPANEL_BACKGROUND_TINT)
                .background(accent.base.copy(alpha = 0.3f * glow))
                .cardGlow(accent.glow, ICON_BUTTON_SIZE, CARD_GLOW_ALPHA + (1f - CARD_GLOW_ALPHA) * glow)
                .spatialHoverEffect()
                .clickable(
                    interactionSource = interactionSource,
                    indication = LocalIndication.current,
                    role = Role.Button,
                    onClick = onClick,
                )
                .controllerHapticFeedback(interactionSource = interactionSource)
                .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        content = content,
    )
}

/** The eye (or any glyph) inside a [PanelChip]. */
@Composable
internal fun ChipIcon(painter: Painter, contentDescription: String) {
    Icon(
        painter = painter,
        contentDescription = contentDescription,
        modifier = Modifier.size(ICON_SIZE),
        tint = PicoTheme.colorScheme.labelPrimary,
    )
}

/** The time left, shown beside the eye in a [PanelChip]. */
@Composable
internal fun ChipText(text: String) {
    Text(
        text = text,
        // Digits only, like the countdown: the same font in every language.
        style = PicoTheme.typography.bodyLarge.copy(fontFamily = OnestFontFamily).withTextGlow(),
        color = PicoTheme.colorScheme.labelPrimary,
    )
}

/** The one-line label a [PanelCard] carries when it needs no subtitle. */
@Composable
internal fun RowScope.CardTitle(text: String) {
    Text(
        text = text,
        style = PicoTheme.typography.bodyLarge.withTextGlow(),
        color = PicoTheme.colorScheme.labelPrimary,
        textAlign = TextAlign.Center,
        modifier = Modifier.weight(1f),
    )
}

/** The big readout of the timer's time. */
@Composable
internal fun PanelTimeDisplay(text: String, dimmed: Boolean = false) {
    Text(
        text = text,
        style =
            PicoTheme.typography.headlineLarge.copy(
                // Digits only, so the same font in every language: the countdown does not jump when
                // the language changes.
                fontFamily = OnestFontFamily,
                fontSize = TIME_DISPLAY_FONT_SIZE,
                // Dimmed it loses its glow, like a dimmed title.
                shadow =
                    if (dimmed) PANEL_TEXT_SHADOW
                    else
                        Shadow(
                            color =
                                LocalAccent.current.let { it.base.copy(alpha = (0.8f * it.strength).coerceAtMost(1f)) },
                            offset = Offset.Zero,
                            blurRadius = 24f,
                        ),
            ),
        color = PicoTheme.colorScheme.labelPrimary,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth().alpha(if (dimmed) LOCKED_CONTENT_ALPHA else 1f),
    )
}

// ---------------------------------------------------------------------------------------------
// Time wheels
// ---------------------------------------------------------------------------------------------

internal val WHEEL_GAP = 16.dp

private const val WHEEL_COUNT = 3

/** The longest the wheels' ticks stay filtered if no first layout is ever reported. */
private const val WHEEL_STARTUP_TIMEOUT_MILLIS = 5000L
internal const val WHEEL_ROWS = 5
internal const val LOCKED_WHEELS_ALPHA = 0.4f

/**
 * A wheel starts this many full laps into its (practically endless) list, so it can scroll backwards
 * past 0 as well as forwards past the top — that is what makes the loop work in both directions.
 */
private const val WHEEL_START_LAPS = 1000

/**
 * The hr / min / sec wheels, looping, like a phone's alarm picker.
 *
 * The `initial*` values only place the wheels the first time; afterwards the wheels own their
 * position and report changes through the `on*Change` callbacks (once settled) and the `on*Live`
 * callbacks (continuously, as fractional values, while they scroll). While [locked] the wheels are dimmed
 * and a transparent layer on top swallows every pointer event, so they cannot be scrolled.
 */
@Composable
internal fun PanelTimeWheels(
    initialHours: Int,
    initialMinutes: Int,
    initialSeconds: Int,
    locked: Boolean,
    onHoursChange: (Int) -> Unit,
    onMinutesChange: (Int) -> Unit,
    onSecondsChange: (Int) -> Unit,
    onHoursLive: (Float) -> Unit,
    onMinutesLive: (Float) -> Unit,
    onSecondsLive: (Float) -> Unit,
    hoursUnit: String,
    minutesUnit: String,
    secondsUnit: String,
    modifier: Modifier = Modifier,
) {
    // Each wheel ticks whenever the set of items it shows changes, and that includes its very first
    // layout, so opening the app ran off a burst of ticks as if the minutes were being scrolled to 25.
    // The ticks are filtered until all three wheels have laid out their first items — and two frames
    // more, for the wheels' own collectors to see that change — and sound as usual from then on.
    val systemPlayer = LocalAudioEffectPlayer.current
    val startedUp = remember { mutableStateOf(false) }
    val wheelsLaidOut = remember { mutableIntStateOf(0) }
    LaunchedEffect(wheelsLaidOut.intValue) {
        if (wheelsLaidOut.intValue == WHEEL_COUNT) {
            withFrameNanos {}
            withFrameNanos {}
            startedUp.value = true
        }
    }
    // Safety net: if a wheel never reports a layout, do not leave the wheels silent for good.
    LaunchedEffect(Unit) {
        delay(WHEEL_STARTUP_TIMEOUT_MILLIS)
        startedUp.value = true
    }
    val wheelPlayer =
        remember(systemPlayer) {
            object : SpatialAudioEffectPlayer {
                override fun playSystem(soundEffect: SpatialSoundEffect) {
                    if (startedUp.value) systemPlayer.playSystem(soundEffect)
                }
            }
        }
    val onWheelLaidOut = { wheelsLaidOut.intValue += 1 }

    Box(modifier = modifier.fillMaxWidth().alpha(if (locked) LOCKED_WHEELS_ALPHA else 1f)) {
        CompositionLocalProvider(LocalAudioEffectPlayer provides wheelPlayer) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(WHEEL_GAP),
            ) {
                TimeWheel(24, hoursUnit, initialHours, onHoursChange, onHoursLive, onWheelLaidOut, Modifier.weight(1f))
                TimeWheel(60, minutesUnit, initialMinutes, onMinutesChange, onMinutesLive, onWheelLaidOut, Modifier.weight(1f))
                TimeWheel(60, secondsUnit, initialSeconds, onSecondsChange, onSecondsLive, onWheelLaidOut, Modifier.weight(1f))
            }
        }
        if (locked) {
            Box(
                modifier =
                    Modifier.matchParentSize().pointerInput(Unit) {
                        awaitPointerEventScope {
                            while (true) awaitPointerEvent().changes.forEach { it.consume() }
                        }
                    }
            )
        }
    }
}

@Composable
private fun TimeWheel(
    count: Int,
    unit: String,
    initial: Int,
    onChange: (Int) -> Unit,
    onLiveChange: (Float) -> Unit,
    onLaidOut: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val start = remember { initial }
    val state =
        rememberWheelState(
            count,
            WHEEL_ROWS,
            initialFirstVisibleItemIndex = count * WHEEL_START_LAPS + start,
        )
    // `onSelectedChange` only fires once the wheel stops, so report where it is *while* it moves too:
    // the selected index plus how far it has scrolled toward the next one.
    LaunchedEffect(state) {
        snapshotFlow {
                val items = state.layoutInfo.visibleItemsInfo
                val step = if (items.size > 1) items[1].offset - items[0].offset else items.firstOrNull()?.size ?: 0
                val fraction = if (step > 0) state.firstVisibleItemScrollOffset.toFloat() / step else 0f
                state.firstVisibleItemIndex % count + fraction
            }
            .collect(onLiveChange)
    }
    // Reports once, when the wheel has laid out its first items.
    LaunchedEffect(state) {
        snapshotFlow { state.layoutInfo.visibleItemsInfo.isNotEmpty() }.first { it }
        onLaidOut()
    }
    WheelPicker(
        count = count,
        getItemText = { it.toString() },
        modifier = modifier,
        rowNumber = WHEEL_ROWS,
        isInfinite = true,
        initialSelectedIndex = start,
        state = state,
        onSelectedChange = onChange,
        rightText = { Text(text = unit) },
    )
}

// ---------------------------------------------------------------------------------------------
// Cards side by side
// ---------------------------------------------------------------------------------------------

internal val PANEL_CARD_GAP = 16.dp

/** A row of [HalfPanelCard]s: they split the panel's width evenly, so the panel's size is fixed. */
@Composable
internal fun PanelCardRow(content: @Composable RowScope.() -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(PANEL_CARD_GAP),
        content = content,
    )
}

/** A [PanelCard] that takes an equal share of its [PanelCardRow]. */
@Composable
internal fun RowScope.HalfPanelCard(
    onClick: () -> Unit,
    enabled: Boolean = true,
    selected: Boolean = false,
    disabledAlpha: Float = DISABLED_CARD_ALPHA,
    content: @Composable RowScope.() -> Unit,
) {
    PanelCard(
        onClick = onClick,
        modifier = Modifier.weight(1f),
        enabled = enabled,
        selected = selected,
        disabledAlpha = disabledAlpha,
        content = content,
    )
}

// ---------------------------------------------------------------------------------------------
// Customize panel: model tiles and sound rows
// ---------------------------------------------------------------------------------------------

internal val MODEL_TILE_IMAGE_SIZE = 60.dp
internal val SOUND_PLAY_BUTTON_SIZE = 36.dp
internal val SOUND_CHECK_SIZE = 26.dp

/** A [PanelCard] that takes an equal share of its row, showing a picture over a label; [selected] lights it up with a check. */
@Composable
internal fun RowScope.ModelTile(
    painter: Painter,
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    enabled: Boolean = true,
) {
    PanelCard(
        onClick = onClick,
        modifier = Modifier.weight(1f),
        enabled = enabled,
        selected = selected,
        disabledAlpha = LOCKED_CONTENT_ALPHA,
        contentPadding = CARD_SMALL_PADDING,
    ) {
        Box(modifier = Modifier.weight(1f)) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    painter = painter,
                    contentDescription = null,
                    modifier = Modifier.size(MODEL_TILE_IMAGE_SIZE),
                    tint = Color.Unspecified,
                )
                Text(
                    text = label,
                    style = PicoTheme.typography.bodyMedium.withPanelTextShadow(),
                    color = PicoTheme.colorScheme.labelPrimary,
                )
            }
            if (selected) {
                SelectionCheck(modifier = Modifier.align(Alignment.TopEnd))
            }
        }
    }
}

/**
 * One alarm sound: tapping the row selects it, the play button on the left only previews it
 * ([playing] swaps it for a pause button), and the circle on the right shows the selection — a check
 * when selected, so the state never relies on colour alone. Disabled ([enabled] false) it is dimmed and
 * ignores taps and hover, the play button included.
 */
@Composable
internal fun SoundRow(
    title: String,
    subtitle: String,
    selected: Boolean,
    playing: Boolean,
    onSelect: () -> Unit,
    onPreview: () -> Unit,
    playPainter: Painter,
    pausePainter: Painter,
    checkPainter: Painter,
    enabled: Boolean = true,
) {
    val accent = LocalAccent.current
    PanelCard(
        onClick = onSelect,
        enabled = enabled,
        selected = selected,
        disabledAlpha = LOCKED_CONTENT_ALPHA,
        contentPadding = PaddingValues(12.dp, 8.dp),
    ) {
        val previewInteraction = remember { MutableInteractionSource() }
        Box(
            modifier =
                Modifier.size(SOUND_PLAY_BUTTON_SIZE)
                    .clip(CircleShape)
                    .background(if (playing) accent.base.copy(alpha = 0.6f) else Color.White.copy(alpha = 0.14f))
                    .clickable(
                        enabled = enabled,
                        interactionSource = previewInteraction,
                        indication = LocalIndication.current,
                        role = Role.Button,
                        onClick = onPreview,
                    )
                    .controllerHapticFeedback(interactionSource = previewInteraction),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = if (playing) pausePainter else playPainter,
                contentDescription = stringResource(if (playing) R.string.cd_pause_preview else R.string.cd_preview),
                modifier = Modifier.size(ICON_SIZE * 0.75f),
                tint = PicoTheme.colorScheme.labelPrimary,
            )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = PicoTheme.typography.bodyLarge.withPanelTextShadow(),
                color = PicoTheme.colorScheme.labelPrimary,
            )
            Text(
                text = subtitle,
                style = PicoTheme.typography.bodyMedium.withPanelTextShadow(),
                color = PicoTheme.colorScheme.labelSecondary,
            )
        }
        if (selected) {
            Icon(
                painter = checkPainter,
                contentDescription = stringResource(R.string.cd_selected),
                modifier =
                    Modifier.size(SOUND_CHECK_SIZE)
                        .clip(CircleShape)
                        .background(accent.base)
                        .padding(5.dp),
                tint = accent.onBase,
            )
        } else {
            Box(modifier = Modifier.size(SOUND_CHECK_SIZE).border(2.dp, Color.White.copy(alpha = 0.55f), CircleShape))
        }
    }
}

/** The small check badge, in the accent colour, on a selected [ModelTile]. */
@Composable
private fun SelectionCheck(modifier: Modifier = Modifier) {
    val accent = LocalAccent.current
    Icon(
        painter = painterResource(R.drawable.ic_check),
        contentDescription = stringResource(R.string.cd_selected),
        modifier = modifier.size(22.dp).clip(CircleShape).background(accent.base).padding(4.dp),
        tint = accent.onBase,
    )
}

// ---------------------------------------------------------------------------------------------
// Inline choice: a caption with a few small choices beside it (the language picker)
// ---------------------------------------------------------------------------------------------

internal val CHOICE_CHIP_WIDTH = 116.dp

/** A caption on the left and its choices ([ChoiceChip]s) on the right, on one line. */
@Composable
internal fun PanelChoiceRow(label: String, content: @Composable RowScope.() -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = label,
            style = PicoTheme.typography.bodyMedium.withPanelTextShadow(),
            color = PicoTheme.colorScheme.labelSecondary,
            modifier = Modifier.weight(1f),
        )
        content()
    }
}

/** One small choice in a [PanelChoiceRow]: a compact [PanelCard] that lights up when [selected]. */
@Composable
internal fun ChoiceChip(text: String, selected: Boolean, onClick: () -> Unit) {
    PanelCard(
        onClick = onClick,
        modifier = Modifier.width(CHOICE_CHIP_WIDTH),
        selected = selected,
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
    ) {
        CardTitle(text)
    }
}
