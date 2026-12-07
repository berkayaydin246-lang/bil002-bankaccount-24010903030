package tr.edu.sakarya.bil002.blackbox;

import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.TestPropertySource;

@TestPropertySource(properties = "spring.datasource.url=jdbc:h2:mem:blackbox-empty;DB_CLOSE_DELAY=-1")
class EmptyAccountListBlackBoxTest extends BankAccountBlackBoxSupport {

    @Test
    @DisplayName("EP-34")
    void hesapYokkenBosListeDoner() throws Exception {
        Reply response = read(ACCOUNTS);

        response.statusIs(200);
        response.isJson();
        assertTrue(response.json().isArray() && response.json().isEmpty(), response.rawBody());
    }
}
