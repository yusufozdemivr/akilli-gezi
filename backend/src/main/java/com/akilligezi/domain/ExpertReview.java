package com.akilligezi.domain;

import com.akilligezi.domain.Enums.ReviewDecision;
import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "expert_reviews")
public class ExpertReview {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "place_id", nullable = false)
    private Place place;

    /** Kararın hangi içerik sürümü için verildiği. */
    @Column(name = "place_version", nullable = false)
    private int placeVersion;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "expert_id", nullable = false)
    private User expert;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ReviewDecision decision;

    @Column(length = 1000)
    private String comment;

    @Column(name = "reviewed_at", nullable = false)
    private LocalDateTime reviewedAt = LocalDateTime.now();

    protected ExpertReview() {
    }

    public ExpertReview(Place place, User expert, ReviewDecision decision, String comment) {
        this.place = place;
        this.placeVersion = place.getVersion();
        this.expert = expert;
        this.decision = decision;
        this.comment = comment;
    }

    public Long getId() { return id; }
    public Place getPlace() { return place; }
    public int getPlaceVersion() { return placeVersion; }
    public User getExpert() { return expert; }
    public ReviewDecision getDecision() { return decision; }
    public String getComment() { return comment; }
    public LocalDateTime getReviewedAt() { return reviewedAt; }
}
