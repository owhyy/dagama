package uvt.sp.dagama.web;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import uvt.sp.dagama.day.DayRepository;
import uvt.sp.dagama.day.DayRequest;
import uvt.sp.dagama.day.DayView;
import uvt.sp.dagama.expense.ExpenseCategory;
import uvt.sp.dagama.expense.ExpenseRepository;
import uvt.sp.dagama.expense.ExpenseRequest;
import uvt.sp.dagama.photo.Photo;
import uvt.sp.dagama.photo.PhotoRepository;
import uvt.sp.dagama.stop.Stop;
import uvt.sp.dagama.stop.StopRepository;
import uvt.sp.dagama.stop.StopRequest;
import uvt.sp.dagama.stop.StopView;
import uvt.sp.dagama.trip.TripRepository;
import uvt.sp.dagama.trip.TripRequest;
import uvt.sp.dagama.trip.TripService;
import uvt.sp.dagama.trip.TripView;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.flash;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrlPattern;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class WebUiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private TripService service;

    @Autowired
    private TripRepository trips;

    @Autowired
    private DayRepository days;

    @Autowired
    private StopRepository stops;

    @Autowired
    private ExpenseRepository expenses;

    @Autowired
    private PhotoRepository photos;

    @Test
    void listsTripsOnTheHomePage() throws Exception {
        service.createTrip(new TripRequest(
                "Alps", "Chamonix",
                LocalDate.of(2026, 6, 1), LocalDate.of(2026, 6, 7),
                "Hiking week", "EUR"));

        mockMvc.perform(get("/trips"))
                .andExpect(status().isOk())
                .andExpect(view().name("trips"))
                .andExpect(content().string(containsString("Alps")))
                .andExpect(content().string(containsString("Chamonix")))
                .andExpect(content().string(containsString("New trip")));

        mockMvc.perform(get("/trips/new"))
                .andExpect(status().isOk())
                .andExpect(view().name("new-trip"))
                .andExpect(content().string(containsString("Create trip")));
    }

    @Test
    void hidesTheTripCurrencyUntilThereAreExpenses() throws Exception {
        TripView trip = service.createTrip(new TripRequest(
                "Alps", "Chamonix",
                LocalDate.of(2026, 6, 1), LocalDate.of(2026, 6, 7),
                "Hiking week", "EUR"));

        mockMvc.perform(get("/trips"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Chamonix")))
                .andExpect(content().string(not(containsString("EUR"))));

        DayView day = service.addDay(trip.id(), new DayRequest(null, LocalDate.of(2026, 6, 2), "Arrival"));
        StopView stop = service.addStop(day.id(), new StopRequest("Cable car", null, 30, null));
        service.addExpense(stop.id(), new ExpenseRequest(
                "Tickets", new BigDecimal("42.50"), ExpenseCategory.ACTIVITY));

        mockMvc.perform(get("/trips"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("EUR")));
    }

    @Test
    void buildsAnItineraryAndUploadsAPhoto() throws Exception {
        String tripRedirect = mockMvc.perform(post("/trips")
                        .param("title", "Alps")
                        .param("destination", "Chamonix")
                        .param("startDate", "2026-06-01")
                        .param("endDate", "2026-06-07")
                        .param("currency", "EUR"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrlPattern("/trips/*"))
                .andReturn().getResponse().getRedirectedUrl();
        long tripId = idFrom(tripRedirect);

        String dayRedirect = mockMvc.perform(post("/trips/" + tripId + "/days")
                        .param("date", "2026-06-02")
                        .param("title", "Aiguille du Midi"))
                .andExpect(status().is3xxRedirection())
                .andReturn().getResponse().getRedirectedUrl();

        DayView day = service.getTrip(tripId).days().getFirst();
        assertThat(dayRedirect).isEqualTo("/trips/" + tripId + "?openDay=" + day.id() + "#day-" + day.id());

        String stopRedirect = mockMvc.perform(post("/days/" + day.id() + "/stops")
                        .param("name", "Cable car")
                        .param("description", "Up to 3842 m")
                        .param("durationMinutes", "120"))
                .andExpect(status().is3xxRedirection())
                .andReturn().getResponse().getRedirectedUrl();
        long stopId = stops.findAll().getFirst().getId();
        String stopPath = "/trips/" + tripId + "?open=" + stopId + "#stop-" + stopId;
        assertThat(stopRedirect).isEqualTo(stopPath);

        mockMvc.perform(post("/stops/" + stopId + "/expenses")
                        .param("description", "Tickets")
                        .param("amount", "42.50")
                        .param("category", "ACTIVITY"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl(stopPath));

        MockMultipartFile file = new MockMultipartFile(
                "file", "peak.jpg", "image/jpeg", new byte[]{1, 2, 3});
        mockMvc.perform(multipart("/stops/" + stopId + "/photos").file(file))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl(stopPath));

        mockMvc.perform(get("/trips/" + tripId + "?open=" + stopId))
                .andExpect(status().isOk())
                .andExpect(view().name("trip"))
                .andExpect(content().string(containsString("id=\"day-")))
                .andExpect(content().string(containsString("open=\"open\"")))
                .andExpect(content().string(containsString("Cable car")))
                .andExpect(content().string(containsString("Tickets")))
                .andExpect(content().string(containsString("42.50")))
                .andExpect(content().string(containsString("1 stop")))
                .andExpect(content().string(containsString("42.50 EUR")))
                .andExpect(content().string(containsString("peak.jpg")))
                .andExpect(content().string(containsString(
                        "action=\"/stops/" + stopId + "/expenses#stop-" + stopId + "\"")));

        Photo photo = photos.findAll().getFirst();
        mockMvc.perform(get("/photos/" + photo.getId()))
                .andExpect(status().isOk())
                .andExpect(content().contentType("image/jpeg"))
                .andExpect(content().bytes(new byte[]{1, 2, 3}));

        mockMvc.perform(post("/photos/" + photo.getId() + "/delete"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl(stopPath));
        assertThat(photos.count()).isZero();

        mockMvc.perform(get("/trips/" + tripId))
                .andExpect(status().isOk())
                .andExpect(view().name("trip"))
                .andExpect(content().string(containsString("Aiguille du Midi")))
                .andExpect(content().string(containsString("Cable car")))
                .andExpect(content().string(containsString("120")));
    }

    @Test
    void editsAStopFromTheItinerary() throws Exception {
        TripView trip = service.createTrip(new TripRequest(
                "Alps", "Chamonix",
                LocalDate.of(2026, 6, 1), LocalDate.of(2026, 6, 7),
                "Hiking week", "EUR"));
        DayView day = service.addDay(trip.id(), new DayRequest(
                null, LocalDate.of(2026, 6, 2), "Arrival"));
        StopView stop = service.addStop(day.id(), new StopRequest(
                "Cable car", "Up to 3842 m", 120, null));

        mockMvc.perform(get("/trips/" + trip.id()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Edit stop")))
                .andExpect(content().string(containsString("<dialog id=\"edit-stop-" + stop.id() + "\"")))
                .andExpect(content().string(containsString(
                        "commandfor=\"edit-stop-" + stop.id() + "\"")))
                .andExpect(content().string(containsString("command=\"show-modal\"")))
                .andExpect(content().string(containsString("command=\"close\"")))
                .andExpect(content().string(containsString(
                        "action=\"/stops/" + stop.id() + "/edit#stop-" + stop.id() + "\"")))
                .andExpect(content().string(containsString("value=\"Cable car\"")))
                .andExpect(content().string(containsString("value=\"120\"")))
                .andExpect(content().string(containsString("Up to 3842 m")));

        mockMvc.perform(post("/stops/" + stop.id() + "/edit")
                        .param("name", "Cable car up")
                        .param("description", "Up to 3842 m")
                        .param("durationMinutes", "150"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl(
                        "/trips/" + trip.id() + "?open=" + stop.id() + "#stop-" + stop.id()));

        StopView updated = service.getStop(stop.id());
        assertThat(updated.name()).isEqualTo("Cable car up");
        assertThat(updated.description()).isEqualTo("Up to 3842 m");
        assertThat(updated.durationMinutes()).isEqualTo(150);
        assertThat(updated.sortOrder()).isEqualTo(stop.sortOrder());

        MockHttpSession session = new MockHttpSession();
        mockMvc.perform(post("/stops/" + stop.id() + "/edit")
                        .session(session)
                        .param("name", "  ")
                        .param("description", "Up to 3842 m")
                        .param("durationMinutes", "-5"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/trips/" + trip.id()
                        + "?open=" + stop.id() + "&editStop=" + stop.id()
                        + "#stop-" + stop.id()))
                .andExpect(flash().attribute("error", "A stop needs a name."));

        mockMvc.perform(get("/trips/" + trip.id()
                        + "?open=" + stop.id() + "&editStop=" + stop.id())
                        .session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("open=\"open\"")))
                .andExpect(content().string(containsString("A stop needs a name.")));

        assertThat(service.getStop(stop.id()).name()).isEqualTo("Cable car up");
    }

    @Test
    void editsADayFromTheItinerary() throws Exception {
        TripView trip = service.createTrip(new TripRequest(
                "Alps", "Chamonix",
                LocalDate.of(2026, 6, 1), LocalDate.of(2026, 6, 7),
                "Hiking week", "EUR"));
        DayView day = service.addDay(trip.id(), new DayRequest(
                null, LocalDate.of(2026, 6, 2), "Arrival"));

        mockMvc.perform(get("/trips/" + trip.id()))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Edit day")))
                .andExpect(content().string(containsString("<dialog id=\"edit-day-" + day.id() + "\"")))
                .andExpect(content().string(containsString(
                        "commandfor=\"edit-day-" + day.id() + "\"")))
                .andExpect(content().string(containsString("command=\"show-modal\"")))
                .andExpect(content().string(containsString("command=\"close\"")))
                .andExpect(content().string(containsString(
                        "action=\"/days/" + day.id() + "/edit#day-" + day.id() + "\"")))
                .andExpect(content().string(containsString("value=\"2026-06-02\"")))
                .andExpect(content().string(containsString("value=\"Arrival\"")));

        mockMvc.perform(post("/days/" + day.id() + "/edit")
                        .param("date", "2026-06-03")
                        .param("title", "Arrival and rest"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl(
                        "/trips/" + trip.id() + "?openDay=" + day.id() + "#day-" + day.id()));

        DayView updated = service.getDay(day.id());
        assertThat(updated.date()).isEqualTo(LocalDate.of(2026, 6, 3));
        assertThat(updated.title()).isEqualTo("Arrival and rest");
        assertThat(updated.dayNumber()).isEqualTo(day.dayNumber());

        MockHttpSession session = new MockHttpSession();
        mockMvc.perform(post("/days/" + day.id() + "/edit")
                        .session(session)
                        .param("date", "2026-06-04")
                        .param("title", "x".repeat(256)))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/trips/" + trip.id()
                        + "?openDay=" + day.id() + "&editDay=" + day.id()
                        + "#day-" + day.id()))
                .andExpect(flash().attribute("error", "A day title can be at most 255 characters."));

        mockMvc.perform(get("/trips/" + trip.id()
                        + "?openDay=" + day.id() + "&editDay=" + day.id())
                        .session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("open=\"open\"")))
                .andExpect(content().string(containsString("A day title can be at most 255 characters.")));

        assertThat(service.getDay(day.id()).title()).isEqualTo("Arrival and rest");
        assertThat(service.getDay(day.id()).date()).isEqualTo(LocalDate.of(2026, 6, 3));
    }

    @Test
    void editsATrip() throws Exception {
        TripView trip = service.createTrip(new TripRequest(
                "Alps", "Chamonix",
                LocalDate.of(2026, 6, 1), LocalDate.of(2026, 6, 7),
                "Hiking week", "EUR"));

        mockMvc.perform(get("/trips/" + trip.id() + "/edit"))
                .andExpect(status().isOk())
                .andExpect(view().name("edit-trip"))
                .andExpect(content().string(containsString("Alps")))
                .andExpect(content().string(containsString("Chamonix")))
                .andExpect(content().string(containsString("Save changes")));

        mockMvc.perform(post("/trips/" + trip.id() + "/edit")
                        .param("title", "Alps 2027")
                        .param("destination", "Zermatt")
                        .param("startDate", "2027-07-01")
                        .param("endDate", "2027-07-05")
                        .param("description", "A longer hike")
                        .param("currency", "USD"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/trips/" + trip.id()));

        TripView updated = service.getTrip(trip.id());
        assertThat(updated.title()).isEqualTo("Alps 2027");
        assertThat(updated.destination()).isEqualTo("Zermatt");
        assertThat(updated.startDate()).isEqualTo(LocalDate.of(2027, 7, 1));
        assertThat(updated.endDate()).isEqualTo(LocalDate.of(2027, 7, 5));
        assertThat(updated.description()).isEqualTo("A longer hike");
        assertThat(updated.currency()).isEqualTo("USD");

        mockMvc.perform(post("/trips/" + trip.id() + "/edit")
                        .param("title", "Bad dates")
                        .param("startDate", "2027-07-05")
                        .param("endDate", "2027-07-01"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/trips/" + trip.id() + "/edit"));

        assertThat(service.getTrip(trip.id()).title()).isEqualTo("Alps 2027");
    }

    @Test
    void offersInlineEditorsOnTheTripPage() throws Exception {
        TripView trip = service.createTrip(new TripRequest(
                "Alps", "Chamonix",
                LocalDate.of(2026, 6, 1), LocalDate.of(2026, 6, 7),
                "Hiking week", "EUR"));

        mockMvc.perform(get("/trips/" + trip.id()))
                .andExpect(status().isOk())
                .andExpect(view().name("trip"))
                .andExpect(content().string(containsString("class=\"inline-edit\"")))
                .andExpect(content().string(containsString("name=\"edit\" value=\"title\"")))
                .andExpect(content().string(containsString("name=\"edit\" value=\"dates\"")))
                .andExpect(content().string(containsString("name=\"title\" value=\"Alps\"")))
                .andExpect(content().string(containsString("name=\"destination\" value=\"Chamonix\"")))
                .andExpect(content().string(containsString("hx-target=\"closest details\"")))
                .andExpect(content().string(containsString(
                        "hx-on:click=\"event.preventDefault(); this.closest('details').open = false\"")));
    }

    @Test
    void updatesASingleInlineFieldAndKeepsTheRest() throws Exception {
        TripView trip = service.createTrip(new TripRequest(
                "Alps", "Chamonix",
                LocalDate.of(2026, 6, 1), LocalDate.of(2026, 6, 7),
                "Hiking week", "EUR"));

        mockMvc.perform(post("/trips/" + trip.id() + "/edit")
                        .param("title", "Alps 2027")
                        .param("destination", "Chamonix")
                        .param("startDate", "2026-06-01")
                        .param("endDate", "2026-06-07")
                        .param("description", "Hiking week")
                        .param("currency", "EUR")
                        .param("edit", "title"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/trips/" + trip.id()));

        TripView updated = service.getTrip(trip.id());
        assertThat(updated.title()).isEqualTo("Alps 2027");
        assertThat(updated.destination()).isEqualTo("Chamonix");
        assertThat(updated.startDate()).isEqualTo(LocalDate.of(2026, 6, 1));
        assertThat(updated.endDate()).isEqualTo(LocalDate.of(2026, 6, 7));
        assertThat(updated.description()).isEqualTo("Hiking week");
        assertThat(updated.currency()).isEqualTo("EUR");
    }

    @Test
    void savesAnInlineFieldWithoutLeavingThePage() throws Exception {
        TripView trip = service.createTrip(new TripRequest(
                "Alps", "Chamonix",
                LocalDate.of(2026, 6, 1), LocalDate.of(2026, 6, 7),
                "Hiking week", "EUR"));

        mockMvc.perform(post("/trips/" + trip.id() + "/edit")
                        .header("HX-Request", "true")
                        .param("title", "Alps 2027")
                        .param("destination", "Chamonix")
                        .param("startDate", "2026-06-01")
                        .param("endDate", "2026-06-07")
                        .param("description", "Hiking week")
                        .param("currency", "EUR")
                        .param("edit", "title"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("<details class=\"inline-edit\">")))
                .andExpect(content().string(containsString("<h1>Alps 2027</h1>")))
                .andExpect(content().string(not(containsString("open=\"open\""))));

        assertThat(service.getTrip(trip.id()).title()).isEqualTo("Alps 2027");
    }

    @Test
    void returnsTheOpenEditorOnInlineValidationFailure() throws Exception {
        TripView trip = service.createTrip(new TripRequest(
                "Alps", "Chamonix",
                LocalDate.of(2026, 6, 1), LocalDate.of(2026, 6, 7),
                "Hiking week", "EUR"));

        mockMvc.perform(post("/trips/" + trip.id() + "/edit")
                        .header("HX-Request", "true")
                        .param("title", "Alps")
                        .param("destination", "Chamonix")
                        .param("startDate", "2026-06-07")
                        .param("endDate", "2026-06-01")
                        .param("description", "Hiking week")
                        .param("currency", "EUR")
                        .param("edit", "dates"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("open=\"open\"")))
                .andExpect(content().string(containsString(
                        "The end date cannot be before the start date.")))
                .andExpect(content().string(containsString("name=\"startDate\"")))
                .andExpect(content().string(containsString("value=\"2026-06-07\"")));

        assertThat(service.getTrip(trip.id()).startDate()).isEqualTo(LocalDate.of(2026, 6, 1));
    }

    @Test
    void reopensTheInlineEditorWhenValidationFails() throws Exception {
        TripView trip = service.createTrip(new TripRequest(
                "Alps", "Chamonix",
                LocalDate.of(2026, 6, 1), LocalDate.of(2026, 6, 7),
                "Hiking week", "EUR"));

        mockMvc.perform(post("/trips/" + trip.id() + "/edit")
                        .param("title", "Alps")
                        .param("destination", "Chamonix")
                        .param("startDate", "2026-06-07")
                        .param("endDate", "2026-06-01")
                        .param("description", "Hiking week")
                        .param("currency", "EUR")
                        .param("edit", "dates"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/trips/" + trip.id() + "?edit=dates"))
                .andExpect(flash().attribute("error", "The end date cannot be before the start date."));

        mockMvc.perform(get("/trips/" + trip.id() + "?edit=dates"))
                .andExpect(status().isOk())
                .andExpect(view().name("trip"))
                .andExpect(content().string(containsString("open=\"open\"")));

        assertThat(service.getTrip(trip.id()).startDate()).isEqualTo(LocalDate.of(2026, 6, 1));
    }

    @Test
    void deletesATripWithItsChildren() throws Exception {
        TripView trip = service.createTrip(new TripRequest(
                "Weekend", "Sibiu", null, null, null, "RON"));
        DayView day = service.addDay(trip.id(), new DayRequest(null, null, "Old town"));
        StopView stop = service.addStop(day.id(), new StopRequest("Museum", null, 60, null));
        service.addExpense(stop.id(), new ExpenseRequest("Ticket", new BigDecimal("15.00"), ExpenseCategory.ACTIVITY));
        Stop entity = stops.findById(stop.id()).orElseThrow();
        Photo photo = new Photo(entity, "map.png", "image/png", new byte[]{1, 2});
        entity.getPhotos().add(photo);
        photos.save(photo);

        mockMvc.perform(post("/trips/" + trip.id() + "/delete"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/trips"));

        assertThat(trips.findById(trip.id())).isEmpty();
        assertThat(days.findById(day.id())).isEmpty();
        assertThat(stops.findById(stop.id())).isEmpty();
        assertThat(expenses.count()).isZero();
        assertThat(photos.count()).isZero();
    }

    private static long idFrom(String url) {
        return Long.parseLong(url.substring(url.lastIndexOf('/') + 1));
    }
}
