package com.akilligezi.domain;

import com.akilligezi.domain.Enums.TourStatus;
import jakarta.persistence.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

@Entity
@Table(name = "tours")
public class Tour {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "agency_id", nullable = false)
    private Agency agency;

    @Column(nullable = false, length = 160)
    private String title;

    @Column(nullable = false, length = 3000)
    private String description;

    @Column(nullable = false, length = 60)
    private String city = "İstanbul";

    /** Para için float/double kullanılmaz. */
    @Column(name = "base_price", nullable = false, precision = 10, scale = 2)
    private BigDecimal basePrice;

    @Column(nullable = false, length = 3)
    private String currency = "TRY";

    @Column(name = "duration_min", nullable = false)
    private int durationMin;

    /** Virgülle ayrılmış dil kodları */
    @Column(nullable = false, length = 60)
    private String languages;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TourStatus status = TourStatus.DRAFT;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @OneToMany(mappedBy = "tour", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("seq")
    private List<TourPlace> places = new ArrayList<>();

    protected Tour() {
    }

    public Tour(Agency agency, String title, String description, BigDecimal basePrice, int durationMin, String languages) {
        this.agency = agency;
        this.title = title;
        this.description = description;
        this.basePrice = basePrice;
        this.durationMin = durationMin;
        this.languages = languages;
    }

    /** Tur güzergâhını verilen sırayla yeniden kurar. */
    public void setPlaceSequence(List<Place> ordered) {
        places.clear();
        for (int i = 0; i < ordered.size(); i++) {
            places.add(new TourPlace(this, i + 1, ordered.get(i)));
        }
    }

    public List<String> languageList() {
        return Arrays.stream(languages.split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList();
    }

    public Long getId() { return id; }
    public Agency getAgency() { return agency; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public String getCity() { return city; }
    public void setCity(String city) { this.city = city; }
    public BigDecimal getBasePrice() { return basePrice; }
    public void setBasePrice(BigDecimal basePrice) { this.basePrice = basePrice; }
    public String getCurrency() { return currency; }
    public void setCurrency(String currency) { this.currency = currency; }
    public int getDurationMin() { return durationMin; }
    public void setDurationMin(int durationMin) { this.durationMin = durationMin; }
    public String getLanguages() { return languages; }
    public void setLanguages(String languages) { this.languages = languages; }
    public TourStatus getStatus() { return status; }
    public void setStatus(TourStatus status) { this.status = status; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public List<TourPlace> getPlaces() { return places; }
}
