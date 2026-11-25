package com.pico.theelectricfactory.vibelab.content

import androidx.compose.runtime.withFrameNanos
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.math.EulerAngles
import com.pico.spatial.core.math.Quat
import com.pico.spatial.core.math.Vector3
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * The "time is up" animation: the timer model crouches, springs up and back and turns to the viewer, rocks
 * gently while it hangs there, drops, squashes on landing and wobbles back to rest. Squash and
 * stretch make it feel soft and alive.
 *
 * Two things move, each on the entity that suits it:
 *  - the scene's **root** carries the hop, the move back, the turn and the rocking;
 *  - the **model** showing (see [TimerScene]) carries squash and stretch, so it deforms about its own base and stays on the
 *    ground (scaling the root would slide it around the root's origin instead).
 *
 * Phases, all driven by one clock:
 *  1. **Anticipate** — crouches (squash) before jumping.
 *  2. **Rise** — springs up (stretch) and back, turning to face the viewer.
 *  3. **Hang** — stays up, rocking side to side.
 *  4. **Drop** — comes back down (stretching as it falls), turning back.
 *  5. **Land** — squashes on impact, then springs back and settles with a small bounce.
 *
 * The rest poses are captured from the scene when bound, and restored when the animation ends or is
 * cancelled. Squash and stretch keep the volume constant — the model gets as much wider as it gets
 * shorter — which is what makes it read as soft rather than as plain scaling.
 *
 * Writes the entities' transforms directly, once per frame, rather than going through Compose state,
 * so nothing recomposes while it runs. Call [shake] from a coroutine on the main thread.
 */
internal class TimerShake {
    private var root: TransformComponent? = null
    private var restPosition = Vector3(0f, 0f, 0f)
    private var restRotation = Quat()

    private var model: TransformComponent? = null
    private var restScale = Vector3(1f, 1f, 1f)

    /** Captures the scene root's rest pose. Call after the root has been placed, and once. */
    fun bindRoot(scene: Entity) {
        val rootTransform = scene.components[TransformComponent::class.java] ?: return
        root = rootTransform
        restPosition = Vector3(rootTransform.position.x, rootTransform.position.y, rootTransform.position.z)
        restRotation = Quat(rootTransform.quaternion)
    }

    /** Points the squash and stretch at the model that is showing, whose resting scale is [restScale]. */
    fun bindModel(modelTransform: TransformComponent, restScale: Vector3) {
        model = modelTransform
        this.restScale = restScale
    }

    suspend fun shake() {
        val target = root ?: return
        try {
            var startNanos = -1L
            while (true) {
                val nanos = withFrameNanos { it }
                if (startNanos < 0) startNanos = nanos
                val seconds = (nanos - startNanos) / NANOS_PER_SECOND
                if (seconds >= DURATION_SECONDS) break

                val lift = lift(seconds)
                // Rocking only while it hangs in the air: the envelope is 0 outside the hang, eased in and out.
                val hang = hangEnvelope(seconds)
                val rock = ROCK_DEGREES * hang * wave(seconds, ROCK_HZ)
                // The tremble: small, fast and a different speed on each axis, laid over the rocking so it
                // reads as a rattle and not as a second, faster rock.
                val trembleX = TREMBLE_METERS * hang * wave(seconds, TREMBLE_SIDE_HZ)
                val trembleY = TREMBLE_METERS * 0.6f * hang * wave(seconds, TREMBLE_LIFT_HZ)
                val trembleRoll = TREMBLE_DEGREES * hang * wave(seconds, TREMBLE_ROLL_HZ)
                val tremblePitch = TREMBLE_DEGREES * 0.7f * hang * wave(seconds, TREMBLE_PITCH_HZ)
                target.setPosition(
                    Vector3(
                        restPosition.x + trembleX,
                        restPosition.y + HOP_METERS * lift + trembleY,
                        restPosition.z - BACKWARD_METERS * lift,
                    )
                )
                target.setQuaternion(
                    restRotation * EulerAngles(tremblePitch, TURN_DEGREES * lift, rock + trembleRoll).toQuat()
                )

                val stretch = stretch(seconds)
                val sideways = 1f / sqrt(stretch) // keeps the volume constant
                model?.setScaleVector(
                    Vector3(restScale.x * sideways, restScale.y * stretch, restScale.z * sideways)
                )
            }
        } finally {
            target.setPosition(restPosition)
            target.setQuaternion(restRotation)
            model?.setScaleVector(restScale)
        }
    }

    /** 0 at rest, 1 fully up: nothing while it crouches, then shoots up, hangs, drops, and bounces once on landing. */
    private fun lift(seconds: Float): Float =
        when {
            seconds < ANTICIPATE_END -> 0f
            seconds < RISE_END -> 1f - (1f - progress(seconds, ANTICIPATE_END, RISE_END)).let { it * it * it }
            seconds < HANG_END -> 1f
            seconds < DROP_END -> 1f - progress(seconds, HANG_END, DROP_END).let { it * it }
            else -> {
                val u = progress(seconds, DROP_END, DURATION_SECONDS)
                BOUNCE * sin(PI.toFloat() * u) * (1f - u)
            }
        }

    /**
     * The height scale: below 1 is squashed, above 1 is stretched. Crouch, stretch as it springs up,
     * neutral while it hangs, stretch as it falls, a hard squash on impact, then a damped spring back.
     */
    private fun stretch(seconds: Float): Float =
        when {
            seconds < ANTICIPATE_END ->
                1f - (1f - CROUCH) * sin(PI.toFloat() / 2f * progress(seconds, 0f, ANTICIPATE_END))
            seconds < RISE_END -> {
                val u = progress(seconds, ANTICIPATE_END, RISE_END)
                CROUCH + (1f - CROUCH) * u + SPRING_STRETCH * sin(PI.toFloat() * u)
            }
            seconds < HANG_END -> 1f
            seconds < DROP_END -> 1f + FALL_STRETCH * progress(seconds, HANG_END, DROP_END)
            else -> {
                val landed = seconds - DROP_END
                if (landed < IMPACT_SECONDS) {
                    // The falling stretch collapses into the squash.
                    val u = landed / IMPACT_SECONDS
                    val eased = 1f - (1f - u) * (1f - u)
                    (1f + FALL_STRETCH) + (IMPACT_SQUASH - (1f + FALL_STRETCH)) * eased
                } else {
                    // Damped spring around 1: starts at the squash, overshoots, settles.
                    val v = (landed - IMPACT_SECONDS) / (DURATION_SECONDS - DROP_END - IMPACT_SECONDS)
                    1f - (1f - IMPACT_SQUASH) * exp(-SPRING_DAMPING * v) * cos(2f * PI.toFloat() * SPRING_CYCLES * v)
                }
            }
        }

    /** 1 in the middle of the hang, easing to 0 where it starts and ends. */
    private fun hangEnvelope(seconds: Float): Float {
        if (seconds < RISE_END || seconds > HANG_END) return 0f
        return sin(PI.toFloat() * progress(seconds, RISE_END, HANG_END))
    }

    private fun progress(seconds: Float, from: Float, to: Float): Float = (seconds - from) / (to - from)

    private fun wave(seconds: Float, hertz: Float): Float = sin(2f * PI.toFloat() * hertz * seconds)
}

private const val NANOS_PER_SECOND = 1_000_000_000f

// Timeline, in seconds from the start.
private const val ANTICIPATE_END = 0.15f
private const val RISE_END = 0.35f
private const val HANG_END = 1.1f
private const val DROP_END = 1.35f
private const val DURATION_SECONDS = 1.9f

/**
 * How high it hops, and how far it moves back, away from the viewer, in meters. It moves back and not
 * forward so the hop stays inside the container, whose front edge is right where the model stands.
 */
private const val HOP_METERS = 0.035f
private const val BACKWARD_METERS = 0.03f

/** How far it turns while up, in degrees; negate it if it turns away from the viewer instead. */
private const val TURN_DEGREES = 20f

/** The rocking while it hangs: how far it tips each way, and how many tips per second. */
private const val ROCK_DEGREES = 7f
private const val ROCK_HZ = 3.5f

/**
 * The tremble while it hangs, on top of the rocking: how far it shakes (meters and degrees at most)
 * and how fast on each axis. Kept small — large amplitudes read as a buzz, not as a shiver.
 */
private const val TREMBLE_METERS = 0.005f
private const val TREMBLE_DEGREES = 2f
private const val TREMBLE_SIDE_HZ = 13f
private const val TREMBLE_LIFT_HZ = 17f
private const val TREMBLE_ROLL_HZ = 11f
private const val TREMBLE_PITCH_HZ = 15f

/** The landing bounce, as a fraction of the full hop. */
private const val BOUNCE = 0.15f

// Squash and stretch, as height scales (width follows to keep the volume).

/** The crouch before the jump. */
private const val CROUCH = 0.82f

/** Extra stretch at the middle of the spring up, on top of the crouch easing back to 1. */
private const val SPRING_STRETCH = 0.2f

/** How stretched it is by the time it lands. */
private const val FALL_STRETCH = 0.15f

/** The height scale at the moment of impact, and how long the collapse into it takes. */
private const val IMPACT_SQUASH = 0.78f
private const val IMPACT_SECONDS = 0.07f

/** The spring back after impact: how fast it dies out, and how many wobbles it makes. */
private const val SPRING_DAMPING = 4f
private const val SPRING_CYCLES = 1.5f
