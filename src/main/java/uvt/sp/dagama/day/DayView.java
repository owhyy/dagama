package uvt.sp.dagama.day;

import uvt.sp.dagama.stop.StopView;

import java.time.LocalDate;
import java.util.List;

public record DayView(
        Long id,
        Long tripId,
        int dayNumber,
        LocalDate date,
        String title,
        List<StopView> stops
) {
    public static DayView from(Day day) {
        return new DayView(
                day.getId(),
                day.getTrip().getId(),
                day.getDayNumber(),
                day.getDate(),
                day.getTitle(),
                day.getStops().stream().map(StopView::from).toList());
    }
}
