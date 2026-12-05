package dev.kreativa.panon.overlay

import android.accessibilityservice.AccessibilityService
import android.annotation.SuppressLint
import android.content.Context
import android.graphics.PixelFormat
import android.os.Build
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.view.accessibility.AccessibilityEvent
import android.widget.FrameLayout
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import dev.kreativa.panon.lyrics.LyricsHub
import dev.kreativa.panon.pills.SystemPills
import dev.kreativa.panon.sessions.Sessions
import dev.kreativa.panon.shortcuts.Shortcuts
import dev.kreativa.panon.ui.DrawHeight
import dev.kreativa.panon.ui.Panon

/**
 * Dua jendela overlay:
 *  - jendela GAMBAR: ukuran tetap (sebesar panel terbuka), tidak bisa disentuh, tidak pernah di-resize,
 *    jadi animasi tidak goyang dan tidak ada alokasi buffer baru di tengah animasi;
 *  - jendela SENTUH: transparan seukuran pil, meneruskan sentuhan ke jendela gambar.
 *    Hanya jendela ini yang di-resize, dan karena tidak terlihat, resize-nya tidak tampak.
 *
 * AccessibilityService dipakai hanya untuk TYPE_ACCESSIBILITY_OVERLAY (boleh di atas status bar).
 * Isi layar tidak dibaca (canRetrieveWindowContent=false).
 */
class PanonService : AccessibilityService() {

    private val owner = OverlayOwner()
    private val expanded = mutableStateOf(false)
    private val shortcuts = mutableStateOf(false)
    private var drawRoot: View? = null
    private var touchRoot: View? = null

    private val systemPills by lazy { SystemPills(this) }

    override fun onServiceConnected() {
        LyricsHub.start(this)
        Sessions.start(this)
        Shortcuts.attach(this)
        Screen.start(this)
        systemPills.start()
        show()
    }
    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit

    override fun onConfigurationChanged(newConfig: android.content.res.Configuration) {
        super.onConfigurationChanged(newConfig)
        Screen.onConfiguration(newConfig)
    }
    override fun onInterrupt() = Unit

    override fun onDestroy() {
        systemPills.stop()
        Shortcuts.detach()
        Screen.stop(this)
        val wm = getSystemService(WindowManager::class.java)
        listOfNotNull(touchRoot, drawRoot).forEach { runCatching { wm.removeView(it) } }
        touchRoot = null
        drawRoot = null
        owner.destroy()
        super.onDestroy()
    }

    private fun Dp.px(): Int = (value * resources.displayMetrics.density + 0.5f).toInt()

    private fun params(w: Int, h: Int, x: Int, flags: Int, title: String) = WindowManager.LayoutParams(
        w, h,
        WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
        flags or
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
        PixelFormat.TRANSLUCENT,
    ).apply {
        gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
        this.x = x
        y = 0
        layoutInDisplayCutoutMode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
        } else {
            WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
        this.title = title
    }

    private fun show() {
        if (drawRoot != null) return
        val wm = getSystemService(WindowManager::class.java)
        val anchor = Anchor.from(this, wm)

        // Jendela gambar: tetap.
        // Selebar layar dan setinggi panel terbesar + geser terjauh; posisi kamera dan geser diatur di dalam Compose.
        val screenW = resources.displayMetrics.widthPixels
        val drawLp = params(
            WindowManager.LayoutParams.MATCH_PARENT, DrawHeight.px(), 0,
            WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE, "Panon",
        )
        val drawHost = FrameLayout(this).apply {
            setViewTreeLifecycleOwner(owner)
            setViewTreeSavedStateRegistryOwner(owner)
        }

        // Jendela sentuh: seukuran pil, di atas jendela gambar.
        val touchLp = params(
            anchor.idleWidth.px(), (anchor.topGap + anchor.pillHeight).px(), anchor.offsetX,
            WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH, "Panon touch",
        )

        val compose = ComposeView(this)
        // Jendela gambar mulai di x=0, y=0 layar; jendela sentuh berpusat dengan geser x/y.
        val touch = TouchProxy(
            this,
            target = compose,
            dx = { (screenW - touchLp.width) / 2f + touchLp.x },
            dy = { touchLp.y.toFloat() },
            onOutside = {
                expanded.value = false
                shortcuts.value = false
            },
        )

        compose.setContent {
            Panon(anchor = anchor, expanded = expanded, shortcuts = shortcuts) { t ->
                val w = t.width.px()
                val h = t.height.px()
                val x = anchor.offsetX + t.x.px()
                val y = t.y.px()
                // Panon bersembunyi (ukuran 0): jendela sentuh dibuat tidak bisa disentuh, supaya tidak menelan sentuhan.
                val off = w == 0 || h == 0
                val flags = if (off) touchLp.flags or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                else touchLp.flags and WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE.inv()
                val nw = w.coerceAtLeast(1)
                val nh = h.coerceAtLeast(1)
                if (touchLp.width != nw || touchLp.height != nh || touchLp.x != x || touchLp.y != y || touchLp.flags != flags) {
                    touchLp.width = nw
                    touchLp.height = nh
                    touchLp.x = x
                    touchLp.y = y
                    touchLp.flags = flags
                    if (touch.isAttachedToWindow) wm.updateViewLayout(touch, touchLp)
                }
            }
        }
        drawHost.addView(compose)
        // Status bar disembunyikan app lain (video/game layar penuh) -> Panon ikut bersembunyi.


        wm.addView(drawHost, drawLp)
        wm.addView(touch, touchLp)
        drawRoot = drawHost
        touchRoot = touch
    }
}

/** Meneruskan sentuhan dari jendela sentuh ke ComposeView di jendela gambar (geser sumbu X). */
@SuppressLint("ViewConstructor")
private class TouchProxy(
    context: Context,
    private val target: View,
    private val dx: () -> Float,
    private val dy: () -> Float,
    private val onOutside: () -> Unit,
) : View(context) {
    @SuppressLint("ClickableViewAccessibility")
    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        if (ev.actionMasked == MotionEvent.ACTION_OUTSIDE) {
            onOutside()
            return true
        }
        val copy = MotionEvent.obtain(ev)
        copy.offsetLocation(dx(), dy())
        target.dispatchTouchEvent(copy)
        copy.recycle()
        return true
    }
}
