#!/usr/bin/env python3
"""Satuan khas tiap kerajaan: 17 pejalan kaki, 2 penunggang kuda, regu pendobrak, dan 2 kapal.

Pakaian dan senjatanya diilhami catatan dan peninggalan daerahnya (lihat RANCANGAN.md, tahap 21);
susunan dan hiasannya rekaan. Berbeda dengan satuan biasa, kainnya langsung berwarna kerajaannya
(dibaca dari RupaKerajaan.kt), jadi game tidak perlu mewarnainya lagi.
Dari akar repositori: python3 tools/gambar_khas.py [kode kerajaan ...], sekitar lima menit untuk semuanya
"""
import math, multiprocessing, os, re, sys
import numpy as np

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import buat_gambar
from buat_gambar import GEMPUR, JALAN, MEMANAH, PUKUL, R, REBAH, TEMPUR, TUSUK, Model, busur, kurva, render, warnai
from gambar_kapal import DAYUNG, MUDA, TALI, TUA, Lambung, alas, kemudi, panji, pendayung, tanja

EMAS, PERAK, BESI, TEMBAGA = (236, 188, 70), (214, 214, 224), (206, 210, 220), (190, 122, 62)
HITAM, PUTIH, GADING, KULIT = (34, 28, 26), (240, 236, 224), (240, 232, 208), (188, 128, 88)
KAYU, ROTAN, SABUT = (116, 80, 48), (206, 170, 104), (176, 140, 88)

def warna_kerajaan():
    """Warna kain tiap kerajaan, sama dengan di game."""
    isi = open('app/src/main/kotlin/id/aon/game/RupaKerajaan.kt').read()
    return {k: tuple(map(int, w)) for k, *w in re.findall(r'RupaKerajaan\("(\w+)", "\w+", Color\.rgb\((\d+), (\d+), (\d+)\)', isi)}

WARNA = warna_kerajaan()

# Tiap orang: bawah = celana/kain/cawat, atas = baju/rompi/rantai/telanjang, kepala, senjata, perisai,
# gerak = cara menyerang, logam = warna perhiasan, kulit, dan hias = tambahan yang membedakannya.
ORANG = {
    'pasai': dict(bawah='celana', atas='jubah', kepala='serban', senjata='pedang', perisai='bulat', gerak='pukul', logam=EMAS),
    'melayu': dict(bawah='kain', atas='telanjang', kepala='destar', senjata='tombak', perisai='lebar', gerak='tusuk', logam=PERAK),
    'sriwijaya': dict(bawah='celana', atas='rompi', kepala='ikat', senjata='lembing', gerak='lempar', logam=EMAS, hias=('tabung_lembing',)),
    'pajajaran': dict(bawah='celana', atas='baju', kepala='ikat', senjata='kujang', gerak='pukul', logam=PERAK, gelap=True),
    'mataram': dict(bawah='kain', atas='telanjang', kepala='gimbal', senjata='gada', gerak='gada', logam=EMAS, gemuk=1.16, hias=('subang',)),
    'majapahit': dict(bawah='kain', atas='zirah', kepala='mahkota', senjata='tombak', perisai='surya', gerak='tusuk', logam=EMAS, hias=('kibar',)),
    'bali': dict(bawah='poleng', atas='telanjang', kepala='udeng', senjata='keris', gerak='pukul', logam=EMAS, hias=('kibar',)),
    'selaparang': dict(bawah='kain', atas='telanjang', kepala='sapuk', senjata='rotan', perisai='ende', gerak='pukul', logam=PERAK),
    'wehali': dict(bawah='tenun', atas='telanjang', kepala='tanduk', senjata='kelewang', gerak='pukul', logam=PERAK, kulit=(158, 104, 70), hias=('taring', 'kibar')),
    'tanjungpura': dict(bawah='cawat', atas='telanjang', kepala='bulu', senjata='sumpit', gerak='sumpit', logam=TEMBAGA, hias=('tabung_damak', 'taring')),
    'kutai': dict(bawah='cawat', atas='rompi_kulit', kepala='enggang', senjata='mandau', perisai='kalawit', gerak='pukul', logam=EMAS),
    'gowa': dict(bawah='celana', atas='rantai', kepala='pasapu', senjata='pedang', perisai='kecil', gerak='pukul', logam=EMAS),
    'luwu': dict(bawah='kain', atas='celemek', kepala='pasapu', senjata='palu', gerak='pukul', logam=TEMBAGA, gemuk=1.06),
    'jailolo': dict(bawah='celana', atas='telanjang', kepala='cendrawasih', senjata='parang', perisai='salawaku', gerak='pukul', logam=EMAS, kulit=(160, 106, 72)),
    'sahulau': dict(bawah='cawat', atas='telanjang', kepala='berang', senjata='parang', gerak='pukul', logam=GADING, kulit=(140, 92, 62), hias=('taring', 'daun')),
    'onin': dict(bawah='rumbai', atas='telanjang', kepala='kasuari', senjata='busur', gerak='panah', logam=GADING, kulit=(104, 70, 50), hias=('lukis', 'tabung_panah')),
}

# Melempar lembing: (saat, tangan kanan x, y, z, condong lembing dari mendatar, condong badan). Saat 0 = dilepas.
LEMPAR = ((0, 0.2, -0.06, 0.4, 0.05, 0.9), (0.14, 0.17, -0.02, 0.27, -0.3, 0.8), (0.36, -0.06, -0.12, 0.34, 0.9, 0.2),
          (0.62, -0.12, -0.15, 0.45, 0.22, -0.1), (0.86, -0.15, -0.15, 0.47, 0.16, -0.2), (1, 0.2, -0.06, 0.4, 0.05, 0.9))
# Menyumpit: (saat, ujung sumpit turun 0..1, badan condong). Saat 0 = damak ditiup.
MENYUMPIT = ((0, 0.0, 0.35), (0.12, 0.0, 0.1), (0.32, 0.85, 0.0), (0.55, 0.85, 0.0), (0.78, 0.0, 0.0), (0.93, 0.0, -0.15), (1, 0.0, 0.35))


def arah(sudut):
    """Vektor satuan di bidang depan; 0 = tegak ke atas, makin besar makin ke depan."""
    return np.array((math.sin(sudut), 0, math.cos(sudut)))

def bilah(m, h, sudut, ruas, warna, gagang=(96, 60, 36), pelindung=None, genggam=0.05):
    """Bilah dari ruas (panjang, belok, tebal) mulai di tangan [h]."""
    d = arah(sudut)
    p = h + d * 0.03
    m.batang(h - d * genggam, p, 0.018, gagang, 7)
    if pelindung: m.bola(*p, 0.028, 0.03, 0.028, pelindung, 8, 5)
    for panjang, belok, tebal in ruas:
        q = p + arah(sudut + belok) * panjang
        m.batang(p, q, tebal, warna, 6)
        p = q
    return p

def senjata(m, jenis, h, sudut, logam, kain, warna_kain=None):
    """Senjata di tangan [h]; [sudut] 0 = tegak."""
    d = arah(sudut)
    if jenis == 'pedang':
        bilah(m, h, sudut, ((0.12, 0, 0.019), (0.12, 0.08, 0.019), (0.09, 0.2, 0.012)), BESI, pelindung=logam)
    elif jenis == 'kelewang':
        ujung = bilah(m, h, sudut, ((0.1, 0, 0.015), (0.11, 0.06, 0.02), (0.1, 0.12, 0.028)), BESI, pelindung=logam)
        for k in range(4):      # rumbai rambut di gagang
            m.batang(h - d * 0.05, h - d * 0.1 + (0.014 * math.cos(k * 1.6), 0.014 * math.sin(k * 1.6), -0.03), 0.007, (140, 40, 34), 4)
    elif jenis == 'mandau':
        bilah(m, h, sudut, ((0.09, 0, 0.016), (0.12, -0.05, 0.022), (0.09, -0.16, 0.02), (0.035, -0.5, 0.01)), BESI, gagang=GADING)
        m.bola(*(h - d * 0.06), 0.026, 0.022, 0.026, GADING, 7, 5)
        for k in range(5): m.batang(h - d * 0.06, h - d * 0.09 + (0.02 * math.cos(k * 1.3), 0.02 * math.sin(k * 1.3), -0.045), 0.007, HITAM if k % 2 else (190, 50, 40), 4)
    elif jenis == 'parang':
        bilah(m, h, sudut, ((0.1, 0, 0.015), (0.12, 0.05, 0.023), (0.1, 0.1, 0.03), (0.04, -0.3, 0.012)), BESI, gagang=KAYU)
    elif jenis == 'keris':     # bilah berluk
        ruas = [(0.045, 0.42 if k % 2 else -0.42, 0.018 - k * 0.0012) for k in range(8)]
        bilah(m, h, sudut, ruas, (196, 200, 214), gagang=(150, 60, 40), pelindung=logam)
    elif jenis == 'kujang':    # bilah pendek, perutnya melengkung dan ujungnya mencuat
        ujung = bilah(m, h, sudut, ((0.06, -0.35, 0.016), (0.07, 0.1, 0.028), (0.07, 0.6, 0.022), (0.05, 1.0, 0.011)), BESI, pelindung=logam)
        for k in range(3): m.bola(*(h + d * (0.09 + k * 0.035)), 0.007, 0.031, 0.007, logam, 5, 4)    # mata kujang
    elif jenis == 'rotan':
        m.batang(h - d * 0.07, h + d * 0.34, 0.013, ROTAN, 6)
        for k in range(6): m.batang(h + d * (0.04 + k * 0.05), h + d * (0.048 + k * 0.05), 0.016, warnai(ROTAN, 0.7), 6)
        m.batang(h - d * 0.07, h + d * 0.01, 0.018, kain, 6)
        m.bola(*(h + d * 0.345), 0.018, 0.018, 0.018, (70, 50, 40), 6, 4)
    elif jenis == 'palu':
        m.batang(h - d * 0.08, h + d * 0.24, 0.015, KAYU, 6)
        maju = np.array((math.cos(sudut), 0, -math.sin(sudut)))
        c = h + d * 0.23
        m.batang(c - maju * 0.07, c + maju * 0.08, 0.046, (120, 122, 132), 8)
        m.batang(c + maju * 0.07, c + maju * 0.09, 0.052, (170, 172, 182), 8)
        m.batang(c - maju * 0.09, c - maju * 0.06, 0.036, (170, 172, 182), 8)
    elif jenis == 'gada':
        m.batang(h - d * 0.1, h + d * 0.16, 0.02, KAYU, 7)
        m.bola(*(h - d * 0.11), 0.03, 0.03, 0.03, logam, 7, 5)
        for k, r in enumerate((0.036, 0.056, 0.066, 0.064, 0.05, 0.03)):
            p = h + d * (0.15 + k * 0.036)
            m.batang(p, p + d * 0.037, r, (150, 112, 70) if k % 2 else (128, 92, 56), 9)
        for k in (0.15, 0.26): m.batang(h + d * k, h + d * (k + 0.016), 0.07 if k > 0.2 else 0.045, logam, 9)
        m.bola(*(h + d * 0.37), 0.028, 0.028, 0.028, logam, 7, 5)

def tombak(m, a, b, logam, rumbai, mata=0.1, tebal=0.012):
    """Tombak dari pangkal [a] ke ujung [b]."""
    a, b = np.array(a, float), np.array(b, float)
    d = (b - a) / np.linalg.norm(b - a)
    m.batang(a, b, tebal, KAYU)
    m.batang(b, b + d * mata * 0.45, 0.024, BESI); m.batang(b + d * mata * 0.45, b + d * mata, 0.012, BESI)
    m.batang(b - d * 0.02, b, 0.019, logam)
    if rumbai:
        s = np.cross(d, (0, 1, 0)); s /= np.linalg.norm(s)
        for k in range(7):
            keluar = (s * math.cos(k * 0.9) + np.array((0, 1, 0)) * math.sin(k * 0.9)) * 0.034
            m.batang(b - d * 0.015, b - d * 0.07 + keluar - (0, 0, 0.012), 0.008, rumbai, 4)

def perisai(m, jenis, x, y, z, kain, logam, turun=0.0):
    """Perisai di tangan kiri, menghadap ke luar (+y) dan sedikit ke depan."""
    if jenis in ('bulat', 'surya', 'kecil'):
        r = {'bulat': 0.1, 'surya': 0.105, 'kecil': 0.075}[jenis]
        dasar = {'bulat': (112, 76, 48), 'surya': kain, 'kecil': (150, 60, 44)}[jenis]
        m.bola(x + 0.02, y, z, r, 0.026, r, dasar, 16, 8)
        for i in range(16):
            a, b = math.tau * i / 16, math.tau * (i + 1) / 16
            m.batang((x + 0.02 + r * math.cos(a), y, z + r * math.sin(a)), (x + 0.02 + r * math.cos(b), y, z + r * math.sin(b)), 0.012, logam, 5)
            if jenis == 'surya' and i % 2 == 0:     # pancaran sinar
                m.batang((x + 0.02 + 0.035 * math.cos(a), y + 0.024, z + 0.035 * math.sin(a)), (x + 0.02 + r * 0.8 * math.cos(a), y + 0.016, z + r * 0.8 * math.sin(a)), 0.009, logam, 4)
        m.bola(x + 0.02, y + 0.022, z, 0.034, 0.02, 0.034, logam, 10, 6)
        if jenis == 'bulat':
            for a in range(4): m.bola(x + 0.02 + 0.06 * math.cos(a * math.tau / 4 + 0.78), y + 0.02, z + 0.06 * math.sin(a * math.tau / 4 + 0.78), 0.014, 0.012, 0.014, logam, 6, 4)
        return
    if jenis == 'lebar':        # papan tinggi berpinggang lurus
        m.kotak(x - 0.07, y, z - 0.2, x + 0.1, y + 0.03, z + 0.2, kain)
        for zz in (z - 0.2, z - 0.01, z + 0.185): m.kotak(x - 0.076, y - 0.004, zz, x + 0.106, y + 0.037, zz + 0.016, logam)
        for xx in (x - 0.076, x + 0.092): m.kotak(xx, y - 0.004, z - 0.2, xx + 0.014, y + 0.037, z + 0.2, logam)
        m.bola(x + 0.015, y + 0.034, z + 0.085, 0.03, 0.014, 0.036, logam, 8, 5); m.bola(x + 0.015, y + 0.034, z - 0.1, 0.03, 0.014, 0.036, logam, 8, 5)
        return
    if jenis == 'ende':         # persegi, kulit kerbau pada rangka rotan
        m.kotak(x - 0.075, y, z - 0.085, x + 0.095, y + 0.022, z + 0.085, (196, 160, 112))
        for k in (-0.075, 0.0, 0.08): m.batang((x + k + 0.005, y + 0.024, z - 0.088), (x + k + 0.005, y + 0.024, z + 0.088), 0.01, ROTAN, 5)
        for k in (-0.085, 0.085): m.batang((x - 0.08, y + 0.024, z + k), (x + 0.1, y + 0.024, z + k), 0.012, kain, 5)
        return
    # Papan berpinggang: (tinggi 0..1, separuh lebar)
    if jenis == 'kalawit':      # perisai Dayak: tengah lebar, ujungnya runcing
        bentuk, tinggi, dasar = ((0, 0.012), (0.18, 0.06), (0.5, 0.066), (0.82, 0.06), (1, 0.012)), 0.42, (196, 150, 84)
    else:                       # salawaku: ujung lebar, pinggang sempit
        bentuk, tinggi, dasar = ((0, 0.062), (0.12, 0.066), (0.5, 0.034), (0.88, 0.056), (1, 0.05)), 0.4, HITAM
    bawah = z - tinggi / 2
    for (fa, la), (fb, lb) in zip(bentuk, bentuk[1:]):
        za, zb = bawah + tinggi * fa, bawah + tinggi * fb
        for yy in (y, y + 0.024):
            m.segiempat((x + 0.015 - la, yy, za), (x + 0.015 + la, yy, za), (x + 0.015 + lb, yy, zb), (x + 0.015 - lb, yy, zb), dasar)
        for s in (-1, 1):
            m.batang((x + 0.015 + s * la, y + 0.012, za), (x + 0.015 + s * lb, y + 0.012, zb), 0.012, kain if jenis == 'kalawit' else (96, 72, 44), 5)
    if jenis == 'kalawit':
        for s in (-1, 1):       # sulur dan mata
            for k in range(6):
                a = k * 0.9
                m.bola(x + 0.015 + 0.03 * math.cos(a), y + 0.028, z + s * 0.085 + 0.034 * math.sin(a), 0.011, 0.008, 0.011, HITAM if k % 2 else kain, 5, 4)
        m.bola(x + 0.015, y + 0.028, z, 0.022, 0.014, 0.022, logam, 7, 5)
    else:
        for k in range(9):      # keping kerang
            f = 0.08 + k * 0.105
            for s in (-1, 1) if k not in (4,) else (0,):
                m.bola(x + 0.015 + s * 0.028 * abs(2 * f - 1) ** 0.6, y + 0.027, bawah + tinggi * f, 0.011, 0.007, 0.012, PUTIH, 6, 4)

def penutup_kepala(m, jenis, z, kain, logam, langkah, kulit):
    """Rambut dan penutup kepala; [z] = tengah kepala."""
    if jenis != 'serban': m.bola(-0.014, 0, z + 0.023, 0.07, 0.07, 0.052, HITAM)
    if jenis == 'serban':
        m.kerucut(0, 0, z + 0.012, 0.076, 0.082, 0.03, PUTIH, 12); m.bola(-0.004, 0, z + 0.05, 0.08, 0.08, 0.05, PUTIH, 12, 7)
        for k in range(6): m.batang((0.07 * math.cos(k * 1.05), 0.07 * math.sin(k * 1.05), z + 0.02), (0.045 * math.cos(k * 1.05 + 0.7), 0.045 * math.sin(k * 1.05 + 0.7), z + 0.09), 0.013, warnai(PUTIH, 0.86), 4)
        m.bola(-0.004, 0, z + 0.095, 0.034, 0.034, 0.024, kain, 8, 5); m.bola(0.078, 0, z + 0.045, 0.012, 0.018, 0.018, logam, 6, 4)
        m.segiempat((-0.07, 0.03, z + 0.02), (-0.07, -0.03, z + 0.02), (-0.1, -0.025, z - 0.12), (-0.1, 0.03, z - 0.12), PUTIH)
        m.bola(0.045, 0, z - 0.05, 0.03, 0.034, 0.03, HITAM, 7, 5)       # janggut
    elif jenis in ('destar', 'sapuk', 'pasapu', 'udeng', 'ikat'):
        warna = {'destar': PUTIH, 'udeng': PUTIH}.get(jenis, kain)
        m.kerucut(0, 0, z + 0.015, 0.075, 0.068, 0.036, warna, 12)
        m.kerucut(0, 0, z + 0.016, 0.077, 0.077, 0.009, logam if jenis != 'sapuk' else PUTIH, 12)
        if jenis == 'destar':
            m.kerucut(0, 0, z + 0.048, 0.066, 0.03, 0.03, warna, 12); m.batang((-0.06, 0, z + 0.03), (-0.105, 0.02, z - 0.08), 0.018, warna)
        elif jenis == 'udeng':          # simpul mencuat di dahi
            m.kerucut(0, 0, z + 0.048, 0.066, 0.04, 0.02, warna, 12)
            m.segitiga((0.06, -0.028, z + 0.035), (0.06, 0.028, z + 0.035), (0.085, 0.0, z + 0.115), warna)
            m.segitiga((-0.05, -0.05, z + 0.04), (0.03, -0.06, z + 0.04), (-0.02, -0.04, z + 0.1), warna)
        elif jenis == 'sapuk':
            m.segitiga((0.055, -0.03, z + 0.03), (0.055, 0.03, z + 0.03), (0.07, 0, z + 0.1), kain); m.batang((-0.06, 0, z + 0.03), (-0.1, 0.03, z - 0.05), 0.013, kain)
        elif jenis == 'pasapu':         # berdiri tinggi serong
            puncak = (-0.02, 0.045, z + 0.145)
            for k in range(8):
                a, b = k * math.tau / 8, (k + 1) * math.tau / 8
                m.segitiga((0.066 * math.cos(a), 0.066 * math.sin(a), z + 0.045), (0.066 * math.cos(b), 0.066 * math.sin(b), z + 0.045), puncak, warnai(kain, 1.0 if k % 2 else 0.85))
        else:                           # ikat kepala bersimpul di belakang
            m.batang((-0.066, 0.01, z + 0.03), (-0.12, 0.04, z - 0.03), 0.013, kain); m.batang((-0.066, -0.01, z + 0.03), (-0.11, -0.03, z - 0.05), 0.012, kain)
    elif jenis == 'gimbal':     # rambut ikal lebat dan jamang, seperti arca Dwarapala
        for k in range(11):
            a = 0.7 + k * (math.tau - 1.4) / 10
            for zz, r in ((0.0, 0.07), (-0.045, 0.074), (-0.085, 0.07)):
                m.bola(r * math.cos(a), r * math.sin(a), z + 0.02 + zz, 0.026, 0.026, 0.026, HITAM, 6, 4)
        m.kerucut(0, 0, z + 0.02, 0.077, 0.074, 0.026, logam, 14); m.bola(0.076, 0, z + 0.05, 0.014, 0.024, 0.03, logam, 7, 5)
        m.bola(-0.01, 0, z + 0.085, 0.04, 0.04, 0.036, HITAM, 8, 6); m.kerucut(-0.01, 0, z + 0.066, 0.045, 0.042, 0.012, logam, 10)
        m.batang((0.066, -0.026, z - 0.02), (0.066, 0.026, z - 0.02), 0.009, HITAM, 5)     # kumis
    elif jenis == 'mahkota':    # jamang emas, gelung, dan sumping
        m.kerucut(0, 0, z + 0.016, 0.077, 0.074, 0.03, logam, 14)
        for k in range(5):
            a = (k - 2) * 0.42
            m.segitiga((0.074 * math.cos(a - 0.17), 0.074 * math.sin(a - 0.17), z + 0.042), (0.074 * math.cos(a + 0.17), 0.074 * math.sin(a + 0.17), z + 0.042), (0.076 * math.cos(a), 0.076 * math.sin(a), z + (0.098 if k == 2 else 0.076)), logam)
        m.bola(-0.045, 0, z + 0.085, 0.036, 0.036, 0.034, HITAM, 8, 6); m.kerucut(-0.045, 0, z + 0.064, 0.036, 0.034, 0.014, kain, 9)
        for s in (-1, 1): m.batang((0.0, s * 0.068, z + 0.0), (-0.03, s * 0.085, z + 0.06), 0.012, logam, 5)
    elif jenis == 'tanduk':     # hiasan dahi bulan sabit perak khas Timor
        m.kerucut(0, 0, z + 0.012, 0.076, 0.071, 0.034, kain, 12)
        titik = [np.array((0.062, 0.115 * math.sin(a), z + 0.075 - 0.075 * math.cos(a) + 0.02)) for a in np.linspace(-1.9, 1.9, 11)]
        for i, (a, b) in enumerate(zip(titik, titik[1:])): m.batang(a, b, 0.008 + 0.011 * math.sin(math.pi * (i + 0.5) / 10), logam, 6)
        m.bola(0.076, 0, z + 0.03, 0.01, 0.02, 0.02, logam, 8, 5)
        for s in (-1, 1): m.batang((-0.05, s * 0.03, z + 0.05), (-0.1, s * 0.05, z + 0.14), 0.011, (190, 50, 40), 5)
    elif jenis in ('bulu', 'enggang', 'cendrawasih', 'berang', 'kasuari'):
        pita = {'bulu': kain, 'enggang': (150, 40, 34), 'cendrawasih': (178, 40, 38), 'berang': (190, 40, 36), 'kasuari': GADING}[jenis]
        m.kerucut(0, 0, z + 0.014, 0.076, 0.073, 0.026, pita, 12)
        goyang = 0.012 * math.sin(langkah)
        if jenis == 'bulu':
            for k in (-1, 0, 1): m.batang((-0.045, k * 0.022, z + 0.03), (-0.075 - goyang, k * 0.05, z + 0.17 - abs(k) * 0.03), 0.011, PUTIH if k else (60, 90, 70), 5)
        elif jenis == 'enggang':        # bulu enggang hitam putih
            for k in range(-2, 3):
                a = np.array((-0.04, k * 0.02, z + 0.035)); b = np.array((-0.085 - goyang, k * 0.055, z + 0.2 - abs(k) * 0.03))
                m.batang(a, a + (b - a) * 0.55, 0.013, PUTIH, 5); m.batang(a + (b - a) * 0.55, a + (b - a) * 0.72, 0.015, HITAM, 5); m.batang(a + (b - a) * 0.72, b, 0.013, PUTIH, 5)
            for k in range(5): m.bola(0.074 * math.cos((k - 2) * 0.4), 0.074 * math.sin((k - 2) * 0.4), z + 0.028, 0.009, 0.011, 0.012, logam, 5, 4)
        elif jenis == 'cendrawasih':
            for k in range(-3, 4):
                p = np.array((-0.05, k * 0.01, z + 0.05))
                for j in range(4):
                    q = p + np.array((-0.028 - 0.008 * j, k * 0.013, 0.045 - j * 0.03 - goyang))
                    m.batang(p, q, 0.012 - j * 0.0016, (244, 190, 70) if k % 2 == 0 else (250, 226, 150), 4); p = q
        elif jenis == 'berang':         # kain berang merah berjurai, rambut panjang
            m.batang((-0.066, 0.01, z + 0.03), (-0.13, 0.03, z - 0.09), 0.015, pita); m.batang((-0.066, -0.012, z + 0.03), (-0.115, -0.03, z - 0.12), 0.013, pita)
            for k in range(7): m.batang((-0.05, (k - 3) * 0.017, z + 0.02), (-0.075, (k - 3) * 0.021, z - 0.1), 0.015, HITAM, 5)
            m.batang((-0.02, 0.05, z + 0.04), (-0.05, 0.075, z + 0.14), 0.011, (70, 130, 60), 5)
        else:                           # mahkota bulu kasuari hitam di atas rambut keriting
            for k in range(14):
                a = k * math.tau / 14
                m.bola(0.055 * math.cos(a), 0.055 * math.sin(a), z + 0.05, 0.026, 0.026, 0.026, HITAM, 5, 4)
                m.batang((0.05 * math.cos(a), 0.05 * math.sin(a), z + 0.045), (0.085 * math.cos(a) - goyang, 0.085 * math.sin(a), z + 0.135), 0.014, (44, 36, 40), 4)
            m.batang((0.0, -0.01, z + 0.06), (-0.02 - goyang, -0.02, z + 0.21), 0.01, (244, 200, 90), 4)

def badan(m, g, kain, z0, kulit, langkah):
    """Pinggang sampai bahu; [z0] = naik turunnya badan saat melangkah."""
    logam, lebar = g['logam'], g.get('gemuk', 1.0)
    bawah, atas = g['bawah'], g['atas']
    gelap = warnai(kain, 0.55)
    if bawah == 'kain':
        m.kerucut(0, 0, 0.1 + z0, 0.1 * lebar, 0.078 * lebar, 0.13, kain, 12)
        m.kerucut(0, 0, 0.1 + z0, 0.103 * lebar, 0.101 * lebar, 0.013, logam, 14)
        for k in range(14):
            a = k * math.pi / 7
            m.bola(0.09 * lebar * math.cos(a), 0.09 * lebar * math.sin(a), 0.16 + z0, 0.01, 0.01, 0.01, logam, 5, 3)
        m.kotak(0.084 * lebar, -0.024, 0.11 + z0, 0.104 * lebar, 0.024, 0.225 + z0, warnai(kain, 1.35) if sum(kain) < 420 else warnai(kain, 0.7))
    elif bawah == 'poleng':     # kain kotak-kotak hitam putih khas Bali
        for baris in range(4):
            for k in range(16):
                a, b = math.tau * k / 16, math.tau * (k + 1) / 16
                r0, r1 = 0.102 - baris * 0.006, 0.096 - baris * 0.006
                p, q = 0.1 + baris * 0.032 + z0, 0.132 + baris * 0.032 + z0
                m.segiempat((r0 * math.cos(a), r0 * math.sin(a), p), (r0 * math.cos(b), r0 * math.sin(b), p), (r1 * math.cos(b), r1 * math.sin(b), q), (r1 * math.cos(a), r1 * math.sin(a), q),
                            HITAM if (k + baris) % 2 else PUTIH)
        m.kotak(0.086, -0.026, 0.09 + z0, 0.104, 0.026, 0.225 + z0, (200, 44, 40))
    elif bawah == 'tenun':      # tais berlajur
        for k in range(5):
            m.kerucut(0, 0, 0.095 + k * 0.027 + z0, 0.1 - k * 0.0045, 0.0955 - k * 0.0045, 0.027, (kain, HITAM, GADING, HITAM, kain)[k], 12)
    elif bawah == 'cawat':
        m.kerucut(0, 0, 0.165 + z0, 0.078, 0.078, 0.06, kain, 12)
        for s in (-1, 1): m.segiempat((s * 0.08, -0.034, 0.215 + z0), (s * 0.08, 0.034, 0.215 + z0), (s * 0.094, 0.03, 0.085 + z0), (s * 0.094, -0.03, 0.085 + z0), warnai(kain, 0.85 if s < 0 else 1.0))
        m.batang((0.096, -0.028, 0.1 + z0), (0.096, 0.028, 0.1 + z0), 0.009, logam, 5)
    elif bawah == 'rumbai':     # serat sagu
        m.kerucut(0, 0, 0.16 + z0, 0.08, 0.076, 0.06, SABUT, 12)
        for k in range(20):
            a = k * math.tau / 20
            m.batang((0.076 * math.cos(a), 0.076 * math.sin(a), 0.21 + z0), (0.105 * math.cos(a), 0.105 * math.sin(a), 0.105 + z0 + 0.01 * (k % 3)), 0.011, warnai(SABUT, 0.8 + 0.13 * (k % 3)), 4)
    else:                       # celana dengan kain pendek di pinggang
        m.kerucut(0, 0, 0.135 + z0, 0.09, 0.077, 0.09, kain, 12); m.kerucut(0, 0, 0.135 + z0, 0.093, 0.091, 0.011, logam, 12)
    kulit_dada = {'jubah': kain, 'baju': (56, 50, 58) if g.get('gelap') else kain, 'rantai': (132, 136, 148)}.get(atas, kulit)
    m.kerucut(0, 0, 0.215 + z0, 0.076 * lebar, 0.09 * lebar, 0.12, kulit_dada, 12)
    m.kerucut(0, 0, 0.215 + z0, 0.081 * lebar, 0.081 * lebar, 0.028, logam if atas == 'zirah' else gelap, 12)
    m.bola(0.09 * lebar, 0, 0.228 + z0, 0.018, 0.024, 0.02, logam, 8, 5)
    if atas in ('telanjang', 'zirah'):
        m.kerucut(0, 0, 0.316 + z0, 0.08 * lebar, 0.052, 0.022, logam, 12)
        for s in (0.082, -0.082): m.batang((s * lebar, -0.06, 0.32 + z0), (s * lebar, 0.06, 0.235 + z0), 0.02, kain)
    if atas == 'zirah':         # keping dada emas
        m.bola(0.055, 0, 0.283 + z0, 0.045, 0.062, 0.042, logam, 10, 7); m.bola(0.096, 0, 0.283 + z0, 0.012, 0.02, 0.02, (196, 50, 50), 6, 4)
        for s in (-1, 1): m.bola(0, s * 0.088, 0.325 + z0, 0.04, 0.032, 0.024, logam, 8, 5)
    elif atas == 'rantai':      # baju rantai sampai ke paha
        m.kerucut(0, 0, 0.165 + z0, 0.094, 0.082, 0.055, (132, 136, 148), 14)
        for j in range(6):
            for k in range(14):
                a = (k + 0.5 * (j % 2)) * math.tau / 14
                r = (0.093, 0.087, 0.081, 0.083, 0.087, 0.09)[j]
                m.bola(r * math.cos(a), r * math.sin(a), 0.175 + j * 0.029 + z0, 0.0085, 0.0085, 0.0085, (196, 200, 212), 4, 3)
        m.kerucut(0, 0, 0.215 + z0, 0.087, 0.087, 0.026, kain, 12); m.kerucut(0, 0, 0.322 + z0, 0.082, 0.055, 0.02, logam, 12)
    elif atas in ('rompi', 'rompi_kulit'):
        w = (146, 98, 56) if atas == 'rompi' else (92, 70, 52)
        m.kerucut(0, 0, 0.243 + z0, 0.085, 0.095, 0.085, w, 12); m.kotak(0.07, -0.02, 0.24 + z0, 0.1, 0.02, 0.33 + z0, kulit)
        for k in range(8 if atas == 'rompi_kulit' else 0): m.bola(0.09 * math.cos(0.5 + k * 0.75), 0.09 * math.sin(0.5 + k * 0.75), 0.27 + z0 + 0.03 * (k % 2), 0.012, 0.012, 0.015, GADING, 5, 4)
        m.kerucut(0, 0, 0.32 + z0, 0.08, 0.052, 0.02, logam, 12)
    elif atas == 'celemek':     # celemek kulit pandai besi
        m.segiempat((0.1, -0.055, 0.32 + z0), (0.1, 0.055, 0.32 + z0), (0.112, 0.075, 0.11 + z0), (0.112, -0.075, 0.11 + z0), (112, 74, 46))
        for s in (-1, 1): m.batang((0.095, s * 0.05, 0.31 + z0), (-0.06, s * 0.03, 0.34 + z0), 0.012, (92, 60, 38), 5)
        m.kerucut(0, 0, 0.32 + z0, 0.078, 0.052, 0.018, logam, 12)
    elif atas in ('jubah', 'baju'):
        m.kerucut(0, 0, 0.318 + z0, 0.082, 0.05, 0.022, logam, 12)
        m.batang((0.09, 0, 0.32 + z0), (0.082, 0, 0.24 + z0), 0.009, logam, 5)
        if atas == 'jubah': m.kerucut(0, 0, 0.12 + z0, 0.104, 0.08, 0.1, kain, 12); m.kerucut(0, 0, 0.12 + z0, 0.107, 0.105, 0.012, logam, 14)
        else: m.batang((0.086, -0.06, 0.32 + z0), (0.082, 0.06, 0.24 + z0), 0.02, kain); m.batang((-0.086, -0.06, 0.32 + z0), (-0.082, 0.06, 0.24 + z0), 0.02, kain)
    hias = g.get('hias', ())
    if 'taring' in hias:
        for k in range(7):
            a = (k - 3) * 0.32
            m.batang((0.076 * math.cos(a), 0.076 * math.sin(a), 0.318 + z0), (0.094 * math.cos(a), 0.094 * math.sin(a), 0.285 + z0), 0.008, GADING, 4)
    if 'kibar' in hias:
        k = 0.05 * math.sin(langkah)
        m.segiempat((-0.088, -0.05, 0.32 + z0), (-0.088, 0.05, 0.32 + z0), (-0.17 - k, 0.075, 0.12), (-0.17 - k, -0.06, 0.12), kain)
        m.segiempat((-0.17 - k, -0.06, 0.12), (-0.17 - k, 0.075, 0.12), (-0.175 - k, 0.076, 0.1), (-0.175 - k, -0.061, 0.1), logam)
    if 'lukis' in hias:         # lukisan badan putih
        for s in (-1, 1):
            for k in range(3): m.batang((0.082 + k * 0.003, s * 0.012, 0.25 + k * 0.026 + z0), (0.066 + k * 0.004, s * 0.056, 0.262 + k * 0.026 + z0), 0.006, PUTIH, 4)
    if 'daun' in hias:
        for k in range(6): m.batang((-0.03 + 0.02 * k, 0.085, 0.33 + z0), (-0.05 + 0.028 * k, 0.12, 0.3 + z0), 0.012, (74, 124 + 8 * (k % 2), 56), 4)
    if 'tabung_lembing' in hias:
        for k in range(3): tombak(m, (-0.1, 0.07 - k * 0.022, 0.12 + z0), (-0.13, -0.05 - k * 0.022, 0.52 + z0), logam, None, 0.07, 0.009)
    if 'tabung_panah' in hias or 'tabung_damak' in hias:
        damak = 'tabung_damak' in hias
        a, b = ((0.0, 0.105, 0.14 + z0), (0.0, 0.11, 0.25 + z0)) if damak else ((-0.1, 0.06, 0.2 + z0), (-0.11, -0.045, 0.39 + z0))
        m.batang(a, b, 0.024 if damak else 0.032, ROTAN, 8); m.batang(np.array(b) - (0, 0, 0.012), np.array(b) + (0, 0, 0.004), 0.028 if damak else 0.036, warnai(ROTAN, 0.6), 8)
        for k in range(4): m.batang(b, np.array(b) + (0.012 * math.cos(k * 1.6), 0.012 * math.sin(k * 1.6) - (0 if damak else 0.03), 0.03 if damak else 0.07), 0.007, PUTIH if k % 2 else kain, 4)

def orang(kode, fase=0, serang=None, duduk=False, tangan=None):
    """fase 0 = diam, 1..8 = melangkah; serang = saat (0..1) satu serangan, 0 = mengenai lawan.
    duduk = menunggang: kaki di sisi pelana."""
    g = ORANG[kode] if isinstance(kode, str) else kode
    kain = WARNA[kode] if isinstance(kode, str) else g['kain']
    m = Model()
    kulit, logam, gerak = g.get('kulit', KULIT), g['logam'], g['gerak']
    langkah = 2 * math.pi * (fase - 1) / JALAN if fase else 0
    ayun = 0.07 * math.cos(langkah) if fase and serang is None else 0
    z = 0.012 * abs(math.sin(langkah)) if fase and serang is None else 0
    condong, kanan, kiri, sudut = 0, None, None, 0.35
    tembak = None
    if serang is not None:
        if gerak in ('pukul', 'gada'):
            hx, hz, sudut, condong = kurva(PUKUL, serang)
            kanan = (hx, -0.07 if gerak == 'pukul' else -0.035, hz)
            kiri = (0.02 - 0.6 * (hx - 0.05), 0.19, 0.33) if gerak == 'pukul' else (hx - 0.05 * math.sin(sudut), 0.035, hz - 0.05 * math.cos(sudut))
        elif gerak == 'tusuk':
            tusuk, condong = kurva(TUSUK, serang)
            kanan = (tusuk, -0.11, 0.27)
        elif gerak == 'lempar':
            x, y, zz, miring, condong = kurva(LEMPAR, serang)
            kanan, kiri = (x, y, zz), (0.13, 0.12, 0.36 - 0.1 * condong)
        elif gerak == 'panah':
            tembak = kurva(MEMANAH, serang)
            kanan, kiri = tuple(tembak[1:]), (0.2, 0.05, 0.33)
        elif gerak == 'sumpit':
            turun, condong = kurva(MENYUMPIT, serang)
            kanan, kiri = (0.1, -0.03, 0.375 - 0.06 * turun), (0.2 - 0.05 * turun, 0.02, 0.385 - 0.13 * turun)
    if kanan is None:
        kanan = (0.1 - ayun * 0.4, -0.13, 0.25 + z)
        if gerak == 'tusuk': kanan = (0.045 - ayun * 0.5, -0.125, 0.25 + z)
        if gerak == 'gada': kanan = (0.12 - ayun * 0.2, -0.05, 0.24 + z)
        if gerak == 'lempar': kanan = (0.05 - ayun * 0.4, -0.13, 0.27 + z)
        if gerak == 'sumpit': kanan = (0.08 - ayun * 0.3, -0.125, 0.25 + z)
        if gerak == 'panah': kanan = (-ayun, -0.12, 0.18 + z)
    if kiri is None or g.get('perisai') and gerak != 'gada':
        kiri = (0.09 + ayun * 0.4, 0.12, 0.26 + z) if g.get('perisai') or gerak in ('panah',) else (ayun, 0.12, 0.18 + z)
        if serang is not None and g.get('perisai'): kiri = (0.11 + 0.03 * condong, 0.115, 0.29)
        if gerak == 'gada': kiri = (0.09 - ayun * 0.2, 0.035, 0.2 + z)
    if tangan: kanan, kiri = tangan
    # kaki
    kuda = 0.075 if serang is not None else 0
    celana = {'celana': kain if not g.get('gelap') else (56, 50, 58)}.get(g['bawah'])
    for s, a in ((-0.045, ayun - kuda), (0.045, -ayun + kuda)):
        if duduk:
            lutut = (0.1, s * 3.1, 0.1); m.batang((0, s * 1.6, 0.17), lutut, 0.034, celana or kulit); m.batang(lutut, (0.05, s * 3.3, -0.05), 0.027, kulit); m.bola(0.07, s * 3.3, -0.06, 0.04, 0.022, 0.018, kulit, 7, 5)
            continue
        m.batang((0, s, 0.17 + z), (a * 0.5, s, 0.1 + z * 0.5), 0.034 if celana else 0.031, celana or kulit); m.batang((a * 0.5, s, 0.1 + z * 0.5), (a, s, 0.015), 0.028, kulit)
        m.kotak(a - 0.02, s - 0.027, 0, a + 0.05, s + 0.027, 0.02, warnai(kulit, 0.8))
        m.bola(a * 0.86, s, 0.045, 0.033, 0.033, 0.009, logam, 8, 4)
    pinggang = len(m.tri)
    badan(m, g, kain, z, kulit, langkah if fase else 0.5)
    lengan = {'jubah': kain, 'baju': (56, 50, 58) if g.get('gelap') else kain, 'rantai': (132, 136, 148)}.get(g['atas'])
    for s, ujung in ((-1, kanan), (1, kiri)):
        bahu = np.array((0, s * 0.093 * g.get('gemuk', 1.0), 0.312 + z)); u = np.array(ujung, float)
        siku = bahu + (u - bahu) * 0.5
        m.batang(bahu, siku, 0.028 if lengan else 0.026 * g.get('gemuk', 1.0), lengan or kulit); m.batang(siku, u, 0.023, kulit); m.bola(*u, 0.025, 0.025, 0.025, kulit, 6, 4)
        d = (u - bahu) / np.linalg.norm(u - bahu)
        for f, r in ((0.3, 0.033), (0.84, 0.029)):
            p = bahu + (u - bahu) * f; m.batang(p - d * 0.011, p + d * 0.011, r, logam, 8)
    # kepala dan muka
    kz = 0.395 + z
    m.bola(0, 0, kz, 0.064, 0.064, 0.064, kulit)
    for s in (-0.024, 0.024):
        m.bola(0.059, s, kz + 0.005, 0.008, 0.011, 0.008, (250, 244, 232), 6, 4); m.bola(0.066, s, kz + 0.005, 0.005, 0.006, 0.006, HITAM, 6, 4)
        m.batang((0.061, s - 0.016, kz + 0.02), (0.061, s + 0.016, kz + 0.02), 0.0035, HITAM, 4)
    m.batang((0.058, -0.016, kz - 0.025), (0.058, 0.016, kz - 0.025), 0.004, (120, 60, 50), 4)
    for s in (-0.068, 0.068):
        r = 0.02 if 'subang' in g.get('hias', ()) else 0.012
        m.bola(0.008, s, kz - 0.018, r, r, r * 1.3, logam, 6, 4)
    penutup_kepala(m, g['kepala'], kz, kain, logam, langkah if fase else 0.5, kulit)
    # senjata
    h = np.array(kanan, float)
    jenis = g['senjata']
    if jenis == 'tombak':
        if serang is None: tombak(m, (h[0] - 0.02, h[1], 0.03), (h[0] + 0.025, h[1], 0.66), logam, kain)
        else: tombak(m, h - (0.24, 0, 0), h + (0.29, 0, 0), logam, kain)
    elif jenis == 'lembing':
        if serang is None: tombak(m, (h[0] - 0.07, h[1], 0.1 + z), (h[0] + 0.06, h[1], 0.55 + z), logam, None, 0.08, 0.01)
        elif 0.3 < serang < 0.995:      # baru diambil dari punggung, dibidik, belum dilepas
            d = np.array((math.cos(miring), 0, math.sin(miring))); tombak(m, h - d * 0.2, h + d * 0.26, logam, None, 0.08, 0.01)
    elif jenis == 'busur':
        if tembak:
            tarik = np.array(tembak[1:]); pasang = serang > 0.45
            busur(m, 0.2, 0.05, 0.33, 0, tarik if pasang and tembak[0] > 0.02 else None, pasang)
        else: busur(m, kiri[0] + 0.01, kiri[1] + 0.01, kiri[2], 0.5)
    elif jenis == 'sumpit':
        a, b = ((h[0] - 0.05, h[1], 0.02), (h[0] + 0.01, h[1], 0.62)) if serang is None else ((0.07, 0, kz - 0.02 - 0.03 * turun), (0.5, 0.015, kz - 0.005 - 0.26 * turun))
        tombak(m, a, b, logam, None, 0.06, 0.012)
        if serang is not None and serang < 0.06: m.bola(0.6, 0.015, kz, 0.03, 0.008, 0.008, PUTIH, 6, 4)
    else:
        senjata(m, jenis, h, sudut if serang is not None else (0.75 if jenis == 'gada' else 0.35), logam, kain)
    if g.get('perisai'): perisai(m, g['perisai'], kiri[0], kiri[1] + 0.012, kiri[2] - (0.03 if g['perisai'] in ('lebar', 'kalawit', 'salawaku') else 0), kain, logam)
    if condong:
        maju = lambda p: p + np.array([1, 0, 0]) * (p[:, 2:3] - 0.17).clip(0) * 0.3 * condong + np.array([0.035 * condong, 0, 0])
        m.tri = m.tri[:pinggang] + [(maju(p), w) for p, w in m.tri[pinggang:]]
    return m

def tergeletak(m, rebah):
    """Jatuh ke belakang (rebah 0..1) sampai telentang."""
    c, s = math.cos(rebah * math.pi / 2), math.sin(rebah * math.pi / 2)
    m.tri = [(np.stack([p[:, 0] * c - p[:, 2] * s + 0.22 * rebah, p[:, 1], p[:, 0] * s * 0.6 + p[:, 2] * c + 0.05 * rebah], 1), w) for p, w in m.tri]
    return m


# ---------- berkuda ----------
PENUNGGANG = {
    'bima': dict(bawah='kain', atas='rompi', kepala='destar', senjata='pedang', gerak='pukul', logam=EMAS, bulu=(132, 78, 46)),
    'umalulu': dict(bawah='tenun', atas='telanjang', kepala='pasapu', senjata='lembing', gerak='lempar', logam=EMAS, kulit=(164, 108, 74), bulu=(206, 186, 156)),
}
# Kuda saat menyerang: (saat, badan depan terangkat 0..1)
ANGKAT = ((0, 0.0), (0.2, 0.1), (0.55, 0.9), (0.75, 1.0), (1, 0.0))

def kuda(kode, jalan=None, serang=None, rebah=0.0):
    """Penunggang kuda pasir. jalan = 0..1 dalam satu derap."""
    g = PENUNGGANG[kode]
    kain, logam, bulu = WARNA[kode], g['logam'], g['bulu']
    surai = HITAM if kode == 'bima' else (92, 70, 52)
    m = Model()
    a = 0 if jalan is None else jalan * math.tau
    naik = 0 if jalan is None else 0.03 * math.sin(a)
    angkat = kurva(ANGKAT, serang)[0] if serang is not None and kode == 'bima' else 0
    # Derap: kaki depan hampir bersamaan, lalu kaki belakang.
    for x, y, fase in ((0.21, 0.07, 0), (0.21, -0.07, 0.7), (-0.23, 0.075, math.pi), (-0.23, -0.075, math.pi + 0.7)):
        maju = 0 if jalan is None else 0.15 * math.sin(a + fase)
        atas = 0 if jalan is None else 0.09 * max(0, math.cos(a + fase))
        lutut = (x + maju * 0.45 + (0.03 if x > 0 else -0.03), y, 0.2 + naik + atas * 0.6)
        m.batang((x, y, 0.38 + naik), lutut, 0.046, bulu, 8); m.batang(lutut, (x + maju, y, 0.05 + atas), 0.027, warnai(bulu, 0.75), 7)
        m.kerucut(x + maju, y, 0.0 + atas, 0.036, 0.028, 0.05, (52, 42, 38), 8)
    m.bola(0, 0, 0.43 + naik, 0.29, 0.125, 0.13, bulu, 16, 10); m.bola(-0.19, 0, 0.45 + naik, 0.14, 0.13, 0.135, bulu, 12, 8); m.bola(0.18, 0, 0.45 + naik, 0.13, 0.12, 0.135, bulu, 12, 8)
    # leher, kepala, surai
    k = np.array((0.47, 0, 0.74 + naik * 0.6))
    m.batang((0.2, 0, 0.47 + naik), (0.33, 0, 0.62 + naik), 0.092, bulu, 10); m.batang((0.31, 0, 0.59 + naik), k - (0.05, 0, 0.0), 0.066, bulu, 10)
    m.bola(*k, 0.075, 0.055, 0.062, bulu, 10, 8); m.batang(k + (0.02, 0, -0.01), k + (0.15, 0, -0.09), 0.044, bulu, 9); m.bola(*(k + (0.155, 0, -0.092)), 0.042, 0.038, 0.038, warnai(bulu, 0.7), 8, 6)
    for s in (-1, 1):
        m.kerucut(k[0] - 0.02, s * 0.03, k[2] + 0.045, 0.02, 0.002, 0.06, bulu, 6); m.bola(k[0] + 0.05, s * 0.048, k[2] + 0.012, 0.012, 0.009, 0.012, HITAM, 6, 4)
        m.batang(k + (0.11, s * 0.043, -0.06), (0.12, s * 0.06, 0.66 + naik), 0.008, (110, 40, 34), 4)      # tali kekang
    m.batang(k + (0.09, -0.044, -0.03), k + (0.09, 0.044, -0.03), 0.012, kain, 5); m.bola(*(k + (0.07, 0, 0.035)), 0.016, 0.018, 0.016, logam, 6, 4)
    for i in range(8):
        f = i / 7
        p = np.array((0.16 + 0.27 * f, 0, 0.6 + 0.2 * f + naik)); m.batang(p, p + (-0.05, 0.03 * (-1) ** i, -0.03), 0.026, surai, 5)
    kibas = 0.05 * math.sin(a)
    m.batang((-0.31, 0, 0.5 + naik), (-0.4, kibas, 0.42), 0.03, surai, 6); m.batang((-0.4, kibas, 0.42), (-0.45, kibas * 1.6, 0.2), 0.036, surai, 6)
    # kain pelana dan rumbai
    for i in range(8):
        for j in range(12):
            t0, t1 = -0.3 + (math.pi + 0.6) * j / 12, -0.3 + (math.pi + 0.6) * (j + 1) / 12
            x0, x1 = -0.16 + 0.26 * i / 8, -0.16 + 0.26 * (i + 1) / 8
            f = lambda x, t: (x, 0.138 * math.cos(t), 0.43 + naik + 0.146 * math.sin(t))
            m.segiempat(f(x0, t0), f(x1, t0), f(x1, t1), f(x0, t1), logam if j in (0, 11) or i in (0, 7) else kain)
    for s in (-1, 1):
        for i in range(6): m.batang((-0.14 + 0.044 * i, s * 0.133, 0.39 + naik), (-0.14 + 0.044 * i, s * 0.137, 0.34 + naik), 0.01, logam, 4)
    if rebah < 0.2:
        o = orang(dict(g, kain=kain), 0, serang, duduk=True, tangan=None if serang is not None else ((0.12, -0.13, 0.27), (0.17, 0.05, 0.24)))
        m.tri += [(p * 0.96 + np.array((-0.03, 0, 0.4 + naik)), w) for p, w in o.tri]
    if angkat:
        c, s = math.cos(0.34 * angkat), math.sin(0.34 * angkat)
        def tegak(p):
            x = p[:, 0] + 0.25
            return np.stack([x * c - p[:, 2] * s * 0.6 - 0.25 + 0.04 * angkat, p[:, 1], x * s + p[:, 2] * c], 1)
        m.tri = [(tegak(p), w) if p[:, 0].max() > -0.14 or p[:, 2].min() > 0.4 else (p, w) for p, w in m.tri]
    if rebah:
        c, s = math.cos(rebah * 1.45), math.sin(rebah * 1.45)
        m.tri = [(np.stack([p[:, 0], (p[:, 1] - 0.08) * c + p[:, 2] * s - 0.2 * rebah, np.maximum(0.0, -(p[:, 1] - 0.08) * s + p[:, 2] * c)], 1), w) for p, w in m.tri]
        if rebah >= 0.2:
            o = tergeletak(orang(dict(g, kain=kain)), rebah); o.putar(2.2)
            m.tri += [(p * 0.96 + np.array((-0.1, -0.3, 0)), w) for p, w in o.tri]
    return m


# ---------- regu pendobrak ----------
def pendobrak(kode, jalan=None, serang=None, rebah=0.0):
    """Empat orang memanggul balok ulin berkepala buaya, berlindung papan di kedua sisinya."""
    kain, logam, ulin = WARNA[kode], EMAS, (92, 60, 44)
    g = dict(bawah='cawat', atas='rompi_kulit', kepala='ikat', senjata='tanpa', gerak='pukul', logam=logam, kain=kain)
    m = Model()
    a = 0 if jalan is None else jalan * math.tau
    ayun = 0.0
    if serang is not None: ayun = kurva(((0, 0.17), (0.15, 0.1), (0.5, -0.12), (0.78, -0.17), (1, 0.17)), serang)[0]
    z = 0.255 + (0.008 * math.sin(2 * a)) - 0.2 * rebah
    x0, x1 = -0.52 + ayun, 0.5 + ayun
    m.batang((x0, 0, z), (x1, 0, z), 0.068, ulin, 12); m.batang((x0 - 0.004, 0, z), (x0, 0, z), 0.06, (176, 128, 84), 12)
    for x in (-0.38, -0.05, 0.28, 0.44): m.batang((x + ayun, 0, z), (x + ayun + 0.035, 0, z), 0.074, logam if x > 0.4 else TALI, 12)
    # kepala buaya di ujungnya
    m.bola(x1 + 0.03, 0, z + 0.012, 0.1, 0.085, 0.078, warnai(ulin, 1.25), 12, 8)
    m.batang((x1 + 0.06, 0, z + 0.022), (x1 + 0.23, 0, z + 0.008), 0.046, warnai(ulin, 1.25), 9); m.batang((x1 + 0.06, 0, z - 0.03), (x1 + 0.21, 0, z - 0.04), 0.036, warnai(ulin, 1.05), 8)
    m.bola(x1 + 0.235, 0, z - 0.006, 0.04, 0.046, 0.05, (128, 130, 140), 9, 6)
    for s in (-1, 1):
        m.bola(x1 + 0.05, s * 0.05, z + 0.078, 0.028, 0.022, 0.024, warnai(ulin, 1.3), 7, 5); m.bola(x1 + 0.066, s * 0.056, z + 0.086, 0.012, 0.011, 0.011, logam, 6, 4)
        for k in range(4): m.kerucut(x1 + 0.09 + k * 0.034, s * 0.038, z - 0.022, 0.009, 0.001, 0.022, PUTIH, 5)
    for x in (-0.3, 0.2):
        for s in (-1, 1):
            m.batang((x + ayun, s * 0.02, z + 0.02), (x + ayun, s * 0.19, z + 0.01), 0.013, KAYU, 6)
            if rebah >= 0.2:
                o = tergeletak(orang(g), rebah); o.putar(s * 1.3 + x); geser = np.array((x, s * 0.3, 0))
            else:
                fase = 0 if jalan is None else 1 + (int(round(jalan * JALAN)) + (4 if s > 0 else 0)) % JALAN
                pegang = np.array((x + ayun, 0, 0)) - np.array((x, 0, 0))
                o = orang(g, fase, tangan=((pegang[0] + 0.03, 0.12 * -1 * s if s < 0 else -0.12, 0.275), (pegang[0] + 0.03, 0.1, 0.275)))
                if ayun: o.tri = [(p + np.array([1, 0, 0]) * (p[:, 2:3] - 0.12).clip(0) * ayun * 1.6, w) for p, w in o.tri]
                geser = np.array((x, s * 0.17, 0))
            m.tri += [(p * 0.9 + geser, w) for p, w in o.tri]
    for s in (-1, 1):           # papan pelindung
        d = 0.31 + 0.14 * rebah; condong = 0.05 + 0.2 * rebah
        for k in range(5):
            x = -0.42 + k * 0.165 + ayun * 0.3
            m.segiempat((x, s * d, 0.09 - 0.09 * rebah), (x + 0.155, s * d, 0.09 - 0.09 * rebah), (x + 0.155, s * (d - condong), 0.31 - 0.26 * rebah), (x, s * (d - condong), 0.31 - 0.26 * rebah), warnai((150, 104, 66), 0.86 + 0.09 * (k % 3)))
        for zz in (0.13, 0.27):
            f = (zz - 0.09) / 0.22
            m.batang((-0.43 + ayun * 0.3, s * (d + 0.008 - condong * f), zz * (1 - 0.8 * rebah)), (0.4 + ayun * 0.3, s * (d + 0.008 - condong * f), zz * (1 - 0.8 * rebah)), 0.012, kain, 5)
    return m


# ---------- kapal khas ----------
def awak(m, x, y, z, g, ukuran=0.76, hadap=0.0, **k):
    o = orang(g, **k); o.putar(hadap)
    m.tri += [(p * ukuran + np.array((x, y, z)), w) for p, w in o.tri]

def kora_kora(kode, fase=0):
    """Kapal dayung bercadik dengan haluan dan buritan menjulang; pendayung juga duduk di cadiknya."""
    m = Model()
    kain, logam = WARNA[kode], EMAS
    l = Lambung(2.55, 0.46, 0.22, 0.62, 0.62, 0.6)
    l.gambar(m, (134, 84, 50), 22, 4, 0.6)
    for s in (-1, 1):
        for i in range(3, 19):
            p, q, r, t = (l.titik(j / 22, s, f) for j, f in ((i, 0.74), (i + 1, 0.74), (i, 0.96), (i + 1, 0.96)))
            d = np.array((0, s * 0.006, 0)); m.segiempat(p + d, q + d, t + d, r + d, kain if i % 2 else PUTIH)
    for u, s in ((0, -1), (1, 1)):      # linggi melengkung berumbai
        p = l.titik(u, 0, 1)
        for k in range(5):
            q = p + np.array((s * (0.035 - 0.012 * k), 0, 0.075)); m.batang(p, q, 0.03 - 0.003 * k, TUA, 7); p = q
        m.bola(*p, 0.034, 0.034, 0.04, logam, 8, 6)
        for k in range(6): m.batang(p, p + (0.05 * math.cos(k), 0.05 * math.sin(k), -0.08), 0.009, kain if k % 2 else PUTIH, 4)
    kemudi(m, l)
    saat = lambda k: None if fase == 0 else ((fase - 1) / DAYUNG + k * 0.015) % 1
    for x in (-0.62, -0.31, 0.0, 0.31, 0.62):     # lengan cadik
        for s in (-1, 1): m.batang((x, 0, 0.25), (x, s * 0.6, 0.2), 0.016, MUDA, 5); m.batang((x, s * 0.6, 0.2), (x, s * 0.66, 0.03), 0.014, MUDA, 5)
    for s in (-1, 1):
        m.batang((-0.78, s * 0.66, 0.02), (0.78, s * 0.66, 0.02), 0.03, (214, 192, 128), 7)
        m.batang((-0.68, s * 0.46, 0.225), (0.68, s * 0.46, 0.225), 0.024, MUDA, 6)
        for k, x in enumerate((-0.52, -0.21, 0.1, 0.41)): pendayung(m, x, s * 0.43, 0.2, s, saat(k), kain, 0.3)
        for k, x in enumerate((-0.68, 0.6)): pendayung(m, x, s * 0.12, l.z(x, 0.6), s, saat(k), kain, 0.34)
    # balai: panggung prajurit di tengah
    z = 0.42
    for x in (-0.4, 0.4):
        for s in (-1, 1): m.batang((x, s * 0.17, 0.16), (x, s * 0.17, z), 0.018, TUA, 6)
    m.kotak(-0.44, -0.2, z, 0.44, 0.2, z + 0.03, MUDA)
    for s in (-1, 1): m.batang((-0.44, s * 0.2, z + 0.1), (0.44, s * 0.2, z + 0.1), 0.012, logam, 5)
    pejuang = dict(bawah='celana', atas='telanjang', kepala='pasapu', senjata='parang', perisai='salawaku', gerak='pukul', logam=EMAS, kain=kain, kulit=(160, 106, 72))
    awak(m, 0.3, -0.06, z + 0.03, pejuang); awak(m, -0.32, 0.05, z + 0.03, dict(pejuang, senjata='tombak', gerak='tusuk'))
    tanja(m, 0.0, z, 1.5, 1.05, 0.66, kain, 1, isi=0.1, tiang=0.022)
    awak(m, 0.92, 0, l.z(0.92, 0.6), dict(pejuang, senjata='busur', gerak='panah', perisai=None))
    panji(m, -1.05, 0, l.tepi(0.08), 0.62, kain, logam, 1.1)
    return m, l

def peledang(kode, fase=0):
    """Perahu pemburu paus: juru tikam berdiri di anjungan bambu, layar persegi dari anyaman daun."""
    m = Model()
    kain, logam = WARNA[kode], GADING
    l = Lambung(2.2, 0.52, 0.26, 0.3, 0.3, 0.58)
    l.gambar(m, (112, 78, 52), 20, 5, 0.6)
    for s in (-1, 1):
        for i in range(2, 18):
            p, q, r, t = (l.titik(j / 20, s, f) for j, f in ((i, 0.8), (i + 1, 0.8), (i, 0.95), (i + 1, 0.95)))
            d = np.array((0, s * 0.006, 0)); m.segiempat(p + d, q + d, t + d, r + d, kain if i % 4 else PUTIH)
        e = l.titik(0.9, s, 0.66); m.bola(*e, 0.036, 0.018, 0.036, PUTIH, 8, 6); m.bola(e[0] + 0.006, e[1] + s * 0.012, e[2], 0.018, 0.012, 0.018, HITAM, 6, 5)
    kemudi(m, l)
    for x in (-0.4, 0.34):
        for s in (-1, 1): m.batang((x, 0, 0.27), (x, s * 0.42, 0.22), 0.015, MUDA, 5); m.batang((x, s * 0.42, 0.22), (x, s * 0.5, 0.03), 0.013, MUDA, 5)
    for s in (-1, 1): m.batang((-0.62, s * 0.5, 0.02), (0.56, s * 0.5, 0.02), 0.028, (214, 192, 128), 7)
    # anjungan haluan
    zz = l.tepi(0.96) + 0.02
    for k in range(5): m.batang((0.7, -0.09 + k * 0.045, l.z(0.7) + 0.17), (1.5, -0.075 + k * 0.0375, zz + 0.03), 0.016, (206, 184, 112), 6)
    for x in (0.85, 1.08, 1.34): m.batang((x, -0.1, zz + 0.02), (x, 0.1, zz + 0.02), 0.013, TALI, 5)
    juru = dict(bawah='cawat', atas='telanjang', kepala='ikat', senjata='tanpa', gerak='pukul', logam=GADING, kain=kain, kulit=(150, 98, 66))
    awak(m, 1.28, 0, zz + 0.04, juru, 0.86, tangan=((0.1, -0.1, 0.42), (0.14, 0.08, 0.36)))
    tombak(m, (0.98, -0.09, zz + 0.52), (1.72, -0.02, zz + 0.2), BESI, None, 0.12, 0.02)      # tempuling bambu
    p = np.array((0.98, -0.09, zz + 0.52))
    for k in range(7):          # tali leo menjuntai ke perahu
        q = p + np.array((-0.05, 0.012, -0.075 + k * 0.004)); m.batang(p, q, 0.008, TALI, 4); p = q
    for k in range(4): m.kerucut(0.52, 0, l.z(0.52) + k * 0.026, 0.11, 0.105, 0.026, TALI, 12)
    for k, x in enumerate((-0.62, -0.34, 0.16)):
        for s in (-1, 1): pendayung(m, x, s * 0.13, l.z(x, 0.6), s, None if fase == 0 else ((fase - 1) / DAYUNG + k * 0.02) % 1, kain, 0.36)
    # dua kaki tiang dan layar persegi berpetak anyaman
    for s in (-1, 1): m.batang((-0.08, s * 0.16, l.z(0) + 0.05), (0.0, s * 0.015, 1.4), 0.02, TUA, 7)
    c, s_ = math.cos(1.05), math.sin(1.05)
    di = lambda u, v: np.array((0.04 + (u - 0.42) * 1.15 * c + 0.1 * math.sin(math.pi * u), (u - 0.42) * 1.15 * s_, 0.62 + 0.72 * v + 0.12 * (u - 0.4)))
    for i in range(10):
        for j in range(6):
            w = (214, 190, 132) if (i + j) % 2 else (196, 168, 108)
            if i in (4, 5) and j in (2, 3): w = kain
            m.segiempat(di(i / 10, j / 6), di((i + 1) / 10, j / 6), di((i + 1) / 10, (j + 1) / 6), di(i / 10, (j + 1) / 6), w)
    for v in (0, 1):
        for i in range(10): m.batang(di(i / 10, v), di((i + 1) / 10, v), 0.02, MUDA, 5)
    panji(m, -0.96, 0, l.tepi(0.06), 0.46, kain, EMAS, 0.85)
    return m, l


# ---------- keluaran ----------
POSE = dict(lebar=92, tinggi=92, ax=46, ay=76, bayang=0.28, derau=0)
ADEGAN = dict(lebar=122, tinggi=106, ax=61, ay=82, bayang=0.28, derau=0)
BERKUDA = dict(lebar=150, tinggi=146, ax=75, ay=112, bayang=0.5, derau=0)
REGU = dict(lebar=164, tinggi=128, ax=82, ay=86, bayang=0.72, derau=0)
LAUT = dict(lebar=300, tinggi=250, ax=150, ay=168)
BURU = dict(LAUT, lebar=350, ax=175)      # anjungan dan tempulingnya jauh ke depan
KAPAL = {'ternate': 'kora_kora', 'larantuka': 'peledang'}

def daftar(kode):
    """(nama, pembuat, argumen, arah, ukuran) semua gambar satuan khas [kode]."""
    t = []
    for a in range(8):
        if kode in KAPAL:
            t += [(f'khas_{kode}_{f}_{a}', KAPAL[kode], dict(kode=kode, fase=f), a, LAUT if kode == 'ternate' else BURU) for f in range(DAYUNG + 1)]
            continue
        rebah = [(f'rebah_khas_{kode}_{f}_{a}' if f < REBAH else f'jasad_khas_{kode}_{a}', (f + 1) / (REBAH + 1)) for f in range(REBAH + 1)]
        if kode in ORANG:
            t += [(f'khas_{kode}_{f}_{a}', 'orang', dict(kode=kode, fase=f), a, POSE) for f in range(JALAN + 1)]
            t += [(f'serang_khas_{kode}_{i}_{a}', 'orang', dict(kode=kode, serang=i / TEMPUR), a, ADEGAN) for i in range(TEMPUR)]
            t += [(n, 'gugur', dict(kode=kode, rebah=r), a, ADEGAN) for n, r in rebah]
        else:
            buat, u = ('kuda', BERKUDA) if kode in PENUNGGANG else ('pendobrak', REGU)
            t += [(f'khas_{kode}_{f}_{a}', buat, dict(kode=kode, jalan=None if f == 0 else (f - 1) / JALAN), a, u) for f in range(JALAN + 1)]
            t += [(f'serang_khas_{kode}_{i}_{a}', buat, dict(kode=kode, serang=i / GEMPUR), a, u) for i in range(GEMPUR)]
            t += [(n, buat, dict(kode=kode, rebah=r), a, u) for n, r in rebah]
    return t

def gugur(kode, rebah):
    return tergeletak(orang(kode), rebah)

def _satu(t):
    nama, buat, argumen, hadap, u = t
    m = globals()[buat](**argumen)
    l = None
    if buat in KAPAL.values(): m, l = m
    m.putar(hadap * math.pi / 4)
    gambar = render(m, **dict(u, derau=0))
    if l:
        dasar = alas(u['lebar'], u['tinggi'], u['ax'], u['ay'], l.garis_air, hadap * math.pi / 4)
        dasar.alpha_composite(gambar)
        gambar = dasar
    # Gambarnya hampir empat ribu, jadi dimampatkan sedikit lebih kuat; bedanya tidak terlihat.
    gambar.save(f'{buat_gambar.KELUAR}/{nama}.webp', quality=80, alpha_quality=80, method=6)
    return f"{nama} {u['ax'] * R} {u['ay'] * R} {gambar.width} {gambar.height}"

def main():
    semua = [k for k in WARNA if k in ORANG or k in PENUNGGANG or k in KAPAL or k == 'dipa']
    kode = sys.argv[1:] or semua
    tugas = [t for k in kode for t in daftar(k)]
    with multiprocessing.Pool() as kolam:
        baris = kolam.map(_satu, tugas, chunksize=6)
    berkas = f'{buat_gambar.KELUAR}/jangkar.txt'
    baru = {b.split(' ')[0]: b for b in baris}
    lama = [b for b in open(berkas).read().split('\n') if b and b.split(' ')[0] not in baru]
    with open(berkas, 'w') as f: f.write('\n'.join(lama + list(baru.values())) + '\n')
    print(f'{len(baru)} gambar')

if __name__ == '__main__':
    main()
