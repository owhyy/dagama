package uvt.sp.dagama.day;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import uvt.sp.dagama.common.ItineraryComponent;
import uvt.sp.dagama.stop.Stop;
import uvt.sp.dagama.trip.Trip;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "trip_day", uniqueConstraints = @UniqueConstraint(columnNames = {"trip_id", "day_number"}))
public class Day implements ItineraryComponent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "trip_id")
    private Trip trip;

    @Column(name = "day_number", nullable = false)
    private int dayNumber;

    @Column(name = "day_date")
    private LocalDate date;

    private String title;

    @OneToMany(mappedBy = "day", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("sortOrder")
    private List<Stop> stops = new ArrayList<>();

    protected Day() {
    }

    public Day(Trip trip, int dayNumber, LocalDate date, String title) {
        this.trip = trip;
        this.dayNumber = dayNumber;
        this.date = date;
        this.title = title;
    }

    public void update(int dayNumber, LocalDate date, String title) {
        this.dayNumber = dayNumber;
        this.date = date;
        this.title = title;
    }

    @Override
    public int stopCount() {
        return stops.size();
    }

    @Override
    public int totalDurationMinutes() {
        return stops.stream().mapToInt(Stop::getDurationMinutes).sum();
    }

    @Override
    public BigDecimal totalExpenses() {
        return stops.stream().map(Stop::totalExpenses).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public Long getId() {
        return id;
    }

    public Trip getTrip() {
        return trip;
    }

    public int getDayNumber() {
        return dayNumber;
    }

    public LocalDate getDate() {
        return date;
    }

    public String getTitle() {
        return title;
    }

    public List<Stop> getStops() {
        return stops;
    }
}
