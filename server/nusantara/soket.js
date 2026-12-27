'use strict';
// WebSocket sisi server (RFC 6455) tanpa pustaka tambahan: teks, biner, ping, dan pecahan pesan.
const { createHash } = require('node:crypto');

const GUID = '258EAFA5-E914-47DA-95CA-C5AB0DC85B11';
const TEKS = 1, BINER = 2, TUTUP = 8, PING = 9, PONG = 10;

class Soket {
  /** [penerima]: { teks(string), biner(Buffer), tutup() }. */
  constructor(soket, batas) {
    this.soket = soket;
    this.batas = batas;
    this.sisa = Buffer.alloc(0);
    this.pecahan = [];
    this.besarPecahan = 0;
    this.jenisPecahan = 0;
    this.terbuka = true;
    this.terakhir = Date.now();
    this.penerima = null;
    soket.setNoDelay(true);
    soket.setTimeout(0);
    soket.on('data', (d) => this.#terima(d));
    soket.on('error', () => this.putus());
    soket.on('close', () => this.putus());
    soket.on('end', () => this.putus());
  }

  /** Byte yang belum terkirim: penerima yang macet diputus oleh pemakainya. */
  get tertunda() { return this.soket.writableLength; }

  kirim(isi) {
    if (typeof isi === 'string') this.#bingkai(TEKS, Buffer.from(isi, 'utf8'));
    else this.#bingkai(BINER, isi);
  }

  ping() { this.#bingkai(PING, Buffer.alloc(0)); }

  tutup(kode = 1000) {
    if (!this.terbuka) return;
    const b = Buffer.alloc(2);
    b.writeUInt16BE(kode);
    this.#bingkai(TUTUP, b);
    this.soket.end();
    this.putus();
  }

  putus() {
    if (!this.terbuka) return;
    this.terbuka = false;
    // Yang sudah ditulis (mis. pesan penutup) masih sempat dikirim.
    setTimeout(() => this.soket.destroy(), 1000).unref();
    this.penerima?.tutup();
  }

  #bingkai(jenis, isi) {
    if (!this.terbuka || this.soket.destroyed) return;
    const n = isi.length;
    const kepala = Buffer.alloc(n < 126 ? 2 : n < 65536 ? 4 : 10);
    kepala[0] = 0x80 | jenis;
    if (n < 126) kepala[1] = n;
    else if (n < 65536) { kepala[1] = 126; kepala.writeUInt16BE(n, 2); }
    else { kepala[1] = 127; kepala.writeBigUInt64BE(BigInt(n), 2); }
    this.soket.cork();
    this.soket.write(kepala);
    if (n) this.soket.write(isi);
    this.soket.uncork();
  }

  #terima(data) {
    if (!this.terbuka) return;
    this.terakhir = Date.now();
    this.sisa = this.sisa.length ? Buffer.concat([this.sisa, data]) : data;
    while (this.terbuka) {
      const s = this.sisa;
      if (s.length < 2) return;
      const akhir = (s[0] & 0x80) !== 0;
      const jenis = s[0] & 0x0f;
      let n = s[1] & 0x7f;
      let letak = 2;
      if (n === 126) {
        if (s.length < 4) return;
        n = s.readUInt16BE(2);
        letak = 4;
      } else if (n === 127) {
        if (s.length < 10) return;
        const besar = s.readBigUInt64BE(2);
        if (besar > BigInt(this.batas)) return this.tutup(1009);
        n = Number(besar);
        letak = 10;
      }
      // Pesan dari pemain wajib bertopeng, tanpa bit cadangan.
      if ((s[1] & 0x80) === 0 || (s[0] & 0x70) !== 0) return this.tutup(1002);
      if (n + this.besarPecahan > this.batas) return this.tutup(1009);
      if (s.length < letak + 4 + n) return;
      const topeng = s.subarray(letak, letak + 4);
      const isi = Buffer.from(s.subarray(letak + 4, letak + 4 + n));
      for (let i = 0; i < n; i++) isi[i] ^= topeng[i & 3];
      this.sisa = s.subarray(letak + 4 + n);
      this.#olah(jenis, akhir, isi);
    }
  }

  #olah(jenis, akhir, isi) {
    if (jenis === PING) return this.#bingkai(PONG, isi);
    if (jenis === PONG) return;
    if (jenis === TUTUP) return this.tutup();
    if (jenis === TEKS || jenis === BINER) {
      if (this.pecahan.length) return this.tutup(1002);
      this.jenisPecahan = jenis;
    } else if (jenis !== 0 || !this.pecahan.length) return this.tutup(1002);
    this.pecahan.push(isi);
    this.besarPecahan += isi.length;
    if (!akhir) return;
    const utuh = this.pecahan.length === 1 ? isi : Buffer.concat(this.pecahan);
    this.pecahan = [];
    this.besarPecahan = 0;
    if (this.jenisPecahan === TEKS) this.penerima?.teks(utuh.toString('utf8'));
    else this.penerima?.biner(utuh);
  }
}

/** Selesaikan jabat tangan; null bila permintaannya bukan WebSocket yang sah. */
function jabatTangan(permintaan, soket, awal, batas) {
  const kunci = permintaan.headers['sec-websocket-key'];
  const sah = permintaan.method === 'GET' && kunci && permintaan.headers['sec-websocket-version'] === '13' &&
    String(permintaan.headers.upgrade).toLowerCase() === 'websocket';
  if (!sah) {
    soket.end('HTTP/1.1 400 Bad Request\r\nConnection: close\r\n\r\n');
    return null;
  }
  const balas = createHash('sha1').update(kunci + GUID).digest('base64');
  soket.write('HTTP/1.1 101 Switching Protocols\r\nUpgrade: websocket\r\nConnection: Upgrade\r\n' +
    `Sec-WebSocket-Accept: ${balas}\r\n\r\n`);
  const s = new Soket(soket, batas);
  if (awal && awal.length) setImmediate(() => soket.emit('data', awal));
  return s;
}

module.exports = { jabatTangan };
