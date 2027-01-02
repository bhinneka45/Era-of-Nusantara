# Rancangan tumbuhan (usul, 2027-01-02, sesi 01LW)

Status: **rancangan, belum dipasang di game.** Menunggu persetujuan pemilik.
Pratinjau dibuat dari model di `tools/rancang_flora.py` (mesin gambar yang sama dengan `buat_gambar.py`).

## Gaya baru
Tajuk dari ratusan helai daun (terang di atas, teduh di bawah), batang dan akar khas tiap jenis, garis tepi tipis sewarna (bukan hitam tebal).

## Pohon (sumber kayu, 15 jenis)
| Jenis | Tempat tumbuh di peta |
|---|---|
| Kelapa, ketapang | pantai |
| Bakau, nipah | pantai dekat muara sungai |
| Bambu | tepi sungai |
| Beringin | jarang; dataran terbuka dan alun-alun |
| Meranti, durian, aren | hutan (wilayah barat dan Kalimantan) |
| Jati, randu | hutan dan dataran Jawa |
| Lontar | savana wilayah timur (Nusa Tenggara) |
| Pakis pohon, pinus Sumatra | petak dekat gunung |
| Pisang | dekat kampung dan kota |

## Semak, bunga, rumput (hiasan saja)
- Semak: pandan laut, keladi hutan, paku suplir, puring, hanjuang, semak rimba.
- Bunga: kembang sepatu, melati, harendong, tembelekan, soka, kamboja.
- Rumput: pendek, alang-alang, teki, gelagah, purun, rumput kering.

## Aturan main
- Hiasan tidak bisa dipanen, tidak menghalangi jalan dan bangunan, dan hilang bila petaknya dibangun atau dijadikan jalan.
- Semak pangan (berbuah merah bulat) tetap berbeda rupa; hiasan tidak memakai buah bulat.
- Letak dan jenis ditentukan tetap dari petaknya (`Peta.acak`), sama di semua HP, tanpa menambah isi simpanan.
- Kepadatan hiasan rendah: rumput pendek paling banyak, bunga dan rumput tinggi sesekali. Disembunyikan saat peta diperkecil jauh.

## Ukuran
Semua tumbuhan baru kira-kira menambah 1 MB pada APK (pohon dan kelapa lama 0,3 MB).

## Tahapan
1. 15 pohon baru (2 ragam tiap jenis) dan penyebaran menurut bentang alam, menggantikan pohon dan kelapa lama.
2. Semak dan bunga hiasan.
3. Rumput, lalu periksa kelancaran di HP.
