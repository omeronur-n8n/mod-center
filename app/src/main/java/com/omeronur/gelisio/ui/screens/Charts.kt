package com.omeronur.gelisio.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.omeronur.gelisio.data.ChartRange
import com.omeronur.gelisio.data.ChartSpec
import com.omeronur.gelisio.data.Charts
import com.omeronur.gelisio.data.ExcelExport
import com.omeronur.gelisio.data.Store
import com.omeronur.gelisio.data.chartBuckets
import com.omeronur.gelisio.data.summarize
import com.omeronur.gelisio.ui.SubPage
import com.omeronur.gelisio.ui.components.Chip
import com.omeronur.gelisio.ui.components.GlassCard
import com.omeronur.gelisio.ui.components.PrimaryButton
import com.omeronur.gelisio.ui.components.SectionTitle
import com.omeronur.gelisio.ui.icons.GelisioIcons
import com.omeronur.gelisio.ui.theme.G
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import kotlin.math.abs
import kotlin.math.roundToInt

private val SERIES_COLORS: List<Color> get() = listOf(G.mint, Color(0xFF9CC4FF), G.warning)

/** Testte grafikleri eşzamanlı hesaplamak için. */
internal object ChartsDebug { var sync = false; var only: Set<String>? = null }

private class ChartsData(val specs: List<ChartSpec>, val funnel: List<Pair<String, Double>>, val cats: List<Triple<String, Int?, Int?>>)

@Composable
fun ChartsScreen() {
    var range by rememberSaveable { mutableStateOf(ChartRange.D30) }
    val i = rememberLifeInputs()
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var msg by remember { mutableStateOf<String?>(null) }
    val today = LocalDate.now()

    // Girdiler değişince yeniden hesapla (LifeInputs her seferinde yeni nesne; anahtar olarak kaynak listeler kullanılır).
    val life by Store.life.collectAsState(); val months by Store.lifeMonths.collectAsState(); val goals by Store.lifeGoals.collectAsState()
    val sessions by Store.sessions.collectAsState(); val weights by Store.weights.collectAsState(); val body by Store.bodyDays.collectAsState()
    val langs by Store.langLogs.collectAsState(); val logs by Store.logIndex.collectAsState(); val settings by Store.settings.collectAsState()
    fun compute() = runCatching {
        val dates = chartBuckets(range, today).flatMap { it.dates }
        ChartsData(Charts.build(range, today, i), Charts.funnelTotals(dates, i), Charts.kpiCats(today, i))
    }.getOrElse { ChartsData(emptyList(), emptyList(), emptyList()) }
    val data by produceState(if (ChartsDebug.sync) compute() else null, range, life, months, goals, sessions, weights, body, langs, logs, settings) {
        if (ChartsDebug.sync) return@produceState
        value = null
        value = withContext(Dispatchers.Default) { compute() }
    }

    val saveXlsx = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")) { uri ->
        uri ?: return@rememberLauncherForActivityResult
        msg = "Hazırlanıyor…"
        scope.launch {
            msg = runCatching {
                withContext(Dispatchers.Default) { ctx.contentResolver.openOutputStream(uri)!!.use { ExcelExport.write(it, i, LocalDate.now()) } }
                "Excel dosyası kaydedildi"
            }.getOrElse { "Kaydedilemedi: ${it.message}" }
        }
    }

    SubPage("Grafikler", subtitle = range.sub) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ChartRange.entries.forEach { r -> Chip(r.label, range == r, { range = r }) }
        }
        val d = data
        if (d == null) {
            GlassCard { Text("Hesaplanıyor…", style = MaterialTheme.typography.bodyMedium) }
        } else {
            val shown = d.specs.filter { it.hasData }
            if (shown.isEmpty() && d.funnel.all { it.second == 0.0 }) {
                GlassCard { Text("Bu dönemde veri yok. Bugün ekranından ve 44 KPI hızlı girişinden girdikçe grafikler dolar.", style = MaterialTheme.typography.bodyMedium) }
            }
            val only = ChartsDebug.only
            shown.filter { only == null || it.id in only }.forEach { ChartCard(it) }
            if (d.funnel.any { it.second > 0 } && (only == null || "funnel" in only)) FunnelCard(d.funnel, range.label)
            if (d.cats.any { it.second != null || it.third != null } && (only == null || "cats" in only)) KpiCatsCard(d.cats)
        }
        SectionTitle("Excel")
        GlassCard(padding = 14.dp) {
            PrimaryButton("Excel'e aktar (.xlsx)", { saveXlsx.launch("gelisio-pano-$today.xlsx") }, Modifier.fillMaxWidth(), icon = GelisioIcons.down)
            msg?.let { Spacer(Modifier.height(8.dp)); Text(it, style = MaterialTheme.typography.bodySmall, color = G.lavender) }
            Spacer(Modifier.height(6.dp))
            Text("Pano (12 ay, formüller ve 6 grafik) · 44 KPI ay ay · günlük ve aylık ham veri · hedefler. Türkçe Excel, Google E-Tablolar ve telefondaki Excel'de doğrudan açılır.",
                style = MaterialTheme.typography.labelSmall, color = G.textTertiary)
        }
    }
}

private fun fmt(v: Double, unit: String): String = when (unit) {
    "%" -> "%${v.roundToInt()}"
    "₺" -> if (abs(v) >= 1000) "${"%.1f".format(v / 1000).replace('.', ',').removeSuffix(",0")} bin ₺" else "${v.roundToInt()} ₺"
    "saat", "/5", "kg" -> "%.1f".format(v).replace('.', ',') + (if (unit == "/5") "/5" else " $unit")
    "adım" -> "%,d".format(v.roundToInt()).replace(',', '.') + " adım"
    else -> "${v.roundToInt()} $unit"
}

@Composable
private fun ChartCard(spec: ChartSpec) {
    GlassCard(padding = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(spec.title.uppercase(), style = MaterialTheme.typography.labelSmall, color = G.lavender, modifier = Modifier.weight(1f))
            Text(spec.unit, style = MaterialTheme.typography.labelSmall, color = G.textTertiary)
        }
        Spacer(Modifier.height(10.dp))
        if (spec.bars) GroupedBars(spec) else LineChart(spec)
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            val l = spec.labels
            listOf(l.first(), l[l.size / 2], l.last()).forEach { Text(it, style = MaterialTheme.typography.labelSmall, color = G.textTertiary) }
        }
        if (spec.series.size > 1) {
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                spec.series.forEachIndexed { k, s ->
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(8.dp).clip(CircleShape).background(SERIES_COLORS[k % 3]))
                        Spacer(Modifier.width(4.dp))
                        Text(s.name, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        spec.series.filter { it.hasData }.forEach { s ->
            val sm = summarize(s.values)
            val good = sm.trend?.let { if (spec.higherBetter) it > 0 else it < 0 }
            val arrow = when { sm.trend == null || abs(sm.trend) < 1e-9 -> ""; sm.trend > 0 -> " ↑"; else -> " ↓" }
            Text(
                buildString {
                    if (spec.series.size > 1) append(s.name).append(": ")
                    append("ort. ").append(fmt(sm.avg!!, spec.unit))
                    append(" · son ").append(fmt(sm.last!!, spec.unit))
                    spec.target?.let { append(" · hedef ").append(fmt(it, spec.unit)) }
                    append(arrow)
                },
                style = MaterialTheme.typography.bodySmall,
                color = when (good) { true -> G.text; false -> G.warning; null -> G.textSecondary },
                maxLines = 1, overflow = TextOverflow.Ellipsis,
            )
        }
        if (spec.note.isNotEmpty()) Text(spec.note, style = MaterialTheme.typography.labelSmall, color = G.textTertiary)
    }
}

@Composable
private fun LineChart(spec: ChartSpec) {
    val all = spec.series.flatMap { it.values.filterNotNull() } + listOfNotNull(spec.target)
    val lo0 = all.min(); val hi0 = all.max()
    val pad = ((hi0 - lo0) * 0.12).takeIf { it > 0 } ?: (abs(hi0) * 0.1).coerceAtLeast(1.0)
    val lo = if (spec.unit == "%" || spec.unit == "adım" || spec.unit.startsWith("dk")) (lo0 - pad).coerceAtLeast(0.0) else lo0 - pad
    val hi = if (spec.unit == "%" && hi0 <= 100) (hi0 + pad).coerceAtMost(100.0) else hi0 + pad
    val colors = SERIES_COLORS
    val grid = Color(0x14FFFFFF)
    val lav = G.lavender
    Row {
        Column(Modifier.height(150.dp).width(44.dp), verticalArrangement = Arrangement.SpaceBetween) {
            Text(axis(hi, spec.unit), style = MaterialTheme.typography.labelSmall, color = G.textTertiary, maxLines = 1)
            Text(axis(lo, spec.unit), style = MaterialTheme.typography.labelSmall, color = G.textTertiary, maxLines = 1)
        }
        Canvas(Modifier.weight(1f).height(150.dp)) {
            fun y(v: Double) = (size.height * (1 - (v - lo) / (hi - lo))).toFloat()
            val n = spec.labels.size
            val step = if (n > 1) size.width / (n - 1) else 0f
            listOf(0f, 0.5f, 1f).forEach { f -> drawLine(grid, Offset(0f, size.height * f), Offset(size.width, size.height * f), 1.dp.toPx()) }
            spec.target?.let {
                drawLine(lav, Offset(0f, y(it)), Offset(size.width, y(it)), 1.5.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)))
            }
            spec.series.forEachIndexed { k, s ->
                val c = colors[k % colors.size]
                val path = Path(); var open = false
                s.values.forEachIndexed { j, v ->
                    if (v == null) { open = false; return@forEachIndexed }
                    val p = Offset(j * step, y(v))
                    if (!open) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
                    open = true
                }
                drawPath(path, c, style = Stroke(2.5.dp.toPx(), cap = StrokeCap.Round))
                val r = if (n > 20) 2.dp.toPx() else 3.5.dp.toPx()
                s.values.forEachIndexed { j, v -> if (v != null) drawCircle(c, r, Offset(j * step, y(v))) }
            }
        }
    }
}

private fun axis(v: Double, unit: String) = when (unit) {
    "₺" -> if (abs(v) >= 1000) "${(v / 1000).roundToInt()}b" else "${v.roundToInt()}"
    "adım" -> if (abs(v) >= 1000) "${"%.1f".format(v / 1000).replace('.', ',')}b" else "${v.roundToInt()}"
    "saat", "/5", "kg" -> "%.1f".format(v).replace('.', ',')
    "%" -> "%${v.roundToInt()}"
    else -> "${v.roundToInt()}"
}

@Composable
private fun GroupedBars(spec: ChartSpec) {
    val max = spec.series.flatMap { it.values.filterNotNull() }.maxOrNull()?.takeIf { it > 0 } ?: 1.0
    val colors = SERIES_COLORS
    Row(Modifier.fillMaxWidth().height(150.dp), horizontalArrangement = Arrangement.spacedBy(4.dp), verticalAlignment = Alignment.Bottom) {
        spec.labels.indices.forEach { j ->
            Row(Modifier.weight(1f).fillMaxHeight(), horizontalArrangement = Arrangement.spacedBy(1.dp), verticalAlignment = Alignment.Bottom) {
                spec.series.forEachIndexed { k, s ->
                    val v = s.values[j]
                    Box(
                        Modifier.weight(1f).fillMaxHeight(((v ?: 0.0) / max).toFloat().coerceIn(0.01f, 1f))
                            .clip(RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp))
                            .background(if (v == null) Color.Transparent else colors[k % colors.size]),
                    )
                }
            }
        }
    }
}

@Composable
private fun FunnelCard(f: List<Pair<String, Double>>, period: String) {
    GlassCard(padding = 14.dp) {
        Text("SATIŞ HUNİSİ · SON $period".uppercase(), style = MaterialTheme.typography.labelSmall, color = G.lavender)
        Spacer(Modifier.height(8.dp))
        val max = f.maxOf { it.second }.takeIf { it > 0 } ?: 1.0
        f.forEachIndexed { k, (label, v) ->
            Row(Modifier.padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(label, style = MaterialTheme.typography.bodySmall, modifier = Modifier.width(72.dp))
                Box(Modifier.weight(1f).height(14.dp).clip(RoundedCornerShape(7.dp)).background(Color(0x14FFFFFF))) {
                    Box(Modifier.fillMaxWidth((v / max).toFloat().coerceIn(0.02f, 1f)).fillMaxHeight().clip(RoundedCornerShape(7.dp)).background(G.accent))
                }
                Text(v.roundToInt().toString(), style = MaterialTheme.typography.titleSmall, textAlign = TextAlign.End, modifier = Modifier.width(44.dp))
            }
            if (k > 0) {
                val prev = f[k - 1].second
                if (prev > 0) Text("  ↳ dönüşüm %${(v / prev * 100).roundToInt()}", style = MaterialTheme.typography.labelSmall, color = G.textTertiary)
            }
        }
    }
}

@Composable
private fun KpiCatsCard(cats: List<Triple<String, Int?, Int?>>) {
    GlassCard(padding = 14.dp) {
        Text("44 KPI KATEGORİLERİ · BU AY / GEÇEN AY", style = MaterialTheme.typography.labelSmall, color = G.lavender)
        Spacer(Modifier.height(8.dp))
        cats.forEach { (name, now, prev) ->
            Column(Modifier.padding(vertical = 4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(name, style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                    val delta = if (now != null && prev != null) now - prev else null
                    Text(
                        (now?.let { "%$it" } ?: "—") + (delta?.let { if (it >= 0) "  +$it" else "  $it" } ?: ""),
                        style = MaterialTheme.typography.labelMedium,
                        color = if (delta != null && delta < 0) G.warning else G.text,
                    )
                }
                Spacer(Modifier.height(3.dp))
                Box(Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp)).background(Color(0x14FFFFFF))) {
                    prev?.let { Box(Modifier.fillMaxWidth(it / 100f).fillMaxHeight().background(Color(0x40FFFFFF))) }
                    now?.let { Box(Modifier.fillMaxWidth((it / 100f).coerceAtLeast(0.01f)).height(3.dp).clip(RoundedCornerShape(3.dp)).background(G.accent)) }
                }
            }
        }
        Text("Kalın çizgi bu ay, soluk çizgi geçen ay.", style = MaterialTheme.typography.labelSmall, color = G.textTertiary)
    }
}
