# Server multiplayer Age of Nusantara

Mengurus daftar room dan meneruskan perintah pemain. Permainannya sendiri dihitung di setiap HP (lockstep), termasuk botnya, jadi server ini ringan: tanpa basis data, tanpa pustaka tambahan, cukup Node 18 ke atas.

| Berkas | Isi |
|---|---|
| `nusantara/index.js` | Pintu masuk: perkenalan, daftar room, batas pesan |
| `nusantara/ruang.js` | Satu room: kursi kerajaan, giliran perintah, bot pengganti, penonton yang menyusul, pembanding keadaan |
| `nusantara/soket.js` | WebSocket |
| `server.js` | Menjalankannya sendirian, untuk uji di komputer |

Uji: `cd server && node --test` (Node 22). Uji bersama kode Kotlin: `ServerTest` di `inti/`, menjalankan `server.js` sungguhan.

## Memasang di server yang sudah ada

Server Altare milik yourbestregard (`azmunaasgameserver.go.tryaltare.ai:38886`) sudah menjalankan game lain (Garis Depan, Karam, Skak, Galasin) dalam satu proses Node. Program ini hanya memakai alamat `/ws-nusantara`, jadi bisa berdampingan:

1. Salin folder `nusantara/` ke samping berkas server yang sudah ada.
2. Di berkas server itu tambahkan `const nusantara = require('./nusantara').buat();`
   (bila memakai modul ES: `import nusantaraModul from './nusantara/index.js'; const nusantara = nusantaraModul.buat();`, dan beri folder `nusantara/` sebuah `package.json` berisi `{"type":"commonjs"}`).
3. Di awal penanganan `server.on('upgrade', (req, socket, head) => { ... })` tambahkan `if (nusantara.naik(req, socket, head)) return;`
4. Di jawaban `/health` tambahkan `nusantara: nusantara.kesehatan()`.
5. Nyalakan ulang server. Room game lain yang sedang berjalan ikut terputus, jadi pilih saat sepi.

Sudah terpasang bila `/health` memuat `"nusantara":{"versi":2,"kursi":32,...}`. `versi` = protokol: 2 menambah slot pemain dan obrolan. Game lama yang memakai protokol 1 (build 234) tetap dilayani, dengan roomnya sendiri.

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
