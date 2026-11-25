package com.pico.theelectricfactory.vibelab.platform

import android.os.Bundle
import com.pico.spatial.ui.platform.stub.SpatialLaunchActivity
import com.pico.theelectricfactory.vibelab.content.requestNotificationPermission

/**
 * The whole activity. [SpatialLaunchActivity] hosts the WindowContainer described by the
 * `pico.spatial.windowcontainer.*` meta-data in the manifest, and routes PICO OS controller/hand
 * ray hits into the hosted view hierarchy as ordinary Android pointer events — which is what makes
 * tapping panels work without any extra input plumbing.
 */
class LaunchActivity : SpatialLaunchActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // The end-of-countdown notification needs this on Android 13 and later; the system asks once.
        requestNotificationPermission(this)
    }
}
