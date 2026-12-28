"""Carved lunar marble, lapis basalts, plinths and the sky-reading altar."""
from ink import *
from shape import Model, tex, band, rotation, PLAIN, SHADOW, STEEL, AURUM, ARMS, FACET
from shape import VEIL as BLUEGREY
from shape import AQUA as CURRENT


def border_strip():
    # Eight horizontal motifs: stepped marble, ink sill, moon braid, cyan
    # piercings, beaten gilt, vented bronze, ice silver and echo arches.
    q=Sheet(64,K)
    lines=[
        [MILK,SILVER,CLOUD,MOON,MOON,CLOUD,FROST,IND],
        [IRIS,DUSK,IND,INK,IND,INK,DEEP,K],
        [GOLD,CLOUD,MOON,SILVER,SILVER,VEIL,FROST,VINE],
        [IRIS,DEEP,INK,K,K,INK,DEEP,IRIS],
        [BRONZE,GOLDHI,PALE,GOLD,GOLD,HONEY,BRONZE,DEEP],
        [DUSK,IND,INK,DEEP,K,INK,IND,K],
        [MILK,SILVER,FROST,IND,AQUA,IND,VEIL,MILK],
        [GOLDHI,HONEY,IND,DEEP,INK,IND,FROST,IND],
    ]
    rnd=random.Random(810)
    for j,row in enumerate(lines):
        for y,c in enumerate(row):
            for x in range(64):q.dot(x,8*j+y,tint(c,rnd.randrange(-4,5)))
    for x in range(0,64,16):
        q.l([(x+3,7),(x+9,2),(x+13,2)],CLOUD)
        q.l([(x+1,8),(x+5,12),(x+10,12),(x+13,9)],DUSK)
        q.l([(x,21),(x+5,17),(x+8,21),(x+11,17),(x+15,21)],VEIL)
        q.diamond(x+8,19,2,2,GOLD,HONEY);q.dot(x+8,18,PALE)
        q.l([(x,28),(x+4,28),(x+8,25),(x+12,28),(x+15,28)],SEA)
        q.diamond(x+8,28,3,3,HONEY,GOLD)
        q.diamond(x+8,28,2,2,ICE,IND);q.dot(x+8,28,FLARE)
        for i in [0,3,7,11,14]:
            q.l([(x+i,41),(x+i,45)],DUSK if i%2 else REEF)
            q.dot(x+i,41,IRIS)
        for u in [4,12]:
            q.l([(x+u-4,61),(x+u,58),(x+u+4,61)],MIST)
            q.dot(x+u,60,ELECTRIC)
    return q


def shaft():
    q=slab(32,'luna',291)
    for x in range(16):
        for u in (x,31-x):
            c=[IND,FROST,VEIL,MOON,MILK,MOON,CLOUD,VEIL,FROST,SILVER,MOON,MOON,SILVER,FROST,IND,INK][x]
            q.l([(u,0),(u,31)],c)
    for d in [0,31]:
        j=1 if d==0 else -1
        q.l([(1,d),(30,d)],BRONZE)
        q.l([(1,d+j),(30,d+j)],GOLD)
        q.l([(2,d+2*j),(8,d+2*j),(15,d+j*8),(24,d+2*j),(29,d+2*j)],VEIL)
    q.diamond(15.5,15.5,4.5,8.5,HONEY)
    q.diamond(15.5,15.5,3.5,7.5,IND,GOLD)
    q.diamond(15.5,15.5,1.5,4.5,ICE,AQUA)
    return q


def facet(pal=BLUE,shift=0):
    q=Sheet(16,pal[1])
    for i,shade in enumerate([2,4,2,1,3,5,4,3]):
        p=octagon(0,0,15,15,4)
        q.poly([(7,8),p[i],p[(i+1)%8]],pal[shade])
    q.poly([(0,4),(5,0),(10,0),(4,5)],pal[5])
    q.poly([(2,7),(9,3),(13,8),(5,13)],pal[3])
    q.l([(1,2),(6,5),(4,13),(13,14)],pal[2])
    q.poly([(5,5),(10,4),(6,10)],pal[4])
    q.l([(0,3),(4,1),(7,1)],pal[6])
    if shift:q.star(shift,8,2,4,pal,4)
    return q


def flux(i):
    q=Sheet(16,SEA)
    for x in range(16):
        c=ramp(BLUE,.55+.25*math.cos(TAU*(x/16-i/8)))
        q.l([(x,0),(x,15)],c)
    for y in [0,1,14,15]:
        q.l([(0,y),(15,y)],WATER if y in (0,15)else AQUA)
    q.l([(0,7),(15,7)],ICE)
    q.star((i*2)%16,7,3,5,BLUE,4)
    return q


def marblepack(pack):
    for k,style in [(PLAIN,'luna'),(SHADOW,'noct'),(BLUEGREY,'mist'),(AURUM,'auric'),('dark_machine','midnight')]:
        pack.image(k,slab(16,style,481))
    q=slab(16,'mist')
    for x in range(-16,24):
        for y in range(16):
            v=abs((x+y)%15-6)/9
            q.dot(x,y,mix('#eef8ff','#7b89b5',v))
    pack.image(STEEL,q)
    pack.image(ARMS,shaft())
    pack.image('lun_bands',border_strip())
    pack.image(FACET,facet())
    pack.image('lun_opal',facet(AMETHYST,5))
    pack.image('lun_citrine',facet(EMBER,7))
    pack.film(CURRENT,[flux(i) for i in range(8)],4)
    q=slab(32,'noct')
    border(q,32,STONE,d=4)
    q.diamond(15.5,15.5,10.5,10.5,INK,DUSK)
    for d in (4,27):
        for z in (4,27):q.diamond(d,z,1,1,IRIS)
    q.star(15.5,15.5,7.5,7.5,tuple(reversed(STONE)),8)
    pack.image('bottom',q)


def altar_table():
    q=slab(64,'luna',485)
    border(q,64,MARBLE,d=5)
    m=31.5
    for r,c in [(30.5,VEIL),(29.5,MILK),(27.5,FROST),(26.5,GOLD),(25.5,IND)]:
        q.ring(m,m,r,c)
    for i in range(8):
        axis=i/8
        x,y=point(m,m,28,axis)
        q.diamond(x,y,3,3,IND,GOLD)
        q.dot(x,y,ELECTRIC)
        q.l([point(m,m,24.5,axis+.017),point(m,m,22,axis+.0625),
             point(m,m,24.5,axis+.108)],HONEY)
    for x in [0,63]:
        for y in [0,63]:
            a=1 if x==0 else -1;b=1 if y==0 else -1
            for t in [14,16,19]:
                q.l([(x+3*a,y+t*b),(x+t*a,y+3*b)],GOLD if t==16 else FROST)
            q.l([(x+6*a,y+20*b),(x+6*a,y+16*b),(x+16*a,y+6*b),(x+20*a,y+6*b)],VEIL)
    return q


def statuary(phase):
    # Compass rose, four engraved meridians, counter-rotating diamond orbits.
    q=slab(64,'midnight',642)
    c=31.5
    q.glow(c,c,31,VINE,.64)
    for r,col in [(31.5,FROST),(30.5,INK),(28.5,GOLD),(23.5,DUSK),(20.5,REEF),(14.5,AQUA)]:
        q.ring(c,c,r,col)
    q.rays(c,c,27.5,25.5,48,IRIS)
    q.rays(c,c,29.5,19.5,8,GOLDHI)
    q.diamond(c,c,23.5,23.5,None,BLUE[3])
    q.ring(c,c,17.5,MIST)
    for i in range(4):
        a=i/4+.125
        x,y=point(c,c,25.5,a)
        q.diamond(x,y,4,4,IND,GOLD)
        q.diamond(x,y,1,2,LILAC,ICE)
    for i in range(0,8):
        a=i/8
        x,y=point(c,c,19,a)
        L=point(c,c,6,a-.054)
        R=point(c,c,6,a+.054)
        q.poly([L,(x,y),R],BLUE[4] if i%2 else PALE,GOLD if not i%2 else SEA)
        q.poly([L,(x,y),(c,c)],SILVER if i%2 else GOLD)
    for i in range(8):
        x,y=point(c,c,22.5,i/8+.0625)
        q.dot(x,y,LILAC)
    q.circle(c,c,7.5,INK,GOLD)
    q.star(c,c,5.5,5.5,BLUE,4)
    q.glow(c,c,18,AQUA,.15+.08*math.sin(phase*TAU))
    for a in (phase,phase+.5):
        sweep(q,c,c,28.5,a,BLUE,.17,1.4)
        sweep(q,c,c,14.5,.25-a,AMETHYST,.13)
    return q


def front_rose():
    q=slab(32,'noct',519)
    border(q,32,STONE,d=3)
    q.diamond(15.5,15.5,13.5,13.5,INK,GOLD)
    q.diamond(15.5,15.5,10.5,10.5,IND,VINE)
    q.ring(15.5,15.5,10.5,HAZE)
    for s in [1,-1]:
        for i in [1,2]:
            q.l([(15.5+s*12,5+i),(15.5+s*10,7+i),(15.5+s*7,4+i)],GOLD if i==1 else BRONZE)
            q.l([(15.5+s*12,25-i),(15.5+s*10,23-i),(15.5+s*7,26-i)],GOLD if i==1 else BRONZE)
    q.glow(15.5,15.5,12,SEA,.68)
    q.star(15.5,15.5,9.5,11.5,BLUE)
    q.jewel(15.5,15.5,3,5,AMETHYST)
    return q


def chalice():
    q=slab(32,'luna',271)
    border(q,32,MARBLE,d=4)
    m=15.5
    rim(q,m,m,13.5,GLD,IND)
    q.ring(m,m,9.5,IRIS)
    q.diamond(m,m,8.5,8.5,INK,ICE)
    q.star(m,m,6.5,6.5,GLD,8)
    q.dot(16,16,FLARE)
    for a in [4,27]:
        for b in [4,27]:q.dot(a,b,HONEY)
    return q


def altar():
    m=Model(PLAIN)
    m.slab(0,1,.0,band(1),SHADOW,base='bottom',cull=('down',))
    m.slab(1,1.5,.35,band(0),PLAIN,skip=('down',))
    m.slab(2.5,.5,1.05,band(4),AURUM,skip=('down',))
    m.slab(3,6.5,2.1,tex('lun_rose',light=6),skip=('up','down'))
    for x in [2.55,13.45]:
        for z in [2.55,13.45]:
            m.strip(x,3,z,2.9,1,2.9,band(1,3,9),top=SHADOW,skip=('down',))
            m.strip(x,4,z,2.4,4.5,2.4,ARMS,skip=('down','up'))
            m.strip(x,8.5,z,2.9,1,2.9,band(2,4,12),top=PLAIN,skip=('up',))
    m.slab(9.5,1,1,band(1),SHADOW)
    m.slab(10.5,.75,.75,band(4),AURUM,skip=('up',))
    m.slab(11.25,1.75,.0,band(2),top='lun_table',base=BLUEGREY)
    m.slab(13,.25,2.15,SHADOW,top=tex('lun_orbit',light=13),skip=('down',))
    # Four low, mirrored corner caps. Keep the full sky above Y=14 free for a renderer.
    for x in [1.95,14.05]:
        for z in [1.95,14.05]:
            m.strip(x,13,z,2.55,.875,2.55,band(4,3,11),top='lun_cup',spin=rotation(45,x,z),skip=('down',))
            m.strip(x,13.875,z,1,.125,1,CURRENT,spin=rotation(45,x,z),skip=('down',),light=14,shade=False)
    return m


def pedestal():
    m=Model(PLAIN)
    m.slab(0,1,1,band(1),SHADOW,base='bottom',cull=('down',))
    m.slab(1,1.5,1.25,band(0),PLAIN,skip=('down',))
    m.slab(2.5,.5,2.5,band(4),AURUM,skip=('down',))
    m.slab(3,1,3.6,band(1),SHADOW,skip=('down',))
    m.slab(4,6,4.15,ARMS,skip=('up','down'))
    for x in (4.5,11.5):
        for z in (4.5,11.5):
            m.strip(x,4,z,1.15,6,1.15,BLUEGREY,spin=rotation(45,x,z),skip=('up','down'))
    m.slab(10,1,3.6,band(3,0,16,8),base=SHADOW,skip=('up',))
    m.slab(11,1,2,band(4),base=AURUM,skip=('up',))
    m.slab(12,1.75,1,band(0),top='lun_cup',base=BLUEGREY)
    for x in [2.5,13.5]:
        for z in [2.5,13.5]:
            m.strip(x,13.75,z,1.5,.25,1.5,AURUM,top=tex(FACET,light=10),skip=('down',),spin=rotation(45,x,z))
    return m


def sanctuary(pack):
    marblepack(pack)
    pack.image('lun_table',altar_table())
    pack.image('lun_cup',chalice())
    pack.image('lun_rose',front_rose())
    pack.film('lun_orbit',[statuary(i/24)for i in range(24)],3)
    pack.ordinary('time_altar',altar())
    pack.ordinary('pedestal',pedestal())
