package com.omeronur.gelisio.data

import java.time.LocalDate

/**
 * 13 haftalık Rusça + İngilizce planı (30 Ara 2026 – 30 Mar 2027). Her haftaya pazar tanıtım kaydı eklenir.
 * Plan metni sabit; tamamlanan maddeler users/{uid}/settings/app → "studyPlanDone" listesinde tutulur.
 */
object StudyPlan {
    const val KEY = "studyPlanDone"
    val START: LocalDate = LocalDate.of(2026, 12, 30)

    data class Item(val id: String, val lang: String, val text: String)
    data class Week(val n: Int, val items: List<Item>) {
        val from: LocalDate get() = START.plusDays(7L * (n - 1))
        val to: LocalDate get() = from.plusDays(6)
        fun of(lang: String) = items.filter { it.lang == lang }
    }
    data class Phase(val n: Int, val title: String, val span: String, val focus: String, val ruTitle: String, val enTitle: String, val weeks: List<Week>)

    private fun w(n: Int, ru: List<String>, en: List<String>) = Week(
        n, ru.mapIndexed { k, t -> Item("w${n}ru${k + 1}", "ru", t) } + Item("w${n}rec", "ru", REC) + en.mapIndexed { k, t -> Item("w${n}en${k + 1}", "en", t) },
    )

    private const val REC = "Pazar: tanıtım kaydı al, takılmadan kaç saniye konuştuğunu not et."

    val PHASES = listOf(
        Phase(
            1, "Temel kurulum ve kimlik inşası", "1–4. hafta · Ocak sonu",
            "Günlük iletişim + \"Marka Geliştirme Uzmanı & AI Geliştiricisi\" kimliğini iki dilde tanıtma.",
            "Kurs + Busuu A1", "Busuu + MarTech temeli",
            listOf(
                w(1, listOf(
                    "Busuu A1'in ilk yarısını bitir.",
                    "Selamlaşma, tanışma ve \"Kayseri'de marka geliştirme uzmanıyım\" kalıplarını ezberle.",
                    "Yazma/konuşma: 5 cümlelik tanıtımını yaz ve Busuu topluluğuna gönder.",
                ), listOf(
                    "Busuu'da seviyene göre başla.",
                    "Kendini tanıtma, meslekler ve temel iş ortamı kelimelerini tamamla.",
                )),
                w(2, listOf(
                    "Busuu A1'i tamamen bitir.",
                    "Şimdiki/geçmiş zaman çekimleri ve günlük ihtiyaçlar (otel, restoran, yol tarifi) diyaloglarını çalış.",
                    "Dinleme: günde 20 dk başlangıç seviyesi Rusça diyalog gölgeleme (shadowing).",
                    "italki: Kazak ya da Özbek hocayla ilk 2 dersi yap (bundan sonra haftada en az 2).",
                ), listOf(
                    "Günlük rutinler, saatler, toplantı randevusu alma/verme ve tarih kalıplarını bitir.",
                )),
                w(3, listOf(
                    "Kursta işlenen konuyu Busuu'da tekrar et; kursun önüne geçme.",
                    "İsmin 6 haline (падежи) giriş yap.",
                    "Geliştirdiğin B2B AI yazılımının ne işe yaradığını anlatan 1 dakikalık basit metni ezberle.",
                ), listOf(
                    "Busuu İş İngilizcesi (Business English) modülüne geç.",
                    "Marka geliştirme ve yazılım terimlerini (SaaS, B2B, Brand, AI, ROI) İngilizce cümle içinde kullan.",
                )),
                w(4, listOf(
                    "1 dakikalık tanıtımı italki'de bakmadan anlat; düzeltmeleri kartlara ekle.",
                    "Kelime kartlarında 300 cümleye ulaş.",
                    "Kontrol (26 Ocak): 1 dakikalık tanıtım akıcı mı, en az 6 italki dersi yapıldı mı?",
                ), listOf(
                    "Haftada 3 × 15 dk iş İngilizcesi dinle (BBC Learning English ya da podcast).",
                    "Kendini 1 dakikada İngilizce tanıt ve kaydet.",
                )),
            ),
        ),
        Phase(
            2, "Teknopark açılışı, italki ve ürün sunumu", "5–8. hafta · Şubat sonu",
            "Teknopark ofisine geçiş, italki konuşma dersleri ve ticari görüşme kalıpları.",
            "Kurs + italki", "Business English + demo",
            listOf(
                w(5, listOf(
                    "Fiil görünüşleri (НСВ/СВ) konusunu bitir (süreç vs. sonuç).",
                    "Fiyatlandırma, abonelik modeli (подписка) ve iş birliği kelimelerini ezberle.",
                ), listOf(
                    "İş e-postası yazma (demo daveti, teklif gönderme, toplantı özeti) ünitelerini bitir.",
                    "Yazılımının 1 dakikalık İngilizce \"elevator pitch\" metnini hazırla.",
                )),
                w(6, listOf(
                    "Teknopark ofisi + italki: derslerde marka ve yazılım vizyonunu anlat.",
                    "italki'yi haftada 3 derse çıkar.",
                ), listOf(
                    "Toplantıda sunum yapma, ürün avantajlarını anlatma ve soru cevaplama kalıplarını çalış.",
                    "Haftada 1 gün italki'de İngilizce demo sunumu provası ekle.",
                )),
                w(7, listOf(
                    "Kursla birlikte Busuu A2'de ilerle.",
                    "italki'de \"yazılım demosu gösterme, müşteri ihtiyacını anlama, pilot çalışma teklif etme\" senaryolarını oyna.",
                ), listOf(
                    "Müzakere (Negotiations) modülünü bitir.",
                    "Lisanslama, entegrasyon, veri güvenliği ve sözleşme terimlerini öğren.",
                )),
                w(8, listOf(
                    "Tanıtımı 3 dakikaya çıkar ve italki'de kesintisiz anlat.",
                    "İlk 10 soru-cevabı (fiyat, süre, entegrasyon, pilot, destek) yaz ve ezberle.",
                    "Kontrol (23 Şubat): 3 dakikalık tanıtım ve 10 cevap hazır mı?",
                ), listOf(
                    "3 dakikalık İngilizce demo provası yap (italki).",
                    "Sık sorulan 10 soruya İngilizce cevap yaz.",
                )),
            ),
        ),
        Phase(
            3, "KTO heyet simülasyonu ve akıcılık", "9–13. hafta · Mart sonu",
            "Türk Dünyası heyetleriyle B2B görüşme simülasyonu ve sosyal sohbet (small talk).",
            "Kurs + italki yoğun pratik", "Uluslararası B2B pratiği",
            listOf(
                w(9, listOf(
                    "Bağlaçlarla (çünkü, bu yüzden, eğer, rağmen) uzun ve ikna edici cümleler kur.",
                    "Kazakistan (Astana Hub) ve Özbekistan (IT Park) ekosistemlerinin Rusça haberlerini dinle.",
                ), listOf(
                    "Fuar ve networking sohbetleri (small talk) ünitesini tamamla.",
                    "Uluslararası müşterilerle kartvizit değişimi ve takip (follow-up) diyaloglarını çalış.",
                )),
                w(10, listOf(
                    "Misafir ağırlama sohbetlerini (Kayseri gastronomisi, Erciyes, Teknopark turu) ezberle.",
                    "italki hocanla baştan sona 30 dk kesintisiz KTO B2B görüşme provası yap.",
                ), listOf(
                    "Yazılımın 3 dakikalık İngilizce tanıtımını ve SSS cevaplarını akıcı hale getir.",
                )),
                w(11, listOf(
                    "Soru-cevabı 20'ye çıkar.",
                    "Tanıtımı 5 dakikaya çıkar.",
                ), listOf(
                    "5 dakikalık İngilizce small talk provası yap.",
                )),
                w(12, listOf(
                    "İkinci 30 dk tam görüşme provası (farklı senaryo ya da hoca).",
                    "Soru-cevabı 30'a tamamla.",
                ), listOf(
                    "İngilizce e-posta şablonlarını (takip, teklif, toplantı özeti) son hâline getir.",
                )),
                w(13, listOf(
                    "Büyük tekrar ve özgüven haftası: yeni gramer öğrenme.",
                    "Ezberlediğin tüm sunum ve diyalogları yüksek sesle tekrar et.",
                    "Son italki derslerinde beklenmedik ticari sorulara hızlı cevap verme pratiği yap.",
                ), listOf(
                    "Tüm iş İngilizcesi kalıplarını, e-posta şablonlarını ve tanıtım konuşmanı son kez gözden geçir.",
                )),
            ),
        ),
    )
    val WEEKS: List<Week> = PHASES.flatMap { it.weeks }
    val ALL: List<Item> = WEEKS.flatMap { it.items }

    /** Tarihin düştüğü hafta (1–13); plan öncesi null, sonrası 14. */
    fun weekNo(d: LocalDate): Int? {
        if (d.isBefore(START)) return null
        return (java.time.temporal.ChronoUnit.DAYS.between(START, d) / 7 + 1).toInt().coerceAtMost(WEEKS.size + 1)
    }
    fun current(d: LocalDate): Week? = weekNo(d)?.let { n -> WEEKS.getOrNull(n - 1) }
    fun phaseOf(week: Int) = PHASES.first { p -> p.weeks.any { it.n == week } }

    fun done(settings: Map<String, Any?>): Set<String> = (settings[KEY] as? List<*>)?.mapNotNull { it as? String }?.toSet().orEmpty()
    fun toggle(settings: Map<String, Any?>, id: String) {
        val cur = done(settings)
        Store.setSetting(KEY, (if (id in cur) cur - id else cur + id).sorted())
    }
    /** Geride kalan (bitmemiş, haftası geçmiş) madde sayısı. */
    fun overdue(settings: Map<String, Any?>, d: LocalDate): Int {
        val n = weekNo(d) ?: return 0
        val dn = done(settings)
        return WEEKS.filter { it.n < n }.sumOf { w -> w.items.count { it.id !in dn } }
    }
}
