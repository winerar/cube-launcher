package io.github.winerar.cube.system

import android.app.WallpaperManager
import android.graphics.Bitmap
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.winerar.cube.art.CENTRE_SHARE
import io.github.winerar.cube.art.CORNER_ON
import io.github.winerar.cube.art.EDGE_SHARE
import io.github.winerar.cube.art.cubeLines
import io.github.winerar.cube.art.cubePaint
import io.github.winerar.cube.art.drawCube
import io.github.winerar.cube.art.pageColor
import io.github.winerar.cube.ui.Lines
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import kotlin.math.hypot

/** The lock screen picture: geometry, ink, and that it lands on the lock screen only. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w393dp-h873dp-xxhdpi")
class LockWallpaperTest {
	private val w = 1179
	private val h = 2619

	private val edge = w * EDGE_SHARE
	private fun lines(yaw: Float) = cubeLines(yaw, w / 2f, h * CENTRE_SHARE, edge)
	private fun length(l: FloatArray) = hypot(l[2] - l[0], l[3] - l[1])

	@Test
	fun cornerOnItIsTheAppIcon() {
		// a hexagon and the three edges meeting at the near corner, all the same length
		val l = lines(CORNER_ON)
		assertEquals(9, l.size)
		l.forEach { assertEquals(edge, length(it), 0.5f) }
	}

	@Test
	fun faceOnOnlyTheFrontAndTopShow() {
		assertEquals(7, lines(0f).size)
	}

	@Test
	fun turningItStaysInPlaceAndSolid() {
		repeat(72) { i ->
			val l = lines(CORNER_ON + i * 5 * (Math.PI / 180).toFloat())
			assertTrue("${l.size} lines at step $i", l.size in 7..9)
			val xs = l.flatMap { listOf(it[0], it[2]) }
			val ys = l.flatMap { listOf(it[1], it[3]) }
			assertEquals(w / 2f, (xs.min() + xs.max()) / 2, 1f)
			assertTrue(xs.max() - xs.min() < w * 0.5f)
			assertTrue(ys.min() > h * 0.4f)
		}
	}

	@Test
	fun oneTurnAMinute() {
		assertEquals(CORNER_ON, yawAt(0), 1e-6f)
		assertEquals(yawAt(0), yawAt(TURN_PERIOD_MS), 1e-6f)
		assertEquals(CORNER_ON + (Math.PI / 2).toFloat(), yawAt(TURN_PERIOD_MS / 4), 1e-5f)
	}

	@Test
	fun inkFollowsTheTheme() {
		val dark = drawLockArt(w, h, 2.75f, Lines.Mono, inverted = false)
		val light = drawLockArt(w, h, 2.75f, Lines.Mono, inverted = true)
		assertEquals(0xFF000000.toInt(), dark.getPixel(10, 10))
		assertEquals(0xFFFFFFFF.toInt(), light.getPixel(10, 10))
		// the vertical edge under the near corner is drawn
		assertEquals(0xFFFFFFFF.toInt(), dark.getPixel(w / 2, (h * 0.55f + w * 0.23f * 0.5f).toInt()))
	}

	@Test
	fun renderForAQuickLook() {
		// rendered like the screenshot tests, so a change to the art is seen before the phone
		val dir = File("screenshots").apply { mkdirs() }
		listOf(Triple("prism", Lines.Prism, false), Triple("mono", Lines.Mono, false), Triple("inverted", Lines.Prism, true))
			.forEach { (name, lines, inverted) ->
				File(dir, "lock-$name.png").outputStream().use {
					drawLockArt(w, h, 2.75f, lines, inverted).compress(Bitmap.CompressFormat.PNG, 100, it)
				}
			}
		// the turning one: six moments of a quarter turn, side by side around the cube
		val cell = 400
		val strip = Bitmap.createBitmap(cell * 6, cell, Bitmap.Config.ARGB_8888)
		val canvas = android.graphics.Canvas(strip)
		repeat(6) { i ->
			canvas.save()
			canvas.translate((i * cell).toFloat(), 0f)
			canvas.clipRect(0, 0, cell, cell)
			val paint = cubePaint(Lines.Prism, false, 2.75f, cell / 2f, cell * CENTRE_SHARE, cell * EDGE_SHARE)
			drawCube(canvas, cell, cell, yawAt(i * TURN_PERIOD_MS / 24), paint, pageColor(false))
			canvas.restore()
		}
		File(dir, "lock-turning.png").outputStream().use { strip.compress(Bitmap.CompressFormat.PNG, 100, it) }
	}

	@Test
	fun setsTheLockScreenOnly() = runTest {
		val context = ApplicationProvider.getApplicationContext<android.content.Context>()
		assertTrue(LockWallpaper(context).apply(Lines.Prism, inverted = false))
		val manager = shadowOf(WallpaperManager.getInstance(context))
		assertNotNull(manager.getBitmap(WallpaperManager.FLAG_LOCK))
		assertEquals(null, manager.getBitmap(WallpaperManager.FLAG_SYSTEM))
	}
}
