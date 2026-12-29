#!/usr/bin/env python3
"""Tekstur antarmuka buatan sendiri: kayu gelap dan lontar, bisa disambung tanpa jahitan.

Dari akar repositori (perlu numpy dan Pillow):
  python3 tools/buat_antarmuka.py
Hiasan lain (bingkai, ukiran sudut, kawung, tumpal, gunungan) digambar langsung di Hiasan.kt.
"""
import numpy as np
from PIL import Image

N = 384
KELUAR = 'app/src/main/assets/antarmuka'


def derau(benih, rx, ry):
    """Derau yang berulang mulus; [rx] dan [ry] = seberapa halus pada tiap arah (piksel)."""
    acak = np.random.default_rng(benih).normal(0, 1, (N, N))
    fy, fx = np.meshgrid(np.fft.fftfreq(N), np.fft.fftfreq(N), indexing='ij')
    saring = np.exp(-2 * (np.pi ** 2) * ((fx * rx) ** 2 + (fy * ry) ** 2))
    s = np.fft.ifft2(np.fft.fft2(acak) * saring).real
    return (s - s.mean()) / (s.std() + 1e-9)


def simpan(nama, warna):
    Image.fromarray(np.clip(warna, 0, 255).astype(np.uint8)).save(f'{KELUAR}/{nama}.webp', quality=90, method=6)


def kayu():
    y, x = np.mgrid[0:N, 0:N].astype(float)
    # Serat mendatar yang meliuk, ditambah pori halus.
    liuk = derau(1, 60, 26) * 9 + derau(2, 20, 9) * 2.2
    serat = np.sin((y + liuk) * 2 * np.pi * 26 / N) * 0.5 + np.sin((y + liuk * 1.7) * 2 * np.pi * 61 / N) * 0.3
    terang = serat * 0.55 + derau(3, 26, 1.1) * 0.42 + derau(4, 1.0, 1.0) * 0.16 + derau(5, 70, 40) * 0.5
    dasar = np.array([52, 34, 21], float)
    warna = dasar + terang[..., None] * np.array([11, 7.5, 4.5])
    # Sambungan papan: dua alur gelap berbibir terang.
    for garis in (0, N // 2):
        d = np.minimum((y - garis) % N, (garis - y) % N)
        warna *= (1 - 0.5 * np.exp(-(d / 1.6) ** 2))[..., None]
        warna += (np.exp(-(((y - garis) % N - 4) / 1.5) ** 2) * 13)[..., None] * np.array([1, 0.75, 0.45])
    simpan('kayu', warna)


def lontar():
    bercak = derau(11, 46, 46) * 0.55 + derau(12, 16, 16) * 0.3
    serat = derau(13, 34, 0.8) * 0.45 + derau(14, 0.8, 9) * 0.18 + derau(15, 0.7, 0.7) * 0.3
    warna = np.array([234, 217, 175], float) + bercak[..., None] * np.array([6, 6.5, 6]) + serat[..., None] * np.array([4.5, 5, 5])
    simpan('lontar', warna)


if __name__ == '__main__':
    kayu()
    lontar()
