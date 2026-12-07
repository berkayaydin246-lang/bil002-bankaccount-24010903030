package tr.edu.sakarya.bil002.whitebox;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static tr.edu.sakarya.bil002.service.AccountService.STANDARD;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.NestedExceptionUtils;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import tr.edu.sakarya.bil002.model.Account;
import tr.edu.sakarya.bil002.model.AccountStatus;
import tr.edu.sakarya.bil002.model.Transaction;
import tr.edu.sakarya.bil002.service.AccountService;

@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:whitebox-account;DB_CLOSE_DELAY=-1",
    "logging.level.org.hibernate.SQL=DEBUG",
    "debug=false"
})
class AccountServiceWhiteBoxTest {

    @Autowired
    private AccountService accountService;

    @Autowired
    private JdbcTemplate jdbc;

    @Test
    void deposit_nullTutarServisteReddedilir() {
        String number = accountService.createAccount("Null yatırma", STANDARD, 100.0).getAccountNumber();

        assertThrows(IllegalArgumentException.class, () -> accountService.deposit(number, null));

        assertAccountUnchanged(number, 100.0);
    }

    @Test
    void withdraw_nullTutarServisteReddedilir() {
        String number = accountService.createAccount("Null çekim", STANDARD, 100.0).getAccountNumber();

        assertThrows(IllegalArgumentException.class, () -> accountService.withdraw(number, null));

        assertAccountUnchanged(number, 100.0);
    }

    @Test
    void transfer_nullTutarServisteReddedilir() {
        String source = accountService.createAccount("Null kaynak", STANDARD, 100.0).getAccountNumber();
        String target = accountService.createAccount("Null hedef", STANDARD, 50.0).getAccountNumber();

        assertThrows(IllegalArgumentException.class, () -> accountService.transfer(source, target, null));

        assertAll(() -> assertAccountUnchanged(source, 100.0), () -> assertAccountUnchanged(target, 50.0));
    }

    @Test
    void transfer_ikinciKayitReddedilinceIkiHesapVeGecmisGeriAlinir() {
        String source = accountService.createAccount("Atomiklik kaynak", STANDARD, 1_000.0).getAccountNumber();
        String target = accountService.createAccount("Atomiklik hedef", STANDARD, 500.0).getAccountNumber();
        accountService.deposit(source, 100.0);
        accountService.deposit(target, 50.0);
        double sourceBalance = accountService.getAccount(source).getBalance();
        double targetBalance = accountService.getAccount(target).getBalance();
        List<Long> sourceRecords = historyIds(source);
        List<Long> targetRecords = historyIds(target);
        assertEquals(1, sourceRecords.size(), "kaynak başlangıç kaydı");
        assertEquals(1, targetRecords.size(), "hedef başlangıç kaydı");
        assertFalse(TransactionSynchronizationManager.isActualTransactionActive(),
                "Transfer kendi Spring transaction sınırından geçmeli");
        assertTrue(target.matches("[1-9][0-9]{9}"), "H2 kısıtında kullanılacak hesap numarası");

        // Teste ait H2 kısıtı yalnızca hedef hesabın TRANSFER kaydını reddeder.
        jdbc.execute("ALTER TABLE transactions ADD CONSTRAINT wb_reject_incoming_transfer "
                + "CHECK (account_number <> '" + target + "' OR type <> 'TRANSFER')");
        try {
            var failure = assertThrows(DataIntegrityViolationException.class,
                    () -> accountService.transfer(source, target, 250.0));

            assertAll(
                    () -> assertTrue(NestedExceptionUtils.getMostSpecificCause(failure).getMessage()
                            .contains("WB_REJECT_INCOMING_TRANSFER"), "Hedef kaydı test kısıtına ulaştı"),
                    () -> assertFalse(TransactionSynchronizationManager.isActualTransactionActive()),
                    () -> assertEquals(sourceBalance, accountService.getAccount(source).getBalance(), 0.001),
                    () -> assertEquals(targetBalance, accountService.getAccount(target).getBalance(), 0.001),
                    () -> assertEquals(sourceRecords, historyIds(source), "kaynak geçmişi"),
                    () -> assertEquals(targetRecords, historyIds(target), "hedef geçmişi"));
        } finally {
            jdbc.execute("ALTER TABLE transactions DROP CONSTRAINT wb_reject_incoming_transfer");
        }
    }

    private List<Long> historyIds(String number) {
        return accountService.getTransactionHistory(number).stream().map(Transaction::getId).toList();
    }

    private void assertAccountUnchanged(String number, double balance) {
        Account account = accountService.getAccount(number);
        assertAll(
                () -> assertEquals(balance, account.getBalance(), 0.001),
                () -> assertEquals(AccountStatus.ACTIVE, account.getStatus()),
                () -> assertTrue(accountService.getTransactionHistory(number).isEmpty()));
    }
}
