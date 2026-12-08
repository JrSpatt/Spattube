# Spattube değişiklikleri

## v2.6

### Android

- Uygulama içi otomatik güncelleme eklendi: açılışta günde bir kez arka planda GitHub Releases denetlenir, yeni sürüm bulunduğunda sürüm notlu **İndir ve kur** penceresi açılır ve APK indirilerek sistem kurulum ekranı başlatılır (`REQUEST_INSTALL_PACKAGES`).
- Ayarlar → Hakkında bölümüne manuel **Uygulama güncellemesini denetle** satırı eklendi.

### Windows ve tarayıcı uzantısı

- Uygulama içi otomatik güncelleme eklendi: açılışta günde bir kez GitHub Releases denetlenir ve Ayarlar’da **Uygulama güncellemesini denetle** düğmesi sunulur; yeni sürüm bulunduğunda kurulum paketi indirilip başlatılır.
- Uygulama güncellendiğinde uzantı dosyaları otomatik yenilenir; tarayıcı uzantısı yeni sürümü bildirene kadar uygulamada kapatılabilir **Yenile** hatırlatma çubuğu gösterilir.
- Dinamik Mix (`RD...`) oynatma listesi bağlantıları `/playlist?list=` biçimine çevrilmeden özgün izleme adresiyle korunarak liste açma hatası giderildi.

### Genel ve depo

- Belgeler ve arayüz metinleri genel video ve ses indirici (media downloader) diline düzenlendi.
- Dahili geliştirme notları ve kullanılmayan eski `android/app/` klasörü depodan temizlendi.

## v2.5.1

- Android **Kitaplık** ekranında sil düğmesi satırındaki `fillMaxWidth()` kaldırılarak başlık sütununun `0 dp` genişliğe sıkışması giderildi; indirilenlerin adı orta boyutta (en fazla 2 satır) görünür hâle getirildi.
- Android indirme tamamlanma bildirimindeki uzun `/storage/...` dosya yolu ve başlık tekrarı kaldırıldı; bildirim yalnızca **İndirildi** başlığı, dosya adı ve **Dosya Aç / Paylaş** düğmelerini gösterir.

## v2.5

- Android açılışında (`App.onCreate`) `auto_update_ytdlp` açıkken günde bir arka planda otomatik `yt-dlp` güncellemesi çalıştırılır; böylece pil kısıtlaması olan cihazlarda (MIUI vb.) motor eski sürümde takılı kalmaz.
- Android `DownloadWorker` `HTTP Error 403` kurtarmasında yarım kalan `.part` dosyaları da temizlenir ve `auto_update_ytdlp` açıksa yeniden denemeden önce `yt-dlp` otomatik güncellenir.
- Android **Günlükler** penceresine (`FailureAction`) metin seçimi (`SelectionContainer`) ve tek dokunuşla **Kopyala** düğmesi eklendi.
- `packaging/deploy.ps1` önceki kendi `Spattube v...` yayın commit'lerini çakışma saymadan doğrudan yeni sürüm gönderecek şekilde güncellendi.

## v2.4.1

- Android ana ekran, Kuyruk, Kitaplık ve Ayarlar ekranlarının kökü `Surface(color = background, contentColor = onBackground)` ile sarılarak koyu temada siyah kalan tüm sekme başlıkları ve metinler düzeltildi.
- Android `DownloadWorker` içinde YouTube `HTTP Error 403: Forbidden` hatasında `yt-dlp` önbelleği ve `.info.json` temizlenerek alternatif YouTube istemcisiyle (`android_vr,tv_embedded,default`, `--no-cache-dir`) otomatik 1 kez yeniden deneme eklendi.

## v2.4

### Android

- Paylaşımda varsayılan hızlı indirme kapatıldı (`quick_download = false`, mevcut kurulumlarda tek seferlik geçişle). Paylaşım menüsünden Spattube seçildiğinde tam uygulamaya geçmeden mevcut uygulamanın üzerinde şeffaf arka planlı Video/Ses · Kalite · Uzantı seçenek penceresi açılır; seçim onaylanınca kuyruğa alınır ve kaynak uygulamada kalınır.
- 32-bit ARM (`armeabi-v7a`) desteği kaldırılarak yalnız ARM64 (`arm64-v8a`) derlemesine geçildi (APK boyutunda yaklaşık 45 MiB tasarruf).
- `RuntimeManager` içinde `redirectErrorStream = true` iken boş `stderr` yerine gerçek `yt-dlp` çıktısı korunarak hata bildirimlerindeki `ExecuteException` maskelenmesi giderildi; bildirim özetinde son `ERROR:` satırı önceliklendirilir.
- `DownloadWorker` içinde negatif `concurrentDownloads` çökmesi (`coerceAtLeast(0)`), `collectLatest` yarış koşulu / çift indirme başlatma ve durum ezilmesi (`activeLaunchIds` + başlatma öncesi toplu durum güncellemesi) ile `.description`/`.txt` uzantı filtresi düzeltildi.
- Ana ekran başlığındaki “Spat” metnine tema metin rengi verilerek koyu temada görünürlüğü düzeltildi. Hata bildirimindeki vektör simge bitmap’e çevrildi, özet bildirimler kendi kanallarına taşındı ve kuyruk ekranında `stages`/`SharedPreferences` bellek kullanımı düzenlendi.

### Windows

- Kalıcı kuyruk eklendi: aktif, bekleyen, duraklatılmış ve hatalı tekil/liste indirmeleri `%LOCALAPPDATA%\Spattube\queue.json` dosyasına atomik olarak kaydedilir. Uygulama kapatılırken kısmi dosyalar (`.spattube-<id>`) korunur; yeniden açıldığında kuyruk, liste grupları ve duraklatma durumu geri yüklenerek kaldığı yerden devam eder.
- `DownloadOptions` ve `AppSettings` içindeki kaydetme ve geçici dosya silme işlemleri kilitleme hatalarına karşı korundu.
- `YtDlpClient` içinde son 12 `stderr` satırı tutularak `aria2`, `403`, `410` ve süresi dolmuş çözümleme kurtarma mekanizmasının ıskalanması önlendi.
- `ToolManager` içinde `WorksAsync` hata akışı okunur hâle getirildi ve geçici arşiv silmeleri korundu. Kapanışta (`ExitApp`) 5 saniyelik güvenli zaman aşımı eklendi.
- Seçenek, liste ve yardım panellerindeki sabit koyu arka planlar sistem temasına uyumlu dinamik fırçalara geçirildi; tamamlanan dosya açma hatası satırda gösterilir.

### Tarayıcı uzantısı ve dağıtım

- YouTube üst konum yerleşiminde sabit üst arama çubuğu (`#masthead-container`) çakışması önlendi; `scroll` dinleyicisi yalnızca Shorts’ta çalışacak ve video olmayan sayfalarda gereksiz NativeHost sorgusu atılmayacak şekilde düzenlendi.
- Uzantı yenileme/güncellemede oluşan mükerrer bağlam menüsü kimliği hatası giderildi.
- GitHub Actions `release.yml` iş akışı artık tüm `CHANGELOG.md` yerine yalnızca ilgili sürüm etiketinin bölümünü ayıklayıp Release açıklaması olarak yayımlar.

## v2.3.1

- Windows ana penceresinde kapat düğmesi artık mevcut küçültme tercihinden bağımsız olarak uygulamadan çıkar. Küçült düğmesi çalışmayı sürdürür.
- Tekil indirmeler, oynatma listeleri ve geçmiş için ortak iki satırlı düzen kullanılır. Başlık, kalite ve durum daha küçük yazıyla gösterilir. İlerleme çizgisi yalnız aktarım sırasında görünür. Uzun başlık ve hata metni üzerine gelince okunabilir.
- YouTube sayfa düğmesi açıklamaya göre değil oynatıcı kapsayıcısının üst veya alt kenarına göre yerleştirilir. Sağ/sol seçimi aynı satır içinde uygulanır. Tarayıcıya dönüldüğünde konum tercihi yeniden okunur.

## v2.3

- Windows oynatma listeleri açılır başlık altında numaralı video satırları gösterir. Yeni veya son biten liste en üste taşınır. Tekil tamamlanan, başarısız ve iptal edilen indirmeler ayrı açılır bölümlerde toplanır.
- Liste başlığından tümünü duraklatma, sürdürme ve ayrı bir komutla iptal eklendi. Bekleyen işler durur. Etkin işin kısmi dosyaları oturum boyunca korunur. Yerleşik indirici ve aria2c kullanılırken kaldığı yerden devam kaynağın desteğine bağlıdır.
- Android hata bildirimi ilgili işin aşamasını, özetini ve mevcutsa günlüğünü açar. İndirme seçenekleri değiştirildiğinde aynı hatalı iş tekrar sıraya alınır. Doğrudan kaydedilen dosya ile boş önbellek ve tamamlanma bildiriminden kaynaklanan yanlış hata durumları ele alındı.
- Android ana ekranındaki iki açıklama kaldırıldı. Başlığa Spattube logosu ve kırmızı “tube”, ayarlara dişli, bildirimlere Spattube simgeleri eklendi.
- YouTube sayfa düğmesinin metni “İndir” oldu. Normal video ve Mix’te düğme video bilgi alanına yerleştirilir. Shorts’ta uygun boşluk yoksa gizlenir.
- Kaynak ve belgeler v2.3 için hazırlandı. Cihaz ve derleme doğrulamaları bekliyor. Bildirilen aralıklı Android hatasının gerçek örnekte giderildiği henüz doğrulanmadı.

## v2.2

### Android

- Etkin Android modülündeki eski YTDLnis ekranları, adaptörleri, gezinme grafikleri, tercih ekranları ve bunlara özel görsel kaynaklar kaldırıldı. Başlatıcı, paylaşım, kısayollar ve kuyruk bildirimleri Spattube ekranlarını açacak şekilde bağlandı. Eski başlatıcı adı için uyumluluk takma adı bırakıldı.
- Üç sekmeli alt çubuk küçültüldü. Sekme göstergesi ve yatay kaydırma aynı sayfa durumunu izliyor. Ana ekrandan YouTube’da metinle arama, sonuçtan kalite seçimi ve bağlantıdan doğrudan seçenek kartına geçiş eklendi.
- Eski XML renk temaları ve tercih bileşenlerine ait stiller temizlendi. Yeni ekranlarda doğrudan kullanılan 118 metin anahtarına genel Türkçe kaynak sağlandı.
- Temel tercihler, ek ayarlar ve geliştirici seçenekleri Compose arayüzüne taşındı. Dil, yüksek kontrast, paylaşım kısayolu, kuyruk sayıları, küçük resimler, ses dili ve kalite tercihleri bağlandı. Tercihleri sıfırlamak için onay gerekir. İşlem indirilmiş dosyalara veya geçmişe dokunmaz.
- Video kalitesi için üst çözünürlük sınırı ve seçili kapsayıcı motora iletilir. Açıkça seçilen ses bit hızı gerekirse son işlemde uygulanır. Kalite veya işlem gerektiren seçimlerin doğrudan indirme yolunda atlanması önlendi.
- Paylaşım ve arama hatalarına geri bildirim, kuyruktaki başlıksız bağlantıya alan adı ve motor güncellemesine sonuç bildirimi eklendi. Geçmiş dosyalarını açma ve paylaşma işlevi eski ekran kodundan ayrıldı.
- Kullanıcıya terminal girişi sunulmaz. Mevcut kurulumların Room şeması ve motorla ortak tercih anahtarları korunur. Önceki derlemede raporlanan iki Room sorgusu, günlük içeriğini okumadan sonuç modelinin beklediği log sütununu döndürecek şekilde düzeltildi.

### Windows ve tarayıcı uzantısı

- Mevcut toplu liste seçimi, liste adlı hedef klasör ve numaralı dosya adları korundu. Durum alanı her etkin videoyu ayrı satırda gösterir. Listede sıra, toplam öğe, başlık, kalite ve motorun bildirdiği hız ile kalan süre okunabilir. Başarısız öğelerin sayısı ayrıca gösterilir.
- Süresi dolmuş medya bağlantısı veya harici indirici hatasında sınırlı yeniden deneme eklendi. Motor doğrulaması başarısız olursa bağımsız, doğrulanmamış bir çalıştırılabilir dosyaya geçiş kaldırıldı.
- Tarayıcı uzantısı kısmi HTTP 206 yanıtını veya aralık belirten bağlantıyı tek başına tam video olarak göndermez. Kullanıcı bu adayı seçince sekme adresi masaüstü uygulamasına gider. Tam medya yanıtları doğrudan gönderilebilir. Mevcut tarayıcıya özel uzantı kurulum rehberi korundu.

### Teslim

- Türkçe ve İngilizce README güncellendi. Kaynak dosya dökümü ve teslim sonrası doğrulama listesi eklendi.
- ZIP içindeki deploy.cmd, parametresiz çalıştırıldığında önce kuru deneme yapar ve yayın için onay ister. Kaldırılacak eski Android dosyaları tabandaki Git içerik kimlikleriyle doğrulanır. Uzakta değişmiş bir dosyayla çakışma varsa işlem durur.
- Yalnızca kaynak teslimidir. Derleme, imza, cihaz testleri ve yayın bu teslim sırasında çalıştırılmadı.

## v2.1.1

- Android indirme seçeneklerinde eksik Compose `Modifier` içe aktarımı eklendi. Kalite ve biçim satırlarında bildirilen iki Kotlin hatası giderildi.

## v2.1

Android'de eski arayüzden tamamen çıkış. Ayarlar yeni tasarıma taşındı ve uygulama içinden indirirken kalite artık soruluyor. Aşağıdaki her madde kaynakta uygulandı. Derleme ve test yapılmadı, doğrulanacak noktalar en altta.

### Added

- İndir'e basınca açılan seçenek penceresi: Video veya Ses, kalite (En iyi, 2160p'den 360p'ye, ses için 192, 128 ve 64 kbps) ve biçim (MP4, MKV, WEBM, MP3, M4A, OPUS). Son seçim hatırlanıyor. Varsayılan biçim, eski ayardaki video ve ses biçiminden geliyor.
- Yeni ayarlar ekranı, ekranların üstüne kayarak açılıyor: paylaşımdan hızlı indirme, eşzamanlı indirme, indirme başına parça, aria2c, varsayılan video ve ses biçimi, kapak resmini gömme, bölümler, altyazı, SponsorBlock, tema, dil, yt-dlp otomatik güncelleme ve şimdi güncelle, Hakkında (sürüm, YTDLnis atfı, GPLv3). Ayarlar, motorun zaten kullandığı anahtarları okuyup yazıyor.
- Tema seçimi: Sistem, Açık, Koyu.

### Improved

- Paylaşım menüsünden gelen bağlantı, hızlı indirme kapalıyken artık eski kart yerine yeni seçenek penceresini açıyor.
- Dışarıdan açılan bağlantılar (paylaşım ve bağlantı açma) İndir sekmesinde seçenek penceresiyle başlıyor.
- Bildirimlerdeki yeniden yapılandırma istekleri Kuyruk sekmesine gidiyor.

### Removed

- Eski ayarlar ekranlarına ve eski ana ekranlara artık hiçbir yoldan ulaşılmıyor: başlatıcı, kısayollar, bağlantılar, paylaşım ve bildirimler yeni arayüzü açıyor. Eski etkinlik yalnızca intent'i devrediyor.
- Dil ayarı, sistemin uygulama dili ekranına yönlendiriyor (Android 13 ve üzeri).

### Build & Distribution

- Yeni bağımlılık eklenmedi. `source-manifest.json` güncellendi. `deploy-v2.1.cmd` eklendi, `deploy-v2.0.cmd` kaldırıldı.
- Eski arayüzün kodu (parçalar, adaptörler, XML dosyaları) bu sürümde yerinde duruyor ama hiçbir yerden açılmıyor. Derleme yeşil olduktan sonra ayrı bir adımda siliniyor, böylece kör toplu silme derleme hatası riskini artırmıyor.

### Doğrulanacaklar

Hiçbiri bu teslimde çalıştırılmadı.

- Derleme: `AlertDialog` içeriği, `AnimatedVisibility` ve `Switch(onCheckedChange = null)` kullanımı, `Format(format_id = ...)` adlı parametreler, `UpdateUtil.updateYTDL()` dönüşü. İlk `error:` satırını getir.
- Kalite seçimi: seçilen kalitenin ve biçimin gerçekten indirilen dosyada görünmesi (örneğin 720p ve MKV, 128 kbps ve M4A). Genel kalite kimlikleri (`720p_ytdlnisgeneric`, `ba`) eski motorla aynı yoldan işleniyor.
- Ayarlar: anahtarların eski değerleri okuması (özellikle `concurrent_downloads` ve `concurrent_fragments` Int olarak saklanıyor mu), değişikliğin sonraki indirmede etkili olması.
- Tema: Açık, Koyu ve Sistem seçimlerinin anında uygulanması ve durum çubuğu simgelerinin rengi.
- Paylaşım: hızlı indirme açıkken doğrudan kuyruğa girmesi, kapalıyken uygulamanın İndir sekmesinde pencerenin açılması.
- Bildirim ve kısayollar: yeni arayüzün doğru sekmede açılması.
- Dil satırı Android 13'ün altında görünmüyor.

## v2.0

Android arayüzünün yeniden yazılmasının ilk bölümü. Ana ekranlar sıfırdan Jetpack Compose ve Material 3 ile yazıldı. Ayarlar ve eski ekranların temizliği sonraki bölümde. Aşağıdaki her madde kaynakta uygulandı. Derleme ve test yapılmadı, doğrulanacak noktalar en altta.

### Added

- Üç ana ekran tek bir sayfalayıcıda: **İndir**, **Kuyruk**, **İndirilenler**.
- Yüzen sekme çubuğu: yanlardan içeride, alt kenarın biraz üstünde. Seçim kapsülü sayfalayıcının konumunu izliyor, kaydırırken parmakla birlikte hareket ediyor. Dokununca içerik kayarak geçiyor, dokunma dalgası veya basma animasyonu yok. Kuyruk sekmesinde çalışan ve bekleyen indirme sayısı rozet olarak görünüyor.
- Yeni tema (renkler, yazı tipi, köşeler), açık ve koyu mod sistemi izliyor.
- İndir ekranı: bağlantı alanı, yapıştır düğmesi, panodaki bağlantı önerisi, kuyruktaki indirme sayısı. İndirme, paylaşım menüsündeki hızlı indirmeyle aynı adımları kullanıyor (çerezleri yenile, türü seç, öğeyi oluştur, kuyruğa al).
- Kuyruk ekranı: Çalışıyor, Sırada, Hata, İptal süzgeçleri. Çalışan kartlarda gerçek aşama metni ve ilerleme, duraklat, sürdür, iptal et, yeniden dene ve kaldır eylemleri.
- İndirilenler ekranı: arama, açma, paylaşma, onaylı silme.
- Yeni İngilizce ve Türkçe metinler (`sp2_` ön ekli).

### Improved

- Başlatıcı, kısayollar ve bildirim dokunuşları yeni arayüzü açıyor. Bildirimlerdeki hedefler eşleniyor: Queue → Kuyruk, Downloads → İndirilenler, Search → İndir.
- Geri tuşu önce İndir sekmesine dönüyor, sonra uygulamadan çıkıyor.

### Removed

- Ana ekranlarda eski alt çubuk görünmüyor. Kodu, ayar ekranları yeniden yazılana kadar yerinde duruyor.

### Build & Distribution

- Yeni bağımlılık eklenmedi. Compose derleyici eklentisi ve Material 3 zaten projedeydi.
- `source-manifest.json` değişen ve yeni dosyaların SHA-256 değerleriyle güncellendi. `deploy.cmd` ve `packaging/deploy.ps1` değişmedi.
- Kaynak ZIP'inin köküne `deploy-v2.0.cmd` eklendi. Manifestte olmadığı için depoya gönderilmiyor. Pencere artık hata yazısını gösterip açık kalıyor.
- `packaging/rebase-base.ps1` eklendi. Uzak `main` bu paketten daha yeni Spattube sürümleri içerdiğinde (kuru denemede "Remote changes overlap this package") paketin tabanını güncel uzak `main`'e taşıyor. Yalnızca uzakta tabandan beri atılan her işlem "Spattube vX.Y" biçiminde bir deploy ise çalışıyor, başka bir işlem varsa durup bunu söylüyor.

### Doğrulanacaklar

Hiçbiri bu teslimde çalıştırılmadı. Android Gradle derlemesi bu kodu ilk kez derleyecek.

- Derleme: Compose API kullanımı (`HorizontalPager`, `LinearProgressIndicator`, `TextFieldDefaults.colors`), `PathParser` ile ikonlar, ViewModel işlev imzaları. Hata olursa ilk `error:` satırını getir.
- Sekme çubuğu ve sayfalayıcı: kaydırırken kapsülün parmağı izlemesi, dokununca içeriğin ve kapsülün birlikte kayması, uzak sekmeye dokunma, hızlı art arda dokunma.
- Sistem çubukları: kenardan kenara düzen, durum ve gezinme çubuğu simge renkleri, klavye açıkken İndir ekranı.
- Kuyruk: duraklat, sürdür, iptal, yeniden dene, kaldır eylemleri ve aşama metninin canlı güncellenmesi.
- İndirilenler: liste, arama, açma, paylaşma ve silme. Küçük resimlerin Picasso ile listede yüklenmesi.
- Ayarlar: dişli simgesiyle eski "Daha fazla" ekranının açılması ve geri tuşuyla yeni arayüze dönülmesi.
- Bildirime dokununca doğru sekmenin açılması. Yeniden yapılandırma isteği olan bildirimler eski ekranda kalıyor.
- Tema: yeni arayüz sistemin açık/koyu ayarını izliyor. Eski ekranlardaki tema ayarını izlemiyor.
- Eski arama ekranı ve YouTube araması bu bölümde yok.
- Sonraki bölüm: ayarların yeniden yazılması, gereksiz ayarların ve ekranların silinmesi, kullanılmayan eski metinlerin temizlenmesi.

## v1.2

Windows ve tarayıcı uzantısı sürümü. Oynatma listesi tek tıkla iniyor ve durumunu satır satır gösteriyor, indirme aynı video için yapılan çözümlemeyi yeniden kullanıyor, uzantının sayfa düğmesi ayardan kapatılabiliyor. Aşağıdaki her madde kaynakta uygulandı. Derleme ve test yapılmadı, doğrulanacak noktalar en altta.

### Added

- Oynatma listesinde **Hepsini indir** ve **Seçili N videoyu indir** düğmeleri eklendi. Videolar tek tek kontrol edilmeden hemen kuyruğa giriyor, yt-dlp seçilen sınıra kadar en iyi kaliteyi alıyor.
- Oynatma listesi satırı toplam ilerlemeyi ve `3/10 · Başlık · 1080p · MP4 · 2,4MiB/s · kalan 00:12` gibi bir durum satırını gösteriyor.
- Her videonun kalite etiketi yt-dlp'nin gerçekten seçtiği yüksekliği gösteriyor (örneğin 1080p yoksa 720p).
- Windows ayarlarına **Videonun yanında “Spattube ile indir” düğmesini göster** seçeneği eklendi. NativeHost bu ayarı uzantıya iletiyor, kapalıyken uzantı sayfa düğmesini göstermiyor.
- Uzantı simgesindeki ana düğme **Bu sekmedeki videoyu indir** olarak adlandırıldı. Sayfa düğmesi kapalıyken geçerli sekmeyi buradan indirebilirsin.
- Windows ayarlarına **Tanılama (aşama süreleri)** bölümü eklendi. Bellekte tutulan günlük `resolve`, `extract`, `first-byte` ve `download-total` sürelerini gösteriyor.
- Windows ayarlarına **Aynı video için çözümlemeyi yeniden kullan** seçeneği eklendi.
- İngilizce ve Türkçe ayrıntılı README ve ROADMAP.md eklendi.

### Improved

- Oynatma listesi her zaman liste adıyla bir klasöre kaydediliyor. “Liste adıyla klasör oluştur” kutusu kaldırıldı. Klasör adı panelde gösteriliyor.
- Oynatma listesi panelindeki kalite kontrolü isteğe bağlı oldu ve **Önce kalitelerini kontrol et** adını aldı.
- Windows seçenek paneli YouTube bağlantılarında başlığı ve kanal adını YouTube'un oEmbed yanıtından hemen gösteriyor. 4 saniyede cevap gelmezse veya hata olursa sessizce atlanıyor.

### Fixed

- Büyük oynatma listelerini indirmek için her videonun üç paralel çözümlemeyle önce kontrol edilmesi zorunluydu. Bu adım artık zorunlu değil.
- Kalite etiketi, yt-dlp daha düşük bir yükseklik seçtiğinde bile istenen yüksekliği gösteriyordu. Artık yt-dlp'nin gerçekten seçtiği yükseklik görünüyor.

### Performance

- yt-dlp artık paketlenmemiş sürümüyle çalışıyor (`tools\ytdlp\<sürüm>`). Ölçümde tek dosyalı `yt-dlp.exe` her açılışta yaklaşık 1000 ms, paketlenmemiş sürüm yaklaşık 300 ms sürdü. Bu sürüm kendini güncelleyemediği için Spattube yeni sürümü indiriyor, sürümün SHA-256 sağlama dosyasıyla karşılaştırıyor, `--version` ile bir kez deniyor ve ancak o zaman geçiyor. Eski sürüm sonraki açılışta siliniyor. Kurulum olmazsa tek dosyalı sürüme dönülüyor.
- İndirme, seçenek panelinin yaptığı çözümlemeyi yeniden kullanıyor (`--load-info-json`). Sonuç en çok 8 kayıt ve 3 dakika boyunca yalnız bellekte tutuluyor, indirme için geçici bir dosyaya yazılıp bitince siliniyor. Çözümleme artık çalışmazsa indirme kendiliğinden bağlantıdan yeniden başlıyor.
- Motor sürümü, `yt-dlp.exe` değişene kadar hatırlanıyor. Sürümü okumak için yt-dlp her seferinde başlatılmıyor.

### Build & Distribution

- `source-manifest.json` değişen ve yeni dosyaların SHA-256 değerleriyle güncellendi. `deploy.cmd` ve `packaging/deploy.ps1` değişmedi.
- Kaynak ZIP'inin köküne `deploy-v1.2.cmd` eklendi. Manifestte olmadığı için depoya gönderilmiyor. Kuru deneme yapar, onay ister ve `v1.2` etiketini gönderir.

### Doğrulanacaklar

Hiçbiri bu teslimde çalıştırılmadı.

- `dotnet` derlemesi. `DownloadGroup`, `YtDlpClient`, `PlaylistOptions`, `MainWindow` ve genişletici başlık şablonu ilk kez derlenecek.
- Çözümlemeyi yeniden kullanma: indirilen kalitenin seçilenle aynı olması, Tanılama'da `extract` satırının `reused resolve` ve daha kısa görünmesi. Kalite farklı çıkarsa ayarı kapatıp satırları paylaş.
- Kalite etiketi: `FMT|` çıktısının yüksekliği doğru okuması. Ses indirmelerinde boş kalması beklenir.
- Oynatma listesi: özel karakterli liste adı, 10'dan fazla video, iki eşzamanlı indirmede durum satırının en küçük sıralı etkin videoyu göstermesi, başarısızları yeniden deneme.
- Uzantı: ayar kapatılınca düğmenin sekmeye dönüldüğünde (en çok 10 saniye içinde) kaybolması, uzantı simgesindeki düğmenin geçerli sekmeyi indirmesi.
- oEmbed: Shorts ve `youtu.be` bağlantıları. Yaş kısıtlı videolarda cevap gelmeyebilir, sessizce atlanır.
- Paketlenmemiş yt-dlp: ilk açılışta `tools\ytdlp\<sürüm>` kurulumu, sağlama toplamı denetimi, ardından başlangıcın yaklaşık 300 ms'e inmesi. Güncelleme akışı (yeni sürümün yanına kurulup geçilmesi, eski sürümün silinmesi), antivirüsün yeni klasörü taraması ve kurulum başarısız olursa tek dosyalı sürüme dönüş. Mevcut kurulumlarda eski `tools\yt-dlp.exe` yeni sürüm çalışınca siliniyor.
- Uygulanmadı: oynatma listesi için tek işlemli indirme. Ölçüm gerektiriyor.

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
