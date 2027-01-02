#!/usr/bin/env python3
"""Ikon tampilan saat bermain, buatan sendiri: sumber daya, tombol pilih di bawah layar, dan sikap pasukan.

Dari akar repositori (perlu numpy, Pillow, dan scipy):
  python3 tools/buat_ikon.py
Hasilnya app/src/main/assets/antarmuka/ikon_*.webp (128 piksel).
"""
import numpy as np
from PIL import Image, ImageDraw, ImageFilter
from scipy import ndimage

KELUAR = 'app/src/main/assets/antarmuka'
S = 4          # digambar 4x lebih besar lalu diperkecil
N = 128 * S
GARIS = (38, 22, 10)


class Kanvas:
    def __init__(self, benih):
        self.g = Image.new('RGBA', (N, N))
        self.acak = np.random.default_rng(benih)

    def bentuk(self, gambar, warna, garis=3.0, butir=6, cahaya=0.34):
        """Satu benda: [gambar] melukis topengnya; diberi garis tepi, cahaya dari kiri atas, dan butiran."""
        m = Image.new('L', (N, N))
        gambar(ImageDraw.Draw(m), lambda *t: [v * S for v in t])
        a = np.array(m) > 127
        if not a.any():
            return
        if garis:
            luar = ndimage.distance_transform_edt(~a) <= garis * S
            lapis = np.zeros((N, N, 4), np.uint8)
            lapis[luar] = (*GARIS, 255)
            self.g.alpha_composite(Image.fromarray(lapis))
        ys, xs = np.nonzero(a)
        u = (xs.min(), xs.max() + 1, ys.min(), ys.max() + 1)
        yy, xx = np.mgrid[0:N, 0:N]
        miring = ((xx - u[0]) / (u[1] - u[0]) + (yy - u[2]) / (u[3] - u[2])) / 2
        terang = 1 + cahaya * (0.55 - miring) * 1.6
        # Tepi dalam yang membulat: makin dekat tepi makin gelap.
        d = ndimage.distance_transform_edt(a) / (7 * S)
        terang *= 0.74 + 0.26 * np.clip(d, 0, 1)
        kasar = ndimage.gaussian_filter(self.acak.normal(0, 1, (N, N)), S * 1.3)
        kasar /= kasar.std() + 1e-9
        rgb = np.array(warna, float) * terang[..., None] + (kasar * butir)[..., None]
        lapis = np.zeros((N, N, 4), np.uint8)
        lapis[..., :3] = np.clip(rgb, 0, 255)
        lapis[..., 3] = a * 255
        self.g.alpha_composite(Image.fromarray(lapis))

    def poli(self, titik, warna, **k):
        self.bentuk(lambda d, s: d.polygon(s(*titik), fill=255), warna, **k)

    def bulat(self, kotak, warna, **k):
        self.bentuk(lambda d, s: d.ellipse(s(*kotak), fill=255), warna, **k)

    def tongkat(self, x0, y0, x1, y1, tebal, warna, **k):
        def g(d, s):
            d.line(s(x0, y0, x1, y1), fill=255, width=int(tebal * S))
            for x, y in ((x0, y0), (x1, y1)):
                d.ellipse(s(x - tebal / 2, y - tebal / 2, x + tebal / 2, y + tebal / 2), fill=255)
        self.bentuk(g, warna, **k)

    def simpan(self, nama):
        bayang = self.g.getchannel('A').filter(ImageFilter.GaussianBlur(3 * S))
        dasar = Image.new('RGBA', (N, N))
        dasar.paste((0, 0, 0, 150), (0, 4 * S), bayang.point(lambda v: v * 0.6))
        dasar.alpha_composite(self.g)
        dasar.resize((128, 128), Image.LANCZOS).save(f'{KELUAR}/ikon_{nama}.webp', quality=92, method=6)


def kayu():
    k = Kanvas(1)
    for (x, y) in ((44, 82), (84, 84), (64, 48)):
        k.poli((x - 38, y - 4, x, y - 24, x + 22, y + 8, x - 16, y + 30), (138, 86, 44), butir=12)
        k.bulat((x - 6, y - 24, x + 32, y + 16), (222, 172, 108))
        for r, w in ((12, (170, 116, 62)), (8, (226, 180, 118)), (4, (150, 98, 50))):
            k.bulat((x + 13 - r, y - 4 - r, x + 13 + r, y - 4 + r), w, garis=0)
    k.simpan('kayu')


def makanan():
    """Bakul anyaman berisi nasi hangat di atas daun pisang."""
    k = Kanvas(2)
    k.poli((2, 100, 36, 84, 100, 84, 126, 98, 90, 116, 34, 116), (74, 140, 52))
    k.tongkat(16, 100, 112, 99, 2.5, (128, 184, 84), garis=0)
    # Uap.
    for x in (46, 68, 88):
        for i, (dx, dy) in enumerate(((0, 30), (5, 22), (0, 14))):
            k.bulat((x + dx - 3, dy - 6, x + dx + 3, dy + 4), (248, 244, 232), garis=1.2, butir=0, cahaya=0)
    # Gunungan nasi.
    k.bulat((24, 34, 104, 90), (250, 246, 232), butir=9, cahaya=0.22)
    acak = np.random.default_rng(7)
    for _ in range(46):
        x, y = acak.uniform(34, 94), acak.uniform(42, 66)
        k.bulat((x - 3, y - 1.8, x + 3, y + 1.8), (255, 254, 246), garis=0.7, butir=0)
    # Cabai dan daun.
    k.poli((66, 44, 84, 34, 92, 36, 78, 48), (208, 52, 34), garis=2)
    k.poli((44, 50, 56, 36, 66, 44, 54, 54), (86, 156, 54), garis=2)
    # Bakul.
    k.poli((16, 64, 112, 64, 94, 108, 34, 108), (188, 128, 62), butir=10)
    for i in range(4):
        y = 74 + i * 9
        for x in range(26 + i * 4 + (i % 2) * 6, 100 - i * 4, 12):
            k.poli((x, y, x + 7, y, x + 6, y + 5, x - 1, y + 5), (222, 168, 92), garis=1)
    k.poli((12, 58, 116, 58, 113, 70, 15, 70), (150, 94, 44))
    k.simpan('makanan')


def emas():
    k = Kanvas(3)
    for x, y in ((40, 96), (40, 84), (40, 72), (90, 98), (90, 86)):
        k.bulat((x - 30, y - 12, x + 30, y + 14), (214, 150, 34))
        k.bulat((x - 30, y - 17, x + 30, y + 7), (248, 200, 66), garis=1.5)
    k.bulat((44, 12, 108, 76), (246, 190, 52))
    k.bulat((53, 21, 99, 67), (255, 220, 112), garis=1.5)
    k.poli((68, 36, 84, 36, 84, 52, 68, 52), (168, 112, 24), garis=2)
    k.simpan('emas')


def batu():
    k = Kanvas(4)
    k.poli((34, 100, 26, 62, 48, 24, 82, 18, 108, 52, 116, 100, 80, 112), (138, 142, 150), butir=14)
    k.poli((48, 24, 82, 18, 92, 46, 62, 56), (190, 193, 200), garis=1.5, butir=12)
    k.poli((6, 110, 12, 80, 36, 66, 58, 84, 62, 112, 30, 118), (164, 166, 172), butir=14)
    k.poli((36, 66, 58, 84, 34, 90, 14, 80), (210, 212, 218), garis=1.5)
    k.poli((74, 114, 82, 88, 104, 80, 122, 96, 118, 116), (116, 118, 128), butir=14)
    k.simpan('batu')


def orang(k, x, y, s, baju, ikat=(150, 60, 36)):
    """Setengah badan warga berikat kepala; (x, y) tengah dada, [s] skala."""
    def t(*p):
        return [x + v * s if i % 2 == 0 else y + v * s for i, v in enumerate(p)]
    k.poli(t(-34, 40, -28, 6, -14, -4, 14, -4, 28, 6, 34, 40), baju)
    k.poli(t(-30, 8, -18, 0, 24, 40, 6, 40), (232, 190, 92), garis=1.2)
    k.bulat(t(-19, -42, 19, 0), (196, 136, 88))
    k.poli(t(-22, -26, -18, -44, 0, -50, 18, -44, 22, -26, 0, -32), ikat)
    k.poli(t(8, -46, 26, -58, 22, -36), ikat, garis=2)


def warga():
    k = Kanvas(5)
    orang(k, 64, 78, 1.25, (78, 128, 76))
    k.simpan('orang')


def semua():
    k = Kanvas(6)
    orang(k, 34, 62, 0.82, (78, 128, 76))
    orang(k, 94, 62, 0.82, (160, 64, 44), (52, 70, 110))
    orang(k, 64, 82, 1.0, (60, 104, 150))
    k.simpan('semua')


def pasukan():
    k = Kanvas(7)
    for x0, x1 in ((14, 100), (114, 28)):
        k.tongkat(x0, 116, x1, 28, 8, (150, 100, 52))
        d = 1 if x1 > x0 else -1
        k.poli((x1 + d * 18, 4, x1 + d * 16, 30, x1 + d * 2, 36, x1 - d * 8, 24, x1 - d * 2, 14), (214, 220, 228))
        k.bulat((x1 - d * 8 - 7, 30, x1 - d * 8 + 7, 44), (196, 60, 40), garis=2)
    k.bulat((28, 40, 100, 112), (132, 78, 38), butir=10)
    k.bulat((36, 48, 92, 104), (176, 52, 36))
    k.poli((64, 52, 84, 76, 64, 100, 44, 76), (232, 188, 84), garis=2)
    k.bulat((55, 67, 73, 85), (250, 220, 130), garis=2)
    k.simpan('pasukan')


def blok():
    k = Kanvas(8)
    emas = (240, 200, 100)
    for x, y, dx, dy in ((12, 14, 1, 1), (100, 14, -1, 1), (12, 94, 1, -1), (100, 94, -1, -1)):
        k.tongkat(x, y, x + dx * 24, y, 9, emas)
        k.tongkat(x, y, x, y + dy * 22, 9, emas)
    for x in (48, 66):
        k.tongkat(x, 14, x + 6, 14, 7, emas)
        k.tongkat(x, 94, x + 6, 94, 7, emas) if x < 60 else None
    for y in (46, 62):
        k.tongkat(12, y, 12, y + 4, 7, emas)
        k.tongkat(100, y, 100, y + 4, 7, emas)
    # Jari telunjuk yang menyeret sudut kotak.
    k.poli((66, 58, 76, 54, 86, 76, 100, 74, 118, 86, 112, 116, 86, 122, 62, 100, 66, 90, 78, 96), (214, 156, 106))
    k.simpan('blok')


def batal():
    k = Kanvas(9)
    k.bulat((12, 12, 116, 116), (150, 100, 52), butir=10)
    k.bulat((22, 22, 106, 106), (178, 50, 36))
    k.tongkat(44, 44, 84, 84, 15, (250, 240, 214))
    k.tongkat(84, 44, 44, 84, 15, (250, 240, 214))
    k.simpan('batal')


# ---------- sikap pasukan ----------

BESI=(196,202,212); GAGANG=(128,78,40); EMAS=(236,184,60); MERAH=(188,58,40); HITAM=(52,40,34); PUTIH=(244,236,214)

def lencana(k, warna):
    k.bulat((5,5,123,123), (150,100,48), garis=2.5, butir=9)
    k.bulat((13,13,115,115), EMAS, garis=1.2)
    k.bulat((18,18,110,110), warna, garis=1.5, butir=5)

def putar(p, sudut, cx=64, cy=64):
    a=np.radians(sudut); c,s=np.cos(a),np.sin(a); h=[]
    for i in range(0,len(p),2):
        x,y=p[i]-cx,p[i+1]-cy; h += [cx+x*c-y*s, cy+x*s+y*c]
    return h

def keris(k, sudut, cx=64, cy=64):
    bil=[64,14, 69,26, 64,36, 70,46, 64,56, 71,68, 71,78, 57,80, 59,68, 64,57, 57,47, 63,37, 58,26]
    k.poli(putar(bil,sudut,cx,cy), BESI)
    k.poli(putar([49,78, 80,75, 78,85, 52,87],sudut,cx,cy), EMAS, garis=2)
    k.poli(putar([59,87, 70,87, 70,99, 77,104, 72,110, 60,103],sudut,cx,cy), GAGANG)

def tombak(k, x0,y0,x1,y1):
    k.tongkat(x0,y0,x1,y1,6,GAGANG)
    d=np.array((x1-x0,y1-y0),float); d/=np.linalg.norm(d); n=np.array((-d[1],d[0]))
    u=np.array((x1,y1),float)
    k.poli([*(u+d*20), *(u+d*5+n*8), *u, *(u+d*5-n*8)], BESI, garis=2)
    k.bulat((x1-6,y1-6,x1+6,y1+6), MERAH, garis=1.5)

def api(k, x, y, s):
    def t(p): return [x+v*s if i%2==0 else y+v*s for i,v in enumerate(p)]
    k.poli(t([0,-30, 9,-14, 17,-20, 20,2, 11,16, -11,16, -20,2, -15,-16, -7,-8]), (232,92,30), garis=1.8)
    k.poli(t([1,-12, 9,2, 6,12, -7,12, -9,0, -3,-3]), (255,212,78), garis=0)

def talawang(k, x, y, s):
    def t(p): return [x+v*s if i%2==0 else y+v*s for i,v in enumerate(p)]
    k.poli(t([0,-46, 24,-26, 24,26, 0,46, -24,26, -24,-26]), (166,104,50), butir=10)
    k.poli(t([0,-36, 16,-20, 16,20, 0,36, -16,20, -16,-20]), MERAH, garis=1.2)
    k.poli(t([0,-22, 11,0, 0,22, -11,0]), PUTIH, garis=1.2)
    k.bulat(t([-6,-6,6,6]), HITAM, garis=1)

def sikap_netral():
    k=Kanvas(11); lencana(k,(150,122,82))
    # keris tersarung
    k.poli((56,44, 72,44, 70,100, 64,110, 58,100), (112,66,34), butir=10)
    for y in (58,78): k.poli((56,y, 72,y, 72,y+7, 56,y+7), EMAS, garis=1.2)
    k.poli((38,38, 92,32, 88,46, 42,50), (170,110,54))
    k.poli((58,38, 70,37, 70,24, 80,18, 74,11, 60,20), GAGANG)
    k.simpan('sikap_netral')

def sikap_sangat_agresif():
    k=Kanvas(12); lencana(k,(150,36,30))
    api(k,64,38,0.95)
    keris(k,43,64,66); keris(k,-43,64,66)
    k.simpan('sikap_sangat_agresif')

def sikap_agresif_unit():
    k=Kanvas(13); lencana(k,(190,86,38))
    orang(k,82,70,0.74,(62,72,104),ikat=HITAM)
    k.tongkat(20,42,46,66,7,GAGANG)
    k.poli((68,86, 46,79, 43,63, 59,66), BESI, garis=2.5)
    k.bulat((38,59,50,71), MERAH, garis=1.5)
    for x0,y0,x1,y1 in ((22,66,36,70),(30,88,42,82),(46,32,52,48)): k.tongkat(x0,y0,x1,y1,4,PUTIH,garis=1.5)
    k.simpan('sikap_agresif_unit')

def sikap_agresif_bangunan():
    k=Kanvas(14); lencana(k,(172,70,44))
    for x in (42,62,82): k.tongkat(x,86,x,102,6,GAGANG)
    k.poli((34,66, 94,66, 94,90, 34,90), (214,170,108), butir=9)
    k.poli((56,72, 72,72, 72,90, 56,90), HITAM, garis=1)
    k.poli((22,70, 46,42, 82,42, 106,70), (108,68,38), butir=14)
    api(k,82,42,0.95); api(k,48,52,0.55)
    k.simpan('sikap_agresif_bangunan')

def sikap_defensif():
    k=Kanvas(15); lencana(k,(46,104,120))
    tombak(k,30,106,88,34)
    talawang(k,60,68,0.98)
    k.simpan('sikap_defensif')

def sikap_sangat_defensif():
    k=Kanvas(16); lencana(k,(38,66,104))
    talawang(k,64,54,0.9)
    for i,x in enumerate(range(26,104,13)):
        atas=72+(i%2)*3
        k.poli((x-6,atas+10, x,atas, x+6,atas+10, x+6,106, x-6,106), (152,104,58), garis=2, butir=10)
    k.poli((22,88, 106,88, 106,95, 22,95), (104,68,38), garis=1.5)
    k.simpan('sikap_sangat_defensif')

def sikap_siaga_bersama():
    k=Kanvas(17); lencana(k,(62,112,62))
    tombak(k,44,108,34,44); tombak(k,64,108,64,38); tombak(k,84,108,94,44)
    # trompet tanduk
    k.poli((24,72, 34,68, 52,82, 76,84, 98,66, 110,92, 88,104, 60,106, 40,94), (222,196,142), butir=9)
    k.bulat((94,64,114,94), (120,78,44))
    for x in (48,72): k.poli((x,81, x+7,82, x+5,105, x-2,103), EMAS, garis=1.2)
    k.simpan('sikap_siaga_bersama')


def sikap_jelajah():
    k=Kanvas(18); lencana(k,(96,78,140))
    # pedoman
    k.bulat((30,30,98,98), EMAS, garis=2.5)
    k.bulat((37,37,91,91), PUTIH, garis=1.5)
    k.poli((64,38, 74,64, 54,64), MERAH, garis=1.5)
    k.poli((64,90, 74,64, 54,64), (62,72,104), garis=1.5)
    k.bulat((59,59,69,69), GAGANG, garis=1)
    k.simpan('sikap_jelajah')

if __name__ == '__main__':
    for f in (sikap_sangat_agresif, sikap_agresif_unit, sikap_agresif_bangunan, sikap_siaga_bersama,
              sikap_netral, sikap_defensif, sikap_sangat_defensif, sikap_jelajah):
        f()
    for f in (kayu, makanan, emas, batu, warga, semua, pasukan, blok, batal):
        f()
