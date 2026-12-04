package uvt.sp.dagama.day;

import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/** Body of an add-day request; the day number is assigned when omitted. */
public record DayRequest(
        @Positive Integer dayNumber,
        LocalDate date,
        @Size(max = 255) String title
) {
}
