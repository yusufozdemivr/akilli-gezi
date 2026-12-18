import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../models.dart';
import '../state.dart';
import '../ui.dart';
import 'cards.dart';
import 'place_detail_screen.dart';

class ExploreScreen extends ConsumerWidget {
  const ExploreScreen({super.key});

  /// Konum takibi olmadığı için yakınlık bildirimi simüle edilir: en yakın mekân, telefon bildirimi görünümünde gösterilir.
  void _simulateNotification(BuildContext context, PlaceSummary p) {
    showGeneralDialog<void>(
      context: context,
      barrierDismissible: true,
      barrierLabel: 'Bildirim',
      barrierColor: Colors.black38,
      transitionDuration: const Duration(milliseconds: 260),
      pageBuilder: (ctx, _, __) => SafeArea(
        child: Align(
          alignment: Alignment.topCenter,
          child: Padding(
            padding: const EdgeInsets.all(12),
            child: Material(
              color: Colors.transparent,
              child: ConstrainedBox(
                constraints: const BoxConstraints(maxWidth: 480),
                child: _NotificationCard(
                  place: p,
                  onOpen: () {
                    Navigator.pop(ctx);
                    Navigator.push(context, MaterialPageRoute(builder: (_) => PlaceDetailScreen(placeId: p.id)));
                  },
                ),
              ),
            ),
          ),
        ),
      ),
      transitionBuilder: (ctx, anim, _, child) => SlideTransition(
        position: Tween(begin: const Offset(0, -1), end: Offset.zero)
            .animate(CurvedAnimation(parent: anim, curve: Curves.easeOutCubic)),
        child: child,
      ),
    );
  }

  @override
  Widget build(BuildContext context, WidgetRef ref) {
    final loc = ref.watch(locationProvider);
    final nearby = ref.watch(nearbyProvider);
    final popular = ref.watch(popularToursProvider);
    final user = ref.watch(authProvider).user;
    final firstName = (user?.fullName ?? '').split(' ').first;

    return Scaffold(
      body: RefreshIndicator(
        color: kGold,
        onRefresh: () async {
          ref.invalidate(nearbyProvider);
          ref.invalidate(popularToursProvider);
        },
        child: CustomScrollView(slivers: [
          // ------------------------------------------------ üst kahraman alanı
          SliverToBoxAdapter(
            child: Container(
              decoration: const BoxDecoration(
                gradient: LinearGradient(
                  colors: [Color(0xFF0B1324), Color(0xFF16386B), Color(0xFF1B6E8C)],
                  begin: Alignment.topLeft,
                  end: Alignment.bottomRight,
                ),
                borderRadius: BorderRadius.vertical(bottom: Radius.circular(32)),
              ),
              child: ClipRRect(
                borderRadius: const BorderRadius.vertical(bottom: Radius.circular(32)),
                child: Stack(children: [
                  const Positioned.fill(child: CustomPaint(painter: StarPatternPainter(color: Color(0x16FFFFFF), cell: 50))),
                  Positioned(
                    right: -40,
                    bottom: -30,
                    child: Icon(Icons.mosque, size: 200, color: Colors.white.withAlpha(18)),
                  ),
                  SafeArea(
                    bottom: false,
                    child: Padding(
                      padding: const EdgeInsets.fromLTRB(20, 18, 20, 24),
                      child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
                        Text('Merhaba${firstName.isEmpty ? '' : ', $firstName'}',
                            style: TextStyle(color: Colors.white.withAlpha(200), fontSize: 15)),
                        const SizedBox(height: 4),
                        Text('Bugün hangi\nhikâyeyi keşfedeceksin?', style: display(30, color: Colors.white, height: 1.15)),
                        const SizedBox(height: 18),
                        _LocationPicker(current: loc, onChanged: (v) => ref.read(locationProvider.notifier).state = v),
                        const SizedBox(height: 12),
                        nearby.maybeWhen(
                          data: (list) => list.isEmpty
                              ? const SizedBox.shrink()
                              : _NearestBanner(place: list.first, onTry: () => _simulateNotification(context, list.first)),
                          orElse: () => const SizedBox.shrink(),
                        ),
                      ]),
                    ),
                  ),
                ]),
              ),
            ),
          ),

          // ------------------------------------------------ yakındaki mekânlar
          SliverPadding(
            padding: const EdgeInsets.symmetric(horizontal: 20),
            sliver: SliverToBoxAdapter(
              child: SectionTitle('Yakınındaki mekânlar', subtitle: 'Uzman onaylı, ${loc.name} çevresinde'),
            ),
          ),
          SliverToBoxAdapter(
            child: nearby.when(
              loading: () => const Loading(),
              error: (e, _) => ErrorView(e, onRetry: () => ref.invalidate(nearbyProvider)),
              data: (list) => SizedBox(
                height: 210,
                child: ListView.separated(
                  scrollDirection: Axis.horizontal,
                  padding: const EdgeInsets.symmetric(horizontal: 20),
                  itemCount: list.length,
                  separatorBuilder: (_, __) => const SizedBox(width: 12),
                  itemBuilder: (_, i) => PlaceArtCard(place: list[i]),
                ),
              ),
            ),
          ),

          // ------------------------------------------------ dönemler
          const SliverPadding(
            padding: EdgeInsets.symmetric(horizontal: 20),
            sliver: SliverToBoxAdapter(child: SectionTitle('Dönemlere göre')),
          ),
          SliverToBoxAdapter(
            child: SizedBox(
              height: 92,
              child: ListView(
                scrollDirection: Axis.horizontal,
                padding: const EdgeInsets.symmetric(horizontal: 20),
                children: [
                  for (final era in const ['ROMAN', 'BYZANTINE', 'GENOESE', 'OTTOMAN'])
                    Padding(
                      padding: const EdgeInsets.only(right: 10),
                      child: _EraTile(era: era, count: nearby.valueOrNull?.where((p) => p.era == era).length ?? 0),
                    ),
                ],
              ),
            ),
          ),

          // ------------------------------------------------ popüler turlar
          const SliverPadding(
            padding: EdgeInsets.symmetric(horizontal: 20),
            sliver: SliverToBoxAdapter(
              child: SectionTitle('Popüler turlar', subtitle: 'Lisansı doğrulanmış acentalardan'),
            ),
          ),
          SliverToBoxAdapter(
            child: popular.when(
              loading: () => const Loading(),
              error: (e, _) => ErrorView(e, onRetry: () => ref.invalidate(popularToursProvider)),
              data: (list) => SizedBox(
                height: 244,
                child: ListView.separated(
                  scrollDirection: Axis.horizontal,
                  padding: const EdgeInsets.symmetric(horizontal: 20),
                  itemCount: list.length,
                  separatorBuilder: (_, __) => const SizedBox(width: 12),
                  itemBuilder: (_, i) => SizedBox(width: 270, child: TourCard(tour: list[i], compact: true)),
                ),
              ),
            ),
          ),

          // ------------------------------------------------ yakın liste
          const SliverPadding(
            padding: EdgeInsets.symmetric(horizontal: 20),
            sliver: SliverToBoxAdapter(child: SectionTitle('Mesafeye göre')),
          ),
          SliverPadding(
            padding: const EdgeInsets.fromLTRB(20, 0, 20, 28),
            sliver: SliverToBoxAdapter(
              child: nearby.maybeWhen(
                data: (list) => Card(
                  child: Padding(
                    padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 6),
                    child: Column(children: [
                      for (var i = 0; i < list.length; i++) ...[
                        if (i > 0) const Divider(),
                        PlaceRow(place: list[i]),
                      ],
                    ]),
                  ),
                ),
                orElse: () => const SizedBox.shrink(),
              ),
            ),
          ),
        ]),
      ),
    );
  }
}

class _LocationPicker extends StatelessWidget {
  final LocationPreset current;
  final ValueChanged<LocationPreset> onChanged;

  const _LocationPicker({required this.current, required this.onChanged});

  @override
  Widget build(BuildContext context) {
    return PopupMenuButton<LocationPreset>(
      onSelected: onChanged,
      itemBuilder: (_) => [
        for (final p in locationPresets)
          PopupMenuItem(
            value: p,
            child: Row(children: [
              Icon(p == current ? Icons.radio_button_checked : Icons.radio_button_unchecked, size: 18, color: kAccent),
              const SizedBox(width: 10),
              Text(p.name),
            ]),
          ),
      ],
      child: Container(
        padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 10),
        decoration: BoxDecoration(
          color: Colors.white.withAlpha(34),
          borderRadius: BorderRadius.circular(14),
          border: Border.all(color: Colors.white.withAlpha(60)),
        ),
        child: Row(mainAxisSize: MainAxisSize.min, children: [
          const Icon(Icons.my_location_rounded, color: kGoldSoft, size: 18),
          const SizedBox(width: 8),
          Text(current.name, style: const TextStyle(color: Colors.white, fontWeight: FontWeight.w600)),
          const SizedBox(width: 6),
          const Icon(Icons.expand_more_rounded, color: Colors.white),
          const SizedBox(width: 8),
          Container(
            padding: const EdgeInsets.symmetric(horizontal: 7, vertical: 2),
            decoration: BoxDecoration(color: kGoldSoft, borderRadius: BorderRadius.circular(6)),
            child: const Text('SİMÜLE', style: TextStyle(color: kInk, fontSize: 9, fontWeight: FontWeight.w800, letterSpacing: .5)),
          ),
        ]),
      ),
    );
  }
}

class _NearestBanner extends StatelessWidget {
  final PlaceSummary place;
  final VoidCallback onTry;

  const _NearestBanner({required this.place, required this.onTry});

  @override
  Widget build(BuildContext context) {
    return Container(
      padding: const EdgeInsets.fromLTRB(14, 10, 8, 10),
      decoration: BoxDecoration(color: Colors.white, borderRadius: BorderRadius.circular(16)),
      child: Row(children: [
        Container(
          padding: const EdgeInsets.all(8),
          decoration: BoxDecoration(color: kGoldSoft.withAlpha(90), shape: BoxShape.circle),
          child: const Icon(Icons.notifications_active_rounded, color: kGold, size: 20),
        ),
        const SizedBox(width: 12),
        Expanded(
          child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
            const Text('En yakın tarihî yapı', style: TextStyle(color: kMuted, fontSize: 12)),
            Text('${place.title} · ${fmtDistance(place.distanceM)}',
                maxLines: 1, overflow: TextOverflow.ellipsis, style: const TextStyle(fontWeight: FontWeight.w700)),
          ]),
        ),
        TextButton(onPressed: onTry, child: const Text('Bildirimi dene')),
      ]),
    );
  }
}

class _NotificationCard extends StatelessWidget {
  final PlaceSummary place;
  final VoidCallback onOpen;

  const _NotificationCard({required this.place, required this.onOpen});

  @override
  Widget build(BuildContext context) {
    final pal = eraPalette(place.era);
    return Container(
      padding: const EdgeInsets.all(14),
      decoration: BoxDecoration(
        color: kSurface,
        borderRadius: BorderRadius.circular(22),
        boxShadow: const [BoxShadow(color: Color(0x33000000), blurRadius: 24, offset: Offset(0, 8))],
      ),
      child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
        Row(children: [
          Container(
            width: 22,
            height: 22,
            decoration: BoxDecoration(color: kInk, borderRadius: BorderRadius.circular(6)),
            child: const Icon(Icons.account_balance_rounded, size: 14, color: kGoldSoft),
          ),
          const SizedBox(width: 8),
          const Text('AKILLI GEZİ', style: TextStyle(fontSize: 11, fontWeight: FontWeight.w700, letterSpacing: .6)),
          const Spacer(),
          const Text('şimdi', style: TextStyle(fontSize: 11, color: kMuted)),
        ]),
        const SizedBox(height: 10),
        Row(crossAxisAlignment: CrossAxisAlignment.start, children: [
          Expanded(
            child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
              Text('📍 ${place.title} ${fmtDistance(place.distanceM)} yakınında',
                  style: const TextStyle(fontWeight: FontWeight.w700, fontSize: 15)),
              const SizedBox(height: 4),
              Text(place.summary, maxLines: 3, overflow: TextOverflow.ellipsis, style: const TextStyle(color: kInkSoft)),
            ]),
          ),
          const SizedBox(width: 10),
          Container(
            width: 52,
            height: 52,
            decoration: BoxDecoration(gradient: pal.gradient, borderRadius: BorderRadius.circular(12)),
            child: Icon(categoryIcon(place.category), color: Colors.white),
          ),
        ]),
        const SizedBox(height: 12),
        Row(children: [
          const Expanded(
            child: Text('Simülasyon · gerçek sürümde geofence olayıyla gelen yerel bildirim',
                style: TextStyle(fontSize: 11, color: kMuted)),
          ),
          FilledButton(
            onPressed: onOpen,
            style: FilledButton.styleFrom(padding: const EdgeInsets.symmetric(horizontal: 16, vertical: 10)),
            child: const Text('Mekânı aç'),
          ),
        ]),
      ]),
    );
  }
}

class _EraTile extends StatelessWidget {
  final String era;
  final int count;

  const _EraTile({required this.era, required this.count});

  @override
  Widget build(BuildContext context) {
    return SizedBox(
      width: 150,
      child: PatternArt(
        era: era,
        height: 92,
        borderRadius: BorderRadius.circular(16),
        child: Padding(
          padding: const EdgeInsets.all(12),
          child: Column(crossAxisAlignment: CrossAxisAlignment.start, mainAxisAlignment: MainAxisAlignment.end, children: [
            Text(eraLabels[era] ?? era, style: display(18, color: Colors.white)),
            Text(count == 0 ? 'Yakında yok' : '$count yakın mekân',
                style: TextStyle(color: Colors.white.withAlpha(210), fontSize: 12)),
          ]),
        ),
      ),
    );
  }
}
