package io.github.winerar.cube.icons

import android.content.ComponentName
import android.os.UserHandle
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.ImageBitmap

/**
 * An app on the phone and every icon we can make for it, as white alpha masks. Never
 * changed once built (a package update builds a new one), so Compose can skip rows whose
 * app is the same object.
 */
@Immutable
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
) {
	/** A stable name across restarts: component and profile. Pins are stored by it. */
	val key: String = component.flattenToString() + "#" + user.hashCode()
}
