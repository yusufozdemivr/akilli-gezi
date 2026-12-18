package com.akilligezi.domain;

import com.akilligezi.domain.Enums.SourceType;
import jakarta.persistence.*;

@Entity
@Table(name = "sources")
public class Source {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "place_id", nullable = false)
    private Place place;

    @Column(nullable = false, length = 400)
    private String citation;

    @Column(length = 160)
    private String author;

    /** "year" H2'de ayrılmış kelime olduğu için kolon adı pub_year. */
    @Column(name = "pub_year")
    private Integer year;

    @Column(length = 400)
    private String url;

    @Enumerated(EnumType.STRING)
    @Column(name = "source_type", nullable = false, length = 20)
    private SourceType sourceType;

    protected Source() {
    }

    public Source(Place place, String citation, String author, Integer year, String url, SourceType sourceType) {
        this.place = place;
        this.citation = citation;
        this.author = author;
        this.year = year;
        this.url = url;
        this.sourceType = sourceType;
    }

    public Long getId() { return id; }
    public Place getPlace() { return place; }
    public String getCitation() { return citation; }
    public String getAuthor() { return author; }
    public Integer getYear() { return year; }
    public String getUrl() { return url; }
    public SourceType getSourceType() { return sourceType; }
}
