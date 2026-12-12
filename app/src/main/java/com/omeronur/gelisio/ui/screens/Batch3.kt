package com.omeronur.gelisio.ui.screens

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.omeronur.gelisio.data.LangLog
import com.omeronur.gelisio.data.Output
import com.omeronur.gelisio.data.Store
import com.omeronur.gelisio.data.WeekReport
import com.omeronur.gelisio.data.dayScore
import com.omeronur.gelisio.data.weekReport
import com.omeronur.gelisio.data.weekStart
import com.omeronur.gelisio.integr.CalendarSync
import com.omeronur.gelisio.integr.GitHub
import com.omeronur.gelisio.integr.Places
import com.omeronur.gelisio.ui.Nav
import com.omeronur.gelisio.ui.SubPage
import com.omeronur.gelisio.ui.components.Bars
import com.omeronur.gelisio.ui.components.Chip
import com.omeronur.gelisio.ui.components.Divider
import com.omeronur.gelisio.ui.components.GlassButton
import com.omeronur.gelisio.ui.components.GlassCard
import com.omeronur.gelisio.ui.components.GlassField
import com.omeronur.gelisio.ui.components.PrimaryButton
import com.omeronur.gelisio.ui.components.SectionTitle
import com.omeronur.gelisio.ui.components.TextAction
import com.omeronur.gelisio.ui.components.trShort
import com.omeronur.gelisio.ui.icons.GelisioIcons
import com.omeronur.gelisio.ui.theme.G
import kotlinx.coroutines.launch
import java.io.File
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.roundToInt

private val TRL = Locale("tr")

// ============================================================================================
// Hafta: takvim
// ============================================================================================

@Composable
fun CalendarCard() {
    val ctx = LocalContext.current
    val profile by Store.profile.collectAsState()
    val projects by Store.projects.collectAsState()
    var tick by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { tick++ }
    val perm = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { tick++ }
    val granted = remember(tick) { CalendarSync.granted(ctx) }
    val cals = remember(tick, granted) { CalendarSync.calendars(ctx) }
    var chosen by remember(tick) { mutableStateOf(CalendarSync.chosen(ctx)) }
    val today = LocalDate.now()
    val ws = weekStart(today)
    val events = remember(tick, granted) { CalendarSync.events(ctx, ws, ws.plusDays(6)) }
    var picking by remember { mutableStateOf(false) }

    GlassCard {
        Text("TAKVİM · BU HAFTA", style = MaterialTheme.typography.labelSmall, color = G.lavender)
        if (!granted) {
            Text("Toplantıların haftalık planda görünsün, derin blokların takvime yazılsın.", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 4.dp))
            Spacer(Modifier.height(8.dp))
            GlassButton("Takvime bağlan", { perm.launch(CalendarSync.permissions) }, Modifier.fillMaxWidth())
            return@GlassCard
        }
        val timed = events.filter { !it.allDay }
        val hours = timed.sumOf { (it.end - it.start) / 60_000 } / 60.0
        Text("${timed.size} etkinlik · ${"%.1f".format(hours).replace('.', ',')} saat", style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 4.dp))
        val deepPlanned = profile.deepBlocks.sumOf { it.minutes } / 60.0
        if (hours > 0 && deepPlanned > 0) {
            Text("Planlı derin çalışma ${"%.1f".format(deepPlanned).replace('.', ',')} saat", style = MaterialTheme.typography.bodySmall,
                color = if (hours > deepPlanned * 2) G.warning else G.textSecondary)
        }
        events.filter { !it.allDay && it.start >= System.currentTimeMillis() }.take(4).forEach { e ->
            val t = Instant.ofEpochMilli(e.start).atZone(ZoneId.systemDefault())
            Text("${t.toLocalDate().trShort()} ${"%02d:%02d".format(t.hour, t.minute)} · ${e.title}", style = MaterialTheme.typography.bodySmall, color = G.textSecondary, maxLines = 1)
        }
        Spacer(Modifier.height(8.dp))
        val cal = cals.firstOrNull { it.id == chosen }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Yazılacak takvim: ${cal?.let { "${it.name} (${it.account})" } ?: "seçilmedi"}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f), maxLines = 1)
            TextAction(if (picking) "Kapat" else "Seç", { picking = !picking })
        }
        if (picking) cals.forEach { c ->
            Chip("${c.name} · ${c.account}", c.id == chosen, { CalendarSync.choose(ctx, c.id); chosen = c.id; picking = false })
        }
        GlassButton("Derin blokları takvime yaz (7 gün)", {
            val n = CalendarSync.writeBlocks(ctx, profile.deepBlocks) { id -> projects.firstOrNull { it.id == id }?.title }
            Nav.toast(if (n > 0) "$n blok takvime yazıldı" else "Önce takvim seç ve derin blok planla")
        }, Modifier.fillMaxWidth().padding(top = 6.dp), enabled = chosen > 0 && profile.deepBlocks.isNotEmpty())
    }
}

// ============================================================================================
// Gelişim: GitHub
// ============================================================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun GitHubCard() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val projects by Store.projects.collectAsState()
    val settings by Store.settings.collectAsState()
    @Suppress("UNCHECKED_CAST")
    val map = (settings["repoMap"] as? Map<String, Any?>).orEmpty().mapValues { it.value?.toString().orEmpty() }
    var commits by remember { mutableStateOf<List<GitHub.Commit>?>(null) }
    var err by remember { mutableStateOf<String?>(null) }
    var setup by remember { mutableStateOf(false) }
    var user by remember { mutableStateOf(GitHub.user(ctx)) }
    var token by remember { mutableStateOf(GitHub.token(ctx)) }
    var reload by remember { mutableIntStateOf(0) }
    var mapping by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(reload) {
        err = null
        commits = runCatching { GitHub.recent(ctx) }.onFailure { err = it.message }.getOrNull()
    }
    val active = projects.filter { !it.archived }

    GlassCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("GITHUB · SON 14 GÜN", style = MaterialTheme.typography.labelSmall, color = G.lavender, modifier = Modifier.weight(1f))
            TextAction(if (setup) "Kapat" else "Ayar", { setup = !setup }, color = G.textSecondary)
        }
        if (setup) {
            GlassField(user, { user = it }, label = "Kullanıcı adı")
            Spacer(Modifier.height(6.dp))
            GlassField(token, { token = it }, label = "Erişim anahtarı (özel repolar için, isteğe bağlı)", placeholder = "github_pat_…")
            TextAction("Kaydet", { GitHub.save(ctx, user, token); setup = false; reload++ })
        }
        err?.let { Text("Alınamadı: $it", style = MaterialTheme.typography.bodySmall, color = G.critical) }
        val list = commits ?: return@GlassCard
        if (list.isEmpty()) { Text("Son 14 günde commit yok.", style = MaterialTheme.typography.bodySmall); return@GlassCard }
        list.groupBy { it.repo }.forEach { (repo, cs) ->
            Divider()
            Row(Modifier.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("$repo · ${cs.size} commit", style = MaterialTheme.typography.titleSmall)
                    Text(cs.first().message, style = MaterialTheme.typography.bodySmall, maxLines = 1)
                }
                val pid = map[repo]
                TextAction(active.firstOrNull { it.id == pid }?.title ?: "Projeye bağla", { mapping = if (mapping == repo) null else repo },
                    color = if (pid.isNullOrBlank()) G.textSecondary else G.mint)
            }
            if (mapping == repo) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    active.forEach { p ->
                        Chip(p.title, map[repo] == p.id, { Store.setSetting("repoMap", map + (repo to p.id)); mapping = null })
                    }
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        GlassButton("Üretim galerilerine işle", {
            val sp = ctx.getSharedPreferences("gelisio_github", Context.MODE_PRIVATE)
            val done = sp.getStringSet("synced", emptySet())!!.toMutableSet()
            var n = 0
            list.groupBy { it.repo to it.date }.forEach { (k, cs) ->
                val pid = map[k.first]?.takeIf { it.isNotBlank() } ?: return@forEach
                val key = "${k.first}|${k.second}"
                if (key in done) return@forEach
                Store.addOutput(Output(projectId = pid, date = k.second,
                    note = "GitHub · ${k.first}: ${cs.size} commit — " + cs.take(3).joinToString("; ") { it.message }))
                done += key; n++
            }
            sp.edit().putStringSet("synced", done).apply()
            Nav.toast(if (n > 0) "$n gün üretim olarak eklendi" else "Yeni eklenecek yok (repoyu projeye bağla)")
        }, Modifier.fillMaxWidth(), enabled = map.isNotEmpty())
    }
}

// ============================================================================================
// Hobi: üretim fotoğrafları ve önce/sonra
// ============================================================================================

object OutputPhotos {
    private fun dir(ctx: Context) = File(ctx.filesDir, "outputs").apply { mkdirs() }
    fun file(ctx: Context, id: String) = File(dir(ctx), "$id.jpg")
    fun has(ctx: Context, id: String) = file(ctx, id).exists()
    fun set(ctx: Context, id: String, uri: Uri): Boolean = runCatching {
        val src = ctx.contentResolver.openInputStream(uri)!!.use { android.graphics.BitmapFactory.decodeStream(it) }
        val s = 1280f / maxOf(src.width, src.height)
        val b = if (s < 1f) android.graphics.Bitmap.createScaledBitmap(src, (src.width * s).toInt(), (src.height * s).toInt(), true) else src
        file(ctx, id).outputStream().use { b.compress(android.graphics.Bitmap.CompressFormat.JPEG, 85, it) }
        true
    }.getOrDefault(false)
}

@Composable
private fun LocalPhoto(f: File, version: Int, modifier: Modifier) {
    val bmp = remember(f.path, version) { android.graphics.BitmapFactory.decodeFile(f.path)?.asImageBitmap() }
    if (bmp != null) Image(bmp, null, contentScale = ContentScale.Crop, modifier = modifier)
}

/** Üretim kartı: fotoğraf ekle/gör. */
@Composable
fun OutputPhotoRow(o: Output, version: Int, onPick: () -> Unit) {
    val ctx = LocalContext.current
    if (OutputPhotos.has(ctx, o.id)) {
        LocalPhoto(OutputPhotos.file(ctx, o.id), version, Modifier.fillMaxWidth().aspectRatio(4f / 3f).padding(top = 8.dp).clip(RoundedCornerShape(14.dp)))
    }
    TextAction(if (OutputPhotos.has(ctx, o.id)) "Fotoğrafı değiştir" else "📷 Fotoğraf ekle", onPick, color = G.textSecondary)
}

/** İlk ve son fotoğraflı üretim yan yana. */
@Composable
fun BeforeAfter(outs: List<Output>, version: Int) {
    val ctx = LocalContext.current
    val withPhoto = outs.filter { OutputPhotos.has(ctx, it.id) }.sortedBy { it.date }
    if (withPhoto.size < 2) return
    val a = withPhoto.first(); val b = withPhoto.last()
    GlassCard {
        Text("ÖNCE / SONRA", style = MaterialTheme.typography.labelSmall, color = G.lavender)
        Row(Modifier.padding(top = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf(a, b).forEach { o ->
                Column(Modifier.weight(1f)) {
                    LocalPhoto(OutputPhotos.file(ctx, o.id), version, Modifier.fillMaxWidth().aspectRatio(3f / 4f).clip(RoundedCornerShape(12.dp)))
                    Text(o.date.trShort(), style = MaterialTheme.typography.labelSmall, color = G.textSecondary, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 4.dp))
                }
            }
        }
        Text("${java.time.temporal.ChronoUnit.DAYS.between(a.date, b.date)} gün · ${withPhoto.size} fotoğraflı eser", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 6.dp))
    }
}

/** Galeri için ortak fotoğraf seçici durumu. */
@Composable
fun rememberOutputPhotoPicker(onDone: () -> Unit): (String) -> Unit {
    val ctx = LocalContext.current
    var target by remember { mutableStateOf<String?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        val id = target
        if (uri != null && id != null && OutputPhotos.set(ctx, id, uri)) onDone()
        target = null
    }
    return { id -> target = id; picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
}

// ============================================================================================
// Haftalık rapor: sorumluluk ortağı ve görsel
// ============================================================================================

fun reportText(r: WeekReport): String {
    val pct = r.avgScore?.let { "%${(it * 100).roundToInt()}" } ?: "—"
    return buildString {
        appendLine("Gelisio · ${r.start.trShort()}–${r.end.trShort()} haftalık özet")
        appendLine("O kişi skoru: $pct" + (r.prevScore?.let { " (geçen hafta %${(it * 100).roundToInt()})" } ?: ""))
        r.weight?.let { w -> appendLine("Kilo ort.: ${"%.1f".format(w).replace('.', ',')}" + (r.weightPrev?.let { " (${"%+.1f".format(w - it).replace('.', ',')})" } ?: "")) }
        if (r.stepsAvg > 0) appendLine("Adım ort.: ${r.stepsAvg}")
        appendLine("Dil: ${r.langMin} dk · Hareket: ${r.routineDays} gün")
        if (r.missed.isNotEmpty()) appendLine("En çok kaçırdığım: " + r.missed.joinToString(", ") { it.title })
        r.suggestion?.let { appendLine("Gelecek hafta: ${it.text}") }
    }.trim()
}

@Composable
fun PartnerShare(r: WeekReport) {
    val ctx = LocalContext.current
    val settings by Store.settings.collectAsState()
    val phone = settings["partnerPhone"]?.toString().orEmpty()
    val name = settings["partnerName"]?.toString().orEmpty()
    var edit by remember { mutableStateOf(false) }
    var n by remember(name) { mutableStateOf(name) }
    var p by remember(phone) { mutableStateOf(phone) }
    GlassCard {
        Text("SORUMLULUK ORTAĞI", style = MaterialTheme.typography.labelSmall, color = G.lavender)
        Text(
            if (name.isBlank()) "Haftalık özetini her pazar biriyle paylaş. Biri bakıyorsa söz tutmak kolaylaşır."
            else "$name · özet WhatsApp'tan gider",
            style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 4.dp),
        )
        if (edit || name.isBlank()) {
            GlassField(n, { n = it }, label = "Ad")
            Spacer(Modifier.height(6.dp))
            GlassField(p, { p = it }, label = "WhatsApp numarası", placeholder = "905xx…")
            TextAction("Kaydet", { Store.setSetting("partnerName", n.trim()); Store.setSetting("partnerPhone", p.filter { it.isDigit() }); edit = false })
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 8.dp)) {
                PrimaryButton("$name'e gönder", {
                    val text = reportText(r)
                    val i = Intent(Intent.ACTION_VIEW, Uri.parse("https://wa.me/$phone?text=" + Uri.encode(text)))
                    runCatching { ctx.startActivity(i) }.onFailure {
                        ctx.startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), "Paylaş"))
                    }
                }, Modifier.weight(1f))
                GlassButton("Düzenle", { edit = true }, Modifier.weight(0.6f))
            }
        }
    }
}

/** Raporu görsel olarak paylaşır (PNG, telefonda çizilir). */
fun shareReportImage(ctx: Context, r: WeekReport) {
    val w = 1080; val h = 1350
    val bmp = android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888)
    val c = android.graphics.Canvas(bmp)
    val bg = android.graphics.Paint().apply {
        shader = android.graphics.LinearGradient(0f, 0f, w.toFloat(), h.toFloat(), 0xFF3A0A16.toInt(), 0xFF120407.toInt(), android.graphics.Shader.TileMode.CLAMP)
    }
    c.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bg)
    fun paint(size: Float, color: Int, bold: Boolean = false) = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
        textSize = size; this.color = color; typeface = if (bold) android.graphics.Typeface.DEFAULT_BOLD else android.graphics.Typeface.DEFAULT
    }
    var y = 140f
    c.drawText("Gelisio · haftalık rapor", 80f, y, paint(44f, 0xFFE8B4C0.toInt(), true)); y += 60f
    c.drawText("${r.start.trShort()} – ${r.end.trShort()}", 80f, y, paint(36f, 0xB3FFFFFF.toInt())); y += 200f
    val pct = r.avgScore?.let { "%${(it * 100).roundToInt()}" } ?: "—"
    c.drawText(pct, 80f, y, paint(220f, 0xFFFFFFFF.toInt(), true)); y += 60f
    c.drawText("O kişi skoru" + (r.prevScore?.let { "  ·  geçen hafta %${(it * 100).roundToInt()}" } ?: ""), 80f, y, paint(38f, 0xCCFFFFFF.toInt())); y += 110f
    val rows = listOf(
        "Kilo ort." to (r.weight?.let { "%.1f kg".format(it).replace('.', ',') } ?: "—"),
        "Adım ort." to (if (r.stepsAvg > 0) "%,d".format(r.stepsAvg).replace(',', '.') else "—"),
        "Dil" to "${r.langMin} dk",
        "Hareket" to "${r.routineDays} gün",
        "Protein" to "${r.proteinDays}/7 gün",
    )
    rows.forEach { (k, v) ->
        c.drawText(k, 80f, y, paint(40f, 0xB3FFFFFF.toInt()))
        val pv = paint(44f, 0xFFFFFFFF.toInt(), true)
        c.drawText(v, w - 80f - pv.measureText(v), y, pv)
        y += 80f
    }
    if (r.missed.isNotEmpty()) {
        y += 30f
        c.drawText("En çok kaçırılan", 80f, y, paint(36f, 0xFFE8B4C0.toInt(), true)); y += 56f
        r.missed.take(3).forEach { m -> c.drawText("• ${m.title.take(40)}", 80f, y, paint(36f, 0xDDFFFFFF.toInt())); y += 52f }
    }
    val f = File(ctx.cacheDir, "share").apply { mkdirs() }.let { File(it, "gelisio-rapor.png") }
    f.outputStream().use { bmp.compress(android.graphics.Bitmap.CompressFormat.PNG, 100, it) }
    val uri = androidx.core.content.FileProvider.getUriForFile(ctx, "${ctx.packageName}.files", f)
    ctx.startActivity(Intent.createChooser(
        Intent(Intent.ACTION_SEND).setType("image/png").putExtra(Intent.EXTRA_STREAM, uri).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION),
        "Raporu paylaş",
    ))
}

// ============================================================================================
// Ben: aylık / yıllık geri dönüş
// ============================================================================================

@Composable
fun RetroScreen() {
    val habits by Store.habits.collectAsState()
    val logs by Store.logIndex.collectAsState()
    val stds by Store.standards.collectAsState()
    val sidx by Store.stdIndex.collectAsState()
    val sessions by Store.sessions.collectAsState()
    val langs by Store.langLogs.collectAsState()
    val weights by Store.weights.collectAsState()
    val bodyDays by Store.bodyDays.collectAsState()
    val today = LocalDate.now()
    val months = remember(habits, logs, stds, sidx, sessions, langs, weights) {
        (11 downTo 0).map { back ->
            val ym = YearMonth.now().minusMonths(back.toLong())
            val from = ym.atDay(1); val to = minOf(ym.atEndOfMonth(), today)
            val scores = generateSequence(from) { it.plusDays(1) }.takeWhile { !it.isAfter(to) }
                .mapNotNull { dayScore(it, habits, logs, stds, sidx).pct }.toList()
            val deep = sessions.filter {
                val d = Instant.ofEpochMilli(it.startMillis).atZone(ZoneId.systemDefault()).toLocalDate()
                !d.isBefore(from) && !d.isAfter(to)
            }.sumOf { it.minutes } / 60.0
            val lang = langs.filter { !it.date.isBefore(from) && !it.date.isAfter(to) }.sumOf { it.minutes }
            val w = weights.filter { !it.date.isBefore(from) && !it.date.isAfter(to) }.map { it.kg }
            Retro(ym, if (scores.isEmpty()) null else scores.average(), deep, lang, w.lastOrNull(), w.firstOrNull())
        }
    }
    val last4 = remember(habits, logs, stds, sidx, weights, bodyDays, langs) {
        (0..3).map { weekReport(today.minusWeeks(it.toLong()), today, habits, logs, stds, sidx, weights, bodyDays, langs) }
    }
    val missedAgg = last4.flatMap { it.missed }.groupBy { it.title }.mapValues { (_, l) -> l.map { it.rate }.average() }
        .entries.sortedBy { it.value }.take(3)
    val withScore = months.filter { it.score != null }

    SubPage("Geri dönüş", subtitle = "Son 12 ay") {
        if (withScore.isEmpty()) {
            GlassCard { Text("Henüz yeterli veri yok.", style = MaterialTheme.typography.bodyMedium) }
            return@SubPage
        }
        GlassCard(strong = true) {
            Text("O KİŞİ SKORU · AY AY", style = MaterialTheme.typography.labelSmall, color = G.lavender)
            Spacer(Modifier.height(8.dp))
            Bars(withScore.map { (it.score ?: 0.0) * 100 }, withScore.map { it.ym.month.getDisplayName(java.time.format.TextStyle.SHORT, TRL).take(3) }, target = 80.0)
            val best = withScore.maxBy { it.score!! }
            Text("En iyi ay: ${best.ym.format(DateTimeFormatter.ofPattern("MMMM yyyy", TRL))} · %${((best.score ?: 0.0) * 100).roundToInt()}",
                style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 6.dp))
        }
        SectionTitle("Ay ay")
        GlassCard(padding = 10.dp) {
            months.reversed().filter { it.score != null || it.deep > 0 || it.lang > 0 }.forEachIndexed { i, m ->
                if (i > 0) Divider()
                Column(Modifier.padding(8.dp)) {
                    Text(m.ym.format(DateTimeFormatter.ofPattern("MMMM yyyy", TRL)), style = MaterialTheme.typography.titleSmall)
                    Text(
                        listOfNotNull(
                            m.score?.let { "skor %${(it * 100).roundToInt()}" },
                            if (m.deep > 0) "derin ${"%.0f".format(m.deep)} sa" else null,
                            if (m.lang > 0) "dil ${m.lang} dk" else null,
                            if (m.wEnd != null && m.wStart != null) "kilo ${"%+.1f".format(m.wEnd - m.wStart).replace('.', ',')}" else null,
                        ).joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
        if (missedAgg.isNotEmpty()) {
            SectionTitle("Son 4 haftada en çok bozulanlar")
            GlassCard {
                missedAgg.forEach { (t, r) ->
                    Row(Modifier.padding(vertical = 4.dp)) {
                        Text(t, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        Text("%${(r * 100).roundToInt()}", style = MaterialTheme.typography.titleSmall, color = if (r < 0.5) G.warning else G.text)
                    }
                }
                Text("Bunlardan birini küçült: kolay olan yapılır.", style = MaterialTheme.typography.bodySmall, color = G.textSecondary)
            }
        }
    }
}

private data class Retro(val ym: YearMonth, val score: Double?, val deep: Double, val lang: Int, val wEnd: Double?, val wStart: Double?)

// ============================================================================================
// Osmanlıca harf ve kelime alıştırması
// ============================================================================================

/** Harf (yalın biçim) → adı ve Türkçe karşılığı. */
private val OTTOMAN_LETTERS = listOf(
    "ا" to "elif · a, e", "ب" to "be · b", "پ" to "pe · p", "ت" to "te · t", "ث" to "se · s", "ج" to "cim · c",
    "چ" to "çim · ç", "ح" to "ha · h", "خ" to "hı · h", "د" to "dal · d", "ذ" to "zel · z", "ر" to "re · r",
    "ز" to "ze · z", "ژ" to "je · j", "س" to "sin · s", "ش" to "şın · ş", "ص" to "sad · s", "ض" to "dad · z, d",
    "ط" to "tı · t", "ظ" to "zı · z", "ع" to "ayın · ʿ", "غ" to "gayın · ğ, g", "ف" to "fe · f", "ق" to "kaf · k",
    "ك" to "kef · k, g, n", "گ" to "gef · g", "ڭ" to "nef · n", "ل" to "lam · l", "م" to "mim · m", "ن" to "nun · n",
    "و" to "vav · v, o, ö, u, ü", "ه" to "he · h, e, a", "ی" to "ye · y, ı, i",
)

/** Sık kelimeler: yazılış → okunuş. */
private val OTTOMAN_WORDS = listOf(
    "كتاب" to "kitap", "قلم" to "kalem", "عشق" to "aşk", "دوست" to "dost", "باش" to "baş", "كون" to "gün",
    "قیز" to "kız", "صو" to "su", "اكمك" to "ekmek", "كوز" to "göz", "ال" to "el", "او" to "ev", "ایش" to "iş",
    "یول" to "yol", "دل" to "dil", "قلب" to "kalb", "حیات" to "hayat", "زمان" to "zaman", "دولت" to "devlet", "ملت" to "millet",
)

@Composable
fun OttomanScreen() {
    var mode by rememberSaveable { mutableStateOf("harf") }
    var round by remember { mutableIntStateOf(0) }
    var score by remember { mutableIntStateOf(0) }
    var total by remember { mutableIntStateOf(0) }
    var answered by remember { mutableStateOf<String?>(null) }
    val started = remember { System.currentTimeMillis() }
    val pool = if (mode == "harf") OTTOMAN_LETTERS else OTTOMAN_WORDS
    val q = remember(round, mode) { pool.random() }
    val choices = remember(round, mode) { (pool.filter { it != q }.shuffled().take(3) + q).shuffled() }

    fun finish() {
        val mins = ((System.currentTimeMillis() - started) / 60_000).toInt()
        if (total > 0 && mins >= 1) Store.addLangLog(LangLog(lang = "ot", date = LocalDate.now(), minutes = mins, kind = "harf"))
        Nav.pop()
    }

    SubPage("Osmanlıca alıştırma", subtitle = if (total > 0) "$score / $total doğru" else "Harfi ya da kelimeyi tanı") {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Chip("Harfler", mode == "harf", { mode = "harf"; answered = null; round++ })
            Chip("Kelimeler", mode == "kelime", { mode = "kelime"; answered = null; round++ })
        }
        GlassCard(strong = true) {
            Text(q.first, style = MaterialTheme.typography.displayLarge, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp))
            Text(if (mode == "harf") "Bu harf hangisi?" else "Nasıl okunur?", style = MaterialTheme.typography.bodySmall, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth())
        }
        choices.forEach { c ->
            val shown = answered != null
            val color = when {
                !shown -> G.text
                c == q -> G.mint
                c.second == answered -> G.critical
                else -> G.textSecondary
            }
            GlassButton(c.second, {
                if (answered == null) {
                    answered = c.second; total++
                    if (c == q) score++
                }
            }, Modifier.fillMaxWidth(), color = color)
        }
        if (answered != null) PrimaryButton("Sonraki", { answered = null; round++ }, Modifier.fillMaxWidth(), icon = GelisioIcons.forward)
        if (mode == "harf") {
            SectionTitle("Alfabe")
            GlassCard {
                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OTTOMAN_LETTERS.forEach { (l, n) ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(l, style = MaterialTheme.typography.headlineSmall)
                            Text(n.substringBefore(" ·"), style = MaterialTheme.typography.labelSmall, color = G.textSecondary)
                        }
                    }
                }
                Text("Harflerin çoğu kelime içinde bitişik yazılınca biçim değiştirir; burada yalın biçimleri var.", style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 8.dp))
            }
        }
        TextAction("Bitir", { finish() }, color = G.textSecondary)
    }
}

// ============================================================================================
// Ben: konuma göre hatırlatıcılar
// ============================================================================================

@Composable
fun PlacesScreen() {
    val ctx = LocalContext.current
    var tick by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { tick++; Places.register(ctx) }
    val fine = remember(tick) { Places.fineGranted(ctx) }
    val bg = remember(tick) { Places.backgroundGranted(ctx) }
    var home by remember(tick) { mutableStateOf(Places.home(ctx)) }
    var list by remember(tick) { mutableStateOf(Places.reminders(ctx)) }
    var text by rememberSaveable { mutableStateOf("") }
    var onEnter by rememberSaveable { mutableStateOf(true) }
    val finePerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { tick++ }
    val bgPerm = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { tick++ }

    SubPage("Konum hatırlatıcıları", subtitle = "Eve gelince ya da evden çıkınca") {
        GlassCard {
            Text("Ev konumu yalnızca telefonunda saklanır. 200 metrelik alana girince ya da çıkınca hatırlatır.", style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(8.dp))
            when {
                !fine -> GlassButton("Konum izni ver", { finePerm.launch(Manifest.permission.ACCESS_FINE_LOCATION) }, Modifier.fillMaxWidth())
                !bg && Build.VERSION.SDK_INT >= 29 -> {
                    Text("Arka planda çalışması için konum iznini \"Her zaman izin ver\" yap.", style = MaterialTheme.typography.bodySmall, color = G.warning)
                    GlassButton("Her zaman izin ver", { bgPerm.launch(Manifest.permission.ACCESS_BACKGROUND_LOCATION) }, Modifier.fillMaxWidth().padding(top = 6.dp))
                }
                else -> {
                    Text(if (home != null) "Ev konumu kayıtlı ✓" else "Ev konumu yok", style = MaterialTheme.typography.titleSmall, color = if (home != null) G.mint else G.text)
                    GlassButton("Şu an evdeyim: konumu kaydet", {
                        Places.setHereAsHome(ctx) { ok -> Nav.toast(if (ok) "Ev konumu kaydedildi" else "Konum alınamadı"); tick++ }
                    }, Modifier.fillMaxWidth().padding(top = 6.dp))
                }
            }
        }
        SectionTitle("Hatırlatıcı ekle")
        GlassCard {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Chip("Eve gelince", onEnter, { onEnter = true })
                Chip("Evden çıkınca", !onEnter, { onEnter = false })
            }
            Spacer(Modifier.height(8.dp))
            GlassField(text, { text = it }, placeholder = if (onEnter) "ör. Üstünü değiştir, 10 dk yürüyüşe çık" else "ör. Su şişesi, kulaklık, anahtar")
            Spacer(Modifier.height(8.dp))
            PrimaryButton("Ekle", {
                list = list + Places.Reminder(System.currentTimeMillis().toString(), text.trim(), onEnter)
                Places.saveReminders(ctx, list); text = ""
            }, Modifier.fillMaxWidth(), enabled = text.isNotBlank())
        }
        listOf(true to "Eve gelince", false to "Evden çıkınca").forEach { (enter, title) ->
            val l = list.filter { it.onEnter == enter }
            if (l.isEmpty()) return@forEach
            SectionTitle(title)
            GlassCard(padding = 10.dp) {
                l.forEachIndexed { i, r ->
                    if (i > 0) Divider()
                    Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text(r.text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        TextAction("Sil", { list = list - r; Places.saveReminders(ctx, list) }, color = G.textTertiary)
                    }
                }
            }
        }
    }
}
