package uvt.sp.dagama.trip;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;
import uvt.sp.dagama.day.DayRequest;
import uvt.sp.dagama.day.DayView;
import uvt.sp.dagama.expense.ExpenseRequest;
import uvt.sp.dagama.expense.ExpenseView;
import uvt.sp.dagama.stop.StopRequest;
import uvt.sp.dagama.stop.StopView;

import java.net.URI;
import java.util.List;

/** JSON API for trips and their nested itinerary. */
@RestController
@RequestMapping("/api")
public class TripApiController {

    private final TripService service;

    public TripApiController(TripService service) {
        this.service = service;
    }

    @GetMapping("/trips")
    public List<TripListView> listTrips() {
        return service.listTrips();
    }

    @PostMapping("/trips")
    public ResponseEntity<TripView> createTrip(@Valid @RequestBody TripRequest request) {
        TripView trip = service.createTrip(request);
        return ResponseEntity.created(location("/api/trips/{id}", trip.id())).body(trip);
    }

    @GetMapping("/trips/{id}")
    public TripView getTrip(@PathVariable long id) {
        return service.getTrip(id);
    }

    @PutMapping("/trips/{id}")
    public TripView updateTrip(@PathVariable long id, @Valid @RequestBody TripRequest request) {
        return service.updateTrip(id, request);
    }

    @DeleteMapping("/trips/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteTrip(@PathVariable long id) {
        service.deleteTrip(id);
    }

    @PostMapping("/trips/{id}/days")
    public ResponseEntity<DayView> addDay(@PathVariable long id, @Valid @RequestBody DayRequest request) {
        DayView day = service.addDay(id, request);
        return ResponseEntity.created(location("/api/days/{id}", day.id())).body(day);
    }

    @GetMapping("/days/{id}")
    public DayView getDay(@PathVariable long id) {
        return service.getDay(id);
    }

    @PutMapping("/days/{id}")
    public DayView updateDay(@PathVariable long id, @Valid @RequestBody DayRequest request) {
        return service.updateDay(id, request);
    }

    @DeleteMapping("/days/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteDay(@PathVariable long id) {
        service.deleteDay(id);
    }

    @PostMapping("/days/{id}/stops")
    public ResponseEntity<StopView> addStop(@PathVariable long id, @Valid @RequestBody StopRequest request) {
        StopView stop = service.addStop(id, request);
        return ResponseEntity.created(location("/api/stops/{id}", stop.id())).body(stop);
    }

    @GetMapping("/stops/{id}")
    public StopView getStop(@PathVariable long id) {
        return service.getStop(id);
    }

    @PutMapping("/stops/{id}")
    public StopView updateStop(@PathVariable long id, @Valid @RequestBody StopRequest request) {
        return service.updateStop(id, request);
    }

    @DeleteMapping("/stops/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteStop(@PathVariable long id) {
        service.deleteStop(id);
    }

    @PostMapping("/stops/{id}/expenses")
    public ResponseEntity<ExpenseView> addExpense(@PathVariable long id, @Valid @RequestBody ExpenseRequest request) {
        ExpenseView expense = service.addExpense(id, request);
        return ResponseEntity.created(location("/api/expenses/{id}", expense.id())).body(expense);
    }

    @GetMapping("/expenses/{id}")
    public ExpenseView getExpense(@PathVariable long id) {
        return service.getExpense(id);
    }

    @DeleteMapping("/expenses/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteExpense(@PathVariable long id) {
        service.deleteExpense(id);
    }

    private static URI location(String path, long id) {
        return ServletUriComponentsBuilder.fromCurrentContextPath()
                .path(path)
                .buildAndExpand(id)
                .toUri();
    }
}
