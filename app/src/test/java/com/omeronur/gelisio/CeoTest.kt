package com.omeronur.gelisio

import com.omeronur.gelisio.data.*
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate

class CeoTest {
    private fun inputs(life: Map<LocalDate, Map<String, Double>>) = LifeInputs(
        life, emptyMap(), emptyList(), emptyMap(), emptySet(), emptyMap(), emptyList(), emptyList(), emptyMap(), emptyList(), emptyMap(), emptyList(), emptyMap(),
        emptyList(), emptyList(), LANGS, { k -> LANGS.first { it.key == k }.defaults }, 8000,
    )

    @Test fun revenue() {
        val p = RevenuePlan(goal = 100000.0, avgDeal = 25000.0, cm = 20.0, mo = 50.0, oc = 25.0, workDays = 20)
        assertEquals(4.0, p.closes, 0.0)
        assertEquals(16.0, p.offers, 0.0)
        assertEquals(32.0, p.meetings, 0.0)
        assertEquals(160.0, p.contacts, 0.0)
        assertEquals(8.0, p.perDay(p.contacts), 0.0)
        assertEquals(31000.0, Ceo.projection(10000.0, LocalDate.of(2026, 12, 10)), 1e-6)
    }

    @Test fun dayMode() {
        assertEquals(Ceo.DayMode.RECOVERY, Ceo.dayMode(listOf(0.9f, 0.3f, 0.2f), null))
        assertEquals(Ceo.DayMode.LIGHT, Ceo.dayMode(listOf(0.9f, 0.8f), 3.0))
        assertEquals(Ceo.DayMode.PUSH, Ceo.dayMode(List(7) { 1f }, 8.0))
        assertEquals(Ceo.DayMode.NORMAL, Ceo.dayMode(listOf(0.7f, 0.4f), 7.0))
    }

    @Test fun weekCount() {
        val mon = LocalDate.of(2026, 12, 21)
        val dates = (0..6).map { mon.plusDays(it.toLong()) }
        val k = kpi("manifesto")
        // Elle: Pzt evet, Sal hayır. Hedef 4 gün → Çar, Per, Cum evet olmalı.
        var life = mapOf(dates[0] to mapOf("k_manifesto" to 1.0), dates[1] to mapOf("k_manifesto" to 0.0))
        val add = Ceo.applyWeekCount(k, 4, dates, inputs(life))
        assertEquals(setOf(dates[2], dates[3], dates[4]), add.filterValues { it == 1.0 }.keys)
        life = life + add.mapValues { mapOf("k_manifesto" to it.value) }
        assertEquals(4, Ceo.weekYes(k, dates, inputs(life)))
        // 2'ye indir: en yeniden başlayarak kapat
        val cut = Ceo.applyWeekCount(k, 2, dates, inputs(life))
        life = life.mapValues { (d, m) -> cut[d]?.let { m + ("k_manifesto" to it) } ?: m }
        assertEquals(2, Ceo.weekYes(k, dates, inputs(life)))
    }

    @Test fun sharedValues() {
        val d = LocalDate.of(2026, 12, 20)
        val i = inputs(mapOf(d to mapOf("k_h_enerji" to 8.0, "k_r_dini" to 1.0)))
        assertEquals(4.0, dayValue("energy", d, i)!!, 0.0)
        assertEquals(1.0, dayValue("worship", d, i)!!, 0.0)
        assertEquals(8.0, kpiDay(kpi("h_enerji"), d, i)!!, 0.0)
    }

    @Test fun question() {
        val d = LocalDate.of(2026, 12, 20)
        val q = Ceo.questionOfDay(d, inputs(emptyMap()))
        assertNotNull(q)
        assertTrue(q!!.type == KType.TICK || q.type == KType.SCORE)
    }
}
