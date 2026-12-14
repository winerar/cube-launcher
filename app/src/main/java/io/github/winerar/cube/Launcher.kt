package io.github.winerar.cube

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalContext
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import android.content.Intent
import androidx.core.view.WindowCompat
import android.app.Activity
import io.github.winerar.cube.cube.Cube
import io.github.winerar.cube.cube.CubeState
import io.github.winerar.cube.cube.FaceId
import io.github.winerar.cube.faces.AppsFace
import io.github.winerar.cube.faces.HomeFace
import io.github.winerar.cube.faces.SearchFace
import io.github.winerar.cube.faces.SettingsFace
import io.github.winerar.cube.faces.SettingsModel
import io.github.winerar.cube.faces.NotesFace
import io.github.winerar.cube.faces.TodayFace
import io.github.winerar.cube.faces.WeatherPlace
import io.github.winerar.cube.faces.MediaControls
import io.github.winerar.cube.faces.ContactsInSearch
import io.github.winerar.cube.data.today.Place
import androidx.compose.ui.platform.LocalConfiguration
import android.Manifest
import io.github.winerar.cube.faces.folderName
import io.github.winerar.cube.probe.ProbeScreen
import io.github.winerar.cube.ui.LocalPalette
import io.github.winerar.cube.ui.palette
import kotlinx.coroutines.launch

/** Home presses the activity has seen: `animate` when it was already in front. */
class HomePress(val count: Int, val animate: Boolean)

/**
 * The launcher: the cube with its six faces, wired to settings, the app list and the
 * system. The only place that knows all three; faces get plain values and callbacks.
 */
@Composable
fun Launcher(app: CubeApp, home: HomePress, resumes: Int) {
	val prefs = app.prefs
	val actions = app.actions
	val apps by app.apps.apps.collectAsState()
	val forecast by app.weather.forecast.collectAsState()
	val context = LocalContext.current
	var locationAllowed by remember(resumes) { mutableStateOf(app.location.allowed()) }
	val askLocation = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
		locationAllowed = granted
		// a refusal means: use the city, and stop asking
		prefs.weatherFromDevice = granted
	}
	val nowPlaying by app.media.now.collectAsState()
	val mediaAccess = remember(resumes) { app.media.hasAccess() }
	var contactsAllowed by remember(resumes) { mutableStateOf(app.contacts.allowed()) }
	val askContacts = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
		contactsAllowed = granted
		prefs.contactsInSearch = granted
	}
	val controls = remember(app) {
		MediaControls(app.media::playPause, { app.media.previous() }, { app.media.next() }, app.media::open)
	}
	var lockSet by remember { mutableStateOf<Boolean?>(null) }
	var cities by remember { mutableStateOf(emptyList<Place>()) }
	val language = LocalConfiguration.current.locales[0].language
	val notes = remember(prefs.notesFolder) { prefs.notesFolder?.let(app::notesIn) }
	val pickFolder = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
		if (uri != null) {
			val rw = Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
			runCatching { context.contentResolver.takePersistableUriPermission(uri, rw) }
			prefs.notesFolder = uri.toString()
		}
	}
	val cube = remember { CubeState() }
	val scope = rememberCoroutineScope()
	var probe by remember { mutableStateOf(false) }
	// one palette object per theme: a new one would redraw every face
	val pal = remember(prefs.lines, prefs.inverted) { palette(prefs.lines, prefs.inverted) }
	val pinned = remember(apps, prefs.pinned) {
		val byKey = apps.orEmpty().associateBy { it.key }
		prefs.pinned.mapNotNull { byKey[it] }
	}
	val isHome = remember(resumes) { actions.isDefaultHome() }

	LaunchedEffect(home.count) {
		if (home.count == 0) return@LaunchedEffect
		probe = false
		if (home.animate) cube.goTo(FaceId.Home) else cube.jump(FaceId.Home)
	}
	BackHandler { if (probe) probe = false else scope.launch { cube.goTo(FaceId.Home) } }
	BarIcons(dark = prefs.inverted)

	if (probe) return ProbeScreen(apps, actions, resumes)
	CompositionLocalProvider(LocalPalette provides pal) {
		Cube(cube, onInvert = { prefs.inverted = !prefs.inverted }) { face, active ->
			when (face) {
				FaceId.Home -> HomeFace(pinned, prefs.icons, nowPlaying, controls, actions::open) { prefs.togglePin(it.key) }
				FaceId.Apps -> AppsFace(
					apps, prefs.pinned, prefs.icons, actions::open,
					onTogglePin = { prefs.togglePin(it.key) },
					onInfo = actions::appInfo,
				)
				FaceId.Search -> SearchFace(
					active, apps, prefs.icons, actions::open, onWeb = actions::webSearch,
					contacts = ContactsInSearch(
						allowed = prefs.contactsInSearch && contactsAllowed,
						search = app.contacts::search,
						open = app.contacts::open,
						onAllow = if (prefs.contactsInSearch && !contactsAllowed) {
							{ askContacts.launch(Manifest.permission.READ_CONTACTS) }
						} else null,
					),
				)
				FaceId.Settings -> SettingsFace(
					SettingsModel(
						lines = prefs.lines,
						inverted = prefs.inverted,
						icons = prefs.icons,
						isHome = isHome,
						version = BuildConfig.VERSION_NAME,
						onLines = { prefs.lines = it },
						onInverted = { prefs.inverted = it },
						onIcons = { prefs.icons = it },
						onSetHome = actions::homeSettings,
						onLanguage = actions::languageSettings,
						onProbe = { probe = true },
						notesFolder = prefs.notesFolder?.let(::folderName),
						onNotesFolder = { pickFolder.launch(null) },
						weatherFromDevice = prefs.weatherFromDevice,
						weatherCity = prefs.weatherCity?.name,
						cityResults = cities,
						onWeatherFromDevice = {
							if (locationAllowed) prefs.weatherFromDevice = true
							else askLocation.launch(Manifest.permission.ACCESS_COARSE_LOCATION)
						},
						onWeatherFromCity = { prefs.weatherFromDevice = false },
						onCitySearch = { q -> scope.launch { cities = app.weather.search(q, language) } },
						lockSet = lockSet,
						onLockWallpaper = { scope.launch { lockSet = app.wallpaper.apply(prefs.lines, prefs.inverted) } },
						onTurningWallpaper = { actions.start(app.wallpaper.turningPicker()) },
						mediaAccess = mediaAccess,
						onMediaAccess = { actions.start(app.media.accessSettings()) },
						onAppInfo = actions::cubeInfo,
						contactsInSearch = prefs.contactsInSearch,
						contactsAllowed = contactsAllowed,
						onContactsInSearch = { on ->
							if (on && !contactsAllowed) askContacts.launch(Manifest.permission.READ_CONTACTS)
							else prefs.contactsInSearch = on
						},
						onCityPick = { p ->
							prefs.weatherCity = p
							prefs.weatherFromDevice = false
							cities = emptyList()
						},
					),
				)
				FaceId.Notes -> NotesFace(active, prefs.notesFolder, notes) { pickFolder.launch(null) }
				FaceId.Today -> TodayFace(
					active, forecast,
					WeatherPlace(
						useDevice = prefs.weatherFromDevice,
						city = prefs.weatherCity,
						locationAllowed = locationAllowed,
						location = app.location,
						onAskLocation = { askLocation.launch(Manifest.permission.ACCESS_COARSE_LOCATION) },
					),
					onShowCached = app.weather::showCached,
					onRefresh = app.weather::refresh,
				)
			}
		}
	}
}

/** Status and navigation bar icons: dark on the white page, light on the black one. */
@Composable
private fun BarIcons(dark: Boolean) {
	val view = LocalView.current
	SideEffect {
		val window = (view.context as? Activity)?.window ?: return@SideEffect
		WindowCompat.getInsetsController(window, view).apply {
			isAppearanceLightStatusBars = dark
			isAppearanceLightNavigationBars = dark
		}
	}
}
