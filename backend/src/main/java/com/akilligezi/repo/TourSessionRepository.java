package com.akilligezi.repo;

import com.akilligezi.domain.TourSession;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface TourSessionRepository extends JpaRepository<TourSession, Long> {

    List<TourSession> findByTourIdOrderByStartAtAsc(Long tourId);

    List<TourSession> findByTourIdAndStartAtAfterOrderByStartAtAsc(Long tourId, LocalDateTime after);

    List<TourSession> findByGuideIdOrderByStartAtAsc(Long guideId);

    /**
     * Kapasite kontrolü ve artırım tek atomik sorguda. Etkilenen satır 0 ise yer yoktur.
     * Önce okuyup sonra yazmak iki eşzamanlı isteğin aynı son koltuğu almasına izin verirdi.
     */
    @Modifying(flushAutomatically = true)
    @Query("update TourSession s set s.seatsReserved = s.seatsReserved + :n "
            + "where s.id = :id and s.seatsReserved + :n <= s.capacity")
    int tryHoldSeats(@Param("id") Long sessionId, @Param("n") int seats);

    @Modifying(flushAutomatically = true)
    @Query("update TourSession s set s.seatsReserved = s.seatsReserved - :n "
            + "where s.id = :id and s.seatsReserved >= :n")
    int releaseSeats(@Param("id") Long sessionId, @Param("n") int seats);
}
