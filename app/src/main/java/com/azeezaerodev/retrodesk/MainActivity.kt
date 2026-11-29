package com.azeezaerodev.retrodesk

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.media.ToneGenerator
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.time.temporal.IsoFields

// ---------- Activity ----------
class MainActivity : ComponentActivity() {
    override fun onCreate(b: Bundle?) {
        super.onCreate(b)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) // cleared automatically on exit
        if (Build.VERSION.SDK_INT >= 28)
            window.attributes.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        hideBars()
        setContent { App(this) }
    }
    override fun onWindowFocusChanged(h: Boolean) { super.onWindowFocusChanged(h); if (h) hideBars() }
    private fun hideBars() {
        WindowInsetsControllerCompat(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }
    }
    fun setBright(v: Float) { val a = window.attributes; a.screenBrightness = v; window.attributes = a } // <0 = system
    @Suppress("DEPRECATION")
    fun alert() {
        try {
            val vb = getSystemService(Context.VIBRATOR_SERVICE) as Vibrator
            vb.vibrate(VibrationEffect.createOneShot(700, VibrationEffect.DEFAULT_AMPLITUDE))
            ToneGenerator(AudioManager.STREAM_ALARM, 80).startTone(ToneGenerator.TONE_CDMA_ABBR_ALERT, 1500)
        } catch (_: Exception) {}
    }
}

// ---------- Settings (local SharedPreferences, all values stored as floats) ----------
class Settings(c: Context) {
    private val p = c.getSharedPreferences("s", 0)
    private val m = mutableStateMapOf<String, Float>().also { mm -> p.all.forEach { (k, v) -> if (v is Float) mm[k] = v } }
    fun g(k: String, d: Float) = m[k] ?: d
    fun b(k: String, d: Boolean) = g(k, if (d) 1f else 0f) > 0f
    fun set(k: String, v: Float) { m[k] = v; p.edit().putFloat(k, v).apply() }
    fun set(k: String, v: Boolean) = set(k, if (v) 1f else 0f)
    fun dur(phase: Int) = g(arrayOf("pf", "ps", "pl")[phase], arrayOf(25f, 5f, 15f)[phase]).toInt()
}

// ---------- Theme engine: 26 palettes x 4 fonts x 3 effects = 312 presets ----------
class Pal(val n: String, val bg: Long, val fg: Long, val ac: Long)
val PALS = listOf(
    Pal("Retro Beige", 0xFF14110F, 0xFFE8D8B9, 0xFFC9A66B), Pal("Luxury Black", 0xFF0A0A0A, 0xFFF2EAD8, 0xFFB8985A),
    Pal("Champagne Gold", 0xFF1A1610, 0xFFF3E2B3, 0xFFD4AF37), Pal("Pure AMOLED", 0xFF000000, 0xFFFFFFFF, 0xFF888888),
    Pal("Midnight Blue", 0xFF0B1226, 0xFFCFE0FF, 0xFF5B8DEF), Pal("Dark Charcoal", 0xFF1E1E1E, 0xFFE0E0E0, 0xFF9E9E9E),
    Pal("Obsidian", 0xFF0D0D12, 0xFFD9D4E8, 0xFF7C6FB0), Pal("Dark Burgundy", 0xFF1F0A10, 0xFFF0D4D8, 0xFFB03A52),
    Pal("Dark Forest", 0xFF0C1A12, 0xFFD3E8D6, 0xFF4F9D69), Pal("Black and Gold", 0xFF000000, 0xFFFFD700, 0xFFB8860B),
    Pal("Carbon Black", 0xFF121314, 0xFFC8CCD0, 0xFF5F6B75), Pal("Ivory White", 0xFFFFFFF0, 0xFF2B2B2B, 0xFF8A7F5A),
    Pal("Warm White", 0xFFFAF3E8, 0xFF3A2F26, 0xFFA67C52), Pal("Cream", 0xFFF5ECD7, 0xFF4A3B2A, 0xFF9C6B3C),
    Pal("Sandstone", 0xFFE6D5B8, 0xFF3E3226, 0xFF8C6A3F), Pal("Light Grey", 0xFFE6E6E6, 0xFF222222, 0xFF666666),
    Pal("Pastel", 0xFFF6E6EE, 0xFF4B3A52, 0xFFB57BA6), Pal("Cyberpunk", 0xFF0D0221, 0xFFFF2A6D, 0xFF05D9E8),
    Pal("Neon Grid", 0xFF05060F, 0xFF00F5D4, 0xFFF15BB5), Pal("Digital Matrix", 0xFF000A00, 0xFF39FF14, 0xFF008F11),
    Pal("Retro Futurism", 0xFF1B0B30, 0xFFFFB347, 0xFFFF5F9E), Pal("Crimson Gold", 0xFF1A0505, 0xFFF5C542, 0xFFC1272D),
    Pal("Star Blue", 0xFF081230, 0xFFF2F2F2, 0xFFD0312D), Pal("Gamma Green", 0xFF0E1A0E, 0xFFB6F27A, 0xFF6B3FA0),
    Pal("Panther Violet", 0xFF0B0712, 0xFFC9B3F5, 0xFF7A4DD8), Pal("Scandinavian", 0xFFF2EFEA, 0xFF2F2F2F, 0xFF7D8B8F)
)
val FONTS = listOf("Mono" to FontFamily.Monospace, "Serif" to FontFamily.Serif, "Sans" to FontFamily.SansSerif, "Script" to FontFamily.Cursive)
val FX = listOf("Plain", "Glow", "Dim")
val COUNT = PALS.size * FONTS.size * FX.size
val STYLES = listOf("Digital", "Flip", "Terminal")

class Th(val name: String, val bg: Color, val fg: Color, val ac: Color, val ff: FontFamily, val fx: Int)
fun theme(i: Int): Th {
    val n = PALS.size; val p = PALS[i % n]; val f = FONTS[(i / n) % FONTS.size]; val x = (i / (n * FONTS.size)) % FX.size
    return Th("${p.n} / ${f.first} / ${FX[x]}", Color(p.bg), Color(p.fg), Color(p.ac), f.second, x)
}

// ---------- Timer engine (monotonic elapsedRealtime) ----------
fun mono() = SystemClock.elapsedRealtime()
class Watch {
    var run by mutableStateOf(false); var acc by mutableLongStateOf(0L); private var st = 0L
    val laps = mutableStateListOf<Long>()
    fun ms() = if (run) acc + mono() - st else acc
    fun toggle() { if (run) { acc += mono() - st; run = false } else { st = mono(); run = true } }
    fun reset() { run = false; acc = 0L; laps.clear() }
    fun lap() { if (run) laps.add(0, ms()) }
}
class Count {
    var total by mutableLongStateOf(300000L); var run by mutableStateOf(false); var left by mutableLongStateOf(300000L); private var end = 0L
    fun rem() = if (run) maxOf(0L, end - mono()) else left
    fun toggle() { if (run) { left = rem(); run = false } else if (left > 0) { end = mono() + left; run = true } }
    fun set(ms: Long) { run = false; total = ms; left = ms }
}
class Pomo { val c = Count().also { it.set(1500000L) }; var phase by mutableIntStateOf(0); var done by mutableIntStateOf(0)
    fun next(s: Settings) {
        c.run = false
        if (phase == 0) { done++; phase = if (done % 4 == 0) 2 else 1 } else phase = 0
        c.set(s.dur(phase) * 60000L); c.toggle()
    }
}
class Timers { val sw = Watch(); val cd = Count(); val pm = Pomo() }
val PNAMES = listOf("Focus", "Short break", "Long break")
fun fmt(ms: Long, frac: Boolean): String {
    val s = ms / 1000; val h = s / 3600; val m = s / 60 % 60; val x = s % 60
    val b = if (h > 0) "%d:%02d:%02d".format(h, m, x) else "%02d:%02d".format(m, x)
    return if (frac) b + ".%02d".format(ms / 10 % 100) else b
}

// ---------- Time source ----------
@Composable
fun rememberNow(sec: Boolean): State<ZonedDateTime> {
    val st = remember { mutableStateOf(ZonedDateTime.now()) }
    var kick by remember { mutableIntStateOf(0) }
    val ctx = LocalContext.current
    val lo = LocalLifecycleOwner.current
    DisposableEffect(Unit) {
        val r = object : BroadcastReceiver() { override fun onReceive(c: Context?, i: Intent?) { kick++ } }
        val f = IntentFilter().apply { addAction(Intent.ACTION_TIME_CHANGED); addAction(Intent.ACTION_TIMEZONE_CHANGED) }
        ContextCompat.registerReceiver(ctx, r, f, ContextCompat.RECEIVER_NOT_EXPORTED)
        onDispose { ctx.unregisterReceiver(r) }
    }
    LaunchedEffect(sec, kick) {
        lo.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            val period = if (sec) 1000L else 60000L
            while (true) {
                st.value = ZonedDateTime.now()
                delay(period - System.currentTimeMillis() % period + 2) // align to boundary, no drift
            }
        }
    }
    return st
}

// ---------- UI ----------
@Composable
fun Txt(x: String, fs: Float, t: Th, col: Color = t.fg, w: FontWeight = FontWeight.Bold) {
    Text(x, color = if (t.fx == 2) col.copy(alpha = .75f) else col, fontSize = fs.sp, fontFamily = t.ff, fontWeight = w,
        maxLines = 1, softWrap = false,
        style = TextStyle(shadow = if (t.fx == 1) Shadow(color = t.ac, blurRadius = fs / 3f) else null))
}

@Composable
fun App(act: MainActivity) {
    val s = remember { Settings(act) }
    val tm = remember { Timers() }
    var panel by remember { mutableStateOf(false) }
    var tick by remember { mutableIntStateOf(0) }
    val t = theme(s.g("theme", 0f).toInt().coerceIn(0, COUNT - 1))
    val sec = s.b("sec", false)
    val now by rememberNow(sec)
    LaunchedEffect(Unit) { act.setBright(s.g("bright", -1f)) }
    BackHandler { panel = !panel }

    val running = tm.sw.run || tm.cd.run || tm.pm.c.run
    LaunchedEffect(running) {
        while (running) {
            if (tm.cd.run && tm.cd.rem() == 0L) { tm.cd.run = false; tm.cd.left = 0L; act.alert() }
            if (tm.pm.c.run && tm.pm.c.rem() == 0L) { tm.pm.next(s); act.alert() }
            tick++
            delay(if (panel) 50L else 500L)
        }
    }

    MaterialTheme(colorScheme = darkColorScheme()) {
        Box(Modifier.fillMaxSize().background(t.bg).pointerInput(Unit) {
            detectTapGestures(onDoubleTap = { panel = true }, onLongPress = { panel = true }, onTap = { if (panel) panel = false })
        }) {
            val extra = run {
                tick.let { }
                listOfNotNull(
                    if (tm.sw.run) "Stopwatch " + fmt(tm.sw.ms(), false) else null,
                    if (tm.cd.run) "Timer " + fmt(tm.cd.rem(), false) else null,
                    if (tm.pm.c.run) PNAMES[tm.pm.phase] + " " + fmt(tm.pm.c.rem(), false) else null
                ).joinToString("    ")
            }
            Face(s, t, now, extra)
            if (panel) Panel(s, act, tm, t, tick) { panel = false }
        }
    }
}

@Composable
fun Face(s: Settings, t: Th, now: ZonedDateTime, extra: String) {
    val h24 = s.b("h24", true); val sec = s.b("sec", false); val style = s.g("style", 0f).toInt()
    val txt = now.format(DateTimeFormatter.ofPattern((if (h24) "HH:mm" else "h:mm") + (if (sec) ":ss" else "")))
    val anim = s.b("anim", true)
    val a = if (anim) rememberInfiniteTransition(label = "breathe").animateFloat(0.86f, 1f,
        infiniteRepeatable(tween(5000), RepeatMode.Reverse), label = "a").value else 1f
    BoxWithConstraints(Modifier.fillMaxSize().padding(24.dp).alpha(a * s.g("op", 1f)), contentAlignment = Alignment.Center) {
        val k = if (style == 1) 0.85f else 0.62f
        val chars = txt.length + if (style == 2) 2 else 0
        val fs = minOf(maxWidth.value / (chars * k), maxHeight.value * 0.5f) * s.g("scale", 0.9f)
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            when (style) {
                1 -> Row(horizontalArrangement = Arrangement.spacedBy((fs * .05f).dp), verticalAlignment = Alignment.CenterVertically) {
                    txt.forEach { c ->
                        if (c == ':') Txt(":", fs * .8f, t, t.ac)
                        else Box(Modifier.background(t.ac.copy(alpha = .16f), RoundedCornerShape((fs * .1f).dp)).padding(horizontal = (fs * .08f).dp),
                            contentAlignment = Alignment.Center) {
                            Txt(c.toString(), fs, t)
                            Box(Modifier.fillMaxWidth().height(2.dp).background(t.bg))
                        }
                    }
                }
                2 -> Txt("\$ $txt", fs * .8f, t, t.ac)
                else -> Txt(txt, fs, t)
            }
            if (s.b("date", true)) {
                val ap = if (h24) "" else now.format(DateTimeFormatter.ofPattern("a")) + "  "
                val wk = now.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR)
                Spacer(Modifier.height((fs * .08f).dp))
                Txt(ap + now.format(DateTimeFormatter.ofPattern("EEEE, d MMMM yyyy")) + "   W$wk · D${now.dayOfYear}",
                    maxOf(12f, fs * .13f), t, t.ac, FontWeight.Normal)
            }
            if (extra.isNotEmpty()) { Spacer(Modifier.height(8.dp)); Txt(extra, maxOf(12f, fs * .11f), t, t.fg, FontWeight.Normal) }
        }
    }
}

@Composable fun Sw(l: String, v: Boolean, f: (Boolean) -> Unit) =
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) { Text(l); Switch(v, f) }
@Composable fun Step(l: String, v: Int, f: (Int) -> Unit) =
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) {
        Text("$l: $v min")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton({ f(maxOf(1, v - 1)) }) { Text("-") }; OutlinedButton({ f(v + 1) }) { Text("+") }
        }
    }
@Composable fun Btn(l: String, m: Modifier = Modifier, f: () -> Unit) =
    Button(f, m, contentPadding = PaddingValues(horizontal = 8.dp)) { Text(l, maxLines = 1) }

@Composable
fun Panel(s: Settings, act: MainActivity, tm: Timers, t: Th, tick: Int, close: () -> Unit) {
    var tab by remember { mutableIntStateOf(0) }
    var confirm by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.CenterEnd) {
        Surface(Modifier.width(420.dp).fillMaxHeight().pointerInput(Unit) { detectTapGestures { } },
            color = Color(0xF2111111), contentColor = Color.White) {
            Column(Modifier.padding(16.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row { listOf("Look", "Display", "Timer", "Exit").forEachIndexed { i, n ->
                    TextButton({ tab = i }) { Text(n, fontWeight = if (tab == i) FontWeight.Bold else FontWeight.Normal) } } }
                when (tab) {
                    0 -> {
                        val i = s.g("theme", 0f).toInt()
                        Text("${t.name}  (${i + 1}/$COUNT)")
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(-10, -1, 1, 10).forEach { d ->
                                Btn((if (d > 0) "+" else "") + d, Modifier.weight(1f)) { s.set("theme", (((i + d) % COUNT + COUNT) % COUNT).toFloat()) }
                            }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            STYLES.forEachIndexed { k, n -> FilterChip(s.g("style", 0f).toInt() == k, { s.set("style", k.toFloat()) }, { Text(n) }) }
                        }
                        Text("Clock size"); Slider(s.g("scale", 0.9f), { s.set("scale", it) }, valueRange = 0.4f..1f)
                        Sw("24-hour", s.b("h24", true)) { s.set("h24", it) }
                        Sw("Seconds", s.b("sec", false)) { s.set("sec", it) }
                        Sw("Date line", s.b("date", true)) { s.set("date", it) }
                        Sw("Ambient animation", s.b("anim", true)) { s.set("anim", it) }
                    }
                    1 -> {
                        val auto = s.g("bright", -1f) < 0
                        Sw("System brightness", auto) { v -> val b = if (v) -1f else 0.5f; s.set("bright", b); act.setBright(b) }
                        if (!auto) Slider(s.g("bright", 0.5f), { s.set("bright", it); act.setBright(it) }, valueRange = 0.02f..1f)
                        Text("Clock opacity (dimming)"); Slider(s.g("op", 1f), { s.set("op", it) }, valueRange = 0.15f..1f)
                    }
                    2 -> {
                        tick.let { }
                        val w = tm.sw; val c = tm.cd; val p = tm.pm
                        Text("Stopwatch  " + fmt(w.ms(), true), style = MaterialTheme.typography.titleMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Btn(if (w.run) "Pause" else if (w.acc > 0) "Resume" else "Start", Modifier.weight(1f)) { w.toggle() }
                            Btn("Lap", Modifier.weight(1f)) { w.lap() }; Btn("Reset", Modifier.weight(1f)) { w.reset() }
                        }
                        w.laps.take(5).forEachIndexed { i, l -> Text("Lap ${w.laps.size - i}: " + fmt(l, true)) }
                        HorizontalDivider()
                        Text("Countdown  " + fmt(c.rem(), false), style = MaterialTheme.typography.titleMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(1, 5, 10, 25).forEach { m -> Btn("${m}m", Modifier.weight(1f)) { c.set(m * 60000L) } }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Btn("-1m", Modifier.weight(1f)) { c.set(maxOf(60000L, c.total - 60000L)) }
                            Btn("+1m", Modifier.weight(1f)) { c.set(c.total + 60000L) }
                            Btn(if (c.run) "Pause" else "Start", Modifier.weight(1f)) { c.toggle() }
                            Btn("Reset", Modifier.weight(1f)) { c.set(c.total) }
                        }
                        HorizontalDivider()
                        Text("Pomodoro  ${PNAMES[p.phase]} " + fmt(p.c.rem(), false) + "  (done ${p.done})", style = MaterialTheme.typography.titleMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Btn(if (p.c.run) "Pause" else "Start", Modifier.weight(1f)) { p.c.toggle() }
                            Btn("Reset", Modifier.weight(1f)) { p.phase = 0; p.done = 0; p.c.set(s.dur(0) * 60000L) }
                        }
                        Step("Focus", s.dur(0)) { s.set("pf", it.toFloat()) }
                        Step("Short break", s.dur(1)) { s.set("ps", it.toFloat()) }
                        Step("Long break", s.dur(2)) { s.set("pl", it.toFloat()) }
                        Text("Durations apply on next phase/reset.", style = MaterialTheme.typography.bodySmall)
                    }
                    else -> Btn("Exit RetroDesk", Modifier.fillMaxWidth()) { confirm = true }
                }
                TextButton(close) { Text("Close") }
            }
        }
    }
    if (confirm) AlertDialog(onDismissRequest = { confirm = false },
        title = { Text("Exit RetroDesk?") }, text = { Text("The clock and any running timers will stop.") },
        confirmButton = { TextButton({ act.finish() }) { Text("Exit") } },
        dismissButton = { TextButton({ confirm = false }) { Text("Cancel") } })
}
