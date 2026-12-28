"""Procedural star maps and vellum. All coordinates are generated in this file."""
from pathlib import Path
import random, math
import numpy as np
from PIL import Image,ImageDraw,ImageFilter
from math import cos,sin,tau,pi,atan2,sqrt
RES=Path(__file__).resolve().parents[2]/'src/main/resources/assets/underneathtime/textures'
OUT=RES/'gui'
OUT.mkdir(exist_ok=True,parents=True)
def noise(w,h,n,m,rng):
    f=Image.fromarray(rng.standard_normal((m,n)).astype('f'))
    return np.asarray(f.resize((w,h),Image.Resampling.BICUBIC))
def unit(a):
    return np.clip(a,0,1)
def tint(a,col):
    return a[...,np.newaxis]*np.array(col,np.float32)
def rgba(a):
    return Image.fromarray(np.clip(a,0,255).astype('uint8'))
def color(s,a):
    return tuple(bytes.fromhex(s))+(int(min(255,max(0,a))),)
def sky(w,h,seed=83017):
    rng=np.random.default_rng(seed)
    rnd=random.Random(seed)
    r=rnd.random
    y,x=np.mgrid[0:h,0:w].astype('f')
    x/=w
    y/=h
    layers=[noise(w,h,2<<i,2<<i,rng) for i in range(9)]
    field=sum(layer*.68**i for i,layer in enumerate(layers))
    dust=sum(layer*.72**(i-2) for i,layer in enumerate(layers[2:],2))
    v=y+.48*x+.12*np.sin(5*x)+.081*field
    near=np.exp(-((v-.63)/.18)**2)
    glow=np.exp(-((v-.76)/.43)**2)
    plume=unit(.5+.22*field+.19*dust)
    thin=unit(.47+.22*dust+.24*layers[4])
    horizon=np.exp(-((y-.93)/.19)**2)*unit(.69+.25*layers[1]+.12*dust)
    blue=unit(.62+.42*np.sin(tau*x+.98)+.2*field)
    light=rng.standard_normal((h,w)).astype('f')
    a=np.full((h,w,3),(5,10,30),dtype='f')
    a+=tint(light,[1.5,1.8,1.8])+tint(unit(.6+.22*field),[6,11,24])
    a+=tint((glow*(.19+.8*plume))*(1-blue),[76,38,114])
    a+=tint((glow*(.26+.85*plume))*blue,[7,60,102])
    a+=tint(glow*thin*(.35+.3*plume),[24,24,54])
    a+=tint(near*plume*(.12+thin),[39,69,83])+tint(near*thin*thin*plume*plume,[103,109,126])
    a+=tint(horizon,[31,34,75])
    a*=1-tint(unit(((x-.5)**2*2.4+(y-.52)**2*2)*.37),[.95,.87,.66])
    # Sparse clusters in the milky way, with occasional lens spikes
    for i in range(int(w*h*.019)):
        px,py=rnd.randrange(w),rnd.randrange(h)
        if i>5000 and r()>near[py,px]: continue
        b=6+116*r()**3
        a[py,px]+=b*np.array((.87,.92,1))
    for i in range(int(w*h/700)):
        px,py=rnd.randrange(w),rnd.randrange(h)
        t=r()**6
        if (0<w*.2<px<w*.8 and h*.18<py<h*.82): t*=.75
        sz=int(2+24*t)
        l,u=max(0,px-sz),max(0,py-sz)
        b,d=min(w,px+sz+1),min(h,py+sz+1)
        yy,xx=np.mgrid[u:d,l:b].astype('f')
        yy-=py
        xx-=px
        f=(xx*xx+yy*yy)
        light=np.exp(-f/(.7+2.7*t))*(.36+.81*r())+np.exp(-f/(4+sz*sz*.36))*.16*t
        if t>.68:
            light+=np.exp(-np.abs(yy)*3-abs(xx)*.26)*.76+np.exp(-abs(xx)*3-abs(yy)*.183)*.76
        a[u:d,l:b]+=tint(light,rnd.choice(((119,184,255),(128,201,255),(255,218,181),(204,209,255))))
    return rgba(a)
def parchment(w,h):
    seed=9022
    rng=np.random.default_rng(seed)
    y,x=np.mgrid[0:h,0:w].astype('f')
    x/=w;y/=h
    fibers=rng.standard_normal((h,w)).astype('f')
    pulp=noise(w,h,8,7,rng)*.7+noise(w,h,32,32,rng)*.42+noise(w,h,92,101,rng)*.35
    shade=unit((.5-np.minimum.reduce([x,y,1-y,1-x]))**14*16100+.025*pulp)
    a=np.full((h,w,3),(240,230,203),dtype='f')
    a+=tint(pulp,[3,4,5])+tint(fibers,[3.25,3.65,4])+tint(noise(w,h,7,h,rng),[.9,1,1])
    a-=tint(shade,[27,34,43])+tint(np.abs((x-.5)*2)**5,[8,11,15])
    return rgba(a)
def glow(w=128):
    y,x=np.mgrid[0:w,0:w].astype('f')
    x=(x+.5)*2/w-1;y=(y+.5)*2/w-1
    r=x*x+y*y
    f=np.exp(-r*7)*.3+np.exp(-r*18)*.5+np.exp(-r*56)*.21
    rgba(np.dstack([np.full((w,w,3),255,'f'),unit(f)*255])).save(OUT/'bloom.png')
    flare=f*.63+np.exp(-r*125)*.94+np.exp(-abs(x)*51-abs(y)*3.5)*1.33+np.exp(-abs(y)*58-abs(x)*4.9)*1.28+np.exp(-abs(abs(y)-abs(x))*67-(abs(x)+abs(y))*6.7)
    rgba(np.dstack([np.full((w,w,3),255,'f'),unit(flare)*255])).save(OUT/'lumen.png')
# 2x antialiased strokes on original artwork with GUI-space coordinates
class Pen:
    def __init__(self,w,h,scale=4,base=None):
        self.s=scale
        self.img=Image.new('RGBA',(int(scale*w),int(scale*h)),base)
        self.d=ImageDraw.Draw(self.img)
    def pts(self,points):
        return [(int(round(x*self.s)),int(round(y*self.s))) for x,y in points]
    def stroke(self,col,weight,*points):
        self.d.line(self.pts(points),col,max(1,round(self.s*weight)),joint="curve")
    def fill(self,col,*points):
        self.d.polygon(self.pts(points),col)
    def poly(self,col,w,*points):
        self.stroke(col,w,*points,points[0])
    def oval(self,x,y,rx,ry,col,w=0,start=0,end=360):
        b=self.pts([(x-rx,y-ry),(x+rx,y+ry)])
        if w:self.d.arc(b,start,end,fill=col,width=max(1,round(w*self.s)))
        else:self.d.ellipse(b,fill=col)
    def circ(self,x,y,r,col,w=0,start=0,end=360):
        self.oval(x,y,r,r,col,w,start,end)
    def rh(self,x,y,rx,ry,col,w=0):
        p=[(x-rx,y),(x,y+ry),(x+rx,y),(x,y-ry)]
        if w:self.poly(col,w,*p)
        else:self.fill(col,*p)
    def star(self,x,y,r,col,n=4,hole=.28,ang=0,squash=1):
        self.fill(col,*[(x+cos(i*pi/n+ang)*r*(hole if i%2 else 1)*squash,y+sin(i*pi/n+ang)*r*(hole if i%2 else 1)) for i in range(n*2)])
    def bezier(self,col,w,a,b,c,d):
        self.stroke(col,w,*[tuple((1-t)**3*a[l]+3*t*(1-t)**2*b[l]+3*t*t*(1-t)*c[l]+t**3*d[l] for l in range(2)) for t in [i/24 for i in range(25)]])
    def output(self,name,down=2):
        self.done(down).save(OUT/(name+'.png'))
    def done(self,down=2):
        return self.img.resize((self.img.width//down,self.img.height//down),Image.Resampling.LANCZOS)
if __name__=="__main__":
    sky(1536,864).save(OUT/'firmament.png')
    parchment(656,480).save(OUT/'vellum.png')
    glow()
