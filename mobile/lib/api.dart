import 'dart:convert';

import 'package:flutter/foundation.dart';
import 'package:http/http.dart' as http;

import 'models.dart';

/// Sunucu adresi önceliği: --dart-define=API_BASE=... > kullanıcının kaydettiği adres > platform varsayılanı.
/// Android emülatörü bilgisayardaki localhost'a 10.0.2.2 üzerinden erişir.
String defaultBaseUrl() {
  const fromEnv = String.fromEnvironment('API_BASE');
  if (fromEnv.isNotEmpty) return fromEnv;
  if (kIsWeb) return 'http://localhost:8080';
  if (defaultTargetPlatform == TargetPlatform.android) return 'http://10.0.2.2:8080';
  return 'http://localhost:8080';
}

class ApiError implements Exception {
  final int status;
  final String code;
  final String message;

  ApiError(this.status, this.code, this.message);

  @override
  String toString() => message;
}

class ApiClient {
  String baseUrl;
  String? token;

  /// 401 alındığında oturumu kapatmak için AuthNotifier tarafından atanır.
  void Function()? onUnauthorized;

  ApiClient({required this.baseUrl});

  Map<String, String> get _headers => {
        'Content-Type': 'application/json',
        'Accept': 'application/json',
        if (token != null) 'Authorization': 'Bearer $token',
      };

  Uri _uri(String path, [Map<String, String?>? query]) {
    final q = <String, String>{};
    query?.forEach((k, v) {
      if (v != null && v.isNotEmpty) q[k] = v;
    });
    final base = baseUrl.endsWith('/') ? baseUrl.substring(0, baseUrl.length - 1) : baseUrl;
    return Uri.parse('$base/api/v1$path').replace(queryParameters: q.isEmpty ? null : q);
  }

  Future<dynamic> _send(String method, String path, {Object? body, Map<String, String?>? query}) async {
    final uri = _uri(path, query);
    final encoded = body == null ? null : jsonEncode(body);
    http.Response res;
    try {
      switch (method) {
        case 'GET':
          res = await http.get(uri, headers: _headers).timeout(const Duration(seconds: 15));
          break;
        case 'POST':
          res = await http.post(uri, headers: _headers, body: encoded).timeout(const Duration(seconds: 15));
          break;
        case 'PUT':
          res = await http.put(uri, headers: _headers, body: encoded).timeout(const Duration(seconds: 15));
          break;
        case 'DELETE':
          res = await http.delete(uri, headers: _headers).timeout(const Duration(seconds: 15));
          break;
        default:
          throw ArgumentError(method);
      }
    } catch (e) {
      if (e is ApiError) rethrow;
      throw ApiError(0, 'NETWORK', 'Sunucuya ulaşılamadı ($baseUrl). Backend çalışıyor mu?');
    }
    if (res.statusCode == 401 && token != null) {
      onUnauthorized?.call();
    }
    final text = utf8.decode(res.bodyBytes);
    final data = text.isEmpty ? null : jsonDecode(text);
    if (res.statusCode >= 400) {
      final msg = (data is Map && data['message'] != null) ? data['message'].toString() : 'HTTP ${res.statusCode}';
      final code = (data is Map && data['code'] != null) ? data['code'].toString() : 'HTTP_${res.statusCode}';
      throw ApiError(res.statusCode, code, res.statusCode == 401 && token == null ? 'Giriş gerekli' : msg);
    }
    return data;
  }

  List<Map<String, dynamic>> _list(dynamic d) => (d as List).cast<Map<String, dynamic>>();

  // ---------------------------------------------------------------- kimlik
  Future<(String, UserDto)> login(String email, String password) async {
    final d = await _send('POST', '/auth/login', body: {'email': email, 'password': password}) as Map<String, dynamic>;
    return (d['token'] as String, UserDto.fromJson(d['user'] as Map<String, dynamic>));
  }

  Future<(String, UserDto)> register({
    required String email,
    required String password,
    required String fullName,
    required String lang,
    String? countryCode,
  }) async {
    final d = await _send('POST', '/auth/register', body: {
      'email': email,
      'password': password,
      'fullName': fullName,
      'preferredLang': lang,
      'countryCode': countryCode,
    }) as Map<String, dynamic>;
    return (d['token'] as String, UserDto.fromJson(d['user'] as Map<String, dynamic>));
  }

  Future<UserDto> updateMe({required String fullName, required String lang, String? countryCode}) async {
    final d = await _send('PUT', '/me', body: {'fullName': fullName, 'preferredLang': lang, 'countryCode': countryCode});
    return UserDto.fromJson(d as Map<String, dynamic>);
  }

  // ---------------------------------------------------------------- mekânlar
  Future<List<PlaceSummary>> nearby(double lat, double lng, String lang, {int k = 10}) async =>
      _list(await _send('GET', '/places/nearby', query: {'lat': '$lat', 'lng': '$lng', 'k': '$k', 'lang': lang}))
          .map(PlaceSummary.fromJson)
          .toList();

  Future<PlaceDetail> place(int id, String lang) async =>
      PlaceDetail.fromJson(await _send('GET', '/places/$id', query: {'lang': lang}) as Map<String, dynamic>);

  // ---------------------------------------------------------------- turlar
  Future<List<TourSummary>> tours({String? q, String? tourLang, String lang = 'tr'}) async =>
      _list(await _send('GET', '/tours', query: {'q': q, 'tourLang': tourLang, 'lang': lang}))
          .map(TourSummary.fromJson)
          .toList();

  Future<TourDetail> tour(int id, String lang) async =>
      TourDetail.fromJson(await _send('GET', '/tours/$id', query: {'lang': lang}) as Map<String, dynamic>);

  // ---------------------------------------------------------------- rezervasyon
  Future<Booking> createBooking(int sessionId, int participants) async => Booking.fromJson(
      await _send('POST', '/bookings', body: {'sessionId': sessionId, 'participants': participants}) as Map<String, dynamic>);

  Future<List<Booking>> myBookings() async => _list(await _send('GET', '/bookings/mine')).map(Booking.fromJson).toList();

  Future<Booking> booking(int id) async => Booking.fromJson(await _send('GET', '/bookings/$id') as Map<String, dynamic>);

  Future<Booking> cancelBooking(int id) async =>
      Booking.fromJson(await _send('POST', '/bookings/$id/cancel') as Map<String, dynamic>);

  Future<Booking> reviewBooking(int id, int rating, String? comment) async => Booking.fromJson(
      await _send('POST', '/bookings/$id/review', body: {'rating': rating, 'comment': comment}) as Map<String, dynamic>);

  /// Ödeme başlatır, sağlayıcı referansını döndürür.
  Future<String> checkout(int bookingId) async {
    final d = await _send('POST', '/bookings/$bookingId/checkout') as Map<String, dynamic>;
    return d['providerRef'] as String;
  }

  /// DEMO: sağlayıcı ekranında ödemeyi tamamlar. Dönen değer rezervasyon durumu.
  Future<String> mockPay(String providerRef, bool success) async {
    final d = await _send('POST', '/payments/mock/$providerRef/complete', body: {'success': success}) as Map<String, dynamic>;
    return d['bookingStatus'] as String;
  }

  // ---------------------------------------------------------------- rotalar
  Future<RouteResult> generateRoute({
    required double lat,
    required double lng,
    required int minutes,
    required List<String> categories,
    required String lang,
    bool save = false,
    String? name,
  }) async =>
      RouteResult.fromJson(await _send('POST', '/routes/generate', body: {
        'lat': lat,
        'lng': lng,
        'minutes': minutes,
        'categories': categories,
        'lang': lang,
        'save': save,
        'name': name,
      }) as Map<String, dynamic>);

  Future<List<RouteSummary>> myRoutes() async => _list(await _send('GET', '/routes/mine')).map(RouteSummary.fromJson).toList();

  Future<RouteResult> route(int id, String lang) async =>
      RouteResult.fromJson(await _send('GET', '/routes/$id', query: {'lang': lang}) as Map<String, dynamic>);

  Future<void> deleteRoute(int id) async {
    await _send('DELETE', '/routes/$id');
  }
}
