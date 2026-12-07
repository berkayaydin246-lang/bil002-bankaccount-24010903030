# language: tr
Özellik: Hesaptan para çekme

  Senaryo: Aynı gün yapılan çekimler günlük sınıra kadar kabul edilir
    Diyelim ki müşterinin STANDARD türünde 7000 TL bakiyeli ACTIVE hesabı var
    Eğer ki müşteri hesabından 2000 TL çekmeyi dener
    O zaman müşterinin hesabında 5000 TL ve 1 başarılı "çekim" kaydı olmalı
    Eğer ki müşteri hesabından 3000 TL çekmeyi dener
    O zaman müşterinin hesabında 2000 TL ve 2 başarılı "çekim" kaydı olmalı

  Senaryo: Bakiye yetersizse para çekilemez
    Diyelim ki müşterinin STANDARD türünde 1000 TL bakiyeli ACTIVE hesabı var
    Eğer ki müşteri hesabından 1000,01 TL çekmeyi dener
    O zaman işlem "yetersiz bakiye" nedeniyle reddedilmeli ve müşterinin ACTIVE hesabında 1000 TL korunmalı

  @hata
  Senaryo: Günlük limit yeterliyse bakiyenin tamamı çekilebilir
    Diyelim ki müşterinin STANDARD türünde 1000 TL bakiyeli ACTIVE hesabı var
    Eğer ki müşteri hesabından 1000 TL çekmeyi dener
    O zaman müşterinin hesabında 0 TL ve 1 başarılı "çekim" kaydı olmalı

  @hata
  Senaryo: Dondurulmuş hesaptan para çekilemez
    Diyelim ki müşterinin STANDARD türünde 1000 TL bakiyeli FROZEN hesabı var
    Eğer ki müşteri hesabından 100 TL çekmeyi dener
    O zaman işlem "hesap durumu" nedeniyle reddedilmeli ve müşterinin FROZEN hesabında 1000 TL korunmalı
