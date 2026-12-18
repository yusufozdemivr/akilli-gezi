package com.akilligezi.repo;

import com.akilligezi.domain.Route;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface RouteRepository extends JpaRepository<Route, Long> {
    List<Route> findByUserIdOrderByCreatedAtDesc(Long userId);
}
