package io.github.winerar.cube.wallpaper

import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.WindowManager
import androidx.core.graphics.createBitmap
import io.github.winerar.cube.art.CubeArt
import io.github.winerar.cube.art.ICON_POSE

/** The still picture: the cube corner-on, at rest, in the theme's ink. */
fun drawStill(width: Int, height: Int, art: CubeArt): Bitmap =
	createBitmap(width, height).also { art.draw(Canvas(it), width, height, ICON_POSE) }

/** Ways to put the cube on the screens the system draws. */
class Wallpapers(private val context: Context) {
	/** The system's preview of the live cube; there the user sets it for home, lock or both. */
	fun livePreview(): Intent =
		Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER)
			.putExtra(WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT, ComponentName(context, CubeWallpaper::class.java))

	/** The list of every live wallpaper, if a system has no direct preview. */
	fun liveChooser(): Intent = Intent(WallpaperManager.ACTION_LIVE_WALLPAPER_CHOOSER)

	/**
	 * Sets the still cube on the lock screen only, for a system that allows no live wallpaper
	 * there. Blocks for a moment: call it off the main thread. True once it is set.
	 */
	fun setStillLock(art: CubeArt): Boolean {
		val manager = WallpaperManager.getInstance(context)
		if (!manager.isWallpaperSupported || !manager.isSetWallpaperAllowed) return false
		val screen = context.getSystemService(WindowManager::class.java).maximumWindowMetrics.bounds
		val still = drawStill(screen.width(), screen.height(), art)
		return try {
			manager.setBitmap(still, null, true, WallpaperManager.FLAG_LOCK) != 0
		} catch (_: Exception) {
			false
		} finally {
			still.recycle()
		}
	}
}
