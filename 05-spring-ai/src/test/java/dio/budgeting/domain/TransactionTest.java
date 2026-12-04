package dio.budgeting.domain;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TransactionTest {

    @Test
    void should_createTransactionWithTrimmedDescription_when_validInputIsProvided() {
        var transaction = new Transaction("  Mercado  ", 8050L, Category.GROCERIES);

        assertThat(transaction.getId()).isNotNull();
        assertThat(transaction.getDescription()).isEqualTo("Mercado");
        assertThat(transaction.getAmount()).isEqualTo(8050L);
        assertThat(transaction.getCategory()).isEqualTo(Category.GROCERIES);
    }

    @Test
    void should_rejectInvalidFields_when_creatingTransaction() {
        assertThatThrownBy(() -> new Transaction("   ", 100L, Category.AUTO))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Transaction("Gasolina", 0L, Category.AUTO))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Transaction("Gasolina", -500L, Category.AUTO))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Transaction("Gasolina", 500L, null))
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new Transaction(null, "Gasolina", 500L, Category.AUTO))
                .isInstanceOf(IllegalArgumentException.class);
    }
}
