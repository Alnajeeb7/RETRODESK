package com.azeezaerodev.retrodesk

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.*
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.*

fun rnd(i: Int, k: Int): Float { val v = sin(i * 12.9898f + k * 78.233f) * 43758.547f; return v - floor(v) }

// ---------- Effects engine (stateless particles: position = f(time), no allocations per particle) ----------
val EFX = listOf("Cherry blossom", "Flower petals", "Autumn leaves", "Snowfall", "Rain", "Heavy rain", "Drifting clouds", "Fireflies",
    "Pollen", "Dust", "Fog", "Mist", "Smoke", "Light rays", "Lens flare", "Energy glow", "Water ripples")
const val ATM_BITS = (1 shl 6) or (1 shl 10) or (1 shl 11) or (1 shl 12) or (1 shl 13) or (1 shl 14) or (1 shl 15) or (1 shl 16)

fun DrawScope.parts(n: Int, t: Float, seed: Int, c: Color, sz: Float, fall: Float, sway: Float, kind: Int) {
    val w = size.width; val h = size.height
    for (i in 0 until n) {
        val id = i + seed * 1000; val sp = 0.6f + rnd(id, 2)
        var y = (rnd(id, 1) + t * fall * sp) % 1f; if (y < 0f) y += 1f
        val px = (rnd(id, 0) + sin(t * 0.5f * sp + rnd(id, 3) * 6.28f) * sway) * w; val py = y * h
        val s = sz * (0.5f + rnd(id, 4)); val o = Offset(px, py)
        when (kind) {
            0 -> drawCircle(c.copy(alpha = c.alpha * (0.4f + 0.6f * rnd(id, 5))), s, o)
            1 -> rotate(t * 40f * sp + rnd(id, 6) * 360f, o) { drawOval(c, Offset(px - s, py - s * 0.5f), Size(s * 2f, s)) }
            2 -> drawLine(c, o, Offset(px - s * 0.5f, py - s * 4f), sz * 0.3f)
            else -> {
                val a = 0.5f + 0.5f * sin(t * 2f * sp + rnd(id, 6) * 6.28f)
                drawCircle(c.copy(alpha = c.alpha * a * 0.35f), s * 3f, o); drawCircle(c.copy(alpha = c.alpha * a), s, o)
            }
        }
    }
}

fun DrawScope.blobs(n: Int, t: Float, seed: Int, c: Color, rf: Float, drift: Float, y0: Float, y1: Float) {
    val w = size.width; val h = size.height
    for (i in 0 until n) {
        val id = i + seed * 1000
        val cx = ((rnd(id, 0) + t * drift * (0.4f + rnd(id, 2))) % 1f) * w * 1.6f - w * 0.3f
        val cy = h * (y0 + (y1 - y0) * rnd(id, 1)) + h * 0.03f * sin(t * 0.3f + id)
        val r = h * rf * (0.6f + rnd(id, 4))
        drawCircle(Brush.radialGradient(listOf(c, Color.Transparent), Offset(cx, cy), r), r, Offset(cx, cy))
    }
}

@Composable
fun Fx(mask: Int, t: () -> Float, th: Th, s: Settings, atm: Boolean, modifier: Modifier) {
    val sel = if (atm) (mask and ATM_BITS) else (mask and ATM_BITS.inv())
    if (sel == 0) return
    val dm = s.g("dens", 1f) * floatArrayOf(0.5f, 1f, 1.5f)[s.g("aq", 1f).toInt().coerceIn(0, 2)]
    val sp = s.g("speed", 1f); val fogi = s.g("fogi", 0.8f)
    Canvas(modifier.fillMaxSize()) {
        val tt = t() * sp; val u = 1.dp.toPx(); val w = size.width; val h = size.height
        fun on(b: Int) = (sel and (1 shl b)) != 0
        fun n(x: Int) = max(1, (x * dm).toInt())
        if (!atm) {
            if (on(0)) parts(n(22), tt, 1, Color(0xFFFFB7C5), 7 * u, 0.05f, 0.03f, 1)
            if (on(1)) parts(n(16), tt, 2, Color(0xFFFFE08A), 6 * u, 0.04f, 0.04f, 1)
            if (on(2)) parts(n(18), tt, 3, Color(0xFFD9822B), 9 * u, 0.05f, 0.05f, 1)
            if (on(3)) parts(n(70), tt, 4, Color.White, 2.5f * u, 0.05f, 0.02f, 0)
            if (on(4)) parts(n(90), tt, 5, Color(0x99BFD8FF), 6 * u, 0.9f, 0f, 2)
            if (on(5)) parts(n(200), tt, 6, Color(0xAAAFC8FF), 7 * u, 1.4f, 0f, 2)
            if (on(7)) parts(n(26), tt, 7, Color(0xFFD7FF6A), 2.5f * u, -0.01f, 0.03f, 3)
            if (on(8)) parts(n(40), tt, 8, Color(0x88FFE9A0), 2f * u, -0.015f, 0.04f, 0)
            if (on(9)) parts(n(45), tt, 9, Color(0x66FFFFFF), 1.6f * u, -0.01f, 0.04f, 0)
        } else {
            if (on(6)) blobs(n(4), tt, 20, Color.White.copy(alpha = 0.10f), 0.45f, 0.01f, 0f, 0.5f)
            if (on(10)) blobs(n(5), tt, 21, th.ac.copy(alpha = 0.16f * fogi), 0.5f, 0.02f, 0.45f, 1f)
            if (on(11)) blobs(n(6), tt, 22, Color.White.copy(alpha = 0.07f * fogi), 0.35f, 0.015f, 0.6f, 1.05f)
            if (on(12)) blobs(n(5), tt, 23, Color(0xFF888888).copy(alpha = 0.12f * fogi), 0.3f, 0.03f, 0.7f, 1.1f)
            if (on(13)) for (i in 0 until 5) {
                val x0 = w * (0.15f + 0.17f * i) + sin(tt * 0.2f + i) * w * 0.03f
                val p = Path().apply { moveTo(x0 - u * 10, 0f); lineTo(x0 + u * 10, 0f); lineTo(x0 + w * 0.12f, h); lineTo(x0 - w * 0.06f, h); close() }
                drawPath(p, Brush.verticalGradient(listOf(th.ac.copy(alpha = 0.14f), Color.Transparent), 0f, h))
            }
            if (on(14)) {
                val fx = w * (0.5f + 0.35f * sin(tt * 0.1f)); val fy = h * 0.25f
                for (k in 0..4) drawCircle(Color.White.copy(alpha = 0.05f + 0.03f * k), u * (14 + k * 10), Offset(fx + (w * 0.5f - fx) * k * 0.5f, fy + (h * 0.6f - fy) * k * 0.5f))
                drawCircle(Brush.radialGradient(listOf(Color.White.copy(alpha = 0.3f), Color.Transparent), Offset(fx, fy), u * 70), u * 70, Offset(fx, fy))
            }
            if (on(15)) {
                val a = 0.18f + 0.07f * sin(tt * 0.8f); val c = Offset(w / 2, h / 2)
                drawCircle(Brush.radialGradient(listOf(th.ac.copy(alpha = a), Color.Transparent), c, h * 0.9f), h * 0.9f, c)
            }
            if (on(16)) for (i in 0 until 4) {
                val ph = (tt * 0.2f + i * 0.25f) % 1f
                drawCircle(th.fg.copy(alpha = (1f - ph) * 0.3f), ph * h * 0.3f, Offset(w * (0.2f + 0.2f * i), h * (0.7f + 0.05f * (i % 2))), style = Stroke(1.5f * u))
            }
        }
    }
}

// ---------- Backgrounds (original procedural art) ----------
val ANIMK = listOf(1, 2, 3, 4, 7, 8, 9)

private fun DrawScope.doom(th: Th, glow: Float) {
    val w = size.width; val h = size.height
    val gc = Offset(w / 2, h * 0.55f)
    drawCircle(Brush.radialGradient(listOf(th.ac.copy(alpha = 0.55f * glow), Color.Transparent), gc, h * 0.95f), h * 0.95f, gc)
    val cx = w / 2
    val body = Path().apply { moveTo(cx - h * 0.10f, h); lineTo(cx - h * 0.07f, h * 0.42f); quadraticBezierTo(cx, h * 0.30f, cx + h * 0.07f, h * 0.42f); lineTo(cx + h * 0.10f, h); close() }
    drawPath(body, Color.Black.copy(alpha = 0.92f))
    drawCircle(Color.Black, h * 0.045f, Offset(cx, h * 0.33f))
    for (i in -2..2) {
        val p = Path().apply { moveTo(cx + i * h * 0.02f - h * 0.01f, h * 0.30f); lineTo(cx + i * h * 0.022f, h * (0.24f - 0.01f * (2 - abs(i)))); lineTo(cx + i * h * 0.02f + h * 0.01f, h * 0.30f); close() }
        drawPath(p, Color.Black)
    }
    val arches = listOf(Triple(w * 0.5f, w * 0.20f, h * 0.04f), Triple(w * 0.14f, w * 0.10f, h * 0.2f), Triple(w * 0.86f, w * 0.10f, h * 0.2f))
    val p = Path().apply {
        fillType = PathFillType.EvenOdd; addRect(Rect(0f, 0f, w, h))
        arches.forEach { (ax, aw, top) ->
            val hy = top + aw * 1.1f
            moveTo(ax - aw, h); lineTo(ax - aw, hy); quadraticBezierTo(ax - aw, top + aw * 0.2f, ax, top)
            quadraticBezierTo(ax + aw, top + aw * 0.2f, ax + aw, hy); lineTo(ax + aw, h); close()
        }
    }
    drawPath(p, Color(0xF2010503))
    drawRect(Brush.verticalGradient(listOf(Color.Transparent, th.ac.copy(alpha = 0.25f * glow)), h * 0.6f, h), Offset(0f, h * 0.6f), Size(w, h * 0.4f))
}

private fun DrawScope.web(col: Color, u: Float) {
    val w = size.width
    for (i in 0..12) { val a = i * (PI.toFloat() / 2f) / 12f; drawLine(col, Offset.Zero, Offset(cos(a) * w * 0.6f, sin(a) * w * 0.6f), 1.2f * u) }
    for (r in 1..9) { val rr = w * 0.065f * r; drawArc(col, 0f, 90f, false, Offset(-rr, -rr), Size(rr * 2, rr * 2), style = Stroke(1.2f * u)) }
}
private fun DrawScope.hex(x: Float, y: Float, r: Float, col: Color, u: Float) {
    val p = Path()
    for (i in 0 until 6) { val a = (60f * i - 30f) * PI.toFloat() / 180f; val px = x + cos(a) * r; val py = y + sin(a) * r; if (i == 0) p.moveTo(px, py) else p.lineTo(px, py) }
    p.close(); drawPath(p, col, style = Stroke(1.2f * u))
}
private fun DrawScope.stars(t: Float, u: Float, n: Int) {
    for (i in 0 until n) {
        val a = 0.3f + 0.7f * (0.5f + 0.5f * sin(t * (0.5f + rnd(i, 2)) + i))
        drawCircle(Color.White.copy(alpha = a), u * (0.6f + 1.4f * rnd(i, 3)), Offset(rnd(i, 0) * size.width, rnd(i, 1) * size.height))
    }
}

fun DrawScope.drawBg(kind: Int, th: Th, t: Float, glow: Float) {
    val w = size.width; val h = size.height; val c = Offset(w / 2, h / 2); val u = 1.dp.toPx()
    drawRect(Brush.verticalGradient(listOf(th.bg, th.bg2)))
    when (kind) {
        1 -> scale(1.04f) { translate(sin(t * 0.15f) * w * 0.006f, cos(t * 0.12f) * h * 0.006f) { doom(th, glow) } }
        2 -> {
            listOf(0.12f, 0.2f, 0.3f, 0.42f).forEach { r -> drawCircle(th.ac.copy(alpha = 0.35f), h * r, c, style = Stroke(2 * u)) }
            for (i in 0 until 3) {
                val d = h * (0.4f + 0.2f * i)
                drawArc(th.ac.copy(alpha = 0.8f), t * (30f + i * 20f) * (if (i % 2 == 0) 1f else -1f), 70f, false, Offset(c.x - d / 2, c.y - d / 2), Size(d, d), style = Stroke(5 * u))
            }
            drawCircle(Brush.radialGradient(listOf(th.ac.copy(alpha = 0.5f * glow), Color.Transparent), c, h * 0.5f), h * 0.5f, c)
        }
        3 -> {
            for (k in 0 until 3) {
                val r = h * (0.18f + 0.12f * k)
                rotate(t * (12f + k * 8f) * (if (k % 2 == 0) 1f else -1f), c) {
                    drawCircle(th.ac.copy(alpha = 0.5f), r, c, style = Stroke(1.5f * u))
                    for (j in 0 until 12) {
                        val a = j * 30f * (PI.toFloat() / 180f)
                        drawLine(th.ac.copy(alpha = 0.6f), Offset(c.x + cos(a) * r, c.y + sin(a) * r), Offset(c.x + cos(a) * (r + 10 * u), c.y + sin(a) * (r + 10 * u)), 2f * u)
                    }
                }
            }
            rotate(t * 10f, c) { drawRect(th.ac.copy(alpha = 0.35f), Offset(c.x - h * 0.2f, c.y - h * 0.2f), Size(h * 0.4f, h * 0.4f), style = Stroke(1.5f * u)) }
        }
        4 -> {
            blobs(5, t, 31, Color(0xFF445577).copy(alpha = 0.35f), 0.5f, 0.02f, 0f, 0.4f)
            val k = (t / 6f).toInt(); val ph = t / 6f - k
            if (ph < 0.05f) {
                drawRect(Color.White.copy(alpha = 0.18f * (1f - ph / 0.05f)))
                val p = Path(); var x = w * (0.2f + 0.6f * rnd(k, 0)); var y = 0f; p.moveTo(x, y); var j = 0
                while (y < h * 0.7f) { x += (rnd(k, j + 1) - 0.5f) * w * 0.08f; y += h * 0.08f; p.lineTo(x, y); j++ }
                drawPath(p, Color.White, style = Stroke(2.5f * u))
            }
        }
        5 -> { val col = th.ac.copy(alpha = 0.28f); web(col, u); rotate(180f, c) { web(col, u) } }
        6 -> {
            val r = h * 0.07f; val col = th.ac.copy(alpha = 0.18f); val dx = r * 1.732f; var row = 0; var y = 0f
            while (y < h + r) { var x = if (row % 2 == 0) 0f else dx / 2; while (x < w + r) { hex(x, y, r, col, u); x += dx }; y += r * 1.5f; row++ }
        }
        7 -> {
            blobs(3, 0f, 41, Color(0xFFAA3FD8).copy(alpha = 0.35f), 0.6f, 0f, 0.1f, 0.9f)
            blobs(3, 0f, 42, Color(0xFF2F6BFF).copy(alpha = 0.3f), 0.6f, 0f, 0.1f, 0.9f)
            stars(t, u, 160)
        }
        8 -> {
            stars(t, u, 120)
            val pc = Offset(w * 0.75f, h * 0.95f)
            drawCircle(Brush.radialGradient(listOf(Color(0xFF5B7FD8), Color(0xFF0B1030)), pc, h * 0.5f), h * 0.5f, pc)
            drawOval(Color.White.copy(alpha = 0.25f), Offset(pc.x - h * 0.8f, pc.y - h * 0.12f), Size(h * 1.6f, h * 0.24f), style = Stroke(3 * u))
        }
        9 -> {
            val col = th.ac
            var x = 0f; while (x < w) { drawLine(col.copy(alpha = 0.07f), Offset(x, 0f), Offset(x, h), u); x += 60 * u }
            var y = 0f; while (y < h) { drawLine(col.copy(alpha = 0.07f), Offset(0f, y), Offset(w, y), u); y += 60 * u }
            val b = 40 * u; val m = 20 * u
            for ((ex, ey) in listOf(m to m, w - m to m, m to h - m, w - m to h - m)) {
                val dx = if (ex < w / 2) 1f else -1f; val dy = if (ey < h / 2) 1f else -1f
                drawLine(col.copy(alpha = 0.7f), Offset(ex, ey), Offset(ex + dx * b, ey), 2 * u)
                drawLine(col.copy(alpha = 0.7f), Offset(ex, ey), Offset(ex, ey + dy * b), 2 * u)
            }
            val sy = ((t * 0.08f) % 1f) * h
            drawRect(Brush.verticalGradient(listOf(Color.Transparent, col.copy(alpha = 0.25f), Color.Transparent), sy - 30 * u, sy + 30 * u), Offset(0f, sy - 30 * u), Size(w, 60 * u))
        }
    }
}

fun DrawScope.drawDeco(scan: Boolean) {
    val w = size.width; val h = size.height; val u = 1.dp.toPx()
    drawRect(Brush.radialGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.6f)), Offset(w / 2, h / 2), max(w, h) * 0.75f))
    if (scan) { var y = 0f; while (y < h) { drawRect(Color.Black.copy(alpha = 0.12f), Offset(0f, y), Size(w, 1.5f * u)); y += 4 * u } }
}

// ---------- Clock typography ----------
@Composable
fun Txt(x: String, fs: Float, col: Color, ff: FontFamily, w: FontWeight, glow: Color? = null, ls: Float = 0f) {
    Text(x, color = col, fontSize = (fs / LocalDensity.current.fontScale).sp, fontFamily = ff, fontWeight = w, letterSpacing = ls.sp, maxLines = 1, softWrap = false,
        style = TextStyle(shadow = if (glow != null) Shadow(color = glow, blurRadius = fs / 3f) else null))
}

val STYLES = listOf("Digital", "Flip", "Terminal", "Luxury", "HUD", "7-Segment", "Dot-matrix")
val KF = floatArrayOf(0.62f, 0.74f, 0.62f, 0.66f, 0.62f, 0.62f, 0.78f)
private val SEG = intArrayOf(63, 6, 91, 79, 102, 109, 125, 7, 127, 111)
private val DOT = arrayOf(
    intArrayOf(14, 17, 19, 21, 25, 17, 14), intArrayOf(4, 12, 4, 4, 4, 4, 14), intArrayOf(14, 17, 1, 2, 4, 8, 31),
    intArrayOf(31, 2, 4, 2, 1, 17, 14), intArrayOf(2, 6, 10, 18, 31, 2, 2), intArrayOf(31, 16, 30, 1, 1, 17, 14),
    intArrayOf(6, 8, 16, 30, 17, 17, 14), intArrayOf(31, 1, 2, 4, 8, 8, 8), intArrayOf(14, 17, 17, 14, 17, 17, 14), intArrayOf(14, 17, 17, 15, 1, 2, 12))

@Composable
fun SegChar(c: Char, fs: Float, col: Color) {
    if (c == ':') {
        Canvas(Modifier.size((fs * 0.18f).dp, (fs * 0.9f).dp)) {
            val r = size.width * 0.32f
            drawCircle(col, r, Offset(size.width / 2, size.height * 0.32f)); drawCircle(col, r, Offset(size.width / 2, size.height * 0.68f))
        }
        return
    }
    if (c !in '0'..'9') return
    val m = SEG[c - '0']
    Canvas(Modifier.size((fs * 0.5f).dp, (fs * 0.9f).dp)) {
        val w = size.width; val h = size.height; val t = w * 0.16f; val vh = h / 2 - t * 0.8f
        fun seg(bit: Int, x: Float, y: Float, sw: Float, sh: Float) =
            drawRoundRect(if ((m and bit) != 0) col else col.copy(alpha = 0.07f), Offset(x, y), Size(sw, sh), CornerRadius(t / 2))
        seg(1, t, 0f, w - 2 * t, t); seg(2, w - t, t * 0.7f, t, vh); seg(4, w - t, h / 2 + t * 0.1f, t, vh)
        seg(8, t, h - t, w - 2 * t, t); seg(16, 0f, h / 2 + t * 0.1f, t, vh); seg(32, 0f, t * 0.7f, t, vh); seg(64, t, h / 2 - t / 2, w - 2 * t, t)
    }
}

@Composable
fun DotChar(c: Char, fs: Float, col: Color) {
    val colon = c == ':'
    if (!colon && c !in '0'..'9') return
    val g = if (colon) intArrayOf(0, 0, 1, 0, 1, 0, 0) else DOT[c - '0']
    val cols = if (colon) 1 else 5; val cell = fs * 0.13f
    Canvas(Modifier.size((cell * cols).dp, (cell * 7f).dp)) {
        val cp = size.width / cols
        for (r in 0 until 7) for (q in 0 until cols) {
            val bit = if (colon) 1 else (1 shl (4 - q))
            drawCircle(if ((g[r] and bit) != 0) col else col.copy(alpha = 0.08f), cp * 0.4f, Offset(q * cp + cp / 2, r * cp + cp / 2))
        }
    }
}

@Composable
fun ClockView(txt: String, sec: Int, style: Int, fs: Float, th: Th, col: Color, ff: FontFamily, wt: FontWeight, sp: Float, blink: Boolean, ampm: String, glow: Color?) {
    Row(horizontalArrangement = Arrangement.spacedBy((fs * sp).dp), verticalAlignment = Alignment.CenterVertically) {
        if (style == 2) Txt("\$", fs * 0.8f, th.ac, ff, wt)
        if (style == 4) Txt("[", fs, th.ac, ff, FontWeight.Light)
        txt.forEach { c ->
            val a = if (c == ':' && blink && sec % 2 == 1) 0.2f else 1f
            Box(Modifier.alpha(a)) {
                when (style) {
                    1 -> if (c == ':') Txt(":", fs * 0.8f, th.ac, ff, wt, glow) else FlipDigit(c, fs, th, col, ff, wt, glow)
                    5 -> SegChar(c, fs, col)
                    6 -> DotChar(c, fs, col)
                    2 -> Txt(c.toString(), fs * 0.8f, th.ac, ff, wt, glow)
                    3 -> Txt(c.toString(), fs, col, ff, FontWeight.Light, glow, fs * 0.05f)
                    else -> Txt(c.toString(), fs, col, ff, wt, glow)
                }
            }
        }
        if (style == 4) Txt("]", fs, th.ac, ff, FontWeight.Light)
        if (ampm.isNotEmpty()) Txt(ampm, fs * 0.2f, col.copy(alpha = 0.8f), ff, wt)
    }
}

@Composable
private fun FlipFace(ch: Char, fs: Float, th: Th, col: Color, ff: FontFamily, wt: FontWeight, glow: Color?) {
    Box(Modifier.size((fs * 0.66f).dp, (fs * 1.2f).dp).background(th.ac.copy(alpha = 0.22f), RoundedCornerShape((fs * 0.1f).dp)), contentAlignment = Alignment.Center) {
        Txt(ch.toString(), fs, col, ff, wt, glow)
    }
}

@Composable
private fun FlipHalf(ch: Char, top: Boolean, fs: Float, th: Th, col: Color, ff: FontFamily, wt: FontWeight, glow: Color?, mod: Modifier = Modifier) {
    Box(mod.drawWithContent {
        clipRect(top = if (top) 0f else size.height / 2f, bottom = if (top) size.height / 2f else size.height) { this@drawWithContent.drawContent() }
    }) { FlipFace(ch, fs, th, col, ff, wt, glow) }
}

@Composable
fun FlipDigit(c: Char, fs: Float, th: Th, col: Color, ff: FontFamily, wt: FontWeight, glow: Color?) {
    var cur by remember { mutableStateOf(c) }
    var prev by remember { mutableStateOf(c) }
    val p = remember { Animatable(1f) }
    LaunchedEffect(c) { if (c != cur) { prev = cur; cur = c; p.snapTo(0f); p.animateTo(1f, tween(550)) } }
    val a = p.value; val anim = a < 1f
    Box {
        FlipHalf(cur, true, fs, th, col, ff, wt, glow)
        FlipHalf(if (anim) prev else cur, false, fs, th, col, ff, wt, glow)
        if (anim) {
            if (a < 0.5f) FlipHalf(prev, true, fs, th, col, ff, wt, glow, Modifier.graphicsLayer { rotationX = 180f * a; cameraDistance = 12f * density })
            else FlipHalf(cur, false, fs, th, col, ff, wt, glow, Modifier.graphicsLayer { rotationX = 180f * a - 180f; cameraDistance = 12f * density })
        }
        Box(Modifier.align(Alignment.Center).fillMaxWidth().height(2.dp).background(th.bg))
    }
}
