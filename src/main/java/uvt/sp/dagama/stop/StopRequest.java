package uvt.sp.dagama.stop;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

/** Body of an add-stop request; the sort order is assigned when omitted. */
public record StopRequest(
        @NotBlank @Size(max = 255) String name,
        @Size(max = 2000) String description,
        @Size(max = 4000) String notes,
        @PositiveOrZero int durationMinutes,
        @PositiveOrZero Integer sortOrder
) {
}
