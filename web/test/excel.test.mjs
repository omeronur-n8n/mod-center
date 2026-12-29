// Web Excel çıktısını Android'in ürettiği golden.xlsx ile dosya dosya karşılaştırır: node web/test/excel.test.mjs
import fs from "node:fs";
import { execFileSync } from "node:child_process";
import { excelSheets } from "../lib/excel.js";
import { xlsxFiles, zip } from "../lib/xlsx.js";
const G = JSON.parse(fs.readFileSync(new URL("./golden.json", import.meta.url)));
const x = G.inputs;
const i = { life: x.life, months: x.months, goals: x.goals, targets: x.targets, off: new Set(x.off), bodyDays: x.bodyDays, sessions: x.sessions, projects: x.projects,
  days: x.days, dayPct: (d) => x.dayPct[d] ?? null, langLogs: x.langLogs, words: x.words, langs: x.langs, langCfg: (k) => x.langCfg[k], stepGoal: x.stepGoal,
  weeks: x.weeks, weights: x.weights, startKg: x.startKg, targetKg: x.targetKg, kpiTargets: x.kpiTargets, split: x.split, focus: x.focus, valueAdd: x.valueAdd };
const files = xlsxFiles(excelSheets(i, G.today));
const py = `import zipfile,json,sys\nz=zipfile.ZipFile(sys.argv[1]);print(json.dumps({n:z.read(n).decode() for n in z.namelist()}))`;
const want = JSON.parse(execFileSync("python3", ["-c", py, new URL("./golden.xlsx", import.meta.url).pathname], { maxBuffer: 1 << 28 }).toString());
let fails = 0;
const got = Object.fromEntries(files);
for (const n of new Set([...Object.keys(want), ...Object.keys(got)])) {
  if (want[n] === got[n]) continue;
  fails++;
  const a = got[n] || "", b = want[n] || "";
  let k = 0; while (k < a.length && a[k] === b[k]) k++;
  console.log(`✗ ${n}  ilk fark @${k}\n   web:     …${a.slice(Math.max(0, k - 60), k + 80)}\n   android: …${b.slice(Math.max(0, k - 60), k + 80)}`);
}
fs.writeFileSync("/tmp/web.xlsx", zip(files));
console.log(`${Object.keys(want).length} dosya, ${fails} fark`);
process.exit(fails ? 1 : 0);
