# Cuci Baju

App Android (Kotlin + Compose) pengingat langkah mencuci untuk mesin cuci 2 tabung manual. Satu modul `app`, package `com.zihadrizkyef.cucibaju`, minSdk 26.

## Berkas
- `Store.kt`: model `Step(title, minutes, group)`, rencana bawaan, dan status proses di SharedPreferences.
- `Engine.kt`: alarm (`AlarmManager.setAlarmClock`) dan notifikasi. Semua perubahan status proses lewat sini.
- `CuciReceiver.kt`: meneruskan alarm, aksi notifikasi, dan `BOOT_COMPLETED` ke `Engine`.
- `MainActivity.kt`: seluruh UI. Membaca status dari SharedPreferences tiap 500 ms.

## Aturan produk
- Teks UI Bahasa Indonesia dan sependek mungkin ("Isi air", "Cuci", "Lanjut").
- UI harus terasa ringkas dan modern: tampilkan 4 tahap (Cuci, Bilas, Pewangi, Kering), detail langkah hanya kalau kartu dibuka.
- Proses bisa dimulai dari tahap atau langkah mana saja.
- "Isi air" (bawaan 4 mnt) dan "Buang air" (15 mnt) berlaku sama di semua tahap: diatur sekali, dikenali dari nama langkah (`Store.withWater`).
- "−1 mnt" / "+1 mnt" saat proses jalan hanya mengubah timer itu, bukan rencana tersimpan. Saat alarm bunyi, "+1 mnt" menghitung mundur lagi.
- Nada alarm bisa dipilih. Suara channel notifikasi tidak bisa diubah, jadi tiap nada memakai channel sendiri (`alarmChannel` di `Engine.kt`).
- "Matikan" menghentikan bunyi tanpa pindah langkah; "Lanjut" yang memindahkan.
- Selama belum dimatikan atau dilanjutkan, alarm mengingatkan ulang tiap 1 menit.

## Hal yang mudah rusak
- Timer tepat waktu butuh `USE_EXACT_ALARM` (API 33+) / `SCHEDULE_EXACT_ALARM` (API 31-32). Tanpa itu app crash saat mulai.
- Data tersimpan pengguna harus tetap terbaca. Kalau format `Step` atau nama bawaan berubah, sesuaikan `decode` / `oldNames` di `Store.kt`.
- Aksi receiver baru harus didaftarkan juga di `AndroidManifest.xml`.

## Build dan tes
```
./gradlew assembleDebug
```
Belum ada unit test. Tes manual: set satu langkah 1 menit, mulai, swipe app dari recents, pastikan notifikasi muncul dan bunyi, ketuk notifikasi (harus membuka app), lalu coba "Lanjut" di layar app.

## Git
Setiap perubahan selalu langsung di-commit dan di-push, tanpa menunggu diminta.

## Rilis
Naikkan `versionCode` dan `versionName` di `app/build.gradle.kts`, build, lalu `gh release create vX.Y` dengan APK `CuciBaju-vX.Y.apk`. APK ditandatangani debug key; ganti key berarti pengguna harus uninstall dulu.
