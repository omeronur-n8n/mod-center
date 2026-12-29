// Yaşam karnesi — Android data/Life.kt ile birebir aynı kurallar.
// Günlük ölçütler life/{tarih}, aylık ölçütler lifeMonths/{yyyy-mm}, hedefler lifeGoals koleksiyonunda.
import { addDays, ymAdd, ymEnd, monthDates, trunc, clamp, avg, sum, thousands, one } from "./dates.js";

const M = (key, label, unit, kind, ev, target, o = {}) => ({ key, label, unit, kind, eval: ev, target, higherBetter: true, hint: "", auto: "", input: true, step: 1, max: 0, ...o });

export const LIFE_CATS = [
  { key: "sleep", title: "Uyku", emoji: "😴", why: "Uyku her şeyin tabanı: süre kadar düzen de önemli.", goalGroups: [], metrics: [
    M("sleep_h", "Uyku süresi", "saat", "NUM", "AVG", 7.5, { hint: "Gece uyuduğun süre", auto: "Health Connect", step: 0.5, max: 14 }),
    M("sleep_sd", "Süre tutarlılığı", "dk sapma", "NUM", "SD", 45, { higherBetter: false, hint: "Uyku süresinin gün gün oynaması", input: false }),
    M("screen_off", "Uyku öncesi ekran kesintisi", "", "BOOL", "RATE", 80, { hint: "Yatmadan 60 dk önce ekranı bıraktım" }),
    M("bed_t", "Saat sabitliği · yatış", "dk sapma", "TIME", "SD", 30, { higherBetter: false, hint: "Yattığın saat" }),
    M("wake_t", "Saat sabitliği · kalkış", "dk sapma", "TIME", "SD", 30, { higherBetter: false, hint: "Kalktığın saat" }),
    M("morning", "Sabah enerji planı", "", "BOOL", "RATE", 80, { hint: "Işık, su, hareket, öncelik: sabah planını uyguladım" }),
    M("energy", "Sabah enerjisi", "/5", "SCALE", "AVG", 4, { max: 5 }),
  ] },
  { key: "walk", title: "Yürüyüş ve hareket", emoji: "🚶", why: "Adım ortalaması ve aktif gün oranı.", goalGroups: [], metrics: [
    M("steps", "Günlük adım ortalaması", "adım", "NUM", "AVG", 8000, { auto: "telefon adım sayarı", step: 500, max: 60000 }),
    M("active_min", "Aktif dakika", "dk", "NUM", "AVG", 30, { hint: "Tempolu yürüyüş, koşu, egzersiz", step: 5, max: 300 }),
    M("active", "Aktif gün oranı", "%", "NUM", "RATE", 70, { hint: "Adım hedefi ya da 30 dk aktiflik ya da rutin", input: false }),
  ] },
  { key: "food", title: "Beslenme", emoji: "🥗", why: "Temiz öğün oranı, protein ve şekerli/paketli gıda limiti.", goalGroups: [], metrics: [
    M("clean", "Temiz öğün", "adet", "NUM", "NONE", 0, { hint: "Bugün ev yapımı / plana uygun öğün sayısı", max: 8 }),
    M("meals", "Toplam öğün", "adet", "NUM", "NONE", 0, { hint: "Boş bırakırsan 3 sayılır", max: 8 }),
    M("clean_ratio", "Temiz öğün oranı", "%", "NUM", "AVG", 80, { input: false }),
    M("protein", "Protein", "g", "NUM", "AVG", 0, { hint: "Hedefi diyetisyeninin verdiği değere göre Hedefler'den gir", step: 5, max: 400 }),
    M("sugar", "Şekerli / paketli gıda", "adet", "NUM", "LIMIT", 1, { higherBetter: false, hint: "Hedef: günde en fazla bu kadar", max: 20 }),
  ] },
  { key: "mind", title: "Düşünme ve odak", emoji: "🧠", why: "Derin odak, zihni boşaltma, sosyal medya limiti, öğrenme.", goalGroups: [], metrics: [
    M("deep", "Derin odaklanma", "dk", "NUM", "AVG", 90, { auto: "derin çalışma seansları", step: 15, max: 720 }),
    M("unload", "Zihinsel boşaltma / farkındalık", "", "BOOL", "RATE", 80, { hint: "Yazarak boşalttım, meditasyon ya da akşam kapanışı", auto: "akşam kapanışı" }),
    M("social", "Sosyal medya", "dk", "NUM", "AVG", 45, { higherBetter: false, hint: "Dikkat dağıtan uygulamalar", auto: "ekran süresi", step: 15, max: 900 }),
    M("learn", "Öğrenme ve okuma", "dk", "NUM", "AVG", 30, { hint: "Kitap, makale, ders (dil hariç)", step: 10, max: 600 }),
  ] },
  { key: "plan", title: "Günlük planlama", emoji: "🗓️", why: "Plan yapma tutarlılığı, bloklara uyum, tamamlama oranı.", goalGroups: [], metrics: [
    M("planned", "Günü planladım", "", "BOOL", "RATE", 90, { auto: "günün önceliği" }),
    M("blocks", "Zaman bloklarına uyum", "%", "NUM", "AVG", 80, { step: 10, max: 100 }),
    M("tasks", "Planlanan iş tamamlama", "%", "NUM", "AVG", 80, { step: 10, max: 100 }),
  ] },
  { key: "money", title: "Birikim ve harcama", emoji: "💰", why: "Ay sonunda bir kez gir: gelir, birikim, giderler.", goalGroups: [], metrics: [
    M("income", "Aylık gelir", "₺", "MONTH", "NONE", 0),
    M("saved", "Biriktirilen", "₺", "MONTH", "NONE", 0),
    M("save_rate", "Birikim / tasarruf oranı", "%", "MONTH", "AVG", 20, { input: false }),
    M("essential", "Hayati giderler", "₺", "MONTH", "AVG", 0, { higherBetter: false, hint: "Kira, fatura, mutfak, ulaşım, sağlık · hedef = bütçe" }),
    M("lifestyle", "Yaşam tarzı giderleri", "₺", "MONTH", "AVG", 0, { higherBetter: false, hint: "Dışarıda yemek, eğlence, alışveriş · hedef = bütçe" }),
    M("growth_spend", "Değer katma ve gelişim bütçesi", "₺", "MONTH", "AVG", 0, { hint: "Kitap, kurs, araç, sağlık yatırımı" }),
  ] },
  { key: "spirit", title: "Ruhsal ve maneviyat", emoji: "🕊️", why: "İş yetkinliği, sosyal hayat, ibadet, tutku alanları.", metrics: [
    M("work_skill", "İş hayatı yetkinlik gelişimi", "dk", "NUM", "AVG", 30, { hint: "Satış, pazarlama, teknik beceri çalışması", step: 10, max: 600 }),
    M("social_act", "Sosyal hayat", "etkinlik", "NUM", "SUM", 8, { hint: "Arkadaş, aile, kurs, topluluk buluşması", max: 10 }),
    M("worship", "Dini ibadet", "", "BOOL", "RATE", 90, { hint: "Kendi günlük ibadet hedefimi tamamladım" }),
    M("spirit_read", "Manevi okuma / zikir", "dk", "NUM", "AVG", 15, { step: 5, max: 300 }),
    M("passion", "Tutku alanları", "dk", "NUM", "AVG", 30, { step: 10, max: 600 }),
  ], goalGroups: [["work", "İş hayatı bilgi ve yetenek hedefleri"], ["social", "Sosyal hayat bilgi ve yetenek hedefleri"], ["passion", "Tutku bilgi ve yetenek hedefleri"], ["religion", "Dini yaşam bilgi ve yetenek hedefleri"]] },
  { key: "hobby", title: "Kafa dağıtma ve hobi", emoji: "🎨", why: "Dinlenmek de plana dahil.", goalGroups: [], metrics: [
    M("unwind", "Kafa dağıtma aktivitesi", "", "BOOL", "RATE", 70, { hint: "Ekransız: yürüyüş, sohbet, müzik, doğa" }),
    M("hobby_min", "Hobi süresi", "dk", "NUM", "AVG", 30, { auto: "hobi seansları", step: 10, max: 600 }),
  ] },
  { key: "career", title: "İş ve kariyer hedefleri", emoji: "🎯", why: "Hedefleri bir kez yaz, her ay ilerlemeyi gir.", metrics: [],
    goalGroups: [["fin", "Finansal hedefler"], ["client", "Müşteri hedefleri"], ["func", "Fonksiyonel hedefler"], ["team", "Ekip merkezli hedefler"], ["learn", "Öğrenme merkezli hedefler"]] },
  { key: "assets", title: "Varlık", emoji: "🏦", why: "Yatırım, birikim ve varlık hedefleri.", metrics: [],
    goalGroups: [["invest", "Yatırım hedefleri"], ["save", "Birikim hedefleri"], ["passive", "Pasif gelir hedefleri"], ["asset", "Varlık hedefleri"]] },
  { key: "health", title: "Sağlık", emoji: "❤️", why: "Hastalık günleri, duygusal ve mental durum.", goalGroups: [], metrics: [
    M("sick", "Hastalık / semptom günü", "gün", "BOOL", "COUNT", 2, { higherBetter: false, hint: "Bugün hasta ya da belirgin semptomum vardı" }),
    M("emotional", "Duygusal sağlık", "/5", "SCALE", "AVG", 4, { max: 5 }),
    M("mental", "Mental sağlık", "/5", "SCALE", "AVG", 4, { max: 5 }),
  ] },
  { key: "mastery", title: "Zaman, para ve disiplin", emoji: "⚖️", why: "Zamanına ve parana hâkim olmak, disiplinli yaşamak.", goalGroups: [], metrics: [
    M("control", "Zaman ve para hâkimiyeti", "/5", "SCALE", "AVG", 4, { hint: "Bugün zamanımı ve paramı ben yönettim", max: 5 }),
    M("spend_track", "Harcamaları kaydettim", "", "BOOL", "RATE", 90),
    M("discipline", "Disiplin skoru", "%", "NUM", "AVG", 80, { auto: "alışkanlık + standart", input: false }),
  ] },
  { key: "lang", title: "Dil öğrenme", emoji: "🌍", why: "Her dil için dakika, aktif gün, beceri dağılımı ve yeni kelime.", metrics: [], goalGroups: [] },
];

export const lifeCat = (k) => LIFE_CATS.find((c) => c.key === k);
export const metricDef = (k) => LIFE_CATS.flatMap((c) => c.metrics).find((m) => m.key === k);

export const CEFR = ["A0", "A1", "A2", "B1", "B2", "C1", "C2"];
export const LANG_SKILLS = ["Dinleme", "Okuma", "Konuşma", "Yazma", "Kelime", "Dilbilgisi", "Telaffuz"];
export function skillOf(kind) {
  const k = (kind || "").toLocaleLowerCase("tr");
  if (LANG_SKILLS.includes(kind)) return kind;
  if (k.includes("konuşma")) return "Konuşma";
  if (k.includes("kelime") || k.includes("kart")) return "Kelime";
  return "Genel";
}
export const CAN_DO = {
  A1: ["Kendimi ve ailemi tanıtabilirim", "Sayılar, saat, fiyat sorup anlayabilirim", "Basit sorulara kısa cevap veririm", "Bir form doldurabilirim"],
  A2: ["Alışveriş, yol tarifi, sipariş konuşabilirim", "Geçmişte ne yaptığımı anlatabilirim", "Kısa mesaj ve e-posta yazabilirim", "Yavaş konuşulan duyuruların ana fikrini anlarım"],
  B1: ["İş ve okul konularında sohbet sürdürebilirim", "Bir olayı ve fikrimi gerekçesiyle anlatabilirim", "Net konuşulan dizi/podcast'in çoğunu anlarım", "Bilinen konularda bağlantılı metin yazarım"],
  B2: ["Ana dili konuşanla zorlanmadan tartışabilirim", "Haber ve makaleleri anlarım", "Artı-eksi tartan ayrıntılı metin yazarım", "Teknik bir konuyu kendi alanımda anlatırım"],
  C1: ["Uzun ve karmaşık metinleri, ima edileni de anlarım", "Kelime aramadan akıcı konuşurum", "İş toplantısı ve sunum yapabilirim", "İyi kurgulanmış ayrıntılı metin yazarım"],
  C2: ["Duyduğum ve okuduğum hemen her şeyi anlarım", "İnce anlam farklarını ifade ederim", "Kaynakları özetleyip tutarlı sunarım"],
};
export function langRoadmap(key, label) {
  switch (key) {
    case "ru": return ["Kiril alfabesi: 33 harfi oku ve yaz", "Vurgu ve ses kuralları (o→a, sert/yumuşak harfler)", "İlk 300 kelime (kart)",
      "Şimdiki zaman fiil çekimi (1. ve 2. grup)", "Altı hâl (padej): yalın, -i, -e, -de, -le, -den", "Fiil görünüşü: tamamlanmış / tamamlanmamış",
      "Hareket fiilleri (идти / ходить)", "1000 kelime + yavaş podcast", "Kısa öykü okuma (adapte metin)"];
    case "ar": return ["Elifba: 28 harf, harfin baştaki/ortadaki/sondaki hâli", "Harekeler, şedde, tenvin; harekeli okuma", "Güneş ve ay harfleri",
      "Kök–kalıp sistemi (3 harfli kökler)", "Zamirler ve isim cümlesi", "Mazi ve muzari fiil çekimi", "En sık 500 kelime",
      "İdafe ve sıfat tamlaması", "Harekesiz kısa metin okuma"];
    case "en": return ["Ders öncesi 5 cümle hazırlığı rutini", "En sık 2000 kelime", "Zamanlar: present / past / perfect farkı",
      "Konuşma kalıpları: fikir belirtme, katılma, itiraz", "Altyazılı dizi → İngilizce altyazı → altyazısız",
      "Haftada 2 kez 10 dk sesli kayıt ve dinleme", "İş İngilizcesi: e-posta ve toplantı dili", "B2: haber/makale okuma alışkanlığı"];
    case "ot": return ["Arap harflerini tanı (Arapça adım 1)", "Türkçe ses değerleri: elif, vav, ye ile ünlüler", "Türkçe kelime okuma (ek ve kök ayrımı)",
      "Sık Arapça/Farsça kalıplar (tamlamalar)", "Matbu (nesih) kısa metin", "Gazete başlıkları ve kitap kapakları", "Rik'a yazıya giriş"];
    default: return [`${label} alfabesi ve telaffuz kuralları`, "İlk 300 kelime (kart)", "Temel cümle yapısı ve şimdiki zaman",
      "Günlük kalıplar: tanışma, sipariş, yol sorma", "Geçmiş ve gelecek zaman", "1000 kelime + yavaş podcast", "Kısa metin okuma ve 1 dk konuşma kaydı"];
  }
}

/** Hedefin bir aydaki (birikimli) değeri. */
export function goalValueAt(g, ym) {
  let best = null;
  for (const [k, v] of Object.entries(g.progress || {})) if (k <= ym && (best == null || k > best)) best = k;
  return best == null ? null : g.progress[best];
}

export const targetOf = (def, t) => (t[def.key] ?? def.target);

/**
 * Bir günün değeri: elle girilen > otomatik. i = girdiler (bkz. inputs.js):
 * life, months, goals, targets, off(Set), bodyDays, sessions, projects, days, dayPct(d), langLogs, words, langs, langCfg(k), stepGoal, weeks, weights, startKg, targetKg, kpiTargets, split, focus, valueAdd
 */
export function dayValue(key, d, i) {
  const m = i.life[d] || {};
  if (m[key] != null) return m[key];
  switch (key) {
    case "energy": return m.k_h_enerji != null ? clamp(m.k_h_enerji / 2, 1, 5) : null;
    case "emotional": return m.k_h_duygusal != null ? clamp(m.k_h_duygusal / 2, 1, 5) : null;
    case "mental": return m.k_h_mental != null ? clamp(m.k_h_mental / 2, 1, 5) : null;
    case "unwind": return m.k_s_kafa ?? null;
    case "morning": return m.k_g_sabah ?? null;
    case "sleep_h": return m.auto_sleep ?? null;
    case "steps": { const s = i.bodyDays[d]?.steps; return s > 0 ? s : null; }
    case "deep": { const v = sum(i.sessions.filter((s) => s.kind === "deep" && s.date === d).map((s) => s.minutes)); return v > 0 ? v : null; }
    case "hobby_min": {
      const hob = new Set(i.projects.filter((p) => p.kind === "hobby").map((p) => p.id));
      const v = sum(i.sessions.filter((s) => s.date === d && (s.kind === "practice" || hob.has(s.projectId))).map((s) => s.minutes));
      return v > 0 ? v : null;
    }
    case "social": return m.auto_social ?? null;
    case "unload": { const c = i.days[d]?.closing; return c && ((c.good || "").trim() || (c.bad || "").trim() || (c.top || "").trim()) ? 1 : null; }
    case "planned": return (i.days[d]?.priority || "").trim() ? 1 : null;
    case "clean_ratio": { if (m.clean == null) return null; const t = m.meals ?? 3; return t <= 0 ? null : clamp(m.clean / t * 100, 0, 100); }
    case "discipline": { const p = i.dayPct(d); return p == null ? null : p * 100; }
    case "active": {
      const st = dayValue("steps", d, i) ?? 0;
      const am = m.active_min ?? 0;
      const mv = (i.bodyDays[d]?.moves || []).length > 0;
      if (st === 0 && am === 0 && !mv) return null;
      return st >= i.stepGoal || am >= 30 || mv ? 100 : 0;
    }
    default: return null;
  }
}

export function fmt(v, unit) {
  const n = v >= 100 || v === Math.trunc(v) ? thousands(v) : one(v);
  if (unit === "") return n;
  if (unit === "%") return `%${n}`;
  if (unit === "₺") return `${n} ₺`;
  return unit.startsWith("/") ? `${n}${unit}` : `${n} ${unit}`;
}
const hhmm = (min) => { const m = ((min % 1440) + 1440) % 1440; return `${String(trunc(m / 60)).padStart(2, "0")}:${String(trunc(m % 60)).padStart(2, "0")}`; };
function sd(v) { if (v.length < 3) return null; const a = avg(v); return Math.sqrt(sum(v.map((x) => (x - a) * (x - a))) / v.length); }
const unwrapNight = (v) => v.map((x) => (x < 720 ? x + 1440 : x));

/** [değer, metin, veri günü, 0..1 puan] */
function evalMetric(def, dates, ym, i) {
  const t = targetOf(def, i.targets);
  if (def.kind === "MONTH") {
    const mm = i.months[ym] || {};
    let v;
    if (def.key === "save_rate") { const inc = mm.income, sav = mm.saved; v = inc != null && inc > 0 && sav != null ? sav / inc * 100 : null; }
    else v = mm[def.key] ?? null;
    const score = v == null || t <= 0 || def.eval === "NONE" ? null : def.higherBetter ? clamp(v / t, 0, 1) : v <= t ? 1 : clamp(t / v, 0, 1);
    return [v, v != null ? fmt(v, def.unit) : "—", v == null ? 0 : 1, score];
  }
  if (def.key === "sleep_sd") {
    const v = dates.map((d) => dayValue("sleep_h", d, i)).filter((x) => x != null);
    const s0 = sd(v); const s = s0 == null ? null : s0 * 60;
    const score = s == null ? null : s <= t ? 1 : clamp(t / s, 0, 1);
    return [s, s != null ? `±${trunc(s)} dk` : "en az 3 gün", v.length, score];
  }
  const xs = dates.map((d) => dayValue(def.key, d, i)).filter((x) => x != null);
  const n = xs.length;
  if (n === 0) return [null, "—", 0, null];
  switch (def.eval) {
    case "AVG": {
      const a = avg(xs);
      const score = t <= 0 ? null : def.higherBetter ? clamp(a / t, 0, 1) : a <= t ? 1 : clamp(t / a, 0, 1);
      return [a, fmt(a, def.unit), n, score];
    }
    case "RATE": {
      const y = xs.filter((x) => x > 0).length; const r = y * 100 / n;
      return [r, `%${trunc(r)} (${y}/${n} gün)`, n, t <= 0 ? null : clamp(r / t, 0, 1)];
    }
    case "SUM": { const s = sum(xs); return [s, fmt(s, def.unit), n, t <= 0 ? null : clamp(s / t, 0, 1)]; }
    case "SD": {
      const u = unwrapNight(xs); const s = sd(u); const a = avg(u);
      return [s, (s != null ? `±${trunc(s)} dk` : "en az 3 gün") + ` · ort. ${hhmm(a)}`, n, s == null ? null : s <= t ? 1 : clamp(t / s, 0, 1)];
    }
    case "LIMIT": { const ok = xs.filter((x) => x <= t).length; const r = ok * 100 / n; return [r, `%${trunc(r)} gün limitte (ort. ${fmt(avg(xs), def.unit)})`, n, r / 100]; }
    case "COUNT": { const c = xs.filter((x) => x > 0).length; return [c, fmt(c, "gün"), n, c <= t ? 1 : clamp(t / c, 0, 1)]; }
    default: return [avg(xs), "ort. " + fmt(avg(xs), def.unit), n, null];
  }
}

function targetText(def, t) {
  if (def.eval === "NONE") return "";
  if (t <= 0) return "hedef yok";
  if (def.eval === "RATE") return `%${trunc(t)} gün`;
  if (def.eval === "SD") return def.unit.startsWith("dk") ? `±${trunc(t)} dk` : `±${trunc(t * 60)} dk`;
  if (def.eval === "LIMIT") return "≤ " + fmt(t, def.unit) + "/gün";
  if (def.eval === "COUNT") return "≤ " + fmt(t, "gün");
  if (def.eval === "SUM") return fmt(t, def.unit) + "/ay";
  return (def.higherBetter ? "≥ " : "≤ ") + fmt(t, def.unit);
}

const catScore = (rows) => { const s = rows.map((r) => r.score).filter((x) => x != null); return s.length ? trunc(avg(s) * 100) : null; };

export function monthReport(ym, today, i) {
  const dates = monthDates(ym, today);
  const prevYm = ymAdd(ym, -1);
  const prevDates = monthDates(prevYm, today);
  const cats = LIFE_CATS.filter((c) => !i.off.has(c.key)).map((cat) => {
    if (cat.key === "career" || cat.key === "assets") return goalReport(cat, ym, i);
    if (cat.key === "lang") return langReport(cat, ym, dates, prevDates, i);
    const rows = cat.metrics.filter((d) => d.eval !== "NONE").map((def) => {
      const [v, txt, days, score] = evalMetric(def, dates, ym, i);
      const [pv, ptxt] = evalMetric(def, prevDates, prevYm, i);
      let trend = 0;
      if (v != null && pv != null && v !== pv) {
        const up = v > pv;
        const good = def.eval === "SD" || def.eval === "COUNT" ? !up : def.eval === "LIMIT" ? up : up === def.higherBetter;
        trend = good ? 1 : -1;
      }
      return { key: def.key, label: def.label, target: targetText(def, targetOf(def, i.targets)), result: txt, days, score, prev: pv != null ? ptxt : null, trend };
    });
    const all = rows.concat(cat.goalGroups.length ? goalReport(cat, ym, i).rows : []);
    return { cat, rows: all, score: catScore(all), note: "" };
  });
  const sc = cats.map((c) => c.score).filter((x) => x != null);
  const withScore = cats.filter((c) => c.score != null);
  return {
    ym, cats,
    score: sc.length ? trunc(avg(sc)) : null,
    best: withScore.reduce((a, c) => (a == null || c.score > a.score ? c : a), null),
    worst: withScore.reduce((a, c) => (a == null || c.score < a.score ? c : a), null),
  };
}

function goalReport(cat, ym, i) {
  const prevKey = ymAdd(ym, -1);
  const gs = i.goals.filter((g) => g.cat === cat.key && !g.archived);
  const rows = gs.map((g) => {
    const v = goalValueAt(g, ym); const pv = goalValueAt(g, prevKey);
    const group = (cat.goalGroups.find((x) => x[0] === g.group) || [null, ""])[1];
    const score = v == null || g.target <= 0 ? null : clamp(v / g.target, 0, 1);
    const dl = g.deadline ? ` · ${Number(g.deadline.slice(5, 7))}/${g.deadline.slice(0, 4)}` : "";
    return {
      key: g.id, label: `${g.title} · ${group}`, target: fmt(g.target, g.unit) + dl,
      result: v != null ? fmt(v, g.unit) + ` (%${trunc((score ?? 0) * 100)})` : "bu ay girilmedi",
      days: g.progress && ym in g.progress ? 1 : 0, score, prev: pv != null ? fmt(pv, g.unit) : null,
      trend: v != null && pv != null ? (v > pv ? 1 : v < pv ? -1 : 0) : 0,
    };
  });
  return { cat, rows, score: catScore(rows), note: gs.length ? "" : "Henüz hedef yok" };
}

function langReport(cat, ym, dates, prev, i) {
  const ds = new Set(dates), ps = new Set(prev);
  const rows = i.langs.filter((l) => i.langCfg(l.key).active || i.langLogs.some((x) => x.lang === l.key && ds.has(x.date))).flatMap((def) => {
    const cfg = i.langCfg(def.key);
    const logs = i.langLogs.filter((x) => x.lang === def.key && ds.has(x.date));
    const plogs = i.langLogs.filter((x) => x.lang === def.key && ps.has(x.date));
    const min = sum(logs.map((x) => x.minutes)); const pmin = sum(plogs.map((x) => x.minutes));
    const goal = cfg.goalMin * dates.length;
    const activeDays = new Set(logs.map((x) => x.date)).size;
    const newWords = i.words.filter((w) => w.lang === def.key && ds.has(w.createdAt)).length;
    const bySkill = {};
    for (const l of logs) { const s = skillOf(l.kind); bySkill[s] = (bySkill[s] || 0) + l.minutes; }
    const skills = Object.entries(bySkill).sort((a, b) => b[1] - a[1]).map(([k, v]) => `${k} ${v}`).join(", ");
    const out = [
      { key: `${def.key}_min`, label: `${def.flag} ${def.label} · süre`, target: `${cfg.goalMin} dk/gün`, result: `${min} dk`, days: activeDays,
        score: goal === 0 ? null : clamp(min / goal, 0, 1), prev: `${pmin} dk`, trend: min > pmin ? 1 : min < pmin ? -1 : 0 },
      { key: `${def.key}_days`, label: `${def.flag} ${def.label} · aktif gün`, target: "%80 gün",
        result: `%${dates.length ? trunc(activeDays * 100 / dates.length) : 0} (${activeDays}/${dates.length})`, days: activeDays,
        score: dates.length ? clamp(activeDays / dates.length / 0.8, 0, 1) : null, prev: null, trend: 0 },
      { key: `${def.key}_words`, label: `${def.flag} ${def.label} · yeni kelime`, target: `${cfg.goalWords * 20}/ay`, result: `${newWords}`, days: newWords,
        score: cfg.goalWords <= 0 ? null : clamp(newWords / (cfg.goalWords * 20), 0, 1), prev: null, trend: 0 },
    ];
    if (skills.trim()) out.push({ key: `${def.key}_skills`, label: `${def.flag} beceri dağılımı (dk)`, target: "", result: skills, days: activeDays, score: null, prev: null, trend: 0 });
    return out;
  });
  return { cat, rows, score: catScore(rows), note: "" };
}

export const status = (s) => (s == null ? "—" : s >= 0.9 ? "✅" : s >= 0.6 ? "🟡" : "🔴");

export function reportMarkdown(r) {
  const ay = new Date(Number(r.ym.slice(0, 4)), Number(r.ym.slice(5, 7)) - 1, 1).toLocaleDateString("tr-TR", { month: "long" });
  let s = `# Gelisio aylık karne · ${ay.charAt(0).toLocaleUpperCase("tr") + ay.slice(1)} ${r.ym.slice(0, 4)}\n\n`;
  if (r.score != null) s += `**Genel puan: ${r.score}/100**\n\n`;
  for (const c of r.cats) {
    s += `## ${c.cat.emoji} ${c.cat.title}${c.score != null ? ` · ${c.score}/100` : ""}\n\n`;
    if (!c.rows.length) { s += (c.note || "Veri yok") + "\n\n"; continue; }
    s += "| Ölçüt | Hedef | Sonuç | Gün | Durum |\n|---|---|---|---|---|\n";
    for (const x of c.rows) s += `| ${x.label} | ${x.target} | ${x.result} | ${x.days} | ${status(x.score)} |\n`;
    s += "\n";
  }
  return s;
}

/** Yaşam karnesi ile 44 KPI'ın aynı şeyi iki kez sormaması için ortak değerler. */
export const SHARED_BY_KPI = { energy: "h_enerji", emotional: "h_duygusal", mental: "h_mental", unwind: "s_kafa", morning: "g_sabah" };
export { addDays };
