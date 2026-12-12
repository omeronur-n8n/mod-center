package com.omeronur.gelisio.data

import java.time.LocalDate
import kotlin.math.max
import kotlin.math.roundToInt

/** Kelime/cümle kartı: aralıklı tekrar (gecikme gün cinsinden). */
data class VocabCard(
    val id: String = "",
    val lang: String,
    val front: String,
    val back: String = "",
    val due: LocalDate = LocalDate.now(),
    val interval: Int = 0,
    val reps: Int = 0,
    val lapses: Int = 0,
    val createdAt: LocalDate = LocalDate.now(),
) {
    val isSentence: Boolean get() = front.trim().split(Regex("\\s+")).size >= 3
}

enum class Grade(val label: String) { AGAIN("Tekrar"), HARD("Zor"), GOOD("İyi"), EASY("Kolay") }

/** Basit aralıklı tekrar: yanlışta başa, doğruda aralık katlanır. */
fun VocabCard.review(g: Grade, today: LocalDate = LocalDate.now()): VocabCard {
    val next = when (g) {
        Grade.AGAIN -> 0
        Grade.HARD -> max(1, (interval * 1.2).roundToInt())
        Grade.GOOD -> when (interval) { 0 -> 1; 1 -> 3; else -> (interval * 2.5).roundToInt() }
        Grade.EASY -> max(4, (interval * 3.5).roundToInt())
    }
    return copy(
        interval = next,
        due = today.plusDays(next.toLong()),
        reps = reps + 1,
        lapses = lapses + if (g == Grade.AGAIN) 1 else 0,
    )
}

/** Karar günlüğü (Prensipler): beklentiyi yaz, sonra sonucu karşılaştır. */
data class Decision(
    val id: String = "",
    val date: LocalDate = LocalDate.now(),
    val title: String,
    val why: String = "",
    val expect: String = "",
    val reviewAt: LocalDate = LocalDate.now().plusDays(30),
    val outcome: String = "", // good | mixed | bad
    val lesson: String = "",
)

/** Reddedilme kotası (Modeller): teklif/istek ve sonucu. */
data class Pitch(
    val id: String = "",
    val date: LocalDate = LocalDate.now(),
    val who: String = "",
    val result: String = "pending", // yes | no | pending
)

/** Akşam kapanışı. */
data class Closing(val good: String = "", val bad: String = "", val top: String = "")

/** Dil anahtarından konuşma/okuma için dil etiketi. */
fun langTag(key: String, label: String = ""): String? = when (key) {
    "en" -> "en-US"
    "ru" -> "ru-RU"
    "ar" -> "ar-SA"
    "ot" -> null // Osmanlıca: Arap harfli Türkçe; ses motoru yok
    else -> mapOf(
        "almanca" to "de-DE", "fransızca" to "fr-FR", "ispanyolca" to "es-ES", "italyanca" to "it-IT",
        "japonca" to "ja-JP", "korece" to "ko-KR", "çince" to "zh-CN", "portekizce" to "pt-PT",
        "farsça" to "fa-IR", "yunanca" to "el-GR", "hollandaca" to "nl-NL", "türkçe" to "tr-TR",
    )[label.lowercase(java.util.Locale("tr"))]
}

/** Söylenen ile hedef cümlenin kelime kelime karşılaştırması. */
data class SpeechScore(val pct: Int, val words: List<Pair<String, Boolean>>)

fun scoreSpeech(target: String, heard: String): SpeechScore {
    fun norm(s: String) = s.lowercase().replace(Regex("[^\\p{L}\\p{N}\\s']"), " ").split(Regex("\\s+")).filter { it.isNotBlank() }
    val t = norm(target)
    val h = norm(heard).toMutableList()
    val marks = t.map { w ->
        val i = h.indexOfFirst { it == w || similar(it, w) }
        if (i >= 0) { h.removeAt(i); w to true } else w to false
    }
    val pct = if (t.isEmpty()) 0 else (marks.count { it.second } * 100 / t.size)
    return SpeechScore(pct, marks)
}

private fun similar(a: String, b: String): Boolean {
    if (a.length < 4 || b.length < 4) return false
    val d = levenshtein(a, b)
    return d <= if (b.length >= 7) 2 else 1
}

private fun levenshtein(a: String, b: String): Int {
    val dp = IntArray(b.length + 1) { it }
    for (i in 1..a.length) {
        var prev = dp[0]; dp[0] = i
        for (j in 1..b.length) {
            val tmp = dp[j]
            dp[j] = minOf(dp[j] + 1, dp[j - 1] + 1, prev + if (a[i - 1] == b[j - 1]) 0 else 1)
            prev = tmp
        }
    }
    return dp[b.length]
}
