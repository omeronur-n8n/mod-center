// 44 KPI paneli — Android ui/screens/Kpi.kt ile aynı: hızlı giriş, detay, ayın 1'i planlama, ayarlar & yedekleme.
import * as LF from "./lib/life.js";
import * as KP from "./lib/kpi.js";
import { LifeSettings } from "./lib/settings.js";
import { ymOf, ymAdd, addDays, trunc, one, thousands } from "./lib/dates.js";

const TABS = ["Günlük Hızlı Giriş", "44 KPI Detay Takip", "Ayın 1'i Planlama", "Ayarlar & Yedekleme"];
const TAB_CHIPS = ["Giriş", "Detay", "Ayın 1'i", "Ayarlar"];
const SETTING_KEYS = ["lifeTargets", "lifeOff", "hobbies", "langPlans", "kpiTargets", "kpiFocus", "moneySplit"];

export function installKpi(V) {
  const { ctx, A, F, C, R, ui, st } = V;
  const { S, W, esc, toast, render, todayKey, lifeInputs, fmtLong } = ctx;
  const { page, section, card, chip, numIn, ymLabel, toNum, toNumRaw, openModal, ring, pctTxt } = V.h;
  const fmtNum = (v) => (v === Math.trunc(v) ? thousands(v) : one(v));
  const scoreColor = (s) => (s == null ? "var(--text3)" : s >= 90 ? "var(--lavender)" : s >= 60 ? "var(--warning)" : "var(--critical)");
  const ymName = (ym) => { const t = ymLabel(ym); return t.charAt(0).toLocaleUpperCase("tr") + t.slice(1); };
  const setFocus = (ym, ids) => W.setting("kpiFocus", { ...KP.Kpi.focus(st()), [ym]: ids.slice(0, 3) });
  const setSplit = (m) => W.setting("moneySplit", m);
  const setTarget = (id, v) => { const cur = { ...KP.Kpi.targets(st()) }; if (v == null) delete cur[id]; else cur[id] = v; W.setting("kpiTargets", cur); };
  const setValueAdd = (m) => W.setting("valueAdd", m);

  R.kpi = (tabArg) => {
    const tab = Math.max(0, Math.min(3, Number(tabArg) || 0));
    const i = lifeInputs();
    const body = `<div class="chips">${TAB_CHIPS.map((t, k) => `<a class="chip ${k === tab ? "on" : ""}" href="#/kpi/${k}">${t}</a>`).join("")}</div>
      ${[quickEntry, detail, planning, backup][tab](i)}`;
    return { active: "me", body: page("44 KPI paneli", `10 kategori · ${TABS[tab]}`, body, { back: "#/me" }) };
  };

  /* ---------------- 1) Günlük hızlı giriş ---------------- */
  function quickEntry(i) {
    const t = todayKey();
    if (ui.kpiDate == null || ui.kpiDate > t) ui.kpiDate = t;
    const date = ui.kpiDate, ym = ymOf(date);
    const focus = i.focus[ym] || [];
    const daily = KP.KPIS.filter((k) => ["TICK", "SCORE", "WEEK"].includes(k.type));
    const done = daily.filter((k) => (KP.kpiDay(k, date, i) ?? 0) > 0).length;
    const dates = Array.from({ length: 7 }, (_, k) => addDays(t, -k));
    const rows = (list) => card(list.map((k) => quickRow(k, date, i)).join('<div class="divider" style="margin:0"></div>'));
    return `<div class="chips" style="margin-top:10px">${dates.map((d, k) => `<button class="chip ${d === date ? "on" : ""}" data-a="kpiDate" data-d="${d}">${k === 0 ? "Bugün" : k === 1 ? "Dün" : `${Number(d.slice(8))}.${Number(d.slice(5, 7))}`}</button>`).join("")}</div>
      ${card(`<div class="title-row">${ring(done / daily.length, 64, String(done))}<div><h2>${esc(fmtLong(date))}</h2><p class="muted">${done}/${daily.length} günlük KPI işaretli · tikler ve 1–10 puanlar</p>
        ${focus.length ? `<p class="faint" style="color:var(--lavender)">Ayın odağı: ${focus.map((id) => esc(KP.kpi(id)?.label || id)).join(" · ")}</p>` : ""}</div></div>`, "strong")}
      ${focus.length ? section("⭐ Ayın 3 odağı", rows(focus.map(KP.kpi).filter((k) => k && daily.includes(k)))) : ""}
      ${KP.KPI_CATS.map((c) => { const items = daily.filter((k) => k.cat === c.n && !focus.includes(k.id)); return items.length ? section(`${c.emoji} ${c.n}. ${c.title}`, rows(items)) : ""; }).join("")}
      <p class="faint" style="margin-top:12px">Para, iş-kariyer, varlık, seyahat, değer katma (para/zaman) ve ölçüler aylık KPI'lardır: 2. sekmeden girilir.</p>`;
  }
  function quickRow(k, date, i) {
    const key = KP.kkey(k.id);
    const manual = i.life[date]?.[key];
    const auto = manual == null ? KP.kpiDay(k, date, i) : null;
    const area = k.id === "d_alan" ? (typeof i.valueAdd.area === "string" && i.valueAdd.area.trim() ? `: ${i.valueAdd.area}` : " (alanı 3. sekmede belirle)") : "";
    const autoTxt = auto != null ? ` · otomatik: ${k.type === "SCORE" ? fmtNum(auto) : auto > 0 ? "evet" : "hayır"}` : "";
    let ctl;
    if (k.type !== "SCORE") {
      const on = (manual ?? auto ?? 0) > 0;
      ctl = `<button class="tick ${on ? "on" : ""}" data-a="kpiTick" data-d="${date}" data-k="${key}" data-v="${on ? 0 : 1}">${on ? "✓ Yaptım" : "Yapmadım"}</button>`;
    } else ctl = manual != null ? `<button class="linkish" data-a="kpiClear" data-d="${date}" data-k="${key}">Temizle</button>` : "";
    return `<div class="stack" style="gap:8px;padding:8px 0"><div class="hr"><div class="grow"><strong>${esc(k.label)}</strong><p class="faint">${esc(k.hint + area + autoTxt)}</p></div>${ctl}</div>
      ${k.type === "SCORE" ? `<div class="scale">${Array.from({ length: 10 }, (_, n) => n + 1).map((v) => `<button class="${manual === v ? "on" : ""}" data-a="kpiTick" data-d="${date}" data-k="${key}" data-v="${v}">${v}</button>`).join("")}</div>` : ""}</div>`;
  }
  A.kpiDate = (el) => { ui.kpiDate = el.dataset.d; render(); };
  A.kpiTick = (el) => W.setLife(el.dataset.d, el.dataset.k, Number(el.dataset.v));
  A.kpiClear = (el) => W.setLife(el.dataset.d, el.dataset.k, null);

  /* ---------------- 2) Detay ---------------- */
  const monthBar = (ym, routeFn) => { const cur = ymOf(todayKey()); return `<div class="hr" style="margin-top:10px"><button class="ghost" data-a="${routeFn}" data-ym="${ymAdd(ym, -1)}">‹</button><h2 style="margin:0">${esc(ymName(ym))}</h2>${ym < cur ? `<button class="ghost" data-a="${routeFn}" data-ym="${ymAdd(ym, 1)}">›</button>` : "<span></span>"}</div>`; };
  function detail(i) {
    const t = todayKey();
    ui.kpiYm ||= ymOf(t);
    ui.kpiOpen ||= new Set();
    const ym = ui.kpiYm, r = KP.kpiReport(ym, t, i), focus = i.focus[ym] || [];
    const withData = r.reduce((a, c) => a + c.items.filter((x) => x.pct != null).length, 0);
    return `${monthBar(ym, "kpiYm")}
      ${card(`<div class="title-row">${ring((KP.overall(r) ?? 0) / 100, 72, `%${KP.overall(r) ?? "—"}`)}<div><h2>Gerçekleşen / hedef</h2><p class="muted">${withData}/44 KPI'da veri var</p>
        <div class="chips"><button class="linkish" data-a="kpiOpenAll">Tümünü aç</button><button class="linkish" data-a="kpiCloseAll">Kapat</button></div></div></div>`, "strong")}
      ${r.map((c) => { const open = ui.kpiOpen.has(c.cat.n); return `<div class="glass card" style="margin-top:12px"><button class="hr" style="background:none;border:0;padding:0;text-align:left" data-a="kpiToggle" data-n="${c.cat.n}">
          <span style="font-size:22px">${c.cat.emoji}</span><span class="grow"><strong>${c.cat.n}. ${esc(c.cat.title)}</strong><br><span class="faint">${c.items.length} KPI</span></span>
          <span style="font-size:20px;font-weight:700;color:${scoreColor(c.pct)}">${pctTxt(c.pct)}</span><span class="faint">${open ? "▴" : "▾"}</span></button>
          ${open ? c.items.map((k) => `<div class="stack" style="gap:6px"><div class="hr"><div class="grow"><strong>${focus.includes(k.def.id) ? "⭐ " : ""}${esc(k.def.label)}</strong>
              <p class="muted">Gerçekleşen: ${esc(k.realized)}</p><p class="faint">Hedef: ${esc(k.target)}</p></div>
              <span style="font-weight:700;color:${scoreColor(k.pct)}">${pctTxt(k.pct)}</span><button class="ghost" data-a="kpiEdit" data-id="${k.def.id}" data-ym="${ym}">✎</button></div>
              <div class="pct-bar"><span style="width:${k.pct ?? 0}%;background:${scoreColor(k.pct)}"></span></div></div>`).join("") : ""}</div>`; }).join("")}
      <p class="faint" style="margin-top:12px">Günlük KPI'larda oran ayın geçen günlerine göre hesaplanır; işaretlenmeyen gün yapılmadı sayılır. Para KPI'larında harcama tavanları (yaşam tarzı, hayati) aşılmadıkça %100'dür.</p>`;
  }
  A.kpiYm = (el) => { ui.kpiYm = el.dataset.ym; render(); };
  A.kpiOpenAll = () => { ui.kpiOpen = new Set(KP.KPI_CATS.map((c) => c.n)); render(); };
  A.kpiCloseAll = () => { ui.kpiOpen = new Set(); render(); };
  A.kpiToggle = (el) => { const n = Number(el.dataset.n); if (ui.kpiOpen.has(n)) ui.kpiOpen.delete(n); else ui.kpiOpen.add(n); render(); };
  A.kpiEdit = (el) => {
    const k = KP.kpi(el.dataset.id), ym = el.dataset.ym, i = lifeInputs(), mm = i.months[ym] || {};
    const row = (label, inner) => `<div class="kv"><span class="muted">${esc(label)}</span>${inner}</div>`;
    let body = "";
    if (k.type === "MONEY") body = row("Bu ay gerçekleşen tutar (₺)", numIn(`data-c="kpiMonth" data-ym="${ym}" data-k="${k.source}"`, mm[k.source])) + row("Aylık gelir (₺)", numIn(`data-c="kpiMonth" data-ym="${ym}" data-k="income"`, mm.income));
    else if (k.type === "MONTHAMT") body = row("Bu ay gerçekleşen tutar (₺)", numIn(`data-c="kpiMonth" data-ym="${ym}" data-k="${k.source}"`, mm[k.source])) + `<p class="faint">Para Yönetimi'ndeki Değer Katma kalemiyle aynı tutardır.</p>`;
    else if (k.type === "COUNT") body = row(`Bu ay gerçekleşen (${k.unit})`, numIn(`data-c="kpiMonth" data-ym="${ym}" data-k="${KP.kkey(k.id)}"`, mm[KP.kkey(k.id)]));
    else if (k.type === "GOALS") body = `<a class="ghost block" href="#/life/month/${ym}" data-a="closeModal">Hedefleri ve aylık ilerlemeyi gir</a>`;
    else if (k.type === "WEIGHT") body = `<a class="ghost block" href="#/body" data-a="closeModal">Tartı kaydı ve kilo planı</a>`;
    else body = `<p class="muted">Günlük giriş 1. sekmede.</p>`;
    const tl = ({ TICK: "Hedef: ayın yüzde kaç günü", WEEK: "Hedef: haftaların yüzde kaçı", SCORE: "Hedef: ortalama puan (1–10)", MONEY: "Hedef: gelirin yüzdesi" + (k.ceiling ? " (tavan)" : ""), COUNT: `Hedef: aylık ${k.unit}`, MONTHAMT: "Hedef: aylık tutar (₺)" })[k.type] || "Hedef: ilerleme yüzdesi";
    if (k.type !== "WEIGHT") body += row(tl, numIn(`data-c="kpiTarget" data-id="${k.id}"`, KP.kpiTarget(k, i)));
    openModal(`<h2>${esc(k.label)}</h2>${k.hint ? `<p class="muted">${esc(k.hint)}</p>` : ""}${body}<button class="primary block" data-a="closeModal">Tamam</button>`);
  };
  C.kpiMonth = (el) => W.setLifeMonth(el.dataset.ym, el.dataset.k, toNum(el.value));
  C.kpiTarget = (el) => {
    const k = KP.kpi(el.dataset.id), v = toNumRaw(el.value), i = lifeInputs();
    if (k.type === "MONEY") setSplit({ ...i.split, [k.id.replace(/^m_/, "")]: v ?? k.target });
    else if (k.id === "d_para") setValueAdd({ ...i.valueAdd, amount: v });
    else if (k.id === "d_zaman") setValueAdd({ ...i.valueAdd, hours: v });
    else setTarget(k.id, v);
  };

  /* ---------------- 3) Ayın 1'i planlama ---------------- */
  function planning(i) {
    const t = todayKey(), ym = ymOf(t), prev = ymAdd(ym, -1);
    const cl = KP.monthClosing(prev, t, i);
    const prevFocus = i.focus[prev] || [];
    const withPct = cl.cats.filter((c) => c.pct != null);
    const strong = withPct.reduce((a, c) => (a == null || c.pct > a.pct ? c : a), null), weak = withPct.reduce((a, c) => (a == null || c.pct < a.pct ? c : a), null);
    const mm = i.months[ym] || {}, income = mm.income, split = i.split, total = Object.values(split).reduce((a, b) => a + b, 0);
    const va = i.valueAdd, focus = i.focus[ym] || [];
    return `${section(`Geçen ay kapanış · ${ymName(prev)}`, card(`<div class="title-row">${ring((cl.overall ?? 0) / 100, 70, `%${cl.overall ?? "—"}`)}<div><h2>44 KPI genel gerçekleşme</h2>
        ${strong ? `<p class="muted" style="color:var(--lavender)">En güçlü: ${strong.cat.emoji} ${esc(strong.cat.title)} %${strong.pct}</p>` : ""}
        ${weak ? `<p class="muted" style="color:var(--warning)">En zayıf: ${weak.cat.emoji} ${esc(weak.cat.title)} %${weak.pct}</p>` : ""}</div></div>
      <table class="tbl"><tbody>${cl.cats.map((c) => `<tr><td>${c.cat.emoji} ${c.cat.n}. ${esc(c.cat.title)}</td><td class="r" style="color:${scoreColor(c.pct)}">${pctTxt(c.pct)}</td></tr>`).join("")}</tbody></table>
      ${cl.focus.length ? `<p class="muted">Geçen ayın odak KPI'ları</p>${cl.focus.map((x) => `<p class="faint">⭐ ${esc(x.def.label)}: ${esc(x.realized)} · %${x.pct ?? "—"}</p>`).join("")}` : !prevFocus.length ? `<p class="faint">Geçen ay odak KPI seçilmemişti.</p>` : ""}
      ${cl.best.length ? `<p class="muted" style="color:var(--lavender)">Güçlü 3: ${cl.best.map((x) => `${esc(x.def.label)} %${x.pct}`).join(" · ")}</p><p class="muted" style="color:var(--warning)">Zayıf 3: ${cl.worst.map((x) => `${esc(x.def.label)} %${x.pct}`).join(" · ")}</p>` : ""}
      <a class="ghost block" href="#/karne/${prev}">Geçen ayın karnesini aç</a>`, "strong"))}
    ${section(`Aylık gelir dağılımı · ${ymName(ym)}`, card(`<div class="kv"><span class="muted">Aylık gelir (₺)</span>${numIn(`data-c="kpiMonth" data-ym="${ym}" data-k="income"`, income)}</div>
      ${KP.MONEY_SPLIT.map(([key, label]) => { const p = split[key] ?? 0; return `<div class="hr"><div class="grow"><strong>${esc(label)}</strong><p class="faint">${income != null ? `${fmtNum(Math.round(income * p / 100))} ₺` : "gelir gir"}</p></div>
        <button class="tick" data-a="splitStep" data-k="${key}" data-d="-1">−</button><strong style="width:52px;text-align:center">%${fmtNum(p)}</strong><button class="tick" data-a="splitStep" data-k="${key}" data-d="1">+</button></div>`; }).join("")}
      <h2 style="color:${total === 100 ? "var(--lavender)" : "var(--warning)"}">Toplam %${fmtNum(total)}${total !== 100 ? ` · %100 olmalı (${total > 100 ? "fazla" : "eksik"} %${fmtNum(Math.abs(100 - total))})` : " ✓"}</h2>
      <div class="row2"><button class="ghost" data-a="splitDefault">Varsayılan</button><button class="primary" data-a="budgetMake" ${income != null && income > 0 && total === 100 ? "" : "disabled"}>Bütçe yap</button></div>
      <p class="faint">Bütçe yap: hayati gider ve yaşam tarzı tavanları, öğrenme bütçesi ve birikim oranı hedefi Yaşam karnesine de yazılır.</p>`))}
    ${section("Değer katma · belirle", card(`<label class="field">Alan: değer katacağın konu ya da topluluk<input data-c="vaArea" maxlength="120" value="${esc(typeof va.area === "string" ? va.area : "")}" placeholder="Örn. genç girişimcilere pazarlama mentorluğu"></label>
      <div class="kv"><span class="muted">Para: her ay ayıracağın tutar (₺)</span>${numIn('data-c="vaNum" data-k="amount"', typeof va.amount === "number" ? va.amount : "")}</div>
      ${income != null && income > 0 ? `<p class="faint">Gelir dağılımındaki %${fmtNum(split.give ?? 5)} = ${fmtNum(Math.round(income * (split.give ?? 5) / 100))} ₺</p>` : ""}
      <div class="kv"><span class="muted">Zaman: her ay ayıracağın saat</span>${numIn('data-c="vaNum" data-k="hours"', typeof va.hours === "number" ? va.hours : "")}</div>`))}
    ${section("Ayın 3 odak KPI'ı", card(`<p class="muted">${focus.length ? "Seçili: " + focus.map((id) => esc(KP.kpi(id)?.label || id)).join(" · ") : "Bu ay en çok kıpırdatmak istediğin 3 KPI'ı seç. Geçen ayın zayıfları önerildi."}</p>
      ${!focus.length && cl.worst.length ? `<button class="ghost block" data-a="focusWeak" data-ids="${cl.worst.map((x) => x.def.id).join(",")}">Zayıf 3'ü odak yap</button>` : ""}
      ${KP.KPI_CATS.map((c) => `<p class="faint">${c.emoji} ${esc(c.title)}</p><div class="chips">${KP.KPIS.filter((k) => k.cat === c.n).map((k) => chip(focus.includes(k.id) ? `⭐ ${k.label}` : k.label, focus.includes(k.id), `data-a="focusToggle" data-id="${k.id}"`)).join("")}</div>`).join("")}`))}`;
  }
  A.splitStep = (el) => { const sp = { ...lifeInputs().split }; sp[el.dataset.k] = Math.max(0, Math.min(100, (sp[el.dataset.k] ?? 0) + Number(el.dataset.d))); setSplit(sp); };
  A.splitDefault = () => setSplit(Object.fromEntries(KP.MONEY_SPLIT.map(([k, , d]) => [k, d])));
  A.budgetMake = () => {
    const i = lifeInputs(), ym = ymOf(todayKey()), inc = i.months[ym]?.income; if (!inc) return;
    const amt = (k) => Math.round(inc * (i.split[k] ?? 0) / 100);
    const tg = { ...LifeSettings.targets(st()), essential: amt("essential"), lifestyle: amt("lifestyle"), growth_spend: amt("learning"), save_rate: (i.split.saving ?? 0) + (i.split.growth ?? 0) };
    W.setting("lifeTargets", tg);
    W.putLifeMonth(ym, Object.fromEntries(KP.MONEY_SPLIT.map(([k]) => [`budget_${k}`, amt(k)])));
    toast(`${ymName(ym)} bütçesi kaydedildi`);
  };
  C.vaArea = (el) => setValueAdd({ ...lifeInputs().valueAdd, area: el.value.slice(0, 120) });
  C.vaNum = (el) => setValueAdd({ ...lifeInputs().valueAdd, [el.dataset.k]: toNum(el.value) });
  A.focusWeak = (el) => setFocus(ymOf(todayKey()), el.dataset.ids.split(","));
  A.focusToggle = (el) => {
    const ym = ymOf(todayKey()), f = lifeInputs().focus[ym] || [], id = el.dataset.id;
    if (f.includes(id)) setFocus(ym, f.filter((x) => x !== id));
    else if (f.length < 3) setFocus(ym, [...f, id]);
    else toast("En fazla 3 odak; önce birini çıkar");
  };

  /* ---------------- 4) Ayarlar ve yedekleme ---------------- */
  function backup() {
    return `${section("Veri nerede tutuluyor", card(`<p class="muted">Tüm girişler hesabındaki bulut veritabanına (Firestore) yazılır ve bu bilgisayarda çevrimdışı önbellekte tutulur; internet yokken de girersin, bağlanınca eşitlenir. Telefonla aynı veri.</p>
        <p style="color:var(--lavender)">${Object.keys(S.life).length} gün · ${Object.keys(S.lifeMonths).length} ay · ${S.lifeGoals.length} hedef kayıtlı</p>`))}
      ${section("Yedekleme", card(`<button class="primary block" data-a="jsonExport">JSON olarak dışa aktar</button>
        <label class="ghost block" style="text-align:center;cursor:pointer">JSON içe aktar<input type="file" accept=".json,application/json,text/plain" data-c="jsonImport" hidden></label>
        <a class="ghost block" href="#/charts">Excel'e aktar (.xlsx, grafikli)</a>
        <button class="ghost block" data-a="csvExport">CSV olarak indir (ham veri)</button>
        ${ui.backupMsg ? `<p style="color:var(--lavender)">${esc(ui.backupMsg)}</p>` : ""}
        <p class="faint">JSON: günlük ölçümler, aylık girişler, hedefler, KPI hedefleri, gelir dağılımı, odak KPI'lar ve dil planları. İçe aktarma silmez, birleştirir.</p>`))}
      ${section("KPI ayarları", card(`<button class="linkish" data-a="kpiResetTargets">Tüm KPI hedeflerini varsayılana döndür</button>
        <button class="linkish" data-a="splitDefault">Gelir dağılımını varsayılana döndür (15/10/15/45/5/10)</button>
        <a class="linkish" href="#/life/targets">Yaşam karnesi hedefleri ve alanlar</a>`))}`;
  }
  A.kpiResetTargets = () => { W.setting("kpiTargets", {}); ui.backupMsg = "KPI hedefleri sıfırlandı"; render(); };
  const kdbl = (v) => (Number.isInteger(v) ? v.toFixed(1) : String(v)); // Kotlin Double.toString
  A.jsonExport = () => {
    const s = st();
    const o = { app: "Gelisio", version: 1, exportedAt: new Date().toISOString(),
      life: Object.fromEntries(Object.keys(S.life).sort().map((d) => [d, S.life[d]])),
      lifeMonths: Object.fromEntries(Object.keys(S.lifeMonths).sort().map((k) => [k, S.lifeMonths[k]])),
      lifeGoals: S.lifeGoals.map((g) => ({ id: g.id, cat: g.cat, group: g.group, title: g.title, unit: g.unit, target: g.target, deadline: g.deadline, progress: g.progress, archived: g.archived })),
      settings: Object.fromEntries(SETTING_KEYS.filter((k) => s[k] != null).map((k) => [k, s[k]])) };
    ctx.download(`gelisio-yedek-${todayKey()}.json`, new Blob([JSON.stringify(o, null, 2)], { type: "application/json" }));
    ui.backupMsg = "JSON yedeği kaydedildi"; render();
  };
  C.jsonImport = async (el) => {
    const f = el.files?.[0]; if (!f) return;
    try {
      const o = JSON.parse(await f.text());
      if (o.app !== "Gelisio") throw new Error("Bu bir Gelisio yedeği değil");
      const nums = (x) => Object.fromEntries(Object.entries(x || {}).filter(([, v]) => typeof v === "number"));
      let days = 0, months = 0, goals = 0;
      for (const [k, v] of Object.entries(o.life || {})) if (/^\d{4}-\d{2}-\d{2}$/.test(k)) { W.putLifeDay(k, nums(v)); days++; }
      for (const [k, v] of Object.entries(o.lifeMonths || {})) { W.putLifeMonth(k, nums(v)); months++; }
      for (const g of o.lifeGoals || []) {
        W.saveLifeGoal({ id: g.id || "", cat: g.cat || "career", group: g.group || "fin", title: g.title || "", unit: g.unit || "", target: Number(g.target) || 0,
          deadline: typeof g.deadline === "string" && /^\d{4}-\d{2}-\d{2}$/.test(g.deadline) ? g.deadline : null, progress: nums(g.progress), archived: !!g.archived });
        goals++;
      }
      for (const [k, v] of Object.entries(o.settings || {})) if (SETTING_KEYS.includes(k)) W.setting(k, v);
      ui.backupMsg = `İçe aktarıldı: ${days} gün, ${months} ay, ${goals} hedef (mevcut veriyle birleştirildi)`;
    } catch (e) { ui.backupMsg = "İçe aktarılamadı: " + (e.message || e); }
    el.value = ""; render();
  };
  const csvEsc = (s) => (/[,"\n;]/.test(s) ? `"${s.replace(/"/g, '""')}"` : s);
  const label = (key) => key.startsWith("k_") ? (KP.kpi(key.slice(2)) ? `KPI · ${KP.kpi(key.slice(2)).label}` : key) : key.startsWith("auto_") ? "otomatik · " + key.slice(5) : (LF.metricDef(key)?.label || key);
  A.csvExport = () => {
    const i = lifeInputs(), t = todayKey(); const L = ["\uFEFFtur,tarih,anahtar,ad,deger"];
    for (const d of Object.keys(S.life).sort()) for (const k of Object.keys(S.life[d]).sort()) L.push(`gunluk,${d},${k},${csvEsc(label(k))},${kdbl(S.life[d][k])}`);
    for (const ym of Object.keys(S.lifeMonths).sort()) for (const k of Object.keys(S.lifeMonths[ym]).sort()) L.push(`aylik,${ym},${k},${csvEsc(label(k))},${kdbl(S.lifeMonths[ym][k])}`);
    for (const g of S.lifeGoals) for (const ym of Object.keys(g.progress).sort()) L.push(`hedef,${ym},${g.cat}:${g.group},${csvEsc(`${g.title} (hedef ${kdbl(g.target)} ${g.unit})`)},${kdbl(g.progress[ym])}`);
    L.push("", "kategori,kpi,gerceklesen,hedef,yuzde,ay");
    const months = [...new Set([...Object.keys(S.life).map(ymOf), ...Object.keys(S.lifeMonths).filter((k) => /^\d{4}-\d{2}$/.test(k)), ymOf(t)])].sort();
    for (const ym of months) for (const c of KP.kpiReport(ym, t, i)) for (const k of c.items) L.push(`${csvEsc(c.cat.title)},${csvEsc(k.def.label)},${csvEsc(k.realized)},${csvEsc(k.target)},${k.pct ?? ""},${ym}`);
    ctx.download(`gelisio-kpi-${t}.csv`, new Blob([L.join("\n") + "\n"], { type: "text/csv" }));
    ui.backupMsg = "CSV indirildi"; render();
  };
}
