package com.akilligezi.booking;

import com.akilligezi.booking.BookingDtos.*;
import com.akilligezi.security.AuthUser;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1")
@Tag(name = "4. Rezervasyon ve ödeme")
public class BookingController {

    private final BookingService bookings;
    private final PaymentService payments;

    public BookingController(BookingService bookings, PaymentService payments) {
        this.bookings = bookings;
        this.payments = payments;
    }

    @PostMapping("/bookings")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Koltuk tut (15 dk). Yer yoksa 409 SOLD_OUT")
    public BookingDto create(@AuthenticationPrincipal AuthUser me, @Valid @RequestBody CreateBooking r) {
        return bookings.create(me.id(), r);
    }

    @GetMapping("/bookings/mine")
    public List<BookingDto> mine(@AuthenticationPrincipal AuthUser me) {
        return bookings.mine(me.id());
    }

    @GetMapping("/bookings/{id}")
    public BookingDto get(@AuthenticationPrincipal AuthUser me, @PathVariable Long id) {
        return bookings.get(me.id(), id);
    }

    @PostMapping("/bookings/{id}/cancel")
    public BookingDto cancel(@AuthenticationPrincipal AuthUser me, @PathVariable Long id) {
        return bookings.cancel(me.id(), id);
    }

    @PostMapping("/bookings/{id}/review")
    public BookingDto review(@AuthenticationPrincipal AuthUser me, @PathVariable Long id, @Valid @RequestBody ReviewCreate r) {
        return bookings.review(me.id(), id, r);
    }

    @PostMapping("/bookings/{id}/checkout")
    @Operation(summary = "Ödemeyi başlat; dönen providerRef ile sağlayıcı ekranı simüle edilir")
    public CheckoutDto checkout(@AuthenticationPrincipal AuthUser me, @PathVariable Long id) {
        return payments.startCheckout(me.id(), id);
    }

    @PostMapping("/payments/mock/{providerRef}/complete")
    @Operation(summary = "DEMO: sağlayıcıda ödemeyi başarılı/başarısız tamamla (imzalı webhook'u tetikler)")
    public PaymentResult mockComplete(@AuthenticationPrincipal AuthUser me, @PathVariable String providerRef,
                                      @RequestBody MockComplete r) {
        return payments.mockComplete(me.id(), providerRef, r.success());
    }

    @PostMapping("/payments/webhook")
    @Operation(summary = "Ödeme sağlayıcısı çağırır. X-Signature = HMAC-SHA256(providerRef:status)")
    public PaymentResult webhook(@RequestHeader(value = PaymentService.SIGNATURE_HEADER, required = false) String signature,
                                 @Valid @RequestBody WebhookEvent e) {
        return payments.handleWebhook(e, signature);
    }

    @PostMapping("/sessions/{id}/complete")
    @Operation(summary = "UC-09: rehber veya acenta seansı tamamlar; CONFIRMED rezervasyonlar COMPLETED olur")
    public CompleteResult complete(@AuthenticationPrincipal AuthUser me, @PathVariable Long id) {
        return bookings.completeSession(me, id);
    }
}
