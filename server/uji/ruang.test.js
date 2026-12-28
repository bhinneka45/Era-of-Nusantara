'use strict';
const test = require('node:test');
const assert = require('node:assert/strict');
const { Ruang, Anggota, Galat, KURSI_MAKS } = require('../nusantara/ruang.js');

const KURSI = [{ kerajaan: 'sriwijaya' }, { kerajaan: 'melayu' }, { kerajaan: 'kutai', bot: true, tingkat: 2 }];

/** Room dengan jam palsu dan pemain yang hanya mencatat pesan. */
function siapkan(kursi = KURSI, slot = null) {
  const d = { t: 0, selisih: 0 };
  const alat = { kini: () => d.t, acak: () => 7, berubah() {}, lepas() {}, catat() { d.selisih++; } };
  d.r = new Ruang('ABCD', 'Uji', 1, kursi, alat, slot);
  let id = 0;
  d.orang = (nama) => {
    const k = { pesan: [], biner: [], kirim(p) { this.pesan.push(JSON.parse(JSON.stringify(p))); }, kirimBiner(b) { this.biner.push(b); }, tutup() { d.r.terputus(a); } };
    const a = new Anggota(++id, nama, k, `kunci${id}`);
    a.k = k;
    a.ambil = (t) => k.pesan.filter((p) => p.t === t);
    return a;
  };
  /** Jalankan waktu; yang [ikut] langsung melaporkan gilirannya. */
  d.jalan = (ms, ikut = []) => {
    for (let i = 0; i < ms; i += 100) {
      d.t += 100;
      d.r.detak(d.t);
      if (d.r.status === 'bermain') for (const a of ikut) d.r.terimaMaju(a, d.r.n, a.sesi);
    }
  };
  return d;
}

function mulaiBerdua() {
  const d = siapkan();
  d.a = d.orang('Ayu');
  d.b = d.orang('Bima');
  d.r.masuk(d.a, 'pemain');
  d.r.masuk(d.b, 'pemain');
  d.r.siapkan(d.b, true);
  d.r.mulai(d.a);
  return d;
}

test('pemain mendapat kursi kosong, sisanya hanya bisa menonton', () => {
  const d = siapkan();
  const [a, b, c] = ['Ayu', 'Bima', 'Citra'].map(d.orang);
  d.r.masuk(a, 'pemain');
  d.r.masuk(b, 'pemain');
  assert.equal(d.r.kursiDari(b).kerajaan, 'melayu');
  assert.throws(() => d.r.masuk(c, 'pemain'), Galat);
  d.r.masuk(c, 'penonton');
  assert.deepEqual({ p: d.r.ringkas().pemain, n: d.r.ringkas().penonton, b: d.r.ringkas().bot }, { p: 2, n: 1, b: 1 });
});

test('kerajaan yang sudah dipakai atau bot tidak bisa dipilih; kursi lama kosong lagi', () => {
  const d = siapkan([{ kerajaan: 'a' }, { kerajaan: 'b' }, { kerajaan: 'c' }, { kerajaan: 'd', bot: true }]);
  const a = d.orang('Ayu'), b = d.orang('Bima');
  d.r.masuk(a, 'pemain');
  d.r.masuk(b, 'pemain');
  assert.throws(() => d.r.pilihKerajaan(b, 'a'), Galat);
  assert.throws(() => d.r.pilihKerajaan(b, 'd'), Galat);
  d.r.pilihKerajaan(b, 'c');
  assert.equal(d.r.kursi[1].orang, null);
  d.r.pilihKerajaan(a, 'b');
  assert.equal(d.r.kursiDari(a).kerajaan, 'b');
});

test('hanya pembuat room yang mengatur; mengganti susunan memindahkan yang kehilangan kursi', () => {
  const d = siapkan();
  const a = d.orang('Ayu'), b = d.orang('Bima');
  d.r.masuk(a, 'pemain');
  d.r.masuk(b, 'pemain');
  assert.throws(() => d.r.atur(b, KURSI), Galat);
  d.r.atur(a, [{ kerajaan: 'sriwijaya' }, { kerajaan: 'melayu', bot: true, tingkat: 1 }, { kerajaan: 'tidore' }]);
  assert.equal(d.r.kursiDari(a).kerajaan, 'sriwijaya');
  assert.equal(d.r.kursiDari(b).kerajaan, 'tidore');
  assert.throws(() => d.r.atur(a, [{ kerajaan: 'x' }, { kerajaan: 'x' }]), Galat);
});

test('mulai perlu lawan dan semua pemain siap', () => {
  const d = siapkan([{ kerajaan: 'a' }, { kerajaan: 'b' }]);
  const a = d.orang('Ayu'), b = d.orang('Bima');
  d.r.masuk(a, 'pemain');
  assert.throws(() => d.r.mulai(a), /Perlu lawan/);
  d.r.masuk(b, 'pemain');
  assert.throws(() => d.r.mulai(a), /Menunggu siap: Bima/);
  d.r.siapkan(b, true);
  assert.throws(() => d.r.mulai(b), Galat);
  d.r.mulai(a);
  assert.equal(d.r.status, 'bermain');
  assert.deepEqual([a.pihak, b.pihak], [0, 1]);
});

test('kursi kosong tidak ikut bermain dan bot tetap ikut', () => {
  const d = siapkan([{ kerajaan: 'a' }, { kerajaan: 'b' }, { kerajaan: 'c', bot: true, tingkat: 3 }]);
  const a = d.orang('Ayu');
  d.r.masuk(a, 'pemain');
  d.r.pilihKerajaan(a, 'b');
  d.r.mulai(a);
  const m = a.ambil('mulai')[0];
  assert.deepEqual(m.peserta.map((p) => [p.kerajaan, p.bot, p.tingkat]), [['b', false, 0], ['c', true, 3]]);
  assert.equal(m.saya, 0);
});

test('perintah diterima semua orang di giliran yang sama', () => {
  const d = mulaiBerdua();
  d.jalan(300, [d.a, d.b]);
  d.r.perintah(d.a, 'x');
  d.r.perintah(d.b, 'y');
  d.jalan(200, [d.a, d.b]);
  const isi = (o) => o.ambil('g');
  assert.deepEqual(isi(d.a), isi(d.b));
  assert.deepEqual(isi(d.a).map((g) => g.n), [1, 2, 3, 4, 5]);
  assert.deepEqual(isi(d.a)[3].p, [[0, 'x'], [1, 'y']]);
});

test('perintah penonton diabaikan', () => {
  const d = mulaiBerdua();
  const c = d.orang('Citra');
  d.r.masuk(c, 'penonton');
  d.r.perintah(c, 'curang');
  d.jalan(200, [d.a, d.b, c]);
  assert.ok(d.a.ambil('g').every((g) => !g.p));
});

test('permainan menunggu pemain yang tertinggal, lalu lanjut', () => {
  const d = mulaiBerdua();
  d.jalan(10_000, [d.a]);
  assert.equal(d.r.n, 40);
  assert.deepEqual(d.a.ambil('tunggu')[0].siapa, ['Bima']);
  d.r.terimaMaju(d.b, 40, d.b.sesi);
  d.jalan(500, [d.a, d.b]);
  assert.equal(d.a.ambil('lanjut').length, 1);
  assert.equal(d.r.n, 45);
});

test('yang terus tertinggal diputus supaya yang lain bisa bermain', () => {
  const d = mulaiBerdua();
  d.jalan(30_000, [d.a]);
  assert.equal(d.b.hadir, false);
  assert.ok(d.r.n > 40);
});

test('pemain terputus digantikan bot, lalu kembali memegang kerajaannya', () => {
  const d = mulaiBerdua();
  d.jalan(1000, [d.a, d.b]);
  const k = d.b.klien;
  d.r.terputus(d.b);
  d.jalan(29_000, [d.a]);
  assert.ok(d.a.ambil('g').every((g) => !g.k));
  d.jalan(2000, [d.a]);
  assert.deepEqual(d.a.ambil('g').filter((g) => g.k).map((g) => g.k), [[[1, true]]]);
  d.r.tersambungLagi(d.b, k);
  // Sudah lewat 300 giliran: keadaannya diminta dari Ayu.
  assert.equal(d.a.ambil('minta_potret').length, 1);
  d.r.terimaPotret(d.a, d.r.n, d.a.sesi, Buffer.from('keadaan'));
  assert.equal(d.b.k.biner[0].subarray(8).toString(), 'keadaan');
  assert.equal(d.b.k.biner[0].readUInt32BE(0), d.r.n);
  d.jalan(200, [d.a, d.b]);
  assert.deepEqual(d.b.ambil('g').at(-2).k, [[1, false]]);
});

test('penonton di awal permainan mendapat semua perintah sejak giliran pertama', () => {
  const d = mulaiBerdua();
  d.jalan(500, [d.a, d.b]);
  d.r.perintah(d.a, 'x');
  d.jalan(500, [d.a, d.b]);
  const c = d.orang('Citra');
  d.r.masuk(c, 'penonton');
  assert.equal(c.ambil('mulai')[0].saya, -1);
  assert.deepEqual(c.ambil('susul')[0], { t: 'susul', n: 10, isi: [[6, [[0, 'x']], []]] });
});

test('potret gagal: diminta dari orang lain, dan penonton tetap terlayani', () => {
  const d = mulaiBerdua();
  d.jalan(40_000, [d.a, d.b]);
  const c = d.orang('Citra');
  d.r.masuk(c, 'penonton');
  assert.equal(c.ambil('mulai').length, 0);
  d.jalan(11_000, [d.a, d.b]);
  assert.equal(d.a.ambil('minta_potret').length + d.b.ambil('minta_potret').length, 2);
  d.jalan(11_000, [d.a, d.b]);
  assert.equal(c.ambil('mulai')[0].potret, 0);
  // Giliran berikutnya menyambung tepat sesudah yang disusulkan.
  assert.equal(c.ambil('g')[0].n, c.ambil('susul')[0].n + 1);
  assert.equal(c.ambil('g').at(-1).n, d.r.n);
});

test('HP yang keadaannya berbeda dimuat ulang dari yang benar', () => {
  const d = siapkan([{ kerajaan: 'a' }, { kerajaan: 'b' }, { kerajaan: 'c' }]);
  const [a, b, c] = ['Ayu', 'Bima', 'Citra'].map(d.orang);
  for (const x of [a, b, c]) d.r.masuk(x, 'pemain');
  d.r.siapkan(b, true);
  d.r.siapkan(c, true);
  d.r.mulai(a);
  d.jalan(5000, [a, b, c]);
  d.r.terimaCap(a, 50, a.sesi, 'salah');
  d.r.terimaCap(b, 50, b.sesi, 'benar');
  assert.equal(d.selisih, 0);
  d.r.terimaCap(c, 50, c.sesi, 'benar');
  assert.equal(d.selisih, 1);
  assert.equal(a.ambil('selisih').length, 1);
  const pemberi = [b, c].find((x) => x.ambil('minta_potret').length);
  d.r.terimaPotret(pemberi, 50, pemberi.sesi, Buffer.from('z'));
  assert.equal(a.sesi, 2);
  assert.equal(a.k.biner.length, 1);
  // Laporan dari sebelum dimuat ulang tidak dihitung lagi.
  d.r.terimaCap(a, 50, 1, 'salah');
  assert.equal(d.selisih, 1);
});

test('dua pemain berselisih: keadaan pembuat room yang dipakai', () => {
  const d = mulaiBerdua();
  d.jalan(5000, [d.a, d.b]);
  d.r.terimaCap(d.b, 50, 1, 'b');
  d.r.terimaCap(d.a, 50, 1, 'a');
  assert.equal(d.b.ambil('selisih').length, 1);
  assert.equal(d.a.ambil('selisih').length, 0);
});

test('tamat bila semua pemain melaporkannya, lalu room siap dipakai lagi', () => {
  const d = mulaiBerdua();
  d.jalan(1000, [d.a, d.b]);
  d.r.terimaUsai(d.a, 1);
  assert.equal(d.r.status, 'bermain');
  d.r.terimaUsai(d.b, 1);
  assert.equal(d.r.status, 'menunggu');
  assert.equal(d.a.ambil('tamat')[0].pemenang, 1);
  d.r.siapkan(d.b, true);
  d.r.mulai(d.a);
  assert.equal(d.r.n, 0);
});

test('pembuat room keluar: pemain lain menggantikannya dan bot memegang kerajaannya', () => {
  const d = mulaiBerdua();
  d.jalan(500, [d.a, d.b]);
  d.r.keluar(d.a);
  assert.equal(d.r.tuan, d.b);
  d.jalan(200, [d.b]);
  assert.deepEqual(d.b.ambil('g').at(-2).k, [[0, true]]);
});

test('semua terputus: waktu berhenti, dan bot tidak mengambil alih selama itu', () => {
  const d = mulaiBerdua();
  d.jalan(1000, [d.a, d.b]);
  const k = d.a.klien;
  d.r.terputus(d.a);
  d.r.terputus(d.b);
  const n = d.r.n;
  d.jalan(120_000);
  assert.equal(d.r.n, n);
  d.r.tersambungLagi(d.a, k);
  d.jalan(1000, [d.a]);
  assert.equal(d.a.digantikan, false);
  assert.equal(d.b.digantikan, false);
  d.r.terputus(d.a);
  d.jalan(301_000);
  assert.ok(d.r.habis);
});

test('sebelum bermain, yang terputus lama dikeluarkan', () => {
  const d = siapkan();
  const a = d.orang('Ayu'), b = d.orang('Bima');
  d.r.masuk(a, 'pemain');
  d.r.masuk(b, 'pemain');
  d.r.terputus(a);
  assert.equal(d.r.tuan, b);
  d.jalan(21_000);
  assert.deepEqual(d.r.anggota, [b]);
  assert.equal(d.r.kursi[0].orang, null);
});

test('semua kerajaan boleh ikut, asal tidak melewati batas', () => {
  const banyak = (n) => Array.from({ length: n }, (_, i) => ({ kerajaan: `k${i}`, bot: i > 0, tingkat: 1 }));
  assert.equal(Ruang.periksaKursi(banyak(21)).length, 21);
  assert.equal(Ruang.periksaKursi(banyak(KURSI_MAKS)).length, KURSI_MAKS);
  assert.throws(() => Ruang.periksaKursi(banyak(KURSI_MAKS + 1)), Galat);
  assert.throws(() => Ruang.periksaKursi(banyak(1)), Galat);
});

// ---- Room dengan slot pemain (protokol 2) ----

const kerajaan = (r) => r.kursi.map((k) => k.kerajaan + (k.bot ? `:${k.tingkat}` : '')).join(' ');

test('slot pemain terpisah dari kerajaan yang dibuka, dan yang masuk memilih sendiri', () => {
  const d = siapkan(KURSI, 2);
  const [a, b, c] = ['Ayu', 'Bima', 'Citra'].map(d.orang);
  d.r.masuk(a, 'pemain');
  assert.equal(d.r.kursiDari(a), null);
  assert.deepEqual([d.r.ringkas().slot, d.r.ringkas().terbuka], [2, 1]);
  d.r.masuk(b, 'pemain');
  assert.throws(() => d.r.masuk(c, 'pemain'), /Slot pemain penuh/);
  d.r.masuk(c, 'penonton');
  assert.throws(() => d.r.gantiPeran(c, 'pemain'), /sudah penuh/);
  d.r.gantiPeran(b, 'penonton');
  d.r.gantiPeran(c, 'pemain');
  assert.throws(() => d.r.pilihKerajaan(c, 'kutai'), /sudah dipakai/);
  assert.throws(() => d.r.pilihKerajaan(c, 'bali'), /tidak dibuka/);
  d.r.pilihKerajaan(c, 'melayu');
  d.r.siapkan(c, true);
  d.r.pilihKerajaan(c, 'melayu');
  assert.equal(c.siap, true);
  assert.throws(() => d.r.mulai(a), /Pilih kerajaanmu dulu/);
  d.r.pilihKerajaan(a, 'sriwijaya');
  d.r.mulai(a);
  assert.deepEqual([a.pihak, b.pihak, c.pihak], [0, -1, 1]);
});

test('pemilik room membuka, menutup, dan memberi bot pada sebagian kerajaan saja', () => {
  const d = siapkan(KURSI, 3);
  const a = d.orang('Ayu'), b = d.orang('Bima');
  d.r.masuk(a, 'pemain');
  d.r.masuk(b, 'pemain');
  d.r.pilihKerajaan(b, 'melayu');
  d.r.siapkan(b, true);
  assert.throws(() => d.r.ubah(b, []), /Hanya pemilik room/);
  d.r.ubah(a, [{ kerajaan: 'bali', izin: 'terbuka' }, { kerajaan: 'kutai', izin: 'bot', tingkat: 3 }]);
  assert.equal(kerajaan(d.r), 'sriwijaya melayu kutai:3 bali');
  assert.deepEqual([d.r.kursiDari(b).kerajaan, b.siap], ['melayu', true]);
  // Kerajaan yang dipakai ditutup: pemainnya memilih lagi, tidak dipindahkan diam-diam.
  d.r.ubah(a, [{ kerajaan: 'melayu', izin: 'tutup' }]);
  assert.deepEqual([d.r.kursiDari(b), b.siap], [null, false]);
  d.r.ubah(a, ['sriwijaya', 'kutai', 'bali'].map((k) => ({ kerajaan: k, izin: 'tutup' })), 2);
  assert.deepEqual([kerajaan(d.r), d.r.batas], ['', 2]);
  assert.throws(() => d.r.ubah(a, undefined, 1), /Sudah ada 2 pemain/);
  assert.throws(() => d.r.ubah(a, [{ kerajaan: '../x', izin: 'bot' }]), /tidak sah/);
  assert.throws(() => d.r.ubah(a, [null]), Galat);
  assert.throws(() => d.r.ubah(a, 'x'), Galat);
});

test('orang yang dikeluarkan tidak bisa masuk lagi, dan hanya pemilik yang bisa', () => {
  const d = siapkan(KURSI, 3);
  const a = d.orang('Ayu'), b = d.orang('Bima');
  d.r.masuk(a, 'pemain');
  d.r.masuk(b, 'pemain');
  assert.throws(() => d.r.keluarkan(b, a.id), Galat);
  assert.throws(() => d.r.keluarkan(a, a.id), Galat);
  assert.equal(d.r.keluarkan(a, b.id), b);
  assert.throws(() => d.r.masuk(b, 'penonton'), /mengeluarkanmu/);
  assert.equal(d.r.anggota.length, 1);
});

test('obrolan sampai ke semua orang, diingat untuk yang baru masuk, dan dibatasi', () => {
  const d = siapkan(KURSI, 3);
  const a = d.orang('Ayu'), b = d.orang('Bima'), c = d.orang('Citra');
  d.r.masuk(a, 'pemain');
  d.r.masuk(b, 'pemain');
  d.t = 60_000;
  d.r.ucapkan(a, '  halo\u0007\n teman ');
  d.r.ucapkan(a, ' \n ');
  assert.deepEqual(b.ambil('obrolan').map((u) => [u.nama, u.isi]), [['Ayu', 'halo teman']]);
  d.r.ucapkan(b, 'x'.repeat(500));
  assert.equal(a.ambil('obrolan').at(-1).isi.length, 200);
  d.r.masuk(c, 'penonton');
  assert.deepEqual(c.ambil('riwayat')[0].isi.map((u) => u.dari), [0, a.id, b.id, 0]);
  assert.throws(() => { for (let i = 0; i < 10; i++) d.r.ucapkan(c, `${i}`); }, /Terlalu cepat/);
  d.t += 1500;
  d.r.ucapkan(c, 'lagi');
  assert.deepEqual([a.ambil('obrolan').at(-1).isi, a.ambil('obrolan').at(-1).penonton], ['lagi', true]);
  for (let i = 0; i < 100; i++) { d.t += 1500; d.r.ucapkan(a, `${i}`); }
  assert.equal(d.r.obrolan.length, 60);
});

test('obrolan tidak menyentuh giliran, dan pemilik room yang pergi digantikan', () => {
  const d = siapkan(KURSI, 2);
  const a = d.orang('Ayu'), b = d.orang('Bima');
  d.r.masuk(a, 'pemain');
  d.r.masuk(b, 'pemain');
  d.r.pilihKerajaan(a, 'melayu');
  d.r.pilihKerajaan(b, 'sriwijaya');
  d.r.siapkan(b, true);
  d.r.mulai(a);
  d.r.ucapkan(a, 'serang');
  d.jalan(200, [a, b]);
  assert.ok(b.ambil('g').every((g) => !g.p && !g.k));
  d.r.keluar(a);
  assert.equal(d.r.tuan, b);
  assert.deepEqual(b.ambil('obrolan').slice(-2).map((u) => u.isi), ['Ayu keluar', 'Bima sekarang pemilik room']);
});
