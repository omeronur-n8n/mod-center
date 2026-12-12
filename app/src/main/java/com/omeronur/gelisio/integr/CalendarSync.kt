package com.omeronur.gelisio.integr

import android.Manifest
import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.content.pm.PackageManager
import android.provider.CalendarContract
import com.omeronur.gelisio.data.DeepBlock
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

/**
 * Telefonun takvimi (Google Takvim hesabı dahil, CalendarContract ile):
 *  - derin blokları seçilen takvime yazar (Gelisio etiketiyle; yeniden yazarken eskileri siler),
 *  - haftanın toplantılarını okur.
 */
object CalendarSync {
    private const val TAG = "[gelisio]"
    data class Cal(val id: Long, val name: String, val account: String)
    data class Event(val title: String, val start: Long, val end: Long, val allDay: Boolean)

    fun granted(ctx: Context) =
        ctx.checkSelfPermission(Manifest.permission.READ_CALENDAR) == PackageManager.PERMISSION_GRANTED &&
            ctx.checkSelfPermission(Manifest.permission.WRITE_CALENDAR) == PackageManager.PERMISSION_GRANTED

    val permissions = arrayOf(Manifest.permission.READ_CALENDAR, Manifest.permission.WRITE_CALENDAR)

    private fun sp(ctx: Context) = ctx.getSharedPreferences("gelisio_calendar", Context.MODE_PRIVATE)
    fun chosen(ctx: Context): Long = sp(ctx).getLong("cal", -1)
    fun choose(ctx: Context, id: Long) = sp(ctx).edit().putLong("cal", id).apply()

    fun calendars(ctx: Context): List<Cal> {
        if (!granted(ctx)) return emptyList()
        val out = mutableListOf<Cal>()
        ctx.contentResolver.query(
            CalendarContract.Calendars.CONTENT_URI,
            arrayOf(CalendarContract.Calendars._ID, CalendarContract.Calendars.CALENDAR_DISPLAY_NAME, CalendarContract.Calendars.ACCOUNT_NAME, CalendarContract.Calendars.CALENDAR_ACCESS_LEVEL),
            null, null, null,
        )?.use { c ->
            while (c.moveToNext()) {
                if (c.getInt(3) >= CalendarContract.Calendars.CAL_ACCESS_CONTRIBUTOR) out += Cal(c.getLong(0), c.getString(1) ?: "Takvim", c.getString(2) ?: "")
            }
        }
        return out
    }

    /** [from]–[to] arası etkinlikler (Gelisio'nun yazdıkları hariç). */
    fun events(ctx: Context, from: LocalDate, to: LocalDate): List<Event> {
        if (!granted(ctx)) return emptyList()
        val z = ZoneId.systemDefault()
        val b = CalendarContract.Instances.CONTENT_URI.buildUpon()
        ContentUris.appendId(b, from.atStartOfDay(z).toInstant().toEpochMilli())
        ContentUris.appendId(b, to.plusDays(1).atStartOfDay(z).toInstant().toEpochMilli())
        val out = mutableListOf<Event>()
        ctx.contentResolver.query(
            b.build(),
            arrayOf(CalendarContract.Instances.TITLE, CalendarContract.Instances.BEGIN, CalendarContract.Instances.END, CalendarContract.Instances.ALL_DAY, CalendarContract.Instances.DESCRIPTION),
            null, null, CalendarContract.Instances.BEGIN,
        )?.use { c ->
            while (c.moveToNext()) {
                if (c.getString(4)?.contains(TAG) == true) continue
                out += Event(c.getString(0) ?: "(başlıksız)", c.getLong(1), c.getLong(2), c.getInt(3) == 1)
            }
        }
        return out
    }

    /** Önümüzdeki 7 günün derin bloklarını takvime yazar; önceki Gelisio blokları silinir. Yazılan sayıyı döndürür. */
    fun writeBlocks(ctx: Context, blocks: List<DeepBlock>, projectTitle: (String) -> String?): Int {
        val cal = chosen(ctx).takeIf { it > 0 } ?: return 0
        val z = ZoneId.systemDefault()
        val today = LocalDate.now()
        val from = today.atStartOfDay(z).toInstant().toEpochMilli()
        val to = today.plusDays(8).atStartOfDay(z).toInstant().toEpochMilli()
        ctx.contentResolver.delete(
            CalendarContract.Events.CONTENT_URI,
            "${CalendarContract.Events.DESCRIPTION} LIKE ? AND ${CalendarContract.Events.DTSTART} >= ? AND ${CalendarContract.Events.DTSTART} < ?",
            arrayOf("%$TAG%", from.toString(), to.toString()),
        )
        var n = 0
        for (offset in 0..6) {
            val d = today.plusDays(offset.toLong())
            blocks.filter { it.day == d.dayOfWeek.value }.forEach { b ->
                val t = runCatching { LocalTime.parse(b.time) }.getOrNull() ?: return@forEach
                val start = d.atTime(t).atZone(z).toInstant().toEpochMilli()
                if (start < System.currentTimeMillis()) return@forEach
                val title = "Derin çalışma" + (projectTitle(b.projectId)?.let { " · $it" } ?: "")
                ctx.contentResolver.insert(CalendarContract.Events.CONTENT_URI, ContentValues().apply {
                    put(CalendarContract.Events.CALENDAR_ID, cal)
                    put(CalendarContract.Events.TITLE, title)
                    put(CalendarContract.Events.DESCRIPTION, "Gelisio derin blok $TAG")
                    put(CalendarContract.Events.DTSTART, start)
                    put(CalendarContract.Events.DTEND, start + b.minutes * 60_000L)
                    put(CalendarContract.Events.EVENT_TIMEZONE, z.id)
                    put(CalendarContract.Events.AVAILABILITY, CalendarContract.Events.AVAILABILITY_BUSY)
                })
                n++
            }
        }
        return n
    }
}
