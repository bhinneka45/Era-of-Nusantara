# Age of Nusantara

**Baca `AGENTS.md`, `PERMINTAAN.md`, dan `PROGRES.md` sebelum mulai, dan perbarui `PROGRES.md` setiap ada perubahan; catat permintaan pemilik di `PERMINTAAN.md`.**

@AGENTS.md

Game strategi real-time orisinal untuk Android, bertema kerajaan Nusantara.

## Aturan
- Semua teks di game berbahasa Indonesia.
- Gambar dan suara diutamakan buatan sendiri; aset berlisensi bebas boleh (catat di `ASET.md`). Jangan menyalin aset game lain.
- Harus jalan di mode portrait dan landscape.
- Logika game di `inti/` (Kotlin murni, wajib ada uji); tampilan di `app/`.
- Kerjakan per tahap, lalu berhenti dan minta konfirmasi.

## Uji dan build
`gradle :inti:test :app:assembleRelease` (dijalankan GitHub Actions; APK ada di Releases `uji`).
`app/uji.keystore` hanya untuk build uji, jangan dipakai untuk rilis resmi.
