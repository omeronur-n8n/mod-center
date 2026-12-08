// Kullanıcının belgelerinden aktarılan içerik (Android'deki data/Guides.kt ile aynı).
// Tohum standartların kimlikleri sabittir: Android ile aynı belgeleri yazar, çift kayıt olmaz.

export const StyleGuide = {
  goal: "Stil ve bakım puanını 5'ten 8'e çıkarmak.",
  palette: "Haki/koyu yeşil, bordo, lacivert, siyah, beyaz",
  rotationRule: "Aynı kombini 2 hafta içinde tekrar giyme. Aynı kazağı farklı pantolonla giymek farklı görünüm sayılır.",
  winter: [
    { top: "Koyu yeşil gömlek (önü açık) + bordo kazak", bottom: "Siyah pantolon", shoes: "Siyah bot", place: "Hedef görünüm, her yer" },
    { top: "Lacivert kazak + beyaz gömlek (yaka dışarıda)", bottom: "Kot", shoes: "Beyaz spor", place: "İş, toplantı" },
    { top: "Bordo kazak", bottom: "Kot", shoes: "Beyaz spor", place: "Gündelik" },
    { top: "Siyah gömlek (önü açık) + lacivert kazak", bottom: "Siyah pantolon", shoes: "Siyah bot", place: "Akşam" },
    { top: "Beyaz gömlek", bottom: "Koyu yeşil kot", shoes: "Siyah bot", place: "Gündelik, şık" },
    { top: "Koyu yeşil gömlek (önü açık) + siyah tişört", bottom: "Kot", shoes: "Beyaz spor", place: "Rahat gündelik" },
  ],
  summer: [
    { top: "Koyu yeşil polo", bottom: "Kot", shoes: "Beyaz spor", place: "" },
    { top: "Lacivert polo", bottom: "Siyah pantolon (polo içeride + kemer)", shoes: "Beyaz spor", place: "" },
    { top: "Siyah polo", bottom: "Kot", shoes: "Beyaz spor", place: "" },
    { top: "Açık mavi polo", bottom: "Koyu kot veya siyah pantolon", shoes: "Beyaz spor", place: "" },
    { top: "Siyah veya koyu yeşil tişört", bottom: "Kot", shoes: "Beyaz spor", place: "" },
    { top: "Koyu yeşil gömlek (önü açık) + siyah tişört", bottom: "Kot", shoes: "Beyaz spor", place: "" },
  ],
  rules: [
    ["Bisiklet yaka tişört", "Dışarıda. Boyu fermuarın ortasında bitsin."],
    ["Polo", "Kotla dışarıda, kumaş pantolonla içeride + kemer."],
    ["Gömlek", "Önü açıksa dışarıda, düğmeliyse kumaş pantolonla içeride."],
    ["Kemer", "Ayakkabıyla aynı renk: siyah botla siyah, kahverengi saatle kahverengi."],
    ["Beyaz spor ayakkabı", "Her zaman temiz."],
    ["Kıyafet", "Temiz, ütülü, tüysüz. Bol parçalar terziye."],
  ],
  offStyleMethod: "Renkli ya da rahat parçayı koyu ve sade bir altla dengele. Yüze yakın renkli parçanın altından beyaz yaka çıkar, ya da üstüne önü açık koyu bir gömlek giy.",
  offStyle: [
    ["Beyaz sweatshirt", "+ siyah pantolon", "Beyaz spor", "Minimal ve temiz, stile en yakın sweatshirt"],
    ["Açık mavi sweatshirt", "+ beyaz gömlek yakası + koyu kot", "Beyaz spor", "Yaka sweatshirt'ü şıklaştırır"],
    ["Yeşil sweatshirt", "+ kot", "Beyaz spor", "Kış: üstüne siyah mont"],
    ["Pembe sweatshirt", "+ siyah pantolon", "Beyaz spor", "Yüzdeki kızarıklığı öne çıkarabilir, aynada kontrol et"],
    ["Siyah sweat", "+ koyu yeşil kot", "Siyah bot", "Koyu, sade, akşam için olur"],
    ["Lila tişört", "+ siyah gömlek (önü açık) + kot", "Beyaz spor", "Gömlek rengi sakinleştirir"],
    ["Yazılı tişört", "+ koyu yeşil gömlek (önü açık) + kot", "Beyaz spor", "Gömlek yazıyı kısmen kapatır"],
    ["Sarı kazak", "+ beyaz gömlek yakası + koyu kot", "Beyaz spor", "Sadece beyaz yakayla; yoksa evde"],
    ["Spor ayakkabı", "Sweatshirt + kot", "—", "Sadece spor ve rahat günler"],
  ],
  bottoms: ["Siyah pantolon", "Kot", "Koyu yeşil kot"],
  mix: [
    ["Bordo kazak", [1, 1, 0], "Siyah bot / beyaz spor", ""],
    ["Lacivert kazak", [1, 1, 1], "Siyah bot / beyaz spor", ""],
    ["Koyu yeşil gömlek (açık)", [1, 1, 0], "Siyah bot / beyaz spor", ""],
    ["Siyah gömlek (açık)", [1, 1, 1], "Siyah bot", ""],
    ["Beyaz gömlek", [1, 1, 1], "Siyah bot / beyaz spor", ""],
    ["Beyaz sweatshirt", [1, 1, 1], "Beyaz spor", ""],
    ["Açık mavi sweatshirt", [1, 1, 0], "Beyaz spor", ""],
    ["Yeşil sweatshirt", [1, 1, 0], "Beyaz spor", ""],
    ["Pembe sweatshirt", [1, 1, 0], "Beyaz spor", ""],
    ["Siyah sweat", [0, 1, 1], "Siyah bot / beyaz spor", ""],
    ["Sarı kazak", [0, 1, 0], "Beyaz spor", ""],
    ["Siyah / koyu yeşil / lacivert polo", [1, 1, 1], "Beyaz spor", "Koyu yeşil kotla sadece siyah ve lacivert polo"],
    ["Açık mavi polo", [1, 1, 0], "Beyaz spor", ""],
    ["Siyah / koyu yeşil tişört", [1, 1, 1], "Beyaz spor", "Koyu yeşil kotla sadece siyah tişört"],
    ["Lila / yazılı tişört", [0, 1, 0], "Beyaz spor", ""],
  ],
  mixRule: "Aynı rengi üstte ve altta yan yana koyma: koyu yeşil üst + koyu yeşil kot olmaz. Tamamen siyah kombin (siyah gömlek + siyah pantolon) ancak arada lacivert ya da beyaz bir katman varsa olur.",
  shopping: [
    ["trimmer", "Trimmer tarakları: 6 mm ve 8 mm", "Yüksek"],
    ["moist", "Parfümsüz, alkolsüz nemlendirici", "Yüksek"],
    ["pants", "Antrasit kumaş pantolon", "Orta"],
    ["belt", "Kahverengi deri kemer", "Orta"],
    ["deo", "Alüminyumsuz deodorant", "Orta"],
    ["shaver", "Folyolu elektrikli tıraş makinesi", "Orta"],
    ["powder", "Toz şekillendirici (gerekirse)", "Düşük"],
  ],
  health: [
    ["Saat", "Fistül olmayan kola"],
    ["Parfüm", "Kıyafete ve boyna; fistül bölgesine asla"],
    ["Deodorant", "Alüminyumsuz veya nefroloji ekibine danış"],
    ["Tıraş ve kontur", "Seans olmayan günler (Pzt, Çar, Cum)"],
    ["Kesik, uzun kanama, tahriş", "Diyaliz ekibine bildir"],
  ],
};

export const BodyGuide = {
  disclaimer: "Plan bir tanı ya da bireysel tıbbi tavsiye değil; ilaç, doz ve tahlil kararları hekimindir. Diyaliz ve tiroid nedeniyle hedefleri nefroloji ve endokrin ekibinle doğrula.",
  summary: [
    ["Kalori alımı", "1700–1750 kcal/gün"], ["Kalori açığı", "~700 kcal/gün (hareket planı tutarsa)"],
    ["Hız", "0,6–0,75 kg/hafta"], ["Süre", "4. ay sonu 70–71 kg; 68 kg ≈ 4,5–5. ay"],
    ["Protein", "130–150 g/gün (≈1,6–1,8 g/kg)"], ["Yağ", "~55–60 g/gün (altına inme)"],
    ["Karbonhidrat", "~160–170 g/gün"], ["Direnç antrenmanı", "2–3 gün/hafta, tam vücut"],
    ["Adım", "8–10 bin/gün (6–7 binle başla)"], ["Uyku", "7+ saat"], ["Boşta kalma bütçesi", "200 kcal/gün + serbest bölge"],
  ],
  movementWarning: "Hareket planı tutmazsa gerçek harcama ~2105'te kalır; açık ~400 kcal'e, hız ~0,35 kg/haftaya düşer. Planın hızı hareket bileşenine bağlı.",
  day: [
    ["Kahvaltı", "3 yumurta, 40 g peynir, domates-salatalık, 1 dilim ekmek", "~450 kcal · 30 g protein"],
    ["Öğle", "Aile yemeği + tabak kuralı", "550–600 kcal · 35–40 g"],
    ["Ara öğün", "Boşta kalma bütçesinden seç", "~200 kcal · 15–25 g"],
    ["Akşam", "Aile yemeği + tabak kuralı", "500–550 kcal · 35–40 g"],
  ],
  plate: [
    ["½ tabak", "Sebze/salata — önce bunu ye"],
    ["¼ tabak", "Protein — et, tavuk, balık, yumurta, baklagil"],
    ["¼ tabak", "Karbonhidrat — makarna, pilav, ekmek, patates burada biter"],
  ],
  portions: [
    ["Makarna (pişmiş)", "~150 g (1 kepçe). İkinci tabak yok; yanına protein + salata"],
    ["Ekmek", "1 dilim. Öğün başına en fazla 1; ekmek sepeti sofradan kalksın"],
    ["Pilav/bulgur", "4–5 yemek kaşığı. Makarna ile aynı öğünde ikisi birden olmaz"],
    ["Börek/hamur işi", "1 küçük dilim. Haftada en fazla 1–2"],
  ],
  family: [
    ["Etli/sebzeli tencere yemeği", "Normal ye, karbonhidrat ¼ tabak, yoğurt ekle"],
    ["Makarna günü", "1 kepçe + 2 haşlanmış yumurta / ton balığı / 200 g yoğurt + büyük salata, ekmek yok"],
    ["Çorba günü", "Çorba + yanına yumurta/peynir/tavuk, 1 dilim ekmek"],
    ["Kızartma/hamur günü", "Küçük porsiyon + salata. Ertesi gün normal devam et, aç kalarak telafi etme"],
  ],
  adherence: [
    "Tabağı mutfakta hazırla, tencere sofrada olmasın",
    "Haftada 21 öğünün 17'si planda (%80); mükemmeliyet bekleme",
    "Kiloyu değil davranışı takip et: protein, adım, porsiyon",
    "Aileye tek cümle: \"Yemeğin aynısını yiyorum, porsiyonu küçültüyorum\"",
  ],
  tier0: [
    ["Salatalık", "1–2 büyük", "Limon/sirke/az tuz"], ["Domates", "2–3 orta", "Sosuz"],
    ["Havuç çubuğu", "150 g", "Çiğnemesi uzun sürer"], ["Marul, roka, maydanoz", "Serbest", ""],
    ["Turşu", "1 porsiyon", "Tuzlu; fazlası su tutar"], ["Sade çay, bitki çayı, şekersiz kahve", "Serbest", "Kafeini öğleden sonra erken kes"],
    ["Soda, gazlı su, limonlu su", "Serbest", ""], ["Şekersiz sakız", "Serbest", ""],
  ],
  tier1: [
    ["Haşlanmış yumurta", "2 adet", 150, "12 g protein"], ["Süzme yoğurt", "150 g", 100, "13–15 g protein"],
    ["Lor peyniri", "100 g", 95, "~11 g protein"], ["Ton balığı (suda)", "80 g kutu", 90, "~20 g protein"],
    ["Ayran", "200 ml", 75, "5–6 g protein"], ["Elma / portakal / 2 mandalina", "1 orta", 80, ""],
    ["Çilek", "150 g", 50, ""], ["Patlamış mısır (yağsız)", "3 su bardağı", 95, ""],
    ["Haşlanmış nohut", "½ su bardağı", 130, "~7 g protein"], ["Çiğ badem", "10 adet", 70, ""],
    ["Çiğ fındık", "15 adet", 125, ""], ["Ev yapımı sebze/mercimek çorbası", "1 kase", 125, ""],
  ],
  notFree: [
    ["Zeytin", "10 adet ~40–50 kcal; günde 10 adet"],
    ["Peynir", "30 g beyaz peynir ~80 kcal; kahvaltıda 40 g, atıştırmalık değil"],
    ["Kuru yemiş", "28 g ~160–180 kcal; yalnızca önceden sayılmış porsiyon"],
    ["Ekmek banmak", "Yağ + ekmek ~200 kcal; yemek başına 1 dilim"],
    ["Zeytinyağı", "1 yemek kaşığı ≈ 120 kcal; yemekte 1 kaşık"],
    ["Salataya eklenen sos", "Yağ + peynir + zeytin salatayı 400 kcal yapar; ölçerek ekle"],
  ],
  environment: [
    ["Hazır yap", "Pazar: 6 yumurta haşla, salatalık/havuç doğra, 4 kutu ton balığı, süzme yoğurt, bir tencere sebze çorbası"],
    ["Görünür yap", "Buzdolabının göz hizasında yıkanmış-doğranmış salatalık/havuç/domates"],
    ["Gizle", "Paketli abur cubur evde olmasın; çıkarılamıyorsa opak kapalı kutu, üst raf"],
    ["Bağlamı değiştir", "Ekran karşısında değil masada tabakla ye; boşta kalma yerini değiştir"],
    ["Porsiyonla", "Atıştırmalığı pakete değil tabağa/kaba koy"],
  ],
  strength: [
    ["Squat", "Goblet squat veya sandalyeye otur-kalk"], ["İtme", "Eğimli şınav (eller yüksekte)"],
    ["Çekme", "Lastik/dumbbell ile row"], ["Menteşe", "Romanian deadlift, hafif ağırlık"], ["Karın", "Plank, 20–40 sn"],
  ],
  strengthNote: "Tam vücut, 2–3 set × 8–12 tekrar, zorlayıcı ama formu bozmadan. Haftada 2 gün, 2. haftadan itibaren; ilk seanslarda formu bir antrenörden ya da güvenilir videodan öğren.",
  tracking: [
    ["Tartı", "Haftada 1–2 kez, hep aynı koşulda; hafta ortalamasına bak"],
    ["2–3 hafta sabit", "Önce kayıt ve porsiyonu tartıyla doğrula; sonra kaloriyi 100–150 düşür ya da adımı artır"],
    ["Alt sınır", "Kalori 1500'ün altına inmez"],
    [">1 kg/hafta, 3+ hafta", "Kaloriyi 100–200 artır; kas ve safra riski"],
    ["<0,3 kg/hafta, 3+ hafta", "Açığı 100–150 kcal büyüt"],
    ["12 hafta sonra", "Bel çevresi ve güç performansını da değerlendir"],
  ],
  thyroid: [
    "Güncel tahlil yoksa önce yaptır (TSH, serbest T3/T4; doktorun isteğine göre antikorlar).",
    "İlaç dozuna ve zamanına kendi başına dokunma; doz endokrinoloğun işi.",
    "Kilo vermek için tiroid ilacı veya hormonu kullanma.",
    "8–12 hafta sonra, kilo azaldıktan sonra tahlili doktorunla yeniden değerlendir.",
  ],
  doctor: [
    ["Çarpıntı, titreme, aşırı terleme, ısıya tahammülsüzlük, ishal", "Tiroid fazlalığı belirtisi olabilir"],
    ["Aşırı yorgunluk, üşüme, kabızlık, soluk cilt", "Tiroid yetersizliği belirtisi olabilir"],
    ["Boyunda şişlik veya yutma güçlüğü", "Tiroid değerlendirmesi"],
    ["Sağ üst karın ağrısı, bulantı", "Safra taşı belirtisi olabilir"],
    ["Baş dönmesi, bayılma hissi, çok düşük enerji", "Açık çok büyük veya başka neden"],
    ["Plana rağmen aşırı iştah artışı", "Tahlil kontrolü"],
  ],
  weekly: [["protein", "Protein ≥130 g", 5], ["steps", "Adım hedefi", 5], ["strength", "Direnç antrenmanı", 2], ["sleep", "Uyku ≥7 saat", 5], ["portion", "Porsiyon / ekmek-makarna sınırı", 6]],
  phases: [
    ["Faz 0 · Hazırlık", "Bu hafta", "Tiroid tahlili/randevu; evde abur cubur temizliği; mutfak tartısı; 2 günlük boşta kalma günlüğü; Pazar hazırlığı."],
    ["Faz 1 · Sistem", "Hafta 1–2", "Kahvaltı sabit; ara öğün bütçesi; tabak kuralı; ekmek ve makarna sınırı; adım 6–7 bin; tartı haftada 1–2."],
    ["Faz 2 · Hareket", "Hafta 3–8", "Direnç antrenmanı 2 gün; adım 8–10 bin; haftalık 3 ölçüt takibi; plato kontrolü."],
    ["Faz 3 · Pekiştirme", "Hafta 9–22", "Direnç 3 güne çıkabilir; hedefe yaklaşırken yavaşlama normal; doktorla tahlil değerlendirmesi."],
  ],
};

const ALL = [1, 2, 3, 4, 5, 6, 7];
const NS = [1, 3, 5];
const st = (id, title, why, area, o = {}) => ({ id, title, why, area, kind: "do", days: ALL, everyDays: 0, time: "", metric: "", source: "", order: 0, ...o });

export function seedBody(p) {
  return [
    st("seed_b_breakfast", "Kahvaltı sabit: 3 yumurta + 40 g peynir + sebze + 1 dilim ekmek", "Günün ilk 30 g proteini; karar yorgunluğu yok.", "body", { time: "09:00", source: "kilo", order: 1 }),
    st("seed_b_portion", "Tabak kuralı: ½ sebze · ¼ protein · ¼ karbonhidrat", "Tabağı mutfakta hazırla, tencere sofraya gelmez. Ekmek 1 dilim, makarna 1 kepçe.", "body", { time: "20:00", metric: "portion", source: "kilo", order: 2 }),
    st("seed_b_second", "İkinci tabak almaz", "Porsiyon kontrolü planın çekirdeği.", "body", { kind: "dont", time: "21:00", source: "kilo", order: 3 }),
    st("seed_b_protein", "Protein ≥130 g (her öğünde 30–40 g)", "Kalori açığında kası korur; iştahı kapatmaz.", "body", { time: "21:00", metric: "protein", source: "kilo", order: 4 }),
    st("seed_b_steps", "Adım hedefi: 6–7 bin, sonra 8–10 bin", "Açığı büyütür, boşta kalma anlarını doldurur.", "body", { time: "18:00", metric: "steps", source: "kilo", order: 5 }),
    st("seed_b_strength", "Direnç antrenmanı: tam vücut, 2–3 set × 8–12", "Kilo verirken kas kaybını önlemenin ana yolu.", "body", { days: NS, time: "17:00", metric: "strength", source: "kilo", order: 6 }),
    st("seed_b_sleep", "7+ saat uyku; yatmadan 1 saat önce ekran kapalı", "Az uyku yağ kaybını yarıya indirir, kas kaybını artırır.", "body", { time: "22:30", metric: "sleep", source: "kilo", order: 7 }),
    st("seed_b_package", "Paketten doğrudan yemez; atıştırmalık tabağa", "Boşta kalma bir bağlam ipucu; tabak bağlamı değiştirir.", "body", { kind: "dont", time: "21:30", source: "kilo", order: 8 }),
    st("seed_b_prep", "Pazar hazırlığı: 6 yumurta, doğranmış sebze, ton, yoğurt, çorba", "Boşta kalınca hazır alternatif.", "body", { days: [7], time: "17:00", source: "kilo", order: 9 }),
    st("seed_b_weigh", "Tartıl ve kaydet (hep aynı koşulda)", "Haftalık ortalamaya bak; tek tartıya değil.", "body", { days: p.weighDays, time: p.weighTime, metric: "weigh", source: "kilo", order: 10 }),
  ];
}

export function seedStyle() {
  return [
    st("seed_s_outfit", "Günün kombinini rotasyondan giy", StyleGuide.rotationRule, "style", { time: "08:15", metric: "outfit", source: "stil", order: 1 }),
    st("seed_s_clothes", "Kıyafet temiz, ütülü, tüysüz", "Bol parçalar terziye.", "style", { time: "08:15", source: "stil", order: 2 }),
    st("seed_s_hair", "Saç: havlu → deniz tuzu spreyi → köklerden fön → 10–15 sn soğuk hava", "Her gün.", "style", { time: "08:00", source: "stil", order: 3 }),
    st("seed_s_spf", "Sabah yüze su; dışarı çıkılacaksa SPF", "Her gün.", "style", { time: "08:00", source: "stil", order: 4 }),
    st("seed_s_skin", "Akşam: temizleme jeli + nemlendirici", "Her gün.", "style", { time: "22:00", source: "stil", order: 5 }),
    st("seed_s_shampoo", "Şampuan", "Haftada 2–3.", "style", { everyDays: 3, time: "21:00", source: "stil", order: 6 }),
    st("seed_s_contour", "Sakal konturu: boyun U çizgisi, yanak üstü 0,8 mm", "3–4 günde bir; seans olmayan gün. Adem elmasının 1–2 parmak üstü.", "style", { days: NS, everyDays: 3, time: "10:00", source: "stil", order: 7 }),
    st("seed_s_beard", "Sakal boyu: yanlar 6 mm, çene 8 mm", "Haftada bir; seans olmayan gün.", "style", { days: NS, everyDays: 7, time: "10:00", source: "stil", order: 8 }),
    st("seed_s_under", "Hattın altı: folyolu makine/trimmer (jilet yok)", "Haftada bir; seans olmayan gün.", "style", { days: NS, everyDays: 7, time: "10:00", source: "stil", order: 9 }),
    st("seed_s_shoes", "Beyaz spor ayakkabıyı temizle", "Her zaman temiz.", "style", { everyDays: 7, time: "19:00", source: "stil", order: 10 }),
    st("seed_s_barber", "Berber: yanlar kısa, üstü dokulu ve ince", "Ayda bir; seans olmayan gün.", "style", { days: [1, 3, 5, 7], everyDays: 30, time: "11:00", source: "stil", order: 11 }),
    st("seed_s_brow", "Kaş arası temizliği", "Ayda bir.", "style", { everyDays: 30, time: "10:30", source: "stil", order: 12 }),
  ];
}

export const suggestions = [
  ["Sabah ilk 1 saat telefona bakmaz", "mind", "dont"],
  ["Günde en az 1 derin blok yapar", "work", "do"],
  ["Sosyal medyayı sadece planlı saatte açar", "mind", "dont"],
  ["Gün sonunda yarının ilk işini yazar", "work", "do"],
  ["Söz verdiği saatte orada olur", "social", "do"],
  ["Bir arkadaşına haber verir, sohbet eder", "social", "do"],
  ["20 sayfa okur", "mind", "do"],
  ["Şikâyet etmez; kontrol edebildiğine odaklanır", "mind", "dont"],
];

export function seedMoves() {
  return [
    st("seed_m_routine", "Yormayan hareket rutini (5–10 dk)", "Seans olmayan gün hafif rutin; seans günü sadece oturarak, ekibin onayıyla.", "body", { time: "18:30", metric: "move", source: "hareket", order: 11 }),
    st("seed_m_meals", "4 öğünü plandan ye", "Kahvaltı, öğle, ara, akşam: Beslenme'deki günün seçenekleri.", "body", { time: "21:15", metric: "meals", source: "kilo", order: 12 }),
  ];
}

export function seedLangs(p) {
  const dd = (p.dialysisDays && p.dialysisDays.length) ? p.dialysisDays : [2, 4, 6];
  const free = [1, 2, 3, 4, 5, 6, 7].filter((d) => !dd.includes(d));
  return [
    st("seed_l_session", "Seansta dil: 90 dk Rusça + 90 dk İngilizce", "Seans 6 saat; 3 saatini dile ver. Busuu + kurs tekrarı.", "mind", { days: dd, time: "09:30", metric: "lang", source: "dil", order: 1 }),
    st("seed_l_daily", "Günün Busuu dersi (Rusça ya da İngilizce)", "Seans olmayan günler 20 dk yeter.", "mind", { days: free.length ? free : [1, 3, 5, 7], time: "20:30", metric: "lang", source: "dil", order: 2 }),
  ];
}
