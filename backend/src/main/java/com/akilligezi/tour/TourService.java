package com.akilligezi.tour;

import com.akilligezi.auth.AuthService;
import com.akilligezi.common.ApiException;
import com.akilligezi.domain.*;
import com.akilligezi.domain.Enums.BookingStatus;
import com.akilligezi.domain.Enums.PlaceStatus;
import com.akilligezi.domain.Enums.Role;
import com.akilligezi.domain.Enums.TourStatus;
import com.akilligezi.repo.*;
import com.akilligezi.tour.TourDtos.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

@Service
public class TourService {

    private static final Locale TR = Locale.forLanguageTag("tr");

    private final TourRepository tours;
    private final TourSessionRepository sessions;
    private final AgencyRepository agencies;
    private final GuideRepository guides;
    private final PlaceRepository places;
    private final ReviewRepository reviews;
    private final BookingRepository bookings;
    private final AuthService auth;

    public TourService(TourRepository tours, TourSessionRepository sessions, AgencyRepository agencies,
                       GuideRepository guides, PlaceRepository places, ReviewRepository reviews,
                       BookingRepository bookings, AuthService auth) {
        this.tours = tours;
        this.sessions = sessions;
        this.agencies = agencies;
        this.guides = guides;
        this.places = places;
        this.reviews = reviews;
        this.bookings = bookings;
        this.auth = auth;
    }

    // ================================================================== herkese açık

    /** Yalnızca yayında olan ve lisansı doğrulanmış acentalara ait turlar listelenir. */
    @Transactional(readOnly = true)
    public List<TourSummary> search(String q, String tourLang, LocalDate date, String contentLang) {
        String needle = q == null ? "" : q.trim().toLowerCase(TR);
        LocalDateTime now = LocalDateTime.now();
        List<TourSummary> out = new ArrayList<>();
        for (Tour t : tours.findByStatusOrderByIdAsc(TourStatus.PUBLISHED)) {
            if (!t.getAgency().isVerified()) {
                continue;
            }
            if (!needle.isEmpty() && !(t.getTitle().toLowerCase(TR).contains(needle)
                    || t.getDescription().toLowerCase(TR).contains(needle))) {
                continue;
            }
            if (tourLang != null && !tourLang.isBlank() && !t.languageList().contains(tourLang)) {
                continue;
            }
            List<TourSession> upcoming = upcomingSessions(t.getId(), now);
            if (date != null && upcoming.stream().noneMatch(s -> s.getStartAt().toLocalDate().equals(date) && s.seatsLeft() > 0)) {
                continue;
            }
            out.add(summary(t, upcoming));
        }
        return out;
    }

    @Transactional(readOnly = true)
    public TourDetail detail(Long id, String contentLang) {
        Tour t = tours.findById(id)
                .filter(x -> x.getStatus() == TourStatus.PUBLISHED && x.getAgency().isVerified())
                .orElseThrow(() -> ApiException.notFound("Tur"));
        List<Review> rs = reviews.findByBookingSessionTourIdOrderByCreatedAtDesc(t.getId());
        Agency a = t.getAgency();
        return new TourDetail(t.getId(), t.getTitle(), t.getDescription(), t.getCity(), a.getId(), a.getName(),
                a.isVerified(), a.getTursabLicenseNo(), t.getBasePrice(), t.getCurrency(), t.getDurationMin(),
                t.languageList(), placeDtos(t, contentLang),
                upcomingSessions(t.getId(), LocalDateTime.now()).stream().map(TourService::sessionDto).toList(),
                avg(rs), rs.size(),
                rs.stream().limit(20).map(r -> new ReviewDto(r.getRating(), r.getComment(),
                        r.getBooking().getUser().getFullName(), r.getBooking().getUser().getCountryCode(),
                        r.getCreatedAt())).toList(),
                coverEra(t), coverCategory(t));
    }

    // ================================================================== acenta

    @Transactional(readOnly = true)
    public AgencyInfo agencyInfo(Long userId) {
        Agency a = agencyOf(userId);
        return new AgencyInfo(a.getId(), a.getName(), a.getTursabLicenseNo(), a.isVerified(), a.getVerifiedAt(),
                guides.findByAgencyIdOrderByIdAsc(a.getId()).stream().map(TourService::guideDto).toList());
    }

    @Transactional(readOnly = true)
    public List<TourAdmin> myTours(Long userId) {
        Agency a = agencyOf(userId);
        return tours.findByAgencyIdOrderByIdDesc(a.getId()).stream().map(this::admin).toList();
    }

    @Transactional
    public TourAdmin create(Long userId, TourUpsert r) {
        Agency a = agencyOf(userId);
        Tour t = new Tour(a, r.title().trim(), r.description().trim(), r.basePrice(), r.durationMin(),
                String.join(",", r.languages()));
        apply(t, r);
        return admin(tours.save(t));
    }

    @Transactional
    public TourAdmin update(Long userId, Long tourId, TourUpsert r) {
        Tour t = ownTour(userId, tourId);
        t.setTitle(r.title().trim());
        t.setDescription(r.description().trim());
        t.setBasePrice(r.basePrice());
        t.setDurationMin(r.durationMin());
        t.setLanguages(String.join(",", r.languages()));
        apply(t, r);
        return admin(t);
    }

    /** Yayın kuralları: acenta doğrulanmış, en az bir mekân var ve tüm mekânlar uzman onaylı. */
    @Transactional
    public TourAdmin publish(Long userId, Long tourId) {
        Tour t = ownTour(userId, tourId);
        if (!t.getAgency().isVerified()) {
            throw ApiException.conflict("AGENCY_NOT_VERIFIED", "Acentanızın lisansı henüz yönetici tarafından doğrulanmadı");
        }
        if (t.getPlaces().isEmpty()) {
            throw ApiException.badRequest("NO_PLACES", "Turda en az bir mekân olmalı");
        }
        boolean allPublished = t.getPlaces().stream().allMatch(tp -> tp.getPlace().getStatus() == PlaceStatus.PUBLISHED);
        if (!allPublished) {
            throw ApiException.conflict("PLACE_NOT_PUBLISHED", "Turdaki tüm mekânlar uzman onaylı olmalı");
        }
        t.setStatus(TourStatus.PUBLISHED);
        return admin(t);
    }

    @Transactional
    public TourAdmin unpublish(Long userId, Long tourId) {
        Tour t = ownTour(userId, tourId);
        t.setStatus(TourStatus.DRAFT);
        return admin(t);
    }

    @Transactional(readOnly = true)
    public List<SessionAdmin> tourSessions(Long userId, Long tourId) {
        Tour t = ownTour(userId, tourId);
        return sessions.findByTourIdOrderByStartAtAsc(t.getId()).stream().map(this::sessionAdmin).toList();
    }

    @Transactional
    public SessionAdmin createSession(Long userId, Long tourId, SessionCreate r) {
        Tour t = ownTour(userId, tourId);
        Guide g = null;
        if (r.guideId() != null) {
            g = guides.findById(r.guideId())
                    .filter(x -> x.getAgency() != null && x.getAgency().getId().equals(t.getAgency().getId()))
                    .orElseThrow(() -> ApiException.badRequest("BAD_GUIDE", "Rehber bu acentaya ait değil"));
            if (!g.isVerified()) {
                throw ApiException.conflict("GUIDE_NOT_VERIFIED", "Rehberin lisansı henüz doğrulanmadı");
            }
        }
        return sessionAdmin(sessions.save(new TourSession(t, g, r.startAt(), r.capacity())));
    }

    @Transactional(readOnly = true)
    public List<SessionBooking> sessionBookings(Long userId, Long sessionId) {
        TourSession s = sessions.findById(sessionId).orElseThrow(() -> ApiException.notFound("Seans"));
        requireOwner(userId, s.getTour());
        return bookings.findBySessionIdOrderByIdAsc(s.getId()).stream()
                .map(b -> new SessionBooking(b.getId(), b.code(), b.getUser().getFullName(), b.getUser().getCountryCode(),
                        b.getParticipants(), b.getStatus(), b.getTotalAmount(), b.getCurrency()))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<GuideDto> agencyGuides(Long userId) {
        return guides.findByAgencyIdOrderByIdAsc(agencyOf(userId).getId()).stream().map(TourService::guideDto).toList();
    }

    /** Acenta kendi rehberini ekler; rehber lisansı yönetici tarafından doğrulanır. */
    @Transactional
    public GuideDto createGuide(Long userId, GuideCreate r) {
        Agency a = agencyOf(userId);
        User u = auth.createUser(r.email(), r.password(), r.fullName(), Role.GUIDE);
        return guideDto(guides.save(new Guide(u, a, r.licenseNo().trim(), String.join(",", r.languages()))));
    }

    // ================================================================== rehber

    @Transactional(readOnly = true)
    public List<SessionAdmin> guideSessions(Long userId) {
        Guide g = guides.findByUserId(userId).orElseThrow(() -> ApiException.notFound("Rehber kaydı"));
        return sessions.findByGuideIdOrderByStartAtAsc(g.getId()).stream().map(this::sessionAdmin).toList();
    }

    // ================================================================== yardımcılar

    Agency agencyOf(Long userId) {
        return agencies.findByOwnerId(userId).orElseThrow(() -> ApiException.forbidden("Bu kullanıcıya bağlı acenta yok"));
    }

    private Tour ownTour(Long userId, Long tourId) {
        Tour t = tours.findById(tourId).orElseThrow(() -> ApiException.notFound("Tur"));
        requireOwner(userId, t);
        return t;
    }

    private void requireOwner(Long userId, Tour t) {
        if (!t.getAgency().getOwner().getId().equals(userId)) {
            throw ApiException.forbidden("Bu tur sizin acentanıza ait değil");
        }
    }

    private void apply(Tour t, TourUpsert r) {
        t.setCity(r.city().trim());
        t.setCurrency(r.currency());
        List<Place> ordered = new ArrayList<>();
        for (Long pid : r.placeIds()) {
            ordered.add(places.findById(pid).orElseThrow(() -> ApiException.badRequest("BAD_PLACE", "Mekân yok: " + pid)));
        }
        if (t.getId() != null) {
            // Mevcut sıralama silinip yeniden yazılırken (tour_id, seq) tekilliği çakışmasın diye önce silme flush edilir.
            t.getPlaces().clear();
            tours.saveAndFlush(t);
        }
        t.setPlaceSequence(ordered);
    }

    private List<TourSession> upcomingSessions(Long tourId, LocalDateTime now) {
        return sessions.findByTourIdAndStartAtAfterOrderByStartAtAsc(tourId, now).stream()
                .filter(s -> s.getCompletedAt() == null).toList();
    }

    private TourSummary summary(Tour t, List<TourSession> upcoming) {
        List<Review> rs = reviews.findByBookingSessionTourIdOrderByCreatedAtDesc(t.getId());
        LocalDateTime next = upcoming.stream().filter(s -> s.seatsLeft() > 0).map(TourSession::getStartAt)
                .findFirst().orElse(null);
        Agency a = t.getAgency();
        return new TourSummary(t.getId(), t.getTitle(), t.getCity(), a.getId(), a.getName(), a.isVerified(),
                t.getBasePrice(), t.getCurrency(), t.getDurationMin(), t.languageList(), t.getPlaces().size(),
                avg(rs), rs.size(), next, coverEra(t), coverCategory(t));
    }

    /** Arayüzdeki kapak görseli turun ilk mekânının dönemine göre renklendirilir. */
    private static String coverEra(Tour t) {
        return t.getPlaces().isEmpty() ? null : t.getPlaces().get(0).getPlace().getEra();
    }

    private static String coverCategory(Tour t) {
        return t.getPlaces().isEmpty() ? null : t.getPlaces().get(0).getPlace().getCategory();
    }

    private static Double avg(List<Review> rs) {
        if (rs.isEmpty()) {
            return null;
        }
        double v = rs.stream().mapToInt(Review::getRating).average().orElse(0);
        return Math.round(v * 10) / 10.0;
    }

    private static List<TourPlaceDto> placeDtos(Tour t, String lang) {
        return t.getPlaces().stream().map(tp -> {
            Place p = tp.getPlace();
            PlaceTranslation tr = p.translation(lang);
            return new TourPlaceDto(tp.getSeq(), p.getId(), tr == null ? p.getSlug() : tr.getTitle(), p.getCategory(), p.getEra());
        }).toList();
    }

    private static SessionDto sessionDto(TourSession s) {
        Guide g = s.getGuide();
        return new SessionDto(s.getId(), s.getStartAt(), s.getCapacity(), s.seatsLeft(),
                g == null ? null : g.getUser().getFullName(), g != null && g.isVerified(),
                g == null ? List.of() : g.languageList());
    }

    static GuideDto guideDto(Guide g) {
        return new GuideDto(g.getId(), g.getUser().getFullName(), g.getUser().getEmail(), g.getLicenseNo(),
                g.languageList(), g.isVerified(), g.getAgency() == null ? null : g.getAgency().getName());
    }

    private TourAdmin admin(Tour t) {
        int count = t.getId() == null ? 0 : sessions.findByTourIdOrderByStartAtAsc(t.getId()).size();
        return new TourAdmin(t.getId(), t.getTitle(), t.getDescription(), t.getCity(), t.getBasePrice(), t.getCurrency(),
                t.getDurationMin(), t.languageList(), t.getStatus(), placeDtos(t, "tr"), count);
    }

    SessionAdmin sessionAdmin(TourSession s) {
        int confirmed = bookings.findBySessionIdAndStatus(s.getId(), BookingStatus.CONFIRMED).stream()
                .mapToInt(Booking::getParticipants).sum();
        boolean completed = s.getCompletedAt() != null;
        return new SessionAdmin(s.getId(), s.getTour().getId(), s.getTour().getTitle(), s.getStartAt(), s.getCapacity(),
                s.getSeatsReserved(), s.getGuide() == null ? null : s.getGuide().getId(),
                s.getGuide() == null ? null : s.getGuide().getUser().getFullName(), confirmed, completed,
                !completed && !s.getStartAt().isAfter(LocalDateTime.now()));
    }
}
