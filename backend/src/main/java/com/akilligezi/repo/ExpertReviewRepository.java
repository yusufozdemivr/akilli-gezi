package com.akilligezi.repo;

import com.akilligezi.domain.Enums.ReviewDecision;
import com.akilligezi.domain.ExpertReview;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ExpertReviewRepository extends JpaRepository<ExpertReview, Long> {
    List<ExpertReview> findByPlaceIdOrderByReviewedAtDesc(Long placeId);
    Optional<ExpertReview> findFirstByPlaceIdAndDecisionOrderByReviewedAtDesc(Long placeId, ReviewDecision decision);
}
