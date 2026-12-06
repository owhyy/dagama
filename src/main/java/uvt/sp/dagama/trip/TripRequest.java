package uvt.sp.dagama.trip;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;
import java.util.Locale;

/** Body of a create-trip request. */
public record TripRequest(
        @NotBlank @Size(max = 255) String title,
        @Size(max = 255) String destination,
        LocalDate startDate,
        LocalDate endDate,
        @Size(max = 2000) String description,
        @Pattern(regexp = "RON|EUR|USD", message = "Currency must be RON, EUR, or USD")
        String currency
) {
    public TripRequest {
        currency = currency == null || currency.isBlank()
                ? null
                : currency.trim().toUpperCase(Locale.ROOT);
    }

    @AssertTrue(message = "endDate must not be before startDate")
    public boolean isDateRangeValid() {
        return startDate == null || endDate == null || !endDate.isBefore(startDate);
    }
}
