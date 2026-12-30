#!/usr/bin/env python3
"""Lukisan peta Nusantara di halaman awal: relief berbayang, gunung api, sungai, danau, hutan, sawah,
dan laut berkedalaman. Garis pantai dan pegunungan dibaca dari Peta.kt; gunung api, sungai, dan danau
memakai bujur dan lintang sebenarnya. Perlu numpy, Pillow, dan scipy.

    python3 tools/gambar_nusantara.py
"""
import math, random, re
import numpy as np
from PIL import Image, ImageDraw, ImageFilter
from scipy import ndimage

LEBAR, TINGGI, SX, SY = 192, 74, 20, 15   # petak dan piksel per petak (SY/SX = kemiringan kamera)
W, H = LEBAR * SX, TINGGI * SY
KELUAR = 'app/src/main/assets/gambar/nusantara.webp'
AWAN = 'app/src/main/assets/gambar/awan.webp'

def titik(bujur, lintang):
    return (bujur - 94) / 0.25 * SX, (7 - lintang) / 0.25 * SY

GUNUNG_API = [  # bujur, lintang, jari-jari (petak), berasap
    (99.0, 1.6, 2.2, 0), (101.26, -1.7, 3.4, 1), (103.1, -4.0, 2.4, 0), (105.42, -6.1, 1.1, 1),
    (106.96, -6.77, 2.4, 0), (107.6, -7.1, 2.2, 0), (108.4, -7.0, 2.6, 0), (109.2, -7.25, 2.8, 0),
    (110.45, -7.45, 2.7, 1), (111.2, -7.65, 2.4, 0), (112.45, -7.95, 2.2, 0), (112.92, -8.08, 3.0, 1),
    (114.05, -8.06, 2.2, 0), (115.5, -8.35, 2.2, 0), (116.46, -8.41, 2.5, 0), (118.0, -8.45, 2.3, 0),
    (121.8, -8.65, 1.8, 0), (122.77, -8.53, 1.4, 1), (124.8, 1.35, 1.6, 1), (127.33, 0.8, 1.2, 1),
    (116.56, 6.08, 3.4, 0),
]
# Barisan tambahan di luar Peta.kt: (bujur, lintang, ...), tinggi, lebar (petak)
BARISAN = [
    ((96.0, 4.8, 97.5, 3.8, 99.0, 2.2, 100.4, -0.3, 101.4, -2.0, 102.8, -3.6, 104.4, -5.2), .70, 2.6),
    ((106.0, -6.8, 108.0, -7.2, 110.0, -7.4, 112.0, -7.8, 113.8, -8.1), .38, 2.0),
    ((110.6, 1.2, 112.6, 1.0, 114.2, 0.8, 115.4, 2.4, 116.2, 4.6), .62, 3.4),
    ((111.6, -0.8, 113.2, -0.8, 114.6, -0.2), .45, 2.8),
    ((119.9, -5.2, 119.8, -3.4, 120.2, -2.2, 120.3, -0.6), .66, 2.4),
    ((121.0, -2.0, 122.2, -3.4), .50, 2.2),
    ((132.6, -1.0, 134.0, -1.5), .55, 2.6),
    ((134.6, -3.7, 136.4, -4.0, 138.2, -4.2, 140.0, -4.7, 141.4, -5.1), 1.0, 4.6),
    ((101.4, 5.8, 101.8, 4.4, 102.4, 3.2), .50, 2.2),
]
SUNGAI = [  # dari hulu ke muara
    (102.7, -3.6, 103.0, -3.1, 103.9, -3.0, 104.7, -2.95, 105.0, -2.2),          # Musi
    (101.2, -1.3, 102.2, -1.3, 103.0, -1.45, 103.7, -1.5, 104.4, -1.0),          # Batanghari
    (100.7, 0.3, 101.5, 0.55, 102.4, 0.5, 103.2, 0.75),                          # Kampar
    (113.6, 0.9, 112.4, 0.6, 111.4, 0.1, 110.4, -0.1, 109.2, -0.05),             # Kapuas
    (114.6, 1.4, 115.6, 0.4, 116.3, -0.1, 117.1, -0.5, 117.6, -0.75),            # Mahakam
    (114.6, 0.1, 114.9, -1.4, 114.7, -2.6, 114.5, -3.4),                         # Barito
    (111.0, -7.8, 110.9, -7.4, 111.6, -7.2, 112.3, -7.0, 112.7, -7.05),          # Bengawan Solo
    (112.6, -7.9, 111.9, -8.0, 112.1, -7.55, 112.8, -7.45),                      # Brantas
    (138.6, -3.6, 137.8, -2.9, 138.0, -2.2, 137.9, -1.55),                       # Mamberamo
    (139.6, -5.2, 140.4, -6.6, 139.6, -7.6, 139.2, -8.0),                        # Digul
    (142.6, -5.0, 141.6, -4.2, 142.2, -3.6, 143.0, -3.5),                        # Sepik
]
DANAU = [(98.85, 2.65, 2.2, 1.5, -35), (100.55, -0.6, .5, .9, -35), (119.95, -4.1, .8, .9, 0),
         (120.6, -1.95, .9, 1.3, 0), (121.5, -2.7, 1.5, .8, 20), (140.5, -2.6, 1.0, .5, 0), (116.3, -0.25, .8, .7, 0)]
# Sawah di sekitar pusat kerajaan lama.
SAWAH = [(112.3, -7.55, 3.4), (110.4, -7.65, 3.0), (107.5, -6.5, 2.8), (115.2, -8.45, 1.6), (116.2, -8.6, 1.4),
         (109.0, -6.95, 2.2), (105.3, -3.6, 1.8), (119.6, -4.6, 1.4)]


def baca_peta():
    sumber = open('inti/src/main/kotlin/id/aon/inti/Peta.kt').read()
    daftar = lambda nama: sumber.split(f'private val {nama} = listOf(')[1].split('\n        )')[0]
    angka = lambda t: [float(a) for a in re.findall(r'(-?[\d.]+)f', t)]
    pulau = [angka(t) for t in re.findall(r'p\(([^)]*)\)', daftar('PULAU'))]
    gunung = [angka(t) for t in re.findall(r'p\(([^)]*)\)', daftar('PEGUNUNGAN'))]
    kota = [titik(float(a), float(b)) for a, b in re.findall(r'kerajaan\("[^"]+", (-?[\d.]+)f, (-?[\d.]+)f', sumber)]
    return pulau, gunung, kota


rng = np.random.default_rng(7)

def derau(sel):
    kecil = rng.random((H // sel + 3, W // sel + 3)).astype(np.float32)
    besar = Image.fromarray(kecil).resize(((W // sel + 3) * sel, (H // sel + 3) * sel), Image.BICUBIC)
    return np.asarray(besar, np.float32)[sel:sel + H, sel:sel + W]

def warna(*c):
    return np.array(c, np.float32)

def campur(a, b, n):
    return a + (b - a) * np.clip(n, 0, 1)[..., None]

def kabur(a, r):
    return ndimage.gaussian_filter(a.astype(np.float32), r)


def awan():
    """Segumpal awan putih lembut; di game dipakai untuk awan dan bayangannya."""
    l, t = 384, 256
    acak = np.random.default_rng(29)
    def d(sel):
        kecil = acak.random((t // sel + 2, l // sel + 2)).astype(np.float32)
        return np.asarray(Image.fromarray(kecil).resize((l + sel * 2, t + sel * 2), Image.BICUBIC), np.float32)[:t, :l]
    yy, xx = np.mgrid[0:t, 0:l].astype(np.float32)
    bentuk = 1 - np.hypot((xx - l / 2) / (l * .46), (yy - t / 2) / (t * .42))
    isi = np.clip((bentuk + (d(64) - .5) * .9 + (d(24) - .5) * .5 + (d(9) - .5) * .2) * 1.5 - .15, 0, 1)
    isi *= np.clip(bentuk * 4, 0, 1)
    a = np.zeros((t, l, 4), np.uint8)
    a[..., :3] = 255
    a[..., 3] = (ndimage.gaussian_filter(isi, 3) * 255).astype(np.uint8)
    Image.fromarray(a, 'RGBA').save(AWAN, quality=80, method=6)


def utama():
    awan()
    pulau, gunung, kota = baca_peta()
    yy, xx = np.mgrid[0:H, 0:W].astype(np.float32)

    # ---------- garis pantai: poligon kasar yang dipelintir derau bertingkat ----------
    topeng = Image.new('L', (W, H), 0)
    g = ImageDraw.Draw(topeng)
    for p in pulau:
        g.polygon([titik(p[i], p[i + 1]) for i in range(0, len(p), 2)], fill=255)
    asal = np.asarray(topeng)

    def geser():
        return (derau(96) - .5) * 40 + (derau(36) - .5) * 26 + (derau(14) - .5) * 13 + (derau(5) - .5) * 6
    gx = np.clip(xx + geser(), 0, W - 1).astype(np.int32)
    gy = np.clip(yy + geser(), 0, H - 1).astype(np.int32)
    darat = asal[gy, gx] > 127
    # Pulau-pulau kecil lepas pantai, lalu tanah di bawah tiap ibu kota dijamin ada.
    dekat = ndimage.distance_transform_edt(~darat)
    darat |= (dekat > 10) & (dekat < 44) & (derau(13) + derau(31) * .7 > 1.42)
    for x, y in kota:
        darat |= ((xx - x) / 26) ** 2 + ((yy - y) / 20) ** 2 + (derau(9) - .5) * .7 < 1

    ke_laut = ndimage.distance_transform_edt(darat).astype(np.float32)
    ke_darat = ndimage.distance_transform_edt(~darat).astype(np.float32)

    # ---------- ketinggian ----------
    pedalaman = np.clip(ke_laut / 90, 0, 1)
    tinggi = pedalaman * (.06 + derau(60) * .16 + derau(22) * .08)
    punggung = 1 - np.abs(derau(26) * 2 - 1)
    punggung2 = 1 - np.abs(derau(11) * 2 - 1)
    ux, uy = xx + (derau(48) - .5) * 70, yy + (derau(48) - .5) * 70

    def jarak_garis(pts):
        d = np.full((H, W), 1e9, np.float32)
        for (ax, ay), (bx, by) in zip(pts, pts[1:]):
            vx, vy = bx - ax, by - ay
            t = np.clip(((ux - ax) * vx + (uy - ay) * vy) / (vx * vx + vy * vy + 1e-6), 0, 1)
            np.minimum(d, np.hypot(ux - ax - t * vx, uy - ay - t * vy), out=d)
        return d

    pegunungan = np.zeros((H, W), np.float32)
    semua = list(BARISAN) + [(tuple(p), .42, 1.6) for p in gunung]
    for pts, puncak, lebar in semua:
        d = jarak_garis([titik(pts[i], pts[i + 1]) for i in range(0, len(pts), 2)])
        r = np.clip(1 - d / (lebar * SX), 0, 1)
        np.maximum(pegunungan, r ** 1.3 * puncak, out=pegunungan)
    tinggi += pegunungan * (.25 + punggung ** 2 * .75 + punggung2 * .28)

    kawah = np.zeros((H, W), np.float32)
    pijar = []
    for bujur, lintang, jari, asap in GUNUNG_API:
        cx, cy = titik(bujur, lintang)
        R = jari * SX * .92
        x0, x1, y0, y1 = int(max(0, cx - R * 1.3)), int(min(W, cx + R * 1.3)), int(max(0, cy - R * 1.3)), int(min(H, cy + R * 1.3))
        if x1 <= x0 or y1 <= y0:
            continue
        dx, dy = xx[y0:y1, x0:x1] - cx, (yy[y0:y1, x0:x1] - cy) * SX / SY
        sudut = np.arctan2(dy, dx)
        jurang = (np.sin(sudut * 13 + derau(19)[y0:y1, x0:x1] * 9) * .5 + np.sin(sudut * 29 + derau(9)[y0:y1, x0:x1] * 7) * .3)
        d = np.hypot(dx, dy) / R
        kerucut = np.clip(1 - d, 0, 1) ** 1.45 * (1.05 + jari * .12) * (1 + jurang * .16 * np.clip(d * 3, 0, 1))
        lubang = np.clip(1 - d / .13, 0, 1)
        kerucut -= lubang * .22
        bagian = tinggi[y0:y1, x0:x1]
        np.maximum(bagian, bagian * .35 + kerucut, out=bagian)
        np.maximum(kawah[y0:y1, x0:x1], lubang, out=kawah[y0:y1, x0:x1])
        if asap:
            pijar.append((cx, cy))
    tinggi = np.where(darat, tinggi * np.clip(ke_laut / 10, 0, 1), 0)

    # ---------- sungai dan danau ----------
    air = Image.new('L', (W, H), 0)
    a = ImageDraw.Draw(air)
    acak = random.Random(11)
    for s in SUNGAI:
        pts = [titik(s[i], s[i + 1]) for i in range(0, len(s), 2)]
        halus = [pts[0]]
        for p, q in zip(pts, pts[1:]):
            n = max(2, int(math.dist(p, q) / 7))
            nx, ny = -(q[1] - p[1]) / math.dist(p, q), (q[0] - p[0]) / math.dist(p, q)
            fase = acak.uniform(0, 6)
            for i in range(1, n + 1):
                t = i / n
                k = math.sin(t * n * .75 + fase) * 6.5 * math.sin(t * math.pi) + acak.uniform(-1.6, 1.6)
                halus.append((p[0] + (q[0] - p[0]) * t + nx * k, p[1] + (q[1] - p[1]) * t + ny * k))
        for i, (p, q) in enumerate(zip(halus, halus[1:])):
            a.line([p, q], fill=255, width=int(2 + 5 * i / len(halus)), joint='curve')
    for bujur, lintang, rx, ry, putar in DANAU:
        cx, cy = titik(bujur, lintang)
        c, s = math.cos(math.radians(putar)), math.sin(math.radians(putar))
        bentuk = []
        for i in range(40):
            t = i / 40 * 2 * math.pi
            k = 1 + acak.uniform(-.18, .18)
            x, y = math.cos(t) * rx * SX * k, math.sin(t) * ry * SY * k
            bentuk.append((cx + x * c - y * s, cy + x * s + y * c))
        a.polygon(bentuk, fill=255)
        if rx > 2:   # Samosir
            a.ellipse((cx - 16, cy - 7, cx + 14, cy + 8), fill=0)
    sungai = (np.asarray(air.filter(ImageFilter.GaussianBlur(.7)), np.float32) / 255) * darat
    tinggi = tinggi * (1 - kabur(sungai, 3) * .6)

    # ---------- warna daratan ----------
    lembap = derau(80) * .65 + derau(25) * .35
    bujur, lintang = 94 + xx / SX * .25, 7 - yy / SY * .25
    kering = np.clip((bujur - 116.2) / 2, 0, 1) * np.clip((-lintang - 7.6) / .6, 0, 1) * np.clip((127.5 - bujur) / 1.5, 0, 1)
    kering = np.maximum(kering, np.clip(1 - np.hypot((bujur - 140) / 2.2, (lintang + 8.4) / 1.3), 0, 1) * 1.4)

    tanah = campur(warna(116, 154, 66), warna(58, 108, 50), (lembap - .35) * 2.4)
    tanah = campur(tanah, warna(176, 160, 88), kering * (1.1 - lembap * .5))
    tanah = campur(tanah, warna(52, 90, 48), (tinggi - .22) * 3)
    tanah = campur(tanah, warna(92, 98, 62), (tinggi - .52) * 3.2)
    tanah = campur(tanah, warna(126, 108, 86), (tinggi - .76) * 3.4)
    tanah += ((derau(7) - .5) * 22 + (derau(3) - .5) * 16)[..., None]

    # sawah berpetak-petak
    px, py = xx + (derau(30) - .5) * 26, yy + (derau(30) - .5) * 26
    kx, ky = np.floor((px + py * .45) / 13), np.floor((py - px * .18) / 9)
    ragam = np.mod(np.sin(kx * 12.9898 + ky * 78.233) * 43758.5453, 1).astype(np.float32)
    pematang = (np.mod(px + py * .45, 13) < 1.3) | (np.mod(py - px * .18, 9) < 1.3)
    sawah = np.zeros((H, W), np.float32)
    for b, l, j in SAWAH:
        cx, cy = titik(b, l)
        np.maximum(sawah, np.clip((1 - np.hypot((xx - cx) / (j * SX), (yy - cy) / (j * SY)) + (derau(18) - .5) * .9) * 3, 0, 1), out=sawah)
    sawah *= np.clip((.30 - tinggi) * 14, 0, 1) * np.clip((ke_laut - 9) / 6, 0, 1) * darat
    padi = np.select([ragam < .3, ragam < .55, ragam < .8], [0, 1, 2], 3)
    isi = np.stack([warna(128, 176, 62), warna(172, 190, 74), warna(212, 188, 92), warna(120, 168, 150)])[padi]
    isi = np.where(pematang[..., None], warna(96, 108, 54), isi)
    tanah = campur(tanah, isi, sawah)

    # tajuk pohon: titik-titik bertumpuk dengan bayangan, rapat di hutan hujan
    kain = Image.fromarray(np.clip(tanah, 0, 255).astype(np.uint8))
    d = ImageDraw.Draw(kain, 'RGBA')
    hutan = derau(44) * .6 + derau(13) * .4
    boleh = darat & (ke_laut > 7) & (tinggi < .66) & (sawah < .2) & (sungai < .15)
    pohon = []
    for gy_ in range(0, H, 6):
        for gx_ in range(0, W, 6):
            x, y = gx_ + acak.randrange(6), gy_ + acak.randrange(6)
            if x < W and y < H and boleh[y, x] and hutan[y, x] > .43 + kering[y, x] * .2 + acak.random() * .1:
                pohon.append((y, x, acak.uniform(2.4, 4.6)))
    pohon.sort()
    for y, x, r in pohon:
        k = acak.randint(-10, 12)
        d.ellipse((x - r + 2.5, y - r * .3 + 2, x + r + 2.5, y + r * .7 + 2), fill=(8, 26, 14, 110))
        d.ellipse((x - r, y - r, x + r, y + r * .6), fill=(34 + k, 82 + k, 40 + k // 2))
        d.ellipse((x - r * .75, y - r * .9, x + r * .25, y), fill=(62 + k, 116 + k, 50 + k // 2))
        d.ellipse((x - r * .5, y - r * .75, x - r * .05, y - r * .3), fill=(100 + k, 148 + k, 66, 200))
    tanah = np.asarray(kain, np.float32)

    # bayangan relief: cahaya dari barat laut
    z = kabur(tinggi, 1.1) * 30
    zy, zx = np.gradient(z)
    nx, ny, nz = -zx, -zy, np.ones_like(z)
    pj = np.sqrt(nx * nx + ny * ny + nz * nz)
    cahaya = (nx * -.55 + ny * -.62 + nz * .56) / pj
    terang = np.clip(1 + (cahaya - .56) * .95, .48, 1.5)
    tanah = tanah * terang[..., None]
    tanah = campur(tanah, warna(150, 122, 98) * terang[..., None], (tinggi - 1.0) * 3)
    salju = np.clip(1 - np.hypot((bujur - 137.3) / .9, (lintang + 4.15) / .45), 0, 1) * np.clip((tinggi - .7) * 5, 0, 1)
    tanah = campur(tanah, warna(238, 242, 246) * np.clip(terang, .75, 1.15)[..., None], salju * 2.4)
    tanah = campur(tanah, warna(52, 36, 32), np.clip(kawah * 1.8, 0, 1) * darat)

    # pantai: pasir, dan bakau di sebagian muara yang landai
    pasir = np.clip((6.5 - ke_laut + (derau(21) - .55) * 7) / 3, 0, 1)
    tanah = campur(tanah, warna(222, 202, 146), pasir)
    bakau = np.clip((derau(40) - .6) * 7, 0, 1) * np.clip((11 - ke_laut) / 3, 0, 1) * np.clip(ke_laut - 2, 0, 1)
    tanah = campur(tanah, warna(46, 92, 66) + ((derau(3) - .5) * 30)[..., None], bakau)
    tanah = campur(tanah, warna(70, 138, 162), sungai)
    # danau dan sungai lebar: gelap di tengah, terang di tepinya
    dalam_air = np.clip(ndimage.distance_transform_edt(sungai > .5) / 9, 0, 1)
    tanah = campur(tanah, warna(30, 88, 128) + ((derau(14) - .5) * 14)[..., None], dalam_air * (sungai > .5))

    # ---------- laut ----------
    jauh = ke_darat + (derau(70) - .5) * 46 + (derau(21) - .5) * 14
    laut = campur(warna(76, 166, 170), warna(40, 124, 155), (jauh - 3) / 15)
    laut = campur(laut, warna(23, 92, 134), (jauh - 17) / 30)
    laut = campur(laut, warna(13, 60, 104), (jauh - 44) / 100)
    laut = campur(laut, warna(9, 44, 82), (derau(150) - .55) * 2.6 * np.clip((jauh - 90) / 90, 0, 1))
    # terumbu karang di perairan dangkal
    karang = np.clip((derau(9) + derau(27) * .6 - 1.02) * 5, 0, 1) * np.clip((24 - ke_darat) / 8, 0, 1) * np.clip((ke_darat - 7) / 4, 0, 1)
    laut = campur(laut, warna(112, 172, 146), karang * .55)
    # alun: garis gelombang halus yang melengkung mengikuti derau
    alun = np.sin((yy + (derau(52) - .5) * 58) * .42 + (derau(17) - .5) * 4)
    laut += (np.clip(alun - .55, 0, 1) * np.clip(derau(33) * 2 - .7, 0, 1) * 30)[..., None]
    laut += ((derau(4) - .5) * 9 + (derau(12) - .5) * 7)[..., None]
    # buih di garis pantai dan sisa ombak di lepas pantai
    buih = np.clip(1 - np.abs(ke_darat - 2) / 2.2, 0, 1)
    laut = campur(laut, warna(230, 244, 238), buih * (.55 + derau(9) * .5))
    ombak = np.clip(1 - np.abs(ke_darat - 9 - derau(17) * 5) / 1.3, 0, 1) * np.clip(derau(23) * 3 - 1.5, 0, 1)
    laut = campur(laut, warna(206, 236, 232), ombak * .6)

    hasil = np.where(darat[..., None], tanah, laut)
    # bayangan tebing tipis di laut sebelah tenggara daratan
    bayang = np.roll(np.roll(darat, 4, 0), 4, 1) & ~darat
    hasil[bayang] *= .8
    Image.fromarray(np.clip(hasil, 0, 255).astype(np.uint8)).save(KELUAR, quality=80, method=6)
    print(W, H, 'titik asap (petak):', [(round(x / SX, 2), round(y / SY, 2)) for x, y in pijar])


if __name__ == '__main__':
    utama()
