#!/usr/bin/env python3
"""Kapal, dermaga, dan kawanan ikan.

Bentuknya mengikuti catatan tentang perahu Nusantara: jung berlambung papan dengan layar tanja
(persegi miring) di dua tiang, lancaran yang ramping dan didayung, dan cetbang di geladak. Ukuran
dan hiasannya rekaan. Kain layar, panji, dan pakaian diwarnai game menurut kerajaannya.
Dari akar repositori: python3 tools/gambar_kapal.py [awal nama ...]
"""
import math, multiprocessing, os, random, sys
import numpy as np
from PIL import Image, ImageDraw, ImageFilter

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from buat_gambar import (KELUAR, PAKAIAN, TINGGI_Z, UBIN_L, UBIN_T, Model, anyaman, atap_pelana, papan, render, silang, tulis,
                         warga, warnai, R)

DAYUNG = 8      # bingkai satu kayuhan
RENANG = 16     # bingkai satu putaran kawanan ikan
KAYU, TUA, MUDA, TALI = (142, 96, 58), (92, 62, 38), (186, 140, 88), (206, 184, 140)
LAYAR, KULIT, PERUNGGU = (232, 218, 184), (188, 128, 88), (170, 122, 58)
LOGAM = {'sriwijaya': (236, 188, 70), 'melayu': (214, 214, 224)}


# ---------- bagian-bagian kapal, haluan ke +x, z = 0 di permukaan air ----------
class Lambung:
    """Lambung papan sepanjang [p], selebar [l]; tinggi [t] di tengah, naik di [haluan] dan [buritan]."""
    def __init__(self, p, l, t, haluan, buritan, gemuk=0.62):
        self.p, self.l, self.t, self.haluan, self.buritan, self.gemuk = p, l, t, haluan, buritan, gemuk

    def separuh(self, u):
        """Separuh lebar di bagian u (0 buritan, 1 haluan)."""
        v = abs(2 * u - 1) ** (2.0 if u < 0.5 else 1.7)
        return self.l / 2 * max(0.02, (1 - v) ** self.gemuk) if v < 1 else self.l / 2 * 0.02

    def tepi(self, u):
        """Tinggi tepi atas lambung."""
        v = 2 * u - 1
        return self.t + (self.haluan if v > 0 else self.buritan) * abs(v) ** 2.6

    def titik(self, u, sisi, f):
        """f = 0 di garis air, 1 di tepi atas. Haluan dan buritan condong ke luar."""
        v = 2 * u - 1
        condong = 0.88 + 0.12 * f
        lebar = self.separuh(u) * (0.7 + 0.3 * f ** 0.7)
        return np.array((v * self.p / 2 * condong, sisi * lebar, self.tepi(u) * f))

    def gambar(self, m, w, n=18, papan_=5, geladak=0.72, bibir=TUA, acak=None):
        acak = acak or random.Random(3)
        nada = [acak.uniform(0.86, 1.14) for _ in range(papan_)]
        for i in range(n):
            a, b = i / n, (i + 1) / n
            for s in (-1, 1):
                for k in range(papan_):
                    f, g = k / papan_, (k + 1) / papan_
                    m.segiempat(self.titik(a, s, f), self.titik(b, s, f), self.titik(b, s, g - 0.02), self.titik(a, s, g - 0.02), warnai(w, nada[k]))
                    m.segiempat(self.titik(a, s, g - 0.02), self.titik(b, s, g - 0.02), self.titik(b, s, g), self.titik(a, s, g), warnai(w, 0.55))
                m.batang(self.titik(a, s, 1), self.titik(b, s, 1), 0.016, bibir, 5)
            # geladak
            za, zb = self.tepi(a) * geladak, self.tepi(b) * geladak
            pa, pb = self.titik(a, 1, geladak), self.titik(b, 1, geladak)
            m.segiempat((pa[0], -pa[1], za), (pb[0], -pb[1], zb), (pb[0], pb[1], zb), (pa[0], pa[1], za), warnai(MUDA, 0.94 if i % 2 else 1.06))
        for u, s in ((0, -1), (1, 1)):      # linggi
            m.batang(self.titik(u, 0, 0), self.titik(u, 0, 1) + (s * 0.02, 0, 0.03), 0.03, bibir, 7)

    def z(self, x, geladak=0.72):
        return self.tepi(min(1, max(0, x / self.p + 0.5))) * geladak

    def garis_air(self, lebih=0.0):
        """Tapak lambung di permukaan air, untuk bayangan dan buih."""
        t = [self.titik(i / 20, s, 0) for s in (1, -1) for i in (range(21) if s > 0 else range(20, -1, -1))]
        return [(p[0] * (1 + lebih / (self.p / 2)), p[1] + math.copysign(lebih * 0.8, p[1])) for p in t]


def tanja(m, x, kaki, tinggi, l, t, kain, buka=1.0, serong=0.62, miring=0.2, tiang=0.03, isi=0.16):
    """Tiang dan layar tanja di x: persegi miring di antara dua bilah bambu. buka = 0 digulung."""
    m.batang((x, 0, kaki), (x, 0, tinggi), tiang, TUA, 8)
    for y in (-0.13, 0.13):     # tali laberang
        m.batang((x, 0, tinggi * 0.93), (x - 0.12, y * 2.1, kaki + 0.03), 0.006, TALI, 4)
    c, s = math.cos(serong), math.sin(serong)
    def di(u, v):
        """u sepanjang bilah (0..1), v dari bilah bawah (0) ke atas (1)."""
        a = (u - 0.42) * l
        b = v * t
        gembung = isi * math.sin(math.pi * u) ** 0.8 * math.sin(math.pi * min(1, v * 0.9 + 0.05))
        mendatar = a * math.cos(miring) - b * math.sin(miring) * 0.35
        return np.array((x + 0.03 + mendatar * s + gembung * c, mendatar * c - gembung * s, tinggi * 0.94 - t + b + a * math.sin(miring)))
    if buka <= 0:       # digulung pada bilahnya, diturunkan separuh
        a, b = di(0, 0.35), di(1, 0.35)
        m.batang(a, b, 0.05, LAYAR, 8)
        for k in range(1, 8):
            p = a + (b - a) * k / 8
            m.bola(*p, 0.055, 0.055, 0.056, kain if k % 2 else TALI, 7, 5)
        return
    n, k = 12, 8
    for i in range(n):
        for j in range(k):
            w = kain if i in (2, 3, 8, 9) else LAYAR
            if j == k - 1 or j == 0: w = kain
            m.segiempat(di(i / n, j / k), di((i + 1) / n, j / k), di((i + 1) / n, (j + 1) / k), di(i / n, (j + 1) / k),
                        warnai(w, (1.06 if w is LAYAR else 1.1) + 0.07 * (i % 2)))
    for v in (0, 1):
        for i in range(n):
            m.batang(di(i / n, v), di((i + 1) / n, v), 0.02, MUDA, 5)
    m.batang(di(0, 0), (x - 0.5, 0, kaki + 0.06), 0.006, TALI, 4)

def panji(m, x, y, z, tinggi, kain, logam, besar=1.0):
    m.batang((x, y, z), (x, y, z + tinggi), 0.012, TUA, 5)
    m.bola(x, y, z + tinggi, 0.022, 0.022, 0.03, logam, 6, 5)
    n = 5
    for i in range(n):
        a, b = i / n, (i + 1) / n
        g = lambda t: (x - 0.34 * besar * t, y + 0.035 * math.sin(t * 6), z + tinggi - 0.03)
        p, q = g(a), g(b)
        m.segiempat(p, q, (q[0], q[1], q[2] - 0.17 * besar * (1 - b * 0.55)), (p[0], p[1], p[2] - 0.17 * besar * (1 - a * 0.55)), kain)

def awak(m, x, y, z, kerajaan, hadap=0.0, ukuran=0.72, **k):
    """Seorang awak di geladak, memakai badan orang yang sama dengan di darat."""
    o = warga(0, kerajaan, **k)
    o.putar(hadap)
    m.tri += [(p * ukuran + np.array((x, y, z)), w) for p, w in o.tri]

def pendayung(m, x, y, z, sisi, saat, kain, jauh=0.3):
    """Orang duduk mengayuh di sisi kapal. saat = 0..1 dalam satu kayuhan; None = diam."""
    a = 0 if saat is None else saat * math.tau
    maju = 0.075 * math.cos(a)
    celup = 0.0 if saat is None else max(0, math.sin(a)) * 0.1
    m.kerucut(x, y, z, 0.065, 0.05, 0.15, kain, 8, (maju * 0.5, 0))
    m.kerucut(x + maju * 0.5, y, z + 0.13, 0.05, 0.055, 0.08, KULIT, 8, (maju * 0.3, 0))
    m.bola(x + maju * 0.8, y, z + 0.27, 0.045, 0.045, 0.052, KULIT, 8, 6)
    m.kerucut(x + maju * 0.8, y, z + 0.285, 0.05, 0.035, 0.035, kain, 8)
    tangan = np.array((x + 0.09 + maju, y + sisi * 0.06, z + 0.17))
    ujung = np.array((x + 0.02 - maju * 2.2, y + sisi * jauh, -0.03 + celup))
    m.batang((x + maju * 0.7, y + sisi * 0.05, z + 0.2), tangan, 0.017, KULIT, 5)
    m.batang(tangan + (0, -sisi * 0.03, 0.03), ujung, 0.011, MUDA, 5)
    arah = (ujung - tangan) / np.linalg.norm(ujung - tangan)
    for d in (-0.024, 0.024):
        m.segiempat(ujung - arah * 0.12 + (d, 0, 0), ujung - arah * 0.12, ujung, ujung + (d * 0.7, 0, 0), MUDA)

def rumah_geladak(m, x0, x1, y, z, tinggi, w, atap, melayu, logam):
    """Rumah geladak beratap daun."""
    m.kotak(x0, -y, z, x1, y, z + tinggi, w)
    anyaman(m, x0, -y, x1, y, z, z + tinggi, w)
    for yy in (-1, 1):
        m.kotak((x0 + x1) / 2 - 0.06, yy * y, z + tinggi * 0.35, (x0 + x1) / 2 + 0.06, yy * (y + 0.012), z + tinggi * 0.8, (48, 32, 22))
    bubung = z + tinggi + 0.17
    n = 6
    for i in range(n):
        a, b = x0 - 0.06 + (x1 - x0 + 0.12) * i / n, x0 - 0.06 + (x1 - x0 + 0.12) * (i + 1) / n
        lengkung = lambda x: 0.07 * ((x - (x0 + x1) / 2) / ((x1 - x0) / 2)) ** 2
        for s in (-1, 1):
            m.segiempat((a, s * (y + 0.05), z + tinggi - 0.02), (b, s * (y + 0.05), z + tinggi - 0.02), (b, 0, bubung + lengkung(b)), (a, 0, bubung + lengkung(a)), warnai(atap, 0.9 + 0.16 * (i % 2)))
        m.batang((a, 0, bubung + lengkung(a)), (b, 0, bubung + lengkung(b)), 0.018, logam, 5)
    for x in (x0, x1):
        m.segitiga((x, -y, z + tinggi), (x, y, z + tinggi), (x, 0, bubung), warnai(w, 0.8))

def kemudi(m, lambung, melayu=False):
    """Dua kemudi samping di buritan, ciri perahu Nusantara."""
    x = -lambung.p / 2 * 0.72
    for s in (-1, 1):
        y = lambung.separuh(0.14) + 0.03
        z = lambung.tepi(0.14)
        m.batang((x - 0.04, s * y, z + 0.12), (x - 0.14, s * (y + 0.03), 0.02), 0.018, TUA, 6)
        m.segiempat((x - 0.09, s * (y + 0.02), 0.16), (x - 0.17, s * (y + 0.02), 0.14), (x - 0.21, s * (y + 0.03), -0.02), (x - 0.1, s * (y + 0.03), -0.02), KAYU)

def ukiran_haluan(m, lambung, logam, kain, melayu):
    """Kepala haluan: sulur melengkung (Sriwijaya) atau paruh burung (Melayu)."""
    p = lambung.titik(1, 0, 1)
    if melayu:
        m.batang(p, p + (0.13, 0, 0.1), 0.035, TUA, 7); m.kerucut(p[0] + 0.12, 0, p[2] + 0.07, 0.045, 0.03, 0.08, logam, 8)
        m.batang(p + (0.14, 0, 0.12), p + (0.24, 0, 0.09), 0.018, logam, 6)
    else:
        t = [p + np.array(d) for d in ((0, 0, 0), (0.07, 0, 0.1), (0.07, 0, 0.21), (0.0, 0, 0.27), (-0.06, 0, 0.22), (-0.03, 0, 0.17))]
        for a, b, r in zip(t, t[1:], (0.035, 0.032, 0.028, 0.023, 0.018)):
            m.batang(a, b, r, logam, 7); m.bola(*b, r, r, r, logam, 7, 5)
    q = lambung.titik(0, 0, 1)
    m.batang(q, q + (-0.06, 0, 0.13), 0.028, TUA, 6); m.bola(q[0] - 0.06, 0, q[2] + 0.15, 0.035, 0.035, 0.035, logam, 7, 5)
    for s in (-1, 1):       # sepasang mata di haluan
        e = lambung.titik(0.9, s, 0.68)
        m.bola(*e, 0.035, 0.018, 0.035, (240, 236, 224), 8, 6)
        m.bola(e[0] + 0.006, e[1] + s * 0.012, e[2], 0.017, 0.012, 0.017, (26, 20, 18), 6, 5)

def cetbang(m, x, y, z, arah):
    """Meriam perunggu kecil di atas cagak."""
    c, s = math.cos(arah), math.sin(arah)
    m.batang((x, y, z), (x, y, z + 0.13), 0.022, TUA, 6)
    a, b = np.array((x - c * 0.12, y - s * 0.12, z + 0.15)), np.array((x + c * 0.17, y + s * 0.17, z + 0.18))
    m.batang(a, b, 0.036, PERUNGGU, 9)
    for t in (0.05, 0.5, 0.97):
        p = a + (b - a) * t
        m.batang(p - (b - a) * 0.03, p + (b - a) * 0.03, 0.046, warnai(PERUNGGU, 1.2), 9)
    m.batang(b, b + (b - a) * 0.01, 0.022, (30, 24, 20), 7)


# ---------- kapal ----------
def perahu(kerajaan, fase=0, jala=None):
    """Perahu nelayan bercadik satu orang. fase 1..8 mengayuh; jala = 0..3 menebar dan menarik jala."""
    m = Model()
    kain, selempang, _, ikat = PAKAIAN[kerajaan]
    l = Lambung(1.25, 0.26, 0.15, 0.16, 0.14, 0.7)
    l.gambar(m, KAYU, 14, 3, 0.5)
    for x in (-0.3, 0.26):      # cadik di kedua sisi
        for s in (-1, 1):
            m.batang((x, 0, 0.17), (x, s * 0.3, 0.16), 0.013, MUDA, 5); m.batang((x, s * 0.3, 0.16), (x, s * 0.4, 0.03), 0.013, MUDA, 5)
    for s in (-1, 1):
        m.batang((-0.46, s * 0.4, 0.02), (0.44, s * 0.4, 0.02), 0.026, (214, 192, 128), 7)
    m.kerucut(-0.12, 0, 0.09, 0.075, 0.09, 0.1, (178, 138, 80), 9)     # keranjang ikan
    for k in range(5):
        m.bola(-0.12 + 0.05 * math.cos(k * 1.3), 0.05 * math.sin(k * 1.3), 0.2, 0.05, 0.02, 0.018, (176, 196, 210), 6, 4)
    if jala is None:
        pendayung(m, -0.38, 0, 0.09, 1 if fase in (0, 1, 2, 3, 4) else -1, None if fase == 0 else (fase - 1) % 4 / 4, kain, 0.26)
        m.bola(0.24, 0, 0.13, 0.13, 0.07, 0.035, (222, 214, 190), 8, 5)      # jala terlipat
    else:
        orang = warga(0, kerajaan, aksi='petik' if jala == 3 else None)
        m.tri += [(p * 0.72 + np.array((0.16, 0, 0.1)), w) for p, w in orang.tri]
        if jala in (1, 2):
            pusat = np.array((0.78 + 0.1 * jala, 0, 0.42 - 0.2 * jala)); r = 0.24 + 0.06 * jala
            for i in range(12):
                a, b = math.tau * i / 12, math.tau * (i + 1) / 12
                p, q = pusat + (r * math.cos(a), r * math.sin(a), -0.1), pusat + (r * math.cos(b), r * math.sin(b), -0.1)
                m.batang(pusat, p, 0.007, (238, 232, 214), 4); m.batang(p, q, 0.01, (238, 232, 214), 4)
                m.batang(pusat + (p - pusat) * 0.55, pusat + (q - pusat) * 0.55, 0.006, (238, 232, 214), 4)
            m.batang(pusat, (0.3, 0, 0.42), 0.007, TALI, 4)
        else:
            m.batang((0.34, 0, 0.36), (0.72, 0, 0.0), 0.02 if jala == 3 else 0.009, (228, 222, 200), 5)
    return m, l

def jung(kerajaan, layar=True, perang=False):
    """Jung dua tiang. perang = berpagar geladak dan bercetbang."""
    m = Model()
    kain, _, _, _ = PAKAIAN[kerajaan]
    melayu, logam = kerajaan == 'melayu', LOGAM[kerajaan]
    badan = (112, 72, 46) if perang else (150, 102, 60)
    l = Lambung(2.75, 0.86, 0.42, 0.3, 0.36, 0.52) if perang else Lambung(2.5, 0.88, 0.36, 0.26, 0.3, 0.5)
    l.gambar(m, badan, 20, 6, 0.74)
    for s in (-1, 1):       # lajur berwarna kerajaan di bawah tepi
        for i in range(2, 18):
            a, b = i / 20, (i + 1) / 20
            p, q = l.titik(a, s, 0.8), l.titik(b, s, 0.8)
            r, t = l.titik(a, s, 0.93), l.titik(b, s, 0.93)
            d = np.array((0, s * 0.006, 0))
            m.segiempat(p + d, q + d, t + d, r + d, kain)
    ukiran_haluan(m, l, logam, kain, melayu)
    kemudi(m, l)
    z = l.z(-0.75)
    rumah_geladak(m, -0.98, -0.5, 0.27, z, 0.24, (188, 150, 92), (112, 88, 60) if melayu else (150, 112, 62), melayu, logam)
    awak(m, -1.12 if perang else -1.02, 0.02, l.z(-1.02) + 0.02, kerajaan)
    tanja(m, 0.42, l.z(0.42), 1.95 if perang else 1.8, 1.45, 0.98, kain, layar)
    tanja(m, -0.3, l.z(-0.3), 1.62 if perang else 1.5, 1.12, 0.74, kain, layar, tiang=0.026, isi=0.12)
    panji(m, -1.2 if perang else -1.12, 0, l.tepi(0.04), 0.62, kain, logam, 1.1)
    if perang:
        for i in range(3, 17):      # pagar papan dan perisai di sepanjang tepi
            u = i / 20
            for s in (-1, 1):
                p, q = l.titik(u, s, 1), l.titik(u + 0.05, s, 1)
                m.segiempat(p, q, q + (0, 0, 0.1), p + (0, 0, 0.1), warnai(badan, 1.25 if i % 2 else 1.05))
                if i % 3 == 0:
                    e = (p + q) / 2 + (0, s * 0.02, 0.05)
                    m.bola(*e, 0.075, 0.02, 0.075, kain, 9, 6); m.bola(e[0], e[1] + s * 0.015, e[2], 0.025, 0.018, 0.025, logam, 6, 5)
        cetbang(m, 0.98, 0, l.z(0.98) + 0.02, 0)
        for x in (0.08, 0.66):
            for s in (-1, 1): cetbang(m, x, s * 0.27, l.z(x) + 0.04, s * math.pi / 2)
        awak(m, 0.76, 0.1, l.z(0.76), kerajaan, prajurit=True)
        awak(m, 0.1, -0.05, l.z(0.1), kerajaan, 0.4, prajurit=True)
    else:
        for x, y, r in ((0.12, 0.22, 0.09), (0.02, 0.06, 0.08), (0.16, -0.2, 0.085), (0.72, 0.13, 0.07), (0.8, -0.08, 0.075)):   # karung dan tempayan
            zz = l.z(x)
            if r > 0.082: m.bola(x, y, zz + 0.07, r, r * 0.9, 0.09, (212, 188, 130), 8, 6)
            else: m.kerucut(x, y, zz, r * 0.7, r, 0.09, (150, 92, 58), 9); m.kerucut(x, y, zz + 0.09, r, r * 0.5, 0.05, (150, 92, 58), 9)
        awak(m, 0.62, 0.02, l.z(0.62), kerajaan, 0.5)
    return m, l

def lancaran(kerajaan, fase=0):
    """Kapal dayung ramping berawak pemanah. fase 1..8 = mendayung."""
    m = Model()
    kain, _, _, _ = PAKAIAN[kerajaan]
    melayu, logam = kerajaan == 'melayu', LOGAM[kerajaan]
    l = Lambung(2.35, 0.5, 0.22, 0.42, 0.42, 0.6)
    l.gambar(m, (124, 80, 50), 20, 4, 0.6)
    for s in (-1, 1):
        for i in range(3, 17):
            p, q = l.titik(i / 20, s, 0.72), l.titik((i + 1) / 20, s, 0.72)
            r, t = l.titik(i / 20, s, 0.95), l.titik((i + 1) / 20, s, 0.95)
            d = np.array((0, s * 0.006, 0))
            m.segiempat(p + d, q + d, t + d, r + d, kain if i % 2 else warnai(kain, 1.15))
    ukiran_haluan(m, l, logam, kain, melayu)
    kemudi(m, l)
    for k, x in enumerate((-0.52, -0.26, 0.24, 0.5)):
        for s in (-1, 1):
            pendayung(m, x, s * 0.13, l.z(x, 0.6), s, None if fase == 0 else ((fase - 1) / DAYUNG + k * 0.02) % 1, kain, 0.36)
    tanja(m, 0.0, l.z(0, 0.6), 1.42, 1.05, 0.72, kain, 1, isi=0.11, tiang=0.024)
    awak(m, 0.8, 0, l.z(0.8, 0.6), kerajaan, satuan='pemanah')
    awak(m, -0.8, 0, l.z(-0.8, 0.6), kerajaan, satuan='pemanah')
    panji(m, -1.08, 0, l.tepi(0.04), 0.5, kain, logam, 0.9)
    return m, l


# ---------- kapal dagang asing ----------
# Bentuknya disederhanakan dari ciri tiap negeri; warnanya tetap, tidak ikut warna kerajaan.
ASING = {
    #            panjang, lebar, tinggi, haluan, buritan, lambung, layar, hiasan
    'arab':     (2.3, 0.74, 0.34, 0.34, 0.40, (120, 76, 46), (236, 226, 198), (38, 118, 96)),
    'india':    (2.4, 0.84, 0.38, 0.28, 0.46, (146, 90, 52), (226, 204, 160), (196, 106, 38)),
    'tiongkok': (2.6, 0.94, 0.46, 0.22, 0.52, (128, 58, 42), (178, 92, 60), (226, 178, 60)),
    'siam':     (2.1, 0.70, 0.32, 0.30, 0.34, (136, 96, 56), (206, 176, 116), (176, 48, 48)),
    'ryukyu':   (1.8, 0.62, 0.30, 0.24, 0.32, (58, 44, 40), (232, 224, 204), (170, 40, 40)),
    'portugis': (2.4, 0.86, 0.46, 0.30, 0.50, (96, 66, 46), (240, 236, 224), (178, 38, 44)),
}

def latin(m, x, kaki, tinggi, panjang, kain, hias, layar):
    """Tiang dengan layar lateen: segitiga pada bilah miring."""
    m.batang((x, 0, kaki), (x, 0, tinggi), 0.03, TUA, 8)
    atas = np.array((x - panjang * 0.5, 0.1, tinggi + 0.22))
    bawah = np.array((x + panjang * 0.45, -0.1, kaki + 0.35))
    m.batang(atas, bawah, 0.02, MUDA, 6)
    if not layar:
        for k in range(1, 7):
            m.bola(*(atas + (bawah - atas) * k / 7), 0.05, 0.05, 0.05, kain if k % 2 else hias, 7, 5)
        return
    sudut = np.array((x - panjang * 0.42, 0.06, kaki + 0.2))
    n = 8
    def di(i, j):
        """Baris j dari bilah (0) ke sudut bawah (n); i sepanjang bilah."""
        a = atas + (sudut - atas) * j / n
        b = bawah + (sudut - bawah) * j / n
        p = a + (b - a) * i / n
        return p + np.array((0, 0.16 * math.sin(math.pi * i / n) * (1 - j / n), 0))
    for i in range(n):
        for j in range(n):
            w = hias if j == 2 else kain
            m.segiempat(di(i, j), di(i + 1, j), di(i + 1, j + 1), di(i, j + 1), warnai(w, 1.0 + 0.07 * (i % 2)))

def persegi(m, x, kaki, tinggi, l, t, kain, hias, layar, bilah=0, serong=0.55):
    """Layar persegi; bilah > 0 = layar berbilah bambu seperti kapal Tiongkok."""
    m.batang((x, 0, kaki), (x, 0, tinggi), 0.03, TUA, 8)
    c, s = math.cos(serong), math.sin(serong)
    def di(u, v):
        a = (u - 0.5) * l
        gembung = 0.13 * math.sin(math.pi * u) * math.sin(math.pi * (0.1 + 0.8 * v))
        return np.array((x + 0.04 + a * s + gembung * c, a * c - gembung * s, tinggi * 0.95 - t + v * t))
    if not layar:
        a, b = di(0, 0.3), di(1, 0.3)
        m.batang(a, b, 0.06, kain, 8)
        m.batang(a, b, 0.02, MUDA, 5)
        return
    n, k = 10, 8
    for i in range(n):
        for j in range(k):
            w = hias if not bilah and i in (4, 5) and 1 <= j <= 6 else kain
            m.segiempat(di(i / n, j / k), di((i + 1) / n, j / k), di((i + 1) / n, (j + 1) / k), di(i / n, (j + 1) / k),
                        warnai(w, 1.0 + 0.08 * (j % 2 if bilah else i % 2)))
    for v in ([i / bilah for i in range(bilah + 1)] if bilah else (0, 1)):
        for i in range(n):
            m.batang(di(i / n, v), di((i + 1) / n, v), 0.016, MUDA, 5)

def asing(jenis, layar=1):
    m = Model()
    p, lb, t, haluan, buritan, badan, kain, hias = ASING[jenis]
    l = Lambung(p, lb, t, haluan, buritan, 0.52)
    l.gambar(m, badan, 20, 5, 0.74)
    for s in (-1, 1):
        for i in range(2, 18):
            a, b = i / 20, (i + 1) / 20
            u, v = l.titik(a, s, 0.76), l.titik(b, s, 0.76)
            r, q = l.titik(a, s, 0.92), l.titik(b, s, 0.92)
            d = np.array((0, s * 0.006, 0))
            m.segiempat(u + d, v + d, q + d, r + d, hias)
    kemudi(m, l)
    x = -p * 0.32
    atap = {'tiongkok': (70, 92, 80), 'siam': (170, 60, 44), 'ryukyu': (60, 60, 66)}.get(jenis, (130, 100, 66))
    rumah_geladak(m, x - 0.24, x + 0.22, lb * 0.3, l.z(x), 0.3 if jenis in ('tiongkok', 'portugis') else 0.2,
                  (188, 150, 92), atap, jenis == 'siam', (226, 178, 60))
    if jenis == 'arab':
        latin(m, 0.25, l.z(0.25), 1.7, 1.7, kain, hias, layar)
    elif jenis == 'india':
        latin(m, 0.45, l.z(0.45), 1.75, 1.6, kain, hias, layar)
        latin(m, -0.35, l.z(-0.35), 1.35, 1.0, kain, hias, layar)
    elif jenis == 'tiongkok':
        persegi(m, 0.7, l.z(0.7), 1.65, 0.62, 0.85, kain, hias, layar, 6)
        persegi(m, 0.05, l.z(0.05), 2.1, 0.9, 1.25, kain, hias, layar, 7)
        persegi(m, -0.62, l.z(-0.62), 1.55, 0.55, 0.7, kain, hias, layar, 5)
    elif jenis == 'siam':
        persegi(m, 0.2, l.z(0.2), 1.6, 1.0, 0.9, kain, hias, layar, 3)
    elif jenis == 'ryukyu':
        persegi(m, 0.12, l.z(0.12), 1.35, 0.8, 0.8, kain, hias, layar)
    else:
        persegi(m, 0.55, l.z(0.55), 1.8, 0.9, 0.9, kain, hias, layar)
        latin(m, -0.4, l.z(-0.4), 1.6, 1.1, kain, hias, layar)
    panji(m, -p * 0.47, 0, l.tepi(0.04), 0.55, hias, (236, 188, 70), 0.9)
    for xx, y, r in ((0.3, 0.16, 0.085), (0.5, -0.14, 0.08), (0.12, -0.18, 0.075)):     # muatan
        m.bola(xx, y, l.z(xx) + 0.07, r, r * 0.9, 0.085, (212, 188, 130), 8, 6)
    awak(m, p * 0.3, 0.02, l.z(p * 0.3), 'melayu' if jenis in ('arab', 'india') else 'sriwijaya', 0.5)
    return m, l


# ---------- dermaga ----------
def dermaga(kerajaan, darat=0, tahap=None):
    """Dermaga kayu 3 x 3 petak di air; daratan di sisi -x sebelum diputar. tahap = 0..2 selagi didirikan."""
    m = Model()
    acak = random.Random(77)
    kain, _, _, _ = PAKAIAN[kerajaan]
    melayu, logam = kerajaan == 'melayu', LOGAM[kerajaan]
    z = 0.2
    def lantai(x0, y0, x1, y1, bagian=1.0):
        x = x0
        while x < x0 + (x1 - x0) * bagian - 0.02:
            m.kotak(x, y0, z - 0.05, min(x + 0.085, x1), y1, z + acak.uniform(-0.006, 0.008), warnai(MUDA, acak.uniform(0.8, 1.1)))
            x += 0.098
        for y in (y0 + 0.06, y1 - 0.06):
            m.batang((x0, y, z - 0.08), (x1, y, z - 0.08), 0.035, TUA, 6)
    def tiang(x, y, atas):
        m.batang((x, y, -0.05), (x, y, atas), 0.05, warnai(TUA, acak.uniform(0.85, 1.2)), 8)
        m.kerucut(x, y, atas, 0.055, 0.03, 0.03, warnai(TUA, 1.3), 8)
    # bentuk T: jembatan dari darat, lalu geladak lebar tempat kapal merapat
    for x in (-1.35, -0.8, -0.25):
        for y in (-0.42, 0.42): tiang(x, y, z + 0.12)
    for x in (0.25, 1.15):
        for y in (-1.25, -0.6, 0.6, 1.25): tiang(x, y, z + (0.24 if x > 1 else 0.12))
    if tahap == 0:
        for k in range(3): m.batang((-1.3, -0.25 + k * 0.14, 0.22), (0.1, -0.25 + k * 0.14, 0.24), 0.045, KAYU, 7)
        m.putar(darat * math.pi / 2)
        return m, None
    lantai(-1.5, -0.44, 0.2, 0.44)
    lantai(0.2, -1.3, 1.2, 1.3, 0.45 if tahap == 1 else 1.0)
    if tahap is None or tahap == 2:
        # bangsal penyimpanan ikan di satu ujung
        b = Model()
        for x in (-0.38, 0.38):
            for y in (-0.36, 0.36): b.batang((x, y, 0), (x, y, 0.5), 0.032, TUA, 7)
        if tahap is None:
            b.kotak(-0.38, -0.36, 0.0, -0.02, 0.36, 0.46, (178, 134, 80)); papan(b, -0.38, -0.36, -0.02, 0.36, 0, 0.46, (178, 134, 80), acak)
            atap_pelana(b, -0.4, -0.38, 0.4, 0.38, 0.5, 0.34, (112, 88, 60) if melayu else (150, 112, 62), 0.08)
            if melayu: silang(b, -0.48, 0.48, 0.86)
            b.putar(math.pi / 2)
        else:
            for y in (-0.36, 0.36): b.batang((-0.42, y, 0.5), (0.42, y, 0.5), 0.028, KAYU)
            for x in (-0.38, 0.38):
                for s in (-1, 1): b.batang((x, s * 0.4, 0.5), (x, 0, 0.86), 0.024, KAYU)
        m.tri += [(p + np.array((0.7, -0.82, z)), w) for p, w in b.tri]
    if tahap is None:
        for x, y, r in ((0.42, 0.16, 0.1), (0.36, 0.42, 0.09), (0.6, 0.3, 0.085)):       # keranjang ikan
            m.kerucut(x, y, z, r * 0.8, r, 0.12, (182, 142, 84), 9)
            for k in range(6): m.bola(x + r * 0.5 * math.cos(k * 1.1), y + r * 0.5 * math.sin(k * 1.1), z + 0.14, 0.055, 0.022, 0.02, (178, 198, 212), 6, 4)
        # jemuran ikan
        for y in (0.72, 1.18):
            m.batang((0.36, y, z), (0.36, y, z + 0.36), 0.018, KAYU, 5); m.batang((0.66, y, z), (0.66, y, z + 0.36), 0.018, KAYU, 5)
        for x in (0.36, 0.66):
            m.batang((x, 0.7, z + 0.35), (x, 1.2, z + 0.35), 0.013, KAYU, 5)
            for k in range(6): m.bola(x, 0.76 + k * 0.077, z + 0.29, 0.014, 0.026, 0.055, (196, 178, 150), 6, 4)
        # derek kayu, panji, dan gulungan tali
        m.batang((1.05, 0.34, z), (1.0, 0.34, z + 0.72), 0.032, TUA, 7); m.batang((0.98, 0.34, z + 0.68), (1.5, 0.34, z + 0.86), 0.024, KAYU, 6)
        m.batang((1.48, 0.34, z + 0.85), (1.48, 0.34, z + 0.42), 0.007, TALI, 4); m.bola(1.48, 0.34, z + 0.36, 0.075, 0.075, 0.075, (212, 188, 130), 8, 6)
        for k in range(3): m.kerucut(1.02, -0.02, z + k * 0.025, 0.085, 0.08, 0.025, TALI, 10)
        for y in (-0.42, 0.42): panji(m, -1.35, y, z + 0.1, 0.62, kain, logam, 0.95)
        for s in (-1, 1):       # obor di ujung geladak
            m.batang((1.12, s * 1.2, z), (1.12, s * 1.2, z + 0.46), 0.02, TUA, 6); m.kerucut(1.12, s * 1.2, z + 0.45, 0.03, 0.045, 0.06, logam, 8)
    m.putar(darat * math.pi / 2)
    return m, None


# ---------- keluaran ----------
def ke_piksel(x, y, ax, ay):
    return (ax + (x - y) * UBIN_L / 2) * R, (ay + (x + y) * UBIN_T / 2) * R

def alas(lebar, tinggi, ax, ay, tapak, arah):
    """Bayangan dan buih di sekeliling lambung, di bawah gambar kapalnya."""
    c, s = math.cos(arah), math.sin(arah)
    titik = lambda lebih: [ke_piksel(x * c - y * s, x * s + y * c, ax, ay) for x, y in tapak(lebih)]
    dasar = Image.new('RGBA', (lebar * R, tinggi * R))
    for lebih, warna, kabur in ((0.13, (8, 34, 52, 110), 7), (0.07, (226, 242, 244, 150), 4), (0.035, (240, 250, 250, 200), 2)):
        lapis = Image.new('L', dasar.size)
        ImageDraw.Draw(lapis).polygon(titik(lebih), fill=warna[3])
        lapis = lapis.filter(ImageFilter.GaussianBlur(kabur))
        warna_ = Image.new('RGBA', dasar.size, warna[:3] + (0,)); warna_.putalpha(lapis)
        dasar.alpha_composite(warna_)
    return dasar

def teduh(lebar, tinggi, ax, ay, arah, samar):
    """Bayangan geladak dermaga di air."""
    c, s = math.cos(arah), math.sin(arah)
    lapis = Image.new('L', (lebar * R, tinggi * R))
    for x0, y0, x1, y1 in ((-1.5, -0.44, 0.2, 0.44), (0.2, -1.3, 1.2, 1.3)):
        sudut = [(x + 0.06, y + 0.1) for x, y in ((x0, y0), (x1, y0), (x1, y1), (x0, y1))]
        ImageDraw.Draw(lapis).polygon([ke_piksel(x * c - y * s, x * s + y * c, ax, ay) for x, y in sudut], fill=50 if samar else 125)
    dasar = Image.new('RGBA', lapis.size, (8, 34, 52, 0))
    dasar.putalpha(lapis.filter(ImageFilter.GaussianBlur(5)))
    return dasar

UKURAN = {
    'perahu': dict(lebar=170, tinggi=130, ax=85, ay=78),
    'jala': dict(lebar=230, tinggi=170, ax=115, ay=92),
    'jung': dict(lebar=290, tinggi=270, ax=145, ay=186),
    'jung_perang': dict(lebar=310, tinggi=290, ax=155, ay=200),
    'lancaran': dict(lebar=270, tinggi=230, ax=135, ay=150),
    'dermaga': dict(lebar=420, tinggi=290, ax=210, ay=170),
}

def daftar():
    """(nama, pembuat, argumen, arah, ukuran)."""
    t = []
    for k in PAKAIAN:
        for a in range(8):
            t += [(f'perahu_{k}_{f}_{a}', 'perahu', dict(kerajaan=k, fase=f), a, 'perahu') for f in range(DAYUNG + 1)]
            t += [(f'jala_{k}_{f}_{a}', 'perahu', dict(kerajaan=k, jala=f), a, 'jala') for f in range(4)]
            t += [(f'lancaran_{k}_{f}_{a}', 'lancaran', dict(kerajaan=k, fase=f), a, 'lancaran') for f in range(DAYUNG + 1)]
            for f in range(2):
                t.append((f'jung_{k}_{f}_{a}', 'jung', dict(kerajaan=k, layar=f), a, 'jung'))
                t.append((f'jung_perang_{k}_{f}_{a}', 'jung', dict(kerajaan=k, layar=f, perang=True), a, 'jung_perang'))
        t += [(f'dermaga_{k}_{d}', 'dermaga', dict(kerajaan=k, darat=d), 0, 'dermaga') for d in range(4)]
    t += [(f'asing_{j}_{f}_{a}', 'asing', dict(jenis=j, layar=f), a, 'jung') for j in ASING for f in range(2) for a in range(8)]
    t += [(f'fondasi_dermaga_{f}_{d}', 'dermaga', dict(kerajaan='sriwijaya', darat=d, tahap=f), 0, 'dermaga') for f in range(3) for d in range(4)]
    return t

def _satu(t):
    nama, buat, argumen, arah, ukuran = t
    u = UKURAN[ukuran]
    m, l = globals()[buat](**argumen)
    m.putar(arah * math.pi / 4)
    gambar = render(m, **u, derau=0)
    if l or ukuran == 'dermaga':
        dasar = alas(u['lebar'], u['tinggi'], u['ax'], u['ay'], l.garis_air, arah * math.pi / 4) if l else \
            teduh(u['lebar'], u['tinggi'], u['ax'], u['ay'], argumen['darat'] * math.pi / 2, argumen.get('tahap') == 0)
        dasar.alpha_composite(gambar)
        gambar = dasar
    tulis(gambar, nama)
    return f"{nama} {u['ax'] * R} {u['ay'] * R} {gambar.width} {gambar.height}"

def ikan(fase, ragam):
    """Kawanan ikan di bawah permukaan: bayangan yang berputar, riak, dan seekor yang melompat."""
    lebar, tinggi, ax, ay = 128, 96, 64, 60
    g = Image.new('RGBA', (lebar * R, tinggi * R))
    acak = random.Random(900 + ragam)
    dalam = Image.new('RGBA', g.size)
    d = ImageDraw.Draw(dalam)
    for i in range(7 + ragam):
        jari, awal, laju = acak.uniform(0.12, 0.42), acak.uniform(0, math.tau), acak.choice((1, 1, 1, -1))
        a = awal + laju * fase / RENANG * math.tau
        x, y = jari * math.cos(a), jari * math.sin(a) * 0.9
        h = a + laju * math.pi / 2 + 0.2 * math.sin(fase / RENANG * math.tau * 2 + i)
        def p(maju, samping):
            return ke_piksel(x + maju * math.cos(h) - samping * math.sin(h), y + maju * math.sin(h) + samping * math.cos(h), ax, ay)
        u = acak.uniform(0.085, 0.12)
        w = acak.choice(((16, 48, 66, 190), (24, 62, 78, 180), (196, 214, 214, 200)))
        d.polygon([p(u, 0), p(u * 0.4, u * 0.36), p(-u * 0.4, u * 0.26), p(-u * 0.75, 0), p(-u * 0.4, -u * 0.26), p(u * 0.4, -u * 0.36)], fill=w)
        d.polygon([p(-u * 0.65, 0), p(-u * 1.2, u * 0.36), p(-u * 1.05, 0), p(-u * 1.2, -u * 0.36)], fill=w)
    g.alpha_composite(dalam.filter(ImageFilter.GaussianBlur(1)))
    d = ImageDraw.Draw(g)
    # riak melebar lalu memudar
    r = 0.1 + 0.4 * fase / RENANG
    cx, cy = ke_piksel(0.1 * (ragam - 1), 0.12, ax, ay)
    pudar = int(170 * (1 - fase / RENANG))
    d.ellipse((cx - r * 128, cy - r * 64, cx + r * 128, cy + r * 64), outline=(232, 246, 246, pudar), width=3)
    if 2 <= fase <= 8:       # seekor melompat membentuk busur
        t = (fase - 2) / 6
        x, y, z = cx - 26 + 52 * t, cy, 46 * math.sin(math.pi * (0.12 + 0.76 * t))
        s = -math.cos(math.pi * (0.12 + 0.76 * t)) * 0.9
        c_, s_ = math.cos(s), math.sin(s)
        q = lambda a, b: (x + a * c_ - b * s_, y - z + a * s_ + b * c_)
        d.polygon([q(15, 0), q(5, -6), q(-7, -4), q(-19, -8), q(-15, 0), q(-19, 8), q(-7, 4), q(5, 6)], fill=(206, 220, 228, 255), outline=(60, 78, 92, 255))
        d.polygon([q(13, 1), q(4, 5), q(-7, 3), q(-2, 1)], fill=(244, 248, 250, 255))
        d.ellipse((*[v - 1.6 for v in q(9, -1.5)], *[v + 1.6 for v in q(9, -1.5)]), fill=(20, 20, 24, 255))
        if t in (0, 1):
            for k in range(5):
                dx, dy = acak.uniform(-14, 14), acak.uniform(4, 20)
                d.ellipse((x + dx - 2, cy - dy - 2, x + dx + 2, cy - dy + 2), fill=(236, 248, 250, 230))
    nama = f'ikan_{ragam}_{fase}'
    tulis(g, nama)
    return f'{nama} {ax * R} {ay * R} {g.width} {g.height}'

if __name__ == '__main__':
    saring = tuple(sys.argv[1:]) or ('',)
    with multiprocessing.Pool() as kolam:
        baru = kolam.map(_satu, [t for t in daftar() if t[0].startswith(saring)], chunksize=2)
    baru += [ikan(f, r) for r in range(3) for f in range(RENANG) if f'ikan_{r}_{f}'.startswith(saring)]
    nama = {b.split()[0] for b in baru}
    lama = open(f'{KELUAR}/jangkar.txt').read().splitlines()
    open(f'{KELUAR}/jangkar.txt', 'w').write('\n'.join([b for b in lama if b.split()[0] not in nama] + baru) + '\n')
