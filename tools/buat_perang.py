#!/usr/bin/env python3
"""Tanda serangan (seruan trompet tanduk) dan musik perang tiap kerajaan: tanda_<kode>.ogg dan musik_perang_<kode>.ogg.

Alatnya rekaman CC0 (VCSL, lihat ASET.md), sama dengan buat_musik.py; trompet tanduk dan bilah logam dibuat sendiri.
Dari akar repositori (perlu numpy dan ffmpeg):
  python3 tools/buat_perang.py FOLDER     (FOLDER berisi vcsl/)
Tanpa serunai, puik-puik, dan rebab gesek (pemilik: jangan ada bunyi mirip harmonika).
"""
import os, sys
import numpy as np
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import buat_musik as bm
bs = bm.bs
bs.SUMBER = sys.argv[1]
R = bs.R

L = dict(bm.LAGU)
L['sriwijaya'] = bm.lagu(104, 'A4', bm.MINOR,
    ["5 . . 4 3 . 2 3", "1 . . . 2 3 4 .", "5 . 6 5 4 . 3 .", "2 . . . . . 5, ."],
    ["8 . . 7 5 . . .", "6 . 5 4 5 . . .", "4 . 5 6 5 4 3 4", "5 . . . . . . ."],
    [('lagu', 'rebab', .3, .2), ('lagu', 'harpa', .3, -.3)], [('dum', (0, 4), .5, -.1), ('tak', (3, 6, 7), .3, .3)])
L['melayu'] = bm.lagu(112, 'D4', (0, 2, 3, 5, 7, 8, 11),
    ["1 . 2 3 5 . 4 3", "2 . 1 7, 1 . . .", "5 . 6 5 4 3 4 .", "3 2 1 . 2 . . ."],
    ["8 . 7 6 5 . . .", "6 5 4 3 4 . . .", "3 . 4 5 6 5 4 3", "2 . 3 2 1 . . ."],
    [('lagu', 'petik', .34, -.2), ('lagu', 'suling', .26, .25)], [('ketip', (0, 3, 6), .4, -.3), ('tak', (2, 5, 7), .3, .3)])

# kode: (ketuk, pola perang, bunyi penanda, nada penanda)
W = {'sriwijaya': (138, 0, 'genta', None), 'melayu': (146, 1, 'gong', None), 'pasai': (150, 2, 'serunai', 'A4'),
     'pajajaran': (132, 3, 'karinding', 'E2'), 'mataram': (126, 4, 'genta', None), 'majapahit': (136, 5, 'gong_besar', 'D2'),
     'bali': (160, 1, 'simbal', None), 'selaparang': (148, 5, 'bedug', None), 'bima': (156, 0, 'serunai', 'G4'),
     'umalulu': (142, 3, 'kayu_rendah', None), 'larantuka': (168, 4, 'gong', None), 'wehali': (154, 2, 'kerincing', None),
     'tanjungpura': (134, 0, 'gong', None), 'dipa': (130, 3, 'gong_besar', 'F2'), 'kutai': (128, 4, 'kayu', None),
     'gowa': (164, 1, 'puikpuik', 'D5'), 'luwu': (130, 2, 'kayu', None), 'ternate': (140, 5, 'triton', 'G3'),
     'jailolo': (152, 3, 'kayu', None), 'sahulau': (144, 2, 'triton', 'D3'), 'onin': (136, 0, 'triton', 'G3')}
# pola: (dentum, isi, tingkah) dalam seperdelapan
POLA = [((0, 3, 4, 7), (2, 6), (1, 1.5, 5, 5.5)), ((0, 2.5, 4, 6.5), (1.5, 3, 5.5, 7), (.5, 2, 4.5, 6)),
        ((0, 1.5, 3, 4, 5.5), (2, 6, 7), (.5, 3.5, 6.5, 7.5)), ((0, 4, 5), (2, 3, 6, 7), (1, 1.5, 3.5, 7.5)),
        ((0, 2, 4, 6), (3, 7, 7.5), (1, 5, 5.5)), ((0, 3, 6), (2, 4, 5, 7), (1.5, 4.5, 6.5, 7.5))]

# Tanpa bunyi yang mirip harmonika: serunai, puik-puik, dan rebab gesek diganti.
GANTI = {'serunai': 'suling', 'puikpuik': 'bonang', 'rebab': 'harpa'}
for k, v in list(L.items()):
    lapis = [(x[0], GANTI.get(x[1], x[1]), *x[2:]) for x in v['lapis']]
    if k == 'ternate': lapis = [(x[0], 'kecapi' if x[1] == 'harpa' else x[1], *x[2:]) for x in lapis]
    L[k] = dict(v, lapis=lapis)
for k in ('pasai', 'bima'):
    W[k] = (W[k][0], W[k][1], 'gong' if k == 'pasai' else 'kayu_rendah', None)
W['gowa'] = (W['gowa'][0], W['gowa'][1], 'bedug', None)

def penanda(nm, nada, detik=2.4):
    if nm == 'gong_besar': return bm.gong_besar(bs.midi(nada))
    if nm == 'triton': return bm.triton(bs.midi(nada), detik)
    if nm == 'karinding': return bm.karinding(bs.midi(nada), 1.2)
    if nm in ('serunai', 'puikpuik'): return bm.ALAT[nm](bs.midi(nada), 1.1)
    return bm.pukul(nm)

def bunyi_drum(s):
    """Gendang khas kerajaan itu, dari yang rendah ke tingkah."""
    nama = [g[0] for g in s['gendang'] if g[0] not in ('simbal', 'kerincing')]
    nama += ['dum', 'tak', 'klik']
    return nama[0], nama[1], nama[2]

def pemimpin(s):
    a = [x[1] for x in s['lapis'] if x[0] == 'lagu']
    b = next((n for n in a[1:] + [x[1] for x in s['lapis'][::-1]] + ['petik', 'suling'] if n != a[0]))
    return a[0], b

def perang(kode):
    s = L[kode]; ketuk, pola, tanda, ntanda = W[kode]
    bar = s.get('bar', 8); l = bm.Lagu(kode, ketuk, bar)
    tangga, akar = s['tangga'], bs.midi(s['akar'])
    utama, kedua = pemimpin(s); d1, d2, d3 = bunyi_drum(s)
    p = POLA[pola]
    lima = min(tangga, key=lambda x: abs(x - 7))
    frasa = [s['frasa']['A'], s['frasa']['A'], s['frasa']['B'], s['frasa']['A']]
    ke = 0
    for bagian, f in enumerate(frasa):
        for i, baris in enumerate(f):
            awal = ke * bar
            nada = bm.baca_lagu(baris, tangga, akar)
            bm.bunyikan(l, awal, nada, utama, .34, .12)
            if bagian >= 1:
                bm.bunyikan(l, awal, nada, kedua, .18, -.35, -1 if bagian < 3 else 1)
            for j in range(bar):   # derap nada rendah: dasar - dasar - kelima
                n = akar - 24 + (lima if j % 4 == 3 else 0)
                l.tambah(awal + j, bm.tali(n + 12, l.k * 1.3, 4), .26 if j % 2 == 0 else .15, -.1, .002)
            for nm, pos, kuat, letak, mulai in ((d1, p[0], .55, -.2, 0), (d2, p[1], .34, .3, 0), (d3, p[2], .2, -.45, 1)):
                if bagian >= mulai:
                    for j in pos:
                        if j < bar: l.tambah(awal + j, bm.pukul(nm), kuat, letak, .003)
            l.tambah(awal, bm.pukul('bedug'), .42, 0.0, .002)
            if bagian >= 2: l.tambah(awal + bar // 2, bm.pukul('bedug'), .3, 0.0, .002)
            if i == len(f) - 1:    # gulungan menuju bagian berikutnya
                for y in range(8):
                    l.tambah(awal + bar - 4 + y / 2, bm.pukul(d2 if y % 2 else d1), .18 + .05 * y, .15, .002)
            if i == 0:
                l.tambah(awal, penanda(tanda, ntanda), .36 if tanda != 'simbal' else .2, 0.0)
            ke += 1
    return bs.lingkar(l.isi, ke * bar * l.k)

def tanduk(f, detik, benih):
    """Trompet tanduk: naik ke nadanya di awal, makin terang saat ditiup keras, tanpa getar, berdua sedikit sumbang."""
    t = np.arange(int(R * detik)) / R
    acak = np.random.default_rng(benih)
    env = np.clip(t / .09, 0, 1) * np.clip((detik - t) / .16, 0, 1) * (.82 + .18 * np.clip(t / detik, 0, 1))
    s = np.zeros(len(t))
    for sumbang, kuat in ((1.0, 1.0), (1.006, .55)):
        fase = 2 * np.pi * np.cumsum(f * sumbang * (1 - .09 * np.exp(-t * 22))) / R
        for h in range(1, int(min(24, 6000 / f)) + 1):
            warna = (1 / h ** .7) * np.exp(-((h * f - 750) / 900) ** 2) + .12 / h
            s += kuat * warna * np.sin(h * fase) * env ** (1 + h * .12)
    napas = np.convolve(acak.normal(0, 1, len(t)), np.ones(12) / 12, 'same')
    s = np.tanh(1.6 * s / (np.abs(s).max() + 1e-9)) + .05 * napas * env
    return s / (np.abs(s).max() + 1e-9)

# ragam seruan: (mulai, lama, kelipatan nada: 1 = pokok, 1.5 = kelima)
SERUAN = [((0, .45, 1), (.55, 1.9, 1.5)), ((0, .3, 1), (.36, .3, 1), (.72, 2.0, 1.5)), ((0, 1.1, 1), (1.2, 1.6, 1.5)),
          ((0, .5, 1.5), (.58, .5, 1), (1.16, 1.6, 1.5)), ((0, .24, 1), (.3, .24, 1), (.6, .24, 1), (.9, 1.8, 1.333))]

def tanda_serang(kode):
    """Seruan trompet tanduk, ditutup hentakan gendang khas kerajaan."""
    s = L[kode]; i = list(W).index(kode)
    _, _, tanda, ntanda = W[kode]
    d1 = bunyi_drum(s)[0]
    nada = bs.midi(s['akar'])
    while nada > 57: nada -= 12
    while nada < 50: nada += 12
    f = bm.hz(nada + (0, 0, 2, -2, 3, -3)[i % 6])
    x = [(w, tanduk(f * k, p, i * 10 + j), .8) for j, (w, p, k) in enumerate(SERUAN[i % len(SERUAN)])]
    akhir = max(w + len(b) / R for w, b, _ in x)
    x += [(0, bm.pukul('bedug'), .35)]
    n = int(R * (akhir + .1)); h = np.zeros(n)
    for w, b, k in x:
        a = int(R * w); b = b[:n - a]
        h[a:a + len(b)] += b * k
    h /= np.percentile(np.abs(h), 99.7)
    ekor = int(R * .25); h[-ekor:] *= np.linspace(1, 0, ekor) ** 2
    return np.tanh(h * .8)

for kode in W:
    bs.simpan(f'tanda_{kode}', tanda_serang(kode), .9, 4)
    bs.simpan(f'musik_perang_{kode}', perang(kode), .9, 3)
    print(kode, end=' ', flush=True)
