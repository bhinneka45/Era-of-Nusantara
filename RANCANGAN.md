# Rancangan fitur: dari Age of Empires II, dengan rasa Nusantara

Permintaan pemilik 2026-12-26 23:39 WIB: apa saja dari Age of Empires II (AoE II) yang bisa diadaptasi dan belum ada padanannya di game, ditambah improvisasi Claude. Pemilik pribadi lebih suka Red Alert 2 dan Yuri's Revenge (RA2), jadi beberapa ide mengambil rasanya.

**Status: tahap 17 dan 18 selesai dan sudah dicoba. Pada 2026-12-27 11:45 pemilik memberi arah baru: seluruh Nusantara dengan banyak kerajaan, kapal, dan multiplayer; mode kampanye/kisah ditunda.** Tahap 19-21 di bawah adalah arah baru itu; usulan lama sesudahnya diberi nomor ulang. Tanda ★ = improvisasi, bukan dari AoE II. Angka hanya nilai awal.

## Keadaan sekarang (dicek di kode, build 202)

Sudah ada padanannya, jadi tidak diusulkan lagi: empat sumber daya, zaman, ladang, rumah dan batas penduduk, barak, perbaikan bangunan, lawan komputer bertingkat, minimap, simpan game, cheat.

Yang paling terasa kurang:
1. Satuan tempur hanya **satu jenis** (prajurit), jadi perang ditentukan jumlah, bukan pilihan.
2. Sriwijaya dan Melayu **berbeda rupa dan musik saja**; semua angkanya sama.
3. Naik zaman hanya menambah angka; tidak membuka satuan atau bangunan baru.
4. Dua ibu kota berjarak sekitar 50 petak di tenggara peta 180 x 180. **Dua pertiga Sumatera di utara tidak punya alasan untuk didatangi.**
5. Prajurit yang sedang berjalan tidak meladeni lawan, dan yang terluka **tidak pernah pulih** (kecuali sedikit saat naik zaman).
6. Seluruh peta dan lawan selalu terlihat; tidak ada pengintaian.
7. Hanya satu cara menang (merobohkan candi) dan layar akhirnya hanya menampilkan lama bermain.

## Tahap 17: pasukan dan komando
Didahulukan karena menara, gajah, pusaka, dan kisah semuanya bergantung padanya.

| Dari AoE II | Di game ini |
|---|---|
| Satuan saling mengalahkan | **Prajurit** (tombak dan perisai) mengalahkan **Pemanah**, Pemanah mengalahkan **Pendekar** (pedang, tanpa perisai), Pendekar mengalahkan Prajurit. **Gajah perang** kuat melawan kerumunan dan bangunan, tetapi lemah terhadap tombak Prajurit |
| Zaman membuka satuan baru | Kedatuan: Pemanah, Pendekar, dan Bengkel. Kemaharajaan: Gajah |
| Pandai besi | **Bengkel pandai besi**: bilah, perisai, perkakas; masing-masing dua tingkat |
| Titik kumpul | Ketuk barak atau candi, tekan **Kumpul**, lalu ketuk tanah, pohon, atau tambang: yang baru dilatih langsung ke sana dan bekerja |
| Kelompok pasukan | Tombol **Regu 1, 2, 3**: tahan untuk menyimpan, ketuk untuk memilih |
| Serang sambil jalan | Prajurit yang dikirim ke tanah kosong melawan musuh yang ditemui |
| Tombol warga menganggur | Tombol dengan jumlahnya; ketuk untuk melompat ke warga berikutnya. Tombol "Semua" dipisah: warga atau pasukan (sekarang tercampur) |

- ★ **Pangkat** (rasa RA2): prajurit yang mengalahkan 3 lawan menjadi *Hulubalang*, 7 lawan menjadi *Senapati*. Lebih kuat, bertanda emas di atas kepalanya, dan Senapati pulih sendiri. Pasukan lama jadi berharga, tidak asal dikorbankan.
- Prajurit pulih pelan di dekat candi atau istana.
- Dibagi dua: **17a** kendali, pulih, pangkat (hampir tanpa gambar baru); **17b** Pemanah, Pendekar, Gajah, bengkel.

## Tahap 18: pertahanan kota

| Dari AoE II | Di game ini |
|---|---|
| Menara | **Menara jaga** kayu yang memanah; lebih jauh bila diisi orang |
| Tembok dan gerbang | **Pagar kayu** lalu **benteng bata**, ditarik dengan jari dari titik ke titik; gerbang terbuka sendiri untuk kawan dan jalan tetap tersambung |
| Lonceng kota dan berlindung | ★ **Kentongan**: satu ketukan, semua warga, perempuan, dan anak masuk candi, istana, rumah, atau menara; ketuk lagi dan semua kembali ke pekerjaan semula |
| Biksu menyembuhkan | **Balai tabib**: menyembuhkan yang mendekat |

## Tahap 19: seluruh Nusantara (dipilih pemilik 2026-12-27, selesai di PR #5)
Satu peta berisi semua pulau besar dan sedang. Ukuran pulau **simbolis**: Jawa, Bali, dan pulau-pulau di Nusa Tenggara dan Maluku diperbesar supaya setiap kerajaan muat membangun kota; letak dan arahnya tetap menurut sejarah.

- Pemain memilih mode, kerajaan mana saja yang ikut, kerajaan sendiri, dan tingkat tiap bot. Tanah kerajaan yang tidak ikut dibiarkan kosong.
- Tiap kerajaan punya bangunan pusat, istana, rumah, pakaian, dan satu **kelebihan** sendiri.
- Kerajaan kalah saat bangunan pusatnya roboh; yang terakhir berdiri menang.

## Tahap 20: kapal (dipilih pemilik 2026-12-27, dibuat di cabang `claude/project-thread-5zhizx`)
Dermaga, perahu nelayan, jung pengangkut, lancaran, jung perang bercetbang, jalur laut, pendaratan, dan komputer yang berlayar. Semua kerajaan bisa saling mendatangi. Angkanya ada di README, bagian "Kapal".

Belum dibuat, untuk dipilih nanti: ★ **cukai selat** (dermaga di selat sempit memungut emas dari kapal yang lewat), dan padewakang Gowa (kora-kora Ternate sudah dibuat di tahap 21).

## Tahap 21: satuan khas (dipilih pemilik 2026-12-27)
Satu satuan khas tiap kerajaan, dilatih sejak zaman Kedatuan. Golongan menentukan untung-ruginya melawan satuan lain. Nama yang bertanda † dan **semua kemampuannya** adalah rekaan untuk permainan; yang lain dicari dasarnya lebih dulu.

| Kerajaan | Satuan | Golongan | Kemampuan | Dasar |
|---|---|---|---|---|
| Samudera Pasai | Pengawal Bandar † | prajurit | Tiap lawan bersenjata yang dikalahkan memberi 12 emas | Bandar lada dengan dirham emas |
| Melayu | Pengawal Batanghari † | prajurit | Di dekat bangunan sendiri kerusakan yang diterima berkurang 35% | Kota-kota di sepanjang Batanghari |
| Sriwijaya | Puhawang | pemanah | Melempar lembing; berenang secepat berjalan; lembingnya tidak tertahan lambung kapal | *Puhāwaŋ* (nakhoda) disebut di Prasasti Telaga Batu |
| Pajajaran | Prajurit Kujang † | pendekar | Tebasan pada lawan yang belum terluka dua kali lebih kuat | Kujang disebut di naskah Sanghyang Siksakandang Karesian |
| Mataram Kuno | Penggada | prajurit | Ayunan gadanya juga mengenai lawan di sebelah sasarannya | Arca Dwarapala bergada dan relief Prambanan |
| Majapahit | Bhayangkara | prajurit | Kawan di dekatnya menerima kerusakan 15% lebih sedikit | Pasukan pengawal raja yang dipimpin Gajah Mada muda (*Pararaton*) |
| Bali | Dulang Mangap | pendekar | Makin terluka, serangannya makin kuat, sampai 50% | Pasukan pengawal Dalem Waturenggong di Gelgel, disebut berkekuatan 1.800 orang |
| Selaparang | Pepadu | pendekar | Tiap pukulan jarak dekat yang ketiga ditangkis | Petarung peresean Sasak: rotan dan perisai kulit |
| Bima | Penunggang Jara | pendekar | Berkuda; sesudah berlari jauh, terjangan pertamanya dua kali lebih kuat | Kuda (*jara*) Bima |
| Umalulu | Penunggang Lembing | pemanah | Berkuda dan melempar lembing: penyerang jarak jauh tercepat | Kuda Sumba; adu lembing berkuda (pasola) berasal dari barat Sumba |
| Larantuka | Peledang | lancaran | Tempuling bertali: kapal yang kena melambat separuh | Perahu pemburu paus orang Lamaholot, berlayar anyaman pandan |
| Wehali | Meo | pendekar | Lawan di dekatnya menyerang 15% lebih lemah | Gelar pendekar perang di Timor |
| Tanjungpura | Penyumpit | pemanah | Damak beracun: sasarannya terus terluka beberapa saat | Sumpit Kalimantan |
| Negara Dipa | Pendobrak Ulin † | gajah | Regu pembawa balok ulin: merobohkan bangunan mulai Kedatuan, tahan panah, lemah melawan orang | Kayu ulin Kalimantan |
| Kutai | Prajurit Mandau † | prajurit | Mengalahkan lawan bersenjata memulihkan seperempat nyawanya | Mandau dan perisai kalawit; dari masa sesudah Mulawarman |
| Gowa | Tubarani | pendekar | Baju rantai: anak panah 45% lebih ringan | *Tubarani* = orang berani; sumpahnya (*angngaru*) di hadapan raja |
| Luwu | Panre Bessi | prajurit | Kawan di dekatnya menyerang 12% lebih kuat | Pandai besi Luwu dan besi berpamornya |
| Ternate | Kora-kora | lancaran | Kapal perang dayung yang juga mengangkut 6 orang | Kora-kora kesultanan di Maluku |
| Jailolo | Kapita † | pendekar | Selama terus bertarung, serangannya makin cepat, sampai 50% | Tari perang cakalele: parang dan salawaku |
| Sahulau | Pemburu Alifuru † | pendekar | Di dalam hutan kerusakan yang diterima berkurang 40% dan pulih sendiri | Orang Alifuru di pedalaman Seram |
| Onin | Pemburu Kasuari † | pemanah | Panahnya 60% lebih kuat pada lawan yang nyawanya tinggal separuh | Pemburu di Semenanjung Onin |

## Usulan: kampung, pasar, dan pusaka
Memberi alasan keluar kota dan menghidupkan utara Sumatera.

- ★ **Kampung merdeka** (gabungan dagang AoE II dan kilang minyak RA2 yang bisa direbut): kampung netral yang memberi hasil terus-menerus kepada yang memegangnya. Direbut dengan menempatkan pasukan di sana, atau **dirangkul dengan upeti** tanpa perang. Letaknya sudah dicek bisa dicapai lewat darat:

| Kampung | Hasil | Jarak dari Sriwijaya / Melayu |
|---|---|---|
| Pasemah | gajah lebih murah | 24 / 37 petak |
| Bengkulu | makanan | 36 / 28 |
| Muaro Jambi | biksu | 45 / 28 |
| Kerinci | emas | 60 / 16 |
| Lampung | gaharu (emas) | 23 / 65 |
| Muara Takus | pusaka | 94 / 51 |
| Barus | kapur barus (emas terbanyak) | 139 / 95 |

- **Pasar dan pedagang**: tukar sumber daya dengan harga naik turun. Pedagang berjalan ke kampung yang bersahabat dan membawa pulang emas; lebih cepat bila ada jalan, jadi tukang jalan makin berguna.
- **Pusaka** (relik AoE II): tiga pusaka di reruntuhan candi. Dibawa ke candi sendiri, menghasilkan emas; memegang ketiganya selama 5 menit berarti menang.
- ★ **Sumpah setia** (pengganti biksu yang mengubah kubu): dari Prasasti Telaga Batu, tempat air sumpah dialirkan di atas batu lalu diminum. Prajurit lawan yang hampir gugur di dekat biksu bisa menyerah dan bersumpah setia, bukan berpindah kubu begitu saja.

## Usulan: jati diri kerajaan

| | Sriwijaya | Melayu |
|---|---|---|
| Keunggulan | Pedagang membawa 25% lebih banyak; orang berenang dan (nanti) berlayar lebih cepat | Emas ditambang 20% lebih cepat; bangunan bata lebih kuat |
| Satuan khas | **Puhawang**: pelaut bertombak lempar, tidak melambat di sungai | **Pengawal Batanghari**: berperisai besar, kuat menjaga bangunan |
| ★ Tuah candi | **Kutukan Telaga Batu**: lawan di satu daerah melemah 30 detik | **Amuk gajah rimba**: kawanan gajah liar menerjang satu jalur |

★ **Tuah candi** meniru senjata pamungkas RA2: butuh Kemaharajaan, mengisi sekitar 6 menit, dan **hitung mundurnya terlihat kedua pihak**. Bisa dimatikan saat memulai permainan.

Nama dan satuan sengaja dibuat berbeda dari peradaban Malay di AoE II (Karambit Warrior dan Harbor), supaya tetap orisinal.

## Usulan: kabut, malam, dan musim
- **Kabut perang** seperti AoE II: yang belum didatangi gelap, yang sudah ditinggalkan meredup.
- ★ **Malam mengubah perang**: jarak pandang menyusut dan obor meneranginya. Pasukan bisa **memadamkan obor** untuk menyergap, tetapi berjalan lebih lambat.
- ★ **Harimau** berkeliaran di hutan pada malam hari dan mengincar warga yang masih di luar. Rusa bisa diburu dan nelayan mencari ikan di sungai.
- ★ **Musim hujan dan kemarau**: hujan membuat sawah lebih banyak hasilnya tetapi sungai terlalu deras untuk direnangi, jadi jembatan menjadi rebutan.

Dikerjakan sesudah lag zoom out dipastikan beres di HP, karena kabut dan hujan menambah beban gambar.

## Usulan: kisah dan cara menang
**Kisah Nusantara ditunda atas permintaan pemilik (2026-12-27).** Butir lain di bawah tetap usulan.

- **Kisah Nusantara** (kampanye): dipilih dari peta Nusantara yang sekarang baru satu wilayahnya bisa dimainkan. Usulan babak:
  1. *Perjalanan Jaya* (abad ke-7): membawa 1.312 orang (diperkecil) lewat darat dan mendirikan kota, dari Prasasti Kedukan Bukit.
  2. *Air Sumpah*: menumpas datu yang berkhianat, dari Prasasti Telaga Batu.
  3. *Badai dari Seberang* (1025): bertahan dari serbuan Chola ke Palembang.
  4. *Pamalayu* (1275): sebagai Melayu, menghadapi atau merangkul utusan Singhasari.
- **Mahligai Agung** (keajaiban dunia AoE II): bangunan raksasa; bertahan 10 menit setelah berdiri berarti menang.
- **Lindungi Datu** (mode raja AoE II): rajamu turun ke peta sebagai pahlawan yang menyemangati pasukan; bila gugur, kalah.
- **Layar akhir**: grafik kekuatan sepanjang permainan, hasil kumpul, lawan yang dikalahkan, dan gelar.

## Sengaja tidak diambil
- ~~Main bersama lewat internet~~: diminta pemilik 2026-12-27, dikerjakan di cabang `claude/project-thread-x0rmj8`.
- Pohon teknologi panjang: terlalu rumit di layar HP. Tiap bangunan paling banyak empat pilihan.
- Menanam ulang ladang dengan tangan: di sini sudah otomatis, lebih enak.

## Catatan teknis untuk pelaksana
- `Warga.prajurit` (Boolean, dipakai di 36 baris) diganti jenis satuan. Di `Permainan.simpan` nilainya sudah ditulis 0/1, jadi bisa diperluas menjadi kode jenis + 10 x pangkat tanpa menaikkan `VERSI_SIMPAN`. Jenis bangunan baru ditambahkan di akhir enum.
- `Komputer` harus memakai setiap fitur di tahap yang sama. Komputer sekarang melihat semua pasukan pemain; sesudah ada kabut harus diputuskan apakah ia ikut terbatas.
- Satu satuan baru untuk dua kerajaan sekitar 144 gambar jalan dan 192 gambar serang, sekitar 4 MB (ukuran prajurit sekarang), dibuat lewat `tools/buat_gambar.py`.
- Anak panah dan pemulihan dihitung di `inti/` dengan uji. Keseimbangan satuan diperiksa lewat simulasi sebelum diserahkan.

## Sumber
- AoE II: [Wikipedia](https://en.wikipedia.org/wiki/Age_of_Empires_2), [Harbor](https://ageofempires.fandom.com/wiki/Harbor_(Age_of_Empires_II)). RA2: [Wikipedia](https://en.wikipedia.org/wiki/Red_Alert_2), [bangunan yang bisa direbut](https://cncnz.com/games/yuris-revenge/new-tech-buildings/).
- Sejarah: [Kedukan Bukit](https://en.wikipedia.org/wiki/Kedukan_Bukit_inscription), [Telaga Batu](https://en.wikipedia.org/wiki/Telaga_Batu_inscription) (memuat *senāpati*, *puhāvam* atau nakhoda, pembuat senjata, dan pedagang), [Sriwijaya](https://en.wikipedia.org/wiki/Srivijaya) (kapur barus, gaharu, gading, timah, emas; cukai kapal; tambang emas Melayu; serbuan Chola 1025), [Pamalayu](https://en.wikipedia.org/wiki/Pamalayu).
- Satuan khas: [peledang Lamalera](https://en.wikipedia.org/wiki/Paledang) (layar anyaman pandan, tempuling bambu bertali), [kora-kora](https://en.wikipedia.org/wiki/Kora_kora) (cadik berpendayung, panggung prajurit), [pasola](https://en.wikipedia.org/wiki/Pasola) (lembing berkuda, Sumba Barat), [sejarah militer Indonesia](https://en.wikipedia.org/wiki/Military_history_of_Indonesia), Dulang Mangap di [jurnal IPS Mahadewa](https://ojs.mahadewa.ac.id/index.php/socialstudies/article/view/452). Rupa dan warnanya rekaan yang diilhami pakaian dan senjata daerahnya.
- Rekaan, bukan catatan sejarah: Hulubalang sebagai pangkat, gajah perang Sriwijaya, Pengawal Batanghari, amuk gajah, dan pembagian hasil tiap kampung.

## Vasal dan dagang (diminta pemilik 2027-01-01)
Angka di bawah usulan awal, boleh diubah saat diuji. Semua logika di `inti/` (deterministik), perintah lewat `Penyuruh`, keadaan baru ikut `Keadaan` (naikkan `VERSI`), dan tunduk pada kabut wilayah.

**Kampung merdeka** (tidak tumbuh, bukan kerajaan): Pasemah (makanan), Bengkulu (makanan), Muaro Jambi (emas), Kerinci (emas), Lampung (emas), Muara Takus (batu), Barus (emas), ditambah beberapa di Jawa, Kalimantan, Sulawesi, Bali-Nusa Tenggara, dan Maluku supaya tiap kerajaan punya 1-2 di dekatnya. Isi: balai, 3-4 rumah, lumbung, pos jaga; dermaga kecil bila di pantai. Penjaga 4-6 orang, pulih pelan, tidak pernah menyerbu.

**Menjadi vasal:** dirangkul dengan upeti (sekitar 150 emas) tanpa perang, atau ditaklukkan (penjaga habis, lalu pasukan berada di balai). Pihak lain merebutnya dengan cara menaklukkan; penjaga dan menara membela pemiliknya.

**Peti:** tiap pagi satu peti sesuai hasil kampung (sekitar 40 emas, atau 60 kayu/makanan/batu). Hanya 3 vasal pertama memberi penuh, selebihnya separuh, supaya perang tetap penting.

**Jalan:** setelah jadi vasal, jalan dari kota ke kampung bisa dibangun. Lepas vasal: jalannya rusak sedikit demi sedikit.

**Pedagang:** dilatih di pasar, pulang pergi ke vasal, emas menurut jarak (20-60), lebih cepat lewat jalan, bisa dicegat lawan. Kampung di seberang laut: kapal dagang dari dermaga.

**Kapal dagang asing** (netral, tidak bisa diserang pada tahap awal), datang tiap beberapa hari:
| Asal | Kapal | Bawaan |
|---|---|---|
| Arab dan Persia | dhow layar lateen | emas |
| India (Gujarat, Tamil) | kotia | emas, membeli rempah atau makanan |
| Tiongkok | jung bertingkat, layar bilah | emas paling banyak |
| Siam dan Champa | kapal niaga Asia Tenggara | membeli beras, singgah |
| Ryukyu | kapal niaga kecil | emas sedikit |
| Portugis (hanya Zaman Kemaharajaan) | karavel | emas |

Tanpa dermaga kapal merapat di pantai dan memberi sedikit; dengan dermaga bersandar di sana, pedagang berjalan ke pasar (tanpa pasar: ke pusat kota) lalu kembali. Kadang hanya membeli pasokan (makanan/kayu ditukar emas) atau beristirahat.

**Tujuan kapal asing (pemilik 2027-01-01 09:29):** semua kerajaan (pemain maupun lawan) dan juga kampung-kampung, bukan hanya pemain. Emas masuk ke pemilik tempat yang disinggahi; di kampung vasal masuk ke tuannya.
