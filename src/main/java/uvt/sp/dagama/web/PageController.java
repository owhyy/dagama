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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import uvt.sp.dagama.common.NotFoundException;
import uvt.sp.dagama.day.DayRequest;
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

/** Server-rendered pages for the itinerary UI. */
@Controller
public class PageController {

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
        if (title.isBlank()) {
            return flashError(redirect, "/trips/new", "A trip needs a title.");
        }
        if (startDate != null && endDate != null && endDate.isBefore(startDate)) {
            return flashError(redirect, "/trips/new", "The end date cannot be before the start date.");
        }
        String code = blankToNull(currency);
        if (code != null && code.length() != 3) {
            return flashError(redirect, "/trips/new", "Use a three-letter currency code, such as RON or EUR.");
        }
        TripView trip = service.createTrip(new TripRequest(
                title.trim(),
                blankToNull(destination),
                startDate,
                endDate,
                blankToNull(description),
                code == null ? null : code.toUpperCase(Locale.ROOT)));
        return "redirect:/trips/" + trip.id();
    }

    @GetMapping("/trips/new")
    public String newTrip() {
        return "new-trip";
    }

    @GetMapping("/trips/{id}")
    public String trip(@PathVariable long id, Model model) {
        TripView trip = service.getTrip(id);
        List<StopView> allStops = trip.days().stream()
                .flatMap(day -> day.stops().stream())
                .toList();
        model.addAttribute("trip", trip);
        model.addAttribute("stopCount", allStops.size());
        model.addAttribute("durationMinutes", allStops.stream().mapToInt(StopView::durationMinutes).sum());
        model.addAttribute("totalExpenses", allStops.stream()
                .flatMap(stop -> stop.expenses().stream())
                .map(ExpenseView::amount)
                .reduce(BigDecimal.ZERO, BigDecimal::add));
        return "trip";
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
            @RequestParam(required = false) String title) {
        service.addDay(id, new DayRequest(null, date, blankToNull(title)));
        return "redirect:/trips/" + id;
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
            @RequestParam(required = false) String notes,
            @RequestParam(defaultValue = "0") int durationMinutes,
            RedirectAttributes redirect) {
        DayView day = service.getDay(id);
        if (name.isBlank()) {
            return flashError(redirect, "/trips/" + day.tripId(), "A stop needs a name.");
        }
        if (durationMinutes < 0) {
            return flashError(redirect, "/trips/" + day.tripId(), "Duration cannot be negative.");
        }
        StopView stop = service.addStop(id, new StopRequest(
                name.trim(),
                blankToNull(description),
                blankToNull(notes),
                durationMinutes,
                null));
        return "redirect:/stops/" + stop.id();
    }

    @GetMapping("/stops/{id}")
    public String stop(@PathVariable long id, Model model) {
        StopView stop = service.getStop(id);
        TripView trip = service.getTrip(stop.tripId());
        DayView day = trip.days().stream()
                .filter(candidate -> candidate.id().equals(stop.dayId()))
                .findFirst()
                .orElseThrow(() -> new NotFoundException("Day", stop.dayId()));
        model.addAttribute("stop", stop);
        model.addAttribute("trip", trip);
        model.addAttribute("day", day);
        model.addAttribute("photos", photos.findByStopIdOrderByUploadedAtAsc(id));
        model.addAttribute("categories", ExpenseCategory.values());
        model.addAttribute("totalExpenses", stop.expenses().stream()
                .map(ExpenseView::amount)
                .reduce(BigDecimal.ZERO, BigDecimal::add));
        return "stop";
    }

    @PostMapping("/stops/{id}/delete")
    public String deleteStop(@PathVariable long id) {
        StopView stop = service.getStop(id);
        service.deleteStop(id);
        return "redirect:/trips/" + stop.tripId();
    }

    @PostMapping("/stops/{id}/expenses")
    public String addExpense(
            @PathVariable long id,
            @RequestParam(defaultValue = "") String description,
            @RequestParam(defaultValue = "0") BigDecimal amount,
            @RequestParam(defaultValue = "OTHER") ExpenseCategory category,
            RedirectAttributes redirect) {
        if (description.isBlank()) {
            return flashError(redirect, "/stops/" + id, "An expense needs a description.");
        }
        if (amount == null || amount.signum() < 0) {
            return flashError(redirect, "/stops/" + id, "The amount cannot be negative.");
        }
        service.addExpense(id, new ExpenseRequest(description.trim(), amount, category));
        return "redirect:/stops/" + id;
    }

    @PostMapping("/expenses/{id}/delete")
    public String deleteExpense(@PathVariable long id) {
        ExpenseView expense = service.getExpense(id);
        service.deleteExpense(id);
        return "redirect:/stops/" + expense.stopId();
    }

    @PostMapping("/stops/{id}/photos")
    @Transactional
    public String uploadPhoto(
            @PathVariable long id,
            @RequestParam(value = "file", required = false) MultipartFile file,
            RedirectAttributes redirect) throws IOException {
        if (file == null || file.isEmpty()) {
            return flashError(redirect, "/stops/" + id, "Choose an image to upload.");
        }
        String contentType = file.getContentType();
        if (contentType == null || !contentType.startsWith("image/")) {
            return flashError(redirect, "/stops/" + id, "Only image files can be uploaded.");
        }
        Stop stop = stops.findById(id).orElseThrow(() -> new NotFoundException("Stop", id));
        String filename = blankToNull(file.getOriginalFilename());
        Photo photo = new Photo(stop, filename == null ? "photo" : filename, contentType, file.getBytes());
        stop.getPhotos().add(photo);
        photos.save(photo);
        return "redirect:/stops/" + id;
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
        stop.getPhotos().remove(photo);
        photos.delete(photo);
        return "redirect:/stops/" + stopId;
    }

    private static String flashError(RedirectAttributes redirect, String path, String message) {
        redirect.addFlashAttribute("error", message);
        return "redirect:" + path;
    }

    private static String blankToNull(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }
}
