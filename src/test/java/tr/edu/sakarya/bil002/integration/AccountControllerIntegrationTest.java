package tr.edu.sakarya.bil002.integration;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasItems;
import static org.hamcrest.Matchers.matchesPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.util.Map;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

class AccountControllerIntegrationTest extends ApiIntegrationSupport {

    @Test
    @DisplayName("API-01")
    void createAccount_gecerliIstek_201Donmeli() throws Exception {
        var response = create("Deniz Kaya", PREMIUM, 1_000.50);
        var body = payload(response.andExpect(status().isCreated())
                .andExpect(jsonPath("$.accountNumber", matchesPattern("[1-9][0-9]{9}")))
                .andExpect(jsonPath("$.ownerName").value("Deniz Kaya")));
        String number = body.path("accountNumber").asText();

        expectAccount(response, 201, number, PREMIUM, ACTIVE, 1_000.50);
        LocalDateTime.parse(body.path("createdAt").asText());
        LocalDateTime.parse(body.path("updatedAt").asText());
        expectAccount(read(accountPath(number)), 200, number, PREMIUM, ACTIVE, 1_000.50);
        assertTrue(history(number).isEmpty(), "açılış bakiyesi işlem geçmişine yazılmamalı");
    }

    @Test
    @DisplayName("API-02")
    void createAccount_bosSahip400Donmeli() throws Exception {
        var before = accountNumbers();

        expectError(create(" ", STANDARD, 100), 400, ACCOUNTS);

        assertEquals(before, accountNumbers());
    }

    @Test
    @Tag("hata")
    @DisplayName("API-03 / H-01")
    void createAccount_negatifBakiye400Donmeli() throws Exception {
        var before = accountNumbers();
        var response = create("Negatif bakiye", STANDARD, -0.01);

        assertAll(
                () -> expectError(response, 400, ACCOUNTS),
                () -> assertEquals(before, accountNumbers(), "geçersiz istek hesap oluşturmamalı"));
    }

    @Test
    @DisplayName("API-04")
    void listAccounts_jsonDizisiIkiHesabiIcerir() throws Exception {
        String first = account(STANDARD, 100);
        String second = account(PREMIUM, 200);

        read(ACCOUNTS).andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$").isArray())
                .andExpect(jsonPath("$[*].accountNumber", hasItems(first, second)));
    }

    @Test
    @DisplayName("API-05")
    void getAccount_varOlanHesabiDoner() throws Exception {
        String number = account(PREMIUM, 50.25);

        expectAccount(read(accountPath(number)), 200, number, PREMIUM, ACTIVE, 50.25);
    }

    @Test
    @Tag("hata")
    @DisplayName("API-06 / H-02")
    void getAccount_bulunamayan_404Donmeli() throws Exception {
        String number = absentNumber();
        String path = accountPath(number);
        var response = read(path);

        expectError(response, 404, path);
        response.andExpect(jsonPath("$.message", containsString(number)));
    }

    @Test
    @DisplayName("API-07")
    void deposit_aktifHesap_200Donmeli() throws Exception {
        String number = account(STANDARD, 1_000);

        expectAccount(money(number, "deposit", 500.25), 200, number, STANDARD, ACTIVE, 1_500.25);

        expectAccount(read(accountPath(number)), 200, number, STANDARD, ACTIVE, 1_500.25);
        expectSingleTransaction(number, "DEPOSIT", "SUCCESS", 500.25, 1_500.25);
    }

    @Test
    @DisplayName("API-08")
    void deposit_tutarEksikse400Donmeli() throws Exception {
        String number = account(STANDARD, 100);
        String path = accountPath(number) + "/deposit";

        expectError(submit(path, Map.of()), 400, path);

        expectUnchanged(number, STANDARD, ACTIVE, 100);
        assertTrue(history(number).isEmpty(), "geçersiz gövde servise işlem olarak iletilmemeli");
    }

    @Test
    @DisplayName("API-09")
    void deposit_limitAsiminda422VeBakiyeKorunur() throws Exception {
        String number = account(PREMIUM, 100);

        expectError(money(number, "deposit", 50_000.01), 422, accountPath(number) + "/deposit");

        expectUnchanged(number, PREMIUM, ACTIVE, 100);
    }

    @Test
    @Tag("hata")
    @DisplayName("API-10 / H-08")
    void deposit_sifirTutar400Donmeli() throws Exception {
        String number = account(STANDARD, 100);
        var response = money(number, "deposit", 0);

        assertAll(
                () -> expectError(response, 400, accountPath(number) + "/deposit"),
                () -> expectUnchanged(number, STANDARD, ACTIVE, 100));
    }

    @Test
    @DisplayName("API-11")
    void withdraw_gecerliIstekBakiyeyiVeGecmisiGunceller() throws Exception {
        String number = account(STANDARD, 1_000);

        expectAccount(money(number, "withdraw", 200.25), 200, number, STANDARD, ACTIVE, 799.75);

        expectAccount(read(accountPath(number)), 200, number, STANDARD, ACTIVE, 799.75);
        expectSingleTransaction(number, "WITHDRAWAL", "SUCCESS", 200.25, 799.75);
    }

    @Test
    @DisplayName("API-12")
    void withdraw_yetersizBakiyede422VeHesapKorunur() throws Exception {
        String number = account(STANDARD, 100);

        expectError(money(number, "withdraw", 100.01), 422, accountPath(number) + "/withdraw");

        expectUnchanged(number, STANDARD, ACTIVE, 100);
    }

    @Test
    @Tag("hata")
    @DisplayName("API-13 / H-07")
    void withdraw_donmusHesapta409Donmeli() throws Exception {
        String number = account(STANDARD, 1_000);
        action(number, "freeze").andExpect(status().isOk());

        var response = money(number, "withdraw", 100);

        assertAll(
                () -> expectError(response, 409, accountPath(number) + "/withdraw"),
                () -> expectUnchanged(number, STANDARD, FROZEN, 1_000));
    }

    @Test
    @DisplayName("API-14")
    void freeze_aktifHesabiBakiyeKorunarakDondurur() throws Exception {
        String number = account(STANDARD, 150);

        expectAccount(action(number, "freeze"), 200, number, STANDARD, FROZEN, 150);

        expectAccount(read(accountPath(number)), 200, number, STANDARD, FROZEN, 150);
        assertTrue(history(number).isEmpty());
    }

    @Test
    @Tag("hata")
    @DisplayName("API-15 / H-03")
    void freeze_tekrarDondurma409Donmeli() throws Exception {
        String number = account(STANDARD, 150);
        action(number, "freeze").andExpect(status().isOk());

        var response = action(number, "freeze");

        assertAll(
                () -> expectError(response, 409, accountPath(number) + "/freeze"),
                () -> expectUnchanged(number, STANDARD, FROZEN, 150));
    }

    @Test
    @DisplayName("API-16")
    void unfreeze_donmusHesabiBakiyeKorunarakAcar() throws Exception {
        String number = account(STANDARD, 150);
        action(number, "freeze").andExpect(status().isOk());

        expectAccount(action(number, "unfreeze"), 200, number, STANDARD, ACTIVE, 150);

        expectAccount(read(accountPath(number)), 200, number, STANDARD, ACTIVE, 150);
        assertTrue(history(number).isEmpty());
    }

    @Test
    @DisplayName("API-17")
    void unfreeze_aktifHesapta409Doner() throws Exception {
        String number = account(STANDARD, 150);

        expectError(action(number, "unfreeze"), 409, accountPath(number) + "/unfreeze");

        expectUnchanged(number, STANDARD, ACTIVE, 150);
    }

    @Test
    @DisplayName("API-18")
    void close_sifirBakiyeliHesabiKapatir() throws Exception {
        String number = account(PREMIUM, 0);

        expectAccount(action(number, "close"), 200, number, PREMIUM, CLOSED, 0);

        expectAccount(read(accountPath(number)), 200, number, PREMIUM, CLOSED, 0);
        assertTrue(history(number).isEmpty());
    }

    @Test
    @Tag("hata")
    @DisplayName("API-19 / H-04")
    void close_bakiyeliHesapta409Donmeli() throws Exception {
        String number = account(STANDARD, 0.01);

        var response = action(number, "close");

        assertAll(
                () -> expectError(response, 409, accountPath(number) + "/close"),
                () -> expectUnchanged(number, STANDARD, ACTIVE, 0.01));
    }

    @Test
    @DisplayName("API-20")
    void interest_bakiyeyiVeIslemKaydiniDondurur() throws Exception {
        String number = account(STANDARD, 1_200);

        expectAccount(action(number, "interest"), 200, number, STANDARD, ACTIVE, 1_203);

        expectSingleTransaction(number, "INTEREST", "SUCCESS", 3, 1_203);
    }

    @Test
    @DisplayName("API-21")
    void interest_donmusHesapta409Doner() throws Exception {
        String number = account(STANDARD, 1_200);
        action(number, "freeze").andExpect(status().isOk());

        expectError(action(number, "interest"), 409, accountPath(number) + "/interest");

        expectUnchanged(number, STANDARD, FROZEN, 1_200);
    }

    @Test
    @Tag("hata")
    @DisplayName("API-22 / H-10")
    void interest_yarimKurusBirKurusaYuvarlanmali() throws Exception {
        String number = account(STANDARD, 2);
        var response = action(number, "interest");

        assertAll(
                () -> expectAccount(response, 200, number, STANDARD, ACTIVE, 2.01),
                () -> expectSingleTransaction(number, "INTEREST", "SUCCESS", 0.01, 2.01));
    }
}
