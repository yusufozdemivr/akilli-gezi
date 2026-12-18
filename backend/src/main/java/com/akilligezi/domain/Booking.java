package com.akilligezi.domain;

import com.akilligezi.domain.Enums.BookingStatus;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "bookings", indexes = @Index(name = "ix_booking_status_hold", columnList = "status, hold_expires_at"))
public class Booking {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "session_id", nullable = false)
    private TourSession session;

    @Column(nullable = false)
    private int participants;

    @Column(name = "total_amount", nullable = false, precision = 10, scale = 2)
    private BigDecimal totalAmount;

    @Column(nullable = false, length = 3)
    private String currency;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private BookingStatus status = BookingStatus.PENDING_PAYMENT;

    @Column(name = "hold_expires_at")
    private LocalDateTime holdExpiresAt;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    protected Booking() {
    }

    public Booking(User user, TourSession session, int participants, BigDecimal totalAmount, String currency,
                   LocalDateTime holdExpiresAt) {
        this.user = user;
        this.session = session;
        this.participants = participants;
        this.totalAmount = totalAmount;
        this.currency = currency;
        this.holdExpiresAt = holdExpiresAt;
    }

    /** Kullanıcıya gösterilen rezervasyon kodu */
    public String code() { return String.format("AG-%06d", id); }

    public Long getId() { return id; }
    public User getUser() { return user; }
    public TourSession getSession() { return session; }
    public int getParticipants() { return participants; }
    public BigDecimal getTotalAmount() { return totalAmount; }
    public String getCurrency() { return currency; }
    public BookingStatus getStatus() { return status; }
    public void setStatus(BookingStatus status) { this.status = status; }
    public LocalDateTime getHoldExpiresAt() { return holdExpiresAt; }
    public void setHoldExpiresAt(LocalDateTime holdExpiresAt) { this.holdExpiresAt = holdExpiresAt; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
