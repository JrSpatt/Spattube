# Spattube

[English](#english) · [Türkçe](#türkçe)

---

## English

Spattube is a cross-platform video and audio downloader powered by yt-dlp for Windows and Android. Video can be saved as MP4, MKV or WebM at the resolution you choose. Audio can be saved as MP3, M4A or Opus. A browser extension sends the video you are watching to the Windows app.

### Contents

- [Windows app](#windows-app)
- [Playlists](#playlists)
- [Settings](#settings)
- [Speed and the timing log](#speed-and-the-timing-log)
- [Browser extension](#browser-extension)
- [Android app](#android-app)
- [Building and releasing](#building-and-releasing)
- [Troubleshooting](#troubleshooting)
- [Repository layout](#repository-layout)
- [License and credits](#license-and-credits)

### Windows app

1. Extract the Windows x64 ZIP to a folder you will keep, then open `Spattube.exe`. `Spattube.NativeHost.exe` and the `extension` folder must stay next to it.
2. On the first start the app downloads yt-dlp, FFmpeg, ffprobe and Deno. If aria2c is available, the multi-connection option is enabled too. These tools live in `%LOCALAPPDATA%\Spattube\tools`. yt-dlp is installed as its unpacked build in `tools\ytdlp\<version>`, because that build starts in about a third of the time of the single-file `yt-dlp.exe`. If verification fails, setup stops and reports the error.
3. Paste a link and press **İndirme seçenekleri** (Download options). The panel opens inside the window. Choose Video or Audio, the quality and the format, then download.
4. The default folder is `%USERPROFILE%\Downloads\Spattube`. You can change it in Settings with the folder picker.
5. Closing the main window exits the app and saves unfinished downloads so they resume on the next launch. Use the minimize button to keep them running in the background.

While the real list of qualities is still loading, the panel already shows the video thumbnail, title, and channel for supported links. If you have downloaded before, the button reads **Son seçimle indir** (Download with last choice). It starts the download with your last format and uses your last height as the upper limit.

### Playlists

The group header shows the total completed. Each active video has its own row with its position in the selected batch, quality, speed and ETA when reported. Original list positions appear in filenames inside the playlist folder.

- Paste a playlist link. A link such as `watch?v=…&list=…` shows an **Oynatma listesini aç** (Open playlist) button.
- All videos are selected at first. You can clear the selection, select all, or type a range such as `1-5, 8, 12`.
- Choose a format and a quality, then press **Hepsini indir** (Download all) or **Seçili N videoyu indir** (Download N selected). The videos are queued at once without checking each one first. yt-dlp takes the best quality up to your limit.
- If you want to see which videos have the exact quality first, press **Önce kalitelerini kontrol et** (Check qualities first). You can then skip videos that lack that quality or accept a lower one. This takes longer on big lists.
- All videos go into one folder named after the playlist, inside your download folder. Files are named `01 - Title [id].ext`, so they stay in playlist order.
- Expand a playlist to see numbered video rows with quality, speed and ETA. The header shows completed/total. Pause or resume the list, or cancel it separately. Completed videos stay on disk. Partial transfers can resume during the same app session if the source supports it. Individual downloads move into collapsible completed or unsuccessful sections. Playlist entries stay in their group.

### Settings

| Setting | What it does |
| --- | --- |
| Download folder | Where files are saved. Use **Klasör seç…** to pick it. |
| Parallel downloads | How many downloads run at once (restart needed). |
| aria2c | Uses several connections per file when aria2c is available. |
| Update the engine automatically | Updates yt-dlp daily and after a failure. |
| Reuse the resolve for the same video | The download reuses the video information that the options panel already fetched (kept in memory for a few minutes, never saved). Turn it off if a download ever picks an unexpected quality. |
| Ask for options when downloading from the extension | When off, links from the extension download at once with the automatic choice (format and height) below it. |
| Show the “İndir” button next to the video | Turns the page button of the extension on or off. |
| Button position | Top right, top left, bottom right or bottom left. |
| Timing log | Shows the time of each step of the last downloads. |

### Speed and the timing log

A download has three parts: starting yt-dlp, resolving media metadata from the source site, and transferring the data. Spattube shortens the first two:

- The options panel resolves the video once. The download reuses that result when it starts within three minutes, so yt-dlp does not repeat the same work. If the saved result no longer works, the download starts again from the link on its own.
- yt-dlp runs as the unpacked build, which starts much faster than the single-file build. It cannot update itself, so Spattube does it: it downloads the new version, checks its SHA-256 against the checksum file of the release, runs it once, and only then switches to it. The old version is removed at the next start.
- The engine version is remembered until `yt-dlp.exe` changes, so it is not started just to read the version.
- For audio, M4A and Opus choose a source that already has that codec, so the file is copied instead of re-encoded. MP3 always needs a conversion.

Open **Settings → Tanılama (aşama süreleri)** to see what each step cost, for example `resolve`, `extract` (reused or fresh), `first-byte` and `download-total`. The log lives in memory only and is empty after a restart. If something feels slow, press **Yenile** (Refresh) and share those lines.

### Browser extension

When a stream is detected through partial responses, choose the page download option. Spattube sends the page URL so individual byte ranges are not saved as complete videos.

1. In the Windows app open **Settings → Tarayıcı uzantısı**, pick the browser and press **Uzantıyı kur** (Install the extension).
2. In Chrome, Edge or Brave, copy the extensions address from the guide, open it in a new tab, turn on **Developer mode**, press **Load unpacked** and paste the extension folder path from the guide. In Firefox, pick the Mozilla-signed XPI file on the **Add-ons** page.
3. On supported video pages, **İndir** appears outside the selected corner of the player, using free space around compact/vertical players. If space is insufficient, use the extension menu. Select **×** to hide the button for the current video.
4. With the button off you can still download: click the Spattube icon in the browser toolbar and press **Bu sekmedeki videoyu indir** (Download the video in this tab). The same list shows other media found on the page. The right-click menu **Spattube ile indir** works on pages and links too.

After the Windows app updates, the installed extension is refreshed in the same folder. Press **Reload** on the browser's extensions page. The extension ID is fixed as `oggngalfghgneejcannaiclbcmlcjach` and the Native Messaging name is `com.spattube.host`. Extra network media detection is optional and asks for browser permission first. After you change the button settings in the Windows app, the page applies them within a few seconds or when you return to the tab.

### Android app

In a download failure notification, open **Logs** for the failed stage and recorded details, or **Configure download** to choose a format and requeue the same failed item. Detailed logging must have been enabled before the attempt to show the full recorded output.

Android 10 or newer on 64-bit ARM (ARM64) devices. Open **Download** to paste a media link or enter a video search query. Tap a result to choose video or audio, the quality and the output format. A video resolution is an upper limit. If the source has no eligible stream, the request can fail. Fixed audio choices target 64, 128 or 192 kbps and can require encoding. Choose Best to avoid requesting a fixed bitrate.

**Queue** shows active, waiting, failed and cancelled downloads. **Library** opens, shares or removes downloaded files. The compact bottom bar follows the horizontal swipe. The gear opens settings. Additional download preferences and developer controls are collapsed. System, light, dark and high contrast themes are available. Audio and video share the Downloads/Spattube folder. Resetting Spattube preferences does not erase media or history.

Normal sharing opens the format picker when Quick download is off. The separate immediate-download share action, when enabled, intentionally skips it. Home screen shortcuts and notifications open Spattube. The old YTDLnis screens have been removed from the active Android module. The existing application ID, Room schema and upstream license notices are preserved.

### Building and releasing

Extract the full ZIP into an empty folder and run **deploy.cmd** with no arguments. It checks the manifest and remote conflicts first. Only your confirmation sends the patch and tag to GitHub. GitHub Actions handles all builds. A conflict stops deployment. Keep the existing baseline.

Extract the source ZIP and open CMD in the folder. You need Git for Windows and write access to the repository.

~~~cmd
deploy.cmd "https://github.com/JrSpatt/Spattube.git" "v2.6.1.1" --dry-run
deploy.cmd "https://github.com/JrSpatt/Spattube.git" "v2.6.1.1"
~~~

The first command checks the source summary, file hashes and remote conflicts. The second sends the changes and the version tag to `main` in one Git operation. The tag starts GitHub Actions. When the Android APK, the Windows x64 ZIP, the Windows installer and the browser ZIPs are ready, the release appears under **Releases**. The version number inside the apps and the extension comes from the tag (`v2.6.1.1` becomes `2.6`). Choose a tag that is not used yet.

The ZIP also contains `deploy.cmd`. It runs the dry run, asks you to confirm and then sends the release.

Android uses the ID `com.spatt.spattube`. APK signing needs the secrets `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS` and `KEY_PASSWORD`. When the old and the new APK are signed with the same key, Android updates the existing install.

- The Windows installer uses Inno Setup 6. It installs for the current user, registers the helper and opens the extension page of the browser you picked. A later version with the same AppId updates it. Uninstall removes the Native Messaging records of that install and leaves your downloads alone.
- For Windows Authenticode signing, give `windows/installer/build.ps1` the thumbprint of a certificate in the Windows store. GitHub Actions signs the app, NativeHost and the installer when `WINDOWS_PFX_BASE64` and `WINDOWS_PFX_PASSWORD` are both set. Without them the Windows output is unsigned.
- `packaging/extension.ps1` builds ZIPs for Chromium and Firefox. A CRX needs a PEM that matches the fixed Chromium ID and a Chromium executable. Store releases depend on your store account. If a store gives a different ID, update the Native Messaging allow list too.
- For a Mozilla-signed XPI run `packaging/extension.ps1` with the Firefox and Xpi options. It needs `WEB_EXT_API_KEY` and `WEB_EXT_API_SECRET`.

### Troubleshooting

- **The extension cannot reach the app.** Press **Uzantıyı kur** again in Settings, then reload the extension. Keep `Spattube.NativeHost.exe` next to `Spattube.exe`.
- **A download starts slowly.** Look at the timing log. A high `resolve` or `extract` time is remote extraction work done by yt-dlp. A high time before the first line points to starting the tools.
- **A quality was not what you picked.** Turn off “reuse the resolve” in Settings and try again. Send the timing log lines if it still happens.
- **A download fails after a site change.** Press **Motoru şimdi güncelle** (Update the engine now).

### Repository layout

- `android/` — the Android app.
- `windows/` — the Windows app (`Spattube.Core`, `Spattube.App`, `Spattube.NativeHost`) and the installer.
- `extension/` — the browser extension.
- `packaging/` — deploy and extension packaging scripts.
- `source-manifest.json` — the list of source files with SHA-256 hashes that `deploy.cmd` checks.
- `CHANGELOG.md` and `ROADMAP.md` — what changed and what is planned.

### License and credits

The Android app is based on [YTDLnis](https://github.com/deniscerri/ytdlnis) and is distributed under the GPLv3. Downloads use [yt-dlp](https://github.com/yt-dlp/yt-dlp), FFmpeg and Deno. Use Spattube only for content you have the right to download.

---

## Türkçe

Spattube, Windows ve Android için yt-dlp tabanlı, çok platformlu bir video ve ses indiricisidir. Videoyu seçtiğin çözünürlükte MP4, MKV veya WebM olarak kaydedebilirsin. Ses MP3, M4A veya Opus olarak kaydedilir. Tarayıcı uzantısı izlediğin videoyu Windows uygulamasına gönderir.

### İçindekiler

- [Windows uygulaması](#windows-uygulaması)
- [Oynatma listeleri](#oynatma-listeleri)
- [Ayarlar](#ayarlar)
- [Hız ve tanılama günlüğü](#hız-ve-tanılama-günlüğü)
- [Tarayıcı uzantısı](#tarayıcı-uzantısı)
- [Android uygulaması](#android-uygulaması)
- [Derleme ve yayın](#derleme-ve-yayın)
- [Sorun giderme](#sorun-giderme)
- [Depo yapısı](#depo-yapısı)
- [Lisans ve atıf](#lisans-ve-atıf)

### Windows uygulaması

1. Windows x64 ZIP paketini kalıcı bir klasöre çıkar ve `Spattube.exe` dosyasını aç. `Spattube.NativeHost.exe` ve `extension` klasörü uygulamanın yanında kalmalı.
2. İlk açılışta yt-dlp, FFmpeg, ffprobe ve Deno indirilir. aria2c kullanılabiliyorsa çoklu bağlantı seçeneği de etkinleşir. Araçlar `%LOCALAPPDATA%\Spattube\tools` altında tutulur. yt-dlp, tek dosyalı `yt-dlp.exe` yerine paketlenmemiş sürümüyle `tools\ytdlp\<sürüm>` klasörüne kurulur, çünkü bu sürüm yaklaşık üçte biri sürede başlar. Doğrulama başarısızsa kurulum durur ve hata gösterilir.
3. Bağlantıyı yapıştırıp **İndirme seçenekleri** düğmesine bas. Panel pencerenin içinde açılır. Video veya Ses, kalite ve biçimi seçip indir.
4. Varsayılan klasör `%USERPROFILE%\Downloads\Spattube`. Ayarlar’daki klasör seçiciyle değiştirebilirsin.
5. Ana penceredeki kapat düğmesi uygulamadan çıkar ve yarım kalan indirmeleri bir sonraki açılışta devam etmek üzere kaydeder. İndirmelerin arka planda sürmesi için küçült düğmesini kullan.

Gerçek kalite listesi yüklenirken panel desteklenen bağlantılarda küçük resmi, başlığı ve kanal adını hemen gösterir. Daha önce indirme yaptıysan düğme **Son seçimle indir** olur. Bu düğme son biçimini kullanır ve son yüksekliği üst sınır sayar.

### Oynatma listeleri

Grup başlığı tamamlanan sayıyı gösterir. Paralel inen her videonun seçimdeki sırası, kalite, hız ve bildirildiğinde kalan süresi ayrı satırdadır. Liste klasöründeki dosya adlarında özgün liste sırası korunur.

- Bir oynatma listesi bağlantısı yapıştır. `watch?v=…&list=…` gibi bir bağlantıda **Oynatma listesini aç** düğmesi çıkar.
- Başta tüm videolar seçilidir. Seçimi temizleyebilir, tümünü seçebilir veya `1-5, 8, 12` gibi bir aralık yazabilirsin.
- Biçimi ve kaliteyi seçip **Hepsini indir** ya da **Seçili N videoyu indir** düğmesine bas. Videolar tek tek kontrol edilmeden hemen kuyruğa girer. yt-dlp, seçtiğin sınıra kadar en iyi kaliteyi alır.
- Hangi videolarda tam o kalitenin bulunduğunu önce görmek istersen **Önce kalitelerini kontrol et** düğmesine bas. Sonra o kalitesi olmayan videoları atlayabilir ya da daha düşük kaliteyi kabul edebilirsin. Büyük listelerde bu daha uzun sürer.
- Tüm videolar, indirme klasörünün içinde liste adını taşıyan tek bir klasöre kaydedilir. Dosyalar `01 - Başlık [id].uzantı` biçiminde adlanır, böylece liste sırası korunur.
- Listeyi açarak her videonun sırasını, kalitesini, hızını ve kalan süreyi görebilirsin. Başlık tamamlanan/toplam sayısını gösterir. Listeyi duraklatıp sürdürebilir veya ayrı düğmeyle iptal edebilirsin. Tamamlanan dosyalar korunur. Kaynak destekliyorsa yarım aktarım aynı oturumda devam eder. Tekil işler Tamamlandı ve İndirilemedi bölümlerinde, liste öğeleri kendi grubunda kalır.

### Ayarlar

| Ayar | Ne yapar |
| --- | --- |
| İndirme klasörü | Dosyaların kaydedildiği yer. **Klasör seç…** ile seçilir. |
| Aynı anda indirme | Aynı anda kaç indirme çalışacağı (yeniden başlatma gerekir). |
| aria2c | aria2c varsa dosya başına birden çok bağlantı kullanır. |
| Motoru otomatik güncelle | yt-dlp’yi günde bir ve hata sonrası günceller. |
| Aynı video için çözümlemeyi yeniden kullan | İndirme, seçenek panelinin zaten aldığı video bilgisini kullanır (birkaç dakika bellekte tutulur, hiçbir yere kaydedilmez). Bir indirme beklenmedik kalite seçerse kapat. |
| Uzantıdan indirirken seçenekleri sor | Kapalıyken uzantıdan gelen bağlantılar, altındaki otomatik tercihle (biçim ve yükseklik) hemen iner. |
| Videonun yanında “İndir” düğmesini göster | Uzantının sayfa düğmesini açar veya kapatır. |
| Düğme konumu | Sağ üst, sol üst, sağ alt veya sol alt. |
| Tanılama | Son indirmelerin her adımının süresini gösterir. |

### Hız ve tanılama günlüğü

Bir indirme üç parçadan oluşur: yt-dlp’yi başlatmak, kaynak siteden medya bilgisini çözümlemek ve veriyi aktarmak. Spattube ilk ikisini kısaltır:

- Seçenek paneli videoyu bir kez çözümler. İndirme üç dakika içinde başlarsa bu sonucu kullanır, yani yt-dlp aynı işi tekrar yapmaz. Kaydedilen sonuç artık çalışmazsa indirme kendiliğinden bağlantıdan yeniden başlar.
- yt-dlp paketlenmemiş sürümüyle çalışır ve tek dosyalı sürümden çok daha hızlı başlar. Kendini güncelleyemediği için güncellemeyi Spattube yapar: yeni sürümü indirir, sürümün sağlama dosyasındaki SHA-256 ile karşılaştırır, bir kez çalıştırıp dener ve ancak ondan sonra ona geçer. Eski sürüm sonraki açılışta silinir.
- Motor sürümü, `yt-dlp.exe` değişene kadar hatırlanır. Sürümü okumak için yt-dlp’yi her seferinde başlatmaz.
- Ses için M4A ve Opus, zaten o kodeğe sahip bir kaynağı seçer. Dosya yeniden kodlanmak yerine kopyalanır. MP3 her zaman dönüştürme gerektirir.

**Ayarlar → Tanılama (aşama süreleri)** bölümü her adımın ne kadar sürdüğünü gösterir: `resolve`, `extract` (yeniden kullanıldı veya yeni), `first-byte` ve `download-total`. Günlük yalnız bellekte durur, yeniden başlatınca boşalır. Bir şey yavaş gelirse **Yenile**’ye basıp bu satırları paylaş.

### Tarayıcı uzantısı

Kısmi medya yanıtı algılandığında sayfadan indir seçeneğini kullan. Eklenti sayfanın bağlantısını gönderir. Bayt aralıkları tam video gibi kaydedilmez.

1. Windows uygulamasında **Ayarlar → Tarayıcı uzantısı** bölümünden tarayıcıyı seç ve **Uzantıyı kur** düğmesine bas.
2. Chrome, Edge veya Brave’de rehberdeki uzantılar adresini kopyalayıp yeni sekmede aç, **Geliştirici modu**nu aç, **Paketlenmemiş öğe yükle** düğmesine bas ve rehberdeki uzantı klasörünün yolunu yapıştır. Firefox’ta **Eklentiler** sayfasından Mozilla imzalı XPI dosyasını seç.
3. Desteklenen video sayfalarında **İndir** düğmesi oynatıcının seçilen köşesinin dışında, dikey oynatıcılarda ise çevredeki boş alanda görünür. Yer yoksa uzantı menüsünü kullan. **×** düğmeyi o video için gizler.
4. Düğme kapalıyken de indirebilirsin: tarayıcı araç çubuğundaki Spattube simgesine tıkla ve **Bu sekmedeki videoyu indir** düğmesine bas. Aynı listede sayfada bulunan diğer medya da görünür. Sağ tık menüsündeki **Spattube ile indir** sayfalarda ve bağlantılarda da çalışır.

Windows uygulaması güncellenince yüklü uzantı aynı klasörde yenilenir. Tarayıcının uzantılar sayfasında **Yenile**’ye bas. Uzantı kimliği `oggngalfghgneejcannaiclbcmlcjach`, Native Messaging adı `com.spattube.host` olarak sabittir. Ek ağ medya algılaması isteğe bağlıdır ve önce tarayıcı izni ister. Düğme ayarlarını Windows uygulamasında değiştirince sayfa bunu birkaç saniye içinde veya sekmeye döndüğünde uygular.

### Android uygulaması

Hata bildirimindeki **Günlükler** ilgili aşamayı ve varsa kaydı gösterir. **İndirmeyi ayarla** ile biçimi seçip aynı hatalı işi tekrar sıraya alabilirsin. Ayrıntılı çıktı için günlük kaydı denemeden önce açılmış olmalı.

64-bit ARM (ARM64) cihazlarda Android 10 ve üzeri desteklenir. **İndir** sekmesine bir medya bağlantısı yapıştır veya video aramak için başlık yaz. Sonuca dokunduğunda tür, kalite ve biçim seçilir. Video çözünürlüğü üst sınırdır. Uygun akış yoksa indirme hata verebilir. 64, 128 ve 192 kbps ses seçenekleri hedef bit hızıdır ve kodlama gerektirebilir. En iyi seçeneği sabit bir bit hızı dayatmaz.

**Kuyruk** çalışan, bekleyen, hatalı ve iptal edilen indirmeleri gösterir. **Kitaplık** ile dosyaları açabilir, paylaşabilir ve silebilirsin. Alt çubuk yatay kaydırmayı izler. Dişli simgesi ayarları açar. Ek indirme tercihleri ve geliştirici seçenekleri başlangıçta kapalı bölümlerdedir. Tema seçenekleri Sistem, Açık, Koyu ve Yüksek kontrasttır. Ses ve video aynı İndirilenler/Spattube klasörüne kaydedilir. Tercihleri sıfırlamak geçmişi veya dosyaları silmez.

Hızlı indirme kapalıyken normal paylaşım biçim penceresini açar. Ayrıca etkinleştirilen hemen indir eylemi bu pencereyi atlar. Ana ekran kısayolları ve bildirimler Spattube’u açar. Etkin Android modülünden eski YTDLnis ekranları kaldırılmıştır. Uygulama kimliği, Room şeması, kaynak atıfları ve lisans dosyaları korunmuştur.

### Derleme ve yayın

ZIP’in tamamını boş bir klasöre çıkarıp **deploy.cmd** dosyasını parametresiz çalıştır. Önce manifest ve uzak depo çakışmaları denetlenir. Yalnızca onayınla değişiklik ve etiket GitHub’a gönderilir. Derlemeleri GitHub Actions yapar. Çakışma olursa işlem durur. Taban commit’ini değiştirme.

Kaynak ZIP’ini çıkar ve klasörde CMD aç. Git for Windows ve depoya yazma yetkisi gerekir.

~~~cmd
deploy.cmd "https://github.com/JrSpatt/Spattube.git" "v2.6.1.1" --dry-run
deploy.cmd "https://github.com/JrSpatt/Spattube.git" "v2.6.1.1"
~~~

İlk komut kaynak özetini, dosya hashlerini ve uzak çakışmaları denetler. İkinci komut değişiklikleri ve sürüm etiketini tek Git işlemiyle `main` dalına gönderir. Etiket GitHub Actions’ı başlatır. Android APK, Windows x64 ZIP, Windows kurulum EXE’si ve tarayıcı ZIP’leri hazır olunca yayın **Releases** altında görünür. Uygulamaların ve uzantının içindeki sürüm numarası etiketten gelir (`v2.6.1.1` → `2.6`). Daha önce kullanılmamış bir etiket seç.

ZIP içinde `deploy.cmd` de var. Kuru denemeyi yapar, onay ister ve sonra yayını gönderir.

Android `com.spatt.spattube` kimliğiyle dağıtılır. APK imzası için `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS` ve `KEY_PASSWORD` gerekir. Eski ve yeni APK aynı anahtarla imzalandığında Android mevcut kurulumun üzerine günceller.

- Windows kurulum tarifi Inno Setup 6 kullanır. Yerel kullanıcıya kurar, yardımcı bileşeni kaydeder ve seçtiğin tarayıcının eklenti sayfasını açar. Aynı AppId ile sonraki sürüm günceller. Kaldırma, o kuruluma ait Native Messaging kayıtlarını siler ve indirdiğin dosyalara dokunmaz.
- Windows Authenticode imzası için `windows/installer/build.ps1` betiğine Windows sertifika deposundaki bir sertifikanın parmak izini ver. `WINDOWS_PFX_BASE64` ve `WINDOWS_PFX_PASSWORD` birlikte verilirse GitHub Actions uygulamayı, NativeHost’u ve kurulum paketini imzalar. Verilmezse Windows çıktısı imzasızdır.
- `packaging/extension.ps1` Chromium ve Firefox için ZIP hazırlar. CRX için sabit Chromium kimliğiyle eşleşen bir PEM ve Chromium yürütülebilir dosyası gerekir. Mağaza yayını mağaza hesabına bağlıdır. Mağaza farklı bir kimlik verirse Native Messaging izin listesini de güncelle.
- Mozilla imzalı XPI için `packaging/extension.ps1` betiğini Firefox ve Xpi seçenekleriyle çalıştır. `WEB_EXT_API_KEY` ve `WEB_EXT_API_SECRET` gerekir.

### Sorun giderme

- **Uzantı uygulamaya ulaşamıyor.** Ayarlar’da **Uzantıyı kur** düğmesine tekrar bas, sonra uzantıyı yenile. `Spattube.NativeHost.exe` dosyası `Spattube.exe` ile aynı klasörde kalmalı.
- **İndirme yavaş başlıyor.** Tanılama günlüğüne bak. Yüksek `resolve` veya `extract` süresi, yt-dlp’nin kaynak sitede yaptığı çözümleme işidir. İlk satırdan önce geçen uzun süre araçların başlatılmasına işaret eder.
- **Seçtiğim kalite gelmedi.** Ayarlar’da “çözümlemeyi yeniden kullan” seçeneğini kapatıp tekrar dene. Yine olursa tanılama satırlarını paylaş.
- **Kaynak site değişince indirme hata veriyor.** **Motoru şimdi güncelle** düğmesine bas.

### Depo yapısı

- `android/` — Android uygulaması.
- `windows/` — Windows uygulaması (`Spattube.Core`, `Spattube.App`, `Spattube.NativeHost`) ve kurulum paketi.
- `extension/` — tarayıcı uzantısı.
- `packaging/` — deploy ve uzantı paketleme betikleri.
- `source-manifest.json` — `deploy.cmd`’nin denetlediği, SHA-256 hashli kaynak dosya listesi.
- `CHANGELOG.md` ve `ROADMAP.md` — neyin değiştiği ve nelerin planlandığı.

### Lisans ve atıf

Android uygulaması [YTDLnis](https://github.com/deniscerri/ytdlnis) tabanlıdır ve GPLv3 ile dağıtılır. İndirmeler [yt-dlp](https://github.com/yt-dlp/yt-dlp), FFmpeg ve Deno ile yapılır. Spattube’u yalnız indirme hakkın olan içerikler için kullan.
