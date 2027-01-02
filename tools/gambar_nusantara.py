#!/usr/bin/env python3
"""Lukisan peta halaman awal, bergaya citra satelit, disusun dari data bumi asli Natural Earth
(domain publik): garis pantai, sungai, danau, tutupan lahan, relief daratan, dan relief dasar laut.
Perlu numpy, Pillow, dan scipy.

    python3 tools/gambar_nusantara.py FOLDER_DATA

FOLDER_DATA berisi (dari github.com/nvkelso/natural-earth-vector, folder geojson/):
    ne_10m_land, ne_10m_minor_islands, ne_10m_lakes, ne_10m_rivers_lake_centerlines (.geojson)
dan (dari github.com/nvkelso/natural-earth-raster, folder 10m_rasters/):
    NE2_HR_LC.tif, SR_HR.tif, OB_LR.tif
"""
import json, os, sys
import numpy as np
from PIL import Image, ImageDraw
from scipy import ndimage

Image.MAX_IMAGE_PIXELS = None

BARAT, TIMUR, UTARA, SELATAN = 94.0, 142.0, 7.0, -11.5
W, H = 3840, 1110   # 80 piksel per derajat mendatar, 60 tegak (sama dengan kemiringan kamera)
KELUAR = 'app/src/main/assets/gambar/nusantara.webp'
AWAN = 'app/src/main/assets/gambar/awan.webp'

rng = np.random.default_rng(7)


def derau(sel):
    kecil = rng.random((H // sel + 3, W // sel + 3)).astype(np.float32)
    besar = Image.fromarray(kecil).resize(((W // sel + 3) * sel, (H // sel + 3) * sel), Image.BICUBIC)
    return np.asarray(besar, np.float32)[sel:sel + H, sel:sel + W]


def warna(*c):
    return np.array(c, np.float32)


def campur(a, b, n):
    return a + (b - a) * np.clip(n, 0, 1)[..., None]


def potong(folder, nama):
    """Potongan raster seluruh dunia untuk Nusantara, diperbesar ke ukuran peta."""
    im = Image.open(os.path.join(folder, nama))
    d = im.width / 360
    kotak = ((BARAT + 180) * d, (90 - UTARA) * d, (TIMUR + 180) * d, (90 - SELATAN) * d)
    return np.asarray(im.resize((W, H), Image.BICUBIC, box=kotak), np.float32)


def fitur(folder, nama):
    with open(os.path.join(folder, nama)) as f:
        for x in json.load(f)['features']:
            g = x['geometry']
            if g:
                yield x['properties'], g['type'], g['coordinates']


def titik(garis, skala):
    return [((b - BARAT) * 80 * skala, (UTARA - l) * 60 * skala) for b, l, *_ in garis]


def dekat(garis):
    bs, ls = [p[0] for p in garis], [p[1] for p in garis]
    return max(bs) >= BARAT - 1 and min(bs) <= TIMUR + 1 and max(ls) >= SELATAN - 1 and min(ls) <= UTARA + 1


def bidang(folder, berkas, skala=3):
    """Topeng poligon dengan tepi halus (dilukis lebih besar lalu diperkecil)."""
    im = Image.new('L', (W * skala, H * skala), 0)
    g = ImageDraw.Draw(im)
    for nama in berkas:
        for _, jenis, koordinat in fitur(folder, nama):
            for poligon in (koordinat if jenis == 'MultiPolygon' else [koordinat]):
                if not dekat(poligon[0]):
                    continue
                g.polygon(titik(poligon[0], skala), fill=255)
                for lubang in poligon[1:]:
                    g.polygon(titik(lubang, skala), fill=0)
    return np.asarray(im.resize((W, H), Image.LANCZOS), np.float32) / 255


def awan():
    """Segumpal awan putih lembut; di game dipakai untuk awan, bayangannya, dan asap gunung."""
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


def utama(folder):
    awan()
    darat = bidang(folder, ['ne_10m_land.geojson', 'ne_10m_minor_islands.geojson'])
    m = darat > .5
    ke_darat = ndimage.distance_transform_edt(~m).astype(np.float32)
    ke_laut = ndimage.distance_transform_edt(m).astype(np.float32)

    # ---------- daratan ----------
    lahan = potong(folder, 'NE2_HR_LC.tif')
    # Raster memberi warna putih untuk laut: pantai diisi dari daratan terdekat.
    laut_raster = lahan.min(axis=2) > 235
    laut_raster = ndimage.binary_dilation(laut_raster, iterations=4)
    _, (iy, ix) = ndimage.distance_transform_edt(laut_raster, return_indices=True)
    lahan = lahan[iy, ix]
    # Warna peta kertas yang pucat diubah ke warna hutan hujan seperti tampak dari angkasa:
    # makin hijau asalnya makin pekat, yang kekuningan (lahan terbuka, sabana) tetap terang.
    halus = ndimage.gaussian_filter(lahan, (3, 3, 0))
    gersang = np.clip((halus[..., 0] - halus[..., 2] + 8) / 62, 0, 1)
    terang_asal = np.clip((halus.mean(axis=2) - 140) / 80, 0, 1)
    tanah = campur(warna(34, 66, 36), warna(74, 102, 52), terang_asal * 1.3)
    tanah = campur(tanah, warna(138, 128, 84), gersang * 1.15 - .1)
    tanah += (lahan - ndimage.gaussian_filter(lahan, (9, 9, 0))) * .55

    sr = potong(folder, 'SR_HR.tif')
    relief = (sr - 206) / 70
    relief += (relief - ndimage.gaussian_filter(relief, 2.5)) * .9   # punggung dan jurang dipertegas
    kasar = ndimage.gaussian_filter(np.abs(sr - 206) / 40, 7)
    tanah = campur(tanah, warna(36, 58, 38), (kasar - .12) * 1.4)     # pegunungan berhutan lebih gelap
    tanah = campur(tanah, warna(104, 98, 78), (kasar - .62) * 1.6)    # puncak berbatu
    tanah = tanah * np.clip(1 + relief * .8, .52, 1.6)[..., None] * 1.14
    # tekstur tajuk hutan dan petak ladang yang halus, supaya tidak rata saat diperbesar
    butir = (derau(3) - .5) * 17 + (derau(7) - .5) * 12 + (derau(19) - .5) * 9
    tanah += butir[..., None] * warna(.8, 1, .55)
    ladang = np.clip((derau(29) + derau(9) * .4 - .92) * 3, 0, 1) * np.clip((.14 - kasar) * 12, 0, 1)
    tanah = campur(tanah, warna(112, 122, 68) + ((derau(5) - .5) * 40)[..., None], ladang * .55)
    # garis pantai berpasir tipis
    tanah = campur(tanah, warna(184, 172, 132), np.clip((2.6 - ke_laut) / 1.8, 0, 1) * .6)

    # ---------- air di daratan ----------
    s = 3
    im = Image.new('L', (W * s, H * s), 0)
    g = ImageDraw.Draw(im)
    for sifat, jenis, koordinat in fitur(folder, 'ne_10m_rivers_lake_centerlines.geojson'):
        pangkat = sifat.get('scalerank', 8)
        for garis in (koordinat if jenis == 'MultiLineString' else [koordinat]):
            if dekat(garis):
                g.line(titik(garis, s), fill=255, width=int(s * max(1.1, 2.8 - pangkat * .2)), joint='curve')
    sungai = np.asarray(im.resize((W, H), Image.LANCZOS), np.float32) / 255
    tanah = campur(tanah, warna(70, 122, 134), sungai)
    danau = bidang(folder, ['ne_10m_lakes.geojson'])
    tanah = campur(tanah, warna(22, 58, 88) + ((derau(23) - .5) * 10)[..., None], danau)

    # ---------- laut ----------
    dasar = potong(folder, 'OB_LR.tif') @ warna(.299, .587, .114)
    dalam = ndimage.gaussian_filter(np.clip((168 - dasar) / 22, 0, 1), 3)
    ukir = dasar - ndimage.gaussian_filter(dasar, 6)
    laut = campur(warna(31, 82, 112), warna(10, 36, 68), dalam)
    laut += (ukir * 1.7)[..., None] * warna(.6, .85, 1)
    jauh = ke_darat + (derau(24) - .5) * 16
    laut = campur(laut, warna(40, 98, 122), np.clip((34 - jauh) / 30, 0, 1) * .75)
    laut = campur(laut, warna(58, 130, 138), np.clip((11 - jauh) / 9, 0, 1) * (.35 + derau(31) * .7))
    laut += ((derau(3) - .5) * 4 + (derau(60) - .5) * 9)[..., None]
    laut = campur(laut, warna(176, 208, 204), np.clip(1 - np.abs(ke_darat - 1.5) / 1.6, 0, 1) * .4)

    hasil = campur(laut * 1.06, tanah, darat)
    Image.fromarray(np.clip(hasil, 0, 255).astype(np.uint8)).save(KELUAR, quality=82, method=6)
    print(KELUAR, W, H)


if __name__ == '__main__':
    utama(sys.argv[1])
