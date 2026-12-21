# Cuci Baju

Pengingat langkah mencuci untuk mesin cuci 2 tabung manual. Tiap langkah (isi air, putar tuas, buang air, keringkan, dst.) punya timer. Saat timer habis, alarm berbunyi dan **terus mengingatkan tiap 1 menit sampai kamu menekan "Mulai berikutnya"**, jadi cucian pagi tidak selesai malam.

## Kenapa app Android native, bukan PWA
PWA tidak bisa menjamin alarm bunyi saat di-minimize atau layar mati: browser menidurkan timer, dan alarm terjadwal di web belum didukung andal. App ini memakai `AlarmManager.setAlarmClock`, yang tetap bunyi walau app di-swipe dari recents atau HP dalam Doze.

## Cara pakai
1. Atur langkah dan menit di layar utama (ketuk nama untuk mengganti, `−`/`+` untuk menit).
2. **Mulai cuci**, lalu boleh di-minimize atau layar dimatikan.
3. Alarm bunyi, tekan **Mulai: …** di notifikasi atau di app untuk lanjut ke langkah berikutnya.

## Build
```
./gradlew assembleDebug
```
APK: `app/build/outputs/apk/debug/app-debug.apk`. Android 8.0+ (minSdk 26).

## Catatan
- Izinkan notifikasi saat diminta. Pada HP OPPO/Xiaomi/Vivo, set baterai app ke "Tanpa batasan" kalau alarm pernah telat.
- Alarm dijadwalkan ulang otomatis setelah HP restart.
