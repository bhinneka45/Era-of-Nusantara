#!/usr/bin/env python3
"""Pedagang jalan kaki dari pasar: dipikul, menuntun kuda beban, atau mengiringi pedati kerbau.

Dari akar repositori: python3 tools/gambar_pedagang.py, sekitar semenit.
Nama gambarnya pedagang_{jenis}_{bingkai}_{arah}; bingkai 0 = diam, 1..8 = melangkah.
"""
import math, multiprocessing, os, sys
import numpy as np

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import buat_gambar
from buat_gambar import JALAN, R, Model, kerbau, render, tempelkan, warga, warnai

JENIS = ('pikul', 'kuda', 'pedati')
ROTAN, KAYU, GELAP, TALI = (178, 134, 76), (122, 84, 48), (70, 48, 32), (198, 170, 118)
MERAH, NILA, HIJAU, KUNYIT, GONI = (176, 50, 42), (54, 78, 138), (60, 122, 84), (224, 164, 48), (190, 164, 112)

def orang(fase):
    return warga(fase, 'sriwijaya', satuan='pedagang')

def keranjang(m, x, y, z, isi, r=0.095):
    """Keranjang rotan berisi dagangan, dasarnya di z."""
    m.kerucut(x, y, z, r * 0.68, r, r * 0.95, ROTAN, 10)
    m.kerucut(x, y, z + r * 0.9, r * 1.06, r * 1.06, 0.016, GELAP, 10)
    for dx, dy, w in ((0, 0, 1.1), (0.5, 0.2, 0.9), (-0.45, -0.25, 1.0), (-0.2, 0.5, 0.85), (0.2, -0.5, 1.15)):
        m.bola(x + dx * r, y + dy * r, z + r * 1.05 + (0.03 if dx == 0 else 0), r * 0.42, r * 0.42, r * 0.42, warnai(isi, w), 7, 5)

def gulungan(m, x, y, z, w, panjang=0.2):
    """Gulungan kain melintang sepanjang x."""
    m.batang((x - panjang / 2, y, z), (x + panjang / 2, y, z), 0.036, w, 8)
    for dx in (-panjang / 4, panjang / 4):
        m.batang((x + dx - 0.008, y, z), (x + dx + 0.008, y, z), 0.039, TALI, 8)

def guci(m, x, y, z, w):
    m.bola(x, y, z + 0.075, 0.072, 0.072, 0.078, w, 10, 6)
    m.kerucut(x, y, z + 0.135, 0.035, 0.026, 0.04, w, 8)
    m.kerucut(x, y, z + 0.17, 0.032, 0.042, 0.015, warnai(w, 0.75), 8)

def pikul(fase):
    """Pikulan di bahu kanan: keranjang rempah di depan, buntalan kain dan guci di belakang."""
    m = orang(fase)
    langkah = 2 * math.pi * (fase - 1) / JALAN
    naik = 0 if fase == 0 else 0.012 * abs(math.sin(langkah))
    ayun = 0 if fase == 0 else 0.035 * math.sin(langkah)
    y, z = -0.095, 0.345 + naik
    lentur = 0 if fase == 0 else 0.022 * math.cos(2 * langkah)
    titik = [(-0.4, y, z - 0.035 + lentur), (-0.18, y, z - 0.003), (0.0, y, z + 0.012), (0.18, y, z - 0.003), (0.4, y, z - 0.035 + lentur)]
    for a, b in zip(titik, titik[1:]):
        m.batang(a, b, 0.017, (150, 112, 62), 6)
    for x, geser, belakang in ((0.39, ayun, False), (-0.39, -ayun, True)):
        atas, dasar = z - 0.035 + lentur, 0.08 + naik + lentur
        for dx, dy in ((0.08, 0), (-0.08, 0), (0, 0.08), (0, -0.08)):
            m.batang((x, y, atas), (x + geser + dx, y + dy, dasar + 0.085), 0.006, TALI, 4)
        if belakang:
            keranjang(m, x + geser, y, dasar, GONI)
            m.bola(x + geser - 0.02, y, dasar + 0.14, 0.075, 0.075, 0.062, NILA, 10, 7)
            m.bola(x + geser - 0.02, y, dasar + 0.2, 0.02, 0.02, 0.02, KUNYIT, 6, 4)
            guci(m, x + geser + 0.055, y - 0.035, dasar + 0.06, (150, 92, 60))
        else:
            keranjang(m, x + geser, y, dasar, MERAH, 0.105)
    return m

def kuda_beban(jalan):
    """Kuda kecil bermuatan, menghadap +x. jalan = 0..1 dalam satu langkah, None = diam."""
    m = Model()
    bulu, surai = (156, 104, 62), (62, 42, 30)
    a = 0 if jalan is None else jalan * math.tau
    naik = 0 if jalan is None else 0.012 * abs(math.sin(a))
    for x, y, fase in ((0.2, 0.075, 0), (0.2, -0.075, math.pi), (-0.22, 0.08, math.pi * 1.5), (-0.22, -0.08, math.pi * 0.5)):
        maju = 0 if jalan is None else 0.09 * math.sin(a + fase)
        atas = 0 if jalan is None else 0.06 * max(0, math.cos(a + fase))
        lutut = (x + maju * 0.45 + (0.02 if x > 0 else -0.03), y, 0.19 + naik + atas * 0.6)
        m.batang((x, y, 0.37 + naik), lutut, 0.046, bulu, 8)
        m.batang(lutut, (x + maju, y, 0.05 + atas), 0.027, warnai(bulu, 0.7), 7)
        m.kerucut(x + maju, y, atas, 0.036, 0.028, 0.05, (48, 38, 32), 8)
    m.bola(0, 0, 0.42 + naik, 0.28, 0.125, 0.13, bulu, 16, 10)
    m.bola(-0.18, 0, 0.44 + naik, 0.14, 0.13, 0.13, bulu, 12, 8)
    k = np.array((0.45, 0, 0.66 + naik * 1.6))
    m.batang((0.19, 0, 0.45 + naik), (0.34, 0, 0.6 + naik), 0.088, bulu, 10)
    m.batang((0.32, 0, 0.57 + naik), k - (0.04, 0, 0), 0.064, bulu, 10)
    m.bola(*k, 0.074, 0.055, 0.062, bulu, 10, 8)
    m.batang(k + (0.02, 0, -0.01), k + (0.14, 0, -0.1), 0.043, bulu, 9)
    m.bola(*(k + (0.145, 0, -0.102)), 0.042, 0.038, 0.038, warnai(bulu, 0.65), 8, 6)
    for s in (-1, 1):
        m.kerucut(k[0] - 0.02, s * 0.03, k[2] + 0.045, 0.02, 0.002, 0.065, bulu, 6)
        m.bola(k[0] + 0.05, s * 0.048, k[2] + 0.012, 0.012, 0.009, 0.012, (20, 14, 10), 6, 4)
    m.batang(k + (0.09, -0.044, -0.04), k + (0.09, 0.044, -0.04), 0.012, MERAH, 5)
    for i in range(8):
        f = i / 7
        p = np.array((0.16 + 0.25 * f, 0, 0.58 + 0.15 * f + naik))
        m.batang(p, p + (-0.05, 0.03 * (-1) ** i, -0.035), 0.024, surai, 5)
    kibas = 0.04 * math.sin(a)
    m.batang((-0.3, 0, 0.49 + naik), (-0.39, kibas, 0.4), 0.03, surai, 6)
    m.batang((-0.39, kibas, 0.4), (-0.43, kibas * 1.6, 0.2), 0.036, surai, 6)
    # alas pelana, dua keranjang di lambung, dan muatan di punggung
    for s in (-1, 1):
        m.kotak(-0.17, s * 0.105 - 0.016, 0.34 + naik, 0.11, s * 0.105 + 0.016, 0.52 + naik, MERAH)
        m.kotak(-0.17, s * 0.105 - 0.02, 0.34 + naik, 0.11, s * 0.105 + 0.02, 0.362 + naik, KUNYIT)
        keranjang(m, -0.06, s * 0.2, 0.3 + naik, KUNYIT if s > 0 else HIJAU, 0.105)
        m.batang((-0.06, s * 0.2, 0.41 + naik), (-0.04, 0, 0.57 + naik), 0.009, TALI, 4)
    m.bola(-0.06, 0, 0.59 + naik, 0.15, 0.1, 0.085, GONI, 12, 7)
    gulungan(m, -0.05, -0.04, 0.68 + naik, NILA, 0.26)
    gulungan(m, -0.05, 0.045, 0.675 + naik, MERAH, 0.24)
    for x in (-0.12, 0.02):
        m.batang((x, -0.11, 0.56 + naik), (x, 0, 0.72 + naik), 0.007, TALI, 4)
        m.batang((x, 0.11, 0.56 + naik), (x, 0, 0.72 + naik), 0.007, TALI, 4)
    return m

def kuda(fase):
    m = Model()
    tempelkan(m, kuda_beban(None if fase == 0 else (fase - 1) / JALAN), -0.14, 0.03, 0)
    o = orang(fase)
    tempelkan(m, o, 0.36, -0.13, 0)
    naik = 0 if fase == 0 else 0.012 * abs(math.sin((fase - 1) / JALAN * math.tau))
    m.batang((0.49, -0.23, 0.34 + naik), (0.4, 0.0, 0.55 + naik), 0.008, TALI, 4)      # tali penuntun
    return m

def roda(m, x, y, putar):
    r, z = 0.185, 0.19
    titik = [(x + r * math.cos(t), y, z + r * math.sin(t)) for t in np.linspace(0, math.tau, 17)]
    for a, b in zip(titik, titik[1:]):
        m.batang(a, b, 0.024, GELAP, 6)
    for i in range(8):
        t = putar + i * math.tau / 8
        m.batang((x, y, z), (x + r * math.cos(t), y, z + r * math.sin(t)), 0.012, KAYU, 5)
    m.bola(x, y, z, 0.035, 0.045, 0.035, (196, 146, 70), 8, 5)

def pedati(fase):
    """Pedati beratap anyaman ditarik kerbau, pedagangnya berjalan di samping."""
    m = Model()
    jalan = None if fase == 0 else (fase - 1) / JALAN
    tempelkan(m, kerbau(jalan=jalan), 0.38, 0, 0, 0.82, 0.82)
    putar = 0 if fase == 0 else -(fase - 1) / JALAN * math.tau / 8 * 3
    for y in (-0.22, 0.22):
        roda(m, -0.34, y, putar)
    m.batang((-0.34, -0.22, 0.19), (-0.34, 0.22, 0.19), 0.02, KAYU, 6)
    m.kotak(-0.62, -0.18, 0.22, -0.06, 0.18, 0.27, KAYU)
    for y in (-0.17, 0.17):
        m.batang((-0.1, y, 0.25), (0.46, y * 0.75, 0.33), 0.02, KAYU, 6)      # boom
        m.kotak(-0.62, y - 0.016, 0.27, -0.06, y + 0.016, 0.35, warnai(KAYU, 1.15))
        for x in (-0.56, -0.12):
            m.batang((x, y, 0.33), (x, y, 0.52), 0.014, GELAP, 5)
    m.batang((0.44, -0.17, 0.43), (0.44, 0.17, 0.43), 0.026, GELAP, 8)        # pasangan di tengkuk kerbau
    # dagangan di bak
    for x, y, w in ((-0.5, -0.07, GONI), (-0.38, 0.08, GONI), (-0.22, -0.08, MERAH)):
        m.bola(x, y, 0.36, 0.09, 0.085, 0.085, w, 10, 7)
    guci(m, -0.16, 0.07, 0.27, (132, 168, 146))
    gulungan(m, -0.48, 0.07, 0.4, NILA, 0.2)
    # atap anyaman melengkung
    n = 8
    for i in range(n):
        a, b = math.pi * i / n, math.pi * (i + 1) / n
        p = lambda x, t: (x, 0.21 * math.cos(t), 0.52 + 0.13 * math.sin(t))
        for j in range(5):
            x0, x1 = -0.64 + j * 0.12, -0.52 + j * 0.12
            m.segiempat(p(x0, a), p(x1, a), p(x1, b), p(x0, b), warnai((196, 160, 92), 1.12 if (i + j) % 2 else 0.86))
    for x in (-0.64, -0.04):
        for i in range(n):
            a, b = math.pi * i / n, math.pi * (i + 1) / n
            m.batang((x, 0.215 * math.cos(a), 0.52 + 0.135 * math.sin(a)), (x, 0.215 * math.cos(b), 0.52 + 0.135 * math.sin(b)), 0.014, GELAP, 5)
    tempelkan(m, orang(fase), 0.16, -0.34, 0)
    m.tri = [(p + np.array((0.04, 0, 0)), w) for p, w in m.tri]
    return m.skala(0.9, 0.9)

BUAT = {'pikul': pikul, 'kuda': kuda, 'pedati': pedati}

def _satu(t):
    jenis, fase, arah = t
    m = BUAT[jenis](fase)
    m.putar(arah * math.pi / 4)
    gambar = render(m, 224, 176, 112, 112, bayang={'pikul': 0.5, 'kuda': 0.75, 'pedati': 0.85}[jenis], derau=6)
    x0, y0, x1, y1 = gambar.getchannel('A').getbbox()
    gambar = gambar.crop((x0, y0, x1, y1))
    nama = f'pedagang_{jenis}_{fase}_{arah}'
    gambar.save(f'{buat_gambar.KELUAR}/{nama}.webp', quality=84, alpha_quality=84, method=6)
    return f'{nama} {112 * R - x0} {112 * R - y0} {gambar.width} {gambar.height}'

if __name__ == '__main__':
    daftar = [(j, f, a) for j in JENIS for f in range(JALAN + 1) for a in range(8)]
    with multiprocessing.Pool() as kolam:
        baru = kolam.map(_satu, daftar, chunksize=2)
    berkas = f'{buat_gambar.KELUAR}/jangkar.txt'
    nama = {b.split()[0] for b in baru}
    lama = open(berkas).read().splitlines()
    open(berkas, 'w').write('\n'.join([b for b in lama if b.split()[0] not in nama] + baru) + '\n')
    print(f'{len(baru)} gambar')
