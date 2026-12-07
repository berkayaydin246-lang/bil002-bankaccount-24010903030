package tr.edu.sakarya.bil002.integration;

import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.http.MediaType;

class TransactionControllerIntegrationTest extends ApiIntegrationSupport {

    @Test
    @DisplayName("API-23")
    void transfer_ikiBakiyeyiVeIkiKaydiGunceller() throws Exception {
        String from = account(STANDARD, 1_000);
        String to = account(PREMIUM, 500);

        transfer(from, to, 250.25).andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.message").value("Transfer başarılı"))
                .andExpect(jsonPath("$.fromAccount").value(from))
                .andExpect(jsonPath("$.toAccount").value(to))
                .andExpect(jsonPath("$.amount").isNumber())
                .andExpect(jsonPath("$.amount").value(is(250.25), Double.class));

        expectAccount(read(accountPath(from)), 200, from, STANDARD, ACTIVE, 749.75);
        expectAccount(read(accountPath(to)), 200, to, PREMIUM, ACTIVE, 750.25);
        expectSingleTransaction(from, "TRANSFER", "SUCCESS", 250.25, 749.75);
        expectSingleTransaction(to, "TRANSFER", "SUCCESS", 250.25, 750.25);
    }

    @Test
    @DisplayName("API-24")
    void transfer_donmusKaynakta409VeIkiHesapKorunur() throws Exception {
        String from = account(STANDARD, 1_000);
        String to = account(STANDARD, 500);
        action(from, "freeze").andExpect(status().isOk());

        expectError(transfer(from, to, 100), 409, TRANSFER);

        expectUnchanged(from, STANDARD, FROZEN, 1_000);
        expectUnchanged(to, STANDARD, ACTIVE, 500);
    }

    @Test
    @Tag("hata")
    @DisplayName("API-25 / H-11")
    void transfer_ayniHesaba400Donmeli() throws Exception {
        String number = account(STANDARD, 1_000);

        var response = transfer(number, number, 100);

        assertAll(
                () -> expectError(response, 400, TRANSFER),
                () -> expectUnchanged(number, STANDARD, ACTIVE, 1_000));
    }

    @Test
    @Tag("hata")
    @DisplayName("API-26 / H-12")
    void transfer_donmusHedefte409Donmeli() throws Exception {
        String from = account(STANDARD, 1_000);
        String to = account(STANDARD, 500);
        action(to, "freeze").andExpect(status().isOk());

        var response = transfer(from, to, 100);

        assertAll(
                () -> expectError(response, 409, TRANSFER),
                () -> expectUnchanged(from, STANDARD, ACTIVE, 1_000),
                () -> expectUnchanged(to, STANDARD, FROZEN, 500));
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource({"API-27a, /api/accounts/%s/transactions", "API-27b, /api/transactions/%s"})
    void history_ikiYoldaDaHesabaAitKayitlarDogruSirada(String id, String path) throws Exception {
        String number = account(STANDARD, 1_000);
        String other = account(STANDARD, 200);
        money(other, "deposit", 50).andExpect(status().isOk());
        money(number, "deposit", 300).andExpect(status().isOk());
        money(number, "withdraw", 100).andExpect(status().isOk());

        var rows = payload(read(path.formatted(number)).andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$").isArray()));

        assertEquals(2, rows.size(), "sadece istenen hesabın kayıtları");
        expectTransaction(rows.get(0), number, "WITHDRAWAL", "SUCCESS", 100, 1_200);
        expectTransaction(rows.get(1), number, "DEPOSIT", "SUCCESS", 300, 1_300);
        var first = LocalDateTime.parse(rows.get(0).path("timestamp").asText());
        var second = LocalDateTime.parse(rows.get(1).path("timestamp").asText());
        assertFalse(first.isBefore(second), "en yeni işlem önce gelmeli");
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource({"API-28a, /api/accounts/%s/transactions", "API-28b, /api/transactions/%s"})
    void history_ikiYoldaDaOlmayanHesap404Doner(String id, String template) throws Exception {
        String path = template.formatted(absentNumber());

        expectError(read(path), 404, path);
    }

    @Test
    @Tag("hata")
    @DisplayName("API-29 / H-09")
    void history_reddedilenSayisalCekimFailedKaydindaGorunmeli() throws Exception {
        String number = account(STANDARD, 100);

        expectError(money(number, "withdraw", 100.01), 422, accountPath(number) + "/withdraw");

        expectUnchanged(number, STANDARD, ACTIVE, 100);
        expectSingleTransaction(number, "WITHDRAWAL", "FAILED", 100.01, 100);
    }
}
