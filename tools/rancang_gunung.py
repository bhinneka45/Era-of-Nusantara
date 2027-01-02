#!/usr/bin/env python3
"""Purwarupa model gunung yang bisa digabung menjadi pegunungan (belum dipakai game).

Tiap model adalah medan ketinggian dalam satuan petak, dirender isometrik 2:1 seperti sprite game,
dengan bayangan diri, lembah yang teduh, tajuk hutan, dan batu di lereng curam.

    python3 tools/rancang_gunung.py [FOLDER_HASIL]      # bawaan: rancangan/gunung
"""
import math, os, sys
import numpy as np
from PIL import Image, ImageDraw, ImageFont
from scipy import ndimage

PX, PY, PZ = 64, 32, 78      # piksel per petak (mendatar, tegak) dan per satuan tinggi
S = 2                        # supersampling
LANGKAH = 1 / 150            # jarak antar titik medan, dalam petak
CAHAYA = np.array([-0.35, 0.55, 0.76]); CAHAYA /= np.linalg.norm(CAHAYA)


# ---------- derau ----------
def derau(x, y, benih):
    """Derau halus bernilai -1..1."""
    r = np.random.default_rng(benih).random((256, 256)) * 2 - 1
    xi, yi = np.floor(x).astype(int), np.floor(y).astype(int)
    fx, fy = x - xi, y - yi
    fx, fy = fx * fx * (3 - 2 * fx), fy * fy * (3 - 2 * fy)
    a, b = r[yi % 256, xi % 256], r[yi % 256, (xi + 1) % 256]
    c, d = r[(yi + 1) % 256, xi % 256], r[(yi + 1) % 256, (xi + 1) % 256]
    return (a + (b - a) * fx) * (1 - fy) + (c + (d - c) * fx) * fy

def fraktal(x, y, benih, lapis=4, skala=1.0):
    n, amp, jumlah = 0, 1.0, 0.0
    for i in range(lapis):
        n = n + amp * derau(x * skala * 2 ** i + i * 17.3, y * skala * 2 ** i + i * 5.1, benih + i)
        jumlah += amp; amp *= 0.5
    return n / jumlah

def punggung(x, y, benih, lapis=4, skala=1.0):
    """Derau bergerigi 0..1: garis punggung tajam dengan alur di antaranya."""
    n, amp, jumlah = 0, 1.0, 0.0
    for i in range(lapis):
        d = derau(x * skala * 2 ** i + i * 9.7, y * skala * 2 ** i + i * 3.3, benih + 40 + i)
        n = n + amp * (1 - np.abs(d)) ** 2
        jumlah += amp; amp *= 0.5
    return n / jumlah

def halus(a, b, v):
    t = np.clip((v - a) / (b - a), 0, 1)
    return t * t * (3 - 2 * t)


# ---------- bentuk ----------
def goyang(x, y, benih, kuat=0.35):
    """Koordinat dibelokkan supaya kaki gunung tidak bulat sempurna."""
    return x + kuat * fraktal(x, y, benih, 3, 0.9), y + kuat * fraktal(x, y, benih + 7, 3, 0.9)

def gunung_api(x, y, benih, jari=3.0, tinggi=3.3, kawah=0.16, dalam=0.35):
    u, v = goyang(x, y, benih, 0.22)
    r = np.hypot(u, v) / jari
    k = 2.0
    h = tinggi * np.clip((np.exp(-k * r) - math.exp(-k)) / (1 - math.exp(-k)), 0, None)
    sudut = np.arctan2(v, u) + 0.28 * fraktal(x, y, benih + 5, 3, 1.3)
    # Alur lahar memancar dari puncak.
    alur = punggung(np.cos(sudut) * 2.4 + r * 0.9, np.sin(sudut) * 2.4 - r * 0.6, benih, 4, 1.4)
    h = h * (1 + (alur - 0.55) * 0.27 * halus(0.04, 0.3, r))
    h = h + 0.07 * fraktal(x, y, benih + 15, 4, 2.6) * halus(1, 0.5, r)
    bibir = tinggi * (math.exp(-k * kawah) - math.exp(-k)) / (1 - math.exp(-k))
    bibir = bibir * (1 + 0.07 * fraktal(x, y, benih + 3, 3, 4))
    isi = bibir - dalam * (1 - (r / kawah) ** 2)
    h = np.where(r < kawah, np.minimum(isi, bibir), h)
    return np.where(r < 1, h + 0.05 * fraktal(x, y, benih + 11, 4, 3) * halus(1, 0.7, r), 0)

def kaldera(x, y, benih):
    u, v = goyang(x, y, benih, 0.3)
    r = np.hypot(u, v) / 3.0
    sudut = np.arctan2(v, u)
    alur = punggung(np.cos(sudut) * 4, np.sin(sudut) * 4 + r, benih, 3, 1.4)
    luar = 1.5 * halus(1.0, 0.52, r) * (1 + (alur - 0.55) * 0.4)
    dasar = 0.35 + 0.05 * fraktal(x, y, benih + 2, 4, 3)
    h = np.where(r > 0.52, luar, dasar + (luar - dasar) * halus(0.36, 0.52, r))
    anak = gunung_api(x + 0.25, y + 0.15, benih + 20, jari=0.95, tinggi=1.25, kawah=0.2, dalam=0.2)
    return np.where(r < 1, np.maximum(h, np.where(r < 0.5, dasar + anak, 0)), 0)

def punggungan(x, y, benih, arah, panjang=5.0, lebar=1.55, tinggi=2.1):
    """Barisan memanjang; arah 'x' atau 'y' supaya bisa disambung mengikuti petak."""
    if arah == 'y':
        x, y = y, x
    u, v = goyang(x, y, benih, 0.3)
    v = v + 0.3 * np.sin(u * 1.4 + benih)
    t = np.clip(u, -panjang / 2, panjang / 2)
    d = np.hypot(u - t, v)
    puncak = tinggi * (0.82 + 0.34 * derau(t * 0.95 + 3.1, t * 0 + benih, benih + 5))
    puncak = puncak * (1 - 0.28 * halus(panjang * 0.32, panjang / 2, np.abs(t)))
    sisi = np.clip(1 - d / lebar, 0, None)
    h = puncak * sisi ** 1.25
    gerigi = punggung(x, y, benih, 4, 1.25)
    return h * (0.72 + 0.48 * gerigi) + 0.04 * fraktal(x, y, benih, 4, 4) * (sisi > 0)

def puncak_batu(x, y, benih):
    u, v = goyang(x, y, benih, 0.3)
    sisi = np.clip(1 - np.hypot(u, v) / 1.9, 0, None)
    g = punggung(u, v, benih, 5, 1.5)
    return 2.9 * sisi ** 1.45 * (0.55 + 0.75 * g)

def karst(x, y, benih):
    """Menara kapur bertebing tegak bertudung hutan (seperti Maros dan Sangkulirang)."""
    u, v = goyang(x, y, benih, 0.28)
    u, v = u + 0.07 * fraktal(x, y, benih + 5, 3, 6), v + 0.07 * fraktal(x, y, benih + 6, 3, 6)
    h = 0.28 * halus(1.9, 0.9, np.hypot(x, y))
    for cx, cy, r, t in ((-0.75, -0.55, 0.52, 2.0), (0.45, -0.75, 0.38, 1.4), (0.15, 0.25, 0.62, 2.35),
                         (-0.75, 0.75, 0.36, 1.25), (1.0, 0.5, 0.33, 1.05)):
        d = np.hypot(u - cx, v - cy) / r
        menara = t * halus(1.12, 0.8, d) * (1 - 0.2 * np.clip(d, 0, 1) ** 2)
        h = np.maximum(h, menara)
    return h + 0.03 * fraktal(x, y, benih, 3, 5) * (h > 0.05)

def bukit(x, y, benih, jari=1.9, tinggi=1.5):
    u, v = goyang(x, y, benih, 0.45)
    sisi = np.clip(1 - (u * u + v * v) / jari ** 2, 0, None)
    return tinggi * sisi ** 1.25 * (1 + 0.38 * fraktal(x, y, benih + 1, 4, 1.4))

def pelana(x, y, benih):
    a = gunung_api(x + 1.15, y - 0.55, benih, jari=2.3, tinggi=2.5, kawah=0.05, dalam=0.05)
    b = gunung_api(x - 1.05, y + 0.65, benih + 9, jari=2.1, tinggi=2.0, kawah=0.05, dalam=0.05)
    return np.maximum(a, b) + 0.22 * np.minimum(a, b)

def batu_kaki(x, y, benih):
    u, v = goyang(x, y, benih, 0.3)
    h = np.zeros_like(x)
    for cx, cy, r, t in ((0, 0, 0.62, 0.7), (0.52, 0.28, 0.33, 0.36), (-0.48, 0.38, 0.28, 0.3)):
        sisi = np.clip(1 - np.hypot(u - cx, v - cy) / r, 0, None)
        h = np.maximum(h, t * sisi ** 0.7)
    return h * (0.65 + 0.6 * punggung(x, y, benih, 4, 3))


# kunci, nama, kegunaan, setengah luas (petak), fungsi, rupa
MODEL = [
    ('api', 'A. Gunung api', 'pusat pegunungan, satu per barisan', 3.4, lambda x, y: gunung_api(x, y, 3), 'api'),
    ('kaldera', 'B. Kaldera', 'kawah lebar ber-anak gunung', 3.4, lambda x, y: kaldera(x, y, 8), 'api'),
    ('barisan_x', 'C. Punggungan timur', 'sambungan searah x', 4.6, lambda x, y: punggungan(x, y, 12, 'x'), 'hutan'),
    ('barisan_y', 'D. Punggungan selatan', 'sambungan searah y', 4.6, lambda x, y: punggungan(x, y, 27, 'y'), 'hutan'),
    ('batu', 'E. Puncak batu', 'puncak tajam, calon tambang batu', 2.3, lambda x, y: puncak_batu(x, y, 5), 'batu'),
    ('pelana', 'F. Puncak kembar', 'dua puncak dan pelana', 4.0, lambda x, y: pelana(x, y, 16), 'hutan'),
    ('karst', 'G. Karst', 'menara kapur bertebing tegak', 2.2, lambda x, y: karst(x, y, 31), 'karst'),
    ('bukit', 'H. Bukit hutan', 'kaki pegunungan, peralihan ke dataran', 2.3, lambda x, y: bukit(x, y, 44), 'bukit'),
    ('kaki', 'I. Bongkah kaki', 'menutup sambungan dan tepi', 1.2, lambda x, y: batu_kaki(x, y, 50), 'batu'),
]


# ---------- warna ----------
def campur(a, b, t):
    return a + (np.array(b, float) - a) * t[..., None]

DAUN = np.array([(50, 90, 42), (62, 104, 46), (76, 112, 48), (42, 76, 44), (90, 112, 52), (56, 96, 58)], float)

def bentuk_tajuk(benih, jari=7.5, jumbai=7):
    """Satu tajuk: gumpalan daun kecil, dikembalikan sebagai titik (dx, dy, terang, tinggi)."""
    rng = np.random.default_rng(benih)
    r = jari * S
    yy, xx = np.mgrid[-int(r * 1.7):int(r * 1.2) + 1, -int(r * 1.5):int(r * 1.5) + 1].astype(float)
    terang = np.zeros_like(xx); dalam = np.full(xx.shape, -1e9)
    for i in range(jumbai):
        if i == 0:
            cx, cy, cr, cz = 0.0, -r * 0.45, r * 0.8, 0.0
        else:
            sd = rng.uniform(0, 2 * math.pi)
            cx, cy = math.cos(sd) * r * 0.65, -r * 0.45 + math.sin(sd) * r * 0.45
            cr, cz = r * rng.uniform(0.38, 0.58), rng.uniform(-0.2, 0.7) * r
        nx, ny = (xx - cx) / cr, (yy - cy) / (cr * 0.9)
        q = 1 - nx * nx - ny * ny
        nz = np.sqrt(np.clip(q, 0, None))
        z = cz + nz * cr
        kena = (q > 0) & (z > dalam)
        cahaya = np.clip(-0.55 * nx - 0.6 * ny + 0.62 * nz, 0, None)
        terang = np.where(kena, 0.55 + 0.75 * cahaya, terang); dalam = np.where(kena, z, dalam)
    isi = dalam > -1e8
    bintik = 1 + 0.2 * (rng.random(xx.shape) - 0.5)
    bintik = ndimage.zoom(ndimage.zoom(bintik, 0.5, order=0), 2, order=0)[:xx.shape[0], :xx.shape[1]]
    bintik = np.pad(bintik, ((0, xx.shape[0] - bintik.shape[0]), (0, xx.shape[1] - bintik.shape[1])), mode='edge')
    return (xx[isi].astype(int), yy[isi].astype(int), (terang * bintik)[isi], np.clip(-yy[isi] / r, 0, 2))

TAJUK = [bentuk_tajuk(100 + i) for i in range(12)]

def render(fungsi, setengah, rupa, benih=1):
    """Mengembalikan gambar RGBA dan letak titik pusat model di dalamnya."""
    sumbu = np.arange(-setengah, setengah, LANGKAH)
    x, y = np.meshgrid(sumbu, sumbu)
    h = fungsi(x, y)
    tinggi_maks = max(h.max(), 0.1)
    gy, gx = np.gradient(ndimage.gaussian_filter(h, 2), LANGKAH)
    curam = np.hypot(gx, gy)

    # Tajuk hutan: benjolan bulat di lereng yang tidak terlalu curam.
    batas = {'bukit': 2.0, 'api': 0.36, 'hutan': 0.78, 'batu': 0.2, 'karst': 1.1}[rupa]
    ambang = {'bukit': 3.0, 'api': 1.9, 'hutan': 2.4, 'batu': 1.4, 'karst': 1.5}[rupa]
    frak = h / tinggi_maks + 0.12 * fraktal(x, y, benih + 2, 4, 2.2)
    hutan = halus(batas + 0.08, batas - 0.08, frak) * halus(ambang + 0.5, ambang - 0.4, curam) * halus(0.03, 0.12, h)
    if rupa == 'karst':
        hutan = np.maximum(hutan, halus(2.2, 0.9, curam) * halus(0.6, 1.0, h))
    t = h

    hy, hx = np.gradient(ndimage.gaussian_filter(t, 1), LANGKAH)
    n = np.dstack((-hx * 0.62, -hy * 0.62, np.ones_like(h)))
    n /= np.linalg.norm(n, axis=2, keepdims=True)
    terang = 0.5 + 0.72 * np.clip(n @ CAHAYA, 0, None)

    # Bayangan diri: telusuri medan ke arah cahaya.
    bayang = np.zeros_like(h)
    datar = math.hypot(CAHAYA[0], CAHAYA[1])
    for i in range(1, 26):
        jauh = i * 0.07
        dx = int(round(CAHAYA[0] / datar * jauh / LANGKAH)); dy = int(round(CAHAYA[1] / datar * jauh / LANGKAH))
        lain = ndimage.shift(t, (-dy, -dx), order=0, cval=0)
        bayang = np.maximum(bayang, halus(0.0, 0.22, lain - (t + jauh * CAHAYA[2] / datar * 0.95)))
    terang *= 1 - 0.3 * ndimage.gaussian_filter(bayang, 3)
    # Lembah dan alur teduh, punggung sedikit terang.
    cekung = ndimage.gaussian_filter(t, 14) - t
    terang *= 1 - np.clip(cekung * 2.2, -0.14, 0.34)

    # Warna tanah menurut jenis, ketinggian, dan kecuraman.
    kasar = fraktal(x, y, benih + 5, 4, 6)
    warna = np.empty(h.shape + (3,))
    warna[:] = (104, 128, 62)                                         # rumput lereng bawah
    warna = campur(warna, (134, 136, 72), halus(-0.1, 0.5, fraktal(x, y, benih + 8, 4, 2.5)))
    tua = {'bukit': (126, 111, 88), 'api': (94, 83, 76), 'hutan': (126, 111, 88), 'batu': (132, 124, 112), 'karst': (168, 164, 146)}[rupa]
    atas = {'bukit': (152, 140, 116), 'api': (116, 101, 92), 'hutan': (152, 140, 116), 'batu': (166, 158, 146), 'karst': (196, 192, 174)}[rupa]
    gundul = np.maximum(halus(batas - 0.06, batas + 0.2, frak), halus(ambang - 0.5, ambang + 0.5, curam))
    warna = campur(warna, tua, gundul)
    warna = campur(warna, atas, gundul * halus(0.6, 0.95, frak))
    if rupa == 'api':
        abu = halus(0.66, 0.9, frak)
        warna = campur(warna, (84, 76, 76), abu)
        sudut = np.arctan2(y, x)
        garis = derau(np.cos(sudut) * 13 + fraktal(x, y, benih + 17, 3, 3) * 2, np.sin(sudut) * 13, benih + 13)
        warna = campur(warna, (148, 128, 108), abu * halus(0.25, 0.7, garis) * 0.8)
    if rupa == 'karst':
        coreng = derau(x * 16, y * 16, benih + 14)
        warna = campur(warna, (112, 106, 92), gundul * halus(0.1, 0.7, coreng) * 0.75)
    # Lapisan batu mendatar yang samar.
    lapis = np.sin(h * 24 + 3 * fraktal(x, y, benih + 6, 3, 2))
    warna *= (1 + 0.07 * lapis * gundul + 0.13 * kasar)[..., None]
    # Lantai hutan gelap di sela tajuk.
    warna = campur(warna, (48, 76, 40), hutan * 0.85)
    warna = np.clip(warna * terang[..., None], 0, 255)

    # Proyeksi isometrik; titik digambar dari belakang ke depan.
    lebar = int(setengah * 2 * 2 * PX) + 24
    atasan = int(tinggi_maks * PZ + setengah * 2 * PY) + 24
    bawah = int(setengah * 2 * PY) + 12
    W, H = lebar * S, (atasan + bawah) * S
    kena = t > 0.015
    sx = ((x - y) * PX + lebar / 2) * S
    sy = ((x + y) * PY - t * PZ + atasan) * S
    depan = np.minimum(np.roll(t, -1, 0), np.roll(t, -1, 1))
    turun = np.clip((t - depan) * PZ * S, 0, None) + 3
    ix, iy = sx[kena].astype(int), sy[kena].astype(int)
    dl = (x + y + 0.82 * t)[kena]
    wk = warna[kena]
    ak = halus(0.015, 0.09, t[kena] + 0.02 * kasar[kena]) * 255
    pj = turun[kena].astype(int)
    semua_i, semua_d, semua_w = [], [], []
    for k in range(int(pj.max()) + 1):
        m = pj >= k
        if not m.any(): break
        for geser in (0, 1):
            px = np.clip(ix[m] + geser, 0, W - 1); py = np.clip(iy[m] + k, 0, H - 1)
            semua_i.append((py * W + px).astype(np.int64))
            semua_d.append((dl[m] - k * 1e-4).astype(np.float32))
            semua_w.append(np.column_stack((wk[m] * (1 if k < 3 else 0.92), ak[m])).astype(np.uint8))
    # Pohon: satu tajuk per titik di kisi yang diacak, di tempat yang berhutan.
    rng = np.random.default_rng(benih + 70)
    jarak_pohon = 0.125
    gx0 = np.arange(-setengah + 0.06, setengah - 0.06, jarak_pohon)
    tx, ty = np.meshgrid(gx0, gx0)
    tx = tx + rng.uniform(-0.055, 0.055, tx.shape); ty = ty + rng.uniform(-0.055, 0.055, ty.shape)
    n_sisi = h.shape[0]
    ki = np.clip(((tx + setengah) / LANGKAH).astype(int), 0, n_sisi - 1)
    li = np.clip(((ty + setengah) / LANGKAH).astype(int), 0, n_sisi - 1)
    tanam = (rng.random(tx.shape) < hutan[li, ki] * 1.1 - 0.08) & (h[li, ki] > 0.035)
    for px0, py0, th, ter in zip(tx[tanam], ty[tanam], h[li, ki][tanam], terang[li, ki][tanam]):
        dx, dy, tg, naik = TAJUK[rng.integers(len(TAJUK))]
        besar = rng.uniform(0.75, 1.2) * (1 - 0.3 * min(1, th / tinggi_maks))
        cx = ((px0 - py0) * PX + lebar / 2) * S
        cy = ((px0 + py0) * PY - th * PZ + atasan) * S
        px = np.clip((cx + dx * besar).astype(int), 0, W - 1); py = np.clip((cy + dy * besar).astype(int), 0, H - 1)
        warna_pohon = DAUN[rng.integers(len(DAUN))] * rng.uniform(0.9, 1.1)
        w = np.clip(warna_pohon * (tg * max(0.28, ter * ter * 0.92 + 0.08))[:, None], 0, 255)
        semua_i.append((py * W + px).astype(np.int64))
        semua_d.append((px0 + py0 + 0.82 * th + 0.09 + 0.05 * naik).astype(np.float32))
        semua_w.append(np.column_stack((w, np.full(len(dx), 255))).astype(np.uint8))
    indeks, jarak, isi = np.concatenate(semua_i), np.concatenate(semua_d), np.concatenate(semua_w)
    urut = np.argsort(jarak, kind='stable')
    kanvas = np.zeros((H * W, 4), np.uint8)
    kanvas[indeks[urut]] = isi[urut]
    gambar = Image.fromarray(kanvas.reshape(H, W, 4), 'RGBA').resize((lebar, atasan + bawah), Image.LANCZOS)
    kotak = gambar.getchannel('A').point(lambda a: 255 if a > 8 else 0).getbbox()
    return gambar.crop(kotak), (lebar / 2 - kotak[0], atasan - kotak[1])


# ---------- contoh ----------
def tanah(lebar, tinggi, benih=2):
    yy, xx = np.mgrid[0:tinggi, 0:lebar].astype(float)
    n = fraktal(xx / 90, yy / 45, benih, 5)[..., None]
    halusnya = fraktal(xx / 5, yy / 4, benih + 3, 2)[..., None]
    dasar = np.array((110, 134, 66), float) + n * (26, 22, 12) + halusnya * 9
    return Image.fromarray(np.clip(dasar, 0, 255).astype(np.uint8), 'RGB').convert('RGBA')

def huruf(ukuran, tebal=False):
    return ImageFont.truetype(f'/usr/share/fonts/truetype/dejavu/DejaVuSans{"-Bold" if tebal else ""}.ttf', ukuran)

def lembar_model(hasil, ke):
    kolom, w, h = 3, 620, 470
    lembar = tanah(kolom * w, math.ceil(len(MODEL) / kolom) * h)
    d = ImageDraw.Draw(lembar)
    for i, (kunci, nama, guna, *_) in enumerate(MODEL):
        g, _ = hasil[kunci]
        x0, y0 = i % kolom * w, i // kolom * h
        s = min(1.0, (w - 30) / g.width, (h - 80) / g.height)
        k = g if s == 1 else g.resize((int(g.width * s), int(g.height * s)), Image.LANCZOS)
        lembar.alpha_composite(k, (x0 + (w - k.width) // 2, y0 + h - 66 - k.height))
        d.text((x0 + 16, y0 + h - 56), nama, font=huruf(22, True), fill=(255, 250, 230))
        d.text((x0 + 16, y0 + h - 28), guna, font=huruf(16), fill=(240, 236, 214))
    lembar.convert('RGB').save(ke)

def gabungan(hasil, susunan, ke, lebar=1600, tinggi=940, atas=210):
    """Menumpuk model seperti yang akan dilakukan game: dari yang paling belakang."""
    kanvas = tanah(lebar, tinggi, 9)
    for kunci, x, y in sorted(susunan, key=lambda s: s[1] + s[2]):
        g, (ax, ay) = hasil[kunci]
        px = lebar / 2 + (x - y) * PX
        py = atas + (x + y) * PY
        kanvas.alpha_composite(g, (int(px - ax), int(py - ay))) if px - ax >= 0 and py - ay >= 0 else \
            kanvas.paste(g, (int(px - ax), int(py - ay)), g)
    kanvas.convert('RGB').save(ke)

# Dua contoh pegunungan: (model, x, y) dalam petak.
BARISAN = [('barisan_x', -1.5, 4.5), ('pelana', 2.5, 4.0), ('api', 7.0, 5.0), ('barisan_x', 10.8, 5.2),
           ('batu', 13.6, 5.4), ('bukit', 1.5, 7.2), ('bukit', 10.0, 8.0), ('batu', 5.0, 2.0),
           ('bukit', -3.0, 6.8), ('kaki', 5.5, 9.0), ('kaki', 13.0, 8.0), ('kaki', -1.0, 8.5), ('kaki', 8.5, 9.2)]
CAMPUR = [('kaldera', 3.0, 5.0), ('barisan_y', 7.5, 3.0), ('barisan_y', 8.0, 7.5), ('karst', 12.5, 6.5),
          ('karst', 13.5, 9.0), ('batu', 5.5, 2.0), ('bukit', 5.0, 9.5), ('bukit', 10.5, 3.0),
          ('kaki', 2.5, 9.0), ('kaki', 8.5, 10.8), ('kaki', 11.0, 9.5)]


if __name__ == '__main__':
    folder = sys.argv[1] if len(sys.argv) > 1 else 'rancangan/gunung'
    os.makedirs(folder, exist_ok=True)
    hasil = {}
    for i, (kunci, nama, guna, setengah, fungsi, rupa) in enumerate(MODEL):
        hasil[kunci] = render(fungsi, setengah, rupa, i + 2)
        print(nama, hasil[kunci][0].size, flush=True)
    lembar_model(hasil, f'{folder}/model.png')
    gabungan(hasil, BARISAN, f'{folder}/gabung_barisan.png')
    gabungan(hasil, CAMPUR, f'{folder}/gabung_campur.png', tinggi=1040, atas=150)
