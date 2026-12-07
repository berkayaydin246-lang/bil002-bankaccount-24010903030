package tr.edu.sakarya.bil002.blackbox;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;

import com.fasterxml.jackson.databind.JsonNode;

import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class TransferBlackBoxTest extends BankAccountBlackBoxSupport {

    @ParameterizedTest(name = "{0}")
    @CsvSource({
        "BVA-12, 100, 50, 0.01, 99.99, 50.01",
        "BVA-22, 1000, 500, 999.99, 0.01, 1499.99",
        "BVA-23, 1000, 500, 1000, 0, 1500"
    })
    void transferIkiBakiyeyiVeIkiGecmisiGunceller(String id, double fromBalance, double toBalance,
            double amount, double fromAfter, double toAfter) throws Exception {
        verifySuccessfulTransfer(fromBalance, toBalance, amount, fromAfter, toAfter);
    }

    private void verifySuccessfulTransfer(double fromBalance, double toBalance, double amount,
            double fromAfter, double toAfter) throws Exception {
        String from = account(STANDARD, fromBalance);
        String to = account(STANDARD, toBalance);

        Reply result = transfer(from, to, amount);

        assertAll(
                () -> assertTransferResponse(result, from, to, amount),
                () -> assertAccount(from, fromAfter, ACTIVE),
                () -> assertAccount(to, toAfter, ACTIVE),
                () -> assertEquals(fromBalance + toBalance, state(from).balance() + state(to).balance(),
                        CENT_TOLERANCE, "iki hesabın toplam bakiyesi"),
                () -> assertSingleTransaction(from, "TRANSFER", "SUCCESS", amount, fromAfter),
                () -> assertSingleTransaction(to, "TRANSFER", "SUCCESS", amount, toAfter));
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource({
        "KT-01, MISSING, 0, ACTIVE, 500, 100, 404",
        "KT-02, ACTIVE, 1000, MISSING, 0, 100, 404",
        "KT-03, MISSING, 0, MISSING, 0, 100, 404",
        "KT-05, FROZEN, 1000, ACTIVE, 500, 100, 409",
        "KT-07, CLOSED, 0, ACTIVE, 500, 100, 0",
        "BVA-10, ACTIVE, 100, ACTIVE, 50, -0.01, 400",
        "BVA-11, ACTIVE, 100, ACTIVE, 50, 0, 400",
        "BVA-24, ACTIVE, 1000, ACTIVE, 500, 1000.01, 422"
    })
    void reddedilenTransferHesaplariDegistirmez(String id, String fromState, double fromBalance,
            String toState, double toBalance, double amount, int expectedCode) throws Exception {
        verifyRejectedTransfer(fromState, fromBalance, toState, toBalance, amount, expectedCode);
    }

    @Tag("hata")
    @ParameterizedTest(name = "{0}")
    @CsvSource({
        "KT-04, ACTIVE, 1000, SAME, 1000, 100, 400",
        "KT-06, ACTIVE, 1000, FROZEN, 500, 100, 409",
        "KT-08, ACTIVE, 1000, CLOSED, 0, 100, 409"
    })
    void reddedilenTransferHesaplariDegistirmezHata(String id, String fromState, double fromBalance,
            String toState, double toBalance, double amount, int expectedCode) throws Exception {
        verifyRejectedTransfer(fromState, fromBalance, toState, toBalance, amount, expectedCode);
    }

    private void verifyRejectedTransfer(String fromState, double fromBalance, String toState,
            double toBalance, double amount, int expectedCode) throws Exception {
        String from = "MISSING".equals(fromState) ? absentNumber() : account(STANDARD, fromBalance, fromState);
        String to = switch (toState) {
            case "SAME" -> from;
            case "MISSING" -> absentNumber(from);
            default -> account(STANDARD, toBalance, toState);
        };
        var listedBefore = listedNumbers();
        JsonNode fromBefore = "MISSING".equals(fromState) ? null : history(from);
        JsonNode toBefore = "MISSING".equals(toState) ? null : history(to);

        Reply result = transfer(from, to, amount);

        assertAll(
                () -> {
                    if (expectedCode == 0) {
                        // Kapalı kaynak aynı zamanda yetersiz bakiyeli. Belgede öncelik tanımlı değil.
                        assertTrue(result.status() == 409 || result.status() == 422, result.rawBody());
                        assertError(result, TRANSFER, result.status());
                    } else {
                        assertError(result, TRANSFER, expectedCode);
                    }
                },
                () -> assertEquals(listedBefore, listedNumbers(), "transfer hesap açmamalı"),
                () -> verifyUnchangedAccount(from, fromState, fromBalance, fromBefore, expectedCode == 404),
                () -> {
                    if (!from.equals(to)) {
                        verifyUnchangedAccount(to, toState, toBalance, toBefore, expectedCode == 404);
                    }
                });
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource({"EP-41a, fromAccount", "EP-41b, toAccount", "EP-41c, amount"})
    void zorunluTransferAlaniEksikseReddedilir(String id, String field) throws Exception {
        verifyMissingTransferField(field);
    }

    private void verifyMissingTransferField(String field) throws Exception {
        String from = account(STANDARD, 1000);
        String to = account(STANDARD, 500);
        JsonNode fromBefore = history(from);
        JsonNode toBefore = history(to);
        var body = new HashMap<>(transferBody(from, to, 100));
        body.remove(field);

        Reply result = send(TRANSFER, body);

        assertAll(() -> assertError(result, TRANSFER, 400),
                () -> verifyUnchangedAccount(from, ACTIVE, 1000, fromBefore, false),
                () -> verifyUnchangedAccount(to, ACTIVE, 500, toBefore, false));
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource({
        "EP-45, STANDARD, 70000, 10000, 60000, 10000, 70000, 5000, 5000"
    })
    void transferLimitlenmezVeGunlukCekimeSayilmaz(String id, String type, double fromBalance,
            double toBalance, double amount, double sourceAfterTransfer, double targetAfterTransfer,
            double withdrawal, double sourceAfterWithdrawal) throws Exception {
        verifyTransferExcludedFromWithdrawal(type, fromBalance, toBalance, amount, sourceAfterTransfer,
                targetAfterTransfer, withdrawal, sourceAfterWithdrawal);
    }

    @Tag("hata")
    @ParameterizedTest(name = "{0}")
    @CsvSource({
        "EP-46, PREMIUM, 150000, 500, 110000, 40000, 110500, 20000, 20000"
    })
    void transferLimitlenmezVeGunlukCekimeSayilmazHata(String id, String type, double fromBalance,
            double toBalance, double amount, double sourceAfterTransfer, double targetAfterTransfer,
            double withdrawal, double sourceAfterWithdrawal) throws Exception {
        verifyTransferExcludedFromWithdrawal(type, fromBalance, toBalance, amount, sourceAfterTransfer,
                targetAfterTransfer, withdrawal, sourceAfterWithdrawal);
    }

    private void verifyTransferExcludedFromWithdrawal(String type, double fromBalance, double toBalance,
            double amount, double sourceAfterTransfer, double targetAfterTransfer, double withdrawal,
            double sourceAfterWithdrawal) throws Exception {
        String from = account(type, fromBalance);
        String to = account(type, toBalance);

        Reply transferred = transfer(from, to, amount);
        AccountState sourceAfter = state(from);
        AccountState targetAfter = state(to);
        JsonNode sourceTransferHistory = history(from);
        Reply withdrawn = money(from, "withdraw", withdrawal);

        assertAll(
                () -> assertTransferResponse(transferred, from, to, amount),
                () -> assertEquals(sourceAfterTransfer, sourceAfter.balance(), CENT_TOLERANCE, "kaynak"),
                () -> assertEquals(targetAfterTransfer, targetAfter.balance(), CENT_TOLERANCE, "hedef"),
                () -> {
                    assertEquals(1, sourceTransferHistory.size());
                    assertTransaction(sourceTransferHistory.get(0), from, "TRANSFER", "SUCCESS", amount,
                            sourceAfterTransfer);
                },
                () -> assertSingleTransaction(to, "TRANSFER", "SUCCESS", amount, targetAfterTransfer),
                () -> withdrawn.statusIs(200),
                () -> assertAccount(from, sourceAfterWithdrawal, ACTIVE),
                () -> assertAppendedTransaction(from, sourceTransferHistory, "WITHDRAWAL", "SUCCESS", withdrawal,
                        sourceAfterWithdrawal));
    }

    private void verifyUnchangedAccount(String number, String status, double balance, JsonNode before,
            boolean missingCounterparty) {
        if (before != null) {
            assertAll(() -> assertAccount(number, balance, status), () -> {
                if (missingCounterparty) {
                    assertEquals(before, history(number), "mevcut olmayan karşı tarafla transfer kayıt oluşturmamalı");
                } else {
                    assertNoSuccessAdded(number, before);
                }
            });
        }
    }

    private void assertTransferResponse(Reply reply, String from, String to, double amount) {
        reply.statusIs(200);
        reply.isJson();
        assertAll(
                () -> assertFalse(reply.json().path("message").asText().isBlank(), "başarı mesajı"),
                () -> assertEquals(from, reply.json().path("fromAccount").asText(), "kaynak hesap"),
                () -> assertEquals(to, reply.json().path("toAccount").asText(), "hedef hesap"),
                () -> assertMoney(amount, reply.json().path("amount"), "transfer tutarı"));
    }
}
