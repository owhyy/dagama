package uvt.sp.dagama.stop;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface StopRepository extends JpaRepository<Stop, Long> {

    Optional<Stop> findTopByDayIdOrderBySortOrderDesc(Long dayId);
}
