package io.github.winerar.cube.cube

import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import io.github.winerar.cube.data.IconSource

import io.github.winerar.cube.fakeApps
import io.github.winerar.cube.faces.AppsFace
import io.github.winerar.cube.system.Battery
import io.github.winerar.cube.faces.HomeContent
import io.github.winerar.cube.faces.SearchFace
import io.github.winerar.cube.faces.SettingsFace
import io.github.winerar.cube.faces.SettingsModel
import io.github.winerar.cube.faces.SoonFace
import io.github.winerar.cube.ui.Lines
import io.github.winerar.cube.ui.LocalPalette
import io.github.winerar.cube.ui.palette
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Every face of the cube, and a turn caught halfway, at the Xiaomi 14's size. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w393dp-h873dp-xxhdpi")
class CubeScreenshotTest {
	@get:Rule
	val compose = createComposeRule()

	private val apps = fakeApps()

	@Composable
	private fun FaceBody(face: FaceId, active: Boolean, lines: Lines, inverted: Boolean, query: String) {
		when (face) {
			FaceId.Home -> HomeContent(
				"21:47", "monday, 14 december", Battery(82, false),
				apps.filter { it.label in setOf("telegram", "spotify", "cámara") }, IconSource.Filled, {}, {},
			)
			FaceId.Apps -> AppsFace(apps, emptyList(), IconSource.Filled, {}, {}, {}, initialOpen = apps[3].key)
			FaceId.Search -> SearchFace(active = false, apps, IconSource.Filled, {}, {}, initialQuery = query)
			FaceId.Settings -> SettingsFace(SettingsModel(lines, inverted, IconSource.Filled, isHome = false, version = "0.2.0"))
			else -> SoonFace(face, "notes in a markdown file, in a folder you pick. next build.")
		}
	}

	private fun shot(
		name: String,
		face: FaceId,
		lines: Lines = Lines.Prism,
		inverted: Boolean = false,
		query: String = "",
		turn: Pair<Dir, Float>? = null,
	) {
		val state = CubeState(at(face))
		turn?.let { (dir, p) ->
			state.begin(dir)
			state.progress = p
			state.away = p
		}
		compose.setContent {
			CompositionLocalProvider(LocalPalette provides palette(lines, inverted)) {
				Cube(state, onInvert = {}) { f, active -> FaceBody(f, active, lines, inverted, query) }
			}
		}
		compose.onRoot().captureRoboImage("screenshots/$name.png")
	}

	@Test fun home() = shot("cube-home", FaceId.Home)
	@Test fun apps() = shot("cube-apps", FaceId.Apps)
	@Test fun search() = shot("cube-search", FaceId.Search, query = "m")
	@Test fun settings() = shot("cube-settings", FaceId.Settings)
	@Test fun notes() = shot("cube-notes", FaceId.Notes)
	@Test fun homeMono() = shot("cube-home-mono", FaceId.Home, lines = Lines.Mono)
	@Test fun homeInverted() = shot("cube-home-inverted", FaceId.Home, inverted = true)
	@Test
	@Config(qualifiers = "es-w393dp-h873dp-xxhdpi")
	fun settingsSpanish() = shot("cube-settings-es", FaceId.Settings)

	@Test fun turnRight() = shot("cube-turn-right", FaceId.Home, turn = Dir.Right to 0.35f)
	@Test fun turnUp() = shot("cube-turn-up", FaceId.Home, turn = Dir.Up to 0.35f)
}
