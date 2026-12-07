package org.godotengine.plugin.android.LiveWallpaper

import android.content.Context
import android.util.Log
import android.view.MotionEvent
import android.view.SurfaceHolder
import android.content.pm.PackageManager
import org.godotengine.godot.Godot
import org.godotengine.godot.GodotLib
import org.godotengine.plugin.android.LiveWallpaper.vk.GodotVkRenderViewWP
import org.godotengine.godot.GodotHost
import org.godotengine.godot.gl.GLSurfaceView
import org.godotengine.godot.plugin.GodotPluginRegistry

fun Logwp(msg: String) {
    Log.v("godotwp", msg)
}

class GodotWallpaper(private val context: Context) : GodotHost {

    private val mGodot: Godot by lazy { Godot.getInstance(context) }
    var godotGLRenderViewLW: GodotGLRenderViewWP? = null
    var godotVkRenderViewLW: GodotVkRenderViewWP? = null
    private var nativeRenderer: String? = null
    var wpPlugin: LiveWallpaper? = null
    private var mSurfaceHolder: SurfaceHolder? = null
    private var isNativeEngineInitialized = false

    fun onCreate() {
        mGodot.onStart(this)
    }

    fun InitNativeEngine() {
        if (!isNativeEngineInitialized) {
            if (!mGodot.initEngine(this, emptyList())) {
                throw IllegalStateException("Unable to initialize engine native layer")
            }
            isNativeEngineInitialized = true
        }
    }

    fun SetSurfaceHolder(holder: SurfaceHolder) {
        mSurfaceHolder = holder
    }

    private fun meetsVulkanRequirements(): Boolean {
        val pm = context.packageManager ?: return false
        return pm.hasSystemFeature(PackageManager.FEATURE_VULKAN_HARDWARE_LEVEL, 1) &&
            pm.hasSystemFeature(PackageManager.FEATURE_VULKAN_HARDWARE_VERSION, 0x401000)
    }

    /** "vulkan" or "opengl3", from the project settings (incl. feature overrides) and the device. */
    private fun getNativeRenderer(): String {
        nativeRenderer?.let { return it }
        val info = GodotLib.getRendererInfo(meetsVulkanRequirements())
        Logwp("renderer info: driver=${info[0]} (orig ${info[1]}) method=${info[2]}")
        val r = if (info[0] == "vulkan") "vulkan" else "opengl3"
        nativeRenderer = r
        return r
    }

    fun IsVulkan() = godotVkRenderViewLW != null

    fun InitRenderView() {
        if (godotGLRenderViewLW == null && godotVkRenderViewLW == null) {
            if (getNativeRenderer() == "vulkan") {
                godotVkRenderViewLW = GodotVkRenderViewWP(context, mGodot).also {
                    mGodot.renderView = it
                    it.startRenderer()
                }
                InitPlugins()
                SurfaceUpdated()
                return
            }
            godotGLRenderViewLW = object : GodotGLRenderViewWP(context, mGodot) {
                override fun getHolder(): SurfaceHolder {
                    return mSurfaceHolder!!
                }
            }.apply {
                PreRender()
                setRenderer(GetRenderer())
                renderMode = GLSurfaceView.RENDERMODE_CONTINUOUSLY
            }
            mGodot.renderView = godotGLRenderViewLW
            InitPlugins()
        } else {
            SurfaceUpdated()
        }
    }

    fun SurfaceUpdated(width: Int = 0, height: Int = 0) {
        mSurfaceHolder?.let { holder ->
            godotVkRenderViewLW?.let { it.surfaceChanged(holder, width, height); return }
            godotGLRenderViewLW?.surfaceDestroyed(holder)
            godotGLRenderViewLW?.surfaceCreated(holder)
        }
    }

    /** Vulkan only: the active engine's surface is gone, stop drawing until a new one arrives. */
    fun SurfaceDestroyed(holder: SurfaceHolder) {
        if (holder === mSurfaceHolder) godotVkRenderViewLW?.surfaceDestroyed()
    }

    fun InitPlugins() {
        mGodot.renderView?.queueOnRenderThread {
            for (plugin in GodotPluginRegistry.getPluginRegistry().allPlugins) {
                plugin.onRegisterPluginWithGodotNative()
                if (plugin.pluginName == "LiveWallpaper") {
                    wpPlugin = plugin as LiveWallpaper?
                }
            }
        }
    }

    fun onTouchEvent(event: MotionEvent?) {
        if (event != null) {
            godotGLRenderViewLW?.onTouchEvent(event)
            godotVkRenderViewLW?.onTouchEvent(event)
        }
    }

    fun Pause() {
        mGodot.onPause(this)
    }

    fun Resume() {
        mGodot.onResume(this)
    }

    fun Destroy() {
        try {
            mGodot.onDestroy(this)
        } catch (e: Exception) {
            Log.e("godotwp", "Error during Godot.onDestroy", e)
        }
        godotGLRenderViewLW = null
        godotVkRenderViewLW = null
        nativeRenderer = null
        isNativeEngineInitialized = false
    }

    override fun getActivity() = null

    override fun getGodot(): Godot {
        return mGodot
    }
}
