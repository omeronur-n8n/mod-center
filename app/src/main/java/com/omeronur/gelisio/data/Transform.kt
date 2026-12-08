package com.omeronur.gelisio.data

import java.time.LocalDate
import java.time.temporal.ChronoUnit

/*
 * Dönüşüm katmanı: "olmak istediğim kişi ne yapar / ne yapmaz" standartları,
 * periyodik bakım görevleri, beden ve stil kayıtları. Alışkanlıklardan farkı:
 * standart bir kimlik kuralıdır (tuttun / tutmadın), alışkanlık ise kurulan bir davranış zinciridir.
 */

enum class Area(val key: String, val label: String) {
    BODY("body", "Beden"),
    STYLE("style", "Stil"),
    MIND("mind", "Zihin"),
    WORK("work", "İş"),
    SOCIAL("social", "Sosyal"),
    ;

    companion object {
        fun of(k: String?) = entries.firstOrNull { it.key == k } ?: MIND
    }
}

/**
 * Standart: "O kişi …" cümlesi.
 * kind = do (yapar) | dont (yapmaz). everyDays > 1 ise periyodik (ör. 3 günde bir kontur):
 * son tutulduğu günden bu yana süre dolunca ve izinli günlerden birindeyse vadesi gelir.
 * metric: Beden ölçütlerini haftalık listeye bağlar (protein, steps, strength, sleep, portion, weigh, outfit).
 */
data class Standard(
    val id: String = "",
    val title: String = "",
    val why: String = "",
    val area: Area = Area.MIND,
    val kind: String = "do",
    val days: List<Int> = (1..7).toList(),
    val everyDays: Int = 0,
    val time: String = "",
    val metric: String = "",
    val source: String = "",
    val order: Int = 0,
    val archived: Boolean = false,
    val createdAt: LocalDate = LocalDate.now(),
) {
    val isDont get() = kind == "dont"
    val periodic get() = everyDays > 1
}

data class StdLog(val standardId: String, val date: LocalDate, val kept: Boolean)

typealias StdIndex = Map<String, Map<LocalDate, Boolean>>

fun List<StdLog>.stdIndex(): StdIndex =
    groupBy { it.standardId }.mapValues { (_, v) -> v.associate { it.date to it.kept } }

fun StdIndex.kept(id: String, d: LocalDate): Boolean? = this[id]?.get(d)

fun lastKept(s: Standard, idx: StdIndex, before: LocalDate): LocalDate? =
    idx[s.id]?.filter { it.value && it.key.isBefore(before) }?.keys?.maxOrNull()

/** O gün listede olmalı mı? Kayıt varsa her zaman (yapılanı göster); yoksa gün ve periyot kuralı. */
fun isDue(s: Standard, idx: StdIndex, d: LocalDate): Boolean {
    if (s.archived || d.isBefore(s.createdAt)) return false
    if (idx.kept(s.id, d) != null) return true
    if (d.dayOfWeek.value !in s.days) return false
    if (!s.periodic) return true
    val last = lastKept(s, idx, d) ?: return true
    return ChronoUnit.DAYS.between(last, d) >= s.everyDays
}

/** Periyodik görevde vadeden bu yana geçen gün (0 = tam zamanında). */
fun overdueDays(s: Standard, idx: StdIndex, d: LocalDate): Int {
    if (!s.periodic) return 0
    val last = lastKept(s, idx, d) ?: return 0
    return (ChronoUnit.DAYS.between(last, d) - s.everyDays).toInt().coerceAtLeast(0)
}

/** Bir sonraki vade günü (periyodik görevler için). */
fun nextDue(s: Standard, idx: StdIndex, from: LocalDate): LocalDate? {
    for (i in 0..60) {
        val d = from.plusDays(i.toLong())
        if (idx.kept(s.id, d) == true) continue
        if (isDue(s, idx, d)) return d
    }
    return null
}

data class DayScore(val due: Int, val done: Int) {
    val pct: Float? get() = if (due == 0) null else done.toFloat() / due
}

/** Günün "o kişi" skoru: planlı alışkanlıklar + vadesi gelen standartlar. */
fun dayScore(d: LocalDate, habits: List<Habit>, logs: LogIndex, stds: List<Standard>, sidx: StdIndex): DayScore {
    val hs = habits.filter { !it.archived && it.isScheduled(d) }
    val ss = stds.filter { isDue(it, sidx, d) }
    val done = hs.count { logs.status(it.id, d).isDone() } + ss.count { sidx.kept(it.id, d) == true }
    return DayScore(hs.size + ss.size, done)
}

/** Son N tam günün ortalaması (bugün hariç). */
fun identityScore(today: LocalDate, habits: List<Habit>, logs: LogIndex, stds: List<Standard>, sidx: StdIndex, window: Int = 30): Float? {
    val v = (1..window).mapNotNull { dayScore(today.minusDays(it.toLong()), habits, logs, stds, sidx).pct }
    return if (v.isEmpty()) null else v.average().toFloat()
}

/** %80 ve üstü günlerin serisi. Bugün eşiği geçtiyse sayılır, geçmediyse seriyi bozmaz. */
fun strongStreak(today: LocalDate, habits: List<Habit>, logs: LogIndex, stds: List<Standard>, sidx: StdIndex): Int {
    var n = if ((dayScore(today, habits, logs, stds, sidx).pct ?: 0f) >= 0.8f) 1 else 0
    for (i in 1..365) {
        val p = dayScore(today.minusDays(i.toLong()), habits, logs, stds, sidx).pct ?: continue
        if (p >= 0.8f) n++ else break
    }
    return n
}

/* ---------------- Beden ---------------- */

data class WeightEntry(val date: LocalDate, val kg: Double, val note: String = "")

data class IdleEvent(val time: String, val feel: String, val choice: String)

/** Günlük beden belgesi: boşta kalma protokolü, ara öğün bütçesi, plan dışı öğün, haftalık keyif. */
data class BodyDay(
    val date: LocalDate,
    val idle: List<IdleEvent> = emptyList(),
    val snackKcal: Int = 0,
    val offPlan: Int = 0,
    val treat: Boolean = false,
    val meals: Map<String, String> = emptyMap(), // öğün → seçilen seçenek (değiştirilmişse)
    val eaten: Set<String> = emptySet(), // yenen öğünler
    val moves: Set<String> = emptySet(), // bugün yapılan hareketler
    val steps: Int = 0, // telefondaki adım sayarından (yalnızca Steps yazar)
)

const val SNACK_BUDGET = 200

fun bmi(kg: Double, heightCm: Int): Double = kg / ((heightCm / 100.0) * (heightCm / 100.0))

/** Haftalık ortalama (Pazartesi başlangıçlı), eskiden yeniye. */
fun weeklyAverages(entries: List<WeightEntry>): List<Pair<LocalDate, Double>> =
    entries.groupBy { weekStart(it.date) }.map { (w, v) -> w to v.map { it.kg }.average() }.sortedBy { it.first }

/** Kilo planı Bölüm 11'in kuralları: haftalık hız ve plato. Metinler planın kendisinden. */
fun planAlerts(entries: List<WeightEntry>): List<String> {
    val w = weeklyAverages(entries)
    if (w.size < 2) return emptyList()
    val rates = w.zipWithNext { a, b -> a.second - b.second } // pozitif = kayıp
    val out = mutableListOf<String>()
    val last3 = rates.takeLast(3)
    if (last3.size == 3 && last3.all { it > 1.0 }) out += "3 haftadır haftada 1 kg'dan hızlı gidiyorsun. Plan: kaloriyi 100–200 artır (kas ve safra riski)."
    if (last3.size == 3 && last3.all { it < 0.3 && it > -0.1 }) out += "3 haftadır haftada 0,3 kg'ın altında. Plan: önce porsiyonu tartıyla doğrula, sonra açığı 100–150 kcal büyüt ya da adımı artır."
    val last2 = rates.takeLast(2)
    if (last2.size == 2 && last2.all { kotlin.math.abs(it) < 0.1 }) out += "2 haftadır kilo sabit. Plan: kayıt ve porsiyon doğruluğunu kontrol et; sonra 100–150 kcal düş ya da adımı artır."
    if (w.size <= 2 && rates.last() > 1.2) out += "İlk haftalardaki hızlı düşüşün büyük kısmı su. Bunu kalıcı hız sanıp kaloriyi kısma."
    return out
}

enum class BodyPhase(val label: String, val weeks: String, val todo: String) {
    PREP("Faz 0 · Hazırlık", "Bu hafta", "Tiroid tahlili/randevu; evde abur cubur temizliği; mutfak tartısı; 2 günlük boşta kalma günlüğü; Pazar hazırlığı."),
    SYSTEM("Faz 1 · Sistem", "Hafta 1–2", "Kahvaltı sabit; ara öğün bütçesi; tabak kuralı; ekmek ve makarna sınırı; adım 6–7 bin; tartı haftada 1–2."),
    MOVE("Faz 2 · Hareket", "Hafta 3–8", "Direnç antrenmanı 2 gün; adım 8–10 bin; haftalık 3 ölçüt takibi; plato kontrolü."),
    LOCK("Faz 3 · Pekiştirme", "Hafta 9–22", "Direnç 3 güne çıkabilir; hedefe yaklaşırken yavaşlama normal; doktorla tahlil değerlendirmesi."),
}

fun phaseOf(start: LocalDate?, today: LocalDate): BodyPhase {
    if (start == null) return BodyPhase.PREP
    val week = ChronoUnit.DAYS.between(start, today) / 7
    return when {
        week < 1 -> BodyPhase.PREP
        week < 3 -> BodyPhase.SYSTEM
        week < 9 -> BodyPhase.MOVE
        else -> BodyPhase.LOCK
    }
}

/* ---------------- Stil ---------------- */

data class OutfitLog(val date: LocalDate, val season: String, val idx: Int, val note: String = "")

fun seasonOf(d: LocalDate) = if (d.monthValue in 5..9) "summer" else "winter"

/** Son 14 günde giyilmemiş ilk kombin; hepsi giyildiyse en eski. Kural: aynı kombin 2 hafta içinde tekrar edilmez. */
fun suggestOutfit(season: String, count: Int, logs: Map<LocalDate, OutfitLog>, today: LocalDate): Int {
    val last = (0 until count).associateWith { i ->
        logs.values.filter { it.season == season && it.idx == i && it.date.isBefore(today) }.maxOfOrNull { it.date }
    }
    val lastWornIdx = logs.values.filter { it.season == season && it.date.isBefore(today) }.maxByOrNull { it.date }?.idx ?: -1
    for (k in 1..count) {
        val i = (lastWornIdx + k).mod(count)
        val d = last[i]
        if (d == null || ChronoUnit.DAYS.between(d, today) >= 14) return i
    }
    return last.minByOrNull { it.value ?: LocalDate.MIN }?.key ?: 0
}

fun wornWithin14(season: String, idx: Int, logs: Map<LocalDate, OutfitLog>, today: LocalDate): LocalDate? =
    logs.values.filter { it.season == season && it.idx == idx && it.date.isBefore(today) && ChronoUnit.DAYS.between(it.date, today) < 14 }
        .maxOfOrNull { it.date }
