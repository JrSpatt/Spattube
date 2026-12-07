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


## v2.2 sonrası — YouTube indirme düğmesinin konumu

- Bekliyor. Bazı YouTube videolarında Spattube ile indir düğmesi oynatıcının sağ üstünde kalıyor. Paylaşılan iki örnekte kare albüm kapağı ve sağda Mix listesi veya öneriler görülüyor.
- Beklenen davranış: Düğme oynatıcı alanının dışında erişilebilir kalmalı. Mix içinde sonraki videoya geçişte, panel açılıp kapanınca ve pencere boyutu değişince görüntü veya oynatma kontrolleriyle çakışmadığı doğrulanmalı.


## v2.2 sonrası kullanıcı geri bildirimi — 7 Aralık 2026

### Windows oynatma listeleri — yüksek öncelik

- Durum alanı hem küçük pencerede hem tam ekranda iç içe geçiyor. Her liste açılır/kapanır grup olarak gösterilsin. Kapalı başlıkta liste adı ve tamamlanan/toplam sayısı, açıldığında her video için ayrı satırda sıra, başlık, kalite, ilerleme, hız ve kalan süre görünsün. Uzun ad, hata mesajı ve eşzamanlı indirmeler diğer satırları veya düğmeleri örtmemeli.
- Liste düzeyinde tümünü durdurma ve tümünü iptal etme denetimleri eklensin. Sıradaki öğeler de bu işlemlere uysun, tamamlanan dosyalar korunsun.
- Tekil indirmeler için altta açılır “Tamamlandı” ve “İndirilemedi” bölümleri olsun. İptal edilen ve başarısız tekil işler ikinci bölümde yer alsın. Liste öğeleri bu bölümlerde tekrar görünmesin.
- Biten oynatma listesi kendi açılır grubu olarak kalsın. Yeni eklenen veya en son biten liste en üstte görünsün. Sıralama eklenme ve bitiş zamanına göre güncellensin.

### Android

- Ana ekrandaki ipucu ile “Video adını yaz veya…” diye başlayan açıklama satırı kaldırılsın. Sol üstte önce Spattube logosu, ardından marka adı yer alsın. Adın “tube” kısmı kırmızı olsun. Ayarlar düğmesi dişli simgesi kullansın.
- Kullanıcı, indirilen videonun bildiriminde YTDLnis logosunu bildiriyor. İndirme ve tamamlanma bildirimlerinin simgeleri kontrol edilsin ve Spattube kimliği kullanılsın.
- Önceki sürümde de görülen indirme hatası bazen yeniden denemede kayboluyor. Örnek bildirim “Dosya indirilemedi: Sapphire kimdir? #sapphire #pc #pcbuild”. Ekran görüntüsü hatanın aşamasını göstermiyor. İlk deneme ve başarılı tekrarın günlükleri karşılaştırılarak aktarım, son işlem ve dosyayı hedefe kaydetme aşamaları ayırt edilsin.
- Hata bildirimindeki “İndirmeyi ayarla” ve “Günlükler” düğmeleri kullanıcıda çalışmıyor. İlki ilgili indirme seçeneklerini, ikincisi aynı işin hata kaydını açmalı. Kayıt yoksa kullanıcıya açıklama gösterilmeli.

### Tarayıcı uzantısı

- YouTube’daki düğmenin görünen metni yalnızca “İndir” olsun. Daha önce kaydedilen, düğmenin oynatıcı üzerinde kalması sorunu da açık.


### Windows oynatma listesini duraklatma ve sürdürme — onaylandı, uygulama bekliyor

- Liste başlığında tek düğme durumuna göre **Tümünü duraklat** veya **Devam et** gösterir. **Tümünü iptal et** ayrı kalır.
- Duraklatıldığında sıradaki videolar başlamaz. Aktif aktarımların kısmi dosyaları, seçilen biçimi ve hedef yolu korunur. Başlamış ses/video birleştirme işlemi tamamlanabilir.
- Devam edildiğinde tamamlanan öğeler atlanır. Kaynak destekliyorsa yarım video kaldığı yerden sürer. Desteklemiyorsa yalnızca ilgili video baştan indirilir.
- Hem yerleşik yt-dlp indiricisiyle hem aria2c ile paralel aktarımlarda duraklatma, sürdürme ve ayrı iptal davranışı doğrulanacak.

## v2.3 faz planı

Durum: Altı fazın kaynak ve belge çalışmaları tamamlandı. Kaynak ZIP teslimi onaylandı. Derleme ve yayın kullanıcıya ait. v2.2 sonrası geri bildirim maddelerinin ayrıntıları yukarıda korunuyor.

| Faz | Kapsam | Tamamlanma ölçütü |
| --- | --- | --- |
| 1 | Windows oynatma listesi ve geçmiş düzeni (yüksek öncelik) | Dar ve geniş pencerede okunabilir açılır liste, ayrı video satırları, zaman sırası. Tekil işler Tamamlandı ve İndirilemedi altında gruplanır. Liste öğeleri burada tekrarlanmaz. |
| 2 | Windows toplu duraklatma, devam ve iptal | Duraklatılan listeden yeni iş başlamaz. Kısmi dosyalar korunur, tamamlananlar atlanır. Devam desteklenmiyorsa yalnız ilgili video baştan iner. Birleştirme bitebilir. yt-dlp ve aria2c yolları ayrı kontrol edilir. |
| 3 | Android indirme hatası ve bildirim işlemleri | Hatanın oluştuğu aşama ayırt edilir. Kanıtlanan neden düzeltilir. İndirmeyi ayarla ve Günlükler doğru işe bağlanır. Cihazda tekrar üretilemeyen hata açık kaydedilir. |
| 4 | Android ana ekranı ve bildirim simgeleri | İpucu ve açıklama satırı kaldırılır. Başlıkta logo ve kırmızı tube, ayarlarda dişli, bildirimlerde Spattube simgesi kullanılır. |
| 5 | Tarayıcı uzantısında İndir düğmesi | Etiket yalnızca İndir olur. Oynatıcının dışında kalması, Mix geçişleri ve pencere boyutu değişimleri kontrol edilir. |
| 6 | v2.3 kaynak ve teslim belgeleri | Faz kayıtlarından toplu changelog, dosya listesi, yapılanlar ve bekleyenler hazırlanır. Türkçe ve İngilizce README, sürüm bilgileri ve deploy betiği denetlenir. ZIP teslimi ayrıca onay bekler. |

### Faz onayı ve değişiklik kaydı

- Her faz yalnız kullanıcının açık başlatma onayıyla başlar. Faz bittiğinde değişen dosyalar, yapılanlar, kontrol sonuçları ve açık kalan işler aşağıya faz numarasıyla eklenir.
- Her ara faz sonunda “Faz X tamamlandı. Sıradaki faz için onay bekleniyor.” denir ve çalışma durur. Son fazda teslim onayı beklenir.
- Kaynak ZIP’i yalnız ayrıca açık teslim izni geldiğinde hazırlanır ve paylaşılır. Yerel derleme yapılmaz. Actions derlemesini kullanıcı başlatır. Faz veya teslim onayı push, tag ya da deploy izni değildir.
- Instagram desteği bir öneri olarak görüşüldü. v2.3 için onaylanan işlere dahil edilmedi.

### Gerçekleşen faz değişiklikleri

### Faz 1 — Windows oynatma listesi ve geçmiş

- Liste başlığındaki çok satırlı canlı durum ve ikinci ilerleme çubuğu kaldırıldı. Başlık liste adını ve tamamlanan/toplam sayısını gösterir. Açılan içerikte her öğe numarası, başlığı, kalitesi ve kendi ilerleme bilgisiyle görünür.
- Tekil biten, hatalı ve iptal edilen işler ayrı açılır geçmiş bölümlerine taşınır. Başarısız tekil iş tekrar denenirse aktif listeye döner. Liste öğeleri kendi gruplarında kalır. Yeni liste ilk öğesi eklenince, biten liste son öğesi sonuçlanınca üste alınır.
- Değişen kaynaklar: windows/src/Spattube.App içinde MainWindow.axaml, MainWindow.axaml.cs ve PlaylistOptions.axaml.cs. windows/src/Spattube.Core içinde DownloadGroup.cs, DownloadItem.cs ve DownloadManager.cs.
- Kontrol: AXAML XML olarak ayrıştırıldı. Üç listenin adları ve bağlantıları, eski durum alanının kaldırılması ve öğe durumu geçişleri kaynakta kontrol edildi. Derleme yapılmadı. Dar ve tam ekranda gerçek yerleşim, paralel indirme ve yeniden deneme davranışı Windows üzerinde doğrulanmayı bekliyor.

### Faz 2 — Windows liste denetimleri

- Liste başlığına Tümünü duraklat / Devam et ve ayrı Tümünü iptal et eklendi. Bekleyen öğeler duraklatıldığında başlamaz. Çalışan aktarım boşalttığı eşzamanlı indirme hakkını başka işlere bırakır. Devam ederken aynı işin önceki girişimi bitmeden ikinci işlem başlatılmaz.
- Kısmi dosyalar aynı kuyruk oturumunda öğeye özel geçici klasörde kalır. Yerleşik yt-dlp ve aria2c için devam seçenekleri açıkça verilir. Tamamlanan videolar tekrar sıraya alınmaz. Bildirilen birleştirme ve dönüştürme evrelerinde duraklatma son işlemi kesmez. Toplu iptal etkin ve sıradaki işleri sonlandırır.
- Değişen kaynaklar: windows/src/Spattube.Core içinde DownloadItem.cs, DownloadGroup.cs, DownloadManager.cs, YtDlpClient.cs ve windows/src/Spattube.App/MainWindow.axaml.
- Kontrol: AXAML ayrıştırıldı, dört arayüz bağlantısı kaynak üyeleriyle eşleştirildi. Sıra kapısı, iptal belirteçleri, iş klasörünün ömrü ve iki motorun devam seçenekleri kaynakta kontrol edildi. Yerel derleme veya gerçek indirme yapılmadı.
- Windows üzerinde doğrulama bekleyenler: İki paralel aktarım ve sırada bir video ile hızlı duraklat/devam, duraklatılmışken iptal, birleştirme sırasında duraklatma ve Range desteklemeyen kaynakta yeniden başlama. Aynı senaryolar aria2c açık ve kapalı denenmeli. Uygulama kapatılıp açıldığında kuyruk geri yükleme bu fazın kapsamında değil.

### Faz 3 — Android indirme hatası ve bildirim eylemleri

- Günlükler düğmesi önce yalnız Kuyruk ekranını açıyordu. Artık bildirime ait aşama/hata özeti ve varsa ilgili denemenin günlüğü açılır. Ayrıntılı günlük kapalıyken açıklama gösterilir. Bildirim içeriği kilit ekranında özel olarak işaretlendi.
- İndirmeyi ayarla düğmesi hata durumundaki öğenin kimliğiyle seçenek kartını açar. Onay üzerine aynı öğe güncellenir ve yeniden sıraya alınır. Eski bildirimde iş silinmişse veya tekrar sıraya alınmışsa yeni bir indirme oluşturulmaz.
- Aktarım, işleme, kaydetme ve sonlandırma ayrıştırıldı. Hata durumunda etkin aşama kaydedilir. Ayrıntılı günlük açıkken son motor çıktısı korunur. Doğrudan yazılmış dosya doğrulandığında boş önbelleği yeniden yayımlama ve başarı bildirimini gösterme hatasını indirme hatası olarak bildirme yolları düzeltildi.
- Kaynak dosyaları: android/mobile/src/main altında java/com/deniscerri/ytdl/util/NotificationUtil.kt, work/DownloadWorker.kt, database/dao/DownloadDao.kt, database/viewmodel/DownloadViewModel.kt, ui/spattube/SpattubeActivity.kt, ui/spattube/FailureAction.kt (yeni), res/values/spattube.xml ve res/values-tr/spattube.xml.
- Kontrol: Bildirim alanları ile alıcıları ve TR/EN kaynakları karşılaştırıldı. Bellek içi SQLite kontrolünde hata durumundaki doğru kimlik seçildi; aktif, yeniden sıraya alınmış ve bulunmayan işler seçilmedi. Yerel derleme veya cihaz testi yapılmadı.
- Açık: Bildirilen Sapphire videosunda ilk hatanın gerçek nedeni kanıtlanmadı. Cihazda ilk hata ve başarılı tekrar karşılaştırılmalı. Uygulama kapalı/açıkken iki bildirim düğmesi, günlük kapalı/açık, çıktı dosyası ve geçmiş kaydı doğrulanmalı.

### Faz 4 — Android ana ekranı ve bildirim simgeleri

- Ana ekranın üst açıklaması ve paylaşım ipucu kaldırıldı. Arama alanının kendi yer tutucusu, pano önerisi ve indirme eylemleri korundu.
- Başlıkta uygulamanın mevcut logosu ve kırmızı “tube” kullanıldı. Ayarlar düğmesindeki sürgüler dişli simgesiyle değiştirildi; erişilebilir adı ve eylemi korundu.
- Bildirimlerin küçük simgesine Spattube logosundan türetilmiş, Android’in renklendirebildiği şeffaf vektör eklendi. İndirme tamamlanma bildirimi ve özeti büyük simgede uygulamanın renkli logosunu kullanıyor.
- Dosyalar: android/mobile/src/main altında java/com/deniscerri/ytdl/ui/spattube/HomeScreen.kt, ui/spattube/SpattubeIcons.kt, util/NotificationUtil.kt, services/BgUtilsPoTokenGeneratorService.kt, work/DownloadWorker.kt (tamamlanma bildirimi çağrısı) ve res/drawable/spattube_notification.xml (yeni). Kotlin yolları aynı paket altındadır.
- Kontrol: Logo ve bildirim vektörleri XML olarak ayrıştırıldı. Ana ekran metinleri, ayar eylemi, tamamlanma bildirimi ve küçük simge çağrıları kaynakta doğrulandı. Cihazda açık/koyu temada başlık ve dişli ile durum çubuğu ve tamamlanma bildiriminin görünümü doğrulanmayı bekliyor. Yerel derleme ve ZIP teslimi yapılmadı.


### Faz 5 — Tarayıcı uzantısının İndir düğmesi

- Düğme metni İndir olarak sabitlendi. Windows ayarındaki karşılık gelen etiket güncellendi.
- Normal ve Mix videolarında düğme oynatıcının ölçülerini belirleyen kapsayıcıdan çıkarıldı. Video bilgi alanının hemen önünde veya arkasında yer alır. Çakışma olursa gizlenir. Shorts görünümünde oynatıcı küçültülmez. Güvenli boşluk yoksa düğme gizlenir; uzantı menüsü kullanılabilir.
- Dosyalar: extension/content.js, extension/content.css, windows/src/Spattube.App/MainWindow.axaml, packaging/check-extension-placement.cjs (yeni test).
- Benzetilmiş yerleşimde Mix geçişi, yeniden boyutlandırma, çakışmada gizleme, tam ekran, videoda kapatma ve dar/geniş Shorts denendi. Mevcut uzantı yönlendirme testi de geçti. Chrome ve Edge üzerinde gerçek YouTube yerleşimi doğrulanmayı bekliyor. Yerel derleme veya ZIP teslimi yapılmadı.

### Faz 6 — Belgeler ve teslim hazırlığı

- README iki dilde güncellendi. v2.3 toplu changelog, dosya listesi ve kalan kontroller yazıldı. Android varsayılan sürümü 2.3 / 20300, uzantı sürümü 2.3 ve deploy.cmd varsayılan etiketi v2.3 olarak ayarlandı.
- Yayın betiği çalıştırılmadı. ZIP ve içindeki manifest yalnız açık teslim onayından sonra üretilecek. Eski v2.2 manifestinin silme listesi yeni sürüme taşınmayacak.


## v2.4 faz planı

- **Faz 1:** Android kritik hata düzeltmeleri, bildirim simgesi/kanalları, başlık rengi, yalnızca ARM64, paylaşımda şeffaf seçenek penceresi.
- **Faz 2:** Windows hata düzeltmeleri (`DownloadOptions`, `AppSettings`, `YtDlpClient`, `ToolManager`, `App.ExitApp`, açık tema yardım penceresi).
- **Faz 3:** Windows kalıcı kuyruk ve uygulama yeniden açıldığında yarım indirmelerin geri yüklenmesi.
- **Faz 4:** Tarayıcı uzantısı yerleşim düzeltmesi (`content.js`, `content.css`, `background.js`) ve güncel yerleşim testleri.
- **Faz 5:** GitHub Release notu ayıklama (`.github/workflows/release.yml`), ölü `android/app/` temizliği ve `ROADMAP.md`/`CONTEXT.md` güncellemesi.
- **Faz 6:** v2.4 sürüm, belgeler ve teslim hazırlığı (ayrı teslim onayıyla ZIP).

### v2.4 · Faz 1 — Android hata düzeltmeleri, ARM64 ve paylaşım penceresi

- **Yapılanlar:**
  - `DownloadWorker.kt`: `concurrentDownloads` negatif değer koruması (`coerceAtLeast(0)`), `activeLaunchIds` ve başlatma öncesi `dao.updateMultiple(launched)` ile `collectLatest` çift indirme / durum ezilmesi yarış koşulu giderildi, `.description`/`.txt` ve noktalı uzantı filtreleri düzeltildi, bildirim özetinde son `ERROR:` satırı önceliklendirildi.
  - `RuntimeManager.kt`: `redirectErrorStream = true` iken boş `err` yerine `err.ifBlank { out }` fırlatılarak gerçek `yt-dlp` hata metninin korunması sağlandı.
  - `NotificationUtil.kt`: Hata bildirimindeki vektör `baseline_error_24` için `errorIcon` (`getDrawable()?.toBitmap()`) eklendi; tamamlanma ve hata özet bildirimleri kendi kanallarına taşındı.
  - `HomeScreen.kt`: Başlıktaki `"Spat"` metnine `color = colors.onBackground` verilerek koyu temada görünürlüğü düzeltildi.
  - `QueueScreen.kt`: `stages` haritasında biten işlerin temizlenmesi ve `SharedPreferences` okumasının `remember` içine alınması sağlandı.
  - `ShareActivity.kt`, `App.kt`, `SettingsScreen.kt`: `quick_download` varsayılanı `false` yapıldı (mevcut kurulumlar için tek seferlik `spattube_defaults = 2` geçişiyle); `ShareActivity` tam uygulamaya geçmeden mevcut uygulamanın üzerinde şeffaf arka planlı `DownloadOptionsDialog` açıp seçilen kalite/biçimle kuyruğa alarak kapanır.
  - `android/mobile/build.gradle`: 32-bit `armeabi-v7a` kaldırıldı, yalnız `arm64-v8a` bırakıldı.
- **Değişen dosyalar:** `android/mobile/build.gradle`, `App.kt`, `core/RuntimeManager.kt`, `work/DownloadWorker.kt`, `util/NotificationUtil.kt`, `ui/spattube/HomeScreen.kt`, `ui/spattube/QueueScreen.kt`, `ui/spattube/SettingsScreen.kt`, `receiver/ShareActivity.kt`.
- **Kontrol:** Tüm değiştirilen Kotlin ve Gradle dosyalarında sözdizimi/parantez dengesi, ABI filtresi ve simge/tercih başvuruları kaynak üzerinde doğrulandı. Yerel derleme yapılmadı.
- **Cihazda doğrulama bekleyenler:** Gerçek cihazda paylaşımdan şeffaf seçenek penceresinin açılması ve kaynak uygulamada kalma, koyu/açık temada Spattube başlığı, hata bildiriminde gerçek `yt-dlp` satırı ve büyük hata simgesi, ARM64-only APK boyut ve kurulum kontrolü.


### v2.4 · Faz 2 — Windows hata düzeltmeleri

- **Yapılanlar:**
  - `AppSettings.cs` ve `DownloadOptions.axaml.cs`: `Save()` çağrıları `try/catch` ile sarıldı, `finally` içindeki geçici dosya silme kilitleme hatalarına karşı korundu.
  - `YtDlpClient.cs`: `DownloadFileAsync` içinde yalnızca son satır yerine son 12 `stderr` satırı tutularak `aria2`, `403`, `410`, `expired` ve `ERROR:` satırlarının otomatik yeniden deneme mekanizmasını kaçırması önlendi.
  - `ToolManager.cs`: `WorksAsync` içinde `StandardError` akışı okundu; `DownloadAsync` ve `InstallZipAsync` içindeki `finally` silmeleri `try/catch` ile korundu.
  - `App.axaml.cs`: `ExitApp()` içinde kapatma beklemesine 5 saniyelik üst sınır eklendi.
  - `MainWindow.axaml.cs`, `DownloadOptions.axaml`, `PlaylistOptions.axaml`: Sabit koyu `#23252B` kart arka planları dinamik tema fırçalarına (`SystemControlBackgroundAltHighBrush`) geçirildi.
  - `DownloadItem.cs`: Tamamlanan dosyayı açarken oluşan hata mesajının `StatusText` içinde görünmesi sağlandı.
- **Değişen dosyalar:** `windows/src/Spattube.Core/` içinde `AppSettings.cs`, `YtDlpClient.cs`, `ToolManager.cs`, `DownloadItem.cs`; `windows/src/Spattube.App/` içinde `App.axaml.cs`, `DownloadOptions.axaml`, `DownloadOptions.axaml.cs`, `PlaylistOptions.axaml`, `MainWindow.axaml.cs`.
- **Kontrol:** Değişen 3 AXAML dosyası XML olarak ayrıştırıldı, 7 C# dosyasında parantez dengesi ve kaynak eşleşmeleri doğrulandı. Yerel derleme yapılmadı.
- **Windows'ta doğrulama bekleyenler:** Açık ve koyu Windows temasında seçenek/yardım panelleri, `X` ile kapatmada aktif indirme varken 5 saniye içinde temiz çıkış, `aria2` veya süresi dolmuş çözümleme hatasında otomatik kurtarma.


### v2.4 · Faz 3 — Windows kalıcı kuyruk ve yarım indirmeleri geri yükleme

- **Yapılanlar:**
  - `DownloadItem.cs` ve `YtDlpClient.cs`: Her indirme öğesine kalıcı `Id` eklendi; `DownloadWorkspace` bu kimliği kullanarak `.spattube-<id>` geçici klasörünü oturumlar arasında eşleştirir. Uygulama kapanışında (`PreserveOnDispose = true`) kısmi `.part`/`.aria2` dosyaları silinmez; normal tamamlanma ve kullanıcı iptalinde temizlenir.
  - `DownloadGroup.cs`: Liste başlığı (`Title`), duraklatma/iptal değişim olayı (`Changed`) ve geri yükleme için `SetPausedForRestore()` eklendi.
  - `DownloadManager.cs`: Aktif, bekleyen, duraklatılmış ve hatalı tekil/liste işleri `%LOCALAPPDATA%\Spattube\queue.json` dosyasına atomik olarak kaydedilir (`SaveQueueCore`). Kapanışta (`StopAsync`) iptal edilmeden önce mevcut kuyruk durumu saklanır. Başlangıçta (`Restore`) kaydedilen kuyruk, liste grupları, duraklatma durumu ve aynı geçici klasör kimlikleriyle geri yüklenir; `yt-dlp --continue` ve `aria2c --continue=true` yarım dosyalardan kaldığı yerden devam eder.
  - `App.axaml.cs`: Başlangıçta `Manager.Restore()` çağrısı eklendi.
- **Değişen dosyalar:** `windows/src/Spattube.Core/` içinde `DownloadManager.cs`, `DownloadItem.cs`, `DownloadGroup.cs`, `YtDlpClient.cs`; `windows/src/Spattube.App/App.axaml.cs`.
- **Kontrol:** Değişen 5 C# dosyasında parantez dengesi, yeni üye bağlantıları ve kapanış/geri yükleme akışları kaynakta doğrulandı. Yerel derleme yapılmadı.
- **Windows'ta doğrulama bekleyenler:** Aktif tekil ve oynatma listesi indirmesi varken `X` ile kapatıp tekrar açma, yarım dosyadan devam etme (`aria2c` açık ve kapalı), duraklatılmış listenin açılışta duraklatılmış kalması, hatalı öğenin açılışta **Tekrar dene** ile görünmesi.


### v2.4 · Faz 4 — Tarayıcı uzantısı yerleşim ve kararlılık düzeltmeleri

- **Yapılanlar:** `extension/content.js` içinde üst konumlarda `#masthead-container` üst çubuk boşluğu hesaplandı; `window.focus` ve `visibilitychange` yalnızca video sayfasındayken `NativeHost` sorgular; `scroll` dinleyicisi yalnızca Shorts’ta çalışır. `extension/content.css` içine `position: relative; z-index: 10` eklendi. `extension/background.js` içinde `onInstalled` mükerrer bağlam menüsü hatası `removeAll` ile giderildi.
- **Kontrol:** `node --check` tüm uzantı betiklerinde, `check-extension.cjs` ve `check-extension-placement.cjs` testleri geçti.

### v2.4 · Faz 5 — GitHub Release notları ve belge senkronizasyonu

- **Yapılanlar:** `.github/workflows/release.yml` içine `CHANGELOG.md` dosyasından yalnızca `## $RELEASE_TAG` bölümünü `release-notes.md` dosyasına ayıklayan adım eklendi ve `body_path: release-notes.md` yapıldı. `ROADMAP.md` v2.4 durumuna güncellendi. `deploy.ps1` sözleşmesi yalnızca `android/mobile/src/main/(java|res)/` altındaki silmelere izin verdiği için kullanılmayan `android/app/` klasörü güvenli deploy uyumluluğu adına korundu.

### v2.4 · Faz 6 — v2.4 sürüm ve teslim hazırlığı

- **Yapılanlar:** Sürümler `2.4` / `20400` / `v2.4` olarak güncellendi. `CHANGELOG.md`, `README.md`, `DOSYA-DEGISIKLIKLERI-v2.4.md`, `V2.4-TESLIM.md` ve güncel SHA-256 `source-manifest.json` hazırlandı.
