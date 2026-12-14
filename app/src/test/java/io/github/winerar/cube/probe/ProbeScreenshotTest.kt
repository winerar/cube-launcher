package io.github.winerar.cube.probe

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import io.github.winerar.cube.R
import io.github.winerar.cube.fakeApps
import io.github.winerar.cube.ui.Lines
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Renders the probe on the JVM, at the Xiaomi 14's size (393 × 873 dp, 2.75x), into
 * app/screenshots/. Run with scripts/shots.sh. The apps are made up: shapes stand in
 * for real icons, which only the phone has.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], qualifiers = "w393dp-h873dp-xxhdpi")
class ProbeScreenshotTest {
	@get:Rule
	val compose = createComposeRule()

	private fun shot(name: String, lines: Lines) {
		val apps = fakeApps()
		compose.setContent {
			ProbeContent(apps, isHome = false, nav = R.string.nav_gestures, onSetHome = {}, onOpen = {}, initialLines = lines)
		}
		compose.onRoot().captureRoboImage("screenshots/$name.png")
	}

	@Test
	fun prism() = shot("probe-prism", Lines.Prism)

	@Test
	fun mono() = shot("probe-mono", Lines.Mono)

	@Test
	@Config(qualifiers = "w393dp-h2000dp-xxhdpi")
	fun tall() = shot("probe-tall", Lines.Prism)
}
