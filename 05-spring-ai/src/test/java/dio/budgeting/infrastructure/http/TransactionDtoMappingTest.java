package dio.budgeting.infrastructure.http;

import dio.budgeting.application.output.TransactionOutput;
import dio.budgeting.domain.Category;
import dio.budgeting.infrastructure.http.request.TransactionRequest;
import dio.budgeting.infrastructure.http.response.TransactionResponse;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class TransactionDtoMappingTest {

    @Test
    void should_convertReaisToCentavos_when_mappingRequestToInput() {
        var inputWithCents = new TransactionRequest("Farmácia", Category.PHARMA, new BigDecimal("80.50")).toInput();
        var inputWholeReais = new TransactionRequest("Gasolina", Category.AUTO, new BigDecimal("120")).toInput();
        var inputTrailingZero = new TransactionRequest("Padaria", Category.GROCERIES, new BigDecimal("12.500")).toInput();

        assertThat(inputWithCents.amount()).isEqualTo(8050L);
        assertThat(inputWholeReais.amount()).isEqualTo(12000L);
        assertThat(inputTrailingZero.amount()).isEqualTo(1250L);
    }

    @Test
    void should_rejectInvalidAmounts_when_mappingRequestToInput() {
        assertThatThrownBy(() -> new TransactionRequest("Farmácia", Category.PHARMA, null).toInput())
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new TransactionRequest("Farmácia", Category.PHARMA, BigDecimal.ZERO).toInput())
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new TransactionRequest("Farmácia", Category.PHARMA, new BigDecimal("-10.00")).toInput())
                .isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> new TransactionRequest("Farmácia", Category.PHARMA, new BigDecimal("10.123")).toInput())
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void should_preserveBigDecimalAmount_when_mappingOutputToResponse() {
        var output = new TransactionOutput("id-1", "Farmácia", "PHARMA", new BigDecimal("80.50"));

        var response = TransactionResponse.from(output);

        assertThat(response.amount()).isEqualByComparingTo(new BigDecimal("80.50"));
    }

    @Test
    void should_mapNewCategories_when_convertingRequestAndResponse() {
        var input = new TransactionRequest("Jantar", Category.RESTAURANT, new BigDecimal("64.90")).toInput();
        var output = new TransactionOutput("id-2", input.description(), input.category().name(), new BigDecimal("64.90"));

        var response = TransactionResponse.from(output);

        assertThat(input.category()).isEqualTo(Category.RESTAURANT);
        assertThat(input.amount()).isEqualTo(6490L);
        assertThat(response.category()).isEqualTo("RESTAURANT");
        assertThat(response.amount()).isEqualByComparingTo(new BigDecimal("64.90"));
    }
}
