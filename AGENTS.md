# Panduan untuk AI dan pengembang

Berlaku untuk model atau akun apa pun yang melanjutkan proyek ini.

## Wajib sebelum mulai
1. Baca file ini, lalu `PERMINTAAN.md` (permintaan pemilik) dan `PROGRES.md` (rencana, status, kendala).
2. Cek `git log` dan cocokkan dengan `PROGRES.md`. Kalau berbeda, percayai kode, lalu perbaiki catatannya.

## Wajib SEBELUM mengerjakan apa pun (permintaan pemilik, 2026-12-22)
1. Catat permintaannya di `PERMINTAAN.md` dan rencana serta daftar kerjanya di `PROGRES.md`, termasuk nama cabang.
2. Dorong catatan itu ke `main` (hanya berkas `.md`, tidak memicu build), baru mulai bekerja.
3. Sebelum memulai, cek PR terbuka dan cabang lain supaya tidak mengerjakan hal yang sama dua kali.
4. Tiap butir selesai: centang di `PROGRES.md` pada cabang kerja, commit, dan push.

## Wajib setiap selesai mengerjakan sesuatu
Permintaan atau rencana baru dari pemilik langsung dicatat di `PERMINTAAN.md`, meskipun belum dikerjakan.

Perbarui `PROGRES.md` **di commit yang sama** dengan kodenya:
- status tahap dan daftar centang,
- satu entri di "Catatan kerja" (terbaru di atas),
- bila terasa oleh pemain, satu baris di bagian atas `app/src/main/assets/catatan_rilis.txt` (tampil di game),
- kendala baru, atau tandai yang sudah beres.

Fitur yang terasa oleh pemain juga dijelaskan di `inti/.../Panduan.kt` (layar "Cara bermain"). Bangunan, satuan, tempaan, zaman, dan tingkat lawan baru muncul sendiri dari enumnya; selain itu tulis di bab yang cocok atau tambahkan bab baru. Jangan menjelaskan fitur yang belum ada.

Kalau pekerjaan terputus di tengah, tulis apa yang belum selesai dan langkah berikutnya.
Jangan menulis "sudah dicoba di HP" kecuali pemilik proyek yang melaporkannya.

## Cara bekerja dengan pemilik proyek
- Berbahasa Indonesia.
- Satu tahap dalam satu waktu; selesai lalu berhenti dan minta konfirmasi (hemat token).
- Jangan menambah fitur di luar tahap yang disepakati tanpa bertanya.

## Aturan proyek
- Game strategi real-time orisinal bertema kerajaan Nusantara, nama: **Age of Nusantara**.
- Bernuansa seperti Age of Empires II, tetapi jangan menyalin aset game lain. Gambar dan suara diutamakan buatan sendiri; aset berlisensi bebas (utamakan CC0) boleh bila hasilnya jauh lebih bagus, dengan sumber dan lisensi dicatat di `ASET.md`.
- Semua teks di game berbahasa Indonesia.
- Harus jalan di portrait dan landscape. Main sendiri melawan komputer sepenuhnya offline; internet hanya untuk main bersama dan tombol pembaruan.
- Perangkat uji pemilik: Poco X8 Pro Max (HyperOS).

## Struktur kode
| Lokasi | Isi |
|---|---|
| `inti/src/main/kotlin/id/aon/inti/` | Logika game, Kotlin murni tanpa Android (`Peta`, `Nusantara` (peta permainan dan letak kota), `TataKota` (susunan kota awal), `DaftarKerajaan` dan `Kelebihan` (21 kerajaan, sejarah, dan kelebihannya), `Susunan` (peserta permainan), `Persiapan` (aturan layar sebelum bermain), `Sumatera` (peta lama, hanya untuk uji), `Kamera` (layar Nusantara), `KameraIso` (permainan), `Jalur`, `Permainan` (dipecah seperti di bawah: `Jenis`, `Bangunan`, `Warga`, `Pihak`, `Letak`, `Gerak`, `KandangTernak`, `Pekerjaan`, `MalamHari`, `PegawaiIstana`, `Pertempuran`, `PerintahPihak`), `Pasukan` (jenis satuan, latihan, tempaan, pangkat), `Khas` (kemampuan satuan khas tiap kerajaan), `Pertahanan` (pagar, gerbang, menara, berlindung), `Kawasan` (tanah kota), `Kerapatan` (supaya orang tidak menumpuk), `Komputer` (lawan), `Armada` (kapal lawan: menyeberang, mengawal, menjemput), `Perairan` dan `Pencari` (laut dan jalur kapal), `Pelayaran` (letak dermaga, naik dan turun kapal, karam), `Kota` (jalan, sumur, penduduk), `Penataan` (membongkar, memindahkan, puing, mengirim warga ke bangunan, alun-alun), `Dagang` (pasar), `TugasIstana` (kerja pegawai dan tukang selain pajak dan jalan), `Keseharian` (orang bercakap, kabar warga menganggur), `PotretJalan` (jaringan jalan untuk digambar), `Panduan` (isi layar "Cara bermain"), `Pemandu` (petunjuk langkah demi langkah), `Keadaan` dan `Berkas` (menulis seluruh keadaan untuk simpanan dan sidik jari), `Daratan`, `Kisi`, `SuasanaHari` (warna cahaya menurut jam), `LukisanSatelit` (warna peta bergaya citra satelit dari petak permainan), `Hitung` (hitungan yang sama persis di semua HP; jangan memakai `Random` atau `Math.sin` di `inti/`)) |
| `inti/src/main/kotlin/id/aon/inti/jaringan/` | Multiplayer: WebSocket (`SoketWeb`), pesan server (`Pesan`), sambungan (`Sambungan`), pengatur giliran lockstep (`MainBersama`), permainannya (`DuniaPermainan`), aturan room (`AturanRoom`) dan obrolannya (`Obrolan`), dan `Penyuruh`: satu-satunya jalan layar menyuruh unit, langsung saat main sendiri atau lewat server saat main bersama |
| `inti/src/test/` | Uji logika |
| `app/src/main/kotlin/id/aon/game/` | Tampilan Android: `MainActivity`, `TampilanPeta` (layar Nusantara), `LayarBersiap` (kerangka layar sebelum bermain: peta yang bisa diketuk, kartu kerajaan, satu atau dua kolom), `LayarPersiapan` (main sendiri), `PetaNusantara` dan `PetaBesar` (peta seluruh pulau), `RupaKerajaan` (gambar dan warna tiap kerajaan), `TampilanWilayah` (permainan, isometrik; dipecah: `SentuhanWilayah` sentuhan dan pemilihan, `AksiTombol` tombol aksi dan ikonnya, `GambarDunia` peta, `GambarLayar` kartu dan tombol layar), `BatasKawasan` (batas tanah kota saat memilih letak), `LapisTanah` dan `LukisJalan` (tanah dan jalan, dibuat di utas latar), `Gambar`, `Lukis`, `LukisApi` (nyala obor), `LukisKapal` (kapal, ombak, cetbang, tempuling, ikan), `LukisKota` (alun-alun, pasar, dan benda yang menutupi api obor), `Postur` (besar badan tiap satuan dan yang dilemparnya), `PanelPanduan` (layar "Cara bermain"), `KartuPemandu` (kartu petunjuk di dalam permainan), `Cuplikan` (gambar kecil untuk keduanya), `Bersama` (sambungan multiplayer), `LayarRoom` dengan `HalamanDaftar` (nama dan daftar room) dan `HalamanRoom` (isi room), `PanelObrolan` (chat) |
| `server/` | Server room multiplayer (Node, tanpa pustaka); cara kerja dan pemasangannya di `server/README.md` |
| `tools/buat_gambar.py` | Pembuat semua sprite (perlu numpy dan Pillow); `satuan` di belakangnya hanya membuat pasukan dan bengkel, `pertahanan` hanya menara, pagar, benteng, gerbang, dan balai tabib. Ubah skrip lalu jalankan; jangan sunting gambarnya dengan tangan |
| `tools/gambar_kerajaan.py` | Bangunan pusat, rumah, istana, lumbung, dan barak khas 19 kerajaan (Sriwijaya dan Melayu ada di `buat_gambar.py`). `python3 tools/gambar_kerajaan.py [kode ...]` |
| `tools/gambar_vasal.py` | Bangunan 16 wilayah vasal (rumah kepala, dua rumah, lumbung tiap wilayah). `python3 tools/gambar_vasal.py [kode wilayah ...]` |
| `tools/gambar_pedagang.py` | Pedagang jalan kaki (pikulan, kuda beban, pedati kerbau). `python3 tools/gambar_pedagang.py`, sekitar semenit |
| `tools/gambar_kota.py` | Alun-alun 21 kerajaan tiap zaman, pasar beserta pedagangnya, sumur kotor, serta gerak orang yang bercakap, menyapu, dan menguras. `python3 tools/gambar_kota.py [awal nama ...]`, sekitar semenit untuk semuanya |
| `tools/gambar_nusantara.py` | Peta halaman awal dari data Natural Earth (cara mengambil datanya di kepala berkas; perlu scipy) |
| `tools/gambar_kapal.py` | Kapal delapan arah, dermaga, dan ikan. `python3 tools/gambar_kapal.py [awal nama ...]`, sekitar semenit untuk semuanya |
| `tools/gambar_khas.py` | Satuan khas tiap kerajaan (pejalan kaki, berkuda, pendobrak, dan dua kapal), langsung berwarna kerajaannya. `python3 tools/gambar_khas.py [kode ...]`, sekitar lima menit untuk semuanya |
| `tools/gambar_flora.py` | Pohon, tanaman pangan (`flora_*`), dan hiasan tanah (`hijau_*`), modelnya di `tools/rancang_flora.py`; rancangannya di `RANCANGAN_FLORA.md` |
| `tools/rancang_gunung.py` | Purwarupa model gunung gabungan (belum dipakai game, lihat `RANCANGAN_GUNUNG.md`). `python3 tools/rancang_gunung.py FOLDER` |
| `tools/buat_ikon.py` | Ikon sumber daya dan tombol pilih saat bermain (perlu numpy, Pillow, scipy), hasilnya di `app/src/main/assets/antarmuka/` |
| `tools/buat_laut.py` | Tekstur laut (`LukisLaut.kt`) dan bayangan awan (`LukisSuasana.kt`), hasilnya di `app/src/main/assets/laut/` |
| `tools/buat_logo.py` | Pembuat ikon aplikasi dan lambang (perlu playwright dan Chromium) |
| `tools/buat_musik.py` | Perakit musik latar 19 kerajaan (rancangannya di `MUSIK.md`): `python3 tools/buat_musik.py FOLDER_SUMBER [kode ...]`; Sriwijaya dan Melayu tetap dari `buat_suara.py` |
| `tools/buat_perang.py` | Tanda serangan (trompet tanduk) dan musik perang 21 kerajaan: `python3 tools/buat_perang.py FOLDER_SUMBER` |
| `tools/buat_suara.py` | Perakit semua suara dari rekaman berlisensi bebas (cara mengambil sumbernya ada di kepala berkas; perlu numpy dan ffmpeg); `panah`, `kentongan`, atau `laut` di belakangnya hanya membuat bunyi yang dibuat sendiri, hasilnya di `app/src/main/assets/suara/` |
| `app/src/main/assets/gambar/` | WebP hasil skrip dan `jangkar.txt` (titik kaki sprite) |
| `situs/` | Website statis resmi (`index.html`, `style.css`, `script.js`), terbit lewat `pages.yml`. Dua tombol berlink tetap, lihat "Rilis Beta dan Stabil" |
| `.github/workflows/apk.yml` | Uji, rakit APK, terbitkan ke Releases |

## Rilis Beta dan Stabil

- **Beta:** `releases/download/uji/AgeOfNusantara.apk` (unduhan langsung), dibuat ulang otomatis tiap build. `uji` dan arsip `build-N` selalu **pre-release**; jangan diubah.
- **Stabil:** `releases/download/stabil/AgeOfNusantara.apk` (nama berkas harus persis itu). Tombol di website aktif sendiri begitu rilis itu ada, tanpa mengubah kode.
- **Alpha:** tiap push ke cabang `alpha` (atau `workflow_dispatch` di cabang selain `main`) menimpa rilis `alpha`, khusus penguji.
- Menerbitkan rilis stabil (hanya atas permintaan pemilik): pilih build yang sudah dicoba, lalu buat rilis bertag tepat `stabil`, **bukan** pre-release, berisi APK-nya. Sesi Claude di web tidak diizinkan membuat atau mengubah rilis, jadi dilakukan pemilik di halaman Releases atau lewat alat yang berizin:
  `gh release create stabil AgeOfNusantara.apk --target <commit> --title "Age of Nusantara (stabil)" --latest`
  Rilis stabil berikutnya: ganti APK dan judul di rilis `stabil` yang sama (`gh release upload stabil AgeOfNusantara.apk --clobber`), supaya linknya tetap.
- Build `main` (dan build manual `workflow_dispatch`) ditandatangani kunci rilis pemilik dari GitHub Secrets (`KUNCI_RILIS` = keystore base64, `SANDI_KUNCI`, alias `rilis`). Kunci itu tidak boleh masuk repositori.

**Wajib seterusnya (pemilik 2026-12-28):** setiap build game selalu menyertakan tiga pilihan Stabil, Beta, dan Alpha, dan website selalu menampilkan ketiga tombol beserta linknya yang mutakhir. Jangan dihapus saat mengubah tampilan atau menggabungkan PR.

Berkas rilis per saluran: `AgeOfNusantara.apk`, `versi.txt` (nomor build), dan `catatan.txt`. Saat menerbitkan `stabil`, sertakan ketiganya dari build yang dipilih. Kode saluran ada di `Saluran` (`Pembaruan.kt`), `Pengaturan.kt`, dan `situs/`.

## Aturan jarak bangunan (diganti pemilik 2026-12-28, contoh tangkapan layar rumah berderet)
Jangan diubah tanpa permintaan baru. Kodenya: `muat` dan `bisaBangun` di `Letak.kt`.
- Semua kerajaan (pemain dan komputer), semua jenis: ujung penanda searah x boleh bersentuhan; antarderet (searah y) sela 1 petak. Rumah: |dx| >= 3 atau |dy| >= 2.
- Pintu bangunan baru dan pintu tetangga tidak boleh tertutup.
- Jarak dari gunung `JARAK_GUNUNG` = 1 petak dari penanda. Penanda rumah 1x3, lainnya minimal 3x3.
- Petak hutan tanpa pohon (semak rendah) boleh dibangun.
- Yang tidak boleh menindih tetangga adalah gambar tahap pembangunan, bukan jarak antar bangunan.
- Jalan tukang searah petak dan minim belokan (`dijkstra` di `Kota.kt`); warga selain prajurit enggan keluar jalan (`ENGGAN_LUAR_JALAN`).

## Gaya kode
- Nama kelas, fungsi, dan variabel berbahasa Indonesia, mengikuti kode yang ada.
- Logika baru ditaruh di `inti/` dan diberi uji; `app/` hanya menggambar dan menerima sentuhan.
- Koordinat logika dalam satuan petak; ubah ke piksel lewat `Kamera`.
- Hindari pustaka tambahan bila tidak perlu.
- Jangan menyimpan token atau kata sandi di repositori (kecuali kunci uji di bawah dan kode cheat di `Pengaturan.kt`).

## Uji dan build
- Perintah: `gradle :inti:test :app:assembleRelease` (JDK 17, Gradle 8.11.1, Android SDK 35).
- Belum ada Gradle wrapper di repositori.
- Tanpa Android SDK/Maven, uji `inti/` dengan `bash tools/uji_lokal.sh`.
- PR juga diuji dan dirakit oleh GitHub Actions, tanpa menerbitkan rilis.
- Setiap push ke `main` membangun APK, menimpa rilis `uji` (dipakai tombol pembaruan), dan membuat arsip permanen `build-N` berisi APK, kode sumber, dan changelog. Jangan hapus arsip. Cek hasilnya sebelum melapor selesai.
- `app/uji.keystore` (sandi `android`) hanya untuk build di luar `main` dan bila rahasia belum dipasang.
