package com.akilligezi.booking;

import com.akilligezi.domain.Enums.BookingStatus;
import com.akilligezi.domain.Enums.PaymentStatus;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public final class BookingDtos {

    private BookingDtos() {
    }

    public record CreateBooking(@NotNull Long sessionId, @Min(1) @Max(10) int participants) {
    }

    public record BookingDto(Long id, String code, BookingStatus status, Long tourId, String tourTitle,
                             String agencyName, Long sessionId, LocalDateTime sessionStartAt, String guideName,
                             int participants, BigDecimal totalAmount, String currency, LocalDateTime holdExpiresAt,
                             LocalDateTime createdAt, boolean canPay, boolean canCancel, boolean canReview,
                             boolean reviewed) {
    }

    public record ReviewCreate(@Min(1) @Max(5) int rating, @Size(max = 1000) String comment) {
    }

    public record CheckoutDto(Long paymentId, String providerRef, BigDecimal amount, String currency,
                              LocalDateTime holdExpiresAt) {
    }

    /** Ödeme sağlayıcısının webhook gövdesi. status: SUCCEEDED | FAILED */
    public record WebhookEvent(@NotBlank String providerRef, @NotBlank String status) {
    }

    public record MockComplete(boolean success) {
    }

    public record PaymentResult(String providerRef, PaymentStatus paymentStatus, BookingStatus bookingStatus,
                                boolean alreadyProcessed) {
    }

    public record CompleteResult(Long sessionId, int completedBookings) {
    }
}
