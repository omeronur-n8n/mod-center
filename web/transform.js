// Dönüşüm mantığı (Android'deki data/Transform.kt ile aynı kurallar). Tarihler "YYYY-MM-DD" metni.
const pad = (n) => String(n).padStart(2, "0");
export const key = (d) => `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`;
const parse = (s) => { const [y, m, d] = s.split("-").map(Number); return new Date(y, m - 1, d); };
export const addDays = (s, n) => { const d = parse(s); d.setDate(d.getDate() + n); return key(d); };
export const diffDays = (a, b) => Math.round((parse(b) - parse(a)) / 86400000);
export const dow = (s) => ((parse(s).getDay() + 6) % 7) + 1;
export const weekStart = (s) => addDays(s, -(dow(s) - 1));

export const AREAS = [["body", "Beden"], ["style", "Stil"], ["mind", "Zihin"], ["work", "İş"], ["social", "Sosyal"]];
export const areaLabel = (k) => (AREAS.find((a) => a[0] === k) || AREAS[2])[1];

export const normStd = (id, d) => ({
  id,
  title: d.title || "",
  why: d.why || "",
  area: AREAS.some((a) => a[0] === d.area) ? d.area : "mind",
  kind: d.kind === "dont" ? "dont" : "do",
  days: Array.isArray(d.days) ? d.days.map(Number) : [1, 2, 3, 4, 5, 6, 7],
  everyDays: Number(d.everyDays) || 0,
  time: d.time || "",
  metric: d.metric || "",
  source: d.source || "",
  order: Number(d.order) || 0,
  archived: !!d.archived,
  createdAt: d.createdAt || key(new Date()),
});

export const kept = (sidx, id, d) => sidx[id]?.[d];

export function lastKept(s, sidx, before) {
  const m = sidx[s.id];
  if (!m) return null;
  let best = null;
  for (const [d, v] of Object.entries(m)) if (v && d < before && (!best || d > best)) best = d;
  return best;
}

/** O gün listede olmalı mı? Kayıt varsa her zaman; yoksa gün ve periyot kuralı. */
export function isDue(s, sidx, d) {
  if (s.archived || d < s.createdAt) return false;
  if (kept(sidx, s.id, d) !== undefined) return true;
  if (!s.days.includes(dow(d))) return false;
  if (s.everyDays <= 1) return true;
  const last = lastKept(s, sidx, d);
  return !last || diffDays(last, d) >= s.everyDays;
}

export function overdueDays(s, sidx, d) {
  if (s.everyDays <= 1) return 0;
  const last = lastKept(s, sidx, d);
  return last ? Math.max(0, diffDays(last, d) - s.everyDays) : 0;
}

export function nextDue(s, sidx, from) {
  for (let i = 0; i <= 60; i++) {
    const d = addDays(from, i);
    if (kept(sidx, s.id, d) === true) continue;
    if (isDue(s, sidx, d)) return d;
  }
  return null;
}

/** habitsDue(d) → [{done}] dışarıdan verilir (alışkanlık motoru app.js'te). */
export function dayScore(d, habitRows, stds, sidx) {
  const ss = stds.filter((s) => isDue(s, sidx, d));
  const done = habitRows.filter((h) => h.done).length + ss.filter((s) => kept(sidx, s.id, d) === true).length;
  const due = habitRows.length + ss.length;
  return { due, done, pct: due ? done / due : null };
}

export function weeklyAverages(ws) {
  const g = {};
  ws.forEach((w) => { (g[weekStart(w.date)] ||= []).push(w.kg); });
  return Object.entries(g).sort((a, b) => a[0].localeCompare(b[0])).map(([w, v]) => [w, v.reduce((a, b) => a + b, 0) / v.length]);
}

export function planAlerts(ws) {
  const w = weeklyAverages(ws);
  if (w.length < 2) return [];
  const rates = w.slice(1).map((x, i) => w[i][1] - x[1]);
  const out = [];
  const l3 = rates.slice(-3);
  if (l3.length === 3 && l3.every((r) => r > 1)) out.push("3 haftadır haftada 1 kg'dan hızlı gidiyorsun. Plan: kaloriyi 100–200 artır (kas ve safra riski).");
  if (l3.length === 3 && l3.every((r) => r < 0.3 && r > -0.1)) out.push("3 haftadır haftada 0,3 kg'ın altında. Plan: önce porsiyonu tartıyla doğrula, sonra açığı 100–150 kcal büyüt ya da adımı artır.");
  const l2 = rates.slice(-2);
  if (l2.length === 2 && l2.every((r) => Math.abs(r) < 0.1)) out.push("2 haftadır kilo sabit. Plan: kayıt ve porsiyon doğruluğunu kontrol et; sonra 100–150 kcal düş ya da adımı artır.");
  if (w.length <= 2 && rates[rates.length - 1] > 1.2) out.push("İlk haftalardaki hızlı düşüşün büyük kısmı su. Bunu kalıcı hız sanıp kaloriyi kısma.");
  return out;
}

export function phaseIndex(start, today) {
  if (!start) return 0;
  const week = Math.floor(diffDays(start, today) / 7);
  return week < 1 ? 0 : week < 3 ? 1 : week < 9 ? 2 : 3;
}

export const seasonOf = (d) => { const m = parse(d).getMonth() + 1; return m >= 5 && m <= 9 ? "summer" : "winter"; };

export function suggestOutfit(season, count, logs, today) {
  const past = Object.entries(logs).filter(([d, o]) => o.season === season && d < today);
  const lastOf = (i) => past.filter(([, o]) => o.idx === i).map(([d]) => d).sort().pop() || null;
  const lastWorn = past.sort((a, b) => a[0].localeCompare(b[0])).pop();
  const start = lastWorn ? lastWorn[1].idx : -1;
  for (let k = 1; k <= count; k++) {
    const i = (start + k) % count;
    const d = lastOf(i);
    if (!d || diffDays(d, today) >= 14) return i;
  }
  let best = 0, bestD = "9999";
  for (let i = 0; i < count; i++) { const d = lastOf(i) || "0000"; if (d < bestD) { best = i; bestD = d; } }
  return best;
}

export function wornWithin14(season, idx, logs, today) {
  return Object.entries(logs).filter(([d, o]) => o.season === season && o.idx === idx && d < today && diffDays(d, today) < 14).map(([d]) => d).sort().pop() || null;
}

export const LEVELS = {
  calm: { label: "Sakin", interval: 0, repeats: 0, sweeps: [] },
  push: { label: "Israrcı", interval: 60, repeats: 3, sweeps: ["12:00", "16:00", "20:00", "22:00"] },
  brutal: { label: "Acımasız", interval: 30, repeats: 8, sweeps: ["10:00", "12:00", "14:00", "16:00", "18:00", "20:00", "21:30", "22:45"] },
};
export const level = (k) => LEVELS[k] || LEVELS.brutal;

export const MEAL_SLOTS = [["breakfast", "Kahvaltı"], ["lunch", "Öğle"], ["snack", "Ara öğün"], ["dinner", "Akşam"]];
export const PROTEIN_TARGET = 130;
const MIN_P = { breakfast: 30, lunch: 35, snack: 12, dinner: 35 };
const epochDay = (d) => Math.round((Date.UTC(...d.split("-").map((x, i) => (i === 1 ? x - 1 : +x)))) / 86400000);

/** Android'deki dayPlan ile aynı: döngü + protein hedefi; kullanıcının seçtiğine dokunmaz. */
let planHook = null;
/** Aylık sağlık planı varsa öğünler ondan gelir (app.js kurar). */
export const setPlanHook = (f) => { planHook = f; };
export function mealOptions(slot, date, cat) { return (planHook && planHook.options(slot, date)) || cat?.meals?.[slot] || []; }
export function dayPlan(date, cat, bd, session) {
  if (planHook) { const r = planHook.day(date, bd); if (r) return r; }
  const plan = {}, fixed = new Set();
  const pref = (slot, list) => (session && (slot === "breakfast" || slot === "snack") ? (list.filter((m) => m.tags.includes("seans")).length ? list.filter((m) => m.tags.includes("seans")) : list) : list);
  MEAL_SLOTS.forEach(([slot], off) => {
    const list = cat?.meals?.[slot] || [];
    if (!list.length) return;
    const picked = bd?.meals?.[slot] && list.find((m) => m.id === bd.meals[slot]);
    if (picked) { plan[slot] = picked; fixed.add(slot); return; }
    let pool = list.filter((m) => m.protein >= (MIN_P[slot] || 0));
    if (!pool.length) pool = list;
    pool = pref(slot, pool);
    plan[slot] = pool[(epochDay(date) + off * 3) % pool.length];
  });
  for (let g = 0; g < 4; g++) {
    const sum = Object.values(plan).reduce((a, m) => a + m.protein, 0);
    if (sum >= PROTEIN_TARGET) break;
    let best = null;
    Object.keys(plan).filter((s) => !fixed.has(s)).forEach((slot) => {
      const opts = pref(slot, cat.meals[slot]);
      const top = opts.reduce((a, b) => (b.protein > a.protein ? b : a));
      const gain = top.protein - plan[slot].protein;
      if (gain > 0 && (!best || gain > best[2])) best = [slot, top, gain];
    });
    if (!best) break;
    plan[best[0]] = best[1]; fixed.add(best[0]);
  }
  return plan;
}

/* ---------- Diller ---------- */
export const LANGS = [
  { key: "ru", label: "Rusça", flag: "🇷🇺", def: { active: true, goalMin: 30, goalWords: 10, courseDays: [], courseTime: "", level: "A2 kurs (12 Aralık) · Busuu: alfabe" }, tip: "Önce alfabe: her gün 3 harf ve onlarla 5 kelime. Kurs günü dersten önce 10 dk Busuu tekrarı." },
  { key: "en", label: "İngilizce", flag: "🇬🇧", def: { active: true, goalMin: 30, goalWords: 10, courseDays: [], courseTime: "", level: "Kurs + Busuu" }, tip: "Speaking'de kaybolmamak için: dersten önce konuyu tahmin et, 5 cümleni hazırla, anlamadığında sormayı alışkanlık yap." },
  { key: "ar", label: "Arapça", flag: "🇸🇦", def: { active: true, goalMin: 15, goalWords: 5, courseDays: [], courseTime: "", level: "Yeniden başlangıç" }, tip: "Bildiğini hatırlamak sıfırdan öğrenmekten hızlıdır: harfler ve harekeler, sonra sık kullanılan 100 kelime." },
  { key: "ot", label: "Osmanlıca", flag: "📜", def: { active: false, goalMin: 10, goalWords: 3, courseDays: [], courseTime: "", level: "Arapça harflerden sonra" }, tip: "Arapça harfleri oturunca başla: önce elifba ile Türkçe kelime okumak, sonra kısa metinler." },
];
export const SPEAKING_PREP = [
  "Bugünkü konuyu tahmin et ve onunla ilgili 10 kelime çıkar.",
  "Kendinle ilgili 5 cümle yaz: işin, hafta sonun, bir planın.",
  "Hocaya soracağın 2 soru hazırla.",
  "Anlamadığında söyleyeceğin cümleyi ezberle: \"Could you say that again more slowly?\"",
  "Derste en az bir kez gönüllü konuş; yanlış olsa da.",
];
export const langCfg = (p, k) => ({ ...(LANGS.find((l) => l.key === k)?.def || { active: true, goalMin: 15, goalWords: 5, courseDays: [], courseTime: "", level: "" }), ...((p.langs || {})[k] || {}) });
export const CUSTOM_TIP = "Her gün aynı saatte kısa çalış: 10 kelime + 5 dk dinleme. Haftada bir öğrendiklerinle 5 cümle kur.";
export const LANG_SUGGESTIONS = [["Almanca", "🇩🇪"], ["Fransızca", "🇫🇷"], ["İspanyolca", "🇪🇸"], ["İtalyanca", "🇮🇹"], ["Japonca", "🇯🇵"], ["Korece", "🇰🇷"], ["Çince", "🇨🇳"], ["Farsça", "🇮🇷"], ["Yunanca", "🇬🇷"], ["Portekizce", "🇵🇹"], ["Hollandaca", "🇳🇱"]];
export const flagFor = (n) => (LANG_SUGGESTIONS.find(([x]) => x.toLocaleLowerCase("tr") === n.trim().toLocaleLowerCase("tr")) || [0, "🌐"])[1];
/** Yerleşik diller + eklenen diller (anahtar eklenme zamanı içerdiği için sıralı). */
export const allLangs = (p) => [...LANGS, ...Object.entries(p.langs || {}).filter(([, c]) => c.custom).sort(([a], [b]) => (a < b ? -1 : 1))
  .map(([key, c]) => ({ key, label: c.label || key, flag: c.flag || "🌐", def: c, tip: CUSTOM_TIP, custom: true }))];
export const langMinutes = (logs, lang, from, to) => logs.filter((l) => (!lang || l.lang === lang) && l.date >= from && l.date <= to).reduce((a, l) => a + l.minutes, 0);
export function langStreak(logs, lang, today) {
  const days = new Set(logs.filter((l) => !lang || l.lang === lang).map((l) => l.date));
  let d = days.has(today) ? today : addDays(today, -1), n = 0;
  while (days.has(d)) { n++; d = addDays(d, -1); }
  return n;
}

/* ---------- Avatar (SVG) ---------- */
const CLOTH = [["koyu yeşil", "#2F3B2B"], ["haki", "#5E6544"], ["zeytin", "#55603A"], ["yeşil", "#3E5A3A"], ["bordo", "#6A1C2C"], ["lacivert", "#1E2A47"], ["siyah", "#1A1A1D"], ["beyaz", "#ECEAE6"],
  ["açık mavi", "#A9C8E6"], ["mavi", "#3B5B8A"], ["antrasit", "#3A3D42"], ["gri", "#6E7075"], ["pembe", "#E6A2B2"], ["lila", "#B6A3D6"], ["sarı", "#E2C25B"], ["ekru", "#E7DEC8"], ["krem", "#E7DEC8"], ["kahverengi", "#5B3A29"], ["kot", "#3D5A80"]];
const cloth = (t, fb = "#3A3D42") => (CLOTH.find(([k]) => t.toLocaleLowerCase("tr").includes(k)) || [0, fb])[1];
/* 3D (Memoji tarzı) avatar: hacim gradyanlarla verilir. heavy: 0 = hedef kilo, 1 = başlangıç kilosu. */
const hx = (c) => { const n = parseInt(c.slice(1), 16); return [(n >> 16) & 255, (n >> 8) & 255, n & 255]; };
const mix = (c, t, k) => { const a = hx(c), b = hx(t); return "#" + a.map((v, i) => Math.round(v + (b[i] - v) * k).toString(16).padStart(2, "0")).join(""); };
const lite = (c, k) => mix(c, "#ffffff", k), dark = (c, k) => mix(c, "#000000", k);
let avN = 0;
export function avatarSVG(cfg, heavy, top, bottom, shoes, w = 140) {
  const id = "av" + (++avN);
  const h = Math.max(0, Math.min(1.2, heavy || 0));
  const parts = top.split("+").map((s) => s.trim()).filter(Boolean);
  const openP = parts.find((p) => p.includes("önü açık") || p.includes("mont"));
  const colP = parts.find((p) => p.includes("yaka") && p !== openP);
  const baseP = parts.find((p) => p !== openP && p !== colP) || openP || colP || top;
  const base = cloth(baseP), open = openP ? cloth(openP) : null, collar = colP ? cloth(colP) : null;
  const turtle = /kazak|balıkçı/i.test(baseP);
  const legs = cloth(bottom, "#3D5A80"), shoe = /beyaz/i.test(shoes) ? "#F1F0EC" : cloth(shoes, "#1A1A1D");
  const skin = cfg?.skin || "#E6BC9E", hair = cfg?.hair || "#241A16";
  const beard = cfg?.beard !== false, glasses = cfg?.glasses !== false;
  // Gradyan: sol üstten ışık, kenarlar koyu → hacim
  const grads = [];
  const g = (name, c, fx = 0.35, fy = 0.3, lk = 0.28, dk = 0.32) => {
    grads.push(`<radialGradient id="${id}${name}" cx="${fx}" cy="${fy}" r="0.85" fx="${fx}" fy="${fy}"><stop offset="0" stop-color="${lite(c, lk)}"/><stop offset=".55" stop-color="${c}"/><stop offset="1" stop-color="${dark(c, dk)}"/></radialGradient>`);
    return `url(#${id}${name})`;
  };
  const cx = 50;
  // Gövde ölçüleri (kilo ile genişler, göbek öne çıkar)
  const sw = 20 * (1 + 0.3 * h), ww = sw * (0.82 + 0.24 * h), bul = 0.5 + 6.5 * h;
  const ty = 72, by = 112;
  // Baş ölçüleri (kilo ile yanak/çene dolgunlaşır)
  const hw = 21 * (1 + 0.1 * h), jaw = hw * (0.7 + 0.22 * h), chinY = 63.5 + 2.2 * h, hy = 12;
  const legW = 11.5 * (1 + 0.22 * h), armW = 9.5 * (1 + 0.2 * h);
  const fSkin = g("sk", skin, 0.38, 0.3, 0.22, 0.2), fLegs = g("lg", legs, 0.3, 0.2, 0.2, 0.4), fShoe = g("sh", shoe, 0.35, 0.2, 0.35, 0.45);
  const fBase = g("bs", base, 0.32, 0.25, 0.25, 0.42), fArm = g("ar", open || base, 0.3, 0.2, 0.22, 0.45);
  const fHair = g("hr", hair, 0.4, 0.15, 0.3, 0.35), fHand = g("hd", skin, 0.35, 0.3, 0.25, 0.25);
  const torso = `M${cx - sw + 6} ${ty} Q${cx} ${ty - 4} ${cx + sw - 6} ${ty} Q${cx + sw + 1} ${ty + 1} ${cx + sw} ${ty + 10} C${cx + sw + bul} ${ty + 24} ${cx + ww + bul} ${by - 6} ${cx + ww} ${by} Q${cx} ${by + 5} ${cx - ww} ${by} C${cx - ww - bul} ${by - 6} ${cx - sw - bul} ${ty + 24} ${cx - sw} ${ty + 10} Q${cx - sw - 1} ${ty + 1} ${cx - sw + 6} ${ty}Z`;
  let s = `<svg viewBox="0 0 100 132" width="${w}" height="${w * 1.32}" role="img" aria-label="3D avatar">`;
  let b = "";
  b += `<ellipse cx="${cx}" cy="128" rx="${26 + 6 * h}" ry="3" fill="rgba(0,0,0,.28)"/>`;
  // Bacaklar + ayakkabılar
  [-1, 1].forEach((d) => {
    const lx = d < 0 ? cx - 1 - legW : cx + 1;
    b += `<rect x="${lx}" y="${by - 4}" width="${legW}" height="${19}" rx="${legW / 2.4}" fill="${fLegs}"/>`;
    const sx = d < 0 ? lx - 2.5 : lx - 0.5;
    b += `<rect x="${sx}" y="${by + 11}" width="${legW + 3}" height="7" rx="3.5" fill="${fShoe}"/>`;
    b += `<rect x="${sx + 1.5}" y="${by + 11.6}" width="${legW - 1}" height="1.6" rx=".8" fill="rgba(255,255,255,.25)"/>`;
  });
  // Kollar (gövdenin arkasında) + eller
  [-1, 1].forEach((d) => {
    const ax = d < 0 ? cx - sw - armW + 3.5 : cx + sw - 3.5;
    b += `<rect x="${ax}" y="${ty + 2}" width="${armW}" height="${33}" rx="${armW / 2}" fill="${fArm}" transform="rotate(${d * 5} ${ax + armW / 2} ${ty + 2})"/>`;
    b += `<circle cx="${ax + armW / 2 + d * 2.6}" cy="${ty + 35}" r="${armW / 2.1}" fill="${fHand}"/>`;
  });
  // Gövde
  b += `<path d="${torso}" fill="${fBase}"/>`;
  if (open) {
    const fOpen = g("op", open, 0.3, 0.25, 0.22, 0.42);
    const v = sw * 0.38;
    b += `<clipPath id="${id}tc"><path d="${torso}"/></clipPath><g clip-path="url(#${id}tc)">`;
    b += `<path d="M0 ${ty - 6} L${cx - 6} ${ty - 6} L${cx - v} ${by + 6} L0 ${by + 6}Z M100 ${ty - 6} L${cx + 6} ${ty - 6} L${cx + v} ${by + 6} L100 ${by + 6}Z" fill="${fOpen}"/>`;
    b += `<path d="M${cx - 6} ${ty - 4} L${cx - 1} ${ty + 9} L${cx - 7.5} ${ty + 6}Z M${cx + 6} ${ty - 4} L${cx + 1} ${ty + 9} L${cx + 7.5} ${ty + 6}Z" fill="${dark(open, 0.25)}"/>`;
    b += `<path d="M${cx - 6} ${ty - 6} L${cx - v} ${by + 6} M${cx + 6} ${ty - 6} L${cx + v} ${by + 6}" stroke="${dark(open, 0.45)}" stroke-width=".7"/>`;
    [0, 1, 2].forEach((i) => { b += `<circle cx="${cx - v * (0.35 + i * 0.2) - 1.6}" cy="${ty + 13 + i * 9}" r="1" fill="${lite(open, 0.4)}"/>`; });
    b += `</g>`;
  }
  // Boyun (kiloyla kalınlaşır) + çene altı gölgesi
  const nw = 7 * (1 + 0.35 * h);
  b += `<rect x="${cx - nw}" y="${chinY - 6}" width="${nw * 2}" height="${ty - chinY + 8}" rx="4" fill="${fSkin}"/>`;
  b += `<ellipse cx="${cx}" cy="${chinY + 1}" rx="${nw + 1}" ry="2.6" fill="${dark(skin, 0.3)}" opacity=".45"/>`;
  if (turtle) b += `<rect x="${cx - nw - 2}" y="${ty - 7}" width="${(nw + 2) * 2}" height="9" rx="4.5" fill="${g("tn", base, 0.3, 0.2, 0.3, 0.4)}"/>`;
  else b += `<path d="M${cx - nw - 1} ${ty - 2} Q${cx} ${ty + 6} ${cx + nw + 1} ${ty - 2}" stroke="${dark(base, 0.35)}" stroke-width="1.6" fill="none" stroke-linecap="round"/>`;
  if (collar) b += `<path d="M${cx - nw - 2} ${ty - 4} L${cx - 0.5} ${ty + 5} L${cx - nw - 3} ${ty + 4}Z M${cx + nw + 2} ${ty - 4} L${cx + 0.5} ${ty + 5} L${cx + nw + 3} ${ty + 4}Z" fill="${lite(collar, 0.1)}" stroke="${dark(collar, 0.25)}" stroke-width=".4"/>`;
  // Kulaklar
  [-1, 1].forEach((d) => {
    b += `<ellipse cx="${cx + d * (hw + 0.8)}" cy="41" rx="4.3" ry="6.2" fill="${fSkin}"/><ellipse cx="${cx + d * (hw + 1.3)}" cy="41.4" rx="2" ry="3.6" fill="${dark(skin, 0.2)}"/>`;
  });
  // Yüz
  const face = `M${cx} ${hy} C${cx + hw * 0.98} ${hy} ${cx + hw} ${hy + 14} ${cx + hw} ${hy + 27} C${cx + hw} ${hy + 40} ${cx + jaw} ${chinY - 3} ${cx} ${chinY} C${cx - jaw} ${chinY - 3} ${cx - hw} ${hy + 40} ${cx - hw} ${hy + 27} C${cx - hw} ${hy + 14} ${cx - hw * 0.98} ${hy} ${cx} ${hy}Z`;
  b += `<path d="${face}" fill="${fSkin}"/>`;
  // Yanak allığı (kiloyla belirginleşir)
  b += `<ellipse cx="${cx - hw * 0.55}" cy="48" rx="${4 + 1.5 * h}" ry="2.6" fill="#E07A6A" opacity="${0.16 + 0.1 * h}"/><ellipse cx="${cx + hw * 0.55}" cy="48" rx="${4 + 1.5 * h}" ry="2.6" fill="#E07A6A" opacity="${0.16 + 0.1 * h}"/>`;
  if (beard) {
    const fBeard = g("bd", hair, 0.5, 0.2, 0.12, 0.3);
    b += `<path d="M${cx - hw + 0.3} ${hy + 29} C${cx - hw + 0.3} ${hy + 41} ${cx - jaw} ${chinY - 2} ${cx} ${chinY + 0.8} C${cx + jaw} ${chinY - 2} ${cx + hw - 0.3} ${hy + 41} ${cx + hw - 0.3} ${hy + 29} L${cx + hw - 1.6} ${hy + 29.5} C${cx + hw - 2.5} ${hy + 40} ${cx + 9} ${hy + 44.5} ${cx} ${hy + 44.8} C${cx - 9} ${hy + 44.5} ${cx - hw + 2.5} ${hy + 40} ${cx - hw + 1.6} ${hy + 29.5}Z" fill="${fBeard}" opacity=".58"/>`;
    b += `<path d="M${cx - 5.5} ${hy + 44} Q${cx} ${hy + 46} ${cx + 5.5} ${hy + 44} L${cx + 4} ${hy + 46.5} Q${cx} ${hy + 48.2} ${cx - 4} ${hy + 46.5}Z" fill="${fBeard}" opacity=".5"/>`;
    b += `<path d="M${cx - 7.5} ${hy + 38.6} Q${cx - 4} ${hy + 35.4} ${cx} ${hy + 36.8} Q${cx + 4} ${hy + 35.4} ${cx + 7.5} ${hy + 38.6} Q${cx + 4} ${hy + 38} ${cx} ${hy + 38.6} Q${cx - 4} ${hy + 38} ${cx - 7.5} ${hy + 38.6}Z" fill="${hair}" opacity=".6"/>`;
  }
  // Ağız
  b += `<path d="M${cx - 4.2} ${hy + 40.2} Q${cx} ${hy + 43.4} ${cx + 4.2} ${hy + 40.2} Q${cx} ${hy + 41.6} ${cx - 4.2} ${hy + 40.2}Z" fill="#9C4B45"/><path d="M${cx - 2.5} ${hy + 41.8} Q${cx} ${hy + 43} ${cx + 2.5} ${hy + 41.8}" stroke="#C97C72" stroke-width=".6" fill="none"/>`;
  // Burun
  b += `<ellipse cx="${cx}" cy="${hy + 31}" rx="2.9" ry="2.2" fill="${dark(skin, 0.12)}"/><ellipse cx="${cx - 0.7}" cy="${hy + 30.2}" rx="1.1" ry=".8" fill="${lite(skin, 0.5)}" opacity=".8"/>`;
  // Gözler
  [-1, 1].forEach((d) => {
    const ex = cx + d * 8.2, ey = hy + 25;
    b += `<ellipse cx="${ex}" cy="${ey}" rx="3.6" ry="2.9" fill="#fff"/><circle cx="${ex}" cy="${ey + 0.3}" r="2.3" fill="#3B2618"/><circle cx="${ex}" cy="${ey + 0.2}" r="1.2" fill="#1A0F0A"/><circle cx="${ex - 0.9}" cy="${ey - 0.8}" r=".75" fill="#fff"/>`;
    b += `<path d="M${ex - 3.9} ${ey - 0.6} Q${ex} ${ey - 4.4} ${ex + 3.9} ${ey - 0.6}" stroke="${dark(skin, 0.45)}" stroke-width=".7" fill="none"/>`;
    b += `<path d="M${ex - 4.2 * d} ${ey - 7.2} Q${ex + 0.5 * d} ${ey - 8.4} ${ex + 4.6 * d} ${ey - 6.9}" stroke="${dark(hair, 0.2)}" stroke-width="2.7" fill="none" stroke-linecap="round"/>`;
  });
  // Saç: kısa yanlar, önden yukarı ve geriye taranmış hacimli üst
  b += `<path d="M${cx - hw - 0.4} ${hy + 24} C${cx - hw - 1.5} ${hy + 8} ${cx - hw + 2} ${hy - 2} ${cx - 8} ${hy - 6} C${cx - 6} ${hy - 11} ${cx + 4} ${hy - 11.5} ${cx + 10} ${hy - 7.5} C${cx + hw + 2} ${hy - 4} ${cx + hw + 2} ${hy + 10} ${cx + hw + 0.4} ${hy + 24} L${cx + hw - 1.2} ${hy + 17} C${cx + hw - 3} ${hy + 9} ${cx + 10} ${hy + 5.5} ${cx + 2} ${hy + 6.5} C${cx - 6} ${hy + 7.5} ${cx - hw + 3} ${hy + 9} ${cx - hw + 1.2} ${hy + 17}Z" fill="${fHair}"/>`;
  b += `<g stroke="${lite(hair, 0.3)}" stroke-width=".8" fill="none" stroke-linecap="round" opacity=".6"><path d="M${cx - 9} ${hy + 3} C${cx - 7} ${hy - 4} ${cx} ${hy - 8} ${cx + 8} ${hy - 6}"/><path d="M${cx - 3} ${hy + 3} C${cx - 1} ${hy - 2} ${cx + 6} ${hy - 4} ${cx + 13} ${hy - 1}"/></g>`;
  // Gözlük: ince yuvarlak metal
  if (glasses) {
    const fr = "#4F4B47";
    [-1, 1].forEach((d) => {
      const ex = cx + d * 8.2, ey = hy + 25;
      b += `<circle cx="${ex}" cy="${ey}" r="6.6" fill="rgba(220,235,255,.10)" stroke="${fr}" stroke-width=".9"/>`;
      b += `<path d="M${ex - 4.2} ${ey - 3} Q${ex - 2.5} ${ey - 5} ${ex} ${ey - 5.2}" stroke="#fff" stroke-width=".7" fill="none" opacity=".55" stroke-linecap="round"/>`;
      b += `<line x1="${cx + d * 14.8}" y1="${ey - 0.6}" x2="${cx + d * (hw + 0.5)}" y2="${ey - 1.5}" stroke="${fr}" stroke-width=".8"/>`;
    });
    b += `<path d="M${cx - 1.6} ${hy + 24.2} Q${cx} ${hy + 22.8} ${cx + 1.6} ${hy + 24.2}" stroke="${fr}" stroke-width=".8" fill="none"/>`;
  }
  return s + `<defs>${grads.join("")}</defs>` + b + "</svg>";
}

/* Nefis Yemek Tarifleri: yalnızca başlık + bağlantı; tarif sitede açılır. */
export const RECIPE_SITE = "https://www.nefisyemektarifleri.com", RECIPE_NAME = "Nefis Yemek Tarifleri";
export const recipeSearchUrl = (q) => `${RECIPE_SITE}/?s=${encodeURIComponent(q.trim())}`;
export const recipeQueryFor = (m) => {
  const n = m.name.replace(/\(.*?\)/g, "").split("+")[0].trim();
  if (!/çanta|kutu|tabağı|kahvaltılık|dışarıda|seans|günü|aile|akşam /.test(n.toLocaleLowerCase("tr"))) return n;
  const it = m.items.find((x) => !/ayran/i.test(x)); if (!it) return n;
  return it.replace(/\(.*?\)/g, "").split(/[+:/]/)[0].replace(/^[\d.,/½ ]+\s*(g|gr|ml|adet|dilim|yemek kaşığı|tatlı kaşığı|su bardağı|bardak|kase|kepçe|tabak|avuç|kutu)?\s*/i, "").trim();
};
const recipeCache = {};
const decode = (h) => { const t = document.createElement("textarea"); t.innerHTML = h; return t.value.trim(); };
export async function recipeSearch(q) {
  const key = q.trim().toLocaleLowerCase("tr");
  if (recipeCache[key]) return recipeCache[key];
  // Sitenin wp-json servisi kapalı; arama sayfası okunur. Masaüstünde yerel sunucu vekil olur (CORS yok),
  // tarayıcıda doğrudan istek CORS'a takılırsa arayüz sitede açmayı önerir.
  const url = location.port === "47815" ? `/api/tarif?s=${encodeURIComponent(q.trim())}` : recipeSearchUrl(q);
  const r = await fetch(url);
  if (!r.ok) throw new Error("HTTP " + r.status);
  const doc = new DOMParser().parseFromString(await r.text(), "text/html");
  const seen = new Set();
  const hits = [...doc.querySelectorAll("h3 a[href]")].map((a) => {
    const link = a.getAttribute("href") || "";
    const card = a.closest("h3")?.parentElement?.textContent || "";
    return { title: (a.textContent || a.getAttribute("title") || "").trim(), link, info: (card.match(/\d+-\d+ kişilik[^\n]{0,60}/) || [""])[0].trim() };
  }).filter((h) => h.title && h.link.startsWith(RECIPE_SITE + "/") && !/\/(u|kategori|ara|videolar|liste|blog|page)\//.test(h.link.slice(RECIPE_SITE.length)) && !seen.has(h.link) && seen.add(h.link));
  return (recipeCache[key] = hits);
}
