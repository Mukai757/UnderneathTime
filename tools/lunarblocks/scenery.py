"""Geology, midnight bricks, window tracery, flowers, liquid and manifold fittings."""
from __future__ import annotations
from ink import *
from shape import Model,tex,band,rotation,Pack,PLAIN,SHADOW,STEEL,AURUM,FACET,NS,ALL
from shape import AQUA as CURRENT


def stone(pal,seed,style):
    """Tileable low-contrast, hand-fitted chips for stone, schist and ivory end rock."""
    r=random.Random(seed)
    q=Sheet(32,pal[2])
    for i in range(57):
        x,y=r.randrange(32),r.randrange(32)
        w,h=(r.randint(6,14),r.randint(2,5)) if style==1 else (r.randint(4,10),r.randint(3,8))
        fg=pal[r.choice([1,2,2,2,3])]
        for dx in [x,x-32]:
            for dy in [y,y-32]:
                q.chamfer(dx,dy,dx+w,dy+h,1,fg)
                if i%2==0:q.l([(dx+2,dy),(dx+w-1,dy)],mix(fg,pal[4],.42))
                if i%4==2:q.l([(dx+2,dy+h),(dx+w,dy+h)],mix(fg,pal[0],.52))
    pixels=q.img.load()
    for y in range(32):
        for x in range(32):
            a=pixels[x,y]
            if style==2 and r.random()<.072:
                v=-21 if y%2==0 else -13
            else:v=r.choice([-6,-3,-1,0,0,0,1,4,5])
            pixels[x,y]=(*tint(a,v),255)
    return q


def ore(index):
    palettes=[('#4f535e','#656975','#737681','#81848f','#969da7'),
              ('#1c202e','#30303d','#383946','#424555','#515668'),
              ('#a09d70','#bbb885','#d3ce96','#ded8a0','#f6edbd')]
    crystal=[('#3c3033','#805648','#bf9058','#e4b876','#f8da98','#fff2c7','#fffffa'),
             [DEEP,'#1a4478','#2778b7','#42b4df','#6be1fc','#bcf7ff','#ffffff'],
             ['#140e35','#322053','#4e337d','#8269c7','#b593e8','#d9d6ff','#faffff']][index]
    q=stone(palettes[index],1782+index,index)
    charts=[
      [(5,5,2,3,0),(9,7,2,3,1),(20,5,3,2,1),(25,12,2,3,0),(16,17,4,4,1),(11,20,2,3,1),(4,24,2,2,1),(18,27,3,2,0),(26,23,2,3,1)],
      [(5,6,2,3,1),(9,8,2,3,0),(24,5,3,3,0),(21,11,2,2,1),(11,18,2,4,0),(16,19,3,5,1),(5,26,2,2,0),(25,25,3,3,1)],
      [(7,6,3,3,0),(13,5,2,2,1),(24,10,3,4,1),(18,16,2,3,1),(10,18,3,4,0),(23,23,3,4,1),(27,25,2,2,1),(7,27,2,2,1)]
    ]
    for x,y,w,h,flip in charts[index]:
        d=-1 if flip else 1
        q.l([(x-d*(w+1),y+h),(x-d*w,y+1),(x+d*w,y-h+1),(x+d*(w+2),y-h-1)],crystal[1])
        q.poly([(x-d*w,y+1),(x,y-h),(x+d*w,y-h),(x+d*w,y+1),(x,y+h),(x-d*w,y+h)],crystal[0])
        q.poly([(x-d*(w-1),y),(x,y-h+1),(x+d*w,y-h+1),(x,y+1),(x-d*w,y+h-1)],crystal[4])
        q.poly([(x-d*(w-1),y+h-1),(x+d*(w-1),y-h+2),(x+d*(w-1),y+1),(x,y+h-1)],crystal[2])
        q.l([(x-d*(w-1),y+2 if h>2 else y),(x,y-1),(x+d*(w-1),y-h+1)],crystal[3])
        q.dot(x,y-h+1,crystal[6])
        q.dot(x-d*w,y+h-1,crystal[5])
        q.dot(x-d*(w+2),y+1,crystal[1])
        if h>=4:
            q.glow(x-1,y-2,5,crystal[4],.31)
            q.star(x-d,y-1,2,3,crystal,4)
    return q


def bricks():
    q=Sheet(32,K)
    r=random.Random(939)
    for row in range(4):
        for start in range(-(row%2)*8,32,16):
            y=row*8
            tone=r.choice(['#1b2547','#212d4e','#18223f','#232e4c','#1a264a'])
            q.rect(start,y,start+14,y+6,tone)
            q.l([(start,y+5),(start,y+1),(start+1,y),(start+13,y)],mix(tone,LILAC,.28))
            q.l([(start+1,y+6),(start+14,y+6),(start+14,y+1)],INK)
            q.l([(start+2,y+3),(start+6,y+3),(start+10,y+2)],tint(tone,6))
            q.l([(start+6,y+5),(start+11,y+5),(start+13,y+4)],tint(tone,-6))
            if row==1 and start>0:q.dot(start+5,y+3,IRIS)
    return q


def casing():
    q=slab(32,'luna',612)
    border(q,32,MARBLE,d=4)
    # Pale iris plates. Only the bevels, not the whole case, use yellow metal.
    for a,b,col in [(6,10,FROST),(7,10,MILK)]:
        q.poly(octagon(a,a,31-a,31-a,4),None,col)
    q.diamond(15.5,15.5,10.5,10.5,None,VEIL)
    q.diamond(15.5,15.5,4.5,4.5,HONEY,GOLDHI)
    q.diamond(15.5,15.5,3.5,3.5,INK)
    q.diamond(15.5,15.5,1.5,1.5,SILVER,ICE)
    for x in [0,31]:
        for y in [0,31]:
            a=1 if x==0 else -1;b=1 if y==0 else -1
            q.poly([(x,y),(x+5*a,y),(x,y+5*b)],IND)
            q.l([(x+2*a,y+6*b),(x+6*a,y+2*b)],HONEY)
            q.l([(x+1*a,y+4*b),(x+4*a,y+b)],GOLD)
            q.dot(x+a,y+b,PALE)
    return q


def inlay():
    q=slab(32,'noct',969)
    border(q,32,STONE,d=4)
    c=15.5
    q.diamond(c,c,14.5,14.5,None,GOLD)
    q.diamond(c,c,12.5,12.5,None,HONEY)
    q.ring(c,c,10.5,AQUA)
    q.glow(c,c,14,SEA,.52)
    for i in range(8):
        a=i/8
        b=point(c,c,11.5 if i%2 else 13.5,a)
        l,r=(point(c,c,3,a+j/16)for j in (-1,1))
        q.poly([l,b,r,(c,c)],MILK if i%2 else PALE)
        q.poly([l,b,(c,c)],AQUA if i%2 else GOLD)
    q.diamond(c,c,4.5,4.5,IND,ICE)
    q.diamond(c,c,2.5,2.5,ICE,WATER)
    for a in (4,27):
        for b in (4,27):q.diamond(a,b,1,1,ICE)
    return q


def clockface():
    q=slab(32,'midnight',492)
    c=15.5
    border(q,32,MARBLE,d=4)
    q.ring(c,c,15.5,IND,IND)
    q.ring(c,c,14.5,GOLD)
    q.ring(c,c,13.5,VEIL)
    q.ring(c,c,9.5,DUSK)
    q.rays(c,c,12.5,11,12,SILVER)
    q.rays(c,c,13.5,10,4,GOLDHI)
    q.glow(c,c,10,SEA,.55)
    for i in [0,1,3,6,9]:q.diamond(*point(c,c,12,i/12),1,1,PALE if i!=1 else ICE)
    q.arc(c,c,7.5,.26,.75,SEA)
    q.arc(c,c,7.5,.75,1,ICE)
    # The short hand points at I while the minute hand marks the thirteenth hour.
    q.poly([(14.5,16),(15.5,4),(16.5,16)],GOLDHI)
    q.poly([(15,15),(20,8),(16,17)],ICE)
    q.l([(14,18),(18,13)],CLOUD)
    q.diamond(c,c,2.5,2.5,IND,GOLD)
    q.diamond(c,c,1,1,FLARE)
    return q


def tracery():
    # Binary alpha only. Cutout glass keeps distant architecture visible.
    q=Sheet()
    for i,col in enumerate([IND,FROST]):
        q.rect(i,i,31-i,31-i,CLEAR,col)
    for x in [0,31]:
        for y in [0,31]:
            sx=-1 if x else 1;sy=-1 if y else 1
            def p(a,b):return x+a*sx,y+b*sy
            q.poly([p(1,1),p(8,1),p(1,8)],IND)
            q.l([p(2,7),p(7,2)],GOLD)
            q.dot(*p(2,2),ICE)
            q.l([p(1,13),p(3,10),p(3,8),p(8,3),p(10,3),p(13,1)],ICE)
    q.l([(7,13),(13,7)],'#ceefff')
    q.l([(6,12),(9,9)],AQUA)
    q.l([(18,24),(24,18)],'#b9dbf3')
    q.dot(23,21,ELECTRIC)
    return q


def current_frame(frame,flow):
    w=64 if flow else 32
    q=Sheet(w)
    pal=['#181939','#282651','#403b80','#524997','#326dac','#479fe0','#7bdaef','#c2f6ff','#f0ffff']
    phase=frame/16
    pixels=q.img.load()
    for j in range(w):
        for i in range(w):
            x=TAU*i/32;y=TAU*(j/32-(phase if flow else 0));t=TAU*phase
            a=x+math.sin(2*y+t)*.24+math.cos(2*x+y-t)*.27
            b=y+math.sin(x-t)*.47+math.sin(x*2+y+t)*.22
            layer=math.sin(2*a+math.cos(b-t))+.65*math.cos(2*b-a+t)+.5*math.cos(b+2*a+t)
            ridge=1-abs(math.sin(2*a+b+layer*.8+math.cos(t)))
            ridge2=1-abs(math.sin(2*b-a+.48*layer+.6*math.sin(t)))
            ripple=.06*math.cos(5*a-3*b+t)+.035*math.sin(8*b+t)
            strength=.35+.142*layer+.3*ridge**4+.24*ridge2**3+ripple
            step=round(strength*18)/18
            pixels[i,j]=(*ramp(pal,step),232 if step<.7 else 250)
    for i in range(4):
        for dx in range(w//32):
            for dy in range(w//32):
                x=round(3+i*7+1.5*math.cos(TAU*(phase+i/4)))+dx*32
                y=(round((6+i*17)+math.sin(TAU*(phase+i/4))*2+(phase*32 if flow else 0)))%32+dy*32
                r=max(0,math.sin(TAU*(phase+i/4)))
                if r>.58:
                    for off in (-32,0,32):
                        q.star(x,y+off,1.5*r,2.5*r,BLUE,4)
    return q


def rocks_and_water(pack):
    for i,k in enumerate(('timesand_ore','deep_time_ore','void_ore')):
        pack.image(k,ore(i))
        pack.ordinary(k,Model(k).solid(k))
    for k,paint in [('obsidian_bricks',bricks),('brass_casing',casing),('star_inlay',inlay),
                    ('station_clock',clockface),('rift_glass',tracery)]:
        pack.image(k,paint())
        glow={'star_inlay':8,'station_clock':12,'rift_glass':3}.get(k,0)
        m=Model(k,'cutout' if k=='rift_glass'else None)
        m.solid(k,light=glow)
        pack.ordinary(k,m)
    for flow in (False,True):
        key='chronoplasm_'+('flow'if flow else 'still')
        pack.film(key,[current_frame(i,flow)for i in range(16)],3)
    pack.ordinary('chronoplasm',{'textures':{'particle':NS+'chronoplasm_still'}},False)


def flower(ripe):
    q=Sheet()
    leaves=['#102541','#164759','#247479','#4ca49c','#8bdbc8','#d5ffda']
    # Distinct bud and mature stage, including the petals under the emission point.
    for y in range(12,32):
        x=16+round(1.2*math.sin((y-11)*.39))
        q.l([(x-1,y),(x+1,y)],leaves[1]);q.dot(x,y,leaves[3])
    sprigs=[(15,29,4,21),(17,30,27,18),(16,26,10,14)]
    if ripe:sprigs.append((16,24,22,14))
    for i,(x,y,u,v) in enumerate(sprigs):
        dx=1 if u>x else -1
        q.poly([(x,y),(x+dx*3,y-7),(u,v),(u-dx*2,v+5),(x+dx*2,y-1)],leaves[1])
        q.poly([(x,y-2),(x+dx*3,y-6),(u,v),(u-dx*3,v+5)],leaves[3])
        q.l([(x,y-1),(u-dx*2,v+2),(u,v)],leaves[4])
        q.l([(x,y),(u-dx*3,v+5)],leaves[2])
    if ripe:
        q.l([(12,17),(18,10),(19,9)],leaves[1])
        q.l([(17,17),(24,11)],leaves[3]);q.diamond(24,10,2,3,LILAC,VINE)
        c=(14.5,10)
        for i in (1,3,5,7,0,2,4,6):
            a=i/8
            col=AMETHYST if i%2 else BLUE
            u,v=point(*c,8 if i%2 else 9.6,a)
            p=point(*c,5.7,a-.066);w=point(*c,5.7,a+.066)
            q.poly([c,p,(u,v),w],col[3],col[1])
            q.poly([c,p,(u,v)],col[5])
            q.l([(u,v),point(*c,5,a),c],col[4])
        q.star(*c,6,6,AMETHYST,8)
        q.diamond(*c,3,3,HONEY,GOLDHI)
        q.diamond(*c,1,2,PALE)
        q.dot(9,3,MILK);q.dot(5,15,AQUA);q.dot(26,5,PALE)
    else:
        q.poly([(16,18),(10,13),(9,6),(15,9),(20,4),(22,12)],'#23466d')
        q.poly([(16,17),(10,12),(10,7),(14,10),(20,7),(19,12)],'#55b8bc')
        q.jewel(16,9,4,7,AMETHYST)
        q.poly([(16,17),(11,12),(10,9),(15,12),(21,9),(20,13)],leaves[2])
        q.l([(10,9),(15,12),(21,9)],leaves[4])
    return q


def star_petal():
    q=Sheet(16)
    q.poly([(7,15),(3,7),(5,3),(8,0),(12,5),(12,7)],MIST)
    q.poly([(7,14),(4,7),(7,1),(9,4),(9,7)],LILAC)
    q.l([(7,14),(8,6),(8,1)],MOON)
    q.l([(7,13),(11,7),(10,5)],AQUA)
    return q


def herb(pack):
    pack.image('lun_petal',star_petal())
    for ripe in (False,True):
        k='chronostice_ripe'if ripe else 'chronostice'
        pack.image(k,flower(ripe))
        m=Model(k,'cutout')
        m.extra['ambientocclusion']=False
        h=14 if ripe else 9
        lo,hi=(.85,15.15)if ripe else (2.4,13.6)
        # Back-to-back, paper-thin cutouts fold around a luminous bud.
        for angle in (45,-45):
            m.box((lo,0,7.995,hi,h,8.005),k,skip=('up','down','east','west'),
                  faces={'south':tex(k,(16,0,0,16))},spin=rotation(angle),shade=False,light=6 if ripe else 0)
        if ripe:
            for v in (-1,1):
                m.box((6.1,10.3,7.98,9.9,14,8.02),'lun_petal',skip=('up','down','east','west'),
                    spin=('x',45*v,(8,10.1,8)),light=8,shade=False)
                m.box((7.98,10.3,6.1,8.02,14,9.9),'lun_petal',skip=('up','down','north','south'),
                    spin=('z',45*v,(8,10.1,8)),light=8,shade=False)
            m.strip(8,10.4,8,1.4,2.35,1.4,'lun_citrine',spin=rotation(),light=12,shade=False)
        pack.model(k,m)
    pack.state('chronostice',{'variants':{'ripe=false':{'model':NS+'chronostice'},'ripe=true':{'model':NS+'chronostice_ripe'}}})
    pack.icon('chronostice',{'parent':'minecraft:item/generated','textures':{'layer0':NS+'chronostice_ripe'}})


def socket():
    q=slab(16,'luna',33)
    for i,c in enumerate((IND,FROST,GOLDHI)):
        q.poly(octagon(i,i,15-i,15-i,3-i),None,c)
    q.circle(7.5,7.5,4.5,INK,BRONZE)
    q.diamond(7.5,7.5,3.5,3.5,WATER,AQUA)
    q.diamond(7.5,7.5,1.5,1.5,FLARE,ICE)
    return q


def pipeline(phase):
    q=slab(16,'noct',63)
    for a in (0,15):
        d=1 if a==0 else -1
        for i,col in enumerate([IND,FROST,SILVER,CLOUD,IND]):
            q.l([(a+i*d,0),(a+i*d,15)],col)
    for y in range(16):
        t=(math.cos(TAU*(phase+y/8))+1)/2
        q.l([(6,y),(9,y)],ramp(BLUE,.25+.41*t))
        q.dot(7,y,ramp(BLUE,.56+.41*t))
    return q


def plumbing(pack):
    pack.image('conduit',socket())
    pack.film('lun_pipe',[pipeline(i/8)for i in range(8)],4)
    node=Model('conduit')
    node.box((5,5,5,11,11,11),'conduit',light=5)
    pack.model('conduit_core',node)
    item=Model('conduit');item.pieces.extend(node.pieces)
    parts=[{'apply':{'model':NS+'conduit_core'}}]
    for face in ('up','down','north','south','west','east'):
        k='conduit_'+face
        parts.append({'when':{face:'true'},'apply':{'model':NS+k}})
        arm=Model('conduit')
        axis={'up':1,'down':1,'east':0,'west':0,'south':2,'north':2}[face]
        positive=face in ('up','east','south')
        def add(f,t,r,material,glow=0,closed=True):
            a,b=[8-r]*3,[8+r]*3
            a[axis],b[axis]=(11+f,11+t)if positive else (5-t,5-f)
            omit=()if closed else (('west','east'),('up','down'),('south','north'))[axis]
            angle=90 if axis==0 else 0
            caps={'west','east'} if axis==0 else {'up','down'} if axis==1 else {'north','south'}
            # Axial UVs also line up around elbows; cut ends use rigid stone.
            fm={key:tex(SHADOW if key in caps else material,rot=angle,light=glow)for key in ALL}
            arm.box((*a,*b),SHADOW,faces=fm,skip=omit)
        add(0,5,2.18,'lun_pipe',7,False)
        add(3.25,4.45,2.75,band(4,2,14))
        pack.model(k,arm)
        if face in ('up','down'):item.pieces.extend(arm.pieces)
    # The item is isolated, so the two otherwise connected ends need finished caps.
    item.box((5.5,15.35,5.5,10.5,16,10.5),band(1),top='conduit',skip=('down',))
    item.box((5.5,0,5.5,10.5,.65,10.5),band(1),base='conduit',skip=('up',))
    pack.state('conduit',{'multipart':parts})
    pack.icon('conduit',item.as_dict())


def scenery(pack):
    rocks_and_water(pack)
    herb(pack)
    plumbing(pack)
