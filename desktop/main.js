// Gelisio masaüstü: web/ klasörünü yerel bir sunucudan (http://localhost) açar.
// localhost, Firebase Authentication'da varsayılan olarak yetkili alan adıdır; Google girişi bu yüzden çalışır.
const { app, BrowserWindow, shell, Menu, session, globalShortcut, Tray, nativeImage } = require("electron");
const http = require("http");
const fs = require("fs");
const path = require("path");

const PORT = 47815; // sabit port: IndexedDB/çevrimdışı önbellek aynı kökende kalsın
const ROOT = app.isPackaged ? path.join(process.resourcesPath, "web") : path.join(__dirname, "app-web");
const TYPES = { ".html": "text/html; charset=utf-8", ".js": "text/javascript; charset=utf-8", ".css": "text/css; charset=utf-8", ".json": "application/json; charset=utf-8", ".webmanifest": "application/manifest+json", ".png": "image/png", ".svg": "image/svg+xml", ".ico": "image/x-icon" };

// Nefis Yemek Tarifleri arama sayfasına vekil: tarayıcı CORS kısıtı olmadan sonuç sayfasını getirir
function recipeProxy(search, res) {
  const https = require("https");
  const q = new URLSearchParams(search).get("s") || "";
  const r = https.get("https://www.nefisyemektarifleri.com/?s=" + encodeURIComponent(q), { headers: { "User-Agent": app.userAgentFallback, "Accept-Language": "tr-TR,tr;q=0.9" }, timeout: 12000 }, (up) => {
    res.writeHead(up.statusCode || 502, { "Content-Type": "text/html; charset=utf-8" });
    up.pipe(res);
  });
  r.on("timeout", () => r.destroy(new Error("timeout")));
  r.on("error", () => { if (!res.headersSent) res.writeHead(502); res.end(""); });
}

// Sistem tarayıcısında yapılan Google girişinin sonucu: tek seferlik anahtar (n) → kimlik bilgisi, 5 dk geçerli
const pendingAuth = new Map();
function authDone(req, res) {
  let body = "";
  req.on("data", (c) => { body += c; if (body.length > 20000) req.destroy(); });
  req.on("end", () => {
    try {
      const { n, idToken, accessToken } = JSON.parse(body);
      if (!/^[0-9a-f-]{36}$/.test(n || "") || (!idToken && !accessToken)) throw new Error("geçersiz");
      pendingAuth.set(n, { idToken, accessToken, t: Date.now() });
      res.writeHead(204).end();
    } catch { res.writeHead(400).end(); }
  });
}
function authPoll(n, res) {
  for (const [k, v] of pendingAuth) if (Date.now() - v.t > 5 * 60 * 1000) pendingAuth.delete(k);
  const v = n && pendingAuth.get(n);
  if (!v) { res.writeHead(204).end(); return; }
  pendingAuth.delete(n);
  res.writeHead(200, { "Content-Type": "application/json", "Cache-Control": "no-store" });
  res.end(JSON.stringify({ idToken: v.idToken, accessToken: v.accessToken }));
}

function serve(port) {
  return new Promise((resolve, reject) => {
    const srv = http.createServer((req, res) => {
      const u = new URL(req.url, "http://localhost");
      if (u.pathname === "/api/tarif") { recipeProxy(u.search, res); return; }
      if (u.pathname === "/auth/done" && req.method === "POST") { authDone(req, res); return; }
      if (u.pathname === "/auth/poll") { authPoll(u.searchParams.get("n"), res); return; }
      let p = decodeURIComponent(u.pathname);
      if (p === "/") p = "/index.html";
      const file = path.normalize(path.join(ROOT, p));
      if (!file.startsWith(ROOT)) { res.writeHead(403).end(); return; }
      fs.readFile(file, (err, data) => {
        if (err) { res.writeHead(404).end("Bulunamadı"); return; }
        res.writeHead(200, { "Content-Type": TYPES[path.extname(file)] || "application/octet-stream", "Cache-Control": "no-cache" });
        res.end(data);
      });
    });
    srv.once("error", reject);
    srv.listen(port, "127.0.0.1", () => resolve(port));
  });
}

// Google, "Electron" içeren tarayıcı kimliğiyle girişi reddedebilir; standart Chrome kimliği kullanılır.
app.userAgentFallback = app.userAgentFallback.replace(/ ?Electron\/\S+/, "").replace(/ ?gelisio\/\S+/i, "");

const AUTH_HOSTS = [/\.firebaseapp\.com$/, /^accounts\.google\.com$/, /\.googleapis\.com$/, /^localhost$/];

const iconPath = (n) => path.join(ROOT, "icons", `icon_h${n}.png`);

function createWindow(port) {
  const win = new BrowserWindow({
    width: 1200, height: 820, minWidth: 380, minHeight: 600,
    backgroundColor: "#140509", title: "Gelisio", autoHideMenuBar: true,
    icon: iconPath(0),
    webPreferences: { contextIsolation: true, sandbox: true },
  });
  // Google giriş penceresine izin ver, diğer bağlantıları varsayılan tarayıcıda aç
  win.webContents.setWindowOpenHandler(({ url }) => {
    try {
      // Google girişi gömülü pencerede engelleniyor → giriş sayfası sistem tarayıcısında açılır
      if (new URL(url).pathname === "/giris.html") { shell.openExternal(url); return { action: "deny" }; }
      const h = new URL(url).hostname;
      if (AUTH_HOSTS.some((r) => r.test(h)) || url === "about:blank") return { action: "allow", overrideBrowserWindowOptions: { width: 520, height: 680, autoHideMenuBar: true } };
    } catch {}
    shell.openExternal(url);
    return { action: "deny" };
  });
  // Simge temayla birlikte döner: sayfa favicon'u icons/icon_hN.png yapınca pencere ve tepsi simgesi de değişir
  win.webContents.on("page-favicon-updated", (_e, urls) => {
    const m = /icon_h(\d)\.png/.exec(urls[0] || "");
    const n = m ? Number(m[1]) : 0;
    try { const img = nativeImage.createFromPath(iconPath(n)); if (!img.isEmpty()) { win.setIcon(img); tray?.setImage(img.resize({ width: 22, height: 22 })); } } catch {}
  });
  win.loadURL(`http://localhost:${port}/`);
  return win;
}

// Kısayollar: uygulama arka plandayken bile çalışır
//  Ctrl+Shift+G → Bugün (alışkanlık işaretle)   Ctrl+Shift+H → Hafta   Ctrl+Shift+L → Diller
const SHORTCUTS = { "CommandOrControl+Shift+G": "#/today", "CommandOrControl+Shift+H": "#/week", "CommandOrControl+Shift+L": "#/langs" };
function showAt(hash) {
  const w = BrowserWindow.getAllWindows()[0];
  if (!w) return;
  if (w.isMinimized()) w.restore();
  w.show(); w.focus();
  w.webContents.executeJavaScript(`location.hash = ${JSON.stringify(hash)}`).catch(() => {});
}
function registerShortcuts() {
  for (const [acc, hash] of Object.entries(SHORTCUTS)) globalShortcut.register(acc, () => showAt(hash));
}
let tray = null;
function createTray() {
  try {
    tray = new Tray(nativeImage.createFromPath(iconPath(0)).resize({ width: 22, height: 22 }));
    tray.setToolTip("Gelisio · Ctrl+Shift+G");
    tray.setContextMenu(Menu.buildFromTemplate([
      { label: "Bugün  (Ctrl+Shift+G)", click: () => showAt("#/today") },
      { label: "Hafta  (Ctrl+Shift+H)", click: () => showAt("#/week") },
      { label: "Diller (Ctrl+Shift+L)", click: () => showAt("#/langs") },
      { type: "separator" },
      { label: "Çıkış", click: () => app.quit() },
    ]));
    tray.on("click", () => showAt("#/today"));
  } catch {}
}

if (!app.requestSingleInstanceLock()) app.quit();
else {
  app.on("second-instance", () => { const w = BrowserWindow.getAllWindows()[0]; if (w) { if (w.isMinimized()) w.restore(); w.focus(); } });
  app.whenReady().then(async () => {
    Menu.setApplicationMenu(null);
    session.defaultSession.setPermissionRequestHandler((_wc, perm, cb) => cb(perm === "notifications"));
    if (process.platform === "win32") app.setAppUserModelId("com.omeronur.gelisio.desktop");
    // Port başka bir programdaysa sıradakileri dene (o durumda Google girişi bir kez daha istenebilir)
    let port = null;
    for (let p = PORT; p < PORT + 10 && port == null; p++) port = await serve(p).catch(() => null);
    createWindow(port ?? PORT);
    registerShortcuts();
    createTray();
  });
  app.on("will-quit", () => globalShortcut.unregisterAll());
  app.on("window-all-closed", () => app.quit());
}
