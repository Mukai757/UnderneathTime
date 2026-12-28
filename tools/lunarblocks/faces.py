"""Twenty-six instrument faces. Each mark is drawn at its own pixel scale.

No font or external artwork is sampled here. The animated tiles respect the
station's lit property instead of animating all inactive inventories.
"""
from __future__ import annotations
from ink import *
from shape import COLLECTORS, BURNERS, WORKS, ENGINES

SUN=[INK,BRONZE,'#b26340','#ee9c55','#ffd47c','#fff3bb',MILK]
MINT=[INK,'#17464c','#21878c','#42b7ac','#75edd7','#c6ffea',MILK]
ROSEQUARTZ=[INK,'#522d70','#9a508c','#d978ac','#f6b2cf','#fbe1d9',MILK]
PEACOCK=[INK,'#22336b','#3d63ad','#758bd9','#96bcf0','#e1e5fa',FLARE]
CHALKS=(BLUE,MINT,PEACOCK,SUN,AMETHYST,BLUE)
COALS=(EMBER,SUN,MINT,AMETHYST,ROSEQUARTZ,BLUE)
SPECIAL={
    'sundial':SUN,'metronome':MINT,'time_pulverizer':AMETHYST,
    'alloy_press':BLUE,'paradox_furnace':ROSEQUARTZ,'reverse_furnace':MINT,
    'star_loom':AMETHYST,'spindle':BLUE,'rift_miner':AMETHYST,'time_binder':BLUE,
    'time_shop':SUN,'relay_station':MINT,'clock_tower':SUN,'distiller':BLUE,
}
BRIGHT={'sundial','alloy_press','star_loom','time_binder','time_shop','clock_tower','distiller'}
CIRCLE={'sundial','paradox_furnace','reverse_furnace','spindle','clock_tower'}
M=15.5


def colors(key):
    if key in COLLECTORS:return CHALKS[COLLECTORS.index(key)]
    if key in BURNERS:return COALS[BURNERS.index(key)]
    return SPECIAL[key]


def bolts(q,angle=0,p=GLD):
    for i in range(4):
        x,y=point(M,M,17,i/4+.125+angle)
        q.diamond(x,y,2,2,p[2],p[0]);q.dot(x,y,p[-2])


def laminate(key,active):
    """A recess in the face plate leaves a 22 px aperture for the symbol."""
    light=key in COLLECTORS or key in BRIGHT
    roundel=key in COLLECTORS or key in CIRCLE
    p=colors(key)
    q=slab(32,'luna'if light else 'noct',411+ENGINES.index(key))
    border(q,32,MARBLE if light else STONE,d=4)
    if roundel:
        q.ring(M,M,14.5,IND,INK)
        q.ring(M,M,13.5,GOLD)
        q.ring(M,M,12.5,BRONZE)
        q.ring(M,M,11.5,REEF)
        q.arc(M,M,13.5,-.23,.07,GOLDHI)
        q.arc(M,M,13.5,.1,.35,HONEY)
        q.rays(M,M,13,12,12,CLOUD)
        for i in [0,.25,.5,.75]:
            x,y=point(M,M,13.5,i)
            q.diamond(x,y,1,1,PALE if active else GOLD)
    elif key in BURNERS:
        for i,col in enumerate([DUSK,IND,HONEY,BRONZE,DEEP]):
            q.chamfer(i+1,i+1,30-i,30-i,max(1,6-i),col)
        q.chamfer(5,4,26,27,3,None,INK)
        for v in [2,29]:
            q.rect(v-1,10,v+1,21,IND,DEEP)
            for j in range(4):q.dot(v,12+2*j,p[3] if active else HONEY)
    else:
        q.chamfer(3,3,28,28,4,IND,K)
        q.chamfer(4,4,27,27,4,INK,GOLD if light else HAZE)
        q.chamfer(5,5,26,26,3,DEEP,DUSK)
        for x in (7,24):
            q.dot(x,4,GOLDHI);q.dot(x,27,GOLD)
    bolts(q)
    q.glow(M,M,15,p[2],.6 if active else .24)
    return q


def dots(q,n,p,active):
    r=range(n)
    for i in r:
        x=M+(i-(n-1)/2)*3
        q.diamond(x,28,1,1,DEEP)
        q.dot(x,28,p[5]if active else GOLDHI)


def glass_time(q,t,wake,p):
    h=13 if not wake else 11+int(2*math.sin(t*TAU))
    q.poly([(9,8),(22,8),(16,15),(22,22),(9,22),(15,15)],WATER,ICE)
    q.poly([(11,10),(20,10),(16,15),(15,15)],p[3])
    q.poly([(10,21),(15,17),(20,21)],p[4])
    q.l([(15,13),(16,19)],p[-2])
    q.l([(11,10),(14,13)],PALE)
    q.l([(10,22),(21,22)],GOLDHI)
    for i in (7,23):
        q.rect(8,i,23,i+1,HONEY);q.l([(9,i),(22,i)],GOLDHI)
    q.dot(15,h,FLARE)


def sun(q,t,p=SUN,c=(15.5,15.5),r=5.5):
    x,y=c
    for i in range(8):
        angle=i/8+t*.125
        q.poly([point(x,y,r+.5,angle-.04),point(x,y,r+(4 if i%2==0 else 2.5),angle),
                point(x,y,r+.5,angle+.04)],p[4]if not i%2 else p[3])
    q.circle(x,y,r,p[3],p[5])
    q.circle(x-1,y-1,r-1.5,p[4])
    q.arc(x-1,y-1,r-2,-.23,0,p[-1])
    q.dot(x+1,y+1,p[5])


def moon(q,x,y,r,p):
    q.circle(x,y,r,p[4],p[5])
    q.circle(x+.42*r,y-.33*r,r*.82,IND)
    q.arc(x,y,r-.8,.53,.83,p[-1])
    q.l([(x-2,y+r-1),(x+2,y+r-1)],p[3])


def mark_collector(q,n,t,on,p):
    if n==0:
        q.poly([(15,6),(22,17),(21,21),(17,25),(13,25),(9,21),(9,17)],p[2],p[5])
        q.poly([(15,8),(16,17),(10,20),(11,16)],p[4])
        q.poly([(10,19),(16,17),(20,21),(16,24),(12,23)],p[3])
        q.l([(11,19),(12,21),(14,22)],FLARE)
        q.star(17,16,2,3,p,4)
        for i in [0,.5]:q.dot(15+int((i-.25)*22),9+round(((i+t)%1)*4),p[4])
    elif n==1:
        q.ring(M,M,8.5,DUSK)
        q.rays(M,M,9.5,7.5,12,STEELTONE)
        q.arc(M,M,9.5,-.25,.03,p[4])
        q.l([(M,M),point(M,M,7.5,.13)],GOLDHI,2)
        q.l([point(M,M,2,t+.5),point(M,M,8,t)],p[5],2)
        q.diamond(M,M,2.5,2.5,p[2],GOLD)
        q.dot(M,M,FLARE)
    elif n==2:glass_time(q,t,on,p)
    elif n==3:sun(q,t,p)
    elif n==4:
        moon(q,M-.5,M,8,p)
        q.star(19,11,4,5,BLUE,4)
        q.star(22,17,2,2,GLD,4)
        q.dot(16,14,ELECTRIC)
        q.dot(8,21,LILAC)
    else:
        q.ring(M,M,8.5,IRIS)
        q.diamond(M,M,9.5,9.5,None,MIST)
        q.star(M,M,10.5,10.5,BLUE,8,t/8)
        q.diamond(M,M,4.5,4.5,GOLDHI)
        q.jewel(M,M,3,4,AMETHYST)
        q.dot(M,M,PALE)
    dots(q,n+1,p,on)


STEELTONE='#bfd3e6'


def mark_burner(q,n,t,on,p):
    pulse=math.sin(TAU*t)
    # Each burner learns a different flame as its cut and energy density increase.
    c=M;h=16+(-1 if on else 1)
    q.l([(7,21),(12,25),(19,25),(24,21)],GOLD)
    q.l([(10,24),(21,24)],BRONZE)
    if n==0:
        wiggle=round(2*pulse)if on else 0
        flame=[(10,19),(11,13),(14,16),(16,9),(20+wiggle,13),(20,16),(22,14),(22,20),(19,23),(13,23)]
        q.poly(flame,p[2],p[3])
        q.poly([(12,19),(15,16),(16+wiggle,12),(20,18),(18,22),(14,22)],p[4])
        q.poly([(13,21),(16,16),(18,21),(16,23)],p[5])
        q.dot(12,10,p[-2])
    elif n==1:
        q.arc(M,M,8.5,-.24,.24,p[4])
        q.ring(M,15,5,p[3],p[2])
        q.star(M,15,4.5,7.5,p,4)
        for d in (-1,1):
            ox=16 if d==1 else 15
            q.poly([(ox+d*8,12),(ox+d*4,18),(ox+d*2,17),(ox,23),(ox+d*6,20)],p[3],p[4])
            q.dot(ox+d*7,10+iround(pulse),p[5])
        q.l([(13,14),(16,13),(15,16),(18,15)],PALE)
    elif n==2:
        q.ring(M,16,8,p[2])
        for delta in (-1,1):
            x=15 if delta<0 else 16
            q.poly([(x+8*delta,11),(x+5*delta,17),(x+3*delta,14),(x,24),(x+6*delta,20)],p[4],p[2])
        q.poly([(15,7),(18,12),(17,16),(19,15),(15,22),(12,15),(14,16)],p[4])
        q.l([(16,10),(14,16),(16,15),(15,21)],p[-1])
    elif n==3:
        q.diamond(M,M,9,8,None,p[3])
        for a in [t/4,t/4+.25,t/4+.5,t/4+.75]:
            q.l([point(M,M,5,a),point(M,M,8,a),point(M,M,10,a+.1)],p[4],2)
        q.star(M,M,6,9,p,4)
        q.diamond(M,M,2.5,4.5,p[5])
    elif n==4:
        q.star(M,M,9,9,p,8)
        q.ring(M,M,6.5,p[2])
        q.circle(M,M,4.5,K,p[3])
        q.l([(7,19),(12,19),(23,12),(25,12)],p[-2],2)
        q.l([(8,18),(13,18),(20,13)],p[-1])
        q.dot(23,20,p[5]);q.dot(9,11,p[4])
    else:
        for i in range(4):
            a=i/4+t/4
            q.poly([point(c,c,10,a),point(c,c,7,a+.09),point(c,c,3,a+.12),point(c,c,6,a+.04)],p[3])
        q.ring(M,M,6.5,p[-2])
        q.star(M,M,9,9,p,8,t/8)
        q.jewel(M,M,3.5,6.5,p)
        q.l([(16,13),(14,16),(17,15),(15,19)],PALE)
    dots(q,n+1,p,on)


def dial(q,t,on,p):
    q.circle(M,19,6.5,INK)
    q.draw.ellipse((6,15,25,23),fill=IND,outline=GOLD)
    q.draw.ellipse((9,17,22,21),fill=REEF,outline=SILVER)
    q.arc(M,16,8.5,-.25,.25,VEIL)
    q.arc(M,16,9.5,-.15,.08,GOLD)
    a=-.17+.32*t
    q.star(*point(M,16,8.5,a),3,3,GLD,4)
    q.poly([(11,20),(18,9),(18,20)],HONEY,GOLDHI)
    q.l([(17,20),(21,21)],K)


def beat(q,t,on,p):
    q.poly([(7,24),(14,7),(17,7),(24,24)],INK,GOLD)
    q.l([(11,22),(14,10),(17,10),(20,22)],VEIL)
    q.rect(8,22,23,24,HONEY)
    q.l([(9,22),(22,22)],GOLDHI)
    pivot=round(5*math.cos(TAU*t)) if on else 4
    q.l([(15,22),(15+pivot,8)],p[4],2)
    q.diamond(15+pivot*.7,13,3,3,p[2],p[5])
    q.dot(15+pivot*.7,13,p[-1])
    q.arc(15,13,7,-.23,.03,p[3])


def powder(q,t,on,p):
    for x,d in [(10,1),(21,-1)]:
        q.circle(x,18,4,DUSK,VEIL)
        q.circle(x,18,2,INK,GOLD)
        for a in range(4):q.dot(*point(x,18,3,a/4+d*t/4),MILK)
    q.poly([(8,8),(22,8),(19,12),(12,12)],IND,GOLD)
    q.jewel(15.5,10.5,4,4,p)
    for i in range(7):
        q.dot(11+(i*3)%10,20+int((t*4+i*5)%5),p[2+i%4])


def press(q,t,on,p):
    d=iround((1-math.cos(t*TAU))*2.3)if on else 0
    for x in (7,22):q.rect(x,8,x+2,22,IRIS,CLOUD)
    q.rect(9,7,22,9,HONEY,GOLD)
    q.rect(14,9,17,12+d,VEIL,DUSK)
    q.rect(11,11+d,20,13+d,CLOUD,IND)
    q.l([(11,12+d),(20,12+d)],ICE)
    q.rect(9,21,22,23,IND,CLOUD)
    q.poly([(10,19),(14,17),(21,17),(18,20),(11,20)],p[3],p[4])
    q.l([(11,19),(18,19)],p[5])


def paradox(q,t,on,p):
    q.ring(M,M,8.5,VINE)
    q.arc(M,M,8.5,t,t+.42,p[3],2)
    q.arc(M,M,8.5,t+.5,t+.92,ICE,2)
    q.poly([(17,6),(10,15),(15,15),(13,23),(22,13),(17,13)],MAUVE)
    q.poly([(13,7),(19,11),(16,14),(21,22),(15,18),(16,16),(10,14)],INK)
    q.l([(14,7),(18,11),(14,15),(18,19),(14,24)],PALE)
    q.star(11,17,3,4,BLUE,4)
    q.star(21,13,3,4,p,4)


def reversal(q,t,on,p):
    for a,col in [(.18,p[4]),(.68,GOLDHI)]:
        q.arc(M,M,8.5,a,a+.39,col,2)
        x,y=point(M,M,8.5,a)
        q.poly([(x,y),point(M,M,5.5,a+.06),point(M,M,10.5,a+.08)],col)
    q.diamond(M,M,4.5,5.5,p[2],p[4])
    q.l([(12,15),(16,17),(19,14)],p[5])
    q.l([(16,17),(16,20)],p[3])


def loom(q,t,on,p):
    for x in (8,23):
        q.rect(x-1,7,x+1,24,HONEY,BRONZE)
        q.dot(x,8,PALE)
        q.dot(x,23,PALE)
    for i in range(4):
        a=9+3*i
        q.l([(9,a),(22,a+4)],AMETHYST[2+i])
    for i in range(4):
        a=13+3*i
        q.l([(9,a),(22,a-4)],BLUE[2+i])
    x=15+(round(4*math.cos(TAU*t))if on else 0)
    q.diamond(x,15,4,2,GOLDHI,BRONZE)
    q.dot(x,15,PALE)
    q.star(15,8,2,3,p,4)


def union(q,t,on,p):
    q.draw.ellipse((5,12,26,19),outline=VEIL)
    q.draw.ellipse((11,6,20,25),outline=GOLD)
    q.jewel(15.5,10.5,4,5.5,BLUE)
    q.jewel(15.5,21,4,5,AMETHYST)
    q.l([(9,15),(22,15)],p[-2])
    q.star(M,M,4,4,GLD,4)


def drill(q,t,on,p):
    q.rect(9,7,22,9,IND,VEIL)
    q.poly([(10,11),(21,11),(16,22)],MIST,PALE)
    q.l([(11,14),(21,11)],BLUE[5])
    q.l([(13,17),(19,14)],BLUE[4])
    q.l([(14,20),(17,18)],BLUE[5])
    q.l([(6,21),(11,21),(13,23),(16,22),(19,24),(21,21),(25,21)],IRIS,2)
    q.star(16,22,4,2,p,4)
    for x in [8,22]:q.dot(x,17+iround(2*math.sin(TAU*t)),AQUA)


def tome(q,t,on,p):
    for s in (-1,1):
        x=16 if s==1 else 15
        q.poly([(x,12),(x+5*s,9),(x+9*s,10),(x+9*s,22),(x+4*s,21),(x,23)],GOLD)
        q.poly([(x,12),(x+5*s,9),(x+8*s,10),(x+8*s,20),(x+4*s,19),(x,22)],CLOUD if s<0 else MOON)
        for i in (13,16):q.l([(x+2*s,i),(x+6*s,i-1)],IRIS)
    q.l([(15,12),(15,21)],HONEY)
    q.jewel(15.5,12.5,3.5,5,p)
    q.star(15.5,8,3.5,3.5,p,4)


def scales(q,t,on,p):
    swing=iround(math.cos(TAU*t)*2)if on else 0
    q.l([(15,9),(15,23)],GOLD,2)
    q.l([(11,23),(20,23)],GOLDHI,2)
    q.l([(9,11+swing),(22,11-swing)],GOLDHI,2)
    for x,d in [(9,swing),(22,-swing)]:
        q.l([(x-3,17+d),(x,11+d),(x+3,17+d)],CLOUD)
        q.poly([(x-3,17+d),(x+3,17+d),(x+1,20+d),(x-2,20+d)],HONEY,GOLD)
    q.jewel(15.5,9,3.5,4,MINT)


def post(q,t,on,p):
    for d in (-1,1):
        x=15 if d==-1 else 16
        for i in range(3):
            q.l([(x+d*6,13+i*2),(x+d*(10-i),11+i*2)],CLOUD if i else GOLDHI,2)
    q.rect(9,13,22,22,CLOUD,GOLD)
    q.l([(9,13),(15,18),(22,13)],IND,2)
    q.diamond(15.5,18,2,2,p[3],p[2])
    for i in (3.5,6.5):
        q.arc(M,13,i,-.14,.14,p[5 if (i<5)==(t<.5)else 3])


def hours(q,t,on,p):
    q.ring(M,M,9.5,VEIL)
    q.rays(M,M,10.5,8,12,GOLDHI)
    q.diamond(M,M,7.5,7.5,None,DUSK)
    q.l([(M,M),point(M,M,6,.0833)],GOLDHI,2)
    q.l([point(M,M,2,t+.5),point(M,M,9,t)],ICE,2)
    q.diamond(M,M,2.5,2.5,HONEY)
    q.dot(M,M,FLARE)


def bottle(q,t,on,p):
    q.l([(8,11),(8,8),(15,8),(15,14)],GOLD,2)
    q.poly([(13,12),(18,12),(18,15),(23,20),(21,24),(10,24),(8,20),(13,15)],WATER,ICE)
    q.poly([(10,19),(17,18),(21,19),(21,22),(11,22)],p[3])
    q.l([(10,19),(16,18),(21,19)],p[5])
    for i in (0,1,2):q.dot(13+i*2,22-int((t*6+i*1.7)%6),p[5])
    q.l([(12,12),(19,12)],GOLDHI)
    q.diamond(8,13,1,2,p[4])
    q.star(22,9,2,3,AMETHYST,4)


DESIGN=dict(zip(WORKS,[dial,beat,powder,press,paradox,reversal,loom,union,drill,tome,scales,post,hours,bottle]))


def face(key,frame=None):
    on=frame is not None
    t=frame/8 if on else 0
    q=laminate(key,on)
    p=colors(key)
    if key in COLLECTORS:mark_collector(q,COLLECTORS.index(key),t,on,p)
    elif key in BURNERS:mark_burner(q,BURNERS.index(key),t,on,p)
    else:DESIGN[key](q,t,on,p)
    if on:
        if key in COLLECTORS or key in CIRCLE:
            sweep(q,M,M,12.5,t,p,.18)
            sweep(q,M,M,12.5,t+.5,p,.16,.65)
        else:
            sx=8+((frame*2)%16)
            for a in (sx,31-sx):
                y=4 if a==sx else 27
                q.l([(a-2,y),(a+1,y)],p[4])
                q.dot(a,y,p[6])
            q.glow(sx,9,8,p[4],.18)
        q.glow(M,M,10,p[4],.085+.085*math.cos(TAU*t))
    return q



def side(k):
    p=colors(k)
    if k in COLLECTORS:
        n=COLLECTORS.index(k)
        q=slab(32,'luna',143+n)
        border(q,32,MARBLE)
        for a,d in ((5,1),(26,-1)):
            q.l([(a,4),(a,8),(a+4*d,12),(a+4*d,20),(a,24),(a,27)],FROST)
            q.l([(a+d,4),(a+d,8),(a+5*d,12),(a+5*d,20),(a+d,24),(a+d,27)],MILK)
        q.diamond(M,M,11.5,13.5,None,CLOUD)
        q.chamfer(11,4,20,27,3,HONEY,GOLD)
        q.chamfer(12,5,19,26,2,INK,IND)
        q.l([(13,8),(13,23)],p[1])
        q.l([(17,7),(17,24)],p[2])
        height=21-n*2
        q.rect(14,height,17,24,p[3])
        q.l([(15,height),(15,23)],p[4])
        for j in range(n+1):
            q.l([(21,22-2*j),(22,22-2*j)],HONEY)
        q.diamond(M,height-1,2.5,2.5,p[4],IND)
        q.dot(M,height-2,p[6])
        q.l([(14,9),(16,7)],SILVER)
    elif k in BURNERS:
        n=BURNERS.index(k)
        q=slab(32,'noct',166+n)
        border(q,32,STONE,0,5)
        # Narrow high-contrast heat louvers, a raised lateral manifold and n+1 pips.
        q.chamfer(5,6,26,26,4,DEEP,BRONZE)
        for i in range(5):
            y=9+3*i
            q.l([(8,y+2),(11,y),(21,y),(23,y+1)],DUSK)
            q.l([(9,y+2),(12,y+1),(20,y+1),(22,y+2)],INK)
            if n>i:q.l([(14,y+2),(17,y+2)],p[2])
        q.diamond(M,M,7.5,8.5,IND,FROST if n>=2 else IRIS)
        q.diamond(M,M,5.5,6.5,INK,GOLD)
        q.jewel(M,M,3,5,p)
        dots(q,n+1,p,False)
    else:
        i=WORKS.index(k)
        bright=k in BRIGHT
        q=slab(32,'luna'if bright else 'noct',842+i)
        pal=MARBLE if bright else STONE
        border(q,32,pal)
        for a,d in ((5,1),(26,-1)):
            q.l([(a,4),(a+6*d,10),(a+6*d,21),(a,27)],pal[1])
            q.l([(a+d,4),(a+7*d,10),(a+7*d,21),(a+d,27)],pal[5])
        if k in ('star_loom','time_binder','relay_station'):
            for t in [0,1,2,3]:
                q.l([(6,12+t*3),(12,8+t*3),(19,14+t*3),(25,10+t*3)],p[2+t])
            q.diamond(M,M,5.5,8.5,IND,GOLD)
            q.jewel(M,M,3,6,p)
        elif k in ('time_pulverizer','alloy_press','rift_miner'):
            q.chamfer(5,7,26,24,3,IND,BRONZE)
            for shift in range(0,12,4):
                q.l([(8,10+shift),(15,14+shift),(23,10+shift)],VEIL if shift else GOLD,2)
            q.l([(15,11),(15,21)],p[4])
        elif k in ('time_shop','metronome','sundial','clock_tower'):
            q.circle(M,M,10.5,IND,GOLD)
            q.circle(M,M,8.5,INK,DUSK)
            if k=='metronome':q.l([(7,16),(10,16),(12,20),(15,9),(18,18),(20,15),(24,15)],ICE,2)
            else:
                q.ring(M,M,6.5,p[2])
                q.star(M,M,8,8,p,8 if k=='clock_tower'else 4)
        elif k=='distiller':
            q.chamfer(8,5,23,26,4,IND,FROST)
            for a in (11,15,19):
                q.rect(a,8,a+1,23,VEIL)
                q.l([(a,13+(a%4)),(a,22)],p[3])
                q.dot(a,13+(a%4),p[5])
        else:
            q.circle(M,M,11.5,INK,DUSK)
            q.ring(M,M,9.5,HONEY)
            for a in (0,.5):
                q.arc(M,M,7.5,a-.2,a+.1,p[3],2)
                q.arc(M,M,5.5,a-.1,a+.23,p[4])
            q.jewel(M,M,3,4,p)
    return q


def roof(k):
    """Top-going ports stay recognizable at a distance and on the offline diagram."""
    bright=k in BRIGHT or k in COLLECTORS
    pal=MARBLE if bright else STONE
    q=slab(32,'luna'if bright else 'noct',644+ENGINES.index(k))
    p=colors(k)
    border(q,32,pal,d=4)
    if k in COLLECTORS or k in ('sundial','clock_tower','spindle'):
        n=COLLECTORS.index(k)if k in COLLECTORS else 5
        q.ring(M,M,13.5,VEIL,IND)
        q.ring(M,M,12.5,GOLD)
        q.rays(M,M,12.5,10.5,16 if n>=3 else 8,CLOUD)
        q.ring(M,M,9.5,HAZE,INK)
        if n>=1:q.diamond(M,M,10.5,10.5,None,p[2])
        if n>=2:q.ring(M,M,7.5,p[2])
        if n>=3:q.diamond(M,M,5.5,5.5,None,VEIL)
        if n>=4:q.rays(M,M,9.5,6.5,4,p[4],.125)
        q.glow(M,M,9.5,p[3],.68)
        if k=='clock_tower':hours(q,.87,False,SUN)
        else:q.star(M,M,5+n*.7,5+n*.7,p,8 if n>=3 else 4)
        for i in range(4):
            x,y=point(M,M,13,i/4)
            q.diamond(x,y,1.5,1.5,p[3],p[5])
    elif k in BURNERS:
        n=BURNERS.index(k)
        q.chamfer(4,4,27,27,2,DEEP,IRIS)
        q.chamfer(6,6,25,25,3,IND,HONEY)
        for x in range(8,25,3):
            q.rect(x,8,x+1,23,K,DUSK)
            q.l([(x+1,10),(x+1,21)],p[1+int(n>=3)])
        q.diamond(M,M,7.5,7.5,INK,GOLD)
        q.diamond(M,M,4.5,4.5,p[2],p[3])
        if n>=3:q.ring(M,M,4.5,p[5])
        q.star(M,M,2.5+n*.4,2.5+n*.4,p,8 if n>=4 else 4)
    elif k in ('alloy_press','time_pulverizer','rift_miner'):
        q.chamfer(5,5,26,26,3,IND,K)
        q.chamfer(7,7,24,24,3,DEEP,GOLD)
        if k=='time_pulverizer':
            for y in [10,14,18]:
                q.rect(9,y,22,y+2,DUSK)
                q.l([(9,y),(22,y)],VEIL)
                for x in [11,14,17,20]:q.dot(x,y+1,K)
        elif k=='rift_miner':
            for d in (0,.25,.5,.75):q.arc(M,M,7,d,d+.16,LILAC)
            q.circle(M,M,5.5,K,MIST)
            q.star(M,M,4,4,AMETHYST,4)
        else:
            for y in (10,13,17,20):q.l([(10,y),(21,y)],VEIL if y in [10,20] else p[4],2)
    else:
        q.diamond(M,M,13.5,13.5,IND,GOLD)
        q.diamond(M,M,10.5,10.5,INK,FROST)
        if k=='star_loom':
            for i in range(3):
                q.l([(10,14+i*2),(16,9+i*2),(21,13+i*2)],p[3+i])
                q.l([(10,15+i*2),(16,20+i),(21,14+i*2)],BLUE[3+i])
        elif k in ('relay_station','time_shop','time_binder'):
            q.l([(7,16),(24,16)],p[2],2)
            q.diamond(M,M,5.5,6.5,None,GOLDHI)
            q.jewel(M,M,3.5,5,p)
        elif k=='metronome':
            q.l([(8,16),(23,16)],p[3])
            q.l([(11,16),(15,12),(17,20),(21,16)],p[5],2)
        else:
            q.circle(M,M,7.5,DEEP,p[2])
            q.ring(M,M,5.5,p[3])
            q.star(M,M,5.5,5.5,p)
    return q


def plates(pack):
    j=slab(16,'luna',651)
    j.rect(0,0,15,15,None,BRONZE)
    j.l([(2,2),(2,13)],HONEY)
    j.star(8,5,3.5,3.5,BLUE)
    for y,d in [(9,1),(11,2),(13,3)]:
        j.l([(4,y),(13-d,y)],DUSK)
    pack.image('lun_page',j)
    j=Sheet(16)
    for x,c in [(0,GOLD),(1,ICE),(2,SEA),(14,ICE),(15,GOLD)]:
        j.l([(x,0),(x,15)],c)
    j.l([(3,5),(6,2)],SILVER)
    j.l([(8,14),(12,10)],ELECTRIC)
    j.l([(11,14),(12,13)],ICE)
    pack.image('lun_retort',j)
    for k in ENGINES:
        pack.image(k+'_face',face(k))
        pack.image(k+'_side',side(k))
        pack.image(k+'_top',roof(k))
        pack.film(k+'_face_on',[face(k,i)for i in range(8)],frametime=4 if k in COLLECTORS else 3,
                  interpolate=k not in ('metronome','clock_tower','alloy_press','minute_producer'))
