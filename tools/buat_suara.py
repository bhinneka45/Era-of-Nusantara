#!/usr/bin/env python3
"""Merakit suara game dari rekaman asli berlisensi bebas (lihat ASET.md).

Rekaman mentah tidak disimpan di repositori. Ambil dulu ke satu folder:
  git clone --depth 1 https://github.com/Digitopia/CDM-GAMELAN-SAMPLE-LIBRARY gamelan
  git clone --depth 1 https://github.com/sgossner/VCSL vcsl
  git clone --depth 1 https://github.com/lavenderdotpet/CC0-Public-Domain-Sounds cc0
  git clone --depth 1 https://github.com/DJWoodZ/Animal-Sounds hewan
lalu, dari akar repositori (perlu numpy dan ffmpeg):
  python3 tools/buat_suara.py FOLDER
"""
import functools, glob, os, shutil, subprocess, sys
import numpy as np

KELUAR = 'app/src/main/assets/suara'
R = 44100
SUMBER = sys.argv[1] if len(sys.argv) > 1 else '.'


@functools.lru_cache(maxsize=None)
def baca(jalur):
    """Rekaman sebagai mono float, tanpa hening di awal."""
    cocok = glob.glob(os.path.join(SUMBER, jalur))
    if not cocok:
        raise SystemExit(f'tidak ada: {jalur}')
    mentah = subprocess.run(['ffmpeg', '-v', 'error', '-i', sorted(cocok)[0], '-ac', '1', '-ar', str(R), '-f', 'f32le', '-'],
                            capture_output=True, check=True).stdout
    s = np.frombuffer(mentah, np.float32).astype(float)
    awal = np.argmax(np.abs(s) > 0.02 * np.abs(s).max())
    s = s[max(0, awal - 100):]
    return s / (np.abs(s).max() + 1e-9)


def potong(s, detik, ekor=0.12):
    s = s[:int(R * detik)].copy()
    n = min(len(s), int(R * ekor))
    s[-n:] *= np.linspace(1, 0, n) ** 2
    return s


def geser(s, rasio):
    """Ubah tinggi nada dengan membaca rekaman lebih cepat atau lambat."""
    return np.interp(np.arange(0, len(s) - 1, rasio), np.arange(len(s)), s)


def campur(bagian):
    """bagian = [(detik mulai, sinyal, kuat)]."""
    panjang = max(int(R * m) + len(s) for m, s, _ in bagian)
    hasil = np.zeros(panjang)
    for m, s, k in bagian:
        a = int(R * m)
        hasil[a:a + len(s)] += s * k
    return hasil


def simpan(nama, s, puncak=0.85, mutu=4):
    """s: mono (n,) atau stereo (n, 2)."""
    s = s / (np.abs(s).max() + 1e-9) * puncak
    saluran = 1 if s.ndim == 1 else 2
    subprocess.run(['ffmpeg', '-v', 'error', '-y', '-f', 'f32le', '-ar', str(R), '-ac', str(saluran), '-i', '-',
                    '-c:a', 'libvorbis', '-q:a', str(mutu), '-map_metadata', '-1', '-fflags', '+bitexact',
                    f'{KELUAR}/{nama}.ogg'], input=s.astype('<f4').tobytes(), check=True)


# ---------- sumber ----------
GAMELAN = 'gamelan/Gamelao_CdM/WAV/*/'
VCSL = 'vcsl/'
CC0 = 'cc0/'

def gam(nama):
    return baca(f'{GAMELAN}{nama}.wav')

def impak(nama, i):
    return baca(f'{CC0}kenney_impactsounds/Audio/{nama}_00{i}.ogg')

def kayu_logam(nama):
    return baca(f'{CC0}100-CC0-wood-metal-SFX/{nama}.ogg')

def pukulan_rebana(jenis):
    return baca(f'{VCSL}Membranophones/Struck Membranophones/Frame Drum/{jenis}_Sum.wav')

def marwas(n, keras=2):
    return baca(f'{VCSL}Membranophones/Struck Membranophones/Darbuka/Darbuka_{n}_hit_vl{keras}_rr1.wav')


# ---------- efek ----------
def efek():
    for i in range(3):
        simpan(f'tebang_{i}', potong(campur([(0, baca(f'{CC0}kenney_rpgaudio/Audio/chop.ogg'), 0.8),
                                             (0, impak('impactWood_heavy', i), 0.7)]), 0.45))
        simpan(f'tambang_{i}', potong(campur([(0, impak('impactMining', i), 1.0),
                                              (0.02, baca(f'{CC0}80-CC0-RPG-SFX/item_stone_0{i + 1}.ogg'), 0.25)]), 0.5))
        simpan(f'bangun_{i}', potong(kayu_logam(f'hammer_0{i + 1}'), 0.45))
        simpan(f'petik_{i}', potong(impak('footstep_grass', i), 0.4), 0.6)
        simpan(f'gugur_{i}', potong(campur([(0, baca(f'{CC0}80-CC0-creature-sfx-2/human_0{i + 1}.ogg'), 0.5),
                                            (0.18, impak('impactSoft_heavy', i), 1.0),
                                            (0.18, impak('impactPunch_heavy', i), 0.5)]), 0.9), 0.75)
    for i, hewan in enumerate(('cow-moo', 'chicken-cluck', 'sheep-baa')):
        simpan(f'ternak_{i}', potong(baca(f'hewan/src/sounds/{hewan}.ogg'), 2.0, 0.4), 0.7)
    for i in range(4):
        simpan(f'pukul_{i}', potong(campur([(0, baca(f'{CC0}80-CC0-RPG-SFX/blade_0{i % 3 + 1}.ogg'), 0.55),
                                            (0.03, impak('impactMetal_medium', i), 0.6),
                                            (0.03, impak('impactPunch_medium', i), 0.7)]), 0.55))
    for i in range(2):
        simpan(f'roboh_{i}', potong(campur([(0, baca(f'{CC0}75-cc0-breaking-falling-hit-sfx/bfh1_wood_breaking_0{i + 1}.ogg'), 0.9),
                                            (0.15, baca(f'{CC0}75-cc0-breaking-falling-hit-sfx/bfh1_rock_breaking_0{i + 1}.ogg'), 1.0),
                                            (0.45, baca(f'{CC0}75-cc0-breaking-falling-hit-sfx/bfh1_rock_falling_0{i + 1}.ogg'), 0.7)]), 2.2, 0.6))
    simpan('pilih_0', potong(baca(f'{VCSL}Idiophones/Struck Idiophones/Woodblock/wood_click_mp.wav'), 0.15), 0.4)

    gong = baca(f'{VCSL}Idiophones/Struck Idiophones/Gong 1/gong_mf.wav')
    tak = pukulan_rebana('HDrumS_Hit_v2_rr1')

    def rangkai(nada, jarak, kuat=0.6):
        return [(i * jarak, kelintang(n), kuat) for i, n in enumerate(nada.split())]

    simpan('bangunan_selesai_0', potong(campur(rangkai('A4 D5', 0.18)), 1.8, 0.6), 0.6)
    simpan('unit_jadi_0', potong(campur([(0, potong(tak, 0.4), 0.7)] +
                                        [(0.14 + w, x, v) for w, x, v in rangkai('D5 F5', 0.16)]), 1.2, 0.4), 0.65)
    # kentongan dipukul bertalu-talu
    kentong = lambda: baca(f'{VCSL}Idiophones/Struck Idiophones/Slit Drum/LogDrumHi_MedM_v3_rr1_Sum.wav')
    ketukan = (0, 0.32, 0.6, 0.84, 1.04, 1.22, 1.38, 1.54, 1.7)
    simpan('diserang_0', potong(campur([(w, potong(kentong(), 0.5), 1.0) for w in ketukan]), 2.3, 0.4), 0.95)
    simpan('zaman_0', potong(campur([(0, gong, 1.0)] +
                                    [(0.3 + w, x, v) for w, x, v in rangkai('D4 F4 G4 A4 C5 D5', 0.2, 0.45)]), 5.5, 2.0), 0.9)
    simpan('menang_0', potong(campur(rangkai('D4 F4 G4 A4 C5 D5', 0.19) + rangkai('D5 F5 G5 A5 C5 D5', 0.19, 0.3) +
                                     [(1.2, gong, 1.0), (1.2, kelintang('D5'), 0.5)]), 6.5, 2.5), 0.9)
    simpan('kalah_0', potong(campur(rangkai('A4 G4 F4 D4', 0.6, 0.8) + [(2.5, gong, 1.0)]), 7.0, 3.0), 0.85)


# ---------- musik ----------
def lingkar(bagian, detik):
    """Campur ke stereo sepanjang [detik]; gema di ujung dilipat ke awal supaya ulangannya mulus.

    bagian = [(mulai, sinyal, kuat, letak -1..1)]
    """
    n = int(R * detik)
    hasil = np.zeros((n, 2))
    for mulai, s, kuat, letak in bagian:
        a = int(R * mulai) % n
        kiri, kanan = np.cos((letak + 1) * np.pi / 4), np.sin((letak + 1) * np.pi / 4)
        i = (a + np.arange(len(s))) % n
        hasil[i, 0] += s * kuat * kiri
        hasil[i, 1] += s * kuat * kanan
    # Batasi puncak secara halus supaya keseluruhan terdengar cukup keras.
    hasil /= np.percentile(np.abs(hasil), 99.7)
    return np.tanh(hasil * 0.8)


def midi(nama):
    """'C4' = 60; '#' dan 'b' dikenali."""
    dasar = {'C': 0, 'D': 2, 'E': 4, 'F': 5, 'G': 7, 'A': 9, 'B': 11}[nama[0]]
    geseran = nama[1:-1].count('#') - nama[1:-1].count('b')
    return 12 * (int(nama[-1]) + 1) + dasar + geseran

def alat_bernada(pola):
    """Kumpulan rekaman bernada dari VCSL. Label oktaf berkasnya satu di bawah bunyi aslinya."""
    daftar = {}
    for jalur in glob.glob(os.path.join(SUMBER, pola)):
        label = [p for p in os.path.basename(jalur).split('_') if p[0] in 'ABCDEFG' and p[-1].isdigit()][0]
        daftar.setdefault(midi(label) + 12, os.path.relpath(jalur, SUMBER))
    if not daftar:
        raise SystemExit(f'tidak ada: {pola}')

    def bunyi(nada):
        tuju = midi(nada)
        dekat = min(daftar, key=lambda m: abs(m - tuju))
        jalur = daftar[dekat].replace('[', '[[]')
        return geser(baca(jalur), 2 ** ((tuju - dekat) / 12))
    return bunyi


def zapin_melayu():
    """Irama zapin: petikan (mewakili gambus), suling, rebana, dan marwas; tangga nada bercorak Arab-Melayu."""
    gambus = alat_bernada(f'{VCSL}Chordophones/Composite Chordophones/Strumstick/Finger/*_vl2_rr*.wav')
    suling = alat_bernada(f'{VCSL}Aerophones/Edge-blown Aerophones/Baroque Alto Recorder/SusVib/*.wav')
    k = 0.3  # detik per seperdelapan (100 ketuk per menit)

    # Tiap bar 8 seperdelapan; None = nada sebelumnya masih terdengar.
    A = ['D4 . . Eb4 F#4 . G4 .', 'A4 . . . G4 F#4 Eb4 D4', 'G4 . . A4 Bb4 . A4 G4', 'F#4 . G4 F#4 Eb4 . D4 .',
         'A4 . . Bb4 C5 . Bb4 A4', 'G4 . A4 G4 F#4 . Eb4 .', 'F#4 G4 A4 . G4 F#4 Eb4 F#4', 'D4 . . . D4 . A3 .']
    B = ['D5 . . . C5 . Bb4 .', 'A4 . Bb4 C5 Bb4 A4 G4 .', 'C5 . . . Bb4 . A4 .', 'G4 . A4 Bb4 A4 . . .',
         'D5 . C5 D5 Eb5 . D5 C5', 'Bb4 . C5 Bb4 A4 . G4 .', 'F#4 . A4 . G4 F#4 Eb4 .', 'D4 . . . . . . .']
    bas = ['D3', 'D3', 'G3', 'D3', 'D3', 'G3', 'D3', 'D3']
    bar = A + B + A
    total = len(bar) * 8 * k
    b = []
    acak = np.random.default_rng(3)
    for i, isi in enumerate(bar):
        awal = i * 8 * k
        nada = [None if n == '.' else n for n in isi.split()]
        for j, n in enumerate(nada):
            w = awal + j * k + acak.uniform(-0.008, 0.008)
            if n:
                panjang = 1 + next((x for x in range(len(nada) - j - 1) if nada[j + 1 + x]), len(nada) - j - 1)
                b.append((w, potong(gambus(n), panjang * k + 0.5, 0.45), 0.55, -0.25))
                if panjang >= 3:  # petikan berulang pada nada panjang, ciri gambus
                    for x in range(1, panjang * 2 - 2):
                        b.append((w + x * k / 2 + 0.3 * k, potong(gambus(n), k, 0.2), 0.16, -0.25))
        # petikan rendah penjaga irama
        for j in (0, 3, 4):
            b.append((awal + j * k, potong(gambus(bas[i % 8]), 0.8, 0.4), 0.28, 0.1))
        # suling mengalun di bagian B dan ulangan A
        if i >= 8:
            utama = [n for n in nada if n]
            b.append((awal, potong(suling(utama[0]), 4 * k + 0.2, 0.3), 0.15, 0.45))
            if len(utama) > 2:
                b.append((awal + 4 * k, potong(suling(utama[len(utama) // 2]), 4 * k + 0.2, 0.3), 0.13, 0.45))
        # rebana (dum) dan marwas bersahutan
        for j in (0, 4):
            b.append((awal + j * k, potong(pukulan_rebana('HDrumL_Hit_v3_rr1'), 0.9, 0.4), 0.42, -0.1))
        for j in (2, 3.5, 6, 7):
            b.append((awal + j * k, potong(marwas(1), 0.4, 0.2), 0.2, 0.4))
        b.append((awal + 6 * k, potong(pukulan_rebana('HDrumS_Hit_v2_rr1'), 0.5, 0.3), 0.22, -0.45))
        if i % 8 == 7:  # isian penutup kalimat
            for j in (4, 4.5, 5, 6, 6.5, 7, 7.25, 7.5):
                b.append((awal + j * k, potong(marwas(2), 0.35, 0.2), 0.24, 0.35))
    simpan('musik_melayu', lingkar(b, total), 0.9)


def kelintang(nada):
    """Gong kecil berpencu dari rekaman bonang, disetel ulang ke nada diatonis."""
    hz = {571: 'BPPL1', 619: 'BPPL2', 677: 'BPPL3', 791: 'BPPL4', 842: 'BPPL5', 905: 'BPPL6', 988: 'BPPL7',
          284: 'BBPL1', 339: 'BBPL3', 396: 'BBPL4', 422: 'BBPL5', 451: 'BBPL6', 492: 'BBPL7'}
    tuju = 440 * 2 ** ((midi(nada) - 69) / 12)
    dekat = min(hz, key=lambda f: abs(np.log(f / tuju)))
    return geser(gam(f'BONANG/{hz[dekat]}'), tuju / dekat)


def senandung_sriwijaya():
    """Senandung Melayu Sumatera yang lambat: suling, kelintang, gendang, dan gong; tangga nada minor."""
    suling = alat_bernada(f'{VCSL}Aerophones/Edge-blown Aerophones/Baroque Tenor Recorder/SusVib/*.wav')
    gong = baca(f'{VCSL}Idiophones/Struck Idiophones/Gong 1/gong_mf.wav')
    k = 0.45  # detik per seperdelapan (sekitar 67 ketuk per menit)

    # Tiap bar 8 seperdelapan; None = nada sebelumnya masih terdengar.
    A = ['A4 . . . D5 . C5 A4', 'Bb4 . A4 G4 A4 . . .', 'G4 . A4 Bb4 C5 . Bb4 A4', 'G4 . F4 E4 D4 . . .',
         'D4 . F4 G4 A4 . . C5', 'D5 . . E5 D5 C5 A4 .', 'Bb4 . A4 G4 F4 . G4 E4', 'D4 . . . . . . .']
    B = ['F5 . . . E5 . D5 .', 'C5 . D5 E5 D5 . . .', 'D5 . C5 A4 Bb4 . C5 .', 'A4 . . . . . G4 A4',
         'Bb4 . D5 . C5 . Bb4 A4', 'G4 . A4 Bb4 A4 . F4 .', 'G4 . F4 E4 F4 G4 E4 .', 'D4 . . . . . . .']
    akar = ['D4', 'G4', 'C4', 'D4', 'D4', 'A4', 'G4', 'D4']  # dasar harmoni tiap bar
    pola = {'D4': 'D5 A4 F4 A4', 'G4': 'D5 Bb4 G4 Bb4', 'C4': 'C5 G4 E4 G4', 'A4': 'C5 A4 E4 A4'}
    bar = A + B
    total = len(bar) * 8 * k
    b = []
    acak = np.random.default_rng(7)
    for i, isi in enumerate(bar):
        awal = i * 8 * k
        nada = [None if n == '.' else n for n in isi.split()]
        for j, n in enumerate(nada):
            if n:
                panjang = 1 + next((x for x in range(len(nada) - j - 1) if nada[j + 1 + x]), len(nada) - j - 1)
                b.append((awal + j * k + acak.uniform(-0.01, 0.01), potong(suling(n), panjang * k + 0.15, 0.3), 0.42, 0.1))
        # kelintang mengalun bersahutan di bawah suling
        for j, n in enumerate(pola[akar[i % 8]].split() * 2):
            keras = 0.17 if j % 2 == 0 else 0.11
            b.append((awal + j * k + acak.uniform(-0.01, 0.01), potong(kelintang(n), 1.1, 0.7), keras, -0.45 if j % 4 < 2 else 0.45))
        # gendang panjang: irama senandung yang tenang
        for j, jenis, keras in ((0, 'HDrumL', 0.4), (3, 'HDrumS', 0.18), (4, 'HDrumL', 0.26), (6, 'HDrumS', 0.2), (7, 'HDrumS', 0.14)):
            versi = 'v3' if jenis == 'HDrumL' else 'v2'
            b.append((awal + j * k, potong(pukulan_rebana(f'{jenis}_Hit_{versi}_rr1'), 0.8, 0.4), keras, -0.15))
        if i % 4 == 0:
            b.append((awal, potong(gong, 7.0, 3.5), 0.55 if i % 8 == 0 else 0.32, 0))
    simpan('musik_sriwijaya', lingkar(b, total), 0.9)


if __name__ == '__main__':
    os.makedirs(KELUAR, exist_ok=True)
    efek()
    senandung_sriwijaya()
    zapin_melayu()
    shutil.copy(os.path.join(SUMBER, 'gamelan/LICENSE'), f'{KELUAR}/LISENSI-gamelan.txt')
