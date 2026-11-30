# Spattube değişiklikleri

## v1

### Added

- Android paylaşımından doğrudan kuyruğa alma ve uygun medya dosyaları için HTTP indirme.
- Eklentide sekmeye ait medya listesi ve onaya bağlı YouTube ağ algılaması.
- Firefox Native Messaging kaydı, kullanıcı bazlı Windows kurulumu ve kaldırma akışı.

### Improved

- Android alt sekmelerinde tıklama ve sürükleme aynı seçimi kullanıyor. Seçim animasyonu her yeni hedefte önceki animasyonu durduruyor.
- Windows sistem temasını izliyor. Eklenti düğmesi ve açılır panel daha kompakt yüzeyler kullanıyor.

### Fixed

- Android güncelleme kontrolü ve indirme geçmişindeki eski başvurular kaldırılarak Kotlin derleme hataları giderildi.

- Android paylaşımı kuyruğa yazılmadan önce Activity kapanmıyor ve mevcut arama kayıtları silinmiyor.
- Android format çözümlemesi HTTPS sertifika doğrulamasını sistem kurallarıyla yapıyor.
- Windows NativeHost, çalışan uygulama bağlantıyı kabul ettiğinde onay döndürüyor.

### Performance

- Android format sorguları ve Windows video sorguları aynı bağlantının eşzamanlı çağrılarını birleştiriyor ve kısa süre saklıyor.
- Android çalışma ortamı kullanım sırasında hazırlanıyor. İndirme bilgisi aynı yt-dlp çıktısından okunuyor.
- Windows motor güncellemesi indirme denemesinden ayrıldı. Eklenti Native Messaging bağlantısını kısa süre yeniden kullanıyor.

### Removed

- İlk açılışta YTDLnis Get Started ekranına yönlendirme kaldırıldı. Gerekli bildirim izni uygulama içinde isteniyor.

### Build & Distribution

- deploy.cmd kaynak paketini kontrol ediyor ve main ile etiketi atomik olarak gönderiyor. Sürüm etiketi GitHub Actions’ı otomatik başlatıyor.
- Kararlı Android APK geliştirici anahtarıyla imzalanıyor. Windows kurulumuna Authenticode seçeneği ve Chromium/Firefox paketleme betikleri eklendi.


## Önceki v1.0 kaynak teslimi

- Android uygulaması YTDLnis v1.9.1.1 tabanına taşındı. Alt çubukta kaydırma, opak seçim göstergesi, YouTube araması, sade indirme kartı ve geliştirici ayarları eklendi.
- Android’de ses ve video aynı İndirilenler/Spattube klasörüne kaydediliyor. Yeniden denemede kısmi indirmeler korunuyor. İlerleme bildirimlerinin ve günlük belleğinin yükü azaltıldı.
- Windows’ta oynatma listesi için aynı anda en fazla üç öğenin seçenekleri inceleniyor. Sonuçlar listedeki sırada gösteriliyor.
- Tarayıcı uzantısında bağlantı denetimi ve sağ tıklamayla video gönderme iyileştirildi. Oynatıcı düğmesinin konumu kaydırma sırasında ekran yenilemesiyle birlikte güncelleniyor.
- Tek deploy betiği kaynak paketini gönderiyor. GitHub Actions aynı commit’ten Android beta APK, Windows x64 ve uzantı paketlerini hazırlıyor. Genel yayın ayrıca başlatılıyor.

### Önceki Windows ve tarayıcı uzantısı çalışmaları

- Yapıştırılan bağlantının seçenekleri ana pencere içinde açılır. Uzantı, YouTube bağlantısındaki oynatma listesi bilgisini korur.
- Oynatma listesinde videolar tek tek, topluca veya sıra aralığıyla seçilebilir. İndirme öncesinde uygun kalitedeki, daha düşük kalitedeki ve erişilemeyen videolar sayılır. Kullanıcı düşük kaliteyi kabul edebilir veya bu videoları atlayabilir.
- Liste indirmeleri aynı eşzamanlı indirme sınırında tek grup halinde izlenir. Özgün sıra numarası korunur ve liste adına klasör açılabilir. Başarısız öğeler ayrı ayrı veya topluca yeniden denenebilir.
- Kuyrukta biçim, çözünürlük, ilerleme, hız, kalan süre ve hata nedeni görünür. Tamamlanan dosya açılabilir veya klasöründe gösterilebilir.
- Windows ayarları seçim anında kaydedilir. Eşzamanlı indirme sayısının yanında yeniden başlatma notu, otomatik indirme açıkken tercih özeti görünür.
- Tarayıcı uzantısı başlığındaki ünlem kurulum adımlarını açar. Video düğmesi oynatıcı dışında konumlanır, dört köşe seçilebilir ve varsayılan sağ üsttür.

### Önceki Android uygulamasındaki geliştirmeler

- Ana ekranda video bağlantısı yazılabiliyor veya yapıştırılabiliyor. **Bağlantıyı incele** düğmesi ve klavyenin git eylemi indirme seçeneklerini açıyor.
- Ana ekran ve Android paylaşım menüsü aynı kaydırılabilir alt indirme panelini açıyor. Panelde ses veya video, kalite ve çıktı biçimi seçilebiliyor.
- Geçerli bir HTTP veya HTTPS bağlantısı bulunamadığında kullanıcıya hata gösteriliyor.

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
