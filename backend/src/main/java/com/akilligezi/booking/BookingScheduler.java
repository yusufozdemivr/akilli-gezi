package com.akilligezi.booking;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Zaman aşımı işi: hold_expires_at geçmiş PENDING_PAYMENT kayıtlarını EXPIRED yapar. */
@Component
public class BookingScheduler {

    private final BookingService bookings;

    public BookingScheduler(BookingService bookings) {
        this.bookings = bookings;
    }

    @Scheduled(fixedDelayString = "${app.booking.expire-check-ms}", initialDelay = 10_000)
    public void expireHolds() {
        bookings.expireHolds();
    }
}
