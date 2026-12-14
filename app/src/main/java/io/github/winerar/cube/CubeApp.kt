package io.github.winerar.cube

import android.app.Application
import android.os.StrictMode
import io.github.winerar.cube.data.AppsRepository
import io.github.winerar.cube.data.Prefs
import io.github.winerar.cube.system.SystemActions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * The process: holds what outlives the activity (settings, the app list with its icons)
 * so a recreated activity draws at once. Plain constructor wiring, no DI framework: the
 * graph is three objects.
 */
class CubeApp : Application() {
	private val scope = CoroutineScope(SupervisorJob())
	val prefs by lazy { Prefs(this) }
	val apps by lazy { AppsRepository(this, scope) }
	val actions by lazy { SystemActions(this) }

	override fun onCreate() {
		super.onCreate()
		// read settings and start on the icons now, before the first frame asks for them
		scope.launch(Dispatchers.IO) { prefs }
		apps.load(resources.configuration.locales[0])
		if (BuildConfig.DEBUG) {
			// debug builds flag disk and network work on the main thread, the usual cause of jank
			StrictMode.setThreadPolicy(StrictMode.ThreadPolicy.Builder().detectAll().penaltyLog().build())
			StrictMode.setVmPolicy(StrictMode.VmPolicy.Builder().detectLeakedClosableObjects().penaltyLog().build())
		}
	}
}
