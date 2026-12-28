package com.omeronur.gelisio.widget

import com.omeronur.gelisio.data.okOrNull

import android.content.Context
import android.content.Intent
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalSize
import androidx.glance.action.Action
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetManager
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.state.updateAppWidgetState
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.SetOptions
import com.google.firebase.firestore.Source
import com.omeronur.gelisio.MainActivity
import com.omeronur.gelisio.data.Store
import com.omeronur.gelisio.notify.Notifier
import com.omeronur.gelisio.steps.Steps
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

/*
 * Bölüm bölüm ana ekran widget'ları. Hepsi aynı anlık görüntüyü (snap) okur:
 *  - GelisioWidget: bugünün skoru ve kalan işler
 *  - MealsWidget: sıradaki öğün + Yedim
 *  - StepsWidget: adım, hedef, hareket rutini + Yenile
 *  - StyleWidget: günün kombini + Giydim
 */

private val SNAP = stringPreferencesKey("snap")
private val P1 = ActionParameters.Key<String>("p1")
private val P2 = ActionParameters.Key<String>("p2")
private val P3 = ActionParameters.Key<String>("p3")

// Premium vişne paleti
private val BG get() = com.omeronur.gelisio.ui.theme.Hue.bgBottom().copy(alpha = 0.95f)
private val CHERRY get() = com.omeronur.gelisio.ui.theme.Hue.accent()
private val BLUSH get() = com.omeronur.gelisio.ui.theme.Hue.soft()
private val TXT = Color(0xFFF8EEF1)
private val TXT2 = Color(0x99F8EEF1)
private val TXT3 = Color(0x59F8EEF1)
private val WARN = Color(0xFFFFC56B)
private val CHIP = Color(0x1AFFFFFF)

private fun st(c: Color, size: Int, bold: Boolean = false) =
    TextStyle(color = ColorProvider(c), fontSize = size.sp, fontWeight = if (bold) FontWeight.Bold else FontWeight.Normal)

private fun openApp(route: String): Action =
    actionStartActivity(Intent().setClassName("com.plan.gelisio", MainActivity::class.java.name).putExtra("open", route))

private fun snapOf(prefs: Preferences): JSONObject? =
    prefs[SNAP]?.let { runCatching { JSONObject(it) }.getOrNull() }?.takeIf { it.optString("date") == LocalDate.now().toString() }

@Composable
private fun Card(route: String, content: @Composable () -> Unit) {
    Box(GlanceModifier.fillMaxSize().background(BG).cornerRadius(26.dp).padding(14.dp).clickable(openApp(route))) { content() }
}

@Composable
private fun Stale(title: String) {
    Column(GlanceModifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(title, style = st(CHERRY, 13, true))
        Spacer(GlanceModifier.height(6.dp))
        Text("Yüklemek için dokun", style = st(TXT2, 12))
    }
}

@Composable
private fun Pill(text: String, action: Action, filled: Boolean = true) {
    Box(
        GlanceModifier.fillMaxWidth().height(34.dp).background(if (filled) CHERRY else CHIP).cornerRadius(17.dp).clickable(action),
        contentAlignment = Alignment.Center,
    ) { Text(text, style = st(if (filled) Color.White else TXT, 13, true)) }
}

/* ---------------- Bugün ---------------- */
class GelisioWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition
    override val sizeMode = SizeMode.Exact // gerçek boyuta göre çiz (satır sayısı yüksekliğe uyar)

    override suspend fun provideGlance(context: Context, id: GlanceId) = provideContent { Content() }

    @Composable
    private fun Content() {
        val snap = snapOf(currentState())
        val size = LocalSize.current
        Card("today") {
            if (snap == null) return@Card Stale("Gelisio · Bugün")
            val list = snap.optJSONArray("items").objs()
            val total = list.size
            val done = list.count { it.optBoolean("done") }
            val left = list.count { !it.optBoolean("handled") }
            val pct = if (total == 0) 0 else done * 100 / total
            val compact = size.width < 200.dp
            Column(GlanceModifier.fillMaxSize()) {
                Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(GlanceModifier.defaultWeight()) {
                        Text(if (compact) "O kişi" else "Bugün o kişi miydin?", style = st(TXT2, 11))
                        Text("%$pct", style = st(if (pct >= 80) CHERRY else TXT, if (compact) 26 else 30, true))
                    }
                    if (!compact) Column(horizontalAlignment = Alignment.End) {
                        Text("$done/$total", style = st(TXT, 15, true))
                        Text(if (left == 0) "tamam" else "$left kaldı", style = st(if (left == 0) CHERRY else WARN, 11))
                    }
                }
                Spacer(GlanceModifier.height(8.dp))
                LinearProgressIndicator(if (total == 0) 0f else done.toFloat() / total, GlanceModifier.fillMaxWidth().height(6.dp), ColorProvider(CHERRY), ColorProvider(CHIP))
                Spacer(GlanceModifier.height(10.dp))
                val open = list.filter { !it.optBoolean("handled") }.sortedBy { it.optString("t").ifBlank { "99" } }
                if (compact) {
                    val next = open.firstOrNull()
                    if (next == null) Text("Bugün tamam.", style = st(CHERRY, 13, true))
                    else {
                        Text(next.optString("name"), maxLines = 2, style = st(TXT, 12))
                        Spacer(GlanceModifier.height(6.dp))
                        Pill(if (next.optBoolean("dont")) "Tuttum" else "Yaptım", markItem(next))
                    }
                } else {
                    val rows = ((size.height.value - 120) / 36).toInt().coerceIn(1, 12)
                    val shown = (open + list.filter { it.optBoolean("handled") }).take(rows)
                    if (shown.isEmpty()) Text("Bugün iş yok.", style = st(TXT2, 12))
                    shown.forEach { ItemRow(it) }
                    val more = open.size - shown.count { !it.optBoolean("handled") }
                    if (more > 0) Text("+$more açık iş", style = st(TXT3, 11))
                }
            }
        }
    }

    @Composable
    private fun ItemRow(o: JSONObject) {
        val handled = o.optBoolean("handled")
        val done = o.optBoolean("done")
        Row(GlanceModifier.fillMaxWidth().height(36.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                GlanceModifier.size(26.dp).background(if (done) CHERRY else if (handled) Color(0x33FFC56B) else CHIP).cornerRadius(13.dp)
                    .let { if (handled) it else it.clickable(markItem(o)) },
                contentAlignment = Alignment.Center,
            ) { Text(if (done) "✓" else if (handled) "–" else "", style = st(if (done) Color.White else WARN, 13, true)) }
            Spacer(GlanceModifier.width(10.dp))
            Text(o.optString("name"), GlanceModifier.defaultWeight(), maxLines = 1, style = st(if (handled) TXT3 else TXT, 13))
            val t = o.optString("t")
            if (t.isNotBlank()) {
                Spacer(GlanceModifier.width(6.dp))
                Text(t, style = st(if (handled) TXT3 else BLUSH, 11))
            }
        }
    }

    private fun markItem(o: JSONObject) = actionRunCallback<MarkAction>(actionParametersOf(P1 to o.optString("k"), P2 to o.optString("id"), P3 to LocalDate.now().toString()))
}

/* ---------------- Beslenme ---------------- */
class MealsWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition
    override val sizeMode = SizeMode.Exact // gerçek boyuta göre çiz (satır sayısı yüksekliğe uyar)

    override suspend fun provideGlance(context: Context, id: GlanceId) = provideContent { Content() }

    @Composable
    private fun Content() {
        val snap = snapOf(currentState())
        val size = LocalSize.current
        Card("meals") {
            val meals = snap?.optJSONArray("meals").objs()
            if (snap == null || meals.isEmpty()) return@Card Stale("Beslenme")
            val eaten = meals.count { it.optBoolean("eaten") }
            val next = meals.firstOrNull { !it.optBoolean("eaten") }
            Column(GlanceModifier.fillMaxSize()) {
                Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(next?.optString("label")?.uppercase() ?: "ÖĞÜNLER", GlanceModifier.defaultWeight(), style = st(BLUSH, 11, true))
                    Text("$eaten/4", style = st(TXT, 13, true))
                }
                Spacer(GlanceModifier.height(6.dp))
                if (next == null) {
                    Text("4 öğün plandan.", style = st(CHERRY, 16, true))
                    Text("Protein: ${meals.sumOf { it.optInt("protein") }} g", style = st(TXT2, 12))
                    return@Column
                }
                Text(next.optString("name"), maxLines = 1, style = st(TXT, 17, true))
                val items = next.optJSONArray("items").strings()
                val lines = ((size.height.value - 150) / 18).toInt().coerceIn(1, 5)
                items.take(lines).forEach { Text("• $it", maxLines = 1, style = st(TXT2, 12)) }
                Text("~${next.optInt("kcal")} kcal · ${next.optInt("protein")} g protein", style = st(TXT3, 11))
                Spacer(GlanceModifier.defaultWeight())
                Pill("Yedim", actionRunCallback<MealAction>(actionParametersOf(P1 to next.optString("slot"), P2 to next.optString("id"), P3 to LocalDate.now().toString())))
            }
        }
    }
}

/* ---------------- Adım ve hareket ---------------- */
class StepsWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition
    override val sizeMode = SizeMode.Exact // gerçek boyuta göre çiz (satır sayısı yüksekliğe uyar)

    override suspend fun provideGlance(context: Context, id: GlanceId) = provideContent { Content() }

    @Composable
    private fun Content() {
        val snap = snapOf(currentState())
        Card("moves") {
            if (snap == null) return@Card Stale("Adım")
            val s = snap.optJSONObject("steps") ?: JSONObject()
            val n = s.optInt("n")
            val goal = s.optInt("goal", 6000).coerceAtLeast(1)
            Column(GlanceModifier.fillMaxSize()) {
                Text("ADIM", style = st(BLUSH, 11, true))
                Text("%,d".format(n).replace(',', '.'), style = st(if (n >= goal) CHERRY else TXT, 28, true))
                Text("hedef ${"%,d".format(goal).replace(',', '.')}", style = st(TXT2, 11))
                Spacer(GlanceModifier.height(6.dp))
                LinearProgressIndicator((n.toFloat() / goal).coerceIn(0f, 1f), GlanceModifier.fillMaxWidth().height(6.dp), ColorProvider(CHERRY), ColorProvider(CHIP))
                Spacer(GlanceModifier.height(6.dp))
                Text(
                    if (!s.optBoolean("sensor", true)) "Adım sensörü izni yok" else if (s.optBoolean("routine")) "Hareket rutini ✓" else "Rutin: ${s.optInt("moves")} hareket",
                    style = st(if (s.optBoolean("routine")) CHERRY else TXT2, 11),
                )
                Spacer(GlanceModifier.defaultWeight())
                Pill("Yenile", actionRunCallback<StepsAction>(), filled = false)
            }
        }
    }
}

/* ---------------- Kombin ---------------- */
class StyleWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition
    override val sizeMode = SizeMode.Exact // gerçek boyuta göre çiz (satır sayısı yüksekliğe uyar)

    override suspend fun provideGlance(context: Context, id: GlanceId) = provideContent { Content() }

    @Composable
    private fun Content() {
        val snap = snapOf(currentState())
        Card("style") {
            val o = snap?.optJSONObject("outfit")
            if (snap == null || o == null) return@Card Stale("Kombin")
            val worn = o.optBoolean("worn")
            Column(GlanceModifier.fillMaxSize()) {
                Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(if (worn) "BUGÜN GİYDİN" else "BUGÜNÜN KOMBİNİ", GlanceModifier.defaultWeight(), style = st(if (worn) CHERRY else BLUSH, 11, true))
                    Text("#${o.optInt("idx") + 1}", style = st(TXT, 13, true))
                }
                Spacer(GlanceModifier.height(6.dp))
                Text(o.optString("top"), maxLines = 2, style = st(TXT, 14, true))
                Text(o.optString("bottom"), maxLines = 1, style = st(TXT2, 12))
                Text(o.optString("shoes"), maxLines = 1, style = st(TXT2, 12))
                Spacer(GlanceModifier.defaultWeight())
                if (!worn) Pill("Giydim", actionRunCallback<WearAction>(actionParametersOf(P1 to o.optString("season"), P2 to o.optInt("idx").toString(), P3 to LocalDate.now().toString())))
            }
        }
    }
}

/* ---------------- Eylemler ---------------- */
private fun user(ctx: Context) = (if (FirebaseApp.getApps(ctx).isNotEmpty()) runCatching { FirebaseAuth.getInstance().currentUser?.uid }.getOrNull() else null)
    ?.let { FirebaseFirestore.getInstance().collection("users").document(it) }

/** Widget durumunu iyimser günceller ve tüm widget'ları yeniden çizer. */
private suspend fun patchAll(ctx: Context, patch: (JSONObject) -> Unit) {
    val m = GlanceAppWidgetManager(ctx)
    ALL.forEach { w ->
        m.getGlanceIds(w.javaClass).forEach { id ->
            updateAppWidgetState(ctx, id) { prefs ->
                val snap = prefs[SNAP]?.let { runCatching { JSONObject(it) }.getOrNull() } ?: return@updateAppWidgetState
                patch(snap)
                prefs[SNAP] = snap.toString()
            }
            w.update(ctx, id)
        }
    }
}

class MarkAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val kind = parameters[P1] ?: return
        val id = parameters[P2] ?: return
        val date = parameters[P3] ?: return
        patchAll(context) { snap -> snap.optJSONArray("items").objs().filter { it.optString("k") == kind && it.optString("id") == id }.forEach { it.put("done", true).put("handled", true) } }
        Handler(Looper.getMainLooper()).post { Notifier.mark(context.applicationContext, kind, id, date, if (kind == "h") "full" else "kept") {} }
    }
}

class MealAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val slot = parameters[P1] ?: return
        val mealId = parameters[P2] ?: return
        val date = parameters[P3] ?: return
        var all = false
        patchAll(context) { snap ->
            val meals = snap.optJSONArray("meals").objs()
            meals.filter { it.optString("slot") == slot }.forEach { it.put("eaten", true) }
            all = meals.all { it.optBoolean("eaten") }
        }
        val u = user(context) ?: return
        u.collection("bodyDays").document(date).set(mapOf("eaten" to FieldValue.arrayUnion(slot), "meals" to mapOf(slot to mealId)), SetOptions.merge())
        if (all) u.collection("standardLogs").document("seed_m_meals_$date").set(mapOf("standardId" to "seed_m_meals", "date" to date, "kept" to true, "at" to FieldValue.serverTimestamp()))
    }
}

class WearAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val season = parameters[P1] ?: return
        val idx = parameters[P2]?.toIntOrNull() ?: return
        val date = parameters[P3] ?: return
        patchAll(context) { snap -> snap.optJSONObject("outfit")?.put("worn", true) }
        val u = user(context) ?: return
        u.collection("outfits").document(date).set(mapOf("season" to season, "idx" to idx))
        u.collection("standardLogs").document("seed_s_outfit_$date").set(mapOf("standardId" to "seed_s_outfit", "date" to date, "kept" to true, "at" to FieldValue.serverTimestamp()))
    }
}

class StepsAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val ctx = context.applicationContext
        Handler(Looper.getMainLooper()).post { Steps.read(ctx) { Notifier.refreshSurfaces(ctx) } }
    }
}

/* ---------------- Alıcılar ---------------- */
private val ALL: List<GlanceAppWidget> get() = listOf(GelisioWidget(), MealsWidget(), StepsWidget(), StyleWidget())

abstract class BaseReceiver : GlanceAppWidgetReceiver() {
    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        Handler(Looper.getMainLooper()).post { Notifier.refreshSurfaces(context.applicationContext) }
    }
}

class GelisioWidgetReceiver : BaseReceiver() { override val glanceAppWidget: GlanceAppWidget = GelisioWidget() }
class MealsWidgetReceiver : BaseReceiver() { override val glanceAppWidget: GlanceAppWidget = MealsWidget() }
class StepsWidgetReceiver : BaseReceiver() { override val glanceAppWidget: GlanceAppWidget = StepsWidget() }
class StyleWidgetReceiver : BaseReceiver() { override val glanceAppWidget: GlanceAppWidget = StyleWidget() }

/* ---------------- Anlık görüntü ---------------- */
private fun JSONArray?.objs(): List<JSONObject> = if (this == null) emptyList() else (0 until length()).map { getJSONObject(it) }
private fun JSONArray?.strings(): List<String> = if (this == null) emptyList() else (0 until length()).map { getString(it) }

object WidgetSync {
    /** Bugünün işlerini, öğünü, adımı ve kombini tüm widget'lara yazar. Widget yoksa bir şey yapmaz. */
    fun publish(ctx: Context, date: LocalDate, items: List<Notifier.Item>, future: String, done: () -> Unit = {}) {
        val main = Handler(Looper.getMainLooper())
        val arr = JSONArray()
        items.forEach { i ->
            arr.put(JSONObject().put("k", i.kind).put("id", i.id).put("name", i.name).put("t", i.time).put("done", i.done).put("handled", i.handled).put("dont", i.dont))
        }
        val plan = Notifier.planJson(ctx)
        val d = date.toString()
        val finish = { eaten: Set<String>, worn: Boolean, moves: Int, routine: Boolean ->
            val meals = JSONArray()
            plan?.optJSONObject("meals")?.optJSONArray(d).objs().forEach { m -> meals.put(JSONObject(m.toString()).put("eaten", m.optString("slot") in eaten)) }
            val outfit = plan?.optJSONObject("outfitX")?.optJSONObject(d)?.let { JSONObject(it.toString()).put("worn", worn) }
            val steps = JSONObject().put("n", Steps.cached(ctx)).put("goal", Steps.goal(ctx)).put("moves", moves).put("routine", routine)
                .put("sensor", Steps.available(ctx) && Steps.permitted(ctx))
            val json = JSONObject().put("date", d).put("future", future).put("items", arr).put("meals", meals).put("steps", steps)
                .apply { if (outfit != null) put("outfit", outfit) }.toString()
            CoroutineScope(Dispatchers.Default).launch {
                runCatching {
                    val m = GlanceAppWidgetManager(ctx)
                    ALL.forEach { w ->
                        m.getGlanceIds(w.javaClass).forEach { id ->
                            updateAppWidgetState(ctx, id) { it[SNAP] = json }
                            w.update(ctx, id)
                        }
                    }
                }
                main.post(done)
            }
            Unit
        }
        val routineDone = items.any { it.kind == "s" && it.id == "seed_m_routine" && it.done }
        if (Store.loaded.value) {
            val bd = Store.bodyDays.value[date]
            return finish(bd?.eaten.orEmpty(), Store.outfits.value[date] != null, bd?.moves?.size ?: 0, routineDone)
        }
        val u = user(ctx) ?: return finish(emptySet(), false, 0, routineDone)
        u.collection("bodyDays").document(d).get(Source.CACHE).addOnCompleteListener { b ->
            // Önbellekte belge yoksa görev başarısız döner: boş kabul et, çökme.
            @Suppress("UNCHECKED_CAST")
            val eaten = runCatching { (b.okOrNull()?.get("eaten") as? List<String>).orEmpty().toSet() }.getOrDefault(emptySet())
            @Suppress("UNCHECKED_CAST")
            val moves = runCatching { (b.okOrNull()?.get("moves") as? List<String>).orEmpty().size }.getOrDefault(0)
            u.collection("outfits").document(d).get(Source.CACHE).addOnCompleteListener { o ->
                runCatching { finish(eaten, o.okOrNull()?.exists() == true, moves, routineDone) }
                    .onFailure { com.omeronur.gelisio.CrashLog.note(ctx, "widget", it); main.post(done) }
            }
        }
    }
}
