# language: tr
Özellik: Hesaplar arası para transferi

  Senaryo: Aktif hesaplar arasındaki transfer iki hesaba da yansır
    Diyelim ki müşterinin STANDARD türünde 1000 TL bakiyeli ACTIVE hesabı var
    Ve alıcının 500 TL bakiyeli ACTIVE hesabı var
    Eğer ki müşteri alıcıya 250 TL aktarmayı dener
    O zaman müşterinin bakiyesi 750 TL, alıcının bakiyesi 750 TL olmalı ve ikisine de başarılı transfer kaydı yazılmalı

  Senaryo: Dondurulmuş kaynak hesaptan transfer yapılamaz
    Diyelim ki müşterinin STANDARD türünde 1000 TL bakiyeli FROZEN hesabı var
    Ve alıcının 500 TL bakiyeli ACTIVE hesabı var
    Eğer ki müşteri alıcıya 250 TL aktarmayı dener
    O zaman transfer reddedilmeli ve müşterinin FROZEN hesabında 1000 TL, alıcının ACTIVE hesabında 500 TL korunmalı

  @hata
  Senaryo: Müşteri kendine para transfer edemez
    Diyelim ki müşterinin STANDARD türünde 1000 TL bakiyeli ACTIVE hesabı var
    Eğer ki müşteri kendi hesabına 100 TL aktarmayı dener
    O zaman işlem "aynı hesap" nedeniyle reddedilmeli ve müşterinin ACTIVE hesabında 1000 TL korunmalı

  @hata
  Senaryo taslağı: Aktif olmayan hedef hesaba transfer yapılamaz
    Diyelim ki müşterinin STANDARD türünde 1000 TL bakiyeli ACTIVE hesabı var
    Ve alıcının <bakiye> TL bakiyeli <durum> hesabı var
    Eğer ki müşteri alıcıya 100 TL aktarmayı dener
    O zaman transfer reddedilmeli ve müşterinin ACTIVE hesabında 1000 TL, alıcının <durum> hesabında <bakiye> TL korunmalı

    Örnekler:
      | durum  | bakiye |
      | FROZEN |    500 |
      | CLOSED |      0 |
