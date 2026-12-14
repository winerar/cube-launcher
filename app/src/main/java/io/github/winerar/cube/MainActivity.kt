package io.github.winerar.cube

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.addCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.mutableIntStateOf
import io.github.winerar.cube.probe.ProbeScreen

/** The home screen. For now it shows the probe: gestures and icon sources, tested on the phone. */
class MainActivity : ComponentActivity() {
	/** Bumped on every return to the home screen, so state read from the system refreshes. */
	private val resumes = mutableIntStateOf(0)

	override fun onCreate(savedInstanceState: Bundle?) {
		enableEdgeToEdge(
			statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
			navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
		)
		super.onCreate(savedInstanceState)
		// a home screen has nowhere to go back to
		onBackPressedDispatcher.addCallback(this) {}
		setContent { ProbeScreen(resumes.intValue) }
	}

	override fun onResume() {
		super.onResume()
		resumes.intValue++
	}
}
