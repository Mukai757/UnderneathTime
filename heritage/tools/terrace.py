"""World 2. Use the archived ceramic podium, its level change and every recoverable roofline."""
from blueprint import *
from market import offer,kiosk,shuttle

S1=Site('west')
Y=108
DY=38
def core(x,z):
    return (-145<=x<=-98 and 183<=z<=292) or (-192<=x<=-145 and 228<=z<=292)
def accept(x,z,h,b,m):
    if h<67:return False
    if core(x,z):return b not in (0,1,2,3,9,12,17,18,31)
    if -99<=x<=-87 and 229<=z<=246:return b in (168,35,169)
    if any(abs(x-u)<=3 and abs(z-v)<=3 for u,v in [(-98,183),(-98,292),(-192,228),(-192,292)]):
        return b in (155,156,169,57,89,42,41,133)
    return False

def platform(c):
    for x,z,h,b,m in S1.cells((-195,180,-87,295)):
        if not core(x,z):continue
        y=Y if x>=-145 else Y-4
        edge=any(not core(x+d,z+e) for d,e in DIRS.values()) or (x==-145 and z==228)
        tile='white_terracotta'
        if h==y-DY+1 and (t:=oldstate(b,m)):tile=t
        c.base(x,y,z,tile,QB,edge,x%15==0 or z%14==0)
        if x==-145 and z>=228:
            c.box(x,Y-5,z,x,Y-1,z,PB if z%4 else QP)
            if z%4==2:c.s(x,Y-3,z,SL)
        if edge:
            # The survey gives the alternating cap. Window bays below it are newly designed.
            across=z in (183,292) or z==228 and x<=-145
            k=x if across else z
            d=k%5
            c.box(x,y+1,z,x,Y+7,z,QP if not d else Q)
            if d in (1,4):
                c.box(x,y+2,z,x,Y+5,z,'white_stained_glass')
            if d in (2,3):
                c.box(x,y+3,z,x,Y+4,z,LB if k%10<5 else CY)
                c.s(x,y+1,z,PB)
            if d==0:
                c.s(x,y+1,z,QC); c.s(x,Y+6,z,SL)
            c.s(x,Y+7,z,PB if d<2 else QB)
    # Original transition uses four purpur stairs rising east.
    for i in range(4):
        x=-149+i
        for z in range(258,264):
            c.box(x,Y-4,z,x,Y-4+i,z,PU)
            c.s(x,Y-3+i,z,stair('purpur','east'))
    for z in (257,264):
        for i in range(5):
            x=-150+i
            c.box(x,Y-4,z,x,Y-3+i,z,PP if not i%2 else PU)
            c.s(x,Y-2+i,z,PE if i in (0,4) else slab('purpur'))
    # Corner turrets echo the glass finials present in layers 8 and 12.
    points=[(-98,183),(-98,292),(-192,228),(-192,292)]
    c.underside(points+[(-145,183),(-145,228),(-124,237),(-168,261)],Y-7,(PR,PB,QP),16)
    for x,z in points:
        y=Y if x==-98 else Y-4
        mat=GO if x==-98 else PB
        for i,j in area(x-2,z-2,x+2,z+2):
            edge=abs(i-x)==2 or abs(j-z)==2
            if not core(i,j):c.base(i,y,j,Q,PR,True)
            if edge:
                kind=QP if abs(i-x)==abs(j-z) else ('light_blue_stained_glass' if x==-192 else GOLD)
                c.box(i,y+1,j,i,Y+15,j,kind)
                for h in (y+1,Y+8,Y+14):c.s(i,h,j,mat)
            c.s(i,Y+16,j,QB)
        for i,j in circle(x,z,2.5):
            c.s(i,Y+17,j,mat if i==x or j==z else QC)
        c.box(x,Y+17,z,x,Y+22,z,SL if x==-192 else GL)
        c.ring(x,Y+22,z,1.5,CY if x==-192 else GOLD)
        c.s(x,Y+23,z,'lightning_rod')
    for i in (192,217,250,279):
        c.bollard(-102,Y,i,QC,OC,3)
    c.mark(-134,189,'旧门落点','left')

def north(c):
    # Eight-spoke sandstone dial with the two existing, asymmetrical gate structures.
    x,z=-123,206
    c.disk(x,Y,z,9.5,'smooth_sandstone')
    for i,j in circle(x,z,8.8):
        dist=hypot(i-x,j-z)
        if dist<5.7:c.s(i,Y+1,j,'sandstone')
        if dist<4.7:c.s(i,Y+2,j,'cut_sandstone')
        if dist<3.7:c.s(i,Y+3,j,'chiseled_sandstone')
        if abs(i-x)<=1 and abs(j-z)<=1:c.s(i,Y+3,j,OC)
    for j in (-1,1):
        c.box(-124,Y+1,z+6*j,-121,Y+1,z+7*j,stair('sandstone','north' if j==1 else 'south'))
        c.box(-124,Y+2,z+5*j,-121,Y+2,z+5*j,stair('sandstone','north' if j==1 else 'south'))
    for k in (1,-1):
        for i in range(5):
            xx=x+k*(7+i)
            c.box(xx,Y+1,z-2,xx,Y+5-abs(i-2),z+2,'end_stone_bricks')
            c.s(xx,Y+5-abs(i-2),z,OC)
    # Gnomon, low enough not to interrupt the sightline to the south.
    c.box(x,Y+3,z,x,Y+8,z,GO);c.s(x,Y+9,z,OC);c.s(x,Y+10,z,'end_rod')
    for t in (-1,1):c.box(x+t,Y+4,z,x+t,Y+6,z,GOLD)
    # Old arrival. The cached stair below the destination has been sunk to floor height.
    c.box(-136,Y+1,187,-136,Y+7,193,'mossy_stone_bricks')
    c.box(-136,Y+8,187,-134,Y+8,193,'mossy_stone_bricks')
    for i in (187,193):
        c.box(-134,Y+1,i,-134,Y+8,i,S)
        c.s(-134,Y+6,i,SL)
    c.s(-134,Y,189,VE)
    c.post(-139,Y,195,'east',('白陶城','北台·旧坐标','-134,71,189','今日高三十八'),'archive_two',QP,SL)
    shuttle(c,-130,Y,195,'north','travel','白陶城',PB)
    shuttle(c,-138,Y,194,'north','field','林野勘探',PB)
    # The second light gate and its panes.
    for i in (-1,1):
        c.box(-108,Y+1,190+4*i,-108,Y+12,190+4*i,QB)
        c.box(-108,Y+2,190+4*i,-108,Y+10,190+4*i,QP)
    c.box(-108,Y+12,186,-108,Y+13,194,PB)
    c.box(-108,Y+10,187,-108,Y+11,193,'lime_stained_glass')
    c.box(-108,Y+14,187,-108,Y+14,193,SL)
    c.mark(-123,206,'双翼日晷','right')
    c.post(-123,Y,219,'south',('正午时分','在日晷前想想','一秒能做什么','右键读文献'),'sundial',QP,OC)
    # The archive has aerial glass at this location. Rebuild the illuminated crystal globe.
    x,z=-110,215
    for h,r in enumerate((5,5,4,3,2,2,2,3,4,5,5,4,3,2,1),1):
        for i,j in circle(x,z,r+.2):
            edge=hypot(i-x,j-z)>r-.85
            if h in (1,2,7,8):b=QP if edge else PB
            elif h in (3,4,5,6):b=Q if edge else VE
            elif not edge:b=SL if i==x and j==z else AIR
            else:b=LG if h%3 else CY
            c.s(i,Y+h,j,b)
    c.s(x,Y+16,z,SL);c.s(x,Y+17,z,'lightning_rod')
    for xx,zz in [(-139,212),(-103,202),(-103,272),(-139,283)]:
        c.tree(xx,Y,zz,4,'cherry')

def heart(c):
    # Long lapis roof. Slender columns, stepped open arches and a light well.
    for x,z in area(-143,226,-126,246):
        if x in (-143,-126) or z in (226,246):
            c.s(x,Y,z,PR)
            c.box(x,Y+8,z,x,Y+9,z,PB)
            if z in (226,231,236,241,246) and x in (-143,-126) or z in (226,246) and x in (-137,-132):
                c.box(x,Y+1,z,x,Y+8,z,QP)
                c.s(x,Y+1,z,QC)
                c.s(x,Y+6,z,VE)
        else:c.s(x,Y,z,SL if (x%5==2 and z%5==1) else 'blue_terracotta' if (x+z)%7==0 else QC)
    for zz in (228,236,244):
        for xx in (-140,-134,-129):
            c.box(xx,Y+7,zz,xx,Y+9,zz,'chain')
            c.s(xx,Y+6,zz,lamp(True,True))
    kiosk(c,-137,Y,236,'east',['amethyst_shard','sea_lantern','flower_pot','glass','leather'])
    c.post(-129,Y,233,'east',('青金廊市','晶簇与灯','向西入廊','当心余额'),'',PB,SL,'dark_oak','cyan',True)
    c.mark(-135,236,'青金廊市','left')
    # An eastward prismarine gate, directly below the measured canopy.
    for z in range(231,246):
        for x in range(-99,-87):
            c.base(x,Y,z,PB,PR,True)
            if z in (231,245):
                c.box(x,Y+1,z,x,Y+8,z,PR)
                c.box(x,Y+3,z,x,Y+6,z,CY)
                c.box(x,Y+9,z,x,Y+10,z,PB)
            c.s(x,Y+10,z,PR)
    c.clear(-99,Y+1,234,-97,Y+9,241)
    c.box(-88,Y+1,231,-88,Y+1,245,PB)
    c.box(-88,Y+2,231,-88,Y+2,245,'light_blue_stained_glass')
    c.post(-91,Y,238,'west',('东楼','当年这一程','六小时换一城','右键读旧档'),'toll_story',PR,SL)
    c.mark(-94,237,'东楼望台','right')
    for zz in (225,250):
        for dx in (-2,2):
            c.box(-101+dx,Y+1,zz,-101+dx,Y+5,zz,'obsidian')
            c.s(-101+dx,Y+5,zz,PE)
        c.box(-102,Y+5,zz,-100,Y+5,zz,'crying_obsidian')
    for i in (-1,1):
        c.box(-111+i*3,Y+1,245,-111+i*3,Y+4,250,IR)
        c.box(-111+i*3,Y+2,246,-111+i*3,Y+3,249,'tinted_glass')
    c.box(-113,Y+4,245,-109,Y+4,251,IR)
    c.post(-111,Y,250,'south',('旧城法碑','有主之物','不问价值','不可私取'),'law',PO,SL)
    for xx in (-143,-131):
        c.bollard(xx,Y,251,QP,PE,3)
    for xx in (-116,-110):
        c.box(xx,Y+1,255,xx,Y+4,259,QP)

def hall(c):
    # Acacia double hall, reusing both stair slopes and the interrupted ridge.
    for lo,hi,face in ((-139,-127,'east'),(-118,-106,'west')):
        for x,z in area(lo,261,hi,285):
            c.s(x,Y,z,DA if x in (lo,hi) or z in (261,285) else OA)
            if x in (lo,hi) or z in (261,285):
                post=z in (261,267,273,279,285) and x in (lo,hi) or x in (lo+4,hi-4) and z in (261,285)
                entrance=(x==(-127 if face=='east' else -118) and (268<=z<=272 or 276<=z<=278)) or (z==261 and abs(x-(lo+hi)//2)<=1)
                c.box(x,Y+1,z,x,Y+7,z,'stripped_dark_oak_log' if post else AC)
                if entrance:c.clear(x,Y+1,z,x,Y+4,z)
                elif not post:c.box(x,Y+2,z,x,Y+5,z,'yellow_stained_glass')
        for zz in range(261,286,6):
            c.box(lo,Y+7,zz,hi,Y+7,zz,'dark_oak_log[axis=x]')
            for xx in (lo+3,hi-3):
                c.s(xx,Y+6,zz,'chain');c.s(xx,Y+5,zz,lamp(True))
        for zz in (261,285):
            for xx in range(lo,hi+1):
                h=Y+8+((xx-lo) if face=='east' else (hi-xx))//2
                c.box(xx,Y+8,zz,xx,h,zz,AC)
                if xx%3==0:c.s(xx,h-1,zz,OC)
    kiosk(c,-136,Y,275,'east',['dark_oak_log','acacia_log','bone','ender_pearl','cobblestone'])
    kiosk(c,-109,Y,275,'west',['emerald','lapis_lazuli','quartz','raw_iron','raw_gold'],True)
    c.post(-126,Y,267,'north',('日落商馆','左售右购','左侧收矿','右侧旧价'),'',DA,OC,'dark_oak','yellow',True)
    c.post(-119,Y,267,'north',('旧价备忘','木料按组卖','共两种原木','右键读账册'),'receipt',DA,OC)
    c.mark(-123,273,'日落商馆  ·  旧价','right')
    c.post(-123,Y,286,'north',('旧门边界','跨越一座城','时间是路费','也是寿命'),'time_fare',QP,SL)

def lower(c):
    y=Y-4
    # Oval quartz-roofed pavilion and the giant chest motif seen on the old survey.
    cells={(x,z) for x,z,h,b,m in S1.cells((-191,229,-146,257)) if h==78 and b in (155,17,5,42)}
    for x,z in cells:
        edge=any((x+dx,z+dz) not in cells for dx,dz in DIRS.values())
        if edge:
            c.box(x,y+9,z,x,y+10,z,QB)
            if (x+z)%5==0:
                c.box(x,y+1,z,x,y+9,z,QP)
                c.s(x,y+1,z,QC);c.s(x,y+8,z,OC)
        else:
            if x%6==0 and z%6==0:
                c.s(x,y+9,z,'chain');c.s(x,y+8,z,lamp(True))
    c.box(-175,y+11,239,-162,y+11,252,DA)
    c.box(-174,y+11,240,-163,y+11,251,OA)
    c.box(-174,y+11,243,-163,y+11,243,DA)
    c.box(-169,y+11,243,-168,y+11,246,IR)
    for x,z in area(-178,237,-158,250):
        c.s(x,y,z,QC if (x+z)%3 else SB)
    for x in (-176,-172,-168,-164,-160):
        c.box(x,y+1,240,x,y+3,248,'bookshelf')
        c.clear(x,y+1,243,x,y+3,245)
        c.s(x,y+4,241,lamp())
        c.s(x,y+4,247,lamp())
    c.post(-168,y,249,'south',('存储之屋','一天的时间','装进旧工具','右键翻档案'),'vessel',DA,OC)
    c.mark(-168,242,'存储之屋','left')
    # Iron roof covers a former workshop. The plan preserves the long production line.
    for x,z in perimeter(-186,265,-154,278):
        if (z in (265,278) and x%5==0) or (x in (-186,-154) and z%4==1):
            c.box(x,y+1,z,x,y+5,z,'polished_basalt')
            c.s(x,y+4,z,OC)
        c.s(x,y+5,z,PR)
    for i in range(6):
        x=-184+5*i
        c.box(x,y+1,271,x+2,y+1,273,CH)
        c.s(x+1,y+2,272,['coal_block','raw_iron_block','raw_gold_block','redstone_block','lapis_block','amethyst_block'][i])
        c.box(x+1,y+3,272,x+1,y+5,272,'chain')
        c.s(x,y+2,272,lamp())
    c.post(-157,y,268,'north',('六种矿物','加工间','先矿石','再晶体'),'six_mines',BP,OC)
    c.mark(-170,273,'六矿加工间','left')
    for x in (-185,-174,-162,-153):
        c.tree(x,y,286,4)
    for z in (254,266):
        c.bollard(-152,y,z,PP,PE,2)
    c.mark(-148,260,'紫珀阶梯','left')

def restore(c):
    # Restore recorded points only where they do not cut off routes, clocks or signs.
    for x,z,h,b,m in S1.cells((-195,180,-87,295)):
        if not accept(x,z,h,b,m):continue
        y=h+DY-1
        block=oldstate(b,m)
        if not block:continue
        if -135<=x<=-133 and 188<=z<=192 and y>Y:continue
        if -149<=x<=-146 and 257<=z<=264:continue
        if (x,y,z) in c.signs:continue
        if y<=Y and x>=-145 and h!=71:continue
        if y<=Y-4 and x< -145 and h!=67:continue
        if y>Y and h<=75 and c.get(x,y-1,z)==AIR:
            if b in (44,109,156):continue
        if h>=90 and abs(x+110)<=5 and abs(z-215)<=5:continue
        # Floating observations of isolated aerial objects are kept only when structurally plausible.
        if y>Y+12 and not any(c.get(x,y-i,z)!=AIR for i in range(1,6)):continue
        c.s(x,y,z,block)
    c.record('west',-195,180,-87,295,DY,accept)

def build():
    c=City(2);c.scope('白陶城',-195,180,-87,295)
    platform(c);north(c);heart(c);hall(c);lower(c);restore(c)
    c.tag_spawn();c.validate()
    return c
