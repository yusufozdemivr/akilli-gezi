package com.akilligezi.domain;

import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "routes")
public class Route {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false, length = 120)
    private String name;

    /** ALGORITHM veya MANUAL */
    @Column(name = "generated_by", nullable = false, length = 20)
    private String generatedBy = "ALGORITHM";

    /** Üretim parametreleri (JSON metni) */
    @Column(nullable = false, length = 1000)
    private String params;

    @Column(name = "total_min", nullable = false)
    private int totalMin;

    @Column(nullable = false, length = 6000)
    private String narration;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @OneToMany(mappedBy = "route", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("seq")
    private List<RouteStop> stops = new ArrayList<>();

    protected Route() {
    }

    public Route(User user, String name, String params, int totalMin, String narration) {
        this.user = user;
        this.name = name;
        this.params = params;
        this.totalMin = totalMin;
        this.narration = narration;
    }

    public void addStop(int seq, Place place, int walkMinFromPrev, int plannedMin) {
        stops.add(new RouteStop(this, seq, place, walkMinFromPrev, plannedMin));
    }

    public Long getId() { return id; }
    public User getUser() { return user; }
    public String getName() { return name; }
    public String getGeneratedBy() { return generatedBy; }
    public String getParams() { return params; }
    public int getTotalMin() { return totalMin; }
    public String getNarration() { return narration; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public List<RouteStop> getStops() { return stops; }
}
