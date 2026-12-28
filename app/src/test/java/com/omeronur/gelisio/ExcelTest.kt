package com.omeronur.gelisio

import com.omeronur.gelisio.data.*
import org.junit.Assert.*
import org.junit.Test
import java.io.File
import java.time.LocalDate
import java.time.YearMonth
import java.util.zip.ZipFile
import kotlin.math.sin

class ExcelTest {
    private val today = LocalDate.of(2026, 12, 28)

    private fun sample(): LifeInputs {
        val life = (0L until 300L).associate { back ->
            val d = today.minusDays(back)
            val w = sin(back / 9.0)
            d to buildMap {
                put("sleep_h", 7.0 + w)
                put("social", 60.0 - back % 40)
                put("energy", 3.5 + w)
                put("emotional", 3.8 + w / 2)
                put("mental", 3.6 - w / 3)
                put("k_h_spor", if (back % 3 == 0L) 1.0 else 0.0)
                if (back % 2 == 0L) put("rev_contact", 6.0)
                if (back % 5 == 0L) put("rev_meeting", 2.0)
                if (back % 9 == 0L) put("rev_offer", 1.0)
                if (back % 40 == 0L) put("rev_close", 1.0)
            }
        }
        val months = lastMonths(12, today).mapIndexed { k, ym ->
            ym.toString() to mapOf("income" to 40000.0 + k * 3000, "saved" to 4000.0 + k * 700, "essential" to 22000.0, "lifestyle" to 7000.0 - k * 200, "give_amt" to 1000.0)
        }.toMap()
        val weights = (0L until 300L step 7).map { WeightEntry(today.minusDays(it), 75.0 + it / 40.0) }
        val langs = (0L until 200L step 2).map { LangLog(lang = "ru", date = today.minusDays(it), minutes = 20) }
        return LifeInputs(life, months, listOf(LifeGoal("g", "assets", "passive", "Kira geliri", "₺", 10000.0, progress = mapOf("2026-11" to 3000.0, "2026-12" to 6000.0))),
            emptyMap(), emptySet(), emptyMap(), emptyList(), emptyList(), emptyMap(), emptyList(), emptyMap(), emptyList(), emptyMap(),
            langs, emptyList(), LANGS, { k -> LANGS.first { it.key == k }.defaults }, 8000, weights = weights, startKg = 82.0, targetKg = 70.0)
    }

    @Test fun chartsBuild() {
        val i = sample()
        ChartRange.entries.forEach { r ->
            val specs = Charts.build(r, today, i)
            assertTrue(specs.first { it.id == "sleep" }.hasData)
            assertEquals(chartBuckets(r, today).size, specs.first { it.id == "sleep" }.labels.size)
        }
        val m = Charts.money(lastMonths(12, today), i)
        assertEquals(29000.0, m[2].values.first()!!, 0.0)
        val s = summarize(listOf(1.0, 2.0, null, 4.0))
        assertEquals(4.0, s.last!!, 0.0)
        assertEquals(2.5, s.trend!!, 0.0) // (4) - (1.5)
    }

    @Test fun excelWrites() {
        val f = File(System.getProperty("java.io.tmpdir"), "gelisio-test.xlsx")
        f.outputStream().use { ExcelExport.write(it, sample(), today) }
        ZipFile(f).use { z ->
            val names = z.entries().toList().map { it.name }
            assertTrue("xl/charts/chart6.xml" in names)
            assertEquals(5, names.count { it.startsWith("xl/worksheets/sheet") })
        }
        assertTrue(f.length() > 5000)
    }

    @Test fun colNames() {
        assertEquals("A", colName(0)); assertEquals("Z", colName(25)); assertEquals("AA", colName(26)); assertEquals("AB", colName(27))
        assertEquals("'Pano'!\$B\$4:\$M\$4", absRef("Pano", 3, 1, 3, 12))
    }
}
