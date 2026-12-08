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
export function dayPlan(date, cat, bd, session) {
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
export const langCfg = (p, k) => ({ ...LANGS.find((l) => l.key === k).def, ...((p.langs || {})[k] || {}) });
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
export function avatarSVG(cfg, heavy, top, bottom, shoes, w = 140) {
  const h = Math.max(0, Math.min(1, heavy)), body = 1 + 0.3 * h, face = 1 + 0.12 * h;
  const parts = top.split("+").map((s) => s.trim()).filter(Boolean);
  const openP = parts.find((p) => p.includes("önü açık") || p.includes("mont"));
  const colP = parts.find((p) => p.includes("yaka") && p !== openP);
  const baseP = parts.find((p) => p !== openP && p !== colP) || openP || colP || top;
  const base = cloth(baseP), open = openP ? cloth(openP) : null, collar = colP ? cloth(colP) : null;
  const turtle = /kazak|balıkçı/i.test(baseP);
  const legs = cloth(bottom, "#3D5A80"), shoe = /beyaz/i.test(shoes) ? "#F1F0EC" : cloth(shoes, "#1A1A1D");
  const skin = cfg?.skin || "#E8BFA3", hair = cfg?.hair || "#3B2A22";
  const cx = 50, tw = 46 * body, tl = cx - tw / 2, tr = cx + tw / 2, legW = 15 * (1 + 0.25 * h), armW = 11 * (1 + 0.2 * h);
  const fw = 32 * face, hl = cx - fw / 2, hr = cx + fw / 2, hb = 52;
  const sleeve = open || base, panel = tw * 0.34;
  let s = `<svg viewBox="0 0 100 145" width="${w}" height="${w * 1.45}" role="img" aria-label="Avatar">`;
  s += `<ellipse cx="${cx}" cy="144" rx="${34 * body}" ry="3" fill="rgba(0,0,0,.25)"/>`;
  s += `<rect x="${cx - 1.5 - legW}" y="96" width="${legW}" height="42" rx="5" fill="${legs}"/><rect x="${cx + 1.5}" y="96" width="${legW}" height="42" rx="5" fill="${legs}"/>`;
  s += `<rect x="${cx - 3.5 - legW}" y="136" width="${legW + 5}" height="7" rx="3.5" fill="${shoe}"/><rect x="${cx + 0.5}" y="136" width="${legW + 5}" height="7" rx="3.5" fill="${shoe}"/>`;
  s += `<rect x="${tl - armW + 2}" y="60" width="${armW}" height="38" rx="5" fill="${sleeve}"/><rect x="${tr - 2}" y="60" width="${armW}" height="38" rx="5" fill="${sleeve}"/>`;
  s += `<circle cx="${tl - armW / 2 + 2}" cy="99" r="${armW / 2.2}" fill="${skin}"/><circle cx="${tr + armW / 2 - 2}" cy="99" r="${armW / 2.2}" fill="${skin}"/>`;
  s += `<rect x="${tl}" y="58" width="${tw}" height="44" rx="12" fill="${base}"/>`;
  s += `<rect x="${cx - 6 * face}" y="50" width="${12 * face}" height="10" rx="3" fill="${skin}"/>`;
  if (turtle) s += `<rect x="${cx - 8 * face}" y="54" width="${16 * face}" height="8" rx="3" fill="${base}"/>`;
  if (collar) s += `<path d="M${cx - 9} 57 L${cx - 1} 64 L${cx - 10} 64Z M${cx + 9} 57 L${cx + 1} 64 L${cx + 10} 64Z" fill="${collar}"/>`;
  if (open) {
    s += `<rect x="${tl}" y="58" width="${panel}" height="44" rx="12" fill="${open}"/><rect x="${tr - panel}" y="58" width="${panel}" height="44" rx="12" fill="${open}"/>`;
    [0, 1, 2].forEach((i) => { s += `<circle cx="${tl + panel - 3}" cy="${74 + i * 9}" r="1.1" fill="rgba(255,255,255,.4)"/>`; });
  }
  s += `<ellipse cx="${hl}" cy="35.5" rx="3" ry="4.5" fill="${skin}"/><ellipse cx="${hr}" cy="35.5" rx="3" ry="4.5" fill="${skin}"/>`;
  s += `<ellipse cx="${cx}" cy="33" rx="${fw / 2}" ry="19" fill="${skin}"/>`;
  if (cfg?.beard !== false) {
    s += `<path d="M${hl + 1} 33 Q${hl + 1} ${hb + 4} ${cx} ${hb + 3} Q${hr - 1} ${hb + 4} ${hr - 1} 33 L${hr - 4} 34 Q${cx + 10} 43 ${cx} 44 Q${cx - 10} 43 ${hl + 4} 34Z" fill="${hair}" opacity=".92"/>`;
    s += `<rect x="${cx - 7}" y="40" width="14" height="2.6" rx="1.3" fill="${hair}"/><line x1="${cx - 3.5}" y1="44.2" x2="${cx + 3.5}" y2="44.2" stroke="#B07A6A" stroke-width="1.2" stroke-linecap="round"/>`;
  }
  s += `<path d="M${hl - 0.5} 30 Q${hl - 1} 12 ${cx - 2} 10.5 Q${hr + 4} 10 ${hr + 0.5} 28 L${hr - 1.5} 22 Q${cx + 6} 17 ${cx - 8} 19.5 Q${hl + 4} 21 ${hl + 2} 30Z" fill="${hair}"/>`;
  s += `<line x1="${cx - 11}" y1="25.5" x2="${cx - 4}" y2="24.8" stroke="${hair}" stroke-width="1.8" stroke-linecap="round"/><line x1="${cx + 4}" y1="24.8" x2="${cx + 11}" y2="25.5" stroke="${hair}" stroke-width="1.8" stroke-linecap="round"/>`;
  s += `<circle cx="${cx - 7}" cy="29.5" r="1.4" fill="#3A2A22"/><circle cx="${cx + 7}" cy="29.5" r="1.4" fill="#3A2A22"/>`;
  if (cfg?.glasses !== false) {
    s += `<g fill="rgba(255,255,255,.09)" stroke="#C9B79C" stroke-width=".9"><circle cx="${cx - 7}" cy="29.5" r="5.6"/><circle cx="${cx + 7}" cy="29.5" r="5.6"/></g>`;
    s += `<g stroke="#C9B79C" stroke-width=".8"><line x1="${cx - 1.4}" y1="29" x2="${cx + 1.4}" y2="29"/><line x1="${cx - 12.6}" y1="29" x2="${hl + 0.5}" y2="28"/><line x1="${cx + 12.6}" y1="29" x2="${hr - 0.5}" y2="28"/></g>`;
  }
  return s + "</svg>";
}
