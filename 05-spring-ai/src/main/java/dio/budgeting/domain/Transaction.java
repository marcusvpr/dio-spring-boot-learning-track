package dio.budgeting.domain;

import lombok.Getter;

@Getter
public class Transaction {
    private final TransactionId id;
    private final String description;
    private final long amount;
    private final Category category;

    /**
     * Creates or reconstitutes a transaction with {@code amount} stored in centavos.
     */
    public Transaction(TransactionId id, String description, long amount, Category category) {
        if (id == null) {
            throw new IllegalArgumentException("Transaction id must not be null");
        }
        if (description == null || description.isBlank()) {
            throw new IllegalArgumentException("Description must not be blank");
        }
        if (amount <= 0) {
            throw new IllegalArgumentException("Amount must be greater than zero");
        }
        if (category == null) {
            throw new IllegalArgumentException("Category must not be null");
        }
        this.id = id;
        this.description = description.trim();
        this.amount = amount;
        this.category = category;
    }

    public Transaction(String description, long amount, Category category) {
        this(new TransactionId(), description, amount, category);
    }
}
