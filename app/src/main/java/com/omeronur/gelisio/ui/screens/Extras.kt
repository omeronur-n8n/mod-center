package com.omeronur.gelisio.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import com.omeronur.gelisio.data.Closing
import com.omeronur.gelisio.data.Decision
import com.omeronur.gelisio.data.Pitch
import com.omeronur.gelisio.data.Store
import com.omeronur.gelisio.data.parseTime
import com.omeronur.gelisio.data.weekStart
import com.omeronur.gelisio.focus.ScreenTime
import com.omeronur.gelisio.ui.Nav
import com.omeronur.gelisio.ui.Screen
import com.omeronur.gelisio.ui.SubPage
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
import java.time.LocalDate
import java.time.LocalTime

// ============================================================================================
// Bugün: öncelik, akşam kapanışı, ekran süresi, vadesi gelen kararlar
// ============================================================================================

/** Bugünün tek önceliği (dün akşam seçildi); yoksa buradan yazılır. */
@Composable
fun PriorityCard() {
    val today = LocalDate.now()
    val days by Store.days.collectAsState()
    val p = days[today]?.priority.orEmpty()
    var editing by remember { mutableStateOf(false) }
    var text by remember(p) { mutableStateOf(p) }
    GlassCard(strong = p.isNotBlank()) {
        Text("BUGÜNÜN TEK ÖNCELİĞİ", style = MaterialTheme.typography.labelSmall, color = G.lavender)
        if (editing || p.isBlank()) {
            Spacer(Modifier.height(6.dp))
            GlassField(text, { text = it }, placeholder = "Bugün tek bir şey yapsan ne olurdu?")
            Spacer(Modifier.height(8.dp))
            PrimaryButton("Kaydet", { Store.setPriority(today, text); editing = false }, Modifier.fillMaxWidth(), enabled = text.isNotBlank())
        } else {
            Text(p, style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 4.dp))
            TextAction("Değiştir", { editing = true }, color = G.textSecondary)
        }
    }
}

/** Akşam kapanışı: akşam saatinden 1 saat önce görünür; 3 soru, 2 dakika. */
@Composable
fun ClosingCard() {
    val today = LocalDate.now()
    val profile by Store.profile.collectAsState()
    val days by Store.days.collectAsState()
    val evening = parseTime(profile.eveningTime) ?: LocalTime.of(21, 0)
    val visible = LocalTime.now().isAfter(evening.minusHours(1))
    val existing = days[today]?.closing ?: Closing()
    val done = existing.top.isNotBlank() || existing.good.isNotBlank()
    var open by rememberSaveable { mutableStateOf(false) }
    var good by remember(existing) { mutableStateOf(existing.good) }
    var bad by remember(existing) { mutableStateOf(existing.bad) }
    var top by remember(existing) { mutableStateOf(existing.top) }
    if (!visible && !done) return

    GlassCard(strong = !done) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(if (done) "Gün kapandı" else "Günü kapat · 2 dk", style = MaterialTheme.typography.titleMedium)
                Text(
                    if (done) "Yarının önceliği: ${existing.top.ifBlank { "—" }}" else "Ne iyi gitti, ne aksadı, yarın tek şey ne?",
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            TextAction(if (open) "Kapat" else if (done) "Düzenle" else "Başla", { open = !open })
        }
        if (open) {
            Spacer(Modifier.height(10.dp))
            GlassField(good, { good = it }, label = "Bugün ne iyi gitti?", singleLine = false)
            Spacer(Modifier.height(8.dp))
            GlassField(bad, { bad = it }, label = "Ne aksadı? (suçlama değil, sebep)", singleLine = false)
            Spacer(Modifier.height(8.dp))
            GlassField(top, { top = it }, label = "Yarının tek önceliği", placeholder = "Sabah brifinginin ilk satırı olur")
            Spacer(Modifier.height(10.dp))
            PrimaryButton("Günü kapat", {
                Store.saveClosing(today, Closing(good, bad, top))
                open = false
                Nav.toast("Yarın: ${top.ifBlank { "öncelik yok" }}")
            }, Modifier.fillMaxWidth(), icon = GelisioIcons.check)
        }
    }
}

/** Ekran süresi: dikkat dağıtan uygulamalar vs bugünkü derin çalışma. */
@Composable
fun ScreenTimeCard() {
    val ctx = LocalContext.current
    val sessions by Store.sessions.collectAsState()
    var tick by remember { mutableIntStateOf(0) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { tick++ }
    val granted = remember(tick) { ScreenTime.granted(ctx) }
    val day = remember(tick, granted) { if (granted) runCatching { ScreenTime.today(ctx) }.getOrNull() else null }
    val today = LocalDate.now()
    val deep = sessions.filter {
        java.time.Instant.ofEpochMilli(it.startMillis).atZone(java.time.ZoneId.systemDefault()).toLocalDate() == today
    }.sumOf { it.minutes }

    GlassCard {
        Text("DİKKAT · BUGÜN", style = MaterialTheme.typography.labelSmall, color = G.lavender)
        if (!granted) {
            Text("Ekran süreni görmek için kullanım erişimi ver.", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 4.dp))
            TextAction("İzin ver", { ctx.startActivity(ScreenTime.settingsIntent()) })
            return@GlassCard
        }
        val d = day ?: return@GlassCard
        Row(Modifier.padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            Column {
                Text(fmtMin(d.distractMin), style = MaterialTheme.typography.headlineSmall, color = if (d.distractMin > deep) G.critical else G.text)
                Text("dikkat dağıtan", style = MaterialTheme.typography.bodySmall)
            }
            Column {
                Text(fmtMin(deep), style = MaterialTheme.typography.headlineSmall, color = G.mint)
                Text("derin çalışma", style = MaterialTheme.typography.bodySmall)
            }
            Column {
                Text("${d.pickups}", style = MaterialTheme.typography.headlineSmall)
                Text("kilit açma", style = MaterialTheme.typography.bodySmall)
            }
        }
        if (d.top.isNotEmpty()) {
            Text(d.top.joinToString(" · ") { "${it.first} ${fmtMin(it.second)}" }, style = MaterialTheme.typography.bodySmall,
                color = G.textSecondary, modifier = Modifier.padding(top = 6.dp))
        }
        if (d.distractMin > deep && d.distractMin >= 30) {
            Text("Bugün dikkatine, ürettiğinden fazla zaman verdin.", style = MaterialTheme.typography.bodySmall, color = G.warning, modifier = Modifier.padding(top = 4.dp))
        }
    }
}

private fun fmtMin(m: Int) = if (m >= 60) "${m / 60} sa ${m % 60} dk" else "$m dk"

/** Vadesi gelen kararlar: "nasıl sonuçlandı?" */
@Composable
fun DecisionsDueCard() {
    val decisions by Store.decisions.collectAsState()
    val due = decisions.filter { it.outcome.isBlank() && !it.reviewAt.isAfter(LocalDate.now()) }
    if (due.isEmpty()) return
    GlassCard(strong = true, onClick = { Nav.push(Screen.Decisions) }) {
        Text("Karar gözden geçirme · ${due.size}", style = MaterialTheme.typography.titleMedium)
        Text("“${due.first().title}” nasıl sonuçlandı? Beklentinle karşılaştır.", style = MaterialTheme.typography.bodySmall)
    }
}

// ============================================================================================
// Karar günlüğü
// ============================================================================================

@Composable
fun DecisionsScreen() {
    val decisions by Store.decisions.collectAsState()
    var adding by rememberSaveable { mutableStateOf(false) }
    var title by rememberSaveable { mutableStateOf("") }
    var why by rememberSaveable { mutableStateOf("") }
    var expect by rememberSaveable { mutableStateOf("") }
    var days by rememberSaveable { mutableIntStateOf(30) }
    var reviewing by remember { mutableStateOf<Decision?>(null) }
    val today = LocalDate.now()

    SubPage("Karar günlüğü", subtitle = "Beklentini yaz, sonucu karşılaştır, örüntüyü gör") {
        val closed = decisions.filter { it.outcome.isNotBlank() }
        if (closed.size >= 3) {
            val good = closed.count { it.outcome == "good" }
            GlassCard {
                Text("İsabet: %${good * 100 / closed.size}", style = MaterialTheme.typography.headlineSmall)
                Text("${closed.size} karardan $good tanesi beklendiği gibi ya da daha iyi sonuçlandı.", style = MaterialTheme.typography.bodySmall)
            }
        }
        if (!adding) {
            PrimaryButton("Karar ekle", { adding = true }, Modifier.fillMaxWidth(), icon = GelisioIcons.add)
        } else {
            GlassCard {
                GlassField(title, { title = it }, label = "Karar", placeholder = "ör. Fiyatı 230.000 TL'ye çıkarıyorum")
                Spacer(Modifier.height(8.dp))
                GlassField(why, { why = it }, label = "Neden? (hangi bilgiyle)", singleLine = false)
                Spacer(Modifier.height(8.dp))
                GlassField(expect, { expect = it }, label = "Ne olmasını bekliyorsun?", singleLine = false)
                Spacer(Modifier.height(8.dp))
                Text("Ne zaman gözden geçirilsin", style = MaterialTheme.typography.labelMedium, color = G.textSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(top = 6.dp)) {
                    listOf(7, 30, 90, 180).forEach { d -> Chip(if (d < 30) "$d gün" else "${d / 30} ay", days == d, { days = d }) }
                }
                Spacer(Modifier.height(10.dp))
                PrimaryButton("Kaydet", {
                    Store.saveDecision(Decision(title = title, why = why, expect = expect, reviewAt = today.plusDays(days.toLong())))
                    title = ""; why = ""; expect = ""; adding = false
                    Nav.toast("Karar kaydedildi; $days gün sonra soracağım")
                }, Modifier.fillMaxWidth(), enabled = title.isNotBlank())
            }
        }

        val open = decisions.filter { it.outcome.isBlank() }
        if (open.isNotEmpty()) SectionTitle("Açık kararlar")
        open.forEach { d ->
            val due = !d.reviewAt.isAfter(today)
            GlassCard(strong = due, onClick = { reviewing = d }) {
                Text(d.title, style = MaterialTheme.typography.titleMedium)
                if (d.expect.isNotBlank()) Text("Beklenti: ${d.expect}", style = MaterialTheme.typography.bodySmall)
                Text(
                    if (due) "Gözden geçirme zamanı geldi · dokun" else "${d.date.trShort()} · gözden geçirme ${d.reviewAt.trShort()}",
                    style = MaterialTheme.typography.labelSmall, color = if (due) G.mint else G.textSecondary,
                )
            }
        }
        if (closed.isNotEmpty()) SectionTitle("Sonuçlananlar")
        closed.forEach { d ->
            GlassCard(onClick = { reviewing = d }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(outcomeEmoji(d.outcome), style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.width(10.dp))
                    Column(Modifier.weight(1f)) {
                        Text(d.title, style = MaterialTheme.typography.titleSmall)
                        if (d.lesson.isNotBlank()) Text("Ders: ${d.lesson}", style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
        }
    }

    reviewing?.let { d ->
        var outcome by remember(d) { mutableStateOf(d.outcome) }
        var lesson by remember(d) { mutableStateOf(d.lesson) }
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { reviewing = null },
            containerColor = G.bgTop,
            title = { Text(d.title, color = G.text) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (d.why.isNotBlank()) Text("Neden: ${d.why}", style = MaterialTheme.typography.bodySmall)
                    if (d.expect.isNotBlank()) Text("Beklenti: ${d.expect}", style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Chip("✓ İyi", outcome == "good", { outcome = "good" })
                        Chip("≈ Karışık", outcome == "mixed", { outcome = "mixed" })
                        Chip("✗ Kötü", outcome == "bad", { outcome = "bad" })
                    }
                    GlassField(lesson, { lesson = it }, label = "Ders / ilke", singleLine = false)
                }
            },
            confirmButton = {
                androidx.compose.material3.TextButton(onClick = {
                    Store.saveDecision(d.copy(outcome = outcome, lesson = lesson)); reviewing = null
                }) { Text("Kaydet", color = G.mint) }
            },
            dismissButton = {
                androidx.compose.material3.TextButton(onClick = { Store.deleteDecision(d.id); reviewing = null }) { Text("Sil", color = G.textSecondary) }
            },
        )
    }
}

private fun outcomeEmoji(o: String) = when (o) { "good" -> "✓"; "bad" -> "✗"; else -> "≈" }

// ============================================================================================
// Reddedilme kotası (İş → Hafta)
// ============================================================================================

@Composable
fun PitchCard() {
    val pitches by Store.pitches.collectAsState()
    val settings by Store.settings.collectAsState()
    val target = (settings["pitchTarget"] as? Number)?.toInt() ?: 5
    val today = LocalDate.now()
    val week = pitches.filter { !it.date.isBefore(weekStart(today)) }
    val noCount = week.count { it.result == "no" }
    val yes = week.count { it.result == "yes" }
    var who by remember { mutableStateOf("") }
    var expanded by rememberSaveable { mutableStateOf(false) }

    GlassCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Reddedilme kotası", style = MaterialTheme.typography.titleMedium)
                Text("Bu hafta ${week.size} teklif · $yes evet · $noCount hayır", style = MaterialTheme.typography.bodySmall)
            }
            Text("$noCount/$target", style = MaterialTheme.typography.headlineSmall, color = if (noCount >= target) G.mint else G.text)
        }
        Text("Hedef evet değil, yeterince \"hayır\" duymak: hayır sayısı, yeterince teklif verdiğinin kanıtı.",
            style = MaterialTheme.typography.bodySmall, color = G.textSecondary, modifier = Modifier.padding(top = 4.dp))
        Spacer(Modifier.height(8.dp))
        GlassField(who, { who = it }, placeholder = "Kime / ne teklif ettin? (isteğe bağlı)")
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("no" to "Hayır", "yes" to "Evet", "pending" to "Bekliyor").forEach { (k, l) ->
                GlassButton(l, { Store.savePitch(Pitch(who = who, result = k)); who = "" }, Modifier.weight(1f),
                    color = if (k == "no") G.lavender else if (k == "yes") G.mint else G.text)
            }
        }
        Row(Modifier.padding(top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            Text("Haftalık hayır hedefi", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
            TextAction("−", { if (target > 1) Store.setSetting("pitchTarget", target - 1) })
            Text("$target", style = MaterialTheme.typography.titleSmall)
            TextAction("+", { Store.setSetting("pitchTarget", target + 1) })
            TextAction(if (expanded) "Gizle" else "Liste", { expanded = !expanded }, color = G.textSecondary)
        }
        if (expanded) {
            week.forEach { p ->
                Divider()
                Row(Modifier.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(when (p.result) { "yes" -> "✓"; "no" -> "✗"; else -> "…" }, modifier = Modifier.width(22.dp))
                    Text(p.who.ifBlank { "Teklif" }, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                    if (p.result == "pending") {
                        TextAction("Evet", { Store.savePitch(p.copy(result = "yes")) })
                        TextAction("Hayır", { Store.savePitch(p.copy(result = "no")) }, color = G.lavender)
                    }
                    TextAction("Sil", { Store.deletePitch(p.id) }, color = G.textTertiary)
                }
            }
        }
    }
}
