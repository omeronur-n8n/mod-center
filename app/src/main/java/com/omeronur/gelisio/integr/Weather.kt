package com.omeronur.gelisio.integr

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.time.LocalDate

/** Hava durumu (Open-Meteo: ücretsiz, anahtar gerektirmez). Şehir ayarlardan seçilir. */
object Weather {
    data class City(val name: String, val lat: Double, val lon: Double)
    data class Day(val date: LocalDate, val min: Double, val max: Double, val rainPct: Int, val code: Int)

    private const val P = "gelisio_weather"

    fun city(ctx: Context): City? {
        val sp = ctx.getSharedPreferences(P, Context.MODE_PRIVATE)
        val name = sp.getString("name", null) ?: return null
        return City(name, sp.getFloat("lat", 0f).toDouble(), sp.getFloat("lon", 0f).toDouble())
    }

    fun setCity(ctx: Context, c: City) {
        ctx.getSharedPreferences(P, Context.MODE_PRIVATE).edit()
            .putString("name", c.name).putFloat("lat", c.lat.toFloat()).putFloat("lon", c.lon.toFloat())
            .remove("cache").apply()
    }

    private fun get(url: String): String {
        val c = URL(url).openConnection() as HttpURLConnection
        c.connectTimeout = 8000; c.readTimeout = 10000
        return try { c.inputStream.bufferedReader().use { it.readText() } } finally { c.disconnect() }
    }

    suspend fun search(q: String): List<City> = withContext(Dispatchers.IO) {
        runCatching {
            val o = JSONObject(get("https://geocoding-api.open-meteo.com/v1/search?count=5&language=tr&name=" + URLEncoder.encode(q.trim(), "UTF-8")))
            val a = o.optJSONArray("results") ?: return@runCatching emptyList()
            (0 until a.length()).map { i ->
                val r = a.getJSONObject(i)
                City(listOfNotNull(r.optString("name"), r.optString("admin1").takeIf { it.isNotBlank() }).joinToString(", "), r.getDouble("latitude"), r.getDouble("longitude"))
            }
        }.getOrDefault(emptyList())
    }

    /** 3 günlük tahmin; 2 saat önbelleklenir. */
    suspend fun forecast(ctx: Context): List<Day> = withContext(Dispatchers.IO) {
        val c = city(ctx) ?: return@withContext emptyList()
        val sp = ctx.getSharedPreferences(P, Context.MODE_PRIVATE)
        val cached = sp.getString("cache", null)
        val raw = if (cached != null && System.currentTimeMillis() - sp.getLong("at", 0) < 2 * 3600_000) cached else runCatching {
            get("https://api.open-meteo.com/v1/forecast?latitude=${c.lat}&longitude=${c.lon}&timezone=auto&forecast_days=3" +
                "&daily=temperature_2m_max,temperature_2m_min,precipitation_probability_max,weather_code")
                .also { sp.edit().putString("cache", it).putLong("at", System.currentTimeMillis()).apply() }
        }.getOrNull() ?: cached ?: return@withContext emptyList()
        runCatching {
            val d = JSONObject(raw).getJSONObject("daily")
            val t = d.getJSONArray("time")
            (0 until t.length()).map { i ->
                Day(LocalDate.parse(t.getString(i)), d.getJSONArray("temperature_2m_min").getDouble(i), d.getJSONArray("temperature_2m_max").getDouble(i),
                    d.getJSONArray("precipitation_probability_max").optInt(i, 0), d.getJSONArray("weather_code").optInt(i, 0))
            }
        }.getOrDefault(emptyList())
    }

    /** Hava → giyim notu ve mevsim önerisi (yaz/kış rotasyonu). */
    fun advice(d: Day): Pair<String, String> {
        val notes = mutableListOf<String>()
        when {
            d.max < 5 -> notes += "Çok soğuk: kalın mont, atkı, bot"
            d.max < 12 -> notes += "Soğuk: mont ya da kaban"
            d.max < 18 -> notes += "Serin: ceket ya da hırka"
            d.max >= 28 -> notes += "Sıcak: ince kumaş, açık renk"
        }
        if (d.rainPct >= 50 || d.code in 51..67 || d.code in 80..82) notes += "yağmur %${d.rainPct}: şemsiye, beyaz spor yerine bot"
        if (d.code in 71..77 || d.code in 85..86) notes += "kar: bot"
        val season = if (d.max >= 20) "summer" else "winter"
        return notes.joinToString(" · ").ifBlank { "Hava kombine uygun" } to season
    }

    fun icon(code: Int) = when (code) {
        0 -> "☀️"; 1, 2 -> "🌤️"; 3 -> "☁️"; 45, 48 -> "🌫️"
        in 51..67, in 80..82 -> "🌧️"; in 71..77, 85, 86 -> "❄️"; in 95..99 -> "⛈️"; else -> "🌥️"
    }
}
