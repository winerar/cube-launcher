package io.github.winerar.cube.settings

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Canvas
import android.os.SystemClock
import android.view.View
import io.github.winerar.cube.art.CubeArt
import io.github.winerar.cube.wallpaper.Scene

/**
 * The wallpaper as it will look, inside the settings screen: the same scene, drawn by a
 * plain view. A tap gives the cube a quarter turn, as a tap on the home screen does.
 */
@SuppressLint("ViewConstructor")
class CubePreview(context: Context, art: CubeArt, drifting: Boolean) : View(context) {
	// the scene asks for a frame; the view draws it in onDraw, at the frame's own time
	private val scene = Scene(art, drifting) { invalidate() }

	init {
		isClickable = true
		setOnClickListener { scene.tap(SystemClock.uptimeMillis()) }
	}

	fun theme(art: CubeArt, drifting: Boolean) = scene.theme(art, drifting)

	override fun onDraw(canvas: Canvas) = scene.render(canvas, width, height, drawingTime)

	override fun onVisibilityAggregated(isVisible: Boolean) {
		super.onVisibilityAggregated(isVisible)
		scene.show(isVisible)
	}

	override fun onDetachedFromWindow() {
		scene.show(false)
		super.onDetachedFromWindow()
	}
}
