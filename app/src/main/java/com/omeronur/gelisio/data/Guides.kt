package com.omeronur.gelisio.data

import java.time.LocalDate

/*
 * Kullanıcının kendi belgelerinden aktarılan içerik:
 *  - "Kombin ve Bakım Rehberi" (16 Kas 2026)
 *  - "Kilo Verme Planı (Detaylı, Kanıt Destekli): 82 kg → 68 kg"
 * Tablolar burada sabit veri olarak durur; standart tohumları (seed) ilk açılışta bir kez Firestore'a yazılır.
 */

data class Outfit(val top: String, val bottom: String, val shoes: String, val place: String = "")

object StyleGuide {
    const val goal = "Stil ve bakım puanını 5'ten 8'e çıkarmak."
    const val palette = "Haki/koyu yeşil, bordo, lacivert, siyah, beyaz"
    const val rotationRule = "Aynı kombini 2 hafta içinde tekrar giyme. Aynı kazağı farklı pantolonla giymek farklı görünüm sayılır."

    val winter = listOf(
        Outfit("Koyu yeşil gömlek (önü açık) + bordo kazak", "Siyah pantolon", "Siyah bot", "Hedef görünüm, her yer"),
        Outfit("Lacivert kazak + beyaz gömlek (yaka dışarıda)", "Kot", "Beyaz spor", "İş, toplantı"),
        Outfit("Bordo kazak", "Kot", "Beyaz spor", "Gündelik"),
        Outfit("Siyah gömlek (önü açık) + lacivert kazak", "Siyah pantolon", "Siyah bot", "Akşam"),
        Outfit("Beyaz gömlek", "Koyu yeşil kot", "Siyah bot", "Gündelik, şık"),
        Outfit("Koyu yeşil gömlek (önü açık) + siyah tişört", "Kot", "Beyaz spor", "Rahat gündelik"),
    )

    val summer = listOf(
        Outfit("Koyu yeşil polo", "Kot", "Beyaz spor"),
        Outfit("Lacivert polo", "Siyah pantolon (polo içeride + kemer)", "Beyaz spor"),
        Outfit("Siyah polo", "Kot", "Beyaz spor"),
        Outfit("Açık mavi polo", "Koyu kot veya siyah pantolon", "Beyaz spor"),
        Outfit("Siyah veya koyu yeşil tişört", "Kot", "Beyaz spor"),
        Outfit("Koyu yeşil gömlek (önü açık) + siyah tişört", "Kot", "Beyaz spor"),
    )

    fun list(season: String) = if (season == "summer") summer else winter

    val rules = listOf(
        "Bisiklet yaka tişört" to "Dışarıda. Boyu fermuarın ortasında bitsin.",
        "Polo" to "Kotla dışarıda, kumaş pantolonla içeride + kemer.",
        "Gömlek" to "Önü açıksa dışarıda, düğmeliyse kumaş pantolonla içeride.",
        "Kemer" to "Ayakkabıyla aynı renk: siyah botla siyah, kahverengi saatle kahverengi.",
        "Beyaz spor ayakkabı" to "Her zaman temiz.",
        "Kıyafet" to "Temiz, ütülü, tüysüz. Bol parçalar terziye.",
    )

    const val offStyleMethod = "Renkli ya da rahat parçayı koyu ve sade bir altla dengele. Yüze yakın renkli parçanın altından beyaz yaka çıkar, ya da üstüne önü açık koyu bir gömlek giy."

    data class OffPiece(val piece: String, val combo: String, val shoes: String, val note: String)

    val offStyle = listOf(
        OffPiece("Beyaz sweatshirt", "+ siyah pantolon", "Beyaz spor", "Minimal ve temiz, stile en yakın sweatshirt"),
        OffPiece("Açık mavi sweatshirt", "+ beyaz gömlek yakası + koyu kot", "Beyaz spor", "Yaka sweatshirt'ü şıklaştırır"),
        OffPiece("Yeşil sweatshirt", "+ kot", "Beyaz spor", "Kış: üstüne siyah mont"),
        OffPiece("Pembe sweatshirt", "+ siyah pantolon", "Beyaz spor", "Yüzdeki kızarıklığı öne çıkarabilir, aynada kontrol et"),
        OffPiece("Siyah sweat", "+ koyu yeşil kot", "Siyah bot", "Koyu, sade, akşam için olur"),
        OffPiece("Lila tişört", "+ siyah gömlek (önü açık) + kot", "Beyaz spor", "Gömlek rengi sakinleştirir"),
        OffPiece("Yazılı tişört", "+ koyu yeşil gömlek (önü açık) + kot", "Beyaz spor", "Gömlek yazıyı kısmen kapatır"),
        OffPiece("Sarı kazak", "+ beyaz gömlek yakası + koyu kot", "Beyaz spor", "Sadece beyaz yakayla; yoksa evde"),
        OffPiece("Spor ayakkabı", "Sweatshirt + kot", "—", "Sadece spor ve rahat günler"),
    )

    val bottoms = listOf("Siyah pantolon", "Kot", "Koyu yeşil kot")

    /** Karışım tablosu: üst → [siyah pantolon, kot, koyu yeşil kot] uyumu + ayakkabı + not. */
    data class Mix(val top: String, val ok: List<Boolean>, val shoes: String, val note: String = "")

    val mix = listOf(
        Mix("Bordo kazak", listOf(true, true, false), "Siyah bot / beyaz spor"),
        Mix("Lacivert kazak", listOf(true, true, true), "Siyah bot / beyaz spor"),
        Mix("Koyu yeşil gömlek (açık)", listOf(true, true, false), "Siyah bot / beyaz spor"),
        Mix("Siyah gömlek (açık)", listOf(true, true, true), "Siyah bot"),
        Mix("Beyaz gömlek", listOf(true, true, true), "Siyah bot / beyaz spor"),
        Mix("Beyaz sweatshirt", listOf(true, true, true), "Beyaz spor"),
        Mix("Açık mavi sweatshirt", listOf(true, true, false), "Beyaz spor"),
        Mix("Yeşil sweatshirt", listOf(true, true, false), "Beyaz spor"),
        Mix("Pembe sweatshirt", listOf(true, true, false), "Beyaz spor"),
        Mix("Siyah sweat", listOf(false, true, true), "Siyah bot / beyaz spor"),
        Mix("Sarı kazak", listOf(false, true, false), "Beyaz spor"),
        Mix("Siyah / koyu yeşil / lacivert polo", listOf(true, true, true), "Beyaz spor", "Koyu yeşil kotla sadece siyah ve lacivert polo"),
        Mix("Açık mavi polo", listOf(true, true, false), "Beyaz spor"),
        Mix("Siyah / koyu yeşil tişört", listOf(true, true, true), "Beyaz spor", "Koyu yeşil kotla sadece siyah tişört"),
        Mix("Lila / yazılı tişört", listOf(false, true, false), "Beyaz spor"),
    )

    const val mixRule = "Aynı rengi üstte ve altta yan yana koyma: koyu yeşil üst + koyu yeşil kot olmaz. Tamamen siyah kombin (siyah gömlek + siyah pantolon) ancak arada lacivert ya da beyaz bir katman varsa olur."

    data class ShopItem(val id: String, val name: String, val priority: String)

    val shopping = listOf(
        ShopItem("trimmer", "Trimmer tarakları: 6 mm ve 8 mm", "Yüksek"),
        ShopItem("moist", "Parfümsüz, alkolsüz nemlendirici", "Yüksek"),
        ShopItem("pants", "Antrasit kumaş pantolon", "Orta"),
        ShopItem("belt", "Kahverengi deri kemer", "Orta"),
        ShopItem("deo", "Alüminyumsuz deodorant", "Orta"),
        ShopItem("shaver", "Folyolu elektrikli tıraş makinesi", "Orta"),
        ShopItem("powder", "Toz şekillendirici (gerekirse)", "Düşük"),
    )

    val health = listOf(
        "Saat" to "Fistül olmayan kola",
        "Parfüm" to "Kıyafete ve boyna; fistül bölgesine asla",
        "Deodorant" to "Alüminyumsuz veya nefroloji ekibine danış",
        "Tıraş ve kontur" to "Seans olmayan günler (Pzt, Çar, Cum)",
        "Kesik, uzun kanama, tahriş" to "Diyaliz ekibine bildir",
    )
}

object BodyGuide {
    const val disclaimer = "Plan bir tanı ya da bireysel tıbbi tavsiye değil; ilaç, doz ve tahlil kararları hekimindir. Diyaliz ve tiroid nedeniyle hedefleri nefroloji ve endokrin ekibinle doğrula."

    val summary = listOf(
        "Kalori alımı" to "1700–1750 kcal/gün",
        "Kalori açığı" to "~700 kcal/gün (hareket planı tutarsa)",
        "Hız" to "0,6–0,75 kg/hafta",
        "Süre" to "4. ay sonu 70–71 kg; 68 kg ≈ 4,5–5. ay",
        "Protein" to "130–150 g/gün (≈1,6–1,8 g/kg)",
        "Yağ" to "~55–60 g/gün (altına inme)",
        "Karbonhidrat" to "~160–170 g/gün",
        "Direnç antrenmanı" to "2–3 gün/hafta, tam vücut",
        "Adım" to "8–10 bin/gün (6–7 binle başla)",
        "Uyku" to "7+ saat",
        "Boşta kalma bütçesi" to "200 kcal/gün + serbest bölge",
    )

    const val movementWarning = "Hareket planı tutmazsa gerçek harcama ~2105'te kalır; açık ~400 kcal'e, hız ~0,35 kg/haftaya düşer. Planın hızı hareket bileşenine bağlı."

    val day = listOf(
        Triple("Kahvaltı", "3 yumurta, 40 g peynir, domates-salatalık, 1 dilim ekmek", "~450 kcal · 30 g protein"),
        Triple("Öğle", "Aile yemeği + tabak kuralı", "550–600 kcal · 35–40 g"),
        Triple("Ara öğün", "Boşta kalma bütçesinden seç", "~200 kcal · 15–25 g"),
        Triple("Akşam", "Aile yemeği + tabak kuralı", "500–550 kcal · 35–40 g"),
    )

    val plate = listOf(
        "½ tabak" to "Sebze/salata — önce bunu ye",
        "¼ tabak" to "Protein — et, tavuk, balık, yumurta, baklagil",
        "¼ tabak" to "Karbonhidrat — makarna, pilav, ekmek, patates burada biter",
    )

    val portions = listOf(
        "Makarna (pişmiş)" to "~150 g (1 kepçe). İkinci tabak yok; yanına protein + salata",
        "Ekmek" to "1 dilim. Öğün başına en fazla 1; ekmek sepeti sofradan kalksın",
        "Pilav/bulgur" to "4–5 yemek kaşığı. Makarna ile aynı öğünde ikisi birden olmaz",
        "Börek/hamur işi" to "1 küçük dilim. Haftada en fazla 1–2",
    )

    val family = listOf(
        "Etli/sebzeli tencere yemeği" to "Normal ye, karbonhidrat ¼ tabak, yoğurt ekle",
        "Makarna günü" to "1 kepçe + 2 haşlanmış yumurta / ton balığı / 200 g yoğurt + büyük salata, ekmek yok",
        "Çorba günü" to "Çorba + yanına yumurta/peynir/tavuk, 1 dilim ekmek",
        "Kızartma/hamur günü" to "Küçük porsiyon + salata. Ertesi gün normal devam et, aç kalarak telafi etme",
    )

    val adherence = listOf(
        "Tabağı mutfakta hazırla, tencere sofrada olmasın",
        "Haftada 21 öğünün 17'si planda (%80); mükemmeliyet bekleme",
        "Kiloyu değil davranışı takip et: protein, adım, porsiyon",
        "Aileye tek cümle: \"Yemeğin aynısını yiyorum, porsiyonu küçültüyorum\"",
    )

    data class Snack(val id: String, val name: String, val portion: String, val kcal: Int, val note: String = "")

    val tier0 = listOf(
        Snack("cuc", "Salatalık", "1–2 büyük", 0, "Limon/sirke/az tuz"),
        Snack("tom", "Domates", "2–3 orta", 0, "Sosuz"),
        Snack("car", "Havuç çubuğu", "150 g", 0, "Çiğnemesi uzun sürer"),
        Snack("grn", "Marul, roka, maydanoz", "Serbest", 0),
        Snack("pic", "Turşu", "1 porsiyon", 0, "Tuzlu; fazlası su tutar"),
        Snack("tea", "Sade çay, bitki çayı, şekersiz kahve", "Serbest", 0, "Kafeini öğleden sonra erken kes"),
        Snack("sod", "Soda, gazlı su, limonlu su", "Serbest", 0),
        Snack("gum", "Şekersiz sakız", "Serbest", 0),
    )

    val tier1 = listOf(
        Snack("egg", "Haşlanmış yumurta", "2 adet", 150, "12 g protein"),
        Snack("yog", "Süzme yoğurt", "150 g", 100, "13–15 g protein"),
        Snack("lor", "Lor peyniri", "100 g", 95, "~11 g protein"),
        Snack("tun", "Ton balığı (suda)", "80 g kutu", 90, "~20 g protein"),
        Snack("ayr", "Ayran", "200 ml", 75, "5–6 g protein"),
        Snack("fru", "Elma / portakal / 2 mandalina", "1 orta", 80),
        Snack("str", "Çilek", "150 g", 50),
        Snack("pop", "Patlamış mısır (yağsız)", "3 su bardağı", 95),
        Snack("chk", "Haşlanmış nohut", "½ su bardağı", 130, "~7 g protein"),
        Snack("alm", "Çiğ badem", "10 adet", 70),
        Snack("haz", "Çiğ fındık", "15 adet", 125),
        Snack("sou", "Ev yapımı sebze/mercimek çorbası", "1 kase", 125),
    )

    val notFree = listOf(
        "Zeytin" to "10 adet ~40–50 kcal; günde 10 adet",
        "Peynir" to "30 g beyaz peynir ~80 kcal; kahvaltıda 40 g, atıştırmalık değil",
        "Kuru yemiş" to "28 g ~160–180 kcal; yalnızca önceden sayılmış porsiyon",
        "Ekmek banmak" to "Yağ + ekmek ~200 kcal; yemek başına 1 dilim",
        "Zeytinyağı" to "1 yemek kaşığı ≈ 120 kcal; yemekte 1 kaşık",
        "Salataya eklenen sos" to "Yağ + peynir + zeytin salatayı 400 kcal yapar; ölçerek ekle",
    )

    val protocol = listOf(
        "Anı etiketle: saat, yer, ne hissediyorum (can sıkıntısı, stres, gerçek açlık).",
        "300–400 ml su iç ve yerinden kalk: yürüyüş, ev işi, merdiven. 10 dakika.",
        "Hâlâ istiyorsan sor: \"Yumurta veya yoğurt yemeye razı mıyım?\"",
        "Evet → gerçek açlık olasılığı yüksek: Kademe 1'den birini porsiyonla ye.",
        "Hayır → sadece canın çekti: Kademe 0 ya da çay + diş fırçala.",
        "Bütçe bittiyse sadece Kademe 0. Yarın bütçe yenilenir.",
    )

    val environment = listOf(
        "Hazır yap" to "Pazar: 6 yumurta haşla, salatalık/havuç doğra, 4 kutu ton balığı, süzme yoğurt, bir tencere sebze çorbası",
        "Görünür yap" to "Buzdolabının göz hizasında yıkanmış-doğranmış salatalık/havuç/domates",
        "Gizle" to "Paketli abur cubur evde olmasın; çıkarılamıyorsa opak kapalı kutu, üst raf",
        "Bağlamı değiştir" to "Ekran karşısında değil masada tabakla ye; boşta kalma yerini değiştir",
        "Porsiyonla" to "Atıştırmalığı pakete değil tabağa/kaba koy",
    )

    val strength = listOf(
        "Squat" to "Goblet squat veya sandalyeye otur-kalk",
        "İtme" to "Eğimli şınav (eller yüksekte)",
        "Çekme" to "Lastik/dumbbell ile row",
        "Menteşe" to "Romanian deadlift, hafif ağırlık",
        "Karın" to "Plank, 20–40 sn",
    )
    const val strengthNote = "Tam vücut, 2–3 set × 8–12 tekrar, zorlayıcı ama formu bozmadan. Haftada 2 gün, 2. haftadan itibaren; ilk seanslarda formu bir antrenörden ya da güvenilir videodan öğren."

    val tracking = listOf(
        "Tartı" to "Haftada 1–2 kez, hep aynı koşulda; hafta ortalamasına bak",
        "2–3 hafta sabit" to "Önce kayıt ve porsiyonu tartıyla doğrula; sonra kaloriyi 100–150 düşür ya da adımı artır",
        "Alt sınır" to "Kalori 1500'ün altına inmez",
        ">1 kg/hafta, 3+ hafta" to "Kaloriyi 100–200 artır; kas ve safra riski",
        "<0,3 kg/hafta, 3+ hafta" to "Açığı 100–150 kcal büyüt",
        "12 hafta sonra" to "Bel çevresi ve güç performansını da değerlendir",
    )

    val thyroid = listOf(
        "Güncel tahlil yoksa önce yaptır (TSH, serbest T3/T4; doktorun isteğine göre antikorlar).",
        "İlaç dozuna ve zamanına kendi başına dokunma; doz endokrinoloğun işi.",
        "Kilo vermek için tiroid ilacı veya hormonu kullanma.",
        "8–12 hafta sonra, kilo azaldıktan sonra tahlili doktorunla yeniden değerlendir.",
    )

    val doctor = listOf(
        "Çarpıntı, titreme, aşırı terleme, ısıya tahammülsüzlük, ishal" to "Tiroid fazlalığı belirtisi olabilir",
        "Aşırı yorgunluk, üşüme, kabızlık, soluk cilt" to "Tiroid yetersizliği belirtisi olabilir",
        "Boyunda şişlik veya yutma güçlüğü" to "Tiroid değerlendirmesi",
        "Sağ üst karın ağrısı, bulantı" to "Safra taşı belirtisi olabilir",
        "Baş dönmesi, bayılma hissi, çok düşük enerji" to "Açık çok büyük veya başka neden",
        "Plana rağmen aşırı iştah artışı" to "Tahlil kontrolü",
    )

    /** Haftalık kontrol listesi: metrik → (etiket, haftalık hedef gün). strength hedefi planlı gün sayısıdır. */
    val weekly = listOf(
        Triple("protein", "Protein ≥130 g", 5),
        Triple("steps", "Adım hedefi", 5),
        Triple("strength", "Direnç antrenmanı", 2),
        Triple("sleep", "Uyku ≥7 saat", 5),
        Triple("portion", "Porsiyon / ekmek-makarna sınırı", 6),
    )
}

/** Tohum standartlar. Belge kimlikleri sabit: iki cihaz aynı anda tohumlasa bile çift kayıt olmaz. */
object Seeds {
    private val all = (1..7).toList()
    private val nonSession = listOf(1, 3, 5) // Kombin rehberi: tıraş ve kontur seans olmayan günler (Pzt, Çar, Cum)

    fun body(p: Profile): List<Standard> = listOf(
        Standard("seed_b_breakfast", "Kahvaltı sabit: 3 yumurta + 40 g peynir + sebze + 1 dilim ekmek", "Günün ilk 30 g proteini; karar yorgunluğu yok.", Area.BODY, days = all, time = "09:00", source = "kilo", order = 1),
        Standard("seed_b_portion", "Tabak kuralı: ½ sebze · ¼ protein · ¼ karbonhidrat", "Tabağı mutfakta hazırla, tencere sofraya gelmez. Ekmek 1 dilim, makarna 1 kepçe.", Area.BODY, days = all, time = "20:00", metric = "portion", source = "kilo", order = 2),
        Standard("seed_b_second", "İkinci tabak almaz", "Porsiyon kontrolü planın çekirdeği.", Area.BODY, kind = "dont", days = all, time = "21:00", source = "kilo", order = 3),
        Standard("seed_b_protein", "Protein ≥130 g (her öğünde 30–40 g)", "Kalori açığında kası korur; iştahı kapatmaz.", Area.BODY, days = all, time = "21:00", metric = "protein", source = "kilo", order = 4),
        Standard("seed_b_steps", "Adım hedefi: 6–7 bin, sonra 8–10 bin", "Açığı büyütür, boşta kalma anlarını doldurur.", Area.BODY, days = all, time = "18:00", metric = "steps", source = "kilo", order = 5),
        Standard("seed_b_strength", "Direnç antrenmanı: tam vücut, 2–3 set × 8–12", "Kilo verirken kas kaybını önlemenin ana yolu.", Area.BODY, days = nonSession, time = "17:00", metric = "strength", source = "kilo", order = 6),
        Standard("seed_b_sleep", "7+ saat uyku; yatmadan 1 saat önce ekran kapalı", "Az uyku yağ kaybını yarıya indirir, kas kaybını artırır.", Area.BODY, days = all, time = "22:30", metric = "sleep", source = "kilo", order = 7),
        Standard("seed_b_package", "Paketten doğrudan yemez; atıştırmalık tabağa", "Boşta kalma bir bağlam ipucu; tabak bağlamı değiştirir.", Area.BODY, kind = "dont", days = all, time = "21:30", source = "kilo", order = 8),
        Standard("seed_b_prep", "Pazar hazırlığı: 6 yumurta, doğranmış sebze, ton, yoğurt, çorba", "Boşta kalınca hazır alternatif.", Area.BODY, days = listOf(7), time = "17:00", source = "kilo", order = 9),
        Standard("seed_b_weigh", "Tartıl ve kaydet (hep aynı koşulda)", "Haftalık ortalamaya bak; tek tartıya değil.", Area.BODY, days = p.weighDays, time = p.weighTime, metric = "weigh", source = "kilo", order = 10),
    )

    fun style(): List<Standard> = listOf(
        Standard("seed_s_outfit", "Günün kombinini rotasyondan giy", StyleGuide.rotationRule, Area.STYLE, days = all, time = "08:15", metric = "outfit", source = "stil", order = 1),
        Standard("seed_s_clothes", "Kıyafet temiz, ütülü, tüysüz", "Bol parçalar terziye.", Area.STYLE, days = all, time = "08:15", source = "stil", order = 2),
        Standard("seed_s_hair", "Saç: havlu → deniz tuzu spreyi → köklerden fön → 10–15 sn soğuk hava", "Her gün.", Area.STYLE, days = all, time = "08:00", source = "stil", order = 3),
        Standard("seed_s_spf", "Sabah yüze su; dışarı çıkılacaksa SPF", "Her gün.", Area.STYLE, days = all, time = "08:00", source = "stil", order = 4),
        Standard("seed_s_skin", "Akşam: temizleme jeli + nemlendirici", "Her gün.", Area.STYLE, days = all, time = "22:00", source = "stil", order = 5),
        Standard("seed_s_shampoo", "Şampuan", "Haftada 2–3.", Area.STYLE, days = all, everyDays = 3, time = "21:00", source = "stil", order = 6),
        Standard("seed_s_contour", "Sakal konturu: boyun U çizgisi, yanak üstü 0,8 mm", "3–4 günde bir; seans olmayan gün. Adem elmasının 1–2 parmak üstü.", Area.STYLE, days = nonSession, everyDays = 3, time = "10:00", source = "stil", order = 7),
        Standard("seed_s_beard", "Sakal boyu: yanlar 6 mm, çene 8 mm", "Haftada bir; seans olmayan gün.", Area.STYLE, days = nonSession, everyDays = 7, time = "10:00", source = "stil", order = 8),
        Standard("seed_s_under", "Hattın altı: folyolu makine/trimmer (jilet yok)", "Haftada bir; seans olmayan gün.", Area.STYLE, days = nonSession, everyDays = 7, time = "10:00", source = "stil", order = 9),
        Standard("seed_s_shoes", "Beyaz spor ayakkabıyı temizle", "Her zaman temiz.", Area.STYLE, days = all, everyDays = 7, time = "19:00", source = "stil", order = 10),
        Standard("seed_s_barber", "Berber: yanlar kısa, üstü dokulu ve ince", "Ayda bir; seans olmayan gün.", Area.STYLE, days = listOf(1, 3, 5, 7), everyDays = 30, time = "11:00", source = "stil", order = 11),
        Standard("seed_s_brow", "Kaş arası temizliği", "Ayda bir.", Area.STYLE, days = all, everyDays = 30, time = "10:30", source = "stil", order = 12),
    )

    fun moves(): List<Standard> = listOf(
        Standard("seed_m_routine", "Yormayan hareket rutini (5–10 dk)", "Seans olmayan gün hafif rutin; seans günü sadece oturarak, ekibin onayıyla.", Area.BODY, days = all, time = "18:30", metric = "move", source = "hareket", order = 11),
        Standard("seed_m_meals", "4 öğünü plandan ye", "Kahvaltı, öğle, ara, akşam: Beslenme'deki günün seçenekleri.", Area.BODY, days = all, time = "21:15", metric = "meals", source = "kilo", order = 12),
    )

    fun langs(p: Profile): List<Standard> = listOf(
        Standard("seed_l_session", "Seansta dil: 90 dk Rusça + 90 dk İngilizce", "Seans 6 saat; 3 saatini dile ver. Busuu + kurs tekrarı.", Area.MIND, days = p.dialysisDays.ifEmpty { listOf(2, 4, 6) }, time = "09:30", metric = "lang", source = "dil", order = 1),
        Standard("seed_l_daily", "Günün Busuu dersi (Rusça ya da İngilizce)", "Seans olmayan günler 20 dk yeter.", Area.MIND, days = (1..7).filter { it !in p.dialysisDays }.ifEmpty { listOf(1, 3, 5, 7) }, time = "20:30", metric = "lang", source = "dil", order = 2),
    )

    /** "O kişi" için hazır öneriler (kitaplardan türetilmiş ilkeler). */
    val suggestions = listOf(
        Triple("Sabah ilk 1 saat telefona bakmaz", Area.MIND, "dont"),
        Triple("Günde en az 1 derin blok yapar", Area.WORK, "do"),
        Triple("Sosyal medyayı sadece planlı saatte açar", Area.MIND, "dont"),
        Triple("Gün sonunda yarının ilk işini yazar", Area.WORK, "do"),
        Triple("Söz verdiği saatte orada olur", Area.SOCIAL, "do"),
        Triple("Bir arkadaşına haber verir, sohbet eder", Area.SOCIAL, "do"),
        Triple("20 sayfa okur", Area.MIND, "do"),
        Triple("Şikâyet etmez; kontrol edebildiğine odaklanır", Area.MIND, "dont"),
    )

    fun dateOf(s: Standard): LocalDate = s.createdAt
}
