package com.skray9403.mdvinyl.media

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.provider.Settings
import android.service.notification.NotificationListenerService
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class LiveMediaTrack(
    val title: String = "",
    val artist: String = "",
    val album: String = "",
    val art: Bitmap? = null,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 214_000L,
    val sourcePackage: String = "",
    val isLiveConnected: Boolean = false
)

object MediaSyncRepository {
    private val _liveTrack = MutableStateFlow(LiveMediaTrack())
    val liveTrack: StateFlow<LiveMediaTrack> = _liveTrack.asStateFlow()

    @Volatile
    private var activeController: MediaController? = null

    fun hasNotificationAccess(context: Context): Boolean {
        val enabled = Settings.Secure.getString(context.contentResolver, "enabled_notification_listeners") ?: return false
        return enabled.contains(context.packageName)
    }

    fun openNotificationAccessSettings(context: Context) {
        val intent = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        context.startActivity(intent)
    }

    fun refreshFromSystem(context: Context) {
        if (!hasNotificationAccess(context)) {
            _liveTrack.value = LiveMediaTrack(isLiveConnected = false)
            activeController = null
            return
        }
        try {
            val msm = context.getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
            val comp = ComponentName(context, VinylNotificationListenerService::class.java)
            val controllers = msm.getActiveSessions(comp)
            val chosen = controllers.firstOrNull {
                it.playbackState?.state == PlaybackState.STATE_PLAYING
            } ?: controllers.firstOrNull()
            attachController(chosen)
        } catch (_: Throwable) {
            _liveTrack.value = LiveMediaTrack(isLiveConnected = false)
        }
    }

    internal fun attachController(controller: MediaController?) {
        activeController = controller
        if (controller == null) {
            _liveTrack.value = LiveMediaTrack(isLiveConnected = false)
            return
        }
        updateFromController(controller)
    }

    internal fun updateFromController(controller: MediaController) {
        val meta = controller.metadata
        val pb = controller.playbackState
        val title = meta?.getString(MediaMetadata.METADATA_KEY_TITLE) ?: ""
        val artist = meta?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: meta?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST) ?: ""
        val album = meta?.getString(MediaMetadata.METADATA_KEY_ALBUM) ?: ""
        val art = meta?.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: meta?.getBitmap(MediaMetadata.METADATA_KEY_ART)
        val duration = (meta?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: 214_000L).coerceAtLeast(10_000L)
        val pos = (pb?.position ?: 0L).coerceIn(0L, duration)
        val playing = pb?.state == PlaybackState.STATE_PLAYING

        _liveTrack.value = LiveMediaTrack(
            title = title,
            artist = artist,
            album = album,
            art = art,
            isPlaying = playing,
            positionMs = pos,
            durationMs = duration,
            sourcePackage = controller.packageName ?: "",
            isLiveConnected = title.isNotBlank()
        )
    }

    fun togglePlayPause(): Boolean {
        val ctrl = activeController ?: return false
        val playing = ctrl.playbackState?.state == PlaybackState.STATE_PLAYING
        if (playing) ctrl.transportControls.pause() else ctrl.transportControls.play()
        return true
    }

    fun skipNext(): Boolean {
        val ctrl = activeController ?: return false
        ctrl.transportControls.skipToNext()
        return true
    }

    fun skipPrevious(): Boolean {
        val ctrl = activeController ?: return false
        ctrl.transportControls.skipToPrevious()
        return true
    }

    fun seekToFraction(fraction: Float): Boolean {
        val ctrl = activeController ?: return false
        val dur = _liveTrack.value.durationMs.coerceAtLeast(1_000L)
        ctrl.transportControls.seekTo((dur * fraction.coerceIn(0f, 1f)).toLong())
        return true
    }
}

class VinylNotificationListenerService : NotificationListenerService() {
    private var msm: MediaSessionManager? = null
    private var currentController: MediaController? = null

    private val controllerCallback = object : MediaController.Callback() {
        override fun onMetadataChanged(metadata: MediaMetadata?) {
            currentController?.let { MediaSyncRepository.updateFromController(it) }
        }
        override fun onPlaybackStateChanged(state: PlaybackState?) {
            currentController?.let { MediaSyncRepository.updateFromController(it) }
        }
    }

    private val sessionListener = MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
        bindPrimary(controllers)
    }

    override fun onListenerConnected() {
        super.onListenerConnected()
        try {
            msm = getSystemService(Context.MEDIA_SESSION_SERVICE) as MediaSessionManager
            val comp = ComponentName(this, VinylNotificationListenerService::class.java)
            msm?.addOnActiveSessionsChangedListener(sessionListener, comp)
            bindPrimary(msm?.getActiveSessions(comp))
        } catch (_: Throwable) {
        }
    }

    override fun onListenerDisconnected() {
        super.onListenerDisconnected()
        try {
            msm?.removeOnActiveSessionsChangedListener(sessionListener)
            currentController?.unregisterCallback(controllerCallback)
        } catch (_: Throwable) {
        }
    }

    private fun bindPrimary(controllers: List<MediaController>?) {
        currentController?.unregisterCallback(controllerCallback)
        val chosen = controllers?.firstOrNull {
            it.playbackState?.state == PlaybackState.STATE_PLAYING
        } ?: controllers?.firstOrNull()
        currentController = chosen
        chosen?.registerCallback(controllerCallback)
        MediaSyncRepository.attachController(chosen)
    }
}
