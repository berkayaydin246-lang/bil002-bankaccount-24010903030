# language: tr
Özellik: Hesaba para yatırma

  Senaryo taslağı: Yatırma limitine eşit bir tutar kabul edilir
    Diyelim ki müşterinin <tür> türünde 1000 TL bakiyeli ACTIVE hesabı var
    Eğer ki müşteri hesabına <tutar> TL yatırmayı dener
    O zaman müşterinin hesabında <bakiye> TL ve 1 başarılı "yatırma" kaydı olmalı

    Örnekler:
      | tür      | tutar | bakiye |
      | STANDARD | 10000 |  11000 |
      | PREMIUM  | 50000 |  51000 |

  Senaryo taslağı: Yatırma limiti bir kuruş aşılınca bakiye korunur
    Diyelim ki müşterinin <tür> türünde 1000 TL bakiyeli ACTIVE hesabı var
    Eğer ki müşteri hesabına <tutar> TL yatırmayı dener
    O zaman işlem "yatırma limiti" nedeniyle reddedilmeli ve müşterinin ACTIVE hesabında 1000 TL korunmalı

    Örnekler:
      | tür      | tutar    |
      | STANDARD | 10000,01 |
      | PREMIUM  | 50000,01 |

  @hata
  Senaryo: Sıfır lira yatırma isteği reddedilir
    Diyelim ki müşterinin STANDARD türünde 100 TL bakiyeli ACTIVE hesabı var
    Eğer ki müşteri hesabına 0 TL yatırmayı dener
    O zaman işlem "geçersiz tutar" nedeniyle reddedilmeli ve müşterinin ACTIVE hesabında 100 TL korunmalı
