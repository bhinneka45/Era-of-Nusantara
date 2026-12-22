# Progres pengembangan

Terakhir diperbarui: 2026-12-22

## Status sekarang
**Revisi grafis (skala dan ciri kerajaan) selesai dibangun, menunggu pemilik mencoba di HP.** Tahap 2b menunggu konfirmasi.

APK: https://github.com/bhinneka45/Era-of-Nusantara/releases/tag/uji

## Rencana

### Tahap 1: peta dan kamera
- [x] Peta Nusantara 192 x 74 petak (laut, pantai, dataran, hutan, gunung)
- [x] Penanda 7 kerajaan
- [x] Geser, cubit zoom, ketuk untuk info
- [x] Portrait dan landscape
- [x] APK otomatis lewat GitHub Actions
- [x] Dicoba di HP oleh pemilik

### Tahap 2a: wilayah Sumatera dan warga
- [x] Peta Nusantara punya tombol untuk bermain di Sumatera
- [x] Peta Sumatera 120 x 120 petak: Bukit Barisan, Danau Toba, sungai Musi, Batanghari, Kampar
- [x] Ibu kota Sriwijaya (pemain) dan Melayu (calon lawan)
- [x] 6 warga: pilih satu, blok banyak, pilih semua, seret ke tujuan
- [x] Cari jalur A*; sungai dan hutan memperlambat
- [x] Dicoba di HP oleh pemilik

### Tahap grafis
- [x] Tampilan isometrik di layar wilayah (peta Nusantara masih gaya lama)
- [x] Sprite warga 8 arah dengan animasi jalan; pohon, kelapa, gunung, rumah panggung, candi
- [x] Tekstur tanah dan tepian halus; skala orang simbolis
- [ ] Dicoba di HP oleh pemilik
- [x] Revisi: gunung, pohon, bangunan diperbesar
- [x] Bangunan dan pakaian berbeda untuk Sriwijaya dan Melayu; 5 warga Melayu (diam, belum bisa diperintah)
- Belum: air bergerak, grafis layar Nusantara

### Catatan sejarah untuk desain (rekaan yang terinspirasi, bukan rekonstruksi)
- Sriwijaya: stupa bata ramping dari Stupa Mahligai (Muara Takus); rumah panggung gaya limas (bentuk limas yang dikenal sekarang berasal dari masa lebih kemudian); kain merah berbenang emas, bertelanjang dada.
- Melayu: candi bata berteras dari Muaro Jambi (atap ijuk rekaan); rumah beratap lengkung gaya Kajang Lako (juga lebih kemudian); kain panjang hijau, destar putih.
- Bukti pakaian dan rumah abad ke-7 sampai 13 sangat terbatas.

### Tahap 2b: sumber daya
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
- AI belum bisa menjalankan tampilan di HP atau emulator; pengujian tampilan dilakukan pemilik.
- Garis pantai disederhanakan; pulau kecil banyak yang tidak ada.
- Belum ada simpan game (hanya posisi kamera saat aplikasi dibuat ulang).

## Catatan kerja (terbaru di atas)
- **2026-12-22** (Claude Sonnet 5.6): Revisi skala dan ciri kerajaan. Uji `inti` lulus secara lokal.
- **2026-12-22** (Claude Sonnet 5.6): Tahap grafis. Bangunan ibu kota kini menghalangi jalan. 15 uji `inti` lulus secara lokal.
- **2026-12-22** (Claude Sonnet 5.6): Tahap 2a. Uji `inti` lulus secara lokal. Belum ada warga Melayu maupun AI.
- **2026-12-22** (Claude Sonnet 5.6): menambah `PERMINTAAN.md`; mencatat keputusan peta per wilayah. Belum ada perubahan kode.
- **2026-12-22** (Claude Sonnet 5.6): menambah `AGENTS.md` dan `PROGRES.md`.
- **2026-12-22** (Claude Sonnet 5.6): Tahap 1. Uji `inti` lulus secara lokal, build APK di GitHub berhasil.
