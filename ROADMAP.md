# Roadmap / Yol haritası

## English

### Completed through v2.4
- [x] **Windows:** Unpacked yt-dlp (~300 ms start), resolve reuse (`--load-info-json`), timing log, YouTube oEmbed instant metadata, playlist groups with bulk pause/resume/cancel, persistent queue and partial resume across restarts, theme-adaptive dialogs, and hardened error recovery.
- [x] **Android:** Jetpack Compose + Material 3 3-tab UI, ~20 streamlined settings, ARM64-only build, transparent share options overlay over the source app, real `yt-dlp` error reporting in notifications, worker concurrency/race-condition fixes, and Spattube branding/icons.
- [x] **Extension & CI:** Outside-player 4-corner YouTube placement with masthead clearance, HTTP 206 partial-media protection, clean context-menu reload, and per-tag GitHub Release notes extraction.

### Future candidates (not scheduled)
- [ ] Windows: Single-process playlist download optimization (requires measurement).
- [ ] Android: Notification short source name, speed profiles, retry hints for common errors, multi-link/playlist selection in share flow.
- [ ] Repo cleanup: Retire unused legacy `android/app/` directory directly in Git.

## Türkçe

### v2.4 itibarıyla tamamlananlar
- [x] **Windows:** Paketlenmemiş yt-dlp (~300 ms açılış), çözümleme yeniden kullanımı (`--load-info-json`), tanılama günlüğü, YouTube oEmbed anlık başlık/küçük resim, açılır oynatma listesi grupları ve toplu duraklatma/devam/iptal, uygulama yeniden açılışında kalıcı kuyruk ve yarım indirmeden devam, tema uyumlu paneller ve güçlendirilmiş hata kurtarma.
- [x] **Android:** Jetpack Compose + Material 3 üç sekmeli arayüz, ~20 sadeleştirilmiş ayar, yalnızca ARM64 derleme, paylaşımda kaynak uygulamanın üzerinde şeffaf seçenek penceresi, bildirimlerde gerçek `yt-dlp` hata metni, `DownloadWorker` yarış koşulu/çökme düzeltmeleri ve Spattube marka/bildirim simgeleri.
- [x] **Uzantı ve CI:** YouTube üst çubuğuyla çakışmayan dört köşe dış yerleşim, HTTP 206 kısmi medya koruması, temiz bağlam menüsü yenileme ve GitHub Release sayfasında yalnızca ilgili sürüm notlarının gösterilmesi.

### Gelecek adaylar (planlanmadı)
- [ ] Windows: Oynatma listesi için tek işlemli indirme optimizasyonu (ölçüm gerektirir).
- [ ] Android: Bildirim başlığında kısa kaynak adı, hız profilleri, sık hatalar için yeniden deneme ipuçları, paylaşım akışında çoklu bağlantı/oynatma listesi seçimi.
- [ ] Depo temizliği: Derlemeye girmeyen eski `android/app/` klasörünün Git üzerinden kaldırılması.
