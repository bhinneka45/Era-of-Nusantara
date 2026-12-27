#!/usr/bin/env python3
"""Membuat semua sprite isometrik game (karya sendiri, kecuali dasar rumput di tools/aset).

Model 3D sederhana dirender dengan proyeksi isometrik 2:1.
Jalankan dari akar repositori: python3 tools/buat_gambar.py
"""
import sys
import math, os, random, re
import numpy as np
from PIL import Image, ImageDraw, ImageFilter

KELUAR = 'app/src/main/assets/gambar'
UBIN_L, UBIN_T = 128, 64   # ukuran petak belah ketupat
TINGGI_Z = 78              # piksel per satuan tinggi
S = 2                      # supersampling
R = 2                      # ketajaman: piksel gambar per piksel ukuran dasar
CAHAYA = np.array([-0.35, 0.55, 0.76]); CAHAYA /= np.linalg.norm(CAHAYA)


class Model:
    def __init__(self):
        self.tri = []   # (3 titik, warna)

    def segitiga(self, a, b, c, w):
        self.tri.append((np.array([a, b, c], float), w))

    def segiempat(self, a, b, c, d, w):
        self.segitiga(a, b, c, w); self.segitiga(a, c, d, w)

    def kotak(self, x0, y0, z0, x1, y1, z1, w):
        p = [(x, y, z) for z in (z0, z1) for y in (y0, y1) for x in (x0, x1)]
        for i in ((4, 5, 7, 6), (0, 1, 5, 4), (2, 3, 7, 6), (0, 2, 6, 4), (1, 3, 7, 5)):
            self.segiempat(*[p[k] for k in i], w)

    def kerucut(self, x, y, z, r0, r1, h, w, n=12, geser=(0, 0)):
        """Tabung/kerucut terpancung; geser = perpindahan pusat atas."""
        def titik(i, r, zz, dx, dy):
            a = 2 * math.pi * i / n
            return (x + dx + r * math.cos(a), y + dy + r * math.sin(a), zz)
        for i in range(n):
            a, b = titik(i, r0, z, 0, 0), titik(i + 1, r0, z, 0, 0)
            c, d = titik(i + 1, r1, z + h, *geser), titik(i, r1, z + h, *geser)
            self.segiempat(a, b, c, d, w)
            if r1 > 0.001:
                self.segitiga((x + geser[0], y + geser[1], z + h), d, c, w)

    def bola(self, x, y, z, rx, ry, rz, w, n=10, m=7):
        def t(i, j):
            a, b = 2 * math.pi * i / n, math.pi * j / m - math.pi / 2
            return (x + rx * math.cos(a) * math.cos(b), y + ry * math.sin(a) * math.cos(b), z + rz * math.sin(b))
        for i in range(n):
            for j in range(m):
                self.segiempat(t(i, j), t(i + 1, j), t(i + 1, j + 1), t(i, j + 1), w)

    def batang(self, a, b, r, w, n=6):
        """Silinder antara dua titik sembarang."""
        a, b = np.array(a, float), np.array(b, float)
        d = b - a; d /= np.linalg.norm(d)
        u = np.cross(d, (0, 0, 1) if abs(d[2]) < 0.9 else (1, 0, 0)); u /= np.linalg.norm(u)
        v = np.cross(d, u)
        r_ = lambda i: r * (math.cos(2 * math.pi * i / n) * u + math.sin(2 * math.pi * i / n) * v)
        for i in range(n):
            self.segiempat(a + r_(i), a + r_(i + 1), b + r_(i + 1), b + r_(i), w)

    def skala(self, xy, z):
        self.tri = [(p * np.array([xy, xy, z]), w) for p, w in self.tri]
        return self

    def putar(self, sudut):
        c, s = math.cos(sudut), math.sin(sudut)
        R = np.array([[c, -s, 0], [s, c, 0], [0, 0, 1]])
        self.tri = [(p @ R.T, w) for p, w in self.tri]


def render(model, lebar, tinggi, ax, ay, garis=True, bayang=0.0, derau=7, benih=1):
    """(ax, ay) = letak titik asal (kaki benda) di gambar. Semua ukuran dalam piksel dasar."""
    lebar, tinggi, ax, ay = lebar * R, tinggi * R, ax * R, ay * R
    ubin_l, ubin_t, tinggi_z = UBIN_L * R, UBIN_T * R, TINGGI_Z * R
    W, H = lebar * S, tinggi * S
    warna = np.zeros((H, W, 4), np.float32)
    dalam = np.full((H, W), -1e9, np.float32)
    for p, w in model.tri:
        n = np.cross(p[1] - p[0], p[2] - p[0])
        ln = np.linalg.norm(n)
        if ln < 1e-12: continue
        n /= ln
        if n @ np.array([1, 1, 0.82]) < 0: n = -n
        terang = 0.55 + 0.6 * max(0.0, n @ CAHAYA)
        sx = (ax + (p[:, 0] - p[:, 1]) * ubin_l / 2) * S
        sy = (ay + (p[:, 0] + p[:, 1]) * ubin_t / 2 - p[:, 2] * tinggi_z) * S
        d = p[:, 0] + p[:, 1] + 0.82 * p[:, 2]
        x0, x1 = max(int(sx.min()), 0), min(int(sx.max()) + 2, W)
        y0, y1 = max(int(sy.min()), 0), min(int(sy.max()) + 2, H)
        if x0 >= x1 or y0 >= y1: continue
        X, Y = np.meshgrid(np.arange(x0, x1) + 0.5, np.arange(y0, y1) + 0.5)
        det = (sy[1] - sy[2]) * (sx[0] - sx[2]) + (sx[2] - sx[1]) * (sy[0] - sy[2])
        if abs(det) < 1e-9: continue
        l0 = ((sy[1] - sy[2]) * (X - sx[2]) + (sx[2] - sx[1]) * (Y - sy[2])) / det
        l1 = ((sy[2] - sy[0]) * (X - sx[2]) + (sx[0] - sx[2]) * (Y - sy[2])) / det
        l2 = 1 - l0 - l1
        di = (l0 >= -1e-6) & (l1 >= -1e-6) & (l2 >= -1e-6)
        z = l0 * d[0] + l1 * d[1] + l2 * d[2]
        kena = di & (z > dalam[y0:y1, x0:x1])
        dalam[y0:y1, x0:x1][kena] = z[kena]
        warna[y0:y1, x0:x1][kena] = (*[min(255, c * terang) for c in w], 255)
    im = Image.fromarray(warna.astype(np.uint8), 'RGBA').resize((lebar, tinggi), Image.BOX)
    a = np.array(im, np.float32)
    rng = np.random.default_rng(benih)
    a[..., :3] = np.clip(a[..., :3] + rng.normal(0, derau * 0.5, a.shape[:2])[..., None], 0, 255)
    a[..., 3] = np.where(a[..., 3] > 110, 255, 0)
    im = Image.fromarray(a.astype(np.uint8), 'RGBA')
    hasil = Image.new('RGBA', im.size)
    if bayang:
        yy, xx = np.mgrid[0:tinggi, 0:lebar]
        r = ((xx - ax - bayang * ubin_l * 0.15) / (bayang * ubin_l * 0.5)) ** 2 + ((yy - ay) / (bayang * ubin_t * 0.5)) ** 2
        b = np.zeros((tinggi, lebar, 4), np.uint8)
        b[..., 3] = (np.clip(1 - r, 0, 1) ** 0.5 * 110).astype(np.uint8)
        hasil.alpha_composite(Image.fromarray(b, 'RGBA'))
    if garis:
        tepi = Image.new('RGBA', im.size, (30, 24, 16, 0))
        tepi.putalpha(im.getchannel('A').filter(ImageFilter.MaxFilter(5)).point(lambda v: 190 if v else 0))
        hasil.alpha_composite(tepi)
    hasil.alpha_composite(im)
    return hasil


jangkar = []
# Awalan nama yang dibuat; kosong = semuanya. Contoh: python3 tools/buat_gambar.py rumah_ fondasi_kecil
PILIH = []

def dipilih(nama):
    return not PILIH or nama.startswith(tuple(PILIH))

def daftar_gambar(nama, gambar, ax, ay):
    """Jangkar dan ukuran dicatat supaya game bisa menata sprite sebelum berkasnya dimuat."""
    if not dipilih(nama): return
    gambar.save(f'{KELUAR}/{nama}.webp', lossless=True, quality=100, method=6)
    jangkar.append(f'{nama} {ax} {ay} {gambar.width} {gambar.height}')

def simpan(nama, model, lebar, tinggi, ax, ay, **k):
    if not dipilih(nama): return
    daftar_gambar(nama, render(model, lebar, tinggi, ax, ay, **k), ax * R, ay * R)


# ---------- warga: menghadap +x, lalu diputar ke 8 arah ----------
PAKAIAN = {
    # kain bawah, selempang, sabuk, ikat kepala
    'sriwijaya': ((150, 34, 52), (236, 188, 70), (236, 188, 70), (190, 40, 46)),
    'melayu': ((36, 104, 92), (232, 224, 204), (206, 206, 214), (240, 236, 224)),
}

# Pakaian dinas pegawai istana: kain panjang gelap, selempang dan ikat kepala kerajaan.
DINAS = {
    'sriwijaya': ((74, 34, 110), (240, 200, 90), (232, 224, 204), (236, 188, 70)),
    'melayu': ((40, 56, 128), (236, 188, 70), (240, 236, 224), (36, 104, 92)),
}

# Pakaian kerja pegawai tukang (jalan, jembatan, sumur): baju cokelat bata, caping.
TUKANG = {
    'sriwijaya': ((150, 84, 40), (190, 40, 46), (70, 46, 30), (190, 40, 46)),
    'melayu': ((110, 100, 46), (36, 104, 92), (70, 46, 30), (36, 104, 92)),
}

# Warna muatan yang dipikul, menurut jenis sumber daya.
MUATAN = ('kayu', 'makanan', 'emas', 'batu', 'telur', 'daging')
KERJA = ('tebang', 'petik', 'tambang', 'bangun')
JALAN, GERAK = 8, 8   # jumlah bingkai jalan dan kerja

def antara(kunci, fase):
    """8 bingkai dari 4 pose kunci: bingkai ganjil berada di tengah dua pose."""
    a, b = kunci[fase // 2 % 4], kunci[(fase // 2 + fase % 2) % 4]
    return tuple((x + y) / 2 for x, y in zip(a, b)) if isinstance(a, tuple) else (a + b) / 2

def pikulan(m, jenis, x, z):
    """Muatan berpusat di (x, 0, z)."""
    if jenis == 'kayu':
        for dz, dx in ((0, -0.035), (0, 0.035), (0.055, 0)):
            m.batang((x + dx, -0.15, z + dz), (x + dx, 0.15, z + dz), 0.034, (150, 100, 58))
        return
    # keranjang anyaman berisi
    m.kerucut(x, 0, z - 0.04, 0.07, 0.11, 0.09, (170, 130, 76), 8)
    if jenis == 'telur':
        for dx, dy, dz in ((0, 0, 0.09), (-0.055, 0.04, 0.065), (0.055, -0.035, 0.065), (0.035, 0.055, 0.062), (-0.035, -0.055, 0.062)):
            m.bola(x + dx, dy, z + dz, 0.031, 0.031, 0.042, (248, 236, 208), 8, 5)
        return
    if jenis == 'daging':   # dua paha bertulang di atas alas daun
        m.kerucut(x, 0, z + 0.045, 0.105, 0.115, 0.014, (74, 128, 52), 10)
        for sisi in (-1, 1):
            m.bola(x - sisi * 0.025, sisi * 0.042, z + 0.09, 0.062, 0.042, 0.038, (176, 62, 58), 8, 5)
            m.batang((x + sisi * 0.02, sisi * 0.045, z + 0.095), (x + sisi * 0.095, sisi * 0.055, z + 0.125), 0.012, (240, 232, 214))
            m.bola(x + sisi * 0.1, sisi * 0.056, z + 0.128, 0.022, 0.022, 0.022, (240, 232, 214), 6, 4)
        return
    isi = {'makanan': (206, 40, 52), 'emas': (255, 208, 52), 'batu': (170, 172, 176)}[jenis]
    for dx, dy, dz in ((0, 0, 0.075), (-0.045, 0.035, 0.06), (0.045, -0.03, 0.06), (0.03, 0.05, 0.055), (-0.03, -0.05, 0.055)):
        m.bola(x + dx, dy, z + dz, 0.038, 0.038, 0.038, isi, 6, 4)

def alat(m, aksi, tangan, sudut):
    """Kapak atau beliung dari titik tangan; sudut 0 = tegak, makin besar makin ke depan."""
    hx, hz = tangan
    u = (hx + 0.2 * math.sin(sudut), 0, hz + 0.2 * math.cos(sudut))
    m.batang((hx - 0.03 * math.sin(sudut), 0, hz - 0.03 * math.cos(sudut)), u, 0.014, (112, 78, 46))
    maju = (math.cos(sudut), 0, -math.sin(sudut))
    besi = (190, 192, 200)
    if aksi == 'tebang':
        a = (u[0] + maju[0] * 0.09, 0, u[2] + maju[2] * 0.09)
        m.batang(u, a, 0.028, besi)
    elif aksi == 'bangun':  # palu
        m.batang((u[0] - maju[0] * 0.05, 0, u[2] - maju[2] * 0.05), (u[0] + maju[0] * 0.06, 0, u[2] + maju[2] * 0.06), 0.038, (138, 96, 58))
    else:
        for arah in (1, -1):
            m.batang(u, (u[0] + arah * maju[0] * 0.09, 0, u[2] + arah * maju[2] * 0.09 - 0.025), 0.018, besi)

TEMPUR = 12   # bingkai satu pukulan

def kurva(kunci, t):
    """Nilai pada saat t (0..1) dari daftar (saat, nilai...), dilunakkan di antara titik kunci."""
    for (ta, *a), (tb, *b) in zip(kunci, kunci[1:]):
        if ta <= t <= tb:
            u = (t - ta) / (tb - ta)
            u = u * u * (3 - 2 * u)
            return [x + (y - x) * u for x, y in zip(a, b)]
    return list(kunci[-1][1:])

# Saat 0 = hantaman mengenai lawan; lalu ditarik, ancang-ancang, dan melesat lagi menuju saat 1.
TUSUK = ((0, 0.19, 1.0), (0.12, 0.17, 0.9), (0.4, 0.03, 0.35), (0.6, -0.01, 0.2), (0.82, -0.1, 0.0), (1, 0.19, 1.0))
PUKUL = ((0, 0.17, 0.27, 1.9, 1.0), (0.15, 0.13, 0.31, 1.6, 0.8), (0.45, 0.04, 0.4, 0.3, 0.25),
         (0.8, -0.06, 0.47, -1.1, 0.0), (1, 0.17, 0.27, 1.9, 1.0))

# Letak tangan (kiri, kanan) tiap bingkai isyarat: menyodorkan, menunjuk, membuka tangan, melambai.
ISYARAT = (((0.11, -0.09, 0.22), (0.11, 0.09, 0.22)), ((0.16, -0.09, 0.38), (0.03, 0.11, 0.19)),
           ((0.15, -0.17, 0.3), (0.15, 0.17, 0.3)), ((0.06, -0.17, 0.47), (0.08, 0.09, 0.25)))
# Bingkai 4..6: tengah jalan dari diam ke gerak 1..3, supaya gerakannya halus.
ISYARAT += tuple(tuple(tuple(round((a + b) / 2, 3) for a, b in zip(diam, gerak)) for diam, gerak in zip(ISYARAT[0], ISYARAT[t]))
                 for t in (1, 2, 3))

def warga(fase, kerajaan, bawa=None, aksi=None, taruh=None, prajurit=False, serang=None, pukul=None, tongkat=False, halau=None, obor=False, pegawai=False, buku=False, pedang=False, tukang=False, isyarat=None, duduk=False, kuras=None):
    """isyarat = 0..3 gerak tangan saat bercakap atau menawarkan dagangan; duduk = bersila.
    fase 0 = diam, 1..8 = melangkah. aksi = pekerjaan (fase 0..7); taruh = 0..2 saat menaruh.
    serang/pukul = saat (0..1) dalam satu tusukan tombak / ayunan kapak.
    tongkat = membawa kayu gembala; halau = saat (0..1) mengayunkannya untuk memanggil hewan."""
    m = Model()
    kulit, hitam, emas = (188, 128, 88), (30, 22, 18), (236, 188, 70)
    kain, selempang, sabuk, ikat = (TUKANG if tukang else DINAS if pegawai else PAKAIAN)[kerajaan]
    langkah = 2 * math.pi * (fase - 1) / JALAN
    ayun = 0 if fase == 0 else 0.07 * math.cos(langkah)
    naik = 0 if fase == 0 else 0.012 * abs(math.sin(langkah))
    if aksi or serang is not None or pukul is not None:
        ayun, naik = 0, 0
    # Saat bertarung: kaki memasang kuda-kuda dan badan ikut condong mengikuti pukulan.
    condong, tusuk, hantam = 0, 0, None
    if serang is not None:
        tusuk, condong = kurva(TUSUK, serang)
    if pukul is not None:
        hx, hz, sudut, condong = kurva(PUKUL, pukul)
        hantam = (hx, hz), sudut
    # Membungkuk saat memetik dan menaruh: badan turun dan condong ke depan.
    bungkuk = 0
    if aksi == 'petik':
        bungkuk = antara((0.4, 1.0, 0.7, 1.0), fase)
    if taruh is not None:
        ayun, naik, bungkuk = 0, 0, (0.3, 0.8, 1.0)[taruh]
    mulai = len(m.tri)
    kuda = 0.075 if serang is not None or pukul is not None else 0
    # Prajurit (juga saat menusuk) berperhiasan; warga sipil berkain polos.
    tentara = prajurit or serang is not None
    sri = kerajaan == 'sriwijaya'
    logam = emas if sri else (214, 214, 224)
    for sisi, a in ((-0.045, ayun - kuda), (0.045, -ayun + kuda)):
        m.batang((0, sisi, 0.17 + naik), (a, sisi, 0.015), 0.03, kulit)
        m.kotak(a - 0.02, sisi - 0.028, 0, a + 0.05, sisi + 0.028, 0.025 if tentara else 0.018,
                hitam if tentara else (150, 100, 68))
        if tentara:
            m.bola(a * 0.86, sisi, 0.045, 0.034, 0.034, 0.009, logam, 8, 4)    # gelang kaki
    pinggang = len(m.tri)
    tanda = (168, 52, 42) if sri else (44, 120, 96)     # warna kerajaan pada warga
    if tukang:                      # baju kerja pendek dan sabuk kain
        m.kerucut(0, 0, 0.11 + naik, 0.096, 0.078, 0.12, warnai(kain, 0.7), 12)
        m.kerucut(0, 0, 0.215 + naik, 0.08, 0.092, 0.12, kain, 10)
        m.kerucut(0, 0, 0.215 + naik, 0.083, 0.083, 0.03, selempang, 10)
    elif pegawai and not tentara:     # baju lengan pendek, kain panjang, dan selempang
        m.kerucut(0, 0, 0.07 + naik, 0.097, 0.078, 0.16, kain, 12)
        m.kerucut(0, 0, 0.09 + naik, 0.098, 0.096, 0.016, selempang, 12)
        m.kerucut(0, 0, 0.215 + naik, 0.08, 0.092, 0.12, kain, 10)
        m.kerucut(0, 0, 0.215 + naik, 0.083, 0.083, 0.028, sabuk, 10)
        m.batang((0.09, -0.065, 0.32 + naik), (0.088, 0.065, 0.22 + naik), 0.024, selempang)
        m.kerucut(0, 0, 0.318 + naik, 0.08, 0.055, 0.02, emas, 12)
    elif not tentara:
        polos = (176, 146, 104) if sri else (126, 138, 128)
        m.kerucut(0, 0, 0.09 + naik, 0.097, 0.078, 0.14, polos, 12)     # kain dililit
        m.segiempat((0.09, -0.03, 0.215 + naik), (0.096, 0.028, 0.215 + naik), (0.112, 0.012, 0.085 + naik),
                    (0.104, -0.04, 0.11 + naik), warnai(polos, 0.72))   # lipatan ujung kain
        m.kerucut(0, 0, 0.21 + naik, 0.084, 0.082, 0.03, tanda, 12)
        m.bola(0.086, 0, 0.222 + naik, 0.018, 0.022, 0.018, tanda, 8, 5)
        m.kerucut(0, 0, 0.235 + naik, 0.074, 0.088, 0.1, kulit, 10)
    else:
        if sri:
            bawah, jari = 0.11, 0.1
            m.kerucut(0, 0, 0.11 + naik, 0.1, 0.076, 0.12, kain, 10)    # kain selutut berbenang emas
            m.kerucut(0, 0, 0.11 + naik, 0.103, 0.101, 0.012, emas, 14)
        else:
            bawah, jari = 0.08, 0.096
            m.kerucut(0, 0, 0.08 + naik, 0.096, 0.076, 0.15, kain, 10)  # kain panjang
            m.kerucut(0, 0, 0.1 + naik, 0.096, 0.093, 0.016, selempang, 10)
        for k in range(14):                                             # motif songket
            sudut_ = k * math.pi / 7
            r_ = jari - 0.011
            m.bola(r_ * math.cos(sudut_), r_ * math.sin(sudut_), bawah + 0.06 + naik, 0.01, 0.01, 0.01, logam, 5, 3)
        m.kotak(0.082, -0.022, bawah + 0.01 + naik, 0.102, 0.022, 0.225 + naik,
                (214, 160, 56) if sri else (232, 224, 204))             # kain depan
        m.kerucut(0, 0, 0.215 + naik, 0.075, 0.088, 0.12, kulit, 10)    # badan bertelanjang dada
        m.kerucut(0, 0, 0.215 + naik, 0.08, 0.08, 0.028, sabuk, 10)
        m.bola(0.092, 0, 0.228 + naik, 0.018, 0.024, 0.02, logam, 8, 5)  # kepala sabuk
        m.batang((0.082, -0.06, 0.32 + naik), (0.08, 0.06, 0.23 + naik), 0.022, selempang)
        m.batang((-0.082, -0.06, 0.32 + naik), (-0.08, 0.06, 0.23 + naik), 0.022, selempang)
        m.kerucut(0, 0, 0.318 + naik, 0.078, 0.052, 0.022, logam, 12)    # kalung lebar
    # Letak tangan (x, z) menurut yang sedang dilakukan.
    tangan = None
    if hantam:
        tangan = hantam[0]
    elif aksi in ('tebang', 'tambang', 'bangun'):
        tangan = antara(((-0.04, 0.46), (0.06, 0.44), (0.17, 0.27), (0.1, 0.36)), fase)
    elif aksi == 'petik':
        tangan = antara(((0.14, 0.26), (0.19, 0.2), (0.11, 0.3), (0.19, 0.18)), fase)
    for sisi, a in ((-0.11, -ayun), (0.11, ayun)):
        if serang is not None and sisi < 0:
            ujung = (tusuk, sisi, 0.27)
        elif tangan:
            ujung = (tangan[0], sisi * 0.35, tangan[1])
        elif halau is not None:
            g = math.sin(halau * math.tau)
            ujung = (0.13, -0.13 - 0.03 * g, 0.31 + 0.03 * g) if sisi < 0 else (0.08 + 0.05 * g, 0.15, 0.4 + 0.05 * g)
        elif buku and sisi < 0:
            ujung = (0.13, -0.075, 0.29 + naik)
        elif isyarat is not None:
            ujung = ISYARAT[isyarat][sisi > 0]
        elif kuras is not None:     # kedua tangan memegang tali ember di atas sumur
            ujung = (0.17, 0.03 if sisi > 0 else -0.03, (0.3, 0.25, 0.2, 0.34)[kuras])
        elif pedang and sisi < 0 and pukul is None:
            ujung = (0.13, -0.13, 0.27 + naik)
        elif obor and sisi < 0:
            ujung = (0.11, -0.13, 0.34 + naik)
        elif tongkat and sisi < 0:
            ujung = (a * 0.6 + 0.07, sisi * 1.15, 0.27 + naik)
        elif taruh is not None:
            ujung = (0.19, sisi * 0.6, 0.24)
        elif bawa:
            ujung = (0.01, sisi * 0.9, (0.45 if bawa == 'kayu' else 0.5) + naik)
        else:
            ujung = (a, sisi, 0.18 + naik)
        bahu = np.array((0, sisi * 0.85, 0.31 + naik))
        m.batang(bahu, ujung, 0.024, kulit)
        if obor and sisi < 0:     # obor bambu; apinya digambar aplikasi
            h = np.array(ujung)
            m.batang(h - (0.02, 0, 0.1), h + (0.012, 0, 0.14), 0.016, (156, 128, 72))
            m.kerucut(h[0] + 0.012, h[1], h[2] + 0.13, 0.024, 0.036, 0.04, (60, 40, 28), 8)
        if (tongkat or halau is not None) and sisi < 0:     # kayu gembala berujung lengkung
            h = np.array(ujung)
            condong_ = 0.1 if halau is None else 0.2 + 0.14 * math.sin(halau * math.tau)
            arah_ = np.array((math.sin(condong_), -0.12, math.cos(condong_)))
            puncak = h + arah_ * 0.34
            kayu_ = (126, 88, 50)
            m.batang(h - arah_ * 0.22, puncak, 0.017, kayu_)
            lengkung = [puncak, puncak + (0.04, 0, 0.035), puncak + (0.085, 0, 0.02), puncak + (0.095, 0, -0.025)]
            for p0, p1 in zip(lengkung, lengkung[1:]):
                m.batang(p0, p1, 0.016, kayu_)
        if tentara:     # gelang lengan atas dan pergelangan
            for f, r_ in ((0.3, 0.031), (0.82, 0.029)):
                titik = bahu + (np.array(ujung) - bahu) * f
                arah_ = (np.array(ujung) - bahu) / np.linalg.norm(np.array(ujung) - bahu)
                m.batang(titik - arah_ * 0.012, titik + arah_ * 0.012, r_, logam, 8)
    m.bola(0, 0, 0.395 + naik, 0.064, 0.064, 0.064, kulit)
    for sisi in (-0.024, 0.024):    # mata dan alis
        m.bola(0.059, sisi, 0.4 + naik, 0.008, 0.011, 0.008, (250, 244, 232), 6, 4)
        m.bola(0.066, sisi, 0.4 + naik, 0.005, 0.006, 0.006, hitam, 6, 4)
        m.batang((0.061, sisi - 0.016, 0.415 + naik), (0.061, sisi + 0.016, 0.415 + naik), 0.0035, hitam, 4)
    m.batang((0.058, -0.016, 0.37 + naik), (0.058, 0.016, 0.37 + naik), 0.004, (120, 60, 50), 4)
    m.bola(-0.014, 0, 0.418 + naik, 0.07, 0.07, 0.052, hitam)
    if tukang:      # caping bambu berikat warna kerajaan
        m.kerucut(0, 0, 0.458 + naik, 0.07, 0.068, 0.016, ikat, 12)
        m.kerucut(0, 0, 0.468 + naik, 0.122, 0.01, 0.072, (206, 170, 96), 14)
    elif not tentara and not pegawai:
        m.bola(-0.02, 0, 0.482 + naik, 0.033, 0.033, 0.033, hitam, 8, 5)     # sanggul
        m.kerucut(0, 0, 0.424 + naik, 0.072, 0.07, 0.018, tanda, 12)         # ikat kepala sederhana
    else:
        if sri:                                                          # ikat kepala runcing
            m.kerucut(0, 0, 0.415 + naik, 0.071, 0.069, 0.026, ikat, 12)
            m.segitiga((0.02, -0.06, 0.44 + naik), (0.02, 0.06, 0.44 + naik), (-0.03, 0, 0.53 + naik), ikat)
            m.kerucut(0, 0, 0.415 + naik, 0.074, 0.074, 0.008, emas, 12)
        else:                                                           # destar putih berbuntut
            m.kerucut(0, 0, 0.41 + naik, 0.074, 0.06, 0.05, ikat, 12)
            m.batang((-0.06, 0, 0.43 + naik), (-0.1, 0.02, 0.33 + naik), 0.018, ikat)
        m.bola(0.072, 0, 0.438 + naik, 0.012, 0.017, 0.017, (60, 150, 120) if sri else (200, 60, 60), 6, 4)
        for sisi in (-0.068, 0.068):
            m.bola(0.008, sisi, 0.378 + naik, 0.012, 0.012, 0.016, logam, 6, 4)    # anting
    if pegawai:
        besi, gagang, sarung = (206, 210, 220), (140, 96, 52), (96, 62, 38)
        if not pedang:    # pedang tersarung di pinggang kiri
            m.batang((0.05, 0.105, 0.235 + naik), (-0.11, 0.125, 0.11 + naik), 0.022, sarung)
            m.batang((0.05, 0.105, 0.235 + naik), (0.11, 0.1, 0.285 + naik), 0.018, gagang)
            m.bola(0.05, 0.106, 0.235 + naik, 0.022, 0.022, 0.022, emas, 6, 4)
        else:             # sarung kosong, bilah di tangan kanan
            m.batang((0.05, 0.105, 0.235 + naik), (-0.11, 0.125, 0.11 + naik), 0.018, sarung)
            if hantam:
                h = np.array((hantam[0][0], -0.04, hantam[0][1]))
                arah_ = np.array((math.sin(hantam[1]), 0, math.cos(hantam[1])))
            else:
                h = np.array((0.13, -0.13, 0.27 + naik))
                arah_ = np.array((0.55, 0, 0.83))
            m.batang(h - arah_ * 0.05, h + arah_ * 0.03, 0.02, gagang)
            m.batang(h + arah_ * 0.03, h + arah_ * 0.05, 0.034, emas)
            m.batang(h + arah_ * 0.05, h + arah_ * 0.27, 0.019, besi)
            m.batang(h + arah_ * 0.27, h + arah_ * 0.33, 0.01, besi)
    if tukang and not aksi:     # cangkul dipanggul di bahu kanan
        gagang, besi = (126, 88, 50), (150, 152, 160)
        m.batang((0.13, -0.115, 0.22 + naik), (-0.17, -0.105, 0.47 + naik), 0.016, gagang)
        m.kotak(-0.2, -0.165, 0.37 + naik, -0.165, -0.05, 0.49 + naik, besi)
    if buku:    # catatan lontar: bilah daun bertumpuk diikat tali
        for k in range(3):
            z = 0.285 + naik + k * 0.017
            m.kotak(0.115, -0.15, z, 0.2, -0.005, z + 0.012, (222, 196, 136) if k % 2 == 0 else (196, 164, 104))
        m.kotak(0.152, -0.152, 0.283 + naik, 0.165, -0.003, 0.337 + naik, (150, 60, 44))
    if hantam and pedang:
        pass
    elif hantam:
        alat(m, 'tebang', *hantam)
    elif aksi in ('tebang', 'tambang', 'bangun'):
        alat(m, aksi, tangan, antara((-0.9, 0.0, 1.9, 1.0), fase))
    if prajurit:
        # tombak di tangan kanan, perisai panjang di tangan kiri
        kayu, besi = (112, 78, 46), (200, 202, 212)
        if serang is None:
            m.batang((0.02 - ayun * 0.5, -0.125, 0.04), (0.06 - ayun * 0.5, -0.125, 0.66), 0.012, kayu)
            m.kerucut(0.063 - ayun * 0.5, -0.125, 0.65, 0.028, 0, 0.1, besi, 6)
        else:   # tombak mendatar: ditarik, lalu ditusukkan
            x = tusuk
            m.batang((x - 0.22, -0.125, 0.27), (x + 0.3, -0.125, 0.27), 0.012, kayu)
            m.batang((x + 0.3, -0.125, 0.27), (x + 0.4, -0.125, 0.27), 0.022, besi)
        perisai, hias = ((120, 40, 36), emas) if kerajaan == 'sriwijaya' else ((30, 84, 74), (206, 206, 214))
        m.kotak(0.03 + ayun * 0.5, 0.115, 0.1, 0.075 + ayun * 0.5, 0.15, 0.36, perisai)
        for z in (0.1, 0.348):
            m.kotak(0.027 + ayun * 0.5, 0.11, z, 0.082 + ayun * 0.5, 0.156, z + 0.012, hias)
        m.bola(0.053 + ayun * 0.5, 0.158, 0.23, 0.022, 0.014, 0.03, hias, 8, 5)
        # rumbai di bawah mata tombak
        pangkal = np.array((0.06 - ayun * 0.5, -0.125, 0.645) if serang is None else (tusuk + 0.29, -0.125, 0.27))
        for k in range(8):
            sudut_ = k * math.tau / 8
            jatuh = (0.035 * math.cos(sudut_), 0.035 * math.sin(sudut_), -0.065) if serang is None \
                else (-0.065, 0.035 * math.cos(sudut_), 0.035 * math.sin(sudut_))
            m.batang(pangkal, pangkal + jatuh, 0.007, (200, 40, 40) if sri else (232, 224, 204), 4)
    if bawa and taruh is None:
        # Kayu dipikul, keranjang dijunjung di kepala.
        pikulan(m, bawa, 0.0, (0.5 if bawa == 'kayu' else 0.57) + naik)
    if bungkuk:
        badan = lambda p: p + np.array([1, 0, 0]) * (p[:, 2:3] - 0.17).clip(0) * 0.7 * bungkuk \
            - np.array([0, 0, 1]) * (p[:, 2:3] - 0.17).clip(0) * 0.3 * bungkuk
        m.tri = m.tri[:pinggang] + [(badan(p), w) for p, w in m.tri[pinggang:]]
    if condong:
        maju = lambda p: p + np.array([1, 0, 0]) * (p[:, 2:3] - 0.17).clip(0) * 0.3 * condong \
            + np.array([0.035 * condong, 0, 0])
        m.tri = m.tri[:pinggang] + [(maju(p), w) for p, w in m.tri[pinggang:]]
    if taruh is not None and bawa:
        x, z = ((0.2, 0.26), (0.24, 0.13), (0.27, 0.05))[taruh]
        pikulan(m, bawa, x, z)
    if kuras is not None:     # ember kayu bertali, dinaik-turunkan
        z = (0.3, 0.25, 0.2, 0.34)[kuras]
        m.batang((0.17, 0, z), (0.2, 0, z - 0.09), 0.009, (196, 172, 120))
        m.kerucut(0.2, 0, z - 0.17, 0.05, 0.065, 0.08, (132, 92, 52), 10)
    if duduk:       # bersila: badan turun, kaki dilipat di depan
        turun = np.array([0, 0, -0.11])
        badan_ = [(p + turun, w) for p, w in m.tri[pinggang:]]
        m.tri = []
        for sisi in (-1, 1):
            m.batang((0, sisi * 0.04, 0.06), (0.09, sisi * 0.13, 0.03), 0.033, kulit)
            m.batang((0.09, sisi * 0.13, 0.03), (0.13, -sisi * 0.02, 0.025), 0.027, kulit)
        m.kerucut(0, 0, 0.0, 0.11, 0.08, 0.08, kain, 12)
        m.tri += badan_
    return m


def perempuan(fase, kerajaan, aksi=None, t=0):
    """Berkemben dan berkain panjang, bersanggul. fase 0 = diam, 1..8 = melangkah; t = 0..3 saat bekerja."""
    m = Model()
    kulit, hitam = (196, 138, 98), (30, 22, 18)
    sri = kerajaan == 'sriwijaya'
    kemben, kain, hias = ((168, 52, 42), (112, 68, 52), (236, 188, 70)) if sri \
        else ((44, 120, 96), (84, 74, 104), (232, 224, 204))
    langkah = 2 * math.pi * (fase - 1) / JALAN
    ayun = 0 if fase == 0 else 0.045 * math.cos(langkah)
    naik = 0 if fase == 0 else 0.01 * abs(math.sin(langkah))
    g = math.sin(t / 4 * math.tau)
    jongkok = 0.09 if aksi in ('cuci', 'duduk', 'tawar') else 0.07 if aksi == 'timba' else 0
    for sisi, a in ((-0.035, ayun), (0.035, -ayun)):
        m.kotak(a - 0.02, sisi - 0.025, 0, a + 0.05, sisi + 0.025, 0.022, (150, 100, 68))
        m.batang((0, sisi, 0.1), (a, sisi, 0.015), 0.022, kulit)
    mulai = len(m.tri)
    m.kerucut(0, 0, 0.04 + naik, 0.105 + jongkok * 0.4, 0.068, 0.2 - jongkok, kain, 12)   # kain panjang
    m.kerucut(0, 0, 0.07 + naik, 0.104 + jongkok * 0.3, 0.098, 0.014, hias, 12)
    z = 0.23 + naik - jongkok
    m.kerucut(0, 0, z, 0.068, 0.078, 0.075, kemben, 10)
    m.kerucut(0, 0, z + 0.073, 0.078, 0.062, 0.02, hias, 10)
    m.kerucut(0, 0, z + 0.09, 0.062, 0.05, 0.02, kulit, 10)
    for sisi in (-1, 1):
        bahu = (0, sisi * 0.072, z + 0.09)
        if aksi in ('isyarat', 'tawar'):
            hx, hy, hz = ISYARAT[t][sisi > 0]
            ujung = (hx, hy * 0.85, hz - 0.01 - jongkok)
        elif aksi in ('cuci', 'duduk'):
            ujung = (0.17 + 0.025 * g, sisi * 0.04, 0.12 + 0.015 * sisi * g)
        elif aksi == 'sapu':
            ujung = (0.11 + 0.04 * g, sisi * 0.02 + 0.06 * g, 0.22 + sisi * 0.04)
        elif aksi == 'timba':
            ujung = (0.14, sisi * 0.05, 0.14 + 0.05 * g)
        elif aksi == 'air' and sisi > 0:
            ujung = (0.015, 0.07, z + 0.26)     # memegang kendi di kepala
        else:
            ujung = (-sisi * ayun, sisi * 0.1, z - 0.07)
        m.batang(bahu, ujung, 0.019, kulit)
    kz = z + 0.16
    m.bola(0, 0, kz, 0.058, 0.058, 0.06, kulit)
    for sisi in (-0.021, 0.021):
        m.bola(0.054, sisi, kz + 0.005, 0.008, 0.01, 0.008, (250, 244, 232), 6, 4)
        m.bola(0.06, sisi, kz + 0.005, 0.005, 0.006, 0.006, hitam, 6, 4)
    m.batang((0.053, -0.012, kz - 0.023), (0.053, 0.012, kz - 0.023), 0.004, (150, 60, 60), 4)
    m.bola(-0.015, 0, kz + 0.022, 0.066, 0.066, 0.05, hitam)
    m.bola(-0.065, 0, kz, 0.042, 0.042, 0.042, hitam, 8, 5)         # sanggul di tengkuk
    m.bola(-0.075, 0.03, kz + 0.022, 0.015, 0.015, 0.015, (250, 244, 232), 6, 4)   # bunga
    def kendi(x, y, dasar):
        tanah = (176, 98, 62)
        m.bola(x, y, dasar + 0.05, 0.062, 0.062, 0.055, tanah)
        m.kerucut(x, y, dasar + 0.095, 0.03, 0.04, 0.035, warnai(tanah, 0.85), 8)
    if aksi == 'air':
        kendi(-0.005, 0, kz + 0.055)
    if aksi == 'timba':
        kendi(0.19, 0, 0.04 + 0.05 * g)
    if aksi == 'cuci':      # bak kayu berisi cucian
        m.kerucut(0.24, 0, 0, 0.085, 0.105, 0.075, (128, 92, 56), 10)
        m.kerucut(0.24, 0, 0.07, 0.092, 0.092, 0.01, (120, 178, 204), 10)
        m.bola(0.22 + 0.02 * g, 0, 0.095, 0.052, 0.04, 0.026 + 0.008 * abs(g), (228, 220, 200), 8, 5)
        m.bola(0.28, -0.04, 0.085, 0.022, 0.022, 0.015, (240, 248, 252), 6, 4)
    if aksi == 'sapu':      # sapu lidi
        pangkal = np.array((0.11 + 0.04 * g, 0.06 * g, 0.28))
        ujung = np.array((0.24 + 0.05 * g, 0.14 * g, 0.07))
        m.batang(pangkal, ujung, 0.011, (150, 112, 66))
        for k in range(-3, 4):
            m.batang(ujung, ujung + (0.03, k * 0.022, -0.065), 0.005, (176, 148, 92), 4)
    return m

def anak(fase, kerajaan, main=None, putri=False):
    """Anak-anak: kecil, berkepala agak besar. main = 0..3 saat melompat riang."""
    m = Model()
    kulit, hitam = (196, 136, 94), (30, 22, 18)
    kain = (190, 82, 54) if kerajaan == 'sriwijaya' else (64, 140, 118)
    langkah = 2 * math.pi * (fase - 1) / JALAN
    ayun = 0 if fase == 0 else 0.055 * math.cos(langkah)
    lompat = 0 if main is None else (0, 0.05, 0.09, 0.05)[main]
    naik = lompat + (0 if fase == 0 else 0.012 * abs(math.sin(langkah)))
    for sisi, a in ((-0.03, ayun), (0.03, -ayun)):
        m.batang((0, sisi, 0.1 + naik), (a, sisi, 0.012 + lompat), 0.022, kulit)
    if putri:       # kemben dan kain panjang warna terang
        kain = (206, 92, 120) if kerajaan == 'sriwijaya' else (218, 150, 62)
        m.kerucut(0, 0, 0.04 + naik, 0.078, 0.05, 0.1, kain, 10)
        m.kerucut(0, 0, 0.13 + naik, 0.05, 0.056, 0.055, warnai(kain, 1.2), 10)
        m.kerucut(0, 0, 0.185 + naik, 0.052, 0.04, 0.02, kulit, 10)
    else:
        m.kerucut(0, 0, 0.07 + naik, 0.064, 0.05, 0.065, kain, 10)
        m.kerucut(0, 0, 0.13 + naik, 0.048, 0.056, 0.07, kulit, 10)
    for sisi in (-1, 1):
        ujung = (0.02, sisi * 0.11, 0.27 + naik - (0.04 if main == 0 else 0)) if main is not None \
            else (-sisi * ayun, sisi * 0.072, 0.11 + naik)
        m.batang((0, sisi * 0.05, 0.19 + naik), ujung, 0.017, kulit)
    kz = 0.26 + naik
    m.bola(0, 0, kz, 0.058, 0.058, 0.058, kulit)
    for sisi in (-0.022, 0.022):
        m.bola(0.053, sisi, kz + 0.004, 0.009, 0.011, 0.009, (250, 244, 232), 6, 4)
        m.bola(0.06, sisi, kz + 0.004, 0.006, 0.007, 0.007, hitam, 6, 4)
    m.batang((0.052, -0.012, kz - 0.022), (0.052, 0.012, kz - 0.022), 0.004, (150, 60, 50), 4)
    m.bola(-0.014, 0, kz + 0.022, 0.062, 0.062, 0.046, hitam)
    if putri:       # sanggul kecil berbunga
        m.bola(-0.066, 0, kz + 0.012, 0.038, 0.038, 0.038, hitam, 8, 5)
        m.bola(-0.06, 0.036, kz + 0.035, 0.018, 0.018, 0.018, (250, 240, 200), 6, 4)
    else:
        m.bola(0.0, 0, kz + 0.068, 0.022, 0.022, 0.024, hitam, 6, 4)     # kuncung
    return m

def sumur():
    """Sumur lama: lubang di tanah berlantai papan, tiang bambu, dan atap rumbia."""
    m = Model()
    tanah, papan, bambu, rumbia = (132, 102, 68), (150, 108, 66), (176, 150, 84), (166, 134, 74)
    m.kerucut(0, 0, 0, 0.3, 0.28, 0.012, tanah, 14)
    m.kerucut(0, 0, 0.012, 0.2, 0.2, 0.004, (44, 36, 28), 14)
    m.kerucut(0, 0, 0.016, 0.16, 0.16, 0.004, (64, 120, 150), 14)
    for k in range(3):      # lantai papan di sisi depan, tempat berjongkok
        x = 0.22 + k * 0.065
        m.kotak(x, -0.24, 0, x + 0.052, 0.24, 0.025, warnai(papan, 1 - 0.1 * (k % 2)))
    for x in (-0.24, 0.2):
        for y in (-0.28, 0.28):
            m.batang((x, y, 0), (x, y, 0.58), 0.022, bambu)
            m.batang((x, y, 0.3), (x, y, 0.32), 0.028, warnai(bambu, 0.7))     # ruas bambu
    m.batang((-0.02, -0.28, 0.46), (-0.02, 0.28, 0.46), 0.022, bambu)
    for y in (-0.28, 0.28):
        m.batang((-0.24, y, 0.46), (0.2, y, 0.46), 0.016, bambu)
    m.batang((0, 0.03, 0.46), (0, 0.03, 0.2), 0.006, (214, 196, 150), 4)     # tali timba
    m.kerucut(0, 0.03, 0.12, 0.048, 0.062, 0.085, (112, 78, 48), 8)
    m.kerucut(0, 0.03, 0.17, 0.062, 0.062, 0.012, (78, 56, 36), 8)
    atap_pelana(m, -0.26, -0.3, 0.22, 0.3, 0.57, 0.2, rumbia, 0.1)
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

def obor_batu():
    """Obor batu kecil; apinya digambar aplikasi."""
    m = Model()
    batu = (142, 140, 136)
    m.kerucut(0, 0, 0, 0.085, 0.07, 0.045, warnai(batu, 0.8), 8)
    m.kerucut(0, 0, 0.045, 0.042, 0.034, 0.17, batu, 8)
    m.kerucut(0, 0, 0.215, 0.038, 0.072, 0.05, warnai(batu, 1.1), 8)
    m.kerucut(0, 0, 0.263, 0.05, 0.05, 0.006, (52, 40, 32), 8)
    return m

def panji(m, x, y, tinggi, kain, emas):
    """Umbul-umbul di tiang bambu."""
    m.batang((x, y, 0), (x, y, tinggi), 0.018, (156, 128, 72))
    m.segitiga((x, y, tinggi), (x, y, tinggi * 0.45), (x + 0.26, y - 0.1, tinggi * 0.8), kain)
    m.bola(x, y, tinggi + 0.02, 0.03, 0.03, 0.03, emas, 8, 5)

def tugu_alun(kerajaan, tahap):
    """Hiasan tengah alun-alun: batu tegak (Wanua), prasasti berpayung naga (Kedatuan),
    lalu prasasti berarca singa dan payung kebesaran (Kemaharajaan)."""
    m = Model()
    kain, selempang = PAKAIAN[kerajaan][0], PAKAIAN[kerajaan][1]
    batu, tua, emas = (146, 142, 134), (108, 104, 98), (236, 188, 70)
    if tahap == 0:
        for x, y, t, r in ((0, 0, 0.5, 0.11), (-0.28, 0.14, 0.3, 0.085), (0.2, -0.26, 0.24, 0.08)):
            m.kerucut(x, y, 0, r, r * 0.55, t, batu, 7)
            m.bola(x, y, t, r * 0.55, r * 0.55, 0.05, batu, 7, 4)
        m.kerucut(0.24, 0.2, 0, 0.15, 0.14, 0.07, tua, 9)
        panji(m, -0.45, -0.45, 0.8, kain, (112, 78, 46))
        return m
    lebar = 0.34 if tahap == 1 else 0.44
    m.kotak(-lebar, -lebar, 0, lebar, lebar, 0.08, tua)
    m.kotak(-lebar * 0.7, -lebar * 0.7, 0.08, lebar * 0.7, lebar * 0.7, 0.15, batu)
    m.kotak(-0.07, -0.17, 0.15, 0.05, 0.17, 0.55, batu)        # prasasti
    for k in range(5):                                          # baris aksara
        m.kotak(0.05, -0.13, 0.22 + k * 0.058, 0.056, 0.13, 0.24 + k * 0.058, (78, 74, 68))
    for i in range(5):                                          # kepala naga memayungi
        y = -0.16 + i * 0.08
        m.bola(-0.01, y, 0.59 + (2 - abs(i - 2)) * 0.035, 0.05, 0.045, 0.05, tua, 8, 5)
    panji(m, -0.55, -0.4, 0.95, kain, emas)
    panji(m, -0.4, -0.55, 0.95, selempang, emas)
    if tahap == 2:
        for y in (-0.3, 0.3):                                   # sepasang arca singa
            m.kotak(0.2, y - 0.07, 0.08, 0.38, y + 0.07, 0.15, batu)
            m.bola(0.27, y, 0.2, 0.075, 0.06, 0.07, batu, 8, 6)
            m.bola(0.33, y, 0.29, 0.055, 0.055, 0.055, batu, 8, 6)
            m.bola(0.31, y, 0.3, 0.05, 0.068, 0.06, tua, 8, 5)
        m.batang((-0.25, 0.25, 0.15), (-0.25, 0.25, 1.0), 0.018, emas)    # payung bersusun
        for z, r in ((0.8, 0.22), (0.92, 0.15), (1.02, 0.09)):
            m.kerucut(-0.25, 0.25, z, r, 0.02, 0.07, selempang if z < 0.9 else emas, 12)
    return m

# ---------- alun-alun (petak 5 x 4; titik asal = tengah lapangan) ----------
def datar(m, x0, y0, x1, y1, w, z=0.0):
    m.segiempat((x0, y0, z), (x1, y0, z), (x1, y1, z), (x0, y1, z), w)

def bulat(m, x, y, rx, ry, w, z, n=7, putar=0.0):
    t = [(x + rx * math.cos(putar + 2 * math.pi * i / n), y + ry * math.sin(putar + 2 * math.pi * i / n), z) for i in range(n)]
    for i in range(n):
        m.segitiga((x, y, z), t[i], t[(i + 1) % n], w)

def lantai_alun(tahap):
    """Lantai alun-alun: tanah padat bertepi batu kali (Wanua), pelataran bata (Kedatuan),
    lalu bata berpola dengan batu andesit (Kemaharajaan). Disusun menghadap utara lalu diputar,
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
        dasar = (164, 96, 68) if tahap == 1 else (156, 82, 60)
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
    andesit = (150, 146, 138)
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
        for r, w in ((1.62, krem), (1.54, (156, 82, 60)), (1.36, andesit), (1.22, (156, 82, 60))):   # belah ketupat bersusun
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

def gapura_alun(tahap):
    """Satu sisi gapura jalan masuk: tiang bambu berjanur, lalu pilar bata."""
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
    bata, batu = (168, 94, 66), (158, 152, 142)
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

def balai_alun(kerajaan, tahap):
    """Balai kecil tempat tetua: panggung bertiang beratap rumbia, ijuk, lalu sirap berhias emas."""
    m = Model()
    kayu = (128, 90, 56)
    atap = ((184, 148, 84), (92, 70, 50), (108, 58, 44))[tahap]
    kain = PAKAIAN[kerajaan][0]
    for x in (-0.3, 0.3):
        for y in (-0.24, 0.24):
            m.batang((x, y, 0), (x, y, 0.56), 0.026, kayu, 8)
    m.kotak(-0.37, -0.3, 0.12, 0.37, 0.3, 0.17, warnai(kayu, 1.15))
    m.kotak(-0.2, -0.16, 0.17, 0.2, 0.16, 0.185, kain)
    puncak = 0.92
    s = [(-0.47, -0.4, 0.52), (0.47, -0.4, 0.52), (0.47, 0.4, 0.52), (-0.47, 0.4, 0.52)]
    a, b = (-0.2, 0, puncak), (0.2, 0, puncak)
    m.segiempat(s[0], s[1], b, a, warnai(atap, 0.9))
    m.segiempat(s[3], s[2], b, a, atap)
    m.segitiga(s[1], s[2], b, warnai(atap, 0.82))
    m.segitiga(s[0], s[3], a, warnai(atap, 0.82))
    for f in (0.25, 0.5, 0.75):                               # lapisan atap
        m.batang((-0.47 + 0.27 * f, 0.4 * (1 - f) + 0.006, 0.52 + 0.4 * f), (0.47 - 0.27 * f, 0.4 * (1 - f) + 0.006, 0.52 + 0.4 * f), 0.008, warnai(atap, 0.7), 4)
    m.batang(a, b, 0.022, (236, 188, 70) if tahap == 2 else warnai(atap, 0.65), 8)
    if tahap:
        for x in (-0.2, 0.2):
            m.kerucut(x, 0, puncak, 0.035, 0.0, 0.13, (236, 188, 70), 8)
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

def payung_alun(kerajaan, tahap):
    """Tempayan air (Wanua), payung kebesaran (Kedatuan), lalu payung bersusun tiga."""
    m = Model()
    if tahap == 0:
        for x, y, r in ((0, 0, 0.13), (-0.2, 0.16, 0.09), (0.15, -0.2, 0.08)):
            m.bola(x, y, r * 0.85, r, r, r * 0.9, (158, 92, 62), 12, 8)
            m.kerucut(x, y, r * 1.6, r * 0.5, r * 0.62, r * 0.4, (140, 80, 54), 12)
            m.kerucut(x, y, r * 2.0, r * 0.5, r * 0.5, 0.004, (60, 90, 110), 12)
        return m
    kain, selempang = PAKAIAN[kerajaan][0], PAKAIAN[kerajaan][1]
    emas = (236, 188, 70)
    m.kerucut(0, 0, 0, 0.1, 0.08, 0.07, (150, 144, 134), 10)
    m.batang((0, 0, 0), (0, 0, 0.9 if tahap == 1 else 1.05), 0.018, emas)
    for z, r in (((0.72, 0.28),) if tahap == 1 else ((0.66, 0.29), (0.82, 0.21), (0.96, 0.13))):
        m.kerucut(0, 0, z, r, 0.03, 0.11, kain, 14)
        m.kerucut(0, 0, z - 0.035, r, r, 0.035, selempang, 14)
    m.bola(0, 0, 0.9 if tahap == 1 else 1.09, 0.035, 0.035, 0.045, emas, 8, 5)
    return m

def panji_alun(kerajaan, tahap):
    m = Model()
    kain, selempang = PAKAIAN[kerajaan][0], PAKAIAN[kerajaan][1]
    if tahap:
        m.kerucut(0, 0, 0, 0.08, 0.06, 0.07, (150, 144, 134), 8)
    panji(m, 0, 0, 0.95 + 0.08 * tahap, kain, (236, 188, 70))
    if tahap == 2:
        m.segitiga((0, 0, 0.55), (0, 0, 0.3), (0.2, -0.08, 0.46), selempang)
    return m

REBAH = 3   # bingkai jatuh sebelum terbaring

def jasad(kerajaan, rebah=1.0, prajurit=False):
    """Unit yang gugur: jatuh ke belakang (rebah 0..1) sampai terbaring telentang."""
    m = warga(0, kerajaan, prajurit=prajurit)
    c, s = math.cos(rebah * math.pi / 2), math.sin(rebah * math.pi / 2)
    m.tri = [(np.stack([p[:, 0] * c - p[:, 2] * s + 0.22 * rebah, p[:, 1],
                        p[:, 0] * s * 0.6 + p[:, 2] * c + 0.05 * rebah], 1), w) for p, w in m.tri]
    return m

# ---------- alam ----------
def warnai(w, f):
    return tuple(int(max(0, min(255, v * f))) for v in w)

def rimbun(m, acak, x, y, z, rx, rz, w, daun=150, besar=0.055):
    """Segumpal tajuk: inti gelap yang diselimuti banyak helai daun kecil."""
    m.bola(x, y, z, rx * 0.72, rx * 0.72, rz * 0.72, warnai(w, 0.72), 9, 6)
    pusat = np.array((x, y, z))
    for _ in range(daun):
        n = np.array([acak.gauss(0, 1) for _ in range(3)]); n /= np.linalg.norm(n)
        if n[2] < -0.45: n[2] = -n[2]
        titik = pusat + n * (rx, rx, rz) * acak.uniform(0.82, 1.08)
        miring = n + np.array([acak.uniform(-0.5, 0.5) for _ in range(3)])
        u = np.cross(miring, (0.3, 0.2, 1.0)); u /= np.linalg.norm(u)
        v = np.cross(miring, u); v /= np.linalg.norm(v)
        s = besar * acak.uniform(0.7, 1.3)
        warna = warnai(w, acak.uniform(0.82, 1.2) * (1 + 0.16 * n[2]))
        m.segiempat(titik + u * s, titik + v * s * 0.55, titik - u * s, titik - v * s * 0.55, warna)

def daun_palem(m, pucuk, arah, panjang, w):
    """Pelepah: tulang daun dengan anak daun menyirip di kedua sisi."""
    c, s = math.cos(arah), math.sin(arah)
    def tulang(t):
        r = panjang * t
        return np.array((pucuk[0] + c * r, pucuk[1] + s * r, pucuk[2] + 0.22 * math.sin(t * math.pi * 0.8) - 0.19 * t * t))
    for i in range(8):
        m.batang(tulang(i / 8), tulang((i + 1) / 8), 0.008, warnai(w, 1.15), 4)
    for i in range(1, 16):
        t = i / 16
        l = 0.15 * math.sin(math.pi * (0.12 + 0.82 * t))
        for sisi, terang in ((1, 1.05), (-1, 0.85)):
            ujung = tulang(min(1.0, t + 0.12)) + np.array((-s * l * sisi, c * l * sisi, -0.05))
            m.segitiga(tulang(t - 0.035), ujung, tulang(t + 0.035), warnai(w, terang))

def kelapa(acak):
    m = Model()
    miring = (acak.uniform(-0.26, 0.26), acak.uniform(-0.26, 0.26))
    t = acak.uniform(0.82, 1.22)
    for i in range(12):
        a, b = i / 12, (i + 1) / 12
        m.kerucut(miring[0] * a * a, miring[1] * a * a, t * a, 0.058 - 0.024 * a, 0.046 - 0.024 * a, t / 12,
                  (146, 114, 76) if i % 2 else (120, 90, 58), 8, (miring[0] * (b * b - a * a), miring[1] * (b * b - a * a)))
    pucuk = (miring[0], miring[1], t)
    hijau = acak.choice([(62, 142, 52), (84, 158, 54), (50, 124, 50)])
    banyak = acak.randint(8, 10)
    for k in range(banyak):
        daun_palem(m, pucuk, k * 2 * math.pi / banyak + acak.uniform(-0.25, 0.25), acak.uniform(0.44, 0.6),
                   warnai(hijau, acak.uniform(0.85, 1.15)))
    for dx, dy in ((0.05, 0.03), (-0.01, 0.06), (0.06, -0.03)):
        m.bola(pucuk[0] + dx, pucuk[1] + dy, t - 0.05, 0.04, 0.04, 0.045, (132, 132, 48), 8, 5)
    return m

def pohon(acak, jenis):
    """Empat jenis pohon tropis: rimba bulat, peneduh lebar, meranti tinggi, dan pisang."""
    m = Model()
    kayu = (104, 74, 46)
    if jenis == 'pisang':
        for x, y, t in ((0, 0, 0.42), (-0.17, 0.12, 0.3), (0.15, 0.13, 0.22)):
            m.kerucut(x, y, 0, 0.04, 0.028, t, (128, 140, 70), 8)
            for k in range(6):
                a = k * math.pi / 3 + acak.uniform(-0.3, 0.3)
                c, s = math.cos(a), math.sin(a)
                panjang, lebar = t * acak.uniform(0.7, 0.95), t * 0.2
                hijau = acak.choice([(92, 160, 52), (112, 176, 58), (74, 140, 48)])
                lalu = None
                for i in range(7):
                    u = i / 6
                    r, z = panjang * u, t + 0.24 * math.sin(u * math.pi * 0.72) - 0.12 * u * u
                    l = lebar * math.sin(math.pi * (0.08 + 0.9 * u))
                    kini = ((x + c * r - s * l, y + s * r + c * l, z - 0.02), (x + c * r, y + s * r, z),
                            (x + c * r + s * l, y + s * r - c * l, z - 0.02))
                    if lalu:
                        m.segiempat(lalu[0], lalu[1], kini[1], kini[0], hijau)
                        m.segiempat(lalu[1], lalu[2], kini[2], kini[1], warnai(hijau, 0.82))
                    lalu = kini
        return m
    hijau = acak.choice([(52, 120, 46), (70, 134, 42), (38, 104, 54), (88, 136, 40)])
    if jenis == 'rimba':
        t = acak.uniform(0.34, 0.46)
        m.kerucut(0, 0, 0, 0.1, 0.05, t + 0.15, kayu, 9)
        for _ in range(7):
            a, r = acak.uniform(0, 6.3), acak.uniform(0.05, 0.22)
            rimbun(m, acak, r * math.cos(a), r * math.sin(a), t + acak.uniform(0.12, 0.4), 0.17, 0.14, hijau)
        rimbun(m, acak, 0, 0, t + 0.45, 0.18, 0.15, hijau)
    elif jenis == 'peneduh':
        t = acak.uniform(0.3, 0.38)
        m.kerucut(0, 0, 0, 0.12, 0.07, t, kayu, 9)
        for k in range(5):
            a = k * 1.256 + acak.uniform(-0.3, 0.3)
            ujung = (0.3 * math.cos(a), 0.3 * math.sin(a), t + acak.uniform(0.18, 0.28))
            m.batang((0, 0, t - 0.03), ujung, 0.028, kayu)
            rimbun(m, acak, *ujung, 0.2, 0.11, hijau, 130)
        rimbun(m, acak, 0, 0, t + 0.36, 0.24, 0.13, hijau, 170)
    else:
        t = acak.uniform(0.7, 0.85)
        m.kerucut(0, 0, 0, 0.075, 0.035, t + 0.1, (150, 126, 98), 9)
        for z, r in ((t - 0.06, 0.17), (t + 0.12, 0.2), (t + 0.3, 0.13)):
            rimbun(m, acak, acak.uniform(-0.07, 0.07), acak.uniform(-0.07, 0.07), z, r, r * 0.8, hijau, 140, 0.048)
    return m

def batu_acak(m, acak, x, y, z, rx, ry, rz, w, n=8, k=5, kasar=0.28):
    """Batu bersudut: bola bersisi sedikit yang tiap titiknya digeser."""
    cincin = []
    for j in range(k):
        b = -0.35 * math.pi + 0.85 * math.pi * j / k
        baris = []
        for i in range(n):
            a = 2 * math.pi * (i + 0.5 * (j % 2)) / n
            f = acak.uniform(1 - kasar, 1 + kasar)
            baris.append((x + rx * f * math.cos(a) * math.cos(b), y + ry * f * math.sin(a) * math.cos(b),
                          max(0, z + rz * f * math.sin(b))))
        cincin.append(baris)
    puncak = (x + acak.uniform(-0.2, 0.2) * rx, y + acak.uniform(-0.2, 0.2) * ry, z + rz)
    for i in range(n):
        h = (i + 1) % n
        for j in range(k - 1):
            a, b, c, d = cincin[j][i], cincin[j][h], cincin[j + 1][h], cincin[j + 1][i]
            m.segitiga(a, b, d, warnai(w, acak.uniform(0.9, 1.08)))
            m.segitiga(b, c, d, warnai(w, acak.uniform(0.9, 1.08)))
        m.segitiga(cincin[-1][i], cincin[-1][h], puncak, warnai(w, acak.uniform(0.96, 1.12)))

def gunung(acak, emas=False):
    m = Model()
    n = 17
    profil = ((0.76, 0.0), (0.64, 0.13), (0.51, 0.29), (0.4, 0.45), (0.29, 0.62), (0.2, 0.8), (0.11, 0.97))
    cx, cy = acak.uniform(-0.08, 0.08), acak.uniform(-0.08, 0.08)
    cincin = []
    for k, (r, z) in enumerate(profil):
        cincin.append([(cx * z + (r * acak.uniform(0.82, 1.18)) * math.cos(2 * math.pi * (i + 0.5 * (k % 2)) / n),
                        cy * z + (r * acak.uniform(0.82, 1.18)) * math.sin(2 * math.pi * (i + 0.5 * (k % 2)) / n),
                        max(0, z + acak.uniform(-0.055, 0.055) * (k > 0))) for i in range(n)])
    warna = [(84, 112, 58), (98, 108, 66), (112, 100, 78), (124, 110, 90), (138, 125, 106), (156, 144, 126)]
    for k in range(len(profil) - 1):
        for i in range(n):
            j = (i + 1) % n
            a, b, c, d = cincin[k][i], cincin[k][j], cincin[k + 1][j], cincin[k + 1][i]
            m.segitiga(a, b, d, warnai(warna[k], acak.uniform(0.88, 1.1)))
            m.segitiga(b, c, d, warnai(warna[k], acak.uniform(0.88, 1.1)))
    puncak = (cx + acak.uniform(-0.05, 0.05), cy + acak.uniform(-0.05, 0.05), acak.uniform(1.08, 1.3))
    for i in range(n):
        m.segitiga(cincin[-1][i], cincin[-1][(i + 1) % n], puncak, warnai((176, 164, 146), acak.uniform(0.9, 1.1)))
    jari = lambda z: float(np.interp(z, [p[1] for p in profil], [p[0] for p in profil]))
    # batu lepas di kaki dan lereng, lalu semak yang tumbuh di bagian bawah
    for _ in range(11):
        a, z = acak.uniform(-1.2, 2.8), acak.uniform(0, 0.4)
        r, u = jari(z) * 0.98, acak.uniform(0.04, 0.085)
        batu_acak(m, acak, r * math.cos(a), r * math.sin(a), z + u * 0.3, u, u, u * 0.8, (130, 120, 104), 6, 3)
    for _ in range(16):
        a, z = acak.uniform(-1.4, 3.0), acak.uniform(0, 0.36)
        r, u = jari(z), acak.uniform(0.045, 0.085)
        rimbun(m, acak, r * math.cos(a), r * math.sin(a), z + u * 0.5, u, u * 0.8, (58, 112, 46), 45, 0.028)
    if emas:
        # urat emas di lereng yang menghadap kamera (+x, +y)
        for _ in range(16):
            a, z = acak.uniform(-0.5, 2.1), acak.uniform(0.1, 0.66)
            for i in range(acak.randint(3, 5)):
                r = jari(z) * 1.03
                u = acak.uniform(0.022, 0.038)
                batu_acak(m, acak, r * math.cos(a), r * math.sin(a), z, u, u, u, (255, 204, 44), 5, 3)
                a, z = a + acak.uniform(-0.07, 0.07), z + acak.uniform(0.02, 0.06)
    return m.skala(2.1, 2.3)

# ---------- endapan sumber daya ----------
def semak(acak, buah=True):
    """Semak buah berbuah merah; tanpa buah = baru saja dipetik."""
    m = Model()
    hijau = acak.choice([(54, 120, 48), (68, 132, 44), (44, 108, 52)])
    gumpal = [(x + acak.uniform(-0.04, 0.04), y + acak.uniform(-0.04, 0.04), r * acak.uniform(0.85, 1.12))
              for x, y, r in ((0, 0, 0.24), (-0.2, 0.08, 0.17), (0.18, -0.1, 0.18), (0.06, 0.2, 0.16), (-0.08, -0.18, 0.15))]
    for x, y, r in gumpal:
        rimbun(m, acak, x, y, r * 0.75, r, r * 0.85, hijau, int(r * 420), 0.04)
    for _ in range(34 if buah else 0):
        x, y, r = acak.choice(gumpal)
        a, b = acak.uniform(-0.8, 2.4), acak.uniform(0.1, 1.2)
        m.bola(x + r * 1.08 * math.cos(a) * math.cos(b), y + r * 1.08 * math.sin(a) * math.cos(b),
               r * 0.75 + r * 0.92 * math.sin(b), 0.028, 0.028, 0.028, (212, 44, 50), 6, 4)
    return m

def tunas():
    """Tunggul pohon dengan tunas muda."""
    m = Model()
    m.batang((-0.12, -0.06, 0), (-0.12, -0.06, 0.16), 0.09, (112, 78, 46))
    m.kerucut(-0.12, -0.06, 0.16, 0.09, 0.07, 0.012, (196, 160, 104), 9)
    m.batang((0.12, 0.08, 0), (0.12, 0.08, 0.3), 0.018, (104, 120, 56))
    for dx, dy, z in ((0, 0, 0.36), (-0.08, 0.04, 0.25), (0.08, -0.04, 0.27)):
        m.bola(0.12 + dx, 0.08 + dy, z, 0.085, 0.085, 0.065, (108, 168, 62), 8, 5)
    return m

BAMBU, BAMBU_TUA = (186, 160, 92), (138, 112, 62)
TEPI_PAGAR = 1.45

def ruas_pagar(m, a, b, z=0.3):
    """Satu ruas pagar bambu dari a ke b (titik tanah)."""
    a, b = np.array((*a, 0.0)), np.array((*b, 0.0))
    for k in range(5):
        p = a + (b - a) * k / 4
        tinggi = z * (1.1 if k in (0, 4) else 0.95)
        m.batang(p, p + (0, 0, tinggi), 0.022, BAMBU_TUA if k in (0, 4) else BAMBU)
        m.kerucut(p[0], p[1], tinggi, 0.026, 0, 0.045, BAMBU, 6)
    for f in (0.4, 0.78):
        m.batang(a + (0, 0, z * f), b + (0, 0, z * f), 0.016, BAMBU_TUA)

def pagar_belakang(m):
    r = TEPI_PAGAR
    for i in range(3):
        a, b = -r + i * 2 * r / 3, -r + (i + 1) * 2 * r / 3
        ruas_pagar(m, (-r, a), (-r, b))
        ruas_pagar(m, (a, -r), (b, -r))

def potongan_pagar(arah):
    m = Model()
    if arah == 'x':      # sisi +x, memanjang menurut y
        ruas_pagar(m, (0, -0.483), (0, 0.483))
    elif arah == 'y':    # sisi +y, memanjang menurut x
        ruas_pagar(m, (-0.483, 0), (0.483, 0))
    elif arah == 'tutup':  # pintu tertutup di sisi +x
        for s in (-1, 1):
            m.batang((0, s * 0.45, 0), (0, s * 0.45, 0.5), 0.036, BAMBU_TUA)
            m.bola(0, s * 0.45, 0.52, 0.045, 0.045, 0.045, (206, 180, 110), 8, 5)
        for z in (0.1, 0.22, 0.33):
            m.batang((0, -0.45, z), (0, 0.45, z), 0.016, BAMBU)
        for k in range(1, 6):
            y = -0.45 + k * 0.15
            m.batang((0, y, 0.03), (0, y, 0.36), 0.018, BAMBU)
        m.batang((0.02, -0.42, 0.06), (0.02, 0.42, 0.34), 0.015, BAMBU_TUA)
    else:                # pintu terbuka di sisi +x
        for s in (-1, 1):
            m.batang((0, s * 0.45, 0), (0, s * 0.45, 0.5), 0.036, BAMBU_TUA)
            m.bola(0, s * 0.45, 0.52, 0.045, 0.045, 0.045, (206, 180, 110), 8, 5)
            ujung = (0.34, s * 0.66)
            for z in (0.1, 0.22, 0.33):
                m.batang((0, s * 0.45, z), (*ujung, z), 0.016, BAMBU)
            for f in (0.35, 0.68, 1.0):
                x, y = ujung[0] * f, s * (0.45 + 0.21 * f)
                m.batang((x, y, 0.03), (x, y, 0.36), 0.018, BAMBU)
    return m

def tanah(m, acak, w, jari=1.45, butir=260):
    m.kotak(-jari, -jari, 0, jari, jari, 0.02, w)
    for _ in range(butir):
        x, y = acak.uniform(-jari, jari - 0.06), acak.uniform(-jari, jari - 0.06)
        u = acak.uniform(0.015, 0.045)
        m.kotak(x, y, 0.02, x + u, y + u, 0.022 + u * 0.2, warnai(w, acak.uniform(0.78, 1.22)))

def helai(m, x, y, z, dx, dy, tinggi, lebar, w):
    """Sehelai daun tipis yang melengkung."""
    s = np.array((-dy, dx, 0.0))
    s = s / (np.linalg.norm(s) or 1) * lebar
    a = np.array((x, y, z))
    b = a + (dx * 0.4, dy * 0.4, tinggi * 0.75)
    c = a + (dx, dy, tinggi)
    m.segiempat(a - s, a + s, b + s * 0.8, b - s * 0.8, w)
    m.segitiga(b - s * 0.8, b + s * 0.8, c, warnai(w, 1.15))

def rumpun_padi(m, acak, x, y, umur):
    """umur 0 = bibit, 1 = hijau lebat, 2 = menguning berbulir, 3 = tunggul jerami."""
    if umur == 3:
        for _ in range(5):
            m.batang((x + acak.uniform(-0.03, 0.03), y + acak.uniform(-0.03, 0.03), 0.03),
                     (x + acak.uniform(-0.05, 0.05), y + acak.uniform(-0.05, 0.05), acak.uniform(0.07, 0.11)),
                     0.008, (190, 166, 100), 4)
        return
    w = ((126, 186, 62), (76, 148, 46), (206, 176, 66))[umur]
    for _ in range((5, 10, 9)[umur]):
        a, r = acak.uniform(0, 6.3), acak.uniform(0.02, 0.075 if umur else 0.04)
        tinggi = (0.1, 0.22, 0.21)[umur] * acak.uniform(0.75, 1.2)
        helai(m, x, y, 0.035, r * math.cos(a), r * math.sin(a), tinggi, 0.009, warnai(w, acak.uniform(0.82, 1.18)))
    if umur == 2:       # malai merunduk
        for _ in range(5):
            a, r = acak.uniform(0, 6.3), acak.uniform(0.04, 0.085)
            px, py = x + r * math.cos(a), y + r * math.sin(a)
            m.batang((px, py, 0.22), (px + 0.03 * math.cos(a), py + 0.03 * math.sin(a), 0.17), 0.012, (232, 198, 84), 4)

def pematang(m, acak, a, b):
    """Tanggul tanah berkelok dengan rumput liar di atasnya."""
    n = max(2, int(math.dist(a, b) / 0.22))
    titik = [(a[0] + (b[0] - a[0]) * i / n + (acak.uniform(-0.035, 0.035) if 0 < i < n else 0),
              a[1] + (b[1] - a[1]) * i / n + (acak.uniform(-0.035, 0.035) if 0 < i < n else 0), 0.035) for i in range(n + 1)]
    for p, q in zip(titik, titik[1:]):
        m.batang(p, q, 0.052 * acak.uniform(0.85, 1.15), (138, 108, 72), 8)
        m.bola(q[0], q[1], q[2], 0.055, 0.055, 0.05, (132, 104, 68), 8, 5)
        for _ in range(4):
            x, y = p[0] + (q[0] - p[0]) * acak.random(), p[1] + (q[1] - p[1]) * acak.random()
            helai(m, x, y, 0.075, acak.uniform(-0.04, 0.04), acak.uniform(-0.04, 0.04), acak.uniform(0.04, 0.09), 0.01,
                  acak.choice([(96, 146, 52), (122, 166, 60), (78, 124, 44)]))

def sawah(isi=True):
    """Petak padi berlumpur tak seragam dengan pematang (3 x 3 petak); isi=False: sudah dituai."""
    acak = random.Random(61)
    m = Model()
    m.kotak(-1.4, -1.4, 0, 1.4, 1.4, 0.025, (110, 92, 66))
    # (x0, y0, x1, y1, umur)
    petak_ = ((-1.33, -1.33, -0.12, 0.2, 2), (-0.12, -1.33, 1.33, -0.42, 1), (-0.12, -0.42, 1.33, 0.2, 0),
              (-1.33, 0.2, 0.38, 1.33, 1), (0.38, 0.2, 1.33, 1.33, 0))
    for x0, y0, x1, y1, umur in petak_:
        air = (112, 122, 104) if isi else (128, 108, 78)
        m.segiempat((x0, y0, 0.03), (x1, y0, 0.03), (x1, y1, 0.03), (x0, y1, 0.03), air)
        for _ in range(int((x1 - x0) * (y1 - y0) * 16)):     # pantulan langit dan gumpal lumpur
            x, y = acak.uniform(x0 + 0.06, x1 - 0.22), acak.uniform(y0 + 0.06, y1 - 0.08)
            if isi and acak.random() < 0.65:
                m.kotak(x, y, 0.03, x + acak.uniform(0.08, 0.18), y + 0.014, 0.032, (162, 190, 188))
            else:
                m.bola(x, y, 0.03, 0.04, 0.035, 0.012, (116, 94, 64), 6, 3)
        jarak = 0.155 if umur else 0.17
        nx, ny = int((x1 - x0 - 0.16) / jarak) + 1, int((y1 - y0 - 0.16) / jarak) + 1
        for i in range(nx):
            for k in range(ny):
                x = x0 + 0.08 + i * (x1 - x0 - 0.16) / max(1, nx - 1) + acak.uniform(-0.02, 0.02)
                y = y0 + 0.08 + k * (y1 - y0 - 0.16) / max(1, ny - 1) + acak.uniform(-0.02, 0.02)
                rumpun_padi(m, acak, x, y, umur if isi else 3)
    for a, b in (((-1.38, -1.38), (1.38, -1.38)), ((-1.38, -1.38), (-1.38, 1.38)), ((1.38, -1.38), (1.38, 1.38)),
                 ((-1.38, 1.38), (1.38, 1.38)), ((-0.12, -1.38), (-0.12, 0.2)), ((-1.38, 0.2), (1.38, 0.2)),
                 ((-0.12, -0.42), (1.38, -0.42)), ((0.38, 0.2), (0.38, 1.38))):
        pematang(m, acak, a, b)
    if isi:             # orang-orangan sawah
        x, y = -0.75, -0.6
        m.batang((x, y, 0), (x, y, 0.55), 0.018, BAMBU_TUA)
        m.batang((x + 0.16, y - 0.16, 0.38), (x - 0.16, y + 0.16, 0.38), 0.014, BAMBU_TUA)
        m.kerucut(x, y, 0.22, 0.11, 0.05, 0.2, (168, 96, 62), 8)
        m.bola(x, y, 0.55, 0.055, 0.055, 0.055, (214, 188, 120), 8, 5)
        m.kerucut(x, y, 0.57, 0.13, 0.0, 0.09, (196, 158, 90), 10)
    return m

def daun_lebar(m, x, y, z, arah, panjang, lebar, angkat, w):
    """Selembar daun berbentuk hati pada tangkai (talas, labu)."""
    c, s = math.cos(arah), math.sin(arah)
    tx, ty, tz = x + c * panjang * 0.4, y + s * panjang * 0.4, z + angkat
    m.batang((x, y, z), (tx, ty, tz), 0.008, warnai(w, 0.8), 4)
    ujung = (tx + c * panjang * 0.6, ty + s * panjang * 0.6, tz - angkat * 0.35)
    kiri = (tx + c * panjang * 0.2 - s * lebar, ty + s * panjang * 0.2 + c * lebar, tz)
    kanan = (tx + c * panjang * 0.2 + s * lebar, ty + s * panjang * 0.2 - c * lebar, tz)
    m.segitiga((tx, ty, tz), kiri, ujung, w)
    m.segitiga((tx, ty, tz), ujung, kanan, warnai(w, 0.84))

def tanaman(m, acak, x, y, jenis):
    """Sayur yang sudah dikenal di Nusantara lama: talas, terung, sayur daun, labu."""
    if jenis == 'talas':
        for i in range(5):
            daun_lebar(m, x, y, 0.1, i * 1.26 + acak.uniform(-0.3, 0.3), 0.2, 0.075, acak.uniform(0.1, 0.2),
                       warnai((58, 132, 62), acak.uniform(0.88, 1.2)))
    elif jenis == 'terung':
        m.batang((x, y, 0.1), (x, y, 0.27), 0.012, (92, 104, 52))
        rimbun(m, acak, x, y, 0.25, 0.11, 0.09, (60, 124, 52), 46, 0.036)
        for _ in range(3):
            a = acak.uniform(-0.6, 2.2)
            px, py = x + 0.1 * math.cos(a), y + 0.1 * math.sin(a)
            m.bola(px, py, 0.19, 0.03, 0.03, 0.055, (112, 52, 132), 8, 5)
    elif jenis == 'sayur':
        for i in range(8):
            a = i * 0.79 + acak.uniform(-0.2, 0.2)
            helai(m, x, y, 0.1, 0.1 * math.cos(a), 0.1 * math.sin(a), acak.uniform(0.07, 0.12), 0.035,
                  warnai((118, 184, 66), acak.uniform(0.86, 1.18)))
        m.bola(x, y, 0.14, 0.045, 0.045, 0.04, (168, 212, 98), 8, 5)
    else:
        for i in range(6):
            a = i * 1.05 + acak.uniform(-0.3, 0.3)
            daun_lebar(m, x + acak.uniform(-0.05, 0.05), y, 0.1, a, 0.16, 0.07, 0.05, warnai((72, 142, 50), acak.uniform(0.88, 1.15)))
        m.bola(x + 0.08, y + 0.05, 0.15, 0.085, 0.085, 0.062, (214, 142, 48), 12, 7)
        m.batang((x + 0.08, y + 0.05, 0.2), (x + 0.09, y + 0.05, 0.25), 0.012, (92, 104, 52), 4)

def kebun(isi=True):
    """Bedengan sayur berpagar bambu (3 x 3 petak), jalan setapak dari pintu; isi=False: habis dipanen."""
    acak = random.Random(60)
    m = Model()
    tanah(m, acak, (156, 122, 82))
    for i in range(9):   # batu pijakan di jalan setapak
        m.kerucut(-1.1 + i * 0.3 + acak.uniform(-0.04, 0.04), acak.uniform(-0.04, 0.04), 0.015, 0.085, 0.075, 0.02,
                  (150, 142, 126), 9)
    pagar_belakang(m)
    for y, jenis in ((-0.98, 'talas'), (-0.45, 'sayur'), (0.45, 'terung'), (0.98, 'labu')):
        m.kotak(-1.15, y - 0.17, 0.02, 1.05, y + 0.17, 0.09, (104, 72, 46))
        for _ in range(90):
            x = acak.uniform(-1.15, 1.0)
            v = acak.uniform(y - 0.17, y + 0.13)
            m.kotak(x, v, 0.09, x + 0.04, v + 0.035, 0.105, warnai((104, 72, 46), acak.uniform(0.8, 1.35)))
        for k in range(7 if jenis != 'labu' else 5):
            x = -0.98 + k * (0.31 if jenis != 'labu' else 0.45) + acak.uniform(-0.03, 0.03)
            if isi:
                tanaman(m, acak, x, y, jenis)
            else:
                m.batang((x, y, 0.09), (x + 0.04, y + 0.02, 0.14), 0.01, (140, 128, 70), 4)
    # keranjang panen dan kendi air di dekat pintu
    for x, y, w in ((1.2, -0.45, (164, 124, 72)), (1.22, 0.45, (168, 96, 66))):
        m.kerucut(x, y, 0.02, 0.07, 0.1, 0.13, w, 12)
        m.kerucut(x, y, 0.15, 0.1, 0.06, 0.03, warnai(w, 0.75), 12)
    return m

def teduhan():
    """Atap peternakan, terpisah agar warga di kandang tergambar dengan urutan yang benar."""
    m = Model()
    for x in (-1.15, -0.25):
        for y in (-1.15, -0.45):
            m.batang((x, y, 0), (x, y, 0.75), 0.05, (112, 78, 46))
    atap_pelana(m, -1.18, -1.18, -0.22, -0.42, 0.75, 0.35, (176, 142, 72))
    return m

def peternakan(isi=True):
    """Kandang kerbau berpagar bambu dengan kubangan, palungan, dan jerami; kerbaunya sprite terpisah."""
    acak = random.Random(62)
    m = Model()
    tanah(m, acak, (166, 134, 90), butir=340)
    for jari, w, z in ((0.5, (128, 100, 68), 0.024), (0.4, (104, 84, 62), 0.028), (0.27, (112, 116, 104), 0.032)):
        m.kerucut(0.45, 0.4, 0.015, jari, jari, z - 0.015, w, 18)      # kubangan
    for i in range(5):
        m.kotak(0.3 + i * 0.05, 0.3 + i * 0.05, 0.032, 0.46 + i * 0.05, 0.315 + i * 0.05, 0.034, (168, 190, 186))
    for _ in range(150):                                                # jerami berserak
        x, y, a = acak.uniform(-1.3, 1.25), acak.uniform(-1.3, 1.25), acak.uniform(0, 3.2)
        m.batang((x, y, 0.028), (x + 0.11 * math.cos(a), y + 0.11 * math.sin(a), 0.03), 0.006,
                 warnai((208, 178, 90), acak.uniform(0.85, 1.15)), 4)
    pagar_belakang(m)
    # palungan berisi air di sisi belakang
    m.kotak(0.2, -1.32, 0.02, 1.05, -1.05, 0.17, (112, 78, 46))
    m.kotak(0.24, -1.28, 0.17, 1.01, -1.09, 0.175, (108, 142, 150) if isi else (84, 60, 38))
    if isi:                                                             # tumpukan jerami
        m.bola(-1.0, 0.95, 0.12, 0.28, 0.28, 0.2, (206, 174, 82), 12, 7)
        for _ in range(130):
            a, b_ = acak.uniform(0, 6.3), acak.uniform(0, 1.35)
            q = (-1.0 + 0.28 * math.cos(a) * math.cos(b_), 0.95 + 0.28 * math.sin(a) * math.cos(b_), 0.12 + 0.2 * math.sin(b_))
            m.batang(q, (q[0] + 0.07 * math.cos(a), q[1] + 0.07 * math.sin(a), q[2] + acak.uniform(-0.02, 0.05)), 0.006,
                     warnai((226, 196, 100), acak.uniform(0.85, 1.12)), 4)
    return m

def kerbau(jalan=None, makan=None):
    """Kerbau menghadap +x. jalan/makan = saat (0..1) dalam satu putaran gerak."""
    m = Model()
    kulit, gelap, moncong, tanduk = (104, 96, 100), (62, 56, 60), (150, 128, 126), (222, 210, 180)
    ayun = 0 if jalan is None else jalan * math.tau
    naik = 0 if jalan is None else 0.012 * abs(math.sin(ayun))
    kunyah = 0 if makan is None else math.sin(makan * math.tau)
    for x, y, fase in ((0.2, 0.11, 0), (0.2, -0.11, math.pi), (-0.21, 0.11, math.pi * 1.5), (-0.21, -0.11, math.pi * 0.5)):
        maju = 0 if jalan is None else 0.085 * math.sin(ayun + fase)
        angkat = 0 if jalan is None else 0.055 * max(0, math.cos(ayun + fase))
        lutut = (x + maju * 0.4, y, 0.15 + naik + angkat * 0.5)
        kaki = (x + maju, y, 0.035 + angkat)
        m.batang((x, y, 0.3 + naik), lutut, 0.055, kulit, 8)
        m.batang(lutut, kaki, 0.036, gelap, 8)
        m.kerucut(kaki[0], y, kaki[2] - 0.035, 0.046, 0.038, 0.045, (40, 34, 34), 8)
    m.bola(0, 0, 0.36 + naik, 0.34, 0.19, 0.18, kulit, 16, 10)          # badan
    m.bola(0.17, 0, 0.42 + naik, 0.19, 0.17, 0.17, kulit, 14, 8)        # punuk
    m.bola(-0.2, 0, 0.37 + naik, 0.18, 0.18, 0.165, kulit, 14, 8)
    # kepala: tegak saat berjalan, menunduk saat merumput
    kepala = (0.5, 0.0, 0.43 + naik * 1.5) if makan is None else (0.52, 0.02 * kunyah, 0.17 + 0.012 * kunyah)
    hx, hy, hz = kepala
    m.batang((0.26, 0, 0.42 + naik), (hx - 0.03, hy, hz + 0.02), 0.095, kulit, 10)
    m.bola(hx + 0.02, hy, hz, 0.105, 0.095, 0.095, kulit, 12, 8)
    miring = 0.02 if makan is None else -0.05
    m.bola(hx + 0.11, hy, hz - 0.03 + miring * 0.3, 0.07, 0.07, 0.058, moncong, 10, 7)
    for s in (-1, 1):
        m.bola(hx + 0.17, hy + s * 0.032, hz - 0.02, 0.012, 0.014, 0.012, (40, 30, 30), 6, 4)
        m.bola(hx + 0.085, hy + s * 0.072, hz + 0.04, 0.016, 0.016, 0.016, (18, 12, 10), 6, 4)
        m.bola(hx - 0.02, hy + s * 0.13, hz + 0.035, 0.03, 0.065, 0.03, gelap, 8, 5)    # telinga
        # tanduk panjang melengkung ke belakang
        titik = [(hx + 0.01, hy + s * 0.07, hz + 0.07), (hx - 0.01, hy + s * 0.19, hz + 0.11),
                 (hx - 0.07, hy + s * 0.27, hz + 0.14), (hx - 0.15, hy + s * 0.27, hz + 0.17)]
        for i, r in enumerate((0.03, 0.022, 0.012)):
            m.batang(titik[i], titik[i + 1], r, tanduk, 8)
    kibas = 0.06 * math.sin(ayun if jalan is not None else (makan or 0) * math.tau)
    m.batang((-0.36, 0, 0.42 + naik), (-0.43, kibas, 0.24), 0.018, gelap)
    m.bola(-0.44, kibas * 1.2, 0.2, 0.028, 0.028, 0.05, (30, 26, 28), 8, 5)
    return m.skala(0.92, 0.92)

def palungan(m, x0, y0, x1, y1, isi):
    m.kotak(x0, y0, 0.02, x1, y1, 0.13, (112, 78, 46))
    m.kotak(x0 + 0.04, y0 + 0.04, 0.13, x1 - 0.04, y1 - 0.04, 0.135, isi)

def kandang_ayam(isi=True):
    """Pekarangan ayam berpagar; rumah ayam dan ayamnya sprite terpisah."""
    acak = random.Random(63)
    m = Model()
    tanah(m, acak, (172, 140, 96), butir=420)
    for _ in range(90):
        x, y, a = acak.uniform(-1.3, 1.25), acak.uniform(-1.3, 1.25), acak.uniform(0, 3.2)
        m.batang((x, y, 0.028), (x + 0.09 * math.cos(a), y + 0.09 * math.sin(a), 0.03), 0.005,
                 warnai((208, 178, 90), acak.uniform(0.85, 1.15)), 4)
    pagar_belakang(m)
    palungan(m, 0.25, -1.3, 1.05, -1.08, (190, 150, 82) if isi else (84, 60, 38))
    # keranjang bertelur dari anyaman
    for x, y in ((-1.05, 0.95), (-0.75, 1.1)):
        m.kerucut(x, y, 0.02, 0.1, 0.14, 0.09, (170, 128, 70), 12)
        m.kerucut(x, y, 0.11, 0.11, 0.11, 0.006, (206, 174, 92), 12)
        if isi:
            for dx, dy in ((-0.035, 0.0), (0.035, -0.02), (0.0, 0.04)):
                m.bola(x + dx, y + dy, 0.135, 0.028, 0.028, 0.035, (240, 232, 214), 8, 5)
    if isi:                                                            # butir pakan
        for _ in range(160):
            x, y = acak.gauss(0.35, 0.25), acak.gauss(0.15, 0.25)
            m.kotak(x, y, 0.022, x + 0.018, y + 0.018, 0.035, (228, 196, 94))
    return m

def kandang_domba(isi=True):
    """Padang kecil berpagar untuk domba; teduhan dan dombanya sprite terpisah."""
    acak = random.Random(64)
    m = Model()
    tanah(m, acak, (146, 134, 84), butir=300)
    for _ in range(230 if isi else 60):                                # rumput
        x, y = acak.uniform(-1.3, 1.28), acak.uniform(-1.3, 1.28)
        for _ in range(3):
            helai(m, x, y, 0.02, acak.uniform(-0.04, 0.04), acak.uniform(-0.04, 0.04), acak.uniform(0.04, 0.09), 0.011,
                  warnai((104, 150, 56), acak.uniform(0.8, 1.2)))
    pagar_belakang(m)
    palungan(m, 0.25, -1.3, 1.05, -1.08, (108, 142, 150) if isi else (84, 60, 38))
    if isi:                                                            # ikatan daun pakan
        for x, y in ((-1.05, 0.9), (-0.82, 1.08)):
            rimbun(m, acak, x, y, 0.1, 0.17, 0.1, (94, 138, 52), 70, 0.04)
    return m

def rumah_unggas():
    """Kandang ayam panggung beratap ijuk di sudut belakang."""
    acak = random.Random(65)
    m = Model()
    x0, y0, x1, y1 = -1.18, -1.15, -0.32, -0.45
    for x in (x0 + 0.04, x1 - 0.04):
        for y in (y0 + 0.04, y1 - 0.04):
            m.batang((x, y, 0), (x, y, 0.3), 0.035, BAMBU_TUA)
    m.kotak(x0, y0, 0.26, x1, y1, 0.32, (132, 92, 56))
    x = x0
    while x < x1 - 0.03:                                               # dinding bilah bambu
        m.kotak(x, y1 - 0.025, 0.32, x + 0.05, y1, 0.66, warnai(BAMBU, acak.uniform(0.85, 1.12)))
        m.kotak(x, y0, 0.32, x + 0.05, y0 + 0.025, 0.66, warnai(BAMBU, acak.uniform(0.85, 1.12)))
        x += 0.062
    y = y0
    while y < y1 - 0.03:
        m.kotak(x1 - 0.025, y, 0.32, x1, y + 0.05, 0.66, warnai(BAMBU, acak.uniform(0.8, 1.02)))
        m.kotak(x0, y, 0.32, x0 + 0.025, y + 0.05, 0.66, warnai(BAMBU, acak.uniform(0.8, 1.02)))
        y += 0.062
    m.kotak(x1 - 0.005, -0.9, 0.33, x1 + 0.006, -0.7, 0.54, (50, 34, 22))        # lubang masuk
    for s in (-0.07, 0.07):                                            # titian
        m.batang((x1, -0.8 + s, 0.32), (x1 + 0.34, -0.8 + s, 0.02), 0.018, BAMBU_TUA)
    for i in range(1, 5):
        f = i / 5
        m.batang((x1 + 0.34 * f, -0.87, 0.32 - 0.3 * f), (x1 + 0.34 * f, -0.73, 0.32 - 0.3 * f), 0.012, BAMBU)
    ym = (y0 + y1) / 2
    for i in range(5):                                                 # atap ijuk berlapis
        f0, f1 = i / 5, (i + 1) / 5
        for s, tepi in ((-1, y0 - 0.14), (1, y1 + 0.14)):
            a, b_ = tepi + (ym - tepi) * f0, tepi + (ym - tepi) * f1
            m.segiempat((x0 - 0.1, a, 0.6 + 0.42 * f0), (x1 + 0.1, a, 0.6 + 0.42 * f0),
                        (x1 + 0.1, b_, 0.63 + 0.42 * f1), (x0 - 0.1, b_, 0.63 + 0.42 * f1),
                        warnai((104, 84, 56), 0.9 + 0.07 * i))
    for x in (x0, x1):
        m.segitiga((x, y0, 0.66), (x, y1, 0.66), (x, ym, 1.0), (150, 116, 70))
    m.batang((x0 - 0.12, ym, 1.05), (x1 + 0.12, ym, 1.05), 0.03, (80, 62, 40))
    return m

def teduh_domba():
    """Teduhan rendah beratap daun untuk domba."""
    acak = random.Random(66)
    m = Model()
    x0, y0, x1, y1 = -1.2, -1.18, -0.25, -0.3
    for x in (x0, x1):
        for y, z in ((y0, 0.72), (y1, 0.5)):
            m.batang((x, y, 0), (x, y, z), 0.04, BAMBU_TUA)
    for i in range(9):
        a, b_ = i / 9, (i + 1) / 9
        for k in range(8):
            u, v = x0 - 0.12 + (x1 - x0 + 0.24) * k / 8, x0 - 0.12 + (x1 - x0 + 0.24) * (k + 1) / 8
            ya, yb = y0 - 0.1 + (y1 - y0 + 0.22) * a, y0 - 0.1 + (y1 - y0 + 0.22) * b_
            za, zb = 0.8 - 0.32 * a, 0.8 - 0.32 * b_
            m.segiempat((u, ya, za + 0.03), (v, ya, za + 0.03), (v, yb, zb), (u, yb, zb),
                        warnai((160, 134, 82), acak.uniform(0.82, 1.15)))
    m.kotak(x0, y0, 0.02, x1, y0 + 0.04, 0.34, (138, 100, 62))
    m.kotak(x0, y0, 0.02, x0 + 0.04, y1, 0.3, (128, 92, 58))
    return m

def ayam(jalan=None, makan=None, warna=(150, 82, 44)):
    """Ayam menghadap +x; jalan/makan = saat (0..1) dalam satu putaran gerak."""
    m = Model()
    ayun = 0 if jalan is None else jalan * math.tau
    naik = 0 if jalan is None else 0.01 * abs(math.sin(ayun))
    patuk = 0 if makan is None else (1.0, 0.6, 0.0, 0.6)[int(makan * 4) % 4]
    kuning, ekor = (222, 168, 52), (38, 62, 54)
    for y, fase in ((0.038, 0), (-0.038, math.pi)):
        maju = 0 if jalan is None else 0.05 * math.sin(ayun + fase)
        angkat = 0 if jalan is None else 0.03 * max(0, math.cos(ayun + fase))
        m.batang((0, y, 0.1 + naik), (maju, y, 0.012 + angkat), 0.011, kuning, 6)
        m.batang((maju, y, 0.012 + angkat), (maju + 0.04, y, 0.01 + angkat), 0.009, kuning, 4)
    m.bola(0, 0, 0.145 + naik, 0.11, 0.075, 0.07, warna, 12, 8)
    for s in (-1, 1):
        m.bola(-0.015, s * 0.062, 0.155 + naik, 0.072, 0.025, 0.042, warnai(warna, 0.78), 8, 5)
    for i, (dz, dx) in enumerate(((0.15, 0.0), (0.12, 0.035), (0.08, 0.055))):
        m.batang((-0.08, 0, 0.16 + naik), (-0.14 - dx, (i - 1) * 0.02, 0.16 + naik + dz - patuk * 0.0), 0.018, ekor, 6)
    hx = 0.115 + 0.055 * patuk
    hz = 0.265 + naik - 0.2 * patuk
    m.batang((0.065, 0, 0.17 + naik), (hx, 0, hz), 0.033, warnai(warna, 1.22), 8)
    m.bola(hx + 0.008, 0, hz + 0.008, 0.038, 0.032, 0.034, warnai(warna, 1.25), 10, 6)
    m.batang((hx + 0.04, 0, hz + 0.004), (hx + 0.078, 0, hz - 0.012), 0.01, kuning, 6)
    for dx in (-0.012, 0.012):
        m.bola(hx + dx, 0, hz + 0.045, 0.014, 0.008, 0.018, (204, 40, 34), 6, 4)
    m.bola(hx + 0.035, 0, hz - 0.028, 0.008, 0.008, 0.016, (204, 40, 34), 6, 4)
    for s in (-1, 1):
        m.bola(hx + 0.03, s * 0.025, hz + 0.016, 0.007, 0.007, 0.007, (16, 10, 8), 6, 4)
    return m

def domba(jalan=None, makan=None):
    """Domba menghadap +x."""
    acak = random.Random(67)
    m = Model()
    bulu, muka, kaki_ = (226, 216, 194), (86, 70, 60), (70, 58, 50)
    ayun = 0 if jalan is None else jalan * math.tau
    naik = 0 if jalan is None else 0.01 * abs(math.sin(ayun))
    kunyah = 0 if makan is None else math.sin(makan * math.tau)
    for x, y, fase in ((0.12, 0.075, 0), (0.12, -0.075, math.pi), (-0.13, 0.075, math.pi * 1.5), (-0.13, -0.075, math.pi * 0.5)):
        maju = 0 if jalan is None else 0.06 * math.sin(ayun + fase)
        angkat = 0 if jalan is None else 0.04 * max(0, math.cos(ayun + fase))
        m.batang((x, y, 0.2 + naik), (x + maju, y, 0.025 + angkat), 0.026, kaki_, 8)
    m.bola(0, 0, 0.245 + naik, 0.2, 0.13, 0.12, bulu, 14, 9)
    for _ in range(34):                                                # gumpal wol
        a, b_ = acak.uniform(0, math.tau), acak.uniform(-0.5, 1.45)
        m.bola(0.18 * math.cos(a) * math.cos(b_), 0.115 * math.sin(a) * math.cos(b_), 0.245 + naik + 0.105 * math.sin(b_),
               0.052, 0.048, 0.045, warnai(bulu, acak.uniform(0.9, 1.08)), 8, 5)
    hx, hz = (0.27, 0.35 + naik) if makan is None else (0.3, 0.11 + 0.012 * kunyah)
    m.batang((0.14, 0, 0.27 + naik), (hx - 0.02, 0, hz), 0.055, bulu, 8)
    m.bola(hx + 0.015, 0, hz, 0.072, 0.056, 0.06, muka, 12, 8)
    m.bola(hx + 0.07, 0, hz - 0.018, 0.038, 0.036, 0.032, warnai(muka, 1.15), 8, 5)
    m.bola(hx - 0.005, 0, hz + 0.052, 0.045, 0.045, 0.03, bulu, 8, 5)
    for s in (-1, 1):
        m.bola(hx - 0.01, s * 0.075, hz + 0.012, 0.022, 0.042, 0.018, muka, 8, 5)
        m.bola(hx + 0.052, s * 0.043, hz + 0.018, 0.01, 0.01, 0.01, (14, 10, 8), 6, 4)
    m.bola(-0.21, 0, 0.26 + naik, 0.04, 0.038, 0.048, bulu, 8, 5)
    return m

def bongkah(acak, batu, kilau=None):
    """Tumpukan batu; kilau = warna butir bijih di atasnya."""
    m = Model()
    for x, y, r in ((0, 0, 0.24), (-0.22, 0.12, 0.16), (0.2, -0.14, 0.17), (0.12, 0.22, 0.12), (-0.14, -0.2, 0.09)):
        x, y, r = x + acak.uniform(-0.05, 0.05), y + acak.uniform(-0.05, 0.05), r * acak.uniform(0.8, 1.15)
        tinggi = r * acak.uniform(0.75, 1.2)
        batu_acak(m, acak, x, y, r * 0.3, r, r * acak.uniform(0.8, 1.1), tinggi, warnai(batu, acak.uniform(0.85, 1.12)))
        if kilau:
            for _ in range(6):
                a, j = acak.uniform(-0.8, 2.4), acak.uniform(0.2, 0.9) * r
                batu_acak(m, acak, x + j * math.cos(a), y + j * math.sin(a), r * 0.3 + tinggi * (1 - 0.55 * (j / r) ** 2),
                          0.036, 0.036, 0.045, kilau, 5, 3)
    return m

# ---------- bangunan ----------
def sirap(m, a0, a1, t0, t1, warna, baris, acak, lebar=0.085):
    """Sirap berbaris di bidang atap dari tepi bawah a0-a1 ke tepi atas t0-t1."""
    a0, a1, t0, t1 = (np.array(v, float) for v in (a0, a1, t0, t1))
    normal = np.cross(a1 - a0, t0 - a0)
    normal /= np.linalg.norm(normal)
    if normal[2] < 0: normal = -normal
    # Alas gelap mengikuti lengkung bidang yang sama (bidang empat sudut belum tentu datar).
    titik = lambda f, g: (a0 + (t0 - a0) * f) * (1 - g) + (a1 + (t1 - a1) * f) * g - normal * 0.008
    for i in range(6):
        for j in range(6):
            m.segiempat(titik(i / 6, j / 6), titik(i / 6, (j + 1) / 6), titik((i + 1) / 6, (j + 1) / 6),
                        titik((i + 1) / 6, j / 6), warnai(warna, 0.6))
    for k in range(baris):
        f0, f1 = k / baris, min(1, (k + 1.25) / baris)
        p, q = a0 + (t0 - a0) * f0, a1 + (t1 - a1) * f0
        u, v = a0 + (t0 - a0) * f1, a1 + (t1 - a1) * f1
        n = max(1, int(np.linalg.norm(q - p) / lebar))
        for c in range(n + 1):
            g0, g1 = max(0, (c - (k % 2) * 0.5) / n + 0.004), min(1, (c + 1 - (k % 2) * 0.5) / n - 0.004)
            if g1 <= g0: continue
            angkat, tipis = normal * 0.018, normal * 0.006
            m.segiempat(p + (q - p) * g0 + angkat, p + (q - p) * g1 + angkat,
                        u + (v - u) * g1 + tipis, u + (v - u) * g0 + tipis, warnai(warna, acak.uniform(0.82, 1.18)))

def papan(m, x0, y0, x1, y1, z0, z1, w, acak):
    """Papan tegak di sisi +y dan +x sebuah dinding."""
    x = x0
    while x < x1 - 0.02:
        m.kotak(x + 0.006, y1, z0, min(x + 0.07, x1), y1 + 0.011, z1, warnai(w, acak.uniform(0.9, 1.18)))
        x += 0.075
    y = y0
    while y < y1 - 0.02:
        m.kotak(x1, y + 0.006, z0, x1 + 0.011, min(y + 0.065, y1), z1, warnai(w, acak.uniform(0.88, 1.14)))
        y += 0.071

def anyaman(m, x0, y0, x1, y1, z0, z1, w):
    """Anyaman bambu di sisi +y dan +x."""
    baris = max(1, round((z1 - z0) / 0.06))
    tz = (z1 - z0) / baris
    for muka in ('y', 'x'):
        a, b = (x0, x1) if muka == 'y' else (y0, y1)
        kolom = max(1, round((b - a) / 0.07))
        d = (b - a) / kolom
        for i in range(kolom):
            for j in range(baris):
                warna = warnai(w, 1.14 if (i + j) % 2 else 0.82)
                if muka == 'y':
                    m.kotak(a + i * d, y1, z0 + j * tz, a + (i + 1) * d, y1 + 0.009, z0 + (j + 1) * tz, warna)
                else:
                    m.kotak(x1, a + i * d, z0 + j * tz, x1 + 0.009, a + (i + 1) * d, z0 + (j + 1) * tz, warna)

def bata_kotak(m, x0, y0, z0, x1, y1, z1, w, acak):
    """Balok bersusun bata di sisi +y dan +x."""
    m.kotak(x0, y0, z0, x1, y1, z1, warnai(w, 0.68))
    baris = max(1, round((z1 - z0) / 0.055))
    tz = (z1 - z0) / baris
    for j in range(baris):
        for muka in ('y', 'x'):
            a, b = (x0, x1) if muka == 'y' else (y0, y1)
            u = a - (j % 2) * 0.06
            while u < b:
                s, e = max(a, u) + 0.005, min(b, u + 0.12) - 0.005
                u += 0.12
                if e <= s: continue
                warna = warnai(w, acak.uniform(0.86, 1.14))
                if muka == 'y': m.kotak(s, y1, z0 + j * tz + 0.005, e, y1 + 0.008, z0 + (j + 1) * tz, warna)
                else: m.kotak(x1, s, z0 + j * tz + 0.005, x1 + 0.008, e, z0 + (j + 1) * tz, warna)
    m.segiempat((x0, y0, z1 + 0.002), (x1, y0, z1 + 0.002), (x1, y1, z1 + 0.002), (x0, y1, z1 + 0.002), warnai(w, 1.04))

def bata_bundar(m, z, r0, r1, h, w, acak, n=20):
    """Tabung/kerucut bersusun bata."""
    baris = max(1, round(h / 0.065))
    for j in range(baris):
        for i in range(n):
            def titik(k, f):
                a = 2 * math.pi * (k + (j % 2) * 0.5) / n
                r = r0 + (r1 - r0) * f
                return (r * math.cos(a), r * math.sin(a), z + h * f)
            f0, f1 = j / baris, (j + 1) / baris
            m.segiempat(titik(i, f0), titik(i + 1, f0), titik(i + 1, f1), titik(i, f1), warnai(w, acak.uniform(0.84, 1.14)))
    if r1 > 0.001:
        m.kerucut(0, 0, z + h - 0.004, r1 * 0.99, r1 * 0.99, 0.004, w, n)

def arca(m, x, y, z, w=(176, 168, 150)):
    """Arca batu duduk."""
    m.kotak(x - 0.08, y - 0.08, z, x + 0.08, y + 0.08, z + 0.06, warnai(w, 0.8))
    m.bola(x, y, z + 0.09, 0.075, 0.085, 0.04, w, 10, 5)
    m.kerucut(x, y, z + 0.09, 0.05, 0.038, 0.1, w, 8)
    m.bola(x, y, z + 0.23, 0.04, 0.04, 0.042, w, 8, 5)
    m.kerucut(x, y, z + 0.26, 0.025, 0, 0.05, w, 6)

def atap_pelana(m, x0, y0, x1, y1, z, tinggi, w, lebih=0.14):
    ym = (y0 + y1) / 2
    ujung0, ujung1 = (x0 - lebih, ym, z + tinggi * 1.25), (x1 + lebih, ym, z + tinggi * 1.25)
    tengah = ((x0 + x1) / 2, ym, z + tinggi * 0.8)
    for y in (y0 - 0.08, y1 + 0.08):
        a, b = (x0 - 0.05, y, z), (x1 + 0.05, y, z)
        acak = random.Random(int(abs(y) * 1000) + int(z * 100))
        sirap(m, a, ((x0 + x1) / 2, y, z), ujung0, tengah, w, 6, acak)
        sirap(m, ((x0 + x1) / 2, y, z), b, tengah, ujung1, warnai(w, 0.92), 6, acak)
    for x, u in ((x0, ujung0), (x1, ujung1)):
        m.segitiga((x, y0, z), (x, y1, z), u, (132, 90, 52))
        if x == x1:     # papan bidang segitiga
            for k in range(1, 8):
                y = y0 + (y1 - y0) * k / 8
                f = 1 - abs(y - ym) / ((y1 - y0) / 2)
                m.batang((x + 0.006, y, z), (x + (u[0] - x) * f + 0.006, y, z + (u[2] - z) * f), 0.007, (90, 58, 34), 4)
    for a, b in ((ujung0, tengah), (tengah, ujung1)):
        m.batang(a, b, 0.025, (236, 188, 70))

def panggung(m, dinding, ukir=(236, 188, 70), kusen=(196, 142, 66)):
    gelap, hitam = (92, 62, 38), (40, 26, 18)
    acak = random.Random(4)
    for x in (-0.55, 0.0, 0.55):
        for y in (-0.32, 0.32):
            m.kotak(x - 0.07, y - 0.07, 0, x + 0.07, y + 0.07, 0.035, (136, 128, 116))   # umpak batu
            m.kerucut(x, y, 0.03, 0.045, 0.038, 0.31, gelap, 8)
    m.kotak(-0.66, -0.42, 0.32, 0.66, 0.42, 0.38, gelap)
    m.kotak(-0.66, 0.42, 0.335, 0.66, 0.427, 0.365, (182, 128, 62))
    m.kotak(-0.575, -0.355, 0.38, 0.575, 0.355, 0.8, warnai(dinding, 0.75))
    papan(m, -0.575, -0.355, 0.575, 0.355, 0.38, 0.8, dinding, acak)
    for z in (0.425, 0.755):      # ukiran
        for i in range(18):
            x = -0.54 + i * 0.063
            m.segiempat((x, 0.371, z), (x + 0.022, 0.371, z + 0.024), (x + 0.044, 0.371, z), (x + 0.022, 0.371, z - 0.024), ukir)
    for x in (-0.3, 0.02, 0.34):  # jendela berkisi
        m.kotak(x - 0.085, 0.355, 0.48, x + 0.085, 0.376, 0.72, kusen)
        m.kotak(x - 0.065, 0.355, 0.5, x + 0.065, 0.381, 0.7, hitam)
        for k in (-0.033, 0, 0.033):
            m.kotak(x + k - 0.005, 0.381, 0.5, x + k + 0.005, 0.388, 0.7, kusen)
    m.kotak(0.575, -0.13, 0.38, 0.595, 0.13, 0.75, kusen)
    for a, b in ((-0.1, -0.004), (0.004, 0.1)):
        m.kotak(0.575, a, 0.38, 0.601, b, 0.72, (62, 34, 22))
    for i in range(4):
        m.kotak(0.66 + i * 0.07, -0.13, 0.3 - i * 0.085, 0.74 + i * 0.07, 0.13, 0.34 - i * 0.085, (140, 94, 54))
    for s in (-0.14, 0.14):       # pegangan tangga
        m.batang((0.66, s, 0.55), (0.95, s, 0.22), 0.012, gelap)
        m.batang((0.95, s, 0.0), (0.95, s, 0.22), 0.014, gelap)

def rumah_sriwijaya(atap):
    """Rumah panggung beratap bertingkat (gaya limas) berhias emas."""
    m = Model()
    panggung(m, (150, 66, 46))
    emas = (236, 188, 70)
    m.kotak(-0.6, -0.375, 0.74, 0.6, 0.375, 0.8, emas)
    acak = random.Random(5)
    def limas(x, y, z, xa, ya, za, w, baris):
        bawah = [(-x, -y, z), (x, -y, z), (x, y, z), (-x, y, z)]
        atas = [(-xa, -ya, za), (xa, -ya, za), (xa, ya, za), (-xa, ya, za)]
        for i in range(4):
            j = (i + 1) % 4
            sirap(m, bawah[i], bawah[j], atas[i], atas[j], w, baris, acak)
            m.batang(bawah[i], bawah[j], 0.016, emas)
            m.batang((bawah[i][0], bawah[i][1], z + 0.02), (atas[i][0], atas[i][1], za + 0.02), 0.022, emas)
            m.kerucut(bawah[i][0], bawah[i][1], z + 0.01, 0.028, 0, 0.12, emas, 6)   # ujung atap mencuat
    limas(0.8, 0.57, 0.8, 0.5, 0.3, 1.0, atap, 5)
    limas(0.5, 0.3, 1.0, 0.3, 0.01, 1.35, warnai(atap, 0.93), 7)
    m.batang((-0.3, 0, 1.37), (0.3, 0, 1.37), 0.032, emas)
    for x in (-0.3, 0.3):
        m.kerucut(x, 0, 1.37, 0.05, 0.02, 0.09, emas, 8)
        m.bola(x, 0, 1.48, 0.03, 0.03, 0.03, emas, 8, 5)
        m.kerucut(x, 0, 1.5, 0.015, 0, 0.13, emas, 6)
    return m.skala(1.1, 1.15)

def rumah_melayu(atap):
    """Rumah panggung beratap lengkung seperti perahu dengan silang di ujung."""
    m = Model()
    panggung(m, (164, 122, 74), ukir=(232, 224, 204), kusen=(44, 110, 92))
    n = 8
    def bubung(i):
        t = i / n * 2 - 1
        return (t * 0.82, 0, 1.14 + 0.32 * t * t)
    for i in range(n):
        a, b = bubung(i), bubung(i + 1)
        for y, f in ((-0.52, 1.0), (0.52, 0.88)):
            sirap(m, (a[0] * 0.92, y, 0.78), (b[0] * 0.92, y, 0.78), a, b, warnai(atap, f * 1.08), 6,
                  random.Random(i * 7 + int(y > 0)))
        m.batang(a, b, 0.03, (190, 160, 100))
    for i in (0, n):
        u = bubung(i)
        x = u[0] * 0.92
        m.segitiga((x, -0.5, 0.79), (x, 0.5, 0.79), u, (128, 92, 56))
        for sisi in (-1, 1):
            m.batang((u[0], sisi * 0.14, u[2] - 0.12), (u[0] * 1.06, -sisi * 0.18, u[2] + 0.2), 0.024, (214, 190, 130))
    return m.skala(1.1, 1.15)

def tangga(m, tepi, n, tinggi, w):
    for i in range(n):
        m.kotak(tepi + i * 0.07, -0.18, 0, tepi + 0.1 + i * 0.07, 0.18, tinggi - i * tinggi / n, w)

def silang(m, x0, x1, z, w=(214, 190, 130)):
    """Silang kayu di kedua ujung bubungan, ciri atap Melayu."""
    for x in (x0, x1):
        for sisi in (-1, 1):
            m.batang((x, sisi * 0.13, z - 0.12), (x * 1.08, -sisi * 0.17, z + 0.2), 0.026, w)

def lumbung(kerajaan='sriwijaya'):
    """Lumbung padi kecil bertiang dengan atap tinggi."""
    melayu = kerajaan == 'melayu'
    m = Model()
    for x in (-0.45, 0.45):
        for y in (-0.4, 0.4):
            m.kotak(x - 0.09, y - 0.09, 0, x + 0.09, y + 0.09, 0.04, (136, 128, 116))
            m.batang((x, y, 0), (x, y, 0.42), 0.06, (92, 62, 38))
            m.kerucut(x, y, 0.34, 0.12, 0.12, 0.04, (150, 110, 70), 8)  # penahan tikus
    m.kotak(-0.55, -0.48, 0.42, 0.55, 0.48, 0.5, (92, 62, 38))
    m.kotak(-0.45, -0.4, 0.5, 0.45, 0.4, 0.95, (164, 122, 74) if melayu else (206, 170, 96))
    anyaman(m, -0.45, -0.4, 0.45, 0.4, 0.5, 0.95, (164, 122, 74) if melayu else (206, 170, 96))
    m.kotak(0.45, -0.17, 0.52, 0.47, 0.17, 0.88, (132, 94, 56))
    m.kotak(0.45, -0.13, 0.55, 0.478, 0.13, 0.85, (52, 34, 22))
    for y in (-0.4, 0.4):
        m.batang((0.465, y, 0.5), (0.465, y, 0.95), 0.022, (112, 78, 46))
    atap_pelana(m, -0.52, -0.46, 0.52, 0.46, 0.95, 0.55, (84, 70, 54) if melayu else (168, 132, 68))
    if melayu:
        silang(m, -0.6, 0.6, 1.5)
    for x, y in ((0.8, 0.2), (0.75, -0.15), (0.9, -0.0)):   # karung
        m.bola(x, y, 0.11, 0.12, 0.11, 0.14, (214, 188, 128), 8, 5)
    return m.skala(1.15, 1.15)

def barak(kerajaan='sriwijaya'):
    """Balai prajurit: rumah panjang dengan rak tombak, perisai, dan panji."""
    melayu = kerajaan == 'melayu'
    utama, hias = ((30, 84, 74), (206, 206, 214)) if melayu else ((120, 40, 36), (236, 188, 70))
    m = Model()
    bata_kotak(m, -0.95, -0.75, 0, 0.95, 0.75, 0.1, (178, 128, 88), random.Random(8))
    m.kotak(-0.8, -0.6, 0.1, 0.8, 0.25, 0.7, (164, 122, 74) if melayu else (136, 70, 46))
    papan(m, -0.8, -0.6, 0.8, 0.25, 0.1, 0.7, (164, 122, 74) if melayu else (136, 70, 46), random.Random(9))
    for x in (-0.55, -0.15, 0.25):
        m.kotak(x - 0.09, 0.25, 0.3, x + 0.09, 0.272, 0.54, hias)
        m.kotak(x - 0.07, 0.25, 0.32, x + 0.07, 0.278, 0.52, (40, 26, 18))
    m.kotak(0.8, -0.35, 0.1, 0.82, -0.01, 0.58, hias)
    m.kotak(0.8, -0.32, 0.1, 0.827, -0.04, 0.55, (52, 34, 22))
    for x in (-0.78, -0.26, 0.26, 0.78):
        m.batang((x, 0.55, 0.1), (x, 0.55, 0.7), 0.045, (92, 62, 38))
    atap_pelana(m, -0.82, -0.62, 0.82, 0.6, 0.7, 0.45, (80, 66, 52) if melayu else (128, 52, 40))
    if melayu:
        silang(m, -0.94, 0.94, 1.18)
    for x in (-0.62, -0.46, -0.3):
        m.batang((x, 0.86, 0), (x, 0.74, 0.72), 0.018, (112, 78, 46))
        m.kerucut(x, 0.74, 0.72, 0.04, 0, 0.13, (200, 202, 212), 6)
    for x in (0.25, 0.55):
        m.kotak(x - 0.09, 0.76, 0.06, x + 0.09, 0.8, 0.4, utama)
        m.kotak(x - 0.04, 0.8, 0.19, x + 0.04, 0.815, 0.27, hias)
    m.batang((1.05, 0.55, 0), (1.05, 0.55, 1.5), 0.025, (92, 62, 38))
    m.segitiga((1.05, 0.55, 1.5), (1.05, 0.55, 1.08), (1.05, 1.0, 1.3), (36, 104, 92) if melayu else (190, 40, 46))
    return m.skala(1.1, 1.1)

def patok_dan_tali(m, r):
    for x in (-r, 0.0, r):
        for y in (-r, 0.0, r):
            if x or y:
                m.batang((x, y, 0), (x, y, 0.2), 0.024, (168, 120, 72))
    for a, b in (((-r, -r), (r, -r)), ((r, -r), (r, r)), ((r, r), (-r, r)), ((-r, r), (-r, -r))):
        m.batang((*a, 0.17), (*b, 0.17), 0.007, (228, 214, 170), 4)

def fondasi(tahap):
    """Tiga tahap mendirikan gedung: patok dan bahan, tiang dan rangka, dinding dan kuda-kuda atap."""
    acak = random.Random(12)
    m = Model()
    tanah(m, acak, (150, 116, 80), 1.2, 200)
    kayu, tua = (176, 128, 78), (132, 92, 56)
    if tahap == 0:
        patok_dan_tali(m, 0.85)
    else:
        for x in (-0.72, 0.0, 0.72):
            for y in (-0.55, 0.55):
                m.kotak(x - 0.09, y - 0.09, 0.02, x + 0.09, y + 0.09, 0.07, (136, 128, 116))
                m.batang((x, y, 0.05), (x, y, 0.95), 0.045, tua, 8)
        for y in (-0.55, 0.55):
            for z in (0.34, 0.95):
                m.batang((-0.76, y, z), (0.76, y, z), 0.032, kayu)
        for x in (-0.72, 0.0, 0.72):
            for z in (0.34, 0.95):
                m.batang((x, -0.57, z), (x, 0.57, z), 0.028, kayu)
    if tahap == 1:        # tangga bambu
        for s in (-0.1, 0.1):
            m.batang((1.05, s, 0.02), (0.76, s, 0.9), 0.018, BAMBU)
        for k in range(1, 6):
            m.batang((1.05 - k * 0.048, -0.1, k * 0.147), (1.05 - k * 0.048, 0.1, k * 0.147), 0.012, BAMBU_TUA)
    if tahap == 2:
        m.kotak(-0.72, -0.55, 0.3, 0.72, 0.55, 0.36, tua)
        x = -0.72
        while x < 0.68:   # dinding belakang selesai, depan baru separuh
            m.kotak(x, -0.55, 0.36, x + 0.068, -0.525, 0.92, warnai(kayu, acak.uniform(0.85, 1.12)))
            if x < -0.05:
                m.kotak(x, 0.525, 0.36, x + 0.068, 0.55, 0.92, warnai(kayu, acak.uniform(0.85, 1.12)))
            x += 0.075
        y = -0.52
        while y < 0.5:
            m.kotak(-0.72, y, 0.36, -0.695, y + 0.065, 0.92, warnai(kayu, acak.uniform(0.8, 1.05)))
            y += 0.072
        for x in (-0.72, -0.24, 0.24, 0.72):
            for s in (-1, 1):
                m.batang((x, s * 0.66, 0.92), (x, 0, 1.45), 0.028, kayu)
            m.batang((x, 0, 0.95), (x, 0, 1.45), 0.022, tua)
        m.batang((-0.82, 0, 1.45), (0.82, 0, 1.45), 0.035, tua)
    # tumpukan balok, papan, dan bata yang makin berkurang
    for k in range(5 - tahap * 2):
        m.batang((-0.5, 0.86 + (k % 3) * 0.1, 0.07 + (k // 3) * 0.09), (0.35, 0.86 + (k % 3) * 0.1, 0.07 + (k // 3) * 0.09),
                 0.047, warnai((150, 100, 58), acak.uniform(0.9, 1.15)), 8)
    bata_kotak(m, 0.62, 0.78, 0.02, 0.98, 1.05, 0.22 - tahap * 0.06, (170, 90, 62), acak)
    return m

def fondasi_kecil(tahap):
    """Tahap mendirikan rumah, lumbung, dan barak. Semuanya muat di dalam 1,8 x 1 petak supaya tidak
    menindih tetangga yang dibangun rapat (selang 2 petak searah x, 1 petak searah y)."""
    acak = random.Random(12)
    m = Model()
    m.kotak(-0.82, -0.47, 0, 0.92, 0.47, 0.02, (150, 116, 80))
    for _ in range(100):
        x, y = acak.uniform(-0.82, 0.87), acak.uniform(-0.47, 0.42)
        u = acak.uniform(0.015, 0.045)
        m.kotak(x, y, 0.02, x + u, y + u, 0.022 + u * 0.2, warnai((150, 116, 80), acak.uniform(0.78, 1.22)))
    kayu, tua = (176, 128, 78), (132, 92, 56)
    if tahap == 0:      # patok dan tali, lalu bahan di dalamnya
        for x in (-0.72, 0.0, 0.72):
            for y in (-0.4, 0.4):
                m.batang((x, y, 0), (x, y, 0.2), 0.024, (168, 120, 72))
        for a, b in (((-0.72, -0.4), (0.72, -0.4)), ((0.72, -0.4), (0.72, 0.4)),
                     ((0.72, 0.4), (-0.72, 0.4)), ((-0.72, 0.4), (-0.72, -0.4))):
            m.batang((*a, 0.17), (*b, 0.17), 0.007, (228, 214, 170), 4)
        for k in range(5):
            y, z = -0.16 + (k % 3) * 0.1, 0.07 + (k // 3) * 0.09
            m.batang((-0.55, y, z), (0.2, y, z), 0.047, warnai((150, 100, 58), acak.uniform(0.9, 1.15)), 8)
        bata_kotak(m, 0.34, -0.14, 0.02, 0.62, 0.14, 0.2, (170, 90, 62), acak)
    else:               # umpak, tiang, dan rangka
        for x in (-0.6, 0.0, 0.6):
            for y in (-0.36, 0.36):
                m.kotak(x - 0.07, y - 0.07, 0.02, x + 0.07, y + 0.07, 0.06, (136, 128, 116))
                m.batang((x, y, 0.05), (x, y, 0.8), 0.04, tua, 8)
        for y in (-0.36, 0.36):
            for z in (0.34, 0.8):
                m.batang((-0.64, y, z), (0.64, y, z), 0.028, kayu)
        for x in (-0.6, 0.0, 0.6):
            for z in (0.34, 0.8):
                m.batang((x, -0.38, z), (x, 0.38, z), 0.025, kayu)
    if tahap == 1:      # tangga bambu dan sisa balok
        for s in (-0.1, 0.1):
            m.batang((0.9, s, 0.02), (0.64, s, 0.76), 0.018, BAMBU)
        for k in range(1, 5):
            x = 0.9 - k * 0.052
            m.batang((x, -0.1, k * 0.148), (x, 0.1, k * 0.148), 0.012, BAMBU_TUA)
        for k in range(3):
            m.batang((-0.45, -0.1 + k * 0.1, 0.07), (0.3, -0.1 + k * 0.1, 0.07), 0.045, (150, 100, 58), 8)
    if tahap == 2:      # lantai, dinding, dan kuda-kuda atap
        m.kotak(-0.6, -0.36, 0.3, 0.6, 0.36, 0.36, tua)
        x = -0.6
        while x < 0.56:   # dinding belakang selesai, depan baru separuh
            m.kotak(x, -0.36, 0.36, x + 0.068, -0.335, 0.78, warnai(kayu, acak.uniform(0.85, 1.12)))
            if x < -0.05:
                m.kotak(x, 0.335, 0.36, x + 0.068, 0.36, 0.78, warnai(kayu, acak.uniform(0.85, 1.12)))
            x += 0.075
        y = -0.33
        while y < 0.3:
            m.kotak(-0.6, y, 0.36, -0.575, y + 0.065, 0.78, warnai(kayu, acak.uniform(0.8, 1.05)))
            y += 0.072
        for x in (-0.6, -0.2, 0.2, 0.6):
            for s in (-1, 1):
                m.batang((x, s * 0.45, 0.78), (x, 0, 1.2), 0.024, kayu)
            m.batang((x, 0, 0.8), (x, 0, 1.2), 0.02, tua)
        m.batang((-0.7, 0, 1.2), (0.7, 0, 1.2), 0.03, tua)
    return m

def lahan(tahap):
    """Tiga tahap membuka ladang: patok, tanah dicangkul, lalu pematang dan tiang pagar."""
    acak = random.Random(13)
    m = Model()
    tanah(m, acak, (150, 118, 80))
    if tahap == 0:
        patok_dan_tali(m, 1.35)
        for _ in range(60):
            x, y = acak.uniform(-1.3, 1.3), acak.uniform(-1.3, 1.3)
            helai(m, x, y, 0.02, acak.uniform(-0.05, 0.05), acak.uniform(-0.05, 0.05), 0.1, 0.012, (104, 148, 56))
        return m
    for i in range(9 if tahap == 2 else 5):     # alur cangkul
        y = -1.2 + i * 0.3
        m.batang((-1.2, y, 0.02), (1.2 if tahap == 2 else 0.9 - i * 0.2, y, 0.02), 0.07, (110, 78, 52), 8)
    if tahap == 2:
        for a, b in (((-1.35, -1.35), (1.35, -1.35)), ((-1.35, -1.35), (-1.35, 1.35))):
            pematang(m, acak, a, b)
        for i in range(4):
            x = -1.45 + i * 0.97
            m.batang((x, -1.45, 0), (x, -1.45, 0.32), 0.024, BAMBU_TUA)
            m.batang((-1.45, x, 0), (-1.45, x, 0.32), 0.024, BAMBU_TUA)
    else:
        m.batang((0.95, 0.75, 0.04), (1.2, 1.05, 0.3), 0.02, (132, 92, 56))    # cangkul
        m.kotak(0.88, 0.66, 0.02, 1.02, 0.8, 0.06, (168, 170, 180))
    return m

def istana(kerajaan, tahap):
    """Keraton: balai panggung di atas teras. Tiap zaman terasnya meninggi, balainya membesar,
    lalu bertambah pendopo samping, gapura, dan panji (rekaan, mengikuti rumah adat kerajaannya)."""
    melayu = kerajaan == 'melayu'
    emas, kayu = (236, 188, 70), (92, 62, 38)
    kain = (36, 104, 92) if melayu else (190, 40, 46)
    batu = (178, 128, 88) if melayu else (190, 112, 76)
    atap = ((72, 58, 46), (64, 54, 52), (40, 84, 70))[tahap] if melayu else ((150, 92, 50), (162, 70, 46), (132, 40, 36))[tahap]
    rumah = rumah_melayu if melayu else rumah_sriwijaya
    m = Model()
    acak = random.Random(31 + tahap)

    def tempel(bagian, x, y, z, xy, tz):
        for p, w in bagian.tri:
            m.tri.append((p * np.array([xy, xy, tz]) + np.array([x, y, z]), w))

    tinggi = 0.1 + tahap * 0.09
    bata_kotak(m, -1.2, -1.2, 0, 1.2, 1.2, 0.09, batu, acak)
    if tahap:
        bata_kotak(m, -0.98, -0.98, 0.09, 0.98, 0.98, tinggi, warnai(batu, 1.1), acak)
    if tahap:       # pendopo samping
        for x, y in ((-0.72, 0.72), (0.68, -0.72)):
            tempel(rumah(atap), x, y, tinggi, 0.42, 0.5 + tahap * 0.08)
    tempel(rumah(atap), -0.14, -0.12, tinggi, 0.92 + tahap * 0.1, 0.98 + tahap * 0.14)
    tangga(m, 0.98 if tahap else 0.8, 3, tinggi, warnai(batu, 1.15))
    # gapura dan payung kebesaran di depan
    for y in (-0.34, 0.34):
        bata_kotak(m, 1.08, y - 0.08, 0.09, 1.2, y + 0.08, 0.34 + tahap * 0.14, batu, acak)
        m.kerucut(1.14, y, 0.34 + tahap * 0.14, 0.08, 0, 0.16, emas, 8)
    for x, y in ((0.95, 0.85), (-0.2, 1.05))[:1 + (tahap > 0)]:
        m.batang((x, y, 0.09), (x, y, 0.72), 0.015, kayu)
        m.kerucut(x, y, 0.66, 0.19, 0.02, 0.14, kain, 14)
        m.bola(x, y, 0.82, 0.025, 0.025, 0.025, emas, 8, 5)
    if tahap == 2:  # panji di sudut teras
        for x, y in ((-1.1, 1.1), (1.1, -1.1)):
            m.batang((x, y, 0.09), (x, y, 1.45), 0.022, kayu)
            m.segitiga((x, y, 1.45), (x, y, 1.05), (x, y + 0.42, 1.25), kain)
            m.bola(x, y, 1.48, 0.035, 0.035, 0.035, emas, 8, 5)
    return m

def jembatan(arah):
    """Separuh ruas jembatan kayu dari tengah petak ke arah [arah] (kelipatan 45 derajat):
    tiang pancang, gelagar, geladak papan, dan pagar. Disambung-sambung oleh aplikasi."""
    m = Model()
    panjang = 0.707 if arah % 2 else 0.5
    tua, kayu, muda = (78, 52, 32), (132, 94, 58), (164, 122, 76)
    for y in (-0.27, 0.27):     # tiang pancang tercelup dan gelagar
        m.batang((panjang * 0.55, y, -0.2), (panjang * 0.55, y, 0.04), 0.045, tua, 8)
        m.kotak(-0.02, y - 0.04, -0.01, panjang + 0.02, y + 0.04, 0.035, tua)
    n = round(panjang / 0.11)
    for k in range(n):          # papan geladak melintang
        a, b = k * panjang / n, (k + 1) * panjang / n
        m.kotak(a + 0.008, -0.33, 0.035, b - 0.006, 0.33, 0.062, muda if (k + arah) % 3 else kayu)
    m.kotak(-0.02, -0.31, 0.02, panjang, 0.31, 0.04, warnai(kayu, 0.75))
    for y in (-0.33, 0.33):     # pagar: tiang dan dua palang
        for x in (panjang * 0.18, panjang * 0.82):
            m.batang((x, y, 0.0), (x, y, 0.25), 0.026, tua, 6)
        for z, r in ((0.22, 0.02), (0.13, 0.014)):
            m.batang((0.0, y, z), (panjang + 0.01, y, z), r, muda if z > 0.2 else kayu, 6)
    m.putar(arah * math.pi / 4)
    return m

def jembatan_lengkung(a, b):
    """Ruas jembatan melengkung dari tepi petak arah [a] lewat tengah ke tepi arah [b]; satu
    geladak utuh sehingga belokan tersambung tanpa celah."""
    m = Model()
    tua, kayu, muda = (78, 52, 32), (132, 94, 58), (164, 122, 76)
    def ujung(d):
        r = 0.707 if d % 2 else 0.5
        return np.array((r * math.cos(d * math.pi / 4), r * math.sin(d * math.pi / 4)))
    p0, p1 = ujung(a), ujung(b)
    def titik(t):
        return (1 - t) ** 2 * p0 + t * t * p1
    def sisi(t, lebar, z):
        g = -(1 - t) * p0 + t * p1
        g = g / np.linalg.norm(g)
        c, n = titik(t), np.array((-g[1], g[0])) * lebar
        return (*(c + n), z), (*(c - n), z)
    def pita(t0, t1, lebar, z0, z1, w):
        (a0, b0), (a1, b1) = sisi(t0, lebar, z1), sisi(t1, lebar, z1)
        m.segiempat(a0, a1, b1, b0, w)
        for s0, s1 in ((a0, a1), (b0, b1)):
            m.segiempat((*s0[:2], z0), (*s1[:2], z0), s1, s0, warnai(w, 0.7))
    for y in (0, 1):
        m.batang(sisi(0.5, 0.27, -0.2)[y], sisi(0.5, 0.27, 0.04)[y], 0.045, tua, 8)
    n = 10
    for k in range(n):
        t0, t1 = k / n, (k + 1) / n
        pita(t0, t1, 0.31, -0.01, 0.04, warnai(kayu, 0.75))
        pita(t0 + 0.012, t1 - 0.008, 0.33, 0.035, 0.062, muda if k % 3 else kayu)
        for y in (0, 1):
            for z, r in ((0.22, 0.02), (0.13, 0.014)):
                m.batang(sisi(t0, 0.33, z)[y], sisi(t1, 0.33, z)[y], r, muda if z > 0.2 else kayu, 6)
    for t in (0.12, 0.88):
        for y in (0, 1):
            m.batang(sisi(t, 0.33, 0)[y], sisi(t, 0.33, 0.25)[y], 0.026, tua, 6)
    return m

def candi_sriwijaya():
    """Stupa bata tinggi dan ramping, terinspirasi Stupa Mahligai di Muara Takus."""
    m = Model()
    bata, muda, emas = (176, 88, 56), (206, 150, 104), (236, 188, 70)
    acak = random.Random(21)
    bata_kotak(m, -0.88, -0.88, 0, 0.88, 0.88, 0.16, muda, acak)
    bata_kotak(m, -0.64, -0.64, 0.16, 0.64, 0.64, 0.34, bata, acak)
    for k in (-0.4, 0.0, 0.4):      # panil relief
        for muka in ('x', 'y'):
            if muka == 'y':
                m.kotak(k - 0.12, 0.64, 0.19, k + 0.12, 0.662, 0.31, (150, 142, 126))
                for d in (-0.06, 0.0, 0.06): m.bola(k + d, 0.667, 0.245, 0.022, 0.012, 0.042, (196, 188, 168), 6, 4)
            else:
                m.kotak(0.64, k - 0.12, 0.19, 0.662, k + 0.12, 0.31, (150, 142, 126))
                for d in (-0.06, 0.0, 0.06): m.bola(0.667, k + d, 0.245, 0.012, 0.022, 0.042, (196, 188, 168), 6, 4)
    tangga(m, 0.88, 4, 0.16, muda)
    bata_bundar(m, 0.34, 0.54, 0.46, 0.22, bata, acak)
    bata_bundar(m, 0.56, 0.52, 0.52, 0.07, muda, acak)
    bata_bundar(m, 0.63, 0.34, 0.29, 0.62, bata, acak)
    bata_bundar(m, 1.25, 0.42, 0.42, 0.08, muda, acak)
    m.bola(0, 0, 1.43, 0.31, 0.31, 0.23, bata, 20, 10)
    for i in range(20):             # untaian emas di kubah
        a = i * math.tau / 20
        m.bola(0.31 * math.cos(a), 0.31 * math.sin(a), 1.43, 0.018, 0.018, 0.024, emas, 5, 3)
    bata_kotak(m, -0.15, -0.15, 1.58, 0.15, 0.15, 1.72, muda, acak)
    m.kerucut(0, 0, 1.72, 0.13, 0.02, 0.6, emas, 10)
    for i in range(4):
        m.kerucut(0, 0, 1.82 + i * 0.1, 0.14 - i * 0.025, 0.14 - i * 0.025, 0.025, emas, 10)
    for x in (-0.76, 0.76):
        for y in (-0.76, 0.76):
            m.kerucut(x, y, 0.16, 0.1, 0.02, 0.3, bata, 8)
            m.bola(x, y, 0.48, 0.035, 0.035, 0.035, emas, 8, 5)
    for y in (-0.3, 0.3):
        arca(m, 0.78, y, 0.16)
    return m.skala(1.15, 1.15)

def _tempel(m, sub, x, y, z=0.0, sudut=0.0):
    sub.putar(sudut)
    m.tri += [(p + np.array([x, y, z]), w) for p, w in sub.tri]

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
        _tempel(m, sub, x, y, z)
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

def _pangkas(nama):
    """Buang tepi kosong dan sesuaikan jangkarnya."""
    if not dipilih(nama): return
    n, ax, ay, _, _ = jangkar[-1].split()
    g = Image.open(f'{KELUAR}/{nama}.webp').convert('RGBA')
    x0, y0, x1, y1 = g.getchannel('A').getbbox() or (0, 0, 2, 2)
    jangkar.pop()
    daftar_gambar(nama, g.crop((x0, y0, x1, y1)), int(ax) - x0, int(ay) - y0)

def hias_pasar():
    for kerajaan in PAKAIAN:
        for n in range(len(PENJUAL)):
            for t in range(len(ISYARAT)):
                simpan(f'penjual_{n}_{kerajaan}_{t}', penjual(n, kerajaan, t), 80, 80, 40, 60, bayang=0.22, derau=4)
        for tahap in range(3):
            utuh = pasar(tahap, kerajaan)
            lantai, bagian = pecah_pasar(utuh)
            pratinjau = Model()
            pratinjau.tri = list(utuh.tri)
            for n, (x, y, *_) in enumerate(PENJUAL):
                _tempel(pratinjau, penjual(n, kerajaan, 0), x, y, 0)
            simpan(f'pasar_{kerajaan}_{tahap}', pratinjau, 384, 300, 192, 180, bayang=0.35, derau=9)
            simpan(f'pasar_lantai_{kerajaan}_{tahap}', lantai, 384, 210, 192, 105, garis=False, derau=10)
            for k, m in enumerate(bagian):
                nama = f'pasar_{k}_{kerajaan}_{tahap}'
                if not m.tri:       # Wanua belum punya lapak kain
                    m.segitiga((0, 0, 0), (0.001, 0, 0), (0, 0.001, 0), (0, 0, 0))
                simpan(nama, m, 220, 210, 110, 150, bayang=0.3, derau=9)
                _pangkas(nama)

def candi_melayu():
    """Candi bata berteras lebar dengan bilik beratap ijuk, terinspirasi Muaro Jambi (atapnya rekaan)."""
    m = Model()
    bata, tua, ijuk = (188, 96, 62), (146, 70, 48), (72, 56, 44)
    acak = random.Random(22)
    bata_kotak(m, -0.95, -0.95, 0, 0.95, 0.95, 0.2, tua, acak)
    bata_kotak(m, -0.78, -0.78, 0.2, 0.78, 0.78, 0.38, bata, acak)
    bata_kotak(m, -0.62, -0.62, 0.38, 0.62, 0.62, 0.52, tua, acak)
    tangga(m, 0.95, 6, 0.5, bata)
    for x in (-0.42, 0.42):
        for y in (-0.42, 0.42):
            m.batang((x, y, 0.52), (x, y, 1.12), 0.05, (104, 66, 40))
    bata_kotak(m, -0.32, -0.32, 0.52, 0.32, 0.32, 1.1, bata, acak)
    m.kotak(0.32, -0.16, 0.52, 0.34, 0.16, 0.96, (176, 168, 150))
    m.kotak(0.32, -0.12, 0.52, 0.346, 0.12, 0.92, (48, 26, 18))
    for r, z, h in ((0.72, 1.1, 0.3), (0.46, 1.36, 0.3), (0.26, 1.62, 0.34)):
        bawah = [(r * math.cos(i * math.pi / 2), r * math.sin(i * math.pi / 2), z) for i in range(4)]
        atas = [(a * 0.34, b * 0.34, z + h) for a, b, _ in bawah]
        for i in range(4):
            j = (i + 1) % 4
            sirap(m, bawah[i], bawah[j], atas[i], atas[j], ijuk, 6, acak, 0.07)
            m.batang(bawah[i], atas[i], 0.018, (236, 188, 70))
    m.kerucut(0, 0, 1.94, 0.08, 0, 0.3, (236, 188, 70), 8)
    for y in (-0.34, 0.34):
        arca(m, 1.0, y, 0.2)
    return m.skala(1.15, 1.15)

def puing(acak, jari, n):
    """Sisa bangunan yang roboh: tanah hangus, pecahan bata, dan balok."""
    m = Model()
    m.kerucut(0, 0, 0, jari, jari * 0.9, 0.03, (96, 80, 62), 14)
    for i in range(n):
        a, r = acak.uniform(0, 6.3), acak.uniform(0, jari * 0.85)
        x, y, u = r * math.cos(a), r * math.sin(a), acak.uniform(0.05, 0.13)
        w = acak.choice([(150, 82, 56), (120, 66, 48), (132, 122, 108)])
        m.kotak(x - u, y - u * 0.7, 0, x + u, y + u * 0.7, u * acak.uniform(0.6, 1.8) * (1 - r / jari * 0.5), w)
    for _ in range(n // 4):
        a, x, y = acak.uniform(0, 6.3), acak.uniform(-0.5, 0.5) * jari, acak.uniform(-0.5, 0.5) * jari
        m.batang((x, y, 0.06), (x + math.cos(a) * jari * 0.6, y + math.sin(a) * jari * 0.6, acak.uniform(0.08, 0.3)),
                 0.035, (58, 40, 28))
    return m


# ---------- petak tanah ----------
N = 64 * R   # sisi tekstur petak
def derau_halus(acak, n, sel):
    k = acak.random((sel, sel))
    return np.array(Image.fromarray((k * 255).astype(np.uint8)).resize((n, n), Image.BICUBIC), np.float32) / 255 - 0.5

MEDAN = {  # nama: (warna dasar, warna bintik, jumlah bintik)
    'laut': ((38, 104, 142), (92, 164, 192), 22), 'sungai': ((62, 140, 168), (140, 202, 208), 30),
    'pantai': ((218, 196, 138), (176, 150, 100), 160), 'dataran': ((106, 150, 62), (150, 186, 82), 260),
    'hutan': ((74, 116, 50), (108, 144, 58), 220), 'gunung': ((120, 112, 84), (150, 140, 112), 200),
}

def tekstur(nama, benih):
    """Tekstur persegi N x N sebelum diputar menjadi belah ketupat."""
    acak = np.random.default_rng(benih)
    dasar, bintik, n = MEDAN[nama]
    a = np.ones((N, N, 3), np.float32) * dasar
    a += derau_halus(acak, N, 6 * R)[..., None] * 16 + acak.normal(0, 3.5, (N, N))[..., None]
    air = nama in ('laut', 'sungai')
    for _ in range(n * R // (1 if not air else 2)):
        x, y = acak.integers(2, N - 6 * R), acak.integers(2, N - 4)
        p, t = (int(acak.integers(3, 7)) * R, R) if air else (int(acak.integers(1, 3)) * R, int(acak.integers(1, 4)) * R)
        f = acak.uniform(0.25, 0.8)
        a[y:y + t, x:x + p] = a[y:y + t, x:x + p] * (1 - f) + np.array(bintik) * f
    return np.clip(a, 0, 255)

# Dataran dan hutan memakai tekstur rumput yang menyambung sepanjang ULANG x ULANG petak.
ULANG = 4
RUMPUT = {'dataran': (1.0, 1.0, 1.0), 'hutan': (0.72, 0.79, 0.8)}   # pengali warna

def rumput(nama, x, y):
    """Potongan tekstur rumput untuk petak (x, y) dalam pola ULANG x ULANG."""
    sisi = 256   # piksel tekstur per petak
    t = Image.open('tools/aset/rumput.jpg').convert('RGB').resize((sisi * ULANG,) * 2, Image.LANCZOS)
    t = np.array(t, np.float32) * RUMPUT[nama]
    def ambil(u, v):
        iu = np.floor((x + u) * sisi).astype(int) % (sisi * ULANG)
        iv = np.floor((y + v) * sisi).astype(int) % (sisi * ULANG)
        return np.clip(t[iv, iu], 0, 255)
    return ambil

def ketupat(ambil, alfa):
    """Belah ketupat petak (dilebihkan 1 piksel dasar agar tanpa celah).

    ambil(u, v) memberi warna, alfa(u, v) keburaman; u = arah +x peta, v = arah +y peta.
    """
    W, H = (UBIN_L + 2) * R, (UBIN_T + 2) * R
    yy, xx = np.mgrid[0:H, 0:W] + 0.5
    u = ((xx - W / 2) / (W / 2) + yy / (H / 2)) / 2
    v = (yy / (H / 2) - (xx - W / 2) / (W / 2)) / 2
    di = (u >= 0) & (u <= 1) & (v >= 0) & (v <= 1)
    r = np.zeros((H, W, 4), np.uint8)
    r[..., :3] = ambil(u, v)
    r[..., 3] = np.where(di, alfa(u, v), 0)
    return Image.fromarray(r, 'RGBA')

def indeks(u, v):
    return np.clip((v * N).astype(int), 0, N - 1), np.clip((u * N).astype(int), 0, N - 1)

def petak():
    for i, nama in enumerate(MEDAN):
        if nama in RUMPUT:
            ragam = [rumput(nama, v % ULANG, v // ULANG) for v in range(ULANG * ULANG)]
        else:
            ragam = [lambda u, v, t=tekstur(nama, i * 10 + k): t[indeks(u, v)] for k in range(3)]
        for k, ambil in enumerate(ragam):
            ketupat(ambil, lambda u, v: 255).save(f'{KELUAR}/petak_{nama}_{k}.webp', lossless=True, quality=100, method=6)
        # tepian: medan ini meluber halus ke petak tetangga dari salah satu dari 4 sisi
        acak = np.random.default_rng(500 + i)
        bergerigi = derau_halus(acak, N, 9 * R) * 16
        rampa = np.arange(64 * R)[None, :].repeat(N, 0) / R   # 0 di sisi -x
        for sisi, jarak in (('xm', rampa), ('xp', 63 - rampa), ('ym', rampa.T), ('yp', 63 - rampa.T)):
            a = np.clip((22 - jarak - bergerigi) / 16, 0, 1) * 255
            ketupat(ragam[0], lambda u, v: a[indeks(u, v)]).save(f'{KELUAR}/tepi_{nama}_{sisi}.webp', lossless=True, quality=100, method=6)


# ---------- tekstur jalan: tanah padat bercampur kerikil dan batu kali ----------
def buat_jalan():
    """Ubin 256x256 yang menyambung sendiri, dipakai sebagai isi garis jalan."""
    n = 256
    acak = np.random.default_rng(907)
    def derau(sel):
        kecil = acak.random((sel, sel)).astype(np.float32)
        ulang = np.tile(kecil, (3, 3))
        besar = Image.fromarray((ulang * 255).astype(np.uint8)).resize((n * 3, n * 3), Image.BICUBIC)
        return np.asarray(besar, np.float32)[n:n * 2, n:n * 2] / 255 - 0.5
    dasar = np.array((164, 132, 90), np.float32)
    nilai = derau(8) * 34 + derau(32) * 26 + derau(128) * 22
    a = np.clip(dasar + nilai[..., None], 0, 255).astype(np.uint8)
    kain = Image.fromarray(a, 'RGB')
    d = ImageDraw.Draw(kain)
    def lonjong(x, y, rx, ry, warna):
        for dx in (-n, 0, n):          # diulang di tepi supaya ubinnya menyambung
            for dy in (-n, 0, n):
                d.ellipse((x + dx - rx, y + dy - ry, x + dx + rx, y + dy + ry), fill=warna)
    # batu kali pipih yang tertanam, lalu kerikil
    for banyak, kecil, besar in ((26, 6, 11), (420, 1, 3)):
        for _ in range(banyak):
            x, y = acak.integers(0, n, 2)
            rx = int(acak.integers(kecil, besar + 1))
            ry = max(1, rx * 2 // 3)
            t = int(acak.integers(-24, 30))
            lonjong(x, y + max(1, ry // 2), rx, ry, (112, 88, 60))
            lonjong(x, y, rx, ry, (162 + t, 148 + t, 122 + t))
            if rx > 4:
                lonjong(x - rx // 4, y - ry // 3, rx // 2, ry // 3, (184 + t, 170 + t, 144 + t))
    kain.save(f'{KELUAR}/jalan.webp', lossless=True, quality=100, method=6)


# ---------- hiasan tanah: rumpun rumput, bunga, kerikil (sudah dalam piksel tajam) ----------
def kanvas_hiasan(lebar, tinggi, lukis):
    s = 3
    im = Image.new('RGBA', (lebar * s, tinggi * s))
    d = ImageDraw.Draw(im)
    lukis(d, lambda *p: [a * s for a in p])
    return im.resize((lebar, tinggi), Image.LANCZOS)

def hiasan():
    for i in range(6):
        acak = random.Random(60 + i)
        def lukis(d, k):
            for x, y in ((acak.uniform(17, 24), acak.uniform(23, 27)), (acak.uniform(29, 37), acak.uniform(30, 34))):
                t = acak.uniform(11, 19)
                d.ellipse(k(x - t * .6, y - t * .15, x + t * .7, y + t * .25), fill=(10, 40, 8, 70))
                for _ in range(acak.randint(6, 9)):
                    dx, tg = acak.uniform(-t * .45, t * .45), t * acak.uniform(.6, 1.1)
                    warna = acak.choice([(70, 140, 38), (104, 168, 48), (146, 190, 66), (52, 112, 32)])
                    d.polygon([tuple(k(x + dx - 2, y)), tuple(k(x + dx + 2, y)), tuple(k(x + dx * 1.8, y - tg))], fill=warna)
        daftar_gambar(f'rumput_{i}', kanvas_hiasan(56, 40, lukis), 28, 28)
    for i, warna in enumerate([(250, 246, 230), (245, 205, 70), (226, 110, 150)]):
        acak = random.Random(70 + i)
        def lukis(d, k):
            for _ in range(acak.randint(3, 5)):
                x, y = acak.uniform(6, 34), acak.uniform(5, 19)
                d.line(k(x, y, x, y + 4), fill=(60, 120, 36), width=4)
                d.ellipse(k(x - 3, y - 2, x + 3, y + 2), fill=warna)
        daftar_gambar(f'bunga_{i}', kanvas_hiasan(40, 26, lukis), 20, 16)
    for i in range(3):
        acak = random.Random(80 + i)
        def lukis(d, k):
            for _ in range(acak.randint(1, 3)):
                x, y, t = acak.uniform(9, 23), acak.uniform(7, 13), acak.uniform(3, 7)
                g = acak.randint(125, 170)
                d.ellipse(k(x - t, y - t * .5, x + t, y + t * .6), fill=(g - 40, g - 45, g - 60))
                d.ellipse(k(x - t * .8, y - t * .6, x + t * .6, y + t * .2), fill=(g, g - 6, g - 20))
        daftar_gambar(f'kerikil_{i}', kanvas_hiasan(32, 20, lukis), 16, 10)


# ---------------------------------------------------------------- peta Nusantara

def nusantara():
    """Lukisan peta layar Nusantara. Garis pantai dan pegunungan dibaca dari Peta.kt."""
    sumber = open('inti/src/main/kotlin/id/aon/inti/Peta.kt').read()
    daftar = lambda nama: sumber.split(f'private val {nama} = listOf(')[1].split('\n        )')[0]
    angka = lambda t: [float(a) for a in re.findall(r'(-?[\d.]+)f', t)]
    pulau = [angka(t) for t in re.findall(r'p\(([^)]*)\)', daftar('PULAU'))]
    gunung = [angka(t) for t in re.findall(r'p\(([^)]*)\)', daftar('PEGUNUNGAN'))]

    lebar, tinggi, sx, sy = 192, 74, 12, 9   # 9/12 = kemiringan kamera
    w, h = lebar * sx, tinggi * sy
    titik = lambda bu, li: ((bu - 94) / 0.25 * sx, (7 - li) / 0.25 * sy)
    rng = np.random.default_rng(7)
    acak = random.Random(7)

    def derau(sel):
        kecil = rng.random((h // sel + 2, w // sel + 2)).astype(np.float32)
        return np.array(Image.fromarray(kecil).resize((w, h), Image.BICUBIC))

    topeng = Image.new('L', (w, h), 0)
    gambar = ImageDraw.Draw(topeng)
    for p in pulau:
        gambar.polygon([titik(p[i], p[i + 1]) for i in range(0, len(p), 2)], fill=255)
    # Garis pantai dibuat berkelok dengan menggeser tiap piksel sedikit.
    yy, xx = np.mgrid[0:h, 0:w]
    gx = np.clip(xx + (derau(22) - 0.5) * 16 + (derau(7) - 0.5) * 6, 0, w - 1).astype(int)
    gy = np.clip(yy + (derau(22) - 0.5) * 16 + (derau(7) - 0.5) * 6, 0, h - 1).astype(int)
    darat = Image.fromarray(np.array(topeng)[gy, gx])
    m = np.array(darat) > 127
    kabur = lambda r: np.array(darat.filter(ImageFilter.GaussianBlur(r)), np.float32)[..., None] / 255

    warna = lambda *c: np.array(c, np.float32)
    laut = warna(24, 78, 116) + (derau(90)[..., None] - 0.5) * 22 + (derau(6)[..., None] - 0.5) * 7
    laut += (warna(52, 138, 158) - laut) * np.clip(kabur(26) * 1.6, 0, 1)
    laut += (warna(104, 184, 182) - laut) * np.clip(kabur(8) * 1.5, 0, 1)
    tanah = warna(98, 142, 68) + (derau(48)[..., None] - 0.5) * 46 + (derau(5)[..., None] - 0.5) * 22
    pasir = kabur(4)
    tanah += (warna(216, 196, 138) - tanah) * np.clip((0.86 - pasir) * 2.6, 0, 1)
    hasil = np.where(m[..., None], tanah, laut)
    buih = m & ~(np.array(darat.filter(ImageFilter.MinFilter(3))) > 127)
    hasil[buih] = (232, 222, 180)
    kanvas = Image.fromarray(np.clip(hasil, 0, 255).astype(np.uint8))
    d = ImageDraw.Draw(kanvas, 'RGBA')

    dalam = np.array(darat.filter(ImageFilter.MinFilter(9))) > 127
    hutan = derau(34)
    pohon = []
    for _ in range(9000):
        x, y = acak.randrange(w), acak.randrange(h)
        if dalam[y, x] and hutan[y, x] > 0.52:
            pohon.append((y, x, acak.uniform(2.2, 4.2)))
    for y, x, r in sorted(pohon):
        d.ellipse((x - r + 2, y - r * 0.4 + 2, x + r + 2, y + r * 0.6 + 2), fill=(20, 40, 20, 90))
        d.ellipse((x - r, y - r, x + r, y + r * 0.6), fill=(46, 98, 52))
        d.ellipse((x - r * 0.7, y - r * 0.9, x + r * 0.2, y - r * 0.1), fill=(74, 128, 62))

    puncak = []
    for g in gunung:
        a, b = titik(g[0], g[1]), titik(g[2], g[3])
        banyak = max(2, int(math.dist(a, b) / 13))
        for i in range(banyak + 1):
            x = a[0] + (b[0] - a[0]) * i / banyak + acak.uniform(-7, 7)
            y = a[1] + (b[1] - a[1]) * i / banyak + acak.uniform(-6, 6)
            puncak.append((y, x, acak.uniform(9, 17)))
    for y, x, r in sorted(puncak):
        if not dalam[min(h - 1, max(0, int(y))), min(w - 1, max(0, int(x)))]:
            continue
        atas, kiri, tengah, kanan = (x, y - r * 1.25), (x - r, y + r * 0.35), (x + r * 0.15, y + r * 0.55), (x + r, y + r * 0.3)
        d.polygon([kiri, (x + r * 1.7, y + r * 0.55), tengah], fill=(20, 40, 24, 80))
        d.polygon([atas, kiri, tengah], fill=(150, 130, 96))
        d.polygon([atas, tengah, kanan], fill=(96, 82, 66))
        d.polygon([atas, (x - r * 0.3, y - r * 0.6), (x, y - r * 0.72), (x + r * 0.28, y - r * 0.68)], fill=(204, 192, 166))
    kanvas.save(f'{KELUAR}/nusantara.webp', lossless=True, quality=100, method=6)


def main():
    os.makedirs(KELUAR, exist_ok=True)
    for kerajaan in PAKAIAN:
        for arah in range(8):
            for fase in range(JALAN + 1):
                m = warga(fase, kerajaan); m.putar(arah * math.pi / 4)
                simpan(f'warga_{kerajaan}_{arah}_{fase}', m, 48, 64, 24, 52, bayang=0.28, derau=4)
    # Animasi kerja dan angkut. Nama Sriwijaya tanpa akhiran; Melayu berakhiran _melayu.
    def pose(nama, kerajaan, arah, **k):
        m = warga(k.pop('fase', 0), kerajaan, **k); m.putar(arah * math.pi / 4)
        simpan(f'{nama}_{arah}', m, 80, 80, 40, 66, bayang=0.28, derau=4)
    for arah in range(8):
        for fase in range(JALAN + 1):
            pose(f'prajurit_{fase}', 'sriwijaya', arah, fase=fase, prajurit=True)
        for fase in range(GERAK):
            pose(f'kerja_tebang_{fase}', 'sriwijaya', arah, fase=fase, aksi='tebang')
        for kerajaan in PAKAIAN:
            k = '' if kerajaan == 'sriwijaya' else f'_{kerajaan}'
            for aksi in KERJA[1:]:
                for fase in range(GERAK):
                    pose(f'kerja_{aksi}{k}_{fase}', kerajaan, arah, fase=fase, aksi=aksi)
            for jenis in MUATAN:
                for fase in range(JALAN + 1):
                    pose(f'bawa_{jenis}{k}_{fase}', kerajaan, arah, fase=fase, bawa=jenis)
                for t in range(3):
                    pose(f'taruh_{jenis}{k}_{t}', kerajaan, arah, bawa=jenis, taruh=t)
    # Penggembala: berjalan membawa tongkat, lalu menghalau di depan pintu.
    for kerajaan in PAKAIAN:
        for arah in range(8):
            for fase in range(JALAN + 1):
                pose(f'gembala_{kerajaan}_{fase}', kerajaan, arah, fase=fase, tongkat=True)
            for t in range(4):
                pose(f'halau_{kerajaan}_{t}', kerajaan, arah, halau=t / 4)
    # Pegawai istana: berjalan membawa catatan lontar atau obor, dan menghunus pedang.
    for kerajaan in PAKAIAN:
        for arah in range(8):
            for fase in range(JALAN + 1):
                pose(f'pegawai_{kerajaan}_{fase}', kerajaan, arah, fase=fase, pegawai=True)
                pose(f'tukang_{kerajaan}_{fase}', kerajaan, arah, fase=fase, pegawai=True, tukang=True)
                pose(f'siaga_{kerajaan}_{fase}', kerajaan, arah, fase=fase, pedang=True, pegawai=True)
                pose(f'obor_pegawai_{kerajaan}_{fase}', kerajaan, arah, fase=fase, obor=True, pegawai=True)
                pose(f'obor_tukang_{kerajaan}_{fase}', kerajaan, arah, fase=fase, obor=True, pegawai=True, tukang=True)
            for t in range(4):
                pose(f'kuras_{kerajaan}_{t}', kerajaan, arah, kuras=t, pegawai=True, tukang=True)
            pose(f'tagih_{kerajaan}', kerajaan, arah, buku=True, pegawai=True)
            for fase in range(GERAK):
                pose(f'gali_{kerajaan}_{fase}', kerajaan, arah, fase=fase, aksi='tambang', pegawai=True, tukang=True)
            for t in range(TEMPUR):
                m = warga(0, kerajaan, pukul=t / TEMPUR, pegawai=True, pedang=True); m.putar(arah * math.pi / 4)
                simpan(f'tindak_{kerajaan}_{t}_{arah}', m, 100, 80, 50, 62, bayang=0.28, derau=4)
    # Peronda berobor, perempuan, dan anak-anak.
    simpan('obor_batu', obor_batu(), 48, 64, 24, 52, bayang=0.14, derau=6)
    simpan('sumur', sumur(), 96, 112, 48, 80, bayang=0.5, derau=6)
    simpan('sumur_kotor', sumur_kotor(), 96, 112, 48, 80, bayang=0.5, derau=9)
    for kerajaan in PAKAIAN:
        for tahap in range(3):
            simpan(f'tugu_{kerajaan}_{tahap}', tugu_alun(kerajaan, tahap), 192, 176, 96, 128, bayang=0.9, derau=6)
    simpan('obor_alun', obor_batu().skala(0.7, 0.62), 48, 64, 24, 52, bayang=0.1, derau=6)
    for tahap in range(3):
        simpan(f'lantai_alun_{tahap}', lantai_alun(tahap), 608, 336, 304, 172, garis=False, derau=6)
        simpan(f'gapura_alun_{tahap}', gapura_alun(tahap), 80, 112, 40, 92, bayang=0.3, derau=5)
        simpan(f'tabuh_alun_{tahap}', tabuh_alun(tahap), 80, 96, 40, 70, bayang=0.4, derau=5)
        for kerajaan in PAKAIAN:
            simpan(f'balai_alun_{kerajaan}_{tahap}', balai_alun(kerajaan, tahap), 144, 144, 72, 104, bayang=0.8, derau=5)
            simpan(f'payung_alun_{kerajaan}_{tahap}', payung_alun(kerajaan, tahap), 96, 128, 48, 104, bayang=0.35, derau=5)
            simpan(f'panji_alun_{kerajaan}_{tahap}', panji_alun(kerajaan, tahap), 80, 128, 34, 108, bayang=0.2, derau=5)
    simpan('beringin_alun', beringin_alun(), 176, 192, 88, 148, bayang=0.9, derau=6)
    def kecil(nama, arah, m):
        m.putar(arah * math.pi / 4)
        simpan(f'{nama}_{arah}', m, 64, 64, 32, 48, bayang=0.22, derau=4)
    for kerajaan in PAKAIAN:
        for arah in range(8):
            for fase in range(JALAN + 1):
                pose(f'ronda_{kerajaan}_{fase}', kerajaan, arah, fase=fase, obor=True)
                kecil(f'perempuan_{kerajaan}_{fase}', arah, perempuan(fase, kerajaan))
                kecil(f'anak_{kerajaan}_{fase}', arah, anak(fase, kerajaan))
                kecil(f'putri_{kerajaan}_{fase}', arah, anak(fase, kerajaan, putri=True))
                kecil(f'air_{kerajaan}_{fase}', arah, perempuan(fase, kerajaan, 'air'))
            for t in range(4):
                kecil(f'cuci_{kerajaan}_{t}', arah, perempuan(0, kerajaan, 'cuci', t))
                kecil(f'sapu_{kerajaan}_{t}', arah, perempuan(0, kerajaan, 'sapu', t))
                kecil(f'timba_{kerajaan}_{t}', arah, perempuan(0, kerajaan, 'timba', t))
                kecil(f'main_{kerajaan}_{t}', arah, anak(0, kerajaan, main=t))
                kecil(f'lompat_{kerajaan}_{t}', arah, anak(0, kerajaan, main=t, putri=True))
            for t in range(len(ISYARAT)):
                kecil(f'isyarat_{kerajaan}_{t}', arah, perempuan(0, kerajaan, 'isyarat', t))
                pose(f'bicara_{kerajaan}_{t}', kerajaan, arah, isyarat=t)
                pose(f'bicara_pegawai_{kerajaan}_{t}', kerajaan, arah, isyarat=t, pegawai=True)
    # Pertempuran, untuk kedua kerajaan.
    def adegan(nama, arah, m):
        m.putar(arah * math.pi / 4)
        simpan(f'{nama}_{arah}', m, 100, 80, 50, 62, bayang=0.28, derau=4)
    for kerajaan in PAKAIAN:
        for arah in range(8):
            for t in range(TEMPUR):
                adegan(f'serang_{kerajaan}_{t}', arah, warga(0, kerajaan, prajurit=True, serang=t / TEMPUR))
                adegan(f'pukul_{kerajaan}_{t}', arah, warga(0, kerajaan, pukul=t / TEMPUR))
            for nama, tentara in (('', False), ('_prajurit', True)):
                for f in range(REBAH):
                    adegan(f'rebah{nama}_{kerajaan}_{f}', arah, jasad(kerajaan, (f + 1) / (REBAH + 1), tentara))
                adegan(f'jasad{nama}_{kerajaan}', arah, jasad(kerajaan, prajurit=tentara))
    for arah in range(8):
        for fase in range(JALAN + 1):
            adegan(f'prajurit_melayu_{fase}', arah, warga(fase, 'melayu', prajurit=True))
        for fase in range(GERAK):
            adegan(f'kerja_tebang_melayu_{fase}', arah, warga(fase, 'melayu', aksi='tebang'))
    simpan('puing', puing(random.Random(50), 1.25, 46), 360, 260, 180, 150)
    simpan('puing_rumah', puing(random.Random(51), 0.8, 24), 260, 200, 130, 115)
    for i in range(5):
        simpan(f'kelapa_{i}', kelapa(random.Random(10 + i)).skala(1.45, 2.5), 260, 380, 130, 340, bayang=0.55, benih=i)
    for i, jenis in enumerate(('rimba', 'rimba', 'rimba', 'peneduh', 'peneduh', 'tinggi', 'tinggi', 'pisang')):
        skala = (1.45, 1.9) if jenis == 'pisang' else (1.7, 2.3)
        simpan(f'pohon_{i}', pohon(random.Random(20 + i), jenis).skala(*skala), 260, 340, 130, 300, bayang=0.75, derau=8, benih=i)
    for i in range(4):
        simpan(f'gunung_{i}', gunung(random.Random(30 + i)), 440, 420, 220, 310, derau=10, benih=i)
        simpan(f'gunung_emas_{i}', gunung(random.Random(30 + i), emas=True), 440, 420, 220, 310, derau=10, benih=i)
    for i in range(3):
        simpan(f'semak_{i}', semak(random.Random(40 + i)).skala(1.1, 1.2), 140, 120, 70, 82, bayang=0.7, benih=4)
    simpan('semak_kosong', semak(random.Random(40), buah=False).skala(0.75, 0.75), 140, 120, 70, 82, bayang=0.5, benih=4)
    simpan('tunas', tunas().skala(1.2, 1.2), 140, 120, 70, 82, bayang=0.4, benih=7)
    simpan('kebun', kebun(), 420, 300, 210, 160, derau=5)
    simpan('sawah', sawah(), 420, 300, 210, 160, derau=5)
    simpan('peternakan', peternakan(), 420, 320, 210, 180, derau=5)
    simpan('teduhan', teduhan(), 360, 300, 180, 170)
    simpan('kebun_kosong', kebun(False), 420, 300, 210, 160, derau=5)
    simpan('sawah_kosong', sawah(False), 420, 300, 210, 160, derau=5)
    simpan('peternakan_kosong', peternakan(False), 420, 320, 210, 180, derau=5)
    simpan('pagar_kx', potongan_pagar('x'), 160, 120, 80, 70)
    simpan('pagar_ky', potongan_pagar('y'), 160, 120, 80, 70)
    simpan('pagar_pintu', potongan_pagar('pintu'), 180, 140, 90, 80)
    simpan('pagar_pintu_tutup', potongan_pagar('tutup'), 180, 140, 90, 80)
    for arah in range(8):
        for f in range(8):
            m = kerbau(jalan=f / 8); m.putar(arah * math.pi / 4)
            simpan(f'kerbau_jalan_{f}_{arah}', m, 150, 130, 75, 90, bayang=0.55, derau=4)
        for f in range(4):
            m = kerbau(makan=f / 4); m.putar(arah * math.pi / 4)
            simpan(f'kerbau_makan_{f}_{arah}', m, 150, 130, 75, 90, bayang=0.55, derau=4)
    simpan('kandang_ayam', kandang_ayam(), 420, 300, 210, 160, derau=5)
    simpan('kandang_domba', kandang_domba(), 420, 300, 210, 160, derau=5)
    simpan('kandang_ayam_kosong', kandang_ayam(False), 420, 300, 210, 160, derau=5)
    simpan('kandang_domba_kosong', kandang_domba(False), 420, 300, 210, 160, derau=5)
    simpan('rumah_unggas', rumah_unggas(), 360, 300, 180, 170)
    simpan('teduh_domba', teduh_domba(), 360, 300, 180, 170)
    for arah in range(8):
        for f in range(4):
            for nama, buat, w, h, ax, ay in (('ayam', ayam, 70, 70, 35, 52), ('domba', domba, 100, 90, 50, 65)):
                for gerak, argumen in (('jalan', {'jalan': f / 4}), ('makan', {'makan': f / 4})):
                    m = buat(**argumen); m.putar(arah * math.pi / 4)
                    simpan(f'{nama}_{gerak}_{f}_{arah}', m, w, h, ax, ay, bayang=0.55 if nama == 'domba' else 0.4, derau=4)
    for i in range(3):
        simpan(f'fondasi_{i}', fondasi(i), 340, 300, 170, 200, derau=5)
        simpan(f'lahan_{i}', lahan(i), 420, 300, 210, 160, derau=5)
        simpan(f'fondasi_kecil_{i}', fondasi_kecil(i), 300, 260, 150, 170, derau=5)
    for i in range(3):
        simpan(f'emas_{i}', bongkah(random.Random(41 + i * 7), (128, 108, 82), (255, 208, 52)).skala(1.15, 1.25), 140, 120, 70, 82, bayang=0.8, benih=5)
        simpan(f'batu_{i}', bongkah(random.Random(42 + i * 7), (156, 158, 162)).skala(1.15, 1.25), 140, 120, 70, 82, bayang=0.8, benih=6)
    simpan('rumah_sriwijaya_0', rumah_sriwijaya((150, 92, 50)), 300, 290, 142, 215, bayang=1.7)
    simpan('rumah_sriwijaya_1', rumah_sriwijaya((172, 66, 48)), 300, 290, 142, 215, bayang=1.7)
    simpan('rumah_melayu_0', rumah_melayu((72, 58, 46)), 320, 290, 152, 215, bayang=1.7)
    simpan('rumah_melayu_1', rumah_melayu((118, 92, 56)), 320, 290, 152, 215, bayang=1.7)
    simpan('lumbung', lumbung(), 320, 290, 152, 210, bayang=1.7)
    hias_pasar()
    simpan('barak', barak(), 360, 320, 170, 225, bayang=2.0)
    simpan('lumbung_melayu', lumbung('melayu'), 320, 290, 152, 210, bayang=1.7)
    simpan('barak_melayu', barak('melayu'), 360, 320, 170, 225, bayang=2.0)
    simpan('candi_sriwijaya', candi_sriwijaya(), 360, 420, 180, 320, bayang=2.5)
    simpan('candi_melayu', candi_melayu(), 360, 420, 180, 320, bayang=2.5)
    for kerajaan in ('sriwijaya', 'melayu'):
        for tahap in range(3):
            simpan(f'istana_{kerajaan}_{tahap}', istana(kerajaan, tahap), 440, 420, 220, 290, bayang=2.3)
    for arah in range(8):
        simpan(f'jembatan_{arah}', jembatan(arah), 112, 96, 56, 48, garis=False, derau=5)
    for a in range(8):
        for b in range(a + 1, 8):
            simpan(f'jembatan_{a}_{b}', jembatan_lengkung(a, b), 144, 112, 72, 56, garis=False, derau=5)
    # Tiga kelompok ini menulis berkasnya sendiri, jadi dipilih menurut namanya.
    if not PILIH or any(p.startswith(('petak', 'tepi')) for p in PILIH): petak()
    hiasan()
    if dipilih('nusantara'): nusantara()
    if dipilih('jalan'): buat_jalan()
    berkas = f'{KELUAR}/jangkar.txt'
    baris = jangkar
    if PILIH:   # hanya baris yang dibuat ulang yang diganti
        lama = {b.split()[0]: b for b in open(berkas).read().splitlines() if b}
        lama.update({b.split()[0]: b for b in jangkar})
        baris = list(lama.values())
        print(f'{len(jangkar)} sprite dibuat ulang')
    open(berkas, 'w').write('\n'.join(baris) + '\n')


if __name__ == '__main__':
    PILIH.extend(sys.argv[1:])
    main()
