package org.godotengine.plugin.android.LiveWallpaper.vk

import android.util.Log
import android.view.Surface
import org.godotengine.godot.GodotLib
import org.godotengine.godot.plugin.GodotPluginRegistry

/** Copy of Godot's internal VkRenderer (4.7.2), which is not accessible from plugins. */
internal class VkRendererWP {
    private val registry: GodotPluginRegistry = GodotPluginRegistry.getPluginRegistry()
    var initialized = false
        private set
    private var rendererResumed = false

    fun initialize(): Boolean {
        if (!initialized && rendererResumed) {
            Log.v("godotwp", "VkRendererWP initialize")
            initialized = true
        }
        return initialized
    }

    fun onSurfaceCreated(surface: Surface) {
        GodotLib.newcontext(surface)
        for (p in registry.allPlugins) p.onVkSurfaceCreated(surface)
    }

    fun onSurfaceChanged(surface: Surface, width: Int, height: Int) {
        GodotLib.resize(surface, width, height)
        for (p in registry.allPlugins) p.onVkSurfaceChanged(surface, width, height)
    }

    fun onDrawFrame() {
        GodotLib.step()
        for (p in registry.allPlugins) p.onVkDrawFrame()
    }

    fun onResume() {
        rendererResumed = true
        GodotLib.onRendererResumed()
    }

    fun onPause() {
        rendererResumed = false
        GodotLib.onRendererPaused()
    }

    fun onRenderThreadExiting() {
        Log.v("godotwp", "VkRendererWP: destroying engine")
        GodotLib.ondestroy()
    }
}
