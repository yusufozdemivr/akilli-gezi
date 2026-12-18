package com.akilligezi.bench;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.jdbc.core.JdbcTemplate;

import java.net.URI;
import java.net.http.*;
import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

/** Final rapor için iş kurallarının uçtan uca (HTTP) otomatik testleri. Uygulama koduna dokunmaz. */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT,
        properties = {"spring.datasource.url=jdbc:h2:mem:rules;DB_CLOSE_DELAY=-1", "app.booking.expire-check-ms=600000"})
@TestMethodOrder(MethodOrderer.DisplayName.class)
class BusinessRulesApiTest {
    @LocalServerPort int port;
    @Autowired ObjectMapper om;
    @Autowired JdbcTemplate jdbc;
    final HttpClient http = HttpClient.newHttpClient();

    record R(int status, JsonNode body) {}

    R call(String method, String path, String body, String token) throws Exception {
        HttpRequest.Builder b = HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/api/v1" + path))
                .header("Content-Type", "application/json");
        if (token != null) b.header("Authorization", "Bearer " + token);
        b.method(method, body == null ? HttpRequest.BodyPublishers.noBody() : HttpRequest.BodyPublishers.ofString(body));
        var r = http.send(b.build(), HttpResponse.BodyHandlers.ofString());
        return new R(r.statusCode(), r.body().isEmpty() ? null : om.readTree(r.body()));
    }

    String login(String email) throws Exception {
        return call("POST", "/auth/login", "{\"email\":\"" + email + "\",\"password\":\"Demo1234!\"}", null).body().get("token").asText();
    }

    long placeId(String slug) { return jdbc.queryForObject("select id from places where slug=?", Long.class, slug); }

    long futureSession(int capacity) {
        return jdbc.queryForObject("select s.id from tour_sessions s join tours t on t.id=s.tour_id where t.status='PUBLISHED' "
                + "and s.capacity=? and s.start_at > ? and s.seats_reserved=0 order by s.id limit 1", Long.class, capacity, LocalDateTime.now().plusDays(1));
    }

    @Test @DisplayName("O-03 Turist kaydı ve tekrar eden e-posta (FR-01)")
    void t01() throws Exception {
        String body = "{\"email\":\"yeni@test.com\",\"password\":\"Sifre1234!\",\"fullName\":\"Test Kullanıcı\",\"preferredLang\":\"en\",\"countryCode\":\"GB\"}";
        R r = call("POST", "/auth/register", body, null);
        assertEquals(201, r.status()); assertEquals("TOURIST", r.body().get("user").get("role").asText());
        assertEquals("EMAIL_TAKEN", call("POST", "/auth/register", body, null).body().get("code").asText());
    }

    @Test @DisplayName("O-04 Hatalı şifre ile giriş reddedilir (FR-03)")
    void t02() throws Exception {
        R r = call("POST", "/auth/login", "{\"email\":\"turist@demo.com\",\"password\":\"yanlis\"}", null);
        assertEquals(401, r.status()); assertEquals("BAD_CREDENTIALS", r.body().get("code").asText());
    }

    @Test @DisplayName("O-05 Yetkisiz ve yanlış rol erişimi: 401 / 403 (NFR-03)")
    void t03() throws Exception {
        assertEquals(401, call("GET", "/bookings/mine", null, null).status());
        assertEquals(403, call("POST", "/bookings", "{\"sessionId\":1,\"participants\":1}", login("uzman@demo.com")).status());
        assertEquals(403, call("GET", "/admin/stats", null, login("turist@demo.com")).status());
    }

    @Test @DisplayName("O-06 Onaysız mekân herkese açık uçta görünmez (FR-05)")
    void t04() throws Exception {
        assertEquals(404, call("GET", "/places/" + placeId("kucuk-ayasofya"), null, null).status());
        R list = call("GET", "/places", null, null);
        list.body().forEach(p -> assertNotEquals("kucuk-ayasofya", p.get("slug").asText()));
    }

    @Test @DisplayName("O-07 Yakın mekânlar mesafeye göre sıralı döner (FR-06)")
    void t05() throws Exception {
        R r = call("GET", "/places/nearby?lat=41.0058&lng=28.9768&k=5", null, null);
        assertEquals(5, r.body().size());
        double prev = -1;
        for (JsonNode p : r.body()) { assertTrue(p.get("distanceM").asDouble() >= prev); prev = p.get("distanceM").asDouble(); }
    }

    @Test @DisplayName("O-08 Çeviri yoksa Türkçe içeriğe düşülür (FR-07)")
    void t06() throws Exception {
        R r = call("GET", "/places/" + placeId("ayasofya") + "?lang=fr", null, null);
        assertEquals("tr", r.body().get("lang").asText());
        assertFalse(r.body().get("sources").isEmpty());
    }

    @Test @DisplayName("O-09 Birincil/hakemli kaynaksız içerik incelemeye gönderilemez (FR-10)")
    void t07() throws Exception {
        R r = call("POST", "/expert/places/" + placeId("kariye") + "/submit", null, login("uzman@demo.com"));
        assertEquals(400, r.status()); assertEquals("NO_SOURCE", r.body().get("code").asText());
    }

    @Test @DisplayName("O-10 Dört göz ilkesi: uzman kendi içeriğini göremez ve onaylayamaz (FR-11)")
    void t08() throws Exception {
        String author = login("uzman2@demo.com");
        R q = call("GET", "/expert/places/review-queue", null, author);
        assertTrue(q.body().isEmpty());
        R r = call("POST", "/expert/places/" + placeId("kucuk-ayasofya") + "/reviews", "{\"decision\":\"APPROVE\"}", author);
        assertEquals(403, r.status());
    }

    @Test @DisplayName("O-11 Revizyon/ret gerekçesiz yapılamaz; onay sonrası mekân yayına girer (FR-11)")
    void t09() throws Exception {
        String reviewer = login("uzman@demo.com");
        long id = placeId("kucuk-ayasofya");
        assertEquals("COMMENT_REQUIRED", call("POST", "/expert/places/" + id + "/reviews", "{\"decision\":\"REJECT\"}", reviewer).body().get("code").asText());
        assertEquals(200, call("POST", "/expert/places/" + id + "/reviews", "{\"decision\":\"APPROVE\"}", reviewer).status());
        assertEquals(200, call("GET", "/places/" + id, null, null).status());
    }

    @Test @DisplayName("O-12 Yayındaki içerik düzenlenince sürüm artar ve taslağa döner (FR-12)")
    void t10() throws Exception {
        String author = login("uzman2@demo.com");
        long id = placeId("ayasofya");
        JsonNode p = call("GET", "/expert/places/" + id, null, author).body();
        var upsert = om.createObjectNode();
        for (String f : new String[]{"slug", "category", "era", "latitude", "longitude", "geofenceRadiusM", "visitMin", "translations"}) upsert.set(f, p.get(f));
        var srcs = om.createArrayNode();
        p.get("sources").forEach(s -> { var o = om.createObjectNode(); o.set("citation", s.get("citation")); o.set("sourceType", s.get("sourceType")); srcs.add(o); });
        upsert.set("sources", srcs);
        R r = call("PUT", "/expert/places/" + id, upsert.toString(), author);
        assertEquals(200, r.status(), r.body().toString());
        assertEquals(p.get("version").asInt() + 1, r.body().get("version").asInt());
        assertEquals("DRAFT", r.body().get("status").asText());
        assertEquals(404, call("GET", "/places/" + id, null, null).status());
    }

    @Test @DisplayName("O-13 Belgesi doğrulanmamış acenta tur yayımlayamaz; doğrulama sonrası yayımlar (FR-14, FR-25)")
    void t11() throws Exception {
        String ag2 = login("acenta2@demo.com");
        long tour = call("GET", "/agency/tours", null, ag2).body().get(0).get("id").asLong();
        assertEquals("AGENCY_NOT_VERIFIED", call("POST", "/agency/tours/" + tour + "/publish", null, ag2).body().get("code").asText());
        String admin = login("admin@demo.com");
        long agencyId = jdbc.queryForObject("select id from agencies where tursab_license_no='DEMO-A-2002'", Long.class);
        assertEquals(200, call("POST", "/admin/agencies/" + agencyId + "/verify", null, admin).status());
        R pub = call("POST", "/agency/tours/" + tour + "/publish", null, ag2);
        assertEquals(200, pub.status(), String.valueOf(pub.body())); assertEquals("PUBLISHED", pub.body().get("status").asText());
    }

    @Test @DisplayName("O-14 Lisansı doğrulanmamış rehber seansa atanamaz (FR-15)")
    void t12() throws Exception {
        String ag = login("acenta@demo.com");
        long tour = call("GET", "/agency/tours", null, ag).body().get(0).get("id").asLong();
        long g2 = jdbc.queryForObject("select id from guides where license_no='DEMO-R-4004'", Long.class);
        R r = call("POST", "/agency/tours/" + tour + "/sessions", "{\"startAt\":\"" + LocalDateTime.now().plusDays(20).withNano(0) + "\",\"capacity\":10,\"guideId\":" + g2 + "}", ag);
        assertEquals("GUIDE_NOT_VERIFIED", r.body().get("code").asText());
    }

    @Test @DisplayName("O-15 Tur araması metin ve tur diline göre filtreler (FR-16)")
    void t13() throws Exception {
        call("GET", "/tours?q=topkap%C4%B1", null, null).body().forEach(t -> assertTrue(t.get("title").asText().contains("Topkapı")));
        call("GET", "/tours?tourLang=de", null, null).body().forEach(t -> assertTrue(t.get("languages").toString().contains("de")));
    }

    @Test @DisplayName("O-16 Kişi sayısı 1-10 dışında reddedilir (FR-17)")
    void t14() throws Exception {
        String tok = login("turist2@demo.com");
        assertEquals(400, call("POST", "/bookings", "{\"sessionId\":" + futureSession(15) + ",\"participants\":11}", tok).status());
        assertEquals(400, call("POST", "/bookings", "{\"sessionId\":" + futureSession(15) + ",\"participants\":0}", tok).status());
    }

    @Test @DisplayName("O-17 Başarısız ödemede rezervasyon beklemede kalır, başarılı ödemede onaylanır (FR-18)")
    void t15() throws Exception {
        String tok = login("turist2@demo.com");
        long b = call("POST", "/bookings", "{\"sessionId\":" + futureSession(12) + ",\"participants\":2}", tok).body().get("id").asLong();
        String ref1 = call("POST", "/bookings/" + b + "/checkout", null, tok).body().get("providerRef").asText();
        assertEquals("PENDING_PAYMENT", call("POST", "/payments/mock/" + ref1 + "/complete", "{\"success\":false}", tok).body().get("bookingStatus").asText());
        String ref2 = call("POST", "/bookings/" + b + "/checkout", null, tok).body().get("providerRef").asText();
        assertEquals("CONFIRMED", call("POST", "/payments/mock/" + ref2 + "/complete", "{\"success\":true}", tok).body().get("bookingStatus").asText());
    }

    @Test @DisplayName("O-18 İmzasız webhook reddedilir (FR-18, NFR-03)")
    void t16() throws Exception {
        R r = call("POST", "/payments/webhook", "{\"providerRef\":\"SEED-1\",\"status\":\"SUCCEEDED\"}", null);
        assertEquals(401, r.status());
    }

    @Test @DisplayName("O-19 Süresi dolan tutma düşürülür, koltuk serbest kalır, geç ödeme iade edilir (FR-19)")
    void t17() throws Exception {
        String tok = login("turist2@demo.com");
        long s = futureSession(10);
        long b = call("POST", "/bookings", "{\"sessionId\":" + s + ",\"participants\":3}", tok).body().get("id").asLong();
        String ref = call("POST", "/bookings/" + b + "/checkout", null, tok).body().get("providerRef").asText();
        jdbc.update("update bookings set hold_expires_at=? where id=?", LocalDateTime.now().minusMinutes(1), b);
        ctx.getBean(com.akilligezi.booking.BookingService.class).expireHolds();
        assertEquals("EXPIRED", call("GET", "/bookings/" + b, null, tok).body().get("status").asText());
        assertEquals(0, jdbc.queryForObject("select seats_reserved from tour_sessions where id=?", Integer.class, s));
        R late = call("POST", "/payments/mock/" + ref + "/complete", "{\"success\":true}", tok);
        assertEquals("REFUNDED", late.body().get("paymentStatus").asText());
    }
    @Autowired org.springframework.context.ApplicationContext ctx;

    @Test @DisplayName("O-20 Onaylı rezervasyon: 24 saatten az kala iptal reddedilir, fazlaysa iade edilir (FR-20)")
    void t18() throws Exception {
        String tok = login("turist2@demo.com");
        long s = futureSession(15);
        long b = call("POST", "/bookings", "{\"sessionId\":" + s + ",\"participants\":1}", tok).body().get("id").asLong();
        String ref = call("POST", "/bookings/" + b + "/checkout", null, tok).body().get("providerRef").asText();
        call("POST", "/payments/mock/" + ref + "/complete", "{\"success\":true}", tok);
        LocalDateTime orig = jdbc.queryForObject("select start_at from tour_sessions where id=?", LocalDateTime.class, s);
        jdbc.update("update tour_sessions set start_at=? where id=?", LocalDateTime.now().plusHours(10), s);
        assertEquals("CANCEL_WINDOW", call("POST", "/bookings/" + b + "/cancel", null, tok).body().get("code").asText());
        jdbc.update("update tour_sessions set start_at=? where id=?", orig, s);
        R r = call("POST", "/bookings/" + b + "/cancel", null, tok);
        assertEquals("REFUNDED", r.body().get("status").asText());
        assertEquals(0, jdbc.queryForObject("select seats_reserved from tour_sessions where id=?", Integer.class, s));
    }

    @Test @DisplayName("O-21 Rehber başlamamış seansı tamamlayamaz; başlamış seansı tamamlar (FR-21)")
    void t19() throws Exception {
        String g = login("rehber@demo.com");
        JsonNode list = call("GET", "/guide/sessions", null, g).body();
        long future = -1, past = -1;
        for (JsonNode s : list) { if (s.get("canComplete").asBoolean()) past = s.get("id").asLong();
            else if (!s.get("completed").asBoolean() && future < 0) future = s.get("id").asLong(); }
        assertEquals("NOT_STARTED", call("POST", "/sessions/" + future + "/complete", null, g).body().get("code").asText());
        R r = call("POST", "/sessions/" + past + "/complete", null, g);
        assertEquals(200, r.status()); assertTrue(r.body().get("completedBookings").asInt() >= 1);
        assertEquals("ALREADY_COMPLETED", call("POST", "/sessions/" + past + "/complete", null, g).body().get("code").asText());
    }

    @Test @DisplayName("O-22 Yalnızca tamamlanan rezervasyon bir kez değerlendirilebilir (FR-22)")
    void t20() throws Exception {
        String tok = login("turist@demo.com");
        JsonNode mine = call("GET", "/bookings/mine", null, tok).body();
        long completed = -1, confirmed = -1;
        for (JsonNode b : mine) { if (b.get("canReview").asBoolean()) completed = b.get("id").asLong();
            if ("CONFIRMED".equals(b.get("status").asText())) confirmed = b.get("id").asLong(); }
        assertEquals("NOT_COMPLETED", call("POST", "/bookings/" + confirmed + "/review", "{\"rating\":5}", tok).body().get("code").asText());
        assertEquals(400, call("POST", "/bookings/" + completed + "/review", "{\"rating\":6}", tok).status());
        assertEquals(200, call("POST", "/bookings/" + completed + "/review", "{\"rating\":4,\"comment\":\"İyi\"}", tok).status());
        assertEquals("ALREADY_REVIEWED", call("POST", "/bookings/" + completed + "/review", "{\"rating\":4}", tok).body().get("code").asText());
    }

    @Test @DisplayName("O-23 Rota bütçeyi aşmaz; kaydedilir, listelenir ve silinir (FR-23)")
    void t21() throws Exception {
        String tok = login("turist2@demo.com");
        for (int m : new int[]{60, 120, 240, 480}) {
            R r = call("POST", "/routes/generate", "{\"lat\":41.0058,\"lng\":28.9768,\"minutes\":" + m + ",\"categories\":[],\"lang\":\"tr\",\"save\":false}", tok);
            assertTrue(r.body().get("totalMin").asInt() <= m);
        }
        R saved = call("POST", "/routes/generate", "{\"lat\":41.0058,\"lng\":28.9768,\"minutes\":180,\"categories\":[\"RELIGIOUS\"],\"lang\":\"en\",\"save\":true}", tok);
        long id = saved.body().get("id").asLong();
        assertEquals(1, call("GET", "/routes/mine", null, tok).body().size());
        assertEquals(204, call("DELETE", "/routes/" + id, null, tok).status());
        R empty = call("POST", "/routes/generate", "{\"lat\":41.0058,\"lng\":28.9768,\"minutes\":30,\"categories\":[\"PALACE\"],\"lang\":\"tr\",\"save\":true}", tok);
        assertEquals("EMPTY_ROUTE", empty.body().get("code").asText());
    }

    @Test @DisplayName("O-24 Rota anlatımı yalnızca onaylı özetlerden oluşur (FR-24)")
    void t22() throws Exception {
        String tok = login("turist2@demo.com");
        R r = call("POST", "/routes/generate", "{\"lat\":41.0058,\"lng\":28.9768,\"minutes\":240,\"categories\":[],\"lang\":\"tr\",\"save\":false}", tok);
        assertEquals("TEMPLATE", r.body().get("narrationSource").asText());
        for (JsonNode s : r.body().get("stops")) {
            String summary = jdbc.queryForObject("select summary from place_translations where place_id=? and lang='tr'", String.class, s.get("placeId").asLong());
            assertTrue(r.body().get("narration").asText().contains(summary));
        }
    }
}
