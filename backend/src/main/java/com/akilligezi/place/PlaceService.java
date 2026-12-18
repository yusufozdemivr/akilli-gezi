package com.akilligezi.place;

import com.akilligezi.common.ApiException;
import com.akilligezi.common.Geo;
import com.akilligezi.domain.Enums.PlaceStatus;
import com.akilligezi.domain.Enums.ReviewDecision;
import com.akilligezi.domain.Enums.SourceType;
import com.akilligezi.domain.ExpertReview;
import com.akilligezi.domain.Place;
import com.akilligezi.domain.PlaceTranslation;
import com.akilligezi.domain.User;
import com.akilligezi.place.PlaceDtos.*;
import com.akilligezi.repo.ExpertReviewRepository;
import com.akilligezi.repo.PlaceRepository;
import com.akilligezi.repo.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Service
public class PlaceService {

    /** İncelemeye gönderim için gereken kaynak türleri: birincil veya hakemli. */
    private static final Set<SourceType> STRONG_SOURCES = EnumSet.of(SourceType.PRIMARY, SourceType.PEER_REVIEWED);

    private final PlaceRepository places;
    private final ExpertReviewRepository reviews;
    private final UserRepository users;

    public PlaceService(PlaceRepository places, ExpertReviewRepository reviews, UserRepository users) {
        this.places = places;
        this.reviews = reviews;
        this.users = users;
    }

    // ------------------------------------------------------------------ herkese açık

    @Transactional(readOnly = true)
    public List<PlaceSummary> listPublished(String lang, String category) {
        return places.findByStatusOrderByIdAsc(PlaceStatus.PUBLISHED).stream()
                .filter(p -> category == null || category.isBlank() || p.getCategory().equalsIgnoreCase(category))
                .map(p -> summary(p, lang, null))
                .toList();
    }

    /** En yakın K yayınlanmış mekân (KNN). Mobilde geofence kayan penceresinin kaynağıdır. */
    @Transactional(readOnly = true)
    public List<PlaceSummary> nearby(double lat, double lng, int k, String lang) {
        int limit = Math.max(1, Math.min(k, 50));
        return places.findByStatusOrderByIdAsc(PlaceStatus.PUBLISHED).stream()
                .map(p -> summary(p, lang, Geo.distanceM(lat, lng, p.getLatitude(), p.getLongitude())))
                .sorted(Comparator.comparingDouble(PlaceSummary::distanceM))
                .limit(limit)
                .toList();
    }

    @Transactional(readOnly = true)
    public PlaceDetail publishedDetail(Long id, String lang) {
        Place p = places.findById(id).filter(x -> x.getStatus() == PlaceStatus.PUBLISHED)
                .orElseThrow(() -> ApiException.notFound("Mekân"));
        PlaceTranslation t = p.translation(lang);
        var approval = reviews.findFirstByPlaceIdAndDecisionOrderByReviewedAtDesc(p.getId(), ReviewDecision.APPROVE);
        return new PlaceDetail(p.getId(), p.getSlug(), t.getLang(), t.getTitle(), t.getSummary(), t.getBody(),
                p.getCategory(), p.getEra(), p.getLatitude(), p.getLongitude(), p.getGeofenceRadiusM(),
                p.getVisitMin(), p.getVersion(),
                p.getTranslations().stream().map(PlaceTranslation::getLang).toList(),
                p.getSources().stream().map(PlaceService::sourceDto).toList(),
                approval.map(r -> r.getExpert().getFullName()).orElse(null),
                approval.map(ExpertReview::getReviewedAt).orElse(null));
    }

    // ------------------------------------------------------------------ uzman

    @Transactional(readOnly = true)
    public List<PlaceAdmin> mine(Long expertId) {
        return places.findByAuthorIdOrderByIdDesc(expertId).stream().map(this::admin).toList();
    }

    /** Dört göz ilkesi: uzman kendi yazdığı içeriği inceleyemez, bu yüzden kuyrukta görmez. */
    @Transactional(readOnly = true)
    public List<PlaceAdmin> reviewQueue(Long expertId) {
        return places.findByStatusAndAuthorIdNotOrderByUpdatedAtAsc(PlaceStatus.IN_REVIEW, expertId).stream()
                .map(this::admin).toList();
    }

    @Transactional(readOnly = true)
    public PlaceAdmin adminDetail(Long id) {
        return admin(load(id));
    }

    @Transactional
    public PlaceAdmin create(Long expertId, PlaceUpsert r) {
        if (places.existsBySlug(r.slug())) {
            throw ApiException.conflict("SLUG_TAKEN", "Bu slug zaten kullanılıyor");
        }
        User author = users.getReferenceById(expertId);
        Place p = new Place(r.slug(), author, r.latitude(), r.longitude(), r.era(), r.category());
        apply(p, r);
        return admin(places.save(p));
    }

    /** Yayındaki içerik düzenlenirse sürüm artar ve yeniden incelemeye girmesi gerekir. */
    @Transactional
    public PlaceAdmin update(Long expertId, Long placeId, PlaceUpsert r) {
        Place p = load(placeId);
        requireAuthor(p, expertId);
        if (p.getStatus() == PlaceStatus.IN_REVIEW) {
            throw ApiException.conflict("IN_REVIEW", "İncelemedeki içerik düzenlenemez");
        }
        if (!p.getSlug().equals(r.slug()) && places.existsBySlug(r.slug())) {
            throw ApiException.conflict("SLUG_TAKEN", "Bu slug zaten kullanılıyor");
        }
        if (p.getStatus() == PlaceStatus.PUBLISHED || p.getStatus() == PlaceStatus.REJECTED) {
            p.setVersion(p.getVersion() + 1);
        }
        p.setStatus(PlaceStatus.DRAFT);
        p.setSlug(r.slug());
        apply(p, r);
        return admin(p);
    }

    @Transactional
    public PlaceAdmin submit(Long expertId, Long placeId) {
        Place p = load(placeId);
        requireAuthor(p, expertId);
        if (p.getStatus() != PlaceStatus.DRAFT && p.getStatus() != PlaceStatus.CHANGES_REQUESTED) {
            throw ApiException.conflict("BAD_STATE", "Yalnızca taslak veya revizyon istenen içerik gönderilebilir");
        }
        boolean hasStrongSource = p.getSources().stream().anyMatch(s -> STRONG_SOURCES.contains(s.getSourceType()));
        if (!hasStrongSource) {
            throw ApiException.badRequest("NO_SOURCE", "İncelemeye göndermek için en az bir birincil veya hakemli kaynak gerekli");
        }
        if (p.translation("tr") == null) {
            throw ApiException.badRequest("NO_TR", "Türkçe çeviri zorunlu");
        }
        p.setStatus(PlaceStatus.IN_REVIEW);
        p.touch();
        return admin(p);
    }

    @Transactional
    public PlaceAdmin review(Long expertId, Long placeId, ReviewRequest r) {
        Place p = load(placeId);
        if (p.getStatus() != PlaceStatus.IN_REVIEW) {
            throw ApiException.conflict("BAD_STATE", "Yalnızca incelemedeki içerik değerlendirilebilir");
        }
        if (p.getAuthor().getId().equals(expertId)) {
            throw ApiException.forbidden("Dört göz ilkesi: kendi yazdığınız içeriği onaylayamazsınız");
        }
        if (r.decision() != ReviewDecision.APPROVE && (r.comment() == null || r.comment().isBlank())) {
            throw ApiException.badRequest("COMMENT_REQUIRED", "Revizyon veya ret için gerekçe yazılmalı");
        }
        reviews.save(new ExpertReview(p, users.getReferenceById(expertId), r.decision(), r.comment()));
        p.setStatus(switch (r.decision()) {
            case APPROVE -> PlaceStatus.PUBLISHED;
            case REQUEST_CHANGES -> PlaceStatus.CHANGES_REQUESTED;
            case REJECT -> PlaceStatus.REJECTED;
        });
        p.touch();
        return admin(p);
    }

    // ------------------------------------------------------------------ yardımcılar

    private Place load(Long id) {
        return places.findById(id).orElseThrow(() -> ApiException.notFound("Mekân"));
    }

    private static void requireAuthor(Place p, Long expertId) {
        if (!p.getAuthor().getId().equals(expertId)) {
            throw ApiException.forbidden("Yalnızca içeriğin yazarı bu işlemi yapabilir");
        }
    }

    private static void apply(Place p, PlaceUpsert r) {
        Set<String> langs = new HashSet<>();
        for (TranslationDto t : r.translations()) {
            if (!langs.add(t.lang())) {
                throw ApiException.badRequest("DUPLICATE_LANG", "Aynı dil iki kez gönderildi: " + t.lang());
            }
        }
        p.setCategory(r.category());
        p.setEra(r.era());
        p.setLatitude(r.latitude());
        p.setLongitude(r.longitude());
        p.setGeofenceRadiusM(r.geofenceRadiusM());
        p.setVisitMin(r.visitMin());
        // Çeviriler yerinde güncellenir: sil+ekle yapılsaydı Hibernate önce INSERT çalıştırıp
        // (place_id, lang) tekillik kısıtına takılırdı.
        p.getTranslations().removeIf(existing -> !langs.contains(existing.getLang()));
        for (TranslationDto t : r.translations()) {
            PlaceTranslation existing = p.getTranslations().stream()
                    .filter(x -> x.getLang().equals(t.lang())).findFirst().orElse(null);
            if (existing != null) {
                existing.update(t.title().trim(), t.summary().trim(), t.body().trim());
            } else {
                p.addTranslation(t.lang(), t.title().trim(), t.summary().trim(), t.body().trim());
            }
        }
        p.getSources().clear();
        if (r.sources() != null) {
            r.sources().forEach(s -> p.addSource(s.citation().trim(), s.author(), s.year(), s.url(), s.sourceType()));
        }
        p.touch();
    }

    static PlaceSummary summary(Place p, String lang, Double distanceM) {
        PlaceTranslation t = p.translation(lang);
        return new PlaceSummary(p.getId(), p.getSlug(), t.getTitle(), t.getSummary(), p.getCategory(), p.getEra(),
                p.getLatitude(), p.getLongitude(), p.getVisitMin(),
                distanceM == null ? null : Math.round(distanceM * 10) / 10.0);
    }

    private static SourceDto sourceDto(com.akilligezi.domain.Source s) {
        return new SourceDto(s.getCitation(), s.getAuthor(), s.getYear(), s.getUrl(), s.getSourceType());
    }

    private PlaceAdmin admin(Place p) {
        List<ReviewDto> history = p.getId() == null ? List.of()
                : reviews.findByPlaceIdOrderByReviewedAtDesc(p.getId()).stream()
                .map(r -> new ReviewDto(r.getDecision(), r.getComment(), r.getExpert().getFullName(),
                        r.getPlaceVersion(), r.getReviewedAt()))
                .toList();
        return new PlaceAdmin(p.getId(), p.getSlug(), p.getStatus(), p.getVersion(), p.getAuthor().getId(),
                p.getAuthor().getFullName(), p.getCategory(), p.getEra(), p.getLatitude(), p.getLongitude(),
                p.getGeofenceRadiusM(), p.getVisitMin(),
                p.getTranslations().stream()
                        .map(t -> new TranslationDto(t.getLang(), t.getTitle(), t.getSummary(), t.getBody())).toList(),
                p.getSources().stream().map(PlaceService::sourceDto).toList(),
                history, p.getUpdatedAt());
    }
}
