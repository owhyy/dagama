package uvt.sp.dagama.trip;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class ItineraryApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void buildsNestedItinerary() throws Exception {
        long tripId = createTrip();

        String dayLocation = mockMvc.perform(post("/api/trips/" + tripId + "/days")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"date": "2026-05-01", "title": "Arrival"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/days/")))
                .andExpect(jsonPath("$.dayNumber").value(1))
                .andExpect(jsonPath("$.title").value("Arrival"))
                .andReturn().getResponse().getHeader("Location");
        long dayId = idFrom(dayLocation);

        String stopLocation = mockMvc.perform(post("/api/days/" + dayId + "/stops")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Bran Castle",
                                  "description": "Hilltop fortress",
                                  "durationMinutes": 120
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/stops/")))
                .andExpect(jsonPath("$.sortOrder").value(1))
                .andExpect(jsonPath("$.durationMinutes").value(120))
                .andReturn().getResponse().getHeader("Location");
        long stopId = idFrom(stopLocation);

        String expenseLocation = mockMvc.perform(post("/api/stops/" + stopId + "/expenses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"description": "Tickets", "amount": 75.50, "category": "ACTIVITY"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/expenses/")))
                .andExpect(jsonPath("$.category").value("ACTIVITY"))
                .andReturn().getResponse().getHeader("Location");
        long expenseId = idFrom(expenseLocation);

        mockMvc.perform(get("/api/trips/" + tripId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.days", hasSize(1)))
                .andExpect(jsonPath("$.days[0].dayNumber").value(1))
                .andExpect(jsonPath("$.days[0].stops", hasSize(1)))
                .andExpect(jsonPath("$.days[0].stops[0].name").value("Bran Castle"))
                .andExpect(jsonPath("$.days[0].stops[0].expenses", hasSize(1)))
                .andExpect(jsonPath("$.days[0].stops[0].expenses[0].amount").value(75.5));

        mockMvc.perform(get("/api/days/" + dayId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.stops", hasSize(1)));

        mockMvc.perform(get("/api/stops/" + stopId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.description").value("Hilltop fortress"));

        mockMvc.perform(get("/api/expenses/" + expenseId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.description").value("Tickets"));
    }

    @Test
    void assignsNextDayNumberAndSortOrder() throws Exception {
        long tripId = createTrip();
        long firstDay = addDay(tripId, "2026-06-01", "First");
        long secondDay = addDay(tripId, "2026-06-02", "Second");

        mockMvc.perform(get("/api/days/" + secondDay))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.dayNumber").value(2));

        long firstStop = addStop(firstDay, "Museum", 60);
        long secondStop = addStop(firstDay, "Park", 30);

        mockMvc.perform(get("/api/stops/" + secondStop))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sortOrder").value(2));

        mockMvc.perform(get("/api/stops/" + firstStop))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sortOrder").value(1));
    }

    @Test
    void updatesAStop() throws Exception {
        long tripId = createTrip();
        long dayId = addDay(tripId, "2026-06-01", "Day");
        long stopId = addStop(dayId, "Museum", 60);

        mockMvc.perform(put("/api/stops/" + stopId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Art museum",
                                  "description": "Modern wing",
                                  "durationMinutes": 90
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Art museum"))
                .andExpect(jsonPath("$.description").value("Modern wing"))
                .andExpect(jsonPath("$.durationMinutes").value(90))
                .andExpect(jsonPath("$.sortOrder").value(1));

        mockMvc.perform(get("/api/stops/" + stopId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Art museum"));

        mockMvc.perform(put("/api/stops/" + stopId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "", "durationMinutes": 90}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Bad Request"));

        mockMvc.perform(get("/api/stops/" + stopId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Art museum"));

        mockMvc.perform(put("/api/stops/999999")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "Ghost", "durationMinutes": 10}
                                """))
                .andExpect(status().isNotFound());
    }

    @Test
    void updatesADay() throws Exception {
        long tripId = createTrip();
        long dayId = addDay(tripId, "2026-06-01", "Day");
        addDay(tripId, "2026-06-02", "Second");

        mockMvc.perform(put("/api/days/" + dayId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"date": "2026-06-03", "title": "Arrival"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.date").value("2026-06-03"))
                .andExpect(jsonPath("$.title").value("Arrival"))
                .andExpect(jsonPath("$.dayNumber").value(1));

        mockMvc.perform(get("/api/days/" + dayId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Arrival"));

        mockMvc.perform(put("/api/days/" + dayId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"dayNumber": 0, "title": "Bad"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.title").value("Bad Request"));

        mockMvc.perform(put("/api/days/999999")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "Ghost"}
                                """))
                .andExpect(status().isNotFound());
    }

    @Test
    void rejectsInvalidNestedBodies() throws Exception {
        long tripId = createTrip();
        long dayId = addDay(tripId, "2026-07-01", "Day");
        long stopId = addStop(dayId, "Stop", 30);

        mockMvc.perform(post("/api/days/" + dayId + "/stops")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"name": "", "durationMinutes": -5}
                                """))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/stops/" + stopId + "/expenses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"description": "Bad", "amount": -1, "category": "FOOD"}
                                """))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/stops/" + stopId + "/expenses")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"description": "Bad", "amount": 1, "category": "NOPE"}
                                """))
                .andExpect(status().isBadRequest());
    }

    @Test
    void deletesChildrenWithTheirParent() throws Exception {
        long tripId = createTrip();
        long dayId = addDay(tripId, "2026-08-01", "Day");
        long stopId = addStop(dayId, "Stop", 30);

        mockMvc.perform(delete("/api/stops/" + stopId))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/stops/" + stopId))
                .andExpect(status().isNotFound());

        mockMvc.perform(delete("/api/trips/" + tripId))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/days/" + dayId))
                .andExpect(status().isNotFound());
    }

    private long createTrip() throws Exception {
        String location = mockMvc.perform(post("/api/trips")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Test Trip",
                                  "destination": "Cluj",
                                  "startDate": "2026-05-01",
                                  "endDate": "2026-05-10"
                                }
                                """))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getHeader("Location");
        return idFrom(location);
    }

    private long addDay(long tripId, String date, String title) throws Exception {
        String location = mockMvc.perform(post("/api/trips/" + tripId + "/days")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"date\":\"" + date + "\",\"title\":\"" + title + "\"}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getHeader("Location");
        return idFrom(location);
    }

    private long addStop(long dayId, String name, int durationMinutes) throws Exception {
        String location = mockMvc.perform(post("/api/days/" + dayId + "/stops")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"" + name + "\",\"durationMinutes\":" + durationMinutes + "}"))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getHeader("Location");
        return idFrom(location);
    }

    private static long idFrom(String location) {
        return Long.parseLong(location.substring(location.lastIndexOf('/') + 1));
    }
}
