package com.omeronur.gelisio

import com.omeronur.gelisio.data.*
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class KpiTest {
    @Test fun kpis() {
        assertEquals(44, KPIS.size)
        assertEquals(10, KPIS.map { it.cat }.distinct().size)
        assertEquals(100.0, MONEY_SPLIT.sumOf { it.third }, 1e-9)
        val ym = YearMonth.of(2026, 11)
        val today = LocalDate.of(2026, 12, 28)
        val life = (1..30).associate { d -> LocalDate.of(2026, 11, d) to buildMap {
            if (d <= 24) put("k_manifesto", 1.0)
            put("k_r_is", if (d % 2 == 0) 8.0 else 6.0)
            put("sleep_h", if (d <= 15) 7.5 else 6.0)
        } }
        val i = LifeInputs(life, mapOf("2026-11" to mapOf("income" to 50000.0, "saved" to 6000.0, "lifestyle" to 10000.0, "k_s_seyahat" to 1.0)),
            listOf(LifeGoal("g", "career", "client", "Yeni müşteri", "adet", 4.0, progress = mapOf("2026-11" to 3.0))),
            emptyMap(), emptySet(), emptyMap(), emptyList(), emptyList(), emptyMap(), emptyList(), emptyMap(), emptyList(), emptyMap(),
            emptyList(), emptyList(), LANGS, { k -> LANGS.first { it.key == k }.defaults }, 8000,
            weights = listOf(WeightEntry(LocalDate.of(2026, 11, 20), 78.0)), startKg = 82.0, targetKg = 68.0,
            focus = mapOf("2026-11" to listOf("manifesto", "uyku", "m_saving")))
        val r = kpiReport(ym, today, i).flatMap { it.items }.associateBy { it.def.id }
        assertEquals(88, r["manifesto"]!!.pct) // 24/30=%80, hedef %90 → 88.9
        assertEquals(62, r["uyku"]!!.pct)      // 15/30=%50 / %80
        assertEquals(87, r["r_is"]!!.pct)      // ort 7 / 8
        assertEquals(100, r["m_saving"]!!.pct) // %12 ≥ %10
        assertEquals(75, r["m_lifestyle"]!!.pct) // %20 > tavan %15 → 15/20
        assertEquals(100, r["s_seyahat"]!!.pct)
        assertEquals(75, r["i_musteri"]!!.pct)
        assertEquals(28, r["h_olculer"]!!.pct) // 4/14
        assertNull(r["i_fin"]!!.pct)
        val c = monthClosing(ym, today, i)
        assertEquals(3, c.focus.size)
        println(kpiMarkdown(ym, kpiReport(ym, today, i), i.focus["2026-11"].orEmpty()).lines().take(12).joinToString("\n"))
    }
}
