package com.akilligezi.domain;

import jakarta.persistence.*;

/** Tur–mekân çoka-çok ilişkisinin ara tablosu; seq güzergâh sırasıdır. */
@Entity
@Table(name = "tour_places",
        uniqueConstraints = @UniqueConstraint(name = "uk_tour_seq", columnNames = {"tour_id", "seq"}))
public class TourPlace {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "tour_id", nullable = false)
    private Tour tour;

    @Column(nullable = false)
    private int seq;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "place_id", nullable = false)
    private Place place;

    protected TourPlace() {
    }

    public TourPlace(Tour tour, int seq, Place place) {
        this.tour = tour;
        this.seq = seq;
        this.place = place;
    }

    public Long getId() { return id; }
    public Tour getTour() { return tour; }
    public int getSeq() { return seq; }
    public Place getPlace() { return place; }
}
