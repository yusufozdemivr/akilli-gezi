package com.akilligezi.booking;

import com.akilligezi.booking.BookingDtos.*;
import com.akilligezi.common.ApiException;
import com.akilligezi.domain.*;
import com.akilligezi.domain.Enums.BookingStatus;
import com.akilligezi.domain.Enums.PaymentStatus;
import com.akilligezi.domain.Enums.Role;
import com.akilligezi.domain.Enums.TourStatus;
import com.akilligezi.repo.*;
import com.akilligezi.security.AuthUser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/**
 * Rezervasyon durum makinesi:
 * PENDING_PAYMENT → CONFIRMED (ödeme webhook'u) → COMPLETED (rehber/acenta katılımı onaylar)
 * PENDING_PAYMENT → EXPIRED (süre doldu) | CANCELLED (kullanıcı iptali)
 * CONFIRMED → REFUNDED (iptal penceresi içinde iptal)
 */
@Service
public class BookingService {

    private static final Logger log = LoggerFactory.getLogger(BookingService.class);

    private final BookingRepository bookings;
    private final TourSessionRepository sessions;
    private final UserRepository users;
    private final ReviewRepository reviews;
    private final PaymentRepository payments;
    private final GuideRepository guides;
    private final int holdMinutes;
    private final int cancelWindowHours;

    public BookingService(BookingRepository bookings, TourSessionRepository sessions, UserRepository users,
                          ReviewRepository reviews, PaymentRepository payments, GuideRepository guides,
                          @Value("${app.booking.hold-minutes}") int holdMinutes,
                          @Value("${app.booking.cancel-window-hours}") int cancelWindowHours) {
        this.bookings = bookings;
        this.sessions = sessions;
        this.users = users;
        this.reviews = reviews;
        this.payments = payments;
        this.guides = guides;
        this.holdMinutes = holdMinutes;
        this.cancelWindowHours = cancelWindowHours;
    }

    /** UC-03 adım 2: koltuklar atomik sorguyla tutulur, tutar sunucuda hesaplanır. */
    @Transactional
    public BookingDto create(Long userId, CreateBooking r) {
        TourSession s = sessions.findById(r.sessionId()).orElseThrow(() -> ApiException.notFound("Seans"));
        Tour t = s.getTour();
        if (t.getStatus() != TourStatus.PUBLISHED || !t.getAgency().isVerified()) {
            throw ApiException.conflict("TOUR_UNAVAILABLE", "Bu tur şu anda satışta değil");
        }
        if (!s.getStartAt().isAfter(LocalDateTime.now()) || s.getCompletedAt() != null) {
            throw ApiException.conflict("SESSION_PAST", "Seans başlamış veya tamamlanmış");
        }
        BigDecimal total = t.getBasePrice().multiply(BigDecimal.valueOf(r.participants()));
        String currency = t.getCurrency();

        int updated = sessions.tryHoldSeats(s.getId(), r.participants());
        if (updated == 0) {
            throw ApiException.conflict("SOLD_OUT", "Bu seansta yeterli boş koltuk yok");
        }
        Booking b = new Booking(users.getReferenceById(userId), s, r.participants(), total, currency,
                LocalDateTime.now().plusMinutes(holdMinutes));
        return dto(bookings.save(b));
    }

    @Transactional(readOnly = true)
    public List<BookingDto> mine(Long userId) {
        return bookings.findByUserIdOrderByCreatedAtDesc(userId).stream().map(this::dto).toList();
    }

    @Transactional(readOnly = true)
    public BookingDto get(Long userId, Long bookingId) {
        return dto(own(userId, bookingId));
    }

    @Transactional
    public BookingDto cancel(Long userId, Long bookingId) {
        Booking b = own(userId, bookingId);
        switch (b.getStatus()) {
            case PENDING_PAYMENT -> {
                b.setStatus(BookingStatus.CANCELLED);
                sessions.releaseSeats(b.getSession().getId(), b.getParticipants());
                payments.findFirstByBookingIdOrderByIdDesc(b.getId())
                        .filter(p -> p.getStatus() == PaymentStatus.PENDING)
                        .ifPresent(p -> p.setStatus(PaymentStatus.FAILED));
            }
            case CONFIRMED -> {
                if (!canCancelConfirmed(b)) {
                    throw ApiException.conflict("CANCEL_WINDOW",
                            "Tur başlangıcına " + cancelWindowHours + " saatten az kaldığı için iptal edilemez");
                }
                // Gerçek sistemde sağlayıcının iade API'si çağrılır; burada simüle edilir.
                payments.findFirstByBookingIdOrderByIdDesc(b.getId())
                        .filter(p -> p.getStatus() == PaymentStatus.SUCCEEDED)
                        .ifPresent(p -> p.setStatus(PaymentStatus.REFUNDED));
                b.setStatus(BookingStatus.REFUNDED);
                sessions.releaseSeats(b.getSession().getId(), b.getParticipants());
            }
            default -> throw ApiException.conflict("BAD_STATE", "Bu rezervasyon iptal edilemez");
        }
        return dto(b);
    }

    @Transactional
    public BookingDto review(Long userId, Long bookingId, ReviewCreate r) {
        Booking b = own(userId, bookingId);
        if (b.getStatus() != BookingStatus.COMPLETED) {
            throw ApiException.conflict("NOT_COMPLETED", "Yalnızca tamamlanan turlar değerlendirilebilir");
        }
        if (reviews.existsByBookingId(b.getId())) {
            throw ApiException.conflict("ALREADY_REVIEWED", "Bu rezervasyon zaten değerlendirildi");
        }
        reviews.save(new Review(b, r.rating(), r.comment() == null ? null : r.comment().trim()));
        return dto(b);
    }

    /** UC-09 Katılım onayı: seansın rehberi veya acenta sahibi, seans başladıktan sonra tamamlar. */
    @Transactional
    public CompleteResult completeSession(AuthUser me, Long sessionId) {
        TourSession s = sessions.findById(sessionId).orElseThrow(() -> ApiException.notFound("Seans"));
        boolean isOwner = me.role() == Role.AGENCY_ADMIN && s.getTour().getAgency().getOwner().getId().equals(me.id());
        boolean isGuide = me.role() == Role.GUIDE && s.getGuide() != null
                && guides.findByUserId(me.id()).map(g -> g.getId().equals(s.getGuide().getId())).orElse(false);
        if (!isOwner && !isGuide) {
            throw ApiException.forbidden("Bu seansı yalnızca rehberi veya acentası tamamlayabilir");
        }
        if (s.getCompletedAt() != null) {
            throw ApiException.conflict("ALREADY_COMPLETED", "Seans zaten tamamlanmış");
        }
        if (s.getStartAt().isAfter(LocalDateTime.now())) {
            throw ApiException.conflict("NOT_STARTED", "Seans henüz başlamadı");
        }
        List<Booking> confirmed = bookings.findBySessionIdAndStatus(s.getId(), BookingStatus.CONFIRMED);
        confirmed.forEach(b -> b.setStatus(BookingStatus.COMPLETED));
        s.setCompletedAt(LocalDateTime.now());
        return new CompleteResult(s.getId(), confirmed.size());
    }

    /** Zamanlanmış görev tarafından çağrılır: ödemesi gelmeyen kayıtları düşürüp koltukları serbest bırakır. */
    @Transactional
    public int expireHolds() {
        List<Booking> stale = bookings.findByStatusAndHoldExpiresAtBefore(BookingStatus.PENDING_PAYMENT, LocalDateTime.now());
        for (Booking b : stale) {
            b.setStatus(BookingStatus.EXPIRED);
            sessions.releaseSeats(b.getSession().getId(), b.getParticipants());
        }
        if (!stale.isEmpty()) {
            log.info("{} rezervasyonun ödeme süresi doldu, koltuklar serbest bırakıldı", stale.size());
        }
        return stale.size();
    }

    // ------------------------------------------------------------------ yardımcılar

    public Booking own(Long userId, Long bookingId) {
        Booking b = bookings.findById(bookingId).orElseThrow(() -> ApiException.notFound("Rezervasyon"));
        if (!b.getUser().getId().equals(userId)) {
            throw ApiException.notFound("Rezervasyon");
        }
        return b;
    }

    private boolean canCancelConfirmed(Booking b) {
        return b.getSession().getStartAt().isAfter(LocalDateTime.now().plusHours(cancelWindowHours));
    }

    public BookingDto dto(Booking b) {
        TourSession s = b.getSession();
        Tour t = s.getTour();
        boolean reviewed = b.getStatus() == BookingStatus.COMPLETED && reviews.existsByBookingId(b.getId());
        boolean holdValid = b.getHoldExpiresAt() != null && b.getHoldExpiresAt().isAfter(LocalDateTime.now());
        return new BookingDto(b.getId(), b.code(), b.getStatus(), t.getId(), t.getTitle(), t.getAgency().getName(),
                s.getId(), s.getStartAt(), s.getGuide() == null ? null : s.getGuide().getUser().getFullName(),
                b.getParticipants(), b.getTotalAmount(), b.getCurrency(), b.getHoldExpiresAt(), b.getCreatedAt(),
                b.getStatus() == BookingStatus.PENDING_PAYMENT && holdValid,
                b.getStatus() == BookingStatus.PENDING_PAYMENT
                        || (b.getStatus() == BookingStatus.CONFIRMED && canCancelConfirmed(b)),
                b.getStatus() == BookingStatus.COMPLETED && !reviewed,
                reviewed);
    }
}
