package dio.budgeting.infrastructure.http.request;

import dio.budgeting.application.input.PersistTransactionInput;
import dio.budgeting.domain.Category;

import java.math.BigDecimal;

/**
 * HTTP request payload accepting {@code amount} in reais (BRL) and converting it to centavos.
 */
public record TransactionRequest(String description, Category category, BigDecimal amount) {
    public PersistTransactionInput toInput() {
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new IllegalArgumentException("Amount must be greater than zero");
        }
        if (amount.stripTrailingZeros().scale() > 2) {
            throw new IllegalArgumentException("Amount must have at most 2 decimal places");
        }
        long amountInCentavos = amount.movePointRight(2).longValueExact();
        return new PersistTransactionInput(description, amountInCentavos, category);
    }
}
