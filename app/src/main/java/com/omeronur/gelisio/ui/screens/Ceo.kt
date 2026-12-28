package com.omeronur.gelisio.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.omeronur.gelisio.data.Ceo
import com.omeronur.gelisio.data.FUNNEL
import com.omeronur.gelisio.data.KPIS
import com.omeronur.gelisio.data.KPI_CATS
import com.omeronur.gelisio.data.KType
import com.omeronur.gelisio.data.Kpi
import com.omeronur.gelisio.data.KpiDef
import com.omeronur.gelisio.data.LifeInputs
import com.omeronur.gelisio.data.RevenuePlan
import com.omeronur.gelisio.data.Store
import com.omeronur.gelisio.data.dayScore
import com.omeronur.gelisio.data.kpi
import com.omeronur.gelisio.data.kpiDay
import com.omeronur.gelisio.data.kpiReport
import com.omeronur.gelisio.data.overall
import com.omeronur.gelisio.data.weekStart
import com.omeronur.gelisio.ui.Nav
import com.omeronur.gelisio.ui.Page
import com.omeronur.gelisio.ui.Screen
import com.omeronur.gelisio.ui.SubPage
import com.omeronur.gelisio.ui.TabPage
import com.omeronur.gelisio.ui.components.Chip
import com.omeronur.gelisio.ui.components.DateField
import com.omeronur.gelisio.ui.components.Divider
import com.omeronur.gelisio.ui.components.GlassButton
import com.omeronur.gelisio.ui.components.GlassCard
import com.omeronur.gelisio.ui.components.GlassField
import com.omeronur.gelisio.ui.components.IconGlassButton
import com.omeronur.gelisio.ui.components.PrimaryButton
import com.omeronur.gelisio.ui.components.ProgressRing
import com.omeronur.gelisio.ui.components.SectionTitle
import com.omeronur.gelisio.ui.components.Stepper
import com.omeronur.gelisio.ui.components.Tag
import com.omeronur.gelisio.ui.components.TextAction
import com.omeronur.gelisio.ui.components.ToggleRow
import com.omeronur.gelisio.ui.icons.GelisioIcons
import com.omeronur.gelisio.ui.theme.G
import com.omeronur.gelisio.ui.theme.Hue
import java.time.LocalDate
import java.time.YearMonth

private fun money(v: Double) = "%,d".format(v.toLong()).replace(',', '.') + " ₺"

/** Son n günün (bugün hariç) "o kişi" skorları, eskiden yeniye. */
@Composable
fun rememberPastScores(n: Int): List<Float?> {
    val habits by Store.habits.collectAsState()
    val logs by Store.logIndex.collectAsState()
    val stds by Store.standards.collectAsState()
    val sidx by Store.stdIndex.collectAsState()
    val today = LocalDate.now()
    return remember(habits, logs, stds, sidx, today) {
        (n downTo 1).map { dayScore(today.minusDays(it.toLong()), habits, logs, stds, sidx).pct }
    }
}

/* ================= PANO (CEO panosu) ================= */

@Composable
fun PanoTab() {
    val ctx = LocalContext.current
    LaunchedEffect(Unit) { LifeAuto.sync(ctx) }
    val today = LocalDate.now()
    val ym = YearMonth.from(today)
    val i = rememberLifeInputs()
    val settings by Store.settings.collectAsState()
    val kr = remember(i) { kpiReport(ym, today, i) }
    val warnings = remember(i) { Ceo.earlyWarnings(today, i) }
    val season = Ceo.currentSeason(settings, today)
    val plan = Ceo.revenue(settings)
    val monthDates = com.omeronur.gelisio.data.monthDates(ym, today)
    val f = Ceo.funnel(i.life, monthDates)
    val week = Ceo.weekDates(today, today)
    val sessions by Store.sessions.collectAsState()
    val profile by Store.profile.collectAsState()
    val deepH = sessions.filter { it.kind == "deep" && it.date in week }.sumOf { it.minutes } / 60.0
    val bn = Ceo.bottleneck(settings, today)?.let { runCatching { kpi(it) }.getOrNull() }

    TabPage("Pano", subtitle = (season?.let { "${it.theme} · ${it.week(today)}/12. hafta" } ?: "CEO panosu") + " · ${ym.trName()}") {
        // Genel durum
        GlassCard(strong = true) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ProgressRing((kr.overall() ?: 0) / 100f, diameter = 92.dp, strokeWidth = 9.dp) { Text("%${kr.overall() ?: "—"}", style = MaterialTheme.typography.titleLarge) }
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text("44 KPI · bu ay", style = MaterialTheme.typography.titleMedium)
                    if (plan.ready) Text("Ciro ${money(f.amount)} / ${money(plan.goal)}", style = MaterialTheme.typography.bodySmall, color = if (f.amount >= plan.goal * today.dayOfMonth / ym.lengthOfMonth()) G.lavender else G.warning)
                    bn?.let { Text("Haftanın darboğazı: ${it.label}", style = MaterialTheme.typography.bodySmall, color = G.warning) }
                    if (warnings.isNotEmpty()) Text("${warnings.size} kategori 2 haftadır düşüyor", style = MaterialTheme.typography.bodySmall, color = G.critical)
                }
            }
        }

        // Trafik ışıkları
        SectionTitle("10 kategori", action = "Detay", onAction = { Nav.push(Screen.Kpi(1)) })
        GlassCard(padding = 12.dp) {
            kr.chunked(2).forEach { pair ->
                Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    pair.forEach { c ->
                        Row(Modifier.weight(1f).clip(RoundedCornerShape(12.dp)).background(Color(0x0FFFFFFF)).padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(10.dp).clip(CircleShape).background(light(c.pct)))
                            Spacer(Modifier.width(8.dp))
                            Text("${c.cat.emoji} ${c.cat.title}", Modifier.weight(1f), style = MaterialTheme.typography.bodySmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(c.pct?.let { "%$it" } ?: "—", style = MaterialTheme.typography.labelMedium, color = light(c.pct))
                        }
                    }
                    if (pair.size == 1) Spacer(Modifier.weight(1f))
                }
            }
        }

        // Erken uyarı
        if (warnings.isNotEmpty()) {
            SectionTitle("Erken uyarı")
            GlassCard(padding = 12.dp) {
                warnings.forEach { (c, v) -> Text("${c.emoji} ${c.title}: %${v[0]} → %${v[1]} → %${v[2]} (3 hafta)", style = MaterialTheme.typography.bodyMedium, color = G.warning) }
                Text("İki hafta üst üste düşen kategoriyi bu haftanın darboğazı yap.", style = MaterialTheme.typography.labelSmall, color = G.textTertiary)
            }
        }

        // Öncü ve gecikmeli göstergeler
        SectionTitle("Öncü göstergeler · bu hafta")
        GlassCard(padding = 12.dp) {
            val wf = Ceo.funnel(i.life, week)
            val goals by Store.goals.collectAsState()
            val wkTarget = goals.firstOrNull { it.quarter == com.omeronur.gelisio.data.quarterKey(today) }?.leadMeasure?.weeklyTarget?.toInt() ?: 0
            IndRow("Derin çalışma", "${fmtNum(Math.round(deepH * 10) / 10.0)} / $wkTarget saat", wkTarget > 0 && deepH >= wkTarget)
            IndRow("Temas → görüşme → teklif", "${wf.contact.toInt()} → ${wf.meeting.toInt()} → ${wf.offer.toInt()}",
                plan.ready && wf.contact >= plan.perDay(plan.contacts) * week.size)
            val pri = week.count { i.days[it]?.priority?.isNotBlank() == true }
            IndRow("Tek öncelikli gün", "$pri/${week.size}", pri >= week.size - 1)
            val sl = week.mapNotNull { com.omeronur.gelisio.data.dayValue("sleep_h", it, i) }
            IndRow("Uyku ortalaması", if (sl.isEmpty()) "—" else "${fmtNum(Math.round(sl.average() * 10) / 10.0)} saat", sl.isNotEmpty() && sl.average() >= 7)
        }
        SectionTitle("Gecikmeli göstergeler · bu ay")
        GlassCard(padding = 12.dp) {
            IndRow("Ciro", if (plan.ready) "${money(f.amount)} · tahmin ${money(Ceo.projection(f.amount, today))}" else "gelir motorunu kur", plan.ready && Ceo.projection(f.amount, today) >= plan.goal)
            IndRow("Kapanış", "${f.close.toInt()}" + if (plan.ready) " / ${plan.closes.toInt()}" else "", plan.ready && f.close >= plan.closes)
            val mm = i.months[ym.toString()].orEmpty()
            val sr = mm["income"]?.takeIf { it > 0 }?.let { inc -> mm["saved"]?.let { it / inc * 100 } }
            IndRow("Birikim oranı", sr?.let { "%${it.toInt()}" } ?: "ay sonu girilir", sr != null && sr >= 20)
            val last = i.weights.lastOrNull()
            IndRow("Kilo", last?.let { "${fmtNum(it.kg)} kg · hedef ${fmtNum(i.targetKg)}" } ?: "—", last != null && last.kg <= i.targetKg)
        }

        // Ritimler
        SectionTitle("CEO ritmi")
        GlassCard(padding = 12.dp) {
            RhythmRow("Günlük · 2 dk", "Öncelik, gelir hunisi, günün tek sorusu") { Nav.tab.intValue = com.omeronur.gelisio.ui.Tab.TODAY }
            Divider()
            RhythmRow("Haftalık · 10 dk", "Toplu KPI girişi ve darboğaz seçimi") { Nav.push(Screen.WeeklyBatch) }
            Divider()
            RhythmRow("Ayın 1'i · 20 dk", "Kapanış, gelir dağılımı, 3 odak KPI") { Nav.push(Screen.Kpi(2)) }
            Divider()
            RhythmRow("Çeyreklik · 1 saat", "Hayati hedef ve sezon değerlendirmesi") { Nav.push(Screen.Seasons) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GlassButton("Aylık karne", { Nav.push(Screen.MonthReport()) }, Modifier.weight(1f), icon = GelisioIcons.scoreboard)
            GlassButton("Yaşam karnesi", { Nav.push(Screen.LifeHub) }, Modifier.weight(1f), icon = GelisioIcons.levelUp)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GlassButton("Gelir motoru", { Nav.push(Screen.Revenue) }, Modifier.weight(1f))
            GlassButton("44 KPI", { Nav.push(Screen.Kpi(1)) }, Modifier.weight(1f))
        }
    }
}

private fun light(p: Int?) = when {
    p == null -> G.textTertiary
    p >= 80 -> Color(0xFF7DDBA3)
    p >= 60 -> G.warning
    else -> G.critical
}

@Composable
private fun IndRow(label: String, value: String, ok: Boolean) {
    Row(Modifier.fillMaxWidth().padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(8.dp).clip(CircleShape).background(if (ok) Color(0xFF7DDBA3) else G.warning))
        Spacer(Modifier.width(10.dp))
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        Text(value, style = MaterialTheme.typography.labelMedium, color = G.textSecondary)
    }
}

@Composable
private fun RhythmRow(title: String, sub: String, onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(10.dp)).then(Modifier).padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(sub, style = MaterialTheme.typography.bodySmall)
        }
        TextAction("Aç", onClick)
    }
}

/* ================= Bugün kartları ================= */

/** Kurtarma / hafif gün / zorlaştır bandı. */
@Composable
fun DayModeBanner(i: LifeInputs) {
    val today = LocalDate.now()
    val scores = rememberPastScores(7)
    val energy = kpiDay(kpi("h_enerji"), today, i)
    when (Ceo.dayMode(scores, energy)) {
        Ceo.DayMode.RECOVERY -> GlassCard(padding = 14.dp, onClick = { Nav.push(Screen.JustStart()) }) {
            Text("Kurtarma modu", style = MaterialTheme.typography.titleMedium, color = G.warning)
            Text("Son 2 gün %50'nin altındaydı. Bugün sadece 2 dakikalık sürümler: zinciri korumak yeter. Dokun, başla.", style = MaterialTheme.typography.bodySmall)
        }
        Ceo.DayMode.LIGHT -> GlassCard(padding = 14.dp) {
            Text("Hafif gün", style = MaterialTheme.typography.titleMedium, color = G.lavender)
            Text("Enerjin düşük. Alışkanlıklarda uzun bas (minimum), tek önceliği bitir, gerisini yarına bırak.", style = MaterialTheme.typography.bodySmall)
        }
        Ceo.DayMode.PUSH -> GlassCard(padding = 14.dp, onClick = { Nav.push(Screen.Scorecard) }) {
            Text("7 gündür %95+", style = MaterialTheme.typography.titleMedium, color = G.lavender)
            Text("Bir alışkanlığı bir kademe zorlaştırma zamanı. Dokun ve seç.", style = MaterialTheme.typography.bodySmall)
        }
        Ceo.DayMode.NORMAL -> Unit
    }
}

/** Gelir hunisi: bugünkü temas, görüşme, teklif, kapanış. */
@Composable
fun RevenueTodayCard(i: LifeInputs) {
    val settings by Store.settings.collectAsState()
    val plan = Ceo.revenue(settings)
    val today = LocalDate.now()
    val d = i.life[today].orEmpty()
    GlassCard(padding = 14.dp) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("Bugün ciroya ne yaptın", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            TextAction(if (plan.ready) "Huni" else "Kur", { Nav.push(Screen.Revenue) })
        }
        Spacer(Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            FUNNEL.forEachIndexed { idx, (key, label) ->
                val v = d[key] ?: 0.0
                val target = if (plan.ready) plan.perDay(listOf(plan.contacts, plan.meetings, plan.offers, plan.closes)[idx]) else 0.0
                Column(
                    Modifier.weight(1f).clip(RoundedCornerShape(14.dp)).background(Color(0x12FFFFFF)).padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text("${v.toInt()}" + if (target > 0) "/${target.toInt()}" else "", style = MaterialTheme.typography.titleMedium, color = if (target > 0 && v >= target) G.lavender else G.text)
                    Text(label, style = MaterialTheme.typography.labelSmall, color = G.textSecondary)
                    Row {
                        TextAction("−", { Store.setLife(today, key, (v - 1).coerceAtLeast(0.0).takeIf { it > 0 }) }, color = G.textSecondary)
                        TextAction("+", { Store.setLife(today, key, v + 1) })
                    }
                }
            }
        }
        if ((d["rev_close"] ?: 0.0) > 0) {
            Spacer(Modifier.height(6.dp))
            Text("Bugün kapanan tutar", style = MaterialTheme.typography.labelMedium, color = G.textSecondary)
            NumField(d["rev_amount"], "₺") { Store.setLife(today, "rev_amount", it) }
        }
    }
}

/** Günün tek sorusu. */
@Composable
fun QuestionCard(i: LifeInputs) {
    val today = LocalDate.now()
    val k = remember(i) { Ceo.questionOfDay(today, i) } ?: return
    GlassCard(padding = 14.dp) {
        Text("GÜNÜN TEK SORUSU", style = MaterialTheme.typography.labelSmall, color = G.textSecondary)
        Text(k.hint.ifBlank { k.label } + if (k.type == KType.SCORE) "" else "?", style = MaterialTheme.typography.titleMedium)
        Text("${KPI_CATS.first { it.n == k.cat }.title} · ${k.label}", style = MaterialTheme.typography.labelSmall, color = G.textTertiary)
        Spacer(Modifier.height(6.dp))
        if (k.type == KType.SCORE) Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            (1..10).forEach { v -> Chip("$v", false, { Store.setLife(today, Kpi.key(k.id), v.toDouble()) }) }
        } else Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Chip("Evet", false, { Store.setLife(today, Kpi.key(k.id), 1.0) })
            Chip("Hayır", false, { Store.setLife(today, Kpi.key(k.id), 0.0) })
        }
    }
}

/** Haftanın darboğazı (seçildiyse). */
@Composable
fun BottleneckCard(i: LifeInputs) {
    val settings by Store.settings.collectAsState()
    val today = LocalDate.now()
    val id = Ceo.bottleneck(settings, today) ?: return
    val k = runCatching { kpi(id) }.getOrNull() ?: return
    val v = kpiDay(k, today, i)
    GlassCard(padding = 14.dp) {
        Text("HAFTANIN DARBOĞAZI", style = MaterialTheme.typography.labelSmall, color = G.warning)
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(k.label, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            if (k.type == KType.TICK) Chip(if ((v ?: 0.0) > 0) "✓ Bugün yaptım" else "Bugün yap", (v ?: 0.0) > 0, {
                Store.setLife(today, Kpi.key(k.id), if ((v ?: 0.0) > 0) 0.0 else 1.0)
            }) else TextAction("Puanla", { Nav.push(Screen.Kpi(0)) })
        }
        Text(k.hint, style = MaterialTheme.typography.bodySmall)
    }
}

/* ================= Gelir motoru ================= */

@Composable
fun RevenueScreen(asTab: Boolean = false) {
    val settings by Store.settings.collectAsState()
    val life by Store.life.collectAsState()
    val plan = Ceo.revenue(settings)
    val today = LocalDate.now()
    val ym = YearMonth.from(today)
    val f = Ceo.funnel(life, com.omeronur.gelisio.data.monthDates(ym, today))
    val body: @Composable () -> Unit = {
        GlassCard(strong = true) {
            Text("Aylık ciro hedefinden geriye", style = MaterialTheme.typography.titleMedium)
            Text("Hedef ve oranları gir; günlük temas, görüşme ve teklif sayın hesaplanır.", style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(8.dp))
            Text("Aylık ciro hedefi (₺)", style = MaterialTheme.typography.labelMedium, color = G.textSecondary)
            NumField(plan.goal.takeIf { it > 0 }, "₺") { Ceo.setRevenue(plan.copy(goal = it ?: 0.0)) }
            Spacer(Modifier.height(6.dp))
            Text("Ortalama satış tutarı (₺)", style = MaterialTheme.typography.labelMedium, color = G.textSecondary)
            NumField(plan.avgDeal.takeIf { it > 0 }, "₺") { Ceo.setRevenue(plan.copy(avgDeal = it ?: 0.0)) }
            Spacer(Modifier.height(8.dp))
            RateRow("Temas → görüşme", plan.cm) { Ceo.setRevenue(plan.copy(cm = it)) }
            RateRow("Görüşme → teklif", plan.mo) { Ceo.setRevenue(plan.copy(mo = it)) }
            RateRow("Teklif → kapanış", plan.oc) { Ceo.setRevenue(plan.copy(oc = it)) }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Aylık iş günü", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                Stepper("${plan.workDays}", { Ceo.setRevenue(plan.copy(workDays = (plan.workDays - 1).coerceAtLeast(1))) }, { Ceo.setRevenue(plan.copy(workDays = (plan.workDays + 1).coerceAtMost(31))) })
            }
        }
        if (plan.ready) {
            SectionTitle("Gereken huni · ${ym.trName()}")
            GlassCard(padding = 12.dp) {
                Row(Modifier.fillMaxWidth().padding(bottom = 6.dp)) {
                    listOf("" to 1.4f, "AY" to 1f, "GÜN" to 0.8f, "GERÇEK" to 1f).forEach { (t, w) -> Text(t, Modifier.weight(w), style = MaterialTheme.typography.labelSmall, color = G.textSecondary) }
                }
                val need = listOf(plan.contacts, plan.meetings, plan.offers, plan.closes)
                val got = listOf(f.contact, f.meeting, f.offer, f.close)
                FUNNEL.forEachIndexed { idx, (_, label) ->
                    Divider()
                    Row(Modifier.fillMaxWidth().padding(vertical = 7.dp)) {
                        Text(label, Modifier.weight(1.4f), style = MaterialTheme.typography.bodyMedium)
                        Text("${need[idx].toInt()}", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                        Text("${plan.perDay(need[idx]).toInt()}", Modifier.weight(0.8f), style = MaterialTheme.typography.bodyMedium, color = G.lavender)
                        Text("${got[idx].toInt()}", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = if (got[idx] >= need[idx] * today.dayOfMonth / ym.lengthOfMonth()) G.lavender else G.warning)
                    }
                }
            }
            SectionTitle("Gerçek oranlar ve tahmin")
            GlassCard(padding = 12.dp) {
                fun r(a: Double, b: Double) = f.rate(a, b)?.let { "%${it.toInt()}" } ?: "—"
                Text("Temas → görüşme ${r(f.contact, f.meeting)} (plan %${plan.cm.toInt()}) · görüşme → teklif ${r(f.meeting, f.offer)} (plan %${plan.mo.toInt()}) · teklif → kapanış ${r(f.offer, f.close)} (plan %${plan.oc.toInt()})",
                    style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(6.dp))
                Text("Bu ay ${money(f.amount)} · ay sonu tahmini ${money(Ceo.projection(f.amount, today))} · hedef ${money(plan.goal)}", style = MaterialTheme.typography.titleSmall,
                    color = if (Ceo.projection(f.amount, today) >= plan.goal) G.lavender else G.warning)
                val weak = listOf(Triple("Temas → görüşme", f.rate(f.contact, f.meeting), plan.cm), Triple("Görüşme → teklif", f.rate(f.meeting, f.offer), plan.mo), Triple("Teklif → kapanış", f.rate(f.offer, f.close), plan.oc))
                    .filter { it.second != null && it.second!! < it.third }.minByOrNull { it.second!! / it.third }
                weak?.let { Text("Darboğaz: ${it.first}. Önce bu aşamayı düzelt; temas sayısını artırmak sızıntıyı büyütür.", style = MaterialTheme.typography.bodySmall, color = G.warning) }
                Text("Oranlar her aşamada en az 5 kayıt olunca anlamlı olur.", style = MaterialTheme.typography.labelSmall, color = G.textTertiary)
            }
        }
        GlassButton("Bugünkü huni girişi: Bugün sekmesi", { Nav.stack.clear(); Nav.tab.intValue = com.omeronur.gelisio.ui.Tab.TODAY }, Modifier.fillMaxWidth())
    }
    if (asTab) TabPage("İş", subtitle = "Gelir motoru · ${ym.trName()}", actions = { com.omeronur.gelisio.ui.WorkSwitch() }) { body() }
    else SubPage("Gelir motoru", subtitle = ym.trName()) { body() }
}

@Composable
private fun RateRow(label: String, v: Double, onChange: (Double) -> Unit) {
    Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(label, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        Stepper("%${v.toInt()}", { onChange((v - 5).coerceAtLeast(1.0)) }, { onChange((v + 5).coerceAtMost(100.0)) })
    }
}

/* ================= Haftalık toplu giriş + darboğaz ================= */

@Composable
fun WeeklyBatchScreen() {
    val today = LocalDate.now()
    var back by rememberSaveable { mutableStateOf(0) }
    val ref = today.minusWeeks(back.toLong())
    val dates = Ceo.weekDates(ref, today)
    val i = rememberLifeInputs()
    val settings by Store.settings.collectAsState()
    val ticks = KPIS.filter { it.type == KType.TICK }
    val cands = remember(i) { Ceo.bottleneckCandidates(today, i) }
    val bn = Ceo.bottleneck(settings, today)
    SubPage("Haftalık toplu giriş", subtitle = "${dates.first().dayOfMonth}.${dates.first().monthValue} – ${dates.last().dayOfMonth}.${dates.last().monthValue} · ${dates.size} gün") {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Chip("Bu hafta", back == 0, { back = 0 })
            Chip("Geçen hafta", back == 1, { back = 1 })
        }
        Text("Her KPI için \"bu hafta kaç gün?\" seç. Elle işaretlediğin günlere dokunulmaz; otomatik dolanlar sayılır.", style = MaterialTheme.typography.bodySmall)
        KPI_CATS.forEach { c ->
            val ks = ticks.filter { it.cat == c.n }
            if (ks.isEmpty()) return@forEach
            SectionTitle("${c.emoji} ${c.title}")
            GlassCard(padding = 12.dp) {
                ks.forEachIndexed { n, k ->
                    if (n > 0) Divider()
                    val yes = Ceo.weekYes(k, dates, i)
                    Text(k.label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.padding(top = 6.dp))
                    Row(Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        (0..dates.size).forEach { v ->
                            Chip("$v", yes == v, { Ceo.applyWeekCount(k, v, dates, i).forEach { (d, x) -> Store.setLife(d, Kpi.key(k.id), x) } })
                        }
                    }
                }
            }
        }
        if (back == 0) {
            SectionTitle("Haftanın darboğazı")
            GlassCard(padding = 12.dp) {
                Text("Bu haftanın en zayıf 5 günlük KPI'ı. Birini seç: hafta boyunca Bugün ekranında öne çıkar.", style = MaterialTheme.typography.bodySmall)
                cands.forEach { (k, p) ->
                    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                        Text("${k.label} · %$p", Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                        Chip(if (bn == k.id) "Seçili" else "Seç", bn == k.id, { Ceo.setBottleneck(today, if (bn == k.id) null else k.id) })
                    }
                }
                if (cands.isEmpty()) Text("Bu hafta henüz veri yok.", style = MaterialTheme.typography.bodySmall, color = G.textTertiary)
            }
        }
    }
}

/* ================= Sezonlar ================= */

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SeasonsScreen() {
    val settings by Store.settings.collectAsState()
    val today = LocalDate.now()
    val all = Ceo.seasons(settings)
    val cur = all.lastOrNull { it.contains(today) }
    var editing by remember { mutableStateOf<Ceo.Season?>(null) }
    SubPage("12 haftalık sezonlar", subtitle = cur?.let { "${it.theme} · ${it.week(today)}/12. hafta" } ?: "Aktif sezon yok") {
        Text("Yıl 4 sezona bölünür. Her sezonun tek teması, hayati hedefi ve 3 odak KPI'ı olur; sonunda değerlendirilir.", style = MaterialTheme.typography.bodySmall)
        if (cur == null) PrimaryButton("Sezon başlat", {
            editing = Ceo.Season(System.currentTimeMillis().toString(), weekStart(today), Ceo.SEASON_THEMES.first(), "", emptyList())
        }, Modifier.fillMaxWidth(), icon = GelisioIcons.add)
        all.reversed().forEach { s ->
            GlassCard(padding = 14.dp, strong = s == cur, onClick = { editing = s }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(s.theme, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    Tag(if (s == cur) "${s.week(today)}/12" else if (s.end.isBefore(today)) "bitti" else "gelecek", if (s == cur) G.lavender else G.textSecondary)
                }
                Text("${s.start.dayOfMonth}.${s.start.monthValue}.${s.start.year} – ${s.end.dayOfMonth}.${s.end.monthValue}.${s.end.year}", style = MaterialTheme.typography.labelSmall, color = G.textTertiary)
                if (s.goal.isNotBlank()) Text("Hayati hedef: ${s.goal}", style = MaterialTheme.typography.bodyMedium)
                if (s.kpis.isNotEmpty()) Text("Odak: " + s.kpis.joinToString(" · ") { runCatching { kpi(it).label }.getOrDefault(it) }, style = MaterialTheme.typography.bodySmall)
                if (s.review.isNotBlank()) Text("Değerlendirme: ${s.review}", style = MaterialTheme.typography.bodySmall, color = G.textSecondary)
                if (s == cur && s.week(today) >= 12 && s.review.isBlank()) Text("Sezon bitiyor: değerlendirmeyi yaz.", style = MaterialTheme.typography.bodySmall, color = G.warning)
            }
        }
        if (cur != null && all.none { it.start.isAfter(today) }) GlassButton("Sonraki sezonu planla", {
            editing = Ceo.Season(System.currentTimeMillis().toString(), cur.end.plusDays(1), Ceo.SEASON_THEMES.first(), "", emptyList())
        }, Modifier.fillMaxWidth())
        GlassButton("Çeyreğin hayati hedefi (Odak)", { Nav.stack.clear(); Nav.tab.intValue = com.omeronur.gelisio.ui.Tab.WORK; Nav.workSeg.intValue = 1 }, Modifier.fillMaxWidth())
    }
    editing?.let { s ->
        var theme by remember(s.id) { mutableStateOf(s.theme) }
        var goal by remember(s.id) { mutableStateOf(s.goal) }
        var start by remember(s.id) { mutableStateOf(s.start) }
        var kpis by remember(s.id) { mutableStateOf(s.kpis) }
        var review by remember(s.id) { mutableStateOf(s.review) }
        androidx.compose.material3.AlertDialog(
            onDismissRequest = { editing = null },
            containerColor = Hue.surfaceHigh(),
            title = { Text("Sezon", style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Ceo.SEASON_THEMES.forEach { t -> Chip(t, theme == t, { theme = t }) }
                    }
                    GlassField(theme, { theme = it }, label = "Tema", maxLength = 40)
                    GlassField(goal, { goal = it }, label = "Hayati hedef", singleLine = false, maxLength = 160)
                    DateField("Başlangıç (Pazartesi)", start, { it?.let { d -> start = weekStart(d) } })
                    Text("3 odak KPI", style = MaterialTheme.typography.labelMedium, color = G.textSecondary)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        KPIS.forEach { k -> Chip(k.label, k.id in kpis, { kpis = if (k.id in kpis) kpis - k.id else if (kpis.size < 3) kpis + k.id else kpis }) }
                    }
                    GlassField(review, { review = it }, label = "Sezon sonu değerlendirme", singleLine = false, maxLength = 400)
                    if (all.any { it.id == s.id }) TextAction("Sezonu sil", { Ceo.saveSeasons(all.filter { it.id != s.id }); editing = null }, color = G.critical)
                }
            },
            confirmButton = {
                TextAction("Kaydet", {
                    val ns = s.copy(theme = theme.trim().ifBlank { "Sezon" }, goal = goal.trim(), start = start, kpis = kpis, review = review.trim())
                    Ceo.saveSeasons(all.filter { it.id != s.id } + ns)
                    if (ns.contains(today) && kpis.isNotEmpty()) Kpi.setFocus(YearMonth.from(today).toString(), kpis)
                    editing = null
                })
            },
            dismissButton = { TextAction("Vazgeç", { editing = null }, color = G.textSecondary) },
        )
    }
}

/* ================= Güç kartı ================= */

@Composable
fun StrengthScreen() {
    val settings by Store.settings.collectAsState()
    val life by Store.life.collectAsState()
    val today = LocalDate.now()
    val names = Ceo.strengthNames(settings)
    var edit by remember { mutableStateOf(false) }
    SubPage("Güç kartı", subtitle = "Her hafta biraz daha güçlü") {
        GlassCard(padding = 12.dp) {
            Text("Hedefleri ve sınırları doktorunla belirle; seans günlerinde zorlama. Haftanın en iyi değeri kaydedilir.", style = MaterialTheme.typography.bodySmall, color = G.warning)
        }
        names.forEachIndexed { idx, (name, unit) ->
            val key = "str_$idx"
            val weeks = Ceo.strengthWeeks(idx, today, life)
            val cur = life[today]?.get(key)
            GlassCard(padding = 14.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(name, style = MaterialTheme.typography.titleMedium)
                        val best = weeks.mapNotNull { it.second }.maxOrNull()
                        Text("Bugün ${cur?.let { fmtNum(it) } ?: "—"} $unit · en iyi ${best?.let { fmtNum(it) } ?: "—"}", style = MaterialTheme.typography.bodySmall)
                    }
                    Stepper(cur?.let { fmtNum(it) } ?: "0", { Store.setLife(today, key, ((cur ?: 0.0) - (if (unit == "sn") 5 else 1)).coerceAtLeast(0.0).takeIf { it > 0 }) },
                        { Store.setLife(today, key, (cur ?: 0.0) + (if (unit == "sn") 5 else 1)) })
                }
                Spacer(Modifier.height(8.dp))
                val mx = weeks.mapNotNull { it.second }.maxOrNull()?.takeIf { it > 0 } ?: 1.0
                Row(Modifier.fillMaxWidth().height(54.dp), horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.Bottom) {
                    weeks.forEach { (_, v) ->
                        Box(Modifier.weight(1f).height((50 * ((v ?: 0.0) / mx)).dp.coerceAtLeast(3.dp)).clip(RoundedCornerShape(4.dp))
                            .background(if (v == null) Color(0x14FFFFFF) else G.mint.copy(alpha = 0.75f)))
                    }
                }
                Text("Son 8 hafta", style = MaterialTheme.typography.labelSmall, color = G.textTertiary)
            }
        }
        TextAction(if (edit) "Tamam" else "Hareketleri değiştir", { edit = !edit })
        if (edit) GlassCard(padding = 12.dp) {
            names.forEachIndexed { idx, (n, u) ->
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    GlassField(n, { v -> Ceo.setStrengthNames(names.mapIndexed { j, p -> if (j == idx) v to p.second else p }) }, Modifier.weight(1f), maxLength = 24)
                    Chip(u, false, { Ceo.setStrengthNames(names.mapIndexed { j, p -> if (j == idx) p.first to (if (u == "sn") "tekrar" else "sn") else p }) })
                }
                Spacer(Modifier.height(6.dp))
            }
        }
    }
}

/* ================= Kardeşlik ve karakter ================= */

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun BrotherhoodScreen() {
    val ctx = LocalContext.current
    val settings by Store.settings.collectAsState()
    val profile by Store.profile.collectAsState()
    val today = LocalDate.now()
    val courage = Ceo.weekly(settings, "courage", today)
    val roles = Ceo.weekly(settings, "roleLoad", today)
    val bros = Ceo.brothers(settings)
    val i = rememberLifeInputs()
    var task by remember(courage["task"]) { mutableStateOf(courage["task"] as? String ?: "") }
    SubPage("Kardeşlik ve karakter", subtitle = "Cesaret · sorumluluk · akranlar") {
        SectionTitle("Bu haftanın cesaret görevi")
        GlassCard(padding = 14.dp) {
            Text("Korktuğun ve ertelediğin tek şey. Haftada bir.", style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(6.dp))
            GlassField(task, { task = it; Ceo.setWeekly("courage", today, courage + ("task" to it)) }, placeholder = "Örn. ertelediğim müşteriyi ara", singleLine = false, maxLength = 160)
            Spacer(Modifier.height(6.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Ceo.COURAGE_IDEAS.take(4).forEach { idea -> Chip(idea, false, { task = idea; Ceo.setWeekly("courage", today, courage + ("task" to idea)) }) }
            }
            Spacer(Modifier.height(6.dp))
            ToggleRow("Yaptım", courage["done"] == true, { Ceo.setWeekly("courage", today, courage + ("task" to task) + ("done" to it)) })
        }

        SectionTitle("Rol başına taşıdığım yük")
        GlassCard(padding = 14.dp) {
            if (profile.roles.isEmpty()) Text("Önce rollerini yaz (Ben → Roller).", style = MaterialTheme.typography.bodySmall)
            profile.roles.forEach { r ->
                var t by remember(r, roles[r]) { mutableStateOf(roles[r] as? String ?: "") }
                Text(r, style = MaterialTheme.typography.labelMedium, color = G.textSecondary)
                GlassField(t, { t = it; Ceo.setWeekly("roleLoad", today, roles + (r to it)) }, placeholder = "Bu hafta bu rolde kimi taşıdın, neyi üstlendin?", maxLength = 140)
                Spacer(Modifier.height(6.dp))
            }
        }

        SectionTitle("Kardeşlik grubu")
        GlassCard(padding = 14.dp) {
            Text("2–3 kişi. Haftalık skorunu ve cesaret görevini onlara gönder; onlar da sana.", style = MaterialTheme.typography.bodySmall)
            (0 until 3).forEach { idx ->
                val b = bros.getOrNull(idx)
                var n by remember(idx, b?.name) { mutableStateOf(b?.name ?: "") }
                var p by remember(idx, b?.phone) { mutableStateOf(b?.phone ?: "") }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(top = 6.dp)) {
                    GlassField(n, { n = it }, Modifier.weight(1f), placeholder = "Ad", maxLength = 30)
                    GlassField(p, { p = it.filter { c -> c.isDigit() || c == '+' } }, Modifier.weight(1f), placeholder = "Telefon", keyboard = androidx.compose.ui.text.input.KeyboardType.Phone, maxLength = 16)
                }
                if (n != (b?.name ?: "") || p != (b?.phone ?: "")) TextAction("Kaydet", {
                    val l = (0 until 3).map { j -> if (j == idx) Ceo.Brother(n.trim(), p) else bros.getOrNull(j) ?: Ceo.Brother("", "") }
                    Ceo.setBrothers(l.filter { it.name.isNotBlank() })
                })
            }
            Spacer(Modifier.height(8.dp))
            val scores = rememberPastScores(7)
            val avg = scores.filterNotNull().takeIf { it.isNotEmpty() }?.average()?.let { (it * 100).toInt() }
            val kr = remember(i) { kpiReport(YearMonth.from(today), today, i) }
            val msg = buildString {
                append("Gelisio haftalık · ${profile.futureSelf.ifBlank { "o kişi" }}\n")
                append("Son 7 gün skor: %${avg ?: "—"} · 44 KPI bu ay: %${kr.overall() ?: "—"}\n")
                if (task.isNotBlank()) append("Cesaret görevi: $task ${if (courage["done"] == true) "✅" else "⏳"}\n")
                append("Senin haftan nasıl geçti?")
            }
            bros.forEach { b ->
                GlassButton("${b.name}'e gönder", {
                    val num = b.phone.filter { it.isDigit() }.let { if (it.startsWith("0")) "9$it" else it }
                    val uri = if (num.isNotBlank()) Uri.parse("https://wa.me/$num?text=" + Uri.encode(msg)) else null
                    runCatching {
                        ctx.startActivity(if (uri != null) Intent(Intent.ACTION_VIEW, uri) else Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, msg), "Gönder"))
                    }
                }, Modifier.fillMaxWidth().padding(top = 6.dp), color = G.lavender)
            }
            if (bros.isEmpty()) Text("En az bir kişi ekle.", style = MaterialTheme.typography.labelSmall, color = G.textTertiary)
        }
        SectionTitle("Güç")
        GlassButton("Güç kartı", { Nav.push(Screen.Strength) }, Modifier.fillMaxWidth())
    }
}

/* ================= Seviyeler ve tema ================= */

@Composable
fun LevelsScreen() {
    val ctx = LocalContext.current
    val settings by Store.settings.collectAsState()
    val today = LocalDate.now()
    val lvl = Ceo.level(settings)
    val scores = rememberPastScores(14)
    val can = Ceo.canLevelUp(settings, scores, today)
    var frozen by remember { mutableStateOf(Hue.frozen) }
    SubPage("Seviyeler ve görünüm", subtitle = if (lvl == 0) "Tüm modüller açık" else "Seviye $lvl") {
        Text("Modüller tutarlılıkla açılır: Seviye 1'i 7 gün, sonrakileri 14'er gün %80 ortalamayla tutunca bir üst seviye açılır. Veriler her seviyede kaydedilmeye devam eder; sadece Bugün ekranı sadeleşir.",
            style = MaterialTheme.typography.bodySmall)
        Ceo.LEVELS.forEach { (n, title, desc) ->
            GlassCard(padding = 14.dp, strong = n == lvl) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("$n · $title", style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    if (lvl == 0 || n <= lvl) Tag(if (n == lvl) "şu an" else "açık", G.lavender) else Tag("kilitli", G.textTertiary)
                }
                Text(desc, style = MaterialTheme.typography.bodySmall)
            }
        }
        val avg = scores.takeLast(if (lvl <= 1) 7 else 14).filterNotNull().takeIf { it.isNotEmpty() }?.average()?.let { (it * 100).toInt() }
        if (lvl in 1..3) Text("Son ${if (lvl == 1) 7 else 14} gün ortalaman: %${avg ?: "—"}", style = MaterialTheme.typography.bodyMedium)
        if (can) PrimaryButton("Seviye ${lvl + 1}'e geç", { Ceo.setLevel(lvl + 1) }, Modifier.fillMaxWidth())
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (lvl != 0) GlassButton("Tüm modülleri aç", { Ceo.setLevel(0) }, Modifier.weight(1f))
            if (lvl == 0 || lvl > 1) GlassButton("Seviye 1'e dön", { Ceo.setLevel(1) }, Modifier.weight(1f))
        }
        SectionTitle("Tema")
        GlassCard(padding = 14.dp) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                com.omeronur.gelisio.ui.components.GelisioLogo(36.dp)
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text("Akan renk", style = MaterialTheme.typography.titleSmall)
                    Text("Ton ~20 dakikada bir tur atar; 21:00–06:00 arası sıcak tonlarda kalır.", style = MaterialTheme.typography.bodySmall)
                }
            }
            ToggleRow("Rengi bu tonda sabitle", frozen, { frozen = it; Hue.setFrozen(ctx, it) })
            var iconFollow by remember { mutableStateOf(com.omeronur.gelisio.ui.theme.IconSwitcher.enabled(ctx)) }
            ToggleRow("Ana ekran simgesi de renk değiştirsin", iconFollow, { iconFollow = it; com.omeronur.gelisio.ui.theme.IconSwitcher.setEnabled(ctx, it) },
                "Uygulamadan çıkınca o anki tona en yakın 6 renkten birine geçer, en fazla saatte bir. Bazı başlatıcılarda simge birkaç saniye kaybolup yeniden gelir.")
            TextAction("Vişneye dön", { Hue.h.floatValue = Hue.START; Hue.save(ctx) })
        }
    }
}
