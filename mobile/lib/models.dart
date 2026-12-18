// API yanıt modelleri. Alan adları backend DTO'larıyla birebir aynıdır.

double _d(dynamic v) => v == null ? 0 : (v as num).toDouble();
double? _dn(dynamic v) => v == null ? null : (v as num).toDouble();
DateTime? _dt(dynamic v) => v == null ? null : DateTime.parse(v as String);
List<String> _sl(dynamic v) => v == null ? <String>[] : (v as List).map((e) => e.toString()).toList();

class UserDto {
  final int id;
  final String email;
  final String fullName;
  final String role;
  final String preferredLang;
  final String? countryCode;

  UserDto({
    required this.id,
    required this.email,
    required this.fullName,
    required this.role,
    required this.preferredLang,
    this.countryCode,
  });

  factory UserDto.fromJson(Map<String, dynamic> j) => UserDto(
        id: j['id'] as int,
        email: j['email'] as String,
        fullName: j['fullName'] as String,
        role: j['role'] as String,
        preferredLang: (j['preferredLang'] as String?) ?? 'tr',
        countryCode: j['countryCode'] as String?,
      );

  Map<String, dynamic> toJson() => {
        'id': id,
        'email': email,
        'fullName': fullName,
        'role': role,
        'preferredLang': preferredLang,
        'countryCode': countryCode,
      };
}

class PlaceSummary {
  final int id;
  final String slug;
  final String title;
  final String summary;
  final String category;
  final String era;
  final double latitude;
  final double longitude;
  final int visitMin;
  final double? distanceM;

  PlaceSummary.fromJson(Map<String, dynamic> j)
      : id = j['id'] as int,
        slug = j['slug'] as String,
        title = j['title'] as String,
        summary = j['summary'] as String,
        category = j['category'] as String,
        era = j['era'] as String,
        latitude = _d(j['latitude']),
        longitude = _d(j['longitude']),
        visitMin = j['visitMin'] as int,
        distanceM = _dn(j['distanceM']);
}

class SourceDto {
  final String citation;
  final String? author;
  final int? year;
  final String? url;
  final String sourceType;

  SourceDto.fromJson(Map<String, dynamic> j)
      : citation = j['citation'] as String,
        author = j['author'] as String?,
        year = j['year'] as int?,
        url = j['url'] as String?,
        sourceType = j['sourceType'] as String;
}

class PlaceDetail {
  final int id;
  final String lang;
  final String title;
  final String summary;
  final String body;
  final String category;
  final String era;
  final double latitude;
  final double longitude;
  final int geofenceRadiusM;
  final int visitMin;
  final int version;
  final List<String> availableLangs;
  final List<SourceDto> sources;
  final String? verifiedBy;
  final DateTime? verifiedAt;

  PlaceDetail.fromJson(Map<String, dynamic> j)
      : id = j['id'] as int,
        lang = j['lang'] as String,
        title = j['title'] as String,
        summary = j['summary'] as String,
        body = j['body'] as String,
        category = j['category'] as String,
        era = j['era'] as String,
        latitude = _d(j['latitude']),
        longitude = _d(j['longitude']),
        geofenceRadiusM = j['geofenceRadiusM'] as int,
        visitMin = j['visitMin'] as int,
        version = j['version'] as int,
        availableLangs = _sl(j['availableLangs']),
        sources = (j['sources'] as List).map((e) => SourceDto.fromJson(e as Map<String, dynamic>)).toList(),
        verifiedBy = j['verifiedBy'] as String?,
        verifiedAt = _dt(j['verifiedAt']);
}

class TourSummary {
  final int id;
  final String title;
  final String city;
  final String agencyName;
  final bool agencyVerified;
  final double basePrice;
  final String currency;
  final int durationMin;
  final List<String> languages;
  final int placeCount;
  final double? ratingAvg;
  final int reviewCount;
  final DateTime? nextSessionAt;
  final String coverEra;
  final String coverCategory;

  TourSummary.fromJson(Map<String, dynamic> j)
      : id = j['id'] as int,
        title = j['title'] as String,
        city = j['city'] as String,
        agencyName = j['agencyName'] as String,
        agencyVerified = j['agencyVerified'] as bool,
        basePrice = _d(j['basePrice']),
        currency = j['currency'] as String,
        durationMin = j['durationMin'] as int,
        languages = _sl(j['languages']),
        placeCount = j['placeCount'] as int,
        ratingAvg = _dn(j['ratingAvg']),
        reviewCount = j['reviewCount'] as int,
        nextSessionAt = _dt(j['nextSessionAt']),
        coverEra = (j['coverEra'] as String?) ?? 'OTTOMAN',
        coverCategory = (j['coverCategory'] as String?) ?? 'MONUMENT';
}

class TourPlace {
  final int seq;
  final int placeId;
  final String title;
  final String category;
  final String era;

  TourPlace.fromJson(Map<String, dynamic> j)
      : seq = j['seq'] as int,
        placeId = j['placeId'] as int,
        title = j['title'] as String,
        category = j['category'] as String,
        era = j['era'] as String;
}

class SessionDto {
  final int id;
  final DateTime startAt;
  final int capacity;
  final int seatsLeft;
  final String? guideName;
  final bool guideVerified;
  final List<String> guideLanguages;

  SessionDto.fromJson(Map<String, dynamic> j)
      : id = j['id'] as int,
        startAt = DateTime.parse(j['startAt'] as String),
        capacity = j['capacity'] as int,
        seatsLeft = j['seatsLeft'] as int,
        guideName = j['guideName'] as String?,
        guideVerified = j['guideVerified'] as bool,
        guideLanguages = _sl(j['guideLanguages']);
}

class TourReview {
  final int rating;
  final String? comment;
  final String authorName;
  final String? countryCode;
  final DateTime createdAt;

  TourReview.fromJson(Map<String, dynamic> j)
      : rating = j['rating'] as int,
        comment = j['comment'] as String?,
        authorName = j['authorName'] as String,
        countryCode = j['countryCode'] as String?,
        createdAt = DateTime.parse(j['createdAt'] as String);
}

class TourDetail {
  final int id;
  final String title;
  final String description;
  final String city;
  final String agencyName;
  final bool agencyVerified;
  final String agencyLicenseNo;
  final double basePrice;
  final String currency;
  final int durationMin;
  final List<String> languages;
  final List<TourPlace> places;
  final List<SessionDto> sessions;
  final double? ratingAvg;
  final int reviewCount;
  final List<TourReview> reviews;
  final String coverEra;
  final String coverCategory;

  TourDetail.fromJson(Map<String, dynamic> j)
      : id = j['id'] as int,
        title = j['title'] as String,
        description = j['description'] as String,
        city = j['city'] as String,
        agencyName = j['agencyName'] as String,
        agencyVerified = j['agencyVerified'] as bool,
        agencyLicenseNo = j['agencyLicenseNo'] as String,
        basePrice = _d(j['basePrice']),
        currency = j['currency'] as String,
        durationMin = j['durationMin'] as int,
        languages = _sl(j['languages']),
        places = (j['places'] as List).map((e) => TourPlace.fromJson(e as Map<String, dynamic>)).toList(),
        sessions = (j['sessions'] as List).map((e) => SessionDto.fromJson(e as Map<String, dynamic>)).toList(),
        ratingAvg = _dn(j['ratingAvg']),
        reviewCount = j['reviewCount'] as int,
        reviews = (j['reviews'] as List).map((e) => TourReview.fromJson(e as Map<String, dynamic>)).toList(),
        coverEra = (j['coverEra'] as String?) ?? 'OTTOMAN',
        coverCategory = (j['coverCategory'] as String?) ?? 'MONUMENT';
}

class Booking {
  final int id;
  final String code;
  final String status;
  final int tourId;
  final String tourTitle;
  final String agencyName;
  final DateTime sessionStartAt;
  final String? guideName;
  final int participants;
  final double totalAmount;
  final String currency;
  final DateTime? holdExpiresAt;
  final bool canPay;
  final bool canCancel;
  final bool canReview;
  final bool reviewed;

  Booking.fromJson(Map<String, dynamic> j)
      : id = j['id'] as int,
        code = j['code'] as String,
        status = j['status'] as String,
        tourId = j['tourId'] as int,
        tourTitle = j['tourTitle'] as String,
        agencyName = j['agencyName'] as String,
        sessionStartAt = DateTime.parse(j['sessionStartAt'] as String),
        guideName = j['guideName'] as String?,
        participants = j['participants'] as int,
        totalAmount = _d(j['totalAmount']),
        currency = j['currency'] as String,
        holdExpiresAt = _dt(j['holdExpiresAt']),
        canPay = j['canPay'] as bool,
        canCancel = j['canCancel'] as bool,
        canReview = j['canReview'] as bool,
        reviewed = j['reviewed'] as bool;
}

class RouteStop {
  final int seq;
  final int placeId;
  final String title;
  final String category;
  final String era;
  final int walkMinFromPrev;
  final int visitMin;

  RouteStop.fromJson(Map<String, dynamic> j)
      : seq = j['seq'] as int,
        placeId = j['placeId'] as int,
        title = j['title'] as String,
        category = j['category'] as String,
        era = j['era'] as String,
        walkMinFromPrev = j['walkMinFromPrev'] as int,
        visitMin = j['visitMin'] as int;
}

class RouteResult {
  final int? id;
  final String name;
  final int totalMin;
  final int walkMin;
  final int visitMin;
  final List<RouteStop> stops;
  final String narration;
  final String narrationSource;

  RouteResult.fromJson(Map<String, dynamic> j)
      : id = j['id'] as int?,
        name = j['name'] as String,
        totalMin = j['totalMin'] as int,
        walkMin = j['walkMin'] as int,
        visitMin = j['visitMin'] as int,
        stops = (j['stops'] as List).map((e) => RouteStop.fromJson(e as Map<String, dynamic>)).toList(),
        narration = j['narration'] as String,
        narrationSource = j['narrationSource'] as String;
}

class RouteSummary {
  final int id;
  final String name;
  final int totalMin;
  final int stopCount;
  final DateTime createdAt;

  RouteSummary.fromJson(Map<String, dynamic> j)
      : id = j['id'] as int,
        name = j['name'] as String,
        totalMin = j['totalMin'] as int,
        stopCount = j['stopCount'] as int,
        createdAt = DateTime.parse(j['createdAt'] as String);
}
