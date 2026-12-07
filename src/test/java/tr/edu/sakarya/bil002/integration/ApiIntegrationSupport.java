package tr.edu.sakarya.bil002.integration;

import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.emptyString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:api-integration;DB_CLOSE_DELAY=-1",
    "debug=false"
})
@AutoConfigureMockMvc
abstract class ApiIntegrationSupport {

    static final String ACCOUNTS = "/api/accounts";
    static final String TRANSFER = "/api/transactions/transfer";
    static final String STANDARD = "STANDARD";
    static final String PREMIUM = "PREMIUM";
    static final String ACTIVE = "ACTIVE";
    static final String FROZEN = "FROZEN";
    static final String CLOSED = "CLOSED";

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper json;

    ResultActions read(String path) throws Exception {
        return mvc.perform(get(path).accept(MediaType.APPLICATION_JSON));
    }

    ResultActions submit(String path, Map<String, ?> body) throws Exception {
        return mvc.perform(post(path).accept(MediaType.APPLICATION_JSON).contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(body)));
    }

    ResultActions action(String number, String operation) throws Exception {
        return mvc.perform(post(accountPath(number) + "/" + operation).accept(MediaType.APPLICATION_JSON));
    }

    ResultActions money(String number, String operation, double amount) throws Exception {
        return submit(accountPath(number) + "/" + operation, Map.of("amount", amount));
    }

    ResultActions transfer(String from, String to, double amount) throws Exception {
        return submit(TRANSFER, Map.of("fromAccount", from, "toAccount", to, "amount", amount));
    }

    ResultActions create(String owner, String type, double balance) throws Exception {
        return submit(ACCOUNTS, Map.of("ownerName", owner, "accountType", type, "initialBalance", balance));
    }

    String account(String type, double balance) throws Exception {
        JsonNode result = payload(create("API test hesabı", type, balance).andExpect(status().isCreated()));
        String number = result.path("accountNumber").asText();
        assertTrue(number.matches("[1-9][0-9]{9}"), "hesap hazırlığında geçerli numara");
        return number;
    }

    String accountPath(String number) {
        return ACCOUNTS + "/" + number;
    }

    Set<String> accountNumbers() throws Exception {
        Set<String> numbers = new HashSet<>();
        payload(read(ACCOUNTS).andExpect(status().isOk()).andExpect(jsonPath("$").isArray()))
                .forEach(item -> numbers.add(item.path("accountNumber").asText()));
        return numbers;
    }

    String absentNumber() throws Exception {
        Set<String> numbers = accountNumbers();
        long candidate = 1_000_000_000L;
        while (numbers.contains(Long.toString(candidate))) {
            candidate++;
        }
        return Long.toString(candidate);
    }

    void expectAccount(ResultActions reply, int code, String number, String type, String state, double balance)
            throws Exception {
        reply.andExpect(status().is(code))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.accountNumber").isString())
                .andExpect(jsonPath("$.accountNumber").value(number))
                .andExpect(jsonPath("$.accountType").value(type))
                .andExpect(jsonPath("$.status").value(state))
                .andExpect(jsonPath("$.balance").isNumber())
                .andExpect(jsonPath("$.balance").value(is(balance), Double.class));
    }

    void expectError(ResultActions reply, int code, String path) throws Exception {
        reply.andExpect(status().is(code))
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").isNumber())
                .andExpect(jsonPath("$.status").value(code))
                .andExpect(jsonPath("$.error").value(HttpStatus.valueOf(code).getReasonPhrase()))
                .andExpect(jsonPath("$.message").isString())
                .andExpect(jsonPath("$.message", not(emptyString())))
                .andExpect(jsonPath("$.path").value(path))
                .andExpect(jsonPath("$.timestamp").isString());
        LocalDateTime.parse(payload(reply).path("timestamp").asText());
    }

    void expectUnchanged(String number, String type, String state, double balance) throws Exception {
        expectAccount(read(accountPath(number)), 200, number, type, state, balance);
        for (JsonNode entry : history(number)) {
            assertEquals("FAILED", entry.path("status").asText(), "ret sonrası başarılı işlem olmamalı");
        }
    }

    JsonNode history(String number) throws Exception {
        return payload(read(accountPath(number) + "/transactions").andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$").isArray()));
    }

    void expectTransaction(JsonNode record, String number, String type, String state, double amount,
            double balance) {
        assertTrue(record.path("id").isIntegralNumber(), "işlem kimliği");
        assertEquals(number, record.path("accountNumber").asText(), "işlemin hesabı");
        assertEquals(type, record.path("type").asText(), "işlem tipi");
        assertEquals(state, record.path("status").asText(), "işlem durumu");
        assertTrue(record.path("amount").isNumber(), "işlem tutarı sayısal");
        assertTrue(record.path("balanceAfter").isNumber(), "işlem bakiyesi sayısal");
        assertEquals(amount, record.path("amount").asDouble(), 0.001, "işlem tutarı");
        assertEquals(balance, record.path("balanceAfter").asDouble(), 0.001, "işlem sonrası bakiye");
        assertTrue(record.path("description").isTextual(), "işlem açıklaması");
        LocalDateTime.parse(record.path("timestamp").asText());
    }

    void expectSingleTransaction(String number, String type, String state, double amount, double balance)
            throws Exception {
        JsonNode entries = history(number);
        assertEquals(1, entries.size(), "işlem geçmişi: " + entries);
        expectTransaction(entries.get(0), number, type, state, amount, balance);
    }

    JsonNode payload(ResultActions reply) throws Exception {
        return json.readTree(reply.andReturn().getResponse().getContentAsByteArray());
    }
}
