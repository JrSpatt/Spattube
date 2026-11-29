# Spattube değişiklikleri

## 0.2.0

### İndirmeler

- Windows’taki `DownloadItem` bildiriminde derlemeyi engelleyen CS0121 düzeltildi. Yüzde, hız ve kalan süre güncellemeleri iki işlem çıktı kanalından da okunuyor.
- İki uygulamada kalite listesi videonun sunduğu çözünürlüklerden oluşturuluyor. Yalnız ses bulunan bağlantılarda video seçimi kapanıyor. Windows’ta kaydedilmiş ayarla indirme, seçilmiş yüksekliği üst sınır olarak kullanıyor.
- Tek akış ve birleşik akışlarda seçilen çıktı biçimi uygulanıyor. Dosya, işleme bittikten sonra yt-dlp’nin bildirdiği yoldan alınıyor.
- Windows her denemeyi ayrı geçici klasörde yürütüyor. Tamamlanan dosyalar aynı adda bir dosya varsa numara alıyor.
- Android’de bildirimden iptal hem kuyrukta hem indirme sırasında işleniyor. Yazma tamamlanmadan kesilirse geçici dosyalar ve bekleyen MediaStore kaydı temizleniyor.
- Motor güncellemesi başarısız olduğunda hata iletiliyor. Android arka plan güncelleyicisi geçici hataları yeniden deniyor. Windows’ta başarısız güncelleme son başarılı güncelleme tarihini değiştirmiyor.

### Uygulamalar ve dağıtım

- Android paket adı `com.spatt.spattube`, Windows uygulaması `Spattube.exe`, Native Host `Spattube.NativeHost.exe` oldu. Üç bileşene siyah zeminli, kırmızı oynat simgesi eklendi.
- Windows ilk kurulumuna ffprobe ve Deno eklendi. Android’de QuickJS içeren `youtubedl-android 0.18.1` kullanılıyor.
- **Ayarlar → Uzantıyı kur**, uzantı dosyalarını sabit klasöre yerleştiriyor, kullanıcı hesabında Native Host kaydını yapıyor ve seçilen tarayıcının uzantılar sayfasını açıyor.
- GitHub Actions, sürüm etiketiyle veya elle başlatıldığında Android APK, Windows x64 ZIP ve uzantı ZIP’i için tek Release hazırlıyor. APK imzası önceki yayımla karşılaştırılıyor.

## [0.1.0] — İlk taslak

### Eklendi
- **Android (Kotlin):** YouTube › Paylaş › uygulama; açılır pencerede Video/Ses, kalite ve uzantı seçimi. Foreground servis ile kuyruklu (2 eşzamanlı) indirme, bildirimde ilerleme + İptal. aria2c ile hızlandırma. Hata olunca motoru güncelle + tekrar dene; günde bir WorkManager ile otomatik güncelleme; ana ekranda manuel güncelleme. Çıktı: Video → İndirilenler, Ses → Müzik (MediaStore).
- **Windows (.NET 8 + Avalonia):** Ana pencere (link kutusu, indirme listesi, ayarlar), IDM tarzı mini indirme penceresi, sistem tepsisi, tek örnek, ilk açılışta yt-dlp/ffmpeg/aria2c'yi otomatik indirme, otomatik + manuel motor güncelleme, aria2c hızlandırma, Native Messaging köprüsü (`NativeHost`) ve tek tıkla kayıt.
- **Uzantı (MV3, Chrome/Edge/Brave):** YouTube izleme sayfalarında "İndir" butonu, sağ tık menüsü, araç çubuğu simgesi; linki Native Messaging ile uygulamaya gönderir. Sabit uzantı kimliği (`key` ile).

### Durum
- Derlenmedi / test edilmedi (yalnızca JS, JSON ve XML sözdizimi kontrol edildi).

## Sonraya bırakılanlar

Oynatma listesi ve kanal indirme, altyazı gömme, hesapla giriş, indirme listesinde küçük resim ve Android’de kalıcı kuyruk geçmişi.
