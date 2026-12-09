package org.godotengine.plugin.android.LiveWallpaper.vk

import android.util.Log
import android.view.Surface
import java.util.concurrent.TimeUnit
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

/**
 * Vulkan render thread for the live wallpaper, modeled after Godot's internal VkThread (4.7.2).
 * Difference: the surface does not come from an own SurfaceView but is handed in by the
 * WallpaperService.Engine (setSurface). Pause/resume is driven by the wallpaper host.
 */
internal class VkThreadWP(private val renderer: VkRendererWP) : Thread("VkThreadWP") {
    companion object { private const val TAG = "godotwp" }

    private val eventQueue = ArrayList<Runnable>()
    private val lock = ReentrantLock()
    private val cond = lock.newCondition()
    private var shouldExit = false
    private var exited = false
    private var resumed = false
    private var surfaceChanged = false
    private var surface: Surface? = null
    private var width = 0
    private var height = 0
    /** true while step() runs on the current surface (used to block in surfaceDestroyed). */
    private var drawing = false

    private val readyToDraw get() = surface != null && resumed

    fun queueEvent(event: Runnable) = lock.withLock { eventQueue.add(event); cond.signalAll() }

    fun setResumed(r: Boolean) = lock.withLock { resumed = r; cond.signalAll() }

    fun setSurface(s: Surface, w: Int, h: Int) = lock.withLock {
        surface = s; width = w; height = h; surfaceChanged = true; cond.signalAll()
    }

    /** Surface gone: blocks (max. 500 ms) until the current frame is done, so Vulkan does not draw to a dead surface. */
    fun clearSurface() = lock.withLock {
        surface = null
        cond.signalAll()
        var waitNs = TimeUnit.MILLISECONDS.toNanos(500)
        while (drawing && waitNs > 0) waitNs = cond.awaitNanos(waitNs)
    }

    fun requestExitAndWait(timeInMs: Long = Long.MAX_VALUE): Boolean = lock.withLock {
        shouldExit = true
        cond.signalAll()
        var waitNs = if (timeInMs == Long.MAX_VALUE) Long.MAX_VALUE else TimeUnit.MILLISECONDS.toNanos(timeInMs)
        while (!exited && waitNs > 0) {
            try { waitNs = cond.awaitNanos(waitNs) } catch (_: InterruptedException) { currentThread().interrupt(); break }
        }
        exited
    }

    override fun run() {
        try {
            while (true) {
                var event: Runnable? = null
                lock.withLock {
                    while (true) {
                        if (shouldExit) return
                        if (eventQueue.isNotEmpty()) { event = eventQueue.removeAt(0); break }
                        if (readyToDraw) {
                            val s = surface!!
                            if (!renderer.initialized && renderer.initialize()) renderer.onSurfaceCreated(s)
                            if (renderer.initialized) {
                                if (surfaceChanged) { renderer.onSurfaceChanged(s, width, height); surfaceChanged = false }
                                drawing = true
                                break
                            }
                        }
                        cond.await()
                    }
                }
                if (event != null) { event!!.run(); continue }
                try { renderer.onDrawFrame() } finally {
                    lock.withLock { drawing = false; cond.signalAll() }
                }
            }
        } catch (ex: InterruptedException) {
            Log.i(TAG, "VkThreadWP interrupted", ex)
        } catch (ex: IllegalStateException) {
            Log.i(TAG, "VkThreadWP IllegalStateException", ex)
        } finally {
            lock.withLock {
                Log.d(TAG, "VkThreadWP exiting")
                renderer.onRenderThreadExiting()
                exited = true
                cond.signalAll()
            }
        }
    }
}
