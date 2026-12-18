import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../models.dart';
import '../state.dart';
import '../ui.dart';

class ProfileScreen extends ConsumerWidget {
  const ProfileScreen({super.key});

  Future<void> _changeLang(BuildContext context, WidgetRef ref, String lang) async {
    final u = ref.read(authProvider).user!;
    try {
      await ref.read(authProvider.notifier).updateProfile(fullName: u.fullName, lang: lang, countryCode: u.countryCode);
      if (context.mounted) showInfo(context, lang == 'en' ? 'Content language: English' : 'İçerik dili: Türkçe');
    } catch (e) {
      if (context.mounted) showError(context, e);
    }
  }

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final user = ref.watch(authProvider).user;
    final api = ref.watch(apiProvider);
    if (user == null) return const SizedBox.shrink();
    final List<Booking> bookings = ref.watch(myBookingsProvider).valueOrNull ?? const <Booking>[];
    final List<RouteSummary> routes = ref.watch(myRoutesProvider).valueOrNull ?? const <RouteSummary>[];
    final completed = bookings.where((b) => b.status == 'COMPLETED').length;

    return Scaffold(
      body: ListView(padding: EdgeInsets.zero, children: [
        // ---------------------------------------------- başlık
        Container(
          decoration: const BoxDecoration(
            gradient: LinearGradient(colors: [Color(0xFF0B1324), Color(0xFF16386B)], begin: Alignment.topLeft, end: Alignment.bottomRight),
            borderRadius: BorderRadius.vertical(bottom: Radius.circular(32)),
          ),
          child: ClipRRect(
            borderRadius: const BorderRadius.vertical(bottom: Radius.circular(32)),
            child: Stack(children: [
              const Positioned.fill(child: CustomPaint(painter: StarPatternPainter(color: Color(0x14FFFFFF), cell: 48))),
              SafeArea(
                bottom: false,
                child: Padding(
                  padding: const EdgeInsets.fromLTRB(20, 24, 20, 26),
                  child: Column(children: [
                    CircleAvatar(
                      radius: 40,
                      backgroundColor: kGoldSoft,
                      child: Text(user.fullName.isEmpty ? '?' : user.fullName[0].toUpperCase(), style: display(34)),
                    ),
                    const SizedBox(height: 12),
                    Text(user.fullName, style: display(24, color: Colors.white)),
                    const SizedBox(height: 2),
                    Text('${user.email}${user.countryCode == null ? '' : ' · ${user.countryCode}'}',
                        style: const TextStyle(color: Colors.white70)),
                    const SizedBox(height: 18),
                    Row(children: [
                      _stat('${bookings.length}', 'rezervasyon'),
                      _stat('$completed', 'tamamlanan tur'),
                      _stat('${routes.length}', 'kayıtlı rota'),
                    ]),
                  ]),
                ),
              ),
            ]),
          ),
        ),

        Padding(
          padding: const EdgeInsets.fromLTRB(20, 0, 20, 32),
          child: Column(crossAxisAlignment: CrossAxisAlignment.stretch, children: [
            const SectionTitle('İçerik dili', subtitle: 'Mekân metinleri ve rota anlatımı bu dilde gelir'),
            SegmentedButton<String>(
              segments: const [
                ButtonSegment(value: 'tr', label: Text('Türkçe')),
                ButtonSegment(value: 'en', label: Text('English')),
              ],
              selected: {user.preferredLang},
              onSelectionChanged: (s) => _changeLang(context, ref, s.first),
            ),

            const SectionTitle('Bu sürüm hakkında'),
            const _InfoRow(
              icon: Icons.my_location_rounded,
              title: 'Konum',
              text: 'Hazır noktalardan seçilir (simülasyon).',
            ),
            const _InfoRow(
              icon: Icons.notifications_active_outlined,
              title: 'Yakınlık bildirimi',
              text: 'Keşfet ekranında "Bildirimi dene" ile önizlenir.',
            ),
            const _InfoRow(
              icon: Icons.credit_card_off_outlined,
              title: 'Ödeme',
              text: 'Sağlayıcı simüle edilir; kart bilgisi istenmez.',
            ),
            const _InfoRow(
              icon: Icons.auto_stories_outlined,
              title: 'Rota anlatımı',
              text: 'LLM yerine uzman onaylı özetlerden şablonla üretilir.',
            ),

            const SizedBox(height: 18),
            Container(
              padding: const EdgeInsets.all(14),
              decoration: BoxDecoration(color: kSurface, borderRadius: BorderRadius.circular(16), border: Border.all(color: kLine)),
              child: Row(children: [
                const Icon(Icons.dns_outlined, color: kMuted),
                const SizedBox(width: 12),
                Expanded(
                  child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
                    const Text('Sunucu', style: TextStyle(fontWeight: FontWeight.w600)),
                    Text(api.baseUrl, style: const TextStyle(color: kMuted, fontSize: 12)),
                  ]),
                ),
              ]),
            ),
            const SizedBox(height: 16),
            OutlinedButton.icon(
              onPressed: () => ref.read(authProvider.notifier).logout(),
              style: OutlinedButton.styleFrom(foregroundColor: kBad, side: BorderSide(color: kBad.withAlpha(90))),
              icon: const Icon(Icons.logout_rounded),
              label: const Text('Çıkış yap'),
            ),
          ]),
        ),
      ]),
    );
  }

  Widget _stat(String value, String label) => Expanded(
        child: Container(
          margin: const EdgeInsets.symmetric(horizontal: 4),
          padding: const EdgeInsets.symmetric(vertical: 10),
          decoration: BoxDecoration(
            color: Colors.white.withAlpha(24),
            borderRadius: BorderRadius.circular(14),
            border: Border.all(color: Colors.white.withAlpha(40)),
          ),
          child: Column(children: [
            Text(value, style: display(22, color: kGoldSoft)),
            Text(label, textAlign: TextAlign.center, style: const TextStyle(color: Colors.white70, fontSize: 11)),
          ]),
        ),
      );
}

class _InfoRow extends StatelessWidget {
  final IconData icon;
  final String title;
  final String text;

  const _InfoRow({required this.icon, required this.title, required this.text});

  @override
  Widget build(BuildContext context) {
    return Padding(
      padding: const EdgeInsets.only(bottom: 10),
      child: Row(crossAxisAlignment: CrossAxisAlignment.start, children: [
        Container(
          padding: const EdgeInsets.all(9),
          decoration: BoxDecoration(color: kGoldSoft.withAlpha(70), borderRadius: BorderRadius.circular(12)),
          child: Icon(icon, size: 20, color: kGold),
        ),
        const SizedBox(width: 12),
        Expanded(
          child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
            Text(title, style: const TextStyle(fontWeight: FontWeight.w700)),
            Text(text, style: const TextStyle(color: kMuted, fontSize: 13)),
          ]),
        ),
      ]),
    );
  }
}
