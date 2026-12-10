package com.omeronur.gelisio.data

import android.text.Html
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/** Nefis Yemek Tarifleri'nden tarif araması. Yalnızca başlık + bağlantı çekilir; tarifin kendisi sitede açılır. */
data class RecipeHit(val title: String, val link: String)

object Recipes {
    const val SITE = "https://www.nefisyemektarifleri.com"
    const val NAME = "Nefis Yemek Tarifleri"

    fun searchUrl(q: String) = "$SITE/?s=" + URLEncoder.encode(q.trim(), "UTF-8")

    /** Öğün adından arama sorgusu: "Tavuk haşlama + pilav" → "tavuk haşlama". */
    fun queryFor(meal: Meal): String {
        val n = meal.name.replace(Regex("\\(.*?\\)"), "").split("+").first().trim()
        if (!GENERIC.containsMatchIn(n.lowercase())) return n
        val item = meal.items.firstOrNull { !it.contains("ayran", true) } ?: return n
        return item.replace(Regex("\\(.*?\\)"), "").split("+", ":", "/").first().replace(UNIT, "").trim()
    }
    private val GENERIC = Regex("çanta|kutu|tabağı|kahvaltılık|dışarıda|seans|günü|aile|akşam ")
    private val UNIT = Regex("^[\\d.,/½ ]+\\s*(g|gr|ml|adet|dilim|yemek kaşığı|tatlı kaşığı|su bardağı|bardak|kase|kepçe|tabak|avuç|kutu)?\\s*", RegexOption.IGNORE_CASE)

    private val cache = mutableMapOf<String, List<RecipeHit>>()

    /** Sitenin WordPress arama servisi (wp-json). Başarısızsa hata döner; arayüz sitede açmayı önerir. */
    suspend fun search(q: String): Result<List<RecipeHit>> = withContext(Dispatchers.IO) {
        val key = q.trim().lowercase()
        cache[key]?.let { return@withContext Result.success(it) }
        runCatching {
            val url = URL("$SITE/wp-json/wp/v2/posts?per_page=10&_fields=title,link&search=" + URLEncoder.encode(q.trim(), "UTF-8"))
            val c = (url.openConnection() as HttpURLConnection).apply {
                connectTimeout = 8000; readTimeout = 10000
                setRequestProperty("Accept", "application/json")
                setRequestProperty("User-Agent", "Gelisio/1.3 (Android)")
            }
            try {
                if (c.responseCode !in 200..299) error("HTTP ${c.responseCode}")
                val arr = JSONArray(c.inputStream.bufferedReader().use { it.readText() })
                (0 until arr.length()).map { i ->
                    val o = arr.getJSONObject(i)
                    val t = o.optJSONObject("title")?.optString("rendered").orEmpty()
                    RecipeHit(Html.fromHtml(t, Html.FROM_HTML_MODE_LEGACY).toString().trim(), o.optString("link"))
                }.filter { it.title.isNotBlank() && it.link.startsWith(SITE) }.also { cache[key] = it }
            } finally { c.disconnect() }
        }
    }
}
