package com.akilligezi.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "place_translations",
        uniqueConstraints = @UniqueConstraint(name = "uk_place_lang", columnNames = {"place_id", "lang"}))
public class PlaceTranslation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "place_id", nullable = false)
    private Place place;

    @Column(nullable = false, length = 5)
    private String lang;

    @Column(nullable = false, length = 160)
    private String title;

    @Column(nullable = false, length = 600)
    private String summary;

    @Column(nullable = false, length = 6000)
    private String body;

    protected PlaceTranslation() {
    }

    public PlaceTranslation(Place place, String lang, String title, String summary, String body) {
        this.place = place;
        this.lang = lang;
        this.title = title;
        this.summary = summary;
        this.body = body;
    }

    public void update(String title, String summary, String body) {
        this.title = title;
        this.summary = summary;
        this.body = body;
    }

    public Long getId() { return id; }
    public Place getPlace() { return place; }
    public String getLang() { return lang; }
    public String getTitle() { return title; }
    public String getSummary() { return summary; }
    public String getBody() { return body; }
}
