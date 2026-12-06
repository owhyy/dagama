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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class TripApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void createsListsAndFetchesTrips() throws Exception {
        String location = mockMvc.perform(post("/api/trips")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "Romania Loop",
                                  "destination": "Transylvania",
                                  "startDate": "2026-05-01",
                                  "endDate": "2026-05-07",
                                  "description": "A week of castles",
                                  "currency": "RON"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", containsString("/api/trips/")))
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.title").value("Romania Loop"))
                .andExpect(jsonPath("$.destination").value("Transylvania"))
                .andExpect(jsonPath("$.currency").value("RON"))
                .andExpect(jsonPath("$.days", hasSize(0)))
                .andReturn().getResponse().getHeader("Location");

        mockMvc.perform(get("/api/trips"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].title").value("Romania Loop"))
                .andExpect(jsonPath("$[0].dayCount").value(0));

        mockMvc.perform(get(location))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.description").value("A week of castles"));
    }

    @Test
    void defaultsCurrencyWhenBlank() throws Exception {
        mockMvc.perform(post("/api/trips")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "Weekend", "currency": "   "}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.currency").value("RON"));
    }

    @Test
    void rejectsInvalidTripBody() throws Exception {
        mockMvc.perform(post("/api/trips")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": " ",
                                  "startDate": "2026-05-07",
                                  "endDate": "2026-05-01"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Bad Request"))
                .andExpect(jsonPath("$.errors", hasSize(2)));
    }

    @Test
    void returnsNotFoundProblem() throws Exception {
        mockMvc.perform(get("/api/trips/999999"))
                .andExpect(status().isNotFound())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.title").value("Not Found"))
                .andExpect(jsonPath("$.detail").value("Trip 999999 not found"));
    }

    @Test
    void updatesTrip() throws Exception {
        String location = mockMvc.perform(post("/api/trips")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "Old title", "destination": "Cluj", "currency": "RON"}
                                """))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getHeader("Location");

        mockMvc.perform(put(location)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": "New title",
                                  "destination": "Brasov",
                                  "startDate": "2026-05-02",
                                  "endDate": "2026-05-09",
                                  "description": "Updated plans",
                                  "currency": "EUR"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("New title"))
                .andExpect(jsonPath("$.destination").value("Brasov"))
                .andExpect(jsonPath("$.startDate").value("2026-05-02"))
                .andExpect(jsonPath("$.endDate").value("2026-05-09"))
                .andExpect(jsonPath("$.description").value("Updated plans"))
                .andExpect(jsonPath("$.currency").value("EUR"));

        mockMvc.perform(get(location))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("New title"));

        mockMvc.perform(put("/api/trips/999999")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "Missing"}
                                """))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Trip 999999 not found"));
    }

    @Test
    void rejectsInvalidUpdateBody() throws Exception {
        String location = mockMvc.perform(post("/api/trips")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "Valid trip"}
                                """))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getHeader("Location");

        mockMvc.perform(put(location)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "title": " ",
                                  "startDate": "2026-05-07",
                                  "endDate": "2026-05-01"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON))
                .andExpect(jsonPath("$.errors", hasSize(2)));
    }

    @Test
    void deletesTrip() throws Exception {
        String location = mockMvc.perform(post("/api/trips")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "Short Trip"}
                                """))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getHeader("Location");

        mockMvc.perform(delete(location))
                .andExpect(status().isNoContent());

        mockMvc.perform(get(location))
                .andExpect(status().isNotFound());
    }
}
