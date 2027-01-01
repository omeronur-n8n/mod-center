package com.omeronur.gelisio.data

import java.time.LocalDate
import java.time.YearMonth

/*
 * Aylık sağlık planı: beslenme hedefleri, 3 vardiyalı öğünler, spor listesi, uyku, duygusal-enerji göstergeleri, kilo.
 * users/{uid}/settings/app → "healthPlans" { "2027-01": {...}, "2027-02": {...} } olarak tutulur; her ay kullanıcı günceller.
 * Bir ayın planı yoksa en yakın önceki ayın planı geçerli sayılır ("Geçen aydan kopyala" ile o aya yazılır).
 */

data class HpMeal(val name: String, val items: List<String>, val kcal: Int, val protein: Int)
data class HpMove(val name: String, val dose: String, val place: String, val days: List<Int> = emptyList()) {
    fun dueOn(d: LocalDate) = days.isEmpty() || d.dayOfWeek.value in days
}
data class HpRow(val name: String, val target: String, val limit: String)

data class HealthPlan(
    val ym: String,
    val kcalMin: Int, val kcalMax: Int,
    val protein: Int, val fat: Int, val carb: Int, val fiber: Int,
    val limits: Map<String, String>, // kcal/protein/fat/carb/fiber → kritik sınır metni
    val startKg: Double, val targetKg: Double, val longKg: Double,
    val steps: Int,
    val sleepMin: Double, val sleepMax: Double, val bed: String, val wake: String,
    val fluidMl: Int,
    val meals: Map<String, List<HpMeal>>,
    val moves: List<HpMove>,
    val emo: List<HpRow>,
    val note: String = "",
) {
    /** Makrolardan hesaplanan kalori (protein·4 + karbonhidrat·4 + yağ·9). */
    val macroKcal: Int get() = protein * 4 + carb * 4 + fat * 9
    val vardiyas: Int get() = meals.values.maxOfOrNull { it.size }?.coerceAtLeast(1) ?: 1

    fun options(slot: String): List<Meal> = meals[slot].orEmpty().mapIndexed { k, m ->
        Meal("hp_${slot}_$k", m.name, m.items, m.kcal, m.protein, "", listOf("plan", "v${k + 1}"))
    }
    /** O günün vardiyası (1..n): günler sırayla döner. */
    fun vardiyaOf(d: LocalDate): Int = (d.toEpochDay().mod(vardiyas.toLong())).toInt() + 1

    fun toMap(): Map<String, Any?> = mapOf(
        "kcalMin" to kcalMin, "kcalMax" to kcalMax, "protein" to protein, "fat" to fat, "carb" to carb, "fiber" to fiber,
        "limits" to limits, "startKg" to startKg, "targetKg" to targetKg, "longKg" to longKg, "steps" to steps,
        "sleepMin" to sleepMin, "sleepMax" to sleepMax, "bed" to bed, "wake" to wake, "fluidMl" to fluidMl, "note" to note,
        "meals" to meals.mapValues { (_, l) -> l.map { mapOf("name" to it.name, "items" to it.items, "kcal" to it.kcal, "protein" to it.protein) } },
        "moves" to moves.map { mapOf("name" to it.name, "dose" to it.dose, "place" to it.place, "days" to it.days) },
        "emo" to emo.map { mapOf("name" to it.name, "target" to it.target, "limit" to it.limit) },
    )

    companion object {
        private fun Any?.i(def: Int = 0) = (this as? Number)?.toInt() ?: def
        private fun Any?.d(def: Double = 0.0) = (this as? Number)?.toDouble() ?: def
        private fun Any?.s(def: String = "") = (this as? String) ?: def
        private fun Any?.list(): List<Any?> = (this as? List<*>) ?: emptyList()
        private fun Any?.map(): Map<*, *> = (this as? Map<*, *>) ?: emptyMap<String, Any?>()

        fun fromMap(ym: String, m: Map<*, *>) = HealthPlan(
            ym, m["kcalMin"].i(), m["kcalMax"].i(), m["protein"].i(), m["fat"].i(), m["carb"].i(), m["fiber"].i(),
            m["limits"].map().entries.associate { it.key.toString() to it.value.s() },
            m["startKg"].d(), m["targetKg"].d(), m["longKg"].d(), m["steps"].i(),
            m["sleepMin"].d(), m["sleepMax"].d(), m["bed"].s(), m["wake"].s(), m["fluidMl"].i(),
            MEAL_SLOTS.associate { (slot, _) ->
                slot to m["meals"].map()[slot].list().map { x -> val o = x.map(); HpMeal(o["name"].s(), o["items"].list().map { it.s() }, o["kcal"].i(), o["protein"].i()) }
            },
            m["moves"].list().map { x -> val o = x.map(); HpMove(o["name"].s(), o["dose"].s(), o["place"].s(), o["days"].list().map { it.i() }) },
            m["emo"].list().map { x -> val o = x.map(); HpRow(o["name"].s(), o["target"].s(), o["limit"].s()) },
            m["note"].s(),
        )
    }
}

object HealthPlans {
    const val KEY = "healthPlans"

    /** Ocak 2027 · kullanıcının "Günlük Vardiyalı Beslenme Planı 2027" ve "Sağlık Planlaması KPI 2027" belgelerinden. */
    val JAN_2027 = HealthPlan(
        "2027-01", 1750, 1900, 130, 55, 240, 35,
        mapOf(
            "kcal" to "En az 1750 kcal",
            "protein" to "Öğün başına 45–50 g",
            "fat" to "45 g'ın altına inme",
            "carb" to "Spor öncesi ve sonrasına yay",
            "fiber" to "Her öğünde sebze ya da tahıl olsun",
        ),
        81.5, 79.0, 68.0, 10000, 8.0, 9.0, "23:00–00:00", "07:00–08:00", 0,
        mapOf(
            "breakfast" to listOf(
                HpMeal("Kakaolu fit shake (400 ml)", listOf("200 g süzme yoğurt", "2 YK (~40 g) tuzsuz lor", "1 büyük muz + 1 YK yulaf", "1 YK kakao + tarçın", "~80–100 ml yarım yağlı süt"), 445, 26),
                HpMeal("Klasik serpme tabak", listOf("2 haşlanmış yumurta", "60 g beyaz/süzme peynir", "5–6 zeytin (veya 2 ceviz)", "1,5 dilim tam buğday ekmeği", "Sınırsız söğüş yeşillik"), 445, 26),
                HpMeal("Süzme yoğurtlu çıtır kase", listOf("200 g süzme yoğurt", "3 YK yulaf + bol tarçın", "1 küçük elma (veya 1/2 muz)", "2 adet tam ceviz içi"), 445, 26),
            ),
            "lunch" to listOf(
                HpMeal("Ev yemeği düzeni", listOf("160–170 g tavuk/köfte", "5–6 YK bulgur pilavı (veya 1 kase çorba + 1 dilim ekmek)", "1 kase yoğurt/ayran", "Bol salata (1 TK zeytinyağlı)"), 625, 47),
                HpMeal("2 dakikada pratik dürüm", listOf("1 tam buğday lavaş", "8 dilim (~100 g) hindi füme", "3 YK tuzsuz lor/süzme peynir", "Bol yeşillik + 1 ayran", "1 küçük boy meyve"), 625, 47),
                HpMeal("Kıymalı yoğurtlu makarna", listOf("140 g yağsız dana kıyma", "6–7 YK normal makarna", "3 YK süzme yoğurt", "Bol yeşillik salata"), 625, 47),
            ),
            "snack" to listOf(
                HpMeal("Yürüyüş öncesi enerji", listOf("1 su bardağı (200 ml) kefir veya ayran", "1 küçük muz veya elma", "8–10 çiğ badem/fındık"), 235, 15),
                HpMeal("Proteinli kakaolu kase", listOf("150 g süzme yoğurt", "1 YK şekersiz kakao", "1 TK bal veya pekmez", "1 adet kırılmış ceviz içi"), 235, 15),
                HpMeal("Hafif ara öğün", listOf("Akşam mantı, börek veya kızartma varsa", "Sadece 1 bardak ayran/kefir + sade kahve"), 235, 15),
            ),
            "dinner" to listOf(
                HpMeal("Anne yemeği (kontrollü serbest)", listOf("Tencere yemeğinin suyunu süzüp tanesinden 1 porsiyon (8–10 YK) veya 150 g et/tavuk/köfte", "Ekmek (1 dilim), pilav (4 YK) veya çorbadan (1 kase) sadece 1 tanesi", "Yanında mutlaka 1 büyük kase (200 g) yoğurt/cacık + bol salata"), 575, 40),
            ),
        ),
        listOf(
            HpMove("Yürüyüş", "10.000 adım", "Gül Parkı"),
            HpMove("Bacak itme güçlendirme aleti", "4 × 20", "Gül Parkı"),
            HpMove("Bel esnetme aleti", "3 × 10", "Gül Parkı"),
            HpMove("İkili omuz güçlendirme aleti", "4 × 20", "Gül Parkı"),
            HpMove("Goblet squat (dambıl çömelme)", "3 × 10", "Ev"),
            HpMove("Bent-over dumbbell row (sırt çekiş)", "3 × 10", "Ev"),
            HpMove("Dumbbell biceps curl (ön kol)", "3 × 10", "Ev"),
            HpMove("Overhead triceps extension (arka kol)", "3 × 10", "Ev"),
            HpMove("Dumbbell shoulder press (omuz itme)", "3 × 10", "Ev"),
            HpMove("Dumbbell lateral raise (yan omuz açış)", "3 × 10", "Ev"),
            HpMove("Dumbbell floor press (göğüs)", "3 × 10", "Ev"),
        ),
        listOf(
            HpRow("Duygusal açlık farkındalığı", "%80+ ayırt etme", "Yemeden önce Gelisio · Boşta kaldım"),
            HpRow("İçsel motivasyon odağı", "Haftada en az 3 kez", "Enerjiye odaklan"),
            HpRow("Sabah uyanma enerjisi", "7/10 ve üzeri", "Alarmdan 15 dk sonra ayıl"),
            HpRow("Gün içi hareketlilik", "Canlı ve istekli", "Ağırlık hissetmemelisin"),
        ),
    )

    fun stored(settings: Map<String, Any?>): Map<String, HealthPlan> =
        ((settings[KEY] as? Map<*, *>) ?: emptyMap<String, Any?>()).mapNotNull { (k, v) ->
            val ym = k?.toString() ?: return@mapNotNull null
            val m = v as? Map<*, *> ?: return@mapNotNull null
            ym to HealthPlan.fromMap(ym, m)
        }.toMap()

    /** Tüm planlar; Ocak 2027 hiç kaydedilmediyse hazır Ocak planı eklenir. */
    fun all(settings: Map<String, Any?>): Map<String, HealthPlan> {
        val s = stored(settings)
        return if ("2027-01" in s) s else s + ("2027-01" to JAN_2027)
    }

    /** Ayın kendi planı (yoksa null). */
    fun of(settings: Map<String, Any?>, ym: YearMonth): HealthPlan? = all(settings)[ym.toString()]

    /** Geçerli plan: o ayınki, yoksa en yakın önceki ayınki. */
    fun active(settings: Map<String, Any?>, d: LocalDate): HealthPlan? {
        val key = YearMonth.from(d).toString()
        return all(settings).filterKeys { it <= key }.maxByOrNull { it.key }?.value
    }
    fun active(d: LocalDate = LocalDate.now()) = active(Store.settings.value, d)

    fun save(p: HealthPlan) {
        val cur = ((Store.settings.value[KEY] as? Map<*, *>) ?: emptyMap<String, Any?>()).entries.associate { it.key.toString() to it.value }
        Store.setSetting(KEY, cur + (p.ym to p.toMap()))
    }
    fun delete(ym: String) {
        val cur = ((Store.settings.value[KEY] as? Map<*, *>) ?: emptyMap<String, Any?>()).entries.associate { it.key.toString() to it.value }
        Store.setSetting(KEY, cur - ym)
    }

    const val MOVE_PREFIX = "hp"
    fun moveId(k: Int) = "$MOVE_PREFIX$k"
}

/** Bir ayın plan–gerçek karnesi. */
data class HealthReport(
    val days: Int, val mealDays: Int, val avgKcal: Int?, val avgProtein: Int?, val inRangeDays: Int,
    val sportDays: Int, val movesDone: Int, val avgSteps: Int?, val stepDays: Int,
    val avgSleep: Double?, val kgFirst: Double?, val kgLast: Double?,
)

fun healthReport(p: HealthPlan, ym: YearMonth, today: LocalDate, bodyDays: Map<LocalDate, BodyDay>, weights: List<WeightEntry>, i: LifeInputs?, cat: CatalogData): HealthReport {
    val ds = monthDates(ym, today)
    val meal = ds.mapNotNull { d ->
        val b = bodyDays[d] ?: return@mapNotNull null
        // Bugün yalnızca 4 öğün de işaretlendiyse sayılır (yarım gün ortalamayı düşürmesin)
        if (b.eaten.isEmpty() || (d == today && b.eaten.size < MEAL_SLOTS.size)) return@mapNotNull null
        val plan = dayPlan(d, cat, b, false)
        Pair(plan.filterKeys { it in b.eaten }.values.sumOf { it.kcal } + b.snackKcal, plan.filterKeys { it in b.eaten }.values.sumOf { it.protein })
    }
    val sport = ds.map { d -> bodyDays[d]?.moves.orEmpty().count { it.startsWith(HealthPlans.MOVE_PREFIX) } }
    val steps = ds.mapNotNull { d -> bodyDays[d]?.steps?.takeIf { it > 0 } }
    val sleep = if (i == null) emptyList() else ds.mapNotNull { dayValue("sleep_h", it, i) }
    val w = weights.filter { YearMonth.from(it.date) == ym && !it.date.isAfter(today) }.sortedBy { it.date }
    return HealthReport(
        ds.size, meal.size,
        meal.takeIf { it.isNotEmpty() }?.map { it.first }?.average()?.toInt(),
        meal.takeIf { it.isNotEmpty() }?.map { it.second }?.average()?.toInt(),
        meal.count { it.first in p.kcalMin..p.kcalMax },
        sport.count { it > 0 }, sport.sum(),
        steps.takeIf { it.isNotEmpty() }?.average()?.toInt(), steps.size,
        sleep.takeIf { it.isNotEmpty() }?.average(),
        w.firstOrNull()?.kg, w.lastOrNull()?.kg,
    )
}
