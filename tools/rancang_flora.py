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
# ---------- KAYU ALAMI: tabung melengkung yang mengecil, bercabang, dan akar merayap ----------
def liuk(a,p0,p1,goyang=.06,n=12,angkat=0.0):
    """Deretan titik dari p0 ke p1 yang berkelok, tidak lurus."""
    p0,p1=V(*p0),V(*p1); d=p1-p0
    x=satuan(np.cross(d,(0,0,1))+V(1e-6,0,0)); y=satuan(np.cross(x,d))
    f1,f2,f3=a.uniform(0,TAU),a.uniform(0,TAU),a.uniform(0,TAU); hasil=[]
    for i in range(n+1):
        t=i/n; amp=goyang*math.sin(math.pi*t)**.7
        q=p0+d*t+x*amp*(math.sin(t*7+f1)+.45*math.sin(t*17+f2))+y*amp*.7*math.sin(t*9+f3)
        q[2]+=angkat*math.sin(math.pi*t); hasil.append(q)
    return hasil
def tabung(m,a,titik,r0,r1,w,sisi=9,pangkal=0.0):
    """Cincin tersambung sepanjang jalur, jadi tidak patah di tikungan."""
    n=len(titik)-1; u=None; cincin=[]; corak=[a.uniform(.84,1.12) for _ in range(sisi)]
    for i,p in enumerate(titik):
        d=satuan(titik[min(i+1,n)]-titik[max(i-1,0)])
        if u is None: u=satuan(np.cross(d,(0,1,0) if abs(d[1])<.9 else (1,0,0)))
        u=satuan(u-d*float(u@d)); v=np.cross(d,u); t=i/n
        r=(r0+(r1-r0)*t**.8)*(1+pangkal*max(0,1-t*6)**2)
        cincin.append([p+(u*math.cos(k*TAU/sisi)+v*math.sin(k*TAU/sisi))*r*a.uniform(.9,1.1) for k in range(sisi)])
    for i in range(n):
        for k in range(sisi):
            j=(k+1)%sisi
            m.segiempat(cincin[i][k],cincin[i][j],cincin[i+1][j],cincin[i+1][k],warnai(w,corak[k]*a.uniform(.95,1.05)))
def dahan(m,a,p0,p1,r0,r1,w,goyang=.05,angkat=0.0,ranting=3):
    """Satu dahan berkelok dengan anak ranting. Mengembalikan ujung-ujungnya (tempat daun)."""
    t=liuk(a,p0,p1,goyang,14,angkat); tabung(m,a,t,r0,r1,w,8); ujung=[t[-1]]
    arah=satuan(t[-1]-t[0])
    for k in range(ranting):
        i=int(len(t)*a.uniform(.4,.85)); p=t[i]
        s=V(-arah[1],arah[0],0)*(1 if k%2 else -1)
        q=p+satuan(arah*.6+s+V(0,0,a.uniform(.2,.9)))*a.uniform(.14,.26)
        rr=r0+(r1-r0)*i/len(t)
        tabung(m,a,liuk(a,p,q,.025,7),rr*.6,.004,w,5); ujung.append(q)
    return ujung
def akar_rayap(m,a,jauh,r0,w,n,tinggi=.16):
    """Akar permukaan: menebal di pangkal, meliuk, menipis, kadang bercabang."""
    for k in range(n):
        s=k*TAU/n+a.uniform(-.35,.35); p=jauh*a.uniform(.65,1.15)
        t=liuk(a,(0,0,tinggi),(p*math.cos(s),p*math.sin(s),0),.06,16)
        for i,q in enumerate(t): q[2]=max(.004,tinggi*(1-i/16)**2.2+.012*abs(math.sin(i*1.3+s))*(1-i/20))
        tabung(m,a,t,r0,.004,w,7)
        if a.random()<.7:
            i=a.randint(6,10); s2=s+a.choice([-1,1])*a.uniform(.5,1.0); b=t[i]
            tabung(m,a,liuk(a,b,(b[0]+.2*math.cos(s2),b[1]+.2*math.sin(s2),0),.04,9),r0*.4,.003,w,5)
def banir(m,a,jauh,tinggi,w,n,tebal=.014,dasar=.06):
    """Akar papan: sirip tipis yang meliuk, melandai ke tanah."""
    for k in range(n):
        s=k*TAU/n+a.uniform(-.25,.25); p=jauh*a.uniform(.7,1.15); h=tinggi*a.uniform(.7,1.1)
        t=liuk(a,(dasar*.6*math.cos(s),dasar*.6*math.sin(s),0),(p*math.cos(s),p*math.sin(s),0),.055,14)
        samping=V(-math.sin(s),math.cos(s),0); atas=[]
        for i,q in enumerate(t):
            u=i/14; q[2]=.004; atas.append(q+V(0,0,h*(1-u)**2.1+.012*(1-u)))
        for i in range(14):
            te=tebal*(1-i/18); warna=warnai(w,(1.05 if k%2 else .82)*a.uniform(.94,1.06))
            for sisi in (1,-1):
                g=samping*te*sisi
                m.segiempat(t[i]+g*1.8,t[i+1]+g*1.8,atas[i+1]+g*.5,atas[i]+g*.5,warna)
        tabung(m,a,atas,tebal*1.1,.004,warnai(w,1.1),5)
def batang_banir(m,a,jalur,r0,r1,w,n,jauh,tinggi,sisi=72,tingkat=30):
    """Batang dan akar papan dalam SATU permukaan, jadi tidak ada bidang yang saling tindih."""
    total=float(jalur[-1][2])
    sirip=[(k*TAU/n+a.uniform(-.22,.22),jauh*a.uniform(.75,1.12),tinggi*a.uniform(.75,1.12),a.uniform(-.35,.35)) for k in range(n)]
    def pusat(z):
        for p,q in zip(jalur,jalur[1:]):
            if p[2]<=z<=q[2]: return p+(q-p)*((z-p[2])/(q[2]-p[2]+1e-9))
        return jalur[-1]
    cincin=[]
    for i in range(tingkat+1):
        z=total*(i/tingkat)**1.8; c=pusat(z); inti=r0+(r1-r0)*(z/total)**.8; cin=[]
        for j in range(sisi):
            g=j*TAU/sisi; r=inti
            for s,p,h,belok in sirip:
                if z>=h: continue
                turun=1-z/h
                beda=(g-s-belok*turun**2+math.pi)%TAU-math.pi
                r=max(r,inti+p*turun**2.4*math.exp(-(beda/(.13+.16*(1-turun)))**2))
            cin.append(V(c[0]+math.cos(g)*r,c[1]+math.sin(g)*r,z))
        cincin.append(cin)
    corak=[a.uniform(.93,1.07) for _ in range(sisi//3)]
    for i in range(tingkat):
        for j in range(sisi):
            k=(j+1)%sisi
            m.segiempat(cincin[i][j],cincin[i][k],cincin[i+1][k],cincin[i+1][j],warnai(w,corak[j//3]))
    # Akar menjalar menyambung dari ujung tiap sirip, menipis ke tanah.
    for s,p,h,belok in sirip:
        g=s+belok; u=V(math.cos(g),math.sin(g),0); awal=u*(r0+p*.72); awal[2]=.022
        ujung=u*(r0+p+a.uniform(.09,.17)); g2=g+a.uniform(-.4,.4); ujung+=V(math.cos(g2),math.sin(g2),0)*.05
        samping=V(-math.sin(g),math.cos(g),0)*a.uniform(-.03,.03)
        t=[awal+(ujung-awal)*(i/16)+samping*math.sin(math.pi*i/16) for i in range(17)]
        for i,q in enumerate(t): q[2]=max(.005,.022*(1-i/16)**1.5)
        tabung(m,a,t,.028,.003,w,8)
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
    m=Model(); kayu=(114,90,68)
    # Akar tunjang melengkung seperti busur, berlapis.
    for k in range(13):
        s=k*TAU/13+a.uniform(-.25,.25); r=a.uniform(.22,.46); h=a.uniform(.2,.46)
        t=liuk(a,(0,0,h),(r*math.cos(s),r*math.sin(s),0),.028,14,a.uniform(.08,.17))
        tabung(m,a,t,.022,.01,kayu,6)
        if a.random()<.5:
            b=t[7]; tabung(m,a,liuk(a,b,(b[0]+a.uniform(-.14,.14),b[1]+a.uniform(-.14,.14),0),.015,8,.04),.011,.006,kayu,5)
    tabung(m,a,liuk(a,(0,0,.34),(.02,.02,.88),.05,12),.052,.026,kayu,9)
    for c,r in (((0,0,1.02),.28),((-.3,.1,.84),.21),((.3,-.07,.86),.22),((.04,.29,.82),.19),((0,-.28,.88),.19)):
        for i,q in enumerate(dahan(m,a,(0,0,.64),c,.022,.006,kayu,.035,.04,2)):
            rr=r if i==0 else r*.6
            gumpal(m,a,tuple(q),rr,rr*.62,(46,104,60),int(rr*750),.07,.03)
    return m
def ketapang(a):
    m=Model(); kayu=(118,92,68); t=liuk(a,(0,0,0),(0,0,1.28),.035,16); tabung(m,a,t,.078,.02,kayu,10,.4)
    akar_rayap(m,a,.3,.032,kayu,5,.11)
    for z,r,n in ((.52,.55,5),(.88,.43,5),(1.18,.27,4)):
        for k in range(n):
            s=k*TAU/n+z*2+a.uniform(-.25,.25); u=(r*math.cos(s),r*math.sin(s),z+a.uniform(.04,.13))
            for i,q in enumerate(dahan(m,a,t[int(z/1.28*16)],u,.026,.006,kayu,.035,-.04,2)):
                gumpal(m,a,tuple(q),.18 if i==0 else .12,.07,(70,132,44),100 if i==0 else 50,.1,.046)
                if a.random()<.25: gumpal(m,a,tuple(q),.14,.06,(188,92,40),9,.1,.046)
    gumpal(m,a,(0,0,1.34),.18,.09,(82,142,48),130,.1,.046)
    return m
def beringin(a):
    m=Model(); kayu=(134,114,92)
    # Batang majemuk: beberapa batang saling melilit.
    for k in range(6):
        s=k*TAU/6; r=a.uniform(.09,.17)
        t=liuk(a,(r*math.cos(s),r*math.sin(s),0),(.08*math.cos(s+1.9),.08*math.sin(s+1.9),a.uniform(.72,.86)),.045,14)
        tabung(m,a,t,.06,.036,warnai(kayu,a.uniform(.84,1.12)),8,.5)
    akar_rayap(m,a,.5,.045,kayu,9,.2)
    tajuk=[(.55,k*TAU/7+a.uniform(-.25,.25),a.uniform(.86,1.14)) for k in range(7)]+[(.16,a.uniform(0,TAU),1.34)]
    for r,s,z in tajuk:
        for i,u in enumerate(dahan(m,a,(0,0,a.uniform(.62,.82)),(r*math.cos(s),r*math.sin(s),z),.044,.012,kayu,.07,.08)):
            rr=.27 if i==0 else .18
            gumpal(m,a,tuple(u+V(0,0,.05)),rr,rr*.62,(48,110,46),int(rr*850),.065,.028)
    for k in range(24):
        s=a.uniform(0,TAU); r=a.uniform(.24,.6); z=a.uniform(.8,1.0); tanah_=k<5
        b=0 if tanah_ else z-a.uniform(.18,.48)
        p=(r*math.cos(s),r*math.sin(s),z); q=(p[0]+a.uniform(-.07,.07),p[1]+a.uniform(-.07,.07),b)
        tabung(m,a,liuk(a,p,q,.02,12),.007 if tanah_ else .005,.016 if tanah_ else .0025,(154,134,108),5)
    return m
def jati(a):
    m=Model(); kayu=(170,150,124); t=liuk(a,(0,0,0),(.02,.02,1.45),.04,16); tabung(m,a,t,.062,.018,kayu,10,.35)
    akar_rayap(m,a,.2,.022,kayu,5,.08)
    for z,s,r in ((.72,.4,.34),(.9,2.6,.31),(1.04,4.6,.29),(1.2,1.5,.24)):
        u=(r*math.cos(s),r*math.sin(s),z+.24)
        for i,q in enumerate(dahan(m,a,t[int(z/1.45*16)],u,.026,.007,kayu,.05,-.03,2)):
            gumpal(m,a,tuple(q),.17 if i==0 else .12,.12,(104,134,50),90 if i==0 else 50,.11,.056)
    gumpal(m,a,(.02,.02,1.54),.22,.18,(120,144,54),170,.11,.056); gumpal(m,a,(.1,0,1.35),.18,.12,(160,136,62),34,.11,.052)
    return m
def meranti(a):
    m=Model(); kayu=(152,124,100)
    batang_=liuk(a,(0,0,0),(.05,-.02,1.9),.022,18); batang_banir(m,a,batang_,.082,.044,kayu,5,.26,.66)
    for x,y,z in ((0,0,2.18),(-.3,.08,2.0),(.31,-.05,1.97),(.02,.3,1.93),(-.04,-.28,2.02)):
        p=batang_[a.randint(15,18)]
        for i,q in enumerate(dahan(m,a,p,(x,y,z-.06),.032,.009,kayu,.045,.07,2)):
            r=.22 if i==0 else .14
            gumpal(m,a,tuple(q+V(0,0,.04)),r,r*.55,(52,104,54),int(r*800),.07,.03)
    return m
def randu(a):
    m=Model(); kayu=(138,150,114)
    batang_=liuk(a,(0,0,0),(.02,-.02,1.86),.025,18); batang_banir(m,a,batang_,.09,.022,kayu,5,.27,.52)
    for z,r,n in ((.8,.6,4),(1.24,.47,4),(1.62,.3,3)):
        for k in range(n):
            s=k*TAU/n+z*1.7+a.uniform(-.25,.25); p=batang_[int(z/1.86*18)]
            u=(r*math.cos(s),r*math.sin(s),z+a.uniform(.05,.2))
            for i,q in enumerate(dahan(m,a,p,u,.032 if z<1.5 else .022,.007,kayu,.045,-.07,2)):
                gumpal(m,a,tuple(q),.15 if i==0 else .11,.075,(92,146,60),70 if i==0 else 40,.08,.026)
                if a.random()<.5: m.bola(q[0],q[1],q[2]-.11,.022,.022,.058,(190,176,120),6,4); m.batang(q,(q[0],q[1],q[2]-.08),.003,(110,100,60),4)
    gumpal(m,a,(.02,-.02,1.92),.19,.1,(92,146,60),100,.08,.026)
    return m
def durian(a):
    m=Model(); kayu=(112,82,58); t=liuk(a,(0,0,0),(0,0,1.55),.025,16); tabung(m,a,t,.076,.018,kayu,10,.35)
    akar_rayap(m,a,.24,.03,kayu,6,.14)
    for z,r,n in ((.62,.36,5),(.88,.38,5),(1.12,.3,4),(1.35,.22,3)):
        for k in range(n):
            s=k*TAU/n+z*3+a.uniform(-.3,.3)
            for i,q in enumerate(dahan(m,a,t[int(z/1.55*16)],(r*math.cos(s),r*math.sin(s),z+a.uniform(-.03,.07)),.022,.006,kayu,.03,.02,1)):
                gumpal(m,a,tuple(q),.17 if i==0 else .12,.11,(40,94,46),100 if i==0 else 55,.08,.028)
    gumpal(m,a,(0,0,1.58),.15,.14,(40,94,46),110,.08,.028)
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

# ---------- SUMBER PANGAN: buah dan umbi harus terbaca dari jauh ----------
def depan(a,c,rx,rz,turun=0.0):
    """Titik di sisi tajuk yang menghadap pemain."""
    s=a.uniform(-.5,2.1); z=a.uniform(-.75,.35)
    return (c[0]+math.cos(s)*rx*.97,c[1]+math.sin(s)*rx*.97,c[2]+z*rz-turun)
def pohon_buah(a,kayu,daunw,buah,tinggi=.6,r=.46,pucuk=.17,besar=.07):
    m=Model(); t=liuk(a,(0,0,0),(.02,0,tinggi),.035,12); tabung(m,a,t,.085,.05,kayu,10,.4)
    akar_rayap(m,a,.24,.03,kayu,5,.1)
    c=(0,0,tinggi+.42)
    for k in range(5):
        g=k*TAU/5+a.uniform(-.3,.3); u=(r*.62*math.cos(g),r*.62*math.sin(g),c[2]+a.uniform(-.12,.12))
        for i,q in enumerate(dahan(m,a,t[-1],u,.035,.008,kayu,.05,.05,2)):
            rr=r*.55 if i==0 else r*.34
            gumpal(m,a,tuple(q),rr,rr*.75,daunw,int(rr*620),.08,pucuk*.22)
    gumpal(m,a,(0,0,c[2]+.2),r*.55,r*.4,daunw,190,.08,pucuk*.22)
    buah(m,a,c,r)
    return m
def bulat(m,p,rx,rz,w): m.bola(p[0],p[1],p[2],rx,rx,rz,w,9,7); m.batang((p[0],p[1],p[2]+rz*.8),(p[0],p[1],p[2]+rz+.07),.006,(86,110,40),4)
def mangga(a):
    def b(m,a,c,r):
        for i in range(17):
            p=depan(a,c,r,r*.8,.05); bulat(m,p,.04,.056,a.choice([(232,170,36),(240,196,52),(168,176,48)]))
    return pohon_buah(a,(108,84,62),(38,98,44),b,.55,.5)
def rambutan(a):
    def b(m,a,c,r):
        for i in range(9):
            p=depan(a,c,r,r*.75,.03)
            for j in range(5):
                q=(p[0]+a.uniform(-.045,.045),p[1]+a.uniform(-.045,.045),p[2]+a.uniform(-.05,.04))
                m.bola(q[0],q[1],q[2],.03,.03,.032,a.choice([(208,40,40),(226,66,36),(178,28,52)]),7,5)
                for k in range(7): daun(m,a,V(*q),V(a.gauss(0,1),a.gauss(0,1),a.gauss(0,1)),.052,.006,(236,130,60))
    return pohon_buah(a,(116,90,68),(60,124,48),b,.5,.46)
def nangka(a):
    def b(m,a,c,r):
        # Nangka berbuah di batang.
        for x,y,z,u in ((.09,.06,.5,1.0),(.02,.11,.3,.85),(.12,-.01,.22,.7),(.06,.09,.66,.6)):
            m.bola(x,y,z,.075*u,.075*u,.125*u,(164,170,56),10,8)
            for k in range(26):
                g=a.uniform(-.8,2.4); v=a.uniform(-.9,.9); q=math.sqrt(1-v*v)
                m.bola(x+math.cos(g)*q*.074*u,y+math.sin(g)*q*.074*u,z+v*.122*u,.011,.011,.011,(190,188,74),4,3)
    return pohon_buah(a,(126,98,74),(44,104,46),b,.82,.42)
def sukun(a):
    m=Model(); kayu=(128,112,90); t=liuk(a,(0,0,0),(0,0,1.15),.03,14); tabung(m,a,t,.075,.035,kayu,10,.4)
    akar_rayap(m,a,.24,.028,kayu,5,.09)
    for u in ((-.34,.1,1.25),(.34,-.08,1.28),(.08,.34,1.16),(.02,-.3,1.4),(0,0,1.6),(.24,.22,.9)):
        q=dahan(m,a,t[a.randint(9,13)],u,.032,.012,kayu,.04,.05,0)[0]
        for i in range(17):   # daun besar bercangap
            g=i*2.39996; d=V(math.cos(g),math.sin(g),a.uniform(-.35,.55))
            for ge in (-.45,0,.45):
                e=V(d[0]*math.cos(ge)-d[1]*math.sin(ge),d[0]*math.sin(ge)+d[1]*math.cos(ge),d[2])
                daun(m,a,q+satuan(d)*.07,e,.17 if ge==0 else .12,.032,(58,124,50) if i%3 else (88,146,56))
        for k in range(2): bulat(m,(q[0]+a.uniform(.02,.15),q[1]+a.uniform(.06,.17),q[2]-a.uniform(.02,.12)),.06,.066,(176,196,72))
    return m
def durian_buah(a):
    m=durian(a)
    for i in range(12):
        g=-.5+(i%6)*.5+a.uniform(-.15,.15); z=.55+(i//6)*.36+a.uniform(-.1,.14); p=(.37*math.cos(g),.37*math.sin(g),z); m.batang((p[0]*.6,p[1]*.6,p[2]+.1),p,.007,(96,90,40),4)
        m.bola(p[0],p[1],p[2]-.04,.056,.056,.07,(174,160,60),9,7)
        for k in range(30):
            d=satuan(V(a.gauss(0,1),a.gauss(0,1),a.gauss(0,1))); daun(m,a,V(p[0],p[1],p[2]-.04)+d*.048,d,.032,.009,(206,188,78))
    return m
def pisang_buah(a):
    m=pisang(a)
    # Tandan menjuntai di depan batang, dengan jantung pisang di ujungnya.
    puncak=V(.02,.02,.62); turun=liuk(a,puncak,(.28,.27,.2),.008,10,.16); tabung(m,a,turun,.016,.01,(112,140,56),6)
    for j,i in enumerate((4,5,6,7,8)):
        p=turun[i]
        for k in range(7):
            g=k*TAU/7+j*.5; u=p+V(.058*math.cos(g),.058*math.sin(g),-.02)
            tabung(m,a,[u,u+V(.026*math.cos(g),.026*math.sin(g),.035),u+V(.028*math.cos(g),.028*math.sin(g),.085)],.025,.01,(232,196,48) if j>1 else (170,182,56),5)
    p=turun[-1]; m.bola(p[0],p[1],p[2]-.05,.038,.038,.065,(140,44,66),8,6)
    return m
def sagu(a):
    m=Model()
    p=batang_palem(m,a,.72,(.03,-.02),.11,(112,98,72))
    for k in range(12): pelepah(m,a,p,k*TAU/12+a.uniform(-.2,.2),a.uniform(.6,.78),(96,142,62),a.uniform(.55,.9),a.uniform(.2,.34),.17,18)
    # Batang yang sudah ditebang, terbelah, memperlihatkan empulurnya.
    tabung(m,a,[V(.26,.3,.07),V(-.14,.48,.07)],.078,.07,(104,84,60),10)
    tabung(m,a,[V(.25,.305,.11),V(-.13,.475,.11)],.05,.045,(234,214,172),8)
    for x,y in ((.36,.14),(.42,.24)): m.kerucut(x,y,0,.055,.075,.09,(176,138,80),9); m.bola(x,y,.1,.062,.062,.035,(244,234,206),9,4)
    return m
def umbi(m,a,x,y,rx,rz,w,z=.04):
    m.bola(x,y,z,rx,rx*.8,rz,w,9,7)
    for k in range(5):
        g=a.uniform(0,TAU); p=V(x+math.cos(g)*rx*.8,y+math.sin(g)*rx*.6,z+a.uniform(-.02,.03))
        tabung(m,a,liuk(a,p,p+V(math.cos(g)*.06,math.sin(g)*.06,-.025),.012,4),.005,.002,(176,150,112),4)
def gundukan(m,a):
    m.bola(0,0,0,.27,.27,.055,(122,86,56),12,6)
def talas(a):
    m=Model(); gundukan(m,a)
    for k in range(9):
        g=k*2.39996; r=a.uniform(.03,.14); h=a.uniform(.32,.6); t=V(r*2*math.cos(g),r*2*math.sin(g),h)
        tabung(m,a,liuk(a,(r*.3*math.cos(g),r*.3*math.sin(g),.03),t,.015,8),.016,.008,(128,92,116) if k%2 else (126,150,80),5)
        for ge in (-.5,0,.5): daun(m,a,t,V(math.cos(g+ge),math.sin(g+ge),-.55),.28 if ge==0 else .21,.11,(70,140,64) if k%3 else (96,160,72))
    for x,y in ((.2,.14),(.07,.25),(.27,-.01)): umbi(m,a,x,y,.06,.075,(150,108,84),.06); m.kerucut(x,y,.11,.028,.012,.035,(206,150,160),8)
    return m
def uwi(a):
    m=Model(); gundukan(m,a)
    for x,y in ((-.08,-.06),(.06,.05)): tabung(m,a,liuk(a,(x,y,0),(x*.3,y*.3,.9),.012,8),.018,.012,(156,122,78),6)
    for k in range(2):
        jalur=[V(.085*math.cos(i*.55+k*3)*(1-i/60),.085*math.sin(i*.55+k*3)*(1-i/60),i*.033) for i in range(29)]
        tabung(m,a,jalur,.009,.004,(104,128,56),4)
        for i in range(3,29,1):
            g=i*.55+k*3+a.uniform(-.6,.6); p=jalur[i]+V(math.cos(g)*.05,math.sin(g)*.05,0)
            for ge in (-.55,0,.55): daun(m,a,p,V(math.cos(g+ge),math.sin(g+ge),-.35),.09 if ge==0 else .065,.03,(74,138,52) if i%4 else (130,160,60))
    for x,y,u in ((.17,.13,1.0),(.06,.24,.8),(.25,-.02,.75)):
        umbi(m,a,x,y,.08*u,.07*u,(124,78,62),.06*u); m.bola(x+.05*u,y+.04*u,.075*u,.035*u,.035*u,.03*u,(160,74,140),7,5)
    return m
def gembili(a):
    m=Model(); gundukan(m,a)
    tabung(m,a,liuk(a,(0,0,0),(0,0,.5),.02,8),.016,.01,(156,122,78),6)
    for i in range(150):
        s=a.uniform(0,TAU); z=a.uniform(.06,.52); r=a.uniform(.04,.2)*(1.15-z)
        daun(m,a,V(r*math.cos(s),r*math.sin(s),z),V(math.cos(s),math.sin(s),-.4),.085,.038,warnai((88,148,56),a.uniform(.8,1.2)))
    for i in range(11):
        g=a.uniform(-.6,2.3); r=a.uniform(.14,.29); umbi(m,a,r*math.cos(g),r*math.sin(g),.045,.038,a.choice([(192,158,108),(170,132,88)]),.05)
    return m
def suweg(a):
    m=Model(); gundukan(m,a)
    for x,y,h,u in ((-.06,-.05,.55,1.0),(.14,-.16,.34,.65)):
        tabung(m,a,liuk(a,(x,y,0),(x,y,h),.012,8),.034*u,.022*u,(122,148,92),8)
        for i in range(12): m.bola(x+.028*u,y+.02*u,h*(i+1)/14,.012,.012,.016,(208,210,170),5,3)
        for k in range(3):
            g=k*TAU/3+.4; ujung=V(x+math.cos(g)*.26*u,y+math.sin(g)*.26*u,h+.05); tabung(m,a,liuk(a,(x,y,h),ujung,.01,6,.05),.014*u,.004,(110,140,78),5)
            t=liuk(a,(x,y,h),ujung,0,6,.05)
            for i in range(1,7):
                for sisi in (1,-1): daun(m,a,t[i],V(math.cos(g+sisi*.9),math.sin(g+sisi*.9),-.1),.14*u,.034*u,(62,128,58) if sisi>0 else (84,148,66))
    for x,y,u in ((.17,.14,1.0),(.03,.25,.8)):
        umbi(m,a,x,y,.1*u,.062*u,(146,104,70),.06*u); m.kerucut(x,y,.11*u,.03*u,.012*u,.045*u,(214,120,130),8)
    return m
PANGAN_POHON=[('Pisang','buah: tandan',pisang_buah),('Sukun','buah: pesisir, Maluku',sukun),('Nangka','buah: di batang',nangka),('Durian','buah: rimba',durian_buah),
('Mangga','buah: dataran kering',mangga),('Rambutan','buah: dataran basah',rambutan),('Sagu','pati: rawa timur',sagu)]
PANGAN_UMBI=[('Talas','tanah lembap',talas),('Uwi','merambat di ajir',uwi),('Gembili','ladang kering',gembili),('Suweg','bawah naungan',suweg)]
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
        d.text((x,y+46),f'{i+mulai}. {n}',font=F(26),fill='white',anchor='ma',stroke_width=2,stroke_fill=(20,24,14))
        d.text((x,y+76),t,font=F(18),fill=(235,232,190),anchor='ma',stroke_width=2,stroke_fill=(20,24,14))
    k.convert('RGB').save(nama,quality=90)
