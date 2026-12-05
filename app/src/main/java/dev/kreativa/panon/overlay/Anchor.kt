package dev.kreativa.panon.overlay

import android.content.Context
import android.os.Build
import android.view.WindowManager
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Posisi Panon terhadap kamera punch-hole.
 * offsetX: geser dari tengah layar (px) supaya Panon tepat di kamera.
 */
data class Anchor(
    val offsetX: Int,
    val cutoutHeight: Dp,
    val cutoutWidth: Dp,
) {
    /** Pil ramping: lebih pendek dari status bar, lebar ±3,2× tingginya. */
    val pillHeight: Dp get() = (cutoutHeight - 10.dp).coerceIn(24.dp, 32.dp)
    val topGap: Dp get() = ((cutoutHeight - pillHeight) / 2).coerceAtLeast(2.dp)
    val idleWidth: Dp get() = (pillHeight * 3.2f).coerceAtLeast(cutoutWidth + 24.dp)

    companion object {
        fun from(context: Context, wm: WindowManager): Anchor {
            val dm = context.resources.displayMetrics
            val density = dm.density
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                val metrics = wm.currentWindowMetrics
                val rect = metrics.windowInsets.displayCutout?.boundingRectTop
                if (rect != null && !rect.isEmpty) {
                    val screenW = metrics.bounds.width()
                    return Anchor(
                        offsetX = rect.centerX() - screenW / 2,
                        cutoutHeight = (rect.height() / density).dp,
                        cutoutWidth = (rect.width() / density).dp,
                    )
                }
            }
            // Tanpa info cutout: tengah layar, setinggi status bar.
            val sbId = context.resources.getIdentifier("status_bar_height", "dimen", "android")
            val sb = if (sbId > 0) context.resources.getDimensionPixelSize(sbId) else (32 * density).toInt()
            return Anchor(0, (sb / density).dp, 40.dp)
        }
    }
}
