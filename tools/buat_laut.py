#!/usr/bin/env python3
"""Tekstur buatan sendiri, bisa disambung tanpa jahitan: warna dasar laut, kilau puncak riak, dan bayangan awan.

Dari akar repositori (perlu numpy dan Pillow):
  python3 tools/buat_laut.py
Geraknya diatur di app/.../LukisLaut.kt dan LukisSuasana.kt.
"""
import numpy as np
from PIL import Image

N = 512
KELUAR = 'app/src/main/assets/laut'


def derau(benih, rx, ry):
    """Derau yang berulang mulus; [rx] dan [ry] = seberapa halus pada tiap arah (piksel)."""
    acak = np.random.default_rng(benih).normal(0, 1, (N, N))
    fy, fx = np.meshgrid(np.fft.fftfreq(N), np.fft.fftfreq(N), indexing='ij')
    saring = np.exp(-2 * (np.pi ** 2) * ((fx * rx) ** 2 + (fy * ry) ** 2))
    s = np.fft.ifft2(np.fft.fft2(acak) * saring).real
    return (s - s.mean()) / (s.std() + 1e-9)


def dasar():
    alun = derau(1, 44, 24) * 0.6 + derau(2, 16, 9) * 0.35 + derau(3, 5, 3) * 0.16
    warna = np.array([29, 88, 116], float) + alun[..., None] * np.array([5, 11, 12])
    Image.fromarray(np.clip(warna, 0, 255).astype(np.uint8)).save(f'{KELUAR}/dasar.webp', quality=92, method=6)


def kilau():
    """Puncak riak: garis tinggi nol dari derau yang memanjang, jadi melengkung dan terputus alami."""
    liuk = derau(11, 24, 9) + derau(12, 9, 4) * 0.35
    garis = np.exp(-(liuk / 0.13) ** 2)
    putus = np.clip(derau(13, 26, 18) * 0.9 - 0.15, 0, 1)
    percik = np.clip(derau(14, 2.4, 1.1) - 2.4, 0, 1) * np.clip(derau(15, 30, 30), 0, 1)
    alfa = np.clip(garis * putus * 150 + percik * 200, 0, 190)
    a = np.zeros((N, N, 4), np.uint8)
    a[..., :3] = (196, 232, 236)
    a[..., 3] = alfa.astype(np.uint8)
    Image.fromarray(a).save(f'{KELUAR}/kilau.webp', lossless=True, method=6)


def awan():
    gumpal = derau(21, 46, 34) + derau(22, 18, 14) * 0.45 + derau(23, 7, 6) * 0.15
    a = np.zeros((N, N, 4), np.uint8)
    a[..., :3] = (6, 18, 34)
    a[..., 3] = (np.clip((gumpal - 0.35) / 1.1, 0, 1) * 70).astype(np.uint8)
    Image.fromarray(a).save(f'{KELUAR}/awan.webp', quality=80, method=6)


if __name__ == '__main__':
    awan()
    dasar()
    kilau()
