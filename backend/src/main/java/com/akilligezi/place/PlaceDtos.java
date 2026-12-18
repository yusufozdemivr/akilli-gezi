package com.akilligezi.place;

import com.akilligezi.domain.Enums.PlaceStatus;
import com.akilligezi.domain.Enums.ReviewDecision;
import com.akilligezi.domain.Enums.SourceType;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;

import java.time.LocalDateTime;
import java.util.List;

public final class PlaceDtos {

    private PlaceDtos() {
    }

    /** Liste ve yakınlık sonuçları için özet. distanceM yalnızca /nearby'de dolar. */
    public record PlaceSummary(Long id, String slug, String title, String summary, String category, String era,
                               double latitude, double longitude, int visitMin, Double distanceM) {
    }

    public record SourceDto(String citation, String author, Integer year, String url, SourceType sourceType) {
    }

    public record PlaceDetail(Long id, String slug, String lang, String title, String summary, String body,
                              String category, String era, double latitude, double longitude,
                              int geofenceRadiusM, int visitMin, int version, List<String> availableLangs,
                              List<SourceDto> sources, String verifiedBy, LocalDateTime verifiedAt) {
    }

    // ---- Uzman (içerik yönetimi) ----

    public record TranslationDto(
            @NotBlank @Pattern(regexp = "tr|en") String lang,
            @NotBlank @Size(max = 160) String title,
            @NotBlank @Size(max = 600) String summary,
            @NotBlank @Size(max = 6000) String body) {
    }

    public record SourceInput(
            @NotBlank @Size(max = 400) String citation,
            @Size(max = 160) String author,
            Integer year,
            @Size(max = 400) String url,
            @NotNull SourceType sourceType) {
    }

    public record PlaceUpsert(
            @NotBlank @Pattern(regexp = "[a-z0-9-]{3,120}", message = "küçük harf, rakam ve tire") String slug,
            @NotBlank String category,
            @NotBlank String era,
            @DecimalMin("-90") @DecimalMax("90") double latitude,
            @DecimalMin("-180") @DecimalMax("180") double longitude,
            @Min(30) @Max(1000) int geofenceRadiusM,
            @Min(5) @Max(480) int visitMin,
            @NotEmpty @Valid List<TranslationDto> translations,
            @Valid List<SourceInput> sources) {
    }

    public record ReviewDto(ReviewDecision decision, String comment, String expertName, int placeVersion,
                            LocalDateTime reviewedAt) {
    }

    public record PlaceAdmin(Long id, String slug, PlaceStatus status, int version, Long authorId, String authorName,
                             String category, String era, double latitude, double longitude, int geofenceRadiusM,
                             int visitMin, List<TranslationDto> translations, List<SourceDto> sources,
                             List<ReviewDto> reviews, LocalDateTime updatedAt) {
    }

    public record ReviewRequest(@NotNull ReviewDecision decision, @Size(max = 1000) String comment) {
    }
}
