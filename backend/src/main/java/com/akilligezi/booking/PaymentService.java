package com.akilligezi.booking;

import com.akilligezi.booking.BookingDtos.*;
import com.akilligezi.common.ApiException;
import com.akilligezi.domain.Booking;
import com.akilligezi.domain.Enums.BookingStatus;
import com.akilligezi.domain.Enums.PaymentStatus;
import com.akilligezi.domain.Payment;
import com.akilligezi.repo.PaymentRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.UUID;

/**
 * Ödeme sağlayıcısı simülasyonu. Gerçek entegrasyonda (iyzico, PayTR vb.) checkout sağlayıcının
 * barındırdığı 3-D Secure formuna yönlenir; kart verisi bu sisteme hiç girmez. Rezervasyonu kesinleştiren
 * şey istemci değil, sağlayıcının imzalı webhook çağrısıdır.
 */
@Service
public class PaymentService {

    public static final String SIGNATURE_HEADER = "X-Signature";

    private final PaymentRepository payments;
    private final BookingService bookingService;
    private final byte[] webhookSecret;

    public PaymentService(PaymentRepository payments, BookingService bookingService,
                          @Value("${app.payment.webhook-secret}") String webhookSecret) {
        this.payments = payments;
        this.bookingService = bookingService;
        this.webhookSecret = webhookSecret.getBytes(StandardCharsets.UTF_8);
    }

    /** UC-03 adım 3: ödeme başlatılır. Tutar istemciden alınmaz, rezervasyondan okunur. */
    @Transactional
    public CheckoutDto startCheckout(Long userId, Long bookingId) {
        Booking b = bookingService.own(userId, bookingId);
        if (b.getStatus() != BookingStatus.PENDING_PAYMENT) {
            throw ApiException.conflict("BAD_STATE", "Bu rezervasyon için ödeme beklenmiyor");
        }
        if (b.getHoldExpiresAt() == null || !b.getHoldExpiresAt().isAfter(LocalDateTime.now())) {
            throw ApiException.conflict("HOLD_EXPIRED", "Koltuk tutma süresi doldu, yeniden rezervasyon yapın");
        }
        Payment p = payments.save(new Payment(b, "MOCK", "MOCK-" + UUID.randomUUID(), b.getTotalAmount()));
        return new CheckoutDto(p.getId(), p.getProviderRef(), p.getAmount(), b.getCurrency(), b.getHoldExpiresAt());
    }

    /**
     * Demo: kullanıcının sağlayıcı ekranında "öde" demesini simüle eder. Sağlayıcı gibi imza üretip
     * webhook işleyicisini çağırır; böylece gerçek akışla aynı kod yolu çalışır.
     */
    @Transactional
    public PaymentResult mockComplete(Long userId, String providerRef, boolean success) {
        Payment p = payments.findByProviderRef(providerRef).orElseThrow(() -> ApiException.notFound("Ödeme"));
        if (!p.getBooking().getUser().getId().equals(userId)) {
            throw ApiException.notFound("Ödeme");
        }
        String status = success ? "SUCCEEDED" : "FAILED";
        return handleWebhook(new WebhookEvent(providerRef, status), sign(providerRef + ":" + status));
    }

    /** İmzası doğrulanan ve idempotent işlenen webhook. Aynı olay iki kez gelirse durum değişmez. */
    @Transactional
    public PaymentResult handleWebhook(WebhookEvent e, String signature) {
        String expected = sign(e.providerRef() + ":" + e.status());
        if (signature == null || !MessageDigest.isEqual(expected.getBytes(StandardCharsets.UTF_8),
                signature.getBytes(StandardCharsets.UTF_8))) {
            throw new ApiException(HttpStatus.UNAUTHORIZED, "BAD_SIGNATURE", "Webhook imzası geçersiz");
        }
        Payment p = payments.findByProviderRef(e.providerRef()).orElseThrow(() -> ApiException.notFound("Ödeme"));
        Booking b = p.getBooking();
        if (p.getStatus() != PaymentStatus.PENDING) {
            return new PaymentResult(p.getProviderRef(), p.getStatus(), b.getStatus(), true);
        }
        if ("SUCCEEDED".equals(e.status())) {
            if (b.getStatus() == BookingStatus.PENDING_PAYMENT) {
                p.setStatus(PaymentStatus.SUCCEEDED);
                b.setStatus(BookingStatus.CONFIRMED);
                b.setHoldExpiresAt(null);
            } else {
                // Süre dolduktan sonra gelen ödeme: koltuk artık garanti değil, otomatik iade.
                p.setStatus(PaymentStatus.REFUNDED);
            }
        } else if ("FAILED".equals(e.status())) {
            // Rezervasyon PENDING kalır; kullanıcı süre dolmadan tekrar deneyebilir.
            p.setStatus(PaymentStatus.FAILED);
        } else {
            throw ApiException.badRequest("BAD_STATUS", "Bilinmeyen ödeme durumu: " + e.status());
        }
        return new PaymentResult(p.getProviderRef(), p.getStatus(), b.getStatus(), false);
    }

    /** HMAC-SHA256, onaltılık. */
    String sign(String payload) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(webhookSecret, "HmacSHA256"));
            return HexFormat.of().formatHex(mac.doFinal(payload.getBytes(StandardCharsets.UTF_8)));
        } catch (GeneralSecurityException ex) {
            throw new IllegalStateException(ex);
        }
    }
}
