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
import io.github.winerar.cube.data.Prefs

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
		val prefs = Prefs(this)
		setContent { Launcher(prefs, home.value, resumes.intValue) }
	}

	/** Home pressed: turn to the home face if the launcher is in view, else just be there. */
	override fun onNewIntent(intent: Intent) {
		super.onNewIntent(intent)
		if (intent.hasCategory(Intent.CATEGORY_HOME)) {
			val inView = lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED)
			home.value = HomePress(home.value.count + 1, animate = inView)
		}
	}

	override fun onResume() {
		super.onResume()
		resumes.intValue++
	}
}
