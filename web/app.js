// Gelisio PC — web sürümü. Android uygulamasıyla aynı Firestore verisini (users/{uid}/...) kullanır.
// Alışkanlık, proje ve haftalık hesapları Android'deki data/Logic.kt ile birebir aynı kuralları izler.
import { initializeApp } from "https://cdn.jsdelivr.net/npm/firebase@10.14.1/app/+esm";
import { getAuth, GoogleAuthProvider, signInWithPopup, signInWithCredential, signOut, onAuthStateChanged } from "https://cdn.jsdelivr.net/npm/firebase@10.14.1/auth/+esm";
import {
  initializeFirestore, persistentLocalCache, persistentMultipleTabManager,
  collection, doc, onSnapshot, setDoc as fsSetDoc, deleteDoc as fsDeleteDoc, serverTimestamp, deleteField,
} from "https://cdn.jsdelivr.net/npm/firebase@10.14.1/firestore/+esm";
import { StyleGuide, BodyGuide, seedBody, seedStyle, seedMoves, seedLangs, suggestions } from "./guides.js";
import * as T from "./transform.js";
import * as LF from "./lib/life.js";
import * as KP from "./lib/kpi.js";
import * as CEO from "./lib/ceo.js";
import * as CH from "./lib/charts.js";
import { LifeSettings, HOBBY_IDEAS } from "./lib/settings.js";
import { Hue, logoSvg } from "./lib/hue.js";
import { makeV2 } from "./v2.js";
import * as HP from "./lib/healthplan.js";

const app = initializeApp({
  apiKey: "AIzaSyBG2Uovxbp8xxTHPFJX2Tnxv8_1UjMcUEo",
  authDomain: "gelisio-1.firebaseapp.com",
  projectId: "gelisio-1",
  storageBucket: "gelisio-1.firebasestorage.app",
  messagingSenderId: "83444051862",
  appId: "1:83444051862:android:9f59a560b4d9dcbab837b7",
});
const auth = getAuth(app);
const db = initializeFirestore(app, { localCache: persistentLocalCache({ tabManager: persistentMultipleTabManager() }) });

/* Deneme modu: yalnızca yerelde (localhost) ?demo ile; örnek veri, Firebase'e hiç yazmaz. */
const DEMO = /[?&]demo\b/.test(location.search) && ["localhost", "127.0.0.1"].includes(location.hostname);
const setDoc = (...a) => (DEMO ? Promise.resolve() : fsSetDoc(...a));
const deleteDoc = (...a) => (DEMO ? Promise.resolve() : fsDeleteDoc(...a));
let DEMO_TODAY = null;

const RULES_MSG = "Firestore kuralları erişimi engelliyor. Kuralları Firebase konsolunda Firestore → Kurallar bölümüne yapıştırıp yayınla.";
const DIM = { physical: "Fiziksel", mental: "Zihinsel", spiritual: "Ruhsal", social: "Sosyal" };
const PHIL = [["monastic", "Keşiş"], ["bimodal", "Çift modlu"], ["rhythmic", "Ritmik"], ["journalistic", "Gazeteci"]];
const APP_VERSION = "2.6.0";
const DAYS = ["Pzt", "Sal", "Çar", "Per", "Cum", "Cmt", "Paz"];
const TABS = [
  { href: "#/today", label: "Bugün", id: "today", icon: "M3 12l9-8 9 8M5 10v10h14V10" },
  { href: "#/pano", label: "Pano", id: "pano", icon: "M4 20V10M10 20V4M16 20v-7M22 20H2" },
  { href: "#/week", label: "İş", id: "work", icon: "M4 5h16v14H4zM4 10h16M9 5v14" },
  { href: "#/bodytab", label: "Beden", id: "body", icon: "M12 5a2 2 0 100-4 2 2 0 000 4zM6 9h12M12 9v6M9 22l3-7 3 7" },
  { href: "#/me", label: "Ben", id: "me", icon: "M12 12a4 4 0 100-8 4 4 0 000 8zM4 21c1-4 4-6 8-6s7 2 8 6" },
];

/* ---------- Durum ---------- */
const S = {
  user: null, profile: {}, identities: [], habits: [], logs: {}, projects: [], sessions: [], outputs: [], weeks: {}, error: null,
  standards: [], sidx: {}, weights: [], bodyDays: {}, outfits: {}, loaded: false, cat: null, langLogs: [],
  // 2.x: yaşam karnesi, 44 KPI, CEO ve diğerleri (Android Store.kt ile aynı koleksiyonlar)
  life: {}, lifeMonths: {}, lifeGoals: [], settings: {}, days: {}, decisions: [], goals: [], words: [], quotes: [], scorecard: [], pitches: [],
  serverSynced: false, syncIssue: null, pendingWrites: false,
};

/* İçerik kataloğu: internetten (GitHub), olmazsa bu klasördeki kopya. */
const CATALOG_URL = "https://raw.githubusercontent.com/omeronur-n8n/mod-center/main/content/catalog.json";
(async () => {
  for (const [url, origin] of [[CATALOG_URL, "internet"], ["catalog.json", "yerel kopya"]]) {
    try {
      const r = await fetch(url, { cache: "no-store" });
      if (r.ok) { S.cat = { ...(await r.json()), origin }; scheduleRender(); return; }
    } catch { /* sıradaki kaynak */ }
  }
})();
window.__S = S;
let unsubs = [];
let renderQueued = false;
let deferred = false;

/* ---------- Yardımcılar ---------- */
const $ = (s) => document.querySelector(s);
const esc = (s) => String(s ?? "").replace(/[&<>"']/g, (c) => ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]));
const pad = (n) => String(n).padStart(2, "0");
const key = (d) => `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`;
const parse = (s) => { const [y, m, d] = s.split("-").map(Number); return new Date(y, m - 1, d); };
const todayKey = () => DEMO_TODAY || key(new Date());
const addDays = (s, n) => { const d = parse(s); d.setDate(d.getDate() + n); return key(d); };
const diffDays = (a, b) => Math.round((parse(b) - parse(a)) / 86400000);
const dow = (s) => ((parse(s).getDay() + 6) % 7) + 1; // ISO: 1=Pzt … 7=Paz
const weekStartKey = (s) => addDays(s, -(dow(s) - 1));
const weekDays = (s) => Array.from({ length: 7 }, (_, i) => addDays(weekStartKey(s), i));
const sessDate = (s) => key(new Date(s.start));
const fmtLong = (s) => parse(s).toLocaleDateString("tr-TR", { weekday: "long", day: "numeric", month: "long" });
const fmtShort = (s) => parse(s).toLocaleDateString("tr-TR", { day: "numeric", month: "short" });
const pct = (x) => (x == null ? "—" : `${Math.round(x * 100)}%`);
const bar = (x) => `<div class="bar"><span style="width:${Math.max(0, Math.min(100, Math.round(x * 100)))}%"></span></div>`;
const isoWeek = (s) => {
  const d = parse(s);
  const t = new Date(Date.UTC(d.getFullYear(), d.getMonth(), d.getDate()));
  const day = t.getUTCDay() || 7;
  t.setUTCDate(t.getUTCDate() + 4 - day);
  const y = t.getUTCFullYear();
  const w = Math.ceil(((t - Date.UTC(y, 0, 1)) / 86400000 + 1) / 7);
  return `${y}-W${pad(w)}`;
};
const fmtClock = (ms) => {
  const s = Math.floor(ms / 1000);
  const h = Math.floor(s / 3600), m = Math.floor((s % 3600) / 60), sec = s % 60;
  return h ? `${h}:${pad(m)}:${pad(sec)}` : `${pad(m)}:${pad(sec)}`;
};

/* ---------- Alışkanlık motoru (Logic.kt ile aynı) ---------- */
const isDone = (s) => s === "full" || s === "min";
const st = (hid, date) => S.logs[hid]?.[date];
const scheduled = (h, date) => h.days.includes(dow(date)) && date >= h.createdAt;
const activeHabits = () => S.habits.filter((h) => !h.archived);
const reps = (h) => Object.values(S.logs[h.id] || {}).filter(isDone).length;
const stageOf = (n) => (n <= 20 ? "Kuruluyor" : n <= 60 ? "Pekişiyor" : "Otomatik");

function prevScheduled(h, date) {
  let d = addDays(date, -1);
  for (let i = 0; i < 7; i++) {
    if (d < h.createdAt) return null;
    if (scheduled(h, d)) return d;
    d = addDays(d, -1);
  }
  return null;
}

/** Zincir hücresi: tek kaçırma sarı (miss), art arda ikinci kaçırma kırmızı (miss2). */
function cellOf(h, date, today) {
  if (date > today) return "future";
  if (!scheduled(h, date)) return "off";
  const s = st(h.id, date);
  if (s === "full") return "full";
  if (s === "min") return "min";
  if (date === today && !s) return "open";
  const prev = prevScheduled(h, date);
  if (!prev) return "miss";
  return isDone(st(h.id, prev)) ? "miss" : "miss2";
}

/** Ana metrik: son N günün tutarlılığı. Bugün yapılmadıysa henüz kaçırma sayılmaz. */
function consistency(h, today, win = 30) {
  let sched = 0, done = 0;
  for (let i = 0; i < win; i++) {
    const d = addDays(today, -i);
    if (!scheduled(h, d)) continue;
    const s = st(h.id, d);
    if (d === today && !isDone(s)) continue;
    sched++;
    if (isDone(s)) done++;
  }
  return sched ? done / sched : null;
}

/** Kırılgan seri (ikincil): art arda yapılan planlı gün sayısı. */
function streak(h, today) {
  let d = isDone(st(h.id, today)) ? today : addDays(today, -1);
  let n = 0;
  while (d >= h.createdAt) {
    if (scheduled(h, d)) {
      if (isDone(st(h.id, d))) n++; else break;
    }
    d = addDays(d, -1);
  }
  return n;
}

/** 14 günde bir: %95+ zorluğu artır, %60 altı 2 dakikalık sürüme in. */
function goldilocks(h, today) {
  if (diffDays(h.createdAt, today) < 14) return null;
  if (h.goldilocksAt && diffDays(h.goldilocksAt, today) < 14) return null;
  const c = consistency(h, addDays(today, -1), 14);
  if (c == null) return null;
  return c >= 0.95 ? "up" : c < 0.6 ? "down" : null;
}

const missedYesterday = (h, t) => scheduled(h, addDays(t, -1)) && !isDone(st(h.id, addDays(t, -1)));
const votes = (iid) => S.habits.filter((h) => h.identityId === iid).reduce((n, h) => n + reps(h), 0);

/** Hobi pratiği: bir günde seanslar + bağlı alışkanlık tamamlaması (×15 dk). */
function practiceMinutes(p, date) {
  const fromSessions = S.sessions.filter((s) => s.projectId === p.id && sessDate(s) === date).reduce((n, s) => n + s.minutes, 0);
  const fromHabits = S.habits.filter((h) => h.projectId === p.id && isDone(st(h.id, date))).length;
  return fromSessions + fromHabits * 15;
}
const weeklyPractice = (p, anyDay) => weekDays(anyDay).reduce((n, d) => n + practiceMinutes(p, d), 0);
function levelUpReady(p, t) {
  if (p.kind !== "hobby" || p.skillLevel >= 10) return false;
  return [1, 2, 3, 4].every((w) => weeklyPractice(p, addDays(t, -7 * w)) >= p.weeklyPracticeMin);
}
const weekDeepMinutes = (anyDay, projectId) =>
  S.sessions.filter((s) => s.kind === "deep" && weekDays(anyDay).includes(sessDate(s)) && (!projectId || s.projectId === projectId))
    .reduce((n, s) => n + s.minutes, 0);
const milestonePct = (p) => (p.milestones.length ? p.milestones.filter((m) => m.done).length / p.milestones.length : 0);

/* ---------- Normalleştirme (Store.kt'nin eşlemesi) ---------- */
const normHabit = (id, d) => ({
  id,
  name: d.name || "",
  identityId: d.identityId || "",
  fullVersion: d.fullVersion || "",
  twoMinVersion: d.twoMinVersion || "",
  cue: { type: d.cue?.type || "time", time: d.cue?.time || "", place: d.cue?.place || "", afterHabitId: d.cue?.afterHabitId || "" },
  reward: d.reward || "",
  days: Array.isArray(d.days) ? d.days.map(Number) : [1, 2, 3, 4, 5, 6, 7],
  difficulty: Number(d.difficulty) || 1,
  projectId: d.projectId || "",
  archived: !!d.archived,
  createdAt: d.createdAt || todayKey(),
  goldilocksAt: d.goldilocksAt || null,
});

const normProject = (id, d) => ({
  id,
  kind: d.kind || "project",
  title: d.title || "",
  goalId: d.goalId || "",
  role: d.role || "",
  milestones: (d.milestones || []).map((m) => ({ title: m.title || "", done: !!m.done })),
  leadMeasure: { unit: d.leadMeasure?.unit || "derin saat", weeklyTarget: Number(d.leadMeasure?.weeklyTarget) || 10 },
  dueDate: d.dueDate || null,
  identityId: d.identityId || "",
  dimension: d.dimension || "physical",
  skillLevel: Number(d.skillLevel) || 1,
  weeklyPracticeMin: Number(d.weeklyPracticeMin ?? 120),
  outputType: d.outputType || "",
  archived: !!d.archived,
});

/* ---------- Firestore dinleyicileri ---------- */
const userRef = () => doc(db, "users", S.user.uid);
const colRef = (name) => collection(db, "users", S.user.uid, name);
const newId = (name) => doc(colRef(name)).id;

function stopListening() {
  unsubs.forEach((u) => u());
  unsubs = [];
  S.logs = {};
}

function startListening(uid) {
  stopListening();
  const on = (ref, fn, meta = false) => unsubs.push(onSnapshot(
    ref,
    { includeMetadataChanges: meta },
    (snap) => { try { fn(snap); S.error = null; } catch (e) { console.error(e); } scheduleRender(); },
    (err) => { S.error = err.code === "permission-denied" ? RULES_MSG : err.message; scheduleRender(); },
  ));
  on(doc(db, "users", uid), (s) => {
    const d = s.data() || {};
    S.profile = {
      mission: d.mission || "",
      roles: d.roles || [],
      values: d.values || [],
      workPhilosophy: d.workPhilosophy || null,
      deepBlocks: (d.deepBlocks || []).map((b) => ({ day: Number(b.day) || 1, time: b.time || "09:00", minutes: Number(b.minutes) || 90, projectId: b.projectId || "" })),
      onboarded: !!d.onboarded,
      futureSelf: d.futureSelf || "",
      futureWhy: d.futureWhy || "",
      nagLevel: d.nagLevel || "brutal",
      wakeTime: d.wakeTime || "07:30",
      quietStart: d.quietHours?.start || "23:30",
      quietEnd: d.quietHours?.end || "07:00",
      dialysisDays: Array.isArray(d.dialysisDays) ? d.dialysisDays.map(Number) : [2, 4, 6],
      heightCm: Number(d.body?.heightCm) || 168,
      startKg: Number(d.body?.startKg) || 82,
      targetKg: Number(d.body?.targetKg) || 68,
      bodyStart: d.body?.start || null,
      weighDays: Array.isArray(d.body?.weighDays) ? d.body.weighDays.map(Number) : [1, 5],
      weighTime: d.body?.weighTime || "08:00",
      idleTimes: Array.isArray(d.body?.idleTimes) ? d.body.idleTimes : ["15:30", "21:30"],
      shopDone: d.shopDone || [],
      seeded: d.seeded || [],
      langs: d.langs || {},
      badges: d.badges || {},
      avatar: d.avatar || {},
      exists: s.exists(),
      fromServer: !s.metadata.fromCache,
    };
    S.loaded = true;
    maybeSeed().catch(() => { seeding = false; });
  }, true);
  const col = (n) => collection(db, "users", uid, n);
  on(col("identities"), (s) => { S.identities = s.docs.map((d) => ({ id: d.id, statement: d.data().statement || "" })); });
  on(col("habits"), (s) => { S.habits = s.docs.map((d) => normHabit(d.id, d.data())).sort((a, b) => (a.cue.time || "99").localeCompare(b.cue.time || "99")); });
  on(col("habitLogs"), (s) => {
    const L = {};
    s.docs.forEach((d) => { const x = d.data(); if (x.habitId && x.date) (L[x.habitId] ||= {})[x.date] = x.status; });
    S.logs = L;
  });
  on(col("projects"), (s) => { S.projects = s.docs.map((d) => normProject(d.id, d.data())); });
  on(col("sessions"), (s) => {
    S.sessions = s.docs.map((d) => { const x = d.data(); return { id: d.id, projectId: x.projectId || "", start: Number(x.start) || 0, minutes: Number(x.minutes) || 0, ritual: x.ritualChecks || [], kind: x.kind || "deep" }; })
      .sort((a, b) => b.start - a.start);
  });
  on(col("weeks"), (s) => { S.weeks = {}; s.docs.forEach((d) => { S.weeks[d.id] = d.data(); }); });
  on(col("standards"), (s) => {
    const order = ["body", "style", "mind", "work", "social"];
    if (!s.metadata.fromCache) S.stdFromServer = true;
    S.standards = s.docs.map((d) => T.normStd(d.id, d.data()))
      .sort((a, b) => order.indexOf(a.area) - order.indexOf(b.area) || (a.time || "99").localeCompare(b.time || "99") || a.order - b.order);
    maybeSeed().catch(() => { seeding = false; });
  }, true);
  on(col("standardLogs"), (s) => {
    const I = {};
    s.docs.forEach((d) => { const x = d.data(); if (x.standardId && x.date) (I[x.standardId] ||= {})[x.date] = x.kept !== false; });
    S.sidx = I;
  });
  on(col("weights"), (s) => { S.weights = s.docs.map((d) => ({ date: d.id, kg: Number(d.data().kg), note: d.data().note || "" })).filter((w) => w.kg > 0).sort((a, b) => a.date.localeCompare(b.date)); });
  on(col("bodyDays"), (s) => { S.bodyDays = {}; s.docs.forEach((d) => { const x = d.data(); S.bodyDays[d.id] = { idle: x.idle || [], snackKcal: Number(x.snackKcal) || 0, offPlan: Number(x.offPlan) || 0, treat: !!x.treat, meals: x.meals || {}, eaten: x.eaten || [], moves: x.moves || [], steps: Number(x.steps) || 0 }; }); });
  on(col("outfits"), (s) => { S.outfits = {}; s.docs.forEach((d) => { const x = d.data(); S.outfits[d.id] = { season: x.season || "winter", idx: Number(x.idx) || 0 }; }); });
  on(col("langLogs"), (s) => {
    S.langLogs = s.docs.map((d) => { const x = d.data(); return { id: d.id, lang: x.lang || "", date: x.date || "", minutes: Number(x.minutes) || 0, words: Number(x.words) || 0, kind: x.kind || "" }; })
      .filter((l) => l.date).sort((a, b) => b.date.localeCompare(a.date));
  });
  on(col("outputs"), (s) => { S.outputs = s.docs.map((d) => ({ id: d.id, ...d.data() })).sort((a, b) => (b.date || "").localeCompare(a.date || "")); });
  // ---- 2.x koleksiyonları ----
  const numsOf = (x) => Object.fromEntries(Object.entries(x || {}).filter(([, v]) => typeof v === "number"));
  const isDay = (id) => /^\d{4}-\d{2}-\d{2}$/.test(id);
  on(col("life"), (s) => { const L = {}; s.docs.forEach((d) => { if (isDay(d.id)) L[d.id] = numsOf(d.data()); }); S.life = L; });
  on(col("lifeMonths"), (s) => { const L = {}; s.docs.forEach((d) => { L[d.id] = numsOf(d.data()); }); S.lifeMonths = L; });
  on(col("lifeGoals"), (s) => {
    S.lifeGoals = s.docs.map((d) => { const x = d.data(); return { id: d.id, cat: x.cat || "career", group: x.group || "fin", title: x.title || "", unit: x.unit || "",
      target: typeof x.target === "number" ? x.target : 0, deadline: typeof x.deadline === "string" ? x.deadline : null, progress: numsOf(x.progress), archived: !!x.archived }; })
      .sort((a, b) => a.title.localeCompare(b.title, "tr"));
  });
  on(doc(db, "users", uid, "settings", "app"), (s) => { S.settings = s.data() || {}; });
  on(col("days"), (s) => {
    const D = {}; s.docs.forEach((d) => { if (!isDay(d.id)) return; const x = d.data(); const c = x.closing || {};
      D[d.id] = { renewal: x.renewal || [], closing: { good: c.good || "", bad: c.bad || "", top: c.top || "" }, priority: x.priority || "" }; });
    S.days = D;
  });
  on(col("decisions"), (s) => { S.decisions = s.docs.map((d) => { const x = d.data(); return { id: d.id, date: x.date || todayKey(), title: x.title || "", why: x.why || "", expect: x.expect || "", reviewAt: x.reviewAt || todayKey(), outcome: x.outcome || "", lesson: x.lesson || "" }; }).sort((a, b) => b.date.localeCompare(a.date)); });
  on(col("pitches"), (s) => { S.pitches = s.docs.map((d) => { const x = d.data(); return { id: d.id, date: x.date || todayKey(), who: x.who || "", result: x.result || "pending" }; }).sort((a, b) => b.date.localeCompare(a.date)); });
  on(col("goals"), (s) => { S.goals = s.docs.map((d) => { const x = d.data(); return { id: d.id, title: x.title || "", quarter: x.quarter || "", role: x.role || "", leadMeasure: { unit: x.leadMeasure?.unit || "derin saat", weeklyTarget: Number(x.leadMeasure?.weeklyTarget ?? 10) }, valueCheck: { reality: x.valueCheck?.reality !== false, constructive: x.valueCheck?.constructive !== false, controllable: x.valueCheck?.controllable !== false } }; }); });
  on(col("words"), (s) => { S.words = s.docs.map((d) => { const x = d.data(); return { id: d.id, lang: x.lang || "", front: x.front || "", back: x.back || "", due: x.due || todayKey(), interval: Number(x.interval) || 0, reps: Number(x.reps) || 0, lapses: Number(x.lapses) || 0, createdAt: x.createdAt || todayKey() }; }).filter((w) => w.front.trim()); });
  on(col("quotes"), (s) => { S.quotes = s.docs.map((d) => ({ id: d.id, context: d.data().context || "", text: d.data().text || "" })); });
  on(col("scorecard"), (s) => { S.scorecard = s.docs.map((d) => ({ id: d.id, text: d.data().text || "", mark: d.data().mark || "=", order: Number(d.data().order) || 0 })).sort((a, b) => a.order - b.order); });
}

/* ---------- 2.x yazmaları (Android Store.kt ile aynı belge biçimi) ---------- */
const settingsRef = () => doc(db, "users", S.user.uid, "settings", "app");
const W = {
  setting(key, value) { S.settings = { ...S.settings, [key]: value }; scheduleRender(); return setDoc(settingsRef(), { [key]: value }, { merge: true }); },
  setLife(date, k, v) {
    const cur = { ...(S.life[date] || {}) }; if (v == null) delete cur[k]; else cur[k] = v;
    S.life = { ...S.life, [date]: cur }; scheduleRender();
    return setDoc(doc(colRef("life"), date), { [k]: v == null ? deleteField() : v }, { merge: true });
  },
  putLifeDay(date, values) {
    if (!Object.keys(values).length) return;
    S.life = { ...S.life, [date]: { ...(S.life[date] || {}), ...values } }; scheduleRender();
    return setDoc(doc(colRef("life"), date), values, { merge: true });
  },
  setLifeMonth(ym, k, v) {
    const cur = { ...(S.lifeMonths[ym] || {}) }; if (v == null) delete cur[k]; else cur[k] = v;
    S.lifeMonths = { ...S.lifeMonths, [ym]: cur }; scheduleRender();
    return setDoc(doc(colRef("lifeMonths"), ym), { [k]: v == null ? deleteField() : v }, { merge: true });
  },
  putLifeMonth(ym, values) {
    if (!Object.keys(values).length) return;
    S.lifeMonths = { ...S.lifeMonths, [ym]: { ...(S.lifeMonths[ym] || {}), ...values } }; scheduleRender();
    return setDoc(doc(colRef("lifeMonths"), ym), values, { merge: true });
  },
  saveLifeGoal(g) {
    const ref = g.id ? doc(colRef("lifeGoals"), g.id) : doc(colRef("lifeGoals"));
    setDoc(ref, { cat: g.cat, group: g.group, title: g.title, unit: g.unit, target: g.target, deadline: g.deadline || null, progress: g.progress || {}, archived: !!g.archived });
    return ref.id;
  },
  deleteLifeGoal: (id) => deleteDoc(doc(colRef("lifeGoals"), id)),
  setPriority: (date, text) => setDoc(doc(colRef("days"), date), { priority: text.trim() }, { merge: true }),
  setClosing(date, c) {
    setDoc(doc(colRef("days"), date), { closing: { good: c.good.trim(), bad: c.bad.trim(), top: c.top.trim() } }, { merge: true });
    return setDoc(doc(colRef("days"), addDays(date, 1)), { priority: c.top.trim() }, { merge: true });
  },
  setRenewal: (date, dims) => setDoc(doc(colRef("days"), date), { renewal: dims }, { merge: true }),
  save(colName, obj) {
    const { id, ...rest } = obj;
    const ref = id ? doc(colRef(colName), id) : doc(colRef(colName));
    setDoc(ref, rest);
    return ref.id;
  },
  remove: (colName, id) => deleteDoc(doc(colRef(colName), id)),
};
window.__W = W;

/* ---------- Yazmalar ---------- */
async function setLog(hid, date, status) {
  const ref = doc(colRef("habitLogs"), `${hid}_${date}`);
  if (!status) return deleteDoc(ref);
  return setDoc(ref, { habitId: hid, date, status, at: serverTimestamp() });
}

function markHabit(hid, status, date = todayKey()) {
  const cur = st(hid, date);
  setLog(hid, date, cur === status ? null : status).catch(fail);
}

const fail = (e) => toast(e?.code === "permission-denied" ? RULES_MSG : (e?.message || String(e)));

/* ---------- Derin seans (tarayıcıda, sekme açık kaldığı sürece) ---------- */
const RUN_KEY = "gelisio_run";
function getRun() { try { return JSON.parse(localStorage.getItem(RUN_KEY) || "null"); } catch { return null; } }
function setRun(v) { try { if (v) localStorage.setItem(RUN_KEY, JSON.stringify(v)); else localStorage.removeItem(RUN_KEY); } catch { /* özel pencere */ } }

async function finishRun() {
  const r = getRun();
  if (!r) return;
  const p = S.projects.find((x) => x.id === r.projectId);
  const minutes = Math.max(1, Math.round((Date.now() - r.start) / 60000));
  await setDoc(doc(colRef("sessions"), newId("sessions")), {
    projectId: r.projectId, start: r.start, end: r.start + minutes * 60000, minutes, ritualChecks: r.ritual,
    kind: p?.kind === "hobby" ? "practice" : "deep",
  });
  setRun(null);
  toast(`${minutes} dk kaydedildi`);
  scheduleRender();
}

/* ---------- Bildirim ---------- */
let toastTimer;
/** Masaüstü (Electron): Google gömülü pencerede girişi engelliyor. Giriş sistem tarayıcısında yapılır,
 *  kimlik bilgisi yerel sunucu üzerinden (yalnızca 127.0.0.1) tek seferlik anahtarla geri alınır. */
async function desktopLogin() {
  const n = crypto.randomUUID();
  window.open(`/giris.html?n=${n}`, "_blank");
  toast("Tarayıcında açılan sayfadan Google ile giriş yap");
  const until = Date.now() + 5 * 60 * 1000;
  while (Date.now() < until) {
    await new Promise((r) => setTimeout(r, 1500));
    const r = await fetch(`/auth/poll?n=${n}`).catch(() => null);
    if (r && r.status === 200) {
      const c = await r.json();
      await signInWithCredential(auth, GoogleAuthProvider.credential(c.idToken || null, c.accessToken || null));
      return;
    }
  }
  toast("Giriş zaman aşımına uğradı, tekrar dene");
}

function toast(msg) {
  const el = $("#toast");
  el.textContent = msg;
  el.hidden = false;
  clearTimeout(toastTimer);
  toastTimer = setTimeout(() => { el.hidden = true; }, 2600);
}

/* ---------- Görünümler ---------- */
const chain = (h, t, n = 14) => {
  let html = "";
  for (let i = n - 1; i >= 0; i--) html += `<span class="c ${cellOf(h, addDays(t, -i), t)}"></span>`;
  return `<div class="chain" aria-label="Son ${n} gün">${html}</div>`;
};

const cueText = (h) => {
  if (h.cue.type === "stack") {
    const other = S.habits.find((x) => x.id === h.cue.afterHabitId);
    return other ? `Şundan sonra: ${esc(other.name)}` : "İstifleme işareti";
  }
  return [h.cue.time, h.cue.place].filter(Boolean).map(esc).join(" · ") || "İşaret yok";
};

const statusButtons = (h, date) => {
  const s = st(h.id, date);
  return `<div class="seg-group">
    <button class="seg ${s === "full" ? "on" : ""}" data-a="mark" data-id="${h.id}" data-s="full" data-d="${date}">Tam</button>
    <button class="seg ${s === "min" ? "on" : ""}" data-a="mark" data-id="${h.id}" data-s="min" data-d="${date}">Min</button>
    <button class="seg ${s === "skip" ? "on" : ""}" data-a="mark" data-id="${h.id}" data-s="skip" data-d="${date}">Atla</button>
  </div>`;
};

function viewToday() {
  const t = todayKey();
  const hsAll = activeHabits().filter((h) => scheduled(h, t));
  const lvl = CEO.Ceo.level(S.settings || {});
  const lv = (n) => lvl === 0 || lvl >= n;
  const hs = lv(3) || U.allHabits ? hsAll : hsAll.slice(0, 3);
  const doneN = hsAll.filter((h) => isDone(st(h.id, t))).length;
  const missed = activeHabits().filter((h) => missedYesterday(h, t) && st(h.id, t) == null);
  const nudges = lv(4) ? activeHabits().map((h) => [h, goldilocks(h, t)]).filter((x) => x[1]) : [];
  const blocks = S.profile.deepBlocks.filter((b) => b.day === dow(t));
  const projName = (id) => S.projects.find((p) => p.id === id)?.title || "";
  const sc = scoreOf(t);
  const dueStds = S.standards.filter((s) => T.isDue(s, S.sidx, t))
    .sort((a, b) => (T.kept(S.sidx, a.id, t) !== undefined) - (T.kept(S.sidx, b.id, t) !== undefined) || (a.time || "99").localeCompare(b.time || "99"));
  const i = lifeInputs();
  const V = V2.V;
  const evening = new Date().getHours() >= 17;
  const pri = S.days[t]?.priority || "";
  const dueDecisions = (S.decisions || []).filter((d) => !d.outcome && d.reviewAt <= t);

  const closingCard = () => { const c = S.days[t]?.closing || { good: "", bad: "", top: "" };
    return `<form class="glass card" data-f="closing"><h2>Akşam kapanışı</h2><p class="muted">Günü kapat: bir iyi, bir kötü, yarının tek önceliği.</p>
      <label class="field">Bugün iyi giden<input name="good" maxlength="140" value="${esc(c.good)}"></label>
      <label class="field">Bugün kötü giden<input name="bad" maxlength="140" value="${esc(c.bad)}"></label>
      <label class="field">Yarının tek önceliği<input name="top" maxlength="140" value="${esc(c.top)}"></label>
      <button class="primary block" type="submit">Günü kapat</button></form>`; };
  const more = `
    ${V2.V.studyPlanCard()}
    ${V.bottleneckCard(i)}${V.questionCard(i)}${evening ? "" : closingCard()}
    ${lv(3) && dueDecisions.length ? `<a class="glass card" href="#/decisions"><h2>Değerlendirme zamanı</h2><p class="muted">${dueDecisions.length} kararın sonucunu yaz: ${esc(dueDecisions.map((d) => d.title).join(", "))}</p></a>` : ""}
    ${missed.length ? `<section class="section"><h3>Dün kaçırdın</h3>${missed.map((h) => `
      <div class="glass card nudge"><div><h2>${esc(h.name)}</h2><p class="muted">${h.twoMinVersion ? esc(h.twoMinVersion) : "Bugün en küçük sürümünü yap."}</p><a class="linkish" href="#/juststart/${h.id}">Sadece başla · 2 dk ›</a></div>
        <div class="seg-group" style="justify-self:start"><button class="seg" data-a="mark" data-id="${h.id}" data-s="min" data-d="${t}">2 dk sürümü yaptım</button></div></div>`).join("")}</section>` : ""}
    ${nudges.length ? `<section class="section"><h3>Ayar önerisi</h3>${nudges.map(([h, dir]) => `
      <div class="glass card nudge good"><div><h2>${esc(h.name)}</h2><p class="muted">${dir === "up"
        ? "Son 14 günde %95 üstü tutarlılık. Zorluğu bir kademe artırmak için kabul et."
        : "Son 14 günde %60 altı. Bu hafta 2 dakikalık sürüme in ve kabul et."}</p></div>
        <div class="hr"><button class="ghost" data-a="accept" data-id="${h.id}" data-dir="${dir}">Kabul et</button></div></div>`).join("")}</section>` : ""}
    ${blocks.length ? `<div class="glass card"><h3>Derin bloklar</h3><div class="checks">${blocks.map((b) =>
      `<span class="tag mint">${esc(b.time)} · ${b.minutes} dk${b.projectId ? " · " + esc(projName(b.projectId)) : ""}</span>`).join("")}</div></div>` : ""}
    <section class="section"><h3>Bölümler</h3>${sectionTiles(t)}
      <div class="tiles" style="margin-top:12px"><a class="glass tile" href="#/langs"><span class="ico">🗣️</span><strong>Diller</strong><span class="faint">bugün ${T.langMinutes(S.langLogs, null, t, t)} dk${isSession(t) ? " · seansta 3 saat" : ""}</span></a>
      <a class="glass tile" href="#/report"><span class="ico">📊</span><strong>Haftalık rapor</strong><span class="faint">${dow(t) === 7 ? "bugün hazır" : "haftanın gidişatı"}</span></a></div></section>`;

  return `
  <header class="head"><div class="title-row">${logoSvg(44)}<div><p class="eyebrow">${esc(fmtLong(t))}</p><h1>Bugün</h1></div></div>
    <a class="chip" href="#/levels">${lvl ? `Seviye ${lvl}` : "Tüm modüller"}</a></header>
  ${S.profile.mission ? `<p class="mission">${esc(S.profile.mission)}</p>` : ""}
  ${V.dayModeBanner(i)}
  <div class="glass card strong" style="margin-top:12px">
    <div class="hr">
      <div><span class="big">${sc.pct == null ? "—" : Math.round(sc.pct * 100) + "%"} <span style="font-size:15px;color:var(--text2)">o kişi</span></span>
        <span class="muted">${sc.done}/${sc.due} iş · ${doneN}/${hsAll.length} alışkanlık · ${dueStds.filter((s) => T.kept(S.sidx, s.id, t) === true).length}/${dueStds.length} standart</span>
        ${S.profile.futureSelf ? `<p class="muted" style="color:var(--lavender)">Bugün de ${esc(S.profile.futureSelf)} ol.</p>` : ""}</div>
      <a class="ghost" href="#/habit/new">+ Alışkanlık</a>
    </div>
    ${bar(sc.pct || 0)}
  </div>
  <form class="glass card" data-f="priority" style="margin-top:12px"><h3 style="margin:0">Bugünün tek önceliği</h3>
    <div class="hr"><input name="p" maxlength="140" value="${esc(pri)}" placeholder="Bugün tek bir şey yapsan ne olurdu?"><button class="primary" type="submit">Kaydet</button></div></form>

  <section class="section">
    <div class="hr"><h3 style="margin:0">Alışkanlıklar</h3><a class="linkish" href="#/scorecard">Skor kartı</a></div>
    ${hs.length ? hs.map((h) => `
      <div class="glass item" style="display:grid;gap:12px">
        <div class="hr">
          <a href="#/habit/${h.id}" class="grow"><h2 style="margin:0">${esc(h.name)}</h2>
            <span class="muted">${cueText(h)}</span></a>
          ${statusButtons(h, t)}
        </div>
        ${chain(h, t)}
      </div>`).join("")
      : `<div class="glass empty"><p class="muted">Bugün planlı alışkanlık yok.</p><a class="primary" href="#/habit/new">İlk alışkanlığını ekle</a></div>`}
    ${hsAll.length > hs.length ? `<button class="linkish" data-a="allHabits">Tümünü göster (${hsAll.length})</button>` : ""}
  </section>
  ${lv(2) && dueStds.length ? `<section class="section"><div class="hr"><h3 style="margin:0">O kişi bugün</h3><a class="linkish" href="#/transform">Tümü ›</a></div>
    ${dueStds.map((s) => stdRow(s, t)).join("")}</section>` : ""}
  <section class="section">${V.revenueTodayCard(i)}${evening ? closingCard() : ""}</section>

  <section class="section"><button class="glass card" style="text-align:left;width:100%" data-a="todayMore">
    <div class="hr"><div><strong>${U.more ? "Daha az göster" : "Daha fazla"}</strong><p class="muted">Darboğaz, günün sorusu, kısayollar, derin blok, ayar önerileri${evening ? "" : ", akşam kapanışı"}</p></div><span class="faint">${U.more ? "▾" : "›"}</span></div></button>
    ${U.more ? more : ""}</section>`;
}

function viewHabits() {
  const t = todayKey();
  const hs = activeHabits();
  const groups = S.identities
    .map((i) => ({ i, list: hs.filter((h) => h.identityId === i.id) }))
    .filter((g) => g.list.length);
  const loose = hs.filter((h) => !S.identities.some((i) => i.id === h.identityId));
  const card = (h) => {
    const c = consistency(h, t);
    return `<a class="glass item" href="#/habit/${h.id}">
      <div class="grow"><h2 style="margin:0;font-size:16px">${esc(h.name)}</h2>
        <span class="muted">${cueText(h)} · ${stageOf(reps(h))}</span></div>
      <div style="text-align:right"><span class="big" style="font-size:20px">${pct(c)}</span><span class="faint">tutarlılık</span></div>
    </a>`;
  };
  return `
  <header class="head"><div><p class="eyebrow">${activeHabits().length} aktif</p><h1>Alışkanlık</h1></div>
    <a class="primary" href="#/habit/new">Yeni</a></header>
  ${!hs.length ? `<div class="glass empty"><p class="muted">Henüz alışkanlık yok. Kimlik seç, küçük bir sürüm tanımla, işaretini koy.</p><a class="primary" href="#/habit/new">Başla</a></div>` : ""}
  ${groups.map((g) => `<section class="section"><div><p class="eyebrow">Kimlik</p><h2>${esc(g.i.statement)}</h2>
    <span class="muted">${votes(g.i.id)} oy</span></div>${g.list.map(card).join("")}</section>`).join("")}
  ${loose.length ? `<section class="section"><h3>Kimliksiz</h3>${loose.map(card).join("")}</section>` : ""}`;
}

function viewHabitDetail(id) {
  const h = S.habits.find((x) => x.id === id);
  if (!h) return notFound("Alışkanlık bulunamadı");
  const t = todayKey();
  const id2 = S.identities.find((i) => i.id === h.identityId);
  const proj = S.projects.find((p) => p.id === h.projectId);
  const c = consistency(h, t);
  const r = reps(h);
  const chain30 = (() => {
    let html = "";
    for (let i = 29; i >= 0; i--) html += `<span class="c ${cellOf(h, addDays(t, -i), t)}"></span>`;
    return `<div class="chain" style="gap:5px">${html}</div>`;
  })();
  return `
  <a class="back" href="#/habits">‹ Alışkanlık</a>
  <header class="head" style="margin-bottom:8px"><div><h1 style="font-size:26px">${esc(h.name)}</h1>
    ${h.archived ? `<span class="tag warn">Arşivde</span>` : ""}</div></header>

  <div class="stats">
    <div class="stat"><span class="faint">Tutarlılık</span><span class="big">${pct(c)}</span></div>
    <div class="stat"><span class="faint">Seri</span><span class="big">${streak(h, t)}</span></div>
    <div class="stat"><span class="faint">${stageOf(r)}</span><span class="big">${r}</span></div>
  </div>

  <div class="glass card">
    <div class="hr"><h3 style="margin:0">Bugün</h3>${statusButtons(h, t)}</div>
    <div><h3>Son 30 gün</h3>${chain30}
      <p class="faint" style="margin-top:8px">Yeşil: tam · mor: min · sarı: tek kaçırma · kırmızı: art arda kaçırma</p></div>
  </div>

  <div class="glass card">
    ${id2 ? `<div><h3>Kimlik</h3><p>${esc(id2.statement)}</p><p class="faint">${votes(id2.id)} oy</p></div>` : ""}
    <div><h3>Tam sürüm</h3><p>${esc(h.fullVersion) || "—"}</p></div>
    <div><h3>2 dakikalık sürüm</h3><p>${esc(h.twoMinVersion) || "—"}</p></div>
    <div><h3>İşaret</h3><p>${cueText(h)}</p></div>
    <div><h3>Ödül</h3><p>${esc(h.reward) || "—"}</p></div>
    ${proj ? `<div><h3>Bağlı proje</h3><a class="tag mint" href="#/project/${proj.id}">${esc(proj.title)}</a></div>` : ""}
  </div>

  <div class="row2" style="margin-top:14px">
    <a class="ghost" href="#/habit/${h.id}/edit" style="text-align:center">Düzenle</a>
    <button class="ghost" data-a="archHabit" data-id="${h.id}">${h.archived ? "Arşivden çıkar" : "Arşivle"}</button>
  </div>
  <button class="danger block" style="margin-top:12px" data-a="delHabit" data-id="${h.id}">Alışkanlığı sil</button>`;
}

function viewHabitForm(id) {
  const h = id ? S.habits.find((x) => x.id === id) : null;
  if (id && !h) return notFound("Alışkanlık bulunamadı");
  const cur = h || { name: "", identityId: "", fullVersion: "", twoMinVersion: "", cue: { type: "time", time: "", place: "", afterHabitId: "" }, reward: "", days: [1, 2, 3, 4, 5, 6, 7], projectId: "" };
  const others = S.habits.filter((x) => x.id !== id && !x.archived);
  return `
  <a class="back" href="${h ? `#/habit/${h.id}` : "#/habits"}">‹ Geri</a>
  <h1 style="font-size:26px;margin-bottom:14px">${h ? "Düzenle" : "Yeni alışkanlık"}</h1>
  <form class="glass card" data-f="habit">
    <input type="hidden" name="id" value="${h?.id || ""}">
    <label class="field">Ad<input name="name" required value="${esc(cur.name)}" placeholder="Örn. Sabah 10 sayfa okuma"></label>
    <label class="field">Kimlik
      <select name="identityId">
        <option value="">— yok —</option>
        ${S.identities.map((i) => `<option value="${i.id}" ${i.id === cur.identityId ? "selected" : ""}>${esc(i.statement)}</option>`).join("")}
      </select>
    </label>
    <label class="field">Tam sürüm<input name="fullVersion" value="${esc(cur.fullVersion)}" placeholder="Ne yapacağını net yaz"></label>
    <label class="field">2 dakikalık sürüm<input name="twoMinVersion" value="${esc(cur.twoMinVersion)}" placeholder="Kötü günde bunu yap"></label>
    <label class="field">İşaret türü
      <select name="cueType">
        <option value="time" ${cur.cue.type !== "stack" ? "selected" : ""}>Saat ve yer</option>
        <option value="stack" ${cur.cue.type === "stack" ? "selected" : ""}>Şundan sonra</option>
      </select>
    </label>
    <div class="row2">
      <label class="field">Saat<input type="time" name="cueTime" value="${esc(cur.cue.time)}"></label>
      <label class="field">Yer<input name="cuePlace" value="${esc(cur.cue.place)}" placeholder="Mutfak masası"></label>
    </div>
    <label class="field">Şundan sonra (alışkanlık)
      <select name="afterHabitId">
        <option value="">— seç —</option>
        ${others.map((o) => `<option value="${o.id}" ${o.id === cur.cue.afterHabitId ? "selected" : ""}>${esc(o.name)}</option>`).join("")}
      </select>
    </label>
    <label class="field">Ödül<input name="reward" value="${esc(cur.reward)}"></label>
    <div class="field">Günler
      <div class="checks">${DAYS.map((d, i) => `<label><input type="checkbox" name="days" value="${i + 1}" ${cur.days.includes(i + 1) ? "checked" : ""}>${d}</label>`).join("")}</div>
    </div>
    <label class="field">Bağlı proje/hobi
      <select name="projectId">
        <option value="">— yok —</option>
        ${S.projects.filter((p) => !p.archived).map((p) => `<option value="${p.id}" ${p.id === cur.projectId ? "selected" : ""}>${esc(p.title)}</option>`).join("")}
      </select>
    </label>
    <button class="primary block" type="submit">Kaydet</button>
  </form>`;
}

function projectCard(p, t) {
  const pctDone = Math.round(milestonePct(p) * 100);
  const wk = p.kind === "hobby" ? weeklyPractice(p, t) : weekDeepMinutes(t, p.id);
  const target = p.kind === "hobby" ? p.weeklyPracticeMin : (p.leadMeasure.weeklyTarget * 60);
  return `<a class="glass item" href="#/project/${p.id}" style="display:grid;gap:10px">
    <div class="hr"><div class="grow"><h2 style="margin:0;font-size:17px">${esc(p.title)}</h2>
      <span class="muted">${DIM[p.dimension] || ""}${p.kind === "hobby" ? ` · Seviye ${p.skillLevel}/10` : ""}</span></div>
      <span class="tag ${pctDone === 100 ? "mint" : ""}">${p.milestones.length ? pctDone + "%" : "—"}</span></div>
    ${bar(target ? wk / target : 0)}
    <span class="faint">${p.kind === "hobby" ? "Bu hafta pratik" : "Bu hafta derin"}: ${Math.round(wk)} / ${target} dk</span>
  </a>`;
}

function viewProjects(kind) {
  const t = todayKey();
  const list = S.projects.filter((p) => !p.archived && p.kind === kind);
  return `
  <header class="head"><div><p class="eyebrow">${kind === "hobby" ? "Hobi ve beceri" : "Hedefe bağlı işler"}</p><h1>${kind === "hobby" ? "Hobiler" : "Projeler"}</h1></div>
    <a class="primary" href="#/project/new/${kind}">Yeni</a></header>
  <div class="seg-tabs" style="margin-bottom:16px">
    <a href="#/projects/project" class="${kind === "project" ? "on" : ""}">Projeler</a>
    <a href="#/projects/hobby" class="${kind === "hobby" ? "on" : ""}">Hobiler</a>
  </div>
  ${list.length ? `<div class="stack">${list.map((p) => projectCard(p, t)).join("")}</div>`
    : `<div class="glass empty"><p class="muted">${kind === "hobby" ? "Bir beceri seç ve haftalık pratik hedefini koy." : "Bir proje ekle; kilometre taşlarını işaretle."}</p><a class="primary" href="#/project/new/${kind}">Ekle</a></div>`}`;
}

function viewProjectDetail(id) {
  const p = S.projects.find((x) => x.id === id);
  if (!p) return notFound("Proje bulunamadı");
  const t = todayKey();
  const run = getRun();
  const running = run && run.projectId === p.id;
  const sessions = S.sessions.filter((s) => s.projectId === p.id).slice(0, 12);
  const outs = S.outputs.filter((o) => o.projectId === p.id);
  const linked = activeHabits().filter((h) => h.projectId === p.id);
  const wk = p.kind === "hobby" ? weeklyPractice(p, t) : weekDeepMinutes(t, p.id);
  const target = p.kind === "hobby" ? p.weeklyPracticeMin : p.leadMeasure.weeklyTarget * 60;
  const ready = levelUpReady(p, t);

  return `
  <a class="back" href="#/projects/${p.kind}">‹ ${p.kind === "hobby" ? "Hobiler" : "Projeler"}</a>
  <header class="head" style="margin-bottom:8px"><div><h1 style="font-size:26px">${esc(p.title)}</h1>
    <span class="muted">${DIM[p.dimension] || ""}${p.dueDate ? " · Hedef: " + fmtShort(p.dueDate) : ""}</span></div></header>

  ${running ? `<div class="glass runbar"><div class="hr" style="gap:10px"><span class="ring-dot"></span><span class="clock" id="runClock">${fmtClock(Date.now() - run.start)}</span></div>
    <div class="row2" style="grid-template-columns:auto auto;gap:8px"><button class="primary" data-a="finishRun">Bitir ve kaydet</button><button class="ghost" data-a="cancelRun">Vazgeç</button></div></div>` : ""}

  <div class="glass card">
    <div class="hr"><div><h3 style="margin:0">Bu hafta</h3><span class="faint">${Math.round(wk)} / ${target} dk</span></div>
      <span class="big" style="font-size:22px">${target ? pct(wk / target) : "—"}</span></div>
    ${bar(target ? wk / target : 0)}
    ${p.kind === "hobby" ? `
      <div class="hr"><span>Seviye ${p.skillLevel}/10</span>
        <div class="seg-group"><button class="seg" data-a="skill" data-id="${p.id}" data-d="-1" ${p.skillLevel <= 1 ? "disabled" : ""}>−</button>
        <button class="seg" data-a="skill" data-id="${p.id}" data-d="1" ${p.skillLevel >= 10 ? "disabled" : ""}>+</button></div></div>
      ${ready ? `<div class="glass nudge good" style="padding:14px 16px"><p>4 haftadır pratik hedefini tutuyorsun. Seviye atlamaya hazırsın.</p>
        <button class="primary block" style="margin-top:10px" data-a="skill" data-id="${p.id}" data-d="1">Seviye +1</button></div>` : ""}
      ${p.outputType ? `<p class="faint">Üretim türü: ${esc(p.outputType)}</p>` : ""}` : ""}
  </div>

  ${!running ? `
  <section class="section"><h3>Derin seans</h3>
    <form class="glass card" data-f="startRun">
      <input type="hidden" name="projectId" value="${p.id}">
      <p class="muted">Başlatmadan önce üç ritüeli onayla.</p>
      <div class="checks">
        <label><input type="checkbox" name="ritual" value="phone">Telefon sessiz ve uzakta</label>
        <label><input type="checkbox" name="ritual" value="one">Tek iş açık</label>
        <label><input type="checkbox" name="ritual" value="goal">Hedef yazılı</label>
      </div>
      <button class="primary block" type="submit">Seansı başlat</button>
    </form>
  </section>` : ""}

  <section class="section"><h3>Manuel seans ekle</h3>
    <form class="glass card" data-f="session">
      <input type="hidden" name="projectId" value="${p.id}">
      <div class="row2">
        <label class="field">Dakika<input type="number" name="minutes" min="1" max="600" required value="30"></label>
        <label class="field">Tür<input value="${p.kind === "hobby" ? "Pratik" : "Derin"}" disabled></label>
      </div>
      <button class="ghost block" type="submit">Ekle</button>
    </form>
  </section>

  <section class="section"><h3>Kilometre taşları</h3>
    <div class="glass card">
      ${p.milestones.length ? p.milestones.map((m, i) => `
        <label class="inline-check"><input type="checkbox" data-a="ms" data-pid="${p.id}" data-i="${i}" ${m.done ? "checked" : ""}>
          <span style="${m.done ? "text-decoration:line-through;color:var(--text2)" : ""}">${esc(m.title)}</span></label>`).join("")
        : `<p class="muted">Kilometre taşı yok. Düzenle ekranından ekleyebilirsin.</p>`}
    </div>
  </section>

  ${linked.length ? `<section class="section"><h3>Bağlı alışkanlıklar</h3>${linked.map((h) => `
    <a class="glass item" href="#/habit/${h.id}"><div class="grow"><h2 style="margin:0;font-size:16px">${esc(h.name)}</h2>
    <span class="muted">${stageOf(reps(h))} · ${pct(consistency(h, t))}</span></div>${chain(h, t, 7)}</a>`).join("")}</section>` : ""}

  <section class="section"><h3>Seanslar</h3>
    ${sessions.length ? sessions.map((s) => `<div class="glass item">
      <div class="grow"><span>${fmtShort(sessDate(s))}</span> <span class="muted">· ${s.minutes} dk · ${s.kind === "practice" ? "pratik" : "derin"}</span></div>
      <button class="linkish" data-a="delSession" data-id="${s.id}">Sil</button></div>`).join("")
      : `<p class="muted">Henüz seans yok.</p>`}
  </section>

  ${p.kind === "hobby" ? `<section class="section"><h3>Üretimler</h3>
    <form class="glass card" data-f="output">
      <input type="hidden" name="projectId" value="${p.id}">
      <label class="field">Ne ürettin?<textarea name="note" required placeholder="Kısa not"></textarea></label>
      <button class="ghost block" type="submit">Kaydet</button>
    </form>
    ${outs.map((o) => `<div class="glass item"><div class="grow"><p>${esc(o.note)}</p><span class="faint">${fmtShort(o.date)}</span></div>
      <button class="linkish" data-a="delOutput" data-id="${o.id}">Sil</button></div>`).join("")}
  </section>` : ""}

  <div class="row2" style="margin-top:22px">
    <a class="ghost" href="#/project/${p.id}/edit" style="text-align:center">Düzenle</a>
    <button class="ghost" data-a="archProj" data-id="${p.id}">Arşivle</button>
  </div>
  <button class="danger block" style="margin-top:12px" data-a="delProj" data-id="${p.id}">Projeyi sil</button>`;
}

function viewProjectForm(id, kindArg) {
  const p = id ? S.projects.find((x) => x.id === id) : null;
  if (id && !p) return notFound("Proje bulunamadı");
  const kind = p?.kind || kindArg || "project";
  const cur = p || { title: "", identityId: "", dimension: "physical", dueDate: "", milestones: [], leadMeasure: { unit: "derin saat", weeklyTarget: 10 }, outputType: "", weeklyPracticeMin: 120, skillLevel: 1 };
  return `
  <a class="back" href="${p ? `#/project/${p.id}` : `#/projects/${kind}`}">‹ Geri</a>
  <h1 style="font-size:26px;margin-bottom:14px">${p ? "Düzenle" : kind === "hobby" ? "Yeni hobi" : "Yeni proje"}</h1>
  <form class="glass card" data-f="project">
    <input type="hidden" name="id" value="${p?.id || ""}">
    <input type="hidden" name="kind" value="${kind}">
    <label class="field">Ad<input name="title" required value="${esc(cur.title)}"></label>
    <label class="field">Kimlik
      <select name="identityId"><option value="">— yok —</option>
        ${S.identities.map((i) => `<option value="${i.id}" ${i.id === cur.identityId ? "selected" : ""}>${esc(i.statement)}</option>`).join("")}</select>
    </label>
    <label class="field">Boyut
      <select name="dimension">${Object.entries(DIM).map(([k, v]) => `<option value="${k}" ${k === cur.dimension ? "selected" : ""}>${v}</option>`).join("")}</select>
    </label>
    <label class="field">Kilometre taşları (her satıra bir tane)<textarea name="milestones">${esc(cur.milestones.map((m) => m.title).join("\n"))}</textarea></label>
    <div class="row2">
      <label class="field">Haftalık ölçü birimi<input name="leadUnit" value="${esc(cur.leadMeasure.unit)}"></label>
      <label class="field">Haftalık hedef<input type="number" name="leadTarget" min="0" step="0.5" value="${cur.leadMeasure.weeklyTarget}"></label>
    </div>
    ${kind === "hobby" ? `
      <div class="row2">
        <label class="field">Haftalık pratik (dk)<input type="number" name="weeklyPracticeMin" min="0" step="15" value="${cur.weeklyPracticeMin}"></label>
        <label class="field">Seviye (1–10)<input type="number" name="skillLevel" min="1" max="10" value="${cur.skillLevel}"></label>
      </div>
      <label class="field">Üretim türü<input name="outputType" value="${esc(cur.outputType)}" placeholder="Örn. resim, şiir, parça"></label>` : ""}
    <label class="field">Hedef tarihi<input type="date" name="dueDate" value="${cur.dueDate || ""}"></label>
    <button class="primary block" type="submit">Kaydet</button>
  </form>`;
}

function viewWeek() {
  const t = todayKey();
  const wk = isoWeek(t);
  const review = S.weeks[wk]?.review || {};
  const days = weekDays(t);
  const hs = activeHabits();
  let sched = 0, done = 0;
  hs.forEach((h) => days.forEach((d) => { if (d <= t && scheduled(h, d)) { sched++; if (isDone(st(h.id, d))) done++; } }));
  const deep = weekDeepMinutes(t);
  return `
  <header class="head"><div><p class="eyebrow">${fmtShort(weekStartKey(t))} – ${fmtShort(addDays(weekStartKey(t), 6))}</p><h1>İş</h1></div>
    <div class="chips"><a class="chip on" href="#/week">Hafta</a><a class="chip" href="#/focus">Odak</a><a class="chip" href="#/revenue">Gelir</a></div></header>

  <div class="stats">
    <div class="stat"><span class="faint">Derin saat</span><span class="big">${(deep / 60).toFixed(1)}</span></div>
    <div class="stat"><span class="faint">Alışkanlık</span><span class="big">${done}/${sched}</span></div>
    <div class="stat"><span class="faint">Proje</span><span class="big">${S.projects.filter((p) => !p.archived).length}</span></div>
  </div>

  <section class="section"><h3>Projeler bu hafta</h3>
    ${S.projects.filter((p) => !p.archived).map((p) => {
      const v = p.kind === "hobby" ? weeklyPractice(p, t) : weekDeepMinutes(t, p.id);
      const target = p.kind === "hobby" ? p.weeklyPracticeMin : p.leadMeasure.weeklyTarget * 60;
      return `<a class="glass item" href="#/project/${p.id}" style="display:grid;gap:8px">
        <div class="hr"><span>${esc(p.title)}</span><span class="faint">${Math.round(v)} / ${target} dk</span></div>${bar(target ? v / target : 0)}</a>`;
    }).join("") || `<p class="muted">Henüz proje yok.</p>`}
  </section>

  <section class="section"><div class="hr"><h3 style="margin:0">Derin bloklar</h3><a class="linkish" href="#/deepblocks">Düzenle ›</a></div>
    <div class="glass card">${S.profile.deepBlocks.length ? S.profile.deepBlocks.map((b) =>
      `<div class="hr"><span>${DAYS[b.day - 1] || ""} · ${esc(b.time)}</span><span class="muted">${b.minutes} dk</span></div>`).join("")
      : `<a class="ghost block" href="#/deepblocks">Derin blok ekle</a>`}</div>
  </section>

  <section class="section"><h3>Haftalık gözden geçirme · ${wk}</h3>
    <form class="glass card" data-f="review">
      <label class="field">Neyi iyi yaptım?<textarea name="worked">${esc(review.worked)}</textarea></label>
      <label class="field">Neyi yapamadım?<textarea name="didnt">${esc(review.didnt)}</textarea></label>
      <label class="field">Gelecek hafta ne değişecek?<textarea name="change">${esc(review.change)}</textarea></label>
      <button class="primary block" type="submit">Kaydet</button>
    </form>
  </section>`;
}

function viewNotifications() {
  const p = S.profile;
  return `  <section class="section">
    <div class="glass card">
      <p class="muted">Tarayıcı bildirimleri sadece Gelisio açıkken (sekme ya da kurulu uygulama) gelir. Telefon kapalıyken dürtmeyi Android yapar.</p>
      ${typeof Notification === "undefined" ? `<p class="muted">Bu tarayıcı bildirim desteklemiyor.</p>`
        : Notification.permission === "granted" ? `<span class="tag mint">Tarayıcı bildirimi açık</span>`
        : `<button class="primary block" data-a="notifPerm">Tarayıcı bildirimlerini aç</button>`}
      <button class="ghost block" data-a="notifTest">Dürtme dene</button>
    </div>
    <form class="glass card" data-f="notify">
      <div class="field">Yoğunluk<div class="checks">${Object.entries(T.LEVELS).map(([k, v]) => `<label><input type="radio" name="nagLevel" value="${k}" ${(p.nagLevel || "brutal") === k ? "checked" : ""}>${v.label}</label>`).join("")}</div></div>
      <p class="faint">Acımasız: saatli iş 30 dk arayla 8 kez daha, günde 8 tarama, boşta kalma uyarıları. Israrcı: 60 dk arayla 3 kez, 4 tarama. Sakin: tek hatırlatma.</p>
      <div class="row2"><label class="field">Sabah brifingi<input type="time" name="wakeTime" value="${esc(p.wakeTime || "07:30")}"></label>
        <label class="field">Sessiz başlangıç<input type="time" name="quietStart" value="${esc(p.quietStart || "23:30")}"></label></div>
      <label class="field">Sessiz bitiş<input type="time" name="quietEnd" value="${esc(p.quietEnd || "07:00")}"></label>
      <div class="field">Seans günleri<div class="checks">${DAYS.map((d, i) => `<label><input type="checkbox" name="dialysisDays" value="${i + 1}" ${(p.dialysisDays || []).includes(i + 1) ? "checked" : ""}>${d}</label>`).join("")}</div></div>
      <button class="ghost block" type="submit">Kaydet</button>
    </form>
  </section>

`;
}

function viewMe() {
  const p = S.profile;
  return `
  <header class="head"><div><p class="eyebrow">${esc(S.user?.email || "")}</p><h1>Ben</h1></div></header>

  <section class="section"><h3>Senkron durumu</h3><div class="glass card">
    <p><strong>${esc(S.user?.email || "Oturum yok")}</strong></p>
    <p class="faint">Kimlik: ${esc((S.user?.uid || "").replace(/^(.{6}).*(.{4})$/, "$1…$2"))}</p>
    <p class="faint" style="color:${S.profile.fromServer ? "var(--mint)" : "var(--critical)"}">${S.profile.fromServer ? "Sunucuya bağlı ✓" : "Yalnızca bu cihazdaki önbellek — sunucuya ulaşılamadı"}</p>
    <p class="faint">${S.habits.length} alışkanlık · ${S.standards.length} standart · ${(S.weights || []).length} tartı</p>
  </div></section>

  <section class="section"><h3>Misyon, roller, değerler</h3>
    <form class="glass card" data-f="profile">
      <label class="field">Misyon<textarea name="mission">${esc(p.mission)}</textarea></label>
      <label class="field">Roller (her satıra bir tane, en fazla 7)<textarea name="roles">${esc(p.roles.join("\n"))}</textarea></label>
      <label class="field">Değerler (her satıra bir tane)<textarea name="values">${esc(p.values.join("\n"))}</textarea></label>
      <label class="field">Çalışma felsefesi
        <select name="workPhilosophy"><option value="">— seç —</option>
          ${PHIL.map(([k, v]) => `<option value="${k}" ${k === p.workPhilosophy ? "selected" : ""}>${v}</option>`).join("")}</select>
      </label>
      <button class="primary block" type="submit">Kaydet</button>
    </form>
  </section>

  <section class="section"><h3>Kimlikler</h3>
    ${S.identities.map((i) => `<div class="glass item"><div class="grow"><p>${esc(i.statement)}</p>
      <span class="faint">${votes(i.id)} oy</span></div>
      <button class="linkish" data-a="delIdentity" data-id="${i.id}">Sil</button></div>`).join("") || `<p class="muted">Henüz kimlik yok.</p>`}
    <form class="glass card" data-f="identity">
      <label class="field">Yeni kimlik cümlesi<input name="statement" required placeholder="Ben … biriyim"></label>
      <button class="ghost block" type="submit">Ekle</button>
    </form>
  </section>

${viewNotifications()}

  <section class="section">
    <button class="ghost block" data-a="logout">Çıkış yap</button>
    <p class="faint" style="text-align:center">Widget ve kapalıyken gelen bildirimler yalnızca Android'de.</p>
  </section>`;
}

function viewLogin() {
  return `
  <main class="login"><div class="glass login-card">
    <img src="icon.png" alt="">
    <div><h1>Gelisio</h1><p class="muted" style="margin-top:8px">Alışkanlıkların, projelerin ve derin çalışman tek yerde. Telefonla aynı hesap, aynı veri.</p></div>
    ${S.error ? `<p class="error">${esc(S.error)}</p>` : ""}
    <button class="primary block" data-a="login">Google ile giriş yap</button>
  </div></main>`;
}

const notFound = (msg) => `<a class="back" href="#/today">‹ Bugün</a><div class="glass empty"><p class="muted">${msg}</p></div>`;

function runBar() {
  const r = getRun();
  if (!r) return "";
  const p = S.projects.find((x) => x.id === r.projectId);
  if (!p) return "";
  return `<a href="#/project/${p.id}" class="glass runbar"><span class="grow"><span class="ring-dot" style="display:inline-block;margin-right:8px"></span>${esc(p.title)}</span>
    <span class="clock" id="runClock">${fmtClock(Date.now() - r.start)}</span></a>`;
}

/* ---------- Dönüşüm: yardımcılar ---------- */
const U = { area: null, season: null, mix: 0, showAll: false, idle: { step: 0, feel: "", start: 0, answer: null }, futureEdit: false };
const AREA_ICON = { body: "💪", style: "👔", mind: "🧠", work: "🚀", social: "👥" };
const habitRows = (d) => activeHabits().filter((h) => scheduled(h, d)).map((h) => ({ done: isDone(st(h.id, d)) }));
const scoreOf = (d) => T.dayScore(d, habitRows(d), S.standards, S.sidx);
const fmtKg = (x) => x.toFixed(1).replace(".", ",");
const pairs = (rows) => rows.map(([a, b]) => `<div><strong style="font-size:14px">${esc(a)}</strong><p class="muted">${esc(b)}</p></div>`).join("");
const details = (title, body) => `<details class="glass card"><summary style="cursor:pointer;font-weight:600">${esc(title)}</summary><div class="stack" style="margin-top:12px">${body}</div></details>`;
const bullets = (list) => list.map((x) => `<p>• ${esc(x)}</p>`).join("");

function identityScore(today, win = 30) {
  const v = [];
  for (let i = 1; i <= win; i++) { const p = scoreOf(addDays(today, -i)).pct; if (p != null) v.push(p); }
  return v.length ? v.reduce((a, b) => a + b, 0) / v.length : null;
}
function strongStreak(today) {
  let n = (scoreOf(today).pct || 0) >= 0.8 ? 1 : 0;
  for (let i = 1; i <= 365; i++) { const p = scoreOf(addDays(today, -i)).pct; if (p == null) continue; if (p >= 0.8) n++; else break; }
  return n;
}

/* ---------- 2.x hesap girdileri (Android rememberLifeInputs ile aynı) ---------- */
const STEP_KEY = "gelisio_step_goal";
const stepGoal = () => { try { return Number(localStorage.getItem(STEP_KEY)) || 6000; } catch { return 6000; } };
function allLangs() {
  const custom = Object.entries(S.profile.langs || {}).filter(([, c]) => c && c.custom).sort((a, b) => a[0].localeCompare(b[0]));
  return T.LANGS.map((l) => ({ key: l.key, label: l.label, flag: l.flag, tip: l.tip })).concat(custom.map(([k, c]) => ({ key: k, label: c.label || k, flag: c.flag || "🌐", tip: T.CUSTOM_TIP })));
}
let inputsCache = null;
function lifeInputs() {
  const st = S.settings || {};
  const deps = [S.life, S.lifeMonths, S.lifeGoals, st, S.bodyDays, S.sessions, S.projects, S.days, S.habits, S.logs, S.standards, S.sidx, S.langLogs, S.words, S.profile, S.weeks, S.weights];
  if (inputsCache && inputsCache.deps.every((d, k) => d === deps[k]) && inputsCache.day === todayKey()) return inputsCache.i;
  const pctMemo = new Map();
  const i = {
    life: S.life, months: S.lifeMonths, goals: S.lifeGoals, targets: LifeSettings.targets(st), off: LifeSettings.off(st),
    bodyDays: S.bodyDays, sessions: S.sessions.map((x) => ({ ...x, date: sessDate(x) })), projects: S.projects, days: S.days,
    dayPct: (d) => { if (!pctMemo.has(d)) pctMemo.set(d, scoreOf(d).pct ?? null); return pctMemo.get(d); },
    langLogs: S.langLogs, words: S.words, langs: allLangs(), langCfg: (k) => T.langCfg(S.profile, k), stepGoal: stepGoal(),
    weeks: S.weeks, weights: S.weights, startKg: S.profile.startKg || 0, targetKg: S.profile.targetKg || 0,
    kpiTargets: KP.Kpi.targets(st), split: KP.Kpi.split(st), focus: KP.Kpi.focus(st), valueAdd: KP.valueAddOf(st),
  };
  inputsCache = { deps, day: todayKey(), i };
  return i;
}
window.__lifeInputs = lifeInputs;

function scheduleText(s) {
  const days = s.days.length === 7 ? "" : [...s.days].sort().map((d) => DAYS[d - 1]).join(" ");
  const freq = s.everyDays > 1 ? `Her ${s.everyDays} günde bir` : days || "Her gün";
  return [freq, s.everyDays > 1 ? days : "", s.time].filter(Boolean).join(" · ");
}

function stdChain(s, today, n = 14) {
  let html = "";
  for (let i = n - 1; i >= 0; i--) {
    const d = addDays(today, -i);
    const k = T.kept(S.sidx, s.id, d);
    const c = d < s.createdAt ? "off" : k === true ? "full" : k === false ? "miss2" : !T.isDue(s, S.sidx, d) ? "off" : d === today ? "open" : "miss";
    html += `<span class="c ${c}"></span>`;
  }
  return `<div class="chain">${html}</div>`;
}

function stdRow(s, d, chain = false) {
  const due = T.isDue(s, S.sidx, d);
  const k = T.kept(S.sidx, s.id, d);
  const late = T.overdueDays(s, S.sidx, d);
  const nd = !due && k === undefined && s.everyDays > 1 ? T.nextDue(s, S.sidx, d) : null;
  const sub = nd ? `Sıradaki: ${fmtShort(nd)}` : late > 0 ? `${late} gün gecikti · ${scheduleText(s)}` : scheduleText(s);
  return `<div class="glass item" style="display:grid;gap:10px;${!due && k === undefined ? "opacity:.6" : ""}">
    <div class="hr">
      <a class="grow" href="#/std/${s.id}"><h2 style="margin:0;font-size:15px">${s.kind === "dont" ? `<span class="tag crit" style="margin-right:6px">YAPMAZ</span>` : ""}${esc(s.title)}</h2>
        <span class="muted" style="${late > 0 && k === undefined ? "color:var(--warning)" : ""}">${esc(sub)}</span></a>
      ${due || k !== undefined ? `<div class="seg-group">
        <button class="seg ${k === true ? "on" : ""}" data-s="full" data-a="std" data-id="${s.id}" data-v="1" data-d="${d}">${s.kind === "dont" ? "Tuttum" : "Yaptım"}</button>
        <button class="seg ${k === false ? "on" : ""}" data-s="skip" data-a="std" data-id="${s.id}" data-v="0" data-d="${d}">${s.kind === "dont" ? "Bozdum" : "Yapamadım"}</button>
      </div>` : ""}
    </div>
    ${chain ? stdChain(s, d) : ""}
  </div>`;
}

/** Bugünün izlenen öğeleri (bildirimler ve skor için). */
function todayItems(d) {
  const out = [];
  activeHabits().filter((h) => scheduled(h, d)).forEach((h) => {
    const s = st(h.id, d);
    out.push({ key: "h:" + h.id, kind: "h", name: h.name, t: h.cue.type === "time" ? h.cue.time : "", sub: h.fullVersion, min: h.twoMinVersion, dont: false, done: isDone(s), handled: s != null });
  });
  S.standards.filter((s) => T.isDue(s, S.sidx, d)).forEach((s) => {
    const k = T.kept(S.sidx, s.id, d);
    out.push({ key: "s:" + s.id, kind: "s", name: s.title, t: s.time, sub: s.why, min: "", dont: s.kind === "dont", done: k === true, handled: k !== undefined });
  });
  return out;
}

/* Tohum paketleri: sabit kimlikli belgeler; sadece sunucudan gelen veriyle ve olmayanlar yazılır. */
let seeding = false;
async function maybeSeed() {
  const p = S.profile;
  if (seeding || !S.user || !p.fromServer || !S.stdFromServer || !p.onboarded) return;
  const missing = ["kilo", "stil", "hareket", "dil"].filter((x) => !p.seeded.includes(x));
  if (!missing.length) return;
  seeding = true;
  const today = todayKey();
  const list = [...(missing.includes("kilo") ? seedBody(p) : []), ...(missing.includes("stil") ? seedStyle() : []), ...(missing.includes("hareket") ? seedMoves() : []), ...(missing.includes("dil") ? seedLangs(p) : [])];
  for (const s of list) {
    if (S.standards.some((x) => x.id === s.id)) continue;
    const { id, ...rest } = s;
    await setDoc(doc(colRef("standards"), id), { ...rest, archived: false, createdAt: today });
  }
  await setDoc(userRef(), { seeded: [...p.seeded, ...missing], body: { start: p.bodyStart || today } }, { merge: true });
  seeding = false;
}

/* ---------- Dönüşüm sekmesi ---------- */
function viewTransform(embedded = false) {
  const t = todayKey();
  const p = S.profile;
  const sc = scoreOf(t);
  const id30 = identityScore(t);
  const streak = strongStreak(t);
  const act = S.standards.filter((s) => !s.archived);
  const shown = act.filter((s) => !U.area || s.area === U.area);
  const last = S.weights[S.weights.length - 1];
  const season = T.seasonOf(t);
  const list = StyleGuide[season];
  const oi = S.outfits[t]?.idx ?? T.suggestOutfit(season, list.length, S.outfits, t);
  return `
  <header class="head"><div><p class="eyebrow">Olmak istediğin kişi</p><h1>${embedded ? "Ben" : "Dönüşüm"}</h1></div><a class="primary" href="#/std/new">Ekle</a></header>
  <div class="glass card strong">
    ${U.futureEdit ? `<form class="stack" data-f="future">
        <label class="field">Olmak istediğim kişi (tek cümle)<input name="futureSelf" maxlength="160" value="${esc(p.futureSelf)}" placeholder="68 kiloda, stilini bilen, sözünü tutan biri"></label>
        <label class="field">Neden<textarea name="futureWhy" maxlength="300">${esc(p.futureWhy)}</textarea></label>
        <div class="row2"><button class="primary" type="submit">Kaydet</button><button class="ghost" type="button" data-a="futureEdit">Vazgeç</button></div>
      </form>` : `<div data-a="futureEdit" style="cursor:pointer"><p class="eyebrow" style="color:var(--lavender)">Olmak istediğim kişi</p>
      <h2 style="font-size:24px;margin-top:6px;${p.futureSelf ? "" : "color:var(--text3)"}">${esc(p.futureSelf || "Kim olmak istiyorsun? Tıkla ve tek cümleyle yaz.")}</h2>
      ${p.futureWhy ? `<p class="muted">${esc(p.futureWhy)}</p>` : ""}</div>`}
    <div class="stats">
      <div class="stat"><span class="faint">Bugün</span><span class="big">${sc.pct == null ? "—" : Math.round(sc.pct * 100) + "%"}</span><span class="faint">${sc.done}/${sc.due} iş</span></div>
      <div class="stat"><span class="faint">30 gün</span><span class="big">${id30 == null ? "—" : Math.round(id30 * 100) + "%"}</span></div>
      <div class="stat"><span class="faint">%80+ seri</span><span class="big" style="${streak ? "color:var(--mint)" : ""}">${streak}</span></div>
    </div>
  </div>

  <section class="section"><div class="tiles">
    <a class="glass tile" href="#/report"><span class="ico">📊</span><strong>Haftalık rapor</strong><span class="faint">Skor, kaçırılanlar, öneri</span></a>
    <a class="glass tile" href="#/badges"><span class="ico">🏅</span><strong>Rozetler</strong><span class="faint">30 · 60 · 90 gün</span></a></div>
    <a class="glass item" href="#/me"><span style="font-size:20px">🔔</span><div class="grow"><strong>Bildirim yoğunluğu</strong>
      <p class="faint">${T.level(p.nagLevel).label}${typeof Notification !== "undefined" && Notification.permission === "granted" ? " · tarayıcı bildirimi açık" : " · tarayıcı bildirimi kapalı"}</p></div><span class="faint">›</span></a>
  </section>

  <section class="section"><h3>O ne yapar, ne yapmaz</h3>
    <div class="checks">
      <button class="tag ${!U.area ? "mint" : ""}" data-a="area" data-k="">Tümü · ${act.length}</button>
      ${T.AREAS.map(([k, l]) => `<button class="tag ${U.area === k ? "mint" : ""}" data-a="area" data-k="${k}">${AREA_ICON[k]} ${l} · ${act.filter((s) => s.area === k).length}</button>`).join("")}
    </div>
    ${shown.length ? shown.map((s) => stdRow(s, t, true)).join("") : `<div class="glass empty"><p class="muted">Bu alanda standart yok. Standart, olmak istediğin kişinin her gün yaptığı ya da asla yapmadığı şeydir.</p></div>`}
  </section>

  <section class="section"><h3>Hızlı ekle</h3>
    <div class="checks">${suggestions.filter(([title]) => !S.standards.some((s) => s.title === title)).map(([title, a, k], i) =>
      `<button class="tag" data-a="sugg" data-i="${i}">+ ${esc(title)}</button>`).join("")}</div>
  </section>`;
}

function viewStdForm(id, areaKey) {
  const s = id ? S.standards.find((x) => x.id === id) : null;
  if (id && !s) return notFound("Standart bulunamadı");
  const c = s || { title: "", why: "", area: areaKey || "mind", kind: "do", days: [1, 2, 3, 4, 5, 6, 7], everyDays: 0, time: "" };
  const mode = c.everyDays > 1 ? "every" : c.days.length === 7 ? "daily" : "days";
  const t = todayKey();
  let stats = "";
  if (s) {
    let due = 0, kp = 0;
    for (let i = 1; i <= 30; i++) { const d = addDays(t, -i); if (T.isDue(s, S.sidx, d)) due++; if (T.kept(S.sidx, s.id, d) === true) kp++; }
    stats = `<section class="section"><h3>Son 30 gün</h3><div class="glass card">
      <div class="stats" style="grid-template-columns:1fr 1fr"><div class="stat"><span class="faint">Tutma oranı</span><span class="big" style="color:var(--mint)">${due ? Math.round(kp * 100 / due) + "%" : "—"}</span></div>
      <div class="stat"><span class="faint">Gün</span><span class="big">${kp}/${due}</span></div></div>${stdChain(s, t, 28)}
      ${s.source ? `<span class="tag lav">Kaynak: ${s.source === "kilo" ? "Kilo planı" : "Kombin ve bakım rehberi"}</span>` : ""}</div></section>`;
  }
  return `
  <a class="back" href="${s ? "#/transform" : "#/transform"}">‹ Dönüşüm</a>
  <h1 style="font-size:26px;margin-bottom:14px">${s ? "Standart" : "Yeni standart"}</h1>
  <form class="glass card" data-f="std">
    <input type="hidden" name="id" value="${s?.id || ""}">
    <div class="checks">
      <label><input type="radio" name="kind" value="do" ${c.kind !== "dont" ? "checked" : ""}>Yapar</label>
      <label><input type="radio" name="kind" value="dont" ${c.kind === "dont" ? "checked" : ""}>Yapmaz</label>
    </div>
    <label class="field">O kişi…<input name="title" required maxlength="160" value="${esc(c.title)}" placeholder="Her sabah 20 sayfa okur"></label>
    <label class="field">Neden / nasıl (bildirimde görünür)<textarea name="why" maxlength="300">${esc(c.why)}</textarea></label>
    <div class="field">Alan<div class="checks">${T.AREAS.map(([k, l]) => `<label><input type="radio" name="area" value="${k}" ${c.area === k ? "checked" : ""}>${AREA_ICON[k]} ${l}</label>`).join("")}</div></div>
    <div class="field">Sıklık<div class="checks">
      <label><input type="radio" name="mode" value="daily" ${mode === "daily" ? "checked" : ""}>Her gün</label>
      <label><input type="radio" name="mode" value="days" ${mode === "days" ? "checked" : ""}>Belirli günler</label>
      <label><input type="radio" name="mode" value="every" ${mode === "every" ? "checked" : ""}>Her N günde bir</label></div></div>
    <div class="field">Günler (belirli günler / izinli günler)<div class="checks">${DAYS.map((d, i) => `<label><input type="checkbox" name="days" value="${i + 1}" ${c.days.includes(i + 1) ? "checked" : ""}>${d}</label>`).join("")}</div></div>
    <div class="row2">
      <label class="field">Kaç günde bir (N)<input type="number" name="every" min="2" max="60" value="${Math.max(2, c.everyDays || 2)}"></label>
      <label class="field">Hatırlatma saati (boş = sadece tarama)<input type="time" name="time" value="${esc(c.time)}"></label>
    </div>
    <button class="primary block" type="submit">Kaydet</button>
  </form>
  ${stats}
  ${s ? `<div class="row2" style="margin-top:14px"><button class="ghost" data-a="archStd" data-id="${s.id}">${s.archived ? "Arşivden çıkar" : "Arşivle"}</button>
    <button class="danger" data-a="delStd" data-id="${s.id}">Sil</button></div>` : ""}`;
}

/* ---------- Beden ---------- */
function weightChart(vals, target) {
  if (vals.length < 2) return "";
  const lo = Math.min(...vals, target) - 0.5, hi = Math.max(...vals, target) + 0.5;
  const W = 600, H = 150, y = (v) => (H * (1 - (v - lo) / (hi - lo))).toFixed(1);
  const step = W / (vals.length - 1);
  const pts = vals.map((v, i) => `${(i * step).toFixed(1)},${y(v)}`).join(" ");
  return `<svg viewBox="0 0 ${W} ${H}" style="width:100%;height:150px" preserveAspectRatio="none" role="img" aria-label="Haftalık ortalama kilo">
    <line x1="0" x2="${W}" y1="${y(target)}" y2="${y(target)}" stroke="var(--lavender)" stroke-width="2" stroke-dasharray="10 8"/>
    <polyline points="${pts}" fill="none" stroke="var(--mint)" stroke-width="3" stroke-linejoin="round" stroke-linecap="round" vector-effect="non-scaling-stroke"/>
  </svg><div class="hr"><span class="faint">en eski</span><span class="faint" style="color:var(--lavender)">hedef ${fmtKg(target)}</span><span class="faint">bu hafta</span></div>`;
}

function viewBody() {
  const t = todayKey();
  const p = S.profile;
  const last = S.weights[S.weights.length - 1];
  const cur = last ? last.kg : p.startKg;
  const total = Math.max(0.1, p.startKg - p.targetKg);
  const weekly = T.weeklyAverages(S.weights);
  const rate = weekly.length >= 2 ? weekly[weekly.length - 2][1] - weekly[weekly.length - 1][1] : null;
  const ph = BodyGuide.phases[T.phaseIndex(p.bodyStart, t)];
  const bd = S.bodyDays[t] || { idle: [], snackKcal: 0, offPlan: 0, treat: false };
  const ws = T.weekStart(t);
  const week = Array.from({ length: 7 }, (_, i) => addDays(ws, i)).filter((d) => d <= t);
  const offWeek = Array.from({ length: 7 }, (_, i) => S.bodyDays[addDays(ws, i)]?.offPlan || 0).reduce((a, b) => a + b, 0);
  const idleWeek = Array.from({ length: 7 }, (_, i) => S.bodyDays[addDays(ws, i)]?.idle.length || 0).reduce((a, b) => a + b, 0);
  const treatUsed = Array.from({ length: 7 }, (_, i) => S.bodyDays[addDays(ws, i)]?.treat).some(Boolean);
  const bmi = cur / ((p.heightCm / 100) ** 2);
  const eta = rate && rate > 0.05 ? Math.round((cur - p.targetKg) / rate) : null;
  return `
  <a class="back" href="#/transform">‹ Dönüşüm</a>
  <header class="head"><div><p class="eyebrow">Kilo planı · ${fmtKg(p.startKg)} → ${fmtKg(p.targetKg)} kg</p><h1>Beden</h1></div><a class="primary" href="#/idle">Boşta kaldım</a></header>
  <div class="glass card strong">
    <div class="stats">
      <div class="stat"><span class="faint">Şimdi</span><span class="big">${fmtKg(cur)}</span><span class="faint">kg</span></div>
      <div class="stat"><span class="faint">Kalan</span><span class="big">${fmtKg(Math.max(0, cur - p.targetKg))}</span><span class="faint">kg</span></div>
      <div class="stat"><span class="faint">BMI</span><span class="big">${bmi.toFixed(1).replace(".", ",")}</span></div>
    </div>
    ${bar((p.startKg - cur) / total)}
    <span class="muted">${rate == null ? "Hız için en az 2 haftalık tartı gerekir." : `Son hafta ${rate >= 0 ? "−" : "+"}${fmtKg(Math.abs(rate))} kg${eta ? ` · bu hızla ~${eta} hafta` : ""}`}</span>
    <form class="hr" data-f="weight" style="gap:8px">
      <input name="kg" inputmode="decimal" placeholder="Bugünün tartısı (kg)" required style="flex:1">
      <select name="note" style="width:auto"><option value="">Koşul</option><option>Seans sonrası</option><option>Sabah aç</option></select>
      <button class="ghost" type="submit">Kaydet</button>
    </form>
  </div>
  ${T.planAlerts(S.weights).map((a) => `<div class="glass card nudge" style="margin-top:12px"><p>⚠️ ${esc(a)}</p></div>`).join("")}
  ${weekly.length >= 2 ? `<section class="section"><h3>Haftalık ortalama</h3><div class="glass card">${weightChart(weekly.slice(-12).map((w) => w[1]), p.targetKg)}</div></section>` : ""}

  <section class="section"><h3>Faz</h3><div class="glass card">
    <div class="hr"><div><h2 style="margin:0">${ph[0]}</h2><span class="muted">${ph[1]}${p.bodyStart ? ` · ${Math.floor(diffDays(p.bodyStart, t) / 7) + 1}. hafta` : ""}</span></div></div>
    <p>${esc(ph[2])}</p></div></section>

  <section class="section"><h3>Bu hafta · davranış, kilo değil</h3><div class="glass card">
    ${BodyGuide.weekly.map(([m, label, def]) => {
      const s = S.standards.find((x) => x.metric === m && !x.archived);
      const kp = s ? week.filter((d) => T.kept(S.sidx, s.id, d) === true).length : 0;
      const target = m === "strength" && s ? Math.min(3, Array.from({ length: 7 }, (_, i) => dow(addDays(ws, i))).filter((d) => s.days.includes(d)).length) : def;
      return `<div class="hr"><div><strong style="font-size:14px">${esc(label)}</strong><p class="faint">${s ? `Hedef: haftada ≥${target} gün` : "Standart silinmiş"}</p></div><span class="big" style="font-size:20px;${kp >= target ? "color:var(--mint)" : ""}">${kp}/${target}</span></div>`;
    }).join("")}
    <div class="hr"><div><strong style="font-size:14px">Plan dışı öğün (hedef ≤4 / 21)</strong><p class="faint" style="${offWeek > 4 ? "color:var(--warning)" : ""}">Bu hafta ${offWeek} · bugün ${bd.offPlan}</p></div>
      <div class="seg-group"><button class="seg" data-a="offPlan" data-d="-1">−</button><button class="seg" data-a="offPlan" data-d="1">+</button></div></div>
    <p class="muted">Boşta kalma protokolü: bugün ${bd.idle.length} · bu hafta ${idleWeek} kez</p>
  </div></section>

  <section class="section"><h3>Bugünkü ara öğün bütçesi</h3><div class="glass card">
    <div class="hr"><span class="big" style="${bd.snackKcal > 200 ? "color:var(--critical)" : ""}">${bd.snackKcal}<span class="faint"> / 200 kcal</span></span><button class="linkish" data-a="snackReset">Sıfırla</button></div>
    ${bar(bd.snackKcal / 200)}
    <p class="faint">Kademe 1'den ekle (porsiyonla, paketten değil):</p>
    <div class="checks">${BodyGuide.tier1.map(([n, por, k], i) => `<button class="tag" data-a="snack" data-i="${i}">${esc(n)} · ${k}</button>`).join("")}</div>
    <label class="inline-check"><input type="checkbox" data-a="treat" ${bd.treat ? "checked" : ""}> Planlı keyif (Kademe 2) <span class="faint">${treatUsed && !bd.treat ? "· bu haftanın hakkı kullanıldı" : "· haftada 1, ≤200 kcal"}</span></label>
  </div></section>

  <section class="section"><h3>Son tartılar</h3>
    ${S.weights.length ? S.weights.slice(-8).reverse().map((w) => `<div class="glass item"><span class="grow">${fmtShort(w.date)} <span class="faint">${esc(w.note)}</span></span><strong>${fmtKg(w.kg)} kg</strong><button class="linkish" data-a="delWeight" data-d="${w.date}">Sil</button></div>`).join("")
      : `<p class="muted">Henüz tartı yok. Hep aynı koşulda tartıl; diyalizde seanslar arası sıvı tartıyı oynatır.</p>`}
  </section>

  <section class="section"><h3>Ayarlar</h3>
    <form class="glass card" data-f="bodySettings">
      <div class="row2"><label class="field">Başlangıç kg<input name="startKg" inputmode="decimal" value="${fmtKg(p.startKg)}"></label>
        <label class="field">Hedef kg<input name="targetKg" inputmode="decimal" value="${fmtKg(p.targetKg)}"></label></div>
      <div class="field">Tartı günleri<div class="checks">${DAYS.map((d, i) => `<label><input type="checkbox" name="weighDays" value="${i + 1}" ${p.weighDays.includes(i + 1) ? "checked" : ""}>${d}</label>`).join("")}</div></div>
      <div class="row2"><label class="field">Tartı saati<input type="time" name="weighTime" value="${esc(p.weighTime)}"></label>
        <label class="field">Planın başlangıcı<input type="date" name="bodyStart" value="${esc(p.bodyStart || "")}"></label></div>
      <div class="row2"><label class="field">Boşta kalma uyarısı 1<input type="time" name="idle1" value="${esc(p.idleTimes[0] || "")}"></label>
        <label class="field">Boşta kalma uyarısı 2<input type="time" name="idle2" value="${esc(p.idleTimes[1] || "")}"></label></div>
      <button class="ghost block" type="submit">Kaydet</button>
    </form>
  </section>

  <section class="section"><h3>Plan</h3>
    <div class="glass card nudge"><p class="muted">⚠️ ${esc(BodyGuide.disclaimer)}</p></div>
    ${details("Özet tablo", pairs(BodyGuide.summary) + `<p class="muted" style="color:var(--warning)">${esc(BodyGuide.movementWarning)}</p>`)}
    ${details("Günlük iskelet", BodyGuide.day.map(([a, b, c]) => `<div><strong style="font-size:14px">${esc(a)}</strong><p>${esc(b)}</p><p class="faint" style="color:var(--lavender)">${esc(c)}</p></div>`).join(""))}
    ${details("Tabak kuralı (öğle ve akşam)", pairs(BodyGuide.plate) + pairs(BodyGuide.portions))}
    ${details("Aile menüsüne göre", pairs(BodyGuide.family) + bullets(BodyGuide.adherence))}
    ${details("Kademe 0 · serbest bölge", bullets(BodyGuide.tier0.map(([n, por, note]) => `${n} — ${por}${note ? " · " + note : ""}`)) + `<p class="muted" style="color:var(--warning)">Yanına sos, zeytinyağı, ekmek eklenirse Kademe 1'e düşer.</p>`)}
    ${details("Serbest sanılanlar", pairs(BodyGuide.notFree))}
    ${details("Ortam kuralları", pairs(BodyGuide.environment))}
    ${details("Direnç programı", pairs(BodyGuide.strength) + `<p class="muted">${esc(BodyGuide.strengthNote)}</p>`)}
    ${details("Takip ve ayar", pairs(BodyGuide.tracking))}
    ${details("Tiroid", bullets(BodyGuide.thyroid))}
    ${details("Doktora ne zaman gidilir", pairs(BodyGuide.doctor))}
  </section>`;
}

function viewIdle() {
  const t = todayKey();
  const bd = S.bodyDays[t] || { idle: [], snackKcal: 0, offPlan: 0, treat: false };
  const I = U.idle;
  const left = 200 - bd.snackKcal;
  const rem = Math.max(0, 600000 - (Date.now() - I.start));
  const tier0 = `<h3>Kademe 0 · serbest</h3><div class="checks">${BodyGuide.tier0.map(([n], i) => `<button class="tag" data-a="idleDone" data-choice="${esc(n)}" data-kcal="0">${esc(n)}</button>`).join("")}</div>`;
  let body = "";
  if (I.step === 0) {
    body = `<h3>1 · Anı etiketle</h3><div class="checks">${["Can sıkıntısı", "Stres", "Gerçek açlık", "Yorgunluk", "Ekran / ortam", "Seans sonrası"].map((f) =>
      `<button class="tag ${I.feel === f ? "mint" : ""}" data-a="idleFeel" data-f="${esc(f)}">${esc(f)}</button>`).join("")}</div>
      <button class="primary block" data-a="idleNext" ${I.feel ? "" : "disabled"}>Devam</button>`;
  } else if (I.step === 1) {
    body = `<h3>2 · 300–400 ml su iç ve kalk</h3><div class="glass card strong" style="text-align:center">
      <p class="muted">Yürüyüş, ev işi, merdiven. Yerini değiştir.</p><span class="clock" id="idleClock" style="font-size:56px">${fmtClock(rem)}</span></div>
      <div class="row2"><button class="ghost" data-a="idleDone" data-choice="geçti" data-kcal="0">Geçti, istemiyorum</button>
      <button class="primary" data-a="idleStep2" id="idleNext2" ${rem > 0 ? "disabled" : ""}>Hâlâ istiyorum</button></div>
      <p class="faint">10 dakika dolmadan 3. adıma geçilmez.</p>`;
  } else {
    body = `<h3>3 · Yumurta veya yoğurt yemeye razı mısın?</h3>
      <div class="row2"><button class="${I.answer === true ? "primary" : "ghost"}" data-a="idleAns" data-v="1">Evet · gerçek açlık</button>
      <button class="${I.answer === false ? "primary" : "ghost"}" data-a="idleAns" data-v="0">Hayır · canım çekti</button></div>
      ${I.answer === true ? (left <= 0 ? `<div class="glass card nudge"><p>Bugünün 200 kcal bütçesi bitti. Sadece Kademe 0. Yarın yenilenir.</p></div>`
        : `<p class="faint">Kademe 1 · porsiyonla, paketten değil. Kalan: ${left} kcal</p>${BodyGuide.tier1.map(([n, por, k, note]) =>
          `<button class="glass item" style="width:100%;text-align:left" data-a="idleDone" data-choice="${esc(n)}" data-kcal="${k}"><span class="grow"><strong>${esc(n)} · ${esc(por)}</strong><br><span class="faint">${esc(note)}</span></span><strong style="color:${k > left ? "var(--warning)" : "var(--mint)"}">${k}</strong></button>`).join("")}`) + tier0
        : I.answer === false ? `<button class="ghost block" data-a="idleDone" data-choice="çay + diş" data-kcal="0">Çay + diş fırçala</button>` + tier0 : ""}`;
  }
  return `<a class="back" href="#/body">‹ Beden</a>
  <header class="head"><div><p class="eyebrow">Bugün ${bd.idle.length + 1}. kez · bütçe ${Math.max(0, left)} kcal</p><h1>Boşta kaldım</h1></div></header>
  <div class="glass card"><p>Boşta kalma bir bağlam ipucu. Çözüm irade değil, önceden hazırlanmış alternatif.</p></div>
  <section class="section">${body}</section>`;
}

/* ---------- Stil ---------- */
function viewStyle() {
  const t = todayKey();
  const season = U.season || T.seasonOf(t);
  const list = StyleGuide[season];
  const wornToday = S.outfits[t]?.season === season ? S.outfits[t] : null;
  const idx = wornToday ? wornToday.idx : T.suggestOutfit(season, list.length, S.outfits, t);
  const o = list[idx];
  const m = StyleGuide.mix[U.mix];
  const care = S.standards.filter((s) => s.area === "style" && !s.archived && s.metric !== "outfit")
    .sort((a, b) => (T.isDue(a, S.sidx, t) ? 0 : 1) - (T.isDue(b, S.sidx, t) ? 0 : 1));
  let strip = "";
  for (let i = 13; i >= 0; i--) {
    const w = S.outfits[addDays(t, -i)];
    strip += `<span style="flex:1;height:30px;border-radius:6px;display:grid;place-items:center;font-size:12px;background:${!w ? "rgba(255,255,255,.05)" : w.season === "winter" ? "rgba(139,124,255,.35)" : "rgba(124,245,210,.35)"}">${w ? w.idx + 1 : ""}</span>`;
  }
  return `<header class="head"><div><p class="eyebrow">${esc(StyleGuide.palette)}</p><h1>Stil</h1></div></header>
  ${avatarBlock()}
  <div class="glass card"><strong>${esc(StyleGuide.goal)}</strong><p class="muted">${esc(StyleGuide.rotationRule)}</p></div>
  <div class="seg-tabs" style="margin:14px 0"><a href="#/style" data-a="season" data-k="winter" class="${season === "winter" ? "on" : ""}">Kış</a><a href="#/style" data-a="season" data-k="summer" class="${season === "summer" ? "on" : ""}">Yaz</a></div>
  <div class="glass card strong">
    <div class="hr"><p class="eyebrow" style="color:${wornToday ? "var(--mint)" : "var(--lavender)"}">${wornToday ? "Bugün giydin" : "Bugünün kombini"}</p><span class="tag lav">#${idx + 1} / ${list.length}</span></div>
    ${[["Üst", o.top], ["Alt", o.bottom], ["Ayakkabı", o.shoes]].map(([l, v]) => `<div class="hr" style="justify-content:flex-start"><span class="faint" style="width:80px;color:var(--lavender)">${l.toLocaleUpperCase("tr")}</span><strong>${esc(v)}</strong></div>`).join("")}
    ${o.place ? `<p class="faint">Ortam: ${esc(o.place)}</p>` : ""}
    <div class="row2">${wornToday ? `<button class="ghost" data-a="unwear">Geri al</button>` : `<button class="primary" data-a="wear" data-i="${idx}">Bunu giydim</button>`}
      <button class="ghost" data-a="showAll">${U.showAll ? "Kapat" : "Başka seç"}</button></div>
  </div>
  ${U.showAll ? `<div class="stack" style="margin-top:12px">${list.map((x, i) => {
    const prev = T.wornWithin14(season, i, S.outfits, t);
    return `<button class="glass item" style="width:100%;text-align:left" data-a="wear" data-i="${i}"><strong style="color:var(--lavender)">#${i + 1}</strong>
      <span class="grow"><strong>${esc(x.top)} + ${esc(x.bottom)}</strong><br><span class="faint">${esc([x.shoes, x.place].filter(Boolean).join(" · "))}</span></span>${prev ? `<span class="tag warn">${fmtShort(prev)}</span>` : ""}</button>`;
  }).join("")}</div>` : ""}

  ${ideasBlock(season)}
  <section class="section"><h3>Son 14 gün</h3><div class="glass card"><div style="display:flex;gap:4px">${strip}</div>
    <p class="faint">Kutudaki sayı giyilen kombin. Aynı sayı 14 gün içinde iki kez görünmemeli.</p></div></section>

  <section class="section"><h3>Karışım kontrolü</h3><div class="glass card">
    <select data-a="mixSel">${StyleGuide.mix.map((x, i) => `<option value="${i}" ${U.mix === i ? "selected" : ""}>${esc(x[0])}</option>`).join("")}</select>
    ${StyleGuide.bottoms.map((b, i) => `<div class="hr"><span>${m[1][i] ? "✅" : "⛔"} ${esc(b)}</span><span class="tag ${m[1][i] ? "mint" : "crit"}">${m[1][i] ? "uyar" : "giyme"}</span></div>`).join("")}
    <p>Ayakkabı: ${esc(m[2])}</p>${m[3] ? `<p class="muted" style="color:var(--warning)">${esc(m[3])}</p>` : ""}
    <p class="faint">${esc(StyleGuide.mixRule)}</p>
  </div></section>

  <section class="section"><h3>Bakım rutini</h3>${care.length ? care.map((s) => stdRow(s, t)).join("") : `<p class="muted">Bakım standartları silinmiş.</p>`}</section>

  <section class="section">
    ${details("Giyim kuralları", pairs(StyleGuide.rules))}
    ${details("Stil dışı parçaları kullanma", `<p>${esc(StyleGuide.offStyleMethod)}</p>` + StyleGuide.offStyle.map(([a, b, c, d]) => `<div><strong style="font-size:14px">${esc(a)} ${esc(b)}</strong><p class="muted">${esc(c)} · ${esc(d)}</p></div>`).join(""))}
  </section>

  <section class="section"><h3>Alışveriş listesi</h3><div class="glass card">
    ${StyleGuide.shopping.map(([id, n, pr]) => `<label class="inline-check"><input type="checkbox" data-a="shop" data-id="${id}" ${S.profile.shopDone.includes(id) ? "checked" : ""}>
      <span class="grow" style="${S.profile.shopDone.includes(id) ? "color:var(--text3);text-decoration:line-through" : ""}">${esc(n)}</span><span class="tag ${pr === "Yüksek" ? "crit" : pr === "Orta" ? "warn" : ""}">${pr}</span></label>`).join("")}
  </div></section>

  <section class="section"><h3>Sağlık notları</h3><div class="glass card"><p class="muted">⚠️ Tıraş ve kontur görevleri yalnızca Pzt, Çar, Cum listeye düşer.</p>${pairs(StyleGuide.health)}</div></section>`;
}

/* ---------- Tarayıcı bildirimleri (sayfa ya da kurulu uygulama açıkken) ---------- */
const FIRED = "gelisio_fired";
function firedSet(t) {
  try { const x = JSON.parse(localStorage.getItem(FIRED) || "{}"); return x.date === t ? x : { date: t, keys: [] }; } catch { return { date: t, keys: [] }; }
}
function saveFired(f) { try { localStorage.setItem(FIRED, JSON.stringify(f)); } catch { /* özel pencere */ } }
const mins = (hm) => { const [h, m] = (hm || "").split(":").map(Number); return Number.isFinite(h) ? h * 60 + (m || 0) : null; };
function inQuiet(nowMin) {
  const s = mins(S.profile.quietStart || "23:30"), e = mins(S.profile.quietEnd || "07:00");
  if (s == null || e == null) return false;
  return s > e ? nowMin >= s || nowMin < e : nowMin >= s && nowMin < e;
}
async function showNote(title, body, tag, sticky) {
  const opts = { body, tag, icon: "icon.png", badge: "icon.png", requireInteraction: !!sticky, renotify: true, data: { url: "#/today" } };
  try {
    const reg = await navigator.serviceWorker?.ready;
    if (reg) return reg.showNotification(title, opts);
  } catch { /* yedek */ }
  try { new Notification(title, opts); } catch { /* desteklenmiyor */ }
}

function notifyTick() {
  if (!S.user || !S.loaded || typeof Notification === "undefined" || Notification.permission !== "granted") return;
  const now = new Date();
  const nowMin = now.getHours() * 60 + now.getMinutes();
  if (inQuiet(nowMin)) return;
  const t = todayKey();
  const p = S.profile;
  const lv = T.level(p.nagLevel);
  const f = firedSet(t);
  const fire = (k, title, body, sticky) => { if (f.keys.includes(k)) return; f.keys.push(k); saveFired(f); showNote(title, body, k.split("|")[0], sticky); };
  const near = (m) => m != null && nowMin >= m && nowMin < m + 5;
  const items = todayItems(t);
  const future = p.futureSelf || "Olmak istediğin kişi";
  items.filter((i) => !i.handled && i.t).forEach((i) => {
    const base = mins(i.t);
    for (let k = 0; k <= lv.repeats; k++) {
      const m = base + k * (lv.interval || 0);
      if (m > 23 * 60 + 50) break;
      if (near(m)) {
        const [title, body] = k === 0 ? [i.dont ? `Kontrol: ${i.name}` : i.name, i.dont ? "Bugün tuttun mu? Dürüst işaretle." : (i.sub || "Saati geldi.")]
          : k === 1 ? [`Hâlâ bekliyor: ${i.name}`, `${future} bunu şimdiye yapmıştı.`]
          : k === 2 ? [`${i.name} · ${nowMin - base} dk gecikme`, i.min ? `Sadece şunu yap: ${i.min}` : "Sadece başla. 2 dakika."]
          : k < lv.repeats ? [`Erteleme bitti: ${i.name}`, `${future} bunu atlamaz. Kalk, şimdi yap, işaretle.`]
          : [`Son uyarı: ${i.name}`, "Bugün yapmayacaksan 'Yapamadım' de. Susmak yok."];
        fire(`${i.key}|${k}`, title, body, p.nagLevel === "brutal");
        break;
      }
      if (!lv.interval) break;
    }
  });
  const open = items.filter((i) => !i.handled);
  lv.sweeps.forEach((s) => {
    if (!near(mins(s)) || !open.length) return;
    const late = nowMin >= 21 * 60;
    fire(`sweep|${s}`, late ? `Gün bitmeden ${open.length} iş kaldı` : `${open.length} iş bekliyor`,
      (late ? `${future} bugünü böyle kapatmaz.\n` : "") + open.slice(0, 5).map((i) => `• ${[i.t, i.name].filter(Boolean).join(" ")}`).join("\n"), false);
  });
  if (near(mins(p.wakeTime))) {
    const season = T.seasonOf(t), list = StyleGuide[season];
    const oi = S.outfits[t]?.idx ?? T.suggestOutfit(season, list.length, S.outfits, t);
    const dial = (p.dialysisDays || []).includes(dow(t));
    fire("brief|b", `Günaydın · bugün ${items.length} iş`, [p.futureSelf ? `Bugün de ${p.futureSelf} ol.` : "", dial ? "Seans günü: tıraş ve kontur yok, hareketi hafif tut." : "",
      `Kombin: #${oi + 1} ${list[oi].top} + ${list[oi].bottom}`].filter(Boolean).join("\n"), false);
  }
  if (p.nagLevel === "brutal") (p.idleTimes || []).forEach((it) => {
    if (near(mins(it))) fire(`idle|${it}`, "Boşta mısın?", "Önce 300–400 ml su, sonra 10 dakika kalk. Hâlâ istiyorsan: yumurta ya da yoğurt yemeye razı mıyım?", false);
  });
}
setInterval(notifyTick, 60000);
setTimeout(notifyTick, 5000);

/* ---------- Beslenme, Hareket, bölüm kutuları ---------- */
const isSession = (t) => (S.profile.dialysisDays || []).includes(dow(t));
const saltTag = (x) => `<span class="tag ${x === "yüksek" ? "crit" : x === "orta" ? "warn" : "lav"}">tuz: ${esc(x)}</span>`;

function sectionTiles(t) {
  const bd = S.bodyDays[t] || {};
  const last = S.weights[S.weights.length - 1];
  const season = T.seasonOf(t), list = StyleGuide[season];
  const oi = S.outfits[t]?.idx ?? T.suggestOutfit(season, list.length, S.outfits, t);
  const plan = S.cat ? T.dayPlan(t, S.cat, bd, isSession(t)) : {};
  const next = T.MEAL_SLOTS.find(([s]) => !(bd.eaten || []).includes(s));
  const tile = (href, ico, title, sub) => `<a class="glass tile" href="${href}"><span class="ico">${ico}</span><strong>${esc(title)}</strong><span class="faint">${esc(sub)}</span></a>`;
  return `<div class="tiles">
    ${tile("#/body", "⚖️", "Beden", (last ? fmtKg(last.kg) + " kg" : "Tartı yok") + (bd.steps ? ` · ${bd.steps.toLocaleString("tr")} adım` : ""))}
    ${tile("#/meals", "🍽️", next ? next[1] : "Öğünler tamam", next && plan[next[0]] ? plan[next[0]].name : `${(bd.eaten || []).length}/4 yendi`)}
    ${tile("#/moves", "🚶", "Hareket", (bd.moves || []).length ? `${bd.moves.length} hareket yapıldı` : isSession(t) ? "Seans günü · 5 dk" : "Hafif gün · 10 dk")}
    ${tile("#/style", "👔", `Kombin #${oi + 1}${S.outfits[t] ? " ✓" : ""}`, list[oi].top)}
  </div>`;
}

function viewMeals() {
  const t = todayKey();
  if (!S.cat) return `<a class="back" href="#/transform">‹ Dönüşüm</a><div class="glass empty"><p class="muted">Katalog yükleniyor…</p></div>`;
  const bd = S.bodyDays[t] || { eaten: [], meals: {} };
  const eaten = bd.eaten || [];
  const plan = T.dayPlan(t, S.cat, bd, isSession(t));
  const kcal = Object.values(plan).reduce((a, m) => a + m.kcal, 0);
  const prot = Object.values(plan).reduce((a, m) => a + m.protein, 0);
  const ate = T.MEAL_SLOTS.filter(([s]) => eaten.includes(s)).reduce((a, [s]) => a + (plan[s]?.protein || 0), 0);
  const hp = HP.active(S.settings, t), pt = hp ? hp.protein : T.PROTEIN_TARGET;
  return `<a class="back" href="#/bodytab">‹ Beden</a>
  <header class="head"><div><p class="eyebrow">${hp ? `Sağlık planı · ${HP.vardiyaOf(hp, t)}. vardiya · hedef ${hp.kcalMin}–${hp.kcalMax} kcal` : isSession(t) ? "Seans günü · taşınabilir seçenekler önde" : "Bugünün 4 öğünü"}</p><h1>Beslenme</h1></div></header>
  <div class="glass card strong"><div class="stats">
    <div class="stat"><span class="faint">Plan</span><span class="big">${kcal}</span><span class="faint">kcal</span></div>
    <div class="stat"><span class="faint">Protein</span><span class="big" style="${prot >= pt ? "color:var(--mint)" : ""}">${prot} g</span></div>
    <div class="stat"><span class="faint">Yendi</span><span class="big">${eaten.length}/4</span></div></div>
    <p class="faint">Yenen protein: ${ate} g / hedef ${pt} g</p></div>
  ${T.MEAL_SLOTS.map(([slot, label]) => {
    const m = plan[slot]; if (!m) return "";
    const done = eaten.includes(slot);
    return `<section class="section"><div class="glass card meal ${done ? "strong" : ""}">
      <div class="hr"><p class="eyebrow" style="color:var(--lavender)">${label}</p>${m.salt ? saltTag(m.salt) : (m.tags || []).includes("plan") ? `<span class="tag">${(m.tags.find((x) => /^v\d$/.test(x)) || "v1").slice(1)}. vardiya</span>` : ""}</div>
      <h2 style="font-size:21px">${esc(m.name)}</h2>
      <ul>${m.items.map((i) => `<li>${esc(i)}</li>`).join("")}</ul>
      <p class="faint">~${m.kcal} kcal · ${m.protein} g protein</p>
      <div class="row2"><button class="${done ? "ghost" : "primary"}" data-a="mealEat" data-slot="${slot}" data-id="${m.id}">${done ? "Yendi ✓" : "Yedim"}</button>
        <button class="ghost" data-a="mealSwap" data-slot="${slot}" data-id="${m.id}">↻ Değiştir</button></div>
      ${m.url ? `<a class="linkish" style="color:var(--mint)" href="${esc(m.url)}" target="_blank" rel="noopener">Tarifi aç · ${esc(new URL(m.url).host.replace(/^www\./, ""))} ›</a>` : ""}
      ${slot === "snack" ? "" : `<button class="linkish" style="color:var(--lavender)" data-a="recipeFor" data-q="${esc(T.recipeQueryFor(m))}" data-slot="${slot}">${U.recipeSlot === slot ? "Tarifleri kapat" : `Tarif bul · ${T.RECIPE_NAME}`}</button>
      ${U.recipeSlot === slot ? recipeList(T.recipeQueryFor(m), 4) : ""}`}
      <button class="linkish" data-a="mealPick" data-slot="${slot}">${U.mealPick === slot ? "Seçenekleri kapat" : `Tüm seçenekler (${T.mealOptions(slot, t, S.cat).length})`}</button>
      ${U.mealPick === slot ? T.mealOptions(slot, t, S.cat).map((o) => `<button class="glass item" style="width:100%;text-align:left" data-a="mealSet" data-slot="${slot}" data-id="${o.id}">
        <span class="grow"><strong style="${o.id === m.id ? "color:var(--mint)" : ""}">${esc(o.name)}</strong><br><span class="faint">${esc(o.items.join(" · "))}</span></span><span class="faint">${o.protein} g</span></button>`).join("") : ""}
    </div></section>`;
  }).join("")}
  <section class="section"><h3>Tarif ara · ${T.RECIPE_NAME}</h3><div class="glass card"><form class="stack" data-f="recipe">
    <label class="field">Yemek adı<input name="q" maxlength="60" placeholder="Örn. tavuk sote, mercimek çorbası" value="${esc(U.recipeQ || "")}" required></label>
    <div class="checks">${["tavuk sote", "fırın köfte", "mercimek çorbası"].map((x) => `<button type="button" class="ghost" data-a="recipeChip" data-q="${x}">${x}</button>`).join("")}</div>
    <button class="primary" type="submit">Ara</button></form>${U.recipeQ ? recipeList(U.recipeQ, 8) : ""}</div></section>
  <section class="section"><h3>Notlar</h3><div class="glass card"><p class="muted">⚠️ ${esc(S.cat.notes?.diet || "")}</p>
    <a class="linkish" href="#/body">Tabak kuralı ve plan → Beden</a></div>
    <p class="faint">Katalog: ${esc(S.cat.origin)} · ${esc(S.cat.updated || "")}</p></section>`;
}

/** Tarif sonuçları: ilk çizimde arar, sonuç gelince yeniden çizer. */
function recipeList(q, max) {
  U.recipes = U.recipes || {};
  const st = U.recipes[q];
  if (!st) {
    U.recipes[q] = { loading: true };
    T.recipeSearch(q).then((hits) => { U.recipes[q] = { hits }; render(); }).catch(() => { U.recipes[q] = { fail: true }; render(); });
  }
  const s = U.recipes[q];
  const body = s.loading ? `<p class="faint">“${esc(q)}” aranıyor…</p>`
    : s.fail ? `<p class="faint" style="color:var(--critical)">Sonuçlar uygulamaya çekilemedi. Aşağıdan sitede aç.</p>`
    : !s.hits.length ? `<p class="faint">“${esc(q)}” için tarif bulunamadı.</p>`
    : s.hits.slice(0, max).map((h) => `<a class="glass item" style="width:100%;text-decoration:none" href="${esc(h.link)}" target="_blank" rel="noopener"><span class="grow"><strong>${esc(h.title)}</strong>${h.info ? `<br><span class="faint">${esc(h.info)}</span>` : ""}</span><span class="faint" style="color:var(--lavender)">Aç ›</span></a>`).join("");
  return `<div class="stack" style="margin-top:8px">${body}<a class="linkish" style="color:var(--lavender)" href="${T.recipeSearchUrl(q)}" target="_blank" rel="noopener">Tüm sonuçlar · ${T.RECIPE_NAME} ›</a></div>`;
}

function viewMoves() {
  const t = todayKey();
  if (!S.cat) return `<a class="back" href="#/transform">‹ Dönüşüm</a><div class="glass empty"><p class="muted">Katalog yükleniyor…</p></div>`;
  const bd = S.bodyDays[t] || { moves: [] };
  const done = bd.moves || [];
  const r = S.cat.routines.find((x) => x.id === U.routine) || S.cat.routines.find((x) => x.id === (isSession(t) ? "r_session" : "r_light")) || S.cat.routines[0];
  const moves = r.moves.map((id) => S.cat.moves.find((m) => m.id === id)).filter(Boolean);
  const std = S.standards.find((x) => x.metric === "move" && !x.archived);
  const finished = std && T.kept(S.sidx, std.id, t) === true;
  return `<a class="back" href="#/transform">‹ Dönüşüm</a>
  <header class="head"><div><p class="eyebrow">${isSession(t) ? "Seans günü · sadece oturarak" : "Yormayan vücut ağırlığı rutini"}</p><h1>Hareket</h1></div></header>
  ${bd.steps ? `<div class="glass card"><div class="hr"><span class="big">${bd.steps.toLocaleString("tr")}</span><span class="faint">adım (telefondan)</span></div>${bar(bd.steps / (S.profile.stepGoal || 6000))}</div>` : ""}
  <div class="checks" style="margin:12px 0">${S.cat.routines.map((x) => `<button class="tag ${x.id === r.id ? "mint" : ""}" data-a="routineSel" data-id="${x.id}">${esc(x.name)}</button>`).join("")}</div>
  <div class="glass card strong"><h2>${esc(r.name)}</h2><p class="muted">${esc(r.when)}</p><p class="faint" style="color:var(--lavender)">${moves.filter((m) => done.includes(m.id)).length}/${moves.length} hareket</p>
    ${finished ? `<span class="tag mint">Bugünün rutini tamam ✓</span>` : `<button class="primary block" data-a="routineDone" data-ids="${moves.map((m) => m.id).join(",")}">Rutini bitirdim</button>`}</div>
  ${moves.map((m) => `<details class="glass card" style="margin-top:12px"><summary style="cursor:pointer;list-style:none" class="hr">
      <span class="hr" style="gap:12px"><button class="seg ${done.includes(m.id) ? "on" : ""}" data-s="full" data-a="moveToggle" data-id="${m.id}" style="min-width:40px">${done.includes(m.id) ? "✓" : "○"}</button>
      <span><strong>${esc(m.name)}</strong><br><span class="faint">${esc(m.area)} · ${esc(m.dose)}</span></span></span>
      ${m.session ? `<span class="tag lav">seans günü uygun</span>` : isSession(t) ? `<span class="tag warn">seans günü değil</span>` : ""}</summary>
      <ol style="margin:10px 0 0;padding-left:20px;line-height:1.6">${m.how.map((h) => `<li>${esc(h)}</li>`).join("")}</ol>
      <p class="faint">Kolay: ${esc(m.easier)} · Zor: ${esc(m.harder)}</p></details>`).join("")}
  <section class="section"><h3>Güvenlik</h3><div class="glass card"><p class="muted">⚠️ ${esc(S.cat.notes?.moves || "")}</p>
    <p class="faint">İlham: Mark Lauren, You Are Your Own Gym — ekipmansız vücut ağırlığı çalışması. Hareketler bu ilkeyle en hafif sürümlerinden seçildi; kitaptaki programın kendisi değil.</p></div></section>`;
}

function ideasBlock(season) {
  const ideas = (S.cat?.outfits || []).filter((x) => x.season === season);
  if (!ideas.length) return "";
  const host = (u) => { try { return new URL(u).host.replace(/^www\./, ""); } catch { return "kaynak"; } };
  return `<section class="section"><h3>Yeni öneriler · internetten</h3><p class="faint">${esc(S.cat.notes?.outfits || "")}</p>
    ${ideas.map((x) => `<div class="glass card"><h2>${esc(x.name)}</h2>
      ${[["Üst", x.top], ["Alt", x.bottom], ["Ayakkabı", x.shoes], ["Ek", x.outer]].filter(([, v]) => v).map(([l, v]) => `<div class="hr" style="justify-content:flex-start"><span class="faint" style="width:80px;color:var(--lavender)">${l.toLocaleUpperCase("tr")}</span><span>${esc(v)}</span></div>`).join("")}
      <p class="muted">${esc(x.why)}</p>
      ${x.buy.length ? `<div class="checks">${x.buy.map((b) => `<span class="tag warn">Alınacak: ${esc(b)}</span>`).join("")}</div>` : ""}
      ${x.source ? `<a class="linkish" href="${esc(x.source)}" target="_blank" rel="noopener">Kaynak: ${esc(host(x.source))}</a>` : ""}</div>`).join("")}</section>`;
}

/* ---------- Avatar, Beden sekmesi, Gelişim, Diller, Rapor, Rozetler ---------- */
const heaviness = (kg, s, t) => (s <= t ? 0 : Math.max(0, Math.min(1.2, (kg - t) / (s - t))));
function avatarBlock() {
  const t = todayKey(), p = S.profile;
  const season = T.seasonOf(t), list = StyleGuide[season];
  const oi = S.outfits[t]?.idx ?? T.suggestOutfit(season, list.length, S.outfits, t);
  const o = list[oi], kg = S.weights[S.weights.length - 1]?.kg ?? p.startKg;
  return `<div class="glass card strong"><div class="row2" style="grid-template-columns:1fr 1fr;align-items:end;text-align:center">
    <div>${T.avatarSVG(p.avatar, heaviness(kg, p.startKg, p.targetKg), o.top, o.bottom, o.shoes, 120)}<p><strong>Şimdi · ${fmtKg(kg)} kg</strong></p><p class="faint">#${oi + 1} ${S.outfits[t] ? "giydin" : "bugünün kombini"}</p></div>
    <div>${T.avatarSVG(p.avatar, 0, list[0].top, list[0].bottom, list[0].shoes, 120)}<p><strong style="color:var(--mint)">Hedef · ${Math.round(p.targetKg)} kg</strong></p><p class="faint">#1 hedef görünüm</p></div>
  </div><p class="faint">Fotoğraf saklanmaz; avatar kodla çizilir. Gövde son tartına, kıyafet günün kombinine göre değişir.</p></div>`;
}

function viewBodyTab() {
  const t = todayKey(), p = S.profile;
  const last = S.weights[S.weights.length - 1], cur = last ? last.kg : p.startKg;
  const bd = S.bodyDays[t] || {};
  const due = S.standards.filter((s) => s.area === "body" && T.isDue(s, S.sidx, t))
    .sort((a, b) => (T.kept(S.sidx, a.id, t) !== undefined) - (T.kept(S.sidx, b.id, t) !== undefined) || (a.time || "99").localeCompare(b.time || "99"));
  const tile = (href, ico, title, sub) => `<a class="glass tile" href="${href}"><span class="ico">${ico}</span><strong>${esc(title)}</strong><span class="faint">${esc(sub)}</span></a>`;
  return `<header class="head"><div><p class="eyebrow">${BodyGuide.phases[T.phaseIndex(p.bodyStart, t)][0]}</p><h1>Beden</h1></div></header>
  <a class="glass card strong" href="#/body"><div class="hr"><span class="big">${fmtKg(cur)} <span class="faint">kg</span></span>
    <span class="muted">${fmtKg(Math.max(0, cur - p.targetKg))} kg kaldı · hedef ${fmtKg(p.targetKg)}</span></div>${bar((p.startKg - cur) / Math.max(0.1, p.startKg - p.targetKg))}</a>
  <div class="glass card" style="margin-top:12px"><div class="hr"><span class="big">${(bd.steps || 0).toLocaleString("tr")}</span><span class="faint">adım (telefondan)</span></div>${bar((bd.steps || 0) / (HP.active(S.settings, t)?.steps || 6000))}</div>
  ${V2.V.healthTodayCard()}${V2.V.healthPlanCard()}
  <section class="section"><div class="tiles">
    ${tile("#/meals", "🍽️", "Beslenme", `${(bd.eaten || []).length}/4 öğün yendi`)}${tile("#/moves", "🚶", "Hareket", (bd.moves || []).length ? "rutin ✓" : "10 dk rutin")}
    ${tile("#/body", "⚖️", "Kilo planı", "Tartı, faz, rehber")}${tile("#/idle", "⚡", "Boşta kaldım", "Su + 10 dk kalk")}
    ${tile("#/style", "👔", "Stil", "Günün kombini, bakım")}${tile("#/strength", "💪", "Güç kartı", "Şınav, squat, plank")}</div></section>
  ${due.length ? `<section class="section"><h3>Beden · bugün</h3>${due.map((s) => stdRow(s, t)).join("")}</section>` : ""}`;
}

function viewGrowth() {
  const t = todayKey();
  const mind = S.standards.filter((s) => (s.area === "mind" || s.area === "social") && T.isDue(s, S.sidx, t));
  const tile = (href, ico, title, sub) => `<a class="glass tile" href="${href}"><span class="ico">${ico}</span><strong>${esc(title)}</strong><span class="faint">${esc(sub)}</span></a>`;
  return `<header class="head"><div><p class="eyebrow">Diller, alışkanlıklar, hobiler</p><h1>Gelişim</h1></div></header>
  <a class="glass card strong" href="#/langs"><div class="hr"><div><h2>Diller</h2><p class="muted">${T.allLangs(S.profile).filter((L) => T.langCfg(S.profile, L.key).active).map((L) => L.flag).join(" ")} · bugün ${T.langMinutes(S.langLogs, null, t, t)} dk · seri ${T.langStreak(S.langLogs, null, t)} gün</p></div><span class="faint">›</span></div></a>
  <section class="section"><div class="tiles">${tile("#/habits", "✅", "Alışkanlıklar", `${activeHabits().length} aktif`)}${tile("#/projects/hobby", "🎨", "Hobiler", `${S.projects.filter((x) => x.kind === "hobby" && !x.archived).length} hobi`)}
    ${tile("#/projects/project", "🚀", "Projeler", `${S.projects.filter((x) => x.kind === "project" && !x.archived).length} proje`)}${tile("#/badges", "🏅", "Rozetler", "30 · 60 · 90 gün")}</div></section>
  ${mind.length ? `<section class="section"><h3>Zihin ve sosyal · bugün</h3>${mind.map((s) => stdRow(s, t)).join("")}</section>` : ""}`;
}

function viewLangs() {
  const t = todayKey(), p = S.profile, logs = S.langLogs;
  const session = isSession(t), enCourse = T.langCfg(p, "en").courseDays.includes(dow(t));
  return `<a class="back" href="#/growth">‹ Gelişim</a>
  <header class="head"><div><p class="eyebrow">${T.langMinutes(logs, null, T.weekStart(t), t)} dk bu hafta · seri ${T.langStreak(logs, null, t)} gün</p><h1>Diller</h1></div></header>
  ${V2.V.studyPlanCard() || `<a class="ghost block" href="#/plan">Dil planı · 13 hafta (Rusça + İngilizce)</a>`}
  ${session ? `<div class="glass card strong"><h2>Seans günü: 3 saat dil</h2><p class="muted">90 dk Rusça + 90 dk İngilizce. Seans bitince ikisini birden kaydet.</p>
    <button class="primary block" data-a="langSession">Seans dilini kaydet (2 × 90 dk)</button></div>` : ""}
  ${T.allLangs(p).map((L) => {
    const c = T.langCfg(p, L.key), tm = T.langMinutes(logs, L.key, t, t), wk = T.langMinutes(logs, L.key, T.weekStart(t), t);
    return `<section class="section"><div class="glass card ${tm >= c.goalMin && c.active ? "strong" : ""}">
      <div class="hr"><div><h2>${L.flag} ${L.label}${c.active ? "" : " · beklemede"}</h2>
        <p class="muted">Bugün ${tm}/${c.goalMin} dk · hafta ${wk} dk · seri ${T.langStreak(logs, L.key, t)}</p>
        <p class="faint" style="color:var(--lavender)">${esc(c.level)}${c.courseDays.length ? ` · Kurs: ${c.courseDays.map((d) => DAYS[d - 1]).join(" ")}${c.courseTime ? " " + esc(c.courseTime) : ""}` : ""}</p></div></div>
      ${bar(tm / Math.max(1, c.goalMin))}
      <div class="row2" style="grid-template-columns:repeat(3,1fr)">${[10, 20, 30].map((m) => `<button class="ghost" data-a="langAdd" data-l="${L.key}" data-m="${m}">+${m} dk</button>`).join("")}</div>
      <p class="faint">${esc(L.tip)}</p>
      <div class="row2"><a class="ghost block" href="#/lang/${L.key}">Seviye planı ›</a><a class="ghost block" href="#/vocab/${L.key}">Kartlar (${(S.words || []).filter((w) => w.lang === L.key && w.due <= t).length} tekrar) ›</a></div>${L.key === "ot" ? `<a class="ghost block" href="#/ottoman">Harf alıştırması ›</a>` : ""}
      <details><summary class="linkish" style="cursor:pointer">Ayarlar</summary>
        <form class="stack" data-f="lang" style="margin-top:10px"><input type="hidden" name="key" value="${L.key}">
          <label class="inline-check"><input type="checkbox" name="active" ${c.active ? "checked" : ""}> Aktif</label>
          <div class="row2"><label class="field">Günlük hedef (dk)<input type="number" name="goalMin" min="5" step="5" value="${c.goalMin}"></label>
            <label class="field">Kurs saati<input type="time" name="courseTime" value="${esc(c.courseTime)}"></label></div>
          <div class="field">Kurs günleri<div class="checks">${DAYS.map((d, i) => `<label><input type="checkbox" name="courseDays" value="${i + 1}" ${c.courseDays.includes(i + 1) ? "checked" : ""}>${d}</label>`).join("")}</div></div>
          <button class="ghost" type="submit">Kaydet</button></form>
        ${L.custom ? `<button class="linkish" style="color:var(--critical)" data-a="langRemove" data-l="${L.key}">${esc(L.label)} dilini kaldır</button>` : ""}</details>
    </div></section>`;
  }).join("")}
  <section class="section"><h3>Dil ekle</h3><div class="glass card"><form class="stack" data-f="langNew">
    <label class="field">Dil adı<input name="name" maxlength="30" placeholder="Örn. Almanca" list="langSug" required></label>
    <datalist id="langSug">${T.LANG_SUGGESTIONS.map(([n]) => `<option value="${n}">`).join("")}</datalist>
    <div class="checks">${T.LANG_SUGGESTIONS.filter(([n]) => !T.allLangs(p).some((L) => L.label.toLocaleLowerCase("tr") === n.toLocaleLowerCase("tr"))).map(([n, f]) => `<button type="button" class="ghost" data-a="langPick" data-n="${n}">${f} ${n}</button>`).join("")}</div>
    <label class="field">Günlük hedef (dk)<input type="number" name="goalMin" min="5" step="5" value="15"></label>
    <button class="primary" type="submit">Dili ekle</button></form></div></section>
  <section class="section"><h3>İngilizce konuşma hazırlığı${enCourse ? " · bugün kurs var" : ""}</h3><div class="glass card ${enCourse ? "strong" : ""}">
    <ol style="margin:0;padding-left:20px;line-height:1.7">${T.SPEAKING_PREP.map((x) => `<li>${esc(x)}</li>`).join("")}</ol>
    ${enCourse ? `<button class="primary block" data-a="speakDone">Hazırlandım</button>` : `<p class="faint">İngilizce kurs günlerini ayarlardan seç; o günler hatırlatma gelir.</p>`}</div></section>
  ${logs.length ? `<section class="section"><h3>Son kayıtlar</h3>${logs.slice(0, 8).map((l) => {
    const L = T.allLangs(p).find((x) => x.key === l.lang);
    return `<div class="glass item"><span class="grow">${L ? L.flag + " " + L.label : esc(l.lang)}</span><span class="faint">${fmtShort(l.date)} · ${l.minutes} dk</span><button class="linkish" data-a="langDel" data-id="${l.id}">Sil</button></div>`;
  }).join("")}</section>` : ""}`;
}

function weekReport(back) {
  const t = todayKey(), start = addDays(T.weekStart(t), -7 * back), end = [addDays(start, 6), t].sort()[0];
  const days = []; for (let d = start; d <= end; d = addDays(d, 1)) days.push(d);
  const avg = (a, b) => { const v = []; for (let d = a; d <= b; d = addDays(d, 1)) { const p = scoreOf(d).pct; if (p != null) v.push(p); } return v.length ? v.reduce((x, y) => x + y, 0) / v.length : null; };
  const wk = Object.fromEntries(T.weeklyAverages(S.weights));
  const metric = (m) => S.standards.find((s) => s.metric === m);
  const keptN = (s) => (s ? days.filter((d) => T.kept(S.sidx, s.id, d) === true).length : 0);
  const steps = days.map((d) => S.bodyDays[d]?.steps || 0).filter((x) => x > 0);
  const missed = [];
  S.standards.filter((s) => !s.archived).forEach((s) => {
    const due = days.filter((d) => T.isDue(s, S.sidx, d) && d < t).length;
    if (due) missed.push({ title: s.title, kept: days.filter((d) => T.kept(S.sidx, s.id, d) === true && d < t).length, due, s });
  });
  activeHabits().forEach((h) => {
    const due = days.filter((d) => scheduled(h, d) && d < t).length;
    if (due) missed.push({ title: h.name, kept: days.filter((d) => isDone(st(h.id, d)) && d < t).length, due, s: null });
  });
  const top = missed.filter((m) => m.kept < m.due).sort((a, b) => a.kept / a.due - b.kept / b.due || b.due - a.due).slice(0, 3);
  const w = top.find((m) => m.s && m.due >= 3 && m.kept / m.due < 0.5);
  let sug = null;
  if (w) {
    const s = w.s, r = Math.round((w.kept / w.due) * 100);
    if (s.everyDays > 1) sug = { text: `"${s.title}" %${r}'da kaldı. Sıklığı ${s.everyDays} günden ${s.everyDays + Math.max(1, Math.floor(s.everyDays / 2))} güne çıkar.`, apply: { everyDays: s.everyDays + Math.max(1, Math.floor(s.everyDays / 2)) }, s };
    else if (s.days.length > 3) sug = { text: `"${s.title}" %${r}'da kaldı. Haftada 3 güne indir (Pzt, Çar, Cum); oturunca geri artır.`, apply: { days: [1, 3, 5] }, s };
    else sug = { text: `"${s.title}" %${r}'da kaldı. Saatini değiştir ya da daha küçük bir sürümünü yaz.`, apply: null, s };
  }
  return { start, end: addDays(start, 6), score: avg(start, end), prev: avg(addDays(start, -7), addDays(start, -1)), weight: wk[start], weightPrev: wk[addDays(start, -7)],
    protein: keptN(metric("protein")), steps: steps.length ? Math.round(steps.reduce((a, b) => a + b, 0) / steps.length) : 0, stepDays: steps.length,
    lang: T.langMinutes(S.langLogs, null, start, end), langPrev: T.langMinutes(S.langLogs, null, addDays(start, -7), addDays(start, -1)),
    routine: keptN(metric("move")), meals: keptN(metric("meals")), top, sug };
}

function viewReport() {
  const back = U.reportBack || 0, r = weekReport(back);
  U.lastSug = r.sug;
  const pc = (x) => (x == null ? "—" : Math.round(x * 100) + "%");
  const diff = r.score != null && r.prev != null ? Math.round((r.score - r.prev) * 100) : null;
  const stat = (l, v, s) => `<div class="stat"><span class="faint">${l}</span><span class="big" style="font-size:22px">${v}</span><span class="faint">${s}</span></div>`;
  return `<a class="back" href="#/me">‹ Ben</a>
  <header class="head"><div><p class="eyebrow">${fmtShort(r.start)} – ${fmtShort(r.end)}</p><h1>Haftalık rapor</h1></div>
    <div class="seg-group"><button class="seg" data-a="repBack" data-d="1">‹</button>${back ? `<button class="seg" data-a="repBack" data-d="-1">›</button>` : ""}</div></header>
  <div class="glass card strong"><p class="eyebrow" style="color:var(--lavender)">O kişi skoru</p><span class="big" style="font-size:48px">${pc(r.score)}</span>
    ${diff != null ? `<p class="muted" style="color:${diff >= 0 ? "var(--mint)" : "var(--warning)"}">${diff >= 0 ? "▲" : "▼"} ${Math.abs(diff)} puan geçen haftaya göre</p>` : ""}</div>
  <div class="stats" style="grid-template-columns:1fr 1fr;margin-top:12px">
    ${stat("Kilo", r.weight != null ? fmtKg(r.weight) : "—", r.weight != null && r.weightPrev != null ? `${r.weight - r.weightPrev >= 0 ? "+" : "−"}${fmtKg(Math.abs(r.weight - r.weightPrev))} kg` : "hafta ortalaması")}
    ${stat("Protein", `${r.protein}/7`, "hedef ≥5 gün")}
    ${stat("Adım", r.steps ? r.steps.toLocaleString("tr") : "—", `${r.stepDays} günlük ortalama`)}
    ${stat("Dil", `${r.lang} dk`, r.langPrev ? `geçen hafta ${r.langPrev} dk` : "bu hafta")}
    ${stat("Hareket rutini", `${r.routine} gün`, "yormayan rutin")}
    ${stat("4 öğün plandan", `${r.meals} gün`, "Beslenme")}</div>
  <section class="section"><h3>En çok kaçırılan 3</h3><div class="glass card">
    ${r.top.length ? r.top.map((m, i) => `<div class="hr"><span><strong style="color:var(--lavender)">${i + 1}</strong> ${esc(m.title)}<br><span class="faint">${m.kept}/${m.due} gün</span></span><strong style="${m.kept / m.due < 0.5 ? "color:var(--warning)" : ""}">%${Math.round((m.kept / m.due) * 100)}</strong></div>`).join("")
      : `<p style="color:var(--mint)">Bu hafta kaçırılan yok. Böyle devam.</p>`}</div></section>
  <section class="section"><h3>Gelecek hafta neyi küçültmeli</h3><div class="glass card ${r.sug ? "strong" : ""}">
    ${r.sug ? `<p>${esc(r.sug.text)}</p>${r.sug.apply ? `<button class="primary block" data-a="applySug">Uygula</button>` : `<a class="ghost" href="#/std/${r.sug.s.id}">Standardı düzenle</a>`}`
      : `<p class="muted">Küçültülecek bir şey yok. Bir standardı büyütmeyi düşün ya da olduğu gibi koru.</p>`}</div></section>`;
}

function badgeList() {
  const t = todayKey();
  let best = 0, cur = 0;
  for (let i = 365; i >= 1; i--) { const sc = scoreOf(addDays(t, -i)); if (!sc.due) continue; if ((sc.pct || 0) >= 0.8) { cur++; best = Math.max(best, cur); } else cur = 0; }
  const s = Math.max(best, strongStreak(t));
  const maxReps = Math.max(0, ...activeHabits().map(reps));
  const lost = S.weights.length ? S.profile.startKg - S.weights[S.weights.length - 1].kg : 0;
  const langDays = new Set(S.langLogs.map((l) => l.date)).size;
  return [["s7", "🔥", "7 gün o kişi", "%80+ skorla art arda 7 gün", 7, s], ["s30", "🏅", "30 gün", "%80+ skorla art arda 30 gün", 30, s],
    ["s60", "🥈", "60 gün", "%80+ skorla art arda 60 gün", 60, s], ["s90", "🏆", "90 gün", "%80+ skorla art arda 90 gün: artık kimliğin", 90, s],
    ["h30", "🌱", "Alışkanlık 30", "Bir alışkanlıkta 30 tekrar", 30, maxReps], ["h66", "⚙️", "Otomatik", "Bir alışkanlıkta 66 tekrar", 66, maxReps],
    ["w5", "⚖️", "−5 kg", "Başlangıçtan 5 kg", 5, Math.floor(lost)], ["w10", "💎", "−10 kg", "Başlangıçtan 10 kg", 10, Math.floor(lost)],
    ["l30", "🗣️", "30 gün dil", "Toplam 30 gün dil çalışması", 30, langDays]].map(([id, icon, title, desc, goal, progress]) => ({ id, icon, title, desc, goal, progress, earned: progress >= goal }));
}

function viewBadges() {
  const list = badgeList(), got = S.profile.badges || {};
  const newly = list.filter((b) => b.earned && !got[b.id]);
  if (newly.length) { setDoc(userRef(), { badges: { ...got, ...Object.fromEntries(newly.map((b) => [b.id, todayKey()])) } }, { merge: true }).catch(() => {}); toast("Yeni rozet: " + newly[0].title); }
  return `<a class="back" href="#/me">‹ Ben</a><header class="head"><div><p class="eyebrow">${list.filter((b) => b.earned).length}/${list.length} kazanıldı</p><h1>Rozetler</h1></div></header>
  <p class="faint">Rozet eğlence; asıl ödül her gün o kişi olmak.</p>
  <div class="stats" style="margin-top:12px">${list.map((b) => `<div class="stat" style="text-align:center;${b.earned ? "border-color:rgba(229,66,94,.5)" : "opacity:.55"}">
    <span style="font-size:30px">${b.icon}</span><strong style="display:block">${esc(b.title)}</strong>
    <span class="faint" style="${b.earned ? "color:var(--mint)" : ""}">${b.earned ? (got[b.id] ? fmtShort(got[b.id]) : "kazanıldı") : `${Math.min(b.progress, b.goal)}/${b.goal}`}</span>${bar(b.progress / b.goal)}</div>`).join("")}</div>
  <div class="glass card" style="margin-top:12px">${list.map((b) => `<p class="faint">${b.icon} ${esc(b.title)}: ${esc(b.desc)}</p>`).join("")}</div>`;
}

/* ---------- Yönlendirme ---------- */
const parts = () => location.hash.replace(/^#\/?/, "").split("/").filter(Boolean);

function render() {
  const bar = $("#tabbar");
  if (!S.user) {
    $("#app").innerHTML = viewLogin();
    bar.innerHTML = "";
    return;
  }
  if (!S.loaded) {
    $("#app").innerHTML = `<main><div class="glass empty"><p class="muted">Yükleniyor…</p></div></main>`;
    bar.innerHTML = "";
    return;
  }
  const [a = "", b = "", c = ""] = parts();
  let body;
  let active = "today";
  switch (a) {
    case "habits": active = "me"; body = viewHabits(); break;
    case "habit":
      active = "me";
      body = b === "new" ? viewHabitForm(null) : c === "edit" ? viewHabitForm(b) : viewHabitDetail(b);
      break;
    case "projects": active = "me"; body = viewProjects(b === "hobby" ? "hobby" : "project"); break;
    case "project":
      active = "me";
      body = b === "new" ? viewProjectForm(null, c) : c === "edit" ? viewProjectForm(b) : viewProjectDetail(b);
      break;
    case "week": active = "work"; body = viewWeek(); break;
    case "transform": active = "me"; body = viewTransform(); break;
    case "bodytab": active = "body"; body = viewBodyTab(); break;
    case "growth": active = "me"; body = `<a class="back" href="#/me">‹ Ben</a>` + viewGrowth(); break;
    case "langs": active = "me"; body = viewLangs(); break;
    case "report": active = "me"; body = viewReport(); break;
    case "badges": active = "me"; body = viewBadges(); break;
    case "std": active = "me"; body = b === "new" ? viewStdForm(null, c) : viewStdForm(b); break;
    case "body": active = "body"; body = viewBody(); break;
    case "idle": active = "body"; body = viewIdle(); break;
    case "style": active = "body"; body = viewStyle(); break;
    case "meals": active = "body"; body = viewMeals(); break;
    case "moves": active = "body"; body = viewMoves(); break;
    case "me": active = "me"; body = viewTransform(true) + V2.viewMe2(); break;
    case "identities": active = "me"; body = `<a class="back" href="#/me">‹ Ben</a>` + viewMe(); break;
    case "today": case "": body = viewToday(); break;
    default: {
      const r = V2.route(a, b, c);
      if (r) { active = r.active; body = r.body; } else body = viewToday();
    }
  }
  const err = S.error ? `<p class="error" style="margin-bottom:14px">${esc(S.error)}</p>` : "";
  $("#app").innerHTML = `<main>${err}${runBar()}${body}</main>`;
  bar.innerHTML = TABS.map((t) => `<a href="${t.href}" class="${t.id === active ? "on" : ""}" aria-current="${t.id === active ? "page" : "false"}">
    <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round"><path d="${t.icon}"/></svg>${t.label}</a>`).join("");
}

function scheduleRender() {
  if (renderQueued) return;
  renderQueued = true;
  requestAnimationFrame(() => {
    renderQueued = false;
    if (isEditing()) { deferred = true; return; }
    render();
  });
}

function isEditing() {
  const el = document.activeElement;
  return !!el && !!el.closest?.("form[data-f]") && ["INPUT", "TEXTAREA", "SELECT"].includes(el.tagName);
}

document.addEventListener("focusout", () => {
  if (!deferred) return;
  setTimeout(() => { if (!isEditing()) { deferred = false; render(); } }, 150);
});

/* ---------- Eylemler ---------- */
const A = {
  todayMore: () => { U.more = !U.more; render(); },
  allHabits: () => { U.allHabits = true; render(); },
  login: async () => { if (location.port === "47815") return desktopLogin(); await signInWithPopup(auth, new GoogleAuthProvider()); },
  logout: () => signOut(auth),
  mark: (el) => markHabit(el.dataset.id, el.dataset.s, el.dataset.d),
  accept: async (el) => {
    const h = S.habits.find((x) => x.id === el.dataset.id);
    if (!h) return;
    const t = todayKey();
    const data = { ...h, goldilocksAt: t, days: h.days, createdAt: h.createdAt, difficulty: el.dataset.dir === "up" ? Math.min(5, h.difficulty + 1) : h.difficulty };
    await saveHabit(data);
    toast(el.dataset.dir === "up" ? "Zorluk artırıldı" : "2 dakikalık sürüm bu hafta için");
  },
  archHabit: async (el) => {
    const h = S.habits.find((x) => x.id === el.dataset.id);
    if (h) await saveHabit({ ...h, archived: !h.archived });
  },
  delHabit: async (el) => {
    if (!confirm("Alışkanlık ve tüm kayıtları silinsin mi?")) return;
    const id = el.dataset.id;
    await deleteDoc(doc(colRef("habits"), id));
    Object.keys(S.logs[id] || {}).forEach((date) => deleteDoc(doc(colRef("habitLogs"), `${id}_${date}`)));
    location.hash = "#/habits";
  },
  ms: async (el) => {
    const p = S.projects.find((x) => x.id === el.dataset.pid);
    if (!p) return;
    const milestones = p.milestones.map((m, i) => (i === Number(el.dataset.i) ? { ...m, done: el.checked } : m));
    await setDoc(doc(colRef("projects"), p.id), { ...projectToDoc(p), milestones }, { merge: true });
  },
  skill: async (el) => {
    const p = S.projects.find((x) => x.id === el.dataset.id);
    if (!p) return;
    const lvl = Math.max(1, Math.min(10, p.skillLevel + Number(el.dataset.d)));
    await setDoc(doc(colRef("projects"), p.id), { skillLevel: lvl }, { merge: true });
  },
  archProj: async (el) => {
    const p = S.projects.find((x) => x.id === el.dataset.id);
    if (p) await setDoc(doc(colRef("projects"), p.id), { archived: true }, { merge: true });
    location.hash = `#/projects/${p?.kind || "project"}`;
  },
  delProj: async (el) => {
    if (!confirm("Proje silinsin mi? Bağlı alışkanlıklar kalır, seanslar silinmez.")) return;
    await deleteDoc(doc(colRef("projects"), el.dataset.id));
    location.hash = "#/projects/project";
  },
  delSession: (el) => deleteDoc(doc(colRef("sessions"), el.dataset.id)),
  delOutput: (el) => deleteDoc(doc(colRef("outputs"), el.dataset.id)),
  delIdentity: (el) => { if (confirm("Kimlik silinsin mi?")) deleteDoc(doc(colRef("identities"), el.dataset.id)); },
  finishRun: () => finishRun().catch(fail),
  std: async (el) => {
    const id = el.dataset.id, d = el.dataset.d, v = el.dataset.v === "1";
    const cur = T.kept(S.sidx, id, d);
    const ref = doc(colRef("standardLogs"), `${id}_${d}`);
    if (cur === v) { await deleteDoc(ref); toast("Geri alındı"); return; }
    await setDoc(ref, { standardId: id, date: d, kept: v, at: serverTimestamp() });
    toast(v ? (S.profile.futureSelf ? `+1 oy: ${S.profile.futureSelf}` : "Yapıldı") : "Dürüst kayıt. Yarın yeniden.");
  },
  langAdd: async (el) => {
    const t = todayKey();
    await setDoc(doc(colRef("langLogs"), newId("langLogs")), { lang: el.dataset.l, date: t, minutes: Number(el.dataset.m), words: 0, kind: "çalışma" });
    toast(`${T.allLangs(S.profile).find((x) => x.key === el.dataset.l)?.label || ""} +${el.dataset.m} dk`);
  },
  langSession: async () => {
    const t = todayKey();
    for (const l of ["ru", "en"]) await setDoc(doc(colRef("langLogs"), newId("langLogs")), { lang: l, date: t, minutes: 90, words: 0, kind: "seans" });
    await setDoc(doc(colRef("standardLogs"), `seed_l_session_${t}`), { standardId: "seed_l_session", date: t, kept: true, at: serverTimestamp() });
    toast("3 saat dil kaydedildi");
  },
  speakDone: async () => {
    const t = todayKey();
    await setDoc(doc(colRef("standardLogs"), `seed_l_speak_${t}`), { standardId: "seed_l_speak", date: t, kept: true, at: serverTimestamp() });
    await setDoc(doc(colRef("langLogs"), newId("langLogs")), { lang: "en", date: t, minutes: 10, words: 0, kind: "konuşma hazırlığı" });
    toast("Hazırsın. Derste bir kez gönüllü konuş.");
  },
  langDel: (el) => deleteDoc(doc(colRef("langLogs"), el.dataset.id)),
  langPick: (el) => { const i = el.closest("form").querySelector("input[name=name]"); i.value = el.dataset.n; i.focus(); },
  langRemove: async (el) => {
    const L = T.allLangs(S.profile).find((x) => x.key === el.dataset.l);
    if (!L || !confirm(`${L.label} kaldırılsın mı? Geçmiş kayıtlar istatistikte kalır.`)) return;
    await setDoc(userRef(), { langs: { [L.key]: deleteField() } }, { merge: true });
    toast(`${L.label} kaldırıldı`);
  },
  repBack: (el) => { U.reportBack = Math.max(0, (U.reportBack || 0) + Number(el.dataset.d)); render(); },
  applySug: async () => {
    const g = U.lastSug; if (!g?.apply) return;
    await setDoc(doc(colRef("standards"), g.s.id), g.apply, { merge: true });
    toast("Küçültüldü. Kolay olan yapılır.");
  },
  mealEat: async (el) => {
    const bd = bodyDay(), slot = el.dataset.slot;
    if (bd.eaten.includes(slot)) bd.eaten = bd.eaten.filter((x) => x !== slot);
    else { bd.eaten.push(slot); bd.meals[slot] = el.dataset.id; }
    await saveBodyDay(bd);
    const s = S.standards.find((x) => x.metric === "meals" && !x.archived);
    if (s && bd.eaten.length >= 4) { await setDoc(doc(colRef("standardLogs"), `${s.id}_${todayKey()}`), { standardId: s.id, date: todayKey(), kept: true, at: serverTimestamp() }); toast("4 öğün plandan. +1 oy"); }
  },
  mealSet: (el) => { const bd = bodyDay(); bd.meals[el.dataset.slot] = el.dataset.id; U.mealPick = null; return saveBodyDay(bd); },
  mealSwap: (el) => {
    const list = T.mealOptions(el.dataset.slot, todayKey(), S.cat), i = list.findIndex((m) => m.id === el.dataset.id);
    const bd = bodyDay(); bd.meals[el.dataset.slot] = list[(i + 1) % list.length].id; return saveBodyDay(bd);
  },
  recipeFor: (el) => { U.recipeSlot = U.recipeSlot === el.dataset.slot ? null : el.dataset.slot; render(); },
  recipeChip: (el) => { U.recipeQ = el.dataset.q; render(); },
  mealPick: (el) => { U.mealPick = U.mealPick === el.dataset.slot ? null : el.dataset.slot; render(); },
  moveToggle: (el) => { const bd = bodyDay(), id = el.dataset.id; bd.moves = bd.moves.includes(id) ? bd.moves.filter((x) => x !== id) : [...bd.moves, id]; return saveBodyDay(bd); },
  routineSel: (el) => { U.routine = el.dataset.id; render(); },
  routineDone: async (el) => {
    const bd = bodyDay(); bd.moves = [...new Set([...bd.moves, ...el.dataset.ids.split(",")])];
    await saveBodyDay(bd);
    const s = S.standards.find((x) => x.metric === "move" && !x.archived);
    if (s) await setDoc(doc(colRef("standardLogs"), `${s.id}_${todayKey()}`), { standardId: s.id, date: todayKey(), kept: true, at: serverTimestamp() });
    toast("Hareket yapıldı. +1 oy");
  },
  futureEdit: () => { U.futureEdit = !U.futureEdit; render(); },
  area: (el) => { U.area = el.dataset.k || null; render(); },
  sugg: async (el) => {
    const [title, area, kind] = suggestions[Number(el.dataset.i)];
    await saveStd({ title, why: "", area, kind, days: [1, 2, 3, 4, 5, 6, 7], everyDays: 0, time: kind === "dont" ? "21:30" : "", metric: "", source: "", order: 0, archived: false, createdAt: todayKey() });
    toast("Eklendi: " + title);
  },
  archStd: async (el) => {
    const s = S.standards.find((x) => x.id === el.dataset.id);
    if (s) await setDoc(doc(colRef("standards"), s.id), { archived: !s.archived }, { merge: true });
    location.hash = "#/transform";
  },
  delStd: async (el) => {
    if (!confirm("Standart ve geçmiş kayıtları silinsin mi?")) return;
    const id = el.dataset.id;
    await deleteDoc(doc(colRef("standards"), id));
    Object.keys(S.sidx[id] || {}).forEach((d) => deleteDoc(doc(colRef("standardLogs"), `${id}_${d}`)));
    location.hash = "#/transform";
  },
  offPlan: (el) => { const bd = bodyDay(); bd.offPlan = Math.max(0, bd.offPlan + Number(el.dataset.d)); return saveBodyDay(bd); },
  snack: (el) => {
    const [n, , k] = BodyGuide.tier1[Number(el.dataset.i)];
    const bd = bodyDay(); bd.snackKcal += k;
    toast(bd.snackKcal > 200 ? "Bütçe aşıldı: bugün sadece Kademe 0" : `${n} eklendi`);
    return saveBodyDay(bd);
  },
  snackReset: () => { const bd = bodyDay(); bd.snackKcal = 0; return saveBodyDay(bd); },
  treat: (el) => { const bd = bodyDay(); bd.treat = el.checked; return saveBodyDay(bd); },
  delWeight: (el) => { if (confirm("Tartı silinsin mi?")) return deleteDoc(doc(colRef("weights"), el.dataset.d)); },
  idleFeel: (el) => { U.idle.feel = el.dataset.f; render(); },
  idleNext: () => { U.idle.step = 1; U.idle.start = Date.now(); render(); },
  idleStep2: () => { U.idle.step = 2; render(); },
  idleAns: (el) => { U.idle.answer = el.dataset.v === "1"; render(); },
  idleDone: async (el) => {
    const bd = bodyDay();
    const n = new Date();
    bd.idle.push({ time: `${pad(n.getHours())}:${pad(n.getMinutes())}`, feel: U.idle.feel, choice: el.dataset.choice });
    bd.snackKcal += Number(el.dataset.kcal) || 0;
    await saveBodyDay(bd);
    toast(bd.snackKcal > 200 && Number(el.dataset.kcal) ? "Kaydedildi. Bütçe aşıldı: bugün sadece Kademe 0." : "Protokol kaydedildi");
    U.idle = { step: 0, feel: "", start: 0, answer: null };
    location.hash = "#/body";
  },
  season: (el) => { U.season = el.dataset.k; U.showAll = false; render(); },
  showAll: () => { U.showAll = !U.showAll; render(); },
  wear: async (el) => {
    const t = todayKey(), season = U.season || T.seasonOf(t), i = Number(el.dataset.i);
    const prev = T.wornWithin14(season, i, S.outfits, t);
    await setDoc(doc(colRef("outfits"), t), { season, idx: i });
    const s = S.standards.find((x) => x.metric === "outfit");
    if (s) await setDoc(doc(colRef("standardLogs"), `${s.id}_${t}`), { standardId: s.id, date: t, kept: true, at: serverTimestamp() });
    U.showAll = false;
    toast(prev ? `Kural bozuldu: #${i + 1}'i ${fmtShort(prev)} giydin (2 hafta dolmadı)` : `#${i + 1} kaydedildi`);
  },
  unwear: () => deleteDoc(doc(colRef("outfits"), todayKey())),
  shop: (el) => {
    const id = el.dataset.id;
    const list = el.checked ? [...new Set([...S.profile.shopDone, id])] : S.profile.shopDone.filter((x) => x !== id);
    return setDoc(userRef(), { shopDone: list }, { merge: true });
  },
  notifPerm: async () => { await Notification.requestPermission(); render(); },
  notifTest: () => {
    if (typeof Notification === "undefined" || Notification.permission !== "granted") return toast("Önce tarayıcı bildirimlerini aç");
    showNote("Erteleme bitti: Deneme", `${S.profile.futureSelf || "Olmak istediğin kişi"} bunu atlamaz. Kalk, şimdi yap, işaretle.`, "test", true);
  },
  cancelRun: () => { setRun(null); scheduleRender(); },
};

function bodyDay() {
  const t = todayKey();
  const b = S.bodyDays[t] || { idle: [], snackKcal: 0, offPlan: 0, treat: false, meals: {}, eaten: [], moves: [], steps: 0 };
  return { idle: [...b.idle], snackKcal: b.snackKcal, offPlan: b.offPlan, treat: b.treat, meals: { ...(b.meals || {}) }, eaten: [...(b.eaten || [])], moves: [...(b.moves || [])], steps: b.steps || 0 };
}
const saveBodyDay = (bd) => setDoc(doc(colRef("bodyDays"), todayKey()), bd);

async function saveStd(s) {
  const id = s.id || newId("standards");
  const { id: _omit, ...rest } = s;
  await setDoc(doc(colRef("standards"), id), { ...rest, title: s.title.trim(), why: (s.why || "").trim(), days: [...s.days].sort((a, b) => a - b) });
  return id;
}

/* Proje alanlarını Store.kt'deki şekilde yazmak için. */
const projectToDoc = (p) => ({
  kind: p.kind, title: p.title, goalId: p.goalId, role: p.role,
  milestones: p.milestones.map((m) => ({ title: m.title, done: m.done })),
  leadMeasure: { unit: p.leadMeasure.unit, weeklyTarget: p.leadMeasure.weeklyTarget },
  dueDate: p.dueDate || null, identityId: p.identityId, dimension: p.dimension,
  skillLevel: p.skillLevel, weeklyPracticeMin: p.weeklyPracticeMin, outputType: p.outputType, archived: p.archived,
});

async function saveHabit(h) {
  const id = h.id || newId("habits");
  await setDoc(doc(colRef("habits"), id), {
    name: h.name.trim(), identityId: h.identityId || "", type: "build",
    fullVersion: (h.fullVersion || "").trim(), twoMinVersion: (h.twoMinVersion || "").trim(),
    cue: { type: h.cue.type, time: h.cue.time || "", place: h.cue.place || "", afterHabitId: h.cue.afterHabitId || "" },
    reward: (h.reward || "").trim(), days: [...h.days].sort((x, y) => x - y), difficulty: h.difficulty || 1,
    projectId: h.projectId || "", archived: !!h.archived, createdAt: h.createdAt, goldilocksAt: h.goldilocksAt || null,
  });
  return id;
}

/* ---------- Formlar ---------- */
const F = {
  priority: async (fd) => { await W.setPriority(todayKey(), String(fd.get("p") || "")); if (DEMO) { S.days = { ...S.days, [todayKey()]: { ...(S.days[todayKey()] || {}), priority: String(fd.get("p") || "") } }; } toast("Öncelik kaydedildi"); },
  closing: async (fd) => { const c = { good: String(fd.get("good") || ""), bad: String(fd.get("bad") || ""), top: String(fd.get("top") || "") }; await W.setClosing(todayKey(), c); toast("Gün kapandı · yarının önceliği yazıldı"); },
  habit: async (fd) => {
    const name = (fd.get("name") || "").trim();
    if (!name) return toast("Alışkanlık adı gerekli");
    const days = fd.getAll("days").map(Number);
    if (!days.length) return toast("En az bir gün seç");
    const existing = S.habits.find((x) => x.id === fd.get("id"));
    const type = fd.get("cueType") === "stack" ? "stack" : "time";
    const id = await saveHabit({
      id: existing?.id || "",
      name,
      identityId: fd.get("identityId") || "",
      fullVersion: fd.get("fullVersion") || "",
      twoMinVersion: fd.get("twoMinVersion") || "",
      cue: {
        type,
        time: type === "time" ? (fd.get("cueTime") || "") : "",
        place: type === "time" ? (fd.get("cuePlace") || "") : "",
        afterHabitId: type === "stack" ? (fd.get("afterHabitId") || "") : "",
      },
      reward: fd.get("reward") || "",
      days,
      difficulty: existing?.difficulty || 1,
      projectId: fd.get("projectId") || "",
      archived: existing?.archived || false,
      createdAt: existing?.createdAt || todayKey(),
      goldilocksAt: existing?.goldilocksAt || null,
    });
    location.hash = `#/habit/${id}`;
  },

  project: async (fd) => {
    const title = (fd.get("title") || "").trim();
    if (!title) return toast("Ad gerekli");
    const existing = S.projects.find((x) => x.id === fd.get("id"));
    const id = existing?.id || newId("projects");
    const prev = existing?.milestones || [];
    const milestones = (fd.get("milestones") || "").split("\n").map((s) => s.trim()).filter(Boolean)
      .map((t) => ({ title: t, done: prev.some((m) => m.title === t && m.done) }));
    const kind = fd.get("kind") === "hobby" ? "hobby" : "project";
    await setDoc(doc(colRef("projects"), id), {
      kind, title, goalId: existing?.goalId || "", role: existing?.role || "", milestones,
      leadMeasure: { unit: fd.get("leadUnit") || "derin saat", weeklyTarget: Number(fd.get("leadTarget")) || 10 },
      dueDate: fd.get("dueDate") || null, identityId: fd.get("identityId") || "", dimension: fd.get("dimension") || "physical",
      skillLevel: Number(fd.get("skillLevel")) || 1, weeklyPracticeMin: Number(fd.get("weeklyPracticeMin")) || 120,
      outputType: fd.get("outputType") || "", archived: existing?.archived || false,
    });
    location.hash = `#/project/${id}`;
  },

  startRun: async (fd) => {
    const ritual = fd.getAll("ritual");
    if (ritual.length < 3) return toast("Üç ritüel onayı gerekli");
    if (getRun()) return toast("Zaten bir seans çalışıyor");
    setRun({ projectId: fd.get("projectId"), start: Date.now(), ritual });
    scheduleRender();
  },

  session: async (fd) => {
    const p = S.projects.find((x) => x.id === fd.get("projectId"));
    const minutes = Math.round(Number(fd.get("minutes")));
    if (!p || !minutes || minutes < 1) return toast("Dakika gerekli");
    await setDoc(doc(colRef("sessions"), newId("sessions")), {
      projectId: p.id, start: Date.now(), end: Date.now() + minutes * 60000, minutes, ritualChecks: [],
      kind: p.kind === "hobby" ? "practice" : "deep",
    });
    toast(`${minutes} dk eklendi`);
  },

  output: async (fd) => {
    const note = (fd.get("note") || "").trim();
    if (!note) return;
    await setDoc(doc(colRef("outputs"), newId("outputs")), { projectId: fd.get("projectId"), note, date: todayKey(), photoUrl: null });
  },

  review: async (fd) => {
    await setDoc(doc(colRef("weeks"), isoWeek(todayKey())), {
      review: { worked: fd.get("worked") || "", didnt: fd.get("didnt") || "", change: fd.get("change") || "" },
    }, { merge: true });
    toast("Gözden geçirme kaydedildi");
  },

  profile: async (fd) => {
    const roles = (fd.get("roles") || "").split("\n").map((s) => s.trim()).filter(Boolean).slice(0, 7);
    const values = (fd.get("values") || "").split("\n").map((s) => s.trim()).filter(Boolean);
    await setDoc(userRef(), {
      mission: (fd.get("mission") || "").trim(), roles, values,
      workPhilosophy: fd.get("workPhilosophy") || null, schemaVersion: 2, updatedAt: serverTimestamp(),
    }, { merge: true });
    toast("Kaydedildi");
  },

  recipe: (fd) => { U.recipeQ = String(fd.get("q") || "").trim(); render(); },

  langNew: async (fd) => {
    const raw = (fd.get("name") || "").trim(); if (!raw) return;
    const name = raw.charAt(0).toLocaleUpperCase("tr") + raw.slice(1);
    if (T.allLangs(S.profile).some((L) => L.label.toLocaleLowerCase("tr") === name.toLocaleLowerCase("tr"))) { toast(`${name} zaten listede`); return; }
    const key = "c_" + Date.now().toString(36), goalMin = Math.max(5, Number(fd.get("goalMin")) || 15);
    await setDoc(userRef(), { langs: { [key]: { active: true, goalMin, goalWords: 5, courseDays: [], courseTime: "", level: "", label: name, flag: T.flagFor(name), custom: true } } }, { merge: true });
    toast(`${name} eklendi · günlük ${goalMin} dk`);
  },

  lang: async (fd) => {
    const key = fd.get("key"), p = S.profile;
    const cfg = { ...T.langCfg(p, key), active: fd.get("active") === "on", goalMin: Math.max(5, Number(fd.get("goalMin")) || 30), courseTime: fd.get("courseTime") || "", courseDays: fd.getAll("courseDays").map(Number) };
    await setDoc(userRef(), { langs: { [key]: cfg } }, { merge: true });
    if (key === "en") {
      const ex = S.standards.find((s) => s.id === "seed_l_speak");
      if (!cfg.courseDays.length) { if (ex) await setDoc(doc(colRef("standards"), ex.id), { archived: true }, { merge: true }); }
      else {
        const m = mins(cfg.courseTime); const tm = m != null ? `${pad(Math.floor((m - 60 + 1440) % 1440 / 60))}:${pad((m - 60 + 1440) % 60)}` : "17:00";
        await setDoc(doc(colRef("standards"), "seed_l_speak"), { title: "İngilizce kurs öncesi 10 dk konuşma hazırlığı", why: "Konuyu tahmin et, 5 cümle hazırla, 2 soru yaz.", area: "mind", kind: "do", everyDays: 0, metric: "speak", source: "dil", order: 3, createdAt: ex?.createdAt || todayKey(), days: cfg.courseDays, time: tm, archived: false });
      }
    }
    toast("Kaydedildi");
  },

  future: async (fd) => {
    await setDoc(userRef(), { futureSelf: (fd.get("futureSelf") || "").trim(), futureWhy: (fd.get("futureWhy") || "").trim() }, { merge: true });
    U.futureEdit = false;
    toast("Kaydedildi");
  },

  std: async (fd) => {
    const title = (fd.get("title") || "").trim();
    if (!title) return toast("Önce cümleyi yaz");
    const ex = S.standards.find((x) => x.id === fd.get("id"));
    const mode = fd.get("mode") || "daily";
    let days = fd.getAll("days").map(Number);
    if (mode === "daily" || !days.length) days = [1, 2, 3, 4, 5, 6, 7];
    await saveStd({
      ...(ex || { metric: "", source: "", order: 0, archived: false, createdAt: todayKey() }),
      id: ex?.id || "", title, why: fd.get("why") || "", area: fd.get("area") || "mind", kind: fd.get("kind") === "dont" ? "dont" : "do",
      days, everyDays: mode === "every" ? Math.max(2, Number(fd.get("every")) || 2) : 0, time: fd.get("time") || "",
    });
    location.hash = "#/transform";
  },

  weight: async (fd) => {
    const kg = Number(String(fd.get("kg") || "").replace(",", "."));
    if (!(kg >= 30 && kg <= 250)) return toast("Geçerli bir kilo yaz");
    const t = todayKey();
    await setDoc(doc(colRef("weights"), t), { kg, note: fd.get("note") || "" });
    const s = S.standards.find((x) => x.metric === "weigh");
    if (s) await setDoc(doc(colRef("standardLogs"), `${s.id}_${t}`), { standardId: s.id, date: t, kept: true, at: serverTimestamp() });
    toast(`${kg.toFixed(1).replace(".", ",")} kg kaydedildi`);
  },

  bodySettings: async (fd) => {
    const num = (k, d) => { const v = Number(String(fd.get(k) || "").replace(",", ".")); return v > 0 ? v : d; };
    const weighDays = fd.getAll("weighDays").map(Number);
    const p = S.profile;
    const body = {
      heightCm: p.heightCm, startKg: num("startKg", p.startKg), targetKg: num("targetKg", p.targetKg),
      start: fd.get("bodyStart") || p.bodyStart || null, weighDays: weighDays.length ? weighDays : p.weighDays,
      weighTime: fd.get("weighTime") || p.weighTime, idleTimes: [fd.get("idle1"), fd.get("idle2")].filter(Boolean),
    };
    await setDoc(userRef(), { body }, { merge: true });
    const s = S.standards.find((x) => x.metric === "weigh");
    if (s) await setDoc(doc(colRef("standards"), s.id), { days: body.weighDays, time: body.weighTime }, { merge: true });
    toast("Kaydedildi");
  },

  notify: async (fd) => {
    const dd = fd.getAll("dialysisDays").map(Number);
    await setDoc(userRef(), {
      nagLevel: fd.get("nagLevel") || "brutal", wakeTime: fd.get("wakeTime") || "07:30",
      quietHours: { start: fd.get("quietStart") || "23:30", end: fd.get("quietEnd") || "07:00" }, dialysisDays: dd,
    }, { merge: true });
    toast("Bildirim ayarları kaydedildi");
  },

  identity: async (fd) => {
    const statement = (fd.get("statement") || "").trim();
    if (!statement) return;
    await setDoc(doc(colRef("identities"), newId("identities")), { statement });
  },
};

/* ---------- Olaylar ---------- */
document.addEventListener("click", (e) => {
  const el = e.target.closest("[data-a]");
  if (!el || el.disabled) return;
  const act = A[el.dataset.a];
  if (!act) return;
  Promise.resolve().then(() => act(el)).catch(fail);
});

document.addEventListener("submit", (e) => {
  const form = e.target.closest?.("form[data-f]");
  if (!form) return;
  e.preventDefault();
  const fn = F[form.dataset.f];
  const fd = new FormData(form);
  Promise.resolve().then(() => fn(fd)).then(() => {
    if (["session", "output", "identity", "weight"].includes(form.dataset.f)) form.reset?.();
  }).catch(fail);
});

window.addEventListener("hashchange", () => { deferred = false; render(); });

setInterval(() => {
  const r = getRun();
  const el = document.getElementById("runClock");
  if (r && el) el.textContent = fmtClock(Date.now() - r.start);
  const ic = document.getElementById("idleClock");
  if (ic && U.idle.step === 1) {
    const rem = Math.max(0, 600000 - (Date.now() - U.idle.start));
    ic.textContent = fmtClock(rem);
    const nb = document.getElementById("idleNext2");
    if (nb && rem === 0) nb.disabled = false;
  }
}, 1000);

document.addEventListener("change", (e) => {
  const el = e.target.closest?.('[data-a="mixSel"]');
  if (el) { U.mix = Number(el.value); render(); }
});

/* ---------- 2.x ekranları ---------- */
function download(name, blob) {
  const a = document.createElement("a"); a.href = URL.createObjectURL(blob); a.download = name;
  document.body.appendChild(a); a.click(); setTimeout(() => { URL.revokeObjectURL(a.href); a.remove(); }, 1000);
}
async function addLangLog(lang, minutes, kind) {
  const ref = doc(colRef("langLogs"));
  const x = { lang, date: todayKey(), minutes, words: 0, kind };
  if (DEMO) { S.langLogs = [{ id: ref.id, ...x }, ...S.langLogs]; scheduleRender(); return; }
  await setDoc(ref, x);
}
T.setPlanHook({
  day: (d, bd) => { const p = HP.active(S.settings, d); return p ? HP.dayMeals(p, d, bd) : null; },
  options: (slot, d) => { const p = HP.active(S.settings, d); return p ? HP.options(p, slot) : null; },
});
const V2 = makeV2({ S, W, T, esc, toast, render: () => render(), scheduleRender, todayKey, lifeInputs, fmtLong, fmtShort, scoreOf, stepGoal, addDays, colRef, download, addLangLog, fail: (e) => fail(e),
  version: APP_VERSION, sessDate, saveBodyDay: (t, bd) => { S.bodyDays = { ...S.bodyDays, [t]: bd }; scheduleRender(); return setDoc(doc(colRef("bodyDays"), t), bd).catch(fail); }, weekReport, getRun, markHabit: (id, s, d) => markHabit(id, s, d), allLangs, viewNotifications,
  saveProfile: (patch) => { S.profile = { ...S.profile, ...patch }; scheduleRender(); if (DEMO) return; return setDoc(userRef(), { ...patch, updatedAt: serverTimestamp() }, { merge: true }).catch(fail); },
  saveDoc: (col, obj) => { const { id, ...rest } = obj; const ref = id ? doc(colRef(col), id) : doc(colRef(col)); const arr = S[col] || []; const x = { id: ref.id, ...rest };
    S[col] = arr.some((y) => y.id === ref.id) ? arr.map((y) => (y.id === ref.id ? x : y)) : [x, ...arr]; scheduleRender(); if (!DEMO) setDoc(ref, rest).catch(fail); return ref.id; },
  removeDoc: (col, id) => { S[col] = (S[col] || []).filter((y) => y.id !== id); scheduleRender(); if (!DEMO) deleteDoc(doc(colRef(col), id)).catch(fail); } });
Object.assign(A, V2.A);
Object.assign(F, V2.F);
Hue.start();

/* ---------- Açılış ---------- */
if (DEMO) {
  fetch("test/demo.json").then((r) => r.json()).then((d) => {
    DEMO_TODAY = d.today;
    Object.assign(S, d.S, { user: { uid: "demo", email: "deneme@gelisio", displayName: "Deneme" }, loaded: true, serverSynced: true });
    render();
  });
} else onAuthStateChanged(auth, (user) => {
  S.user = user;
  if (user) {
    startListening(user.uid);
    setDoc(userRef(), { displayName: user.displayName || null, email: user.email || null, lastSeenAt: serverTimestamp() }, { merge: true }).catch(() => {});
  } else {
    stopListening();
    S.loaded = false;
  }
  render();
});

if ("serviceWorker" in navigator) {
  navigator.serviceWorker.register("sw.js").catch(() => {});
}
