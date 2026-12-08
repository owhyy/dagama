package uvt.sp.dagama.trip;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import uvt.sp.dagama.common.NotFoundException;
import uvt.sp.dagama.day.Day;
import uvt.sp.dagama.day.DayRepository;
import uvt.sp.dagama.day.DayRequest;
import uvt.sp.dagama.day.DayView;
import uvt.sp.dagama.expense.Expense;
import uvt.sp.dagama.expense.ExpenseRepository;
import uvt.sp.dagama.expense.ExpenseRequest;
import uvt.sp.dagama.expense.ExpenseView;
import uvt.sp.dagama.stop.Stop;
import uvt.sp.dagama.stop.StopRepository;
import uvt.sp.dagama.stop.StopRequest;
import uvt.sp.dagama.stop.StopView;

import java.util.List;

@Service
@Transactional
public class TripService {

    private final TripRepository trips;
    private final DayRepository days;
    private final StopRepository stops;
    private final ExpenseRepository expenses;

    public TripService(TripRepository trips, DayRepository days,
                       StopRepository stops, ExpenseRepository expenses) {
        this.trips = trips;
        this.days = days;
        this.stops = stops;
        this.expenses = expenses;
    }

    @Transactional(readOnly = true)
    public List<TripListView> listTrips() {
        return trips.findAllByOrderByStartDateAscIdAsc().stream().map(TripListView::from).toList();
    }

    @Transactional(readOnly = true)
    public TripView getTrip(long id) {
        return TripView.from(requireTrip(id));
    }

    public TripView createTrip(TripRequest request) {
        Trip trip = new Trip(request.title(), request.destination(), request.startDate(),
                request.endDate(), request.description(), request.currency());
        return TripView.from(trips.save(trip));
    }

    public TripView updateTrip(long id, TripRequest request) {
        Trip trip = requireTrip(id);
        trip.update(request.title(), request.destination(), request.startDate(),
                request.endDate(), request.description(), request.currency());
        return TripView.from(trips.save(trip));
    }

    public void deleteTrip(long id) {
        trips.delete(requireTrip(id));
    }

    public DayView addDay(long tripId, DayRequest request) {
        Trip trip = requireTrip(tripId);
        int dayNumber = request.dayNumber() != null
                ? request.dayNumber()
                : days.findTopByTripIdOrderByDayNumberDesc(tripId)
                        .map(day -> day.getDayNumber() + 1)
                        .orElse(1);
        Day day = new Day(trip, dayNumber, request.date(), request.title());
        trip.getDays().add(day);
        return DayView.from(days.save(day));
    }

    @Transactional(readOnly = true)
    public DayView getDay(long id) {
        return DayView.from(requireDay(id));
    }

    public DayView updateDay(long id, DayRequest request) {
        Day day = requireDay(id);
        day.update(request.dayNumber() != null ? request.dayNumber() : day.getDayNumber(),
                request.date(), request.title());
        return DayView.from(days.save(day));
    }

    public void deleteDay(long id) {
        Day day = requireDay(id);
        day.getTrip().getDays().remove(day);
        days.delete(day);
    }

    public StopView addStop(long dayId, StopRequest request) {
        Day day = requireDay(dayId);
        int sortOrder = request.sortOrder() != null
                ? request.sortOrder()
                : stops.findTopByDayIdOrderBySortOrderDesc(dayId)
                        .map(stop -> stop.getSortOrder() + 1)
                        .orElse(1);
        Stop stop = new Stop(day, request.name(), request.description(),
                request.durationMinutes(), sortOrder);
        day.getStops().add(stop);
        return StopView.from(stops.save(stop));
    }

    @Transactional(readOnly = true)
    public StopView getStop(long id) {
        return StopView.from(requireStop(id));
    }

    public StopView updateStop(long id, StopRequest request) {
        Stop stop = requireStop(id);
        stop.update(request.name(), request.description(), request.durationMinutes(),
                request.sortOrder() != null ? request.sortOrder() : stop.getSortOrder());
        return StopView.from(stops.save(stop));
    }

    public void deleteStop(long id) {
        Stop stop = requireStop(id);
        stop.getDay().getStops().remove(stop);
        stops.delete(stop);
    }

    public ExpenseView addExpense(long stopId, ExpenseRequest request) {
        Stop stop = requireStop(stopId);
        Expense expense = new Expense(stop, request.description(), request.amount(), request.category());
        stop.getExpenses().add(expense);
        return ExpenseView.from(expenses.save(expense));
    }

    @Transactional(readOnly = true)
    public ExpenseView getExpense(long id) {
        return ExpenseView.from(requireExpense(id));
    }

    public void deleteExpense(long id) {
        Expense expense = requireExpense(id);
        expense.getStop().getExpenses().remove(expense);
        expenses.delete(expense);
    }

    private Trip requireTrip(long id) {
        return trips.findById(id).orElseThrow(() -> new NotFoundException("Trip", id));
    }

    private Day requireDay(long id) {
        return days.findById(id).orElseThrow(() -> new NotFoundException("Day", id));
    }

    private Stop requireStop(long id) {
        return stops.findById(id).orElseThrow(() -> new NotFoundException("Stop", id));
    }

    private Expense requireExpense(long id) {
        return expenses.findById(id).orElseThrow(() -> new NotFoundException("Expense", id));
    }
}
