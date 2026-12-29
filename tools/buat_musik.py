#!/usr/bin/env python3
"""Musik latar tiap kerajaan selain Sriwijaya dan Melayu (keduanya di buat_suara.py). Rancangannya di MUSIK.md.

Alat dari rekaman CC0 (VCSL, lihat ASET.md):
  git clone --depth 1 https://github.com/sgossner/VCSL FOLDER/vcsl
Gamelan, gong kecil, angklung, sape, karinding, serunai, dan triton dibuat sendiri tanpa rekaman.
Dari akar repositori (perlu numpy dan ffmpeg):
  python3 tools/buat_musik.py FOLDER [kode ...]
Tiap lagu berulang mulus. Komposisinya sendiri, rekaan, bukan lagu daerah yang sudah ada.
"""
import functools, glob, os, re, sys, zlib
import numpy as np

sys.path.insert(0, os.path.dirname(__file__))
import buat_suara as bs
from buat_suara import R, baca, geser, potong, lingkar, simpan

B = 'vcsl/Idiophones/Struck Idiophones/'
M = 'vcsl/Membranophones/Struck Membranophones/'
A = 'vcsl/Aerophones/Edge-blown Aerophones/'
C = 'vcsl/Chordophones/'


def waktu(detik):
    return np.arange(int(R * detik)) / R


def normal(s):
    return s / (np.abs(s).max() + 1e-9)


def halus(s, naik=0.004):
    n = min(len(s), int(R * naik))
    s[:n] *= np.linspace(0, 1, n)
    return normal(s)


# ---------- alat rekaman ----------
def tinggi(d):
    """Nada dasar rekaman (Hz), dari autokorelasi."""
    y = d[int(R * 0.08):][:16384]
    y = y - y.mean()
    a = np.fft.irfft(np.abs(np.fft.rfft(y, 1 << 16)) ** 2)[:R // 50]
    mulai = np.argmax(a < 0.3 * a[0]) or 20
    puncak = a[mulai:].max()
    for i in range(max(mulai, 20), len(a) - 1):
        if a[i] > 0.85 * puncak and a[i] >= a[i - 1] and a[i] >= a[i + 1]:
            return R / i
    return R / (mulai + np.argmax(a[mulai:]))


def berkas(pola):
    hasil = sorted(glob.glob(os.path.join(bs.SUMBER, pola)))
    if not hasil:
        raise SystemExit(f'tidak ada: {pola}')
    return [os.path.relpath(p, bs.SUMBER) for p in hasil]


@functools.lru_cache(maxsize=None)
def bernada(pola):
    """Alat bernada dari rekaman: label nada di nama berkas, oktafnya disamakan dengan yang terukur."""
    daftar = []
    for p in berkas(pola):
        label = re.search(r'(?:^|_)([A-G]#?\d)(?:_|\.)', os.path.basename(p))
        if label:
            daftar.append((bs.midi(label.group(1)), p))
    geser_oktaf = []
    for m, p in daftar[::max(1, len(daftar) // 7)]:
        ukur = 69 + 12 * np.log2(tinggi(baca(p.replace('[', '[[]'))) / 440)
        geser_oktaf.append(round((ukur - m) / 12))
    oktaf = 12 * int(np.median(geser_oktaf))
    peta = {}
    for m, p in daftar:
        peta.setdefault(m + oktaf, p)

    def bunyi(nada, detik):
        m = min(peta, key=lambda x: abs(x - nada))
        return potong(geser(baca(peta[m].replace('[', '[[]')), 2 ** ((nada - m) / 12)), detik, min(0.3, detik * 0.4))
    return bunyi


def suling(nada, detik):
    return bernada(f'{A}Baroque Alto Recorder/SusVib/*.wav')(nada, detik)


def suling_rendah(nada, detik):
    return bernada(f'{A}Baroque Bass Recorder/SusVib/*.wav')(nada, detik)


def harpa(nada, detik):
    return bernada(f'{C}Composite Chordophones/Folk Harp/EWHarp_Normal_[A-G]*[2345]_v2_RR1.wav')(nada, max(detik, 1.2))


def petik(nada, detik):
    return bernada(f'{C}Composite Chordophones/Strumstick/Finger/*_vl2_rr1.wav')(nada, max(detik, 0.45))


def kecapi(nada, detik):
    return bernada(f'{C}Zithers/Dan Tranh/Normal/*_f_1.wav')(nada, max(detik, 0.9))


def rebab(nada, detik):
    return bernada(f'{C}Zithers/Psaltery, Bowed and Plucked/LongBow/*.wav')(nada, detik)


def gambang(nada, detik):
    return bernada(f'{B}Balafon/Traditional Mallet/*_vl2_rr1_Mid.wav')(nada, max(detik, 0.5))


def satu(pola, detik):
    return potong(baca(berkas(pola)[0]), detik, detik * 0.4)


# ---------- alat buatan ----------
def hz(nada):
    return 440 * 2 ** ((nada - 69) / 12)


def logam(nada, detik, ragam, ombak=0.0, keras=60):
    """Bilah atau pencon logam: nada sampingnya tidak selaras, ciri gamelan. [ombak] = selisih getar pasangannya."""
    t = waktu(detik)
    s = np.zeros(len(t))
    for kali, kuat, padam in ragam:
        f = hz(nada) * kali
        s += kuat * np.sin(2 * np.pi * f * t) * np.exp(-t * padam)
        if ombak:
            s += kuat * np.sin(2 * np.pi * (f + ombak) * t) * np.exp(-t * padam)
    acak = np.random.default_rng(int(nada * 10))
    s += normal(acak.normal(0, 1, len(t))) * np.exp(-t * keras * 8) * 0.25
    return potong(halus(s), detik, detik * 0.3)


def saron(nada, detik):
    return logam(nada, max(detik, 1.1), ((1, 1, 2.6), (2.76, 0.35, 6), (5.4, 0.12, 12)))


def gender(nada, detik):
    return logam(nada, max(detik, 1.8), ((1, 1, 1.5), (2.01, 0.18, 3), (3.9, 0.1, 7)), ombak=1.2)


def gangsa(nada, detik):
    """Bali: berpasangan dengan selisih getar lebar (ombak) dan pukulan keras."""
    return logam(nada, max(detik, 0.6), ((1, 1, 4.5), (2.76, 0.5, 9), (5.4, 0.25, 16)), ombak=6.5, keras=90)


def bonang(nada, detik):
    return logam(nada, max(detik, 0.9), ((1, 1, 3.6), (1.52, 0.45, 6), (3.01, 0.3, 9), (4.2, 0.12, 14)))


def talempong(nada, detik):
    return logam(nada, max(detik, 0.7), ((1, 1, 5), (2.32, 0.55, 10), (4.25, 0.25, 18)), keras=90)


def gong_besar(nada, detik=6.0):
    t = waktu(detik)
    s = sum(k * np.sin(2 * np.pi * (hz(nada) * r) * t) * np.exp(-t * p)
            for r, k, p in ((1, 1, 0.55), (1.0 + 1.9 / hz(nada), 0.8, 0.6), (2.02, 0.5, 1.1), (3.1, 0.2, 2.2), (4.9, 0.1, 4)))
    return potong(halus(s, 0.02), detik, 2.0)


def angklung(nada, detik):
    """Tabung bambu digoyang: dua oktaf bergetar berulang sekitar 14 kali sedetik."""
    t = waktu(max(detik, 0.35))
    goyang = 0.45 + 0.55 * np.abs(np.sin(np.pi * 7 * t)) ** 3
    s = np.sin(2 * np.pi * hz(nada) * t) + 0.7 * np.sin(2 * np.pi * hz(nada + 12) * t) + 0.12 * np.sin(2 * np.pi * hz(nada) * 3.9 * t)
    return potong(halus(s * goyang, 0.015), len(t) / R, 0.15)


@functools.lru_cache(maxsize=512)
def tali(nada, detik, terang):
    """Senar petik (Karplus-Strong)."""
    f = hz(nada)
    n = max(2, int(round(R / f - 0.5)))
    acak = np.random.default_rng(int(f))
    isi = np.convolve(acak.uniform(-1, 1, n), np.ones(terang) / terang, 'same')
    hasil = np.zeros(int(R * detik) + n)
    hasil[:n] = isi
    for i in range(n, len(hasil), n):
        sblm = hasil[i - n:i]
        baru = 0.4975 * (sblm + np.roll(sblm, -1))
        hasil[i:i + n] = baru[:len(hasil[i:i + n])]
    return normal(geser(hasil[:int(R * detik)], f * (n + 0.5) / R))


def sape(nada, detik):
    """Sape Kalimantan: petik logam bergema, dipetik lagi pelan (tremolo)."""
    d = max(detik, 1.4)
    s = tali(nada, d, 3).copy()
    j = int(R * 0.11)
    s[j:] += 0.45 * tali(nada, d, 6)[:len(s) - j]
    return potong(normal(s), len(s) / R, 0.4)


def tiup_buluh(nada, detik, sengau):
    """Serunai, puik-puik, sarone: gergaji berfilter dengan getar (vibrato)."""
    t = waktu(detik)
    getar = 1 + 0.012 * np.sin(2 * np.pi * 5.5 * t) * np.clip((t - 0.15) / 0.3, 0, 1)
    fase = 2 * np.pi * np.cumsum(hz(nada) * getar) / R
    s = np.zeros(len(t))
    for h in range(1, int(min(22, 9000 / hz(nada))) + 1):
        kuat = np.exp(-((h * hz(nada) - sengau) / 900) ** 2) + 0.25 / h
        s += kuat * np.sin(h * fase)
    return potong(halus(s, 0.035), detik, 0.08)


def serunai(nada, detik):
    return tiup_buluh(nada, detik, 1500)


def puikpuik(nada, detik):
    return tiup_buluh(nada, detik, 2300)


def karinding(nada, detik):
    """Harpa mulut bambu: dengung rendah dengan warna yang bergeser."""
    t = waktu(detik)
    f = hz(nada)
    pusat = hz(nada) * (5 + 3 * np.sin(2 * np.pi * t * 2.3))
    s = sum(np.sin(2 * np.pi * f * h * t) * (np.exp(-((f * h - pusat) / 140) ** 2) + 0.08 / h) for h in range(1, 16))
    return potong(halus(s * np.exp(-t * 4), 0.006), detik, 0.1)


def triton(nada, detik):
    """Kulit kerang tiup (fu, tahuri): nada tunggal panjang yang naik sedikit di awal."""
    t = waktu(detik)
    fase = 2 * np.pi * np.cumsum(hz(nada) * (1 - 0.05 * np.exp(-t * 9))) / R
    s = sum(k * np.sin(h * fase) for h, k in ((1, 1), (2, 0.45), (3, 0.3), (4, 0.12), (5, 0.06)))
    return potong(halus(s * np.clip(t / 0.25, 0, 1), 0.05), detik, 0.5)


ALAT = {f.__name__: f for f in (suling, suling_rendah, harpa, petik, kecapi, rebab, gambang, saron, gender, gangsa,
                               bonang, talempong, angklung, sape, serunai, puikpuik)}

# ---------- gendang dan bunyi pukul ----------
PUKUL = {
    'dum': (M + 'Frame Drum/HDrumL_Hit_v3_rr1_Sum.wav', 0.7),
    'tak': (M + 'Frame Drum/HDrumS_Hit_v2_rr1_Sum.wav', 0.45),
    'rendah': (M + 'Conga/*_HitN_v2_rr1_Sum.wav', 0.6),
    'tepak': (M + 'Conga/Conga_HitFM_v2_rr1_Sum.wav', 0.4),
    'bongo': (M + 'Bongos/BongoH_Hit1_v2_rr1_Mid.wav', 0.3),
    'ketip': (M + 'Darbuka/Darbuka_1_hit_vl2_rr1.wav', 0.3),
    'bedug': (M + 'Bass Drum 1/BDrumNew_hit_v3_rr1_Sum.wav', 1.2),
    'kayu': (B + 'Slit Drum/LogDrumHi_MedM_v2_rr1_Sum.wav', 0.5),
    'kayu_rendah': (B + 'Slit Drum/LogDrumLo_MedM_v2_rr1_Sum.wav', 0.7),
    'klik': (B + 'Claves/Claves1_Hit_v2_rr1_Mid.wav', 0.2),
    'kerincing': (B + 'Shaker, Small/Mid_ShakerDouble_Down_rr1.wav', 0.3),
    'simbal': (B + 'Finger Cymbals/Fing_Cymb.wav', 0.5),
    'genta': (B + 'Hand Bells, Nepalese/HB_1.wav', 2.5),
    'gong': (B + 'Gong 1/gong_mf.wav', 5.0),
}


def pukul(nama):
    pola, detik = PUKUL[nama]
    if nama == 'rendah' and not glob.glob(os.path.join(bs.SUMBER, pola)):
        pola = M + 'Conga/*_Hit*_v2_rr1_Sum.wav'
    return satu(pola, detik)


# ---------- susunan lagu ----------
def baca_lagu(baris, tangga, akar):
    """'1 . 3 5' jadi daftar (langkah, panjang, nada). Angka = tingkat tangga, ' oktaf atas, , oktaf bawah, . tahan, - diam."""
    isi = baris.split()
    hasil = []
    for i, x in enumerate(isi):
        if x == '.':
            if hasil and hasil[-1][0] + hasil[-1][1] == i:
                hasil[-1][1] += 1
        elif x != '-':
            d = int(x.rstrip("',")) - 1
            okt = d // len(tangga) + x.count("'") - x.count(',')
            hasil.append([i, 1, akar + tangga[d % len(tangga)] + 12 * okt])
    return hasil


class Lagu:
    def __init__(self, kode, ketuk, bar):
        self.k = 30 / ketuk  # detik per seperdelapan
        self.bar = bar  # seperdelapan per bar
        self.isi = []
        self.acak = np.random.default_rng(zlib.crc32(kode.encode()))
        self.total = 0.0

    def tambah(self, langkah, s, kuat, letak=0.0, goyah=0.006):
        self.isi.append((max(0.0, langkah * self.k + self.acak.uniform(-goyah, goyah)), s, kuat * self.acak.uniform(0.9, 1.1), letak))


def tingkat(tangga, semiton):
    """Urutan nada di tangganya; larasan berpecahan, jadi dicari yang terdekat."""
    return min(range(len(tangga)), key=lambda i: abs(tangga[i] - semiton % 12))


def bunyikan(l, awal, nada, alat, kuat, letak, oktaf=0, ketat=1.0):
    for j, p, n in nada:
        l.tambah(awal + j, ALAT[alat](n + 12 * oktaf, p * l.k * ketat + 0.08), kuat, letak)


def rakit(kode, s):
    bar = s.get('bar', 8)
    l = Lagu(kode, s['ketuk'], bar)
    tangga, akar = s['tangga'], bs.midi(s['akar'])
    frasa = {n: [baca_lagu(x, tangga, akar) for x in v] for n, v in s['frasa'].items()}
    for n, v in s['frasa'].items():
        for x in v:
            assert len(x.split()) == bar, f'{kode} frasa {n}: "{x}" bukan {bar} langkah'
    urutan = s.get('bentuk', 'AABA')
    lapis_semua = len(urutan)
    ke = 0
    for bagian, nama in enumerate(urutan):
        for i, nada in enumerate(frasa[nama]):
            awal = ke * bar
            akhir_frasa = i == len(frasa[nama]) - 1
            for alat in s['lapis']:
                cara, nm, kuat, letak = alat[:4]
                o = alat[4] if len(alat) > 4 else 0
                mulai = alat[5] if len(alat) > 5 else 0
                if bagian < mulai or (len(alat) > 6 and bagian >= alat[6]):
                    continue
                if cara == 'lagu':
                    bunyikan(l, awal, nada, nm, kuat, letak, o)
                elif cara == 'hias' and nada:  # nada pokok dipecah jadi pukulan rapat (bonang, sape, kecapi)
                    for j, p, n in nada:
                        i2 = tingkat(tangga, n - akar) + 1
                        atas = akar + tangga[i2 % len(tangga)] + 12 * (round((n - akar - tangga[i2 - 1]) / 12) + i2 // len(tangga))
                        for y in range(p * 2):
                            l.tambah(awal + j + y / 2, ALAT[nm]((atas if y % 4 == 2 else n) + 12 * o, l.k * 0.8), kuat * (1 if y % 2 == 0 else 0.6), letak)
                elif cara == 'jalin' and nada:  # kotekan: dua pemain bergantian mengisi sela
                    for y in range(bar * 2):
                        n = [x for x in nada if x[0] <= y / 2] or nada[:1]
                        dasar = n[-1][2]
                        i2 = tingkat(tangga, dasar - akar)
                        t = i2 + (0, 1, 0, 2, 1, 0, 2, 1)[y % 8]
                        tinggi_ = akar + tangga[t % len(tangga)] + 12 * (round((dasar - akar - tangga[i2]) / 12) + t // len(tangga) + o)
                        l.tambah(awal + y / 2, ALAT[nm](tinggi_, l.k * 0.6), kuat * (1 if y % 8 == 0 else 0.75), letak if y % 2 == 0 else -letak, 0.003)
                elif cara == 'pokok':  # nada pertama tiap setengah bar, rendah dan panjang
                    for j in (0, bar // 2):
                        n = [x for x in nada if x[0] <= j] or nada[:1]
                        if n:
                            l.tambah(awal + j, ALAT[nm](n[-1][2] + 12 * o, bar / 2 * l.k), kuat, letak)
                elif cara == 'dengung':  # nada dasar yang terus berbunyi
                    l.tambah(awal, ALAT[nm](akar + 12 * o, bar * l.k + 0.4), kuat, letak)
                elif cara == 'pola':  # ostinato tetap, tidak mengikuti lagu
                    baris = o[i % len(o)]
                    bunyikan(l, awal, baca_lagu(baris, tangga, akar), nm, kuat, letak)
            for nm, langkah, kuat, letak, *m in s['gendang']:
                if bagian < (m[0] if m else 0) or (len(m) > 1 and bagian >= m[1]):
                    continue
                for j in langkah:
                    l.tambah(awal + j, pukul(nm), kuat, letak)
            if akhir_frasa:
                for nm, langkah, kuat, letak in s.get('isian', ()):
                    for j in langkah:
                        l.tambah(awal + j, pukul(nm), kuat, letak)
            for nm, tiap, langkah, kuat, *nada_gong in s.get('tanda', ()):
                if ke % tiap == 0:
                    suara = gong_besar(bs.midi(nada_gong[0])) if nm == 'gong_besar' else (
                        triton(bs.midi(nada_gong[0]), 2.4) if nm == 'triton' else
                        karinding(bs.midi(nada_gong[0]), 0.9) if nm == 'karinding' else pukul(nm))
                    l.tambah(awal + langkah, suara, kuat, 0.0)
            ke += 1
    simpan(f'musik_{kode}', lingkar(l.isi, ke * bar * l.k), 0.9, 2)
    print(f'{kode}: {ke * bar * l.k:.1f} detik')


def lagu(ketuk, akar, tangga, A, B_, lapis, gendang, **lain):
    return dict(ketuk=ketuk, akar=akar, tangga=tangga, frasa={'A': A, 'B': B_}, lapis=lapis, gendang=gendang, **lain)


# Tangga nada dalam semiton dari akar; pecahan mendekati larasan gamelan.
PELOG = (0, 1.2, 2.7, 5.4, 7, 8.2, 9.7)
PELOG_BEM = (0, 1.2, 2.7, 7, 8.2)
SLENDRO = (0, 2.4, 4.8, 7.2, 9.6)
SELISIR = (0, 1.3, 3, 7, 8.1)
DEGUNG = (0, 1, 5, 7, 8)
SASAK = (0, 2.2, 3.3, 7, 8.4)
HIJAZ = (0, 1, 4, 5, 7, 8, 10)
MAYOR5 = (0, 2, 4, 7, 9)
MINOR5 = (0, 3, 5, 7, 10)
SUS5 = (0, 2, 5, 7, 9)
MINOR = (0, 2, 3, 5, 7, 8, 10)
DORIA = (0, 2, 3, 5, 7, 9, 10)

LAGU = {
    # Menu utama: seluruh Nusantara. Gong dan suling membuka, gamelan pelog, rebab, gendang dan serunai masuk
    # bertahap sampai megah, lalu kembali tenang supaya ulangannya mulus. Angka di belakang tiap lapis: mulai, sampai.
    'menu': dict(ketuk=80, akar='D4', tangga=(0, 1.2, 2.7, 5.4, 7, 8.2, 9.7), bentuk='PAABCCAP', frasa={
            'P': ["1 . . . 5 . . .", "4 . 5 . 3 . . .", "1 . . . 6 . 5 .", "3 . 2 . 1 . . ."],
            'A': ["1 . . 3 5 . . .", "6 . 5 . 1' . . .", "5 . 6 5 3 . 2 3", "1 . . . . . - -"],
            'B': ["5 . . . 1' . 2' .", "3' . 2' 1' 6 . . .", "7 . 1' 7 5 . 6 .", "5 . . . 3 . 2 ."],
            'C': ["1' . . 1' 2' . 3' .", "5' . . 3' 2' . 1' .", "6 . 1' 2' 1' . 6 5", "3 . 5 . 1' . . ."],
        }, lapis=[
            ('dengung', 'rebab', 0.09, -0.3, -1),
            ('pokok', 'harpa', 0.28, -0.35, -1),
            ('lagu', 'suling', 0.32, 0.2, 0, 0, 3),
            ('lagu', 'suling_rendah', 0.2, -0.1, -1, 0, 1),
            ('hias', 'harpa', 0.11, 0.4, 0, 1, 3),
            ('lagu', 'saron', 0.28, -0.1, 0, 2, 7),
            ('lagu', 'gender', 0.18, 0.1, -1, 2),
            ('lagu', 'rebab', 0.3, -0.25, 0, 3, 7),
            ('hias', 'bonang', 0.13, 0.45, 0, 3, 7),
            ('lagu', 'serunai', 0.2, 0.15, 0, 4, 6),
            ('lagu', 'suling', 0.14, 0.35, 1, 4, 6),
            ('lagu', 'suling', 0.3, 0.2, 0, 6),
        ], gendang=[
            ('rendah', (0, 3, 4), 0.38, -0.2, 2, 7), ('tepak', (2, 6, 7), 0.2, 0.2, 2, 7),
            ('bongo', (1.5, 3.5, 5, 5.5), 0.13, 0.35, 3, 6), ('bedug', (0, 4), 0.42, 0.0, 4, 6),
            ('simbal', (2, 6), 0.08, 0.45, 4, 6),
        ], isian=(), tanda=[('gong_besar', 4, 0, 0.7, 'D2'), ('genta', 8, 0, 0.14)]),

    # Samudera Pasai, Aceh abad 13-16: bandar Islam; serunai kalee, rapa'i yang rapat, tangga bercorak Arab.
    'pasai': lagu(112, 'D4', HIJAZ,
        ["1 . 2 3 4 . 3 2", "3 . . 2 1 . . .", "5 . 6 5 4 3 4 .", "3 2 3 2 1 . . ."],
        ["8 . . 7 6 . 5 .", "6 7 6 5 4 . . .", "5 . 4 3 2 . 3 4", "3 . 2 . 1 . . ."],
        [('lagu', 'serunai', 0.3, 0.15), ('dengung', 'rebab', 0.16, -0.3, -1), ('lagu', 'petik', 0.22, -0.35, -1, 1)],
        [('dum', (0, 3, 4), 0.55, -0.1), ('tak', (2, 6, 7), 0.35, 0.3), ('ketip', (1, 3.5, 5, 6.5), 0.18, -0.4), ('tak', (1.5, 5.5), 0.14, 0.5, 2)],
        isian=[('tak', (4, 4.5, 5, 5.5, 6.5, 7, 7.5), 0.3, 0.2)], bentuk='AABABA'),

    # Pajajaran, Sunda abad 15-16: laras degung, kacapi dan suling, angklung, karinding.
    'pajajaran': lagu(76, 'E4', DEGUNG,
        ["5 . . 4 3 . 4 5", "6' . . 5 . . . .", "4 . 5 4 3 . 2 .", "1 . . . . . - -"],
        ["1' . . 5 4 . 5 .", "1' 2' 1' . 5 . . .", "4 . 3 . 2 3 4 3", "1 . . . . . - -"],
        [('lagu', 'suling', 0.34, 0.2), ('hias', 'kecapi', 0.3, -0.3, -1), ('pokok', 'bonang', 0.14, 0.4, -1, 1), ('pola', 'angklung', 0.1, 0.55, ["- - 4 - - - 5 -", "- - 3 - - - 1 -"], 2)],
        [('rendah', (0, 5), 0.3, -0.1, 1), ('tepak', (3, 6, 7), 0.18, 0.2, 1)],
        tanda=[('gong_besar', 4, 0, 0.5, 'E2'), ('karinding', 2, 4, 0.2, 'E2')], bentuk='AABA'),

    # Mataram Kuno, abad 8-11: alat di relief Borobudur (suling, kendang, genta, harpa, bilah kayu dan logam); khidmat.
    'mataram': lagu(66, 'D4', SLENDRO,
        ["1 . 2 . 3 . 2 .", "3 . 4 . 5 . . .", "4 . 3 . 2 . 3 .", "2 . . . 1 . . ."],
        ["5 . . . 4 . 5 .", "1' . . . 5 . . .", "4 . 5 4 3 . 2 .", "3 . 2 . 1 . . ."],
        [('lagu', 'suling', 0.28, 0.25, 1, 1), ('lagu', 'saron', 0.3, -0.1), ('hias', 'gambang', 0.14, -0.45, 0, 1), ('pokok', 'harpa', 0.3, 0.4, -1)],
        [('rendah', (0, 4), 0.34, -0.1), ('tepak', (3, 6), 0.2, 0.2), ('simbal', (2, 6), 0.08, 0.5)],
        tanda=[('genta', 2, 0, 0.22), ('gong_besar', 4, 0, 0.6, 'D2')], bentuk='AABA'),

    # Majapahit, 1293-1527: gamelan pelog yang agung; saron, bonang, kendang, rebab, gong ageng.
    'majapahit': lagu(84, 'D4', PELOG,
        ["1 . 2 . 3 . 2 1", "5 . 6 . 5 . . .", "3 . 5 . 6 . 5 3", "2 . 3 . 1 . . ."],
        ["1' . 7 . 5 . 6 .", "5 . 3 . 5 . . .", "6 . 5 3 2 . 3 5", "3 . 2 . 1 . . ."],
        [('lagu', 'saron', 0.36, -0.1), ('lagu', 'gender', 0.18, 0.1, -1), ('hias', 'bonang', 0.16, 0.45, 1, 1), ('lagu', 'rebab', 0.16, -0.4, 0, 2), ('pokok', 'gender', 0.2, 0.0, -2)],
        [('rendah', (0, 3, 4), 0.42, -0.2), ('tepak', (2, 5, 6, 7), 0.22, 0.2), ('bongo', (1.5, 5.5), 0.12, 0.35, 1), ('bedug', (0,), 0.25, 0.0)],
        isian=[('tepak', (4, 4.5, 5, 5.5, 6, 6.5, 7, 7.5), 0.26, 0.2)],
        tanda=[('gong_besar', 4, 0, 0.75, 'D2'), ('gong_besar', 2, 4, 0.3, 'A2')], bentuk='AABA'),

    # Bali: laras selisir, gangsa berombak dengan kotekan, ceng-ceng, kendang; lincah.
    'bali': lagu(122, 'C#4', SELISIR,
        ["1 . 3 . 2 . 3 .", "4 . . . 3 . . .", "5 . 4 . 3 . 4 .", "2 . . . 1 . . ."],
        ["4 . 5 . 1' . 5 .", "4 . 3 . 4 . . .", "3 . 2 . 3 . 5 .", "4 . 2 . 1 . . ."],
        [('lagu', 'gangsa', 0.34, 0.0), ('jalin', 'gangsa', 0.15, 0.55, 1, 1), ('pokok', 'gender', 0.24, -0.2, -1)],
        [('simbal', (0, 1, 2, 3, 4, 5, 6, 7), 0.045, 0.45, 1), ('simbal', (1.5, 3, 5.5, 7), 0.07, -0.45, 1), ('rendah', (0, 3, 6), 0.34, -0.2), ('tepak', (2, 5, 7, 7.5), 0.2, 0.25), ('klik', (0, 2, 4, 6), 0.08, 0.0)],
        isian=[('rendah', (4, 5, 5.5, 6.5, 7), 0.4, 0.0)],
        tanda=[('gong_besar', 4, 0, 0.6, 'C#2'), ('gong_besar', 2, 4, 0.22, 'G#2')], bentuk='ABABAB'),

    # Selaparang, Lombok: gendang beleq (dua gendang besar bersahutan), suling, reong kecil.
    'selaparang': lagu(104, 'F4', SASAK,
        ["1 . 2 3 . 4 3 .", "2 . 3 . 1 . . .", "4 . 5 4 . 3 4 .", "3 . 2 . 1 . . ."],
        ["5 . . 4 5 . 1' .", "5 . 4 . 3 . . .", "4 3 2 . 3 4 5 .", "4 . 2 . 1 . . ."],
        [('lagu', 'suling', 0.32, 0.2), ('jalin', 'talempong', 0.1, 0.5, 0, 1), ('pokok', 'saron', 0.22, -0.3, -1)],
        [('bedug', (0, 3, 4.5), 0.34, -0.55), ('bedug', (1.5, 6), 0.26, 0.55), ('rendah', (2, 5, 7), 0.28, -0.35), ('tepak', (3.5, 6.5, 7.5), 0.2, 0.35), ('simbal', (2, 6), 0.08, 0.1)],
        isian=[('bedug', (5, 6.5), 0.4, -0.3), ('rendah', (5.5, 6, 7, 7.5), 0.34, 0.3)],
        tanda=[('gong_besar', 4, 0, 0.5, 'F2')], bentuk='AABABA'),

    # Bima, Sumbawa: sarone (seruling buluh) dan genda bersahutan, irama derap kuda.
    'bima': lagu(100, 'G4', DORIA,
        ["1 2 3 . 5 . 3", "4 3 2 . 1 . .", "5 . 6 5 4 . 3", "4 . 2 . 1 . ."],
        ["8 . 7 5 6 . 5", "4 5 6 . 5 . .", "7 . 6 5 4 3 2", "3 . 2 . 1 . ."],
        [('lagu', 'serunai', 0.26, 0.2), ('pokok', 'petik', 0.3, -0.3, -1), ('dengung', 'rebab', 0.12, -0.45, -1, 1)],
        [('rendah', (0, 3), 0.45, -0.3), ('tepak', (2, 5, 6), 0.3, -0.25), ('bongo', (1, 4, 4.5), 0.2, 0.35), ('kayu', (0, 4), 0.1, 0.5, 2)],
        isian=[('tepak', (3.5, 4.5, 5.5, 6.5), 0.3, 0.2)], tanda=[('gong', 4, 0, 0.35)], bar=7, bentuk='AABABA'),

    # Umalulu, Sumba Timur: jungga (kecapi dua dawai) dipetik berulang, gong dan tambur, ketukan kaki.
    'umalulu': lagu(108, 'A3', MAYOR5,
        ["3' . 2' 1' . 5 . .", "6 . 1' . 2' . . .", "3' . 5' 3' . 2' . .", "1' . 6 . 1' . . ."],
        ["5' . . 3' 5' . . .", "6' . 5' 3' . 2' . .", "3' 2' 1' . 6 . 5 .", "6 . 1' . 1' . . ."],
        [('pola', 'petik', 0.4, -0.2, ["1 4 6 4 1 4 6 4", "1 4 6 4 2 4 5 4"]), ('lagu', 'suling_rendah', 0.3, 0.25, -1, 1), ('lagu', 'petik', 0.22, 0.35, -1, 2), ('pola', 'talempong', 0.11, 0.5, ["1' - - 3' - - 4' -", "- - 5' - 3' - - -"])],
        [('rendah', (0, 3, 6), 0.3, -0.1), ('kayu_rendah', (4,), 0.18, 0.2), ('kerincing', (2, 6), 0.14, 0.45, 1)],
        tanda=[('gong', 4, 0, 0.3)], bentuk='AABABA'),

    # Larantuka, Flores Timur (Lamaholot): gong-gendang, seruling bambu, ayunan 6/8.
    'larantuka': lagu(138, 'G4', MAYOR5,
        ["1 . 2 3 . .", "5 . 3 2 . .", "3 . 5 6 . 5", "3 . 2 1 . ."],
        ["6 . 5 1' . .", "6 . 5 3 . .", "5 . 3 2 . 3", "2 . . 1 . ."],
        [('lagu', 'suling', 0.34, 0.2), ('pola', 'talempong', 0.14, -0.4, ["1 - 4 - 3 -", "1 - 4 - 2 -"]), ('pola', 'talempong', 0.11, 0.45, ["- 3 - 4 - 1'", "- 3 - 5 - 3"]), ('pokok', 'petik', 0.22, -0.1, -1, 1)],
        [('rendah', (0,), 0.45, -0.1), ('tepak', (2, 3, 5), 0.24, 0.25), ('kayu', (3,), 0.12, -0.3, 1)],
        tanda=[('gong', 4, 0, 0.4)], bar=6, bentuk='AABABAABBA'),

    # Wehali, Timor (Tetun): likurai (gendang kecil penari perempuan) yang rapat dan gong berjalin.
    'wehali': lagu(116, 'A4', SUS5,
        ["1 . . 2 3 . . .", "4 . 3 2 1 . . .", "3 . . 4 5 . 4 .", "3 . 2 . 1 . . ."],
        ["5 . . . 1' . 5 .", "4 . 5 4 3 . . .", "2 . 3 4 3 . 2 .", "3 . 2 . 1 . . ."],
        [('lagu', 'suling', 0.28, 0.15, 0, 1), ('pola', 'bonang', 0.2, -0.45, ["1 - - 1 - - 4 -"], ), ('pola', 'bonang', 0.14, 0.45, ["- 3 - - 5 - - 3"]), ('pola', 'talempong', 0.08, 0.1, ["- - 4' - - 2' - -"])],
        [('bongo', (0, 0.5, 1.5, 3, 3.5, 4.5, 6, 6.5), 0.2, -0.2), ('ketip', (1, 2.5, 4, 5.5, 7, 7.5), 0.16, 0.3), ('rendah', (0, 4), 0.34, 0.0), ('kerincing', (2, 6), 0.12, 0.5)],
        tanda=[('gong', 4, 0, 0.45)], bentuk='AABABA'),

    # Tanjungpura, Ketapang abad 13-17: sape hulu sungai dan gong pesisir.
    'tanjungpura': lagu(92, 'D4', MAYOR5,
        ["1 . 2 3 . 5 . .", "3 . 2 1 . 2 . .", "5 . 6 5 . 3 . 5", "3 . 2 . 1 . . ."],
        ["6 . . 5 6 . 1' .", "6 . 5 3 . . . .", "2 . 3 5 . 3 2 .", "3 . 2 . 1 . . ."],
        [('lagu', 'sape', 0.38, -0.15), ('pola', 'sape', 0.17, 0.35, ["1, - 4, - 1, - 4, -"]), ('lagu', 'suling_rendah', 0.24, 0.3, 0, 2)],
        [('kayu_rendah', (0, 5), 0.2, -0.2), ('dum', (4,), 0.28, 0.0, 1), ('tak', (6, 7), 0.14, 0.3, 1)],
        tanda=[('gong', 2, 0, 0.3)], bentuk='AABABA'),

    # Negara Dipa, Banjar abad 14: gamelan Banjar (pengaruh Jawa) berlaras slendro, babun, agung.
    'dipa': lagu(90, 'F4', SLENDRO,
        ["3 . 2 . 3 5 . .", "4 . 3 . 2 . . .", "3 . 4 5 . 4 3 .", "2 . 3 2 1 . . ."],
        ["1' . 5 . 4 . 5 .", "3 . 4 . 5 . . .", "4 . 5 4 3 2 . 3", "2 . . . 1 . . ."],
        [('lagu', 'gambang', 0.34, -0.3), ('lagu', 'saron', 0.22, 0.15), ('hias', 'bonang', 0.11, 0.45, 0, 1), ('lagu', 'suling', 0.18, 0.3, 1, 2)],
        [('rendah', (0, 2.5, 4), 0.38, -0.15), ('tepak', (1.5, 3, 5.5, 6, 7), 0.2, 0.25), ('simbal', (4,), 0.07, 0.4)],
        isian=[('tepak', (4, 4.5, 5, 6, 6.5, 7, 7.5), 0.26, 0.2)],
        tanda=[('gong_besar', 4, 0, 0.55, 'F2')], bentuk='AABA'),

    # Kutai, Mahakam abad 4-17: tertua; sape berdengung, kentongan kayu, gong, suling rendah, pelan.
    'kutai': lagu(70, 'E4', MINOR5,
        ["1 . . 3 4 . . .", "5 . 4 3 4 . . .", "3 . . 4 3 . 2 .", "1 . . . . . - -"],
        ["5 . . 1' 5 . . .", "4 . 5 4 3 . . .", "4 . 3 . 1 . 3 .", "1 . . . . . - -"],
        [('lagu', 'sape', 0.36, -0.1), ('dengung', 'sape', 0.2, 0.3, -1), ('lagu', 'suling_rendah', 0.32, 0.25, -1, 1), ('pokok', 'gender', 0.14, -0.4, -1, 2)],
        [('kayu_rendah', (0, 3), 0.22, -0.3), ('kayu', (5,), 0.12, 0.35), ('rendah', (4,), 0.2, 0.0, 2)],
        tanda=[('gong_besar', 2, 0, 0.5, 'E2'), ('genta', 4, 4, 0.14)], bentuk='AABA'),

    # Gowa, Makassar abad 14-20: puik-puik melengking di atas gandrang yang berjalin cepat.
    'gowa': lagu(132, 'D4', DORIA,
        ["5 . . . 6 5 4 .", "5 . . . . . 3 4", "5 . 7 . 6 5 4 3", "4 . . 3 1 . . ."],
        ["8 . . . 7 8 7 .", "5 . . . . . 6 7", "8 7 6 5 6 . 5 4", "3 . . 4 5 . . ."],
        [('lagu', 'puikpuik', 0.24, 0.15), ('pola', 'talempong', 0.08, -0.45, ["1 - - 5 - - 1 -"]), ('dengung', 'rebab', 0.08, -0.2, -1, 2)],
        [('rendah', (0, 1.5, 3, 4, 5.5), 0.45, -0.45), ('tepak', (1, 2, 2.5, 4.5, 6, 6.5, 7.5), 0.28, 0.45), ('bedug', (0, 6), 0.3, 0.0), ('klik', (2, 5, 7), 0.1, 0.1, 1)],
        isian=[('rendah', (5, 6, 6.5, 7), 0.5, -0.3), ('tepak', (5.5, 6, 7, 7.5), 0.34, 0.3)],
        tanda=[('gong', 4, 0, 0.4)], bentuk='AABABA'),

    # Luwu, Bugis: kacapi Bugis dan suling lontara, tenang dan luwes.
    'luwu': lagu(72, 'A4', MINOR,
        ["1 . 2 3 . . 2 .", "4 . 3 2 1 . . .", "5 . . 4 3 . 4 5", "4 . 3 . 1 . . ."],
        ["5 . 6 5 8 . . .", "7 . 6 5 4 . 5 .", "3 . 4 3 2 . 3 4", "2 . . . 1 . . ."],
        [('lagu', 'suling', 0.3, 0.25), ('pola', 'kecapi', 0.34, -0.3, ["1, 5, 1 5, 3, 5, 1 5,", "4, 1 4 1 5, 2 5 2"]), ('lagu', 'kecapi', 0.22, -0.05, -1, 1), ('pokok', 'rebab', 0.12, 0.45, -1, 2)],
        [('rendah', (0,), 0.14, 0.0, 2)],
        tanda=[('gong', 8, 0, 0.22)], bentuk='AABA'),

    # Ternate, Maluku Utara: kesultanan cengkih; tifa, gong, rebab, gambus yang dibawa pedagang Arab.
    'ternate': lagu(96, 'C4', MINOR,
        ["5 . . 6 5 . 3 .", "4 . 3 2 3 . . .", "1' . 7 6 5 . 6 5", "4 . 2 . 1 . . ."],
        ["3 . 5 . 8 . 7 6", "7 . 6 5 6 . . .", "5 6 5 4 3 . 4 .", "3 . 2 . 1 . . ."],
        [('lagu', 'rebab', 0.3, 0.2), ('lagu', 'petik', 0.28, -0.3, -1), ('pokok', 'petik', 0.24, 0.0, -2), ('lagu', 'suling', 0.14, 0.45, 1, 2)],
        [('rendah', (0, 3, 4), 0.4, -0.2), ('tepak', (2, 6), 0.28, 0.2), ('dum', (0,), 0.2, 0.0), ('tak', (5, 7, 7.5), 0.14, 0.4, 1)],
        tanda=[('gong', 4, 0, 0.4), ('triton', 8, 0, 0.14, 'G3')], bentuk='AABABA'),

    # Jailolo, Halmahera: tifa dan seruling bambu untuk tarian, bas bambu, riang.
    'jailolo': lagu(120, 'F4', MAYOR5,
        ["1 3 . 4 . 3 1 .", "2 . 3 . 1 . . .", "4 4 . 5 . 4 3 .", "2 . 1 . 1 . . ."],
        ["6 . 5 6 . 1' . .", "5 . 4 3 . 4 . .", "3 5 . 4 . 3 2 .", "3 . 2 . 1 . . ."],
        [('lagu', 'suling', 0.32, 0.2), ('pola', 'petik', 0.3, -0.35, ["- 1 - 3 - 1 - 3", "- 2 - 4 - 1 - 3"]), ('pola', 'suling_rendah', 0.3, 0.0, ["1, - - 4, 1, - 4, -"]), ('lagu', 'gambang', 0.14, 0.45, 0, 2)],
        [('rendah', (0, 4), 0.42, -0.2), ('tepak', (1.5, 3, 5.5, 7), 0.26, 0.25), ('bongo', (2, 6, 6.5), 0.18, -0.4), ('kerincing', (0, 2, 4, 6), 0.1, 0.45, 1)],
        isian=[('tepak', (4.5, 5, 6, 6.5, 7.5), 0.3, 0.2)], tanda=[('gong', 8, 0, 0.25)], bentuk='AABABA'),

    # Sahulau, Seram: cakalele; tifa berdentam, fu (kulit kerang), kayu, seruling sederhana.
    'sahulau': lagu(108, 'D4', MINOR5,
        ["1 . 1 3 . 1 . .", "4 . 3 . 1 . . .", "3 . 3 4 . 5 . .", "4 . 3 . 1 . . ."],
        ["5 . 5 1' . 5 . .", "4 . 5 . 3 . . .", "1' . 5 4 . 3 . .", "3 . 4 . 1 . . ."],
        [('lagu', 'suling', 0.28, 0.2, 0, 1), ('pola', 'gambang', 0.18, -0.4, ["1 - 1 - 4 - 3 -"]), ('lagu', 'suling_rendah', 0.22, -0.1, -1, 2)],
        [('bedug', (0, 4), 0.45, 0.0), ('rendah', (0, 1.5, 3, 4, 5.5), 0.36, -0.35), ('tepak', (2, 6, 7), 0.3, 0.35), ('kayu', (1, 3.5, 5, 7.5), 0.14, 0.5)],
        isian=[('rendah', (5, 5.5, 6, 6.5, 7, 7.5), 0.45, 0.0)], tanda=[('triton', 4, 0, 0.3, 'D3')], bentuk='AABABA'),

    # Onin, Fakfak: tifa berpegangan, triton, nyanyian bersahutan yang ditirukan suling rendah.
    'onin': lagu(88, 'G4', MINOR5,
        ["5 . . 4 3 . . .", "- - - - - - - -", "4 . . 3 1 . . .", "- - - - - - - -"],
        ["1' . 5 . 4 . . .", "- - - - - - - -", "3 . 4 3 1 . . .", "- - - - - - - -"],
        [('lagu', 'suling_rendah', 0.36, -0.3, -1), ('pola', 'suling', 0.2, 0.4, ["- - - - - - - -", "- - 3 . 4 . 3 1"]), ('pola', 'gambang', 0.12, 0.1, ["1, - - 1, - - 3, -"], )],
        [('rendah', (0, 2, 4, 6), 0.42, -0.1), ('tepak', (3, 7), 0.2, 0.25), ('rendah', (1, 5), 0.16, 0.4, 1), ('kerincing', (0, 2, 4, 6), 0.07, -0.4)],
        tanda=[('triton', 4, 6, 0.26, 'G3')], bentuk='AABABA'),
}

if __name__ == '__main__':
    bs.SUMBER = sys.argv[1]
    for kode in sys.argv[2:] or LAGU:
        rakit(kode, LAGU[kode])
