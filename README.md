# BankAccount API — BIL 002 Yazılım Doğrulama ve Sınama Dönem Projesi

BankAccount API, hesap açma, para yatırma/çekme, hesaplar arası transfer, hesap dondurma/kapatma
ve aylık faiz hesaplama işlemlerini sunan basit bir banka hesap yönetim REST servisidir. Uygulama
Spring Boot 3 ve H2 bellek içi veritabanı ile geliştirilmiştir. **Uygulamada bilerek bırakılmış
hatalar bulunmaktadır.** Bu dönem boyunca göreviniz; statik analiz, kara kutu, beyaz kutu, TDD, BDD,
entegrasyon ve performans testi tekniklerini kullanarak bu uygulamayı sistematik biçimde test etmek,
hataları bulmak ve bulgularınızı raporlamaktır. Doğru davranışın tek referansı
[docs/GEREKSINIMLER.md](docs/GEREKSINIMLER.md) belgesidir.

Proje için öğretim elemanının PDF’sindeki **18 Aralık 2026 Cuma** teslim tarihi esas alınır.
Kısım 1’in kanıtları ve PDF ile eşleştirmesi raporda bulunur. [Nihai rapor](docs/RAPOR.md) · [Teslim denetimi](docs/TESLIM_KONTROLU.md)

---

## Gereksinimler

- **Java 17** (JDK — ör. [Eclipse Temurin](https://adoptium.net/))
- **Maven 3.8+**
- Git, bir IDE (IntelliJ IDEA / VS Code / Eclipse)
- İsteğe bağlı: Postman, Apache JMeter, SonarQube / SonarLint

Kurulumu kontrol edin:

```bash
java -version
mvn -version
```

## Nasıl Çalıştırılır

```bash
mvn spring-boot:run
```

Uygulama `http://localhost:8080` adresinde ayağa kalkar. Veritabanı bellek içidir; uygulama her
yeniden başlatıldığında veriler sıfırlanır.

Yerel Postman veya JMeter provası için farklı bir port gerektiğinde
`mvn spring-boot:run "-Dspring-boot.run.arguments=--server.port=8081"` komutuyla portu seçin.

Diğer faydalı komutlar:

| Komut | Açıklama |
|-------|----------|
| `mvn clean test -DexcludedGroups=hata` | Temiz derlemede normal testleri ve JaCoCo ölçümünü çalıştırır |
| `mvn checkstyle:check` | Statik kod stili kontrolü |
| `mvn package -DexcludedGroups=hata` | Normal testleri çalıştırır ve `target/bankaccount-api-1.0.0.jar` üretir |
| `mvn test -Dgroups=hata` | Kasıtlı kusurları gösteren testleri çalıştırır. Assertion başarısızlıkları beklenir. |

Paketlenen uygulamayı `java -jar target/bankaccount-api-1.0.0.jar` ile çalıştırabilirsiniz.
Windows’ta JaCoCo için boşluk veya Türkçe karakter içermeyen bir proje yolu kullanın.

## H2 Veritabanı Konsolu

Uygulama çalışırken tarayıcıdan açın: **http://localhost:8080/h2-console**

| Alan | Değer |
|------|-------|
| JDBC URL | `jdbc:h2:mem:bankdb` |
| User Name | `sa` |
| Password | *(boş)* |

Tablolar: `ACCOUNTS`, `TRANSACTIONS`.

## API Endpoint'leri (Özet)

| Metot | Yol | Açıklama |
|-------|-----|----------|
| POST | `/api/accounts` | Hesap aç |
| GET | `/api/accounts` | Tüm hesaplar |
| GET | `/api/accounts/{no}` | Hesap bilgisi |
| POST | `/api/accounts/{no}/deposit` | Para yatır |
| POST | `/api/accounts/{no}/withdraw` | Para çek |
| POST | `/api/accounts/{no}/freeze` | Dondur |
| POST | `/api/accounts/{no}/unfreeze` | Dondurmayı kaldır |
| POST | `/api/accounts/{no}/close` | Kapat |
| POST | `/api/accounts/{no}/interest` | Aylık faiz uygula |
| GET | `/api/accounts/{no}/transactions` | İşlem geçmişi |
| POST | `/api/transactions/transfer` | Transfer |
| GET | `/api/transactions/{no}` | Alternatif işlem geçmişi |

İstek/yanıt örnekleri ve durum kodları için: [docs/API.md](docs/API.md)

## Hesap özeti — TDD özelliği

`GET /api/accounts/{accountNumber}/summary` hesabın kalıcı işlem geçmişinden JSON özeti döndürür.

| Alan | Değer |
| --- | --- |
| `accountNumber` | Sorgulanan hesabın numarası |
| `totalDeposited` | Başarılı `DEPOSIT` kayıtlarının toplam tutarı |
| `totalWithdrawn` | Başarılı `WITHDRAWAL` kayıtlarının toplam tutarı |
| `transactionCount` | Tür ve durumdan bağımsız olarak hesaba ait kalıcı işlem kayıtlarının sayısı |

Başlangıç bakiyesi ancak ayrı bir başarılı `DEPOSIT` kaydı varsa toplam yatırmaya girer. Transfer ve faiz tutarları iki toplamın dışında kalır. Geçmişte saklanmış
`FAILED` kayıtları yalnız işlem sayısına katılır. Boş geçmişte iki toplam ve işlem sayısı sıfırdır.
Olmayan hesabın yanıtı `404 Not Found` ve mevcut API hata gövdesidir. Okuma sırasında hesap ve geçmiş korunur.

## Proje Yapısı

```
bankaccount-api/
├── src/main/java/tr/edu/sakarya/bil002/
│   ├── controller/   REST uç noktaları
│   ├── service/      İş kuralları (AccountService, TransactionService)
│   ├── model/        JPA varlıkları ve enum'lar
│   ├── repository/   Spring Data JPA depoları
│   ├── dto/          İstek/yanıt nesneleri
│   └── exception/    Özel istisnalar ve global hata yakalayıcı
├── src/test/java/tr/edu/sakarya/bil002/
│   ├── blackbox/     Kara kutu testleri
│   ├── whitebox/     Servis ve durum testleri
│   ├── integration/  MockMvc entegrasyon testleri
│   └── bdd/          Cucumber koşucusu ve adım tanımları
├── src/test/resources/features/   Çalıştırılan Cucumber feature dosyaları
├── features/                      Örnek Gherkin senaryosu (referans)
├── performans/                    JMeter test planı, çalıştırma kılavuzu ve sonuçlar
└── docs/                          Gereksinimler, API, rapor şablonu
```

## Testler

| Dosya | Teknik | Açıklama |
|-------|--------|----------|
| [Kara kutu](src/test/java/tr/edu/sakarya/bil002/blackbox/) | EP, BVA, karar tablosu, durum geçişi | 107 kara kutu tasarım kimliği, 115 çalıştırma |
| [Beyaz kutu](src/test/java/tr/edu/sakarya/bil002/whitebox/) | Dal ve koşul testi | Servis doğrulamaları, gün sınırı, hesap numarası çakışması, transferin geri alınması |
| [Entegrasyon](src/test/java/tr/edu/sakarya/bil002/integration/) | MockMvc / Spring / H2 | 12 özgün uç nokta ve TDD ile eklenen özet |
| [BDD](src/test/resources/features/) | Cucumber | Beş yeni feature ve bir örnek feature |

> **Not:** Boş test metotları "geçti" olarak görünür. Bir testin anlamlı olması için en az bir
> doğrulama (`assertEquals`, `assertThrows`, `andExpect(...)` vb.) içermesi gerekir.
> Kasıtlı hataları yakalayan testleriniz **kırmızı (başarısız)** olacaktır — bu beklenen bir
> durumdur. Uygulama kodunu düzeltmeyin; bu testleri **`@Tag("hata")`** (Cucumber'da **`@hata`**)
> ile etiketleyin ki CI yeşil kalsın, hatayı da raporlayın. Ayrıntılar:
> [ODEV_REHBERI.md §4](docs/ODEV_REHBERI.md#4-hatayı-yakalayan-testler-hata-etiketi)

BDD senaryoları `src/test/resources/features/` altından çalıştırılır. Adım tanımlarını
`tr.edu.sakarya.bil002.bdd` paketine ekleyin. `features/ornek_senaryo.feature` yalnızca
referans içindir.

## Rapor

[Rapor](docs/RAPOR.md) · [PDF ölçütleri ve kanıtları](docs/TESLIM_KONTROLU.md) · [JMeter çalıştırma kılavuzu](performans/README.md)

Koleksiyon hesap numaralarını `pm.environment` ile taşır. Yerelde koleksiyonla birlikte
[yerel ortam dosyasını](docs/postman/bankaccount.yerel.postman_environment.json) içe aktarıp seçin
(`http://localhost:8080`). Canlı profilde özet klasörü kapalıdır.

```bash
newman run docs/postman/bankaccount.postman_collection.json -e docs/postman/bankaccount.yerel.postman_environment.json
```

Windows’ta canlı koşum için Node.js 22+ ile Newman’ı yerel kurun, kendi örneğinizi başlatın ve
erişim betiğinin gizli istemini kullanın. [Postman koleksiyonu](docs/postman/bankaccount.postman_collection.json)

```powershell
npm install --prefix target/asama-8/runner --no-audit --no-fund newman@6.2.3
powershell -NoProfile -ExecutionPolicy Bypass -File docs/postman/canli-erisim.ps1
powershell -NoProfile -ExecutionPolicy Bypass -File docs/postman/canli-calistir.ps1
```

## Haftalık Görevler

| Hafta | Konu | Görev / Teslim |
|-------|------|----------------|
| 1 | Başlangıç | **Use this template** ile kendi public reponuzu oluşturun (Issues açık), klonlayın, uygulamayı çalıştırın, H2 konsoluna ve API'ye erişin. `ODEV_REHBERI.md` ve `GEREKSINIMLER.md`'yi okuyun. |
| 2 | Statik test | `mvn checkstyle:check` ve kaynak incelemesi. Rapor Bölüm 1. |
| 3 | Denklik sınıfı bölümleme | `deposit`, `withdraw`, `createAccount` için EP tabloları ve testleri. |
| 4 | Sınır değer analizi | Tutar ve limit sınırları için BVA testleri (0, 0,01, limit, limit+0,01 ...). |
| 5 | Karar tablosu | Transfer ve limit kuralları için karar tablosu + testler. |
| 6 | Durum geçiş testi | ACTIVE / FROZEN / CLOSED geçişlerinin tamamı için testler. Rapor Bölüm 2. |
| 7 | Beyaz kutu | JaCoCo raporunu inceleyin, kapsanmayan dallar için test ekleyin. Hedef: `service` paketinde ≥ %80 dal kapsama. `jacoco.csv`'yi `docs/kapsama/` altına commit edin. Rapor Bölüm 3. |
| 8 | TDD | **Yeni bir özelliği** kırmızı-yeşil-yeniden düzenleme döngüsüyle geliştirin (her adım ayrı commit). Rapor Bölüm 4. |
| 9 | BDD | Örnek hariç **en az 5** feature dosyası yazın ve adımlarını tanımlayın. Rapor Bölüm 5. |
| 10 | Entegrasyon / API | `AccountControllerIntegrationTest`'i tamamlayın; Postman koleksiyonunu `docs/postman/` altına ekleyin. Rapor Bölüm 6. |
| 11 | Performans | JMeter ile yük testi (ör. 50 eşzamanlı kullanıcı para yatırma/transfer); `.jmx` ve sonuçları `performans/` altına ekleyin. Rapor Bölüm 7. |
| 12 | CI/CD | Son commit'te pipeline'ın yeşil olduğundan ve `@hata` özetinin göründüğünden emin olun. Rapor Bölüm 8. |
| 13 | Rapor | Bulunan tüm hataları listeleyin, raporu tamamlayın ve teslim edin. Rapor Bölüm 9–10. |

## Sürekli Entegrasyon (GitHub Actions)

[.github/workflows/ci.yml](.github/workflows/ci.yml) içindeki **BIL002 CI Pipeline**,
`main` ve `develop` dallarına yapılan her **push**'ta ve bu dallara açılan her **pull request**'te
otomatik çalışır. Sırasıyla: Checkstyle → derleme → testler (`hata` etiketliler hariç, geçmesi
zorunlu) → `hata` etiketli testler (kırmızı olması beklenir, pipeline'ı bozmaz; özeti çalışmanın
**Summary** sayfasında) → JaCoCo raporu. Testler başarısız olsa bile JaCoCo raporu, test sonuçları
ve Checkstyle raporu **Actions → ilgili çalışma → Artifacts** bölümünden indirilebilir.
