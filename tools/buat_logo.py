#!/usr/bin/env python3
"""Membuat logo Jung Sriwijaya: lapisan ikon adaptif dan lambang layar utama (perlu playwright + Chromium).

Jalankan dari akar repositori: python3 tools/buat_logo.py
"""
import math
from playwright.sync_api import sync_playwright

RES = 'app/src/main/res/drawable-nodpi'
EMAS = 'url(#emas)'
DEFS = '''<defs>
<linearGradient id="emas" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#ffe9a6"/><stop offset=".5" stop-color="#e8b54a"/><stop offset="1" stop-color="#a86d1c"/></linearGradient>
<linearGradient id="senja" x1="0" y1="0" x2="0" y2="1"><stop offset="0" stop-color="#12253f"/><stop offset=".62" stop-color="#8a2f2a"/><stop offset="1" stop-color="#e07b35"/></linearGradient>
</defs>'''


def jalur(d, isi, lain=''):
    return f'<path d="{d}" fill="{isi}" {lain}/>'


def bidang(titik, isi, lain=''):
    return f'<polygon points="{" ".join(f"{x},{y}" for x, y in titik)}" fill="{isi}" {lain}/>'


def langit():
    return '<rect width="1024" height="1024" fill="url(#senja)"/>'


def ombak(atas):
    s = ''
    for i, (warna, geser) in enumerate((('#0f4c5c', 0), ('#0a3743', 64), ('#062730', 0))):
        d = f'M{-128 + geser},{atas + i * 66}' + ''.join(' q64,-52 128,0 t128,0' for _ in range(6)) + ' V1024 H-128Z'
        s += jalur(d, warna)
    return s


def kapal():
    """Matahari senja dan jung berlayar tanja."""
    s = f'<circle cx="512" cy="520" r="300" fill="{EMAS}"/>'
    for y, t in ((600, 10), (650, 16), (700, 22), (746, 26)):
        dx = math.sqrt(max(0, 300 ** 2 - (y + t / 2 - 520) ** 2))
        s += f'<rect x="{512 - dx - 4:.0f}" y="{y}" width="{2 * dx + 8:.0f}" height="{t}" fill="#9c4130"/>'
    gelap, krem = '#1a0f0c', '#f6e7c1'
    for x, a in ((390, 250), (628, 180)):
        s += f'<rect x="{x - 9}" y="{a}" width="18" height="{690 - a}" fill="{gelap}"/>'
    for t in (((232, 330), (505, 250), (540, 520), (270, 575)), ((462, 230), (800, 140), (838, 500), (505, 550))):
        s += bidang(t, krem, f'stroke="{gelap}" stroke-width="16" stroke-linejoin="round"')
        (x0, y0), (x1, y1), (x2, y2), (x3, y3) = t
        for f in (.3, .55, .8):
            s += (f'<line x1="{x0 + (x3 - x0) * f}" y1="{y0 + (y3 - y0) * f}" x2="{x1 + (x2 - x1) * f}" '
                  f'y2="{y1 + (y2 - y1) * f}" stroke="#a9432e" stroke-width="18"/>')
    s += bidang(((628, 180), (720, 160), (628, 135)), '#c0392b') + bidang(((390, 250), (468, 238), (390, 212)), '#c0392b')
    s += jalur('M150,590 C200,690 260,690 330,685 L700,685 C790,680 850,640 905,545 C900,660 830,775 690,790 '
               'L340,790 C230,780 170,700 150,590Z', gelap)
    s += jalur('M215,700 C300,725 700,725 838,668', 'none', f'stroke="{EMAS}" stroke-width="16" stroke-linecap="round"')
    for x in range(330, 720, 64):
        s += f'<circle cx="{x}" cy="752" r="11" fill="{EMAS}"/>'
    return s


def svg(isi, sisi):
    return (f'<svg xmlns="http://www.w3.org/2000/svg" width="{sisi}" height="{sisi}" viewBox="0 0 1024 1024">'
            f'{DEFS}{isi}</svg>')


def lambang():
    bingkai = f'<rect x="30" y="30" width="964" height="964" rx="180" fill="none" stroke="{EMAS}" stroke-width="30"/>'
    potong = '<clipPath id="k"><rect width="1024" height="1024" rx="200"/></clipPath>'
    return potong + f'<g clip-path="url(#k)">{langit()}{kapal()}{ombak(800)}{bingkai}</g>'


# Ikon adaptif: HP memotong tepinya (hanya 2/3 bagian tengah yang pasti tampak), jadi tanpa bingkai
# dan kapalnya diperkecil ke daerah aman.
HASIL = (
    (f'{RES}/ikon_latar.png', langit() + ombak(712), 432),
    (f'{RES}/ikon_depan.png', f'<g transform="translate(512,512) scale(.63) translate(-525,-465)">{kapal()}</g>', 432),
    ('app/src/main/assets/logo.png', lambang(), 192),
)

if __name__ == '__main__':
    with sync_playwright() as p:
        peramban = p.chromium.launch()
        for berkas, isi, sisi in HASIL:
            hal = peramban.new_page(viewport={'width': sisi, 'height': sisi})
            hal.set_content(f'<body style="margin:0">{svg(isi, sisi)}</body>')
            hal.screenshot(path=berkas, omit_background=True)
            hal.close()
        peramban.close()
