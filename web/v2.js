// Gelisio 2.x ekranları (Android 2.4 ile eşit): Ben grupları, Raporlar, Seviyeler, Yaşam karnesi, 44 KPI,
// CEO (Pano, gelir, haftalık toplu giriş, sezonlar, güç, kardeşlik), Grafikler, Excel ve diğerleri.
// app.js'teki durum ve yardımcıları ctx ile alır; görünümler HTML metni döndürür.
import * as LF from "./lib/life.js";
import * as KP from "./lib/kpi.js";
import * as CEO from "./lib/ceo.js";
import * as CH from "./lib/charts.js";
import { LifeSettings, HOBBY_IDEAS } from "./lib/settings.js";
import { Hue, logoSvg } from "./lib/hue.js";
import { installLife } from "./v2life.js";
import { installKpi } from "./v2kpi.js";
import { installCeo } from "./v2ceo.js";
import { installCharts } from "./v2charts.js";
import { installMisc, installPlan, installHealth } from "./v2misc.js";
import { ymOf, ymAdd, monthDates, weekStart, addDays, trunc, lastMonths, parse, thousands, one } from "./lib/dates.js";

export function makeV2(ctx) {
  const { S, W, esc, toast, render, todayKey, lifeInputs, fmtLong, fmtShort } = ctx;
  const A = {}, F = {}, C = {};
  const R = {};
  const st = () => S.settings || {};
  const lv = (n) => CEO.Ceo.shows(st(), n);

  /* ---------------- Küçük yapı taşları ---------------- */
  const back = (href = null) => `<a class="back" href="${href || "#"}" ${href ? "" : 'data-a="back"'}>‹ Geri</a>`;
  const page = (title, eyebrow = "", body = "", o = {}) => `${o.noBack ? "" : back(o.back)}
    <header class="head"><div class="title-row">${o.logo ? logoSvg(44) : ""}<div>${eyebrow ? `<p class="eyebrow">${esc(eyebrow)}</p>` : ""}<h1>${esc(title)}</h1></div></div>${o.actions || ""}</header>${body}`;
  const section = (title, body) => `<section class="section">${title ? `<h3>${esc(title)}</h3>` : ""}${body}</section>`;
  const card = (body, cls = "") => `<div class="glass card ${cls}">${body}</div>`;
  const navRow = (href, ico, title, sub = "", trailing = "") => `<a class="nav-row" href="${href}"><span class="ico">${ico}</span><span class="txt"><strong>${esc(title)}</strong>${sub ? `<span>${esc(sub)}</span>` : ""}</span>${trailing ? `<span class="faint">${esc(trailing)}</span>` : ""}<span class="chev">›</span></a>`;
  const group = (rows) => `<div class="glass nav-group">${rows.filter(Boolean).join('<div class="divider"></div>')}</div>`;
  const chip = (label, on, attrs) => `<button class="chip ${on ? "on" : ""}" ${attrs}>${esc(label)}</button>`;
  const pctBar = (p) => `<div class="pct-bar"><span style="width:${Math.max(0, Math.min(100, p ?? 0))}%"></span></div>`;
  const light = (p) => `<span class="light ${p == null ? "n" : p >= 80 ? "g" : p >= 50 ? "y" : "r"}"></span>`;
  const pctTxt = (p) => (p == null ? "—" : `%${p}`);
  const numIn = (attrs, v, o = {}) => `<input class="num-in" type="number" inputmode="decimal" step="${o.step ?? "any"}" ${o.min != null ? `min="${o.min}"` : ""} ${o.max ? `max="${o.max}"` : ""} value="${v ?? ""}" placeholder="${esc(o.ph ?? "—")}" ${attrs}>`;
  const tl = (v) => `${thousands(v)} ₺`;
  const n1 = (v) => (v == null ? "—" : v === Math.trunc(v) ? String(v) : one(v));
  const ymLabel = (ym) => parse(`${ym}-01`).toLocaleDateString("tr-TR", { month: "long", year: "numeric" });
  const toNum = (s) => { const t = String(s ?? "").trim().replace(/\./g, "").replace(",", "."); if (!t) return null; const v = Number(t); return Number.isFinite(v) ? v : null; };
  const toNumRaw = (s) => { const t = String(s ?? "").trim().replace(",", "."); if (!t) return null; const v = Number(t); return Number.isFinite(v) ? v : null; };
  const modal = (body) => `<div class="modal-bg" data-a="closeModal"><div class="glass card modal" data-stop="1">${body}</div></div>`;
  let MODAL = null;
  const openModal = (html) => { MODAL = html; render(); };
  A.closeModal = () => { MODAL = null; render(); };
  A.back = () => history.back();
  const ui = {}; // ekranlar arası geçici durum

  /* ---------------- Ben ---------------- */
  function syncCard() {
    const ok = S.profile.fromServer;
    return card(`<p><strong>${esc(S.user?.email || "Oturum yok")}</strong></p>
      <p class="faint">Kimlik: ${esc((S.user?.uid || "").replace(/^(.{6}).*(.{4})$/, "$1…$2"))}</p>
      <p class="faint" style="color:${ok ? "var(--mint)" : "var(--warning)"}">${ok ? "Sunucuya bağlı ✓" : "Yalnızca bu cihazdaki önbellek — sunucuya ulaşılamadı"}</p>
      ${!ok && S.error ? `<p class="faint" style="color:var(--warning)">Neden: ${esc(S.error)}</p>` : ""}
      <p class="faint">${S.habits.length} alışkanlık · ${S.standards.length} standart · ${Object.keys(S.life).length} gün karne verisi</p>
      ${ok ? "" : `<button class="ghost block" data-a="reloadSync">Bağlantıyı test et</button>`}`);
  }
  A.reloadSync = () => location.reload();

  function viewMe2() {
    const p = S.profile;
    const ok = S.profile.fromServer;
    return `${!ok ? section("Senkron durumu", syncCard()) : ""}
    ${section("Kimlik ve yön", group([
      navRow("#/mission", "🧭", "Misyon", p.mission || "Kişisel misyon bildirgen"),
      navRow("#/roles", "👥", "Roller", (p.roles || []).join(", ") || "En fazla 7 rol", `${(p.roles || []).length}/7`),
      navRow("#/values", "💎", "Değerler", (p.values || []).join(", ") || "Mücadeleni seç"),
      navRow("#/philosophy", "🎯", "Çalışma felsefesi", ({ monastic: "Keşiş", bimodal: "Çift modlu", rhythmic: "Ritmik", journalistic: "Gazeteci" })[p.workPhilosophy] || "Seçilmedi"),
      navRow("#/scorecard", "📋", "Alışkanlık Skor Kartı", "Mevcut rutinini +, −, = ile işaretle"),
      navRow("#/decisions", "📓", "Karar günlüğü", "Beklentini yaz, sonucu karşılaştır"),
      navRow("#/brotherhood", "🤝", "Kardeşlik ve karakter", "Cesaret görevi, rol sorumluluğu, akran grubu"),
      navRow("#/identities", "🪪", "Kimlikler", `${S.identities.length} kimlik cümlesi`),
    ]))}
    ${section("Gelişim ve raporlar", group([
      navRow("#/growth", "🌱", "Gelişim", "Projeler, hobiler, diller, okuma, hedefler"),
      navRow("#/kpi/0", "✅", "44 KPI paneli", "Hızlı giriş · detay · ayın 1'i · yedekleme"),
      navRow("#/reports", "📊", "Raporlar", "Pano, grafikler, karneler, geri dönüş, sezonlar · Excel"),
    ]))}
    ${section("Ayarlar", group([
      navRow("#/levels", "⬆️", "Seviyeler ve görünüm", "Modül kilitleri, akan renk"),
      navRow("#/notifications", "🔔", "Bildirimler", "Yoğunluk, sessiz saatler, seans günleri"),
      navRow("#/quotes", "💬", "Motivasyon cümleleri", "Bağlama göre; kendi cümleni ekle"),
      navRow("#/about", "ℹ️", "Hakkında", "Sürüm, Firestore kuralları"),
    ]))}
    ${ok ? section("Senkron durumu", syncCard()) : ""}
    ${section("", `<button class="ghost block" data-a="logout">Çıkış yap</button>`)}`;
  }

  /* ---------------- Raporlar ---------------- */
  R.reports = () => ({ active: "me", body: page("Raporlar", "Haftada bir ve ayda bir bakılır", `
    ${section("Haftalık · Pazar", group([
      navRow("#/pano", "🧭", "Pano", "CEO görünümü: gelir motoru, darboğaz, erken uyarılar"),
      navRow("#/charts", "📈", "Grafikler", "30 gün · 13 hafta · 12 ay · Excel'e aktar"),
      navRow("#/report", "🗓️", "Haftalık rapor", "Haftanın gidişatı ve bozulan alışkanlıklar"),
    ]))}
    ${section("Aylık · ay sonu ve ayın 1'i", group([
      navRow(`#/karne/${ymOf(todayKey())}`, "🧾", "Aylık karne", "13 alan tablosu ve ölçümler"),
      navRow("#/kpi/1", "✅", "44 KPI detay", "Kategori kategori gerçekleşme"),
      navRow("#/life", "📒", "Yaşam karnesi", "13 alan · günlük ve aylık girişler"),
    ]))}
    ${section("Uzun vade", group([
      navRow("#/retro", "🔭", "Geri dönüş", "Son 12 ay: skor, derin saat, dil, kilo"),
      navRow("#/seasons", "🗓️", "12 haftalık sezonlar", "Tema, hayati hedef, 3 odak KPI"),
    ]))}
    <p class="faint" style="margin-top:14px">Raporlara her gün bakma: günlük işin Bugün ekranında. Rapor haftada bir karar vermek içindir.</p>`, { back: "#/me" }) });

  /* ---------------- Seviyeler ve görünüm ---------------- */
  R.levels = () => {
    const s = st(); const l = CEO.Ceo.level(s);
    const scores = Array.from({ length: 14 }, (_, k) => ctx.scoreOf(addDays(todayKey(), -(14 - k))).pct ?? null);
    const can = CEO.Ceo.canLevelUp(s, scores, todayKey());
    const avg = scores.filter((x) => x != null);
    const body = `<p class="muted">Modüller tutarlılıkla açılır: Seviye 1'i 7 gün, sonrakileri 14'er gün %80 ortalamayla tutunca bir üst seviye açılır. Veriler her seviyede kaydedilmeye devam eder; sadece Bugün ekranı sadeleşir.</p>
      ${section("", CEO.LEVELS.map(([n, name, desc]) => `<div class="glass card ${l === n ? "strong" : ""}"><div class="hr"><strong>${n} · ${esc(name)}</strong>${l === n ? '<span class="tag mint">şu an</span>' : l === 0 || n < l ? '<span class="tag">açık</span>' : `<button class="ghost" data-a="setLevel" data-n="${n}">Seç</button>`}</div><p class="muted">${esc(desc)}</p></div>`).join(""))}
      <p class="muted">Son 14 gün ortalaması: ${avg.length ? `%${Math.round(avg.reduce((a, b) => a + b, 0) / avg.length * 100)}` : "—"}${can ? " · seviye atlayabilirsin" : ""}</p>
      <div class="row2">${l !== 0 ? `<button class="ghost" data-a="setLevel" data-n="0">Tüm modülleri aç</button>` : ""}${l === 0 || l > 1 ? `<button class="ghost" data-a="setLevel" data-n="1">Seviye 1'e dön</button>` : ""}</div>
      ${section("Tema", card(`<div class="title-row">${logoSvg(40)}<div><strong>Akan renk</strong><p class="muted">Ton ~20 dakikada bir tur atar; 21:00–06:00 arası sıcak tonlarda kalır. Pencere arka plandayken durur.</p></div></div>
        <label class="inline-check"><input type="checkbox" data-c="hueFrozen" ${Hue.frozen ? "checked" : ""}>Rengi bu tonda sabitle</label>
        <label class="inline-check"><input type="checkbox" data-c="iconFollow" ${Hue.iconFollow ? "checked" : ""}>Pencere ve görev çubuğu simgesi de renk değiştirsin</label>
        <p class="faint">Simge 6 renkten o anki tona en yakın olanına geçer (Android ana ekran simgesiyle aynı renkler).</p>
        <button class="linkish" data-a="hueReset">Vişneye dön</button>`))}
      ${section("Adım hedefi", card(`<div class="kv"><span>Günlük adım hedefi (bu bilgisayar)</span>${numIn('data-c="stepGoal"', ctx.stepGoal(), { step: 500 })}</div>`))}`;
    return { active: "me", body: page("Seviyeler ve görünüm", `Seviye ${l || "kapalı"}`, body, { back: "#/me" }) };
  };
  A.setLevel = (el) => { const n = Number(el.dataset.n); W.setting("level", n); W.setting("levelSince", todayKey()); toast(n ? `Seviye ${n}` : "Tüm modüller açık"); };
  C.hueFrozen = (el) => { Hue.frozen = el.checked; Hue.save(); };
  C.iconFollow = (el) => { Hue.iconFollow = el.checked; Hue.save(); Hue.syncIcon(); };
  A.hueReset = () => { Hue.h = 349; Hue.save(); Hue.apply(); ctx.syncIcon?.(true); };
  C.stepGoal = (el) => { const v = toNumRaw(el.value); if (v && v > 0) { try { localStorage.setItem("gelisio_step_goal", String(Math.round(v))); } catch { /* */ } toast("Adım hedefi kaydedildi"); } };

  /* ---------------- Diğer modüller ---------------- */
  const ring = (p, size = 86, inner = "") => {
    const r = 40, c = 2 * Math.PI * r, v = Math.max(0, Math.min(1, p || 0));
    return `<svg width="${size}" height="${size}" viewBox="0 0 100 100" style="flex:0 0 auto"><circle cx="50" cy="50" r="${r}" fill="none" stroke="rgba(255,255,255,.08)" stroke-width="9"/>
      <circle cx="50" cy="50" r="${r}" fill="none" stroke="var(--mint)" stroke-width="9" stroke-linecap="round" stroke-dasharray="${(c * v).toFixed(1)} ${c.toFixed(1)}" transform="rotate(-90 50 50)"/>
      <text x="50" y="57" text-anchor="middle" font-size="24" font-weight="700" fill="var(--text)">${esc(inner)}</text></svg>`;
  };
  const V = { ctx, A, F, C, R, ui, st, lv, h: { page, section, card, navRow, group, chip, pctBar, light, pctTxt, numIn, tl, n1, ymLabel, toNum, toNumRaw, openModal, back, ring, modal } };
  for (const m of [installLife, installKpi, installCeo, installCharts, installMisc, installPlan, installHealth]) m(V);

  /* ---------------- Yönlendirme ---------------- */
  function route(a, b, c) {
    const f = R[a];
    if (!f) return null;
    const out = f(b, c);
    if (!out) return null;
    return { active: out.active, body: out.body + (MODAL ? modal(MODAL) : "") };
  }

  // change olayları (sayı/seçim girişleri)
  document.addEventListener("change", (e) => {
    const el = e.target.closest?.("[data-c]");
    if (!el) return;
    const fn = C[el.dataset.c];
    if (fn) Promise.resolve().then(() => fn(el)).catch((err) => toast(err.message || String(err)));
  });
  // modal içine tıklamak modalı kapatmasın
  document.addEventListener("click", (e) => { if (e.target.closest?.("[data-stop]") && e.target.closest("[data-a]")?.dataset.a === "closeModal") e.stopPropagation(); }, true);

  V.closeModal = () => { MODAL = null; };
  return { A, F, C, R, V, route, viewMe2, syncCard, helpers: { page, section, card, navRow, group, chip, pctBar, light, pctTxt, numIn, tl, n1, ymLabel, toNum, toNumRaw, openModal, back, ui } };
}
