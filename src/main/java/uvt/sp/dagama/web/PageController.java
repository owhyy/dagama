package uvt.sp.dagama.web;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import uvt.sp.dagama.common.NotFoundException;
import uvt.sp.dagama.day.DayRequest;
import uvt.sp.dagama.day.DaySummary;
import uvt.sp.dagama.day.DayView;
import uvt.sp.dagama.expense.ExpenseCategory;
import uvt.sp.dagama.expense.ExpenseRequest;
import uvt.sp.dagama.expense.ExpenseView;
import uvt.sp.dagama.photo.Photo;
import uvt.sp.dagama.photo.PhotoRepository;
import uvt.sp.dagama.stop.Stop;
import uvt.sp.dagama.stop.StopRepository;
import uvt.sp.dagama.stop.StopRequest;
import uvt.sp.dagama.stop.StopView;
import uvt.sp.dagama.trip.TripRequest;
import uvt.sp.dagama.trip.TripService;
import uvt.sp.dagama.trip.TripView;

import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

/** Server-rendered pages for the itinerary UI. */
@Controller
public class PageController {

    private static final Set<String> INLINE_EDIT_FIELDS =
            Set.of("title", "destination", "dates", "description", "currency");

    private static final Set<String> CURRENCIES = Set.of("RON", "EUR", "USD");

    private final TripService service;
    private final StopRepository stops;
    private final PhotoRepository photos;

    public PageController(TripService service, StopRepository stops, PhotoRepository photos) {
        this.service = service;
        this.stops = stops;
        this.photos = photos;
    }

    @GetMapping("/")
    public String home() {
        return "redirect:/trips";
    }

    @GetMapping("/trips")
    public String listTrips(Model model) {
        model.addAttribute("trips", service.listTrips());
        return "trips";
    }

    @PostMapping("/trips")
    public String createTrip(
            @RequestParam(defaultValue = "") String title,
            @RequestParam(required = false) String destination,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(required = false) String description,
            @RequestParam(required = false) String currency,
            RedirectAttributes redirect) {
        String error = tripFormError(title, startDate, endDate, currency);
        if (error != null) {
            return flashError(redirect, "/trips/new", error);
        }
        TripView trip = service.createTrip(tripRequest(title, destination, startDate, endDate,
                description, currency));
        return "redirect:/trips/" + trip.id();
    }

    @GetMapping("/trips/new")
    public String newTrip() {
        return "new-trip";
    }

    @GetMapping("/trips/{id}/edit")
    public String editTrip(@PathVariable long id, Model model) {
        model.addAttribute("trip", service.getTrip(id));
        return "edit-trip";
    }

    @PostMapping("/trips/{id}/edit")
    public String updateTrip(
            @PathVariable long id,
            @RequestParam(defaultValue = "") String title,
            @RequestParam(required = false) String destination,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(required = false) String description,
            @RequestParam(required = false) String currency,
            @RequestParam(required = false) String edit,
            @RequestHeader(value = "HX-Request", required = false) String htmx,
            RedirectAttributes redirect,
            Model model) {
        String inline = inlineEdit(edit);
        String error = tripFormError(title, startDate, endDate, currency);
        if (error != null) {
            if (htmx != null && inline != null) {
                addInlineModel(model, service.getTrip(id), inline,
                        title, destination, startDate, endDate, description, currency);
                model.addAttribute("openEdit", inline);
                model.addAttribute("inlineError", error);
                return "fragments :: tripField";
            }
            return flashError(redirect,
                    inline == null ? "/trips/" + id + "/edit" : "/trips/" + id + "?edit=" + inline,
                    error);
        }
        TripView updated = service.updateTrip(id, tripRequest(title, destination, startDate, endDate, description, currency));
        if (htmx != null && inline != null) {
            addInlineModel(model, updated, inline, updated.title(), updated.destination(),
                    updated.startDate(), updated.endDate(), updated.description(), updated.currency());
            return "fragments :: tripField";
        }
        return "redirect:/trips/" + id;
    }

    @GetMapping("/trips/{id}")
    public String trip(@PathVariable long id,
                       @RequestParam(required = false) Long open,
                       @RequestParam(required = false) Long openDay,
                       @RequestParam(required = false) Long editStop,
                       @RequestParam(required = false) Long editDay,
                       @RequestParam(required = false) String edit,
                       Model model) {
        TripView trip = service.getTrip(id);
        List<StopView> allStops = trip.days().stream()
                .flatMap(day -> day.stops().stream())
                .toList();
        model.addAttribute("trip", trip);
        model.addAttribute("title", trip.title());
        model.addAttribute("destination", trip.destination());
        model.addAttribute("startDate", trip.startDate());
        model.addAttribute("endDate", trip.endDate());
        model.addAttribute("description", trip.description());
        model.addAttribute("currency", trip.currency());
        model.addAttribute("stopCount", allStops.size());
        model.addAttribute("durationMinutes", allStops.stream().mapToInt(StopView::durationMinutes).sum());
        model.addAttribute("totalExpenses", allStops.stream()
                .flatMap(stop -> stop.expenses().stream())
                .map(ExpenseView::amount)
                .reduce(BigDecimal.ZERO, BigDecimal::add));
        model.addAttribute("stopTotals", allStops.stream()
                .collect(Collectors.toMap(StopView::id, PageController::sumExpenses)));
        model.addAttribute("daySummaries", trip.days().stream()
                .collect(Collectors.toMap(DayView::id, DaySummary::from)));
        model.addAttribute("photosByStop", allStops.stream()
                .collect(Collectors.toMap(StopView::id,
                        stop -> photos.findByStopIdOrderByUploadedAtAsc(stop.id()))));
        model.addAttribute("categories", ExpenseCategory.values());
        model.addAttribute("openStop", open);
        model.addAttribute("openStopEdit", editStop);
        model.addAttribute("openDayEdit", editDay);
        model.addAttribute("openEdit", inlineEdit(edit));
        model.addAttribute("openDay", allStops.stream()
                .filter(stop -> stop.id().equals(open))
                .map(StopView::dayId)
                .findFirst()
                .orElse(openDay));
        return "trip";
    }

    private static BigDecimal sumExpenses(StopView stop) {
        return stop.expenses().stream()
                .map(ExpenseView::amount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    @PostMapping("/trips/{id}/delete")
    public String deleteTrip(@PathVariable long id) {
        service.deleteTrip(id);
        return "redirect:/trips";
    }

    @PostMapping("/trips/{id}/days")
    public String addDay(
            @PathVariable long id,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) String title,
            RedirectAttributes redirect) {
        String error = dayFormError(title);
        if (error != null) {
            return flashError(redirect, "/trips/" + id, error);
        }
        DayView day = service.addDay(id, new DayRequest(null, date, blankToNull(title)));
        return dayRedirect(id, day.id());
    }

    @PostMapping("/days/{id}/edit")
    public String updateDay(
            @PathVariable long id,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) String title,
            RedirectAttributes redirect) {
        DayView day = service.getDay(id);
        String error = dayFormError(title);
        if (error != null) {
            return flashError(redirect, dayEditPath(day.tripId(), id), error);
        }
        service.updateDay(id, new DayRequest(null, date, blankToNull(title)));
        return dayRedirect(day.tripId(), id);
    }

    @PostMapping("/days/{id}/delete")
    public String deleteDay(@PathVariable long id) {
        DayView day = service.getDay(id);
        service.deleteDay(id);
        return "redirect:/trips/" + day.tripId();
    }

    @PostMapping("/days/{id}/stops")
    public String addStop(
            @PathVariable long id,
            @RequestParam(defaultValue = "") String name,
            @RequestParam(required = false) String description,
            @RequestParam(defaultValue = "0") int durationMinutes,
            RedirectAttributes redirect) {
        DayView day = service.getDay(id);
        String error = stopFormError(name, durationMinutes);
        if (error != null) {
            return flashError(redirect, "/trips/" + day.tripId(), error);
        }
        StopView stop = service.addStop(id, new StopRequest(
                name.trim(),
                blankToNull(description),
                durationMinutes,
                null));
        return stopRedirect(stop.tripId(), stop.id());
    }

    @PostMapping("/stops/{id}/edit")
    public String updateStop(
            @PathVariable long id,
            @RequestParam(defaultValue = "") String name,
            @RequestParam(required = false) String description,
            @RequestParam(defaultValue = "0") int durationMinutes,
            RedirectAttributes redirect) {
        StopView stop = service.getStop(id);
        String error = stopFormError(name, durationMinutes);
        if (error != null) {
            return flashError(redirect, stopEditPath(stop.tripId(), id), error);
        }
        service.updateStop(id, new StopRequest(
                name.trim(),
                blankToNull(description),
                durationMinutes,
                null));
        return stopRedirect(stop.tripId(), id);
    }

    @PostMapping("/stops/{id}/delete")
    public String deleteStop(@PathVariable long id) {
        StopView stop = service.getStop(id);
        service.deleteStop(id);
        return "redirect:/trips/" + stop.tripId()
                + "?openDay=" + stop.dayId() + "#day-" + stop.dayId();
    }

    @PostMapping("/stops/{id}/expenses")
    public String addExpense(
            @PathVariable long id,
            @RequestParam(defaultValue = "") String description,
            @RequestParam(defaultValue = "0") BigDecimal amount,
            @RequestParam(defaultValue = "OTHER") ExpenseCategory category,
            RedirectAttributes redirect) {
        StopView stop = service.getStop(id);
        if (description.isBlank()) {
            return flashError(redirect, stopPath(stop.tripId(), id), "An expense needs a description.");
        }
        if (amount == null || amount.signum() < 0) {
            return flashError(redirect, stopPath(stop.tripId(), id), "The amount cannot be negative.");
        }
        service.addExpense(id, new ExpenseRequest(description.trim(), amount, category));
        return stopRedirect(stop.tripId(), id);
    }

    @PostMapping("/expenses/{id}/delete")
    public String deleteExpense(@PathVariable long id) {
        ExpenseView expense = service.getExpense(id);
        StopView stop = service.getStop(expense.stopId());
        service.deleteExpense(id);
        return stopRedirect(stop.tripId(), stop.id());
    }

    @PostMapping("/stops/{id}/photos")
    @Transactional
    public String uploadPhoto(
            @PathVariable long id,
            @RequestParam(value = "file", required = false) MultipartFile file,
            RedirectAttributes redirect) throws IOException {
        StopView stopView = service.getStop(id);
        String path = stopPath(stopView.tripId(), id);
        if (file == null || file.isEmpty()) {
            return flashError(redirect, path, "Choose an image to upload.");
        }
        String contentType = file.getContentType();
        if (contentType == null || !contentType.startsWith("image/")) {
            return flashError(redirect, path, "Only image files can be uploaded.");
        }
        Stop stop = stops.findById(id).orElseThrow(() -> new NotFoundException("Stop", id));
        String filename = blankToNull(file.getOriginalFilename());
        Photo photo = new Photo(stop, filename == null ? "photo" : filename, contentType, file.getBytes());
        stop.getPhotos().add(photo);
        photos.save(photo);
        return stopRedirect(stopView.tripId(), id);
    }

    @GetMapping("/photos/{id}")
    public ResponseEntity<byte[]> photo(@PathVariable long id) {
        Photo photo = photos.findById(id).orElseThrow(() -> new NotFoundException("Photo", id));
        MediaType mediaType;
        try {
            mediaType = MediaType.parseMediaType(photo.getContentType());
        } catch (RuntimeException exception) {
            mediaType = MediaType.APPLICATION_OCTET_STREAM;
        }
        return ResponseEntity.ok()
                .contentType(mediaType)
                .header(HttpHeaders.CONTENT_DISPOSITION,
                        ContentDisposition.inline().filename(photo.getFilename()).build().toString())
                .body(photo.getData());
    }

    @PostMapping("/photos/{id}/delete")
    @Transactional
    public String deletePhoto(@PathVariable long id) {
        Photo photo = photos.findById(id).orElseThrow(() -> new NotFoundException("Photo", id));
        Stop stop = photo.getStop();
        long stopId = stop.getId();
        long tripId = service.getStop(stopId).tripId();
        stop.getPhotos().remove(photo);
        photos.delete(photo);
        return stopRedirect(tripId, stopId);
    }

    private static String stopRedirect(long tripId, long stopId) {
        return "redirect:" + stopPath(tripId, stopId);
    }

    private static String dayRedirect(long tripId, long dayId) {
        return "redirect:" + dayPath(tripId, dayId);
    }

    private static String dayPath(long tripId, long dayId) {
        return "/trips/" + tripId + "?openDay=" + dayId + "#day-" + dayId;
    }

    private static String dayEditPath(long tripId, long dayId) {
        return "/trips/" + tripId + "?openDay=" + dayId + "&editDay=" + dayId + "#day-" + dayId;
    }

    private static String stopPath(long tripId, long stopId) {
        return "/trips/" + tripId + "?open=" + stopId + "#stop-" + stopId;
    }

    private static String stopEditPath(long tripId, long stopId) {
        return "/trips/" + tripId + "?open=" + stopId + "&editStop=" + stopId + "#stop-" + stopId;
    }

    private static String inlineEdit(String edit) {
        return edit != null && INLINE_EDIT_FIELDS.contains(edit) ? edit : null;
    }

    private static void addInlineModel(Model model, TripView trip, String field,
                                       String title, String destination, LocalDate startDate,
                                       LocalDate endDate, String description, String currency) {
        model.addAttribute("trip", trip);
        model.addAttribute("field", field);
        model.addAttribute("title", title);
        model.addAttribute("destination", destination);
        model.addAttribute("startDate", startDate);
        model.addAttribute("endDate", endDate);
        model.addAttribute("description", description);
        model.addAttribute("currency", currency);
    }

    private static String stopFormError(String name, int durationMinutes) {
        if (name.isBlank()) {
            return "A stop needs a name.";
        }
        if (durationMinutes < 0) {
            return "Duration cannot be negative.";
        }
        return null;
    }

    private static String dayFormError(String title) {
        if (title != null && title.length() > 255) {
            return "A day title can be at most 255 characters.";
        }
        return null;
    }

    private static String tripFormError(String title, LocalDate startDate, LocalDate endDate, String currency) {
        if (title.isBlank()) {
            return "A trip needs a title.";
        }
        if (startDate != null && endDate != null && endDate.isBefore(startDate)) {
            return "The end date cannot be before the start date.";
        }
        String code = blankToNull(currency);
        if (code != null && !CURRENCIES.contains(code.toUpperCase(Locale.ROOT))) {
            return "Currency must be RON, EUR, or USD.";
        }
        return null;
    }

    private static TripRequest tripRequest(String title, String destination, LocalDate startDate,
                                           LocalDate endDate, String description, String currency) {
        String code = blankToNull(currency);
        return new TripRequest(
                title.trim(),
                blankToNull(destination),
                startDate,
                endDate,
                blankToNull(description),
                code == null ? null : code.toUpperCase(Locale.ROOT));
    }

    private static String flashError(RedirectAttributes redirect, String path, String message) {
        redirect.addFlashAttribute("error", message);
        return "redirect:" + path;
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
