#!/usr/bin/env python3
"""Sprite pohon dan tanaman pangan (model di rancang_flora.py), dipangkas setepat isinya.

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

def main():
    jangkar = []
    for benih, (nama, (model, besar, ragam)) in enumerate(DAFTAR.items()):
        for i in range(ragam):
            bayang = 0.8 if nama not in ('talas', 'uwi', 'gembili', 'suweg') else 0.6
            im = r.gambar(lambda a: model(a).skala(besar, besar), 11 + benih + 37 * i, 360, 420, 180, 370, bayang)
            kotak = im.getchannel('A').point(lambda v: 255 if v > 8 else 0).getbbox()
            assert kotak[0] > 0 and kotak[1] > 0 and kotak[2] < im.width and kotak[3] < im.height, (nama, kotak)
            im = im.crop(kotak)
            berkas = f'flora_{nama}_{i}'
            im.save(f'{KELUAR}/{berkas}.webp', quality=90, method=4)
            jangkar.append(f'{berkas} {360 - kotak[0]} {740 - kotak[1]} {im.width} {im.height}')
    lama = [b for b in open(f'{KELUAR}/jangkar.txt').read().splitlines() if b and not b.startswith('flora_')]
    open(f'{KELUAR}/jangkar.txt', 'w').write('\n'.join(lama + jangkar) + '\n')

if __name__ == '__main__':
    main()
