package dev.kreativa.panon.pills

import android.app.ActivityOptions
import android.app.Notification
import android.app.PendingIntent
import android.app.Person
import android.content.Context
import android.graphics.Bitmap
import android.media.AudioManager
import android.os.Build
import android.service.notification.StatusBarNotification
import androidx.core.graphics.drawable.toBitmap
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Panggilan telepon (atau panggilan WhatsApp/Telegram) yang sedang berdering atau berlangsung. */
data class Call(
    val key: String,
    val name: String,
    val appLabel: String,
    val avatar: Bitmap?,
    val incoming: Boolean,
    val answer: PendingIntent?,
    val decline: PendingIntent?,
    val hangUp: PendingIntent?,
    val open: PendingIntent?,
    /** Mulai berlangsung (jam dinding), untuk penghitung durasi. */
    val since: Long,
)

/**
 * Membaca notifikasi panggilan dari app telepon dan app chat. Tanpa izin telepon tambahan:
 * tombol angkat/tolak memakai aksi milik notifikasi panggilan itu sendiri.
 */
object Calls {
    private val _current = MutableStateFlow<Call?>(null)
    val current: StateFlow<Call?> = _current

    /** Kartu panggilan masuk disingkirkan (geser ke atas): tampil sebagai pil kecil saja. */
    val minimized = MutableStateFlow(false)

    /** Panggilan berlangsung: pil diketuk dan membesar jadi kartu (bisukan, akhiri). */
    val expanded = MutableStateFlow(false)

    private val _muted = MutableStateFlow(false)
    val muted: StateFlow<Boolean> = _muted

    /** Mikrofon dibisukan oleh Panon: dikembalikan saat panggilan selesai. */
    private var mutedByUs = false
    private var audio: AudioManager? = null

    private val answerWords = listOf("jawab", "terima", "angkat", "answer", "accept")
    private val declineWords = listOf("tolak", "decline", "reject", "abaikan", "dismiss", "ignore")
    private val hangUpWords = listOf("akhiri", "putus", "tutup", "hang up", "end call", "end")

    fun isCall(n: Notification) = n.category == Notification.CATEGORY_CALL

    fun onPosted(context: Context, sbn: StatusBarNotification, label: String) {
        val n = sbn.notification ?: return
        if (!isCall(n)) return
        val x = n.extras
        val type = x.getInt(Notification.EXTRA_CALL_TYPE, 0)
        val actions = n.actions.orEmpty()
        fun find(words: List<String>) = actions.firstOrNull { a ->
            val t = a.title?.toString()?.lowercase().orEmpty()
            words.any { t.contains(it) }
        }?.actionIntent

        val answer = pi(x, Notification.EXTRA_ANSWER_INTENT) ?: find(answerWords)
        val decline = pi(x, Notification.EXTRA_DECLINE_INTENT) ?: find(declineWords)
        val hangUp = pi(x, Notification.EXTRA_HANG_UP_INTENT) ?: find(hangUpWords)
        val incoming = when (type) {
            Notification.CallStyle.CALL_TYPE_INCOMING, Notification.CallStyle.CALL_TYPE_SCREENING -> true
            Notification.CallStyle.CALL_TYPE_ONGOING -> false
            else -> answer != null
        }
        // Notifikasi panggilan tanpa aksi apa pun (misalnya "panggilan tak terjawab" berkategori call): abaikan.
        if (answer == null && decline == null && hangUp == null && !incoming) return

        val person = if (Build.VERSION.SDK_INT >= 31) {
            runCatching { x.getParcelable(Notification.EXTRA_CALL_PERSON, Person::class.java) }.getOrNull()
        } else null
        val name = person?.name?.toString()
            ?: x.getCharSequence(Notification.EXTRA_TITLE)?.toString()
            ?: label
        val avatar = runCatching {
            (person?.icon ?: n.getLargeIcon())?.loadDrawable(context)?.toBitmap(120, 120)
        }.getOrNull()

        val prev = _current.value
        val since = when {
            incoming -> 0L
            x.getBoolean(Notification.EXTRA_SHOW_CHRONOMETER) && n.`when` > 0 -> n.`when`
            prev?.key == sbn.key && prev.since > 0 -> prev.since
            else -> System.currentTimeMillis()
        }
        if (audio == null) audio = context.applicationContext.getSystemService(AudioManager::class.java)
        if (prev?.key != sbn.key || prev.incoming != incoming) {
            minimized.value = false
            expanded.value = false
        }
        _muted.value = runCatching { audio?.isMicrophoneMute == true }.getOrDefault(false)
        _current.value = Call(
            key = sbn.key, name = name, appLabel = label, avatar = avatar, incoming = incoming,
            answer = answer, decline = decline, hangUp = hangUp, open = n.fullScreenIntent ?: n.contentIntent,
            since = since,
        )
    }

    fun onRemoved(key: String) {
        if (_current.value?.key == key) {
            _current.value = null
            minimized.value = false
            expanded.value = false
            if (mutedByUs) runCatching { audio?.isMicrophoneMute = false }
            mutedByUs = false
            _muted.value = false
        }
    }

    /** Bisukan / nyalakan mikrofon. Berlaku untuk telepon biasa dan panggilan WhatsApp/Telegram. */
    fun toggleMute(context: Context) {
        val am = audio ?: context.applicationContext.getSystemService(AudioManager::class.java).also { audio = it }
        val on = !am.isMicrophoneMute
        runCatching { am.isMicrophoneMute = on }
        mutedByUs = on
        _muted.value = am.isMicrophoneMute
    }

    private fun pi(x: android.os.Bundle, key: String): PendingIntent? =
        if (Build.VERSION.SDK_INT >= 33) x.getParcelable(key, PendingIntent::class.java)
        else @Suppress("DEPRECATION") x.getParcelable(key)

    /** Kirim aksi notifikasi; boleh membuka layar panggilan dari latar (Android 14). */
    fun send(context: Context, pi: PendingIntent?): Boolean {
        pi ?: return false
        return runCatching {
            val opts = if (Build.VERSION.SDK_INT >= 34) {
                ActivityOptions.makeBasic()
                    .setPendingIntentBackgroundActivityStartMode(ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED)
                    .toBundle()
            } else null
            pi.send(context, 0, null, null, null, null, opts)
        }.isSuccess
    }
}
