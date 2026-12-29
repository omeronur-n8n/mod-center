// Yaşam karnesi ekranları — Android ui/screens/Life.kt ile aynı akış.
import * as LF from "./lib/life.js";
import * as KP from "./lib/kpi.js";
import { LifeSettings, HOBBY_IDEAS } from "./lib/settings.js";
import { ymOf, ymAdd, monthDates, ymLength, dayOfMonth, addDays, weekStart, parse, diffDays, trunc, one, thousands } from "./lib/dates.js";

export function installLife(V) {
  const { ctx, A, F, C, R, ui, st } = V;
  const { S, W, esc, toast, render, todayKey, lifeInputs, fmtLong } = ctx;
  const { page, section, card, chip, numIn, n1, ymLabel, toNum, toNumRaw, openModal, ring } = V.h;
  const fmtNum = (v) => (v === Math.trunc(v) ? thousands(v) : one(v));
  const scoreColor = (s) => (s == null ? "var(--text3)" : s >= 90 ? "var(--lavender)" : s >= 60 ? "var(--warning)" : "var(--critical)");
  const ymName = (ym) => { const t = ymLabel(ym); return t.charAt(0).toLocaleUpperCase("tr") + t.slice(1); };

  /* ---------------- Yaşam paneli ---------------- */
  R.life = (b, c) => {
    if (b === "day") return lifeDaily(c);
    if (b === "month") return lifeMonthly(c);
    if (b === "targets") return lifeTargets();
    if (b === "hobbies") return hobbies();
    const t = todayKey(), ym = ymOf(t), i = lifeInputs();
    const r = LF.monthReport(ym, t, i);
    const entered = Object.keys(i.life[t] || {}).filter((k) => !k.startsWith("auto_")).length;
    const hs = LifeSettings.hobbies(st());
    const body = `${card(`<div class="title-row">${ring((r.score ?? 0) / 100, 86, r.score != null ? String(r.score) : "—")}
        <div><h2>Bu ayın gidişatı</h2>
        ${r.best ? `<p class="muted" style="color:var(--lavender)">En iyi: ${r.best.cat.emoji} ${esc(r.best.cat.title)} ${r.best.score}</p>` : ""}
        ${r.worst && r.worst !== r.best ? `<p class="muted" style="color:var(--warning)">En zayıf: ${r.worst.cat.emoji} ${esc(r.worst.cat.title)} ${r.worst.score}</p>` : ""}
        <p class="faint">Bugün ${entered} ölçüm girildi</p></div></div>
      <a class="primary block" href="#/life/day">Bugünü gir</a>
      <a class="ghost block" href="#/kpi/0">44 KPI paneli · hızlı giriş, detay, ayın 1'i, yedek</a>
      <div class="row2"><a class="ghost" href="#/karne/${ym}">Aylık karne</a><a class="ghost" href="#/life/month/${ym}">Ay sonu girişi</a></div>`, "strong")}
      <section class="section"><div class="hr"><h3 style="margin:0">Alanlar</h3><a class="linkish" href="#/life/targets">Hedefler ›</a></div>
      ${r.cats.map((c) => {
        const href = c.cat.key === "lang" ? "#/langs" : ["career", "assets", "money"].includes(c.cat.key) ? `#/life/month/${ym}` : `#/life/day/${c.cat.key}`;
        const sub = c.rows.filter((x) => x.score != null).slice(0, 3).map((x) => `${LF.status(x.score)} ${x.label.split(" · ")[0]}`).join(" · ") || c.note || c.cat.why;
        return `<a class="glass item" href="${href}"><span style="font-size:22px">${c.cat.emoji}</span><div class="grow"><strong>${esc(c.cat.title)}</strong><p class="muted" style="white-space:nowrap;overflow:hidden;text-overflow:ellipsis">${esc(sub)}</p></div>
          <span style="font-size:20px;font-weight:700;color:${scoreColor(c.score)}">${c.score ?? "—"}</span></a>`;
      }).join("")}
      ${i.off.size ? `<p class="faint">Kapalı alanlar: ${[...i.off].map((k) => LF.lifeCat(k)?.title).join(", ")} · Hedefler'den aç.</p>` : ""}</section>
      ${section("Hobiler", `<a class="glass card" href="#/life/hobbies"><p>${hs.length ? esc(hs.join(" · ")) : "Hobi listeni oluştur, öneriler arasından seç"}</p></a>`)}`;
    return { active: "me", body: page("Yaşam karnesi", `${ymName(ym)} · ${dayOfMonth(t)}/${ymLength(ym)}. gün`, body, { back: "#/reports" }) };
  };

  /* ---------------- Günlük giriş ---------------- */
  function lifeDaily(catArg) {
    const t = todayKey();
    if (ui.lifeDate == null || ui.lifeDate > t) ui.lifeDate = t;
    if (catArg !== undefined && ui.lifeCatArg !== catArg) { ui.lifeOnly = catArg || null; ui.lifeCatArg = catArg; }
    const date = ui.lifeDate, i = lifeInputs(), day = i.life[date] || {};
    const shown = (d) => d.input && d.kind !== "MONTH" && !(d.key in LF.SHARED_BY_KPI);
    const cats = LF.LIFE_CATS.filter((c) => !i.off.has(c.key) && c.metrics.some(shown));
    const dates = Array.from({ length: 7 }, (_, k) => addDays(t, -k));
    const body = `<div class="chips">${dates.map((d, k) => `<button class="chip ${d === date ? "on" : ""}" data-a="lifeDate" data-d="${d}">${k === 0 ? "Bugün" : k === 1 ? "Dün" : `${Number(d.slice(8))}.${Number(d.slice(5, 7))}`}</button>`).join("")}</div>
      <div class="chips" style="margin-top:10px">${V.h.chip("Tümü", !ui.lifeOnly, 'data-a="lifeOnly" data-k=""')}${cats.map((c) => V.h.chip(`${c.emoji} ${c.title}`, ui.lifeOnly === c.key, `data-a="lifeOnly" data-k="${c.key}"`)).join("")}</div>
      ${cats.filter((c) => !ui.lifeOnly || c.key === ui.lifeOnly).map((c) => section(`${c.emoji} ${c.title}`,
        card(c.metrics.filter(shown).map((d) => metricInput(d, date, day, i)).join('<div class="divider" style="margin:0"></div>')))).join("")}
      <p class="faint" style="margin-top:14px">Otomatik ölçümler (adım, uyku, derin odak, ekran süresi, akşam kapanışı) kendiliğinden dolar; elle girersen seninki geçerli olur. Enerji, duygusal ve mental sağlık, kafa dağıtma ve sabah rutini 44 KPI hızlı girişinden okunur.</p>
      <a class="ghost block" href="#/kpi/0" style="margin-top:10px">44 KPI hızlı girişi</a>`;
    return { active: "me", body: page("Günlük ölçüm", fmtLong(date), body, { back: "#/life" }) };
  }
  function metricInput(def, date, day, i) {
    const manual = day[def.key];
    const auto = manual == null ? LF.dayValue(def.key, date, i) : null;
    const t = LF.targetOf(def, i.targets);
    const sub = [def.hint || null, auto != null ? "otomatik: " + (def.kind === "BOOL" ? "evet" : fmtNum(auto) + " " + def.unit) + (def.auto ? ` (${def.auto})` : "") : null].filter(Boolean).join(" · ");
    const at = `data-d="${date}" data-k="${def.key}"`;
    let ctl;
    if (def.kind === "BOOL") ctl = `<div class="chips"><button class="tick ${manual === 1 ? "on" : ""}" data-a="lifeSet" ${at} data-v="1">Evet</button><button class="tick ${manual === 0 ? "no" : ""}" data-a="lifeSet" ${at} data-v="0">Hayır</button></div>`;
    else if (def.kind === "SCALE") ctl = `<div class="scale">${[1, 2, 3, 4, 5].map((v) => `<button class="${manual === v ? "on" : ""}" data-a="lifeSet" ${at} data-v="${v}">${v}</button>`).join("")}</div>`;
    else if (def.kind === "TIME") { const hm = manual != null ? `${String(trunc(manual / 60) % 24).padStart(2, "0")}:${String(trunc(manual % 60)).padStart(2, "0")}` : ""; ctl = `<input type="time" value="${hm}" style="max-width:160px" data-c="lifeTime" ${at}>`; }
    else {
      const cur = manual ?? auto;
      ctl = `<div class="hr" style="justify-content:flex-start;gap:8px"><button class="tick" data-a="lifeStep" ${at} data-s="${-def.step}" data-cur="${cur ?? 0}" data-max="${def.max}">−</button>
        <strong style="min-width:56px;text-align:center">${cur != null ? fmtNum(cur) : "—"}</strong>
        <button class="tick" data-a="lifeStep" ${at} data-s="${def.step}" data-cur="${cur ?? 0}" data-max="${def.max}">+</button>
        ${numIn(`data-c="lifeNum" ${at}`, manual != null ? manual : "", { ph: `yaz (${def.unit})`.replace(" ()", "") })}</div>
        ${t > 0 && def.eval !== "NONE" ? `<p class="faint">hedef ${def.higherBetter && def.eval !== "LIMIT" ? "≥ " : "≤ "}${fmtNum(t)} ${esc(def.unit)}</p>` : ""}`;
    }
    return `<div class="stack" style="gap:8px;padding:6px 0"><div class="hr"><div class="grow"><strong>${esc(def.label)}</strong>${sub ? `<p class="faint">${esc(sub)}</p>` : ""}</div>
      ${manual != null ? `<button class="linkish" data-a="lifeClear" ${at}>Temizle</button>` : ""}</div>${ctl}</div>`;
  }
  A.lifeDate = (el) => { ui.lifeDate = el.dataset.d; render(); };
  A.lifeOnly = (el) => { ui.lifeOnly = el.dataset.k || null; render(); };
  A.lifeSet = (el) => W.setLife(el.dataset.d, el.dataset.k, Number(el.dataset.v));
  A.lifeClear = (el) => W.setLife(el.dataset.d, el.dataset.k, null);
  A.lifeStep = (el) => { const max = Number(el.dataset.max); let v = Math.max(0, Number(el.dataset.cur) + Number(el.dataset.s)); if (max > 0) v = Math.min(max, v); W.setLife(el.dataset.d, el.dataset.k, Math.round(v * 100) / 100); };
  C.lifeNum = (el) => W.setLife(el.dataset.d, el.dataset.k, toNumRaw(el.value));
  C.lifeTime = (el) => { const m = /^(\d{1,2}):(\d{2})$/.exec(el.value); W.setLife(el.dataset.d, el.dataset.k, m ? Number(m[1]) * 60 + Number(m[2]) : null); };

  /* ---------------- Ay sonu girişi ---------------- */
  function lifeMonthly(ymArg) {
    const t = todayKey(), cur = ymOf(t);
    const ym = ymArg && /^\d{4}-\d{2}$/.test(ymArg) ? ymArg : cur;
    const i = lifeInputs(), m = S.lifeMonths[ym] || {};
    const money = LF.lifeCat("money");
    const inc = m.income, sav = m.saved;
    const moneyCard = card(money.metrics.filter((d) => d.input).map((d) => {
      const tt = LF.targetOf(d, i.targets);
      return `<div class="stack" style="gap:6px"><div class="kv"><div><strong>${esc(d.label)}</strong>${d.hint ? `<p class="faint">${esc(d.hint)}</p>` : ""}</div>${numIn(`data-c="lifeMonth" data-ym="${ym}" data-k="${d.key}"`, m[d.key], { ph: "₺" })}</div>
        ${["essential", "lifestyle", "growth_spend"].includes(d.key) ? `<p class="faint">${tt > 0 ? `bütçe/hedef ${fmtNum(tt)} ₺` : "Bütçeyi Hedefler'den gir"}</p>` : ""}</div>`;
    }).join("") + (inc != null && inc > 0 && sav != null ? `<h2 style="color:var(--lavender)">Birikim oranı: %${trunc(sav / inc * 100)} · hedef %${trunc(LF.targetOf(money.metrics.find((d) => d.key === "save_rate"), i.targets))}</h2>` : ""));
    const goalsHtml = ["spirit", "career", "assets"].map((ck) => {
      const c = LF.lifeCat(ck);
      const gs = S.lifeGoals.filter((g) => g.cat === ck && !g.archived);
      const empty = ck === "spirit"
        ? "Henüz hedef yok. Örn: İş: \"Satış görüşmesi tekniği\" %100 · Sosyal: \"Topluluk önünde konuşma\" · Tutku: \"Hat sanatı temel kurs\" · Dini: \"Bir tefsir dersini bitir\". Birim % olursa her ay ilerleme yüzdesini girersin."
        : "Henüz hedef yok. Örn: \"Aylık ciro\" 100.000 ₺, \"Yeni müşteri\" 3 adet, \"Acil durum fonu\" 6 aylık gider.";
      return `<section class="section"><div class="hr"><h3 style="margin:0">${c.emoji} ${esc(c.title)}</h3><button class="linkish" data-a="goalEdit" data-cat="${ck}">Hedef ekle</button></div>
        ${gs.length ? c.goalGroups.map(([gk, gl]) => {
          const list = gs.filter((g) => g.group === gk);
          if (!list.length) return "";
          return `<p class="muted">${esc(gl)}</p>` + list.map((g) => {
            const v = LF.goalValueAt(g, ym);
            return card(`<div class="hr"><div class="grow"><strong>${esc(g.title)}</strong><p class="faint">Hedef ${fmtNum(g.target)} ${esc(g.unit)}${g.deadline ? ` · ${Number(g.deadline.slice(5, 7))}/${g.deadline.slice(0, 4)}` : ""}${v != null ? ` · %${g.target > 0 ? trunc(v / g.target * 100) : 0}` : ""}</p></div>
              <button class="linkish" data-a="goalEdit" data-id="${g.id}">Düzenle</button></div>
              <div class="kv"><span class="muted">${esc(ymName(ym))} değeri (${esc(g.unit)})</span>${numIn(`data-c="goalProg" data-id="${g.id}" data-ym="${ym}"`, g.progress[ym])}</div>`);
          }).join("");
        }).join("") : `<p class="faint">${esc(empty)}</p>`}</section>`;
    }).join("");
    const body = `<div class="hr"><a class="ghost" href="#/life/month/${ymAdd(ym, -1)}">‹</a><h2 style="margin:0">${esc(ymName(ym))}</h2>${ym < cur ? `<a class="ghost" href="#/life/month/${ymAdd(ym, 1)}">›</a>` : "<span></span>"}</div>
      ${section(`${money.emoji} ${money.title}`, moneyCard)}${goalsHtml}`;
    return { active: "me", body: page("Ay sonu girişi", ymName(ym), body, { back: "#/life" }) };
  }
  C.lifeMonth = (el) => W.setLifeMonth(el.dataset.ym, el.dataset.k, toNum(el.value));
  C.goalProg = (el) => {
    const g = S.lifeGoals.find((x) => x.id === el.dataset.id); if (!g) return;
    const v = toNum(el.value); const p = { ...g.progress };
    if (v == null) delete p[el.dataset.ym]; else p[el.dataset.ym] = v;
    W.saveLifeGoal({ ...g, progress: p });
  };
  A.goalEdit = (el) => {
    const g = el.dataset.id ? S.lifeGoals.find((x) => x.id === el.dataset.id) : null;
    const cat = g ? g.cat : el.dataset.cat;
    const c = LF.lifeCat(cat);
    const group = g ? g.group : c.goalGroups[0][0];
    openModal(`<form data-f="lifeGoal" class="stack">
      <h2>${g ? "Hedefi düzenle" : "Yeni hedef"}</h2>
      <input type="hidden" name="id" value="${g?.id || ""}"><input type="hidden" name="cat" value="${cat}">
      <div class="checks">${c.goalGroups.map(([k, l]) => `<label><input type="radio" name="group" value="${k}" ${k === group ? "checked" : ""}>${esc(l.replace(/ hedefleri$/, ""))}</label>`).join("")}</div>
      <label class="field">Hedef<input name="title" maxlength="60" required value="${esc(g?.title || "")}" placeholder="Örn. Aylık ciro"></label>
      <div class="row2"><label class="field">Hedef değer<input name="target" inputmode="decimal" value="${g && g.target > 0 ? g.target : ""}"></label>
        <label class="field">Birim<input name="unit" maxlength="10" value="${esc(g?.unit || (cat === "spirit" ? "%" : "₺"))}"></label></div>
      <label class="field">Son tarih (isteğe bağlı)<input type="date" name="deadline" value="${g?.deadline || ""}"></label>
      <div class="row2"><button type="button" class="ghost" data-a="closeModal">Vazgeç</button><button class="primary" type="submit">Kaydet</button></div>
      ${g ? `<button type="button" class="linkish" style="color:var(--critical)" data-a="goalDelete" data-id="${g.id}">Hedefi sil</button>` : ""}</form>`);
  };
  F.lifeGoal = (fd) => {
    const title = String(fd.get("title") || "").trim(); if (!title) return toast("Hedef adı gerekli");
    const id = fd.get("id");
    const old = id ? S.lifeGoals.find((x) => x.id === id) : null;
    W.saveLifeGoal({ ...(old || { progress: {}, archived: false }), id: id || "", cat: fd.get("cat"), group: fd.get("group"), title, unit: String(fd.get("unit") || "").trim(),
      target: toNumRaw(fd.get("target")) ?? 0, deadline: fd.get("deadline") || null });
    V.closeModal(); render(); toast("Hedef kaydedildi");
  };
  A.goalDelete = (el) => { if (!confirm("Bu hedef silinsin mi?")) return; W.deleteLifeGoal(el.dataset.id); V.closeModal(); render(); };

  /* ---------------- Hedefler ve alanlar ---------------- */
  function lifeTargets() {
    const s = st(), targets = LifeSettings.targets(s), off = LifeSettings.off(s);
    const hint = (d) => ({ RATE: "Ayın en az yüzde kaçı \"evet\" olsun", SD: `Günler arası en fazla sapma (${d.unit.replace(/ sapma$/, "")})`, LIMIT: `Günlük üst limit (${d.unit})`, COUNT: "Ayda en fazla kaç gün", SUM: `Aylık toplam (${d.unit})` })[d.eval]
      || `${d.higherBetter ? "En az" : "En fazla"} (${d.unit})`;
    const body = LF.LIFE_CATS.map((c) => section(`${c.emoji} ${c.title}`, card(`<label class="inline-check"><input type="checkbox" data-c="lifeOff" data-k="${c.key}" ${off.has(c.key) ? "" : "checked"}>Karnede göster</label>
      ${c.metrics.filter((d) => d.eval !== "NONE" && d.key !== "active").map((d) => `<div class="kv"><div><strong>${esc(d.label)}</strong><p class="faint">${esc(hint(d))}${d.target <= 0 ? " · varsayılan yok" : ` · varsayılan ${fmtNum(d.target)}`}</p></div>
        ${numIn(`data-c="lifeTarget" data-k="${d.key}"`, targets[d.key] ?? (d.target > 0 ? d.target : ""))}</div>`).join("")}
      ${c.key === "walk" ? `<p class="faint">Adım hedefi Seviyeler ve görünüm sayfasındaki adım hedefiyle aynı.</p>` : ""}
      ${c.key === "lang" ? `<p class="faint">Dil hedefleri her dilin kendi ayarındaki günlük dakika ve kelime hedefinden gelir.</p>` : ""}`))).join("");
    return { active: "me", body: page("Hedefler ve alanlar", "Karnede hangi değerin tam puan sayılacağı", body, { back: "#/life" }) };
  }
  C.lifeOff = (el) => { const cur = LifeSettings.off(st()); if (el.checked) cur.delete(el.dataset.k); else cur.add(el.dataset.k); W.setting("lifeOff", [...cur]); };
  C.lifeTarget = (el) => { const cur = { ...LifeSettings.targets(st()) }; const v = toNumRaw(el.value); if (v == null) delete cur[el.dataset.k]; else cur[el.dataset.k] = v; W.setting("lifeTargets", cur); };

  /* ---------------- Hobiler ---------------- */
  function hobbies() {
    const hs = LifeSettings.hobbies(st()), t = todayKey(), i = lifeInputs();
    const month = monthDates(ymOf(t), t).reduce((a, d) => a + (LF.dayValue("hobby_min", d, i) ?? 0), 0);
    const body = section("Listem", card(`${hs.length ? `<div class="chips">${hs.map((h) => `<span class="tag">${esc(h)} <button class="linkish" data-a="hobbyToggle" data-h="${esc(h)}" title="Kaldır">✕</button></span>`).join("")}</div>` : `<p class="muted">Henüz hobi yok.</p>`}
      <form data-f="hobbyAdd" class="hr"><input name="h" maxlength="40" placeholder="Örn. Resim"><button class="ghost" type="submit">Ekle</button></form>`))
      + `<a class="ghost block" href="#/project/new/hobby" style="margin-top:12px">Hobi projesi aç (seans ve beceri takibi)</a>`
      + section("Öneriler", HOBBY_IDEAS.map(([g, items]) => `<p class="muted">${esc(g)}</p><div class="chips">${items.map((h) => V.h.chip(h, hs.includes(h), `data-a="hobbyToggle" data-h="${esc(h)}"`)).join("")}</div>`).join(""));
    return { active: "me", body: page("Hobiler", `Bu ay ${fmtNum(month)} dk hobi`, body, { back: "#/life" }) };
  }
  A.hobbyToggle = (el) => { const hs = LifeSettings.hobbies(st()); const h = el.dataset.h; W.setting("hobbies", hs.includes(h) ? hs.filter((x) => x !== h) : [...hs, h]); };
  F.hobbyAdd = (fd) => { const h = String(fd.get("h") || "").trim(); if (!h) return; const hs = LifeSettings.hobbies(st()); if (!hs.includes(h)) W.setting("hobbies", [...hs, h]); };

  /* ---------------- Aylık karne ---------------- */
  R.karne = (ymArg) => {
    const t = todayKey(), cur = ymOf(t);
    const ym = ymArg && /^\d{4}-\d{2}$/.test(ymArg) ? ymArg : (dayOfMonth(t) <= 3 ? ymAdd(cur, -1) : cur);
    const i = lifeInputs();
    const r = LF.monthReport(ym, t, i), prev = LF.monthReport(ymAdd(ym, -1), t, i);
    const kr = KP.kpiReport(ym, t, i), kprev = KP.kpiReport(ymAdd(ym, -1), t, i);
    const d = r.score != null && prev.score != null ? r.score - prev.score : null;
    const tblRow = (label, a, b, color) => `<tr><td>${esc(label)}</td><td class="r" style="color:${color};font-weight:600">${a}</td><td class="r">${b}</td></tr>`;
    const catTable = (c) => section(`${c.cat.emoji} ${c.cat.title}${c.score != null ? ` · ${c.score}/100` : ""}`, card(!c.rows.length
      ? `<p class="muted">${esc(c.note || "Bu ay veri yok.")}</p>${["career", "assets"].includes(c.cat.key) ? `<a class="linkish" href="#/life/month/${ym}">Hedef ekle</a>` : ""}`
      : `<table class="tbl"><thead><tr><th>Ölçüt</th><th>Hedef</th><th>Sonuç</th><th></th></tr></thead><tbody>${c.rows.map((x) => `<tr><td><strong>${esc(x.label)}</strong><br><span class="faint">${x.days} gün${x.prev != null ? ` · önceki: ${esc(x.prev)}` : ""}</span></td>
        <td class="muted">${esc(x.target)}</td><td>${esc(x.result)}${x.trend === 1 ? " ▲" : x.trend === -1 ? " ▼" : ""}</td><td class="r">${LF.status(x.score)}</td></tr>`).join("")}</tbody></table>`));
    const body = `<div class="hr"><a class="ghost" href="#/karne/${ymAdd(ym, -1)}">‹</a><h2 style="margin:0">${esc(ymName(ym))}</h2>${ym < cur ? `<a class="ghost" href="#/karne/${ymAdd(ym, 1)}">›</a>` : "<span></span>"}</div>
      ${card(`<div class="title-row">${ring((r.score ?? 0) / 100, 96, r.score != null ? String(r.score) : "—")}<div><h2>Genel puan</h2>
        ${d != null ? `<p class="muted" style="color:${d >= 0 ? "var(--lavender)" : "var(--warning)"}">${d >= 0 ? "▲ +" : "▼ "}${d} geçen aya göre</p>` : ""}
        ${r.best ? `<p class="muted">Güçlü: ${r.best.cat.emoji} ${esc(r.best.cat.title)}</p>` : ""}
        ${r.worst && r.worst !== r.best ? `<p class="muted" style="color:var(--warning)">Önce bunu düzelt: ${r.worst.cat.emoji} ${esc(r.worst.cat.title)}</p>` : ""}</div></div>`, "strong")}
      <section class="section"><div class="hr"><h3 style="margin:0">44 KPI · 10 kategori</h3><a class="linkish" href="#/kpi/1">Detay ›</a></div>
        ${card(`<table class="tbl"><thead><tr><th>Kategori</th><th class="r">Bu ay</th><th class="r">Geçen ay</th></tr></thead><tbody>
          ${kr.map((c, k) => tblRow(`${c.cat.emoji} ${c.cat.n}. ${c.cat.title}`, V.h.pctTxt(c.pct), V.h.pctTxt(kprev[k].pct), scoreColor(c.pct))).join("")}
          ${tblRow("Genel", V.h.pctTxt(KP.overall(kr)), V.h.pctTxt(KP.overall(kprev)), scoreColor(KP.overall(kr)))}</tbody></table>`)}</section>
      ${section("Alan puanları", card(`<table class="tbl"><thead><tr><th>Alan</th><th class="r">Bu ay</th><th class="r">Geçen ay</th></tr></thead><tbody>
        ${r.cats.map((c) => tblRow(`${c.cat.emoji} ${c.cat.title}`, c.score ?? "—", prev.cats.find((p) => p.cat.key === c.cat.key)?.score ?? "—", scoreColor(c.score))).join("")}</tbody></table>`))}
      ${r.cats.map(catTable).join("")}
      <div class="row2" style="margin-top:14px"><button class="ghost" data-a="karneCopy" data-ym="${ym}">Tabloyu kopyala</button><button class="ghost" data-a="karneSave" data-ym="${ym}">Markdown olarak kaydet</button></div>
      <p class="faint" style="margin-top:10px">✅ hedefte · 🟡 %60+ · 🔴 altında · Gün = veri girilen gün sayısı. Veri olmayan ölçüt puana katılmaz.</p>`;
    return { active: "me", body: page("Aylık karne", ymName(ym), body, { back: "#/reports" }) };
  };
  const karneText = (ym) => { const t = todayKey(), i = lifeInputs(); return LF.reportMarkdown(LF.monthReport(ym, t, i)) + "\n" + KP.kpiMarkdown(ym, KP.kpiReport(ym, t, i), i.focus[ym] || []); };
  A.karneCopy = async (el) => { await navigator.clipboard.writeText(karneText(el.dataset.ym)); toast("Karne panoya kopyalandı"); };
  A.karneSave = (el) => ctx.download(`gelisio-karne-${el.dataset.ym}.md`, new Blob([karneText(el.dataset.ym)], { type: "text/markdown" }));

  /* ---------------- Dil detayı ---------------- */
  R.lang = (key) => {
    const s = st(), t = todayKey(), ym = ymOf(t);
    const def = lifeInputs().langs.find((l) => l.key === key);
    if (!def) return null;
    const cfg = ctx.T.langCfg(S.profile, key), plan = LifeSettings.langPlan(s, key);
    const logs = S.langLogs.filter((l) => l.lang === key);
    const monthLogs = logs.filter((l) => l.date.slice(0, 7) === ym);
    const ws = weekStart(t), weekLogs = logs.filter((l) => l.date >= ws);
    ui.skill ||= "Dinleme";
    const lvl = Math.max(0, LF.CEFR.indexOf(plan.level)), tgt = Math.max(lvl, LF.CEFR.indexOf(plan.target));
    const need = (tgt - lvl) * (["ar", "ot", "ru"].includes(key) ? 220 : 160);
    const done = trunc(logs.reduce((a, l) => a + l.minutes, 0) / 60);
    let perDayTxt = "";
    if (plan.targetDate) { const left = Math.max(1, diffDays(t, plan.targetDate)); const perDay = trunc(Math.max(0, need - done) * 60 / left); perDayTxt = `<p class="muted" style="color:${perDay > cfg.goalMin ? "var(--warning)" : "var(--lavender)"}">Tarihe yetişmek için günde ~${perDay} dk gerekir (şu anki hedefin ${cfg.goalMin} dk)</p>`; }
    const weekBy = {}; for (const l of weekLogs) { const k = LF.skillOf(l.kind); weekBy[k] = (weekBy[k] || 0) + l.minutes; }
    const road = LF.langRoadmap(key, def.label);
    const levels = LF.CEFR.slice(1).filter((l) => LF.CEFR.indexOf(l) <= Math.max(1, LF.CEFR.indexOf(plan.target)));
    const has = (id) => plan.done.includes(id);
    const body = `${card(`<p class="muted">Seviye</p><div class="chips">${LF.CEFR.map((l) => V.h.chip(l, plan.level === l, `data-a="langPlan" data-k="${key}" data-f="level" data-v="${l}"`)).join("")}</div>
      <p class="muted">Hedef seviye</p><div class="chips">${LF.CEFR.slice(1).map((l) => V.h.chip(l, plan.target === l, `data-a="langPlan" data-k="${key}" data-f="target" data-v="${l}"`)).join("")}</div>
      <label class="field">Hedef tarih<input type="date" value="${plan.targetDate || ""}" data-c="langDate" data-k="${key}" style="max-width:200px"></label>
      <p class="muted">Hedefe kabaca ${need} saat çalışma · şu ana kadar ${done} saat kayıtlı</p>${perDayTxt}
      <p class="faint">Saat tahmini CEFR basamak başına yaygın kabul edilen aralıktır; kişiye göre değişir.</p>`, "strong")}
      ${section("Neden öğreniyorum", card(`<textarea data-c="langWhy" data-k="${key}" maxlength="300" placeholder="Örn. Rusya'daki müşterilerle konuşmak">${esc(plan.why)}</textarea>`))}
      ${section(`Beceri kaydı · bugün ${ctx.T.langMinutes(S.langLogs, key, t, t)} dk`, card(`<div class="chips">${LF.LANG_SKILLS.map((x) => V.h.chip(x, ui.skill === x, `data-a="langSkill" data-v="${x}"`)).join("")}</div>
        <div class="chips">${[10, 20, 30, 45].map((m) => `<button class="ghost" data-a="langAddSkill" data-k="${key}" data-m="${m}">+${m}</button>`).join("")}</div>`))}
      ${section("Haftalık beceri planı", card(LF.LANG_SKILLS.map((x) => { const goal = plan.skills[x] || 0, got = weekBy[x] || 0; return `<div class="hr"><span class="grow">${x}</span><span class="muted" style="width:80px;color:${goal > 0 && got >= goal ? "var(--lavender)" : ""}">${got}/${goal} dk</span><button class="tick" data-a="langSkillPlan" data-k="${key}" data-s="${x}" data-d="-15">−</button><button class="tick" data-a="langSkillPlan" data-k="${key}" data-s="${x}" data-d="15">+</button></div>`; }).join("")
        + (weekBy.Genel ? `<p class="faint">Beceri seçilmeden kaydedilen: ${weekBy.Genel} dk</p>` : "")
        + `<p class="faint">Toplam plan: ${Object.values(plan.skills).reduce((a, b) => a + b, 0)} dk/hafta · günlük hedefin ${cfg.goalMin * 7} dk/hafta eder</p>`))}
      ${section("Bu ay", card(`<p>${monthLogs.reduce((a, l) => a + l.minutes, 0)} dk · ${new Set(monthLogs.map((l) => l.date)).size} aktif gün · ${S.words.filter((w) => w.lang === key && w.createdAt.slice(0, 7) === ym).length} yeni kelime · bugün ${S.words.filter((w) => w.lang === key && w.due <= t).length} kart tekrar</p>
        <a class="ghost block" href="#/vocab/${key}">Kelime kartları</a>`))}
      ${section("Yol haritası", card(road.map((x, k) => `<div class="hr" style="justify-content:flex-start"><button class="tick ${has(`road:${k}`) ? "on" : ""}" data-a="langDone" data-k="${key}" data-id="road:${k}">${has(`road:${k}`) ? "✓" : k + 1}</button><span style="color:${has(`road:${k}`) ? "var(--text2)" : ""}">${esc(x)}</span></div>`).join("")
        + `<p class="faint">${road.filter((_, k) => has(`road:${k}`)).length}/${road.length} adım</p>`))}
      ${section("Yapabilirim listesi", levels.map((l) => { const items = LF.CAN_DO[l] || []; const got = items.filter((_, k) => has(`${l}:${k}`)).length;
        return card(`<div class="hr"><h2 style="margin:0">${l}</h2><span class="tag ${got === items.length ? "lav" : ""}">${got}/${items.length}</span></div>
          ${items.map((x, k) => `<label class="inline-check"><input type="checkbox" data-c="langCan" data-k="${key}" data-id="${l}:${k}" ${has(`${l}:${k}`) ? "checked" : ""}>${esc(x)}</label>`).join("")}
          ${got === items.length && LF.CEFR.indexOf(plan.level) < LF.CEFR.indexOf(l) ? `<button class="linkish" data-a="langPlan" data-k="${key}" data-f="level" data-v="${l}">Seviyemi ${l} yap</button>` : ""}`); }).join("<div style='height:10px'></div>"))}
      ${section("Kaynaklar", card(`${plan.resources.map((r, k) => `<div class="hr"><span>${esc(r)}</span><button class="linkish" data-a="langRes" data-k="${key}" data-i="${k}">Sil</button></div>`).join("")}
        <form data-f="langRes" class="hr"><input type="hidden" name="k" value="${key}"><input name="r" maxlength="80" placeholder="Örn. Busuu, kurs kitabı, YouTube kanalı"><button class="ghost">Ekle</button></form>`))}`;
    return { active: "me", body: page(`${def.flag} ${def.label}`, `${plan.level} → ${plan.target}${plan.targetDate ? ` · ${Number(plan.targetDate.slice(5, 7))}/${plan.targetDate.slice(0, 4)}` : ""}`, body, { back: "#/langs" }) };
  };
  const savePlan = (key, p) => { const all = { ...((st().langPlans) || {}) }; all[key] = { level: p.level, target: p.target, targetDate: p.targetDate, why: p.why, resources: p.resources, skills: p.skills, done: p.done }; return W.setting("langPlans", all); };
  const planOf = (key) => LifeSettings.langPlan(st(), key);
  A.langPlan = (el) => { const p = planOf(el.dataset.k); const v = el.dataset.v;
    if (el.dataset.f === "level") { p.level = v; if (LF.CEFR.indexOf(p.target) < LF.CEFR.indexOf(v)) p.target = v; } else p.target = v; savePlan(el.dataset.k, p); };
  C.langDate = (el) => { const p = planOf(el.dataset.k); p.targetDate = el.value || null; savePlan(el.dataset.k, p); };
  C.langWhy = (el) => { const p = planOf(el.dataset.k); p.why = el.value.slice(0, 300); savePlan(el.dataset.k, p); };
  A.langSkill = (el) => { ui.skill = el.dataset.v; render(); };
  A.langAddSkill = async (el) => { await ctx.addLangLog(el.dataset.k, Number(el.dataset.m), ui.skill); toast(`${ui.skill} +${el.dataset.m} dk`); };
  A.langSkillPlan = (el) => { const p = planOf(el.dataset.k); p.skills = { ...p.skills, [el.dataset.s]: Math.max(0, (p.skills[el.dataset.s] || 0) + Number(el.dataset.d)) }; savePlan(el.dataset.k, p); };
  A.langDone = (el) => { const p = planOf(el.dataset.k); const id = el.dataset.id; p.done = p.done.includes(id) ? p.done.filter((x) => x !== id) : [...p.done, id]; savePlan(el.dataset.k, p); };
  C.langCan = (el) => { const p = planOf(el.dataset.k); const id = el.dataset.id; p.done = el.checked ? [...new Set([...p.done, id])] : p.done.filter((x) => x !== id); savePlan(el.dataset.k, p); };
  A.langRes = (el) => { const p = planOf(el.dataset.k); p.resources = p.resources.filter((_, k) => k !== Number(el.dataset.i)); savePlan(el.dataset.k, p); };
  F.langRes = (fd) => { const r = String(fd.get("r") || "").trim(); if (!r) return; const k = fd.get("k"); const p = planOf(k); p.resources = [...p.resources, r]; savePlan(k, p); };
}
