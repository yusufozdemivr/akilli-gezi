package com.akilligezi.seed;

import com.akilligezi.domain.*;
import com.akilligezi.domain.Enums.*;
import com.akilligezi.repo.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Veritabanı boşsa demo verisini yükler. Tüm demo hesaplarının şifresi: Demo1234!
 *
 * UYARI: Mekân metinleri ve kaynak atıfları demo amaçlıdır. Gerçek kullanımdan önce
 * projenin tarih uzmanı tarafından birincil kaynaklarla doğrulanmalıdır. TÜRSAB ve rehber
 * belge numaraları uydurmadır.
 */
@Component
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);
    public static final String DEMO_PASSWORD = "Demo1234!";

    private final UserRepository users;
    private final AgencyRepository agencies;
    private final GuideRepository guides;
    private final PlaceRepository places;
    private final ExpertReviewRepository expertReviews;
    private final TourRepository tours;
    private final TourSessionRepository sessions;
    private final BookingRepository bookings;
    private final PaymentRepository payments;
    private final ReviewRepository reviews;
    private final PasswordEncoder encoder;

    public DataSeeder(UserRepository users, AgencyRepository agencies, GuideRepository guides, PlaceRepository places,
                      ExpertReviewRepository expertReviews, TourRepository tours, TourSessionRepository sessions,
                      BookingRepository bookings, PaymentRepository payments, ReviewRepository reviews,
                      PasswordEncoder encoder) {
        this.users = users;
        this.agencies = agencies;
        this.guides = guides;
        this.places = places;
        this.expertReviews = expertReviews;
        this.tours = tours;
        this.sessions = sessions;
        this.bookings = bookings;
        this.payments = payments;
        this.reviews = reviews;
        this.encoder = encoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (users.count() > 0) {
            log.info("Veritabanı dolu, seed atlandı");
            return;
        }
        String hash = encoder.encode(DEMO_PASSWORD);

        // ---------------------------------------------------------------- kullanıcılar
        User emma = user("turist@demo.com", hash, "Emma Schmidt", Role.TOURIST, "en", "DE");
        User ahmet = user("turist2@demo.com", hash, "Ahmet Yılmaz", Role.TOURIST, "tr", "TR");
        User agencyOwner = user("acenta@demo.com", hash, "Selin Aksoy", Role.AGENCY_ADMIN, "tr", "TR");
        User agencyOwner2 = user("acenta2@demo.com", hash, "Murat Öz", Role.AGENCY_ADMIN, "tr", "TR");
        User guideUser = user("rehber@demo.com", hash, "Can Arslan", Role.GUIDE, "tr", "TR");
        User guideUser2 = user("rehber2@demo.com", hash, "Elif Şahin", Role.GUIDE, "tr", "TR");
        User expert1 = user("uzman@demo.com", hash, "Ayşe Demir (Tarih Uzmanı)", Role.EXPERT, "tr", "TR");
        User expert2 = user("uzman2@demo.com", hash, "Mehmet Kaya (Sanat Tarihçisi)", Role.EXPERT, "tr", "TR");
        user("admin@demo.com", hash, "Sistem Yöneticisi", Role.ADMIN, "tr", "TR");

        // ---------------------------------------------------------------- acenta ve rehberler
        Agency agency = new Agency("Bosphorus Heritage Tours", "DEMO-A-1001", agencyOwner);
        agency.setVerifiedAt(LocalDateTime.now().minusMonths(3));
        agencies.save(agency);
        Agency agency2 = agencies.save(new Agency("Anadolu Kültür Turizm", "DEMO-A-2002", agencyOwner2)); // doğrulanmamış

        Guide guide = new Guide(guideUser, agency, "DEMO-R-3003", "tr,en,de");
        guide.setVerifiedAt(LocalDateTime.now().minusMonths(2));
        guides.save(guide);
        guides.save(new Guide(guideUser2, agency, "DEMO-R-4004", "tr,en")); // doğrulanmamış

        // ---------------------------------------------------------------- mekânlar
        Map<String, Place> p = new HashMap<>();
        seedPlaces(p, expert1, expert2);

        // ---------------------------------------------------------------- turlar
        Tour t1 = tour(agency, "Sultanahmet: Bizans'tan Osmanlı'ya Yarım Gün",
                "Hipodrom'dan başlayıp Ayasofya, Yerebatan Sarnıcı ve Sultanahmet Camii ile biten, tarihî yarımadanın "
                        + "çekirdeğini dört saatte gezen yürüyüş turu. Müze giriş ücretleri fiyata dahil değildir.",
                "1500.00", 240, "tr,en,de", p, "hipodrom", "ayasofya", "yerebatan-sarnici", "sultanahmet-camii");
        Tour t2 = tour(agency, "Topkapı Sarayı ve Arkeoloji Müzeleri",
                "Osmanlı sarayının avlularını ve hazine dairesini, ardından İstanbul Arkeoloji Müzeleri'ni kapsayan "
                        + "rehberli müze turu.",
                "1800.00", 210, "en,de", p, "topkapi-sarayi", "arkeoloji-muzeleri");
        Tour t3 = tour(agency, "Süleymaniye ve Tarihî Çarşılar",
                "Mimar Sinan'ın Süleymaniye ve Rüstem Paşa camileri ile Mısır Çarşısı ve Kapalıçarşı'yı birleştiren "
                        + "mimari ve ticaret tarihi turu.",
                "1300.00", 210, "tr,en", p, "suleymaniye-camii", "rustem-pasa-camii", "misir-carsisi", "kapalicarsi");
        Tour t4 = tour(agency, "Galata'dan Dolmabahçe'ye",
                "Ceneviz döneminden kalan Galata Kulesi'nden Osmanlı'nın son dönem sarayı Dolmabahçe'ye uzanan tur.",
                "1400.00", 180, "en", p, "galata-kulesi", "dolmabahce-sarayi");
        // Doğrulanmamış acentanın taslak turu: yayınlanamaz
        Tour t5 = tour(agency2, "Boğaz'da Osmanlı Sarayları", "Dolmabahçe Sarayı odaklı yarım gün turu.",
                "1600.00", 150, "tr", p, "dolmabahce-sarayi");
        for (Tour t : List.of(t1, t2, t3, t4)) {
            t.setStatus(TourStatus.PUBLISHED);
        }
        tours.saveAll(List.of(t1, t2, t3, t4, t5));

        // ---------------------------------------------------------------- gelecek seanslar
        LocalDate today = LocalDate.now();
        TourSession t2First = null;
        for (int d : new int[]{2, 4, 7}) {
            sessions.save(new TourSession(t1, guide, today.plusDays(d).atTime(9, 30), 15));
            TourSession s2 = sessions.save(new TourSession(t2, null, today.plusDays(d).atTime(10, 0), 12));
            if (t2First == null) {
                t2First = s2;
            }
            sessions.save(new TourSession(t3, guide, today.plusDays(d + 1).atTime(9, 30), 15));
            sessions.save(new TourSession(t4, null, today.plusDays(d).atTime(14, 0), 10));
        }

        // ---------------------------------------------------------------- geçmiş seanslar ve rezervasyonlar
        // A) 3 gün önce tamamlanmış seans: Emma değerlendirme yapabilir, Ahmet yapmış.
        TourSession pastA = new TourSession(t1, guide, today.minusDays(3).atTime(9, 30), 15);
        pastA.setCompletedAt(today.minusDays(3).atTime(LocalTime.of(13, 45)));
        pastA.setSeatsReserved(5);
        sessions.save(pastA);
        bookingWithPayment(emma, pastA, 2, BookingStatus.COMPLETED, "SEED-1");
        Booking ahmetPast = bookingWithPayment(ahmet, pastA, 3, BookingStatus.COMPLETED, "SEED-2");
        reviews.save(new Review(ahmetPast, 5,
                "Rehberimiz kaynak göstererek anlattı, Yerebatan bölümü özellikle iyiydi."));

        // B) Dün yapılmış ama henüz tamamlanmamış seans: rehber/acenta panelden tamamlayabilir (UC-09).
        TourSession pastB = new TourSession(t3, guide, today.minusDays(1).atTime(9, 30), 15);
        pastB.setSeatsReserved(2);
        sessions.save(pastB);
        bookingWithPayment(emma, pastB, 2, BookingStatus.CONFIRMED, "SEED-3");

        // C) Gelecekteki onaylı rezervasyon: iptal penceresi içinde, iade ile iptal edilebilir.
        t2First.setSeatsReserved(1);
        bookingWithPayment(emma, t2First, 1, BookingStatus.CONFIRMED, "SEED-4");

        log.info("Demo verisi yüklendi: {} kullanıcı, {} mekân, {} tur. Şifre: {}",
                users.count(), places.count(), tours.count(), DEMO_PASSWORD);
    }

    // ==================================================================== mekân içerikleri

    private void seedPlaces(Map<String, Place> out, User reviewer, User author) {
        String tdv = "TDV İslâm Ansiklopedisi";
        String unesco = "UNESCO World Heritage Centre, \"Historic Areas of Istanbul\" (Ref. 356)";
        String unescoUrl = "https://whc.unesco.org/en/list/356";

        published(out, reviewer, author, "ayasofya", "RELIGIOUS", "BYZANTINE", 41.0086, 28.9802, 200, 45,
                "Ayasofya",
                "I. Justinianus döneminde 532–537 yıllarında inşa edilen kubbeli bazilika; 1453'ten sonra camiye dönüştürüldü.",
                "Bugünkü yapı, Nika Ayaklanması'nda yanan önceki kilisenin yerine Trallesli Anthemios ve Miletli İsidoros "
                        + "tarafından inşa edildi ve 537'de açıldı. Yaklaşık dokuz yüzyıl boyunca Doğu Roma'nın en önemli "
                        + "kilisesiydi. 1453'te İstanbul'un fethinin ardından camiye dönüştürüldü; minareler ve diğer ekler "
                        + "sonraki yüzyıllarda yapıldı. 1934'te müzeye dönüştürülmesine karar verildi, 2020'de yeniden cami "
                        + "olarak ibadete açıldı.",
                "Hagia Sophia",
                "A domed basilica built in 532–537 under Justinian I; converted into a mosque after 1453.",
                "The present building replaced an earlier church burned during the Nika riots. It was designed by "
                        + "Anthemius of Tralles and Isidore of Miletus and inaugurated in 537. For roughly nine centuries it "
                        + "was the principal church of the Eastern Roman Empire. After the conquest of 1453 it became a "
                        + "mosque; the minarets and other additions date from later centuries. It was turned into a museum "
                        + "by a 1934 decision and reopened as a mosque in 2020.",
                new Object[][]{{tdv + ", \"Ayasofya Camii\" maddesi", SourceType.PEER_REVIEWED, null},
                        {unesco, SourceType.INSTITUTIONAL, unescoUrl}});

        published(out, reviewer, author, "sultanahmet-camii", "RELIGIOUS", "OTTOMAN", 41.0054, 28.9768, 180, 30,
                "Sultanahmet Camii",
                "I. Ahmed için Mimar Sedefkâr Mehmed Ağa'nın 1609–1617 yıllarında inşa ettiği, altı minareli cami.",
                "Hipodrom'un güneydoğusunda, Bizans Büyük Sarayı'nın bulunduğu alanın bir bölümüne yapıldı. İç mekândaki "
                        + "İznik çinileri nedeniyle yabancı ziyaretçiler arasında \"Mavi Cami\" adıyla bilinir. Cami; medrese, "
                        + "türbe ve diğer yapılarla birlikte bir külliye olarak tasarlandı.",
                "Sultan Ahmed Mosque",
                "A six-minaret mosque built in 1609–1617 for Ahmed I by the architect Sedefkâr Mehmed Ağa.",
                "It stands southeast of the Hippodrome, on part of the site once occupied by the Great Palace of "
                        + "Constantinople. Its interior İznik tiles earned it the name \"Blue Mosque\" among foreign visitors. "
                        + "The mosque was conceived as a complex with a madrasa, tomb and other buildings.",
                new Object[][]{{tdv + ", \"Sultanahmet Külliyesi\" maddesi", SourceType.PEER_REVIEWED, null},
                        {unesco, SourceType.INSTITUTIONAL, unescoUrl}});

        published(out, reviewer, author, "topkapi-sarayi", "PALACE", "OTTOMAN", 41.0115, 28.9834, 300, 90,
                "Topkapı Sarayı",
                "II. Mehmed'in fetihten sonra Sarayburnu'na yaptırdığı, yaklaşık dört yüzyıl Osmanlı yönetiminin merkezi olan saray.",
                "Yapımına 1460'larda başlandı; ana bölümleri 1478'e kadar tamamlandı. Saray, sultanların ikametgâhı ve "
                        + "devlet yönetiminin merkeziydi. Sultan Abdülmecid'in 1856'da Dolmabahçe Sarayı'na taşınmasıyla bu "
                        + "işlevini yitirdi. 1924'ten bu yana müze olarak ziyarete açıktır.",
                "Topkapı Palace",
                "The palace built by Mehmed II on Seraglio Point after the conquest; the seat of Ottoman rule for about four centuries.",
                "Construction began in the 1460s and its main sections were completed by 1478. It served as the "
                        + "sultans' residence and the centre of government until Abdülmecid I moved to Dolmabahçe Palace in "
                        + "1856. It has been open as a museum since 1924.",
                new Object[][]{{tdv + ", \"Topkapı Sarayı\" maddesi", SourceType.PEER_REVIEWED, null},
                        {unesco, SourceType.INSTITUTIONAL, unescoUrl}});

        published(out, reviewer, author, "yerebatan-sarnici", "CISTERN", "BYZANTINE", 41.0084, 28.9779, 120, 30,
                "Yerebatan Sarnıcı",
                "I. Justinianus döneminde 6. yüzyılda yapılan yeraltı su sarnıcı; 336 sütunuyla tanınır.",
                "Bizans döneminde Büyük Saray ve çevresinin su ihtiyacını karşılamak için inşa edildi. Tavanı tuğla "
                        + "tonozlarla örtülüdür ve sütunların önemli bir kısmı daha eski yapılardan devşirilmiştir. Kuzeybatı "
                        + "köşesindeki iki sütunun kaidesinde Medusa başı kabartmaları bulunur.",
                "Basilica Cistern",
                "A 6th-century underground cistern from the reign of Justinian I, known for its 336 columns.",
                "It was built to supply water to the Great Palace and the surrounding area. The ceiling is carried on "
                        + "brick vaults, and many of the columns were reused from older buildings. Two column bases in the "
                        + "northwest corner bear carved Medusa heads.",
                new Object[][]{{tdv + ", \"Yerebatan Sarnıcı\" maddesi", SourceType.PEER_REVIEWED, null},
                        {unesco, SourceType.INSTITUTIONAL, unescoUrl}});

        published(out, reviewer, author, "hipodrom", "MONUMENT", "ROMAN", 41.0063, 28.9752, 200, 20,
                "Hipodrom (Sultanahmet Meydanı)",
                "Roma ve Bizans döneminde araba yarışlarının yapıldığı alan; Dikilitaş, Yılanlı Sütun ve Örme Dikilitaş burada durur.",
                "Hipodrom 3. yüzyıl başında Septimius Severus döneminde başlatıldı, I. Konstantinos döneminde genişletildi. "
                        + "Meydandaki Mısır dikilitaşı III. Thutmose dönemine aittir ve 390'da I. Theodosius tarafından buraya "
                        + "dikildi. Yılanlı Sütun, Plataia Savaşı (MÖ 479) zaferi anısına Delfi'ye adanmıştı ve Konstantinos "
                        + "döneminde İstanbul'a getirildi.",
                "Hippodrome (Sultanahmet Square)",
                "The arena of Roman and Byzantine chariot races; home to the Egyptian Obelisk, the Serpent Column and the Walled Obelisk.",
                "Work on the Hippodrome began under Septimius Severus in the early 3rd century and it was enlarged under "
                        + "Constantine I. The Egyptian obelisk dates from the reign of Thutmose III and was erected here by "
                        + "Theodosius I in 390. The Serpent Column was dedicated at Delphi after the Battle of Plataea "
                        + "(479 BC) and brought to the city under Constantine.",
                new Object[][]{{tdv + ", \"At Meydanı\" maddesi", SourceType.PEER_REVIEWED, null},
                        {unesco, SourceType.INSTITUTIONAL, unescoUrl}});

        published(out, reviewer, author, "suleymaniye-camii", "RELIGIOUS", "OTTOMAN", 41.0162, 28.9639, 250, 45,
                "Süleymaniye Camii",
                "Kanuni Sultan Süleyman için Mimar Sinan'ın 1550–1557 yıllarında inşa ettiği külliyenin merkezindeki cami.",
                "Külliye; medreseler, darüşşifa, imaret ve hamam gibi yapılardan oluşur. Caminin bahçesinde Kanuni Sultan "
                        + "Süleyman'ın ve Hürrem Sultan'ın türbeleri bulunur. Mimar Sinan'ın türbesi külliyenin hemen "
                        + "dışındadır.",
                "Süleymaniye Mosque",
                "The mosque at the heart of the complex built by Mimar Sinan for Süleyman the Magnificent in 1550–1557.",
                "The complex includes madrasas, a hospital, a public kitchen and a bathhouse. The tombs of Süleyman I and "
                        + "Hürrem Sultan stand in the mosque garden, and Mimar Sinan's own tomb lies just outside the complex.",
                new Object[][]{{tdv + ", \"Süleymaniye Külliyesi\" maddesi", SourceType.PEER_REVIEWED, null},
                        {unesco, SourceType.INSTITUTIONAL, unescoUrl}});

        published(out, reviewer, author, "rustem-pasa-camii", "RELIGIOUS", "OTTOMAN", 41.0177, 28.9706, 120, 20,
                "Rüstem Paşa Camii",
                "Sadrazam Rüstem Paşa için Mimar Sinan'ın 1560'ların başında yaptığı, İznik çinileriyle tanınan cami.",
                "Cami, altındaki dükkânların üzerinde yükseltilmiş bir platforma oturur. İç mekânı ve son cemaat yeri, "
                        + "İznik çini sanatının en zengin örnekleri arasında sayılan çinilerle kaplıdır.",
                "Rüstem Pasha Mosque",
                "A mosque built by Mimar Sinan in the early 1560s for Grand Vizier Rüstem Pasha, famous for its İznik tiles.",
                "The mosque sits on a raised platform above a row of shops. Its interior and portico are covered with "
                        + "İznik tiles regarded as some of the finest examples of the art.",
                new Object[][]{{tdv + ", \"Rüstem Paşa Camii\" maddesi", SourceType.PEER_REVIEWED, null}});

        published(out, reviewer, author, "misir-carsisi", "BAZAAR", "OTTOMAN", 41.0166, 28.9705, 150, 30,
                "Mısır Çarşısı",
                "Yeni Cami Külliyesi'nin parçası olarak 1660'larda tamamlanan, baharat ticaretiyle bilinen çarşı.",
                "Çarşı, Turhan Hatice Sultan döneminde tamamlanan Yeni Cami Külliyesi'nin gelir getirici yapısı olarak "
                        + "inşa edildi. L planlı yapı, yüzyıllardır baharat, kuru gıda ve aktar ürünleriyle tanınır.",
                "Spice Bazaar (Egyptian Bazaar)",
                "A market completed in the 1660s as part of the New Mosque complex, known for the spice trade.",
                "The bazaar was built as the revenue-generating part of the New Mosque complex completed under Turhan "
                        + "Hatice Sultan. The L-shaped building has been known for spices and dried goods for centuries.",
                new Object[][]{{tdv + ", \"Mısır Çarşısı\" maddesi", SourceType.PEER_REVIEWED, null}});

        published(out, reviewer, author, "kapalicarsi", "BAZAAR", "OTTOMAN", 41.0107, 28.9681, 250, 45,
                "Kapalıçarşı",
                "Çekirdeği II. Mehmed döneminde yapılan Cevâhir Bedesteni'ne dayanan, dünyanın en eski kapalı çarşılarından biri.",
                "Çarşı, iki bedesten etrafında yüzyıllar içinde gelişen sokak ve hanlardan oluşur. Tarihi boyunca "
                        + "yangınlardan ve 1894 depreminden zarar görmüş, her seferinde onarılmıştır.",
                "Grand Bazaar",
                "One of the world's oldest covered markets, grown around the Cevâhir Bedesten built under Mehmed II.",
                "The bazaar consists of streets and hans that developed over centuries around two bedestens. It was "
                        + "damaged by fires and by the 1894 earthquake and repaired each time.",
                new Object[][]{{tdv + ", \"Kapalıçarşı\" maddesi", SourceType.PEER_REVIEWED, null}});

        published(out, reviewer, author, "galata-kulesi", "MONUMENT", "GENOESE", 41.0256, 28.9741, 150, 40,
                "Galata Kulesi",
                "Cenevizlilerin 1348'de Galata surlarının parçası olarak inşa ettiği kule; bugün müze ve seyir terası.",
                "Cenevizliler döneminde \"Christea Turris\" (İsa Kulesi) adıyla anılırdı. Osmanlı döneminde farklı "
                        + "amaçlarla, bir dönem de yangın gözetleme kulesi olarak kullanıldı. 2020'deki restorasyonun ardından "
                        + "müze olarak ziyarete açıldı.",
                "Galata Tower",
                "A tower built by the Genoese in 1348 as part of the Galata walls; today a museum and viewing terrace.",
                "Under the Genoese it was known as \"Christea Turris\" (Tower of Christ). In the Ottoman period it served "
                        + "various purposes, including as a fire watchtower. It reopened as a museum after its 2020 restoration.",
                new Object[][]{{tdv + ", \"Galata Kulesi\" maddesi", SourceType.PEER_REVIEWED, null}});

        published(out, reviewer, author, "dolmabahce-sarayi", "PALACE", "OTTOMAN", 41.0392, 29.0004, 300, 90,
                "Dolmabahçe Sarayı",
                "Sultan Abdülmecid'in 1843–1856 yıllarında Boğaz kıyısına yaptırdığı, Osmanlı'nın son dönem yönetim merkezi.",
                "Saray, Garabet ve Nigoğayos Balyan tarafından Avrupa üsluplarının etkisinde tasarlandı. Mustafa Kemal "
                        + "Atatürk İstanbul ziyaretlerinde sarayı kullandı ve 10 Kasım 1938'de burada vefat etti.",
                "Dolmabahçe Palace",
                "The Bosphorus palace built for Sultan Abdülmecid in 1843–1856; the seat of government in the late Ottoman period.",
                "The palace was designed by Garabet and Nigoğayos Balyan under the influence of European styles. Mustafa "
                        + "Kemal Atatürk stayed here on his visits to Istanbul and died here on 10 November 1938.",
                new Object[][]{{tdv + ", \"Dolmabahçe Sarayı\" maddesi", SourceType.PEER_REVIEWED, null}});

        published(out, reviewer, author, "arkeoloji-muzeleri", "MUSEUM", "OTTOMAN", 41.0117, 28.9814, 200, 90,
                "İstanbul Arkeoloji Müzeleri",
                "Osman Hamdi Bey'in öncülüğünde 1891'de açılan, müze olarak tasarlanmış ilk binalardan birine sahip kompleks.",
                "Kompleks; Arkeoloji Müzesi, Eski Şark Eserleri Müzesi ve II. Mehmed döneminde 1472'de yapılan Çinili "
                        + "Köşk'ten oluşur. Sayda (Sidon) nekropolünde bulunan İskender Lahdi koleksiyonun en bilinen "
                        + "eserlerindendir.",
                "Istanbul Archaeology Museums",
                "A museum complex opened in 1891 under Osman Hamdi Bey, housed in one of the first buildings designed as a museum.",
                "The complex comprises the Archaeology Museum, the Museum of the Ancient Orient and the Tiled Kiosk, built "
                        + "in 1472 under Mehmed II. The Alexander Sarcophagus, found in the Sidon necropolis, is among the "
                        + "best-known pieces in the collection.",
                new Object[][]{{tdv + ", \"İstanbul Arkeoloji Müzeleri\" maddesi", SourceType.PEER_REVIEWED, null},
                        {unesco, SourceType.INSTITUTIONAL, unescoUrl}});

        // İncelemede bekleyen içerik: yazarı uzman2, uzman@demo.com kuyruğunda görür.
        Place kucuk = place(author, "kucuk-ayasofya", "RELIGIOUS", "BYZANTINE", 41.0027, 28.9727, 120, 20,
                "Küçük Ayasofya Camii",
                "Azizler Sergios ve Bakkhos Kilisesi olarak 527–536 yıllarında inşa edilen, 16. yüzyıl başında camiye dönüştürülen yapı.",
                "Yapı I. Justinianus döneminde inşa edildi ve sekizgen planlı kubbeli düzeniyle dikkat çeker. Osmanlı "
                        + "döneminde 16. yüzyılın başında camiye dönüştürüldü.",
                null, null, null,
                new Object[][]{{tdv + ", \"Küçük Ayasofya Camii\" maddesi", SourceType.PEER_REVIEWED, null}});
        kucuk.setStatus(PlaceStatus.IN_REVIEW);
        out.put(kucuk.getSlug(), places.save(kucuk));

        // Taslak: yazarı uzman1. Yalnızca "OTHER" türünde kaynak olduğu için incelemeye gönderilemez (kural demosu).
        Place kariye = place(reviewer, "kariye", "RELIGIOUS", "BYZANTINE", 41.0312, 28.9391, 150, 45,
                "Kariye (Khora)",
                "14. yüzyıl başına ait mozaik ve freskleriyle bilinen Bizans dönemi yapısı.",
                "Taslak metin: mozaik ve fresk programı, Theodoros Metokhites'in 14. yüzyıl başındaki yenileme "
                        + "çalışmalarına aittir. [Uzman tarafından kaynakla tamamlanacak]",
                null, null, null,
                new Object[][]{{"Gezi blogu (doğrulanmamış)", SourceType.OTHER, null}});
        out.put(kariye.getSlug(), places.save(kariye));
    }

    // ==================================================================== yardımcılar

    private User user(String email, String hash, String name, Role role, String lang, String country) {
        User u = new User(email, hash, name, role);
        u.setPreferredLang(lang);
        u.setCountryCode(country);
        return users.save(u);
    }

    private void published(Map<String, Place> out, User reviewer, User author, String slug, String category, String era,
                           double lat, double lng, int radius, int visit,
                           String trTitle, String trSummary, String trBody,
                           String enTitle, String enSummary, String enBody, Object[][] sources) {
        Place pl = place(author, slug, category, era, lat, lng, radius, visit, trTitle, trSummary, trBody,
                enTitle, enSummary, enBody, sources);
        pl.setStatus(PlaceStatus.PUBLISHED);
        pl = places.save(pl);
        expertReviews.save(new ExpertReview(pl, reviewer, ReviewDecision.APPROVE, "Kaynaklarla uyumlu."));
        out.put(slug, pl);
    }

    private Place place(User author, String slug, String category, String era, double lat, double lng, int radius,
                        int visit, String trTitle, String trSummary, String trBody,
                        String enTitle, String enSummary, String enBody, Object[][] sources) {
        Place pl = new Place(slug, author, lat, lng, era, category);
        pl.setGeofenceRadiusM(radius);
        pl.setVisitMin(visit);
        pl.addTranslation("tr", trTitle, trSummary, trBody);
        if (enTitle != null) {
            pl.addTranslation("en", enTitle, enSummary, enBody);
        }
        for (Object[] s : sources) {
            pl.addSource((String) s[0], null, null, (String) s[2], (SourceType) s[1]);
        }
        return pl;
    }

    private Tour tour(Agency agency, String title, String desc, String price, int minutes, String langs,
                      Map<String, Place> placeMap, String... slugs) {
        Tour t = new Tour(agency, title, desc, new BigDecimal(price), minutes, langs);
        List<Place> ordered = java.util.Arrays.stream(slugs).map(placeMap::get).toList();
        t.setPlaceSequence(ordered);
        return t;
    }

    private Booking bookingWithPayment(User u, TourSession s, int pax, BookingStatus status, String ref) {
        Tour t = s.getTour();
        Booking b = new Booking(u, s, pax, t.getBasePrice().multiply(BigDecimal.valueOf(pax)), t.getCurrency(), null);
        b.setStatus(status);
        b = bookings.save(b);
        Payment pay = new Payment(b, "MOCK", ref, b.getTotalAmount());
        pay.setStatus(PaymentStatus.SUCCEEDED);
        payments.save(pay);
        return b;
    }
}
