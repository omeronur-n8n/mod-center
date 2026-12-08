// Gelisio PC — kurulabilir uygulama için minimal servis çalışanı.
// Yalnızca kendi kaynaklarını önbelleğe alır; Firebase ve Google istekleri doğrudan gider.
const CACHE = "gelisio-web-v2";
const SHELL = ["./", "index.html", "app.css", "app.js", "manifest.webmanifest", "icon.png", "guides.js", "transform.js"];

self.addEventListener("install", (e) => {
  e.waitUntil(caches.open(CACHE).then((c) => c.addAll(SHELL)).then(() => self.skipWaiting()));
});

self.addEventListener("activate", (e) => {
  e.waitUntil(
    caches.keys()
      .then((keys) => Promise.all(keys.filter((k) => k !== CACHE).map((k) => caches.delete(k))))
      .then(() => self.clients.claim()),
  );
});

self.addEventListener("fetch", (e) => {
  const url = new URL(e.request.url);
  if (e.request.method !== "GET" || url.origin !== self.location.origin) return;
  // Önce ağ (güncel kod), ağ yoksa önbellek.
  e.respondWith(
    fetch(e.request)
      .then((res) => {
        const copy = res.clone();
        caches.open(CACHE).then((c) => c.put(e.request, copy));
        return res;
      })
      .catch(() => caches.match(e.request)),
  );
});

// Bildirime tıklayınca açık pencereyi öne getir ya da uygulamayı aç.
self.addEventListener("notificationclick", (e) => {
  e.notification.close();
  const url = new URL(e.notification.data?.url || "./", self.registration.scope).href;
  e.waitUntil(
    self.clients.matchAll({ type: "window", includeUncontrolled: true }).then((list) => {
      const w = list.find((c) => c.url.startsWith(self.registration.scope));
      if (w) { w.navigate(url).catch(() => {}); return w.focus(); }
      return self.clients.openWindow(url);
    }),
  );
});
