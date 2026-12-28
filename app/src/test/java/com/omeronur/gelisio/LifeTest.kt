package com.omeronur.gelisio

import com.omeronur.gelisio.data.*
import org.junit.Assert.*
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class LifeTest {
    private fun inputs(life: Map<LocalDate, Map<String, Double>>, months: Map<String, Map<String, Double>> = emptyMap(), goals: List<LifeGoal> = emptyList(),
                       lang: List<LangLog> = emptyList(), targets: Map<String, Double> = emptyMap()) = LifeInputs(
        life, months, goals, targets, emptySet(), emptyMap(), emptyList(), emptyList(), emptyMap(), emptyList(), emptyMap(), emptyList(), emptyMap(),
        lang, emptyList(), LANGS, { k -> LANGS.first { it.key == k }.defaults }, 8000,
    )

    @Test fun report() {
        val ym = YearMonth.of(2026, 11)
        val today = LocalDate.of(2026, 12, 28)
        val life = (1..30).associate { d ->
            LocalDate.of(2026, 11, d) to mapOf(
                "sleep_h" to if (d % 2 == 0) 7.0 else 8.0,
                "bed_t" to if (d % 2 == 0) 23.0 * 60 + 30 else 10.0, // 23:30 ve 00:10 → gece yarısı aşımı
                "screen_off" to if (d <= 24) 1.0 else 0.0,
                "sugar" to if (d % 3 == 0) 3.0 else 0.0,
                "clean" to 2.0, "meals" to 3.0,
                "sick" to if (d == 5) 1.0 else 0.0,
                "energy" to 4.0,
            )
        }
        val r = monthReport(ym, today, inputs(life,
            months = mapOf("2026-11" to mapOf("income" to 50000.0, "saved" to 5000.0, "essential" to 20000.0)),
            goals = listOf(LifeGoal("g", "career", "fin", "Ciro", "₺", 100000.0, progress = mapOf("2026-10" to 30000.0, "2026-11" to 60000.0))),
            lang = listOf(LangLog("1", "ru", LocalDate.of(2026, 11, 3), 30, kind = "Dinleme"), LangLog("2", "ru", LocalDate.of(2026, 11, 4), 60, kind = "Konuşma")),
            targets = mapOf("essential" to 25000.0),
        ))
        println(r.markdown())
        val sleep = r.cats.first { it.cat.key == "sleep" }
        val bed = sleep.rows.first { it.key == "bed_t" }
        assertTrue(bed.result, bed.result.startsWith("±20 dk")) // 23:30 vs 00:10 → ±20 dk
        assertEquals(1.0, sleep.rows.first { it.key == "screen_off" }.score!!, 1e-9) // %80 = hedef
        val money = r.cats.first { it.cat.key == "money" }
        assertEquals("%10", money.rows.first { it.key == "save_rate" }.result)
        assertEquals(1.0, money.rows.first { it.key == "essential" }.score!!, 1e-9)
        val career = r.cats.first { it.cat.key == "career" }
        assertEquals(0.6, career.rows.single().score!!, 1e-9)
        assertEquals(1, career.rows.single().trend)
        val food = r.cats.first { it.cat.key == "food" }
        assertTrue(food.rows.any { it.key == "clean_ratio" && it.result.contains("66,7") })
        assertNull(food.rows.first { it.key == "protein" }.score) // hedef yok
        val lang = r.cats.first { it.cat.key == "lang" }
        assertTrue(lang.rows.any { it.label.contains("beceri") && it.result.contains("Konuşma 60") })
        assertNotNull(r.score)
    }
}
