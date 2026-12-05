package org.godotengine.plugin.android.LiveWallpaper

import android.content.Context
import android.util.Log
import android.view.MotionEvent
import android.view.SurfaceHolder
import org.godotengine.godot.Godot
import org.godotengine.godot.GodotHost
import org.godotengine.godot.gl.GLSurfaceView
import org.godotengine.godot.plugin.GodotPluginRegistry

fun Logwp(msg: String) {
    Log.v("godotwp", msg)
}

class GodotWallpaper(private val context: Context) : GodotHost {

    private val mGodot: Godot by lazy { Godot.getInstance(context) }
    var godotGLRenderViewLW: GodotGLRenderViewWP? = null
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

    fun InitRenderView() {
        if (godotGLRenderViewLW == null) {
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

    fun SurfaceUpdated() {
        mSurfaceHolder?.let { holder ->
            godotGLRenderViewLW?.surfaceDestroyed(holder)
            godotGLRenderViewLW?.surfaceCreated(holder)
        }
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
        isNativeEngineInitialized = false
    }

    override fun getActivity() = null

    override fun getGodot(): Godot {
        return mGodot
    }
}
