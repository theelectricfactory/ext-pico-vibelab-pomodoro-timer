package com.pico.theelectricfactory.vibelab.content

import android.util.Log
import androidx.compose.runtime.withFrameNanos
import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.InteractableComponent
import com.pico.spatial.core.ecs.TransformComponent
import com.pico.spatial.core.math.Vector3

/**
 * The 3D side of the timer: the authored scene holds one copy of every model, all in the same place,
 * and exactly one of them is enabled at a time — the one the user picked in Customize.
 *
 * Owns what depends on which model is showing: which one is enabled, which dial turns
 * ([TimerDial]), which model squashes and stretches when time runs out ([TimerShake]), and the little
 * "pop" when the model is swapped. Everything is looked up by node name once, in [bind].
 *
 * Entities and transforms must be touched on the main thread; callers are `SpatialView` callbacks and
 * launched effects, which both are.
 */
internal class TimerScene {
    private class Rig(val entity: Entity, val transform: TransformComponent, val restScale: Vector3)

    private val rigs = LinkedHashMap<TimerModelChoice, Rig>()
    private var current: TimerModelChoice? = null
    private var root: Entity? = null

    val dial = TimerDial()
    val shake = TimerShake()

    /** True once [bind] has found the models. */
    val isBound: Boolean
        get() = rigs.isNotEmpty()

    /** Looks the models up under [scene], the root loaded from the editor bundle, and makes them tappable. */
    fun bind(scene: Entity) {
        root = scene
        shake.bindRoot(scene)
        for (choice in TimerModelChoice.entries) {
            val entity = findByPrefix(scene, choice.nodePrefix)
            val transform = entity?.components?.get(TransformComponent::class.java)
            if (entity == null || transform == null) {
                Log.w(TAG, "No node starting with \"${choice.nodePrefix}\" in the scene: the ${choice.name} model is unavailable")
                continue
            }
            val scale = transform.scaleVector
            // Tapping a model brings the UI back from minimal mode, so every model needs a collider.
            entity.createCollisionShapes(recursive = true)
            entity.components.set(InteractableComponent())
            rigs[choice] = Rig(entity, transform, Vector3(scale.x, scale.y, scale.z))
        }
    }

    /** The first node below [scene], searching level by level, whose name starts with [prefix]. */
    private fun findByPrefix(scene: Entity, prefix: String): Entity? {
        val queue = ArrayDeque<Entity>()
        queue.addAll(scene.getChildren())
        while (queue.isNotEmpty()) {
            val node = queue.removeFirst()
            if (node.getName().startsWith(prefix, ignoreCase = true)) return node
            queue.addAll(node.getChildren())
        }
        return null
    }

    /** Shows [choice] and hides the others, and moves the dial and the shake over to it. */
    fun select(choice: TimerModelChoice) {
        val rig = rigs[choice] ?: return
        for ((other, otherRig) in rigs) otherRig.entity.enabled = other == choice
        current = choice
        dial.bind(rig.entity)
        shake.bindModel(rig.transform, rig.restScale)
        fitAndCentre(rig.entity)
    }

    /**
     * Sizes and places the scene's root so the showing model — measured from its actual geometry — is
     * [TARGET_MODEL_SIZE_METERS] across at its longest, with its middle at the middle of the container,
     * where the panels are centred too.
     *
     * Measuring means the models need not be authored at one size, scale or position — each is
     * brought to the same footprint — so swapping in new ones needs no re-measuring by hand. Only the
     * root is scaled, uniformly, so a model's own scale stays what the shake and the pop expect.
     *
     * Moves the root's rest position, so it is re-captured for the shake; call it while the model is
     * still, not mid-animation.
     */
    private fun fitAndCentre(model: Entity) {
        val root = root ?: return
        val rootTransform = root.components[TransformComponent::class.java] ?: return
        val bounds = model.getVisualBounds(relativeTo = null, recursive = true, enabledOnly = true)
        val longest = maxOf(bounds.size.x, bounds.size.y, bounds.size.z)
        if (bounds.isEmpty() || longest <= 0f) {
            Log.w(TAG, "No visual bounds for \"${model.getName()}\": leaving the scene where it is")
            return
        }

        // Scaling the root by k about its origin takes the model's middle from c to origin + k * (c - origin).
        val k = TARGET_MODEL_SIZE_METERS / longest
        val origin = rootTransform.position
        val centre = bounds.center
        val scaledCentre =
            Vector3(
                origin.x + k * (centre.x - origin.x),
                origin.y + k * (centre.y - origin.y),
                origin.z + k * (centre.z - origin.z),
            )
        val scale = rootTransform.scaleVector.x * k
        rootTransform.setScaleVector(Vector3(scale, scale, scale))
        rootTransform.setPosition(
            Vector3(origin.x - scaledCentre.x, origin.y - scaledCentre.y, origin.z - scaledCentre.z)
        )
        shake.bindRoot(root)
    }

    /** The pop that makes a freshly swapped model feel like it arrived: it grows from 90% to 100%, with a touch of overshoot. */
    suspend fun pop(choice: TimerModelChoice) {
        val rig = rigs[choice] ?: return
        try {
            var startNanos = -1L
            while (true) {
                val nanos = withFrameNanos { it }
                if (startNanos < 0) startNanos = nanos
                val t = ((nanos - startNanos) / NANOS_PER_SECOND / POP_SECONDS).coerceAtMost(1f)
                val factor = POP_FROM + (1f - POP_FROM) * easeOutBack(t)
                rig.transform.setScaleVector(
                    Vector3(rig.restScale.x * factor, rig.restScale.y * factor, rig.restScale.z * factor)
                )
                if (t >= 1f) break
            }
        } finally {
            rig.transform.setScaleVector(rig.restScale)
        }
    }

    /** True if [entity] is the showing model or something inside it, such as the mesh a tap landed on. */
    fun isPartOfCurrentModel(entity: Entity): Boolean {
        val model = current?.let { rigs[it]?.entity } ?: return false
        var node: Entity? = entity
        while (node != null) {
            if (node === model) return true
            node = node.getParent()
        }
        return false
    }

    private fun easeOutBack(t: Float): Float {
        val c1 = 1.70158f
        val c3 = c1 + 1f
        val u = t - 1f
        return 1f + c3 * u * u * u + c1 * u * u
    }
}

/**
 * How big the model is shown: the longest side of its bounding box, in meters. The timer is the hero
 * of the composition, so it has to hold its own between two panels about 0.46 m tall. Every model is
 * brought to this, whatever its authored size.
 */
internal const val TARGET_MODEL_SIZE_METERS = 0.33f

private const val TAG = "TimerScene"
private const val NANOS_PER_SECOND = 1_000_000_000f
private const val POP_SECONDS = 0.22f
private const val POP_FROM = 0.9f
