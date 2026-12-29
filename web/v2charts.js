// Grafikler ekranı ve Excel'e aktarma — Android ui/screens/Charts.kt ile aynı içerik.
import { Charts, RANGES, chartBuckets, hasData, summarize } from "./lib/charts.js";
import { excelBytes } from "./lib/excel.js";
import { trunc, one, thousands } from "./lib/dates.js";

export function installCharts(V) {
  const { ctx, A, R, ui } = V;
  const { esc, toast, render, todayKey, lifeInputs } = ctx;
  const { page, section, card, chip } = V.h;
  const COLORS = ["var(--mint)", "#9CC4FF", "var(--warning)"];

  const fmt = (v, unit) => {
    if (unit === "%") return `%${Math.round(v)}`;
    if (unit === "₺") return Math.abs(v) >= 1000 ? `${one(v / 1000).replace(/,0$/, "")} bin ₺` : `${Math.round(v)} ₺`;
    if (["saat", "/5", "kg"].includes(unit)) return one(v) + (unit === "/5" ? "/5" : ` ${unit}`);
    if (unit === "adım") return `${thousands(Math.round(v))} adım`;
    return `${Math.round(v)} ${unit}`;
  };
  const axis = (v, unit) => unit === "₺" ? (Math.abs(v) >= 1000 ? `${Math.round(v / 1000)}b` : `${Math.round(v)}`)
    : unit === "adım" ? (Math.abs(v) >= 1000 ? `${one(v / 1000)}b` : `${Math.round(v)}`)
    : ["saat", "/5", "kg"].includes(unit) ? one(v) : unit === "%" ? `%${Math.round(v)}` : `${Math.round(v)}`;

  function lineSvg(spec) {
    const all = spec.series.flatMap((s) => s.values.filter((v) => v != null)).concat(spec.target != null ? [spec.target] : []);
    const lo0 = Math.min(...all), hi0 = Math.max(...all);
    const pad = (hi0 - lo0) * 0.12 > 0 ? (hi0 - lo0) * 0.12 : Math.max(1, Math.abs(hi0) * 0.1);
    const lo = ["%", "adım"].includes(spec.unit) || spec.unit.startsWith("dk") ? Math.max(0, lo0 - pad) : lo0 - pad;
    const hi = spec.unit === "%" && hi0 <= 100 ? Math.min(100, hi0 + pad) : hi0 + pad;
    const W = 640, H = 170, L = 46, n = spec.labels.length, step = n > 1 ? (W - L - 8) / (n - 1) : 0;
    const y = (v) => (H - 8) * (1 - (v - lo) / (hi - lo)) + 4;
    let g = [0, 0.5, 1].map((f) => `<line x1="${L}" x2="${W - 4}" y1="${4 + (H - 8) * f}" y2="${4 + (H - 8) * f}" stroke="rgba(255,255,255,.08)"/>`).join("");
    g += `<text x="0" y="14" fill="var(--text3)" font-size="11">${esc(axis(hi, spec.unit))}</text><text x="0" y="${H}" fill="var(--text3)" font-size="11">${esc(axis(lo, spec.unit))}</text>`;
    if (spec.target != null) g += `<line x1="${L}" x2="${W - 4}" y1="${y(spec.target)}" y2="${y(spec.target)}" stroke="var(--lavender)" stroke-width="1.5" stroke-dasharray="7 6"/>`;
    spec.series.forEach((s, k) => {
      const c = COLORS[k % 3]; let d = "", open = false;
      s.values.forEach((v, j) => { if (v == null) { open = false; return; } d += `${open ? "L" : "M"}${(L + j * step).toFixed(1)} ${y(v).toFixed(1)} `; open = true; });
      g += `<path d="${d}" fill="none" stroke="${c}" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round"/>`;
      s.values.forEach((v, j) => { if (v != null) g += `<circle cx="${(L + j * step).toFixed(1)}" cy="${y(v).toFixed(1)}" r="${n > 20 ? 2.2 : 3.5}" fill="${c}"><title>${esc(spec.labels[j])}: ${esc(fmt(v, spec.unit))}</title></circle>`; });
    });
    return `<svg class="chart" viewBox="0 0 ${W} ${H + 4}">${g}</svg>`;
  }
  function barsSvg(spec) {
    const max = Math.max(1, ...spec.series.flatMap((s) => s.values.filter((v) => v != null)));
    const W = 640, H = 160, n = spec.labels.length, gw = W / n, bw = (gw - 6) / spec.series.length;
    let g = "";
    spec.labels.forEach((lb, j) => spec.series.forEach((s, k) => {
      const v = s.values[j]; if (v == null) return;
      const h = Math.max(1.5, H * v / max);
      g += `<rect x="${(j * gw + 3 + k * bw).toFixed(1)}" y="${(H - h).toFixed(1)}" width="${(bw - 1).toFixed(1)}" height="${h.toFixed(1)}" rx="3" fill="${COLORS[k % 3]}"><title>${esc(lb)} · ${esc(s.name)}: ${esc(fmt(v, spec.unit))}</title></rect>`;
    }));
    return `<svg class="chart" viewBox="0 0 ${W} ${H}">${g}</svg>`;
  }
  function chartCard(spec) {
    const l = spec.labels;
    const sums = spec.series.filter((s) => s.values.some((v) => v != null)).map((s) => {
      const sm = summarize(s.values);
      const good = sm.trend == null ? null : spec.higherBetter ? sm.trend > 0 : sm.trend < 0;
      const arrow = sm.trend == null || Math.abs(sm.trend) < 1e-9 ? "" : sm.trend > 0 ? " ↑" : " ↓";
      return `<p class="muted" style="color:${good === true ? "var(--text)" : good === false ? "var(--warning)" : "var(--text2)"}">${spec.series.length > 1 ? esc(s.name) + ": " : ""}ort. ${esc(fmt(sm.avg, spec.unit))} · son ${esc(fmt(sm.last, spec.unit))}${spec.target != null ? ` · hedef ${esc(fmt(spec.target, spec.unit))}` : ""}${arrow}</p>`;
    }).join("");
    return card(`<div class="hr"><p class="eyebrow" style="color:var(--lavender)">${esc(spec.title)}</p><span class="faint">${esc(spec.unit)}</span></div>
      ${spec.bars ? barsSvg(spec) : lineSvg(spec)}
      <div class="hr"><span class="faint">${esc(l[0])}</span><span class="faint">${esc(l[trunc(l.length / 2)])}</span><span class="faint">${esc(l[l.length - 1])}</span></div>
      ${spec.series.length > 1 ? `<div class="legend">${spec.series.map((s, k) => `<span><i style="background:${COLORS[k % 3]}"></i>${esc(s.name)}</span>`).join("")}</div>` : ""}
      ${sums}${spec.note ? `<p class="faint">${esc(spec.note)}</p>` : ""}`);
  }

  R.charts = () => {
    ui.range ||= "D30";
    const t = todayKey(), i = lifeInputs();
    const specs = Charts.build(ui.range, t, i).filter(hasData);
    const dates = chartBuckets(ui.range, t).flatMap((b) => b.dates);
    const funnel = Charts.funnelTotals(dates, i), cats = Charts.kpiCats(t, i);
    const rl = RANGES.find((r) => r[0] === ui.range);
    const fmax = Math.max(1, ...funnel.map((f) => f[1]));
    const body = `<div class="chips">${RANGES.map(([k, l]) => chip(l, ui.range === k, `data-a="chartRange" data-k="${k}"`)).join("")}</div>
      ${!specs.length && funnel.every((f) => f[1] === 0) ? section("", card(`<p class="muted">Bu dönemde veri yok. Bugün ekranından ve 44 KPI hızlı girişinden girdikçe grafikler dolar.</p>`)) : ""}
      <div class="stack" style="margin-top:14px">${specs.map(chartCard).join("")}</div>
      ${funnel.some((f) => f[1] > 0) ? section("", card(`<p class="eyebrow" style="color:var(--lavender)">Satış hunisi · son ${esc(rl[1])}</p>
        ${funnel.map(([lb, v], k) => `<div class="hr"><span style="width:76px">${esc(lb)}</span><div class="pct-bar grow" style="height:14px;border-radius:7px"><span style="width:${Math.max(2, v / fmax * 100)}%;border-radius:7px"></span></div><strong style="width:44px;text-align:right">${Math.round(v)}</strong></div>
          ${k > 0 && funnel[k - 1][1] > 0 ? `<p class="faint">  ↳ dönüşüm %${Math.round(v / funnel[k - 1][1] * 100)}</p>` : ""}`).join("")}`)) : ""}
      ${cats.some((c) => c[1] != null || c[2] != null) ? section("", card(`<p class="eyebrow" style="color:var(--lavender)">44 KPI kategorileri · bu ay / geçen ay</p>
        ${cats.map(([name, now, prev]) => { const d = now != null && prev != null ? now - prev : null; return `<div class="stack" style="gap:4px"><div class="hr"><span class="muted">${esc(name)}</span><strong style="color:${d != null && d < 0 ? "var(--warning)" : "var(--text)"}">${now != null ? `%${now}` : "—"}${d != null ? (d >= 0 ? `  +${d}` : `  ${d}`) : ""}</strong></div>
          <div style="position:relative;height:6px;border-radius:3px;background:rgba(255,255,255,.08)">${prev != null ? `<div style="position:absolute;inset:0 auto 0 0;width:${prev}%;background:rgba(255,255,255,.25);border-radius:3px"></div>` : ""}${now != null ? `<div style="position:absolute;left:0;top:0;height:3px;width:${Math.max(1, now)}%;background:var(--mint);border-radius:3px"></div>` : ""}</div></div>`; }).join("")}
        <p class="faint">Kalın çizgi bu ay, soluk çizgi geçen ay.</p>`)) : ""}
      ${section("Excel", card(`<button class="primary block" data-a="excelExport">Excel'e aktar (.xlsx)</button>
        <p class="faint">Pano (12 ay, formüller ve 6 grafik) · 44 KPI ay ay · günlük ve aylık ham veri · hedefler. Türkçe Excel, Google E-Tablolar ve LibreOffice'te doğrudan açılır. Telefondaki dosyayla aynı biçim.</p>`))}`;
    return { active: "pano", body: page("Grafikler", rl[2], body, { back: "#/reports" }) };
  };
  A.chartRange = (el) => { ui.range = el.dataset.k; render(); };
  A.excelExport = () => {
    const t = todayKey();
    ctx.download(`gelisio-pano-${t}.xlsx`, new Blob([excelBytes(lifeInputs(), t)], { type: "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet" }));
    toast("Excel dosyası kaydedildi");
  };
}
