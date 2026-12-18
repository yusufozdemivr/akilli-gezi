import 'package:flutter/material.dart';
import 'package:flutter/services.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../models.dart';
import '../state.dart';
import '../ui.dart';

class PlaceDetailScreen extends ConsumerStatefulWidget {
  final int placeId;

  const PlaceDetailScreen({super.key, required this.placeId});

  @override
  ConsumerState<PlaceDetailScreen> createState() => _PlaceDetailScreenState();
}

class _PlaceDetailScreenState extends ConsumerState<PlaceDetailScreen> {
  String? _lang;

  @override
  Widget build(BuildContext context) {
    // Tip açıkça yazılmalı: yeni Dart sürümlerinde `??` sağ tarafındaki ref.watch'a sol tarafın
    // tipini (String?) bağlam olarak veriyor ve sonuç String? çıkıyor.
    final String lang = _lang ?? ref.watch(langProvider);
    final async = ref.watch(placeDetailProvider((widget.placeId, lang)));

    return Scaffold(
      body: async.when(
        loading: () => const SafeArea(child: Loading()),
        error: (e, _) => SafeArea(
          child: Column(children: [
            const Align(alignment: Alignment.centerLeft, child: BackButton()),
            ErrorView(e, onRetry: () => ref.invalidate(placeDetailProvider((widget.placeId, lang)))),
          ]),
        ),
        data: (p) => _content(context, p),
      ),
    );
  }

  Widget _content(BuildContext context, PlaceDetail p) {
    final pal = eraPalette(p.era);
    return CustomScrollView(slivers: [
      SliverAppBar(
        pinned: true,
        expandedHeight: 300,
        backgroundColor: pal.from,
        foregroundColor: Colors.white,
        flexibleSpace: FlexibleSpaceBar(
          background: PatternArt(
            era: p.era,
            icon: categoryIcon(p.category),
            height: 300,
            borderRadius: BorderRadius.zero,
            child: Padding(
              padding: const EdgeInsets.fromLTRB(20, 0, 20, 22),
              child: Column(crossAxisAlignment: CrossAxisAlignment.start, mainAxisAlignment: MainAxisAlignment.end, children: [
                Wrap(spacing: 6, runSpacing: 6, children: [
                  GlassChip(eraLabels[p.era] ?? p.era),
                  GlassChip(categoryLabels[p.category] ?? p.category, icon: categoryIcon(p.category)),
                ]),
                const SizedBox(height: 10),
                Text(p.title, style: display(32, color: Colors.white, height: 1.1)),
              ]),
            ),
          ),
        ),
      ),
      SliverPadding(
        padding: const EdgeInsets.fromLTRB(20, 18, 20, 36),
        sliver: SliverList.list(children: [
          // ---------------------------------------------- uzman onayı
          Container(
            padding: const EdgeInsets.all(14),
            decoration: BoxDecoration(
              color: kOk.withAlpha(18),
              borderRadius: BorderRadius.circular(16),
              border: Border.all(color: kOk.withAlpha(60)),
            ),
            child: Row(children: [
              Container(
                padding: const EdgeInsets.all(8),
                decoration: const BoxDecoration(color: kOk, shape: BoxShape.circle),
                child: const Icon(Icons.verified_user_rounded, color: Colors.white, size: 18),
              ),
              const SizedBox(width: 12),
              Expanded(
                child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
                  const Text('Uzman onaylı içerik', style: TextStyle(color: kOk, fontWeight: FontWeight.w800)),
                  Text(
                    [
                      if (p.verifiedBy != null) p.verifiedBy!,
                      if (p.verifiedAt != null) fmtDay(p.verifiedAt!),
                      'sürüm ${p.version}',
                    ].join(' · '),
                    style: const TextStyle(fontSize: 12, color: kInkSoft),
                  ),
                ]),
              ),
            ]),
          ),
          const SizedBox(height: 16),

          // ---------------------------------------------- bilgi kutuları
          Row(children: [
            Expanded(child: _InfoTile(icon: Icons.schedule_rounded, label: 'Ziyaret', value: '~${fmtMinutes(p.visitMin)}')),
            const SizedBox(width: 10),
            Expanded(child: _InfoTile(icon: Icons.radar, label: 'Bildirim alanı', value: '${p.geofenceRadiusM} m')),
            const SizedBox(width: 10),
            Expanded(child: _InfoTile(icon: Icons.menu_book_rounded, label: 'Kaynak', value: '${p.sources.length}')),
          ]),

          if (p.availableLangs.length > 1) ...[
            const SizedBox(height: 16),
            Align(
              alignment: Alignment.centerLeft,
              child: SegmentedButton<String>(
                segments: p.availableLangs
                    .map((l) => ButtonSegment<String>(value: l, label: Text(l == 'tr' ? 'Türkçe' : (l == 'en' ? 'English' : l.toUpperCase()))))
                    .toList(),
                selected: {p.lang},
                onSelectionChanged: (s) => setState(() => _lang = s.first),
              ),
            ),
          ],

          // ---------------------------------------------- metin
          const SizedBox(height: 20),
          Container(
            padding: const EdgeInsets.only(left: 14),
            decoration: const BoxDecoration(border: Border(left: BorderSide(color: kGold, width: 3))),
            child: Text(p.summary, style: display(19, weight: FontWeight.w500, height: 1.4, color: kInkSoft)),
          ),
          const SizedBox(height: 16),
          Text(p.body, style: const TextStyle(fontSize: 15.5, height: 1.65, color: kInk)),

          // ---------------------------------------------- kaynakça
          const SectionTitle('Kaynakça', subtitle: 'İçerik bu kaynaklara dayanarak uzman tarafından onaylandı'),
          Card(
            child: Column(children: [
              for (var i = 0; i < p.sources.length; i++) ...[
                if (i > 0) const Divider(),
                ListTile(
                  leading: CircleAvatar(
                    radius: 15,
                    backgroundColor: kInk,
                    child: Text('${i + 1}', style: const TextStyle(color: kGoldSoft, fontSize: 12, fontWeight: FontWeight.w700)),
                  ),
                  title: Text(p.sources[i].citation, style: const TextStyle(fontSize: 14, fontWeight: FontWeight.w500)),
                  subtitle: Padding(
                    padding: const EdgeInsets.only(top: 4),
                    child: Wrap(spacing: 6, runSpacing: 4, children: [
                      Pill(
                        sourceTypeLabels[p.sources[i].sourceType] ?? p.sources[i].sourceType,
                        color: p.sources[i].sourceType == 'OTHER' ? kMuted : kOk,
                      ),
                      if (p.sources[i].url != null)
                        Text(p.sources[i].url!, style: const TextStyle(fontSize: 11, color: kAccent)),
                    ]),
                  ),
                  onLongPress: p.sources[i].url == null
                      ? null
                      : () {
                          Clipboard.setData(ClipboardData(text: p.sources[i].url!));
                          showInfo(context, 'Bağlantı kopyalandı');
                        },
                ),
              ],
            ]),
          ),
          const SizedBox(height: 16),
          Row(children: [
            const Icon(Icons.place_outlined, size: 16, color: kMuted),
            const SizedBox(width: 6),
            Text('${p.latitude.toStringAsFixed(4)}, ${p.longitude.toStringAsFixed(4)}',
                style: const TextStyle(fontSize: 12, color: kMuted)),
          ]),
        ]),
      ),
    ]);
  }
}

class _InfoTile extends StatelessWidget {
  final IconData icon;
  final String label;
  final String value;

  const _InfoTile({required this.icon, required this.label, required this.value});

  @override
  Widget build(BuildContext context) {
    return Container(
      padding: const EdgeInsets.all(12),
      decoration: BoxDecoration(
        color: kSurface,
        borderRadius: BorderRadius.circular(14),
        border: Border.all(color: kLine),
      ),
      child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
        Icon(icon, size: 18, color: kGold),
        const SizedBox(height: 6),
        Text(value, style: const TextStyle(fontWeight: FontWeight.w800, fontSize: 15)),
        Text(label, style: const TextStyle(color: kMuted, fontSize: 11)),
      ]),
    );
  }
}
