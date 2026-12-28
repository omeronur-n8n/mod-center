package com.omeronur.gelisio

import com.omeronur.gelisio.data.*
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class Kpi21Test {
    @Test fun goalsAndValueAdd() {
        val ym = YearMonth.of(2026, 12)
        val i = LifeInputs(emptyMap(), mapOf("2026-12" to mapOf("give_amt" to 1500.0, "income" to 60000.0)),
            listOf(
                LifeGoal("a", "spirit", "religion", "Tefsir dersi", "%", 100.0, progress = mapOf("2026-12" to 40.0)),
                LifeGoal("b", "assets", "asset", "Araç", "₺", 500000.0, progress = mapOf("2026-12" to 100000.0)),
                LifeGoal("c", "assets", "passive", "Kira geliri", "₺", 10000.0, progress = mapOf("2026-12" to 6000.0)),
            ),
            emptyMap(), emptySet(), emptyMap(), emptyList(), emptyList(), emptyMap(), emptyList(), emptyMap(), emptyList(), emptyMap(),
            emptyList(), emptyList(), LANGS, { k -> LANGS.first { it.key == k }.defaults }, 8000,
            valueAdd = mapOf("area" to "Mentorluk", "amount" to 3000.0, "hours" to 6.0))
        val r = kpiReport(ym, LocalDate.of(2026, 12, 28), i).flatMap { it.items }.associateBy { it.def.id }
        assertEquals(44, KPIS.size)
        assertEquals(40, r["r_dini"]!!.pct)
        assertEquals(40, r["v_assets"]!!.pct) // (20 + 60) / 2
        assertEquals(50, r["d_para"]!!.pct)   // 1500 / 3000
        assertEquals("6 saat/ay", r["d_zaman"]!!.target)
        assertEquals(50, r["m_give"]!!.pct)   // 1500/60000 = %2,5, hedef %5
    }
}
