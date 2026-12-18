# Akıllı Gezi Platformu · v0.1

Tarih ve Turizm Odaklı Akıllı Gezi Platformu'nun ilk çalışan sürümü. Ana iş akışları uçtan uca çalışır. Bildirim, konum takibi, gerçek ödeme ve LLM bu sürümde **simüle** edilir (aşağıda ayrıntılı).

```
akilli-gezi/
├── backend/            Spring Boot 3.5 (Java 17+) REST API + web paneli
│   ├── src/main/java/com/akilligezi/
│   │   ├── domain/     JPA varlıkları (sunumdaki ER modeli)
│   │   ├── repo/       Spring Data repository'leri
│   │   ├── auth/       Kayıt, giriş, JWT
│   │   ├── place/      Mekânlar + uzman doğrulama iş akışı
│   │   ├── tour/       Turlar, seanslar, acenta ve rehber uçları
│   │   ├── booking/    Rezervasyon durum makinesi, ödeme simülasyonu, zaman aşımı işi
│   │   ├── route/      Rota motoru (en yakın komşu + 2-opt) ve anlatım katmanı
│   │   ├── admin/      Lisans doğrulama, istatistik
│   │   └── seed/       Demo verisi (İstanbul, 14 mekân, 5 tur)
│   └── src/main/resources/static/panel/   Acenta / rehber / uzman / yönetici web paneli
├── mobile/             Flutter turist uygulaması (Riverpod)
└── docker-compose.yml  Backend + PostgreSQL
```

---

## 1. Backend'i çalıştır

**Gereken:** JDK 17 veya üstü. Maven'ı ayrıca kurmana gerek yok, IntelliJ kendi Maven'ını kullanır.

### Seçenek A: IntelliJ IDEA (en kolayı)
1. `File → Open → backend/pom.xml → Open as Project`
2. Bağımlılıklar indikten sonra `AkilliGeziApplication` sınıfını çalıştır (▶).

### Seçenek B: Komut satırı (Maven kuruluysa)
```bash
cd backend
mvn spring-boot:run
```

Varsayılan profil **bellekte H2** kullanır. Kurulum gerektirmez, her açılışta demo verisi yeniden yüklenir.

| Adres | Ne |
|---|---|
| http://localhost:8080 | Giriş sayfası |
| http://localhost:8080/panel/ | Web paneli (acenta, rehber, uzman, yönetici) |
| http://localhost:8080/swagger-ui.html | API dokümantasyonu, uçları buradan deneyebilirsin |

Swagger'da korumalı uçları denemek için önce `POST /api/v1/auth/login` çağır. Dönen `token`'ı sağ üstteki **Authorize** kutusuna yapıştır.

### Seçenek C: Docker + PostgreSQL
Bilgisayarda Java olmasa da çalışır:
```bash
docker compose up --build
```
Bu yol `postgres` profilini kullanır. Veriler kalıcıdır ve seed yalnızca veritabanı boşsa çalışır.

### Testler
```bash
cd backend && mvn test
```
`BookingFlowTest` iki şeyi kanıtlar:
- 10 kişilik seansa gelen 16 eşzamanlı isteğin tam 10'u başarılı olur, fazla satış olmaz.
- Ödeme webhook'u idempotenttir; imzasız istek reddedilir.

---

## 2. Mobil uygulamayı çalıştır

**Gereken:** Flutter 3.27 veya üstü (`flutter --version`). Backend çalışıyor olmalı.

Repoda yalnızca `lib/`, `test/` ve `pubspec.yaml` var. Platform klasörlerini (android/, ios/, web/) kurulum betiği oluşturur:

```bash
cd mobile
./setup.sh                 # macOS / Linux
# Windows:  powershell -ExecutionPolicy Bypass -File .\setup.ps1
```

Ardından:
```bash
flutter run -d chrome      # en hızlı deneme yolu
flutter run                # açık bir Android emülatörü veya iOS simülatörü varsa
```

**Sunucu adresi** giriş ekranının altından değiştirilebilir:

| Nerede çalışıyor | Adres |
|---|---|
| Chrome / iOS simülatörü | `http://localhost:8080` (varsayılan) |
| Android emülatörü | `http://10.0.2.2:8080` (varsayılan) |
| Gerçek telefon (aynı Wi-Fi) | `http://<bilgisayarın-IP'si>:8080` |

Adresi derleme sırasında da verebilirsin: `flutter run --dart-define=API_BASE=http://192.168.1.20:8080`

---

## 3. Demo hesapları

Hepsinin şifresi **`Demo1234!`**

| E-posta | Rol | Nerede | Not |
|---|---|---|---|
| turist@demo.com | Turist (Emma, EN) | Mobil | Tamamlanmış, onaylı ve iptal edilebilir rezervasyonları var |
| turist2@demo.com | Turist (Ahmet, TR) | Mobil | |
| acenta@demo.com | Acenta | Panel | Doğrulanmış; 4 yayında tur |
| acenta2@demo.com | Acenta | Panel | **Doğrulanmamış**; turunu yayınlayamaz |
| rehber@demo.com | Rehber | Panel | Doğrulanmış; seans tamamlayabilir |
| rehber2@demo.com | Rehber | — | Doğrulanmamış; seansa atanamaz |
| uzman@demo.com | Tarih uzmanı | Panel | İnceleme kuyruğunda 1 içerik var |
| uzman2@demo.com | Tarih uzmanı | Panel | Yayındaki içeriklerin yazarı |
| admin@demo.com | Yönetici | Panel | |

---

## 4. Uçtan uca deneme senaryosu (≈10 dk)

1. **Mobil · turist@demo.com**
   1. Keşfet ekranında konumu "Sultanahmet Meydanı" seç. En yakın mekânlar gelir. **Bildirimi dene** ile yakınlık bildiriminin önizlemesini gör.
   2. Bir mekâna dokun: uzman onayı rozeti, kaynakça ve TR/EN geçişi.
   3. Turlar → bir tur → seans ve kişi sayısı seç → **Rezerve et** (koltuklar 15 dk tutulur) → **Ödemeyi tamamla**. Bilet kodu görünür.
   4. Rotalar → 3 saat, "Dini yapı" → **Rota oluştur** → **Rotayı kaydet**.
   5. Biletlerim: tamamlanmış turu **Değerlendir**. Gelecekteki turu **İptal et**, durum *İade edildi* olur.
2. **Panel · rehber@demo.com:** dünkü seans için **Katılımı onayla**. Emma'nın o rezervasyonu *Tamamlandı* olur ve mobilde değerlendirilebilir hale gelir.
3. **Panel · uzman@demo.com:** inceleme kuyruğundaki "Küçük Ayasofya"yı onayla. Mekân mobilde görünür olur.
   - "İçeriklerim"deki *Kariye* taslağını incelemeye göndermeyi dene. Yalnızca "Diğer" türünde kaynak olduğu için reddedilir (kaynak kuralı).
   - **uzman2@demo.com** ile girersen Küçük Ayasofya'yı kuyrukta göremezsin, çünkü yazarı sensin (dört göz ilkesi).
4. **Panel · acenta2@demo.com:** taslak turu yayınlamayı dene ve hata al.
5. **Panel · admin@demo.com:** Acentalar → *Anadolu Kültür Turizm* → **Lisansı doğrula**. Ardından acenta2 turu yayınlayabilir.

---

## 5. Sunumdaki use case'lerin karşılığı

| UC | Durum | Nerede |
|---|---|---|
| UC-01 Kayıt ve profil | ✅ | `auth/`, mobil Profil |
| UC-02 Tur arama, filtreleme | ✅ metin + tur dili | `GET /tours`, mobil Turlar |
| UC-03 Rezervasyon ve ödeme | ✅ ödeme simüle | `booking/` |
| UC-04 Çevrimdışı paket | ⏳ yok | Sonraki adım |
| UC-05 Yakınlık bildirimi | 🟡 simüle | `GET /places/nearby` (KNN) + Keşfet önizlemesi |
| UC-06 AI destekli rota | ✅ algoritma / 🟡 anlatım şablon | `route/` |
| UC-07 Tur değerlendirme | ✅ yalnızca tamamlanan rezervasyon | `POST /bookings/{id}/review` |
| UC-08 Tur ve seans yönetimi | ✅ | Panel · Acenta |
| UC-09 Katılım onayı | ✅ | Panel · Rehber / Acenta |
| UC-10 İçerik doğrulama | ✅ dört göz + kaynak kuralı | Panel · Uzman |
| UC-11 Lisans doğrulama | ✅ manuel | Panel · Yönetici |

### Uygulanan iş kuralları
- **Fazla satış yok:** koltuk tutma tek atomik `UPDATE … WHERE seats_reserved + n <= capacity` sorgusuyla yapılır (`TourSessionRepository`).
- **Rezervasyon durum makinesi:** `PENDING_PAYMENT → CONFIRMED → COMPLETED`, ayrıca `EXPIRED / CANCELLED / REFUNDED`. Ödemesi gelmeyen kayıtlar 15 dk sonra zamanlanmış görevle düşer ve koltuklar serbest kalır.
- **Ödeme:** tutar sunucuda hesaplanır. Rezervasyonu kesinleştiren şey HMAC-SHA256 imzalı, idempotent webhook çağrısıdır (`provider_ref UNIQUE`).
- **İptal:** onaylı rezervasyon, tura 24 saatten fazla varsa iade ile iptal edilir.
- **İçerik:** en az bir birincil veya hakemli kaynak olmadan incelemeye gönderilemez. Uzman kendi içeriğini onaylayamaz. Yayındaki içerik düzenlenirse sürüm artar ve yeniden incelemeye girer.
- **Tur yayını:** acenta lisansı doğrulanmış olmalı ve turdaki tüm mekânlar uzman onaylı olmalı.
- **Rota:** LLM rotayı seçmez. Aday seçimi, en yakın komşu sezgiseli ve 2-opt iyileştirmesi deterministiktir. Anlatım yalnızca onaylı özetlerden üretilir (`NarrationService` arayüzü, LLM eklenecek yer).

---

## 6. Bu sürümde simüle edilen veya olmayanlar

| Konu | Şu an | Gerçek sürüm için |
|---|---|---|
| Konum | Hazır noktalardan seçim | `geolocator` + izin akışı |
| Yakınlık bildirimi | Keşfet'te önizleme diyaloğu | Native geofence (iOS 20 / Android 100 bölge sınırı → kayan pencere), `flutter_local_notifications` |
| Mekânsal sorgu | Java'da Haversine | PostGIS `GEOGRAPHY` + GiST, `ORDER BY location <-> point` |
| Ödeme | Mock sağlayıcı, imzalı webhook | iyzico / PayTR pazar yeri modeli, 3-D Secure |
| LLM anlatımı | Şablon | Python FastAPI + RAG servisi, `NarrationService` uygulaması |
| Çevrimdışı paket | Yok | Şehir paketi + SQLite |
| Şema yönetimi | Hibernate `ddl-auto` | Flyway göçleri |
| Oturum | 12 saatlik JWT | Kısa ömürlü access + refresh token |
| Arayüz dili | Türkçe (içerik TR/EN) | Flutter ARB çevirileri |

> **Önemli:** Seed verisindeki mekân metinleri ve kaynak atıfları **demo amaçlıdır**. Gerçek kullanımdan önce projenin tarih uzmanı tarafından birincil kaynaklarla doğrulanmalıdır. TÜRSAB ve rehber belge numaraları uydurmadır.

---

## 7. Sorun giderme

- **Port 8080 dolu:** `application.yml` içinde `server.port` değerini değiştir. Mobilde sunucu adresini de güncelle.
- **Mobil "Sunucuya ulaşılamadı":** backend açık mı? Android emülatöründe adres `10.0.2.2` olmalı. Gerçek telefonda bilgisayarın IP'sini kullan ve güvenlik duvarında 8080'e izin ver.
- **Android "Cleartext HTTP traffic not permitted":** `setup` betiği `usesCleartextTraffic` ekler. Betiği çalıştırmadan `flutter create` yaptıysan `android/app/src/main/AndroidManifest.xml` içindeki `<application` etiketine `android:usesCleartextTraffic="true"` ekle.
- **Panel/Swagger'da 401:** token süresi dolmuştur, tekrar giriş yap.
- **Paneldeki tur oluşturma formunda mekân görünmüyor:** listede yalnızca uzman onaylı (yayında) mekânlar çıkar.
