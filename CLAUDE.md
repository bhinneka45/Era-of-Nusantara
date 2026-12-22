# Age of Nusantara

Game strategi real-time orisinal untuk Android, bertema kerajaan Nusantara.

## Aturan
- Semua teks di game berbahasa Indonesia.
- Gambar, suara, dan nama buatan sendiri; jangan menyalin aset game lain.
- Harus jalan di mode portrait dan landscape.
- Logika game di `inti/` (Kotlin murni, wajib ada uji); tampilan di `app/`.
- Kerjakan per tahap, lalu berhenti dan minta konfirmasi.

## Uji dan build
`gradle :inti:test :app:assembleDebug` (dijalankan GitHub Actions; APK ada di Releases `uji`).
`app/uji.keystore` hanya untuk build uji, jangan dipakai untuk rilis resmi.
