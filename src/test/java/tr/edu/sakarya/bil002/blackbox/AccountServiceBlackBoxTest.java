package tr.edu.sakarya.bil002.blackbox;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class AccountServiceBlackBoxTest extends BankAccountBlackBoxSupport {

    @ParameterizedTest(name = "{0}")
    @CsvSource({
        "EP-01, Ayşe Yılmaz, STANDARD, 1000",
        "EP-02, Deniz Kaya, PREMIUM, 100.25",
        "BVA-02, Deniz Kaya, STANDARD, 0",
        "BVA-03, Deniz Kaya, STANDARD, 0.01"
    })
    void gecerliHesapAcilir(String id, String owner, String type, double amount) throws Exception {
        Reply result = send(ACCOUNTS, accountBody(owner, type, amount));

        assertCreated(result, owner, type, amount);
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource({
        "EP-03, ownerName, NULL",
        "EP-04, ownerName, ''",
        "EP-05, ownerName, '   '",
        "EP-06, accountType, VIP",
        "EP-07, accountType, standard",
        "EP-08, accountType, NULL",
        "EP-09, accountType, 'STANDARD '",
        "EP-38a, ownerName, MISSING",
        "EP-38b, accountType, MISSING"
    })
    void gecersizHesapAcmaReddedilir(String id, String field, String value) throws Exception {
        verifyRejectedAccountCreation(field, value);
    }

    @Tag("hata")
    @ParameterizedTest(name = "{0}")
    @CsvSource({
        "BVA-01, initialBalance, -0.01"
    })
    void gecersizHesapAcmaReddedilirHata(String id, String field, String value) throws Exception {
        verifyRejectedAccountCreation(field, value);
    }

    private void verifyRejectedAccountCreation(String field, String value) throws Exception {
        Set<String> before = listedNumbers();
        Map<String, Object> body = new HashMap<>(accountBody("Deniz Kaya", STANDARD, 100));
        if ("MISSING".equals(value)) {
            body.remove(field);
        } else if ("NULL".equals(value)) {
            body.put(field, null);
        } else if ("initialBalance".equals(field)) {
            body.put(field, Double.valueOf(value));
        } else {
            body.put(field, value);
        }

        Reply result = send(ACCOUNTS, body);

        assertAll(() -> assertError(result, ACCOUNTS, 400),
                () -> assertEquals(before, listedNumbers(), "ret sonrası hesap listesi"));
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource({"EP-10, true", "EP-11, false"})
    void baslangicBakiyesiVerilmezseSifirdir(String id, boolean explicitNull) throws Exception {
        Map<String, Object> body = new HashMap<>(Map.of("ownerName", "Ayşe", "accountType", STANDARD));
        if (explicitNull) {
            body.put("initialBalance", null);
        }

        Reply result = send(ACCOUNTS, body);

        assertCreated(result, "Ayşe", STANDARD, 0);
    }

    @Test
    @DisplayName("EP-12")
    void ardisikAcilanHesapNumaralariBenzersizdir() throws Exception {
        Map<String, Object> body = accountBody("Aynı Sahip", STANDARD, 100);

        List<Reply> accounts = List.of(send(ACCOUNTS, body), send(ACCOUNTS, body), send(ACCOUNTS, body));

        Set<String> numbers = new HashSet<>();
        for (Reply response : accounts) {
            String number = assertCreated(response, "Aynı Sahip", STANDARD, 100);
            assertTrue(numbers.add(number), "Tekrarlanan hesap numarası: " + number);
            assertAccount(number, 100, ACTIVE);
        }
    }

    @Test
    @DisplayName("EP-13")
    void eszamanliAcilanHesapNumaralariBenzersizdir() throws Exception {
        List<String> owners = List.of("Eşzamanlı A", "Eşzamanlı B", "Eşzamanlı C", "Eşzamanlı D");
        var workers = Executors.newFixedThreadPool(owners.size());
        CountDownLatch ready = new CountDownLatch(owners.size());
        CountDownLatch start = new CountDownLatch(1);

        try {
            var responses = owners.stream().map(owner -> workers.submit(() -> {
                ready.countDown();
                assertTrue(start.await(10, TimeUnit.SECONDS), "Başlangıç sinyali alınamadı");
                return send(ACCOUNTS, accountBody(owner, STANDARD, 100));
            })).toList();
            assertTrue(ready.await(10, TimeUnit.SECONDS), "İstekler zamanında hazırlanamadı");
            start.countDown();

            Set<String> numbers = new HashSet<>();
            for (int i = 0; i < owners.size(); i++) {
                Reply result = responses.get(i).get(15, TimeUnit.SECONDS);
                String number = assertCreated(result, owners.get(i), STANDARD, 100);
                assertTrue(numbers.add(number), "Tekrarlanan hesap numarası: " + number);
                Reply lookup = read(accountPath(number));
                lookup.statusIs(200);
                assertEquals(owners.get(i), lookup.json().path("ownerName").asText());
            }
        } finally {
            workers.shutdownNow();
        }
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource({
        "ST-01, ACTIVE, 100, freeze, 200, FROZEN",
        "ST-02, ACTIVE, 100, unfreeze, 409, ACTIVE",
        "ST-03, ACTIVE, 0, close, 200, CLOSED",
        "ST-06, FROZEN, 100, unfreeze, 200, ACTIVE",
        "ST-07, FROZEN, 0, close, 200, CLOSED",
        "ST-09, CLOSED, 0, freeze, 409, CLOSED",
        "ST-10, CLOSED, 0, unfreeze, 409, CLOSED",
        "ST-11, CLOSED, 0, close, 409, CLOSED"
    })
    void durumGecisiKuralaUyar(String id, String initialState, double balance, String operation,
            int code, String finalState) throws Exception {
        verifyTransition(initialState, balance, operation, code, finalState);
    }

    @Tag("hata")
    @ParameterizedTest(name = "{0}")
    @CsvSource({
        "ST-04, ACTIVE, 0.01, close, 409, ACTIVE",
        "ST-05, FROZEN, 100, freeze, 409, FROZEN",
        "ST-08, FROZEN, 0.01, close, 409, FROZEN"
    })
    void durumGecisiKuralaUyarHata(String id, String initialState, double balance, String operation,
            int code, String finalState) throws Exception {
        verifyTransition(initialState, balance, operation, code, finalState);
    }

    private void verifyTransition(String initialState, double balance, String operation,
            int code, String finalState) throws Exception {
        String number = account(STANDARD, balance, initialState);
        var before = history(number);

        Reply result = action(number, operation);

        assertAll(
                () -> {
                    if (code == 200) {
                        result.statusIs(200);
                        result.isJson();
                        assertEquals(finalState, result.json().path("status").asText());
                        assertMoney(balance, result.json().path("balance"), "yanıt bakiyesi");
                    } else {
                        assertError(result, accountPath(number) + "/" + operation, code);
                    }
                },
                () -> assertAccount(number, balance, finalState),
                () -> assertEquals(before, history(number), "durum değişikliği işlem kaydı eklememeli"));
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource({"EP-26, freeze", "EP-27, unfreeze", "EP-28, close", "EP-25, interest"})
    void olmayanHesabaDurumIslemiUygulanamaz(String id, String operation) throws Exception {
        String missing = absentNumber();
        Set<String> before = listedNumbers();

        Reply result = action(missing, operation);

        assertAll(() -> assertError(result, accountPath(missing) + "/" + operation, 404),
                () -> assertEquals(before, listedNumbers(), "hesap listesi"));
    }

    @Test
    @Tag("hata")
    @DisplayName("EP-33")
    void olmayanHesapGetirilemez() throws Exception {
        String path = accountPath(absentNumber());

        Reply result = read(path);

        assertError(result, path, 404);
    }

    @Test
    @DisplayName("EP-35")
    void tumDurumlardakiHesaplarListelenir() throws Exception {
        String active = account(STANDARD, 100);
        String frozen = account(STANDARD, 200, FROZEN);
        String closed = account(PREMIUM, 0, CLOSED);

        Reply result = read(ACCOUNTS);

        result.statusIs(200);
        result.isJson();
        assertTrue(result.json().isArray(), result.rawBody());
        assertAll(() -> assertListedAccount(result, active, ACTIVE, 100),
                () -> assertListedAccount(result, frozen, FROZEN, 200),
                () -> assertListedAccount(result, closed, CLOSED, 0));
    }

    private String assertCreated(Reply response, String owner, String type, double expected) throws Exception {
        var created = response.json();
        String number = created.path("accountNumber").asText();
        assertAll(() -> response.statusIs(201),
                response::isJson,
                () -> assertTrue(created.path("id").isIntegralNumber(), "sayısal hesap kimliği"),
                () -> assertTrue(number.matches("[1-9][0-9]{9}"), "hesap numarası: " + number),
                () -> assertEquals(owner, created.path("ownerName").asText()),
                () -> assertEquals(type, created.path("accountType").asText()),
                () -> assertEquals(ACTIVE, created.path("status").asText()),
                () -> assertMoney(expected, created.path("balance"), "başlangıç bakiyesi"),
                () -> LocalDateTime.parse(created.path("createdAt").asText()),
                () -> LocalDateTime.parse(created.path("updatedAt").asText()));
        assertTrue(history(number).isEmpty(), "hesap açılışında işlem kaydı olmamalı");
        return number;
    }

    private void assertListedAccount(Reply reply, String number, String status, double balance) {
        for (var element : reply.json()) {
            if (number.equals(element.path("accountNumber").asText())) {
                assertEquals(status, element.path("status").asText());
                assertMoney(balance, element.path("balance"), "listedeki bakiye");
                return;
            }
        }
        throw new AssertionError("Hesap listede yok: " + number);
    }
}
