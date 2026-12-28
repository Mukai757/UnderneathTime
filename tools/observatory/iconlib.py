"""Tiny enamel-work renderer for 32px pixel art, without font or source-image dependencies."""
from sky import RES
import os,random,json
from math import pi,tau,cos,sin,hypot,atan2,floor
from PIL import Image,ImageDraw
from pathlib import Path
T=RES/'item'
M=RES.parent/'models/item'
F=T/'constellation'
F.mkdir(exist_ok=True)
N='underneathtime:item/'
def ramp(code):
    return ['#'+col for col in code.split()]
D='#090f28'
W='#fcffff'
s=ramp("1c2949 344675 647eab 96b8de ccdffe f1f5ff ffffff")
g=ramp("4f3540 875641 bb8047 e3ad55 fbd784 fff0b2 fffff2")
a=ramp("172958 225693 238ec6 46cef1 90f4ff c8feff ffffff")
b=ramp("201749 363888 555dd5 789dfc b5caff e1eaff ffffff")
l=ramp("311d57 5c389d 8f5bd7 b993fa e2c3ff f2e7ff ffffff")
r=ramp("451d41 7b315e c74e75 f38188 ffae8e ffdcb2 fff7eb")
e=ramp("102d51 225b7d 2798a1 35d9c0 80ffde cfffe9 ffffff")
n=ramp("0b1230 121d49 1d3168 33518e 4c75bb 80b1f3 e1eeff")
def save_json(path,data):
    path.write_text(json.dumps(data,indent=2,ensure_ascii=False)+'\n',encoding='utf-8')
class Cell:
    def __init__(self,w=32,h=32):
        self.im=Image.new("RGBA",(w,h))
        self.x=ImageDraw.Draw(self.im)
    def p(self,x,y,col):
        self.x.point((round(x),round(y)),col)
    def rect(self,x,y,w,h,col):
        self.x.rectangle((x,y,x+w-1,y+h-1),fill=col)
    def line(self,col,*pts,w=1):
        self.x.line([(round(x),round(y)) for x,y in pts],col,width=w,joint='curve')
    def tri(self,col,*pts,edge=None):
        self.x.polygon([(round(x),round(y)) for x,y in pts],col,outline=edge)
    def oval(self,x,y,rx,ry,col,ring=0,arc=(0,360)):
        bounds=(x-rx,y-ry,x+rx,y+ry)
        if ring:self.x.arc(bounds,*arc,col,width=ring)
        else:self.x.ellipse(bounds,col)
    def c(self,x,y,rad,col,w=0,arc=(0,360)):
        self.oval(x,y,rad,rad,col,w,arc)
    def spark(self,x,y,size=3,p=a):
        self.line(p[3],(x-size+1,y),(x+size-1,y))
        self.line(p[4],(x,y-size),(x,y+size))
        if size>=3:
            for dx in (-1,1):
                self.line(p[4],(x+dx,y-1),(x+dx,y+1))
        if size>=4:
            self.line(p[5],(x,y-2),(x,y+2))
            self.line(p[5],(x-1,y),(x+1,y))
        self.p(x,y,W)
    def jewel(self,x,y,rx,ry,p=a):
        self.tri(p[2],(x-rx,y),(x,y-ry),(x+rx,y),(x,y+ry))
        self.tri(p[3],(x,y-ry),(x-rx,y),(x,y+ry))
        self.tri(p[4],(x,y-ry),(x-rx,y),(x,y))
        self.tri(p[1],(x+rx,y),(x,y+ry),(x,y))
        self.line(p[5],(x,y-ry),(x,y+ry-1))
        self.line(p[4],(x-rx,y),(x+rx,y))
        self.p(x,y,W)
    def rim(self,x,y,rad,p=g,z=3,base=n):
        self.c(x,y,rad,D)
        self.c(x,y,rad-1,p[2])
        self.c(x,y,rad-1,p[4],2,(165,335))
        self.c(x,y,rad-2,p[5],1,(357,121))
        self.c(x,y,rad-2,p[6],1,(184,272))
        self.c(x,y,rad-z,p[0])
        self.c(x,y,rad-z-1,base[0])
        self.c(x,y+1,rad-z-2,base[1])
        self.c(x-1,y-1,rad-z-2,base[3],1,(185,333))
        self.c(x,y,rad-z-1,base[2],1,(25,127))
    def halo(self,x,y,rx,ry,angle,col,gap=0,end=360,w=1):
        fx,fy=cos(angle),sin(angle)
        self.line(col,*[(x+rx*cos(t*pi/180)*fx-ry*sin(t*pi/180)*fy,y+rx*cos(t*pi/180)*fy+ry*sin(t*pi/180)*fx) for t in range(gap,end+1,3)],w=w)
    def star(self,x,y,rad,p=a):
        def pt(u,rr):return (x+round(sin(u*pi/4)*rr),y-round(cos(u*pi/4)*rr))
        for u in range(8):
            size=rad if u%2==0 else round(rad*.74)
            self.tri(p[(4,2,2,4,3,2,4,4)[u]],pt(u,size),pt(u-.5,rad*.36),(x,y))
            self.tri(p[(2,3,4,2,1,4,2,1)[u]],pt(u,size),pt(u+.5,rad*.36),(x,y))
        self.jewel(x,y,round(rad*.33),round(rad*.4),p)
    def orb(self,x,y,rad,p=a):
        for i,k in enumerate([0,2,1,2,2,3,3]):
            if rad-i<1:break
            self.c(x-(i>3),y-(i>3),rad-i,p[k])
        self.c(x,y,rad-1,p[3],1,(168,324))
        self.c(x,y,rad-2,p[4],1,(185,264))
        self.c(x,y,rad-3,p[3],1,(19,86))
        self.c(x-rad//2,y-rad//2,1,p[5])
        self.p(x-rad//2-1,y-rad//2,W)
    def finish(self,border=True):
        if not border:return self.im
        o=Image.new('RGBA',self.im.size)
        px=self.im.load(); op=o.load()
        w,h=o.size
        for y in range(h):
            for x in range(w):
                if px[x,y][3]>0:op[x,y]=px[x,y]
                elif any(0<=x+i<w and 0<=y+j<h and px[x+i,y+j][3] for i,j in ((1,0),(-1,0),(0,-1),(0,1))):
                    op[x,y]=(9,15,39,255)
        return o
def sprite(key,func,hand=False,frames=0,delay=3):
    img=func(0).finish()
    assert img.size==(32,32) and img.getbbox() is not None
    img.save(T/(key+'.png'))
    texture=N+key
    if frames:
        out=Image.new('RGBA',(32,32*frames))
        for j in range(frames):
            frame=func(j/frames).finish()
            out.paste(frame,(0,j*32))
        out.save(F/(key+'.png'))
        save_json(F/(key+'.png.mcmeta'),{'animation':{'interpolate':True,'frametime':delay}})
        texture=N+'constellation/'+key
    model={'parent':'minecraft:item/'+('handheld' if hand else 'generated'),'textures':{'layer0':texture}}
    save_json(M/(key+'.json'),model)
    return img
def sheet(images,path=None,cols=10,zoom=3):
    size=40
    out=Image.new('RGB',(size*cols,size*((len(images)+cols-1)//cols)),'#09122a')
    d=ImageDraw.Draw(out)
    for i,im in enumerate(images):
        x,y=(i%cols)*size,(i//cols)*size
        d.rectangle((x+1,y+1,x+39,y+39),fill=('#1d3052','#182748')[(x//size+y//size)%2])
        out.paste(im,(x+4,y+4),im)
    out.resize((out.width*zoom,out.height*zoom),Image.Resampling.NEAREST).save(path or T.parents[2]/'gallery.png')
