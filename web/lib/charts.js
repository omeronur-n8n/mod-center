// Grafik serileri — Android data/Charts.kt ile birebir aynı.
import { addDays, weekStart, monthDates, lastMonths, parse, ymOf, ymAdd, avg as mean, sum } from "./dates.js";
import { dayValue, monthReport } from "./life.js";
import { kpiReport, overall } from "./kpi.js";
import { FUNNEL } from "./ceo.js";

export const RANGES = [["D30", "30 gün", "Gün gün"], ["W13", "13 hafta", "Hafta hafta · günlük ortalama"], ["M12", "12 ay", "Ay ay · günlük ortalama"]];
const dm = (s) => parse(s).toLocaleDateString("tr-TR", { day: "numeric", month: "short" });
export const monShort = (ym) => parse(`${ym}-01`).toLocaleDateString("tr-TR", { month: "short" }).replace(".", "").slice(0, 3);

export function chartBuckets(r, today) {
  if (r === "D30") return Array.from({ length: 30 }, (_, k) => { const d = addDays(today, -(29 - k)); return { label: dm(d), dates: [d] }; });
  if (r === "W13") return Array.from({ length: 13 }, (_, k) => {
    const ws = addDays(weekStart(today), -7 * (12 - k));
    return { label: dm(ws), dates: Array.from({ length: 7 }, (_, j) => addDays(ws, j)).filter((d) => d <= today) };
  });
  return lastMonths(12, today).map((ym) => ({ label: monShort(ym), dates: monthDates(ym, today) }));
}

const avgOrNull = (xs) => (xs.length ? mean(xs) : null);
export const Charts = {
  avg: (key, b, i) => b.map((bk) => avgOrNull(bk.dates.map((d) => dayValue(key, d, i)).filter((x) => x != null))),
  perDay: (b, f) => b.map((bk) => { const v = bk.dates.map(f); return v.every((x) => x == null) || !bk.dates.length ? null : sum(v.map((x) => x ?? 0)) / bk.dates.length; }),
  discipline: (b, i) => b.map((bk) => { const a = avgOrNull(bk.dates.map((d) => i.dayPct(d)).filter((x) => x != null)); return a == null ? null : a * 100; }),
  weight: (b, i) => b.map((bk) => { const set = new Set(bk.dates); const w = i.weights.filter((x) => set.has(x.date)).reduce((a, x) => (a == null || x.date > a.date ? x : a), null); return w ? w.kg : null; }),
  funnelTotals: (dates, i) => FUNNEL.map(([k, l]) => [l, sum(dates.map((d) => i.life[d]?.[k] ?? 0))]),
  money(months, i) {
    const m = (ym, k) => i.months[ym]?.[k] ?? null;
    return [
      { name: "Gelir", values: months.map((ym) => m(ym, "income")) },
      { name: "Birikim", values: months.map((ym) => m(ym, "saved")) },
      { name: "Gider", values: months.map((ym) => { const l = [m(ym, "essential"), m(ym, "lifestyle")].filter((x) => x != null); return l.length ? sum(l) : null; }) },
    ];
  },
  scores(months, today, i) {
    const mb = months.map((ym) => ({ dates: monthDates(ym, today) }));
    const has = mb.map((b) => b.dates.some((d) => d in i.life) || (ymOf(b.dates[0] || today) in i.months));
    const mask = (v) => v.map((x, k) => (has[k] ? x : null));
    return [
      { name: "44 KPI", values: mask(months.map((ym) => overall(kpiReport(ym, today, i)))) },
      { name: "Yaşam karnesi", values: mask(months.map((ym) => monthReport(ym, today, i).score)) },
      { name: "Disiplin", values: Charts.discipline(mb, i) },
    ];
  },
  kpiCats(today, i) {
    const now = kpiReport(ymOf(today), today, i);
    const prev = kpiReport(ymAdd(ymOf(today), -1), today, i);
    return now.map((c) => [`${c.cat.emoji} ${c.cat.title}`, c.pct, prev.find((p) => p.cat.n === c.cat.n)?.pct ?? null]);
  },
  build(r, today, i) {
    const b = chartBuckets(r, today);
    const labels = b.map((x) => x.label);
    const months = lastMonths(12, today);
    const mLabels = months.map(monShort);
    const sessDays = new Set(i.sessions.map((s) => s.date));
    const deep = Charts.perDay(b, (d) => dayValue("deep", d, i) ?? (d in i.life || sessDays.has(d) ? 0 : null));
    const lang = Charts.perDay(b, (d) => { const v = sum(i.langLogs.filter((x) => x.date === d).map((x) => x.minutes)); return v > 0 ? v : null; });
    const S = (id, title, unit, series, lb, target = null, o = {}) => ({ id, title, unit, series, labels: lb, target, higherBetter: true, bars: false, note: "", ...o });
    return [
      S("disc", "Disiplin skoru", "%", [{ name: "Disiplin", values: Charts.discipline(b, i) }], labels, 80, { note: "Alışkanlık + standart tamamlama" }),
      S("scores", "Genel skorlar · ay ay", "%", Charts.scores(months, today, i), mLabels, 80),
      S("money", "Para · ay ay", "₺", Charts.money(months, i), mLabels, null, { bars: true }),
      S("sleep", "Uyku", "saat", [{ name: "Uyku", values: Charts.avg("sleep_h", b, i) }], labels, i.targets.sleep_h ?? 7.5),
      S("steps", "Adım", "adım", [{ name: "Adım", values: Charts.avg("steps", b, i) }], labels, i.stepGoal),
      S("deep", "Derin odak", "dk/gün", [{ name: "Derin odak", values: deep }], labels, i.targets.deep ?? 90),
      S("social", "Sosyal medya", "dk/gün", [{ name: "Sosyal medya", values: Charts.avg("social", b, i) }], labels, i.targets.social ?? 45, { higherBetter: false }),
      S("lang", "Dil çalışması", "dk/gün", [{ name: "Dil", values: lang }], labels),
      S("mood", "Enerji ve ruh hali", "/5", [
        { name: "Enerji", values: Charts.avg("energy", b, i) }, { name: "Duygusal", values: Charts.avg("emotional", b, i) }, { name: "Mental", values: Charts.avg("mental", b, i) },
      ], labels, 4),
      S("weight", "Kilo", "kg", [{ name: "Kilo", values: Charts.weight(b, i) }], labels, i.targetKg > 0 ? i.targetKg : null, { higherBetter: false }),
    ];
  },
};
export const hasData = (spec) => spec.series.some((s) => s.values.some((v) => v != null));

export function summarize(values) {
  const v = values.filter((x) => x != null);
  if (!v.length) return { avg: null, last: null, trend: null };
  const half = Math.trunc(values.length / 2);
  const a = avgOrNull(values.slice(0, half).filter((x) => x != null));
  const c = avgOrNull(values.slice(half).filter((x) => x != null));
  let last = null; for (let k = values.length - 1; k >= 0; k--) if (values[k] != null) { last = values[k]; break; }
  return { avg: mean(v), last, trend: a != null && c != null ? c - a : null };
}
