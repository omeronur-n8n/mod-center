package com.omeronur.gelisio.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omeronur.gelisio.data.Store
import com.omeronur.gelisio.data.StudyPlan
import com.omeronur.gelisio.ui.Nav
import com.omeronur.gelisio.ui.Screen
import com.omeronur.gelisio.ui.SubPage
import com.omeronur.gelisio.ui.components.Chip
import com.omeronur.gelisio.ui.components.GIcon
import com.omeronur.gelisio.ui.components.GlassCard
import com.omeronur.gelisio.ui.components.ProgressRing
import com.omeronur.gelisio.ui.components.SectionTitle
import com.omeronur.gelisio.ui.components.Tag
import com.omeronur.gelisio.ui.components.trShort
import com.omeronur.gelisio.ui.icons.GelisioIcons
import com.omeronur.gelisio.ui.theme.G
import java.time.LocalDate

private fun langName(l: String) = if (l == "ru") "Rusça" else "İngilizce"
private fun weekSpan(w: StudyPlan.Week) = "${w.from.trShort()} – ${w.to.trShort()}"

/** Tek madde: işaret kutusu + metin; dokununca tamamlanır/geri alınır. */
@Composable
fun PlanItemRow(item: StudyPlan.Item, done: Boolean, settings: Map<String, Any?>) {
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable { StudyPlan.toggle(settings, item.id) }.padding(vertical = 7.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            Modifier.padding(top = 1.dp).size(22.dp).clip(RoundedCornerShape(7.dp))
                .background(if (done) G.mint else G.glass)
                .border(1.5.dp, if (done) G.mint else G.textTertiary, RoundedCornerShape(7.dp)),
            contentAlignment = Alignment.Center,
        ) { if (done) GIcon(GelisioIcons.check, size = 13.sp, color = G.onAccent) }
        Spacer(Modifier.width(12.dp))
        Text(
            item.text, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f),
            color = if (done) G.textTertiary else G.text, textDecoration = if (done) TextDecoration.LineThrough else null,
        )
    }
}

@Composable
private fun WeekCard(w: StudyPlan.Week, p: StudyPlan.Phase, settings: Map<String, Any?>, now: Int?, open: Boolean, onToggle: () -> Unit) {
    val dn = StudyPlan.done(settings)
    val c = w.items.count { it.id in dn }
    val isNow = now == w.n
    val late = now != null && w.n < now && c < w.items.size
    GlassCard(strong = isNow) {
        Row(Modifier.fillMaxWidth().clickable(onClick = onToggle), verticalAlignment = Alignment.CenterVertically) {
            ProgressRing(c.toFloat() / w.items.size, diameter = 44.dp, strokeWidth = 4.dp) {
                Text("$c/${w.items.size}", style = MaterialTheme.typography.labelSmall)
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text("${w.n}. hafta", style = MaterialTheme.typography.titleMedium)
                Text(weekSpan(w), style = MaterialTheme.typography.bodySmall)
            }
            if (isNow) Tag("bu hafta", G.mint) else if (late) Tag("geride ${w.items.size - c}", G.warning) else if (c == w.items.size) Tag("bitti", G.mint)
            Spacer(Modifier.width(6.dp))
            GIcon(if (open) GelisioIcons.down else GelisioIcons.forward, size = 16.sp, color = G.textSecondary)
        }
        if (open) listOf("ru" to p.ruTitle, "en" to p.enTitle).forEach { (l, t) ->
            Spacer(Modifier.height(10.dp))
            Text("${if (l == "ru") "🇷🇺" else "🇬🇧"} ${langName(l)} · $t", style = MaterialTheme.typography.labelMedium, color = G.lavender)
            w.of(l).forEach { PlanItemRow(it, it.id in dn, settings) }
        }
    }
}

@Composable
fun StudyPlanScreen() {
    val today = LocalDate.now()
    val settings by Store.settings.collectAsState()
    val dn = StudyPlan.done(settings)
    val now = StudyPlan.weekNo(today)
    var opened by rememberSaveable { mutableStateOf(setOf((now ?: 1).coerceIn(1, StudyPlan.WEEKS.size))) }
    val total = StudyPlan.ALL.size
    val doneN = StudyPlan.ALL.count { it.id in dn }
    val sub = when {
        now == null -> "${StudyPlan.START.trShort()}'da başlıyor"
        now > StudyPlan.WEEKS.size -> "Plan bitti · $doneN/$total"
        else -> "$now. hafta · $doneN/$total madde"
    }
    SubPage("Dil planı · ${StudyPlan.WEEKS.size} hafta", subtitle = sub) {
        GlassCard(strong = true) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ProgressRing(doneN.toFloat() / total, diameter = 64.dp, strokeWidth = 6.dp) {
                    Text("%${doneN * 100 / total}", style = MaterialTheme.typography.titleSmall)
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text("Rusça + İngilizce · KTO heyetine hazırlık", style = MaterialTheme.typography.titleMedium)
                    Text("Rusça ${StudyPlan.ALL.count { it.lang == "ru" && it.id in dn }}/${StudyPlan.ALL.count { it.lang == "ru" }} · İngilizce ${StudyPlan.ALL.count { it.lang == "en" && it.id in dn }}/${StudyPlan.ALL.count { it.lang == "en" }}", style = MaterialTheme.typography.bodySmall)
                    val od = StudyPlan.overdue(settings, today)
                    if (od > 0) Text("Önceki haftalardan $od madde geride", style = MaterialTheme.typography.labelSmall, color = G.warning)
                }
            }
        }
        StudyPlan.PHASES.forEach { p ->
            SectionTitle("${p.n}. aşama · ${p.title}")
            Text("${p.span} · ${p.focus}", style = MaterialTheme.typography.bodySmall, color = G.textSecondary, modifier = Modifier.padding(horizontal = 4.dp))
            p.weeks.forEach { w ->
                WeekCard(w, p, settings, now, w.n in opened) { opened = if (w.n in opened) opened - w.n else opened + w.n }
            }
        }
        Spacer(Modifier.height(8.dp))
        Text("İşaretler hesabına kaydedilir; telefon ve bilgisayarda aynı görünür.", style = MaterialTheme.typography.labelSmall, color = G.textTertiary, modifier = Modifier.padding(horizontal = 4.dp))
    }
}

/** Bugün ekranı ve Diller için: bu haftanın açık maddeleri. */
@Composable
fun StudyPlanTodayCard(lang: String? = null) {
    val today = LocalDate.now()
    val settings by Store.settings.collectAsState()
    val w = StudyPlan.current(today) ?: return
    val dn = StudyPlan.done(settings)
    val items = if (lang == null) w.items else w.of(lang)
    if (items.isEmpty()) return
    val c = items.count { it.id in dn }
    val od = if (lang == null) StudyPlan.overdue(settings, today) else 0
    GlassCard(onClick = { Nav.push(Screen.StudyPlan) }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Dil planı · ${w.n}. hafta" + if (lang != null) " · ${langName(lang)}" else "", style = MaterialTheme.typography.titleMedium)
                Text("${weekSpan(w)} · $c/${items.size} tamam" + if (od > 0) " · $od geride" else "", style = MaterialTheme.typography.bodySmall, color = if (od > 0) G.warning else G.textSecondary)
            }
            GIcon(GelisioIcons.forward, size = 16.sp, color = G.textSecondary)
        }
        val open = items.filter { it.id !in dn }
        if (open.isEmpty()) Text("Bu haftanın maddeleri bitti ✓", style = MaterialTheme.typography.bodySmall, color = G.mint)
        else {
            Spacer(Modifier.height(4.dp))
            open.take(3).forEach { PlanItemRow(it, false, settings) }
            if (open.size > 3) Text("+${open.size - 3} madde daha", style = MaterialTheme.typography.labelSmall, color = G.textTertiary)
        }
    }
}
