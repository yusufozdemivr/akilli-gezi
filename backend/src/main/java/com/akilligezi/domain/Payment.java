package com.akilligezi.domain;

import com.akilligezi.domain.Enums.PaymentStatus;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Kart verisi tutulmaz; yalnızca sağlayıcının referansı ve sonucu saklanır. */
@Entity
@Table(name = "payments")
public class Payment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "booking_id", nullable = false)
    private Booking booking;

    @Column(nullable = false, length = 30)
    private String provider;

    /** UNIQUE: aynı webhook iki kez gelirse ikinci işlenmez (idempotency). */
    @Column(name = "provider_ref", nullable = false, unique = true, length = 80)
    private String providerRef;

    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal amount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PaymentStatus status = PaymentStatus.PENDING;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    protected Payment() {
    }

    public Payment(Booking booking, String provider, String providerRef, BigDecimal amount) {
        this.booking = booking;
        this.provider = provider;
        this.providerRef = providerRef;
        this.amount = amount;
    }

    public Long getId() { return id; }
    public Booking getBooking() { return booking; }
    public String getProvider() { return provider; }
    public String getProviderRef() { return providerRef; }
    public BigDecimal getAmount() { return amount; }
    public PaymentStatus getStatus() { return status; }
    public void setStatus(PaymentStatus status) { this.status = status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
