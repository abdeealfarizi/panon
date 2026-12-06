package dev.kreativa.panon.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog

/**
 * Komponen layar Pengaturan, satu bahasa visual dengan island: latar hitam, kartu abu gelap bersudut besar,
 * sakelar kapsul, tombol pil, dan slider seperti seek bar panel musik.
 */
object Kit {
    val Bg = Color.Black
    val Card = Color(0xFF1C1C1E)
    val Raised = Color(0xFF2C2C2E)
    val Line = Color(0xFF38383A)
    val Text = Color.White
    val Dim = Color(0xFF8E8E93)
    val Blue = Color(0xFF0A84FF)
    val Green = Color(0xFF30D158)
    val Orange = Color(0xFFFF9F0A)
    val Red = Color(0xFFFF453A)
    val Purple = Color(0xFFBF5AF2)
    val Pink = Color(0xFFFF375F)
    val Teal = Color(0xFF64D2FF)
    val Indigo = Color(0xFF5E5CE6)
    val Yellow = Color(0xFFFFD60A)

    val title = TextStyle(Text, 16.sp, FontWeight.Medium)
    val body = TextStyle(Dim, 13.sp, lineHeight = 18.sp)
    val value = TextStyle(Dim, 15.sp)
}

/** Lencana ikon: kotak bulat berwarna dengan ikon putih. */
@Composable
fun Badge(icon: ImageVector, tint: Color, size: Dp = 26.dp) {
    Box(Modifier.size(size).clip(RoundedCornerShape(size * 0.3f)).background(tint), contentAlignment = Alignment.Center) {
        Icon(icon, null, tint = Color.White, modifier = Modifier.size(size * 0.62f))
    }
}

/** Satu bagian: judul dengan lencana, kartu berisi baris, dan keterangan opsional di bawahnya. */
@Composable
fun Section(
    title: String,
    icon: ImageVector,
    tint: Color,
    footer: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Row(
        Modifier.padding(start = 6.dp, top = 28.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Badge(icon, tint)
        Spacer(Modifier.width(10.dp))
        BasicText(title, style = TextStyle(Kit.Text, 17.sp, FontWeight.SemiBold))
    }
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Kit.Card)) { content() }
    if (footer != null) {
        BasicText(footer, style = Kit.body, modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 8.dp))
    }
}

@Composable
fun RowDivider() {
    Box(Modifier.padding(start = 16.dp).fillMaxWidth().height(0.6.dp).background(Kit.Line))
}

/** Sakelar kapsul ala island: hijau saat aktif, bulatan putih meluncur dengan pegas. */
@Composable
fun PillSwitch(checked: Boolean, enabled: Boolean = true) {
    val track by animateColorAsState(if (checked) Kit.Green else Kit.Raised, label = "track")
    val x by animateDpAsState(if (checked) 20.dp else 0.dp, spring(dampingRatio = 0.7f, stiffness = 500f), label = "knob")
    Box(
        Modifier.size(51.dp, 31.dp).alpha(if (enabled) 1f else 0.4f).clip(CircleShape).background(track).padding(2.dp),
    ) {
        Box(Modifier.offset(x = x).size(27.dp).clip(CircleShape).background(Color.White))
    }
}

/** Baris sakelar: seluruh baris bisa diketuk. */
@Composable
fun ToggleRow(title: String, body: String?, checked: Boolean, enabled: Boolean = true, onChange: (Boolean) -> Unit) {
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .toggleable(value = checked, enabled = enabled, role = Role.Switch, onValueChange = onChange)
            .padding(horizontal = 16.dp, vertical = 12.dp)
            .alpha(if (enabled) 1f else 0.45f),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).padding(end = 14.dp)) {
            BasicText(title, style = Kit.title)
            if (body != null) BasicText(body, style = Kit.body, modifier = Modifier.padding(top = 2.dp))
        }
        PillSwitch(checked, enabled)
    }
}

/** Baris yang membuka pilihan: nilai sekarang di kanan, lalu panah. */
@Composable
fun NavRow(title: String, value: String, body: String? = null, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 54.dp).clickable(onClickLabel = title, onClick = onClick)
            .padding(start = 16.dp, end = 10.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            BasicText(title, style = Kit.title)
            if (body != null) BasicText(body, style = Kit.body, modifier = Modifier.padding(top = 2.dp))
        }
        BasicText(
            value, maxLines = 1, overflow = TextOverflow.Ellipsis, style = Kit.value,
            modifier = Modifier.widthIn(max = 170.dp).padding(start = 12.dp),
        )
        Icon(Icons.Filled.KeyboardArrowRight, null, tint = Kit.Line, modifier = Modifier.size(24.dp))
    }
}

/** Tombol pil: biru (utama) atau abu (biasa). */
@Composable
fun PillButton(
    text: String,
    modifier: Modifier = Modifier,
    primary: Boolean = false,
    color: Color = if (primary) Kit.Blue else Kit.Raised,
    textColor: Color = Color.White,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Box(
        modifier.heightIn(min = 44.dp).clip(CircleShape).background(color).alpha(if (enabled) 1f else 0.4f)
            .clickable(enabled = enabled, onClick = onClick).padding(horizontal = 18.dp),
        contentAlignment = Alignment.Center,
    ) {
        BasicText(text, maxLines = 1, style = TextStyle(textColor, 15.sp, FontWeight.SemiBold))
    }
}

/** Tombol teks berwarna (misalnya "Hapus", "Kembalikan bawaan"). */
@Composable
fun TextAction(text: String, color: Color = Kit.Blue, modifier: Modifier = Modifier, onClick: () -> Unit) {
    BasicText(
        text, style = TextStyle(color, 15.sp, FontWeight.Medium),
        modifier = modifier.clip(CircleShape).clickable(onClick = onClick).padding(horizontal = 12.dp, vertical = 10.dp),
    )
}

/** Pilihan dua atau tiga bagian, penanda meluncur seperti di iOS. */
@Composable
fun Segmented(options: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    BoxWithConstraints(modifier.fillMaxWidth().height(36.dp).clip(CircleShape).background(Kit.Raised).padding(3.dp)) {
        val segW = maxWidth / options.size
        val segH = maxHeight
        val x by animateDpAsState(segW * selected, spring(dampingRatio = 0.8f, stiffness = 500f), label = "seg")
        Box(Modifier.offset(x = x).width(segW).height(segH).clip(CircleShape).background(Color(0xFF636366)))
        Row(Modifier.fillMaxWidth()) {
            options.forEachIndexed { i, label ->
                Box(
                    Modifier.weight(1f).height(segH).clip(CircleShape).clickable { onSelect(i) },
                    contentAlignment = Alignment.Center,
                ) {
                    BasicText(
                        label,
                        style = TextStyle(Color.White, 14.sp, if (i == selected) FontWeight.SemiBold else FontWeight.Normal),
                    )
                }
            }
        }
    }
}

/** Slider ala seek bar panel musik: garis biru, bulatan putih; ketuk atau geser. */
@Composable
fun PanonSlider(value: Float, range: ClosedFloatingPointRange<Float>, label: String, onChange: (Float) -> Unit) {
    val span = range.endInclusive - range.start
    val frac = ((value - range.start) / span).coerceIn(0f, 1f)
    var dragging by remember { mutableStateOf(false) }
    val knob by animateFloatAsState(if (dragging) 1.15f else 1f, label = "knob")
    fun set(x: Float, w: Float, pad: Float) {
        val f = ((x - pad) / (w - 2 * pad)).coerceIn(0f, 1f)
        onChange(range.start + f * span)
    }
    Canvas(
        Modifier
            .fillMaxWidth()
            .height(32.dp)
            .semantics { contentDescription = label }
            .pointerInput(range) { detectTapGestures { o -> set(o.x, size.width.toFloat(), 12.dp.toPx()) } }
            .pointerInput(range) {
                detectHorizontalDragGestures(
                    onDragStart = { dragging = true },
                    onDragEnd = { dragging = false },
                    onDragCancel = { dragging = false },
                ) { change, _ ->
                    change.consume()
                    set(change.position.x, size.width.toFloat(), 12.dp.toPx())
                }
            },
    ) {
        val pad = 12.dp.toPx()
        val cy = size.height / 2
        val px = pad + (size.width - 2 * pad) * frac
        val t = 5.dp.toPx()
        drawLine(Kit.Raised, Offset(pad, cy), Offset(size.width - pad, cy), t, StrokeCap.Round)
        drawLine(Kit.Blue, Offset(pad, cy), Offset(px, cy), t, StrokeCap.Round)
        drawCircle(Color.Black.copy(alpha = 0.35f), 12.dp.toPx() * knob, Offset(px, cy + 1.dp.toPx()))
        drawCircle(Color.White, 11.dp.toPx() * knob, Offset(px, cy))
    }
}

/** Dialog gelap bersudut besar, seperti panel island. */
@Composable
fun PanonDialog(title: String, onDismiss: () -> Unit, footer: (@Composable () -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    Dialog(onDismissRequest = onDismiss) {
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(30.dp)).background(Kit.Card)
                .border(0.75.dp, Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.14f), Color.Transparent)), RoundedCornerShape(30.dp))
                .padding(vertical = 18.dp),
        ) {
            BasicText(
                title, style = TextStyle(Kit.Text, 19.sp, FontWeight.SemiBold),
                modifier = Modifier.padding(start = 22.dp, end = 22.dp, bottom = 8.dp),
            )
            content()
            Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 4.dp), horizontalArrangement = Arrangement.End) {
                footer?.invoke()
                TextAction("Tutup", onClick = onDismiss)
            }
        }
    }
}

/** Satu baris pilihan di dialog: centang biru di kanan untuk yang terpilih. */
@Composable
fun OptionRow(label: String, selected: Boolean, onClick: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 50.dp).clickable(onClick = onClick).padding(horizontal = 22.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        BasicText(
            label, style = TextStyle(Kit.Text, 16.sp, if (selected) FontWeight.SemiBold else FontWeight.Normal),
            modifier = Modifier.weight(1f),
        )
        if (selected) Icon(Icons.Filled.Check, null, tint = Kit.Blue, modifier = Modifier.size(22.dp))
    }
}

/** Titik status kecil + teks. */
@Composable
fun StatusDot(on: Boolean, onText: String, offText: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(if (on) Kit.Green else Kit.Orange))
        Spacer(Modifier.width(7.dp))
        BasicText(if (on) onText else offText, style = TextStyle(if (on) Kit.Green else Kit.Orange, 14.sp, FontWeight.Medium))
    }
}
