package com.pico.theelectricfactory.vibelab.content

import com.pico.spatial.core.ecs.Entity
import com.pico.spatial.core.ecs.resource.AssetBundle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The packed scene bundle, in `app/src/main/assets`. */
private const val SCENE_BUNDLE = "editor-asset.bundle"

/**
 * The scene's key in that bundle: its path under the editor project's `Sources/`, without the
 * extension (the `runtimeSceneKey` in `editor-asset.scenes.json`).
 */
private const val SCENE_NAME = "Scenes/MyScene"

/**
 * Loads the 3D scene from the bundle packed into the app's assets.
 *
 * Load off the main thread, and close the bundle straight after — the [Entity] outlives the handle.
 *
 * Every call returns a fresh [Entity].
 */
internal suspend fun loadEditorScene(): Entity {
    val bundle = withContext(Dispatchers.IO) { AssetBundle.load("asset://$SCENE_BUNDLE") }
    val scene = Entity.loadSuspend(modelName = SCENE_NAME, bundle = bundle)
    bundle.close()
    return scene
}
