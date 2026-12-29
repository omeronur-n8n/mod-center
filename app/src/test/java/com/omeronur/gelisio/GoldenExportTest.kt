package com.omeronur.gelisio

import com.omeronur.gelisio.data.*
import org.junit.Test
import java.io.File
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.util.Random

/**
 * Masaüstü (web) sürümünün hesaplarını Android'le birebir karşılaştırmak için:
 * zengin örnek veriyle girdileri ve Kotlin çıktılarını JSON olarak yazar. web/test/golden.test.mjs okur.
 */
class GoldenExportTest {
    private val today = LocalDate.of(2026, 12, 28)

    private fun q(s: String) = "\"" + s.replace("\\", "\\\\").replace("\"", "\\\"").replace("\n", "\\n") + "\""
    private fun j(v: Any?): String = when (v) {
        null -> "null"
        is String -> q(v)
        is LocalDate -> q(v.toString())
        is YearMonth -> q(v.toString())
        is Boolean -> v.toString()
        is Float -> if (v.isNaN()) "null" else v.toDouble().toString()
        is Double -> if (v.isNaN() || v.isInfinite()) "null" else v.toString()
        is Number -> v.toString()
        is Map<*, *> -> v.entries.joinToString(",", "{", "}") { (k, x) -> q(k.toString()) + ":" + j(x) }
        is Iterable<*> -> v.joinToString(",", "[", "]") { j(it) }
        is Pair<*, *> -> j(listOf(v.first, v.second))
        is Triple<*, *, *> -> j(listOf(v.first, v.second, v.third))
        else -> q(v.toString())
    }

    @Test fun export() {
        val r = Random(42)
        val life = mutableMapOf<LocalDate, MutableMap<String, Double>>()
        for (back in 0L until 420L) {
            val d = today.minusDays(back)
            if (r.nextInt(10) < 2) continue // boş günler
            val m = mutableMapOf<String, Double>()
            fun maybe(p: Int, k: String, v: () -> Double) { if (r.nextInt(100) < p) m[k] = v() }
            maybe(70, "sleep_h") { 5.0 + r.nextInt(9) * 0.5 }
            maybe(30, "auto_sleep") { 6.0 + r.nextInt(5) * 0.5 }
            maybe(50, "screen_off") { if (r.nextBoolean()) 1.0 else 0.0 }
            maybe(50, "bed_t") { listOf(1380.0, 1410.0, 1430.0, 20.0, 45.0, 1350.0)[r.nextInt(6)] }
            maybe(50, "wake_t") { 360.0 + r.nextInt(120) }
            maybe(40, "morning") { if (r.nextBoolean()) 1.0 else 0.0 }
            maybe(40, "energy") { 1.0 + r.nextInt(5) }
            maybe(40, "active_min") { (r.nextInt(12) * 5).toDouble() }
            maybe(50, "clean") { r.nextInt(4).toDouble() }
            maybe(30, "meals") { (2 + r.nextInt(3)).toDouble() }
            maybe(40, "protein") { (60 + r.nextInt(100)).toDouble() }
            maybe(40, "sugar") { r.nextInt(4).toDouble() }
            maybe(30, "unload") { if (r.nextBoolean()) 1.0 else 0.0 }
            maybe(50, "auto_social") { (r.nextInt(180)).toDouble() }
            maybe(20, "social") { (r.nextInt(120)).toDouble() }
            maybe(40, "learn") { (r.nextInt(8) * 10).toDouble() }
            maybe(30, "blocks") { (r.nextInt(11) * 10).toDouble() }
            maybe(30, "tasks") { (r.nextInt(11) * 10).toDouble() }
            maybe(30, "work_skill") { (r.nextInt(7) * 10).toDouble() }
            maybe(30, "social_act") { r.nextInt(3).toDouble() }
            maybe(40, "worship") { if (r.nextInt(4) > 0) 1.0 else 0.0 }
            maybe(30, "spirit_read") { (r.nextInt(6) * 5).toDouble() }
            maybe(30, "passion") { (r.nextInt(6) * 10).toDouble() }
            maybe(30, "unwind") { if (r.nextBoolean()) 1.0 else 0.0 }
            maybe(15, "sick") { if (r.nextInt(5) == 0) 1.0 else 0.0 }
            maybe(30, "emotional") { 1.0 + r.nextInt(5) }
            maybe(30, "mental") { 1.0 + r.nextInt(5) }
            maybe(30, "control") { 1.0 + r.nextInt(5) }
            maybe(30, "spend_track") { if (r.nextBoolean()) 1.0 else 0.0 }
            // 44 KPI elle girişleri
            KPIS.filter { it.type == KType.TICK || it.type == KType.WEEK }.forEach { k -> maybe(25, "k_${k.id}") { if (r.nextInt(3) > 0) 1.0 else 0.0 } }
            KPIS.filter { it.type == KType.SCORE }.forEach { k -> maybe(25, "k_${k.id}") { (1 + r.nextInt(10)).toDouble() } }
            // gelir hunisi ve güç
            maybe(50, "rev_contact") { r.nextInt(12).toDouble() }
            maybe(40, "rev_meeting") { r.nextInt(4).toDouble() }
            maybe(25, "rev_offer") { r.nextInt(3).toDouble() }
            maybe(10, "rev_close") { 1.0 }
            maybe(10, "rev_amount") { (5000 + r.nextInt(20) * 1000).toDouble() }
            maybe(20, "str_0") { (10 + r.nextInt(30)).toDouble() }
            maybe(15, "str_2") { (30 + r.nextInt(90)).toDouble() }
            life[d] = m
        }
        val months = lastMonths(14, today).associate { ym ->
            ym.toString() to buildMap {
                if (r.nextInt(5) > 0) put("income", (40000 + r.nextInt(30) * 1000).toDouble())
                if (r.nextInt(4) > 0) put("saved", (2000 + r.nextInt(10) * 500).toDouble())
                if (r.nextInt(4) > 0) put("essential", (18000 + r.nextInt(10) * 500).toDouble())
                if (r.nextInt(4) > 0) put("lifestyle", (5000 + r.nextInt(10) * 500).toDouble())
                if (r.nextInt(3) > 0) put("growth_spend", (1000 + r.nextInt(10) * 250).toDouble())
                if (r.nextInt(3) > 0) put("invest_amt", (3000 + r.nextInt(10) * 500).toDouble())
                if (r.nextInt(3) > 0) put("give_amt", (500 + r.nextInt(10) * 250).toDouble())
                if (r.nextInt(2) > 0) put("k_d_zaman", r.nextInt(8).toDouble())
                if (r.nextInt(2) > 0) put("k_s_seyahat", r.nextInt(3).toDouble())
            }
        }
        val goals = listOf(
            LifeGoal("g1", "career", "fin", "Aylık 100 bin ciro", "₺", 100000.0, LocalDate.of(2027, 6, 30), mapOf("2026-10" to 30000.0, "2026-11" to 52000.0, "2026-12" to 61000.0)),
            LifeGoal("g2", "career", "client", "10 müşteri", "adet", 10.0, null, mapOf("2026-11" to 3.0, "2026-12" to 4.0)),
            LifeGoal("g3", "assets", "passive", "Kira geliri", "₺", 10000.0, null, mapOf("2026-12" to 2500.0)),
            LifeGoal("g4", "assets", "asset", "Araç", "₺", 600000.0, null, mapOf("2026-09" to 100000.0)),
            LifeGoal("g5", "spirit", "religion", "Tefsir dersi", "%", 100.0, null, mapOf("2026-11" to 20.0, "2026-12" to 45.0)),
            LifeGoal("g6", "spirit", "work", "Satış eğitimi", "%", 100.0, null, emptyMap()),
            LifeGoal("g7", "career", "learn", "Arşiv", "%", 100.0, null, mapOf("2026-12" to 50.0), archived = true),
        )
        val zone = ZoneId.systemDefault()
        val sessions = (0L until 200L).filter { r.nextInt(3) == 0 }.map { back ->
            val d = today.minusDays(back)
            Session("s$back", if (r.nextInt(4) == 0) "p_hobby" else "p_work", d.atTime(10, 0).atZone(zone).toInstant().toEpochMilli(), 15 + r.nextInt(8) * 15, kind = if (r.nextInt(5) == 0) "practice" else "deep")
        }
        val projects = listOf(Project("p_work", "project", "İş"), Project("p_hobby", "hobby", "Gitar"))
        val days = (0L until 120L).filter { r.nextInt(3) > 0 }.associate { back ->
            val d = today.minusDays(back)
            d to DayDoc(d, closing = if (r.nextBoolean()) Closing("iyi", "", "") else Closing(), priority = if (r.nextBoolean()) "Teklif gönder" else "")
        }
        val bodyDays = (0L until 200L).filter { r.nextInt(3) > 0 }.associate { back ->
            val d = today.minusDays(back)
            d to BodyDay(d, moves = if (r.nextInt(4) == 0) setOf("squat") else emptySet(), steps = if (r.nextBoolean()) 2000 + r.nextInt(10000) else 0)
        }
        val habits = listOf(Habit("h1", "Yürüyüş", days = listOf(1, 2, 3, 4, 5, 6, 7), createdAt = today.minusDays(400)), Habit("h2", "Okuma", days = listOf(1, 3, 5), createdAt = today.minusDays(300)))
        val logs: LogIndex = habits.associate { h ->
            h.id to (0L until 400L).filter { r.nextInt(3) > 0 }.associate { today.minusDays(it) to if (r.nextInt(4) == 0) LogStatus.SKIP else LogStatus.FULL }
        }
        val langLogs = (0L until 150L).filter { r.nextInt(2) == 0 }.map { back ->
            LangLog("l$back", listOf("ru", "en")[r.nextInt(2)], today.minusDays(back), 10 + r.nextInt(5) * 5, kind = listOf("Dinleme", "kelime kartı", "konuşma pratiği", "", "Okuma")[r.nextInt(5)])
        }
        val words = (0L until 90L).filter { r.nextInt(3) == 0 }.map { back -> VocabCard("w$back", listOf("ru", "en")[r.nextInt(2)], "x", createdAt = today.minusDays(back)) }
        val weights = (0L until 300L step 6).map { WeightEntry(today.minusDays(it), 74.0 + it / 30.0 + r.nextInt(5) * 0.1) }
        val weeks = (0L until 20L).filter { r.nextBoolean() }.associate { b -> val w = weekStart(today.minusWeeks(b)); weekKey(w) to Week(weekKey(w), listOf(RoleGoal("x", "İş", "Hedef"))) }
        val langCfgs = mapOf("ru" to LangCfg(true, 20, 5), "en" to LangCfg(true, 30, 0), "ar" to LangCfg(false, 15, 5))
        val targets = mapOf("protein" to 120.0, "essential" to 22000.0, "lifestyle" to 7000.0, "social" to 60.0)
        val kpiTargets = mapOf("uyku" to 70.0, "h_enerji" to 6.0)
        val split = mapOf("growth" to 20.0, "saving" to 15.0)
        val focus = mapOf("2026-12" to listOf("uyku", "h_mental", "m_saving"), "2026-11" to listOf("beslenme"))
        val valueAdd = mapOf("area" to "Mentorluk", "amount" to 2000.0, "hours" to 6.0)

        val i = LifeInputs(life, months, goals, targets, setOf("hobby"), bodyDays, sessions, projects, days, habits, logs, emptyList(), emptyMap(),
            langLogs, words, LANGS, { k -> langCfgs[k] ?: LANGS.first { it.key == k }.defaults }, 9000, weeks, weights, 82.0, 70.0, kpiTargets, split, focus, valueAdd)

        val allDates = (life.keys + bodyDays.keys + days.keys + sessions.map { it.date } + (0L until 420L).map { today.minusDays(it) }).toSortedSet()
        val dayPct = allDates.associateWith { dayScore(it, habits, logs, emptyList(), emptyMap()).pct }

        val inputs = mapOf(
            "life" to life.mapKeys { it.key.toString() }, "months" to months,
            "goals" to goals.map { g -> mapOf("id" to g.id, "cat" to g.cat, "group" to g.group, "title" to g.title, "unit" to g.unit, "target" to g.target, "deadline" to g.deadline, "progress" to g.progress, "archived" to g.archived) },
            "targets" to targets, "off" to listOf("hobby"),
            "bodyDays" to bodyDays.entries.associate { (d, b) -> d.toString() to mapOf("steps" to b.steps, "moves" to b.moves.toList()) },
            "sessions" to sessions.map { mapOf("kind" to it.kind, "date" to it.date, "minutes" to it.minutes, "projectId" to it.projectId) },
            "projects" to projects.map { mapOf("id" to it.id, "kind" to it.kind) },
            "days" to days.entries.associate { (d, x) -> d.toString() to mapOf("priority" to x.priority, "closing" to mapOf("good" to x.closing.good, "bad" to x.closing.bad, "top" to x.closing.top)) },
            "dayPct" to dayPct.mapKeys { it.key.toString() },
            "langLogs" to langLogs.map { mapOf("lang" to it.lang, "date" to it.date, "minutes" to it.minutes, "kind" to it.kind) },
            "words" to words.map { mapOf("lang" to it.lang, "createdAt" to it.createdAt) },
            "langs" to LANGS.map { mapOf("key" to it.key, "label" to it.label, "flag" to it.flag) },
            "langCfg" to LANGS.associate { it.key to (langCfgs[it.key] ?: it.defaults).let { c -> mapOf("active" to c.active, "goalMin" to c.goalMin, "goalWords" to c.goalWords) } },
            "stepGoal" to 9000, "weeks" to weeks.mapValues { (_, w) -> mapOf("goals" to w.goals.map { it.title }) },
            "weights" to weights.map { mapOf("date" to it.date, "kg" to it.kg) }, "startKg" to 82.0, "targetKg" to 70.0,
            "kpiTargets" to kpiTargets, "split" to split, "focus" to focus, "valueAdd" to valueAdd,
        )

        val yms = lastMonths(4, today)
        fun rowJ(x: MRow) = mapOf("key" to x.key, "label" to x.label, "target" to x.target, "result" to x.result, "days" to x.days, "score" to x.score, "prev" to x.prev, "trend" to x.trend)
        val out = mutableMapOf<String, Any?>()
        out["monthReport"] = yms.associate { ym ->
            val mr = monthReport(ym, today, i)
            ym.toString() to mapOf("score" to mr.score, "best" to mr.best?.cat?.key, "worst" to mr.worst?.cat?.key,
                "cats" to mr.cats.map { c -> mapOf("key" to c.cat.key, "score" to c.score, "note" to c.note, "rows" to c.rows.map { rowJ(it) }) }, "md" to mr.markdown())
        }
        out["kpi"] = yms.associate { ym ->
            val kr = kpiReport(ym, today, i)
            ym.toString() to mapOf("overall" to kr.overall(), "cats" to kr.map { it.pct },
                "items" to kr.flatMap { it.items }.map { mapOf("id" to it.def.id, "realized" to it.realized, "target" to it.target, "pct" to it.pct, "days" to it.days) },
                "md" to kpiMarkdown(ym, kr, i.focus[ym.toString()].orEmpty()))
        }
        val mc = monthClosing(YearMonth.of(2026, 11), today, i)
        out["closing"] = mapOf("overall" to mc.overall, "best" to mc.best.map { it.def.id }, "worst" to mc.worst.map { it.def.id }, "focus" to mc.focus.map { it.def.id })
        out["kpiDay"] = (0L until 40L).map { today.minusDays(it) }.associate { d -> d.toString() to KPIS.associate { it.id to kpiDay(it, d, i) } }
        out["dayValue"] = (0L until 40L).map { today.minusDays(it) }.associate { d -> d.toString() to LIFE_CATS.flatMap { it.metrics }.associate { it.key to dayValue(it.key, d, i) } }
        out["question"] = (0L until 30L).map { today.minusDays(it) }.associate { d -> d.toString() to Ceo.questionOfDay(d, i)?.id }
        out["bottleneck"] = (0L until 21L step 3).map { today.minusDays(it) }.associate { d -> d.toString() to Ceo.bottleneckCandidates(d, i).map { listOf(it.first.id, it.second) } }
        out["warnings"] = (0L until 60L step 5).map { today.minusDays(it) }.associate { d -> d.toString() to Ceo.earlyWarnings(d, i).map { listOf(it.first.n, it.second) } }
        out["weekApply"] = listOf("beslenme", "uyku", "g_sabah", "s_kafa").flatMap { id -> (0..7).map { n ->
            val dates = Ceo.weekDates(today.minusDays(3), today)
            mapOf("id" to id, "n" to n, "yes" to Ceo.weekYes(kpi(id), dates, i), "out" to Ceo.applyWeekCount(kpi(id), n, dates, i).mapKeys { it.key.toString() })
        } }
        out["pctRange"] = KPIS.associate { k -> k.id to Ceo.pctRange(k, Ceo.weekDates(today, today), i) }
        val rp = RevenuePlan(100000.0, 25000.0, 20.0, 50.0, 30.0, 22)
        out["revenue"] = mapOf("closes" to rp.closes, "offers" to rp.offers, "meetings" to rp.meetings, "contacts" to rp.contacts, "perDay" to rp.perDay(rp.contacts),
            "funnel" to Ceo.funnel(life, monthDates(YearMonth.from(today), today)).let { listOf(it.contact, it.meeting, it.offer, it.close, it.amount) },
            "projection" to Ceo.projection(87000.0, today))
        out["dayMode"] = listOf(
            listOf(0.4f, 0.3f) to null, listOf(0.9f, 0.4f) to 4.0, listOf(0.9f, 0.6f) to 5.0, List(7) { 1f } to null, List(7) { 0.96f } to 3.0, listOf(null, 0.2f) to null,
        ).map { (s, e) -> mapOf("scores" to s, "energy" to e, "mode" to Ceo.dayMode(s, e).name) }
        out["strength"] = (0..2).map { Ceo.strengthWeeks(it, today, life).map { (d, v) -> listOf(d, v) } }
        val settings = mapOf("seasons" to listOf(mapOf("id" to "a", "start" to "2026-10-05", "theme" to "Gelir sezonu", "goal" to "100k", "kpis" to listOf("uyku")), mapOf("start" to "2026-07-01", "theme" to "Beden")),
            "level" to 2, "levelSince" to "2026-12-10")
        val seas = Ceo.seasons(settings)
        out["seasons"] = mapOf("list" to seas.map { listOf(it.id, it.start, it.end, it.week(today), it.contains(today)) }, "current" to Ceo.currentSeason(settings, today)?.id,
            "canLevel" to listOf(Ceo.canLevelUp(settings, List(14) { 0.85f }, today), Ceo.canLevelUp(settings, List(14) { 0.85f }, LocalDate.of(2026, 12, 20)), Ceo.canLevelUp(mapOf("level" to 1), List(7) { 0.9f }, today)))
        for (rg in ChartRange.entries) {
            out["charts_${rg.name}"] = Charts.build(rg, today, i).map { s -> mapOf("id" to s.id, "target" to s.target, "series" to s.series.map { it.values }) }
        }
        out["chartCats"] = Charts.kpiCats(today, i).map { listOf(it.second, it.third) }
        out["funnelTotals"] = Charts.funnelTotals(chartBuckets(ChartRange.W13, today).flatMap { it.dates }, i).map { it.second }
        out["summarize"] = listOf(listOf(1.0, 2.0, null, 4.0), listOf(null, null), listOf(3.0), listOf(5.0, null, 1.0, 2.0, 8.0)).map { s -> summarize(s).let { listOf(it.avg, it.last, it.trend) } }

        File("build/golden.xlsx").outputStream().use { ExcelExport.write(it, i, today) }
        File("build/golden.json").also { it.parentFile.mkdirs() }.writeText(j(mapOf("today" to today, "inputs" to inputs, "out" to out)))
    }
}
