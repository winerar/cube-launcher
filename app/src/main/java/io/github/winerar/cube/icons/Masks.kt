package io.github.winerar.cube.icons

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.drawable.Drawable
import androidx.core.graphics.createBitmap
import kotlin.math.max

// Icon masks: white shapes whose alpha carries the drawing, painted with the ink later.
// Pure bitmap work, run off the main thread.

/**
 * Draws a drawable large, finds the box its pixels fill, and scales that box to `size`
 * so every glyph fills its cell the same way, whatever padding its maker gave it.
 * Null if nothing is drawn.
 */
internal fun fitMask(d: Drawable, size: Int, fill: Float = 0.86f): Bitmap? {
	val big = size * 4
	val src = createBitmap(big, big)
	d.setBounds(0, 0, big, big)
	d.draw(Canvas(src))
	val px = IntArray(big * big)
	src.getPixels(px, 0, big, 0, 0, big, big)
	var x0 = big; var y0 = big; var x1 = -1; var y1 = -1
	for (y in 0 until big) {
		val row = y * big
		for (x in 0 until big) {
			if ((px[row + x] ushr 24) > 16) {
				if (x < x0) x0 = x
				if (x > x1) x1 = x
				if (y < y0) y0 = y
				y1 = y
			}
		}
	}
	if (x1 < 0) {
		src.recycle()
		return null
	}
	val side = max(x1 - x0 + 1, y1 - y0 + 1) / fill
	val scale = size / side
	val out = createBitmap(size, size)
	Canvas(out).apply {
		translate(size / 2f, size / 2f)
		scale(scale, scale)
		translate(-(x0 + x1 + 1) / 2f, -(y0 + y1 + 1) / 2f)
		drawBitmap(src, 0f, 0f, WHITE)
	}
	src.recycle()
	return out
}

/** The edge of a mask, `width` pixels thick, drawn on the inside of the shape. */
internal fun outline(mask: Bitmap, width: Int): Bitmap {
	val w = mask.width
	val h = mask.height
	val px = IntArray(w * h)
	mask.getPixels(px, 0, w, 0, 0, w, h)
	val inside = BooleanArray(w * h) { (px[it] ushr 24) >= 128 }
	val out = IntArray(w * h)
	for (y in 0 until h) for (x in 0 until w) {
		if (inside[y * w + x] && nearOutside(inside, w, h, x, y, width)) out[y * w + x] = -1 // opaque white
	}
	return Bitmap.createBitmap(out, w, h, Bitmap.Config.ARGB_8888)
}

private fun nearOutside(inside: BooleanArray, w: Int, h: Int, x: Int, y: Int, r: Int): Boolean {
	for (dy in -r..r) for (dx in -r..r) {
		val nx = x + dx
		val ny = y + dy
		if (nx !in 0 until w || ny !in 0 until h || !inside[ny * w + nx]) return true
	}
	return false
}

private val WHITE = Paint(Paint.FILTER_BITMAP_FLAG).apply {
	colorFilter = PorterDuffColorFilter(android.graphics.Color.WHITE, PorterDuff.Mode.SRC_IN)
}
