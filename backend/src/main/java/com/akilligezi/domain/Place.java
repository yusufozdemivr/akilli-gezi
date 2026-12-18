package com.akilligezi.domain;

import com.akilligezi.domain.Enums.PlaceStatus;
import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Tarihî mekân. Konum lat/lng olarak tutulur; yakınlık hesabı Haversine ile yapılır.
 * PostGIS'e geçişte bu iki alan GEOGRAPHY(Point) kolonuyla değiştirilebilir.
 */
@Entity
@Table(name = "places")
public class Place {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 120)
    private String slug;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "author_id", nullable = false)
    private User author;

    @Column(nullable = false)
    private double latitude;

    @Column(nullable = false)
    private double longitude;

    @Column(name = "geofence_radius_m", nullable = false)
    private int geofenceRadiusM = 150;

    /** Rota motorunun kullandığı tahmini ziyaret süresi (dakika). */
    @Column(name = "visit_min", nullable = false)
    private int visitMin = 30;

    /** BYZANTINE, OTTOMAN, ROMAN, GENOESE, REPUBLIC ... */
    @Column(nullable = false, length = 30)
    private String era;

    /** RELIGIOUS, PALACE, MUSEUM, BAZAAR, MONUMENT, CISTERN ... */
    @Column(nullable = false, length = 30)
    private String category;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private PlaceStatus status = PlaceStatus.DRAFT;

    @Column(nullable = false)
    private int version = 1;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt = LocalDateTime.now();

    @OneToMany(mappedBy = "place", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<PlaceTranslation> translations = new ArrayList<>();

    @OneToMany(mappedBy = "place", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("id")
    private List<Source> sources = new ArrayList<>();

    protected Place() {
    }

    public Place(String slug, User author, double latitude, double longitude, String era, String category) {
        this.slug = slug;
        this.author = author;
        this.latitude = latitude;
        this.longitude = longitude;
        this.era = era;
        this.category = category;
    }

    public void addTranslation(String lang, String title, String summary, String body) {
        translations.add(new PlaceTranslation(this, lang, title, summary, body));
    }

    public void addSource(String citation, String author, Integer year, String url, Enums.SourceType type) {
        sources.add(new Source(this, citation, author, year, url, type));
    }

    /** İstenen dil yoksa önce Türkçe, o da yoksa ilk çeviri döner. */
    public PlaceTranslation translation(String lang) {
        Optional<PlaceTranslation> exact = translations.stream().filter(t -> t.getLang().equalsIgnoreCase(lang)).findFirst();
        if (exact.isPresent()) {
            return exact.get();
        }
        return translations.stream().filter(t -> t.getLang().equals("tr")).findFirst()
                .orElse(translations.isEmpty() ? null : translations.get(0));
    }

    public void touch() { this.updatedAt = LocalDateTime.now(); }

    public Long getId() { return id; }
    public String getSlug() { return slug; }
    public void setSlug(String slug) { this.slug = slug; }
    public User getAuthor() { return author; }
    public double getLatitude() { return latitude; }
    public void setLatitude(double latitude) { this.latitude = latitude; }
    public double getLongitude() { return longitude; }
    public void setLongitude(double longitude) { this.longitude = longitude; }
    public int getGeofenceRadiusM() { return geofenceRadiusM; }
    public void setGeofenceRadiusM(int geofenceRadiusM) { this.geofenceRadiusM = geofenceRadiusM; }
    public int getVisitMin() { return visitMin; }
    public void setVisitMin(int visitMin) { this.visitMin = visitMin; }
    public String getEra() { return era; }
    public void setEra(String era) { this.era = era; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public PlaceStatus getStatus() { return status; }
    public void setStatus(PlaceStatus status) { this.status = status; }
    public int getVersion() { return version; }
    public void setVersion(int version) { this.version = version; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public List<PlaceTranslation> getTranslations() { return translations; }
    public List<Source> getSources() { return sources; }
}
