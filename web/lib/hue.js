// Çaktırmadan sürekli değişen tema rengi — Android ui/theme/Hue.kt ile aynı algoritma.
// Ton ~20 dakikada bir tur atar; 21:00–06:00 arası sıcak bantta (5° ± 30°) kalır. Yalnızca pencere görünürken ilerler.
export const START = 349;
export const ICON_HUES = [349, 49, 109, 169, 229, 289];
const KEY = "gelisio_theme";
const norm = (x) => ((x % 360) + 360) % 360;
function approach(a, b, max) { let d = norm(b - a); if (d > 180) d -= 360; return norm(a + Math.max(-max, Math.min(max, d))); }
const isNight = (t = new Date()) => t.getHours() >= 21 || t.getHours() < 6;
function lightFix(h) { let d = Math.abs(norm(h - 100)); if (d > 180) d = 360 - d; return d < 60 ? -0.06 * (1 - d / 60) : 0; }
const hsl = (h, s, l, a = 1) => `hsla(${h.toFixed(1)}, ${(s * 100).toFixed(1)}%, ${(l * 100).toFixed(1)}%, ${a})`;
export const accent = (h) => hsl(h, 0.5, 0.6 + lightFix(h));
export const accentDeep = (h) => hsl(h, 0.48, 0.34 + lightFix(h) / 2);
export const soft = (h) => hsl(norm(h + 12), 0.55, 0.8 + lightFix(h) / 2);

const st = (() => { try { return JSON.parse(localStorage.getItem(KEY) || "{}"); } catch { return {}; } })();
export const Hue = {
  h: typeof st.h === "number" ? st.h : START,
  frozen: !!st.frozen,
  iconFollow: st.iconFollow !== false,
  save() { try { localStorage.setItem(KEY, JSON.stringify({ h: Hue.h, frozen: Hue.frozen, iconFollow: Hue.iconFollow })); } catch { /* özel pencere */ } },
  step(secs) {
    if (Hue.frozen) return;
    const per = 360 / 1200;
    if (isNight()) Hue.h = approach(Hue.h, norm(5 + 30 * Math.sin(Date.now() / 1000 / 1200 * 2 * Math.PI)), per * secs);
    else Hue.h = norm(Hue.h - per * secs);
  },
  apply() {
    const h = Hue.h, r = document.documentElement.style;
    r.setProperty("--bgTop", hsl(h, 0.38, 0.10));
    r.setProperty("--bgBottom", hsl(h, 0.30, 0.035));
    r.setProperty("--mint", accent(h));
    r.setProperty("--mintDeep", accentDeep(h));
    r.setProperty("--lavender", soft(h));
    r.setProperty("--glass", hsl(h, 0.5, 0.6, 0.08));
    r.setProperty("--glassStrong", hsl(h, 0.55, 0.62, 0.15));
    r.setProperty("--stroke", hsl(norm(h + 12), 0.6, 0.8, 0.16));
    r.setProperty("--shine", hsl(norm(h + 12), 0.6, 0.85, 0.32));
    r.setProperty("--surface", hsl(h, 0.32, 0.11));
    document.querySelector('meta[name="theme-color"]')?.setAttribute("content", hsl(h, 0.30, 0.035));
    for (const s of document.querySelectorAll("stop[data-hue]")) s.setAttribute("stop-color", s.dataset.hue === "deep" ? accentDeep(h) : s.dataset.hue === "soft" ? soft(h) : accent(h));
    for (const c of document.querySelectorAll("circle[data-hue='soft']")) c.setAttribute("fill", soft(h));
    Hue.syncIcon();
  },
  /** Simge rengi (Android IconSwitcher gibi 6 tondan en yakını); kapalıysa temel kırmızı. */
  iconIndex() {
    if (!Hue.iconFollow) return 0;
    let best = 0, bd = 999;
    ICON_HUES.forEach((x, k) => { let d = Math.abs(norm(Hue.h - x)); if (d > 180) d = 360 - d; if (d < bd) { bd = d; best = k; } });
    return best;
  },
  syncIcon() {
    const n = Hue.iconIndex(), link = document.querySelector('link[rel="icon"]');
    if (!link || link.dataset.n === String(n)) return;
    link.dataset.n = String(n); link.href = `icons/icon_h${n}.png`;
  },
  start() {
    Hue.apply();
    let n = 0;
    setInterval(() => {
      if (document.visibilityState !== "visible") return;
      Hue.step(10); Hue.apply();
      if (++n % 6 === 0) Hue.save();
    }, 10000);
    document.addEventListener("visibilitychange", () => { if (document.visibilityState === "hidden") Hue.save(); });
  },
};

/** "G" işareti: Android GelisioLogo ile aynı geometri; renkleri akan temadan alır. */
let logoN = 0;
export function logoSvg(size = 40) {
  const id = "lg" + (++logoN);
  const h = Hue.h;
  return `<svg class="logo" width="${size}" height="${size}" viewBox="0 0 100 100" aria-label="Gelisio">
    <defs><linearGradient id="${id}" gradientUnits="userSpaceOnUse" x1="0" y1="0" x2="100" y2="100"><stop offset="0" data-hue="accent" stop-color="${accent(h)}"/><stop offset=".5" data-hue="accent" stop-color="${accent(h)}"/><stop offset="1" data-hue="deep" stop-color="${accentDeep(h)}"/></linearGradient></defs>
    <path d="M79 54 A33 33 0 1 1 68.08 29.48" fill="none" stroke="url(#${id})" stroke-width="15" stroke-linecap="round"/>
    <line x1="47.65" y1="54" x2="79" y2="54" stroke="url(#${id})" stroke-width="15" stroke-linecap="round"/>
    <circle cx="79.99" cy="21.18" r="8.25" data-hue="soft" fill="${soft(h)}"/></svg>`;
}
