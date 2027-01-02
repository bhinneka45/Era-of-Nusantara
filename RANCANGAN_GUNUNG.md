# Rancangan model gunung (purwarupa, belum dipakai game)

Diminta pemilik 2027-01-02 21:18: beberapa model gunung yang bisa digabungkan agar wilayah pegunungan lebih nyata.
Hanya model; sumber daya emas dan batu belum diubah.

Buat ulang gambarnya: `python3 tools/rancang_gunung.py FOLDER` (perlu numpy, scipy, Pillow; sekitar satu sampai dua menit).

| Kode | Model | Kira-kira lebar (petak) | Kegunaan |
|---|---|---|---|
| A | Gunung api | 6 | pusat pegunungan, satu per barisan |
| B | Kaldera beranak gunung | 6 | gunung api tua berkawah lebar |
| C | Punggungan searah x | 7 x 3 | sambungan barisan |
| D | Punggungan searah y | 3 x 7 | sambungan barisan |
| E | Puncak batu | 3,5 | puncak tajam, calon tambang batu |
| F | Puncak kembar | 7 | dua puncak dan pelana |
| G | Karst | 3,5 | menara kapur (Maros, Sangkulirang) |
| H | Bukit hutan | 3,5 | peralihan ke dataran |
| I | Bongkah kaki | 1,5 | menutup sambungan dan tepi |

## Cara menggabungkan
Digambar dari belakang ke depan (urut x + y). Aturan susun yang disarankan: satu gunung utama (A, B, atau F),
disambung punggungan C/D, tepinya bukit H, celah ditutup I. Karst hanya di daerah kapur.

## Yang harus diputuskan sebelum dipasang
1. Sekarang game menggambar puncak per petak gunung. Model ini menutupi banyak petak sekaligus, jadi perlu
   logika baru (di `inti/`, dengan uji) yang memilih dan meletakkan model menurut bentuk petak gunung di peta,
   tanpa menutupi dataran yang bisa dilalui.
2. Petak mana yang bisa ditambang (emas atau batu) dan bagaimana tandanya terlihat di lereng.
3. Orang dan bangunan di belakang gunung tinggi tertutup; perlu bayangan tembus atau batas tinggi.
4. Ukuran berkas dan memori: sembilan sprite besar, mungkin perlu ragam cermin, bukan tambahan gambar.
