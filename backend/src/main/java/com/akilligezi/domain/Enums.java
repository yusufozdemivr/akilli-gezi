package com.akilligezi.domain;

/** Tüm durum ve tür enum'ları tek dosyada; her biri ayrı public tip olarak kullanılır. */
public final class Enums {

    private Enums() {
    }

    public enum Role { TOURIST, GUIDE, AGENCY_ADMIN, EXPERT, ADMIN }

    public enum PlaceStatus { DRAFT, IN_REVIEW, CHANGES_REQUESTED, PUBLISHED, REJECTED }

    public enum SourceType { PRIMARY, PEER_REVIEWED, INSTITUTIONAL, OTHER }

    public enum ReviewDecision { APPROVE, REQUEST_CHANGES, REJECT }

    public enum TourStatus { DRAFT, PUBLISHED }

    public enum BookingStatus { PENDING_PAYMENT, CONFIRMED, EXPIRED, CANCELLED, REFUNDED, COMPLETED }

    public enum PaymentStatus { PENDING, SUCCEEDED, FAILED, REFUNDED }
}
