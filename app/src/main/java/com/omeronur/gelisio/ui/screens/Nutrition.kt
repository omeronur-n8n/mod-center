@file:OptIn(ExperimentalLayoutApi::class)

package com.omeronur.gelisio.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalUriHandler
import com.omeronur.gelisio.data.RecipeHit
import com.omeronur.gelisio.data.Recipes
import com.omeronur.gelisio.ui.components.GlassField
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.omeronur.gelisio.data.BodyDay
import com.omeronur.gelisio.data.Catalog
import com.omeronur.gelisio.data.MEAL_SLOTS
import com.omeronur.gelisio.data.Meal
import com.omeronur.gelisio.data.Move
import com.omeronur.gelisio.data.Store
import com.omeronur.gelisio.data.proteinTarget
import com.omeronur.gelisio.data.HealthPlans
import com.omeronur.gelisio.data.dayPlan
import com.omeronur.gelisio.data.nextMeal
import com.omeronur.gelisio.data.routineFor
import com.omeronur.gelisio.ui.Nav
import com.omeronur.gelisio.ui.Screen
import com.omeronur.gelisio.ui.SubPage
import com.omeronur.gelisio.ui.components.BigNumber
import com.omeronur.gelisio.ui.components.Chip
import com.omeronur.gelisio.ui.components.Divider
import com.omeronur.gelisio.ui.components.GIcon
import com.omeronur.gelisio.ui.components.GlassButton
import com.omeronur.gelisio.ui.components.GlassCard
import com.omeronur.gelisio.ui.components.IconBadge
import com.omeronur.gelisio.ui.components.PrimaryButton
import com.omeronur.gelisio.ui.components.SectionTitle
import com.omeronur.gelisio.ui.components.Tag
import com.omeronur.gelisio.ui.components.TextAction
import com.omeronur.gelisio.ui.components.pressable
import com.omeronur.gelisio.ui.icons.GelisioIcons
import com.omeronur.gelisio.ui.theme.G
import java.time.LocalDate


fun saltColor(s: String): Color = when (s) {
    "yüksek" -> G.critical
    "orta" -> G.warning
    else -> G.lavender
}

private fun markStdByMetric(metric: String, date: LocalDate, kept: Boolean?) {
    Store.standards.value.firstOrNull { it.metric == metric && !it.archived }?.let { Store.setStd(it.id, date, kept) }
}

@Composable
fun NutritionScreen() {
    val today = LocalDate.now()
    val cat by Catalog.data.collectAsState()
    val bodyDays by Store.bodyDays.collectAsState()
    val profile by Store.profile.collectAsState()
    val bd = bodyDays[today] ?: BodyDay(today)
    val sessionDay = today.dayOfWeek.value in profile.dialysisDays
    val settingsS by Store.settings.collectAsState()
    val hp = HealthPlans.active(settingsS, today)
    val plan = dayPlan(today, cat, bd, sessionDay)
    val chosen = MEAL_SLOTS.map { (slot, label) -> Triple(slot, label, plan[slot]) }
    val kcal = chosen.sumOf { it.third?.kcal ?: 0 }
    val protein = chosen.sumOf { it.third?.protein ?: 0 }
    val eatenProtein = chosen.filter { it.first in bd.eaten }.sumOf { it.third?.protein ?: 0 }

    SubPage("Beslenme", subtitle = if (hp != null) "Sağlık planı · ${hp.vardiyaOf(today)}. vardiya · hedef ${hp.kcalMin}–${hp.kcalMax} kcal" else if (sessionDay) "Seans günü · taşınabilir seçenekler önde" else "Bugünün 4 öğünü") {
        GlassCard(strong = true) {
            Row {
                BigNumber("$kcal", "kcal plan", Modifier.weight(1f))
                BigNumber("$protein g", "protein plan", Modifier.weight(1f), color = if (protein >= proteinTarget) G.mint else G.text)
                BigNumber("${bd.eaten.size}/4", "öğün yendi", Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
            Text("Yenen proteinler: $eatenProtein g / hedef $proteinTarget g", style = MaterialTheme.typography.bodySmall)
        }

        chosen.forEach { (slot, label, meal) ->
            if (meal != null) MealCard(slot, label, meal, slot in bd.eaten, bd, today)
        }

        RecipeSearchCard()

        if (cat.meals.isEmpty()) GlassCard { Text("Katalog yüklenemedi. İnternet bağlantısını kontrol et.", style = MaterialTheme.typography.bodyMedium) }

        SectionTitle("Notlar")
        GlassCard {
            Row(verticalAlignment = Alignment.Top) {
                IconBadge(GelisioIcons.warning, G.warning, size = 32.dp)
                Spacer(Modifier.width(12.dp))
                Text(cat.notes["diet"].orEmpty(), style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(10.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Tag("Tuz: düşük", saltColor("düşük"))
                Tag("orta", saltColor("orta"))
                Tag("yüksek", saltColor("yüksek"))
            }
            Spacer(Modifier.height(6.dp))
            TextAction("Tabak kuralı ve plan → Beden", { Nav.push(Screen.Body) })
        }
        Text("Katalog: ${cat.origin.ifBlank { "—" }} · ${cat.updated}", style = MaterialTheme.typography.labelSmall, color = G.textTertiary)
    }
}

@Composable
private fun MealCard(slot: String, label: String, meal: Meal, eaten: Boolean, bd: BodyDay, today: LocalDate) {
    val cat = Catalog.data.value
    var pick by rememberSaveable(slot) { mutableStateOf(false) }
    val opts = HealthPlans.active(today)?.options(slot) ?: cat.meals[slot].orEmpty()
    var recipe by rememberSaveable(slot) { mutableStateOf(false) }
    GlassCard(strong = eaten) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label.uppercase(com.omeronur.gelisio.ui.components.TR), Modifier.weight(1f), style = MaterialTheme.typography.labelSmall, color = G.lavender)
            if (meal.salt.isNotBlank()) Tag("tuz: ${meal.salt}", saltColor(meal.salt))
            meal.tags.firstOrNull { it.startsWith("v") && it.length <= 3 }?.let { Tag("${it.drop(1)}. vardiya", G.lavender) }
        }
        Spacer(Modifier.height(6.dp))
        Text(meal.name, style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(6.dp))
        meal.items.forEach { Bullet(it) }
        Spacer(Modifier.height(6.dp))
        Text("~${meal.kcal} kcal · ${meal.protein} g protein", style = MaterialTheme.typography.bodySmall, color = G.textSecondary)
        Spacer(Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            if (eaten) {
                GlassButton("Yendi ✓", {
                    val next = bd.copy(eaten = bd.eaten - slot)
                    Store.saveBodyDay(next)
                    markStdByMetric("meals", today, null)
                }, Modifier.weight(1f), color = G.mint)
            } else {
                PrimaryButton("Yedim", {
                    val next = bd.copy(eaten = bd.eaten + slot, meals = bd.meals + (slot to meal.id))
                    Store.saveBodyDay(next)
                    if (next.eaten.size >= MEAL_SLOTS.size) {
                        markStdByMetric("meals", today, true)
                        Nav.toast("4 öğün plandan. +1 oy")
                    } else Nav.toast("$label kaydedildi")
                }, Modifier.weight(1f), icon = GelisioIcons.check)
            }
            GlassButton("Değiştir", {
                nextMeal(slot, meal, cat, today)?.let { Store.saveBodyDay(bd.copy(meals = bd.meals + (slot to it.id))) }
            }, Modifier.weight(1f), icon = GelisioIcons.review)
        }
        if (meal.url.isNotBlank()) {
            val uri = LocalUriHandler.current
            TextAction("Tarifi aç · ${android.net.Uri.parse(meal.url).host?.removePrefix("www.").orEmpty()} ›", { uri.openUri(meal.url) }, color = G.mint)
        }
        if (slot != "snack") {
            TextAction(if (recipe) "Tarifleri kapat" else "Tarif bul · ${Recipes.NAME}", { recipe = !recipe }, color = G.lavender)
            AnimatedVisibility(recipe) { RecipeResults(Recipes.queryFor(meal), max = 4) }
        }
        TextAction(if (pick) "Seçenekleri kapat" else "Tüm seçenekler (${opts.size})", { pick = !pick }, color = G.textSecondary)
        AnimatedVisibility(pick) {
            Column {
                opts.forEachIndexed { i, m ->
                    Row(
                        Modifier.fillMaxWidth().pressable({
                            Store.saveBodyDay(bd.copy(meals = bd.meals + (slot to m.id)))
                            pick = false
                        }).padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(m.name, style = MaterialTheme.typography.titleSmall, color = if (m.id == meal.id) G.mint else G.text)
                            Text(m.items.joinToString(" · "), style = MaterialTheme.typography.bodySmall, maxLines = 2)
                        }
                        Spacer(Modifier.width(8.dp))
                        Text("${m.protein} g", style = MaterialTheme.typography.labelMedium, color = G.textSecondary)
                    }
                    if (i < opts.lastIndex) Divider()
                }
            }
        }
    }
}

/* ---------------- Nefis Yemek Tarifleri ---------------- */

private sealed interface RecipeState { data object Loading : RecipeState; data class Ok(val hits: List<RecipeHit>) : RecipeState; data object Fail : RecipeState }

/** Bir sorgunun sonuçları: başlıklar uygulamada, tarif sitede açılır. */
@Composable
private fun RecipeResults(query: String, max: Int = 6) {
    val uri = LocalUriHandler.current
    var state by remember(query) { mutableStateOf<RecipeState>(RecipeState.Loading) }
    LaunchedEffect(query) {
        state = RecipeState.Loading
        state = Recipes.search(query).fold({ RecipeState.Ok(it) }, { RecipeState.Fail })
    }
    Column {
        when (val s = state) {
            RecipeState.Loading -> Text("“$query” aranıyor…", style = MaterialTheme.typography.bodySmall, color = G.textSecondary, modifier = Modifier.padding(vertical = 8.dp))
            RecipeState.Fail -> Text("Sonuçlar uygulamaya çekilemedi. Aşağıdan sitede aç.", style = MaterialTheme.typography.bodySmall, color = G.warning, modifier = Modifier.padding(vertical = 8.dp))
            is RecipeState.Ok -> {
                if (s.hits.isEmpty()) Text("“$query” için tarif bulunamadı.", style = MaterialTheme.typography.bodySmall, color = G.textSecondary, modifier = Modifier.padding(vertical = 8.dp))
                s.hits.take(max).forEachIndexed { i, h ->
                    Row(Modifier.fillMaxWidth().pressable({ uri.openUri(h.link) }).padding(vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(h.title, style = MaterialTheme.typography.titleSmall, maxLines = 2)
                            if (h.info.isNotBlank()) Text(h.info, style = MaterialTheme.typography.labelSmall, color = G.textTertiary)
                        }
                        Spacer(Modifier.width(8.dp))
                        Text("Aç ›", style = MaterialTheme.typography.labelMedium, color = G.lavender)
                    }
                    if (i < minOf(max, s.hits.size) - 1) Divider()
                }
            }
        }
        TextAction("Tüm sonuçlar · ${Recipes.NAME} ›", { uri.openUri(Recipes.searchUrl(query)) }, color = G.lavender)
    }
}

/** Serbest tarif araması. */
@Composable
private fun RecipeSearchCard() {
    var text by rememberSaveable { mutableStateOf("") }
    var query by rememberSaveable { mutableStateOf<String?>(null) }
    GlassCard {
        Text("Tarif ara · ${Recipes.NAME}", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(8.dp))
        GlassField(text, { text = it }, label = "Yemek adı", placeholder = "Örn. tavuk sote, mercimek çorbası", maxLength = 60)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("tavuk sote", "fırın köfte", "mercimek çorbası").forEach { s -> Chip(s, query == s, { text = s; query = s }) }
        }
        Spacer(Modifier.height(8.dp))
        PrimaryButton("Ara", { query = text.trim() }, Modifier.fillMaxWidth(), icon = GelisioIcons.utensils, enabled = text.isNotBlank())
        query?.takeIf { it.isNotBlank() }?.let { RecipeResults(it) }
    }
}

@Composable
fun MovesScreen() {
    val today = LocalDate.now()
    val cat by Catalog.data.collectAsState()
    val bodyDays by Store.bodyDays.collectAsState()
    val profile by Store.profile.collectAsState()
    val sidx by Store.stdIndex.collectAsState()
    val bd = bodyDays[today] ?: BodyDay(today)
    val sessionDay = today.dayOfWeek.value in profile.dialysisDays
    var routineId by rememberSaveable { mutableStateOf<String?>(null) }
    val routine = cat.routines.firstOrNull { it.id == routineId } ?: routineFor(sessionDay, cat)
    val moves = routine?.moves.orEmpty().mapNotNull { id -> cat.moves.firstOrNull { it.id == id } }
    val doneN = moves.count { it.id in bd.moves }
    val routineStd = Store.standards.value.firstOrNull { it.metric == "move" && !it.archived }
    val routineDone = routineStd != null && sidx[routineStd.id]?.get(today) == true

    SubPage("Hareket", subtitle = if (sessionDay) "Seans günü · sadece oturarak" else "Yormayan vücut ağırlığı rutini", bottom = {
        if (routineDone) {
            GlassButton("Bugünün rutini tamam ✓", {}, Modifier.fillMaxWidth(), color = G.mint)
        } else {
            PrimaryButton("Rutini bitirdim", {
                Store.saveBodyDay(bd.copy(moves = bd.moves + moves.map { it.id }))
                routineStd?.let { Store.setStd(it.id, today, true) }
                Nav.toast("Hareket yapıldı. +1 oy")
            }, Modifier.fillMaxWidth(), icon = GelisioIcons.check, enabled = moves.isNotEmpty())
        }
    }) {
        StepsCard()
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            cat.routines.forEach { r -> Chip(r.name, r.id == routine?.id, { routineId = r.id }) }
        }
        if (routine != null) {
            GlassCard(strong = true) {
                Text(routine.name, style = MaterialTheme.typography.titleLarge)
                Text(routine.whenText, style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(8.dp))
                Text("$doneN/${moves.size} hareket", style = MaterialTheme.typography.labelMedium, color = G.lavender)
            }
        }
        moves.forEach { m -> MoveCard(m, m.id in bd.moves, sessionDay) { done -> Store.saveBodyDay(bd.copy(moves = if (done) bd.moves + m.id else bd.moves - m.id)) } }

        SectionTitle("Güvenlik")
        GlassCard {
            Row(verticalAlignment = Alignment.Top) {
                IconBadge(GelisioIcons.warning, G.warning, size = 32.dp)
                Spacer(Modifier.width(12.dp))
                Text(cat.notes["moves"].orEmpty(), style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(8.dp))
            Text("İlham: Mark Lauren, You Are Your Own Gym — ekipmansız vücut ağırlığı çalışması. Hareketler bu ilkeyle en hafif sürümlerinden seçildi; kitaptaki programın kendisi değil.", style = MaterialTheme.typography.bodySmall, color = G.textTertiary)
        }
    }
}

@Composable
private fun MoveCard(m: Move, done: Boolean, sessionDay: Boolean, onToggle: (Boolean) -> Unit) {
    var open by rememberSaveable(m.id) { mutableStateOf(false) }
    GlassCard(onClick = { open = !open }, strong = done) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier.size(30.dp).clip(CircleShape).background(if (done) G.mint else Color(0x14FFFFFF)).pressable({ onToggle(!done) }),
                contentAlignment = Alignment.Center,
            ) { if (done) GIcon(GelisioIcons.check, size = 13.sp, color = G.onAccent) }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(m.name, style = MaterialTheme.typography.titleSmall)
                Text("${m.area} · ${m.dose}", style = MaterialTheme.typography.bodySmall)
            }
            if (m.session) Tag("seans günü uygun", G.lavender)
            else if (sessionDay) Tag("seans günü değil", G.warning)
        }
        AnimatedVisibility(open) {
            Column(Modifier.padding(top = 12.dp)) {
                m.how.forEachIndexed { i, step -> Bullet("${i + 1}. $step") }
                Spacer(Modifier.height(6.dp))
                Text("Kolay: ${m.easier}", style = MaterialTheme.typography.bodySmall)
                Text("Zor: ${m.harder}", style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}

@Composable
fun StepsCard() {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val steps by com.omeronur.gelisio.steps.Steps.today.collectAsState()
    var goal by androidx.compose.runtime.remember { androidx.compose.runtime.mutableIntStateOf(com.omeronur.gelisio.steps.Steps.goal(ctx)) }
    var permitted by androidx.compose.runtime.remember { mutableStateOf(runCatching { com.omeronur.gelisio.steps.Steps.permitted(ctx) }.getOrDefault(true)) }
    val available = androidx.compose.runtime.remember { runCatching { com.omeronur.gelisio.steps.Steps.available(ctx) }.getOrDefault(true) }
    // Önizleme/test ortamında izin başlatıcı yok; o durumda düğme sadece ayarlara yönlendirir.
    val hasRegistry = androidx.activity.compose.LocalActivityResultRegistryOwner.current != null
    val launcher = if (hasRegistry) androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) { ok ->
        permitted = ok
        if (ok) com.omeronur.gelisio.steps.Steps.read(ctx)
    } else null
    androidx.compose.runtime.LaunchedEffect(permitted) { if (permitted) runCatching { com.omeronur.gelisio.steps.Steps.read(ctx) } }
    GlassCard(strong = true) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            com.omeronur.gelisio.ui.components.ProgressRing((steps.toFloat() / goal).coerceIn(0f, 1f), diameter = 92.dp, strokeWidth = 9.dp) {
                GIcon(GelisioIcons.walk, size = 22.sp, color = G.mint)
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text("%,d".format(steps).replace(',', '.'), style = MaterialTheme.typography.headlineMedium)
                Text("adım · hedef ${"%,d".format(goal).replace(',', '.')}", style = MaterialTheme.typography.bodySmall)
                Text("Hedefe ulaşınca adım standardı kendiliğinden işaretlenir.", style = MaterialTheme.typography.labelSmall, color = G.textTertiary)
            }
        }
        Spacer(Modifier.height(10.dp))
        when {
            !available -> Text("Bu telefonda adım sensörü yok.", style = MaterialTheme.typography.bodySmall, color = G.warning)
            !permitted -> PrimaryButton("Adım sayarı aç", {
                if (android.os.Build.VERSION.SDK_INT >= 29) launcher?.launch(android.Manifest.permission.ACTIVITY_RECOGNITION)
            }, Modifier.fillMaxWidth(), icon = GelisioIcons.walk)
            else -> com.omeronur.gelisio.ui.components.Stepper("${goal / 1000} bin", {
                goal = (goal - 1000).coerceAtLeast(2000); com.omeronur.gelisio.steps.Steps.setGoal(ctx, goal)
            }, {
                goal = (goal + 1000).coerceAtMost(15000); com.omeronur.gelisio.steps.Steps.setGoal(ctx, goal)
            })
        }
    }
}
