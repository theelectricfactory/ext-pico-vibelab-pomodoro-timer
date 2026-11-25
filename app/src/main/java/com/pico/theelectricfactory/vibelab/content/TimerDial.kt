package com.pico.theelectricfactory.vibelab.content

import android.util.Log
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.math.Quat
import com.pico.spatial.core.math.Vector3
import java.util.IdentityHashMap

/**
 * The timer model's turning top. One full turn is [SECONDS_PER_TURN] of time, so a duration longer
 * than an hour winds it more than once, and it comes back to its rest pose — the zero mark — when
 * the countdown reaches zero.
 *
 * Every model has its own dial, so [bind] is called again each time the user picks another model. The
 * rest rotation of each dial is captured from the authored scene the first time it is seen, rather
 * than assumed, so the models can be re-posed in Spatial Editor without touching this code — and not
 * captured again later, when the dial may be sitting turned.
 */
internal class TimerDial {
    private var transform: TransformComponent? = null
    private var restRotation = Quat()
    private val restRotations = IdentityHashMap<Entity, Quat>()
    private var lastSeconds: Float? = null

    /** Points the dial at the one inside [model], and puts it where the timer currently says. */
    fun bind(model: Entity) {
        val dial = findDial(model)
        val dialTransform = dial?.components?.get(TransformComponent::class.java)
        if (dial == null || dialTransform == null) {
            Log.w(TAG, "No dial node under \"${model.getName()}\": the dial will not turn")
            transform = null
            return
        }
        transform = dialTransform
        restRotation = restRotations.getOrPut(dial) { Quat(dialTransform.quaternion) }
        lastSeconds?.let { pointAt(it) }
    }

    /**
     * The model's dial: the first node below it whose name contains "dial". The models are authored
     * apart and do not agree on the name (`Timer_Dial`, `Dial`, ...), so it is matched loosely.
     */
    private fun findDial(model: Entity): Entity? {
        val queue = ArrayDeque<Entity>()
        queue.addAll(model.getChildren())
        while (queue.isNotEmpty()) {
            val node = queue.removeFirst()
            if (node.getName().contains(DIAL_NODE_HINT, ignoreCase = true)) return node
            queue.addAll(node.getChildren())
        }
        return null
    }

    fun pointAt(seconds: Float) {
        lastSeconds = seconds
        val turns = seconds / SECONDS_PER_TURN
        val angle = DIAL_DIRECTION * turns * TWO_PI
        transform?.setQuaternion(restRotation * Quat(Vector3(0f, 1f, 0f), angle))
    }
}

/** Node names are the contract with the scene authored in Spatial Editor — see `MyScene.usda`. */
private const val DIAL_NODE_HINT = "dial"

private const val SECONDS_PER_TURN = 3600f
private const val TWO_PI = (2 * Math.PI).toFloat()

/** -1 turns the dial clockwise seen from above as time grows; +1 reverses it. */
private const val DIAL_DIRECTION = -1f

private const val TAG = "TimerDial"
