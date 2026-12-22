# Progres pengembangan

Terakhir diperbarui: 2026-12-22

## Status sekarang
**Tahap 1 selesai dibangun, menunggu pemilik mencoba di HP.** Tahap 2 belum dimulai dan menunggu konfirmasi.

APK: https://github.com/bhinneka45/Era-of-Nusantara/releases/tag/uji

## Rencana

### Tahap 1: peta dan kamera
- [x] Peta Nusantara 192 x 74 petak (laut, pantai, dataran, hutan, gunung)
- [x] Penanda 7 kerajaan
- [x] Geser, cubit zoom, ketuk untuk info
- [x] Portrait dan landscape
- [x] APK otomatis lewat GitHub Actions
- [ ] Dicoba di HP oleh pemilik

### Tahap 2: warga dan sumber daya
- [ ] Layar pilih wilayah di peta Nusantara (Sriwijaya, Majapahit, Singasari, dan lainnya)
- [ ] Peta wilayah yang rinci, mulai dari satu wilayah dulu
- [ ] Pilih warga, perintahkan jalan (cari jalur, hindari laut dan gunung)
- [ ] Kumpulkan kayu, makanan, emas, batu
- [ ] Tampilan jumlah sumber daya

### Tahap 3: bangunan
- [ ] Rumah (batas penduduk), barak, lumbung
- [ ] Melatih warga dan prajurit

### Tahap 4: pertempuran
- [ ] Menyerang, darah, mati, merobohkan bangunan

### Tahap 5: lawan komputer
- [ ] AI membangun dan menyerang
- [ ] Menang dan kalah, pilih kerajaan

### Tahap 6: polesan
- [ ] Naik zaman, simpan game, suara, menu

## Keputusan
- Permainan berlangsung di peta per wilayah kerajaan, bukan di seluruh Nusantara. Peta Nusantara menjadi layar pemilihan wilayah. Peta yang lebih besar dipertimbangkan setelah semua tahap selesai.

## Keputusan terbuka
- Belum ditentukan: bonus tiap kerajaan, apakah antarpulau butuh kapal (dan di tahap berapa).
- Kerajaan yang ditandai berasal dari zaman berbeda; ini disengaja sebagai game, bukan peta sejarah.

## Kendala yang pernah dihadapi
| Kendala | Penyelesaian |
|---|---|
| Repositori memakai SHA-256, `actions/checkout@v4` gagal ("couldn't find remote ref") | Clone manual di workflow. Jangan diganti kembali ke `actions/checkout`. |
| Lingkungan kerja AI tidak punya Android SDK dan tidak bisa mengunduh paket | APK dibangun di GitHub Actions. Logika `inti/` bisa diuji lokal dengan `kotlin-compiler-embeddable` dari folder `lib` Gradle. |
| `gh release view` (GraphQL) ditolak di sesi Claude Code | Pakai `gh api repos/bhinneka45/era-of-nusantara/releases/tags/uji`. |

## Keterbatasan yang diketahui
- Tampilan belum pernah dijalankan di HP atau emulator oleh AI.
- Garis pantai disederhanakan; pulau kecil banyak yang tidak ada.
- Belum ada simpan game (hanya posisi kamera saat aplikasi dibuat ulang).

## Catatan kerja (terbaru di atas)
- **2026-12-22** (Claude Sonnet 5.6): menambah `PERMINTAAN.md`; mencatat keputusan peta per wilayah. Belum ada perubahan kode.
- **2026-12-22** (Claude Sonnet 5.6): menambah `AGENTS.md` dan `PROGRES.md`.
- **2026-12-22** (Claude Sonnet 5.6): Tahap 1. Uji `inti` lulus secara lokal, build APK di GitHub berhasil.
