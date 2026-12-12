package com.omeronur.gelisio.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.health.connect.client.PermissionController
import com.omeronur.gelisio.data.Store
import com.omeronur.gelisio.data.TR_DAYS
import com.omeronur.gelisio.data.weekStart
import com.omeronur.gelisio.data.weeklyAverages
import com.omeronur.gelisio.integr.Health
import com.omeronur.gelisio.integr.Wardrobe
import com.omeronur.gelisio.integr.Weather
import com.omeronur.gelisio.ui.Nav
import com.omeronur.gelisio.ui.components.Bars
import com.omeronur.gelisio.ui.components.Divider
import com.omeronur.gelisio.ui.components.GlassButton
import com.omeronur.gelisio.ui.components.GlassCard
import com.omeronur.gelisio.ui.components.GlassField
import com.omeronur.gelisio.ui.components.SectionTitle
import com.omeronur.gelisio.ui.components.TextAction
import com.omeronur.gelisio.ui.components.pressable
import com.omeronur.gelisio.ui.components.trShort
import com.omeronur.gelisio.ui.theme.G
import kotlinx.coroutines.launch
import java.time.LocalDate

// ============================================================================================
// Beden: Health Connect, uyku–tartı
// ============================================================================================

@Composable
fun HealthCard() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val weights by Store.weights.collectAsState()
    var refresh by remember { mutableIntStateOf(0) }
    var granted by remember { mutableStateOf<Set<String>>(emptySet()) }
    var steps by remember { mutableStateOf<Long?>(null) }
    var sleep by remember { mutableStateOf<Map<LocalDate, Int>>(emptyMap()) }
    var workouts by remember { mutableStateOf<List<Health.Workout>>(emptyList()) }
    var hcWeights by remember { mutableStateOf<Map<LocalDate, Double>>(emptyMap()) }
    val available = remember { Health.available(ctx) }
    val launcher = rememberLauncherForActivityResult(PermissionController.createRequestPermissionResultContract()) { refresh++ }

    LaunchedEffect(refresh) {
        if (!available) return@LaunchedEffect
        granted = Health.granted(ctx)
        if (granted.isEmpty()) return@LaunchedEffect
        steps = Health.steps(ctx)
        sleep = Health.sleepByDay(ctx)
        workouts = Health.workouts(ctx)
        hcWeights = Health.weights(ctx)
    }

    GlassCard {
        Text("HEALTH CONNECT", style = MaterialTheme.typography.labelSmall, color = G.lavender)
        if (!available) {
            Text("Telefonda Health Connect yok ya da güncel değil. Play Store'dan \"Health Connect\" yükle.", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 4.dp))
            return@GlassCard
        }
        if (granted.isEmpty()) {
            Text("Samsung Health, Google Fit ve saatindeki adım, uyku, koşu ve tartı verileri kendiliğinden gelsin.", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 4.dp))
            Spacer(Modifier.height(8.dp))
            GlassButton("Bağlan", { launcher.launch(Health.permissions) }, Modifier.fillMaxWidth(), color = G.mint)
            return@GlassCard
        }
        val lastNight = sleep[LocalDate.now()]
        Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
            Column {
                Text(steps?.let { "%,d".format(it).replace(',', '.') } ?: "—", style = MaterialTheme.typography.headlineSmall)
                Text("adım bugün", style = MaterialTheme.typography.bodySmall)
            }
            Column {
                Text(lastNight?.let { "${it / 60} sa ${it % 60} dk" } ?: "—", style = MaterialTheme.typography.headlineSmall)
                Text("dün gece uyku", style = MaterialTheme.typography.bodySmall)
            }
        }
        if (workouts.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text("Son 14 gün: ${workouts.size} egzersiz · ${workouts.sumOf { it.minutes }} dk", style = MaterialTheme.typography.titleSmall)
            workouts.take(4).forEach { w ->
                Text("${w.date.trShort()} · ${w.title} · ${w.minutes} dk", style = MaterialTheme.typography.bodySmall, color = G.textSecondary)
            }
        }
        val missing = hcWeights.filterKeys { d -> weights.none { it.date == d } }
        if (missing.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            GlassButton("${missing.size} tartıyı içe aktar", {
                missing.forEach { (d, kg) -> Store.saveWeight(d, Math.round(kg * 10) / 10.0, "Health Connect") }
                Nav.toast("${missing.size} tartı eklendi")
                scope.launch { refresh++ }
            }, Modifier.fillMaxWidth())
        }
        if (sleep.isNotEmpty()) SleepWeight(sleep)
    }
}

/** Haftalık ortalama uyku ile o haftanın kilo değişimi yan yana. */
@Composable
private fun SleepWeight(sleep: Map<LocalDate, Int>) {
    val weights by Store.weights.collectAsState()
    val weekly = weeklyAverages(weights).toMap()
    val sleepWeeks = sleep.entries.groupBy { weekStart(it.key) }.mapValues { (_, l) -> l.map { it.value }.average() / 60.0 }
    val rows = sleepWeeks.keys.sorted().takeLast(8).mapNotNull { w ->
        val prev = weekly[w.minusWeeks(1)]
        val cur = weekly[w] ?: return@mapNotNull null
        Triple(w, sleepWeeks.getValue(w), prev?.let { cur - it })
    }
    if (rows.size < 2) return
    Spacer(Modifier.height(10.dp))
    Divider()
    Text("Uyku ve tartı", style = MaterialTheme.typography.titleSmall, modifier = Modifier.padding(top = 8.dp))
    Bars(rows.map { it.second }, rows.map { it.first.trShort() }, target = 7.0, height = 80.dp)
    rows.forEach { (w, s, dk) ->
        Text(
            "${w.trShort()} haftası · ${"%.1f".format(s).replace('.', ',')} sa uyku · " +
                (dk?.let { (if (it <= 0) "−" else "+") + "%.1f".format(kotlin.math.abs(it)).replace('.', ',') + " kg" } ?: "—"),
            style = MaterialTheme.typography.bodySmall, color = G.textSecondary,
        )
    }
    val good = rows.filter { it.second >= 7 && it.third != null }.map { it.third!! }
    val bad = rows.filter { it.second < 7 && it.third != null }.map { it.third!! }
    if (good.isNotEmpty() && bad.isNotEmpty()) {
        val g = good.average(); val b = bad.average()
        Text(
            "7 saat ve üstü uyuduğun haftalarda ortalama ${fmtKg(g)}, daha az uyuduğun haftalarda ${fmtKg(b)}.",
            style = MaterialTheme.typography.bodySmall, color = if (g < b) G.mint else G.text, modifier = Modifier.padding(top = 4.dp),
        )
    }
}

private fun fmtKg(v: Double) = (if (v <= 0) "−" else "+") + "%.2f".format(kotlin.math.abs(v)).replace('.', ',') + " kg"

/** "Boşta kaldım" örüntüsü: saat ve gün dağılımı. */
@Composable
fun IdlePatternCard() {
    val bodyDays by Store.bodyDays.collectAsState()
    val events = bodyDays.values.flatMap { d -> d.idle.map { d.date to it } }
    if (events.size < 3) return
    val hours = events.mapNotNull { it.second.time.take(2).toIntOrNull() }
    val buckets = listOf(6 to 10, 10 to 13, 13 to 16, 16 to 19, 19 to 22, 22 to 26)
    val counts = buckets.map { (a, b) -> hours.count { h -> (if (h < 6) h + 24 else h) in a until b }.toDouble() }
    val labels = buckets.map { (a, _) -> "%02d".format(a % 24) }
    val days = events.groupBy { it.first.dayOfWeek.value }.mapValues { it.value.size }
    val topDay = days.maxByOrNull { it.value }
    val topBucket = buckets[counts.indexOf(counts.max())]
    val feels = events.map { it.second.feel }.filter { it.isNotBlank() }.groupingBy { it }.eachCount().entries.sortedByDescending { it.value }.take(2)
    GlassCard {
        Text("ÖRÜNTÜ · ${events.size} KAYIT", style = MaterialTheme.typography.labelSmall, color = G.lavender)
        Text(
            "En sık ${"%02d".format(topBucket.first % 24)}:00–${"%02d".format(topBucket.second % 24)}:00 arası" +
                (topDay?.let { " · en çok ${TR_DAYS[it.key - 1]}" } ?: ""),
            style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 4.dp),
        )
        if (feels.isNotEmpty()) Text("Çoğunlukla: " + feels.joinToString(", ") { "${it.key} (${it.value})" }, style = MaterialTheme.typography.bodySmall)
        Spacer(Modifier.height(8.dp))
        Bars(counts, labels, target = null, height = 70.dp)
        Text("Bu saatlerden 15 dk önce hazır bir alternatif koy: su, yürüyüş ya da planlı ara öğün.", style = MaterialTheme.typography.bodySmall, color = G.textSecondary, modifier = Modifier.padding(top = 6.dp))
    }
}

// ============================================================================================
// Stil: hava durumu, dolap fotoğrafları, az giyilenler
// ============================================================================================

@Composable
fun WeatherCard(onSeason: (String) -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var city by remember { mutableStateOf(Weather.city(ctx)) }
    var days by remember { mutableStateOf<List<Weather.Day>>(emptyList()) }
    var editing by remember { mutableStateOf(false) }
    var q by remember { mutableStateOf("") }
    var results by remember { mutableStateOf<List<Weather.City>>(emptyList()) }
    LaunchedEffect(city) { if (city != null) days = Weather.forecast(ctx) }

    GlassCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("HAVA · ${city?.name?.uppercase(com.omeronur.gelisio.ui.components.TR) ?: "ŞEHİR SEÇ"}", style = MaterialTheme.typography.labelSmall, color = G.lavender, modifier = Modifier.weight(1f))
            TextAction(if (editing) "Kapat" else "Şehir", { editing = !editing }, color = G.textSecondary)
        }
        if (editing || city == null) {
            GlassField(q, { q = it }, placeholder = "Şehir ya da ilçe")
            Row(Modifier.padding(top = 6.dp)) { TextAction("Ara", { scope.launch { results = Weather.search(q) } }) }
            results.forEach { c ->
                Text(c.name, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.fillMaxWidth().pressable({
                    Weather.setCity(ctx, c); city = c; editing = false; results = emptyList()
                }).padding(vertical = 8.dp))
            }
        }
        val today = days.firstOrNull { it.date == LocalDate.now() } ?: days.firstOrNull()
        if (today != null) {
            val (note, season) = Weather.advice(today)
            Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(Weather.icon(today.code), style = MaterialTheme.typography.headlineMedium)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text("${today.min.toInt()}° / ${today.max.toInt()}°" + if (today.rainPct > 0) " · yağış %${today.rainPct}" else "", style = MaterialTheme.typography.titleMedium)
                    Text(note, style = MaterialTheme.typography.bodySmall)
                }
            }
            TextAction(if (season == "summer") "Yaz rotasyonunu göster" else "Kış rotasyonunu göster", { onSeason(season) })
            days.drop(1).take(2).forEach { d ->
                Text("${d.date.trShort()}: ${Weather.icon(d.code)} ${d.min.toInt()}°/${d.max.toInt()}° · ${Weather.advice(d).first}",
                    style = MaterialTheme.typography.bodySmall, color = G.textSecondary)
            }
        }
    }
}

/** Kombindeki parçaların fotoğrafları; boşsa dokununca galeriden seçilir. */
@Composable
fun PiecePhotos(text: List<String>) {
    val ctx = LocalContext.current
    var version by remember { mutableIntStateOf(0) }
    var picking by remember { mutableStateOf<String?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        val p = picking
        if (uri != null && p != null && Wardrobe.setPhoto(ctx, p, uri)) version++
        picking = null
    }
    val pieces = text.flatMap { Wardrobe.pieces(it) }.distinct()
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 10.dp)) {
        pieces.forEach { p ->
            val f = remember(p, version) { Wardrobe.photo(ctx, p) }
            val bmp = remember(f, version) { f?.let { android.graphics.BitmapFactory.decodeFile(it.path)?.asImageBitmap() } }
            Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.weight(1f)) {
                Box(
                    Modifier.size(72.dp).clip(RoundedCornerShape(14.dp)).background(G.glassStrong)
                        .border(1.dp, G.stroke, RoundedCornerShape(14.dp))
                        .pressable({ picking = p; picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }),
                    contentAlignment = Alignment.Center,
                ) {
                    if (bmp != null) Image(bmp, p, contentScale = ContentScale.Crop, modifier = Modifier.size(72.dp))
                    else Text("+ foto", style = MaterialTheme.typography.labelSmall, color = G.textTertiary)
                }
                Text(p, style = MaterialTheme.typography.labelSmall, color = G.textSecondary, maxLines = 2, textAlign = TextAlign.Center)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UnwornCard(season: String) {
    val outfits by Store.outfits.collectAsState()
    val list = Wardrobe.unworn(outfits, season)
    val anyLog = outfits.values.any { it.season == season && !it.date.isBefore(LocalDate.now().minusDays(60)) }
    if (!anyLog || list.isEmpty()) return
    SectionTitle("60 gündür giyilmeyenler")
    GlassCard {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            list.forEach { com.omeronur.gelisio.ui.components.Tag(it, G.warning) }
        }
        Text("Ya rotasyona sok ya da dolaptan çıkar. Alışveriş listesine benzerini ekleme.", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 8.dp))
    }
}
