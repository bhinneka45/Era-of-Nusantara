'use strict';
// Server sungguhan dengan WebSocket bawaan Node (perlu Node 22) dan soket mentah.
const test = require('node:test');
const assert = require('node:assert/strict');
const http = require('node:http');
const net = require('node:net');
const { buat, ALAMAT } = require('../nusantara');

const KURSI = [{ kerajaan: 'sriwijaya' }, { kerajaan: 'melayu' }, { kerajaan: 'kutai', bot: true, tingkat: 2 }];
const kunci = (h) => h.repeat(20);

async function nyalakan(t) {
  const n = buat({ catat() {} });
  const server = http.createServer((q, r) => r.end('game lain'));
  server.on('upgrade', (req, soket, awal) => { if (!n.naik(req, soket, awal)) soket.destroy(); });
  await new Promise((ok) => server.listen(0, '127.0.0.1', ok));
  t.after(() => { n.tutup(); server.closeAllConnections(); server.close(); });
  return { n, port: server.address().port };
}

/** [protokol] 1 = game build 234, yang belum mengenal slot pemain dan obrolan. */
async function sambung(port, nama, k, versi = 5, protokol = 1) {
  const ws = new WebSocket(`ws://127.0.0.1:${port}${ALAMAT}`);
  ws.binaryType = 'arraybuffer';
  const antre = [], tunggu = [];
  ws.onmessage = (e) => {
    antre.push(typeof e.data === 'string' ? JSON.parse(e.data) : { t: 'biner', data: Buffer.from(e.data) });
    tunggu.splice(0).forEach((f) => f());
  };
  await new Promise((ok, gagal) => { ws.onopen = ok; ws.onerror = gagal; });
  const o = {
    ws,
    kirim: (p) => ws.send(JSON.stringify(p)),
    /** Pesan berikutnya yang memenuhi syarat; yang lain dilewati. */
    async tunggu(t, syarat = () => true) {
      const batas = Date.now() + 5000;
      for (;;) {
        while (antre.length) {
          const p = antre.shift();
          if (p.t === t && syarat(p)) return p;
        }
        if (Date.now() > batas) throw new Error(`tidak ada pesan ${t}`);
        await new Promise((ok) => { tunggu.push(ok); setTimeout(ok, 200); });
      }
    },
  };
  o.kirim({ t: 'halo', protokol, nama, kunci: k, versi });
  o.halo = await o.tunggu('halo');
  return o;
}

test('dari daftar room sampai bermain, menonton, terputus, dan kembali', async (t) => {
  const { n, port } = await nyalakan(t);
  const a = await sambung(port, 'Ayu', kunci('a'));
  const b = await sambung(port, ' Bima\n ', kunci('b'));
  a.kirim({ t: 'buat', nama: 'Room Ayu', kursi: KURSI });
  const { kode } = await a.tunggu('ruang');
  const d = await b.tunggu('daftar', (p) => p.ruang.length === 1);
  assert.deepEqual({ ...d.ruang[0] }, { kode, nama: 'Room Ayu', status: 'menunggu', versi: 5, tuan: 'Ayu', kursi: 3, pemain: 1, slot: 2, terbuka: 1, bot: 1, penonton: 0, menit: 0 });

  b.kirim({ t: 'masuk', kode, peran: 'pemain' });
  const r = await b.tunggu('ruang');
  assert.deepEqual(r.orang.map((o) => o.nama), ['Ayu', 'Bima']);
  a.kirim({ t: 'mulai' });
  assert.match((await a.tunggu('galat')).pesan, /Menunggu siap: Bima/);
  b.kirim({ t: 'siap', siap: true });
  await a.tunggu('ruang', (p) => p.orang[1].siap);
  a.kirim({ t: 'mulai' });
  const m = await b.tunggu('mulai');
  assert.equal(m.saya, 1);
  b.kirim({ t: 'p', isi: 'serang' });
  assert.deepEqual((await a.tunggu('g', (p) => p.p)).p, [[1, 'serang']]);

  const c = await sambung(port, 'Citra', kunci('c'));
  c.kirim({ t: 'masuk', kode, peran: 'pemain' });
  assert.match((await c.tunggu('galat')).pesan, /sudah berjalan/);
  c.kirim({ t: 'masuk', kode, peran: 'penonton' });
  assert.equal((await c.tunggu('mulai')).saya, -1);
  assert.equal((await c.tunggu('susul')).isi.length, 1);
  await c.tunggu('g');

  b.ws.close();
  await a.tunggu('ruang', (p) => p.orang.some((o) => o.nama === 'Bima' && !o.hadir));
  const b2 = await sambung(port, 'Bima', kunci('b'));
  assert.equal(b2.halo.ruang, kode);
  assert.equal((await b2.tunggu('mulai')).saya, 1);
  assert.equal(n.kesehatan().online, 3);

  for (const x of [a, b2]) x.kirim({ t: 'usai', pemenang: 0 });
  assert.equal((await c.tunggu('tamat')).pemenang, 0);
  for (const x of [a, b2, c]) x.kirim({ t: 'keluar' });
  await c.tunggu('daftar', (p) => p.ruang.length === 0);
  assert.equal(n.kesehatan().rooms, 0);
});

test('memilih kerajaan sendiri, mengobrol, dan dikeluarkan', async (t) => {
  const { port } = await nyalakan(t);
  const [a, b, c] = [await sambung(port, 'Ayu', kunci('a'), 5, 2), await sambung(port, 'Bima', kunci('b'), 5, 2), await sambung(port, 'Citra', kunci('c'), 5, 2)];
  a.kirim({ t: 'buat', nama: 'Uji', kursi: KURSI, slot: 3, kerajaan: 'sriwijaya' });
  const r = await a.tunggu('ruang', (p) => p.kursi[0].orang === p.saya);
  assert.equal(r.slot, 3);
  a.kirim({ t: 'obrolan', isi: 'halo\n  semua ' });
  const u = await a.tunggu('obrolan');
  assert.deepEqual([u.nama, u.kerajaan, u.isi, u.dari], ['Ayu', 'sriwijaya', 'halo semua', r.saya]);

  b.kirim({ t: 'masuk', kode: r.kode, peran: 'pemain' });
  assert.deepEqual((await b.tunggu('riwayat')).isi.map((x) => x.isi), ['halo semua', 'Bima masuk sebagai pemain']);
  const rb = await b.tunggu('ruang');
  assert.ok(rb.kursi.every((k) => k.orang !== rb.saya));
  b.kirim({ t: 'siap', siap: true });
  assert.match((await b.tunggu('galat')).pesan, /Pilih kerajaan dulu/);
  b.kirim({ t: 'kerajaan', kerajaan: 'melayu' });
  b.kirim({ t: 'siap', siap: true });
  await a.tunggu('ruang', (p) => p.orang[1]?.siap);

  c.kirim({ t: 'masuk', kode: r.kode, peran: 'pemain' });
  const { saya } = await c.tunggu('ruang');
  a.kirim({ t: 'keluarkan', id: saya });
  await c.tunggu('keluar');
  assert.match((await c.tunggu('galat')).pesan, /dikeluarkan/);
  c.kirim({ t: 'masuk', kode: r.kode, peran: 'penonton' });
  assert.match((await c.tunggu('galat')).pesan, /mengeluarkanmu/);

  a.kirim({ t: 'mulai' });
  assert.equal((await b.tunggu('mulai')).saya, 1);
  b.kirim({ t: 'obrolan', isi: 'ayo' });
  assert.equal((await a.tunggu('obrolan', (p) => p.nama === 'Bima')).isi, 'ayo');
  b.ws.close();
  const b2 = await sambung(port, 'Bima', kunci('b'), 5, 2);
  assert.equal((await b2.tunggu('riwayat')).isi.at(-1).isi, 'ayo');
});

test('protokol yang tidak dikenal ditolak dengan ajakan memperbarui', async (t) => {
  const { port } = await nyalakan(t);
  const ws = new WebSocket(`ws://127.0.0.1:${port}${ALAMAT}`);
  await new Promise((ok) => { ws.onopen = ok; });
  const jawab = new Promise((ok) => { ws.onmessage = (e) => ok(JSON.parse(e.data)); });
  ws.send(JSON.stringify({ t: 'halo', protokol: 99, nama: 'Ayu', kunci: kunci('a') }));
  assert.equal((await jawab).kode, 'versi');
});

test('versi game yang berbeda tidak bisa masuk room', async (t) => {
  const { port } = await nyalakan(t);
  const a = await sambung(port, 'Ayu', kunci('a'), 5);
  const b = await sambung(port, 'Bima', kunci('b'), 6);
  a.kirim({ t: 'buat', kursi: KURSI });
  const { kode, nama } = await a.tunggu('ruang');
  assert.equal(nama, 'Room Ayu');
  b.kirim({ t: 'masuk', kode });
  assert.match((await b.tunggu('galat')).pesan, /Versi game berbeda/);
});

test('potret besar sampai utuh lewat pecahan pesan', async (t) => {
  const { port } = await nyalakan(t);
  const a = await sambung(port, 'Ayu', kunci('a'));
  a.kirim({ t: 'buat', kursi: KURSI });
  await a.tunggu('ruang');
  a.kirim({ t: 'mulai' });
  await a.tunggu('mulai');
  await a.tunggu('g');
  a.ws.send(Buffer.alloc(300_000, 7)); // tidak diminta: diabaikan, sambungan tetap hidup
  a.kirim({ t: 'p', isi: 'x' });
  assert.deepEqual((await a.tunggu('g', (p) => p.p)).p, [[0, 'x']]);
});

test('pesan rusak atau berlebihan hanya memutus pengirimnya', async (t) => {
  const { port, n } = await nyalakan(t);
  const a = await sambung(port, 'Ayu', kunci('a'));
  const b = await sambung(port, 'Bima', kunci('b'));
  const c = await sambung(port, 'Citra', kunci('c'));
  const putus = (x) => new Promise((ok) => { x.ws.onclose = ok; });
  const [pa, pb] = [putus(a), putus(b)];
  a.ws.send('{bukan json');
  for (let i = 0; i < 500; i++) b.kirim({ t: 'siap' });
  await pa;
  await pb;
  c.kirim({ t: 'buat', kursi: [{ kerajaan: '../x' }, {}] });
  assert.match((await c.tunggu('galat')).pesan, /tidak sah/);
  c.kirim({ t: 'buat', kursi: KURSI });
  await c.tunggu('ruang');
  assert.equal(n.kesehatan().online, 1);
});

test('alamat lain di server yang sama tidak disentuh', async (t) => {
  const { port } = await nyalakan(t);
  assert.equal(await (await fetch(`http://127.0.0.1:${port}/`)).text(), 'game lain');
  await assert.rejects(new Promise((ok, gagal) => {
    const ws = new WebSocket(`ws://127.0.0.1:${port}/ws-karam`);
    ws.onopen = ok;
    ws.onerror = () => gagal(new Error('ditolak'));
  }));
});

test('bingkai tanpa topeng ditolak', async (t) => {
  const { port } = await nyalakan(t);
  const s = net.connect(port, '127.0.0.1');
  s.write(`GET ${ALAMAT} HTTP/1.1\r\nHost: x\r\nUpgrade: websocket\r\nConnection: Upgrade\r\nSec-WebSocket-Version: 13\r\nSec-WebSocket-Key: dGhlIHNhbXBsZSBub25jZQ==\r\n\r\n`);
  const kepala = await new Promise((ok) => s.once('data', (d) => ok(String(d))));
  assert.match(kepala, /s3pPLMBiTxaQ9kYGzzhZRbK\+xOo=/);
  s.write(Buffer.from([0x81, 0x01, 0x41]));
  await new Promise((ok) => s.once('close', ok));
});
