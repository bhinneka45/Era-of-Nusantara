#!/usr/bin/env python3
"""Bangunan 16 wilayah vasal: tiap wilayah punya rumah kepala, dua rumah, dan lumbung sendiri.

Bentuknya mengikuti rumah adat dan peninggalan di daerahnya, ukuran dan hiasannya rekaan.
Dari akar repositori: python3 tools/gambar_vasal.py [kode wilayah ...]
"""
import math, multiprocessing, os, random, sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import gambar_kerajaan as gk
from gambar_kerajaan import (ALANG, ANDESIT, BATA, EMAS, GELAP, GENTENG, HITAM, IJUK, KARANG, PUTIH, RUMBIA, SIRAP,
                             Model, arca, balai, batu_acak, bujur, dinding, kaki, lantai, panji, pasang_atap, payung,
                             ratna, relung, render, tangga, tangga_kayu, tempelkan, tiang_hias, tulis, umbul, undakan, warnai)
from buat_gambar import KELUAR, R, rimbun

def g(kain, kaki_, bahan, dinding_, ukir, atap, w, w1, jenis, batu=(150, 142, 128), **k):
    return dict(kain=kain, kaki=kaki_, bahan=bahan, dinding=dinding_, ukir=ukir, atap=atap, w=w, w1=w1, jenis=jenis, batu=batu, **k)

# Gaya rumah tiap wilayah. Kodenya sama dengan di inti (Nusantara.kt).
GAYA = {
    'pasemah': g((170, 52, 40), ('tiang', 0.34), 'papan', (124, 78, 46), (196, 70, 44), 'pelana', IJUK, (88, 70, 54), 'jerami', ANDESIT, lapis=1),
    'bengkulu': g((178, 36, 48), ('tiang', 0.48), 'papan', (160, 96, 60), EMAS, 'limas', (146, 72, 52), SIRAP, 'sirap'),
    'muarojambi': g((214, 150, 40), ('batu', 0.16), 'bata', (188, 98, 66), (220, 178, 100), 'limasan', GENTENG, (150, 92, 62), 'genteng', (160, 88, 62)),
    'kerinci': g((40, 110, 92), ('tiang', 0.3), 'papan', (150, 112, 70), (226, 214, 180), 'pelana', SIRAP, (104, 92, 80), 'sirap', silang=True),
    'lampung': g((226, 176, 36), ('tiang', 0.5), 'papan', (108, 66, 42), (240, 196, 60), 'limas', IJUK, RUMBIA, 'jerami'),
    'muaratakus': g((196, 96, 40), ('batu', 0.12), 'anyam', (196, 158, 104), (150, 74, 50), 'piramida', ALANG, RUMBIA, 'jerami', (166, 92, 66)),
    'barus': g((60, 132, 140), ('tiang', 0.4), 'anyam', (214, 190, 140), (70, 110, 104), 'pelana', RUMBIA, ALANG, 'jerami', (184, 178, 166), lapis=0),
    'banten': g((54, 62, 110), ('tiang', 0.24), 'anyam', (190, 166, 116), (70, 56, 44), 'julang', IJUK, (80, 66, 52), 'jerami', (112, 108, 100)),
    'dieng': g((120, 150, 80), ('batu', 0.22), 'papan', (112, 96, 80), (188, 180, 164), 'rendah', IJUK, ALANG, 'jerami', ANDESIT),
    'blambangan': g((190, 40, 40), ('batu', 0.2), 'bata', (170, 78, 58), (60, 44, 36), 'limasan', IJUK, (150, 118, 72), 'jerami', (150, 78, 58)),
    'sambas': g((240, 200, 40), ('tiang', 0.52), 'papan', (236, 190, 48), (56, 120, 76), 'limas', SIRAP, (96, 84, 70), 'sirap'),
    'pasir': g((40, 40, 44), ('tiang', 0.56), 'papan', (140, 92, 54), (200, 58, 44), 'pelana', (86, 70, 56), SIRAP, 'sirap', lapis=0, silang=True),
    'mandar': g((196, 44, 88), ('tiang', 0.54), 'papan', (170, 122, 76), (236, 232, 220), 'pelana', RUMBIA, (132, 108, 72), 'jerami', lapis=3),
    'bantaeng': g((44, 96, 170), ('tiang', 0.46), 'papan', (122, 86, 58), (210, 206, 196), 'pelana', SIRAP, RUMBIA, 'sirap', lapis=2, silang=True),
    'dompu': g((92, 44, 120), ('tiang', 0.28), 'anyam', (168, 130, 80), (110, 76, 46), 'lancip', (170, 140, 90), ALANG, 'jerami'),
    'masohi': g((200, 50, 40), ('tiang', 0.36), 'papan', (164, 118, 74), (235, 228, 212), 'baileo', RUMBIA, (140, 110, 70), 'jerami', KARANG),
}
gk.GAYA.update({'v_' + k: v for k, v in GAYA.items()})


# ---------- hiasan ----------
def teras(m, kode, acak, r=1.08, t=0.08):
    w = GAYA[kode]['batu']
    bujur(m, r, 0, t, w, acak)
    lantai(m, r, r, t, w, acak)
    return t

def rumah_besar(m, kode, z, x=-0.16, y=-0.14, xy=1.12, tz=1.2, ragam=0):
    tempelkan(m, gk.rumah('v_' + kode, ragam, 3), x, y, z, xy, tz)

def tugu(m, acak, x, y, z, tinggi, w=ANDESIT, r=0.09):
    batu_acak(m, acak, x, y, z + tinggi * 0.5, r, r * 0.8, tinggi * 0.55, w, 7, 5, 0.14)

def tiang_ukir(m, x, y, z, tinggi, warna=((196, 58, 44), (236, 228, 208), (40, 34, 32))):
    n = 7
    for i in range(n):
        r = 0.062 if i % 2 == 0 else 0.045
        m.kerucut(x, y, z + tinggi * i / n, r, r, tinggi / n, warna[i % 3], 8)
    m.bola(x, y, z + tinggi + 0.05, 0.07, 0.07, 0.07, warna[0], 8, 5)
    for s in (-1, 1): m.batang((x, y, z + tinggi * 0.82), (x, y + s * 0.2, z + tinggi * 0.94), 0.022, warna[1])

def karung(m, x, y, z, w=(214, 188, 128)):
    m.bola(x, y, z + 0.09, 0.11, 0.1, 0.12, w, 8, 5)

def pohon_kecil(m, acak, x, y, z, w=(62, 112, 60), tinggi=0.8):
    m.batang((x, y, z), (x, y, z + tinggi), 0.045, GELAP)
    rimbun(m, acak, x, y, z + tinggi + 0.12, 0.32, 0.24, w, 90, 0.06)

def gerbang_bentar(m, acak, x, y0, z, tinggi, w):
    for s in (-1, 1):
        y, h, r = s * y0, tinggi, 0.17
        for i in range(4):
            bujur(m, r - i * 0.032, z, z + h * (0.4 - i * 0.06), warnai(w, 1.0 + 0.05 * i), acak, x, y + s * i * 0.032)
            z += h * (0.4 - i * 0.06)
        m.kerucut(x, y + s * 0.1, z, 0.05, 0, 0.14, warnai(w, 1.25), 6)
        z -= h * (0.4 + 0.34 + 0.28 + 0.22)

def candi_kecil(m, acak, x, y, z, r, w):
    bujur(m, r * 1.3, z, z + r * 0.4, warnai(w, 0.9), acak, x, y)
    bujur(m, r, z + r * 0.4, z + r * 2.0, w, acak, x, y)
    m.kotak(x + r, y - r * 0.35, z + r * 0.4, x + r + 0.03, y + r * 0.35, z + r * 1.5, (42, 38, 36))
    t = z + r * 2.0
    for f in (1.15, 0.86, 0.6):
        bujur(m, r * f, t, t + r * 0.34, warnai(w, 1.14 if f > 1 else 0.96), acak, x, y)
        t += r * 0.34
    ratna(m, x, y, t, r * 0.8, warnai(w, 1.1))


# ---------- rumah kepala wilayah: satu rancangan tiap wilayah ----------
def pasemah(m, acak):
    """Rumah baghi di antara batu megalit."""
    z = teras(m, 'pasemah', acak)
    rumah_besar(m, 'pasemah', z, tz=1.45)
    for x, y, t in ((0.9, 0.55, 0.6), (0.94, -0.5, 0.48), (0.35, 0.92, 0.36)): tugu(m, acak, x, y, z, t, (126, 122, 112), 0.11)
    arca(m, -0.5, 0.86, z, (150, 146, 134))
    batu_acak(m, acak, 0.9, 0.05, z + 0.12, 0.2, 0.16, 0.08, (112, 108, 100), 9, 5, 0.1)

def bengkulu(m, acak):
    """Rumah bubungan lima dengan bunga raksasa di halaman."""
    z = teras(m, 'bengkulu', acak)
    rumah_besar(m, 'bengkulu', z, tz=1.3)
    cx, cy = 0.86, 0.72
    for i in range(5):
        a = i * math.tau / 5
        m.bola(cx + 0.16 * math.cos(a), cy + 0.16 * math.sin(a), z + 0.05, 0.13, 0.13, 0.05, (188, 52, 40), 10, 5)
    m.bola(cx, cy, z + 0.09, 0.1, 0.1, 0.06, (120, 34, 30), 10, 5)
    m.bola(cx, cy, z + 0.13, 0.045, 0.045, 0.02, (232, 190, 90), 8, 4)
    panji(m, 0.98, -0.8, z, GAYA['bengkulu']['kain'], 1.3)
    payung(m, 0.9, 0.0, z, (236, 228, 208), 0.7)

def muarojambi(m, acak):
    """Candi bata bertingkat dengan pendopo kecil."""
    z = undakan(m, ((1.06, 0.1), (0.86, 0.14)), (176, 92, 62), acak, 1.12)
    candi_kecil(m, acak, -0.18, -0.18, z, 0.36, (184, 96, 64))
    for x, y in ((0.62, -0.62), (-0.62, 0.62), (0.62, 0.62)): candi_kecil(m, acak, x, y, z, 0.11, (168, 88, 60))
    tangga(m, 0.86, 3, z, (204, 128, 86))

def kerinci(m, acak):
    """Rumah larik panjang dan batu silindrik berukir."""
    z = teras(m, 'kerinci', acak)
    for y in (-0.52, 0.22): tempelkan(m, gk.rumah('v_kerinci', int(y > 0), 4), -0.14, y, z, 1.22, 0.95)
    m.kerucut(0.9, 0.86, z, 0.12, 0.1, 0.66, (134, 128, 116), 12)
    for h in (0.2, 0.42, 0.62): m.kerucut(0.9, 0.86, z + h, 0.125, 0.125, 0.035, (96, 92, 84), 12)
    for x, y in ((0.94, -0.72), (0.76, -0.9), (0.96, -0.94)): karung(m, x, y, z, (170, 96, 50))

def lampung(m, acak):
    """Nuwo sesat: balai panggung dengan mahkota siger di mukanya."""
    z = teras(m, 'lampung', acak)
    rumah_besar(m, 'lampung', z, tz=1.15)
    x, y0 = 0.86, 0.0
    m.batang((x, y0, z), (x, y0, z + 0.62), 0.035, GELAP)
    m.kotak(x - 0.04, -0.36, z + 0.56, x + 0.03, 0.36, z + 0.68, EMAS)
    for i in range(9):
        y = -0.34 + i * 0.085
        h = 0.34 - abs(i - 4) * 0.045
        m.segitiga((x, y - 0.04, z + 0.68), (x, y + 0.04, z + 0.68), (x, y, z + 0.68 + h), warnai(EMAS, 1.08))
        m.bola(x, y, z + 0.68 + h, 0.022, 0.022, 0.022, (236, 228, 208), 6, 4)
    for y in (-0.72, 0.72): payung(m, 0.9, y, z, (236, 228, 208) if y < 0 else GAYA['lampung']['kain'], 0.86)

def muaratakus(m, acak):
    """Stupa bata yang ramping di dalam pagar rendah."""
    w = (178, 100, 68)
    z = undakan(m, ((1.06, 0.08), (0.62, 0.18)), w, acak, 1.1)
    m.kerucut(-0.08, -0.08, z, 0.46, 0.4, 0.22, warnai(w, 1.06), 20)
    m.kerucut(-0.08, -0.08, z + 0.22, 0.3, 0.26, 0.62, w, 20)
    for h in (0.22, 0.5, 0.82): m.kerucut(-0.08, -0.08, z + h, 0.34, 0.34, 0.05, warnai(w, 1.2), 20)
    m.bola(-0.08, -0.08, z + 0.96, 0.29, 0.29, 0.2, warnai(w, 1.08), 16, 8)
    m.kerucut(-0.08, -0.08, z + 1.12, 0.09, 0.02, 0.42, EMAS, 10)
    for a in (-0.98, 0.98):
        for s in (-0.7, -0.24, 0.24, 0.7):
            bujur(m, 0.07, 0.08, 0.26, w, acak, s, a)
            if not (a > 0 and abs(s) < 0.5): bujur(m, 0.07, 0.08, 0.26, w, acak, a, s)
    for y in (-0.3, 0.3): payung(m, 0.9, y, 0.08, GAYA['muaratakus']['kain'], 0.56)

def barus(m, acak):
    """Rumah saudagar kapur barus di bawah pohon kapur, dengan nisan-nisan tua."""
    z = teras(m, 'barus', acak)
    pohon_kecil(m, acak, -0.84, -0.84, z, (80, 130, 96), 1.25)
    rumah_besar(m, 'barus', z, -0.04, 0.0, 1.08, 1.15)
    for x, y in ((0.9, 0.5), (0.92, 0.76), (0.66, 0.9)):
        m.kotak(x - 0.035, y - 0.07, z, x + 0.035, y + 0.07, z + 0.26, (196, 192, 180))
        m.bola(x, y, z + 0.27, 0.035, 0.07, 0.07, (208, 204, 192), 8, 5)
    for x, y in ((0.92, -0.6), (0.78, -0.82), (0.98, -0.86)):
        m.kerucut(x, y, z, 0.09, 0.11, 0.18, (150, 110, 70), 10)
        m.bola(x, y, z + 0.19, 0.08, 0.08, 0.04, (238, 240, 236), 8, 4)

def banten(m, acak):
    """Rumah Sunda beratap julang, lumbung leuit, dan lesung panjang."""
    z = teras(m, 'banten', acak)
    rumah_besar(m, 'banten', z, -0.22, -0.24, 1.08, 1.12)
    tempelkan(m, gk.lumbung('v_banten'), 0.74, 0.68, z, 0.42, 0.62)
    m.kotak(-0.5, 0.84, z, 0.2, 1.0, z + 0.14, (132, 94, 58))
    m.kotak(-0.44, 0.88, z + 0.14, 0.14, 0.96, z + 0.145, HITAM)
    for x in (-0.3, 0.0): m.batang((x, 0.92, z + 0.1), (x + 0.1, 0.92, z + 0.6), 0.022, (168, 124, 78))

def dieng(m, acak):
    """Tiga candi batu kecil berjajar di dataran tinggi."""
    z = teras(m, 'dieng', acak, 1.08, 0.12)
    candi_kecil(m, acak, -0.42, -0.5, z, 0.3, ANDESIT)
    candi_kecil(m, acak, -0.42, 0.42, z, 0.24, (130, 132, 128))
    candi_kecil(m, acak, 0.5, -0.2, z, 0.18, (150, 150, 144))
    for x, y in ((0.86, 0.74), (0.5, 0.92), (-0.9, 0.94)): batu_acak(m, acak, x, y, z + 0.05, 0.13, 0.11, 0.08, (120, 120, 114), 8, 5)
    umbul(m, 0.98, 0.3, z, GAYA['dieng']['kain'], 1.1)

def blambangan(m, acak):
    """Pendopo di balik gapura bentar yang tinggi."""
    z = teras(m, 'blambangan', acak, 1.1, 0.1)
    tempelkan(m, balai('v_blambangan', 0.5, 0.46, (3, 3), 0.6, 'limasan', 1.25, False), -0.34, -0.3, z)
    gerbang_bentar(m, acak, 0.82, 0.42, z, 1.15, (172, 80, 56))
    for x, y in ((-0.9, 0.9), (0.9, -0.9)): payung(m, x, y, z, GAYA['blambangan']['kain'], 0.9)
    panji(m, -0.2, 1.0, z, (236, 228, 208), 1.2)

def sambas(m, acak):
    """Istana kayu kuning di atas tiang tinggi dengan gerbang beratap."""
    z = teras(m, 'sambas', acak)
    rumah_besar(m, 'sambas', z, -0.2, -0.16, 1.14, 1.2)
    w = GAYA['sambas']['kain']
    for y in (-0.38, 0.38): m.kotak(0.86, y - 0.07, z, 1.0, y + 0.07, z + 0.72, w)
    gerbang = Model()
    pasang_atap(gerbang, 'limas', 0.08, 0.46, 0.72, GAYA['sambas'], acak, SIRAP, 0.62)
    tempelkan(m, gerbang, 0.93, 0, z)
    for y in (-0.82, 0.82): umbul(m, 0.92, y, z, w, 1.3)

def pasir(m, acak):
    """Lamin panjang dengan tiang ukir tinggi di halaman."""
    z = teras(m, 'pasir', acak)
    rumah_besar(m, 'pasir', z, -0.14, -0.3, 1.3, 1.08)
    tiang_ukir(m, 0.86, 0.72, z, 1.25)
    tiang_ukir(m, -0.5, 0.88, z, 0.9, ((40, 34, 32), (236, 228, 208), (196, 58, 44)))
    for x, y in ((0.3, 0.9),):
        m.bola(x, y, z + 0.2, 0.18, 0.04, 0.2, (236, 228, 208), 12, 7)
        m.bola(x, y + 0.035, z + 0.2, 0.09, 0.02, 0.1, (196, 58, 44), 8, 5)

def mandar(m, acak):
    """Boyang bertimpa tiga dan perahu sandeq di sampingnya."""
    z = teras(m, 'mandar', acak)
    rumah_besar(m, 'mandar', z, -0.22, -0.26, 1.1, 1.15)
    y, x0, x1 = 0.86, -0.72, 0.72
    for x in (-0.4, 0.4): m.kotak(x - 0.05, y - 0.12, z, x + 0.05, y + 0.12, z + 0.08, GELAP)
    m.segiempat((x0 + 0.2, y - 0.14, z + 0.2), (x1 - 0.2, y - 0.14, z + 0.2), (x1 - 0.35, y, z + 0.08), (x0 + 0.35, y, z + 0.08), (228, 224, 212))
    m.segiempat((x0 + 0.2, y + 0.14, z + 0.2), (x1 - 0.2, y + 0.14, z + 0.2), (x1 - 0.35, y, z + 0.08), (x0 + 0.35, y, z + 0.08), (236, 232, 220))
    for x, xu in ((x0 + 0.2, x0), (x1 - 0.2, x1)):
        for s in (-1, 1): m.segitiga((x, y + s * 0.14, z + 0.2), (xu, y, z + 0.3), (x + (0.15 if xu < 0 else -0.15), y, z + 0.08), (214, 60, 56))
    m.kotak(x0 + 0.2, y - 0.13, z + 0.19, x1 - 0.2, y + 0.13, z + 0.205, (150, 108, 70))
    m.batang((0.1, y, z + 0.2), (0.1, y, z + 1.2), 0.018, GELAP)
    m.segitiga((0.1, y, z + 1.2), (0.1, y, z + 0.34), (-0.6, y, z + 0.36), (244, 240, 230))

def bantaeng(m, acak):
    """Balla besar dan batu pelantikan di bawah payung."""
    z = teras(m, 'bantaeng', acak)
    rumah_besar(m, 'bantaeng', z, -0.2, -0.16, 1.14, 1.3)
    m.kerucut(0.82, 0.62, z, 0.24, 0.22, 0.08, (150, 146, 136), 16)
    batu_acak(m, acak, 0.82, 0.62, z + 0.14, 0.14, 0.14, 0.08, (116, 112, 104), 9, 5, 0.08)
    payung(m, 0.66, 0.86, z, GAYA['bantaeng']['kain'], 0.82)
    for y in (-0.7, -0.4): panji(m, 0.98, y, z, GAYA['bantaeng']['kain'] if y < -0.5 else (236, 228, 208), 1.1)

def dompu(m, acak):
    """Rumpun uma lengge: lumbung-rumah berpuncak runcing, dengan ikatan padi."""
    z = teras(m, 'dompu', acak)
    tempelkan(m, gk.rumah('v_dompu', 0, 2), -0.4, -0.4, z, 0.86, 1.4)
    tempelkan(m, gk.rumah('v_dompu', 1, 2), 0.52, -0.44, z, 0.6, 0.95)
    tempelkan(m, gk.rumah('v_dompu', 1, 2), -0.46, 0.54, z, 0.6, 0.95)
    for x, y in ((0.6, 0.6), (0.82, 0.44), (0.46, 0.86), (0.84, 0.78)):
        m.kerucut(x, y, z, 0.12, 0.03, 0.26, (212, 170, 72), 10)
        m.kerucut(x, y, z + 0.16, 0.055, 0.055, 0.03, GELAP, 10)

def masohi(m, acak):
    """Baileo terbuka di atas lantai karang, dengan batu pamali dan tiang adat."""
    z = teras(m, 'masohi', acak)
    gg = GAYA['masohi']
    bujur(m, 0.66, z, z + 0.2, KARANG, acak, -0.14, -0.14)
    b = balai('v_masohi', 0.64, 0.52, (4, 3), 0.5, 'baileo', 1.35, False)
    tempelkan(m, b, -0.14, -0.14, z + 0.2)
    tangga(m, 0.52, 2, z + 0.2, warnai(KARANG, 1.05))
    batu_acak(m, acak, 0.86, 0.6, z + 0.08, 0.17, 0.15, 0.07, (120, 116, 108), 9, 5, 0.08)
    for x, y in ((0.94, -0.6), (-0.6, 0.94)): tiang_ukir(m, x, y, z, 0.8, ((235, 228, 212), gg['kain'], (235, 228, 212)))


def pusat(kode):
    m, acak = Model(), random.Random(100 + list(GAYA).index(kode))
    globals()[kode](m, acak)
    return m

def daftar(kode):
    return [('pusat', kode, None), ('rumah', kode, 0), ('rumah', kode, 1), ('lumbung', kode, None)]

def _satu(t):
    jenis, kode, ragam = t
    if jenis == 'pusat': m, u = pusat(kode), gk.UKURAN['istana']
    elif jenis == 'rumah': m, u = gk.rumah('v_' + kode, ragam), gk.UKURAN['rumah']
    else: m, u = gk.lumbung('v_' + kode), gk.UKURAN['lumbung']
    nama = f'vasal_{kode}_{jenis}' + ('' if ragam is None else f'_{ragam}')
    gambar = render(m, **u)
    tulis(gambar, nama)
    return f"{nama} {u['ax'] * R} {u['ay'] * R} {gambar.width} {gambar.height}"

if __name__ == '__main__':
    with multiprocessing.Pool() as kolam:
        baru = kolam.map(_satu, [t for k in sys.argv[1:] or GAYA for t in daftar(k)], chunksize=1)
    nama = {b.split()[0] for b in baru}
    lama = open(f'{KELUAR}/jangkar.txt').read().splitlines()
    open(f'{KELUAR}/jangkar.txt', 'w').write('\n'.join([b for b in lama if b.split()[0] not in nama] + baru) + '\n')
