# Permintaan dan rencana pemilik

Catat di sini **setiap** permintaan, keputusan, atau rencana dari pemilik (terbaru di bawah). Jangan menghapus yang lama; kalau berubah, tandai "diganti".

Baris sebelum 2026-12-27 yang sudah beres ada di `ARSIP_PERMINTAAN.md`.

| Tanggal | Permintaan / rencana | Status |
|---|---|---|
| 2026-12-22 | Peta yang lebih besar dicoba nanti, setelah semua beres | Ditunda |
| 2026-12-22 | Semua permintaan dan rencana pemilik juga dicatat di repositori | Berlaku terus |
| 2026-12-22 | Selalu catat di repositori SEBELUM mengerjakan, dan tandai yang sudah selesai, agar AI lain bisa meneruskan tanpa mengulang | Berlaku terus (lihat `AGENTS.md`) |
| 2026-12-24 | Rencana: menambahkan fitur kapal | Direncanakan, belum dijadwalkan |
| 2026-12-24 | Laporan tes: agak lag saat zoom out | PR #23 sudah dicoba: masih lag, terutama saat digeser dalam keadaan zoom out. Ditunda, dibahas nanti |
| 2026-12-28 | Perbarui README dan website | Di `main` |
| 2026-12-28 | Lanjutkan sampai tahap 3 tombol Alpha/Beta/Stabil. Seterusnya: setiap build game selalu menyertakan ketiga tombol, dan di website ketiga tombol beserta linknya selalu mutakhir | Berlaku terus; dikerjakan sesi 01LWUWLX |
| 2026-12-28 | Uji PR #48: bangunan tidak bisa dempet dan petak penanda tidak terlihat. Pulihkan aturan jarak dan penanda `main` (mengganti keputusan sebelumnya "jarak seperti di PR"). PR #48 tidak boleh menimpa kemajuan `main` | Jarak dan penanda dipulihkan di `uji-pr48`, menunggu build dan uji HP |
| 2026-12-28 | Komputer punya opsi menata bangunan lebih rapat | Dicatat, menunggu keputusan pemilik |
| 2026-12-28 | Periksa fitur `main` yang tertimpa atau hilang di port PR #48 dan cara mengintegrasikannya | Kode sudah diperiksa, perilaku belum diuji; menunggu keputusan pemilik |
| 2026-12-28 | Sketsa rancangan bangunan dempet: seberapa rapat tanpa mengurangi estetika, beserta saran. Penanda petak dan jarak gunung tetap dipulihkan | Sketsa sudah dikirim, menunggu pilihan pemilik |

## Cara kerja yang diminta
- Kerjakan bertahap; di akhir tiap tahap berhenti dan minta konfirmasi (hemat token).
- Bila cocok, terapkan "6 lapis aplikasi dari nol": file aturan, uji, database (di sini: simpan game), environment variable, deploy, monitoring.
| 2026-12-27 | Lanjutkan tahap B, C, D (pemilik tidur) | Di `main` (PR #38–#40), menunggu dicoba |
| 2026-12-27 | Perbaikan bug: warga tidak bisa melewati bagian tengah sumur | Di `main` (PR #41, build-162) |
| 2026-12-27 | Perbaikan bug: penambang emas dan batu (dan pekerja serupa) tiba-tiba diam, tidak mengumpulkan hasil | Sudah diperbaiki (keterangan pemilik) |
| 2026-12-27 | Tukang dan pegawai kerajaan ikut menggiring ternak bila sudah malam | Di `main` (PR #41, build-162) |
| 2026-12-27 | Tukang kerajaan memperbaiki bangunan, membersihkan dan merawat fasilitas umum termasuk alun-alun (dengan animasi), serta membantu menyalakan obor | Di `main` (PR #40) |
| 2026-12-27 | Interaksi sosial antarpenduduk, terutama perempuan dan anak-anak; pegawai kerajaan dan tukang juga ikut; untuk para pria sesudah pulang kerja | Di `main` (PR #40) |
| 2026-12-27 | Ada anak-anak perempuan | Di `main` (PR #41, build-162) |
| 2026-12-27 | Bangunan bisa dihapus atau dipindahkan | Di `main` (PR #42, build-164) |
| 2026-12-27 | Petak (tapak) bangunan diperkecil agar bisa dibangun berdempetan; ukuran gambar bangunan tidak dikecilkan | Di `main` (PR #42, build-164) |
| 2026-12-27 | Pasar untuk jual beli sumber daya dengan mata uang emas | Di `main` (PR #41, build-162) |
| 2026-12-27 | Pasar didesain ulang: lebih realistis dan sesuai zaman, lapak terbuka, karung, keranjang, pedagang | Di `main` (PR #41, build-162) |
| 2026-12-27 | Kerjakan beberapa permintaan lain, gabungkan dengan PR #40 | Sesi 01Hj: tukang merawat dan interaksi sosial |
| 2026-12-27 | Membersihkan fasilitas umum mencakup sumur juga; kerjakan di sesi berikutnya. PR #38, #39, #40 digabungkan oleh Claude | Di `main` (PR #41, build-162) |
| 2026-12-27 | Periksa seluruh repositori: apa yang bisa diperbaiki atau dioptimalkan | Diperiksa sesi 01LW, laporan di chat |
| 2026-12-27 | Perbaiki bug rumah awal (PR #42), lalu APK diperkecil, lalu kerapian kode dan catatan; langsung ke `main` tanpa menunggu konfirmasi; kelancaran menunggu | Selesai, di `main` (PR #43–#45); kelancaran menunggu |
| 2026-12-27 | Berurutan, langsung ke `main`: (1) pedagang pasar lelaki dan perempuan, beranimasi; (2) interaksi lewat gerakan tanpa balon teks; (3) penganggur hanya sebentar di pasar; (4) penanda petak kembali seperti semula, bangunan bisa dibangun rapat tanpa jarak; (5) pindah bangunan = dibangun ulang 30% lebih murah, puing hilang sesudah selesai | Di `main` (sesi 01Hj), menunggu dicoba |
| 2026-12-27 | Laporan pemain, prioritas berurutan: (1) sandbox: alun-alun Melayu ada di wilayah Sriwijaya; (2) warga dan pegawai musuh menyeberang ke wilayah pemain, menyalakan obor bahkan siang hari; (3) warga baru dari anak yang dewasa darahnya tidak penuh; (4) penganggur tidak perlu masuk pasar, tetap di tempatnya | Di `main` (sesi 01Hj), menunggu dicoba |
| 2026-12-27 | Sesudah prioritas (bila token masih ada): (5) tukang membersihkan sumur tampak menyapu membelakangi tanpa gagang: jangan pakai sapu; (6) api obor yang dipegang melayang tanpa gagang; (7) obor menembus pohon | Di `main` (sesi 01Hj), menunggu dicoba |
| 2026-12-27 | Sisa kuota 8%: kerjakan salah satu dari tiga hal tersisa yang sempat selesai, dan tinggalkan catatan agar akun AI lain bisa melanjutkan | Sebagian di `main` (sesi 01Hj: kelancaran gambar); sisanya tercatat di `PROGRES.md` |
| 2026-12-27 | Teruskan pekerjaan sesi terakhir | Di `main` (PR #46, build-179), menunggu dicoba |
| 2026-12-27 | Bangunan tidak boleh menempel gunung: beri jarak sekitar 2 petak kecil | Di `main`, menunggu dicoba |
| 2026-12-27 | Rumah awal dekat gunung digeser; blueprint bangun/pindah bisa diseret; garis kotak kecil penunjuk bisa/tidaknya dibangun | Di `main` (PR #47, build-182), menunggu dicoba |
| 2026-12-27 | Laporan: lag saat zoom out dan digeser sejauh ini tidak ditemukan di HP pemilik | Dicatat, tidak diubah |
| 2026-12-27 | Lahan bangunan tidak boleh tumpang tindih (tangkapan layar), tetapi tetap bisa berdampingan rapat. Mengganti "rapat tanpa jarak" yang membolehkan atap menimpa | Di `main` (build-183), menunggu dicoba |
| 2026-12-27 | Koreksi build 183: yang tidak boleh menindih adalah gambar TAHAP PEMBANGUNAN (fondasi, kayu), bukan jarak antar bangunan. Rumah harus bisa serapat sebelumnya. Ukuran rumah cuma 1x3. Mengganti "petak tidak boleh bertumpuk" (build 183) | Di `main`, menunggu dicoba |
| 2026-12-27 | Obor tidak boleh menimpa tangga atau gambar bangunan yang berdempetan: pindahkan, atau hilangkan bila tidak ada tempat. Juga minta daftar hal yang masih perlu diperbaiki dan permintaan yang belum digarap | Obor: di `main`, menunggu dicoba; daftar: dijawab di chat |
| 2026-12-27 | Jangan diingatkan lagi soal: rilis stabil, bonus kerajaan (dikerjakan di tempat lain), peta lebih besar, kapal. Perilaku rumah hancur (penghuni keluar) sudah benar | Berlaku terus |
| 2026-12-27 | (1) Jarak bangunan cukup 1 kotak kecil dari bangunan, pohon, batu, semak makanan, gunung. (2) Perempuan tidak menyapu di lereng batu, pasar, atau bangunan kerajaan lain kecuali di sekitar rumah; utamanya halaman rumah dan tanah kosong. (3) Notifikasi dan peringatan tidak boleh tumpang tindih. Langsung eksekusi | Di `main`, menunggu dicoba |
| 2026-12-27 | Periksa ulang repositori (pekerjaan akun AI lain) dan laporkan apa yang perlu dioptimalkan atau diperbaiki | Dijawab di chat (sesi 01Hj): belum ada perubahan kode |
| 2026-12-27 | Puing reruntuhan bisa dibersihkan warga (atas perintah) dan tukang kerajaan (otomatis). Lalu kerjakan daftar perbaikan secara bertahap (rapikan catatan, aturan jarak final, nama gambar per bingkai, pecah Permainan.kt). Laporan tes: rumah berdempetan, seret blueprint, dan Melayu sudah oke; tukang sumur menyusul | Puing, catatan, dan aturan jarak di `main` (sesi 01Hj), menunggu dicoba; nama gambar dan pecah berkas menunggu konfirmasi |
| 2026-12-27 | Lanjutkan: pecah `Permainan.kt` supaya hemat kuota sesi berikutnya | Di `main` (sesi 01Hj) |
| 2026-12-27 | Nama gambar yang dirangkai tiap bingkai dilewati dulu (kecuali terasa patah-patah); pemilik akan mencoba build 188 di HP | Dicatat, menunggu laporan tes |
| 2026-12-28 | Hasil tes 4 poin build 188 sudah cukup baik (simpan/lanjutkan, puing, tukang sumur dan obor, selebihnya) | Dicatat |
| 2026-12-28 | Berurutan, tanpa menunggu konfirmasi: (1) tukang menganalisis jalur yang sering dilalui warga (termasuk mengantar sumber daya, lewat rumput, tanah, sungai) lalu membuat jalan di sana, tanpa merusak estetika tata letak; (2) pasar tutup malam hari, tanpa pedagang; (3) harga jual beli pasar fleksibel; (4) animasi interaksi karakter lebih halus. Bila token masih ada: periksa yang perlu dioptimalkan lalu laporkan | 1-4 di `main` (build 190), menunggu dicoba; pemeriksaan dilaporkan di chat |
| 2026-12-28 | Jalan yang sering dipakai berhenti di tepi sungai dan tidak tersambung, sehingga warga berenang: tukang harus membuat jembatan dan menyatukan jalannya. Kerjakan juga saran optimasi (arsipkan catatan, pembuat gambar sebagian) | Di `main` (sesi 01LWUWLX), menunggu dicoba |
| 2026-12-28 | Kerjakan semua sisa (jembatan dan temuan optimasi) bertahap, hemat token, tanpa menunggu konfirmasi | Di `main`, menunggu dicoba |
| 2026-12-28 | Cek dan analisis PR #48 (fork `yourbestregard`) beserta check-nya | Sudah dianalisis (lihat `PROGRES.md`), menunggu keputusan pemilik; belum digabung |
| 2026-12-28 | PR #48 diuji di satu cabang `uji-pr48`, bertahap: fitur kita dipertahankan, fitur baru fork diadopsi dan diuji (termasuk main bersama di server Altare milik pemilik, perlu dipandu), APK uji pakai kunci rilis, tombol pembaruan tetap. Simpanan lama boleh hilang; jarak bangunan dibiarkan seperti di PR; pilih sejenis ketuk dua kali tidak masalah | Berjalan (tahap 1 dari 5) |
| 2026-12-28 | Ke depan: tombol unduh di website dan tombol pembaruan di game jangan terhubung ke "pull release" karena membingungkan pemain biasa (diduga maksudnya pre-release; saat ini keduanya mengambil dari rilis `uji`) | Ditegaskan di baris berikut |
| 2026-12-28 | Tiga tombol: Stabil (rilis bertanda stabil), Beta (build dari `main`), Alpha (semua build dari workflow, termasuk cabang lain) | Disetujui; tahap 1 dari 3 (workflow) dikerjakan |
| 2026-12-28 18:13 | Dengan tangkapan layar rumah berderet: "dibuat berjarak seperti ini saja untuk setiap tipe bangunan, walaupun tidak terlalu rapat, tetap estetik". Bacaan: sela 1 petak kosong antar penanda untuk semua jenis bangunan, tidak lebih rapat | Selesai di `main` oleh sesi 01LW, menunggu uji HP; belum dibawa ke `uji-pr48`. Ditambah: jalan tukang lurus (tidak melengkung) dan warga lewat jalan yang sudah dibuat |
| 2026-12-28 18:28 | Aturan penataan komputer disamakan dengan pemain; fitur `main` digabungkan ke cabang `uji-pr48` | Selesai; `uji-pr48` belum di-build dan belum diuji di HP |
| 2026-12-28 18:50 | Uji dan lanjutkan `uji-pr48` sesuai catatan, lalu laporkan; build nanti saja | Selesai diuji; Alpha build 199 terbit; uji HP menunggu pemilik |
| 2026-12-28 23:12 | Analisa: bisakah `uji-pr48` digabung ke `main` dan PR #48 ditutup, apa kendalanya | Dianalisa sesi 01LW, belum ada yang digabung; menunggu keputusan pemilik |
| 2026-12-28 23:17 | Rencana gabung: kode terpecah seperti `main`, fitur keduanya tetap jalan, website dan README versi `main` | Rencana ditulis di `PROGRES.md`, menunggu persetujuan |
| 2026-12-29 04:11 | Lanjutkan penggabungan PR #48 bertahap sampai selesai, berurutan tanpa menunggu konfirmasi, kendala diperbaiki mandiri. Server diatur nanti | Dikerjakan sesi 01LW |
| 2026-12-29 04:50 | Cek ulang repo beserta perubahannya | PR #48 sudah digabung ke `main`, 385 uji lokal lulus (sesi 01Hj) |
| 2026-12-29 04:55 | Sebagai spesialis video dan pemasaran: buat ulang menjadi video promosi publik/komersial | Videonya belum diterima; menunggu jawaban pemilik soal bahan (sesi 01Hj) |
| 2026-12-29 11:42 | Diulang: lanjutkan bertahap sampai selesai tanpa menunggu konfirmasi; server diatur nanti | Diperiksa sesi 01LW: tahap 1–6 sudah selesai, sisa hanya server. Video promosi dipegang sesi 01Hj |
| 2026-12-29 11:46 | Musik yang berbeda untuk setiap kerajaan (Sriwijaya dan Melayu sudah punya), sesuai latar tempat dan waktu menurut sejarah | Dikerjakan sesi 01LW, cabang `musik-kerajaan` |
| 2026-12-29 12:15 | Musik utama di menu utama game, sesuai tema dan latar zamannya | Dikerjakan sesi 01LW, cabang `musik-menu` |
| 2026-12-29 12:28 | Lagu menu diganti yang lebih epik dan megah, supaya pemain semangat | Dikerjakan sesi 01LW, cabang `musik-menu` |
| 2026-12-29 13:07 | Pakai tiga lagu kiriman pemilik (utama: menu utama; room: memilih kerajaan; chat: teduh untuk membaca) dan push ke `main`. Video promosi dibatalkan | Dikerjakan sesi 01Hj |
| 2026-12-29 15:35 | Tanda serangan (trompet tanduk, tanpa bunyi penutup) dan musik perang (versi 2, tanpa bunyi mirip harmonika) tiap kerajaan: pasang dan push ke `main` | Dikerjakan sesi 01Hj |
| 2026-12-29 17:37 | Cek seluruh repo untuk ganti server main bersama ke akun pemilik sendiri (platform sama, Altare). Bagian audio sudah diselesaikan AI lain | Sesi 01LW: alamat `age-of-nusantara.go.tryaltare.ai:28400`, cabang `server-sendiri` |
| 2026-12-29 17:52 | Menu main bersama menampilkan keterangan server online atau offline | Sesi 01LW, cabang `server-sendiri` |
| 2026-12-29 | Sebagai spesialis UI/UX game: tata ulang dan rapikan tampilan supaya lebih menarik dan bertema Nusantara, tidak polos. Yang disebut: "Cara bermain" (masih mentah), halaman awal, dan tampilan saat bermain (portrait dan landscape) | Rencana di `PROGRES.md`, cabang `ui-tema`; dilanjutkan sesi 01Hj (token sesi 01LW habis, pemilik 18:21), tahap 1 sedang dikerjakan |
| 2026-12-29 23:42 | Server baru dianggap sudah berfungsi: gabungkan ke `main`. Hapus cabang `gabung-pr37`, `gabung-pr48`, `uji-pr48`, `arsip-anak-duplikat`, `arsip-jalan-tidak-dipakai`, dan `musik-menu` | Server sudah di `main` (sesi 01Hj). Penghapusan cabang ditolak untuk sesi web (403); pemilik menghapus sendiri di halaman Branches |
| 2026-12-30 11:11 | Peta di dalam permainan disamakan gayanya dengan peta halaman awal (realistis, seperti citra satelit), lalu langsung build Alpha tanpa konfirmasi | Dikerjakan sesi 01LW, cabang `ui-tema` |
| 2026-12-30 11:41 | Tampilan saat bermain ditata supaya intuitif, bertekstur, dan punya ciri khas: tombol bawah (Semua, Warga, Pasukan, Blok, Batal) jadi ikon; ikon makanan diganti yang benar-benar melambangkan makanan; laut dan ombak realistis (bukan garis lurus); warna (shader) lebih natural; tambah burung terbang. Bertahap, bisa dilanjutkan AI lain, langsung di cabang `alpha` yang otomatis membangun | Dikerjakan sesi 01LW, rencana di `PROGRES.md` |
| 2026-12-30 | Desain tahap 2 oke. Mode mendatar saat bermain: bar atas memenuhi layar padahal kiri dan kanan kosong; tata ulang | Dikerjakan (sesi 01Hj, cabang `alpha`) |
| 2026-12-30 | Bug: beberapa kapal perang (mis. 4) menyerang satu kapal musuh, geraknya maju mundur (pemilik mengirim video) | Antre sesudah bar atas |
| 2026-12-30 | Api obor terlalu terang; kurangi kecerahan, nyala harus realistis sesuai fisika | Antre sesudah bug kapal |
| 2026-12-30 19:59 | Mode mendatar: kecepatan dan tombol menu di kanan bawah; sumber daya (kiri) dan kartu jam (kanan) berpasangan tepat di tengah atas; lama bermain di bawah tombol Peta; rapikan. Langsung push ke Alpha, lalu lanjut bug kapal dan api obor tanpa konfirmasi | Dikerjakan sesi 01Hj, cabang `alpha` |
| 2026-12-31 04:16 | Lanjutkan sisa pekerjaan (tahap 3 tampilan saat bermain) dan push ke `alpha`. Lagu menu sudah selesai (2026-12-30 23:10) | Dikerjakan sesi 01LW, cabang `alpha` |
| 2026-12-31 10:18 | Kapal masih berperilaku salah (video: 6 jung perang berdempetan dan saling silang saat diperintah di dekat pantai) | Dikerjakan sesi 01Hj di atas `alpha` terbaru |
| 2026-12-31 10:41 | Kapal sudah oke. Tombol Semua, Warga, Pasukan, Blok, Batal selalu di tengah bawah (tegak dan mendatar); tombol bangunan atau aksi muncul di atasnya | Dikerjakan sesi 01Hj, cabang `alpha` |
| 2026-12-31 11:10 | (1) Mode mendatar: tombol Semua..Batal di kiri. (2) Tingkat Sangat Mudah (lawan baru menyerang menit ke-25) dan Brutal (sangat agresif, serangan dan pertahanan efisien). (3) Ketuk sumber daya: menempatkan warga menganggur atau yang sudah bekerja. (4) Pengumpul yang disuruh membangun lanjut ke bangunan lain, lalu kembali mengumpulkan. (5) Sikap pasukan: sangat agresif, agresif unit, agresif bangunan, netral, defensif, sangat defensif; untuk unit terpilih dan bawaan barak. Buat kerangka dulu, kerjakan dari yang termudah, catat agar bisa diambil alih | Diambil alih sesi 01LW (11:30), rencana di `PROGRES.md` |
| 2026-12-31 15:58 | Tambah sikap pasukan "agresif bertahan" (nama disarankan AI: **Siaga bersama**): satu unit mendeteksi musuh, unit lain ikut menyerang, selesai menyerang semuanya kembali ke posisi awal | Dikerjakan sesi 01LW di cabang `alpha` |
| 2026-12-31 17:13 | Mode mendatar: tombol memilih bangunan dibuat seperti tombol sikap (satu baris di bawah), bisa digeser (swipe), dengan tombol gulir di ujung kiri dan kanan karena menu bangunan akan bertambah. Seterusnya, di proyek mana pun: tiap permintaan baru dicatat di daftar permintaan dan progres diperbarui supaya sesi lain bisa melanjutkan | Dikerjakan sesi 01Hj, cabang `alpha` |
| 2026-12-31 21:00 | (Mode tegak) (1) tombol warga menganggur pindah ke deret bawah di sebelah tombol Batal, semua tombol bawah di tengah; (2) tombol bangunan satu baris saja, dengan panah geser dan bisa di-swipe seperti mode mendatar; (3) berikutnya: kabut wilayah belum dijelajahi (hitam di tempat jauh, tipis di dekat). Bertahap, langsung push ke `alpha` tanpa konfirmasi | Dikerjakan sesi 01Hj, rencana di `PROGRES.md` |
| 2026-12-31 21:04 | Cek sesi AI lain yang sedang mengerjakan atau terhenti karena token habis, lalu ambil alih | Sesi 01LW mengambil alih butir kabut wilayah dari 01Hj |
| 2027-01-01 02:36 | Pilih lisensi game: boleh disebarluaskan dan dimodifikasi, wajib menyertakan kode sumber, tidak boleh dikomersialkan | Usul sesi 01Hj: PolyForm Noncommercial 1.0.0 ditambah syarat wajib sumber (kode) dan CC BY-NC-SA 4.0 (gambar, suara). Pemilik 02:42: hak cipta atas nama Bhinneka45, simpan sebagai draf saja. Draf di `draf/`, belum berlaku |
| 2027-01-01 02:46 | Kampung merdeka yang bisa dijadikan vasal (memberi peti, bisa direbut, bertahan seadanya, punya prasarana kecil, jalan dibangun saat jadi vasal dan rusak saat lepas); pedagang dilatih di pasar (darat dan kapal) ke vasal; kapal dagang asing (Arab, India, Cina, dan lainnya) bersandar di pantai atau dermaga, pedagangnya ke pasar memberi emas, membeli pasokan, atau singgah. Buat rencana dulu, kerjakan bertahap | Rencana di `RANCANGAN.md` bagian "Vasal dan dagang", daftar kerja di `PROGRES.md` |
| 2027-01-01 08:53 | Lanjut tahap 2 vasal: penjaga, menjadi vasal (upeti atau takluk), peti harian, direbut lawan | Dikerjakan sesi 01Hj di `alpha` |
| 2027-01-01 08:53 | Lanjut tahap 2 vasal: penjaga, menjadi vasal (upeti atau takluk), peti harian, direbut lawan | Dikerjakan sesi 01Hj di `alpha` |
| 2027-01-01 09:15 | Lanjut tahap 3 vasal: jalan ke vasal, rusak bila lepas | Dikerjakan sesi 01Hj di `alpha` |
| 2027-01-01 09:29 | Kapal dagang asing tidak hanya ke kerajaan pemain: juga ke kerajaan lawan dan ke kampung-kampung | Dicatat untuk tahap 5 vasal, belum dikerjakan |
| 2027-01-01 09:30 | Lanjut tahap yang belum dikerjakan (tahap 4 vasal: pedagang pasar, kapal dagang sendiri, dermaga kampung) | Dikerjakan sesi 01Hj di `alpha` |
| 2027-01-01 09:52 | Cek pekerjaan yang terhenti karena AI lain limit | Tahap 4 vasal diambil alih sesi 01LW |
| 2027-01-01 10:07 | Pedagang dan kapal dagang ke vasal tidak menempati jatah penduduk (rumah) | Sudah begitu sejak tahap 4; ditambah uji dan keterangan di Cara bermain |
| 2027-01-01 10:07 | Maksimal 1 pedagang per daerah vasal | Selesai di `alpha`; berlaku juga untuk kapal dagang, menggantikan batas 4 |
| 2027-01-01 10:25 | Lanjut tahap 5 vasal (kapal dagang asing) | Dikerjakan sesi 01LW di `alpha` |
| 2027-01-01 10:25 | Satu unit baru untuk menjelajah peta, pandai bersembunyi (masih bisa ketahuan dan dibunuh, hanya lebih sulit) | Dikerjakan sesi 01LW sesudah tahap 5: pengintai jalan kaki (Telik Sandi) |
| 2027-01-01 14:27 | Hapus cabang cadangan `vasal-01Hj` (tahap 4 versi sesi 01Hj) | Salinan lokal dihapus; penghapusan di GitHub ditolak (403), menunggu pemilik menghapusnya |
| 2027-01-01 14:30 | Revisi vasal: (1) nama "kampung" jadi "wilayah vasal"; (2) desain unik tiap wilayah; (3) penjaga punya bar HP masing-masing dan bisa dikunci untuk diserang; (4) ada warga, perempuan, dan anak-anak; (5) tanpa menara jaga; (6) jalan dikerjakan warga yang tampak, tidak muncul tiba-tiba; (7) selama jadi vasal tidak ada kabut (hitam maupun tipis) di wilayahnya | Dikerjakan sesi 01Hj di `alpha` |
| 2027-01-01 15:30 | Nama satuan pengintai diganti dari "Telik Sandi" jadi "Telik" | Dikerjakan sesi 01LW di `alpha` |
| 2027-01-01 15:50 | Telik punya bangunan sendiri (semacam markas intelijen), berisi juga satuan lain yang melengkapinya | Disetujui 15:52: Balai Sandi, Telik, Jagabaya, Penyusup |
| 2027-01-01 15:52 | Penyusup membakar bangunan (ada animasi terbakar); Jagabaya dan petugas penjaga kerajaan bisa memadamkan api; tukang kerajaan bisa memperbaiki bangunan rusak | Tahap 2, belum |
| 2027-01-02 01:35 | Perbaiki build `alpha` yang gagal dan selesaikan Balai Sandi (AI sebelumnya kehabisan token) | Dikerjakan sesi 01LW |
| 2027-01-02 | (01.48) Token sesi Balai Sandi habis: sesi 01Hj menyelesaikan bagiannya saja. Tiap wilayah vasal juga menampilkan nama lokasinya; di lokasi wilayahnya saja, tidak perlu di peta | Selesai, di `alpha`; belum dicoba di HP |
| 2027-01-02 10:45 | Lanjutkan tahap 6 vasal dan komputer memakai Penyusup | Dikerjakan sesi 01LW |
| 2027-01-02 10:45 | Tombol jelajah otomatis untuk unit yang dipilih (pasukan maupun warga): berjalan sendiri keliling peta | Dikerjakan sesi 01LW sesudah tahap 6 |
| 2027-01-02 11:09 | Revisi Balai Sandi: harga sedikit di atas rumah; Telik sejak Wanua; Jagabaya otomatis berpatroli di sekitar kota (tetap bisa diperintah), lebih cepat menemukan Penyusup dan Telik, dan mendahulukan membunuh atau membongkar mereka | Dikerjakan sesi 01LW |
| 2027-01-02 11:22 | Jagabaya membawa obor saat meronda malam; kentongan khusus saat melihat Penyusup, Telik, atau pasukan musuh, masing-masing berbeda dan berbeda dari kentongan lain | Dikerjakan sesi 01Hj, selesai di `alpha` |
| 2027-01-02 11:48 | Lanjutkan pekerjaan sesi lain yang belum selesai (obor dan kentongan Jagabaya) | Selesai, di `alpha` (3f9145c4); belum dicoba di HP |
