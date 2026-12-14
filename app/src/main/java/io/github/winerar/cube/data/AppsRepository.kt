package io.github.winerar.cube.data

import android.content.Context
import android.content.pm.LauncherActivityInfo
import android.content.pm.LauncherApps
import android.os.Handler
import android.os.Looper
import android.os.UserHandle
import android.os.UserManager
import io.github.winerar.cube.icons.AppEntry
import io.github.winerar.cube.icons.entryFor
import io.github.winerar.cube.ui.IconSize
import io.github.winerar.cube.ui.Lw
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.Locale
import kotlin.math.roundToInt

/**
 * Every launchable app of every profile, with its icon masks, kept for the life of the
 * process. Built once; after that only the package that changed is read again, so
 * installing an app costs one icon, not all of them.
 */
class AppsRepository(private val context: Context, private val scope: CoroutineScope) {
	private val launcher = context.getSystemService(LauncherApps::class.java)
	private val _apps = MutableStateFlow<List<AppEntry>?>(null)
	/** Sorted by label; null until the first read finishes. */
	val apps: StateFlow<List<AppEntry>?> = _apps.asStateFlow()

	/** One change at a time, so a burst of package events can't interleave. */
	private val lock = Mutex()
	private var locale: Locale? = null

	private val sizePx: Int
	private val linePx: Int

	init {
		val density = context.resources.displayMetrics.density
		sizePx = (IconSize.value * density).roundToInt()
		linePx = (Lw.value * density).roundToInt().coerceAtLeast(1)
		launcher.registerCallback(object : LauncherApps.Callback() {
			override fun onPackageRemoved(packageName: String, user: UserHandle) = refresh(packageName, user)
			override fun onPackageAdded(packageName: String, user: UserHandle) = refresh(packageName, user)
			override fun onPackageChanged(packageName: String, user: UserHandle) = refresh(packageName, user)
			override fun onPackagesAvailable(names: Array<out String>, user: UserHandle, replacing: Boolean) =
				names.forEach { refresh(it, user) }
			override fun onPackagesUnavailable(names: Array<out String>, user: UserHandle, replacing: Boolean) =
				names.forEach { refresh(it, user) }
		}, Handler(Looper.getMainLooper()))
	}

	/** Reads everything if it hasn't been, or if the language changed (labels are translated). */
	fun load(current: Locale) {
		if (current == locale && _apps.value != null) return
		locale = current
		scope.launch(Dispatchers.Default) {
			lock.withLock {
				val users = context.getSystemService(UserManager::class.java).userProfiles
				_apps.value = users.flatMap { launcher.getActivityList(null, it) }.mapNotNull(::build).sorted()
			}
		}
	}

	private fun refresh(packageName: String, user: UserHandle) {
		scope.launch(Dispatchers.Default) {
			lock.withLock {
				val fresh = launcher.getActivityList(packageName, user).mapNotNull(::build)
				_apps.update { old ->
					old?.filterNot { it.component.packageName == packageName && it.user == user }?.plus(fresh)?.sorted()
				}
			}
		}
	}

	private fun build(info: LauncherActivityInfo): AppEntry? {
		if (info.componentName.packageName == context.packageName) return null
		return entryFor(info.label.toString(), info.componentName, info.user, info.getIcon(0), sizePx, linePx)
	}

	private fun List<AppEntry>.sorted() = sortedBy { it.label.lowercase(Locale.ROOT) }
}
