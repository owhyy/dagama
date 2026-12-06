package uvt.sp.dagama.stop;

import uvt.sp.dagama.expense.ExpenseView;

import java.util.List;

public record StopView(
        Long id,
        Long dayId,
        Long tripId,
        String name,
        String description,
        int durationMinutes,
        int sortOrder,
        List<ExpenseView> expenses
) {
    public static StopView from(Stop stop) {
        return new StopView(
                stop.getId(),
                stop.getDay().getId(),
                stop.getDay().getTrip().getId(),
                stop.getName(),
                stop.getDescription(),
                stop.getDurationMinutes(),
                stop.getSortOrder(),
                stop.getExpenses().stream().map(ExpenseView::from).toList());
    }
}
