package io.github.winerar.cube.data

import android.content.pm.LauncherApps
import android.os.Handler
import android.os.Looper
import android.os.UserHandle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import io.github.winerar.cube.icons.AppEntry
import io.github.winerar.cube.icons.loadApps
import io.github.winerar.cube.ui.IconSize
import io.github.winerar.cube.ui.Lw

/** A stable name for an app across restarts: its component and its profile. */
val AppEntry.key: String get() = component.flattenToString() + "#" + user.hashCode()

/** Every launchable app, reloaded whenever one is installed, updated or removed. Null while loading. */
@Composable
fun rememberApps(): State<List<AppEntry>?> {
	val context = LocalContext.current
	val density = LocalDensity.current
	val sizePx = with(density) { IconSize.roundToPx() }
	val linePx = with(density) { Lw.roundToPx() }.coerceAtLeast(1)
	var changes by remember { mutableIntStateOf(0) }
	DisposableEffect(context) {
		val launcher = context.getSystemService(LauncherApps::class.java)
		val callback = object : LauncherApps.Callback() {
			override fun onPackageRemoved(packageName: String, user: UserHandle) { changes++ }
			override fun onPackageAdded(packageName: String, user: UserHandle) { changes++ }
			override fun onPackageChanged(packageName: String, user: UserHandle) { changes++ }
			override fun onPackagesAvailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) { changes++ }
			override fun onPackagesUnavailable(packageNames: Array<out String>, user: UserHandle, replacing: Boolean) { changes++ }
		}
		launcher.registerCallback(callback, Handler(Looper.getMainLooper()))
		onDispose { launcher.unregisterCallback(callback) }
	}
	return produceState<List<AppEntry>?>(null, changes) { value = loadApps(context, sizePx, linePx) }
}
