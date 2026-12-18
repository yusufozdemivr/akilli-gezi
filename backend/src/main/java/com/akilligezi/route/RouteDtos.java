package com.akilligezi.route;

import jakarta.validation.constraints.*;

import java.time.LocalDateTime;
import java.util.List;

public final class RouteDtos {

    private RouteDtos() {
    }

    /** categories boşsa tüm kategoriler adaydır. save=true ise rota kullanıcının hesabına kaydedilir. */
    public record GenerateRequest(
            @DecimalMin("-90") @DecimalMax("90") double lat,
            @DecimalMin("-180") @DecimalMax("180") double lng,
            @Min(30) @Max(600) int minutes,
            List<String> categories,
            @Pattern(regexp = "tr|en") String lang,
            boolean save,
            @Size(max = 120) String name) {
    }

    public record StopDto(int seq, Long placeId, String title, String category, String era, double latitude,
                          double longitude, int walkMinFromPrev, int visitMin) {
    }

    public record RouteDto(Long id, String name, int totalMin, int walkMin, int visitMin, List<StopDto> stops,
                           String narration, String narrationSource, LocalDateTime createdAt) {
    }

    public record RouteSummary(Long id, String name, int totalMin, int stopCount, LocalDateTime createdAt) {
    }
}
