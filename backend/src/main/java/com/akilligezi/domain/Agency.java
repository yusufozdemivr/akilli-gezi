package com.akilligezi.domain;

import jakarta.persistence.*;

import java.time.LocalDateTime;

@Entity
@Table(name = "agencies")
public class Agency {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 160)
    private String name;

    @Column(name = "tursab_license_no", nullable = false, unique = true, length = 40)
    private String tursabLicenseNo;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "owner_user_id", nullable = false, unique = true)
    private User owner;

    /** null ise acenta doğrulanmamıştır ve tur yayınlayamaz. */
    @Column(name = "verified_at")
    private LocalDateTime verifiedAt;

    protected Agency() {
    }

    public Agency(String name, String tursabLicenseNo, User owner) {
        this.name = name;
        this.tursabLicenseNo = tursabLicenseNo;
        this.owner = owner;
    }

    public boolean isVerified() { return verifiedAt != null; }

    public Long getId() { return id; }
    public String getName() { return name; }
    public String getTursabLicenseNo() { return tursabLicenseNo; }
    public User getOwner() { return owner; }
    public LocalDateTime getVerifiedAt() { return verifiedAt; }
    public void setVerifiedAt(LocalDateTime verifiedAt) { this.verifiedAt = verifiedAt; }
}
