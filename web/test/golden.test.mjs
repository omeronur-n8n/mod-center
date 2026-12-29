// Web hesaplarını Android çıktısıyla karşılaştırır. Golden dosyayı üretmek için:
//   ./gradlew :app:testDebugUnitTest --tests '*GoldenExportTest*' && cp app/build/golden.json web/test/
// Çalıştırma: node web/test/golden.test.mjs
import fs from "node:fs";
import { monthReport, dayValue, reportMarkdown } from "../lib/life.js";
import { kpiReport, overall, kpiDay, KPIS, kpi, monthClosing, kpiMarkdown } from "../lib/kpi.js";
import { Ceo, revenuePlan } from "../lib/ceo.js";
import { Charts, chartBuckets, summarize } from "../lib/charts.js";
import { monthDates, lastMonths, ymOf } from "../lib/dates.js";

const G = JSON.parse(fs.readFileSync(new URL("./golden.json", import.meta.url)));
const today = G.today;
const x = G.inputs;
const i = {
  life: x.life, months: x.months, goals: x.goals, targets: x.targets, off: new Set(x.off), bodyDays: x.bodyDays, sessions: x.sessions, projects: x.projects,
  days: x.days, dayPct: (d) => x.dayPct[d] ?? null, langLogs: x.langLogs, words: x.words, langs: x.langs, langCfg: (k) => x.langCfg[k], stepGoal: x.stepGoal,
  weeks: x.weeks, weights: x.weights, startKg: x.startKg, targetKg: x.targetKg, kpiTargets: x.kpiTargets, split: x.split, focus: x.focus, valueAdd: x.valueAdd,
};

let fails = 0, checks = 0;
const near = (a, b) => (a == null && b == null) || (typeof a === "number" && typeof b === "number" && Math.abs(a - b) <= 1e-6 * Math.max(1, Math.abs(b)));
function eq(path, got, want) {
  checks++;
  const ok = typeof want === "number" || typeof got === "number" ? near(got, want) : JSON.stringify(got) === JSON.stringify(want);
  if (!ok) { fails++; if (fails <= 40) console.log(`✗ ${path}\n   web:     ${JSON.stringify(got)}\n   android: ${JSON.stringify(want)}`); }
}
function deep(path, got, want) {
  if (Array.isArray(want)) { eq(path + ".length", got?.length, want.length); want.forEach((w, k) => deep(`${path}[${k}]`, got?.[k], w)); return; }
  if (want && typeof want === "object") { for (const k of Object.keys(want)) deep(`${path}.${k}`, got?.[k], want[k]); return; }
  eq(path, got, want);
}

// Yaşam karnesi
for (const [ym, want] of Object.entries(G.out.monthReport)) {
  const r = monthReport(ym, today, i);
  deep(`monthReport.${ym}`, { score: r.score, best: r.best?.cat.key ?? null, worst: r.worst?.cat.key ?? null,
    cats: r.cats.map((c) => ({ key: c.cat.key, score: c.score, note: c.note, rows: c.rows })), md: reportMarkdown(r) }, want);
}
// 44 KPI
for (const [ym, want] of Object.entries(G.out.kpi)) {
  const r = kpiReport(ym, today, i);
  deep(`kpi.${ym}`, { overall: overall(r), cats: r.map((c) => c.pct), items: r.flatMap((c) => c.items).map((it) => ({ id: it.def.id, realized: it.realized, target: it.target, pct: it.pct, days: it.days })),
    md: kpiMarkdown(ym, r, i.focus[ym] || []) }, want);
}
const mc = monthClosing("2026-11", today, i);
deep("closing", { overall: mc.overall, best: mc.best.map((x) => x.def.id), worst: mc.worst.map((x) => x.def.id), focus: mc.focus.map((x) => x.def.id) }, G.out.closing);
for (const [d, want] of Object.entries(G.out.kpiDay)) deep(`kpiDay.${d}`, Object.fromEntries(KPIS.map((k) => [k.id, kpiDay(k, d, i)])), want);
for (const [d, want] of Object.entries(G.out.dayValue)) deep(`dayValue.${d}`, Object.fromEntries(Object.keys(want).map((k) => [k, dayValue(k, d, i)])), want);
// CEO
for (const [d, want] of Object.entries(G.out.question)) eq(`question.${d}`, Ceo.questionOfDay(d, i)?.id ?? null, want);
for (const [d, want] of Object.entries(G.out.bottleneck)) deep(`bottleneck.${d}`, Ceo.bottleneckCandidates(d, i).map(([k, p]) => [k.id, p]), want);
for (const [d, want] of Object.entries(G.out.warnings)) deep(`warnings.${d}`, Ceo.earlyWarnings(d, i).map(([c, p]) => [c.n, p]), want);
for (const w of G.out.weekApply) {
  const dates = Ceo.weekDates("2026-12-25", today);
  deep(`weekApply.${w.id}.${w.n}`, { id: w.id, n: w.n, yes: Ceo.weekYes(kpi(w.id), dates, i), out: Ceo.applyWeekCount(kpi(w.id), w.n, dates, i) }, w);
}
deep("pctRange", Object.fromEntries(KPIS.map((k) => [k.id, Ceo.pctRange(k, Ceo.weekDates(today, today), i)])), G.out.pctRange);
const rp = revenuePlan({ goal: 100000, avgDeal: 25000, cm: 20, mo: 50, oc: 30, workDays: 22 });
const fu = Ceo.funnel(i.life, monthDates(ymOf(today), today));
deep("revenue", { closes: rp.closes, offers: rp.offers, meetings: rp.meetings, contacts: rp.contacts, perDay: rp.perDay(rp.contacts),
  funnel: [fu.contact, fu.meeting, fu.offer, fu.close, fu.amount], projection: Ceo.projection(87000, today) }, G.out.revenue);
for (const [k, c] of G.out.dayMode.entries()) eq(`dayMode[${k}]`, Ceo.dayMode(c.scores, c.energy), c.mode);
deep("strength", [0, 1, 2].map((n) => Ceo.strengthWeeks(n, today, i.life)), G.out.strength);
const settings = { seasons: [{ id: "a", start: "2026-10-05", theme: "Gelir sezonu", goal: "100k", kpis: ["uyku"] }, { start: "2026-07-01", theme: "Beden" }], level: 2, levelSince: "2026-12-10" };
deep("seasons", { list: Ceo.seasons(settings).map((s) => [s.id, s.start, s.end, s.week(today), s.contains(today)]), current: Ceo.currentSeason(settings, today)?.id ?? null,
  canLevel: [Ceo.canLevelUp(settings, Array(14).fill(0.85), today), Ceo.canLevelUp(settings, Array(14).fill(0.85), "2026-12-20"), Ceo.canLevelUp({ level: 1 }, Array(7).fill(0.9), today)] }, G.out.seasons);
// Grafikler
for (const rg of ["D30", "W13", "M12"]) deep(`charts.${rg}`, Charts.build(rg, today, i).map((s) => ({ id: s.id, target: s.target, series: s.series.map((z) => z.values) })), G.out[`charts_${rg}`]);
deep("chartCats", Charts.kpiCats(today, i).map((c) => [c[1], c[2]]), G.out.chartCats);
deep("funnelTotals", Charts.funnelTotals(chartBuckets("W13", today).flatMap((b) => b.dates), i).map((z) => z[1]), G.out.funnelTotals);
deep("summarize", [[1, 2, null, 4], [null, null], [3], [5, null, 1, 2, 8]].map((s) => { const r = summarize(s); return [r.avg, r.last, r.trend]; }), G.out.summarize);

console.log(`${checks} karşılaştırma, ${fails} fark`);
process.exit(fails ? 1 : 0);
