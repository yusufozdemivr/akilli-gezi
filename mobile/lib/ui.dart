import 'dart:math' as math;

import 'package:flutter/material.dart';
import 'package:google_fonts/google_fonts.dart';

// ================================================================== renk paleti
// Tarihî İstanbul: lacivert mürekkep, İznik turkuazı, safran altını, parşömen zemin.
const kInk = Color(0xFF10192E);
const kInkSoft = Color(0xFF243352);
const kAccent = Color(0xFF1B6E8C);
const kTurquoise = Color(0xFF2A9D8F);
const kGold = Color(0xFFB7811F);
const kGoldSoft = Color(0xFFE9C46A);
const kBg = Color(0xFFF7F2E8);
const kSurface = Color(0xFFFFFCF6);
const kLine = Color(0xFFE6DCCB);
const kMuted = Color(0xFF6B7280);
const kOk = Color(0xFF2E7D4F);
const kBad = Color(0xFFB23A3A);

/// Her tarihî döneme ait renk geçişi ve sembol. Mekân ve tur kartlarının "görseli" bunlardan üretilir.
class EraPalette {
  final Color from;
  final Color to;
  final IconData icon;

  const EraPalette(this.from, this.to, this.icon);

  LinearGradient get gradient =>
      LinearGradient(colors: [from, to], begin: Alignment.topLeft, end: Alignment.bottomRight);
}

EraPalette eraPalette(String era) {
  switch (era) {
    case 'BYZANTINE':
      return const EraPalette(Color(0xFF3D1F4E), Color(0xFFB7811F), Icons.church);
    case 'OTTOMAN':
      return const EraPalette(Color(0xFF16386B), Color(0xFF2A9D8F), Icons.mosque);
    case 'ROMAN':
      return const EraPalette(Color(0xFF7A2E1C), Color(0xFFD08C3C), Icons.account_balance);
    case 'GENOESE':
      return const EraPalette(Color(0xFF243B4A), Color(0xFF6C8FA0), Icons.fort);
    case 'REPUBLIC':
      return const EraPalette(Color(0xFF8E1B1F), Color(0xFFE05A47), Icons.flag_outlined);
    default:
      return const EraPalette(kInk, kAccent, Icons.account_balance_outlined);
  }
}

// ================================================================== tipografi ve tema
TextStyle display(double size, {Color color = kInk, FontWeight weight = FontWeight.w700, double height = 1.15}) =>
    GoogleFonts.playfairDisplay(fontSize: size, color: color, fontWeight: weight, height: height);

ThemeData buildTheme() {
  final scheme = ColorScheme.fromSeed(
    seedColor: kAccent,
    primary: kAccent,
    secondary: kGold,
    surface: kSurface,
  );
  final base = ThemeData(useMaterial3: true, colorScheme: scheme);
  final text = GoogleFonts.interTextTheme(base.textTheme).apply(bodyColor: kInk, displayColor: kInk);
  return base.copyWith(
    textTheme: text,
    scaffoldBackgroundColor: kBg,
    appBarTheme: AppBarTheme(
      backgroundColor: kBg,
      foregroundColor: kInk,
      elevation: 0,
      scrolledUnderElevation: 0,
      centerTitle: false,
      titleTextStyle: display(22),
    ),
    cardTheme: const CardThemeData(
      color: kSurface,
      elevation: 0,
      margin: EdgeInsets.zero,
      shape: RoundedRectangleBorder(
        borderRadius: BorderRadius.all(Radius.circular(18)),
        side: BorderSide(color: kLine),
      ),
    ),
    inputDecorationTheme: InputDecorationTheme(
      filled: true,
      fillColor: Colors.white,
      contentPadding: const EdgeInsets.symmetric(horizontal: 16, vertical: 14),
      border: OutlineInputBorder(borderRadius: BorderRadius.circular(14), borderSide: const BorderSide(color: kLine)),
      enabledBorder:
          OutlineInputBorder(borderRadius: BorderRadius.circular(14), borderSide: const BorderSide(color: kLine)),
      focusedBorder:
          OutlineInputBorder(borderRadius: BorderRadius.circular(14), borderSide: const BorderSide(color: kAccent, width: 1.6)),
    ),
    filledButtonTheme: FilledButtonThemeData(
      style: FilledButton.styleFrom(
        backgroundColor: kInk,
        foregroundColor: Colors.white,
        padding: const EdgeInsets.symmetric(horizontal: 20, vertical: 14),
        shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(14)),
        textStyle: const TextStyle(fontWeight: FontWeight.w600, fontSize: 15),
      ),
    ),
    outlinedButtonTheme: OutlinedButtonThemeData(
      style: OutlinedButton.styleFrom(
        foregroundColor: kInk,
        side: const BorderSide(color: kLine, width: 1.4),
        padding: const EdgeInsets.symmetric(horizontal: 18, vertical: 12),
        shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(14)),
      ),
    ),
    chipTheme: ChipThemeData(
      backgroundColor: kSurface,
      selectedColor: kInk,
      side: const BorderSide(color: kLine),
      shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(999)),
      labelStyle: const TextStyle(fontWeight: FontWeight.w600, fontSize: 13),
      secondaryLabelStyle: const TextStyle(color: Colors.white, fontWeight: FontWeight.w600, fontSize: 13),
      checkmarkColor: Colors.white,
    ),
    navigationBarTheme: NavigationBarThemeData(
      backgroundColor: kSurface,
      indicatorColor: kGoldSoft.withAlpha(110),
      elevation: 0,
      height: 68,
      labelTextStyle: WidgetStateProperty.all(const TextStyle(fontSize: 12, fontWeight: FontWeight.w600)),
    ),
    dividerTheme: const DividerThemeData(color: kLine, space: 1),
    snackBarTheme: SnackBarThemeData(
      behavior: SnackBarBehavior.floating,
      backgroundColor: kInk,
      shape: RoundedRectangleBorder(borderRadius: BorderRadius.circular(12)),
    ),
  );
}

// ================================================================== etiketler
const categoryLabels = {
  'RELIGIOUS': 'Dini yapı',
  'PALACE': 'Saray',
  'MUSEUM': 'Müze',
  'BAZAAR': 'Çarşı',
  'MONUMENT': 'Anıt',
  'CISTERN': 'Sarnıç',
};

const eraLabels = {
  'ROMAN': 'Roma',
  'BYZANTINE': 'Bizans',
  'GENOESE': 'Ceneviz',
  'OTTOMAN': 'Osmanlı',
  'REPUBLIC': 'Cumhuriyet',
};

const sourceTypeLabels = {
  'PRIMARY': 'Birincil kaynak',
  'PEER_REVIEWED': 'Hakemli kaynak',
  'INSTITUTIONAL': 'Kurumsal kaynak',
  'OTHER': 'Diğer',
};

const bookingStatusLabels = {
  'PENDING_PAYMENT': 'Ödeme bekliyor',
  'CONFIRMED': 'Onaylandı',
  'EXPIRED': 'Süresi doldu',
  'CANCELLED': 'İptal edildi',
  'REFUNDED': 'İade edildi',
  'COMPLETED': 'Tamamlandı',
};

IconData categoryIcon(String c) {
  switch (c) {
    case 'RELIGIOUS':
      return Icons.mosque;
    case 'PALACE':
      return Icons.castle;
    case 'MUSEUM':
      return Icons.museum_outlined;
    case 'BAZAAR':
      return Icons.storefront_outlined;
    case 'CISTERN':
      return Icons.water_drop_outlined;
    default:
      return Icons.account_balance_outlined;
  }
}

Color bookingStatusColor(String s) {
  switch (s) {
    case 'CONFIRMED':
      return kOk;
    case 'PENDING_PAYMENT':
      return kGold;
    case 'COMPLETED':
      return kAccent;
    default:
      return kMuted;
  }
}

// ================================================================== biçimlendirme
const _months = ['Oca', 'Şub', 'Mar', 'Nis', 'May', 'Haz', 'Tem', 'Ağu', 'Eyl', 'Eki', 'Kas', 'Ara'];
const _weekdays = ['Pzt', 'Sal', 'Çar', 'Per', 'Cum', 'Cmt', 'Paz'];

String two(int n) => n.toString().padLeft(2, '0');

String fmtDate(DateTime d) => '${d.day} ${_months[d.month - 1]} ${d.year}, ${two(d.hour)}:${two(d.minute)}';

String fmtDay(DateTime d) => '${d.day} ${_months[d.month - 1]} ${d.year}';

String fmtTime(DateTime d) => '${two(d.hour)}:${two(d.minute)}';

String fmtWeekday(DateTime d) => _weekdays[d.weekday - 1];

String fmtMonth(DateTime d) => _months[d.month - 1];

String fmtMoney(double v, String cur) {
  final fixed = v.toStringAsFixed(2);
  final parts = fixed.split('.');
  final intPart = parts[0];
  final buf = StringBuffer();
  for (var i = 0; i < intPart.length; i++) {
    if (i > 0 && (intPart.length - i) % 3 == 0) buf.write('.');
    buf.write(intPart[i]);
  }
  return '$buf,${parts[1]} $cur';
}

String fmtDistance(double? m) {
  if (m == null) return '';
  if (m < 1000) return '${m.round()} m';
  return '${(m / 1000).toStringAsFixed(1)} km';
}

String fmtMinutes(int min) {
  final h = min ~/ 60;
  final m = min % 60;
  if (h == 0) return '$m dk';
  if (m == 0) return '$h sa';
  return '$h sa $m dk';
}

// ================================================================== desen ve görsel kartlar

/// Sekiz köşeli yıldız (iki üst üste kare) kafesi: İznik çinisi ve Bizans mozaiğini çağrıştıran geometrik desen.
class StarPatternPainter extends CustomPainter {
  final Color color;
  final double cell;

  const StarPatternPainter({this.color = const Color(0x22FFFFFF), this.cell = 46});

  @override
  void paint(Canvas canvas, Size size) {
    final paint = Paint()
      ..color = color
      ..style = PaintingStyle.stroke
      ..strokeWidth = 1.1;
    final r = cell * 0.36;
    for (double y = -cell; y < size.height + cell; y += cell) {
      final row = ((y + cell) / cell).round();
      final offset = row.isOdd ? cell / 2 : 0.0;
      for (double x = -cell; x < size.width + cell; x += cell) {
        final c = Offset(x + offset, y);
        for (final rot in [0.0, math.pi / 4]) {
          final path = Path();
          for (var i = 0; i < 4; i++) {
            final a = rot + i * math.pi / 2 + math.pi / 4;
            final p = c + Offset(math.cos(a) * r, math.sin(a) * r);
            if (i == 0) {
              path.moveTo(p.dx, p.dy);
            } else {
              path.lineTo(p.dx, p.dy);
            }
          }
          path.close();
          canvas.drawPath(path, paint);
        }
        canvas.drawCircle(c, r * 0.28, paint);
      }
    }
  }

  @override
  bool shouldRepaint(covariant StarPatternPainter old) => old.color != color || old.cell != cell;
}

/// Dönem renginde, desenli ve büyük filigran ikonlu görsel alan. Fotoğraf yerine kullanılır.
class PatternArt extends StatelessWidget {
  final String era;
  final IconData? icon;
  final double height;
  final BorderRadius borderRadius;
  final Widget? child;

  const PatternArt({
    super.key,
    required this.era,
    this.icon,
    this.height = 140,
    this.borderRadius = const BorderRadius.all(Radius.circular(18)),
    this.child,
  });

  @override
  Widget build(BuildContext context) {
    final p = eraPalette(era);
    return ClipRRect(
      borderRadius: borderRadius,
      child: Container(
        height: height,
        decoration: BoxDecoration(gradient: p.gradient),
        child: Stack(fit: StackFit.expand, children: [
          const CustomPaint(painter: StarPatternPainter()),
          Positioned(
            right: -height * 0.12,
            bottom: -height * 0.18,
            child: Icon(icon ?? p.icon, size: height * 0.9, color: Colors.white.withAlpha(36)),
          ),
          // alt kısımda metin okunabilirliği için koyulaşma
          const DecoratedBox(
            decoration: BoxDecoration(
              gradient: LinearGradient(
                begin: Alignment.topCenter,
                end: Alignment.bottomCenter,
                colors: [Color(0x00000000), Color(0x66000000)],
                stops: [0.45, 1],
              ),
            ),
          ),
          if (child != null) child!,
        ]),
      ),
    );
  }
}

/// Koyu zemin üstünde yarı saydam etiket.
class GlassChip extends StatelessWidget {
  final String text;
  final IconData? icon;

  const GlassChip(this.text, {super.key, this.icon});

  @override
  Widget build(BuildContext context) {
    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 5),
      decoration: BoxDecoration(
        color: Colors.white.withAlpha(40),
        borderRadius: BorderRadius.circular(999),
        border: Border.all(color: Colors.white.withAlpha(70)),
      ),
      child: Row(mainAxisSize: MainAxisSize.min, children: [
        if (icon != null) ...[Icon(icon, size: 13, color: Colors.white), const SizedBox(width: 4)],
        Text(text, style: const TextStyle(color: Colors.white, fontSize: 12, fontWeight: FontWeight.w600)),
      ]),
    );
  }
}

// ================================================================== ortak bileşenler
class Pill extends StatelessWidget {
  final String text;
  final Color color;
  final IconData? icon;

  const Pill(this.text, {super.key, this.color = kAccent, this.icon});

  @override
  Widget build(BuildContext context) {
    return Container(
      padding: const EdgeInsets.symmetric(horizontal: 10, vertical: 5),
      decoration: BoxDecoration(color: color.withAlpha(26), borderRadius: BorderRadius.circular(999)),
      child: Row(mainAxisSize: MainAxisSize.min, children: [
        if (icon != null) ...[Icon(icon, size: 14, color: color), const SizedBox(width: 4)],
        Text(text, style: TextStyle(color: color, fontSize: 12, fontWeight: FontWeight.w700)),
      ]),
    );
  }
}

class RatingStars extends StatelessWidget {
  final double rating;
  final double size;

  const RatingStars(this.rating, {super.key, this.size = 16});

  @override
  Widget build(BuildContext context) {
    return Row(mainAxisSize: MainAxisSize.min, children: [
      for (var i = 1; i <= 5; i++)
        Icon(
          rating >= i ? Icons.star_rounded : (rating >= i - 0.5 ? Icons.star_half_rounded : Icons.star_outline_rounded),
          size: size,
          color: kGold,
        ),
    ]);
  }
}

class SectionTitle extends StatelessWidget {
  final String text;
  final String? subtitle;
  final Widget? trailing;

  const SectionTitle(this.text, {super.key, this.subtitle, this.trailing});

  @override
  Widget build(BuildContext context) {
    return Padding(
      padding: const EdgeInsets.fromLTRB(0, 26, 0, 12),
      child: Row(crossAxisAlignment: CrossAxisAlignment.end, children: [
        Expanded(
          child: Column(crossAxisAlignment: CrossAxisAlignment.start, children: [
            Text(text, style: display(21)),
            if (subtitle != null)
              Padding(
                padding: const EdgeInsets.only(top: 2),
                child: Text(subtitle!, style: const TextStyle(color: kMuted, fontSize: 13)),
              ),
          ]),
        ),
        if (trailing != null) trailing!,
      ]),
    );
  }
}

/// Bölüm başlıklarının altındaki ince altın çizgi süslemesi.
class GoldRule extends StatelessWidget {
  const GoldRule({super.key});

  @override
  Widget build(BuildContext context) {
    return Row(children: [
      Container(width: 28, height: 3, decoration: BoxDecoration(color: kGold, borderRadius: BorderRadius.circular(2))),
      const SizedBox(width: 4),
      Container(width: 6, height: 3, decoration: BoxDecoration(color: kGoldSoft, borderRadius: BorderRadius.circular(2))),
    ]);
  }
}

class ErrorView extends StatelessWidget {
  final Object error;
  final VoidCallback? onRetry;

  const ErrorView(this.error, {super.key, this.onRetry});

  @override
  Widget build(BuildContext context) {
    return Padding(
      padding: const EdgeInsets.all(28),
      child: Column(mainAxisSize: MainAxisSize.min, children: [
        Container(
          padding: const EdgeInsets.all(14),
          decoration: BoxDecoration(color: kBad.withAlpha(20), shape: BoxShape.circle),
          child: const Icon(Icons.cloud_off_rounded, size: 30, color: kBad),
        ),
        const SizedBox(height: 12),
        Text(error.toString(), textAlign: TextAlign.center, style: const TextStyle(color: kMuted)),
        if (onRetry != null) ...[
          const SizedBox(height: 14),
          OutlinedButton.icon(onPressed: onRetry, icon: const Icon(Icons.refresh), label: const Text('Tekrar dene')),
        ],
      ]),
    );
  }
}

class EmptyView extends StatelessWidget {
  final IconData icon;
  final String title;
  final String? message;

  const EmptyView({super.key, required this.icon, required this.title, this.message});

  @override
  Widget build(BuildContext context) {
    return Padding(
      padding: const EdgeInsets.symmetric(vertical: 48, horizontal: 24),
      child: Column(mainAxisSize: MainAxisSize.min, children: [
        Container(
          padding: const EdgeInsets.all(18),
          decoration: BoxDecoration(color: kGoldSoft.withAlpha(70), shape: BoxShape.circle),
          child: Icon(icon, size: 34, color: kGold),
        ),
        const SizedBox(height: 14),
        Text(title, style: display(19), textAlign: TextAlign.center),
        if (message != null) ...[
          const SizedBox(height: 6),
          Text(message!, textAlign: TextAlign.center, style: const TextStyle(color: kMuted)),
        ],
      ]),
    );
  }
}

class Loading extends StatelessWidget {
  const Loading({super.key});

  @override
  Widget build(BuildContext context) => const Padding(
        padding: EdgeInsets.all(40),
        child: Center(child: CircularProgressIndicator(color: kGold, strokeWidth: 2.6)),
      );
}

void showError(BuildContext context, Object e) {
  ScaffoldMessenger.of(context).showSnackBar(SnackBar(content: Text(e.toString()), backgroundColor: kBad));
}

void showInfo(BuildContext context, String msg) {
  ScaffoldMessenger.of(context).showSnackBar(SnackBar(content: Text(msg)));
}
