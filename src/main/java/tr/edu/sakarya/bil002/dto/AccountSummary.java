package tr.edu.sakarya.bil002.dto;

import java.math.BigDecimal;

public record AccountSummary(
        String accountNumber,
        BigDecimal totalDeposited,
        BigDecimal totalWithdrawn,
        int transactionCount) {
}
