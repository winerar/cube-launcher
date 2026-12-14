package io.github.winerar.cube.system

import android.app.ActivityOptions
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.service.notification.NotificationListenerService
import androidx.annotation.RequiresApi
import androidx.core.app.NotificationManagerCompat
import io.github.winerar.cube.data.media.Candidate
import io.github.winerar.cube.data.media.NowPlaying
import io.github.winerar.cube.data.media.pick
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Exists only so the user can grant notification access: Android hands the list of
 * playing media sessions to apps that hold it. Notifications themselves are ignored,
 * and the manifest asks only for ongoing ones, so the system barely calls it.
 */
class MediaListener : NotificationListenerService()

/**
 * The player home shows and its controls. Watches sessions only while the launcher is on
 * screen (start/stop from the activity): callbacks, no polling.
 */
class MediaSource(private val context: Context) {
	private val component = ComponentName(context, MediaListener::class.java)
	private val manager = context.getSystemService(MediaSessionManager::class.java)
	private val main = Handler(Looper.getMainLooper())
	private val _now = MutableStateFlow<NowPlaying?>(null)
	val now: StateFlow<NowPlaying?> = _now.asStateFlow()

	private var controller: MediaController? = null
	private var watching = false

	private val sessions = MediaSessionManager.OnActiveSessionsChangedListener { follow(it.orEmpty()) }
	private val changes = object : MediaController.Callback() {
		override fun onMetadataChanged(metadata: MediaMetadata?) = publish()
		override fun onPlaybackStateChanged(state: PlaybackState?) = publish()
		override fun onSessionDestroyed() = follow(currentSessions())
	}

	fun hasAccess(): Boolean = NotificationManagerCompat.getEnabledListenerPackages(context).contains(context.packageName)

	fun start() {
		if (watching || !hasAccess()) return
		runCatching {
			manager.addOnActiveSessionsChangedListener(sessions, component, main)
			watching = true
			follow(currentSessions())
		}
	}

	fun stop() {
		if (!watching) return
		runCatching { manager.removeOnActiveSessionsChangedListener(sessions) }
		controller?.unregisterCallback(changes)
		controller = null
		watching = false
	}

	fun playPause() {
		val c = controller ?: return
		if (c.playbackState?.state == PlaybackState.STATE_PLAYING) c.transportControls.pause() else c.transportControls.play()
	}

	fun next() = controller?.transportControls?.skipToNext()
	fun previous() = controller?.transportControls?.skipToPrevious()

	/** Opens the player: its own "now playing" screen if it offers one, else the app. */
	fun open() {
		val c = controller ?: return
		val opened = runCatching {
			val options = ActivityOptions.makeBasic()
			// home is on screen when this is tapped; say so, or Android 14+ may block the player's screen
			if (Build.VERSION.SDK_INT >= 34) options.setPendingIntentBackgroundActivityStartMode(startMode())
			c.sessionActivity?.send(context, 0, null, null, null, null, options.toBundle()) != null
		}.getOrDefault(false)
		if (!opened) {
			context.packageManager.getLaunchIntentForPackage(c.packageName)
				?.let { runCatching { context.startActivity(it.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)) } }
		}
	}

	@RequiresApi(34)
	private fun startMode(): Int =
		if (Build.VERSION.SDK_INT >= 36) {
			ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOW_IF_VISIBLE
		} else {
			@Suppress("DEPRECATION")
			ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
		}

	/** Notification access for cube, straight to its switch where the system allows that. */
	fun accessSettings(): Intent =
		Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS)
			.putExtra(Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME, component.flattenToString())

	private fun currentSessions(): List<MediaController> =
		runCatching { manager.getActiveSessions(component) }.getOrDefault(emptyList())

	private fun follow(list: List<MediaController>) {
		val chosen = list.getOrNull(pick(list.map { Candidate(isPlaying(it), titleOf(it) != null) }))
		if (chosen?.sessionToken != controller?.sessionToken) {
			controller?.unregisterCallback(changes)
			controller = chosen
			chosen?.registerCallback(changes, main)
		}
		publish()
	}

	private fun publish() {
		val c = controller
		val title = c?.let(::titleOf)
		_now.value = if (c == null || title == null) null else {
			val actions = c.playbackState?.actions ?: 0L
			NowPlaying(
				title = title,
				artist = c.metadata?.run { getString(MediaMetadata.METADATA_KEY_ARTIST) ?: getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST) },
				app = appLabel(c.packageName),
				playing = isPlaying(c),
				canPrevious = actions and PlaybackState.ACTION_SKIP_TO_PREVIOUS != 0L,
				canNext = actions and PlaybackState.ACTION_SKIP_TO_NEXT != 0L,
			)
		}
	}

	private fun titleOf(c: MediaController): String? = c.metadata?.run {
		getString(MediaMetadata.METADATA_KEY_TITLE) ?: getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
	}?.takeIf { it.isNotBlank() }

	private fun isPlaying(c: MediaController) = c.playbackState?.state.let {
		it == PlaybackState.STATE_PLAYING || it == PlaybackState.STATE_BUFFERING
	}

	private fun appLabel(pkg: String): String = runCatching {
		context.packageManager.run { getApplicationLabel(getApplicationInfo(pkg, 0)).toString() }
	}.getOrDefault(pkg)
}
