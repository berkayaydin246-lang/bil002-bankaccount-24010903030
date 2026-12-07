package tr.edu.sakarya.bil002.blackbox;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;

import com.fasterxml.jackson.databind.JsonNode;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class MoneyMovementBlackBoxTest extends BankAccountBlackBoxSupport {

    @ParameterizedTest(name = "{0}")
    @CsvSource({
        "BVA-06, STANDARD, deposit, 100, 0, 0.01, 100.01",
        "BVA-09, STANDARD, withdraw, 100, 0, 0.01, 99.99",
        "BVA-13, STANDARD, deposit, 100, 0, 9999.99, 10099.99",
        "BVA-14, STANDARD, deposit, 100, 0, 10000, 10100",
        "BVA-16, PREMIUM, deposit, 100, 0, 49999.99, 50099.99",
        "BVA-17, PREMIUM, deposit, 100, 0, 50000, 50100",
        "BVA-19, STANDARD, withdraw, 1000, 0, 999.99, 0.01",
        "BVA-25, STANDARD, withdraw, 10000, 2000, 2999.99, 5000.01",
        "BVA-26, STANDARD, withdraw, 10000, 2000, 3000, 5000",
        "BVA-28, PREMIUM, withdraw, 30000, 8000, 11999.99, 10000.01",
        "KT-10, PREMIUM, deposit, 100, 0, 20000, 20100",
        "KT-12, PREMIUM, withdraw, 15000, 0, 10000, 5000"
    })
    void gecerliParaIslemiBakiyeyiVeGecmisiGunceller(String id, String type, String operation,
            double initial, double alreadyWithdrawn, double amount, double expectedBalance) throws Exception {
        verifySuccessfulMovement(type, operation, initial, alreadyWithdrawn, amount, expectedBalance);
    }

    @Tag("hata")
    @ParameterizedTest(name = "{0}")
    @CsvSource({
        "BVA-20, STANDARD, withdraw, 1000, 0, 1000, 0",
        "BVA-29, PREMIUM, withdraw, 30000, 8000, 12000, 10000"
    })
    void gecerliParaIslemiBakiyeyiVeGecmisiGuncellerHata(String id, String type, String operation,
            double initial, double alreadyWithdrawn, double amount, double expectedBalance) throws Exception {
        verifySuccessfulMovement(type, operation, initial, alreadyWithdrawn, amount, expectedBalance);
    }

    private void verifySuccessfulMovement(String type, String operation, double initial,
            double alreadyWithdrawn, double amount, double expectedBalance) throws Exception {
        String number = account(type, initial);
        if (alreadyWithdrawn > 0) {
            money(number, "withdraw", alreadyWithdrawn).statusIs(200);
        }
        var before = history(number);

        Reply result = money(number, operation, amount);

        assertSuccessfulMovement(result, number, operation, amount, expectedBalance, before);
    }

    @Tag("hata")
    @ParameterizedTest(name = "{0}")
    @CsvSource({
        "EP-16, STANDARD, FROZEN, deposit, 1000, 0, 100, 409",
        "EP-17, STANDARD, CLOSED, deposit, 0, 0, 100, 409",
        "EP-18, STANDARD, FROZEN, withdraw, 1000, 0, 100, 409",
        "EP-19, STANDARD, CLOSED, withdraw, 0, 0, 100, 0",
        "BVA-04, STANDARD, ACTIVE, deposit, 100, 0, -0.01, 400",
        "BVA-05, STANDARD, ACTIVE, deposit, 100, 0, 0, 400",
        "BVA-07, STANDARD, ACTIVE, withdraw, 100, 0, -0.01, 400",
        "BVA-08, STANDARD, ACTIVE, withdraw, 100, 0, 0, 400",
        "BVA-15, STANDARD, ACTIVE, deposit, 100, 0, 10000.01, 422",
        "BVA-18, PREMIUM, ACTIVE, deposit, 100, 0, 50000.01, 422",
        "BVA-21, STANDARD, ACTIVE, withdraw, 1000, 0, 1000.01, 422",
        "BVA-27, STANDARD, ACTIVE, withdraw, 10000, 2000, 3000.01, 422",
        "BVA-30, PREMIUM, ACTIVE, withdraw, 30000, 8000, 12000.01, 422",
        "KT-09, STANDARD, ACTIVE, deposit, 100, 0, 20000, 422",
        "KT-11, STANDARD, ACTIVE, withdraw, 15000, 0, 10000, 422"
    })
    void reddedilenSayisalIslemBakiyeyiKorurVeKaydaGecer(String id, String type, String status,
            String operation, double initial, double alreadyWithdrawn, double amount, int code) throws Exception {
        verifyRejectedMovement(type, status, operation, initial, alreadyWithdrawn, amount, code);
    }

    private void verifyRejectedMovement(String type, String status, String operation, double initial,
            double alreadyWithdrawn, double amount, int code) throws Exception {
        String number = account(type, initial, status);
        if (alreadyWithdrawn > 0) {
            money(number, "withdraw", alreadyWithdrawn).statusIs(200);
        }
        double balance = initial - alreadyWithdrawn;
        var before = history(number);

        Reply result = money(number, operation, amount);

        assertRejectedMovement(result, number, status, operation, amount, code, balance, before);
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource({"EP-14, deposit", "EP-15, withdraw"})
    void olmayanHesaptaParaIslemiReddedilir(String id, String operation) throws Exception {
        String missing = absentNumber();
        Set<String> before = listedNumbers();

        Reply result = money(missing, operation, 100);

        assertAll(() -> assertError(result, accountPath(missing) + "/" + operation, 404),
                () -> assertEquals(before, listedNumbers(), "hesap listesi"));
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource(value = {
        "EP-39a;deposit;{}",
        "EP-39b;deposit;{\"amount\":null}",
        "EP-39c;deposit;{\"amount\":\"abc\"}",
        "EP-40a;withdraw;{}",
        "EP-40b;withdraw;{\"amount\":null}",
        "EP-40c;withdraw;{\"amount\":\"abc\"}",
        "EP-42;deposit;{\"amount\":100"
    }, delimiter = ';')
    void gecersizParaIslemiGovdesiReddedilir(String id, String operation, String payload) throws Exception {
        verifyInvalidPayload(operation, payload);
    }

    private void verifyInvalidPayload(String operation, String payload) throws Exception {
        String number = account(STANDARD, 1000);
        String path = accountPath(number) + "/" + operation;
        var before = history(number);

        Reply result = sendJson(path, payload);

        assertAll(() -> assertError(result, path, 400),
                () -> assertAccount(number, 1000, ACTIVE),
                () -> assertNoSuccessAdded(number, before));
    }

    @Test
    @Tag("hata")
    @DisplayName("EP-43")
    void limitNedeniyleReddedilenCekimGunlukLimiteSayilmaz() throws Exception {
        String number = account(STANDARD, 10000);
        Reply rejected = money(number, "withdraw", 5000.01);
        var afterRejection = history(number);
        AccountState afterRejectedState = state(number);
        Reply accepted = money(number, "withdraw", 5000);

        assertAll(
                () -> assertError(rejected, accountPath(number) + "/withdraw", 422),
                () -> assertEquals(new AccountState(10000, ACTIVE), afterRejectedState),
                () -> {
                    assertEquals(1, afterRejection.size(), "ret sonrası geçmiş");
                    assertTransaction(afterRejection.get(0), number, "WITHDRAWAL", "FAILED", 5000.01, 10000);
                },
                () -> assertSuccessfulMovement(accepted, number, "withdraw", 5000, 5000, afterRejection));
    }

    @Test
    @DisplayName("EP-44")
    void gunlukCekimLimitiHesabaOzelHesaplanir() throws Exception {
        String first = account(STANDARD, 10000);
        String second = account(STANDARD, 10000);
        var firstBefore = history(first);
        var secondBefore = history(second);

        Reply firstResult = money(first, "withdraw", 5000);
        Reply secondResult = money(second, "withdraw", 5000);

        assertAll(() -> assertSuccessfulMovement(firstResult, first, "withdraw", 5000, 5000, firstBefore),
                () -> assertSuccessfulMovement(secondResult, second, "withdraw", 5000, 5000, secondBefore));
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource({"EP-48a, STANDARD, 10000, 20100", "EP-48b, PREMIUM, 50000, 100100"})
    void yatirmaUstLimitiIslemBasinaUygulanir(String id, String type, double amount,
            double expectedBalance) throws Exception {
        String number = account(type, 100);

        Reply first = money(number, "deposit", amount);
        var afterFirst = history(number);
        Reply second = money(number, "deposit", amount);

        assertAll(
                () -> {
                    first.statusIs(200);
                    assertMoney(100 + amount, first.json().path("balance"), "ilk yatırma");
                    assertEquals(1, afterFirst.size(), "ilk yatırma işlem sayısı");
                    assertTransaction(afterFirst.get(0), number, "DEPOSIT", "SUCCESS", amount, 100 + amount);
                },
                () -> assertSuccessfulMovement(second, number, "deposit", amount, expectedBalance, afterFirst));
    }

    @Test
    @Tag("hata")
    @DisplayName("EP-49")
    void yetersizBakiyeliCekimSonrakiGunlukLimitiAzaltmaz() throws Exception {
        String number = account(STANDARD, 100);

        Reply rejected = money(number, "withdraw", 200);
        AccountState afterRejectedState = state(number);
        var afterRejection = history(number);
        Reply deposit = money(number, "deposit", 4900);
        var afterDeposit = history(number);
        Reply accepted = money(number, "withdraw", 5000);

        assertAll(
                () -> assertError(rejected, accountPath(number) + "/withdraw", 422),
                () -> assertEquals(new AccountState(100, ACTIVE), afterRejectedState),
                () -> {
                    assertEquals(1, afterRejection.size(), "ret sonrası geçmiş");
                    assertTransaction(afterRejection.get(0), number, "WITHDRAWAL", "FAILED", 200, 100);
                },
                () -> {
                    deposit.statusIs(200);
                    assertMoney(5000, deposit.json().path("balance"), "yatırma sonrası bakiye");
                },
                () -> assertSuccessfulMovement(accepted, number, "withdraw", 5000, 0, afterDeposit));
    }

    private void assertSuccessfulMovement(Reply reply, String number, String operation, double amount,
            double balance, JsonNode before) {
        assertAll(
                () -> reply.statusIs(200),
                reply::isJson,
                () -> assertMoney(balance, reply.json().path("balance"), "yanıt bakiyesi"),
                () -> assertAccount(number, balance, ACTIVE),
                () -> assertAppendedTransaction(number, before, transactionType(operation), "SUCCESS", amount,
                        balance));
    }

    private void assertRejectedMovement(Reply reply, String number, String status, String operation,
            double amount, int expectedCode, double balance, JsonNode before) {
        assertAll(
                () -> {
                    if (expectedCode == 0) {
                        // CLOSED ve yetersiz bakiye birlikte. PDF hata kodu önceliği vermiyor.
                        assertTrue(reply.status() == 409 || reply.status() == 422, reply.rawBody());
                        assertError(reply, accountPath(number) + "/" + operation, reply.status());
                    } else {
                        assertError(reply, accountPath(number) + "/" + operation, expectedCode);
                    }
                },
                () -> assertAccount(number, balance, status),
                () -> assertAppendedTransaction(number, before, transactionType(operation), "FAILED", amount,
                        balance));
    }

    private String transactionType(String operation) {
        return "deposit".equals(operation) ? "DEPOSIT" : "WITHDRAWAL";
    }
}
