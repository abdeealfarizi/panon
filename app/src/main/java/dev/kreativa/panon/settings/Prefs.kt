package dev.kreativa.panon.settings

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Pengaturan Panon. Disimpan di SharedPreferences dan berlaku langsung:
 * layar Pengaturan dan Panon berjalan di proses yang sama, jadi cukup lewat StateFlow.
 */
object Prefs {
    private lateinit var sp: SharedPreferences

    abstract class Pref<T>(val key: String, val default: T) {
        internal val state = MutableStateFlow(default)
        val flow: StateFlow<T> get() = state
        val value: T get() = state.value
        internal abstract fun load()
        abstract fun set(v: T)
        fun reset() = set(default)
    }

    class Flag internal constructor(key: String, default: Boolean) : Pref<Boolean>(key, default) {
        override fun load() { state.value = sp.getBoolean(key, default) }
        override fun set(v: Boolean) {
            state.value = v
            sp.edit().putBoolean(key, v).apply()
        }
    }

    /** Angka dengan batas; nilai di luar batas dipotong. */
    class Num internal constructor(key: String, default: Float, val range: ClosedFloatingPointRange<Float>) :
        Pref<Float>(key, default) {
        override fun load() { state.value = sp.getFloat(key, default).coerceIn(range) }
        override fun set(v: Float) {
            val c = v.coerceIn(range)
            state.value = c
            sp.edit().putFloat(key, c).apply()
        }
    }

    class Text internal constructor(key: String, default: String) : Pref<String>(key, default) {
        override fun load() { state.value = sp.getString(key, default) ?: default }
        override fun set(v: String) {
            state.value = v
            sp.edit().putString(key, v).apply()
        }
    }

    class Choice<E : Enum<E>> internal constructor(key: String, default: E, private val all: Array<E>) :
        Pref<E>(key, default) {
        override fun load() { state.value = all.firstOrNull { it.name == sp.getString(key, null) } ?: default }
        override fun set(v: E) {
            state.value = v
            sp.edit().putString(key, v.name).apply()
        }
    }

    val lyricsOnline = Flag("lyrics_online", true)
    val aurora = Flag("aurora", true)
    val pillNotice = Flag("pill_notice", true)
    val pillCharging = Flag("pill_charging", true)
    val pillDevice = Flag("pill_device", true)
    val autoRestore = Flag("auto_restore", true)

    /** Paket app favorit untuk panel shortcut, dipisah koma (maks. 4). */
    val favoriteApps = Text("favorite_apps", "")

    val showLyrics = Flag("show_lyrics", true)
    val shadow = Flag("shadow", true)
    val showOnLock = Flag("show_on_lock", true)
    val pillBattery = Flag("pill_battery", true)
    val pillRinger = Flag("pill_ringer", true)
    val quickReply = Flag("quick_reply", true)
    val pillCall = Flag("pill_call", true)

    // Gestur pil saat diam / musik / timer. Nilainya id aksi dari Gestures.
    val gestureTap = Text("gesture_tap", "panel")
    val gestureDouble = Text("gesture_double", "none")
    val gestureHold = Text("gesture_hold", "shortcuts")

    // Panel musik dan lirik.
    /** "standard", "slim", "wavy", atau "squiggly". */
    val seekStyle = Text("seek_style", "wavy")
    /** Ketebalan seek bar: "s", "m", atau "l". */
    val seekThick = Text("seek_thick", "m")
    /** "aurora", "gradient", atau "cover". */
    val musicBg = Text("music_bg", "aurora")
    /** "default", "serif", "condensed", atau "mono". */
    val lyricFont = Text("lyric_font", "default")
    /** "s", "m", atau "l". */
    val lyricSize = Text("lyric_size", "m")
    val lyricRoman = Flag("lyric_roman", false)
    val lyricTranslate = Flag("lyric_translate", false)

    // Skala ukuran (1 = bawaan) dan geser posisi (dp), terpisah untuk saat diam dan saat terbuka.
    val idleWidth = Num("idle_w", 1f, 0.7f..1.6f)
    val idleHeight = Num("idle_h", 1f, 0.85f..1.4f)
    val idleX = Num("idle_x", 0f, -60f..60f)
    val idleY = Num("idle_y", 0f, 0f..40f)
    val openWidth = Num("open_w", 1f, 0.85f..1.05f)
    val openHeight = Num("open_h", 1f, 0.9f..1.3f)
    val openX = Num("open_x", 0f, -40f..40f)
    val openY = Num("open_y", 0f, 0f..60f)

    val idleLayout get() = listOf(idleWidth, idleHeight, idleX, idleY)
    val openLayout get() = listOf(openWidth, openHeight, openX, openY)

    @Volatile
    private var loaded = false

    fun init(context: Context) {
        if (loaded) return
        synchronized(this) {
            if (loaded) return
            sp = context.applicationContext.getSharedPreferences("panon", Context.MODE_PRIVATE)
            (listOf(lyricsOnline, aurora, pillNotice, pillCharging, pillDevice, autoRestore, showLyrics, shadow, favoriteApps, showOnLock, pillBattery, pillRinger, quickReply, pillCall, gestureTap, gestureDouble, gestureHold, seekStyle, seekThick, musicBg, lyricFont, lyricSize, lyricRoman, lyricTranslate) +
                idleLayout + openLayout).forEach { it.load() }
            loaded = true
        }
    }
}

/** Layar Pengaturan meminta Panon menampilkan panel terbuka (tanpa isi) sebagai pratinjau. */
object Preview {
    val open = MutableStateFlow(false)
}
