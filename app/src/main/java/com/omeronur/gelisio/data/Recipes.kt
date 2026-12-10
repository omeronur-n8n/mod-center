package com.omeronur.gelisio.data

import android.text.Html
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/** Nefis Yemek Tarifleri'nden tarif araması. Yalnızca başlık + bağlantı çekilir; tarifin kendisi sitede açılır. */
data class RecipeHit(val title: String, val link: String, val info: String = "")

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
    private val CARD = Regex("<h3[^>]*>(.*?)</h3>", RegexOption.DOT_MATCHES_ALL)
    private val HREF = Regex("href=\"(https://www\\.nefisyemektarifleri\\.com/[^\"#?]+)\"")
    private val INFO = Regex("(\\d+-\\d+ kişilik[^<]{0,60})")
    private val SKIP = Regex("/(u|kategori|ara|videolar|liste|blog|page)/")

    /** Sitenin arama sayfasını okur; tarif kartlarındaki başlık + bağlantıyı çıkarır (wp-json sitede kapalı). */
    suspend fun search(q: String): Result<List<RecipeHit>> = withContext(Dispatchers.IO) {
        val key = q.trim().lowercase()
        cache[key]?.let { return@withContext Result.success(it) }
        runCatching {
            val c = (URL(searchUrl(q)).openConnection() as HttpURLConnection).apply {
                connectTimeout = 8000; readTimeout = 12000
                setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/130.0 Mobile Safari/537.36")
                setRequestProperty("Accept-Language", "tr-TR,tr;q=0.9")
            }
            try {
                if (c.responseCode !in 200..299) error("HTTP ${c.responseCode}")
                val html = c.inputStream.bufferedReader().use { it.readText() }
                CARD.findAll(html).mapNotNull { m ->
                    val link = HREF.find(m.groupValues[1])?.groupValues?.get(1) ?: return@mapNotNull null
                    if (SKIP.containsMatchIn(link.removePrefix(SITE))) return@mapNotNull null
                    val title = Html.fromHtml(m.groupValues[1], Html.FROM_HTML_MODE_LEGACY).toString().replace(Regex("\\s+"), " ").trim()
                    val info = INFO.find(html.substring(m.range.last, minOf(html.length, m.range.last + 600)))?.groupValues?.get(1)?.trim().orEmpty()
                    RecipeHit(title, link, info).takeIf { title.isNotBlank() }
                }.distinctBy { it.link }.toList().also { cache[key] = it }
            } finally { c.disconnect() }
        }
    }
}
