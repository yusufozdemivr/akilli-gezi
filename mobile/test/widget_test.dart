import 'package:akilli_gezi/ui.dart';
import 'package:flutter_test/flutter_test.dart';

void main() {
  test('para biçimi Türkçe ayraçlarla', () {
    expect(fmtMoney(1500, 'TRY'), '1.500,00 TRY');
    expect(fmtMoney(1234567.5, 'EUR'), '1.234.567,50 EUR');
    expect(fmtMoney(80, 'TRY'), '80,00 TRY');
  });

  test('süre ve mesafe biçimi', () {
    expect(fmtMinutes(45), '45 dk');
    expect(fmtMinutes(120), '2 sa');
    expect(fmtMinutes(210), '3 sa 30 dk');
    expect(fmtDistance(420.4), '420 m');
    expect(fmtDistance(1530), '1.5 km');
  });
}
