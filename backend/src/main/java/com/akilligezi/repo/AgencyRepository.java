package com.akilligezi.repo;

import com.akilligezi.domain.Agency;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface AgencyRepository extends JpaRepository<Agency, Long> {
    Optional<Agency> findByOwnerId(Long ownerId);
    boolean existsByTursabLicenseNoIgnoreCase(String licenseNo);
    List<Agency> findAllByOrderByIdAsc();
}
