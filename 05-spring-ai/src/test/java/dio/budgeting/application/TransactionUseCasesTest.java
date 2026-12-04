package dio.budgeting.application;

import dio.budgeting.application.input.PersistTransactionInput;
import dio.budgeting.domain.Category;
import dio.budgeting.domain.Transaction;
import dio.budgeting.domain.TransactionRepository;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class TransactionUseCasesTest {

    @Test
    void should_storeCentavosAndReturnReais_when_persistingTransaction() {
        var repository = new InMemoryTransactionRepository();
        var useCase = new PersistTransactionUseCase(repository);

        var output = useCase.execute(new PersistTransactionInput("Mercado", 8050L, Category.GROCERIES));

        assertThat(repository.saved).hasSize(1);
        assertThat(repository.saved.getFirst().getAmount()).isEqualTo(8050L);
        assertThat(output.amount()).isEqualByComparingTo(new BigDecimal("80.50"));
        assertThat(output.amount().scale()).isEqualTo(2);
    }

    @Test
    void should_convertCentavosToReais_when_listingTransactionsByCategory() {
        var repository = new InMemoryTransactionRepository();
        repository.save(new Transaction("Compra inteira", 8000L, Category.GROCERIES));
        repository.save(new Transaction("Bala", 5L, Category.GROCERIES));
        repository.save(new Transaction("Remédio", 4000L, Category.PHARMA));

        var useCase = new ListTransactionsByCategoryUseCase(repository);

        var outputs = useCase.execute(Category.GROCERIES);

        assertThat(outputs).hasSize(2);
        assertThat(outputs.get(0).amount()).isEqualByComparingTo(new BigDecimal("80.00"));
        assertThat(outputs.get(1).amount()).isEqualByComparingTo(new BigDecimal("0.05"));
    }

    @Test
    void should_supportExtendedCategories_when_persistingAndListing() {
        var repository = new InMemoryTransactionRepository();
        var persistUseCase = new PersistTransactionUseCase(repository);
        var listUseCase = new ListTransactionsByCategoryUseCase(repository);

        persistUseCase.execute(new PersistTransactionInput("Almoço", 4590L, Category.RESTAURANT));
        persistUseCase.execute(new PersistTransactionInput("Conta de luz", 18000L, Category.UTILITIES));
        persistUseCase.execute(new PersistTransactionInput("Loja de roupas", 12000L, Category.SHOPPING));
        persistUseCase.execute(new PersistTransactionInput("Gasto diverso", 2500L, Category.OTHER));

        assertThat(listUseCase.execute(Category.RESTAURANT))
                .singleElement()
                .satisfies(item -> assertThat(item.amount()).isEqualByComparingTo(new BigDecimal("45.90")));
        assertThat(listUseCase.execute(Category.UTILITIES)).hasSize(1);
        assertThat(listUseCase.execute(Category.SHOPPING)).hasSize(1);
        assertThat(listUseCase.execute(Category.OTHER)).hasSize(1);
    }

    private static class InMemoryTransactionRepository implements TransactionRepository {
        private final List<Transaction> saved = new ArrayList<>();

        @Override
        public Transaction save(Transaction transaction) {
            saved.add(transaction);
            return transaction;
        }

        @Override
        public List<Transaction> findAllByCategory(Category category) {
            return saved.stream()
                    .filter(t -> t.getCategory() == category)
                    .toList();
        }
    }
}
