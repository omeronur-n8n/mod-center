package com.omeronur.gelisio.data

import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.YearMonth

/** Yaşam karnesi ve 44 KPI verisinin JSON yedeği ve CSV dökümü. */
object LifeBackup {
    private val SETTING_KEYS = listOf("lifeTargets", "lifeOff", "hobbies", "langPlans", "kpiTargets", "kpiFocus", "moneySplit", "studyPlanDone", "healthPlans")

    fun export(): String {
        val o = JSONObject()
        o.put("app", "Gelisio").put("version", 1).put("exportedAt", java.time.Instant.now().toString())
        o.put("life", JSONObject().apply { Store.life.value.toSortedMap().forEach { (d, m) -> put(d.toString(), JSONObject(m)) } })
        o.put("lifeMonths", JSONObject().apply { Store.lifeMonths.value.toSortedMap().forEach { (k, m) -> put(k, JSONObject(m)) } })
        o.put("lifeGoals", JSONArray().apply {
            Store.lifeGoals.value.forEach { g ->
                put(JSONObject().put("id", g.id).put("cat", g.cat).put("group", g.group).put("title", g.title).put("unit", g.unit)
                    .put("target", g.target).put("deadline", g.deadline?.toString() ?: JSONObject.NULL).put("progress", JSONObject(g.progress)).put("archived", g.archived))
            }
        })
        o.put("settings", JSONObject().apply { SETTING_KEYS.forEach { k -> Store.settings.value[k]?.let { v -> put(k, JSONObject.wrap(v)) } } })
        return o.toString(2)
    }

    private fun nums(o: JSONObject?): Map<String, Double> {
        o ?: return emptyMap()
        return o.keys().asSequence().mapNotNull { k -> o.opt(k).let { v -> (v as? Number)?.let { k to it.toDouble() } } }.toMap()
    }

    private fun plain(v: Any?): Any? = when (v) {
        is JSONObject -> v.keys().asSequence().associateWith { plain(v.opt(it)) }
        is JSONArray -> (0 until v.length()).map { plain(v.opt(it)) }
        JSONObject.NULL -> null
        else -> v
    }

    /** İçe aktarma: mevcut verinin üzerine birleştirir (silmez). Döner: (gün, ay, hedef) sayısı. */
    fun import(text: String): Triple<Int, Int, Int> {
        val o = JSONObject(text)
        require(o.optString("app") == "Gelisio") { "Bu bir Gelisio yedeği değil" }
        var days = 0; var months = 0; var goals = 0
        o.optJSONObject("life")?.let { l ->
            l.keys().forEach { k -> runCatching { LocalDate.parse(k) }.getOrNull()?.let { d -> Store.putLifeDay(d, nums(l.optJSONObject(k))); days++ } }
        }
        o.optJSONObject("lifeMonths")?.let { l -> l.keys().forEach { k -> Store.putLifeMonth(k, nums(l.optJSONObject(k))); months++ } }
        o.optJSONArray("lifeGoals")?.let { a ->
            for (idx in 0 until a.length()) {
                val g = a.getJSONObject(idx)
                Store.saveLifeGoal(
                    LifeGoal(
                        g.optString("id"), g.optString("cat", "career"), g.optString("group", "fin"), g.optString("title"), g.optString("unit"),
                        g.optDouble("target", 0.0), g.optString("deadline").takeIf { it.isNotBlank() && it != "null" }?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
                        nums(g.optJSONObject("progress")), g.optBoolean("archived"),
                    ),
                )
                goals++
            }
        }
        o.optJSONObject("settings")?.let { s -> s.keys().forEach { k -> if (k in SETTING_KEYS) Store.setSetting(k, plain(s.opt(k))) } }
        return Triple(days, months, goals)
    }

    private fun esc(s: String) = if (s.any { it == ',' || it == '"' || it == '\n' || it == ';' }) "\"" + s.replace("\"", "\"\"") + "\"" else s

    fun label(key: String): String = when {
        key.startsWith("k_") -> KPIS.firstOrNull { it.id == key.removePrefix("k_") }?.label?.let { "KPI · $it" } ?: key
        key.startsWith("auto_") -> "otomatik · " + key.removePrefix("auto_")
        else -> runCatching { metricDef(key).label }.getOrDefault(key)
    }

    /** Üç bölüm: günlük değerler, aylık değerler, ayın KPI özeti. Excel için UTF-8 BOM'lu. */
    fun csv(i: LifeInputs, today: LocalDate): String = buildString {
        append('\uFEFF')
        append("tur,tarih,anahtar,ad,deger\n")
        Store.life.value.toSortedMap().forEach { (d, m) -> m.toSortedMap().forEach { (k, v) -> append("gunluk,$d,$k,${esc(label(k))},$v\n") } }
        Store.lifeMonths.value.toSortedMap().forEach { (ym, m) -> m.toSortedMap().forEach { (k, v) -> append("aylik,$ym,$k,${esc(label(k))},$v\n") } }
        Store.lifeGoals.value.forEach { g -> g.progress.toSortedMap().forEach { (ym, v) -> append("hedef,$ym,${g.cat}:${g.group},${esc(g.title + " (hedef " + g.target + " " + g.unit + ")")},$v\n") } }
        append("\nkategori,kpi,gerceklesen,hedef,yuzde,ay\n")
        val months = (Store.life.value.keys.map { YearMonth.from(it) } + Store.lifeMonths.value.keys.mapNotNull { runCatching { YearMonth.parse(it) }.getOrNull() } + YearMonth.from(today)).distinct().sorted()
        months.forEach { ym ->
            kpiReport(ym, today, i).forEach { c -> c.items.forEach { k -> append("${esc(c.cat.title)},${esc(k.def.label)},${esc(k.realized)},${esc(k.target)},${k.pct ?: ""},$ym\n") } }
        }
    }
}
