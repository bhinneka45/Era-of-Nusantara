# Server multiplayer Age of Nusantara

Mengurus daftar room dan meneruskan perintah pemain. Permainannya sendiri dihitung di setiap HP (lockstep), termasuk botnya, jadi server ini ringan: tanpa basis data, tanpa pustaka tambahan, cukup Node 18 ke atas.

| Berkas | Isi |
|---|---|
| `nusantara/index.js` | Pintu masuk: perkenalan, daftar room, batas pesan |
| `nusantara/ruang.js` | Satu room: kursi kerajaan, giliran perintah, bot pengganti, penonton yang menyusul, pembanding keadaan |
| `nusantara/soket.js` | WebSocket |
| `server.js` | Menjalankannya sendirian, untuk uji di komputer |

Uji: `cd server && node --test` (Node 22). Uji bersama kode Kotlin: `ServerTest` di `inti/`, menjalankan `server.js` sungguhan.

## Memasang di server sendiri (Altare)

Server yang dipakai game: `age-of-nusantara.go.tryaltare.ai:28400` (akun pemilik proyek). Versi lama masih menyambung ke server Altare milik yourbestregard.

Pakai **server** dengan templat Node.js, **bukan App Hosting**: App Hosting memberi alamat HTTPS, sedangkan game menyambung dengan `ws://` langsung ke alamat dan port.

1. Di console.altare.gg buat server Node.js (memori 256 MB cukup), lokasi terdekat.
2. Unggah `server.js`, `package.json`, dan folder `nusantara/` ke folder utama.
3. Di Startup isi berkas utama `server.js`, lalu Start. Port diambil dari `SERVER_PORT` atau `PORT`.
4. Salin alamat utama di bagian Network (`IP:port`), lalu buka `http://IP:port/health`: harus memuat `"ok":true`.
5. Ganti `AlamatServer.RESMI` di `inti/src/main/kotlin/id/aon/inti/jaringan/SoketWeb.kt`, rakit ulang game.

Room hanya bisa dimasuki game dengan nomor build yang sama.

### Berdampingan dengan game lain

Program ini hanya memakai alamat `/ws-nusantara`, jadi bisa dipasang di server Node yang sudah ada:

1. Salin folder `nusantara/` ke samping berkas server itu.
2. Tambahkan `const nusantara = require('./nusantara').buat();` (modul ES: `import nusantaraModul from './nusantara/index.js'; const nusantara = nusantaraModul.buat();`, dengan `package.json` berisi `{"type":"commonjs"}` di folder `nusantara/`).
3. Di awal `server.on('upgrade', ...)` tambahkan `if (nusantara.naik(req, socket, head)) return;`
4. Di jawaban `/health` tambahkan `nusantara: nusantara.kesehatan()`, lalu nyalakan ulang.

## Cara kerja singkat

- Pemilik room mengatur tiap kerajaan: boleh dipilih pemain, dimainkan bot, atau tidak ikut. Slot pemain dihitung terpisah, dan yang masuk memilih kerajaannya sendiri.
- Obrolan diteruskan langsung, di luar giliran, jadi tidak memengaruhi permainan. Server mengingat 60 ucapan terakhir selama roomnya ada, lalu membuangnya.
- Tiap 100 ms server menutup satu giliran: semua perintah yang masuk diberi nomor giliran yang sama dan dikirim ke semua orang. Tiap HP menjalankan giliran itu dalam 6 langkah tetap (60 langkah per detik).
- Pemain yang tertinggal lebih dari 4 detik ditunggu; sesudah 20 detik ia dianggap terputus.
- Pemain yang terputus 30 detik digantikan bot, dan mendapat kerajaannya lagi begitu kembali.
- Penonton yang masuk di tengah permainan, dan pemain yang kembali, mendapat potret keadaan dari HP pemain lain, lalu mengejar giliran sesudahnya.
- Tiap 5 detik HP mengirim sidik keadaannya. Yang berbeda dari kebanyakan dimuat ulang dari potret.
- Room hanya bisa dimasuki game dengan nomor build yang sama, karena hitungannya harus sama persis.
- Lalu lintasnya tidak dienkripsi (`ws://`), jadi jangan mengirim kata sandi atau data pribadi lewat sini.
