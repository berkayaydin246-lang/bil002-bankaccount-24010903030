# language: tr
Özellik: Aylık hesap faizini uygulama

  Senaryo taslağı: Aylık faiz hesap türüne göre bakiyeye ve geçmişe yansır
    Diyelim ki müşterinin <tür> türünde 1200 TL bakiyeli ACTIVE hesabı var
    Eğer ki müşteri hesabına aylık faiz uygulanmasını ister
    O zaman müşterinin hesabına <faiz> TL faiz eklenmeli ve bakiye <bakiye> TL olmalı

    Örnekler:
      | tür      | faiz | bakiye |
      | STANDARD |    3 |   1203 |
      | PREMIUM  |    5 |   1205 |

  Senaryo taslağı: Aktif olmayan hesaplara faiz uygulanmaz
    Diyelim ki müşterinin STANDARD türünde <bakiye> TL bakiyeli <durum> hesabı var
    Eğer ki müşteri hesabına aylık faiz uygulanmasını ister
    O zaman işlem "hesap durumu" nedeniyle reddedilmeli ve müşterinin <durum> hesabında <bakiye> TL korunmalı

    Örnekler:
      | durum  | bakiye |
      | FROZEN |   1000 |
      | CLOSED |      0 |

  @hata
  Senaryo taslağı: Yarım kuruş aylık faiz bir kuruşa yuvarlanır
    Diyelim ki müşterinin <tür> türünde <ilk> TL bakiyeli ACTIVE hesabı var
    Eğer ki müşteri hesabına aylık faiz uygulanmasını ister
    O zaman müşterinin hesabına 0,01 TL faiz eklenmeli ve bakiye <son> TL olmalı

    Örnekler:
      | tür      | ilk  | son  |
      | STANDARD | 2,00 | 2,01 |
      | PREMIUM  | 1,20 | 1,21 |
