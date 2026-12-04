package uvt.sp.dagama.trip;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/** Body of a create-trip request. */
public record TripRequest(
        @NotBlank @Size(max = 255) String title,
        @Size(max = 255) String destination,
        LocalDate startDate,
        LocalDate endDate,
        @Size(max = 2000) String description,
        @Size(min = 3, max = 3) String currency
) {
    @AssertTrue(message = "endDate must not be before startDate")
    public boolean isDateRangeValid() {
        return startDate == null || endDate == null || !endDate.isBefore(startDate);
    }
}
