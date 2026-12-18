package com.akilligezi.repo;

import com.akilligezi.domain.Guide;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface GuideRepository extends JpaRepository<Guide, Long> {
    Optional<Guide> findByUserId(Long userId);
    List<Guide> findByAgencyIdOrderByIdAsc(Long agencyId);
    List<Guide> findAllByOrderByIdAsc();
}
