package com.omeronur.gelisio.ui.screens

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.omeronur.gelisio.data.CAN_DO
import com.omeronur.gelisio.data.CEFR
import com.omeronur.gelisio.data.LANG_SKILLS
import com.omeronur.gelisio.data.LIFE_CATS
import com.omeronur.gelisio.data.LangLog
import com.omeronur.gelisio.data.LifeGoal
import com.omeronur.gelisio.data.LifeInputs
import com.omeronur.gelisio.data.LifeSettings
import com.omeronur.gelisio.data.MEval
import com.omeronur.gelisio.data.MKind
import com.omeronur.gelisio.data.MetricDef
import com.omeronur.gelisio.data.MonthReport
import com.omeronur.gelisio.data.Store
import com.omeronur.gelisio.data.allLangs
import com.omeronur.gelisio.data.langCfg
import com.omeronur.gelisio.data.langMinutes
import com.omeronur.gelisio.data.langRoadmap
import com.omeronur.gelisio.data.lifeCat
import com.omeronur.gelisio.data.markdown
import com.omeronur.gelisio.data.overall
import com.omeronur.gelisio.data.monthReport
import com.omeronur.gelisio.data.skillOf
import com.omeronur.gelisio.data.status
import com.omeronur.gelisio.data.target
import com.omeronur.gelisio.ui.Nav
import com.omeronur.gelisio.ui.Screen
import com.omeronur.gelisio.ui.SubPage
import com.omeronur.gelisio.ui.components.Chip
import com.omeronur.gelisio.ui.components.DateField
import com.omeronur.gelisio.ui.components.Divider
import com.omeronur.gelisio.ui.components.EditableList
import com.omeronur.gelisio.ui.components.GlassButton
import com.omeronur.gelisio.ui.components.GlassCard
import com.omeronur.gelisio.ui.components.GlassField
import com.omeronur.gelisio.ui.components.IconGlassButton
import com.omeronur.gelisio.ui.components.PrimaryButton
import com.omeronur.gelisio.ui.components.ProgressRing
import com.omeronur.gelisio.ui.components.SectionTitle
import com.omeronur.gelisio.ui.components.Stepper
import com.omeronur.gelisio.ui.components.TR
import com.omeronur.gelisio.ui.components.Tag
import com.omeronur.gelisio.ui.components.TextAction
import com.omeronur.gelisio.ui.components.TimeField
import com.omeronur.gelisio.ui.components.ToggleRow
import com.omeronur.gelisio.ui.components.trLong
import com.omeronur.gelisio.ui.icons.GelisioIcons
import com.omeronur.gelisio.ui.theme.G
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle

fun YearMonth.trName(): String = month.getDisplayName(TextStyle.FULL, TR).replaceFirstChar { it.titlecase(TR) } + " $year"

/** Otomatik kaynakları (uyku, ekran süresi) son günler için yaşam belgelerine yazar. */
object LifeAuto {
    suspend fun sync(ctx: Context) = withContext(Dispatchers.IO) {
        val today = LocalDate.now()
        runCatching {
            if (com.omeronur.gelisio.integr.Health.available(ctx)) {
                com.omeronur.gelisio.integr.Health.sleepByDay(ctx, 35).forEach { (d, min) ->
                    if (min > 0) Store.setLifeAuto(d, mapOf("auto_sleep" to Math.round(min / 6.0) / 10.0))
                }
            }
        }
        runCatching {
            if (com.omeronur.gelisio.focus.ScreenTime.granted(ctx)) {
                (0..6).forEach { back ->
                    val d = today.minusDays(back.toLong())
                    com.omeronur.gelisio.focus.ScreenTime.today(ctx, d)?.let { day -> Store.setLifeAuto(d, mapOf("auto_social" to day.distractMin.toDouble())) }
                }
            }
        }
    }
}

@Composable
fun rememberLifeInputs(): LifeInputs {
    val life by Store.life.collectAsState()
    val months by Store.lifeMonths.collectAsState()
    val goals by Store.lifeGoals.collectAsState()
    val settings by Store.settings.collectAsState()
    val bodyDays by Store.bodyDays.collectAsState()
    val sessions by Store.sessions.collectAsState()
    val projects by Store.projects.collectAsState()
    val days by Store.days.collectAsState()
    val habits by Store.habits.collectAsState()
    val logs by Store.logIndex.collectAsState()
    val stds by Store.standards.collectAsState()
    val sidx by Store.stdIndex.collectAsState()
    val langLogs by Store.langLogs.collectAsState()
    val words by Store.words.collectAsState()
    val profile by Store.profile.collectAsState()
    val ctx = LocalContext.current
    return LifeInputs(
        life, months, goals, LifeSettings.targets(settings), LifeSettings.off(settings), bodyDays, sessions, projects, days,
        habits, logs, stds, sidx, langLogs, words, allLangs(profile), { langCfg(profile, it) },
        com.omeronur.gelisio.steps.Steps.goal(ctx),
        Store.weeks.collectAsState().value, Store.weights.collectAsState().value, profile.startKg, profile.targetKg,
        com.omeronur.gelisio.data.Kpi.targets(settings), com.omeronur.gelisio.data.Kpi.split(settings), com.omeronur.gelisio.data.Kpi.focus(settings),
        com.omeronur.gelisio.data.ValueAdd.get(settings),
    )
}

/* ---------------- Yaşam paneli ---------------- */

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LifeHubScreen() {
    val ctx = LocalContext.current
    LaunchedEffect(Unit) { LifeAuto.sync(ctx) }
    val today = LocalDate.now()
    val ym = YearMonth.from(today)
    val inputs = rememberLifeInputs()
    val r = remember(inputs) { monthReport(ym, today, inputs) }
    val entered = inputs.life[today].orEmpty().keys.count { !it.startsWith("auto_") }
    SubPage("Yaşam karnesi", subtitle = "${ym.trName()} · ${today.dayOfMonth}/${ym.lengthOfMonth()}. gün") {
        GlassCard(strong = true) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ProgressRing((r.score ?: 0) / 100f, diameter = 86.dp, strokeWidth = 8.dp) {
                    Text(r.score?.toString() ?: "—", style = MaterialTheme.typography.headlineSmall)
                }
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text("Bu ayın gidişatı", style = MaterialTheme.typography.titleMedium)
                    r.best?.let { Text("En iyi: ${it.cat.emoji} ${it.cat.title} ${it.score}", style = MaterialTheme.typography.bodySmall, color = G.lavender) }
                    r.worst?.takeIf { it != r.best }?.let { Text("En zayıf: ${it.cat.emoji} ${it.cat.title} ${it.score}", style = MaterialTheme.typography.bodySmall, color = G.warning) }
                    Text("Bugün $entered ölçüm girildi", style = MaterialTheme.typography.labelSmall, color = G.textSecondary)
                }
            }
            Spacer(Modifier.height(12.dp))
            PrimaryButton("Bugünü gir", { Nav.push(Screen.LifeDaily()) }, Modifier.fillMaxWidth(), icon = GelisioIcons.edit)
            Spacer(Modifier.height(8.dp))
            GlassButton("44 KPI paneli · hızlı giriş, detay, ayın 1'i, yedek", { Nav.push(Screen.Kpi(0)) }, Modifier.fillMaxWidth(), icon = GelisioIcons.check, color = G.lavender)
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                GlassButton("Aylık karne", { Nav.push(Screen.MonthReport()) }, Modifier.weight(1f), icon = GelisioIcons.scoreboard)
                GlassButton("Ay sonu girişi", { Nav.push(Screen.LifeMonthly()) }, Modifier.weight(1f), icon = GelisioIcons.scale)
            }
        }
        SectionTitle("Alanlar", action = "Hedefler", onAction = { Nav.push(Screen.LifeTargets) })
        r.cats.forEach { c ->
            GlassCard(onClick = {
                when (c.cat.key) {
                    "lang" -> Nav.push(Screen.Languages)
                    "career", "assets" -> Nav.push(Screen.LifeMonthly())
                    "money" -> Nav.push(Screen.LifeMonthly())
                    else -> Nav.push(Screen.LifeDaily(cat = c.cat.key))
                }
            }, padding = 14.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(c.cat.emoji, style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(c.cat.title, style = MaterialTheme.typography.titleMedium)
                        Text(
                            c.rows.filter { it.score != null }.take(3).joinToString(" · ") { "${status(it.score)} ${it.label.substringBefore(" · ")}" }.ifBlank { c.note.ifBlank { c.cat.why } },
                            style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis,
                        )
                    }
                    Text(c.score?.toString() ?: "—", style = MaterialTheme.typography.titleLarge, color = scoreColor(c.score))
                }
            }
        }
        if (inputs.off.isNotEmpty()) Text("Kapalı alanlar: " + inputs.off.joinToString { lifeCat(it).title } + " · Hedefler'den aç.", style = MaterialTheme.typography.labelSmall, color = G.textTertiary)
        SectionTitle("Hobiler")
        GlassCard(onClick = { Nav.push(Screen.Hobbies) }) {
            val hs = LifeSettings.hobbies(Store.settings.collectAsState().value)
            Text(if (hs.isEmpty()) "Hobi listeni oluştur, öneriler arasından seç" else hs.joinToString(" · "), style = MaterialTheme.typography.bodyMedium)
        }
    }
}

fun scoreColor(s: Int?) = when {
    s == null -> G.textTertiary
    s >= 90 -> G.lavender
    s >= 60 -> G.warning
    else -> G.critical
}

/* ---------------- Günlük giriş ---------------- */

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LifeDailyScreen(cat: String?) {
    val ctx = LocalContext.current
    LaunchedEffect(Unit) { LifeAuto.sync(ctx) }
    var date by rememberSaveable { mutableStateOf(LocalDate.now()) }
    var only by rememberSaveable { mutableStateOf(cat) }
    val inputs = rememberLifeInputs()
    val day = inputs.life[date].orEmpty()
    val cats = LIFE_CATS.filter { c -> c.key !in inputs.off && c.metrics.any { it.input && it.kind != MKind.MONTH && it.key !in com.omeronur.gelisio.data.SHARED_BY_KPI } }
    SubPage("Günlük ölçüm", subtitle = date.trLong()) {
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            (0..6).forEach { back ->
                val d = LocalDate.now().minusDays(back.toLong())
                Chip(if (back == 0) "Bugün" else if (back == 1) "Dün" else "${d.dayOfMonth}.${d.monthValue}", date == d, { date = d })
            }
        }
        Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Chip("Tümü", only == null, { only = null })
            cats.forEach { c -> Chip("${c.emoji} ${c.title}", only == c.key, { only = c.key }) }
        }
        cats.filter { only == null || it.key == only }.forEach { c ->
            SectionTitle("${c.emoji} ${c.title}")
            GlassCard(padding = 14.dp) {
                c.metrics.filter { it.input && it.kind != MKind.MONTH && it.key !in com.omeronur.gelisio.data.SHARED_BY_KPI }.forEachIndexed { i, def ->
                    if (i > 0) { Spacer(Modifier.height(8.dp)); Divider(); Spacer(Modifier.height(8.dp)) }
                    MetricInput(def, date, day, inputs)
                }
            }
        }
        Text("Otomatik ölçümler (adım, uyku, derin odak, ekran süresi, akşam kapanışı) kendiliğinden dolar; elle girersen seninki geçerli olur. Enerji, duygusal ve mental sağlık, kafa dağıtma ve sabah planı yalnızca 44 KPI hızlı girişinde sorulur.", style = MaterialTheme.typography.labelSmall, color = G.textTertiary)
        GlassButton("44 KPI hızlı girişi", { Nav.push(Screen.Kpi(0)) }, Modifier.fillMaxWidth(), color = G.lavender)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MetricInput(def: MetricDef, date: LocalDate, day: Map<String, Double>, inputs: LifeInputs) {
    val manual = day[def.key]
    val auto = if (manual == null) com.omeronur.gelisio.data.dayValue(def.key, date, inputs) else null
    val t = target(def, inputs.targets)
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(def.label, style = MaterialTheme.typography.bodyLarge)
                val sub = listOfNotNull(
                    def.hint.ifBlank { null },
                    auto?.let { "otomatik: " + (if (def.kind == MKind.BOOL) "evet" else fmtNum(it) + " " + def.unit) + (if (def.auto.isNotBlank()) " (${def.auto})" else "") },
                ).joinToString(" · ")
                if (sub.isNotBlank()) Text(sub, style = MaterialTheme.typography.bodySmall)
            }
            if (manual != null) TextAction("Temizle", { Store.setLife(date, def.key, null) }, color = G.textSecondary)
        }
        Spacer(Modifier.height(6.dp))
        when (def.kind) {
            MKind.BOOL -> Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Chip("Evet", manual == 1.0, { Store.setLife(date, def.key, 1.0) })
                Chip("Hayır", manual == 0.0, { Store.setLife(date, def.key, 0.0) })
            }
            MKind.SCALE -> Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                (1..5).forEach { v -> Chip("$v", manual == v.toDouble(), { Store.setLife(date, def.key, v.toDouble()) }) }
            }
            MKind.TIME -> TimeField("Saat", manual?.let { "%02d:%02d".format((it / 60).toInt() % 24, (it % 60).toInt()) } ?: "", { s ->
                com.omeronur.gelisio.data.parseTime(s)?.let { Store.setLife(date, def.key, (it.hour * 60 + it.minute).toDouble()) }
            })
            else -> {
                val cur = manual ?: auto
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Stepper(cur?.let { fmtNum(it) } ?: "—", {
                        Store.setLife(date, def.key, ((cur ?: 0.0) - def.step).coerceAtLeast(0.0))
                    }, {
                        val nv = (cur ?: 0.0) + def.step
                        Store.setLife(date, def.key, if (def.max > 0) nv.coerceAtMost(def.max) else nv)
                    })
                    Spacer(Modifier.width(10.dp))
                    NumField(manual, def.unit, Modifier.weight(1f)) { Store.setLife(date, def.key, it) }
                }
                if (t > 0 && def.eval != MEval.NONE) Text(
                    "hedef " + (if (def.higherBetter && def.eval != MEval.LIMIT) "≥ " else "≤ ") + fmtNum(t) + " " + def.unit,
                    style = MaterialTheme.typography.labelSmall, color = G.textTertiary,
                )
            }
        }
    }
}

fun fmtNum(v: Double): String = if (v == v.toLong().toDouble()) "%,d".format(v.toLong()).replace(',', '.') else "%.1f".format(v).replace('.', ',')

@Composable
fun NumField(value: Double?, unit: String, modifier: Modifier = Modifier, onSave: (Double?) -> Unit) {
    var text by remember(value) { mutableStateOf(value?.let { fmtNum(it).replace(".", "") } ?: "") }
    GlassField(text, { s ->
        text = s.filter { it.isDigit() || it == ',' || it == '.' }
        val v = text.replace(".", "").replace(',', '.').toDoubleOrNull()
        if (text.isBlank()) onSave(null) else if (v != null) onSave(v)
    }, modifier, placeholder = "yaz ($unit)".replace(" ()", ""), keyboard = KeyboardType.Decimal, maxLength = 12)
}

/* ---------------- Ay sonu: para + kariyer + varlık ---------------- */

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LifeMonthlyScreen(ymStr: String?) {
    var ym by rememberSaveable { mutableStateOf(ymStr ?: YearMonth.now().toString()) }
    val y = YearMonth.parse(ym)
    val months by Store.lifeMonths.collectAsState()
    val goals by Store.lifeGoals.collectAsState()
    val settings by Store.settings.collectAsState()
    val targets = LifeSettings.targets(settings)
    val m = months[ym].orEmpty()
    var editGoal by remember { mutableStateOf<LifeGoal?>(null) }
    SubPage("Ay sonu girişi", subtitle = y.trName()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconGlassButton(GelisioIcons.back, { ym = y.minusMonths(1).toString() }, size = 38.dp)
            Text(y.trName(), Modifier.weight(1f).padding(horizontal = 12.dp), style = MaterialTheme.typography.titleMedium)
            IconGlassButton(GelisioIcons.forward, { if (y.isBefore(YearMonth.now())) ym = y.plusMonths(1).toString() }, size = 38.dp)
        }
        val money = lifeCat("money")
        SectionTitle("${money.emoji} ${money.title}")
        GlassCard(padding = 14.dp) {
            money.metrics.filter { it.input }.forEachIndexed { i, def ->
                if (i > 0) Spacer(Modifier.height(10.dp))
                Text(def.label, style = MaterialTheme.typography.bodyLarge)
                if (def.hint.isNotBlank()) Text(def.hint, style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(4.dp))
                NumField(m[def.key], "₺") { Store.setLifeMonth(ym, def.key, it) }
                val t = target(def, targets)
                if (def.key in setOf("essential", "lifestyle", "growth_spend")) Text(if (t > 0) "bütçe/hedef ${fmtNum(t)} ₺" else "Bütçeyi Hedefler'den gir", style = MaterialTheme.typography.labelSmall, color = G.textTertiary)
            }
            val inc = m["income"]; val sav = m["saved"]
            if (inc != null && inc > 0 && sav != null) {
                Spacer(Modifier.height(10.dp))
                Text("Birikim oranı: %${(sav / inc * 100).toInt()} · hedef %${target(money.metrics.first { it.key == "save_rate" }, targets).toInt()}", style = MaterialTheme.typography.titleMedium, color = G.lavender)
            }
        }
        listOf("spirit", "career", "assets").forEach { ck ->
            val c = lifeCat(ck)
            SectionTitle("${c.emoji} ${c.title}", action = "Hedef ekle", onAction = { editGoal = LifeGoal(cat = ck, group = c.goalGroups.first().first) })
            val gs = goals.filter { it.cat == ck && !it.archived }
            if (gs.isEmpty()) Text(when (ck) {
                "spirit" -> "Henüz hedef yok. Örn: İş: \"Satış görüşmesi tekniği\" %100 · Sosyal: \"Topluluk önünde konuşma\" · Tutku: \"Hat sanatı temel kurs\" · Dini: \"Bir tefsir dersini bitir\". Birim % olursa her ay ilerlemeni yüzde girersin."
                else -> "Henüz hedef yok. Örn: \"Aylık ciro\" 100.000 ₺, \"Yeni müşteri\" 3 adet, \"Acil durum fonu\" 6 aylık gider."
            }, style = MaterialTheme.typography.bodySmall, color = G.textTertiary)
            c.goalGroups.forEach { (gk, gl) ->
                val list = gs.filter { it.group == gk }
                if (list.isEmpty()) return@forEach
                Text(gl, style = MaterialTheme.typography.labelMedium, color = G.textSecondary)
                list.forEach { g ->
                    GlassCard(padding = 14.dp, onLongClick = { editGoal = g }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f)) {
                                Text(g.title, style = MaterialTheme.typography.titleMedium)
                                val v = g.valueAt(ym)
                                Text("Hedef ${fmtNum(g.target)} ${g.unit}" + (g.deadline?.let { " · ${it.monthValue}/${it.year}" } ?: "") +
                                    (v?.let { " · %${if (g.target > 0) (v / g.target * 100).toInt() else 0}" } ?: ""), style = MaterialTheme.typography.bodySmall)
                            }
                            IconGlassButton(GelisioIcons.edit, { editGoal = g }, size = 34.dp, color = G.textSecondary)
                        }
                        Spacer(Modifier.height(6.dp))
                        NumField(g.progress[ym], "${g.unit} · ${y.trName()} değeri") { v ->
                            Store.saveLifeGoal(g.copy(progress = if (v == null) g.progress - ym else g.progress + (ym to v)))
                        }
                    }
                }
            }
        }
    }
    editGoal?.let { g -> GoalDialog(g, { editGoal = null }) }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun GoalDialog(g: LifeGoal, onDismiss: () -> Unit) {
    var title by remember { mutableStateOf(g.title) }
    var unit by remember { mutableStateOf(g.unit.ifBlank { if (g.cat == "spirit") "%" else "₺" }) }
    var target by remember { mutableStateOf(if (g.target > 0) fmtNum(g.target).replace(".", "") else "") }
    var group by remember { mutableStateOf(g.group) }
    var deadline by remember { mutableStateOf(g.deadline) }
    val c = lifeCat(g.cat)
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = com.omeronur.gelisio.ui.theme.Hue.surfaceHigh(),
        title = { Text(if (g.id.isBlank()) "Yeni hedef" else "Hedefi düzenle", style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(Modifier.horizontalScroll(rememberScrollState(), enabled = false)) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    c.goalGroups.forEach { (k, l) -> Chip(l.removeSuffix(" hedefleri"), group == k, { group = k }) }
                }
                Spacer(Modifier.height(8.dp))
                GlassField(title, { title = it }, label = "Hedef", placeholder = "Örn. Aylık ciro", maxLength = 60)
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    GlassField(target, { target = it.filter { ch -> ch.isDigit() || ch == ',' } }, Modifier.weight(1f), label = "Hedef değer", keyboard = KeyboardType.Decimal)
                    GlassField(unit, { unit = it }, Modifier.width(90.dp), label = "Birim", maxLength = 10)
                }
                Spacer(Modifier.height(8.dp))
                DateField("Son tarih (isteğe bağlı)", deadline, { deadline = it })
                if (g.id.isNotBlank()) {
                    Spacer(Modifier.height(8.dp))
                    TextAction("Hedefi sil", { Store.deleteLifeGoal(g.id); onDismiss() }, color = G.critical)
                }
            }
        },
        confirmButton = {
            TextAction("Kaydet", {
                val t = target.replace(',', '.').toDoubleOrNull() ?: 0.0
                if (title.isNotBlank()) { Store.saveLifeGoal(g.copy(title = title.trim(), unit = unit.trim(), target = t, group = group, deadline = deadline)); onDismiss() }
            })
        },
        dismissButton = { TextAction("Vazgeç", onDismiss, color = G.textSecondary) },
    )
}

/* ---------------- Hedefler ve alanlar ---------------- */

@Composable
fun LifeTargetsScreen() {
    val settings by Store.settings.collectAsState()
    val targets = LifeSettings.targets(settings)
    val off = LifeSettings.off(settings)
    SubPage("Hedefler ve alanlar", subtitle = "Karnede hangi değerin tam puan sayılacağı") {
        LIFE_CATS.forEach { c ->
            SectionTitle("${c.emoji} ${c.title}")
            GlassCard(padding = 14.dp) {
                ToggleRow("Karnede göster", c.key !in off, { LifeSettings.toggle(c.key) })
                c.metrics.filter { it.eval != MEval.NONE && it.key != "active" }.forEach { def ->
                    Divider()
                    Spacer(Modifier.height(6.dp))
                    Text(def.label, style = MaterialTheme.typography.bodyLarge)
                    Text(
                        when (def.eval) {
                            MEval.RATE -> "Ayın en az yüzde kaçı \"evet\" olsun"
                            MEval.SD -> "Günler arası en fazla sapma (${def.unit.removeSuffix(" sapma")})"
                            MEval.LIMIT -> "Günlük üst limit (${def.unit})"
                            MEval.COUNT -> "Ayda en fazla kaç gün"
                            MEval.SUM -> "Aylık toplam (${def.unit})"
                            else -> (if (def.higherBetter) "En az" else "En fazla") + " (${def.unit})"
                        } + if (def.target <= 0) " · varsayılan yok" else " · varsayılan ${fmtNum(def.target)}",
                        style = MaterialTheme.typography.bodySmall,
                    )
                    Spacer(Modifier.height(4.dp))
                    NumField(targets[def.key] ?: def.target.takeIf { it > 0 }, def.unit) { LifeSettings.setTarget(def.key, it) }
                    Spacer(Modifier.height(6.dp))
                }
                if (c.key == "walk") Text("Adım hedefi Hareket ekranındaki adım hedefinle aynı.", style = MaterialTheme.typography.labelSmall, color = G.textTertiary)
                if (c.key == "lang") Text("Dil hedefleri her dilin kendi ayarındaki günlük dakika ve kelime hedefinden gelir.", style = MaterialTheme.typography.labelSmall, color = G.textTertiary)
            }
        }
    }
}

/* ---------------- Hobiler ---------------- */

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun HobbiesScreen() {
    val settings by Store.settings.collectAsState()
    val hs = LifeSettings.hobbies(settings)
    val today = LocalDate.now()
    val inputs = rememberLifeInputs()
    val month = com.omeronur.gelisio.data.monthDates(YearMonth.from(today), today).sumOf { com.omeronur.gelisio.data.dayValue("hobby_min", it, inputs) ?: 0.0 }
    SubPage("Hobiler", subtitle = "Bu ay ${fmtNum(month)} dk hobi") {
        SectionTitle("Listem")
        EditableList(hs, { LifeSettings.setHobbies(it) }, "Hobi ekle", "Örn. Resim")
        GlassButton("Hobi projesi aç (seans ve beceri takibi)", { Nav.push(Screen.ProjectEditor(kind = "hobby")) }, Modifier.fillMaxWidth(), color = G.lavender)
        SectionTitle("Öneriler")
        LifeSettings.HOBBY_IDEAS.forEach { (group, items) ->
            Text(group, style = MaterialTheme.typography.labelMedium, color = G.textSecondary)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                items.forEach { h -> Chip(h, h in hs, { LifeSettings.setHobbies(if (h in hs) hs - h else hs + h) }) }
            }
        }
    }
}

/* ---------------- Aylık karne ---------------- */

@Composable
fun MonthReportScreen(ymStr: String?) {
    val ctx = LocalContext.current
    LaunchedEffect(Unit) { LifeAuto.sync(ctx) }
    val today = LocalDate.now()
    var ym by rememberSaveable { mutableStateOf(ymStr ?: (if (today.dayOfMonth <= 3) YearMonth.from(today).minusMonths(1) else YearMonth.from(today)).toString()) }
    val y = YearMonth.parse(ym)
    val inputs = rememberLifeInputs()
    val r = remember(inputs, ym) { monthReport(y, today, inputs) }
    val prev = remember(inputs, ym) { monthReport(y.minusMonths(1), today, inputs) }
    SubPage("Aylık karne", subtitle = y.trName(), actions = {
        IconGlassButton(GelisioIcons.forward, { shareReport(ctx, r, inputs) }, size = 40.dp, color = G.textSecondary)
    }) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconGlassButton(GelisioIcons.back, { ym = y.minusMonths(1).toString() }, size = 38.dp)
            Text(y.trName(), Modifier.weight(1f).padding(horizontal = 12.dp), style = MaterialTheme.typography.titleMedium)
            IconGlassButton(GelisioIcons.forward, { if (y.isBefore(YearMonth.from(today))) ym = y.plusMonths(1).toString() }, size = 38.dp)
        }
        GlassCard(strong = true) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                ProgressRing((r.score ?: 0) / 100f, diameter = 96.dp, strokeWidth = 9.dp) {
                    Text(r.score?.toString() ?: "—", style = MaterialTheme.typography.headlineMedium)
                }
                Spacer(Modifier.width(16.dp))
                Column(Modifier.weight(1f)) {
                    Text("Genel puan", style = MaterialTheme.typography.titleMedium)
                    val d = if (r.score != null && prev.score != null) r.score!! - prev.score!! else null
                    d?.let { Text((if (it >= 0) "▲ +" else "▼ ") + "$it geçen aya göre", style = MaterialTheme.typography.bodySmall, color = if (it >= 0) G.lavender else G.warning) }
                    r.best?.let { Text("Güçlü: ${it.cat.emoji} ${it.cat.title}", style = MaterialTheme.typography.bodySmall) }
                    r.worst?.takeIf { it != r.best }?.let { Text("Önce bunu düzelt: ${it.cat.emoji} ${it.cat.title}", style = MaterialTheme.typography.bodySmall, color = G.warning) }
                }
            }
        }
        val kr = remember(inputs, ym) { com.omeronur.gelisio.data.kpiReport(y, today, inputs) }
        val kprev = remember(inputs, ym) { com.omeronur.gelisio.data.kpiReport(y.minusMonths(1), today, inputs) }
        SectionTitle("44 KPI · 10 kategori", action = "Detay", onAction = { Nav.push(Screen.Kpi(1)) })
        GlassCard(padding = 12.dp) {
            TableHeader(listOf("Kategori" to 2.2f, "Bu ay" to 1f, "Geçen ay" to 1f))
            kr.forEachIndexed { idx, c ->
                Divider()
                TableRow(listOf("${c.cat.emoji} ${c.cat.n}. ${c.cat.title}" to 2.2f, (c.pct?.let { "%$it" } ?: "—") to 1f, (kprev[idx].pct?.let { "%$it" } ?: "—") to 1f), scoreColor(c.pct))
            }
            Divider()
            TableRow(listOf("Genel" to 2.2f, (kr.overall()?.let { "%$it" } ?: "—") to 1f, (kprev.overall()?.let { "%$it" } ?: "—") to 1f), scoreColor(kr.overall()))
        }
        // Alan puanları özet tablosu
        SectionTitle("Alan puanları")
        GlassCard(padding = 12.dp) {
            TableHeader(listOf("Alan" to 2.2f, "Bu ay" to 1f, "Geçen ay" to 1f))
            r.cats.forEach { c ->
                Divider()
                val p = prev.cats.firstOrNull { it.cat.key == c.cat.key }?.score
                TableRow(listOf("${c.cat.emoji} ${c.cat.title}" to 2.2f, (c.score?.toString() ?: "—") to 1f, (p?.toString() ?: "—") to 1f), scoreColor(c.score))
            }
        }
        r.cats.forEach { c -> CatTable(c) }
        GlassButton("Karneyi paylaş (tablo)", { shareReport(ctx, r, inputs) }, Modifier.fillMaxWidth(), icon = GelisioIcons.forward)
        Text("✅ hedefte · 🟡 %60+ · 🔴 altında · Gün = veri girilen gün sayısı. Veri olmayan ölçüt puana katılmaz.", style = MaterialTheme.typography.labelSmall, color = G.textTertiary)
    }
}

@Composable
private fun CatTable(c: com.omeronur.gelisio.data.CatReport) {
    SectionTitle("${c.cat.emoji} ${c.cat.title}" + (c.score?.let { " · $it/100" } ?: ""))
    GlassCard(padding = 12.dp) {
        if (c.rows.isEmpty()) {
            Text(c.note.ifBlank { "Bu ay veri yok." }, style = MaterialTheme.typography.bodySmall)
            if (c.cat.key in setOf("career", "assets")) TextAction("Hedef ekle", { Nav.push(Screen.LifeMonthly()) })
            return@GlassCard
        }
        TableHeader(listOf("Ölçüt" to 2f, "Hedef" to 1.2f, "Sonuç" to 1.6f, "" to 0.45f))
        c.rows.forEach { r ->
            Divider()
            Row(Modifier.fillMaxWidth().padding(vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(2f)) {
                    Text(r.label, style = MaterialTheme.typography.bodyMedium)
                    Text("${r.days} gün" + (r.prev?.let { " · önceki: $it" } ?: ""), style = MaterialTheme.typography.labelSmall, color = G.textTertiary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Text(r.target, Modifier.weight(1.2f), style = MaterialTheme.typography.bodySmall, color = G.textSecondary)
                Text(r.result + when (r.trend) { 1 -> " ▲"; -1 -> " ▼"; else -> "" }, Modifier.weight(1.6f), style = MaterialTheme.typography.bodySmall)
                Text(status(r.score), Modifier.weight(0.45f))
            }
        }
    }
}

@Composable
private fun TableHeader(cols: List<Pair<String, Float>>) {
    Row(Modifier.fillMaxWidth().padding(bottom = 6.dp)) {
        cols.forEach { (t, w) -> Text(t.uppercase(TR), Modifier.weight(w), style = MaterialTheme.typography.labelSmall, color = G.textSecondary) }
    }
}

@Composable
private fun TableRow(cols: List<Pair<String, Float>>, accent: androidx.compose.ui.graphics.Color) {
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        cols.forEachIndexed { i, (t, w) ->
            Text(t, Modifier.weight(w), style = MaterialTheme.typography.bodyMedium, color = if (i == 1) accent else G.text, fontWeight = if (i == 1) FontWeight.SemiBold else null)
        }
    }
}

fun shareReport(ctx: Context, r: MonthReport, i: LifeInputs) {
    val k = com.omeronur.gelisio.data.kpiReport(r.ym, LocalDate.now(), i)
    val text = r.markdown() + "\n" + com.omeronur.gelisio.data.kpiMarkdown(r.ym, k, i.focus[r.ym.toString()].orEmpty())
    ctx.startActivity(
        Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text), "Aylık karne")
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
    )
}

/* ---------------- Dil detayı ---------------- */

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun LangDetailScreen(key: String) {
    val profile by Store.profile.collectAsState()
    val settings by Store.settings.collectAsState()
    val logs by Store.langLogs.collectAsState()
    val words by Store.words.collectAsState()
    val def = allLangs(profile).firstOrNull { it.key == key } ?: return
    val cfg = langCfg(profile, key)
    val plan = LifeSettings.langPlan(settings, key)
    val today = LocalDate.now()
    val ym = YearMonth.from(today)
    val monthLogs = logs.filter { it.lang == key && YearMonth.from(it.date) == ym }
    val weekStart = com.omeronur.gelisio.data.weekStart(today)
    val weekLogs = logs.filter { it.lang == key && !it.date.isBefore(weekStart) }
    var skill by rememberSaveable { mutableStateOf("Dinleme") }
    var editWhy by remember { mutableStateOf(false) }
    fun save(p: com.omeronur.gelisio.data.LangPlan) = LifeSettings.saveLangPlan(key, p)

    SubPage("${def.flag} ${def.label}", subtitle = "${plan.level} → ${plan.target}" + (plan.targetDate?.let { " · ${it.monthValue}/${it.year}" } ?: "")) {
        GlassCard(strong = true) {
            val lvlIdx = CEFR.indexOf(plan.level).coerceAtLeast(0)
            val tgtIdx = CEFR.indexOf(plan.target).coerceAtLeast(lvlIdx)
            Text("Seviye", style = MaterialTheme.typography.labelMedium, color = G.textSecondary)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                CEFR.forEach { l -> Chip(l, plan.level == l, { save(plan.copy(level = l, target = if (CEFR.indexOf(plan.target) < CEFR.indexOf(l)) l else plan.target)) }) }
            }
            Spacer(Modifier.height(8.dp))
            Text("Hedef seviye", style = MaterialTheme.typography.labelMedium, color = G.textSecondary)
            Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                CEFR.drop(1).forEach { l -> Chip(l, plan.target == l, { save(plan.copy(target = l)) }) }
            }
            Spacer(Modifier.height(8.dp))
            DateField("Hedef tarih", plan.targetDate, { save(plan.copy(targetDate = it)) })
            Spacer(Modifier.height(8.dp))
            val steps = (tgtIdx - lvlIdx).coerceAtLeast(0)
            // Yaklaşık: bir CEFR basamağı ~ 150–200 saat (Latin dışı alfabe ve Arapça daha uzun).
            val hoursPerStep = when (key) { "ar", "ot", "ru" -> 220; else -> 160 }
            val need = steps * hoursPerStep
            val done = logs.filter { it.lang == key }.sumOf { it.minutes } / 60
            Text("Hedefe kabaca $need saat çalışma · şu ana kadar $done saat kayıtlı", style = MaterialTheme.typography.bodySmall)
            plan.targetDate?.let { td ->
                val daysLeft = java.time.temporal.ChronoUnit.DAYS.between(today, td).coerceAtLeast(1)
                val perDay = ((need - done).coerceAtLeast(0) * 60.0 / daysLeft).toInt()
                Text("Tarihe yetişmek için günde ~$perDay dk gerekir (şu anki hedefin ${cfg.goalMin} dk)", style = MaterialTheme.typography.bodySmall, color = if (perDay > cfg.goalMin) G.warning else G.lavender)
            }
            Text("Saat tahmini CEFR basamak başına yaygın kabul edilen aralıktır; kişiye göre değişir.", style = MaterialTheme.typography.labelSmall, color = G.textTertiary)
        }

        SectionTitle("Neden öğreniyorum", action = if (editWhy) "Tamam" else "Düzenle", onAction = { editWhy = !editWhy })
        GlassCard(padding = 14.dp) {
            if (editWhy) GlassField(plan.why, { save(plan.copy(why = it)) }, placeholder = "Örn. Rusya'daki müşterilerle konuşmak", singleLine = false, maxLength = 300)
            else Text(plan.why.ifBlank { "Bir cümleyle yaz; zorlandığında hatırlatılır." }, style = MaterialTheme.typography.bodyMedium, color = if (plan.why.isBlank()) G.textTertiary else G.text)
        }

        SectionTitle("Beceri kaydı · bugün ${langMinutes(logs, key, today, today)} dk")
        GlassCard(padding = 14.dp) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                LANG_SKILLS.forEach { s -> Chip(s, skill == s, { skill = s }) }
            }
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                listOf(10, 20, 30, 45).forEach { m ->
                    GlassButton("+$m", {
                        Store.addLangLog(LangLog(lang = key, date = today, minutes = m, kind = skill))
                        Nav.toast("${def.label} · $skill +$m dk")
                    }, Modifier.weight(1f))
                }
            }
        }

        SectionTitle("Haftalık beceri planı")
        GlassCard(padding = 14.dp) {
            val weekBy = weekLogs.groupBy { skillOf(it.kind) }.mapValues { (_, l) -> l.sumOf { it.minutes } }
            LANG_SKILLS.forEach { s ->
                val goal = plan.skills[s] ?: 0
                val got = weekBy[s] ?: 0
                Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(s, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    Text("$got/$goal dk", Modifier.width(80.dp), style = MaterialTheme.typography.labelMedium, color = if (goal > 0 && got >= goal) G.lavender else G.textSecondary)
                    TextAction("−", { save(plan.copy(skills = plan.skills + (s to (goal - 15).coerceAtLeast(0)))) }, color = G.textSecondary)
                    TextAction("+", { save(plan.copy(skills = plan.skills + (s to goal + 15))) })
                }
            }
            (weekBy["Genel"])?.let { Text("Beceri seçilmeden kaydedilen: $it dk", style = MaterialTheme.typography.labelSmall, color = G.textTertiary) }
            Text("Toplam plan: ${plan.skills.values.sum()} dk/hafta · günlük hedefin ${cfg.goalMin * 7} dk/hafta eder", style = MaterialTheme.typography.labelSmall, color = G.textTertiary)
        }

        SectionTitle("Bu ay")
        GlassCard(padding = 14.dp) {
            val days = monthLogs.map { it.date }.toSet().size
            val newCards = words.count { it.lang == key && YearMonth.from(it.createdAt) == ym }
            val due = words.count { it.lang == key && !it.due.isAfter(today) }
            Text("${monthLogs.sumOf { it.minutes }} dk · $days aktif gün · $newCards yeni kelime · bugün $due kart tekrar", style = MaterialTheme.typography.bodyMedium)
            Spacer(Modifier.height(8.dp))
            GlassButton("Kelime kartları", { Nav.push(Screen.Vocab(key)) }, Modifier.fillMaxWidth(), color = G.lavender)
            if (com.omeronur.gelisio.data.langTag(key, def.label) != null) {
                Spacer(Modifier.height(6.dp))
                GlassButton("Konuşma pratiği", { Nav.push(Screen.SpeakPractice(key)) }, Modifier.fillMaxWidth(), color = G.lavender)
            }
        }

        SectionTitle("Yol haritası")
        GlassCard(padding = 10.dp) {
            val road = langRoadmap(key, def.label)
            road.forEachIndexed { i, step ->
                val id = "road:$i"
                Row(Modifier.fillMaxWidth().padding(vertical = 2.dp), verticalAlignment = Alignment.CenterVertically) {
                    Chip(if (id in plan.done) "✓" else "${i + 1}", id in plan.done, { save(plan.copy(done = if (id in plan.done) plan.done - id else plan.done + id)) })
                    Spacer(Modifier.width(10.dp))
                    Text(step, Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium, color = if (id in plan.done) G.textSecondary else G.text)
                }
            }
            Text("${road.indices.count { "road:$it" in plan.done }}/${road.size} adım", style = MaterialTheme.typography.labelSmall, color = G.textTertiary, modifier = Modifier.padding(8.dp))
        }

        val levels = CEFR.drop(1).filter { CEFR.indexOf(it) <= CEFR.indexOf(plan.target).coerceAtLeast(1) }
        SectionTitle("Yapabilirim listesi")
        levels.forEach { l ->
            val items = CAN_DO[l].orEmpty()
            val got = items.indices.count { "$l:$it" in plan.done }
            GlassCard(padding = 12.dp) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(l, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
                    Tag("$got/${items.size}", if (got == items.size) G.lavender else G.textSecondary)
                }
                items.forEachIndexed { i, t ->
                    val id = "$l:$i"
                    ToggleRow(t, id in plan.done, { save(plan.copy(done = if (it) plan.done + id else plan.done - id)) })
                }
                if (got == items.size && CEFR.indexOf(plan.level) < CEFR.indexOf(l)) {
                    TextAction("Seviyemi $l yap", { save(plan.copy(level = l)) })
                }
            }
        }

        SectionTitle("Kaynaklar")
        EditableList(plan.resources, { save(plan.copy(resources = it)) }, "Kaynak ekle", "Örn. Busuu, kurs kitabı, YouTube kanalı")
    }
}

