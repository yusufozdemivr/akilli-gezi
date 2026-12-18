package com.akilligezi.repo;

import com.akilligezi.domain.Booking;
import com.akilligezi.domain.Enums.BookingStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface BookingRepository extends JpaRepository<Booking, Long> {
    List<Booking> findByUserIdOrderByCreatedAtDesc(Long userId);
    List<Booking> findBySessionIdOrderByIdAsc(Long sessionId);
    List<Booking> findBySessionIdAndStatus(Long sessionId, BookingStatus status);
    List<Booking> findByStatusAndHoldExpiresAtBefore(BookingStatus status, LocalDateTime time);
    List<Booking> findByStatusIn(List<BookingStatus> statuses);
    long countByStatus(BookingStatus status);
}
