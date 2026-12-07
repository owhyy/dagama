package uvt.sp.dagama.trip;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import uvt.sp.dagama.common.ItineraryComponent;
import uvt.sp.dagama.day.Day;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
public class Trip implements ItineraryComponent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String title;

    private String destination;

    private LocalDate startDate;

    private LocalDate endDate;

    @Column(length = 2000)
    private String description;

    @Column(nullable = false, length = 3)
    private String currency = "RON";

    @OneToMany(mappedBy = "trip", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("dayNumber")
    private List<Day> days = new ArrayList<>();

    protected Trip() {
    }

    public Trip(String title, String destination, LocalDate startDate, LocalDate endDate,
                String description, String currency) {
        this.title = title;
        this.destination = destination;
        this.startDate = startDate;
        this.endDate = endDate;
        this.description = description;
        this.currency = currency == null || currency.isBlank() ? "RON" : currency;
    }

    public void update(String title, String destination, LocalDate startDate, LocalDate endDate,
                       String description, String currency) {
        this.title = title;
        this.destination = destination;
        this.startDate = startDate;
        this.endDate = endDate;
        this.description = description;
        this.currency = currency == null || currency.isBlank() ? "RON" : currency;
    }

    @Override
    public int stopCount() {
        return days.stream().mapToInt(Day::stopCount).sum();
    }

    @Override
    public int totalDurationMinutes() {
        return days.stream().mapToInt(Day::totalDurationMinutes).sum();
    }

    @Override
    public BigDecimal totalExpenses() {
        return days.stream().map(Day::totalExpenses).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public Long getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getDestination() {
        return destination;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public String getDescription() {
        return description;
    }

    public String getCurrency() {
        return currency;
    }

    public List<Day> getDays() {
        return days;
    }
}
