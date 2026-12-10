// Gelisio masaüstü: web/ klasörünü yerel bir sunucudan (http://localhost) açar.
// localhost, Firebase Authentication'da varsayılan olarak yetkili alan adıdır; Google girişi bu yüzden çalışır.
const { app, BrowserWindow, shell, Menu, session } = require("electron");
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

function serve(port) {
  return new Promise((resolve, reject) => {
    const srv = http.createServer((req, res) => {
      const u = new URL(req.url, "http://localhost");
      if (u.pathname === "/api/tarif") { recipeProxy(u.search, res); return; }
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

function createWindow(port) {
  const win = new BrowserWindow({
    width: 1200, height: 820, minWidth: 380, minHeight: 600,
    backgroundColor: "#140509", title: "Gelisio", autoHideMenuBar: true,
    icon: path.join(__dirname, "build", "icon.png"),
    webPreferences: { contextIsolation: true, sandbox: true },
  });
  // Google giriş penceresine izin ver, diğer bağlantıları varsayılan tarayıcıda aç
  win.webContents.setWindowOpenHandler(({ url }) => {
    try {
      const h = new URL(url).hostname;
      if (AUTH_HOSTS.some((r) => r.test(h)) || url === "about:blank") return { action: "allow", overrideBrowserWindowOptions: { width: 520, height: 680, autoHideMenuBar: true } };
    } catch {}
    shell.openExternal(url);
    return { action: "deny" };
  });
  win.loadURL(`http://localhost:${port}/`);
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
  });
  app.on("window-all-closed", () => app.quit());
}
