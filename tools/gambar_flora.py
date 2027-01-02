#!/usr/bin/env python3
"""Sprite pohon, tanaman pangan, dan hiasan tanah (model di rancang_flora.py), dipangkas setepat isinya.

    python3 tools/gambar_flora.py
"""
import os, sys
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
import rancang_flora as r

KELUAR = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'app', 'src', 'main', 'assets', 'gambar')
# nama berkas: (model, pembesaran, banyak ragam)
DAFTAR = {
    'kelapa': (r.kelapa, 1.55, 2), 'lontar': (r.lontar, 1.4, 2), 'aren': (r.aren, 1.35, 2),
    'nipah': (r.nipah, 1.35, 2), 'bakau': (r.bakau, 1.35, 2), 'ketapang': (r.ketapang, 1.3, 2),
    'beringin': (r.beringin, 1.4, 2), 'jati': (r.jati, 1.35, 2), 'meranti': (r.meranti, 1.3, 2),
    'randu': (r.randu, 1.3, 2), 'bambu': (r.bambu, 1.25, 2), 'pakis': (r.pakis, 1.35, 2),
    'pinus': (r.pinus, 1.35, 2),
    'pisang': (r.pisang_buah, 1.45, 1), 'sukun': (r.sukun, 1.25, 1), 'nangka': (r.nangka, 1.25, 1),
    'durian': (r.durian_buah, 1.3, 1), 'mangga': (r.mangga, 1.25, 1), 'rambutan': (r.rambutan, 1.25, 1),
    'sagu': (r.sagu, 1.25, 1), 'talas': (r.talas, 1.15, 1), 'uwi': (r.uwi, 1.1, 1),
    'gembili': (r.gembili, 1.15, 1), 'suweg': (r.suweg, 1.15, 1),
}

# Hiasan tanah: nama: (model, pembesaran, banyak ragam). Digambar menyatu dengan tanah.
HIJAUAN = {
    'pendek': (r.pendek, 0.65, 3), 'alang': (r.alang, 0.75, 2), 'teki': (r.teki, 0.8, 2),
    'gelagah': (r.gelagah, 0.75, 2), 'purun': (r.purun, 0.75, 2), 'kering': (r.kering, 0.75, 3),
    'sepatu': (r.sepatu, 0.9, 1), 'melati': (r.melati, 0.9, 1), 'harendong': (r.harendong, 0.9, 1),
    'tembelekan': (r.tahiayam, 0.9, 1), 'soka': (r.soka, 0.9, 1), 'kamboja': (r.kamboja, 0.8, 1),
    'pandan': (r.pandan, 0.85, 1), 'keladi': (r.keladi, 0.85, 1), 'suplir': (r.suplir, 0.85, 1),
    'puring': (r.puring, 0.8, 1), 'hanjuang': (r.hanjuang, 0.8, 1), 'rimba': (r.semak_rimba, 0.8, 1),
}

def simpan(jangkar, berkas, model, besar, benih, bayang):
    im = r.gambar(lambda a: model(a).skala(besar, besar), benih, 360, 420, 180, 370, bayang)
    kotak = im.getchannel('A').point(lambda v: 255 if v > 8 else 0).getbbox()
    assert kotak[0] > 0 and kotak[1] > 0 and kotak[2] < im.width and kotak[3] < im.height, (berkas, kotak)
    im = im.crop(kotak)
    im.save(f'{KELUAR}/{berkas}.webp', quality=90, method=4)
    jangkar.append(f'{berkas} {360 - kotak[0]} {740 - kotak[1]} {im.width} {im.height}')

def main():
    jangkar = []
    for benih, (nama, (model, besar, ragam)) in enumerate(DAFTAR.items()):
        for i in range(ragam):
            bayang = 0.8 if nama not in ('talas', 'uwi', 'gembili', 'suweg') else 0.6
            simpan(jangkar, f'flora_{nama}_{i}', model, besar, 11 + benih + 37 * i, bayang)
    for benih, (nama, (model, besar, ragam)) in enumerate(HIJAUAN.items()):
        for i in range(ragam):
            bayang = 0 if nama in ('pendek', 'kering') else 0.3
            simpan(jangkar, f'hijau_{nama}_{i}', model, besar, 211 + benih + 37 * i, bayang)
    lama = [b for b in open(f'{KELUAR}/jangkar.txt').read().splitlines() if b and not b.startswith(('flora_', 'hijau_'))]
    open(f'{KELUAR}/jangkar.txt', 'w').write('\n'.join(lama + jangkar) + '\n')

if __name__ == '__main__':
    main()
