package com.omeronur.gelisio.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import java.time.LocalDate

/*
 * İçerik kataloğu: öğün seçenekleri, yormayan hareketler, kombin önerileri.
 * İnternetten (GitHub'daki content/catalog.json) çekilir, cihazda önbelleklenir;
 * bağlantı yoksa önbellek, o da yoksa APK'daki kopya kullanılır.
 */

data class Meal(val id: String, val name: String, val items: List<String>, val kcal: Int, val protein: Int, val salt: String, val tags: List<String>, val url: String = "")
data class Move(val id: String, val name: String, val area: String, val dose: String, val how: List<String>, val easier: String, val harder: String, val session: Boolean)
data class Routine(val id: String, val name: String, val whenText: String, val moves: List<String>)
data class OutfitIdea(val id: String, val name: String, val season: String, val top: String, val bottom: String, val shoes: String, val outer: String, val why: String, val buy: List<String>, val source: String)

data class CatalogData(
    val version: Int = 0,
    val updated: String = "",
    val notes: Map<String, String> = emptyMap(),
    val meals: Map<String, List<Meal>> = emptyMap(),
    val moves: List<Move> = emptyList(),
    val routines: List<Routine> = emptyList(),
    val outfits: List<OutfitIdea> = emptyList(),
    val origin: String = "",
)

val MEAL_SLOTS = listOf("breakfast" to "Kahvaltı", "lunch" to "Öğle", "snack" to "Ara öğün", "dinner" to "Akşam")

object Catalog {
    const val URL_REMOTE = "https://raw.githubusercontent.com/omeronur-n8n/mod-center/main/content/catalog.json"
    val data = MutableStateFlow(CatalogData())
    private var started = false

    fun load(ctx: Context) {
        if (started) return
        started = true
        val cache = File(ctx.filesDir, "catalog.json")
        val local = runCatching { parse(cache.readText(), "önbellek") }.getOrNull()
            ?: runCatching { parse(ctx.assets.open("catalog.json").bufferedReader().readText(), "uygulama") }.getOrNull()
        if (local != null) data.value = local
        Thread {
            runCatching {
                val c = URL(URL_REMOTE).openConnection() as HttpURLConnection
                c.connectTimeout = 8000
                c.readTimeout = 8000
                c.useCaches = false
                if (c.responseCode == 200) {
                    val text = c.inputStream.bufferedReader().readText()
                    val remote = parse(text, "internet")
                    if (remote.version >= (data.value.version)) {
                        cache.writeText(text)
                        data.value = remote
                    }
                }
                c.disconnect()
            }
        }.start()
    }

    private fun JSONArray?.strings(): List<String> = if (this == null) emptyList() else (0 until length()).map { getString(it) }

    fun parse(text: String, origin: String): CatalogData {
        val o = JSONObject(text)
        val notes = o.optJSONObject("notes")?.let { n -> n.keys().asSequence().associateWith { n.getString(it) } }.orEmpty()
        val mealsObj = o.optJSONObject("meals")
        val meals = MEAL_SLOTS.associate { (slot, _) ->
            val a = mealsObj?.optJSONArray(slot) ?: JSONArray()
            slot to (0 until a.length()).map { i ->
                val m = a.getJSONObject(i)
                Meal(m.getString("id"), m.getString("name"), m.optJSONArray("items").strings(), m.optInt("kcal"), m.optInt("protein"), m.optString("salt"), m.optJSONArray("tags").strings(), m.optString("url"))
            }
        }
        val mv = o.optJSONArray("moves") ?: JSONArray()
        val moves = (0 until mv.length()).map { i ->
            val m = mv.getJSONObject(i)
            Move(m.getString("id"), m.getString("name"), m.optString("area"), m.optString("dose"), m.optJSONArray("how").strings(), m.optString("easier"), m.optString("harder"), m.optBoolean("session"))
        }
        val rt = o.optJSONArray("routines") ?: JSONArray()
        val routines = (0 until rt.length()).map { i ->
            val r = rt.getJSONObject(i)
            Routine(r.getString("id"), r.getString("name"), r.optString("when"), r.optJSONArray("moves").strings())
        }
        val of = o.optJSONArray("outfits") ?: JSONArray()
        val outfits = (0 until of.length()).map { i ->
            val x = of.getJSONObject(i)
            OutfitIdea(x.getString("id"), x.getString("name"), x.optString("season", "winter"), x.optString("top"), x.optString("bottom"), x.optString("shoes"), x.optString("outer"), x.optString("why"), x.optJSONArray("buy").strings(), x.optString("source"))
        }
        return CatalogData(o.optInt("version"), o.optString("updated"), notes, meals, moves, routines, outfits, origin)
    }
}

const val PROTEIN_TARGET = 130
val proteinTarget: Int get() = HealthPlans.active()?.protein ?: PROTEIN_TARGET
private val MIN_PROTEIN = mapOf("breakfast" to 30, "lunch" to 35, "snack" to 12, "dinner" to 35)

/**
 * Günün 4 öğünü. Kullanıcının değiştirdiği öğün olduğu gibi kalır; diğerleri güne göre döner.
 * Seans günü kahvaltı ve ara öğünde taşınabilir ("seans") seçenekler öne alınır.
 * Toplam protein hedefin altında kalırsa en çok kazandıran öğün yükseltilir (kullanıcının seçtiğine dokunulmaz).
 */
fun dayPlan(date: LocalDate, cat: CatalogData, day: BodyDay?, sessionDay: Boolean): Map<String, Meal> {
    // Aylık sağlık planı varsa öğünler onun vardiyalarından gelir: tüm gün aynı vardiya, günler sırayla döner
    HealthPlans.active(date)?.let { hp ->
        val v = hp.vardiyaOf(date) - 1
        return linkedMapOf<String, Meal>().apply {
            MEAL_SLOTS.forEach { (slot, _) ->
                val opts = hp.options(slot)
                if (opts.isEmpty()) return@forEach
                this[slot] = day?.meals?.get(slot)?.let { id -> opts.firstOrNull { it.id == id } } ?: opts[v % opts.size]
            }
        }
    }
    val plan = linkedMapOf<String, Meal>()
    val fixed = mutableSetOf<String>()
    MEAL_SLOTS.forEachIndexed { offset, (slot, _) ->
        val list = cat.meals[slot].orEmpty()
        if (list.isEmpty()) return@forEachIndexed
        val picked = day?.meals?.get(slot)?.let { id -> list.firstOrNull { it.id == id } }
        if (picked != null) {
            plan[slot] = picked
            fixed += slot
            return@forEachIndexed
        }
        var pool = list.filter { it.protein >= (MIN_PROTEIN[slot] ?: 0) }.ifEmpty { list }
        if (sessionDay && (slot == "breakfast" || slot == "snack")) pool = pool.filter { "seans" in it.tags }.ifEmpty { pool }
        plan[slot] = pool[((date.toEpochDay() + offset * 3) % pool.size).toInt()]
    }
    var guard = 0
    while (plan.values.sumOf { it.protein } < PROTEIN_TARGET && guard++ < 4) {
        val best = plan.keys.filter { it !in fixed }.mapNotNull { slot ->
            var opts = cat.meals[slot].orEmpty()
            if (sessionDay && (slot == "breakfast" || slot == "snack")) opts = opts.filter { "seans" in it.tags }.ifEmpty { opts }
            val top = opts.maxByOrNull { it.protein } ?: return@mapNotNull null
            Triple(slot, top, top.protein - plan.getValue(slot).protein)
        }.filter { it.third > 0 }.maxByOrNull { it.third } ?: break
        plan[best.first] = best.second
        fixed += best.first
    }
    return plan
}

fun mealFor(slot: String, date: LocalDate, cat: CatalogData, day: BodyDay?, sessionDay: Boolean): Meal? =
    dayPlan(date, cat, day, sessionDay)[slot]

/** Bir sonraki seçenek (Değiştir düğmesi). */
fun nextMeal(slot: String, current: Meal?, cat: CatalogData, date: LocalDate = LocalDate.now()): Meal? {
    val list = HealthPlans.active(date)?.options(slot) ?: cat.meals[slot].orEmpty()
    if (list.isEmpty()) return null
    val i = list.indexOfFirst { it.id == current?.id }
    return list[(i + 1).mod(list.size)]
}

fun routineFor(sessionDay: Boolean, cat: CatalogData): Routine? =
    if (sessionDay) cat.routines.firstOrNull { it.id == "r_session" } else cat.routines.firstOrNull { it.id == "r_light" } ?: cat.routines.firstOrNull()
