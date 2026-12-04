package uvt.sp.dagama.day;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface DayRepository extends JpaRepository<Day, Long> {

    Optional<Day> findTopByTripIdOrderByDayNumberDesc(Long tripId);
}
