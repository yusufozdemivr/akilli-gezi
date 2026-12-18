import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../models.dart';
import '../state.dart';
import '../ui.dart';
import 'place_detail_screen.dart';

/// UC-06: konum, süre ve ilgi alanına göre rota. Sıralama deterministik algoritmadır; anlatım şablon tabanlıdır.
class RoutesScreen extends ConsumerStatefulWidget {
  const RoutesScreen({super.key});

  @override
  ConsumerState<RoutesScreen> createState() => _RoutesScreenState();
}

class _RoutesScreenState extends ConsumerState<RoutesScreen> {
  double _minutes = 180;
  final Set<String> _cats = {};
  RouteResult? _result;
  bool _busy = false;

  Future<void> _generate({bool save = false}) async {
    final loc = ref.read(locationProvider);
    setState(() => _busy = true);
    try {
      final r = await ref.read(apiProvider).generateRoute(
            lat: loc.lat,
            lng: loc.lng,
            minutes: _minutes.round(),
            categories: _cats.toList(),
            lang: ref.read(langProvider),
            save: save,
            name: save ? '${loc.name} · ${fmtMinutes(_minutes.round())}' : null,
          );
      if (!mounted) return;
      setState(() => _result = r);
      if (save) {
        ref.invalidate(myRoutesProvider);
        showInfo(context, 'Rota kaydedildi');
      }
    } catch (e) {
      if (mounted) showError(context, e);
    } finally {
      if (mounted) setState(() => _busy = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    final loc = ref.watch(locationProvider);
    final saved = ref.watch(myRoutesProvider);

    return Scaffold(
      body: SafeArea(
        bottom: false,
        child: ListView(padding: const EdgeInsets.fromLTRB(20, 16, 20, 32), children: [
          Text('Rota oluştur', style: display(32)),
          const SizedBox(height: 4),
          const GoldRule(),
          const SizedBox(height: 6),
          const Text('Süreni ve ilgi alanlarını seç; en kısa yürüyüşle en çok yeri gör.', style: TextStyle(color: kMuted)),
          const SizedBox(height: 16),

          // ---------------------------------------------- form
          Container(
            padding: const EdgeInsets.all(18),
            decoration: BoxDecoration(color: kSurface, borderRadius: BorderRadius.circular(22), border: Border.all(color: kLine)),
            child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
              const Text('BAŞLANGIÇ', style: TextStyle(color: kMuted, fontSize: 11, fontWeight: FontWeight.w800, letterSpacing: 1)),
              const SizedBox(height: 8),
              Wrap(spacing: 8, runSpacing: 8, children: [
                for (final p in locationPresets)
                  ChoiceChip(
                    avatar: p == loc ? null : const Icon(Icons.place_outlined, size: 16),
                    label: Text(p.name),
                    selected: p == loc,
                    onSelected: (_) => ref.read(locationProvider.notifier).state = p,
                  ),
              ]),
              const SizedBox(height: 18),
              Row(crossAxisAlignment: CrossAxisAlignment.end, children: [
                const Expanded(
                  child: Text('SÜRE', style: TextStyle(color: kMuted, fontSize: 11, fontWeight: FontWeight.w800, letterSpacing: 1)),
                ),
                Text(fmtMinutes(_minutes.round()), style: display(24)),
              ]),
              SliderTheme(
                data: SliderTheme.of(context).copyWith(
                  activeTrackColor: kGold,
                  thumbColor: kInk,
                  inactiveTrackColor: kLine,
                  overlayColor: kGold.withAlpha(30),
                ),
                child: Slider(
                  value: _minutes,
                  min: 60,
                  max: 480,
                  divisions: 14,
                  onChanged: (v) => setState(() => _minutes = v),
                ),
              ),
              const Text('İLGİ ALANLARI', style: TextStyle(color: kMuted, fontSize: 11, fontWeight: FontWeight.w800, letterSpacing: 1)),
              const SizedBox(height: 8),
              Wrap(spacing: 8, runSpacing: 8, children: [
                for (final e in categoryLabels.entries)
                  FilterChip(
                    avatar: Icon(categoryIcon(e.key), size: 16, color: _cats.contains(e.key) ? Colors.white : kInk),
                    showCheckmark: false,
                    label: Text(e.value),
                    selected: _cats.contains(e.key),
                    onSelected: (on) => setState(() => on ? _cats.add(e.key) : _cats.remove(e.key)),
                  ),
              ]),
              const SizedBox(height: 4),
              Text(_cats.isEmpty ? 'Seçim yapmazsan tüm kategoriler dahil edilir.' : '${_cats.length} kategori seçili',
                  style: const TextStyle(color: kMuted, fontSize: 12)),
              const SizedBox(height: 16),
              SizedBox(
                width: double.infinity,
                child: FilledButton.icon(
                  onPressed: _busy ? null : () => _generate(),
                  icon: _busy
                      ? const SizedBox(width: 18, height: 18, child: CircularProgressIndicator(strokeWidth: 2, color: Colors.white))
                      : const Icon(Icons.alt_route_rounded),
                  label: Text(_busy ? 'Hesaplanıyor…' : 'Rotamı oluştur'),
                ),
              ),
            ]),
          ),

          if (_result != null) ...[
            const SectionTitle('Önerilen rota'),
            RouteView(
              route: _result!,
              onSave: _result!.id != null || _result!.stops.isEmpty || _busy ? null : () => _generate(save: true),
            ),
          ],

          // ---------------------------------------------- kayıtlı rotalar
          const SectionTitle('Kayıtlı rotalarım'),
          saved.when(
            loading: () => const Loading(),
            error: (e, _) => ErrorView(e, onRetry: () => ref.invalidate(myRoutesProvider)),
            data: (list) => list.isEmpty
                ? const Text('Henüz kaydettiğin bir rota yok.', style: TextStyle(color: kMuted))
                : Column(children: [
                    for (final r in list)
                      Padding(
                        padding: const EdgeInsets.only(bottom: 10),
                        child: Material(
                          color: kSurface,
                          borderRadius: BorderRadius.circular(16),
                          child: InkWell(
                            borderRadius: BorderRadius.circular(16),
                            onTap: () => Navigator.push(
                                context, MaterialPageRoute(builder: (_) => SavedRouteScreen(routeId: r.id))),
                            child: Container(
                              padding: const EdgeInsets.all(14),
                              decoration: BoxDecoration(borderRadius: BorderRadius.circular(16), border: Border.all(color: kLine)),
                              child: Row(children: [
                                Container(
                                  width: 44,
                                  height: 44,
                                  decoration: BoxDecoration(color: kGoldSoft.withAlpha(90), borderRadius: BorderRadius.circular(12)),
                                  child: const Icon(Icons.route_rounded, color: kGold),
                                ),
                                const SizedBox(width: 12),
                                Expanded(
                                  child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
                                    Text(r.name, style: const TextStyle(fontWeight: FontWeight.w700)),
                                    Text('${r.stopCount} durak · ${fmtMinutes(r.totalMin)} · ${fmtDay(r.createdAt)}',
                                        style: const TextStyle(color: kMuted, fontSize: 12)),
                                  ]),
                                ),
                                const Icon(Icons.chevron_right_rounded, color: kMuted),
                              ]),
                            ),
                          ),
                        ),
                      ),
                  ]),
          ),
        ]),
      ),
    );
  }
}

class RouteView extends StatelessWidget {
  final RouteResult route;
  final VoidCallback? onSave;

  const RouteView({super.key, required this.route, this.onSave});

  @override
  Widget build(BuildContext context) {
    final r = route;
    if (r.stops.isEmpty) {
      return EmptyView(icon: Icons.wrong_location_outlined, title: 'Rota bulunamadı', message: r.narration);
    }
    return Column(crossAxisAlignment: CrossAxisAlignment.stretch, children: [
      // ---------------------------------------------- özet bandı
      Container(
        padding: const EdgeInsets.all(16),
        decoration: BoxDecoration(
          gradient: const LinearGradient(colors: [kInk, Color(0xFF16386B)], begin: Alignment.topLeft, end: Alignment.bottomRight),
          borderRadius: BorderRadius.circular(20),
        ),
        child: Row(children: [
          _metric('${r.stops.length}', 'durak'),
          _divider(),
          _metric(fmtMinutes(r.totalMin), 'toplam'),
          _divider(),
          _metric(fmtMinutes(r.walkMin), 'yürüyüş'),
        ]),
      ),
      const SizedBox(height: 16),

      // ---------------------------------------------- duraklar
      for (var i = 0; i < r.stops.length; i++) ...[
        _WalkConnector(minutes: r.stops[i].walkMinFromPrev, first: i == 0),
        _StopTile(stop: r.stops[i]),
      ],
      const SizedBox(height: 16),

      // ---------------------------------------------- anlatım
      Container(
        padding: const EdgeInsets.all(16),
        decoration: BoxDecoration(color: kSurface, borderRadius: BorderRadius.circular(18), border: Border.all(color: kLine)),
        child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
          Row(children: [
            const Icon(Icons.auto_stories_outlined, color: kGold),
            const SizedBox(width: 8),
            Expanded(child: Text('Rota anlatımı', style: display(18))),
            Pill(r.narrationSource == 'TEMPLATE' ? 'Onaylı özetlerden' : r.narrationSource, color: kOk, icon: Icons.verified_rounded),
          ]),
          const SizedBox(height: 10),
          Text(r.narration, style: const TextStyle(height: 1.6)),
        ]),
      ),
      if (onSave != null) ...[
        const SizedBox(height: 12),
        OutlinedButton.icon(onPressed: onSave, icon: const Icon(Icons.bookmark_add_outlined), label: const Text('Rotayı kaydet')),
      ],
    ]);
  }

  Widget _metric(String value, String label) => Expanded(
        child: Column(children: [
          Text(value, style: display(20, color: Colors.white)),
          Text(label, style: const TextStyle(color: Colors.white70, fontSize: 12)),
        ]),
      );

  Widget _divider() => Container(width: 1, height: 34, color: Colors.white24);
}

class _WalkConnector extends StatelessWidget {
  final int minutes;
  final bool first;

  const _WalkConnector({required this.minutes, required this.first});

  @override
  Widget build(BuildContext context) {
    return Padding(
      padding: const EdgeInsets.only(left: 21),
      child: Row(children: [
        Container(width: 2, height: 34, color: kLine),
        const SizedBox(width: 18),
        const Icon(Icons.directions_walk_rounded, size: 16, color: kMuted),
        const SizedBox(width: 4),
        Text('$minutes dk yürüyüş${first ? ' (başlangıçtan)' : ''}', style: const TextStyle(color: kMuted, fontSize: 12)),
      ]),
    );
  }
}

class _StopTile extends StatelessWidget {
  final RouteStop stop;

  const _StopTile({required this.stop});

  @override
  Widget build(BuildContext context) {
    final pal = eraPalette(stop.era);
    return InkWell(
      borderRadius: BorderRadius.circular(16),
      onTap: () => Navigator.push(context, MaterialPageRoute(builder: (_) => PlaceDetailScreen(placeId: stop.placeId))),
      child: Container(
        padding: const EdgeInsets.all(10),
        decoration: BoxDecoration(color: kSurface, borderRadius: BorderRadius.circular(16), border: Border.all(color: kLine)),
        child: Row(children: [
          Container(
            width: 24,
            height: 24,
            alignment: Alignment.center,
            decoration: BoxDecoration(gradient: pal.gradient, shape: BoxShape.circle),
            child: Text('${stop.seq}', style: const TextStyle(color: Colors.white, fontWeight: FontWeight.w800, fontSize: 12)),
          ),
          const SizedBox(width: 12),
          Expanded(
            child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
              Text(stop.title, style: const TextStyle(fontWeight: FontWeight.w700)),
              Text('${eraLabels[stop.era] ?? stop.era} · ${categoryLabels[stop.category] ?? stop.category}',
                  style: const TextStyle(color: kMuted, fontSize: 12)),
            ]),
          ),
          Pill('${stop.visitMin} dk', icon: Icons.hourglass_bottom_rounded, color: kGold),
        ]),
      ),
    );
  }
}

class SavedRouteScreen extends ConsumerStatefulWidget {
  final int routeId;

  const SavedRouteScreen({super.key, required this.routeId});

  @override
  ConsumerState<SavedRouteScreen> createState() => _SavedRouteScreenState();
}

class _SavedRouteScreenState extends ConsumerState<SavedRouteScreen> {
  late final Future<RouteResult> _future;

  @override
  void initState() {
    super.initState();
    _future = ref.read(apiProvider).route(widget.routeId, ref.read(langProvider));
  }

  Future<void> _delete() async {
    try {
      await ref.read(apiProvider).deleteRoute(widget.routeId);
      ref.invalidate(myRoutesProvider);
      if (mounted) Navigator.pop(context);
    } catch (e) {
      if (mounted) showError(context, e);
    }
  }

  @override
  Widget build(BuildContext context) {
    return Scaffold(
      appBar: AppBar(title: const Text('Kayıtlı rota'), actions: [
        IconButton(icon: const Icon(Icons.delete_outline_rounded), tooltip: 'Sil', onPressed: _delete),
      ]),
      body: FutureBuilder<RouteResult>(
        future: _future,
        builder: (context, snap) {
          if (snap.hasError) return ErrorView(snap.error!);
          if (!snap.hasData) return const Loading();
          return ListView(padding: const EdgeInsets.fromLTRB(20, 4, 20, 28), children: [
            Text(snap.data!.name, style: display(24)),
            const SizedBox(height: 14),
            RouteView(route: snap.data!),
          ]);
        },
      ),
    );
  }
}
