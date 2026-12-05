package dev.kreativa.panon.settings

import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

enum class Preset(val label: String) {
    /** Hitam dengan Aurora warna album. */
    Default("Default"),

    /** Hitam polos: tanpa Aurora, visualizer putih. Paling hemat baterai. */
    Stealth("Stealth"),

    /** Hitam dengan tepi yang menyala warna album. */
    Neon("Neon"),
}

/**
 * Pengaturan Panon. Disimpan di SharedPreferences dan berlaku langsung:
 * layar Pengaturan dan Panon berjalan di proses yang sama, jadi cukup lewat StateFlow.
 */
object Prefs {
    private lateinit var sp: SharedPreferences

    class Flag internal constructor(val key: String, private val default: Boolean) {
        internal val state = MutableStateFlow(default)
        val flow: StateFlow<Boolean> get() = state
        val value: Boolean get() = state.value
        internal fun load() { state.value = sp.getBoolean(key, default) }
        fun set(v: Boolean) {
            state.value = v
            sp.edit().putBoolean(key, v).apply()
        }
    }

    val lyricsOnline = Flag("lyrics_online", true)
    val aurora = Flag("aurora", true)
    val pillNotice = Flag("pill_notice", true)
    val pillCharging = Flag("pill_charging", true)
    val pillDevice = Flag("pill_device", true)
    val autoRestore = Flag("auto_restore", true)

    private val _preset = MutableStateFlow(Preset.Default)
    val preset: StateFlow<Preset> = _preset

    fun setPreset(p: Preset) {
        _preset.value = p
        sp.edit().putString("preset", p.name).apply()
    }

    @Volatile
    private var loaded = false

    fun init(context: Context) {
        if (loaded) return
        synchronized(this) {
            if (loaded) return
            sp = context.applicationContext.getSharedPreferences("panon", Context.MODE_PRIVATE)
            listOf(lyricsOnline, aurora, pillNotice, pillCharging, pillDevice, autoRestore).forEach { it.load() }
            _preset.value = runCatching { Preset.valueOf(sp.getString("preset", null) ?: "") }.getOrDefault(Preset.Default)
            loaded = true
        }
    }
}
