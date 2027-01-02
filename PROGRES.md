# Progres pengembangan

Terakhir diperbarui: 2027-01-03

Riwayat lama dipindahkan ke `ARSIP_PROGRES.md` (tidak perlu dibaca kecuali mencari sejarah suatu fitur).

## Berjalan: semak hias, bunga, dan rumput (sesi 01LW, pemilik 2027-01-03 02:10, cabang `alpha`)
- [ ] Sprite dan pemilihan menurut bentang alam, digambar menyatu dengan tanah
- [ ] Uji dan build alpha

## Selesai: pohon baru dan tanaman pangan (sesi 01LW, pemilik 2027-01-02 20:56)
- [x] Sprite pohon dan tanaman pangan (`tools/gambar_flora.py`), dipilih menurut bentang alam (`Flora.kt`)
- [ ] Semak hias, bunga, dan rumput dari `RANCANGAN_FLORA.md` (tahap berikutnya, menunggu pemilik)
Belum dicoba di HP.

## Selesai (di `alpha`): rancangan model gunung (sesi 01Hj, pemilik 2027-01-02 21:18), menunggu penilaian pemilik
Hanya purwarupa (`tools/rancang_gunung.py`, `RANCANGAN_GUNUNG.md`), belum dipasang di game.
- [x] G1. Sembilan model gunung yang bisa digabung
- [x] G2. Contoh gabungan dan dokumen rancangan

## Rencana (belum dikerjakan): sumber emas wilayah vasal (pemilik 2027-01-02 21:16)
- [ ] R1. Warga wilayah penghasil emas (Muaro Jambi, Lampung, Sambas) mendulang di tepi sungai atau pantai, bukan menambang tumpukan buatan (periksa dulu apakah ada air di dekat ketiganya)
- [ ] R2. Pertimbangkan Lampung menjadi penghasil makanan (dikenal karena lada, bukan emas)

## Selesai (di `alpha`, build 267): cahaya dan warna alami (sesi 01LW, pemilik 2027-01-02 17:05, cabang `alpha`, lihat `RANCANGAN_CAHAYA.md`)
Belum dicoba di HP; kelancaran saat zoom jauh perlu diperiksa.
- [x] C1. Tabel warna baru, sorot layar dibuang
- [x] C2. Bayangan bergerak (matahari dan bulan)
- [x] C3. Shader Android 13+: bayang/sorot, bahu filmik, obor memunculkan warna

## Selesai (di `alpha`, build 272): wilayah vasal berkembang dan warganya bekerja (sesi 01Hj, pemilik 2027-01-02 16:08, cabang `alpha`)
- [x] K1. Wilayah vasal berkembang pelan (jauh lebih kecil daripada kerajaan)
- [x] K2. Warganya bekerja menurut hasil wilayahnya: batu, makanan, kayu (dan emas). Belum dicoba di HP.

## Selesai (di `alpha`): tulisan hasil kapal dagang asing dan desain ulang pedagang (sesi 01Hj, pemilik 2027-01-02 15:50, cabang `alpha`)
- [x] D1. Tulisan hasil (mis. "+10 makanan") saat kapal dagang asing datang ke kerajaan pemain
- [x] D2. Pedagang jalan kaki berpakaian dan berbawaan khas: pikulan, kuda beban, gerobak
- [x] D3. (15:53) Saudagar asing yang membeli barang menunggu persetujuan pemain (tombol kecil di sisi kiri: pilih barang yang dijual atau tolak); kapal yang hanya singgah cukup membayar biaya berlabuh. Belum dicoba di HP.

## Selesai (di `alpha`): penjaga wilayah vasal bertombak jarak dekat dan berpatroli (sesi 01Hj, pemilik 2027-01-02 12:07, cabang `alpha`)
- [x] P1. Tombak hanya melukai dari dekat; penjaga mendatangi penyerang
- [x] P2. Penjaga berpatroli dengan animasi berjalan dan menusuk. Belum dicoba di HP.

## Status per 2027-01-02 (dirapikan sesi 01Hj)
Tidak ada daftar kerja yang terbuka. Tampilan dan fitur terbaru di `alpha` belum semuanya dicoba pemilik di HP.

Cabang di GitHub (diperiksa 2027-01-02; sesi web ditolak saat menghapus, jadi pemilik yang menghapus):

| Cabang | Aman dihapus? | Commit terakhir (untuk memulihkan) |
|---|---|---|
| `vasal-01Hj` | Ya: tahap 4 ganda, sudah diganti versi di `alpha` | 581afd3cb1 |
| `ui-tema` | Ya: semua commitnya ada di `alpha` | 6e529fb2d7 |
| `pratinjau-hasil` | Ya: hanya gambar potret layar, dibuat ulang tiap dijalankan | 553ec41534 |
| `pratinjau-ui` | Jangan: satu-satunya tempat alat potret layar (`pratinjau.yml`, `Pratinjau.kt`) | 45d439cb2c |
| `alpha` | Jangan: 90 commit belum ada di `main` | - |

## Selesai (di `alpha`): obor dan kentongan Jagabaya (diambil alih sesi 01Hj, pemilik 2027-01-02 11:48, cabang `alpha`)
- [x] Obor ronda malam; tiga bunyi kentongan (Penyusup, Telik, pasukan musuh)

## Selesai (di `alpha`): revisi Balai Sandi (sesi 01LW, pemilik 2027-01-02 11:09, cabang `alpha`)
- [x] Harga Balai Sandi, Telik sejak Wanua, patroli dan buruan Jagabaya

## Selesai (di `alpha`): tahap 6 dan jelajah otomatis (sesi 01LW, pemilik 2027-01-02 10:45, cabang `alpha`)
- [x] 6. Lawan komputer memakai vasal (upeti, takluk, jalan, pedagang) dan Penyusup; `Panduan.kt`; keseimbangan
- [x] J. Tombol jelajah otomatis untuk unit terpilih

## Selesai (di `alpha`): nama lokasi wilayah vasal (sesi 01Hj, 2027-01-02)
- [x] N1. Nama lokasi tampil di lokasi wilayahnya saja (pemilik: tidak perlu di peta). Build `alpha` 2a0c9af5 lolos; belum dicoba di HP.
- N2 (perbaikan uji Balai Sandi) batal: sudah dibereskan sesi 01LW.

## Selesai (di `alpha`): perbaikan Balai Sandi (sesi 01LW, pemilik 2027-01-02 01:35, cabang `alpha`)
- [x] P1. Build `alpha` lolos lagi
- [x] P2. Gambar sendiri untuk Balai Sandi dan Jagabaya
- [x] P3. Periksa Penyusup, api, pemadaman, perbaikan, dan lawan komputer

## Selesai (di `alpha`): Balai Sandi (sesi 01LW, pemilik 2027-01-01 15:52, cabang `alpha`)

- [x] 1. Bangunan Balai Sandi (Telik pindah ke sini) dan satuan Jagabaya (mendeteksi Telik dan penyusup dari jauh)
- [x] 2. Penyusup (menyamar, membakar), animasi api, pemadaman (Jagabaya, penjaga kerajaan), perbaikan oleh tukang
- [x] 3. Lawan komputer memakai Balai Sandi; keseimbangan

## Selesai (di `alpha`): revisi wilayah vasal (sesi 01Hj, pemilik 2027-01-01 14:30, cabang `alpha`)
Tiap butir diuji lalu langsung push `alpha`. Tahap 5 dan Telik Sandi tetap milik sesi 01LW; ambil `origin/alpha` dulu sebelum push.
- [x] R1. Nama "wilayah vasal", tanpa menara jaga, wilayah vasal sendiri bebas kabut
- [x] R2. Penjaga jadi sasaran satu-satu: bar HP, bisa dikunci untuk diserang
- [x] R3. Warga, perempuan, dan anak-anak di wilayah vasal
- [x] R4. Jalan dikerjakan warga yang tampak berjalan dan memasang
- [x] R5. Desain unik tiap wilayah vasal (`tools/gambar_vasal.py`)

## Selesai (di `alpha`): kapal dagang asing dan Telik Sandi (sesi 01LW, pemilik 2027-01-01 10:25, cabang `alpha`)
Sesi lain jangan mengerjakan daftar ini. Sesudah selesai berhenti; tahap 6 menunggu konfirmasi.
- [x] A. Vasal tahap 5: kapal dagang asing
- [x] B. Unit penjelajah Telik Sandi

## Selesai (di `alpha`): kampung vasal dan dagang (sesi 01Hj, pemilik 2027-01-01 02:46, cabang `alpha`)
Rincian di `RANCANGAN.md` bagian "Vasal dan dagang". Bertahap: tiap tahap diuji, push `alpha`, lalu berhenti minta konfirmasi. Sesi lain: ambil tahap pertama yang belum dicentang bila pemilik menyerahkannya.
**Tahap 4 diambil alih sesi 01LW (pemilik 2027-01-01 09:52, token 01Hj habis). Sesi lain jangan mengerjakan tahap 4.**
- [x] 1. Kampung tampil di peta: daftar dan letak di `inti/` (uji: semua letak kosong dan terjangkau), bangunan, peta kecil, peta besar, ketuk untuk keterangan, ikut kabut
- [x] 2. Penjaga, menjadi vasal (upeti atau takluk), peti harian, direbut lawan
- [x] 3. Jalan ke vasal dan rusak bila lepas
- [x] 4. Pedagang dari pasar (darat), lalu kapal dagang sendiri
- [x] 5. Kapal dagang asing: datang, bersandar, pedagang ke pasar, emas dan pasokan (gambar kapal baru di `tools/gambar_kapal.py`). Pemilik 09:29: kapalnya singgah di semua kerajaan (pemain dan lawan) dan juga di kampung
- [x] 6. Lawan komputer ikut memakai vasal; `Panduan.kt`; keseimbangan

## Selesai (di `alpha`): deret bawah mode tegak dan kabut wilayah (sesi 01Hj, pemilik 2026-12-31 21:00, cabang `alpha`)
Bertahap, tiap butir langsung push ke `alpha`.
**Diambil alih sesi 01LW (pemilik 2026-12-31 21:04).**
- [x] 1. Tegak: tombol warga menganggur di deret bawah di sebelah Batal, seluruh deret di tengah (`Hud.tataTombol`, `gambarSamping`)
- [x] 2. Tegak: tombol bangunan satu baris, digeser dan berpanah (`Gulir`, seperti mendatar)
- [x] 3. Kabut wilayah: belum dijelajahi hitam (tepinya tipis), sudah dijelajahi tapi tak terpantau berkabut tipis; musuh tersembunyi di peta, peta kecil, dan saat diketuk; ikut tersimpan; logika di `inti/` dengan uji

## Selesai (di `alpha`): deret tombol bangunan bisa digulir (sesi 01Hj, pemilik 2026-12-31 17:13, cabang `alpha`)
- [x] 1. Mendatar: tombol bangunan sebaris dan seukuran dengan tombol pilih dan kecepatan (`Hud.tataTombol`, `GambarLayar`)
- [x] 2. Geser (swipe) dan tombol gulir di ujung kiri serta kanan; hitungan gulir di `inti/` dengan uji
- [x] 3. `catatan_rilis.txt`, `Panduan.kt`, potret layar, push `alpha`

## Selesai (di `alpha`): sikap "Siaga bersama" (sesi 01LW, pemilik 2026-12-31 15:58, cabang `alpha`)
Kawan bersikap sama di sekitarnya ikut menyerang, lalu pulang ke tempat semula. 
## Selesai (di `alpha`): tingkat lawan, warga, dan sikap pasukan (sesi 01Hj, pemilik 2026-12-31 11:10, cabang `alpha`)
**Diambil alih sesi 01LW (pemilik 2026-12-31 11:30, token 01Hj habis).**
Urut dari yang termudah, tanpa menunggu konfirmasi. Tiap butir: kode + uji, centang, baris di `catatan_rilis.txt`, `Panduan.kt`, commit, push ke `alpha`.
Kalau token habis: ambil butir pertama yang belum dicentang; `git log origin/alpha` menunjukkan yang sudah masuk.
- [x] 1. Mendatar: tombol pilihan di kiri bawah, tombol aksi tetap di atas (`Hud.tataTombol`; mode tegak tetap di tengah)
- [x] 2. `Kesulitan.SANGAT_MUDAH` (kode 4, serangan pertama 1500 detik) di `Komputer.kt`; muat di `LayarPersiapan` dan `HalamanRoom`
- [x] 3. Pembangun kembali bekerja: simpan pekerjaan semula (`Warga`), di `usaiMembangun` cari bangunan belum jadi dulu, lalu kembali; ikut `Keadaan`/`Berkas`
- [x] 4. Panel penempatan warga: ketuk ikon sumber di bar atas atau sumber di peta (tanpa warga terpilih): "Menganggur" dan "Sedang bekerja"; lewat `Penyuruh`
- [x] 5. `Kesulitan.BRUTAL` (kode 5): ekonomi dan gelombang lebih besar, keroyok sasaran terlemah, bela kota dari jarak lebih jauh; tanpa bonus sumber daya
- [x] 6. Sikap pasukan (6 pilihan) pada `Warga` dan bawaan barak; dipakai `jaga`/`lawanDekat`/kejar; tombol saat pasukan atau barak dipilih; `Penyuruh`, pesan main bersama, `Keadaan`

## Selesai (di `alpha`): tata letak, bug kapal, api obor (sesi 01Hj, pemilik 2026-12-30 19:19, cabang `alpha`)
Satu tahap, lalu berhenti dan minta konfirmasi.
- [x] 1. Mode mendatar saat bermain: bar atas dan kartu waktu ditata ulang ke kiri/kanan agar tengah layar lega
- [x] 2. Bug kapal perang maju mundur saat beberapa menyerang satu kapal
- [x] 3. Api obor: cahaya diredupkan, nyala lebih realistis

## Selesai (di `alpha`): tampilan saat bermain dan suasana (sesi 01LW, pemilik 2026-12-30 11:41, cabang `alpha`)
Bekerja langsung di cabang `alpha` (lanjutan `ui-tema`); tiap push ke `alpha` membangun dan menerbitkan rilis Alpha.
Tiap tahap: kode, centang di sini, satu baris di `catatan_rilis.txt`, lalu push. Berurutan tanpa menunggu konfirmasi.
Potret layar: gabungkan `alpha` ke cabang `pratinjau-ui` (jangan digabung balik), hasilnya di cabang `pratinjau-hasil`.
- [x] 1. Tombol bawah (Semua, Warga, Pasukan, Blok, Batal) jadi ikon; ikon sumber daya digambar ulang (makanan = padi/nasi)
- [x] 2. Bar atas, kartu, dan tombol bertekstur kayu dan emas, bercorak Nusantara (pakai `Hiasan`/`Perabot`; portrait dan landscape)
- [x] 3. Laut realistis: warna bergradasi, ombak bergerak alami, buih di pantai (ganti garis-garis lurus)
- [x] 4. Warna lebih natural dan realistis (gradasi warna seluruh layar, cahaya pagi/siang/sore/malam, bayangan awan)
- [x] 5. Burung terbang beserta bayangannya

## Selesai (di `alpha`): tata ulang tampilan bertema Nusantara (sesi 01LW, pemilik 2026-12-29 18:13, cabang `ui-tema`)
Berdasar `server-sendiri` supaya Alpha tetap memakai server baru. Satu tahap, lalu tunjukkan dan minta konfirmasi.
Diambil alih sesi 01Hj (pemilik 2026-12-29 18:21, token 01LW habis). Potret layar dibuat di cabang `pratinjau-ui` (jangan digabung).
- [x] Tahap 1. Hiasan bersama (bingkai kayu berukir dan emas, motif, huruf judul) dan layar "Cara bermain"
- [x] Tahap 2. Halaman awal (portrait dan landscape)
- [x] Tahap 3. Tampilan saat bermain: bar atas, kartu, tombol (portrait dan landscape). Sisa (sesi 01LW, 2026-12-31, cabang `alpha`): kartu bangunan, peta besar, panel menang/kalah, kotak pesan

## Selesai (di `main`): ganti server main bersama ke akun pemilik (sesi 01LW, pemilik 2026-12-29, cabang `server-sendiri`)
- [x] 1. `AlamatServer.RESMI` -> `age-of-nusantara.go.tryaltare.ai:28400`
- [x] 2. Uji (387 lulus), Alpha build 212 terbit, dengan status server online atau offline di menu
- [x] 3. Digabung ke `main` atas permintaan pemilik; pemilik kemudian melaporkan main bersama bertiga berfungsi

## Selesai: tanda serangan dan musik perang (sesi 01Hj, pemilik 2026-12-29 15:35, langsung di `main`)
- [x] 1. Aset 21 tanda dan 21 musik perang (`tools/buat_perang.py`)
- [x] 2. Game: tanda saat mulai diserang; musik perang selama diserang atau menyerang
- [x] 3. Uji, catatan, push, periksa build

## Selesai (di `main`): lagu menu kiriman pemilik (sesi 01Hj, pemilik 2026-12-29 13:07, langsung di `main`)
Menggantikan lagu menu buatan sesi 01LW di PR #51 (belum digabung): `musik_menu` yang dipakai adalah kiriman pemilik.
- [x] 1. Tiga lagu dijadikan OGG dan dipasang: menu utama, pilih kerajaan/room, obrolan
- [x] 2. Catatan, push, periksa build (selesai menurut pemilik 2026-12-30 23:10)

## Dibatalkan: lagu menu buatan sesi 01LW (cabang `musik-menu`, diminta dihapus pemilik 2026-12-29 23:42)
Digantikan lagu kiriman pemilik.

## Gabung server baru dan bersihkan cabang (sesi 01Hj, pemilik 2026-12-29 23:42)
`server-sendiri` digabung ke `main` atas permintaan pemilik ("anggap saja sudah berfungsi"); sambungan dari HP belum dilaporkan teruji. Cabang yang diminta dihapus (penghapusan ditolak untuk sesi web) dan commit terakhirnya, bila perlu dipulihkan:
`gabung-pr37` 4e04aa1196, `gabung-pr48` 4d284585fc, `uji-pr48` 4003010037 (ketiganya sudah ada di `main`); `arsip-anak-duplikat` 5a85b87cf7, `arsip-jalan-tidak-dipakai` 6beef998dd, `musik-menu` 58e9e2ff0c (tidak ada di `main`).

## Selesai, sudah digabung (PR #50): musik latar tiap kerajaan (sesi 01LW, pemilik 2026-12-29, cabang `musik-kerajaan`)
- [x] 1. Rancangan alat, tangga nada, dan irama 19 kerajaan menurut daerah dan masanya (`MUSIK.md`)
- [x] 2. Perakit musik (`tools/buat_musik.py`); Sriwijaya dan Melayu yang lama dipertahankan
- [x] 3. Game memutar musik menurut kode kerajaan; `ASET.md`, `Panduan.kt`, catatan rilis
- [x] 4. Uji, build Alpha, contoh suara dikirim ke pemilik untuk didengar

Pemilik menggabungkannya ke `main` lewat PR #50. Tidak ada bab suara di `Panduan.kt`, jadi tidak ditambah.

## Selesai, menunggu dicoba: gabungkan PR #48 ke `main` (sesi 01LW, pemilik 2026-12-29: kerjakan sampai selesai tanpa konfirmasi; cabang `gabung-pr48`)
- [x] 1. `Permainan.kt` dipecah (3.726 -> 1.106 baris), 376 uji lulus
- [x] 2. Pecah `TampilanWilayah.kt`
- [x] 3. Gabungkan `main` (situs dan README dari `main`)
- [x] 4. Uji (385 lulus), Alpha build 201 terbit
- [x] 5. Gabung ke `main` dengan merge commit (PR #48 ikut tertutup)
- [x] 6. Website dan README: isi versi 21 kerajaan di atas tampilan `main`, tiga tombol tetap (Beta build dari `main` sesudah gabung)
- Alamat server main bersama: diganti di cabang `server-sendiri` (lihat di atas)

## Pengujian ulang `uji-pr48` (sesi 01Hj, pemilik 2026-12-28 18:50)
- [x] 375 uji lokal lulus pada `005ec37e`; perubahan `app/` sejak kompilasi terakhir yang berhasil dibaca, tidak ditemukan kesalahan (belum dikompilasi)
- [x] Uji baru `KeadaanJalanTest`: 4 kerajaan komputer di peta Nusantara, ratusan petak jalan; permainan yang dipulihkan di tengah tetap sama persis
- [x] Daftar centang uji HP: `UJI_HP.md`
- [x] Build Alpha 199 terbit (run 52291126385, `b5ae2ff4`), diminta pemilik 19:04
- Belum: uji HP, tahap 4 (alamat server Altare)

## Gabungan fitur main ke uji-pr48 (sesi 01LW, 2026-12-28)
- [x] Jarak seragam (pemain dan komputer), jalan lurus, warga lewat jalan
- [x] Uji main disesuaikan ke API cabang ini (berkas `AsalMain*Test.kt`); tidak ada fitur yang ketahuan hilang
- Belum: build app (Alpha) dan uji HP

## Laporan uji HP (pemilik 2026-12-28 23:16)
- Alpha build 199: masalah rumah dan bangunan sudah aman. Butir lain di `UJI_HP.md` belum dilaporkan.

## Diambil: pengujian dan lanjutan `uji-pr48` (pemilik 2026-12-28 18:50)
`session_01HjhGdTpkzErcG5YYHCnT59`. Sesi lain jangan mengerjakan `uji-pr48`. Build ditunda atas permintaan pemilik; `main` tidak digabung.
- [x] Uji ulang logika (376 lulus), periksa `app/` (dibaca, belum dikompilasi), uji kecocokan sesudah dimuat di tengah
- [x] Daftar centang uji HP: `UJI_HP.md` di cabang `uji-pr48`

## SERAH TERIMA: build `uji-pr48` diambil sesi AI lain (pemilik, 2026-12-28 18:45)
Sudah dikerjakan sesi 01Hj: Alpha build 199 terbit (2026-12-28). Langkah build di bawah tidak perlu diulang.
- Sudah di-push ke `uji-pr48`: jarak seragam, jalan lurus, warga lewat jalan, uji `AsalMain*` (375 uji lokal lulus). `app/` belum pernah dikompilasi.
- Langkah: jalankan workflow "APK" (`workflow_dispatch`) pada `uji-pr48` (mengganti rilis `alpha`), perbaiki bila gagal kompilasi, lalu minta pemilik menguji di HP. Jangan gabungkan ke `main` sebelum pemilik setuju.
- `main`: Beta build 198 sudah berisi perubahan yang sama.

## Selesai (di `alpha`): aturan komputer dan penggabungan ke `uji-pr48` (sesi 01LW, 2026-12-28)
- [x] `main`: komputer menata dengan aturan jarak yang sama dengan pemain
- [x] `uji-pr48`: jarak bangunan, jalan lurus, warga lewat jalan, aturan komputer
- [x] `uji-pr48`: cocokkan dengan uji `main`, pulihkan yang hilang

## Selesai (di `alpha`): jarak bangunan dan jalan lurus (sesi 01LW, cabang `main`, 2026-12-28)
- [x] Jarak semua bangunan: ujung penanda (arah x) boleh bersentuhan, antarderet (arah y) sela 1 petak
- [x] Jalan tukang lurus, tidak melengkung
- [x] Warga lewat jalan yang sudah dibuat
- 180+ uji lokal lulus; belum dicoba di HP.
- Sesudahnya: bawa perubahan yang sama ke `uji-pr48` (belum)

## Selesai, menunggu dicoba: tiga jalur unduhan, Stabil, Beta, Alpha (pemilik 2026-12-28 10:41)
Tahap 2 dan 3 diambil alih `session_01LWUWLXXxdm8vrYx6pmjfnx` (token sesi 01Hj habis). Stabil = rilis `stabil`; Beta = build `main` (rilis `uji`); Alpha = jalankan manual di cabang selain `main` (rilis `alpha`, khusus penguji).
- [x] 1. Workflow menerbitkan rilis `alpha` (di `main` dan `uji-pr48`; commit `main` memakai `[skip ci]` supaya tidak membuat build beta)
- [x] 2. Tiga tombol di website (daftar arsip jangan mencampur `alpha`)
- [x] 3. Pilihan jalur di Pengaturan game (bawaan Stabil; Beta selama Stabil belum ada)


## Selesai (di `alpha`): uji PR #48 di cabang `uji-pr48` (pemilik 2026-12-28 09:56)
Tahap 2 diambil alih `session_01LWUWLXXxdm8vrYx6pmjfnx`. **Koreksi pemilik 11:20:** jarak dan penanda bangunan ikut `main` (keputusan "seperti di PR" batal); setiap perilaku `main` yang tertimpa dipulihkan.
Sudah dipulihkan (belum dicoba di HP, app belum dikompilasi CI): tapak 1 petak rumah/lumbung/barak pemain, jarak gunung 1 petak, garis petak penanda, fondasi kecil, semak tanpa pohon bisa dibangun, obor tidak menimpa rumah. Komputer tetap 3 x 3. Sisa: periksa fitur `main` lain satu per satu (uji `main` tidak bisa dikompilasi di cabang karena API-nya berbeda).
`session_01HjhGdTpkzErcG5YYHCnT59`. **`main` jangan digabung dengan PR #48** sebelum pemilik selesai menguji di HP. Berhenti di akhir tiap tahap.
Keputusan: simpanan lama boleh hilang; jarak bangunan dibiarkan seperti di PR (boleh berbeda dari `AGENTS.md`); ketuk dua kali untuk pilih sejenis tidak masalah; kunci rilis dipakai; tombol pembaruan tetap.
- [x] 1. Catat, buat cabang `uji-pr48` (`main` + PR #48 `9588a8c`)
- [x] 2. Cek fitur kita (alun-alun, pasar, pindah/bongkar, puing, jalan, jembatan): logikanya ada di PR, 351 uji lulus; yang hilang hanya tombol "Semua" dan sudah dipulihkan (belum dikompilasi, dicek di tahap 3). Hanya bisa dicek di HP: penanda, obor, sapu dan animasi, tombol bawah di portrait
- [x] 3. Uji dipisah dari job berkunci rilis (`apk.yml`); APK uji build 194 dirakit dari `b2f314f` dengan kunci rilis, tidak diterbitkan (run 52214438532, artefak `AgeOfNusantara`)
- [x] 4. Panduan server di akun Altare pemilik (console.altare.gg), ganti alamat di `SoketWeb.kt`. Panduan dan `server-nusantara.zip` (templat Node.js, berkas utama `server.js`, lolos `/health` di sandbox) sudah diberikan; menunggu alamat `tuan:port` dari pemilik, lalu ganti `AlamatServer.RESMI` dan rakit ulang APK
- [x] 5. Daftar centang uji HP ditulis di `UJI_HP.md`; menunggu build Alpha dan hasil uji pemilik
- Catatan analisis PR: check hijau; 57 berkas `main` terhapus (13 uji, pecahan `Permainan.kt`, gambar); server bawaan milik fork (`ws://`); APK sekitar 63-66 MB.

## Selesai: perbarui README dan website (pemilik 2026-12-28 02:48)
`session_01LWUWLXXxdm8vrYx6pmjfnx`, langsung ke `main`.
- [x] `README.md`
- [x] `situs/`

## Selesai, menunggu dicoba: jembatan jalur ramai dan optimasi (pemilik 2026-12-28 00:58; dilanjutkan 01:55)
Diambil alih `session_01LWUWLXXxdm8vrYx6pmjfnx` (token sesi 01Hj habis), langsung ke `main`, satu commit per butir.
- [x] 1. Jembatan di tempat warga berenang, dan sambung jalan yang terputus
- [x] 2. `petakPuing`/`puingPindah` tidak membuat daftar baru berulang
- [x] 3. Jalur ramai yang sumbernya habis dibongkar
- [x] 4. Gambar dimuat lebih awal di utas latar
- [x] 5. Arsipkan riwayat lama `PROGRES.md`/`PERMINTAAN.md`
- [x] 6. `tools/buat_gambar.py` bisa membuat sebagian sprite saja

## Selesai, menunggu dicoba: jalan, pasar, animasi (pemilik 2026-12-28 00:19)
`session_01HjhGdTpkzErcG5YYHCnT59`, berurutan, langsung ke `main`. Sesi lain jangan mengerjakan ini.
- [x] 1. Tukang membuat jalan di jalur yang sering dilalui (rapi)
- [x] 2. Pasar tutup malam
- [x] 3. Harga pasar berubah-ubah
- [x] 4. Animasi interaksi lebih halus
- [x] 5. Periksa optimasi (belum dikerjakan, menunggu pemilik): (a) `PROGRES.md`/`PERMINTAAN.md` sekitar 100 KB, pindahkan riwayat lama ke arsip; (b) `tools/buat_gambar.py` perlu pilihan membuat sebagian sprite; (c) gambar dibaca saat pertama dipakai, pertimbangkan muat awal di utas latar; (d) `petakPuing`/`puingPindah` membuat daftar baru berulang; (e) jalur ramai tidak pernah dibongkar walau sumbernya habis

## Selesai: pecah `Permainan.kt` (pemilik 2026-12-27 23:33)
`session_01HjhGdTpkzErcG5YYHCnT59`, langsung ke `main`. - [x] Tipe ke `Jenis`/`Bangunan`/`Warga.kt`; letak, gerak, perintah, simpan ke fungsi ekstensi di `Letak`/`Gerak`/`Perintah`/`Simpan.kt`. Isi tidak diubah; 173 uji lulus

## Selesai, menunggu dicoba: puing dan rapikan catatan (pemilik 2026-12-27 23:08)
`session_01HjhGdTpkzErcG5YYHCnT59`, bertahap, langsung ke `main`.
- [x] 1. Puing bisa dibersihkan: warga lewat ketuk puing lalu "Bersihkan", tukang otomatis (hanya puing pihaknya, sesudah sumur baru, sebelum jalan). Uji `PuingTest`. Menunggu dicoba
- [x] 2. Rapikan catatan basi; aturan jarak bangunan final ada di `AGENTS.md`
- [x] 3. `Permainan.kt` sudah dipecah; nama gambar per bingkai dilewati atas persetujuan pemilik (kecuali terasa patah-patah). Langkah berikutnya: tunggu laporan tes build 188

## Selesai, menunggu dicoba: jarak bangunan, tempat menyapu, notifikasi (pemilik 2026-12-27 21:28)
`session_01LWUWLXXxdm8vrYx6pmjfnx`, langsung ke `main`.
- [x] Jarak gunung 1 kotak dari penanda; petak hutan tanpa pohon bisa dibangun
- [x] Perempuan hanya menyapu di halaman rumah dan tanah kosong
- [x] Kabar dan peringatan tidak saling menimpa

## Selesai, menunggu dicoba: obor tidak menimpa rumah berdempetan (pemilik 2026-12-27 21:16)
`session_01LWUWLXXxdm8vrYx6pmjfnx`, langsung ke `main`.
- [x] Obor menghindari gambar rumah, lumbung, dan barak (termasuk tangga); tanpa tempat = tanpa obor

## Selesai, menunggu dicoba: koreksi build 183 (pemilik 2026-12-27 20:52)
`session_01LWUWLXXxdm8vrYx6pmjfnx`, langsung ke `main`.
- [x] Aturan jarak kembali seperti sebelum build 183 (rumah/lumbung rapat)
- [x] Gambar tahap bangun untuk rumah, lumbung, barak diperkecil supaya tidak menindih tetangga
- [x] Penanda rumah 1x3 (memanjang searah atap), bukan 3x3

## Diganti (lihat koreksi di atas): petak bangunan tidak saling menimpa (pemilik 2026-12-27 18:23)
`session_01LWUWLbJojJRGcH2PVWJJse`, langsung ke `main`.
- [x] Petak 3x3 antar bangunan (dan dengan alun-alun) boleh bersentuhan, tidak boleh bertumpuk; berlaku juga untuk pindah dan komputer

## Selesai, menunggu dicoba: seret blueprint dan kotak penunjuk (pemilik 2026-12-27 18:09, PR #47, build-182)
`session_01LWUWLbJojJRGcH2PVWJJse`, langsung ke `main`.
- [x] Geser rumah awal Melayu di 102,127 yang terlalu dekat gunung
- [x] Blueprint bangun dan pindah bisa diseret (pindah kini lewat blueprint, lalu tombol Pindahkan)
- [x] Garis kotak kecil di sekitar blueprint: hijau bisa dibangun, merah tidak

## Selesai, menunggu dicoba: jarak bangunan dari gunung (pemilik 2026-12-27 17:52)
`session_01LWUWLbJojJRGcH2PVWJJse`, langsung ke `main`.
- [x] Bangunan baru atau dipindahkan berjarak 2 petak dari gunung (dihitung dari penanda 3x3, `JARAK_GUNUNG`), dengan uji
- Rumah awal yang tadinya di dalam jarak ini sudah digeser (lihat di atas)

## Selesai, menunggu dicoba: sisa kelancaran gambar dan api obor (PR #46, build-179)
`session_01LWUWLbJojJRGcH2PVWJJse`, meneruskan `session_01HjhG...`.
- [x] Api obor tidak tembus di depan bangunan (`tertutupBangunan`, cek piksel)
- [x] Kurangi alokasi per bingkai (`DaftarAntre.kt`; `semuaGedung` dan `didirikan` dipakai ulang). Sisa: nama sprite masih dirangkai tiap bingkai (`gambarJadi`, `gambarPasar`, `rupaPenjual`)
- Lag zoom out: tidak diubah, menunggu pengukuran di HP

## Selesai sebagian, menunggu dicoba: kelancaran gambar tiap bingkai (pemilik 2026-12-27 16:59, sisa kuota 8%)
`session_01HjhGdTpkzErcG5YYHCnT59`, langsung ke `main`. Sesi lain boleh meneruskan yang belum dicentang.
- [x] `GambarDunia.kt`: tanpa daftar salinan warga/musuh per bingkai; nomor insan tidak lagi dicari dengan `indexOf`
- [x] (sesi 01LWUWLbJ) `urutanBenda`/`urutanSela` dulu membuat Pair dan lambda tiap bingkai; `semuaGedung` dan pengecekan `peta.benda` juga tiap bingkai
- [x] Lag saat digeser dalam keadaan zoom out: pemilik mencoba di HP (2026-12-27 18:09), sejauh ini aman
- [x] (sesi 01LWUWLbJ) Api obor tembus di depan bangunan (tiru `catatPohon`/`tertutupPohon` di `GambarDunia.kt`)

## Selesai, menunggu dicoba: laporan pemain (pemilik 2026-12-27 16:36)
`session_01HjhGdTpkzErcG5YYHCnT59`, berurutan, langsung ke `main`. Sesi lain jangan mengerjakan ini.
- [x] 1. Sandbox: alun-alun Melayu harus di wilayah Melayu
- [x] 2. Warga/pegawai musuh tidak menyeberang ke wilayah pemain untuk menyalakan obor; tidak menyalakan obor siang hari
- [x] 3. Warga baru (anak yang dewasa) darahnya penuh
- [x] 4. Penganggur tidak mampir ke pasar
- [x] 5. Membersihkan sumur: menimba dengan ember (`kuras_*`), tanpa sapu
- [x] 6. Api hanya digambar pada sprite yang memegang obor; tukang punya sprite berobor (`obor_tukang_*`)
- [x] 7. Api tertutup tajuk pohon yang ada di depannya (bangunan belum)

## Selesai: pasar, penganggur, jarak bangunan, pindah (pemilik 2026-12-27 11:28)
`session_01HjhGdTpkzErcG5YYHCnT59`, langsung ke `main`. Menunggu dicoba di HP.
- [x] 1. Pasar: 2 pedagang lelaki dan 2 perempuan, sprite terpisah dari lapak (`penjual_*`), lebih sibuk bila ada pembeli
- [x] 2. Gerak tangan (`isyarat_*`, `bicara_*`) menggantikan balon teks, di pasar maupun di tempat lain
- [x] 3. Warga menganggur berdiri di pasar paling lama 4 detik (`DETIK_DI_PASAR`), lalu kembali ke tempat semula
- [x] 4. Penanda petak 3x3 lagi (hanya gambar). Rumah/lumbung boleh bersebelahan tanpa jarak pada satu sumbu dan berselang 1 petak pada sumbu lain (atapnya akan menimpa); pintu tetangga tetap bebas. Komputer masih menata longgar
- [x] 5. Pindah = bangun ulang dengan 70% biaya, 2 warga langsung mengerjakan; puing lama tampak sampai berdiri (ikut tersimpan)

## Selesai: perbaikan dan optimasi (pemilik 2026-12-27 11:08)
Sesi `session_01LWUWLYgSe3X1puSGNN3BBs`. Berurutan, tiap tahap langsung digabung ke `main`.
- [x] 1. Bug rumah awal yang dipindahkan (cabang `perbaiki-pindah`)
- [x] 2. APK diperkecil: sprite WebP lossless
- [x] 3. Pecah berkas besar, rapikan catatan basi (PR #45). **Sesi 01Hj:** `Permainan.kt` kini sebagian di `PegawaiIstana.kt`, `MalamHari.kt`, `Pertempuran.kt`, `KandangTernak.kt`, `Pekerjaan.kt`; `TampilanWilayah.kt` di `GambarDunia.kt` dan `AksiTombol.kt` (fungsi ekstensi, isi tidak berubah). Ambil `main` terbaru dan pindahkan perubahanmu ke berkas tersebut
- Kelancaran gambar tiap bingkai: diselesaikan sesi lain (PR #46)

## Status sekarang
- **Di `main`:** tahap 1 sampai 9, audio per kerajaan, suara kerbau, dan logo baru.
- **Tahap 10 dan 11** (kandang ayam dan domba, pintu kandang oleh warga, keterangan, menu bangun berikon): di `main` (PR #22, rilis `uji` build 85), menunggu dicoba.
- **Sudah dicoba pemilik (laporan 2026-12-24, build 80):** tampilan, grafis, ladang, pembangunan 3 tahap, minimap, semua suara dan slider volume, simpan dan lanjutkan, menu jeda, naik zaman, tingkat kesulitan, tumbuh ulang, dan tombol pembaruan: **oke**.
- **Ditunda:** masih lag saat zoom out, terutama saat digeser (sudah dicoba setelah PR #23).
- Tiap build di `main` diarsipkan sebagai rilis `build-N`. APK terbaru: https://github.com/bhinneka45/Era-of-Nusantara/releases/tag/uji
- Suara untuk tahap 10: `ternak_ayam_0.ogg` dan `ternak_domba_0.ogg` sudah tersedia (dimuat otomatis bila `Bunyi` bernama `TERNAK_AYAM` dan `TERNAK_DOMBA`).

## PR #23: lag saat zoom out, belum beres (ditunda)
Cabang `lag-zoom`, sesi `session_01HjhGdTpkzErcG5YYHCnT59`. Hanya bagian menggambar.
- [x] Sprite digambar sebatas bagian yang berisi (tepi tembus pandang dilewati)
- [x] Tanah memakai potongan lama saat tingkat zoom berganti, tanpa hiasan untuk gambar sementara

## Keputusan
- Permainan berlangsung di peta per wilayah kerajaan, bukan di seluruh Nusantara. Peta Nusantara menjadi layar pemilihan wilayah. Peta yang lebih besar dipertimbangkan setelah semua tahap selesai.

## Keputusan terbuka
- Fitur kapal direncanakan pemilik (2026-12-24); rancangan dan tahapnya belum dibahas.
- Belum ditentukan: bonus tiap kerajaan, apakah antarpulau butuh kapal (dan di tahap berapa).
- Kerajaan yang ditandai berasal dari zaman berbeda; ini disengaja sebagai game, bukan peta sejarah.

## Kendala yang pernah dihadapi
| Kendala | Penyelesaian |
|---|---|
| Repositori memakai SHA-256, `actions/checkout@v4` gagal ("couldn't find remote ref") | Clone manual di workflow. Jangan diganti kembali ke `actions/checkout`. |
| Lingkungan kerja AI tidak punya Android SDK dan tidak bisa mengunduh paket | APK dibangun di GitHub Actions. Logika `inti/` bisa diuji lokal dengan `kotlin-compiler-embeddable` dari folder `lib` Gradle. |
| Rilis gagal di `main`: "no git remotes found" (kode diambil lewat `git fetch` tanpa remote) | `GH_REPO` diisi pada langkah penerbitan. Langkah ini tidak diuji oleh build PR; cek hasil build `main` setelah menggabungkan. |
| `gh release view` (GraphQL) ditolak di sesi Claude Code | Pakai `gh api repos/bhinneka45/era-of-nusantara/releases/tags/uji`. |

## Keterbatasan yang diketahui
- Agak lag saat zoom out (laporan pemilik 2026-12-24, Poco X8 Pro Max). PR #23 belum cukup (dicoba pemilik di build 87): masih lag, terutama saat digeser dalam keadaan zoom out. Ditunda; penyebab belum diukur, ukur dulu sebelum mengubah lagi.
- AI belum bisa menjalankan tampilan di HP atau emulator; pengujian tampilan dilakukan pemilik.
- Garis pantai disederhanakan; pulau kecil banyak yang tidak ada.
- Simpan game hanya satu tempat (otomatis). Simpanan dibuang bila bentuk datanya berubah di versi baru (`VERSI_SIMPAN`).

## Catatan kerja (terbaru di atas)

- 2027-01-03 (01LW): pohon lama (`pohon_*`, `kelapa_*`) diganti `flora_*` yang dipangkas setepat isi; `Flora.pohon/pantai/pangan` memilih rupa menurut bentang alam (hanya gambar, aturan permainan tidak berubah). Tanaman pangan yang habis masih meninggalkan gambar `semak_kosong`. Belum dicoba di HP.
- 2027-01-02 (01Hj, cabang `alpha`): purwarupa gunung `tools/rancang_gunung.py` (medan ketinggian, bayangan diri, pohon per tajuk). Belum dipakai game; yang harus diputuskan sebelum dipasang ada di `RANCANGAN_GUNUNG.md`.
- 2027-01-02 (01LW, cabang `alpha`): cahaya alami tiga tahap: tabel warna baru (`SuasanaHari`), bayangan bergerak (`SuasanaHari.bayangan`, `sprite()` digambar dua kali), dan shader AGSL (`PengolahWarna`, API 33+, cadangan `ColorMatrix`). Shader disahkan dengan Skia; tampilannya belum dilihat di HP.
- 2027-01-02 (01Hj, cabang `alpha`): wilayah vasal bertahap 1-3 (`UMUR_TAHAP` 1200 dan 2880 detik, vasal 2x; berhenti saat diserang), tiap tahap satu rumah dan 2 penduduk; pekerja 2-4 (`WargaWilayah.kt`, hanya tampilan), sawah untuk penghasil makanan. Muaro Jambi, Lampung, Sambas (emas) tidak punya tambang di dekatnya: digambar tumpukan. Hasil peti tidak berubah. `VERSI` 26. Belum dicoba di HP.
- 2027-01-02 (01Hj, cabang `alpha`): kapal asing membayar biaya labuh `BIAYA_LABUH` 20 (separuh tanpa dermaga); tiap kapal ke-3 hanya menginap; lainnya menawar membeli `MUATAN` 60 barang (`tawar`, perintah `tw`, `VERSI` 25), komputer menjual bila sisa 200. Wilayah vasal tetap memberi emas langsung. Pedagang: `tools/gambar_pedagang.py`. Harga dan jumlah belum diuji dengan permainan sungguhan; belum dicoba di HP.
- 2027-01-02 (01LW): atas permintaan pemilik, `alpha` (a63403d2) digabung ke `main`, termasuk alamat server main bersama milik pemilik. Uji dua HP belum dilaporkan.

- 2027-01-01 (01LW, rencana, cabang `alpha`): ganti nama tampilan "Telik Sandi" jadi "Telik" (kode dan nama gambar tetap).
- 2027-01-02 (01Hj, cabang `alpha`): penjaga wilayah vasal punya letak sendiri (`Vasal.kt`, `majukanPenjaga`): meronda titik `RONDA` radius 5, mendatangi penyerang, menusuk hanya dari `JANGKAU_TOMBAK` dengan 6 luka tiap 1,5 detik per penjaga (dulu gabungan, dari mana saja dalam 8 petak). `VERSI` 24. Belum dicoba di HP.
- 2027-01-02 (01LW, cabang `alpha`): revisi Balai Sandi: 40 kayu, sejak Wanua (Telik juga; Jagabaya dan Penyusup tetap Kedatuan). Jagabaya meronda kota (atau sekitar tempat terakhir disuruh), mengendus dari 9 petak, memburu Telik/Penyusup (daya 2x, laju 1.6). `VERSI` 23. Belum dicoba di HP.
- 2027-01-02 (01LW, cabang `alpha`): tahap 6: komputer tingkat sedang ke atas memberi upeti (sesudah 10 menit, paling banyak 3 vasal), membuat jalan, dan mengirim pedagang; yang tangguh juga menaklukkan wilayah merdeka; tingkat tinggi melatih Penyusup dan mengirimnya tiap pagi lalu menariknya setelah api menyala. Satuan Balai Sandi tidak ikut gelombang serbuan. Jelajah otomatis (`Jelajah.kt`, perintah `jh`, `VERSI` 22, ikon `sikap_jelajah`). Keseimbangan belum diuji dengan permainan sungguhan; belum dicoba di HP.
- 2027-01-02 (01LW, cabang `alpha`): build Balai Sandi diperbaiki (salah jenis di uji, jeda serang kembar, dua uji lain). Gambar sendiri (`buat_gambar.py sandi`, `penyusup`). Penyamaran Penyusup baru dibuat sekarang (`tersamar` di `Intai.kt`). Api tidak lagi menghentikan langkah pemadam. Komputer belum melatih Penyusup. Belum dicoba di HP.
- 2027-01-01 (01LW, cabang `alpha`): nama tampilan satuan pengintai jadi "Telik" (enum dan nama gambar tetap). Menggantikan "Telik Sandi" di catatan di bawah.
- 2027-01-01 (01LW, cabang `alpha`): unit Telik Sandi (`inti/Intai.kt`), dilatih di candi, paling banyak 3, pandangan 12, baru ketahuan dari jarak dekat (2,5 bergerak, 1,6 diam, 0,9 diam di hutan, 4 dari menara/candi), tidak menyerang sendiri; gambar `*telik_*` dari `buat_gambar.py telik`. Belum dicoba di HP.
- 2027-01-01 (01LW, cabang `alpha`): vasal tahap 5, kapal dagang asing (`inti/KapalAsing.kt`, versi simpanan 20 karena 19 dipakai R2): tiap kerajaan pesisir disinggahi tiap 2 pagi, satu wilayah pesisir tiap pagi; emas 25-80 (separuh tanpa dermaga); gambar `asing_*`. Netral. Belum dicoba di HP.
- 2027-01-01 (01LW, cabang `alpha`): vasal tahap 5, kapal dagang asing (`inti/KapalAsing.kt`, versi simpanan 19): tiap kerajaan pesisir disinggahi tiap 2 pagi, satu kampung pesisir tiap pagi; emas 25-80 (separuh tanpa dermaga); gambar `asing_*` dari `gambar_kapal.py`. Netral. Uji inti 433 lulus. Belum dicoba di HP.
- 2027-01-01 (01LW, cabang `alpha`): pedagang dan kapal dagang kini satu per vasal dan tidak memakan jatah penduduk. Belum dicoba di HP.
- 2027-01-01 (01LW, cabang `alpha`): vasal tahap 4, pedagang dari pasar dan kapal dagang dari dermaga (`inti/Pedagang.kt`, versi simpanan 18), dermaga kecil kampung seberang; uji inti 429 lulus. Belum dicoba di HP.
- 2027-01-01 (01LW, cabang `alpha`): kabut wilayah. `inti/Kabut.kt` (jarak pandang orang 7, kapal 9, bangunan 6, menara dan candi 11 petak; jelajah ikut simpanan, versi 15), tirai di `LukisKabut` untuk peta utama, peta kecil, dan peta besar; lawan tersembunyi tidak digambar dan tidak bisa diketuk. Komputer tidak terpengaruh. Belum dicoba di HP.
- 2026-12-31 (01LW, cabang `alpha`): Tombol sikap di layar mendatar pindah ke deret bawah (`Hud.tataTombol`, hanya gambar, 50x40 dp, mengecil bila sempit, paling kecil 34 dp lalu kembali ke baris atas). Mode tegak tidak berubah. Belum dicoba di HP. Belum dicoba di HP.
- 2026-12-31 (01LW, cabang `alpha`): butir 8: tujuh ikon sikap dan urutan tombol dari pemilik; uji inti 407 lulus, tampilan diperiksa lewat build CI. Belum dicoba di HP.
- 2026-12-31 (01LW, cabang `alpha`): butir 7: Sikap.SIAGA_BERSAMA (pandang 8, panggil 10, kejar 14 petak); uji inti 407 lulus. Belum dicoba di HP.
- 2026-12-31 (01LW, cabang `alpha`): butir 6: Sikap.kt, perintah SIKAP/SIKAP_BARAK, simpanan versi 14, tombol Sikap; uji inti 406 lulus, tampilan menunggu build CI. Belum dicoba di HP.
- 2026-12-31 (01LW, cabang `alpha`): butir 5: Kesulitan.BRUTAL (kode 5), keroyok sasaran lemah, jarak bela 18; uji inti 401 lulus. Belum dicoba di HP.
- 2026-12-31 (01LW, cabang `alpha`): butir 4: panel penempatan warga (perintah baru KERAHKAN); uji inti 401 lulus, tampilan menunggu build CI. Belum dicoba di HP.
- 2026-12-31 (01LW, cabang `alpha`): butir 3: pembangun ingat pekerjaan semula (hanya pihak manusia), ikut simpanan versi 13; uji lokal 400 lulus. Belum dicoba di HP.
- 2026-12-31 (01LW, cabang `alpha`): butir 2: `Kesulitan.SANGAT_MUDAH` (kode 4); pilihan tingkat jadi tiga per baris. Belum dicoba di HP.
- 2026-12-31 (01LW, cabang `alpha`): butir 1: tombol pilihan di kiri bawah saat mendatar. Belum dicoba di HP.
- 2026-12-31 (01LW, cabang `alpha`): sisa tahap 3: `Hud.judul` (huruf Cinzel dan garis hias) untuk kartu bangunan, peta besar, dan panel menang/kalah; latar peta besar pekat; kotak pesan berbingkai. Belum dicoba di HP.
- 2026-12-30 (cabang `alpha`): perbaiki kapal maju mundur saat mengejar. `tuju` dipanggil ulang tiap sasaran pindah petak dan kapal mundur ke tengah petaknya karena `lurusAman` menolak garis lebih dari 3 petak; kini garis kapal diperiksa sepanjangnya, dan jalur dipertahankan bila ujungnya masih dalam jarak tembak. Uji `kapalYangMengejarTidakMajuMundur`. Belum dicoba di HP.
- 2026-12-30 (01Hj): tata letak bar atas mode mendatar satu baris (`Hud.mendatar`); mode tegak tidak berubah.

- 2026-12-30 (cabang `alpha`): revisi pencahayaan (permintaan 18:23). `SuasanaHari` kini punya titik fajar, terbit, pagi, siang, sore, petang, senja, dan malam dengan beda kuat (pengali warna, cahaya langit, sorot matahari, kabut, kadar malam), berubah terus menurut jam. Lapisan gelap lama (muncul mendadak 8 detik) dibuang. Obor, jendela, dan peronda menerangi tanah; api dan tulisan digambar di atas lapisan warna. Belum dicoba di HP.
- **2026-12-30** (Claude Sonnet 5.6, sesi 01LW, cabang `alpha`): kelima tahap tampilan saat bermain selesai, Alpha build 219. Ikon (`buat_ikon.py`), bidang kayu-emas (`Gaya.panel`), laut bergerak (`LukisLaut`), warna menurut jam (`LukisSuasana`, `SuasanaHari`), burung (`LukisBurung`). 394 uji lulus, potret layar siang pagi diperiksa. Belum dicoba di HP; tampilan sore/malam belum dipotret; kelancaran (seluruh dunia kini digambar lewat satu lapisan berwarna) perlu dicek di HP. `alpha` belum digabung ke `main`.
- **2026-12-30** (Claude Sonnet 5.6, sesi 01LW): peta permainan disamakan gayanya dengan halaman awal: `LukisanSatelit` (inti) melukis petak permainan untuk peta kecil, peta besar, dan peta pilih kerajaan; di layar permainan ditambah rona laut dalam dan lereng, dan warna petak diolah ulang (`buat_gambar.py`, hanya `petak_`/`tepi_`). Bentuk pulaunya tetap peta permainan. 392 uji lokal lulus. Belum dicoba di HP.
- **2026-12-30** (Claude Sonnet 5.6, sesi 01Hj): peta halaman awal disusun ulang dari data Natural Earth bergaya citra satelit (permintaan pemilik 10:36); jalur kapal dan asap gunung dicocokkan dengan geografi asli. Peta layar pilih kerajaan dan peta permainan belum diubah. Belum dicoba di HP.
- **2026-12-30** (Claude Sonnet 5.6, sesi 01Hj): tahap 2 di `ui-tema`: halaman awal baru (`TampilanPeta.kt`), peta dilukis ulang (`tools/gambar_nusantara.py`), jung, asap gunung api, awan, burung, dan bangunan pusat di peta (`BerandaHidup.kt`), `Kamera.aturRuang`. 390 uji lokal lulus. Belum dicoba di HP.
- **2026-12-29** (Claude Sonnet 5.6, sesi 01Hj): tata ulang tahap 1 di `ui-tema`: `Hiasan.kt`, tekstur kayu dan lontar (`tools/buat_antarmuka.py`), huruf Cinzel, tombol dan dialog baru, "Cara bermain" layar penuh berkelompok. 388 uji lokal lulus; terkompilasi dan dipotret lewat `pratinjau-ui`. Belum dicoba di HP.
- **2026-12-29** (Claude Sonnet 5.6, sesi 01Hj): tanda serangan (trompet tanduk) dan musik perang 21 kerajaan (`tools/buat_perang.py`, `Permainan.perang`, `Suara.perang`). 386 uji lokal lulus. Tanda dan musiknya sudah didengar pemilik; di dalam game belum dicoba di HP. Ukuran APK naik sekitar 11 MB.
- **2026-12-29** (Claude Sonnet 5.6, sesi 01Hj): lagu menu kiriman pemilik dipasang (menu utama, persiapan/room, obrolan di room; saat permainan tetap musik kerajaan). Belum dicoba di HP. PR #51 (lagu menu buatan sendiri) jangan digabung tanpa persetujuan pemilik.
- **2026-12-29** (Claude Sonnet 5.6, sesi 01LW): PR #48 sudah di `main`, Beta terbit. Website dan README diperbarui untuk game versi 21 kerajaan. Belum dicoba di HP. Sisa: alamat server main bersama (nanti).

- 2026-12-29 (sesi 01LW): server main bersama diganti ke `age-of-nusantara.go.tryaltare.ai:28400` di cabang `server-sendiri`. Belum dicoba dengan HP.
- 2026-12-29 (sesi 01LW): musik latar sendiri untuk 19 kerajaan (`tools/buat_musik.py`, rancangan di `MUSIK.md`). 385 uji lulus, build Alpha berhasil. Belum didengar pemilik.
- **2026-12-29** (Claude Sonnet 5.6, sesi 01LW): penggabungan PR #48: `Permainan.kt` dan `TampilanWilayah.kt` dipecah, `main` digabung ke `gabung-pr48` (kode versi cabang karena perubahan `main` sudah dipindahkan ke sana; `situs/` dan `README.md` versi `main`). Belum dicoba di HP.

- **2026-12-28** (Claude Opus 5.6, dari fork `yourbestregard`): Kiriman seluruh pengembangan fork: peta Nusantara dengan 21 kerajaan, satuan khas, kapal, pertahanan kota, panduan, dan main bersama. Isi `inti/` dan `app/` menjadi versi fork; yang ada di sini dan belum ada di fork (alun-alun, pasar, pindah, bongkar, puing, kirim warga, kabar menganggur, jembatan di jalur renang) sudah ditulis ulang di atasnya. Tautan, tempat rilis, nomor build, dan catatan pemilik tetap milik repositori ini. 359 uji `inti` lulus; yang terbaru belum dicoba di HP. Yang berubah bagi pemain: simpanan lama tidak bisa dilanjutkan, dan antar bangunan selalu ada jarak.

- **2026-12-28** (Claude Sonnet 5.6, sesi 01LWUWLX): tiga saluran di website dan Pengaturan (`Saluran`); info tiap saluran diambil dari rilisnya. Uji inti 180 lulus. Belum dicoba di HP.

- **2026-12-28** (Claude Sonnet 5.6, sesi 01LWUWLX): `README.md` dan `situs/` disamakan dengan game sekarang (istana, pasar, tingkat kesulitan, tapak, kontrol baru, gambar `istana.png`/`pasar.png`).
- **2026-12-28** (Claude Sonnet 5.6, sesi 01LWUWLX): jembatan di sungai yang sering direnangi dan jalur lama sepi dipangkas (`Kota.rencanakanJembatan`, `pangkas`); daftar puing hemat; gambar utama dimuat di awal; `buat_gambar.py` bisa sebagian; riwayat lama diarsipkan. Uji inti 179 lulus. Belum dicoba di HP.
- **2026-12-28** (Claude Sonnet 5.6, sesi 01Hj): pasar tutup malam; harga jual beli berubah (`hargaPasar`, 0.5-1.7 kali, pulih tiap hari, tersimpan); bingkai tengah 4..6 untuk gerak tangan (`bingkaiHalus`). Belum dicoba di HP.
- **2026-12-28** (Claude Sonnet 5.6, sesi 01Hj): jalan dari jejak warga (`Kota.telaahJejak`/`ramai`: ambang `AMBANG_JEJAK`, maks `MAKS_RAMAI` petak per pihak, tanpa menebang pohon, ikut tersimpan). Uji `JalurRamaiTest`. Belum dicoba di HP.
- **2026-12-27** (Claude Sonnet 5.6, sesi 01Hj): `Permainan.kt` dipecah (rincian di atas). Tidak ada perubahan perilaku, jadi tidak ada baris catatan rilis.
- **2026-12-27** (Claude Sonnet 5.6, sesi 01Hj): puing bisa dibersihkan; catatan dirapikan. Pemilik sudah mencoba di HP: rumah berdempetan, seret blueprint, dan bermain sebagai Melayu oke. Tukang menimba sumur belum dilaporkan. Puing sendiri belum dicoba di HP.
- **2026-12-27** (Claude Sonnet 5.6, sesi 01LWUWLX): `JARAK_GUNUNG` 2 jadi 1, dihitung dari penanda (rumah 1 x 3); petak `HUTAN` tanpa pohon bisa dibangun (semaknya dibersihkan di `tempati`); `Kota.bolehSapu`; kabar dan minimap di bawah `Hud.bawahPesan`. Uji inti 171 lulus; tata letak hanya dikompilasi CI; belum dicoba di HP.
- **2026-12-27** (Claude Sonnet 5.6, sesi 01LWUWLX): obor tidak lagi diletakkan di atas gambar rumah, lumbung, atau barak (`Kota.tertimpaGambar`); bila semua letak tertimpa, bangunan itu tanpa obor. Belum dicoba di HP.
- **2026-12-27** (Claude Sonnet 5.6, sesi 01LWUWLX): aturan `muat` build 183 dibatalkan (`bisaRapat` kembali). Sprite `fondasi_kecil_0..2` (1,8 x 1 petak) untuk bangunan `setengah == 0`. Penanda rumah 1 x 3 (`penandaY`). Uji inti 168 lulus; tampilan dicek lewat gambar tiruan di komputer; belum dicoba di HP.
- **2026-12-27** (Claude Sonnet 5.6, sesi 01LWUWLbJ): petak minimal 3x3 antar bangunan boleh bersentuhan, tidak boleh bertumpuk atau menimpa alun-alun (`muat`); `bisaRapat` dihapus. Bangunan yang sudah bertumpuk di simpanan lama tidak diubah. Batu, pohon, dan endapan masih boleh berada di tepi petak rumah. Uji inti lulus; belum dicoba di HP.
- **2026-12-27** (Claude Sonnet 5.6, sesi 01LWUWLbJ): rumah Melayu 102,127 jadi 99,129 (permainan baru; petak lama tetap datar untuk simpanan lama). Rancangan bisa diseret (`Sentuhan.SERET`), pindah lewat tombol Pindahkan, kotak hijau/merah dari `Permainan.petakSah`. Uji inti lulus; tampilan hanya dikompilasi CI; belum dicoba di HP.
- **2026-12-27** (Claude Sonnet 5.6, sesi 01LWUWLbJ): jarak 2 petak dari gunung dipasang di `muat`, berlaku untuk pemain, pindah bangunan, dan komputer. Uji sawah komputer diubah agar membuat sendiri keadaan kayu berlebih dan makanan kurang (dulu bergantung jalannya permainan). Semua uji inti lulus; belum dicoba di HP.
- **2026-12-27** (Claude Sonnet 5.6, sesi 01LWUWLbJ): api obor tertutup bangunan di depannya (piksel, bukan kotak), dan lapisan gambar dipakai ulang tanpa Pair/lambda tiap bingkai. Hanya dikompilasi CI; belum dicoba di HP.
- **2026-12-27** (Claude Sonnet 5.6, sesi 01Hj): alokasi per bingkai dikurangi sebagian (rincian dan sisanya di atas). Kuota pemilik hampir habis, jadi tidak diteruskan. Hanya dikompilasi CI; belum dicoba di HP.
