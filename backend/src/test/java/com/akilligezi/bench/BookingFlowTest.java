package com.akilligezi;

import com.akilligezi.booking.BookingDtos.BookingDto;
import com.akilligezi.booking.BookingDtos.CheckoutDto;
import com.akilligezi.booking.BookingDtos.CreateBooking;
import com.akilligezi.booking.BookingDtos.PaymentResult;
import com.akilligezi.booking.BookingDtos.WebhookEvent;
import com.akilligezi.booking.BookingService;
import com.akilligezi.booking.PaymentService;
import com.akilligezi.common.ApiException;
import com.akilligezi.domain.Enums.BookingStatus;
import com.akilligezi.domain.TourSession;
import com.akilligezi.repo.TourSessionRepository;
import com.akilligezi.repo.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:testdb;DB_CLOSE_DELAY=-1;LOCK_TIMEOUT=10000",
        "app.booking.expire-check-ms=600000"
})
class BookingFlowTest {

    @Autowired
    BookingService bookings;
    @Autowired
    PaymentService payments;
    @Autowired
    TourSessionRepository sessions;
    @Autowired
    UserRepository users;

    /** Kapasite 10 olan seansa 16 eşzamanlı istek: tam 10'u başarılı olmalı, fazla satış olmamalı. */
    @Test
    void concurrentHoldsNeverOverbook() throws Exception {
        TourSession target = sessions.findAll().stream()
                .filter(s -> s.getCapacity() == 10 && s.getSeatsReserved() == 0
                        && s.getStartAt().isAfter(LocalDateTime.now().plusDays(1)))
                .findFirst().orElseThrow();
        Long userId = users.findByEmailIgnoreCase("turist2@demo.com").orElseThrow().getId();

        int threads = 16;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch start = new CountDownLatch(1);
        AtomicInteger ok = new AtomicInteger();
        AtomicInteger soldOut = new AtomicInteger();
        List<Future<?>> futures = new ArrayList<>();
        for (int i = 0; i < threads; i++) {
            futures.add(pool.submit(() -> {
                start.await();
                try {
                    bookings.create(userId, new CreateBooking(target.getId(), 1));
                    ok.incrementAndGet();
                } catch (ApiException e) {
                    if ("SOLD_OUT".equals(e.getCode())) {
                        soldOut.incrementAndGet();
                    } else {
                        throw e;
                    }
                }
                return null;
            }));
        }
        start.countDown();
        for (Future<?> f : futures) {
            f.get(30, TimeUnit.SECONDS);
        }
        pool.shutdown();

        assertEquals(10, ok.get());
        assertEquals(6, soldOut.get());
        assertEquals(10, sessions.findById(target.getId()).orElseThrow().getSeatsReserved());
    }

    /** Aynı webhook iki kez gelirse ikincisi durumu değiştirmez; imzasız istek reddedilir. */
    @Test
    void webhookIsIdempotentAndSigned() {
        TourSession target = sessions.findAll().stream()
                .filter(s -> s.getCapacity() == 15 && s.getStartAt().isAfter(LocalDateTime.now().plusDays(1)))
                .findFirst().orElseThrow();
        Long userId = users.findByEmailIgnoreCase("turist@demo.com").orElseThrow().getId();

        BookingDto b = bookings.create(userId, new CreateBooking(target.getId(), 2));
        CheckoutDto c = payments.startCheckout(userId, b.id());

        ApiException bad = assertThrows(ApiException.class,
                () -> payments.handleWebhook(new WebhookEvent(c.providerRef(), "SUCCEEDED"), "wrong"));
        assertEquals("BAD_SIGNATURE", bad.getCode());

        PaymentResult first = payments.mockComplete(userId, c.providerRef(), true);
        PaymentResult second = payments.mockComplete(userId, c.providerRef(), true);
        assertFalse(first.alreadyProcessed());
        assertTrue(second.alreadyProcessed());
        assertEquals(BookingStatus.CONFIRMED, bookings.get(userId, b.id()).status());
    }
}
