"""Actual handheld relics with individual profiles. GUI / dropped-item silhouettes
stay legible via Forge's separate_transforms loader. No renderer required on servers."""
from iconlib import *
PALETTES=[s,g,a,b,l,r,e,n]
DIRECTIONS=('up','down','east','west','south','north')
class Model:
    def __init__(self,key):
        self.key=key
        self.parts=[]
        self.ref={'enamel':N+'enamel/palette','particle':'#enamel'}
    def tile(self,name,u=0,v=0,lum=0):
        if isinstance(name,str):
            result={'texture':'#'+name,'uv':[u,v,u+16,v+16]}
        else:
            i,j=PALETTES.index(name),u
            result={'texture':'#enamel','uv':[2*j+.3,i*2+.3,2*j+1.7,i*2+1.7]}
        if lum:
            result['forge_data']={'block_light':lum,'sky_light':lum,'ambient_occlusion':False}
        return result
    def box(self,x0,y0,z0,x1,y1,z1,p,gain=3,lum=0,rot=0,axis='z',other=None):
        assert -16<=x0<x1<=32 and -16<=y0<y1<=32 and -16<=z0<z1<=32,(x0,y0,z0,x1,y1,z1)
        offsets=[1,-1,-1,0,0,0]
        faces={k:self.tile(p,max(0,min(6,gain+off)),lum=lum) for k,off in zip(DIRECTIONS,offsets)}
        if other:faces.update(other)
        part={'from':[x0,y0,z0],'to':[x1,y1,z1],'faces':faces}
        if rot:
            part['rotation']={'origin':[round((x0+x1)/2,3),round((y0+y1)/2,3),round((z0+z1)/2,3)],'axis':axis,'angle':rot}
        self.parts.append(part)
    def at(self,x,y,z,w,h,d,*args,**kw):
        self.box(round(x-w/2,3),round(y-h/2,3),round(z-d/2,3),round(x+w/2,3),round(y+h/2,3),round(z+d/2,3),*args,**kw)
    def jewel(self,x,y,z,p,sz=1,rotation='y'):
        self.at(x,y,z,2.15*sz,2.15*sz,2.15*sz,p,3,15,45,rotation)
        self.at(x,y,z,1.05*sz,3.7*sz,1.05*sz,p,4,15,45,'y')
        self.at(x,y,z,.48*sz,4.85*sz,.48*sz,p,5,15)
    def finish(self,style='face'):
        def trans(rot,d,sc):return {'rotation':rot,'translation':d,'scale':[sc]*3}
        disp={'fixed':trans([0,180,0],[0,0,0],.85),'ground':trans([0,0,0],[0,2,0],.5)}
        for side,sign in [('righthand',1),('lefthand',-1)]:
            if style=='rod':
                third=trans([0,-90*sign,5*sign],[0,5,.2],.83)
                first=trans([0,-68*sign,9*sign],[1.2,3.1,.7],.72)
            elif style=='book':
                third=trans([44,0,0],[0,2.2,1.8],.64)
                first=trans([2,-23*sign,8*sign],[-.65,3.9,.35],.55)
            else:
                third=trans([12,-12*sign,0],[0,2.4,1.2],.58)
                first=trans([3,-28*sign,1*sign],[-.51,3.62,.9],.55)
            disp['thirdperson_'+side]=third
            disp['firstperson_'+side]=first
        raw=json.loads((M/(self.key+'.json')).read_text(encoding='utf8'))
        assert raw['parent'].startswith('minecraft:item/')
        base={'textures':self.ref,'display':disp,'elements':self.parts,'ambientocclusion':False}
        obj={'loader':'forge:separate_transforms','gui_light':'front','ambientocclusion':False,
             'textures':{'particle':raw['textures']['layer0']},'base':base,'perspectives':{'gui':raw}}
        save_json(M/(self.key+'.json'),obj)
def enamel():
    folder=T/'enamel'
    folder.mkdir(exist_ok=True)
    p=Cell()
    for i,col in enumerate(PALETTES):
        for j,c in enumerate(col):p.rect(j*4,i*4,4,4,c)
    p.im.save(folder/'palette.png')
    p=Cell(64,64)
    p.rect(0,0,64,64,n[1]);p.rect(1,1,62,62,n[2])
    p.rect(2,2,60,60,g[3]);p.rect(3,3,58,58,n[1]);p.rect(5,5,54,54,b[2]);p.rect(6,6,52,52,n[0])
    rng=random.Random(613)
    for i in range(215):
        x,y=rng.randint(6,57),rng.randint(6,57)
        p.p(x,y,rng.choice([n[2],n[2],b[2],b[3],s[3]]))
    for side in (0,1):
        for top in (0,1):
            x,y=4+side*55,4+top*55
            p.tri(g[2],(x,y),(x+7*(1-2*side),y),(x,y+8*(1-2*top)))
            p.jewel(x,y,3,3,g)
    for rad,pal in [(25,g[2]),(20,b[3]),(16,g[3]),(10,a[2])]:p.c(32,32,rad,pal,1)
    for i in range(60):
        u=i*tau/60
        p.p(32+round(22*cos(u)),32+round(22*sin(u)),g[5] if i%5==0 else n[3])
    p.halo(32,32,27,10,.23,g[4]);p.halo(32,32,27,10,-.23,g[5])
    p.star(32,32,20,a)
    p.jewel(32,32,6,16,g);p.jewel(32,32,4,13,a);p.spark(32,32,9,s)
    p.im.save(folder/'frontispiece.png')
def codex():
    m=Model('liber')
    m.ref['cover']=N+'enamel/frontispiece'
    m.box(2.5,1.4,6.75,13.5,14.6,9.25,g,5)
    m.box(2,1,6,14,15,6.75,n,2,other={'north':m.tile("cover",lum=5)})
    m.box(2,1,9.25,14,15,10,n,2,other={'south':m.tile("cover",lum=9)})
    m.box(1.6,.9,5.94,2.7,15.1,10.06,b,1)
    for z in [7.15,7.72,8.42,8.95]:
        m.box(2.66,1.37,z,13.54,14.63,z+.10,g,3)
    for y in (1.45,3.65,12.35,14.55):
        m.at(2.16,y,8,1.3,.47,4.36,g,4)
    for y in [1.53,14.47]:
        m.at(13.5,y,8,1.25,1.18,4.18,g,4)
        m.at(13.5,y,10.16,.6,.6,.20,a,3,10,45)
        m.at(13.5,y,5.84,.6,.6,.20,a,3,10,45)
    m.at(13.95,8,8,.75,1.7,4.28,g,3)
    for direction in [-1,1]:
        z=8+2*direction
        m.at(8,8,z+.08*direction,2.3,2.3,.16,g,4,9,45)
        m.at(8,8,z+.22*direction,1.35,1.35,.17,a,4,15,45)
        m.at(8,8,z+.35*direction,.25,3.21,.15,s,5,15)
    m.box(6,-1.2,7.6,7.5,1.5,7.9,b,2)
    m.at(6.75,-.6,8,.65,.65,.2,g,4,3,45)
    m.finish('book')
def wand(k):
    m=Model(['time_wand','phase_wand'][k])
    p,pal=([a,s],[l,g])[k]
    m.at(8,5.5,8,1.15,15,1.15,n,2,0,45,'y')
    m.at(8,3,8,1.5,6,1.5,g if k else b,1)
    for yy in [-1.3,.2,1.15,5.2,6,10.5,12.3]:
        m.at(8,yy,8,1.74,.43,1.74,g,4,3)
    for xx in [7.35,8.65]:m.at(xx,8.27,8,.35,3.6,.35,pal,4)
    m.jewel(8,-1.7,8,p,.58)
    m.at(8,12.82,8,2,.8,2,g,4,3,45,'y')
    for side in [-1,1]:
        m.at(8+1.71*side,13.94,8,4.6,.83,.94,pal,4,2,22.5*side)
        m.at(8+3.81*side,16.42,8,.92,3.87,.94,pal,3,4,side*22.5 if k else 0)
        m.at(8+(2.94 if k else 3.8)*side,18.4,8,.86,1.69,.77,g,4,4,45*side if k else -22.5*side)
        m.at(8+2.83*side,14.42,8,.9,.9,1.23,p,4,14,45)
    m.jewel(8,16.85,8,p,1.14,'z')
    for z in [7.19,8.81]:m.at(8,13.28,z,1.75,1.75,.55,g,4,8,45)
    for z in [6.81,9.19]:m.at(8,13.28,z,1.12,1.12,.31,p,4,15,45)
    if k:
        m.at(8,20.5,8,1.34,1.34,1.34,l,4,15,45)
    else:
        m.at(8,20.43,8,.41,1.2,.41,a,5,15,45,'y')
    m.finish('rod')
def hourglass(k):
    m=Model('hourglass_'+str(k+1))
    p=[g,a,l][k]
    pal=[g,s,g][k]
    for dir in [-1,1]:
        m.at(8,8+6.45*dir,8,10,.8,7,pal,3)
        m.at(8,8+6.97*dir,8,8.9,.27,6,pal,4)
        m.at(8,8+5.75*dir,8,8,.7,5,n,3)
        m.at(8,8+5.83*dir,8,2.1,1.17,8,pal,4)
        for j in range(4):
            rad=4.7-j
            m.at(8,8+dir*(4.79-j*.95),8,rad,.91,rad,p,3+j//2,10,45,'y')
        for z in [4,12]:m.at(8,8+6.12*dir,z,.94,.94,.22,p,3,12,45)
        for d in [-1,1]:
            m.at(8+dir*4.12,8,8+d*2.18,.74,12.21,.74,pal,3)
            if k:m.at(8+dir*4.12,8,8+d*2.18,1.24,1.54,1.24,p,3,11,45)
            if k==2:m.at(8+dir*4.12,8,8+d*2.18,1.37,.34,1.37,g,4)
    m.at(8,8,8,.6,3.1,.6,p,5,15)
    m.finish()
def orbit(m,x,y,z,rad,w,p,axis=0,tilt=0):
    for i in range(8):
        u=tau*i/8
        dx,dy=cos(u)*rad,sin(u)*rad
        coords=(x+dx,y+dy,z+tilt*dx) if axis==0 else (x+dx,y+tilt*dy,z+dy)
        m.at(*coords,*([w,w,w] if i%2==0 else [w*1.15]*3),p,4,6,45)
        # Links of the eight-sided hoop, true 22.5 degree bevels.
        angle=-22.5-i*45 if axis else 22.5+i*45
        vertical=False
        while angle>45:angle-=90;vertical=not vertical
        while angle< -45:angle+=90;vertical=not vertical
        dx,dy=rad*(cos(u)+cos(u+pi/4))*.5,rad*(sin(u)+sin(u+pi/4))*.5
        length=rad*.76
        w1,h1=(length,w*.53) if vertical else (w*.53,length)
        if axis:m.at(x+dx,y,z+dy,w1,w*.48,h1,p,4,5,angle,'y')
        else:m.at(x+dx,y+dy,z,w1,h1,w*.52,p,4,5,angle)
def stellar(key,k):
    m=Model(key)
    p=[a,l,g,a,b][k]
    if k<2:
        m.jewel(8,8,8,p,2.46,'z')
        if k==0:orbit(m,8,8,8,6.28,1.12,g,1)
        else:
            m.at(4,6,8,1.48,6,1.5,b,3,12,22.5);m.at(12,6,8,1.48,6,1.5,l,3,12,-22.5)
    else:
        orbit(m,8,8,8,6.75,1.05,g,0)
        orbit(m,8,8,8,5.92,.91,s,1)
        if k==3:orbit(m,8,8,8,4.82,.65,a,0)
        m.jewel(8,8,8,p,1.78,'z')
        m.at(8,8,8.18,9.13,.39,.61,s,5,15)
        for ang in [-45,45]:
            m.at(8,8,8,.5,6.51,.71,a if k!=4 else l,3,14,ang)
    m.finish()
def build():
    enamel();codex()
    for k in [0,1]:wand(k)
    for k in range(3):hourglass(k)
    for k,key in enumerate(('time_crystal','void_crystal','star_core','astrolabe','eternity')):stellar(key,k)
