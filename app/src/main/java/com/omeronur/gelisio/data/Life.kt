package com.omeronur.gelisio.data

import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.sqrt

/*
 * Yaşam karnesi: 13 alan, her alanda ölçütler. Günlük ölçütler "life/{tarih}" belgesine,
 * aylık ölçütler "lifeMonths/{yyyy-MM}" belgesine, hedefler "lifeGoals" koleksiyonuna yazılır.
 * Ay sonunda her alan için tablo: hedef, sonuç, veri günü, durum ve 0–100 alan puanı.
 */

enum class MKind { NUM, BOOL, SCALE, TIME, MONTH }

/** Değerlendirme: ortalama, oran (evet günleri), toplam, sapma (düşük iyi), limit altında kalınan gün oranı, sayım (düşük iyi). */
enum class MEval { AVG, RATE, SUM, SD, LIMIT, COUNT, NONE }

data class MetricDef(
    val key: String,
    val label: String,
    val unit: String,
    val kind: MKind,
    val eval: MEval,
    /** 0 ya da altı: hedef yok, puanlanmaz (kullanıcı ayarlardan girer). */
    val target: Double,
    val higherBetter: Boolean = true,
    val hint: String = "",
    /** Otomatik kaynak açıklaması; boşsa elle girilir. */
    val auto: String = "",
    /** Günlük giriş ekranında gösterilir mi (türetilenler gösterilmez). */
    val input: Boolean = true,
    val step: Double = 1.0,
    val max: Double = 0.0,
)

data class LifeCat(val key: String, val title: String, val emoji: String, val why: String, val metrics: List<MetricDef>, val goalGroups: List<Pair<String, String>> = emptyList())

val LIFE_CATS: List<LifeCat> = listOf(
    LifeCat("sleep", "Uyku", "😴", "Uyku her şeyin tabanı: süre kadar düzen de önemli.", listOf(
        MetricDef("sleep_h", "Uyku süresi", "saat", MKind.NUM, MEval.AVG, 7.5, hint = "Gece uyuduğun süre", auto = "Health Connect", step = 0.5, max = 14.0),
        MetricDef("sleep_sd", "Süre tutarlılığı", "dk sapma", MKind.NUM, MEval.SD, 45.0, higherBetter = false, hint = "Uyku süresinin gün gün oynaması", input = false),
        MetricDef("screen_off", "Uyku öncesi ekran kesintisi", "", MKind.BOOL, MEval.RATE, 80.0, hint = "Yatmadan 60 dk önce ekranı bıraktım"),
        MetricDef("bed_t", "Saat sabitliği · yatış", "dk sapma", MKind.TIME, MEval.SD, 30.0, higherBetter = false, hint = "Yattığın saat"),
        MetricDef("wake_t", "Saat sabitliği · kalkış", "dk sapma", MKind.TIME, MEval.SD, 30.0, higherBetter = false, hint = "Kalktığın saat"),
        MetricDef("morning", "Sabah enerji planı", "", MKind.BOOL, MEval.RATE, 80.0, hint = "Işık, su, hareket, öncelik: sabah planını uyguladım"),
        MetricDef("energy", "Sabah enerjisi", "/5", MKind.SCALE, MEval.AVG, 4.0, max = 5.0),
    )),
    LifeCat("walk", "Yürüyüş ve hareket", "🚶", "Adım ortalaması ve aktif gün oranı.", listOf(
        MetricDef("steps", "Günlük adım ortalaması", "adım", MKind.NUM, MEval.AVG, 8000.0, auto = "telefon adım sayarı", step = 500.0, max = 60000.0),
        MetricDef("active_min", "Aktif dakika", "dk", MKind.NUM, MEval.AVG, 30.0, hint = "Tempolu yürüyüş, koşu, egzersiz", step = 5.0, max = 300.0),
        MetricDef("active", "Aktif gün oranı", "%", MKind.NUM, MEval.RATE, 70.0, hint = "Adım hedefi ya da 30 dk aktiflik ya da rutin", input = false),
    )),
    LifeCat("food", "Beslenme", "🥗", "Temiz öğün oranı, protein ve şekerli/paketli gıda limiti.", listOf(
        MetricDef("clean", "Temiz öğün", "adet", MKind.NUM, MEval.NONE, 0.0, hint = "Bugün ev yapımı / plana uygun öğün sayısı", max = 8.0),
        MetricDef("meals", "Toplam öğün", "adet", MKind.NUM, MEval.NONE, 0.0, hint = "Boş bırakırsan 3 sayılır", max = 8.0),
        MetricDef("clean_ratio", "Temiz öğün oranı", "%", MKind.NUM, MEval.AVG, 80.0, input = false),
        MetricDef("protein", "Protein", "g", MKind.NUM, MEval.AVG, 0.0, hint = "Hedefi diyetisyeninin verdiği değere göre Hedefler'den gir", step = 5.0, max = 400.0),
        MetricDef("sugar", "Şekerli / paketli gıda", "adet", MKind.NUM, MEval.LIMIT, 1.0, higherBetter = false, hint = "Hedef: günde en fazla bu kadar", max = 20.0),
    )),
    LifeCat("mind", "Düşünme ve odak", "🧠", "Derin odak, zihni boşaltma, sosyal medya limiti, öğrenme.", listOf(
        MetricDef("deep", "Derin odaklanma", "dk", MKind.NUM, MEval.AVG, 90.0, auto = "derin çalışma seansları", step = 15.0, max = 720.0),
        MetricDef("unload", "Zihinsel boşaltma / farkındalık", "", MKind.BOOL, MEval.RATE, 80.0, hint = "Yazarak boşalttım, meditasyon ya da akşam kapanışı", auto = "akşam kapanışı"),
        MetricDef("social", "Sosyal medya", "dk", MKind.NUM, MEval.AVG, 45.0, higherBetter = false, hint = "Dikkat dağıtan uygulamalar", auto = "ekran süresi", step = 15.0, max = 900.0),
        MetricDef("learn", "Öğrenme ve okuma", "dk", MKind.NUM, MEval.AVG, 30.0, hint = "Kitap, makale, ders (dil hariç)", step = 10.0, max = 600.0),
    )),
    LifeCat("plan", "Günlük planlama", "🗓️", "Plan yapma tutarlılığı, bloklara uyum, tamamlama oranı.", listOf(
        MetricDef("planned", "Günü planladım", "", MKind.BOOL, MEval.RATE, 90.0, auto = "günün önceliği"),
        MetricDef("blocks", "Zaman bloklarına uyum", "%", MKind.NUM, MEval.AVG, 80.0, step = 10.0, max = 100.0),
        MetricDef("tasks", "Planlanan iş tamamlama", "%", MKind.NUM, MEval.AVG, 80.0, step = 10.0, max = 100.0),
    )),
    LifeCat("money", "Birikim ve harcama", "💰", "Ay sonunda bir kez gir: gelir, birikim, giderler.", listOf(
        MetricDef("income", "Aylık gelir", "₺", MKind.MONTH, MEval.NONE, 0.0),
        MetricDef("saved", "Biriktirilen", "₺", MKind.MONTH, MEval.NONE, 0.0),
        MetricDef("save_rate", "Birikim / tasarruf oranı", "%", MKind.MONTH, MEval.AVG, 20.0, input = false),
        MetricDef("essential", "Hayati giderler", "₺", MKind.MONTH, MEval.AVG, 0.0, higherBetter = false, hint = "Kira, fatura, mutfak, ulaşım, sağlık · hedef = bütçe"),
        MetricDef("lifestyle", "Yaşam tarzı giderleri", "₺", MKind.MONTH, MEval.AVG, 0.0, higherBetter = false, hint = "Dışarıda yemek, eğlence, alışveriş · hedef = bütçe"),
        MetricDef("growth_spend", "Değer katma ve gelişim bütçesi", "₺", MKind.MONTH, MEval.AVG, 0.0, hint = "Kitap, kurs, araç, sağlık yatırımı"),
    )),
    LifeCat("spirit", "Ruhsal ve maneviyat", "🕊️", "İş yetkinliği, sosyal hayat, ibadet, tutku alanları.", listOf(
        MetricDef("work_skill", "İş hayatı yetkinlik gelişimi", "dk", MKind.NUM, MEval.AVG, 30.0, hint = "Satış, pazarlama, teknik beceri çalışması", step = 10.0, max = 600.0),
        MetricDef("social_act", "Sosyal hayat", "etkinlik", MKind.NUM, MEval.SUM, 8.0, hint = "Arkadaş, aile, kurs, topluluk buluşması", max = 10.0),
        MetricDef("worship", "Dini ibadet", "", MKind.BOOL, MEval.RATE, 90.0, hint = "Kendi günlük ibadet hedefimi tamamladım"),
        MetricDef("spirit_read", "Manevi okuma / zikir", "dk", MKind.NUM, MEval.AVG, 15.0, step = 5.0, max = 300.0),
        MetricDef("passion", "Tutku alanları", "dk", MKind.NUM, MEval.AVG, 30.0, step = 10.0, max = 600.0),
    ), listOf(
        "work" to "İş hayatı bilgi ve yetenek hedefleri", "social" to "Sosyal hayat bilgi ve yetenek hedefleri",
        "passion" to "Tutku bilgi ve yetenek hedefleri", "religion" to "Dini yaşam bilgi ve yetenek hedefleri",
    )),
    LifeCat("hobby", "Kafa dağıtma ve hobi", "🎨", "Dinlenmek de plana dahil.", listOf(
        MetricDef("unwind", "Kafa dağıtma aktivitesi", "", MKind.BOOL, MEval.RATE, 70.0, hint = "Ekransız: yürüyüş, sohbet, müzik, doğa"),
        MetricDef("hobby_min", "Hobi süresi", "dk", MKind.NUM, MEval.AVG, 30.0, auto = "hobi seansları", step = 10.0, max = 600.0),
    )),
    LifeCat("career", "İş ve kariyer hedefleri", "🎯", "Hedefleri bir kez yaz, her ay ilerlemeyi gir.", emptyList(), listOf(
        "fin" to "Finansal hedefler", "client" to "Müşteri hedefleri", "func" to "Fonksiyonel hedefler", "team" to "Ekip merkezli hedefler", "learn" to "Öğrenme merkezli hedefler",
    )),
    LifeCat("assets", "Varlık", "🏦", "Yatırım, birikim ve varlık hedefleri.", emptyList(), listOf(
        "invest" to "Yatırım hedefleri", "save" to "Birikim hedefleri", "passive" to "Pasif gelir hedefleri", "asset" to "Varlık hedefleri",
    )),
    LifeCat("health", "Sağlık", "❤️", "Hastalık günleri, duygusal ve mental durum.", listOf(
        MetricDef("sick", "Hastalık / semptom günü", "gün", MKind.BOOL, MEval.COUNT, 2.0, higherBetter = false, hint = "Bugün hasta ya da belirgin semptomum vardı"),
        MetricDef("emotional", "Duygusal sağlık", "/5", MKind.SCALE, MEval.AVG, 4.0, max = 5.0),
        MetricDef("mental", "Mental sağlık", "/5", MKind.SCALE, MEval.AVG, 4.0, max = 5.0),
    )),
    LifeCat("mastery", "Zaman, para ve disiplin", "⚖️", "Zamanına ve parana hâkim olmak, disiplinli yaşamak.", listOf(
        MetricDef("control", "Zaman ve para hâkimiyeti", "/5", MKind.SCALE, MEval.AVG, 4.0, hint = "Bugün zamanımı ve paramı ben yönettim", max = 5.0),
        MetricDef("spend_track", "Harcamaları kaydettim", "", MKind.BOOL, MEval.RATE, 90.0),
        MetricDef("discipline", "Disiplin skoru", "%", MKind.NUM, MEval.AVG, 80.0, auto = "alışkanlık + standart", input = false),
    )),
    LifeCat("lang", "Dil öğrenme", "🌍", "Her dil için dakika, aktif gün, beceri dağılımı ve yeni kelime.", emptyList()),
)

fun lifeCat(key: String) = LIFE_CATS.first { it.key == key }
fun metricDef(key: String) = LIFE_CATS.flatMap { it.metrics }.first { it.key == key }

/** Uzun vadeli hedef (kariyer / varlık): her ay ilerleme değeri girilir. */
data class LifeGoal(
    val id: String = "",
    val cat: String = "career",
    val group: String = "fin",
    val title: String = "",
    val unit: String = "",
    val target: Double = 0.0,
    val deadline: LocalDate? = null,
    /** yyyy-MM → o ay sonundaki değer (birikimli). */
    val progress: Map<String, Double> = emptyMap(),
    val archived: Boolean = false,
) {
    fun valueAt(ym: String): Double? = progress.filterKeys { it <= ym }.maxByOrNull { it.key }?.value
}

/** Dil planı: seviye, hedef, beceri dağılımı, yol haritası adımları. */
data class LangPlan(
    val level: String = "A1",
    val target: String = "B1",
    val targetDate: LocalDate? = null,
    val why: String = "",
    val resources: List<String> = emptyList(),
    /** beceri → haftalık dk hedefi */
    val skills: Map<String, Int> = emptyMap(),
    /** tamamlanan yol haritası / yapabilirim maddeleri */
    val done: Set<String> = emptySet(),
)

val CEFR = listOf("A0", "A1", "A2", "B1", "B2", "C1", "C2")

val LANG_SKILLS = listOf("Dinleme", "Okuma", "Konuşma", "Yazma", "Kelime", "Dilbilgisi", "Telaffuz")

/** Eski kayıt türlerini beceriye eşler. */
fun skillOf(kind: String): String = when {
    kind in LANG_SKILLS -> kind
    kind.contains("konuşma", true) -> "Konuşma"
    kind.contains("kelime", true) || kind.contains("kart", true) -> "Kelime"
    else -> "Genel"
}

/** Her seviyede "yapabilirim" ölçütleri (CEFR özeti). */
val CAN_DO: Map<String, List<String>> = mapOf(
    "A1" to listOf("Kendimi ve ailemi tanıtabilirim", "Sayılar, saat, fiyat sorup anlayabilirim", "Basit sorulara kısa cevap veririm", "Bir form doldurabilirim"),
    "A2" to listOf("Alışveriş, yol tarifi, sipariş konuşabilirim", "Geçmişte ne yaptığımı anlatabilirim", "Kısa mesaj ve e-posta yazabilirim", "Yavaş konuşulan duyuruların ana fikrini anlarım"),
    "B1" to listOf("İş ve okul konularında sohbet sürdürebilirim", "Bir olayı ve fikrimi gerekçesiyle anlatabilirim", "Net konuşulan dizi/podcast'in çoğunu anlarım", "Bilinen konularda bağlantılı metin yazarım"),
    "B2" to listOf("Ana dili konuşanla zorlanmadan tartışabilirim", "Haber ve makaleleri anlarım", "Artı-eksi tartan ayrıntılı metin yazarım", "Teknik bir konuyu kendi alanımda anlatırım"),
    "C1" to listOf("Uzun ve karmaşık metinleri, ima edileni de anlarım", "Kelime aramadan akıcı konuşurum", "İş toplantısı ve sunum yapabilirim", "İyi kurgulanmış ayrıntılı metin yazarım"),
    "C2" to listOf("Duyduğum ve okuduğum hemen her şeyi anlarım", "İnce anlam farklarını ifade ederim", "Kaynakları özetleyip tutarlı sunarım"),
)

/** Dile özel yol haritası. */
fun langRoadmap(key: String, label: String): List<String> = when (key) {
    "ru" -> listOf(
        "Kiril alfabesi: 33 harfi oku ve yaz", "Vurgu ve ses kuralları (o→a, sert/yumuşak harfler)", "İlk 300 kelime (kart)",
        "Şimdiki zaman fiil çekimi (1. ve 2. grup)", "Altı hâl (padej): yalın, -i, -e, -de, -le, -den", "Fiil görünüşü: tamamlanmış / tamamlanmamış",
        "Hareket fiilleri (идти / ходить)", "1000 kelime + yavaş podcast", "Kısa öykü okuma (adapte metin)",
    )
    "ar" -> listOf(
        "Elifba: 28 harf, harfin baştaki/ortadaki/sondaki hâli", "Harekeler, şedde, tenvin; harekeli okuma", "Güneş ve ay harfleri",
        "Kök–kalıp sistemi (3 harfli kökler)", "Zamirler ve isim cümlesi", "Mazi ve muzari fiil çekimi", "En sık 500 kelime",
        "İdafe ve sıfat tamlaması", "Harekesiz kısa metin okuma",
    )
    "en" -> listOf(
        "Ders öncesi 5 cümle hazırlığı rutini", "En sık 2000 kelime", "Zamanlar: present / past / perfect farkı",
        "Konuşma kalıpları: fikir belirtme, katılma, itiraz", "Altyazılı dizi → İngilizce altyazı → altyazısız",
        "Haftada 2 kez 10 dk sesli kayıt ve dinleme", "İş İngilizcesi: e-posta ve toplantı dili", "B2: haber/makale okuma alışkanlığı",
    )
    "ot" -> listOf(
        "Arap harflerini tanı (Arapça adım 1)", "Türkçe ses değerleri: elif, vav, ye ile ünlüler", "Türkçe kelime okuma (ek ve kök ayrımı)",
        "Sık Arapça/Farsça kalıplar (tamlamalar)", "Matbu (nesih) kısa metin", "Gazete başlıkları ve kitap kapakları", "Rik'a yazıya giriş",
    )
    else -> listOf(
        "$label alfabesi ve telaffuz kuralları", "İlk 300 kelime (kart)", "Temel cümle yapısı ve şimdiki zaman",
        "Günlük kalıplar: tanışma, sipariş, yol sorma", "Geçmiş ve gelecek zaman", "1000 kelime + yavaş podcast", "Kısa metin okuma ve 1 dk konuşma kaydı",
    )
}

/* ---------------- Değerlendirme ---------------- */

data class MRow(
    val key: String,
    val label: String,
    val target: String,
    val result: String,
    val days: Int,
    /** 0..1; null = hedef yok / veri yok */
    val score: Double?,
    val prev: String? = null,
    val trend: Int = 0, // +1 iyileşti, -1 kötüleşti
)

data class CatReport(val cat: LifeCat, val rows: List<MRow>, val score: Int?, val note: String = "")

data class MonthReport(val ym: YearMonth, val cats: List<CatReport>) {
    val score: Int? get() = cats.mapNotNull { it.score }.takeIf { it.isNotEmpty() }?.average()?.toInt()
    val best get() = cats.filter { it.score != null }.maxByOrNull { it.score!! }
    val worst get() = cats.filter { it.score != null }.minByOrNull { it.score!! }
}

/** Ay içindeki tüm otomatik ve elle girilen değerler. */
class LifeInputs(
    val life: Map<LocalDate, Map<String, Double>>,
    val months: Map<String, Map<String, Double>>,
    val goals: List<LifeGoal>,
    val targets: Map<String, Double>,
    val off: Set<String>,
    val bodyDays: Map<LocalDate, BodyDay>,
    val sessions: List<Session>,
    val projects: List<Project>,
    val days: Map<LocalDate, DayDoc>,
    val habits: List<Habit>,
    val logs: LogIndex,
    val stds: List<Standard>,
    val sidx: StdIndex,
    val langLogs: List<LangLog>,
    val words: List<VocabCard>,
    val langs: List<LangDef>,
    val langCfg: (String) -> LangCfg,
    val stepGoal: Int,
    val weeks: Map<String, Week> = emptyMap(),
    val weights: List<WeightEntry> = emptyList(),
    val startKg: Double = 0.0,
    val targetKg: Double = 0.0,
    val kpiTargets: Map<String, Double> = emptyMap(),
    val split: Map<String, Double> = emptyMap(),
    val focus: Map<String, List<String>> = emptyMap(),
    val valueAdd: Map<String, Any?> = emptyMap(),
)

fun target(def: MetricDef, t: Map<String, Double>) = t[def.key] ?: def.target

/** Bir günün değerini çözer: elle girilen > otomatik. Yoksa null. */
fun dayValue(key: String, d: LocalDate, i: LifeInputs): Double? {
    val m = i.life[d].orEmpty()
    m[key]?.let { return it }
    return when (key) {
        // 44 KPI hızlı girişinde sorulanlar burada tekrar sorulmaz: oradan okunur.
        "energy" -> m["k_h_enerji"]?.let { (it / 2).coerceIn(1.0, 5.0) }
        "emotional" -> m["k_h_duygusal"]?.let { (it / 2).coerceIn(1.0, 5.0) }
        "mental" -> m["k_h_mental"]?.let { (it / 2).coerceIn(1.0, 5.0) }
        "unwind" -> m["k_s_kafa"]
        "morning" -> m["k_g_sabah"]
        "sleep_h" -> m["auto_sleep"]
        "steps" -> i.bodyDays[d]?.steps?.takeIf { it > 0 }?.toDouble()
        "deep" -> i.sessions.filter { it.kind == "deep" && it.date == d }.sumOf { it.minutes }.takeIf { it > 0 }?.toDouble()
        "hobby_min" -> {
            val hob = i.projects.filter { it.isHobby }.map { it.id }.toSet()
            i.sessions.filter { it.date == d && (it.kind == "practice" || it.projectId in hob) }.sumOf { it.minutes }.takeIf { it > 0 }?.toDouble()
        }
        "social" -> m["auto_social"]
        "unload" -> i.days[d]?.closing?.let { c -> if (c.good.isNotBlank() || c.bad.isNotBlank() || c.top.isNotBlank()) 1.0 else null }
        "planned" -> i.days[d]?.priority?.takeIf { it.isNotBlank() }?.let { 1.0 }
        "clean_ratio" -> m["clean"]?.let { c -> val t = m["meals"] ?: 3.0; if (t <= 0) null else (c / t * 100).coerceIn(0.0, 100.0) }
        "discipline" -> dayScore(d, i.habits, i.logs, i.stds, i.sidx).pct?.let { it * 100.0 }
        "active" -> {
            val st = dayValue("steps", d, i) ?: 0.0
            val am = m["active_min"] ?: 0.0
            val mv = i.bodyDays[d]?.moves?.isNotEmpty() == true
            if (st == 0.0 && am == 0.0 && !mv) null else if (st >= i.stepGoal || am >= 30 || mv) 100.0 else 0.0
        }
        else -> null
    }
}

private fun fmt(v: Double, unit: String): String {
    val n = if (v >= 100 || v == v.toLong().toDouble()) "%,d".format(v.toLong()).replace(',', '.') else "%.1f".format(v).replace('.', ',')
    return when (unit) {
        "", "%" -> if (unit == "%") "%$n" else n
        "₺" -> "$n ₺"
        else -> if (unit.startsWith("/")) "$n$unit" else "$n $unit"
    }
}

private fun hhmm(min: Double): String { val m = ((min % 1440) + 1440) % 1440; return "%02d:%02d".format((m / 60).toInt(), (m % 60).toInt()) }

private fun sd(v: List<Double>): Double? {
    if (v.size < 3) return null
    val a = v.average()
    return sqrt(v.sumOf { (it - a) * (it - a) } / v.size)
}

/** Saatler gece yarısını aşabilir (23:40 ve 00:20 yakın). 12:00 öncesini +24 saat say. */
private fun unwrapNight(v: List<Double>) = v.map { if (it < 12 * 60) it + 1440 else it }

/** Bir ölçütün ay sonucu: (değer, sonuç metni, veri günü, 0..1 puan). */
private fun evalMetric(def: MetricDef, dates: List<LocalDate>, ym: YearMonth, i: LifeInputs): Triple<Double?, String, Pair<Int, Double?>> {
    val t = target(def, i.targets)
    if (def.kind == MKind.MONTH) {
        val mm = i.months[ym.toString()].orEmpty()
        val v = if (def.key == "save_rate") {
            val inc = mm["income"]; val sav = mm["saved"]
            if (inc != null && inc > 0 && sav != null) sav / inc * 100 else null
        } else mm[def.key]
        val score = if (v == null || t <= 0 || def.eval == MEval.NONE) null else if (def.higherBetter) (v / t).coerceIn(0.0, 1.0) else if (v <= t) 1.0 else (t / v).coerceIn(0.0, 1.0)
        return Triple(v, v?.let { fmt(it, def.unit) } ?: "—", (if (v == null) 0 else 1) to score)
    }
    if (def.key == "sleep_sd") {
        val v = dates.mapNotNull { dayValue("sleep_h", it, i) }
        val s = sd(v)?.let { it * 60 }
        val score = s?.let { if (it <= t) 1.0 else (t / it).coerceIn(0.0, 1.0) }
        return Triple(s, s?.let { "±${it.toInt()} dk" } ?: "en az 3 gün", v.size to score)
    }
    val vals = dates.mapNotNull { d -> dayValue(def.key, d, i)?.let { d to it } }
    val n = vals.size
    if (n == 0) return Triple(null, "—", 0 to null)
    val xs = vals.map { it.second }
    return when (def.eval) {
        MEval.AVG -> {
            val a = xs.average()
            val score = if (t <= 0) null else if (def.higherBetter) (a / t).coerceIn(0.0, 1.0) else if (a <= t) 1.0 else (t / a).coerceIn(0.0, 1.0)
            Triple(a, fmt(a, def.unit), n to score)
        }
        MEval.RATE -> {
            val r = xs.count { it > 0 } * 100.0 / n
            Triple(r, "%${r.toInt()} (${xs.count { it > 0 }}/$n gün)", n to (if (t <= 0) null else (r / t).coerceIn(0.0, 1.0)))
        }
        MEval.SUM -> {
            val s = xs.sum()
            Triple(s, fmt(s, def.unit), n to (if (t <= 0) null else (s / t).coerceIn(0.0, 1.0)))
        }
        MEval.SD -> {
            val s = sd(unwrapNight(xs))
            val avg = unwrapNight(xs).average()
            val score = s?.let { if (it <= t) 1.0 else (t / it).coerceIn(0.0, 1.0) }
            Triple(s, (s?.let { "±${it.toInt()} dk" } ?: "en az 3 gün") + " · ort. ${hhmm(avg)}", n to score)
        }
        MEval.LIMIT -> {
            val ok = xs.count { it <= t }
            val r = ok * 100.0 / n
            Triple(r, "%${r.toInt()} gün limitte (ort. ${fmt(xs.average(), def.unit)})", n to (r / 100.0))
        }
        MEval.COUNT -> {
            val c = xs.count { it > 0 }.toDouble()
            Triple(c, fmt(c, "gün"), n to (if (c <= t) 1.0 else (t / c).coerceIn(0.0, 1.0)))
        }
        MEval.NONE -> Triple(xs.average(), "ort. " + fmt(xs.average(), def.unit), n to null)
    }
}

private fun targetText(def: MetricDef, t: Double): String = when {
    def.eval == MEval.NONE -> ""
    t <= 0 -> "hedef yok"
    def.eval == MEval.RATE -> "%${t.toInt()} gün"
    def.eval == MEval.SD -> if (def.unit.startsWith("dk")) "±${t.toInt()} dk" else "±${(t * 60).toInt()} dk"
    def.eval == MEval.LIMIT -> "≤ " + fmt(t, def.unit) + "/gün"
    def.eval == MEval.COUNT -> "≤ " + fmt(t, "gün")
    def.eval == MEval.SUM -> fmt(t, def.unit) + "/ay"
    def.higherBetter -> "≥ " + fmt(t, def.unit)
    else -> "≤ " + fmt(t, def.unit)
}

fun monthDates(ym: YearMonth, today: LocalDate): List<LocalDate> {
    val end = minOf(ym.atEndOfMonth(), today)
    return generateSequence(ym.atDay(1)) { it.plusDays(1) }.takeWhile { !it.isAfter(end) }.toList()
}

fun monthReport(ym: YearMonth, today: LocalDate, i: LifeInputs): MonthReport {
    val dates = monthDates(ym, today)
    val prevDates = monthDates(ym.minusMonths(1), today)
    val cats = LIFE_CATS.filter { it.key !in i.off }.map { cat ->
        when (cat.key) {
            "career", "assets" -> goalReport(cat, ym, i)
            "lang" -> langReport(cat, ym, dates, prevDates, i)
            else -> {
                val rows = cat.metrics.filter { it.eval != MEval.NONE }.map { def ->
                    val (v, txt, ds) = evalMetric(def, dates, ym, i)
                    val (pv, ptxt, _) = evalMetric(def, prevDates, ym.minusMonths(1), i)
                    val better = if (v == null || pv == null || v == pv) 0 else {
                        val up = v > pv
                        val good = if (def.eval == MEval.SD || def.eval == MEval.COUNT) !up else if (def.eval == MEval.LIMIT) up else up == def.higherBetter
                        if (good) 1 else -1
                    }
                    MRow(def.key, def.label, targetText(def, target(def, i.targets)), txt, ds.first, ds.second, ptxt.takeIf { pv != null }, better)
                }
                val all = rows + if (cat.goalGroups.isNotEmpty()) goalReport(cat, ym, i).rows else emptyList()
                val scored = all.mapNotNull { it.score }
                CatReport(cat, all, if (scored.isEmpty()) null else (scored.average() * 100).toInt())
            }
        }
    }
    return MonthReport(ym, cats)
}

private fun goalReport(cat: LifeCat, ym: YearMonth, i: LifeInputs): CatReport {
    val key = ym.toString()
    val prevKey = ym.minusMonths(1).toString()
    val gs = i.goals.filter { it.cat == cat.key && !it.archived }
    val rows = gs.map { g ->
        val v = g.valueAt(key)
        val pv = g.valueAt(prevKey)
        val group = cat.goalGroups.firstOrNull { it.first == g.group }?.second ?: ""
        val score = if (v == null || g.target <= 0) null else (v / g.target).coerceIn(0.0, 1.0)
        MRow(
            g.id, "${g.title} · $group",
            fmt(g.target, g.unit) + (g.deadline?.let { " · ${it.monthValue}/${it.year}" } ?: ""),
            v?.let { fmt(it, g.unit) + " (%${((score ?: 0.0) * 100).toInt()})" } ?: "bu ay girilmedi",
            if (g.progress.containsKey(key)) 1 else 0, score,
            pv?.let { fmt(it, g.unit) }, if (v != null && pv != null) (if (v > pv) 1 else if (v < pv) -1 else 0) else 0,
        )
    }
    val scored = rows.mapNotNull { it.score }
    return CatReport(cat, rows, if (scored.isEmpty()) null else (scored.average() * 100).toInt(), if (gs.isEmpty()) "Henüz hedef yok" else "")
}

private fun langReport(cat: LifeCat, ym: YearMonth, dates: List<LocalDate>, prev: List<LocalDate>, i: LifeInputs): CatReport {
    val rows = i.langs.filter { i.langCfg(it.key).active || i.langLogs.any { l -> l.lang == it.key && l.date in dates } }.flatMap { def ->
        val cfg = i.langCfg(def.key)
        val logs = i.langLogs.filter { it.lang == def.key && it.date in dates }
        val plogs = i.langLogs.filter { it.lang == def.key && it.date in prev }
        val min = logs.sumOf { it.minutes }
        val pmin = plogs.sumOf { it.minutes }
        val goal = cfg.goalMin * dates.size
        val activeDays = logs.map { it.date }.toSet().size
        val newWords = i.words.count { it.lang == def.key && it.createdAt in dates }
        val skills = logs.groupBy { skillOf(it.kind) }.mapValues { (_, l) -> l.sumOf { it.minutes } }.entries.sortedByDescending { it.value }
            .joinToString(", ") { "${it.key} ${it.value}" }
        listOf(
            MRow("${def.key}_min", "${def.flag} ${def.label} · süre", "${cfg.goalMin} dk/gün", "$min dk", activeDays,
                if (goal == 0) null else (min.toDouble() / goal).coerceIn(0.0, 1.0), "$pmin dk", if (min > pmin) 1 else if (min < pmin) -1 else 0),
            MRow("${def.key}_days", "${def.flag} ${def.label} · aktif gün", "%80 gün", "%${if (dates.isEmpty()) 0 else activeDays * 100 / dates.size} ($activeDays/${dates.size})", activeDays,
                if (dates.isEmpty()) null else (activeDays.toDouble() / dates.size / 0.8).coerceIn(0.0, 1.0)),
            MRow("${def.key}_words", "${def.flag} ${def.label} · yeni kelime", "${cfg.goalWords * 20}/ay", "$newWords", newWords,
                if (cfg.goalWords <= 0) null else (newWords.toDouble() / (cfg.goalWords * 20)).coerceIn(0.0, 1.0)),
        ) + if (skills.isNotBlank()) listOf(MRow("${def.key}_skills", "${def.flag} beceri dağılımı (dk)", "", skills, activeDays, null)) else emptyList()
    }
    val scored = rows.mapNotNull { it.score }
    return CatReport(cat, rows, if (scored.isEmpty()) null else (scored.average() * 100).toInt())
}

/** Raporu paylaşılabilir Markdown tabloya çevirir. */
fun MonthReport.markdown(): String = buildString {
    val ay = ym.month.getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.forLanguageTag("tr")).replaceFirstChar { it.titlecase() }
    append("# Gelisio aylık karne · $ay ${ym.year}\n\n")
    score?.let { append("**Genel puan: $it/100**\n\n") }
    cats.forEach { c ->
        append("## ${c.cat.emoji} ${c.cat.title}").append(c.score?.let { " · $it/100" } ?: "").append("\n\n")
        if (c.rows.isEmpty()) { append(c.note.ifBlank { "Veri yok" }).append("\n\n"); return@forEach }
        append("| Ölçüt | Hedef | Sonuç | Gün | Durum |\n|---|---|---|---|---|\n")
        c.rows.forEach { r -> append("| ${r.label} | ${r.target} | ${r.result} | ${r.days} | ${status(r.score)} |\n") }
        append('\n')
    }
}

fun status(score: Double?): String = when {
    score == null -> "—"
    score >= 0.9 -> "✅"
    score >= 0.6 -> "🟡"
    else -> "🔴"
}
