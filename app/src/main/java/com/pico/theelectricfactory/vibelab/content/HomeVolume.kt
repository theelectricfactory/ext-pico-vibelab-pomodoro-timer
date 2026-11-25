package com.pico.theelectricfactory.vibelab.content

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.pico.spatial.core.container.SpatialViewContent
import com.pico.spatial.core.ecs.DirectionalLightComponent
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.OpacityControllerComponent
import com.pico.spatial.core.ecs.PointLightComponent
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.math.Color4
import com.pico.spatial.core.math.EulerAngles
import com.pico.spatial.core.math.Vector3
import com.pico.spatial.ui.foundation.content.SpatialView
import com.pico.spatial.ui.foundation.gesture.TargetEntity
import com.pico.spatial.ui.foundation.gesture.detectSpatialTapGesture
import com.pico.spatial.ui.platform.LengthUnit
import com.pico.spatial.ui.platform.LocalPhysicalLengthConverter
import kotlin.math.cos
import kotlin.math.sin

/**
 * The app's root 3D content: the authored scene (the 3D timers, from `:editor-asset` — see
 * [loadEditorScene] and [TimerScene]) with the timer panel, the Customize panel and the Show UI chip.
 *
 * The panel pattern: `attachments` declares each panel with an `id`, `initial` looks the same `id`
 * back up as an entity, places it, and adds it to the scene. The `id` is the only link between the
 * two lambdas. Positions are in **meters**, and an [AttachmentPanel] declared without a `size` wraps
 * its content, so a panel's real size comes from Compose.
 *
 * Layout: the 3D timer in the middle, the timer panel on one side and the Customize panel on the other,
 * both turned slightly toward the user so they form a V around it. The Customize panel is shown only
 * while it is open, and in minimal mode — [AppSettings.uiHidden] — both panels fade out and the chip
 * fades in beside the timer.
 *
 * State lives here ([TimerState], [AppSettings]) and the panels stay stateless.
 */
@Composable
fun HomeVolume() {
    val settings = rememberAppSettings()
    val alarm = rememberAlarmPlayer()
    val appContext = LocalContext.current.applicationContext
    // When a countdown runs out: the chosen alarm, and a system notification in case nobody is looking.
    val timer =
        rememberTimerState(
            onFinished = {
                alarm.play(settings.soundIndex)
                notifyTimerFinished(appContext, settings.language)
            }
        )
    // Stopping throws away the time counted so far, so the Stop button asks first (see StopDialog).
    var confirmingStop by remember { mutableStateOf(false) }
    val scene = remember { TimerScene() }
    val panels = remember { PanelEntities() }
    val chipPulse = remember { Animatable(0f) }
    val context = LocalContext.current

    // Minimal mode fades the panels out and the chip in; Customize also fades when it is closed.
    val homeAlpha by animateFloatAsState(if (settings.uiHidden) 0f else 1f, tween(FADE_MILLIS))
    val customizeAlpha by
        animateFloatAsState(if (settings.uiHidden || !settings.customizeOpen) 0f else 1f, tween(FADE_MILLIS))
    val chipAlpha by animateFloatAsState(if (settings.uiHidden) 1f else 0f, tween(FADE_MILLIS))
    // The intro card shows until it is closed for good, and steps aside in minimal mode like the panels.
    val introAlpha by
        animateFloatAsState(if (settings.uiHidden || settings.introDismissed) 0f else 1f, tween(FADE_MILLIS))
    val dialogAlpha by animateFloatAsState(if (confirmingStop && !settings.uiHidden) 1f else 0f, tween(FADE_MILLIS))

    // Nothing left to confirm once the countdown has ended on its own, or the UI was hidden.
    LaunchedEffect(timer.isActive, settings.uiHidden) {
        if (!timer.isActive || settings.uiHidden) confirmingStop = false
    }

    // Picking another model swaps the 3D object right away, with a small pop. Before the scene has
    // loaded there is nothing to swap: `initial` selects the saved model itself once it has.
    LaunchedEffect(settings.model) {
        if (scene.isBound) {
            scene.select(settings.model)
            scene.pop(settings.model)
        }
    }

    // Customize locks while a countdown is under way, so a sound still being previewed would play on
    // with no way to stop it from the panel: starting the timer stops it.
    LaunchedEffect(timer.isActive) { if (timer.isActive) alarm.stop() }

    // The model rattles each time a countdown runs out. Launched effects run on the main thread, which
    // is what the entity's transform needs; the first run (count 0) is just the initial composition.
    LaunchedEffect(timer.finishCount) { if (timer.finishCount > 0) scene.shake.shake() }

    // With the panels hidden there is nobody to see the session end, so the chip pulses three times.
    LaunchedEffect(timer.finishCount) {
        if (timer.finishCount > 0 && settings.uiHidden) {
            repeat(CHIP_PULSES) {
                chipPulse.animateTo(1f, tween(PULSE_UP_MILLIS))
                chipPulse.animateTo(0f, tween(PULSE_DOWN_MILLIS))
            }
        }
    }

    // Panels are laid out in dp but placed in meters. The 3D timer stands in the middle of the container
    // and a panel on each side of it; TimerScene sizes and centres whichever model is showing.
    val converter = LocalPhysicalLengthConverter.current
    fun meters(dp: Dp): Float = converter.dpToLength(dp, LengthUnit.Meters)
    val chipX = MODEL_HALF_WIDTH_METERS + CHIP_GAP_METERS
    val introY = meters(PANEL_MIN_HEIGHT / 2 + INTRO_GAP + INTRO_ESTIMATED_HEIGHT / 2)

    // The panels form a shallow V open toward the user, which gives them volume, with the model in the
    // hollow of it. Each is turned by PANEL_V_DEGREES about its own centre, so the centres are placed
    // so that the inner edges sit [MODEL_CLEARANCE] from the middle. Turning a panel by the angle moves
    // its inner edge back and its outer edge toward the user by half its width times sin(angle),
    // symmetrically, so keeping both centres at the container's middle depth keeps the pair centred in
    // depth too — and puts the inner edges just behind the model's middle, clear of it.
    val halfWidth = meters(PANEL_WIDTH) / 2
    val centreX = meters(MODEL_CLEARANCE) + halfWidth * cos(Math.toRadians(PANEL_V_DEGREES.toDouble())).toFloat()
    val leftPanel = PanelPose(-centreX, 0f, PANEL_V_DEGREES)
    val rightPanel = PanelPose(centreX, 0f, -PANEL_V_DEGREES)
    val timerPanel = if (TIMER_PANEL_ON_RIGHT) rightPanel else leftPanel
    val customizePanel = if (TIMER_PANEL_ON_RIGHT) leftPanel else rightPanel
    // The confirmation stands in front of the timer panel, facing the same way: moved along the
    // panel's facing direction, which its turn swings off straight ahead.
    val timerFacing = Math.toRadians(timerPanel.yawDegrees.toDouble())
    val stopDialog =
        PanelPose(
            timerPanel.x + DIALOG_FORWARD_METERS * sin(timerFacing).toFloat(),
            timerPanel.z + DIALOG_FORWARD_METERS * cos(timerFacing).toFloat(),
            timerPanel.yawDegrees,
        )

    SpatialView(
        // Tapping the 3D timer brings the UI back from minimal mode. The target is narrowed to the
        // model: a bare `any()` would swallow the taps meant for the panels.
        modifier =
            Modifier.pointerInput(Unit) {
                detectSpatialTapGesture(context, TargetEntity.any { scene.isPartOfCurrentModel(it) }) {
                    if (settings.uiHidden) settings.showUi()
                }
            },
        initial = { content, attachments ->
            loadEditorScene().apply {
                // Placed at the container's middle; `scene.select` below then scales it to fit and
                // moves it so the model's own middle is there.
                components[TransformComponent::class.java]?.setPosition(Vector3(0f, 0f, 0f))
                content.addEntity(this)
                scene.bind(this)
                scene.select(settings.model)
            }

            addTimerLights(content)

            panels.home = attachments.entity(id = HOME_PANEL_ID)?.also { place(it, content, timerPanel) }
            panels.customize =
                attachments.entity(id = CUSTOMIZE_PANEL_ID)?.also { place(it, content, customizePanel) }
            panels.chip =
                attachments.entity(id = CHIP_ID)?.also { place(it, content, PanelPose(chipX, 0f, 0f, CHIP_Y)) }
            panels.intro =
                attachments.entity(id = INTRO_ID)?.also { place(it, content, PanelPose(0f, 0f, 0f, introY)) }
            panels.dialog = attachments.entity(id = STOP_DIALOG_ID)?.also { place(it, content, stopDialog) }
            panels.apply(homeAlpha, customizeAlpha, chipAlpha, introAlpha, dialogAlpha)
        },
        // Runs after `initial` and again whenever something it reads changes: the dial's target (every
        // second while counting down, continuously while a wheel is scrolled) and the panels' fades.
        update = { _, _ ->
            scene.dial.pointAt(timer.dialSeconds)
            panels.apply(homeAlpha, customizeAlpha, chipAlpha, introAlpha, dialogAlpha)
        },
        attachments = {
            // Each attachment is its own composition, so each sets up its own language and accent.
            AttachmentPanel(id = HOME_PANEL_ID) {
                PanelSurroundings(settings) {
                    HomePanel(
                        timer = timer,
                        customizeOpen = settings.customizeOpen,
                        onToggleCustomize = settings::toggleCustomize,
                        introOpen = !settings.introDismissed,
                        onToggleIntro = settings::toggleIntro,
                        onHideUi = settings::hideUi,
                        onRequestStop = { confirmingStop = true },
                        dimmed = confirmingStop,
                    )
                }
            }
            AttachmentPanel(id = CUSTOMIZE_PANEL_ID) {
                PanelSurroundings(settings) {
                    CustomizePanel(settings = settings, alarm = alarm, enabled = !timer.isActive)
                }
            }
            AttachmentPanel(id = STOP_DIALOG_ID) {
                PanelSurroundings(settings) {
                    StopDialog(
                        onCancel = { confirmingStop = false },
                        onConfirm = {
                            timer.stop()
                            confirmingStop = false
                        },
                    )
                }
            }
            AttachmentPanel(id = INTRO_ID) {
                PanelSurroundings(settings) { IntroCard(onClose = settings::dismissIntro) }
            }
            AttachmentPanel(id = CHIP_ID) {
                PanelSurroundings(settings) {
                    ShowUiChip(
                        timeLeft = if (timer.isRunning) formatMinutesSeconds(timer.displaySeconds) else null,
                        glow = chipPulse.value,
                        onShowUi = settings::showUi,
                    )
                }
            }
        },
    )
}

/**
 * What every panel is drawn in: the interface language the user picked and the accent colour of the
 * model showing. Changing either redraws the panels in place.
 */
@Composable
private fun PanelSurroundings(settings: AppSettings, content: @Composable () -> Unit) {
    ProvideLanguage(settings.language) { ProvideAccent(settings.model.accent, content) }
}

/** The panel entities, kept so their opacity can follow the fades. */
private class PanelEntities {
    var home: Entity? = null
    var customize: Entity? = null
    var chip: Entity? = null
    var intro: Entity? = null
    var dialog: Entity? = null

    /** Sets each panel's opacity, and switches fully faded-out ones off so they cannot be tapped. */
    fun apply(homeAlpha: Float, customizeAlpha: Float, chipAlpha: Float, introAlpha: Float, dialogAlpha: Float) {
        fade(home, homeAlpha)
        fade(customize, customizeAlpha)
        fade(chip, chipAlpha)
        fade(intro, introAlpha)
        fade(dialog, dialogAlpha)
    }

    private fun fade(entity: Entity?, alpha: Float) {
        entity ?: return
        entity.components.set(OpacityControllerComponent(alpha.coerceIn(0f, 1f)))
        entity.enabled = alpha > INVISIBLE_BELOW
    }
}

/** Where a panel stands, in meters, and how far it is turned about the vertical axis, in degrees. */
private class PanelPose(val x: Float, val z: Float, val yawDegrees: Float, val y: Float = 0f)

private fun place(entity: Entity, content: SpatialViewContent, pose: PanelPose) {
    entity.components[TransformComponent::class.java]?.apply {
        setPosition(Vector3(pose.x, pose.y, pose.z))
        setQuaternion(EulerAngles(0f, pose.yawDegrees, 0f).toQuat())
    }
    content.addEntity(entity)
}

/**
 * Lights the timer models: a soft directional light from above and in front for overall brightness,
 * plus a point light close to the model so the clearcoat picks up a highlight.
 *
 * The scene authored in Spatial Editor carries no lights of its own, and only materials that support
 * lighting (the models' PBR ones) respond to these. Intensities are the knobs to turn.
 */
private fun addTimerLights(content: SpatialViewContent) {
    val sun =
        Entity().apply {
            components.set(DirectionalLightComponent(Color4.WHITE, SUN_INTENSITY))
            components[TransformComponent::class.java]?.setQuaternion(EulerAngles(-40f, -20f, 0f).toQuat())
        }
    val bulb =
        Entity().apply {
            components.set(PointLightComponent(Color4.WHITE, BULB_INTENSITY, BULB_RADIUS_METERS))
            components[TransformComponent::class.java]?.setPosition(BULB_POSITION)
        }
    content.addEntity(sun)
    content.addEntity(bulb)
}

private const val SUN_INTENSITY = 625f
private const val BULB_INTENSITY = 500f
private const val BULB_RADIUS_METERS = 1.2f

/** In front of and above the timer model, in the volume's coordinates (meters). */
private val BULB_POSITION = Vector3(0f, 0.12f, 0.35f)

private const val HOME_PANEL_ID = "home_panel"
private const val CUSTOMIZE_PANEL_ID = "customize_panel"
private const val CHIP_ID = "show_ui_chip"
private const val INTRO_ID = "intro_card"
private const val STOP_DIALOG_ID = "stop_dialog"


/** How far in front of the timer panel the stop confirmation stands, in meters. */
private const val DIALOG_FORWARD_METERS = 0.08f

/**
 * The intro card stands centred above the 3D timer, its bottom edge [INTRO_GAP] above the panels' top.
 * Panels are placed by their centre, so its centre goes half its height higher; the card wraps its
 * text, so that height is an estimate. Keep the container tall enough for it (see the manifest).
 */
private val INTRO_GAP = 70.dp
private val INTRO_ESTIMATED_HEIGHT = 260.dp

/** Fade of the panels and the chip when the UI is hidden or shown, or Customize opens or closes. */
private const val FADE_MILLIS = 180

/** Below this opacity a panel is switched off entirely. */
private const val INVISIBLE_BELOW = 0.01f

private const val CHIP_PULSES = 3
private const val PULSE_UP_MILLIS = 180
private const val PULSE_DOWN_MILLIS = 220

/**
 * How far each panel is turned toward the middle, in degrees: the V they form. Small on purpose — more
 * and the outer edges swing far enough toward the user that the text gets hard to read. Negate it if
 * the panels form a peak (outer edges away from the user) instead of a V.
 */
private const val PANEL_V_DEGREES = 9f

/** Which side of the 3D timer the timer panel stands on; Customize takes the other. */
private const val TIMER_PANEL_ON_RIGHT = true

/**
 * Half the model's footprint, in meters: [TimerScene] brings every model to [TARGET_MODEL_SIZE_METERS]
 * at its longest side and puts its middle at the container's middle, so this holds for all of them.
 */
private const val MODEL_HALF_WIDTH_METERS = TARGET_MODEL_SIZE_METERS / 2f

/**
 * How far each panel's inner edge is from the middle, in dp: half the model's footprint (about 206 dp;
 * the world is 0.8 mm per dp) plus about 65 dp of air. The panels' inner edges are also set back a
 * little by the V, which gives the model extra room.
 *
 * The container is sized for this: each panel plus its clearance on both sides, plus a margin — see
 * `pico.spatial.windowcontainer.defaultsize` in the manifest, which must be at least that wide.
 */
private val MODEL_CLEARANCE = 270.dp

/** The chip sits this far (meters) off the model's edge, at the model's height. */
private const val CHIP_GAP_METERS = 0.09f
private const val CHIP_Y = 0f
