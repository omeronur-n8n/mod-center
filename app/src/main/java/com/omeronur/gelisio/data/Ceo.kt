package com.omeronur.gelisio.data

import java.time.LocalDate
import java.time.YearMonth
import java.time.temporal.ChronoUnit

/*
 * CEO modu: gelir motoru, seviyeler, kurtarma modu, günün tek sorusu, haftalık toplu giriş,
 * darboğaz, erken uyarı, sezonlar, güç kartı, cesaret, kardeşlik ve rol sorumluluğu.
 * Günlük değerler "life/{tarih}" belgesinde, ayarlar settings/app içinde tutulur.
 */

private fun num(v: Any?) = (v as? Number)?.toDouble()
private fun map(v: Any?) = (v as? Map<*, *>).orEmpty()

/* ---------------- Gelir motoru ---------------- */

data class RevenuePlan(
    val goal: Double = 0.0,        // aylık ciro hedefi (₺)
    val avgDeal: Double = 0.0,     // ortalama satış (₺)
    val cm: Double = 20.0,         // temas → görüşme %
    val mo: Double = 50.0,         // görüşme → teklif %
    val oc: Double = 30.0,         // teklif → kapanış %
    val workDays: Int = 22,
) {
    val closes get() = if (avgDeal > 0) Math.ceil(goal / avgDeal) else 0.0
    val offers get() = if (oc > 0) Math.ceil(closes / (oc / 100)) else 0.0
    val meetings get() = if (mo > 0) Math.ceil(offers / (mo / 100)) else 0.0
    val contacts get() = if (cm > 0) Math.ceil(meetings / (cm / 100)) else 0.0
    fun perDay(x: Double) = if (workDays > 0) Math.ceil(x / workDays) else 0.0
    val ready get() = goal > 0 && avgDeal > 0
}

val FUNNEL = listOf("rev_contact" to "Temas", "rev_meeting" to "Görüşme", "rev_offer" to "Teklif", "rev_close" to "Kapanış")

data class Funnel(val contact: Double, val meeting: Double, val offer: Double, val close: Double, val amount: Double) {
    fun rate(a: Double, b: Double) = if (a > 0) b / a * 100 else null
}

object Ceo {
    fun revenue(s: Map<String, Any?>): RevenuePlan {
        val m = map(s["revenue"])
        return RevenuePlan(num(m["goal"]) ?: 0.0, num(m["avgDeal"]) ?: 0.0, num(m["cm"]) ?: 20.0, num(m["mo"]) ?: 50.0, num(m["oc"]) ?: 30.0, num(m["workDays"])?.toInt() ?: 22)
    }

    fun setRevenue(p: RevenuePlan) = Store.setSetting(
        "revenue", mapOf("goal" to p.goal, "avgDeal" to p.avgDeal, "cm" to p.cm, "mo" to p.mo, "oc" to p.oc, "workDays" to p.workDays),
    )

    fun funnel(life: Map<LocalDate, Map<String, Double>>, dates: Iterable<LocalDate>): Funnel {
        var c = 0.0; var m = 0.0; var o = 0.0; var k = 0.0; var a = 0.0
        dates.forEach { d -> life[d]?.let { x -> c += x["rev_contact"] ?: 0.0; m += x["rev_meeting"] ?: 0.0; o += x["rev_offer"] ?: 0.0; k += x["rev_close"] ?: 0.0; a += x["rev_amount"] ?: 0.0 } }
        return Funnel(c, m, o, k, a)
    }

    /** Ay sonu tahmini: bugüne kadarki ciro, geçen gün oranıyla. */
    fun projection(mtd: Double, today: LocalDate): Double {
        val ym = YearMonth.from(today)
        return if (today.dayOfMonth == 0) 0.0 else mtd / today.dayOfMonth * ym.lengthOfMonth()
    }

    /* ---------------- Seviyeler ---------------- */

    /** 0 = kapalı (her şey açık), 1–4 = seviye. */
    fun level(s: Map<String, Any?>): Int = num(s["level"])?.toInt() ?: 1
    fun setLevel(l: Int) { Store.setSetting("level", l); Store.setSetting("levelSince", LocalDate.now().toString()) }
    fun levelSince(s: Map<String, Any?>): LocalDate? = (s["levelSince"] as? String)?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
    fun shows(s: Map<String, Any?>, need: Int): Boolean { val l = level(s); return l == 0 || l >= need }

    val LEVELS = listOf(
        Triple(1, "Çekirdek", "Tek öncelik, 3 alışkanlık, gelir hunisi, derin blok, günün tek sorusu, akşam kapanışı"),
        Triple(2, "Beden", "+ standartlar, öğün, hareket, boşta kaldım, kombin"),
        Triple(3, "Gelişim", "+ diller, haftalık rapor, kararlar, tüm alışkanlıklar"),
        Triple(4, "Tam sistem", "+ 44 KPI hızlı giriş, yaşam karnesi, Goldilocks önerileri"),
    )

    /** Seviye atlama hakkı: son N günün "o kişi" skoru ortalaması %80+ ve seviyede en az N gün. */
    fun canLevelUp(s: Map<String, Any?>, scores: List<Float?>, today: LocalDate): Boolean {
        val l = level(s); if (l == 0 || l >= 4) return false
        val need = if (l == 1) 7 else 14
        val since = levelSince(s) ?: return scores.takeLast(need).filterNotNull().let { it.size >= need && it.average() >= 0.8 }
        if (ChronoUnit.DAYS.between(since, today) < need) return false
        val last = scores.takeLast(need).filterNotNull()
        return last.size >= need && last.average() >= 0.8
    }

    /* ---------------- Kurtarma ve uyarlanan zorluk ---------------- */

    enum class DayMode { NORMAL, RECOVERY, LIGHT, PUSH }

    /** scores: en eskiden bugüne (bugün hariç) günlük skorlar. energy: bugünkü sabah enerjisi 1–10. */
    fun dayMode(scores: List<Float?>, energy: Double?): DayMode {
        val last2 = scores.takeLast(2)
        if (last2.size == 2 && last2.all { it != null && it < 0.5f }) return DayMode.RECOVERY
        if (energy != null && energy <= 4) return DayMode.LIGHT
        val last7 = scores.takeLast(7)
        if (last7.size == 7 && last7.all { it != null && it >= 0.95f }) return DayMode.PUSH
        return DayMode.NORMAL
    }

    /* ---------------- Günün tek sorusu ---------------- */

    fun questionOfDay(d: LocalDate, i: LifeInputs): KpiDef? {
        val focus = i.focus[YearMonth.from(d).toString()].orEmpty()
        val open = KPIS.filter { (it.type == KType.TICK || it.type == KType.SCORE) && kpiDay(it, d, i) == null }
        if (open.isEmpty()) return null
        val pref = open.filter { it.id in focus }.ifEmpty { open }
        return pref[(d.dayOfYear * 7 + d.year) % pref.size]
    }

    /* ---------------- Haftalık toplu giriş ---------------- */

    fun weekDates(anyDay: LocalDate, today: LocalDate): List<LocalDate> {
        val s = weekStart(anyDay)
        return (0..6).map { s.plusDays(it.toLong()) }.filter { !it.isAfter(today) }
    }

    fun weekYes(k: KpiDef, dates: List<LocalDate>, i: LifeInputs) = dates.count { (kpiDay(k, it, i) ?: 0.0) > 0 }

    /**
     * "Bu hafta kaç gün?" cevabını günlere dağıtır: elle girilmiş günlere dokunmaz; eksikse işaretsiz
     * en eski günleri "evet", fazlaysa elle olmayan "evet" günlerini en yeniden başlayarak "hayır" yapar.
     */
    fun applyWeekCount(k: KpiDef, n: Int, dates: List<LocalDate>, i: LifeInputs): Map<LocalDate, Double> {
        val key = Kpi.key(k.id)
        val out = mutableMapOf<LocalDate, Double>()
        var yes = weekYes(k, dates, i)
        if (n > yes) {
            for (d in dates) {
                if (yes >= n) break
                if (i.life[d]?.containsKey(key) == true) continue
                if ((kpiDay(k, d, i) ?: 0.0) > 0) continue
                out[d] = 1.0; yes++
            }
        } else if (n < yes) {
            for (d in dates.reversed()) {
                if (yes <= n) break
                if ((kpiDay(k, d, i) ?: 0.0) > 0 && i.life[d]?.get(key) != 1.0) { out[d] = 0.0; yes-- }
            }
            for (d in dates.reversed()) {
                if (yes <= n) break
                if (i.life[d]?.get(key) == 1.0 && out[d] == null) { out[d] = 0.0; yes-- }
            }
        }
        return out
    }

    /* ---------------- Darboğaz ve erken uyarı ---------------- */

    /** Günlük KPI'ın bir tarih aralığındaki yüzdesi (tik: evet günleri/gün sayısı ÷ hedef; puan: ortalama ÷ hedef). */
    fun pctRange(k: KpiDef, dates: List<LocalDate>, i: LifeInputs): Int? {
        if (dates.isEmpty()) return null
        val t = kpiTarget(k, i); if (t <= 0) return null
        return when (k.type) {
            KType.TICK -> {
                val any = dates.any { kpiDay(k, it, i) != null }
                if (!any) null else ((dates.count { (kpiDay(k, it, i) ?: 0.0) > 0 } * 100.0 / dates.size) / t * 100).toInt().coerceIn(0, 100)
            }
            KType.SCORE -> dates.mapNotNull { kpiDay(k, it, i) }.takeIf { it.isNotEmpty() }?.average()?.let { (it / t * 100).toInt().coerceIn(0, 100) }
            else -> null
        }
    }

    fun bottleneckCandidates(today: LocalDate, i: LifeInputs): List<Pair<KpiDef, Int>> {
        val dates = weekDates(today, today).ifEmpty { listOf(today) }
        return KPIS.mapNotNull { k -> pctRange(k, dates, i)?.let { k to it } }.sortedBy { it.second }.take(5)
    }

    fun bottleneck(s: Map<String, Any?>, d: LocalDate): String? = map(s["bottleneck"])[weekKey(weekStart(d))] as? String

    fun setBottleneck(d: LocalDate, id: String?) {
        @Suppress("UNCHECKED_CAST")
        val cur = (Store.settings.value["bottleneck"] as? Map<String, Any?>).orEmpty()
        val k = weekKey(weekStart(d))
        Store.setSetting("bottleneck", if (id == null) cur - k else cur + (k to id))
    }

    /** Kategori 2 hafta üst üste düşüyorsa uyarı: (kategori, 3 haftalık yüzdeler). */
    fun earlyWarnings(today: LocalDate, i: LifeInputs): List<Pair<KpiCat, List<Int>>> {
        val weeks = (2 downTo 0).map { back -> weekStart(today.minusWeeks(back.toLong())).let { s -> (0..6).map { s.plusDays(it.toLong()) }.filter { !it.isAfter(today) } } }
        return KPI_CATS.mapNotNull { c ->
            val ks = KPIS.filter { it.cat == c.n }
            val p = weeks.map { ds -> ks.mapNotNull { pctRange(it, ds, i) }.takeIf { it.isNotEmpty() }?.average()?.toInt() }
            if (p.any { it == null }) null else {
                val v = p.filterNotNull()
                if (v[0] > v[1] && v[1] > v[2] && v[0] - v[2] >= 10) c to v else null
            }
        }
    }

    /* ---------------- Sezonlar ---------------- */

    data class Season(val id: String, val start: LocalDate, val theme: String, val goal: String, val kpis: List<String>, val review: String = "") {
        val end: LocalDate get() = start.plusWeeks(12).minusDays(1)
        fun week(d: LocalDate) = (ChronoUnit.DAYS.between(start, d) / 7 + 1).toInt()
        fun contains(d: LocalDate) = !d.isBefore(start) && !d.isAfter(end)
    }

    fun seasons(s: Map<String, Any?>): List<Season> = (s["seasons"] as? List<*>).orEmpty().mapNotNull { v ->
        val m = map(v)
        val st = (m["start"] as? String)?.let { runCatching { LocalDate.parse(it) }.getOrNull() } ?: return@mapNotNull null
        Season(m["id"] as? String ?: st.toString(), st, m["theme"] as? String ?: "", m["goal"] as? String ?: "",
            (m["kpis"] as? List<*>).orEmpty().filterIsInstance<String>(), m["review"] as? String ?: "")
    }.sortedBy { it.start }

    fun saveSeasons(l: List<Season>) = Store.setSetting("seasons", l.map {
        mapOf("id" to it.id, "start" to it.start.toString(), "theme" to it.theme, "goal" to it.goal, "kpis" to it.kpis, "review" to it.review)
    })

    fun currentSeason(s: Map<String, Any?>, d: LocalDate) = seasons(s).lastOrNull { it.contains(d) }

    val SEASON_THEMES = listOf("Gelir sezonu", "Beden sezonu", "Ustalık sezonu", "Dil sezonu", "Düzen sezonu", "Aile ve kardeşlik sezonu")

    /* ---------------- Güç kartı ---------------- */

    fun strengthNames(s: Map<String, Any?>): List<Pair<String, String>> {
        val l = (s["strength"] as? List<*>).orEmpty().mapNotNull { v -> map(v).let { m -> (m["name"] as? String)?.let { it to (m["unit"] as? String ?: "tekrar") } } }
        return l.ifEmpty { listOf("Şınav" to "tekrar", "Squat" to "tekrar", "Plank" to "sn") }
    }

    fun setStrengthNames(l: List<Pair<String, String>>) = Store.setSetting("strength", l.map { mapOf("name" to it.first, "unit" to it.second) })

    /** Haftalık en iyi değerler: son 8 hafta (eski → yeni). */
    fun strengthWeeks(idx: Int, today: LocalDate, life: Map<LocalDate, Map<String, Double>>): List<Pair<LocalDate, Double?>> =
        (7 downTo 0).map { back ->
            val s = weekStart(today.minusWeeks(back.toLong()))
            s to (0..6).mapNotNull { life[s.plusDays(it.toLong())]?.get("str_$idx") }.maxOrNull()
        }

    /* ---------------- Cesaret, rol sorumluluğu, kardeşlik ---------------- */

    fun weekly(s: Map<String, Any?>, key: String, d: LocalDate): Map<String, Any?> {
        @Suppress("UNCHECKED_CAST")
        return (map(s[key])[weekKey(weekStart(d))] as? Map<String, Any?>).orEmpty()
    }

    fun setWeekly(key: String, d: LocalDate, value: Map<String, Any?>) {
        @Suppress("UNCHECKED_CAST")
        val cur = (Store.settings.value[key] as? Map<String, Any?>).orEmpty()
        Store.setSetting(key, cur + (weekKey(weekStart(d)) to value))
    }

    data class Brother(val name: String, val phone: String)

    fun brothers(s: Map<String, Any?>): List<Brother> = (s["brothers"] as? List<*>).orEmpty().mapNotNull { v ->
        map(v).let { m -> (m["name"] as? String)?.takeIf { it.isNotBlank() }?.let { Brother(it, m["phone"] as? String ?: "") } }
    }

    fun setBrothers(l: List<Brother>) = Store.setSetting("brothers", l.map { mapOf("name" to it.name, "phone" to it.phone) })

    val COURAGE_IDEAS = listOf(
        "Ertelediğin bir müşteriyi ara ve teklifini söyle",
        "Fiyatını yüksek sesle ve özür dilemeden söyle",
        "Birinden açıkça geri bildirim iste",
        "Kaçındığın zor bir konuşmayı yap",
        "Tanımadığın 3 kişiye kendini ve işini anlat",
        "Bir topluluk önünde 2 dakika konuş",
        "Hayır demen gereken bir şeye hayır de",
        "Ertelediğin bir kararı bugün ver",
    )
}

/** Yaşam karnesi ile 44 KPI'ın aynı şeyi iki kez sormaması için ortak değerler. */
val SHARED_BY_KPI = mapOf("energy" to "h_enerji", "emotional" to "h_duygusal", "mental" to "h_mental", "worship" to "r_dini", "unwind" to "s_kafa", "morning" to "g_sabah")
