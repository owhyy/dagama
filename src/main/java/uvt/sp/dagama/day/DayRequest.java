package uvt.sp.dagama.day;

import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record DayRequest(
        @Positive Integer dayNumber,
        LocalDate date,
        @Size(max = 255) String title
) {
}
