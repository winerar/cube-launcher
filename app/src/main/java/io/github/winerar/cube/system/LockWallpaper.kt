package io.github.winerar.cube.system

import android.app.WallpaperManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.WindowManager
import androidx.core.graphics.createBitmap
import io.github.winerar.cube.art.CENTRE_SHARE
import io.github.winerar.cube.art.CORNER_ON
import io.github.winerar.cube.art.EDGE_SHARE
import io.github.winerar.cube.art.cubePaint
import io.github.winerar.cube.art.drawCube
import io.github.winerar.cube.art.pageColor
import io.github.winerar.cube.ui.Lines
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The still lock screen picture: the cube corner-on, in the theme's ink. */
fun drawLockArt(width: Int, height: Int, density: Float, lines: Lines, inverted: Boolean): Bitmap {
	val out = createBitmap(width, height)
	val edge = width * EDGE_SHARE
	val paint = cubePaint(lines, inverted, density, width / 2f, height * CENTRE_SHARE, edge)
	drawCube(Canvas(out), width, height, CORNER_ON, paint, pageColor(inverted))
	return out
}

/**
 * Puts the cube on the lock screen. The launcher cannot draw the lock screen itself, but
 * any app may set its wallpaper (a normal permission, granted at install).
 */
class LockWallpaper(private val context: Context) {
	/** The system's live wallpaper preview for the turning cube; there the user picks the lock screen. */
	fun turningPicker(): Intent =
		Intent(WallpaperManager.ACTION_CHANGE_LIVE_WALLPAPER)
			.putExtra(WallpaperManager.EXTRA_LIVE_WALLPAPER_COMPONENT, ComponentName(context, CubeWallpaper::class.java))

	/** Sets the still cube; true once it is set. */
	suspend fun apply(lines: Lines, inverted: Boolean): Boolean = withContext(Dispatchers.Default) {
		val manager = WallpaperManager.getInstance(context)
		if (!manager.isWallpaperSupported || !manager.isSetWallpaperAllowed) return@withContext false
		val screen = context.getSystemService(WindowManager::class.java).maximumWindowMetrics.bounds
		val art = drawLockArt(screen.width(), screen.height(), context.resources.displayMetrics.density, lines, inverted)
		try {
			withContext(Dispatchers.IO) { manager.setBitmap(art, null, true, WallpaperManager.FLAG_LOCK) } != 0
		} catch (_: Exception) {
			false
		} finally {
			art.recycle()
		}
	}
}
