#!/usr/bin/env python3
"""Alun-alun, pasar dan pedagangnya, sumur kotor, serta gerak orang yang bercakap.

Sebagian besar diambil dari repositori asal (bhinneka45) dan disesuaikan: tugu, balai, payung, dan panji
alun-alun digambar untuk tiap kerajaan menurut warna dan atap rumahnya, dan lantainya menurut batunya.
Orang dan pasar memakai rumpun Sriwijaya atau Melayu, kainnya diwarnai game.
Dari akar repositori: python3 tools/gambar_kota.py [awal nama ...], sekitar dua menit untuk semuanya
"""
import math, multiprocessing, os, random, sys
import numpy as np

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import buat_gambar
from buat_gambar import (ISYARAT, JALAN, KURAS, PAKAIAN, R, Model, anak, atap_pelana, bata_kotak, obor_batu, perempuan, render,
                         rimbun, sumur, tempelkan, warga, warnai)
from gambar_kerajaan import ANDESIT, BATA, EMAS, GAYA, GELAP, IJUK, KARANG, RUMBIA, pasang_atap
from gambar_khas import WARNA

# ---------- alun-alun: 4 x 5 petak, titik asal = tengah lapangan, pusat kota di sisi -x ----------
# Lantai Kedatuan dan Kemaharajaan menurut batu yang lazim di daerahnya.
LANTAI = {'bata': ('sriwijaya', 'melayu', 'majapahit', 'pajajaran', 'bali', 'selaparang', 'tanjungpura', 'dipa', 'kutai', 'gowa'),
          'batu': ('mataram', 'bima', 'larantuka', 'luwu', 'sahulau', 'umalulu'),
          'karang': ('pasai', 'wehali', 'ternate', 'jailolo', 'onin')}

# Penanda di tengah lapangan. naga = prasasti berkepala naga, yupa = tugu batu persembahan, prasasti = batu
# bersurat bercungkup, menhir = batu tegak leluhur, bendera = tiang panji kesultanan bertatakan batu.
TUGU = {'sriwijaya': 'naga', 'melayu': 'naga', 'kutai': 'yupa', 'dipa': 'yupa', 'tanjungpura': 'yupa',
        'mataram': 'prasasti', 'majapahit': 'prasasti', 'pajajaran': 'prasasti', 'bali': 'prasasti',
        'umalulu': 'menhir', 'larantuka': 'menhir', 'wehali': 'menhir', 'luwu': 'menhir', 'sahulau': 'menhir', 'onin': 'menhir',
        'pasai': 'bendera', 'selaparang': 'bendera', 'bima': 'bendera', 'gowa': 'bendera', 'ternate': 'bendera', 'jailolo': 'bendera'}

def gaya(kode):
    """Atap dan batu [kode]; Sriwijaya dan Melayu tidak ada di GAYA karena rumahnya dibuat di buat_gambar.py."""
    if kode in GAYA: return GAYA[kode]
    return dict(GAYA['pasai'], lapis=0, w=RUMBIA if kode == 'melayu' else (150, 92, 50), w1=IJUK, batu=(168, 94, 66))

def selempang(kode):
    """Warna kedua: terang untuk kain gelap, gelap untuk kain terang."""
    return (236, 226, 200) if sum(WARNA[kode]) < 400 else (120, 44, 40)

def panji(m, x, y, tinggi, kain, emas):
    """Umbul-umbul di tiang bambu."""
    m.batang((x, y, 0), (x, y, tinggi), 0.018, (156, 128, 72))
    m.segitiga((x, y, tinggi), (x, y, tinggi * 0.45), (x + 0.26, y - 0.1, tinggi * 0.8), kain)
    m.bola(x, y, tinggi + 0.02, 0.03, 0.03, 0.03, emas, 8, 5)

def datar(m, x0, y0, x1, y1, w, z=0.0):
    m.segiempat((x0, y0, z), (x1, y0, z), (x1, y1, z), (x0, y1, z), w)

def bulat(m, x, y, rx, ry, w, z, n=7, putar=0.0):
    t = [(x + rx * math.cos(putar + 2 * math.pi * i / n), y + ry * math.sin(putar + 2 * math.pi * i / n), z) for i in range(n)]
    for i in range(n):
        m.segitiga((x, y, z), t[i], t[(i + 1) % n], w)

def batu_tegak(m, x, y, r, t, w):
    m.kerucut(x, y, 0, r, r * 0.55, t, w, 7)
    m.bola(x, y, t, r * 0.55, r * 0.55, 0.05, w, 7, 4)

def tugu_alun(kode, tahap):
    """Penanda tengah lapangan. Di zaman Wanua semuanya masih batu tegak dan panji; sesudahnya menurut TUGU."""
    m = Model()
    acak = random.Random(20 + tahap)
    kain, lain, batu = WARNA[kode], selempang(kode), gaya(kode)['batu']
    tua = warnai(batu, 0.74)
    if batu[0] - batu[2] > 50: batu = (152, 146, 134)      # daerah bata: batunya didatangkan
    jenis = TUGU[kode]
    if tahap == 0:
        for x, y, t, r in ((0, 0, 0.5, 0.11), (-0.28, 0.14, 0.3, 0.085), (0.2, -0.26, 0.24, 0.08))[:2 if jenis == 'bendera' else 3]:
            batu_tegak(m, x, y, r, t, batu)
        m.kerucut(0.24, 0.2, 0, 0.15, 0.14, 0.07, warnai(batu, 0.74), 9)
        panji(m, -0.45, -0.45, 0.8, kain, (112, 78, 46))
        return m
    s = 0.34 if tahap == 1 else 0.44
    if jenis != 'menhir':
        m.kotak(-s, -s, 0, s, s, 0.08, tua)
        m.kotak(-s * 0.7, -s * 0.7, 0.08, s * 0.7, s * 0.7, 0.15, batu)
    if jenis in ('naga', 'prasasti'):
        m.kotak(-0.07, -0.17, 0.15, 0.05, 0.17, 0.55, batu)
        for k in range(5):                                          # baris aksara
            m.kotak(0.05, -0.13, 0.22 + k * 0.058, 0.056, 0.13, 0.24 + k * 0.058, warnai(batu, 0.5))
    if jenis == 'naga':
        for i in range(5):                                          # kepala naga memayungi
            m.bola(-0.01, -0.16 + i * 0.08, 0.59 + (2 - abs(i - 2)) * 0.035, 0.05, 0.045, 0.05, tua, 8, 5)
    elif jenis == 'prasasti':                                       # cungkup beratap susun
        for x in (-0.2, 0.2):
            for y in (-0.24, 0.24): m.batang((x, y, 0.15), (x, y, 0.72), 0.022, GELAP)
        for k in range(tahap + 1):
            r = 0.36 - k * 0.1
            z = 0.7 + k * 0.13
            for a, b in (((-r, -r), (r, -r)), ((r, -r), (r, r)), ((r, r), (-r, r)), ((-r, r), (-r, -r))):
                m.segiempat((*a, z), (*b, z), (b[0] * 0.3, b[1] * 0.3, z + 0.13), (a[0] * 0.3, a[1] * 0.3, z + 0.13), warnai(gaya(kode)['w'], 1.0 - 0.08 * k))
        m.kerucut(0, 0, 0.82 + tahap * 0.13, 0.05, 0.0, 0.14, EMAS, 8)
    elif jenis == 'yupa':                                           # tiang batu berpuncak condong, makin banyak
        for x, y, t in ((0, 0, 0.72), (0.16, -0.2, 0.52), (-0.16, 0.2, 0.52))[:1 + 2 * (tahap - 1)] or ():
            m.kerucut(x, y, 0.12, 0.085, 0.07, t, batu, 8)
            m.bola(x + 0.02, y, 0.12 + t, 0.07, 0.07, 0.06, batu, 8, 5)
            m.kerucut(x, y, 0.12 + t * 0.62, 0.088, 0.086, 0.05, lain, 8)     # kain persembahan
    elif jenis == 'menhir':                                         # batu leluhur di lingkaran batu
        for k in range(12):
            a = k * math.tau / 12
            m.bola(s * math.cos(a), s * math.sin(a), 0.03, 0.075, 0.075, 0.055, warnai(tua, acak.uniform(0.85, 1.2)), 7, 4)
        batu_tegak(m, 0, 0, 0.14, 0.62 + 0.16 * tahap, batu)
        for x, y, t in ((0.2, -0.2, 0.42), (-0.2, 0.2, 0.42))[:tahap]: batu_tegak(m, x, y, 0.09, t, warnai(batu, 0.9))
        m.kotak(0.12, 0.06, 0, 0.34, 0.26, 0.1, tua)                # batu sesaji
        m.kerucut(0, 0, 0.34, 0.125, 0.118, 0.08, kain, 9)
    else:                                                           # bendera
        t = 1.15 + 0.15 * tahap
        m.kerucut(0, 0, 0.15, 0.1, 0.07, 0.12, tua, 8)
        m.batang((0, 0, 0.15), (0, 0, t), 0.024, (150, 112, 66))
        m.segiempat((0, 0, t - 0.03), (0.34, -0.13, t - 0.1), (0.34, -0.13, t - 0.36), (0, 0, t - 0.32), kain)
        m.segiempat((0.004, 0, t - 0.13), (0.344, -0.13, t - 0.2), (0.344, -0.13, t - 0.26), (0.004, 0, t - 0.2), lain)
        m.bola(0, 0, t + 0.02, 0.04, 0.04, 0.05, EMAS, 8, 5)
    if jenis != 'bendera':
        panji(m, -0.55, -0.4, 0.95, kain, EMAS)
        panji(m, -0.4, -0.55, 0.95, lain, EMAS)
    if tahap == 2:
        if jenis == 'bendera':                                      # sepasang meriam lela
            for y in (-0.26, 0.26):
                m.kotak(0.14, y - 0.06, 0.08, 0.34, y + 0.06, 0.15, GELAP)
                m.batang((0.08, y, 0.19), (0.42, y, 0.22), 0.04, (172, 124, 60), 8)
                m.bola(0.07, y, 0.19, 0.045, 0.045, 0.045, (150, 106, 52), 8, 5)
        elif jenis != 'menhir':                                     # sepasang arca singa
            for y in (-0.3, 0.3):
                m.kotak(0.2, y - 0.07, 0.08, 0.38, y + 0.07, 0.15, batu)
                m.bola(0.27, y, 0.2, 0.075, 0.06, 0.07, batu, 8, 6)
                m.bola(0.33, y, 0.29, 0.055, 0.055, 0.055, batu, 8, 6)
                m.bola(0.31, y, 0.3, 0.05, 0.068, 0.06, tua, 8, 5)
        m.batang((-0.25, 0.25, 0), (-0.25, 0.25, 1.0), 0.018, EMAS)    # payung bersusun
        for z, r in ((0.8, 0.22), (0.92, 0.15), (1.02, 0.09)):
            m.kerucut(-0.25, 0.25, z, r, 0.02, 0.07, kain if z < 0.9 else EMAS, 12)
    return m

def lantai_alun(bahan, tahap):
    """Lantai alun-alun: tanah padat bertepi batu kali (Wanua), pelataran bata, andesit, atau karang
    (Kedatuan), lalu berpola (Kemaharajaan). Disusun menghadap utara lalu diputar,
    sehingga candi ada di sisi -x dan gapura di sisi +x."""
    m = Model()
    acak = random.Random(40 + tahap)
    lx, ly = 2.46, 1.96
    if tahap == 0:
        sel = 0.11
        nx, ny = int(2 * lx / sel), int(2 * ly / sel)
        sx, sy = 2 * lx / nx, 2 * ly / ny
        for i in range(nx):
            for j in range(ny):
                pinggir = min(i, j, nx - 1 - i, ny - 1 - j)
                if pinggir == 0 and acak.random() < 0.4: continue
                x, y = -lx + i * sx, -ly + j * sy
                terang = 1.0 + 0.05 * (1 - min(1, math.hypot(x / lx, y / ly)))
                datar(m, x, y, x + sx, y + sy, warnai((168, 134, 92), terang * acak.uniform(0.94, 1.05)))
        for _ in range(420):
            x, y, r = acak.uniform(-lx, lx), acak.uniform(-ly, ly), acak.uniform(0.012, 0.028)
            bulat(m, x, y, r, r * 0.8, warnai((150, 130, 104), acak.uniform(0.75, 1.3)), 0.006, 5, acak.random())
        for _ in range(70):                                   # rumput di sela tanah
            x, y = acak.choice((-1, 1)) * acak.uniform(1.7, lx), acak.uniform(-ly, ly)
            for k in range(4):
                a = acak.uniform(-0.05, 0.05)
                m.segitiga((x + a, y - 0.012, 0), (x + a, y + 0.012, 0), (x + a * 1.6, y, acak.uniform(0.04, 0.07)), (112, 150, 62))
    else:
        dasar = {'bata': (164, 96, 68), 'batu': (132, 130, 124), 'karang': (196, 186, 160)}[bahan] if tahap == 1 else \
            {'bata': (156, 82, 60), 'batu': (120, 118, 114), 'karang': (186, 174, 146)}[bahan]
        datar(m, -lx, -ly, lx, ly, warnai(dasar, 0.66))
        j, y = 0, -ly
        while y < ly - 0.01:
            x = -lx - (j % 2) * 0.12
            while x < lx:
                a, b = max(-lx, x), min(lx, x + 0.24)
                if b - a > 0.03:
                    lumut = acak.random() < (0.07 if tahap == 1 else 0.02)
                    w = (128, 112, 70) if lumut else warnai(dasar, acak.uniform(0.9, 1.12))
                    datar(m, a + 0.008, y + 0.008, b - 0.008, min(ly, y + 0.12) - 0.008, w, 0.004)
                x += 0.24
            y += 0.12
            j += 1
    andesit = (150, 146, 138) if bahan == 'bata' else (176, 170, 156) if bahan == 'batu' else (150, 122, 92)
    sela = {'bata': (156, 82, 60), 'batu': (112, 104, 96), 'karang': (158, 116, 78)}[bahan]
    def ubin_batu(x0, y0, x1, y1, z=0.012, w=andesit, sel=0.25):
        nx, ny = max(1, round((x1 - x0) / sel)), max(1, round((y1 - y0) / sel))
        datar(m, x0, y0, x1, y1, warnai(w, 0.62), z - 0.003)
        for i in range(nx):
            for j in range(ny):
                sx, sy = (x1 - x0) / nx, (y1 - y0) / ny
                datar(m, x0 + i * sx + 0.012, y0 + j * sy + 0.012, x0 + (i + 1) * sx - 0.012, y0 + (j + 1) * sy - 0.012,
                      warnai(w, acak.uniform(0.9, 1.1)), z)
    if tahap == 0:                                            # batu pijakan dan lingkaran batu tugu
        for y in (-1.7, -1.33, -0.96, -0.6, 1.5, 1.83):
            bulat(m, acak.uniform(-0.04, 0.04), y, 0.17, 0.13, (146, 140, 128), 0.012, 8, acak.random())
        for k in range(22):
            a = 2 * math.pi * k / 22
            bulat(m, 0.82 * math.cos(a), 0.5 + 0.82 * math.sin(a), 0.085, 0.085, warnai((142, 136, 126), acak.uniform(0.85, 1.15)), 0.012, 7, a)
    elif tahap == 1:
        ubin_batu(-0.3, -1.9, 0.3, -0.35)
        ubin_batu(-0.3, 1.35, 0.3, 1.9)
        ubin_batu(-0.85, -0.35, 0.85, 1.35, sel=0.283)
    else:
        krem, emas = (206, 188, 150), (222, 176, 66)
        for r, w in ((1.62, krem), (1.54, sela), (1.36, andesit), (1.22, sela)):   # belah ketupat bersusun
            z = 0.008 + (1.7 - r) * 0.012
            m.segiempat((-r, 0.3, z), (0, 0.3 - r, z), (r, 0.3, z), (0, 0.3 + r, z), w)
        ubin_batu(-0.36, -1.9, 0.36, -0.5, 0.02)
        ubin_batu(-0.36, 1.45, 0.36, 1.9, 0.02)
        ubin_batu(-0.95, -0.45, 0.95, 1.45, 0.022, (160, 156, 148), 0.317)
        for x, y in ((-0.95, -0.45), (0.95, -0.45), (-0.95, 1.45), (0.95, 1.45), (-1.7, -1.2), (1.7, -1.2), (-1.7, 1.2), (1.7, 1.2)):
            bulat(m, x, y, 0.17, 0.17, krem, 0.028, 8)
            bulat(m, x, y, 0.08, 0.08, emas, 0.034, 8)
    # Tepian: batu kali atau batu andesit, terbuka di jalan masuk.
    def tepi(a, b):
        a, b = np.array(a, float), np.array(b, float)
        n = int(np.linalg.norm(b - a) / (0.14 if tahap == 0 else 0.3))
        for k in range(n):
            p, q = a + (b - a) * k / n, a + (b - a) * (k + 1) / n
            t = (p + q) / 2
            if abs(t[0]) < 0.5 and abs(abs(t[1]) - ly) < 0.1: continue
            if tahap == 0:
                r = acak.uniform(0.055, 0.082)
                m.bola(t[0], t[1], 0.012, r, r, r * 0.75, warnai((148, 142, 132), acak.uniform(0.8, 1.2)), 7, 4)
            else:
                tinggi, lebar = (0.07, 0.07) if tahap == 1 else (0.1, 0.085)
                datar_x = abs(b[0] - a[0]) > 0.1
                hx, hy = (abs(q[0] - p[0]) / 2 - 0.008, lebar) if datar_x else (lebar, abs(q[1] - p[1]) / 2 - 0.008)
                m.kotak(t[0] - hx, t[1] - hy, 0, t[0] + hx, t[1] + hy, tinggi, warnai(andesit, acak.uniform(0.9, 1.12)))
                if tahap == 2:
                    m.kotak(t[0] - hx * 0.55, t[1] - hy * 0.55, tinggi, t[0] + hx * 0.55, t[1] + hy * 0.55, tinggi + 0.025, (206, 188, 150))
    tepi((-lx, -ly), (lx, -ly)); tepi((-lx, ly), (lx, ly)); tepi((-lx, -ly), (-lx, ly)); tepi((lx, -ly), (lx, ly))
    m.putar(-math.pi / 2)
    return m

def gapura_alun(bahan, tahap):
    """Satu sisi gapura jalan masuk: tiang bambu berjanur, lalu pilar bata, andesit, atau karang."""
    m = Model()
    acak = random.Random(60 + tahap)
    if tahap == 0:
        bambu = (170, 142, 78)
        m.batang((0, 0, 0), (0, 0, 0.78), 0.032, bambu, 8)
        for z in (0.2, 0.42, 0.62):
            m.batang((0, 0, z), (0, 0, z + 0.02), 0.04, warnai(bambu, 0.6), 8)
        for k in range(7):                                    # janur
            a = 2 * math.pi * k / 7
            u, v = math.cos(a), math.sin(a)
            m.segitiga((0, 0, 0.8), (u * 0.11 - v * 0.035, v * 0.11 + u * 0.035, 0.76), (u * 0.19, v * 0.19, 0.5), (218, 206, 96))
        m.bola(0, 0, 0.81, 0.045, 0.045, 0.045, (200, 176, 70), 8, 5)
        return m
    bata, batu = {'bata': ((168, 94, 66), (158, 152, 142)), 'batu': (ANDESIT, (176, 170, 156)), 'karang': (KARANG, (158, 122, 88))}[bahan]
    k = 1.0 if tahap == 1 else 1.2
    m.kotak(-0.17, -0.14, 0, 0.17, 0.14, 0.07, warnai(batu, 0.85))
    bata_kotak(m, -0.12, -0.1, 0.07, 0.12, 0.1, 0.38 * k, bata, acak)
    m.kotak(-0.15, -0.125, 0.38 * k, 0.15, 0.125, 0.43 * k, batu)
    bata_kotak(m, -0.09, -0.075, 0.43 * k, 0.09, 0.075, 0.6 * k, bata, acak)
    m.kotak(-0.11, -0.095, 0.6 * k, 0.11, 0.095, 0.64 * k, batu)
    bata_kotak(m, -0.055, -0.05, 0.64 * k, 0.055, 0.05, 0.75 * k, bata, acak)
    if tahap == 1:
        m.kerucut(0, 0, 0.75 * k, 0.07, 0.0, 0.12, batu, 8)
    else:
        m.kerucut(0, 0, 0.75 * k, 0.085, 0.05, 0.05, batu, 8)
        m.kerucut(0, 0, 0.75 * k + 0.05, 0.05, 0.0, 0.17, (236, 188, 70), 10)
        for x, y in ((-0.11, 0.09), (0.11, -0.09), (0.11, 0.09)):
            m.bola(x, y, 0.45 * k, 0.03, 0.03, 0.045, (236, 188, 70), 8, 5)
    return m

def beringin_alun():
    """Pohon peneduh yang dikeramatkan, berpagar batu rendah."""
    m = Model()
    acak = random.Random(71)
    kayu = (112, 92, 66)
    for i in range(16):
        a = 2 * math.pi * i / 16
        m.bola(0.34 * math.cos(a), 0.34 * math.sin(a), 0.03, 0.07, 0.07, 0.055, warnai((148, 142, 132), acak.uniform(0.85, 1.15)), 7, 4)
    m.kerucut(0, 0, 0, 0.12, 0.075, 0.62, kayu, 10)
    for i in range(7):                                        # akar gantung
        a = 2 * math.pi * i / 7 + 0.3
        m.batang((0.19 * math.cos(a), 0.19 * math.sin(a), 0), (0.08 * math.cos(a), 0.08 * math.sin(a), 0.7), 0.014, warnai(kayu, 1.1))
    for x, y, z, r in ((0, 0, 1.02, 0.42), (-0.34, 0.08, 0.86, 0.28), (0.32, -0.12, 0.9, 0.28), (0.1, 0.3, 0.84, 0.26), (-0.06, -0.26, 1.16, 0.27)):
        rimbun(m, acak, x, y, z, r, r * 0.66, (58, 112, 48), daun=190)
    m.kerucut(0, 0, 0.2, 0.108, 0.104, 0.09, (232, 226, 208), 10)    # kain pengikat batang
    return m

def balai_alun(kode, tahap):
    """Balai kecil tempat tetua: panggung bertiang dengan atap khas rumah di daerahnya."""
    m, g = Model(), gaya(kode)
    acak = random.Random(80 + tahap)
    kayu = (128, 90, 56)
    for x in (-0.3, 0.3):
        for y in (-0.24, 0.24): m.batang((x, y, 0), (x, y, 0.5), 0.026, kayu, 8)
    m.kotak(-0.37, -0.3, 0.12, 0.37, 0.3, 0.17, warnai(kayu, 1.15))
    m.kotak(-0.2, -0.16, 0.17, 0.2, 0.16, 0.185, WARNA[kode])
    if tahap:
        for s in (-1, 1): m.kotak(-0.37, s * 0.3 - 0.012, 0.17, 0.37, s * 0.3 + 0.012, 0.24, g['ukir'])
    jenis = {'kubah': 'piramida', 'rendah': 'limasan', 'menara': 'lancip', 'baileo': 'piramida', 'sasadu': 'piramida'}.get(g['atap'], g['atap'])
    atap = Model()
    pasang_atap(atap, jenis, 0.62, 0.5, 0.0, dict(g, lapis=0, silang=g.get('silang', False) and tahap == 2), acak,
                ((184, 148, 84), g['w'], g['w1'])[tahap], 0.8)
    # Diperkecil dari ukuran atap rumah.
    tempelkan(m, atap, 0, 0, 0.5, 0.62, 0.55 if jenis != 'lancip' else 0.42)
    puncak = max(p[:, 2].max() for p, _ in m.tri)
    if tahap == 2 and not g.get('silang'): m.kerucut(0, 0, puncak - 0.03, 0.035, 0.0, 0.13, EMAS, 8)
    return m

def tabuh_alun(tahap):
    """Kentongan kayu (Wanua) atau gong di gawangan."""
    m = Model()
    kayu = (116, 80, 50)
    for y in (-0.22, 0.22):
        m.batang((0, y, 0), (0, y, 0.48), 0.026, kayu, 8)
    m.batang((0, -0.26, 0.47), (0, 0.26, 0.47), 0.024, kayu, 8)
    if tahap == 0:
        m.kerucut(0, 0, 0.1, 0.07, 0.065, 0.3, (146, 100, 58), 10)
        m.kotak(0.05, -0.014, 0.15, 0.075, 0.014, 0.34, (60, 40, 26))
        m.batang((0, 0, 0.4), (0, 0, 0.47), 0.008, (70, 50, 34))
    else:
        logam = (196, 148, 58) if tahap == 1 else (228, 180, 66)
        for y in (-0.1, 0.1):
            m.batang((0, y, 0.34), (0, y * 0.5, 0.47), 0.008, (70, 50, 34))
        m.batang((-0.035, 0, 0.24), (0.035, 0, 0.24), 0.15, logam, 16)
        for x, r, f in ((0.04, 0.145, 1.05), (0.046, 0.085, 0.8), (0.052, 0.045, 1.2)):
            t = [(x, r * math.cos(2 * math.pi * i / 16), 0.24 + r * math.sin(2 * math.pi * i / 16)) for i in range(16)]
            for i in range(16):
                m.segitiga((x, 0, 0.24), t[i], t[(i + 1) % 16], warnai(logam, f))
    return m

def payung_alun(kode, tahap):
    """Tempayan air (Wanua), payung kebesaran (Kedatuan), lalu payung bersusun tiga."""
    m = Model()
    if tahap == 0:
        for x, y, r in ((0, 0, 0.13), (-0.2, 0.16, 0.09), (0.15, -0.2, 0.08)):
            m.bola(x, y, r * 0.85, r, r, r * 0.9, (158, 92, 62), 12, 8)
            m.kerucut(x, y, r * 1.6, r * 0.5, r * 0.62, r * 0.4, (140, 80, 54), 12)
            m.kerucut(x, y, r * 2.0, r * 0.5, r * 0.5, 0.004, (60, 90, 110), 12)
        return m
    kain, lain, emas = WARNA[kode], selempang(kode), EMAS
    m.kerucut(0, 0, 0, 0.1, 0.08, 0.07, (150, 144, 134), 10)
    m.batang((0, 0, 0), (0, 0, 0.9 if tahap == 1 else 1.05), 0.018, emas)
    for z, r in (((0.72, 0.28),) if tahap == 1 else ((0.66, 0.29), (0.82, 0.21), (0.96, 0.13))):
        m.kerucut(0, 0, z, r, 0.03, 0.11, kain, 14)
        m.kerucut(0, 0, z - 0.035, r, r, 0.035, lain, 14)
    m.bola(0, 0, 0.9 if tahap == 1 else 1.09, 0.035, 0.035, 0.045, emas, 8, 5)
    return m

def panji_alun(kode, tahap):
    m = Model()
    if tahap: m.kerucut(0, 0, 0, 0.08, 0.06, 0.07, (150, 144, 134), 8)
    panji(m, 0, 0, 0.95 + 0.08 * tahap, WARNA[kode], EMAS)
    if tahap == 2: m.segitiga((0, 0, 0.55), (0, 0, 0.3), (0.2, -0.08, 0.46), selempang(kode))
    return m


# ---------- pasar ----------
# Titik urut tiap bagian pasar, dihitung dari tengahnya; harus sama dengan BAGIAN_PASAR di aplikasi.
BAGIAN_PASAR = ((-0.6, -1.0), (0.8, -1.0), (-1.0, 0.2), (0.1, 0.85), (0.92, 0.15), (-0.85, 1.1), (1.05, 1.0), (-0.5, -0.55), (-0.55, 0.2), (0.08, 0.35))

def _bagian_pasar(x, y):
    if y < -0.6:
        return 0 if x < 0.3 else 1
    if x < -0.68:
        return 2 if y < 0.92 else 5
    if y >= 0.5 and x < 0.65:
        return 3
    if x >= 0.65:
        return 4 if y < 0.6 else 6
    return min((7, 8, 9), key=lambda k: math.hypot(x - BAGIAN_PASAR[k][0], y - BAGIAN_PASAR[k][1]))

def pecah_pasar(model):
    """Lantai (boleh diinjak, selalu di bawah orang) dan bagian-bagian yang diurutkan menurut letak."""
    lantai, bagian = Model(), [Model() for _ in BAGIAN_PASAR]
    for p, w in model.tri:
        if p[:, 2].max() < 0.02:
            lantai.tri.append((p, w))
        else:
            k = _bagian_pasar(float(p[:, 0].mean()), float(p[:, 1].mean()))
            x, y = BAGIAN_PASAR[k]
            bagian[k].tri.append((p - np.array([x, y, 0]), w))
    return lantai, bagian

def _keranjang(m, x, y, isi, r=0.11):
    """Keranjang anyaman bambu berisi hasil bumi."""
    m.kerucut(x, y, 0.01, r * 0.7, r, 0.1, (170, 132, 72), 10)
    m.kerucut(x, y, 0.09, r * 1.08, r * 1.08, 0.025, (128, 96, 50), 10)
    for k in range(16):      # bilah anyaman
        a = k * math.tau / 16
        m.batang((x + r * 0.73 * math.cos(a), y + r * 0.73 * math.sin(a), 0.012),
                 (x + r * 1.04 * math.cos(a + 0.35), y + r * 1.04 * math.sin(a + 0.35), 0.1), 0.006, (112, 82, 42), 3)
    for i, (dx, dy, dz) in enumerate(((0, 0, 0.04), (0.5, 0, 0), (-0.5, 0, 0), (0, 0.5, 0), (0, -0.5, 0), (0.3, 0.3, 0.01), (-0.3, -0.3, 0.01))):
        m.bola(x + dx * r, y + dy * r, 0.12 + dz, r * 0.4, r * 0.4, r * 0.36, warnai(isi, 1.1 if i % 2 else 0.9), 7, 5)

def _ragam(model, kemben, kain):
    """Ganti warna kemben dan kain supaya orang di pasar tidak seragam."""
    asal = {(168, 52, 42): kemben, (44, 120, 96): kemben, (112, 68, 52): kain, (84, 74, 104): kain}
    model.tri = [(p, asal.get(tuple(w), w)) for p, w in model.tri]
    return model

def _karung(m, x, y, isi):
    goni = (184, 158, 108)
    m.kerucut(x, y, 0.01, 0.11, 0.095, 0.17, goni, 9)
    m.kerucut(x, y, 0.17, 0.11, 0.1, 0.025, warnai(goni, 0.8), 9)
    m.bola(x, y, 0.19, 0.085, 0.085, 0.035, isi, 9, 5)
    for k in range(12):
        a = k * math.tau / 12
        m.batang((x + 0.112 * math.cos(a), y + 0.112 * math.sin(a), 0.02), (x + 0.098 * math.cos(a), y + 0.098 * math.sin(a), 0.17), 0.004, (132, 108, 68), 3)
    for i in range(40):
        a, r = i * 2.4, 0.075 * math.sqrt(i / 40)
        m.bola(x + r * math.cos(a), y + r * math.sin(a), 0.222 - r * 0.2, 0.016, 0.016, 0.012, warnai(isi, 0.8 + 0.45 * (i % 3) / 2), 5, 4)

def _guci(m, x, y, warna, besar=1.0):
    b = besar
    m.kerucut(x, y, 0.0, 0.06 * b, 0.075 * b, 0.02 * b, warnai(warna, 0.8), 10)
    m.bola(x, y, 0.11 * b, 0.11 * b, 0.11 * b, 0.11 * b, warna, 12, 7)
    m.kerucut(x, y, 0.19 * b, 0.055 * b, 0.04 * b, 0.05 * b, warna, 10)
    m.kerucut(x, y, 0.235 * b, 0.05 * b, 0.065 * b, 0.02 * b, warnai(warna, 0.82), 10)
    for k in range(20):      # gores hias di perut guci
        a = k * math.tau / 20
        for dz, geser in ((0.13, 0.0), (0.1, 0.16)):
            m.bola(x + 0.109 * b * math.cos(a + geser), y + 0.109 * b * math.sin(a + geser), dz * b,
                   0.009 * b, 0.009 * b, 0.009 * b, warnai(warna, 0.62 if dz > 0.11 else 1.3), 4, 3)

def _timbangan(m, x, y):
    kayu, kuningan = (104, 72, 44), (214, 170, 70)
    m.batang((x, y, 0), (x, y, 0.42), 0.018, kayu)
    m.batang((x - 0.17, y + 0.06, 0.41), (x + 0.17, y - 0.06, 0.41), 0.012, kayu)
    for d in (-1, 1):
        cx, cy = x + d * 0.17, y - d * 0.06
        m.batang((cx, cy, 0.41), (cx, cy, 0.23), 0.004, kuningan, 4)
        m.kerucut(cx, cy, 0.2, 0.05, 0.085, 0.03, kuningan, 10)

def pasar(tahap=0, kerajaan='sriwijaya'):
    """Pasar 3 x 3 petak. Wanua: hamparan tikar dan teratak bambu; Kedatuan: lapak panggung
    beratap ijuk dengan karung rempah dan timbangan; Kemaharajaan: lantai bata, tiang berukir,
    kain peneduh, dan tempayan keramik Cina (dagang laut Sriwijaya). Atap hanya di sisi belakang
    supaya dagangan dan orangnya terlihat."""
    m = Model()
    acak = random.Random(70 + tahap)
    bambu, kayu, ijuk, rumbia = (176, 150, 84), (110, 78, 48), (72, 58, 46), (172, 140, 76)
    def alas(x0, y0, x1, y1, w, z):
        m.segiempat((x0, y0, z), (x1, y0, z), (x1, y1, z), (x0, y1, z), w)
    if tahap < 2:
        alas(-1.4, -1.4, 1.4, 1.4, (166, 130, 86), 0.002)
        for _ in range(2200):    # butir tanah, kerikil, dan jerami tercecer
            x, y, r = acak.uniform(-1.38, 1.34), acak.uniform(-1.38, 1.34), acak.uniform(0.012, 0.05)
            m.segitiga((x, y, 0.004), (x + r, y + r * 0.3, 0.004), (x + r * 0.3, y + r, 0.004),
                       warnai((166, 130, 86), acak.uniform(0.7, 1.3)))
        for _ in range(120):
            x, y, a = acak.uniform(-1.3, 1.25), acak.uniform(-1.3, 1.25), acak.uniform(0, math.tau)
            m.segitiga((x, y, 0.006), (x + 0.11 * math.cos(a), y + 0.11 * math.sin(a), 0.006), (x, y + 0.012, 0.006), (206, 178, 108))
    else:
        alas(-1.4, -1.4, 1.4, 1.4, (108, 74, 54), 0.002)
        for i in range(14):
            for j in range(20):
                x, y = -1.38 + i * 0.198, -1.38 + j * 0.138
                alas(x, y, x + 0.186, y + 0.126, warnai((176, 96, 62), acak.uniform(0.88, 1.12)), 0.004)
    def teratak(x0, y0, x1, y1, belakang_y):
        """Atap pelana berlapis helai rumbia atau ijuk, bertiang bambu beruas atau kayu."""
        atap = rumbia if tahap == 0 else ijuk
        t = 0.66 + 0.06 * tahap          # tinggi cucuran
        puncak = t + 0.3
        for x in (x0, x1):
            for y in (y0, y1):
                m.batang((x, y, 0), (x, y, t + 0.02), 0.028, bambu if tahap == 0 else kayu)
                for z in (0.16, 0.34, 0.52):     # ruas bambu / ikatan rotan
                    m.kerucut(x, y, z, 0.037, 0.037, 0.016, (104, 84, 48), 7)
                if tahap == 2:
                    m.bola(x, y, t - 0.06, 0.05, 0.05, 0.035, (214, 170, 70), 8, 5)
        # u menyusuri bubungan, v dari bubungan (0) ke cucuran (1).
        sepanjang_x = belakang_y
        p0, p1 = (x0 - 0.1, x1 + 0.1) if sepanjang_x else (y0 - 0.1, y1 + 0.1)
        q0, q1 = (y0 - 0.1, y1 + 0.1) if sepanjang_x else (x0 - 0.1, x1 + 0.1)
        tengah, setengah = (q0 + q1) / 2, (q1 - q0) / 2
        def titik(u, v, sisi, angkat=0.0):
            p, q = p0 + u * (p1 - p0), tengah + sisi * v * setengah
            z = puncak + (t - puncak) * v + angkat
            return (p, q, z) if sepanjang_x else (q, p, z)
        for sisi in (-1, 1):
            m.segiempat(titik(0, 0, sisi), titik(1, 0, sisi), titik(1, 1, sisi), titik(0, 1, sisi), warnai(atap, 0.72))
            for lapis in range(5):
                v0 = lapis / 5
                for k in range(34):
                    u = (k + acak.uniform(0.1, 0.9)) / 34
                    panjang = acak.uniform(0.24, 0.3)
                    w = warnai(atap, acak.uniform(0.82, 1.38))
                    m.segitiga(titik(u - 0.018, v0, sisi, 0.012), titik(u + 0.018, v0, sisi, 0.012),
                               titik(u + acak.uniform(-0.015, 0.015), min(v0 + panjang, 1.07), sisi, 0.022), w)
        m.batang(titik(0, 0, 1, 0.025), titik(1, 0, 1, 0.025), 0.035, warnai(atap, 0.6))
        for u in (0.12, 0.5, 0.88):      # pengikat bubungan
            m.batang(titik(u, 0.13, -1, 0.04), titik(u, 0.13, 1, 0.04), 0.009, bambu)
    for x0, y0, x1, y1 in ((-1.2, -1.2, 0.05, -0.7), (-1.22, -0.45, -0.7, 0.9)) + (((0.4, -1.2, 1.2, -0.7),) if tahap else ()):
        for k in range(3):      # teduhan di bawah atap, makin pekat ke tengah
            d = k * 0.07
            alas(x0 + d, y0 + d, x1 - d, y1 - d, warnai((166, 130, 86) if tahap < 2 else (160, 90, 60), 0.9 - k * 0.09), 0.007 + k * 0.001)
    teratak(-1.2, -1.28, 0.05, -0.86, True)
    teratak(-1.28, -0.45, -0.86, 0.9, False)
    if tahap:
        teratak(0.4, -1.28, 1.2, -0.86, True)
    def lapak(x0, y0, x1, y1):
        if tahap == 0:          # tikar pandan di tanah
            alas(x0, y0, x1, y1, (198, 170, 108), 0.012)
            nx, ny = round((x1 - x0) / 0.06), round((y1 - y0) / 0.06)
            for i in range(nx):
                for j in range(ny):      # anyaman pandan
                    a, c = x0 + i * (x1 - x0) / nx, y0 + j * (y1 - y0) / ny
                    w = (214, 188, 122) if (i + j) % 2 else (164, 130, 74)
                    alas(a + 0.004, c + 0.004, a + (x1 - x0) / nx - 0.004, c + (y1 - y0) / ny - 0.004,
                         warnai(w, acak.uniform(0.9, 1.08)), 0.014)
            return 0.0
        for x in (x0 + 0.04, x1 - 0.04):
            for y in (y0 + 0.04, y1 - 0.04):
                m.batang((x, y, 0), (x, y, 0.14), 0.022, kayu)
        m.kotak(x0, y0, 0.13, x1, y1, 0.165, (148, 106, 66))
        memanjang = x1 - x0 > y1 - y0
        lintang = y1 - y0 if memanjang else x1 - x0
        for i in range(round(lintang / 0.09)):       # bilah papan dan seratnya
            d = i * lintang / round(lintang / 0.09)
            w = warnai((158, 114, 70), acak.uniform(0.85, 1.14))
            if memanjang:
                alas(x0, y0 + d + 0.008, x1, y0 + d + lintang / round(lintang / 0.09), w, 0.167)
            else:
                alas(x0 + d + 0.008, y0, x0 + d + lintang / round(lintang / 0.09), y1, w, 0.167)
            for _ in range(5):
                if memanjang:
                    u, v = acak.uniform(x0, x1 - 0.16), y0 + d + acak.uniform(0.02, 0.07)
                    alas(u, v, u + 0.14, v + 0.008, (112, 76, 46), 0.169)
                else:
                    u, v = x0 + d + acak.uniform(0.02, 0.07), acak.uniform(y0, y1 - 0.16)
                    alas(u, v, u + 0.008, v + 0.14, (112, 76, 46), 0.169)
        if tahap == 2:
            m.kotak(x0, y1 - 0.012, 0.09, x1, y1 + 0.008, 0.165, (168, 52, 42) if kerajaan == 'sriwijaya' else (44, 120, 96))
        return 0.155
    def taruh(z, fungsi, x, y, *arg):
        sub = Model()
        fungsi(sub, 0, 0, *arg)
        tempelkan(m, sub, x, y, z)
    padi, lada, damar, cabai, pisang, ikan = (222, 188, 96), (58, 46, 38), (206, 130, 46), (176, 52, 38), (214, 188, 62), (150, 166, 176)
    # Lapak belakang kanan: beras dan rempah.
    z = lapak(-1.12, -1.12, -0.08, -0.72)
    for x, isi in ((-0.92, padi), (-0.6, lada), (-0.28, damar if tahap else cabai)):
        taruh(z, _karung if tahap else _keranjang, x, -0.9, isi)
    # Lapak belakang kiri: tembikar, dan keramik Cina di Kemaharajaan.
    z = lapak(-1.12, -0.32, -0.72, 0.82)
    for i, y in enumerate((-0.12, 0.22, 0.56)):
        warna = ((132, 168, 146), (206, 214, 208), (132, 168, 146))[i] if tahap == 2 else (168, 92, 58)
        taruh(z, _guci, -0.92, y, warna, 1.0 - 0.12 * (i % 2))
    if tahap:                   # lapak kain
        z = lapak(0.4, -1.12, 1.18, -0.72)
        for i, w in enumerate(((168, 52, 42), (44, 120, 96), (236, 188, 70), (70, 66, 130))):
            m.kotak(0.47 + i * 0.17, -1.04, z, 0.6 + i * 0.17, -0.8, z + 0.07 + 0.02 * (i % 2), w)
    else:
        taruh(0, _guci, 0.55, -0.95, (168, 92, 58), 1.3)
        taruh(0, _guci, 0.85, -0.85, (150, 80, 52), 1.0)
    # Hamparan depan: buah, sayur, dan ikan.
    z = lapak(-0.3, 0.55, 0.55, 1.15)
    for x, y, isi in ((-0.12, 0.72, pisang), (0.18, 0.98, cabai), (0.38, 0.72, (96, 140, 60))):
        taruh(z, _keranjang, x, y, isi)
    z = lapak(0.65, -0.3, 1.2, 0.45)
    for i in range(6):
        x, y = 0.78 + 0.13 * (i % 3), -0.12 + 0.3 * (i // 3)
        m.bola(x, y, z + 0.035, 0.045, 0.11, 0.028, warnai(ikan, 1.1 if i % 2 else 0.9), 8, 5)
        m.segitiga((x, y - 0.1, z + 0.035), (x - 0.04, y - 0.17, z + 0.035), (x + 0.04, y - 0.17, z + 0.035), ikan)
    taruh(0, _keranjang, 1.05, 0.72, padi, 0.13)
    if tahap:
        _timbangan(m, 0.12, -0.2)
        taruh(0, _karung, -0.22, -0.3, lada)
    if tahap == 2:
        taruh(0, _guci, -1.1, 1.15, (132, 168, 146), 1.4)
        taruh(0, _guci, 1.15, -0.55, (206, 214, 208), 1.2)
    # Pikulan, kelapa, pisang setandan, dan kayu bakar.
    for i in range(9):
        x, y = -0.95 + 0.1 * (i % 3) + 0.05 * (i // 3), 1.02 + 0.09 * (i // 3)
        m.bola(x, y, 0.055 + 0.06 * (i // 6), 0.058, 0.058, 0.062, warnai((112, 92, 44), acak.uniform(0.85, 1.25)), 8, 6)
    for i in range(16):
        a = i * 2.4
        m.batang((0.95 + 0.05 * math.cos(a), 1.12 + 0.05 * math.sin(a), 0.1), (0.95 + 0.13 * math.cos(a), 1.12 + 0.13 * math.sin(a), 0.03),
                 0.018, (208, 184, 56) if i % 3 else (150, 164, 60), 5)
    for i in range(10):
        y, z = -0.05 + 0.04 * (i % 4), 0.025 + 0.035 * (i // 4)
        m.batang((1.14, y + 0.62, z), (1.38, y + 0.56, z), 0.019, warnai((118, 84, 52), acak.uniform(0.8, 1.2)), 6)
    return m

# Pedagang pasar: letak dari tengah pasar, laki-laki atau bukan, arah hadap, warna pakaian.
# Letaknya harus sama dengan PENJUAL di aplikasi.
PENJUAL = ((-0.5, -0.55, False, 2, (150, 104, 52), (58, 80, 96)), (-0.55, 0.2, True, 0, None, None),
           (0.08, 0.35, False, 2, (120, 66, 112), (96, 84, 60)), (0.5, 0.02, True, 0, None, None))

def penjual(n, kerajaan, t):
    _, _, pria, arah, kemben, kain = PENJUAL[n]
    if pria:
        m = warga(0, kerajaan, isyarat=t, duduk=True)
    else:
        m = _ragam(perempuan(0, kerajaan, 'tawar', t), kemben, kain)
    m = m.skala(0.95, 0.95)
    m.putar(arah * math.pi / 4)
    return m

def sumur_kotor():
    """Sumur yang lama tidak dibersihkan: air keruh, lumut, dan daun gugur."""
    m = sumur()
    m.kerucut(0, 0, 0.021, 0.155, 0.155, 0.003, (92, 110, 62), 14)
    acak = random.Random(9)
    for i in range(34):
        x, y, a = acak.uniform(-0.3, 0.4), acak.uniform(-0.32, 0.32), acak.uniform(0, math.tau)
        z = 0.03 if x > 0.2 else 0.026
        warna = [(176, 132, 52), (140, 96, 44), (96, 120, 46)][i % 3]
        m.segitiga((x, y, z), (x + 0.07 * math.cos(a), y + 0.07 * math.sin(a), z), (x + 0.04 * math.cos(a + 1.3), y + 0.04 * math.sin(a + 1.3), z), warna)
    for x, y in ((-0.2, -0.15), (-0.18, 0.2), (0.12, -0.2)):
        m.bola(x, y, 0.015, 0.06, 0.05, 0.02, (86, 116, 52), 8, 4)
    return m


# ---------- keluaran ----------
KECIL = dict(lebar=64, tinggi=64, ax=32, ay=48, bayang=0.22, derau=4)
POSE = dict(lebar=80, tinggi=80, ax=40, ay=66, bayang=0.28, derau=4)

def bagian_pasar(kerajaan, tahap, k):
    """k = -1: lantainya; selain itu satu bagian yang diurutkan bersama orang."""
    lantai, bagian = pecah_pasar(pasar(tahap, kerajaan))
    m = lantai if k < 0 else bagian[k]
    if not m.tri: m.segitiga((0, 0, 0), (0.001, 0, 0), (0, 0.001, 0), (0, 0, 0))    # Wanua belum punya lapak kain
    return m

def pasar_utuh(kerajaan, tahap):
    """Pasar beserta pedagangnya, untuk tombol dan rancangan bangunan."""
    m = pasar(tahap, kerajaan)
    for n, (x, y, *_) in enumerate(PENJUAL): tempelkan(m, penjual(n, kerajaan, 0), x, y, 0)
    return m

def obor_alun():
    return obor_batu().skala(0.7, 0.62)

def daftar():
    """(nama, pembuat, argumen, arah, ukuran, pangkas) semua gambar kota."""
    t = [('sumur_kotor', 'sumur_kotor', (), 0, dict(lebar=96, tinggi=112, ax=48, ay=80, bayang=0.5, derau=9), False),
         ('obor_alun', 'obor_alun', (), 0, dict(lebar=48, tinggi=64, ax=24, ay=52, bayang=0.1, derau=6), False),
         ('beringin_alun', 'beringin_alun', (), 0, dict(lebar=176, tinggi=192, ax=88, ay=148, bayang=0.9, derau=6), False)]
    for z in range(3):
        t.append((f'tabuh_alun_{z}', 'tabuh_alun', (z,), 0, dict(lebar=80, tinggi=96, ax=40, ay=70, bayang=0.4, derau=5), False))
        for bahan in LANTAI:
            if z == 0 and bahan != 'bata': continue         # Wanua: semuanya tanah padat dan bambu
            n = '0' if z == 0 else f'{bahan}_{z}'
            t.append((f'lantai_alun_{n}', 'lantai_alun', (bahan, z), 0, dict(lebar=608, tinggi=336, ax=304, ay=172, garis=False, derau=6), False))
            t.append((f'gapura_alun_{n}', 'gapura_alun', (bahan, z), 0, dict(lebar=80, tinggi=112, ax=40, ay=92, bayang=0.3, derau=5), False))
        for k in WARNA:
            t.append((f'tugu_{k}_{z}', 'tugu_alun', (k, z), 0, dict(lebar=192, tinggi=196, ax=96, ay=148, bayang=0.9, derau=6), False))
            t.append((f'balai_alun_{k}_{z}', 'balai_alun', (k, z), 0, dict(lebar=144, tinggi=160, ax=72, ay=120, bayang=0.8, derau=5), False))
            # Wanua: tempayan air, sama di semua kerajaan.
            if z or k == 'sriwijaya':
                t.append((f'payung_alun_{k}_{z}' if z else 'payung_alun_0', 'payung_alun', (k, z), 0, dict(lebar=96, tinggi=128, ax=48, ay=104, bayang=0.35, derau=5), False))
            t.append((f'panji_alun_{k}_{z}', 'panji_alun', (k, z), 0, dict(lebar=80, tinggi=128, ax=34, ay=108, bayang=0.2, derau=5), False))
    for r in PAKAIAN:
        for n in range(len(PENJUAL)):
            for i in range(len(ISYARAT)): t.append((f'penjual_{n}_{r}_{i}', 'penjual', (n, r, i), 0, dict(lebar=80, tinggi=80, ax=40, ay=60, bayang=0.22, derau=4), False))
        for z in range(3):
            t.append((f'pasar_{r}_{z}', 'pasar_utuh', (r, z), 0, dict(lebar=384, tinggi=300, ax=192, ay=180, bayang=0.35, derau=9), False))
            t.append((f'pasar_lantai_{r}_{z}', 'bagian_pasar', (r, z, -1), 0, dict(lebar=384, tinggi=210, ax=192, ay=105, garis=False, derau=10), False))
            for k in range(len(BAGIAN_PASAR)):
                t.append((f'pasar_{k}_{r}_{z}', 'bagian_pasar', (r, z, k), 0, dict(lebar=220, tinggi=210, ax=110, ay=150, bayang=0.3, derau=9), True))
        for a in range(8):
            for f in range(JALAN + 1):
                t.append((f'putri_{r}_{f}_{a}', 'anak', (f, r, None, True), a, KECIL, False))
                t.append((f'obor_tukang_{r}_{f}_{a}', 'warga', (f, r, dict(obor=True, pegawai=True, tukang=True)), a, POSE, False))
            for i in range(4):
                t.append((f'lompat_{r}_{i}_{a}', 'anak', (0, r, i, True), a, KECIL, False))
                t.append((f'kuras_{r}_{i}_{a}', 'warga', (0, r, dict(kuras=i, pegawai=True, tukang=True)), a, POSE, False))
                t.append((f'sapu_tukang_{r}_{i}_{a}', 'warga', (0, r, dict(sapu=i, pegawai=True, tukang=True)), a, dict(POSE, tinggi=POSE['tinggi'] + 10), False))
            for i in range(len(ISYARAT)):
                t.append((f'isyarat_{r}_{i}_{a}', 'perempuan', (0, r, 'isyarat', i), a, KECIL, False))
                t.append((f'bicara_{r}_{i}_{a}', 'warga', (0, r, dict(isyarat=i)), a, POSE, False))
                t.append((f'bicara_pegawai_{r}_{i}_{a}', 'warga', (0, r, dict(isyarat=i, pegawai=True)), a, POSE, False))
    return t

def _satu(t):
    nama, buat, argumen, hadap, u, pangkas = t
    k = {}
    if argumen and isinstance(argumen[-1], dict): *argumen, k = argumen
    m = globals()[buat](*argumen, **k)
    if hadap: m.putar(hadap * math.pi / 4)
    gambar = render(m, **u)
    ax, ay = u['ax'] * R, u['ay'] * R
    if pangkas:                  # buang tepi kosong dan geser jangkarnya
        x0, y0, x1, y1 = gambar.getchannel('A').getbbox() or (0, 0, 2, 2)
        gambar, ax, ay = gambar.crop((x0, y0, x1, y1)), ax - x0, ay - y0
    gambar.save(f'{buat_gambar.KELUAR}/{nama}.webp', quality=84, alpha_quality=84, method=6)
    return f'{nama} {ax} {ay} {gambar.width} {gambar.height}'

def semua(awal=()):
    """Baris jangkar semua gambar yang namanya berawalan salah satu dari [awal]."""
    with multiprocessing.Pool() as kolam:
        return kolam.map(_satu, [t for t in daftar() if not awal or t[0].startswith(tuple(awal))], chunksize=2)

if __name__ == '__main__':
    baru = semua(sys.argv[1:])
    berkas = f'{buat_gambar.KELUAR}/jangkar.txt'
    nama = {b.split()[0] for b in baru}
    lama = open(berkas).read().splitlines()
    open(berkas, 'w').write('\n'.join([b for b in lama if b.split()[0] not in nama] + baru) + '\n')
    print(f'{len(baru)} gambar')
