package uvt.sp.dagama.stop;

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
import uvt.sp.dagama.day.Day;
import uvt.sp.dagama.expense.Expense;
import uvt.sp.dagama.photo.Photo;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(uniqueConstraints = @UniqueConstraint(columnNames = {"day_id", "sort_order"}))
public class Stop implements ItineraryComponent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false)
    @JoinColumn(name = "day_id")
    private Day day;

    @Column(nullable = false)
    private String name;

    @Column(length = 2000)
    private String description;

    private int durationMinutes;

    @Column(name = "sort_order", nullable = false)
    private int sortOrder;

    @OneToMany(mappedBy = "stop", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("createdAt")
    private List<Expense> expenses = new ArrayList<>();

    @OneToMany(mappedBy = "stop", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("uploadedAt")
    private List<Photo> photos = new ArrayList<>();

    protected Stop() {
    }

    public Stop(Day day, String name, String description,
                int durationMinutes, int sortOrder) {
        this.day = day;
        this.name = name;
        this.description = description;
        this.durationMinutes = durationMinutes;
        this.sortOrder = sortOrder;
    }

    public void update(String name, String description, int durationMinutes, int sortOrder) {
        this.name = name;
        this.description = description;
        this.durationMinutes = durationMinutes;
        this.sortOrder = sortOrder;
    }

    @Override
    public int stopCount() {
        return 1;
    }

    @Override
    public int totalDurationMinutes() {
        return durationMinutes;
    }

    @Override
    public BigDecimal totalExpenses() {
        return expenses.stream().map(Expense::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    public Long getId() {
        return id;
    }

    public Day getDay() {
        return day;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public int getDurationMinutes() {
        return durationMinutes;
    }

    public int getSortOrder() {
        return sortOrder;
    }

    public List<Expense> getExpenses() {
        return expenses;
    }

    public List<Photo> getPhotos() {
        return photos;
    }
}
