package uvt.sp.dagama.common;

import java.math.BigDecimal;

/** Composite: a Trip sums its Days, a Day sums its Stops, a Stop is the leaf. */
public interface ItineraryComponent {

    int stopCount();

    int totalDurationMinutes();

    BigDecimal totalExpenses();
}
