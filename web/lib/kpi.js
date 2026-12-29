// 10 kategori · 44 KPI — Android data/Kpi.kt ile birebir aynı kurallar.
import { addDays, weekStart, weekKey, monthDates, ymEnd, trunc, clamp, avg, thousands, one } from "./dates.js";
import { dayValue, goalValueAt } from "./life.js";

export const KPI_CATS = [
  { n: 1, title: "Sağlık-Enerji Temel", emoji: "⚡" }, { n: 2, title: "Zaman Yönetimi", emoji: "⏱️" },
  { n: 3, title: "Para Yönetimi", emoji: "💰" }, { n: 4, title: "Ruhsal / Maneviyat", emoji: "🕊️" },
  { n: 5, title: "Değer Katma", emoji: "🤝" }, { n: 6, title: "Şarj Olma", emoji: "🔋" },
  { n: 7, title: "İş ve Kariyer", emoji: "🎯" }, { n: 8, title: "Varlık / Assets", emoji: "🏦" },
  { n: 9, title: "Sağlık Geniş", emoji: "❤️" }, { n: 10, title: "Genel Disiplin", emoji: "🧭" },
];

export const MONEY_SPLIT = [["growth", "Büyüme Yatırımı", 15], ["saving", "Birikim", 10], ["lifestyle", "Yaşam Tarzı", 15], ["essential", "Hayati Giderler", 45], ["give", "Değer Katma", 5], ["learning", "Öğrenme", 10]];

const K = (id, cat, label, type, target, hint = "", o = {}) => ({ id, cat, label, type, target, hint, ceiling: false, source: "", unit: "", ...o });
export const KPIS = [
  K("beslenme", 1, "Beslenme", "TICK", 80, "Planıma uygun, temiz beslendim"),
  K("egzersiz", 1, "Egzersiz", "TICK", 70, "En az 30 dk hareket / adım hedefi"),
  K("dusunme", 1, "Düşünme", "TICK", 80, "Derin düşünme, yazarak zihni boşaltma"),
  K("uyku", 1, "Uyku", "TICK", 80, "7+ saat ve düzenli saatte"),
  K("plan30", 2, "30 Dk Plan", "TICK", 80, "Sabah 30 dakikalık günlük planlama"),
  K("manifesto", 2, "5 Dk Manifesto", "TICK", 90, "Misyon ve kimlik cümlelerini okudum"),
  K("plan10", 2, "10 Dk Haftalık/Aylık Plan", "WEEK", 100, "Haftada bir: haftalık ve aylık planı güncelle"),
  K("plan15", 2, "15 Dk Ertesi Gün Planı", "TICK", 80, "Akşam yarının planı ve tek önceliği"),
  K("m_growth", 3, "Büyüme Yatırımı", "MONEY", 15, "İşe, beceriye, araca yatırım", { source: "invest_amt" }),
  K("m_saving", 3, "Birikim", "MONEY", 10, "Kenara konan", { source: "saved" }),
  K("m_lifestyle", 3, "Yaşam Tarzı", "MONEY", 15, "Tavan: bunu aşma", { ceiling: true, source: "lifestyle" }),
  K("m_essential", 3, "Hayati Giderler", "MONEY", 45, "Tavan: kira, fatura, mutfak, ulaşım", { ceiling: true, source: "essential" }),
  K("m_give", 3, "Değer Katma", "MONEY", 5, "Bağış, sadaka, destek", { source: "give_amt" }),
  K("m_learning", 3, "Öğrenme", "MONEY", 10, "Kitap, kurs, eğitim", { source: "growth_spend" }),
  K("r_is", 4, "İş", "GOALS", 100, "İş hayatına ait yeni bir bilgi ve yetenek hedefi", { source: "spirit:work" }),
  K("r_sosyal", 4, "Sosyal", "GOALS", 100, "Sosyal hayata ait yeni bir bilgi ve yetenek hedefi", { source: "spirit:social" }),
  K("r_tutku", 4, "Tutku", "GOALS", 100, "Tutkularına ait yeni bir bilgi ve yetenek hedefi", { source: "spirit:passion" }),
  K("r_dini", 4, "Dini Yaşam", "GOALS", 100, "Dini yaşama ait yeni bir bilgi ve yetenek hedefi", { source: "spirit:religion" }),
  K("d_alan", 5, "Alan", "TICK", 50, "Belirlediğin alanda değer kattım"),
  K("d_para", 5, "Para", "MONTHAMT", 0, "Belirlediğin aylık değer katma tutarı", { source: "give_amt", unit: "₺" }),
  K("d_zaman", 5, "Zaman", "COUNT", 4, "Belirlediğin aylık değer katma saati", { unit: "saat" }),
  K("s_seyahat", 6, "Seyahat", "COUNT", 1, "Şehir dışı / yeni yer gezisi", { unit: "kez" }),
  K("s_spor", 6, "Spor", "TICK", 50, "Antrenman, yüzme, halı saha"),
  K("s_kafa", 6, "Kafa Dağıtma", "TICK", 70, "Ekransız dinlenme"),
  K("s_hobi", 6, "Hobi", "TICK", 50, "Hobime zaman ayırdım"),
  K("i_fin", 7, "Finansal", "GOALS", 100, "", { source: "career:fin" }),
  K("i_musteri", 7, "Müşteri", "GOALS", 100, "", { source: "career:client" }),
  K("i_fonk", 7, "Fonksiyonel", "GOALS", 100, "", { source: "career:func" }),
  K("i_ekip", 7, "Ekip", "GOALS", 100, "", { source: "career:team" }),
  K("i_ogrenme", 7, "Öğrenme", "GOALS", 100, "", { source: "career:learn" }),
  K("v_yatirim", 8, "Yatırım", "GOALS", 100, "", { source: "assets:invest" }),
  K("v_birikim", 8, "Birikim", "GOALS", 100, "", { source: "assets:save" }),
  K("v_assets", 8, "Assets", "GOALS", 100, "Varlık ve pasif gelir hedefleri", { source: "assets:asset|passive" }),
  K("h_enerji", 9, "Enerji", "SCORE", 7, "Gün boyu enerjim (1–10)"),
  K("h_bagisiklik", 9, "Bağışıklık", "SCORE", 8, "Kendimi ne kadar sağlam hissettim (1–10)"),
  K("h_esneklik", 9, "Esneklik", "TICK", 60, "Esneme / mobilite 10 dk"),
  K("h_olculer", 9, "Ölçüler", "WEIGHT", 100, "Kilo planındaki ilerleme (tartı kayıtlarından)"),
  K("h_duygusal", 9, "Duygusal", "SCORE", 7, "Duygusal denge (1–10)"),
  K("h_mental", 9, "Mental", "SCORE", 7, "Zihinsel berraklık (1–10)"),
  K("g_skor", 10, "Disiplin skoru", "SCORE", 8, "Bugünkü disiplinim (1–10); boşsa alışkanlık+standart skorundan"),
  K("g_sabah", 10, "Sabah rutini", "TICK", 80, "Uyanış rutinini eksiksiz yaptım"),
  K("g_soz", 10, "Söze sadakat", "SCORE", 8, "Kendime verdiğim sözleri tuttum (1–10)"),
  K("g_dijital", 10, "Dijital disiplin", "TICK", 70, "Sosyal medya limitimin altında kaldım"),
  K("g_kapanis", 10, "Akşam kapanışı", "TICK", 80, "Günü kapattım: iyi, kötü, yarının önceliği"),
];
export const kpi = (id) => KPIS.find((k) => k.id === id);
export const kkey = (id) => `k_${id}`;

const numMap = (v) => Object.fromEntries(Object.entries(v && typeof v === "object" ? v : {}).filter(([, x]) => typeof x === "number"));
export const Kpi = {
  targets: (s) => numMap(s.kpiTargets),
  split: (s) => { const m = numMap(s.moneySplit); return Object.fromEntries(MONEY_SPLIT.map(([k, , d]) => [k, m[k] ?? d])); },
  focus: (s) => Object.fromEntries(Object.entries(s.kpiFocus || {}).map(([k, v]) => [k, Array.isArray(v) ? v.filter((x) => typeof x === "string") : []])),
};
export const valueAddOf = (s) => (s.valueAdd && typeof s.valueAdd === "object" ? s.valueAdd : {});

export function kpiTarget(k, i) {
  if (k.id === "d_para") return typeof i.valueAdd.amount === "number" ? i.valueAdd.amount : (i.kpiTargets[k.id] ?? k.target);
  if (k.id === "d_zaman") return typeof i.valueAdd.hours === "number" ? i.valueAdd.hours : (i.kpiTargets[k.id] ?? k.target);
  return i.kpiTargets[k.id] ?? (k.type === "MONEY" ? (i.split[k.id.replace(/^m_/, "")] ?? k.target) : k.target);
}

/** Günün KPI değeri: elle tik/puan > ölçümlerden otomatik. TICK: 1/0, SCORE: 1–10. */
export function kpiDay(k, d, i) {
  const own = i.life[d]?.[kkey(k.id)];
  if (own != null) return own;
  const yes = (b) => (b == null ? null : b ? 1 : 0);
  const v = (key) => dayValue(key, d, i);
  let x;
  switch (k.id) {
    case "beslenme": x = v("clean_ratio"); return x == null ? null : yes(x >= 80);
    case "egzersiz": x = v("active"); return x == null ? null : yes(x > 0);
    case "dusunme": { const a = v("unload"); const b = v("deep"); const l = [a, b == null ? null : b >= 60 ? 1 : 0].filter((z) => z != null); return l.length ? Math.max(...l) : null; }
    case "uyku": x = v("sleep_h"); return x == null ? null : yes(x >= 7);
    case "plan15": return (i.days[addDays(d, 1)]?.priority || "").trim() ? 1 : null;
    case "s_spor": x = v("active_min"); return x == null ? null : yes(x >= 30);
    case "s_kafa": return v("unwind");
    case "s_hobi": x = v("hobby_min"); return x == null ? null : yes(x > 0);
    case "h_enerji": x = v("energy"); return x == null ? null : x * 2;
    case "h_duygusal": x = v("emotional"); return x == null ? null : x * 2;
    case "h_mental": x = v("mental"); return x == null ? null : x * 2;
    case "h_bagisiklik": x = v("sick"); return x != null && x > 0 ? 3 : null;
    case "g_skor": x = v("discipline"); return x == null ? null : clamp(x / 10, 1, 10);
    case "g_sabah": return v("morning");
    case "g_dijital": x = v("social"); return x == null ? null : yes(x <= (i.targets.social ?? 45));
    case "g_kapanis": return v("unload");
    default: return null;
  }
}

const n0 = (v) => (v === Math.trunc(v) ? String(Math.trunc(v)) : one(v));
const R = (def, realized, target, pct, days) => ({ def, realized, target, pct, days });
const pctOf = (x) => clamp(trunc(x), 0, 100);

export function kpiResult(k, ym, today, i) {
  const dates = monthDates(ym, today);
  const t = kpiTarget(k, i);
  const mm = i.months[ym] || {};
  switch (k.type) {
    case "TICK": {
      const vals = dates.map((d) => kpiDay(k, d, i)).filter((x) => x != null);
      const y = vals.filter((x) => x > 0).length;
      const r = dates.length ? y * 100 / dates.length : 0;
      return R(k, `${y}/${dates.length} gün (%${trunc(r)})`, `%${trunc(t)} gün`, t <= 0 ? null : pctOf(r / t * 100), vals.length);
    }
    case "WEEK": {
      const weeks = [...new Set(dates.map(weekStart))];
      const done = weeks.filter((w) => {
        const days = Array.from({ length: 7 }, (_, j) => addDays(w, j));
        return days.some((d) => (i.life[d]?.[kkey(k.id)] ?? 0) > 0) || (i.weeks[weekKey(w)]?.goals || []).length > 0;
      }).length;
      const r = weeks.length ? done * 100 / weeks.length : 0;
      return R(k, `${done}/${weeks.length} hafta`, `%${trunc(t)} hafta`, t <= 0 ? null : pctOf(r / t * 100), done);
    }
    case "SCORE": {
      const vals = dates.map((d) => kpiDay(k, d, i)).filter((x) => x != null);
      if (!vals.length) return R(k, "—", `≥ ${n0(t)}/10`, null, 0);
      const a = avg(vals);
      return R(k, `${n0(Math.round(a * 10) / 10)}/10`, `≥ ${n0(t)}/10`, pctOf(a / t * 100), vals.length);
    }
    case "MONEY": {
      const inc = mm.income; const amt = mm[k.source];
      const tt = (k.ceiling ? "≤ %" : "≥ %") + n0(t);
      if (inc == null || inc <= 0 || amt == null) return R(k, inc == null || inc <= 0 ? "gelir girilmedi" : "—", tt, null, 0);
      const p = amt / inc * 100;
      const score = k.ceiling ? (p <= t ? 100 : trunc(t / p * 100)) : trunc(p / t * 100);
      return R(k, `%${n0(Math.round(p * 10) / 10)} · ${thousands(amt)} ₺`, tt, clamp(score, 0, 100), 1);
    }
    case "COUNT": {
      const v = mm[kkey(k.id)];
      return R(k, v != null ? `${n0(v)} ${k.unit}` : "—", `${n0(t)} ${k.unit}/ay`, v == null || t <= 0 ? null : pctOf(v / t * 100), v == null ? 0 : 1);
    }
    case "MONTHAMT": {
      const v = mm[k.source];
      return R(k, v != null ? `${thousands(v)} ₺` : "—", t > 0 ? `${thousands(t)} ₺/ay` : "tutar belirle", v == null || t <= 0 ? null : pctOf(v / t * 100), v == null ? 0 : 1);
    }
    case "GOALS": {
      const [cat, groupStr] = k.source.split(":");
      const groups = new Set(groupStr.split("|"));
      const gs = i.goals.filter((g) => g.cat === cat && groups.has(g.group) && !g.archived);
      const ps = gs.map((g) => { const v = goalValueAt(g, ym); return v != null && g.target > 0 ? clamp(v / g.target * 100, 0, 100) : null; }).filter((x) => x != null);
      if (!gs.length) return R(k, "hedef yok", `hedeflerin %${trunc(t)}'i`, null, 0);
      if (!ps.length) return R(k, `${gs.length} hedef · bu ay girilmedi`, `hedeflerin %${trunc(t)}'i`, null, 0);
      const a = avg(ps);
      return R(k, `%${trunc(a)} ilerleme · ${gs.length} hedef`, `%${trunc(t)}`, pctOf(a / t * 100), ps.length);
    }
    case "WEIGHT": {
      const end = ymEnd(ym);
      const last = i.weights.filter((w) => w.date <= end).reduce((a, w) => (a == null || w.date > a.date ? w : a), null);
      const span = i.startKg - i.targetKg;
      if (last == null || span <= 0) return R(k, "tartı yok", `${n0(i.targetKg)} kg`, null, 0);
      const p = clamp((i.startKg - last.kg) / span * 100, 0, 100);
      return R(k, `${n0(last.kg)} kg · yolun %${trunc(p)}'i`, `${n0(i.targetKg)} kg`, trunc(p), i.weights.filter((w) => w.date.slice(0, 7) === ym).length);
    }
    default: return R(k, "—", "", null, 0);
  }
}

export const catPct = (c) => { const p = c.items.map((x) => x.pct).filter((x) => x != null); return p.length ? trunc(avg(p)) : null; };
export function kpiReport(ym, today, i) {
  return KPI_CATS.map((c) => { const r = { cat: c, items: KPIS.filter((k) => k.cat === c.n).map((k) => kpiResult(k, ym, today, i)) }; r.pct = catPct(r); return r; });
}
export const overall = (r) => { const p = r.map((c) => c.pct).filter((x) => x != null); return p.length ? trunc(avg(p)) : null; };

export function kpiMarkdown(ym, r, focus) {
  let s = `## 44 KPI · genel %${overall(r) ?? "—"}\n\n`;
  if (focus.length) s += "Ayın odağı: " + focus.map((id) => kpi(id).label).join(", ") + "\n\n";
  s += "| Kategori | KPI | Gerçekleşen | Hedef | % |\n|---|---|---|---|---|\n";
  for (const c of r) for (const k of c.items) s += `| ${c.cat.n}. ${c.cat.title} | ${k.def.label}${focus.includes(k.def.id) ? " ⭐" : ""} | ${k.realized} | ${k.target} | ${k.pct != null ? "%" + k.pct : "—"} |\n`;
  return s + "\n";
}

export function monthClosing(ym, today, i) {
  const r = kpiReport(ym, today, i);
  const flat = r.flatMap((c) => c.items);
  const all = flat.filter((x) => x.pct != null);
  const focus = (i.focus[ym] || []).map((id) => flat.find((x) => x.def.id === id)).filter(Boolean);
  // Kotlin sortedBy kararlıdır; JS sort da kararlı.
  return { ym, overall: overall(r), best: [...all].sort((a, b) => b.pct - a.pct).slice(0, 3), worst: [...all].sort((a, b) => a.pct - b.pct).slice(0, 3), focus, cats: r };
}
