package io.github.winerar.cube

import android.app.Application
import androidx.core.net.toUri
import android.os.StrictMode
import io.github.winerar.cube.data.AppsRepository
import io.github.winerar.cube.data.Prefs
import io.github.winerar.cube.data.notes.NotesEditor
import io.github.winerar.cube.data.notes.SafNotesFile
import io.github.winerar.cube.data.today.WeatherRepository
import io.github.winerar.cube.system.ContactsSource
import io.github.winerar.cube.system.LocationSource
import io.github.winerar.cube.system.LockWallpaper
import io.github.winerar.cube.system.MediaSource
import io.github.winerar.cube.system.SystemActions
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

/**
 * The process: holds what outlives the activity (settings, apps with their icons, the
 * forecast, the open notes) so a recreated activity draws at once. Plain constructor
 * wiring, no DI framework: the graph is a handful of objects.
 */
class CubeApp : Application() {
	/** Work that must finish even if the activity goes, such as writing the notes. */
	val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
	val prefs by lazy { Prefs(this) }
	val apps by lazy { AppsRepository(this, scope) }
	val actions by lazy { SystemActions(this) }
	val weather by lazy { WeatherRepository(this, scope) }
	val location by lazy { LocationSource(this) }
	val media by lazy { MediaSource(this) }
	val contacts by lazy { ContactsSource(this) }
	val wallpaper by lazy { LockWallpaper(this) }

	private var notes: Pair<String, NotesEditor>? = null

	/** The editor for the notes in this folder; one at a time, kept while the folder is. */
	fun notesIn(folder: String): NotesEditor =
		notes?.takeIf { it.first == folder }?.second
			?: NotesEditor(SafNotesFile(this, folder.toUri()), scope).also { notes = folder to it }

	/** Writes unsaved notes now: the launcher is leaving the screen. */
	fun flushNotes() {
		val editor = notes?.second ?: return
		scope.launch { editor.flush() }
	}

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
