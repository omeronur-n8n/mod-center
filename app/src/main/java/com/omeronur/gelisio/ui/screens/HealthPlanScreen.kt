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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omeronur.gelisio.data.BodyDay
import com.omeronur.gelisio.data.Catalog
import com.omeronur.gelisio.data.HealthPlan
import com.omeronur.gelisio.data.HealthPlans
import com.omeronur.gelisio.data.HpMeal
import com.omeronur.gelisio.data.HpMove
import com.omeronur.gelisio.data.HpRow
import com.omeronur.gelisio.data.MEAL_SLOTS
import com.omeronur.gelisio.data.Store
import com.omeronur.gelisio.data.healthReport
import com.omeronur.gelisio.ui.Nav
import com.omeronur.gelisio.ui.Screen
import com.omeronur.gelisio.ui.SubPage
import com.omeronur.gelisio.ui.components.BigNumber
import com.omeronur.gelisio.ui.components.DaysPicker
import com.omeronur.gelisio.ui.components.Divider
import com.omeronur.gelisio.ui.components.GIcon
import com.omeronur.gelisio.ui.components.GlassButton
import com.omeronur.gelisio.ui.components.GlassCard
import com.omeronur.gelisio.ui.components.GlassField
import com.omeronur.gelisio.ui.components.PrimaryButton
import com.omeronur.gelisio.ui.components.SectionTitle
import com.omeronur.gelisio.ui.components.Tag
import com.omeronur.gelisio.ui.components.TextAction
import com.omeronur.gelisio.ui.icons.GelisioIcons
import com.omeronur.gelisio.ui.theme.G
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale

private val TRL = Locale.forLanguageTag("tr")
fun ymName(ym: YearMonth) = ym.month.getDisplayName(TextStyle.FULL_STANDALONE, TRL).replaceFirstChar { it.titlecase(TRL) } + " ${ym.year}"
private fun Double.k1() = "%.1f".format(this).replace('.', ',').removeSuffix(",0")
private val DAY_SHORT = listOf("Pzt", "Sal", "Çar", "Per", "Cum", "Cmt", "Paz")

/** Bugünün plan hareketleri için işaret satırı. */
@Composable
private fun MoveTick(k: Int, m: HpMove, bd: BodyDay) {
    val id = HealthPlans.moveId(k)
    val done = id in bd.moves
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp)).clickable {
            Store.saveBodyDay(bd.copy(moves = if (done) bd.moves - id else bd.moves + id))
        }.padding(vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            Modifier.size(22.dp).clip(RoundedCornerShape(7.dp)).background(if (done) G.mint else G.glass)
                .border(1.5.dp, if (done) G.mint else G.textTertiary, RoundedCornerShape(7.dp)),
            contentAlignment = Alignment.Center,
        ) { if (done) GIcon(GelisioIcons.check, size = 13.sp, color = G.onAccent) }
        Spacer(Modifier.width(12.dp))
        Column(Modifier.weight(1f)) {
            Text(m.name, style = MaterialTheme.typography.bodyMedium, color = if (done) G.textTertiary else G.text, textDecoration = if (done) TextDecoration.LineThrough else null)
            Text("${m.dose} · ${m.place}", style = MaterialTheme.typography.labelSmall, color = G.textSecondary)
        }
    }
}

/** Beden sekmesi ve Bugün için: bugünün sporu. */
@Composable
fun HealthTodayCard(showAll: Boolean = false) {
    val today = LocalDate.now()
    val settings by Store.settings.collectAsState()
    val bodyDays by Store.bodyDays.collectAsState()
    val hp = HealthPlans.active(settings, today) ?: return
    val bd = bodyDays[today] ?: BodyDay(today)
    val due = hp.moves.withIndex().filter { it.value.dueOn(today) }
    if (due.isEmpty()) return
    val done = due.count { HealthPlans.moveId(it.index) in bd.moves }
    var open by rememberSaveable { mutableStateOf(showAll) }
    GlassCard {
        Row(Modifier.fillMaxWidth().clickable { open = !open }, verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text("Bugünün sporu", style = MaterialTheme.typography.titleMedium)
                Text("$done/${due.size} hareket · ${ymName(YearMonth.from(today))} planı", style = MaterialTheme.typography.bodySmall)
            }
            if (done == due.size) Tag("bitti", G.mint)
            Spacer(Modifier.width(6.dp))
            GIcon(if (open) GelisioIcons.down else GelisioIcons.forward, size = 16.sp, color = G.textSecondary)
        }
        if (open) {
            Spacer(Modifier.height(6.dp))
            due.forEach { (k, m) -> MoveTick(k, m, bd) }
        }
    }
}

@Composable
fun HealthPlanScreen() {
    val today = LocalDate.now()
    val ctx = LocalContext.current
    val settings by Store.settings.collectAsState()
    val bodyDays by Store.bodyDays.collectAsState()
    val weights by Store.weights.collectAsState()
    val cat by Catalog.data.collectAsState()
    val lifeIn = rememberLifeInputs()
    var ymS by rememberSaveable { mutableStateOf(YearMonth.from(today).toString()) }
    val ym = YearMonth.parse(ymS)
    val own = HealthPlans.of(settings, ym)
    val active = own ?: HealthPlans.active(settings, ym.atEndOfMonth())
    var edit by remember { mutableStateOf<String?>(null) } // "targets", "move:k", "move:new", "meal:slot:k", "emo:k", "emo:new"

    SubPage("Sağlık planı", subtitle = ymName(ym) + if (own == null && active != null) " · ${ymName(YearMonth.parse(active.ym))} planı geçerli" else "") {
        Row(verticalAlignment = Alignment.CenterVertically) {
            GlassButton("‹ ${ymName(ym.minusMonths(1))}", { ymS = ym.minusMonths(1).toString() }, Modifier.weight(1f))
            Spacer(Modifier.width(10.dp))
            GlassButton("${ymName(ym.plusMonths(1))} ›", { ymS = ym.plusMonths(1).toString() }, Modifier.weight(1f))
        }
        if (active == null) {
            GlassCard { Text("Bu ay ve öncesi için plan yok.", style = MaterialTheme.typography.bodyMedium) }
            return@SubPage
        }
        if (own == null) {
            GlassCard(strong = true) {
                Text("${ymName(ym)} planı henüz yok", style = MaterialTheme.typography.titleMedium)
                Text("${ymName(YearMonth.parse(active.ym))} planı kullanılıyor. Kopyala, sonra kilo, kalori ve sporu bu aya göre güncelle.", style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(10.dp))
                PrimaryButton("${ymName(YearMonth.parse(active.ym))} planından kopyala", {
                    val last = weights.lastOrNull()?.kg
                    HealthPlans.save(active.copy(ym = ym.toString(), startKg = last ?: active.startKg))
                    Nav.toast("${ymName(ym)} planı oluşturuldu")
                }, Modifier.fillMaxWidth(), icon = GelisioIcons.check)
            }
        }
        val p = own ?: active

        // --- Karne: plan vs gerçek ---
        if (!ym.isAfter(YearMonth.from(today))) {
            val r = healthReport(p, ym, today, bodyDays, weights, lifeIn, cat)
            SectionTitle(if (ym == YearMonth.from(today)) "Bu ay · plan ve gerçek" else "Ay karnesi")
            GlassCard(strong = true) {
                Row {
                    BigNumber(r.avgKcal?.toString() ?: "—", "ort. kcal", Modifier.weight(1f), color = if (r.avgKcal != null && r.avgKcal in p.kcalMin..p.kcalMax) G.mint else G.text)
                    BigNumber(r.avgProtein?.let { "$it g" } ?: "—", "ort. protein", Modifier.weight(1f), color = if ((r.avgProtein ?: 0) >= p.protein) G.mint else G.text)
                    BigNumber("${r.sportDays}", "spor günü", Modifier.weight(1f))
                }
                Spacer(Modifier.height(10.dp))
                val lines = listOf(
                    "Kalori hedefinde gün" to "${r.inRangeDays}/${r.mealDays} (hedef ${p.kcalMin}–${p.kcalMax})",
                    "Adım ortalaması" to (r.avgSteps?.let { "$it · hedef ${p.steps}" } ?: "veri yok"),
                    "Uyku ortalaması" to (r.avgSleep?.let { "${it.k1()} sa · hedef ${p.sleepMin.k1()}–${p.sleepMax.k1()}" } ?: "veri yok"),
                    "Kilo" to (if (r.kgFirst != null && r.kgLast != null) "${r.kgFirst.k1()} → ${r.kgLast.k1()} kg · hedef ${p.targetKg.k1()}" else "tartı yok · hedef ${p.targetKg.k1()}"),
                    "Hareket işareti" to "${r.movesDone} (${r.days} günde)",
                )
                lines.forEach { (a, b) ->
                    Row(Modifier.padding(vertical = 3.dp)) {
                        Text(a, style = MaterialTheme.typography.bodySmall, color = G.textSecondary, modifier = Modifier.weight(1f))
                        Text(b, style = MaterialTheme.typography.bodySmall)
                    }
                }
                if (r.kgLast != null && r.kgLast <= p.targetKg) Text("Ay hedefine ulaştın ✓", style = MaterialTheme.typography.labelMedium, color = G.mint)
                Text("Tartıyı diyaliz sonrası gir; karşılaştırma yalnızca girilen tartılarla yapılır.", style = MaterialTheme.typography.labelSmall, color = G.textTertiary)
            }
        }

        if (ym == YearMonth.from(today)) HealthTodayCard(showAll = true)

        // --- Beslenme hedefleri ---
        SectionTitle("Beslenme", action = if (own != null) "Düzenle" else null, onAction = { edit = "targets" })
        GlassCard {
            val rows = listOf(
                Triple("Kalori", "${p.kcalMin}–${p.kcalMax} kcal", p.limits["kcal"]),
                Triple("Protein", "${p.protein} g", p.limits["protein"]),
                Triple("Sağlıklı yağ", "${p.fat} g", p.limits["fat"]),
                Triple("Karbonhidrat", "${p.carb} g", p.limits["carb"]),
                Triple("Lif", "${p.fiber} g", p.limits["fiber"]),
            ) + (if (p.fluidMl > 0) listOf(Triple("Sıvı", "≤ ${p.fluidMl} ml", "Nefroloji sınırı")) else emptyList())
            rows.forEachIndexed { k, (a, b, c) ->
                Row(Modifier.padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(a, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                    Column(horizontalAlignment = Alignment.End) {
                        Text(b, style = MaterialTheme.typography.bodyMedium)
                        if (!c.isNullOrBlank()) Text(c, style = MaterialTheme.typography.labelSmall, color = G.textTertiary)
                    }
                }
                if (k < rows.lastIndex) Divider()
            }
            if (p.macroKcal > p.kcalMax + 30) {
                Spacer(Modifier.height(8.dp))
                Text("Makrolar ≈ ${p.macroKcal} kcal ediyor; kalori üst sınırının (${p.kcalMax}) üstünde.", style = MaterialTheme.typography.labelMedium, color = G.warning)
            }
        }

        // --- Kilo, uyku ---
        SectionTitle("Kilo ve uyku", action = if (own != null) "Düzenle" else null, onAction = { edit = "targets" })
        GlassCard {
            Row {
                BigNumber(p.startKg.k1(), "ay başı kg", Modifier.weight(1f))
                BigNumber(p.targetKg.k1(), "ay hedefi", Modifier.weight(1f), color = G.mint)
                BigNumber(p.longKg.k1(), "uzun vade", Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
            Text("Uyku ${p.sleepMin.k1()}–${p.sleepMax.k1()} saat · yatış ${p.bed} · kalkış ${p.wake}", style = MaterialTheme.typography.bodyMedium)
            Text("Adım hedefi ${p.steps}", style = MaterialTheme.typography.bodySmall)
        }

        // --- Spor ---
        SectionTitle("Egzersiz ve spor", action = if (own != null) "Ekle" else null, onAction = { edit = "move:new" })
        GlassCard {
            p.moves.forEachIndexed { k, m ->
                Row(
                    Modifier.fillMaxWidth().then(if (own != null) Modifier.clickable { edit = "move:$k" } else Modifier).padding(vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f)) {
                        Text(m.name, style = MaterialTheme.typography.bodyMedium)
                        Text(if (m.days.isEmpty()) "her gün" else m.days.sorted().joinToString(" ") { DAY_SHORT[it - 1] }, style = MaterialTheme.typography.labelSmall, color = G.textTertiary)
                    }
                    Text(m.dose, style = MaterialTheme.typography.bodySmall)
                    Spacer(Modifier.width(8.dp))
                    Tag(m.place, if (m.place.contains("Ev", true)) G.lavender else G.mint)
                }
                if (k < p.moves.lastIndex) Divider()
            }
            if (p.moves.isEmpty()) Text("Hareket yok.", style = MaterialTheme.typography.bodySmall)
        }

        // --- Duygusal & enerji ---
        SectionTitle("Duygusal ve enerji", action = if (own != null) "Ekle" else null, onAction = { edit = "emo:new" })
        GlassCard {
            p.emo.forEachIndexed { k, e ->
                Column(Modifier.fillMaxWidth().then(if (own != null) Modifier.clickable { edit = "emo:$k" } else Modifier).padding(vertical = 6.dp)) {
                    Row { Text(e.name, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f)); Text(e.target, style = MaterialTheme.typography.bodySmall, color = G.mint) }
                    if (e.limit.isNotBlank()) Text(e.limit, style = MaterialTheme.typography.labelSmall, color = G.textTertiary)
                }
                if (k < p.emo.lastIndex) Divider()
            }
        }

        // --- Öğünler ---
        SectionTitle("Öğünler · ${p.vardiyas} vardiya")
        Text("Günler sırayla döner; bugün ${p.vardiyaOf(today)}. vardiya. Yediğini Beslenme ekranında işaretlersin.", style = MaterialTheme.typography.bodySmall, color = G.textSecondary, modifier = Modifier.padding(horizontal = 4.dp))
        MEAL_SLOTS.forEach { (slot, label) ->
            val list = p.meals[slot].orEmpty()
            GlassCard {
                Text(label.uppercase(com.omeronur.gelisio.ui.components.TR), style = MaterialTheme.typography.labelSmall, color = G.lavender)
                list.forEachIndexed { k, m ->
                    Column(Modifier.fillMaxWidth().then(if (own != null) Modifier.clickable { edit = "meal:$slot:$k" } else Modifier).padding(vertical = 6.dp)) {
                        Row { Text("${k + 1}. ${m.name}", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f)); Text("~${m.kcal} kcal · ${m.protein} g", style = MaterialTheme.typography.labelSmall, color = G.textSecondary) }
                        Text(m.items.joinToString(" · "), style = MaterialTheme.typography.bodySmall, maxLines = 3)
                    }
                    if (k < list.lastIndex) Divider()
                }
                if (own != null) TextAction("+ Seçenek ekle", { edit = "meal:$slot:new" }, color = G.textSecondary)
            }
        }
        if (own != null) {
            Spacer(Modifier.height(6.dp))
            TextAction("Adım hedefini telefonda ${p.steps} yap", {
                com.omeronur.gelisio.steps.Steps.setGoal(ctx, p.steps); Nav.toast("Adım hedefi ${p.steps}")
            })
            if (own.ym != "2027-01") TextAction("${ymName(ym)} planını sil", { HealthPlans.delete(own.ym); Nav.toast("Plan silindi") }, color = G.critical)
        }
    }

    val e = edit
    if (e != null && own != null) {
        val close = { edit = null }
        when {
            e == "targets" -> TargetsDialog(own, close)
            e.startsWith("move:") -> MoveDialog(own, e.removePrefix("move:").toIntOrNull(), close)
            e.startsWith("emo:") -> EmoDialog(own, e.removePrefix("emo:").toIntOrNull(), close)
            e.startsWith("meal:") -> { val (_, slot, k) = e.split(":"); MealDialog(own, slot, k.toIntOrNull(), close) }
        }
    }
}

@Composable
private fun PlanDialog(title: String, onDismiss: () -> Unit, onSave: () -> Unit, onDelete: (() -> Unit)? = null, body: @Composable () -> Unit) {
    androidx.compose.material3.AlertDialog(
        onDismissRequest = onDismiss,
        shape = RoundedCornerShape(28.dp),
        containerColor = Color(0xFF1E0A11),
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = { Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(10.dp)) { body() } },
        confirmButton = { TextAction("Kaydet", { onSave(); onDismiss() }) },
        dismissButton = {
            Row {
                if (onDelete != null) TextAction("Sil", { onDelete(); onDismiss() }, color = G.critical)
                Spacer(Modifier.width(12.dp))
                TextAction("Vazgeç", onDismiss, color = G.textSecondary)
            }
        },
    )
}

private fun String.num() = replace(',', '.').trim().toDoubleOrNull()

@Composable
private fun TargetsDialog(p: HealthPlan, onDismiss: () -> Unit) {
    val f = remember {
        mutableStateOf(
            mapOf(
                "kcalMin" to "${p.kcalMin}", "kcalMax" to "${p.kcalMax}", "protein" to "${p.protein}", "fat" to "${p.fat}", "carb" to "${p.carb}", "fiber" to "${p.fiber}",
                "startKg" to p.startKg.k1(), "targetKg" to p.targetKg.k1(), "longKg" to p.longKg.k1(), "steps" to "${p.steps}",
                "sleepMin" to p.sleepMin.k1(), "sleepMax" to p.sleepMax.k1(), "bed" to p.bed, "wake" to p.wake, "fluidMl" to "${p.fluidMl}",
            ) + p.limits.mapKeys { "lim_${it.key}" },
        )
    }
    fun v(k: String) = f.value[k].orEmpty()
    fun set(k: String, x: String) { f.value = f.value + (k to x) }
    @Composable fun num(k: String, label: String, m: Modifier = Modifier) = GlassField(v(k), { set(k, it) }, m, label = label, keyboard = KeyboardType.Decimal, maxLength = 7)
    PlanDialog("${ymName(YearMonth.parse(p.ym))} · hedefler", onDismiss, {
        fun i(k: String, d: Int) = v(k).num()?.toInt() ?: d
        fun d(k: String, x: Double) = v(k).num() ?: x
        HealthPlans.save(
            p.copy(
                kcalMin = i("kcalMin", p.kcalMin), kcalMax = i("kcalMax", p.kcalMax), protein = i("protein", p.protein), fat = i("fat", p.fat), carb = i("carb", p.carb), fiber = i("fiber", p.fiber),
                startKg = d("startKg", p.startKg), targetKg = d("targetKg", p.targetKg), longKg = d("longKg", p.longKg), steps = i("steps", p.steps),
                sleepMin = d("sleepMin", p.sleepMin), sleepMax = d("sleepMax", p.sleepMax), bed = v("bed"), wake = v("wake"), fluidMl = i("fluidMl", 0),
                limits = listOf("kcal", "protein", "fat", "carb", "fiber").associateWith { v("lim_$it") },
            ),
        )
        Nav.toast("Plan güncellendi")
    }) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { num("kcalMin", "Kalori en az", Modifier.weight(1f)); num("kcalMax", "Kalori en çok", Modifier.weight(1f)) }
        GlassField(v("lim_kcal"), { set("lim_kcal", it) }, label = "Kalori · kritik sınır")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { num("protein", "Protein g", Modifier.weight(1f)); num("fat", "Yağ g", Modifier.weight(1f)) }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { num("carb", "Karbonhidrat g", Modifier.weight(1f)); num("fiber", "Lif g", Modifier.weight(1f)) }
        GlassField(v("lim_protein"), { set("lim_protein", it) }, label = "Protein · kritik sınır")
        GlassField(v("lim_fat"), { set("lim_fat", it) }, label = "Yağ · kritik sınır")
        GlassField(v("lim_carb"), { set("lim_carb", it) }, label = "Karbonhidrat · kritik sınır")
        GlassField(v("lim_fiber"), { set("lim_fiber", it) }, label = "Lif · kritik sınır")
        val mk = (v("protein").num() ?: 0.0) * 4 + (v("carb").num() ?: 0.0) * 4 + (v("fat").num() ?: 0.0) * 9
        Text("Makrolar ≈ ${mk.toInt()} kcal", style = MaterialTheme.typography.labelMedium, color = if (mk > (v("kcalMax").num() ?: 9e9) + 30) G.warning else G.textSecondary)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { num("startKg", "Ay başı kg", Modifier.weight(1f)); num("targetKg", "Ay hedefi kg", Modifier.weight(1f)) }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { num("longKg", "Uzun vade kg", Modifier.weight(1f)); num("steps", "Adım", Modifier.weight(1f)) }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { num("sleepMin", "Uyku en az sa", Modifier.weight(1f)); num("sleepMax", "Uyku en çok sa", Modifier.weight(1f)) }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GlassField(v("bed"), { set("bed", it) }, Modifier.weight(1f), label = "Yatış")
            GlassField(v("wake"), { set("wake", it) }, Modifier.weight(1f), label = "Kalkış")
        }
        num("fluidMl", "Günlük sıvı sınırı ml (yoksa 0)")
    }
}

@Composable
private fun MoveDialog(p: HealthPlan, k: Int?, onDismiss: () -> Unit) {
    val m = k?.let { p.moves.getOrNull(it) }
    var name by remember { mutableStateOf(m?.name.orEmpty()) }
    var dose by remember { mutableStateOf(m?.dose ?: "3 × 10") }
    var place by remember { mutableStateOf(m?.place ?: "Ev") }
    var days by remember { mutableStateOf(m?.days.orEmpty()) }
    PlanDialog(if (m == null) "Hareket ekle" else "Hareketi düzenle", onDismiss, {
        if (name.isBlank()) return@PlanDialog
        val x = HpMove(name.trim(), dose.trim(), place.trim(), days.sorted())
        HealthPlans.save(p.copy(moves = if (k != null && m != null) p.moves.toMutableList().also { it[k] = x } else p.moves + x))
    }, onDelete = if (k != null && m != null) ({ HealthPlans.save(p.copy(moves = p.moves.filterIndexed { i, _ -> i != k })) }) else null) {
        GlassField(name, { name = it }, label = "Hareket")
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GlassField(dose, { dose = it }, Modifier.weight(1f), label = "Set × tekrar")
            GlassField(place, { place = it }, Modifier.weight(1f), label = "Yer")
        }
        Text("Günler (hiçbiri seçili değilse her gün)", style = MaterialTheme.typography.labelMedium, color = G.textSecondary)
        DaysPicker(days) { days = it }
    }
}

@Composable
private fun EmoDialog(p: HealthPlan, k: Int?, onDismiss: () -> Unit) {
    val e = k?.let { p.emo.getOrNull(it) }
    var name by remember { mutableStateOf(e?.name.orEmpty()) }
    var target by remember { mutableStateOf(e?.target.orEmpty()) }
    var limit by remember { mutableStateOf(e?.limit.orEmpty()) }
    PlanDialog(if (e == null) "Gösterge ekle" else "Göstergeyi düzenle", onDismiss, {
        if (name.isBlank()) return@PlanDialog
        val x = HpRow(name.trim(), target.trim(), limit.trim())
        HealthPlans.save(p.copy(emo = if (k != null && e != null) p.emo.toMutableList().also { it[k] = x } else p.emo + x))
    }, onDelete = if (k != null && e != null) ({ HealthPlans.save(p.copy(emo = p.emo.filterIndexed { i, _ -> i != k })) }) else null) {
        GlassField(name, { name = it }, label = "Gösterge")
        GlassField(target, { target = it }, label = "Hedef aralık")
        GlassField(limit, { limit = it }, label = "Kritik sınır")
    }
}

@Composable
private fun MealDialog(p: HealthPlan, slot: String, k: Int?, onDismiss: () -> Unit) {
    val list = p.meals[slot].orEmpty()
    val m = k?.let { list.getOrNull(it) }
    var name by remember { mutableStateOf(m?.name.orEmpty()) }
    var items by remember { mutableStateOf(m?.items.orEmpty().joinToString("\n")) }
    var kcal by remember { mutableStateOf(m?.kcal?.toString() ?: "") }
    var protein by remember { mutableStateOf(m?.protein?.toString() ?: "") }
    val label = MEAL_SLOTS.first { it.first == slot }.second
    PlanDialog(if (m == null) "$label · seçenek ekle" else "$label · ${k!! + 1}. vardiya", onDismiss, {
        if (name.isBlank()) return@PlanDialog
        val x = HpMeal(name.trim(), items.lines().map { it.trim().removePrefix("•").trim() }.filter { it.isNotBlank() }, kcal.num()?.toInt() ?: 0, protein.num()?.toInt() ?: 0)
        val nl = if (k != null && m != null) list.toMutableList().also { it[k] = x } else list + x
        HealthPlans.save(p.copy(meals = p.meals + (slot to nl)))
    }, onDelete = if (k != null && m != null && list.size > 1) ({ HealthPlans.save(p.copy(meals = p.meals + (slot to list.filterIndexed { i, _ -> i != k }))) }) else null) {
        GlassField(name, { name = it }, label = "Öğün adı")
        GlassField(items, { items = it }, label = "İçerik (her satır bir madde)", singleLine = false, maxLength = 800)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            GlassField(kcal, { kcal = it }, Modifier.weight(1f), label = "kcal", keyboard = KeyboardType.Number, maxLength = 5)
            GlassField(protein, { protein = it }, Modifier.weight(1f), label = "Protein g", keyboard = KeyboardType.Number, maxLength = 4)
        }
    }
}
