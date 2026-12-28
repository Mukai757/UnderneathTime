"""Original luminous leaves for the 1.20.1 Forge container atlas layout."""
from functools import lru_cache
from random import Random

from pen import (
    Art, GOLD, IVORY, INK, FROST, ICE, NIGHT,
    border, constellation, jewel, moon, night, parchment,
    point, spark, spindle, stars, trail
)


@lru_cache(maxsize=12)
def well(kind):
    """Each insert has a quiet 16×16 face, surrounded by a 1-unit binding."""
    top,base,metal,shine={
        'bag': ('#263956','#202e4a','#48618a','#7184aa'),
        'hot': ('#304262','#243752','#81765e','#bea575'),
        'plate': ('#afc5df','#8fa8c4','#d4b67a','#e7cf98'),
        'craft': ('#293b66','#213457','#7591b0','#a9c7db'),
        'chest': ('#293b63','#253557','#5a719a','#8394b5'),
        'result': ('#385683','#2a4066','#ceab73','#ffde9e'),
    }[kind]
    a=Art(18,18)
    a.rect(0,0,18,18,INK)
    a.rect(.25,.25,17.5,17.5,metal)
    a.rect(.75,.75,16.5,16.5,INK)
    a.grad(1,1,16,16,base,top)
    a.line(1,17.25,17,17.25,shine,.38)
    a.line(.75,1,1,17,'#121e39',.39)
    for x,y,sx,sy in ((1,1,1,1),(17,17,-1,-1)):
        a.stroke([(x+sx*2,y),(x,y),(x,y+sy*2)],shine,.45)
    return a


def slots(c,x,y,n,m,kind='bag'):
    for k in range(m):
        for i in range(n):c.paste(well(kind),x+18*i-1,y+18*k-1)


def one(c,x,y,kind='craft'):
    slots(c,x,y,1,1,kind)


def result(c,x,y,r=12):
    dx,dy=x+8,y+8
    c.oct(dx-r,dy-r,2*r,2*r,2.5,INK,GOLD,.8)
    c.oct(dx-r+1,dy-r+1,2*r-2,2*r-2,2,'#314873',ICE,.45)
    for a in range(0,360,90):
        k,s=point(dx,dy,r,a)
        if a%180==0:
            c.line(k-5,s,k+5,s,'#e1c582',.62)
            spark(c,k,s,1.4)
        else:
            c.line(k,s-4,k,s+4,'#e1c582',.62)
    one(c,x,y,'result')


def bag(c,y=84,label=True):
    if label:
        length=69 if label=='alchemy' else 61 if label=='anvil' else 76
        if label=='chest':
            # ContainerScreen offsets this label by one more unit than worktables.
            parchment(c,5,y-12.5,length,11.5)
        else:
            parchment(c,5,y-13.1,length,11.3,mark=label!='anvil')
        b=y-7.65
        if label!='anvil':
            c.line(99 if label=='alchemy' else 82,b,170,b,'#73664f',.58)
            for x in (101 if label=='alchemy' else 86,164):spark(c,x,b,1.7,GOLD)
            c.line(102 if label=='alchemy' else 92,b-1,111,b-1,'#43577d',.43)
            c.line(137,b-1,156,b-1,'#43577d',.43)
            jewel(c,124,b,2.25,3.5)
            moon(c,116,b,2.36,-.29,IVORY)
            moon(c,132,b,2.36,-.29,IVORY,mirror=True)
            for x in (105,143):spark(c,x,b,.85)
    slots(c,8,y,9,3)
    slots(c,8,y+58,9,1,'hot')
    for j in (0,1):
        z=y+56
        def tx(x):return 176-x if j else x
        c.line(tx(5.4),z,tx(80.2),z,'#756d61',.55)
        c.line(tx(6),z+.75,tx(55),z+.75,'#52658c',.31)
        c.stroke([(tx(46),z),(tx(50),z-.8),(tx(67),z-.8),(tx(73),z)],'#c6a875',.34)
        for x in [5,81.5]:spark(c,tx(x),z,1.1,GOLD)
        for u in [y+9,y+43,y+66]:
            jewel(c,tx(4.48),u,1.1,1.9)
        c.line(tx(2.9),y+13,tx(2.9),y+39,'#58749b',.54)
        c.line(tx(4.5),y+19,tx(4.5),y+33,'#466493',.5)
        spark(c,tx(4.5),y+26,1.45,ICE)
    jewel(c,88,z,4.2,1.4)
    z=y+77
    c.line(19,z,157,z,'#5a6787',.55)
    for p in range(5):
        x=88+(p-2)*6.5
        c.orb(x,z,1.08,INK,GOLD,.33)
    spark(c,88,z,1.65,ICE)


def booklet_slot(c,x,y):
    """Leave room for the game's own 20×18 recipe-book button."""
    c.oct(x-1,y-1,22,20,2.1,'#090f23','#99845f',.66)
    for s in (0,1):
        u=x+s*20
        c.line(u,y+2,u,y+16,'#78a1c5',.44)


def portrait():
    p=Art(50,72)
    p.grad(0,0,50,72,'#070e27','#293765','#0f1534')
    p.glow(19,45,32,28,'#473f90',.75)
    p.glow(31,42,25,20,'#78d9ff',.44)
    p.glow(35,33,14,17,'#b7deff',.28)
    stars(p,1,2,48,57,371,.078)
    constellation(p,[(4,37),(10,33),(7,25),(12,16),(19,13)],'#6274a6')
    constellation(p,[(29,6),(34,10),(39,9),(42,17),(45,19)],'#7482be')
    # Observatory dome. Keep the upper left flat enough for an accessory button.
    p.ring(25,30,22.7,25.8,'#c2a478',.51,start=-90,stop=90)
    p.ring(25,30,21.3,24,'#6d7cb4',.48,start=-90,stop=90)
    p.ring(25,31,18.5,21.3,'#8186bb',.34,tilt=27)
    p.ring(25,31,19.5,7.1,'#5f7bb4',.44,tilt=-32)
    for a in range(-90,91,9):
        u,v=point(25,30,22.7,a)
        p.line(u,30+(v-30)*1.14,*point(25,30,21.9,a),'#e0c59d' if a%27==0 else '#958577',.35)
    p.glow(25,6,8,8,'#658cd1',.66)
    spark(p,25,6,3.2,IVORY,'white',True)
    moon(p,39,20,4.5,-.36,'#f7dfaf')
    spark(p,41,18,1.45,ICE)
    # Receding star-rock towers, then a marble balcony at the foot of the avatar.
    rng=Random(9)
    for base,color,edge in [(57,'#334980','#6a8eb7'),(60,'#1a2850','#6183aa')]:
        x=0
        while x<50:
            w=rng.uniform(2,5)
            h=rng.randint(4,18)-(12 if 13<x<35 else 0)
            if h>0:
                p.rect(x,base-h,w,h,color)
                p.line(x+w,base-h,x+w,base,edge,.3)
                p.poly([(x,base-h),(x+w*.5,base-h-rng.randint(1,6)),(x+w,base-h)],color,edge,.27)
                if h>6:p.line(x+w*.5,base-h+2,x+w*.5,base-h+3.7,GOLD,.51)
            x+=w+.3
    p.grad(0,59,50,13,'#22355b','#0b1330')
    p.line(1,59,49,59,'#bda47b',.69)
    for i in range(-3,4):p.line(25+i*2,59,25+i*14,72,'#465e89',.38)
    for y in (60.65,63.6,69):p.line(1,y,49,y,'#344d73',.36)
    for r,col in [(22,'#25385c'),(18,'#bdaf8a'),(16,'#6379a6'),(11,'#376287')]:
        p.ring(25,66,r,r*.21,col,.5)
    for k in range(2):
        u=2.55+44.8*k
        p.rect(u-1,30,2,31,'#162446')
        p.line(u,29,u,60,'#a89675',.6)
        for y in (29,54,60):
            p.line(u-1.8,y,u+1.8,y,'#baae9b',.7)
        jewel(p,u,38,1.5,2.7)
    p.oct(.5,.5,49,71,2,None,'#cba973',.74)
    return p


def inventory():
    c=Art()
    night(c,49)
    bag(c,label=False)
    # Equipment ghost icons and the offhand shield are drawn by their own slots.
    slots(c,8,8,1,4,'plate')
    c.paste(portrait(),25,7)
    one(c,77,62,'plate')
    parchment(c,94.5,4,76.4,12.2)
    slots(c,98,18,2,2,'craft')
    result(c,154,28,9.63)
    trail(c,134,36,16.6)
    c.line(76.7,8,76.7,58,'#6a7fa0',.53)
    c.line(94.8,16,94.8,58,'#514d61',.5)
    constellation(c,[(80,27),(85,18),(91,13),(87,9)],'#7d83a4')
    c.glow(85.5,40,9.3,14,'#3479be',.58)
    c.ring(85.5,39,6.7,12.5,'#918472',.53,-14)
    c.ring(85.5,39,5.8,10.7,'#607cb5',.52,30)
    c.ring(85.5,39,9,3,'#9e8f85',.59,18)
    jewel(c,85.5,39,3.8,7.25)
    spark(c,83.7,36.5,1.8,ICE)
    c.line(85.5,51,85.5,60,'#b79868',.48)
    spark(c,85.5,56,1.64)
    for y in (6,19,36,70):
        spark(c,4.45,y+1,1.1,IVORY)
    c.glow(151,64,20,15,'#347aad',.58)
    constellation(c,[(128,69),(136,65),(139,58),(146,57),(151,63),(162,69),(168,65)])
    c.ring(151,64,19,6.7,'#94816d',.58,25)
    c.ring(151,64,16,5.8,'#738bb2',.42,-24)
    spindle(c,151,64,11)
    spark(c,165,52,1.75)
    c.line(94.8,56,133.7,56,'#665f60')
    c.line(129,78,161,78,'#48578a',.5)
    c.line(132,79,158,79,'#736852',.38)
    booklet_slot(c,104,61)
    border(c)
    return c


def buff(wide):
    c=Art(120 if wide else 32,32)
    c.grad(0,0,c.w,32,'#19294b','#0a1229','#162743')
    c.glow(15,16,14,14,'#3a6696',.62)
    border(c)
    x=15 if wide else 16
    c.orb(x,16,11.8,'#152445','#728ca4',.52)
    c.orb(x,16,10.7,None,'#4e6088',.5)
    for i in (-1,1):spark(c,x+i*11.8,16,1.42,IVORY)
    if wide:
        c.rect(27.5,4,85.5,23,'#09122a')
        c.line(29,15,108,15,'#2b3f65',.4)
        spark(c,115,16,1.6,FROST)
    return c


def crafting():
    c=Art()
    night(c,109)
    bag(c)
    c.glow(132,43,36,25,'#386bbd',.52)
    c.ring(132,43,34,12,'#8a7d70',.5,-26)
    c.ring(132,43,32,9,'#627eb3',.53,24)
    c.ring(132,43,25,25,'#778bb9',.52)
    c.ring(132,43,23,23,'#967f69',.5)
    c.ring(132,43,22,22,'#485882',.6)
    for a in range(0,360,9):
        c.line(*point(132,43,24.5,a),*point(132,43,21 if a%45==0 else 23.1,a),
               '#c6ad82' if a%45==0 else '#9faeca',.66 if a%45==0 else .38)
    for i in range(8):
        tip=point(132,43,22 if i%2 else 25,45*i)
        left=point(132,43,14,45*i-13)
        right=point(132,43,14,45*i+13)
        c.poly([tip,left,(132,43)],'#688ac4')
        c.poly([tip,right,(132,43)],'#273a61')
        c.stroke([left,tip,right],GOLD,.49)
    for a in (0,90,180,225,315):
        x,y=point(132,43,25,a)
        jewel(c,x,y,1.65,2.2)
        spark(c,x-.7,y-.8,1.6)
    constellation(c,[(90,30),(99,27),(107,18),(117,13)])
    constellation(c,[(157,26),(165,31),(168,19),(160,16)])
    spark(c,164,53,2.35)
    one_side=26.2
    c.line(one_side,18,one_side,68,'#657795',.54)
    for u in (22,64):
        c.line(7,u,24,u,'#9d8e72',.43)
        spark(c,15,u,1.85,IVORY)
    booklet_slot(c,5,34)
    slots(c,30,17,3,3,'craft')
    trail(c,86,43,23.5)
    result(c,124,35,12)
    parchment(c,24,3.8,83,11.7)
    # Pair of small crossing chisels engraved in the left margin of the worktop.
    c.orb(15,11,6.4,'#132446','#c0a069',.49)
    for s in (-1,1):
        c.line(15-3.1*s,14.8,15+2.7*s,8,IVORY,1.08)
        c.line(15+1.25*s,7.3,15+4.2*s,9.7,FROST,1.85)
        c.line(15+1.25*s,7,15+4.2*s,9.4,GOLD,.44)
    sparkle=[(119,8),(124,6),(129,9),(138,9),(143,6),(151,10),(161,8)]
    constellation(c,sparkle,'#7d7393')
    border(c)
    return c


def storage():
    # ContainerScreen samples [0,17+18*rows) then [126,222). Row 125 is unused.
    c=Art(176,222)
    night(c)
    parchment(c,4.75,3.9,166.5,12.1,lock=True)
    slots(c,8,18,9,6,'chest')
    for row in range(6):
        mid=26+row*18
        for x in (4.62,171.38):
            c.line(x,mid-8.5,x,mid+8.5,'#485e87',.48)
            jewel(c,x,mid,1.2,2.25)
            c.orb(x,mid-5,.51,IVORY)
            c.orb(x,mid+5,.51,IVORY)
    bag(c,139,label='chest')
    # No extra bottom rule in upper half: all six crop lengths share one seam.
    border(c)
    return c


def cover():
    a=Art(64,64)
    night(a,503)
    a.glow(32,29,35,31,'#4357aa',.68)
    a.ring(32,31,24.1,23.8,'#daba81',.58)
    a.ring(32,31,21.6,21.6,'#809ce0',.35)
    a.ring(32,31,29.7,8.1,'#cedfff',.66,-26)
    for x,y in [(15,18),(55,15),(14,47),(46,50),(24,7)]:spark(a,x,y,2)
    for i in (-1,1):
        def path(pts):
            return [(32+x*i, y) for x,y in pts]
        a.poly(path([(0,35),(8,32),(21,31),(24,48),(10,49),(0,54)]),INK,GOLD,1.1)
        a.poly(path([(0,34),(6,30),(17,29),(20,44),(8,46),(0,51)]),'#a78865',IVORY,.68)
        a.poly(path([(0,34),(5,30),(14,27),(17,42),(8,44),(0,49)]),'#f8e6bb','#fffefa',.8)
        for j in (0,3,6):
            a.stroke(path([(2,38+j),(7,35+j),(14,33+j)]),'#ac875a',.49)
    a.glow(32,23,17,21,'#39aaf3',.58)
    spindle(a,32,23,15)
    jewel(a,32,23,3.7,7.4)
    spark(a,32,46,3)
    border(a)
    return a
