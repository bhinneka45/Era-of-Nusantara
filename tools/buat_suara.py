#!/usr/bin/env python3
"""Merakit suara game dari rekaman asli berlisensi bebas (lihat ASET.md).

Rekaman mentah tidak disimpan di repositori. Ambil dulu ke satu folder:
  git clone --depth 1 https://github.com/sgossner/VCSL vcsl
  git clone --depth 1 https://github.com/lavenderdotpet/CC0-Public-Domain-Sounds cc0
  git clone --depth 1 https://github.com/DJWoodZ/Animal-Sounds hewan
  git clone --depth 1 https://github.com/karolpiczak/ESC-50 esc   (hanya klip berlisensi CC0)
lalu, dari akar repositori (perlu numpy dan ffmpeg):
  python3 tools/buat_suara.py FOLDER
Bunyi panah, kentongan, dan laut dibuat sendiri tanpa rekaman: python3 tools/buat_suara.py panah (atau kentongan, laut)
"""
import functools, glob, os, subprocess, sys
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
VCSL = 'vcsl/'
CC0 = 'cc0/'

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
    # Kerbau: belum ada rekaman asli yang bisa diambil, jadi lenguhan sapi diturunkan nadanya (lebih berat dan panjang).
    lenguh = baca('hewan/src/sounds/cow-moo.ogg')
    for i, rasio in enumerate((0.72, 0.66, 0.79)):
        simpan(f'ternak_{i}', potong(geser(lenguh, rasio), 2.6, 0.5), 0.7)
    # Kokok ayam jantan penanda pagi.
    simpan('kokok_0', potong(baca('esc/audio/4-164859-A-1.wav'), 2.4, 0.4), 0.8)
    # Untuk kandang ayam dan domba (tahap 10).
    for nama, hewan in (('ayam', 'chicken-cluck'), ('domba', 'sheep-baa')):
        simpan(f'ternak_{nama}_0', potong(baca(f'hewan/src/sounds/{hewan}.ogg'), 2.0, 0.4), 0.7)
    for i in range(4):
        simpan(f'pukul_{i}', potong(campur([(0, baca(f'{CC0}80-CC0-RPG-SFX/blade_0{i % 3 + 1}.ogg'), 0.55),
                                            (0.03, impak('impactMetal_medium', i), 0.6),
                                            (0.03, impak('impactPunch_medium', i), 0.7)]), 0.55))
    for i in range(2):
        simpan(f'roboh_{i}', potong(campur([(0, baca(f'{CC0}75-cc0-breaking-falling-hit-sfx/bfh1_wood_breaking_0{i + 1}.ogg'), 0.9),
                                            (0.15, baca(f'{CC0}75-cc0-breaking-falling-hit-sfx/bfh1_rock_breaking_0{i + 1}.ogg'), 1.0),
                                            (0.45, baca(f'{CC0}75-cc0-breaking-falling-hit-sfx/bfh1_rock_falling_0{i + 1}.ogg'), 0.7)]), 2.2, 0.6))
    simpan('pilih_0', potong(baca(f'{VCSL}Idiophones/Struck Idiophones/Woodblock/wood_click_mp.wav'), 0.15), 0.4)


def panah():
    """Tali busur dilepas lalu desir anak panah: senar petik buatan (Karplus-Strong) dan derau yang meluncur turun."""
    for i, nada in enumerate((150, 135, 168)):
        acak = np.random.default_rng(40 + i)
        n = int(R / nada)
        tali = np.convolve(acak.uniform(-1, 1, n), np.ones(6) / 6, 'same')
        petik = np.zeros(int(R * 0.22))
        for j in range(len(petik)):
            petik[j] = tali[j % n]
            tali[j % n] = 0.488 * (tali[j % n] + tali[(j + 1) % n])
        petik *= np.exp(-np.arange(len(petik)) / R * 22)
        t = np.arange(int(R * 0.3)) / R
        desir, y1, y2 = acak.normal(0, 1, len(t)), 0.0, 0.0
        for j, f in enumerate(2600 * np.exp(-t * 4) + 500):      # resonansi yang turun mengikuti anak panah menjauh
            y0 = desir[j] * 0.1 + 2 * 0.94 * np.cos(2 * np.pi * f / R) * y1 - 0.94 ** 2 * y2
            y1, y2, desir[j] = y0, y1, y0
        desir *= np.sin(np.pi * np.clip(t / 0.3, 0, 1)) ** 0.7 * np.exp(-t * 7)
        desir /= np.abs(desir).max()
        simpan(f'panah_{i}', potong(campur([(0, petik / np.abs(petik).max(), 0.8), (0.015, desir, 0.55)]), 0.32), 0.6)


def kentongan():
    """Kentongan bambu buatan: rongga berdengung pendek ditambah ketukan pemukul kayu.

    Titir (beruntun, makin rapat) = berlindung; tiga ketukan jarang = aman.
    """
    acak = np.random.default_rng(60)
    def ketuk(nada, keras):
        t = np.arange(int(R * 0.3)) / R
        s = np.zeros(len(t))
        # Ragam getar tabung bercelah: nada rongga, lalu dinding bambunya yang cepat padam.
        for kali, kuat, padam in ((1, 1, 19), (1.52, 0.5, 30), (2.74, 0.34, 46), (4.1, 0.2, 70), (6.3, 0.1, 110)):
            f = nada * kali * acak.uniform(0.994, 1.006)
            s += kuat * np.sin(2 * np.pi * f * t * (1 + 0.012 * np.exp(-t * 60))) * np.exp(-t * padam)
        sentuh = np.convolve(acak.normal(0, 1, len(t)), np.ones(5) / 5, 'same') * np.exp(-t * 420)
        s = s + 0.9 * sentuh / np.abs(sentuh).max()
        s[:24] *= np.linspace(0, 1, 24)
        return s / np.abs(s).max() * keras
    titir, mulai, jeda = [], 0.0, 0.2
    for i in range(13):
        titir.append((mulai, ketuk(392 if i % 2 else 430, acak.uniform(0.8, 1.0)), 0.55 + 0.035 * i))
        mulai += jeda
        jeda = max(0.085, jeda * 0.87)
    simpan('kentongan_0', potong(campur(titir), mulai + 0.3), 0.8)
    simpan('kentongan_aman_0', potong(campur([(i * 0.34, ketuk(430 if i < 2 else 392, 1.0), 0.9) for i in range(3)]), 1.05), 0.75)
    # Tanda Jagabaya: tiap macam lawan berbeda irama dan besar bambunya.
    # Penyusup: tiga ketukan cepat, diulang tiga kali.
    penyusup = [(k * 0.52 + i * 0.09, ketuk(494, 1.0), 0.9) for k in range(3) for i in range(3)]
    simpan('kentongan_penyusup_0', potong(campur(penyusup), 1.75), 0.8)
    # Telik: bambu kecil bernada tinggi, sepasang-sepasang.
    telik = [(k * 0.55 + i * 0.16, ketuk(660 if i == 0 else 590, 1.0), 0.8) for k in range(3) for i in range(2)]
    simpan('kentongan_telik_0', potong(campur(telik), 1.65), 0.65)
    # Pasukan musuh: dua kentongan besar bersahutan, berat dan terus-menerus.
    musuh = [(i * 0.2, ketuk(215 if i % 2 == 0 else 262, 1.0), 1.0 if i % 2 == 0 else 0.8) for i in range(10)]
    simpan('kentongan_musuh_0', potong(campur(musuh), 2.3), 0.9)


def laut():
    """Cetbang, jala yang ditebar, dan kapal karam: derau yang disaring dan nada rendah, tanpa rekaman."""
    acak = np.random.default_rng(80)
    def pita(detik, bawah, atas):
        """Derau di antara dua frekuensi, bertepi halus."""
        n = int(R * detik)
        f = np.fft.rfftfreq(n, 1 / R)
        bentuk = 1 / (1 + (bawah / np.maximum(f, 1)) ** 6) / (1 + (f / atas) ** 6)
        s = np.fft.irfft(np.fft.rfft(acak.normal(0, 1, n)) * bentuk, n)
        return s / np.abs(s).max()
    def waktu(detik):
        return np.arange(int(R * detik)) / R
    def tetes(nada, detik=0.09):
        """Gelembung pecah: nada pendek yang meluncur naik."""
        t = waktu(detik)
        return np.sin(2 * np.pi * nada * (t + 3.2 * t * t)) * np.exp(-t * 42) * np.clip(t / 0.004, 0, 1)
    def cebur(detik, terang):
        """Air tersibak: hempasan terang yang cepat reda di atas gemuruh air yang lebih lama."""
        t = waktu(detik)
        naik = np.clip(t / 0.03, 0, 1)
        return pita(detik, 900, terang) * naik * np.exp(-t * 9) * 0.8 + pita(detik, 220, 1100) * naik * np.exp(-t * 4.5) * 0.7
    def derak(nada):
        """Kayu patah: beberapa letupan rapat berdengung kayu."""
        s = []
        for i in range(5):
            t = waktu(0.12)
            f = nada * acak.uniform(0.8, 1.3)
            letup = np.sin(2 * np.pi * f * t) * np.exp(-t * 55) + pita(0.12, 500, 4200) * np.exp(-t * 90)
            s.append((i * acak.uniform(0.02, 0.06), letup, acak.uniform(0.5, 1.0)))
        return campur(s)

    for i, nada in enumerate((74, 66, 82)):
        t = waktu(1.5)
        # Dentum: nada rendah yang meluncur turun, hentakan mesiu, lalu gema yang menggelinding di atas air.
        dentum = np.sin(2 * np.pi * nada * (0.55 * t + 0.09 * (1 - np.exp(-t * 16)))) * np.exp(-t * 6.5)
        letus = pita(1.5, 120, 4200) * np.exp(-t * 30)
        gema = pita(1.5, 50, 420) * np.exp(-t * 3.4) * np.clip(t / 0.05, 0, 1)
        # Pengeras suara HP lemah di nada rendah, jadi dentumnya dibantu nada tengah.
        badan = pita(1.5, 190, 1500) * np.exp(-t * 11) + 0.5 * np.sin(2 * np.pi * nada * 2.9 * t) * np.exp(-t * 15)
        s = np.tanh(1.7 * (dentum * 0.55 + letus * 1.0 + badan * 1.25 + gema * 0.4))
        simpan(f'cetbang_{i}', potong(s, 1.4, 0.6), 0.9)
    for i in range(3):
        b = [(0, pita(0.25, 700, 5200) * np.sin(np.pi * waktu(0.25) / 0.25) ** 2, 0.22), (0.2, cebur(0.8, 5200), 0.8)]
        b += [(0.3 + acak.uniform(0, 0.6), tetes(acak.uniform(500, 1300)), acak.uniform(0.08, 0.2)) for _ in range(9)]
        simpan(f'jaring_{i}', potong(campur(b), 1.1, 0.4), 0.55)
    for i in range(2):
        b = [(0, derak(210 + 40 * i), 0.7), (0.32, derak(160), 0.8), (0.75, derak(250), 0.45), (0.35, cebur(1.8, 3600), 0.9), (1.0, cebur(1.5, 2400), 0.55)]
        b += [(0.9 + acak.uniform(0, 1.5), tetes(acak.uniform(160, 520), 0.14), acak.uniform(0.15, 0.4)) for _ in range(22)]
        simpan(f'karam_{i}', potong(campur(b), 2.7, 0.8), 0.85)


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


def terukur(pola):
    """Alat bernada yang nadanya diukur dari rekaman, bukan dari label berkas."""
    rekaman = {}
    for p in sorted(glob.glob(os.path.join(SUMBER, pola))):
        d = baca(os.path.relpath(p, SUMBER))
        y = d[int(R * 0.1):][:32768]; y = y * np.hanning(len(y))
        m = np.abs(np.fft.rfft(y, 1 << 18)); f = np.fft.rfftfreq(1 << 18, 1 / R)
        kuat = np.where((m > 0.25 * m.max()) & (f > 60))[0]; i = kuat[0]
        rekaman[f[i + np.argmax(m[i:i + 120])]] = d
    def bunyi(n):
        t = 440 * 2 ** ((midi(n) - 69) / 12)
        d = min(rekaman, key=lambda f: abs(np.log(f / t)))
        return geser(rekaman[d], t / d)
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


def melayu_sriwijaya():
    """Irama inang satu keluarga dengan zapin Melayu, ditambah harpa, rebab (psalteri gesek), genta, dan simbal."""
    gambus = alat_bernada(f'{VCSL}Chordophones/Composite Chordophones/Strumstick/Finger/*_vl2_rr*.wav')
    suling = alat_bernada(f'{VCSL}Aerophones/Edge-blown Aerophones/Baroque Alto Recorder/SusVib/*.wav')
    gong = baca(f'{VCSL}Idiophones/Struck Idiophones/Gong 1/gong_mf.wav')
    harpa = terukur(f'{VCSL}Chordophones/Composite Chordophones/Folk Harp/EWHarp_Normal_[A-G]*[345]_v2_RR1.wav')
    rebab = terukur(f'{VCSL}Chordophones/Zithers/Psaltery, Bowed and Plucked/LongBow/*.wav')
    genta = baca(f'{VCSL}Idiophones/Struck Idiophones/Hand Bells, Nepalese/HB_1.wav')
    simbal = baca(f'{VCSL}Idiophones/Struck Idiophones/Finger Cymbals/Fing_Cymb.wav')
    k = 0.28  # detik per seperdelapan (sekitar 107 ketuk per menit, irama inang)

    # Satu keluarga dengan zapin Melayu (alatnya sama), tetapi lagu, tangga nada (A minor), dan iramanya lain.
    # Suling membawa lagu; gambus mengiringi. '.' = nada sebelumnya ditahan.
    A = ['E5 . . D5 C5 . B4 C5', 'A4 . . . B4 C5 D5 .', 'E5 . F5 E5 D5 . C5 .', 'B4 . . . . . E4 .',
         'A4 . C5 . E5 . D5 C5', 'D5 . . E5 F5 E5 D5 .', 'C5 . B4 A4 G#4 . B4 .', 'A4 . . . . . . .']
    B = ['A5 . . G5 E5 . . .', 'F5 . E5 D5 E5 . . .', 'D5 . E5 F5 E5 D5 C5 D5', 'E5 . . . . . . .',
         'G5 . . F5 E5 . D5 .', 'C5 . D5 E5 D5 . C5 B4', 'C5 . A4 . B4 C5 B4 G#4', 'A4 . . . . . . .']
    akorA = ['Am', 'Am', 'Dm', 'E', 'Am', 'Dm', 'E', 'Am']
    akorB = ['Am', 'Dm', 'Dm', 'E', 'C', 'Am', 'E', 'Am']
    akor = {'Am': ('A3', 'E4', 'A4'), 'Dm': ('D3', 'A3', 'D4'), 'E': ('E3', 'B3', 'E4'), 'C': ('C3', 'G3', 'C4')}

    bagian = [(A, akorA, 'gambus'), (A, akorA, 'suling'), (B, akorB, 'suling'), (A, akorA, 'bersama')]
    total = 32 * 8 * k
    x = []
    acak = np.random.default_rng(9)

    def tambah(w, s, kuat, letak=0.0):
        x.append((w + acak.uniform(-0.007, 0.007), s, kuat, letak))

    def melodi(isi, awal, cara):
        nada = [None if n == '.' else n for n in isi.split()]
        for j, n in enumerate(nada):
            if not n: continue
            p = 1 + next((i for i in range(len(nada) - j - 1) if nada[j + 1 + i]), len(nada) - j - 1)
            w = awal + j * k
            if cara in ('suling', 'bersama'):
                tambah(w, potong(suling(n), p * k + 0.06, 0.12), 0.36, 0.25)
            if cara in ('gambus', 'bersama'):
                rendah = n[:-1] + str(int(n[-1]) - 1)
                tambah(w, potong(gambus(rendah), p * k + 0.45, 0.4), 0.55 if cara == 'gambus' else 0.35, -0.25)
                if p >= 3:
                    for y in range(1, p * 2 - 2):
                        tambah(w + y * k / 2 + 0.3 * k, potong(gambus(rendah), k, 0.2), 0.15, -0.25)

    rebana = lambda j: potong(pukulan_rebana(j), 0.7, 0.35)
    bar = 0
    for isi, ak, cara in bagian:
        for i, baris in enumerate(isi):
            awal = bar * 8 * k
            bas, lima, atas = akor[ak[i]]
            melodi(baris, awal, cara)
            # harpa: petikan berurai naik, lebih terdengar di pembuka
            for j, n in enumerate((atas, lima, atas, bas)):
                n = n[:-1] + str(int(n[-1]) + 1)
                tambah(awal + (2 * j + 1) * k, potong(harpa(n), 1.4, 0.8), 0.2 if bar >= 8 else 0.34, -0.5)
            # rebab: gesekan panjang menopang lagu pada dua bagian terakhir
            if bar >= 16:
                panjang = [n for n in baris.split() if n != '.']
                for w, n in ((0, panjang[0]), (4, panjang[len(panjang) // 2])):
                    n = n[:-1] + str(min(int(n[-1]), 4))
                    tambah(awal + w * k, potong(rebab(n), 4 * k + 0.2, 0.25), 0.17, 0.5)
            for j in (2, 6):
                tambah(awal + j * k, potong(simbal, 0.5, 0.35), 0.07, 0.5)
            if i % 4 == 0:  # genta candi menandai awal kalimat
                tambah(awal + 0.01, potong(genta, 2.5, 1.5), 0.2, -0.3)
            for j, n in ((0, bas), (2, lima), (3, atas), (4, bas), (6, lima), (7, atas)):
                tambah(awal + j * k, potong(gambus(n), 0.6, 0.35), 0.24, 0.1)
            # irama inang: dum ... tak . dum dum . tak
            for j in (0, 4, 5):
                tambah(awal + j * k, rebana('HDrumL_Hit_v3_rr1'), 0.42 if j < 5 else 0.28, -0.1)
            for j in (2, 7):
                tambah(awal + j * k, rebana('HDrumS_Hit_v2_rr1'), 0.28, -0.4)
            for j in (1, 3, 3.5, 6):
                tambah(awal + j * k, potong(marwas(1), 0.4, 0.2), 0.14, 0.4)
            if i % 8 == 7:
                for j in (4, 4.5, 5.5, 6, 6.5, 7, 7.5):
                    tambah(awal + j * k, potong(marwas(2), 0.35, 0.2), 0.22, 0.35)
            if i == 0:
                tambah(awal + 0.01, potong(gong, 6, 3), 0.4)
            bar += 1

    simpan('musik_sriwijaya', lingkar(x, total), 0.9, 5)


# ---------- tanda bunyi tiap kerajaan ----------
def rangkai(alat, nada, jarak, panjang=1.0, kuat=0.6, mulai=0.0):
    return [(mulai + i * jarak, potong(alat(n), panjang, panjang * 0.5), kuat) for i, n in enumerate(nada.split())]

def rebana(jenis, detik=0.6):
    return potong(pukulan_rebana('HDrumL_Hit_v3_rr1' if jenis == 'dum' else 'HDrumS_Hit_v2_rr1'), detik, detik * 0.5)

def tanda(nama, kerajaan, bagian, detik, ekor, puncak):
    simpan(f'{nama}_{kerajaan}_0', potong(campur(bagian), detik, ekor), puncak)


def tanda_sriwijaya():
    """Alat yang sama dengan musiknya: harpa, genta, rebab, suling, rebana, gong; tangga nada A minor."""
    harpa = terukur(f'{VCSL}Chordophones/Composite Chordophones/Folk Harp/EWHarp_Normal_[A-G]*[345]_v2_RR1.wav')
    rebab = terukur(f'{VCSL}Chordophones/Zithers/Psaltery, Bowed and Plucked/LongBow/*.wav')
    suling = alat_bernada(f'{VCSL}Aerophones/Edge-blown Aerophones/Baroque Alto Recorder/SusVib/*.wav')
    gong = baca(f'{VCSL}Idiophones/Struck Idiophones/Gong 1/gong_mf.wav')
    genta = baca(f'{VCSL}Idiophones/Struck Idiophones/Hand Bells, Nepalese/HB_1.wav')
    k = 'sriwijaya'

    tanda('bangunan_selesai', k, rangkai(harpa, 'A4 C5 E5 A5', 0.13) + [(0.52, genta, 0.35)], 1.8, 0.7, 0.65)
    tanda('unit_jadi', k, [(0, rebana('tak', 0.3), 0.6)] + rangkai(harpa, 'E5 A5', 0.12, 0.8, mulai=0.12), 1.1, 0.4, 0.65)
    tanda('diserang', k, [(w, potong(gong, 0.5, 0.25), 0.9) for w in (0, 0.42, 0.84)] +
          [(1.2 + i * 0.11, rebana('tak' if i % 3 else 'dum', 0.35), 0.5 + 0.06 * i) for i in range(8)], 2.4, 0.3, 0.95)
    tanda('zaman', k, [(0, gong, 1.0), (1.0, genta, 0.3)] +
          rangkai(harpa, 'A3 C4 E4 A4 C5 E5 A5', 0.12, 2.0, 0.5, 0.25) +
          rangkai(rebab, 'E4 A4', 1.3, 1.6, 0.35, 1.2), 5.5, 2.0, 0.9)
    tanda('menang', k, rangkai(suling, 'A4 C5 D5 E5 D5 E5', 0.2, 0.4, 0.45) +
          [(1.2, potong(suling('A5'), 2.6, 1.0), 0.45), (1.2, gong, 0.9), (1.2, genta, 0.35)] +
          rangkai(harpa, 'A3 E4 A4 C5 E5 A5', 0.09, 2.5, 0.5, 1.2) +
          [(i * 0.2, rebana('dum' if i % 2 == 0 else 'tak'), 0.35) for i in range(7)], 6.0, 2.2, 0.9)
    tanda('kalah', k, rangkai(rebab, 'E4 D4 C4 B3', 0.75, 0.95, 0.8) +
          [(3.0, potong(rebab('A3'), 2.8, 1.5), 0.8), (3.0, gong, 0.8)], 6.5, 2.5, 0.85)


def tanda_melayu():
    """Alat yang sama dengan zapin: gambus, suling, rebana, marwas; tangga nada bercorak Arab-Melayu."""
    gambus = alat_bernada(f'{VCSL}Chordophones/Composite Chordophones/Strumstick/Finger/*_vl2_rr*.wav')
    suling = alat_bernada(f'{VCSL}Aerophones/Edge-blown Aerophones/Baroque Alto Recorder/SusVib/*.wav')
    kentong = baca(f'{VCSL}Idiophones/Struck Idiophones/Slit Drum/LogDrumHi_MedM_v3_rr1_Sum.wav')
    tar = lambda i, d=0.35: potong(marwas(i), d, d * 0.5)
    k = 'melayu'

    tanda('bangunan_selesai', k, rangkai(gambus, 'D4 F#4 A4 D5', 0.14, 0.9) +
          [(0.56, rebana('dum'), 0.5)], 1.6, 0.6, 0.65)
    tanda('unit_jadi', k, [(i * 0.09, tar(1, 0.25), 0.5) for i in range(3)] +
          rangkai(gambus, 'A4 D5', 0.11, 0.7, mulai=0.3), 1.1, 0.4, 0.65)
    tanda('diserang', k, [(w, potong(kentong, 0.5, 0.12), 1.0) for w in (0, 0.32, 0.6, 0.84, 1.04, 1.22, 1.38, 1.54, 1.7)],
          2.3, 0.4, 0.95)
    tanda('zaman', k, [(i * 0.13, rebana('dum' if i % 4 == 0 else 'tak'), 0.25 + 0.06 * i) for i in range(10)] +
          rangkai(gambus, 'D3 A3 D4 F#4 A4 D5', 0.15, 1.6, 0.6, 1.35) +
          [(2.3, potong(suling('D5'), 2.4, 1.2), 0.45), (2.3, rebana('dum', 0.9), 0.7)], 5.0, 1.5, 0.9)
    tanda('menang', k, rangkai(gambus, 'D4 Eb4 F#4 G4 A4 Bb4 A4 D5', 0.16, 0.5, 0.6) +
          rangkai(suling, 'A4 Bb4 C5 D5', 0.32, 0.45, 0.35) +
          [(1.28, potong(suling('D5'), 2.6, 1.0), 0.45)] + rangkai(gambus, 'D3 A3 D4 F#4 A4 D5', 0.04, 2.2, 0.4, 1.28) +
          [(i * 0.16, tar(1 + (i % 4 == 0)), 0.3) for i in range(16)] + [(2.56, rebana('dum', 0.9), 0.8)], 5.5, 1.8, 0.9)
    tanda('kalah', k, rangkai(suling, 'A4 G4 F#4 Eb4', 0.7, 0.9, 0.7) +
          [(2.8, potong(suling('D4'), 2.8, 1.5), 0.7), (2.8, rebana('dum', 1.2), 0.6)] +
          rangkai(gambus, 'D3', 0.1, 2.5, 0.4, 2.8), 6.0, 2.0, 0.85)


if __name__ == '__main__':
    os.makedirs(KELUAR, exist_ok=True)
    if SUMBER in ('panah', 'kentongan', 'laut'):
        globals()[SUMBER]()
        raise SystemExit
    panah()
    kentongan()
    laut()
    efek()
    tanda_sriwijaya()
    tanda_melayu()
    melayu_sriwijaya()
    zapin_melayu()
