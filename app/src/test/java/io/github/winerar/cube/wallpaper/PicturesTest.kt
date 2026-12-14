package io.github.winerar.cube.wallpaper

import android.app.WallpaperManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.view.View
import io.github.winerar.cube.Prefs
import io.github.winerar.cube.art.CubeArt
import io.github.winerar.cube.art.Depth
import io.github.winerar.cube.art.Lines
import io.github.winerar.cube.art.BOUNCE_MS
import io.github.winerar.cube.art.driftAt
import io.github.winerar.cube.art.sinceHit
import io.github.winerar.cube.settings.SettingsActivity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * The pictures: the ink follows the theme, the still cube lands on the lock screen only,
 * and every picture is written to app/screenshots/ to be looked at before the phone.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w393dp-h873dp-xxhdpi")
class PicturesTest {
	private val w = 1179
	private val h = 2619
	private val density = 3f
	private val dir = File("screenshots").apply { mkdirs() }

	private fun save(name: String, bitmap: Bitmap) =
		File(dir, "$name.png").outputStream().use { bitmap.compress(Bitmap.CompressFormat.PNG, 100, it) }

	@Test
	fun inkFollowsTheTheme() {
		val dark = drawStill(w, h, CubeArt(Lines.Mono, inverted = false, density))
		val light = drawStill(w, h, CubeArt(Lines.Mono, inverted = true, density))
		assertEquals(0xFF000000.toInt(), dark.getPixel(10, 10))
		assertEquals(0xFFFFFFFF.toInt(), light.getPixel(10, 10))
		// the near vertical edge, straight down from the cube's centre, is drawn in full ink
		val x = w / 2
		val y = (h * 0.55f + w * 0.23f * 0.6f).toInt()
		assertTrue(Color.red(dark.getPixel(x, y)) > 0xE0)
		assertTrue(Color.red(light.getPixel(x, y)) < 0x20)
	}

	@Test
	fun stillAndDrifting() {
		listOf(Triple("still-prism", Lines.Prism, false), Triple("still-ink", Lines.Mono, false), Triple("still-white", Lines.Prism, true))
			.forEach { (name, lines, inverted) -> save(name, drawStill(w, h, CubeArt(lines, inverted, density))) }
		// eight moments of the drift, 1.4 s apart from one hit to the next: near, far and near
		val cell = 600
		val strip = Bitmap.createBitmap(cell * 4, cell * 2 * 2, Bitmap.Config.ARGB_8888)
		val canvas = Canvas(strip)
		val art = CubeArt(Lines.Prism, false, density)
		repeat(8) { i ->
			canvas.save()
			canvas.translate((i % 4 * cell).toFloat(), (i / 4 * cell * 2).toFloat())
			canvas.clipRect(0, 0, cell, cell * 2)
			val ms = BOUNCE_MS / 2 + i * BOUNCE_MS / 8
			art.draw(canvas, cell, cell * 2, driftAt(ms), 0f, sinceHit(ms), sinceHit(ms)?.let { driftAt(ms - it) })
			canvas.restore()
		}
		save("drift", strip)
		// the trail: a second of frames at 60 a second, the last one kept
		val trailArt = CubeArt(Lines.Prism, false, density, trail = true)
		val trailShot = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
		val start = BOUNCE_MS / 2 + 3000
		for (f in 0..60) {
			val ms = start + f * 16L
			trailArt.draw(Canvas(trailShot), w, h, driftAt(ms), f * 0.02f, null, null, ms)
		}
		save("trail", trailShot)
		// a corner up close: the lines meet sharp, mitred, with no overlap
		val big = drawStill(w, h, CubeArt(Lines.Mono, false, density * 6))
		save("corners", Bitmap.createBitmap(big, w / 2 - 450, (h * 0.55f).toInt() - 380, 900, 900))
		val glassBig = drawStill(w, h, CubeArt(Lines.Mono, false, density * 6, seeThrough = true))
		save("corners-glass", Bitmap.createBitmap(glassBig, w / 2 - 450, (h * 0.55f).toInt() - 380, 900, 900))
		save("still-glass", drawStill(w, h, CubeArt(Lines.Prism, false, density, seeThrough = true)))
		// the hit, full screen: the moment of touch and 200 ms later, the ring spreading
		listOf(0L, 200L).forEach { after ->
			val ms = BOUNCE_MS / 2 + after
			val shot = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
			art.draw(Canvas(shot), w, h, driftAt(ms), 0f, sinceHit(ms), driftAt(BOUNCE_MS / 2))
			save("hit-$after", shot)
		}
	}

	@Test
	fun theStillCubeGoesOnTheLockScreenOnly() {
		val context = RuntimeEnvironment.getApplication()
		assertTrue(Wallpapers(context).setStillLock(CubeArt(Lines.Prism, false, density)))
		val manager = shadowOf(WallpaperManager.getInstance(context))
		assertNotNull(manager.getBitmap(WallpaperManager.FLAG_LOCK))
		assertNull(manager.getBitmap(WallpaperManager.FLAG_SYSTEM))
	}

	@Test
	fun theSettingsScreen() {
		val context = RuntimeEnvironment.getApplication()
		listOf("settings" to false, "settings-white" to true).forEach { (name, inverted) ->
			Prefs(context).inverted = inverted
			// still: a moving preview asks for frames forever, and Robolectric's looper would never idle
			Prefs(context).turning = false
			Prefs(context).depth = Depth.Still
			val activity = Robolectric.buildActivity(SettingsActivity::class.java).setup().get()
			val root: View = activity.window.decorView
			val shot = Bitmap.createBitmap(root.width, root.height, Bitmap.Config.ARGB_8888)
			root.draw(Canvas(shot))
			save(name, shot)
		}
	}

	@Test
	fun prefsRemember() {
		val context = RuntimeEnvironment.getApplication()
		val prefs = Prefs(context)
		assertEquals(Lines.Prism, prefs.lines)
		assertTrue(prefs.turning)
		assertEquals(Depth.Bounce, prefs.depth)
		var heard = 0
		val stop = prefs.listen { heard++ }
		prefs.lines = Lines.Mono
		prefs.depth = Depth.Float
		stop()
		prefs.inverted = true
		assertEquals(2, heard)
		val again = Prefs(context)
		assertEquals(Lines.Mono, again.lines)
		assertEquals(Depth.Float, again.depth)
		assertEquals(true, again.inverted)
	}
}
