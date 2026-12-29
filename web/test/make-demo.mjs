// Golden girdilerden deneme modu verisi (S biçimi) üretir: node web/test/make-demo.mjs
import fs from "node:fs";
const G = JSON.parse(fs.readFileSync(new URL("./golden.json", import.meta.url)));
const x = G.inputs;
const day = (s, h = 10) => { const [y, m, d] = s.split("-").map(Number); return new Date(y, m - 1, d, h).getTime(); };
const all = Object.keys(x.dayPct).sort();
const habits = [
  { id: "h1", name: "Yürüyüş", identityId: "", fullVersion: "30 dk tempolu yürüyüş", twoMinVersion: "Ayakkabıları giy", cue: { time: "07:30", location: "Kapı önü", afterHabit: "" }, reward: "", days: [1, 2, 3, 4, 5, 6, 7], difficulty: 1, projectId: "", archived: false, createdAt: all[0] },
  { id: "h2", name: "Okuma", identityId: "", fullVersion: "20 sayfa", twoMinVersion: "1 sayfa", cue: { time: "21:30", location: "Salon", afterHabit: "" }, reward: "", days: [1, 3, 5], difficulty: 1, projectId: "", archived: false, createdAt: all[0] },
];
const logs = { h1: {}, h2: {} };
let seed = 7; const rnd = () => (seed = (seed * 16807) % 2147483647) / 2147483647;
for (const d of all) { if (rnd() < 0.7) logs.h1[d] = rnd() < 0.85 ? "full" : "skip"; if (rnd() < 0.6) logs.h2[d] = "full"; }
const demo = {
  today: G.today,
  S: {
    profile: { mission: "Değer katan, sözünü tutan bir girişimci olmak", roles: ["Girişimci", "Evlat", "Öğrenci"], values: ["Sadakat", "Cesaret"], workPhilosophy: "rhythmic", deepBlocks: [{ day: 1, time: "09:00", minutes: 90, projectId: "p_work" }],
      onboarded: true, futureSelf: "68 kiloda, stilini bilen, sözünü tutan biri", futureWhy: "Aynada gördüğümle söylediğim aynı olsun.", nagLevel: "brutal", wakeTime: "07:30", quietStart: "23:30", quietEnd: "07:00",
      dialysisDays: [2, 4, 6], heightCm: 168, startKg: x.startKg, targetKg: x.targetKg, bodyStart: "2026-09-01", weighDays: [1, 5], weighTime: "08:00", idleTimes: ["15:30", "21:30"], shopDone: [], seeded: ["body", "style", "moves", "langs"],
      langs: {}, badges: {}, avatar: {}, exists: true, fromServer: true },
    identities: [{ id: "i1", statement: "Sözünü tutan biriyim" }],
    habits, logs,
    projects: [{ id: "p_work", kind: "project", title: "Excentri satış", goalId: "", role: "Girişimci", milestones: [], archived: false, color: "", targetDate: null, why: "" }, { id: "p_hobby", kind: "hobby", title: "Gitar", goalId: "", role: "", milestones: [], archived: false, color: "", targetDate: null, why: "" }],
    sessions: x.sessions.map((s, k) => ({ id: "s" + k, projectId: s.projectId, start: day(s.date), minutes: s.minutes, ritual: [], kind: s.kind })),
    outputs: [], weeks: x.weeks, standards: [], sidx: {},
    weights: x.weights.map((w) => ({ date: w.date, kg: w.kg, note: "" })).sort((a, b) => a.date.localeCompare(b.date)),
    bodyDays: Object.fromEntries(Object.entries(x.bodyDays).map(([d, b]) => [d, { idle: [], snackKcal: 0, offPlan: 0, treat: false, meals: {}, eaten: [], moves: b.moves, steps: b.steps }])),
    outfits: {}, langLogs: x.langLogs.map((l, k) => ({ id: "l" + k, lang: l.lang, date: l.date, minutes: l.minutes, words: 0, kind: l.kind })),
    life: x.life, lifeMonths: x.months, lifeGoals: x.goals,
    settings: { lifeTargets: x.targets, kpiTargets: x.kpiTargets, moneySplit: x.split, kpiFocus: x.focus, valueAdd: x.valueAdd, level: 4,
      revenue: { goal: 100000, avgDeal: 25000, cm: 20, mo: 50, oc: 30, workDays: 22 },
      seasons: [{ id: "a", start: "2026-10-05", theme: "Gelir sezonu", goal: "Aylık 100 bin ciro", kpis: ["uyku", "h_mental", "m_saving"], review: "" }],
      brothers: [{ name: "Ahmet", phone: "" }, { name: "Mehmet", phone: "" }] },
    days: Object.fromEntries(Object.entries(x.days).map(([d, v]) => [d, { renewal: [], closing: v.closing, priority: v.priority }])),
    decisions: [{ id: "d1", date: "2026-12-01", title: "Fiyatı %20 artır", why: "Değer arttı", expect: "2 müşteri kaybı, ciro +%10", reviewAt: "2027-01-01", outcome: "", lesson: "" }],
    goals: [], words: x.words.map((w, k) => ({ id: "w" + k, lang: w.lang, front: "слово " + k, back: "kelime " + k, due: w.createdAt, interval: 1, reps: 1, lapses: 0, createdAt: w.createdAt })),
    quotes: [], scorecard: [], pitches: [],
  },
};
fs.writeFileSync(new URL("./demo.json", import.meta.url), JSON.stringify(demo));
console.log("demo.json yazıldı");
