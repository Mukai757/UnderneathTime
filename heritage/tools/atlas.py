"""Draw a high-resolution isometric field atlas from the generated vanilla voxel data.
Coordinates in the listing refer to player positions (not to sign height). No texture packs used.
"""
from pathlib import Path
from functools import lru_cache
from math import sin,cos,radians,hypot,atan2
from collections import defaultdict
from PIL import Image,ImageDraw,ImageFont
import itertools
import random
import argparse
import numpy as np
import generate
from blueprint import BASE,AIR,SPAWNS

OUT=BASE/'guide'
W,H=3200,2100
FONTROOT=Path('C:/Windows/Fonts')
FACES={
 'title':'SOURCEHANSANSCN-HEAVY.OTF',
 'strong':'SourceHanSansCN-Bold.otf',
 'base':'SourceHanSansCN-Medium.otf',
 'regular':'SourceHanSansCN-Regular.otf',
 'code':'CascadiaMono.ttf',
 'latin':'bahnschrift.ttf',
}
@lru_cache(None)
def font(face,size):
    return ImageFont.truetype(str(FONTROOT/FACES[face]),size)

def text(d,x,y,s,size,fill,face='base',anchor='lm',spacing=0):
    f=font(face,size)
    if not spacing:d.text((x,y),s,font=f,fill=fill,anchor=anchor);return
    for k in s:
        d.text((x,y),k,font=f,fill=fill,anchor=anchor);x+=f.getlength(k)+spacing

def rgb(color):
    return tuple(bytes.fromhex(color.strip('#')))
def shade(c,amount):
    return tuple(max(0,min(255,int(m*amount+.5))) for m in c)
def blend(a,b,t):
    return tuple(round(x*(1-t)+y*t) for x,y in zip(a,b))
def fixed(v,a,b):
    return max(a,min(b,v))
def line(d,pts,color,width=2):
    d.line([(round(i),round(j)) for i,j in pts],fill=color,width=width,joint='curve')
def badge(d,x,y,r,txt,accent,size=28):
    outer=[(x+sin(i*3.14159/3)*r,y+cos(i*3.14159/3)*r) for i in range(6)]
    d.polygon(outer,fill=INK,outline=accent,width=3)
    text(d,x,y-1,txt,size,WHITE,'code','mm')
INK='#0a1929';WHITE='#f8f2dd';PALE='#c7d9db';ASH='#8faebb';FAINT='#44616f'
GOLD='#ffd078';TEAL='#73ead1';PINK='#ffabc3'
palette={
 'air':'000000',
 'acacia_planks acacia_stairs acacia_slab':'cf713c',
 'waxed_cut_copper':'db854e','waxed_exposed_cut_copper':'b47653',
 'waxed_weathered_cut_copper':'439e97','waxed_oxidized_cut_copper':'267d7e',
 'stripped_dark_oak_log dark_oak_planks dark_oak_slab dark_oak_stairs':'6e4733',
 'dark_oak_log':'4e332b','oak_log':'805639','oak_slab oak_planks':'ca9959','stripped_spruce_log':'926443',
 'spruce_stairs spruce_planks':'94613d','oak_fence':'be8d51','jungle_planks':'a77a50',
 'birch_slab':'d0ac74','yellow_terracotta':'d59a3b','white_terracotta':'e3b59c',
 'bricks brick_slab':'ad5745','granite':'ac6c53',
 'purpur_block purpur_slab purpur_stairs':'b382ca','purpur_pillar':'976bae',
 'amethyst_block amethyst_cluster':'a371de',
 'soul_lantern sea_lantern':'bafff2','glowstone shroomlight ochre_froglight lantern':'ffd782',
 'verdant_froglight':'d0ffd6','pearlescent_froglight end_rod':'ffe9f0',
 'dark_prismarine dark_prismarine_slab':'265456','prismarine_bricks':'55a797',
 'diamond_block':'47d1da','iron_block iron_bars':'b2c4c6','gold_block light_weighted_pressure_plate':'f5bb35',
 'emerald_block':'0ac283','lapis_block':'244fc3','coal_block':'243047',
 'polished_blackstone polished_blackstone_slab':'393c50','polished_blackstone_bricks':'2a2a3f',
 'polished_basalt':'43435a','polished_deepslate deepslate_bricks':'474b5e',
 'obsidian crying_obsidian':'27263f','bedrock':'292d39',
 'chiseled_quartz_block quartz_slab quartz_stairs':'f1ead9','quartz_block quartz_pillar':'f4f0dd',
 'smooth_quartz':'f5edda','end_stone_bricks':'e6e7a5','snow_block':'e2f2f8',
 'stone_bricks stone_brick_slab stone_brick_stairs chiseled_stone_bricks':'8c9da5',
 'smooth_stone smooth_stone_slab polished_andesite':'9caaaf','cracked_stone_bricks':'74868f',
 'mossy_stone_bricks':'687c6f','chain rail anvil':'434451',
 'sandstone sandstone_slab sandstone_stairs smooth_sandstone cut_sandstone':'e3c792',
 'sand':'ecd3a9','raw_copper_block copper_ore':'ac804b','iron_ore raw_iron_block':'bd9072',
 'raw_gold_block':'cc9937','deepslate_copper_ore coal_ore':'6c6669',
 'redstone_block red_wool':'c54135','redstone_lamp':'a2673d','red_stained_glass':'fa5828',
 'lime_wool':'80bd36','lime_terracotta':'70a645','green_terracotta':'4d8242',
 'lime_stained_glass':'95d459','magenta_wool magenta_stained_glass':'bd46ac','black_wool':'241f2f',
 'blue_terracotta':'3659a3','cyan_terracotta':'298992','light_blue_terracotta light_blue_wool':'529edd',
 'cyan_stained_glass':'358c9e','light_blue_stained_glass':'7bb9df','white_stained_glass glass':'b2d6db',
 'yellow_stained_glass':'f4bc63','orange_stained_glass':'e39240','blue_stained_glass':'3653a2',
 'purple_stained_glass purple_carpet':'9250ba','tinted_glass':'3b465e',
 'blue_orchid':'79d2dd','azure_bluet lily_of_the_valley white_wool':'f7edd7',
 'yellow_wool hay_block':'e8aa47','grass_block':'729c59','dirt coarse_dirt':'9b664a',
 'moss_block fern':'5d9856','azalea_leaves':'45886a','flowering_azalea_leaves':'76a36b',
 'cherry_leaves':'ffa7bb','pumpkin':'e59b29','flower_pot':'ba644b',
 'oak_wall_sign birch_wall_sign dark_oak_wall_sign bamboo_wall_sign':'cda164',
 'crafting_table bookshelf chiseled_bookshelf':'8b5b43','lightning_rod':'d68b59','lodestone':'c2ccd3'
}
COL={k:rgb(v) for keys,v in palette.items() for k in keys.split()}
LIT=set('verdant_froglight pearlescent_froglight end_rod ochre_froglight sea_lantern lantern soul_lantern glowstone shroomlight'.split())
FOLIAGE={'azalea_leaves','flowering_azalea_leaves','cherry_leaves'}

@lru_cache(None)
def model(block):
    b=block.partition('[')[0]
    size=1.0;floor=0;top=1
    if b.endswith('_slab'):
        if 'type=top' in block:floor=.5
        else:top=.5
    elif b in ('lantern','soul_lantern'):
        size=.58
        if 'hanging=true' in block:floor=.3
        else:top=.7
    elif b in ('lightning_rod','chain','oak_fence','iron_bars','end_rod'):size=.32
    elif b in ('light_weighted_pressure_plate','rail','purple_carpet'):top=.1
    elif b.endswith('_wall_sign'):size=.52;floor=.22;top=.82
    elif b in ('fern','blue_orchid','lily_of_the_valley','azure_bluet','flower_pot'):size=.4;top=.6
    return b,size,floor,top

def background(n):
    canv=Image.new('RGB',(W,H),INK)
    d=ImageDraw.Draw(canv)
    tone=rgb(['#183245','#28303d','#183c45','#24304d','#162b48'][n])
    start=rgb('#091526')
    # Smooth sky glow sampled directly in atlas coordinates.
    xs=np.linspace(-1,1,2275,dtype=np.float32)
    ys=np.linspace(-1,1,H,dtype=np.float32)
    weight=np.maximum(0,1.0-np.sqrt(xs[None,:]**2+ys[:,None]**2)*.79)
    field=np.empty((H,2275,3),np.uint8)
    for idx,col in enumerate(tone):
        edge=.55*start[idx]+.45*col
        center=.68*col+.32*rgb('#315864')[idx]
        field[:,:,idx]=np.clip(edge+(center-edge)*np.sin(weight*1.57),0,255).astype(np.uint8)
    canv.paste(Image.fromarray(field),(0,0))
    d=ImageDraw.Draw(canv)
    d.rectangle((2275,0,W,H),fill='#0a1929')
    star=random.Random(n*1721)
    for _ in range(750):
        x,y=star.randint(20,2250),star.randint(20,H-40)
        r=star.choice([1,1,1,1,2])
        d.ellipse((x-r,y-r,x+r,y+r),fill=blend(tone,rgb('#cfeaf1'),star.uniform(.08,.4)))
    for x in range(70,2230,68):
        for y in range(330,1930,68):
            d.point((x,y),'#7895a0')
            if (x-70)%272==0 and (y-330)%272==0:
                line(d,[(x-6,y),(x+6,y)],'#41616e',1)
                line(d,[(x,y-6),(x,y+6)],'#41616e',1)
    return canv

class View:
    def __init__(self,city,index,rectangle,angle,elevation,zoom=2):
        _,x0,z0,x1,z1,y0=city.sites[index]
        self.cols={(x,z):{y:b for y,b in col.items() if b!=AIR} for (x,z),col in city.blocks.items()
                     if x0<=x<=x1 and z0<=z<=z1}
        self.entities=[(x,y,z,block) for (x,z),col in self.cols.items() for y,block in col.items()]
        self.x0=x0;self.z0=z0
        self.o=(x0+x1)/2,y0,(z0+z1)/2
        self.rect=rectangle
        self.a=radians(angle);self.b=radians(elevation)
        self.s=sin(self.a);self.c=cos(self.a);self.t=sin(self.b);self.u=cos(self.b)
        self.zoom=zoom
        self.scale=1;self.ox=0;self.oy=0
        pts=[self.proj(x,y,z) for (x,z),col in self.cols.items() if col for y in (min(col),max(col)+1)]
        xx,yy=zip(*pts)
        a,b,A,B=self.rect
        self.scale=min((A-a)/(max(xx)-min(xx)+2),(B-b)/(max(yy)-min(yy)+2))
        self.ox=(A-a)/2-(max(xx)+min(xx))/2*self.scale
        self.oy=(B-b)/2-(max(yy)+min(yy))/2*self.scale
        self.px,self.pz=(1 if self.s>=0 else -1),(1 if self.c>=0 else -1)
        self.dx=(self.c*self.scale,self.s*self.scale*self.t)
        self.dz=(-self.s*self.scale,self.c*self.scale*self.t)
        self.dy=(0,-self.scale*self.u)
        self.shadow=self.shadows()
    def proj(self,x,y,z):
        x=x-self.o[0];z=z-self.o[2];y=y-self.o[1]
        return ((x*self.c-z*self.s)*self.scale+self.ox,((x*self.s+z*self.c)*self.t-y*self.u)*self.scale+self.oy)
    def citypoint(self,x,z,y=None):
        col=self.cols.get((x,z),{})
        if y is None:y=max(col,default=self.o[1])+1
        a,b=self.proj(x+.5,y,z+.5)
        return a+self.rect[0],b+self.rect[1]
    def shadows(self):
        x0=min(x for x,z in self.cols);z0=min(z for x,z in self.cols)
        x1=max(x for x,z in self.cols);z1=max(z for x,z in self.cols)
        y0=min(y for _,y,_,_ in self.entities);y1=max(y for _,y,_,_ in self.entities)
        a=np.zeros((x1-x0+1,z1-z0+1,y1-y0+1),bool)
        for x,y,z,b in self.entities:
            if model(b)[1]>.85 and 'glass' not in b:a[x-x0,z-z0,y-y0]=True
        sh=np.zeros_like(a)
        # A soft, high light from the left (west) is sampled in integer voxel space.
        for h in range(1,min(45,a.shape[2])):
            dx=max(1,round(h*.78));dz=max(1,round(h*.41))
            if dx>=a.shape[0] or dz>=a.shape[1]:continue
            sh[dx:,dz:,:-h]|=a[:-dx,:-dz,h:]
        return (x0,z0,y0,sh)
    def render(self,canvas):
        a,b,A,B=self.rect
        q=self.zoom
        layer=Image.new('RGBA',((A-a)*q,(B-b)*q))
        d=ImageDraw.Draw(layer,'RGBA')
        dx,dz=self.px,self.pz
        def point(i,j,k):v,w=self.proj(i,j,k);return int(v*q+.5),int(w*q+.5)
        def depth(o):
            x,y,z,_=o;return self.s*self.u*x+self.t*y+self.c*self.u*z
        xo,zo,yo,shadow=self.shadow
        cells={p:col for p,col in self.cols.items()}
        solid={(x,y,z) for x,y,z,state in self.entities if model(state)[1]==1 and model(state)[2:]==(0,1)}
        for x,y,z,state in sorted(self.entities,key=depth):
            block,size,base,top=model(state)
            showx=size!=1 or (x+dx,y,z) not in solid
            showz=size!=1 or (x,y,z+dz) not in solid
            showy=top<1 or (x,y+1,z) not in solid
            if not (showx or showz or showy):continue
            tint=COL[block]
            noise=(x*200231+y*634813+z*343411)%223/223
            mult=.962+noise*.067
            if block in FOLIAGE:mult=.83+noise*.31
            if shadow[x-xo,z-zo,y-yo]:mult*=.79;tint=blend(tint,(115,133,179),.15)
            if block in LIT:mult=1.1
            hi=tint if block in LIT else shade(tint,.89*mult)
            lo=tint if block in LIT else shade(tint,.64*mult)
            if dx>0:hi,lo=lo,hi
            gap=(1-size)/2
            lx,hx=(x+gap,x+1-gap) if dx>0 else (x+1-gap,x+gap)
            lz,hz=(z+gap,z+1-gap) if dz>0 else (z+1-gap,z+gap)
            L,U=y+base,y+top
            nf=point(hx,U,hz);fx=point(lx,U,hz);fz=point(hx,U,lz);bk=point(lx,U,lz)
            front=point(hx,L,hz)
            if showx:
                d.polygon((nf,fz,point(hx,L,lz),front),fill=hi)
                if size>=.8 and self.scale>7:d.line((front,nf),fill=shade(hi,.87),width=1)
            if showz:
                d.polygon((nf,fx,point(lx,L,hz),front),fill=lo)
            if showy:
                m=sum((x+u,y+1,z+v) in solid for u,v in ((-1,0),(1,0),(0,1),(0,-1)))
                color=shade(tint,mult*(1.04-.062*m))
                d.polygon((nf,fx,bk,fz),fill=color)
                if self.scale>=7 and size>=.8:
                    d.line((fx,bk,fz),fill=shade(color,.91),width=1)
                    d.line((fx,nf,fz),fill=blend(color,(255,250,237),.23),width=1)
                    if 'glass' in block:d.line((fz,fx),fill=blend(color,(252,252,255),.34),width=1)
                    if block in FOLIAGE:
                        px,py=point(x+.5,U,z+.5)
                        d.ellipse((px-1,py-1,px+1,py+1),fill=shade(color,1.24))
        if q>1:layer=layer.resize((A-a,B-b),Image.Resampling.LANCZOS)
        canvas.paste(layer,(a,b),layer)

def compass(d,x,y,view,accent):
    ax=view.s;ay=-view.c*view.t
    norm=hypot(ax,ay);ax/=norm;ay/=norm
    for r,col in ((63,FAINT),(48,'#68838e')):
        d.ellipse((x-r,y-r,x+r,y+r),outline=col,width=2)
    for i in range(24):
        u=sin(i*3.14159/12);v=cos(i*3.14159/12)
        line(d,[(x+u*52,y+v*52),(x+u*(72 if i%6==0 else 61),y+v*(72 if i%6==0 else 61))],ASH,2)
    p=(x+ax*54,y+ay*54);s=(x-ax*46,y-ay*46)
    p1=(x+ay*11,y-ax*11);p2=(x-ay*11,y+ax*11)
    d.polygon([p,p1,p2],fill=accent);d.polygon([s,p1,p2],fill=ASH)
    text(d,x+ax*90,y+ay*90,'N',25,WHITE,'code','mm')

def marker(d,view,x,z,offx,offy,num,accent,at=None):
    px,py=view.citypoint(x,z,at)
    qx,qy=px+offx,py+offy
    line(d,[(px,py),(qx,qy)],'#17293a',7);line(d,[(px,py),(qx,qy)],accent,3)
    d.ellipse((px-7,py-7,px+7,py+7),fill=accent,outline=INK,width=3)
    badge(d,qx,qy,34,'%02d'%num,accent,24)

pages={
 1:dict(title='时砂矿港',roman='THE HOURGLASS PORT',sub='一世界   /   资源',accent=GOLD,
        desc='木牌保留了航线，矿港围绕旧渡口重建。',origin='13   /   109   /   364',
        source='按旧传送牌定位，港区、钟楼与工坊为重制新建。',
        shots=[(0,(70,325,2190,1900),148,47)],
        spots=[
        (0,13,364,-36,-116,'潮汐钟盘','落地面南，右侧中转，左侧出城。',109),
        (0,13,357,103,-56,'旧渡口','从钟盘回望，原牌通往二世界。',120),
        (0,-1,378,-97,20,'矿务局','用粗铁、粗金或煤炭换取时间。',119),
        (0,27,378,66,41,'补给行','带上面包和火把，再去野外。',119),
        (0,13,401,-85,-48,'停摆钟楼','进门从两侧夹层寻找旧档案。',152),
        (0,-24,364,-136,-28,'露天吊场','夜间亮起的铜梁指向装卸区。',122),
        (0,49,365,120,-42,'工匠铺','五种辅料，含黄铜压板。',122),
        (0,-17,335,-118,-7,'旧港船坞','踏上栈桥，登上浮空驳船。',136),
        (0,42,337,108,-37,'悬晶温室','在玻璃穹顶下阅读矿晶手记。',127)]),
 2:dict(title='白陶城',roman='THE CERAMIC TERRACES',sub='二世界   /   城邦',accent=TEAL,
        desc='走过双翼日晷，沿点灯的旧路向南。',origin='−134   /   109   /   189',
        source='北台比原档高 38 格。保留转角、双层地坪、商馆屋顶与紫珀梯。',
        shots=[(0,(65,328,2200,1895),31,47)],
        spots=[
        (0,-134,189,-90,-60,'旧门落点','旧传送记录所指的白陶北台。',114),
        (0,-123,206,87,-79,'双翼日晷','西北有中转站与野外出口。',118),
        (0,-135,236,-92,-49,'青金廊市','蓝顶柱廊内有灯、晶簇与花盆。',119),
        (0,-94,238,115,-30,'东楼望台','海晶石门内记录着旧票价。',119),
        (0,-123,273,93,65,'日落商馆','沿主轴入堂，旧价与矿物回收分列两侧。',124),
        (0,-148,260,-17,117,'紫珀阶梯','向西下四格，进入低台。',108),
        (0,-168,242,-105,-26,'存储之屋','寻访椭圆屋顶下的一天储存器。',116),
        (0,-170,273,-107,44,'六矿加工间','铁皮长棚下是一排运输中的矿样。',111)]),
 3:dict(title='四相环城',roman='THE MERIDIAN RING',sub='三世界   /   开发',accent=PINK,
        desc='四色道路汇在中央。向东走，金踏板在门左。',origin='543   /   109   /   271',
        source='按圆城地表和旧照铺设。原地坪抬高 43 格，内装及展陈按线索补建。',
        shots=[(0,(70,325,2190,1900),-31,48)],
        spots=[
        (0,543,271,0,-103,'四相钟亭','中转与出城在南北两侧。',115),
        (0,521,253,-104,-41,'紫珀商行','金道北侧，四种旧价货物均可买到。',125),
        (0,527,229,-104,-69,'青塔','翠色石顶下有旧时观测笔记。',119),
        (0,561,239,67,-87,'绿轨公园','绿色道路旁，旧月台仍在等车。',118),
        (0,524,284,-90,52,'行匠工坊','金道南侧，补给玻璃与金属。',122),
        (0,528,303,-38,98,'深渊研究所','黑顶下藏有早年时空理论。',116),
        (0,573,299,92,70,'木台模型馆','沿红道寻访五处小型展台。',116),
        (0,616,263,14,-135,'东门金踏板','蓝道尽头左转，找旧照片里的木牌。',135),
        (0,612,281,118,27,'星港快线','朝向东门，右侧两牌接驳异地。',111)]),
 4:dict(title='星港快线',roman='THE ORBITAL LINE',sub='三世界   /   异地接驳',accent=TEAL,
        desc='从四相环城东门出发。往返三处旧址均免费。',origin='612   /   109   /   278',
        source='十字舱体与农庄参考原地表。会议室仅存地图坐标，内部为新设计。',
        shots=[(1,(140,300,2140,1250),-20,49),(2,(145,1330,880,1880),30,57),(3,(1195,1260,2100,1870),-31,45)],
        spots=[
        (1,779,198,-72,-73,'轨道站主舱','抵达高度 194。南面两块牌可换乘。',207),
        (1,779,145,-80,-25,'北观景窗','穿过金色纵舱，抵达覆雪的窗边。',204),
        (1,694,198,-100,-50,'西翼实验室','从主舱西行，经连廊至外接舱。',205),
        (1,830,198,104,0,'东翼授时台','记录航程中消失的一分钟。',204),
        (1,779,251,95,45,'发射井','沿脚下的海晶灯径直向南。',205),
        (2,411,176,-77,-63,'空间站会议室','高度 13。旧小地图唯一具名地标。',13),
        (3,852,415,-76,5,'黑紫伞下','农庄的西南角藏着旧照留影点。',114),
        (3,875,393,63,-65,'沙庭东农庄','橙色屋檐旁排列着熟透的南瓜。',111),
        (3,860,418,73,56,'返程路标','回到东门或换乘轨道站主舱。',112)])
}

def poster(n,towns,preview=False):
    print('Drawing',n,flush=True)
    spec=pages[n];c=towns[min(3,n)-1]
    im=background(n);d=ImageDraw.Draw(im)
    accent=spec['accent']
    line(d,[(80,70),(148,70)],accent,8)
    text(d,172,68,'时空深渊',33,WHITE,'strong',spacing=7)
    text(d,420,70,'遗址导览',29,ASH,'regular',spacing=4)
    text(d,645,70,'/   UNDERNEATH TIME      1.20.1',25,ASH,'code')
    text(d,77,182,spec['title'],120,WHITE,'title')
    x=77+font('title',120).getlength(spec['title'])+42
    text(d,x,153,spec['sub'],37,accent,'strong')
    text(d,x,213,spec['roman'],26,ASH,'latin',spacing=3)
    text(d,82,293,spec['desc'],32,PALE,'regular')
    text(d,2180,82,f'0{n}    /    04',36,accent,'code','rm')
    views=[]
    for idx,rect,angle,height in spec['shots']:
        v=View(c,idx,rect,angle,height,1 if preview else 2)
        if n==4 and idx==2:
            # Section plane: show the meeting room beneath its sealed underground lid.
            v.cols={k:{y:s for y,s in col.items() if y<=15} for k,col in v.cols.items()}
            v.entities=[(x,y,z,s) for (x,z),col in v.cols.items() for y,s in col.items()]
        v.render(im);views.append(v)
    d=ImageDraw.Draw(im)
    compass(d,2070,274,views[0],accent)
    if n==4:
        text(d,507,1913,'空间站会议室   /   剖面',27,PALE,'regular','mm')
        text(d,1650,1913,'沙庭东农庄   /   地表',27,PALE,'regular','mm')
    line(d,[(2274,0),(2274,H)],'#36505c',2)
    text(d,2355,95,'航点索引',48,WHITE,'strong')
    text(d,3125,101,'X     /     Z',25,ASH,'code','rm')
    line(d,[(2358,165),(3128,165)],FAINT)
    spots=spec['spots']
    for j,(idx,x,z,offx,offy,name,desc,at) in enumerate(spots,1):
        marker(d,views[idx if n!=4 else idx-1],x,z,offx,offy,j,accent,at)
        sy=243+(j-1)*int(1536/(len(spots)-1))
        badge(d,2389,sy,34,'%02d'%j,accent,25)
        text(d,2452,sy,name,36,WHITE,'strong')
        text(d,3125,sy,f'{x}  /  {z}',29,accent,'code','rm')
        size=min(28,int(665/len(desc)))
        text(d,2452,sy+59,desc,size,PALE,'regular')
        if j!=len(spots):line(d,[(2452,sy+116),(3128,sy+116)],'#203548',1)
    line(d,[(80,1950),(2190,1950)],'#557383',2)
    text(d,80,2015,'坐标基准',30,accent,'strong')
    text(d,268,2018,spec['origin'],31,WHITE,'code')
    text(d,2190,2016,spec['source'],27,PALE,'regular','rm')
    line(d,[(2358,1950),(3128,1950)],FAINT)
    text(d,2354,2015,'右键木牌阅读，交易需松开后再次确认。',31,accent,'base')
    OUT.mkdir(exist_ok=True)
    name=['','01-mine-port','02-terrace','03-ring','04-orbit'][n]
    if preview:
        im.resize((1440,945),Image.Resampling.LANCZOS).save(BASE/'work'/(name+'.png'))
    else:
        im.save(OUT/(name+'.png'))

if __name__=='__main__':
    parser=argparse.ArgumentParser()
    parser.add_argument('pages',nargs='*',type=int,default=[1,2,3,4])
    parser.add_argument('--preview',action='store_true')
    args=parser.parse_args()
    towns=generate.make()
    for n in args.pages:poster(n,towns,args.preview)
