# Gelisio

Kişisel gelişim uygulaması: kimlik → hedef → haftalık plan → günlük alışkanlık → derin çalışma → gözden geçirme.
Native Android (Kotlin + Jetpack Compose), Firebase Auth (Google) + Cloud Firestore ile cihazlar arası senkron.
Yol haritası ve spesifikasyon: Claude Docs'taki "Gelisio — Yol Haritası ve Spesifikasyon".

## Düzen (1.3)
Sekmeler konuya göre: **Bugün** · **Beden** (kilo, adım, beslenme, hareket, boşta kaldım) · **Stil** (avatar, kombin, bakım) ·
**Gelişim** (diller, alışkanlıklar, hobiler, projeler) · **İş** (Hafta / Odak) · **Ben** (olmak istediğin kişi, standartlar, haftalık rapor, rozetler, ayarlar).
Tema: Dark Glass Cherry. Avatar fotoğraftan değil kodla çizilir; gövde son tartıya, kıyafet günün kombinine göre değişir.

## Sekmeler (eski ayrıntı)
| Sekme | İçerik |
|---|---|
| Bugün | Tamamlanma halkası, alışkanlık kartları (dokun = tam, uzun bas = minimum, sola kaydır = atla), zincir, kurtarma, Goldilocks önerisi, Sadece başla (2 dk sürüm + 5 dk sayaç), sıradaki derin blok, günün cümlesi, Günlük Özel Zafer |
| Dönüşüm | "Olmak istediğim kişi" cümlesi, bugünkü/30 günlük "o kişi" skoru, %80+ gün serisi, standartlar ("o ne yapar / ne yapmaz", günlük, belirli günler ya da N günde bir), bölümler: **Beden** (kilo planı) ve **Stil** (kombin ve bakım), widget kısayolu |
| Hafta | Roller × hedefler, II. Kare yüzdesi, Pazar planlama sihirbazı, haftalık gözden geçirme, zaman yönetimi matrisi |
| Odak | Çeyreğin hayati hedefi + kılavuz ölçüt, skor cetveli (8 hafta), ritüelli derin seans sayacı, çalışma felsefesi → derin blok planı |
| Gelişim | Projeler (kilometre taşı % + haftalık derin saat), hobiler (seviye, ısı haritası, pratik, üretim kaydı, seviye atlama), gönüllü yalnızlık şablonları |
| Ben | Kimlikler ve oylar, misyon, roller (≤7), değerler, skor kartı, bildirim bütçesi ve sessiz saatler, cümleler, Hakkında |

### Beden (kilo planı belgesinden)
Tartı kaydı + haftalık ortalama grafiği, BMI, hız ve bitiş tahmini; planın takip kuralları (plato, çok hızlı/yavaş) otomatik uyarı olur.
Faz 0–3, haftalık davranış listesi (protein, adım, direnç, uyku, porsiyon, plan dışı öğün), 200 kcal ara öğün bütçesi,
haftalık planlı keyif, **Boşta kaldım** protokolü (etiketle → su + 10 dk kalk → "razı mıyım" testi → Kademe 0/1),
tabak kuralı, aile menüsü, porsiyon, serbest sanılanlar, ortam, direnç programı, tiroid ve doktor listeleri.

### Stil (kombin ve bakım rehberinden)
Kış/yaz 2 haftalık rotasyondan günün kombini (aynı kombin 14 gün içinde tekrar edilmez, bozulursa uyarır), son 14 gün şeridi,
karışım kontrolü (üst → siyah pantolon / kot / koyu yeşil kot), giyim kuralları, stil dışı parçalar, alışveriş listesi,
bakım rutini (seans olmayan günlere bağlı periyodik tıraş/kontur/berber görevleri), sağlık notları.

## Kurulum
1. Firebase projesinde Android uygulaması: paket `com.plan.gelisio`, debug SHA-1 ekle.
2. Authentication → Google sağlayıcısını aç. Firestore Database oluştur.
3. Firestore → Kurallar: `firestore.rules` içeriğini yapıştır, yayınla.
4. `google-services.json` dosyasını `app/` altına koy (git'e girmez).
5. `./gradlew :app:assembleDebug` → `app/build/outputs/apk/debug/app-debug.apk`

## Veri modeli
Tümü `users/{uid}` altında: `identities`, `habits`, `habitLogs` (kimlik `habitId_yyyy-MM-dd`), `goals`, `projects`,
`sessions`, `weeks` (`yyyy-Www`), `scorecard`, `outputs`, `quotes`, `days`,
`standards`, `standardLogs` (kimlik `standardId_yyyy-MM-dd`, `kept: bool`), `weights` (kimlik tarih), `bodyDays`, `outfits`.
Tohum standartların kimlikleri sabittir (`seed_b_*`, `seed_s_*`): iki cihaz aynı anda kurulsa da çift kayıt olmaz.

## Bildirimler
Cihaz üzerinde AlarmManager ile; sunucu yok. Üç yoğunluk (varsayılan **Acımasız**):

| | Sakin | Israrcı | Acımasız |
|---|---|---|---|
| Saatli iş | 1 kez, günlük bütçe | +3 tekrar, 60 dk arayla | +8 tekrar, 30 dk arayla, her seferinde sertleşir |
| Tarama (kalan her şey) | — | 4/gün | 8/gün, 21:00 sonrası "gün bitmeden" |
| Sabit durum bildirimi | — | açık | açık |
| Boşta kalma uyarısı | — | — | 2/gün |
| Sabah brifingi | var | var | var (seans günü, bakım günü, kombin, ilk 5 iş) |

Bildirim düğmeleri: Yaptım / Yapamadım / 15 dk (alışkanlıkta Tam / 2 dk / 15 dk). İşaretlenen iş bir daha dürtülmez.
Sessiz saatlere her modda uyulur. Uygulama kapalıyken durum Firestore yerel önbelleğinden okunur.

### Beslenme, Hareket, kombin önerileri
`content/catalog.json` içerik kataloğudur: öğün seçenekleri (4 öğün, protein hedefli günlük plan, tuz etiketi),
yormayan vücut ağırlığı hareketleri ve rutinler, internetten derlenen kombin önerileri. Uygulama ve PC sürümü bu dosyayı
GitHub'dan çeker; dosya güncellenince yeni APK gerekmez. Bağlantı yoksa önbellek, o da yoksa uygulamadaki kopya kullanılır
(`app/src/main/assets/catalog.json`, `web/catalog.json` — kaynakla aynı tutulmalı).

### Adım sayar
Telefonun adım sensörü (izin: Fiziksel aktivite). Uygulama açılınca, her bildirim alarmında ve widget'taki Yenile ile okunur;
günlük toplam `bodyDays/{tarih}.steps` alanına yazılır, hedefe ulaşınca adım standardı işaretlenir.

## Widget
Dört ayrı widget: **Bugün** (skor ve kalan işler), **Beslenme** (sıradaki öğün + Yedim), **Adım ve hareket** (adım, hedef, rutin),
**Kombin** (günün kombini + Giydim).

"Gelisio · Bugün" (yeniden boyutlanır): o kişi skoru, ilerleme çubuğu, kalan işler, tek dokunuşla işaretleme.
Küçük boyutta sadece skor ve sıradaki iş. Sabit bildirimle aynı veriyi kullanır.

## Ekran görüntüleri
`./gradlew :app:recordPaparazziDebug` sahte veriyle tüm sekmelerin görüntüsünü `app/src/test/snapshots/images/` altına üretir.

## Atıflar
Uicons by Flaticon (Regular Rounded) · Inter (SIL OFL) · Haze (Apache 2.0).
İlkeler kitaplardan alınmıştır; uygulamada kitap metni yoktur, cümleler kendi ifademizdir.
