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
import androidx.compose.ui.res.stringResource
import androidx.core.view.WindowCompat
import android.app.Activity
import io.github.winerar.cube.cube.Cube
import io.github.winerar.cube.cube.CubeState
import io.github.winerar.cube.cube.FaceId
import io.github.winerar.cube.data.AppsRepository
import io.github.winerar.cube.data.Prefs
import io.github.winerar.cube.faces.AppsFace
import io.github.winerar.cube.faces.HomeFace
import io.github.winerar.cube.faces.SearchFace
import io.github.winerar.cube.faces.SettingsFace
import io.github.winerar.cube.faces.SettingsModel
import io.github.winerar.cube.faces.SoonFace
import io.github.winerar.cube.probe.ProbeScreen
import io.github.winerar.cube.system.SystemActions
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
fun Launcher(prefs: Prefs, repo: AppsRepository, actions: SystemActions, home: HomePress, resumes: Int) {
	val apps by repo.apps.collectAsState()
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
				FaceId.Home -> HomeFace(pinned, prefs.icons, actions::open) { prefs.togglePin(it.key) }
				FaceId.Apps -> AppsFace(
					apps, prefs.pinned, prefs.icons, actions::open,
					onTogglePin = { prefs.togglePin(it.key) },
					onInfo = actions::appInfo,
				)
				FaceId.Search -> SearchFace(active, apps, prefs.icons, actions::open, onWeb = actions::webSearch)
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
					),
				)
				FaceId.Notes -> SoonFace(face, stringResource(R.string.soon_notes))
				FaceId.Today -> SoonFace(face, stringResource(R.string.soon_today))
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
