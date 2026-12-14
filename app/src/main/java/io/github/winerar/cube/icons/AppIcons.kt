package io.github.winerar.cube.icons

import android.content.ComponentName
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import android.os.UserHandle
import androidx.compose.ui.graphics.asImageBitmap

/** Builds every icon mask for one app from its icon drawable. Off the main thread. */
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
	val outline = mono?.let { outline(it, linePx) }
	val silhouette = fitMask(adaptive?.foreground ?: icon, sizePx)
	return AppEntry(
		label = label,
		component = component,
		user = user,
		mono = mono?.asImageBitmap(),
		outline = outline?.asImageBitmap(),
		silhouette = silhouette?.asImageBitmap(),
		ours = lineIconFor(component.packageName, label),
	)
}
