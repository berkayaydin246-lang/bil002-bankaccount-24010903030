# language: tr
Özellik: Hesabın durumunu yönetme

  Senaryo: Hesap dondurulup çözüldüğünde bakiye korunur
    Diyelim ki müşterinin STANDARD türünde 100 TL bakiyeli ACTIVE hesabı var
    Eğer ki müşteri hesabını dondurmayı dener
    O zaman müşterinin hesabı FROZEN olmalı ve 100 TL bakiye korunmalı
    Eğer ki müşteri hesabını çözmeyi dener
    O zaman müşterinin hesabı ACTIVE olmalı ve 100 TL bakiye korunmalı

  Senaryo: Kapalı hesap yeniden etkinleştirilemez
    Diyelim ki müşterinin STANDARD türünde 0 TL bakiyeli CLOSED hesabı var
    Eğer ki müşteri hesabını çözmeyi dener
    O zaman işlem "hesap durumu" nedeniyle reddedilmeli ve müşterinin CLOSED hesabında 0 TL korunmalı

  @hata
  Senaryo: Dondurulmuş hesap tekrar dondurulamaz
    Diyelim ki müşterinin STANDARD türünde 100 TL bakiyeli FROZEN hesabı var
    Eğer ki müşteri hesabını dondurmayı dener
    O zaman işlem "hesap durumu" nedeniyle reddedilmeli ve müşterinin FROZEN hesabında 100 TL korunmalı

  @hata
  Senaryo taslağı: Bir kuruş bakiyesi olan hesap kapatılamaz
    Diyelim ki müşterinin STANDARD türünde 0,01 TL bakiyeli <durum> hesabı var
    Eğer ki müşteri hesabını kapatmayı dener
    O zaman işlem "hesap durumu" nedeniyle reddedilmeli ve müşterinin <durum> hesabında 0,01 TL korunmalı

    Örnekler:
      | durum  |
      | ACTIVE |
      | FROZEN |
