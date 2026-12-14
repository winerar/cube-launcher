package io.github.winerar.cube.icons

import android.graphics.drawable.ColorDrawable
import android.graphics.drawable.ShapeDrawable
import android.graphics.drawable.shapes.RectShape
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MasksTest {
	private fun opaque(px: Int) = (px ushr 24) >= 128

	@Test
	fun fitsAnyPaddingToTheSameBox() {
		// a small square in a big empty drawable still fills 86% of the mask
		val square = ShapeDrawable(RectShape()).apply { paint.color = android.graphics.Color.RED }
		val padded = android.graphics.drawable.InsetDrawable(square, 0.3f)
		val mask = fitMask(padded, 100)!!
		val filled = (0 until 100).count { opaque(mask.getPixel(it, 50)) }
		assertTrue("filled $filled", filled in 84..88)
		// white: the ink is painted later
		assertEquals(0xFFFFFF, mask.getPixel(50, 50) and 0xFFFFFF)
	}

	@Test
	fun emptyDrawableHasNoMask() {
		assertNull(fitMask(ColorDrawable(android.graphics.Color.TRANSPARENT), 40))
	}

	@Test
	fun outlineIsTheEdgeOnly() {
		val square = ShapeDrawable(RectShape()).apply { paint.color = android.graphics.Color.WHITE }
		val edge = outline(fitMask(square, 100)!!, 2)
		assertTrue(opaque(edge.getPixel(8, 50)))
		assertTrue(!opaque(edge.getPixel(50, 50)))
	}
}
