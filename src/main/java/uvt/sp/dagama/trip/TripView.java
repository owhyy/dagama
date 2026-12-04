package uvt.sp.dagama.trip;

import uvt.sp.dagama.day.DayView;

import java.time.LocalDate;
import java.util.List;

public record TripView(
        Long id,
        String title,
        String destination,
        LocalDate startDate,
        LocalDate endDate,
        String description,
        String currency,
        List<DayView> days
) {
    public static TripView from(Trip trip) {
        return new TripView(
                trip.getId(),
                trip.getTitle(),
                trip.getDestination(),
                trip.getStartDate(),
                trip.getEndDate(),
                trip.getDescription(),
                trip.getCurrency(),
                trip.getDays().stream().map(DayView::from).toList());
    }
}
