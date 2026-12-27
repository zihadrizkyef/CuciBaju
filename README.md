# Cuci Baju

Pengingat langkah mencuci untuk mesin cuci 2 tabung manual. Tiap langkah (isi air, putar tuas, buang air, keringkan, dst.) punya timer. Saat timer habis, alarm berbunyi dan **terus mengingatkan tiap 1 menit sampai kamu menekan "Matikan" atau "Lanjut"**, jadi cucian pagi tidak selesai malam.

## Kenapa app Android native, bukan PWA
PWA tidak bisa menjamin alarm bunyi saat di-minimize atau layar mati: browser menidurkan timer, dan alarm terjadwal di web belum didukung andal. App ini memakai `AlarmManager.setAlarmClock`, yang tetap bunyi walau app di-swipe dari recents atau HP dalam Doze.

## Cara pakai
1. Atur lama **Isi air** dan **Buang air** sekali (berlaku di semua tahap), lalu ketuk kartu tahap (Cuci, Bilas, Pewangi, Kering) untuk mengatur langkah dan menitnya.
2. **Mulai dari awal**, atau ▶ di tahap/langkah tertentu, lalu boleh di-minimize atau layar dimatikan.
3. Alarm bunyi: **Matikan** menghentikan bunyi tanpa pindah langkah, **Lanjut** memulai langkah berikutnya.
4. **−1 / +1 mnt** untuk kalibrasi cepat timer yang sedang jalan.

## Build
```
./gradlew assembleDebug
```
APK: `app/build/outputs/apk/debug/app-debug.apk`. Android 8.0+ (minSdk 26).

## Catatan
- Izinkan notifikasi saat diminta. Pada HP OPPO/Xiaomi/Vivo, set baterai app ke "Tanpa batasan" kalau alarm pernah telat.
- Alarm dijadwalkan ulang otomatis setelah HP restart.
