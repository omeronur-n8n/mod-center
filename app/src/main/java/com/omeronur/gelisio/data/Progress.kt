package com.omeronur.gelisio.data

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/* ---------------- Diller ---------------- */

/** Dil ayarı: günlük dakika ve kelime hedefi, kurs günleri. */
data class LangCfg(
    val active: Boolean = true,
    val goalMin: Int = 30,
    val goalWords: Int = 10,
    val courseDays: List<Int> = emptyList(),
    val courseTime: String = "",
    val level: String = "",
    /** Sonradan eklenen dil için ad ve bayrak; yerleşik dillerde boş kalır. */
    val label: String = "",
    val flag: String = "",
    val custom: Boolean = false,
)

data class LangLog(val id: String = "", val lang: String, val date: LocalDate, val minutes: Int, val words: Int = 0, val kind: String = "")

data class LangDef(val key: String, val label: String, val flag: String, val defaults: LangCfg, val tip: String)

val LANGS = listOf(
    LangDef("ru", "Rusça", "🇷🇺", LangCfg(true, 30, 10, emptyList(), "", "A2 kurs (12 Aralık) · Busuu: alfabe"),
        "Önce alfabe: her gün 3 harf ve onlarla 5 kelime. Kurs günü dersten önce 10 dk Busuu tekrarı."),
    LangDef("en", "İngilizce", "🇬🇧", LangCfg(true, 30, 10, emptyList(), "", "Kurs + Busuu"),
        "Speaking'de kaybolmamak için: dersten önce konuyu tahmin et, 5 cümleni hazırla, anlamadığında sormayı alışkanlık yap."),
    LangDef("ar", "Arapça", "🇸🇦", LangCfg(true, 15, 5, emptyList(), "", "Yeniden başlangıç"),
        "Bildiğini hatırlamak sıfırdan öğrenmekten hızlıdır: harfler ve harekeler, sonra sık kullanılan 100 kelime."),
    LangDef("ot", "Osmanlıca", "📜", LangCfg(false, 10, 3, emptyList(), "", "Arapça harflerden sonra"),
        "Arapça harfleri oturunca başla: önce elifba ile Türkçe kelime okumak, sonra kısa metinler."),
)

fun langCfg(p: Profile, key: String): LangCfg = p.langs[key] ?: LANGS.firstOrNull { it.key == key }?.defaults ?: LangCfg()

const val CUSTOM_TIP = "Her gün aynı saatte kısa çalış: 10 kelime + 5 dk dinleme. Haftada bir öğrendiklerinle 5 cümle kur."

/** Yerleşik diller + kullanıcının eklediği diller (eklenme sırasıyla). */
fun allLangs(p: Profile): List<LangDef> = LANGS + p.langs.filterValues { it.custom }.toSortedMap().map { (k, c) ->
    LangDef(k, c.label.ifBlank { k }, c.flag.ifBlank { "🌐" }, c, CUSTOM_TIP)
}

/** Dil eklerken hızlı seçim önerileri: ad → bayrak. */
val LANG_SUGGESTIONS = listOf(
    "Almanca" to "🇩🇪", "Fransızca" to "🇫🇷", "İspanyolca" to "🇪🇸", "İtalyanca" to "🇮🇹", "Japonca" to "🇯🇵", "Korece" to "🇰🇷",
    "Çince" to "🇨🇳", "Farsça" to "🇮🇷", "Kürtçe" to "☀️", "Yunanca" to "🇬🇷", "Portekizce" to "🇵🇹", "Hollandaca" to "🇳🇱",
)

fun flagFor(name: String): String = LANG_SUGGESTIONS.firstOrNull { it.first.equals(name.trim(), ignoreCase = true) }?.second ?: "🌐"

/** İngilizce kurs öncesi konuşma hazırlığı (kurs günü listeye düşer). */
val SPEAKING_PREP = listOf(
    "Bugünkü konuyu tahmin et ve onunla ilgili 10 kelime çıkar.",
    "Kendinle ilgili 5 cümle yaz: işin, hafta sonun, bir planın.",
    "Hocaya soracağın 2 soru hazırla.",
    "Anlamadığında söyleyeceğin cümleyi ezberle: \"Could you say that again more slowly?\"",
    "Derste en az bir kez gönüllü konuş; yanlış olsa da.",
)

fun langMinutes(logs: List<LangLog>, lang: String?, from: LocalDate, to: LocalDate): Int =
    logs.filter { (lang == null || it.lang == lang) && !it.date.isBefore(from) && !it.date.isAfter(to) }.sumOf { it.minutes }

/** Dil serisi: art arda en az 1 dakika çalışılan gün sayısı (bugün çalışılmadıysa dünden sayar). */
fun langStreak(logs: List<LangLog>, lang: String?, today: LocalDate): Int {
    val days = logs.filter { lang == null || it.lang == lang }.map { it.date }.toSet()
    var d = if (today in days) today else today.minusDays(1)
    var n = 0
    while (d in days) { n++; d = d.minusDays(1) }
    return n
}

/* ---------------- Haftalık rapor ---------------- */

data class Missed(val title: String, val kept: Int, val due: Int, val standardId: String?) {
    val rate get() = if (due == 0) 1f else kept.toFloat() / due
}

data class Suggestion(val text: String, val action: String, val standard: Standard?)

data class WeekReport(
    val start: LocalDate,
    val end: LocalDate,
    val avgScore: Float?,
    val prevScore: Float?,
    val weight: Double?,
    val weightPrev: Double?,
    val proteinDays: Int,
    val stepsAvg: Int,
    val stepDays: Int,
    val langMin: Int,
    val langPrev: Int,
    val routineDays: Int,
    val mealsFull: Int,
    val missed: List<Missed>,
    val suggestion: Suggestion?,
)

private fun avgScore(from: LocalDate, to: LocalDate, habits: List<Habit>, logs: LogIndex, stds: List<Standard>, sidx: StdIndex): Float? {
    val v = generateSequence(from) { it.plusDays(1) }.takeWhile { !it.isAfter(to) }.mapNotNull { dayScore(it, habits, logs, stds, sidx).pct }.toList()
    return if (v.isEmpty()) null else v.average().toFloat()
}

/** Pazartesi başlangıçlı hafta. Bugün içindeyse bugüne kadar sayılır. */
fun weekReport(
    anyDay: LocalDate, today: LocalDate, habits: List<Habit>, logs: LogIndex, stds: List<Standard>, sidx: StdIndex,
    weights: List<WeightEntry>, bodyDays: Map<LocalDate, BodyDay>, lang: List<LangLog>,
): WeekReport {
    val start = weekStart(anyDay)
    val end = minOf(start.plusDays(6), today)
    val days = generateSequence(start) { it.plusDays(1) }.takeWhile { !it.isAfter(end) }.toList()
    val wk = weeklyAverages(weights).associate { it.first to it.second }
    val metric = { m: String -> stds.firstOrNull { it.metric == m } }
    val kept = { s: Standard? -> if (s == null) 0 else days.count { sidx.kept(s.id, it) == true } }
    val steps = days.mapNotNull { bodyDays[it]?.steps?.takeIf { s -> s > 0 } }
    val missed = buildList {
        stds.filter { !it.archived }.forEach { s ->
            val due = days.count { isDue(s, sidx, it) && it.isBefore(today) }
            if (due > 0) add(Missed(s.title, days.count { sidx.kept(s.id, it) == true && it.isBefore(today) }, due, s.id))
        }
        habits.filter { !it.archived }.forEach { h ->
            val due = days.count { h.isScheduled(it) && it.isBefore(today) }
            if (due > 0) add(Missed(h.name, days.count { logs.status(h.id, it).isDone() && it.isBefore(today) }, due, null))
        }
    }.filter { it.kept < it.due }.sortedWith(compareBy({ it.rate }, { -it.due })).take(3)

    // Küçültme önerisi: en düşük oranlı ve en az 3 kez vadesi gelmiş standart.
    val worst = missed.firstOrNull { it.standardId != null && it.due >= 3 && it.rate < 0.5f }
    val ws = worst?.let { m -> stds.firstOrNull { it.id == m.standardId } }
    val suggestion = when {
        ws == null -> null
        worst.kept == 0 && ws.periodic -> Suggestion("\"${ws.title}\" bu hafta hiç olmadı. Sıklığı ${ws.everyDays} günden ${ws.everyDays * 2} güne çıkar.", "slower", ws)
        worst.kept == 0 -> Suggestion("\"${ws.title}\" bu hafta hiç olmadı. Haftada 3 güne indir (Pzt, Çar, Cum); oturunca geri artır.", "three", ws)
        ws.periodic -> Suggestion("\"${ws.title}\" %${(worst.rate * 100).toInt()}'da kaldı. Sıklığı ${ws.everyDays + 1} güne çıkar.", "slower", ws)
        ws.days.size > 3 -> Suggestion("\"${ws.title}\" %${(worst.rate * 100).toInt()}'da kaldı. Haftada 3 güne indir; küçük ama sürekli daha iyi.", "three", ws)
        else -> Suggestion("\"${ws.title}\" %${(worst.rate * 100).toInt()}'da kaldı. Saatini değiştir ya da daha küçük bir sürümünü yaz.", "edit", ws)
    }
    return WeekReport(
        start, start.plusDays(6),
        avgScore(start, end, habits, logs, stds, sidx), avgScore(start.minusDays(7), start.minusDays(1), habits, logs, stds, sidx),
        wk[start], wk[start.minusDays(7)],
        kept(metric("protein")), if (steps.isEmpty()) 0 else steps.average().toInt(), steps.size,
        langMinutes(lang, null, start, end), langMinutes(lang, null, start.minusDays(7), start.minusDays(1)),
        kept(metric("move")), kept(metric("meals")),
        missed, suggestion,
    )
}

/** Öneriyi uygular: standardı küçültür. */
fun applySuggestion(s: Suggestion): Standard? {
    val st = s.standard ?: return null
    return when (s.action) {
        "three" -> st.copy(days = listOf(1, 3, 5).filter { it in st.days }.ifEmpty { listOf(1, 3, 5) })
        "slower" -> st.copy(everyDays = if (st.everyDays > 1) st.everyDays + maxOf(1, st.everyDays / 2) else 2)
        else -> null
    }
}

/* ---------------- Rozetler ---------------- */

data class Badge(val id: String, val icon: String, val title: String, val desc: String, val goal: Int, val progress: Int) {
    val earned get() = progress >= goal
}

fun badges(
    today: LocalDate, habits: List<Habit>, logs: LogIndex, stds: List<Standard>, sidx: StdIndex,
    weights: List<WeightEntry>, startKg: Double, lang: List<LangLog>,
): List<Badge> {
    val streak = strongStreak(today, habits, logs, stds, sidx)
    val best = bestStreak(today, habits, logs, stds, sidx)
    val maxReps = habits.maxOfOrNull { reps(it, logs) } ?: 0
    val lost = weights.lastOrNull()?.let { startKg - it.kg } ?: 0.0
    val langDays = lang.map { it.date }.toSet().size
    val s = maxOf(streak, best)
    return listOf(
        Badge("s7", "🔥", "7 gün o kişi", "%80+ skorla art arda 7 gün", 7, s),
        Badge("s30", "🏅", "30 gün", "%80+ skorla art arda 30 gün", 30, s),
        Badge("s60", "🥈", "60 gün", "%80+ skorla art arda 60 gün", 60, s),
        Badge("s90", "🏆", "90 gün", "%80+ skorla art arda 90 gün: artık kimliğin", 90, s),
        Badge("h30", "🌱", "Alışkanlık 30", "Bir alışkanlıkta 30 tekrar", 30, maxReps),
        Badge("h66", "⚙️", "Otomatik", "Bir alışkanlıkta 66 tekrar", 66, maxReps),
        Badge("w5", "⚖️", "−5 kg", "Başlangıçtan 5 kg", 5, lost.toInt()),
        Badge("w10", "💎", "−10 kg", "Başlangıçtan 10 kg", 10, lost.toInt()),
        Badge("l30", "🗣️", "30 gün dil", "Toplam 30 gün dil çalışması", 30, langDays),
    )
}

/** En uzun %80+ serisi (son 365 gün). */
fun bestStreak(today: LocalDate, habits: List<Habit>, logs: LogIndex, stds: List<Standard>, sidx: StdIndex): Int {
    var best = 0
    var cur = 0
    for (i in 365 downTo 1) {
        val p = dayScore(today.minusDays(i.toLong()), habits, logs, stds, sidx)
        if (p.due == 0) continue
        if ((p.pct ?: 0f) >= 0.8f) { cur++; best = maxOf(best, cur) } else cur = 0
    }
    return best
}

fun daysBetween(a: LocalDate, b: LocalDate) = ChronoUnit.DAYS.between(a, b)
