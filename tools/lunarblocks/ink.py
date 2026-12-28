"""Original pixel and stonework primitives. All material starts as a blank canvas."""
from __future__ import annotations

import colorsys
import math
import random
from functools import lru_cache

from PIL import Image, ImageDraw

TAU = math.tau
# Dark outlines, blue-black basalt, moonstone, gilt and three cuts of crystal.
K, DEEP, INK, IND, REEF, DUSK, IRIS, HAZE = '#050b20','#0a1028','#101a39','#162748','#21385e','#374b73','#53658a','#7588a7'
FROST, VEIL, CLOUD, SILVER, MOON, MILK = '#667caa','#91a4ca','#b2c4e0','#d0def2','#eef4ff','#fffdfa'
BRONZE, HONEY, GOLD, GOLDHI, PALE = '#674533','#a87b49','#d8b77c','#ffe1a4','#fff4cc'
WATER, SEA, AQUA, ICE, ELECTRIC, FLARE = '#123d69','#1c77a2','#3ab9de','#83dfff','#b9faff','#f1ffff'
VINE, MIST, LILAC, MAUVE, ROSE, PEACH = '#473a7e','#7366b5','#a294e3','#c5bafc','#e5abda','#ffbd98'
CLEAR = (0,0,0,0)
PAPER=(K, DEEP, INK, IND, REEF, DUSK, IRIS, HAZE, VEIL, CLOUD, SILVER, MOON, MILK)
GLD=(K, BRONZE, HONEY, GOLD, GOLDHI, PALE)
MARBLE=(DUSK, FROST, VEIL, CLOUD, SILVER, MOON, MILK)
STONE=(K, DEEP, INK, IND, REEF, DUSK, IRIS)
BLUE=(DEEP, WATER, SEA, AQUA, ICE, ELECTRIC, FLARE)
AMETHYST=(INK, VINE, MIST, LILAC, MAUVE, '#e4dcff', FLARE)
EMBER=(DEEP,'#642b52','#a64a56','#ec7859','#ffb264','#ffe7a4',MILK)

@lru_cache(maxsize=8192)
def rgb(value):
    if isinstance(value,tuple):
        return value[:3]
    value=value.lstrip('#')
    return tuple(int(value[i:i+2],16) for i in (0,2,4))


def sat(v):
    return max(0,min(255,round(v)))


def mix(a,b,t=.5):
    t=max(0,min(1,t))
    return tuple(sat(x+(y-x)*t) for x,y in zip(rgb(a),rgb(b)))


def tint(c,f):
    return tuple(sat(x+f) for x in rgb(c))


def ramp(p,t):
    at=max(0,min(1,t))*(len(p)-1)
    i=int(at)
    return mix(p[i],p[min(i+1,len(p)-1)],at-i)


def point(x,y,r,turn=0):
    a=turn*TAU
    return (x+r*math.sin(a), y-r*math.cos(a))


def arcpts(x,y,r,a=0,b=1,q=32):
    return [point(x,y,r,a+(b-a)*i/q) for i in range(q+1)]


def circular(x,y,r,n,angle=0):
    return [point(x,y,r,i/n+angle)for i in range(n)]


def iround(n):
    return math.floor(n+.5)


def xy(p):
    return tuple(iround(t) for t in p)


def coords(pts):
    return [xy(p) for p in pts]


def octagon(x1,y1,x2,y2,d=2):
    return [(x1+d,y1),(x2-d,y1),(x2,y1+d),(x2,y2-d),
            (x2-d,y2),(x1+d,y2),(x1,y2-d),(x1,y1+d)]


class Sheet:
    def __init__(self,n=32,color=CLEAR):
        self.img=Image.new('RGBA',(n,n)if isinstance(n,int)else n,color)
        self.draw=ImageDraw.Draw(self.img)
        self.w,self.h=self.img.size

    def dot(self,x,y,c):
        self.draw.point(xy((x,y)),fill=c)

    def l(self,pts,c,w=1):
        self.draw.line(coords(pts),fill=c,width=w)

    def poly(self,pts,c,edge=None):
        self.draw.polygon(coords(pts),fill=c,outline=edge)

    def circle(self,x,y,r,c,edge=None):
        self.draw.ellipse(xy((x-r,y-r,x+r,y+r)),fill=c,outline=edge)

    def rect(self,a,b,c,d,color,edge=None):
        self.draw.rectangle(xy((a,b,c,d)),fill=color,outline=edge)

    def diamond(self,x,y,w,h,c,edge=None):
        self.poly([(x,y-h),(x+w,y),(x,y+h),(x-w,y)],c,edge)

    def chamfer(self,a,b,c,d,z,fill,edge=None):
        self.poly(octagon(a,b,c,d,z),fill,edge)

    def ring(self,x,y,r,c,fill=None,w=1):
        self.draw.ellipse(xy((x-r,y-r,x+r,y+r)),fill=fill,outline=c,width=w)

    def arc(self,x,y,r,a,b,c,w=1):
        self.l(arcpts(x,y,r,a,b,round(max(2,r*7*abs(a-b)))),c,w)

    def star(self,x,y,rx,ry,p=BLUE,arms=8,phase=0.):
        # A deliberately faceted windrose. Alternating rays are shorter.
        for i in range(arms):
            theta=(i/arms+phase)*TAU
            stride=TAU/arms
            def uv(t,s):return (x+rx*s*math.sin(t),y-ry*s*math.cos(t))
            tip=uv(theta,.73 if arms==8 and i%2 else 1)
            a,b=uv(theta-stride*.5,.25),uv(theta+stride*.5,.25)
            self.poly([(x,y),a,tip],p[-2 if i%2==0 else -3])
            self.poly([(x,y),b,tip],p[-3 if i%2==0 else -4])
        if rx>=5:self.diamond(x,y,rx*.22,ry*.22,p[-2])
        self.dot(x,y,p[-1])

    def jewel(self,x,y,rx,ry,p=BLUE):
        # A tall hexagonal, table-cut sapphire.
        outline=[(x,y-ry),(x+rx,y-ry*.23),(x+rx,y+ry*.33),
                 (x,y+ry),(x-rx,y+ry*.33),(x-rx,y-ry*.23)]
        self.poly(outline,p[0])
        ins=[(x+(a-x)*.86,y+(b-y)*.86)for a,b in outline]
        for i,n in enumerate([4,2,1,3,4,5]):
            self.poly([ins[i],ins[(i+1)%6],(x,y-ry*.12)],p[n])
        self.diamond(x,y-ry*.12,max(1,rx*.38),max(1,ry*.43),p[3])
        self.l([(x-rx*.4,y-ry*.5),(x,y-ry*.68),(x+rx*.24,y-ry*.3)],p[5])
        self.dot(x-rx*.52,y-ry*.34,p[-1])

    def rays(self,x,y,r,inner,n,c,a=0):
        for i in range(n):
            self.l([point(x,y,inner,a+i/n),point(x,y,r,a+i/n)],c)

    def glow(self,x,y,r,c,gain=.6):
        pix=self.img.load()
        rr=r*r
        for i in range(max(0,int(x-r)),min(self.w,iround(x+r)+1)):
            for j in range(max(0,int(y-r)),min(self.h,iround(y+r)+1)):
                d=((i-x)**2+(j-y)**2)/rr
                if d<1:
                    old=pix[i,j]
                    pix[i,j]=(*mix(old,c,(1-d)**3*gain),old[3])

    def vein(self,y,x=0,shade=1,rng=None):
        rng=rng or random.Random(91)
        for _ in range(self.w*2):
            if not (0<=x<self.w and 0<=y<self.h):break
            c=self.img.getpixel((x,y))
            self.dot(x,y,tint(c,-shade*rng.choice((2,5,6,7,9))))
            if y>0:
                self.dot(x,y-1,tint(self.img.getpixel((x,y-1)),shade*3))
            x+=1;y+=rng.choice((-1,0,0,0,1,1,1))


def slab(n=32,style='luna',seed=17):
    q=Sheet(n)
    rnd=random.Random(seed)
    a,b,rough,lines={
        'luna':('#f1f6ff','#c9d6ed',3,6),
        'mist':('#c9d5f1','#8fa6c9',4,5),
        'noct':('#233251','#111a34',3,4),
        'midnight':('#151f3e','#090f24',2,3),
        'auric':('#e8c685','#a17646',5,3),
        'violet':('#514875','#282244',4,5),
        'verdigris':('#1a6182','#142441',3,5),
    }[style]
    pix=q.img.load()
    for y in range(n):
        for x in range(n):
            d=.08+.84*(.85*y+.15*x)/n
            d+=.06*math.sin((y+x)*TAU/n)+.07*math.sin((y*3-x*2)*TAU/n)
            v=rnd.randrange(-rough,rough+1)
            pix[x,y]=(*tint(mix(a,b,d),v),255)
    for i in range(lines):
        q.vein(rnd.randrange(n),0,1,rnd)
        if rnd.random()<.6:q.vein(rnd.randrange(n),rnd.randrange(n//2,n),1,rnd)
    return q


def triangle_bevel(q,x,y,sx,sy,col,light,shadow):
    q.poly([(x,y),(x+sx,y),(x,y+sy)],col)
    q.l([(x+sx,y),(x,y),(x,y+sy)],light)
    q.l([(x+sx,y),(x,y+sy)],shadow)


def rim(q,x,y,r,colors=GLD,inside=INK,edges=8,a=.0625):
    p=colors
    for rr,col in [(r,p[0]),(r-1,p[3]),(r-2,p[2]),(r-3,inside)]:
        if rr>0:q.poly(circular(x,y,rr,edges,a),col)
    q.l([point(x,y,r-1,a+i/edges)for i in range(-edges//3,1)],p[-2])


def border(q,size,colors=MARBLE,offset=0,d=3):
    p=colors
    for i,col in enumerate([p[0],p[4],p[3],p[1]]):
        m=offset+i
        cut=max(1,d-i)
        ring=octagon(m,m,size-1-m,size-1-m,cut)
        q.l(ring+ring[:1],col)
        if i==1:q.l([ring[6],ring[7],ring[0],ring[1]],p[-1])


def sweep(q,x,y,r,step,colors=BLUE,span=.2,scale=1.):
    for i in range(5):
        a=step+span*(i/5-.9)
        q.arc(x,y,r,a,a+span/5,colors[1+i])
    u,v=point(x,y,r,step)
    q.star(u,v,scale*2.5,scale*2.5,colors,4)


def centered_gradient(n,pal):
    im=Sheet(n)
    v=(n-1)/2
    pix=im.img.load()
    for x in range(n):
        for y in range(n):
            t=(v-math.hypot(x-v,y-v))/v
            pix[x,y]=(*ramp(pal,t),255)
    return im


def palette_from_hue(h):
    c=colorsys.hls_to_rgb(h,.52,.69)
    col=tuple(sat(i*255)for i in c)
    return [DEEP,mix(col,DEEP,.56),mix(col,INK,.28),col,mix(col,MOON,.42),mix(col,MILK,.76),FLARE]
