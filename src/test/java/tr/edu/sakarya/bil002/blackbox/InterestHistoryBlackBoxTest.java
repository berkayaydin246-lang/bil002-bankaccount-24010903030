package tr.edu.sakarya.bil002.blackbox;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;

import com.fasterxml.jackson.databind.JsonNode;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class InterestHistoryBlackBoxTest extends BankAccountBlackBoxSupport {

    @ParameterizedTest(name = "{0}")
    @CsvSource({
        "EP-24, STANDARD, 0, 0, 0",
        "BVA-31, STANDARD, 1.99, 0, 1.99",
        "BVA-34, PREMIUM, 1.19, 0, 1.19"
    })
    void aylikFaizKurusaYuvarlanirVeKaydedilir(String id, String type, double balance, double interest,
            double expectedBalance) throws Exception {
        verifyInterest(type, balance, interest, expectedBalance);
    }

    @Tag("hata")
    @ParameterizedTest(name = "{0}")
    @CsvSource({
        "EP-22, STANDARD, 1000, 2.50, 1002.50",
        "EP-23, PREMIUM, 1000, 4.17, 1004.17",
        "BVA-32, STANDARD, 2.00, 0.01, 2.01",
        "BVA-33, STANDARD, 2.01, 0.01, 2.02",
        "BVA-35, PREMIUM, 1.20, 0.01, 1.21",
        "BVA-36, PREMIUM, 1.21, 0.01, 1.22"
    })
    void aylikFaizKurusaYuvarlanirVeKaydedilirHata(String id, String type, double balance, double interest,
            double expectedBalance) throws Exception {
        verifyInterest(type, balance, interest, expectedBalance);
    }

    private void verifyInterest(String type, double balance, double interest, double expectedBalance)
            throws Exception {
        String number = account(type, balance);

        Reply result = action(number, "interest");

        assertAll(() -> result.statusIs(200),
                result::isJson,
                () -> assertMoney(expectedBalance, result.json().path("balance"), "yanıt bakiyesi"),
                () -> assertAccount(number, expectedBalance, ACTIVE),
                () -> assertSingleTransaction(number, "INTEREST", "SUCCESS", interest, expectedBalance));
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource({"EP-20, FROZEN, 1000", "EP-21, CLOSED, 0"})
    void aktifOlmayanHesabaFaizUygulanmaz(String id, String status, double balance) throws Exception {
        verifyRejectedInterest(status, balance);
    }

    private void verifyRejectedInterest(String status, double balance) throws Exception {
        String number = account(STANDARD, balance, status);
        JsonNode before = history(number);

        Reply result = action(number, "interest");

        assertAll(() -> assertError(result, accountPath(number) + "/interest", 409),
                () -> assertAccount(number, balance, status),
                () -> assertNoSuccessAdded(number, before));
    }

    @Test
    @Tag("hata")
    @DisplayName("EP-29")
    void gecmisHesabaOzelVeYenidenEskiyeSirali() throws Exception {
        String account = account(STANDARD, 1000);
        String other = account(STANDARD, 100);
        money(other, "deposit", 10).statusIs(200);

        money(account, "deposit", 250).statusIs(200);
        money(account, "withdraw", 200).statusIs(200);
        Reply rejected = money(account, "withdraw", 1050.01);
        JsonNode rows = history(account);

        assertAll(
                () -> assertError(rejected, accountPath(account) + "/withdraw", 422),
                () -> assertAccount(account, 1050, ACTIVE),
                () -> assertEquals(3, rows.size(), "başarılı ve başarısız işlem sayısı: " + rows),
                () -> assertDescending(rows),
                () -> {
                    // PDF eşit zaman damgaları için ikincil sıralama ölçütü tanımlamaz.
                    assertContains(rows, account, "WITHDRAWAL", "FAILED", 1050.01, 1050);
                    assertContains(rows, account, "WITHDRAWAL", "SUCCESS", 200, 1050);
                    assertContains(rows, account, "DEPOSIT", "SUCCESS", 250, 1250);
                });
    }

    @Test
    @DisplayName("EP-30")
    void donmusHesapVeGecmisiSorgulanir() throws Exception {
        String number = account(STANDARD, 1000);
        money(number, "deposit", 100).statusIs(200);
        action(number, "freeze").statusIs(200);

        assertAll(() -> assertAccount(number, 1100, FROZEN),
                () -> assertSingleTransaction(number, "DEPOSIT", "SUCCESS", 100, 1100));
    }

    @Test
    @DisplayName("EP-31")
    void kapaliHesapVeGecmisiSorgulanir() throws Exception {
        String number = account(STANDARD, 100);
        String recipient = account(STANDARD, 0);
        money(number, "withdraw", 50).statusIs(200);
        transfer(number, recipient, 50).statusIs(200);
        JsonNode beforeClose = history(number);
        action(number, "close").statusIs(200);

        JsonNode afterClose = history(number);

        assertAll(() -> assertAccount(number, 0, CLOSED),
                () -> assertEquals(beforeClose, afterClose, "kapatma geçmişi değiştirmemeli"),
                () -> assertEquals(2, afterClose.size(), "kapalı hesabın iki geçmiş kaydı"),
                () -> assertContains(afterClose, number, "WITHDRAWAL", "SUCCESS", 50, 50),
                () -> assertContains(afterClose, number, "TRANSFER", "SUCCESS", 50, 0));
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource({"EP-32, false", "EP-37, true"})
    void olmayanHesabinGecmisiReddedilir(String id, boolean alternative) throws Exception {
        String missing = absentNumber();
        String path = alternative ? "/api/transactions/" + missing : accountPath(missing) + "/transactions";

        Reply result = read(path);

        assertError(result, path, 404);
    }

    @Test
    @DisplayName("EP-36")
    void alternatifIslemGecmisiAyniVeriyiDoner() throws Exception {
        String number = account(STANDARD, 1000);
        money(number, "deposit", 100).statusIs(200);
        money(number, "withdraw", 50).statusIs(200);
        JsonNode primary = history(number);

        Reply alternative = read("/api/transactions/" + number);

        alternative.statusIs(200);
        alternative.isJson();
        assertEquals(2, primary.size(), "karşılaştırılan geçmişte iki işlem");
        assertDescending(primary);
        assertEquals(primary, alternative.json(), "kayıtlar ve sıraları");
    }

    private void assertDescending(JsonNode rows) {
        for (int i = 1; i < rows.size(); i++) {
            LocalDateTime previous = LocalDateTime.parse(rows.get(i - 1).path("timestamp").asText());
            LocalDateTime current = LocalDateTime.parse(rows.get(i).path("timestamp").asText());
            assertTrue(!previous.isBefore(current), "Geçmiş sıralaması yeniden eskiye: " + rows);
        }
    }

    private void assertContains(JsonNode rows, String number, String type, String status, double amount,
            double balance) {
        for (JsonNode row : rows) {
            if (type.equals(row.path("type").asText()) && status.equals(row.path("status").asText())) {
                assertTransaction(row, number, type, status, amount, balance);
                return;
            }
        }
        throw new AssertionError("Geçmişte " + type + "/" + status + " kaydı eksik: " + rows);
    }
}
