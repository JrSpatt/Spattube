# Spattube · Yerel Codex için proje devri

**Durum tarihi:** 30 Kasım 2026  
**Yeni ana proje klasörü:** `C:\Users\Spatt\Documents\ChatGPT\Yazılım\Spattube`  
**Depo:** `https://github.com/JrSpatt/Spattube.git` · özel · ana dal `main`

**Yayın kuralı:** Android güncellemesi tamamlanacak **ve** kullanıcı ayrıca açık deploy onayı verecek. İki koşul da gerekli. O zamana kadar deploy betiğini veya betiğin kullandığı yayın arşivini güncelleme, betiği çalıştırma, GitHub’a push yapma, etiket veya release oluşturma. Normal bir `main` push’u bile yayın akışını tetikler. Eski sohbetlerdeki “başla”, ağ izni veya önceki push için verilen onay yeni bir yayın izni değildir.

## 1. Devralırken önce bilinmesi gerekenler

| Durum | Ne anlama geliyor? |
|---|---|
| Yerelde uygulandı | Windows ve tarayıcı uzantısının en yeni önizleme kaynakları yeni ana klasörde bulunuyor. Değişiklikler yalnızca Git geçmişinden okunamaz. |
| Yerelde doğrulandı | Bazı bileşenler derlendi, bağlantı ve kuyruk mantığı ile uzantı davranışı çevrimdışı sınandı. Aşağıdaki test tablosu kapsamı gösterir. |
| Kullanıcı doğruladı | Kullanıcı Windows ve Android temel derlemelerinin kendi PC’sinde geçtiğini ve uzantının çalıştığını söyledi. Uzantı hakkındaki olumlu geri bildirim son dış konumlandırma değişikliğinden önceydi. |
| Planlandı | Android’in yeni kullanıcı deneyimi geliştirme sırasını bekliyor. YTDLnis’ten esinlenen akış konuşuldu. Ekli P0/P1/P2 belgesi ayrıntılı yol haritasıdır. P2 seçeneklerinin tümü için uygulama kararı verilmiş sayılmaz. |
| Doğrulanmadı | Güncel önizleme ile gerçek video veya liste indirme, son SDK düzeltmesinden sonra başarılı GitHub Actions çalışması, üç dosyalı release ve gerçek cihazda sürüm üstüne güncelleme teyit edilmedi. |

Yeni klasörde salt okunur kontrolde `main` dalının HEAD’i **`e90f3b2`** çıktı. Çalışma ağacında değiştirilmiş ve henüz izlenmeyen dosyalar var. Bunlara `AGENTS.md`, Android planı, `deploy.bat`, Windows’un `DownloadOptions`, `PlaylistOptions` ve `DownloadGroup` dosyaları dahil. Özellikle önizlemeyi kaybettirecek `reset --hard`, `clean` veya eski ZIP’i ağacın üstüne açma işlemi yapma. Android planı, workflow, oynatma listesi paneli, uzantı içerik betiği ve deploy betiğinin yeni klasördeki kopyaları eski çalışma alanıyla dosya özeti üzerinden eşleşti. Bu tespit tüm GitHub deposunun güncelliğini göstermez.

## 2. Amaç, mimari ve dosya haritası

Spattube, paylaşılan veya yapıştırılan video bağlantısını inceleyip kullanıcının seçtiği kalite ve biçimde video ya da ses indiren bir projedir. Android bağımsız çalışır. Masaüstünde tarayıcı uzantısı bağlantıyı Windows uygulamasına iletir. Video seçenekleri MP4, MKV ve WebM; ses seçenekleri MP3, M4A ve Opus.

| Bileşen | Teknoloji ve giriş noktaları | Sorumluluk |
|---|---|---|
| Windows arayüzü | .NET 8, C#, Avalonia 11, AXAML. `windows/src/Spattube.App/` | Ana pencere, ayarlar, sistem tepsisi, indirme kuyruğu, uygulama içi seçenek paneli, uzantıdan gelen bağlantı için mini pencere. |
| Windows çekirdeği | `windows/src/Spattube.Core/` | `YtDlpClient` gerçek biçim ve liste bilgilerini okur. `DownloadManager` eşzamanlı işleri sınırlar. `DownloadItem` ve `DownloadGroup` ilerlemeyi taşır. `ToolManager`, `AppSettings`, `Ipc` ve uzantı kurucusu araç, tercih ve bağlantı işlerini üstlenir. |
| Tarayıcı köprüsü | `windows/src/Spattube.NativeHost/Program.cs` | Native Messaging üzerinden uzunluk önekli JSON alır. Açık masaüstü uygulamasına named pipe ile iletir veya uygulamayı URL ile başlatır. Düğme konumu sorgusuna kayıtlı ayarı döndürür. |
| Uzantı | Manifest V3, JavaScript, CSS. `extension/manifest.json`, `background.js`, `content.js`, `content.css` | Chrome, Edge ve Brave. YouTube izleme sayfası/Shorts düğmesi, araç çubuğu ve sağ tık menüsü. İndirme Windows’ta yapılır. Sabit uzantı kimliği `oggngalfghgneejcannaiclbcmlcjach`, host adı `com.spattube.host`. |
| Android | Kotlin, Gradle Kotlin DSL, JDK 17, Android SDK 35. `android/app/src/main/java/com/spatt/spattube/` | `MainActivity` motor ekranı, `ShareActivity` paylaşım seçenekleri, `Engine` yt-dlp, `DownloadService` kuyruk ve bildirim, `Storage` MediaStore, `YtApp` ve WorkManager güncellemeleri. Paket `com.spatt.spattube`. |
| Derleme ve dağıtım | `windows/build.ps1`, `android/app/build.gradle.kts`, `.github/workflows/release.yml`, `deploy.bat` | Windows x64 yayımlama, APK imzası, uzantı ZIP’i ve üç dosyalı GitHub release. |

Windows ilk kullanımda yt-dlp, FFmpeg, ffprobe, Deno ve uygun olduğunda aria2c kullanır. Araçlar `%LOCALAPPDATA%\Spattube\tools`, ayarlar `%LOCALAPPDATA%\Spattube\settings.json`, kurulu uzantı `%LOCALAPPDATA%\Spattube\extension` altındadır. Varsayılan çıktı `%USERPROFILE%\Downloads\Spattube`. Eski `YtIndirici` ayarlarının okunması desteklenir. Uygulama tek örnek ve tepsi davranışına sahiptir. Deneme başına geçici klasör kullanır, aynı dosya adı bulunduğunda numaralandırır, son dosya yolunu motorun işlem sonrası çıktısından alır.

## 3. Başlangıçtan bugüne kararlar ve düzeltmeler

1. **İlk taslak ve v0.2.0.** Projede `android/`, `windows/`, `extension/` hazırdı. Özel GitHub deposu başlangıçta boştu. Kullanıcı önce Git, ardından Windows derlemesi, Android debug derlemesi, workflow ve en son yayın adımını istedi. İlk kapsam yalnızca derleme/workflow sorunlarıydı. Sonraki arayüz ve liste çalışmaları ayrıca onaylandı.
2. **İlk yerel Git anlık görüntüsü.** `main`, GitHub `origin` ve dışlamalar kontrol edildi. `e90f3b2` ilk commit, mesajı `Spattube v0.2.0: workflow ve derleme düzeltmeleri`; 54 dosya. O noktada çalışma ağacı temizdi, push ve etiket yapılmadı. Bu sayı ve temizlik güncel önizlemeye ait değildir.
3. **Temel motor düzeltmeleri.** Proje değişiklik kaydına göre Windows’ta `DownloadItem` bildiriminin CS0121 derleme hatası giderildi. İlerleme, hız ve kalan süre iki işlem çıktı kanalından okunuyor. Gerçek medya biçimlerinden kalite çıkarılıyor, yalnız ses bulunan içerikte video seçimi kapanıyor. Kullanıcının seçtiği kapsayıcı tek ve birleşik akışlara uygulanıyor. Android’de sıradaki veya çalışan işi bildirimden iptal etme ve yarım kalan MediaStore/geçici dosya temizliği ele alındı. Motor güncelleme hataları gösteriliyor. Windows’ta başarısız güncelleme son başarılı tarihi ilerletmiyor. Android arka plan güncellemesi geçici hatalarda tekrar deneyebiliyor.
4. **İlk workflow.** `v*` etiketi ve elle girilen mevcut etiketle çalışıyordu. Üç paketleme işi, ardından release işi vardı. Eksik imza bilgisiyle debug imzasına düşmek ilk gereksinimdi. Bu sürümdeki YAML ve altı komut adımının sözdizimi çevrimdışı kontrol edildi. Bu test daha sonra değiştirilen workflow’un GitHub’da çalıştığı anlamına gelmez.
5. **Yeni yayın kararı.** Manuel etiket yerine `main` push’u, başarılı derlemelerden sonra otomatik etiket ve tek release istendi. Önce önerilen `0.2.<çalışma numarası>` reddedildi. Son kullanıcı düzeltmesi **0.2 → 0.3 → 0.4 → 0.5**. Başarısız çalışmalar sürüm tüketmez. Yayın APK’sında eksik secret artık işi durdurur. Amaç, debug anahtarıyla yanlışlıkla dağıtıp APK güncelleme zincirini kırmamaktır.
6. **Önceki Windows/uzantı paketi.** Yerel paketler ve bir deploy BAT’ı üretildi. Kullanıcı BAT’ı çalıştırdı. Geçici deploy klonunda **`5986d04`** için `origin/main` reflog kaydı `update by push` görüldü. Ana çalışma klasörünün HEAD’i ile geçici klondan gönderilen commit farklıdır.
7. **CI’daki Android SDK hatası.** Lisanslar kabul edilmişti. `android-actions/setup-android@v3` aşamasında `sdkmanager tools` çağrısı `Warning: Failed to find package 'tools'` ve çıkış kodu 1 verdi. Yerel workflow’da paketler açıkça `platform-tools platforms;android-35 build-tools;35.0.0 build-tools;34.0.0` yapıldı. O tarihteki v0.3 kaynak ZIP’inde yalnız workflow değiştirildi ve arşiv doğrulandı. Düzeltmenin tekrar push edildiği veya Actions’ın yeşile döndüğü teyit edilmedi.
8. **Son önizleme.** Kullanıcının onayıyla Windows, uzantı ve değişiklik listesi geliştirildi. Bu önizleme önceki deploy ZIP’ine eklenmedi. Android arayüzü askıda tutuldu. Android planı ve Windows önizlemesi yeni ana klasörde bulunuyor.

## 4. Windows ve uzantıda uygulanan istekler

- **Arayüz.** Mevcut koyu tema beğenildi. Keskin köşeler yumuşatıldı. Ana eylem ve indirme kuyruğu öne çıkarıldı. Buton, giriş alanı, kart, panel ve ayarlarda sade bir düzen tercih edildi. Profesyonel, işlevsel Türkçe etiketler kullan; slogan, pazarlama metni veya süs amaçlı açıklama ekleme.
- **Uygulama içinden tek video.** Geçerli bağlantıyı yapıştırınca seçenekler ana pencere sınırları içinde, ortalanmış panelde açılır. Elle girilen URL için düğme/Enter yolu da vardır. Kullanıcının istediği ayrım budur: uygulamaya yapıştırmak ikinci bağımsız pencere açmamalı.
- **Uzantıdan tek video.** Seçenek sorma açıksa bağımsız pencere aktif monitörde ortalanır. Kapalıysa açıkça kaydedilen ses/video, biçim ve kalite tercihine bakılır. Tercih yoksa veya seçili kalite o videoda bulunmuyorsa seçim penceresi gösterilir. Ayarlarda örneğin **Video · MP4 · 1080p** özeti görünür. En yüksek kaliteyi sessizce seçmek istenmedi.
- **Ayarlar.** Klasör sistem seçicisiyle belirlenir. X düğmesi için simge durumuna küçültme veya gerçekten kapatma seçilir. Tercihler seçildiği anda saklanır. Manuel **Kaydet** düğmesi kaldırıldı. Eşzamanlı iş sınırı başlangıçta oluşturulduğu için yanında küçük **Yeniden başlatma gerekir** notu vardır.
- **Kuyruk.** Başlık, kalite/biçim, ilerleme, hız, kalan süre, durum ve hata nedeni gösterilir. İptal, başarısız işi tekrar deneme, tamamlanan dosyayı açma ve klasörde gösterme eylemleri eklendi.
- **Liste tanıma ve onay.** Uzantı `list` parametresini korur. Video ve liste içeren URL’de tek video varsayılandır; **Oynatma listesini aç** ayrıca seçilir. Doğrudan liste adresi liste paneline gider. Otomatik indirme ayarı bütün listeyi onaysız başlatamaz.
- **Liste seçimi ve ön kontrol.** Tek tek, tümü, seçimi temizleme ve `1-5, 8, 12` gibi özgün sıra aralıkları. Ortak ses/video biçimi ve kalite belirlenir. Seçili videoların bilgileri incelenir; tam kalite, yalnız daha düşük kalite ve erişilemeyen/uygunsuz sayıları gösterilir. Düşük olanları atlamak veya uygun alt kaliteyi kullanmak kullanıcı seçimidir. Son düğme kaç videoyu indireceğini belirtir.
- **Liste çıktısı.** Bir liste kuyrukta açılabilen tek grup olur. Tek videolarla aynı eşzamanlılık sınırını paylaşır. Bir öğenin hatası diğerlerini durdurmaz. Grup ilerlemesi ve başarısızları topluca yeniden deneme vardır. İsteğe bağlı liste adlı klasör; seçili 8. ve 12. videoda dosya adı öneki **08** ve **12** kalır.
- **Uzantı görünümü.** Kırmızı düğmenin yerine yumuşak, yarı saydam cam görünümü; küçük **×** yalnız o videoda gizler. Son istek, düğmenin görüntüyü örtmeden **oynatıcının dışında** durmasıdır. Varsayılan sağ üst; sol üst, sol alt ve sağ alt Windows ayarlarından seçilir. Normal videoda oynatıcıya komşu satır, Shorts’ta yan boşluk veya ayrılmış şerit kullanılır. Tam ekranda yerleşim kodu düğmeyi gizler.
- **Kurulum.** Ayarlar → Tarayıcı uzantısı içinden tarayıcıyı seçip **Uzantıyı kur** denir. Uygulama dosyaları sabit dizine kopyalar, Native Host’u kullanıcı hesabında kaydeder, yolu panoya alır ve uzantılar sayfasını açar. Kullanıcı bir defa **Geliştirici modu → Paketlenmemiş öğe yükle** ile klasörü seçer. Güncellemede aynı klasör yenilenir, tarayıcıdaki **Yenile** kullanılır. Başlık yanındaki küçük **!** bu adımları ve güncelleme notunu uygulama içi pencerede gösterir.

## 5. Android’in bugünkü hali, boyut ve hedef deneyim

Temel paylaşım akışı çalışacak şekilde yazıldı. Android 10+ (minSdk 29), hedef/derleme SDK 35, ARM64 ve 32 bit ARM desteği var. Kotlin/AndroidX, foreground data-sync servisi, coroutine semaphore ile iki eşzamanlı iş, MediaStore ve WorkManager kullanılıyor. Bildirim izni verildiğinde ilerleme ve iptal gösterilir. Video **İndirilenler/Spattube**, ses **Müzik/Spattube** altına yazılır. Otomatik günlük ve elle motor güncellemesi vardır. İşler bellektedir. Kullanıcının temel eleştirisi, uygulamayı açtığında indirme arayüzü ve kuyruk görememesidir; ana ekran ağırlıklı olarak motor sürümü ve güncelleme sunar.

**APK boyutu ölçüldü:** önceki debug APK 123.155.742 bayt (123,2 MB / yaklaşık 117,5 MiB). `youtubedl-android` kitaplığı, FFmpeg ve aria2c bağımlılıkları 0.18.1; Python ve QuickJS de pakette. İki ABI için FFmpeg arşivleri toplam yaklaşık 62,7 MiB, Python 25,4 MiB tutuyor. Bu değerler release veya kurulum sonrası disk ölçümü değildir. Yalnız ARM64 pakete geçilirse yaklaşık 45 MiB tasarruf önceki paketten tahmin edildi; 32 bit desteğini bırakmak **onaylanmadı**. Android tasarım işi ile bu kararı birbirine bağlama.

**Konuşulan hedef akış:** Ana Sayfa’ya bağlantı gir/yapıştır veya Android paylaşımından aynı seçeneklere gel. Bilgi yüklenirken durumu göster. Alt panelde küçük resim, başlık, süre, Video/Ses ve içerikte gerçekten bulunan çözünürlük/bitrate görünsün. İndirmeden önce dosya adı ve hedef klasör düzenlenebilsin. Kullanıcı **İndir** ile onaylasın. Kuyrukta yüzde, hız, kalan süre, iptal ve gerekliyse **Birleştiriliyor** durumu gösterilsin. Hatada kısa neden ve aynı ayarlarla **Tekrar dene**; tamamlanınca **Aç** ve **Paylaş** sunulsun. Kullanıcı Android’i askıya aldı; önceki Windows için verdiği “başla” bu planı uygulama onayı değildi.

## 6. Android yol haritasının tamamı

Aşağıdaki bölüm yeni ana klasördeki `ANDROID-GUNCELLEME-PLANI.md` dosyasından aktarılmıştır. Kutucuklar planı gösterir. P0 önce, P1 sonraki günlük kullanım iyileştirmeleri, P2 isteğe bağlı değerlendirmelerdir. Başlangıç özelliklerinin bazıları eski Android kodunda zaten bulunur; yeni ekranlara bağlanmaları ve kabul testleri ayrıdır.

### Spattube Android güncelleme planı

#### Amaç

YTDLnis'in Android arayüz akışını ve kullanıcıya sunduğu özellikleri Spattube için referans almak. Spattube'un marka kimliği, ekranları ve kaynak kodu kendimize ait kalacak. YTDLnis'ten kod, görsel, ikon veya uygulama adı alınmayacak.

Bu inceleme YTDLnis'in GitHub deposu ve resmî rehberlerindeki özelliklere dayanıyor. Terminal, kabuk, özel yt-dlp komutları, komut indirme türü ve komut şablonları kapsam dışıdır.

#### Spattube Android'in mevcut başlangıç noktası

- Android 10 ve üstü, ARM tabanlı telefonları hedefliyor.
- YouTube veya başka bir uygulamadaki bağlantı Android paylaşım menüsünden Spattube'a aktarılabiliyor.
- Paylaşım penceresi bağlantı başlığını gösteriyor. Kullanıcı Video/Ses, mevcut çözünürlük ve çıktı biçimini seçebiliyor.
- Video için MP4, MKV ve WebM; ses için MP3, M4A ve Opus seçenekleri var.
- İndirme foreground service üzerinde çalışıyor. Aynı anda iki iş yürütülüyor. Bildirim ilerlemeyi ve iptal düğmesini gösteriyor.
- İndirme başarısız olursa yt-dlp güncellenip işlem bir kez daha deneniyor.
- Videolar İndirilenler/Spattube'a, sesler Müzik/Spattube'a MediaStore üzerinden kaydediliyor.
- Ana ekran şu anda yt-dlp motor sürümü ve elle güncelleme düğmesini gösteriyor. Uygulama içi kuyruk ve indirme geçmişi ekranları henüz yok.
- İndirme servisindeki işler uygulama belleğinde tutuluyor. Kalıcı bir iş kuyruğu ve geçmiş için depolama katmanı eklenmesi gerekiyor.

#### Sıradaki güncellemenin önerilen kapsamı

##### P0 — Temel uygulama deneyimi

- [ ] Ana ekranı yalnızca motor bilgisi gösteren ekrandan, bağlantı girişi ve indirme başlatma ekranına dönüştür.
- [ ] Alt gezinme ekle. **Ana Sayfa**, **Kuyruk**, **İndirilenler** ve **Ayarlar** bölümlerine doğrudan geçiş sağla.
- [ ] Ana sayfada URL yapıştırma/girme ve bağlantıyı inceleme eylemi sun. Başlık ve indirmeye uygun seçenekler yüklenirken belirgin yükleme ve hata durumu göster.
- [ ] YTDLnis'in paylaşım kartı akışından esinlenerek mevcut paylaşım penceresini alt panel biçiminde düzenle. Başlık, Video/Ses seçimi, kalite, biçim ve ana İndir eylemi bir arada olsun. Paylaşım kaynağına hızlı dönüşü koru.
- [ ] Ses/video seçimini ve son seçilen kalite ile biçimi tercihlerde hatırla. Kullanılamayan video veya ses seçimini devre dışı bırak.
- [ ] Seçilebilir kalite/format satırlarında mümkün olduğunda çözünürlük veya bitrate, kapsayıcı, codec ve tahmini boyutu göster. Mevcut sabit seçenekleri sunulan gerçek formatlardan türet.
- [ ] Room ile kalıcı indirme kaydı oluştur. Kuyrukta, çalışıyor, duraklatıldı, tamamlandı, iptal edildi ve hata durumlarını uygulama kapanıp açılsa da koru.
- [ ] Mevcut iki eşzamanlı indirme sınırını kullanıcıya anlaşılır göster. Kuyruk ekranında sıradaki ve etkin işleri ayır.
- [ ] Bildirimden iptal davranışını koru. Desteklenen Android sürümlerinde duraklat/sürdür eylemleri ve tamamlanan dosyayı açma/paylaşma eylemlerini ekle.
- [ ] Tamamlanan indirmeleri İndirilenler ekranında göster. Dosyayı açma, paylaşma ve silme işlemlerini sun. Kayıt silinirken dosyanın da silinip silinmeyeceğini sor.
- [ ] Hata ayrıntısını anlaşılır göster ve aynı ayarlarla yeniden deneme sağla. Kısmi/geçici dosyaları iptal veya hata sonrası kontrollü temizle.
- [ ] Ayarlar ekranına varsayılan indirme türü, kalite, biçim, çıktı konumu, eşzamanlı indirme sayısı, motor sürümü ve elle güncelleme seçeneklerini yerleştir.
- [ ] İlk açılışta paylaşım, bildirim ve indirme kullanımı için kısa bir tanıtım sun. İzinleri ihtiyaç anında iste.

##### P1 — Günlük kullanımı tamamlayan özellikler

- [ ] İndirme geçmişinde başlığa göre arama, ses/video filtresi ve tarih/ad/boyuta göre sıralama ekle.
- [ ] Kuyruk öğelerini yeniden sıralama, tümünü duraklatma/sürdürme, yeniden deneme ve toplu iptal işlemlerini ekle.
- [ ] İndirme kartında seçili video veya ses biçiminin dosya boyutu ve codec bilgisini, veri sağlanıyorsa, göster.
- [ ] Panoda bağlantı algılayıp ana sayfada tek dokunuşlu yapıştırma eylemi göster. Birden fazla satır bağlantıyı düzenlenebilir listeye aktar.
- [ ] Android paylaşım akışında oynatma listesi bağlantısını tanı. Kullanıcının listedeki öğeleri tek tek, tümünü, ters seçimle veya aralık seçerek belirlemesini sağla.
- [ ] Birden fazla öğeyi ortak Video/Ses türü, kalite, biçim ve klasörle indirme. Gruptaki öğelerde tek tek ayar değiştirme olanağını da koru.
- [ ] Yinelenen bağlantı veya aynı tür indirmeyi fark et. Kullanıcıya mevcut kaydı gösterip devam etme veya vazgeçme seçeneği sun.
- [ ] Bağlantı listesi içeren TXT dosyasını paylaşarak içeri aktarma ve toplu işleme ekle.
- [ ] Daha sonra indirmek için kaydetme ve tarih/saat belirleyerek zamanlama seçeneklerini ekle.
- [ ] Wi-Fi ile indirme tercihi, hız sınırı, bağlantı zaman aşımı ve tekrar deneme sayısı gibi indirme kontrollerini ayarlara ekle.
- [ ] Dosya adı şablonu ve oynatma listesi/site/tür bazlı alt klasör tercihi ekle. Klasör seçimini Android'in Storage Access Framework'ü ile yap.
- [ ] Kayıp dosyaya işaret eden geçmiş kayıtlarını temizleme, yinelenen geçmiş kayıtlarını ayıklama ve artıkları periyodik temizleme seçenekleri ekle.

##### P2 — İsteğe bağlı gelişmiş medya özellikleri

- [ ] Altyazıyı dosya olarak kaydetme veya videoya gömme. Dil ve altyazı biçimi seçimi sun.
- [ ] Başlık, kanal/sanatçı, açıklama ve diğer mevcut üst verileri dosyaya ekleme.
- [ ] Küçük resmi ayrı kaydetme veya ses dosyasına kapak olarak ekleme.
- [ ] Video bölümlerini dosyaya bölüm bilgisi olarak ekleme veya bölümlere ayırma.
- [ ] SponsorBlock bölümlerini atlama ya da bölüm işareti olarak saklama.
- [ ] Zaman aralığı belirleyerek kesme, kırpma ve bölümleri birleştirme. Bu işlemleri FFmpeg destekli ayrı bir işlem adımı olarak göster.
- [ ] Cihazlarla daha uyumlu çıktı için video/ses yeniden kodlama seçeneği ekle.
- [ ] İndirilen dosya açıklaması, ayrıntı ve işlem günlüğünü görüntüleme.
- [ ] Arka planda bir kanal veya oynatma listesini izleyip yeni yüklemeleri belirli aralıklarla kuyruğa ekleme. İlk çalıştırmada mevcut içerikleri atlama, duraklatma ve elle kontrol etme seçenekleri sun.
- [ ] Uygulama ayarları, indirme tercihleri, geçmiş ve kuyruk için seçilebilir yedekleme/geri yükleme ekle.
- [ ] Geçmiş ve günlük kaydetmeyen gizli mod ekle.
- [ ] Açık/koyu tema, sistem temasını izleme ve Spattube renklerine uygun vurgu seçenekleri ekle.
- [ ] Ayarlarda arama, bölüm bazında varsayılanları sıfırlama ve motor/uygulama sürüm geçmişini gösterme ekle.
- [ ] Dış uygulamaların Android intent'i ile Spattube'a URL aktarmasını destekle. Mevcut paylaşım intent'ini koru ve `ACTION_VIEW` bağlantı açmayı ayrıca değerlendir.
- [ ] İsteğe bağlı oturum çerezi desteği, proxy ve özel yt-dlp güncelleme kaynağını ayrı gelişmiş ayarlar olarak değerlendir.
- [ ] Python, FFmpeg, aria2c ve JavaScript çalışma ortamları için uygulamadan bağımsız güncellenebilir paket yöneticisini ancak Android temel akışı oturduktan sonra değerlendir.

#### Önerilen ürün akışı

1. Kullanıcı bağlantıyı Spattube'a paylaşır veya Ana Sayfa'ya yapıştırır.
2. Spattube başlık ve format bilgisini yükler, sonra düzenlenebilir indirme kartını açar.
3. Kullanıcı ses/video türünü ve biçimi onaylayıp indirir.
4. İş kalıcı kuyruğa kaydedilir. Kullanıcı ilerlemeyi bildirimden veya Kuyruk ekranından izler.
5. Tamamlanan dosya İndirilenler ekranında açılabilir, paylaşılabilir veya silinebilir.
6. Hata alan indirme yeniden denenebilir. YTDLnis'teki daha büyük toplu indirme ve medya işleme özellikleri bu çekirdek akışın üzerine eklenir.

#### Uygulama notları

- YTDLnis'in kullanışlı etkileşim kalıplarını referans al. Spattube için ayrı ekran dili, metin, renk ve simge üret.
- Sıradaki güncellemede önce P0 grubunu tamamla. P1 içinden çoklu bağlantı ve geçmiş aramasını sonraki küçük adımlar olarak ele al. P2 özelliklerini FFmpeg, izin, depolama ve pil kullanımı etkileri netleştikçe seç.
- Kalıcı kuyrukta veritabanı durumunu tek doğruluk kaynağı yap. Foreground bildirimleri, iptal ve yeniden başlatma davranışını bu kayıtlarla eşleştir.
- Android sürümlerine göre bildirim eylemleri, medya dizinleri, pil kısıtlamaları ve zamanlama davranışlarını arayüzden ayrı doğrula.

#### İncelenen kaynaklar

- [YTDLnis GitHub deposu](https://github.com/deniscerri/ytdlnis)
- [Başlangıç ve ekran düzeni](https://ytdlnis.org/docs/guides/getting-started)
- [Ana sayfa ve bağlantı sonuçları](https://ytdlnis.org/docs/guides/home)
- [Paylaşım ve indirme kartı](https://ytdlnis.org/docs/guides/share-menu)
- [Oynatma listeleri ve çoklu indirme](https://ytdlnis.org/docs/guides/playlists)
- [Format seçimi](https://ytdlnis.org/docs/guides/formats)
- [İndirme geçmişi ve kuyruğu](https://ytdlnis.org/docs/guides/downloads)
- [İndirme kuyruğu işlemleri](https://ytdlnis.org/docs/guides/download-queue)
- [İndirme ve medya işleme ayarları](https://ytdlnis.org/docs/guides/settings/downloads)
- [Medya işleme ayarları](https://ytdlnis.org/docs/guides/settings/processing)
- [Kaynakları izleme](https://ytdlnis.org/docs/guides/observe-sources)
- [Yedekleme ve geri yükleme](https://ytdlnis.org/docs/guides/backups)

## 7. Sürüm, imza, derleme ve deploy

- **Sürüm kaynağı:** Güncel workflow `main` dalına push ile başlar. `version` işi, taslak olmayan yayınlar içindeki `v0.<tam sayı>` adlarını okur; taban 2’dir. Son yayından sonraki sayıyı seçer. Aynı commit için yayın bulursa numarayı yeniden kullanır. İlk beklenen yayın v0.3’tür; son yayımlanan numara uzaktan bu devirde kontrol edilmedi. `[skip ci]` içeren not commit’i için otomatik yayın istenmez. Bu işaret deploy yasağını aşmak için kullanılmamalı.
- **İşler:** `version` → paralel `android`, `windows`, `extension` → `release`. Aynı commit SHA’sı paketlenir. Varsayılan yetki `contents: read`, yayın işinde `contents: write`. Üçü başarılı olunca tek etikete APK ve iki ZIP eklenir. Örnek adlar `Spattube-v0.3.apk`, `Spattube-Windows-v0.3.zip`, `Spattube-Extension-v0.3.zip`.
- **Android:** Ubuntu, Temurin JDK 17, Gradle 8.9 (`gradle/actions/setup-gradle@v4`), Android SDK 35. Ana çalışma kopyasında wrapper özellik dosyası bulunması çalışır `gradlew` bulunduğunu göstermez. İlk talepte eksik wrapper’ın 8.9 ile üretilmesi düşünülmüştü; son workflow’da wrapper yokluğu kurulu 8.9 ile karşılanır. Debug görevi `:app:assembleDebug`, CI görevi `:app:assembleRelease`. CI’da `SPATTUBE_VERSION=0.x`, `SPATTUBE_CODE=x`, yerel varsayılanlar 0.2 ve 2. Daha büyük versionCode yanında aynı paket adı ve aynı imza anahtarı güncelleme için gereklidir.
- **İmza:** Secret adları tam olarak `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`. Yalnız runner’da geçici keystore’a çözülür, `KEYSTORE_PATH` üzerinden Gradle’a verilir ve çıkışta temizlenir. Parola/anahtar/token dosyası oluşturma, depoya veya artifact’a koyma. Yerel yapılandırma imza bilgileri bütünüyle yoksa debug anahtarını kullanabilir. Güncel CI release paketi için dördü de gerekir. APK imzası doğrulanır; önceki üretim imzasıyla uyuşmazlık yayını durdurur. Önceden debug imzalı kurulumdan üretim imzasına geçişte yeniden kurulum gerekebilir.
- **Windows ve uzantı:** Windows runner’da .NET 8 ve `windows/build.ps1`; iki proje Release, self-contained win-x64 yayımlanır. `windows/dist` içeriği ZIP’lenir. Windows dağıtımında ana uygulama, NativeHost ve `extension/` birlikte bulunmalı. Ayrı uzantı ZIP’inin kökünde `manifest.json` bulunur. CI, uzantı bildirimindeki sürümü paketlerken günceller. Checkout, setup-java, setup-dotnet, upload/download-artifact v4, softprops/action-gh-release v2 kullanıldı. Belirsiz action sürümü uydurma.
- **Deploy betiğinin mevcut sözleşmesi:** `deploy.bat` yanında adı tam `Spattube-Kaynak-v0.3.zip` olan tam proje arşivini arar. Kullanıcı ZIP’i elle açmaz. Betik özel depoyu geçici dizine klonlar, `main` seçer, `tar.exe` ile kaynakları açar, değişiklik varsa commit/push yapar. Aynı içerikte yeniden commit oluşturmaz. Normal Git kimlik doğrulaması kullanılır; parola/token üretilmez. İçeriği mevcut klonun üzerine açması, paketten çıkarılmış bir dosyayı kendiliğinden silmez. İleride dosya kaldırıldıysa bu farkı da kontrol et.
- **Dışlamalar:** `*.jks`, `*.keystore`, `local.properties`, `bin/`, `obj/`, `build/`, `dist/` Git’e girmez. İlk commit’te hem örnek yollar hem gerçek indeks kontrol edildi. APK ve ZIP’ler teslimat çıktısıdır.

## 8. Test kaydı, açık sorunlar ve doğrulama sınırları

| Konu | Sonuç ve sınır |
|---|---|
| Temel Windows ve Android derlemeleri | Kullanıcı her iki derlemenin PC’de geçtiğini bildirdi. Önceki oturumda debug APK ve Windows EXE yerel olarak bulundu. Debug APK yolu `android/app/build/outputs/apk/debug/app-debug.apk`; `androidTest` APK’sı uygulama paketi değildir. |
| Windows 0.3 paketi | İlk yayın denemesinde kullanımda olan `windows/dist/Spattube.exe` kilitliydi (`MSB4018 GenerateBundle`). Kullanıcının uygulaması zorla kapatılmadan farklı çıktı klasöründe App ve NativeHost yayımlaması tamamlandı. |
| Son Windows önizlemesi | Tek EXE paketlemesi, işlemin NuGet HTTPS erişimi tetiklediği gerekçesiyle önceki ortamın otomatik denetiminde reddedildi. Kaynakları kapalı bir denemede `NU1100` da görüldü. Klasör tipi win-x64 önizlemesi derlenmiş uygulama, bağımlılıklar, önceki doğrulanmış NativeHost ve güncel uzantıdan hazırlandı. Uygulama bağlaması ve bildirilen çalışma zamanı bağımlılıkları kontrol edildi. ZIP’i tümüyle ayrı klasöre çıkar; eski tek örneği tepsiden kapat. Son önizlemenin tek EXE yayımlaması veya baştan sona görsel kabul testi kanıtlanmış değildir. |
| Uzantı ve kuyruk | JS sözdizimi; sentetik DOM’da dört dış konum, tek videoda kapatma, liste parametresinin Native Host’a korunarak gitmesi sınandı. Derlenmiş çekirdekte karma video/liste URL’si, yanlış alan adını reddetme, kalite etiketi, grup hata ve tamamlanma sayacı geçti. Önceki NativeHost ayar sorgusu çevrimdışı olumlu cevap verdi. |
| Açık kabul kontrolleri | Canlı YouTube normal görünüm, sinema modu, Shorts, dar ekran; dört köşenin gerçekten görüntüyü örtmemesi; gerçek tarayıcıdan kurulup yenilenmesi; doğru monitörde açılma; otomatik kaydın yeniden açılışta sürmesi; gerçek cihazda Android bildirim/iptal/MediaStore ve imzalı güncelleme. Gerçek video indirme testini kullanıcı kendisine ayırdı. |
| Liste sınırlamaları | Ön kontrol seçilen videoların bilgisini sırayla okur. Büyük listelerde gecikme ve sonradan değişen kalite/erişilebilirlik canlı ortamda ölçülmedi. Mevcut Windows grup/kuyruk görünümü kalıcı geçmiş garantisi vermez. |
| Deploy ve CI | BAT, dış ağ yerine geçici yerel bare Git depoya karşı iki kez denendi: ilkinde gönderdi, ikincisinde değişiklik bulmadı. Kullanıcının gerçek push’u ayrıca doğrulandı. Push, başarılı release kanıtı değildir. SDK düzeltmesi sonrasındaki Actions, secret durumu, üretilen etiket ve son yayın sürümü doğrulanmadı. |

## 9. Dosyaların kökeni ve karıştırılmaması gereken paketler

Eski geliştirme kökü `C:\Users\Spatt\Documents\Codex\2026-11-28\new-chat-3\work\Spattube`, çıktılar `C:\Users\Spatt\Documents\Codex\2026-11-28\new-chat-3\outputs`. Geliştirmeye bundan böyle **yeni ana klasörden** devam edilecek.

| Dosya | İçerik |
|---|---|
| `Spattube-Kaynak-0.2.0.zip`, `Spattube-Extension-0.2.0.zip`, `Spattube-Windows-v0.2.0.zip` | Eski temel paketler. |
| `Spattube-Kaynak-v0.3.zip`, `deploy.bat` | Önceki yayın akışının tam kaynak arşivi ve onu bekleyen betik. Arşiv yerelde Android SDK paket düzeltmesini aldı. Son playlist/arayüz önizlemesi bu arşive eklenmedi. |
| `Spattube-Windows-v0.3.zip`, `Spattube-Extension-v0.3.zip` | Önceki Windows/uzantı çıktıları. |
| `Spattube-Windows-Onizleme.zip` | Son klasör tipi Windows önizlemesi ve güncel uzantı. |
| `Spattube-Uzanti-Onizleme.zip` | Son uzantı önizlemesi. |
| `Spattube-Windows-Uzanti-Kaynak-Onizleme.zip` | Windows ve uzantı kaynakları, değişiklik kaydı ve ilgili kök yapılandırma. Tek başına Android’i içeren tam proje arşivi değildir. |

Eski sohbetin Windows çalışma alanı bağlantıları başka oturumda indirme hatası verebildi. Teslimde gerçek yerel konumu ve indirilebilir dosyayı birlikte ver. Eski bağlantı veya arşiv adından en yeni kaynak olduğu sonucunu çıkarma.

## 10. Kapsam dışı, ertelenen ve tekrarlanmaması gereken kararlar

- Güncel tasarımda elle etiketleme, bir sonraki sürümü çalışma sayısından türetme, her bileşen için ayrı release veya imza eksikken üretime debug APK yayımlama yok.
- Uygulama içindeki URL’ye bağımsız pencere açma, tercih edilmemiş kaliteyle sessiz indirme, tek video tıklamasından toplu listeyi başlatma, ayarları manuel kayda bağlama ve kırmızı düğmeyi videonun üstüne geri koyma.
- Uzantı geliştirici kurulumunda tarayıcının kullanıcıya bıraktığı onayları otomatik geçmiş gibi gösterme. Bir kez elle yükleme ve gerektiğinde yenileme akışını koru.
- Android’de 32 bit desteğini kaldırma veya çalışma ortamlarını dışarıdan yükleyen paket yöneticisi kurma kararı alınmadı. YTDLnis’ten etkileşim fikri alınır; kod, marka, ikon veya görsel kopyalanmaz. Terminal, kabuk, kullanıcıya özel yt-dlp komutları ve komut şablonları plan dışındadır.
- Eski değişiklik kaydındaki “sonraya bırakılanlar” tarihsel listedir. Windows playlist desteği sonradan uygulandı. Kanal indirme, altyazı gömme, hesapla giriş, Windows kuyruk satırında küçük resim gibi başlıkları teslim edilmiş sayma. Android’de kanalı izleme, çerez ve medya işleme yalnız ilgili P2 değerlendirmeleri kapsamında.
- İlk derleme görevinin çalışma disiplini: ilgili dosyayı ve ilk hata satırıyla çevresini incele; aynı hatada üç başarısız denemede raporla; indirilemeyen bağımlılık/SDK yerine sürüm uydurma. Sırf derleme için özellik, isim veya yapı değiştirme. İşlev değişiklikleri için sonradan verilen açık kapsam geçerlidir. Kimlik bilgisi sorulursa dur; dosyaya parola/token yazma. Kullanıcının gerçek video indirme testi sınırını koru.

## 11. Yerel Codex için sıradaki iş

1. Yeni ana kökte `AGENTS.md`, bu belge, Android planı ve güncel çalışma ağacını esas al. Önceki ZIP’leri geri açmak veya geçici deploy klonunun HEAD’ini ana klasöre zorla uygulamak veri kaybettirebilir.
2. Android geliştirmesine geçme talimatı geldiğinde P0’daki ana ekran/paylaşım paneli, gerçek formatlar, kalıcı kuyruk ve dosyaya ulaşma akışından başla. Eski paylaşım girişini, iptali ve MediaStore temizliğini koru. P1 ve P2’nin kapsamını aşamalı ele al. ABI kararı ayrı kalır.
3. Android değişikliklerini derle ve kullanıcıya sonuç, dosya konumu ve değişiklik listesini ver. Derleme, sentetik test, gerçek cihaz testi ve başarılı yayın sonuçlarını ayrı raporla. Windows önizleme için açık kalan kabul kontrollerini kaybetme.
4. **Android güncellemesi tamamlanıp kullanıcı ayrıca açıkça onaylayana kadar burada dur.** Ancak iki koşul sağlanınca deploy kaynak ZIP’ini güncel Android + Windows + uzantıyla yeniden hazırlama, secret ve SDK kontrolleri, main push ve tek release sırası gündeme gelir. Bu aktarım belgesinin hazırlanması o onayın yerine geçmez.


## 30 Kasım 2026 · v1.0 çalışma molası

- Android modülü android/mobile altında YTDLnis v1.9.1.1 (2bec7edf34801c4a633223023a229c2ad591776d) tabanına geçirildi. Paket com.spatt.spattube. Terminal girişleri ve özel komutların kaldırılması başladı; kalan ayar ve çağrı yolları denetlenecek.
- Windows v1.0 ve NativeHost yerel paketlemesi geçti. Uzantı betiklerinin sözdizimi kontrol edildi. Spattube Android APK doğrulaması açık; Gradle önbellek dizinini taşırken AccessDeniedException verdi.
- Yerel Android derleme denemeleri durdu. Bir sonraki Android derlemesi ayrıca başlatılacak GitHub beta çalışmasıdır. Mevcut main push akışı release üretebildiği için beta doğrulaması yayından ayrı hazırlanacak.
- Alt sekmeler parmakla yatay kaydırılarak değişecek. İçerik ve seçili sekme göstergesi hareketi takip edecek. Modern, opak yüzeyler kullanılacak; cam, bulanıklık ve saydamlık efekti kullanılmayacak.
- Uygulama içi medya araması yalnız YouTube kullanacak. Paylaşılan bağlantılara yeni bir alan adı kısıtlaması kararlaştırılmadı.
- Geliştirme, ayar görüşmesi için beklemede. Sıradaki satır ve tüm liste ANDROID-AYAR-KARARLARI.md içinde. Ayarlar tek tek kararlaştırılacak. Üç bileşenin toplu ZIP teslimi, son CHANGELOG ve deploy betiği bekliyor. Yayın için ayrı açık onay gerekiyor.

## v1.0 beta kaynak teslimi

Ayar görüşmesi 144. satırda tamamlandı. Etkin Android modülü android/mobile. Betiği kullanıcı çalıştırınca main dalına gönderilen commit üç bileşenin GitHub beta derlemesini başlatır. İlk GitHub derlemesi, gerçek cihazda sekme geçişi, indirme ve performans ölçümü açık kontrollerdir. Bu bölüm önceki notlardaki v0.x sürüm ve derleme akışının yerini alır.
