package io.github.winerar.cube.icons

import android.content.ComponentName
import android.content.Context
import android.content.pm.LauncherApps
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.os.UserHandle
import android.os.UserManager
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale
import kotlin.math.max

/** An app on the phone and every icon we can make for it, as white alpha masks. */
class AppEntry(
	val label: String,
	val component: ComponentName,
	val user: UserHandle,
	/** The app's own monochrome layer (Android 13+), filled. Null if it ships none. */
	val mono: ImageBitmap?,
	/** The same layer as an outline one line thick. */
	val outline: ImageBitmap?,
	/** The coloured icon's foreground shape, for apps with no monochrome layer. */
	val silhouette: ImageBitmap?,
	/** Our own line drawing, if the pack has one. */
	val ours: String?,
)

/** Reads every launchable app of every profile and builds its icon masks, off the main thread. */
suspend fun loadApps(context: Context, sizePx: Int, linePx: Int): List<AppEntry> =
	withContext(Dispatchers.Default) {
		val launcher = context.getSystemService(LauncherApps::class.java)
		val users = context.getSystemService(UserManager::class.java).userProfiles
		users.flatMap { user -> launcher.getActivityList(null, user) }
			.filter { it.componentName.packageName != context.packageName }
			.map { info ->
				entryFor(info.label.toString(), info.componentName, info.user, info.getIcon(0), sizePx, linePx)
			}
			.sortedBy { it.label.lowercase(Locale.ROOT) }
	}

/** Builds every icon mask for one app from its icon drawable. */
internal fun entryFor(
	label: String,
	component: ComponentName,
	user: UserHandle,
	icon: Drawable,
	sizePx: Int,
	linePx: Int,
): AppEntry {
	val adaptive = icon as? AdaptiveIconDrawable
	val mono = adaptive?.monochrome?.let { fitMask(it, sizePx) }
	return AppEntry(
		label = label,
		component = component,
		user = user,
		mono = mono?.asImageBitmap(),
		outline = mono?.let { outline(it, linePx).asImageBitmap() },
		silhouette = fitMask(adaptive?.foreground ?: icon, sizePx)?.asImageBitmap(),
		ours = lineIconFor(component.packageName, label),
	)
}

/** Opens an app the way the system launcher does. */
fun launch(context: Context, app: AppEntry) {
	context.getSystemService(LauncherApps::class.java).startMainActivity(app.component, app.user, null, null)
}

/**
 * Draws a drawable large, finds the box its pixels fill, and scales that box to `size`
 * so every glyph fills its cell the same way, whatever padding its maker gave it.
 * The result is white; only its alpha carries the shape. Null if nothing is drawn.
 */
private fun fitMask(d: Drawable, size: Int, fill: Float = 0.86f): Bitmap? {
	val big = size * 4
	val src = Bitmap.createBitmap(big, big, Bitmap.Config.ARGB_8888)
	d.setBounds(0, 0, big, big)
	d.draw(Canvas(src))
	val px = IntArray(big * big)
	src.getPixels(px, 0, big, 0, 0, big, big)
	var x0 = big; var y0 = big; var x1 = -1; var y1 = -1
	for (y in 0 until big) for (x in 0 until big) {
		if ((px[y * big + x] ushr 24) > 16) {
			if (x < x0) x0 = x
			if (x > x1) x1 = x
			if (y < y0) y0 = y
			if (y > y1) y1 = y
		}
	}
	if (x1 < 0) return null
	val side = max(x1 - x0 + 1, y1 - y0 + 1) / fill
	val scale = size / side
	val out = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
	Canvas(out).apply {
		translate(size / 2f, size / 2f)
		scale(scale, scale)
		translate(-(x0 + x1 + 1) / 2f, -(y0 + y1 + 1) / 2f)
		drawBitmap(src, 0f, 0f, Paint(Paint.FILTER_BITMAP_FLAG).apply {
			colorFilter = PorterDuffColorFilter(android.graphics.Color.WHITE, PorterDuff.Mode.SRC_IN)
		})
	}
	src.recycle()
	return out
}

/** The edge of a mask, `width` pixels thick, drawn on the inside of the shape. */
private fun outline(mask: Bitmap, width: Int): Bitmap {
	val w = mask.width
	val h = mask.height
	val px = IntArray(w * h)
	mask.getPixels(px, 0, w, 0, 0, w, h)
	val inside = BooleanArray(w * h) { (px[it] ushr 24) >= 128 }
	val out = IntArray(w * h)
	for (y in 0 until h) for (x in 0 until w) {
		if (!inside[y * w + x]) continue
		var edge = false
		loop@ for (dy in -width..width) for (dx in -width..width) {
			val nx = x + dx
			val ny = y + dy
			if (nx !in 0 until w || ny !in 0 until h || !inside[ny * w + nx]) {
				edge = true
				break@loop
			}
		}
		if (edge) out[y * w + x] = -1 // opaque white
	}
	return Bitmap.createBitmap(out, w, h, Bitmap.Config.ARGB_8888)
}
