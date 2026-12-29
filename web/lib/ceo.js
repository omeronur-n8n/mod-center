// CEO modu — Android data/Ceo.kt ile birebir aynı kurallar.
import { addDays, weekStart, weekKey, diffDays, ymOf, ymLength, dayOfMonth, dayOfYear, year, trunc, clamp, avg } from "./dates.js";
import { KPIS, KPI_CATS, kpiDay, kpiTarget, kkey } from "./kpi.js";

const num = (v) => (typeof v === "number" ? v : null);
const obj = (v) => (v && typeof v === "object" && !Array.isArray(v) ? v : {});

/* ---------------- Gelir motoru ---------------- */
export function revenuePlan(p) {
  const r = { goal: 0, avgDeal: 0, cm: 20, mo: 50, oc: 30, workDays: 22, ...p };
  r.closes = r.avgDeal > 0 ? Math.ceil(r.goal / r.avgDeal) : 0;
  r.offers = r.oc > 0 ? Math.ceil(r.closes / (r.oc / 100)) : 0;
  r.meetings = r.mo > 0 ? Math.ceil(r.offers / (r.mo / 100)) : 0;
  r.contacts = r.cm > 0 ? Math.ceil(r.meetings / (r.cm / 100)) : 0;
  r.perDay = (x) => (r.workDays > 0 ? Math.ceil(x / r.workDays) : 0);
  r.ready = r.goal > 0 && r.avgDeal > 0;
  return r;
}
export const FUNNEL = [["rev_contact", "Temas"], ["rev_meeting", "Görüşme"], ["rev_offer", "Teklif"], ["rev_close", "Kapanış"]];
export const funnelRate = (a, b) => (a > 0 ? b / a * 100 : null);

export const LEVELS = [
  [1, "Çekirdek", "Tek öncelik, 3 alışkanlık, gelir hunisi, derin blok, günün tek sorusu, akşam kapanışı"],
  [2, "Beden", "+ standartlar, öğün, hareket, boşta kaldım, kombin"],
  [3, "Gelişim", "+ diller, haftalık rapor, kararlar, tüm alışkanlıklar"],
  [4, "Tam sistem", "+ 44 KPI hızlı giriş, yaşam karnesi, Goldilocks önerileri"],
];
export const SEASON_THEMES = ["Gelir sezonu", "Beden sezonu", "Ustalık sezonu", "Dil sezonu", "Düzen sezonu", "Aile ve kardeşlik sezonu"];
export const COURAGE_IDEAS = [
  "Ertelediğin bir müşteriyi ara ve teklifini söyle", "Fiyatını yüksek sesle ve özür dilemeden söyle", "Birinden açıkça geri bildirim iste",
  "Kaçındığın zor bir konuşmayı yap", "Tanımadığın 3 kişiye kendini ve işini anlat", "Bir topluluk önünde 2 dakika konuş",
  "Hayır demen gereken bir şeye hayır de", "Ertelediğin bir kararı bugün ver",
];

export const Ceo = {
  revenue(s) { const m = obj(s.revenue); return revenuePlan({ goal: num(m.goal) ?? 0, avgDeal: num(m.avgDeal) ?? 0, cm: num(m.cm) ?? 20, mo: num(m.mo) ?? 50, oc: num(m.oc) ?? 30, workDays: num(m.workDays) != null ? trunc(m.workDays) : 22 }); },
  revenueDoc: (p) => ({ goal: p.goal, avgDeal: p.avgDeal, cm: p.cm, mo: p.mo, oc: p.oc, workDays: p.workDays }),

  funnel(life, dates) {
    let c = 0, m = 0, o = 0, k = 0, a = 0;
    for (const d of dates) { const x = life[d]; if (!x) continue; c += x.rev_contact ?? 0; m += x.rev_meeting ?? 0; o += x.rev_offer ?? 0; k += x.rev_close ?? 0; a += x.rev_amount ?? 0; }
    return { contact: c, meeting: m, offer: o, close: k, amount: a };
  },
  projection(mtd, today) { const dm = dayOfMonth(today); return dm === 0 ? 0 : mtd / dm * ymLength(ymOf(today)); },

  level: (s) => (num(s.level) != null ? trunc(s.level) : 1),
  levelSince: (s) => (typeof s.levelSince === "string" && /^\d{4}-\d{2}-\d{2}$/.test(s.levelSince) ? s.levelSince : null),
  shows(s, need) { const l = Ceo.level(s); return l === 0 || l >= need; },
  canLevelUp(s, scores, today) {
    const l = Ceo.level(s); if (l === 0 || l >= 4) return false;
    const need = l === 1 ? 7 : 14;
    const lastOk = () => { const last = scores.slice(-need).filter((x) => x != null); return last.length >= need && avg(last) >= 0.8; };
    const since = Ceo.levelSince(s);
    if (since == null) return lastOk();
    if (diffDays(since, today) < need) return false;
    return lastOk();
  },

  /** scores: en eskiden bugüne (bugün hariç). energy: bugünkü sabah enerjisi 1–10. */
  dayMode(scores, energy) {
    const last2 = scores.slice(-2);
    if (last2.length === 2 && last2.every((x) => x != null && x < 0.5)) return "RECOVERY";
    if (energy != null && energy <= 4) return "LIGHT";
    const last7 = scores.slice(-7);
    if (last7.length === 7 && last7.every((x) => x != null && x >= 0.95)) return "PUSH";
    return "NORMAL";
  },

  questionOfDay(d, i) {
    const focus = i.focus[ymOf(d)] || [];
    const open = KPIS.filter((k) => (k.type === "TICK" || k.type === "SCORE") && kpiDay(k, d, i) == null);
    if (!open.length) return null;
    const f = open.filter((k) => focus.includes(k.id));
    const pref = f.length ? f : open;
    return pref[(dayOfYear(d) * 7 + year(d)) % pref.length];
  },

  weekDates(anyDay, today) { const s = weekStart(anyDay); return Array.from({ length: 7 }, (_, j) => addDays(s, j)).filter((d) => d <= today); },
  weekYes: (k, dates, i) => dates.filter((d) => (kpiDay(k, d, i) ?? 0) > 0).length,
  applyWeekCount(k, n, dates, i) {
    const key = kkey(k.id); const out = {};
    let yes = Ceo.weekYes(k, dates, i);
    if (n > yes) {
      for (const d of dates) {
        if (yes >= n) break;
        if (i.life[d] && key in i.life[d]) continue;
        if ((kpiDay(k, d, i) ?? 0) > 0) continue;
        out[d] = 1; yes++;
      }
    } else if (n < yes) {
      const rev = [...dates].reverse();
      for (const d of rev) { if (yes <= n) break; if ((kpiDay(k, d, i) ?? 0) > 0 && i.life[d]?.[key] !== 1) { out[d] = 0; yes--; } }
      for (const d of rev) { if (yes <= n) break; if (i.life[d]?.[key] === 1 && out[d] == null) { out[d] = 0; yes--; } }
    }
    return out;
  },

  pctRange(k, dates, i) {
    if (!dates.length) return null;
    const t = kpiTarget(k, i); if (t <= 0) return null;
    if (k.type === "TICK") {
      if (!dates.some((d) => kpiDay(k, d, i) != null)) return null;
      return clamp(trunc((dates.filter((d) => (kpiDay(k, d, i) ?? 0) > 0).length * 100 / dates.length) / t * 100), 0, 100);
    }
    if (k.type === "SCORE") { const v = dates.map((d) => kpiDay(k, d, i)).filter((x) => x != null); return v.length ? clamp(trunc(avg(v) / t * 100), 0, 100) : null; }
    return null;
  },
  bottleneckCandidates(today, i) {
    let dates = Ceo.weekDates(today, today); if (!dates.length) dates = [today];
    return KPIS.map((k) => [k, Ceo.pctRange(k, dates, i)]).filter((x) => x[1] != null).sort((a, b) => a[1] - b[1]).slice(0, 5);
  },
  bottleneck: (s, d) => { const v = obj(s.bottleneck)[weekKey(weekStart(d))]; return typeof v === "string" ? v : null; },
  bottleneckDoc(s, d, id) { const cur = { ...obj(s.bottleneck) }; const k = weekKey(weekStart(d)); if (id == null) delete cur[k]; else cur[k] = id; return cur; },

  earlyWarnings(today, i) {
    const weeks = [2, 1, 0].map((back) => { const s = weekStart(addDays(today, -7 * back)); return Array.from({ length: 7 }, (_, j) => addDays(s, j)).filter((d) => d <= today); });
    const out = [];
    for (const c of KPI_CATS) {
      const ks = KPIS.filter((k) => k.cat === c.n);
      const p = weeks.map((ds) => { const v = ks.map((k) => Ceo.pctRange(k, ds, i)).filter((x) => x != null); return v.length ? trunc(avg(v)) : null; });
      if (p.some((x) => x == null)) continue;
      if (p[0] > p[1] && p[1] > p[2] && p[0] - p[2] >= 10) out.push([c, p]);
    }
    return out;
  },

  seasons(s) {
    return (Array.isArray(s.seasons) ? s.seasons : []).map((v) => {
      const m = obj(v); const st = typeof m.start === "string" && /^\d{4}-\d{2}-\d{2}$/.test(m.start) ? m.start : null;
      if (!st) return null;
      return season({ id: typeof m.id === "string" ? m.id : st, start: st, theme: m.theme || "", goal: m.goal || "", kpis: (m.kpis || []).filter((x) => typeof x === "string"), review: m.review || "" });
    }).filter(Boolean).sort((a, b) => (a.start < b.start ? -1 : a.start > b.start ? 1 : 0));
  },
  seasonsDoc: (l) => l.map((x) => ({ id: x.id, start: x.start, theme: x.theme, goal: x.goal, kpis: x.kpis, review: x.review })),
  currentSeason(s, d) { const l = Ceo.seasons(s).filter((x) => x.contains(d)); return l.length ? l[l.length - 1] : null; },

  strengthNames(s) {
    const l = (Array.isArray(s.strength) ? s.strength : []).map((v) => { const m = obj(v); return typeof m.name === "string" ? [m.name, typeof m.unit === "string" ? m.unit : "tekrar"] : null; }).filter(Boolean);
    return l.length ? l : [["Şınav", "tekrar"], ["Squat", "tekrar"], ["Plank", "sn"]];
  },
  strengthDoc: (l) => l.map(([name, unit]) => ({ name, unit })),
  strengthWeeks(idx, today, life) {
    return [7, 6, 5, 4, 3, 2, 1, 0].map((back) => {
      const s = weekStart(addDays(today, -7 * back));
      const v = Array.from({ length: 7 }, (_, j) => life[addDays(s, j)]?.[`str_${idx}`]).filter((x) => x != null);
      return [s, v.length ? Math.max(...v) : null];
    });
  },

  weekly: (s, k, d) => obj(obj(s[k])[weekKey(weekStart(d))]),
  weeklyDoc: (s, k, d, value) => ({ ...obj(s[k]), [weekKey(weekStart(d))]: value }),
  brothers: (s) => (Array.isArray(s.brothers) ? s.brothers : []).map((v) => { const m = obj(v); return typeof m.name === "string" && m.name.trim() ? { name: m.name, phone: typeof m.phone === "string" ? m.phone : "" } : null; }).filter(Boolean),
};

export function season(x) {
  const end = addDays(addDays(x.start, 84), -1);
  return { ...x, end, week: (d) => trunc(diffDays(x.start, d) / 7) + 1, contains: (d) => d >= x.start && d <= end };
}
