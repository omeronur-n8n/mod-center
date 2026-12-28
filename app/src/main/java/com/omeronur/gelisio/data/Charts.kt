package com.omeronur.gelisio.data

import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Grafikler ekranı ve Excel dışa aktarımı için ortak seriler. */

enum class ChartRange(val label: String, val sub: String) {
    D30("30 gün", "Gün gün"),
    W13("13 hafta", "Hafta hafta · günlük ortalama"),
    M12("12 ay", "Ay ay · günlük ortalama"),
}

data class Bucket(val label: String, val dates: List<LocalDate>)

data class Series(val name: String, val values: List<Double?>) {
    val hasData get() = values.any { it != null }
}

/** Tek grafik: bir ya da birkaç seri, isteğe bağlı hedef çizgisi. */
data class ChartSpec(
    val id: String,
    val title: String,
    val unit: String,
    val series: List<Series>,
    val labels: List<String>,
    val target: Double? = null,
    val higherBetter: Boolean = true,
    val bars: Boolean = false,
    val note: String = "",
) {
    val hasData get() = series.any { it.hasData }
}

private val TR = Locale("tr")
private val DM = DateTimeFormatter.ofPattern("d MMM", TR)
private val MON = DateTimeFormatter.ofPattern("MMM", TR)

fun chartBuckets(r: ChartRange, today: LocalDate): List<Bucket> = when (r) {
    ChartRange.D30 -> (29 downTo 0).map { val d = today.minusDays(it.toLong()); Bucket(d.format(DM), listOf(d)) }
    ChartRange.W13 -> (12 downTo 0).map { back ->
        val ws = weekStart(today).minusWeeks(back.toLong())
        Bucket(ws.format(DM), generateSequence(ws) { it.plusDays(1) }.take(7).filter { !it.isAfter(today) }.toList())
    }
    ChartRange.M12 -> lastMonths(12, today).map { ym -> Bucket(ym.format(MON).take(3), monthDates(ym, today)) }
}

fun lastMonths(n: Int, today: LocalDate): List<YearMonth> = (n - 1 downTo 0).map { YearMonth.from(today).minusMonths(it.toLong()) }

private fun List<Double>.avgOrNull() = if (isEmpty()) null else average()

object Charts {
    /** Girilmiş günlerin ortalaması (girilmeyen gün hesaba katılmaz). */
    fun avg(key: String, b: List<Bucket>, i: LifeInputs) = b.map { bk -> bk.dates.mapNotNull { dayValue(key, it, i) }.avgOrNull() }

    /** Toplam / gün sayısı: hiç kayıt yoksa boş. */
    fun perDay(b: List<Bucket>, f: (LocalDate) -> Double?): List<Double?> = b.map { bk ->
        val v = bk.dates.map { f(it) }
        if (v.all { it == null } || bk.dates.isEmpty()) null else v.sumOf { it ?: 0.0 } / bk.dates.size
    }

    fun discipline(b: List<Bucket>, i: LifeInputs) = b.map { bk ->
        bk.dates.mapNotNull { dayScore(it, i.habits, i.logs, i.stds, i.sidx).pct?.toDouble() }.avgOrNull()?.times(100)
    }

    fun weight(b: List<Bucket>, i: LifeInputs) = b.map { bk ->
        val set = bk.dates.toSet()
        i.weights.filter { it.date in set }.maxByOrNull { it.date }?.kg
    }

    fun funnelTotals(dates: List<LocalDate>, i: LifeInputs): List<Pair<String, Double>> =
        FUNNEL.map { (k, l) -> l to dates.sumOf { i.life[it]?.get(k) ?: 0.0 } }

    fun money(months: List<YearMonth>, i: LifeInputs): List<Series> {
        fun m(ym: YearMonth, k: String) = i.months[ym.toString()]?.get(k)
        return listOf(
            Series("Gelir", months.map { m(it, "income") }),
            Series("Birikim", months.map { m(it, "saved") }),
            Series("Gider", months.map { ym -> listOfNotNull(m(ym, "essential"), m(ym, "lifestyle")).takeIf { it.isNotEmpty() }?.sum() }),
        )
    }

    /** Ay ay genel skorlar: disiplin, yaşam karnesi, 44 KPI. */
    fun scores(months: List<YearMonth>, today: LocalDate, i: LifeInputs): List<Series> {
        val mb = months.map { Bucket("", monthDates(it, today)) }
        // Hiç giriş olmayan ay "0" değil "veri yok" sayılır.
        val has = mb.map { b -> b.dates.any { d -> i.life.containsKey(d) } || i.months.containsKey(YearMonth.from(b.dates.firstOrNull() ?: today).toString()) }
        fun mask(v: List<Double?>) = v.mapIndexed { k, x -> if (has[k]) x else null }
        return listOf(
            Series("44 KPI", mask(months.map { kpiReport(it, today, i).overall()?.toDouble() })),
            Series("Yaşam karnesi", mask(months.map { monthReport(it, today, i).score?.toDouble() })),
            Series("Disiplin", discipline(mb, i)),
        )
    }

    /** Bu ay ve geçen ay, 10 KPI kategorisi. */
    fun kpiCats(today: LocalDate, i: LifeInputs): List<Triple<String, Int?, Int?>> {
        val now = kpiReport(YearMonth.from(today), today, i)
        val prev = kpiReport(YearMonth.from(today).minusMonths(1), today, i)
        return now.map { c -> Triple("${c.cat.emoji} ${c.cat.title}", c.pct, prev.firstOrNull { it.cat.n == c.cat.n }?.pct) }
    }

    fun build(r: ChartRange, today: LocalDate, i: LifeInputs): List<ChartSpec> {
        val b = chartBuckets(r, today)
        val labels = b.map { it.label }
        val months = lastMonths(12, today)
        val mLabels = months.map { it.format(MON).take(3) }
        val deep = perDay(b) { d -> dayValue("deep", d, i) ?: if (i.life.containsKey(d) || i.sessions.any { it.date == d }) 0.0 else null }
        val lang = perDay(b) { d -> i.langLogs.filter { it.date == d }.sumOf { it.minutes }.takeIf { it > 0 }?.toDouble() }
        return listOf(
            ChartSpec("disc", "Disiplin skoru", "%", listOf(Series("Disiplin", discipline(b, i))), labels, 80.0, note = "Alışkanlık + standart tamamlama"),
            ChartSpec("scores", "Genel skorlar · ay ay", "%", scores(months, today, i), mLabels, 80.0, bars = false),
            ChartSpec("money", "Para · ay ay", "₺", money(months, i), mLabels, bars = true),
            ChartSpec("sleep", "Uyku", "saat", listOf(Series("Uyku", avg("sleep_h", b, i))), labels, i.targets["sleep_h"] ?: 7.5),
            ChartSpec("steps", "Adım", "adım", listOf(Series("Adım", avg("steps", b, i))), labels, i.stepGoal.toDouble()),
            ChartSpec("deep", "Derin odak", "dk/gün", listOf(Series("Derin odak", deep)), labels, i.targets["deep"] ?: 90.0),
            ChartSpec("social", "Sosyal medya", "dk/gün", listOf(Series("Sosyal medya", avg("social", b, i))), labels, i.targets["social"] ?: 45.0, higherBetter = false),
            ChartSpec("lang", "Dil çalışması", "dk/gün", listOf(Series("Dil", lang)), labels),
            ChartSpec("mood", "Enerji ve ruh hali", "/5", listOf(
                Series("Enerji", avg("energy", b, i)), Series("Duygusal", avg("emotional", b, i)), Series("Mental", avg("mental", b, i)),
            ), labels, 4.0),
            ChartSpec("weight", "Kilo", "kg", listOf(Series("Kilo", weight(b, i))), labels, i.targetKg.takeIf { it > 0 }, higherBetter = false),
        )
    }
}

/** Ortalama, son değer ve ilk yarı → ikinci yarı yönü. */
data class SeriesSummary(val avg: Double?, val last: Double?, val trend: Double?)

fun summarize(values: List<Double?>): SeriesSummary {
    val v = values.filterNotNull()
    if (v.isEmpty()) return SeriesSummary(null, null, null)
    val half = values.size / 2
    val a = values.take(half).filterNotNull().avgOrNull()
    val c = values.drop(half).filterNotNull().avgOrNull()
    return SeriesSummary(v.average(), values.lastOrNull { it != null }, if (a != null && c != null) c - a else null)
}
