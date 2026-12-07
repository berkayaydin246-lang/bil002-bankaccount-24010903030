package tr.edu.sakarya.bil002.whitebox;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static tr.edu.sakarya.bil002.model.TransactionStatus.FAILED;
import static tr.edu.sakarya.bil002.model.TransactionStatus.SUCCESS;
import static tr.edu.sakarya.bil002.model.TransactionType.TRANSFER;
import static tr.edu.sakarya.bil002.model.TransactionType.WITHDRAWAL;
import static tr.edu.sakarya.bil002.service.AccountService.STANDARD;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import tr.edu.sakarya.bil002.exception.LimitExceededException;
import tr.edu.sakarya.bil002.model.Transaction;
import tr.edu.sakarya.bil002.model.TransactionStatus;
import tr.edu.sakarya.bil002.model.TransactionType;
import tr.edu.sakarya.bil002.repository.TransactionRepository;
import tr.edu.sakarya.bil002.service.AccountService;
import tr.edu.sakarya.bil002.service.TransactionService;

@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:whitebox-daily;DB_CLOSE_DELAY=-1",
    "debug=false"
})
class TransactionServiceWhiteBoxTest {

    @Autowired
    private AccountService accountService;

    @Autowired
    private TransactionService transactionService;

    @Autowired
    private TransactionRepository transactionRepository;

    @Test
    @Tag("hata")
    @DisplayName("EP-47: Önceki günün son çekimi yeni günü etkilemez")
    void oncekiGununBasariliCekimiBugunkuLimiteSayilmaz() {
        LocalDateTime midnight = LocalDate.now(ZoneId.systemDefault()).atStartOfDay();
        String number = accountService.createAccount("Önceki günün çekimi", STANDARD, 10_000.0)
                .getAccountNumber();
        addRecord(number, WITHDRAWAL, SUCCESS, 5_000.0, 10_000.0, midnight.minusSeconds(1));

        double totalAtStartOfDay = transactionService.getDailyWithdrawalTotal(number);

        assertAll("Önceki gün 23:59:59 kaydı yeni günün kotasını tüketmemeli",
                () -> assertEquals(0.0, totalAtStartOfDay, 0.001, "bugünkü çekim toplamı"),
                () -> {
                    accountService.withdraw(number, 5_000.0);
                    assertEquals(5_000.0, accountService.getAccount(number).getBalance(), 0.001);
                    assertEquals(5_000.0, transactionService.getDailyWithdrawalTotal(number), 0.001);
                });
    }

    @Test
    void bugunGeceYarisiBasariliCekimiHesapTipVeDurumaGoreToplanir() {
        LocalDateTime midnight = LocalDate.now(ZoneId.systemDefault()).atStartOfDay();
        String number = accountService.createAccount("Bugünün çekimleri", STANDARD, 10_000.0).getAccountNumber();
        String other = accountService.createAccount("Diğer hesap", STANDARD, 6_000.0).getAccountNumber();
        addRecord(number, WITHDRAWAL, SUCCESS, 800.0, 10_400.0, midnight);
        addRecord(number, WITHDRAWAL, SUCCESS, 400.0, 10_000.0, midnight);
        addRecord(number, WITHDRAWAL, FAILED, 3_000.0, 10_000.0, midnight);
        addRecord(number, TRANSFER, SUCCESS, 4_000.0, 10_000.0, midnight);
        addRecord(other, WITHDRAWAL, SUCCESS, 2_000.0, 6_000.0, midnight);

        double total = transactionService.getDailyWithdrawalTotal(number);
        accountService.withdraw(number, 3_800.0);
        assertThrows(LimitExceededException.class, () -> accountService.withdraw(number, 0.01));

        assertAll(
                () -> assertEquals(1_200.0, total, 0.001, "yalnız ilgili hesabın başarılı çekimleri"),
                () -> assertEquals(5_000.0, transactionService.getDailyWithdrawalTotal(number), 0.001),
                () -> assertEquals(6_200.0, accountService.getAccount(number).getBalance(), 0.001),
                () -> assertEquals(6_000.0, accountService.getAccount(other).getBalance(), 0.001));
    }

    private void addRecord(String number, TransactionType type, TransactionStatus status,
            double amount, double balanceAfter, LocalDateTime timestamp) {
        Transaction record = new Transaction(number, type, amount, balanceAfter, "Kontrollü çekim verisi", status);
        record.setTimestamp(timestamp);
        transactionRepository.saveAndFlush(record);
    }
}
