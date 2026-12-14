package io.github.winerar.cube.system

import android.graphics.Paint
import android.os.SystemClock
import android.service.wallpaper.WallpaperService
import android.view.Choreographer
import android.view.SurfaceHolder
import io.github.winerar.cube.CubeApp
import io.github.winerar.cube.art.CENTRE_SHARE
import io.github.winerar.cube.art.CORNER_ON
import io.github.winerar.cube.art.EDGE_SHARE
import io.github.winerar.cube.art.cubePaint
import io.github.winerar.cube.art.drawCube
import io.github.winerar.cube.art.pageColor
import kotlin.math.PI

/** One full turn takes this long, in ms: slow enough to be calm, fast enough to be seen. */
const val TURN_PERIOD_MS = 60_000L

/** Frames are drawn this often, in ms (30 a second): at 6° a second, more would show nothing. */
private const val FRAME_MS = 33L

/** The cube's turn at a moment: corner-on at the start, then round once a period. */
fun yawAt(ms: Long): Float = CORNER_ON + (2 * PI * (ms % TURN_PERIOD_MS) / TURN_PERIOD_MS).toFloat()

/**
 * The turning cube as a live wallpaper, meant for the lock screen. It draws only while
 * visible, at 30 frames a second on the GPU canvas, and stops the moment it is hidden:
 * behind the launcher (which is opaque), with the screen off, nothing runs.
 */
class CubeWallpaper : WallpaperService() {
	override fun onCreateEngine(): Engine = CubeEngine()

	private inner class CubeEngine : Engine(), Choreographer.FrameCallback {
		private var visible = false
		private var width = 0
		private var height = 0
		private var paint: Paint? = null
		private var page = 0

		override fun onSurfaceChanged(holder: SurfaceHolder, format: Int, w: Int, h: Int) {
			super.onSurfaceChanged(holder, format, w, h)
			width = w
			height = h
			paint = null
			if (visible) draw()
		}

		override fun onVisibilityChanged(shown: Boolean) {
			visible = shown
			val choreographer = Choreographer.getInstance()
			choreographer.removeFrameCallback(this)
			if (shown) {
				paint = null // the theme may have changed while hidden
				choreographer.postFrameCallback(this)
			}
		}

		override fun onSurfaceDestroyed(holder: SurfaceHolder) {
			visible = false
			Choreographer.getInstance().removeFrameCallback(this)
			super.onSurfaceDestroyed(holder)
		}

		override fun doFrame(frameTimeNanos: Long) {
			if (!visible) return
			draw()
			Choreographer.getInstance().postFrameCallbackDelayed(this, FRAME_MS)
		}

		private fun draw() {
			if (width == 0 || height == 0) return
			val p = paint ?: themed().also { paint = it }
			val canvas = runCatching { surfaceHolder.lockHardwareCanvas() }.getOrNull() ?: return
			try {
				drawCube(canvas, width, height, yawAt(SystemClock.uptimeMillis()), p, page)
			} finally {
				surfaceHolder.unlockCanvasAndPost(canvas)
			}
		}

		private fun themed(): Paint {
			val prefs = (application as CubeApp).prefs
			page = pageColor(prefs.inverted)
			val density = resources.displayMetrics.density
			return cubePaint(prefs.lines, prefs.inverted, density, width / 2f, height * CENTRE_SHARE, width * EDGE_SHARE)
		}
	}
}
