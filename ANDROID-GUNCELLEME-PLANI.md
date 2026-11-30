# Spattube Android güncelleme planı

## Amaç

YTDLnis'in Android arayüz akışını ve kullanıcıya sunduğu özellikleri Spattube için referans almak. Spattube'un marka kimliği, ekranları ve kaynak kodu kendimize ait kalacak. YTDLnis'ten kod, görsel, ikon veya uygulama adı alınmayacak.

Bu inceleme YTDLnis'in GitHub deposu ve resmî rehberlerindeki özelliklere dayanıyor. Terminal, kabuk, özel yt-dlp komutları, komut indirme türü ve komut şablonları kapsam dışıdır.

## Spattube Android'in mevcut başlangıç noktası

- Android 10 ve üstü, ARM tabanlı telefonları hedefliyor.
- YouTube veya başka bir uygulamadaki bağlantı Android paylaşım menüsünden Spattube'a aktarılabiliyor.
- Paylaşım penceresi bağlantı başlığını gösteriyor. Kullanıcı Video/Ses, mevcut çözünürlük ve çıktı biçimini seçebiliyor.
- Video için MP4, MKV ve WebM; ses için MP3, M4A ve Opus seçenekleri var.
- İndirme foreground service üzerinde çalışıyor. Aynı anda iki iş yürütülüyor. Bildirim ilerlemeyi ve iptal düğmesini gösteriyor.
- İndirme başarısız olursa yt-dlp güncellenip işlem bir kez daha deneniyor.
- Videolar İndirilenler/Spattube'a, sesler Müzik/Spattube'a MediaStore üzerinden kaydediliyor.
- Ana ekran şu anda yt-dlp motor sürümü ve elle güncelleme düğmesini gösteriyor. Uygulama içi kuyruk ve indirme geçmişi ekranları henüz yok.
- İndirme servisindeki işler uygulama belleğinde tutuluyor. Kalıcı bir iş kuyruğu ve geçmiş için depolama katmanı eklenmesi gerekiyor.

## Sıradaki güncellemenin önerilen kapsamı

### P0 — Temel uygulama deneyimi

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

### P1 — Günlük kullanımı tamamlayan özellikler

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

### P2 — İsteğe bağlı gelişmiş medya özellikleri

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

## Önerilen ürün akışı

1. Kullanıcı bağlantıyı Spattube'a paylaşır veya Ana Sayfa'ya yapıştırır.
2. Spattube başlık ve format bilgisini yükler, sonra düzenlenebilir indirme kartını açar.
3. Kullanıcı ses/video türünü ve biçimi onaylayıp indirir.
4. İş kalıcı kuyruğa kaydedilir. Kullanıcı ilerlemeyi bildirimden veya Kuyruk ekranından izler.
5. Tamamlanan dosya İndirilenler ekranında açılabilir, paylaşılabilir veya silinebilir.
6. Hata alan indirme yeniden denenebilir. YTDLnis'teki daha büyük toplu indirme ve medya işleme özellikleri bu çekirdek akışın üzerine eklenir.

## Uygulama notları

- YTDLnis'in kullanışlı etkileşim kalıplarını referans al. Spattube için ayrı ekran dili, metin, renk ve simge üret.
- Sıradaki güncellemede önce P0 grubunu tamamla. P1 içinden çoklu bağlantı ve geçmiş aramasını sonraki küçük adımlar olarak ele al. P2 özelliklerini FFmpeg, izin, depolama ve pil kullanımı etkileri netleştikçe seç.
- Kalıcı kuyrukta veritabanı durumunu tek doğruluk kaynağı yap. Foreground bildirimleri, iptal ve yeniden başlatma davranışını bu kayıtlarla eşleştir.
- Android sürümlerine göre bildirim eylemleri, medya dizinleri, pil kısıtlamaları ve zamanlama davranışlarını arayüzden ayrı doğrula.

## İncelenen kaynaklar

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
