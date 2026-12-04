package uvt.sp.dagama.photo;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PhotoRepository extends JpaRepository<Photo, Long> {

    List<Photo> findByStopIdOrderByUploadedAtAsc(Long stopId);
}
