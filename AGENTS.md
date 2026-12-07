# Spattube çalışma kuralları

- Arayüzlerde profesyonel, sade ve işlevsel bir tasarım kullan. Gereksiz sloganlar, pazarlama metinleri ve dekoratif içerikler ekleme.
- Kaynak kodunda veya yapılandırmada yaptığın değişiklikleri uygun kontrollerle test et; test sonucunu ve varsa çalıştırılamayan kontrolleri açıkça bildir.
- Kullanıcı açıkça onay vermedikçe deploy, yayınlama veya dağıtım işlemi yapma.

## Sürüm ve teslim

- Ana çalışma klasörü bu depodur. Mevcut çalışmaları koru. Her teslimin etiketi ve sürümü kendi değişiklik kaydında belirtilir.
- Android sürümünü YTDLnis’in GPLv3 kaynaklarından Spattube adıyla türet. Kaynak sürümünü, telif bildirimlerini, lisansları ve değişiklikleri kaydet. Terminal, kabuk, özel komut ve komut şablonu girişlerini kapsam dışında tut.
- Android tamamlandığında Windows uygulamasını ve tarayıcı uzantısını da tamamla. Üç bileşeni kontrol et ve doğrulama sonuçlarını bildir.
- Tamamlanan sürümün değişikliklerini CHANGELOG.md dosyasına yaz. Üç bileşenin kaynaklarını içeren sürüm ZIP’ini ve GitHub push için bu ZIP ile çalışan deploy betiğini birlikte teslim et.
- Derlemeler yalnız GitHub Actions üzerinde yapılır. Kaynak ZIP’i, deploy.cmd ve paketleme tarifleri teslim edilir. Kullanıcının deploy betiğiyle gönderdiği sürüm etiketi GitHub Actions derlemesini ve kararlı yayını başlatır.
- Teslim, yayın onayından ayrı bir adımdır. Push, tag, release veya deploy için kullanıcıdan açık onay gerekir.

- Yerelde derleme yapma. GitHub Actions derlemesini kullanıcı kendi başlatır. Her teslimde kaynak ZIP’i, dosya değişiklik listesi, yapılanlar, doğrulama bekleyen işler ve deploy betiğini ver. Önceki teslim ve yedekleri koru.


## Fazlarda kısa çalışma biçimi

- Başlatma onayı verilen fazın planını, ilgili dosyaları ve gerekli bağımlılıkları incele. Yeni sohbette bu dosya ve SONRAKI-GUNCELLEME.md içindeki güncel faz kaydıyla devam et.
- Ara bildirimleri kısa tut. Karar veya engel varsa ayrıntı ver. Hata incelemesine ilk gerçek hata ve yakınındaki 10–20 satırla başla, gerekirse kapsamı genişlet.
- Her faz sonunda değişen dosyaları, yapılanları, kontrolleri ve açık işleri faz numarasıyla plana kaydet. Sohbette kısa sonuç ver ve sonraki fazın onayını bekle.
- Faz kayıtlarını teslimde tek changelog ve dosya listesinde birleştir. Açık teslim onayı gelene kadar kaynak ZIP’i hazırlama veya paylaşma.
