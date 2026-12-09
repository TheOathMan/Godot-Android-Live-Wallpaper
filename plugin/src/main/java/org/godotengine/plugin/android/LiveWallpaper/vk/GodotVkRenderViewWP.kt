package org.godotengine.plugin.android.LiveWallpaper.vk

import android.annotation.SuppressLint
import android.content.Context
import android.view.MotionEvent
import android.view.SurfaceHolder
import android.view.SurfaceView
import org.godotengine.godot.Godot
import org.godotengine.godot.GodotLib
import org.godotengine.godot.GodotRenderView
import org.godotengine.godot.input.GodotInputHandler

/**
 * Vulkan counterpart of GodotGLRenderViewWP: renders with Godot's Vulkan renderers
 * (Mobile / Forward+) directly into the surface of the WallpaperService.Engine.
 * The SurfaceView itself is never shown; Godot only requires one (getView()).
 */
@SuppressLint("ViewConstructor")
class GodotVkRenderViewWP(context: Context, godot: Godot) : SurfaceView(context), GodotRenderView {

    private val inputHandler = GodotInputHandler(context, godot)
    private val renderer = VkRendererWP()
    private val thread = VkThreadWP(renderer)
    private var started = false

    override fun getView(): SurfaceView = this

    override fun startRenderer() {
        if (!started) { started = true; thread.start() }
    }

    override fun queueOnRenderThread(event: Runnable) = thread.queueEvent(event)

    /** New or resized wallpaper surface. */
    fun surfaceChanged(holder: SurfaceHolder, width: Int, height: Int) {
        val s = holder.surface ?: return
        if (!s.isValid) return
        val w = if (width > 0) width else holder.surfaceFrame.width()
        val h = if (height > 0) height else holder.surfaceFrame.height()
        thread.setSurface(s, w, h)
    }

    fun surfaceDestroyed() = thread.clearSurface()

    override fun onActivityPaused() {
        thread.setResumed(false)
        thread.queueEvent { GodotLib.focusout(); renderer.onPause() }
    }

    override fun onActivityStopped() = thread.setResumed(false)

    override fun onActivityStarted() {}

    override fun onActivityResumed() {
        thread.queueEvent { renderer.onResume(); GodotLib.focusin() }
        thread.setResumed(true)
    }

    override fun blockingExitRenderer(blockingTimeInMs: Long): Boolean = thread.requestExitAndWait(blockingTimeInMs)

    fun requestRenderThreadExitAndWait() { thread.requestExitAndWait() }

    override fun getInputHandler(): GodotInputHandler = inputHandler

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean = inputHandler.onTouchEvent(event)

    override fun configurePointerIcon(pointerType: Int, imagePath: String, hotSpotX: Float, hotSpotY: Float) {}
    override fun setPointerIcon(pointerType: Int) {}
    override fun canCapturePointer(): Boolean = false
}
