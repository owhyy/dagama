package uvt.sp.dagama.day;

import uvt.sp.dagama.expense.ExpenseView;
import uvt.sp.dagama.stop.StopView;

import java.math.BigDecimal;

/** Totals for one day of the itinerary. */
public record DaySummary(int stopCount, int durationMinutes, BigDecimal expenses) {

    public static DaySummary from(DayView day) {
        return new DaySummary(
                day.stops().size(),
                day.stops().stream().mapToInt(StopView::durationMinutes).sum(),
                day.stops().stream()
                        .flatMap(stop -> stop.expenses().stream())
                        .map(ExpenseView::amount)
                        .reduce(BigDecimal.ZERO, BigDecimal::add));
    }
}
