package uvt.sp.dagama.expense;

import java.math.BigDecimal;
import java.time.Instant;

public record ExpenseView(
        Long id,
        Long stopId,
        String description,
        BigDecimal amount,
        ExpenseCategory category,
        Instant createdAt
) {
    public static ExpenseView from(Expense expense) {
        return new ExpenseView(
                expense.getId(),
                expense.getStop().getId(),
                expense.getDescription(),
                expense.getAmount(),
                expense.getCategory(),
                expense.getCreatedAt());
    }
}
