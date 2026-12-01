# Spattube

Spattube bir video bağlantısını Windows’ta veya Android’de yt-dlp ile indirir. Video için çözünürlüğü ve MP4, MKV veya WebM biçimini seçebilirsin. Ses seçenekleri MP3, M4A ve Opus’tur.

## Windows

1. Windows x64 ZIP paketini kalıcı bir klasöre çıkar ve `Spattube.exe` dosyasını aç. `Spattube.NativeHost.exe` ve `extension` klasörü uygulamanın yanında bulunmalı.
2. İlk açılışta yt-dlp, FFmpeg, ffprobe ve Deno indirilir. aria2c kullanılabiliyorsa çoklu bağlantı seçeneği de etkinleşir. Araçlar `%LOCALAPPDATA%\Spattube\tools` altında tutulur.
3. Bağlantıyı yapıştırıp **İndirme seçenekleri** düğmesine bas. Ana pencere içindeki panelden kalite ve biçim seç. Tamamlanan indirmeyi **Klasör** düğmesiyle açabilirsin.
4. Varsayılan hedef `%USERPROFILE%\Downloads\Spattube` klasörüdür. Ayarlar’dan değiştirebilirsin. Kapat düğmesi için küçültme veya uygulamadan çıkma davranışını seçebilirsin. Uygulamayı kapatmak için tepsi menüsünden **Çıkış**’ı seç.

**Bir daha sorma** seçeneği, uzantıdan gelen bağlantılarda kayıtlı kaliteyi kullanır. Kalite bulunamazsa seçim penceresi açılır. Otomatik güncelleme kapalıysa Windows zamanlanmış ve hata sonrası motor güncellemelerini atlar. aria2c ile başarısız olan bir indirme, yerleşik indiriciyle bir kez daha denenebilir.

## Chrome, Edge, Brave ve Firefox

1. Windows uygulamasında **Ayarlar → Tarayıcı uzantısı** bölümünden tarayıcıyı seç ve **Uzantıyı kur** düğmesine bas.
2. Chrome, Edge veya Brave’de açılan rehberden uzantılar adresini kopyala ve yeni sekmede aç. **Geliştirici modu**nu aç, **Paketlenmemiş öğe yükle** düğmesine bas ve rehberdeki uzantı klasörünün yolunu yapıştır. Firefox’ta **Eklentiler** sayfasından Mozilla imzalı XPI dosyasını seç.
3. Bir YouTube videosunda **Spattube ile indir** düğmesini kullan. Düğme varsayılan olarak videonun sağ üstündedir. × ile o videoda gizleyebilir, Windows ayarlarından köşesini değiştirebilirsin.

Uygulama güncellendiğinde yüklü uzantı aynı klasörde yenilenir. Tarayıcının uzantılar sayfasında **Yenile** düğmesine bas. Uzantı kimliği `oggngalfghgneejcannaiclbcmlcjach`, Native Messaging kayıt adı `com.spattube.host` olarak sabittir. Ayrı Chromium ZIP’i kök dizinde manifest.json içerir. Araç çubuğundaki Spattube simgesi sayfa ve algılanan medya bağlantılarını gösterir. Ek ağ algılaması YouTube ve Google Video için isteğe bağlıdır. Firefox için Mozilla imzalı XPI kullanılır.

## Android

Android 10 ve üzeri ARM cihazlarda bağlantıyı **Paylaş → Spattube** ile gönder. Yeni kurulumlarda hızlı mod açıktır. İndirmeler ayarından kapattığında paylaşım kalite, biçim, ses ve altyazı seçeneklerini gösterir. Var olan tercihin korunur. Ses ve video **İndirilenler/Spattube** klasörüne kaydedilir. İndirme bildirimlerini görmek için Android 13 ve üzerinde bildirim iznini aç.

Desteklenen doğrudan dosyalar HTTP ile indirilir. Güçlü bir sunucu doğrulayıcısı olan Range yanıtları parça doğrulamasına ve devam etmeye izin verir. HLS, DASH, dönüşüm veya site çözümlemesi gereken bağlantılar mevcut yt-dlp ve FFmpeg akışını kullanır. Android uygulaması YTDLnis v1.9.1.1 tabanlıdır. Atıf ve lisans [UPSTREAM.md](android/mobile/UPSTREAM.md) ve [GPLv3](android/mobile/LICENSE) dosyalarındadır.

## GitHub üzerinden derleme

Teslim edilen kaynak ZIP’ini çıkar ve çıkan klasörde CMD aç. Git for Windows ve depoya yazma yetkisi gerekir.

~~~cmd
deploy.cmd "https://github.com/JrSpatt/Spattube.git" "v1" --dry-run
deploy.cmd "https://github.com/JrSpatt/Spattube.git" "v1"
~~~

İlk komut kaynak özeti, dosya hashleri ve uzak çakışmaları denetler. İkinci komut değişiklikleri main dalına ve sürüm etiketine tek Git işlemiyle gönderir. Hedef depoda kaynak paketin dayandığı commit main geçmişinde bulunmalı. Çakışan etiket için kullanılmamış bir sürüm etiketi seç.

Sürüm etiketi GitHub Actions’ı otomatik başlatır. Android APK, Windows x64 ZIP, Windows kurulum EXE’si ve tarayıcı ZIP’leri tamamlandığında **Releases** altında kararlı **v1** yayımlanır. Uygulama ve uzantı içindeki sürüm numarası **1.0** olur.

Android com.spatt.spattube kimliğiyle dağıtılır. APK imzası için KEYSTORE_BASE64, KEYSTORE_PASSWORD, KEY_ALIAS ve KEY_PASSWORD gerekli. Eski APK ile yeni APK aynı geliştirici anahtarıyla imzalandığında Android mevcut kurulumun üzerine güncelleyebilir.

### Kurulum ve uzantı paketleri

- Windows kurulum tarifi Inno Setup 6 kullanır. Yerel kullanıcıya kurar, yardımcı bileşeni kaydeder ve seçtiğin tarayıcının eklenti sayfasını açar. Aynı AppId ile sonraki kurulum sürümü günceller. Kaldırma Spattube’un o kuruluma ait Native Messaging kayıtlarını kaldırır ve indirilen dosyalara dokunmaz.
- Windows Authenticode imzası için windows/installer/build.ps1 betiğine Windows sertifika deposundaki imzalama sertifikasının parmak izini ver. GitHub Actions, WINDOWS_PFX_BASE64 ve WINDOWS_PFX_PASSWORD birlikte verildiğinde uygulamayı, NativeHost’u ve kurulum paketini imzalar. Bu değerler boşsa Windows çıktısı imzasızdır.
- packaging/extension.ps1 Chromium ve Firefox için ZIP hazırlar. CRX için sabit Chromium kimliğiyle eşleşen PEM ve Chromium yürütülebilir dosyası gerekir. Chrome Web Store ve Edge Add-ons dağıtımı ilgili mağaza hesabına bağlıdır. Mağazanın verdiği kimlik mevcut kimlikten farklıysa Native Messaging izin listesi ayrıca güncellenmelidir.
- Mozilla imzalı XPI için packaging/extension.ps1 betiğini Firefox ve Xpi seçenekleriyle çalıştır. Mozilla hesabına ait WEB_EXT_API_KEY ve WEB_EXT_API_SECRET ortam değişkenleri gerekir. CI’ın Firefox ZIP’i mağaza gönderimi veya geliştirme içindir.
