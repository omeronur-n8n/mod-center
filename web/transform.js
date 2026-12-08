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
