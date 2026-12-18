package com.akilligezi.bench;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;

import java.io.PrintWriter;
import java.net.URI;
import java.net.http.*;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.Supplier;

@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"spring.datasource.url=jdbc:h2:mem:latbench;DB_CLOSE_DELAY=-1", "app.booking.expire-check-ms=600000",
                "logging.level.root=WARN"})
class LatencyBenchmarkTest {
    @LocalServerPort int port;
    @Autowired ObjectMapper om;
    final HttpClient http = HttpClient.newHttpClient();

    String base() { return "http://localhost:" + port + "/api/v1"; }

    HttpResponse<String> send(String method, String path, String body, String token) throws Exception {
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create(base() + path)).header("Content-Type", "application/json");
        if (token != null) b.header("Authorization", "Bearer " + token);
        b.method(method, body == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(body));
        return http.send(b.build(), HttpResponse.BodyHandlers.ofString());
    }

    String login(String email) throws Exception {
        return om.readTree(send("POST", "/auth/login", "{\"email\":\"" + email + "\",\"password\":\"Demo1234!\"}", null).body()).get("token").asText();
    }

    interface Call { HttpResponse<String> run() throws Exception; }

    double[] measure(Call c, int warm, int n, Call after) throws Exception {
        for (int i = 0; i < warm; i++) { c.run(); if (after != null) after.run(); }
        double[] v = new double[n];
        for (int i = 0; i < n; i++) {
            long t0 = System.nanoTime();
            HttpResponse<String> r = c.run();
            v[i] = (System.nanoTime() - t0) / 1e6;
            if (r.statusCode() >= 400) throw new IllegalStateException(r.statusCode() + " " + r.body());
            lastBody = r.body();
            if (after != null) after.run();
        }
        return v;
    }
    String lastBody;

    static String stats(double[] v) {
        double[] s = v.clone(); Arrays.sort(s);
        double mean = Arrays.stream(s).average().orElse(0);
        double sd = Math.sqrt(Arrays.stream(s).map(x -> (x - mean) * (x - mean)).sum() / (s.length - 1));
        return String.format(Locale.ROOT, "%d,%.2f,%.2f,%.2f,%.2f,%.2f,%.2f", s.length, mean, sd, s[s.length / 2],
                s[(int) Math.ceil(0.95 * s.length) - 1], s[(int) Math.ceil(0.99 * s.length) - 1], s[s.length - 1]);
    }

    @Test
    void latency() throws Exception {
        String tok = login("turist2@demo.com");
        JsonNode tours = om.readTree(send("GET", "/tours", null, null).body());
        long tourId = tours.get(0).get("id").asLong();
        JsonNode detail = om.readTree(send("GET", "/tours/" + tourId, null, null).body());
        long sessionId = detail.get("sessions").get(0).get("id").asLong();
        long placeId = om.readTree(send("GET", "/places", null, null).body()).get(0).get("id").asLong();
        Path out = Paths.get(benchDir(), "latency.csv");
        int W = 50, N = 300;
        try (PrintWriter w = new PrintWriter(Files.newBufferedWriter(out))) {
            w.println("endpoint,n,mean_ms,sd_ms,p50_ms,p95_ms,p99_ms,max_ms");
            Map<String, Call> reads = new LinkedHashMap<>();
            reads.put("GET /places/nearby?k=8", () -> send("GET", "/places/nearby?lat=41.0058&lng=28.9768&k=8&lang=en", null, null));
            reads.put("GET /places", () -> send("GET", "/places?lang=tr", null, null));
            reads.put("GET /places/{id}", () -> send("GET", "/places/" + placeId + "?lang=en", null, null));
            reads.put("GET /tours", () -> send("GET", "/tours?lang=tr", null, null));
            reads.put("GET /tours?q=saray", () -> send("GET", "/tours?q=saray&lang=tr", null, null));
            reads.put("GET /tours/{id}", () -> send("GET", "/tours/" + tourId + "?lang=tr", null, null));
            reads.put("GET /bookings/mine", () -> send("GET", "/bookings/mine", null, tok));
            for (int m : new int[]{60, 180, 360})
                reads.put("POST /routes/generate (" + m + " dk)", () -> send("POST", "/routes/generate",
                        "{\"lat\":41.0058,\"lng\":28.9768,\"minutes\":" + m + ",\"categories\":[],\"lang\":\"tr\",\"save\":false}", tok));
            for (var e : reads.entrySet()) w.println(e.getKey() + "," + stats(measure(e.getValue(), W, N, null)));
            // Yazma: rezervasyon oluştur (ölçülür), ardından iptal et (ölçülmez) ki koltuk serbest kalsın
            final String[] bid = new String[1];
            double[] create = measure(() -> { var r = send("POST", "/bookings", "{\"sessionId\":" + sessionId + ",\"participants\":1}", tok);
                bid[0] = om.readTree(r.body()).get("id").asText(); return r; }, W, N,
                    () -> send("POST", "/bookings/" + bid[0] + "/cancel", null, tok));
            w.println("POST /bookings," + stats(create));
            double[] login = measure(() -> send("POST", "/auth/login", "{\"email\":\"turist2@demo.com\",\"password\":\"Demo1234!\"}", null), 10, 100, null);
            w.println("POST /auth/login (BCrypt)," + stats(login));
        }
        // Eşzamanlı yük: 20 istemci, GET /tours, her biri 100 istek
        Path out2 = Paths.get(benchDir(), "load.csv");
        try (PrintWriter w = new PrintWriter(Files.newBufferedWriter(out2))) {
            w.println("endpoint,clients,requests,errors,throughput_rps,mean_ms,sd_ms,p50_ms,p95_ms,p99_ms,max_ms");
            for (String ep : List.of("/tours?lang=tr", "/places/nearby?lat=41.0058&lng=28.9768&k=8&lang=en"))
            for (int clients : new int[]{1, 10, 20, 50}) {
                int per = 100;
                ExecutorService pool = Executors.newFixedThreadPool(clients);
                List<Future<double[]>> fs = new ArrayList<>();
                int[] errors = {0};
                long t0 = System.nanoTime();
                for (int c = 0; c < clients; c++) fs.add(pool.submit(() -> { double[] v = new double[per];
                    for (int i = 0; i < per; i++) { long a = System.nanoTime(); var r = send("GET", ep, null, null);
                        v[i] = (System.nanoTime() - a) / 1e6; if (r.statusCode() != 200) synchronized (errors) { errors[0]++; } } return v; }));
                List<Double> all = new ArrayList<>();
                for (var f : fs) for (double d : f.get()) all.add(d);
                double sec = (System.nanoTime() - t0) / 1e9;
                pool.shutdown();
                double[] arr = all.stream().mapToDouble(Double::doubleValue).toArray();
                String s = stats(arr);
                w.printf(Locale.ROOT, "GET %s,%d,%d,%d,%.1f,%s%n", ep.split("\\?")[0], clients, arr.length, errors[0], arr.length / sec, s.substring(s.indexOf(',') + 1));
            }
        }
    }

    static String benchDir() throws java.io.IOException {
        Path p = Paths.get(System.getProperty("bench.out", "target/bench-results"));
        Files.createDirectories(p);
        return p.toString();
    }
}
