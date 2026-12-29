"""Lagu menu utama: epik. Gendang perang, terompet, gesek, paduan suara (dibuat sendiri) dan gamelan.
Dipanggil oleh tools/buat_musik.py (kode 'menu'). Komposisi sendiri."""
import functools
import numpy as np
from buat_suara import R, simpan, lingkar
import buat_musik as m

K = 30 / 104          # detik per seperdelapan
BAR = 8
acak = np.random.default_rng(7)


def amplop(n, naik, turun):
    e = np.ones(n)
    a, b = min(n, int(R * naik)), min(n, int(R * turun))
    e[:a] = np.linspace(0, 1, a)
    e[n - b:] *= np.linspace(1, 0, b)
    return e


def deret(f, t, kuat, getar=0.0):
    """Jumlah harmonik; kuat(frekuensi, h) menentukan warnanya."""
    fase = 2 * np.pi * np.cumsum(f * (1 + getar * np.sin(2 * np.pi * 5.2 * t + acak.uniform(0, 6)))) / R
    s = np.zeros(len(t))
    for h in range(1, int(min(30, 7000 / f)) + 1):
        s += kuat(f * h, h) * np.sin(h * fase + acak.uniform(0, 6))
    return s


@functools.lru_cache(maxsize=None)
def terompet(nada, detik):
    t = m.waktu(detik)
    terang = np.clip(t / 0.09, 0.15, 1)
    s = sum(deret(m.hz(nada + d), t, lambda f, h: np.exp(-f / 2600) / h ** 0.6, 0.004) for d in (-0.07, 0.07))
    redup = deret(m.hz(nada), t, lambda f, h: (h == 1) * 1.0)
    return m.normal(s * terang + redup * 2 * (1 - terang)) * amplop(len(t), 0.05, 0.12)


@functools.lru_cache(maxsize=None)
def gesek(nada, detik, naik=0.18):
    t = m.waktu(detik)
    s = sum(deret(m.hz(nada + d), t, lambda f, h: 1 / h / (1 + (f / 2800) ** 3), 0.003) for d in (-0.13, 0, 0.12))
    return m.normal(s) * amplop(len(t), naik, min(0.25, detik * 0.4))


@functools.lru_cache(maxsize=None)
def kor(nada, detik):
    """Paduan suara 'aaa': harmonik dikuatkan di sekitar forman."""
    t = m.waktu(detik)
    forman = lambda f, h: (np.exp(-((f - 750) / 220) ** 2) + 0.55 * np.exp(-((f - 1150) / 260) ** 2)
                           + 0.2 * np.exp(-((f - 2700) / 400) ** 2) + 0.12 / h) / h ** 0.3
    s = sum(deret(m.hz(nada + d), t, forman, 0.009) for d in (-0.16, -0.05, 0.06, 0.17))
    return m.normal(s) * amplop(len(t), 0.25, 0.45)


def taiko(f=58.0):
    t = m.waktu(0.9)
    fase = 2 * np.pi * np.cumsum(f * (1 + 1.1 * np.exp(-t * 28))) / R
    s = np.sin(fase) * np.exp(-t * 5.5)
    s += np.convolve(acak.normal(0, 1, len(t)), np.ones(24) / 24, 'same') * np.exp(-t * 40) * 1.2
    return m.normal(np.tanh(s * 1.8)) * amplop(len(t), 0.002, 0.2)


def desir(detik):
    """Simbal yang menggulung naik menuju puncak."""
    t = m.waktu(detik)
    s = np.diff(acak.normal(0, 1, len(t) + 1))
    return m.normal(s) * (t / detik) ** 3 * amplop(len(t), 0.01, 0.04)


def gema(x, detik=2.2, basah=0.22):
    """Gema aula; melingkar, jadi ujung lagu menyambung ke awal."""
    t = m.waktu(detik)
    hasil = np.zeros_like(x)
    for k in range(2):
        ir = acak.normal(0, 1, len(t)) * np.exp(-t * 3.2)
        ir = np.convolve(ir, np.ones(6) / 6, 'same')
        ir[:int(R * 0.02)] = 0
        ir /= np.sqrt((ir ** 2).sum())
        basah_ = np.fft.irfft(np.fft.rfft(x[:, k]) * np.fft.rfft(ir, len(x)), len(x))
        hasil[:, k] = x[:, k] * (1 - basah) + basah_ * basah
    return hasil


# Tangga D: D E F A A# (mirip pelog, tetapi bisa diberi akor).
TANGGA = (0, 2, 3, 7, 8)
AKAR = 62
AKOR = {'Dm': (38, 50, 57, 62, 65), 'Bb': (34, 46, 53, 58, 62), 'C': (36, 48, 55, 60, 64),
        'F': (41, 53, 57, 60, 65), 'Gm': (43, 50, 55, 58, 62), 'A': (33, 45, 52, 57, 61)}

SERUAN = ["1 . . . 4 . . .", "4 . . . . . . .", "1 . . . 5 . . .", "4 . . . . . - -"]
A = ["1 . . 1 4 . . .", "5 . 4 . 3 . 4 .", "1' . . 5 4 . 3 2", "1 . . . . . - -"]
B = ["4 . . 4 1' . . .", "2' . 1' . 5 . . .", "1' . 2' . 3' . 2' 1'", "4' . . . . . . ."]
C = ["1' . . 4' . . 3' 2'", "1' . . 2' 1' . 5 .", "3' . . 2' 1' . 2' 3'", "4' . . . 1' . . ."]

# (frasa, akor per bar, lapisan yang berbunyi)
BENTUK = [
    (SERUAN, ('Dm', 'Dm', 'Bb', 'A'), 'seru gesek dentum'),
    (A, ('Dm', 'C', 'Bb', 'Dm'), 'gesek derap gendang terompet'),
    (A, ('Dm', 'C', 'Bb', 'Dm'), 'gesek derap gendang terompet kor saron'),
    (B, ('Gm', 'Bb', 'F', 'A'), 'gesek derap gendang rebab kor bonang naik'),
    (C, ('Dm', 'Bb', 'F', 'C'), 'gesek derap gendang perang terompet kor saron bonang'),
    (C, ('Dm', 'Bb', 'Gm', 'A'), 'gesek derap gendang perang terompet kor saron bonang serunai naik'),
    (SERUAN, ('Dm', 'Dm', 'Bb', 'A'), 'gendang perang seru dentum'),
    (C, ('Dm', 'Bb', 'F', 'C'), 'gesek derap gendang perang terompet kor saron bonang serunai'),
    (A, ('Dm', 'C', 'Bb', 'A'), 'gesek derap gendang perang terompet kor saron naik'),
]


TENAGA = (1.0, 0.62, 0.74, 0.82, 1.05, 1.12, 0.85, 1.12, 0.95)


def rakit_menu():
    isi = []

    def t(langkah, s, kuat, letak=0.0):
        naik = TENAGA[min(int(langkah // (4 * BAR)), len(TENAGA) - 1)]  # bagian awal ditahan supaya puncaknya terasa
        isi.append((max(0.0, langkah * K + acak.uniform(-0.004, 0.004)), s, kuat * naik * acak.uniform(0.93, 1.07), letak))

    for ke, (frasa, akor, lapis) in enumerate(BENTUK):
        lapis = set(lapis.split())
        for i, (baris, nama) in enumerate(zip(frasa, akor)):
            a = (ke * 4 + i) * BAR
            nada = m.baca_lagu(baris, TANGGA, AKAR)
            bass, *atas = AKOR[nama]
            if 'gesek' in lapis:
                for j, n in enumerate(atas):
                    t(a, gesek(n, BAR * K + 0.2), 0.09, (j - 1.5) * 0.4)
                t(a, gesek(bass, BAR * K + 0.1), 0.2)
            if 'derap' in lapis:  # ostinato pendek yang mendorong
                for j, x in enumerate((0, 0, 2, 0, 0, 2, 3, 2)):
                    t(a + j, gesek(atas[min(x, len(atas) - 1)] - (12 if x == 0 else 0), K * 0.8, 0.01), 0.19 if j in (0, 3, 6) else 0.12, -0.3)
            for j, p, n in nada:
                d = p * K + 0.1
                if 'terompet' in lapis:
                    t(a + j, terompet(n - 12, d), 0.27, -0.15)
                    t(a + j, terompet(n, d), 0.17, 0.2)
                if 'seru' in lapis:
                    t(a + j, terompet(n - 12, d), 0.34, -0.25)
                    t(a + j, terompet(n - 5, d), 0.18, 0.3)
                if 'rebab' in lapis:
                    t(a + j, m.rebab(n, d), 0.3, -0.2)
                    t(a + j, gesek(n, d, 0.05), 0.14, 0.25)
                if 'saron' in lapis:
                    t(a + j, m.saron(n, p * K), 0.17, 0.4)
                if 'serunai' in lapis:
                    t(a + j, m.serunai(n, d), 0.11, 0.1)
            if 'bonang' in lapis:
                for j in range(BAR * 2):
                    t(a + j / 2, m.bonang(atas[(j % 4) % len(atas)] + 12, K * 0.7), 0.06 if j % 2 else 0.09, 0.5 if j % 2 else -0.5)
            if 'kor' in lapis:
                for j, n in enumerate(atas[1:]):
                    t(a, kor(n + (12 if n < 55 else 0), BAR * K + 0.3), 0.12, (j - 1) * 0.55)
            if 'gendang' in lapis:
                for j, k in ((0, 0.75), (3, 0.5), (4, 0.62), (6.5, 0.3), (7, 0.42)):
                    t(a + j, taiko(58), k)
                for j in (2, 6):
                    t(a + j, m.pukul('tak'), 0.3, 0.25)
                for j in (1, 1.5, 3.5, 5, 5.5):
                    t(a + j, m.pukul('tepak'), 0.16, -0.35)
            if 'perang' in lapis:
                for j in (0, 4):
                    t(a + j, m.pukul('bedug'), 0.5)
                for j in range(BAR * 2):
                    t(a + j / 2, m.pukul('rendah'), 0.2 if j % 4 == 0 else 0.09, 0.45 if j % 2 else -0.45)
            if 'dentum' in lapis and i in (0, 2):
                t(a, taiko(44), 0.95)
                t(a, m.pukul('bedug'), 0.6)
            if i == 0:
                t(a, m.gong_besar(38), 0.6)
                t(a, taiko(46), 0.8)
            if i == 3:
                if 'naik' in lapis:  # gulungan gendang dan simbal menuju bagian berikutnya
                    t(a, desir(BAR * K), 0.22)
                    for j in range(BAR * 2):
                        t(a + j / 2, taiko(75), 0.1 + 0.5 * (j / 15) ** 2, 0.3 if j % 2 else -0.3)
                else:
                    for j in (6, 6.5, 7, 7.5):
                        t(a + j, taiko(66), 0.45)

    detik = len(BENTUK) * 4 * BAR * K
    x = gema(lingkar(isi, detik))
    simpan('musik_menu', np.tanh(x), 0.95, 3)
    print(f'menu: {detik:.1f} detik')
