import 'package:flutter/material.dart';

import '../models.dart';
import '../ui.dart';
import 'place_detail_screen.dart';
import 'tour_detail_screen.dart';

/// Yatay listelerde kullanılan büyük mekân kartı: dönem renginde desenli görsel + başlık.
class PlaceArtCard extends StatelessWidget {
  final PlaceSummary place;
  final double width;

  const PlaceArtCard({super.key, required this.place, this.width = 230});

  @override
  Widget build(BuildContext context) {
    final p = place;
    return SizedBox(
      width: width,
      child: GestureDetector(
        onTap: () => Navigator.push(context, MaterialPageRoute(builder: (_) => PlaceDetailScreen(placeId: p.id))),
        child: PatternArt(
          era: p.era,
          icon: categoryIcon(p.category),
          height: 210,
          child: Padding(
            padding: const EdgeInsets.all(14),
            child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
              Row(children: [
                GlassChip(eraLabels[p.era] ?? p.era),
                const Spacer(),
                if (p.distanceM != null) GlassChip(fmtDistance(p.distanceM), icon: Icons.near_me_rounded),
              ]),
              const Spacer(),
              Text(p.title,
                  maxLines: 2,
                  overflow: TextOverflow.ellipsis,
                  style: display(21, color: Colors.white, height: 1.1)),
              const SizedBox(height: 4),
              Text(
                '${categoryLabels[p.category] ?? p.category} · ~${fmtMinutes(p.visitMin)}',
                style: TextStyle(color: Colors.white.withAlpha(215), fontSize: 12, fontWeight: FontWeight.w500),
              ),
            ]),
          ),
        ),
      ),
    );
  }
}

/// Dikey listelerde kullanılan sade mekân satırı.
class PlaceRow extends StatelessWidget {
  final PlaceSummary place;

  const PlaceRow({super.key, required this.place});

  @override
  Widget build(BuildContext context) {
    final p = place;
    final pal = eraPalette(p.era);
    return InkWell(
      borderRadius: BorderRadius.circular(16),
      onTap: () => Navigator.push(context, MaterialPageRoute(builder: (_) => PlaceDetailScreen(placeId: p.id))),
      child: Padding(
        padding: const EdgeInsets.symmetric(vertical: 8),
        child: Row(children: [
          Container(
            width: 52,
            height: 52,
            decoration: BoxDecoration(gradient: pal.gradient, borderRadius: BorderRadius.circular(14)),
            child: Icon(categoryIcon(p.category), color: Colors.white),
          ),
          const SizedBox(width: 14),
          Expanded(
            child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
              Text(p.title, style: const TextStyle(fontWeight: FontWeight.w700, fontSize: 15)),
              const SizedBox(height: 2),
              Text(p.summary, maxLines: 1, overflow: TextOverflow.ellipsis, style: const TextStyle(color: kMuted, fontSize: 13)),
            ]),
          ),
          const SizedBox(width: 10),
          Text(fmtDistance(p.distanceM), style: const TextStyle(color: kAccent, fontWeight: FontWeight.w700, fontSize: 13)),
        ]),
      ),
    );
  }
}

/// Tur kartı: kapak görseli turun ilk mekânının dönem rengindedir.
class TourCard extends StatelessWidget {
  final TourSummary tour;
  final bool compact;

  const TourCard({super.key, required this.tour, this.compact = false});

  @override
  Widget build(BuildContext context) {
    final t = tour;
    return Card(
      clipBehavior: Clip.antiAlias,
      child: InkWell(
        onTap: () => Navigator.push(context, MaterialPageRoute(builder: (_) => TourDetailScreen(tourId: t.id))),
        child: Column(crossAxisAlignment: CrossAxisAlignment.stretch, mainAxisSize: MainAxisSize.min, children: [
          PatternArt(
            era: t.coverEra,
            icon: categoryIcon(t.coverCategory),
            height: compact ? 110 : 130,
            borderRadius: BorderRadius.zero,
            child: Padding(
              padding: const EdgeInsets.all(12),
              child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
                Row(children: [
                  if (t.ratingAvg != null) GlassChip('${t.ratingAvg}  (${t.reviewCount})', icon: Icons.star_rounded),
                  const Spacer(),
                  GlassChip('${t.placeCount} durak', icon: Icons.place_outlined),
                ]),
                const Spacer(),
                Text(t.title,
                    maxLines: 2,
                    overflow: TextOverflow.ellipsis,
                    style: display(compact ? 17 : 20, color: Colors.white, height: 1.15)),
              ]),
            ),
          ),
          Padding(
            padding: const EdgeInsets.fromLTRB(14, 12, 14, 14),
            child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
              Row(children: [
                if (t.agencyVerified) const Icon(Icons.verified_rounded, size: 16, color: kAccent),
                if (t.agencyVerified) const SizedBox(width: 4),
                Expanded(
                  child: Text(t.agencyName,
                      maxLines: 1,
                      overflow: TextOverflow.ellipsis,
                      style: const TextStyle(color: kMuted, fontSize: 13, fontWeight: FontWeight.w500)),
                ),
              ]),
              const SizedBox(height: 10),
              Row(children: [
                const Icon(Icons.schedule_rounded, size: 15, color: kMuted),
                const SizedBox(width: 4),
                Text(fmtMinutes(t.durationMin), style: const TextStyle(fontSize: 13)),
                const SizedBox(width: 12),
                const Icon(Icons.translate_rounded, size: 15, color: kMuted),
                const SizedBox(width: 4),
                Flexible(
                  child: Text(t.languages.join(' · ').toUpperCase(),
                      maxLines: 1, overflow: TextOverflow.ellipsis, style: const TextStyle(fontSize: 13)),
                ),
              ]),
              const SizedBox(height: 10),
              Row(crossAxisAlignment: CrossAxisAlignment.end, children: [
                Expanded(
                  child: Text(
                    t.nextSessionAt == null ? 'Uygun seans yok' : 'İlk seans ${fmtDay(t.nextSessionAt!)}',
                    style: const TextStyle(fontSize: 12, color: kMuted),
                  ),
                ),
                Column(crossAxisAlignment: CrossAxisAlignment.end, children: [
                  const Text('kişi başı', style: TextStyle(fontSize: 10, color: kMuted)),
                  Text(fmtMoney(t.basePrice, t.currency),
                      style: const TextStyle(fontWeight: FontWeight.w800, color: kInk, fontSize: 16)),
                ]),
              ]),
            ]),
          ),
        ]),
      ),
    );
  }
}
