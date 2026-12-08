package com.omeronur.gelisio.widget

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
import com.omeronur.gelisio.MainActivity
import com.omeronur.gelisio.notify.Notifier
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

private val SNAP = stringPreferencesKey("snap")
private val KIND = ActionParameters.Key<String>("kind")
private val ID = ActionParameters.Key<String>("id")
private val DATE = ActionParameters.Key<String>("date")
private val KEY = ActionParameters.Key<String>("key")

private val BG = Color(0xF20E121B)
private val MINT = Color(0xFF7CF5D2)
private val LAV = Color(0xFF8B7CFF)
private val TXT = Color(0xFFF2F4F8)
private val TXT2 = Color(0x99F2F4F8)
private val TXT3 = Color(0x59F2F4F8)
private val WARN = Color(0xFFFFC56B)
private val CHIP = Color(0x1AFFFFFF)

/** Ana ekran widget'ı: bugünün skoru, kalan işler, tek dokunuşla işaretleme. */
class GelisioWidget : GlanceAppWidget() {
    override val stateDefinition = PreferencesGlanceStateDefinition
    override val sizeMode = SizeMode.Responsive(setOf(DpSize(120.dp, 120.dp), DpSize(250.dp, 140.dp), DpSize(250.dp, 260.dp), DpSize(320.dp, 380.dp)))

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent { Content() }
    }

    @Composable
    private fun Content() {
        val prefs = currentState<Preferences>()
        val snap = prefs[SNAP]?.let { runCatching { JSONObject(it) }.getOrNull() }
        val size = LocalSize.current
        val open = actionStartActivity(Intent().setClassName("com.plan.gelisio", MainActivity::class.java.name).putExtra("open", "today"))
        Box(
            GlanceModifier.fillMaxSize().background(BG).cornerRadius(26.dp).padding(14.dp).clickable(open),
        ) {
            val today = LocalDate.now().toString()
            if (snap == null || snap.optString("date") != today) {
                Column(GlanceModifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically, horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("Gelisio", style = TextStyle(color = ColorProvider(MINT), fontSize = 13.sp, fontWeight = FontWeight.Bold))
                    Spacer(GlanceModifier.height(6.dp))
                    Text("Bugünü yüklemek için dokun", style = TextStyle(color = ColorProvider(TXT2), fontSize = 12.sp))
                }
                return@Box
            }
            val items = snap.optJSONArray("items") ?: JSONArray()
            val list = (0 until items.length()).map { items.getJSONObject(it) }
            val total = list.size
            val done = list.count { it.optBoolean("done") }
            val left = list.count { !it.optBoolean("handled") }
            val pct = if (total == 0) 0 else done * 100 / total
            val compact = size.width < 200.dp

            Column(GlanceModifier.fillMaxSize()) {
                Row(GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(GlanceModifier.defaultWeight()) {
                        Text(if (compact) "O kişi" else "Bugün o kişi miydin?", style = TextStyle(color = ColorProvider(TXT2), fontSize = 11.sp))
                        Text("%$pct", style = TextStyle(color = ColorProvider(if (pct >= 80) MINT else TXT), fontSize = if (compact) 26.sp else 30.sp, fontWeight = FontWeight.Bold))
                    }
                    if (!compact) {
                        Column(horizontalAlignment = Alignment.End) {
                            Text("$done/$total", style = TextStyle(color = ColorProvider(TXT), fontSize = 15.sp, fontWeight = FontWeight.Bold))
                            Text(if (left == 0) "tamam" else "$left kaldı", style = TextStyle(color = ColorProvider(if (left == 0) MINT else WARN), fontSize = 11.sp))
                        }
                    }
                }
                Spacer(GlanceModifier.height(8.dp))
                LinearProgressIndicator(
                    progress = if (total == 0) 0f else done.toFloat() / total,
                    modifier = GlanceModifier.fillMaxWidth().height(6.dp),
                    color = ColorProvider(MINT),
                    backgroundColor = ColorProvider(CHIP),
                )
                Spacer(GlanceModifier.height(10.dp))

                val openItems = list.filter { !it.optBoolean("handled") }.sortedBy { it.optString("t").ifBlank { "99" } }
                if (compact) {
                    val next = openItems.firstOrNull()
                    if (next == null) {
                        Text("Bugün tamam.", style = TextStyle(color = ColorProvider(MINT), fontSize = 13.sp, fontWeight = FontWeight.Bold))
                    } else {
                        Text(next.optString("name"), maxLines = 2, style = TextStyle(color = ColorProvider(TXT), fontSize = 12.sp))
                        Spacer(GlanceModifier.height(6.dp))
                        Box(
                            GlanceModifier.fillMaxWidth().height(32.dp).background(MINT).cornerRadius(16.dp).clickable(markAction(next)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(if (next.optBoolean("dont")) "Tuttum" else "Yaptım", style = TextStyle(color = ColorProvider(BG), fontSize = 13.sp, fontWeight = FontWeight.Bold))
                        }
                    }
                } else {
                    val rows = ((size.height.value - 110) / 36).toInt().coerceIn(1, 10)
                    val shown = (openItems + list.filter { it.optBoolean("handled") }).take(rows)
                    if (shown.isEmpty()) Text("Bugün iş yok. Dönüşüm'den standart ekle.", style = TextStyle(color = ColorProvider(TXT2), fontSize = 12.sp))
                    shown.forEach { o -> ItemRow(o) }
                    val more = openItems.size - shown.count { !it.optBoolean("handled") }
                    if (more > 0) Text("+$more açık iş", style = TextStyle(color = ColorProvider(TXT3), fontSize = 11.sp))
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
                GlanceModifier.size(26.dp).background(if (done) MINT else if (handled) Color(0x33FFC56B) else CHIP).cornerRadius(13.dp)
                    .let { if (handled) it else it.clickable(markAction(o)) },
                contentAlignment = Alignment.Center,
            ) {
                Text(if (done) "✓" else if (handled) "–" else "", style = TextStyle(color = ColorProvider(if (done) BG else WARN), fontSize = 13.sp, fontWeight = FontWeight.Bold))
            }
            Spacer(GlanceModifier.width(10.dp))
            Text(
                o.optString("name"),
                modifier = GlanceModifier.defaultWeight(),
                maxLines = 1,
                style = TextStyle(color = ColorProvider(if (handled) TXT3 else TXT), fontSize = 13.sp),
            )
            val t = o.optString("t")
            if (t.isNotBlank()) {
                Spacer(GlanceModifier.width(6.dp))
                Text(t, style = TextStyle(color = ColorProvider(if (handled) TXT3 else LAV), fontSize = 11.sp))
            }
        }
    }

    private fun markAction(o: JSONObject) = actionRunCallback<MarkAction>(
        actionParametersOf(
            KIND to o.optString("k"),
            ID to o.optString("id"),
            DATE to LocalDate.now().toString(),
            KEY to "${o.optString("k")}:${o.optString("id")}",
        ),
    )
}

class MarkAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        val kind = parameters[KIND] ?: return
        val id = parameters[ID] ?: return
        val date = parameters[DATE] ?: return
        val key = parameters[KEY] ?: "$kind:$id"
        // İyimser güncelleme: widget anında işaretli görünür, sonra Firestore yazılır.
        updateAppWidgetState(context, glanceId) { prefs ->
            val snap = prefs[SNAP]?.let { runCatching { JSONObject(it) }.getOrNull() } ?: return@updateAppWidgetState
            val items = snap.optJSONArray("items") ?: return@updateAppWidgetState
            for (i in 0 until items.length()) {
                val o = items.getJSONObject(i)
                if ("${o.optString("k")}:${o.optString("id")}" == key) o.put("done", true).put("handled", true)
            }
            prefs[SNAP] = snap.toString()
        }
        GelisioWidget().update(context, glanceId)
        Handler(Looper.getMainLooper()).post {
            Notifier.mark(context.applicationContext, kind, id, date, if (kind == "h") "full" else "kept") {}
        }
    }
}

class GelisioWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = GelisioWidget()

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        Handler(Looper.getMainLooper()).post { Notifier.refreshSurfaces(context.applicationContext) }
    }
}

object WidgetSync {
    /** Bugünün listesini widget durumuna yazar. Widget yoksa hiçbir şey yapmaz. */
    fun publish(ctx: Context, date: LocalDate, items: List<Notifier.Item>, future: String, done: () -> Unit = {}) {
        val arr = JSONArray()
        items.forEach { i ->
            arr.put(
                JSONObject().put("k", i.kind).put("id", i.id).put("name", i.name).put("t", i.time)
                    .put("done", i.done).put("handled", i.handled).put("dont", i.dont),
            )
        }
        val json = JSONObject().put("date", date.toString()).put("future", future).put("items", arr).toString()
        val main = Handler(Looper.getMainLooper())
        CoroutineScope(Dispatchers.Default).launch {
            runCatching {
                val ids = GlanceAppWidgetManager(ctx).getGlanceIds(GelisioWidget::class.java)
                ids.forEach { id ->
                    updateAppWidgetState(ctx, id) { it[SNAP] = json }
                    GelisioWidget().update(ctx, id)
                }
            }
            main.post(done)
        }
    }
}
