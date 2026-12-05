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
import dev.kreativa.panon.ui.PanelSize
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
    private var drawRoot: View? = null
    private var touchRoot: View? = null

    private val systemPills by lazy { SystemPills(this) }

    override fun onServiceConnected() {
        LyricsHub.start(this)
        systemPills.start()
        show()
    }
    override fun onAccessibilityEvent(event: AccessibilityEvent?) = Unit
    override fun onInterrupt() = Unit

    override fun onDestroy() {
        systemPills.stop()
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
        val drawW = (PanelSize.width + 16.dp).px()
        val drawH = (anchor.topGap + PanelSize.height + 12.dp).px()
        val drawLp = params(drawW, drawH, anchor.offsetX, WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE, "Panon")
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
        val touch = TouchProxy(
            this,
            target = compose,
            dx = { (drawLp.width - touchLp.width) / 2f },
            onOutside = { expanded.value = false },
        )

        compose.setContent {
            Panon(anchor = anchor, expanded = expanded) { size ->
                val w = size.width.px()
                val h = (anchor.topGap + size.height).px()
                if (touchLp.width != w || touchLp.height != h) {
                    touchLp.width = w
                    touchLp.height = h
                    if (touch.isAttachedToWindow) wm.updateViewLayout(touch, touchLp)
                }
            }
        }
        drawHost.addView(compose)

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
    private val onOutside: () -> Unit,
) : View(context) {
    @SuppressLint("ClickableViewAccessibility")
    override fun dispatchTouchEvent(ev: MotionEvent): Boolean {
        if (ev.actionMasked == MotionEvent.ACTION_OUTSIDE) {
            onOutside()
            return true
        }
        val copy = MotionEvent.obtain(ev)
        copy.offsetLocation(dx(), 0f)
        target.dispatchTouchEvent(copy)
        copy.recycle()
        return true
    }
}
