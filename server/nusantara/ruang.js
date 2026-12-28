'use strict';
// Room dan giliran perintah. Server tidak menjalankan permainannya: ia hanya mengumpulkan perintah
// tiap SELANG milidetik, memberinya nomor giliran, dan meneruskannya ke semua orang di room.
// Setiap HP menghitung permainan yang sama dari giliran yang sama (lockstep), termasuk botnya.

const SELANG = 100;            // lama satu giliran
const LANGKAH = 6;             // langkah permainan per giliran (6 x 1/60 detik)
const KURSI_MAKS = 32;         // lebih longgar dari gamenya, supaya kerajaan baru tidak perlu server baru
const PENONTON_MAKS = 20;
const TERTINGGAL_MAKS = 40;    // pemain yang tertinggal lebih dari ini ditunggu
const MENGEJAR_USAI = 10;
const TUNGGU_MAKS = 20_000;    // sesudah ini yang ditunggu dianggap terputus
const GANTI_BOT = 30_000;      // pemain terputus selama ini digantikan bot
const PERGI_DARI_ROOM = 20_000; // sebelum bermain, yang terputus dikeluarkan
const ROOM_KOSONG = 300_000;   // permainan tanpa seorang pun yang tersambung ditutup
const POTRET_BERKALA = 1200;   // giliran antara dua potret keadaan
const POTRET_SEGAR = 300;      // potret semuda ini langsung dipakai untuk yang menyusul
const POTRET_TUNGGU = 10_000;
const CAP_SELANG = 50;         // giliran antara dua sidik keadaan
const CATATAN_MAKS = 200_000;  // perintah yang disimpan per permainan
const OBROLAN_MAKS = 60;       // ucapan yang diingat untuk yang baru masuk
const UCAPAN_MAKS = 200;       // huruf dalam satu ucapan
const UCAPAN_BERUNTUN = 6;     // sesudah ini harus menunggu JEDA_UCAPAN untuk tiap ucapan
const JEDA_UCAPAN = 1500;

const bilangan = (v, a, b) => Number.isInteger(v) && v >= a && v <= b;

/** Satu baris tanpa huruf kendali, paling panjang [maks]; [bawaan] bila kosong. */
const rapikan = (v, maks, bawaan) => {
  const s = String(v ?? '').replace(/[\p{C}\s]+/gu, ' ').trim();
  return [...s].slice(0, maks).join('') || bawaan;
};

class Galat extends Error {}

/** Seseorang di dalam room; tetap ada selama sambungannya putus sebentar. */
class Anggota {
  constructor(id, nama, klien, kunci = '') {
    this.id = id;
    this.kunci = kunci;
    this.nama = nama;
    this.klien = klien;
    this.peran = 'pemain';
    this.siap = false;
    this.putus = 0;
    this.jatahUcapan = UCAPAN_BERUNTUN;
    this.ucapanTerakhir = 0;
    this.awal();
  }

  /** Keadaan yang hanya berlaku selama satu permainan. */
  awal() {
    this.pihak = -1;
    this.sesi = 0;          // bertambah tiap kali memulai dari potret baru
    this.maju = 0;          // giliran terakhir yang sudah dijalankan HP-nya
    this.menyusul = false;  // menunggu potret, belum menerima giliran
    this.mengejar = false;  // sudah punya potret, masih mengejar giliran terbaru
    this.digantikan = false;
    this.usai = null;
  }

  get hadir() { return this.klien !== null; }
  kirim(p) { this.klien?.kirim(p); }
}

class Ruang {
  /**
   * [alat]: { kini(), acak(n), berubah(), lepas(anggota), catat(teks) }.
   * [slot] = paling banyak berapa pemain; tiap pemain memilih kerajaannya sendiri di antara yang
   * dibuka pemilik room. null = room dari game lama (protokol 1): slotnya sebanyak kerajaan yang
   * dibuka, dan yang masuk langsung mendapat kerajaan.
   */
  constructor(kode, nama, versi, kursi, alat, slot = null) {
    this.kode = kode;
    this.nama = nama;
    this.versi = versi;
    this.alat = alat;
    this.batas = slot;
    this.obrolan = [];
    this.nomorUcapan = 0;
    this.ditolak = new Set();
    this.anggota = [];
    this.tuan = null;
    this.status = 'menunggu';
    this.kosongSejak = 0;
    this.pasangKursi(kursi);
  }

  // ---- Persiapan ----

  static periksaKursi(daftar, palingSedikit = 2) {
    if (!Array.isArray(daftar) || daftar.length < palingSedikit) throw new Galat(`Pilih paling sedikit ${palingSedikit} kerajaan`);
    if (daftar.length > KURSI_MAKS) throw new Galat(`Paling banyak ${KURSI_MAKS} kerajaan`);
    const kode = new Set();
    return daftar.map((k) => {
      if (typeof k?.kerajaan !== 'string' || !/^[a-z0-9_]{1,32}$/.test(k.kerajaan) || kode.has(k.kerajaan)) throw new Galat('Susunan kerajaan tidak sah');
      kode.add(k.kerajaan);
      return { kerajaan: k.kerajaan, bot: k.bot === true, tingkat: bilangan(k.tingkat, 0, 9) ? k.tingkat : 0, orang: null };
    });
  }

  pasangKursi(daftar) {
    const lama = this.kursi ?? [];
    this.kursi = Ruang.periksaKursi(daftar, this.batas === null ? 2 : 0);
    const berdiri = [];
    for (const k of lama) {
      if (!k.orang) continue;
      const tetap = this.kursi.find((b) => b.kerajaan === k.kerajaan && !b.bot);
      if (tetap) tetap.orang = k.orang;
      else berdiri.push(k.orang);
    }
    for (const a of berdiri) {
      a.siap = false;
      this.dudukkan(a);
    }
  }

  /** Hanya untuk room dari game lama: beri kerajaan pertama yang masih kosong. */
  dudukkan(a) {
    if (this.batas !== null) return;
    const k = this.kursi.find((x) => !x.bot && !x.orang);
    if (k) k.orang = a;
  }

  get pemain() { return this.anggota.filter((a) => a.peran === 'pemain'); }
  get penonton() { return this.anggota.filter((a) => a.peran === 'penonton'); }
  /** Slot pemain yang belum terisi. */
  get slotKosong() {
    if (this.batas !== null) return Math.max(0, this.batas - this.pemain.length);
    return this.kursi.filter((k) => !k.bot && !k.orang).length;
  }

  kursiDari(a) { return this.kursi.find((k) => k.orang === a) ?? null; }

  berdirikan(a) {
    const k = this.kursiDari(a);
    if (k) k.orang = null;
    a.siap = false;
  }

  masuk(a, peran) {
    if (this.ditolak.has(a.kunci)) throw new Galat('Pemilik room mengeluarkanmu dari room ini');
    if (this.status === 'bermain' && peran === 'pemain') throw new Galat('Permainan sudah berjalan. Masuk sebagai penonton');
    this.wajibMuat(peran, 'Slot pemain penuh. Masuk sebagai penonton');
    a.peran = peran;
    if (this.anggota.length) this.umumkan(`${a.nama} masuk sebagai ${peran}`);
    a.kirim({ t: 'riwayat', isi: this.obrolan });
    this.anggota.push(a);
    if (peran === 'pemain') this.dudukkan(a);
    this.tuan ??= a;
    if (this.status === 'bermain') {
      a.awal();
      this.susulkan(a);
    }
    this.kabarkan();
  }

  wajibMuat(peran, penuh) {
    if (peran === 'penonton') {
      if (this.penonton.length >= PENONTON_MAKS) throw new Galat('Penonton sudah penuh');
    } else if (!this.slotKosong) throw new Galat(penuh);
  }

  /** Meninggalkan room untuk seterusnya. */
  keluar(a, kabar = `${a.nama} keluar`) {
    const letak = this.anggota.indexOf(a);
    if (letak < 0) return;
    if (this.status === 'bermain') this.gantikan(a);
    this.anggota.splice(letak, 1);
    this.alat.lepas(a);
    this.berdirikan(a);
    this.umumkan(kabar);
    if (this.tuan === a) this.gantiTuan(this.anggota.find((x) => x.hadir && x.peran === 'pemain') ?? this.anggota.find((x) => x.hadir) ?? this.anggota[0] ?? null);
    if (this.status === 'bermain') this.periksaUsai();
    this.kabarkan();
  }

  gantiTuan(a) {
    if (a === this.tuan) return;
    this.tuan = a;
    if (a) this.umumkan(`${a.nama} sekarang pemilik room`);
  }

  /** Pemilik room mengeluarkan orang bernomor [id]; ia tidak bisa masuk lagi ke room ini. */
  keluarkan(a, id) {
    this.wajibMenunggu();
    this.wajibTuan(a);
    const x = this.anggota.find((y) => y.id === id);
    if (!x || x === a) throw new Galat('Orang itu sudah tidak ada di room');
    this.ditolak.add(x.kunci);
    this.keluar(x, `${x.nama} dikeluarkan pemilik room`);
    return x;
  }

  /** Tutup room tanpa menunggu siapa pun. */
  bubar() { for (const a of this.anggota.splice(0)) this.alat.lepas(a); }

  get habis() { return this.anggota.length === 0; }

  wajibMenunggu() { if (this.status !== 'menunggu') throw new Galat('Permainan sedang berjalan'); }
  wajibTuan(a) { if (a !== this.tuan) throw new Galat('Hanya pemilik room yang bisa mengatur ini'); }

  gantiPeran(a, peran) {
    this.wajibMenunggu();
    if (a.peran === peran) return;
    this.wajibMuat(peran, 'Slot pemain sudah penuh');
    if (peran === 'pemain') this.dudukkan(a);
    else this.berdirikan(a);
    a.peran = peran;
    a.siap = false;
    this.kabarkan();
  }

  pilihKerajaan(a, kerajaan) {
    this.wajibMenunggu();
    if (a.peran !== 'pemain') throw new Galat('Penonton tidak memilih kerajaan');
    const k = this.kursi.find((x) => x.kerajaan === kerajaan);
    if (!k) throw new Galat('Kerajaan itu tidak dibuka pemilik room');
    if (k.bot || (k.orang && k.orang !== a)) throw new Galat('Kerajaan itu sudah dipakai');
    if (k.orang === a) return;
    this.berdirikan(a);
    k.orang = a;
    this.kabarkan();
  }

  atur(a, kursi) {
    this.wajibMenunggu();
    this.wajibTuan(a);
    this.pasangKursi(kursi);
    this.kabarkan();
  }

  /**
   * Pemilik room mengubah sebagian: [kerajaan] berisi { kerajaan, izin, tingkat } dengan izin
   * 'terbuka' (boleh dipilih pemain), 'bot', atau 'tutup' (tidak ikut); [slot] = banyaknya slot pemain.
   * Yang tidak disebut tidak berubah, jadi dua ubahan yang hampir bersamaan tidak saling menghapus.
   */
  ubah(a, kerajaan, slot) {
    this.wajibMenunggu();
    this.wajibTuan(a);
    if (slot !== undefined) {
      if (!bilangan(slot, 1, KURSI_MAKS)) throw new Galat('Banyaknya slot pemain tidak sah');
      if (slot < this.pemain.length) throw new Galat(`Sudah ada ${this.pemain.length} pemain di room`);
      this.batas = slot;
    }
    if (kerajaan !== undefined) {
      if (!Array.isArray(kerajaan) || kerajaan.length > KURSI_MAKS) throw new Galat('Susunan kerajaan tidak sah');
      const baru = new Map(this.kursi.map((k) => [k.kerajaan, k]));
      for (const u of kerajaan) {
        if (u?.izin === 'tutup') baru.delete(u.kerajaan);
        else baru.set(u?.kerajaan, { kerajaan: u?.kerajaan, bot: u?.izin === 'bot', tingkat: u?.tingkat });
      }
      this.pasangKursi([...baru.values()]);
    }
    this.kabarkan();
  }

  siapkan(a, siap) {
    this.wajibMenunggu();
    if (siap && !this.kursiDari(a)) throw new Galat('Pilih kerajaan dulu');
    a.siap = siap;
    this.kabarkan();
  }

  // ---- Permainan ----

  mulai(a) {
    this.wajibMenunggu();
    this.wajibTuan(a);
    if (a.peran === 'pemain' && !this.kursiDari(a)) throw new Galat('Pilih kerajaanmu dulu');
    const kursi = this.kursi.filter((k) => k.bot || k.orang?.hadir);
    if (!kursi.some((k) => k.orang)) throw new Galat('Belum ada pemain yang memilih kerajaan');
    if (kursi.length < 2) throw new Galat('Perlu lawan: tunggu pemain lain atau tambahkan bot');
    const belum = this.anggota.filter((x) => x.hadir && x.peran === 'pemain' && x !== a && !x.siap);
    if (belum.length) throw new Galat(`Menunggu siap: ${belum.map((x) => x.nama).join(', ')}`);
    this.status = 'bermain';
    this.benih = this.alat.acak(0x7fffffff);
    this.peserta = kursi.map((k) => ({ kerajaan: k.kerajaan, bot: k.bot, tingkat: k.tingkat, nama: k.orang ? k.orang.nama : '' }));
    this.n = 0;
    this.berikut = this.alat.kini() + SELANG;
    this.catatan = [];
    this.antre = [];
    this.antreKendali = [];
    this.potret = null;
    this.permintaan = null;
    this.cap = new Map();
    this.capBenar = new Map();
    this.menungguSejak = 0;
    this.kosongSejak = 0;
    for (const x of this.anggota) {
      x.awal();
      x.pihak = kursi.findIndex((k) => k.orang === x);
      this.antarkan(x);
    }
    this.kabarkan();
  }

  perintah(a, isi) {
    if (this.status !== 'bermain' || a.pihak < 0 || a.menyusul) return;
    if (this.catatan.length < CATATAN_MAKS) this.antre.push([a.pihak, isi]);
  }

  /** Kendali kerajaan pindah ke bot atau kembali ke pemainnya, di giliran yang sama bagi semua. */
  kendalikan(a, bot) {
    if (a.pihak < 0 || a.digantikan === bot) return;
    a.digantikan = bot;
    this.antreKendali.push([a.pihak, bot]);
  }

  gantikan(a) { this.kendalikan(a, true); }

  /** Yang membuat giliran berhenti menunggu. */
  tertinggal() {
    return this.anggota.filter((a) => a.hadir && a.pihak >= 0 && !a.menyusul && !a.mengejar && this.n - a.maju >= TERTINGGAL_MAKS);
  }

  detak(kini) {
    if (this.status !== 'bermain') {
      for (const a of [...this.anggota]) if (!a.hadir && kini - a.putus > PERGI_DARI_ROOM) this.keluar(a);
      return;
    }
    if (!this.anggota.some((a) => a.hadir)) {
      this.kosongSejak ||= kini;
      this.berikut = kini + SELANG;
      if (kini - this.kosongSejak > ROOM_KOSONG) this.bubar();
      return;
    }
    if (this.kosongSejak) {
      // Selama tidak ada siapa pun, waktunya tidak dihitung.
      for (const a of this.anggota) if (!a.hadir) a.putus += kini - this.kosongSejak;
      this.kosongSejak = 0;
    }
    for (const a of this.anggota) if (!a.hadir && kini - a.putus > GANTI_BOT) this.gantikan(a);
    if (this.permintaan && kini > this.permintaan.batas) this.gagalPotret();
    const lambat = this.tertinggal();
    if (lambat.length) {
      if (!this.menungguSejak) {
        this.menungguSejak = kini;
        this.siarkan({ t: 'tunggu', siapa: lambat.map((a) => a.nama) });
      } else if (kini - this.menungguSejak > TUNGGU_MAKS) for (const a of lambat) a.klien.tutup();
      this.berikut = kini + SELANG;
      return;
    }
    if (this.menungguSejak) {
      this.menungguSejak = 0;
      this.siarkan({ t: 'lanjut' });
    }
    // Pewaktu yang terlambat dikejar, tetapi tidak sampai membanjiri.
    if (kini - this.berikut > SELANG * 10) this.berikut = kini;
    while (this.status === 'bermain' && kini >= this.berikut) {
      this.berikut += SELANG;
      this.giliran();
    }
  }

  giliran() {
    const n = ++this.n;
    const pesan = { t: 'g', n };
    if (this.antre.length) pesan.p = this.antre;
    if (this.antreKendali.length) pesan.k = this.antreKendali;
    if (pesan.p || pesan.k) this.catatan.push([n, this.antre, this.antreKendali]);
    this.antre = [];
    this.antreKendali = [];
    this.siarkan(pesan);
    if (n % POTRET_BERKALA === 0 && !this.permintaan) this.mintaPotret();
  }

  /** Ke semua yang mengikuti permainan; yang menunggu potret mendapatkannya sekaligus nanti. */
  siarkan(pesan) {
    for (const a of this.anggota) if (!a.menyusul) a.kirim(pesan);
  }

  // ---- Menyusul: potret keadaan dari salah satu HP, lalu giliran sesudahnya ----

  susulkan(a) {
    a.menyusul = true;
    // Permainan yang baru mulai cukup dihitung dari awal.
    if (this.n - (this.potret?.n ?? 0) < POTRET_SEGAR) this.antarkan(a);
    else if (!this.permintaan) this.mintaPotret();
  }

  mintaPotret(hindari = []) {
    const calon = this.anggota.filter((a) => a.hadir && !a.menyusul && !a.mengejar && !hindari.includes(a));
    // Pemain yang paling sedikit tertinggal didahulukan.
    calon.sort((a, b) => (b.pihak >= 0) - (a.pihak >= 0) || b.maju - a.maju);
    if (!calon.length) {
      this.permintaan = null;
      this.lepaskanPenyusul();
      return;
    }
    this.permintaan = { dari: calon[0], batas: this.alat.kini() + POTRET_TUNGGU, hindari: [...hindari, calon[0]] };
    calon[0].kirim({ t: 'minta_potret' });
  }

  gagalPotret() { this.mintaPotret(this.permintaan.hindari); }

  terimaPotret(a, n, sesi, data) {
    if (this.status !== 'bermain' || this.permintaan?.dari !== a || sesi !== a.sesi || !bilangan(n, 1, this.n)) return;
    this.potret = { n, data, dari: a };
    this.permintaan = null;
    this.lepaskanPenyusul();
  }

  lepaskanPenyusul() { for (const a of this.anggota) if (a.hadir && a.menyusul) this.antarkan(a); }

  /** Kirim keadaan awal permainan, potretnya bila ada, dan semua giliran sesudah potret itu. */
  antarkan(a) {
    const p = this.potret;
    a.sesi++;
    a.menyusul = false;
    a.maju = p ? p.n : 0;
    a.mengejar = this.n - a.maju > MENGEJAR_USAI;
    a.kirim({
      t: 'mulai', s: a.sesi, benih: this.benih, peserta: this.peserta, saya: a.pihak,
      selang: SELANG, langkah: LANGKAH, cap: CAP_SELANG, potret: p ? p.n : 0,
    });
    if (p) {
      const kepala = Buffer.alloc(8);
      kepala.writeUInt32BE(p.n, 0);
      kepala.writeUInt32BE(a.sesi, 4);
      a.klien?.kirimBiner(Buffer.concat([kepala, p.data]));
    }
    a.kirim({ t: 'susul', n: this.n, isi: this.catatan.filter((c) => c[0] > a.maju) });
  }

  terimaMaju(a, n, sesi) {
    if (this.status !== 'bermain' || sesi !== a.sesi || !bilangan(n, a.maju, this.n)) return;
    a.maju = n;
    if (this.n - n <= MENGEJAR_USAI) a.mengejar = false;
  }

  /** Sidik keadaan dari tiap HP dibandingkan; yang berbeda dari kebanyakan dimuat ulang dari potret. */
  terimaCap(a, n, sesi, cap) {
    if (this.status !== 'bermain' || a.menyusul || sesi !== a.sesi || !bilangan(n, 1, this.n) || n % CAP_SELANG) return;
    const benar = this.capBenar.get(n);
    if (benar !== undefined) {
      if (cap !== benar) this.betulkan(a, n);
      return;
    }
    if (!this.cap.has(n)) this.cap.set(n, new Map());
    const isi = this.cap.get(n);
    isi.set(a, cap);
    const ditunggu = this.anggota.filter((x) => x.hadir && x.pihak >= 0 && !x.menyusul && !x.mengejar && !isi.has(x));
    if (ditunggu.length) return;
    const suara = new Map();
    for (const [x, c] of isi) {
      if (x.pihak < 0 && this.anggota.some((y) => y.hadir && y.pihak >= 0)) continue;
      suara.set(c, (suara.get(c) ?? 0) + (x === this.tuan ? 1.5 : 1));
    }
    const putusan = [...suara].sort((x, y) => y[1] - x[1])[0]?.[0] ?? cap;
    this.capBenar.set(n, putusan);
    this.cap.delete(n);
    for (const lama of this.capBenar.keys()) if (lama < n - 3000) this.capBenar.delete(lama);
    for (const lama of this.cap.keys()) if (lama < n - 3000) this.cap.delete(lama);
    for (const [x, c] of isi) if (c !== putusan) this.betulkan(x, n);
  }

  betulkan(a, n) {
    if (!a.hadir || a.menyusul || !this.anggota.includes(a)) return;
    this.alat.catat(`selisih di room ${this.kode} giliran ${n}`);
    if (this.potret?.dari === a) this.potret = null;
    a.menyusul = true;
    a.kirim({ t: 'selisih' });
    if (this.permintaan?.dari === a) this.permintaan = null;
    if (!this.permintaan) this.mintaPotret();
  }

  terimaUsai(a, pemenang) {
    if (this.status !== 'bermain' || !bilangan(pemenang, -1, this.peserta.length - 1)) return;
    a.usai = pemenang;
    this.periksaUsai();
  }

  periksaUsai() {
    const penentu = this.anggota.filter((a) => a.hadir && a.pihak >= 0 && !a.menyusul && !a.mengejar);
    const pakai = penentu.length ? penentu : this.anggota.filter((a) => a.hadir);
    if (!pakai.length || pakai.some((a) => a.usai === null)) return;
    this.siarkan({ t: 'tamat', pemenang: pakai[0].usai });
    this.status = 'menunggu';
    this.catatan = this.potret = this.permintaan = this.peserta = null;
    this.cap = this.capBenar = null;
    for (const a of [...this.anggota]) {
      a.awal();
      a.siap = false;
      if (!a.hadir) this.keluar(a);
    }
    this.kabarkan();
  }

  // ---- Obrolan: di luar giliran, jadi tidak pernah memengaruhi permainannya ----

  ucapkan(a, isi) {
    const bersih = rapikan(isi, UCAPAN_MAKS, '');
    if (!bersih) return;
    const kini = this.alat.kini();
    a.jatahUcapan = Math.min(UCAPAN_BERUNTUN, a.jatahUcapan + (kini - a.ucapanTerakhir) / JEDA_UCAPAN);
    a.ucapanTerakhir = kini;
    if (a.jatahUcapan < 1) throw new Galat('Terlalu cepat. Tunggu sebentar sebelum mengirim lagi');
    a.jatahUcapan--;
    this.sebarkan({ dari: a.id, nama: a.nama, penonton: a.peran === 'penonton', kerajaan: this.kursiDari(a)?.kerajaan ?? '', isi: bersih });
  }

  /** Kabar dari room sendiri, mis. siapa yang masuk. */
  umumkan(isi) { this.sebarkan({ dari: 0, nama: '', penonton: false, kerajaan: '', isi }); }

  sebarkan(ucapan) {
    const u = { no: ++this.nomorUcapan, ...ucapan };
    this.obrolan.push(u);
    if (this.obrolan.length > OBROLAN_MAKS) this.obrolan.shift();
    for (const a of this.anggota) a.kirim({ t: 'obrolan', ...u });
  }

  // ---- Sambungan ----

  terputus(a) {
    a.klien = null;
    a.putus = this.alat.kini();
    a.menyusul = false;
    if (this.tuan === a && this.status === 'menunggu') this.gantiTuan(this.anggota.find((x) => x.hadir) ?? a);
    if (this.status === 'bermain') {
      if (this.permintaan?.dari === a) this.gagalPotret();
      this.periksaUsai();
    }
    this.kabarkan();
  }

  tersambungLagi(a, klien) {
    a.klien = klien;
    a.putus = 0;
    a.kirim({ t: 'riwayat', isi: this.obrolan });
    if (this.status === 'bermain') {
      this.kendalikan(a, false);
      a.usai = null;
      this.susulkan(a);
    }
    this.kabarkan();
  }

  // ---- Keterangan ----

  ringkas() {
    return {
      kode: this.kode, nama: this.nama, status: this.status, versi: this.versi, tuan: this.tuan?.nama ?? '',
      kursi: this.kursi.length,
      pemain: this.pemain.length,
      slot: this.pemain.length + this.slotKosong,
      terbuka: this.slotKosong,
      bot: this.kursi.filter((k) => k.bot).length,
      penonton: this.penonton.length,
      menit: this.status === 'bermain' ? Math.floor(this.n * SELANG / 60_000) : 0,
    };
  }

  lengkap() {
    return {
      t: 'ruang', kode: this.kode, nama: this.nama, status: this.status, versi: this.versi, tuan: this.tuan?.id ?? 0,
      slot: this.pemain.length + this.slotKosong,
      kursi: this.kursi.map((k) => ({ kerajaan: k.kerajaan, bot: k.bot, tingkat: k.tingkat, orang: k.orang?.id ?? 0 })),
      orang: this.anggota.map((a) => ({ id: a.id, nama: a.nama, peran: a.peran, siap: a.siap, hadir: a.hadir })),
    };
  }

  kabarkan() {
    const isi = this.lengkap();
    for (const a of this.anggota) a.kirim({ ...isi, saya: a.id });
    this.alat.berubah();
  }
}

module.exports = { Ruang, Anggota, Galat, SELANG, KURSI_MAKS, rapikan };
