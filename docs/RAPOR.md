# BIL 002 Dönem Projesi Test Raporu

| Kapak bilgisi | Değer |
| --- | --- |
| Öğrenci adı | Kemal Berkay Aydın |
| Öğrenci numarası | 24010903030 |
| Son güncelleme | 16 Aralık 2026 |
| Kısım 1 reposu | [https://github.com/berkayaydin246-lang/bil002-bankaccount-24010903030](https://github.com/berkayaydin246-lang/bil002-bankaccount-24010903030) |
| Kısım 2 reposu | [https://github.com/berkayaydin246-lang/bil002-prosettings-ui-24010903030](https://github.com/berkayaydin246-lang/bil002-prosettings-ui-24010903030) |
| Teslim | 18 Aralık 2026 Cuma, BYS |

## Kısım 1 — BankAccount API testleri

### 1. Statik test sonuçları

30 Kasım 2026’da şablonun `e187dc0c940a835ee00655814ab87d447e6f3cf4` commit’i üzerinde başlangıç ölçümü yapıldı. Maven 3.9.16, Eclipse Temurin JDK 17.0.21.1+2 ile çalıştı. Proje Spring Boot 3.3.4 kullanıyor. Spring Boot’un yönettiği H2 sürümü 2.2.224, Cucumber sürümü 7.18.1 ve JaCoCo sürümü 0.8.12.

| Komut | Kapsam | Sonuç |
| --- | --- | --- |
| `mvn checkstyle:check` | `checkstyle.xml` kurallarıyla 22 üretim kaynak dosyası. Maven eklentisi 3.4.0, Checkstyle 10.17.0. | 0 ihlal, başarılı derleme |

8 Aralık’taki son koşumda Checkstyle 10.17.0, hesap özeti DTO’su dahil 23 üretim dosyasını taradı ve 0 ihlal bildirdi. POM’daki `includeTestSourceDirectory=false` ayarı nedeniyle sayı üretim kaynaklarına ait. PDF s. 31’deki statik araç satırı Checkstyle’ın gerçek çıktısıyla dolduruldu. Kaynak incelemesinden elde edilen bulgular ve bunların deneysel doğrulamaları aşağıdadır. [Checkstyle ve Maven kanıtı](test-kanitlari/maven-son-kosum.json)

| Araç / teknik | Dosya ve konum | Kural veya bulgu | Önem | Doğrulama |
| --- | --- | --- | --- | --- |
| Checkstyle | `src/main/java`, 23 dosya | `checkstyle.xml` kurallarında 0 ihlal | — | Son koşum, çıkış 0 |
| Kaynak incelemesi | `AccountService.java`, 86–88 ve 114–128 | Okunan bakiyeden mutlak yeni bakiye yazılıyor | Kritik | H-15’in bakiye farkı JMeter ve işlem geçmişiyle gözlendi. Yazma sırası kaynakla uyumlu bir açıklama olarak değerlendirildi. |
| Kaynak incelemesi | `AccountService.java`, 114–128 | Kaynak ve hedef aktarım yönü sırasıyla güncelleniyor | Orta | H-16’nın kilitlenme nedeni yerel H2 mesajıyla doğrulandı. |

### 2. Kara kutu test vakaları

Tasarımın dayanağı ödev PDF’sinin Gereksinimler bölümü (s. 11–18) ve API Referansı (s. 19–22). Beklenen davranışlar Aşama 1’deki sözleşmeden alındı. JUnit 5 ve MockMvc ile yerel H2 verisi üzerinde HTTP yanıtları, hesap bilgileri ve işlem geçmişi doğrulandı.

Uygulama öncesi incelemede aynı işlemi tekrarlayan iskelet metotları birleştirildi. Karar tabloları ortak sınır vakalarına atıf yapar. `a`, `b` ve `c` ekleri tek tasarım vakasının farklı JUnit girdilerini gösterir. Her girdi taze hesap veya boş veriyle kurulur. Etiket yalnızca doğrulanmış hataların bulunduğu metotlara verildi.

| Teknik | Tasarlanan vaka | Geçti | Başarısız | Ertelendi |
| --- | ---: | ---: | ---: | ---: |
| Denklik sınıfı bölümleme | 49 | 37 | 12 | 0 |
| Sınır değer analizi | 36 | 20 | 16 | 0 |
| Karar tablosu | 12 | 7 | 5 | 0 |
| Durum geçişi | 11 | 8 | 3 | 0 |
| **Toplam** | **108** | **72** | **36** | **0** |

Tablo Aşama 1’deki 108 tasarım kimliğinin güncel sonucunu gösterir. Bunların 107’si kara kutu grubunda 115 kez çalıştırıldı. Kara kutu grubunun 80 çalıştırması geçti ve 35’i uygulama hatalarını gösterdi. EP-31, kısmi çekim ve kalan bakiyenin transferiyle hazırlanıp kapatma sonrası geçmişi doğruladı. H-05 tam bakiye çekimi kontrolleri BVA-20 ve EP-49 ile sürüyor. EP-47 beyaz kutu grubunda çalıştırıldı ve H-13’ü yakaladı.

**Kurulum ve doğrulama.** Tüm bakiyeler TL cinsinden. Her vaka, parametreli vakalarda her veri satırı dahil, taze hesaplar ve kendi işlem geçmişiyle başlar. Hesap numarası oluşturma yanıtından alınır. `Yok` girdisi, izole veri kümesinde bulunmadığı doğrulanmış, geçerli biçimde bir hesap numarasıdır. A ve B transferin kaynak ve hedef hesabı, `STD` ve `PRE` sırasıyla `STANDARD` ve `PREMIUM`. Durum belirtilmeyen hesap `ACTIVE`, tür belirtilmeyen hesap `STANDARD`. `Eski bakiye` işlemden önceki bakiyeyi ifade eder.

**Başarı ve ret kontrolleri.** HTTP kodları API’de gözlenecek beklenen sonuçları gösterir. Sayısal para alanlarında en fazla 0,001 TL tolerans kullanılır. Her `SUCCESS` veya `FAILED` kaydı için hesaba aidiyet, tip, tutar, durum, `balanceAfter` ve zaman damgası kontrol edilir. Sayısal yatırma ve çekme iş kuralından reddedildiğinde ilgili hesaba bir `FAILED` kaydı eklenir ve `balanceAfter` eski bakiyedir. Retlerde var olan ilgili hesapların bakiyesi ve durumu yeniden sorgulanır. Transfer reddinde iki mevcut hesabın bakiyesi ve durumu korunur ve yeni `SUCCESS` transfer kaydı bulunmaz. Hata yanıtlarında HTTP kodu ile gövdedeki `status`, `application/json` ve `timestamp`, `error`, `message`, `path` alanları kontrol edilir. `path` istek yoluyla eşleşir.

#### 2.1 Denklik sınıfı bölümleme (EP)

Aynı kurala tabi girdilerden temsilci seçilir. Örneğin `null`, boş ve yalnız boşluk içeren adlar farklı giriş biçimleridir ve her biri 400 dönmelidir. Hesap türü, varlık, durum ve istek gövdesi sınıfları ayrı ayrı denenir. İki gereksinimi bir arada ihlal eden girişlerde kod önceliği, belgede tanımlandığı ölçüde doğrulanabilir.

| Test ID | Gereksinim | Başlangıç | Girdi ve işlem | Beklenen | JUnit test metodu | Gerçekleşen | Sonuç |
| --- | --- | --- | --- | --- | --- | --- | --- |
| EP-01 | R-1.1, R-1.2, R-1.4–R-1.7, R-9.4, G-3 | İzole veri | `Ayşe Yılmaz`, STD, 1.000 ile hesap aç, geçmişi sorgula | 201, sahip ve tür eşleşir, 1.000 ve ACTIVE, `^[1-9][0-9]{9}$`, geçmiş 200 ve `[]`. Kimlik sayısal, oluşturma/güncelleme zamanları okunabilir | `AccountServiceBlackBoxTest.gecerliHesapAcilir` | 201 ve ACTIVE. Bakiye 1.000 TL, numara biçimi geçerli, geçmiş boş. | Geçti |
| EP-02 | R-1.2, R-1.4, R-1.6, G-1, G-2 | İzole veri | `Deniz Kaya`, PRE, 100,25 ile hesap aç | 201, PRE ve ACTIVE, bakiye 100,25 | `AccountServiceBlackBoxTest.gecerliHesapAcilir` | Beklenen doğrulamalar geçti. | Geçti |
| EP-03 | R-1.1, §7 | Geçerli STD ve başlangıç bakiyesi 100 | `ownerName=null` ile hesap aç | 400, hesap listesine yeni kayıt eklenmez | `AccountServiceBlackBoxTest.gecersizHesapAcmaReddedilir` | Beklenen doğrulamalar geçti. | Geçti |
| EP-04 | R-1.1, §7 | EP-03 koşulları | `ownerName=""` ile hesap aç | 400, yeni hesap yok | `AccountServiceBlackBoxTest.gecersizHesapAcmaReddedilir` | Beklenen doğrulamalar geçti. | Geçti |
| EP-05 | R-1.1, §7 | EP-03 koşulları | `ownerName="   "` ile hesap aç | 400, yeni hesap yok | `AccountServiceBlackBoxTest.gecersizHesapAcmaReddedilir` | Beklenen doğrulamalar geçti. | Geçti |
| EP-06 | R-1.2, §7 | Geçerli sahip, bakiye 100 | `accountType="VIP"` ile hesap aç | 400, yeni hesap yok | `AccountServiceBlackBoxTest.gecersizHesapAcmaReddedilir` | Beklenen doğrulamalar geçti. | Geçti |
| EP-07 | R-1.2, §7 | EP-06 koşulları | `accountType="standard"` ile hesap aç | 400, yeni hesap yok | `AccountServiceBlackBoxTest.gecersizHesapAcmaReddedilir` | Beklenen doğrulamalar geçti. | Geçti |
| EP-08 | R-1.2, §7 | EP-06 koşulları | `accountType=null` ile hesap aç | 400, yeni hesap yok | `AccountServiceBlackBoxTest.gecersizHesapAcmaReddedilir` | Beklenen doğrulamalar geçti. | Geçti |
| EP-09 | R-1.2, §7 | EP-06 koşulları | `accountType="STANDARD "` ile hesap aç | 400, yeni hesap yok | `AccountServiceBlackBoxTest.gecersizHesapAcmaReddedilir` | Beklenen doğrulamalar geçti. | Geçti |
| EP-10 | R-1.3, R-1.6 | Geçerli sahip ve STD | `initialBalance=null` ile hesap aç | 201, bakiye 0, ACTIVE | `AccountServiceBlackBoxTest.baslangicBakiyesiVerilmezseSifirdir` | Beklenen doğrulamalar geçti. | Geçti |
| EP-11 | R-1.3, R-1.6, API | Geçerli sahip ve STD | `initialBalance` alanını göndermeden hesap aç | 201, bakiye 0, ACTIVE | `AccountServiceBlackBoxTest.baslangicBakiyesiVerilmezseSifirdir` | Beklenen doğrulamalar geçti. | Geçti |
| EP-12 | R-1.5, R-10.1 | İzole veri | Aynı sahibin aynı tür ve bakiyeyle art arda üç hesabını aç, her birini numarasıyla sorgula | Üç 201, biçime uyan üç farklı numara, her numara ile doğru hesap 200 döner | `AccountServiceBlackBoxTest.ardisikAcilanHesapNumaralariBenzersizdir` | Beklenen doğrulamalar geçti. | Geçti |
| EP-13 | R-1.5, R-10.1 | İzole yerel ortam, dört bağımsız geçerli istek | Dört hesap açma isteğini eşzamanlı başlat, dönen numaralarla hesapları sorgula | Dört 201, biçime uyan dört farklı numara, her hesap kendi sahibiyle 200 döner | `AccountServiceBlackBoxTest.eszamanliAcilanHesapNumaralariBenzersizdir` | Dört 201, dört ayrı hesap numarası ve her hesap için doğru sahip. | Geçti |
| EP-14 | R-2.1, §6–7 | Hesap yok | 100 yatır | 404, yeni hesap oluşmaz | `MoneyMovementBlackBoxTest.olmayanHesaptaParaIslemiReddedilir` | Beklenen doğrulamalar geçti. | Geçti |
| EP-15 | R-3.1, §6–7 | Hesap yok | 100 çek | 404, yeni hesap oluşmaz | `MoneyMovementBlackBoxTest.olmayanHesaptaParaIslemiReddedilir` | Beklenen doğrulamalar geçti. | Geçti |
| EP-16 | R-2.3, R-2.7, G-4, §4.3 | FROZEN, 1.000 | 100 yatır | 409, 1.000 ve FROZEN kalır, `DEPOSIT/FAILED` 100 | `MoneyMovementBlackBoxTest.reddedilenSayisalIslemBakiyeyiKorurVeKaydaGecer` | 409 döndü ve bakiye/durum korundu. FAILED yatırma kaydı yoktu. | Başarısız (H-09) |
| EP-17 | R-2.3, R-2.7, G-4, §4.3 | CLOSED, 0 | 100 yatır | 409, 0 ve CLOSED kalır, `DEPOSIT/FAILED` 100 | `MoneyMovementBlackBoxTest.reddedilenSayisalIslemBakiyeyiKorurVeKaydaGecer` | 409 döndü ve bakiye/durum korundu. FAILED yatırma kaydı yoktu. | Başarısız (H-09) |
| EP-18 | R-3.3, R-3.8, G-4, §4.3 | FROZEN, 1.000 | 100 çek | 409, 1.000 ve FROZEN kalır, `WITHDRAWAL/FAILED` 100 | `MoneyMovementBlackBoxTest.reddedilenSayisalIslemBakiyeyiKorurVeKaydaGecer` | 200 döndü. FROZEN hesapta bakiye 1.000’den 900 TL’ye indi ve SUCCESS çekim kaydı oluştu. | Başarısız (H-07) |
| EP-19 | R-3.3, R-3.8, G-4, §4.3 | CLOSED, 0 | 100 çek | Ret, 0 ve CLOSED kalır, `WITHDRAWAL/FAILED` 100. API durum kuralı için 409, bakiye kuralı için 422 tanımlar. Bu birlikte ihlalde öncelik açık bırakılır. | `MoneyMovementBlackBoxTest.reddedilenSayisalIslemBakiyeyiKorurVeKaydaGecer` | İstek reddedildi ve hesap korundu. FAILED çekim kaydı yoktu. | Başarısız (H-09) |
| EP-20 | R-8.1, G-4, §4.3 | FROZEN, 1.000 | Faiz uygula | 409, 1.000 ve FROZEN kalır, yeni `INTEREST/SUCCESS` yok | `InterestHistoryBlackBoxTest.aktifOlmayanHesabaFaizUygulanmaz` | Beklenen doğrulamalar geçti. | Geçti |
| EP-21 | R-8.1, G-4, §4.3 | CLOSED, 0 | Faiz uygula | 409, 0 ve CLOSED kalır, yeni `INTEREST/SUCCESS` yok | `InterestHistoryBlackBoxTest.aktifOlmayanHesabaFaizUygulanmaz` | Beklenen doğrulamalar geçti. | Geçti |
| EP-22 | R-8.2–R-8.5 | STD, 1.000 | Faiz uygula | 200, 1.002,50 ve ACTIVE, `INTEREST/SUCCESS` tutarı 2,50 | `InterestHistoryBlackBoxTest.aylikFaizKurusaYuvarlanirVeKaydedilirHata` | Faiz kaydı 2,50 TL yerine 2,00 TL, son bakiye 1.002,00 TL. | Başarısız (H-10) |
| EP-23 | R-8.2–R-8.5 | PRE, 1.000 | Faiz uygula | 200, 1.004,17 ve ACTIVE, `INTEREST/SUCCESS` tutarı 4,17 | `InterestHistoryBlackBoxTest.aylikFaizKurusaYuvarlanirVeKaydedilirHata` | Faiz kaydı 4,17 TL yerine 4,00 TL, son bakiye 1.004,00 TL. | Başarısız (H-10) |
| EP-24 | R-8.1–R-8.5 | STD, 0 | Faiz uygula | 200, bakiye 0 ve ACTIVE, `INTEREST/SUCCESS` tutarı 0 | `InterestHistoryBlackBoxTest.aylikFaizKurusaYuvarlanirVeKaydedilir` | Beklenen doğrulamalar geçti. | Geçti |
| EP-25 | API, §7 | Hesap yok | Faiz uygula | 404, yeni hesap yok | `AccountServiceBlackBoxTest.olmayanHesabaDurumIslemiUygulanamaz` | Beklenen doğrulamalar geçti. | Geçti |
| EP-26 | API, §6–7 | Hesap yok | Dondur | 404, yeni hesap yok | `AccountServiceBlackBoxTest.olmayanHesabaDurumIslemiUygulanamaz` | Beklenen doğrulamalar geçti. | Geçti |
| EP-27 | API, §6–7 | Hesap yok | Dondurmayı kaldır | 404, yeni hesap yok | `AccountServiceBlackBoxTest.olmayanHesabaDurumIslemiUygulanamaz` | Beklenen doğrulamalar geçti. | Geçti |
| EP-28 | API, §6–7 | Hesap yok | Kapat | 404, yeni hesap yok | `AccountServiceBlackBoxTest.olmayanHesabaDurumIslemiUygulanamaz` | Beklenen doğrulamalar geçti. | Geçti |
| EP-29 | R-9.2–R-9.3, R-2.6, R-3.7–R-3.8, §6 | A 1.000, ayrıca B ve B’ye ait bir başarılı yatırma | A’ya 250 yatır, A’dan 200 çek, A’dan 1.050,01 çekmeyi dene, A’nın geçmişini sorgula. İşlem zamanları birbirinden ayırt edilebilir olmalı. | Son çekim 422. Geçmiş 200 ve üç kayıt. Sırasıyla `WITHDRAWAL/FAILED` (1.050,01 → 1.050), `WITHDRAWAL/SUCCESS` (200 → 1.050), `DEPOSIT/SUCCESS` (250 → 1.250). B’nin kaydı yok. | `InterestHistoryBlackBoxTest.gecmisHesabaOzelVeYenidenEskiyeSirali` | Son çekim 422 döndü. Geçmişte beklenen üç kayıt yerine tarihe göre sıralı iki SUCCESS kayıt vardı. | Başarısız (H-09) |
| EP-30 | R-9.4, R-10.1, §4.3, §6 | 1.000 ile açılmış, 100 yatırılmış ve dondurulmuş hesap | Hesabı ve geçmişi sorgula | İkisi de 200. FROZEN, 1.100. Geçmişte yalnız önceki `DEPOSIT/SUCCESS` bulunur. | `InterestHistoryBlackBoxTest.donmusHesapVeGecmisiSorgulanir` | Beklenen doğrulamalar geçti. | Geçti |
| EP-31 | R-9.4, R-10.1, §4.3, §6 | Hesabı 100 TL ile aç, 50 TL çek, kalan 50 TL’yi başka bir hesaba transfer et ve hesabı kapat | Hesabı ve geçmişi sorgula | İkisi de 200. CLOSED, 0. Önceki `WITHDRAWAL/SUCCESS` ve `TRANSFER/SUCCESS` kayıtları korunur. Kapatma için yeni kayıt oluşmaz. | `InterestHistoryBlackBoxTest.kapaliHesapVeGecmisiSorgulanir` | İki sorgu 200 döndü. Hesap CLOSED ve 0 TL. İki geçmiş kaydı kapatma öncesiyle aynı. | Geçti |
| EP-32 | R-9.1, §7 | Hesap yok | Hesap yolu üzerinden geçmişi sorgula | 404 ve JSON hata sözleşmesi | `InterestHistoryBlackBoxTest.olmayanHesabinGecmisiReddedilir` | Beklenen doğrulamalar geçti. | Geçti |
| EP-33 | R-10.2, §7 | Hesap yok | Hesabı sorgula | 404 ve JSON hata sözleşmesi | `AccountServiceBlackBoxTest.olmayanHesapGetirilemez` | 404 yerine 200 ve boş gövde döndü. | Başarısız (H-02) |
| EP-34 | G-3, API | Veri kümesi boş | `GET /api/accounts` | 200 ve JSON dizi `[]` | `EmptyAccountListBlackBoxTest.hesapYokkenBosListeDoner` | 200 ve boş JSON dizi. | Geçti |
| EP-35 | G-3, API | Bir ACTIVE, bir FROZEN, bir CLOSED hesap | `GET /api/accounts` | 200 ve JSON dizi. Üç hesabın numarası, durumu ve bakiyesi eşleşir. Sıralama koşulu yok. | `AccountServiceBlackBoxTest.tumDurumlardakiHesaplarListelenir` | Beklenen doğrulamalar geçti. | Geçti |
| EP-36 | R-9.2–R-9.3, G-3, API | Başarılı yatırma ve çekim kayıtları olan hesap | İki işlem geçmişi yolundan aynı hesabı sorgula | İkisi de 200, kayıtlar ve sıraları eşleşir | `InterestHistoryBlackBoxTest.alternatifIslemGecmisiAyniVeriyiDoner` | İki yol da 200 döndürdü. İki kayıt ve kayıt sırası eşleşti. | Geçti |
| EP-37 | R-9.1, §7, API | Hesap yok | `GET /api/transactions/{accountNumber}` | 404, hata gövdesindeki `path` alternatif yolu gösterir | `InterestHistoryBlackBoxTest.olmayanHesabinGecmisiReddedilir` | Beklenen doğrulamalar geçti. | Geçti |
| EP-38 | R-1.1, R-1.2, §7, API | Diğer açılış alanları geçerli | Ayrı isteklerde `ownerName` veya `accountType` alanını çıkar | Her birinde 400, yeni hesap yok | `AccountServiceBlackBoxTest.gecersizHesapAcmaReddedilir` | Beklenen doğrulamalar geçti. | Geçti |
| EP-39 | G-3, G-4, §6–7, API | ACTIVE, 1.000 | Ayrı yatırma isteklerinde `amount` eksik, `null` veya `"abc"` | Her birinde 400, 1.000 ve ACTIVE kalır, yeni başarılı yatırma yok | `MoneyMovementBlackBoxTest.gecersizParaIslemiGovdesiReddedilir` | Beklenen doğrulamalar geçti. | Geçti |
| EP-40 | G-3, G-4, §6–7, API | ACTIVE, 1.000 | Ayrı çekme isteklerinde `amount` eksik, `null` veya `"abc"` | Her birinde 400, 1.000 ve ACTIVE kalır, yeni başarılı çekim yok | `MoneyMovementBlackBoxTest.gecersizParaIslemiGovdesiReddedilir` | Beklenen doğrulamalar geçti. | Geçti |
| EP-41 | G-3–G-5, §7, API | A 1.000, B 500, geçerli transfer tutarı 100 | Ayrı transfer isteklerinde `fromAccount`, `toAccount` veya `amount` alanını çıkar | Her birinde 400, iki hesap ve başarılı transfer kayıtları değişmez | `TransferBlackBoxTest.zorunluTransferAlaniEksikseReddedilir` | Beklenen doğrulamalar geçti. | Geçti |
| EP-42 | G-3, G-4, §7 | ACTIVE, 1.000 | Yatırma isteğine kapanış parantezi eksik `{"amount":100` gövdesi gönder | 400 JSON hata gövdesi, 1.000 ve ACTIVE kalır | `MoneyMovementBlackBoxTest.gecersizParaIslemiGovdesiReddedilir` | Beklenen doğrulamalar geçti. | Geçti |
| EP-43 | R-3.5, R-3.7–R-3.8, G-4, G-6, §3 | STD, 10.000, aynı gün önceki çekim yok | 5.000,01 çekmeyi dene, sonra 5.000 çek | İlk istek 422 ve `WITHDRAWAL/FAILED`, bakiye 10.000. İkinci istek 200 ve `WITHDRAWAL/SUCCESS`, bakiye 5.000. Başarısız tutar limite girmez. | `MoneyMovementBlackBoxTest.limitNedeniyleReddedilenCekimGunlukLimiteSayilmaz` | 5.000,01 TL çekim 422 döndü, FAILED kayıt oluşmadı. Sonraki 5.000 TL çekim 200 döndü. | Başarısız (H-09) |
| EP-44 | R-3.5, G-6, §3 | İki STD hesap, her biri 10.000, aynı gün | A’dan 5.000 çek, ardından B’den 5.000 çek | İkisi de 200, iki hesapta da bakiye 5.000, her hesap için bir `WITHDRAWAL/SUCCESS` | `MoneyMovementBlackBoxTest.gunlukCekimLimitiHesabaOzelHesaplanir` | İki çekim de 200. Her iki hesap 5.000 TL’de kaldı. | Geçti |
| EP-45 | R-4.6–R-4.8, R-3.5, G-5, §3 | A STD 70.000, B STD 10.000, aynı gün önceki çekim yok | A’dan B’ye 60.000 aktar, sonra A’dan 5.000 çek | Transfer 200, A 10.000 ve B 70.000. İki `TRANSFER/SUCCESS` kaydı. Çekim 200, A 5.000. | `TransferBlackBoxTest.transferLimitlenmezVeGunlukCekimeSayilmaz` | 60.000 TL transfer ve ardından 5.000 TL çekim 200. Kaynak bakiye 5.000 TL. | Geçti |
| EP-46 | R-4.6–R-4.8, R-3.5, G-5, §3 | A PRE 150.000, B PRE 500, aynı gün önceki çekim yok | A’dan B’ye 110.000 aktar, sonra A’dan 20.000 çek | Transfer 200, A 40.000 ve B 110.500. İki `TRANSFER/SUCCESS` kaydı. Çekim 200, A 20.000. | `TransferBlackBoxTest.transferLimitlenmezVeGunlukCekimeSayilmazHata` | 110.000 TL transfer gerçekleşti. Ardından 20.000 TL çekim 422 döndü. Transfer olmadan da tam PREMIUM limit reddedildi (BVA-29). | Başarısız (H-06) |
| EP-47 | G-6, R-3.5, §3 | STD, bakiye 10.000 TL. Önceki yerel gün 23:59:59’da 5.000 TL SUCCESS çekim kaydı. | Servisten bugünkü toplamı al ve yeni günde 5.000 TL çekmeyi dene. Bugünün 00:00:00 kayıtları ayrı servis testinde kontrol edilir. | Bugünkü toplam başlangıçta 0 TL, yeni 5.000 TL çekim kabul edilir ve bakiye 5.000 TL olur. | `TransactionServiceWhiteBoxTest.oncekiGununBasariliCekimiBugunkuLimiteSayilmaz` | Bugünkü toplam 5.000 TL hesaplandı ve yeni çekim `LimitExceededException` ile reddedildi. | Başarısız (H-13) |
| EP-48 | R-2.4–R-2.6, §3 | STD veya PRE, bakiye 100, her tür için taze hesap | Aynı gün iki ayrı istekle STD’ye 10.000’er, PRE’ye 50.000’er yatır | Her istekte 200 ve `DEPOSIT/SUCCESS`. STD sonunda 20.100, PRE 100.100. Limit tek işleme uygulanır. | `MoneyMovementBlackBoxTest.yatirmaUstLimitiIslemBasinaUygulanir` | İki türde de iki yatırma kabul edildi. Son bakiyeler 20.100 ve 100.100 TL. | Geçti |
| EP-49 | R-3.5, R-3.7–R-3.8, G-6, §3, §6 | STD, 100, aynı gün önceki çekim yok | 200 çekmeyi dene. 4.900 yatır. 5.000 çek. | İlk çekim 422, bakiye 100 ve `WITHDRAWAL/FAILED`. Yatırma 200, bakiye 5.000. Son çekim 200, bakiye 0 ve `WITHDRAWAL/SUCCESS`. Başarısız çekim günlük toplama eklenmez. | `MoneyMovementBlackBoxTest.yetersizBakiyeliCekimSonrakiGunlukLimitiAzaltmaz` | İlk 422’den sonra FAILED kayıt yoktu. Yatırma bakiyeyi 5.000 TL’ye çıkardı, tam tutarı çekme 422 Yetersiz bakiye döndü. | Başarısız (H-05, H-09) |

EP-47, yerel gün sınırına göre zaman damgası verilen H2 verisiyle yürütüldü. EP-29’da kayıtlar zaman damgasına göre azalan sırada kontrol edilir. PDF eşit zaman damgaları için ikincil sıralama tanımlamadığından aynı zamana sahip kayıtların kendi aralarındaki sırası değerlendirilmez.

#### 2.2 Sınır değer analizi (BVA)

İzin verilen ve reddedilen değerlerin ayrıldığı noktalar 0,01 TL adımla sınanır. Günlük limit vakalarında önceki başarılı çekim ile yeni tutarın toplamı karşılaştırılır. Önceki çekim ve test isteği sunucunun aynı yerel gününde gerçekleşir.

| Test ID | Gereksinim | Sınır | Başlangıç | Girdi ve işlem | Beklenen | JUnit test metodu | Gerçekleşen | Sonuç |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| BVA-01 | R-1.4, G-1, §7 | Açılışta 0 | Geçerli sahip ve STD | −0,01 TL ile hesap aç | 400, yeni hesap yok | `AccountServiceBlackBoxTest.gecersizHesapAcmaReddedilirHata` | 201 döndü. −0,01 TL bakiyeli ACTIVE hesap listeye eklendi. | Başarısız (H-01) |
| BVA-02 | R-1.4, R-1.6 | Açılışta 0 | Geçerli sahip ve STD | 0 TL ile hesap aç | 201, bakiye 0 ve ACTIVE | `AccountServiceBlackBoxTest.gecerliHesapAcilir` | Beklenen doğrulamalar geçti. | Geçti |
| BVA-03 | R-1.4, G-1, G-2 | Açılışta 0 | Geçerli sahip ve STD | 0,01 TL ile hesap aç | 201, bakiye 0,01 ve ACTIVE | `AccountServiceBlackBoxTest.gecerliHesapAcilir` | Beklenen doğrulamalar geçti. | Geçti |
| BVA-04 | R-2.2, R-2.7, G-4 | Yatırmada 0 | STD, 100 | −0,01 yatır | 400, bakiye 100, `DEPOSIT/FAILED` −0,01 | `MoneyMovementBlackBoxTest.reddedilenSayisalIslemBakiyeyiKorurVeKaydaGecer` | 400 döndü ve bakiye korundu. FAILED yatırma kaydı yoktu. | Başarısız (H-09) |
| BVA-05 | R-2.2, R-2.7, G-4 | Yatırmada 0 | STD, 100 | 0 yatır | 400, bakiye 100, `DEPOSIT/FAILED` 0 | `MoneyMovementBlackBoxTest.reddedilenSayisalIslemBakiyeyiKorurVeKaydaGecer` | 200 döndü. Bakiye 100 TL kaldı ve 0 TL tutarlı SUCCESS yatırma kaydı oluştu. | Başarısız (H-08) |
| BVA-06 | R-2.2, R-2.5–R-2.6, G-1, G-2 | Yatırmada 0 | STD, 100 | 0,01 yatır | 200, bakiye 100,01, `DEPOSIT/SUCCESS` 0,01 | `MoneyMovementBlackBoxTest.gecerliParaIslemiBakiyeyiVeGecmisiGunceller` | 200, bakiye 100,01 TL ve DEPOSIT/SUCCESS kaydı. | Geçti |
| BVA-07 | R-3.2, R-3.8, G-4 | Çekimde 0 | STD, 100 | −0,01 çek | 400, bakiye 100, `WITHDRAWAL/FAILED` −0,01 | `MoneyMovementBlackBoxTest.reddedilenSayisalIslemBakiyeyiKorurVeKaydaGecer` | 400 döndü ve bakiye korundu. FAILED çekim kaydı yoktu. | Başarısız (H-09) |
| BVA-08 | R-3.2, R-3.8, G-4 | Çekimde 0 | STD, 100 | 0 çek | 400, bakiye 100, `WITHDRAWAL/FAILED` 0 | `MoneyMovementBlackBoxTest.reddedilenSayisalIslemBakiyeyiKorurVeKaydaGecer` | 400 döndü ve bakiye korundu. FAILED çekim kaydı yoktu. | Başarısız (H-09) |
| BVA-09 | R-3.2, R-3.6–R-3.7, G-1, G-2 | Çekimde 0 | STD, 100 | 0,01 çek | 200, bakiye 99,99, `WITHDRAWAL/SUCCESS` 0,01 | `MoneyMovementBlackBoxTest.gecerliParaIslemiBakiyeyiVeGecmisiGunceller` | Beklenen doğrulamalar geçti. | Geçti |
| BVA-10 | R-4.1, G-4, G-5 | Transferde 0 | A 100, B 50 | A’dan B’ye −0,01 aktar | 400, A 100 ve B 50, yeni başarılı transfer kaydı yok | `TransferBlackBoxTest.reddedilenTransferHesaplariDegistirmez` | Beklenen doğrulamalar geçti. | Geçti |
| BVA-11 | R-4.1, G-4, G-5 | Transferde 0 | A 100, B 50 | A’dan B’ye 0 aktar | 400, A 100 ve B 50, yeni başarılı transfer kaydı yok | `TransferBlackBoxTest.reddedilenTransferHesaplariDegistirmez` | Beklenen doğrulamalar geçti. | Geçti |
| BVA-12 | R-4.1, R-4.6–R-4.7, G-1, G-2, G-5 | Transferde 0 | A 100, B 50 | A’dan B’ye 0,01 aktar | 200, A 99,99 ve B 50,01. Toplam 150, iki `TRANSFER/SUCCESS` kaydı. | `TransferBlackBoxTest.transferIkiBakiyeyiVeIkiGecmisiGunceller` | Beklenen doğrulamalar geçti. | Geçti |
| BVA-13 | R-2.4–R-2.6 | STD yatırma 10.000 | STD, 100 | 9.999,99 yatır | 200, bakiye 10.099,99, `DEPOSIT/SUCCESS` | `MoneyMovementBlackBoxTest.gecerliParaIslemiBakiyeyiVeGecmisiGunceller` | Beklenen doğrulamalar geçti. | Geçti |
| BVA-14 | R-2.4–R-2.6 | STD yatırma 10.000 | STD, 100 | 10.000 yatır | 200, bakiye 10.100, `DEPOSIT/SUCCESS` | `MoneyMovementBlackBoxTest.gecerliParaIslemiBakiyeyiVeGecmisiGunceller` | Beklenen doğrulamalar geçti. | Geçti |
| BVA-15 | R-2.4, R-2.7, G-4 | STD yatırma 10.000 | STD, 100 | 10.000,01 yatır | 422, bakiye 100, `DEPOSIT/FAILED` | `MoneyMovementBlackBoxTest.reddedilenSayisalIslemBakiyeyiKorurVeKaydaGecer` | 422 döndü ve bakiye korundu. FAILED yatırma kaydı yoktu. | Başarısız (H-09) |
| BVA-16 | R-2.4–R-2.6 | PRE yatırma 50.000 | PRE, 100 | 49.999,99 yatır | 200, bakiye 50.099,99, `DEPOSIT/SUCCESS` | `MoneyMovementBlackBoxTest.gecerliParaIslemiBakiyeyiVeGecmisiGunceller` | Beklenen doğrulamalar geçti. | Geçti |
| BVA-17 | R-2.4–R-2.6 | PRE yatırma 50.000 | PRE, 100 | 50.000 yatır | 200, bakiye 50.100, `DEPOSIT/SUCCESS` | `MoneyMovementBlackBoxTest.gecerliParaIslemiBakiyeyiVeGecmisiGunceller` | Beklenen doğrulamalar geçti. | Geçti |
| BVA-18 | R-2.4, R-2.7, G-4 | PRE yatırma 50.000 | PRE, 100 | 50.000,01 yatır | 422, bakiye 100, `DEPOSIT/FAILED` | `MoneyMovementBlackBoxTest.reddedilenSayisalIslemBakiyeyiKorurVeKaydaGecer` | 422 döndü ve bakiye korundu. FAILED yatırma kaydı yoktu. | Başarısız (H-09) |
| BVA-19 | R-3.4, R-3.6–R-3.7 | Bakiye 1.000 | STD, 1.000, günlük çekim 0 | 999,99 çek | 200, bakiye 0,01, `WITHDRAWAL/SUCCESS` | `MoneyMovementBlackBoxTest.gecerliParaIslemiBakiyeyiVeGecmisiGunceller` | Beklenen doğrulamalar geçti. | Geçti |
| BVA-20 | R-3.4, R-3.6–R-3.7 | Bakiye 1.000 | STD, 1.000, günlük çekim 0 | 1.000 çek | 200, bakiye 0, `WITHDRAWAL/SUCCESS` | `MoneyMovementBlackBoxTest.gecerliParaIslemiBakiyeyiVeGecmisiGuncellerHata` | 422 Yetersiz bakiye döndü. Bakiye 1.000 TL ve geçmiş boş kaldı. | Başarısız (H-05) |
| BVA-21 | R-3.4, R-3.8, G-4 | Bakiye 1.000 | STD, 1.000, günlük çekim 0 | 1.000,01 çek | 422, bakiye 1.000, `WITHDRAWAL/FAILED` | `MoneyMovementBlackBoxTest.reddedilenSayisalIslemBakiyeyiKorurVeKaydaGecer` | 422 döndü ve bakiye korundu. FAILED çekim kaydı yoktu. | Başarısız (H-09) |
| BVA-22 | R-4.3, R-4.5–R-4.7, G-5, API | A bakiyesi 1.000 | A 1.000, B 500 | A’dan B’ye 999,99 aktar | 200, başarı mesajı ve istekle eşleşen hesaplar/tutar. A 0,01, B 1.499,99. Toplam 1.500, her hesapta bir `TRANSFER/SUCCESS`. | `TransferBlackBoxTest.transferIkiBakiyeyiVeIkiGecmisiGunceller` | 200, kaynak 0,01 TL ve hedef 1.499,99 TL. İki TRANSFER/SUCCESS kaydı. | Geçti |
| BVA-23 | R-4.5–R-4.7, G-5 | A bakiyesi 1.000 | A 1.000, B 500 | A’dan B’ye 1.000 aktar | 200, A 0 ve B 1.500, toplam 1.500, iki `TRANSFER/SUCCESS` | `TransferBlackBoxTest.transferIkiBakiyeyiVeIkiGecmisiGunceller` | 200, kaynak 0 TL ve hedef 1.500 TL. | Geçti |
| BVA-24 | R-4.5, G-4, G-5 | A bakiyesi 1.000 | A 1.000, B 500 | A’dan B’ye 1.000,01 aktar | 422, A 1.000 ve B 500, başarılı transfer kaydı yok | `TransferBlackBoxTest.reddedilenTransferHesaplariDegistirmez` | Beklenen doğrulamalar geçti. | Geçti |
| BVA-25 | R-3.5–R-3.7, G-6 | STD günlük 5.000 | STD, açılış 10.000, bugün 2.000 çekilmiş, bakiye 8.000 | 2.999,99 daha çek | Günlük toplam 4.999,99, 200, bakiye 5.000,01, `WITHDRAWAL/SUCCESS` | `MoneyMovementBlackBoxTest.gecerliParaIslemiBakiyeyiVeGecmisiGunceller` | Beklenen doğrulamalar geçti. | Geçti |
| BVA-26 | R-3.5–R-3.7, G-6 | STD günlük 5.000 | BVA-25 koşulları | 3.000 daha çek | Günlük toplam 5.000, 200, bakiye 5.000, `WITHDRAWAL/SUCCESS` | `MoneyMovementBlackBoxTest.gecerliParaIslemiBakiyeyiVeGecmisiGunceller` | 200. Günlük toplam çekim 5.000 TL, son bakiye 5.000 TL. | Geçti |
| BVA-27 | R-3.5, R-3.8, G-4, G-6 | STD günlük 5.000 | BVA-25 koşulları | 3.000,01 daha çekmeyi dene | 422, bakiye 8.000, `WITHDRAWAL/FAILED`. Önceki başarılı toplam 2.000 kalır. | `MoneyMovementBlackBoxTest.reddedilenSayisalIslemBakiyeyiKorurVeKaydaGecer` | 422 döndü. Yalnız önceki 2.000 TL SUCCESS kaydı vardı. | Başarısız (H-09) |
| BVA-28 | R-3.5–R-3.7, G-6 | PRE günlük 20.000 | PRE, açılış 30.000, bugün 8.000 çekilmiş, bakiye 22.000 | 11.999,99 daha çek | Günlük toplam 19.999,99, 200, bakiye 10.000,01, `WITHDRAWAL/SUCCESS` | `MoneyMovementBlackBoxTest.gecerliParaIslemiBakiyeyiVeGecmisiGunceller` | Beklenen doğrulamalar geçti. | Geçti |
| BVA-29 | R-3.5–R-3.7, G-6 | PRE günlük 20.000 | BVA-28 koşulları | 12.000 daha çek | Günlük toplam 20.000, 200, bakiye 10.000, `WITHDRAWAL/SUCCESS` | `MoneyMovementBlackBoxTest.gecerliParaIslemiBakiyeyiVeGecmisiGuncellerHata` | 8.000 TL başarılı çekim üzerine 12.000 TL istemi 422 Günlük çekim limiti aşıldı döndürdü. Bakiye 22.000 TL kaldı. | Başarısız (H-06) |
| BVA-30 | R-3.5, R-3.8, G-4, G-6 | PRE günlük 20.000 | BVA-28 koşulları | 12.000,01 daha çekmeyi dene | 422, bakiye 22.000, `WITHDRAWAL/FAILED`. Önceki başarılı toplam 8.000 kalır. | `MoneyMovementBlackBoxTest.reddedilenSayisalIslemBakiyeyiKorurVeKaydaGecer` | 422 döndü. Yalnız önceki 8.000 TL SUCCESS kaydı vardı. | Başarısız (H-09) |
| BVA-31 | R-8.3–R-8.5, G-1, G-2 | 0,005 TL ham faiz | STD, 1,99 | Faiz uygula (ham faiz 0,004975) | 200, faiz 0,00, bakiye 1,99, `INTEREST/SUCCESS` | `InterestHistoryBlackBoxTest.aylikFaizKurusaYuvarlanirVeKaydedilir` | Beklenen doğrulamalar geçti. | Geçti |
| BVA-32 | R-8.3–R-8.5, G-1, G-2 | 0,005 TL ham faiz | STD, 2,00 | Faiz uygula (ham faiz 0,005) | 200, faiz 0,01, bakiye 2,01, `INTEREST/SUCCESS` | `InterestHistoryBlackBoxTest.aylikFaizKurusaYuvarlanirVeKaydedilirHata` | 0,01 TL yerine 0 faiz kaydedildi. Bakiye 2,00 TL kaldı. | Başarısız (H-10) |
| BVA-33 | R-8.3–R-8.5, G-1, G-2 | 0,005 TL ham faiz | STD, 2,01 | Faiz uygula (ham faiz 0,005025) | 200, faiz 0,01, bakiye 2,02, `INTEREST/SUCCESS` | `InterestHistoryBlackBoxTest.aylikFaizKurusaYuvarlanirVeKaydedilirHata` | 0,01 TL yerine 0 faiz kaydedildi. Bakiye 2,01 TL kaldı. | Başarısız (H-10) |
| BVA-34 | R-8.3–R-8.5, G-1, G-2 | 0,005 TL ham faiz | PRE, 1,19 | Faiz uygula (ham faiz yaklaşık 0,004958) | 200, faiz 0,00, bakiye 1,19, `INTEREST/SUCCESS` | `InterestHistoryBlackBoxTest.aylikFaizKurusaYuvarlanirVeKaydedilir` | Beklenen doğrulamalar geçti. | Geçti |
| BVA-35 | R-8.3–R-8.5, G-1, G-2 | 0,005 TL ham faiz | PRE, 1,20 | Faiz uygula (ham faiz 0,005) | 200, faiz 0,01, bakiye 1,21, `INTEREST/SUCCESS` | `InterestHistoryBlackBoxTest.aylikFaizKurusaYuvarlanirVeKaydedilirHata` | 0,01 TL yerine 0 faiz kaydedildi. Bakiye 1,20 TL kaldı. | Başarısız (H-10) |
| BVA-36 | R-8.3–R-8.5, G-1, G-2 | 0,005 TL ham faiz | PRE, 1,21 | Faiz uygula (ham faiz yaklaşık 0,005042) | 200, faiz 0,01, bakiye 1,22, `INTEREST/SUCCESS` | `InterestHistoryBlackBoxTest.aylikFaizKurusaYuvarlanirVeKaydedilirHata` | 0,01 TL yerine 0 faiz kaydedildi. Bakiye 1,21 TL kaldı. | Başarısız (H-10) |

#### 2.3 Karar tabloları

Karar tablosu aynı sonucu birden fazla koşul belirlediğinde kullanılır. Transfer tablosunda hesapların varlığı ve durumu, aynı hesap, tutar ve bakiye birlikte görünür. Testler, uygulanabildiği yerde tek ihlali izole eder. İki ihlalin birlikte kaçınılmaz olduğu kapalı kaynak örneğinde atomiklik ve ret sınanır. Belge bu örnek için HTTP kodu önceliği vermiyor.

| Kural | A durumu | B durumu | Aynı hesap | Tutar | A bakiyesi yeterli | Beklenen karar | Test ID |
| --- | --- | --- | --- | --- | --- | --- | --- |
| T1 | ACTIVE | ACTIVE | Hayır | Pozitif | Evet | 200, her iki bakiye ve geçmiş güncellenir | BVA-12, BVA-22, BVA-23 |
| T2 | Yok | ACTIVE | Hayır | Pozitif | Uygulanamaz | 404, B değişmez | KT-01 |
| T3 | ACTIVE | Yok | Hayır | Pozitif | Evet | 404, A değişmez | KT-02 |
| T4 | Yok | Yok | Hayır | Pozitif | Uygulanamaz | 404, hesap oluşmaz | KT-03 |
| T5 | ACTIVE | ACTIVE | Evet | Pozitif | Evet | 400, hesap değişmez | KT-04 |
| T6 | FROZEN | ACTIVE | Hayır | Pozitif | Evet | 409, A ve B değişmez | KT-05 |
| T7 | ACTIVE | FROZEN | Hayır | Pozitif | Evet | 409, A ve B değişmez | KT-06 |
| T8 | CLOSED | ACTIVE | Hayır | Pozitif | Hayır | Ret, A ve B değişmez | KT-07 |
| T9 | ACTIVE | CLOSED | Hayır | Pozitif | Evet | 409, A ve B değişmez | KT-08 |
| T10 | ACTIVE | ACTIVE | Hayır | Pozitif | Hayır | 422, A ve B değişmez | BVA-24 |
| T11 | ACTIVE | ACTIVE | Hayır | Sıfır veya negatif | Evet | 400, A ve B değişmez | BVA-10, BVA-11 |

| Test ID | Gereksinim | Başlangıç | Girdi ve işlem | Beklenen | JUnit test metodu | Gerçekleşen | Sonuç |
| --- | --- | --- | --- | --- | --- | --- | --- |
| KT-01 | R-4.2, G-4, G-5, §6–7 | A yok, B ACTIVE 500 | A’dan B’ye 100 aktar | 404, B 500 ve ACTIVE kalır, B’de yeni transfer kaydı yok | `TransferBlackBoxTest.reddedilenTransferHesaplariDegistirmez` | Beklenen doğrulamalar geçti. | Geçti |
| KT-02 | R-4.2, G-4, G-5, §6–7 | A ACTIVE 1.000, B yok | A’dan B’ye 100 aktar | 404, A 1.000 ve ACTIVE kalır, A’da yeni transfer kaydı yok | `TransferBlackBoxTest.reddedilenTransferHesaplariDegistirmez` | Beklenen doğrulamalar geçti. | Geçti |
| KT-03 | R-4.2, §6–7 | A ve B için iki farklı mevcut olmayan numara | A’dan B’ye 100 aktar | 404, A ve B için yeni hesap yok | `TransferBlackBoxTest.reddedilenTransferHesaplariDegistirmez` | Beklenen doğrulamalar geçti. | Geçti |
| KT-04 | R-4.4, G-4, G-5 | ACTIVE, 1.000 | Kaynak ve hedef olarak aynı numarayla 100 aktar | 400, 1.000 ve ACTIVE kalır, yeni başarılı transfer kaydı yok | `TransferBlackBoxTest.reddedilenTransferHesaplariDegistirmezHata` | 200 döndü ve SUCCESS transfer kaydı oluştu. Bakiye 1.000 TL kaldı. | Başarısız (H-11) |
| KT-05 | R-4.3, G-4, G-5, §4.3 | A FROZEN 1.000, B ACTIVE 500 | A’dan B’ye 100 aktar | 409, A 1.000 ve FROZEN, B 500 ve ACTIVE kalır. Başarılı transfer kaydı yok. | `TransferBlackBoxTest.reddedilenTransferHesaplariDegistirmez` | 409. İki bakiye ve durum korundu, yeni başarılı transfer yok. | Geçti |
| KT-06 | R-4.3, G-4, G-5, §4.3 | A ACTIVE 1.000, B FROZEN 500 | A’dan B’ye 100 aktar | 409, A 1.000 ve ACTIVE, B 500 ve FROZEN kalır. Başarılı transfer kaydı yok. | `TransferBlackBoxTest.reddedilenTransferHesaplariDegistirmezHata` | 200 döndü. Kaynak 900 TL, FROZEN hedef 600 TL oldu. İki SUCCESS kayıt oluştu. | Başarısız (H-12) |
| KT-07 | R-4.3, R-4.5, G-4, G-5, §4.3 | A CLOSED 0, B ACTIVE 500 | A’dan B’ye 100 aktar | Ret, A 0 ve CLOSED, B 500 ve ACTIVE kalır. Başarılı transfer kaydı yok. Durum ve yetersiz bakiye hatalarının kod önceliği belgede belirtilmemiş. | `TransferBlackBoxTest.reddedilenTransferHesaplariDegistirmez` | Beklenen doğrulamalar geçti. | Geçti |
| KT-08 | R-4.3, G-4, G-5, §4.3 | A ACTIVE 1.000, B CLOSED 0 | A’dan B’ye 100 aktar | 409, A 1.000 ve ACTIVE, B 0 ve CLOSED kalır. Başarılı transfer kaydı yok. | `TransferBlackBoxTest.reddedilenTransferHesaplariDegistirmezHata` | 200 döndü. Kaynak 900 TL, CLOSED hedef 100 TL oldu. İki SUCCESS kayıt oluştu. | Başarısız (H-12) |

Limit karar tablosunda hesap ACTIVE, tutar pozitif ve çekim için bakiye yeterli. Yatırmada karşılaştırılan değer yeni tutar, çekimde günün başarılı çekimleriyle yeni tutarın toplamı. Aynı tutarın hesap türüne göre farklı sonuç verdiğini gösteren ek vakalar tablonun altında.

| Kural | İşlem | Tür | Limit altı → karar ve vaka | Limite eşit → karar ve vaka | Limit üstü → karar ve vaka |
| --- | --- | --- | --- | --- | --- |
| L1 | Yatırma | STD (10.000) | Kabul, BVA-13 | Kabul, BVA-14 | Ret, BVA-15 ve KT-09 |
| L2 | Yatırma | PRE (50.000) | Kabul, BVA-16 ve KT-10 | Kabul, BVA-17 | Ret, BVA-18 |
| L3 | Çekme | STD (5.000) | Kabul, BVA-25 | Kabul, BVA-26 | Ret, BVA-27 ve KT-11 |
| L4 | Çekme | PRE (20.000) | Kabul, BVA-28 ve KT-12 | Kabul, BVA-29 | Ret, BVA-30 |

| Test ID | Gereksinim | Başlangıç | Girdi ve işlem | Beklenen | JUnit test metodu | Gerçekleşen | Sonuç |
| --- | --- | --- | --- | --- | --- | --- | --- |
| KT-09 | R-2.4, R-2.7, G-4, §3 | STD, 100 | 20.000 yatır | 422, bakiye 100, `DEPOSIT/FAILED` 20.000 | `MoneyMovementBlackBoxTest.reddedilenSayisalIslemBakiyeyiKorurVeKaydaGecer` | 422 döndü ve bakiye korundu. FAILED yatırma kaydı yoktu. | Başarısız (H-09) |
| KT-10 | R-2.4–R-2.6, §3 | PRE, 100 | 20.000 yatır | 200, bakiye 20.100, `DEPOSIT/SUCCESS` 20.000 | `MoneyMovementBlackBoxTest.gecerliParaIslemiBakiyeyiVeGecmisiGunceller` | Beklenen doğrulamalar geçti. | Geçti |
| KT-11 | R-3.5, R-3.8, G-4, §3 | STD, 15.000, bugün önceki çekim yok | 10.000 çek | 422, bakiye 15.000, `WITHDRAWAL/FAILED` 10.000 | `MoneyMovementBlackBoxTest.reddedilenSayisalIslemBakiyeyiKorurVeKaydaGecer` | 422 döndü ve bakiye korundu. FAILED çekim kaydı yoktu. | Başarısız (H-09) |
| KT-12 | R-3.5–R-3.7, §3 | PRE, 15.000, bugün önceki çekim yok | 10.000 çek | 200, bakiye 5.000, `WITHDRAWAL/SUCCESS` 10.000 | `MoneyMovementBlackBoxTest.gecerliParaIslemiBakiyeyiVeGecmisiGunceller` | Beklenen doğrulamalar geçti. | Geçti |

#### 2.4 Durum geçiş testi (ST)

Sonuç, isteğin kendisi kadar hesabın başlangıç durumuna bağlı. Aynı `close` isteği sıfır bakiyeli ACTIVE veya FROZEN hesabı kapatır, CLOSED hesaba gönderildiğinde 409 döner. Bakiyeli kapatma vakalarında 0,01 TL seçildi. Sorgulama ve geçmiş erişimi, her geçişin ardından son durumu ve işlem kaydı sayısını doğrulamak için kullanılır.

| Test ID | Gereksinim | Başlangıç | Girdi ve işlem | Beklenen | JUnit test metodu | Gerçekleşen | Sonuç |
| --- | --- | --- | --- | --- | --- | --- | --- |
| ST-01 | R-5.1–R-5.2, §4.2, §6 | ACTIVE, 100 | Dondur | 200, FROZEN, bakiye 100, yeni kayıt yok | `AccountServiceBlackBoxTest.durumGecisiKuralaUyar` | Beklenen doğrulamalar geçti. | Geçti |
| ST-02 | R-6.1, G-4, §4.2, §6 | ACTIVE, 100 | Dondurmayı kaldır | 409, ACTIVE ve 100 kalır, yeni kayıt yok | `AccountServiceBlackBoxTest.durumGecisiKuralaUyar` | Beklenen doğrulamalar geçti. | Geçti |
| ST-03 | R-7.1–R-7.3, §4.2, §6 | ACTIVE, 0 | Kapat | 200, CLOSED ve 0, yeni kayıt yok | `AccountServiceBlackBoxTest.durumGecisiKuralaUyar` | Beklenen doğrulamalar geçti. | Geçti |
| ST-04 | R-7.2, G-1, G-4, §4.2, §6 | ACTIVE, 0,01 | Kapat | 409, ACTIVE ve 0,01 kalır, yeni kayıt yok | `AccountServiceBlackBoxTest.durumGecisiKuralaUyarHata` | 200 döndü. 0,01 TL bakiyeli ACTIVE hesap CLOSED oldu. | Başarısız (H-04) |
| ST-05 | R-5.1, G-4, §4.2, §6 | FROZEN, 100 | Tekrar dondur | 409, FROZEN ve 100 kalır, yeni kayıt yok | `AccountServiceBlackBoxTest.durumGecisiKuralaUyarHata` | 409 yerine 200 döndü. Hesap FROZEN ve 100 TL kaldı. | Başarısız (H-03) |
| ST-06 | R-6.1–R-6.2, §4.2, §6 | FROZEN, 100 | Dondurmayı kaldır | 200, ACTIVE, bakiye 100, yeni kayıt yok | `AccountServiceBlackBoxTest.durumGecisiKuralaUyar` | Beklenen doğrulamalar geçti. | Geçti |
| ST-07 | R-7.1–R-7.3, §4.2, §6 | FROZEN, 0 | Kapat | 200, CLOSED ve 0, yeni kayıt yok | `AccountServiceBlackBoxTest.durumGecisiKuralaUyar` | 200 ve CLOSED, bakiye 0 TL. Yeni işlem kaydı yok. | Geçti |
| ST-08 | R-7.2, G-1, G-4, §4.2, §6 | FROZEN, 0,01 | Kapat | 409, FROZEN ve 0,01 kalır, yeni kayıt yok | `AccountServiceBlackBoxTest.durumGecisiKuralaUyarHata` | 200 döndü. 0,01 TL bakiyeli FROZEN hesap CLOSED oldu. | Başarısız (H-04) |
| ST-09 | R-5.1, R-7.4, G-4, §4.2, §6 | CLOSED, 0 | Dondur | 409, CLOSED ve 0 kalır, yeni kayıt yok | `AccountServiceBlackBoxTest.durumGecisiKuralaUyar` | Beklenen doğrulamalar geçti. | Geçti |
| ST-10 | R-6.1, R-7.4, G-4, §4.2, §6 | CLOSED, 0 | Dondurmayı kaldır | 409, CLOSED ve 0 kalır, yeni kayıt yok | `AccountServiceBlackBoxTest.durumGecisiKuralaUyar` | Beklenen doğrulamalar geçti. | Geçti |
| ST-11 | R-7.1, R-7.4, G-4, §4.2, §6 | CLOSED, 0 | Yeniden kapat | 409, CLOSED ve 0 kalır, yeni kayıt yok | `AccountServiceBlackBoxTest.durumGecisiKuralaUyar` | Beklenen doğrulamalar geçti. | Geçti |

#### 2.5 Gereksinim-test izlenebilirliği

Gereksinimlerdeki 55 kodun karşısında ilgili test kimlikleri bulunur. Bir test birden fazla gereksinimi sınayabilir. Örneğin BVA-23 tam bakiye transferine izin verildiğini ve iki hesabın bakiyeleriyle geçmişlerinin birlikte güncellendiğini doğrular.

| PDF gereksinim kodu | Test kimlikleri |
| --- | --- |
| G-1 | EP-02, BVA-01, BVA-03, BVA-06, BVA-09, BVA-12, BVA-31, BVA-32, BVA-33, BVA-34, BVA-35, BVA-36, ST-04, ST-08 |
| G-2 | EP-02, BVA-03, BVA-06, BVA-09, BVA-12, BVA-31, BVA-32, BVA-33, BVA-34, BVA-35, BVA-36 |
| G-3 | EP-01, EP-34, EP-35, EP-36, EP-39, EP-40, EP-41, EP-42 |
| G-4 | EP-16, EP-17, EP-18, EP-19, EP-20, EP-21, EP-39, EP-40, EP-42, EP-43, BVA-04, BVA-05, BVA-07, BVA-08, BVA-10, BVA-11, BVA-15, BVA-18, BVA-21, BVA-24, BVA-27, BVA-30, KT-01, KT-02, KT-04, KT-05, KT-06, KT-07, KT-08, KT-09, KT-11, ST-02, ST-04, ST-05, ST-08, ST-09, ST-10, ST-11 |
| G-5 | EP-41, EP-45, EP-46, BVA-10, BVA-11, BVA-12, BVA-22, BVA-23, BVA-24, KT-01, KT-02, KT-04, KT-05, KT-06, KT-07, KT-08 |
| G-6 | EP-43, EP-44, EP-47, EP-49, BVA-25, BVA-26, BVA-27, BVA-28, BVA-29, BVA-30 |
| R-1.1 | EP-01, EP-03, EP-04, EP-05, EP-38 |
| R-1.2 | EP-01, EP-02, EP-06, EP-07, EP-08, EP-09, EP-38 |
| R-1.3 | EP-10, EP-11 |
| R-1.4 | EP-01, EP-02, BVA-01, BVA-02, BVA-03 |
| R-1.5 | EP-01, EP-12, EP-13, Aşama 4 hesap numarası çakışma testi (H-14) |
| R-1.6 | EP-01, EP-02, EP-10, EP-11, BVA-02 |
| R-1.7 | EP-01 |
| R-2.1 | EP-14 |
| R-2.2 | BVA-04, BVA-05, BVA-06 |
| R-2.3 | EP-16, EP-17 |
| R-2.4 | EP-48, BVA-13, BVA-14, BVA-15, BVA-16, BVA-17, BVA-18, KT-09, KT-10 |
| R-2.5 | EP-48, BVA-06, BVA-13, BVA-14, BVA-16, BVA-17, KT-10 |
| R-2.6 | EP-29, EP-48, BVA-06, BVA-13, BVA-14, BVA-16, BVA-17, KT-10 |
| R-2.7 | EP-16, EP-17, BVA-04, BVA-05, BVA-15, BVA-18, KT-09 |
| R-3.1 | EP-15 |
| R-3.2 | BVA-07, BVA-08, BVA-09 |
| R-3.3 | EP-18, EP-19 |
| R-3.4 | BVA-19, BVA-20, BVA-21 |
| R-3.5 | EP-43, EP-44, EP-45, EP-46, EP-47, EP-49, BVA-25, BVA-26, BVA-27, BVA-28, BVA-29, BVA-30, KT-11, KT-12 |
| R-3.6 | BVA-09, BVA-19, BVA-20, BVA-25, BVA-26, BVA-28, BVA-29, KT-12 |
| R-3.7 | EP-29, EP-43, EP-49, BVA-09, BVA-19, BVA-20, BVA-25, BVA-26, BVA-28, BVA-29, KT-12 |
| R-3.8 | EP-18, EP-19, EP-29, EP-43, EP-49, BVA-07, BVA-08, BVA-21, BVA-27, BVA-30, KT-11 |
| R-4.1 | BVA-10, BVA-11, BVA-12 |
| R-4.2 | KT-01, KT-02, KT-03 |
| R-4.3 | BVA-22, KT-05, KT-06, KT-07, KT-08 |
| R-4.4 | KT-04 |
| R-4.5 | BVA-22, BVA-23, BVA-24, KT-07 |
| R-4.6 | EP-45, EP-46, BVA-12, BVA-22, BVA-23 |
| R-4.7 | EP-45, EP-46, BVA-12, BVA-22, BVA-23 |
| R-4.8 | EP-45, EP-46 |
| R-5.1 | ST-01, ST-05, ST-09 |
| R-5.2 | ST-01 |
| R-6.1 | ST-02, ST-06, ST-10 |
| R-6.2 | ST-06 |
| R-7.1 | ST-03, ST-07, ST-11 |
| R-7.2 | ST-03, ST-04, ST-07, ST-08 |
| R-7.3 | ST-03, ST-07 |
| R-7.4 | ST-09, ST-10, ST-11 |
| R-8.1 | EP-20, EP-21, EP-24 |
| R-8.2 | EP-22, EP-23, EP-24 |
| R-8.3 | EP-22, EP-23, EP-24, BVA-31, BVA-32, BVA-33, BVA-34, BVA-35, BVA-36 |
| R-8.4 | EP-22, EP-23, EP-24, BVA-31, BVA-32, BVA-33, BVA-34, BVA-35, BVA-36 |
| R-8.5 | EP-22, EP-23, EP-24, BVA-31, BVA-32, BVA-33, BVA-34, BVA-35, BVA-36 |
| R-9.1 | EP-32, EP-37 |
| R-9.2 | EP-29, EP-36 |
| R-9.3 | EP-29, EP-36 |
| R-9.4 | EP-01, EP-30, EP-31 |
| R-10.1 | EP-12, EP-13, EP-30, EP-31 |
| R-10.2 | EP-33 |

| API Referansı’ndaki uç nokta | Başarı vakası | Ret vakası |
| --- | --- | --- |
| `POST /api/accounts` | EP-01, EP-02 | EP-03–EP-09, BVA-01 |
| `GET /api/accounts` | EP-34, EP-35 | Belgede tanımlı ret girdisi yok |
| `GET /api/accounts/{accountNumber}` | EP-12, EP-30, EP-31 | EP-33 |
| `POST /api/accounts/{accountNumber}/deposit` | BVA-06, BVA-14, BVA-17 | EP-14, EP-16, EP-17, EP-39, BVA-04, BVA-15 |
| `POST /api/accounts/{accountNumber}/withdraw` | BVA-09, BVA-20, BVA-26 | EP-15, EP-18, EP-19, EP-40, BVA-08, BVA-21, BVA-27 |
| `POST /api/accounts/{accountNumber}/freeze` | ST-01 | EP-26, ST-05, ST-09 |
| `POST /api/accounts/{accountNumber}/unfreeze` | ST-06 | EP-27, ST-02, ST-10 |
| `POST /api/accounts/{accountNumber}/close` | ST-03, ST-07 | EP-28, ST-04, ST-08, ST-11 |
| `POST /api/accounts/{accountNumber}/interest` | EP-22–EP-24, BVA-31–BVA-36 | EP-20, EP-21, EP-25 |
| `GET /api/accounts/{accountNumber}/transactions` | EP-01, EP-29–EP-31 | EP-32 |
| `POST /api/transactions/transfer` | BVA-12, BVA-22, BVA-23 | KT-01–KT-08, BVA-10, BVA-11, BVA-24, EP-41 |
| `GET /api/transactions/{accountNumber}` | EP-36 | EP-37 |

**Gözlem sınırları.** Mevcut olmayan hesap için işlem geçmişi API’si de 404 döndürür. Bu yüzden §6’daki işlem kaydı oluşturulmaması kuralı, o hesap numarası için yalnızca bu API çağrılarıyla doğrudan gözlenemez. §7 beklenmeyen sunucu hatasını 500 olarak tanımlar. Belgede 500’ü deterministik olarak üreten bir istek girdisi verilmemiştir. G-1 kuruşu en küçük birim olarak tanımlar. Kuruştan küçük API girdilerinde ret veya yuvarlama davranışı belgede açıkça tanımlanmamıştır. EP-13, eşzamanlı küçük bir örneklemde numara çakışması olup olmadığını gözler. Sonlu örneklem R-1.5’in bütün olası eşzamanlı istekler için geçerli olduğunu ispatlayamaz.

### 3. Beyaz kutu test sonuçları

Şablondaki `AccountServiceWhiteBoxTest` sınıfında 4 boş test metodu var. Başlangıç koşusunda `target/site/jacoco/jacoco.csv` ve `target/site/jacoco/index.html` üretildi. CSV’ye göre `service` paketinde 48 dalın 11’i çalıştı (%22,92). Bu ölçüm yalnızca şablona ait.

#### 3.1 Mevcut sistem mimarisi

| Katman | Gerçek sorumluluk ve bağlantı |
| --- | --- |
| Uygulama ve HTTP | `BankAccountApplication` Spring Boot bileşenlerini başlatır. `AccountController` hesap açma, sorgulama, yatırma, çekme, durum, faiz ve geçmiş yollarını sunar. `TransactionController` transferi ve alternatif geçmiş yolunu sunar. İki controller da kurucu üzerinden `AccountService` alır. [Uygulama](../src/main/java/tr/edu/sakarya/bil002/BankAccountApplication.java#L6-L10) · [AccountController](../src/main/java/tr/edu/sakarya/bil002/controller/AccountController.java#L25-L88) · [TransactionController](../src/main/java/tr/edu/sakarya/bil002/controller/TransactionController.java#L21-L44) |
| İstek ve hata modelleri | `AccountCreateRequest` alanları servise taşır. `DepositRequest` ve `WithdrawRequest` tutarı, `TransferRequest` iki hesap numarasını ve tutarı taşır. Yatırma, çekme ve transferde `@Valid` temel alan doğrulamasını tetikler. Hesap ve geçmiş için entity’ler JSON’a dönüştürülür. Transfer, başarı alanlarını bir `Map` ile döndürür. `ApiError` hata gövdesidir. [DTO paketi](../src/main/java/tr/edu/sakarya/bil002/dto) · [AccountController](../src/main/java/tr/edu/sakarya/bil002/controller/AccountController.java#L35-L63) · [TransactionController](../src/main/java/tr/edu/sakarya/bil002/controller/TransactionController.java#L31-L43) |
| İş kuralları | `AccountService` hesapları `AccountRepository` üzerinden alır ve günceller. Yatırma, çekme, transfer, durum geçişi ve faiz kuralları burada. `TransactionService` işlem kaydı yazma, geçmişi okuma ve çekim toplamını hesaplama işlerini `TransactionRepository` ile yürütür. Kurucu enjeksiyonu bu bağımlılıkları kurar. [AccountService](../src/main/java/tr/edu/sakarya/bil002/service/AccountService.java#L36-L56) · [TransactionService](../src/main/java/tr/edu/sakarya/bil002/service/TransactionService.java#L23-L50) |
| Veri erişimi ve model | Spring Data JPA, iki `JpaRepository` arayüzünü gerçekleştirir. `Account` modeli `accounts`, `Transaction` modeli `transactions` tablosuna karşılık gelir. İşlem hesabının bağlantısı `accountNumber` metin alanıyla kurulur. Her tablonun ayrı, veritabanının ürettiği `id` alanı vardır. Geçmiş tarih ve ardından ID azalan sırada sorgulanır. [AccountRepository](../src/main/java/tr/edu/sakarya/bil002/repository/AccountRepository.java#L10-L14) · [TransactionRepository](../src/main/java/tr/edu/sakarya/bil002/repository/TransactionRepository.java#L12-L19) · [Account](../src/main/java/tr/edu/sakarya/bil002/model/Account.java#L16-L41) · [Transaction](../src/main/java/tr/edu/sakarya/bil002/model/Transaction.java#L15-L59) |
| Hatalar | `GlobalExceptionHandler`, hesap bulunamadı istisnasını 404’e, girdi ve gövde hatalarını 400’e, durum hatasını 409’a, yetersiz bakiye ve limit hatalarını 422’ye çevirir. Tanımlı bir HTTP durumu taşıyan diğer hataları iletir veya 500 üretir. [GlobalExceptionHandler](../src/main/java/tr/edu/sakarya/bil002/exception/GlobalExceptionHandler.java#L21-L74) |
| Çalışma ve test ortamı | Uygulama H2 bellek veritabanını ve Hibernate `create-drop` ayarını kullanır. Kara kutu testleri Spring bağlamında MockMvc üzerinden istek gönderir. Normal test verisi ve boş liste vakası ayrı H2 veritabanlarına yönelir. Maven Surefire JUnit 5 ve Cucumber’ı çalıştırır, JaCoCo yürütme verisini ölçer. [application.properties](../src/main/resources/application.properties#L1-L20) · [Kara kutu test desteği](../src/test/java/tr/edu/sakarya/bil002/blackbox/BankAccountBlackBoxSupport.java#L26-L44) · [pom.xml](../pom.xml#L83-L127) |

**Yatırma akışı.** `AccountController.deposit`, `DepositRequest.amount` alanını `AccountService.deposit` metoduna geçirir. Servis hesabı repository’den getirir, tutarı, durumu ve limiti denetler. Bakiye güncellenir ve `TransactionService.record` üzerinden DEPOSIT kaydı yazılır. [Controller](../src/main/java/tr/edu/sakarya/bil002/controller/AccountController.java#L54-L58) · [Servis](../src/main/java/tr/edu/sakarya/bil002/service/AccountService.java#L77-L90) · [Kayıt](../src/main/java/tr/edu/sakarya/bil002/service/TransactionService.java#L29-L35)

**Transferin işlem sınırı.** `AccountService.transfer` iki hesabı okur, kontrolleri yapar, kaynağın bakiyesini düşürüp hedefe ekler ve her iki tarafın kaydını yazar. Controller çağrısı Spring’in `@Transactional` servis sınırından geçer. `TransactionService.record` varsayılan yayılımla aynı işlemin parçası olur. Bir çalışma zamanı istisnası bu işlem sınırını geri almaya zorlar. Aşama 4 testi ikinci işlem kaydında oluşan veritabanı hatasıyla bu davranışı doğruladı. [Transfer](../src/main/java/tr/edu/sakarya/bil002/service/AccountService.java#L109-L128) · [İşlem kaydı](../src/main/java/tr/edu/sakarya/bil002/service/TransactionService.java#L29-L35)

#### 3.2 Beyaz kutu test sonuçları ve EP-47

Şablondaki dört boş metot doğrudan servis dallarını ve transferin geri alınmasını doğrulayan dört testle tamamlandı. Faiz ve günlük limit eşiklerinin kara kutu kontrolleri önceki grupta yer alıyor. Tarih filtresi ve hesap numarası için üç beyaz kutu testi daha eklendi. Test sınıfları ayrı bellek içi H2 veritabanları kullanır.

| Kontrol | Düzenek | Sonuç |
| --- | --- | --- |
| Üç `amount == null` dalı | `AccountServiceWhiteBoxTest` doğrudan `deposit`, `withdraw` ve `transfer` çağırır. Spring MVC ve DTO doğrulaması bu çağrıların dışında. | Üçü de geçti. `IllegalArgumentException`, başlangıç bakiye ve durumları ile geçmişler doğrulandı. |
| EP-47, önceki gün | `oncekiGununBasariliCekimiBugunkuLimiteSayilmaz` uygulamanın JVM yerel saat diliminde bugünün başlangıcından bir saniye önceye H2 çekim kaydı yerleştirir. | **H-13.** Önceki 5.000 TL, 0 TL olması gereken bugünkü toplama dahil edildi. Yeni 5.000 TL isteği reddedildi. |
| Bugünün başlangıcı ve filtreler | `bugunGeceYarisiBasariliCekimiHesapTipVeDurumaGoreToplanir` bugünün 00:00:00 anına SUCCESS, FAILED, TRANSFER ve başka hesaba ait kayıtlar yerleştirir. | Geçti. İlgili iki SUCCESS çekim toplamı 1.200 TL. 3.800 TL daha kabul edildi ve sonraki 0,01 TL reddedildi. |
| Çakışma | `createAccount_ayniNumaraAdayiIkiAyriHesabaKaydedilemez` testinde iki gerçek `Random` örneğine aynı tohum verilir. Gerçek servis, repository ve H2 saklama yolu kullanılır. | **H-14.** İki ayrı kalıcı hesap kimliği oluştu. Kaydedilen iki satırda da hesap numarası 3618334858’di. |
| Transfer geri alma | `transfer_ikinciKayitReddedilinceIkiHesapVeGecmisGeriAlinir` testinde geçici H2 CHECK kısıtı yalnız hedef hesabın TRANSFER kaydını reddeder. Test metodu kendi transaction’ını açmaz. | Geçti. Kısıt ihlali hedef kaydında görüldü. Ayrı sorgularda 1.100 TL ve 550 TL bakiyeler ile başlangıçtaki iki geçmiş kaydı korundu. |

EP-47’nin tarih ve limit koşulları iki servis testiyle ayrıldı. Başarısız çekim kaydının oluşumu H-09’u yakalayan önceki testlerde izleniyor. Zaman damgaları sistem saatini değiştirmeden hazırlanır. Surefire JVM bölgesini `Europe/Istanbul` olarak kaydetti. `Transaction.setTimestamp` ile girilmiş zaman `@PrePersist` sırasında korunur. [Tarih alanı](../src/main/java/tr/edu/sakarya/bil002/model/Transaction.java#L56-L60) · [Servis testleri](../src/test/java/tr/edu/sakarya/bil002/whitebox/TransactionServiceWhiteBoxTest.java)

#### 3.3 Aşama 3 JaCoCo ölçümü ve kapsanmayan dallar

Normal ve `hata` koşuları yeni bir JaCoCo veri dosyasına yazıldı. İlk koşudan normal grup ölçümü alındı. İkinci koşu aynı dosyaya eklendi ve iki oturumu içeren rapor `jacoco:report` ile üretildi.

| service paketi | Normal grup | Normal ve hata grupları |
| --- | ---: | ---: |
| Dal | 39/48 (%81,25) | **45/48 (%93,75)** |
| Satır | 115/121 | 121/121 |
| Bytecode talimatı | 591/622 | 622/622 |

Bu ölçümde eksik üç dal `AccountService` içindeki kısa devre koşullarındaydı. `TransactionService` için JaCoCo dal sayısı 0, satır kapsamı 14/14. Sayılar `target/asama-3/normal/jacoco.xml` ve `target/asama-3/birlesik/jacoco.xml` çıktılarından alındı.

| Metot ve satır | Birleşik dal durumu | Aşama 4 için koşul |
| --- | --- | --- |
| [`deposit`, 80](../src/main/java/tr/edu/sakarya/bil002/service/AccountService.java#L80) | 3/4. `amount == null` doğru dalı eksik. | Geçerli bir hesapla servisi doğrudan `null` tutarla çağır. `IllegalArgumentException`, değişmemiş bakiye ve yeni işlem kaydı oluşmadığını doğrula. |
| [`withdraw`, 96](../src/main/java/tr/edu/sakarya/bil002/service/AccountService.java#L96) | 3/4. `amount == null` doğru dalı eksik. | Geçerli bir hesapla doğrudan servis çağrısında `null` gönder. Aynı durum ve geçmiş kontrollerini çekim akışında yap. |
| [`transfer`, 111](../src/main/java/tr/edu/sakarya/bil002/service/AccountService.java#L111) | 3/4. `amount == null` doğru dalı eksik. | Geçerli iki hesap numarası kullanarak `null` tutarı doğrudan servise ver. Ret ve iki hesabın korunmasını doğrula. |

HTTP testlerinde DTO’ların `@NotNull` doğrulaması bu üç girdiyi servis çağrısından önce reddeder. Normal grupta ayrıca geçersiz yatırma/çekme tutarı, yetersiz çekim bakiyesi, yatırma limit aşımı ve iki türde günlük limit aşımı dalları eksik görünür. `hata` grubunun eklenmesi bu altı dalı kapsadı. Gün filtresi ve numara çakışması gibi mevcut kodda koşulu bulunmayan gereksinimler için ayrıca test kanıtı gerekir. [Yatırma DTO’su](../src/main/java/tr/edu/sakarya/bil002/dto/DepositRequest.java#L5-L8) · [Çekme DTO’su](../src/main/java/tr/edu/sakarya/bil002/dto/WithdrawRequest.java#L5-L8) · [Transfer DTO’su](../src/main/java/tr/edu/sakarya/bil002/dto/TransferRequest.java#L8-L15)

#### 3.4 Aşama 4 JaCoCo kapsamı

| Service paketi | Normal grup | Hata etiketli grup | Birleşik |
| --- | ---: | ---: | ---: |
| Dal kapsamı | 43/48 (%89,58) | 34/48 (%70,83) | **48/48 (%100)** |
| Satır kapsamı | 118/121 (%97,52) | 108/121 (%89,26) | 121/121 (%100) |
| JVM talimat kapsamı | 606/622 (%97,43) | 553/622 (%88,91) | 622/622 (%100) |

Normal ve `hata` grupları kendi `jacoco.exec` dosyalarına yazdı. `jacoco:merge` iki dosyayı okuyup yeni bir birleşik dosya üretti. JaCoCo XML’inde normal ve hata raporlarının her biri bir, birleşik rapor iki oturum içeriyor. Girdi dosyalarının SHA-256 değerleri birleştirme sonrasında aynı kaldı. Birleşik oranlar yürütme verisi üzerinden hesaplandı. `TransactionService` bytecode’unda JaCoCo dal sayacı yok. Satır ve JVM talimat kapsamı JaCoCo’nun ayrı ölçümleridir.

| Aşama 3’te eksik servis dalı | Aşama 4 testi | Birleşik sonuç |
| --- | --- | --- |
| [`deposit`, 80](../src/main/java/tr/edu/sakarya/bil002/service/AccountService.java#L80), `amount == null` | `AccountServiceWhiteBoxTest.deposit_nullTutarServisteReddedilir` | 4/4 |
| [`withdraw`, 96](../src/main/java/tr/edu/sakarya/bil002/service/AccountService.java#L96), `amount == null` | `AccountServiceWhiteBoxTest.withdraw_nullTutarServisteReddedilir` | 4/4 |
| [`transfer`, 111](../src/main/java/tr/edu/sakarya/bil002/service/AccountService.java#L111), `amount == null` | `AccountServiceWhiteBoxTest.transfer_nullTutarServisteReddedilir` | 4/4 |

Birleşik servis raporunda kapsanmayan dal kalmadı. Normal grubun beş eksik dalı negatif yatırma, geçersiz sayısal çekim, çekimde yetersiz bakiye, yatırma limit aşımı ve PREMIUM günlük çekim limitinin ret dallarıdır. Bu dallar hata etiketli vakalarda çalıştı. Dal kapsamı mevcut karar noktalarını ölçer. H-13 ve H-14, kapsam tam olmasına rağmen gerekli kontrollerin kodda yer almamasından kaynaklanıyor.

Aşama 4’ün birleşik CSV’si ve HTML servis paketi ekran görüntüsü `ae3ab0e` ile kaydedildi. Güncel teslim dosyaları Aşama 7 ölçümünden üretildi. [Aşama 4 CSV](https://github.com/berkayaydin246-lang/bil002-bankaccount-24010903030/blob/ae3ab0e57966dffaef89f7fa74194a2c56c00f80/docs/kapsama/jacoco.csv) · [Aşama 4 ekran görüntüsü](https://github.com/berkayaydin246-lang/bil002-bankaccount-24010903030/blob/ae3ab0e57966dffaef89f7fa74194a2c56c00f80/docs/img/jacoco-service.png)

#### 3.5 Nihai JaCoCo ölçümü

| Service paketi | Normal | Hata etiketli | Birleşik |
| --- | ---: | ---: | ---: |
| Dal | 53/56 (%94,64) | 34/56 (%60,71) | **56/56 (%100)** |
| Kaynak satırı | 134/135 (%99,26) | 108/135 (%80,00) | **135/135 (%100)** |
| JVM talimatı | 682/687 (%99,27) | 553/687 (%80,49) | **687/687 (%100)** |

Normal ve hata gruplarından bağımsız iki `.exec` dosyası üretildi. SHA-256 değerleri birleştirmeden önce ve sonra aynıydı. Birleşik raporda kapsanmayan servis dalı kalmadı. PDF’nin statement alanı için JaCoCo’nun ayrı kaynak satırı ve JVM talimatı sayaçları gösterildi. [Birleşik CSV](kapsama/jacoco.csv) · [Güncel JaCoCo ekran görüntüsü](img/jacoco-service.png) · [Yürütme verisi SHA-256 değerleri](test-kanitlari/maven-son-kosum.json)

16 Aralık 2026’da temiz klonda iki grup yeniden çalıştırıldı. Oluşan birleşik CSV repodaki dosyayla aynı çıktı.

![JaCoCo service paketi: 0/56 eksik dal, 135 satır, 687 talimat](img/jacoco-service.png)

%100 yalnız `service` paketine aittir. Bütün projede dal kapsamı 58/60 (%96,67), satır kapsamı 284/339 (%83,78).

#### 3.6 Servis dalları ve testleri

JaCoCo’nun `service` paketinde saydığı 56 dalın tamamı. `a || b` ve `a && b` koşullarında her alt koşul iki dal sayılır.

| Metot, satır | Dal (koşul) | Doğru sonucu çalıştıran test | Yanlış sonucu çalıştıran test | Dal | Kapsandı mı |
| --- | --- | --- | --- | ---: | --- |
| `createAccount`, 47 | `ownerName == null` veya `isBlank()` | EP-03, EP-04, EP-05 | EP-01 | 4/4 | Evet |
| `createAccount`, 50 | Tür STANDARD değil ve PREMIUM değil | EP-06, EP-07, EP-08, EP-09 | EP-01 (STANDARD), EP-02 (PREMIUM) | 4/4 | Evet |
| `createAccount`, 53 | `initialBalance != null` | EP-01 | EP-10, EP-11 | 2/2 | Evet |
| `deposit`, 80 | `amount == null` veya `amount < 0` | `deposit_nullTutarServisteReddedilir`, BVA-04 | BVA-06 | 4/4 | Evet |
| `withdraw`, 96 | `amount == null` veya `amount <= 0` | `withdraw_nullTutarServisteReddedilir`, BVA-07, BVA-08 | BVA-09 | 4/4 | Evet |
| `transfer`, 111 | `amount == null` veya `amount <= 0` | `transfer_nullTutarServisteReddedilir`, BVA-10, BVA-11 | BVA-12 | 4/4 | Evet |
| `transfer`, 118 | Kaynak bakiye < tutar | BVA-24 | BVA-22, BVA-23 | 2/2 | Evet |
| `freezeAccount`, 136 | Durum CLOSED | ST-09 | ST-01 | 2/2 | Evet |
| `unfreezeAccount`, 147 | Durum FROZEN değil | ST-02, ST-10 | ST-06 | 2/2 | Evet |
| `closeAccount`, 158 | Durum CLOSED | ST-11 | ST-03, ST-07 | 2/2 | Evet |
| `calculateInterest`, 171 | Tür PREMIUM | EP-23 | EP-22 | 2/2 | Evet |
| `requireActive`, 194 | Durum ACTIVE değil | EP-16, EP-17, EP-20, EP-21 | BVA-06, EP-24 | 2/2 | Evet |
| `validateTransferParties`, 201 | Kaynak ACTIVE değil | KT-05, KT-07 | BVA-12 | 2/2 | Evet |
| `ensureSufficientBalance`, 207 | Tutar >= bakiye | BVA-20, BVA-21 | BVA-19 | 2/2 | Evet |
| `checkDepositLimit`, 213 | Tür PREMIUM | BVA-16 | BVA-13 | 2/2 | Evet |
| `checkDepositLimit`, 214 | Tutar > limit | BVA-15, BVA-18 | BVA-14, BVA-17 | 2/2 | Evet |
| `checkDailyWithdrawalLimit`, 222 | Tür PREMIUM | BVA-28 | BVA-25 | 2/2 | Evet |
| `checkDailyWithdrawalLimit`, 223 | PREMIUM toplam >= limit | BVA-29, BVA-30 | BVA-28 | 2/2 | Evet |
| `checkDailyWithdrawalLimit`, 227 | STANDARD toplam > limit | BVA-27 | BVA-25, BVA-26 | 2/2 | Evet |
| `summarize`, 58 | Geçmişte sıradaki kayıt var | `totalsMultipleDepositsAndWithdrawalsForTheRequestedAccount` | `accountWithoutHistoryHasZeroTotalsEvenWithOpeningBalance` | 2/2 | Evet |
| `summarize`, 59 | Kayıt SUCCESS değil | `countsFailedEntriesWithoutAddingTheirAmounts` | `totalsMultipleDepositsAndWithdrawalsForTheRequestedAccount` | 2/2 | Evet |
| `summarize`, 62 | Tür DEPOSIT | `totalsMultipleDepositsAndWithdrawalsForTheRequestedAccount` | Aynı test, WITHDRAWAL kaydı | 2/2 | Evet |
| `summarize`, 64 | Tür WITHDRAWAL | `totalsMultipleDepositsAndWithdrawalsForTheRequestedAccount` | `countsOutgoingTransferIncomingTransferAndInterestWithoutAddingThemToAmounts` | 2/2 | Evet |

### 4. TDD uygulaması

#### 4.1 Hesap özeti sözleşmesi

`GET /api/accounts/{accountNumber}/summary` ilgili hesabın kalıcı geçmişini okur. Hesabı ve işlem kayıtlarını korur.

| Alan | Hesaplama |
| --- | --- |
| `accountNumber` | Sorgulanan hesap numarası |
| `totalDeposited` | SUCCESS durumundaki DEPOSIT kayıtlarının toplamı |
| `totalWithdrawn` | SUCCESS durumundaki WITHDRAWAL kayıtlarının toplamı |
| `transactionCount` | İlgili hesabın tüm kalıcı kayıtlarının sayısı |

Başlangıç bakiyesi, ayrı bir SUCCESS DEPOSIT kaydı varsa toplam yatırmaya katılır. Transfer ve faiz yalnızca kayıt sayısını etkiler. Kalıcı FAILED kayıtları da sayılır. Boş geçmiş üç sayısal alan için sıfır döndürür. Olmayan hesap mevcut JSON hata biçimiyle 404 döndürür. Tutar toplamları mevcut `Double` geçmiş değerlerinin ondalık karşılıklarından `BigDecimal` ile hesaplanır. [README’deki API sözleşmesi](../README.md#hesap-özeti--tdd-özelliği)

#### 4.2 RED, GREEN ve REFACTOR

| Aşama | Commit | Kanıt |
| --- | --- | --- |
| RED | `46073e122edad00752be03c07a8f59e75b1cbace` | Altı MockMvc testi derlendi. Beşi 200 yerine 404 aldı. Bulunmayan hesap testi 404 aldı ve beklenen hesap hatası yerine rota hatası gördü. Çalışma hatası ve atlanan test sayısı sıfır. |
| GREEN | `eaf69fbd29febbb45338395be3448b95995cf19c` | Controller, özet yanıtı ve mevcut geçmiş üzerinden toplam hesaplaması eklendi. Altı özet testi dahil 96 normal test geçti. Checkstyle sıfır ihlal bildirdi. |
| REFACTOR | `febc5ff8f080bf131f5f097dd54a0f9119642772` | Hesap varlığı `AccountService` tarafından kontrol edilir. `TransactionService.summarize` geçmişi bir kez tarar ve iki toplamı çıkarır. RED testleri aynı kaldı. Altı özet testi dahil 96 normal test yeniden geçti. |

RED koşusundan seçili gerçek çıktı

```text
[ERROR] Tests run: 6, Failures: 6, Errors: 0, Skipped: 0
Status expected:<200> but was:<404>
JSON path "$.message" expected:<Hesap bulunamadı: {hesapNo}> but was:<No static resource api/accounts/{hesapNo}/summary.>
```

MockMvc vakaları boş geçmişi ve başlangıç bakiyesini, birden çok yatırma ve çekimi ve hesaplar arası ayrımı doğrular. Ayrı vakalar iki yöndeki transferleri, faizi, kontrollü FAILED kayıtlarını, mevcut olmayan hesabı ve dondurulmuş hesabın kalıcı verilerinin korunmasını kapsar. [MockMvc testleri](../src/test/java/tr/edu/sakarya/bil002/integration/AccountSummaryIntegrationTest.java) · [Maskelenmiş kalıcı RED çıktısı](test-kanitlari/tdd-red.txt)

Paketlenmiş uygulama yerelde çalıştırıldı. 1.000 TL açılış bakiyesi olan hesaba 100,10 ve 40,20 TL yatırıldı. 30,10 ve 5,20 TL çekildi. Özetin gerçek 200 yanıtı aşağıdadır. Ayrı bir bulunmayan hesap isteği 404 döndürdü. Ham yanıtlar ve aşama günlükleri yerelde `target/asama-5` altında.

```json
{"accountNumber":"{hesapNo}","totalDeposited":140.3,"totalWithdrawn":35.3,"transactionCount":4}
```

#### 4.3 Son test ve kapsam ölçümü

| Kontrol | Sonuç |
| --- | --- |
| Özet MockMvc testleri | 6/6 geçti |
| `mvn test -DexcludedGroups=hata` | 96 geçti, 0 başarısız, 0 çalışma hatası, 0 atlanan. Üç boş entegrasyon şablonu dahil. |
| `mvn test -Dgroups=hata` | H-01–H-14 için 37 beklenen assertion başarısızlığı, 0 çalışma hatası, 0 atlanan |
| `mvn checkstyle:check` | 0 ihlal |

| Service paketi | Normal grup | Hata etiketli grup | Birleşik |
| --- | ---: | ---: | ---: |
| Dal kapsamı | 51/56 (%91,07) | 34/56 (%60,71) | 56/56 (%100) |
| Satır kapsamı | 132/135 (%97,78) | 108/135 (%80,00) | 135/135 (%100) |
| JVM talimat kapsamı | 671/687 (%97,67) | 553/687 (%80,49) | 687/687 (%100) |

Özetin geçmiş döngüsü ve filtre koşulları servis dal toplamını 48’den 56’ya çıkardı. İki grubun bağımsız JaCoCo dosyaları SHA-256 kontrolünden sonra birleştirildi. Aşama 5’e ait CSV ve tarayıcı görüntüsü `63d4c27` commit’inde kayıtlı. [Aşama 5 JaCoCo CSV](https://github.com/berkayaydin246-lang/bil002-bankaccount-24010903030/blob/63d4c2792582ef6f35512cda7b67c427262bfff9/docs/kapsama/jacoco.csv) · [Aşama 5 ekran görüntüsü](https://github.com/berkayaydin246-lang/bil002-bankaccount-24010903030/blob/63d4c2792582ef6f35512cda7b67c427262bfff9/docs/img/jacoco-service.png)

### 5. BDD senaryoları

Surefire, mevcut `CucumberRunnerTest` ve Cucumber 7.18.1 JUnit Platform motoruyla `src/test/resources/features` altındaki altı dosyayı keşfetti. Ortak iş adımları, mevcut `CucumberSpringConfiguration` bağlamını kullanan `BankAccountDavranisAdimlari` sınıfında. Her yeni senaryo kendi hesaplarını oluşturuyor. İlk müşteri adımı önceki hesabın veya hata durumunun bu senaryoya taşınmadığını doğruluyor. Şablondaki örneğin iki senaryosu da geçti. [Runner](../src/test/java/tr/edu/sakarya/bil002/bdd/CucumberRunnerTest.java) · [Ortak adımlar](../src/test/java/tr/edu/sakarya/bil002/bdd/BankAccountDavranisAdimlari.java)

| Feature | Sınanan iş davranışı | Tanım | Taslak | Örnek satırı | Koşan | Geçti | `@hata` | Gereksinim ve bulgu |
| --- | --- | ---: | ---: | ---: | ---: | ---: | ---: | --- |
| [para_yatirma.feature](../src/test/resources/features/para_yatirma.feature) | İki hesap türünde üst sınıra eşit ve bir kuruş fazla yatırma, sıfır tutarın reddi | 3 | 2 | 4 | 5 | 4 | 1 | R-2.2, R-2.4–R-2.6, G-4 · H-08 |
| [para_cekme.feature](../src/test/resources/features/para_cekme.feature) | Birikimli günlük sınır, yetersiz bakiye, tam bakiye, dondurulmuş hesaptan çekim | 4 | 0 | 0 | 4 | 2 | 2 | R-3.3–R-3.7, G-4 · H-05, H-07 |
| [transfer.feature](../src/test/resources/features/transfer.feature) | İki hesabın bakiyesi ve kaydı, dondurulmuş kaynak, aktif olmayan hedefler ve kendine transfer | 4 | 1 | 2 | 5 | 2 | 3 | R-4.3–R-4.7, G-4, G-5 · H-11, H-12 |
| [hesap_durumu.feature](../src/test/resources/features/hesap_durumu.feature) | Dondurma ve çözme, kapalı hesabı açma girişimi, tekrar dondurma ve bakiyeli hesabı kapatma | 4 | 1 | 2 | 5 | 2 | 3 | R-5.1–R-5.2, R-6.1–R-6.2, R-7.2, G-4 · H-03, H-04 |
| [faiz_hesaplama.feature](../src/test/resources/features/faiz_hesaplama.feature) | İki faiz oranı, FROZEN/CLOSED hesabın reddi ve yarım kuruş yuvarlama | 3 | 3 | 6 | 6 | 4 | 2 | R-8.1–R-8.5, G-4 · H-10 |
| [ornek_senaryo.feature](../src/test/resources/features/ornek_senaryo.feature) | Geçerli yatırma ve dondurulmuş hesaba yatırma girişimi | 2 | 0 | 0 | 2 | 2 | 0 | R-2.3, R-2.5–R-2.6 |
| **Toplam** | | **20** | **7** | **14** | **27** | **16** | **11** | **8 mevcut hata** |

Beş yeni dosya 18 senaryo tanımı içeriyor. Bunların yedisi `Senaryo taslağı`, `Örnekler` tablolarında toplam 14 veri satırı var. On bir tekil tanımla birlikte **25 yeni çalıştırma** oluştu. Yeni vakaların 10’u kabul, 15’i ret davranışını sınadı. `@hata` yalnızca ilgili senaryo veya taslağa verildi. Aynı taslak altındaki tüm örnekler aynı bulguyu sınar.

| Yerel Maven koşusu | Cucumber | JUnit ve toplam |
| --- | --- | --- |
| `mvn test -Dtest=CucumberRunnerTest` | 27 koştu. 16 geçti, 11 bilinen hatada başarısız. | Runner koşusu |
| `mvn test -DexcludedGroups=hata` | 16/16 geçti. Etiketli senaryo çalışmadı. 56 adım geçti. | 94 diğer çalışma dahil 110/110 geçti. |
| `mvn test -Dgroups=hata` | Yalnız 11 etiketli senaryo koştu ve beklenen assertion’larda başarısız oldu. 24 adım geçti, 11 adım başarısız oldu. | 37 hata etiketli JUnit ile birlikte 48 assertion başarısızlığı. |

Cucumber HTML olayları ve Surefire XML karşılaştırıldı. İki filtre grubu çakışmadı ve birleşimleri 27 senaryonun tamamını kapsadı. Tanımsız, belirsiz, bekleyen ve atlanan adım sayıları sıfır. Sekiz mevcut hata yeniden doğrulandı. Yerel HTML raporları `target/asama-6/final/normal/cucumber-report.html` ve `target/asama-6/final/hata/cucumber-report.html` konumlarında. İki rapordan çıkarılan senaryo kimliği, örnek satırı ve sonuç kanıtı `target/asama-6/final/cucumber-sonuclar.json` dosyasında. [Repoda saklanan senaryo ve adım sonuçları](test-kanitlari/bdd-sonuclari.json)

#### 5.1 Aşama 6 JaCoCo ölçümü

| Service paketi | Normal grup | Hata grubu | Birleşik |
| --- | ---: | ---: | ---: |
| Dal kapsamı | 53/56 (%94,64) | 34/56 (%60,71) | 56/56 (%100) |
| Satır kapsamı | 134/135 (%99,26) | 108/135 (%80,00) | 135/135 (%100) |
| JVM talimat kapsamı | 682/687 (%99,27) | 553/687 (%80,49) | 687/687 (%100) |

Normal gruba yatırma limiti aşımı ve yetersiz çekim bakiyesi yolları eklendi. Bağımsız yürütme dosyaları birleştirildi ve her girdinin SHA-256 değeri korundu. Birleşik kapsam hâlâ 56/56. Teslim CSV’si yeni birleşik rapordan, ekran görüntüsü onun HTML servis paketi sayfasından yeniden kaydedildi. Her iki dosyanın SHA-256 değeri Aşama 5 teslimiyle aynı. [JaCoCo CSV](kapsama/jacoco.csv) · [JaCoCo ekran görüntüsü](img/jacoco-service.png)

### 6. Entegrasyon ve API testleri

#### 6.1 Uç nokta kapsamı

PDF sayfa 19–22, `docs/API.md` ve iki controller karşılaştırıldı. Orijinal 12 uç nokta ve TDD ile eklenen bir uç nokta aşağıda. `{no}`, `accountNumber` yol parametresidir. Hata kodları PDF ve gereksinimler §7’den alınmıştır. Tablo belgelenen kodları listeler. MockMvc sütunları bu aşamada seçilen vakaların beklenen ve gerçekleşen kodlarını gösterir.

Hesap JSON’unda sayısal `id` ve bakiye, metin hesap numarası, sahip adı, tür, durum ve ISO zaman alanları beklenir. Geçmiş dizisinin elemanlarında sayısal `id`, tutar ve bakiye, metin hesap numarası, işlem türü, işlem durumu, açıklama ve zaman damgası denetlendi. API hata gövdesinin `timestamp`, `status`, `error`, `message` ve `path` alanları doğrulandı.

| Orijinal uç nokta | Yol parametresi veya gövde | Başarı kodu ve JSON beklentisi | Belgelenen ret | MockMvc sonucu (beklenen → gerçekleşen) | Gereksinim |
| --- | --- | --- | --- | --- | --- |
| `POST /api/accounts` | `ownerName`, `accountType`, isteğe bağlı `initialBalance` | 201, ACTIVE hesap ve yeni numara | 400, geçersiz ad, tür veya bakiye | API-01 201→201, API-02 400→400, API-03 400→201 (H-01) | R-1.1–R-1.7 |
| `GET /api/accounts` | Parametre ve gövde yok | 200, hesap nesneleri dizisi | Belge bu listeleme için ret koşulu tanımlamıyor | API-04 200→200, dönen dizi yeni hesapları içerdi | API Referansı, G-3 |
| `GET /api/accounts/{no}` | `no` | 200, istenen hesap | 404, hesap yok | API-05 200→200, API-06 404→200 ve boş gövde (H-02) | R-10.1–R-10.2 |
| `POST /api/accounts/{no}/deposit` | `no`, `amount` | 200, güncel bakiye ve SUCCESS geçmiş kaydı | 400 eksik/geçersiz, 404 hesap yok, 409 durum, 422 limit | API-07 200→200, API-08 400→400, API-09 422→422, API-10 400→200 (H-08) | R-2.1–R-2.7, G-4 |
| `POST /api/accounts/{no}/withdraw` | `no`, `amount` | 200, güncel bakiye ve SUCCESS geçmiş kaydı | 400 eksik/geçersiz, 404 hesap yok, 409 durum, 422 bakiye/limit | API-11 200→200, API-12 422→422, API-13 409→200 (H-07) | R-3.1–R-3.8, G-4 |
| `POST /api/accounts/{no}/freeze` | `no`, gövde yok | 200, FROZEN ve mevcut bakiye | 404 hesap yok, 409 geçersiz başlangıç durumu | API-14 200→200, API-15 409→200 (H-03) | R-5.1–R-5.2, §4.2, §6 |
| `POST /api/accounts/{no}/unfreeze` | `no`, gövde yok | 200, ACTIVE ve mevcut bakiye | 404 hesap yok, 409 FROZEN dışı durum | API-16 200→200, API-17 409→409 | R-6.1–R-6.2, §4.2, §6 |
| `POST /api/accounts/{no}/close` | `no`, gövde yok | 200, CLOSED ve sıfır bakiye | 404 hesap yok, 409 kapalı hesap veya sıfır dışı bakiye | API-18 200→200, API-19 409→200 (H-04) | R-7.1–R-7.4, G-4, §6 |
| `POST /api/accounts/{no}/interest` | `no`, gövde yok | 200, faiz eklenmiş hesap ve INTEREST kaydı | 404 hesap yok, 409 aktif olmayan hesap | API-20 200→200, API-21 409→409, API-22 200→200 ama faiz ve bakiye yanlış (H-10) | R-8.1–R-8.5, G-4 |
| `GET /api/accounts/{no}/transactions` | `no` | 200, yalnız ilgili hesabın yeni → eski işlem dizisi | 404, hesap yok | API-27a 200→200, API-28a 404→404, API-29 çekim 422→422 ve geçmiş 200→200 ama FAILED kayıt eksik (H-09) | R-9.1–R-9.4, R-3.8, §6 |
| `POST /api/transactions/transfer` | `fromAccount`, `toAccount`, `amount` | 200, başarı mesajı, kaynak, hedef, tutar. İki bakiye ve geçmiş güncellenir. | 400 eksik/geçersiz veya aynı hesap, 404 hesap yok, 409 durum, 422 bakiye | API-23 200→200, API-24 409→409, API-25 400→200 (H-11), API-26 409→200 (H-12) | R-4.1–R-4.8, G-4–G-5 |
| `GET /api/transactions/{no}` | `no` | 200, alternatif işlem geçmişi dizisi | 404, hesap yok | API-27b 200→200, API-28b 404→404 | R-9.1–R-9.4, API Referansı |

| TDD ile eklenen uç nokta | Yol parametresi | Başarı kodu ve JSON beklentisi | Ret | MockMvc sonucu |
| --- | --- | --- | --- | --- |
| `GET /api/accounts/{no}/summary` | `no` | 200, `accountNumber`, `totalDeposited`, `totalWithdrawn`, `transactionCount` | 404, hesap yok | Mevcut 6 test geçti. 200 ve 404 senaryoları, toplama kuralları ve kalıcı verinin korunması doğrulandı. Sözleşme Bölüm 4.1’de. |

#### 6.2 MockMvc

Şablondaki üç metot tamamlandı. Aşama 7’de 31 entegrasyon vakası çalıştı. 21’i geçti, 10’u H-01–H-14 kapsamındaki mevcut hataları gösterdi. Altı hesap özeti testiyle birlikte entegrasyon grubunda 37 çalıştırma var. Gerçek Spring ve JPA/H2 bağlamında her bağımsız vaka kendi verisini hazırladı. Kapatma, dondurma, çekim ve transfer retlerinde uygun olan vakalar HTTP yanıtından sonra durumu, bakiyeyi ve geçmişi tekrar sorguladı.

Tüm normal Maven grubunda 128 test geçti. Hata grubunda 58 beklenen assertion başarısızlığı ve 0 çalışma hatası oluştu. Her iki grupta atlanan test sayısı sıfır. Checkstyle 0 ihlal bildirdi. [Hesap testleri](../src/test/java/tr/edu/sakarya/bil002/integration/AccountControllerIntegrationTest.java) · [Transfer ve geçmiş testleri](../src/test/java/tr/edu/sakarya/bil002/integration/TransactionControllerIntegrationTest.java) · [Özet testleri](../src/test/java/tr/edu/sakarya/bil002/integration/AccountSummaryIntegrationTest.java)

#### 6.3 Postman ile gerçek yerel HTTP koşusu

Postman Collection v2.1 dosyası resmi JSON Schema ile doğrulandı ve Newman 6.2.3 ile içe alınıp çalıştırıldı. Sekiz klasör, 23 bağımsız senaryo akışı ve 81 hazırlık, test ve doğrulama isteği var. Hesap numaraları hazırlık yanıtından alınır ve `pm.environment.set` ile ortam değişkenine yazılarak sonraki isteklere `{{hesapNo}}` biçiminde taşınır. Yeni akış önceki hesap değişkenlerini temizler. Başarısız hazırlık, sonraki bağımsız senaryoya taşınmaz. `[H-xx]` işaretli istekler mevcut kusurlar için beklenen API sözleşmesini doğrular.

| Ölçüm | Yerel gerçekleşen |
| --- | ---: |
| Gerçek HTTP isteği | 81 |
| Tüm assertion’ları geçen istek | 64 |
| Bilinen kusuru gösteren istek | 17 |
| Toplam `pm.test` assertion’ı | 162 |
| Geçen / başarısız assertion | 137 / 25 |
| Ağ veya script hatası | 0 |
| Gözlenen HTTP kodları | 200 × 51, 201 × 22, 400 × 2, 404 × 3, 409 × 2, 422 × 1 |

Normal beklentileri karşılayan 4xx yanıtları geçen istekler arasındadır. Başarısız 25 assertion’ın tamamı işaretli 17 isteğe ve mevcut 10 hata kaydına aittir. Newman çıkış kodu 1, beklenen assertion başarısızlıklarını yansıtıyor. Her isteğin şablon yolu, beklenen ve gerçek kodu ve assertion sonucu paylaşılabilir kanıtta yer alır. Ham Newman ve Maven çıktıları yerelde `target/asama-7` altında. [Postman koleksiyonu](postman/bankaccount.postman_collection.json) · [Yerel Newman kanıtı](test-kanitlari/postman-yerel-sonuclari.json)

| Ortam | Durum |
| --- | --- |
| Yerel | `http://localhost:8080`, [yerel ortam dosyası](postman/bankaccount.yerel.postman_environment.json). 16 Aralık 2026’da koleksiyon ve özet bölümü gerçek HTTP ile çalıştırıldı. |
| Canlı | Örnek ortamda `baseUrl` boş ve `runSummary=false`. 7 Aralık 2026’da 12 özgün uç noktaya 74 istek gönderildi, özet klasöründen istek çıkmadı. Sonuçlar §6.5’te. |

Hesap numaraları 8 Aralık’a kadar koleksiyon değişkeninde tutuluyordu. 16 Aralık’ta PDF §5.5’te istenen ortam değişkenine geçildi. Yerel yeniden koşumda 81 isteğin HTTP kodları ve assertion sonuçları öncekiyle aynı çıktı. §6.5’teki canlı kanıt, geçişten önceki koleksiyon sürümüne aittir ve canlı koşum yinelenmedi.

Özet klasörü yalnız yerel bir baseUrl ve `runSummary=true` ile açılır. Ayrı doğrulamada `runSummary=false` ile yedi öğe değerlendirildi ve **0 HTTP isteği** oluştu. [Boş canlı ortam örneği](postman/bankaccount.canli.example.postman_environment.json)

#### 6.4 Entegrasyon sonrası kapsam ölçümü

| Service paketi | Normal | Hata etiketli | Birleşik |
| --- | ---: | ---: | ---: |
| Dal kapsamı | 53/56 (%94,64) | 34/56 (%60,71) | 56/56 (%100) |
| Satır kapsamı | 134/135 (%99,26) | 108/135 (%80,00) | 135/135 (%100) |
| JVM talimat kapsamı | 682/687 (%99,27) | 553/687 (%80,49) | 687/687 (%100) |

JaCoCo iki bağımsız yürütme oturumundan birleşik rapor üretti ve her girdi dosyasının SHA-256 değeri korundu. CSV ve ekran görüntüsü güncel birleşik rapordan alındı. Birleşik ölçüm Aşama 6 ile aynı. [JaCoCo CSV](kapsama/jacoco.csv) · [JaCoCo ekran görüntüsü](img/jacoco-service.png)

#### 6.5 Canlı servis kabul ve keşif testi

PDF §5.9, Canlı Servis Rehberi (s. 23–25), Gereksinimler ve API Referansı temel alındı. Koşum 7 Aralık 2026’da 21:27:08–21:33:24 TSİ arasında öğrenciye ayrılan HTTPS servis örneğinde yapıldı. Özgün koleksiyon Newman 6.2.3 ile, ek kabul vakaları Node.js 24.14.0 HTTPS istemcisiyle çalıştırıldı.

| Canlı koşum | HTTP yanıtı | Geçen / başarısız istek | Geçen / başarısız assertion |
| --- | ---: | ---: | ---: |
| İlk erişim ve ek grup öncesindeki erişim kontrolü | 2 | 2 / 0 | 4 / 0 |
| Postman, PM-01–PM-74 | 74 | 57 / 17 | 123 / 25 |
| Ek kabul, CK-01–CK-16 | 86 | 67 / 19 | 169 / 24 |
| **Toplam** | **162** | **126 / 36** | **296 / 49** |

İki erişim kontrolü de HTTP 200 ve JSON dizi döndürdü. İlk ek kabul denemesi bağlantı kurulurken zaman aşımına uğradı. HTTP yanıtı ve assertion üretmeyen bu denemeyle birlikte toplam **163 bağlantı veya istek denemesi** kaydedildi. Ek grup yeni HTTPS bağlantısıyla yeniden başlatıldı ve tamamlanmış 74 Postman isteği tekrarlanmadı. Zaman aşımı erişim olayı olarak kaydedildi. Tamamlanan Postman ve ek kabul gruplarında ağ veya script hatası yoktu.

Postman, §6.1’deki **12 belgelenmiş uç noktanın** tamamına ulaştı ve PM-01–PM-74 çalıştı. Başarılı hesap açma isteklerinin 201 beklentisi korundu. `runSummary=false` ayarı ve klasör filtresiyle TDD özet bölümünden **0 HTTP isteği** gönderildi. Canlı HTTP kodları 200 × 102, 201 × 38, 400 × 5, 404 × 4, 409 × 6 ve 422 × 7 idi. Beklenen 4xx yanıtları ilgili isteklerin başarılı sonuçlarına dahil edildi.

| Ek vaka | Kapsadığı gereksinim ve davranış |
| --- | --- |
| CK-01–CK-02 | R-1.2–R-1.3, R-1.5–R-1.7, R-9.4, G-3 ve §7. Varsayılan bakiye, hesap numarası biçimi, açılış geçmişi, küçük harfli tür ve bozuk JSON |
| CK-03–CK-04 | R-2.4–R-2.7, G-4 ve §3, §6. STANDARD 10.000 TL ve PREMIUM 50.000 TL yatırma sınırları, bir kuruş üzeri, bakiye ve geçmiş |
| CK-05–CK-08 | R-3.2, R-3.4–R-3.8, G-4, G-6 ve §3, §6. Tam bakiye çekimi, aynı güne ait 5.000 ve 20.000 TL kümülatif limitler, sıfır çekim ve FAILED kayıt |
| CK-09–CK-11 | R-5.1–R-5.2, R-6.1, R-7.1–R-7.4, R-9.4 ve §4.2, §6. Dondurulmuş hesapta geçmiş ve kapatma, kapalı hesabın son durum olması |
| CK-12–CK-14 | R-4.3, R-4.8, R-3.5, G-4–G-5 ve §4.3. Kapalı hedef ve dondurulmuş kaynak, iki hesapta işlem sonrası sorgu, transferin çekim limitine dahil edilmemesi |
| CK-15–CK-16 | R-8.2–R-8.5, R-2.1, R-3.1 ve §7. PREMIUM faiz ve işlem kaydı, olmayan hesaba yatırma ve çekme |

Ek kabulde 16 vakanın 7’si tüm assertion’ları geçti. Kalan 9 vaka bilinen kusurları gösterdi. Hesap gerektiren akışlar kendi hesabını açtı. Bulunamayan hesap vakası, o anda listede bulunmadığı doğrulanan bir numara kullandı. CK-06’da STANDARD hesabın toplam 5.000 TL çekimi gerçekleşti, 5.000,01 TL’ye çıkacak deneme reddedildi ve FAILED kayıt eksik kaldı. CK-07’de PREMIUM hesabın toplamı 20.000 TL’ye çıkaran çekimi 422 ile reddedildi. CK-13’te dondurulmuş kaynak hesaptan transfer 409 ile reddedildi, iki bakiye ve geçmiş korundu. CK-14’te 6.000 TL transferden sonra aynı gün 5.000 TL STANDARD çekimi kabul edildi.

Canlı Postman ortamı örneğinden çalışma esnasında oluşturuldu. `canli-erisim.ps1` token’ı gizli istemden alır ve Git’in yok saydığı `target/asama-8/private/` altında Windows kullanıcı hesabına bağlı olarak şifreler. `canli-calistir.ps1` bu değeri yalnız Node alt sürecine geçirir. Her istek için öğrenci örneğinin yol ön eki ve belgelenmiş metot/yol doğrulandı. Newman raporlayıcıları kapalıydı. Canlı istekler tek akışta ve istekler arasında 650 ms beklemeyle gönderildi. Paylaşılabilir JSON, gerçek token ve hesap numaraları açısından tarandı. Kanıtta test kimlikleri, metot ve yol şablonları, HTTP durumları, assertion sonuçları ve ilgili bakiye ile geçmiş değerleri yer alır. [Yerel erişim kurulumu](postman/canli-erisim.ps1) · [Canlı çalıştırıcı](postman/canli-calistir.ps1) · [Ek vakalar](postman/canli-ek-vakalar.cjs) · [Maskelenmiş canlı kanıt](test-kanitlari/postman-canli-sonuclari.json)

7 Aralık 2026’daki yerel provada Newman 6.2.3, 74 isteğin tamamıyla 12 özgün uç noktaya ulaştı. 57 istek tüm assertion’ları geçti ve 17 istek bilinen kusurları gösterdi (123 geçti, 25 başarısız assertion). Sonuçlar PM-01–PM-74 için Aşama 7 kanıtıyla eşleşti. Özet klasöründen HTTP isteği çıkmadı. Ek 16 vaka 86 HTTP yanıtı aldı (67 geçen, 19 başarısız istek ve 169 geçen, 24 başarısız assertion). Ek başarısızlıklar H-04, H-05, H-06, H-09, H-10 ve H-12’nin yerel davranışlarını gösterdi. Her iki grupta ağ veya script hatası görülmedi. Prova kanıtı `target/asama-8/prova.json` altında tutuldu.

Canlı ve yerel koşumda karşılaştırılan 160 test isteğinin HTTP kodları, assertion sonuçları ve maskelenmiş gözlemleri aynıydı. H-01–H-12 canlıda yeniden doğrulandı. Yalnız canlı ortama özgü yeni bulgu görülmedi. G-6’nın gün değişimi ve R-1.5’in kontrollü çakışması, API üzerinden deterministik olarak doğrulanamadı. Transferin normal ve reddedilen yollarında iki hesabın bakiyesi ile geçmişi sorgulandı. G-5 için ikinci kayıt sırasında hata enjeksiyonu yalnız yerel beyaz kutu koşusunda uygulanabildi.

### 7. Performans testi sonuçları

PDF §5.6 ve Canlı Servis Rehberi §4 temel alındı. Apache JMeter 5.6.3 ve Temurin Java 17.0.21.1, Windows üzerinde CLI modunda çalıştırıldı. Canlı ölçümler öğrenciye ayrılan HTTPS servis örneğinde yapıldı. Kurulum ve son doğrulama API istekleri JMeter örneklerinden ayrıldı. [JMX test planı](../performans/bankaccount-yuk-testi.jmx) · [Yeniden çalıştırma ve parametreler](../performans/README.md)

#### 7.1 Yerel prova

Her akış 2 kullanıcı, 1 saniye ramp-up, 10 saniye üst süre, 400 ms aralık ve kullanıcı başına en fazla iki istekle çalıştırıldı. Yatırmada 4 yanıt da HTTP 200 döndürdü ve 4 SUCCESS kaydı oluştu. 1.000 TL + 4 × 10 TL hesabıyla beklenen 1.040 TL yerine 1.030 TL ölçüldü. Transferde 3 HTTP 200 ve 1 HTTP 500 gözlendi. H2 yerel günlüğünde SQLState `40001` ile kilitlenme ve rollback kaydedildi. İki hesabın 20.000 TL toplamı korundu. A ve B’nin bakiyeleri yönlü geçmişe göre sırasıyla +5 ve −5 TL saptı. [Maskelenmiş yerel prova kanıtı](../performans/sonuclar/yerel-prova.json)

#### 7.2 Canlı yük profilleri ve metrikler

| Profil | Kullanıcı (gözlenen en çok) | Ramp-up | Planlanan süre | İstek aralığı | Kullanıcı başına üst sınır | Tutar |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Aynı hesaba yatırma | 50 (50) | 12 sn | 60 sn | 2.250 ms | 28 | 10 TL |
| İki yönlü transfer | 16 (16) | 8 sn | 40 sn | 2.200 ms | 20 | 5 TL |

| Ölçüm | Yatırma | Transfer |
| --- | ---: | ---: |
| Ölçüm penceresi (TSİ) | 7 Aralık 2026, 23:57:56–23:58:54 | 8 Aralık 2026, 00:00:02–00:00:39 |
| Gerçek örnek penceresi | 57,927 sn | 37,341 sn |
| Toplam / başarılı / başarısız örnek | 877 / 875 / 2 | 191 / 191 / 0 |
| HTTP hata yanıtı | 0 | 0 |
| HTTP 200 üzerinde assertion hatası | 0 | 0 |
| Yanıtsız örnek | 2 | 0 |
| Ortalama | 759,26 ms | 635,79 ms |
| 90. persentil | 1.459,20 ms | 1.384,20 ms |
| Minimum / maksimum | 182 / 14.017 ms | 189 / 5.528 ms |
| Throughput | 15,1397 istek/sn | 5,1150 istek/sn |
| Hata yüzdesi | %0,2281 | %0,0000 |
| Ayrı hazırlık / doğrulama HTTP çağrısı | 3 / 2 | 5 / 4 |

Gerçek pencere ilk örneğin başlangıcından son örneğin bitişine kadar ölçüldü. Ortalama, p90, uç değerler, hata oranı ve throughput, canlı CSV’lerden üretilen JMeter HTML paneliyle doğrulandı. [Yatırma paneli ekran görüntüsü](../performans/sonuclar/canli-yatirma-dashboard.png) · [Transfer paneli ekran görüntüsü](../performans/sonuclar/canli-transfer-dashboard.png)

![JMeter paneli, canlı yatırma: 877 örnek, 2 başarısız, ortalama 759,26 ms, p90 1.459,20 ms](../performans/sonuclar/canli-yatirma-dashboard.png)

![JMeter paneli, canlı transfer: 191 örnek, 0 başarısız, ortalama 635,79 ms, p90 1.384,20 ms](../performans/sonuclar/canli-transfer-dashboard.png)

#### 7.3 Yatırma ve bakiye doğrulaması

7 Aralık 2026’da yeni ve 1.000 TL bakiyeli STANDARD hesapta 10 TL’lik yatırmalar yapıldı. 877 örneğin 875’i HTTP 200 ve geçerli JSON döndürdü. İki örnek yanıt okumada zaman aşımına uğradı. Geçmiş sorgusu 877 ayrı SUCCESS kaydı döndürdü. HTTP 200 sayısından iki fazla kayıt bulundu. İşlemlerin korelasyon kimliği bulunmadığından, iki zaman aşımı belirli iki kayıtla bire bir eşleştirilemedi.

| Yatırma bakiye kontrolü | Tutar |
| --- | ---: |
| Başlangıç | 1.000 TL |
| Yalnızca 875 HTTP 200 ile beklenen | 9.750 TL |
| 877 benzersiz SUCCESS kaydı ile beklenen | 9.770 TL |
| Son sorguda gerçekleşen | 8.840 TL |
| Gerçekleşen eksi HTTP 200 temelli beklenti | −910 TL |
| Gerçekleşen eksi geçmiş temelli beklenti | **−930 TL** |

877 işlem kaydındaki `balanceAfter` için 784 farklı değer gözlendi. Tekrarlanan 93 değer, 10 TL’lik 93 güncelleme farkıyla örtüştü. Son bakiye ve geçmiş sorguları başarılı oldu. Servis erişilebilir, ölçüm tamamlanmış ve ani durdurma eşiği aşılmamış olduğundan transfer koşumuna geçildi. [Yatırma JMeter CSV](../performans/sonuclar/canli-yatirma.csv) · [Yatırma bakiye kanıtı](../performans/sonuclar/canli-yatirma-bakiye.json)

#### 7.4 Transfer ve bakiye doğrulaması

İki yeni ACTIVE STANDARD hesap 10.000’er TL ile açıldı. Her başarılı transfer 5 TL’ydi. 95 A→B ve 96 B→A isteğinin tamamı HTTP 200 ve beklenen JSON döndürdü. A’da 95 giden ve 96 gelen, B’de 96 giden ve 95 gelen SUCCESS kaydı görüldü. Her hesabın geçmişinde 191 benzersiz kayıt vardı ve yön/tutar sayıları karşılıklı eşleşti.

| Bakiye | Başlangıç | Yönlü kayıtlardan beklenen | Gerçekleşen | Fark |
| --- | ---: | ---: | ---: | ---: |
| A | 10.000 TL | 10.005 TL | 9.980 TL | −25 TL |
| B | 10.000 TL | 9.995 TL | 10.010 TL | +15 TL |
| **Toplam** | **20.000 TL** | **20.000 TL** | **19.990 TL** | **−10 TL** |

5 TL × (96 − 95) formülü A için +5 TL ve B için −5 TL beklenen değişimi verir. Fark, tamamlandığı hem HTTP yanıtlarıyla hem iki hesap geçmişiyle doğrulanmış 191 işlem üzerinden hesaplandı. [Transfer JMeter CSV](../performans/sonuclar/canli-transfer.csv) · [Transfer bakiye kanıtı](../performans/sonuclar/canli-transfer-bakiye.json)

#### 7.5 Yorum ve sınırlılıklar

Yatırmada iki yanıt zaman aşımı penceredeki en uzun iki örnekti. Transfer tüm HTTP ve JSON doğrulamalarını geçti. Her iki yükte de son bakiye denetimi H-15’i ortaya çıkardı. Farklı kullanıcı sayısı ve istek aralığıyla ölçülen throughput değerleri, uç noktaların eşit yükteki kapasitesini karşılaştırmaya elverişli değildir. Ölçümlerde istemci, ağ ve hizmet gecikmesi birlikte yer alır. Sunucu içi performans ölçümü yapılmadığından bir kapasite darboğazı konumlandırılamadı. PDF bir yanıt süresi kabul eşiği vermediği için paneldeki varsayılan APDEX değerleri hata sınıflandırmasında kullanılmadı.

Paylaşılan CSV’ler süreleri, HTTP kodlarını ve sonuç alanlarını özgün JMeter çıktısından korur. Rapor oluştururken URL ve gövde alanları kapalı tutuldu, tanı alanları sabit durum metinleriyle sınırlandı. Bakiye kanıtı hesap numarası yerine A/B kullanır. Ham çalışma dosyaları `target/asama-9` altında kaldı.

### 8. CI/CD pipeline

| Başlangıç kontrolü | Sonuç |
| --- | --- |
| Yerel `mvn test` | Surefire 29 çalışma, 0 başarısız, 0 hata, 0 atlanan bildirdi. Bunların 27’si boş JUnit metodu, 2’si doğrulama içeren hazır Cucumber senaryosu. |
| Yerel `mvn package -DexcludedGroups=hata` | Etiket filtresiyle 29 çalışma geçti ve çalıştırılabilir JAR üretildi. |
| GitHub Actions | İlk commit’in `BIL002 CI Pipeline` çalışması başarılı. [GitHub Actions çalışma kaydı](https://github.com/berkayaydin246-lang/bil002-bankaccount-24010903030/actions/runs/46380759086) |

| Aşama 2 yerel komut | Çalıştırma sonucu |
| --- | --- |
| `mvn -B checkstyle:check` | 0 ihlal, çıkış kodu 0. POM ayarı üretim kaynaklarını kapsar. |
| `mvn -B test -DexcludedGroups=hata` | 88 geçti, çıkış kodu 0. 79 kara kutu çalıştırması, 7 mevcut JUnit iskeleti ve 2 hazır Cucumber senaryosu. |
| `mvn -B test -Dgroups=hata` | 36 doğrulanmış assertion başarısızlığı, 0 çalışma hatası, çıkış kodu 1. Tümü hata etiketli kara kutu grubundan. |

Komutlar Java 17 ve Maven 3.9.16 ile çalıştırıldı. Surefire XML ve Maven günlükleri yerelde `target/asama-2/normal`, `target/asama-2/hata` ve `target/asama-2/checkstyle` dizinlerinde tutuluyor. CI aynı iki test filtresini kullanır ve `hata` adımındaki kırmızı sonucu raporlamak üzere çalışmaya devam eder.

| Aşama 3 kalite kontrolü | Sonuç |
| --- | --- |
| `mvn -B checkstyle:check` | 0 ihlal, çıkış kodu 0. |
| `mvn -B test -DexcludedGroups=hata` | 89 geçti, 0 başarısız ve 0 çalışma hatası. 80 kara kutu çalıştırması, 7 mevcut JUnit iskeleti ve 2 örnek Cucumber senaryosu. |
| `mvn -B test -Dgroups=hata` | 35 assertion başarısızlığı, 0 çalışma hatası. Çıkış kodu 1. |
| `mvn -B jacoco:report` | İki test koşusunun yürütme verisiyle birleşik rapor üretildi. |

Surefire XML’leri kaynak metotları, parametre sırası, `@Tag("hata")` ve rapor satırlarıyla karşılaştırıldı. İki koşunun toplamında 115 kara kutu çalıştırması var. Aşama 2’ye göre grup ve sonuç değiştiren tek vaka EP-31. Kanıtlar `target/asama-3` altında.

| Aşama 4 yerel komut | Sonuç |
| --- | --- |
| `mvn -B checkstyle:check` | 0 ihlal, çıkış kodu 0. |
| `mvn -B test -DexcludedGroups=hata` | 90 geçti, 0 başarısız, 0 çalışma hatası, 0 atlanan. Beş yeni beyaz kutu testi normal grupta. |
| `mvn -B test -Dgroups=hata` | 37 assertion başarısızlığı, 0 çalışma hatası, 0 atlanan. Bunların ikisi yeni beyaz kutu bulgusu. Çıkış kodu 1. |
| `jacoco:merge` ve `jacoco:report` | Bağımsız oturumlar korundu ve üç kapsam raporu üretildi. |

İlk beyaz kutu koşusu 7 testte 5 geçiş ve 2 assertion başarısızlığı verdi. Yalnız EP-47 ve kontrollü hesap numarası çakışması `@Tag("hata")` ile işaretlendi. Nihai Surefire XML dosyaları, Maven günlükleri ve kapsam girdilerinin hash’leri yerelde `target/asama-4` altında.

Normal grubun 90 geçişi 80 kara kutu çalıştırması, 5 beyaz kutu testi, 2 doğrulama içeren örnek Cucumber senaryosu ve 3 boş entegrasyon şablonu içerir. Anlamlı doğrulama yapan çalıştırma sayısı 87’dir. EP-47 tek tasarım kimliği olarak sayılır ve bir beyaz kutu JUnit metodu tarafından çalıştırılır. Bölüm 2 ile Bölüm 3 aynı çalıştırmaya atıf yapar.

Aşama 1–4 commit’leri `076eb0c`, `47ddd3b` ve `ae3ab0e` sırasıyla `origin/main` dalına gönderildi. `ae3ab0e` üzerindeki GitHub Actions koşusu başarıyla tamamlandı. Daha sonra TDD commit’leri `46073e1`, `eaf69fb`, `febc5ff` ve dokümantasyon commit’i `63d4c27` aynı dala gönderildi. [Aşama 1–4 CI](https://github.com/berkayaydin246-lang/bil002-bankaccount-24010903030/actions/runs/47861504410) · [TDD CI](https://github.com/berkayaydin246-lang/bil002-bankaccount-24010903030/actions/runs/47866590831)

Aşama 6’da CI’ın normal ve hata filtresi komutları yerelde kullanıldı. Bölüm 5’te iki grubun Cucumber ve JUnit sonuçları yer alır. BDD test commit’i `66c8236` ve kanıt commit’i `cac14ad` `origin/main` dalına gönderildi. `cac14ad` için yayımlanan GitHub Actions koşusu başarıyla tamamlandı. Aşama 7’nin Maven ve Newman sonuçları Bölüm 6’daki yerel koşulara ait. [BDD CI sonucu](https://github.com/berkayaydin246-lang/bil002-bankaccount-24010903030/actions/runs/47873093051)

Aşama 7’de `1f34225` (MockMvc), `9672d3c` (Postman ve yerel kanıt) ve `252cf8e` (rapor) `origin/main` dalına gönderildi. GitHub Actions koşusunda Checkstyle, normal testler, hata grubu özeti ve JaCoCo raporu adımları tamamlandı. [Aşama 7 CI sonucu](https://github.com/berkayaydin246-lang/bil002-bankaccount-24010903030/actions/runs/47877940766)

Aşama 8’in test commit’i `98d394f` ve kanıt commit’i `815352d` `origin/main` dalına gönderildi. GitHub Actions son commit için başarılı tamamlandı. [Aşama 8 CI sonucu](https://github.com/berkayaydin246-lang/bil002-bankaccount-24010903030/actions/runs/47894476534)

#### 8.1 Nihai yerel doğrulama

| Komut | Çıkış | Sonuç |
| --- | ---: | --- |
| `mvn clean test -DexcludedGroups=hata` | 0 | 128 geçti. Derleme temiz `target` dizininde yapıldı. |
| `mvn test -Dgroups=hata` | 1 | 58 beklenen assertion başarısızlığı. Çalışma hatası ve atlanan test sıfır. |
| `mvn checkstyle:check` | 0 | 23 üretim kaynağında 0 ihlal. |
| `mvn package -DexcludedGroups=hata` | 0 | 128 normal çalıştırma geçti. Spring Boot JAR’ı üretildi ve hesap listesi 200 döndürdü. |

| Teknik | Normal geçen | `hata` grubunda beklenen başarısız | Toplam çalıştırma |
| --- | ---: | ---: | ---: |
| JUnit kara kutu | 80 | 35 | 115 |
| JUnit beyaz kutu | 5 | 2 | 7 |
| JUnit MockMvc (özgün API) | 21 | 10 | 31 |
| JUnit MockMvc (TDD özet) | 6 | 0 | 6 |
| Cucumber | 16 | 11 | 27 |
| **Toplam** | **128** | **58** | **186** |

Surefire XML’leri ile 77 JUnit test metodu eşleştirildi. Parametreli vakaların her çalıştırması ve Cucumber outline örnekleri ayrı sayıldı. Beş yeni feature 25 çalıştırma, şablon örneği 2 çalıştırma üretti. Tüm keşfedilen JUnit metotlarında doğrudan veya yardımcı metot üzerinden assertion bulunuyor. Cucumber adımları çalıştı ve doğrulama adımları yürütüldü. Etiketli 47 JUnit çalıştırması ve 11 Cucumber çalıştırması H-01–H-14 ile eşleşti. H-15 ve H-16’nın kanıtı ayrı JMeter koşularından geliyor. [Maskelenmiş Maven kanıtı ve her başarısız örneğin hata eşleştirmesi](test-kanitlari/maven-son-kosum.json)

Nihai yerel yeniden çalıştırmada Newman, 81 HTTP yanıtı ve 162 assertion üretti. 137 assertion geçti, 25’i önceki belirtiyi yeniden gösterdi. Paketlenmiş uygulama ve `mvn spring-boot:run` ile başlatılan çalışma, yerel hesap listesi çağrısına HTTP 200 ve boş JSON dizi döndürdü. Yerel Maven port seçimi Git dışındaki ayara bağlıydı. Depodaki varsayılan port 8080’dir. [Yerel çalışma komutları](../README.md#nasıl-çalıştırılır) · [Özgün yerel Newman kanıtı](test-kanitlari/postman-yerel-sonuclari.json)

16 Aralık 2026’da `80d96a7` temiz bir klonda yeniden doğrulandı. Checkstyle 0 ihlal, normal grup 128/128 geçti, `hata` grubu 58 beklenen assertion başarısızlığı verdi, paketleme başarılı. TDD’nin üç commit’i ayrı kopyalarda çalıştırıldı: RED 6/6 kaldı, GREEN ve REFACTOR 6/6 geçti.

#### 8.2 Git ve uzaktan çalışma

Hocanın şablon commit’i `f0e9cbd1462d33dcfdc81a75b5145ef348dfe820` ile öğrenci reposunun ilk commit’i aynı Git ağacına sahip. Bu ağaçtan bugüne üretim kaynaklarında değişen dört dosyaya hesap özeti için toplam 43 satır eklendi. Controller, iki servis ve yeni DTO’daki eklemeler özet uç noktasını oluşturuyor. Gereksinimler, POM ve Checkstyle kuralları şablonla aynı. CI’ın normal ve etiketli test, Checkstyle, derleme ve rapor yükleme adımları korundu. [Öğretim elemanının şablonu](https://github.com/mykucukkara/bankaccount-api/tree/f0e9cbd1462d33dcfdc81a75b5145ef348dfe820)

Aşama 9 commit’leri `c018a7e` ve `f953b5f` için gönderim tamamlandı. `f953b5f` üzerindeki Actions koşusu başarılıydı. `a1a3a73` commit’i, mevcut adım özetinin aynı sayılarını oturum açılmamış **Summary** görünümünde bir bildirim olarak da gösterir. Ekran görüntüsü o commit’in gerçek başarılı koşusuna aittir ve 58 toplam, 58 hata yakalayan, 0 geçen sonucunu gösterir. Daha sonraki rapor ve kanıt commit’inin koşusuna repo Actions listesinden ulaşılabilir. [Aşama 9 CI](https://github.com/berkayaydin246-lang/bil002-bankaccount-24010903030/actions/runs/48120663691) · [Ekran görüntüsüne ait CI](https://github.com/berkayaydin246-lang/bil002-bankaccount-24010903030/actions/runs/48121517077) · [Repo CI listesi](https://github.com/berkayaydin246-lang/bil002-bankaccount-24010903030/actions/workflows/ci.yml)

![GitHub Actions Summary. Başarılı koşum ve 58 hata yakalayan test bildirimi](img/ci-summary.png)

### 9. Bulunan hatalar

**Hata özeti.** Yeniden üretme adımları, beklenen ve gerçekleşen davranış ile yakalayan test metodu aşağıdaki ayrıntı tablolarında. Kök nedenler Bölüm 9.1 ve 9.2’de.

| Hata | Açıklama | İhlal edilen gereksinim | Bulan teknik | Etki |
| --- | --- | --- | --- | --- |
| H-01 | Negatif başlangıç bakiyesiyle hesap açılabiliyor. | R-1.4 | BVA, API | Yüksek |
| H-02 | Olmayan hesap sorgusu 404 yerine 200 ve boş gövde döndürüyor. | R-10.2, G-3, §7 | EP, API | Orta |
| H-03 | Dondurulmuş hesap yeniden dondurulabiliyor. | R-5.1, §4.2 | Durum geçişi, BDD, API | Yüksek |
| H-04 | Bakiyesi sıfır olmayan hesap kapatılabiliyor. | R-7.2, G-4, §4.2 | Durum geçişi, BDD, API | Yüksek |
| H-05 | Bakiyenin tamamı çekilmek istendiğinde işlem yetersiz bakiye diye reddediliyor. | R-3.4 | BVA, EP, BDD | Orta |
| H-06 | PREMIUM hesapta günlük çekim toplamı tam 20.000 TL olduğunda işlem reddediliyor. | R-3.5, §3 | BVA, karar tablosu | Orta |
| H-07 | Dondurulmuş hesaptan para çekilebiliyor. | R-3.3, G-4, §4.3 | EP, BDD, API | Kritik |
| H-08 | Sıfır TL yatırma başarılı işlem olarak kabul ediliyor. | R-2.2, R-2.7 | BVA, BDD, API | Orta |
| H-09 | Reddedilen yatırma ve çekimler işlem geçmişine FAILED olarak yazılmıyor. | R-2.7, R-3.8, §6 | EP, BVA, API | Düşük |
| H-10 | Aylık faiz tam sayıyla hesaplandığı için kuruşlar kayboluyor. | R-8.3–R-8.5 | EP, BVA, BDD, API | Kritik |
| H-11 | Bir hesaptan kendisine transfer yapılabiliyor. | R-4.4 | Karar tablosu, BDD, API | Yüksek |
| H-12 | Dondurulmuş veya kapalı hesaba transfer yapılabiliyor. | R-4.3, G-4, §4.3 | Karar tablosu, BDD, API | Kritik |
| H-13 | Önceki günün çekimleri bugünkü çekim limitinden düşülüyor. | G-6, R-3.5, §3 | Beyaz kutu | Yüksek |
| H-14 | Aynı hesap numarası iki farklı hesaba verilebiliyor. | R-1.5 | Beyaz kutu | Yüksek |
| H-15 | Eşzamanlı işlemler birbirinin bakiye güncellemesini eziyor ve para kayboluyor. | R-2.5, R-4.6 | Performans | Kritik |
| H-16 | Karşıt yönlü eşzamanlı transferlerden biri kilitlenme nedeniyle 500 ile sonlanıyor. | R-4.6, R-4.7, §7 | Performans | Orta |

**Ayrıntılar.** Aynı dış davranışı gösteren vakalar tek bulgu altında toplandı. Aşağıdaki H-01–H-14 tablosu yerel MockMvc ve H2 kanıtlarını içerir. Performans bulguları Bölüm 9.6’dadır. Test metotlarının sınıf adlarını ve diğer ilgili vakaları Bölüm 2’deki test tabloları gösterir.

| No | İhlal edilen gereksinim | Yeniden üretme | Beklenen | Gerçekleşen | Yakalayan test | Etki |
| --- | --- | --- | --- | --- | --- | --- |
| H-01 | R-1.4 | Geçerli sahip ve STANDARD türüyle −0,01 TL başlangıç bakiyesi gönder, hesap listesini sorgula. | 400 ve yeni hesap yok | 201, −0,01 TL bakiyeli ACTIVE hesap oluştu | `gecersizHesapAcmaReddedilirHata` (BVA-01) | Yüksek |
| H-02 | R-10.2, G-3, §7 | Listede bulunmayan geçerli biçimli bir numarayla `GET /api/accounts/{accountNumber}` çağır. | 404 ve JSON hata gövdesi | 200, boş gövde | `olmayanHesapGetirilemez` (EP-33) | Orta |
| H-03 | R-5.1, §4.2 | 100 TL bakiyeli hesabı dondur, ardından tekrar `freeze` çağır. | 409, FROZEN ve 100 TL korunur | 200, FROZEN ve 100 TL kaldı | `durumGecisiKuralaUyarHata` (ST-05) | Yüksek |
| H-04 | R-7.2, G-4, §4.2 | Ayrı 0,01 TL bakiyeli ACTIVE ve FROZEN hesapları kapatmayı dene. | 409, başlangıç durumu ve bakiye korunur | Her ikisi de 200 döndü ve 0,01 TL bakiyeyle CLOSED oldu | `durumGecisiKuralaUyarHata` (ST-04, ST-08) | Yüksek |
| H-05 | R-3.4 | STANDARD hesabı 1.000 TL ile aç ve günlük limit aşılmadan tam 1.000 TL çek. | 200, bakiye 0 TL ve SUCCESS çekim kaydı | 422 Yetersiz bakiye, bakiye 1.000 TL ve geçmiş boş | `gecerliParaIslemiBakiyeyiVeGecmisiGuncellerHata` (BVA-20). EP-49’da da gözlendi. | Orta |
| H-06 | R-3.5, §3 | 30.000 TL’lik PREMIUM hesaptan aynı gün 8.000 TL, ardından 12.000 TL çek. | Günlük toplam 20.000 TL olduğunda 200, bakiye 10.000 TL | İkinci çekim 422, bakiye 22.000 TL | `gecerliParaIslemiBakiyeyiVeGecmisiGuncellerHata` (BVA-29). EP-46 aynı ret yanıtını gözledi. | Orta |
| H-07 | R-3.3, G-4, §4.3 | 1.000 TL’lik hesabı dondur ve 100 TL çek. | 409, bakiye 1.000 TL ve FROZEN, FAILED çekim kaydı | 200, FROZEN hesap 900 TL’ye indi, SUCCESS kaydı oluştu | `reddedilenSayisalIslemBakiyeyiKorurVeKaydaGecer` (EP-18) | Kritik |
| H-08 | R-2.2, kayıt etkisi R-2.7 | ACTIVE ve 100 TL bakiyeli hesaba 0 TL yatırmayı dene. | 400, 100 TL ve FAILED yatırma kaydı | 200, 100 TL ve 0 TL tutarlı SUCCESS yatırma kaydı | `reddedilenSayisalIslemBakiyeyiKorurVeKaydaGecer` (BVA-05) | Orta |
| H-09 | R-2.7, R-3.8, §6 | Bir hesabın yatırma limitini aş. Ayrı bir hesapta bakiyeyi aşan tutarı çekmeyi dene. Geçmişleri sorgula. | Her ret için ilgili tipte bir FAILED kayıt ve değişmemiş `balanceAfter` | İki istek de 422. İlgili başarısız kayıtlar geçmişlerde yoktu. | `reddedilenSayisalIslemBakiyeyiKorurVeKaydaGecer` (BVA-15, BVA-21 ve H-09 işaretli diğer vakalar) | Düşük |
| H-10 | R-8.3, bakiye ve kayıt etkisi R-8.4–R-8.5 | 1.000 TL bakiyeli bir STANDARD ve bir PREMIUM hesaba faiz uygula, yanıtları ve geçmişi sorgula. | 2,50 ve 4,17 TL faiz, 1.002,50 ve 1.004,17 TL bakiye | Faizler 2,00 ve 4,00 TL, bakiyeler 1.002,00 ve 1.004,00 TL. Yarım kuruş vakalarında 0,01 TL yerine 0 kaydedildi. | `aylikFaizKurusaYuvarlanirVeKaydedilirHata` (EP-22, EP-23, BVA-32, BVA-33, BVA-35, BVA-36) | Kritik |
| H-11 | R-4.4 | 1.000 TL’lik ACTIVE hesabı hem kaynak hem hedef vererek 100 TL transfer et. | 400, bakiye aynı ve SUCCESS transfer yok | 200, bakiye 1.000 TL kaldı ve SUCCESS transfer kaydı oluştu | `reddedilenTransferHesaplariDegistirmezHata` (KT-04) | Yüksek |
| H-12 | R-4.3, G-4, §4.3 | 1.000 TL’lik ACTIVE kaynaktan ayrı vakalarda 500 TL’lik FROZEN ve 0 TL’lik CLOSED hedeflere 100 TL aktar. | İkisinde de 409, bakiyeler korunur ve SUCCESS transfer yok | İkisinde de 200. Kaynak 900 TL’ye indi, hedefler sırasıyla 600 ve 100 TL oldu. Her hesap için SUCCESS kaydı oluştu. | `reddedilenTransferHesaplariDegistirmezHata` (KT-06, KT-08) | Kritik |
| H-13 | G-6, R-3.5, §3 | 10.000 TL bakiyeli STANDARD hesap için önceki yerel gün 23:59:59’a 5.000 TL SUCCESS çekim kaydı ekle. Bugünkü toplamı sorgula ve 5.000 TL çek. | Bugünkü toplam 0 TL. Yeni günün 5.000 TL çekimi kabul edilir. | Bugünkü toplam 5.000 TL, çekim `LimitExceededException` ile reddedildi. | `TransactionServiceWhiteBoxTest.oncekiGununBasariliCekimiBugunkuLimiteSayilmaz` (EP-47) | Yüksek |
| H-14 | R-1.5 | İki geçerli hesap açma çağrısının rastgele numara üreticilerini aynı tohumla başlat. İki kalıcı hesap kimliğiyle H2’deki satırları sorgula. | İki hesap için farklı 10 haneli numara. | Farklı birincil kimlikli iki satırın hesap numarası da 3618334858. | `AccountNumberWhiteBoxTest.createAccount_ayniNumaraAdayiIkiAyriHesabaKaydedilemez` | Yüksek |

EP-46’da PREMIUM transferi gerçekleşti. Sonraki tam günlük limitteki çekim, transfer bulunmayan BVA-29’da da reddedildi. Transferin günlük toplama katılması için bağımsız bir bulgu oluşmadı. EP-43 ve EP-49’da FAILED kayıt eksikliği nedeniyle kaydedilmiş başarısız çekimlerin günlük toplama katılıp katılmadığı gözlenemedi. H-12’de iki bakiye birlikte değişti. Kanıt, uygun olmayan hedefe para aktarılmasını gösteriyor.

#### 9.1 Aşama 3 kök nedenleri

| Bulgu | Dosya, metot ve satır | Kök neden |
| --- | --- | --- |
| H-01 | [AccountService.createAccount, 46–56](../src/main/java/tr/edu/sakarya/bil002/service/AccountService.java#L46-L56) | Sahip ve tür doğrulamasından sonra negatif `initialBalance` doğrudan entity’ye ve `save` çağrısına iletiliyor. |
| H-02 | [AccountController.getAccount, 48–51](../src/main/java/tr/edu/sakarya/bil002/controller/AccountController.java#L48-L51) | `findAccount` boş `Optional` verince `orElse(ResponseEntity.ok(null))` 200 ve boş gövde üretiyor. Bu akışta 404’e çevrilecek istisna oluşmuyor. |
| H-03 | [AccountService.freezeAccount, 134–141](../src/main/java/tr/edu/sakarya/bil002/service/AccountService.java#L134-L141) | Ret koşulu yalnız CLOSED durumunu kapsıyor. FROZEN hesap aynı durumla yeniden kaydediliyor. |
| H-04 | [AccountService.closeAccount, 156–163](../src/main/java/tr/edu/sakarya/bil002/service/AccountService.java#L156-L163) | CLOSED kontrolünden sonra bakiye sıfır mı diye bakılmadan hesap kapatılıyor. |
| H-05 | [AccountService.ensureSufficientBalance, 206–209](../src/main/java/tr/edu/sakarya/bil002/service/AccountService.java#L206-L209) | `amount >= balance` koşulu, bakiyeye tam eşit çekimlerde de yetersiz bakiye hatası fırlatıyor. |
| H-06 | [AccountService.checkDailyWithdrawalLimit, 219–229](../src/main/java/tr/edu/sakarya/bil002/service/AccountService.java#L219-L229) | PREMIUM dalında `total >= limit`, STANDARD dalında `total > limit` kullanılıyor. Yalnız PREMIUM dalı sınırın kendisini reddediyor. |
| H-07 | [AccountService.withdraw, 94–104](../src/main/java/tr/edu/sakarya/bil002/service/AccountService.java#L94-L104) | Tutar doğrulamasını bakiye ve limit denetimi izliyor. Hesabın ACTIVE olduğunu doğrulayan çağrı eksik. |
| H-08 | [AccountService.deposit, 78–88](../src/main/java/tr/edu/sakarya/bil002/service/AccountService.java#L78-L88) | Negatif tutar için `< 0` karşılaştırması sıfırı kabul ediyor ve normal SUCCESS kaydı yoluna ulaşıyor. |
| H-09 | [AccountService.deposit ve withdraw, 78–104](../src/main/java/tr/edu/sakarya/bil002/service/AccountService.java#L78-L104) · [TransactionService.record, 29–35](../src/main/java/tr/edu/sakarya/bil002/service/TransactionService.java#L29-L35) | Ret kontrolleri kayıt yazımından önce istisna fırlatıyor. Başarılı akıştaki tek kayıt metodu `TransactionStatus.SUCCESS` kullanıyor. FAILED işleyen ayrı bir yol bulunmuyor. |
| H-10 | [AccountService.calculateInterest, 167–176](../src/main/java/tr/edu/sakarya/bil002/service/AccountService.java#L167-L176) | Bakiye `longValue()` ile kesiliyor ve bölmeler tamsayı aritmetiğiyle yapılıyor. Sonucun sonradan `double` değişkene atanması kuruşu geri getirmiyor. |
| H-11 | [AccountService.transfer, 110–128](../src/main/java/tr/edu/sakarya/bil002/service/AccountService.java#L110-L128) · [validateTransferParties, 200–204](../src/main/java/tr/edu/sakarya/bil002/service/AccountService.java#L200-L204) | Çözülmüş kaynak ve hedefin aynı hesap olup olmadığı denetlenmiyor. Aynı hesap için borç ve alacak yolları çalışıyor. |
| H-12 | [AccountService.validateTransferParties, 200–204](../src/main/java/tr/edu/sakarya/bil002/service/AccountService.java#L200-L204) | Metot iki hesabı alıyor, yalnız kaynağın durumunu doğruluyor. Hedefin FROZEN veya CLOSED olması transferi durdurmuyor. |

#### 9.2 Aşama 4 kök nedenleri

| Bulgu | Dosya, metot ve satır | Kök neden |
| --- | --- | --- |
| H-13 | [TransactionService.getDailyWithdrawalTotal, 43–50](../src/main/java/tr/edu/sakarya/bil002/service/TransactionService.java#L43-L50) · [AccountService.checkDailyWithdrawalLimit, 219–227](../src/main/java/tr/edu/sakarya/bil002/service/AccountService.java#L219-L227) | Sorgu hesap numarası, işlem tipi ve durumla filtreliyor. Tarih aralığı olmadığı için önceki günlük çekimler de toplanıyor ve bu toplam bugünkü limit hesabına giriyor. |
| H-14 | [AccountService.createAccount, 53–56](../src/main/java/tr/edu/sakarya/bil002/service/AccountService.java#L53-L56) · [generateAccountNumber, 233–236](../src/main/java/tr/edu/sakarya/bil002/service/AccountService.java#L233-L236) · [Account.accountNumber, 20–25](../src/main/java/tr/edu/sakarya/bil002/model/Account.java#L20-L25) | Rastgele aday tekrar kontrolü yapılmadan kaydediliyor. H2 şemasında birincil kimlik benzersiz, `account_number` sütununda benzersizlik kısıtı yok. |

H-14’te çakışma adayı iki aynı tohumla kontrollü olarak üretildi. Her iki hesap gerçek Spring servis vekilinden, `createAccount` metodundan ve JPA kaydından geçti. Ardından repository, iki farklı birincil kimlik için aynı hesap numarasını taşıyan iki kalıcı satırı döndürdü. Böylece servis çağrısında aynı adayın kabulü ve H2’nin iki satırı saklaması aynı testte ayrı ayrı gözlendi. Deney, varsayılan rastgele üretimdeki çakışma sıklığını ölçmedi.

#### 9.3 Aşama 6 Cucumber kanıtları

| Mevcut bulgu | Senaryo | Gözlenen davranış |
| --- | --- | --- |
| H-03 | [Dondurulmuş hesap tekrar dondurulamaz](../src/test/resources/features/hesap_durumu.feature#L17) | İkinci dondurma reddedilmedi. |
| H-04 | [Bir kuruş bakiyesi olan hesap kapatılamaz](../src/test/resources/features/hesap_durumu.feature#L23) | ACTIVE ve FROZEN durumlarındaki 0,01 TL bakiyeli hesaplar CLOSED oldu. |
| H-05 | [Günlük limit yeterliyse bakiyenin tamamı çekilebilir](../src/test/resources/features/para_cekme.feature#L17) | 1.000 TL’lik tam çekim yetersiz bakiye istisnası verdi, bakiye 1.000 TL kaldı. |
| H-07 | [Dondurulmuş hesaptan para çekilemez](../src/test/resources/features/para_cekme.feature#L23) | 100 TL çekim kabul edildi, bakiye 900 TL oldu ve başarılı kayıt yazıldı. |
| H-08 | [Sıfır lira yatırma isteği reddedilir](../src/test/resources/features/para_yatirma.feature#L25) | Sıfır tutar kabul edildi ve bir başarılı kayıt oluştu. |
| H-10 | [Yarım kuruş aylık faiz bir kuruşa yuvarlanır](../src/test/resources/features/faiz_hesaplama.feature#L25) | STANDARD ve PREMIUM örneklerinde beklenen 0,01 TL yerine 0 TL faiz kaydedildi. |
| H-11 | [Müşteri kendine para transfer edemez](../src/test/resources/features/transfer.feature#L17) | Aynı hesaba transfer kabul edildi ve aynı hesabın geçmişine iki başarılı kayıt yazıldı. |
| H-12 | [Aktif olmayan hedef hesaba transfer yapılamaz](../src/test/resources/features/transfer.feature#L23) | FROZEN ve CLOSED hedefler transfer aldı. İki örnekte de gönderenin bakiyesi 900 TL’ye düştü, alıcının bakiyesi 100 TL arttı. |

#### 9.4 Aşama 7 MockMvc ve Postman kanıtları

| Mevcut bulgu | MockMvc | Newman | HTTP ve veri gözlemi |
| --- | --- | --- | --- |
| H-01 | API-03 | PM-07 | 400 yerine 201. Negatif bakiyeli hesap oluştu. |
| H-02 | API-06 | PM-05 | 404 yerine 200 ve boş gövde. |
| H-03 | API-15 | PM-53 | Tekrar dondurma 409 yerine 200. |
| H-04 | API-19 | PM-55, PM-56 | 409 yerine 200. Bir kuruş bakiyeli hesap CLOSED oldu. |
| H-07 | API-13 | PM-26, PM-27 | 409 yerine 200. Dondurulmuş hesabın bakiyesi azaldı. |
| H-08 | API-10 | PM-15, PM-16 | 400 yerine 200. Sıfır yatırma başarı kaydı oluşturdu. |
| H-09 | API-29 | PM-21–PM-23 | Çekim 422 ve bakiye korundu. 200 dönen geçmişte FAILED kaydı yoktu. |
| H-10 | API-22 | PM-65, PM-66 | Yanıt 200. Beklenen bir kuruş yerine sıfır faiz eklendi ve kaydedildi. |
| H-11 | API-25 | PM-42, PM-43 | 400 yerine 200. Aynı hesabın geçmişinde başarılı kayıtlar oluştu. |
| H-12 | API-26 | PM-38–PM-40 | 409 yerine 200. Dondurulmuş hedefe transfer, iki hesabın bakiyesini değiştirdi. |

Bu koşularda yeni hata kaydı açılmadı. Diğer H-01–H-14 kayıtları önceki kanıtlarıyla korunur. [İstek bazında beklenen ve gerçek Newman sonuçları](test-kanitlari/postman-yerel-sonuclari.json)

#### 9.5 Yerel ve canlı hata karşılaştırması

Canlı uygulama sapmaları ilgili istek kimlikleriyle eşleştirildi. Gereksinim kodları ve adım adım yeniden üretme için Bölüm 9’daki H-01–H-14 tablosu geçerlidir. [Maskelenmiş canlı koşum](test-kanitlari/postman-canli-sonuclari.json)

| Hata | Gereksinimin beklediği davranış | Canlı test | Canlı doğrulama |
| --- | --- | --- | --- |
| H-01 | Negatif başlangıç bakiyesi 400 döndürmeli. | PM-07 | Yeniden doğrulandı. 201 ile −0,01 TL bakiyeli hesap açıldı. |
| H-02 | Olmayan hesap sorgusu 404 ve JSON hata gövdesi döndürmeli. | PM-05 | Yeniden doğrulandı. 200 ile boş gövde döndü. |
| H-03 | Tekrar dondurma 409 döndürmeli. | PM-53 | Yeniden doğrulandı. İstek 200 ile kabul edildi. |
| H-04 | Bakiyeli hesap kapatılmamalı, 409 ve başlangıç durumu korunmalı. | PM-55–PM-56, CK-10.3–CK-10.4 | Yeniden doğrulandı. 0,01 TL bakiyeli ACTIVE ve FROZEN hesaplar 200 ile CLOSED oldu. |
| H-05 | Limit içindeki tam bakiye çekimi kabul edilmeli, bakiye sıfırlanmalı. | CK-05.2–CK-05.4 | Yeniden doğrulandı. 1.000 TL çekim 422 ile reddedildi, bakiye 1.000 TL kaldı ve geçmiş boştu. |
| H-06 | PREMIUM hesapta aynı gün toplam 20.000 TL çekim kabul edilmeli. | CK-07.2–CK-07.7 | Yeniden doğrulandı. 8.000 TL çekim kabul edildi, sonraki 12.000 TL çekim 422 ile reddedildi. Bakiye 22.000 TL kaldı. |
| H-07 | Dondurulmuş hesaptan çekim 409 ile reddedilmeli, bakiye değişmemeli. | PM-26–PM-27 | Yeniden doğrulandı. 200 döndü ve FROZEN hesabın bakiyesi 1.000 TL’den 900 TL’ye düştü. |
| H-08 | Sıfır yatırma 400 döndürmeli ve SUCCESS kaydı oluşturmamalı. | PM-15–PM-16 | Yeniden doğrulandı. 200 ve 0 TL tutarlı SUCCESS yatırma kaydı oluştu. |
| H-09 | Mevcut hesapta reddedilen sayısal deneme FAILED kaydı üretmeli. | PM-21–PM-23, CK-03–CK-04, CK-06–CK-08 | Yeniden doğrulandı. Limit aşımı yatırma ve çekim, yetersiz bakiye çekimi ve sıfır çekim reddedildi. Bakiyeler korundu, ilgili FAILED kayıtları oluşmadı. |
| H-10 | Faiz kuruşa yuvarlanmalı ve kayda yazılmalı. | PM-65–PM-66, CK-15.2–CK-15.3 | Yeniden doğrulandı. Yarım kuruş 0 TL olarak kaydedildi. PREMIUM 1.000 TL için 4,17 TL yerine 4,00 TL faiz uygulandı. |
| H-11 | Aynı hesaba transfer 400 dönmeli ve SUCCESS kaydı oluşmamalı. | PM-42–PM-43 | Yeniden doğrulandı. 200 döndü ve iki SUCCESS transfer kaydı oluştu. |
| H-12 | FROZEN veya CLOSED hedefe transfer 409 dönmeli, iki bakiye korunmalı. | PM-38–PM-40, CK-12.4–CK-12.8 | Yeniden doğrulandı. İki transfer de 200 döndürdü ve kaynak bakiyesi 1.000 → 900 TL oldu. FROZEN hedef 500 → 600 TL, CLOSED hedef 0 → 100 TL oldu. |
| H-13 | Önceki günün çekimi bugünkü limite dahil edilmemeli. | EP-47’nin veri hazırlığı yerel H2 gerektirir. | Canlı API üzerinden doğrulanamadı. Belgelenen API, işlem tarihini ve sunucu saatini ayarlamaya izin vermiyor. |
| H-14 | İki ayrı hesap aynı numarayı alamamalı. | Yerel servis ve H2 kontrollü çakışma testi. | Canlı API üzerinden doğrulanamadı. Belgelenen API, hesap numarası adayını seçmeye izin vermiyor. |

#### 9.6 Performans ve eşzamanlılık bulguları

| No | İhlal ve etki | Yeniden üretme | Beklenen | Gerçekleşen |
| --- | --- | --- | --- | --- |
| H-15 | R-2.5 ve R-4.6. **Kritik.** Eşzamanlı işlemler bakiye güncellemelerini kaybediyor. | Canlı JMeter yatırma profilinde yeni 1.000 TL’lik hesaba 50 kullanıcıyla 60 saniye boyunca 10 TL yatır. Son bakiye ve geçmişi sorgula. Ayrı canlı transfer profilinde iki 10.000 TL’lik hesap arasında 16 kullanıcıyla 40 saniye 5 TL çift yönlü aktar. İki geçmişi ve bakiyeyi sorgula. | Yatırmanın 877 SUCCESS kaydıyla 9.770 TL bakiye. Transferde 95 A→B ve 96 B→A ile beklenen A/B 10.005/9.995 TL, toplam 20.000 TL. | Yatırma 8.840 TL, fark −930 TL. Transfer A/B 9.980/10.010 TL, toplam 19.990 TL. İki hesapta da 191’er eşleşen SUCCESS kaydı vardı. |
| H-16 | API Transfer başarı sözleşmesi (§7 hata eşlemesi). **Orta.** Karşıt yönlü geçerli transfer yerelde kilitlenme nedeniyle 500 döndürüyor. R-4.6–R-4.7’deki başarı akışı tamamlanamadı. | Yerel H2 provasında iki yeni 10.000 TL’lik hesapla JMeter transfer profilini çalıştır. İki kullanıcı, 1 saniye ramp-up, 400 ms aralık, kullanıcı başına iki 5 TL örnek. Karşıt yönleri eşzamanlı gönder ve SQL durumunu incele. | Geçerli ve yeterli bakiyeli transferlerin 200 ile tamamlanması. | Yerel provada 3 HTTP 200 ve 1 HTTP 500 görüldü. H2 SQLState `40001` ve kilitlenme nedeniyle geri alma kaydetti. Canlı transferin 191 isteği HTTP 200 döndürdü. |

H-15’te bakiye kaybı hem canlı koşumda hem yerel provada ölçüldü. Yatırma ve transfer önceki bakiyeyi okuyup hesapladıkları mutlak değeri yazar. Hesap modelinde sürüm alanı, repository sorgusunda kilit bildirimi yoktur. Canlı yatırmadaki 93 tekrarlı `balanceAfter` değeri ve −930 TL fark, eşzamanlı işlemlerin güncellemelerini ezmesiyle uyumludur. İş parçacığı zamanlaması ve canlı veritabanındaki yazma sırası API kanıtıyla belirlenemedi. [Yatırma akışı](../src/main/java/tr/edu/sakarya/bil002/service/AccountService.java#L78-L89) · [Transfer akışı](../src/main/java/tr/edu/sakarya/bil002/service/AccountService.java#L110-L130) · [Hesap modeli](../src/main/java/tr/edu/sakarya/bil002/model/Account.java#L18-L34) · [Hesap arama sorgusu](../src/main/java/tr/edu/sakarya/bil002/repository/AccountRepository.java#L12)

H-16’da yerel H2 günlüğünün ayırt edici satırı `Deadlock detected. The current transaction was rolled back. Details: "ACCOUNTS"` şeklindeydi. SQLState `40001` ile birlikte `JdbcSQLTransactionRollbackException` ve Spring `CannotAcquireLockException` kaydedildi. Zıt yönler kaynak ve hedef satırlarını ters sırayla günceller. Bu kayıt H2’nin bir işlemi kilitlenme nedeniyle geri aldığını doğrular. [Yerel kanıt](../performans/sonuclar/yerel-prova.json)

#### 9.7 Nihai hata ve ortam dizini

H-01–H-14’ün yeniden üretme adımları, gereksinimleri, beklenen ve gerçekleşen davranışları ile kaynak konumları Bölüm 9–9.5’te. Aşağıdaki tablo birden çok testin aynı bulguya bağlandığı durumları gösterir. “Canlı kabul” yeni hesaplarla yapılmış HTTP koşusudur. [JUnit/Cucumber vaka ve hata eşleştirmeleri](test-kanitlari/maven-son-kosum.json) · [Canlı HTTP kanıtı](test-kanitlari/postman-canli-sonuclari.json)

| Hata | Bulan teknik | Etki | Doğrulanan ortam ve belirleyici vaka |
| --- | --- | --- | --- |
| H-01 | BVA, MockMvc | Yüksek | Yerel BVA-01, canlı PM-07 |
| H-02 | EP, MockMvc | Orta | Yerel EP-33, canlı PM-05 |
| H-03 | Durum geçişi, BDD, MockMvc | Yüksek | Yerel ST-05, canlı PM-53 |
| H-04 | Durum geçişi, BDD, MockMvc | Yüksek | Yerel ST-04/ST-08, canlı PM-55 ve CK-10 |
| H-05 | BVA, EP, BDD | Orta | Yerel BVA-20, canlı CK-05. Bakiyeye tam eşit çekim sınırı. |
| H-06 | BVA, karar tablosu | Orta | Yerel BVA-29, canlı CK-07 |
| H-07 | EP, BDD, MockMvc | Kritik | Yerel EP-18, canlı PM-26–PM-27 |
| H-08 | BVA, BDD, MockMvc | Orta | Yerel BVA-05, canlı PM-15–PM-16 |
| H-09 | EP, BVA, MockMvc | Düşük | Yerel BVA-15/BVA-21, canlı PM-21–PM-23 ve CK-03–CK-08 |
| H-10 | EP, BVA, BDD, MockMvc | Kritik | Yerel BVA-32/BVA-35, canlı PM-65–PM-66 ve CK-15 |
| H-11 | Karar tablosu, BDD, MockMvc | Yüksek | Yerel KT-04, canlı PM-42–PM-43 |
| H-12 | Karar tablosu, BDD, MockMvc | Kritik | Yerel KT-06/KT-08, canlı PM-38–PM-40 ve CK-12 |
| H-13 | Beyaz kutu, zaman sınırı | Yüksek | Yerel EP-47, tarihli H2 fikstürü |
| H-14 | Beyaz kutu, kontrollü numara üretimi | Yüksek | Yerel `AccountNumberWhiteBoxTest`, sabit tohumlu aday çakışması |
| H-15 | JMeter, işlem geçmişi ve bakiye uzlaştırması | Kritik | Yerel düşük yük ve canlı yatırma/transfer. Kanıt Bölüm 7. |
| H-16 | JMeter ve H2 günlük incelemesi | Orta | Yerel karşıt yönlü transfer. Canlı koşumda HTTP 500 gözlenmedi. Kanıt Bölüm 7.1. |

H-09 yatırma ve çekimde aynı FAILED kayıt mekanizması eksikliğidir. H-04’ün iki hesap durumu, H-12’nin iki hedef durumu ve H-15’in iki eşzamanlı akışı kendi hata numaraları altında toplandı. H-16, H-15’ten ayrı bir davranış gösterir. H-16’da H2 işlemi kilitlenme nedeniyle geri alırken H-15’te SUCCESS kayıtlarına rağmen bakiye sapması ölçülür. Kaynak incelemesi yeni hata numarası üretmedi. Her kayıt gerçek bir test veya ölçüm içerir.

### 10. Sonuç ve değerlendirme

Kara kutu sınırları H-01, H-05, H-06 ve H-08’i ayırdı. Karar tablosu ve durum geçişleri H-03, H-04, H-11 ve H-12’nin hangi koşullarda ortaya çıktığını gösterdi. BDD sekiz bulguyu iş diliyle yeniden üretti. MockMvc ve Postman, servis sapmalarının HTTP durumuna, JSON gövdesine, bakiyeye ve geçmişe nasıl yansıdığını doğruladı. Beyaz kutu testleri H-13 ve H-14 için gereken tarihli kayıt ve kontrollü aday verisini sağladı. H-13 ve H-14 yalnız beyaz kutu testleriyle, H-15 ve H-16 yalnız performans testiyle bulundu. Birleşik %100 dal kapsamı mevcut kararları gösterir. Eksik tarih filtresi ve benzersizlik denetimi için gereksinime dayalı test verisi yine gereklidir.

Canlı kabul, 12 özgün uç noktada H-01–H-12’yi yeniden doğruladı. H-15’in para tutarlılığı etkisi eşzamanlı yükte görüldü ve yerel provada da gözlendi. Yalnız canlıya özgü bir kusur doğrulanmadı. H-16 yerel H2’de doğrulandı. İki zaman aşımının tekil işlem kayıtlarıyla eşleştirilmesi, canlı veritabanının yazma sırası ve sunucu içi performans ölçümleri bu kanıtlarla belirlenemedi.

Yeniden başlarken zaman, benzersizlik ve bakiye uzlaştırması için kontrollü veri kurulumunu daha erken kurardım. Böylece HTTP başarıları ile kalıcı veri tutarlılığı baştan ayrı doğrulanabilirdi. Kısım 1 toplam **16 benzersiz doğrulanmış bulgu** ile tamamlandı. PDF ölçütlerinin dosya ve sonuç karşılıkları ayrı tabloda yer alır. [Nihai teslim denetimi](TESLIM_KONTROLU.md)

## Kısım 2 — Selenium ve Cucumber ile web otomasyonu

Repo: [https://github.com/berkayaydin246-lang/bil002-prosettings-ui-24010903030](https://github.com/berkayaydin246-lang/bil002-prosettings-ui-24010903030)

### K2.1 Seçilen uygulama

**Site:** [prosettings.net](https://prosettings.net/lists/cs2/). CS2 profesyonel oyuncularının fare, görüntü ve ekipman ayarlarını yayımlayan, giriş gerektirmeyen bir site.

**Neden seçildi:**

- Gerçek bir CS2 sitesi. Giriş, ödeme veya CAPTCHA istemiyor.
- Aynı ayarlar hem listede hem oyuncu detayında gösteriliyor. İki sayfa birbirine karşı doğrulanabiliyor.
- Değerler matematiksel olarak bağlı. Beklenen sonuç sayfadaki güncel değerlerden hesaplanıyor, oyuncu ayarını değiştirdiğinde test eskimiyor.
- Proje yazılmadan önce akışlar GitHub Actions üzerinde denendi ve çalıştı. [Ön kontrol](https://github.com/berkayaydin246-lang/bil002-prosettings-ui-24010903030/actions/runs/49855549625)

**Test edilen akışlar:** Oyuncu listesi, listeden oyuncu detayına geçiş, listeden takım sayfasına geçiş ve olmayan oyuncu sayfası.

**Kullanım koşulları:** Sitede yasal bilgi ve gizlilik sayfaları var, ayrı bir kullanım şartları sayfası bulunamadı. Okunan sayfalarda otomasyonu yasaklayan bir madde görülmedi. Açık bir izin de yok ve yasak bulunmaması kesin izin sayılmaz. Bu nedenle testler salt okunur, sıralı ve düşük hacimlidir. Bir tam koşu testlerin kendisinden 17 sayfa yüklemesi üretir.

### K2.2 Senaryo tablosu

| Feature dosyası | Senaryo sayısı | Pozitif / negatif | Scenario Outline? | Kısa açıklama |
| --- | --- | --- | --- | --- |
| [oyuncu_katalogu.feature](https://github.com/berkayaydin246-lang/bil002-prosettings-ui-24010903030/blob/3a7c61ba31e774c3a99672c729d66eff18937b6d/src/test/resources/features/oyuncu_katalogu.feature) | 4 (4 çalıştırma) | 3 / 1 | Hayır | Liste, takım kadrosu, olmayan oyuncu, oyuncu detayına geçiş |
| [oyuncu_ayarlari.feature](https://github.com/berkayaydin246-lang/bil002-prosettings-ui-24010903030/blob/3a7c61ba31e774c3a99672c729d66eff18937b6d/src/test/resources/features/oyuncu_ayarlari.feature) | 3 (9 çalıştırma) | 3 / 0 | Evet, 3 adet | eDPI formülü, en-boy oranı, liste ile detay tutarlılığı |
| **Toplam** | **7 (13 çalıştırma)** | **6 / 1** | **3** | |

| Vaka | Girdi ve işlem | Doğrulanan davranış | Sonuç |
| --- | --- | --- | --- |
| PS-01 | Oyuncu listesini aç | Her satırda bir oyuncu adı ve benzersiz bir detay bağlantısı var | Geçti |
| PS-02 | Listenin 1. oyuncusunun takımına tıkla | Takım sayfası listedeki takıma ait ve CS2 kadrosunda o oyuncu var | Geçti |
| PS-03 | Olmayan bir oyuncu sayfasını aç (negatif) | HTTP 404, "404" başlığı ve hiçbir ayar gösterilmemesi | Geçti |
| PS-04 | Listenin 1. oyuncusuna tıkla | Açılan detayın adı ve adresi seçilen oyuncuya ait | Geçti |
| PS-05A–C | ZywOo, b1t, kscerato | eDPI = DPI × hassasiyet | 3/3 geçti |
| PS-06A–D | NiKo, ropz, w0nderful, Jimpphat | En-boy oranı = genişlik ÷ yükseklik (en çok %1 fark) | 4/4 geçti |
| PS-07A–B | Listenin 1. ve 20. oyuncusu | DPI, hassasiyet ve eDPI listede ve detayda aynı | 2/2 geçti |

Oyuncu adları yalnız hangi sayfanın açılacağını belirler. DPI, eDPI ve çözünürlük değerleri testlerde yazılı değildir. Son yerel koşuda okunan değerlerden örnekler:

| Vaka | Sayfadan okunan | Java'da hesaplanan | Sayfada gösterilen |
| --- | --- | --- | --- |
| PS-05B, b1t | 800 DPI, 0.825 hassasiyet | 660.00 | 660.00 |
| PS-05C, kscerato | 800 DPI, 1.337 hassasiyet | 1069.6 | 1069.6 |
| PS-06C, w0nderful | 1280x1024 | 1,25 | 5:4 |
| PS-06D, Jimpphat | 1680x1050 | 1,60 | 16:10 |

Adım metodu, Page Object ve locator düzeyindeki eşleştirme [test tasarımında](https://github.com/berkayaydin246-lang/bil002-prosettings-ui-24010903030/blob/3a7c61ba31e774c3a99672c729d66eff18937b6d/docs/TEST_TASARIMI.md).

### K2.3 Page Object Model yapısı

| Sınıf | Sorumluluğu |
| --- | --- |
| [Cs2PlayersPage](https://github.com/berkayaydin246-lang/bil002-prosettings-ui-24010903030/blob/3a7c61ba31e774c3a99672c729d66eff18937b6d/src/test/java/tr/edu/sakarya/bil002/cs2skins/pages/Cs2PlayersPage.java) | Oyuncu listesi: satırlar, oyuncu ve takım bağlantıları, DPI, Sens ve eDPI sütunları |
| [PlayerDetailPage](https://github.com/berkayaydin246-lang/bil002-prosettings-ui-24010903030/blob/3a7c61ba31e774c3a99672c729d66eff18937b6d/src/test/java/tr/edu/sakarya/bil002/cs2skins/pages/PlayerDetailPage.java) | Oyuncu detayı: ad, fare ve görüntü ayarları, bulunamayan sayfa durumu |
| [TeamPage](https://github.com/berkayaydin246-lang/bil002-prosettings-ui-24010903030/blob/3a7c61ba31e774c3a99672c729d66eff18937b6d/src/test/java/tr/edu/sakarya/bil002/cs2skins/pages/TeamPage.java) | Takım adı ve CS2 kadrosu |
| [Page](https://github.com/berkayaydin246-lang/bil002-prosettings-ui-24010903030/blob/3a7c61ba31e774c3a99672c729d66eff18937b6d/src/test/java/tr/edu/sakarya/bil002/cs2skins/pages/Page.java) | Ortak bekleme, gezinme, tıklama ve başlık okuma (soyut sınıf) |

Adım tanımları [PlayerSteps](https://github.com/berkayaydin246-lang/bil002-prosettings-ui-24010903030/blob/3a7c61ba31e774c3a99672c729d66eff18937b6d/src/test/java/tr/edu/sakarya/bil002/cs2skins/stepdefs/PlayerSteps.java) sınıfındadır ve locator içermez. Hesaplamalar Selenium'dan bağımsız [MouseSettings](https://github.com/berkayaydin246-lang/bil002-prosettings-ui-24010903030/blob/3a7c61ba31e774c3a99672c729d66eff18937b6d/src/test/java/tr/edu/sakarya/bil002/cs2skins/support/MouseSettings.java) ve [DisplaySettings](https://github.com/berkayaydin246-lang/bil002-prosettings-ui-24010903030/blob/3a7c61ba31e774c3a99672c729d66eff18937b6d/src/test/java/tr/edu/sakarya/bil002/cs2skins/support/DisplaySettings.java) kayıtlarında yapılır. `BrowserHooks` her çalıştırma için yeni bir Firefox açar, hata olursa ekran görüntüsü alır ve tarayıcıyı her durumda kapatır.

Kullanılan sürümler: Java 17, Selenium 4.54.0, Cucumber-JVM 7.33.0, JUnit 5.14.3.

### K2.4 Bekleme stratejisi

Bütün beklemeler `Page.until` metodundaki 20 saniyelik `WebDriverWait` ile yapılır. `Thread.sleep` ve otomatik test tekrarı yoktur.

| Durum | Beklenen koşul |
| --- | --- |
| Liste açılışı | Tabloda en az bir satır bulunması |
| Tıklama | `elementToBeClickable`. Bağlantı ekran ortasına alınır ve gerçek WebDriver tıklaması yapılır. |
| Sayfa geçişi | `urlToBe` ile hedef adres, ardından görünür `h1` |
| Ayar okuma | İlgili satırın görünür olması. DOM yenilenirse öğe aynı bekleme içinde yeniden bulunur. |

### K2.5 Karşılaşılan sorunlar ve çözümler

| Sorun | Gözlem | Çözüm |
| --- | --- | --- |
| İlk site kararsızdı | xspect.gg ile yapılan iki tam koşunun ikisi de 6/9 ile bitti. Sitenin 500 sayfası ve bir ön kontrolde HTTP 403 görüldü. Koleksiyon bağlantısı vakası (REL-03) hiç geçmedi ve **kök nedeni bulunamadı**. | Site değiştirildi. Eski kod ve kanıtlar Git geçmişinde [a04a764](https://github.com/berkayaydin246-lang/bil002-prosettings-ui-24010903030/tree/a04a7641c217cd534da80bd86fc8d504b6c8c320) commit'inde. |
| Tablo araması CI'da engellendi | Arama yerelde çalıştı. GitHub Actions'ta aramanın çağırdığı `/wp-json/pro/v1/pro-list/` HTTP 403 döndürdü. [Koşu](https://github.com/berkayaydin246-lang/bil002-prosettings-ui-24010903030/actions/runs/49850121309) | Engel aşılmaya çalışılmadı. Arama kapsamdan çıkarıldı, yerine takım kadrosu ve olmayan oyuncu senaryoları eklendi. |
| Engel koşuyu yeşil gösterebiliyordu | Eski kod 403 görünce testi yalnız atlıyordu ve Maven başarılı bitiyordu. | Engeli ilk gören vaka artık hata veriyor. CI ayrıca 13 vakanın tamamlandığını denetliyor. |
| Yavaş sayfa yüklemesi | İkinci yerel koşuda PS-07A, 25 saniyelik sayfa yükleme sınırına takıldı (12/13). O sırada makinede başka işler de çalışıyordu. | Sayfa yükleme sınırı 60 saniyeye çıkarıldı. Doğrulamalar ve açık beklemeler değişmedi. Sonraki koşu 13/13. |
| Kırılgan locator riski | Liste sütunlarının sırası değişebilir. | Sütun yeri sabit numarayla değil, `DPI`, `Sens` ve `eDPI` başlık metinleriyle bulunuyor. Detayda `data-field` öznitelikleri kullanılıyor. |
| Yazım farkı | Liste `800.00`, detay `800` gösterebiliyor. | Değerler metin olarak değil, `BigDecimal` ile sayısal karşılaştırılıyor. |

### K2.6 Çalıştırma sonucu

| Koşu | Ortam | Commit | Sonuç |
| --- | --- | --- | --- |
| Yerel 1 | Windows 11, Firefox 162 headless | `908a12f` | 13/13 geçti |
| [CI 49858456722](https://github.com/berkayaydin246-lang/bil002-prosettings-ui-24010903030/actions/runs/49858456722) | Ubuntu 24.04, headless Firefox | `3a4e79b` | 13/13 geçti, 0 atlanan |
| Yerel 2 | Windows 11, Firefox 162 headless | `3a4e79b` | 12/13, PS-07A sayfa yükleme zaman aşımı |
| Yerel 3 | Windows 11, Firefox 162 headless | `a1d79ec` | 13/13 geçti |
| [CI 49863573573](https://github.com/berkayaydin246-lang/bil002-prosettings-ui-24010903030/actions/runs/49863573573) | Ubuntu 24.04, headless Firefox | `a1d79ec` | 13/13 geçti, 0 atlanan |

Test kodu `a1d79ec` sonrasında değişmedi. Belgelerin son commit'i `3a7c61b` üzerinde de CI 13/13 geçti. [Koşu 49895637289](https://github.com/berkayaydin246-lang/bil002-prosettings-ui-24010903030/actions/runs/49895637289). [Güncel koşular](https://github.com/berkayaydin246-lang/bil002-prosettings-ui-24010903030/actions/workflows/ui.yml)

![GitHub Actions: a1d79ec üzerinde 13 vaka, 0 hata, 0 atlanan](img/kisim2/ci-actions.png)

Repo 16 Aralık 2026’da `bil002-cs2skins-ui-24010903030` adından `bil002-prosettings-ui-24010903030` adına geçirildi. Yukarıdaki görüntü, ad değişikliğinden önceki gerçek koşuya aittir.

![Cucumber HTML raporu, üçüncü yerel koşu: 13/13 geçti](img/kisim2/cucumber.png)

[Cucumber HTML raporu (Yerel 3)](https://github.com/berkayaydin246-lang/bil002-prosettings-ui-24010903030/blob/3a7c61ba31e774c3a99672c729d66eff18937b6d/docs/test-kanitlari/cucumber.html)

**Sınırlılıklar:** Testler canlı ve üçüncü taraf bir siteye bağlıdır. Site tasarımı değişirse, erişimi kısıtlarsa veya örnek oyuncunun sayfası kaldırılırsa ilgili vakalar kalır. Tablo araması test edilmemektedir.
