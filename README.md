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

Android 10 ve üzerindeki ARM cihazlarda YouTube’dan **Paylaş → Spattube**’u seç. Açılan pencerede video veya ses ayarlarını seçip **İndir**’e dokun. Aynı anda iki indirme çalışır. Android 13 ve üzerinde bildirim izni verilince her indirme için ilerleme ve **İptal** düğmesi görünür.

Videolar **İndirilenler/Spattube**, sesler **Müzik/Spattube** klasörüne kaydedilir. Paylaşım başarısız olduğunda uygulama motoru güncelleyip bir kez daha dener. Ana ekrandan güncellemeyi elle de başlatabilirsin.

## Kaynaktan derleme

| Bileşen | Gerekenler | Komut |
| --- | --- | --- |
| Windows x64 | .NET 8 SDK, PowerShell | Proje kökünde `./windows/build.ps1` |
| Android | JDK 17, Gradle 8.9, Android SDK 35 | `android` içinde `gradle :app:assembleRelease` |
| Tarayıcı uzantısı | Chrome, Edge veya Brave | `extension` klasörü doğrudan yüklenir |

Windows çıktısı `windows/dist`, APK çıktısı `android/app/build/outputs/apk/release` altındadır. Android’in yt-dlp, FFmpeg ve aria2c paketleri `0.18.1` sürümüne sabitlenmiştir. QuickJS kütüphane paketinde gelir.

## GitHub sürümü

Kaynak ZIP’i ile deploy.bat dosyasını aynı klasöre koyup betiği çalıştır. Git, GitHub oturumu gerektirebilir. Betik main dalına push eder. Yalnızca not içeren commit’lerde mesajına `[skip ci]` ekleyebilirsin.

Actions son yayımlanan v0.x sürümünden bir sonraki numarayı alır. Başlangıç v0.2, ilk yayın v0.3 olur. APK, Windows ve uzantı paketleri başarılı olunca aynı commit etiketlenir ve üç dosya tek release altında yayımlanır. Android versionCode, sürümdeki x değeridir.

Android imzası için KEYSTORE_BASE64, KEYSTORE_PASSWORD, KEY_ALIAS ve KEY_PASSWORD secret’larını tanımla. Eksik imza bilgisi yayını durdurur. APK güncellemelerinde aynı keystore kullanılmalıdır.
