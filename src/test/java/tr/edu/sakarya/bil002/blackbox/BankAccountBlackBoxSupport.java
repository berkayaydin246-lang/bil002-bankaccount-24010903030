package tr.edu.sakarya.bil002.blackbox;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockHttpServletResponse;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:blackbox;DB_CLOSE_DELAY=-1",
    "logging.level.org.hibernate.SQL=INFO",
    "debug=false"
})
@AutoConfigureMockMvc
abstract class BankAccountBlackBoxSupport {

    static final String ACCOUNTS = "/api/accounts";
    static final String TRANSFER = "/api/transactions/transfer";
    static final String STANDARD = "STANDARD";
    static final String PREMIUM = "PREMIUM";
    static final String ACTIVE = "ACTIVE";
    static final String FROZEN = "FROZEN";
    static final String CLOSED = "CLOSED";
    static final double CENT_TOLERANCE = 0.001;

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper mapper;

    record Reply(int status, String contentType, JsonNode json, String rawBody) {
        void statusIs(int expected) {
            assertEquals(expected, status, rawBody);
        }

        void isJson() {
            assertTrue(contentType != null && MediaType.APPLICATION_JSON.isCompatibleWith(
                    MediaType.parseMediaType(contentType)), rawBody);
        }
    }

    record AccountState(double balance, String status) {
    }

    Reply read(String path) throws Exception {
        return reply(mvc.perform(get(path)).andReturn().getResponse());
    }

    Reply send(String path, Object payload) throws Exception {
        return sendJson(path, mapper.writeValueAsString(payload));
    }

    Reply sendJson(String path, String payload) throws Exception {
        return reply(mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON)
                .content(payload)).andReturn().getResponse());
    }

    Reply action(String number, String action) throws Exception {
        return reply(mvc.perform(post(accountPath(number) + "/" + action)).andReturn().getResponse());
    }

    Reply money(String number, String operation, double amount) throws Exception {
        return send(accountPath(number) + "/" + operation, Map.of("amount", amount));
    }

    Reply transfer(String from, String to, double amount) throws Exception {
        return send(TRANSFER, transferBody(from, to, amount));
    }

    Map<String, Object> transferBody(String from, String to, double amount) {
        return Map.of("fromAccount", from, "toAccount", to, "amount", amount);
    }

    Map<String, Object> accountBody(String owner, String type, double balance) {
        return Map.of("ownerName", owner, "accountType", type, "initialBalance", balance);
    }

    String account(String type, double balance) throws Exception {
        return account(type, balance, ACTIVE);
    }

    String account(String type, double balance, String status) throws Exception {
        Reply creation = send(ACCOUNTS, accountBody("Test Hesabı", type, balance));
        assertTrue(creation.status() >= 200 && creation.status() < 300, creation.rawBody());
        String number = creation.json().path("accountNumber").asText();
        assertTrue(number.matches("[1-9][0-9]{9}"), creation.rawBody());
        if (FROZEN.equals(status)) {
            action(number, "freeze").statusIs(200);
        } else if (CLOSED.equals(status)) {
            action(number, "close").statusIs(200);
        }
        assertAccount(number, balance, status);
        return number;
    }

    String accountPath(String number) {
        return ACCOUNTS + "/" + number;
    }

    Set<String> listedNumbers() throws Exception {
        Reply response = read(ACCOUNTS);
        response.statusIs(200);
        assertTrue(response.json().isArray(), response.rawBody());
        Set<String> numbers = new HashSet<>();
        response.json().forEach(item -> numbers.add(item.path("accountNumber").asText()));
        return numbers;
    }

    String absentNumber(String... alreadyUsed) throws Exception {
        Set<String> excluded = listedNumbers();
        excluded.addAll(Set.of(alreadyUsed));
        for (long candidate = 9_999_999_999L; candidate >= 1_000_000_000L; candidate--) {
            String number = Long.toString(candidate);
            if (!excluded.contains(number)) {
                return number;
            }
        }
        throw new AssertionError("Boş bir hesap numarası bulunamadı");
    }

    AccountState state(String number) throws Exception {
        Reply response = read(accountPath(number));
        response.statusIs(200);
        assertEquals(number, response.json().path("accountNumber").asText(), response.rawBody());
        JsonNode balance = response.json().path("balance");
        assertTrue(balance.isNumber(), response.rawBody());
        return new AccountState(balance.asDouble(), response.json().path("status").asText());
    }

    void assertAccount(String number, double balance, String status) throws Exception {
        AccountState actual = state(number);
        assertAll("Hesap " + number,
                () -> assertEquals(balance, actual.balance(), CENT_TOLERANCE, "bakiye"),
                () -> assertEquals(status, actual.status(), "durum"));
    }

    JsonNode history(String number) throws Exception {
        Reply response = read(accountPath(number) + "/transactions");
        response.statusIs(200);
        response.isJson();
        assertTrue(response.json().isArray(), response.rawBody());
        return response.json();
    }

    void assertTransaction(JsonNode row, String number, String type, String status,
            double amount, double balanceAfter) {
        assertAll("İşlem kaydı " + row,
                () -> assertEquals(number, row.path("accountNumber").asText(), "hesap"),
                () -> assertEquals(type, row.path("type").asText(), "işlem tipi"),
                () -> assertEquals(status, row.path("status").asText(), "işlem durumu"),
                () -> assertMoney(amount, row.path("amount"), "tutar"),
                () -> assertMoney(balanceAfter, row.path("balanceAfter"), "kayıt bakiyesi"),
                () -> LocalDateTime.parse(row.path("timestamp").asText()));
    }

    void assertSingleTransaction(String number, String type, String status,
            double amount, double balanceAfter) throws Exception {
        JsonNode rows = history(number);
        assertEquals(1, rows.size(), "işlem sayısı, geçmiş " + rows);
        assertTransaction(rows.get(0), number, type, status, amount, balanceAfter);
    }

    void assertAppendedTransaction(String number, JsonNode before, String type, String status,
            double amount, double balanceAfter) throws Exception {
        JsonNode after = history(number);
        assertEquals(before.size() + 1, after.size(), "işlem sayısı, geçmiş " + after);
        Set<JsonNode> additions = new HashSet<>();
        after.forEach(additions::add);
        before.forEach(row -> assertTrue(additions.remove(row), "Önceki kayıt değişti: " + row));
        assertEquals(1, additions.size(), "Tek bir yeni kayıt beklenir");
        assertTransaction(additions.iterator().next(), number, type, status, amount, balanceAfter);
    }

    void assertNoSuccessAdded(String number, JsonNode before) throws Exception {
        Set<JsonNode> previous = new HashSet<>();
        before.forEach(previous::add);
        for (JsonNode row : history(number)) {
            assertFalse("SUCCESS".equals(row.path("status").asText()) && !previous.contains(row),
                    "Ret sonrası yeni başarılı kayıt: " + row);
        }
    }

    void assertError(Reply reply, String path, int expectedStatus) {
        reply.statusIs(expectedStatus);
        reply.isJson();
        assertAll("Hata yanıtı " + path,
                () -> assertEquals(expectedStatus, reply.json().path("status").asInt(-1), "JSON status"),
                () -> assertEquals(path, reply.json().path("path").asText(), "JSON path"),
                () -> assertFalse(reply.json().path("error").asText().isBlank(), "JSON error"),
                () -> assertFalse(reply.json().path("message").asText().isBlank(), "JSON message"),
                () -> LocalDateTime.parse(reply.json().path("timestamp").asText()));
    }

    void assertMoney(double expected, JsonNode node, String field) {
        assertTrue(node.isNumber(), field + " sayısal olmalı: " + node);
        assertEquals(expected, node.asDouble(), CENT_TOLERANCE, field);
    }

    private Reply reply(MockHttpServletResponse response) throws Exception {
        String body = response.getContentAsString(java.nio.charset.StandardCharsets.UTF_8);
        String type = response.getContentType();
        JsonNode json = body.isBlank() || type == null
                || !MediaType.APPLICATION_JSON.isCompatibleWith(MediaType.parseMediaType(type))
                ? mapper.missingNode() : mapper.readTree(body);
        return new Reply(response.getStatus(), type, json, body);
    }
}
