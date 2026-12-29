// Grafikli, formüllü Excel — Android data/ExcelExport.kt ile aynı sayfalar: Pano, KPI, Günlük, Aylık, Hedefler.
import { XSheet, XStyle, F, XDate, ref, absRef, xlsx } from "./xlsx.js";
import { lastMonths, monthDates, addDays, parse } from "./dates.js";
import { kpiReport, overall, KPIS, KPI_CATS } from "./kpi.js";
import { LIFE_CATS, dayValue, monthReport, metricDef, lifeCat } from "./life.js";
import { Charts } from "./charts.js";
import { FUNNEL } from "./ceo.js";

const MY = (ym) => { const d = parse(`${ym}-01`); const m = d.toLocaleDateString("tr-TR", { month: "short" }).replace(".", ""); return `${m} ${String(d.getFullYear()).slice(2)}`; };
const DMY = (s) => parse(s).toLocaleDateString("tr-TR", { day: "numeric", month: "long", year: "numeric" });
const avgOf = (xs) => (xs.length ? xs.reduce((a, b) => a + b, 0) / xs.length : null);

export const label = (key) => key.startsWith("k_") ? (KPIS.find((k) => k.id === key.slice(2)) ? `KPI · ${KPIS.find((k) => k.id === key.slice(2)).label}` : key)
  : key.startsWith("auto_") ? "otomatik · " + key.slice(5) : (metricDef(key)?.label || key);

export function excelSheets(i, today) {
  const months = lastMonths(12, today);
  const reports = new Map(months.map((ym) => [ym, kpiReport(ym, today, i)]));
  return [pano(i, today, months, reports), kpiSheet(today, months, reports), daily(i, today), monthly(i), goals(i)];
}
export const excelBytes = (i, today) => xlsx(excelSheets(i, today));

function pano(i, today, months, reports) {
  const s = new XSheet("Pano");
  const b = months.map((ym) => ({ label: MY(ym), dates: monthDates(ym, today) }));
  const money = Charts.money(months, i);
  const sc = Charts.scores(months, today, i);
  const funnel = FUNNEL.map(([k]) => b.map((bk) => { const v = bk.dates.reduce((a, d) => a + (i.life[d]?.[k] ?? 0), 0); return v > 0 ? v : null; }));
  const Row = (label, unit, style, values = null, ratio = null, group = false) => ({ label, unit, style, values, ratio, group });
  const rows = [
    Row("Skorlar", "", XStyle.GROUP, null, null, true),
    Row("44 KPI genel", "%", XStyle.PCT, sc[0].values),
    Row("Yaşam karnesi", "%", XStyle.PCT, sc[1].values),
    Row("Disiplin skoru", "%", XStyle.PCT, sc[2].values),
    Row("Para", "", XStyle.GROUP, null, null, true),
    Row("Gelir", "₺", XStyle.TL, money[0].values),
    Row("Birikim", "₺", XStyle.TL, money[1].values),
    Row("Gider (hayati + yaşam tarzı)", "₺", XStyle.TL, money[2].values),
    Row("Birikim oranı", "%", XStyle.PCT, null, ["Birikim", "Gelir"]),
    Row("Beden ve zihin · günlük ortalama", "", XStyle.GROUP, null, null, true),
    Row("Uyku", "saat", XStyle.DEC, Charts.avg("sleep_h", b, i)),
    Row("Adım", "adım", XStyle.INT, Charts.avg("steps", b, i)),
    Row("Derin odak", "dk/gün", XStyle.INT, Charts.perDay(b, (d) => dayValue("deep", d, i) ?? (d in i.life ? 0 : null))),
    Row("Sosyal medya", "dk/gün", XStyle.INT, Charts.avg("social", b, i)),
    Row("Dil çalışması", "dk/gün", XStyle.INT, Charts.perDay(b, (d) => { const v = i.langLogs.filter((x) => x.date === d).reduce((a, x) => a + x.minutes, 0); return v > 0 ? v : null; })),
    Row("Enerji", "/5", XStyle.DEC, Charts.avg("energy", b, i)),
    Row("Duygusal sağlık", "/5", XStyle.DEC, Charts.avg("emotional", b, i)),
    Row("Mental sağlık", "/5", XStyle.DEC, Charts.avg("mental", b, i)),
    Row("Kilo (ay sonu)", "kg", XStyle.DEC, Charts.weight(b, i)),
    Row("Satış hunisi · ay toplamı", "", XStyle.GROUP, null, null, true),
    ...FUNNEL.map(([, l], fi) => Row(l, "adet", XStyle.INT, funnel[fi])),
    Row("Kapanış oranı (kapanış / teklif)", "%", XStyle.PCT, null, ["Kapanış", "Teklif"]),
  ];
  s.set(0, 0, "Gelisio · 12 aylık pano", XStyle.TITLE);
  s.set(1, 0, `Oluşturuldu: ${DMY(today)} · son 12 ay · boş hücre = veri yok`, XStyle.MUTED);
  const head = 3;
  s.set(head, 0, "Ölçüm", XStyle.HEAD);
  months.forEach((ym, c) => s.set(head, 1 + c, MY(ym), XStyle.HEAD));
  s.set(head, 13, "12 ay ort.", XStyle.HEAD); s.set(head, 14, "Son ay", XStyle.HEAD); s.set(head, 15, "Değişim", XStyle.HEAD); s.set(head, 16, "Birim", XStyle.HEAD);
  s.width(0, 32); for (let c = 1; c <= 12; c++) s.width(c, 10); s.width(13, 11); s.width(14, 10); s.width(15, 10); s.width(16, 8);
  s.freezeRow = head + 1; s.freezeCol = 1;
  const rowOf = {}, valuesOf = {};
  const firstStarts = (p) => rows.find((x) => x.label.startsWith(p)).label;
  rows.forEach((row, k) => {
    const r = head + 1 + k;
    rowOf[row.label] = r;
    if (row.group) { for (let c = 0; c <= 16; c++) s.set(r, c, c === 0 ? row.label : "", XStyle.GROUP); return; }
    s.set(r, 0, row.label);
    let vals = row.values;
    if (!vals) {
      const nv = valuesOf[firstStarts(row.ratio[0])], dv = valuesOf[firstStarts(row.ratio[1])];
      vals = nv.map((n, j) => { const d = dv[j]; return n != null && d != null && d > 0 ? n / d * 100 : null; });
    }
    valuesOf[row.label] = vals;
    vals.forEach((v, j) => {
      if (row.ratio) {
        const n = ref(rowOf[firstStarts(row.ratio[0])], 1 + j), d = ref(rowOf[firstStarts(row.ratio[1])], 1 + j);
        s.set(r, 1 + j, new F(`IF(AND(ISNUMBER(${n}),ISNUMBER(${d}),N(${d})>0),${n}/${d}*100,"")`, v), row.style);
      } else s.set(r, 1 + j, v, row.style);
    });
    const nn = vals.filter((x) => x != null);
    const rg = `${ref(r, 1)}:${ref(r, 12)}`;
    s.set(r, 13, new F(`IFERROR(AVERAGE(${rg}),"")`, avgOf(nn)), row.style);
    s.set(r, 14, new F(`IF(ISNUMBER(${ref(r, 12)}),${ref(r, 12)},"")`, vals[vals.length - 1]), row.style);
    const diff = vals[11] != null && vals[10] != null ? vals[11] - vals[10] : null;
    s.set(r, 15, new F(`IF(AND(ISNUMBER(${ref(r, 12)}),ISNUMBER(${ref(r, 11)})),${ref(r, 12)}-${ref(r, 11)},"")`, diff),
      row.style === XStyle.TL ? XStyle.TL : row.style === XStyle.INT ? XStyle.INT : XStyle.DEC);
    s.set(r, 16, row.unit, XStyle.MUTED);
  });
  s.colorScale(`${ref(rowOf["44 KPI genel"], 1)}:${ref(rowOf["Disiplin skoru"], 12)}`);
  const cats = absRef("Pano", head, 1, head, 12);
  const ser = (...labels) => labels.map((l) => [absRef("Pano", rowOf[l], 0), absRef("Pano", rowOf[l], 1, rowOf[l], 12)]);
  let top = head + rows.length + 3;
  s.set(top - 1, 0, "Grafikler", XStyle.TITLE);
  const chart = (title, bar, ...labels) => { s.chart({ title, bar, cats, series: ser(...labels), fromCol: 0, fromRow: top, toCol: 9, toRow: top + 17 }); top += 18; };
  chart("Skorlar (%)", false, "44 KPI genel", "Yaşam karnesi", "Disiplin skoru");
  chart("Para (₺)", true, "Gelir", "Birikim", "Gider (hayati + yaşam tarzı)");
  chart("Satış hunisi (adet)", true, ...FUNNEL.map((f) => f[1]));
  chart("Uyku (saat) ve enerji (/5)", false, "Uyku", "Enerji");
  chart("Derin odak, sosyal medya, dil (dk/gün)", false, "Derin odak", "Sosyal medya", "Dil çalışması");
  chart("Kilo (kg)", false, "Kilo (ay sonu)");
  return s;
}

function kpiSheet(today, months, reports) {
  const s = new XSheet("KPI");
  s.set(0, 0, "44 KPI · ay ay gerçekleşme (%)", XStyle.TITLE);
  s.set(1, 0, "Yüzde = gerçekleşen / hedef. Boş = o ay veri ya da hedef yok.", XStyle.MUTED);
  const h = 3;
  s.set(h, 0, "Kategori", XStyle.HEAD); s.set(h, 1, "KPI", XStyle.HEAD);
  months.forEach((ym, c) => s.set(h, 2 + c, MY(ym), XStyle.HEAD));
  s.set(h, 14, "12 ay ort.", XStyle.HEAD); s.set(h, 15, "Bu ay gerçekleşen", XStyle.HEAD); s.set(h, 16, "Hedef", XStyle.HEAD);
  s.width(0, 22); s.width(1, 30); for (let c = 2; c <= 13; c++) s.width(c, 8.5); s.width(14, 10); s.width(15, 26); s.width(16, 16);
  s.freezeRow = h + 1; s.freezeCol = 2;
  const cur = new Map((reports.get(today.slice(0, 7)) || []).flatMap((c) => c.items).map((x) => [x.def.id, x]));
  let r = h + 1;
  for (const cat of KPI_CATS) for (const k of KPIS.filter((x) => x.cat === cat.n)) {
    s.set(r, 0, `${cat.n}. ${cat.title}`); s.set(r, 1, k.label);
    const vals = months.map((ym) => reports.get(ym)?.flatMap((c) => c.items).find((x) => x.def.id === k.id)?.pct ?? null);
    vals.forEach((v, c) => s.set(r, 2 + c, v, XStyle.PCT));
    s.set(r, 14, new F(`IFERROR(AVERAGE(${ref(r, 2)}:${ref(r, 13)}),"")`, avgOf(vals.filter((x) => x != null))), XStyle.PCT);
    const it = cur.get(k.id); if (it) { s.set(r, 15, it.realized); s.set(r, 16, it.target); }
    r++;
  }
  s.colorScale(`${ref(h + 1, 2)}:${ref(r - 1, 14)}`);
  s.set(r, 1, "Genel (kategori ortalaması)", XStyle.BOLD);
  months.forEach((ym, c) => s.set(r, 2 + c, overall(reports.get(ym)), XStyle.PCT));
  r += 2;
  s.set(r, 0, "Kategori", XStyle.HEAD); months.forEach((ym, c) => s.set(r, 2 + c, MY(ym), XStyle.HEAD)); s.set(r, 1, "", XStyle.HEAD);
  const catStart = r + 1;
  for (const cat of KPI_CATS) { r++; s.set(r, 0, `${cat.n}. ${cat.title}`); months.forEach((ym, c) => s.set(r, 2 + c, reports.get(ym)?.find((x) => x.cat.n === cat.n)?.pct ?? null, XStyle.PCT)); }
  s.colorScale(`${ref(catStart, 2)}:${ref(r, 13)}`);
  return s;
}

function keyOrder(keys) {
  const metric = LIFE_CATS.flatMap((c) => c.metrics.map((m) => m.key)).filter((k) => keys.has(k));
  const kpi = KPIS.map((k) => `k_${k.id}`).filter((k) => keys.has(k));
  const rev = FUNNEL.map((f) => f[0]).filter((k) => keys.has(k));
  const used = new Set([...metric, ...kpi, ...rev]);
  return [...metric, ...kpi, ...rev, ...[...keys].filter((k) => !used.has(k)).sort()];
}

function daily(i, today) {
  const s = new XSheet("Günlük");
  const from = addDays(today, -365);
  const dates = [...new Set([...Object.keys(i.life), ...Object.keys(i.bodyDays), ...i.weights.map((w) => w.date), ...i.sessions.map((x) => x.date)])]
    .filter((d) => d >= from && d <= today).sort().reverse();
  const keys = keyOrder(new Set(dates.flatMap((d) => Object.keys(i.life[d] || {}))));
  const extra = ["Disiplin %", "Adım", "Derin odak (dk)", "Kilo"];
  s.set(0, 0, "Tarih", XStyle.HEAD);
  extra.forEach((t, c) => s.set(0, 1 + c, t, XStyle.HEAD));
  keys.forEach((k, c) => s.set(0, 1 + extra.length + c, label(k), XStyle.HEAD));
  s.width(0, 12); for (let c = 1; c < 1 + extra.length + keys.length; c++) s.width(c, 13);
  s.freezeRow = 1; s.freezeCol = 1;
  dates.forEach((d, idx) => {
    const r = idx + 1;
    s.set(r, 0, new XDate(d), XStyle.DATE);
    const p = i.dayPct(d);
    s.set(r, 1, p == null ? null : p * 100, XStyle.PCT);
    s.set(r, 2, dayValue("steps", d, i), XStyle.INT);
    s.set(r, 3, dayValue("deep", d, i), XStyle.INT);
    s.set(r, 4, i.weights.filter((w) => w.date === d).reduce((a, w) => (a == null || w.date > a.date ? w : a), null)?.kg ?? null, XStyle.DEC);
    const m = i.life[d] || {};
    keys.forEach((k, c) => s.set(r, 1 + extra.length + c, m[k] ?? null));
  });
  return s;
}

function monthly(i) {
  const s = new XSheet("Aylık");
  const ms = Object.keys(i.months).sort().reverse();
  const keys = keyOrder(new Set(ms.flatMap((ym) => Object.keys(i.months[ym] || {}))));
  s.set(0, 0, "Ay", XStyle.HEAD);
  keys.forEach((k, c) => s.set(0, 1 + c, label(k), XStyle.HEAD));
  s.width(0, 10); keys.forEach((_, c) => s.width(1 + c, 15));
  s.freezeRow = 1; s.freezeCol = 1;
  const tl = new Set(["income", "saved", "essential", "lifestyle", "growth_spend", "give_amt"]);
  ms.forEach((ym, idx) => {
    s.set(idx + 1, 0, ym);
    const m = i.months[ym] || {};
    keys.forEach((k, c) => s.set(idx + 1, 1 + c, m[k] ?? null, tl.has(k) ? XStyle.TL : XStyle.NONE));
  });
  return s;
}

function goals(i) {
  const s = new XSheet("Hedefler");
  const ms = [...new Set(i.goals.flatMap((g) => Object.keys(g.progress)))].sort();
  ["Alan", "Grup", "Hedef", "Hedef değer", "Birim"].forEach((t, c) => s.set(0, c, t, XStyle.HEAD));
  ms.forEach((ym, c) => s.set(0, 5 + c, ym, XStyle.HEAD));
  s.set(0, 5 + ms.length, "Son durum %", XStyle.HEAD);
  s.width(0, 18); s.width(1, 14); s.width(2, 34); s.width(3, 12); s.width(4, 8);
  s.freezeRow = 1;
  [...i.goals].sort((a, b) => (a.cat < b.cat ? -1 : a.cat > b.cat ? 1 : a.group < b.group ? -1 : a.group > b.group ? 1 : 0)).forEach((g, idx) => {
    const r = idx + 1, c = lifeCat(g.cat);
    s.set(r, 0, c ? c.title : g.cat);
    s.set(r, 1, c?.goalGroups.find((x) => x[0] === g.group)?.[1] ?? g.group);
    s.set(r, 2, g.title); s.set(r, 3, g.target); s.set(r, 4, g.unit);
    ms.forEach((ym, k) => s.set(r, 5 + k, g.progress[ym] ?? null));
    if (ms.length) {
      const last = `${ref(r, 5)}:${ref(r, 4 + ms.length)}`;
      const keys = Object.keys(g.progress).sort(); const lv = keys.length ? g.progress[keys[keys.length - 1]] : null;
      s.set(r, 5 + ms.length, new F(`IFERROR(LOOKUP(2,1/ISNUMBER(${last}),${last})/${ref(r, 3)}*100,"")`, lv != null && g.target > 0 ? lv / g.target * 100 : null), XStyle.PCT);
    }
  });
  if (!i.goals.length) s.set(1, 0, "Henüz hedef yok. Yaşam karnesi → Ay sonu girişi → Hedef ekle.", XStyle.MUTED);
  return s;
}
