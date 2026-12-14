package io.github.winerar.cube

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit
import io.github.winerar.cube.art.CubeArt
import io.github.winerar.cube.art.Lines

/**
 * The three settings, in SharedPreferences. The wallpaper runs in the same process as the
 * settings screen, so it hears a change at once through [listen].
 */
class Prefs(context: Context) {
	private val sp = context.getSharedPreferences("cube", Context.MODE_PRIVATE)

	var lines: Lines
		get() = Lines.entries.firstOrNull { it.name == sp.getString(LINES, null) } ?: Lines.Prism
		set(v) = sp.edit { putString(LINES, v.name) }

	var inverted: Boolean
		get() = sp.getBoolean(INVERTED, false)
		set(v) = sp.edit { putBoolean(INVERTED, v) }

	/** The cube drifts on its own; off, it moves only with the home screens and taps. */
	var drifting: Boolean
		get() = sp.getBoolean(DRIFTING, true)
		set(v) = sp.edit { putBoolean(DRIFTING, v) }

	/** The art for the current theme. */
	fun art(density: Float) = CubeArt(lines, inverted, density)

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
		const val DRIFTING = "drifting"
	}
}
