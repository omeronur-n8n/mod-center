package com.omeronur.gelisio.integr

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/**
 * GitHub etkinliği: kullanıcının son push'ları (commit'ler). Herkese açık repolar için anahtar gerekmez;
 * özel repolar için ayarlardan kişisel erişim anahtarı (salt okunur) girilebilir.
 */
object GitHub {
    data class Commit(val repo: String, val sha: String, val message: String, val date: LocalDate)

    private fun sp(ctx: Context) = ctx.getSharedPreferences("gelisio_github", Context.MODE_PRIVATE)
    fun user(ctx: Context) = sp(ctx).getString("user", "omeronur-n8n")!!
    fun token(ctx: Context) = sp(ctx).getString("token", "")!!
    fun save(ctx: Context, user: String, token: String) = sp(ctx).edit().putString("user", user.trim()).putString("token", token.trim()).apply()

    suspend fun recent(ctx: Context, days: Int = 14): List<Commit> = withContext(Dispatchers.IO) {
        val u = user(ctx).ifBlank { return@withContext emptyList() }
        val tok = token(ctx)
        val path = if (tok.isNotBlank()) "users/$u/events" else "users/$u/events/public"
        val c = URL("https://api.github.com/$path?per_page=100").openConnection() as HttpURLConnection
        c.setRequestProperty("Accept", "application/vnd.github+json")
        c.setRequestProperty("User-Agent", "Gelisio")
        if (tok.isNotBlank()) c.setRequestProperty("Authorization", "Bearer $tok")
        c.connectTimeout = 8000; c.readTimeout = 12000
        val body = try {
            if (c.responseCode != 200) error("GitHub: HTTP ${c.responseCode}")
            c.inputStream.bufferedReader().use { it.readText() }
        } finally { c.disconnect() }
        val since = LocalDate.now().minusDays(days.toLong())
        val out = mutableListOf<Commit>()
        val arr = JSONArray(body)
        for (i in 0 until arr.length()) {
            val e = arr.getJSONObject(i)
            if (e.optString("type") != "PushEvent") continue
            val date = Instant.parse(e.getString("created_at")).atZone(ZoneId.systemDefault()).toLocalDate()
            if (date.isBefore(since)) continue
            val repo = e.getJSONObject("repo").getString("name").substringAfter('/')
            val commits = e.getJSONObject("payload").optJSONArray("commits") ?: continue
            for (j in 0 until commits.length()) {
                val cm = commits.getJSONObject(j)
                out += Commit(repo, cm.getString("sha"), cm.optString("message").lineSequence().first(), date)
            }
        }
        out.distinctBy { it.sha }
    }
}
