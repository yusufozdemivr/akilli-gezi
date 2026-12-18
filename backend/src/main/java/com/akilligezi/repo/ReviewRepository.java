package com.akilligezi.repo;

import com.akilligezi.domain.Review;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface ReviewRepository extends JpaRepository<Review, Long> {

    boolean existsByBookingId(Long bookingId);

    @Query("select r from Review r where r.booking.session.tour.id = :tourId order by r.createdAt desc")
    List<Review> findByBookingSessionTourIdOrderByCreatedAtDesc(@Param("tourId") Long tourId);
}
