package dio.budgeting.application.output;

import dio.budgeting.domain.Transaction;

import java.math.BigDecimal;

/**
 * Output DTO exposing {@code amount} in reais (BRL) converted from the domain's centavos representation.
 */
public record TransactionOutput(String id, String description, String category, BigDecimal amount) {
    public static TransactionOutput from(Transaction transaction) {
        return new TransactionOutput(
                transaction.getId().uuid().toString(),
                transaction.getDescription(),
                transaction.getCategory().name(),
                BigDecimal.valueOf(transaction.getAmount(), 2));
    }
}
