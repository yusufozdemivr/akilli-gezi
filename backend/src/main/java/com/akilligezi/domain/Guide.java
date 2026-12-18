package com.akilligezi.domain;

import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;

@Entity
@Table(name = "guides")
public class Guide {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false, unique = true)
    private User user;

    /** null = serbest rehber */
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "agency_id")
    private Agency agency;

    @Column(name = "license_no", nullable = false, length = 40)
    private String licenseNo;

    /** Virgülle ayrılmış dil kodları, örn. "tr,en,de" */
    @Column(nullable = false, length = 60)
    private String languages;

    @Column(name = "verified_at")
    private LocalDateTime verifiedAt;

    protected Guide() {
    }

    public Guide(User user, Agency agency, String licenseNo, String languages) {
        this.user = user;
        this.agency = agency;
        this.licenseNo = licenseNo;
        this.languages = languages;
    }

    public boolean isVerified() { return verifiedAt != null; }

    public List<String> languageList() {
        return Arrays.stream(languages.split(",")).map(String::trim).filter(s -> !s.isEmpty()).toList();
    }

    public Long getId() { return id; }
    public User getUser() { return user; }
    public Agency getAgency() { return agency; }
    public String getLicenseNo() { return licenseNo; }
    public String getLanguages() { return languages; }
    public LocalDateTime getVerifiedAt() { return verifiedAt; }
    public void setVerifiedAt(LocalDateTime verifiedAt) { this.verifiedAt = verifiedAt; }
}
