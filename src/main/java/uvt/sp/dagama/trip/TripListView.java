package uvt.sp.dagama.trip;

import java.time.LocalDate;

public record TripListView(
        Long id,
        String title,
        String destination,
        LocalDate startDate,
        LocalDate endDate,
        String currency,
        int dayCount,
        boolean hasExpenses
) {
    public static TripListView from(Trip trip) {
        return new TripListView(
                trip.getId(),
                trip.getTitle(),
                trip.getDestination(),
                trip.getStartDate(),
                trip.getEndDate(),
                trip.getCurrency(),
                trip.getDays().size(),
                trip.getDays().stream()
                        .flatMap(day -> day.getStops().stream())
                        .anyMatch(stop -> !stop.getExpenses().isEmpty()));
    }
}
