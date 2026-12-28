package com.omeronur.gelisio.notify

import com.omeronur.gelisio.data.okOrNull

import androidx.compose.ui.graphics.toArgb

import android.Manifest
import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import com.omeronur.gelisio.MainActivity
import com.omeronur.gelisio.R
import com.omeronur.gelisio.data.LogStatus
import com.omeronur.gelisio.data.Store
import com.omeronur.gelisio.data.StyleGuide
import com.omeronur.gelisio.data.isDue
import com.omeronur.gelisio.data.isDone
import com.omeronur.gelisio.data.isScheduled
import com.omeronur.gelisio.data.kept
import com.omeronur.gelisio.data.missedYesterday
import com.omeronur.gelisio.data.overdueDays
import com.omeronur.gelisio.data.parseTime
import com.omeronur.gelisio.data.seasonOf
import com.omeronur.gelisio.data.status
import com.omeronur.gelisio.data.suggestOutfit
import com.omeronur.gelisio.widget.WidgetSync
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

/**
 * Cihaz üzerinde zamanlanan bildirimler (sunucu/FCM yok, internetsiz çalışır).
 *
 * Yoğunluk (profil → nagLevel):
 *  - calm   : saatinde tek hatırlatma, günlük bütçe, akşam kapanışından sonra sessizlik (eski davranış).
 *  - push   : saatinde + 60 dk arayla 3 tekrar; 4 tarama; sabit durum bildirimi.
 *  - brutal : saatinde + 30 dk arayla 8 tekrar (4 saat), 8 tarama, boşta kalma uyarıları, sabit bildirim.
 * Yapılan/işaretlenen öğe için tekrar gelmez. Sessiz saatlere her modda uyulur.
 */
object Notifier {
    const val CH_HABITS = "habits"
    const val CH_FOCUS = "focus"
    const val CH_RITUALS = "rituals"
    const val CH_NAG = "nag_v2"
    const val CH_STICKY = "sticky"
    const val CH_BRIEF = "brief"
    private const val PREFS = "gelisio_notify"
    private const val STICKY_ID = 5000
    private val handler = Handler(Looper.getMainLooper())
    private var pending: Runnable? = null

    data class Level(val interval: Int, val repeats: Int, val sweeps: List<String>, val idle: Boolean, val budget: Boolean)

    fun level(key: String?) = when (key) {
        "calm" -> Level(0, 0, emptyList(), idle = false, budget = true)
        "push" -> Level(60, 3, listOf("12:00", "16:00", "20:00", "22:00"), idle = false, budget = false)
        else -> Level(30, 8, listOf("10:00", "12:00", "14:00", "16:00", "18:00", "20:00", "21:30", "22:45"), idle = true, budget = false)
    }

    fun ensureChannels(ctx: Context) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel(CH_HABITS, "Alışkanlık hatırlatmaları", NotificationManager.IMPORTANCE_DEFAULT))
        nm.createNotificationChannel(NotificationChannel(CH_FOCUS, "Derin çalışma", NotificationManager.IMPORTANCE_HIGH))
        nm.createNotificationChannel(NotificationChannel(CH_RITUALS, "Akşam kapanışı ve Pazar planı", NotificationManager.IMPORTANCE_DEFAULT))
        nm.createNotificationChannel(
            NotificationChannel(CH_NAG, "Israrcı hatırlatmalar", NotificationManager.IMPORTANCE_HIGH).apply {
                description = "Yapılana kadar tekrar eden hatırlatmalar"
                enableVibration(true)
                vibrationPattern = longArrayOf(0, 400, 200, 400, 200, 700)
                setSound(
                    RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION),
                    AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION_EVENT).build(),
                )
            },
        )
        nm.createNotificationChannel(
            NotificationChannel(CH_STICKY, "Günün durumu (sabit)", NotificationManager.IMPORTANCE_LOW).apply {
                description = "Kalan işler ve 'o kişi' skoru; bildirim panelinde sürekli durur"
                setShowBadge(false)
            },
        )
        nm.createNotificationChannel(NotificationChannel(CH_BRIEF, "Sabah brifingi ve boşta kalma", NotificationManager.IMPORTANCE_HIGH))
    }

    fun canPost(ctx: Context) = Build.VERSION.SDK_INT < 33 ||
        ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED

    /** Veri değiştikçe çağrılır; art arda değişiklikleri 1,5 sn bekleyip tek seferde planlar. */
    fun requestReschedule(ctx: Context) {
        pending?.let { handler.removeCallbacks(it) }
        pending = Runnable {
            reschedule(ctx)
            refreshSurfaces(ctx)
        }.also { handler.postDelayed(it, 1500) }
    }

    // ---------- Plan anlık görüntüsü (uygulama kapalıyken de alarmlar kurulabilsin) ----------

    /** Bir günün izlenen öğeleri: planlı alışkanlıklar + vadesi gelen standartlar. */
    private fun dayItems(date: LocalDate): JSONArray {
        val arr = JSONArray()
        val logs = Store.logIndex.value
        val sidx = Store.stdIndex.value
        val habits = Store.habits.value.filter { !it.archived }
        habits.filter { it.isScheduled(date) }.forEach { h ->
            val st = logs.status(h.id, date)
            arr.put(
                JSONObject().put("k", "h").put("id", h.id).put("name", h.name)
                    .put("t", if (h.cue.type == "time") h.cue.time else "")
                    .put("sub", listOf(h.fullVersion, h.cue.place).filter { it.isNotBlank() }.joinToString(" · "))
                    .put("min", h.twoMinVersion)
                    .put("recover", missedYesterday(h, logs, date))
                    .put("done", st.isDone()).put("handled", st != null),
            )
        }
        Store.standards.value.filter { isDue(it, sidx, date) }.forEach { s ->
            val k = sidx.kept(s.id, date)
            arr.put(
                JSONObject().put("k", "s").put("id", s.id).put("name", s.title).put("t", s.time)
                    .put("sub", s.why).put("dont", s.isDont).put("area", s.area.label)
                    .put("late", overdueDays(s, sidx, date))
                    .put("done", k == true).put("handled", k != null),
            )
        }
        return arr
    }

    private fun buildPlan(): JSONObject {
        val p = Store.profile.value
        val today = LocalDate.now()
        val blocks = JSONArray()
        p.deepBlocks.forEach { b ->
            val title = Store.projects.value.firstOrNull { it.id == b.projectId }?.title.orEmpty()
            blocks.put(JSONObject().put("day", b.day).put("time", b.time).put("minutes", b.minutes).put("projectId", b.projectId).put("title", title))
        }
        val days = JSONObject()
        val outfit = JSONObject()
        val outfitX = JSONObject()
        val meals = JSONObject()
        val priority = JSONObject()
        for (o in 0..1) {
            val d = today.plusDays(o.toLong())
            days.put(d.toString(), dayItems(d))
            Store.days.value[d]?.priority?.takeIf { it.isNotBlank() }?.let { priority.put(d.toString(), it) }
            val season = seasonOf(d)
            val list = StyleGuide.list(season)
            val worn = Store.outfits.value[d]
            val idx = worn?.idx ?: suggestOutfit(season, list.size, Store.outfits.value, d)
            list.getOrNull(idx)?.let {
                outfit.put(d.toString(), "#${idx + 1} ${it.top} + ${it.bottom} · ${it.shoes}")
                outfitX.put(d.toString(), JSONObject().put("season", season).put("idx", idx).put("top", it.top).put("bottom", it.bottom).put("shoes", it.shoes))
            }
            val dp = com.omeronur.gelisio.data.dayPlan(d, com.omeronur.gelisio.data.Catalog.data.value, Store.bodyDays.value[d], d.dayOfWeek.value in p.dialysisDays)
            val arr = JSONArray()
            com.omeronur.gelisio.data.MEAL_SLOTS.forEach { (slot, label) ->
                dp[slot]?.let { m ->
                    arr.put(JSONObject().put("slot", slot).put("label", label).put("id", m.id).put("name", m.name)
                        .put("items", JSONArray(m.items)).put("kcal", m.kcal).put("protein", m.protein))
                }
            }
            meals.put(d.toString(), arr)
        }
        return JSONObject()
            .put("blocks", blocks).put("days", days).put("outfit", outfit).put("outfitX", outfitX).put("meals", meals)
            .put("budget", p.notifBudget).put("quietStart", p.quietStart).put("quietEnd", p.quietEnd)
            .put("evening", p.eveningTime).put("sunday", p.sundayPlanning)
            .put("level", p.nagLevel).put("sticky", p.sticky).put("wake", p.wakeTime)
            .put("future", p.futureSelf).put("dialysis", JSONArray(p.dialysisDays))
            .put("idleTimes", JSONArray(p.idleTimes))
            .put("priority", priority)
    }

    fun planJson(ctx: Context): JSONObject? = plan(ctx)

    private fun plan(ctx: Context): JSONObject? =
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString("plan", null)?.let { runCatching { JSONObject(it) }.getOrNull() }

    private fun items(plan: JSONObject, date: LocalDate): List<JSONObject> {
        val a = plan.optJSONObject("days")?.optJSONArray(date.toString()) ?: return emptyList()
        return (0 until a.length()).map { a.getJSONObject(it) }
    }

    private fun keyOf(o: JSONObject) = "${o.getString("k")}:${o.getString("id")}"

    fun reschedule(ctx: Context) {
        val sp = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (Store.loaded.value) sp.edit().putString("plan", buildPlan().toString()).apply()
        val plan = plan(ctx) ?: return
        val am = ctx.getSystemService(AlarmManager::class.java)
        val lv = level(plan.optString("level", "brutal"))

        sp.getStringSet("codes", emptySet()).orEmpty().forEach { code ->
            am.cancel(alarmIntent(ctx, code.toInt(), Intent(ctx, AlarmReceiver::class.java)))
        }
        val codes = mutableSetOf<String>()
        val now = LocalDateTime.now()
        val today = now.toLocalDate()
        for (offset in 0..1) {
            val date = today.plusDays(offset.toLong())
            val dow = date.dayOfWeek.value

            // Zamanlı öğeler: bir sonraki dürtme dilimi
            items(plan, date).forEach { o ->
                if (o.optBoolean("handled")) return@forEach
                val t = parseTime(o.optString("t")) ?: return@forEach
                val key = keyOf(o)
                val snooze = sp.getLong("snooze|$key|$date", 0L)
                val start = date.atTime(t)
                var fired = false
                if (snooze > 0) {
                    val at = java.time.Instant.ofEpochMilli(snooze).atZone(ZoneId.systemDefault()).toLocalDateTime()
                    if (at.isAfter(now)) {
                        set(ctx, am, codes, at, "nag", key, date, k = 1)
                        fired = true
                    }
                }
                if (!fired) {
                    for (k in 0..lv.repeats) {
                        val at = start.plusMinutes((k * lv.interval).toLong())
                        if (at.toLocalDate() != date || at.toLocalTime().isAfter(LocalTime.of(23, 50))) break
                        if (at.isAfter(now)) {
                            set(ctx, am, codes, at, "nag", key, date, k)
                            break
                        }
                        if (lv.interval == 0) break
                    }
                }
            }

            lv.sweeps.forEach { s -> parseTime(s)?.let { set(ctx, am, codes, date.atTime(it), "sweep", s, date) } }
            if (lv.idle) {
                val idle = plan.optJSONArray("idleTimes")
                if (idle != null) for (i in 0 until idle.length()) parseTime(idle.getString(i))?.let { set(ctx, am, codes, date.atTime(it), "idle", "$i", date) }
            }
            parseTime(plan.optString("wake", "07:30"))?.let { set(ctx, am, codes, date.atTime(it), "brief", "b", date) }
            set(ctx, am, codes, date.atTime(0, 2), "roll", "r", date)

            val blocks = plan.getJSONArray("blocks")
            for (i in 0 until blocks.length()) {
                val b = blocks.getJSONObject(i)
                if (b.getInt("day") != dow) continue
                val t = parseTime(b.getString("time")) ?: continue
                set(ctx, am, codes, date.atTime(t), "deep", "$i", date)
            }
            parseTime(plan.optString("evening", "21:00"))?.let { set(ctx, am, codes, date.atTime(it), "evening", "e", date) }
            if (plan.optBoolean("sunday", true) && dow == 7) set(ctx, am, codes, date.atTime(19, 0), "sunday", "s", date)
            if (date.dayOfMonth == date.lengthOfMonth()) set(ctx, am, codes, date.atTime(20, 30), "month", "m", date)
            if (date.dayOfMonth == 1) set(ctx, am, codes, date.atTime(9, 30), "kpiplan", "p", date)
        }
        sp.edit().putStringSet("codes", codes).apply()
    }

    private fun set(ctx: Context, am: AlarmManager, codes: MutableSet<String>, at: LocalDateTime, type: String, id: String, date: LocalDate, k: Int = 0) {
        if (!at.isAfter(LocalDateTime.now())) return
        val code = "$type|$id|$date".hashCode()
        val intent = Intent(ctx, AlarmReceiver::class.java).putExtra("type", type).putExtra("id", id)
            .putExtra("date", date.toString()).putExtra("k", k)
        val pi = alarmIntent(ctx, code, intent)
        val millis = at.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        if (Build.VERSION.SDK_INT >= 31 && !am.canScheduleExactAlarms()) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, pi)
        } else {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, millis, pi)
        }
        codes += code.toString()
    }

    private fun alarmIntent(ctx: Context, code: Int, intent: Intent) =
        PendingIntent.getBroadcast(ctx, code, intent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

    /** Seans bitişi: uygulama arka plandayken de süre dolunca haber verir. */
    fun scheduleSessionEnd(ctx: Context, endMillis: Long, title: String) {
        val am = ctx.getSystemService(AlarmManager::class.java)
        val intent = Intent(ctx, AlarmReceiver::class.java).putExtra("type", "deep_end").putExtra("id", title)
        val pi = alarmIntent(ctx, 777_001, intent)
        if (Build.VERSION.SDK_INT >= 31 && !am.canScheduleExactAlarms()) {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, endMillis, pi)
        } else {
            am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, endMillis, pi)
        }
    }

    fun cancelSessionEnd(ctx: Context) {
        ctx.getSystemService(AlarmManager::class.java).cancel(alarmIntent(ctx, 777_001, Intent(ctx, AlarmReceiver::class.java)))
    }

    // ---------- Sessiz saat ve bütçe ----------
    private fun inQuiet(plan: JSONObject, t: LocalTime): Boolean {
        val s = parseTime(plan.optString("quietStart", "23:30")) ?: return false
        val e = parseTime(plan.optString("quietEnd", "07:00")) ?: return false
        return if (s.isAfter(e)) !t.isBefore(s) || t.isBefore(e) else !t.isBefore(s) && t.isBefore(e)
    }

    /** Sakin modda günlük bütçe ve akşam sonrası sessizlik; diğer modlarda sadece sessiz saat. */
    private fun allow(ctx: Context, plan: JSONObject, type: String, date: LocalDate): Boolean {
        val now = LocalTime.now()
        if (inQuiet(plan, now)) return false
        if (!level(plan.optString("level")).budget) return true
        val sp = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        if (type != "evening" && sp.getString("eveningDone", "") == date.toString()) return false
        val budget = plan.optInt("budget", 4)
        val used = if (sp.getString("countDate", "") == date.toString()) sp.getInt("count", 0) else 0
        if (used >= budget && type != "evening" && type != "deep" && type != "brief") return false
        sp.edit().putString("countDate", date.toString()).putInt("count", used + 1).apply()
        return true
    }

    // ---------- Bugünün durumu: uygulama açıksa Store, kapalıysa Firestore önbelleği ----------
    data class Item(
        val key: String, val kind: String, val id: String, val name: String, val time: String,
        val sub: String, val done: Boolean, val handled: Boolean, val dont: Boolean, val min: String, val recover: Boolean,
    )

    private fun fromJson(o: JSONObject, done: Boolean, handled: Boolean) = Item(
        keyOf(o), o.getString("k"), o.getString("id"), o.optString("name"), o.optString("t"), o.optString("sub"),
        done, handled, o.optBoolean("dont"), o.optString("min"), o.optBoolean("recover"),
    )

    fun loadToday(ctx: Context, date: LocalDate, cb: (List<Item>) -> Unit) {
        if (Store.loaded.value) {
            val arr = dayItems(date)
            return cb((0 until arr.length()).map { arr.getJSONObject(it) }.map { fromJson(it, it.optBoolean("done"), it.optBoolean("handled")) })
        }
        val plan = plan(ctx) ?: return cb(emptyList())
        val list = items(plan, date)
        val uid = if (FirebaseApp.getApps(ctx).isNotEmpty()) runCatching { FirebaseAuth.getInstance().currentUser?.uid }.getOrNull() else null
        if (uid == null) return cb(list.map { fromJson(it, it.optBoolean("done"), it.optBoolean("handled")) })
        val user = FirebaseFirestore.getInstance().collection("users").document(uid)
        user.collection("habitLogs").whereEqualTo("date", date.toString()).get(Source.CACHE).addOnCompleteListener { h ->
            val hs = h.okOrNull()?.documents.orEmpty().associate { it.getString("habitId").orEmpty() to it.getString("status") }
            user.collection("standardLogs").whereEqualTo("date", date.toString()).get(Source.CACHE).addOnCompleteListener { s ->
                val ss = s.okOrNull()?.documents.orEmpty().associate { it.getString("standardId").orEmpty() to (it.getBoolean("kept") ?: true) }
                cb(
                    list.map { o ->
                        val id = o.getString("id")
                        if (o.getString("k") == "h") {
                            val st = hs[id]
                            fromJson(o, st == "full" || st == "min", st != null)
                        } else {
                            val k = ss[id]
                            fromJson(o, k == true, k != null)
                        }
                    },
                )
            }
        }
    }

    /** Sıradaki iş: saati gelmiş/geçmiş yapılmamış öğe, yoksa en yakın saatli, yoksa saatsiz ilk öğe. */
    fun nextOpen(items: List<Item>): Item? {
        val open = items.filter { !it.handled }
        val now = LocalTime.now()
        val timed = open.filter { parseTime(it.time) != null }.sortedBy { it.time }
        return timed.lastOrNull { !parseTime(it.time)!!.isAfter(now) } ?: timed.firstOrNull() ?: open.firstOrNull()
    }

    /** Sabit bildirim + widget'ı günceller. */
    fun refreshSurfaces(ctx: Context, done: () -> Unit = {}) {
        val date = LocalDate.now()
        loadToday(ctx, date) { items ->
            val plan = plan(ctx)
            updateSticky(ctx, plan, items)
            WidgetSync.publish(ctx, date, items, plan?.optString("future").orEmpty(), done)
        }
    }

    private fun updateSticky(ctx: Context, plan: JSONObject?, items: List<Item>) {
        val nm = NotificationManagerCompat.from(ctx)
        val on = plan != null && plan.optBoolean("sticky", true) && !level(plan.optString("level")).budget
        if (!on || items.isEmpty()) {
            nm.cancel(STICKY_ID)
            return
        }
        val done = items.count { it.done }
        val pct = done * 100 / items.size
        val next = nextOpen(items)
        val title = if (next == null) "Bugün tamam · %$pct o kişiydin" else "Bugün $done/${items.size} · %$pct · ${items.count { !it.handled }} iş kaldı"
        val text = if (next == null) "Yarın aynı kişi ol." else "Sıradaki: ${listOf(next.time, next.name).filter { it.isNotBlank() }.joinToString(" · ")}"
        val n = NotificationCompat.Builder(ctx, CH_STICKY)
            .setSmallIcon(R.drawable.ic_stat_gelisio)
            .setColor(com.omeronur.gelisio.ui.theme.Hue.accent(com.omeronur.gelisio.ui.theme.Hue.saved(ctx)).toArgb())
            .setContentTitle(title)
            .setContentText(text)
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setShowWhen(false)
            .setProgress(items.size, done, false)
            .setContentIntent(openIntent(ctx, "today"))
        if (next != null) {
            n.addAction(0, if (next.dont) "Tuttum" else "Yaptım", markIntent(ctx, next, LocalDate.now(), if (next.kind == "h") "full" else "kept"))
            n.addAction(0, "15 dk ertele", snoozeIntent(ctx, next.key, LocalDate.now()))
        }
        post(ctx, STICKY_ID, n)
    }

    // ---------- Gösterim ----------
    fun openIntent(ctx: Context, open: String, extra: String = "", code: Int = open.hashCode()): PendingIntent {
        val i = Intent(ctx, MainActivity::class.java).putExtra("open", open).putExtra("extra", extra)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        return PendingIntent.getActivity(ctx, code, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    private fun post(ctx: Context, id: Int, n: NotificationCompat.Builder) {
        if (!canPost(ctx)) return
        try {
            NotificationManagerCompat.from(ctx).notify(id, n.build())
        } catch (_: SecurityException) {
        }
    }

    private fun base(ctx: Context, ch: String, title: String, text: String) =
        NotificationCompat.Builder(ctx, ch)
            .setSmallIcon(R.drawable.ic_stat_gelisio)
            .setColor(com.omeronur.gelisio.ui.theme.Hue.accent(com.omeronur.gelisio.ui.theme.Hue.saved(ctx)).toArgb())
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setAutoCancel(true)

    private fun nid(key: String) = 20_000 + (key.hashCode() and 0x7FFF)

    fun handleAlarm(ctx: Context, intent: Intent, done: () -> Unit) {
        ensureChannels(ctx)
        com.omeronur.gelisio.steps.Steps.read(ctx) // her alarmda adımları güncelle (arka planda)
        val type = intent.getStringExtra("type") ?: return done()
        val id = intent.getStringExtra("id").orEmpty()
        val date = intent.getStringExtra("date")?.let { LocalDate.parse(it) } ?: LocalDate.now()
        val k = intent.getIntExtra("k", 0)
        if (type == "deep_end") {
            post(ctx, 9001, base(ctx, CH_FOCUS, "Derin seans bitti", "Süre doldu. Uygulamaya dön ve seansı skor cetveline yaz.")
                .setContentIntent(openIntent(ctx, "deep", "")))
            return done()
        }
        val plan = plan(ctx) ?: return done()
        val finish = {
            reschedule(ctx)
            refreshSurfaces(ctx, done)
        }
        when (type) {
            "nag" -> loadToday(ctx, date) { items ->
                val item = items.firstOrNull { i -> i.key == id }
                if (item != null && !item.handled && allow(ctx, plan, "nag", date)) postNag(ctx, plan, item, date, k)
                finish()
            }
            "sweep" -> loadToday(ctx, date) { items ->
                val open = items.filter { !it.handled }
                if (open.isNotEmpty() && allow(ctx, plan, "sweep", date)) {
                    val done2 = items.count { it.done }
                    val late = LocalTime.now().isAfter(LocalTime.of(21, 0))
                    val title = if (late) "Gün bitmeden ${open.size} iş kaldı" else "${open.size} iş bekliyor · %${done2 * 100 / items.size}"
                    val future = plan.optString("future").ifBlank { "Olmak istediğin kişi" }
                    val lines = open.sortedBy { it.time.ifBlank { "99" } }.take(5).joinToString("\n") { "• " + listOf(it.time, it.name).filter { s -> s.isNotBlank() }.joinToString(" ") }
                    val text = (if (late) "$future bugünü böyle kapatmaz.\n" else "") + lines
                    post(ctx, 6001, base(ctx, CH_NAG, title, text).setContentIntent(openIntent(ctx, "today"))
                        .setCategory(NotificationCompat.CATEGORY_REMINDER).setPriority(NotificationCompat.PRIORITY_HIGH))
                }
                finish()
            }
            "idle" -> {
                if (allow(ctx, plan, "idle", date)) {
                    post(ctx, 6101, base(ctx, CH_BRIEF, "Boşta mısın?", "Önce 300–400 ml su, sonra 10 dakika kalk. Hâlâ istiyorsan sor: yumurta ya da yoğurt yemeye razı mıyım?")
                        .setContentIntent(openIntent(ctx, "idle")).addAction(0, "Protokolü aç", openIntent(ctx, "idle", code = 6102)))
                }
                finish()
            }
            "brief" -> loadToday(ctx, date) { items ->
                if (allow(ctx, plan, "brief", date)) postBrief(ctx, plan, items, date)
                finish()
            }
            "roll" -> finish()
            "deep" -> {
                val b = plan.getJSONArray("blocks").optJSONObject(id.toIntOrNull() ?: -1)
                if (b != null && allow(ctx, plan, type, date)) {
                    val t = b.optString("title")
                    post(ctx, 8000 + id.hashCode() % 500, base(ctx, CH_FOCUS, "Derin blok başlıyor · ${b.getInt("minutes")} dk",
                        (if (t.isNotBlank()) "$t. " else "") + "Önce ritüel: yer, süre, kural, destek.")
                        .setContentIntent(openIntent(ctx, "deep", b.optString("projectId"))))
                }
                finish()
            }
            "evening" -> loadToday(ctx, date) { items ->
                if (allow(ctx, plan, type, date)) {
                    val tomorrow = date.plusDays(1).dayOfWeek.value
                    val blocks = plan.getJSONArray("blocks")
                    val first = (0 until blocks.length()).map { blocks.getJSONObject(it) }.filter { it.getInt("day") == tomorrow }.minByOrNull { it.getString("time") }
                    val open = items.count { !it.handled }
                    val text = (if (open > 0) "Bugün $open iş açık; şimdi kapat ya da dürüstçe 'yapamadım' de. " else "Bugün tamam. ") +
                        (if (first != null) "Yarının ilk derin bloğu ${first.getString("time")}. " else "") + "Yarını kontrol et, sonra zihnini kapat."
                    post(ctx, 7001, base(ctx, CH_RITUALS, "Akşam kapanışı", text).setContentIntent(openIntent(ctx, "today")))
                    ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString("eveningDone", date.toString()).apply()
                }
                finish()
            }
            "kpiplan" -> {
                post(ctx, 7012, base(ctx, CH_RITUALS, "Ayın 1'i: planlama modu", "Geçen ayın kapanışına bak, gelirini dağıt, bu ayın 3 odak KPI'ını seç.")
                    .setContentIntent(openIntent(ctx, "kpiplan")))
                finish()
            }
            "month" -> {
                post(ctx, 7010, base(ctx, CH_RITUALS, "Aylık karnen hazır", "13 alanın tablosu: hedef, sonuç, durum. Para ve hedef değerlerini girip ayı kapat.")
                    .setContentIntent(openIntent(ctx, "month")).addAction(0, "Ay sonu girişi", openIntent(ctx, "monthly", code = 7011)))
                finish()
            }
            "sunday" -> {
                if (allow(ctx, plan, type, date)) {
                    post(ctx, 7002, base(ctx, CH_RITUALS, "Haftalık rapor hazır", "Skorun, en çok kaçırdığın 3 şey ve gelecek hafta neyi küçülteceğin. Sonra Pazar planı.")
                        .setContentIntent(openIntent(ctx, "report")).addAction(0, "Pazar planı", openIntent(ctx, "plan", code = 7003)))
                }
                finish()
            }
            else -> done()
        }
    }

    /** Tırmanan dil: k arttıkça daha sert. Sessiz saat dışında, yapılana ya da işaretlenene kadar. */
    private fun postNag(ctx: Context, plan: JSONObject, it: Item, date: LocalDate, k: Int) {
        val future = plan.optString("future").ifBlank { "Olmak istediğin kişi" }
        val lv = level(plan.optString("level"))
        val lateMin = parseTime(it.time)?.let { t -> java.time.Duration.between(date.atTime(t), LocalDateTime.now()).toMinutes().coerceAtLeast(0) } ?: 0
        val (title, text) = when {
            k == 0 && it.recover -> "Dün kaçtı: bugün 2 dakika yeter" to "${it.name}: ${it.min.ifBlank { "en küçük sürümü yap" }}"
            k == 0 && it.dont -> "Kontrol: ${it.name}" to "Bugün tuttun mu? Dürüst işaretle."
            k == 0 -> it.name to it.sub.ifBlank { "Saati geldi." }
            k == 1 -> "Hâlâ bekliyor: ${it.name}" to "$future bunu şimdiye yapmıştı."
            k == 2 -> "${it.name} · $lateMin dk gecikme" to (if (it.min.isNotBlank()) "Sadece şunu yap: ${it.min}" else "Sadece başla. 2 dakika.")
            k < lv.repeats -> "Erteleme bitti: ${it.name}" to "$future bunu atlamaz. Kalk, şimdi yap, işaretle."
            else -> "Son uyarı: ${it.name}" to "Bugün yapmayacaksan 'Yapamadım' de. Susmak yok."
        }
        val n = base(ctx, CH_NAG, title, text)
            .setContentIntent(openIntent(ctx, "today"))
            .setCategory(NotificationCompat.CATEGORY_REMINDER)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setOnlyAlertOnce(false)
        val id = nid(it.key)
        if (it.kind == "h") {
            n.addAction(0, "Tam", markIntent(ctx, it, date, "full"))
            n.addAction(0, "2 dk", markIntent(ctx, it, date, "min"))
        } else {
            n.addAction(0, if (it.dont) "Tuttum" else "Yaptım", markIntent(ctx, it, date, "kept"))
            n.addAction(0, if (it.dont) "Bozdum" else "Yapamadım", markIntent(ctx, it, date, "broke"))
        }
        n.addAction(0, "15 dk", snoozeIntent(ctx, it.key, date))
        post(ctx, id, n)
    }

    private fun postBrief(ctx: Context, plan: JSONObject, items: List<Item>, date: LocalDate) {
        val dow = date.dayOfWeek.value
        val dialysis = plan.optJSONArray("dialysis")?.let { a -> (0 until a.length()).any { a.getInt(it) == dow } } ?: false
        val outfit = plan.optJSONObject("outfit")?.optString(date.toString()).orEmpty()
        val shave = items.any { !it.handled && (it.name.startsWith("Sakal") || it.name.startsWith("Hattın altı")) }
        val lines = mutableListOf<String>()
        plan.optJSONObject("priority")?.optString(date.toString())?.takeIf { it.isNotBlank() }?.let { lines += "Öncelik: $it" }
        if (dialysis) lines += "Seans günü: tıraş ve kontur yok, hareketi hafif tut."
        if (shave) lines += "Bakım günü: sakal/kontur vadesi geldi."
        if (outfit.isNotBlank()) lines += "Kombin: $outfit"
        items.filter { !it.handled }.sortedBy { it.time.ifBlank { "99" } }.take(5).forEach { lines += "• " + listOf(it.time, it.name).filter { s -> s.isNotBlank() }.joinToString(" ") }
        val future = plan.optString("future")
        val title = "Günaydın · bugün ${items.size} iş"
        val text = (if (future.isNotBlank()) "Bugün de $future ol.\n" else "") + lines.joinToString("\n")
        post(ctx, 6201, base(ctx, CH_BRIEF, title, text).setContentIntent(openIntent(ctx, "today")))
    }

    private fun markIntent(ctx: Context, it: Item, date: LocalDate, status: String): PendingIntent {
        val i = Intent(ctx, ActionReceiver::class.java).putExtra("act", "mark").putExtra("kind", it.kind).putExtra("id", it.id)
            .putExtra("date", date.toString()).putExtra("status", status).putExtra("nid", nid(it.key))
        return PendingIntent.getBroadcast(ctx, "${it.key}$status$date".hashCode(), i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    private fun snoozeIntent(ctx: Context, key: String, date: LocalDate): PendingIntent {
        val i = Intent(ctx, ActionReceiver::class.java).putExtra("act", "snooze").putExtra("key", key)
            .putExtra("date", date.toString()).putExtra("nid", nid(key))
        return PendingIntent.getBroadcast(ctx, "$key|snooze|$date".hashCode(), i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
    }

    /** Bildirimden, widget'tan ya da sabit bildirimden işaretleme. status: full|min (alışkanlık), kept|broke (standart). */
    fun mark(ctx: Context, kind: String, id: String, date: String, status: String, done: () -> Unit) {
        val uid = if (FirebaseApp.getApps(ctx).isNotEmpty()) runCatching { FirebaseAuth.getInstance().currentUser?.uid }.getOrNull() else null
        if (uid == null) return done()
        val user = FirebaseFirestore.getInstance().collection("users").document(uid)
        val task = if (kind == "h") {
            user.collection("habitLogs").document("${id}_$date")
                .set(mapOf("habitId" to id, "date" to date, "status" to (LogStatus.of(status)?.key ?: "full"), "at" to FieldValue.serverTimestamp()))
        } else {
            user.collection("standardLogs").document("${id}_$date")
                .set(mapOf("standardId" to id, "date" to date, "kept" to (status != "broke"), "at" to FieldValue.serverTimestamp()))
        }
        // Yerel önbelleğe hemen yazılır; sunucu onayını beklemeden yüzeyleri yenile.
        var finished = false
        val end = {
            if (!finished) {
                finished = true
                reschedule(ctx)
                refreshSurfaces(ctx, done)
            }
        }
        task.addOnCompleteListener { end() }
        handler.postDelayed({ end() }, 1500)
    }

    fun handleAction(ctx: Context, intent: Intent, done: () -> Unit) {
        NotificationManagerCompat.from(ctx).cancel(intent.getIntExtra("nid", 0))
        val date = intent.getStringExtra("date") ?: return done()
        when (intent.getStringExtra("act")) {
            "snooze" -> {
                val key = intent.getStringExtra("key") ?: return done()
                ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                    .putLong("snooze|$key|$date", System.currentTimeMillis() + 15 * 60_000L).apply()
                reschedule(ctx)
                done()
            }
            else -> {
                // Eski sürümün bildirimleri: habitId + status
                val kind = intent.getStringExtra("kind") ?: "h"
                val id = intent.getStringExtra("id") ?: intent.getStringExtra("habitId") ?: return done()
                mark(ctx, kind, id, date, intent.getStringExtra("status") ?: "full", done)
            }
        }
    }

    /** Ayarlar ekranındaki deneme: ısrarcı bildirimin nasıl göründüğünü gösterir. */
    fun testNag(ctx: Context) {
        ensureChannels(ctx)
        val plan = plan(ctx) ?: JSONObject().put("level", "brutal")
        postNag(ctx, plan, Item("test:x", "s", "x", "Deneme: kontur", "10:00", "Seans olmayan gün", false, false, false, "", false), LocalDate.now(), 3)
    }
}

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val result = goAsync()
        var finished = false
        val end = {
            if (!finished) {
                finished = true
                result.finish()
            }
        }
        Handler(Looper.getMainLooper()).postDelayed(end, 9000)
        try { Notifier.handleAlarm(context.applicationContext, intent, end) } catch (e: Throwable) { com.omeronur.gelisio.CrashLog.note(context, "alarm", e); end() }
    }
}

class ActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val result = goAsync()
        var finished = false
        val end = {
            if (!finished) {
                finished = true
                result.finish()
            }
        }
        Handler(Looper.getMainLooper()).postDelayed(end, 9000)
        try { Notifier.handleAction(context.applicationContext, intent, end) } catch (e: Throwable) { com.omeronur.gelisio.CrashLog.note(context, "bildirim düğmesi", e); end() }
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED || intent.action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            val result = goAsync()
            var finished = false
            val end = {
                if (!finished) {
                    finished = true
                    result.finish()
                }
            }
            Handler(Looper.getMainLooper()).postDelayed(end, 9000)
            try {
                Notifier.reschedule(context.applicationContext)
                Notifier.refreshSurfaces(context.applicationContext, end)
            } catch (e: Throwable) { com.omeronur.gelisio.CrashLog.note(context, "açılış", e); end() }
        }
    }
}
