// Android data/StudyPlan.kt'den üretildi — 9 haftalık Rusça + İngilizce planı.
import { addDays, diffDays } from "./dates.js";
export const KEY = "studyPlanDone";
export const START = "2026-12-30";
const RAW = [
 {
  "n": 1,
  "title": "Temel kurulum ve kimlik inşası",
  "span": "1–3. hafta · Ocak ortası",
  "focus": "Günlük iletişim + \"Marka Geliştirme Uzmanı & AI Geliştiricisi\" kimliğini iki dilde tanıtma.",
  "ruTitle": "Busuu A1 + kurs",
  "enTitle": "Busuu + MarTech temeli",
  "weeks": [
   {
    "n": 1,
    "ru": [
     "Busuu A1'in ilk yarısını bitir.",
     "Selamlaşma, tanışma ve \"Kayseri'de marka geliştirme uzmanıyım\" kalıplarını ezberle.",
     "Yazma/konuşma: 5 cümlelik tanıtımını yaz ve Busuu topluluğuna gönder."
    ],
    "en": [
     "Busuu'da seviyene göre başla.",
     "Kendini tanıtma, meslekler ve temel iş ortamı kelimelerini tamamla."
    ]
   },
   {
    "n": 2,
    "ru": [
     "Busuu A1'i tamamen bitir.",
     "Şimdiki/geçmiş zaman çekimleri ve günlük ihtiyaçlar (otel, restoran, yol tarifi) diyaloglarını çalış.",
     "Dinleme: günde 20 dk başlangıç seviyesi Rusça diyalog gölgeleme (shadowing)."
    ],
    "en": [
     "Günlük rutinler, saatler, toplantı randevusu alma/verme ve tarih kalıplarını bitir."
    ]
   },
   {
    "n": 3,
    "ru": [
     "Busuu A2'ye geç.",
     "İsmin 6 haline (падежи) giriş yap.",
     "Geliştirdiğin B2B AI yazılımının ne işe yaradığını anlatan 1 dakikalık basit metni ezberle."
    ],
    "en": [
     "Busuu İş İngilizcesi (Business English) modülüne geç.",
     "Marka geliştirme ve yazılım terimlerini (SaaS, B2B, Brand, AI, ROI) İngilizce cümle içinde kullan."
    ]
   }
  ]
 },
 {
  "n": 2,
  "title": "Teknopark açılışı, italki ve ürün sunumu",
  "span": "4–6. hafta · Şubat başı",
  "focus": "Teknopark ofisine geçiş, italki konuşma derslerinin başlaması ve ticari görüşme kalıpları.",
  "ruTitle": "Busuu A2 + italki başlangıcı",
  "enTitle": "Business English + demo",
  "weeks": [
   {
    "n": 4,
    "ru": [
     "Busuu A2'de yarıya gel.",
     "Fiil görünüşleri (НСВ/СВ) konusunu bitir (süreç vs. sonuç).",
     "Fiyatlandırma, abonelik modeli (подписка) ve iş birliği kelimelerini ezberle."
    ],
    "en": [
     "İş e-postası yazma (demo daveti, teklif gönderme, toplantı özeti) ünitelerini bitir.",
     "Yazılımının 1 dakikalık İngilizce \"elevator pitch\" metnini hazırla."
    ]
   },
   {
    "n": 5,
    "ru": [
     "Teknopark ofisi + italki: Kazakistan veya Özbekistan'dan pazarlama/teknolojiye aşina bir eğitmenle haftada 3 × 30 dk derse başla.",
     "Derslerde sadece tanışma ve marka/yazılım vizyonunu anlat."
    ],
    "en": [
     "Toplantıda sunum yapma, ürün avantajlarını anlatma ve soru cevaplama kalıplarını çalış.",
     "Haftada 1 gün italki'de İngilizce demo sunumu provası ekle."
    ]
   },
   {
    "n": 6,
    "ru": [
     "Busuu A2'yi bitir, B1'e geç.",
     "italki'de \"yazılım demosu gösterme, müşteri ihtiyacını anlama, pilot çalışma teklif etme\" senaryolarını oyna."
    ],
    "en": [
     "Müzakere (Negotiations) modülünü bitir.",
     "Lisanslama, entegrasyon, veri güvenliği ve sözleşme terimlerini öğren."
    ]
   }
  ]
 },
 {
  "n": 3,
  "title": "KTO heyet simülasyonu ve akıcılık",
  "span": "7–9. hafta · Mart başı",
  "focus": "Türk Dünyası heyetleriyle B2B görüşme simülasyonu ve sosyal sohbet (small talk).",
  "ruTitle": "Busuu B1 + italki yoğun pratik",
  "enTitle": "Uluslararası B2B pratiği",
  "weeks": [
   {
    "n": 7,
    "ru": [
     "Bağlaçlarla (çünkü, bu yüzden, eğer, rağmen) uzun ve ikna edici cümleler kur.",
     "Kazakistan (Astana Hub) ve Özbekistan (IT Park) ekosistemlerinin Rusça haberlerini dinle."
    ],
    "en": [
     "Fuar ve networking sohbetleri (small talk) ünitesini tamamla.",
     "Uluslararası müşterilerle kartvizit değişimi ve takip (follow-up) diyaloglarını çalış."
    ]
   },
   {
    "n": 8,
    "ru": [
     "Misafir ağırlama sohbetlerini (Kayseri gastronomisi, Erciyes, Teknopark turu) ezberle.",
     "italki hocanla baştan sona 30 dk kesintisiz KTO B2B görüşme provası yap."
    ],
    "en": [
     "Yazılımın 3 dakikalık İngilizce tanıtımını ve SSS cevaplarını akıcı hale getir."
    ]
   },
   {
    "n": 9,
    "ru": [
     "Büyük tekrar ve özgüven haftası: yeni gramer öğrenme.",
     "Ezberlediğin tüm sunum ve diyalogları yüksek sesle tekrar et.",
     "Son italki derslerinde beklenmedik ticari sorulara hızlı cevap verme pratiği yap."
    ],
    "en": [
     "Tüm iş İngilizcesi kalıplarını, e-posta şablonlarını ve tanıtım konuşmanı son kez gözden geçir."
    ]
   }
  ]
 }
];
export const PHASES = RAW.map((p) => ({ ...p, weeks: p.weeks.map((w) => ({ n: w.n, from: addDays(START, 7 * (w.n - 1)), to: addDays(START, 7 * (w.n - 1) + 6),
  items: [...w.ru.map((t, k) => ({ id: `w${w.n}ru${k + 1}`, lang: "ru", text: t })), ...w.en.map((t, k) => ({ id: `w${w.n}en${k + 1}`, lang: "en", text: t }))] })) }));
export const WEEKS = PHASES.flatMap((p) => p.weeks);
export const ALL = WEEKS.flatMap((w) => w.items);
export const weekNo = (d) => (d < START ? null : Math.min(10, Math.floor(diffDays(START, d) / 7) + 1));
export const current = (d) => { const n = weekNo(d); return n ? WEEKS[n - 1] || null : null; };
export const phaseOf = (n) => PHASES.find((p) => p.weeks.some((w) => w.n === n));
export const doneSet = (settings) => new Set(Array.isArray(settings?.[KEY]) ? settings[KEY] : []);
export const overdue = (settings, d) => { const n = weekNo(d); if (!n) return 0; const dn = doneSet(settings); return WEEKS.filter((w) => w.n < n).reduce((a, w) => a + w.items.filter((i) => !dn.has(i.id)).length, 0); };
