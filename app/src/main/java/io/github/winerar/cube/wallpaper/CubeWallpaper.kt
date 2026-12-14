package io.github.winerar.cube.wallpaper

import android.app.WallpaperColors
import android.app.WallpaperManager
import android.graphics.Color
import android.os.Bundle
import android.os.SystemClock
import android.service.wallpaper.WallpaperService
import android.view.SurfaceHolder
import io.github.winerar.cube.Prefs
import io.github.winerar.cube.art.Lines
import io.github.winerar.cube.art.PRISM
import io.github.winerar.cube.art.PRISM_INVERTED

/**
 * The cube as a live wallpaper, for the home and lock screens. It turns and comes and goes
 * on its own, turns a quarter with each home screen page and with a tap on an empty spot,
 * each as the settings say. It draws only while seen, on the GPU canvas, at most 60 frames
 * a second.
 */
class CubeWallpaper : WallpaperService() {
	override fun onCreateEngine(): Engine = CubeEngine()

	private inner class CubeEngine : Engine() {
		private val prefs = Prefs(this@CubeWallpaper)
		private val density get() = resources.displayMetrics.density
		private var width = 0
		private var height = 0
		private var unlisten: () -> Unit = {}

		private val scene = Scene(prefs.art(density), prefs.motion) { draw ->
			if (width > 0 && height > 0) {
				val canvas = runCatching { surfaceHolder.lockHardwareCanvas() }.getOrNull()
				if (canvas != null) {
					try {
						draw(canvas, width, height)
					} finally {
						surfaceHolder.unlockCanvasAndPost(canvas)
					}
				}
			}
		}

		override fun onCreate(surfaceHolder: SurfaceHolder) {
			super.onCreate(surfaceHolder)
			unlisten = prefs.listen {
				scene.theme(prefs.art(density), prefs.motion)
				if (!prefs.pages) scene.scrollTo(0f)
				notifyColorsChanged()
			}
		}

		override fun onDestroy() {
			unlisten()
			scene.show(false)
			super.onDestroy()
		}

		override fun onSurfaceChanged(holder: SurfaceHolder, format: Int, w: Int, h: Int) {
			super.onSurfaceChanged(holder, format, w, h)
			width = w
			height = h
			scene.drawNow(SystemClock.uptimeMillis())
		}

		override fun onSurfaceRedrawNeeded(holder: SurfaceHolder) {
			super.onSurfaceRedrawNeeded(holder)
			scene.drawNow(SystemClock.uptimeMillis())
		}

		override fun onVisibilityChanged(visible: Boolean) = scene.show(visible)

		override fun onSurfaceDestroyed(holder: SurfaceHolder) {
			scene.show(false)
			super.onSurfaceDestroyed(holder)
		}

		override fun onOffsetsChanged(xOffset: Float, yOffset: Float, xStep: Float, yStep: Float, xPixels: Int, yPixels: Int) =
			scene.scrollTo(if (prefs.pages) scrollSpin(xOffset, xStep) else 0f)

		override fun onCommand(action: String?, x: Int, y: Int, z: Int, extras: Bundle?, resultRequested: Boolean): Bundle? {
			// the launcher sends a tap on an empty spot of the home screen
			if (action == WallpaperManager.COMMAND_TAP && prefs.taps) scene.tap(SystemClock.uptimeMillis())
			return null
		}

		/** Tells the system the page's colour, so the status bar and the theme fit the wallpaper. */
		override fun onComputeColors(): WallpaperColors {
			val inverted = prefs.inverted
			val page = if (inverted) Color.WHITE else Color.BLACK
			val accent = when {
				prefs.lines == Lines.Mono -> null
				inverted -> Color.valueOf(PRISM_INVERTED[1])
				else -> Color.valueOf(PRISM[1])
			}
			val hints = if (inverted) WallpaperColors.HINT_SUPPORTS_DARK_TEXT else WallpaperColors.HINT_SUPPORTS_DARK_THEME
			return WallpaperColors(Color.valueOf(page), accent, null, hints)
		}
	}
}
