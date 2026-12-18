package com.akilligezi.tour;

import com.akilligezi.domain.Enums.BookingStatus;
import com.akilligezi.domain.Enums.TourStatus;
import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

public final class TourDtos {

    private TourDtos() {
    }

    // ---- herkese açık ----

    public record TourSummary(Long id, String title, String city, Long agencyId, String agencyName,
                              boolean agencyVerified, BigDecimal basePrice, String currency, int durationMin,
                              List<String> languages, int placeCount, Double ratingAvg, int reviewCount,
                              LocalDateTime nextSessionAt, String coverEra, String coverCategory) {
    }

    public record TourPlaceDto(int seq, Long placeId, String title, String category, String era) {
    }

    public record SessionDto(Long id, LocalDateTime startAt, int capacity, int seatsLeft, String guideName,
                             boolean guideVerified, List<String> guideLanguages) {
    }

    public record ReviewDto(int rating, String comment, String authorName, String countryCode, LocalDateTime createdAt) {
    }

    public record TourDetail(Long id, String title, String description, String city, Long agencyId, String agencyName,
                             boolean agencyVerified, String agencyLicenseNo, BigDecimal basePrice, String currency,
                             int durationMin, List<String> languages, List<TourPlaceDto> places,
                             List<SessionDto> sessions, Double ratingAvg, int reviewCount, List<ReviewDto> reviews,
                             String coverEra, String coverCategory) {
    }

    // ---- acenta ----

    public record TourUpsert(
            @NotBlank @Size(max = 160) String title,
            @NotBlank @Size(max = 3000) String description,
            @NotBlank @Size(max = 60) String city,
            @NotNull @DecimalMin("0.0") @Digits(integer = 8, fraction = 2) BigDecimal basePrice,
            @NotBlank @Pattern(regexp = "[A-Z]{3}") String currency,
            @Min(15) @Max(1440) int durationMin,
            @NotEmpty List<@Pattern(regexp = "[a-z]{2}") String> languages,
            @NotNull List<Long> placeIds) {
    }

    public record TourAdmin(Long id, String title, String description, String city, BigDecimal basePrice,
                            String currency, int durationMin, List<String> languages, TourStatus status,
                            List<TourPlaceDto> places, int sessionCount) {
    }

    public record SessionCreate(@NotNull @Future LocalDateTime startAt, @Min(1) @Max(200) int capacity, Long guideId) {
    }

    public record SessionAdmin(Long id, Long tourId, String tourTitle, LocalDateTime startAt, int capacity,
                               int seatsReserved, Long guideId, String guideName, int confirmedParticipants,
                               boolean completed, boolean canComplete) {
    }

    public record SessionBooking(Long id, String code, String touristName, String countryCode, int participants,
                                 BookingStatus status, BigDecimal totalAmount, String currency) {
    }

    public record GuideDto(Long id, String fullName, String email, String licenseNo, List<String> languages,
                           boolean verified, String agencyName) {
    }

    public record GuideCreate(
            @NotBlank @Email String email,
            @NotBlank @Size(min = 8, max = 72) String password,
            @NotBlank @Size(max = 120) String fullName,
            @NotBlank @Size(max = 40) String licenseNo,
            @NotEmpty List<@Pattern(regexp = "[a-z]{2}") String> languages) {
    }

    public record AgencyInfo(Long id, String name, String tursabLicenseNo, boolean verified, LocalDateTime verifiedAt,
                             List<GuideDto> guides) {
    }
}
