package com.akilligezi.repo;

import com.akilligezi.domain.Enums.PlaceStatus;
import com.akilligezi.domain.Place;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface PlaceRepository extends JpaRepository<Place, Long> {
    List<Place> findByStatusOrderByIdAsc(PlaceStatus status);
    List<Place> findByAuthorIdOrderByIdDesc(Long authorId);
    List<Place> findByStatusAndAuthorIdNotOrderByUpdatedAtAsc(PlaceStatus status, Long authorId);
    boolean existsBySlug(String slug);
    long countByStatus(PlaceStatus status);
}
