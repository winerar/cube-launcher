package io.github.winerar.cube.data.media

import androidx.compose.runtime.Immutable

/** What is playing, as home shows it. */
@Immutable
data class NowPlaying(
	val title: String,
	val artist: String?,
	/** The player's name, for the line under the title. */
	val app: String,
	val playing: Boolean,
	val canPrevious: Boolean,
	val canNext: Boolean,
)

/** A media session as far as choosing one goes. */
data class Candidate(val playing: Boolean, val hasTitle: Boolean)

/**
 * Which of the active sessions home shows: one that plays, else one with something to
 * show; among equals the system's order, most recent first. -1 if none is worth showing.
 */
fun pick(sessions: List<Candidate>): Int {
	val playing = sessions.indexOfFirst { it.playing && it.hasTitle }
	if (playing >= 0) return playing
	return sessions.indexOfFirst { it.hasTitle }
}
