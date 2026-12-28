"""Thirty-eight physical blocks: this file constructs the twenty-six engine shapes.

The default north-facing front is z=0. Every machine remains inside the original
16³ collision envelope. Geometry is layered; shallow apertures keep the full-cube
interactions intuitive. No custom loader or client dependency is needed.
"""
from __future__ import annotations
import math
from shape import *

GROUND='bottom'
MIST=VEIL
PLINTH=band(1)
LIGHT=band(0)
FILIGREE=band(2)
GILT=band(4)
FIN=band(5)
RIBBON=band(7)
DARK='dark_machine'
CUT=tex(ARMS,(2,0,14,16))
STRIP=tex(ARMS,(6,0,10,16))
PAIRS=((2,2),(2,14),(14,2),(14,14))
GEMS=(FACET,FACET,'lun_opal','lun_citrine','lun_opal',FACET)
FLAMES=('lun_citrine','lun_citrine',FACET,'lun_opal','lun_opal',FACET)


def xyspin(a,x,y,z):
    return ('z',a,(x,y,z))


def yzspin(a,x,y,z):
    return ('x',a,(x,y,z))


class Bench(Model):
    def __init__(self,key,on):
        super().__init__(key+'_side')
        self.key=key
        self.on=bool(on)
        self.ink=key+'_side'
        self.plate=tex(key+('_face_on'if on else '_face'),light=15 if on else 2)
        self.lid=tex(key+'_top',light=9 if on else 0)
        self.path=tex(AQUA,light=15)if on else tex('lun_silver')
        self.ribbon=band(6 if on else 3,light=13 if on else 1)
        self.lit=15 if on else 3

    def foot(self,white=True,stepped=False):
        self.slab(0,1.1,0,PLINTH,top=SHADOW,base=GROUND,cull=('down',))
        self.slab(1.1,1.15,.275,LIGHT if white else FIN,top=PLAIN if white else SHADOW,skip=('down',))
        if stepped:self.slab(2.25,.5,1,GILT,top=AURUM,skip=('down',))

    def case(self,b,sides=None,back=None,top=None,base=None,front=None,skip=('down',)):
        self.box(b,sides or self.ink,top=top or self.lid,base=base or SHADOW,front=front or self.plate,
                 faces={'south':back or self.ink},skip=skip)

    def lens(self,z=1,w=10,y=2.5,h=None,x=8,edge=SHADOW,depth=.85):
        self.panel(x-w/2,y,x+w/2,y+(h or w),z,self.plate,depth,edge)

    def crest(self,y,outer=0,white=True):
        self.slab(y,.5,outer+.25,GILT,top=AURUM,base=SHADOW)
        self.slab(y+.5,1.25,outer,FILIGREE if white else PLINTH,self.lid,base=PLAIN if white else SHADOW)

    def gem(self,x,y,z,d,h,kind=FACET,diamond=True):
        self.strip(x,y,z,d,h,d,kind,spin=rotation(45,x,z)if diamond else None,light=self.lit,
                   shade=not self.on)

    def star(self,x,y,z,h,kind=FACET,shine=None):
        """Crossed, diagonal-cut solids, all facets kept within y±h/2."""
        d=h/math.sqrt(2)
        lum=(self.lit if shine is None else shine)
        self.strip(x,y-d/2,z,d,d,d*.47,kind,spin=xyspin(45,x,y,z),
                   light=lum,shade=not self.on)
        self.strip(x,y-d*.498,z,d*.48,d*.996,d*.996,kind,spin=yzspin(45,x,y,z),
                   light=lum,shade=not self.on)

    def glass(self,y,d,h=.5):
        self.strip(8,y,8,d,h,d,self.path,skip=('down',))

    def pilaster(self,x,z,w,lo,hi,stone=ARMS,extrude=.35):
        d=w+extrude*2
        self.strip(x,lo,z,d,.9,d,PLINTH,top=SHADOW,skip=('down',))
        self.strip(x,lo+.9,z,w,hi-lo-1.8,w,stone,skip=('up','down'))
        self.strip(x,hi-.9,z,d,.9,d,band(2,4,12),base=MIST,skip=('up',))


def collect(index,on):
    """Six gradually rebuilt chronometers: spring, hand, sand, noon, crescent, pole."""
    m=Bench(COLLECTORS[index],on)
    n=index
    core=GEMS[n]
    m.foot(True,n in (1,2,4))
    bottom=2.75 if n in (1,2,4)else 2.25
    ceiling=(12.75,12.75,12.75,11.45,11.2,11)[n]
    extent=(1.3,1.6,1.75,2.15,1.85,2.25)[n]
    # Broad moonstone band, then the recessed north-facing instrument.
    m.case((extent,bottom,1.8,16-extent,ceiling,14.2),front=SHADOW,top=PLAIN)
    m.lens(.8 if n<3 else .95,9.5,bottom+.18,ceiling-bottom-.36,edge=AURUM,depth=1.1)
    if n==0:
        for x,z in PAIRS:
            m.strip(x,2.25,z,1.95,10.5,1.95,PLAIN,skip=('up','down'))
            m.strip(x,4,z,2.05,6.5,2.05,STRIP,skip=('up','down'))
        m.crest(12.75,.3)
        # Inset sky opening between four stone lips.
        for a in [1.4,14.6]:
            m.strip(a,14.5,8,1.3,.85,13.6,band(0),top=PLAIN,skip=('down',))
            m.strip(8,14.5,a,11.8,.85,1.3,band(0),top=PLAIN,skip=('down',))
    elif n==1:
        for x in (1.75,14.25):
            m.strip(x,2.75,8,1.5,10,9.5,m.ink,top=SHADOW,skip=('up','down'))
            for z in (1.9,14.1):
                m.strip(x,2.75,z,1.7,10,1.8,ARMS,skip=('up','down'))
                m.strip(x,8.25,z,2.05,1.45,2.15,m.ribbon,top=AURUM,base=AURUM)
        m.crest(12.75,.55)
        for x in (1.9,14.1):
            m.strip(x,14.5,8,2,1.35,10.5,LIGHT,top=PLAIN,skip=('down',))
            m.strip(x,14.95,8,2.15,.55,5,m.ribbon,top=AURUM,base=AURUM)
        m.gem(8,14.5,8,2.05,.9,core)
    elif n==2:
        for x in (1.9,14.1):
            for z in (1.85,14.15):
                m.pilaster(x,z,1.825,2.75,12.75)
            # Pinched glass guards on the east and west.
            for z,sgn in [(4,1),(12,-1)]:
                for y,angle in [(5.6,22.5),(10.1,-22.5)]:
                    shift=1.1 if y<8 else 1.15
                    m.strip(x+(shift if x>8 else -shift),y-2.5,z+sgn*.9,.65,5,1.2,
                            STEEL,spin=yzspin(angle*sgn,x,y,z+sgn*.9))
        m.crest(12.75,.3)
        for x,z in PAIRS:
            m.gem(x,14.5,z,2.0,1.15,core)
    elif n==3:
        for x,z in PAIRS:
            m.pilaster(x,z,2.35,2.25,ceiling)
        m.slab(ceiling,.5,.85,m.ribbon,SHADOW,base=SHADOW)
        m.slab(11.95,1.05,.25,LIGHT,m.lid,base=MIST)
        for i in range(4):
            # Opposing gold tabs mark the solar cardinal points.
            x,z=[(8,1.6),(1.6,8),(8,14.4),(14.4,8)][i]
            w,d=(3.2,1.74)if i%2==0 else (1.74,3.2)
            m.strip(x,13,z,w,.8,d,band(4,2,8),top=AURUM,skip=('down',))
        m.star(8,14.6,8,2.65,core)
    elif n==4:
        for x,z in PAIRS:
            m.strip(x,2.75,z,2.35,ceiling-2.8,2.5,CUT,top=PLAIN,skip=('down',))
        for x in (1.3,14.7):
            for z,s in ((4.1,1),(11.9,-1)):
                m.strip(x,8,z,2,7.1,2.0,ARMS,top=AURUM,spin=yzspin(22.5*s,x,11.55,z))
            m.strip(x,3,8,2,5,2,ARMS,top=AURUM)
            m.gem(x,8,8,1.7,2.35,core)
        m.crest(ceiling,1.65)
        m.star(8,14.55,8,2.8,core)
    else:
        for x,z in PAIRS:
            m.pilaster(x,z,2.30,2.25,ceiling,stone=ARMS,extrude=.42)
        m.slab(ceiling,.6,.35,m.ribbon,SHADOW,base=SHADOW)
        m.slab(11.6,.75,.1,FILIGREE,m.lid,base=MIST)
        for x,z in PAIRS:
            m.strip(x,12.35,z,2.45,.65,2.45,GILT,top=AURUM,skip=('down',))
            m.star(x,14.45,z,2.58,'lun_opal')
        m.star(8,14.35,8,3.12,core)
    return m


def burner(index,on):
    """A ceramic hearth is successively rebuilt as a compact orbital furnace."""
    n=index;k=BURNERS[n]
    m=Bench(k,on)
    m.foot(False)
    y=[12.75,12.25,12.25,12.15,11.35,11.0][n]
    m.case((1.1,2.25,2.1,14.9,y,14.9),front=SHADOW,top=SHADOW)
    m.lens(.45,10.2,2.65,y-3.0,edge=STEEL,depth=1.66)
    for x in (1.9,14.1):
        m.strip(x,2.25,1.75,2.1,y-2.25,2.4,PLAIN if n in (1,4)else MIST,skip=('down','up'))
        if n%3==0:
            for j in (4.25,7.0,9.75):
                m.strip(x,j,1.7,2.35,1.15,2.7,m.ribbon if on else band(5,3,8),top=SHADOW,base=SHADOW)
        else:
            m.strip(x,4.0,1,1.25,6.5,1.6,m.path,top=STEEL,base=STEEL)
    # Twin cold baffles open into pairs of graduated stacks.
    if n in (0,1):
        for x in (1,15):
            for d in [3.75,10.5]:
                m.strip(x,d,9,.85,1.15,10,band(4),top=AURUM,base=SHADOW)
    elif n in (2,3):
        for x in (1.5,14.5):
            for z in [4.45,13.25]:
                m.strip(x,2.55,z,2.35,y-2.55,1.55,ARMS if n==2 else CUT,base=SHADOW,skip=('up',))
    else:
        for x in (1.25,14.75):
            for z,sgn in [(5.25,-1),(12.25,1)]:
                m.strip(x,3.0,z,1.8,8.2,1.4,ARMS,spin=yzspin(22.5*sgn,x,7.1,z))
            m.strip(x,3.3,8.75,1.95,1.35,8,GILT,top=SHADOW,base=AURUM)
    if n==0:
        m.slab(y,1.55,.25,PLINTH,m.lid,base=SHADOW)
        for x in (3.3,12.7):
            m.strip(x,14.3,8,3,1.1,10,FIN,top=DARK,skip=('down',))
    elif n==1:
        m.slab(y,1.5,.4,FILIGREE,m.lid,base=MIST)
        for z in (5.25,10.75):
            m.strip(8,13.75,z,10,.65,1.5,GILT,top=AURUM,skip=('down',))
        for z in [4.25,11.75]:
            for x in [2,14]:m.strip(x,13.75,z,2.5,1.95,3.25,PLINTH,top=DARK,skip=('down',))
    elif n==2:
        m.slab(y,.55,.3,m.ribbon,top=SHADOW,base=SHADOW)
        m.slab(12.8,1.15,.15,FIN,top=m.lid,base=SHADOW)
        for x in (2.9,13.1):
            m.strip(x,13.95,8,3.0,1.8,11,LIGHT,top=PLAIN,skip=('down',))
            m.strip(x,15.75,8,1.2,.2,8,m.path,skip=('down',))
    elif n==3:
        m.slab(y,1.55,.1,PLINTH,m.lid,base=SHADOW)
        for x,z in PAIRS:
            m.strip(x,13.7,z,2.55,1.2,2.55,band(4,0,4),top=SHADOW,skip=('down',))
            m.gem(x,14.9,z,1.65,1.,'lun_opal')
    elif n==4:
        m.slab(y,.55,0,FIN,base=SHADOW,top=SHADOW)
        m.slab(11.9,.8,.9,m.ribbon,m.lid,skip=('down',))
        for x in [2.55,13.45]:
            m.strip(x,12.7,8,2.1,1.5,12.5,FILIGREE,top=PLAIN,skip=('down',))
        m.star(8,14.45,8,2.95,'lun_opal')
    else:
        m.slab(y,.65,.2,m.ribbon,SHADOW,base=SHADOW)
        m.slab(11.65,.75,.0,GILT,m.lid,base=AURUM)
        m.star(8,14.25,8,3.35,FACET)
        for x,z in PAIRS:
            m.strip(x,12.4,z,2.6,2.25,2.6,ARMS,top=STEEL,skip=('down',))
            m.gem(x,14.65,z,1.85,.8,FACET)
    return m



def sundial(m):
    """A curved armillary seat, north dial and oblique brass gnomon."""
    m.foot()
    m.slab(2.25,.6,1.25,GILT,top=AURUM,skip=('down',))
    m.case((2.2,2.85,2.2,13.8,8.8,13.8),front=PLAIN)
    m.lens(1.8,6.6,2.95,5.8,edge=AURUM,depth=.45)
    for x,z in PAIRS:
        m.strip(x,2.25,z,2.1,6.55,2.1,CUT,skip=('up',))
    m.slab(8.8,.65,.6,m.ribbon,base=SHADOW,top=PLAIN)
    m.slab(9.45,1.05,.05,FILIGREE,top=m.lid,base=MIST)
    for x in [2.2,13.8]:
        for z in [2.2,13.8]:
            m.strip(x,10.5,z,2,1.25,2,PLAIN,top=AURUM,spin=rotation(45,x,z),skip=('down',))
            m.gem(x,11.75,z,1.45,.45,'lun_citrine')
    m.strip(8,10.5,8,1.5,.6,5.25,GILT,top=AURUM,skip=('down',))
    m.strip(8,10.45,8,1,5.3,.9,AURUM,top='lun_citrine',spin=yzspin(22.5,8,13.1,8))
    m.strip(8,10.9,9.7,.82,3.15,.95,STEEL,spin=yzspin(-22.5,8,12.5,9.7))
    m.star(8,14.95,9,1.58,'lun_citrine')
    return m


def metronome(m):
    m.foot(False)
    m.slab(2.25,.55,.65,GILT,AURUM,skip=('down',))
    m.case((2.35,2.8,3.25,13.65,6.5,13.6),sides=tex(m.ink,(0,11,16,16)),front=FIN,top=SHADOW)
    m.case((3.2,6.5,4.2,12.8,10.65,12.8),sides=tex(m.ink,(1,5,15,11)),front=SHADOW,top=SHADOW)
    m.case((4.75,10.65,5.1,11.25,14.55,11.9),sides=tex(m.ink,(3,0,13,5)),front=SHADOW)
    m.lens(2.62,7.5,3.25,8.25,edge=SHADOW,depth=.72)
    for x,s in [(4.1,-1),(11.9,1)]:
        for z in [3.55,12.25]:
            m.strip(x,2.7,z,1.75,12.8,2.2,ARMS,top=AURUM,spin=xyspin(22.5*s,x,9.1,z))
    m.strip(8,14.55,8,6.6,1,8,GILT,top=STEEL)
    m.strip(8,3.55,1.77,8,1.2,2,PLINTH,top=AURUM)
    angle=22.5 if m.on else -22.5
    axis=xyspin(angle,8,4.1,1.2)
    m.strip(8,4.05,1.22,.75,10.65,.7,AURUM,spin=axis)
    m.strip(8,10.85,1.15,2,2.5,1.5,FACET,light=m.lit,spin=axis)
    m.strip(8,3.65,1.15,1.45,1.45,1.5,STEEL,spin=xyspin(45,8,4.38,1.15))
    return m


def grinder(m):
    """A mouth with two matching involute-free faceted crushing rolls."""
    m.foot(False)
    m.case((1.25,2.25,1.6,14.75,10.1,14.4),front=SHADOW,top=SHADOW)
    m.lens(.56,8.25,2.45,7.5,edge=AURUM,depth=1.1)
    for x,z in PAIRS:
        m.strip(x,2.25,z,2.75,7.85,2.75,CUT,skip=('down','up'))
        m.strip(x,3.15,z,3.15,.85,3.15,GILT,top=PLAIN,base=SHADOW)
    m.slab(10.1,.7,.22,m.ribbon,top=SHADOW,base=SHADOW)
    m.slab(10.8,.95,.5,PLINTH,top=m.lid,skip=('down',))
    # Intake rails are deliberately higher than the rolling teeth.
    for x in [1.65,14.35]:
        m.strip(x,11.75,8,2.05,3.95,14.75,ARMS,top=STEEL,skip=('down',))
    for z in [1.8,14.2]:
        m.strip(8,11.75,z,10.5,2.7,2.25,FILIGREE,top=PLAIN,skip=('down',))
    for x in [5.65,10.35]:
        arc=xyspin(45,x,12.85,8)
        m.strip(x,11.28,8,3.14,3.14,9.75,MIST,top=STEEL)
        m.strip(x,11.33,8,3.04,3.04,9.55,STEEL,top=MIST,spin=arc)
        for z in [5.4,10.6]:
            m.strip(x,11.22,z,3.26,3.26,.55,m.path)
    return m


def press(m):
    m.foot(True)
    m.case((1.55,2.25,1.5,14.45,6.25,14.5),front=SHADOW,top=SHADOW)
    m.lens(.4,6.0,2.27,4.22,edge=STEEL,depth=1.2)
    for x,z in PAIRS:
        m.pilaster(x,z,2.0,2.25,13.65,stone=ARMS,extrude=.42)
    m.strip(8,6.25,8,8.75,.8,10,GILT,top=STEEL,skip=('down',))
    # Lit presses lower the stamp. The metal contact stays clear of the piston.
    v=8 if m.on else 10
    if m.on:m.strip(8,7.05,8,6.2,.65,5.2,m.path,skip=('down',))
    m.strip(8,v,8,9,1.15,10,LIGHT,top=MIST,base=STEEL)
    m.strip(8,v+1.15,8,5.55,12.3-v,7,STEEL,skip=('up','down'))
    m.strip(8,12.6,8,5.85,1.05,7.35,m.ribbon,base=AURUM,skip=('up',))
    m.slab(13.65,1.7,.35,PLINTH,top=m.lid,base=SHADOW)
    m.strip(8,15.35,8,5,.52,6,FIN,top=STEEL,skip=('down',))
    return m


def paradox(m):
    m.foot(False)
    m.case((2.25,2.25,1.75,13.75,12.9,14.25),front=DARK,top=SHADOW)
    m.lens(.85,10.25,2.6,10.05,edge=AURUM,depth=.9)
    for x,sign in [(1.75,-1),(14.25,1)]:
        for z,d in [(3.6,1),(12.4,-1)]:
            # Broken and opposing north/south brackets. One polarity accepts starlight.
            m.strip(x,2.7,z,2.35,6.1,1.95,MIST,spin=yzspin(-22.5*d,x,5.75,z))
            m.strip(x,8,z,2.45,6.4,2.05,ARMS,top=SHADOW,spin=yzspin(22.5*d,x,11.2,z))
        m.strip(x,6,8,2.65,1.15,12.4,GILT,top=SHADOW,base=AURUM)
        m.gem(x,7.15,8,1.98,3.9,'lun_opal' if sign<0 else FACET)
    m.slab(12.9,1.25,2.25,PLINTH,top=m.lid,base=DARK)
    m.strip(8,14.15,8,7.2,.65,7.2,m.ribbon,top=m.lid,spin=rotation(),skip=('down',))
    for x,d in [(4,1),(12,-1)]:
        m.strip(x,12.85,8,1.85,2.85,6,CUT,top=AURUM,spin=xyspin(22.5*d,x,14.25,8))
    return m


def rewind(m):
    m.foot(True)
    m.case((1.7,2.25,1.55,14.3,12.25,14.45),front=PLAIN,top=SHADOW)
    m.lens(.5,10,2.55,9.4,edge=STEEL,depth=1.15)
    for x in (1.85,14.15):
        # Sloping return fins circulate back down to the ledge.
        for j in range(3):
            y=3.5+j*3.35
            m.strip(x,y,8,2.4,1.1,11,PLINTH,top=STEEL,base=SHADOW,spin=yzspin(22.5 if x<8 else -22.5,x,y+.55,8))
        for z in (1.7,14.3):m.strip(x,2.25,z,1.65,9.95,2.25,CUT,top=AURUM,skip=('down',))
    m.crest(12.25,.75)
    for z in [3.4,12.6]:
        m.strip(8,14,z,11.25,.6,3.4,GILT,top=SHADOW,skip=('down',))
        m.strip(8,14.6,z,10.3,1.3,2.65,FIN,top=tex('dark_machine'),skip=('down',))
        m.strip(8,15.9,z,8.5,.1,1.05,m.path,skip=('down',))
    return m


def loom(m):
    """Two white uprights, a high lintel and seven strands through a gold shuttle."""
    m.foot(True)
    m.case((2.75,2.25,2.05,13.25,8.25,13.95),front=SHADOW)
    m.lens(.86,7.6,2.30,6.08,edge=AURUM,depth=1.25)
    for x in (1.95,14.05):
        m.strip(x,2.25,8,2.55,5.7,13,ARMS,top=MIST,skip=('down',))
        for z in [3.3,12.7]:
            m.strip(x,7.95,z,2.15,6.15,2.25,ARMS,skip=('down','up'))
            m.strip(x,12.25,z,2.55,.75,2.55,GILT,top=AURUM,base=AURUM)
    for z in [3.3,12.7]:
        m.strip(8,14.1,z,14.8,1.55,3.25,FILIGREE,top=PLAIN,base=SHADOW)
    for i in range(7):
        m.strip(3.8+1.4*i,8.25,4.45,.4,5.85,.34,
                m.path if i%2==0 else 'lun_opal',skip=('up','down'),light=10 if m.on else 0)
    m.strip(8,9.6,7.1,10.1,.75,.85,AURUM)
    m.strip(8,11.8,7.1,10.1,.75,.85,AURUM)
    m.strip(9.6 if m.on else 6.4,9.85,6.9,3.55,2.35,1.55,'lun_opal',light=m.lit,
            spin=xyspin(22.5,9.6 if m.on else 6.4,11,6.9))
    return m



def spindle(m):
    """Split starlight is suspended between mirrored crescent vanes."""
    m.foot(False,True)
    m.case((2.25,2.75,1.75,13.75,9.55,14.25),front=SHADOW,top=SHADOW)
    m.lens(.65,8.35,2.85,7.05,edge=AURUM,depth=1.15)
    for x in [1.8,14.2]:
        m.strip(x,2.75,8,1.7,6.75,9.5,CUT,top=STEEL,skip=('down',))
        for z,d in [(3.95,1),(12.05,-1)]:
            m.strip(x,2.55,z,2.2,7,1.9,ARMS,spin=yzspin(-22.5*d,x,6.05,z))
            m.strip(x,8.15,z,2.25,6.75,2,ARMS,top=AURUM,spin=yzspin(22.5*d,x,11.55,z))
        m.strip(x,7.15,8,2.65,.8,12.4,m.ribbon,top=SHADOW,base=SHADOW)
    m.slab(9.55,.55,2.2,GILT,top=m.lid,skip=('down',))
    m.strip(8,10.1,8,6.8,.55,6.8,m.ribbon,top=tex('lun_cup',light=9),spin=rotation(),skip=('down',))
    m.star(8,12.0,8,2.35,'lun_opal')
    m.star(8,14.6,8,2.4,FACET)
    # Setting a crystal on either end anchors the central pair optically.
    for x in [1.8,14.2]:
        m.gem(x,9.6,8,2.17,1.35,FACET)
    return m


def miner(m):
    """An exposed drill is held clear of the base of the multiblock."""
    m.slab(0,.75,.15,PLINTH,top=SHADOW,base=GROUND,cull=('down',))
    for x in [1.8,14.2]:
        for z in [1.85,14.15]:
            m.strip(x,.75,z,2.45,12.15,2.55,CUT,skip=('down','up'))
            m.strip(x,1.65,z,3.0,.85,3,band(4,0,8),top=SHADOW,base=SHADOW)
            m.strip(x,6.8,z,2.85,.75,2.85,m.ribbon,top=SHADOW,base=SHADOW)
    m.case((2.2,7.25,1.95,13.8,13.25,14.05),front=DARK,top=SHADOW,base=MIST,skip=())
    m.lens(.65,8.25,6.75,6.44,edge=STEEL,depth=1.45)
    m.slab(13.25,.9,.25,GILT,base=SHADOW,top=SHADOW)
    m.slab(14.15,1.5,.5,PLINTH,top=m.lid,skip=('down',))
    for i in range(4):
        d=2.35+i*1.8
        y=1.45+1.45*i
        m.strip(8,y,8,d,1.45,d,STEEL if i%2 else 'lun_opal',top=DARK,base=MIST,
                light=(9 if m.on else 0)if i%2==0 else 0,
                spin=rotation(45 if (i+m.on)%2 else 0),skip=('up',)if i in (0,3)else ())
    return m


def binder(m):
    """The white pages are individual tilted boards around a dark spine."""
    m.foot(True)
    m.case((1.8,2.25,1.35,14.2,10.55,14.65),front=PLAIN)
    m.lens(.55,8.15,2.4,7.95,edge=AURUM,depth=1.0)
    for x,z in PAIRS:
        m.strip(x,2.25,z,2.2,8.3,2.3,CUT,skip=('down','up'))
    m.slab(10.55,1,.1,FILIGREE,top=m.lid,base=MIST)
    m.strip(8,11.55,8,1.45,1.45,12.4,GILT,top=AURUM,skip=('down',))
    for x,d in [(4.65,-1),(11.35,1)]:
        angle=xyspin(22.5*d,x,13.2,8)
        m.strip(x,12.4,8,6.8,.4,11.3,DARK,top=MIST,spin=angle)
        m.strip(x,12.8,8,6.35,1.05,10.65,band(0),top=tex('lun_page',rot=180 if d==1 else 0),spin=angle)
    m.strip(8,12.15,2.95,1.4,.65,2.5,m.path)
    m.star(8,14.5,8,2.5,FACET)
    return m


def market(m):
    """A ledger counter with a freestanding pair of balance pans."""
    m.foot(True)
    m.case((1,2.25,1.2,15,8.35,14.8),front=PLAIN,top=SHADOW)
    m.lens(.4,6.65,2.45,5.75,edge=AURUM,depth=.85)
    for x in [2.15,13.85]:
        m.strip(x,2.25,1.2,2.35,6.1,2.15,ARMS,skip=('down','up'))
    m.slab(8.35,1,.05,FILIGREE,top=m.lid,base=MIST)
    m.strip(8,9.35,8,2.1,5.1,2.1,ARMS,top=AURUM,skip=('down',))
    m.strip(8,13.55,8,12,.65,.95,AURUM)
    m.star(8,14.85,8,2.18,FACET)
    for x in (3.3,12.7):
        for z in [6.73,9.27]:
            m.strip(x,10.75,z,.28,3.1,.28,STEEL,spin=yzspin(22.5 if z<8 else -22.5,x,12.3,z))
        m.strip(x,10.3,8,3.65,.5,3.65,GILT,top=AURUM)
        m.gem(x,10.8,8,1.9,.65,'lun_citrine'if x<8 else FACET)
    return m


def relay(m):
    """The two folded antenna arrays flank the letter seal."""
    m.foot(False)
    m.case((1.7,2.25,1.25,14.3,10.7,14.75),front=SHADOW,top=SHADOW)
    m.lens(.55,9.0,2.55,7.95,edge=STEEL,depth=.85)
    for x,z in PAIRS:
        m.strip(x,2.25,z,2.4,8.45,2.5,ARMS,skip=('up','down'))
    m.slab(10.7,1.1,.25,m.ribbon,top=m.lid,base=SHADOW)
    for x,d in [(3.2,-1),(12.8,1)]:
        m.strip(x,11.8,8,2.14,2.45,2.14,ARMS,top=AURUM,skip=('down',))
        m.gem(x,14.25,8,1.45,1.35,FACET)
        for i in range(2):
            u=x-d*.22
            z=4.4+7.2*i
            m.strip(u,12.05,z,4.25,1.2,1.45,FILIGREE,top=PLAIN,spin=xyspin(22.5*d,u,12.65,z))
    m.strip(8,11.8,8,1,2.9,1,AURUM,top=FACET,skip=('down',))
    m.star(8,14.75,8,2.2,FACET)
    return m


def tower(m):
    """Pillars carry the full-width clock cap used by the field projector."""
    m.foot(False)
    m.case((2.7,2.25,2.1,13.3,13.75,13.9),front=SHADOW,top=SHADOW)
    m.lens(.5,9.9,3,10,edge=AURUM,depth=1.65)
    for x,z in PAIRS:
        m.pilaster(x,z,2.05,2.25,13.75,stone=ARMS,extrude=.4)
        m.strip(x,10.15,z,2.6,.85,2.6,m.ribbon,top=MIST,base=PLAIN)
    m.slab(13.75,.85,.3,GILT,base=AURUM,top=SHADOW)
    m.slab(14.6,1.4,.0,FILIGREE,top=m.lid,base=MIST,cull=('up',))
    for x in (2.25,13.75):
        m.strip(x,2.25,8,1.8,11.5,2,STEEL,skip=('up','down'))
        m.strip(x,7,8,2.6,2.2,2.65,'lun_opal',light=m.lit,spin=rotation(45,x,8))
    return m


def column(m):
    """Ceramic retort with a ribbed transparent still and a rising condenser."""
    m.layer='cutout'
    m.foot(True)
    m.case((1.55,2.25,1.65,14.45,8.0,14.35),front=PLAIN)
    m.lens(.65,7.05,2.25,6.0,edge=STEEL,depth=1.1)
    for x,z in PAIRS:
        m.strip(x,2.25,z,2.2,5.75,2.2,CUT,skip=('up','down'))
    m.slab(8,.8,.5,GILT,top=m.lid,base=SHADOW)
    m.strip(8,8.8,8,7.8,.7,7.8,PLINTH,top=STEEL,skip=('down',))
    m.strip(8,9.5,8,6.8,5.05,6.8,'lun_retort',skip=('up','down'),shade=False)
    m.strip(8,9.5,8,5.75,3.75 if m.on else 1.55,5.75,m.path if m.on else 'lun_opal',
            top=FACET,skip=('down',),light=m.lit)
    m.strip(8,14.55,8,7.45,.95,7.45,FILIGREE,top=PLAIN,base=SHADOW)
    m.strip(8,15.5,8,3.8,.5,3.8,GILT,top=STEEL,skip=('down',))
    for x in [2.25,13.75]:
        m.strip(x,8.8,8,1.5,5.45,1.5,ARMS,skip=('down',),top=STEEL)
        m.strip(x,12.9,8,2.1,1.25,2.1,m.ribbon,top=AURUM,base=AURUM)
    m.strip(8,14.25,8,12.2,.85,1.65,AURUM)
    return m


SPECIALS=(sundial,metronome,grinder,press,paradox,rewind,loom,spindle,miner,binder,market,relay,tower,column)


def machinery(pack):
    from faces import plates
    plates(pack)
    for i,key in enumerate(COLLECTORS):
        pack.machine(key,collect(i,False),collect(i,True))
    for i,key in enumerate(BURNERS):
        pack.machine(key,burner(i,False),burner(i,True))
    for key,fn in zip(WORKS,SPECIALS,strict=True):
        pack.machine(key,fn(Bench(key,False)),fn(Bench(key,True)))
