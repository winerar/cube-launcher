package io.github.winerar.cube

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import io.github.winerar.cube.art.CubeArt
import io.github.winerar.cube.art.Depth
import io.github.winerar.cube.art.Lines
import io.github.winerar.cube.art.Motion

/**
 * The settings, in SharedPreferences: how the cube looks and each of its motions. The
 * wallpaper runs in the same process as the settings screen, so it hears a change at once
 * through [listen].
 */
class Prefs(context: Context) {
	private val sp = context.getSharedPreferences("cube", Context.MODE_PRIVATE)

	var lines: Lines
		get() = Lines.entries.firstOrNull { it.name == sp.getString(LINES, null) } ?: Lines.Prism
		set(v) = sp.edit { putString(LINES, v.name) }

	var inverted: Boolean
		get() = sp.getBoolean(INVERTED, false)
		set(v) = sp.edit { putBoolean(INVERTED, v) }

	/** Every edge shows, as through glass; off, the cube is solid. */
	var seeThrough: Boolean
		get() = sp.getBoolean(SEE_THROUGH, false)
		set(v) = sp.edit { putBoolean(SEE_THROUGH, v) }

	/** Edges leave a fading trail as they move. */
	var trail: Boolean
		get() = sp.getBoolean(TRAIL, false)
		set(v) = sp.edit { putBoolean(TRAIL, v) }

	/** The cube turns on its own. */
	var turning: Boolean
		get() = sp.getBoolean(TURNING, true)
		set(v) = sp.edit { putBoolean(TURNING, v) }

	/** How it comes and goes: still, floating, or bouncing off the glass. */
	var depth: Depth
		get() = Depth.entries.firstOrNull { it.name == sp.getString(DEPTH, null) } ?: Depth.Bounce
		set(v) = sp.edit { putString(DEPTH, v.name) }

	/** The home screens' pages turn the cube. */
	var pages: Boolean
		get() = sp.getBoolean(PAGES, true)
		set(v) = sp.edit { putBoolean(PAGES, v) }

	/** A tap on an empty spot turns the cube a quarter. */
	var taps: Boolean
		get() = sp.getBoolean(TAPS, true)
		set(v) = sp.edit { putBoolean(TAPS, v) }

	/** The motions that run on their own. */
	val motion get() = Motion(turning, depth)

	/** The art for the current theme. */
	fun art(density: Float) = CubeArt(lines, inverted, density, seeThrough, trail)

	/**
	 * Calls [onChange] after every change until the returned function is called. The
	 * listener is held here: SharedPreferences keeps only a weak reference to it.
	 */
	fun listen(onChange: () -> Unit): () -> Unit {
		val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ -> onChange() }
		sp.registerOnSharedPreferenceChangeListener(listener)
		held += listener
		return {
			sp.unregisterOnSharedPreferenceChangeListener(listener)
			held -= listener
		}
	}

	private val held = mutableListOf<SharedPreferences.OnSharedPreferenceChangeListener>()

	private companion object {
		const val LINES = "lines"
		const val INVERTED = "inverted"
		const val SEE_THROUGH = "see_through"
		const val TRAIL = "trail"
		const val TURNING = "turning"
		const val DEPTH = "depth"
		const val PAGES = "pages"
		const val TAPS = "taps"
	}
}
