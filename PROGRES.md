# Progres pengembangan

Terakhir diperbarui: 2026-12-27

## Sedang dikerjakan: jembatan jalur ramai dan optimasi (pemilik 2026-12-28 00:58; dilanjutkan 01:55)
Diambil alih `session_01LWUWLXXxdm8vrYx6pmjfnx` (token sesi 01Hj habis), langsung ke `main`, satu commit per butir.
- [x] 1. Jembatan di tempat warga berenang, dan sambung jalan yang terputus
- [ ] 2. `petakPuing`/`puingPindah` tidak membuat daftar baru berulang
- [x] 3. Jalur ramai yang sumbernya habis dibongkar
- [ ] 4. Gambar dimuat lebih awal di utas latar
- [ ] 5. Arsipkan riwayat lama `PROGRES.md`/`PERMINTAAN.md`
- [ ] 6. `tools/buat_gambar.py` bisa membuat sebagian sprite saja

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

## Temuan pemeriksaan 2026-12-27 (sesi 01LW, belum diperbaiki, menunggu pemilik)
- [x] Bug: rumah awal yang dipindahkan masih tergambar di tempat lama, dan kembali ke tempat lama sesudah dimuat (dari PR #42)
- [x] APK 62 MB: sprite PNG bisa jadi WebP lossless (contoh acak sekitar 37% lebih kecil)
- [x] Gambar tiap bingkai membuat banyak daftar baru (beres di PR #46; sisa: nama sprite masih dirangkai tiap bingkai)
- [x] Catatan basi di PERMINTAAN.md dan PROGRES.md

## Selesai dan digabung: pindah bangunan dan petak diperkecil (PR #42, build-164)
**Cabang:** `pindah-petak`, sesi `session_01LWUWLYgSe3X1puSGNN3BBs`; sesi lain jangan mengerjakan ini.
- [x] Bangunan bisa dipindahkan
- [x] Petak (tapak) bangunan diperkecil, gambar tetap (rumah, lumbung, barak jadi 1 petak, jarak tengah 2; jarak kosong antar bangunan dihapus)

## Selesai dan digabung: daftar 2026-12-27 (PR #41, build-162)
**Cabang:** `daftar-27`, sesi `session_01LWUWLYgSe3X1puSGNN3BBs`; sesi lain jangan mengerjakan butir ini. Pemilik yang menggabungkan.
- [x] Sumur tidak dilewati warga
- [x] Anak-anak perempuan
- [x] Tukang dan pegawai ikut menggiring ternak saat malam
- [x] Bangunan bisa dihapus
- [x] Pasar jual beli dengan emas

## Selesai dan digabung: tambahan PR #40 (pemilik 2026-12-27 04:15)
**Cabang:** `tahap-d`, `session_01HjhGdTpkzErcG5YYHCnT59`; sesi lain jangan mengerjakan dua butir ini.
- [x] Tukang merawat: memperbaiki bangunan, menyapu alun-alun (animasi), membantu menyalakan obor
- [x] Interaksi sosial: penduduk berhenti dan mengobrol

## Daftar permintaan pemilik 2026-12-27 03:51 (belum dikerjakan, belum diklaim)
Baru dicatat; rinciannya di `PERMINTAAN.md`. Yang sama dengan permintaan lama atau sudah dikerjakan sudah dibuang.
- [x] Tukang membersihkan dan merawat sumur juga (dengan animasi); menyapu alun-alun sudah ada (PR #40). Pemilik: untuk sesi berikutnya

## Di `main`: menggabungkan PR #37 (disetujui pemilik 2026-12-26 23:43)
**Cabang:** `gabung-pr37` (sesi 01Hj), lalu langsung ke `main` supaya PR #37 tercatat Merged; sesi lain jangan mengerjakan ini.
- [x] Gabungkan; posisi rumah dan jalan tetap versi `main`
- [x] Peta kecil tetap menampilkan warga sendiri yang tidur
- [x] Rumah hancur: penghuni yang tidur keluar hidup-hidup
- [x] Uji inti lulus, build sukses

## Antrean sesudah PR #36 (tiap tahap PR sendiri, berurutan, tunggu pemilik)
Dikerjakan sejak 2026-12-27 03:50 oleh `session_01HjhGdTpkzErcG5YYHCnT59` di cabang `tahap-b`, `tahap-c`, `tahap-d` (bertumpuk; gabungkan berurutan); sesi lain jangan mengerjakan ini.
- [x] B: titik kumpul barak; pilih semua per jenis unit; ketuk tiga kali = semua sejenis di layar
- [x] C: tombol bangunan untuk menempatkan warga (menganggur atau sudah bertugas)
- [x] D: notifikasi anak menjadi warga, dan warga menganggur beserta penyebabnya

## Di `main`: desain ulang alun-alun (permintaan pemilik 2026-12-26 22:30)
**Cabang:** `alun-alun`, sejak 22:35 diambil alih `session_01HjhGdTpkzErcG5YYHCnT59` atas permintaan pemilik (token sesi 01LW habis); sesi lain jangan mengerjakan ini. Pemilik yang menggabungkan.
- [x] Tahap A: alun-alun tepat di depan candi; rumah awal dijauhkan ke belakang candi (utara dan selatan)
- [x] Alun-alun tampak sebagai lapangan sungguhan: lantai, tepian, jalan masuk, gapura, umbul-umbul, berbeda tiap zaman

## Di `main` (PR #35, build-143): lapangan candi dan alun-alun (permintaan pemilik 2026-12-26 22:10)
**Cabang:** `jalan-pintu` (PR #35), sesi `session_01LWUWLYgSe3X1puSGNN3BBs`; sesi lain jangan mengerjakan ini.
- [x] Tanah lapang tanpa pohon di sekitar candi, cukup untuk istana di sampingnya
- [x] Alun-alun di sebelah candi; warga baru dilatih dan anak yang baru dewasa berkumpul di sana
- [x] Hiasan alun-alun menurut zaman, obor kecil yang dinyalakan pegawai istana

## Di `main` (PR #35, build-143): jembatan lengkung tersambung, jalan sampai pintu, tukang menata ulang jalan (permintaan pemilik 2026-12-26 21:38)
**Cabang:** `jalan-pintu`, sesi `session_01LWUWLYgSe3X1puSGNN3BBs`; sesi lain jangan mengerjakan ini. Pemilik yang menggabungkan.
- [x] Jembatan yang melengkung/berbelok tersambung tanpa bagian terpotong, bentuknya lebih luwes
- [x] Tukang terus bekerja: menghapus jalan lama atau dobel, membuat jalur lebih pendek dan ruas baru; tidak ada dua jalan berdampingan
- [x] Jalan sampai tepat di depan pintu (tengah pagar) tiap bangunan

## Di `main` (PR #34): jam bermain di kanan, istana dan pegawai kerajaan (permintaan pemilik 2026-12-26 11:46)
**Cabang:** `istana` (PR #34), sejak 2026-12-26 17:03 dilanjutkan `session_01HjhGdTpkzErcG5YYHCnT59` atas permintaan pemilik (token sesi 01LW habis); sesi lain jangan mengerjakan ini. Pemilik yang menggabungkan.
- [x] 1. Tulisan "Lama bermain" dihapus, sisa waktunya saja, di sisi kanan
- [x] 2. Gedung istana (dibangun warga, khas tiap kerajaan, berubah tiap zaman, memberi buff, juga untuk lawan)
- [x] 3. Pegawai istana (jumlah naik tiap zaman): menarik pajak, menyalakan obor, patroli siang dan malam di sekitar bangunan dekat candi, ikut bertahan. Warga langsung pulang saat malam
- [x] 4. Jalan tidak lagi muncul sendiri: dibuat pegawai istana
- [x] 5. Jembatan dibuat pegawai istana bila jalan terputus sungai

Tambahan pemilik 2026-12-26 12:37, dikerjakan bersama tahap 4: pengganti pegawai gugur tiap 60 detik; pajak sedikit lebih kecil; pegawai sedikit lebih lemah dari prajurit; pegawai memperbaiki bangunan sendiri.

Tambahan pemilik 2026-12-26 15:58:
- [x] Pegawai berpatroli membawa buku catatan; pedang tersarung di pinggang
- [x] Pajak hanya siang hari, dengan menemui perempuan penghuni rumah; bergiliran 2-3 rumah per hari
- [x] Malam berpatroli membawa obor; bila musuh mendekat mencabut pedang
- [x] Pegawai gratis, datang satu orang tiap 1 menit (tidak sekaligus), tidak memakan tempat tinggal, menyetor pajak ke istana (16:15)
- [x] (16:57) Jembatan didesain ulang agar realistis; orang memilih jalan dan jembatan daripada berenang
- [x] (16:57) Pegawai tukang berseragam dan beralat sendiri: membuat jalan dan sumur, 1/2/3 orang, bersembunyi di istana bila ada serangan, diganti 30 detik
- [x] (16:57) Pegawai biasa membuka buku catatan hanya saat menagih pajak

## Di `main` (PR #33): kunci rilis dan pembaruan lewat browser (2026-12-26)
**Cabang:** `jeda-sedang`, sesi `session_01LWUWLYgSe3X1puSGNN3BBs`. Pemilik yang menggabungkan ke `main`.
- [x] Kunci rilis rahasia (dikirim ke pemilik, tidak masuk repositori); workflow memakainya dari GitHub Secrets
- [x] Tombol pembaruan membuka APK di browser; pemasang dalam game dan izinnya dihapus
- [x] Rahasia `KUNCI_RILIS` dan `SANDI_KUNCI` terpasang; build manual 51896697482 bertanda tangan kunci rilis. Setelah digabung, game lama harus dihapus sekali

## Di `main` (PR #33): jeda pikir Sedang 1,5 detik (2026-12-26)
**Cabang:** `jeda-sedang`, sesi `session_01LWUWLYgSe3X1puSGNN3BBs`.
- [x] Ubah nilai dan tabel di website

## Di `main`: tombol unduh website langsung mengunduh APK (2026-12-26)
**Cabang:** `situs-rilis`, sesi `session_01LWUWLYgSe3X1puSGNN3BBs`; langsung ke `main`.
- [x] Tombol Beta dan Stabil menuju berkas APK

## Di `main`: tulisan saat anak dewasa (permintaan pemilik 2026-12-25 22:40)
- [x] Tulisan di layar saat ada anak menjadi dewasa, seperti peringatan diserang

Pemilik 2026-12-25: lag zoom out dilewati dulu (sudah cukup nyaman); jembatan dan kapal nanti.

## Di `main`: tombol Beta dan Stabil di website, urutan rilis (permintaan pemilik 2026-12-25 22:03)
**Cabang:** `situs-rilis`, sesi `session_01LWUWLYgSe3X1puSGNN3BBs`; langsung ke `main`.
- [x] Cocokkan isi website dengan repositori
- [x] Tombol Beta ke `releases/tag/uji`, tombol Stabil ke `releases/tag/stabil`
- [x] `build-N` baru menjadi pre-release (workflow). Rilis lama tidak diubah: sesi ini tidak diizinkan mengubah rilis
- [ ] `build-99` diganti nama `build-099` (perlu pemilik; sesi ini tidak diizinkan mengubah rilis)
- [x] Cara menerbitkan rilis stabil dicatat

## Di `main`: sinkronisasi website resmi dan halaman unduh Beta (permintaan pemilik 2026-12-25)
**Cabang:** `main` (hanya `situs/` dan berkas `.md`; tidak menyentuh kode game `inti/`, `app/`, atau workflow APK).
- [x] Sinkronkan konten `situs/index.html` dengan kode terbaru (`Komputer.kt`, `Permainan.kt`, `LamaMain.kt`, `catatan_rilis.txt`)
- [x] Arahkan semua tombol unduh di website ke halaman GitHub Releases (`https://github.com/bhinneka45/Era-of-Nusantara/releases`) dengan keterangan **Beta**, tanpa menautkan langsung ke berkas `.apk` tertentu
- [x] Perbaiki pengurutan arsip build di `situs/script.js` agar selalu menampilkan `build-N` tertinggi
- [x] Siapkan slot komentar HTML (`SLOT TOMBOL STABIL`) dan gaya `.btn-stable` di `situs/` serta panduan bagi AI berikutnya di `AGENTS.md` dan `PROGRES.md`

Tombol Stabil sudah terpasang; cara menerbitkan rilis stabil ada di `AGENTS.md` bagian "Rilis Beta dan Stabil".

## Di `main`: jam dalam game dan pengatur kecepatan (permintaan pemilik 2026-12-25)
Dikerjakan di `main` (Antigravity).
- [x] Fungsi `jamHari` di `inti/LamaMain.kt` (siang 06:00–18:00, malam 18:00–06:00) beserta uji di `AntarmukaTest.kt`
- [x] Jam `JJ:MM` tampil di tengah bar atas, berdampingan dengan `siang`/`malam` dan lama permainan
- [x] Tombol kecepatan `||` (pause), `▶` (1x), `2×`, `3×` di bawah bar atas; `perbarui` dijalankan per langkah normal (`repeat(kecepatan)`) agar tetap stabil

## Di `main`: waktu anak tumbuh 10 menit dan menunggu di depan candi (permintaan pemilik 2026-12-25)
Langsung ke `main` atas permintaan pemilik (Antigravity).
- [x] `DETIK_TUMBUH` diubah dari 4 menit (`240f`) menjadi 10 menit (`600f`)
- [x] Anak yang tumbuh menjadi warga langsung berdiri di depan candi (`petakKeluar(s.candi)`)
- [x] Warga pemain hasil tumbuh dewasa ditandai `baru = true`, sehingga tidak pulang tidur/meronda saat malam sampai diberi pekerjaan
- [x] Uji di `PagarTest.kt` ditambahkan

## Di `main` (PR #32): jalan bersih, cuci, gembala, dan hasil ternak (permintaan pemilik 2026-12-25 18:29)
**Cabang:** `jalan-bersih-gembala`, sesi `session_01HjhGdTpkzErcG5YYHCnT59`; digabung ke `main` oleh Antigravity (PR #32).
- [x] Tunggul dan tanaman di jalan hilang sendiri
- [x] Perempuan mencuci di tanah atau rumput, bukan di jalan
- [x] Gembala mendatangi ternak dan menggiringnya sampai masuk kandang
- [x] Total hasil kandang lebih banyak: ayam +20%, domba +35%, kerbau +50% (pilihan pemilik)
- [x] Warga yang baru dilatih saat malam tetap di sekitar candi

Pemilik melaporkan 2026-12-25: bersihkan tunggul sudah dicoba di HP dan oke.

## Di `main`: jeda warga menganggur dan bersihkan tunggul (permintaan pemilik 2026-12-25 18:03)
**Cabang:** `bersihkan-tunggul`, sesi `session_01HjhGdTpkzErcG5YYHCnT59`; langsung ke `main`.
- [x] Warga menganggur baru membantu sendiri setelah sekitar 1 menit
- [x] Pemain bisa menyuruh warga membersihkan tunggul pohon dan bekas semak buah; yang dibersihkan tidak tumbuh lagi

## Di `main`: tampilan jalan dan jalan cepat (permintaan pemilik 2026-12-25)
**Cabang:** `obor-sumur` (PR #29). **Diambil alih** `session_01LWUWLYgSe3X1puSGNN3BBs` atas permintaan pemilik (2026-12-25 12:45); sesi lain jangan mengerjakan bagian ini.
- [x] Jalan bertekstur, realistis sesuai zaman, menyatu dengan lingkungan
- [x] Warga memilih lewat jalan bila lebih dekat (lebih cepat), dan berjalan jauh lebih cepat di jalan

## Di `main`: kesulitan Sandbox dan Sangat Sulit (permintaan pemilik 2026-12-25 15:57)
**Cabang:** `kesulitan-baru`, sesi `session_01LWUWLYgSe3X1puSGNN3BBs`; langsung ke `main`.
- [x] Sandbox: tanpa musuh, bermain bebas
- [x] Sangat Sulit: musuh jauh lebih agresif dan cepat berkembang

## Di `main`: kesulitan murni lewat kecerdasan AI (permintaan pemilik 2026-12-25 16:11)
**Cabang:** `ai-cerdas`, sesi `session_01LWUWLYgSe3X1puSGNN3BBs`; langsung ke `main`.
- [x] Semua tingkat: modal dan kecepatan sama dengan pemain
- [x] AI makin pintar sesuai tingkat
- [x] Sandbox: kerajaan lawan tidak ada sama sekali, termasuk bangunan

## Di `main`: candi sebagai tujuan lawan, strategi bertahap (permintaan pemilik 2026-12-25 16:19)
**Cabang:** `incar-candi`, sesi `session_01LWUWLYgSe3X1puSGNN3BBs`; langsung ke `main`.
- [x] Semua tingkat (kecuali Sandbox) bertujuan merobohkan candi; strategi bertahap sesuai tingkat

## Di `main`: revisi sasaran lawan dan perbaikan bangunan (permintaan pemilik 2026-12-25 16:26)
**Cabang:** `perbaikan-bangunan`, sesi `session_01LWUWLYgSe3X1puSGNN3BBs`; langsung ke `main`.
- [x] Selain Sangat Sulit: bangunan terdekat dulu, akhirnya candi. Sangat Sulit: langsung candi
- [x] Warga bisa memperbaiki bangunan rusak yang belum runtuh

## Di `main`: ringkas bagian pembaruan (permintaan pemilik 2026-12-25 16:37)
**Cabang:** `pembaruan-ringkas`, sesi `session_01LWUWLYgSe3X1puSGNN3BBs`; langsung ke `main`.
- [x] Bagian pembaruan: tombol saja; bila ada pembaruan tampilkan perubahan build terbaru dan tombol unduh

## Di `main`: kecepatan jalan (permintaan pemilik 2026-12-25 16:46)
**Cabang:** `kecepatan-jalan`, sesi `session_01LWUWLYgSe3X1puSGNN3BBs`; langsung ke `main`.
- [x] Di jalan: kecepatan normal (tidak seperti berlari); di tanah/rumput: pelan

## Di `main`: air, sumur, dan berenang (permintaan pemilik 2026-12-25 16:57)
**Cabang:** `air-dan-renang`; langsung ke `main`. **Diambil alih** `session_01HjhGdTpkzErcG5YYHCnT59` atas permintaan pemilik (2026-12-25 17:33, sesi sebelumnya kehabisan token); sesi lain jangan mengerjakan bagian ini.
- [x] Perempuan mengambil air di sumber terdekat (sumur atau sungai), di sungai hanya dari tepi tanpa menyeberang
- [x] Sumur tradisional beratap sederhana, tanpa batu di pinggir
- [x] Semua orang (perempuan, anak, warga, prajurit) berenang di sungai, bukan berjalan

## Status sekarang
- **Di `main`:** tahap 1 sampai 9, audio per kerajaan, suara kerbau, dan logo baru.
- **Tahap 10 dan 11** (kandang ayam dan domba, pintu kandang oleh warga, keterangan, menu bangun berikon): di `main` (PR #22, rilis `uji` build 85), menunggu dicoba.
- **Sudah dicoba pemilik (laporan 2026-12-24, build 80):** tampilan, grafis, ladang, pembangunan 3 tahap, minimap, semua suara dan slider volume, simpan dan lanjutkan, menu jeda, naik zaman, tingkat kesulitan, tumbuh ulang, dan tombol pembaruan: **oke**.
- **Ditunda:** masih lag saat zoom out, terutama saat digeser (sudah dicoba setelah PR #23).
- Tiap build di `main` diarsipkan sebagai rilis `build-N`. APK terbaru: https://github.com/bhinneka45/Era-of-Nusantara/releases/tag/uji
- Suara untuk tahap 10: `ternak_ayam_0.ogg` dan `ternak_domba_0.ogg` sudah tersedia (dimuat otomatis bila `Bunyi` bernama `TERNAK_AYAM` dan `TERNAK_DOMBA`).

## Di `main`: obor dan sumur (permintaan pemilik 2026-12-25)
**Cabang:** `obor-sumur`, sesi `session_01HjhGdTpkzErcG5YYHCnT59`.
- [x] Obor hanya di persimpangan jalan dan di depan bangunan, tidak di tengah jalan
- [x] Beberapa sumur; perempuan mencuci dan mengambil air di sumur atau sungai (bukan laut)

Pemilik melaporkan 2026-12-25: seluruh aspek sampai build ini sudah dicoba di HP dan oke.

## Di `main`: perbaikan senja (permintaan pemilik 2026-12-25)
**Cabang:** `perbaikan-senja`, sesi `session_01LWUWLYgSe3X1puSGNN3BBs`.
- [x] Warga tidak mematung saat malam tiba
- [x] Lawan tidak diberi kerja malam hari; kandang lawan dijaga; pintu kebun tertutup malam

## Selesai (PR #27): tahap 14-16 (kehidupan kota)
Ditulis sebelum eksekusi, 2026-12-24. **Cabang:** `tahap-14-kehidupan-kota`, sesi `session_01LWUWLYgSe3X1puSGNN3BBs`.
- [x] 14: kokok ayam pagi; warga ronda berobor lalu tidur
- [x] 15: perempuan dan anak-anak; anak tumbuh jadi warga tiap 4 menit
- [x] 16: jalan otomatis dari candi dan obor batu

Lulus 93 uji lokal (termasuk warga, peternak, dan penambang melanjutkan pekerjaan sesudah pagi); sudah di `main` (PR #27); belum dicoba di HP.

**Titipan untuk tahap 14 (permintaan pemilik, 2026-12-24 20:01, dicatat sesi `session_01HjhGdTpkzErcG5YYHCnT59`):** malam hari semua warga pulang ke rumah dan tidak ada yang beraktivitas di luar, kecuali prajurit. Sesi itu tidak mengerjakannya supaya tidak bentrok; hanya memperbaiki gambar pintu kandang di cabang `pintu-malam`.

## Selesai (PR #25): tahap 13 (siang dan malam)
Ditulis sebelum eksekusi, 2026-12-24. **Cabang:** `tahap-13-siang-malam`, sesi `session_01LWUWLYgSe3X1puSGNN3BBs`.
- [x] Siklus siang dan malam
- [x] Siang hewan keluar (satu tetap di dalam); malam warga bertongkat menggiring masuk
- [x] Warga tidak tertahan mengambil hasil saat hewan di luar
- [x] Muatan telur dan daging

Siang 150 detik, malam 90 detik. Tanpa teks "Ayo masuk" (permintaan pemilik). Lulus 85 uji lokal; digabung pemilik ke `main` (build 93); belum dicoba di HP.

## Selesai: penataan README dan website resmi
Ditulis 2026-12-24. **Cabang:** `main` (tidak menyentuh kode game `inti/`, `app/`, atau workflow APK).
- [x] Tata ulang `README.md` agar lengkap, rapi, dan mudah dibaca pemain maupun pengembang
- [x] Buat website statis di `situs/` dengan tombol unduh APK langsung dari GitHub Releases (`uji`), catatan rilis otomatis, dan penjelasan lengkap gim
- [x] Tambahkan workflow `.github/workflows/pages.yml` untuk menerbitkan `situs/` ke GitHub Pages

## Selesai (PR #24): tahap 12 (penataan antarmuka)
Cabang `tahap-12-antarmuka`, sesi `session_01HjhGdTpkzErcG5YYHCnT59`.
- [x] Satu panel Pengaturan untuk layar awal dan dalam permainan (audio dan cheat di keduanya, pembaruan hanya di layar awal); gaya dialog diseragamkan
- [x] Bar sumber daya ringkas berikon, menu bangun kecil satu baris, tombol dan minimap lebih ringkas
- [x] Penanda lama permainan
- [x] Penanda kekuatan kedua kerajaan (hitungan di `inti/` dengan uji)

## PR #23: lag saat zoom out, belum beres (ditunda)
Cabang `lag-zoom`, sesi `session_01HjhGdTpkzErcG5YYHCnT59`. Hanya bagian menggambar.
- [x] Sprite digambar sebatas bagian yang berisi (tepi tembus pandang dilewati)
- [x] Tanah memakai potongan lama saat tingkat zoom berganti, tanpa hiasan untuk gambar sementara

## Selesai (PR #22): tahap 11 (keterangan bangunan dan pintu kandang)
Ditulis sebelum eksekusi, 2026-12-24. **Cabang:** `tahap-11-pintu` (lanjutan `tahap-10-kandang`, PR #21 belum digabung), sesi `session_01LWUWLYgSe3X1puSGNN3BBs`.
- [x] Kartu keterangan bangunan: biaya, lama bangun, hasil
- [x] Menu bangun bergambar ikon dan nama; ketuk ikon memunculkan manfaat dan biaya
- [x] Pintu kandang hanya dibuka dan ditutup warga (tidak sendiri): warga yang keluar acak meninggalkannya terbuka atau menutupnya; bisa juga disuruh
- [x] Hewan keluar saat pintu terbuka, berkeliaran, lalu pulang

Menutup saat hewan di luar: warga memanggil dan menunggu di pintu. Uji lokal inti lulus.

## Selesai (PR #22): tahap 10 (kandang ayam dan kandang domba)
Ditulis sebelum eksekusi, 2026-12-24. **Cabang:** `tahap-10-kandang`, sesi `session_01LWUWLYgSe3X1puSGNN3BBs`. Menyentuh suara hanya untuk bunyi kandang (atas permintaan pemilik).
- [x] Tombol Peternakan membuka pilihan: Kandang Kerbau, Kandang Ayam, Kandang Domba
- [x] Kandang ayam dan domba: bangunan terpisah, berpagar dan berpintu
- [x] Ayam dan domba bergerak dan beranimasi
- [x] Suara terpisah: kerbau (lenguhan), ayam, domba

Angka (pilihan AI, boleh diubah): ayam 50 kayu, 20 dtk, isi 250, panen 1.2; domba 80 kayu + 10 batu, 25 dtk, isi 400, panen 1.5. Uji lokal inti 76 lulus. Suara ayam dan domba memakai `ternak_ayam_0` dan `ternak_domba_0` dari PR #19.

## Selesai (PR #18): tahap 9 (ladang lebih hidup dan tahap pembangunan)
Ditulis sebelum eksekusi, 2026-12-24. **Cabang:** `tahap-9-ladang`, sesi `session_01LWUWLYgSe3X1puSGNN3BBs`. Tidak menyentuh suara.
- [x] Sawah lebih realistis (petak tak seragam, pematang, air berlumpur, rumpun padi beberapa umur)
- [x] Kebun didesain ulang; berpagar dengan pintu terbuka, warga keluar masuk lewat pintu (aturan jalur di `inti/`)
- [x] Peternakan didesain ulang; berpintu, hanya kerbau (ayam dihapus), kerbau bergerak dan beranimasi
- [x] Pembangunan tampil dalam 3 tahap

Uji lokal inti 75 lulus. Build dicek lewat CI pada PR; Digabung atas persetujuan pemilik; sudah dicoba (2026-12-24).

## Selesai (PR #11): tahap 7 (minimap, air, tingkat kesulitan, peta Nusantara)
Ditulis sebelum eksekusi, 2026-12-23. **Cabang:** `tahap-7-minimap-air`, sesi `session_01LWUWLYgSe3X1puSGNN3BBs`. Tidak menyentuh suara (dipegang sesi `01HjhGdT`, cabang `suara-asli`). Digabung atas persetujuan pemilik; sudah dicoba (2026-12-24).

- [x] Tingkat kesulitan lawan: Mudah, Sedang, Sulit; dipilih saat permainan baru, ikut tersimpan
- [x] Minimap di layar wilayah: medan, bangunan, unit, kotak pandangan; ketuk untuk pindah
- [x] Animasi air (laut dan sungai)
- [x] Grafis layar peta Nusantara
- [x] Build PR berhasil; catatan diperbarui
- [x] Dicoba di HP oleh pemilik

## Selesai (PR #13, #14, #17): tahap 8 (grafis lebih tajam dan detail)
Ditulis sebelum eksekusi, 2026-12-23, sesi `session_01LWUWLYgSe3X1puSGNN3BBs`. Permintaan: cari aset bebas lisensi dulu dan pakai yang cocok; sisanya digambar ulang; bertahap. Tidak menyentuh suara. PR #11 (tahap 7) sudah di `main`.

- [x] Cari aset bebas lisensi (CC0 atau setara), catat sumber dan lisensinya, laporkan ke pemilik
  - Cocok: tekstur dasar rumput `Grass 5.png` (LuminousDragonGames, CC0, github.com/zuujis-cc0/opengameart-texture-14, folder `10-seamless-grass-textures-that-are-2048-x-2048`); batu `decoration/nature/rock_single_*` dari KayKit Medieval Hexagon Pack (CC0, github.com/KayKit-Game-Assets/KayKit-Medieval-Hexagon-Pack-1.0).
  - Tidak cocok: bangunan KayKit (Eropa), pohonnya (cemara), gunungnya (bentuk heksagon), tekstur foto rumput. Pohon tropis, bangunan, dan unit digambar sendiri.
  - Contoh tanah (dasar + rumpun rumput, bunga, kerikil) sudah ditunjukkan ke pemilik; disetujui pemilik.
- [x] 8a (selesai, cabang `tahap-8a-tajam`, di `main`): pertajam (resolusi 2x, sprite dimuat saat dipakai, batas zoom) dan tanah berumput (dasar `Grass 5`, rumpun, bunga, kerikil)
- [x] 8b (selesai, cabang `tahap-8b-alam`, lanjutan `tahap-8a-tajam`, di `main`): variasi pohon tropis, kelapa, semak, batu, dan gunung
- [x] 8c (selesai, di `main`): detail bangunan (atap sirap, dinding papan dan anyaman, candi bata, relief, arca) dan unit (wajah, warga sipil dibedakan dari prajurit, jasad prajurit tersendiri); disetujui pemilik, sudah dicoba (2026-12-24)
  - Contoh rumah Sriwijaya dan prajurit sudah ditunjukkan. Gaya: atap sirap berbaris, dinding papan berukir, jendela berkisi, umpak batu; prajurit berwajah, kain songket, gelang, rumbai tombak.
  - Permintaan pemilik: warga sipil harus jelas beda dari prajurit, dan pakaiannya sesuai sejarah. Contoh pertama (kemeja, sarung bergaris, caping) dinilai terlalu modern. Contoh kedua: bertelanjang dada, kain polos dililit dan disimpul, sanggul, ikat kepala warna kerajaan, tanpa emas.
  - Sumber: Zhu Fan Zhi (1225) menyebut raja Sanfoqi berbalut kain polos; Daoyi Zhilue (1349) menyebut laki-laki dan perempuan bersanggul, berbaju pendek biru, dan melilitkan kain.

## Selesai (PR #10): tahap 6
- [x] `inti/`: berkas simpanan (dengan uji), sisa waktu tunas ikut tersimpan
- [x] `app/`: simpan otomatis, lanjutkan setelah aplikasi ditutup, menu jeda, menu utama
- [x] Build PR berhasil; catatan diperbarui
- [x] Dicoba di HP oleh pemilik

## Laporan rencana: Tahap 2b (sumber daya)
Ditulis sebelum eksekusi, 2026-12-22. **Cabang:** `tahap-2b-sumber-daya` (draft PR ke `main`).

### Cara melanjutkan (untuk agent lain)
1. `git fetch && git checkout tahap-2b-sumber-daya`, baca bagian ini.
2. Kerjakan butir pertama yang belum dicentang. Setiap butir selesai: centang, commit, push.
3. Jangan gabungkan ke `main` sebelum pemilik setuju (push ke `main` menimpa rilis `uji`).

### Hasil penelitian
- Tahap 1, 2a, dan revisi grafis sudah ada di `main`; build terakhir (`9b8d8cf`) berhasil. Revisi grafis belum dicoba pemilik.
- Tahap berikutnya menurut rencana: 2b. Permintaan "lanjutkan" ditafsirkan sebagai konfirmasi untuk 2b saja.
- Workflow hanya berjalan di `main`, jadi kode PR tidak bisa dibuktikan terkompilasi.
- Gradle tidak bisa mengunduh plugin di lingkungan AI (Maven ditolak), jadi uji `inti/` perlu cara lokal sendiri.
- Simpan keadaan hanya memuat kamera dan posisi warga; harus diperluas untuk sumber daya.

### Rancangan
- **Kayu:** petak hutan yang berpohon. Habis: petak menjadi dataran.
- **Makanan, emas, batu:** semak buah, tambang emas, tambang batu. Ada di dekat kedua ibu kota dan tersebar di peta. Menghalangi jalan sampai habis.
- **Alur:** pilih warga, ketuk sumber daya; warga berjalan ke sebelahnya, mengumpulkan sampai muatan 10, mengantar ke candi ibu kota, lalu kembali. Sumber habis: cari sejenis di dekatnya. Ketuk tanah: berhenti dan berjalan (muatan tetap dibawa; dibuang bila ganti jenis).
- **Tampilan:** jumlah kayu, makanan, emas, batu di bagian atas; sprite baru dari `tools/buat_gambar.py`.
- **Di luar tahap ini:** bangunan baru, melatih unit, AI Melayu, air bergerak, suara.
- Angka (muatan, laju, isi sumber) adalah nilai awal; pemilik boleh minta diubah.

### Daftar kerja
- [x] Skrip uji lokal `tools/uji_lokal.sh`
- [x] Workflow juga berjalan untuk PR (uji dan rakit saja, tanpa menerbitkan rilis)
- [x] `inti/`: sumber daya, tugas mengumpulkan, antar ke candi, simpan/pulihkan, beserta uji
- [x] Sprite semak buah, emas, batu
- [x] `app/`: gambar sumber daya, ketuk untuk mengumpulkan, tampilan jumlah
- [x] Build PR berhasil; catatan diperbarui
- [x] Dicoba di HP oleh pemilik

## Laporan rencana: tombol perbarui di dalam game
Permintaan pemilik 2026-12-22; dikerjakan di cabang dan PR yang sama dengan tahap 2b.

- Repo publik, jadi aplikasi mengunduh langsung dari rilis `uji` **tanpa token** (jangan pernah menanam token di APK).
- Workflow menambahkan `versi.txt` (nomor build = `versionCode`) ke rilis.
- Layar Nusantara: tombol **Pengaturan** → periksa, unduh, lalu pasang lewat `PackageInstaller` (Android tetap meminta persetujuan pengguna).
- Baru berfungsi penuh setelah PR digabung ke `main`, karena rilis `uji` hanya dibuat dari sana.

- [x] `inti/`: baca dan bandingkan versi, beserta uji
- [x] `app/`: Pengaturan, unduh, pasang, izin
- [x] Workflow menerbitkan `versi.txt`; build PR berhasil
- [x] Dicoba di HP oleh pemilik

## Laporan rencana: tahap 2c (perbaikan dari pemilik)
Ditulis sebelum eksekusi, 2026-12-22. **Cabang:** `tahap-2c-peta-animasi` (draft PR ke `main`). Cara melanjutkan sama seperti tahap 2b: kerjakan butir pertama yang belum dicentang, commit, push. Jangan gabungkan tanpa persetujuan pemilik.

### Keadaan
PR #1 sudah digabung; rilis `uji` build 19 berisi `versi.txt`, jadi tombol perbarui bisa dipakai.

### Rancangan
- **Peta:** 120 x 120 menjadi 180 x 180 petak; ibu kota Melayu dipindah ke Dharmasraya (hulu Batanghari). Jarak antar-ibu kota dari sekitar 18 menjadi sekitar 54 petak. Sungai, Toba, dan Bukit Barisan ikut diskalakan.
- **Gunung:** tiap petak gunung berisi batu, sebagian emas (tampak berurat kuning). Ditambang dari tepinya; petak yang habis menjadi dataran dan bisa dilalui.
- **Animasi:** menebang (kapak), menambang (beliung), memetik; berjalan memikul muatan sesuai jenisnya; menaruh di depan candi dengan tulisan "+10".
- **Skala:** pohon dan kelapa dipertinggi, rumah dan candi diperkecil, sehingga pohon lebih tinggi daripada rumah.
- **Keterlihatan:** warga yang tertutup pohon atau gunung tetap tampak sebagai bayangan tembus.

### Daftar kerja
- [x] `inti/`: peta baru, gunung sebagai sumber, gabung daratan saat gunung terbuka, jeda menaruh, beserta uji
- [x] Sprite: animasi, gunung emas, skala baru
- [x] `app/`: pakai animasi, "+10", bayangan warga, ketuk gunung
- [x] Pratinjau sprite diperiksa; build PR berhasil
- [x] Dicoba di HP oleh pemilik

## Selesai (PR #3): frame rate dan tahap 3
Mulai 2026-12-22 oleh Claude Sonnet 5.6. **Cabang:** `tahap-3-bangunan` (sudah digabung).

### Frame rate
Dugaan penyebab (belum bisa diukur di HP): ratusan gambar tanah digambar ulang tiap bingkai, alokasi teks/daftar tiap bingkai, alokasi besar saat mencari jalur, waktu gerak tidak mengikuti vsync, animasi hanya 4 bingkai.
- [x] Tanah digambar ke potongan tersimpan, digambar ulang hanya bila berubah
- [x] Alokasi per bingkai dan per pencarian jalur dikurangi
- [x] Gerak memakai waktu `Choreographer`; minta refresh rate tertinggi
- [x] Animasi jalan dan kerja menjadi 8 bingkai

### Tahap 3 (angka adalah nilai awal)
| Bangunan | Biaya | Fungsi |
|---|---|---|
| Candi (sudah ada) | - | melatih warga (50 makanan); menampung 10 penduduk |
| Rumah | 30 kayu | +5 penduduk (maksimum 50) |
| Lumbung | 60 kayu | tempat antar hasil tambahan |
| Barak | 100 kayu, 50 batu | melatih prajurit (60 makanan, 20 emas) |

Stok awal 100 kayu dan 100 makanan. Prajurit bisa dipilih dan digerakkan; bertarung baru di tahap 4. Melayu tetap diam (tahap 5).
- [x] `inti/`: bangunan, penempatan, pembangunan, antrean latih, batas penduduk, simpan/pulihkan, uji
- [x] Sprite: lumbung, barak, fondasi, prajurit, animasi membangun
- [x] `app/`: menu bangun dan latih, pratinjau letak, bilah kemajuan, penduduk
- [x] Build PR berhasil; catatan diperbarui
- [x] Sungai: tidak menimpa bangunan ibu kota, tersambung sampai laut (ada uji)
- [x] Dicoba di HP oleh pemilik

## Selesai (PR #4): tahap 4 (pertempuran)
Ditulis sebelum eksekusi, 2026-12-22, Claude Sonnet 5.6. **Cabang:** `tahap-4-pertempuran` (sudah digabung).

- Melayu mendapat warga, prajurit, candi, dan rumah yang bisa diserang. Mereka hanya membalas bila diserang atau didekati prajurit; membangun dan menyerang sendiri baru di tahap 5.
- Ketuk lawan atau bangunannya untuk menyerang. Prajurit diam otomatis melawan musuh yang dekat.
- Darah (bilah nyawa), mati, bangunan roboh menjadi puing dan jalannya terbuka.
- Menang dan kalah belum (tahap 5).
- [x] `inti/`: pihak, nyawa, serang, balas, mati, roboh, simpan/pulihkan, uji
- [x] Sprite: serang, prajurit Melayu, jasad, puing
- [x] `app/`: ketuk untuk menyerang, bilah nyawa, tampilan lawan
- [x] Build PR berhasil; catatan diperbarui
- [x] Dicoba di HP oleh pemilik

## Selesai (PR #9): tahap 5 (lawan komputer) dan tumbuh kembali
Ditulis sebelum eksekusi, 2026-12-22, Claude Sonnet 5.6. **Cabang:** `tahap-5-lawan` (draft PR ke `main`). Agent lain: lanjutkan di cabang itu. Jangan gabungkan tanpa persetujuan pemilik.

- Lawan komputer mulai setara dengan pemain: mengumpulkan sumber daya, membangun, melatih, lalu menyerang bergelombang (serangan pertama tidak sebelum 7 menit).
- Menang bila candi lawan roboh, kalah bila candi sendiri roboh.
- Pemain memilih Sriwijaya atau Melayu; lawannya yang satu lagi.
- Pohon dan semak tumbuh lagi: **diambil alih tahap 4b** (akan masuk `main`), jangan dikerjakan ulang. Gabungkan `main` ke cabang tahap 5 sebelum menyentuh `inti/`.
- [x] `inti/`: dua pihak setara, komputer, menang/kalah, pengejaran tidak tersentak, simpan/pulihkan, 62 uji lulus
- [x] Sprite: animasi kerja Melayu, lumbung dan barak Melayu, tempur 12 bingkai, jatuh
- [x] `app/`: pilih kerajaan, layar menang/kalah, gambar kedua pihak, peringatan diserang, kilatan kena pukul; komputer berhenti saat aplikasi tidak tampak
- [x] Build PR berhasil; catatan diperbarui
- [x] Dicoba di HP oleh pemilik

## Selesai (PR #5): tumbuh ulang dan pangan (tahap 4b)
Ditulis sebelum eksekusi, 2026-12-22, Claude Sonnet 5.6. **Cabang:** `tahap-4b-pangan` (sudah digabung).

- Semak buah dan pohon yang habis menjadi tunas, lalu tumbuh lagi di tempat yang sama (ditunda bila ada unit atau bangunan).
- Gunung (emas dan batu) tidak pernah habis; tambang di luar gunung tetap bisa habis.
- Kebun, sawah, peternakan: digarap warga (ketuk dengan warga terpilih), makanannya tidak habis, diantar ke candi atau lumbung.
- [x] `inti/`: tumbuh ulang, gunung tak habis, ladang, simpan/pulihkan, uji
- [x] Sprite: tunas, semak gundul, kebun, sawah, peternakan
- [x] `app/`: tombol bangunan dua baris, garap ladang, gambar tunas
- [x] Build berhasil, digabung ke `main`, catatan dirapikan
- [x] Dicoba di HP oleh pemilik

Angka awal: semak tumbuh lagi 90 detik, pohon 150 detik. Kebun 40 kayu (laju 1x), sawah 70 kayu (1,4x), peternakan 100 kayu dan 20 batu (1,8x). Karena gunung tidak habis, gunung juga tidak bisa lagi dibuka menjadi jalan.

## Selesai (PR #6): revisi 4b (tahap 4c)
Ditulis sebelum eksekusi, 2026-12-23, Claude Sonnet 5.6. **Cabang:** `tahap-4c-revisi` (sudah digabung).

- Tunas semak dan pohon: 420 detik.
- Petak gunung (emas, batu): 2500, lalu habis dan terbuka jadi dataran.
- Ladang punya persediaan (kebun 200, sawah 350, peternakan 500). Kosong: warga penggarap otomatis mengisi ulang (setengah biaya kayu dipotong sendiri; menunggu bila kayu kurang), lalu panen lagi.
- [x] `inti/` dan uji
- [x] Sprite ladang kosong
- [x] `app/`
- [x] Build PR berhasil (PR #6); catatan diperbarui
- [x] Isi ulang otomatis; digabung ke `main`
- [x] Dicoba di HP oleh pemilik

## Selesai (PR #7): kerja di dalam ladang (tahap 4d)
Ditulis sebelum eksekusi, 2026-12-23, Claude Sonnet 5.6. **Cabang:** `tahap-4d-ladang` (sudah digabung).

- Ladang tidak lagi menghalangi jalan (tetap tidak bisa ditimpa bangunan); penggarap berdiri di petak dalam ladang.
- Isi ulang gratis, lamanya tetap (kebun 20, sawah 25, peternakan 30 detik) selama ada yang mengurus; warga tampak mencangkul atau memberi pakan.
- [x] `inti/` dan uji
- [x] Teduhan peternakan sebagai gambar terpisah
- [x] `app/`
- [x] Build PR berhasil (PR #7); catatan diperbarui
- [x] Digabung ke `main`
- [x] Dicoba di HP oleh pemilik

## Selesai (PR #8): cheat dan catatan rilis (tahap 4e)
Ditulis sebelum eksekusi, 2026-12-23, Claude Sonnet 5.6. **Cabang:** `tahap-4e-cheat` (sudah digabung).

- Pengaturan, tombol Cheat (sandi 1234, atas permintaan pemilik): saklar sumber tak terbatas dan bangun gratis; tombol +5 warga dan +5 prajurit (melewati batas rumah, maksimum 100 unit).
- `app/src/main/assets/catatan_rilis.txt`: dibawa di APK dan diterbitkan sebagai `catatan.txt` di rilis.
- [x] `inti/` dan uji
- [x] `app/` dan workflow
- [x] Build PR berhasil (PR #8); catatan diperbarui
- [x] Digabung ke `main`; `catatan.txt` terbit di rilis
- [ ] Dicoba di HP oleh pemilik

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
- [x] Dicoba di HP oleh pemilik
- [x] Revisi: gunung, pohon, bangunan diperbesar
- [x] Bangunan dan pakaian berbeda untuk Sriwijaya dan Melayu; 5 warga Melayu (diam, belum bisa diperintah)
- Air bergerak dan grafis layar Nusantara: selesai di tahap 7

### Catatan sejarah untuk desain (rekaan yang terinspirasi, bukan rekonstruksi)
- Sriwijaya: stupa bata ramping dari Stupa Mahligai (Muara Takus); rumah panggung gaya limas (bentuk limas yang dikenal sekarang berasal dari masa lebih kemudian); kain merah berbenang emas, bertelanjang dada.
- Melayu: candi bata berteras dari Muaro Jambi (atap ijuk rekaan); rumah beratap lengkung gaya Kajang Lako (juga lebih kemudian); kain panjang hijau, destar putih.
- Bukti pakaian dan rumah abad ke-7 sampai 13 sangat terbatas.

### Tahap 2b: sumber daya
- [x] Kumpulkan kayu, makanan, emas, batu (antar ke candi, pindah otomatis bila sumber habis)
- [x] Tampilan jumlah sumber daya
- [x] Dicoba di HP oleh pemilik

### Tahap 3: bangunan
- [x] Rumah (batas penduduk), barak, lumbung
- [x] Melatih warga dan prajurit

### Tahap 4: pertempuran
- [x] Menyerang, darah, mati, merobohkan bangunan

### Tahap 5: lawan komputer
- [x] AI membangun dan menyerang
- [x] Menang dan kalah, pilih kerajaan

### Tahap 6: polesan
- [x] 6a: menu dan simpan game
- [x] 6b: suara
- [x] 6c: naik zaman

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
- **2026-12-27** (Claude Sonnet 5.6, sesi 01Hj): susulan 5-7. Api melayang karena digambar juga saat sprite tidak memegang obor (tukang, sedang mengobrol). Sapu alun-alun kini mengikuti arah hadap. Kode tampilan hanya dikompilasi CI; belum dicoba di HP.
- **2026-12-27** (Claude Sonnet 5.6, sesi 01Hj): laporan pemain 1-4. Sebab 1 dan 2: `Alun.pihak` bernomor kerajaan dipakai sebagai nomor pihak (salah bila pemain Melayu); kini `Permainan.alun` dan `Kota` memetakannya. Obor dibawa dan dinyalakan mulai `DETIK_OBOR` (±17.40), bukan `petang` (16.48). Warga dewasa `nyawa = nyawaPenuh`. Penganggur tidak mampir pasar; yang berdiri di sana (sesudah membangun) tetap keluar. 164 uji inti lulus, belum dicoba di HP.
- **2026-12-27** (Claude Sonnet 5.6, sesi 01Hj): lima permintaan pasar, penganggur, jarak bangunan, dan pindah bangunan (rincian di atas), dipasang di atas berkas yang sudah dipecah. 161 uji inti lulus. Obor di depan bangunan diberi dua letak cadangan supaya deretan rapat tetap kebagian. Belum dicoba di HP.
- **2026-12-27** (Claude Sonnet 5.6, sesi 01LW, `webp`): sprite kini WebP lossless (`tools/buat_gambar.py` menulis .webp; `Gambar` memuat .webp). Piksel tampak diverifikasi sama. Belum dicoba di HP.
- **2026-12-27** (Claude Sonnet 5.6, sesi 01LW, `perbaiki-pindah`): `geser` memindahkan `Benda` rumah awal, `pulihkan` memakai letak tersimpan. Belum dicoba di HP.
- **2026-12-27** (Claude Sonnet 5.6, sesi 01LW, `pindah-petak`): `Permainan.pindahkan`, `bisaBangun` baru (jarak tengah 2 antar bangunan kecil, 3 lainnya). 157 uji inti lulus; belum dicoba di HP. Belum digabung.
- **2026-12-27** (Claude Sonnet 5.6, sesi 01LW, `daftar-27`): gabungkan `main` (PR #38-#40); tukang membersihkan sumur kotor (`Sumur.kotor`, 240 detik; tidak disimpan). PR #41 disetujui pemilik digabung. Belum dicoba di HP.
- **2026-12-27** (Claude Sonnet 5.6, sesi 01LW, `daftar-27`): Pasar bisa dimasuki (ditandai lahan, tidak menutup petak), sprite dipecah lantai + 10 bagian, orang berkunjung dan saling menghadap. Prajurit tidak berkunjung sendiri. Belum dicoba di HP.
- **2026-12-27** (Claude Sonnet 5.6, sesi 01LW, `daftar-27`): Pasar digambar ulang (`pasar_{kerajaan}_{zaman}`): tikar dan teratak, lalu lapak panggung, lalu lantai bata dan keramik Cina; ada pedagang dan pembeli. Belum dicoba di HP.
- **2026-12-27** (Claude Sonnet 5.6, sesi 01Hj): PR #38, #39, #40 digabung ke `main` atas permintaan pemilik (687e9fc). PR #41 belum digabung.
- **2026-12-27** (Claude Sonnet 5.6, sesi 01Hj): Tambahan di `tahap-d` (PR #40). Tukang senggang memperbaiki, menyapu alun-alun (`Warga.menyapu`), dan menyalakan obor menjelang malam. `Kegiatan.NGOBROL` untuk perempuan dan anak; warga pemain mengobrol paling lama 6 detik sebelum tidur; pegawai di dekatnya ikut (`yangMengobrol`). 152 uji `inti` lulus. Belum dicoba di HP.
- **2026-12-27** (Claude Sonnet 5.6, sesi 01Hj): Cabang `tahap-d` (di atas `tahap-c`). `AlasanDiam` dan `kabarDiam`: warga pemain yang menganggur 5 detik di siang hari dikabarkan sekali beserta sebabnya. Tulisan anak dewasa sudah ada dari PR #37. Belum dicoba di HP.
- **2026-12-27** (Claude Sonnet 5.6, sesi 01Hj): Cabang `tahap-c` (di atas `tahap-b`). `butuhPekerja`, `calonPekerja`, `tempatkan` (satu warga per tekan, terdekat dulu) untuk bangunan yang dibangun, rusak, atau bisa digarap. Belum dicoba di HP.
- **2026-12-27** (Claude Sonnet 5.6, sesi 01Hj): Cabang `tahap-b`. `Bangunan.titikKumpul` (ikut disimpan, `TANDA_KUMPUL`), `Permainan.pilihJenis`, `KetukBeruntun`, tombol bawah jadi Semua/Warga/Prajurit/Blok/Batal. 146 uji `inti` lulus. Belum dicoba di HP.
- **2026-12-27** (Claude Sonnet 5.6, sesi 01Hj): PR #37 digabung atas persetujuan pemilik. Jalan, jembatan, gambar, dan posisi rumah tetap versi `main`; penggambaran tanah dan jalan memakai cara PR (utas latar, `PotretJalan`, `LukisJalan`), dan `Kota` kini menandai `peta.berubah` saat jalan berubah. Tambahan: penghuni tidur keluar saat rumahnya roboh; warga sendiri yang tidur tetap tampak di peta kecil. 143 uji `inti` lulus. Belum dicoba di HP.
- **2026-12-26** (Claude Sonnet 5.6, sesi 01Hj): PR #37 (fork `yourbestregard`) diperiksa dengan membaca kode saja; tidak digabung, tidak dijalankan. Bisa diambil: ekonomi lawan (491289c), lawan tidur tak bisa diserang (9c97e9e, tapi warga sendiri yang tidur jangan hilang dari peta kecil), tulisan anak dewasa (8af513a), `assembleRelease` dan perbaikan lag (bagian de5f067, perlu disesuaikan). Jalan sampai pintu, bongkar jalan lama, jembatan lengkung sudah ada di `main`; pindah rumah di `Sumatera.kt` sudah usang. Menunggu pemilik; antrean B-D dijeda.
- **2026-12-26** (Claude Sonnet 5.6, sesi 01Hj): Tahap A di PR #36. Alun-alun 4x5 di `(x+3, y-3)`, lantai dan hiasan diputar menghadap candi; selang satu petak agar `pintuDepan` candi tetap bisa diaspal. Rumah awal di `(x-4, y-7)` dan `(x-4, y+5)`. Uji `makinSulitMakinCepatMenyerang` peka terhadap jarak rumah (sempat gagal saat lebih jauh: perjalanan pagi/malam menunda gelombang pertama). 140 uji lulus. Belum dicoba di HP.
- **2026-12-26** (Claude Sonnet 5.6, sesi 01Hj): Cabang `alun-alun`. Lantai jadi sprite (`lantai_alun_0..2`: tanah padat bertepi batu kali, pelataran bata, bata berpola) dengan hiasan di tepi/sudut (beringin, balai, kentongan/gong, tempayan/payung kebesaran, gapura, umbul-umbul) menurut zaman; tugu tetap di tengah. Warga pemain tidak lagi ditempatkan di petak sudut (15 tempat); komputer tetap seperti semula. Tampilan ini tafsiran, bukan rekonstruksi sejarah. Belum dicoba di HP.
- **2026-12-26** (Claude Sonnet 5.6, sesi 01LW): Cabang `jalan-pintu` (PR #35). Hutan dalam 8 petak dari ibu kota dihapus di `Sumatera.buat`; `Alun` 5x4 di selatan candi (tidak bisa dibangun atau diaspal), warga baru berjalan ke sana, tugu `tugu_{kerajaan}_{zaman}`, 6 obor kecil. Alun-alun adalah istilah Jawa; hiasannya dibuat bergaya Sumatera (batu tegak, prasasti berkepala naga, arca singa). 138 uji lulus. Belum dicoba di HP.
- **2026-12-26** (Claude Sonnet 5.6, sesi 01LW): Atas permintaan pemilik, semua build workflow APK (termasuk PR) memakai kunci rilis; PR dari fork tetap kunci uji. Di cabang `jalan-pintu` (PR #35).
- **2026-12-26** (Claude Sonnet 5.6, sesi 01LW): Cabang `jalan-pintu`. Jembatan: ruas lengkung utuh `jembatan_a_b` (28 sprite) untuk petak dengan dua sambungan. Jalan berujung di petak depan pintu (+x) dan digambar sampai pintu. `susun` menghitung ulang rute ke depan candi (ruas bersama murah, ruas berdampingan dihindari); tukang membongkar jalan lama sesudah ruas baru jadi. 134 uji lulus. Belum dicoba di HP.
- **2026-12-26** (Claude Opus 5.6, dari fork `yourbestregard`): Ekonomi lawan, lawan tidur, tulisan anak dewasa, serta lag zoom out (tanah dan jalan dibuat di utas latar, APK tanpa mode debug). 140 uji `inti` lulus. Kelancaran belum diukur di HP.
- **2026-12-26** (Claude Sonnet 5.6, sesi 01Hj): PR #34 digabung ke `main` atas permintaan pemilik; CI berhasil, terbit sebagai `uji` dan `build-139`. Belum dicoba di HP.
- **2026-12-26** (Claude Sonnet 5.6, sesi 01Hj): Cabang `istana`, permintaan 16:57. Jembatan kayu jadi sprite (`jembatan_0..7`, separuh ruas per arah); di `Jalur` berenang dihitung 4x lebih mahal, dan rute tanpa berenang tidak lagi memotong sudut sungai. Tukang (`Warga.tukang`, 1/2/3 menurut zaman, datang/diganti 30 detik, tidak bertarung) mengambil alih jalan, jembatan, dan sumur (10 detik; tidak muncul sendiri lagi, ikut disimpan); bersembunyi di istana saat ada serangan (keluar 8 detik sesudah reda) dan juga malam hari (pilihan saya, menunggu pendapat pemilik). Buku catatan hanya dibuka 2,5 detik saat menagih. 133 uji lulus. Belum dicoba di HP.
- **2026-12-26** (Claude Sonnet 5.6, sesi 01LW): Pegawai datang satu orang tiap 60 detik (dulu 15). Banyaknya ikut disimpan (`TANDA_PEGAWAI`) agar sesudah dimuat tidak menunggu dari nol. Gratis, tanpa tempat tinggal, dan setor pajak di istana sudah berlaku sebelumnya. Belum dicoba di HP.
- **2026-12-26** (Claude Sonnet 5.6, sesi 01LW): Cabang `istana`, tahap 4-5 dan tambahan pemilik. Jalan tidak otomatis: pegawai (indeks genap) membuatnya satu petak tiap 1,5 detik, jembatan 4 detik; jalan ikut disimpan (pasangan petak, -1 di ekor data). Pajak 4/6/8 emas per rumah, 2-3 rumah per hari, diterima dari `Insan` perempuan. Pegawai 50/67/84 nyawa, daya 6/8/10, diganti 60 detik, memperbaiki bangunan. Sprite lontar, obor, pedang. Komputer mendahulukan prajurit setelah 12 warga. 127 uji lulus. Belum dicoba di HP.
- **2026-12-26** (Claude Sonnet 5.6): Cabang `istana`, tahap 3: `Warga.pegawai` (2/4/6), `aturPegawai` dan `tugasPegawai` di `Permainan` (pajak 5/7/9 emas per rumah tiap 60 detik, obor sejak 15 detik sebelum malam, ronda bangunan sejauh 12 petak dari candi, hadang lawan 5 petak darinya). Tidak memakan tempat tinggal, tidak disimpan. Tanpa istana, warga meronda seperti dulu. Komputer juga mendapat pegawai. Belum dicoba di HP. Berikutnya tahap 4 (jalan dibuat pegawai).
- **2026-12-26** (Claude Sonnet 5.6): Cabang `istana`, tahap 2: `JenisBangunan.ISTANA` (di akhir daftar, aman untuk simpanan), buff `Pihak.lajuKerja` +5/10/15% dan penduduk +3/6/9 di atas batas rumah, komputer membangunnya sejak Kedatuan, enam sprite `istana_*`. Belum dicoba di HP. Berikutnya tahap 3 (pegawai istana).
- **2026-12-26** (Claude Sonnet 5.6): Cabang `istana`, tahap 1: lama bermain jadi angka saja di kanan, sejajar tombol kecepatan. Belum dicoba di HP.
- **2026-12-26** (Claude Sonnet 5.6): Cabang `jeda-sedang`. Kunci rilis RSA 4096 dibuat dan diserahkan ke pemilik (tidak di repositori). `apk.yml` memakainya di `main` bila rahasia ada. Pembaruan membuka APK di browser; `HasilPasang` dan `REQUEST_INSTALL_PACKAGES` dihapus. Belum dicoba di HP.
- **2026-12-26** (Claude Sonnet 5.6): Cabang `situs-rilis`, langsung ke `main`. Website: Beta ke `releases/tag/uji`, Stabil ke `releases/tag/stabil` (nonaktif sampai rilisnya ada). `apk.yml` menerbitkan `build-N` sebagai pre-release. Mengubah rilis lewat API ditolak (403).
- **2026-12-25** (Antigravity): Menambahkan `situs/**` dan `.github/workflows/pages.yml` ke `paths-ignore` di `.github/workflows/apk.yml` supaya perubahan website saja tidak lagi memicu build ulang APK atau menimpa rilis `uji`. Run APK sebelumnya (`51798297402`) dan run Pages (`51798297358`) sudah selesai dengan status berhasil.
- **2026-12-25** (Antigravity): Menyinkronkan website resmi (`situs/index.html`, `situs/style.css`, `situs/script.js`) dengan kode terbaru di `main`: menambah fitur siang–malam/jam/kecepatan, kehidupan kota & jalan otomatis, berenang di sungai, bersihkan tunggul, perbaikan bangunan, bonus hasil kandang, serta memperbarui tabel AI menjadi 5 mode (`Sandbox`, `Mudah`, `Sedang`, `Sulit`, `Sangat Sulit`) tanpa bonus modal/kecepatan. Semua tombol unduh diarahkan ke halaman GitHub Releases (`https://github.com/bhinneka45/Era-of-Nusantara/releases`) dengan label **Beta**, pengurutan `build-N` di `script.js` diperbaiki secara numerik (sebelumnya `build-99` muncul di atas `build-123`), fallback metadata diperbarui (`Build 123`, `±43,0 MB`, `25 Des 2026`), serta disiapkan komentar `SLOT TOMBOL STABIL` dan gaya `.btn-stable` untuk AI berikutnya bila build stabil sudah dirilis. Di-push ke `main` (deploy otomatis lewat `pages.yml`).
- **2026-12-25** (Antigravity): Memindahkan tampilan waktu lama bermain (`Lama bermain · m:dd`) ke bawah deret tombol kecepatan (`Hud.gambarKecepatan`). Tengah bar atas kembali ringkas: jam `JJ:MM` dan `siang`/`malam`. Belum dicoba di HP.
- **2026-12-25** (Antigravity): Menambahkan `jamHari()` di `inti/LamaMain.kt` (06:00–18:00 siang, 18:00–06:00 malam, dengan uji di `AntarmukaTest.kt`), menampilkan jam di tengah bar atas bersama `siang`/`malam` dan lama bermain, serta menambahkan tombol kecepatan `||` (jeda), `▶` (1×), `2×`, `3×` di `Hud.kt` dan `TampilanWilayah.kt`. `putaran` menjalankan `repeat(kecepatan)` dengan langkah `dt` normal. Belum dicoba di HP.
- **2026-12-25** (Antigravity): `DETIK_TUMBUH` diubah dari `240f` (4 menit) menjadi `600f` (10 menit). `tumbuhDewasa` menempatkan warga baru di `petakKeluar(s.candi)` dan memberi `w.baru = s.nomor == PEMAIN` agar tidak pulang tidur/meronda saat malam kecuali sudah diberi pekerjaan. Uji `PagarTest.anakTumbuhJadiWargaDanDigantiAnakBaru` diperluas. Langsung di-push ke `main`.
- **2026-12-25** (Antigravity): Mengambil alih dan menggabungkan PR #32 (`jalan-bersih-gembala`) ke `main` atas persetujuan pemilik, merapikan status di `PROGRES.md` dan `PERMINTAAN.md`, serta menghapus cabang kosong `jalan-rapi`. Belum dicoba di HP.
- **2026-12-25** (Claude Sonnet 5.6): Cabang `jalan-bersih-gembala`. `Kota.aspal` memanggil `Peta.bersihkan`; kelapa tidak digambar di jalan. Cucian tidak di `calonJalan`. `Kawanan.tutup` tidak lagi memanggil pulang: gembala mendatangi tiap hewan (`giring`) lalu mengikutinya (`Permainan.giringTernak`). `isi` kandang 750/300/540. Uji pintu tampak kini menunggu kandang terisi. Warga hasil latihan yang belum pernah diperintah (`Warga.baru`, tidak disimpan) tidak meronda atau tidur. Belum dicoba di HP.
- **2026-12-25** (Claude Sonnet 5.6): Cabang `bersihkan-tunggul`, langsung ke `main`. `DETIK_DIAM` 6 menjadi 60. Ketuk tunggul atau bekas semak dengan warga terpilih memunculkan "Bersihkan"/"Biarkan"; `suruhBersihkan` memberi satu petak per warga (yang lain di sekitarnya, `JARI_BERSIH`). `Peta.bersihkan` menghapus tunas; disimpan sebagai waktu tunas -1. Tugas bersih-bersih sendiri tidak disimpan. Belum dicoba di HP.
- **2026-12-25** (Claude Sonnet 5.6): Cabang `air-dan-renang`, diteruskan dari sesi lain. Perempuan memilih tepi air terdekat dari rumah yang bisa dicapai tanpa sungai (`Jalur.cari(tanpaSungai)`). Sumur digambar ulang (tiang bambu, atap rumbia, tanpa batu). Orang di sungai digambar setengah badan dengan riak (`TampilanWilayah.orang`), tetap berenang pelan walau ada jalan; gambar jalan putus di sungai. Toleransi `makinSulitMakinCepatMenyerang` jadi 45 detik karena peka terhadap acak kota. Belum dicoba di HP.
- **2026-12-25** (Claude Sonnet 5.6): Cabang `kecepatan-jalan`, langsung ke `main`. Jalan `LAJU_DI_JALAN` 1,8 petak/detik, di luar jalan 1,2 (`Jalur.LAJU_JALAN` 1,5); perempuan dan anak ikut. Sekalian memperbaiki `tempati` yang memakai ukuran `jenis.setengah` untuk rumah awal saat memuat simpanan. Belum dicoba di HP.
- **2026-12-25** (Claude Sonnet 5.6): Cabang `pembaruan-ringkas`, langsung ke `main`. `Pengaturan` tidak lagi menampilkan catatan rilis; saat ada pembaruan menampilkan `catatan.txt`, yang kini dibuat CI hanya berisi baris baru build itu (catatan penuh di `catatan_lengkap.txt`). Belum dicoba di HP.
- **2026-12-25** (Claude Sonnet 5.6): Cabang `perbaikan-bangunan`, langsung ke `main`; menggantikan tahapan warga-barak-candi dari `incar-candi`. Sangat Sulit langsung ke candi; tingkat lain bangunan terdekat, lalu candi setelah waktu dua kali `seranganPertama`. Perbaikan bangunan gratis: `Bangunan.rusak`, `Permainan.perbaiki` (4 nyawa/detik per warga, maks `TUKANG_PERBAIKAN` 3), perintah ketuk, bantuan warga menganggur, dan komputer. Belum dicoba di HP.
- **2026-12-25** (Claude Sonnet 5.6): Cabang `incar-candi`, langsung ke `main`. `Komputer.tahapSerangan`: Mudah langsung ke candi; Sedang gelombang 1 bangunan terdekat lalu candi; Sulit dan Sangat Sulit warga, barak, lalu candi (Sangat Sulit langsung ke candi bila pemain lengah). Candi terhalang: bangunan terdekat dirobohkan dulu. Uji: semua tingkat mengalahkan pemain yang diam. Belum dicoba di HP.
- **2026-12-25** (Claude Sonnet 5.6): Cabang `ai-cerdas`, langsung ke `main`. `Kesulitan` tidak lagi memberi bonus modal atau kecepatan. Perilaku AI (`Komputer`): `membela` (Sedang ke atas), `imbangi` dan `incarWarga` (Sulit ke atas), `cerdik` (Sangat Sulit: serbuan saat pemain lengah, mundur lewat `Warga.mundur`, incar barak). Sandbox membuang bangunan lawan dari peta (`hapusLawan`, `Peta.singkirkan`). Tanpa simulasi AI lawan AI atas permintaan pemilik; belum dicoba di HP.
- **2026-12-25** (Claude Sonnet 5.6): Cabang `kesulitan-baru`, digabung ke `main` atas perintah pemilik (sesudah PR #29). `Kesulitan.SANDBOX` (tanpa unit dan warga lawan; kota tetangga tinggal bangunan kosong yang tidak bisa diserang) dan `SANGAT_SULIT` (serangan sejak 3 menit, gelombang 6 sampai 24, warga 20, kerja 1,7x). Belum dicoba di HP.
- **2026-12-25** (Claude Sonnet 5.6): Cabang `obor-sumur` (PR #29). Jalan digambar sebagai tanah padat bertekstur batu kali (`buat_jalan` menjadi `jalan.png`, `TampilanWilayah.gambarJalan`) dengan bahu lembut, rumput, dan kerikil di tepi. Pencarian rute (`Jalur.LAJU_JALAN` 1,8) memilih jalan bila waktu tempuhnya lebih singkat; semua orang 1,8x lebih cepat di jalan (`Peta.jalanTanah`, diisi `Kota`). Belum dicoba di HP.
- **2026-12-25** (Claude Sonnet 5.6): Cabang `obor-sumur`. Obor di tepi persimpangan (3 sambungan atau lebih) dan di samping jalan masuk tiap bangunan jadi (`Kota.tata`). Sumur 1 + rumah/3, paling banyak `MAKS_SUMUR` (3). Perempuan mencuci dan menimba di sumur atau tepi sungai dalam `JARI_AIR`. Sprite baru `sumur`, `air_`, `timba_`. Uji di `JalanTest`. Belum dicoba di HP.
- **2026-12-25** (Claude Sonnet 5.6): Cabang `jalan-rapi` digabung ke `main` atas perintah pemilik (termasuk PR #26). Jalan disusun sebagai satu jaringan (`Kota.periksa/susun/cariRute`): tiap bangunan menyambung ke jalan terdekat, pohon ditebang bila memutar lebih jauh (`HARGA_POHON`), tidak ada petak 2x2, petak tertimpa bangunan dibuang lalu disambung lagi seketika, tunas tidak tumbuh di jalan. Uji di `JalanTest`. Belum dicoba di HP.
- **2026-12-25** (Claude Sonnet 5.6): Hasil coba pemilik: cahaya obor diredupkan; saat malam warga menyetor muatan berapa pun isinya (`setorMalam`), lalu meronda di sekitar rumah (`JARI_RONDA`). Pemilik menyetujui PR #27 digabung.
- **2026-12-25** (Claude Sonnet 5.6): Permintaan pemilik: warga pemain yang menganggur `DETIK_DIAM` (6 detik) otomatis membantu membangun, lalu mengumpulkan sumber terdekat (`Permainan.bantu`, hanya siang; aktif lewat `bantuOtomatis` dari aplikasi). Di PR #27.
- **2026-12-25** (Claude Sonnet 5.6): Tahap 14-16 di `tahap-14-kehidupan-kota`: ronda dan tidur (`Permainan.ronda`), `inti/Kota.kt` (perempuan, anak, jalan, obor batu; tidak disimpan, dibuat ulang saat dimuat), tumbuh dewasa tiap `DETIK_TUMBUH`, kokok (`Bunyi.KOKOK`, ESC-50 CC0).
- **2026-12-24** (Claude Sonnet 5.6): Gambar pintu kandang tidak lagi terbuka karena orang di dekatnya; hanya saat dibuka, atau siang hari saat penggarap/pengurus pintunya lewat (`Permainan.pintuTampak`, ada uji). Cabang `pintu-malam`, digabung ke `main`; belum dicoba di HP.
- **2026-12-24** (Claude Sonnet 5.6): Tahap 13 di `tahap-13-siang-malam`: `Permainan.malam/gelap`, pintu dibuka pagi dan digiring masuk malam (`jagaKandang`), `Warga.asalMuatan`, sprite `gembala_`, `halau_`, `bawa_telur/daging`. Jam tetap berjalan saat diam (bingkai 200 ms). Jam tidak disimpan terpisah: ikut `waktu`.
- **2026-12-24** (Antigravity): Menata ulang `README.md`, membuat website resmi di `situs/` (penjelasan lengkap gim, perbandingan kerajaan interaktif, ensiklopedia 9 bangunan dengan sprite asli, tombol unduh APK & catatan rilis langsung dari GitHub Releases), serta menambahkan `.github/workflows/pages.yml` untuk deploy otomatis ke GitHub Pages.
- **2026-12-24** (Claude Sonnet 5.6): Tahap 12 di cabang `tahap-12-antarmuka`: `Gaya`, `Hud`, `Panel` baru; Pengaturan disatukan; menu bangun satu baris; lama permainan dan `Permainan.kekuatan` (unit: (nyawa + daya x 5) / 5, bangunan jadi: ketahanan / 50, zaman: 50). Tata letak hanya dicek lewat gambar tiruan di komputer; belum dicoba di HP.
- **2026-12-24** (Claude Sonnet 5.6): Perbaikan lag zoom out di cabang `lag-zoom`: sprite digambar sebatas bagian berisi, tanah meminjam potongan lama saat zoom berganti. Digabung ke `main` atas persetujuan pemilik; belum diukur atau dicoba di HP.
- **2026-12-24** (Claude Sonnet 5.6): Mencatat hasil tes pemilik (build 80): 15 butir oke, lag saat zoom out. Entri lama yang menyebut "belum dicoba di HP" adalah keadaan saat ditulis.
- **2026-12-24** (Claude Sonnet 5.6): Logo baru (usulan 1, Jung Sriwijaya): ikon adaptif dan lambang di layar utama (`tools/buat_logo.py`), disetujui pemilik, di `main` (PR #20). Belum dicoba di HP.
- **2026-12-24** (Claude Sonnet 5.6): Bunyi ternak peternakan kini kerbau saja (lenguhan sapi diturunkan nadanya); rekaman ayam dan domba dipisah menjadi `ternak_ayam_0` dan `ternak_domba_0` untuk tahap 10. Disetujui pemilik, di `main` (PR #19). Belum dicoba di HP.
- **2026-12-24** (Claude Sonnet 5.6): Tanda bunyi per kerajaan (rekaman gamelan tidak dipakai lagi), musik berhenti saat menang/kalah, slider volume, di cabang `audio-kerajaan`; disetujui pemilik, di `main`. Belum didengar atau dicoba di HP.
- **2026-12-24** (Claude Sonnet 5.6): Musik Sriwijaya diganti (irama inang rekaan; suling, gambus, harpa, rebab diwakili psalteri gesek, genta, simbal, rebana, marwas, gong). Contoh disetujui pemilik, digabung ke `main`. Alat mengacu relief Borobudur (perkiraan, bukan bukti dari Sriwijaya). Tanda bunyi masih memakai rekaman gamelan. Belum dicoba di HP.
- **2026-12-23** (Claude Sonnet 5.6): Suara diganti rekaman asli (lihat `ASET.md`), bunyi ternak, musik gamelan pelog (Sriwijaya) dan zapin (Melayu; gambus, marwas, suling diwakili strumstick, darbuka, recorder) di cabang `suara-asli`. Komposisinya rekaan, bukan catatan sejarah. AI tidak bisa mendengar: mutu bunyi belum dinilai siapa pun. Belum dicoba di HP.
- **2026-12-23** (Claude Sonnet 5.6): 6b (suara buatan sendiri dan musik) dan 6c (tiga zaman: +0,2 kecepatan kerja, warga +5 nyawa/+1 daya, prajurit +20 nyawa/+3 daya tiap zaman; komputer naik zaman mulai menit 8 dan 15) di cabang `tahap-6a-simpan-menu` (PR #10). 70 uji `inti` lulus. Belum dicoba di HP.
- **2026-12-23** (Claude Sonnet 5.6): Tahap 6a di cabang `tahap-6a-simpan-menu`: simpan otomatis (tiap 60 detik dan saat aplikasi ditinggalkan), tombol "Lanjutkan permainan", menu jeda, sisa waktu tunas tersimpan. 65 uji `inti` lulus. Belum dicoba di HP.
- **2026-12-23** (Claude Sonnet 5.6): Tahap 4e digabung ke `main` (PR #8), rilis `uji` build 46. 56 uji `inti` lulus. Belum dicoba di HP.
- **2026-12-23** (Claude Sonnet 5.6): Tahap 4d digabung ke `main` (PR #7), rilis `uji` build 43. 52 uji `inti` lulus. Belum dicoba di HP.
- **2026-12-23** (Claude Sonnet 5.6): Revisi 4c digabung ke `main` (PR #6), rilis `uji` build 40. 52 uji `inti` lulus. Belum dicoba di HP. Angka 4b di bagian bawah yang soal waktu tumbuh dan gunung sudah diganti oleh 4c.
- **2026-12-23** (Claude Sonnet 5.6): Tahap 4b digabung ke `main` (PR #5), rilis `uji` build 35. 50 uji `inti` lulus. Belum dicoba di HP.
- **2026-12-22** (Claude Sonnet 5.6): Memeriksa perubahan dari sesi lain: hanya penggabungan PR #4, tanpa perubahan kode tambahan. Build `main` berhasil, rilis `uji` build 33. Catatan disamakan dengan kode.
- **2026-12-22** (Claude Sonnet 5.6): Tahap 4 di cabang `tahap-4-pertempuran` (PR draf). Melayu punya 5 warga, 4 prajurit, candi, dan 2 rumah yang bisa diserang; hanya membalas. Belum ada menang/kalah (tahap 5). 44 uji `inti` lulus. Belum dicoba di HP. Jangan digabung tanpa persetujuan pemilik.
- **2026-12-22** (Claude Sonnet 5.6): Perbaikan sungai dan posisi ibu kota, catatan dirapikan, PR #3 digabung atas persetujuan pemilik. 36 uji `inti` lulus.
- **2026-12-22** (Claude Sonnet 5.6): PR #2 digabung atas persetujuan pemilik; rilis `uji` terbit. Berikutnya: tunggu hasil coba di HP, lalu konfirmasi tahap 3.
- **2026-12-22** (Claude Sonnet 5.6): Tahap 2c selesai di PR #2. 26 uji `inti` lulus, build PR berhasil. Tampilan belum dicoba di HP. Langkah berikut: tunggu persetujuan pemilik untuk menggabungkan, lalu cek build `main`.
- **2026-12-22** (Claude Sonnet 5.6): Tombol perbarui di Pengaturan, di PR #1. 23 uji `inti` lulus, build PR berhasil. Uji coba: pasang APK PR, gabungkan, lalu tekan "Periksa pembaruan" (build `main` bernomor lebih tinggi). Catatan untuk rilis resmi: perlu kunci tanda tangan baru, karena sandi kunci uji ada di repo publik.
- **2026-12-22** (Claude Sonnet 5.6): Tahap 2b selesai di PR #1. 21 uji `inti` lulus; uji dan rakit APK di GitHub Actions berhasil. Langkah berikut: pemilik mencoba APK dari artefak Actions PR; bila setuju, gabungkan (menimpa rilis `uji`), lalu minta konfirmasi tahap 3.
- **2026-12-22** (Claude Sonnet 5.6): Menulis laporan rencana tahap 2b. Belum ada perubahan kode.
- **2026-12-22** (Claude Sonnet 5.6): Revisi skala dan ciri kerajaan. Uji `inti` lulus secara lokal.
- **2026-12-22** (Claude Sonnet 5.6): Tahap grafis. Bangunan ibu kota kini menghalangi jalan. 15 uji `inti` lulus secara lokal.
- **2026-12-22** (Claude Sonnet 5.6): Tahap 2a. Uji `inti` lulus secara lokal. Belum ada warga Melayu maupun AI.
- **2026-12-22** (Claude Sonnet 5.6): menambah `PERMINTAAN.md`; mencatat keputusan peta per wilayah. Belum ada perubahan kode.
- **2026-12-22** (Claude Sonnet 5.6): menambah `AGENTS.md` dan `PROGRES.md`.
- **2026-12-22** (Claude Sonnet 5.6): Tahap 1. Uji `inti` lulus secara lokal, build APK di GitHub berhasil.
