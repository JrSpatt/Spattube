# Spattube değişiklikleri

## v1.1

Android arayüzü ve kuyruk kartı yenilendi, indirme aşamaları görünür hale geldi ve Windows seçenek paneli hızlandırıldı. En alttaki Doğrulanacaklar listesi cihazda ve gerçek tarayıcılarda denenmesi gereken noktaları içerir.

### Added

- Android kuyruk kartı, motorun ham çıktısı yerine gerçek aşamayı gösteriyor: Bağlantı çözümleniyor, İndiriliyor, Akışlar birleştiriliyor, İşleniyor, Dosya kaydediliyor, Tamamlanıyor. İlerleme, hız ve kalan süre yalnız motor gerçek değer bildirdiğinde görünüyor. Metinler İngilizce ve Türkçe eklendi (`DownloadStageText.kt`).
- Android sekme geçişlerinde 160 ms yumuşak içerik geçişi eklendi (`res/anim`).
- Windows seçenek panelinde YouTube bağlantısının küçük resmi çözümleme beklemeden hemen gösteriliyor.
- Windows seçenek paneli, kayıtlı bir tercih varsa son seçimi hemen gösterip çözümleme sürerken **Son seçimle indir** ile indirmeyi başlatabiliyor. Kayıtlı yükseklik üst sınır olarak kullanılıyor.

### Improved

- Android alt sekme çubuğu daha kompakt: en küçük yükseklik 60 dp yerine 52 dp, öğe iç boşluğu 6 dp, seçim göstergesi 32 dp. Dokunma hedefi 48 dp altına inmiyor.
- Android seçim göstergesi, seçili öğe değiştiği karede hareket etmeye başlıyor. Çizim sırasında ek kare bekletmek kaldırıldı. Sürükleme bırakıldığında gösterge ve içerik aynı hedefe aynı anda gidiyor. Hızlı dokunmalarda son seçim kazanıyor.
- Android kuyruk kartı küçültüldü: oran 2:1 yerine 3:1, başlık ve çıktı tek satır, duraklat ve iptal düğmeleri daha küçük.
- Android kuyruk kartı, başlık gelene kadar uzun bağlantı yerine kısa kaynak adı gösteriyor (YouTube, YouTube Shorts veya alan adı).

### Fixed

- Android kuyruk ve etkin indirme ekranlarının boş durumu, ekran açıldığında son bilinen durumdan başlıyor. Akıştaki ilk değere kadar yanlış boş durum çizilmiyor.
- Android indirme başlığı, yazarı ve küçük resmi aktarım başlamadan kartta görünüyor. Önceden bu bilgi indirme bitene kadar boş kalıyordu. Güncelleme yalnız bu üç alanı ve yalnız başlık boşsa yazıyor, durum ve diğer alanlara dokunmuyor.

### Performance

- Android: yt-dlp metadata çıktısı aktarımdan önceki aşamaya taşındı ve `--no-simulate` açıkça verildi. Ek bir çözümleme çağrısı eklenmedi.
- Windows ses indirme: hedef M4A veya Opus ise kaynak akış aynı kodekte seçiliyor. Çıkarma adımı yeniden kodlamak yerine akışı kopyalıyor. MP3 yeniden kodlama gerektirmeye devam ediyor.
- Windows seçenek paneli çözümlemeyi beklemeden indirmeyi başlatabiliyor.

### Build & Distribution

- Uzantı kurulum rehberi Windows paketleme yolunda doğrulandı: `Spattube.App.csproj` uzantı klasörünü yayına kopyalıyor ve tek dosya paketine gömmüyor, `windows/build.ps1` `extension/manifest.json` dosyasını zorunlu tutuyor, Inno Setup betiği `dist` klasörünü alt klasörleriyle paketliyor, workflow aynı klasörü ZIP’liyor. Bu kısımda değişiklik gerekmedi.
- `source-manifest.json` değişen ve yeni dosyaların SHA-256 değerleriyle güncellendi. `deploy.cmd` ve `packaging/deploy.ps1` değişmedi, aynı sözleşmeyle çalışıyor.

### Doğrulanacaklar

Aşağıdakiler kaynakta uygulanan değişikliklerin cihazda veya derlemede doğrulanması gereken noktalarıdır. Hiçbiri bu teslimde çalıştırılmadı.

- Gradle ve dotnet derlemeleri. Android tarafında `NavOptions.anim`, Room sorgusu ve yeni çözümleme çağrıları, Windows tarafında `DownloadOptions` değişiklikleri ilk kez derlenecek.
- Sekme geçişi: dokunma, kısa ve uzun sürükleme, iptal edilen sürükleme, hızlı art arda dokunma, geri tuşu, klavye açıkken davranış, sistem gezinme alanı. Gösterge ile içeriğin aynı karede yerleşmesi gerçek cihazda kare sürelerine bakılarak doğrulanmalı.
- Kuyruk kartı: küçük ekranda başlık, düğmeler ve aşama metninin taşmaması. Aşama metinlerinin yt-dlp çıktısındaki gerçek satırlarla eşleşmesi.
- `--print before_dl:` çıktısının ilerleme satırlarıyla birlikte beklendiği gibi okunması. Başlık aktarımdan önce kartta görünmeli.
- Android hız karşılaştırması. Kısa video, uzun video, doğrudan dosya, soğuk ve sıcak açılış için ilk bayt ve toplam süre ayrı ölçülmeli. Eşzamanlı parça sayısı (`-N`), aria2c ve doğrudan HTTP yolunun koşulları kaynakta incelendi, değiştirilmedi.
- Android önce önbelleğe indirme ve MediaStore kopyası ayrı ölçülmeli. Doğrudan yazma yolu, hızlı HTTP yolunu devre dışı bıraktığı için değiştirilmedi.
- Windows: M4A ve Opus çıktıda kopyalama yolunun seçilmesi, **Son seçimle indir** akışı, YouTube küçük resminin Shorts ve `youtu.be` bağlantılarında görünmesi.
- Windows MP4 ve WebM: kaynak kodekler uyduğunda yt-dlp’nin yeniden kodlamayı atladığı varsayıldı (`--recode-video` aynı kapsayıcıdaki dosyayı atlıyor). Bu davranış kaynakta değil yt-dlp sürümünde. Kodek uyumsuzsa mevcut yeniden kodlama davranışı korundu.
- Geçerli çözümleme sonucunu indirme işinde yeniden kullanmak (`--load-info-json`) bu teslimde uygulanmadı. İmzalı medya adresleri kısa ömürlü ve kazanç ölçülmeden güvenli sayılmadı.
- Uzantı kurulum rehberi gerçek Chrome, Edge ve Brave’de elle denenmeli.

## v1

### Added

- Android paylaşımından doğrudan kuyruğa alma ve uygun medya dosyaları için HTTP indirme.
- Eklentide sekmeye ait medya listesi ve onaya bağlı YouTube ağ algılaması.
- Firefox Native Messaging kaydı, kullanıcı bazlı Windows kurulumu ve kaldırma akışı.

### Improved

- Android alt sekmelerinde tıklama ve sürükleme aynı seçimi kullanıyor. Seçim animasyonu her yeni hedefte önceki animasyonu durduruyor.
- Windows sistem temasını izliyor. Eklenti düğmesi ve açılır panel daha kompakt yüzeyler kullanıyor.

### Fixed

- Windows’ta Uzantıyı kur düğmesi Chrome, Edge ve Brave’de boş sekme yerine adresi ve uzantı klasörünü kopyalatabilen yerel kurulum rehberini açıyor.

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
