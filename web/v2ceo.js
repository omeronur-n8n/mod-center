// CEO modu ekranları — Android ui/screens/Ceo.kt ile aynı: Pano, gelir motoru, haftalık toplu giriş + darboğaz,
// sezonlar, güç kartı, kardeşlik; Bugün kartları (gün modu, gelir hunisi, günün sorusu, darboğaz).
import * as LF from "./lib/life.js";
import * as KP from "./lib/kpi.js";
import { Ceo, FUNNEL, COURAGE_IDEAS, SEASON_THEMES, season as mkSeason, funnelRate } from "./lib/ceo.js";
import { ymOf, monthDates, dayOfMonth, ymLength, weekStart, addDays, trunc, one, thousands } from "./lib/dates.js";

export function installCeo(V) {
  const { ctx, A, F, C, R, ui, st } = V;
  const { S, W, esc, toast, render, todayKey, lifeInputs } = ctx;
  const { page, section, card, chip, numIn, ymLabel, toNum, toNumRaw, openModal, ring, pctTxt } = V.h;
  const fmtNum = (v) => (v === Math.trunc(v) ? thousands(v) : one(v));
  const money = (v) => `${thousands(v)} ₺`;
  const ymName = (ym) => { const t = ymLabel(ym); return t.charAt(0).toLocaleUpperCase("tr") + t.slice(1); };
  const lightC = (p) => (p == null ? "var(--text3)" : p >= 80 ? "#7DDBA3" : p >= 60 ? "var(--warning)" : "var(--critical)");
  const dot = (ok) => `<span class="light" style="background:${ok ? "#7DDBA3" : "var(--warning)"}"></span>`;
  const pastScores = (n) => Array.from({ length: n }, (_, k) => ctx.scoreOf(addDays(todayKey(), -(n - k))).pct ?? null);
  const quarterKey = (d) => `${d.slice(0, 4)}-Q${trunc((Number(d.slice(5, 7)) - 1) / 3) + 1}`;
  const setRevenue = (p) => W.setting("revenue", Ceo.revenueDoc(p));

  /* ================= PANO ================= */
  R.pano = () => {
    const t = todayKey(), ym = ymOf(t), i = lifeInputs(), s = st();
    const kr = KP.kpiReport(ym, t, i), warnings = Ceo.earlyWarnings(t, i), season = Ceo.currentSeason(s, t);
    const plan = Ceo.revenue(s), f = Ceo.funnel(i.life, monthDates(ym, t)), week = Ceo.weekDates(t, t);
    const deepH = i.sessions.filter((x) => x.kind === "deep" && week.includes(x.date)).reduce((a, x) => a + x.minutes, 0) / 60;
    const bnId = Ceo.bottleneck(s, t), bn = bnId ? KP.kpi(bnId) : null;
    const wf = Ceo.funnel(i.life, week);
    const wkTarget = trunc(S.goals.find((g) => g.quarter === quarterKey(t))?.leadMeasure?.weeklyTarget ?? 0);
    const pri = week.filter((d) => (i.days[d]?.priority || "").trim()).length;
    const sl = week.map((d) => LF.dayValue("sleep_h", d, i)).filter((x) => x != null);
    const slA = sl.length ? sl.reduce((a, b) => a + b, 0) / sl.length : null;
    const mm = i.months[ym] || {};
    const sr = mm.income > 0 && mm.saved != null ? mm.saved / mm.income * 100 : null;
    const last = i.weights[i.weights.length - 1];
    const ind = (label, value, ok) => `<div class="hr" style="padding:4px 0">${dot(ok)}<span class="grow">${esc(label)}</span><span class="muted">${esc(value)}</span></div>`;
    const rhythm = (title, sub, href) => `<div class="hr" style="padding:6px 0"><div class="grow"><strong>${esc(title)}</strong><p class="faint">${esc(sub)}</p></div><a class="linkish" href="${href}">Aç</a></div>`;
    const body = `${card(`<div class="title-row">${ring((KP.overall(kr) ?? 0) / 100, 92, `%${KP.overall(kr) ?? "—"}`)}<div><h2>44 KPI · bu ay</h2>
        ${plan.ready ? `<p class="muted" style="color:${f.amount >= plan.goal * dayOfMonth(t) / ymLength(ym) ? "var(--lavender)" : "var(--warning)"}">Ciro ${money(f.amount)} / ${money(plan.goal)}</p>` : ""}
        ${bn ? `<p class="muted" style="color:var(--warning)">Haftanın darboğazı: ${esc(bn.label)}</p>` : ""}
        ${warnings.length ? `<p class="muted" style="color:var(--critical)">${warnings.length} kategori 2 haftadır düşüyor</p>` : ""}</div></div>`, "strong")}
      <section class="section"><div class="hr"><h3 style="margin:0">10 kategori</h3><a class="linkish" href="#/kpi/1">Detay ›</a></div>
        ${card(`<div class="row2" style="gap:8px 18px">${kr.map((c) => `<div class="hr"><span class="light" style="background:${lightC(c.pct)}"></span><span class="grow muted" style="white-space:nowrap;overflow:hidden;text-overflow:ellipsis">${c.cat.emoji} ${esc(c.cat.title)}</span><strong style="color:${lightC(c.pct)}">${pctTxt(c.pct)}</strong></div>`).join("")}</div>`)}</section>
      ${warnings.length ? section("Erken uyarı", card(warnings.map(([c, v]) => `<p style="color:var(--warning)">${c.emoji} ${esc(c.title)}: %${v[0]} → %${v[1]} → %${v[2]} (3 hafta)</p>`).join(""))) : ""}
      ${section("Öncü göstergeler · bu hafta", card(ind("Derin çalışma", `${fmtNum(Math.round(deepH * 10) / 10)} / ${wkTarget} saat`, wkTarget > 0 && deepH >= wkTarget)
        + ind("Temas → görüşme → teklif", `${trunc(wf.contact)} → ${trunc(wf.meeting)} → ${trunc(wf.offer)}`, plan.ready && wf.contact >= plan.perDay(plan.contacts) * week.length)
        + ind("Tek öncelikli gün", `${pri}/${week.length}`, pri >= week.length - 1)
        + ind("Uyku ortalaması", slA == null ? "—" : `${fmtNum(Math.round(slA * 10) / 10)} saat`, slA != null && slA >= 7)))}
      ${section("Gecikmeli göstergeler · bu ay", card(ind("Ciro", plan.ready ? `${money(f.amount)} · tahmin ${money(Ceo.projection(f.amount, t))}` : "gelir motorunu kur", plan.ready && Ceo.projection(f.amount, t) >= plan.goal)
        + ind("Kapanış", `${trunc(f.close)}${plan.ready ? ` / ${trunc(plan.closes)}` : ""}`, plan.ready && f.close >= plan.closes)
        + ind("Birikim oranı", sr != null ? `%${trunc(sr)}` : "ay sonu girilir", sr != null && sr >= 20)
        + ind("Kilo", last ? `${fmtNum(last.kg)} kg · hedef ${fmtNum(i.targetKg)}` : "—", last != null && last.kg <= i.targetKg)))}
      ${section("CEO ritmi", card(rhythm("Günlük · 2 dk", "Öncelik, gelir hunisi, günün tek sorusu", "#/today") + rhythm("Haftalık · 10 dk", "Toplu KPI girişi ve darboğaz seçimi", "#/batch")
        + rhythm("Ayın 1'i · 20 dk", "Kapanış, gelir dağılımı, 3 odak KPI", "#/kpi/2") + rhythm("Çeyreklik · 1 saat", "Hayati hedef ve sezon değerlendirmesi", "#/seasons")))}
      <div class="tiles wide" style="margin-top:14px"><a class="ghost" href="#/karne/${ym}">Aylık karne</a><a class="ghost" href="#/life">Yaşam karnesi</a><a class="ghost" href="#/revenue">Gelir motoru</a><a class="ghost" href="#/charts">Grafikler</a></div>`;
    return { active: "pano", body: page("Pano", (season ? `${season.theme} · ${season.week(t)}/12. hafta` : "CEO panosu") + ` · ${ymName(ym)}`, body, { noBack: true }) };
  };

  /* ================= Bugün kartları ================= */
  V.dayModeBanner = (i) => {
    const mode = Ceo.dayMode(pastScores(7), KP.kpiDay(KP.kpi("h_enerji"), todayKey(), i));
    if (mode === "RECOVERY") return `<a class="glass card banner" href="#/habits"><h2 style="color:var(--warning)">Kurtarma modu</h2><p class="muted">Son 2 gün %50'nin altındaydı. Bugün sadece 2 dakikalık sürümler: zinciri korumak yeter.</p></a>`;
    if (mode === "LIGHT") return card(`<h2 style="color:var(--lavender)">Hafif gün</h2><p class="muted">Enerjin düşük. Alışkanlıklarda minimum sürümü seç, tek önceliği bitir, gerisini yarına bırak.</p>`, "banner good");
    if (mode === "PUSH") return `<a class="glass card banner good" href="#/scorecard"><h2 style="color:var(--lavender)">7 gündür %95+</h2><p class="muted">Bir alışkanlığı bir kademe zorlaştırma zamanı. Tıkla ve seç.</p></a>`;
    return "";
  };
  V.revenueTodayCard = (i) => {
    const plan = Ceo.revenue(st()), t = todayKey(), d = i.life[t] || {};
    const need = [plan.contacts, plan.meetings, plan.offers, plan.closes];
    return card(`<div class="hr"><h2 style="margin:0">Bugün ciroya ne yaptın</h2><a class="linkish" href="#/revenue">${plan.ready ? "Huni" : "Kur"}</a></div>
      <div class="tiles" style="grid-template-columns:repeat(4,1fr);gap:8px">${FUNNEL.map(([key, label], k) => {
        const v = d[key] ?? 0, target = plan.ready ? plan.perDay(need[k]) : 0;
        return `<div class="glass" style="padding:10px;text-align:center;display:grid;gap:4px"><strong style="font-size:18px;color:${target > 0 && v >= target ? "var(--lavender)" : "var(--text)"}">${trunc(v)}${target > 0 ? `/${trunc(target)}` : ""}</strong>
          <span class="faint">${label}</span><div class="hr" style="justify-content:center;gap:6px"><button class="tick" data-a="revStep" data-k="${key}" data-v="${v}" data-d="-1">−</button><button class="tick" data-a="revStep" data-k="${key}" data-v="${v}" data-d="1">+</button></div></div>`;
      }).join("")}</div>
      ${(d.rev_close ?? 0) > 0 ? `<div class="kv"><span class="muted">Bugün kapanan tutar (₺)</span>${numIn(`data-c="revAmount"`, d.rev_amount)}</div>` : ""}`);
  };
  A.revStep = (el) => { const v = Math.max(0, Number(el.dataset.v) + Number(el.dataset.d)); W.setLife(todayKey(), el.dataset.k, v > 0 ? v : null); };
  C.revAmount = (el) => W.setLife(todayKey(), "rev_amount", toNum(el.value));
  V.questionCard = (i) => {
    const t = todayKey(), k = Ceo.questionOfDay(t, i);
    if (!k) return "";
    const key = KP.kkey(k.id);
    return card(`<p class="eyebrow">Günün tek sorusu</p><h2>${esc((k.hint || k.label) + (k.type === "SCORE" ? "" : "?"))}</h2>
      <p class="faint">${esc(KP.KPI_CATS.find((c) => c.n === k.cat).title)} · ${esc(k.label)}</p>
      ${k.type === "SCORE" ? `<div class="scale">${Array.from({ length: 10 }, (_, n) => `<button data-a="kpiTick" data-d="${t}" data-k="${key}" data-v="${n + 1}">${n + 1}</button>`).join("")}</div>`
        : `<div class="chips"><button class="tick" data-a="kpiTick" data-d="${t}" data-k="${key}" data-v="1">Evet</button><button class="tick" data-a="kpiTick" data-d="${t}" data-k="${key}" data-v="0">Hayır</button></div>`}`);
  };
  V.bottleneckCard = (i) => {
    const t = todayKey(), id = Ceo.bottleneck(st(), t), k = id ? KP.kpi(id) : null;
    if (!k) return "";
    const v = KP.kpiDay(k, t, i);
    return card(`<p class="eyebrow" style="color:var(--warning)">Haftanın darboğazı</p><div class="hr"><h2 style="margin:0">${esc(k.label)}</h2>
      ${k.type === "TICK" ? `<button class="tick ${(v ?? 0) > 0 ? "on" : ""}" data-a="kpiTick" data-d="${t}" data-k="${KP.kkey(k.id)}" data-v="${(v ?? 0) > 0 ? 0 : 1}">${(v ?? 0) > 0 ? "✓ Bugün yaptım" : "Bugün yap"}</button>` : `<a class="linkish" href="#/kpi/0">Puanla</a>`}</div>
      <p class="muted">${esc(k.hint)}</p>`);
  };

  /* ================= Gelir motoru ================= */
  R.revenue = () => {
    const s = st(), plan = Ceo.revenue(s), t = todayKey(), ym = ymOf(t), f = Ceo.funnel(S.life, monthDates(ym, t));
    const rate = (label, key, v) => `<div class="hr"><span class="grow">${label}</span><button class="tick" data-a="revRate" data-k="${key}" data-v="${v}" data-d="-5">−</button><strong style="width:52px;text-align:center">%${trunc(v)}</strong><button class="tick" data-a="revRate" data-k="${key}" data-v="${v}" data-d="5">+</button></div>`;
    let tail = "";
    if (plan.ready) {
      const need = [plan.contacts, plan.meetings, plan.offers, plan.closes], got = [f.contact, f.meeting, f.offer, f.close];
      const r = (a, b) => { const x = funnelRate(a, b); return x == null ? "—" : `%${trunc(x)}`; };
      const weak = [["Temas → görüşme", funnelRate(f.contact, f.meeting), plan.cm], ["Görüşme → teklif", funnelRate(f.meeting, f.offer), plan.mo], ["Teklif → kapanış", funnelRate(f.offer, f.close), plan.oc]]
        .filter((x) => x[1] != null && x[1] < x[2]).sort((a, b) => a[1] / a[2] - b[1] / b[2])[0];
      const proj = Ceo.projection(f.amount, t);
      tail = section(`Gereken huni · ${ymName(ym)}`, card(`<table class="tbl"><thead><tr><th></th><th class="r">Ay</th><th class="r">Gün</th><th class="r">Gerçek</th></tr></thead><tbody>
          ${FUNNEL.map(([, label], k) => `<tr><td>${label}</td><td class="r">${trunc(need[k])}</td><td class="r" style="color:var(--lavender)">${trunc(plan.perDay(need[k]))}</td><td class="r" style="color:${got[k] >= need[k] * dayOfMonth(t) / ymLength(ym) ? "var(--lavender)" : "var(--warning)"}">${trunc(got[k])}</td></tr>`).join("")}</tbody></table>`))
        + section("Gerçek oranlar ve tahmin", card(`<p>Temas → görüşme ${r(f.contact, f.meeting)} (plan %${trunc(plan.cm)}) · görüşme → teklif ${r(f.meeting, f.offer)} (plan %${trunc(plan.mo)}) · teklif → kapanış ${r(f.offer, f.close)} (plan %${trunc(plan.oc)})</p>
          <h2 style="color:${proj >= plan.goal ? "var(--lavender)" : "var(--warning)"}">Bu ay ${money(f.amount)} · ay sonu tahmini ${money(proj)} · hedef ${money(plan.goal)}</h2>
          ${weak ? `<p class="muted" style="color:var(--warning)">Darboğaz: ${weak[0]}. Önce bu aşamayı düzelt; temas sayısını artırmak sızıntıyı büyütür.</p>` : ""}
          <p class="faint">Oranlar her aşamada en az 5 kayıt olunca anlamlı olur.</p>`));
    }
    const body = card(`<h2>Aylık ciro hedefinden geriye</h2><p class="muted">Hedef ve oranları gir; günlük temas, görüşme ve teklif sayın hesaplanır.</p>
        <div class="kv"><span>Aylık ciro hedefi (₺)</span>${numIn('data-c="revNum" data-k="goal"', plan.goal > 0 ? plan.goal : "")}</div>
        <div class="kv"><span>Ortalama satış tutarı (₺)</span>${numIn('data-c="revNum" data-k="avgDeal"', plan.avgDeal > 0 ? plan.avgDeal : "")}</div>
        ${rate("Temas → görüşme", "cm", plan.cm)}${rate("Görüşme → teklif", "mo", plan.mo)}${rate("Teklif → kapanış", "oc", plan.oc)}
        <div class="hr"><span class="grow">Aylık iş günü</span><button class="tick" data-a="revDays" data-d="-1">−</button><strong style="width:52px;text-align:center">${plan.workDays}</strong><button class="tick" data-a="revDays" data-d="1">+</button></div>`, "strong")
      + tail + `<a class="ghost block" href="#/today" style="margin-top:14px">Bugünkü huni girişi: Bugün sekmesi</a>`;
    return { active: "work", body: page("Gelir motoru", ymName(ym), body, { back: "#/week" }) };
  };
  C.revNum = (el) => { const p = Ceo.revenue(st()); p[el.dataset.k] = toNum(el.value) ?? 0; setRevenue(p); };
  A.revRate = (el) => { const p = Ceo.revenue(st()); p[el.dataset.k] = Math.max(1, Math.min(100, Number(el.dataset.v) + Number(el.dataset.d))); setRevenue(p); };
  A.revDays = (el) => { const p = Ceo.revenue(st()); p.workDays = Math.max(1, Math.min(31, p.workDays + Number(el.dataset.d))); setRevenue(p); };

  /* ================= Haftalık toplu giriş ================= */
  R.batch = () => {
    const t = todayKey(); ui.batchBack ??= 0;
    const ref = addDays(t, -7 * ui.batchBack), dates = Ceo.weekDates(ref, t), i = lifeInputs(), s = st();
    const ticks = KP.KPIS.filter((k) => k.type === "TICK");
    const cands = Ceo.bottleneckCandidates(t, i), bn = Ceo.bottleneck(s, t);
    const dm = (d) => `${Number(d.slice(8))}.${Number(d.slice(5, 7))}`;
    const body = `<div class="chips">${chip("Bu hafta", ui.batchBack === 0, 'data-a="batchBack" data-v="0"')}${chip("Geçen hafta", ui.batchBack === 1, 'data-a="batchBack" data-v="1"')}</div>
      <p class="muted" style="margin-top:10px">Her KPI için "bu hafta kaç gün?" seç. Elle işaretlediğin günlere dokunulmaz; otomatik dolanlar sayılır.</p>
      ${KP.KPI_CATS.map((c) => { const ks = ticks.filter((k) => k.cat === c.n); if (!ks.length) return "";
        return section(`${c.emoji} ${c.title}`, card(ks.map((k) => { const yes = Ceo.weekYes(k, dates, i);
          return `<div class="stack" style="gap:6px"><strong>${esc(k.label)}</strong><div class="scale">${Array.from({ length: dates.length + 1 }, (_, v) => `<button class="${yes === v ? "on" : ""}" data-a="batchSet" data-id="${k.id}" data-v="${v}">${v}</button>`).join("")}</div></div>`; }).join('<div class="divider" style="margin:0"></div>'))); }).join("")}
      ${ui.batchBack === 0 ? section("Haftanın darboğazı", card(`<p class="muted">Bu haftanın en zayıf 5 günlük KPI'ı. Birini seç: hafta boyunca Bugün ekranında öne çıkar.</p>
        ${cands.map(([k, p]) => `<div class="hr"><span class="grow">${esc(k.label)} · %${p}</span>${chip(bn === k.id ? "Seçili" : "Seç", bn === k.id, `data-a="bnSet" data-id="${k.id}"`)}</div>`).join("") || `<p class="faint">Bu hafta henüz veri yok.</p>`}`)) : ""}`;
    return { active: "pano", body: page("Haftalık toplu giriş", `${dm(dates[0])} – ${dm(dates[dates.length - 1])} · ${dates.length} gün`, body, { back: "#/pano" }) };
  };
  A.batchBack = (el) => { ui.batchBack = Number(el.dataset.v); render(); };
  A.batchSet = (el) => {
    const t = todayKey(), dates = Ceo.weekDates(addDays(t, -7 * (ui.batchBack || 0)), t), k = KP.kpi(el.dataset.id);
    const out = Ceo.applyWeekCount(k, Number(el.dataset.v), dates, lifeInputs());
    for (const [d, x] of Object.entries(out)) W.setLife(d, KP.kkey(k.id), x);
  };
  A.bnSet = (el) => { const s = st(), cur = Ceo.bottleneck(s, todayKey()); W.setting("bottleneck", Ceo.bottleneckDoc(s, todayKey(), cur === el.dataset.id ? null : el.dataset.id)); };

  /* ================= Sezonlar ================= */
  R.seasons = () => {
    const s = st(), t = todayKey(), all = Ceo.seasons(s), cur = [...all].reverse().find((x) => x.contains(t));
    const dmy = (d) => `${Number(d.slice(8))}.${Number(d.slice(5, 7))}.${d.slice(0, 4)}`;
    const body = `<p class="muted">Yıl 4 sezona bölünür. Her sezonun tek teması, hayati hedefi ve 3 odak KPI'ı olur; sonunda değerlendirilir.</p>
      ${!cur ? `<button class="primary block" data-a="seasonEdit" data-start="${weekStart(t)}" style="margin-top:12px">Sezon başlat</button>` : ""}
      ${[...all].reverse().map((x) => `<button class="glass card ${x === cur ? "strong" : ""}" style="text-align:left;margin-top:12px;width:100%" data-a="seasonEdit" data-id="${esc(x.id)}">
        <div class="hr"><h2 style="margin:0">${esc(x.theme)}</h2><span class="tag ${x === cur ? "lav" : ""}">${x === cur ? `${x.week(t)}/12` : x.end < t ? "bitti" : "gelecek"}</span></div>
        <p class="faint">${dmy(x.start)} – ${dmy(x.end)}</p>${x.goal ? `<p>Hayati hedef: ${esc(x.goal)}</p>` : ""}
        ${x.kpis.length ? `<p class="muted">Odak: ${x.kpis.map((id) => esc(KP.kpi(id)?.label || id)).join(" · ")}</p>` : ""}
        ${x.review ? `<p class="muted">Değerlendirme: ${esc(x.review)}</p>` : ""}${x === cur && x.week(t) >= 12 && !x.review ? `<p style="color:var(--warning)">Sezon bitiyor: değerlendirmeyi yaz.</p>` : ""}</button>`).join("")}
      ${cur && !all.some((x) => x.start > t) ? `<button class="ghost block" data-a="seasonEdit" data-start="${addDays(cur.end, 1)}" style="margin-top:12px">Sonraki sezonu planla</button>` : ""}`;
    return { active: "pano", body: page("12 haftalık sezonlar", cur ? `${cur.theme} · ${cur.week(t)}/12. hafta` : "Aktif sezon yok", body, { back: "#/pano" }) };
  };
  A.seasonEdit = (el) => {
    const all = Ceo.seasons(st());
    const x = el.dataset.id ? all.find((z) => z.id === el.dataset.id) : { id: String(Date.now()), start: el.dataset.start, theme: SEASON_THEMES[0], goal: "", kpis: [], review: "" };
    ui.seasonKpis = [...x.kpis];
    openModal(`<form data-f="season" class="stack"><h2>Sezon</h2><input type="hidden" name="id" value="${esc(x.id)}">
      <div class="chips">${SEASON_THEMES.map((th) => `<button type="button" class="chip" data-a="seasonTheme" data-v="${esc(th)}">${esc(th)}</button>`).join("")}</div>
      <label class="field">Tema<input name="theme" id="seasonTheme" maxlength="40" value="${esc(x.theme)}"></label>
      <label class="field">Hayati hedef<textarea name="goal" maxlength="160">${esc(x.goal)}</textarea></label>
      <label class="field">Başlangıç (Pazartesiye çekilir)<input type="date" name="start" value="${x.start}"></label>
      <div class="field">3 odak KPI<div class="chips" style="max-height:220px;overflow:auto">${KP.KPIS.map((k) => `<label class="chip" style="cursor:pointer"><input type="checkbox" name="kpis" value="${k.id}" ${x.kpis.includes(k.id) ? "checked" : ""} hidden>${esc(k.label)}</label>`).join("")}</div></div>
      <label class="field">Sezon sonu değerlendirme<textarea name="review" maxlength="400">${esc(x.review)}</textarea></label>
      <div class="row2"><button type="button" class="ghost" data-a="closeModal">Vazgeç</button><button class="primary">Kaydet</button></div>
      ${all.some((z) => z.id === x.id) ? `<button type="button" class="linkish" style="color:var(--critical)" data-a="seasonDelete" data-id="${esc(x.id)}">Sezonu sil</button>` : ""}</form>`);
  };
  A.seasonTheme = (el) => { const inp = document.getElementById("seasonTheme"); if (inp) inp.value = el.dataset.v; };
  F.season = (fd) => {
    const all = Ceo.seasons(st()), t = todayKey(), id = fd.get("id");
    const kpis = fd.getAll("kpis").slice(0, 3);
    const start = fd.get("start") ? weekStart(fd.get("start")) : weekStart(t);
    const ns = mkSeason({ id, start, theme: String(fd.get("theme") || "").trim() || "Sezon", goal: String(fd.get("goal") || "").trim(), kpis, review: String(fd.get("review") || "").trim() });
    W.setting("seasons", Ceo.seasonsDoc([...all.filter((z) => z.id !== id), ns]));
    if (ns.contains(t) && kpis.length) W.setting("kpiFocus", { ...KP.Kpi.focus(st()), [ymOf(t)]: kpis });
    V.closeModal(); render();
  };
  A.seasonDelete = (el) => { if (!confirm("Bu sezon silinsin mi?")) return; W.setting("seasons", Ceo.seasonsDoc(Ceo.seasons(st()).filter((z) => z.id !== el.dataset.id))); V.closeModal(); render(); };
  // Seçili KPI çiplerini görünür yap
  document.addEventListener("change", (e) => { const cb = e.target; if (cb?.name === "kpis" && cb.closest("label.chip")) cb.closest("label.chip").classList.toggle("on", cb.checked); });

  /* ================= Güç kartı ================= */
  R.strength = () => {
    const s = st(), t = todayKey(), names = Ceo.strengthNames(s);
    const body = card(`<p class="muted" style="color:var(--warning)">Hedefleri ve sınırları doktorunla belirle; seans günlerinde zorlama. Haftanın en iyi değeri kaydedilir.</p>`)
      + names.map(([name, unit], idx) => {
        const key = `str_${idx}`, weeks = Ceo.strengthWeeks(idx, t, S.life), cur = S.life[t]?.[key];
        const vals = weeks.map((w) => w[1]).filter((x) => x != null), best = vals.length ? Math.max(...vals) : null, mx = best && best > 0 ? best : 1;
        const step = unit === "sn" ? 5 : 1;
        return section("", card(`<div class="hr"><div class="grow"><h2>${esc(name)}</h2><p class="muted">Bugün ${cur != null ? fmtNum(cur) : "—"} ${esc(unit)} · en iyi ${best != null ? fmtNum(best) : "—"}</p></div>
          <button class="tick" data-a="strStep" data-k="${key}" data-v="${cur ?? 0}" data-d="${-step}">−</button><strong style="width:44px;text-align:center">${cur != null ? fmtNum(cur) : "0"}</strong><button class="tick" data-a="strStep" data-k="${key}" data-v="${cur ?? 0}" data-d="${step}">+</button></div>
          <div style="display:flex;align-items:flex-end;gap:6px;height:54px">${weeks.map(([, v]) => `<div style="flex:1;height:${Math.max(3, 50 * ((v ?? 0) / mx))}px;border-radius:4px;background:${v == null ? "rgba(255,255,255,.08)" : "var(--mint)"};opacity:${v == null ? 1 : 0.75}"></div>`).join("")}</div>
          <p class="faint">Son 8 hafta</p>`));
      }).join("")
      + `<button class="linkish" data-a="strEditToggle" style="margin-top:10px">${ui.strEdit ? "Tamam" : "Hareketleri değiştir"}</button>`
      + (ui.strEdit ? card(names.map(([n, u], idx) => `<div class="hr"><input value="${esc(n)}" maxlength="24" data-c="strName" data-i="${idx}"><button class="chip" data-a="strUnit" data-i="${idx}">${esc(u)}</button></div>`).join("")) : "");
    return { active: "body", body: page("Güç kartı", "Her hafta biraz daha güçlü", body, { back: "#/bodytab" }) };
  };
  A.strStep = (el) => { const v = Math.max(0, Number(el.dataset.v) + Number(el.dataset.d)); W.setLife(todayKey(), el.dataset.k, v > 0 ? v : null); };
  A.strEditToggle = () => { ui.strEdit = !ui.strEdit; render(); };
  C.strName = (el) => { const l = Ceo.strengthNames(st()).map((p, j) => (j === Number(el.dataset.i) ? [el.value.slice(0, 24), p[1]] : p)); W.setting("strength", Ceo.strengthDoc(l)); };
  A.strUnit = (el) => { const l = Ceo.strengthNames(st()).map((p, j) => (j === Number(el.dataset.i) ? [p[0], p[1] === "sn" ? "tekrar" : "sn"] : p)); W.setting("strength", Ceo.strengthDoc(l)); };

  /* ================= Kardeşlik ve karakter ================= */
  R.brotherhood = () => {
    const s = st(), t = todayKey(), courage = Ceo.weekly(s, "courage", t), roles = Ceo.weekly(s, "roleLoad", t), bros = Ceo.brothers(s), i = lifeInputs();
    const sc = pastScores(7).filter((x) => x != null), avg = sc.length ? trunc(sc.reduce((a, b) => a + b, 0) / sc.length * 100) : null;
    const kr = KP.kpiReport(ymOf(t), t, i);
    const task = typeof courage.task === "string" ? courage.task : "";
    const msg = `Gelisio haftalık · ${S.profile.futureSelf || "o kişi"}\nSon 7 gün skor: %${avg ?? "—"} · 44 KPI bu ay: %${KP.overall(kr) ?? "—"}\n${task ? `Cesaret görevi: ${task} ${courage.done === true ? "✅" : "⏳"}\n` : ""}Senin haftan nasıl geçti?`;
    ui.broMsg = msg;
    const body = section("Bu haftanın cesaret görevi", card(`<p class="muted">Korktuğun ve ertelediğin tek şey. Haftada bir.</p>
        <textarea data-c="courageTask" maxlength="160" placeholder="Örn. ertelediğim müşteriyi ara">${esc(task)}</textarea>
        <div class="chips">${COURAGE_IDEAS.slice(0, 4).map((x) => `<button class="chip" data-a="courageIdea" data-v="${esc(x)}">${esc(x)}</button>`).join("")}</div>
        <label class="inline-check"><input type="checkbox" data-c="courageDone" ${courage.done === true ? "checked" : ""}>Yaptım</label>`))
      + section("Rol başına taşıdığım yük", card((S.profile.roles || []).length ? S.profile.roles.map((r) => `<label class="field">${esc(r)}<input data-c="roleLoad" data-r="${esc(r)}" maxlength="140" value="${esc(typeof roles[r] === "string" ? roles[r] : "")}" placeholder="Bu hafta bu rolde kimi taşıdın, neyi üstlendin?"></label>`).join("") : `<p class="muted">Önce rollerini yaz (Ben → Roller).</p>`))
      + section("Kardeşlik grubu", card(`<p class="muted">2–3 kişi. Haftalık skorunu ve cesaret görevini onlara gönder; onlar da sana.</p>
        <form data-f="brothers" class="stack">${[0, 1, 2].map((k) => `<div class="row2"><input name="n${k}" maxlength="30" placeholder="Ad" value="${esc(bros[k]?.name || "")}"><input name="p${k}" maxlength="16" placeholder="Telefon" value="${esc(bros[k]?.phone || "")}"></div>`).join("")}<button class="ghost">Kaydet</button></form>
        <pre class="muted" style="white-space:pre-wrap;font:inherit;background:rgba(255,255,255,.04);padding:10px;border-radius:12px">${esc(msg)}</pre>
        <button class="ghost block" data-a="broCopy">Mesajı kopyala</button>
        ${bros.map((b) => { const num = b.phone.replace(/\D/g, "").replace(/^0/, "90"); return num ? `<a class="ghost block" target="_blank" rel="noopener" href="https://wa.me/${num}?text=${encodeURIComponent(msg)}">${esc(b.name)}'e WhatsApp'tan gönder</a>` : ""; }).join("")}
        ${!bros.length ? `<p class="faint">En az bir kişi ekle.</p>` : ""}`))
      + section("Güç", `<a class="ghost block" href="#/strength">Güç kartı</a>`);
    return { active: "me", body: page("Kardeşlik ve karakter", "Cesaret · sorumluluk · akranlar", body, { back: "#/me" }) };
  };
  const setWeekly = (key, value) => W.setting(key, Ceo.weeklyDoc(st(), key, todayKey(), value));
  C.courageTask = (el) => setWeekly("courage", { ...Ceo.weekly(st(), "courage", todayKey()), task: el.value.slice(0, 160) });
  A.courageIdea = (el) => setWeekly("courage", { ...Ceo.weekly(st(), "courage", todayKey()), task: el.dataset.v });
  C.courageDone = (el) => setWeekly("courage", { ...Ceo.weekly(st(), "courage", todayKey()), done: el.checked });
  C.roleLoad = (el) => setWeekly("roleLoad", { ...Ceo.weekly(st(), "roleLoad", todayKey()), [el.dataset.r]: el.value.slice(0, 140) });
  F.brothers = (fd) => { const l = [0, 1, 2].map((k) => ({ name: String(fd.get(`n${k}`) || "").trim(), phone: String(fd.get(`p${k}`) || "").replace(/[^\d+]/g, "") })).filter((b) => b.name); W.setting("brothers", l); toast("Kaydedildi"); };
  A.broCopy = async () => { await navigator.clipboard.writeText(ui.broMsg || ""); toast("Mesaj panoya kopyalandı"); };
}
