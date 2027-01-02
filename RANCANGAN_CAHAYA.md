# Rancangan cahaya dan warna (usul, 2027-01-02, sesi 01LW)

Status: **rancangan, belum dikerjakan di kode.** Menunggu persetujuan pemilik.

## Sebab terasa sintetis (dari kode sekarang)
1. `LukisSuasana` hanya mengalikan seluruh layar dengan satu warna (`ColorMatrix`). Fajar jadi cokelat rata, senja merah muda rata, malam biru rata.
2. Tidak ada lengkung nada: pengali di atas 1 membuat atap dan pasir memutih atau menyala jingga.
3. Arah cahaya tidak pernah bergerak: bayangan sprite adalah elips tetap; yang bergeser hanya gradasi di layar.
4. Obor menempelkan warna jingga di atas gelap, tidak memunculkan kembali warna benda.

## Arah seni
Tropis lembap: hijau tetap hijau sepanjang hari, bayangan sejuk, sorot hangat, jingga hanya di bagian terang, malam redup tetapi masih terbaca.

## Lintasan matahari dan bulan (arah bayangan di layar)
Terbit di timur (kanan layar), terbenam di barat (kiri). Nilai di antaranya diinterpolasi.

| Jam | Bayangan jatuh ke | Panjang | Kepekatan |
|---|---|---|---|
| 06.30 | kiri | panjang | 0,30 |
| 09.00 | kiri atas | sedang | 0,40 |
| 12.00 | atas | pendek | 0,46 |
| 15.00 | kanan atas | sedang | 0,42 |
| 17.30 | kanan | panjang | 0,30 |
| 18.36 | (matahari hilang) | | 0 |
| 21.00 | kiri (bulan) | sedang | 0,20 |
| 00.00 | atas (bulan) | pendek | 0,22 |
| 03.00 | kanan (bulan) | sedang | 0,18 |
| 05.00-05.30 | (bulan hilang, ganti matahari) | | 0 |

## Tabel warna
Pengali = keseimbangan putih dan terang; bayang/sorot = tambahan warna (0-255) pada bagian gelap/terang.

| Jam | Pengali R G B | Pekat | Kontras | Bayang R G B | Sorot R G B |
|---|---|---|---|---|---|
| 00.00 | .37 .49 .76 | .60 | 1.04 | 2 8 20 | -4 0 8 |
| 05.00 | .60 .62 .80 | .72 | 0.98 | 8 8 22 | 6 0 6 |
| 06.00 | 1.02 .89 .82 | .90 | 1.00 | 0 4 18 | 20 8 -6 |
| 07.30 | 1.03 .97 .86 | .96 | 1.05 | -2 2 12 | 16 8 -8 |
| 09.30 | 1.01 1.01 .96 | .98 | 1.07 | -3 0 8 | 6 4 -4 |
| 12.00 | 1.02 1.02 1.00 | .94 | 1.09 | -2 0 6 | 4 3 -2 |
| 15.00 | 1.03 1.00 .94 | .98 | 1.07 | -3 0 8 | 10 5 -6 |
| 16.30 | 1.08 .95 .80 | 1.02 | 1.05 | -4 0 14 | 22 8 -14 |
| 17.45 | 1.05 .82 .70 | 1.00 | 1.03 | 2 -2 20 | 24 2 -14 |
| 18.45 | .72 .60 .80 | .82 | 1.00 | 8 4 24 | 10 -2 8 |
| 20.00 | .41 .51 .77 | .65 | 1.03 | 2 8 22 | -4 0 8 |

## Urutan pengolahan (shader AGSL)
1. Dunia + bayangan bergerak digambar ke satu lapisan.
2. Pengali warna, lalu pekat, lalu kontras (titik tengah 0,45).
3. Bayang x (1 - terang)^2 dan sorot x terang^2.
4. Bahu filmik: di atas 0,78 nilai dilandaikan, `0,78 + 0,22 * (1 - exp(-(x - 0,78) / 0,22))`.
5. Obor, jendela, api: kembalikan warna asli yang dihangatkan (1,12 .90 .62) di radius cahaya.
6. Tepi layar digelapkan tipis (40 siang, 90 malam dari 255).

## Teknik
- `RuntimeShader` butuh Android 13 (API 33); dipasang lewat `RenderNode` + `RenderEffect` (View sudah dipercepat perangkat keras).
- Android 8-12 (`minSdk` 26): tetap `ColorMatrix` dengan pengali, pekat, dan kontras yang sama; tanpa langkah 3-5.
- Bayangan: siluet sprite dimiringkan ke tanah, digambar bersama ke lapisan beresolusi setengah (tidak menumpuk gelap), lalu ditempel sekali. Elips lama di sprite tetap sebagai bayang kontak.
- Nilai waktu dan arah ditaruh di `inti/SuasanaHari.kt` berupa tabel (tanpa `Math.sin`), dengan uji: sinambung 24 jam dan bayangan pekat 0 saat matahari dan bulan berganti.
- Risiko: bayangan menambah gambar per benda; ukur kelancaran saat zoom jauh, dan lewati bayangan benda kecil bila perlu.

## Tahapan
1. Tabel warna baru dan buang sorot layar (semua HP). Paling kecil, langsung terasa.
2. Bayangan bergerak mengikuti matahari dan bulan. Perubahan rupa terbesar.
3. Shader: bayang/sorot, bahu filmik, obor yang memunculkan warna.

Belum diusulkan: sisi terang-gelap sprite ikut arah matahari. Itu perlu merender ulang semua gambar dan menambah ukuran APK.
