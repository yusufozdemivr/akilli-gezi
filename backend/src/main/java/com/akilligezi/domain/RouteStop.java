package com.akilligezi.domain;

import jakarta.persistence.*;

/** Duraklar JSON yerine normalize tabloda: her durak places'e FK ile bağlı. */
@Entity
@Table(name = "route_stops",
        uniqueConstraints = @UniqueConstraint(name = "uk_route_seq", columnNames = {"route_id", "seq"}))
public class RouteStop {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "route_id", nullable = false)
    private Route route;

    @Column(nullable = false)
    private int seq;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "place_id", nullable = false)
    private Place place;

    @Column(name = "walk_min_from_prev", nullable = false)
    private int walkMinFromPrev;

    @Column(name = "planned_min", nullable = false)
    private int plannedMin;

    protected RouteStop() {
    }

    public RouteStop(Route route, int seq, Place place, int walkMinFromPrev, int plannedMin) {
        this.route = route;
        this.seq = seq;
        this.place = place;
        this.walkMinFromPrev = walkMinFromPrev;
        this.plannedMin = plannedMin;
    }

    public Long getId() { return id; }
    public Route getRoute() { return route; }
    public int getSeq() { return seq; }
    public Place getPlace() { return place; }
    public int getWalkMinFromPrev() { return walkMinFromPrev; }
    public int getPlannedMin() { return plannedMin; }
}
