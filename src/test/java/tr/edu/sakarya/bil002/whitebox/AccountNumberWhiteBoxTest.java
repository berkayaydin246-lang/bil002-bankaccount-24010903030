package tr.edu.sakarya.bil002.whitebox;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static tr.edu.sakarya.bil002.service.AccountService.PREMIUM;
import static tr.edu.sakarya.bil002.service.AccountService.STANDARD;

import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.util.AopTestUtils;
import org.springframework.test.util.ReflectionTestUtils;

import tr.edu.sakarya.bil002.model.Account;
import tr.edu.sakarya.bil002.repository.AccountRepository;
import tr.edu.sakarya.bil002.service.AccountService;

@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:whitebox-account-number;DB_CLOSE_DELAY=-1",
    "debug=false"
})
class AccountNumberWhiteBoxTest {

    @Autowired
    private AccountService accountService;

    @Autowired
    private AccountRepository accountRepository;

    @Test
    @Tag("hata")
    void createAccount_ayniNumaraAdayiIkiAyriHesabaKaydedilemez() {
        long seed = 24010903030L;
        AccountService target = AopTestUtils.getUltimateTargetObject(accountService);
        Object originalGenerator = ReflectionTestUtils.getField(target, "random");

        Account first;
        Account second;
        try {
            // Aynı tohumla iki gerçek Random ilk adayı çakıştırır. Sonraki adaylar üretilebilir.
            ReflectionTestUtils.setField(target, "random", new Random(seed));
            first = accountService.createAccount("Çakışma A", STANDARD, 100.0);
            ReflectionTestUtils.setField(target, "random", new Random(seed));
            second = accountService.createAccount("Çakışma B", PREMIUM, 200.0);
        } finally {
            ReflectionTestUtils.setField(target, "random", originalGenerator);
        }
        List<Account> persisted = accountRepository.findAllById(List.of(first.getId(), second.getId()));

        assertAll(
                () -> assertNotEquals(first.getId(), second.getId(), "iki ayrı hesabın kalıcı kimlikleri"),
                () -> assertTrue(first.getAccountNumber().matches("[1-9][0-9]{9}"), "ilk hesap numarası biçimi"),
                () -> assertTrue(second.getAccountNumber().matches("[1-9][0-9]{9}"), "ikinci hesap numarası biçimi"),
                () -> assertEquals(2, persisted.size(), "iki hesap da veritabanında"),
                () -> assertEquals(2L, persisted.stream().map(Account::getAccountNumber).distinct().count(),
                        () -> "saklanan hesap numaraları: "
                                + persisted.stream().map(Account::getAccountNumber).toList()));
    }
}
