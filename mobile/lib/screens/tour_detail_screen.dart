import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../models.dart';
import '../state.dart';
import '../ui.dart';
import 'checkout_screen.dart';
import 'place_detail_screen.dart';

class TourDetailScreen extends ConsumerStatefulWidget {
  final int tourId;

  const TourDetailScreen({super.key, required this.tourId});

  @override
  ConsumerState<TourDetailScreen> createState() => _TourDetailScreenState();
}

class _TourDetailScreenState extends ConsumerState<TourDetailScreen> {
  int? _sessionId;
  int _participants = 1;
  bool _busy = false;

  Future<void> _book(TourDetail t) async {
    if (_sessionId == null) return;
    setState(() => _busy = true);
    try {
      final booking = await ref.read(apiProvider).createBooking(_sessionId!, _participants);
      ref.invalidate(myBookingsProvider);
      ref.invalidate(tourDetailProvider(widget.tourId));
      if (!mounted) return;
      await Navigator.push(context, MaterialPageRoute(builder: (_) => CheckoutScreen(bookingId: booking.id)));
    } catch (e) {
      if (mounted) showError(context, e);
      ref.invalidate(tourDetailProvider(widget.tourId));
    } finally {
      if (mounted) setState(() => _busy = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    final async = ref.watch(tourDetailProvider(widget.tourId));
    return Scaffold(
      body: async.when(
        loading: () => const SafeArea(child: Loading()),
        error: (e, _) => SafeArea(
          child: Column(children: [
            const Align(alignment: Alignment.centerLeft, child: BackButton()),
            ErrorView(e, onRetry: () => ref.invalidate(tourDetailProvider(widget.tourId))),
          ]),
        ),
        data: (t) => _content(t),
      ),
      bottomNavigationBar: async.maybeWhen(data: (t) => _bookingBar(t), orElse: () => null),
    );
  }

  Widget _content(TourDetail t) {
    SessionDto? selected;
    for (final s in t.sessions) {
      if (s.id == _sessionId) selected = s;
    }
    final pal = eraPalette(t.coverEra);

    return CustomScrollView(slivers: [
      SliverAppBar(
        pinned: true,
        expandedHeight: 260,
        backgroundColor: pal.from,
        foregroundColor: Colors.white,
        flexibleSpace: FlexibleSpaceBar(
          background: PatternArt(
            era: t.coverEra,
            icon: categoryIcon(t.coverCategory),
            height: 260,
            borderRadius: BorderRadius.zero,
            child: Padding(
              padding: const EdgeInsets.fromLTRB(20, 0, 20, 20),
              child: Column(crossAxisAlignment: CrossAxisAlignment.start, mainAxisAlignment: MainAxisAlignment.end, children: [
                Wrap(spacing: 6, runSpacing: 6, children: [
                  GlassChip(t.city, icon: Icons.location_city_rounded),
                  GlassChip('${t.places.length} durak', icon: Icons.place_outlined),
                  if (t.ratingAvg != null) GlassChip('${t.ratingAvg}', icon: Icons.star_rounded),
                ]),
                const SizedBox(height: 10),
                Text(t.title, style: display(28, color: Colors.white, height: 1.12)),
              ]),
            ),
          ),
        ),
      ),
      SliverPadding(
        padding: const EdgeInsets.fromLTRB(20, 18, 20, 28),
        sliver: SliverList.list(children: [
          // ---------------------------------------------- acenta
          Row(children: [
            CircleAvatar(
              radius: 20,
              backgroundColor: kInk,
              child: Text(t.agencyName[0], style: const TextStyle(color: kGoldSoft, fontWeight: FontWeight.w800)),
            ),
            const SizedBox(width: 12),
            Expanded(
              child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
                Row(children: [
                  Flexible(child: Text(t.agencyName, style: const TextStyle(fontWeight: FontWeight.w700))),
                  if (t.agencyVerified) ...[
                    const SizedBox(width: 4),
                    const Icon(Icons.verified_rounded, size: 16, color: kAccent),
                  ],
                ]),
                Text('TÜRSAB ${t.agencyLicenseNo}', style: const TextStyle(color: kMuted, fontSize: 12)),
              ]),
            ),
          ]),
          const SizedBox(height: 16),
          Row(children: [
            Expanded(child: _Stat(icon: Icons.schedule_rounded, value: fmtMinutes(t.durationMin), label: 'Süre')),
            const SizedBox(width: 10),
            Expanded(child: _Stat(icon: Icons.translate_rounded, value: t.languages.join(' · ').toUpperCase(), label: 'Diller')),
            const SizedBox(width: 10),
            Expanded(
              child: _Stat(
                icon: Icons.star_rounded,
                value: t.ratingAvg == null ? '—' : '${t.ratingAvg}',
                label: '${t.reviewCount} yorum',
              ),
            ),
          ]),
          const SizedBox(height: 18),
          Text(t.description, style: const TextStyle(height: 1.6, fontSize: 15)),

          // ---------------------------------------------- güzergâh (zaman çizelgesi)
          const SectionTitle('Güzergâh'),
          for (var i = 0; i < t.places.length; i++)
            _TimelineStop(
              stop: t.places[i],
              isLast: i == t.places.length - 1,
              onTap: () => Navigator.push(
                  context, MaterialPageRoute(builder: (_) => PlaceDetailScreen(placeId: t.places[i].placeId))),
            ),

          // ---------------------------------------------- seanslar
          const SectionTitle('Tarih seç', subtitle: 'Koltuklar rezervasyonda 15 dakika tutulur'),
          if (t.sessions.isEmpty)
            const EmptyView(icon: Icons.event_busy_rounded, title: 'Yaklaşan seans yok')
          else
            SizedBox(
              height: 128,
              child: ListView.separated(
                scrollDirection: Axis.horizontal,
                itemCount: t.sessions.length,
                separatorBuilder: (_, __) => const SizedBox(width: 10),
                itemBuilder: (_, i) {
                  final s = t.sessions[i];
                  return _SessionCard(
                    session: s,
                    selected: s.id == _sessionId,
                    onTap: s.seatsLeft == 0
                        ? null
                        : () => setState(() {
                              _sessionId = s.id;
                              if (_participants > s.seatsLeft) _participants = s.seatsLeft;
                            }),
                  );
                },
              ),
            ),
          if (selected != null) ...[
            const SizedBox(height: 14),
            Container(
              padding: const EdgeInsets.all(14),
              decoration: BoxDecoration(color: kSurface, borderRadius: BorderRadius.circular(16), border: Border.all(color: kLine)),
              child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
                Row(children: [
                  const Icon(Icons.badge_outlined, size: 18, color: kMuted),
                  const SizedBox(width: 8),
                  Expanded(
                    child: Text(
                      selected.guideName == null
                          ? 'Rehber henüz atanmadı'
                          : 'Rehber: ${selected.guideName}${selected.guideVerified ? ' · lisans doğrulandı' : ''}',
                      style: const TextStyle(fontSize: 13),
                    ),
                  ),
                ]),
                const Divider(height: 24),
                Row(children: [
                  const Expanded(child: Text('Kişi sayısı', style: TextStyle(fontWeight: FontWeight.w700))),
                  IconButton.outlined(
                    onPressed: _participants > 1 ? () => setState(() => _participants--) : null,
                    icon: const Icon(Icons.remove),
                  ),
                  SizedBox(
                    width: 44,
                    child: Text('$_participants',
                        textAlign: TextAlign.center, style: const TextStyle(fontSize: 20, fontWeight: FontWeight.w800)),
                  ),
                  IconButton.outlined(
                    onPressed: (_participants < 10 && _participants < selected.seatsLeft)
                        ? () => setState(() => _participants++)
                        : null,
                    icon: const Icon(Icons.add),
                  ),
                ]),
              ]),
            ),
          ],

          // ---------------------------------------------- değerlendirmeler
          SectionTitle('Değerlendirmeler',
              trailing: t.ratingAvg == null ? null : RatingStars(t.ratingAvg!, size: 18)),
          if (t.reviews.isEmpty)
            const Text('Henüz değerlendirme yok. Yalnızca turu tamamlayan katılımcılar puan verebilir.',
                style: TextStyle(color: kMuted))
          else
            for (final r in t.reviews)
              Padding(
                padding: const EdgeInsets.only(bottom: 10),
                child: Container(
                  padding: const EdgeInsets.all(14),
                  decoration: BoxDecoration(color: kSurface, borderRadius: BorderRadius.circular(16), border: Border.all(color: kLine)),
                  child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
                    Row(children: [
                      CircleAvatar(
                        radius: 15,
                        backgroundColor: kGoldSoft.withAlpha(120),
                        child: Text(r.authorName[0], style: const TextStyle(color: kInk, fontWeight: FontWeight.w700, fontSize: 13)),
                      ),
                      const SizedBox(width: 10),
                      Expanded(
                        child: Text('${r.authorName}${r.countryCode == null ? '' : ' · ${r.countryCode}'}',
                            style: const TextStyle(fontWeight: FontWeight.w600)),
                      ),
                      RatingStars(r.rating.toDouble(), size: 15),
                    ]),
                    if (r.comment != null) ...[
                      const SizedBox(height: 8),
                      Text(r.comment!, style: const TextStyle(height: 1.5)),
                    ],
                    const SizedBox(height: 6),
                    const Text('Doğrulanmış katılımcı', style: TextStyle(color: kOk, fontSize: 11, fontWeight: FontWeight.w600)),
                  ]),
                ),
              ),
        ]),
      ),
    ]);
  }

  Widget _bookingBar(TourDetail t) {
    final total = t.basePrice * _participants;
    return Container(
      decoration: const BoxDecoration(
        color: kSurface,
        border: Border(top: BorderSide(color: kLine)),
        boxShadow: [BoxShadow(color: Color(0x14000000), blurRadius: 16, offset: Offset(0, -4))],
      ),
      child: SafeArea(
        child: Padding(
          padding: const EdgeInsets.fromLTRB(20, 12, 20, 12),
          child: Row(children: [
            Expanded(
              child: Column(mainAxisSize: MainAxisSize.min, crossAxisAlignment: CrossAxisAlignment.start, children: [
                Text(_sessionId == null ? '${fmtMoney(t.basePrice, t.currency)} / kişi' : 'Toplam · $_participants kişi',
                    style: const TextStyle(fontSize: 12, color: kMuted)),
                Text(fmtMoney(total, t.currency), style: const TextStyle(fontSize: 20, fontWeight: FontWeight.w800)),
              ]),
            ),
            FilledButton.icon(
              onPressed: (_sessionId == null || _busy) ? null : () => _book(t),
              icon: const Icon(Icons.event_seat_rounded),
              label: Text(_busy ? 'Tutuluyor…' : (_sessionId == null ? 'Tarih seç' : 'Rezerve et')),
            ),
          ]),
        ),
      ),
    );
  }
}

class _Stat extends StatelessWidget {
  final IconData icon;
  final String value;
  final String label;

  const _Stat({required this.icon, required this.value, required this.label});

  @override
  Widget build(BuildContext context) {
    return Container(
      padding: const EdgeInsets.all(12),
      decoration: BoxDecoration(color: kSurface, borderRadius: BorderRadius.circular(14), border: Border.all(color: kLine)),
      child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
        Icon(icon, size: 18, color: kGold),
        const SizedBox(height: 6),
        Text(value, maxLines: 1, overflow: TextOverflow.ellipsis, style: const TextStyle(fontWeight: FontWeight.w800)),
        Text(label, style: const TextStyle(color: kMuted, fontSize: 11)),
      ]),
    );
  }
}

class _TimelineStop extends StatelessWidget {
  final TourPlace stop;
  final bool isLast;
  final VoidCallback onTap;

  const _TimelineStop({required this.stop, required this.isLast, required this.onTap});

  @override
  Widget build(BuildContext context) {
    final pal = eraPalette(stop.era);
    return IntrinsicHeight(
      child: Row(crossAxisAlignment: CrossAxisAlignment.stretch, children: [
        SizedBox(
          width: 36,
          child: Column(children: [
            Container(
              width: 32,
              height: 32,
              alignment: Alignment.center,
              decoration: BoxDecoration(gradient: pal.gradient, shape: BoxShape.circle),
              child: Text('${stop.seq}', style: const TextStyle(color: Colors.white, fontWeight: FontWeight.w800)),
            ),
            if (!isLast)
              Expanded(
                child: Container(width: 2, margin: const EdgeInsets.symmetric(vertical: 4), color: kLine),
              ),
          ]),
        ),
        const SizedBox(width: 12),
        Expanded(
          child: Padding(
            padding: EdgeInsets.only(bottom: isLast ? 0 : 14),
            child: InkWell(
              borderRadius: BorderRadius.circular(14),
              onTap: onTap,
              child: Container(
                padding: const EdgeInsets.all(12),
                decoration: BoxDecoration(color: kSurface, borderRadius: BorderRadius.circular(14), border: Border.all(color: kLine)),
                child: Row(children: [
                  Expanded(
                    child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
                      Text(stop.title, style: const TextStyle(fontWeight: FontWeight.w700)),
                      const SizedBox(height: 2),
                      Text('${eraLabels[stop.era] ?? stop.era} · ${categoryLabels[stop.category] ?? stop.category}',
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
    );
  }
}

class _SessionCard extends StatelessWidget {
  final SessionDto session;
  final bool selected;
  final VoidCallback? onTap;

  const _SessionCard({required this.session, required this.selected, this.onTap});

  @override
  Widget build(BuildContext context) {
    final s = session;
    final full = s.seatsLeft == 0;
    final fg = selected ? Colors.white : (full ? kMuted : kInk);
    return InkWell(
      borderRadius: BorderRadius.circular(18),
      onTap: onTap,
      child: AnimatedContainer(
        duration: const Duration(milliseconds: 180),
        width: 104,
        padding: const EdgeInsets.symmetric(vertical: 12, horizontal: 10),
        decoration: BoxDecoration(
          color: selected ? kInk : (full ? kBg : kSurface),
          borderRadius: BorderRadius.circular(18),
          border: Border.all(color: selected ? kInk : kLine, width: 1.4),
        ),
        child: Column(mainAxisAlignment: MainAxisAlignment.center, children: [
          Text('${fmtWeekday(s.startAt)} · ${fmtMonth(s.startAt)}',
              style: TextStyle(color: selected ? kGoldSoft : kMuted, fontSize: 11, fontWeight: FontWeight.w700)),
          Text('${s.startAt.day}', style: display(30, color: fg)),
          Text(fmtTime(s.startAt), style: TextStyle(color: fg, fontWeight: FontWeight.w600, fontSize: 13)),
          const SizedBox(height: 4),
          Text(
            full ? 'Dolu' : '${s.seatsLeft} koltuk',
            style: TextStyle(
              color: selected ? Colors.white70 : (full ? kBad : (s.seatsLeft <= 3 ? kGold : kOk)),
              fontSize: 11,
              fontWeight: FontWeight.w700,
            ),
          ),
        ]),
      ),
    );
  }
}
