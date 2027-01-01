// Kalan 2.x ekranları — Android ile aynı içerik: Misyon, Roller, Değerler, Felsefe, Bildirimler, Motivasyon, Hakkında,
// Karar günlüğü, Skor kartı, Geri dönüş, Osmanlıca, Odak (hayati hedef + skor cetveli), Derin bloklar, Seanslar,
// Kelime kartları + tekrar + konuşma pratiği, Sadece başla.
import { CONTEXTS, PRINCIPLES } from "./lib/principles.js";
import { LETTERS, WORDS } from "./lib/ottoman.js";
import { ymOf, ymAdd, addDays, weekStart, weekKey, monthDates, diffDays, parse, trunc, one, lastMonths } from "./lib/dates.js";

const PHIL = [["monastic", "Keşiş", "Derin işi neredeyse tek iş yap; sığ işleri en aza indir."], ["bimodal", "Çift modlu", "Belirli günleri ya da haftaları tamamen derin işe ayır."],
  ["rhythmic", "Ritmik", "Her gün aynı saatte, sabit bir derin blok."], ["journalistic", "Gazeteci", "Boşluk buldukça hızla derin moda geç (deneyim ister)."]];
const DAYS = ["Pzt", "Sal", "Çar", "Per", "Cum", "Cmt", "Paz"];
export const RULES = `rules_version = '2';
service cloud.firestore {
  match /databases/{database}/documents {
    match /users/{uid}/{document=**} {
      allow read, write: if request.auth != null && request.auth.uid == uid;
    }
  }
}`;

export function installMisc(V) {
  const { ctx, A, F, C, R, ui } = V;
  const { S, W, esc, toast, render, todayKey } = ctx;
  const { page, section, card, chip, numIn, toNumRaw, openModal, ring } = V.h;
  const P = () => S.profile;
  const saveProfile = (patch) => ctx.saveProfile(patch);
  const list = (items, attr, ph, max) => card(`${items.length ? items.map((x, k) => `<div class="hr"><span>${esc(x)}</span><button class="linkish" data-a="${attr}Del" data-i="${k}">Sil</button></div>`).join("") : `<p class="muted">Henüz yok.</p>`}
    ${!max || items.length < max ? `<form data-f="${attr}Add" class="hr"><input name="v" maxlength="60" placeholder="${esc(ph)}"><button class="ghost">Ekle</button></form>` : `<p class="faint">En fazla ${max}.</p>`}`);

  /* ---------------- Misyon, roller, değerler, felsefe ---------------- */
  R.mission = () => ({ active: "me", body: page("Misyon", "Kişisel misyon bildirgesi", card(`<h2>Sonu düşünerek başla</h2><p class="muted">Kim olmak, ne yapmak istiyorsun ve hangi ilkelere göre? Kısa olsun; Pazar planında her hafta okunur.</p>
    <form data-f="mission" class="stack"><textarea name="m" maxlength="800" placeholder="İnsanlara ve işletmelere…" style="min-height:180px">${esc(P().mission)}</textarea><button class="primary block">Kaydet</button></form>`), { back: "#/me" }) });
  F.mission = async (fd) => { await saveProfile({ mission: String(fd.get("m") || "").trim() }); toast("Misyon kaydedildi"); location.hash = "#/me"; };
  R.roles = () => ({ active: "me", body: page("Roller", `${(P().roles || []).length}/7`, `<p class="muted">Haftalık plan rollere göre yapılır. En fazla 7: girişimci, eş, arkadaş, sporcu…</p>${list(P().roles || [], "role", "Girişimci", 7)}`, { back: "#/me" }) });
  F.roleAdd = (fd) => { const v = String(fd.get("v") || "").trim(); if (v) saveProfile({ roles: [...(P().roles || []), v].slice(0, 7) }); };
  A.roleDel = (el) => saveProfile({ roles: (P().roles || []).filter((_, k) => k !== Number(el.dataset.i)) });
  R.values = () => ({ active: "me", body: page("Değerler", "Mücadeleni seç", `<p class="muted">Gerçeğe dayalı, sosyal açıdan yapıcı, kontrol edilebilir. Hedef ve alışkanlık açarken bu üç soru sorulur.</p>${list(P().values || [], "value", "Dürüstlük")}`, { back: "#/me" }) });
  F.valueAdd = (fd) => { const v = String(fd.get("v") || "").trim(); if (v) saveProfile({ values: [...(P().values || []), v] }); };
  A.valueDel = (el) => saveProfile({ values: (P().values || []).filter((_, k) => k !== Number(el.dataset.i)) });
  R.philosophy = () => ({ active: "me", body: page("Çalışma felsefesi", "Derin işi takvime nasıl yerleştirirsin", PHIL.map(([k, l, d]) => `<button class="glass card ${P().workPhilosophy === k ? "strong" : ""}" style="width:100%;text-align:left;margin-top:10px" data-a="setPhil" data-k="${k}"><div class="hr"><h2 style="margin:0">${l}</h2>${P().workPhilosophy === k ? '<span class="tag mint">seçili</span>' : ""}</div><p class="muted">${d}</p></button>`).join(""), { back: "#/me" }) });
  A.setPhil = (el) => saveProfile({ workPhilosophy: el.dataset.k });

  /* ---------------- Bildirimler, motivasyon, hakkında ---------------- */
  R.notifications = () => ({ active: "me", body: page("Bildirimler", "Yoğunluk, sessiz saatler, seans günleri", ctx.viewNotifications(), { back: "#/me" }) });
  R.quotes = () => {
    ui.qctx ||= "morning";
    const custom = (S.quotes || []).filter((q) => (q.context || "morning") === ui.qctx);
    const def = PRINCIPLES.filter((p) => p.context === ui.qctx);
    const body = `<p class="muted">Kitaplardan alıntı yok: her cümle bir ilkenin kendi ifademizle hâli ve "İlke: kitap" etiketiyle durur.</p>
      <div class="chips" style="margin-top:10px">${CONTEXTS.map(([k, l]) => chip(l, ui.qctx === k, `data-a="qctx" data-k="${k}"`)).join("")}</div>
      ${section("", card(def.map((p) => `<div><p>${esc(p.text)}</p><p class="faint" style="color:var(--lavender)">İlke: ${esc(p.source)}</p></div>`).join('<div class="divider" style="margin:0"></div>')
        + custom.map((q) => `<div class="divider" style="margin:0"></div><div class="hr"><div><p>${esc(q.text)}</p><p class="faint" style="color:var(--mint)">Kendi cümlen</p></div><button class="linkish" data-a="quoteDel" data-id="${q.id}">Sil</button></div>`).join("")
        + `<p class="faint">Havuz: ${def.length + custom.length} cümle</p>`))}
      <form data-f="quoteAdd" class="glass card" style="margin-top:12px"><textarea name="t" maxlength="240" placeholder="Kendi cümlen"></textarea><button class="primary block">${esc(CONTEXTS.find((c) => c[0] === ui.qctx)[1])} için cümle ekle</button></form>`;
    return { active: "me", body: page("Motivasyon cümleleri", "Bağlama göre, 14 gün tekrarsız", body, { back: "#/me" }) };
  };
  A.qctx = (el) => { ui.qctx = el.dataset.k; render(); };
  F.quoteAdd = (fd) => { const t = String(fd.get("t") || "").trim(); if (!t) return; ctx.saveDoc("quotes", { context: ui.qctx, text: t }); toast("Cümle eklendi"); };
  A.quoteDel = (el) => ctx.removeDoc("quotes", el.dataset.id);
  R.about = () => ({ active: "me", body: page("Hakkında", "", card(`<h1>Gelisio</h1><p class="muted">Sürüm ${esc(ctx.version)} · masaüstü · kişisel araç</p><p>Kimlik → hedef → haftalık plan → günlük alışkanlık → derin çalışma → gözden geçirme.</p>`, "strong")
    + section("Atıflar", card(`<p>Inter yazı tipi · SIL Open Font License</p><p class="muted">İlkeler: Atomik Alışkanlıklar, Etkili İnsanların 7 Alışkanlığı, Pürdikkat, Dijital Minimalizm, Kafaya Takmama Sanatı. Uygulamada kitap metni yok; yalnızca yöntem.</p>`))
    + section("Firestore kuralları", card(`<div class="hr"><p class="muted">Firebase konsolu → Firestore → Kurallar sekmesine yapıştır, Yayınla.</p><button class="ghost" data-a="copyRules">Kopyala</button></div><pre class="faint" style="white-space:pre-wrap;font-family:ui-monospace,monospace">${esc(RULES)}</pre><span class="tag mint">Veriler: users/{uid} altında, yalnızca sana açık</span>`)), { back: "#/me" }) });
  A.copyRules = async () => { await navigator.clipboard.writeText(RULES); toast("Kopyalandı"); };

  /* ---------------- Karar günlüğü ---------------- */
  R.decisions = () => {
    const t = todayKey(), ds = S.decisions || [];
    const closed = ds.filter((d) => d.outcome), open = ds.filter((d) => !d.outcome);
    const good = closed.filter((d) => d.outcome === "good").length;
    ui.decDays ||= 30;
    const em = (o) => (o === "good" ? "✓" : o === "bad" ? "✗" : "≈");
    const body = `${closed.length >= 3 ? card(`<h1>İsabet: %${trunc(good * 100 / closed.length)}</h1><p class="muted">${closed.length} karardan ${good} tanesi beklendiği gibi ya da daha iyi sonuçlandı.</p>`) : ""}
      <form data-f="decision" class="glass card" style="margin-top:12px"><label class="field">Karar<input name="title" maxlength="120" required placeholder="ör. Fiyatı 230.000 TL'ye çıkarıyorum"></label>
        <label class="field">Neden? (hangi bilgiyle)<textarea name="why"></textarea></label><label class="field">Ne olmasını bekliyorsun?<textarea name="expect"></textarea></label>
        <p class="muted">Ne zaman gözden geçirilsin</p><div class="chips">${[7, 30, 90, 180].map((d) => chip(d < 30 ? `${d} gün` : `${d / 30} ay`, ui.decDays === d, `type="button" data-a="decDays" data-d="${d}"`)).join("")}</div>
        <button class="primary block">Kaydet</button></form>
      ${open.length ? section("Açık kararlar", open.map((d) => { const due = d.reviewAt <= t; return `<button class="glass card ${due ? "strong" : ""}" style="width:100%;text-align:left" data-a="decReview" data-id="${d.id}"><h2>${esc(d.title)}</h2>${d.expect ? `<p class="muted">Beklenti: ${esc(d.expect)}</p>` : ""}<p class="faint" style="color:${due ? "var(--mint)" : ""}">${due ? "Gözden geçirme zamanı geldi · tıkla" : `${ctx.fmtShort(d.date)} · gözden geçirme ${ctx.fmtShort(d.reviewAt)}`}</p></button>`; }).join("")) : ""}
      ${closed.length ? section("Sonuçlananlar", closed.map((d) => `<button class="glass item" style="width:100%;text-align:left" data-a="decReview" data-id="${d.id}"><span style="font-size:22px">${em(d.outcome)}</span><div class="grow"><strong>${esc(d.title)}</strong>${d.lesson ? `<p class="muted">Ders: ${esc(d.lesson)}</p>` : ""}</div></button>`).join("")) : ""}`;
    return { active: "me", body: page("Karar günlüğü", "Beklentini yaz, sonucu karşılaştır, örüntüyü gör", body, { back: "#/me" }) };
  };
  A.decDays = (el) => { ui.decDays = Number(el.dataset.d); render(); };
  F.decision = (fd) => { const title = String(fd.get("title") || "").trim(); if (!title) return;
    ctx.saveDoc("decisions", { date: todayKey(), title, why: String(fd.get("why") || "").trim(), expect: String(fd.get("expect") || "").trim(), reviewAt: addDays(todayKey(), ui.decDays || 30), outcome: "", lesson: "" });
    toast(`Karar kaydedildi; ${ui.decDays || 30} gün sonra soracağım`); };
  A.decReview = (el) => { const d = S.decisions.find((x) => x.id === el.dataset.id); if (!d) return;
    openModal(`<form data-f="decOutcome" class="stack"><h2>${esc(d.title)}</h2><input type="hidden" name="id" value="${d.id}">${d.why ? `<p class="muted">Neden: ${esc(d.why)}</p>` : ""}${d.expect ? `<p class="muted">Beklenti: ${esc(d.expect)}</p>` : ""}
      <div class="checks">${[["good", "✓ İyi"], ["mixed", "≈ Karışık"], ["bad", "✗ Kötü"]].map(([k, l]) => `<label><input type="radio" name="o" value="${k}" ${d.outcome === k ? "checked" : ""}>${l}</label>`).join("")}</div>
      <label class="field">Ders / ilke<textarea name="lesson">${esc(d.lesson)}</textarea></label>
      <div class="row2"><button type="button" class="ghost" data-a="decDelete" data-id="${d.id}">Sil</button><button class="primary">Kaydet</button></div></form>`); };
  F.decOutcome = (fd) => { const d = S.decisions.find((x) => x.id === fd.get("id")); if (!d) return; ctx.saveDoc("decisions", { ...d, outcome: String(fd.get("o") || ""), lesson: String(fd.get("lesson") || "").trim() }); V.closeModal(); render(); };
  A.decDelete = (el) => { if (!confirm("Karar silinsin mi?")) return; ctx.removeDoc("decisions", el.dataset.id); V.closeModal(); render(); };

  /* ---------------- Skor kartı ---------------- */
  R.scorecard = () => {
    const items = S.scorecard || [];
    const color = { "+": "var(--mint)", "−": "var(--critical)", "=": "var(--text2)" };
    const body = `<p class="muted">Günün akışındaki davranışlarını sırayla yaz. Her birini iyi (+), kötü (−) veya nötr (=) olarak işaretle. Yargılama, sadece gör.</p>
      ${section("", card((items.length ? items.map((it) => `<div class="hr"><span class="grow">${esc(it.text)}</span>${["+", "−", "="].map((m) => `<button class="tick" style="${it.mark === m ? `color:${color[m]};border-color:${color[m]}` : ""}" data-a="scMark" data-id="${it.id}" data-m="${m}">${m}</button>`).join("")}<button class="linkish" data-a="scDel" data-id="${it.id}">✕</button></div>`).join("")
        : `<p class="muted">Örnek: Uyanırım · Telefona bakarım · Kahve yaparım…</p>`) + `<form data-f="scAdd" class="hr"><input name="t" maxlength="80" placeholder="Telefona bakarım"><button class="ghost">Satır ekle</button></form>`))}
      ${items.length ? `<h2 style="margin-top:12px">+ ${items.filter((i) => i.mark === "+").length}   − ${items.filter((i) => i.mark === "−").length}   = ${items.filter((i) => i.mark === "=").length}</h2>` : ""}`;
    return { active: "me", body: page("Alışkanlık Skor Kartı", "Başlangıç denetimi", body, { back: "#/me" }) };
  };
  A.scMark = (el) => { const it = S.scorecard.find((x) => x.id === el.dataset.id); if (it) ctx.saveDoc("scorecard", { id: it.id, text: it.text, mark: el.dataset.m, order: it.order }); };
  A.scDel = (el) => ctx.removeDoc("scorecard", el.dataset.id);
  F.scAdd = (fd) => { const t = String(fd.get("t") || "").trim(); if (!t) return; ctx.saveDoc("scorecard", { text: t, mark: "=", order: Math.max(0, ...(S.scorecard || []).map((x) => x.order)) + 1 }); };

  /* ---------------- Geri dönüş ---------------- */
  R.retro = () => {
    const t = todayKey();
    const months = lastMonths(12, t).map((ym) => {
      const ds = monthDates(ym, t);
      const sc = ds.map((d) => ctx.scoreOf(d).pct).filter((x) => x != null);
      const deep = S.sessions.filter((s) => { const d = ctx.sessDate(s); return d.slice(0, 7) === ym && d <= t; }).reduce((a, s) => a + s.minutes, 0) / 60;
      const lang = S.langLogs.filter((l) => l.date.slice(0, 7) === ym && l.date <= t).reduce((a, l) => a + l.minutes, 0);
      const w = S.weights.filter((x) => x.date.slice(0, 7) === ym && x.date <= t).map((x) => x.kg);
      return { ym, score: sc.length ? sc.reduce((a, b) => a + b, 0) / sc.length : null, deep, lang, wEnd: w.length ? w[w.length - 1] : null, wStart: w.length ? w[0] : null };
    });
    const ws = months.filter((m) => m.score != null);
    const ymName = (ym) => parse(`${ym}-01`).toLocaleDateString("tr-TR", { month: "long", year: "numeric" });
    if (!ws.length) return { active: "me", body: page("Geri dönüş", "Son 12 ay", card(`<p class="muted">Henüz yeterli veri yok.</p>`), { back: "#/reports" }) };
    const best = ws.reduce((a, m) => (a == null || m.score > a.score ? m : a), null);
    const max = 100, H = 120, bw = 640 / ws.length;
    const bars = `<svg class="chart" viewBox="0 0 640 ${H + 18}"><line x1="0" x2="640" y1="${H - H * 0.8}" y2="${H - H * 0.8}" stroke="var(--lavender)" stroke-dasharray="6 5"/>${ws.map((m, k) => { const h = Math.max(2, H * m.score * 100 / max); return `<rect x="${k * bw + 4}" y="${H - h}" width="${bw - 8}" height="${h}" rx="4" fill="var(--mint)"><title>%${Math.round(m.score * 100)}</title></rect><text x="${k * bw + bw / 2}" y="${H + 14}" text-anchor="middle" font-size="11" fill="var(--text3)">${parse(`${m.ym}-01`).toLocaleDateString("tr-TR", { month: "short" }).slice(0, 3)}</text>`; }).join("")}</svg>`;
    const missed = {}; for (let b = 0; b < 4; b++) for (const x of ctx.weekReport(b).missed || []) { (missed[x.title] ||= []).push(x.due ? x.kept / x.due : 0); }
    const agg = Object.entries(missed).map(([k, v]) => [k, v.reduce((a, b) => a + b, 0) / v.length]).sort((a, b) => a[1] - b[1]).slice(0, 3);
    const body = card(`<p class="eyebrow" style="color:var(--lavender)">O kişi skoru · ay ay</p>${bars}<p class="muted">En iyi ay: ${esc(ymName(best.ym))} · %${Math.round(best.score * 100)}</p>`, "strong")
      + section("Ay ay", card([...months].reverse().filter((m) => m.score != null || m.deep > 0 || m.lang > 0).map((m) => `<div><strong>${esc(ymName(m.ym))}</strong><p class="muted">${[m.score != null ? `skor %${Math.round(m.score * 100)}` : null, m.deep > 0 ? `derin ${Math.round(m.deep)} sa` : null, m.lang > 0 ? `dil ${m.lang} dk` : null,
        m.wEnd != null && m.wStart != null ? `kilo ${(m.wEnd - m.wStart >= 0 ? "+" : "") + one(m.wEnd - m.wStart)}` : null].filter(Boolean).join(" · ")}</p></div>`).join('<div class="divider" style="margin:0"></div>')))
      + (agg.length ? section("Son 4 haftada en çok bozulanlar", card(agg.map(([k, r]) => `<div class="hr"><span>${esc(k)}</span><strong style="color:${r < 0.5 ? "var(--warning)" : ""}">%${Math.round(r * 100)}</strong></div>`).join("") + `<p class="muted">Bunlardan birini küçült: kolay olan yapılır.</p>`)) : "");
    return { active: "me", body: page("Geri dönüş", "Son 12 ay", body, { back: "#/reports" }) };
  };

  /* ---------------- Osmanlıca ---------------- */
  const newQ = () => { const pool = ui.otMode === "kelime" && WORDS.length ? WORDS : LETTERS; const q = pool[Math.floor(Math.random() * pool.length)];
    const others = pool.filter((x) => x !== q).sort(() => Math.random() - 0.5).slice(0, 3); ui.otQ = q; ui.otChoices = [...others, q].sort(() => Math.random() - 0.5); ui.otAns = null; };
  R.ottoman = () => {
    ui.otMode ||= "harf"; ui.otScore ??= 0; ui.otTotal ??= 0; ui.otStart ||= Date.now(); if (!ui.otQ) newQ();
    const q = ui.otQ;
    const body = `<div class="chips">${chip("Harfler", ui.otMode === "harf", 'data-a="otMode" data-m="harf"')}${chip("Kelimeler", ui.otMode === "kelime", 'data-a="otMode" data-m="kelime"')}</div>
      ${card(`<p style="font-size:72px;text-align:center;margin:18px 0" dir="rtl">${esc(q[0])}</p><p class="muted" style="text-align:center">${ui.otMode === "harf" ? "Bu harf hangisi?" : "Nasıl okunur?"}</p>`, "strong")}
      <div class="stack" style="margin-top:12px">${ui.otChoices.map((c) => { const shown = ui.otAns != null; const col = !shown ? "" : c === q ? "color:var(--mint);border-color:var(--mint)" : c[1] === ui.otAns ? "color:var(--critical)" : "color:var(--text3)";
        return `<button class="ghost block" style="${col}" data-a="otPick" data-v="${esc(c[1])}">${esc(c[1])}</button>`; }).join("")}</div>
      ${ui.otAns != null ? `<button class="primary block" data-a="otNext" style="margin-top:10px">Sonraki</button>` : ""}
      ${ui.otMode === "harf" ? section("Alfabe", card(`<div class="chips" style="gap:14px">${LETTERS.map(([l, n]) => `<div style="text-align:center"><div style="font-size:28px">${esc(l)}</div><div class="faint">${esc(n.split(" ·")[0])}</div></div>`).join("")}</div><p class="muted">Harflerin çoğu kelime içinde bitişik yazılınca biçim değiştirir; burada yalın biçimleri var.</p>`)) : ""}
      <button class="linkish" data-a="otFinish" style="margin-top:12px">Bitir</button>`;
    return { active: "me", body: page("Osmanlıca alıştırma", ui.otTotal ? `${ui.otScore} / ${ui.otTotal} doğru` : "Harfi ya da kelimeyi tanı", body, { back: "#/langs" }) };
  };
  A.otMode = (el) => { ui.otMode = el.dataset.m; newQ(); render(); };
  A.otPick = (el) => { if (ui.otAns != null) return; ui.otAns = el.dataset.v; ui.otTotal++; if (el.dataset.v === ui.otQ[1]) ui.otScore++; render(); };
  A.otNext = () => { newQ(); render(); };
  A.otFinish = async () => { const mins = trunc((Date.now() - (ui.otStart || Date.now())) / 60000); if (ui.otTotal > 0 && mins >= 1) await ctx.addLangLog("ot", mins, "harf"); ui.otQ = null; ui.otStart = 0; ui.otScore = 0; ui.otTotal = 0; history.back(); };

  /* ---------------- Odak: hayati hedef + skor cetveli ---------------- */
  const quarterKey = (d) => `${d.slice(0, 4)}-Q${trunc((Number(d.slice(5, 7)) - 1) / 3) + 1}`;
  const deepHours = (anyDay) => { const s = weekStart(anyDay), e = addDays(s, 6); return S.sessions.filter((x) => x.kind !== "practice" && ctx.sessDate(x) >= s && ctx.sessDate(x) <= e).reduce((a, x) => a + x.minutes, 0) / 60; };
  R.focus = () => {
    const t = todayKey(), goal = (S.goals || []).find((g) => g.quarter === quarterKey(t)), target = goal?.leadMeasure?.weeklyTarget, hours = deepHours(t);
    const pool = PRINCIPLES.filter((p) => p.context === "deep_work").concat((S.quotes || []).filter((q) => q.context === "deep_work").map((q) => ({ text: q.text, source: "kendi cümlen" })));
    const quote = pool[(Number(t.slice(8)) + Number(t.slice(5, 7))) % Math.max(1, pool.length)];
    const weeks = Array.from({ length: 8 }, (_, k) => addDays(t, -7 * (7 - k)));
    const mx = Math.max(target || 0, ...weeks.map(deepHours), 1);
    const bars = `<svg class="chart" viewBox="0 0 640 130">${target ? `<line x1="0" x2="640" y1="${110 - 110 * target / mx}" y2="${110 - 110 * target / mx}" stroke="var(--lavender)" stroke-dasharray="6 5"/>` : ""}${weeks.map((w, k) => { const h = Math.max(2, 110 * deepHours(w) / mx); return `<rect x="${k * 80 + 8}" y="${110 - h}" width="64" height="${h}" rx="4" fill="var(--mint)"/><text x="${k * 80 + 40}" y="126" text-anchor="middle" font-size="11" fill="var(--text3)">${weekKey(w).split("W")[1]}</text>`; }).join("")}</svg>`;
    const run = ctx.getRun();
    const blocks = [...(P().deepBlocks || [])].sort((a, b) => a.day - b.day || a.time.localeCompare(b.time));
    const body = `${run ? `<a class="glass card strong" href="#/project/${run.projectId}"><h2 style="color:var(--mint)">Seans sürüyor</h2><p class="muted">Tıkla ve dön</p></a>` : ""}
      ${goal ? `<a class="glass card" href="#/goal/${goal.id}" style="margin-top:12px"><p class="eyebrow">Hayati hedef · ${esc(goal.quarter)}</p><h2>${esc(goal.title)}</h2><p class="muted">Kılavuz ölçüt: haftada ${Math.round(goal.leadMeasure.weeklyTarget)} ${esc(goal.leadMeasure.unit)}</p>
          ${!(goal.valueCheck.reality && goal.valueCheck.constructive && goal.valueCheck.controllable) ? `<p class="muted" style="color:var(--warning)">Değer filtresinde "hayır" var: hedefi kontrolündeki bir ölçüye çek.</p>` : ""}</a>`
        : card(`<p class="eyebrow">Çeyreğin hayati hedefi</p><p>Bu çeyrek için tek bir hayati hedef seç. Az hedef, derin iş.</p><a class="primary block" href="#/goal/new">Hayati hedef belirle</a>`)}
      <div class="glass card strong" style="margin-top:12px"><div class="title-row">${target ? ring(hours / target, 64, `%${Math.min(999, Math.round(hours / target * 100))}`) : ""}<div><p class="eyebrow">Skor cetveli · bu hafta</p><h1>${one(hours)} / ${target ? Math.round(target) : "—"} derin saat</h1></div></div>${bars}
        <a class="primary block" href="#/projects/project">Derin seans başlat (proje seç)</a></div>
      ${quote ? card(`<p class="faint" style="color:var(--lavender)">İlke: ${esc(quote.source)}</p><h2>${esc(quote.text)}</h2>`) : ""}
      ${section("Derin blok planı", `<a class="glass nav-row" href="#/deepblocks"><span class="ico">🗓️</span><span class="txt"><strong>${P().workPhilosophy ? `Felsefe: ${esc((PHIL.find((x) => x[0] === P().workPhilosophy) || [, ""])[1])}` : "Çalışma felsefeni seç"}</strong><span>${blocks.length ? blocks.slice(0, 4).map((b) => `${DAYS[b.day - 1]} ${b.time}`).join(" · ") : "Henüz blok yok"}</span></span><span class="faint">${trunc(blocks.reduce((a, b) => a + b.minutes, 0) / 60)} sa/hf</span><span class="chev">›</span></a>`)}
      <section class="section"><div class="hr"><h3 style="margin:0">Son seanslar</h3>${S.sessions.length ? `<a class="linkish" href="#/sessions">Tümü ›</a>` : ""}</div>
        ${S.sessions.length ? card(S.sessions.slice(0, 4).map(sessionLine).join('<div class="divider" style="margin:0"></div>')) : `<p class="muted">Henüz seans yok. İlk seans skor cetveline yazılır.</p>`}</section>`;
    return { active: "work", body: `<header class="head"><div><p class="eyebrow">Derin çalışma · ${quarterKey(t).replace("-", " ")}</p><h1>İş</h1></div><div class="chips"><a class="chip" href="#/week">Hafta</a><a class="chip on" href="#/focus">Odak</a><a class="chip" href="#/revenue">Gelir</a></div></header>${body}` };
  };
  const sessionLine = (s) => { const d = new Date(s.start); const p = S.projects.find((x) => x.id === s.projectId);
    return `<div class="hr"><div><strong>${esc(p?.title || (s.kind === "practice" ? "Pratik" : "Derin seans"))}</strong><p class="faint">${ctx.fmtShort(ctx.sessDate(s))} · ${String(d.getHours()).padStart(2, "0")}:${String(d.getMinutes()).padStart(2, "0")}</p></div><strong style="color:var(--mint)">${s.minutes} dk</strong></div>`; };
  R.sessions = () => ({ active: "work", body: page("Seanslar", `${S.sessions.length} seans`, S.sessions.length ? card(S.sessions.slice(0, 200).map(sessionLine).join('<div class="divider" style="margin:0"></div>')) : `<p class="muted">Henüz seans yok.</p>`, { back: "#/focus" }) });

  R.goal = (id) => {
    const t = todayKey(), g = id && id !== "new" ? (S.goals || []).find((x) => x.id === id) : null;
    const vc = g?.valueCheck || { reality: true, constructive: true, controllable: true };
    const body = `<form data-f="goal" class="glass card"><input type="hidden" name="id" value="${g?.id || ""}"><input type="hidden" name="quarter" value="${esc(g?.quarter || quarterKey(t))}">
      <label class="field">Hayati hedef (X'ten Y'ye, Z tarihine kadar)<input name="title" maxlength="140" required value="${esc(g?.title || "")}" placeholder="Aylık ciroyu 40 binden 100 bine çıkarmak"></label>
      <label class="field">Rol<select name="role"><option value="">—</option>${(P().roles || []).map((r) => `<option ${g?.role === r ? "selected" : ""}>${esc(r)}</option>`).join("")}</select></label>
      <div class="row2"><label class="field">Kılavuz ölçüt birimi<input name="unit" maxlength="30" value="${esc(g?.leadMeasure?.unit || "derin saat")}"></label><label class="field">Haftalık hedef<input name="weekly" inputmode="decimal" value="${g?.leadMeasure?.weeklyTarget ?? 10}"></label></div>
      <p class="muted">Değer filtresi: üçü de "evet" olmalı.</p>
      <label class="inline-check"><input type="checkbox" name="reality" ${vc.reality ? "checked" : ""}>Gerçeğe dayalı</label>
      <label class="inline-check"><input type="checkbox" name="constructive" ${vc.constructive ? "checked" : ""}>Sosyal açıdan yapıcı</label>
      <label class="inline-check"><input type="checkbox" name="controllable" ${vc.controllable ? "checked" : ""}>Kontrol edilebilir</label>
      <button class="primary block">Kaydet</button>${g ? `<button type="button" class="linkish" style="color:var(--critical)" data-a="goalDel" data-id="${g.id}">Hedefi sil</button>` : ""}</form>`;
    return { active: "work", body: page(g ? "Hayati hedef" : "Yeni hayati hedef", quarterKey(t), body, { back: "#/focus" }) };
  };
  F.goal = (fd) => { const title = String(fd.get("title") || "").trim(); if (!title) return;
    ctx.saveDoc("goals", { id: fd.get("id") || undefined, title, quarter: fd.get("quarter"), role: fd.get("role") || "", leadMeasure: { unit: String(fd.get("unit") || "derin saat"), weeklyTarget: toNumRaw(fd.get("weekly")) ?? 10 },
      valueCheck: { reality: !!fd.get("reality"), constructive: !!fd.get("constructive"), controllable: !!fd.get("controllable") } });
    toast("Hedef kaydedildi"); location.hash = "#/focus"; };
  A.goalDel = (el) => { if (!confirm("Hedef silinsin mi?")) return; ctx.removeDoc("goals", el.dataset.id); location.hash = "#/focus"; };

  R.deepblocks = () => {
    const blocks = [...(P().deepBlocks || [])].map((b, k) => ({ ...b, k })).sort((a, b) => a.day - b.day || a.time.localeCompare(b.time));
    const body = `<p class="muted">Derin iş takvime yazılmadıkça olmaz. Haftalık bloklar Bugün ekranında ve bildirimlerde görünür.</p>
      ${section("", card(blocks.length ? blocks.map((b) => `<div class="hr"><span>${DAYS[b.day - 1]} · ${esc(b.time)} · ${b.minutes} dk${b.projectId ? " · " + esc(S.projects.find((p) => p.id === b.projectId)?.title || "") : ""}</span><button class="linkish" data-a="blockDel" data-k="${b.k}">Sil</button></div>`).join("") : `<p class="muted">Henüz blok yok.</p>`))}
      <form data-f="blockAdd" class="glass card" style="margin-top:12px"><div class="row2"><label class="field">Gün<select name="day">${DAYS.map((d, k) => `<option value="${k + 1}">${d}</option>`).join("")}</select></label><label class="field">Saat<input type="time" name="time" value="09:00"></label></div>
        <div class="row2"><label class="field">Süre (dk)<input name="minutes" inputmode="numeric" value="90"></label><label class="field">Proje<select name="projectId"><option value="">—</option>${S.projects.filter((p) => !p.archived).map((p) => `<option value="${p.id}">${esc(p.title)}</option>`).join("")}</select></label></div>
        <button class="primary block">Blok ekle</button></form>
      <a class="ghost block" href="#/philosophy" style="margin-top:12px">Çalışma felsefesi</a>`;
    return { active: "work", body: page("Derin blok planı", `${trunc((P().deepBlocks || []).reduce((a, b) => a + b.minutes, 0) / 60)} saat/hafta`, body, { back: "#/focus" }) };
  };
  F.blockAdd = (fd) => { const b = { day: Number(fd.get("day")), time: String(fd.get("time") || "09:00"), minutes: Math.max(15, Number(fd.get("minutes")) || 90), projectId: String(fd.get("projectId") || "") }; saveProfile({ deepBlocks: [...(P().deepBlocks || []), b] }); };
  A.blockDel = (el) => saveProfile({ deepBlocks: (P().deepBlocks || []).filter((_, k) => k !== Number(el.dataset.k)) });

  /* ---------------- Kelime kartları ---------------- */
  const langLabel = (k) => ctx.allLangs().find((l) => l.key === k)?.label || k;
  const TAGS = { en: "en-US", ru: "ru-RU", ar: "ar-SA", de: "de-DE", fr: "fr-FR", es: "es-ES", it: "it-IT", ja: "ja-JP", ko: "ko-KR", zh: "zh-CN", fa: "fa-IR" };
  const say = (text, lang) => { try { const u = new SpeechSynthesisUtterance(text); u.lang = TAGS[lang] || lang; speechSynthesis.cancel(); speechSynthesis.speak(u); } catch { toast("Bu bilgisayarda seslendirme yok"); } };
  R.vocab = (lang) => {
    const t = todayKey(), deck = (S.words || []).filter((w) => w.lang === lang), due = deck.filter((w) => w.due <= t);
    const listed = [...deck].sort((a, b) => a.due.localeCompare(b.due)).slice(0, ui.vocabAll ? 1000 : 8);
    const body = card(`<h2>${due.length ? `${due.length} kart seni bekliyor` : "Bugünlük tekrar bitti"}</h2><p class="muted">Unutmak üzere olduğun kartlar öne gelir; bildiklerin seyrekleşir.</p>
        <a class="primary block ${due.length ? "" : "disabled"}" href="#/review/${lang}" ${due.length ? "" : 'style="pointer-events:none;opacity:.5"'}>Tekrara başla</a>`, "strong")
      + section("Kart ekle", `<form data-f="wordAdd" class="glass card"><input type="hidden" name="lang" value="${lang}"><label class="field">Kelime ya da cümle<input name="front" maxlength="200" required placeholder="${lang === "en" ? "I'd like to ask a question" : ""}"></label><label class="field">Anlamı<input name="back" maxlength="200" placeholder="Türkçesi / notun"></label><button class="primary block">Ekle</button></form>`)
      + (deck.length ? `<section class="section"><div class="hr"><h3 style="margin:0">Deste</h3><button class="linkish" data-a="vocabAll">${ui.vocabAll ? "Daralt" : "Tümü"}</button></div>${card(listed.map((c) => `<div class="hr"><div class="grow"><strong>${esc(c.front)}</strong>${c.back ? `<p class="muted">${esc(c.back)}</p>` : ""}</div><span class="faint">${c.due <= t ? "bugün" : `${diffDays(t, c.due)} g`}</span><button class="linkish" data-a="say" data-l="${lang}" data-t="${esc(c.front)}">🔊</button><button class="linkish" data-a="wordDel" data-id="${c.id}">Sil</button></div>`).join('<div class="divider" style="margin:0"></div>'))}</section>` : "");
    return { active: "me", body: page(`Kartlar · ${langLabel(lang)}`, `${deck.length} kart · bugün ${due.length} tekrar`, body, { back: `#/lang/${lang}` }) };
  };
  A.vocabAll = () => { ui.vocabAll = !ui.vocabAll; render(); };
  A.say = (el) => say(el.dataset.t, el.dataset.l);
  F.wordAdd = (fd) => { const front = String(fd.get("front") || "").trim(); if (!front) return; const t = todayKey();
    ctx.saveDoc("words", { lang: fd.get("lang"), front, back: String(fd.get("back") || "").trim(), due: t, interval: 0, reps: 0, lapses: 0, createdAt: t }); toast("Kart eklendi"); };
  A.wordDel = (el) => ctx.removeDoc("words", el.dataset.id);
  R.review = (lang) => {
    const t = todayKey();
    if (!ui.rq || ui.rqLang !== lang) { ui.rq = (S.words || []).filter((w) => w.lang === lang && w.due <= t).map((w) => w.id).sort(() => Math.random() - 0.5); ui.rqLang = lang; ui.rqDone = 0; ui.rqStart = Date.now(); ui.rqShow = false; }
    const cur = (S.words || []).find((w) => w.id === ui.rq[0]);
    const body = cur ? card(`<p style="font-size:30px;text-align:center;margin:20px 0">${esc(cur.front)}</p><button class="linkish" data-a="say" data-l="${lang}" data-t="${esc(cur.front)}">🔊 Dinle</button>
        ${ui.rqShow ? `<p style="text-align:center;font-size:20px;color:var(--lavender)">${esc(cur.back || "—")}</p><div class="tiles" style="grid-template-columns:repeat(4,1fr)">${[["again", "Tekrar"], ["hard", "Zor"], ["good", "İyi"], ["easy", "Kolay"]].map(([g, l]) => `<button class="ghost" data-a="grade" data-g="${g}">${l}</button>`).join("")}</div>`
          : `<button class="primary block" data-a="reveal">Çevir</button>`}`, "strong")
      : card(`<h2>Bitti 🎉</h2><p class="muted">${ui.rqDone} tekrar.</p><button class="primary block" data-a="reviewFinish">Kaydet ve çık</button>`);
    return { active: "me", body: page(`Tekrar · ${langLabel(lang)}`, `${ui.rq.length} kart kaldı · ${ui.rqDone} tekrar`, body + (cur ? `<button class="linkish" data-a="reviewFinish" style="margin-top:12px">Bitir</button>` : ""), { back: `#/vocab/${lang}` }) };
  };
  A.reveal = () => { ui.rqShow = true; render(); };
  A.grade = (el) => {
    const c = S.words.find((w) => w.id === ui.rq[0]); if (!c) return;
    const g = el.dataset.g, iv = c.interval;
    const next = g === "again" ? 0 : g === "hard" ? Math.max(1, Math.round(iv * 1.2)) : g === "good" ? (iv === 0 ? 1 : iv === 1 ? 3 : Math.round(iv * 2.5)) : Math.max(4, Math.round(iv * 3.5));
    const nc = { ...c, interval: next, due: addDays(todayKey(), next), reps: c.reps + 1, lapses: c.lapses + (g === "again" ? 1 : 0) };
    ctx.saveDoc("words", nc); S.words = S.words.map((w) => (w.id === c.id ? nc : w));
    ui.rq.shift(); if (g === "again") ui.rq.push(c.id); ui.rqDone++; ui.rqShow = false; render();
  };
  A.reviewFinish = async () => { const mins = Math.max(1, trunc((Date.now() - ui.rqStart) / 60000)); if (ui.rqDone > 0) await ctx.addLangLog(ui.rqLang, mins, "kart"); const l = ui.rqLang; ui.rq = null; location.hash = `#/vocab/${l}`; };

  /* ---------------- Sadece başla (2 dakika) ---------------- */
  R.juststart = (hid) => {
    const t = todayKey(), hs = S.habits.filter((h) => !h.archived);
    const h = hs.find((x) => x.id === hid) || null;
    const left = ui.jsEnd ? Math.max(0, ui.jsEnd - Date.now()) : 120000;
    const body = h ? card(`<h2>${esc(h.name)}</h2><p class="muted">${esc(h.twoMinVersion || "En küçük sürümü yap.")}</p>
        <p id="jsClock" style="font-size:56px;font-weight:700;text-align:center">${String(trunc(left / 60000)).padStart(2, "0")}:${String(trunc(left / 1000) % 60).padStart(2, "0")}</p>
        ${ui.jsEnd ? `<button class="primary block" data-a="jsDone" data-id="${h.id}">Yaptım (minimum)</button>` : `<button class="primary block" data-a="jsGo">2 dakikayı başlat</button>`}
        <p class="faint">Başlamak en zor kısım. 2 dakika sonunda bırakabilirsin; çoğu zaman devam edersin.</p>`, "strong")
      : section("Hangi alışkanlık?", hs.map((x) => `<a class="glass item" href="#/juststart/${x.id}"><strong class="grow">${esc(x.name)}</strong><span class="faint">${esc(x.twoMinVersion || "")}</span></a>`).join(""));
    return { active: "today", body: page("Sadece başla", "2 dakika kuralı", body, { back: "#/today" }) };
  };
  A.jsGo = () => { ui.jsEnd = Date.now() + 120000; render(); };
  A.jsDone = async (el) => { ui.jsEnd = 0; await ctx.markHabit(el.dataset.id, "min", todayKey()); toast("Minimum işaretlendi · zincir sürüyor"); location.hash = "#/today"; };
  setInterval(() => { const el = document.getElementById("jsClock"); if (!el || !ui.jsEnd) return; const l = Math.max(0, ui.jsEnd - Date.now()); el.textContent = `${String(trunc(l / 60000)).padStart(2, "0")}:${String(trunc(l / 1000) % 60).padStart(2, "0")}`; }, 500);
}

/* ---------------- Dil planı (Android StudyPlan ile aynı) ---------------- */
import * as SP from "./lib/studyplan.js";
export function installPlan(V) {
  const { ctx, A, R, ui } = V;
  const { S, W, esc, todayKey } = ctx;
  const { page, card, ring } = V.h;
  const name = (l) => (l === "ru" ? "Rusça" : "İngilizce");
  const span = (w) => `${ctx.fmtShort(w.from)} – ${ctx.fmtShort(w.to)}`;
  const item = (it, dn) => `<button class="plan-item ${dn.has(it.id) ? "done" : ""}" data-a="planTick" data-id="${it.id}"><span class="box">${dn.has(it.id) ? "✓" : ""}</span><span>${esc(it.text)}</span></button>`;
  A.planTick = (el) => { const dn = SP.doneSet(S.settings); const id = el.dataset.id; dn.has(id) ? dn.delete(id) : dn.add(id); W.setting(SP.KEY, [...dn].sort()); };
  A.planWeek = (el) => { const n = Number(el.dataset.n); ui.planOpen ||= new Set(); ui.planOpen.has(n) ? ui.planOpen.delete(n) : ui.planOpen.add(n); ctx.render(); };
  R.plan = () => {
    const t = todayKey(), dn = SP.doneSet(S.settings), now = SP.weekNo(t);
    ui.planOpen ||= new Set([Math.min(SP.WEEKS.length, Math.max(1, now || 1))]);
    const done = SP.ALL.filter((i) => dn.has(i.id)).length, total = SP.ALL.length, od = SP.overdue(S.settings, t);
    const cnt = (l) => `${SP.ALL.filter((i) => i.lang === l && dn.has(i.id)).length}/${SP.ALL.filter((i) => i.lang === l).length}`;
    const sub = now == null ? `${ctx.fmtShort(SP.START)}'da başlıyor` : now > SP.WEEKS.length ? `Plan bitti · ${done}/${total}` : `${now}. hafta · ${done}/${total} madde`;
    const body = card(`<div class="title-row">${ring(done / total, 64, `%${Math.round(done * 100 / total)}`)}<div><h2 style="margin:0">Rusça + İngilizce · KTO heyetine hazırlık</h2><p class="muted">Rusça ${cnt("ru")} · İngilizce ${cnt("en")}</p>${od ? `<p class="faint" style="color:var(--warning)">Önceki haftalardan ${od} madde geride</p>` : ""}</div></div>`, "strong")
      + SP.PHASES.map((p) => `<section class="section"><h3>${p.n}. aşama · ${esc(p.title)}</h3><p class="muted">${esc(p.span)} · ${esc(p.focus)}</p>${p.weeks.map((w) => {
        const c = w.items.filter((i) => dn.has(i.id)).length, open = ui.planOpen.has(w.n), isNow = now === w.n, late = now && w.n < now && c < w.items.length;
        return `<div class="glass card ${isNow ? "strong" : ""}" style="margin-top:10px"><button class="hr plan-head" data-a="planWeek" data-n="${w.n}">${ring(c / w.items.length, 44, `${c}/${w.items.length}`)}<div class="grow" style="margin-left:12px"><strong>${w.n}. hafta</strong><p class="faint">${span(w)}</p></div>
          ${isNow ? '<span class="tag mint">bu hafta</span>' : late ? `<span class="tag" style="color:var(--warning)">geride ${w.items.length - c}</span>` : c === w.items.length ? '<span class="tag mint">bitti</span>' : ""}<span class="faint">${open ? "▾" : "›"}</span></button>
          ${open ? [["ru", "🇷🇺", p.ruTitle], ["en", "🇬🇧", p.enTitle]].map(([l, f, tt]) => `<p class="eyebrow" style="color:var(--lavender);margin-top:10px">${f} ${name(l)} · ${esc(tt)}</p>${w.items.filter((i) => i.lang === l).map((i) => item(i, dn)).join("")}`).join("") : ""}</div>`;
      }).join("")}</section>`).join("")
      + `<p class="faint">İşaretler hesabına kaydedilir; telefon ve bilgisayarda aynı görünür.</p>`;
    return { active: "me", body: page(`Dil planı · ${SP.WEEKS.length} hafta`, sub, body, { back: "#/langs" }) };
  };
  V.studyPlanCard = () => {
    const t = todayKey(), w = SP.current(t); if (!w) return "";
    const dn = SP.doneSet(S.settings), c = w.items.filter((i) => dn.has(i.id)).length, od = SP.overdue(S.settings, t);
    const open = w.items.filter((i) => !dn.has(i.id));
    return `<div class="glass card"><a class="hr" href="#/plan"><div class="grow"><strong>Dil planı · ${w.n}. hafta</strong><p class="faint" style="${od ? "color:var(--warning)" : ""}">${span(w)} · ${c}/${w.items.length} tamam${od ? ` · ${od} geride` : ""}</p></div><span class="chev">›</span></a>
      ${open.length ? open.slice(0, 3).map((i) => item(i, dn)).join("") + (open.length > 3 ? `<p class="faint">+${open.length - 3} madde daha</p>` : "") : `<p class="muted" style="color:var(--mint)">Bu haftanın maddeleri bitti ✓</p>`}</div>`;
  };
}

/* ---------------- Aylık sağlık planı (Android HealthPlanScreen ile aynı) ---------------- */
import * as HP from "./lib/healthplan.js";
import { dayValue } from "./lib/life.js";
export function installHealth(V) {
  const { ctx, A, F, R, ui } = V;
  const { S, W, esc, todayKey, toast } = ctx;
  const { page, card, openModal } = V.h;
  const DAYS = ["Pzt", "Sal", "Çar", "Per", "Cum", "Cmt", "Paz"];
  const MONTHS = ["Ocak", "Şubat", "Mart", "Nisan", "Mayıs", "Haziran", "Temmuz", "Ağustos", "Eylül", "Ekim", "Kasım", "Aralık"];
  const ymName = (ym) => `${MONTHS[+ym.slice(5) - 1]} ${ym.slice(0, 4)}`;
  const ymAdd = (ym, n) => { const d = new Date(+ym.slice(0, 4), +ym.slice(5) - 1 + n, 1); return `${d.getFullYear()}-${String(d.getMonth() + 1).padStart(2, "0")}`; };
  const k1 = (x) => String(Math.round(x * 10) / 10).replace(".", ",");
  const save = (p) => { const cur = { ...(S.settings?.[HP.KEY] || {}) }; cur[p.ym] = HP.toMap(p); W.setting(HP.KEY, cur); };
  const del = (ym) => { const cur = { ...(S.settings?.[HP.KEY] || {}) }; delete cur[ym]; W.setting(HP.KEY, cur); };
  const bodyDay = (t) => { const b = S.bodyDays[t] || {}; return { idle: b.idle || [], snackKcal: b.snackKcal || 0, offPlan: b.offPlan || 0, treat: !!b.treat, meals: { ...(b.meals || {}) }, eaten: [...(b.eaten || [])], moves: [...(b.moves || [])], steps: b.steps || 0 }; };
  const tick = (k, m, bd) => { const id = HP.moveId(k), done = bd.moves.includes(id);
    return `<button class="plan-item ${done ? "done" : ""}" data-a="hpMove" data-id="${id}"><span class="box">${done ? "✓" : ""}</span><span class="grow">${esc(m.name)}<br><span class="faint">${esc(m.dose)} · ${esc(m.place)}</span></span></button>`; };
  A.hpMove = (el) => { const t = todayKey(), bd = bodyDay(t), id = el.dataset.id; bd.moves = bd.moves.includes(id) ? bd.moves.filter((x) => x !== id) : [...bd.moves, id]; return ctx.saveBodyDay(t, bd); };
  A.hpOpen = () => { ui.hpOpen = !ui.hpOpen; ctx.render(); };
  V.healthTodayCard = (all = false) => {
    const t = todayKey(), p = HP.active(S.settings, t); if (!p) return "";
    const bd = bodyDay(t), due = p.moves.map((m, k) => [k, m]).filter(([, m]) => HP.dueOn(m, t)); if (!due.length) return "";
    const done = due.filter(([k]) => bd.moves.includes(HP.moveId(k))).length, open = all || ui.hpOpen;
    return `<div class="glass card" style="margin-top:12px"><button class="hr plan-head" data-a="hpOpen"><div class="grow"><strong>Bugünün sporu</strong><p class="faint">${done}/${due.length} hareket · ${ymName(t.slice(0, 7))} planı</p></div>${done === due.length ? '<span class="tag mint">bitti</span>' : ""}<span class="faint">${open ? "▾" : "›"}</span></button>
      ${open ? due.map(([k, m]) => tick(k, m, bd)).join("") : ""}</div>`;
  };
  V.healthPlanCard = () => { const t = todayKey(), p = HP.active(S.settings, t); if (!p) return "";
    return `<a class="glass card" href="#/health" style="margin-top:12px"><div class="hr"><div class="grow"><strong>Sağlık planı · ${ymName(t.slice(0, 7))}</strong><p class="faint">${p.kcalMin}–${p.kcalMax} kcal · ${p.protein} g protein · ay hedefi ${k1(p.targetKg)} kg</p></div><span class="chev">›</span></div></a>`; };

  R.health = (ymArg) => {
    const t = todayKey(), ym = ymArg || t.slice(0, 7), own = HP.of(S.settings, ym), act = own || HP.active(S.settings, `${ym}-28`);
    const nav = `<div class="row2"><a class="ghost block" href="#/health/${ymAdd(ym, -1)}">‹ ${ymName(ymAdd(ym, -1))}</a><a class="ghost block" href="#/health/${ymAdd(ym, 1)}">${ymName(ymAdd(ym, 1))} ›</a></div>`;
    if (!act) return { active: "body", body: page("Sağlık planı", ymName(ym), nav + card(`<p class="muted">Bu ay ve öncesi için plan yok.</p>`), { back: "#/bodytab" }) };
    const p = own || act, ed = !!own;
    let b = nav;
    if (!own) b += card(`<h2>${ymName(ym)} planı henüz yok</h2><p class="muted">${ymName(act.ym)} planı kullanılıyor. Kopyala, sonra kilo, kalori ve sporu bu aya göre güncelle.</p><button class="primary block" data-a="hpCopy" data-ym="${ym}" data-from="${act.ym}">${ymName(act.ym)} planından kopyala</button>`, "strong");
    if (ym <= t.slice(0, 7)) {
      const li = ctx.lifeInputs(), r = HP.report(p, ym, t, S.bodyDays, S.weights, (d) => dayValue("sleep_h", d, li));
      const row = (a, v) => `<div class="hr"><span class="faint">${a}</span><span>${v}</span></div>`;
      b += `<section class="section"><h3>${ym === t.slice(0, 7) ? "Bu ay · plan ve gerçek" : "Ay karnesi"}</h3>${card(`<div class="stats"><div class="stat"><span class="big" style="${r.avgKcal != null && r.avgKcal >= p.kcalMin && r.avgKcal <= p.kcalMax ? "color:var(--mint)" : ""}">${r.avgKcal ?? "—"}</span><span class="faint">ort. kcal</span></div>
        <div class="stat"><span class="big" style="${(r.avgProtein || 0) >= p.protein ? "color:var(--mint)" : ""}">${r.avgProtein != null ? r.avgProtein + " g" : "—"}</span><span class="faint">ort. protein</span></div><div class="stat"><span class="big">${r.sportDays}</span><span class="faint">spor günü</span></div></div>
        ${row("Kalori hedefinde gün", `${r.inRangeDays}/${r.mealDays} (hedef ${p.kcalMin}–${p.kcalMax})`)}${row("Adım ortalaması", r.avgSteps != null ? `${r.avgSteps} · hedef ${p.steps}` : "veri yok")}
        ${row("Uyku ortalaması", r.avgSleep != null ? `${k1(r.avgSleep)} sa · hedef ${k1(p.sleepMin)}–${k1(p.sleepMax)}` : "veri yok")}
        ${row("Kilo", r.kgFirst != null ? `${k1(r.kgFirst)} → ${k1(r.kgLast)} kg · hedef ${k1(p.targetKg)}` : `tartı yok · hedef ${k1(p.targetKg)}`)}${row("Hareket işareti", `${r.movesDone} (${r.days} günde)`)}
        ${r.kgLast != null && r.kgLast <= p.targetKg ? '<p style="color:var(--mint)">Ay hedefine ulaştın ✓</p>' : ""}<p class="faint">Tartıyı diyaliz sonrası gir; karşılaştırma yalnızca girilen tartılarla yapılır.</p>`, "strong")}</section>`;
    }
    if (ym === t.slice(0, 7)) b += V.healthTodayCard(true);
    const lim = (x) => (x ? `<br><span class="faint">${esc(x)}</span>` : "");
    const mrow = (a, v, l) => `<div class="hr"><strong>${a}</strong><span style="text-align:right">${v}${lim(l)}</span></div>`;
    const head = (title, act2) => `<div class="hr" style="margin-top:22px"><h3 style="margin:0">${title}</h3>${ed && act2 ? act2 : ""}</div>`;
    b += head("Beslenme", `<button class="linkish" data-a="hpEdit" data-ym="${ym}">Düzenle</button>`) + card(mrow("Kalori", `${p.kcalMin}–${p.kcalMax} kcal`, p.limits.kcal) + mrow("Protein", `${p.protein} g`, p.limits.protein) + mrow("Sağlıklı yağ", `${p.fat} g`, p.limits.fat)
      + mrow("Karbonhidrat", `${p.carb} g`, p.limits.carb) + mrow("Lif", `${p.fiber} g`, p.limits.fiber) + (p.fluidMl > 0 ? mrow("Sıvı", `≤ ${p.fluidMl} ml`, "Nefroloji sınırı") : "")
      + (HP.macroKcal(p) > p.kcalMax + 30 ? `<p style="color:var(--warning)">Makrolar ≈ ${HP.macroKcal(p)} kcal ediyor; kalori üst sınırının (${p.kcalMax}) üstünde.</p>` : ""));
    b += head("Kilo ve uyku", `<button class="linkish" data-a="hpEdit" data-ym="${ym}">Düzenle</button>`) + card(`<div class="stats"><div class="stat"><span class="big">${k1(p.startKg)}</span><span class="faint">ay başı kg</span></div><div class="stat"><span class="big" style="color:var(--mint)">${k1(p.targetKg)}</span><span class="faint">ay hedefi</span></div><div class="stat"><span class="big">${k1(p.longKg)}</span><span class="faint">uzun vade</span></div></div>
      <p>Uyku ${k1(p.sleepMin)}–${k1(p.sleepMax)} saat · yatış ${esc(p.bed)} · kalkış ${esc(p.wake)}</p><p class="faint">Adım hedefi ${p.steps}</p>`);
    b += head("Egzersiz ve spor", `<button class="linkish" data-a="hpMoveEdit" data-ym="${ym}" data-k="new">Ekle</button>`) + card(p.moves.map((m, k) => `<button class="hr plan-head" ${ed ? `data-a="hpMoveEdit" data-ym="${ym}" data-k="${k}"` : ""} style="padding:6px 0"><span class="grow">${esc(m.name)}<br><span class="faint">${m.days.length ? m.days.map((d) => DAYS[d - 1]).join(" ") : "her gün"}</span></span><span>${esc(m.dose)}</span><span class="tag ${/ev/i.test(m.place) ? "" : "mint"}" style="margin-left:8px">${esc(m.place)}</span></button>`).join("") || `<p class="muted">Hareket yok.</p>`);
    b += head("Duygusal ve enerji", `<button class="linkish" data-a="hpEmoEdit" data-ym="${ym}" data-k="new">Ekle</button>`) + card(p.emo.map((e, k) => `<button class="plan-head" ${ed ? `data-a="hpEmoEdit" data-ym="${ym}" data-k="${k}"` : ""} style="padding:6px 0;display:block"><div class="hr"><strong>${esc(e.name)}</strong><span style="color:var(--mint)">${esc(e.target)}</span></div>${e.limit ? `<span class="faint">${esc(e.limit)}</span>` : ""}</button>`).join(""));
    b += `<section class="section"><h3>Öğünler · ${HP.vardiyas(p)} vardiya</h3><p class="muted">Günler sırayla döner; bugün ${HP.vardiyaOf(p, t)}. vardiya. Yediğini Beslenme ekranında işaretlersin.</p>${HP.SLOTS.map(([slot, label]) => card(`<p class="eyebrow" style="color:var(--lavender)">${label}</p>${(p.meals[slot] || []).map((m, k) => `<button class="plan-head" ${ed ? `data-a="hpMealEdit" data-ym="${ym}" data-slot="${slot}" data-k="${k}"` : ""} style="display:block;padding:6px 0"><div class="hr"><strong>${k + 1}. ${esc(m.name)}</strong><span class="faint">~${m.kcal} kcal · ${m.protein} g</span></div><span class="faint">${esc(m.items.join(" · "))}</span></button>`).join("")}${ed ? `<button class="linkish" data-a="hpMealEdit" data-ym="${ym}" data-slot="${slot}" data-k="new">+ Seçenek ekle</button>` : ""}`)).join("")}</section>`;
    if (ed && own.ym !== "2027-01") b += `<button class="linkish" style="color:var(--critical)" data-a="hpDelete" data-ym="${ym}">${ymName(ym)} planını sil</button>`;
    return { active: "body", body: page("Sağlık planı", ymName(ym) + (!own ? ` · ${ymName(act.ym)} planı geçerli` : ""), b, { back: "#/bodytab" }) };
  };
  const planOf = (el) => HP.of(S.settings, el.dataset.ym || el.get?.("ym"));
  A.hpCopy = (el) => { const from = HP.of(S.settings, el.dataset.from), last = S.weights[S.weights.length - 1]; save({ ...from, ym: el.dataset.ym, startKg: last ? last.kg : from.startKg }); toast(`${ymName(el.dataset.ym)} planı oluşturuldu`); };
  A.hpDelete = (el) => { if (!confirm("Bu ayın planı silinsin mi?")) return; del(el.dataset.ym); };
  const inp = (n, l, v, type = "text") => `<label class="field">${l}<input name="${n}" value="${esc(String(v ?? ""))}" ${type === "num" ? 'inputmode="decimal"' : ""}></label>`;
  const num = (x, d) => { const v = Number(String(x ?? "").replace(",", ".")); return Number.isFinite(v) && String(x).trim() !== "" ? v : d; };
  A.hpEdit = (el) => { const p = planOf(el);
    openModal(`<form data-f="hpTargets" class="stack"><h2>${ymName(p.ym)} · hedefler</h2><input type="hidden" name="ym" value="${p.ym}">
      <div class="row2">${inp("kcalMin", "Kalori en az", p.kcalMin, "num")}${inp("kcalMax", "Kalori en çok", p.kcalMax, "num")}</div>${inp("lim_kcal", "Kalori · kritik sınır", p.limits.kcal)}
      <div class="row2">${inp("protein", "Protein g", p.protein, "num")}${inp("fat", "Yağ g", p.fat, "num")}</div><div class="row2">${inp("carb", "Karbonhidrat g", p.carb, "num")}${inp("fiber", "Lif g", p.fiber, "num")}</div>
      ${inp("lim_protein", "Protein · kritik sınır", p.limits.protein)}${inp("lim_fat", "Yağ · kritik sınır", p.limits.fat)}${inp("lim_carb", "Karbonhidrat · kritik sınır", p.limits.carb)}${inp("lim_fiber", "Lif · kritik sınır", p.limits.fiber)}
      <div class="row2">${inp("startKg", "Ay başı kg", k1(p.startKg), "num")}${inp("targetKg", "Ay hedefi kg", k1(p.targetKg), "num")}</div><div class="row2">${inp("longKg", "Uzun vade kg", k1(p.longKg), "num")}${inp("steps", "Adım", p.steps, "num")}</div>
      <div class="row2">${inp("sleepMin", "Uyku en az sa", k1(p.sleepMin), "num")}${inp("sleepMax", "Uyku en çok sa", k1(p.sleepMax), "num")}</div><div class="row2">${inp("bed", "Yatış", p.bed)}${inp("wake", "Kalkış", p.wake)}</div>
      ${inp("fluidMl", "Günlük sıvı sınırı ml (yoksa 0)", p.fluidMl, "num")}<button class="primary block">Kaydet</button></form>`); };
  F.hpTargets = (fd) => { const p = HP.of(S.settings, fd.get("ym")), g = (k, d) => num(fd.get(k), d);
    save({ ...p, kcalMin: g("kcalMin", p.kcalMin), kcalMax: g("kcalMax", p.kcalMax), protein: g("protein", p.protein), fat: g("fat", p.fat), carb: g("carb", p.carb), fiber: g("fiber", p.fiber),
      startKg: g("startKg", p.startKg), targetKg: g("targetKg", p.targetKg), longKg: g("longKg", p.longKg), steps: g("steps", p.steps), sleepMin: g("sleepMin", p.sleepMin), sleepMax: g("sleepMax", p.sleepMax),
      bed: String(fd.get("bed") || ""), wake: String(fd.get("wake") || ""), fluidMl: g("fluidMl", 0), limits: Object.fromEntries(["kcal", "protein", "fat", "carb", "fiber"].map((k) => [k, String(fd.get(`lim_${k}`) || "")])) });
    V.closeModal(); toast("Plan güncellendi"); };
  A.hpMoveEdit = (el) => { const p = planOf(el), k = el.dataset.k, m = k === "new" ? { name: "", dose: "3 × 10", place: "Ev", days: [] } : p.moves[+k];
    openModal(`<form data-f="hpMove" class="stack"><h2>${k === "new" ? "Hareket ekle" : "Hareketi düzenle"}</h2><input type="hidden" name="ym" value="${p.ym}"><input type="hidden" name="k" value="${k}">
      ${inp("name", "Hareket", m.name)}<div class="row2">${inp("dose", "Set × tekrar", m.dose)}${inp("place", "Yer", m.place)}</div>
      <p class="muted">Günler (hiçbiri seçili değilse her gün)</p><div class="checks">${DAYS.map((d, i) => `<label><input type="checkbox" name="d${i + 1}" ${m.days.includes(i + 1) ? "checked" : ""}>${d}</label>`).join("")}</div>
      <div class="row2">${k !== "new" ? `<button type="button" class="ghost" data-a="hpMoveDel" data-ym="${p.ym}" data-k="${k}">Sil</button>` : ""}<button class="primary">Kaydet</button></div></form>`); };
  F.hpMove = (fd) => { const p = HP.of(S.settings, fd.get("ym")), k = fd.get("k"), name = String(fd.get("name") || "").trim(); if (!name) return;
    const m = { name, dose: String(fd.get("dose") || "").trim(), place: String(fd.get("place") || "").trim(), days: [1, 2, 3, 4, 5, 6, 7].filter((d) => fd.get(`d${d}`)) };
    const moves = [...p.moves]; if (k === "new") moves.push(m); else moves[+k] = m; save({ ...p, moves }); V.closeModal(); };
  A.hpMoveDel = (el) => { const p = planOf(el); save({ ...p, moves: p.moves.filter((_, i) => i !== +el.dataset.k) }); V.closeModal(); };
  A.hpEmoEdit = (el) => { const p = planOf(el), k = el.dataset.k, e = k === "new" ? { name: "", target: "", limit: "" } : p.emo[+k];
    openModal(`<form data-f="hpEmo" class="stack"><h2>${k === "new" ? "Gösterge ekle" : "Göstergeyi düzenle"}</h2><input type="hidden" name="ym" value="${p.ym}"><input type="hidden" name="k" value="${k}">
      ${inp("name", "Gösterge", e.name)}${inp("target", "Hedef aralık", e.target)}${inp("limit", "Kritik sınır", e.limit)}
      <div class="row2">${k !== "new" ? `<button type="button" class="ghost" data-a="hpEmoDel" data-ym="${p.ym}" data-k="${k}">Sil</button>` : ""}<button class="primary">Kaydet</button></div></form>`); };
  F.hpEmo = (fd) => { const p = HP.of(S.settings, fd.get("ym")), k = fd.get("k"), name = String(fd.get("name") || "").trim(); if (!name) return;
    const e = { name, target: String(fd.get("target") || "").trim(), limit: String(fd.get("limit") || "").trim() }, emo = [...p.emo]; if (k === "new") emo.push(e); else emo[+k] = e; save({ ...p, emo }); V.closeModal(); };
  A.hpEmoDel = (el) => { const p = planOf(el); save({ ...p, emo: p.emo.filter((_, i) => i !== +el.dataset.k) }); V.closeModal(); };
  A.hpMealEdit = (el) => { const p = planOf(el), slot = el.dataset.slot, k = el.dataset.k, list = p.meals[slot] || [], m = k === "new" ? { name: "", items: [], kcal: "", protein: "" } : list[+k];
    openModal(`<form data-f="hpMeal" class="stack"><h2>${HP.SLOTS.find((x) => x[0] === slot)[1]} · ${k === "new" ? "seçenek ekle" : `${+k + 1}. vardiya`}</h2><input type="hidden" name="ym" value="${p.ym}"><input type="hidden" name="slot" value="${slot}"><input type="hidden" name="k" value="${k}">
      ${inp("name", "Öğün adı", m.name)}<label class="field">İçerik (her satır bir madde)<textarea name="items" style="min-height:120px">${esc(m.items.join("\n"))}</textarea></label>
      <div class="row2">${inp("kcal", "kcal", m.kcal, "num")}${inp("protein", "Protein g", m.protein, "num")}</div>
      <div class="row2">${k !== "new" && list.length > 1 ? `<button type="button" class="ghost" data-a="hpMealDel" data-ym="${p.ym}" data-slot="${slot}" data-k="${k}">Sil</button>` : ""}<button class="primary">Kaydet</button></div></form>`); };
  F.hpMeal = (fd) => { const p = HP.of(S.settings, fd.get("ym")), slot = fd.get("slot"), k = fd.get("k"), name = String(fd.get("name") || "").trim(); if (!name) return;
    const m = { name, items: String(fd.get("items") || "").split("\n").map((x) => x.replace(/^•/, "").trim()).filter(Boolean), kcal: Math.trunc(num(fd.get("kcal"), 0)), protein: Math.trunc(num(fd.get("protein"), 0)) };
    const list = [...(p.meals[slot] || [])]; if (k === "new") list.push(m); else list[+k] = m; save({ ...p, meals: { ...p.meals, [slot]: list } }); V.closeModal(); };
  A.hpMealDel = (el) => { const p = planOf(el), slot = el.dataset.slot; save({ ...p, meals: { ...p.meals, [slot]: p.meals[slot].filter((_, i) => i !== +el.dataset.k) } }); V.closeModal(); };
}
