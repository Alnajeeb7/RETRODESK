package com.azeezaerodev.retrodesk

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.AudioManager
import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import kotlin.math.abs
import kotlin.math.max

class MainActivity : ComponentActivity() {
    val settings by lazy { Settings(applicationContext) }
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
    override fun onPause() { super.onPause(); settings.flush() }

    // ---- Tick sounds: wait 2 s -> play tick_start once -> loop tick_loop until app closes ----
    private var sPlayer: MediaPlayer? = null
    private var lPlayer: MediaPlayer? = null
    private var phase = 0 // 0 waiting, 1 start sound, 2 looping
    private val hnd = Handler(Looper.getMainLooper())
    private val begin = Runnable { phase = 1; sPlayer?.start() ?: run { phase = 2; lPlayer?.start() } }
    override fun onStart() {
        super.onStart()
        if (sPlayer == null) {
            val lid = resources.getIdentifier("tick_loop", "raw", packageName)
            val sid = resources.getIdentifier("tick_start", "raw", packageName)
            lPlayer = if (lid != 0) MediaPlayer.create(this, lid)?.apply { isLooping = true } else null
            sPlayer = if (sid != 0) MediaPlayer.create(this, sid)?.apply { setOnCompletionListener { phase = 2; lPlayer?.start() } } else null
        }
        when (phase) { 0 -> hnd.postDelayed(begin, 2000); 1 -> sPlayer?.start(); else -> lPlayer?.start() }
    }
    override fun onStop() {
        super.onStop()
        hnd.removeCallbacks(begin)
        try { sPlayer?.pause(); lPlayer?.pause() } catch (_: Exception) {}
    }
    override fun onDestroy() {
        super.onDestroy()
        hnd.removeCallbacks(begin)
        sPlayer?.release(); lPlayer?.release(); sPlayer = null; lPlayer = null
    }
    private fun hideBars() {
        WindowInsetsControllerCompat(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.systemBars())
        }
    }
    fun setBright(v: Float) { val a = window.attributes; a.screenBrightness = v; window.attributes = a } // <0 = system
}

// ---------- Settings (local SharedPreferences; floats + 2 strings) ----------
fun dv(k: String): Float = when (k[1]) {
    'x' -> 0f
    'y' -> when (k[0]) { 'c' -> -0.03f; 'y' -> 0.19f; 'd' -> 0.29f; else -> -0.26f }
    's' -> 1f; 'r' -> 0f; else -> 1f
}
val TK = listOf('c', 'd', 'y', 'h').flatMap { e -> listOf('x', 'y', 's', 'r', 'o').map { "$e$it" } }

class Settings(c: Context) {
    private val p = c.getSharedPreferences("s2", 0)
    private val m = mutableStateMapOf<String, Float>().also { mm -> p.all.forEach { (k, v) -> if (v is Float) mm[k] = v } }
    var head by mutableStateOf(p.getString("head", "DOOMSDAY IS COMING") ?: "")
    var cfmt by mutableStateOf(p.getString("cfmt", "") ?: "")
    fun g(k: String, d: Float) = m[k] ?: d
    fun b(k: String, d: Boolean) = g(k, if (d) 1f else 0f) > 0f
    fun set(k: String, v: Float) { m[k] = v }
    fun set(k: String, v: Boolean) = set(k, if (v) 1f else 0f)
    fun flush() { val e = p.edit(); m.forEach { (k, v) -> e.putFloat(k, v) }; e.putString("head", head); e.putString("cfmt", cfmt); e.apply() }
    fun mask() = g("fxm", THEMES[0].fx.toFloat()).toInt()

    private val ub = ArrayList<Map<String, Float>>(); private val rb = ArrayList<Map<String, Float>>()
    private fun snap() = TK.associateWith { g(it, dv(it)) }
    private fun restore(mp: Map<String, Float>) = mp.forEach { (k, v) -> set(k, v) }
    fun pushUndo() { ub.add(snap()); if (ub.size > 50) ub.removeAt(0); rb.clear() }
    fun undo() { if (ub.isEmpty()) return; rb.add(snap()); restore(ub.removeAt(ub.lastIndex)) }
    fun redo() { if (rb.isEmpty()) return; ub.add(snap()); restore(rb.removeAt(rb.lastIndex)) }
    fun resetEl(k: Char) { listOf('x', 'y', 's', 'r', 'o').forEach { set("$k$it", dv("$k$it")) } }

    fun saveProfile(i: Int) {
        val o = JSONObject(); m.forEach { (k, v) -> o.put(k, v.toDouble()) }; o.put("_head", head); o.put("_cfmt", cfmt)
        p.edit().putString("prof$i", o.toString()).apply()
    }
    fun loadProfile(i: Int): Boolean {
        val str = p.getString("prof$i", null) ?: return false
        return try {
            val o = JSONObject(str)
            o.keys().forEach { k ->
                when (k) {
                    "_head" -> head = o.getString(k).take(60)
                    "_cfmt" -> cfmt = o.getString(k).take(40)
                    else -> if (k.length <= 20) set(k, o.getDouble(k).toFloat())
                }
            }
            true
        } catch (e: Exception) { false }
    }
    fun resetAll() {
        val e = p.edit(); m.keys.toList().forEach { e.remove(it) }; e.apply()
        m.clear(); head = "DOOMSDAY IS COMING"; cfmt = ""; ub.clear(); rb.clear()
    }
}

// ---------- Themes ----------
class Th(val name: String, val bg: Color, val bg2: Color, val fg: Color, val ac: Color, val kind: Int, val fx: Int, val head: String)
fun bit(vararg b: Int) = b.fold(0) { a, x -> a or (1 shl x) }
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
    Pal("Pastel", 0xFFF6E6EE, 0xFF4B3A52, 0xFFB57BA6), Pal("Scandinavian", 0xFFF2EFEA, 0xFF2F2F2F, 0xFF7D8B8F)
)
val THEMES: List<Th> = listOf(
    Th("Doomsday - The Final Hour", Color(0xFF020A06), Color(0xFF05140D), Color.White, Color(0xFF2EE58A), 1, bit(9, 10, 13, 15), "DOOMSDAY IS COMING"),
    Th("Doomsday - Emerald Apocalypse", Color(0xFF010802), Color(0xFF0A1F06), Color.White, Color(0xFF7CFF4F), 1, bit(7, 10, 12), "THE END APPROACHES"),
    Th("Command Centre", Color(0xFF06101A), Color(0xFF0A1B2B), Color.White, Color(0xFF4FC3F7), 9, bit(9), "ASSEMBLE"),
    Th("Arc Reactor", Color(0xFF050B12), Color(0xFF0A1622), Color.White, Color(0xFF38D9FF), 2, bit(15), ""),
    Th("Mystic Dimensions", Color(0xFF140A05), Color(0xFF241006), Color(0xFFFFF1DC), Color(0xFFFFA630), 3, bit(7, 8), ""),
    Th("Storm and Lightning", Color(0xFF070B16), Color(0xFF111A30), Color.White, Color(0xFF9CC9FF), 4, bit(5, 6), ""),
    Th("Web Atmosphere", Color(0xFF0A0A14), Color(0xFF14142A), Color.White, Color(0xFFE23B3B), 5, bit(9), ""),
    Th("Vibranium", Color(0xFF0B0714), Color(0xFF160D26), Color.White, Color(0xFFB07CFF), 6, bit(7), ""),
    Th("Cosmic Multiverse", Color(0xFF0A0420), Color(0xFF1A0838), Color.White, Color(0xFFD58CFF), 7, bit(14), ""),
    Th("Intergalactic Space", Color(0xFF000208), Color(0xFF030A1E), Color.White, Color(0xFF8FB8FF), 8, bit(9), ""),
    Th("Superhero HUD", Color(0xFF030A0C), Color(0xFF06161A), Color.White, Color(0xFF00F5D4), 9, 0, "SYSTEM ONLINE"),
    Th("Sakura Evening", Color(0xFF2A1220), Color(0xFF51243C), Color(0xFFFFEEF3), Color(0xFFFFB7C5), 0, bit(0, 11), ""),
    Th("Autumn Forest", Color(0xFF1E1208), Color(0xFF3A1E0C), Color(0xFFFFEFD5), Color(0xFFE0802B), 0, bit(2, 10), ""),
    Th("Winter Night", Color(0xFF050A18), Color(0xFF14223F), Color.White, Color(0xFFBFD8FF), 0, bit(3, 11), ""),
    Th("Rainy Night", Color(0xFF070B12), Color(0xFF111B2A), Color(0xFFE6F0FF), Color(0xFF6FA8DC), 0, bit(4, 11, 6), ""),
    Th("Firefly Meadow", Color(0xFF050E08), Color(0xFF0E2415), Color(0xFFEFFFD9), Color(0xFFD7FF6A), 0, bit(7, 10, 8), ""),
    Th("Ocean Depths", Color(0xFF021420), Color(0xFF03304A), Color(0xFFE0F7FF), Color(0xFF2EC4F0), 0, bit(16, 9, 10), "")
) + PALS.map { Th(it.n, Color(it.bg), Color(it.bg), Color(it.fg), Color(it.ac), 0, 0, "") }
val FONTS = listOf("Mono" to FontFamily.Monospace, "Serif" to FontFamily.Serif, "Sans" to FontFamily.SansSerif, "Script" to FontFamily.Cursive)
val WTS = listOf(FontWeight.Light, FontWeight.Normal, FontWeight.Bold)
val SW: List<Color?> = listOf(null, Color.White, Color(0xFFE8D8B9), Color(0xFFD4AF37), Color(0xFF4CD08A), Color(0xFFFF5A5A), Color(0xFF5AE1FF))
fun applyTheme(s: Settings, i: Int) { val t = THEMES[i]; s.set("theme", i.toFloat()); s.set("fxm", t.fx.toFloat()); s.head = t.head }

// ---------- Wallpaper import (validated, downscaled, stored privately) ----------
fun loadBg(c: Context): ImageBitmap? = try {
    val f = File(c.filesDir, "bg.jpg"); if (f.exists()) BitmapFactory.decodeFile(f.path)?.asImageBitmap() else null
} catch (e: Exception) { null }
fun importBg(c: Context, u: Uri): ImageBitmap? = try {
    val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    c.contentResolver.openInputStream(u)?.use { BitmapFactory.decodeStream(it, null, o) }
    if (o.outWidth <= 0 || o.outHeight <= 0 || o.outWidth.toLong() * o.outHeight > 80_000_000L) null
    else {
        var ss = 1; while (max(o.outWidth, o.outHeight) / ss > 1920) ss *= 2
        val o2 = BitmapFactory.Options().apply { inSampleSize = ss }
        val bm = c.contentResolver.openInputStream(u)?.use { BitmapFactory.decodeStream(it, null, o2) }
        if (bm == null) null else {
            File(c.filesDir, "bg.jpg").outputStream().use { bm.compress(Bitmap.CompressFormat.JPEG, 90, it) }
            bm.asImageBitmap()
        }
    }
} catch (e: Exception) { null }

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
            while (true) { st.value = ZonedDateTime.now(); delay(period - System.currentTimeMillis() % period + 2) }
        }
    }
    return st
}

// ---------- Canvas element wrapper (position/scale/rotation/opacity from settings, % of screen) ----------
@Composable
fun El(s: Settings, k: Char, vis: Boolean, hl: Boolean, content: @Composable () -> Unit) {
    if (!vis) return
    Box(Modifier.fillMaxSize().graphicsLayer {
        translationX = s.g("${k}x", dv("${k}x")) * size.width; translationY = s.g("${k}y", dv("${k}y")) * size.height
        val sc = s.g("${k}s", 1f); scaleX = sc; scaleY = sc; rotationZ = s.g("${k}r", 0f); alpha = s.g("${k}o", 1f)
    }, contentAlignment = Alignment.Center) {
        Box(if (hl) Modifier.border(2.dp, Color(0xFF5AE1FF)).padding(4.dp) else Modifier) { content() }
    }
}

@Composable
fun App(act: MainActivity) {
    val s = act.settings
    val scope = rememberCoroutineScope()
    val lo = LocalLifecycleOwner.current
    var panel by remember { mutableStateOf(false) }
    var ptab by remember { mutableIntStateOf(0) }
    var edit by remember { mutableStateOf(false) }
    var sel by remember { mutableStateOf('c') }
    var gear by remember { mutableStateOf(false) }
    var snapOn by remember { mutableStateOf(true) }
    var lastT by remember { mutableLongStateOf(0L) }
    var rawX by remember { mutableFloatStateOf(0f) }
    var rawY by remember { mutableFloatStateOf(0f) }
    var rawR by remember { mutableFloatStateOf(0f) }
    var tsec by remember { mutableFloatStateOf(0f) }
    var img by remember { mutableStateOf<ImageBitmap?>(null) }
    val th = THEMES[s.g("theme", 0f).toInt().coerceIn(0, THEMES.size - 1)]
    val mask = s.mask()
    val h24 = s.b("h24", true); val sec = s.b("sec", false); val blink = s.b("sepa", false)
    val now by rememberNow(sec || blink)

    LaunchedEffect(Unit) { act.setBright(s.g("bright", -1f)); img = withContext(Dispatchers.IO) { loadBg(act) } }
    LaunchedEffect(gear) { if (gear) { delay(3000); gear = false } }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri ->
        if (uri != null) scope.launch { val r = withContext(Dispatchers.IO) { importBg(act, uri) }; if (r != null) img = r }
    }
    BackHandler { when { edit -> { edit = false; s.flush() }; panel -> { panel = false; s.flush() }; else -> { ptab = 0; panel = true } } }

    val animOn = s.b("anim", true) && (mask != 0 || th.kind in ANIMK)
    val aq = s.g("aq", 1f).toInt().coerceIn(0, 2)
    LaunchedEffect(animOn, aq) {
        if (animOn) lo.lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            val t0 = System.nanoTime(); val iv = longArrayOf(66L, 33L, 16L)[aq]
            while (true) { tsec = ((System.nanoTime() - t0) / 1e9).toFloat(); delay(iv) }
        }
    }
    val ent = remember { Animatable(if (s.b("entr", true)) 0f else 1f) }
    LaunchedEffect(Unit) { ent.animateTo(1f, tween(1800)) }

    MaterialTheme(colorScheme = darkColorScheme()) {
        Box(Modifier.fillMaxSize().background(Color.Black).pointerInput(edit) {
            if (edit) {
                detectTransformGestures { _, pan, zoom, rot ->
                    val k = sel
                    if (!s.b("lk_$k", false)) {
                        val nw = SystemClock.uptimeMillis()
                        if (nw - lastT > 500L) { s.pushUndo(); rawX = s.g("${k}x", dv("${k}x")); rawY = s.g("${k}y", dv("${k}y")); rawR = s.g("${k}r", 0f) }
                        lastT = nw
                        rawX = (rawX + pan.x / size.width).coerceIn(-0.48f, 0.48f); rawY = (rawY + pan.y / size.height).coerceIn(-0.48f, 0.48f); rawR += rot
                        var x = rawX; var y = rawY; var r = rawR
                        if (snapOn) { if (abs(x) < 0.012f) x = 0f; if (abs(y) < 0.012f) y = 0f; if (abs(r) < 2.5f) r = 0f }
                        s.set("${k}x", x); s.set("${k}y", y); s.set("${k}r", r)
                        s.set("${k}s", (s.g("${k}s", 1f) * zoom).coerceIn(0.2f, 4f))
                    }
                }
            } else {
                detectTapGestures(
                    onDoubleTap = { if (s.b("gdt", true)) { ptab = 0; panel = true } },
                    onLongPress = { if (s.b("glp", true)) { ptab = 4; panel = true } },
                    onTap = { if (panel) { panel = false; s.flush() } else if (s.b("gst", true)) gear = true })
            }
        }) {
            val lay = { k: String -> s.g("a_$k", 1f) }
            val glow = s.g("glow", 0.8f)
            if (s.b("v_bg", true)) Canvas(Modifier.fillMaxSize().alpha(lay("bg"))) {
                drawBg(th.kind, th, if (th.kind in ANIMK) tsec * s.g("speed", 1f) else 0f, glow)
            }
            val im = img
            if (im != null && s.b("v_img", true)) {
                val bl = s.g("blur", 0f)
                Image(im, null, (if (bl > 0.5f) Modifier.blur(bl.dp) else Modifier).fillMaxSize().alpha(lay("img")), contentScale = ContentScale.Crop)
            }
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = s.g("dark", 0.1f))))
            if (s.b("v_light", true)) Canvas(Modifier.fillMaxSize().alpha(lay("light"))) {
                val c = Offset(size.width / 2, size.height * 0.5f)
                drawCircle(Brush.radialGradient(listOf(th.ac.copy(alpha = 0.25f * glow), Color.Transparent), c, size.height), size.height, c)
            }
            if (s.b("v_part", true)) Fx(mask, { tsec }, th, s, false, Modifier.alpha(lay("part")))
            if (s.b("v_atm", true)) Fx(mask, { tsec }, th, s, true, Modifier.alpha(lay("atm")))
            if (s.b("v_deco", true)) Canvas(Modifier.fillMaxSize().alpha(lay("deco"))) { drawDeco(s.b("scan", false)) }

            // ----- text content -----
            val style = s.g("style", 0f).toInt().coerceIn(0, 6)
            val txt = now.format(DateTimeFormatter.ofPattern((if (h24) "HH:mm" else "h:mm") + (if (sec) ":ss" else "")))
            val ampm = if (!h24 && s.b("ampm", true)) now.format(DateTimeFormatter.ofPattern("a")) else ""
            val pats = listOf("dd/MM/yyyy", "MM/dd/yyyy", "dd MMM yyyy", "MMM dd, yyyy", "d MMMM yyyy")
            val dfi = s.g("dfmt", 2f).toInt().coerceIn(0, 4)
            val fm = remember(dfi, s.cfmt) {
                try { DateTimeFormatter.ofPattern(if (s.cfmt.isNotBlank()) s.cfmt else pats[dfi]) } catch (e: Exception) { DateTimeFormatter.ofPattern(pats[dfi]) }
            }
            val dateStr = try { now.format(fm) } catch (e: Exception) { "" }
            val dayRaw = now.format(DateTimeFormatter.ofPattern(if (s.g("dayfmt", 0f) > 0f) "EEE" else "EEEE"))
            val dayStr = if (s.b("caps", true)) dayRaw.uppercase() else dayRaw
            val cff = FONTS[s.g("cf", 0f).toInt().coerceIn(0, 3)].second
            val dff = FONTS[s.g("df", 2f).toInt().coerceIn(0, 3)].second
            val wt = WTS[s.g("wt", 2f).toInt().coerceIn(0, 2)]
            val ccol = SW[s.g("ccol", 0f).toInt().coerceIn(0, SW.size - 1)] ?: th.fg
            val dcol = SW[s.g("dcol", 0f).toInt().coerceIn(0, SW.size - 1)] ?: th.fg.copy(alpha = 0.9f)
            val hcol = SW[s.g("hcol", 0f).toInt().coerceIn(0, SW.size - 1)] ?: th.fg
            val gl = if (s.b("gtx", true)) th.ac else null

            Box(Modifier.fillMaxSize().graphicsLayer {
                val e = 0.94f + 0.06f * ent.value; scaleX = e; scaleY = e; alpha = ent.value * s.g("op", 1f)
            }) {
                BoxWithConstraints(Modifier.fillMaxSize()) {
                    val extra = (if (style == 2 || style == 4) 2f else 0f) + (if (ampm.isNotEmpty()) 1.5f else 0f)
                    val fs0 = minOf(maxWidth.value / ((txt.length + extra) * KF[style]), maxHeight.value * 0.5f) * 0.9f
                    El(s, 'h', s.b("v_head", true) && s.head.isNotBlank(), edit && sel == 'h') {
                        val hs = minOf(fs0 * 0.2f, maxWidth.value / (s.head.length * 0.95f))
                        Txt(s.head, hs, hcol, dff, FontWeight.Bold, gl, hs * 0.15f)
                    }
                    El(s, 'c', s.b("v_clock", true), edit && sel == 'c') {
                        ClockView(txt, now.second, style, fs0, th, ccol, cff, wt, s.g("sp", 0.04f), blink, ampm, gl)
                    }
                    El(s, 'y', s.b("v_day", true), edit && sel == 'y') {
                        val ds = max(14f, fs0 * 0.12f); Txt(dayStr, ds, dcol, dff, FontWeight.Medium, null, ds * 0.2f)
                    }
                    El(s, 'd', s.b("v_date", true) && dateStr.isNotEmpty(), edit && sel == 'd') {
                        val ds = max(12f, fs0 * 0.10f); Txt(dateStr, ds, dcol, dff, FontWeight.Normal, null, ds * 0.1f)
                    }
                }
            }

            if (edit) {
                Canvas(Modifier.fillMaxSize()) {
                    val k = sel; val near = abs(s.g("${k}x", dv("${k}x"))) < 0.003f
                    drawLine(Color(0xFF5AE1FF).copy(alpha = if (near) 0.9f else 0.3f), Offset(size.width / 2, 0f), Offset(size.width / 2, size.height), 2f)
                    drawLine(Color(0xFF5AE1FF).copy(alpha = 0.3f), Offset(0f, size.height / 2), Offset(size.width, size.height / 2), 2f)
                    drawRect(Color.White.copy(alpha = 0.35f), Offset(size.width * 0.05f, size.height * 0.05f), Size(size.width * 0.9f, size.height * 0.9f),
                        style = Stroke(2f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(14f, 14f))))
                }
                Surface(Modifier.align(Alignment.BottomCenter).padding(10.dp), shape = RoundedCornerShape(14.dp), color = Color(0xDD000000), contentColor = Color.White) {
                    Column(Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf('c' to "Clock", 'y' to "Day", 'd' to "Date", 'h' to "Heading").forEach { (k, n) ->
                                FilterChip(sel == k, { sel = k }, { Text(n) })
                            }
                            FilterChip(snapOn, { snapOn = !snapOn }, { Text("Snap") })
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Btn("Undo") { s.undo() }; Btn("Redo") { s.redo() }
                            Btn("Center") { s.pushUndo(); s.set("${sel}x", 0f) }
                            Btn("Reset") { s.pushUndo(); s.resetEl(sel) }
                            Btn("Done") { edit = false; s.flush() }
                        }
                        Text("Drag to move, pinch to scale, twist to rotate (selected: ${sel})", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            if (gear && !panel && !edit)
                Box(Modifier.align(Alignment.TopEnd).padding(20.dp).background(Color(0x99000000), CircleShape).clickable { gear = false; panel = true }.padding(14.dp)) {
                    Text("\u2699", color = Color.White)
                }
            if (panel) Panel(s, act, th, ptab, { ptab = it }, img != null, { pick.launch("image/*") }, {
                img = null; File(act.filesDir, "bg.jpg").delete()
            }, { panel = false; edit = true; s.flush() }, { panel = false; s.flush() })
        }
    }
}
