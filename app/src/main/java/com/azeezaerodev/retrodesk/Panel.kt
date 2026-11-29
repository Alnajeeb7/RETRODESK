package com.azeezaerodev.retrodesk

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable fun Sw(l: String, v: Boolean, f: (Boolean) -> Unit) =
    Row(Modifier.fillMaxWidth(), Arrangement.SpaceBetween, Alignment.CenterVertically) { Text(l); Switch(v, f) }
@Composable fun Sl(l: String, v: Float, r: ClosedFloatingPointRange<Float>, f: (Float) -> Unit) =
    Column { Text(l, style = MaterialTheme.typography.bodySmall); Slider(v, f, valueRange = r) }
@Composable fun Btn(l: String, m: Modifier = Modifier, f: () -> Unit) =
    Button(f, m, contentPadding = PaddingValues(horizontal = 8.dp)) { Text(l, maxLines = 1) }
@Composable fun Sws(s: Settings, key: String) =
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        SW.forEachIndexed { i, c ->
            Box(Modifier.size(28.dp).background(c ?: Color.DarkGray, CircleShape)
                .border(if (s.g(key, 0f).toInt() == i) 3.dp else 1.dp, Color.White, CircleShape)
                .clickable { s.set(key, i.toFloat()) }, contentAlignment = Alignment.Center) { if (c == null) Text("A", fontSize = 12.sp) }
        }
    }
@OptIn(ExperimentalLayoutApi::class)
@Composable fun Pick(s: Settings, key: String, names: List<String>, def: Int = 0) =
    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        names.forEachIndexed { i, n -> FilterChip(s.g(key, def.toFloat()).toInt() == i, { s.set(key, i.toFloat()) }, { Text(n) }) }
    }

class LayerDef(val label: String, val id: String, val el: Char?)
val LAYERS = listOf(
    LayerDef("Background", "bg", null), LayerDef("Wallpaper", "img", null), LayerDef("Lighting", "light", null),
    LayerDef("Particles", "part", null), LayerDef("Atmosphere", "atm", null), LayerDef("Overlay", "deco", null),
    LayerDef("Clock", "clock", 'c'), LayerDef("Day", "day", 'y'), LayerDef("Date", "date", 'd'), LayerDef("Heading", "head", 'h')
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Panel(s: Settings, act: MainActivity, th: Th, tab: Int, setTab: (Int) -> Unit, hasImg: Boolean,
          pickImg: () -> Unit, rmImg: () -> Unit, onEdit: () -> Unit, close: () -> Unit) {
    var confirm by remember { mutableStateOf(false) }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.CenterEnd) {
        Surface(Modifier.width(430.dp).fillMaxHeight().pointerInput(Unit) { detectTapGestures { } }, color = Color(0xF2101010), contentColor = Color.White) {
            Column(Modifier.padding(14.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(Modifier.horizontalScroll(rememberScrollState())) {
                    listOf("Theme", "Clock", "Text", "FX", "Canvas", "More").forEachIndexed { i, n ->
                        TextButton({ setTab(i) }) { Text(n, fontWeight = if (tab == i) FontWeight.Bold else FontWeight.Normal) }
                    }
                }
                when (tab) {
                    0 -> {
                        val i = s.g("theme", 0f).toInt().coerceIn(0, THEMES.size - 1)
                        Text("${th.name}  (${i + 1}/${THEMES.size})", style = MaterialTheme.typography.titleSmall)
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(-10, -1, 1, 10).forEach { d ->
                                Btn((if (d > 0) "+" else "") + d, Modifier.weight(1f)) { applyTheme(s, ((i + d) % THEMES.size + THEMES.size) % THEMES.size) }
                            }
                        }
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            THEMES.take(17).forEachIndexed { k, t -> FilterChip(i == k, { applyTheme(s, k) }, { Text(t.name) }) }
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Btn("Import wallpaper", Modifier.weight(1f)) { pickImg() }
                            if (hasImg) Btn("Remove", Modifier.weight(1f)) { rmImg() }
                        }
                        Text("Use your own licensed wallpapers (images without clock text).", style = MaterialTheme.typography.bodySmall)
                        Sl("Background darkness", s.g("dark", 0.1f), 0f..0.9f) { s.set("dark", it) }
                        Sl("Illumination", s.g("glow", 0.8f), 0f..1.5f) { s.set("glow", it) }
                        Sl("Fog intensity", s.g("fogi", 0.8f), 0f..2f) { s.set("fogi", it) }
                        Sl("Wallpaper blur (Android 12+)", s.g("blur", 0f), 0f..25f) { s.set("blur", it) }
                    }
                    1 -> {
                        Text("Style"); Pick(s, "style", STYLES)
                        Text("Font"); Pick(s, "cf", FONTS.map { it.first })
                        Text("Weight / thickness"); Pick(s, "wt", listOf("Light", "Normal", "Bold"), 2)
                        Sl("Clock size", s.g("cs", 1f), 0.3f..2.5f) { s.set("cs", it) }
                        Sl("Number spacing", s.g("sp", 0.04f), 0f..0.3f) { s.set("sp", it) }
                        Text("Colour"); Sws(s, "ccol")
                        Sw("24-hour", s.b("h24", true)) { s.set("h24", it) }
                        Sw("Seconds", s.b("sec", false)) { s.set("sec", it) }
                        Sw("AM/PM (12-hour)", s.b("ampm", true)) { s.set("ampm", it) }
                        Sw("Blinking separator", s.b("sepa", false)) { s.set("sepa", it) }
                        Sw("Glowing text", s.b("gtx", true)) { s.set("gtx", it) }
                    }
                    2 -> {
                        Sw("Show day", s.b("v_day", true)) { s.set("v_day", it) }
                        Sw("Show date", s.b("v_date", true)) { s.set("v_date", it) }
                        Sw("Show heading", s.b("v_head", true)) { s.set("v_head", it) }
                        Sl("Day size", s.g("ys", 1f), 0.3f..4f) { s.set("ys", it) }
                        Sl("Date size", s.g("ds", 1f), 0.3f..4f) { s.set("ds", it) }
                        Sl("Heading size", s.g("hs", 1f), 0.3f..4f) { s.set("hs", it) }
                        Text("Day"); Pick(s, "dayfmt", listOf("Full", "Short"))
                        Sw("Capital letters", s.b("caps", true)) { s.set("caps", it) }
                        Text("Date format"); Pick(s, "dfmt", listOf("DD/MM/YYYY", "MM/DD/YYYY", "DD MMM YYYY", "MMM DD, YYYY", "D MMMM YYYY"), 2)
                        OutlinedTextField(s.cfmt, { s.cfmt = it.take(40) }, singleLine = true, label = { Text("Custom date pattern (e.g. EEE, d MMM)") })
                        OutlinedTextField(s.head, { s.head = it.take(60) }, singleLine = true, label = { Text("Heading text") })
                        Text("Day/date font"); Pick(s, "df", FONTS.map { it.first }, 2)
                        Text("Day/date colour"); Sws(s, "dcol")
                        Text("Heading colour"); Sws(s, "hcol")
                    }
                    3 -> {
                        val mask = s.mask()
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            EFX.forEachIndexed { i, n ->
                                val on = (mask and (1 shl i)) != 0
                                FilterChip(on, { s.set("fxm", (if (on) (mask and (1 shl i).inv()) else (mask or (1 shl i))).toFloat()) }, { Text(n) })
                            }
                        }
                        Sl("Particle density", s.g("dens", 1f), 0.2f..2f) { s.set("dens", it) }
                        Sl("Animation speed", s.g("speed", 1f), 0.2f..3f) { s.set("speed", it) }
                        Text("Animation quality (battery)"); Pick(s, "aq", listOf("Low", "Medium", "High"), 1)
                        Sw("Animations", s.b("anim", true)) { s.set("anim", it) }
                        Sw("Entrance transition", s.b("entr", true)) { s.set("entr", it) }
                    }
                    4 -> {
                        Btn("Open canvas editor", Modifier.fillMaxWidth()) { onEdit() }
                        Btn("Reset layout", Modifier.fillMaxWidth()) { s.pushUndo(); listOf('c', 'y', 'd', 'h').forEach { s.resetEl(it) } }
                        Sw("Scanlines overlay", s.b("scan", false)) { s.set("scan", it) }
                        LAYERS.forEach { L ->
                            HorizontalDivider()
                            Sw(L.label, s.b("v_" + L.id, true)) { s.set("v_" + L.id, it) }
                            val ok = if (L.el != null) "${L.el}o" else "a_" + L.id
                            Slider(s.g(ok, 1f), { s.set(ok, it) }, valueRange = 0f..1f)
                            if (L.el != null) Sw("Lock position", s.b("lk_" + L.el, false)) { s.set("lk_" + L.el, it) }
                        }
                    }
                    else -> {
                        val auto = s.g("bright", -1f) < 0
                        Sw("System brightness", auto) { v -> val b = if (v) -1f else 0.5f; s.set("bright", b); act.setBright(b) }
                        if (!auto) Slider(s.g("bright", 0.5f), { s.set("bright", it); act.setBright(it) }, valueRange = 0.02f..1f)
                        Sl("Screen dimming (clock opacity)", s.g("op", 1f), 0.15f..1f) { s.set("op", it) }
                        Sw("Double-tap opens panel", s.b("gdt", true)) { s.set("gdt", it) }
                        Sw("Long-press opens canvas shortcuts", s.b("glp", true)) { s.set("glp", it) }
                        Sw("Single tap shows gear", s.b("gst", true)) { s.set("gst", it) }
                        Text("The Back button always opens this panel.", style = MaterialTheme.typography.bodySmall)
                        HorizontalDivider()
                        for (n in 1..5) Row(Modifier.fillMaxWidth(), Arrangement.spacedBy(6.dp), Alignment.CenterVertically) {
                            Text("Profile $n", Modifier.weight(1f))
                            Btn("Save") { s.saveProfile(n) }; Btn("Load") { s.loadProfile(n) }
                        }
                        Btn("Reset all settings", Modifier.fillMaxWidth()) { s.resetAll(); act.setBright(-1f) }
                        Btn("Exit RetroDesk", Modifier.fillMaxWidth()) { confirm = true }
                    }
                }
                TextButton(close) { Text("Close") }
            }
        }
    }
    if (confirm) AlertDialog(onDismissRequest = { confirm = false },
        title = { Text("Exit RetroDesk?") }, text = { Text("Normal Android navigation will be restored.") },
        confirmButton = { TextButton({ act.settings.flush(); act.finish() }) { Text("Exit") } },
        dismissButton = { TextButton({ confirm = false }) { Text("Cancel") } })
}
