# Spattube

Spattube bir video bağlantısını Windows’ta veya Android’de yt-dlp ile indirir. Video için çözünürlüğü ve MP4, MKV veya WebM biçimini seçebilirsin. Ses seçenekleri MP3, M4A ve Opus’tur.

## Windows

1. Windows x64 ZIP paketini kalıcı bir klasöre çıkar ve `Spattube.exe` dosyasını aç. `Spattube.NativeHost.exe` ve `extension` klasörü uygulamanın yanında bulunmalı.
2. İlk açılışta yt-dlp, FFmpeg, ffprobe ve Deno indirilir. aria2c kullanılabiliyorsa çoklu bağlantı seçeneği de etkinleşir. Araçlar `%LOCALAPPDATA%\Spattube\tools` altında tutulur.
3. Bağlantıyı yapıştırıp **İndirme seçenekleri** düğmesine bas. Ana pencere içindeki panelden kalite ve biçim seç. Tamamlanan indirmeyi **Klasör** düğmesiyle açabilirsin.
4. Varsayılan hedef `%USERPROFILE%\Downloads\Spattube` klasörüdür. Ayarlar’dan değiştirebilirsin. Kapat düğmesi için küçültme veya uygulamadan çıkma davranışını seçebilirsin. Uygulamayı kapatmak için tepsi menüsünden **Çıkış**’ı seç.

**Bir daha sorma** seçeneği, uzantıdan gelen bağlantılarda kayıtlı kaliteyi kullanır. Kalite bulunamazsa seçim penceresi açılır. Otomatik güncelleme kapalıysa Windows zamanlanmış ve hata sonrası motor güncellemelerini atlar. aria2c ile başarısız olan bir indirme, yerleşik indiriciyle bir kez daha denenebilir.

## Chrome, Edge veya Brave

1. Windows uygulamasında **Ayarlar → Tarayıcı uzantısı** bölümünden tarayıcıyı seç ve **Uzantıyı kur** düğmesine bas.
2. Açılan uzantılar sayfasında **Geliştirici modu**nu aç. **Paketlenmemiş öğe yükle** düğmesine bas ve uygulamanın panoya kopyaladığı `%LOCALAPPDATA%\Spattube\extension` yolunu yapıştır.
3. Bir YouTube videosunda **Spattube ile indir** düğmesini kullan. Düğme varsayılan olarak videonun sağ üstündedir. × ile o videoda gizleyebilir, Windows ayarlarından köşesini değiştirebilirsin.

Uygulama güncellendiğinde yüklü uzantı aynı klasörde yenilenir. Tarayıcının uzantılar sayfasında **Yenile** düğmesine bas. Uzantı kimliği `oggngalfghgneejcannaiclbcmlcjach`, Native Messaging kayıt adı `com.spattube.host` olarak sabittir. Ayrı uzantı ZIP’i de kök dizinde `manifest.json` içerir.

## Android

Android 10 ve üzeri ARM cihazlarda bağlantıyı **Paylaş → Spattube** ile açabilir veya ana sayfada YouTube araması yapabilirsin. Alt çubukta parmağını yatay kaydırarak sekme değiştir. İndirme kartından ses veya video biçimini seç. Her iki tür de **İndirilenler/Spattube** klasörüne kaydedilir. Eşzamanlı indirme sayısı başlangıçta birdir.

Android uygulaması YTDLnis v1.9.1.1 tabanlıdır. Kaynak sürümü ve atıf [UPSTREAM.md](android/mobile/UPSTREAM.md), lisans [GPLv3](android/mobile/LICENSE) dosyasındadır. Ayar kararları [Android ayar listesinde](ANDROID-AYAR-KARARLARI.md) kayıtlıdır.

## v1.0 beta derlemesi

1. Teslim edilen **Spattube-Kaynak-v1.0.zip** ve **deploy.bat** dosyalarını aynı klasörde tut. Windows’ta Git ve depoya yazma yetkisi olan GitHub oturumu gerekir.
2. **deploy.bat** dosyasını çalıştır. Betik ZIP’in SHA-256 değerini ve hedef dalın sürümünü denetler. Kaynakları JrSpatt/Spattube deposunun main dalına gönderir. GitHub Actions bu push ile derlemeyi başlatır.
3. [GitHub Actions](https://github.com/JrSpatt/Spattube/actions/workflows/release.yml) sayfasında gönderdiğin commit’in çalışmasını aç. Başarılı işlerin **Artifacts** bölümünden Android beta APK’sını, Windows x64 paketini ve tarayıcı uzantısını alabilirsin. Aynı çalışmayı tekrarlamak için **Re-run jobs** kullanılabilir.

Beta APK’sının uygulama kimliği com.spatt.spattube.beta olduğundan kararlı sürümle birlikte kurulabilir. Genel yayın ayrı bir işlemdir. main üzerinde elle başlatılan iş akışında publish seçildiğinde, imza bilgileri mevcutsa ve üç bileşen de başarılıysa v1.0 sürümü yayımlanır. Android yayın anahtarı için KEYSTORE_BASE64, KEYSTORE_PASSWORD, KEY_ALIAS ve KEY_PASSWORD depo sırları kullanılır.
