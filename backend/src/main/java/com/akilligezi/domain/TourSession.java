package com.akilligezi.domain;

import jakarta.persistence.*;

import java.time.LocalDateTime;

/** Bir turun belirli bir tarihteki seansı. Kapasite kontrolü bu tabloda yapılır. */
@Entity
@Table(name = "tour_sessions")
public class TourSession {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tour_id", nullable = false)
    private Tour tour;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "guide_id")
    private Guide guide;

    /** Yerel saat (Europe/Istanbul) */
    @Column(name = "start_at", nullable = false)
    private LocalDateTime startAt;

    @Column(nullable = false)
    private int capacity;

    /** Ödeme bekleyen + onaylı rezervasyonların toplam kişi sayısı. Yalnızca atomik UPDATE ile değişir. */
    @Column(name = "seats_reserved", nullable = false)
    private int seatsReserved;

    /** Rehber/acenta katılımı onayladığında dolar. */
    @Column(name = "completed_at")
    private LocalDateTime completedAt;

    protected TourSession() {
    }

    public TourSession(Tour tour, Guide guide, LocalDateTime startAt, int capacity) {
        this.tour = tour;
        this.guide = guide;
        this.startAt = startAt;
        this.capacity = capacity;
    }

    public int seatsLeft() { return Math.max(0, capacity - seatsReserved); }

    public Long getId() { return id; }
    public Tour getTour() { return tour; }
    public Guide getGuide() { return guide; }
    public void setGuide(Guide guide) { this.guide = guide; }
    public LocalDateTime getStartAt() { return startAt; }
    public int getCapacity() { return capacity; }
    public int getSeatsReserved() { return seatsReserved; }
    /** Yalnızca seed verisi için; normal akışta atomik sorgu kullanılır. */
    public void setSeatsReserved(int seatsReserved) { this.seatsReserved = seatsReserved; }
    public LocalDateTime getCompletedAt() { return completedAt; }
    public void setCompletedAt(LocalDateTime completedAt) { this.completedAt = completedAt; }
}
