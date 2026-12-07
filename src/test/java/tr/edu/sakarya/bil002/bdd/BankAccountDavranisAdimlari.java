package tr.edu.sakarya.bil002.bdd;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;

import io.cucumber.java.ParameterType;
import io.cucumber.java.tr.Diyelimki;
import io.cucumber.java.tr.Eğerki;
import io.cucumber.java.tr.Ozaman;

import tr.edu.sakarya.bil002.exception.InsufficientBalanceException;
import tr.edu.sakarya.bil002.exception.InvalidAccountStateException;
import tr.edu.sakarya.bil002.exception.LimitExceededException;
import tr.edu.sakarya.bil002.model.Account;
import tr.edu.sakarya.bil002.model.AccountStatus;
import tr.edu.sakarya.bil002.model.Transaction;
import tr.edu.sakarya.bil002.model.TransactionStatus;
import tr.edu.sakarya.bil002.model.TransactionType;
import tr.edu.sakarya.bil002.service.AccountService;

public class BankAccountDavranisAdimlari {

    private static final double TOLERANCE = 0.001;

    @Autowired
    private AccountService accountService;

    private String customerNumber;
    private String recipientNumber;
    private int customerSuccessBefore;
    private int recipientSuccessBefore;
    private RuntimeException rejection;
    private double transferAmount;

    @ParameterType("[0-9]+(?:,[0-9]{1,2})?")
    public Double tutar(String amount) {
        return Double.valueOf(amount.replace(',', '.'));
    }

    @Diyelimki("müşterinin {word} türünde {tutar} TL bakiyeli {word} hesabı var")
    public void musteriHesabi(String type, double balance, String status) {
        assertAll("Yeni Cucumber senaryosunun durumu",
                () -> assertNull(customerNumber, "Önceki müşteri hesabı"),
                () -> assertNull(recipientNumber, "Önceki alıcı hesabı"),
                () -> assertNull(rejection, "Önceki işlem reddi"));
        customerNumber = openAccount("BDD Müşteri", type, balance, AccountStatus.valueOf(status));
    }

    @Diyelimki("alıcının {tutar} TL bakiyeli {word} hesabı var")
    public void aliciHesabi(double balance, String status) {
        recipientNumber = openAccount("BDD Alıcı", AccountService.STANDARD, balance, AccountStatus.valueOf(status));
    }

    @Eğerki("müşteri hesabına {tutar} TL yatırmayı dener")
    public void musteriYatirmayiDener(double amount) {
        attempt(() -> accountService.deposit(customerNumber, amount));
    }

    @Eğerki("müşteri hesabından {tutar} TL çekmeyi dener")
    public void musteriCekmeyiDener(double amount) {
        attempt(() -> accountService.withdraw(customerNumber, amount));
    }

    @Eğerki("müşteri alıcıya {tutar} TL aktarmayı dener")
    public void musteriAliciyaAktarmayiDener(double amount) {
        transferAmount = amount;
        attempt(() -> accountService.transfer(customerNumber, recipientNumber, amount));
    }

    @Eğerki("müşteri kendi hesabına {tutar} TL aktarmayı dener")
    public void musteriKendineAktarmayiDener(double amount) {
        attempt(() -> accountService.transfer(customerNumber, customerNumber, amount));
    }

    @Eğerki("müşteri hesabını dondurmayı dener")
    public void musteriDondurmayiDener() {
        attempt(() -> accountService.freezeAccount(customerNumber));
    }

    @Eğerki("müşteri hesabını çözmeyi dener")
    public void musteriCozmeyiDener() {
        attempt(() -> accountService.unfreezeAccount(customerNumber));
    }

    @Eğerki("müşteri hesabını kapatmayı dener")
    public void musteriKapatmayiDener() {
        attempt(() -> accountService.closeAccount(customerNumber));
    }

    @Eğerki("müşteri hesabına aylık faiz uygulanmasını ister")
    public void musteriFaizIster() {
        attempt(() -> accountService.calculateInterest(customerNumber));
    }

    @Ozaman("müşterinin hesabında {tutar} TL ve {int} başarılı {string} kaydı olmalı")
    public void musteriBakiyesiVeIslemSayisi(double balance, int count, String kind) {
        TransactionType type = switch (kind) {
            case "yatırma" -> TransactionType.DEPOSIT;
            case "çekim" -> TransactionType.WITHDRAWAL;
            default -> throw new IllegalArgumentException("Bilinmeyen işlem türü: " + kind);
        };
        List<Transaction> entries = successes(customerNumber);
        assertAll(
                () -> assertNull(rejection, "Para işlemi kabul edilmeli"),
                () -> assertAccount(customerNumber, AccountStatus.ACTIVE, balance),
                () -> assertEquals(count, entries.size(), "Başarılı işlem sayısı"),
                () -> assertTrue(entries.stream().allMatch(entry -> entry.getType() == type),
                        "İşlem kayıtlarının türü: " + kind));
    }

    @Ozaman("işlem {string} nedeniyle reddedilmeli ve müşterinin {word} hesabında {tutar} TL korunmalı")
    public void musteriIslemiReddedilir(String reason, String status, double balance) {
        Class<? extends RuntimeException> expected = switch (reason) {
            case "geçersiz tutar", "aynı hesap" -> IllegalArgumentException.class;
            case "yatırma limiti" -> LimitExceededException.class;
            case "yetersiz bakiye" -> InsufficientBalanceException.class;
            case "hesap durumu" -> InvalidAccountStateException.class;
            default -> throw new IllegalArgumentException("Bilinmeyen ret nedeni: " + reason);
        };
        assertAll(
                () -> assertInstanceOf(expected, rejection, "Beklenen ret nedeni: " + reason),
                () -> assertAccount(customerNumber, AccountStatus.valueOf(status), balance),
                () -> assertEquals(customerSuccessBefore, successes(customerNumber).size(),
                        "Reddedilen işlem başarılı kayıt oluşturmamalı"));
    }

    @Ozaman("müşterinin bakiyesi {tutar} TL, alıcının bakiyesi {tutar} TL olmalı"
            + " ve ikisine de başarılı transfer kaydı yazılmalı")
    public void transferIkiHesabaYansir(double customerBalance, double recipientBalance) {
        assertAll(
                () -> assertNull(rejection, "Transfer kabul edilmeli"),
                () -> assertAccount(customerNumber, AccountStatus.ACTIVE, customerBalance),
                () -> assertAccount(recipientNumber, AccountStatus.ACTIVE, recipientBalance),
                () -> assertSingleRecord(customerNumber, TransactionType.TRANSFER, transferAmount, customerBalance),
                () -> assertSingleRecord(recipientNumber, TransactionType.TRANSFER, transferAmount, recipientBalance));
    }

    @Ozaman("transfer reddedilmeli ve müşterinin {word} hesabında {tutar} TL,"
            + " alıcının {word} hesabında {tutar} TL korunmalı")
    public void transferReddedilir(String customerStatus, double customerBalance,
            String recipientStatus, double recipientBalance) {
        assertAll(
                () -> assertInstanceOf(InvalidAccountStateException.class, rejection, "Transfer reddedilmeli"),
                () -> assertAccount(customerNumber, AccountStatus.valueOf(customerStatus), customerBalance),
                () -> assertAccount(recipientNumber, AccountStatus.valueOf(recipientStatus), recipientBalance),
                () -> assertEquals(customerSuccessBefore, successes(customerNumber).size(),
                        "Gönderenin başarılı işlem sayısı"),
                () -> assertEquals(recipientSuccessBefore, successes(recipientNumber).size(),
                        "Alıcının başarılı işlem sayısı"));
    }

    @Ozaman("müşterinin hesabı {word} olmalı ve {tutar} TL bakiye korunmalı")
    public void musteriDurumuDegisir(String status, double balance) {
        assertAll(
                () -> assertNull(rejection, "Durum geçişi kabul edilmeli"),
                () -> assertAccount(customerNumber, AccountStatus.valueOf(status), balance),
                () -> assertEquals(customerSuccessBefore, successes(customerNumber).size(),
                        "Durum geçişi başarılı parasal işlem oluşturmamalı"));
    }

    @Ozaman("müşterinin hesabına {tutar} TL faiz eklenmeli ve bakiye {tutar} TL olmalı")
    public void faizBakiyeyeVeGecmiseYansir(double interest, double balance) {
        assertAll(
                () -> assertNull(rejection, "Aylık faiz uygulanmalı"),
                () -> assertAccount(customerNumber, AccountStatus.ACTIVE, balance),
                () -> assertSingleRecord(customerNumber, TransactionType.INTEREST, interest, balance));
    }

    private String openAccount(String owner, String type, double balance, AccountStatus status) {
        String number = accountService.createAccount(owner, type, balance).getAccountNumber();
        if (status == AccountStatus.FROZEN) {
            accountService.freezeAccount(number);
        } else if (status == AccountStatus.CLOSED) {
            assertEquals(0.0, balance, TOLERANCE, "Kapalı başlangıç hesabı için sıfır bakiye");
            accountService.closeAccount(number);
        }
        assertAccount(number, status, balance);
        return number;
    }

    private void attempt(Runnable operation) {
        rejection = null;
        customerSuccessBefore = successes(customerNumber).size();
        recipientSuccessBefore = recipientNumber == null ? 0 : successes(recipientNumber).size();
        try {
            operation.run();
        } catch (IllegalArgumentException | InvalidAccountStateException | LimitExceededException
                | InsufficientBalanceException exception) {
            rejection = exception;
        }
    }

    private void assertAccount(String number, AccountStatus status, double balance) {
        Account account = accountService.getAccount(number);
        assertAll(
                () -> assertEquals(status, account.getStatus(), "Hesap durumu"),
                () -> assertEquals(balance, account.getBalance(), TOLERANCE, "Hesap bakiyesi"));
    }

    private void assertSingleRecord(String number, TransactionType type, double amount, double balance) {
        List<Transaction> entries = successes(number);
        assertEquals(1, entries.size(), "Başarılı işlem sayısı");
        Transaction entry = entries.get(0);
        assertAll(
                () -> assertEquals(type, entry.getType(), "İşlem türü"),
                () -> assertEquals(amount, entry.getAmount(), TOLERANCE, "İşlem tutarı"),
                () -> assertEquals(balance, entry.getBalanceAfter(), TOLERANCE, "İşlem sonrası bakiye"));
    }

    private List<Transaction> successes(String number) {
        return accountService.getTransactionHistory(number).stream()
                .filter(entry -> entry.getStatus() == TransactionStatus.SUCCESS)
                .toList();
    }
}
