# Roadmap / Yol haritası

## English

### v1.2 — Windows and extension (this release)
- [x] Timing log (Settings → Tanılama) to see where time goes.
- [x] Reuse one resolve for the download (`--load-info-json`, memory only, a few minutes, falls back to the link).
- [x] Remember the yt-dlp version until `yt-dlp.exe` changes.
- [x] Run the unpacked yt-dlp build (about 300 ms per start instead of about 1000 ms) with a checked, self-managed update.
- [x] Instant title and channel (YouTube oEmbed) and thumbnail in the options panel.
- [x] Playlist: **Hepsini indir**, folder named after the list, status line `n/N · title · quality · speed`, overall progress.
- [x] Extension: setting to hide the page button; toolbar icon downloads the current tab.
- [x] Bilingual README, changelog, `deploy-v1.2.cmd`.

### v2.0 — Android, new interface (planned, waits for approval)
- [x] Floating tab bar inset from the sides, swipe between tabs, tap slides without a ripple (first part, new interface for Download, Queue and Downloads).
- [ ] Remove the old bottom bar code together with the old screens.
- [ ] Fewer screens: Download, Queue, Downloads. Settings from the top bar. Remove command templates, source observing and extra log screens.
- [ ] New interface written from scratch with Jetpack Compose and Material 3 over the existing database, view models and download worker.
- [x] About 137 settings reduced to about 20, in a new settings screen. Setting keys stay the same. Hidden settings keep safe defaults.
- [x] The old screens are no longer reachable: every launch, shortcut, link and notification opens the new interface. The old code is deleted in the next step, after the build is green.
- [ ] New English and Turkish strings. Unused old strings removed.
- [ ] Keep GPLv3, credit to YTDLnis, the application ID, saved preferences and history.
- [ ] Ideas: notification title with the short source name, undo message after sharing, clipboard link suggestion, speed profiles, retry hints for common errors.
- Ship it in two ZIPs: the skeleton with the main screens first, then settings and cleanup.

## Türkçe

### v1.2 — Windows ve uzantı (bu sürüm)
- [x] Zamanın nereye gittiğini görmek için tanılama günlüğü (Ayarlar → Tanılama).
- [x] İndirmede tek çözümlemeyi yeniden kullanma (`--load-info-json`, yalnız bellekte, birkaç dakika, olmazsa bağlantıdan başlar).
- [x] yt-dlp sürümünü `yt-dlp.exe` değişene kadar hatırlama.
- [x] Paketlenmemiş yt-dlp ile çalışma (başlangıç yaklaşık 1000 ms yerine yaklaşık 300 ms), denetimli ve Spattube’un yönettiği güncellemeyle.
- [x] Seçenek panelinde anında başlık, kanal (YouTube oEmbed) ve küçük resim.
- [x] Oynatma listesi: **Hepsini indir**, liste adıyla klasör, `n/N · başlık · kalite · hız` durum satırı, toplam ilerleme.
- [x] Uzantı: sayfa düğmesini gizleme ayarı; araç çubuğu simgesi geçerli sekmeyi indirir.
- [x] İngilizce ve Türkçe README, changelog, `deploy-v1.2.cmd`.

### v2.0 — Android, yeni arayüz (planlı, onay bekliyor)
- [x] Yanlardan içeride yüzen sekme çubuğu, sekmeler arası kaydırma, dokununca dalga efekti olmadan kayma (ilk bölüm, İndir, Kuyruk ve İndirilenler için yeni arayüz).
- [ ] Eski alt çubuk kodunu eski ekranlarla birlikte silmek.
- [ ] Daha az ekran: İndir, Kuyruk, İndirilenler. Ayarlar üst çubuktan. Komut şablonları, kaynak izleme ve ek günlük ekranları kalkar.
- [ ] Mevcut veri tabanı, ViewModel ve indirme işçisi üzerinde Jetpack Compose ve Material 3 ile sıfırdan yeni arayüz.
- [x] Yaklaşık 137 ayar, yeni bir ayarlar ekranında yaklaşık 20’ye indi. Ayar anahtarları aynı kalır. Gizlenen ayarlar güvenli varsayılanda kalır.
- [x] Eski ekranlara artık ulaşılamıyor: her başlatma, kısayol, bağlantı ve bildirim yeni arayüzü açıyor. Eski kod, derleme yeşil olunca sonraki adımda silinecek.
- [ ] Yeni İngilizce ve Türkçe metinler. Kullanılmayan eski metinler silinir.
- [ ] GPLv3, YTDLnis atfı, uygulama kimliği, kayıtlı tercihler ve geçmiş korunur.
- [ ] Fikirler: bildirim başlığında kısa kaynak adı, paylaşım sonrası geri al mesajı, panodaki bağlantı önerisi, hız profilleri, sık hatalar için yeniden deneme ipuçları.
- İki ZIP olarak gelir: önce iskelet ve ana ekranlar, sonra ayarlar ve temizlik.
