// settings/app belgesindeki yaşam karnesi ayarları — Android data/LifeSettings.kt ile aynı.
const nums = (v) => Object.fromEntries(Object.entries(v && typeof v === "object" ? v : {}).filter(([, x]) => typeof x === "number"));
export const LifeSettings = {
  targets: (s) => nums(s.lifeTargets),
  off: (s) => new Set((Array.isArray(s.lifeOff) ? s.lifeOff : []).filter((x) => typeof x === "string")),
  hobbies: (s) => (Array.isArray(s.hobbies) ? s.hobbies : []).filter((x) => typeof x === "string"),
  langPlan(s, key) {
    const m = (s.langPlans || {})[key];
    if (!m || typeof m !== "object") return { level: "A1", target: "B1", targetDate: null, why: "", resources: [], skills: {}, done: [] };
    return {
      level: typeof m.level === "string" ? m.level : "A1", target: typeof m.target === "string" ? m.target : "B1",
      targetDate: typeof m.targetDate === "string" && /^\d{4}-\d{2}-\d{2}$/.test(m.targetDate) ? m.targetDate : null,
      why: typeof m.why === "string" ? m.why : "", resources: (m.resources || []).filter((x) => typeof x === "string"),
      skills: Object.fromEntries(Object.entries(m.skills || {}).filter(([, v]) => typeof v === "number").map(([k, v]) => [k, Math.trunc(v)])),
      done: (m.done || []).filter((x) => typeof x === "string"),
    };
  },
};
export const HOBBY_IDEAS = [
  ["Ekransız dinlenme", ["Doğa yürüyüşü", "Bisiklet", "Bahçe / saksı bitkisi", "Balık tutma", "Kamp"]],
  ["Üretmek", ["Resim / suluboya", "Hat sanatı", "Ahşap işleri", "Fotoğrafçılık", "Yemek denemeleri", "Ebru"]],
  ["Zihin", ["Satranç", "Bulmaca / sudoku", "Kitap kulübü", "Tarih okumaları", "Hafıza teknikleri"]],
  ["Beden", ["Yüzme", "Okçuluk", "Masa tenisi", "Halı saha", "Tırmanma duvarı"]],
  ["Sosyal", ["Gönüllülük", "Topluluk buluşmaları", "Kurs (dil, sanat)", "Sohbet / kahve grubu", "Mentorluk"]],
  ["Ses ve müzik", ["Bağlama / ud / gitar", "Ney", "Podcast hazırlamak", "Koro"]],
];
