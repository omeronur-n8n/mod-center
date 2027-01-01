@file:OptIn(ExperimentalLayoutApi::class)

package com.omeronur.gelisio.ui.screens

import androidx.lifecycle.repeatOnLifecycle

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omeronur.gelisio.data.BodyDay
import com.omeronur.gelisio.data.BodyGuide
import com.omeronur.gelisio.data.BodyPhase
import com.omeronur.gelisio.data.IdleEvent
import com.omeronur.gelisio.data.SNACK_BUDGET
import com.omeronur.gelisio.data.Store
import com.omeronur.gelisio.data.bmi
import com.omeronur.gelisio.data.kept
import com.omeronur.gelisio.data.phaseOf
import com.omeronur.gelisio.data.planAlerts
import com.omeronur.gelisio.data.weekStart
import com.omeronur.gelisio.data.weeklyAverages
import com.omeronur.gelisio.ui.Nav
import com.omeronur.gelisio.ui.Screen
import com.omeronur.gelisio.ui.SubPage
import com.omeronur.gelisio.ui.components.BigNumber
import com.omeronur.gelisio.ui.components.Chip
import com.omeronur.gelisio.ui.components.ConfirmDialog
import com.omeronur.gelisio.ui.components.DaysPicker
import com.omeronur.gelisio.ui.components.Divider
import com.omeronur.gelisio.ui.components.GIcon
import com.omeronur.gelisio.ui.components.GlassButton
import com.omeronur.gelisio.ui.components.GlassCard
import com.omeronur.gelisio.ui.components.GlassField
import com.omeronur.gelisio.ui.components.IconBadge
import com.omeronur.gelisio.ui.components.PrimaryButton
import com.omeronur.gelisio.ui.components.ProgressRing
import com.omeronur.gelisio.ui.components.SectionTitle
import com.omeronur.gelisio.ui.components.Stepper
import com.omeronur.gelisio.ui.components.Tag
import com.omeronur.gelisio.ui.components.TextAction
import com.omeronur.gelisio.ui.components.TimeField
import com.omeronur.gelisio.ui.components.pressable
import com.omeronur.gelisio.ui.components.trShort
import com.omeronur.gelisio.ui.icons.GelisioIcons
import com.omeronur.gelisio.ui.theme.G
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.ChronoUnit
import kotlin.math.roundToInt

private fun Double.kg() = "%.1f".format(this).replace('.', ',')

@Composable
fun BodyScreen() {
    val today = LocalDate.now()
    val profile by Store.profile.collectAsState()
    val weights by Store.weights.collectAsState()
    val stds by Store.standards.collectAsState()
    val sidx by Store.stdIndex.collectAsState()
    val bodyDays by Store.bodyDays.collectAsState()
    var addWeight by remember { mutableStateOf(false) }
    var delWeight by remember { mutableStateOf<LocalDate?>(null) }
    var settings by remember { mutableStateOf(false) }

    val last = weights.lastOrNull()
    val current = last?.kg ?: profile.startKg
    val lost = profile.startKg - current
    val total = (profile.startKg - profile.targetKg).coerceAtLeast(0.1)
    val weekly = weeklyAverages(weights)
    val rate = if (weekly.size >= 2) weekly[weekly.size - 2].second - weekly.last().second else null
    val phase = phaseOf(profile.bodyStart, today)
    val bd = bodyDays[today] ?: BodyDay(today)

    SubPage("Beden", subtitle = "Kilo planı · ${profile.startKg.kg()} → ${profile.targetKg.kg()} kg", bottom = {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            GlassButton("Tartı ekle", { addWeight = true }, Modifier.weight(1f), icon = GelisioIcons.scale)
            PrimaryButton("Boşta kaldım", { Nav.push(Screen.Idle) }, Modifier.weight(1f), icon = GelisioIcons.utensils)
        }
    }) {
        GlassCard(strong = true) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ProgressRing((lost / total).toFloat(), diameter = 112.dp, strokeWidth = 11.dp) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(current.kg(), style = MaterialTheme.typography.headlineMedium)
                        Text("kg", style = MaterialTheme.typography.labelSmall, color = G.textSecondary)
                    }
                }
                Spacer(Modifier.width(18.dp))
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row {
                        BigNumber((current - profile.targetKg).coerceAtLeast(0.0).kg(), "kg kaldı", Modifier.weight(1f))
                        BigNumber("%.1f".format(bmi(current, profile.heightCm)).replace('.', ','), "BMI", Modifier.weight(1f))
                    }
                    val rateText = rate?.let { r ->
                        val eta = if (r > 0.05) ((current - profile.targetKg) / r).roundToInt() else null
                        "Son hafta ${if (r >= 0) "−" else "+"}${kotlin.math.abs(r).kg()} kg" + (eta?.let { " · bu hızla ~$it hafta" } ?: "")
                    } ?: "Hız için en az 2 haftalık tartı gerekir."
                    Text(rateText, style = MaterialTheme.typography.bodySmall)
                }
            }
        }

        HealthCard()

        planAlerts(weights).forEach { a ->
            GlassCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconBadge(GelisioIcons.warning, G.warning)
                    Spacer(Modifier.width(12.dp))
                    Text(a, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                }
            }
        }

        if (weekly.size >= 2) {
            SectionTitle("Haftalık ortalama")
            GlassCard { WeightChart(weekly.takeLast(12).map { it.second }, profile.targetKg, weekly.takeLast(12).map { it.first.trShort() }) }
        }

        SectionTitle("Faz", action = "Ayarlar", onAction = { settings = true })
        GlassCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(phase.label, style = MaterialTheme.typography.titleMedium)
                    Text(phase.weeks + (profile.bodyStart?.let { " · ${ChronoUnit.DAYS.between(it, today) / 7 + 1}. hafta" } ?: ""), style = MaterialTheme.typography.bodySmall)
                }
                Tag("${BodyPhase.entries.indexOf(phase)}/3", G.lavender)
            }
            Spacer(Modifier.height(8.dp))
            Text(phase.todo, style = MaterialTheme.typography.bodyMedium)
        }

        SectionTitle("Bu hafta · davranış, kilo değil")
        GlassCard {
            val ws = weekStart(today)
            val week = (0..6).map { ws.plusDays(it.toLong()) }.filter { !it.isAfter(today) }
            BodyGuide.weekly.forEachIndexed { i, (metric, label, defTarget) ->
                val st = stds.firstOrNull { it.metric == metric && !it.archived }
                val kept = if (st == null) 0 else week.count { sidx.kept(st.id, it) == true }
                val target = if (metric == "strength" && st != null) (0..6).count { ws.plusDays(it.toLong()).dayOfWeek.value in st.days }.coerceAtMost(3) else defTarget
                MetricRow(label, kept, target, st == null)
                if (i < BodyGuide.weekly.lastIndex) Divider()
            }
            Divider()
            val offWeek = (0..6).sumOf { bodyDays[ws.plusDays(it.toLong())]?.offPlan ?: 0 }
            Row(Modifier.padding(vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Plan dışı öğün (hedef ≤4 / 21)", style = MaterialTheme.typography.titleSmall)
                    Text("Bu hafta $offWeek · bugün ${bd.offPlan}", style = MaterialTheme.typography.bodySmall, color = if (offWeek > 4) G.warning else G.textSecondary)
                }
                Stepper("${bd.offPlan}", { Store.saveBodyDay(bd.copy(offPlan = (bd.offPlan - 1).coerceAtLeast(0))) }, { Store.saveBodyDay(bd.copy(offPlan = bd.offPlan + 1)) })
            }
            Divider()
            val idleWeek = (0..6).sumOf { bodyDays[ws.plusDays(it.toLong())]?.idle?.size ?: 0 }
            Text("Boşta kalma protokolü: bugün ${bd.idle.size} · bu hafta $idleWeek kez", Modifier.padding(vertical = 8.dp), style = MaterialTheme.typography.bodyMedium)
        }

        SectionTitle("Bugünkü ara öğün bütçesi")
        GlassCard {
            val left = SNACK_BUDGET - bd.snackKcal
            Row(verticalAlignment = Alignment.CenterVertically) {
                BigNumber("${bd.snackKcal}", "/ $SNACK_BUDGET kcal kullanıldı", Modifier.weight(1f), color = if (left < 0) G.critical else G.text)
                TextAction("Sıfırla", { Store.saveBodyDay(bd.copy(snackKcal = 0)) }, color = G.textSecondary)
            }
            Spacer(Modifier.height(10.dp))
            Box(Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(50)).background(Color(0x14FFFFFF))) {
                Box(Modifier.fillMaxWidth((bd.snackKcal.toFloat() / SNACK_BUDGET).coerceIn(0f, 1f)).fillMaxHeight().clip(RoundedCornerShape(50)).background(if (left < 0) G.critical else G.mint))
            }
            Spacer(Modifier.height(12.dp))
            Text("Kademe 1'den ekle (porsiyonla, paketten değil):", style = MaterialTheme.typography.bodySmall)
            Spacer(Modifier.height(8.dp))
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                BodyGuide.tier1.forEach { s ->
                    Chip("${s.name} · ${s.kcal}", false, {
                        Store.saveBodyDay(bd.copy(snackKcal = bd.snackKcal + s.kcal))
                        Nav.toast(if (bd.snackKcal + s.kcal > SNACK_BUDGET) "Bütçe aşıldı: bugün sadece Kademe 0" else "${s.name} eklendi")
                    })
                }
            }
            Spacer(Modifier.height(10.dp))
            Divider()
            val ws = weekStart(today)
            val treatUsed = (0..6).any { bodyDays[ws.plusDays(it.toLong())]?.treat == true }
            com.omeronur.gelisio.ui.components.ToggleRow(
                "Planlı keyif (Kademe 2)", bd.treat, { Store.saveBodyDay(bd.copy(treat = it)) },
                if (treatUsed && !bd.treat) "Bu haftanın hakkı kullanıldı" else "Haftada 1, ≤200 kcal; önceden karar ver, tabağa koy, paketi kaldır",
            )
        }

        SectionTitle("Son tartılar")
        GlassCard(padding = 10.dp) {
            if (weights.isEmpty()) Text("Henüz tartı yok. Hep aynı koşulda tartıl; diyalizde seanslar arası sıvı tartıyı oynatır.", Modifier.padding(8.dp), style = MaterialTheme.typography.bodySmall)
            weights.takeLast(8).reversed().forEachIndexed { i, w ->
                Row(Modifier.fillMaxWidth().pressable(null, onLongClick = { delWeight = w.date }).padding(horizontal = 8.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(w.date.trShort(), Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
                    if (w.note.isNotBlank()) Text(w.note, style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.width(10.dp))
                    Text("${w.kg.kg()} kg", style = MaterialTheme.typography.titleMedium)
                }
                if (i < minOf(weights.size, 8) - 1) Divider()
            }
        }

        SectionTitle("Plan")
        GlassCard {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconBadge(GelisioIcons.warning, G.warning)
                Spacer(Modifier.width(12.dp))
                Text(BodyGuide.disclaimer, style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
            }
        }
        Expandable("Özet tablo", GelisioIcons.leadMeasure) {
            Pairs(BodyGuide.summary)
            Spacer(Modifier.height(8.dp))
            Text(BodyGuide.movementWarning, style = MaterialTheme.typography.bodySmall, color = G.warning)
        }
        Expandable("Günlük iskelet", GelisioIcons.clock) {
            BodyGuide.day.forEachIndexed { i, (meal, what, num) ->
                Column(Modifier.padding(vertical = 6.dp)) {
                    Text(meal, style = MaterialTheme.typography.titleSmall)
                    Text(what, style = MaterialTheme.typography.bodyMedium)
                    Text(num, style = MaterialTheme.typography.bodySmall, color = G.lavender)
                }
                if (i < BodyGuide.day.lastIndex) Divider()
            }
        }
        Expandable("Tabak kuralı (öğle ve akşam)", GelisioIcons.utensils) {
            Pairs(BodyGuide.plate)
            Spacer(Modifier.height(8.dp))
            Pairs(BodyGuide.portions)
        }
        Expandable("Aile menüsüne göre", GelisioIcons.social) {
            Pairs(BodyGuide.family)
            Spacer(Modifier.height(8.dp))
            BodyGuide.adherence.forEach { Bullet(it) }
        }
        Expandable("Kademe 0 · serbest bölge", GelisioIcons.apple) {
            BodyGuide.tier0.forEach { Bullet("${it.name} — ${it.portion}" + if (it.note.isNotBlank()) " · ${it.note}" else "") }
            Spacer(Modifier.height(6.dp))
            Text("Yanına sos, zeytinyağı, ekmek eklenirse Kademe 1'e düşer.", style = MaterialTheme.typography.bodySmall, color = G.warning)
        }
        Expandable("Serbest sanılanlar", GelisioIcons.ban) { Pairs(BodyGuide.notFree) }
        Expandable("Ortam kuralları", GelisioIcons.today) { Pairs(BodyGuide.environment) }
        Expandable("Direnç programı", GelisioIcons.physical) {
            Pairs(BodyGuide.strength)
            Spacer(Modifier.height(8.dp))
            Text(BodyGuide.strengthNote, style = MaterialTheme.typography.bodySmall)
        }
        Expandable("Takip ve ayar", GelisioIcons.review) { Pairs(BodyGuide.tracking) }
        Expandable("Tiroid", GelisioIcons.warning) { BodyGuide.thyroid.forEach { Bullet(it) } }
        Expandable("Doktora ne zaman gidilir", GelisioIcons.bell) { Pairs(BodyGuide.doctor) }
    }

    if (addWeight) WeightDialog(last?.kg ?: profile.startKg, onDismiss = { addWeight = false })
    delWeight?.let { d -> ConfirmDialog("Tartıyı sil", "${d.trShort()} kaydı silinsin mi?", onConfirm = { Store.deleteWeight(d) }, onDismiss = { delWeight = null }) }
    if (settings) BodySettingsDialog(onDismiss = { settings = false })
}

@Composable
private fun MetricRow(label: String, kept: Int, target: Int, missing: Boolean) {
    Row(Modifier.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.titleSmall)
            Text(if (missing) "Standart silinmiş" else "Hedef: haftada ≥$target gün", style = MaterialTheme.typography.bodySmall)
        }
        Text("$kept/$target", style = MaterialTheme.typography.titleMedium, color = if (kept >= target) G.mint else G.text)
    }
}

@Composable
fun Expandable(title: String, icon: Char, content: @Composable ColumnScope.() -> Unit) {
    var open by rememberSaveable(title) { mutableStateOf(false) }
    GlassCard(onClick = { open = !open }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(icon, G.lavender, size = 32.dp)
            Spacer(Modifier.width(12.dp))
            Text(title, Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
            GIcon(if (open) GelisioIcons.down else GelisioIcons.forward, size = 16.sp, color = G.textTertiary)
        }
        AnimatedVisibility(open) {
            Column(Modifier.padding(top = 12.dp)) { content() }
        }
    }
}

@Composable
fun Pairs(rows: List<Pair<String, String>>) {
    rows.forEachIndexed { i, (a, b) ->
        Column(Modifier.padding(vertical = 6.dp)) {
            Text(a, style = MaterialTheme.typography.titleSmall)
            Text(b, style = MaterialTheme.typography.bodyMedium, color = G.textSecondary)
        }
        if (i < rows.lastIndex) Divider()
    }
}

@Composable
fun Bullet(text: String) {
    Row(Modifier.padding(vertical = 4.dp)) {
        Text("•", style = MaterialTheme.typography.bodyMedium, color = G.mint)
        Spacer(Modifier.width(8.dp))
        Text(text, style = MaterialTheme.typography.bodyMedium)
    }
}

@Composable
private fun WeightChart(values: List<Double>, target: Double, labels: List<String>) {
    val lo = (values + target).min() - 0.5
    val hi = (values + target).max() + 0.5
    Column {
        Canvas(Modifier.fillMaxWidth().height(140.dp)) {
            fun y(v: Double) = (size.height * (1 - (v - lo) / (hi - lo))).toFloat()
            val step = if (values.size > 1) size.width / (values.size - 1) else 0f
            drawLine(G.lavender, Offset(0f, y(target)), Offset(size.width, y(target)), 2.dp.toPx(), pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 8f)))
            for (i in 0 until values.size - 1) {
                drawLine(G.mint, Offset(i * step, y(values[i])), Offset((i + 1) * step, y(values[i + 1])), 3.dp.toPx(), cap = StrokeCap.Round)
            }
            values.forEachIndexed { i, v -> drawCircle(G.mint, 4.dp.toPx(), Offset(i * step, y(v))) }
        }
        Spacer(Modifier.height(6.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(labels.first(), style = MaterialTheme.typography.labelSmall, color = G.textTertiary)
            Text("hedef ${target.kg()}", style = MaterialTheme.typography.labelSmall, color = G.lavender)
            Text(labels.last(), style = MaterialTheme.typography.labelSmall, color = G.textTertiary)
        }
    }
}

@Composable
private fun WeightDialog(suggest: Double, onDismiss: () -> Unit) {
    var v by remember { mutableStateOf(suggest.kg()) }
    var note by remember { mutableStateOf("") }
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        containerColor = Color(0xFF1E0A11),
        title = { Text("Bugünün tartısı", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                GlassField(v, { v = it }, label = "kg", keyboard = KeyboardType.Decimal, maxLength = 6)
                Text("Koşul", style = MaterialTheme.typography.labelMedium, color = G.textSecondary)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    listOf("Seans sonrası", "Sabah aç").forEach { c -> Chip(c, note == c, { note = if (note == c) "" else c }) }
                }
            }
        },
        confirmButton = {
            TextAction("Kaydet", {
                val kg = v.replace(',', '.').toDoubleOrNull()
                if (kg != null && kg in 30.0..250.0) {
                    Store.saveWeight(LocalDate.now(), kg, note)
                    Nav.toast("${kg.kg()} kg kaydedildi")
                    Store.standards.value.firstOrNull { it.metric == "weigh" }?.let { Store.setStd(it.id, LocalDate.now(), true) }
                    onDismiss()
                } else {
                    Nav.toast("Geçerli bir kilo yaz")
                }
            })
        },
        dismissButton = { TextAction("Vazgeç", onDismiss, color = G.textSecondary) },
    )
}

@Composable
private fun BodySettingsDialog(onDismiss: () -> Unit) {
    val p = Store.profile.value
    var start by remember { mutableStateOf(p.startKg) }
    var target by remember { mutableStateOf(p.targetKg) }
    var weighDays by remember { mutableStateOf(p.weighDays) }
    var weighTime by remember { mutableStateOf(p.weighTime) }
    var idle1 by remember { mutableStateOf(p.idleTimes.getOrElse(0) { "15:30" }) }
    var idle2 by remember { mutableStateOf(p.idleTimes.getOrElse(1) { "21:30" }) }
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        containerColor = Color(0xFF1E0A11),
        title = { Text("Beden ayarları", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Başlangıç", style = MaterialTheme.typography.labelMedium, color = G.textSecondary)
                Stepper("${start.kg()} kg", { start -= 0.5 }, { start += 0.5 })
                Text("Hedef", style = MaterialTheme.typography.labelMedium, color = G.textSecondary)
                Stepper("${target.kg()} kg", { target -= 0.5 }, { target += 0.5 })
                Text("Tartı günleri", style = MaterialTheme.typography.labelMedium, color = G.textSecondary)
                DaysPicker(weighDays) { weighDays = it }
                TimeField("Tartı saati", weighTime, { weighTime = it })
                Text("Boşta kalma uyarıları (Acımasız mod)", style = MaterialTheme.typography.labelMedium, color = G.textSecondary)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TimeField("1", idle1, { idle1 = it }, Modifier.weight(1f))
                    TimeField("2", idle2, { idle2 = it }, Modifier.weight(1f))
                }
                TextAction("Planı bugünden başlat (Faz 0)", { Store.saveProfile(Store.profile.value.copy(bodyStart = LocalDate.now())); Nav.toast("Faz 0 başladı") })
            }
        },
        confirmButton = {
            TextAction("Kaydet", {
                Store.saveProfile(Store.profile.value.copy(startKg = start, targetKg = target, weighDays = weighDays, weighTime = weighTime, idleTimes = listOf(idle1, idle2)))
                Store.standards.value.firstOrNull { it.metric == "weigh" }?.let { Store.saveStandard(it.copy(days = weighDays, time = weighTime)) }
                onDismiss()
            })
        },
        dismissButton = { TextAction("Vazgeç", onDismiss, color = G.textSecondary) },
    )
}

/** Boşta kalma protokolü: etiketle → su + kalk (10 dk) → razı mıyım testi → kademe seçimi. */
@Composable
fun IdleScreen() {
    val today = LocalDate.now()
    val bodyDays by Store.bodyDays.collectAsState()
    val bd = bodyDays[today] ?: BodyDay(today)
    var step by rememberSaveable { mutableStateOf(0) }
    var feel by rememberSaveable { mutableStateOf("") }
    var startedAt by rememberSaveable { mutableLongStateOf(0L) }
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    var answer by rememberSaveable { mutableStateOf<Boolean?>(null) }
    val owner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    LaunchedEffect(startedAt) {
        owner.lifecycle.repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.STARTED) {
            while (startedAt > 0) {
                now = System.currentTimeMillis()
                delay(1000)
            }
        }
    }
    fun finish(choice: String, kcal: Int = 0) {
        val t = LocalTime.now().let { "%02d:%02d".format(it.hour, it.minute) }
        Store.saveBodyDay(bd.copy(idle = bd.idle + IdleEvent(t, feel, choice), snackKcal = bd.snackKcal + kcal))
        Nav.toast(if (kcal > 0 && bd.snackKcal + kcal > SNACK_BUDGET) "Kaydedildi. Bütçe aşıldı: bugün sadece Kademe 0." else "Protokol kaydedildi")
        Nav.pop()
    }
    val left = SNACK_BUDGET - bd.snackKcal

    SubPage("Boşta kaldım", subtitle = "Bugün ${bd.idle.size + 1}. kez · bütçe ${left.coerceAtLeast(0)} kcal") {
        GlassCard {
            Text("Boşta kalma bir bağlam ipucu. Çözüm irade değil, önceden hazırlanmış alternatif.", style = MaterialTheme.typography.bodyMedium)
        }
        if (step == 0) IdlePatternCard()
        when (step) {
            0 -> {
                SectionTitle("1 · Anı etiketle")
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("Can sıkıntısı", "Stres", "Gerçek açlık", "Yorgunluk", "Ekran / ortam", "Seans sonrası").forEach { f -> Chip(f, feel == f, { feel = f }) }
                }
                PrimaryButton("Devam", { step = 1; startedAt = System.currentTimeMillis() }, Modifier.fillMaxWidth(), enabled = feel.isNotBlank())
            }
            1 -> {
                SectionTitle("2 · 300–400 ml su iç ve kalk")
                val total = 10 * 60_000L
                val rem = (total - (now - startedAt)).coerceAtLeast(0)
                GlassCard(strong = true) {
                    Text("Yürüyüş, ev işi, merdiven. Yerini değiştir.", style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(16.dp))
                    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                        ProgressRing(1f - rem.toFloat() / total, diameter = 190.dp) {
                            Text("%d:%02d".format(rem / 60000, (rem / 1000) % 60), style = MaterialTheme.typography.displayLarge.copy(fontWeight = FontWeight.Bold))
                        }
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    GlassButton("Geçti, istemiyorum", { finish("geçti") }, Modifier.weight(1f), color = G.mint)
                    PrimaryButton("Hâlâ istiyorum", { step = 2 }, Modifier.weight(1f), enabled = rem == 0L)
                }
                if (rem > 0) Text("10 dakika dolmadan 3. adıma geçilmez.", style = MaterialTheme.typography.bodySmall, color = G.textTertiary)
            }
            else -> {
                SectionTitle("3 · Yumurta veya yoğurt yemeye razı mısın?")
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Chip("Evet · gerçek açlık", answer == true, { answer = true })
                    Chip("Hayır · canım çekti", answer == false, { answer = false })
                }
                when (answer) {
                    true -> {
                        if (left <= 0) {
                            GlassCard { Text("Bugünün 200 kcal bütçesi bitti. Sadece Kademe 0. Yarın yenilenir.", style = MaterialTheme.typography.bodyMedium, color = G.warning) }
                        } else {
                            Text("Kademe 1 · porsiyonla, paketten değil. Kalan: $left kcal", style = MaterialTheme.typography.bodySmall)
                            BodyGuide.tier1.forEach { s ->
                                GlassCard(onClick = { finish(s.name, s.kcal) }, padding = 14.dp) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Column(Modifier.weight(1f)) {
                                            Text("${s.name} · ${s.portion}", style = MaterialTheme.typography.titleSmall)
                                            if (s.note.isNotBlank()) Text(s.note, style = MaterialTheme.typography.bodySmall)
                                        }
                                        Text("${s.kcal}", style = MaterialTheme.typography.titleMedium, color = if (s.kcal > left) G.warning else G.mint)
                                    }
                                }
                            }
                        }
                        Tier0(::finish)
                    }
                    false -> {
                        GlassButton("Çay + diş fırçala", { finish("çay + diş") }, Modifier.fillMaxWidth(), icon = GelisioIcons.water, color = G.mint)
                        Tier0(::finish)
                    }
                    null -> Unit
                }
            }
        }
    }
}

@Composable
private fun Tier0(finish: (String, Int) -> Unit) {
    SectionTitle("Kademe 0 · serbest")
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        BodyGuide.tier0.forEach { s -> Chip(s.name, false, { finish(s.name, 0) }) }
    }
}

/** Beden sekmesi: kilo özeti, adım, bölümler ve bedenle ilgili bugünkü standartlar. */
@Composable
fun BodyTab() {
    val today = LocalDate.now()
    val profile by Store.profile.collectAsState()
    val weights by Store.weights.collectAsState()
    val stds by Store.standards.collectAsState()
    val sidx by Store.stdIndex.collectAsState()
    val bodyDays by Store.bodyDays.collectAsState()
    val bd = bodyDays[today]
    val last = weights.lastOrNull()
    val cur = last?.kg ?: profile.startKg
    com.omeronur.gelisio.ui.TabPage("Beden", subtitle = phaseOf(profile.bodyStart, today).label) {
        GlassCard(strong = true, onClick = { Nav.push(Screen.Body) }) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ProgressRing(((profile.startKg - cur) / (profile.startKg - profile.targetKg).coerceAtLeast(0.1)).toFloat(), diameter = 96.dp, strokeWidth = 10.dp) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(cur.kg(), style = MaterialTheme.typography.titleLarge)
                        Text("kg", style = MaterialTheme.typography.labelSmall, color = G.textSecondary)
                    }
                }
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text("${(cur - profile.targetKg).coerceAtLeast(0.0).kg()} kg kaldı", style = MaterialTheme.typography.titleMedium)
                    Text("Hedef ${profile.targetKg.kg()} kg · başlangıç ${profile.startKg.kg()}", style = MaterialTheme.typography.bodySmall)
                    Text(if (last != null) "Son tartı ${last.date.trShort()}" else "Henüz tartı yok", style = MaterialTheme.typography.labelSmall, color = G.textTertiary)
                }
            }
        }
        StepsCard()
        HealthTodayCard()
        run {
            val hp = com.omeronur.gelisio.data.HealthPlans.active(today)
            if (hp != null) GlassCard(onClick = { Nav.push(Screen.HealthPlan) }) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconBadge(GelisioIcons.physical, G.mint)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text("Sağlık planı · ${ymName(java.time.YearMonth.from(today))}", style = MaterialTheme.typography.titleMedium)
                        Text("${hp.kcalMin}–${hp.kcalMax} kcal · ${hp.protein} g protein · ay hedefi ${"%.1f".format(hp.targetKg).replace('.', ',')} kg", style = MaterialTheme.typography.bodySmall)
                    }
                    GIcon(GelisioIcons.forward, size = 16.sp, color = G.textSecondary)
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionTile(GelisioIcons.utensils, "Beslenme", "${bd?.eaten?.size ?: 0}/4 öğün yendi", Modifier.weight(1f)) { Nav.push(Screen.Nutrition) }
            SectionTile(GelisioIcons.walk, "Hareket", if ((bd?.moves?.size ?: 0) > 0) "rutin ✓" else "10 dk rutin", Modifier.weight(1f)) { Nav.push(Screen.Moves) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionTile(GelisioIcons.scale, "Kilo planı", "Tartı, faz, rehber", Modifier.weight(1f)) { Nav.push(Screen.Body) }
            SectionTile(GelisioIcons.bolt, "Boşta kaldım", "Su + 10 dk kalk", Modifier.weight(1f)) { Nav.push(Screen.Idle) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            SectionTile(GelisioIcons.shirt, "Stil", "kombin, dolap, bakım", Modifier.weight(1f)) { Nav.push(Screen.Style) }
            SectionTile(GelisioIcons.levelUp, "Güç kartı", "haftalık güç eğrisi", Modifier.weight(1f)) { Nav.push(Screen.Strength) }
        }
        val due = stds.filter { !it.archived && it.area == com.omeronur.gelisio.data.Area.BODY && com.omeronur.gelisio.data.isDue(it, sidx, today) }
        if (due.isNotEmpty()) {
            SectionTitle("Beden · bugün")
            due.sortedWith(compareBy({ sidx[it.id]?.get(today) != null }, { it.time.ifBlank { "99" } })).forEach { StandardRow(it, sidx, today) }
        }
    }
}
