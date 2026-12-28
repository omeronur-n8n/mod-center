package com.omeronur.gelisio.data

import java.time.LocalDate
import java.time.YearMonth

/*
 * 10 kategori · 44 KPI. Günlük tik ve 1–10 puanlar "life/{tarih}" belgesine "k_<id>" anahtarıyla,
 * aylık gerçekleşenler "lifeMonths/{ay}" belgesine yazılır. Hedefler, gelir dağılımı ve
 * ayın 3 odak KPI'ı settings/app içinde tutulur.
 */

enum class KType {
    /** Günlük tik: hedef = ayın yüzde kaç günü. */
    TICK,
    /** Haftalık tik (ör. 10 dk haftalık plan): hedef = haftaların yüzde kaçı. */
    WEEK,
    /** Günlük 1–10 puan: hedef = ay ortalaması. */
    SCORE,
    /** Gelir dağılımı kalemi: gerçekleşen tutar / gelir, hedef = yüzde. */
    MONEY,
    /** Aylık sayı (ör. seyahat, gönüllü saat). */
    COUNT,
    /** Kariyer / varlık hedef grubu: hedeflerin ortalama ilerlemesi. */
    GOALS,
    /** Kilo planındaki ilerleme. */
    WEIGHT,
    /** Aylık tutar (₺), hedef = belirlenen aylık tutar. */
    MONTHAMT,
}

data class KpiDef(
    val id: String,
    val cat: Int,
    val label: String,
    val type: KType,
    val target: Double,
    val hint: String = "",
    /** MONEY: düşük iyi (harcama tavanı). */
    val ceiling: Boolean = false,
    /** MONEY: lifeMonths anahtarı; GOALS: "career:fin" gibi. */
    val source: String = "",
    val unit: String = "",
)

data class KpiCat(val n: Int, val title: String, val emoji: String)

val KPI_CATS = listOf(
    KpiCat(1, "Sağlık-Enerji Temel", "⚡"),
    KpiCat(2, "Zaman Yönetimi", "⏱️"),
    KpiCat(3, "Para Yönetimi", "💰"),
    KpiCat(4, "Ruhsal / Maneviyat", "🕊️"),
    KpiCat(5, "Değer Katma", "🤝"),
    KpiCat(6, "Şarj Olma", "🔋"),
    KpiCat(7, "İş ve Kariyer", "🎯"),
    KpiCat(8, "Varlık / Assets", "🏦"),
    KpiCat(9, "Sağlık Geniş", "❤️"),
    KpiCat(10, "Genel Disiplin", "🧭"),
)

/** Gelir dağılımı kalemleri ve varsayılan yüzdeleri (toplam %100). */
val MONEY_SPLIT = listOf(
    Triple("growth", "Büyüme Yatırımı", 15.0),
    Triple("saving", "Birikim", 10.0),
    Triple("lifestyle", "Yaşam Tarzı", 15.0),
    Triple("essential", "Hayati Giderler", 45.0),
    Triple("give", "Değer Katma", 5.0),
    Triple("learning", "Öğrenme", 10.0),
)

val KPIS: List<KpiDef> = listOf(
    // 1 · Sağlık-Enerji Temel
    KpiDef("beslenme", 1, "Beslenme", KType.TICK, 80.0, "Planıma uygun, temiz beslendim"),
    KpiDef("egzersiz", 1, "Egzersiz", KType.TICK, 70.0, "En az 30 dk hareket / adım hedefi"),
    KpiDef("dusunme", 1, "Düşünme", KType.TICK, 80.0, "Derin düşünme, yazarak zihni boşaltma"),
    KpiDef("uyku", 1, "Uyku", KType.TICK, 80.0, "7+ saat ve düzenli saatte"),
    // 2 · Zaman Yönetimi
    KpiDef("plan30", 2, "30 Dk Plan", KType.TICK, 80.0, "Sabah 30 dakikalık günlük planlama"),
    KpiDef("manifesto", 2, "5 Dk Manifesto", KType.TICK, 90.0, "Misyon ve kimlik cümlelerini okudum"),
    KpiDef("plan10", 2, "10 Dk Haftalık/Aylık Plan", KType.WEEK, 100.0, "Haftada bir: haftalık ve aylık planı güncelle"),
    KpiDef("plan15", 2, "15 Dk Ertesi Gün Planı", KType.TICK, 80.0, "Akşam yarının planı ve tek önceliği"),
    // 3 · Para Yönetimi (hedef = gelirin yüzdesi)
    KpiDef("m_growth", 3, "Büyüme Yatırımı", KType.MONEY, 15.0, "İşe, beceriye, araca yatırım", source = "invest_amt"),
    KpiDef("m_saving", 3, "Birikim", KType.MONEY, 10.0, "Kenara konan", source = "saved"),
    KpiDef("m_lifestyle", 3, "Yaşam Tarzı", KType.MONEY, 15.0, "Tavan: bunu aşma", ceiling = true, source = "lifestyle"),
    KpiDef("m_essential", 3, "Hayati Giderler", KType.MONEY, 45.0, "Tavan: kira, fatura, mutfak, ulaşım", ceiling = true, source = "essential"),
    KpiDef("m_give", 3, "Değer Katma", KType.MONEY, 5.0, "Bağış, sadaka, destek", source = "give_amt"),
    KpiDef("m_learning", 3, "Öğrenme", KType.MONEY, 10.0, "Kitap, kurs, eğitim", source = "growth_spend"),
    // 4 · Ruhsal / Maneviyat
    KpiDef("r_is", 4, "İş", KType.GOALS, 100.0, "İş hayatına ait yeni bir bilgi ve yetenek hedefi", source = "spirit:work"),
    KpiDef("r_sosyal", 4, "Sosyal", KType.GOALS, 100.0, "Sosyal hayata ait yeni bir bilgi ve yetenek hedefi", source = "spirit:social"),
    KpiDef("r_tutku", 4, "Tutku", KType.GOALS, 100.0, "Tutkularına ait yeni bir bilgi ve yetenek hedefi", source = "spirit:passion"),
    KpiDef("r_dini", 4, "Dini Yaşam", KType.GOALS, 100.0, "Dini yaşama ait yeni bir bilgi ve yetenek hedefi", source = "spirit:religion"),
    // 5 · Değer Katma
    KpiDef("d_alan", 5, "Alan", KType.TICK, 50.0, "Belirlediğin alanda değer kattım"),
    KpiDef("d_para", 5, "Para", KType.MONTHAMT, 0.0, "Belirlediğin aylık değer katma tutarı", source = "give_amt", unit = "₺"),
    KpiDef("d_zaman", 5, "Zaman", KType.COUNT, 4.0, "Belirlediğin aylık değer katma saati", unit = "saat"),
    // 6 · Şarj Olma
    KpiDef("s_seyahat", 6, "Seyahat", KType.COUNT, 1.0, "Şehir dışı / yeni yer gezisi", unit = "kez"),
    KpiDef("s_spor", 6, "Spor", KType.TICK, 50.0, "Antrenman, yüzme, halı saha"),
    KpiDef("s_kafa", 6, "Kafa Dağıtma", KType.TICK, 70.0, "Ekransız dinlenme"),
    KpiDef("s_hobi", 6, "Hobi", KType.TICK, 50.0, "Hobime zaman ayırdım"),
    // 7 · İş ve Kariyer (hedef = ilerleme yüzdesi)
    KpiDef("i_fin", 7, "Finansal", KType.GOALS, 100.0, source = "career:fin"),
    KpiDef("i_musteri", 7, "Müşteri", KType.GOALS, 100.0, source = "career:client"),
    KpiDef("i_fonk", 7, "Fonksiyonel", KType.GOALS, 100.0, source = "career:func"),
    KpiDef("i_ekip", 7, "Ekip", KType.GOALS, 100.0, source = "career:team"),
    KpiDef("i_ogrenme", 7, "Öğrenme", KType.GOALS, 100.0, source = "career:learn"),
    // 8 · Varlık
    KpiDef("v_yatirim", 8, "Yatırım", KType.GOALS, 100.0, source = "assets:invest"),
    KpiDef("v_birikim", 8, "Birikim", KType.GOALS, 100.0, source = "assets:save"),
    KpiDef("v_assets", 8, "Assets", KType.GOALS, 100.0, "Varlık ve pasif gelir hedefleri", source = "assets:asset|passive"),
    // 9 · Sağlık Geniş
    KpiDef("h_enerji", 9, "Enerji", KType.SCORE, 7.0, "Gün boyu enerjim (1–10)"),
    KpiDef("h_bagisiklik", 9, "Bağışıklık", KType.SCORE, 8.0, "Kendimi ne kadar sağlam hissettim (1–10)"),
    KpiDef("h_esneklik", 9, "Esneklik", KType.TICK, 60.0, "Esneme / mobilite 10 dk"),
    KpiDef("h_olculer", 9, "Ölçüler", KType.WEIGHT, 100.0, "Kilo planındaki ilerleme (tartı kayıtlarından)"),
    KpiDef("h_duygusal", 9, "Duygusal", KType.SCORE, 7.0, "Duygusal denge (1–10)"),
    KpiDef("h_mental", 9, "Mental", KType.SCORE, 7.0, "Zihinsel berraklık (1–10)"),
    // 10 · Genel Disiplin
    KpiDef("g_skor", 10, "Disiplin skoru", KType.SCORE, 8.0, "Bugünkü disiplinim (1–10); boşsa alışkanlık+standart skorundan"),
    KpiDef("g_sabah", 10, "Sabah rutini", KType.TICK, 80.0, "Uyanış rutinini eksiksiz yaptım"),
    KpiDef("g_soz", 10, "Söze sadakat", KType.SCORE, 8.0, "Kendime verdiğim sözleri tuttum (1–10)"),
    KpiDef("g_dijital", 10, "Dijital disiplin", KType.TICK, 70.0, "Sosyal medya limitimin altında kaldım"),
    KpiDef("g_kapanis", 10, "Akşam kapanışı", KType.TICK, 80.0, "Günü kapattım: iyi, kötü, yarının önceliği"),
)

fun kpi(id: String) = KPIS.first { it.id == id }

object Kpi {
    fun targets(s: Map<String, Any?>): Map<String, Double> =
        (s["kpiTargets"] as? Map<*, *>).orEmpty().mapNotNull { (k, v) -> (k as? String)?.let { key -> (v as? Number)?.let { key to it.toDouble() } } }.toMap()

    fun setTarget(id: String, v: Double?) {
        val cur = targets(Store.settings.value)
        Store.setSetting("kpiTargets", if (v == null) cur - id else cur + (id to v))
    }

    /** Gelir dağılımı yüzdeleri (kalem → %). */
    fun split(s: Map<String, Any?>): Map<String, Double> {
        val m = (s["moneySplit"] as? Map<*, *>).orEmpty().mapNotNull { (k, v) -> (k as? String)?.let { key -> (v as? Number)?.let { key to it.toDouble() } } }.toMap()
        return MONEY_SPLIT.associate { (k, _, d) -> k to (m[k] ?: d) }
    }

    fun setSplit(m: Map<String, Double>) = Store.setSetting("moneySplit", m)

    /** Ay → 3 odak KPI. */
    fun focus(s: Map<String, Any?>): Map<String, List<String>> =
        (s["kpiFocus"] as? Map<*, *>).orEmpty().mapNotNull { (k, v) -> (k as? String)?.let { key -> key to (v as? List<*>).orEmpty().filterIsInstance<String>() } }.toMap()

    fun setFocus(ym: String, ids: List<String>) {
        val cur = focus(Store.settings.value)
        Store.setSetting("kpiFocus", cur + (ym to ids.take(3)))
    }

    fun key(id: String) = "k_$id"
}

fun kpiTarget(k: KpiDef, i: LifeInputs) = when {
    k.id == "d_para" -> (i.valueAdd["amount"] as? Number)?.toDouble() ?: i.kpiTargets[k.id] ?: k.target
    k.id == "d_zaman" -> (i.valueAdd["hours"] as? Number)?.toDouble() ?: i.kpiTargets[k.id] ?: k.target
    else -> i.kpiTargets[k.id] ?: if (k.type == KType.MONEY) (i.split[k.id.removePrefix("m_")] ?: k.target) else k.target
}

/** Değer katma: belirlenen alan, aylık tutar ve saat (settings "valueAdd"). */
object ValueAdd {
    fun get(s: Map<String, Any?>): Map<String, Any?> = (s["valueAdd"] as? Map<*, *>).orEmpty().mapKeys { it.key.toString() }
    fun set(m: Map<String, Any?>) = Store.setSetting("valueAdd", m)
}

/** Bir günün KPI değeri: elle tik/puan > mevcut ölçümlerden otomatik. TICK: 1/0, SCORE: 1–10. */
fun kpiDay(k: KpiDef, d: LocalDate, i: LifeInputs): Double? {
    i.life[d]?.get(Kpi.key(k.id))?.let { return it }
    fun yes(b: Boolean?) = b?.let { if (it) 1.0 else 0.0 }
    val v = { key: String -> dayValue(key, d, i) }
    return when (k.id) {
        "beslenme" -> v("clean_ratio")?.let { yes(it >= 80) }
        "egzersiz" -> v("active")?.let { yes(it > 0) }
        "dusunme" -> listOfNotNull(v("unload"), v("deep")?.let { if (it >= 60) 1.0 else 0.0 }).maxOrNull()
        "uyku" -> v("sleep_h")?.let { yes(it >= 7.0) }
        "plan15" -> d.plusDays(1).let { tomorrow -> i.days[tomorrow]?.priority?.takeIf { it.isNotBlank() }?.let { 1.0 } }
        "s_spor" -> v("active_min")?.let { yes(it >= 30) }
        "s_kafa" -> v("unwind")
        "s_hobi" -> v("hobby_min")?.let { yes(it > 0) }
        "h_enerji" -> v("energy")?.let { it * 2 }
        "h_duygusal" -> v("emotional")?.let { it * 2 }
        "h_mental" -> v("mental")?.let { it * 2 }
        "h_bagisiklik" -> v("sick")?.let { if (it > 0) 3.0 else null }
        "g_skor" -> v("discipline")?.let { (it / 10).coerceIn(1.0, 10.0) }
        "g_sabah" -> v("morning")
        "g_dijital" -> v("social")?.let { yes(it <= (i.targets["social"] ?: 45.0)) }
        "g_kapanis" -> v("unload")
        else -> null
    }
}

data class KpiResult(val def: KpiDef, val realized: String, val target: String, val pct: Int?, val days: Int)

data class KpiCatResult(val cat: KpiCat, val items: List<KpiResult>) {
    val pct: Int? get() = items.mapNotNull { it.pct }.takeIf { it.isNotEmpty() }?.average()?.toInt()
}

private fun n0(v: Double) = if (v == v.toLong().toDouble()) v.toLong().toString() else "%.1f".format(v).replace('.', ',')

fun kpiResult(k: KpiDef, ym: YearMonth, today: LocalDate, i: LifeInputs): KpiResult {
    val dates = monthDates(ym, today)
    val t = kpiTarget(k, i)
    val mm = i.months[ym.toString()].orEmpty()
    return when (k.type) {
        KType.TICK -> {
            val vals = dates.mapNotNull { kpiDay(k, it, i) }
            val yes = vals.count { it > 0 }
            // Oran ayın geçen günlerine göre: girilmeyen gün "yapılmadı" sayılır.
            val r = if (dates.isEmpty()) 0.0 else yes * 100.0 / dates.size
            KpiResult(k, "$yes/${dates.size} gün (%${r.toInt()})", "%${t.toInt()} gün", if (t <= 0) null else (r / t * 100).toInt().coerceIn(0, 100), vals.size)
        }
        KType.WEEK -> {
            val weeks = dates.map { weekStart(it) }.distinct()
            val done = weeks.count { w ->
                val days = (0..6).map { w.plusDays(it.toLong()) }
                days.any { d -> (i.life[d]?.get(Kpi.key(k.id)) ?: 0.0) > 0 } || (i.weeks[weekKey(w)]?.goals?.isNotEmpty() == true)
            }
            val r = if (weeks.isEmpty()) 0.0 else done * 100.0 / weeks.size
            KpiResult(k, "$done/${weeks.size} hafta", "%${t.toInt()} hafta", if (t <= 0) null else (r / t * 100).toInt().coerceIn(0, 100), done)
        }
        KType.SCORE -> {
            val vals = dates.mapNotNull { kpiDay(k, it, i) }
            if (vals.isEmpty()) KpiResult(k, "—", "≥ ${n0(t)}/10", null, 0)
            else {
                val a = vals.average()
                KpiResult(k, "${n0(Math.round(a * 10) / 10.0)}/10", "≥ ${n0(t)}/10", (a / t * 100).toInt().coerceIn(0, 100), vals.size)
            }
        }
        KType.MONEY -> {
            val inc = mm["income"]
            val amt = mm[k.source]
            if (inc == null || inc <= 0 || amt == null) KpiResult(k, if (inc == null || inc <= 0) "gelir girilmedi" else "—", (if (k.ceiling) "≤ %" else "≥ %") + n0(t), null, 0)
            else {
                val p = amt / inc * 100
                val score = if (k.ceiling) (if (p <= t) 100 else (t / p * 100).toInt()) else (p / t * 100).toInt()
                KpiResult(k, "%${n0(Math.round(p * 10) / 10.0)} · ${"%,d".format(amt.toLong()).replace(',', '.')} ₺", (if (k.ceiling) "≤ %" else "≥ %") + n0(t), score.coerceIn(0, 100), 1)
            }
        }
        KType.COUNT -> {
            val v = mm[Kpi.key(k.id)]
            KpiResult(k, v?.let { "${n0(it)} ${k.unit}" } ?: "—", "${n0(t)} ${k.unit}/ay", if (v == null || t <= 0) null else (v / t * 100).toInt().coerceIn(0, 100), if (v == null) 0 else 1)
        }
        KType.MONTHAMT -> {
            val v = mm[k.source]
            KpiResult(k, v?.let { "${"%,d".format(it.toLong()).replace(',', '.')} ₺" } ?: "—", if (t > 0) "${"%,d".format(t.toLong()).replace(',', '.')} ₺/ay" else "tutar belirle",
                if (v == null || t <= 0) null else (v / t * 100).toInt().coerceIn(0, 100), if (v == null) 0 else 1)
        }
        KType.GOALS -> {
            val (cat, groupStr) = k.source.split(':')
            val groups = groupStr.split('|').toSet()
            val gs = i.goals.filter { it.cat == cat && it.group in groups && !it.archived }
            val ps = gs.mapNotNull { g -> g.valueAt(ym.toString())?.let { v -> if (g.target > 0) (v / g.target * 100).coerceIn(0.0, 100.0) else null } }
            when {
                gs.isEmpty() -> KpiResult(k, "hedef yok", "hedeflerin %${t.toInt()}'i", null, 0)
                ps.isEmpty() -> KpiResult(k, "${gs.size} hedef · bu ay girilmedi", "hedeflerin %${t.toInt()}'i", null, 0)
                else -> {
                    val a = ps.average()
                    KpiResult(k, "%${a.toInt()} ilerleme · ${gs.size} hedef", "%${t.toInt()}", (a / t * 100).toInt().coerceIn(0, 100), ps.size)
                }
            }
        }
        KType.WEIGHT -> {
            val last = i.weights.filter { !it.date.isAfter(ym.atEndOfMonth()) }.maxByOrNull { it.date }
            val span = i.startKg - i.targetKg
            if (last == null || span <= 0) KpiResult(k, "tartı yok", "${n0(i.targetKg)} kg", null, 0)
            else {
                val p = ((i.startKg - last.kg) / span * 100).coerceIn(0.0, 100.0)
                // Aylık hedef: planın kalan kısmı yerine o ayın içinde tartı kaydı + ilerleme; puan = toplam ilerleme yüzdesi.
                KpiResult(k, "${n0(last.kg)} kg · yolun %${p.toInt()}'i", "${n0(i.targetKg)} kg", p.toInt(), i.weights.count { YearMonth.from(it.date) == ym })
            }
        }
    }
}

fun kpiReport(ym: YearMonth, today: LocalDate, i: LifeInputs): List<KpiCatResult> =
    KPI_CATS.map { c -> KpiCatResult(c, KPIS.filter { it.cat == c.n }.map { kpiResult(it, ym, today, i) }) }

fun List<KpiCatResult>.overall(): Int? = mapNotNull { it.pct }.takeIf { it.isNotEmpty() }?.average()?.toInt()

/** 44 KPI tablosu (Markdown). */
fun kpiMarkdown(ym: YearMonth, r: List<KpiCatResult>, focus: List<String>): String = buildString {
    append("## 44 KPI · genel %").append(r.overall() ?: "—").append("\n\n")
    if (focus.isNotEmpty()) append("Ayın odağı: ").append(focus.joinToString(", ") { kpi(it).label }).append("\n\n")
    append("| Kategori | KPI | Gerçekleşen | Hedef | % |\n|---|---|---|---|---|\n")
    r.forEach { c -> c.items.forEach { k -> append("| ${c.cat.n}. ${c.cat.title} | ${k.def.label}${if (k.def.id in focus) " ⭐" else ""} | ${k.realized} | ${k.target} | ${k.pct?.let { "%$it" } ?: "—"} |\n") } }
    append('\n')
}

/** Ayın sonu / 1'i kapanış özeti. */
data class MonthClosing(val ym: YearMonth, val overall: Int?, val best: List<KpiResult>, val worst: List<KpiResult>, val focus: List<KpiResult>, val cats: List<KpiCatResult>)

fun monthClosing(ym: YearMonth, today: LocalDate, i: LifeInputs): MonthClosing {
    val r = kpiReport(ym, today, i)
    val all = r.flatMap { it.items }.filter { it.pct != null }
    val focus = i.focus[ym.toString()].orEmpty().mapNotNull { id -> r.flatMap { it.items }.firstOrNull { it.def.id == id } }
    return MonthClosing(ym, r.overall(), all.sortedByDescending { it.pct }.take(3), all.sortedBy { it.pct }.take(3), focus, r)
}
