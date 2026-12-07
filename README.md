<p align="center">
  <img src="pictures/wp1.png" alt="wp1" width="300" style="margin-right: 20px;" />
  <img src="pictures/wp2.png" alt="wp2" width="300" />
</p>
<p align="center" style="color: #888888; font-size: small;">
  The Moon Application (<a href="https://play.google.com/store/apps/details?id=com.oproject.themoon" style="color: #888888;">Android</a>, <a href="https://apps.apple.com/app/the-moon-simulation/id6526486262" style="color: #888888;">iOS</a>)
</p>


# Godot Android Live Wallpaper
Make your Godot Android application run in the background as a live wallpaper. This plugin is available in the Asset Library [`here`](https://godotengine.org/asset-library/asset/4340). To download the released plugin files go to the [`Release`](https://github.com/TheOathMan/Godot-Android-Live-Wallpaper/releases) section. To learn more about Godot Android Live Wallpaper plugin, read more. 

This project template is from [`Android Plugin Template`](https://github.com/m4gr3d/Godot-Android-Plugin-Template). Also see [`Creating Android plugins`](https://docs.godotengine.org/en/4.0/tutorials/platform/android/android_plugin.html) for more details about Godot plugins for android.

## How to setup
* Extract `GodotLiveWallpaperPlugin.zip` file.
* Drag the`addons` folder to your project's `res://` root folder.
* Go to Project -> Project settings -> Plugins.
* Enable `LiveWallpaper` plugin.
* Go to Project then click Reload Current Project.
* Add `LiveWallpaper` node using the `+` add-node button in the Scene tab.

## Before Export
* Go to Project -> Install Android Build Template.
* From Project -> Export -> Android, Enable 'Use Gradle Build'.
* **Vulkan renderers (Mobile / Forward+):** disable `display/window/frame_pacing/android/enable_frame_pacing` (Project Settings -> Display -> Window -> Frame Pacing -> Android). Godot's frame pacing library (Swappy) needs an Activity, which a wallpaper service doesn't have, so the wallpaper process aborts on its first frame otherwise. A feature-tag override (e.g. `enable_frame_pacing.wallpaper=false`) is enough if only the wallpaper export uses Vulkan. The export plugin prints an error if it's still on.

## How to use
Once the `LiveWallpaper` node has been added to the scene. You can:
* reference it from any script and start live wallpaper service by calling `start_live_wallpaper_service()` method
```
$LiveWallpaper.start_live_wallpaper_service()
```
* Connect to its signals by clicking connect from the Node tab. For example, connecting to signal visibility_changed(visibility:bool) to receive visibility updates, or from code as follows

```
$LiveWallpaper.visibility_changed.connect(is_user_viewing_my_wallpaper)
```
## Live Wallpaper settings

<p align="center">
  <img src="pictures/wp_settings.png" alt="wp1" width="300" style="margin: 30px;" />
</p>

A `LiveWallpaper` docked tab is going to show up next to Filesystem. From there you can set the wallpaper name and preview picture. The wallpaper name is going to show up in the live wallpaper picker, and the preview picture is going to show up as a thumbnail. Other metadata such as author and context URL are optional if you toggled show `Info In Preview` on.

## Tip
I recommend adding `*/Editor/*` to your `Project`->`Export`->[Any Platform Preset]->`Resources`->`Filter to exclude folders from project`. This will prevent any assets inside a folder named `Editor` from being included in the Export including some Editor-only files from this plugin.

## Building the plugin
To build the plugin from source, you either download Android Studio from [here](https://developer.android.com/studio), then open the project in Android Studio and build it, or you can use the command line. To build from the command line, you need to have the [Android SDK](https://developer.android.com/studio) and JDK 17 installed.

- Open the terminal in the project's root directory, and run this command:
```
compile "Wallpaper Name" "path/to/your/thumbnail.png"
```
- Make sure the thumbnail is in PNG format and its filename contains only lowercase letters with no spaces or numbers.

- the `compile` command is a windows batch file, so if you are on Linux or MacOS or just want to use `gradlew` directly, you can run this command instead: 
```
./gradlew assemble
```

- If everything goes as expected, static debug and release libraries will be compiled into the `plugin/addons/Android/LiveWallpaper/bin` folder. After that, copy `addons` folder into your Godot project folder then continue with the [steps.](#How-to-setup).


## Known Issues
* Setting the app as a live wallpaper for the lock screen, home screen, or both will always set it to both in Android 14. A workaround is to set it manually from the device wallpaper settings.

* Samsung's One UI launcher doesn't call the [`onOffsetsChanged()`](https://developer.android.com/reference/android/service/wallpaper/WallpaperService.Engine#onOffsetsChanged(float,%20float,%20float,%20float,%20int,%20int)) callback. This has been seen on Samsung devices for years, from the Note 8 to the Galaxy S23, so the `homescreen_count_updated` and `on_offsets_changed` signals don't work on stock Samsung launchers. Switching to a third-party launcher fixes it, but that's not practical for production, so I recommend emulating home screen scrolling with Godot's touch input instead.

* **Glow leaks native memory on Android (Compatibility renderer).** On Godot 4.7.2 with an Adreno 660 GPU, glow leaks about 0.3 MB per frame, so the wallpaper process is killed for running out of memory after a few minutes. It also happens in a normal activity, so the plugin isn't the cause. Disabling `Environment.glow_enabled` fixes it. Reported by [@thojaw](https://github.com/thojaw) in [#6](https://github.com/TheOathMan/Godot-Android-Live-Wallpaper/issues/6).

* **Battery drain from the default audio driver.** The wallpaper process keeps an audio stream open (`AudioMix` wakelock) even when no sound is playing, which accounted for about 80% of the app's battery use in `batterystats`. Setting `audio/driver/driver` to `Dummy` for the wallpaper export avoids it, but it disables all audio. Reported by [@thojaw](https://github.com/thojaw) in [#6](https://github.com/TheOathMan/Godot-Android-Live-Wallpaper/issues/6).

## Important Considerations:

* The plugin will attempt to run your entire Godot application as a background live wallpaper, including handling all touch inputs. Therefore, ensure you query is_live_wallpaper() function to delete or limit frame rate and free resources that are not essential to the live wallpaper process, such as UI elements. Check the sample project in the [`release`](https://github.com/TheOathMan/Godot-Android-Live-Wallpaper/releases) section for a working implementation of this.

* The plugin runs in the background, so be mindful of memory usage and power consumption once your app starts running as a live wallpaper. The plugin provides callback signals such as 'trim_memory' and 'visibility_changed'. Although the app pauses when it is no longer visible, ensure that you do not run intensive tasks when it becomes visible again.


## Technical Disclaimer: Modified GLSurfaceView

This plugin ships a **modified copy of Godot's `GLSurfaceView`**
(`plugin/src/main/java/org/godotengine/plugin/android/LiveWallpaper/gl/GLSurfaceViewWP.java`).

**Why:** A live wallpaper runs inside Android's `WallpaperService.Engine`, whose surface
lifecycle requires the render thread to be synchronized with surface create/destroy,
pause/resume and resize events. Android's original `GLSurfaceView` did this by blocking
the calling thread until the GL thread finished. Godot removed those waits to fix ANRs and
StrictMode violations reported in Google Play Console, which breaks wallpaper rendering.
This plugin restores them in a separate class. All changes are marked `[WP]` in the file.

**Scope:** `GLSurfaceViewWP` is only used when your app is running **as a live wallpaper**.
When your app runs normally, it uses Godot's own `GLSurfaceView` and is unaffected.

**Requirements:** `GLSurfaceViewWP` is used with the **Compatibility** renderer (OpenGL ES).

**What this means for you:**
- This is a workaround, not an officially supported Godot or Android approach.
- Wallpaper lifecycle events can block the calling thread while the GL thread finishes its
  work, so a stalled render thread may cause ANRs in the wallpaper process.
- Behavior may vary across devices, Android versions and launchers, and may need updating
  when Godot changes its Android rendering code.
- Please report stalls, black screens or ANRs with device and Android version details.

The file is derived from Godot (MIT) and AOSP (Apache 2.0); original notices are preserved.

## Technical Disclaimer: Vulkan render path

With the **Mobile** or **Forward+** renderer, the plugin uses its own Vulkan render view
(`plugin/src/main/java/org/godotengine/plugin/android/LiveWallpaper/vk/`). The renderer is
picked automatically from the project settings via `GodotLib.getRendererInfo()`, so the
same plugin build works for Compatibility and Vulkan exports.

**Why a copy:** Godot's `GodotVulkanRenderView`, `VkSurfaceView`, `VkThread` and `VkRenderer`
are `internal` and expect their own `SurfaceView`. `VkThreadWP` and `VkRendererWP` are
modeled after Godot 4.7.2's versions; the wallpaper engine hands its surface to the render
thread, and `GodotLib.resize(surface, ...)` lets Godot rebuild the swapchain whenever the
wallpaper surface changes (`DisplayServerAndroid::reset_window`). On surface destruction the
render thread is blocked for up to 500 ms until the current frame is done.

**What this means for you:**
- Like the GL path, this depends on Godot's Android internals and may need updating when
  Godot changes its Vulkan render thread.
- Frame pacing (Swappy) must be off for the wallpaper export, see [Before Export](#before-export).
- Tested on a Galaxy S21 FE (Adreno 660, Android 16) with Godot 4.7.2 and the Mobile
  renderer: stable 30 fps (capped with `Engine.max_fps`), surviving screen off/on, lock
  screen and app updates. Memory use was about 280 MB vs. about 215 MB with Compatibility
  in the same project.
