// web/ klasörünü masaüstü paketine hazırlar: Firebase'i CDN yerine npm'den gömer, tek app.js üretir.
// Kullanım: node build/prepare.mjs [--demo]  (--demo: test/demo.json da kopyalanır, yalnızca yerel deneme için)
import { build } from "esbuild";
import fs from "node:fs";
import path from "node:path";
import { fileURLToPath } from "node:url";

const here = path.dirname(fileURLToPath(import.meta.url));
const WEB = path.resolve(here, "../../web");
const OUT = path.resolve(here, "../app-web");
const demo = process.argv.includes("--demo");

fs.rmSync(OUT, { recursive: true, force: true });
fs.mkdirSync(OUT, { recursive: true });
for (const f of fs.readdirSync(WEB)) {
  if (["test", "lib", "app.js", "README.md"].includes(f)) continue;
  fs.cpSync(path.join(WEB, f), path.join(OUT, f), { recursive: true });
}
if (demo) { fs.mkdirSync(path.join(OUT, "test"), { recursive: true }); fs.copyFileSync(path.join(WEB, "test/demo.json"), path.join(OUT, "test/demo.json")); }

const cdn = {
  name: "firebase-cdn-to-npm",
  setup(b) {
    b.onResolve({ filter: /^https:\/\/cdn\.jsdelivr\.net\/npm\/firebase@[^/]+\/([a-z-]+)\/\+esm$/ }, async (a) => {
      const sub = a.path.match(/firebase@[^/]+\/([a-z-]+)\//)[1];
      const r = await b.resolve(`firebase/${sub}`, { kind: "import-statement", resolveDir: here });
      return { path: r.path };
    });
  },
};
await build({
  entryPoints: [path.join(WEB, "app.js")], bundle: true, format: "esm", target: "es2020", minify: true, legalComments: "none",
  outfile: path.join(OUT, "app.js"), plugins: [cdn], logLevel: "warning",
});
// Google Fonts bağlantısı çevrimdışıda beklemesin: yazı tipi sistemden (Segoe UI / Inter yoksa).
const html = fs.readFileSync(path.join(OUT, "index.html"), "utf8");
fs.writeFileSync(path.join(OUT, "index.html"), html);
console.log("app-web hazır" + (demo ? " (deneme verisiyle)" : ""));
