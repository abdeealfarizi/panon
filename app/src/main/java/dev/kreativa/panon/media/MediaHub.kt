package dev.kreativa.panon.media

import android.app.ActivityOptions
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.os.Build
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.PlaybackState
import android.os.SystemClock
import androidx.palette.graphics.Palette
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Lagu yang sedang dimuat di player mana pun. */
data class Track(
    val title: String,
    val artist: String,
    val album: String,
    val art: Bitmap?,
    /** Warna aksen dari cover album (ARGB), atau null kalau tidak ada cover. */
    val accent: Int?,
    /** Sampai 3 warna cover album untuk Aurora. */
    val palette: List<Int>,
    val durationMs: Long,
    val playing: Boolean,
    val positionMs: Long,
    val positionAt: Long,
    val speed: Float,
    /** Paket app pemutar. */
    val pkg: String = "",
) {
    /** Video pendek (TikTok, Reels, dll): bukan musik, jadi ketuk pil tidak diprioritaskan ke kontrol media. */
    val shortVideo: Boolean get() = pkg in ShortVideoApps

    fun positionNow(now: Long = SystemClock.elapsedRealtime()): Long {
        val p = if (playing) positionMs + ((now - positionAt) * speed).toLong() else positionMs
        return if (durationMs > 0) p.coerceIn(0, durationMs) else p.coerceAtLeast(0)
    }
}

private val ShortVideoApps = setOf(
    "com.zhiliaoapp.musically", "com.zhiliaoapp.musically.go", "com.ss.android.ugc.trill",
    "com.ss.android.ugc.aweme", "com.ss.android.ugc.aweme.lite",
    "com.instagram.android", "com.instagram.lite", "com.facebook.katana", "com.facebook.lite",
    "com.kwai.video", "com.kwai.bulldog", "video.like", "com.snapchat.android",
)

/** Satu sumber kebenaran untuk musik: diisi MediaListener, dibaca Panon. */
object MediaHub {
    private val _track = MutableStateFlow<Track?>(null)
    val track: StateFlow<Track?> = _track

    @Volatile
    private var controller: MediaController? = null
    private var lastArt: Bitmap? = null
    private var lastColors: List<Int> = emptyList()

    internal fun publish(c: MediaController?) {
        controller = c
        _track.value = c?.let(::read)
    }

    private fun read(c: MediaController): Track? {
        val md = c.metadata ?: return null
        val title = md.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: md.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE)
            ?: return null
        val artist = md.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: md.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST)
            ?: md.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE)
            ?: ""
        val art = md.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: md.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: md.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON)
        val colors = if (art != null && art === lastArt) lastColors else art?.let(::colorsOf).orEmpty()
        lastArt = art
        lastColors = colors

        val st = c.playbackState
        return Track(
            title = title,
            artist = artist,
            album = md.getString(MediaMetadata.METADATA_KEY_ALBUM).orEmpty(),
            art = art,
            accent = colors.firstOrNull(),
            palette = colors,
            durationMs = md.getLong(MediaMetadata.METADATA_KEY_DURATION),
            playing = st?.state == PlaybackState.STATE_PLAYING,
            positionMs = st?.position ?: 0L,
            positionAt = st?.lastPositionUpdateTime ?: SystemClock.elapsedRealtime(),
            speed = st?.playbackSpeed?.takeIf { it > 0f } ?: 1f,
            pkg = c.packageName,
        )
    }

    /** Warna pertama = aksen; sisanya untuk Aurora. */
    private fun colorsOf(bmp: Bitmap): List<Int> = runCatching {
        val p = Palette.from(bmp).maximumColorCount(16).generate()
        listOfNotNull(
            p.vibrantSwatch, p.lightVibrantSwatch, p.darkVibrantSwatch, p.mutedSwatch, p.dominantSwatch,
        ).map { it.rgb }.distinct().take(3)
    }.getOrDefault(emptyList())

    fun toggle() {
        val c = controller ?: return
        if (c.playbackState?.state == PlaybackState.STATE_PLAYING) c.transportControls.pause()
        else c.transportControls.play()
    }

    /** Buka app player yang sedang memutar (halaman "sedang diputar" kalau app menyediakannya). */
    fun openPlayer(context: Context) {
        val c = controller ?: return
        runCatching {
            val pi = c.sessionActivity
            if (pi != null) {
                val opts = if (Build.VERSION.SDK_INT >= 34) {
                    ActivityOptions.makeBasic()
                        .setPendingIntentBackgroundActivityStartMode(ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED)
                        .toBundle()
                } else null
                pi.send(context, 0, null, null, null, null, opts)
            } else {
                context.packageManager.getLaunchIntentForPackage(c.packageName)
                    ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    ?.let(context::startActivity)
            }
        }
    }

    fun next() = controller?.transportControls?.skipToNext()
    fun previous() = controller?.transportControls?.skipToPrevious()
    fun seekTo(ms: Long) = controller?.transportControls?.seekTo(ms)
}
