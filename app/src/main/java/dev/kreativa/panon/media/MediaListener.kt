package dev.kreativa.panon.media

import android.content.ComponentName
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import dev.kreativa.panon.pills.Notices

/**
 * Akses notifikasi dibutuhkan Android untuk membaca sesi media dari semua player.
 * Panon mengikuti player yang sedang memutar; kalau tidak ada, player terakhir.
 */
class MediaListener : NotificationListenerService() {

    private var sessions: MediaSessionManager? = null
    private var current: MediaController? = null
    private val main = Handler(Looper.getMainLooper())

    private val onSessions = MediaSessionManager.OnActiveSessionsChangedListener { pick(it) }

    private val callback = object : MediaController.Callback() {
        override fun onMetadataChanged(metadata: MediaMetadata?) = MediaHub.publish(current)
        override fun onPlaybackStateChanged(state: PlaybackState?) = pick(activeSessions())
        override fun onSessionDestroyed() = pick(activeSessions())
    }

    private fun me() = ComponentName(this, MediaListener::class.java)

    private fun activeSessions(): List<MediaController>? =
        runCatching { sessions?.getActiveSessions(me()) }.getOrNull()

    private val notices by lazy { Notices(this) }

    override fun onNotificationPosted(sbn: StatusBarNotification?, rankingMap: RankingMap?) {
        if (sbn != null) runCatching { notices.onPosted(sbn, rankingMap) }
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        if (sbn != null) notices.onRemoved(sbn)
    }

    override fun onListenerConnected() {
        sessions = getSystemService(MediaSessionManager::class.java)
        runCatching { sessions?.addOnActiveSessionsChangedListener(onSessions, me(), main) }
        pick(activeSessions())
    }

    override fun onListenerDisconnected() {
        runCatching { sessions?.removeOnActiveSessionsChangedListener(onSessions) }
        attach(null)
    }

    private fun pick(list: List<MediaController>?) {
        val best = list?.firstOrNull { it.playbackState?.state == PlaybackState.STATE_PLAYING }
            ?: list?.firstOrNull { it.sessionToken == current?.sessionToken }
            ?: list?.firstOrNull()
        if (best?.sessionToken != current?.sessionToken) attach(best) else MediaHub.publish(current)
    }

    private fun attach(c: MediaController?) {
        current?.unregisterCallback(callback)
        current = c
        c?.registerCallback(callback, main)
        MediaHub.publish(c)
    }
}
