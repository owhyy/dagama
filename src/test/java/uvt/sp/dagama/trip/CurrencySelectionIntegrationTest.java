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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class CurrencySelectionIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void acceptsSupportedCurrencies() throws Exception {
        for (String code : new String[]{"RON", "EUR", "USD"}) {
            mockMvc.perform(post("/api/trips")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content("{\"title\":\"Trip " + code + "\",\"currency\":\"" + code + "\"}"))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.currency").value(code));
        }
    }

    @Test
    void normalizesLowercaseCurrency() throws Exception {
        mockMvc.perform(post("/api/trips")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "Lowercase", "currency": "eur"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.currency").value("EUR"));
    }

    @Test
    void rejectsUnsupportedCurrency() throws Exception {
        mockMvc.perform(post("/api/trips")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"title": "Unsupported", "currency": "GBP"}
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors[0].field").value("currency"))
                .andExpect(jsonPath("$.errors[0].message").value("Currency must be RON, EUR, or USD"));
    }

    @Test
    void newTripFormOffersCurrencySwitcher() throws Exception {
        mockMvc.perform(get("/trips/new"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("<select name=\"currency\">")))
                .andExpect(content().string(containsString("<option value=\"RON\" selected>RON</option>")))
                .andExpect(content().string(containsString("<option value=\"EUR\">EUR</option>")))
                .andExpect(content().string(containsString("<option value=\"USD\">USD</option>")));
    }
}
