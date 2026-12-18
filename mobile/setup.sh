#!/usr/bin/env bash
# macOS / Linux: Flutter platform klasörlerini (android/, ios/, web/) oluşturur ve yerel HTTP erişimini açar.
# lib/ ve pubspec.yaml'a dokunmaz: flutter create mevcut dosyaların üzerine yazmaz.
set -e
cd "$(dirname "$0")"

flutter create . --project-name akilli_gezi --org com.akilligezi --platforms android,ios,web

# Android 9+ şifresiz HTTP'yi engeller; yerel backend'e (http://10.0.2.2:8080) erişim için izin ver.
MANIFEST=android/app/src/main/AndroidManifest.xml
if [ -f "$MANIFEST" ] && ! grep -q usesCleartextTraffic "$MANIFEST"; then
  sed -i.bak 's/<application/<application android:usesCleartextTraffic="true"/' "$MANIFEST"
  rm -f "$MANIFEST.bak"
  echo "Android: usesCleartextTraffic eklendi"
fi

# iOS: yerel ağdaki HTTP sunucusuna izin ver (yalnızca macOS'ta plutil vardır).
PLIST=ios/Runner/Info.plist
if command -v plutil >/dev/null 2>&1 && [ -f "$PLIST" ] && ! grep -q NSAppTransportSecurity "$PLIST"; then
  plutil -insert NSAppTransportSecurity -json '{"NSAllowsLocalNetworking":true,"NSAllowsArbitraryLoads":true}' "$PLIST"
  echo "iOS: NSAppTransportSecurity eklendi"
fi

flutter pub get
echo "Hazır. Çalıştırmak için: flutter run -d chrome   (veya bir emülatör seçin)"
