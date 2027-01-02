# Aset dan lisensi

Sprite di `app/src/main/assets/gambar/` dibuat sendiri oleh `tools/buat_gambar.py`, `tools/gambar_kerajaan.py`, `tools/gambar_kota.py`, `tools/gambar_kapal.py`, dan `tools/gambar_khas.py` (lisensi mengikuti proyek). Satu aset gambar dari luar:

| Berkas | Dipakai untuk | Sumber | Pembuat | Lisensi |
|---|---|---|---|---|
| `tools/aset/rumput.jpg` (asal `Grass 5.png`) | tekstur dasar tanah berumput | https://github.com/zuujis-cc0/opengameart-texture-14 | LuminousDragonGames | CC0 1.0 |

## Antarmuka
Tekstur kayu dan lontar (`assets/antarmuka/`) dibuat sendiri oleh `tools/buat_antarmuka.py`; bingkai, ukiran sudut, motif kawung dan tumpal, serta gunungan digambar oleh `Hiasan.kt` (lisensi mengikuti proyek). Satu aset dari luar:

| Berkas | Dipakai untuk | Sumber | Pembuat | Lisensi |
|---|---|---|---|---|
| `assets/huruf/Cinzel-Bold.ttf` | huruf judul | https://github.com/NDISCOVER/Cinzel | Natanael Gama dan penyumbang | SIL Open Font License 1.1 (`assets/huruf/Cinzel-OFL.txt`) |

- Peta halaman awal (`nusantara.webp`): disusun `tools/gambar_nusantara.py` dari data [Natural Earth](https://www.naturalearthdata.com) (domain publik): garis pantai, sungai, danau, tutupan lahan NE2, relief daratan, dan relief dasar laut. Bukan citra Google Maps.
- Awan (`awan.webp`): buatan sendiri, skrip yang sama.

## Suara
Dirakit oleh `tools/buat_suara.py`, dan musik 19 kerajaan lain oleh `tools/buat_musik.py` (rancangannya di `MUSIK.md`; dipotong, dicampur, diubah tinggi nada, disusun menjadi lagu; komposisinya sendiri). Rekaman mentah tidak disimpan di repositori. Bunyi panah (`panah_N.ogg`), kentongan (`kentongan_0.ogg`, `kentongan_aman_0.ogg`), dan laut (`cetbang_N.ogg`, `jaring_N.ogg`, `karam_N.ogg`) dibuat sendiri tanpa rekaman (lisensi mengikuti proyek).

| Dipakai untuk | Sumber | Pembuat | Lisensi |
|---|---|---|---|
| Musik dan tanda bunyi kedua kerajaan (petik, suling, harpa, psalteri gesek, gong, genta, simbal, rebana, marwas, kentongan), ketukan pilih | https://github.com/sgossner/VCSL | Versilian Studios dan penyumbang | CC0 1.0 |
| Musik 19 kerajaan lain (`musik_<kode>.ogg`): suling, harpa, gambus, kecapi, rebab, gambang, gong, gendang, kentongan kayu, lonceng. Gamelan, angklung, sape, serunai, karinding, dan triton dibuat sendiri tanpa rekaman | https://github.com/sgossner/VCSL | Versilian Studios dan kontributor VCSL | CC0 1.0 |
| Lagu menu utama (`musik_menu.ogg`, "Panji Nusantara"), persiapan dan room (`musik_room.ogg`, "Balairung"), obrolan (`musik_chat.ogg`, "Pendopo") | Dibuat pemilik proyek dengan Claude (akun lain), tidak mengambil musik dari sumber lain; diterima 2026-12-29, diubah dari MP3 ke OGG | Pemilik proyek | Mengikuti proyek |
| Tanda serangan (`tanda_<kode>.ogg`) dan musik perang (`musik_perang_<kode>.ogg`), dirakit `tools/buat_perang.py`: alat yang sama dengan musik kerajaan; trompet tanduk dan bilah logam buatan sendiri | https://github.com/sgossner/VCSL | Versilian Studios dan kontributor VCSL | CC0 1.0 |
| Efek kerja, tempur, roboh | https://github.com/lavenderdotpet/CC0-Public-Domain-Sounds (paket Kenney, 80-CC0-RPG-SFX, 80-CC0-creature-sfx-2, 100-CC0-wood-metal-SFX, 75-cc0-breaking-falling-hit-sfx) | Kenney, rubberduck, dan lain-lain | CC0 1.0 |
| Kokok ayam pagi (`kokok_0.ogg`) | https://github.com/karolpiczak/ESC-50 klip `4-164859-A` (asal: freesound.org/s/164859 oleh bob58) | bob58 | CC0 1.0 |
| Kandang kerbau (lenguhan sapi yang diturunkan nadanya), kandang ayam, kandang domba | https://github.com/DJWoodZ/Animal-Sounds (asal freesound: josephsardin, Rudmer_Rotteveel, sandeepkurissery) | DJ WoodZ | CC0 1.0 |
