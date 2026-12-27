'use strict';
// Multiplayer Age of Nusantara. Bisa dipasang di server HTTP Node yang sudah ada:
//
//   const nusantara = require('./nusantara').buat();
//   server.on('upgrade', (req, soket, awal) => {
//     if (nusantara.naik(req, soket, awal)) return;   // hanya mengambil alamat /ws-nusantara
//     ...
//   });
//   nusantara.kesehatan();                            // { versi, kursi, rooms, online } untuk /health
//   nusantara.tutup();                                // menghentikan pewaktunya
const { randomInt } = require('node:crypto');
const { jabatTangan } = require('./soket.js');
const { Ruang, Anggota, Galat, SELANG, KURSI_MAKS, rapikan } = require('./ruang.js');

const PROTOKOL = 2;
const PROTOKOL_LAMA = 1;       // build 234: tanpa slot pemain dan tanpa obrolan
const ALAMAT = '/ws-nusantara';
const SAMBUNGAN_MAKS = 300;
const RUANG_MAKS = 60;
const TEKS_MAKS = 32 * 1024;
const POTRET_MAKS = 8 * 1024 * 1024;
const TERTUNDA_MAKS = 16 * 1024 * 1024;
const PING = 10_000;
const DIAM_MAKS = 30_000;
const HURUF = 'ABCDEFGHJKLMNPQRSTUVWXYZ23456789';

function buat({ kini = Date.now, catat = (t) => console.log(`[nusantara] ${t}`), pewaktu = true } = {}) {
  const sambungan = new Set();
  const ruang = new Map();
  const pemilik = new Map(); // kunci rahasia HP -> { anggota, ruang }
  let nomor = 0;
  let daftarBerubah = false;

  const alat = {
    kini, catat,
    acak: (n) => randomInt(1, n),
    berubah: () => { daftarBerubah = true; },
    lepas: (a) => { if (pemilik.get(a.kunci)?.anggota === a) pemilik.delete(a.kunci); },
  };

  const daftar = () => ({ t: 'daftar', ruang: [...ruang.values()].map((r) => r.ringkas()), online: sambungan.size });

  function hapusBilaHabis(r) {
    if (!r.habis) return;
    ruang.delete(r.kode);
    daftarBerubah = true;
  }

  class Klien {
    constructor(soket) {
      this.soket = soket;
      this.sejak = Date.now();
      this.kunci = null;
      this.nama = '';
      this.versi = 0;
      this.protokol = PROTOKOL;
      this.jatah = 60;
      this.jatahSejak = kini();
      soket.penerima = this;
    }

    get tempat() { return this.kunci ? pemilik.get(this.kunci) ?? null : null; }

    kirim(p) {
      if (this.soket.tertunda > TERTUNDA_MAKS) return this.tutup();
      this.soket.kirim(JSON.stringify(p));
    }

    kirimBiner(b) { this.soket.kirim(b); }

    teks(isi) {
      if (isi.length > TEKS_MAKS) return this.soket.tutup(1009);
      // Rata-rata 40 pesan per detik, dengan sedikit kelonggaran.
      const t = kini();
      this.jatah = Math.min(120, this.jatah + (t - this.jatahSejak) * 0.04);
      this.jatahSejak = t;
      if (--this.jatah < 0) return this.soket.tutup(1008);
      let p;
      try { p = JSON.parse(isi); } catch { return this.soket.tutup(1007); }
      if (!p || typeof p !== 'object') return this.soket.tutup(1007);
      try {
        this.olah(p);
      } catch (e) {
        if (e instanceof Galat) return this.kirim({ t: 'galat', pesan: e.message });
        catat(`kesalahan: ${e.stack}`);
        this.kirim({ t: 'galat', pesan: 'Server sedang bermasalah' });
      }
    }

    biner(b) {
      const d = this.tempat;
      if (d && b.length > 8) d.ruang.terimaPotret(d.anggota, b.readUInt32BE(0), b.readUInt32BE(4), b.subarray(8));
    }

    /** Soketnya sudah tertutup. */
    tutup() {
      if (this.soket.terbuka) return this.soket.tutup();
      if (!sambungan.delete(this)) return;
      const d = this.tempat;
      if (d && d.anggota.klien === this) {
        d.ruang.terputus(d.anggota);
        hapusBilaHabis(d.ruang);
      }
      daftarBerubah = true;
    }

    olah(p) {
      if (p.t === 'halo') return this.halo(p);
      if (!this.kunci) throw new Galat('Belum berkenalan');
      if (p.t === 'buat') return this.buat(p);
      if (p.t === 'masuk') return this.masuk(p);
      const d = this.tempat;
      if (!d) throw new Galat('Tidak sedang di room');
      const { ruang: r, anggota: a } = d;
      switch (p.t) {
        case 'keluar':
          r.keluar(a);
          hapusBilaHabis(r);
          this.kirim({ t: 'keluar' });
          return this.kirim(daftar());
        case 'peran': return r.gantiPeran(a, p.peran === 'penonton' ? 'penonton' : 'pemain');
        case 'kerajaan': return r.pilihKerajaan(a, p.kerajaan);
        case 'atur': return r.atur(a, p.kursi);
        case 'ubah': return r.ubah(a, p.kerajaan, p.slot);
        case 'keluarkan': return this.keluarkan(r, a, p.id);
        case 'obrolan': return r.ucapkan(a, p.isi);
        case 'siap': return r.siapkan(a, p.siap === true);
        case 'mulai': return r.mulai(a);
        case 'p':
          if (typeof p.isi === 'string' && p.isi.length <= 8192) r.perintah(a, p.isi);
          return;
        case 'maju': return r.terimaMaju(a, p.n, p.s);
        case 'cap':
          if (typeof p.cap === 'string' && p.cap.length <= 40) r.terimaCap(a, p.n, p.s, p.cap);
          return;
        case 'usai': return r.terimaUsai(a, p.pemenang);
        default: throw new Galat('Pesan tidak dikenal. Perbarui game kamu');
      }
    }

    halo(p) {
      if (this.kunci) throw new Galat('Sudah berkenalan');
      if (p.protokol !== PROTOKOL && p.protokol !== PROTOKOL_LAMA) {
        this.kirim({ t: 'galat', pesan: 'Versi game ini tidak cocok dengan server. Perbarui game kamu', kode: 'versi' });
        return this.soket.tutup();
      }
      if (typeof p.kunci !== 'string' || !/^[A-Za-z0-9]{16,64}$/.test(p.kunci)) throw new Galat('Tanda pengenal tidak sah');
      this.kunci = p.kunci;
      this.nama = rapikan(p.nama, 16, 'Pemain');
      this.versi = Number.isInteger(p.versi) ? p.versi : 0;
      this.protokol = p.protokol;
      const d = this.tempat;
      this.kirim({ t: 'halo', ruang: d ? d.ruang.kode : null });
      if (!d) return this.kirim(daftar());
      const lama = d.anggota.klien;
      d.ruang.tersambungLagi(d.anggota, this);
      lama?.tutup();
    }

    wajibBebas() { if (this.tempat) throw new Galat('Keluar dari room ini dulu'); }

    buat(p) {
      this.wajibBebas();
      if (ruang.size >= RUANG_MAKS) throw new Galat('Room di server sudah penuh, coba lagi nanti');
      let kode;
      do kode = Array.from({ length: 4 }, () => HURUF[randomInt(HURUF.length)]).join(''); while (ruang.has(kode));
      const slot = this.protokol === PROTOKOL_LAMA ? null : Number.isInteger(p.slot) ? Math.min(Math.max(p.slot, 1), KURSI_MAKS) : 2;
      const r = new Ruang(kode, rapikan(p.nama, 24, `Room ${this.nama}`), this.versi, p.kursi, alat, slot);
      this.gabung(r, 'pemain');
      ruang.set(kode, r);
      // Pemilik room boleh langsung menyebut kerajaannya.
      if (slot !== null && r.kursi.some((k) => k.kerajaan === p.kerajaan && !k.bot)) r.pilihKerajaan(this.tempat.anggota, p.kerajaan);
    }

    keluarkan(r, a, id) {
      const x = r.keluarkan(a, id);
      x.kirim({ t: 'keluar' });
      x.kirim({ t: 'galat', pesan: 'Kamu dikeluarkan pemilik room' });
      x.kirim(daftar());
    }

    masuk(p) {
      this.wajibBebas();
      const r = ruang.get(String(p.kode ?? '').toUpperCase());
      if (!r) throw new Galat('Room itu sudah tidak ada');
      if (r.versi !== this.versi) throw new Galat('Versi game berbeda dengan room itu. Semua pemain perlu versi terbaru');
      this.gabung(r, p.peran === 'penonton' ? 'penonton' : 'pemain');
    }

    gabung(r, peran) {
      const a = new Anggota(++nomor, this.nama, this, this.kunci);
      pemilik.set(this.kunci, { anggota: a, ruang: r });
      try {
        r.masuk(a, peran);
      } catch (e) {
        pemilik.delete(this.kunci);
        throw e;
      }
    }
  }

  function detak() {
    const t = kini();
    for (const r of [...ruang.values()]) {
      try {
        r.detak(t);
      } catch (e) {
        // Satu room yang rusak tidak boleh menjatuhkan room lain.
        catat(`room ${r.kode} ditutup: ${e.stack}`);
        for (const a of r.anggota) a.kirim({ t: 'galat', pesan: 'Room ini bermasalah dan ditutup', kode: 'tutup' });
        r.bubar();
      }
      hapusBilaHabis(r);
    }
  }

  function siarkanDaftar() {
    if (!daftarBerubah) return;
    daftarBerubah = false;
    const isi = daftar();
    for (const k of sambungan) if (k.kunci && !k.tempat) k.kirim(isi);
  }

  function periksaSambungan() {
    const t = Date.now();
    for (const k of [...sambungan]) {
      if (t - k.soket.terakhir > DIAM_MAKS || !k.kunci && t - k.sejak > PING) k.soket.putus();
      else k.soket.ping();
    }
  }

  const jadwal = pewaktu ? [setInterval(detak, SELANG / 4), setInterval(siarkanDaftar, 500), setInterval(periksaSambungan, PING)] : [];
  for (const j of jadwal) j.unref();

  return {
    ALAMAT,
    detak, siarkanDaftar,
    kesehatan: () => ({ versi: PROTOKOL, kursi: KURSI_MAKS, rooms: ruang.size, online: sambungan.size }),
    daftar,
    /** Ambil alih permintaan WebSocket ke [ALAMAT]; false bila bukan untuk game ini. */
    naik(req, soket, awal) {
      if (String(req.url).split('?')[0] !== ALAMAT) return false;
      if (sambungan.size >= SAMBUNGAN_MAKS) {
        soket.end('HTTP/1.1 503 Service Unavailable\r\nConnection: close\r\n\r\n');
        return true;
      }
      const s = jabatTangan(req, soket, awal, POTRET_MAKS);
      if (s) sambungan.add(new Klien(s));
      return true;
    },
    tutup() {
      jadwal.forEach(clearInterval);
      for (const k of [...sambungan]) k.soket.tutup(1001);
    },
  };
}

module.exports = { buat, ALAMAT, PROTOKOL };
