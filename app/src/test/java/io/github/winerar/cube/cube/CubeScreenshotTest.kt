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
import io.github.winerar.cube.data.notes.NotesEditor
import io.github.winerar.cube.data.today.Event
import io.github.winerar.cube.data.today.SAMPLE
import io.github.winerar.cube.data.today.BUENOS_AIRES
import io.github.winerar.cube.data.today.Place
import io.github.winerar.cube.data.today.byDay
import io.github.winerar.cube.data.today.parseForecast
import io.github.winerar.cube.faces.NotesContent
import io.github.winerar.cube.faces.ContactsInSearch
import io.github.winerar.cube.data.ContactEntry
import io.github.winerar.cube.data.media.NowPlaying
import io.github.winerar.cube.faces.TodayContent
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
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

	private fun utc(d: Int, h: Int, m: Int = 0) = LocalDateTime.of(2026, 12, d, h, m).toInstant(ZoneOffset.UTC).toEpochMilli()
	private val agenda = listOf(
		Event("standup", utc(14, 10), utc(14, 10, 15), false),
		Event("dentista", utc(15, 16, 30), utc(15, 17, 30), false),
		Event("cumpleaños de ana", utc(16, 0), utc(17, 0), true),
		Event("cena con amigos que viven lejos de palermo", utc(16, 21), utc(16, 23), false),
	)

	@Composable
	private fun FaceBody(face: FaceId, active: Boolean, lines: Lines, inverted: Boolean, query: String, empty: Boolean) {
		when (face) {
			FaceId.Home -> HomeContent(
				"21:47", "monday, 14 december", Battery(82, false),
				apps.filter { it.label in setOf("telegram", "spotify", "cámara") }, IconSource.Filled, {}, {},
				media = if (empty) null else NowPlaying("todo cambia", "mercedes sosa", "spotify", playing = true, canPrevious = true, canNext = true),
			)
			FaceId.Apps -> AppsFace(apps, emptyList(), IconSource.Filled, {}, {}, {}, initialOpen = apps[3].key)
			FaceId.Search -> SearchFace(
				active = false, apps, IconSource.Filled, {}, {},
				contacts = ContactsInSearch(
					allowed = true,
					initial = listOf(ContactEntry(1, "a", "Mamá"), ContactEntry(2, "b", "Martín Gómez")),
				),
				initialQuery = query,
			)
			FaceId.Settings -> SettingsFace(
				SettingsModel(
					lines, inverted, IconSource.Filled, isHome = false, version = "0.2.0",
					weatherFromDevice = false,
					cityResults = listOf(Place("Córdoba, Argentina", -31.41, -64.18), Place("Córdoba, Andalusia, Spain", 37.89, -4.77)),
				),
			)
			FaceId.Notes -> NotesContent(
				folder = if (empty) null else "Documents/notes",
				text = "# lunes\n\n- comprar yerba\n- llamar a mamá\n\n## cube\n\nprobar los gestos en el xiaomi.",
				status = NotesEditor.Status.Saved, onEdit = {}, onPick = {},
			)
			FaceId.Today -> TodayContent(
				forecast = if (empty) null else parseForecast(SAMPLE, BUENOS_AIRES),
				today = LocalDate.of(2026, 12, 14),
				agenda = if (empty) null else byDay(agenda, ZoneOffset.UTC),
				times = DateTimeFormatter.ofPattern("HH:mm"),
				zone = ZoneOffset.UTC,
				onAllow = {},
				onAskLocation = if (empty) null else ({}),
			)
		}
	}

	private fun shot(
		name: String,
		face: FaceId,
		lines: Lines = Lines.Prism,
		inverted: Boolean = false,
		query: String = "",
		turn: Pair<Dir, Float>? = null,
		empty: Boolean = false,
	) {
		val state = CubeState(at(face))
		turn?.let { (dir, p) ->
			state.begin(dir)
			state.progress = p
			state.away = p
		}
		compose.setContent {
			CompositionLocalProvider(LocalPalette provides palette(lines, inverted)) {
				Cube(state, onInvert = {}) { f, active -> FaceBody(f, active, lines, inverted, query, empty) }
			}
		}
		compose.onRoot().captureRoboImage("screenshots/$name.png")
	}

	@Test fun home() = shot("cube-home", FaceId.Home)
	@Test fun apps() = shot("cube-apps", FaceId.Apps)
	@Test fun search() = shot("cube-search", FaceId.Search, query = "m")
	@Test fun homeQuiet() = shot("cube-home-quiet", FaceId.Home, empty = true)
	@Test fun settings() = shot("cube-settings", FaceId.Settings)

	@Test
	@Config(qualifiers = "w393dp-h1500dp-xxhdpi")
	fun settingsTall() = shot("cube-settings-tall", FaceId.Settings)
	@Test fun notes() = shot("cube-notes", FaceId.Notes)
	@Test fun notesNoFolder() = shot("cube-notes-empty", FaceId.Notes, empty = true)
	@Test fun today() = shot("cube-today", FaceId.Today)
	@Test fun todayNothingYet() = shot("cube-today-empty", FaceId.Today, empty = true)
	@Test fun homeMono() = shot("cube-home-mono", FaceId.Home, lines = Lines.Mono)
	@Test fun homeInverted() = shot("cube-home-inverted", FaceId.Home, inverted = true)
	@Test
	@Config(qualifiers = "es-w393dp-h873dp-xxhdpi")
	fun settingsSpanish() = shot("cube-settings-es", FaceId.Settings)

	@Test fun turnRight() = shot("cube-turn-right", FaceId.Home, turn = Dir.Right to 0.35f)
	@Test fun turnUp() = shot("cube-turn-up", FaceId.Home, turn = Dir.Up to 0.35f)
}
