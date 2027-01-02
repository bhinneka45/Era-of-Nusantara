#!/usr/bin/env python3
import math, random, sys, numpy as np
from PIL import Image, ImageFilter, ImageDraw, ImageFont
import os; sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from buat_gambar import Model, render, warnai
V=lambda *a: np.array(a,float)
TAU=2*math.pi
def satuan(v): return v/(np.linalg.norm(v)+1e-9)
def daun(m,a,pangkal,arah,p,l,w,lipat=True):
    """Helai daun lancip dua belah (terang dan teduh)."""
    arah=satuan(arah); s=satuan(np.cross(arah,(0,0,1))+1e-6); n=np.cross(s,arah)
    t=pangkal+arah*p*0.45; u=pangkal+arah*p
    m.segitiga(pangkal,t+s*l+n*l*.3,u,warnai(w,1.08)); m.segitiga(pangkal,u,t-s*l+n*l*.3,warnai(w,.86))
def gumpal(m,a,c,rx,rz,w,n,p=.07,l=.026):
    c=V(*c)
    for _ in range(n):
        d=satuan(V(a.gauss(0,1),a.gauss(0,1),a.gauss(0,1)))
        if d[2]<-.35: d[2]=-d[2]
        r=a.uniform(.55,1.05)
        t=c+d*(rx,rx,rz)*r
        f=(.62+.34*(d[2]+1)/2+.22*(r-.55))*a.uniform(.9,1.12)
        arah=d*.6+V(a.uniform(-1,1),a.uniform(-1,1),a.uniform(-.8,.3))
        daun(m,a,t,arah,p*a.uniform(.8,1.25),l*a.uniform(.8,1.2),warnai(w,f))
def batang(m,titik,r0,r1,w,acak=None):
    n=len(titik)-1
    for i in range(n):
        r=r0+(r1-r0)*i/n
        m.batang(V(*titik[i]),V(*titik[i+1]),r,warnai(w,1.0 if i%2 else .9),9)
def akar(m,a,r,w,n=6):
    for k in range(n):
        s=k*TAU/n+a.uniform(-.3,.3)
        m.batang((0,0,.12),(r*math.cos(s),r*math.sin(s),0),.028,w,5)
def pelepah(m,a,pucuk,arah,p,w,naik=.22,turun=.22,anak=.15,rapat=20):
    c,s=math.cos(arah),math.sin(arah)
    def T(t): return V(pucuk[0]+c*p*t,pucuk[1]+s*p*t,pucuk[2]+naik*math.sin(t*math.pi*.8)-turun*t*t)
    for i in range(9): m.batang(T(i/9),T((i+1)/9),.009,warnai((170,160,80),1),4)
    for i in range(1,rapat):
        t=i/rapat
        for sisi in (1,-1):
            d=V(c*.55-s*sisi,s*.55+c*sisi,-.35)
            daun(m,a,T(t),d,anak*math.sin(math.pi*(.12+.82*t))*1.25,.016,warnai(w,1.08 if sisi>0 else .86))
def batang_palem(m,a,t,lean,r,w):
    for i in range(16):
        u,v=i/16,(i+1)/16
        m.kerucut(lean[0]*u*u,lean[1]*u*u,t*u,r*(1.25-.5*u),r*(1.05-.5*u),t/16,warnai(w,1.0 if i%2 else .82),10,(lean[0]*(v*v-u*u),lean[1]*(v*v-u*u)))
    return (lean[0],lean[1],t)
# ---------- POHON ----------
def kelapa(a):
    m=Model(); p=batang_palem(m,a,1.5,(.28,-.18),.052,(150,124,90))
    for k in range(13): pelepah(m,a,p,k*TAU/13+a.uniform(-.2,.2),a.uniform(.58,.74),(70,138,48) if k%4 else (150,150,56),a.uniform(.12,.34),a.uniform(.2,.42))
    for d in ((.06,.04),(-.02,.07),(.07,-.03),(0,0)): m.bola(p[0]+d[0],p[1]+d[1],p[2]-.07,.048,.048,.056,(128,140,50),8,5)
    return m
def lontar(a):
    m=Model(); p=batang_palem(m,a,1.45,(.05,.04),.07,(112,96,78))
    for k in range(20):
        s=k*2.39996; z=a.uniform(-.25,.8); d=V(math.cos(s)*(1-abs(z)*.5),math.sin(s)*(1-abs(z)*.5),z)
        tip=V(*p)+d*.24; m.batang(p,tip,.01,(140,130,70),4)
        x=satuan(np.cross(d,(0,0,1))); y=np.cross(x,d)
        for j in range(11):
            g=(j-5)*.27; e=satuan(d*math.cos(g)+x*math.sin(g))
            daun(m,a,tip,e+V(0,0,-.12),.24,.02,warnai((108,142,86) if z>-.05 else (168,142,90),a.uniform(.85,1.15)))
    return m
def aren(a):
    m=Model(); p=batang_palem(m,a,1.05,(.04,-.03),.085,(66,54,40))
    for i in range(140):
        s=a.uniform(0,TAU); z=a.uniform(.35,1.02); daun(m,a,V(.09*math.cos(s),.09*math.sin(s),z),V(math.cos(s),math.sin(s),-1.4),.12,.012,(48,38,28))
    for k in range(9): pelepah(m,a,p,k*TAU/9+a.uniform(-.2,.2),a.uniform(.66,.82),(44,104,52),a.uniform(.45,.7),a.uniform(.25,.4),.2,18)
    return m
def nipah(a):
    m=Model()
    for k in range(13):
        s=k*2.39996; r=a.uniform(.02,.16)
        pelepah(m,a,(r*math.cos(s),r*math.sin(s),0),s,a.uniform(.25,.5),(96,140,50) if k%3 else (122,152,56),a.uniform(.7,1.15),a.uniform(.1,.3),.19,18)
    m.bola(.05,.05,.07,.09,.09,.08,(104,70,40),8,5)
    return m
def bakau(a):
    m=Model(); kayu=(112,88,66)
    for k in range(11):
        s=k*TAU/11+a.uniform(-.2,.2); r=a.uniform(.24,.42); h=a.uniform(.18,.4)
        mid=(r*.6*math.cos(s),r*.6*math.sin(s),h)
        batang(m,[(0,0,h+.12),mid,(r*math.cos(s),r*math.sin(s),0)],.022,.016,kayu)
    batang(m,[(0,0,.35),(.03,0,.62),(0,.02,.85)],.055,.035,kayu)
    for c,r in (((0,0,1.0),.3),((-.26,.1,.82),.22),((.26,-.06,.84),.23),((.04,.26,.8),.2),((0,-.24,.86),.2)):
        batang(m,[(0,0,.7),c],.022,.012,kayu); gumpal(m,a,c,r,r*.62,(46,104,60),int(r*900),.07,.03)
    return m
def ketapang(a):
    m=Model(); kayu=(116,90,66); batang(m,[(0,0,0),(.02,0,.6),(0,0,1.25)],.075,.025,kayu); akar(m,a,.2,kayu,4)
    for z,r,n in ((.5,.52,5),(.86,.4,5),(1.17,.26,4)):
        for k in range(n):
            s=k*TAU/n+z*2+a.uniform(-.2,.2); u=(r*math.cos(s),r*math.sin(s),z+.07)
            batang(m,[(0,0,z),u],.02,.01,kayu); gumpal(m,a,u,.21,.075,(70,132,44),150,.1,.046)
            if a.random()<.4: gumpal(m,a,u,.18,.07,(188,92,40),14,.1,.046)
    gumpal(m,a,(0,0,1.32),.18,.09,(82,142,48),130,.1,.046)
    return m
def beringin(a):
    m=Model(); kayu=(128,108,86)
    for k in range(7):
        s=k*TAU/7; batang(m,[(.13*math.cos(s),.13*math.sin(s),0),(.05*math.cos(s+1),.05*math.sin(s+1),.75)],.062,.045,warnai(kayu,a.uniform(.85,1.1)))
    akar(m,a,.38,kayu,9)
    ujung=[(0,0,1.25,.42)]+[(.5*math.cos(s),.5*math.sin(s),a.uniform(.9,1.08),.33) for s in (k*TAU/7 for k in range(7))]
    for x,y,z,r in ujung:
        batang(m,[(0,0,.68),(x*.7,y*.7,z-.1)],.035,.02,kayu); gumpal(m,a,(x,y,z),r,r*.6,(48,110,46),int(r*1100),.065,.028)
    for _ in range(26):
        s=a.uniform(0,TAU); r=a.uniform(.22,.62); z=a.uniform(.8,.98); b=0 if a.random()<.3 else z-a.uniform(.2,.45)
        m.batang((r*math.cos(s),r*math.sin(s),z),(r*math.cos(s)*1.02,r*math.sin(s)*1.02,b),.006,(150,128,100),4)
    return m
def jati(a):
    m=Model(); kayu=(168,148,122); batang(m,[(0,0,0),(.01,.01,.7),(0,0,1.45)],.058,.02,kayu)
    for z,s,r in ((.75,.4,.3),(.92,2.6,.28),(1.05,4.6,.26),(1.22,1.5,.22)):
        u=(r*math.cos(s),r*math.sin(s),z+.2); batang(m,[(0,0,z),u],.022,.01,kayu); gumpal(m,a,u,.2,.14,(104,134,50),130,.11,.056)
    gumpal(m,a,(0,0,1.52),.22,.18,(120,144,54),170,.11,.056); gumpal(m,a,(.1,0,1.35),.18,.12,(160,136,62),34,.11,.052)
    return m
def meranti(a):
    m=Model(); kayu=(150,124,100); m.kerucut(0,0,0,.08,.045,1.95,kayu,11)
    for k in range(5):
        s=k*TAU/5; c,sn=math.cos(s),math.sin(s)
        m.segitiga((0,0,.45),(.25*c,.25*sn,0),(0,0,0),warnai(kayu,.95 if k%2 else .78))
    for x,y,z,r in ((0,0,2.28,.3),(-.27,.06,2.1,.23),(.28,-.04,2.08,.24),(0,.26,2.02,.2),(.02,-.24,2.12,.2)):
        batang(m,[(0,0,1.75),(x,y,z-.06)],.022,.012,kayu); gumpal(m,a,(x,y,z),r,r*.55,(52,104,54),int(r*850),.07,.03)
    return m
def randu(a):
    m=Model(); kayu=(136,148,112); batang(m,[(0,0,0),(0,0,.9),(0,0,1.8)],.082,.028,kayu); akar(m,a,.24,kayu,5)
    for z,r in ((.8,.55),(1.22,.44),(1.6,.3)):
        for k in range(4):
            s=k*TAU/4+z*1.7; u=(r*math.cos(s),r*math.sin(s),z+.06)
            batang(m,[(0,0,z),u],.02,.01,kayu); gumpal(m,a,u,.17,.07,(92,146,60),80,.08,.026)
            if a.random()<.7: 
                for _ in range(3): m.bola(u[0]+a.uniform(-.1,.1),u[1]+a.uniform(-.1,.1),z-.04,.022,.022,.055,(190,176,120),6,4)
    gumpal(m,a,(0,0,1.85),.18,.1,(92,146,60),100,.08,.026)
    return m
def durian(a):
    m=Model(); kayu=(110,80,56); batang(m,[(0,0,0),(0,0,.8),(0,0,1.5)],.07,.025,kayu)
    for z,r in ((.62,.34),(.86,.37),(1.1,.3),(1.34,.22),(1.56,.12)):
        gumpal(m,a,(0,0,z),r,.16,(40,94,46),int(r*850),.08,.028)
        for _ in range(int(r*22)): m.bola(a.uniform(-r,r)*.7,a.uniform(-r,r)*.7,z-.11,.018,.018,.018,(166,132,70),5,3)
    return m
def bambu(a):
    m=Model()
    for k in range(17):
        s=k*2.39996; r=.18*math.sqrt(k/17); x,y=r*math.cos(s),r*math.sin(s)
        t=a.uniform(1.0,1.75); dx,dy=x*a.uniform(1,2.4),y*a.uniform(1,2.4)
        hij=(126,156,58) if k%3 else (188,170,78)
        T=lambda u:V(x+dx*u*u,y+dy*u*u,t*u)
        for i in range(8): m.batang(T(i/8),T((i+.9)/8),.018,warnai(hij,a.uniform(.9,1.1)),6); m.batang(T((i+.9)/8),T((i+1)/8),.022,(110,104,50),6)
        gumpal(m,a,tuple(T(1)),.16,.13,(104,148,54),48,.12,.016); gumpal(m,a,tuple(T(.74)),.13,.09,(92,138,50),20,.11,.016)
    return m
def pisang(a):
    m=Model()
    for x,y,t in ((0,0,.6),(-.2,.14,.44),(.18,.16,.3)):
        m.kerucut(x,y,0,.048,.032,t,(122,138,64),9)
        for k in range(8):
            s=k*2.39996+a.uniform(-.2,.2); c,sn=math.cos(s),math.sin(s); p=t*a.uniform(.65,.9); angkat=a.uniform(.15,.45)
            w=(176,150,74) if k==7 else a.choice([(88,156,52),(112,176,58),(74,140,48)]); lalu=None
            for i in range(11):
                u=i/10; r=p*u; z=t+angkat*math.sin(u*math.pi*.75)-.16*u*u
                l=t*.22*math.sin(math.pi*(.06+.92*u))*(.78 if i in (4,7) else 1)
                kini=(V(x+c*r-sn*l,y+sn*r+c*l,z-.03),V(x+c*r,y+sn*r,z),V(x+c*r+sn*l,y+sn*r-c*l,z-.03))
                if lalu:
                    m.segiempat(lalu[0],lalu[1],kini[1],kini[0],w); m.segiempat(lalu[1],lalu[2],kini[2],kini[1],warnai(w,.8)); m.batang(lalu[1],kini[1],.006,(190,200,110),4)
                lalu=kini
    return m
def pakis(a):
    m=Model(); p=batang_palem(m,a,.9,(.06,0),.05,(70,50,34))
    for k in range(12): pelepah(m,a,p,k*TAU/12+a.uniform(-.15,.15),a.uniform(.46,.58),(78,150,62),a.uniform(.24,.36),a.uniform(.24,.34),.12,22)
    for k in range(3): m.batang(p,(p[0]+.04*(k-1),p[1],p[2]+.18),.014,(140,110,60),5)
    return m
def pinus(a):
    m=Model(); kayu=(124,86,62); batang(m,[(0,0,0),(0,0,.9),(0,0,1.9)],.06,.012,kayu)
    for i in range(11):
        z=.55+i*.135; r=.42*(1-i/12.5)
        for k in range(7):
            s=k*TAU/7+i*.9+a.uniform(-.2,.2); u=V(r*math.cos(s),r*math.sin(s),z-.04)
            m.batang((0,0,z+.03),u,.01,kayu,4)
            for j in range(34):
                f=a.uniform(.35,1.08); t=V(u[0]*f,u[1]*f,z+.03-.07*f)
                daun(m,a,t,V(a.uniform(-1,1),a.uniform(-1,1),a.uniform(-.2,.8)),.085,.008,warnai((50,100,66),a.uniform(.8,1.2)))
    return m
POHON=[('Kelapa','pantai',kelapa),('Lontar','savana timur',lontar),('Aren','kebun, lereng',aren),('Nipah','muara',nipah),('Bakau','rawa pesisir',bakau),
('Ketapang','pantai',ketapang),('Beringin','alun-alun',beringin),('Jati','hutan musim',jati),('Meranti','rimba',meranti),('Randu','tepi jalan',randu),
('Durian','kebun',durian),('Bambu','tepi sungai',bambu),('Pisang','dekat kampung',pisang),('Pakis pohon','pegunungan',pakis),('Pinus Sumatra','pegunungan',pinus)]
# ---------- SEMAK ----------
def pandan(a):
    m=Model()
    for c,n in (((0,0,.14),34),((.16,.1,.08),22),((-.15,.08,.06),22)):
        m.batang((c[0]*.5,c[1]*.5,0),c,.022,(150,130,90),5)
        for i in range(n):
            s=i*2.39996; e=a.uniform(-.1,1.2); d=V(math.cos(s)*math.cos(e),math.sin(s)*math.cos(e),math.sin(e))
            mid=V(*c)+d*.14; daun(m,a,V(*c),d,.16,.018,(104,150,78)); daun(m,a,mid,d+V(0,0,-.9),.12,.014,(128,166,80))
    return m
def keladi(a):
    m=Model()
    for k in range(9):
        s=k*2.39996; r=a.uniform(.06,.22); h=a.uniform(.14,.34); t=V(r*math.cos(s),r*math.sin(s),h)
        m.batang((r*.2*math.cos(s),r*.2*math.sin(s),0),t,.011,(100,130,60),5)
        daun(m,a,t,V(math.cos(s),math.sin(s),-.45),a.uniform(.18,.27),.095,a.choice([(58,128,60),(84,150,66),(44,108,58)]))
    return m
def suplir(a):
    m=Model()
    for k in range(13): pelepah(m,a,(0,0,.04),k*TAU/13+a.uniform(-.2,.2),a.uniform(.24,.38),(86,152,58),a.uniform(.18,.34),a.uniform(.14,.24),.08,14)
    return m
def puring(a):
    m=Model()
    for c,r in (((0,0,.2),.17),((.15,-.06,.13),.12),((-.13,.1,.14),.12)):
        for w,n in (((56,116,48),70),((214,164,44),40),((178,62,40),34)): gumpal(m,a,c,r,r,w,n,.09,.027)
    return m
def hanjuang(a):
    m=Model()
    for x,y,t in ((0,0,.44),(.13,.08,.32),(-.12,.07,.27)):
        m.batang((x*.5,y*.5,0),(x,y,t),.016,(110,90,66),5)
        for i in range(24):
            s=i*2.39996; daun(m,a,V(x,y,t-a.uniform(0,.07)),V(math.cos(s),math.sin(s),a.uniform(-.3,1.3)),.17,.032,a.choice([(160,44,76),(128,36,66),(196,66,88),(96,104,56)]))
    return m
def semak_rimba(a):
    m=Model()
    for x,y,r in ((0,0,.22),(-.2,.08,.15),(.18,-.08,.16),(.05,.19,.14),(-.06,-.17,.13)): gumpal(m,a,(x,y,r*.75),r,r*.8,(50,112,50),int(r*750),.065,.028)
    return m
SEMAK=[('Pandan laut','pantai',pandan),('Keladi hutan','tempat lembap',keladi),('Paku suplir','bawah pohon',suplir),('Puring','halaman',puring),('Hanjuang','batas lahan',hanjuang),('Semak rimba','hutan',semak_rimba)]
# ---------- BUNGA ----------
def kuntum(m,a,c,w,r,n=5,tengah=(240,200,40),tegak=.25):
    for k in range(n):
        s=k*TAU/n; daun(m,a,V(*c),V(math.cos(s),math.sin(s),tegak),r,r*.48,w)
    m.bola(c[0],c[1],c[2]+r*.12,r*.2,r*.2,r*.2,tengah,6,4)
def perdu_bunga(a,warna,n,r,h,besar,daunw=(54,116,48),k=5,tengah=(240,200,40),tegak=.25):
    m=Model()
    gumpal(m,a,(0,0,h*.55),r,h*.6,daunw,260,.07,.028)
    for i in range(n):
        s=i*2.39996; q=r*math.sqrt((i+.5)/n)
        kuntum(m,a,(q*math.cos(s),q*math.sin(s),h*(1.28-.7*(q/r)**2)),warna if isinstance(warna,tuple) else a.choice(warna),besar,k,tengah,tegak)
    return m
def sepatu(a):
    m=perdu_bunga(a,(214,38,52),9,.25,.34,.072)
    return m
def melati(a): return perdu_bunga(a,(250,248,238),30,.22,.2,.034,k=6,tengah=(232,222,150))
def harendong(a): return perdu_bunga(a,(164,74,186),16,.22,.26,.052)
def tahiayam(a): return perdu_bunga(a,[(244,190,40),(238,112,36),(226,80,120)],26,.22,.18,.036)
def soka(a):
    m=Model(); gumpal(m,a,(0,0,.15),.21,.17,(46,102,46),260,.08,.03)
    for i in range(6):
        s=i*2.39996; q=.19*math.sqrt((i+.5)/6); c=(q*math.cos(s),q*math.sin(s),.34-.3*q)
        for j in range(14):
            g=j*2.39996; p=.055*math.sqrt(j/14); kuntum(m,a,(c[0]+p*math.cos(g),c[1]+p*math.sin(g),c[2]+.03-p*.35),(236,86,36),.022,4,(246,150,60),.1)
    return m
def kamboja(a):
    m=Model(); kayu=(150,132,112)
    batang(m,[(0,0,0),(.02,0,.26)],.06,.048,kayu)
    for u in ((-.24,.06,.5),(.2,.14,.56),(.06,-.2,.52),(0,0,.66)):
        batang(m,[(.02,0,.24),u],.034,.022,kayu); gumpal(m,a,u,.14,.08,(62,122,56),46,.13,.04)
        for j in range(8): kuntum(m,a,(u[0]+a.uniform(-.09,.09),u[1]+a.uniform(-.09,.09),u[2]+a.uniform(.07,.11)),(250,244,226),.044,5,(246,188,30))
    return m
BUNGA=[('Kembang sepatu','halaman',sepatu),('Melati','taman istana',melati),('Harendong','tepi hutan',harendong),('Tembelekan','padang terbuka',tahiayam),('Soka','taman',soka),('Kamboja','candi, makam',kamboja)]
# ---------- RUMPUT ----------
def rumpun(a,n,r,h,w,lebar=.01,lengkung=.5,bulir=None,nb=0):
    m=Model()
    for i in range(n):
        s=i*2.39996; q=r*math.sqrt(i/n); p=V(q*math.cos(s),q*math.sin(s),0)
        d=V(math.cos(s)*a.uniform(.1,lengkung),math.sin(s)*a.uniform(.1,lengkung),1); t=h*a.uniform(.6,1.15)
        mid=p+satuan(d)*t*.65; ww=warnai(w,a.uniform(.82,1.2))
        x=satuan(np.cross(d,(0,0,1))+1e-6)*lebar
        ujung=mid+satuan(d*V(2.2,2.2,.6))*t*.45
        m.segiempat(p-x,p+x,mid+x*.7,mid-x*.7,ww); m.segitiga(mid-x*.7,mid+x*.7,ujung,warnai(ww,1.12))
        if bulir and i<nb:
            top=p+satuan(V(d[0]*.6,d[1]*.6,1))*t*1.45; m.batang(p,top,.004,warnai(w,1.1),4)
            for j in range(16): daun(m,a,top-V(0,0,j*.006),V(a.uniform(-1,1),a.uniform(-1,1),a.uniform(-.2,1)),.035,.008,bulir)
    return m
def pendek(a): return rumpun(a,90,.2,.1,(98,148,52),.008,.9)
def alang(a): return rumpun(a,150,.2,.36,(132,156,62),.008,.5,(238,232,214),9)
def teki(a): return rumpun(a,60,.15,.22,(74,136,52),.009,.45,(150,118,60),8)
def gelagah(a): return rumpun(a,110,.17,.62,(112,148,56),.012,.35,(196,178,190),12)
def purun(a): return rumpun(a,120,.2,.34,(72,124,86),.006,.16,(138,92,50),14)
def kering(a): return rumpun(a,130,.22,.24,(188,160,84),.007,.7,(206,176,110),10)
RUMPUT=[('Rumput pendek','di mana saja',pendek),('Alang-alang','lahan terbuka',alang),('Teki','tepi ladang',teki),('Gelagah','tepi sungai',gelagah),('Purun','rawa',purun),('Rumput kering','savana timur',kering)]

def gambar(fn,benih,w,h,ax,ay,bayang):
    a=random.Random(benih)
    im=render(fn(a),w,h,ax,ay,garis=False,bayang=bayang,derau=4,benih=benih)
    # Garis tepi tipis dan sewarna, bukan hitam tebal.
    al=im.getchannel('A').point(lambda v:255 if v>150 else 0)
    tepi=Image.new('RGBA',im.size,(22,40,18,0)); tepi.putalpha(al.filter(ImageFilter.MaxFilter(3)).point(lambda v:120 if v else 0))
    tepi.alpha_composite(im); return tepi
def F(n): return ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf',n)
def tanah(W,H,seed=3):
    rng=np.random.default_rng(seed)
    def nz(s): 
        x=(rng.random((H//s+2,W//s+2))*255).astype(np.uint8)
        return np.array(Image.fromarray(x).resize(((W//s+2)*s,(H//s+2)*s),3),np.float32)[:H,:W]/255-.5
    g=np.array((122,146,82),np.float32)+(nz(120)*30+nz(24)*22+nz(5)*18)[...,None]*np.array((1,1,.7))
    return Image.fromarray(np.clip(g,0,255).astype(np.uint8)).convert('RGBA')
def lembar(daftar,kolom,sel_w,sel_h,judul,ukur,nama,mulai=1):
    baris=math.ceil(len(daftar)/kolom); W=kolom*sel_w; H=baris*sel_h+110
    k=tanah(W,H); d=ImageDraw.Draw(k)
    d.text((20,16),judul,font=F(34),fill='white',stroke_width=3,stroke_fill=(30,30,20))
    for i,(n,t,fn) in enumerate(daftar):
        im=gambar(fn,11+i,*ukur)
        x=(i%kolom)*sel_w+sel_w//2; y=70+(i//kolom)*sel_h+sel_h-70
        k.alpha_composite(im,(x-ukur[2]*2,y-ukur[3]*2))
        d.text((x,y+30),f'{i+mulai}. {n}',font=F(26),fill='white',anchor='ma',stroke_width=2,stroke_fill=(20,24,14))
        d.text((x,y+60),t,font=F(18),fill=(235,232,190),anchor='ma',stroke_width=2,stroke_fill=(20,24,14))
    k.convert('RGB').save(nama,quality=90)
