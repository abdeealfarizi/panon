package dev.kreativa.panon.pills

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.BatteryManager
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.core.content.ContextCompat
import dev.kreativa.panon.settings.Prefs

/**
 * Pill dari sistem: mulai mengisi daya, dan perangkat audio (earbuds, speaker, headset) tersambung.
 * Perangkat audio dibaca lewat AudioDeviceCallback, jadi tidak perlu izin Bluetooth.
 */
class SystemPills(private val context: Context) {
    private val main = Handler(Looper.getMainLooper())
    private val audio = context.getSystemService(AudioManager::class.java)
    private var startedAt = 0L

    private val power = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) {
            if (i.action != Intent.ACTION_POWER_CONNECTED || !Prefs.pillCharging.value) return
            val level = c.getSystemService(BatteryManager::class.java)
                ?.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY) ?: return
            PillHub.post(Pill.Charging(level.coerceIn(0, 100)))
        }
    }

    /** Level terakhir; pill hanya muncul saat level BARU melewati 20% atau 10% ke bawah. */
    private var lastLevel = -1

    private val battery = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) {
            val raw = i.getIntExtra(BatteryManager.EXTRA_LEVEL, -1)
            val scale = i.getIntExtra(BatteryManager.EXTRA_SCALE, 100)
            if (raw < 0 || scale <= 0) return
            val level = raw * 100 / scale
            // Tercolok ke charger (AC/USB/wireless) = tidak perlu diperingatkan.
            val charging = i.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) != 0
            val prev = lastLevel
            lastLevel = level
            if (prev < 0 || charging || !Prefs.pillBattery.value) return
            if ((prev > 20 && level <= 20) || (prev > 10 && level <= 10)) PillHub.post(Pill.Battery(level))
        }
    }

    private val ringer = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) {
            // Siaran pertama saat mendaftar adalah keadaan sekarang, bukan perubahan.
            if (SystemClock.elapsedRealtime() - startedAt < 1500 || !Prefs.pillRinger.value) return
            val mode = i.getIntExtra(AudioManager.EXTRA_RINGER_MODE, -1)
            if (mode >= 0) PillHub.post(Pill.Ringer(mode))
        }
    }

    private val sinks = setOf(
        AudioDeviceInfo.TYPE_BLUETOOTH_A2DP, AudioDeviceInfo.TYPE_BLE_HEADSET, AudioDeviceInfo.TYPE_BLE_SPEAKER,
        AudioDeviceInfo.TYPE_WIRED_HEADSET, AudioDeviceInfo.TYPE_WIRED_HEADPHONES, AudioDeviceInfo.TYPE_USB_HEADSET,
    )

    private val devices = object : AudioDeviceCallback() {
        override fun onAudioDevicesAdded(added: Array<out AudioDeviceInfo>) {
            // Panggilan pertama berisi semua perangkat yang sudah tersambung; itu bukan "baru tersambung".
            if (SystemClock.elapsedRealtime() - startedAt < 1500 || !Prefs.pillDevice.value) return
            val d = added.firstOrNull { it.isSink && it.type in sinks } ?: return
            val name = d.productName?.toString()?.trim().orEmpty().ifEmpty {
                if (d.type == AudioDeviceInfo.TYPE_WIRED_HEADSET || d.type == AudioDeviceInfo.TYPE_WIRED_HEADPHONES) {
                    "Headset kabel"
                } else "Perangkat audio"
            }
            PillHub.post(Pill.Device(name))
        }
    }

    fun start() {
        startedAt = SystemClock.elapsedRealtime()
        ContextCompat.registerReceiver(
            context, power, IntentFilter(Intent.ACTION_POWER_CONNECTED), ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        audio?.registerAudioDeviceCallback(devices, main)
        ContextCompat.registerReceiver(context, battery, IntentFilter(Intent.ACTION_BATTERY_CHANGED), ContextCompat.RECEIVER_NOT_EXPORTED)
        ContextCompat.registerReceiver(context, ringer, IntentFilter(AudioManager.RINGER_MODE_CHANGED_ACTION), ContextCompat.RECEIVER_NOT_EXPORTED)
    }

    fun stop() {
        runCatching { context.unregisterReceiver(power) }
        runCatching { context.unregisterReceiver(battery) }
        runCatching { context.unregisterReceiver(ringer) }
        audio?.unregisterAudioDeviceCallback(devices)
    }
}
