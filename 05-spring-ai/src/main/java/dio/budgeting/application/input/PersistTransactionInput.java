package dio.budgeting.application.input;

import dio.budgeting.domain.Category;
import org.springframework.ai.tool.annotation.ToolParam;

public record PersistTransactionInput(
        @ToolParam(description = "Descrição do gasto") String description,
        @ToolParam(description = "Valor do gasto em centavos (ex.: R$ 80,50 deve ser enviado como 8050)") long amount,
        @ToolParam(description = "Categoria da transação; use OTHER para gastos ambíguos ou fora das demais categorias") Category category) {
}
