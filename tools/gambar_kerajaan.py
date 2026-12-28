#!/usr/bin/env python3
"""Bangunan khas tiap kerajaan: bangunan pusat, rumah, istana, lumbung, dan barak.

Sriwijaya dan Melayu punya pembuat sendiri di buat_gambar.py; yang lain disusun di sini dari kaki,
dinding, dan atap menurut GAYA. Bentuknya mengikuti rumah adat dan peninggalan di daerahnya,
ukuran dan hiasannya rekaan.
Dari akar repositori: python3 tools/gambar_kerajaan.py [kode kerajaan ...]
"""
import math, multiprocessing, os, random, sys
import numpy as np

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from buat_gambar import (KELUAR, Model, anyaman, arca, bata_bundar, bata_kotak, batu_acak, papan, render,
                         sirap, tangga, tempelkan, tulis, warnai, R)

EMAS, GELAP, HITAM = (236, 188, 70), (92, 62, 38), (40, 26, 18)
IJUK, SIRAP, ALANG, RUMBIA, GENTENG = (62, 52, 46), (92, 72, 56), (186, 152, 92), (150, 118, 72), (178, 82, 50)
ANDESIT, BATA, KARANG, PUTIH = (142, 142, 140), (182, 84, 54), (206, 198, 178), (228, 222, 206)

# kaki: ('tiang', tinggi) panggung atau ('batu', tinggi) lantai di tanah.
# bahan dinding: papan, anyam, bata, polos, terbuka (hanya tiang).
GAYA = {
    'pasai': dict(kain=(84, 150, 58), kaki=('tiang', 0.44), bahan='papan', dinding=(112, 78, 50), ukir=(222, 192, 96),
                  atap='pelana', lapis=1, w=RUMBIA, w1=(96, 78, 56), jenis='jerami', batu=(176, 168, 150)),
    'pajajaran': dict(kain=(58, 118, 196), kaki=('tiang', 0.2), bahan='anyam', dinding=(206, 172, 104), ukir=(96, 66, 42),
                      atap='julang', w=IJUK, w1=(84, 66, 50), jenis='jerami', batu=(124, 120, 112)),
    'mataram': dict(kain=(176, 108, 46), kaki=('batu', 0.14), bahan='papan', dinding=(150, 104, 62), ukir=EMAS,
                    atap='limasan', w=(120, 84, 52), w1=IJUK, jenis='sirap', batu=ANDESIT),
    'majapahit': dict(kain=(150, 44, 112), kaki=('batu', 0.18), bahan='bata', dinding=(196, 108, 72), ukir=EMAS,
                      atap='limasan', w=GENTENG, w1=(196, 104, 64), jenis='genteng', batu=(158, 88, 64)),
    'bali': dict(kain=(236, 226, 196), kaki=('batu', 0.22), bahan='bata', dinding=(186, 92, 60), ukir=(196, 188, 170),
                 atap='limasan', w=ALANG, w1=IJUK, jenis='jerami', batu=(160, 152, 140)),
    'selaparang': dict(kain=(116, 84, 184), kaki=('batu', 0.26), bahan='anyam', dinding=(196, 160, 100), ukir=(110, 76, 46),
                       atap='rendah', w=ALANG, w1=(160, 130, 82), jenis='jerami', batu=(150, 122, 92)),
    'bima': dict(kain=(44, 66, 142), kaki=('tiang', 0.34), bahan='papan', dinding=(134, 92, 56), ukir=(214, 190, 130),
                 atap='lancip', w=ALANG, w1=(146, 120, 80), jenis='jerami', batu=(150, 142, 128)),
    'umalulu': dict(kain=(150, 70, 40), kaki=('tiang', 0.26), bahan='anyam', dinding=(176, 140, 88), ukir=(90, 62, 42),
                    atap='menara', w=ALANG, w1=(158, 128, 82), jenis='jerami', batu=(166, 160, 146)),
    'larantuka': dict(kain=(74, 172, 178), kaki=('tiang', 0.24), bahan='anyam', dinding=(188, 146, 88), ukir=(120, 60, 40),
                      atap='piramida', w=(168, 136, 86), w1=RUMBIA, jenis='jerami', batu=(134, 126, 114)),
    'wehali': dict(kain=(226, 104, 78), kaki=('batu', 0.08), bahan='anyam', dinding=(170, 132, 80), ukir=(96, 66, 42),
                   atap='kubah', w=(164, 134, 88), w1=(138, 112, 76), jenis='jerami', batu=(172, 164, 144)),
    'tanjungpura': dict(kain=(108, 116, 48), kaki=('tiang', 0.46), bahan='papan', dinding=(222, 180, 84), ukir=(240, 232, 210),
                        atap='limas', w=SIRAP, w1=(74, 62, 54), jenis='sirap', batu=(150, 140, 122)),
    'dipa': dict(kain=(206, 128, 172), kaki=('tiang', 0.4), bahan='papan', dinding=(150, 104, 60), ukir=EMAS,
                 atap='bubungan', w=(84, 66, 54), w1=(108, 86, 64), jenis='sirap', batu=(152, 92, 72)),
    'kutai': dict(kain=(232, 190, 52), kaki=('tiang', 0.5), bahan='papan', dinding=(120, 80, 48), ukir=(240, 236, 224),
                  atap='pelana', lapis=0, silang=True, w=(98, 78, 60), w1=(74, 60, 50), jenis='sirap', batu=(168, 108, 82)),
    'gowa': dict(kain=(212, 58, 122), kaki=('tiang', 0.52), bahan='papan', dinding=(98, 68, 46), ukir=EMAS,
                 atap='pelana', lapis=2, silang=True, w=(112, 90, 66), w1=RUMBIA, jenis='sirap', batu=(160, 98, 74)),
    'luwu': dict(kain=(230, 130, 32), kaki=('tiang', 0.52), bahan='papan', dinding=(146, 98, 56), ukir=(232, 226, 210),
                 atap='pelana', lapis=3, silang=True, w=(78, 64, 54), w1=(120, 98, 72), jenis='sirap', batu=(150, 140, 126)),
    'ternate': dict(kain=(30, 86, 62), kaki=('batu', 0.2), bahan='polos', dinding=PUTIH, ukir=(204, 164, 70),
                    atap='limas', w=(120, 92, 62), w1=(96, 78, 58), jenis='jerami', batu=KARANG),
    'jailolo': dict(kain=(164, 186, 58), kaki=('batu', 0.08), bahan='anyam', dinding=(204, 168, 104), ukir=(120, 82, 48),
                    atap='sasadu', w=RUMBIA, w1=(170, 138, 84), jenis='jerami', batu=(120, 116, 110)),
    'sahulau': dict(kain=(92, 104, 122), kaki=('tiang', 0.3), bahan='papan', dinding=(126, 90, 58), ukir=(196, 60, 44),
                    atap='baileo', w=(140, 110, 70), w1=(112, 90, 62), jenis='jerami', batu=(128, 126, 122)),
    'onin': dict(kain=(58, 54, 56), kaki=('tiang', 0.5), bahan='anyam', dinding=(150, 116, 70), ukir=(214, 70, 44),
                 atap='pelana', lapis=0, w=(130, 104, 68), w1=(104, 84, 58), jenis='jerami', batu=(140, 134, 122)),
}


# ---------- atap ----------
def bidang(m, a0, a1, t0, t1, w, jenis, acak, baris=6):
    """Sebidang atap dari tepi bawah a0-a1 ke tepi atas t0-t1."""
    if jenis == 'jerami': sirap(m, a0, a1, t0, t1, w, max(3, baris - 1), acak, 0.036)
    elif jenis == 'genteng': sirap(m, a0, a1, t0, t1, w, baris + 2, acak, 0.06)
    else: sirap(m, a0, a1, t0, t1, w, baris, acak)

def terpancung(m, x, y, z, xa, ya, za, w, jenis, acak, baris=6, tepi=None, tebal=0.018):
    """Empat bidang atap miring dari persegi (x, y) di z ke persegi (xa, ya) di za."""
    bawah = [(-x, -y, z), (x, -y, z), (x, y, z), (-x, y, z)]
    atas = [(-xa, -ya, za), (xa, -ya, za), (xa, ya, za), (-xa, ya, za)]
    for i in range(4):
        j = (i + 1) % 4
        bidang(m, bawah[i], bawah[j], atas[i], atas[j], w, jenis, acak, baris)
        if tepi:
            m.batang((bawah[i][0], bawah[i][1], z + 0.02), (atas[i][0], atas[i][1], za + 0.02), tebal, tepi)

def nok(m, x, z, w, tebal=0.03):
    m.batang((-x, 0, z), (x, 0, z), tebal, w)

def tanduk(m, x, z, w, tinggi=0.2):
    """Silang kayu di ujung bubungan."""
    for s in (-1, 1):
        for t in (-1, 1):
            m.batang((s * x, t * 0.1, z - 0.1), (s * x * 1.05, -t * 0.14, z + tinggi), 0.02, w)

def pelana(m, x, y, z, tinggi, w, jenis, acak, tepi, lapis=0, silang=False, lengkung=0.0, muka=(132, 90, 52)):
    """Atap pelana. lapis = susunan segitiga di muka (timpa laja, tanda derajat pemiliknya)."""
    n = 6
    def b(i):
        t = i / n * 2 - 1
        return (t * (x + 0.1), 0, z + tinggi + lengkung * t * t)
    for i in range(n):
        p, q = b(i), b(i + 1)
        for s in (-1, 1):
            bidang(m, (p[0] * 0.97, s * (y + 0.1), z - 0.07), (q[0] * 0.97, s * (y + 0.1), z - 0.07), p, q,
                   warnai(w, 1.0 if s < 0 else 0.94), jenis, acak)
        m.batang(p, q, 0.026, tepi)
    for s in (-1, 1):
        xs = s * x
        u = (xs, 0, z + tinggi + lengkung * 0.8)
        m.segitiga((xs, -y, z), (xs, y, z), u, muka)
        for k in range(lapis):       # segitiga makin kecil makin menonjol
            f = 1 - (k + 1) / (lapis + 1.4)
            d = s * (0.03 + k * 0.035)
            zb = z + (1 - f) * tinggi * 0.96
            m.segitiga((xs + d, -y * f, zb), (xs + d, y * f, zb), (xs + d, 0, u[2]), warnai(muka, 1.12 + k * 0.12))
            m.batang((xs + d, -y * f, zb), (xs + d, y * f, zb), 0.016, tepi)
        for t in (-1, 1):
            m.batang((xs * 1.02 + s * 0.09, t * (y + 0.1), z - 0.07), (u[0] + s * 0.1, 0, u[2]), 0.02, tepi)
    if silang: tanduk(m, x + 0.1, z + tinggi + lengkung, tepi)

def julang(m, x, y, z, tinggi, w, jenis, acak, tepi):
    """Julang ngapak: atap tengah curam, sayapnya melebar landai seperti burung mengepak."""
    for s in (-1, 1):
        a, b, c = s * y * 1.5, s * y * 0.62, 0
        za, zb, zc = z + 0.0, z + tinggi * 0.36, z + tinggi
        bidang(m, (-x - 0.1, a, za), (x + 0.1, a, za), (-x - 0.1, b, zb), (x + 0.1, b, zb), warnai(w, 1.1), jenis, acak, 5)
        bidang(m, (-x - 0.1, b, zb), (x + 0.1, b, zb), (-x - 0.1, c, zc), (x + 0.1, c, zc), w, jenis, acak, 6)
    for s in (-1, 1):
        xs = s * x
        m.segitiga((xs, -y * 0.62, z + tinggi * 0.36), (xs, y * 0.62, z + tinggi * 0.36), (xs, 0, z + tinggi), (170, 132, 78))
        m.segiempat((xs, -y, z), (xs, y, z), (xs, y * 0.62, z + tinggi * 0.36), (xs, -y * 0.62, z + tinggi * 0.36), (150, 112, 66))
        for t in (-1, 1):            # capit gunting
            m.batang((s * (x + 0.1), 0, z + tinggi), (s * (x + 0.12), t * 0.16, z + tinggi + 0.2), 0.02, tepi)
    nok(m, x + 0.1, z + tinggi, tepi)

def kubah(m, x, y, z, tinggi, w, jenis, acak, profil=((1, 0), (0.95, 0.2), (0.78, 0.5), (0.48, 0.8), (0.12, 1)), n=22, lurus=1.0):
    """Atap jerami bundar atau lonjong. lurus = bagian bubungan yang tidak ikut mengecil ke atas."""
    l = max(0.0, x - y)
    def t(i, r, h):
        a = 2 * math.pi * i / n
        c = math.cos(a)
        return ((l * (lurus + (1 - lurus) * r) if c >= 0 else -l * (lurus + (1 - lurus) * r)) + y * r * c, y * r * math.sin(a), z + h * tinggi)
    for (r0, h0), (r1, h1) in zip(profil, profil[1:]):
        for i in range(n):
            m_ = 5
            for k in range(m_):       # helai jerami beraneka warna
                f0, f1 = i + k / m_, i + (k + 1) / m_
                m.segiempat(t(f0, r0, h0), t(f1, r0, h0), t(f1, r1, h1), t(f0, r1, h1), warnai(w, acak.uniform(0.78, 1.16)))
            m.segiempat(t(i, r1 * 1.05, h1 - 0.02), t(i + 1, r1 * 1.05, h1 - 0.02), t(i + 1, r1, h1 + 0.015), t(i, r1, h1 + 0.015), warnai(w, 0.72))
    r, h = profil[-1]
    for i in range(n): m.segitiga((0, 0, z + h * tinggi), t(i, r, h), t(i + 1, r, h), warnai(w, 0.9))

def topi(m, x, y, z, tinggi, w, jenis, acak, tepi):
    """Atap lumbung Sasak dan Bali: melengkung seperti topi, mukanya berbentuk tapal kuda."""
    profil = [(1.12, -0.12), (1.16, 0.18), (0.98, 0.52), (0.6, 0.84), (0, 1)]
    for (a, h0), (b, h1) in zip(profil, profil[1:]):
        for s in (-1, 1):
            bidang(m, (-x - 0.06, s * y * a, z + h0 * tinggi), (x + 0.06, s * y * a, z + h0 * tinggi),
                   (-x - 0.02, s * y * b, z + h1 * tinggi), (x + 0.02, s * y * b, z + h1 * tinggi), w, jenis, acak, 4)
    for s in (-1, 1):
        for (a, h0), (b, h1) in zip(profil, profil[1:]):
            m.segiempat((s * x, -y * a, z + h0 * tinggi), (s * x, y * a, z + h0 * tinggi), (s * x, y * b, z + h1 * tinggi), (s * x, -y * b, z + h1 * tinggi), (188, 150, 92))
            for t in (-1, 1):
                m.batang((s * (x + 0.05), t * y * a, z + h0 * tinggi), (s * (x + 0.03), t * y * b, z + h1 * tinggi), 0.035, warnai(w, 0.8))
    m.kotak(x, -0.09, z + 0.12 * tinggi, x + 0.012, 0.09, z + 0.5 * tinggi, HITAM)
    nok(m, x + 0.04, z + tinggi, tepi, 0.035)

def pasang_atap(m, jenis, x, y, z, g, acak, w=None, besar=1.0):
    """Atap bangunan berdenah (x, y) yang dindingnya berakhir di z. Hasil: tinggi puncaknya."""
    w, b, tepi = w or g['w'], g['jenis'], g['ukir']
    if jenis == 'limasan':
        h = 0.52 * besar
        terpancung(m, x + 0.16, y + 0.16, z - 0.06, x * 0.5, 0.012, z + h, w, b, acak, 7, warnai(w, 0.72))
        nok(m, x * 0.5, z + h, tepi if b != 'jerami' else warnai(w, 0.7), 0.032)
        for s in (-1, 1): m.kerucut(s * x * 0.5, 0, z + h, 0.035, 0, 0.12, tepi, 6)
        return z + h
    if jenis == 'limas':
        h = 0.3 * besar
        terpancung(m, x + 0.18, y + 0.18, z - 0.06, x * 0.62, y * 0.6, z + h * 0.55, w, b, acak, 5, tepi)
        terpancung(m, x * 0.68, y * 0.68, z + h * 0.62, x * 0.42, 0.012, z + h * 2, warnai(w, 0.94), b, acak, 6, tepi)
        nok(m, x * 0.42, z + h * 2, tepi)
        for s in (-1, 1): m.kerucut(s * x * 0.42, 0, z + h * 2, 0.03, 0, 0.16, tepi, 6)
        return z + h * 2
    if jenis == 'pelana':
        h = 0.56 * besar
        pelana(m, x, y, z, h, w, b, acak, tepi, g.get('lapis', 0), g.get('silang', False), 0.05, warnai(g['dinding'], 0.9))
        return z + h
    if jenis == 'julang':
        h = 0.62 * besar
        julang(m, x, y * 0.92, z - 0.02, h, w, b, acak, tepi)
        return z + h
    if jenis == 'rendah':         # rumah Sasak: jerami tebal, tepinya hampir menyentuh lantai
        h = 0.66 * besar
        terpancung(m, x + 0.14, y + 0.2, z - 0.24, x * 0.92, y * 0.42, z + h * 0.52, w, b, acak, 6)
        terpancung(m, x * 0.94, y * 0.44, z + h * 0.52, x * 0.8, 0.012, z + h, warnai(w, 0.95), b, acak, 4)
        nok(m, x * 0.82, z + h, warnai(w, 0.66), 0.045)
        return z + h
    if jenis == 'lancip':         # uma lengge: runcing dari dekat tanah sampai puncak
        h = 1.05 * besar
        terpancung(m, x + 0.1, y + 0.16, z - 0.3, x * 0.5, 0.02, z + h, w, b, acak, 9)
        nok(m, x * 0.54, z + h, tepi, 0.035)
        tanduk(m, x * 0.5, z + h, tepi, 0.14)
        return z + h
    if jenis == 'menara':         # rumah menara Sumba
        h = 1.25 * besar
        terpancung(m, x + 0.24, y + 0.26, z - 0.1, x * 0.44, y * 0.5, z + h * 0.22, w, b, acak, 6)
        terpancung(m, x * 0.46, y * 0.52, z + h * 0.2, x * 0.24, 0.04, z + h, warnai(w, 0.93), b, acak, 9)
        nok(m, x * 0.28, z + h, tepi, 0.035)
        for s in (-1, 1): m.batang((s * x * 0.24, 0, z + h - 0.04), (s * x * 0.34, 0, z + h + 0.24), 0.022, tepi)
        return z + h
    if jenis == 'piramida':
        h = 0.8 * besar
        terpancung(m, x + 0.16, y + 0.18, z - 0.12, 0.1, 0.05, z + h, w, b, acak, 8)
        m.kerucut(0, 0, z + h - 0.04, 0.1, 0.05, 0.1, warnai(w, 0.7), 8)
        m.batang((0, 0, z + h), (0, 0, z + h + 0.24), 0.016, tepi)
        m.bola(0, 0, z + h + 0.2, 0.05, 0.05, 0.03, g['kain'], 8, 4)
        return z + h
    if jenis == 'kubah':
        h = 0.95 * besar
        kubah(m, x + 0.1, y + 0.16, z - 0.28, h, w, b, acak, lurus=0.5)
        m.kerucut(0, 0, z - 0.3 + h, 0.08, 0.02, 0.16, warnai(w, 0.66), 8)
        return z - 0.28 + h
    if jenis == 'bubungan':       # bubungan tinggi Banjar: puncak curam di tengah, sayap landai
        h = 1.0 * besar
        for s in (-1, 1):
            bidang(m, (s * x * 0.4, -y - 0.12, z - 0.05), (s * (x + 0.16), -y - 0.12, z - 0.05), (s * x * 0.4, 0, z + 0.32), (s * (x + 0.1), 0, z + 0.3), w, b, acak, 5)
            bidang(m, (s * x * 0.4, y + 0.12, z - 0.05), (s * (x + 0.16), y + 0.12, z - 0.05), (s * x * 0.4, 0, z + 0.32), (s * (x + 0.1), 0, z + 0.3), w, b, acak, 5)
            m.segitiga((s * x, -y, z), (s * x, y, z), (s * x, 0, z + 0.3), warnai(g['dinding'], 1.1))
            m.batang((s * x * 0.4, 0, z + 0.33), (s * (x + 0.12), 0, z + 0.31), 0.022, tepi)
            m.batang((s * (x + 0.12), 0, z + 0.3), (s * (x + 0.2), 0, z + 0.44), 0.018, tepi)
        terpancung(m, x * 0.5, y + 0.14, z - 0.02, x * 0.34, 0.015, z + h, warnai(w, 0.92), b, acak, 9, warnai(w, 0.7))
        nok(m, x * 0.4, z + h, tepi)
        for s in (-1, 1): m.batang((s * x * 0.36, 0, z + h), (s * x * 0.5, 0, z + h + 0.2), 0.02, tepi)
        return z + h
    if jenis == 'sasadu':         # balai Halmahera: ujungnya membulat dan rendah
        h = 0.6 * besar
        kubah(m, x + 0.2, y + 0.24, z - 0.16, h, w, b, acak, ((1, 0), (0.6, 0.5), (0.1, 1)), lurus=0.55)
        nok(m, (x - y) * 0.6 + 0.1, z - 0.16 + h, warnai(w, 0.66), 0.05)
        return z - 0.16 + h
    if jenis == 'baileo':
        h = 0.72 * besar
        terpancung(m, x + 0.2, y + 0.2, z - 0.08, x * 0.6, y * 0.36, z + h * 0.5, w, b, acak, 6)
        terpancung(m, x * 0.6, y * 0.36, z + h * 0.5, x * 0.66, 0.012, z + h, warnai(w, 0.93), b, acak, 5)
        nok(m, x * 0.68, z + h, tepi, 0.03)
        for s in (-1, 1): m.batang((s * x * 0.66, 0, z + h), (s * x * 0.8, 0, z + h + 0.16), 0.022, tepi)
        return z + h
    raise ValueError(jenis)


# ---------- kaki dan dinding ----------
def kaki(m, g, x, y, acak, banyak=(3, 2)):
    """Panggung bertiang atau lantai batu; hasilnya tinggi lantai."""
    macam, t = g['kaki']
    if macam == 'batu':
        bata_kotak(m, -x - 0.12, -y - 0.12, 0, x + 0.12, y + 0.12, t, g['batu'], acak)
        return t
    for i in range(banyak[0]):
        for j in range(banyak[1]):
            px, py = -x * 0.92 + 2 * x * 0.92 * i / (banyak[0] - 1), -y * 0.88 + 2 * y * 0.88 * j / (banyak[1] - 1)
            m.kotak(px - 0.06, py - 0.06, 0, px + 0.06, py + 0.06, 0.035, warnai(g['batu'], 0.9))
            m.kerucut(px, py, 0.03, 0.042, 0.036, t - 0.02, GELAP, 7)
    m.kotak(-x - 0.07, -y - 0.07, t, x + 0.07, y + 0.07, t + 0.06, warnai(GELAP, 1.1))
    return t + 0.06

def lantai(m, x, y, z, w, acak):
    """Lantai ubin; tiap ubin sedikit berbeda supaya bidang lebar tidak polos."""
    n = 0.19
    for i in range(math.ceil(2 * x / n)):
        for j in range(math.ceil(2 * y / n)):
            a, b = -x + i * n, -y + j * n
            c, d = min(x, a + n), min(y, b + n)
            m.segiempat((a, b, z + 0.003), (c, b, z + 0.003), (c, d, z + 0.003), (a, d, z + 0.003), warnai(w, acak.uniform(0.9, 1.07)))

def tangga_kayu(m, x, z, w=(140, 94, 54), y=0.0):
    n = max(2, round(z / 0.095))
    for i in range(n):
        m.kotak(x + i * 0.065, y - 0.12, z - (i + 1) * z / (n + 0.3), x + 0.08 + i * 0.065, y + 0.12, z - (i + 1) * z / (n + 0.3) + 0.035, w)
    for s in (-0.13, 0.13):
        m.batang((x, y + s, z + 0.16), (x + n * 0.065, y + s, 0.16), 0.012, GELAP)
        m.batang((x + n * 0.065, y + s, 0), (x + n * 0.065, y + s, 0.18), 0.014, GELAP)

def dinding(m, g, x, y, z, t, acak, jendela=3):
    """Dinding setinggi t dari z, berjendela di sisi +y dan berpintu di sisi +x."""
    w, bahan = g['dinding'], g['bahan']
    # Di bawah atap membulat, sudut dindingnya harus lebih ke dalam.
    if g['atap'] == 'kubah': x, y = x * 0.74, y * 0.74
    elif g['atap'] == 'sasadu': x, y = x * 0.84, y * 0.74
    if bahan == 'terbuka' or t <= 0: return
    m.kotak(-x, -y, z, x, y, z + t, warnai(w, 0.78))
    if bahan == 'papan': papan(m, -x, -y, x, y, z, z + t, w, acak)
    elif bahan == 'anyam':
        anyaman(m, -x, -y, x, y, z, z + t, w)
        for px, py in ((x, y), (x, -y), (-x, y)): m.batang((px, py, z), (px, py, z + t), 0.026, g['ukir'])
    elif bahan == 'bata': bata_kotak(m, -x, -y, z, x, y, z + t, w, acak)
    else:
        m.kotak(-x, -y, z, x, y, z + t, w)
        for px in (-x, -x / 3, x / 3, x): m.kotak(px - 0.03, y, z, px + 0.03, y + 0.02, z + t, warnai(w, 0.88))
    m.kotak(-x - 0.01, y, z + t - 0.045, x + 0.02, y + 0.02, z + t - 0.01, g['ukir'])
    m.kotak(x, -y, z + t - 0.045, x + 0.02, y, z + t - 0.01, g['ukir'])
    for i in range(jendela):
        px = -x * 0.62 + (2 * x * 0.62 * i / (jendela - 1) if jendela > 1 else x * 0.62)
        m.kotak(px - 0.075, y, z + t * 0.3, px + 0.075, y + 0.022, z + t * 0.8, warnai(g['ukir'], 0.92))
        m.kotak(px - 0.055, y, z + t * 0.34, px + 0.055, y + 0.028, z + t * 0.76, HITAM)
        m.kotak(px - 0.006, y, z + t * 0.34, px + 0.006, y + 0.034, z + t * 0.76, warnai(g['ukir'], 0.8))
    m.kotak(x, -0.13, z, x + 0.022, 0.13, z + t * 0.9, warnai(g['ukir'], 0.92))
    m.kotak(x, -0.1, z, x + 0.03, 0.1, z + t * 0.84, warnai(HITAM, 1.4))

def tiang_hias(m, titik, z, t, w, r=0.035, kepala=None):
    for x, y in titik:
        m.kotak(x - r * 1.6, y - r * 1.6, z, x + r * 1.6, y + r * 1.6, z + 0.05, warnai(w, 0.8))
        m.kerucut(x, y, z + 0.04, r, r * 0.85, t - 0.04, w, 8)
        if kepala: m.kotak(x - r * 1.5, y - r * 1.5, z + t - 0.05, x + r * 1.5, y + r * 1.5, z + t, kepala)

def keliling(x, y, nx, ny):
    """Titik-titik tiang di tepi persegi."""
    t = [(-x + 2 * x * i / (nx - 1), s * y) for i in range(nx) for s in (-1, 1)]
    return t + [(s * x, -y + 2 * y * j / (ny - 1)) for j in range(1, ny - 1) for s in (-1, 1)]

def payung(m, x, y, z, kain, t=0.62):
    m.batang((x, y, z), (x, y, z + t), 0.015, GELAP)
    m.kerucut(x, y, z + t - 0.06, 0.18, 0.02, 0.13, kain, 14)
    m.kerucut(x, y, z + t - 0.075, 0.185, 0.18, 0.02, EMAS, 14)
    m.bola(x, y, z + t + 0.09, 0.024, 0.024, 0.024, EMAS, 8, 5)

def panji(m, x, y, z, kain, t=1.3):
    m.batang((x, y, z), (x, y, z + t), 0.02, GELAP)
    m.segitiga((x, y, z + t), (x, y, z + t - 0.38), (x, y + 0.42, z + t - 0.19), kain)
    m.bola(x, y, z + t + 0.03, 0.032, 0.032, 0.032, EMAS, 8, 5)

def umbul(m, x, y, z, kain, t=1.3):
    """Umbul-umbul: kain panjang tegak di tiang yang melengkung."""
    m.batang((x, y, z), (x, y, z + t), 0.016, GELAP)
    m.batang((x, y, z + t), (x, y + 0.12, z + t + 0.08), 0.012, GELAP)
    for i in range(5):
        a, b = z + t * (0.95 - i * 0.15), z + t * (0.95 - (i + 1) * 0.15)
        l0, l1 = 0.2 * (1 - i * 0.15), 0.2 * (1 - (i + 1) * 0.15)
        m.segiempat((x, y, a), (x, y + l0, a), (x, y + l1, b), (x, y, b), kain if i % 2 == 0 else warnai(kain, 0.82))


# ---------- rumah, lumbung, barak, istana ----------
def rumah(kode, ragam=0, jendela=3):
    g = GAYA[kode]
    m, acak = Model(), random.Random(4 + ragam)
    x, y = 0.6, 0.36
    if g['atap'] in ('kubah',): x, y = 0.5, 0.4
    if g['atap'] in ('lancip', 'piramida', 'menara'): x, y = 0.54, 0.4
    z = kaki(m, g, x, y, acak, (4, 3) if kode in ('onin', 'luwu') else (3, 2))
    t = {'rendah': 0.3, 'lancip': 0.24, 'kubah': 0.28, 'menara': 0.28}.get(g['atap'], 0.38)
    if g['atap'] == 'sasadu': t = 0.42
    dinding(m, g, x, y, z, t, acak, jendela)
    pasang_atap(m, g['atap'], x, y, z + t, g, acak, g['w1'] if ragam else g['w'])
    if g['kaki'][0] == 'tiang': tangga_kayu(m, x + 0.06, z)
    else:
        for i in range(2): m.kotak(x + 0.12 + i * 0.08, -0.14, 0, x + 0.2 + i * 0.08, 0.14, z * (1 - (i + 1) / 3), warnai(g['batu'], 1.1))
    if g['atap'] == 'kubah':       # pintu rendah yang menembus jeraminya
        m.kotak(0.3, -0.15, z, 0.62, 0.15, z + 0.32, warnai(g['dinding'], 0.8))
        m.kotak(0.62, -0.11, z, 0.635, 0.11, z + 0.28, HITAM)
        for s in (-1, 1): bidang(m, (0.3, s * 0.2, z + 0.28), (0.7, s * 0.2, z + 0.28), (0.3, 0, z + 0.44), (0.7, 0, z + 0.44), warnai(g['w'], 0.92), 'jerami', acak, 4)
        m.kotak(0.62, 0.16, z + 0.08, 0.64, 0.25, z + 0.26, g['kain'])
    else:                          # kain kerajaan di samping pintu
        m.kotak(x + 0.012, 0.18, z + t * 0.35, x + 0.03, 0.29, z + t * 0.85, g['kain'])
    return m.skala(1.12, 1.16)

def lumbung(kode):
    """Lumbung bertiang dengan penahan tikus; atapnya khas daerahnya."""
    g = GAYA[kode]
    m, acak = Model(), random.Random(6)
    x, y = 0.44, 0.38
    for px in (-x, x):
        for py in (-y, y):
            m.kotak(px - 0.08, py - 0.08, 0, px + 0.08, py + 0.08, 0.04, warnai(g['batu'], 0.95))
            m.batang((px, py, 0), (px, py, 0.46), 0.05, GELAP)
            m.kerucut(px, py, 0.36, 0.12, 0.12, 0.035, warnai(g['dinding'], 0.9), 10)
    m.kotak(-x - 0.1, -y - 0.09, 0.46, x + 0.1, y + 0.09, 0.52, warnai(GELAP, 1.1))
    if kode in ('selaparang', 'bali', 'mataram', 'majapahit'):
        topi(m, x, y, 0.62, 0.86, g['w'] if g['jenis'] == 'jerami' else IJUK, 'jerami', acak, warnai(g['ukir'], 0.8))
    else:
        dinding(m, dict(g, atap='', bahan='anyam' if g['bahan'] in ('anyam', 'polos', 'bata') else 'papan'), x, y, 0.52, 0.36, acak, 0)
        jenis = {'limas': 'limasan', 'bubungan': 'pelana', 'sasadu': 'piramida', 'baileo': 'piramida', 'kubah': 'piramida'}.get(g['atap'], g['atap'])
        pasang_atap(m, jenis, x, y, 0.88, dict(g, silang=False, lapis=0), acak, g['w1'], 0.84)
    for px, py in ((0.8, 0.22), (0.74, -0.14), (0.9, 0.02)):   # karung
        m.bola(px, py, 0.11, 0.12, 0.11, 0.14, (214, 188, 128), 8, 5)
    return m.skala(1.15, 1.12)

def barak(kode):
    """Balai prajurit: rumah panjang, rak tombak, perisai, dan panji sewarna kerajaannya."""
    g = GAYA[kode]
    m, acak = Model(), random.Random(8)
    bata_kotak(m, -0.95, -0.75, 0, 0.95, 0.75, 0.1, g['batu'], acak)
    lantai(m, 0.95, 0.75, 0.1, g['batu'], acak)
    isi = Model()
    dinding(isi, dict(g, bahan='papan' if g['bahan'] == 'polos' else g['bahan']), 0.78, 0.4, 0.1, 0.52, acak, 4)
    jenis = {'kubah': 'sasadu', 'rendah': 'limasan', 'lancip': 'limasan', 'piramida': 'limasan', 'menara': 'baileo'}.get(g['atap'], g['atap'])
    pasang_atap(isi, jenis, 0.78, 0.46, 0.64, dict(g, lapis=min(1, g.get('lapis', 0))), acak, g['w1'], 0.86)
    tempelkan(m, isi, 0, -0.18, 0)
    if jenis != 'sasadu':
        for x in (-0.76, -0.25, 0.25, 0.76): m.batang((x, 0.42, 0.1), (x, 0.42, 0.58), 0.036, GELAP)
    for x in (-0.66, -0.52, -0.38):
        m.batang((x, 0.9, 0), (x, 0.74, 0.74), 0.016, (112, 78, 46))
        m.kerucut(x, 0.74, 0.74, 0.036, 0, 0.13, (200, 202, 212), 6)
    for x in (0.08, 0.34, 0.6):
        m.bola(x, 0.82, 0.25, 0.115, 0.03, 0.15, g['kain'], 14, 8)
        m.bola(x, 0.85, 0.25, 0.04, 0.022, 0.05, g['ukir'], 8, 5)
    panji(m, 1.03, -0.66, 0, g['kain'], 1.5)
    umbul(m, -0.99, 0.62, 0, g['kain'], 1.35)
    return m.skala(1.1, 1.1)

def istana(kode, tahap):
    """Kediaman raja: tiap zaman terasnya meninggi, balainya membesar, lalu bertambah balai samping,
    gapura, payung kebesaran, dan panji."""
    g = GAYA[kode]
    m, acak = Model(), random.Random(31 + tahap)
    tinggi = 0.1 + tahap * 0.09
    bata_kotak(m, -1.2, -1.2, 0, 1.2, 1.2, 0.09, g['batu'], acak)
    lantai(m, 1.2, 1.2, 0.09, g['batu'], acak)
    if tahap:
        bata_kotak(m, -0.98, -0.98, 0.09, 0.98, 0.98, tinggi, warnai(g['batu'], 1.1), acak)
        lantai(m, 0.98, 0.98, tinggi, warnai(g['batu'], 1.1), acak)
        for x, y in ((-0.72, 0.72), (0.68, -0.72)): tempelkan(m, rumah(kode, 1, 2), x, y, tinggi, 0.42, 0.48 + tahap * 0.07)
    # Balai utama: atap kerajaannya yang paling besar.
    utama = Model()
    x, y = 0.66, 0.44
    z = kaki(utama, dict(g, kaki=(g['kaki'][0], g['kaki'][1] * 0.8)), x, y, acak, (4, 3))
    t = {'rendah': 0.36, 'lancip': 0.34, 'kubah': 0.34}.get(g['atap'], 0.44)
    dinding(utama, g, x, y, z, t, acak, 4)
    tiang_hias(utama, [(x + 0.1, s) for s in (-y, -0.2, 0.2, y)], z if g['kaki'][0] == 'batu' else 0, t if g['kaki'][0] == 'batu' else z + t, g['ukir'], 0.024)
    atap = {'lancip': 'limas', 'rendah': 'limas', 'piramida': 'limas'}.get(g['atap'], g['atap'])
    pasang_atap(utama, atap, x + 0.05, y + 0.02, z + t, dict(g, lapis=g.get('lapis', 0) + (tahap if 'lapis' in g else 0)), acak, g['w'], 1.02 + tahap * 0.08)
    if g['kaki'][0] == 'tiang': tangga_kayu(utama, x + 0.08, z)
    tempelkan(m, utama, -0.14, -0.1, tinggi, 1.0 + tahap * 0.1, 1.0 + tahap * 0.12)
    tangga(m, 0.98 if tahap else 0.86, 3, tinggi, warnai(g['batu'], 1.15))
    for y in (-0.36, 0.36):        # tugu gapura
        h = 0.32 + tahap * 0.14
        bata_kotak(m, 1.07, y - 0.08, 0.09, 1.19, y + 0.08, h, g['batu'], acak)
        m.kotak(1.05, y - 0.1, h, 1.21, y + 0.1, h + 0.04, warnai(g['batu'], 1.2))
        m.kerucut(1.13, y, h + 0.04, 0.07, 0, 0.16, g['ukir'], 8)
    for x, y in ((0.95, 0.85), (-0.2, 1.05))[:1 + (tahap > 0)]: payung(m, x, y, 0.09, g['kain'])
    if tahap == 2:
        for x, y in ((-1.1, 1.1), (1.1, -1.1)): panji(m, x, y, 0.09, g['kain'], 1.36)
    return m


# ---------- bangunan pusat ----------
def undakan(m, susun, w, acak, selang=1.12):
    """Teras bertingkat: susun = [(setengah sisi, tinggi), ...]. Hasil: tinggi teratas."""
    z = 0
    for i, (r, t) in enumerate(susun):
        bata_kotak(m, -r, -r, z, r, r, z + t, warnai(w, selang if i % 2 else 1.0), acak)
        lantai(m, r, r, z + t, warnai(w, selang if i % 2 else 1.0), acak)
        z += t
    return z

def sepasang(m, kain, lain=None, z=0.1, t=1.4, r=0.92):
    """Umbul-umbul di sudut kiri dan kanan, supaya tidak menutupi mukanya."""
    umbul(m, -r, r, z, kain, t)
    umbul(m, r, -r, z, lain or kain, t)

def bujur(m, r, z0, z1, w, acak, x=0, y=0):
    bata_kotak(m, x - r, y - r, z0, x + r, y + r, z1, w, acak)

def balai(kode, x, y, tiang, tinggi, atap, besar=1.0, dinding_=True, w=None, lapis=None):
    """Balai besar bertiang keliling, dasar kebanyakan bangunan pusat yang bukan candi."""
    g = GAYA[kode]
    m, acak = Model(), random.Random(17)
    if dinding_: dinding(m, g, x * 0.72, y * 0.72, 0, tinggi, acak, 3)
    tiang_hias(m, keliling(x, y, *tiang), 0, tinggi, warnai(g['ukir'], 0.95) if g['ukir'] != EMAS else GELAP, 0.036, g['ukir'])
    gg = g if lapis is None else dict(g, lapis=lapis)
    pasang_atap(m, atap, x + 0.04, y + 0.04, tinggi, gg, acak, w or g['w'], besar)
    return m

def pusat_pasai():
    """Balairung: balai bertiang berhias ukiran, beratap dua susun, di atas teras batu."""
    g, m, acak = GAYA['pasai'], Model(), random.Random(41)
    z = undakan(m, ((0.98, 0.16), (0.84, 0.16)), g['batu'], acak)
    tangga(m, 0.98, 5, z, warnai(g['batu'], 1.15))
    tiang_hias(m, keliling(0.72, 0.6, 5, 4), z, 0.56, PUTIH, 0.036, EMAS)
    dinding(m, dict(g, bahan='papan'), 0.48, 0.36, z, 0.56, acak, 3)
    zt = z + 0.56
    terpancung(m, 0.92, 0.8, zt - 0.05, 0.5, 0.4, zt + 0.26, (98, 80, 58), 'sirap', acak, 6, EMAS)
    m.kotak(-0.46, -0.36, zt + 0.2, 0.46, 0.36, zt + 0.42, (120, 84, 54))
    for x in (-0.3, -0.1, 0.1, 0.3): m.kotak(x - 0.05, 0.36, zt + 0.28, x + 0.05, 0.375, zt + 0.38, EMAS)
    pelana(m, 0.5, 0.4, zt + 0.42, 0.5, (86, 70, 54), 'sirap', acak, EMAS, 2, False, 0.08, (150, 108, 62))
    for y in (-0.62, 0.62): payung(m, 0.86, y, z, g['kain'], 0.7)
    sepasang(m, g['kain'])
    return m

def pusat_pajajaran():
    """Keraton Pakuan: balai beratap julang ngapak di atas punden batu, dijaga batu tegak."""
    g, m, acak = GAYA['pajajaran'], Model(), random.Random(42)
    z = undakan(m, ((0.98, 0.14), (0.86, 0.14), (0.74, 0.12)), g['batu'], acak, 1.16)
    tangga(m, 0.98, 6, z, warnai(g['batu'], 1.25))
    tempelkan(m, balai('pajajaran', 0.62, 0.5, (4, 3), 0.56, 'julang', 1.4), 0, 0, z)
    for x, y, t in ((0.9, 0.62, 0.5), (0.9, -0.62, 0.42), (0.62, 0.9, 0.36), (-0.2, 0.92, 0.3)):   # batu tegak
        batu_acak(m, acak, x, y, 0.28 if abs(y) < 0.7 else 0.14, 0.075, 0.06, t, (112, 110, 104), 7, 5, 0.12)
    for y in (-0.42, 0.42): payung(m, 0.82, y, z - 0.12, g['kain'], 0.66)
    sepasang(m, g['kain'])
    return m

def relung(m, r, z0, z1, w):
    """Relung berpintu gelap di sisi +x dan +y."""
    l, t = r * 0.42, (z1 - z0)
    for muka in 'xy':
        def k(a0, a1, d, za, zb, c):
            if muka == 'x': m.kotak(r, a0, za, r + d, a1, zb, c)
            else: m.kotak(a0, r, za, a1, r + d, zb, c)
        k(-l, l, 0.05, z0, z0 + t * 0.86, warnai(w, 1.2))
        k(-l * 0.62, l * 0.62, 0.058, z0, z0 + t * 0.7, (42, 38, 36))
        k(-l * 0.8, l * 0.8, 0.085, z0 + t * 0.72, z0 + t * 0.86, warnai(w, 0.86))   # kala

def ratna(m, x, y, z, s, w):
    """Puncak kecil berbentuk ratna di atas alas."""
    m.kerucut(x, y, z, 0.62 * s, 0.62 * s, 0.22 * s, warnai(w, 0.9), 10)
    m.bola(x, y, z + 0.5 * s, 0.5 * s, 0.5 * s, 0.46 * s, w, 12, 7)
    m.kerucut(x, y, z + 0.8 * s, 0.24 * s, 0.05 * s, 0.7 * s, warnai(w, 1.1), 8)

def pusat_mataram():
    """Candi batu andesit bertingkat dengan deretan ratna, terinspirasi candi-candi di Prambanan."""
    m, acak, w = Model(), random.Random(43), ANDESIT
    undakan(m, ((0.98, 0.14), (0.86, 0.26)), w, acak, 1.1)
    m.kotak(-0.9, -0.9, 0.38, 0.9, 0.9, 0.43, warnai(w, 1.24))
    tangga(m, 0.86, 6, 0.42, warnai(w, 1.2))
    for y in (-0.24, 0.24):
        m.batang((1.28, y, 0.08), (0.86, y, 0.46), 0.05, warnai(w, 0.9))
        m.bola(1.28, y, 0.1, 0.075, 0.065, 0.075, warnai(w, 1.1), 8, 6)
    for a in np.linspace(-0.8, 0.8, 5):        # pagar langkan
        for x, y in ((a, 0.82), (0.82, a), (-0.82, a)):
            if abs(y) < 0.3 and x > 0.7: continue
            ratna(m, x, y, 0.43, 0.13, warnai(w, 1.06))
    bujur(m, 0.54, 0.43, 0.55, warnai(w, 0.92), acak)
    bujur(m, 0.47, 0.55, 1.04, w, acak)
    for x, y in ((0.47, 0.47), (0.47, -0.47), (-0.47, 0.47)): m.kotak(x - 0.05, y - 0.05, 0.55, x + 0.05, y + 0.05, 1.04, warnai(w, 1.16))
    relung(m, 0.47, 0.55, 1.04, w)
    z = 1.04
    for r, t in ((0.56, 0.08), (0.4, 0.22), (0.44, 0.06), (0.29, 0.2), (0.33, 0.05), (0.18, 0.16)):
        bujur(m, r, z, z + t, warnai(w, 1.18 if t < 0.1 else 0.96), acak)
        z += t
        if t < 0.1:
            for a in (-1, 0, 1):
                for x, y in ((a, 1), (1, a), (-1, a)): ratna(m, x * r * 0.86, y * r * 0.86, z, 0.1, warnai(w, 1.08))
    ratna(m, 0, 0, z, 0.32, warnai(w, 1.1))
    for y in (-0.5, 0.5): arca(m, 0.95, y, 0.14, warnai(w, 1.15))
    return m

def pusat_majapahit():
    """Candi bata merah yang langsing dan bertingkat-tingkat, terinspirasi candi di Trowulan."""
    m, acak, w = Model(), random.Random(44), BATA
    undakan(m, ((0.98, 0.14), (0.84, 0.18), (0.68, 0.16)), w, acak, 0.9)
    m.kotak(-0.72, -0.72, 0.46, 0.72, 0.72, 0.5, (214, 138, 96))
    tangga(m, 0.84, 7, 0.48, (206, 128, 88))
    bujur(m, 0.46, 0.5, 0.62, warnai(w, 0.88), acak)
    bujur(m, 0.38, 0.62, 1.16, w, acak)
    relung(m, 0.38, 0.62, 1.16, w)
    for z in (0.7, 0.86, 1.02):
        for s in (-1, 1): m.kotak(0.3 * s - 0.03, 0.38, z, 0.3 * s + 0.03, 0.395, z + 0.09, (226, 168, 124))
    z, r = 1.16, 0.54
    while r > 0.14:                 # pelipit yang mengecil ke atas
        bujur(m, r, z, z + 0.05, (220, 146, 102), acak)
        bujur(m, r - 0.07, z + 0.05, z + 0.14, warnai(w, 0.95), acak)
        for x, y in ((r - 0.04, r - 0.04), (r - 0.04, -r + 0.04), (-r + 0.04, r - 0.04)):
            m.kerucut(x, y, z + 0.05, 0.035, 0, 0.12, (226, 168, 124), 4)
        z += 0.14; r -= 0.06
    bujur(m, 0.1, z, z + 0.1, w, acak)
    m.kerucut(0, 0, z + 0.1, 0.08, 0, 0.24, EMAS, 8)
    for y in (-0.62, 0.62):         # tugu bentar di depan
        bujur(m, 0.1, 0.14, 0.52, w, acak, 0.9, y)
        m.kotak(0.78, y - 0.12, 0.52, 1.02, y + 0.12, 0.56, (220, 146, 102))
        m.kerucut(0.9, y, 0.56, 0.09, 0.02, 0.2, warnai(w, 1.05), 4)
    sepasang(m, GAYA['majapahit']['kain'])
    return m

def pusat_bali():
    """Puri: gapura belah di depan dan meru beratap ijuk bersusun di belakangnya."""
    g, m, acak = GAYA['bali'], Model(), random.Random(45)
    paras = (190, 180, 160)
    undakan(m, ((0.98, 0.14), (0.88, 0.1)), (166, 156, 140), acak)
    bujur(m, 0.42, 0.24, 0.42, BATA, acak, -0.28, -0.1)
    bujur(m, 0.36, 0.42, 0.52, paras, acak, -0.28, -0.1)
    bujur(m, 0.26, 0.52, 0.86, BATA, acak, -0.28, -0.1)
    m.kotak(-0.02, -0.2, 0.52, 0.0, 0.0, 0.82, EMAS)
    m.kotak(-0.02, -0.16, 0.52, 0.008, -0.04, 0.78, HITAM)
    atap = Model()
    z = 0.0
    for i in range(5):              # tumpang meru
        r = 0.5 - i * 0.07
        terpancung(atap, r, r, z, r * 0.42, r * 0.42, z + 0.2, IJUK, 'jerami', acak, 5)
        atap.kotak(-r * 0.4, -r * 0.4, z + 0.16, r * 0.4, r * 0.4, z + 0.3, (132, 88, 52))
        z += 0.27
    atap.kerucut(0, 0, z, 0.06, 0, 0.22, EMAS, 8)
    tempelkan(m, atap, -0.28, -0.1, 0.86)
    for s in (-1, 1):               # candi bentar: dua belahan yang bercermin
        for k, (l, t0, t1) in enumerate(((0.3, 0.24, 0.42), (0.25, 0.42, 0.68), (0.19, 0.68, 0.9), (0.13, 0.9, 1.08), (0.07, 1.08, 1.24))):
            y0, y1 = (0.12, 0.12 + l) if s > 0 else (-0.12 - l, -0.12)
            bata_kotak(m, 0.62 - 0.02 * (4 - k), y0, t0, 0.78 + 0.02 * (4 - k), y1, t1, BATA if k % 2 == 0 else paras, acak)
            m.kotak(0.6 - 0.02 * (4 - k), y0, t1 - 0.03, 0.8 + 0.02 * (4 - k), y1 + (0.03 if s > 0 else 0), t1, paras)
        arca(m, 0.94, s * 0.34, 0.14, paras)
        payung(m, 0.42, s * 0.72, 0.24, g['kain'] if s > 0 else (232, 200, 80), 0.72)
    sepasang(m, (240, 236, 224), (46, 42, 44))
    tangga(m, 0.9, 4, 0.22, paras)
    return m

def pusat_selaparang():
    """Balairung Sasak: balai bertiang di atas lantai tinggi, beratap alang-alang dua susun."""
    g, m, acak = GAYA['selaparang'], Model(), random.Random(46)
    z = undakan(m, ((0.98, 0.14), (0.86, 0.14), (0.76, 0.12)), g['batu'], acak, 1.12)
    tangga(m, 0.98, 6, z, warnai(g['batu'], 1.2))
    tiang_hias(m, keliling(0.62, 0.62, 4, 4), z, 0.48, (128, 86, 50), 0.036, g['kain'])
    dinding(m, dict(g, bahan='papan', dinding=(150, 104, 62)), 0.4, 0.4, z, 0.5, acak, 2)
    zt = z + 0.48
    terpancung(m, 0.86, 0.86, zt - 0.12, 0.36, 0.36, zt + 0.42, g['w'], 'jerami', acak, 7)
    m.kotak(-0.32, -0.32, zt + 0.36, 0.32, 0.32, zt + 0.58, (140, 98, 58))
    for a in (-0.2, 0, 0.2):
        m.kotak(a - 0.05, 0.32, zt + 0.42, a + 0.05, 0.334, zt + 0.54, g['kain'])
        m.kotak(0.32, a - 0.05, zt + 0.42, 0.334, a + 0.05, zt + 0.54, g['kain'])
    terpancung(m, 0.5, 0.5, zt + 0.52, 0.04, 0.04, zt + 1.12, warnai(g['w'], 0.95), 'jerami', acak, 7)
    m.kerucut(0, 0, zt + 1.08, 0.07, 0, 0.26, EMAS, 8)
    for y in (-0.52, 0.52): payung(m, 0.84, y, 0.28, g['kain'], 0.66)
    sepasang(m, g['kain'])
    return m

def pusat_bima():
    """Istana Asi: istana kayu dua lantai, dengan tiang bendera berkaki tiga di depannya."""
    g, m, acak = GAYA['bima'], Model(), random.Random(47)
    z = undakan(m, ((0.98, 0.12),), g['batu'], acak)
    tiang_hias(m, keliling(0.68, 0.56, 5, 4), z, 0.5, (214, 196, 150), 0.036)
    dinding(m, dict(g, dinding=(168, 122, 76)), 0.52, 0.42, z, 0.5, acak, 3)
    m.kotak(-0.76, -0.64, z + 0.5, 0.76, 0.64, z + 0.56, GELAP)
    dinding(m, dict(g, dinding=(142, 96, 58)), 0.66, 0.54, z + 0.56, 0.42, acak, 4)
    zt = z + 0.98
    terpancung(m, 0.88, 0.76, zt - 0.05, 0.46, 0.34, zt + 0.32, (104, 82, 60), 'sirap', acak, 6, g['ukir'])
    terpancung(m, 0.5, 0.38, zt + 0.34, 0.3, 0.015, zt + 0.86, (92, 74, 56), 'sirap', acak, 6, g['ukir'])
    nok(m, 0.32, zt + 0.86, EMAS)
    tanduk(m, 0.32, zt + 0.86, EMAS, 0.18)
    serambi = Model()
    tiang_hias(serambi, ((0.16, -0.2), (0.16, 0.2)), 0, 0.42, (214, 196, 150), 0.03)
    pelana(serambi, 0.2, 0.22, 0.42, 0.26, (104, 82, 60), 'sirap', acak, g['ukir'], 1)
    tempelkan(m, serambi, 0.76, 0, z)
    tangga(m, 0.98, 2, z, warnai(g['batu'], 1.2))
    for a in range(3):              # kasipahu
        m.batang((0.7 + 0.16 * math.cos(a * 2.1), 0.84 + 0.12 * math.sin(a * 2.1), z), (0.7, 0.84, z + 1.0), 0.02, GELAP)
    m.batang((0.7, 0.84, z + 0.9), (0.7, 0.84, z + 1.6), 0.018, GELAP)
    m.segiempat((0.7, 0.84, z + 1.58), (0.7, 1.2, z + 1.52), (0.7, 1.2, z + 1.3), (0.7, 0.84, z + 1.34), g['kain'])
    payung(m, 0.86, -0.7, z, g['kain'], 0.66)
    return m

def pusat_umalulu():
    """Rumah menara Sumba yang besar, dengan kubur batu dan tanduk kerbau di depannya."""
    g, m, acak = GAYA['umalulu'], Model(), random.Random(48)
    z = undakan(m, ((0.98, 0.1), (0.9, 0.08)), g['batu'], acak)
    inti = Model()
    for x, y in keliling(0.74, 0.7, 5, 5): inti.batang((x, y, 0), (x, y, 0.62), 0.036, GELAP)
    inti.kotak(-0.78, -0.74, 0.24, 0.78, 0.74, 0.3, (120, 84, 52))
    dinding(inti, g, 0.56, 0.52, 0.3, 0.34, acak, 3)
    terpancung(inti, 0.98, 0.94, 0.52, 0.36, 0.36, 0.98, g['w'], 'jerami', acak, 7)
    terpancung(inti, 0.37, 0.37, 0.96, 0.22, 0.05, 2.1, warnai(g['w'], 0.94), 'jerami', acak, 12)
    nok(inti, 0.26, 2.1, (96, 68, 44), 0.045)
    for s in (-1, 1):
        inti.batang((s * 0.22, 0, 2.06), (s * 0.3, 0, 2.4), 0.024, (110, 78, 48))
        inti.bola(s * 0.31, 0, 2.42, 0.04, 0.04, 0.04, g['kain'], 8, 5)
    tempelkan(m, inti, -0.12, -0.12, z)
    for x, y in ((0.8, 0.62), (0.42, 0.86)):      # kubur batu
        for a, b in ((-0.09, -0.07), (0.09, -0.07), (-0.09, 0.07), (0.09, 0.07)):
            m.kotak(x + a - 0.025, y + b - 0.025, 0.1, x + a + 0.025, y + b + 0.025, 0.28, (104, 100, 92))
        m.kotak(x - 0.18, y - 0.14, 0.26, x + 0.18, y + 0.14, 0.36, (128, 124, 114))
    for y in (-0.62, -0.4):                        # tiang tanduk kerbau
        m.batang((0.9, y, 0.1), (0.9, y, 0.66), 0.026, GELAP)
        for s in (-1, 1): m.batang((0.9, y, 0.58), (0.9, y + s * 0.13, 0.72), 0.018, (70, 62, 56))
    sepasang(m, g['kain'], r=0.94)
    return m

def pusat_larantuka():
    """Balai Raja: balai adat beratap lontar yang tinggi, dengan tiang ukir dan batu persembahan."""
    g, m, acak = GAYA['larantuka'], Model(), random.Random(49)
    z = undakan(m, ((0.98, 0.16), (0.82, 0.14)), g['batu'], acak, 1.15)
    tangga(m, 0.98, 5, z, warnai(g['batu'], 1.25))
    tiang_hias(m, keliling(0.62, 0.62, 4, 4), z, 0.56, (140, 84, 50), 0.042, g['kain'])
    m.kotak(-0.66, -0.66, z + 0.18, 0.66, 0.66, z + 0.23, (150, 110, 66))
    for x, y in ((0.62, 0), (0, 0.62)):
        if x: m.kotak(0.62, -0.6, z + 0.3, 0.64, 0.6, z + 0.34, (170, 124, 74))
        else: m.kotak(-0.6, 0.62, z + 0.3, 0.6, 0.64, z + 0.34, (170, 124, 74))
    zt = z + 0.56
    terpancung(m, 0.88, 0.88, zt - 0.1, 0.52, 0.52, zt + 0.34, g['w'], 'jerami', acak, 6)
    terpancung(m, 0.56, 0.56, zt + 0.36, 0.06, 0.06, zt + 1.3, warnai(g['w'], 0.94), 'jerami', acak, 10)
    m.kerucut(0, 0, zt + 1.26, 0.09, 0.03, 0.12, (96, 68, 44), 8)
    m.bola(0, 0, zt + 1.44, 0.07, 0.07, 0.06, g['kain'], 10, 6)
    m.batang((0, 0, zt + 1.4), (0, 0, zt + 1.68), 0.014, EMAS)
    for y in (-0.44, 0.44):                        # tiang ukir
        m.kerucut(0.9, y, 0.16, 0.06, 0.05, 0.62, (150, 88, 52), 8)
        for k in range(3): m.kerucut(0.9, y, 0.26 + k * 0.15, 0.072, 0.072, 0.04, (230, 214, 170) if k % 2 else g['kain'], 8)
        m.bola(0.9, y, 0.84, 0.07, 0.07, 0.08, (150, 88, 52), 8, 6)
    for i in range(5):                             # batu persembahan
        batu_acak(m, acak, 0.5 + 0.13 * math.cos(i * 1.26), 0.88 + 0.07 * math.sin(i * 1.26), 0.16, 0.05, 0.045, 0.1 + 0.03 * (i % 2), (120, 116, 108), 6, 4, 0.15)
    sepasang(m, g['kain'])
    return m

def pusat_wehali():
    """Rumah Agung: rumah adat beratap jerami bundar yang nyaris menyentuh tanah, di lingkaran batu."""
    g, m, acak = GAYA['wehali'], Model(), random.Random(50)
    bata_bundar(m, 0, 1.0, 0.98, 0.14, g['batu'], acak, 30)
    bata_bundar(m, 0.14, 0.86, 0.85, 0.12, warnai(g['batu'], 1.12), acak, 28)
    z = 0.26
    inti = Model()
    for i in range(10):
        a = i * math.tau / 10 + 0.3
        inti.batang((0.6 * math.cos(a), 0.6 * math.sin(a), 0), (0.6 * math.cos(a), 0.6 * math.sin(a), 0.46), 0.036, GELAP)
    inti.kerucut(0, 0, 0, 0.5, 0.5, 0.5, g['dinding'], 16)
    kubah(inti, 0.86, 0.8, 0.24, 1.42, g['w'], 'jerami', acak, ((1, 0), (0.97, 0.14), (0.84, 0.36), (0.62, 0.6), (0.36, 0.82), (0.1, 1)), 26, 0.4)
    inti.kerucut(0, 0, 1.6, 0.13, 0.05, 0.2, (104, 80, 54), 10)
    inti.batang((0, 0, 1.74), (0, 0, 2.06), 0.018, GELAP)
    inti.bola(0, 0, 1.98, 0.05, 0.05, 0.05, EMAS, 8, 5)
    for s in (-1, 1): inti.batang((0, 0, 1.78), (0, s * 0.2, 1.94), 0.018, GELAP)   # tanduk
    # Pintu di depan, di bawah atap yang diangkat.
    inti.kotak(0.6, -0.17, 0, 0.86, 0.17, 0.42, warnai(g['dinding'], 0.8))
    inti.kotak(0.86, -0.13, 0, 0.88, 0.13, 0.38, HITAM)
    for y in (-0.17, 0.17): inti.batang((0.88, y, 0), (0.88, y, 0.46), 0.028, g['ukir'])
    pintu = Model()
    pelana(pintu, 0.16, 0.2, 0.44, 0.2, warnai(g['w'], 0.94), 'jerami', acak, g['ukir'])
    tempelkan(inti, pintu, 0.74, 0, 0)
    tempelkan(m, inti, -0.08, -0.05, z)
    tangga(m, 0.9, 4, z, warnai(g['batu'], 1.2))
    for i in range(3):                             # kayu cendana
        for k in range(3 - i): m.batang((0.34 + k * 0.1 + i * 0.05, 0.72, 0.19 + i * 0.08), (0.34 + k * 0.1 + i * 0.05, 1.02, 0.19 + i * 0.08), 0.045, (206, 160, 104))
    sepasang(m, g['kain'], r=0.72)
    return m

def pusat_tanjungpura():
    """Keraton kayu bertiang tinggi, beratap limas bersusun, dengan balai penyambut di depannya."""
    g, m, acak = GAYA['tanjungpura'], Model(), random.Random(51)
    undakan(m, ((0.98, 0.1),), g['batu'], acak)
    inti = Model()
    z = kaki(inti, dict(g, kaki=('tiang', 0.38)), 0.72, 0.6, acak, (5, 4))
    dinding(inti, g, 0.66, 0.54, z, 0.46, acak, 4)
    terpancung(inti, 0.9, 0.78, z + 0.4, 0.52, 0.42, z + 0.66, g['w'], 'sirap', acak, 6, EMAS)
    inti.kotak(-0.46, -0.36, z + 0.6, 0.46, 0.36, z + 0.84, g['dinding'])
    for x in (-0.28, 0, 0.28): inti.kotak(x - 0.07, 0.36, z + 0.68, x + 0.07, 0.375, z + 0.8, (110, 84, 52))
    terpancung(inti, 0.6, 0.5, z + 0.8, 0.28, 0.015, z + 1.34, (84, 68, 56), 'sirap', acak, 7, EMAS)
    nok(inti, 0.3, z + 1.34, EMAS)
    for s in (-1, 1): inti.kerucut(s * 0.3, 0, z + 1.34, 0.036, 0, 0.24, EMAS, 6)
    depan = Model()
    tiang_hias(depan, ((0.16, -0.24), (0.16, 0.24), (-0.12, -0.24), (-0.12, 0.24)), 0, z + 0.4, (240, 232, 210), 0.028)
    depan.kotak(-0.2, -0.28, z - 0.06, 0.22, 0.28, z, GELAP)
    pelana(depan, 0.2, 0.28, z + 0.4, 0.28, g['w'], 'sirap', acak, EMAS, 1)
    tempelkan(inti, depan, 0.84, 0, 0)
    tangga_kayu(inti, 1.06, z)
    tempelkan(m, inti, -0.14, -0.06, 0.1)
    for x, y in ((0.86, 0.72), (0.86, -0.72)): payung(m, x, y, 0.1, g['kain'], 0.7)
    for x, y in ((-0.9, 0.9), (0.9, -0.92)): panji(m, x, y, 0.05, g['kain'], 1.4)
    return m

def pusat_dipa():
    """Candi Agung: teras dan bilik bata, dinaungi atap bubungan tinggi (atapnya rekaan)."""
    g, m, acak = GAYA['dipa'], Model(), random.Random(52)
    z = undakan(m, ((0.98, 0.16), (0.84, 0.16), (0.7, 0.14)), BATA, acak, 0.9)
    tangga(m, 0.98, 7, z, (206, 128, 88))
    tiang_hias(m, keliling(0.58, 0.52, 4, 4), z, 0.54, (112, 76, 46), 0.036, EMAS)
    bujur(m, 0.36, z, z + 0.54, warnai(BATA, 1.08), acak)
    m.kotak(0.36, -0.15, z, 0.385, 0.15, z + 0.46, EMAS)
    m.kotak(0.36, -0.11, z, 0.392, 0.11, z + 0.42, HITAM)
    zt = z + 0.54
    terpancung(m, 0.82, 0.74, zt - 0.05, 0.42, 0.36, zt + 0.24, g['w1'], 'sirap', acak, 6, EMAS)
    terpancung(m, 0.44, 0.38, zt + 0.22, 0.34, 0.015, zt + 1.24, g['w'], 'sirap', acak, 11, EMAS)
    nok(m, 0.38, zt + 1.24, EMAS)
    for s in (-1, 1): m.batang((s * 0.36, 0, zt + 1.24), (s * 0.48, 0, zt + 1.5), 0.024, EMAS)
    for x, y in ((0.84, 0.84), (0.84, -0.84), (-0.84, 0.84)):
        bujur(m, 0.08, 0.16, 0.36, BATA, acak, x, y)
        m.kerucut(x, y, 0.36, 0.08, 0, 0.18, EMAS, 8)
    for y in (-0.5, 0.5): payung(m, 0.88, y, 0.16, g['kain'], 0.72)
    return m

def pusat_kutai():
    """Teras pemujaan bata dengan bilik kecil, dikelilingi tujuh tiang batu yupa."""
    g, m, acak = GAYA['kutai'], Model(), random.Random(53)
    w = (190, 112, 76)
    z = undakan(m, ((0.98, 0.18), (0.62, 0.16), (0.5, 0.12)), w, acak, 1.12)
    tangga(m, 0.62, 5, z, warnai(w, 1.2))
    tangga(m, 0.98, 3, 0.18, warnai(w, 1.2))
    bujur(m, 0.34, z, z + 0.52, warnai(w, 0.95), acak)
    relung(m, 0.34, z, z + 0.52, w)
    zt = z + 0.52
    for r, t in ((0.42, 0.06), (0.3, 0.16), (0.34, 0.05), (0.22, 0.14), (0.25, 0.04), (0.13, 0.14)):
        bujur(m, r, zt, zt + t, warnai(w, 1.18 if t < 0.1 else 0.95), acak)
        zt += t
    m.kerucut(0, 0, zt, 0.1, 0.02, 0.36, EMAS, 10)
    for i in range(3): m.kerucut(0, 0, zt + 0.05 + i * 0.09, 0.1 - i * 0.022, 0.1 - i * 0.022, 0.022, EMAS, 10)
    for x, y, t in ((0.8, 0.5, 0.62), (0.8, 0.8, 0.52), (0.5, 0.82, 0.66), (0.14, 0.84, 0.54), (-0.24, 0.82, 0.6), (0.8, -0.5, 0.66), (0.8, -0.82, 0.54)):
        a = acak.uniform(-0.05, 0.05)              # yupa: tiang batu bertulisan, agak miring
        for k in range(4):
            f = k / 4
            m.kerucut(x + a * f, y, 0.18 + t * f, 0.075 - 0.006 * k, 0.07 - 0.006 * k, t / 4, warnai((150, 150, 142), acak.uniform(0.92, 1.1)), 6, (a / 4, 0))
        m.kerucut(x + a, y, 0.18 + t, 0.05, 0.02, 0.05, (166, 166, 158), 6)
        for k in range(3): m.kotak(x + 0.05, y - 0.04, 0.28 + k * 0.08, x + 0.078, y + 0.04, 0.295 + k * 0.08, (92, 92, 88))
    for y in (-0.28, 0.28): payung(m, 0.72, y, 0.18, g['kain'], 0.72)
    sepasang(m, g['kain'], z=0.18)
    return m

def balla(kode, lapis, warna_tiang, tingkat):
    """Rumah raja Bugis dan Makassar: tiang tinggi berderet, muka atap bersusun, tangga beratap."""
    g, m, acak = GAYA[kode], Model(), random.Random(54 + lapis)
    for i in range(6):
        for j in range(5):
            x, y = -0.7 + 1.4 * i / 5, -0.52 + 1.04 * j / 4
            m.kotak(x - 0.045, y - 0.045, 0, x + 0.045, y + 0.045, 0.035, warnai(g['batu'], 1.1))
            m.kerucut(x, y, 0.03, 0.03, 0.028, 0.5, warna_tiang, 6)
    m.kotak(-0.8, -0.62, 0.5, 0.8, 0.62, 0.56, GELAP)
    dinding(m, g, 0.72, 0.54, 0.56, 0.44, acak, 5)
    pelana(m, 0.76, 0.6, 1.0, 0.74 + tingkat * 0.06, g['w'], 'sirap', acak, g['ukir'], lapis, True, 0.06, warnai(g['dinding'], 1.15))
    serambi = Model()
    for x, y in ((0.2, -0.22), (0.2, 0.22)): serambi.kerucut(x, y, 0, 0.03, 0.028, 0.9, warna_tiang, 6)
    serambi.kotak(-0.1, -0.26, 0.48, 0.24, 0.26, 0.54, GELAP)
    pelana(serambi, 0.2, 0.26, 0.9, 0.34, g['w'], 'sirap', acak, g['ukir'], max(1, lapis - 2), True)
    tempelkan(m, serambi, 0.84, 0, 0)
    tangga_kayu(m, 1.06, 0.54)
    return m

def pusat_gowa():
    """Balla Lompoa di balik tembok bata Somba Opu."""
    g, m, acak = GAYA['gowa'], Model(), random.Random(55)
    undakan(m, ((0.98, 0.14),), g['batu'], acak)
    tempelkan(m, balla('gowa', 4, (74, 52, 38), 1), -0.16, -0.12, 0.14, 0.9, 1.0)
    for (x0, y0, x1, y1) in ((0.8, 0.36, 0.94, 0.94), (0.8, -0.94, 0.94, -0.36), (-0.94, 0.8, 0.8, 0.94)):   # tembok benteng
        bata_kotak(m, x0, y0, 0.14, x1, y1, 0.38, warnai(g['batu'], 1.05), acak)
        panjang = max(x1 - x0, y1 - y0)
        for k in range(int(panjang / 0.18)):
            a = k * 0.18 + 0.02
            if x1 - x0 > y1 - y0: m.kotak(x0 + a, y0, 0.38, x0 + a + 0.1, y1, 0.46, warnai(g['batu'], 1.15))
            else: m.kotak(x0, y0 + a, 0.38, x1, y0 + a + 0.1, 0.46, warnai(g['batu'], 1.15))
    for x, y in ((-0.87, 0.87), (0.87, -0.87)): panji(m, x, y, 0.4, g['kain'], 1.3)
    return m

def pusat_luwu():
    """Langkanae: istana kayu bermuka lima susun di atas deretan tiang."""
    g, m, acak = GAYA['luwu'], Model(), random.Random(56)
    z = undakan(m, ((0.98, 0.1), (0.9, 0.08)), g['batu'], acak, 1.1)
    tempelkan(m, balla('luwu', 5, (206, 190, 158), 2), -0.12, -0.04, z, 0.98, 1.06)
    for y in (-0.6, 0.6):                          # landasan dan bilah pamor
        m.kotak(0.76, y - 0.08, z, 0.92, y + 0.08, z + 0.12, (110, 76, 46))
        m.kotak(0.74, y - 0.06, z + 0.12, 0.94, y + 0.06, z + 0.18, (92, 96, 106))
        m.batang((0.84, y, z + 0.18), (0.84, y, z + 0.5), 0.016, (206, 210, 220))
    sepasang(m, g['kain'])
    return m

def pusat_ternate():
    """Kedaton: istana berdinding putih di atas teras karang tinggi, bertangga kembar."""
    g, m, acak = GAYA['ternate'], Model(), random.Random(57)
    z = undakan(m, ((0.98, 0.26), (0.8, 0.22)), g['batu'], acak, 1.08)
    m.kotak(-0.84, -0.84, z, 0.84, 0.84, z + 0.04, warnai(g['batu'], 1.12))
    z += 0.04
    for s in (-1, 1):                              # tangga kembar
        for i in range(6): m.kotak(0.8, s * (0.1 + i * 0.09) - 0.05, 0, 1.0, s * (0.1 + i * 0.09) + 0.05, z - i * z / 6.5, warnai(g['batu'], 1.14 if i % 2 else 1.04))
    m.kotak(0.8, -0.1, 0, 1.0, 0.1, z, warnai(g['batu'], 1.1))
    tiang_hias(m, keliling(0.68, 0.62, 5, 4), z, 0.5, (246, 242, 230), 0.04, g['ukir'])
    dinding(m, g, 0.5, 0.44, z, 0.5, acak, 3)
    zt = z + 0.5
    terpancung(m, 0.88, 0.82, zt - 0.05, 0.46, 0.38, zt + 0.32, (112, 88, 62), 'jerami', acak, 6, g['kain'])
    m.kotak(-0.42, -0.34, zt + 0.26, 0.42, 0.34, zt + 0.46, PUTIH)
    for x in (-0.24, 0, 0.24): m.kotak(x - 0.06, 0.34, zt + 0.32, x + 0.06, 0.352, zt + 0.42, g['kain'])
    terpancung(m, 0.56, 0.48, zt + 0.42, 0.24, 0.015, zt + 0.9, (98, 78, 58), 'jerami', acak, 6, g['kain'])
    nok(m, 0.26, zt + 0.9, EMAS)
    m.kerucut(0, 0, zt + 0.9, 0.05, 0, 0.26, EMAS, 8)
    for x, y in ((0.6, 0.9), (-0.3, 0.9)):         # pohon cengkih muda di halaman
        m.batang((x, y, 0.26), (x, y, 0.5), 0.024, GELAP)
        m.kerucut(x, y, 0.42, 0.13, 0.02, 0.42, (52, 104, 56), 9)
    for x, y in ((-0.88, 0.88), (0.9, -0.88)): panji(m, x, y, 0.26, g['kain'], 1.3)
    return m

def pusat_jailolo():
    """Sasadu: balai adat tanpa dinding, atap rumbianya merendah di kedua ujung sebagai tanda hormat."""
    g, m, acak = GAYA['jailolo'], Model(), random.Random(58)
    bata_kotak(m, -0.98, -0.86, 0, 0.98, 0.86, 0.14, g['batu'], acak)
    inti = Model()
    for x, y in keliling(0.62, 0.46, 5, 3) + [(0, 0), (-0.3, 0), (0.3, 0)]:
        inti.kerucut(x, y, 0, 0.042, 0.036, 0.72, (150, 104, 60), 8)
        inti.kerucut(x, y, 0.3, 0.05, 0.05, 0.05, (232, 214, 120), 8)
    for y in (-0.5, 0.5): inti.kotak(-0.66, y - 0.1, 0.17, 0.66, y + 0.1, 0.21, (170, 124, 74))   # bangku
    inti.kotak(-0.24, -0.14, 0.2, 0.24, 0.14, 0.26, (150, 104, 60))
    kubah(inti, 0.98, 0.8, 0.5, 1.02, g['w'], 'jerami', acak, ((1, 0), (0.82, 0.24), (0.5, 0.62), (0.14, 1)), 26, 0.55)
    nok(inti, 0.3, 1.52, (110, 82, 52), 0.06)
    for x in (-0.3, 0, 0.3):                      # bola ijuk dan kain di bubungan
        inti.bola(x, 0, 1.6, 0.06, 0.06, 0.06, IJUK, 8, 5)
        inti.batang((x, 0, 1.6), (x, 0, 1.86), 0.012, GELAP)
        inti.segitiga((x, 0, 1.86), (x, 0, 1.72), (x, 0.18, 1.79), g['kain'] if x else (236, 210, 90))
    tempelkan(m, inti, 0, 0, 0.14)
    for x in (-0.6, -0.2, 0.2, 0.6): m.kotak(x - 0.08, 0.79, 0.5, x + 0.08, 0.81, 0.66, g['kain'] if abs(x) < 0.4 else (236, 210, 90))
    tangga(m, 0.98, 2, 0.14, warnai(g['batu'], 1.25))
    umbul(m, -0.92, 0.82, 0.12, g['kain'], 1.4)
    umbul(m, 0.92, -0.82, 0.12, g['kain'], 1.4)
    return m

def pusat_sahulau():
    """Baileo: balai musyawarah terbuka di atas tiang, dengan batu pamali di depannya."""
    g, m, acak = GAYA['sahulau'], Model(), random.Random(59)
    z = undakan(m, ((0.98, 0.14),), g['batu'], acak)
    inti = Model()
    for x, y in keliling(0.7, 0.56, 5, 4) + [(-0.35, 0), (0, 0), (0.35, 0)]:
        inti.kerucut(x, y, 0, 0.044, 0.04, 0.92, (112, 78, 50), 8)
    inti.kotak(-0.78, -0.64, 0.26, 0.78, 0.64, 0.33, (150, 108, 66))
    for y in (-0.62, 0.62): inti.kotak(-0.74, y - 0.012, 0.44, 0.74, y + 0.012, 0.49, g['ukir'])
    for k in range(13):                            # pagar langkan berukir
        x = -0.72 + k * 0.12
        inti.kotak(x - 0.03, 0.608, 0.33, x + 0.03, 0.625, 0.45, (236, 226, 200) if k % 2 else (46, 40, 40))
    for y0, y1 in ((-0.62, -0.18), (0.18, 0.62)):
        inti.kotak(0.756, y0, 0.44, 0.78, y1, 0.49, g['ukir'])
        inti.kotak(0.76, y0, 0.33, 0.772, y1, 0.44, (46, 40, 40))
    pasang_atap(inti, 'baileo', 0.76, 0.62, 0.92, g, acak, g['w'], 1.25)
    tangga_kayu(inti, 0.8, 0.32)
    tempelkan(m, inti, -0.1, -0.08, z)
    for x, y, r in ((0.84, 0.56, 0.11), (0.7, 0.72, 0.09), (0.9, 0.74, 0.08)): batu_acak(m, acak, x, y, z, r, r * 0.9, r * 1.1, (120, 122, 120), 7, 5, 0.16)
    m.kotak(0.68, 0.5, z + 0.2, 0.98, 0.74, z + 0.26, (142, 142, 136))
    sepasang(m, g['kain'], (196, 60, 44))
    return m

def pusat_onin():
    """Balai Raja di atas ratusan tiang, beratap daun sagu, dengan tiang ukir berwarna di depannya."""
    g, m, acak = GAYA['onin'], Model(), random.Random(60)
    undakan(m, ((0.98, 0.08),), (150, 136, 108), acak)
    inti = Model()
    for i in range(9):
        for j in range(6):
            x, y = -0.76 + i * 0.19, -0.56 + j * 0.224
            inti.batang((x + acak.uniform(-0.04, 0.04), y + acak.uniform(-0.04, 0.04), 0), (x, y, 0.62), 0.02, warnai((112, 82, 54), acak.uniform(0.85, 1.15)), 5)
    inti.kotak(-0.86, -0.66, 0.6, 0.98, 0.66, 0.66, (130, 94, 58))
    dinding(inti, g, 0.7, 0.52, 0.66, 0.34, acak, 4)
    pelana(inti, 0.78, 0.6, 1.0, 0.66, g['w'], 'jerami', acak, (92, 66, 44), 1, True, 0.14, (168, 130, 78))
    for y in (-0.58, 0.58): inti.batang((0.94, y, 0.66), (0.94, y, 0.86), 0.022, GELAP)
    inti.batang((0.94, -0.58, 0.84), (0.94, -0.18, 0.84), 0.016, GELAP)
    inti.batang((0.94, 0.18, 0.84), (0.94, 0.58, 0.84), 0.016, GELAP)
    tangga_kayu(inti, 0.98, 0.64)
    tempelkan(m, inti, -0.2, -0.1, 0.08, 0.98)
    for x, y in ((0.86, 0.62), (0.56, 0.86), (0.86, -0.72)):    # tiang ukir
        m.kerucut(x, y, 0.08, 0.055, 0.045, 0.86, (110, 74, 46), 8)
        for k in range(4): m.kerucut(x, y, 0.2 + k * 0.18, 0.066, 0.066, 0.06, ((236, 226, 204), (196, 58, 40), (40, 36, 36))[k % 3], 8)
        for s in (-1, 1): m.batang((x, y, 0.9), (x, y + s * 0.13, 1.06), 0.02, (236, 226, 204))
    sepasang(m, g['kain'], (196, 58, 40), z=0.05)
    return m


# ---------- keluaran ----------
UKURAN = {
    'candi': dict(lebar=360, tinggi=420, ax=180, ay=320, bayang=2.5),
    'rumah': dict(lebar=320, tinggi=290, ax=152, ay=215, bayang=1.7),
    'istana': dict(lebar=440, tinggi=420, ax=220, ay=290, bayang=2.3),
    'lumbung': dict(lebar=320, tinggi=290, ax=152, ay=210, bayang=1.7),
    'barak': dict(lebar=360, tinggi=320, ax=170, ay=225, bayang=2.0),
}

def daftar(kode):
    return [('candi', kode, None)] + [('rumah', kode, i) for i in range(2)] + [('istana', kode, i) for i in range(3)] + \
        [('lumbung', kode, None), ('barak', kode, None)]

def _satu(t):
    jenis, kode, ragam = t
    if jenis == 'candi': m = globals()[f'pusat_{kode}']().skala(1.15, 1.15)
    elif ragam is None: m = globals()[jenis](kode)
    else: m = globals()[jenis](kode, ragam)
    nama = f'{jenis}_{kode}' + ('' if ragam is None else f'_{ragam}')
    u = UKURAN[jenis]
    gambar = render(m, **u)
    tulis(gambar, nama)
    return f"{nama} {u['ax'] * R} {u['ay'] * R} {gambar.width} {gambar.height}"

def semua(kode=None):
    """Baris jangkar semua bangunan kerajaan di [kode]."""
    with multiprocessing.Pool() as kolam:
        return kolam.map(_satu, [t for k in kode or GAYA for t in daftar(k)], chunksize=1)

if __name__ == '__main__':
    baru = semua(sys.argv[1:])
    nama = {b.split()[0] for b in baru}
    lama = open(f'{KELUAR}/jangkar.txt').read().splitlines()
    open(f'{KELUAR}/jangkar.txt', 'w').write('\n'.join([b for b in lama if b.split()[0] not in nama] + baru) + '\n')
