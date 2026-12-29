// Tarihler "yyyy-mm-dd", aylar "yyyy-mm" metni olarak tutulur (Firestore belge kimlikleriyle aynı).
const pad = (n) => String(n).padStart(2, "0");
export const key = (d) => `${d.getFullYear()}-${pad(d.getMonth() + 1)}-${pad(d.getDate())}`;
export const parse = (s) => { const [y, m, d] = s.split("-").map(Number); return new Date(y, m - 1, d || 1); };
export const addDays = (s, n) => { const d = parse(s); d.setDate(d.getDate() + n); return key(d); };
export const diffDays = (a, b) => Math.round((parse(b) - parse(a)) / 86400000);
export const dow = (s) => ((parse(s).getDay() + 6) % 7) + 1; // 1 = Pzt
export const weekStart = (s) => addDays(s, -(dow(s) - 1));
export const weekKey = (s) => {
  const d = parse(s);
  const t = new Date(Date.UTC(d.getFullYear(), d.getMonth(), d.getDate()));
  const day = t.getUTCDay() || 7;
  t.setUTCDate(t.getUTCDate() + 4 - day);
  const y = t.getUTCFullYear();
  const w = Math.ceil(((t - Date.UTC(y, 0, 1)) / 86400000 + 1) / 7);
  return `${y}-W${pad(w)}`;
};
export const ymOf = (s) => s.slice(0, 7);
export const ymAdd = (ym, n) => { const [y, m] = ym.split("-").map(Number); const d = new Date(y, m - 1 + n, 1); return `${d.getFullYear()}-${pad(d.getMonth() + 1)}`; };
export const ymLength = (ym) => { const [y, m] = ym.split("-").map(Number); return new Date(y, m, 0).getDate(); };
export const ymEnd = (ym) => `${ym}-${pad(ymLength(ym))}`;
export const dayOfMonth = (s) => Number(s.slice(8, 10));
export const dayOfYear = (s) => diffDays(`${s.slice(0, 4)}-01-01`, s) + 1;
export const year = (s) => Number(s.slice(0, 4));
export function monthDates(ym, today) {
  const end = ymEnd(ym) < today ? ymEnd(ym) : today;
  const out = [];
  for (let d = `${ym}-01`; d <= end; d = addDays(d, 1)) out.push(d);
  return out;
}
export const range = (a, b) => { const o = []; for (let d = a; d <= b; d = addDays(d, 1)) o.push(d); return o; };
export const lastMonths = (n, today) => Array.from({ length: n }, (_, k) => ymAdd(ymOf(today), -(n - 1 - k)));
// Kotlin'deki sayı yardımcıları: toInt() sıfıra doğru keser.
export const trunc = Math.trunc;
export const clamp = (v, a, b) => Math.min(b, Math.max(a, v));
export const avg = (xs) => xs.reduce((a, b) => a + b, 0) / xs.length;
export const sum = (xs) => xs.reduce((a, b) => a + b, 0);
/** Java "%,d" (Türkçe nokta) */
export const thousands = (v) => { const n = trunc(v); const s = String(Math.abs(n)).replace(/\B(?=(\d{3})+(?!\d))/g, "."); return n < 0 ? "-" + s : s; };
/** Java "%.1f" (HALF_UP) virgüllü */
export const one = (v) => { const r = Math.sign(v) * Math.round(Math.abs(v) * 10 + 1e-9) / 10; return r.toFixed(1).replace(".", ","); };
