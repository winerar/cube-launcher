package io.github.winerar.cube

import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.lifecycle.Lifecycle

/** The home screen. */
class MainActivity : ComponentActivity() {
	/** Bumped on every return to the home screen, so state read from the system refreshes. */
	private val resumes = mutableIntStateOf(0)
	private val home = mutableStateOf(HomePress(0, animate = false))

	override fun onCreate(savedInstanceState: Bundle?) {
		enableEdgeToEdge(
			statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
			navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
		)
		super.onCreate(savedInstanceState)
		val app = application as CubeApp
		setContent { Launcher(app, home.value, resumes.intValue) }
	}

	/** Home pressed: turn to the home face if the launcher is in view, else just be there. */
	override fun onNewIntent(intent: Intent) {
		super.onNewIntent(intent)
		if (intent.hasCategory(Intent.CATEGORY_HOME)) {
			val inView = lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
			home.value = HomePress(home.value.count + 1, animate = inView)
		}
	}

	override fun onStart() {
		super.onStart()
		// follow the player only while home is on screen
		(application as CubeApp).media.start()
	}

	override fun onStop() {
		super.onStop()
		(application as CubeApp).media.stop()
		(application as CubeApp).flushNotes()
	}

	override fun onResume() {
		super.onResume()
		// labels follow the language; reread only if it changed while we were away
		(application as CubeApp).apps.load(resources.configuration.locales[0])
		resumes.intValue++
	}
}
