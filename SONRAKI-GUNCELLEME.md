# Spattube · Claude Web için kaynak güncelleme görevi

Bu çalışma için iki ek var. Birinci ek güncel Spattube kaynak ZIP’i. İkinci ek bu görev dosyası. Projeyi incelemek ve düzenlemek için yalnızca bu ekleri kullan. Kullanıcının bilgisayarına, yerel dosya yollarına, GitHub hesabına, çalışma kayıtlarına ve cihazına erişimin olmayacak. Aşağıda geçen proje yolları ZIP’in köküne göredir. Video ve ekran görüntüsü ayrıca verilmeyecek. Bunlardan doğrulanan gözlemler aşağıda yazılıdır.

**Teslim:** Android, Windows ve eklenti kaynaklarını incele. Bu belgede istenen kapsamı kaynakta düzelt ve güncellenmiş kaynak ZIP’ini, çalıştırmaya hazır deploy.cmd betiğini ve changelog çıktısını ver. Ana iş Android’in yeniden tasarımı ve indirme akışının optimizasyonu. Windows önerilerini kaynakta değerlendir ve mevcut kalite, biçim ve kullanıcı tercihlerini koruyarak güvenli biçimde uygulanabilen düzeltmeleri ekle. Uzantı kurulum düzeltmesi ZIP’te hazır. Onu koru ve Windows paketleme yolunda yer aldığını kaynak üzerinden doğrula.

**Çalışma sınırı:** Yalnızca kaynak incelemesi, kaynak düzenleme ve istenen teslim dosyalarını hazırlama. Gradle, dotnet, Inno Setup, APK/EXE/CRX/XPI üretimi, emülatör, test çalıştırma, cihaz ölçümü, Git işlemi, GitHub Actions tetikleme, mağaza gönderimi ve deploy istenmiyor. İmzalama anahtarı, parola veya GitHub erişimi isteme. Kaynakta doğrulanamayan davranışları ve daha sonra kullanıcı tarafından doğrulanacak noktaları açıkça yaz.

Mevcut etiket v1 ve uygulama sürümü 1.0. Sıradaki sürüm numarasını kullanıcı belirleyecek.

## 1. Şimdiye kadar yapılanlar

| Alan | Mevcut durum |
| --- | --- |
| **Android** | YTDLnis GPLv3 tabanındaki Android modülü Spattube markasına taşındı. Karşılama ekranı kaldırıldı. Arama YouTube ile sınırlı. Dört alt sekme ve kaydırılabilir seçim göstergesi, hızlı paylaşım, düzenlenmiş ayarlar, kuyruk ve geçmiş var. Ses ve video varsayılan olarak İndirilenler/Spattube’a kaydediliyor. |
| **Android indirme** | Paylaşım, yeni kurulumlarda açık olan hızlı modda doğrudan kuyruğa giriyor. İsteğe bağlı gelişmiş kart kalite ve biçim seçtiriyor. Doğrudan medya dosyalarında HTTP yolu var. Desteklenen büyük dosyalar için doğrulanmış Range isteği, sınırlı paralellik ve kaldığı yerden devam etme kullanılıyor. YouTube gibi sayfa bağlantıları ve akışlar yt-dlp/FFmpeg yolunu kullanıyor. Biçim sorguları kısa süre önbelleğe alınıyor ve eşzamanlı çağrılar birleştiriliyor. |
| **Windows** | Seçenek penceresi video bilgilerini alıyor, küçük resmi arka planda yüklüyor. Aynı bağlantıya eşzamanlı çözümlemeler birleştiriliyor. Oynatma listesi seçenekleri sınırlı paralellikle alınıyor. NativeHost çalışan uygulamadan istek kabul onayı alabiliyor. Windows kurulum ve kaldırma altyapısı var. |
| **Tarayıcı uzantısı** | Medya algılama ve sekme bazlı liste, isteğe bağlı YouTube ağ algılaması, sayfa ve medya bağlantısı gönderme, Native Messaging bağlantısını kısa süre yeniden kullanma eklendi. Chromium ve Firefox paketleme tarifleri var. |
| **v1 dağıtımı** | Kararlı v1 için kullanıcı onayıyla Android’de iki eski Kotlin başvurusu düzeltildi ve v1 etiketi düzeltme commit’i f3b8b40’a taşındı. O sırada Windows ve uzantı işleri başarıyla tamamlanmış, Android işi sürüyordu. Kullanıcı canlı takibin durdurulmasını istedi. Bu notta GitHub yeniden sorgulanmadı. |

Eski ANDROID-GUNCELLEME-PLANI.md, Android geçişinden önceki durumu da içeriyor. Sıradaki iş için güncel kaynak, bu not ve ANDROID-AYAR-KARARLARI.md içindeki kullanıcı seçimleri esas alınmalı. Terminal, kabuk, özel komut ve komut şablonları kapsam dışında. GPLv3 lisansı, kaynak atfı, uygulama kimliği, saklanan kullanıcı tercihleri ve indirme geçmişi korunmalı.

## 2. Cihazdan gelen geri bildirim

- **Geçiş videosu** yaklaşık 1,28 saniye ve 31 kare. İndirilenler’den Kuyruk’a geçerken yeni başlık ve kuyruk sekmeleri, alt çubuktaki gösterge iki hedefin arasındayken beliriyor. Yeni ekranın boş durum içeriği birkaç kare sonra geliyor. Kayıt, gösterge ile içerik değişiminin farklı anlarda gerçekleştiğini gösteriyor. WhatsApp videosu cihazın kare sürelerini veya takılmanın performans nedenini ölçmeye yetmez. Kaynakta gösterge animasyonunun çizim sırasında planlandığı ve ekran gezinmesinin başka bir çağrıdan tetiklendiği görülüyor.
- **Kuyruk ekran görüntüsü** “Çalışıyor” bölümünde bir YouTube Shorts bağlantısını ve “En iyi kalite” rozetini gösteriyor. Kartta uzun URL, büyük duraklat ve iptal düğmeleri var. Bu karede görevin çözümleme, aktarım, birleştirme veya kaydetme aşamasında olduğu anlaşılmıyor. Üst çubuktaki 709 KB/s göstergesi görevin hız ölçümü olarak kullanılamaz.
- **Kullanıcının kararı** Android arayüzü baştan tasarlanacak. Alt sekmeler altta kalacak ve çubuk daha kompakt olacak. Geçişler pürüzsüzleşecek. İndirme varsayılanları mümkün olan en hızlı ve kararlı akışa göre değerlendirilecek. Bunlar gelecek güncelleme için kaydedildi.

Eklerden aktarılan bu gözlemler inceleme girdisidir. Medya dosyalarına erişim beklenmiyor.

## 3. Android arayüzü ve gezinme · Öncelik 1

1. Ana Sayfa, İndirilenler, Kuyruk ve Daha Fazla/Ayarlar ekranlarını ortak, özgün Spattube tasarımıyla yeniden ele al. Opak yüzeyleri, açık/koyu tema desteğini ve erişilebilirliği koru. Büyük kapsül, kalın kenarlık, iri düğmeler ve geniş boş alanları küçült. İçerik ve temel eylemler görsel öncelik taşısın.
2. Alt çubuğu ekranın altına yakın tut. Mevcut dikey yükü ve alt boşluğu azalt. İkonların görsel boyutu küçülebilir, dokunma hedefleri Android erişilebilirliği için yeterli kalmalı. Sistem gezinme alanı ve klavye açıldığındaki davranış kontrol edilmeli.
3. Dokunma, sürükleme, seçili gösterge ve içerik geçişini tek gezinme durumu yönetsin. Sürüklemede gösterge parmağı takip etsin. Bırakıldığında içerik ve gösterge aynı hedefe uyumlu biçimde yerleşsin. Hızlı dokunmalarda son seçim kazanmalı. Çizim içinde animasyon başlatma ihtiyacını ve ayrı geçişleri incele.
4. Sekme ekranlarının kaydırma konumunu ve filtrelerini koru. Kuyruk boş durumu yeni başlıkla birlikte görünmeli. Kaynakta hızlı dokunma, kısa/uzun sürükleme, iptal edilen sürükleme ve geri tuşu akışlarını incele. Cihazda doğrulanacak davranışları teslim notuna yaz.
5. Kuyruk kartını küçült. Başlık gelene kadar kısa bir kaynak adı ve **Bağlantı çözümleniyor** gibi gerçek aşamayı göster. İlerleme, uygulamaya ait hız ve kalan süre yalnız anlamlı veri geldiğinde gösterilsin. Duraklat, iptal ve yeniden dene eylemlerine erişim kalmalı.

Başlangıç noktaları: `android/mobile/src/main/java/com/deniscerri/ytdl/ui/SpattubeTabBar.kt`, `android/mobile/src/main/java/com/deniscerri/ytdl/MainActivity.kt`, `android/mobile/src/main/res/layout/activity_main.xml`.

## 4. Android indirme hızı ve varsayılanlar · Öncelik 1

**İlk iş kaynakta aşamaları ayırmak.** Paylaşım → kuyruğa girme → çözümleme başlama/bitiş → ilk medya baytı → son bayt → FFmpeg işlemi → MediaStore’a yazma. Bu aşamalardaki yinelenen işi veya gecikmeyi kaynakta bul ve düzeltebildiğin yerleri düzelt. Kısa video, uzun video, doğrudan dosya ve soğuk/sıcak açılış karşılaştırmasını yalnız ileride kullanıcı tarafından doğrulanacak maddeler olarak yaz.

- **İlk bayta kadar bekleme.** Hızlı paylaşım yolunda ön bilgi sorgusu, çalışma ortamı hazırlığı, arka plan işinin başlaması ve yt-dlp çözümlemesini ayrı incele. Kullanıcının seçtiği kalite ve biçim dikkate alınarak, aynı bağlantıya tekrarlanan çözümleme varsa aynı sonucu yeniden kullan. Geçici medya bağlantılarının ömrünü ve oturum sınırlarını dikkate al. YouTube Shorts sayfa adresi doğrudan dosya HTTP yoluna girmez.
- **Paralellik.** Mevcut varsayılan bir eşzamanlı indirme ve dört eşzamanlı parça. Normal ayarda parça üst sınırı 25. Doğrudan HTTP yolu kendi üst sınırını dört işçiyle sınırlıyor ve bağlantı uygun olduğunda en az 16 MiB dosyalara paralel işlem uyguluyor. aria2c ayarı varsayılan kapalı. Kısa Shorts, uzun video ve doğrudan dosya yollarında yerleşik indirici ve aria2c’nin mevcut seçilme koşullarını kaynakta karşılaştır. Birden fazla indirme sınırını tek dosyanın parçalarıyla karıştırma. Ölçüm gerektiren motor veya paralellik değişikliklerini doğrulanmamış öneri olarak ayır.
- **Bitiş süresi.** Kullanıcının seçtiği biçime uyumlu ses/video akışlarını FFmpeg ile yeniden kodlamadan birleştirme, isteğe bağlı post işlemleri ve MediaStore’a yapılan ikinci kopyayı ayrı incele. Kısmi dosya yönetimi, düşük depolama, duraklat/sürdür ve iptal senaryoları korunmalı.
- **Kalite ve ek işlem.** Kullanıcının kayıtlı kalite seçimi korunmalı. “En iyi kalite” daha büyük veri miktarı veya ayrı ses/video akışları gerektirebilir. SponsorBlock, kapak, altyazı ve metadata gibi ayarların tetiklediği işleri, daha önce alınan kararlarla birlikte kaynakta incele. Gerekirse tercihleri değiştiren bir “Hızlı” profil ancak açıkça seçildiğinde devreye girsin.
- **Kabul ölçütü.** Kuyruk doğru aşamayı göstermeli. Aynı kalite için ilk bayt ve toplam bitiş süresinin ileride kullanıcı tarafından ayrı karşılaştırılacağını belirt. Bu görev hız ölçümü istemiyor.

Başlangıç noktaları: `android/mobile/src/main/java/com/deniscerri/ytdl/work/DownloadWorker.kt`, `android/mobile/src/main/java/com/deniscerri/ytdl/work/DirectMediaDownload.kt`, `android/mobile/src/main/java/com/deniscerri/ytdl/util/extractors/ytdlp/YTDLPUtil.kt`, `android/mobile/src/main/java/com/deniscerri/ytdl/util/FileUtil.kt`.

## 5. Windows için öneriler · Öncelik 2

Kullanıcı Windows seçenek penceresinin ve indirme akışının önceki sürüme göre hızlandığını bildirdi. Sıradaki en belirgin kazanım, yeni bağlantıda seçenek penceresinin yaptığı çözümlemeyi indirme başlatılırken tekrar etmemek.

1. Uzantı zaten biliyorsa başlığı ve küçük resmi pencerede hemen göster. Son tercih ilk açılışta görülebilir, gerçek çözünürlük listesi geldiğinde güncellenir.
2. Geçerli çözümleme sonucunu indirme işinde yeniden kullan. **Bir daha sorma, son ayarla hemen indir** yolunda ayrı kalite sorgusunu güvenle kaldırabiliyorsan kaldır. Kayıtlı çözünürlük yoksa seçim ekranına dön. İmzalı veya süresi dolmuş medya URL’lerini kalıcı olarak saklama.
3. MP4 ve WebM için kaynak kodekler uyduğunda FFmpeg yeniden kodlaması yerine akış birleştirmesini seç. Biçim uyumsuzken mevcut çıktı davranışını koru. Pencere açılışı, ilk bayt ve son işlem sürelerini ileride ayrı doğrulanacak maddeler olarak yaz.

Başlangıç noktaları: `windows/src/Spattube.App/DownloadOptions.axaml.cs`, `windows/src/Spattube.Core/YtDlpClient.cs`.

## 6. Uzantı kurulumu · Kaynakta hazır, v1 paketinde yok

- **Bildirilen sorun:** Windows’ta **Uzantıyı kur** düğmesi Chrome’u açıyordu fakat uzantılar sayfası gelmiyordu. Chromium, başlatma argümanı olarak verilen bazı dahili sayfaları süzüyor.
- **Hazır düzeltme:** Windows tarafındaki ExtensionInstaller.cs, Chrome/Edge/Brave için yerel bir kurulum rehberi açıyor. Rehberde tarayıcıya uygun uzantılar adresi ve Spattube klasörü ayrı kopyalanabiliyor. Panoya doğrudan yazma reddedilirse metin seçilerek elle kopyalanabiliyor. Firefox mevcut Eklentiler/XPI akışını kullanıyor. Kurucu görev metinleri, Windows yardım metni ve README de hazır.
- **Doğrulama ve durum:** Kopyalama düğmeleri ve elle kopyalama yolu sentetik olarak kontrol edildi. Düzeltme mevcut v1 dağıtım paketinde bulunmuyor. Windows paketleme kaynakları bu düzeltmeyi içermeli. Gerçek tarayıcı kurulumu kullanıcı tarafından yapılacak son doğrulamalardan biri.
- **IDM benzeri kurulum:** Mağazadan dağıtım, mağaza onayı verilirse geliştirici modu ve klasör seçimi adımlarını kaldırabilir. Chrome’un mevcut YouTube davranışına ilişkin mağaza kuralı nedeniyle bu yol açık bir inceleme konusu. Şimdiki kaynak, kullanıcının tarayıcı onayını ve yükleme adımını koruyor.

İlgili kaynaklar: `windows/src/Spattube.Core/ExtensionInstaller.cs`, `windows/installer/Spattube.iss`, `CHANGELOG.md`.

## 7. İstenen teslim dosyaları

1. **Güncellenmiş kaynak ZIP’i.** Düzeltilmiş Android, Windows ve uzantı kaynakları ile mevcut GitHub Actions ve paketleme tariflerini tamamıyla ver. Kaynak manifesti varsa değiştirilen dosyaların SHA-256 kayıtlarını yeni içerikle eşleştir ve mevcut kaynak commit’i bilgisini koru. Derlenmiş paketler, önbellekler, özel anahtarlar ve yerel ayarlar arşive girmez.
2. **Deploy betiği.** Windows CMD uyumlu deploy.cmd dosyasını çalıştırılabilir hâlde ver ve ZIP’e de koy. Gerekiyorsa packaging/deploy.ps1 ve kaynak manifestini onunla eşleştir. Repo adresi ve sürüm etiketi kullanıcının parametresi olarak kalsın. Mevcut çalışma, kuru deneme, çakışma ve kimlik bilgisi kontrolleri ile GitHub Actions’ı etiketle başlatan akışı koru. Betiği çalıştırma.
3. **Changelog.** Gerçek kaynak değişikliklerini kapsayan CHANGELOG.md güncellemesini arşive ekle. Aynı changelog bölümünü sohbet çıktısında da ver. Added, Improved, Fixed, Performance, Removed ve Build & Distribution başlıklarından ilgili olanları kullan. Bekleyen önerileri uygulanmış değişiklikler olarak yazma.
4. **Kısa teslim özeti.** Hangi dosyaları değiştirdiğini, kaynakta hangi sorunu düzelttiğini, açık kalan konuları ve daha sonra kullanıcının doğrulayacağı maddeleri belirt. Web ortamı ZIP oluşturamıyorsa bunu açıkça yaz. Bu durumda değişen dosyaların tamamını veya doğrudan uygulanabilir tek bir birleşik diff’i, değişen deploy betiklerini ve changelog’u ver.

Önce kaynakta mevcut çözümleri ve tekrarları tespit et. Ardından değişiklikleri uygula ve teslim et. Ayrı bir GitHub erişimi, video eki veya cihaz ölçümü bekleme.
