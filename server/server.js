'use strict';
// Menjalankan server multiplayer sendirian: `node server.js`, port dari PORT atau SERVER_PORT.
const http = require('node:http');
const { buat } = require('./nusantara');

const nusantara = buat();
const server = http.createServer((req, res) => {
  const alamat = String(req.url).split('?')[0];
  if (alamat === '/health') {
    res.writeHead(200, { 'Content-Type': 'application/json' });
    return res.end(JSON.stringify({ ok: true, nusantara: nusantara.kesehatan() }));
  }
  res.writeHead(alamat === '/' ? 200 : 404, { 'Content-Type': 'text/plain; charset=utf-8' });
  res.end(alamat === '/' ? 'Server Age of Nusantara' : 'Tidak ditemukan');
});
server.on('upgrade', (req, soket, awal) => { if (!nusantara.naik(req, soket, awal)) soket.destroy(); });
const port = Number(process.env.PORT || process.env.SERVER_PORT || 38886);
server.listen(port, () => console.log(`Age of Nusantara di port ${server.address().port}`));
