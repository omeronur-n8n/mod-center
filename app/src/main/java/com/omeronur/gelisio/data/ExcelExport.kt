package com.omeronur.gelisio.data

import java.io.OutputStream
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.util.Locale

/** Grafikli, formüllü Excel dosyası: Pano, KPI, Günlük, Aylık, Hedefler. */
object ExcelExport {
    private val TR = Locale("tr")
    private val MY = DateTimeFormatter.ofPattern("MMM yy", TR)
    private val DMY = DateTimeFormatter.ofPattern("d MMMM yyyy", TR)

    private class Row(val label: String, val unit: String, val style: Int, val values: List<Double?>? = null, val ratio: Pair<String, String>? = null, val group: Boolean = false)

    fun write(out: OutputStream, i: LifeInputs, today: LocalDate) = Xlsx.write(out, sheets(i, today))

    fun sheets(i: LifeInputs, today: LocalDate): List<XSheet> {
        val months = lastMonths(12, today)
        val reports = months.associateWith { kpiReport(it, today, i) }
        return listOf(pano(i, today, months, reports), kpi(today, months, reports), daily(i, today), monthly(i), goals(i))
    }

    private fun pano(i: LifeInputs, today: LocalDate, months: List<YearMonth>, reports: Map<YearMonth, List<KpiCatResult>>): XSheet {
        val s = XSheet("Pano")
        val b = months.map { Bucket(it.format(MY), monthDates(it, today)) }
        val money = Charts.money(months, i)
        val sc = Charts.scores(months, today, i)
        val funnel = FUNNEL.map { (k, _) -> b.map { bk -> bk.dates.sumOf { d -> i.life[d]?.get(k) ?: 0.0 }.takeIf { it > 0 } } }
        val rows = listOf(
            Row("Skorlar", "", XStyle.GROUP, group = true),
            Row("44 KPI genel", "%", XStyle.PCT, sc[0].values),
            Row("Yaşam karnesi", "%", XStyle.PCT, sc[1].values),
            Row("Disiplin skoru", "%", XStyle.PCT, sc[2].values),
            Row("Para", "", XStyle.GROUP, group = true),
            Row("Gelir", "₺", XStyle.TL, money[0].values),
            Row("Birikim", "₺", XStyle.TL, money[1].values),
            Row("Gider (hayati + yaşam tarzı)", "₺", XStyle.TL, money[2].values),
            Row("Birikim oranı", "%", XStyle.PCT, ratio = "Birikim" to "Gelir"),
            Row("Beden ve zihin · günlük ortalama", "", XStyle.GROUP, group = true),
            Row("Uyku", "saat", XStyle.DEC, Charts.avg("sleep_h", b, i)),
            Row("Adım", "adım", XStyle.INT, Charts.avg("steps", b, i)),
            Row("Derin odak", "dk/gün", XStyle.INT, Charts.perDay(b) { d -> dayValue("deep", d, i) ?: if (i.life.containsKey(d)) 0.0 else null }),
            Row("Sosyal medya", "dk/gün", XStyle.INT, Charts.avg("social", b, i)),
            Row("Dil çalışması", "dk/gün", XStyle.INT, Charts.perDay(b) { d -> i.langLogs.filter { it.date == d }.sumOf { it.minutes }.takeIf { it > 0 }?.toDouble() }),
            Row("Enerji", "/5", XStyle.DEC, Charts.avg("energy", b, i)),
            Row("Duygusal sağlık", "/5", XStyle.DEC, Charts.avg("emotional", b, i)),
            Row("Mental sağlık", "/5", XStyle.DEC, Charts.avg("mental", b, i)),
            Row("Kilo (ay sonu)", "kg", XStyle.DEC, Charts.weight(b, i)),
            Row("Satış hunisi · ay toplamı", "", XStyle.GROUP, group = true),
        ) + FUNNEL.mapIndexed { fi, (_, l) -> Row(l, "adet", XStyle.INT, funnel[fi]) } +
            Row("Kapanış oranı (kapanış / teklif)", "%", XStyle.PCT, ratio = "Kapanış" to "Teklif")

        s.set(0, 0, "Gelisio · 12 aylık pano", XStyle.TITLE)
        s.set(1, 0, "Oluşturuldu: ${today.format(DMY)} · son 12 ay · boş hücre = veri yok", XStyle.MUTED)
        val head = 3
        s.set(head, 0, "Ölçüm", XStyle.HEAD)
        months.forEachIndexed { c, ym -> s.set(head, 1 + c, ym.format(MY), XStyle.HEAD) }
        s.set(head, 13, "12 ay ort.", XStyle.HEAD); s.set(head, 14, "Son ay", XStyle.HEAD); s.set(head, 15, "Değişim", XStyle.HEAD); s.set(head, 16, "Birim", XStyle.HEAD)
        s.width(0, 32.0); (1..12).forEach { s.width(it, 10.0) }; s.width(13, 11.0); s.width(14, 10.0); s.width(15, 10.0); s.width(16, 8.0)
        s.freezeRow = head + 1; s.freezeCol = 1

        val rowOf = mutableMapOf<String, Int>()
        val valuesOf = mutableMapOf<String, List<Double?>>()
        rows.forEachIndexed { k, row ->
            val r = head + 1 + k
            rowOf[row.label] = r
            if (row.group) { (0..16).forEach { c -> s.set(r, c, if (c == 0) row.label else "", XStyle.GROUP) }; return@forEachIndexed }
            s.set(r, 0, row.label)
            val vals: List<Double?> = row.values ?: run {
                val (num, den) = row.ratio!!
                val nv = valuesOf[rows.first { it.label.startsWith(num) }.label]!!
                val dv = valuesOf[rows.first { it.label.startsWith(den) }.label]!!
                nv.indices.map { j -> val n = nv[j]; val d = dv[j]; if (n != null && d != null && d > 0) n / d * 100 else null }
            }
            valuesOf[row.label] = vals
            vals.forEachIndexed { j, v ->
                if (row.ratio != null) {
                    val nr = rowOf[rows.first { it.label.startsWith(row.ratio.first) }.label]!!
                    val dr = rowOf[rows.first { it.label.startsWith(row.ratio.second) }.label]!!
                    val n = ref(nr, 1 + j); val d = ref(dr, 1 + j)
                    s.set(r, 1 + j, F("IF(AND(ISNUMBER($n),ISNUMBER($d),N($d)>0),$n/$d*100,\"\")", v), row.style)
                } else s.set(r, 1 + j, v, row.style)
            }
            val nn = vals.filterNotNull()
            val rg = "${ref(r, 1)}:${ref(r, 12)}"
            s.set(r, 13, F("IFERROR(AVERAGE($rg),\"\")", nn.takeIf { it.isNotEmpty() }?.average()), row.style)
            s.set(r, 14, F("IF(ISNUMBER(${ref(r, 12)}),${ref(r, 12)},\"\")", vals.last()), row.style)
            val diff = if (vals[11] != null && vals[10] != null) vals[11]!! - vals[10]!! else null
            s.set(r, 15, F("IF(AND(ISNUMBER(${ref(r, 12)}),ISNUMBER(${ref(r, 11)})),${ref(r, 12)}-${ref(r, 11)},\"\")", diff),
                if (row.style == XStyle.TL) XStyle.TL else if (row.style == XStyle.INT) XStyle.INT else XStyle.DEC)
            s.set(r, 16, row.unit, XStyle.MUTED)
        }
        listOf("44 KPI genel", "Disiplin skoru").let { s.colorScale("${ref(rowOf[it[0]]!!, 1)}:${ref(rowOf[it[1]]!!, 12)}") }

        val cats = absRef("Pano", head, 1, head, 12)
        fun ser(vararg labels: String) = labels.map { absRef("Pano", rowOf[it]!!, 0) to absRef("Pano", rowOf[it]!!, 1, rowOf[it]!!, 12) }
        var top = head + rows.size + 3
        s.set(top - 1, 0, "Grafikler", XStyle.TITLE)
        fun chart(title: String, bar: Boolean, vararg labels: String) {
            s.chart(XChart(title, bar, cats, ser(*labels), 0, top, 9, top + 17)); top += 18
        }
        chart("Skorlar (%)", false, "44 KPI genel", "Yaşam karnesi", "Disiplin skoru")
        chart("Para (₺)", true, "Gelir", "Birikim", "Gider (hayati + yaşam tarzı)")
        chart("Satış hunisi (adet)", true, *FUNNEL.map { it.second }.toTypedArray())
        chart("Uyku (saat) ve enerji (/5)", false, "Uyku", "Enerji")
        chart("Derin odak, sosyal medya, dil (dk/gün)", false, "Derin odak", "Sosyal medya", "Dil çalışması")
        chart("Kilo (kg)", false, "Kilo (ay sonu)")
        return s
    }

    private fun kpi(today: LocalDate, months: List<YearMonth>, reports: Map<YearMonth, List<KpiCatResult>>): XSheet {
        val s = XSheet("KPI")
        s.set(0, 0, "44 KPI · ay ay gerçekleşme (%)", XStyle.TITLE)
        s.set(1, 0, "Yüzde = gerçekleşen / hedef. Boş = o ay veri ya da hedef yok.", XStyle.MUTED)
        val h = 3
        s.set(h, 0, "Kategori", XStyle.HEAD); s.set(h, 1, "KPI", XStyle.HEAD)
        months.forEachIndexed { c, ym -> s.set(h, 2 + c, ym.format(MY), XStyle.HEAD) }
        s.set(h, 14, "12 ay ort.", XStyle.HEAD); s.set(h, 15, "Bu ay gerçekleşen", XStyle.HEAD); s.set(h, 16, "Hedef", XStyle.HEAD)
        s.width(0, 22.0); s.width(1, 30.0); (2..13).forEach { s.width(it, 8.5) }; s.width(14, 10.0); s.width(15, 26.0); s.width(16, 16.0)
        s.freezeRow = h + 1; s.freezeCol = 2
        val cur = reports[YearMonth.from(today)].orEmpty().flatMap { it.items }.associateBy { it.def.id }
        var r = h + 1
        KPI_CATS.forEach { cat ->
            KPIS.filter { it.cat == cat.n }.forEach { k ->
                s.set(r, 0, "${cat.n}. ${cat.title}"); s.set(r, 1, k.label)
                val vals = months.map { ym -> reports[ym]?.flatMap { it.items }?.firstOrNull { it.def.id == k.id }?.pct?.toDouble() }
                vals.forEachIndexed { c, v -> s.set(r, 2 + c, v, XStyle.PCT) }
                s.set(r, 14, F("IFERROR(AVERAGE(${ref(r, 2)}:${ref(r, 13)}),\"\")", vals.filterNotNull().takeIf { it.isNotEmpty() }?.average()), XStyle.PCT)
                cur[k.id]?.let { s.set(r, 15, it.realized); s.set(r, 16, it.target) }
                r++
            }
        }
        s.colorScale("${ref(h + 1, 2)}:${ref(r - 1, 14)}")
        s.set(r, 1, "Genel (kategori ortalaması)", XStyle.BOLD)
        months.forEachIndexed { c, ym -> s.set(r, 2 + c, reports[ym]?.overall()?.toDouble(), XStyle.PCT) }
        r += 2
        s.set(r, 0, "Kategori", XStyle.HEAD); months.forEachIndexed { c, ym -> s.set(r, 2 + c, ym.format(MY), XStyle.HEAD) }; s.set(r, 1, "", XStyle.HEAD)
        val catStart = r + 1
        KPI_CATS.forEach { cat ->
            r++
            s.set(r, 0, "${cat.n}. ${cat.title}")
            months.forEachIndexed { c, ym -> s.set(r, 2 + c, reports[ym]?.firstOrNull { it.cat.n == cat.n }?.pct?.toDouble(), XStyle.PCT) }
        }
        s.colorScale("${ref(catStart, 2)}:${ref(r, 13)}")
        return s
    }

    private fun keyOrder(keys: Set<String>): List<String> {
        val metric = LIFE_CATS.flatMap { c -> c.metrics.map { it.key } }.filter { it in keys }
        val kpi = KPIS.map { "k_${it.id}" }.filter { it in keys }
        val rev = FUNNEL.map { it.first }.filter { it in keys }
        return metric + kpi + rev + (keys - metric.toSet() - kpi.toSet() - rev.toSet()).sorted()
    }

    private fun daily(i: LifeInputs, today: LocalDate): XSheet {
        val s = XSheet("Günlük")
        val from = today.minusDays(365)
        val dates = (i.life.keys + i.bodyDays.keys + i.weights.map { it.date } + i.sessions.map { it.date })
            .filter { !it.isBefore(from) && !it.isAfter(today) }.toSortedSet().reversed()
        val keys = keyOrder(dates.flatMap { i.life[it]?.keys.orEmpty() }.toSet())
        val extra = listOf("Disiplin %", "Adım", "Derin odak (dk)", "Kilo")
        s.set(0, 0, "Tarih", XStyle.HEAD)
        extra.forEachIndexed { c, t -> s.set(0, 1 + c, t, XStyle.HEAD) }
        keys.forEachIndexed { c, k -> s.set(0, 1 + extra.size + c, LifeBackup.label(k), XStyle.HEAD) }
        s.width(0, 12.0); (1 until 1 + extra.size + keys.size).forEach { s.width(it, 13.0) }
        s.freezeRow = 1; s.freezeCol = 1
        dates.forEachIndexed { idx, d ->
            val r = idx + 1
            s.set(r, 0, d, XStyle.DATE)
            s.set(r, 1, dayScore(d, i.habits, i.logs, i.stds, i.sidx).pct?.let { it * 100.0 }, XStyle.PCT)
            s.set(r, 2, dayValue("steps", d, i), XStyle.INT)
            s.set(r, 3, dayValue("deep", d, i), XStyle.INT)
            s.set(r, 4, i.weights.filter { it.date == d }.maxByOrNull { it.date }?.kg, XStyle.DEC)
            val m = i.life[d].orEmpty()
            keys.forEachIndexed { c, k -> s.set(r, 1 + extra.size + c, m[k]) }
        }
        return s
    }

    private fun monthly(i: LifeInputs): XSheet {
        val s = XSheet("Aylık")
        val ms = i.months.keys.sorted().reversed()
        val keys = keyOrder(ms.flatMap { i.months[it]?.keys.orEmpty() }.toSet())
        s.set(0, 0, "Ay", XStyle.HEAD)
        keys.forEachIndexed { c, k -> s.set(0, 1 + c, LifeBackup.label(k), XStyle.HEAD) }
        s.width(0, 10.0); keys.indices.forEach { s.width(1 + it, 15.0) }
        s.freezeRow = 1; s.freezeCol = 1
        ms.forEachIndexed { idx, ym ->
            s.set(idx + 1, 0, ym)
            val m = i.months[ym].orEmpty()
            keys.forEachIndexed { c, k ->
                val st = if (k in setOf("income", "saved", "essential", "lifestyle", "growth_spend", "give_amt")) XStyle.TL else XStyle.NONE
                s.set(idx + 1, 1 + c, m[k], st)
            }
        }
        return s
    }

    private fun goals(i: LifeInputs): XSheet {
        val s = XSheet("Hedefler")
        val ms = i.goals.flatMap { it.progress.keys }.toSortedSet().toList()
        listOf("Alan", "Grup", "Hedef", "Hedef değer", "Birim").forEachIndexed { c, t -> s.set(0, c, t, XStyle.HEAD) }
        ms.forEachIndexed { c, ym -> s.set(0, 5 + c, ym, XStyle.HEAD) }
        s.set(0, 5 + ms.size, "Son durum %", XStyle.HEAD)
        s.width(0, 18.0); s.width(1, 14.0); s.width(2, 34.0); s.width(3, 12.0); s.width(4, 8.0)
        s.freezeRow = 1
        i.goals.sortedWith(compareBy({ it.cat }, { it.group })).forEachIndexed { idx, g ->
            val r = idx + 1
            s.set(r, 0, runCatching { lifeCat(g.cat).title }.getOrDefault(g.cat))
            s.set(r, 1, runCatching { lifeCat(g.cat).goalGroups.firstOrNull { it.first == g.group }?.second }.getOrNull() ?: g.group)
            s.set(r, 2, g.title); s.set(r, 3, g.target); s.set(r, 4, g.unit)
            ms.forEachIndexed { c, ym -> s.set(r, 5 + c, g.progress[ym]) }
            if (ms.isNotEmpty()) {
                val last = "${ref(r, 5)}:${ref(r, 4 + ms.size)}"
                val cached = g.progress.toSortedMap().values.lastOrNull()?.let { if (g.target > 0) it / g.target * 100 else null }
                s.set(r, 5 + ms.size, F("IFERROR(LOOKUP(2,1/ISNUMBER($last),$last)/${ref(r, 3)}*100,\"\")", cached), XStyle.PCT)
            }
        }
        if (i.goals.isEmpty()) s.set(1, 0, "Henüz hedef yok. Yaşam karnesi → Ay sonu girişi → Hedef ekle.", XStyle.MUTED)
        return s
    }
}
