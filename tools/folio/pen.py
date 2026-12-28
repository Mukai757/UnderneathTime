"""Small vector engraver in logical GUI pixels. No input artwork or fonts."""
from __future__ import annotations
from functools import lru_cache
from math import sin, cos, radians, pi
from random import Random

from PIL import Image, ImageDraw, ImageColor

# High-resolution linework is filtered once, before storing the 4× atlas.
S, OUT = 8, 4
INK = '#060d24'
NIGHT = '#111b39'
SLATE = '#233559'
FROST = '#86dfff'
ICE = '#d3f5ff'
IVORY = '#fff5dc'
GOLD = '#e0bc7f'
BRASS = '#977550'
LILAC = '#b9b7ff'


@lru_cache(maxsize=256)
def rgb(c):
    return ImageColor.getrgb(c) if isinstance(c, str) else c


def mix(a, b, t):
    a, b = rgb(a), rgb(b)
    return tuple(round(c + (d - c) * max(0, min(t, 1))) for c, d in zip(a, b))


def point(x, y, r, a):
    a = radians(a)
    return (x + r * sin(a), y - r * cos(a))


def pct(v):
    return round(v * S)


def axis(x, y):
    return pct(x), pct(y)


def corners(x, y, w, h, r):
    return [(x + r, y), (x + w - r, y), (x + w, y + r), (x + w, y + h - r),
            (x + w - r, y + h), (x + r, y + h), (x, y + h - r), (x, y + r)]


class Art:
    """Logical dimensions, half-open rectangles, centre-aligned pen strokes."""
    def __init__(self, w=176, h=166):
        self.w, self.h = w, h
        self.im = Image.new('RGBA', (pct(w), pct(h)))
        self.d = ImageDraw.Draw(self.im)

    def rect(self, x, y, w, h, fill):
        if w > 0 and h > 0:
            self.d.rectangle((pct(x), pct(y), pct(x + w) - 1, pct(y + h) - 1), fill)

    def grad(self, x, y, w, h, a, b, end=None):
        n = pct(h)
        bar = Image.new('RGB', (1, n))
        def color(i):
            t = i / max(1, n - 1)
            if end is not None:
                return mix(a, b, t*2) if t <= .5 else mix(b, end, t*2 - 1)
            return mix(a, b, t)
        bar.putdata([color(i) for i in range(n)])
        self.im.paste(bar.resize((pct(w), n)), axis(x, y))

    def poly(self, pts, fill, edge=None, thick=.5):
        pts = list(pts)
        self.d.polygon([axis(*p) for p in pts], fill)
        if edge:
            self.stroke(pts + [pts[0]], edge, thick)

    def oct(self, x, y, w, h, r, fill, edge=None, thick=.5):
        self.poly(corners(x, y, w, h, r), fill, edge, thick)

    def stroke(self, pts, color, thick=.5):
        self.d.line([axis(*p) for p in pts], color, max(1, pct(thick)), joint='curve')

    def line(self, x, y, a, b, color, thick=.5):
        self.stroke([(x, y), (a, b)], color, thick)

    def orb(self, x, y, r, color, edge=None, thick=.5):
        self.d.ellipse((pct(x-r), pct(y-r), pct(x+r), pct(y+r)), fill=color,
                       outline=edge, width=max(1, pct(thick)))

    def ring(self, x, y, rx, ry, color, thick=.5, tilt=0, start=0, stop=360):
        t = radians(tilt)
        n = max(6, round(.06 * (stop-start) * max(rx,ry)))
        def at(i):
            u = radians(start + (stop-start) * i / n)
            a, b = rx * sin(u), -ry * cos(u)
            return x + a*cos(t) - b*sin(t), y + a*sin(t) + b*cos(t)
        self.stroke([at(i) for i in range(n+1)], color, thick)

    def glow(self, x, y, rx, ry, color, opacity=.65):
        # Falloff is quadratic and has a soft zero at the outer edge.
        w, h = pct(2*rx), pct(2*ry)
        mask = Image.radial_gradient('L').resize((w,h), Image.Resampling.BILINEAR)
        mask = mask.point([round(255*opacity*max(0,1-(i/181)**2)**3) for i in range(256)])
        origin = axis(x-rx, y-ry)
        self.im.paste(Image.new('RGBA', (w,h), color), origin, mask)

    def paste(self, art, x, y):
        self.im.alpha_composite(art.im, axis(x, y))

    def baked(self):
        result = self.im.resize((self.w*OUT,self.h*OUT), Image.Resampling.LANCZOS)
        # Non-blended GUI layers have a shader alpha cutoff. Use one-bit coverage
        # so fine corners cannot leave dark translucent boxes at GUI scale 1.
        result.putalpha(result.getchannel('A').point([0]*128+[255]*128))
        return result


def spark(c, x, y, r, col=ICE, core='white', eight=False):
    if eight:
        for a in (45,135):
            c.line(*point(x,y,r*.72,a), *point(x,y,r*.72,a+180), col, max(.28, r*.12))
    c.poly([point(x,y,r*(.22 if i%2 else .77 if i%4 else 1),i*45) for i in range(8)], col)
    c.orb(x,y,max(.18,r*.17),core)


def jewel(c,x,y,w,h,deep='#2878b4',beam=FROST):
    pts=[(x,y-h),(x+w,y),(x,y+h),(x-w,y)]
    c.poly(pts,deep,'#73634f',.8)
    c.poly([pts[0],pts[3],(x,y+.22*h)],ICE)
    c.poly([pts[3],pts[2],(x,y+.22*h)],beam)
    c.poly([pts[1],pts[2],(x,y+.22*h)],mix(deep,beam,.55))
    c.stroke(pts+[pts[0]],IVORY,.34)
    c.orb(x-.15*w,y-.2*h,min(w,h)*.24,'white')


def stars(c,x,y,w,h,seed=11,density=.025):
    r=Random(seed)
    for i in range(round(w*h*density)):
        u=x+r.random()*w
        v=y+r.random()*h
        col=r.choice(('#596d9f','#d8e6ff','#7aa2d2','#988cd5','#deeaff','#cfb88f'))
        if i%17==1:
            spark(c,u,v,r.uniform(.75,1.25),col)
        else:
            c.orb(u,v,r.uniform(.09,.32),col)


def constellation(c,pts,color='#526499',shine='#b4e3fe'):
    c.stroke(pts,color,.38)
    for i,(x,y) in enumerate(pts):
        if i%3==1:spark(c,x,y,1.2,shine)
        else:c.orb(x,y,.48,shine)


def moon(c,x,y,r,phase=.55,col=IVORY,mirror=False):
    # Filled crescent constructed with paired arcs. No rectangular paint-over.
    outer,inner=[],[]
    for i in range(33):
        a=pi*i/32
        side=-1 if mirror else 1
        outer.append((x-side*r*sin(a),y-r*cos(a)))
        inner.append((x+side*r*phase*sin(a),y-r*cos(a)))
    c.poly(outer+inner[::-1],col)


def border(c,h=None):
    """A rigid navy binding and rounded gold fillet with four pressure clasps."""
    h = h or c.h
    w = c.w
    for k,b,col,t in ((.85,3,INK,1.65),(1.4,2.6,'#e5ca8b',.7),
                      (2.35,2,'#495f86',.68),(3.12,2,'#1b3158',.58)):
        p=corners(k,k,w-2*k,h-2*k,b)
        c.stroke(p+[p[0]],col,t)
    for right in [False,True]:
        for bottom in [False,True]:
            def tr(a,b):
                return (w-a if right else a,h-b if bottom else b)
            def line(pts, col,t):
                c.stroke([tr(*p) for p in pts],col,t)
            c.poly([tr(*p) for p in [(1,6),(6,1),(13,1),(8,3),(4,4),(3,8),(1,13)]], '#495681')
            line([(1.1,16),(2,7.5),(7.5,2),(16,1.1)],GOLD,.78)
            line([(2,10),(3,6.8),(6.8,3),(10,2)],IVORY,.45)
            line([(1.5,14.2),(3.15,9),(3.4,6.4)],ICE,.46)
            line([(14.2,1.5),(9,3.15),(6.4,3.4)],ICE,.46)
            jewel(c,*tr(4,4),1.55,1.55)
    # The trim is intentionally independent of vertical row count in chest menus.
    pts = corners(0,0,w-.125,h-.125,3.5)
    mask=Image.new('L',(pct(w),pct(h)))
    ImageDraw.Draw(mask).polygon([axis(*p) for p in pts],255)
    c.im.putalpha(mask)


def night(c,seed=28):
    c.grad(0,0,c.w,c.h,'#152546','#0e1834','#1e2e52')
    c.glow(c.w*.42,26,c.w*.61,47,'#324881',.45)
    c.glow(c.w*.88,50,c.w*.43,36,'#56509b',.23)
    stars(c,6,5,c.w-12,69,seed,.022)


def parchment(c,x,y,w,h=12,lock=False,mark=True):
    """Mottled vellum; the leftmost 5 px and rightmost 8 px form the nibs."""
    p=[(x,y+2),(x+2,y),(x+w-5,y),(x+w,y+h/2),(x+w-5,y+h),(x+2,y+h),(x,y+h-2)]
    c.poly(p,'#e4cfac','#3c2940',1.4)
    c.poly(p,'#e3d1af','#bb9864',.84)
    c.stroke(p[:3],IVORY,.65)
    c.grad(x+1,y+1,w-6,h-2,'#f1e0bc','#f9edd5','#e8d7b5')
    rand=Random(round(33*x+91*y))
    for i in range(round(w*h*.11)):
        xp=x+1.4+rand.random()*(w-7)
        yp=y+1+rand.random()*(h-2)
        c.line(xp,yp,xp+rand.uniform(.12,.65),yp,rand.choice(('#d6bf99','#fff3de','#e0cca9')),.18)
    c.line(x+2,y+h-.85,x+w-5,y+h-.85,'#b38857',.35)
    for s in [1,-1]:
        c.line(x+w-22,y+h/2+s*(h/2-1.2),x+w-7,y+h/2+s*(h/2-1.2),'#c6a875',.44)
    if not mark:return
    v,m=x+w-8,y+h*.5
    if lock:
        c.orb(v,m,4.2,NIGHT,'#ac8854',.7)
        c.orb(v,m-1.35,1.43,None,IVORY,.55)
        c.oct(v-2.2,m-.85,4.4,3.57,.55,GOLD,IVORY,.35)
        c.orb(v,m+.35,.66,NIGHT)
        c.line(v,m+.35,v,m+1.85,NIGHT,.73)
    else:
        c.line(v-8,m,v+4,m,BRASS,.36)
        spark(c,v-7,m,1.3,BRASS)
        spark(c,v,m,3.4,'#9a6939',IVORY,True)


def spindle(c,x,y,r):
    """An abstract, four-point compass set into a pair of circular rules."""
    c.orb(x,y,r,None,'#987f65',.55)
    c.orb(x,y,.85*r,None,'#627ba5',.42)
    c.orb(x,y,.61*r,None,'#4e6796',.35)
    for i in range(24):
        a=i*15
        c.line(*point(x,y,r*.92,a),*point(x,y,r*(1.08 if i%3==0 else 1),a),
               IVORY if i%3==0 else '#bd9f6c',.5 if i%3==0 else .34)
    for i in range(8):
        a=i*45
        short=(i%2==1)
        tip=point(x,y,r*(.62 if short else 1.16),a)
        left=point(x,y,.2*r,a-37)
        right=point(x,y,.2*r,a+37)
        c.poly([tip,left,(x,y)],FROST if short else GOLD)
        c.poly([tip,right,(x,y)],'#5684b4' if short else IVORY)
    jewel(c,x,y,.14*r,.2*r)


def trail(c,x,y,w,col=FROST):
    """Etched flow arrow; compact enough for both recipe layouts."""
    c.line(x,y,x+w-4,y,'#80694c',2.4)
    c.line(x,y,x+w-4,y,IVORY,.67)
    for side in (-1,1):
        c.stroke([(x+1,y+side*2.45),(x+3,y+side*1.25),(x+w-7,y+side*1.25)],'#7099c4',.56)
        c.stroke([(x+w-7,y+side*4.5),(x+w-2,y)],GOLD,.48)
    c.poly([(x+w-6,y-4),(x+w,y),(x+w-6,y+4),(x+w-4.5,y)],col,IVORY,.42)
    jewel(c,x+3,y,1.3,2)
