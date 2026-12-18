import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../models.dart';
import '../state.dart';
import '../ui.dart';
import 'checkout_screen.dart';

class BookingsScreen extends ConsumerStatefulWidget {
  const BookingsScreen({super.key});

  @override
  ConsumerState<BookingsScreen> createState() => _BookingsScreenState();
}

class _BookingsScreenState extends ConsumerState<BookingsScreen> {
  bool _active = true;

  static bool _isActive(Booking b) => b.status == 'PENDING_PAYMENT' || b.status == 'CONFIRMED';

  Future<void> _cancel(Booking b) async {
    final ok = await showDialog<bool>(
      context: context,
      builder: (ctx) => AlertDialog(
        title: const Text('Rezervasyonu iptal et'),
        content: Text(b.status == 'CONFIRMED'
            ? 'Ödemen iade edilecek ve koltuklar serbest bırakılacak.'
            : 'Tutulan koltuklar serbest bırakılacak.'),
        actions: [
          TextButton(onPressed: () => Navigator.pop(ctx, false), child: const Text('Vazgeç')),
          FilledButton(
            style: FilledButton.styleFrom(backgroundColor: kBad),
            onPressed: () => Navigator.pop(ctx, true),
            child: const Text('İptal et'),
          ),
        ],
      ),
    );
    if (ok != true) return;
    try {
      final r = await ref.read(apiProvider).cancelBooking(b.id);
      ref.invalidate(myBookingsProvider);
      if (mounted) showInfo(context, 'Durum: ${bookingStatusLabels[r.status] ?? r.status}');
    } catch (e) {
      if (mounted) showError(context, e);
    }
  }

  Future<void> _review(Booking b) async {
    int rating = 5;
    final comment = TextEditingController();
    final ok = await showModalBottomSheet<bool>(
      context: context,
      isScrollControlled: true,
      backgroundColor: kSurface,
      shape: const RoundedRectangleBorder(borderRadius: BorderRadius.vertical(top: Radius.circular(24))),
      builder: (ctx) => StatefulBuilder(
        builder: (ctx, setLocal) => Padding(
          padding: EdgeInsets.fromLTRB(20, 20, 20, 20 + MediaQuery.of(ctx).viewInsets.bottom),
          child: Column(mainAxisSize: MainAxisSize.min, crossAxisAlignment: CrossAxisAlignment.start, children: [
            Text('Turu değerlendir', style: display(22)),
            const SizedBox(height: 4),
            Text(b.tourTitle, style: const TextStyle(color: kMuted)),
            const SizedBox(height: 14),
            Row(mainAxisAlignment: MainAxisAlignment.center, children: [
              for (var i = 1; i <= 5; i++)
                IconButton(
                  onPressed: () => setLocal(() => rating = i),
                  icon: Icon(i <= rating ? Icons.star_rounded : Icons.star_outline_rounded, color: kGold, size: 40),
                ),
            ]),
            const SizedBox(height: 8),
            TextField(
              controller: comment,
              maxLines: 3,
              maxLength: 1000,
              decoration: const InputDecoration(hintText: 'Deneyimini paylaş (isteğe bağlı)'),
            ),
            const SizedBox(height: 8),
            SizedBox(
              width: double.infinity,
              child: FilledButton(onPressed: () => Navigator.pop(ctx, true), child: const Text('Gönder')),
            ),
          ]),
        ),
      ),
    );
    final text = comment.text.trim();
    comment.dispose();
    if (ok != true) return;
    try {
      await ref.read(apiProvider).reviewBooking(b.id, rating, text.isEmpty ? null : text);
      ref.invalidate(myBookingsProvider);
      if (mounted) showInfo(context, 'Değerlendirmen için teşekkürler');
    } catch (e) {
      if (mounted) showError(context, e);
    }
  }

  void _ticket(Booking b) {
    showDialog<void>(
      context: context,
      builder: (_) => Dialog(
        backgroundColor: Colors.transparent,
        insetPadding: const EdgeInsets.all(20),
        child: ConstrainedBox(constraints: const BoxConstraints(maxWidth: 440), child: TicketCard(booking: b)),
      ),
    );
  }

  @override
  Widget build(BuildContext context) {
    final async = ref.watch(myBookingsProvider);
    return Scaffold(
      body: SafeArea(
        bottom: false,
        child: RefreshIndicator(
          color: kGold,
          onRefresh: () async => ref.invalidate(myBookingsProvider),
          child: ListView(padding: const EdgeInsets.fromLTRB(20, 16, 20, 28), children: [
            Text('Biletlerim', style: display(32)),
            const SizedBox(height: 4),
            const GoldRule(),
            const SizedBox(height: 16),
            SegmentedButton<bool>(
              segments: const [
                ButtonSegment(value: true, label: Text('Aktif'), icon: Icon(Icons.event_available_rounded)),
                ButtonSegment(value: false, label: Text('Geçmiş'), icon: Icon(Icons.history_rounded)),
              ],
              selected: {_active},
              onSelectionChanged: (s) => setState(() => _active = s.first),
            ),
            const SizedBox(height: 16),
            ...async.when<List<Widget>>(
              loading: () => <Widget>[const Loading()],
              error: (e, _) => <Widget>[ErrorView(e, onRetry: () => ref.invalidate(myBookingsProvider))],
              data: (all) {
                final list = all.where((b) => _isActive(b) == _active).toList();
                if (list.isEmpty) {
                  return <Widget>[
                    EmptyView(
                      icon: _active ? Icons.confirmation_number_outlined : Icons.history_rounded,
                      title: _active ? 'Aktif rezervasyon yok' : 'Geçmiş rezervasyon yok',
                      message: _active ? 'Turlar sekmesinden bir tur seçip rezervasyon yapabilirsin.' : null,
                    ),
                  ];
                }
                return <Widget>[
                  for (final b in list)
                    Padding(
                      padding: const EdgeInsets.only(bottom: 14),
                      child: _BookingCard(
                        booking: b,
                        onPay: () async {
                          await Navigator.push(context, MaterialPageRoute(builder: (_) => CheckoutScreen(bookingId: b.id)));
                          ref.invalidate(myBookingsProvider);
                        },
                        onTicket: () => _ticket(b),
                        onReview: () => _review(b),
                        onCancel: () => _cancel(b),
                      ),
                    ),
                ];
              },
            ),
          ]),
        ),
      ),
    );
  }
}

class _BookingCard extends StatelessWidget {
  final Booking booking;
  final VoidCallback onPay;
  final VoidCallback onTicket;
  final VoidCallback onReview;
  final VoidCallback onCancel;

  const _BookingCard({
    required this.booking,
    required this.onPay,
    required this.onTicket,
    required this.onReview,
    required this.onCancel,
  });

  @override
  Widget build(BuildContext context) {
    final b = booking;
    final color = bookingStatusColor(b.status);
    final dim = !(b.status == 'PENDING_PAYMENT' || b.status == 'CONFIRMED' || b.status == 'COMPLETED');
    return Container(
      decoration: BoxDecoration(color: kSurface, borderRadius: BorderRadius.circular(20), border: Border.all(color: kLine)),
      clipBehavior: Clip.antiAlias,
      child: IntrinsicHeight(
        child: Row(crossAxisAlignment: CrossAxisAlignment.stretch, children: [
          // tarih bloğu
          Container(
            width: 76,
            decoration: BoxDecoration(
              gradient: dim ? null : const LinearGradient(colors: [kInk, kInkSoft], begin: Alignment.topCenter, end: Alignment.bottomCenter),
              color: dim ? kBg : null,
            ),
            child: Column(mainAxisAlignment: MainAxisAlignment.center, children: [
              Text(fmtMonth(b.sessionStartAt).toUpperCase(),
                  style: TextStyle(color: dim ? kMuted : kGoldSoft, fontSize: 12, fontWeight: FontWeight.w800, letterSpacing: 1)),
              Text('${b.sessionStartAt.day}', style: display(30, color: dim ? kMuted : Colors.white)),
              Text(fmtTime(b.sessionStartAt), style: TextStyle(color: dim ? kMuted : Colors.white70, fontSize: 12)),
            ]),
          ),
          Expanded(
            child: Padding(
              padding: const EdgeInsets.fromLTRB(14, 12, 12, 10),
              child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
                Row(crossAxisAlignment: CrossAxisAlignment.start, children: [
                  Expanded(
                    child: Text(b.tourTitle,
                        maxLines: 2, overflow: TextOverflow.ellipsis, style: const TextStyle(fontWeight: FontWeight.w800, fontSize: 15)),
                  ),
                  const SizedBox(width: 8),
                  Pill(bookingStatusLabels[b.status] ?? b.status, color: color),
                ]),
                const SizedBox(height: 6),
                Text('${b.participants} kişi · ${fmtMoney(b.totalAmount, b.currency)}', style: const TextStyle(fontSize: 13)),
                Text('${b.code} · ${b.agencyName}', style: const TextStyle(color: kMuted, fontSize: 12)),
                if (b.reviewed)
                  const Padding(
                    padding: EdgeInsets.only(top: 6),
                    child: Row(children: [
                      Icon(Icons.check_circle_rounded, size: 14, color: kOk),
                      SizedBox(width: 4),
                      Text('Değerlendirdin, teşekkürler', style: TextStyle(color: kOk, fontSize: 12, fontWeight: FontWeight.w600)),
                    ]),
                  ),
                if (b.canPay || b.status == 'CONFIRMED' || b.canReview || b.canCancel) ...[
                  const SizedBox(height: 8),
                  Wrap(spacing: 6, runSpacing: 4, children: [
                    if (b.canPay)
                      FilledButton(
                        onPressed: onPay,
                        style: FilledButton.styleFrom(backgroundColor: kGold, padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 8)),
                        child: const Text('Öde'),
                      ),
                    if (b.status == 'CONFIRMED')
                      FilledButton.icon(
                        onPressed: onTicket,
                        style: FilledButton.styleFrom(padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 8)),
                        icon: const Icon(Icons.qr_code_2_rounded, size: 18),
                        label: const Text('Bilet'),
                      ),
                    if (b.canReview)
                      FilledButton.icon(
                        onPressed: onReview,
                        style: FilledButton.styleFrom(backgroundColor: kGold, padding: const EdgeInsets.symmetric(horizontal: 14, vertical: 8)),
                        icon: const Icon(Icons.star_rounded, size: 18),
                        label: const Text('Değerlendir'),
                      ),
                    if (b.canCancel)
                      TextButton(
                        onPressed: onCancel,
                        style: TextButton.styleFrom(foregroundColor: kBad),
                        child: const Text('İptal et'),
                      ),
                  ]),
                ],
              ]),
            ),
          ),
        ]),
      ),
    );
  }
}
