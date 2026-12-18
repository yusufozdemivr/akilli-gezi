package com.akilligezi.repo;

import com.akilligezi.domain.Enums.TourStatus;
import com.akilligezi.domain.Tour;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface TourRepository extends JpaRepository<Tour, Long> {
    List<Tour> findByStatusOrderByIdAsc(TourStatus status);
    List<Tour> findByAgencyIdOrderByIdDesc(Long agencyId);
    long countByStatus(TourStatus status);
    long countByAgencyId(Long agencyId);
}
