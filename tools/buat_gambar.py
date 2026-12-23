#!/usr/bin/env python3
"""Membuat semua sprite isometrik game (karya sendiri, kecuali dasar rumput di tools/aset).

Model 3D sederhana dirender dengan proyeksi isometrik 2:1.
Jalankan dari akar repositori: python3 tools/buat_gambar.py
"""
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

def daftar_gambar(nama, gambar, ax, ay):
    """Jangkar dan ukuran dicatat supaya game bisa menata sprite sebelum berkasnya dimuat."""
    gambar.save(f'{KELUAR}/{nama}.png', optimize=True)
    jangkar.append(f'{nama} {ax} {ay} {gambar.width} {gambar.height}')

def simpan(nama, model, lebar, tinggi, ax, ay, **k):
    daftar_gambar(nama, render(model, lebar, tinggi, ax, ay, **k), ax * R, ay * R)


# ---------- warga: menghadap +x, lalu diputar ke 8 arah ----------
PAKAIAN = {
    # kain bawah, selempang, sabuk, ikat kepala
    'sriwijaya': ((150, 34, 52), (236, 188, 70), (236, 188, 70), (190, 40, 46)),
    'melayu': ((36, 104, 92), (232, 224, 204), (206, 206, 214), (240, 236, 224)),
}

# Warna muatan yang dipikul, menurut jenis sumber daya.
MUATAN = ('kayu', 'makanan', 'emas', 'batu')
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

def warga(fase, kerajaan, bawa=None, aksi=None, taruh=None, prajurit=False, serang=None, pukul=None):
    """fase 0 = diam, 1..8 = melangkah. aksi = pekerjaan (fase 0..7); taruh = 0..2 saat menaruh.
    serang/pukul = saat (0..1) dalam satu tusukan tombak / ayunan kapak."""
    m = Model()
    kulit, hitam, emas = (188, 128, 88), (30, 22, 18), (236, 188, 70)
    kain, selempang, sabuk, ikat = PAKAIAN[kerajaan]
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
    for sisi, a in ((-0.045, ayun - kuda), (0.045, -ayun + kuda)):
        m.batang((0, sisi, 0.17 + naik), (a, sisi, 0.015), 0.03, kulit)
        m.kotak(a - 0.02, sisi - 0.028, 0, a + 0.05, sisi + 0.028, 0.025, hitam)
    pinggang = len(m.tri)
    if kerajaan == 'sriwijaya':
        m.kerucut(0, 0, 0.11 + naik, 0.1, 0.076, 0.12, kain, 10)        # kain selutut berbenang emas
        m.kerucut(0, 0, 0.13 + naik, 0.1, 0.097, 0.018, emas, 10)
    else:
        m.kerucut(0, 0, 0.08 + naik, 0.096, 0.076, 0.15, kain, 10)      # kain panjang
        m.kerucut(0, 0, 0.1 + naik, 0.096, 0.093, 0.016, selempang, 10)
    m.kerucut(0, 0, 0.215 + naik, 0.075, 0.088, 0.12, kulit, 10)        # badan bertelanjang dada
    m.kerucut(0, 0, 0.215 + naik, 0.08, 0.08, 0.028, sabuk, 10)
    m.batang((0.082, -0.06, 0.32 + naik), (0.08, 0.06, 0.23 + naik), 0.022, selempang)
    m.batang((-0.082, -0.06, 0.32 + naik), (-0.08, 0.06, 0.23 + naik), 0.022, selempang)
    if kerajaan == 'sriwijaya':
        m.kerucut(0, 0, 0.318 + naik, 0.078, 0.052, 0.022, emas, 12)    # kalung emas lebar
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
        elif taruh is not None:
            ujung = (0.19, sisi * 0.6, 0.24)
        elif bawa:
            ujung = (0.01, sisi * 0.9, (0.45 if bawa == 'kayu' else 0.5) + naik)
        else:
            ujung = (a, sisi, 0.18 + naik)
        m.batang((0, sisi * 0.85, 0.31 + naik), ujung, 0.024, kulit)
    m.bola(0, 0, 0.395 + naik, 0.064, 0.064, 0.064, kulit)
    m.bola(-0.012, 0, 0.415 + naik, 0.07, 0.07, 0.052, hitam)
    if kerajaan == 'sriwijaya':                                         # ikat kepala runcing
        m.kerucut(0, 0, 0.415 + naik, 0.071, 0.069, 0.026, ikat, 12)
        m.segitiga((0.02, -0.06, 0.44 + naik), (0.02, 0.06, 0.44 + naik), (-0.03, 0, 0.53 + naik), ikat)
        m.kerucut(0, 0, 0.415 + naik, 0.074, 0.074, 0.008, emas, 12)
    else:                                                               # destar putih berbuntut
        m.kerucut(0, 0, 0.41 + naik, 0.074, 0.06, 0.05, ikat, 12)
        m.batang((-0.06, 0, 0.43 + naik), (-0.1, 0.02, 0.33 + naik), 0.018, ikat)
    if hantam:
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
        m.kotak(0.07 + ayun * 0.5, 0.11, 0.2, 0.085 + ayun * 0.5, 0.155, 0.26, hias)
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
    return m


REBAH = 3   # bingkai jatuh sebelum terbaring

def jasad(kerajaan, rebah=1.0):
    """Unit yang gugur: jatuh ke belakang (rebah 0..1) sampai terbaring telentang."""
    m = warga(0, kerajaan)
    c, s = math.cos(rebah * math.pi / 2), math.sin(rebah * math.pi / 2)
    m.tri = [(np.stack([p[:, 0] * c - p[:, 2] * s + 0.22 * rebah, p[:, 1],
                        p[:, 0] * s * 0.6 + p[:, 2] * c + 0.05 * rebah], 1), w) for p, w in m.tri]
    return m


# ---------- alam ----------
def daun_palem(m, pucuk, arah, panjang, w):
    c, s = math.cos(arah), math.sin(arah)
    lalu = None
    for i in range(7):
        t = i / 6
        r = panjang * t
        z = pucuk[2] + 0.22 * math.sin(t * math.pi * 0.8) - 0.16 * t * t
        l = 0.085 * math.sin(math.pi * (0.12 + 0.86 * t))
        kiri = (pucuk[0] + c * r - s * l, pucuk[1] + s * r + c * l, z - 0.03)
        tengah = (pucuk[0] + c * r, pucuk[1] + s * r, z)
        kanan = (pucuk[0] + c * r + s * l, pucuk[1] + s * r - c * l, z - 0.03)
        if lalu:
            m.segiempat(lalu[0], lalu[1], tengah, kiri, w)
            m.segiempat(lalu[1], lalu[2], kanan, tengah, tuple(int(v * 0.85) for v in w))
        lalu = (kiri, tengah, kanan)

def kelapa(acak):
    m = Model()
    miring = (acak.uniform(-0.18, 0.18), acak.uniform(-0.18, 0.18))
    t = acak.uniform(0.95, 1.2)
    for i in range(8):
        a, b = i / 8, (i + 1) / 8
        m.kerucut(miring[0] * a * a, miring[1] * a * a, t * a, 0.055 - 0.022 * a, 0.047 - 0.022 * a, t / 8,
                  (142, 108, 70) if i % 2 else (122, 92, 60), 8, (miring[0] * (b * b - a * a), miring[1] * (b * b - a * a)))
    pucuk = (miring[0], miring[1], t)
    for k in range(8):
        daun_palem(m, pucuk, k * math.pi / 4 + acak.uniform(-0.25, 0.25), acak.uniform(0.42, 0.55),
                   acak.choice([(62, 142, 52), (84, 160, 56), (48, 122, 50)]))
    for dx, dy in ((0.05, 0.03), (-0.01, 0.06), (0.06, -0.03)):
        m.bola(pucuk[0] + dx, pucuk[1] + dy, t - 0.05, 0.04, 0.04, 0.045, (128, 140, 50), 8, 5)
    return m

def pohon(acak):
    m = Model()
    t = acak.uniform(0.35, 0.5)
    m.kerucut(0, 0, 0, 0.09, 0.045, t + 0.15, (102, 72, 46), 8)
    hijau = acak.choice([(46, 112, 46), (58, 124, 42), (36, 98, 52)])
    for _ in range(9):
        a, r = acak.uniform(0, 6.3), acak.uniform(0, 0.24)
        z = t + acak.uniform(0.1, 0.5) - r * 0.4
        u = acak.uniform(0.13, 0.21)
        f = acak.uniform(0.85, 1.2)
        m.bola(r * math.cos(a), r * math.sin(a), z, u, u, u * 0.85, tuple(int(min(255, v * f)) for v in hijau), 9, 6)
    return m

def gunung(acak, emas=False):
    m = Model()
    n = 11
    cincin = []
    for r, z in ((0.74, 0.0), (0.52, 0.28), (0.3, 0.6), (0.13, 0.95)):
        cincin.append([((r * acak.uniform(0.78, 1.2)) * math.cos(2 * math.pi * i / n),
                        (r * acak.uniform(0.78, 1.2)) * math.sin(2 * math.pi * i / n),
                        max(0, z + acak.uniform(-0.07, 0.07) * (z > 0))) for i in range(n)])
    warna = [(92, 110, 66), (112, 98, 78), (134, 120, 102)]
    for k in range(3):
        for i in range(n):
            j = (i + 1) % n
            m.segitiga(cincin[k][i], cincin[k][j], cincin[k + 1][j], warna[k])
            m.segitiga(cincin[k][i], cincin[k + 1][j], cincin[k + 1][i], warna[k])
    puncak = (acak.uniform(-0.05, 0.05), acak.uniform(-0.05, 0.05), acak.uniform(1.08, 1.25))
    for i in range(n):
        m.segitiga(cincin[3][i], cincin[3][(i + 1) % n], puncak, (168, 156, 140))
    if emas:
        # urat emas di lereng yang menghadap kamera (+x, +y)
        for _ in range(34):
            a, t = acak.uniform(-0.6, 2.2), acak.uniform(0.08, 0.7)
            r = np.interp(t, (0, 0.28, 0.6, 0.95), (0.74, 0.52, 0.3, 0.13)) * 1.02
            u = acak.uniform(0.025, 0.045)
            m.bola(r * math.cos(a), r * math.sin(a), t, u, u, u, (255, 206, 40), 5, 3)
    return m.skala(2.1, 2.3)


# ---------- endapan sumber daya ----------
def semak(acak, buah=True):
    """Semak buah berbuah merah; tanpa buah = baru saja dipetik."""
    m = Model()
    for x, y, r in ((0, 0, 0.24), (-0.2, 0.08, 0.17), (0.18, -0.1, 0.18), (0.06, 0.2, 0.16), (-0.08, -0.18, 0.15)):
        m.bola(x, y, r * 0.75, r, r, r * 0.85, (52, 116, 48), 9, 6)
    for _ in range(26 if buah else 0):
        a, r = acak.uniform(0, 6.3), acak.uniform(0.08, 0.3)
        m.bola(r * math.cos(a), r * math.sin(a), acak.uniform(0.2, 0.4) - r * 0.3, 0.032, 0.032, 0.032, (206, 40, 52), 6, 4)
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

def pagar(m, r, z=0.24, celah=None):
    """Pagar kayu keliling berjari r; sisi depan (+x) diberi pintu."""
    kayu = (132, 94, 56)
    titik = [-r + i * r / 3 for i in range(7)]
    for t in titik:
        for x, y in ((t, -r), (t, r), (-r, t), (r, t)):
            if not (x == r and abs(y) < r / 3):
                m.batang((x, y, 0), (x, y, z), 0.028, kayu)
    for a, b in (((-r, -r), (r, -r)), ((-r, r), (r, r)), ((-r, -r), (-r, r)),
                 ((r, -r), (r, -r / 3)), ((r, r / 3), (r, r))):
        m.batang((*a, z * 0.75), (*b, z * 0.75), 0.016, kayu)

def kebun(isi=True):
    """Bedengan sayur berpagar (3 x 3 petak); isi=False: sudah dipanen habis."""
    acak = random.Random(60)
    m = Model()
    m.kotak(-1.3, -1.3, 0, 1.3, 1.3, 0.03, (150, 114, 76))
    for i, y in enumerate((-0.85, -0.28, 0.28, 0.85)):
        m.kotak(-1.05, y - 0.17, 0.03, 1.05, y + 0.17, 0.11, (112, 78, 50))
        for k in range(7 if isi else 0):
            x = -0.9 + k * 0.3 + acak.uniform(-0.04, 0.04)
            if i % 2 == 0:     # sayur daun
                m.bola(x, y, 0.17, 0.12, 0.12, 0.09, (86, 158, 58), 8, 5)
                m.bola(x, y, 0.23, 0.07, 0.07, 0.06, (142, 196, 78), 7, 4)
            else:              # terung dan cabai
                m.bola(x, y, 0.19, 0.1, 0.1, 0.12, (52, 118, 50), 8, 5)
                m.bola(x + 0.08, y + 0.06, 0.18, 0.04, 0.04, 0.055,
                       (206, 46, 40) if i == 1 else (124, 62, 140), 6, 4)
    pagar(m, 1.25)
    return m

def sawah(isi=True):
    """Petak padi berair dengan pematang (3 x 3 petak); isi=False: sudah dituai."""
    acak = random.Random(61)
    m = Model()
    m.kotak(-1.35, -1.35, 0, 1.35, 1.35, 0.03, (132, 104, 68))
    for x0, x1 in ((-1.25, -0.06), (0.06, 1.25)):
        for y0, y1 in ((-1.25, -0.06), (0.06, 1.25)):
            m.kotak(x0, y0, 0.03, x1, y1, 0.045, (96, 146, 160))
            warna = (214, 188, 76) if x0 < 0 and y0 < 0 else (112, 176, 60)
            for i in range(5 if isi else 0):
                for k in range(5):
                    x = x0 + 0.14 + i * 0.23 + acak.uniform(-0.03, 0.03)
                    y = y0 + 0.14 + k * 0.23 + acak.uniform(-0.03, 0.03)
                    m.kerucut(x, y, 0.045, 0.07, 0.0, acak.uniform(0.17, 0.25), warna, 6)
    for a in (-1.3, 0.0, 1.3):
        m.batang((a, -1.3, 0.05), (a, 1.3, 0.05), 0.055, (150, 118, 78))
        m.batang((-1.3, a, 0.05), (1.3, a, 0.05), 0.055, (150, 118, 78))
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
    """Kandang berpagar dengan teduhan, kerbau, dan ayam; isi=False: kandang kosong."""
    m = Model()
    m.kotak(-1.3, -1.3, 0, 1.3, 1.3, 0.03, (166, 134, 88))
    if isi:
      m.bola(-0.7, -0.8, 0.14, 0.26, 0.2, 0.15, (206, 176, 84), 9, 6)   # jerami
    for x, y, arah in ((0.35, -0.35, 1), (-0.35, 0.5, -1)) if isi else ():
        kulit, gelap = (108, 100, 104), (58, 52, 56)
        for dx in (-0.2, 0.2):
            for dy in (-0.1, 0.1):
                m.batang((x + dx, y + dy, 0), (x + dx, y + dy, 0.24), 0.045, gelap)
        m.bola(x, y, 0.36, 0.34, 0.2, 0.19, kulit, 10, 7)
        m.bola(x + 0.36 * arah, y, 0.45, 0.15, 0.13, 0.13, kulit, 9, 6)
        for sisi in (-1, 1):   # tanduk
            m.batang((x + 0.36 * arah, y + 0.1 * sisi, 0.54), (x + 0.3 * arah, y + 0.3 * sisi, 0.6), 0.022, (226, 214, 184))
    for x, y in ((0.75, 0.55), (0.55, 0.85), (0.95, 0.2)) if isi else ():   # ayam
        m.bola(x, y, 0.1, 0.09, 0.07, 0.07, (236, 230, 214), 8, 5)
        m.bola(x + 0.08, y, 0.17, 0.045, 0.045, 0.045, (236, 230, 214), 7, 4)
        m.bola(x + 0.08, y, 0.22, 0.02, 0.02, 0.025, (200, 46, 40), 5, 3)
    pagar(m, 1.25, 0.34)
    return m

def bongkah(acak, batu, kilau=None):
    """Tumpukan batu; kilau = warna butir bijih di atasnya."""
    m = Model()
    for x, y, r in ((0, 0, 0.24), (-0.22, 0.12, 0.16), (0.2, -0.14, 0.17), (0.12, 0.22, 0.13)):
        f = acak.uniform(0.85, 1.12)
        m.bola(x, y, r * 0.4, r, r * acak.uniform(0.8, 1.1), r * 0.9, tuple(int(min(255, v * f)) for v in batu), 6, 4)
        if kilau:
            for _ in range(5):
                a, j = acak.uniform(0, 6.3), acak.uniform(0, r * 0.8)
                m.bola(x + j * math.cos(a), y + j * math.sin(a), r * 1.2 - j * 0.45, 0.045, 0.045, 0.045, kilau, 5, 3)
    return m


# ---------- bangunan ----------
def atap_pelana(m, x0, y0, x1, y1, z, tinggi, w, lebih=0.14):
    ym = (y0 + y1) / 2
    ujung0, ujung1 = (x0 - lebih, ym, z + tinggi * 1.25), (x1 + lebih, ym, z + tinggi * 1.25)
    tengah = ((x0 + x1) / 2, ym, z + tinggi * 0.8)
    for y in (y0 - 0.08, y1 + 0.08):
        a, b = (x0 - 0.05, y, z), (x1 + 0.05, y, z)
        m.segiempat(a, ((x0 + x1) / 2, y, z), tengah, ujung0, w)
        m.segiempat(((x0 + x1) / 2, y, z), b, ujung1, tengah, tuple(int(v * 0.9) for v in w))
    for x, u in ((x0, ujung0), (x1, ujung1)):
        m.segitiga((x, y0, z), (x, y1, z), u, (132, 90, 52))
    for a, b in ((ujung0, tengah), (tengah, ujung1)):
        m.batang(a, b, 0.025, (236, 188, 70))

def panggung(m, dinding):
    kayu_gelap = (92, 62, 38)
    for x in (-0.55, 0.0, 0.55):
        for y in (-0.32, 0.32):
            m.batang((x, y, 0), (x, y, 0.34), 0.045, kayu_gelap)
    m.kotak(-0.66, -0.42, 0.32, 0.66, 0.42, 0.38, kayu_gelap)
    m.kotak(-0.58, -0.36, 0.38, 0.58, 0.36, 0.8, dinding)
    for x in (-0.3, 0.02, 0.34):
        m.kotak(x - 0.07, 0.355, 0.5, x + 0.07, 0.372, 0.7, (52, 34, 22))
    m.kotak(0.575, -0.1, 0.38, 0.595, 0.1, 0.72, (52, 34, 22))
    for i in range(4):
        m.kotak(0.66 + i * 0.07, -0.13, 0.3 - i * 0.085, 0.74 + i * 0.07, 0.13, 0.34 - i * 0.085, kayu_gelap)

def rumah_sriwijaya(atap):
    """Rumah panggung beratap bertingkat (gaya limas) berhias emas."""
    m = Model()
    panggung(m, (150, 66, 46))
    emas = (236, 188, 70)
    m.kotak(-0.6, -0.375, 0.74, 0.6, 0.375, 0.8, emas)
    def limas(x, y, z, xa, ya, za, w):
        bawah = [(-x, -y, z), (x, -y, z), (x, y, z), (-x, y, z)]
        atas = [(-xa, -ya, za), (xa, -ya, za), (xa, ya, za), (-xa, ya, za)]
        for i in range(4):
            j = (i + 1) % 4
            m.segiempat(bawah[i], bawah[j], atas[j], atas[i], w)
            m.batang(bawah[i], atas[i], 0.018, emas)
    limas(0.78, 0.55, 0.8, 0.5, 0.3, 1.0, atap)
    limas(0.5, 0.3, 1.0, 0.3, 0.01, 1.35, tuple(int(v * 0.9) for v in atap))
    m.batang((-0.3, 0, 1.35), (0.3, 0, 1.35), 0.03, emas)
    for x in (-0.3, 0.3):
        m.kerucut(x, 0, 1.35, 0.045, 0, 0.18, emas, 6)
    return m.skala(1.1, 1.15)

def rumah_melayu(atap):
    """Rumah panggung beratap lengkung seperti perahu dengan silang di ujung."""
    m = Model()
    panggung(m, (164, 122, 74))
    n = 8
    def bubung(i):
        t = i / n * 2 - 1
        return (t * 0.82, 0, 1.14 + 0.32 * t * t)
    for i in range(n):
        a, b = bubung(i), bubung(i + 1)
        for y, f in ((-0.52, 1.0), (0.52, 0.88)):
            m.segiempat((a[0] * 0.92, y, 0.78), (b[0] * 0.92, y, 0.78), b, a, tuple(int(v * f * (1 if i % 2 else 0.9)) for v in atap))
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
            m.batang((x, y, 0), (x, y, 0.42), 0.06, (92, 62, 38))
            m.kerucut(x, y, 0.34, 0.12, 0.12, 0.04, (150, 110, 70), 8)  # penahan tikus
    m.kotak(-0.55, -0.48, 0.42, 0.55, 0.48, 0.5, (92, 62, 38))
    m.kotak(-0.45, -0.4, 0.5, 0.45, 0.4, 0.95, (164, 122, 74) if melayu else (206, 170, 96))
    m.kotak(0.44, -0.14, 0.55, 0.465, 0.14, 0.85, (52, 34, 22))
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
    m.kotak(-0.95, -0.75, 0, 0.95, 0.75, 0.1, (178, 128, 88))
    m.kotak(-0.8, -0.6, 0.1, 0.8, 0.25, 0.7, (164, 122, 74) if melayu else (136, 70, 46))
    m.kotak(0.79, -0.32, 0.1, 0.815, -0.04, 0.55, (52, 34, 22))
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

def fondasi():
    """Tanah galian, tiang, dan bahan: bangunan yang belum selesai (3 x 3 petak)."""
    m = Model()
    m.kotak(-1.2, -1.2, 0, 1.2, 1.2, 0.04, (150, 116, 80))
    kayu = (168, 120, 72)
    for x in (-0.9, 0.9):
        for y in (-0.9, 0.9):
            m.batang((x, y, 0), (x, y, 0.75), 0.05, kayu)
    for a, b in (((-0.9, -0.9), (0.9, -0.9)), ((-0.9, -0.9), (-0.9, 0.9)), ((0.9, -0.9), (0.9, 0.9))):
        m.batang((*a, 0.65), (*b, 0.65), 0.03, kayu)
    for i, y in enumerate((-0.25, -0.05, 0.15)):
        m.batang((-0.45, y, 0.09), (0.45, y + 0.05, 0.09), 0.055, (150, 100, 58))
    m.kotak(0.3, 0.45, 0.04, 0.65, 0.75, 0.22, (170, 90, 62))
    return m

def candi_sriwijaya():
    """Stupa bata tinggi dan ramping, terinspirasi Stupa Mahligai di Muara Takus."""
    m = Model()
    bata, muda, emas = (176, 88, 56), (206, 150, 104), (236, 188, 70)
    m.kotak(-0.88, -0.88, 0, 0.88, 0.88, 0.16, muda)
    m.kotak(-0.64, -0.64, 0.16, 0.64, 0.64, 0.34, bata)
    tangga(m, 0.88, 4, 0.16, muda)
    m.kerucut(0, 0, 0.34, 0.54, 0.46, 0.22, bata, 12)
    m.kerucut(0, 0, 0.56, 0.52, 0.52, 0.07, muda, 16)
    m.kerucut(0, 0, 0.63, 0.34, 0.29, 0.62, bata, 16)
    m.kerucut(0, 0, 1.25, 0.42, 0.42, 0.08, muda, 16)
    m.bola(0, 0, 1.43, 0.31, 0.31, 0.23, bata, 14, 8)
    m.kotak(-0.15, -0.15, 1.58, 0.15, 0.15, 1.72, muda)
    m.kerucut(0, 0, 1.72, 0.13, 0.02, 0.6, emas, 10)
    for i in range(4):
        m.kerucut(0, 0, 1.82 + i * 0.1, 0.14 - i * 0.025, 0.14 - i * 0.025, 0.025, emas, 10)
    for x in (-0.76, 0.76):
        for y in (-0.76, 0.76):
            m.kerucut(x, y, 0.16, 0.1, 0.02, 0.3, bata, 8)
    return m.skala(1.15, 1.15)

def candi_melayu():
    """Candi bata berteras lebar dengan bilik beratap ijuk, terinspirasi Muaro Jambi (atapnya rekaan)."""
    m = Model()
    bata, tua, ijuk = (188, 96, 62), (146, 70, 48), (64, 50, 40)
    m.kotak(-0.95, -0.95, 0, 0.95, 0.95, 0.2, tua)
    m.kotak(-0.78, -0.78, 0.2, 0.78, 0.78, 0.38, bata)
    m.kotak(-0.62, -0.62, 0.38, 0.62, 0.62, 0.52, tua)
    tangga(m, 0.95, 6, 0.5, bata)
    for x in (-0.42, 0.42):
        for y in (-0.42, 0.42):
            m.batang((x, y, 0.52), (x, y, 1.12), 0.05, (104, 66, 40))
    m.kotak(-0.32, -0.32, 0.52, 0.32, 0.32, 1.1, bata)
    m.kotak(0.31, -0.12, 0.52, 0.335, 0.12, 0.92, (48, 26, 18))
    for r, z, h in ((0.72, 1.1, 0.3), (0.46, 1.36, 0.3), (0.26, 1.62, 0.34)):
        m.kerucut(0, 0, z, r, r * 0.34, h, ijuk, 4)
    m.kerucut(0, 0, 1.94, 0.08, 0, 0.3, (236, 188, 70), 8)
    for y in (-0.34, 0.34):
        m.bola(1.0, y, 0.3, 0.11, 0.09, 0.12, (196, 176, 148), 8, 5)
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
            ketupat(ambil, lambda u, v: 255).save(f'{KELUAR}/petak_{nama}_{k}.png', optimize=True)
        # tepian: medan ini meluber halus ke petak tetangga dari salah satu dari 4 sisi
        acak = np.random.default_rng(500 + i)
        bergerigi = derau_halus(acak, N, 9 * R) * 16
        rampa = np.arange(64 * R)[None, :].repeat(N, 0) / R   # 0 di sisi -x
        for sisi, jarak in (('xm', rampa), ('xp', 63 - rampa), ('ym', rampa.T), ('yp', 63 - rampa.T)):
            a = np.clip((22 - jarak - bergerigi) / 16, 0, 1) * 255
            ketupat(ragam[0], lambda u, v: a[indeks(u, v)]).save(f'{KELUAR}/tepi_{nama}_{sisi}.png', optimize=True)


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
    kanvas.save(f'{KELUAR}/nusantara.png', optimize=True)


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
    # Pertempuran, untuk kedua kerajaan.
    def adegan(nama, arah, m):
        m.putar(arah * math.pi / 4)
        simpan(f'{nama}_{arah}', m, 100, 80, 50, 62, bayang=0.28, derau=4)
    for kerajaan in PAKAIAN:
        for arah in range(8):
            for t in range(TEMPUR):
                adegan(f'serang_{kerajaan}_{t}', arah, warga(0, kerajaan, prajurit=True, serang=t / TEMPUR))
                adegan(f'pukul_{kerajaan}_{t}', arah, warga(0, kerajaan, pukul=t / TEMPUR))
            for f in range(REBAH):
                adegan(f'rebah_{kerajaan}_{f}', arah, jasad(kerajaan, (f + 1) / (REBAH + 1)))
            adegan(f'jasad_{kerajaan}', arah, jasad(kerajaan))
    for arah in range(8):
        for fase in range(JALAN + 1):
            adegan(f'prajurit_melayu_{fase}', arah, warga(fase, 'melayu', prajurit=True))
        for fase in range(GERAK):
            adegan(f'kerja_tebang_melayu_{fase}', arah, warga(fase, 'melayu', aksi='tebang'))
    simpan('puing', puing(random.Random(50), 1.25, 46), 360, 260, 180, 150)
    simpan('puing_rumah', puing(random.Random(51), 0.8, 24), 260, 200, 130, 115)
    for i in range(3):
        simpan(f'kelapa_{i}', kelapa(random.Random(10 + i)).skala(1.45, 2.5), 240, 360, 120, 325, bayang=0.55, benih=i)
        simpan(f'pohon_{i}', pohon(random.Random(20 + i)).skala(1.8, 2.4), 240, 300, 120, 262, bayang=0.75, derau=11, benih=i)
        simpan(f'gunung_{i}', gunung(random.Random(30 + i)), 440, 400, 220, 290, derau=10, benih=i)
        simpan(f'gunung_emas_{i}', gunung(random.Random(30 + i), emas=True), 440, 400, 220, 290, derau=10, benih=i)
    simpan('semak', semak(random.Random(40)).skala(1.1, 1.2), 140, 120, 70, 82, bayang=0.7, benih=4)
    simpan('semak_kosong', semak(random.Random(40), buah=False).skala(0.75, 0.75), 140, 120, 70, 82, bayang=0.5, benih=4)
    simpan('tunas', tunas().skala(1.2, 1.2), 140, 120, 70, 82, bayang=0.4, benih=7)
    simpan('kebun', kebun(), 360, 260, 180, 130)
    simpan('sawah', sawah(), 360, 260, 180, 130)
    simpan('peternakan', peternakan(), 360, 300, 180, 170, bayang=0.6)
    simpan('teduhan', teduhan(), 360, 300, 180, 170)
    simpan('kebun_kosong', kebun(False), 360, 260, 180, 130)
    simpan('sawah_kosong', sawah(False), 360, 260, 180, 130)
    simpan('peternakan_kosong', peternakan(False), 360, 300, 180, 170, bayang=0.6)
    simpan('emas', bongkah(random.Random(41), (128, 108, 82), (255, 208, 52)).skala(1.15, 1.25), 140, 120, 70, 82, bayang=0.8, benih=5)
    simpan('batu', bongkah(random.Random(42), (156, 158, 162)).skala(1.15, 1.25), 140, 120, 70, 82, bayang=0.8, benih=6)
    simpan('rumah_sriwijaya_0', rumah_sriwijaya((150, 92, 50)), 300, 290, 142, 215, bayang=1.7)
    simpan('rumah_sriwijaya_1', rumah_sriwijaya((172, 66, 48)), 300, 290, 142, 215, bayang=1.7)
    simpan('rumah_melayu_0', rumah_melayu((72, 58, 46)), 320, 290, 152, 215, bayang=1.7)
    simpan('rumah_melayu_1', rumah_melayu((118, 92, 56)), 320, 290, 152, 215, bayang=1.7)
    simpan('lumbung', lumbung(), 320, 290, 152, 210, bayang=1.7)
    simpan('barak', barak(), 360, 320, 170, 225, bayang=2.0)
    simpan('lumbung_melayu', lumbung('melayu'), 320, 290, 152, 210, bayang=1.7)
    simpan('barak_melayu', barak('melayu'), 360, 320, 170, 225, bayang=2.0)
    simpan('fondasi', fondasi(), 340, 280, 170, 180)
    simpan('candi_sriwijaya', candi_sriwijaya(), 360, 420, 180, 320, bayang=2.5)
    simpan('candi_melayu', candi_melayu(), 360, 420, 180, 320, bayang=2.5)
    petak()
    hiasan()
    nusantara()
    open(f'{KELUAR}/jangkar.txt', 'w').write('\n'.join(jangkar) + '\n')


if __name__ == '__main__':
    main()
