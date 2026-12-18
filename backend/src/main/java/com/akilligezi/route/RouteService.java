package com.akilligezi.route;

import com.akilligezi.common.ApiException;
import com.akilligezi.common.Geo;
import com.akilligezi.domain.Enums.PlaceStatus;
import com.akilligezi.domain.Place;
import com.akilligezi.domain.PlaceTranslation;
import com.akilligezi.domain.Route;
import com.akilligezi.domain.RouteStop;
import com.akilligezi.repo.PlaceRepository;
import com.akilligezi.repo.RouteRepository;
import com.akilligezi.repo.UserRepository;
import com.akilligezi.route.RouteDtos.*;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

/**
 * UC-06 rota motoru. Seçim ve sıralama deterministiktir:
 * 1) aday seçimi: yayında, kategori filtresine uyan, yarıçap içindeki mekânlar
 * 2) sıralama: en yakın komşu sezgiseli, süre bütçesine sığdırma
 * 3) iyileştirme: 2-opt (başlangıç noktası sabit, açık yol)
 * 4) anlatım: NarrationService (şu an şablon; LLM ileride yalnızca bu adıma eklenir)
 */
@Service
public class RouteService {

    private final PlaceRepository places;
    private final RouteRepository routes;
    private final UserRepository users;
    private final NarrationService narration;
    private final ObjectMapper json;
    private final int maxRadiusM;
    private final double walkSpeed;
    private final double detour;

    public RouteService(PlaceRepository places, RouteRepository routes, UserRepository users,
                        NarrationService narration, ObjectMapper json,
                        @Value("${app.route.max-radius-m}") int maxRadiusM,
                        @Value("${app.route.walk-speed-m-per-min}") double walkSpeed,
                        @Value("${app.route.detour-factor}") double detour) {
        this.places = places;
        this.routes = routes;
        this.users = users;
        this.narration = narration;
        this.json = json;
        this.maxRadiusM = maxRadiusM;
        this.walkSpeed = walkSpeed;
        this.detour = detour;
    }

    @Transactional
    public RouteDto generate(Long userId, GenerateRequest r) {
        String lang = r.lang() == null ? "tr" : r.lang();
        Set<String> cats = new HashSet<>();
        if (r.categories() != null) {
            r.categories().forEach(c -> cats.add(c.toUpperCase(Locale.ROOT)));
        }

        // 1) Aday seçimi
        List<Place> candidates = places.findByStatusOrderByIdAsc(PlaceStatus.PUBLISHED).stream()
                .filter(p -> cats.isEmpty() || cats.contains(p.getCategory()))
                .filter(p -> Geo.distanceM(r.lat(), r.lng(), p.getLatitude(), p.getLongitude()) <= maxRadiusM)
                .toList();

        // 2) En yakın komşu + süre bütçesi
        List<Place> order = new ArrayList<>();
        Set<Place> remaining = new LinkedHashSet<>(candidates);
        double curLat = r.lat(), curLng = r.lng();
        int used = 0;
        while (!remaining.isEmpty()) {
            Place best = null;
            int bestWalk = Integer.MAX_VALUE;
            for (Place p : remaining) {
                int w = walkMin(curLat, curLng, p.getLatitude(), p.getLongitude());
                if (w < bestWalk) {
                    bestWalk = w;
                    best = p;
                }
            }
            remaining.remove(best);
            if (used + bestWalk + best.getVisitMin() <= r.minutes()) {
                order.add(best);
                used += bestWalk + best.getVisitMin();
                curLat = best.getLatitude();
                curLng = best.getLongitude();
            }
        }

        // 3) 2-opt: yürüme süresini azaltan ters çevirmeleri uygula. Dakika yuvarlaması yüzünden
        // bütçe aşılırsa sezgisel sıraya geri dönülür.
        List<Place> greedy = new ArrayList<>(order);
        twoOpt(order, r.lat(), r.lng());
        if (totalMin(order, r.lat(), r.lng()) > r.minutes()) {
            order = greedy;
        }

        // Sonuç ve anlatım
        List<StopDto> stops = new ArrayList<>();
        Map<Long, String> summaries = new HashMap<>();
        double pLat = r.lat(), pLng = r.lng();
        int walkTotal = 0, visitTotal = 0;
        for (int i = 0; i < order.size(); i++) {
            Place p = order.get(i);
            PlaceTranslation t = p.translation(lang);
            int w = walkMin(pLat, pLng, p.getLatitude(), p.getLongitude());
            stops.add(new StopDto(i + 1, p.getId(), t.getTitle(), p.getCategory(), p.getEra(), p.getLatitude(),
                    p.getLongitude(), w, p.getVisitMin()));
            summaries.put(p.getId(), t.getSummary());
            walkTotal += w;
            visitTotal += p.getVisitMin();
            pLat = p.getLatitude();
            pLng = p.getLongitude();
        }
        String text = narration.narrate(stops, summaries, lang);
        String name = (r.name() == null || r.name().isBlank())
                ? ("en".equals(lang) ? "My route" : "Rotam") + " (" + r.minutes() + " dk)"
                : r.name().trim();

        Long id = null;
        java.time.LocalDateTime createdAt = null;
        if (r.save()) {
            if (stops.isEmpty()) {
                throw ApiException.badRequest("EMPTY_ROUTE", "Boş rota kaydedilemez");
            }
            Route route = new Route(users.getReferenceById(userId), name, paramsJson(r, cats), walkTotal + visitTotal, text);
            for (int i = 0; i < order.size(); i++) {
                route.addStop(i + 1, order.get(i), stops.get(i).walkMinFromPrev(), stops.get(i).visitMin());
            }
            route = routes.save(route);
            id = route.getId();
            createdAt = route.getCreatedAt();
        }
        return new RouteDto(id, name, walkTotal + visitTotal, walkTotal, visitTotal, stops, text, narration.source(), createdAt);
    }

    @Transactional(readOnly = true)
    public List<RouteSummary> mine(Long userId) {
        return routes.findByUserIdOrderByCreatedAtDesc(userId).stream()
                .map(x -> new RouteSummary(x.getId(), x.getName(), x.getTotalMin(), x.getStops().size(), x.getCreatedAt()))
                .toList();
    }

    @Transactional(readOnly = true)
    public RouteDto get(Long userId, Long routeId, String lang) {
        Route route = own(userId, routeId);
        List<StopDto> stops = new ArrayList<>();
        int walk = 0, visit = 0;
        for (RouteStop s : route.getStops()) {
            Place p = s.getPlace();
            PlaceTranslation t = p.translation(lang);
            stops.add(new StopDto(s.getSeq(), p.getId(), t.getTitle(), p.getCategory(), p.getEra(), p.getLatitude(),
                    p.getLongitude(), s.getWalkMinFromPrev(), s.getPlannedMin()));
            walk += s.getWalkMinFromPrev();
            visit += s.getPlannedMin();
        }
        return new RouteDto(route.getId(), route.getName(), route.getTotalMin(), walk, visit, stops,
                route.getNarration(), "TEMPLATE", route.getCreatedAt());
    }

    @Transactional
    public void delete(Long userId, Long routeId) {
        routes.delete(own(userId, routeId));
    }

    // ------------------------------------------------------------------ yardımcılar

    private Route own(Long userId, Long routeId) {
        Route route = routes.findById(routeId).orElseThrow(() -> ApiException.notFound("Rota"));
        if (!route.getUser().getId().equals(userId)) {
            throw ApiException.notFound("Rota");
        }
        return route;
    }

    int walkMin(double lat1, double lng1, double lat2, double lng2) {
        double meters = Geo.distanceM(lat1, lng1, lat2, lng2) * detour;
        return (int) Math.ceil(meters / walkSpeed);
    }

    private int totalMin(List<Place> order, double startLat, double startLng) {
        int total = 0;
        double lat = startLat, lng = startLng;
        for (Place p : order) {
            total += walkMin(lat, lng, p.getLatitude(), p.getLongitude()) + p.getVisitMin();
            lat = p.getLatitude();
            lng = p.getLongitude();
        }
        return total;
    }

    private double pathCost(List<Place> order, double startLat, double startLng) {
        double cost = 0, lat = startLat, lng = startLng;
        for (Place p : order) {
            cost += Geo.distanceM(lat, lng, p.getLatitude(), p.getLongitude());
            lat = p.getLatitude();
            lng = p.getLongitude();
        }
        return cost;
    }

    private void twoOpt(List<Place> order, double startLat, double startLng) {
        if (order.size() < 3) {
            return;
        }
        boolean improved = true;
        int guard = 0;
        while (improved && guard++ < 100) {
            improved = false;
            double best = pathCost(order, startLat, startLng);
            for (int i = 0; i < order.size() - 1; i++) {
                for (int k = i + 1; k < order.size(); k++) {
                    Collections.reverse(order.subList(i, k + 1));
                    double c = pathCost(order, startLat, startLng);
                    if (c + 1e-6 < best) {
                        best = c;
                        improved = true;
                    } else {
                        Collections.reverse(order.subList(i, k + 1));
                    }
                }
            }
        }
    }

    private String paramsJson(GenerateRequest r, Set<String> cats) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("lat", r.lat());
        m.put("lng", r.lng());
        m.put("minutes", r.minutes());
        m.put("categories", new TreeSet<>(cats));
        try {
            return json.writeValueAsString(m);
        } catch (JsonProcessingException e) {
            return "{}";
        }
    }
}
