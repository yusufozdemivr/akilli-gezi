import 'dart:async';

import 'package:flutter/material.dart';
import 'package:flutter_riverpod/flutter_riverpod.dart';

import '../models.dart';
import '../state.dart';
import '../ui.dart';

/// UC-03 adım 3–6: koltuk tutulmuş rezervasyonun ödemesi. Ödeme sağlayıcısı simüle edilir.
class CheckoutScreen extends ConsumerStatefulWidget {
  final int bookingId;

  const CheckoutScreen({super.key, required this.bookingId});

  @override
  ConsumerState<CheckoutScreen> createState() => _CheckoutScreenState();
}

class _CheckoutScreenState extends ConsumerState<CheckoutScreen> {
  static const _holdSeconds = 15 * 60;

  Booking? _booking;
  Object? _error;
  bool _busy = false;
  Timer? _timer;

  @override
  void initState() {
    super.initState();
    _load();
    _timer = Timer.periodic(const Duration(seconds: 1), (_) {
      if (mounted) setState(() {});
    });
  }

  @override
  void dispose() {
    _timer?.cancel();
    super.dispose();
  }

  Future<void> _load() async {
    try {
      final b = await ref.read(apiProvider).booking(widget.bookingId);
      if (mounted) setState(() => _booking = b);
    } catch (e) {
      if (mounted) setState(() => _error = e);
    }
  }

  Future<void> _pay(bool success) async {
    setState(() => _busy = true);
    try {
      final api = ref.read(apiProvider);
      final providerRef = await api.checkout(widget.bookingId);
      final status = await api.mockPay(providerRef, success);
      await _load();
      ref.invalidate(myBookingsProvider);
      if (!mounted) return;
      if (status == 'CONFIRMED') {
        showInfo(context, 'Ödeme alındı, rezervasyon onaylandı');
      } else {
        showError(context, 'Ödeme başarısız. Süre dolmadan tekrar deneyebilirsiniz.');
      }
    } catch (e) {
      if (mounted) showError(context, e);
      await _load();
    } finally {
      if (mounted) setState(() => _busy = false);
    }
  }

  @override
  Widget build(BuildContext context) {
    final b = _booking;
    return Scaffold(
      appBar: AppBar(title: Text(b?.status == 'CONFIRMED' ? 'Biletin hazır' : 'Ödeme')),
      body: b == null
          ? (_error != null ? ErrorView(_error!, onRetry: _load) : const Loading())
          : ListView(padding: const EdgeInsets.fromLTRB(20, 8, 20, 28), children: [
              if (b.status == 'CONFIRMED') ...[
                TicketCard(booking: b),
                const SizedBox(height: 16),
                const Text('Bileti istediğin zaman "Biletlerim" sekmesinden açabilirsin.',
                    textAlign: TextAlign.center, style: TextStyle(color: kMuted)),
              ] else ...[
                _Summary(booking: b),
                const SizedBox(height: 16),
                if (b.status == 'PENDING_PAYMENT' && b.holdExpiresAt != null) _holdTimer(b.holdExpiresAt!),
                if (b.status == 'PENDING_PAYMENT') ...[
                  const SizedBox(height: 16),
                  _providerCard(b),
                ],
                if (b.status == 'EXPIRED')
                  const EmptyView(
                    icon: Icons.timer_off_rounded,
                    title: 'Süre doldu',
                    message: 'Koltuklar serbest bırakıldı. Tur sayfasından yeniden rezervasyon yapabilirsin.',
                  ),
              ],
            ]),
    );
  }

  Widget _holdTimer(DateTime until) {
    final left = until.difference(DateTime.now());
    final secs = left.isNegative ? 0 : left.inSeconds;
    final fraction = (secs / _holdSeconds).clamp(0.0, 1.0);
    final urgent = secs < 120;
    final color = urgent ? kBad : kGold;
    return Container(
      padding: const EdgeInsets.all(16),
      decoration: BoxDecoration(color: color.withAlpha(20), borderRadius: BorderRadius.circular(16)),
      child: Column(children: [
        Row(children: [
          Icon(Icons.timer_outlined, color: color),
          const SizedBox(width: 10),
          const Expanded(child: Text('Koltukların senin için tutuluyor', style: TextStyle(fontWeight: FontWeight.w600))),
          Text('${two(secs ~/ 60)}:${two(secs % 60)}',
              style: TextStyle(color: color, fontWeight: FontWeight.w800, fontSize: 20, fontFeatures: const [FontFeature.tabularFigures()])),
        ]),
        const SizedBox(height: 10),
        ClipRRect(
          borderRadius: BorderRadius.circular(99),
          child: LinearProgressIndicator(value: fraction, minHeight: 6, color: color, backgroundColor: color.withAlpha(40)),
        ),
      ]),
    );
  }

  Widget _providerCard(Booking b) {
    return Container(
      padding: const EdgeInsets.all(18),
      decoration: BoxDecoration(color: kSurface, borderRadius: BorderRadius.circular(20), border: Border.all(color: kLine)),
      child: Column(crossAxisAlignment: CrossAxisAlignment.stretch, children: [
        Row(children: [
          const Icon(Icons.shield_outlined, color: kAccent),
          const SizedBox(width: 8),
          Text('Güvenli ödeme', style: display(18)),
          const Spacer(),
          const Pill('SİMÜLASYON', color: kGold),
        ]),
        const SizedBox(height: 14),
        // Kart görünümlü bilgi alanı: veri girişi YOK, yalnızca sağlayıcı ekranını temsil eder.
        Container(
          height: 150,
          padding: const EdgeInsets.all(18),
          decoration: BoxDecoration(
            gradient: const LinearGradient(colors: [kInk, kInkSoft], begin: Alignment.topLeft, end: Alignment.bottomRight),
            borderRadius: BorderRadius.circular(16),
          ),
          child: Stack(children: [
            const Positioned.fill(child: CustomPaint(painter: StarPatternPainter(color: Color(0x12FFFFFF), cell: 36))),
            Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
              const Row(children: [
                Icon(Icons.memory_rounded, color: kGoldSoft, size: 30),
                Spacer(),
                Text('3-D SECURE', style: TextStyle(color: Colors.white70, fontSize: 11, fontWeight: FontWeight.w700, letterSpacing: 1)),
              ]),
              const Spacer(),
              const Text('••••  ••••  ••••  ••••',
                  style: TextStyle(color: Colors.white, fontSize: 18, letterSpacing: 2, fontWeight: FontWeight.w600)),
              const SizedBox(height: 8),
              Text(fmtMoney(b.totalAmount, b.currency),
                  style: const TextStyle(color: kGoldSoft, fontWeight: FontWeight.w800, fontSize: 16)),
            ]),
          ]),
        ),
        const SizedBox(height: 12),
        const Text(
          'Gerçek sürümde ödeme kuruluşunun 3-D Secure sayfası açılır. Kart bilgisi uygulamaya ve sunucuya hiç '
          'girmez. Rezervasyonu kesinleştiren şey, sağlayıcının imzalı webhook çağrısıdır.',
          style: TextStyle(fontSize: 12, color: kMuted, height: 1.45),
        ),
        const SizedBox(height: 16),
        FilledButton.icon(
          onPressed: _busy || !b.canPay ? null : () => _pay(true),
          icon: const Icon(Icons.lock_rounded),
          label: Text(_busy ? 'İşleniyor…' : '${fmtMoney(b.totalAmount, b.currency)} öde'),
        ),
        const SizedBox(height: 8),
        TextButton(
          onPressed: _busy || !b.canPay ? null : () => _pay(false),
          child: const Text('Başarısız ödemeyi dene'),
        ),
      ]),
    );
  }
}

class _Summary extends StatelessWidget {
  final Booking booking;

  const _Summary({required this.booking});

  @override
  Widget build(BuildContext context) {
    final b = booking;
    return Container(
      padding: const EdgeInsets.all(18),
      decoration: BoxDecoration(color: kSurface, borderRadius: BorderRadius.circular(20), border: Border.all(color: kLine)),
      child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
        Row(children: [
          Expanded(child: Text(b.tourTitle, style: display(20))),
          Pill(bookingStatusLabels[b.status] ?? b.status, color: bookingStatusColor(b.status)),
        ]),
        const SizedBox(height: 4),
        Text(b.agencyName, style: const TextStyle(color: kMuted)),
        const Divider(height: 28),
        _row(Icons.event_rounded, 'Tarih', fmtDate(b.sessionStartAt)),
        _row(Icons.group_outlined, 'Katılımcı', '${b.participants} kişi'),
        _row(Icons.confirmation_number_outlined, 'Rezervasyon kodu', b.code),
        const Divider(height: 28),
        Row(children: [
          const Text('Toplam', style: TextStyle(fontWeight: FontWeight.w600)),
          const Spacer(),
          Text(fmtMoney(b.totalAmount, b.currency), style: display(24)),
        ]),
        const Text('Tutar sunucuda hesaplanır.', style: TextStyle(fontSize: 11, color: kMuted)),
      ]),
    );
  }

  Widget _row(IconData icon, String label, String value) => Padding(
        padding: const EdgeInsets.symmetric(vertical: 5),
        child: Row(children: [
          Icon(icon, size: 18, color: kMuted),
          const SizedBox(width: 10),
          Text(label, style: const TextStyle(color: kMuted)),
          const Spacer(),
          Text(value, style: const TextStyle(fontWeight: FontWeight.w600)),
        ]),
      );
}

/// Bilet: üst kısım dönem renginde desenli, alt kısım bilgiler; arada yırtma çizgisi ve yan çentikler.
class TicketCard extends StatelessWidget {
  final Booking booking;

  const TicketCard({super.key, required this.booking});

  @override
  Widget build(BuildContext context) {
    final b = booking;
    return Container(
      decoration: BoxDecoration(
        borderRadius: BorderRadius.circular(24),
        boxShadow: const [BoxShadow(color: Color(0x26000000), blurRadius: 24, offset: Offset(0, 10))],
      ),
      child: ClipRRect(
        borderRadius: BorderRadius.circular(24),
        child: Column(mainAxisSize: MainAxisSize.min, crossAxisAlignment: CrossAxisAlignment.stretch, children: [
          // ---------------------------------------------- üst
          Container(
            padding: const EdgeInsets.fromLTRB(22, 22, 22, 26),
            decoration: const BoxDecoration(
              gradient: LinearGradient(colors: [Color(0xFF0B1324), Color(0xFF16386B)], begin: Alignment.topLeft, end: Alignment.bottomRight),
            ),
            child: Stack(children: [
              const Positioned.fill(child: CustomPaint(painter: StarPatternPainter(color: Color(0x14FFFFFF), cell: 40))),
              Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
                Row(children: [
                  const Icon(Icons.account_balance_rounded, color: kGoldSoft, size: 20),
                  const SizedBox(width: 8),
                  const Text('AKILLI GEZİ · BİLET',
                      style: TextStyle(color: Colors.white70, fontSize: 11, fontWeight: FontWeight.w700, letterSpacing: 1.2)),
                  const Spacer(),
                  Container(
                    padding: const EdgeInsets.symmetric(horizontal: 8, vertical: 3),
                    decoration: BoxDecoration(color: kOk, borderRadius: BorderRadius.circular(6)),
                    child: const Text('ONAYLI', style: TextStyle(color: Colors.white, fontSize: 10, fontWeight: FontWeight.w800)),
                  ),
                ]),
                const SizedBox(height: 16),
                Text(b.tourTitle, style: display(22, color: Colors.white)),
                const SizedBox(height: 4),
                Text(b.agencyName, style: const TextStyle(color: Colors.white70, fontSize: 13)),
              ]),
            ]),
          ),
          // ---------------------------------------------- yırtma çizgisi
          Container(
            color: kSurface,
            height: 24,
            child: Stack(clipBehavior: Clip.none, children: [
              const Positioned(left: -12, top: 0, child: CircleAvatar(radius: 12, backgroundColor: kBg)),
              const Positioned(right: -12, top: 0, child: CircleAvatar(radius: 12, backgroundColor: kBg)),
              Center(
                child: Padding(
                  padding: const EdgeInsets.symmetric(horizontal: 22),
                  child: LayoutBuilder(builder: (_, c) {
                    final n = (c.maxWidth / 10).floor();
                    return Row(
                      mainAxisAlignment: MainAxisAlignment.spaceBetween,
                      children: List.generate(n, (_) => Container(width: 5, height: 1.5, color: kLine)),
                    );
                  }),
                ),
              ),
            ]),
          ),
          // ---------------------------------------------- alt
          Container(
            color: kSurface,
            padding: const EdgeInsets.fromLTRB(22, 6, 22, 22),
            child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
              Row(children: [
                Expanded(child: _field('TARİH', fmtDay(b.sessionStartAt))),
                Expanded(child: _field('SAAT', fmtTime(b.sessionStartAt))),
                Expanded(child: _field('KİŞİ', '${b.participants}')),
              ]),
              const SizedBox(height: 14),
              _field('REHBER', b.guideName ?? 'Atanacak'),
              const SizedBox(height: 18),
              Center(
                child: Container(
                  padding: const EdgeInsets.symmetric(horizontal: 18, vertical: 12),
                  decoration: BoxDecoration(color: kBg, borderRadius: BorderRadius.circular(14), border: Border.all(color: kLine)),
                  child: Column(children: [
                    const Text('REZERVASYON KODU', style: TextStyle(color: kMuted, fontSize: 10, letterSpacing: 1.2, fontWeight: FontWeight.w700)),
                    const SizedBox(height: 4),
                    Text(b.code,
                        style: const TextStyle(fontSize: 28, fontWeight: FontWeight.w800, letterSpacing: 3, fontFamily: 'monospace')),
                  ]),
                ),
              ),
              const SizedBox(height: 10),
              const Center(child: Text('Bu kodu turun başında rehberine göster.', style: TextStyle(color: kMuted, fontSize: 12))),
            ]),
          ),
        ]),
      ),
    );
  }

  Widget _field(String label, String value) => Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
        Text(label, style: const TextStyle(color: kMuted, fontSize: 10, letterSpacing: 1.1, fontWeight: FontWeight.w700)),
        const SizedBox(height: 2),
        Text(value, style: const TextStyle(fontWeight: FontWeight.w700, fontSize: 15)),
      ]);
}
