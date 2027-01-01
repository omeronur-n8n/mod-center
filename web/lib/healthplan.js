// Aylık sağlık planı — Android data/HealthPlan.kt ile aynı yapı ve aynı hazır Ocak 2027 planı.
import { monthDates } from "./dates.js";
export const KEY = "healthPlans";
export const MOVE_PREFIX = "hp";
export const moveId = (k) => `${MOVE_PREFIX}${k}`;
export const SLOTS = [["breakfast", "Kahvaltı"], ["lunch", "Öğle"], ["snack", "Ara öğün"], ["dinner", "Akşam"]];
export const JAN_2027 = {
 "kcalMin": 1750,
 "kcalMax": 1900,
 "protein": 130,
 "fat": 55,
 "carb": 240,
 "fiber": 35,
 "limits": {
  "kcal": "En az 1750 kcal",
  "protein": "Öğün başına 45–50 g",
  "fat": "45 g'ın altına inme",
  "carb": "Spor öncesi ve sonrasına yay",
  "fiber": "Her öğünde sebze ya da tahıl olsun"
 },
 "startKg": 81.5,
 "targetKg": 79,
 "longKg": 68,
 "steps": 10000,
 "sleepMin": 8,
 "sleepMax": 9,
 "bed": "23:00–00:00",
 "wake": "07:00–08:00",
 "fluidMl": 0,
 "note": "",
 "meals": {
  "breakfast": [
   {
    "name": "Kakaolu fit shake (400 ml)",
    "items": [
     "200 g süzme yoğurt",
     "2 YK (~40 g) tuzsuz lor",
     "1 büyük muz + 1 YK yulaf",
     "1 YK kakao + tarçın",
     "~80–100 ml yarım yağlı süt"
    ],
    "kcal": 445,
    "protein": 26
   },
   {
    "name": "Klasik serpme tabak",
    "items": [
     "2 haşlanmış yumurta",
     "60 g beyaz/süzme peynir",
     "5–6 zeytin (veya 2 ceviz)",
     "1,5 dilim tam buğday ekmeği",
     "Sınırsız söğüş yeşillik"
    ],
    "kcal": 445,
    "protein": 26
   },
   {
    "name": "Süzme yoğurtlu çıtır kase",
    "items": [
     "200 g süzme yoğurt",
     "3 YK yulaf + bol tarçın",
     "1 küçük elma (veya 1/2 muz)",
     "2 adet tam ceviz içi"
    ],
    "kcal": 445,
    "protein": 26
   }
  ],
  "lunch": [
   {
    "name": "Ev yemeği düzeni",
    "items": [
     "160–170 g tavuk/köfte",
     "5–6 YK bulgur pilavı (veya 1 kase çorba + 1 dilim ekmek)",
     "1 kase yoğurt/ayran",
     "Bol salata (1 TK zeytinyağlı)"
    ],
    "kcal": 625,
    "protein": 47
   },
   {
    "name": "2 dakikada pratik dürüm",
    "items": [
     "1 tam buğday lavaş",
     "8 dilim (~100 g) hindi füme",
     "3 YK tuzsuz lor/süzme peynir",
     "Bol yeşillik + 1 ayran",
     "1 küçük boy meyve"
    ],
    "kcal": 625,
    "protein": 47
   },
   {
    "name": "Kıymalı yoğurtlu makarna",
    "items": [
     "140 g yağsız dana kıyma",
     "6–7 YK normal makarna",
     "3 YK süzme yoğurt",
     "Bol yeşillik salata"
    ],
    "kcal": 625,
    "protein": 47
   }
  ],
  "snack": [
   {
    "name": "Yürüyüş öncesi enerji",
    "items": [
     "1 su bardağı (200 ml) kefir veya ayran",
     "1 küçük muz veya elma",
     "8–10 çiğ badem/fındık"
    ],
    "kcal": 235,
    "protein": 15
   },
   {
    "name": "Proteinli kakaolu kase",
    "items": [
     "150 g süzme yoğurt",
     "1 YK şekersiz kakao",
     "1 TK bal veya pekmez",
     "1 adet kırılmış ceviz içi"
    ],
    "kcal": 235,
    "protein": 15
   },
   {
    "name": "Hafif ara öğün",
    "items": [
     "Akşam mantı, börek veya kızartma varsa",
     "Sadece 1 bardak ayran/kefir + sade kahve"
    ],
    "kcal": 235,
    "protein": 15
   }
  ],
  "dinner": [
   {
    "name": "Anne yemeği (kontrollü serbest)",
    "items": [
     "Tencere yemeğinin suyunu süzüp tanesinden 1 porsiyon (8–10 YK) veya 150 g et/tavuk/köfte",
     "Ekmek (1 dilim), pilav (4 YK) veya çorbadan (1 kase) sadece 1 tanesi",
     "Yanında mutlaka 1 büyük kase (200 g) yoğurt/cacık + bol salata"
    ],
    "kcal": 575,
    "protein": 40
   }
  ]
 },
 "moves": [
  {
   "name": "Yürüyüş",
   "dose": "10.000 adım",
   "place": "Gül Parkı",
   "days": []
  },
  {
   "name": "Bacak itme güçlendirme aleti",
   "dose": "4 × 20",
   "place": "Gül Parkı",
   "days": []
  },
  {
   "name": "Bel esnetme aleti",
   "dose": "3 × 10",
   "place": "Gül Parkı",
   "days": []
  },
  {
   "name": "İkili omuz güçlendirme aleti",
   "dose": "4 × 20",
   "place": "Gül Parkı",
   "days": []
  },
  {
   "name": "Goblet squat (dambıl çömelme)",
   "dose": "3 × 10",
   "place": "Ev",
   "days": []
  },
  {
   "name": "Bent-over dumbbell row (sırt çekiş)",
   "dose": "3 × 10",
   "place": "Ev",
   "days": []
  },
  {
   "name": "Dumbbell biceps curl (ön kol)",
   "dose": "3 × 10",
   "place": "Ev",
   "days": []
  },
  {
   "name": "Overhead triceps extension (arka kol)",
   "dose": "3 × 10",
   "place": "Ev",
   "days": []
  },
  {
   "name": "Dumbbell shoulder press (omuz itme)",
   "dose": "3 × 10",
   "place": "Ev",
   "days": []
  },
  {
   "name": "Dumbbell lateral raise (yan omuz açış)",
   "dose": "3 × 10",
   "place": "Ev",
   "days": []
  },
  {
   "name": "Dumbbell floor press (göğüs)",
   "dose": "3 × 10",
   "place": "Ev",
   "days": []
  }
 ],
 "emo": [
  {
   "name": "Duygusal açlık farkındalığı",
   "target": "%80+ ayırt etme",
   "limit": "Yemeden önce Gelisio · Boşta kaldım"
  },
  {
   "name": "İçsel motivasyon odağı",
   "target": "Haftada en az 3 kez",
   "limit": "Enerjiye odaklan"
  },
  {
   "name": "Sabah uyanma enerjisi",
   "target": "7/10 ve üzeri",
   "limit": "Alarmdan 15 dk sonra ayıl"
  },
  {
   "name": "Gün içi hareketlilik",
   "target": "Canlı ve istekli",
   "limit": "Ağırlık hissetmemelisin"
  }
 ]
};
const norm = (ym, m) => ({ ym, kcalMin: +m.kcalMin || 0, kcalMax: +m.kcalMax || 0, protein: +m.protein || 0, fat: +m.fat || 0, carb: +m.carb || 0, fiber: +m.fiber || 0,
  limits: m.limits || {}, startKg: +m.startKg || 0, targetKg: +m.targetKg || 0, longKg: +m.longKg || 0, steps: +m.steps || 0, sleepMin: +m.sleepMin || 0, sleepMax: +m.sleepMax || 0,
  bed: m.bed || "", wake: m.wake || "", fluidMl: +m.fluidMl || 0, note: m.note || "",
  meals: Object.fromEntries(SLOTS.map(([s]) => [s, (m.meals?.[s] || []).map((x) => ({ name: x.name || "", items: x.items || [], kcal: +x.kcal || 0, protein: +x.protein || 0 }))])),
  moves: (m.moves || []).map((x) => ({ name: x.name || "", dose: x.dose || "", place: x.place || "", days: (x.days || []).map(Number) })),
  emo: (m.emo || []).map((x) => ({ name: x.name || "", target: x.target || "", limit: x.limit || "" })) });
export const toMap = (p) => { const { ym, ...rest } = p; return rest; };
export const stored = (settings) => Object.fromEntries(Object.entries(settings?.[KEY] || {}).map(([k, v]) => [k, norm(k, v || {})]));
export const all = (settings) => { const s = stored(settings); return s["2027-01"] ? s : { ...s, "2027-01": norm("2027-01", JAN_2027) }; };
export const of = (settings, ym) => all(settings)[ym] || null;
export const active = (settings, d) => { const ym = d.slice(0, 7); const ks = Object.keys(all(settings)).filter((k) => k <= ym).sort(); return ks.length ? all(settings)[ks[ks.length - 1]] : null; };
export const macroKcal = (p) => p.protein * 4 + p.carb * 4 + p.fat * 9;
export const vardiyas = (p) => Math.max(1, ...Object.values(p.meals).map((l) => l.length));
const epochDay = (d) => Math.round(Date.UTC(+d.slice(0, 4), +d.slice(5, 7) - 1, +d.slice(8, 10)) / 86400000);
export const vardiyaOf = (p, d) => (((epochDay(d) % vardiyas(p)) + vardiyas(p)) % vardiyas(p)) + 1;
export const options = (p, slot) => (p.meals[slot] || []).map((m, k) => ({ id: `hp_${slot}_${k}`, name: m.name, items: m.items, kcal: m.kcal, protein: m.protein, salt: "", tags: ["plan", `v${k + 1}`] }));
export const dueOn = (m, d) => !m.days.length || m.days.includes(((new Date(`${d}T12:00:00`).getDay() + 6) % 7) + 1);
/** Android dayPlan ile aynı: tüm gün aynı vardiya, seçilen öğün korunur. */
export function dayMeals(p, d, bd) {
  const v = vardiyaOf(p, d) - 1, out = {};
  for (const [slot] of SLOTS) { const o = options(p, slot); if (!o.length) continue; out[slot] = o.find((x) => x.id === bd?.meals?.[slot]) || o[v % o.length]; }
  return out;
}
export function report(p, ym, today, bodyDays, weights, sleepOf) {
  const ds = monthDates(ym, today);
  const meal = ds.map((d) => { const b = bodyDays[d]; if (!b || !(b.eaten || []).length || (d === today && b.eaten.length < 4)) return null;
    const pl = dayMeals(p, d, b); const e = (b.eaten || []).filter((s) => pl[s]); return [e.reduce((a, s) => a + pl[s].kcal, 0) + (b.snackKcal || 0), e.reduce((a, s) => a + pl[s].protein, 0)]; }).filter(Boolean);
  const sport = ds.map((d) => (bodyDays[d]?.moves || []).filter((x) => x.startsWith(MOVE_PREFIX)).length);
  const steps = ds.map((d) => bodyDays[d]?.steps).filter((x) => x > 0);
  const sleep = ds.map(sleepOf).filter((x) => x != null);
  const w = weights.filter((x) => x.date.slice(0, 7) === ym && x.date <= today).sort((a, b) => a.date.localeCompare(b.date));
  const avg = (a) => (a.length ? a.reduce((x, y) => x + y, 0) / a.length : null);
  return { days: ds.length, mealDays: meal.length, avgKcal: meal.length ? Math.trunc(avg(meal.map((x) => x[0]))) : null, avgProtein: meal.length ? Math.trunc(avg(meal.map((x) => x[1]))) : null,
    inRangeDays: meal.filter((x) => x[0] >= p.kcalMin && x[0] <= p.kcalMax).length, sportDays: sport.filter((x) => x > 0).length, movesDone: sport.reduce((a, b) => a + b, 0),
    avgSteps: steps.length ? Math.trunc(avg(steps)) : null, avgSleep: avg(sleep), kgFirst: w[0]?.kg ?? null, kgLast: w[w.length - 1]?.kg ?? null };
}
