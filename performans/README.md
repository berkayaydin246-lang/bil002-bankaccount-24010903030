# BankAccount JMeter planı

Plan Apache JMeter 5.6.3 ile açılır. Ölçüm Java 17 ile CLI modunda yapılır. Windows çalıştırıcısı Python 3.9+ gerektirir. [Apache JMeter CLI ve HTML raporu](https://jmeter.apache.org/usermanual/get-started.html#non_gui)

## Hazırlık ve koşum

Komutları repo kökünde çalıştırın. `$jmeter` değerine kendi JMeter kurulum dizininizi yazın. Yerel prova için API `127.0.0.1:8081` üzerinde çalışmalıdır. Çalıştırıcı her senaryo için yeni hesaplar açar, başlangıç durumunu doğrular, CLI koşusunu başlatır ve son bakiye ile geçmişi sorgular.

```powershell
$jmeter = 'C:\SDTPROJE\araclar\apache-jmeter-5.6.3'
powershell -NoProfile -ExecutionPolicy Bypass -File .\performans\calistir.ps1 -JMeterHome $jmeter -Senaryo deposit -Yerel
powershell -NoProfile -ExecutionPolicy Bypass -File .\performans\calistir.ps1 -JMeterHome $jmeter -Senaryo transfer -Yerel
```

Canlı koşum için portalda size ayrılan örneği başlatın ve [yerel erişim betiğini](../docs/postman/canli-erisim.ps1) kullanarak erişimi kaydedin. Aynı komutlarda `-Yerel` anahtarını kaldırın. Yatırma koşumunu tamamlayıp sonucu değerlendirdikten sonra servis kararlıysa transferi başlatın. Erişim bilgisi Windows kullanıcı hesabına bağlı şifreli dosyadan okunur. Canlı yol ön eki JMeter alt sürecine ortam değişkeniyle aktarılır.

| Profil | Kullanıcı | Ramp-up | Süre sınırı | İstek aralığı | Kullanıcı başına örnek sınırı | Tutar |
| --- | ---: | ---: | ---: | ---: | ---: | ---: |
| Yerel prova | 2 | 1 sn | 10 sn | 400 ms | 2 | Yatırma 10 TL, transfer 5 TL |
| Canlı yatırma | 50 | 12 sn | 60 sn | 2.250 ms | 28 | 10 TL |
| Canlı transfer | 16 | 8 sn | 40 sn | 2.200 ms | 20 | 5 TL |

Canlı yatırma profili en fazla 1.400, transfer profili en fazla 320 yük örneği üretebilir. Süre ve bekleme sınırları aynı anda uygulanır. Erişim reddi, yönlendirme veya 429 durumunda plan durur. Altı ardışık ya da toplam 12 ağ veya sunucu hatası da durdurma nedenidir.

## Plan parametreleri

JMX’i JMeter arayüzünde açarak yapılandırmayı inceleyebilirsiniz. CLI ile doğrudan çalıştırırken parametreler `-Jad=değer` biçimindedir.

| Parametre | Kullanım |
| --- | --- |
| `scenario` | `deposit` veya `transfer` |
| `apiScheme`, `apiHost`, `apiPort` | Yerel HTTP veya öğrenci örneğinin HTTPS sunucusu. Canlı ön ek süreçte `BIL002_JMETER_PATH_PREFIX` ile verilir. |
| `accountA`, `accountB` | Yeni ACTIVE hesap numaraları. Transfer için iki ayrı ve yeterli bakiyeli hesap gerekir. |
| `threads`, `ramp`, `duration` | Kullanıcı sayısı, ramp-up ve süre. Son ikisi saniye cinsinden. |
| `iterations`, `pacingMs`, `amount` | Kullanıcı başına örnek sınırı, istekler arası süre (ms) ve işlem tutarı (TL). |

Canlı çıktı için çalıştırıcıyı kullanın. CSV, JMeter HTML paneli ve bakiye kanıtı ayrı koşum dizinlerinde `target/asama-9` altında üretilir. Hazırlık ve kapanış çağrıları JMeter CSV’sine girmez. URL, istek ve yanıt gövdeleri ile başlıkları CSV’ye kaydedilmez. HTML panelinin kullandığı tanı alanlarına sabit durum metni yazılır. [JMeter HTML rapor biçimi](https://jmeter.apache.org/usermanual/generating-dashboard.html)
