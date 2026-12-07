package tr.edu.sakarya.bil002.integration;

import static org.hamcrest.Matchers.is;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import tr.edu.sakarya.bil002.model.Account;
import tr.edu.sakarya.bil002.model.Transaction;
import tr.edu.sakarya.bil002.model.TransactionStatus;
import tr.edu.sakarya.bil002.model.TransactionType;
import tr.edu.sakarya.bil002.repository.TransactionRepository;
import tr.edu.sakarya.bil002.service.AccountService;

@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:tdd-account-summary;DB_CLOSE_DELAY=-1",
    "debug=false"
})
@AutoConfigureMockMvc
class AccountSummaryIntegrationTest {

    private static final String SUMMARY = "/api/accounts/{accountNumber}/summary";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AccountService accountService;

    @Autowired
    private TransactionRepository transactionRepository;

    @Autowired
    private ObjectMapper mapper;

    @Test
    void accountWithoutHistoryHasZeroTotalsEvenWithOpeningBalance() throws Exception {
        String number = openAccount(1_000.0);

        expectSummary(number, 0.0, 0.0, 0);
    }

    @Test
    void totalsMultipleDepositsAndWithdrawalsForTheRequestedAccount() throws Exception {
        String number = openAccount(1_000.0);
        String other = openAccount(500.0);
        accountService.deposit(number, 100.10);
        accountService.deposit(number, 40.20);
        accountService.withdraw(number, 30.10);
        accountService.withdraw(number, 5.20);
        accountService.deposit(other, 250.0);
        accountService.withdraw(other, 50.0);

        expectSummary(number, 140.30, 35.30, 4);
    }

    @Test
    void countsOutgoingTransferIncomingTransferAndInterestWithoutAddingThemToAmounts() throws Exception {
        String number = openAccount(1_000.0);
        String other = openAccount(1_000.0);
        accountService.deposit(number, 300.0);
        accountService.withdraw(number, 100.0);
        accountService.transfer(number, other, 200.0);
        accountService.transfer(other, number, 200.0);
        accountService.calculateInterest(number);

        expectSummary(number, 300.0, 100.0, 5);
    }

    @Test
    void countsFailedEntriesWithoutAddingTheirAmounts() throws Exception {
        String number = openAccount(1_000.0);
        accountService.deposit(number, 200.15);
        double balance = accountService.withdraw(number, 30.0).getBalance();
        transactionRepository.saveAllAndFlush(List.of(
                new Transaction(number, TransactionType.DEPOSIT, 900.0, balance, "Reddedilen yatırma",
                        TransactionStatus.FAILED),
                new Transaction(number, TransactionType.WITHDRAWAL, 700.0, balance, "Reddedilen çekim",
                        TransactionStatus.FAILED)));

        expectSummary(number, 200.15, 30.0, 4);
    }

    @Test
    void missingAccountReturnsAccountNotFound() throws Exception {
        Set<String> existingNumbers = accountService.getAllAccounts().stream()
                .map(Account::getAccountNumber).collect(Collectors.toSet());
        long candidate = 1_000_000_000L;
        while (existingNumbers.contains(Long.toString(candidate))) {
            candidate++;
        }
        String number = Long.toString(candidate);

        mockMvc.perform(get(SUMMARY, number))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.message").value("Hesap bulunamadı: " + number))
                .andExpect(jsonPath("$.path").value("/api/accounts/" + number + "/summary"));
    }

    @Test
    void readingSummaryLeavesFrozenAccountAndItsHistoryUnchanged() throws Exception {
        String number = openAccount(1_000.0);
        accountService.deposit(number, 210.25);
        accountService.withdraw(number, 60.10);
        accountService.freezeAccount(number);
        JsonNode accountBefore = mapper.valueToTree(accountService.getAccount(number));
        JsonNode historyBefore = mapper.valueToTree(accountService.getTransactionHistory(number));

        expectSummary(number, 210.25, 60.10, 2);

        assertEquals(accountBefore, mapper.valueToTree(accountService.getAccount(number)), "kalıcı hesap");
        assertEquals(historyBefore, mapper.valueToTree(accountService.getTransactionHistory(number)),
                "kalıcı işlem geçmişi");
    }

    private String openAccount(double balance) {
        return accountService.createAccount("Özet test hesabı", AccountService.STANDARD, balance)
                .getAccountNumber();
    }

    private void expectSummary(String number, double deposited, double withdrawn, int transactionCount)
            throws Exception {
        mockMvc.perform(get(SUMMARY, number))
                .andExpect(status().isOk())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.accountNumber").value(number))
                .andExpect(jsonPath("$.totalDeposited").isNumber())
                .andExpect(jsonPath("$.totalDeposited").value(is(deposited), Double.class))
                .andExpect(jsonPath("$.totalWithdrawn").isNumber())
                .andExpect(jsonPath("$.totalWithdrawn").value(is(withdrawn), Double.class))
                .andExpect(jsonPath("$.transactionCount").isNumber())
                .andExpect(jsonPath("$.transactionCount").value(transactionCount));
    }
}
