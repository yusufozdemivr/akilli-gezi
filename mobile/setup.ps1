# Windows (PowerShell): Flutter platform klasörlerini oluşturur ve yerel HTTP erişimini açar.
# Çalıştırma: mobile klasöründe  powershell -ExecutionPolicy Bypass -File .\setup.ps1
$ErrorActionPreference = "Stop"
Set-Location $PSScriptRoot

function Invoke-Flutter([string[]]$FlutterArgs) {
    & flutter @FlutterArgs
    if ($LASTEXITCODE -ne 0) {
        Write-Host "HATA: 'flutter $($FlutterArgs -join ' ')' basarisiz oldu (kod $LASTEXITCODE)." -ForegroundColor Red
        Write-Host "Flutter surumunu kontrol edin: flutter --version  (stable kanal, 3.27 veya ustu gerekli)" -ForegroundColor Red
        exit 1
    }
}

Invoke-Flutter @("create", ".", "--project-name", "akilli_gezi", "--org", "com.akilligezi", "--platforms", "android,web")

# Android 9+ şifresiz HTTP'yi engeller; yerel backend'e (http://10.0.2.2:8080) erişim için izin ver.
$manifest = Join-Path $PSScriptRoot "android\app\src\main\AndroidManifest.xml"
if (Test-Path $manifest) {
    $content = [System.IO.File]::ReadAllText($manifest)
    if ($content -notmatch "usesCleartextTraffic") {
        $content = $content -replace "<application", '<application android:usesCleartextTraffic="true"'
        [System.IO.File]::WriteAllText($manifest, $content)
        Write-Host "Android: usesCleartextTraffic eklendi"
    }
}

Invoke-Flutter @("pub", "get")
Write-Host "Hazir. Calistirmak icin: flutter run -d chrome   (veya bir emulator secin)" -ForegroundColor Green
