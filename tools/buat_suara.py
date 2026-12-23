#!/usr/bin/env python3
"""Membuat semua suara game (karya sendiri, disintesis; tanpa rekaman dari luar).

Perlu numpy dan ffmpeg. Jalankan dari akar repositori: python3 tools/buat_suara.py
"""
import os, subprocess, wave, tempfile
import numpy as np

KELUAR = 'app/src/main/assets/suara'
R = 22050
acak = np.random.default_rng(7)


def t(detik):
    return np.arange(int(R * detik)) / R

def reda(detik, cepat, naik=0.003):
    """Amplop: naik sekejap lalu meluruh."""
    w = t(detik)
    return np.minimum(1, w / naik) * np.exp(-w * cepat)

def bising(detik, halus=1):
    n = acak.uniform(-1, 1, int(R * detik))
    return np.convolve(n, np.ones(halus) / halus, 'same') if halus > 1 else n

def nada(f, detik, fase=0):
    return np.sin(2 * np.pi * f * t(detik) + fase)

def bilah(f, detik, cepat=3.0):
    """Bilah logam (saron/gender): parsial tidak selaras, yang tinggi lebih cepat hilang."""
    s = 0
    for kali, kuat, lama in ((1, 1.0, 1), (1.003, 0.6, 1), (2.76, 0.45, 2.2), (5.4, 0.2, 4)):
        s = s + kuat * nada(f * kali, detik) * reda(detik, cepat * lama)
    return s

def gong(f=73.0, detik=3.0):
    s = 0
    for kali, kuat in ((1, 1.0), (1.012, 0.8), (2.02, 0.35), (2.74, 0.2), (3.8, 0.12)):
        s = s + kuat * nada(f * kali, detik) * reda(detik, 1.1 * kali ** 0.6, 0.02)
    return s

def gendang(f=110.0, detik=0.35):
    w = t(detik)
    geser = f * (1 + 1.2 * np.exp(-w * 30))
    return np.sin(2 * np.pi * np.cumsum(geser) / R) * reda(detik, 12) + 0.25 * bising(detik, 3) * reda(detik, 60)

def campur(*bagian):
    """bagian = (detik mulai, sinyal, kuat)."""
    panjang = max(int(R * m) + len(s) for m, s, _ in bagian)
    hasil = np.zeros(panjang)
    for m, s, k in bagian:
        a = int(R * m)
        hasil[a:a + len(s)] += s * k
    return hasil

def simpan(nama, s, puncak=0.8):
    s = s / (np.abs(s).max() + 1e-9) * puncak
    ekor = int(R * 0.008)
    s[-ekor:] *= np.linspace(1, 0, ekor)
    with tempfile.NamedTemporaryFile(suffix='.wav') as f:
        with wave.open(f.name, 'wb') as w:
            w.setnchannels(1); w.setsampwidth(2); w.setframerate(R)
            w.writeframes((s * 32767).astype('<i2').tobytes())
        subprocess.run(['ffmpeg', '-v', 'error', '-y', '-i', f.name, '-c:a', 'libvorbis', '-q:a', '3',
                        '-map_metadata', '-1', '-fflags', '+bitexact', f'{KELUAR}/{nama}.ogg'], check=True)


def efek():
    # kerja
    simpan('tebang', campur((0, bising(0.12, 4) * reda(0.12, 45), 1.0), (0, nada(170, 0.15) * reda(0.15, 30), 0.9),
                            (0, nada(410, 0.08) * reda(0.08, 55), 0.4)))
    simpan('tambang', campur((0, bising(0.05) * reda(0.05, 90), 0.5), (0, bilah(1380, 0.22, 16), 0.7)))
    simpan('petik', campur((0, bising(0.1, 2) * reda(0.1, 30, 0.02), 1.0), (0.07, bising(0.08, 2) * reda(0.08, 40, 0.01), 0.7)), 0.5)
    simpan('bangun', campur((0, nada(330, 0.1) * reda(0.1, 45), 1.0), (0, bising(0.05, 3) * reda(0.05, 80), 0.8),
                            (0, nada(760, 0.06) * reda(0.06, 70), 0.3)))
    # tempur
    simpan('pukul', campur((0, bising(0.12, 2) * reda(0.12, 38), 0.8), (0.004, bilah(910, 0.2, 18), 0.6),
                           (0, nada(95, 0.12) * reda(0.12, 30), 0.8)))
    w = t(0.45)
    seru = sum(np.sin(2 * np.pi * np.cumsum(300 * k * (1 - 0.5 * w / 0.45)) / R) / k for k in (1, 2, 3))
    simpan('gugur', campur((0, seru * reda(0.45, 8, 0.02), 0.6), (0.3, gendang(80, 0.25), 0.8)), 0.6)
    simpan('roboh', campur((0, bising(1.4, 14) * reda(1.4, 3, 0.03), 1.0), (0, gendang(60, 0.6), 0.9),
                           (0.25, gendang(75, 0.4), 0.6), (0.55, bising(0.5, 6) * reda(0.5, 9), 0.6)))
    # tanda
    simpan('bangunan_selesai', campur((0, bilah(523, 0.7, 5), 1), (0.14, bilah(784, 0.8, 5), 1)), 0.6)
    simpan('unit_jadi', campur((0, gendang(150, 0.2), 1), (0.1, bilah(659, 0.6, 6), 0.8)), 0.6)
    simpan('diserang', campur(*[(i * 0.28, gong(196, 0.8), 1) for i in range(3)], (0, gendang(70, 0.4), 0.8)))
    simpan('zaman', campur((0, gong(), 1.0), *[(0.25 + i * 0.18, bilah(f, 1.4, 2.6), 0.5)
                           for i, f in enumerate((294, 349, 392, 440, 523, 587))]))
    simpan('menang', campur(*[(i * 0.2, bilah(f, 1.5, 2.2), 0.6) for i, f in enumerate((392, 440, 523, 587, 698, 784))],
                            (1.2, gong(98), 1.0), *[(i * 0.2, gendang(130, 0.25), 0.5) for i in range(6)]))
    simpan('kalah', campur(*[(i * 0.42, bilah(f, 1.6, 2.0), 0.6) for i, f in enumerate((440, 392, 311, 262))],
                           (1.7, gong(55, 3.0), 1.0)))
    simpan('pilih', bilah(880, 0.14, 24), 0.35)


def musik():
    """Gending pendek bergaya gamelan (laras mirip slendro), berulang tanpa sambungan."""
    laras = [1.0, 1.149, 1.32, 1.516, 1.741]
    f = lambda n: 262 * 2 ** (n // 5) * laras[n % 5]
    ketuk = 0.55
    balungan = [0, 2, 1, 3, 2, 4, 3, 2,  1, 3, 2, 0, 1, 2, 0, 0,
                3, 4, 5, 4, 3, 2, 3, 1,  2, 4, 3, 2, 1, 0, 1, 0]
    bagian = []
    for ulang in range(2):
        for i, n in enumerate(balungan):
            w = (ulang * len(balungan) + i) * ketuk
            bagian.append((w, bilah(f(n), 2.0, 2.4), 0.34))
            # hiasan dua kali lebih cepat, hanya pada putaran kedua
            if ulang:
                bagian.append((w, bilah(f(n + 5), 0.8, 7), 0.12))
                bagian.append((w + ketuk / 2, bilah(f(balungan[(i + 1) % len(balungan)] + 5), 0.8, 7), 0.12))
            if i % 8 == 7:
                bagian.append((w, gong(65 if i % 16 == 15 else 98, 3.5), 0.4))
            if i % 2 == 0:
                bagian.append((w, gendang(95), 0.14))
            elif i % 4 == 3:
                bagian.append((w + ketuk / 2, gendang(170, 0.2), 0.1))
    s = campur(*bagian)
    n = int(R * ketuk * len(balungan) * 2)
    # Gema yang melewati ujung dilipat ke awal supaya ulangannya mulus.
    lipat = s[:n].copy()
    lipat[:len(s) - n] += s[n:]
    lipat = lipat / np.abs(lipat).max() * 0.7
    with tempfile.NamedTemporaryFile(suffix='.wav') as g:
        with wave.open(g.name, 'wb') as w:
            w.setnchannels(1); w.setsampwidth(2); w.setframerate(R)
            w.writeframes((lipat * 32767).astype('<i2').tobytes())
        subprocess.run(['ffmpeg', '-v', 'error', '-y', '-i', g.name, '-c:a', 'libvorbis', '-q:a', '3',
                        '-map_metadata', '-1', '-fflags', '+bitexact', f'{KELUAR}/musik.ogg'], check=True)


if __name__ == '__main__':
    os.makedirs(KELUAR, exist_ok=True)
    efek()
    musik()
