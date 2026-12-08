# Gelisio masaüstü (Windows .exe / Linux .AppImage)

`web/` sürümünü Electron ile paketler. Uygulama içeride `http://localhost:47815` adresinden açılır; `localhost` Firebase'de varsayılan yetkili alan adı olduğu için Google girişi ek ayar istemez. Firebase kütüphanesi CDN yerine pakete gömülür.

Veriler Firestore'da; bilgisayar değişse de aynı Google hesabıyla aynı veri gelir.

## Derleme (Linux)

```bash
cd desktop
npm install
npm run dist:linux   # dist/Gelisio-<sürüm>.AppImage
npm run dist:win     # dist/Gelisio-Kurulum-<sürüm>.exe ve dist/Gelisio-Tasinabilir-<sürüm>.exe
```

`dist:win` için `makensis` gerekir (`apt install nsis`); wine gerekmez. Kurulum dosyası `build/installer.nsi` ile üretilir, exe ikonu `build/seticon.mjs` ile ayarlanır.
