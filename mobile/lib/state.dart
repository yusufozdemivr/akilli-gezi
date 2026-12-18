import 'dart:convert';

import 'package:flutter_riverpod/flutter_riverpod.dart';
import 'package:shared_preferences/shared_preferences.dart';

import 'api.dart';
import 'models.dart';

// ------------------------------------------------------------------ API istemcisi
final apiProvider = Provider<ApiClient>((ref) => ApiClient(baseUrl: defaultBaseUrl()));

// ------------------------------------------------------------------ oturum
class AuthState {
  final bool restoring;
  final UserDto? user;

  const AuthState({this.restoring = false, this.user});

  bool get loggedIn => user != null;
}

class AuthNotifier extends StateNotifier<AuthState> {
  final ApiClient api;

  AuthNotifier(this.api) : super(const AuthState(restoring: true)) {
    api.onUnauthorized = logout;
    _restore();
  }

  Future<void> _restore() async {
    try {
      final prefs = await SharedPreferences.getInstance();
      final savedBase = prefs.getString('api_base');
      if (savedBase != null && savedBase.isNotEmpty && const String.fromEnvironment('API_BASE').isEmpty) {
        api.baseUrl = savedBase;
      }
      final token = prefs.getString('token');
      final userJson = prefs.getString('user');
      if (token != null && userJson != null) {
        api.token = token;
        state = AuthState(user: UserDto.fromJson(jsonDecode(userJson) as Map<String, dynamic>));
        return;
      }
    } catch (_) {
      // Bozuk kayıt: oturumsuz devam
    }
    state = const AuthState();
  }

  Future<void> _persist(String? token, UserDto? user) async {
    final prefs = await SharedPreferences.getInstance();
    if (token == null || user == null) {
      await prefs.remove('token');
      await prefs.remove('user');
    } else {
      await prefs.setString('token', token);
      await prefs.setString('user', jsonEncode(user.toJson()));
    }
  }

  Future<void> login(String email, String password) async {
    final (token, user) = await api.login(email.trim(), password);
    if (user.role != 'TOURIST') {
      throw ApiError(403, 'NOT_TOURIST',
          'Bu uygulama turistler içindir. Acenta, rehber, uzman ve yönetici hesapları web panelini kullanır (/panel).');
    }
    api.token = token;
    await _persist(token, user);
    state = AuthState(user: user);
  }

  Future<void> register({
    required String email,
    required String password,
    required String fullName,
    required String lang,
    String? countryCode,
  }) async {
    final (token, user) = await api.register(
        email: email.trim(), password: password, fullName: fullName.trim(), lang: lang, countryCode: countryCode);
    api.token = token;
    await _persist(token, user);
    state = AuthState(user: user);
  }

  Future<void> updateProfile({required String fullName, required String lang, String? countryCode}) async {
    final user = await api.updateMe(fullName: fullName, lang: lang, countryCode: countryCode);
    await _persist(api.token, user);
    state = AuthState(user: user);
  }

  Future<void> setBaseUrl(String url) async {
    api.baseUrl = url.trim();
    final prefs = await SharedPreferences.getInstance();
    await prefs.setString('api_base', api.baseUrl);
  }

  void logout() {
    api.token = null;
    _persist(null, null);
    state = const AuthState();
  }
}

final authProvider = StateNotifierProvider<AuthNotifier, AuthState>((ref) => AuthNotifier(ref.read(apiProvider)));

/// İçerik dili: kullanıcının profilindeki tercih.
final langProvider = Provider<String>((ref) => ref.watch(authProvider).user?.preferredLang ?? 'tr');

// ------------------------------------------------------------------ simüle konum
/// Konum takibi bu sürümde yok: kullanıcı haritadaki hazır noktalardan birini "şu an buradayım" olarak seçer.
class LocationPreset {
  final String name;
  final double lat;
  final double lng;

  const LocationPreset(this.name, this.lat, this.lng);
}

const locationPresets = [
  LocationPreset('Sultanahmet Meydanı', 41.0058, 28.9768),
  LocationPreset('Eminönü', 41.0170, 28.9700),
  LocationPreset('Beyazıt', 41.0106, 28.9640),
  LocationPreset('Galata', 41.0256, 28.9741),
  LocationPreset('Beşiktaş', 41.0422, 29.0067),
];

final locationProvider = StateProvider<LocationPreset>((ref) => locationPresets.first);

// ------------------------------------------------------------------ veri sağlayıcıları
final nearbyProvider = FutureProvider.autoDispose<List<PlaceSummary>>((ref) {
  final loc = ref.watch(locationProvider);
  final lang = ref.watch(langProvider);
  return ref.read(apiProvider).nearby(loc.lat, loc.lng, lang, k: 8);
});

final placeDetailProvider = FutureProvider.autoDispose.family<PlaceDetail, (int, String)>((ref, arg) {
  return ref.read(apiProvider).place(arg.$1, arg.$2);
});

class TourQuery {
  final String q;
  final String? tourLang;

  const TourQuery({this.q = '', this.tourLang});
}

final tourQueryProvider = StateProvider<TourQuery>((ref) => const TourQuery());

final toursProvider = FutureProvider.autoDispose<List<TourSummary>>((ref) {
  final q = ref.watch(tourQueryProvider);
  final lang = ref.watch(langProvider);
  return ref.read(apiProvider).tours(q: q.q, tourLang: q.tourLang, lang: lang);
});

/// Keşfet ekranındaki "popüler turlar": filtresiz liste, puana göre sıralı.
final popularToursProvider = FutureProvider.autoDispose<List<TourSummary>>((ref) async {
  final lang = ref.watch(langProvider);
  final list = await ref.read(apiProvider).tours(lang: lang);
  list.sort((a, b) => (b.ratingAvg ?? 0).compareTo(a.ratingAvg ?? 0));
  return list.take(5).toList();
});

final tourDetailProvider = FutureProvider.autoDispose.family<TourDetail, int>((ref, id) {
  final lang = ref.watch(langProvider);
  return ref.read(apiProvider).tour(id, lang);
});

final myBookingsProvider = FutureProvider.autoDispose<List<Booking>>((ref) => ref.read(apiProvider).myBookings());

final myRoutesProvider = FutureProvider.autoDispose<List<RouteSummary>>((ref) => ref.read(apiProvider).myRoutes());
