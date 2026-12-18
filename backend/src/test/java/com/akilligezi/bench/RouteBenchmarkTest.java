package com.akilligezi.bench;

import com.akilligezi.bench.RouteAlgos.P;
import com.akilligezi.common.Geo;
import com.akilligezi.domain.Enums.PlaceStatus;
import com.akilligezi.repo.PlaceRepository;
import com.akilligezi.repo.UserRepository;
import com.akilligezi.route.RouteDtos.GenerateRequest;
import com.akilligezi.route.RouteDtos.RouteDto;
import com.akilligezi.route.RouteService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.io.PrintWriter;
import java.nio.file.*;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {"spring.datasource.url=jdbc:h2:mem:routebench;DB_CLOSE_DELAY=-1", "app.booking.expire-check-ms=600000"})
class RouteBenchmarkTest {
    @Autowired PlaceRepository places;
    @Autowired RouteService routes;
    @Autowired UserRepository users;

    static final double[][] STARTS = {{41.0058, 28.9768}, {41.0170, 28.9700}, {41.0106, 28.9640}, {41.0256, 28.9741}, {41.0422, 29.0067}};
    static final String[] START_NAMES = {"Sultanahmet", "Eminonu", "Beyazit", "Galata", "Besiktas"};
    static final int[] BUDGETS = {60, 120, 180, 240, 360, 480};
    static final String[][] CATS = {{}, {"RELIGIOUS"}, {"PALACE", "MUSEUM"}};

    @Test
    void seedScenarios() throws Exception {
        List<P> all = places.findByStatusOrderByIdAsc(PlaceStatus.PUBLISHED).stream()
                .map(p -> new P(p.getId(), p.getLatitude(), p.getLongitude(), p.getVisitMin(), p.getCategory())).toList();
        Long uid = users.findByEmailIgnoreCase("turist2@demo.com").orElseThrow().getId();
        Path out = Paths.get(benchDir(), "route_seed.csv");
        int mismatches = 0;
        try (PrintWriter w = new PrintWriter(Files.newBufferedWriter(out))) {
            w.println("start,budget,cats,candidates,nn_stops,nn_walk,sys_walk,opt_order_walk,exact_stops,exact_walk,sys_total,nn_us,sys_us,exact_us,api_stops,api_walk");
            for (int si = 0; si < STARTS.length; si++) for (int b : BUDGETS) for (String[] cs : CATS) {
                double la = STARTS[si][0], ln = STARTS[si][1];
                Set<String> cats = new HashSet<>(Arrays.asList(cs));
                List<P> cand = all.stream().filter(p -> cats.isEmpty() || cats.contains(p.cat()))
                        .filter(p -> Geo.distanceM(la, ln, p.lat(), p.lng()) <= 4000).toList();
                long t0 = System.nanoTime();
                List<P> nn = null; for (int r = 0; r < 200; r++) nn = RouteAlgos.nn(cand, la, ln, b);
                long t1 = System.nanoTime();
                List<P> sys = null; for (int r = 0; r < 200; r++) sys = RouteAlgos.system(cand, la, ln, b);
                long t2 = System.nanoTime();
                int[] ex = null; for (int r = 0; r < 5; r++) ex = RouteAlgos.exactMaxStops(cand, la, ln, b);
                long t3 = System.nanoTime();
                RouteDto api = routes.generate(uid, new GenerateRequest(la, ln, b, Arrays.asList(cs), "tr", false, null));
                int optOrder = RouteAlgos.optimalOrderWalk(sys, la, ln);
                List<Long> sysIds = sys.stream().map(P::id).toList();
                List<Long> apiIds = api.stops().stream().map(s -> s.placeId()).toList();
                if (!sysIds.equals(apiIds)) mismatches++;
                w.printf(Locale.ROOT, "%s,%d,%s,%d,%d,%d,%d,%d,%d,%d,%d,%.2f,%.2f,%.2f,%d,%d%n", START_NAMES[si], b,
                        cs.length == 0 ? "ALL" : String.join("+", cs), cand.size(), nn.size(), RouteAlgos.walkTotal(nn, la, ln),
                        RouteAlgos.walkTotal(sys, la, ln), optOrder, ex[0], ex[1],
                        RouteAlgos.walkTotal(sys, la, ln) + RouteAlgos.visitTotal(sys),
                        (t1 - t0) / 200e3, (t2 - t1) / 200e3, (t3 - t2) / 5e3, api.stops().size(), api.walkMin());
            }
        }
        System.out.println("ROUTE_SEED_MISMATCHES=" + mismatches);
        assertEquals(0, mismatches, "Harness sistem rotasıyla aynı olmalı");
    }

    @Test
    void syntheticScenarios() throws Exception {
        double cLat = 41.0086, cLng = 28.9802;
        int[] VIS = {20, 30, 45, 60, 90};
        Path out = Paths.get(benchDir(), "route_synth.csv");
        try (PrintWriter w = new PrintWriter(Files.newBufferedWriter(out))) {
            w.println("n,budget,seed,stops,nn_walk,sys_walk,opt_order_walk,exact_stops,exact_walk,nn_us,sys_us");
            for (int n : new int[]{14, 25, 50, 100, 200}) for (int b : new int[]{240, 480}) for (int seed = 1; seed <= 30; seed++) {
                Random r = new Random(seed * 1000L + n);
                List<P> cand = new ArrayList<>();
                for (int i = 0; i < n; i++) {
                    double rad = 4000 * Math.sqrt(r.nextDouble()), th = 2 * Math.PI * r.nextDouble();
                    double lat = cLat + rad * Math.cos(th) / 111_320.0, lng = cLng + rad * Math.sin(th) / (111_320.0 * Math.cos(Math.toRadians(cLat)));
                    cand.add(new P(i, lat, lng, VIS[r.nextInt(VIS.length)], "X"));
                }
                int reps = n >= 100 ? 20 : 100;
                long t0 = System.nanoTime();
                List<P> nn = null; for (int k = 0; k < reps; k++) nn = RouteAlgos.nn(cand, cLat, cLng, b);
                long t1 = System.nanoTime();
                List<P> sys = null; for (int k = 0; k < reps; k++) sys = RouteAlgos.system(cand, cLat, cLng, b);
                long t2 = System.nanoTime();
                int optOrder = sys.size() <= 16 ? RouteAlgos.optimalOrderWalk(sys, cLat, cLng) : -1;
                int[] ex = n <= 14 ? RouteAlgos.exactMaxStops(cand, cLat, cLng, b) : new int[]{-1, -1};
                w.printf(Locale.ROOT, "%d,%d,%d,%d,%d,%d,%d,%d,%d,%.2f,%.2f%n", n, b, seed, sys.size(),
                        RouteAlgos.walkTotal(nn, cLat, cLng), RouteAlgos.walkTotal(sys, cLat, cLng), optOrder, ex[0], ex[1],
                        (t1 - t0) / (reps * 1e3), (t2 - t1) / (reps * 1e3));
            }
        }
    }

    static String benchDir() throws java.io.IOException {
        Path p = Paths.get(System.getProperty("bench.out", "target/bench-results"));
        Files.createDirectories(p);
        return p.toString();
    }
}
