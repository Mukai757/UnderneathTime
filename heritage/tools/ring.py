"""World 3. The brick perimeter, four roads and roofs are sampled from the original tile grid."""
from blueprint import *
from market import offer,kiosk,shuttle

R=Site('round')
X,Z,Y,DY=543,271,108,43

def rows():
    d={}
    for x,z,h,b,m in R.cells((466,195,620,347)):
        if (b==45 and h==76) or (b==42 and h==113):
            d.setdefault(z,[]).append(x)
    return {z:(min(xs),max(xs)) for z,xs in d.items()}
ROWS=rows()
def accept(x,z,h,b,m):
    return z in ROWS and ROWS[z][0]<=x<=ROWS[z][1] and b not in (0,8,9,12,18,3) and h>=64

def paving(c):
    for x,z,h,b,m in R.cells((466,195,620,347)):
        if not accept(x,z,h,b,m):continue
        d=hypot(x-X,z-Z)
        floor=QC
        if h==66 and (s:=oldstate(b,m)):floor=s
        if b==11:floor='red_stained_glass'
        if h==64 and b==57:floor=LB
        if b==45 and h==76:floor='bricks'
        if b==42 and h==113:floor=QC
        c.base(x,Y,z,floor,QB,d>73,d>75 or abs(x-X) in (3,10) or abs(z-Z) in (3,10))
        if b==11:c.s(x,Y-1,z,'shroomlight')
        if b==57 and h==64:
            c.s(x,Y-2,z,DI)
            c.s(x,Y-1,z,SL)
        if b==45 and h==76:
            c.box(x,Y+1,z,x,Y+10,z,'bricks')
            k=x if abs(z-Z)>abs(x-X) else z
            if k%12 in (2,3,4):
                c.box(x,Y+4,z,x,Y+7,z,'white_stained_glass')
            if k%12==0:
                c.s(x,Y+1,z,BP)
                c.s(x,Y+8,z,OC)
            c.s(x,Y+9,z,'granite')
            c.s(x,Y+10,z,'bricks')
        if b==42 and h==113:
            # A brick wall below the high, narrow iron aerial bridge.
            c.box(x,Y+1,z,x,Y+10,z,'bricks')
            c.s(x,Y+11,z,slab('brick'))
            c.s(x,Y+47,z,IR)
    # A mode in the tile may occlude a stray floor position. Make the occupied disk continuous.
    for z,(lo,hi) in ROWS.items():
        for x in range(lo,hi+1):
            if c.get(x,Y,z)==AIR:c.base(x,Y,z,QC,QB)
    # Recessed lamps beneath long spans and exterior buttresses.
    spurs=[]
    for i in range(16):
        theta=i*pi/8
        x,z=X+round(70*cos(theta)),Z+round(70*sin(theta))
        spurs.append((x,z))
        if abs(x-X)<5 or abs(z-Z)<5:continue
        c.box(x,Y+1,z,x,Y+6,z,QP)
        c.s(x,Y+1,z,QC);c.s(x,Y+5,z,SL)
        c.s(x,Y+7,z,slab('quartz'))
        c.s(x,Y+8,z,'lightning_rod')
    c.underside(spurs+[(X,Z)],Y-3,(PR,PU,PB),18)
    c.mark(543,271,'四相钟亭  ·  抵达','left')

def plaza(c):
    for x,z in corners(538,266,548,276):
        c.box(x,Y+1,z,x,Y+5,z,PP)
        c.s(x,Y+1,z,QC);c.s(x,Y+4,z,PE)
        for i in (-1,1):
            if abs(x+i-X)<5:
                c.s(x+i,Y+4,z,stair('purpur','west' if i==1 else 'east',True))
            if abs(z+i-Z)<5:
                c.s(x,Y+4,z+i,stair('purpur','north' if i==1 else 'south',True))
    c.rim(538,Y+5,266,548,Y+5,276,PU)
    c.box(538,Y+6,266,548,Y+6,276,slab('purpur'))
    c.disk(X,Y+5,Z,2.5,MG);c.s(X,Y+4,Z,PE);c.s(X,Y+3,Z,'end_rod[facing=down]')
    for a,b,d in ((-1,0,GO),(1,0,LB),(0,-1,EM),(0,1,'redstone_block')):
        for i in range(2,6):c.s(X+i*a,Y+5,Z+i*b,d)
    # The old road colours define the district system, also when seen from first person.
    c.post(539,Y,275,'north',('◆ 四相环城 ◆','西市·金道','东门·蓝道','北驿·南工坊'),'compass',PP,PE,'dark_oak','yellow',True)
    shuttle(c,547,Y,275,'north','travel','四相环城',PP)
    shuttle(c,547,Y,267,'south','field','森林勘探',PP)
    c.post(539,Y,267,'south',('异地泊位','空间站 →','沙庭东农庄 →','由东门往返'),'orbit_story',PP,PE)
    for i in (18,38,59):
        for a in (1,-1):
            for b in (1,-1):
                for x,z in ((X+5*b,Z+a*i),(X+a*i,Z+5*b)):
                    # Keep lantern pylons clear of recorded buildings.
                    hg=R.grid((x,z,x,z))[0,0,0]
                    if hg==66:
                        c.bollard(x,Y,z,QC,SL if a==1 else OC,3)
    c.mark(545,275,'中转与出城','right')

def east(c):
    # East gate. The 2018 photograph places its observer at 615,66,263.
    # Preserve brick pilasters, portal, yellow pressure plate and the original two-line sign.
    for z in range(248,295):
        for x in range(617,621):
            if 267<=z<=275:c.clear(x,Y+1,z,x,Y+8,z)
            if z in (266,276):c.box(x,Y+1,z,x,Y+9,z,'obsidian')
            if 266<=z<=276:c.s(x,Y+9,z,'obsidian')
            if z in (249,258,266,276,284,293):
                c.box(x,Y+10,z,x,Y+46,z,BP if x in (617,620) else IR)
                c.box(x,Y+13,z,x,Y+42,z,CY if x in (618,619) else ('polished_basalt' if z in (258,284) else IR))
                for h in (12,27,41,46):
                    c.s(x,Y+h,z,SL if x in (618,619) else CC)
            c.s(x,Y+47,z,IR)
            if z%4==1:c.s(x,Y+45,z,'iron_bars')
    for z in (262,281):
        c.box(616,Y+1,z,616,Y+10,z,'granite')
    for z in range(248,295):
        for h in (23,35,44):
            c.box(617,Y+h,z,620,Y+h,z,CC if z%2 else PB)
        if 266<=z<=276:
            c.box(618,Y+10,z,619,Y+45,z,'light_blue_stained_glass')
            if z in (266,276):c.box(617,Y+10,z,620,Y+46,z,IR)
    # Two-lit clock faces on the original 47-high tower.
    for u,v in area(-9,-9,9,9):
        r=hypot(u,v)
        if r>9.45:continue
        z,h=Z+u,Y+30+v
        col=PR if r>8.5 else (SL if r>7.5 else CY)
        c.s(616,h,z,col)
        if r<=7.5 and (u==0 or v==0) and r>5.2:c.s(615,h,z,IR)
    for i in range(6):
        c.s(614,Y+30+i,Z-i//2,GO)
        c.s(614,Y+30-i//2,Z+i,VE)
    for z in (253,288):
        c.box(616,Y+1,z,616,Y+8,z,QP)
        c.s(616,Y+5,z,SL)
    for x in range(603,630):
        for z in range(268,275):
            if x>=621:c.base(x,Y,z,Q,PB,z in (268,274))
            c.s(x,Y,z,SL if z in (268,274) else PR if z in (269,273) else ('light_blue_terracotta' if (x+z)%3==0 else 'light_blue_wool'))
            if x>620 and (z in (268,274) or x==629):c.s(x,Y+1,z,PB)
    c.s(616,Y+1,263,'light_weighted_pressure_plate')
    c.gates[616,Y+1,263]='old_plate'
    c.sign(616,Y+2,263,'west',('这是一个踏板','要不要踩呢'),'plate_hint','oak')
    c.post(611,Y,259,'west',('神秘踏板','旧照片东门','找一块金色','提示在砖墙上'),'plate_hint',BP,OC)
    c.post(612,Y,278,'west',('星港快线','太空站主舱','免费往返','右键出发'),'jump|779|194|198|',PR,SL,'dark_oak','cyan',True)
    c.post(612,Y,283,'west',('沙庭快线','黑紫格伞棚','免费往返','右键出发'),'jump|856|109|415|',PR,PE,'dark_oak','pink',True)
    c.post(627,Y,271,'west',('空港尽头','东门内侧','可去太空站','也可去农庄'),'east_story',PR,SL)
    c.mark(616,263,'旧照东门  ·  金踏板','right')
    c.mark(612,281,'太空站与沙庭快线','right')

def merchant(c):
    # T-shaped purpur arcade. Pillars and lintels support the three actual measured flat roofs.
    for lo,L,hi,H,y in ((506,252,514,264,9),(529,252,536,264,9),(515,243,528,273,16)):
        for x,z in perimeter(lo,L,hi,H):
            c.s(x,Y+y-1,z,PU)
            c.s(x,Y+y,z,slab('purpur',y>10))
            edge=x in (lo,hi) and z in (L,H)
            if edge or (x in (lo,hi) and z%6==1 and z<266):
                if z>=266:continue
                c.box(x,Y+1,z,x,Y+y-1,z,PP)
                c.s(x,Y+1,z,QC);c.s(x,Y+5,z,PE)
                c.s(x,Y+y-3,z,DI)
    for x in (515,528):
        for z in (244,250,257,264):
            c.box(x,Y+1,z,x,Y+16,z,PP)
            c.s(x,Y+1,z,QC);c.s(x,Y+5,z,PE);c.s(x,Y+14,z,DI)
        c.box(x,Y+9,245,x,Y+13,263,'purple_stained_glass')
        for z in (245,251,257,263):c.box(x,Y+9,z,x,Y+13,z,PP)
    for z in (244,250,256,262,268):
        c.box(515,Y+14,z,528,Y+14,z,PU)
        for x in (517,526):
            c.box(x,Y+10,z,x,Y+13,z,'chain')
            c.s(x,Y+9,z,PE);c.s(x,Y+8,z,'end_rod[facing=down]')
    for x in (518,525):
        c.box(x,Y+6,267,x,Y+13,267,'chain')
        c.s(x,Y+5,267,PE)
    for x in range(516,528):
        c.s(x,Y+7,244,OC)
    c.post(521,Y,264,'south',('四色商行','北厅留档','左购入右出售','看准数量'),'receipt',PP,PE,'dark_oak','yellow',True)
    kiosk(c,516,Y,254,'east',['bone','dark_oak_log','acacia_log','cobblestone','ender_pearl'])
    kiosk(c,527,Y,254,'west',['diamond','quartz','raw_gold','lapis_lazuli','emerald'],True)
    c.mark(521,253,'紫珀商行','left')
    # Farther west, an open circular rotunda and the green roofed observatory.
    x,z=491,250
    for u,v in circle(x,z,8.25):
        r=hypot(u-x,v-z)
        if r>7.4:
            c.s(u,Y+4,v,IR)
            if (u+v)%4==0:c.box(u,Y+1,v,u,Y+3,v,QP)
        elif r<=3:c.s(u,Y,v,'coal_block')
    c.beacon(x,Y,z,IR,SL,6)
    c.post(493,Y,260,'south',('西归炬','一秒一束光','问钟不问路','右键读刻文'),'torch_story',IR,SL)
    c.mark(491,250,'西归炬','left')
    for x,z in perimeter(520,222,535,236):
        edge=x in (520,535) and z in (222,236)
        if edge or (x+z)%5==0:
            c.box(x,Y+1,z,x,Y+7,z,PB)
            c.s(x,Y+5,z,VE)
        c.s(x,Y+7,z,PR)
    for z in (224,234):
        for x in (523,531):
            c.s(x,Y+1,z,'chiseled_bookshelf')
            c.s(x,Y+2,z,lamp())
    c.beacon(527,Y,229,PB,VE,5)
    c.post(527,Y,235,'south',('青塔','光经过绿晶','会写下昨天','右键看记录'),'green_story',PR,VE)
    c.mark(528,229,'青塔','left')

def garden(c):
    # The original lime plot is kept. Bars above the road make the rows into a rail museum.
    for x in (551,572):
        for z in (224,234,245,257,262):
            c.box(x,Y+1,z,x,Y+7,z,PB)
            c.s(x,Y+5,z,VE)
            c.s(x,Y+8,z,slab('dark_prismarine'))
        c.box(x,Y+7,224,x,Y+7,262,PR)
    for z in (224,234,245,257,262):
        for i in range(22):
            x=551+i;h=Y+7+min(i,21-i)//3
            c.box(x,h,z,x,h+1,z,PB if i%3 else PR)
            if i in (5,16):c.s(x,h-1,z,lamp(True))
            if i in (10,11):c.s(x,h,z,SL)
    for i in range(4):
        z=245+i*3
        c.box(555,Y+1,z,563,Y+1,z,IR if i%2 else CC)
        c.box(555,Y+2,z,563,Y+2,z,'rail[shape=east_west]')
    c.box(558,Y+1,230,563,Y+1,235,PB)
    c.box(559,Y+2,231,562,Y+2,234,QB)
    c.rim(558,Y+3,230,563,Y+3,235,'light_blue_stained_glass')
    c.post(561,Y,239,'south',('列车时刻表','昨天  停驶','今天  试车','明天  未定'),'rail_story',PR,VE)
    c.post(562,Y,261,'south',('绿轨公园','停运站台','星港与沙庭','改由东门发车'),'orbit_story',PR,VE)
    c.mark(562,242,'绿轨公园','right')
    # Small four-armed pink sigil from the NE tile.
    for t in (-1,1):
        for u in (-1,1):
            for n in range(2,7):
                c.s(587+n*t,Y+1,258+n*u,PU)
    c.beacon(587,Y,258,PP,PE,4)
    for x,z in ((585,239),(597,251),(565,216),(514,219),(496,232),(492,304),(503,316),(527,328),(560,330),(587,316),(600,300)):
        if c.get(x,Y,z)!=AIR:
            c.ring(x,Y,z,3.5,PB)
            c.tree(x,Y,z,5,'cherry' if x>=543 else 'azalea')
    for i in (-1,1):
        c.post(543+i*7,Y,210,'south',('北径','青塔·绿轨' if i<0 else '绿轨·青塔','细看脚下','时间也有颜色'),'north_story',PB,VE)

def south(c):
    for lo,L,hi,H in ((512,278,536,291),(485,276,501,287)):
        for x,z in perimeter(lo+1,L+1,hi-1,H-1):
            post=x in (lo+1,hi-1) and z in (L+1,H-1) or z in (L+1,H-1) and x%6==0
            if post:
                c.box(x,Y+1,z,x,Y+6,z,'stripped_dark_oak_log' if lo>500 else 'cut_sandstone')
                c.s(x,Y+4,z,OC)
            c.s(x,Y+5,z,DA if lo>500 else 'sandstone')
        mid=(lo+hi)//2
        for x in range(lo+1,hi):
            for z in (L+1,H-1):
                y=R.grid((x,z,x,z))[0,0,0].item()+DY-1
                if y>Y+6:c.box(x,Y+6,z,x,y-1,z,DA if lo>500 else 'cut_sandstone')
        if lo>500:
            kiosk(c,524,Y,288,'north',['sea_lantern','glass','amethyst_shard','copper_ingot','brass_plate'])
            c.post(524,Y,279,'north',('行匠工坊','时间打磨材料','门内有辅料','五档出售'),'workshop',BP,OC)
        else:
            c.post(493,Y,283,'north',('微缩港','砂岩屋留影','风从矿港吹来','右键读手账'),'tiny_harbor',DA,OC)
            for x in (489,497):c.box(x,Y+1,283,x,Y+4,285,'bookshelf')
    c.mark(522,284,'行匠工坊','left')
    # Historical bedrock and command-block roof: use inert chiseled copper-coloured fluting.
    for x,z in area(520,295,536,310):
        c.s(x,Y+7,z,'bedrock' if z not in (295,310) else CU)
        if x in (520,536) or z in (295,310):
            entry=(x==536 and abs(z-302)<=1) or (z==295 and abs(x-528)<=1)
            c.box(x,Y+1,z,x,Y+6,z,'obsidian')
            if entry:c.clear(x,Y+1,z,x,Y+4,z)
            elif (x+z)%3:c.box(x,Y+2,z,x,Y+4,z,'purple_stained_glass')
            else:c.s(x,Y+5,z,PE)
    for i in (-1,1):
        c.box(528+i*5,Y+1,298,528+i*5,Y+3,307,'bookshelf')
        c.s(528+i*5,Y+4,302,lamp())
    c.beacon(528,Y,303,CU,PE,3)
    c.post(528,Y,299,'north',('深渊研究所','命令方块','能抽象世界吗','右键查论文'),'lab_story',BP,PE)
    c.mark(528,303,'深渊研究所','left')
    # SE wooden exhibition deck. The archived pedestal positions anchor the miniature displays.
    for x,z in area(551,278,593,320):
        c.s(x,Y+1,z,OA if x in (551,593) or z in (278,320) else slab('oak'))
    for x,z in ((559,290),(586,291),(573,299),(585,313),(559,312)):
        for u,v in circle(x,z,3.3):
            c.s(u,Y+1,v,SP if (u+v)%2 else DA)
        c.ring(x,Y+2,z,3.3,slab('birch'))
    for n in (-1,1):
        for m in (-1,1):
            c.box(559+n*3,Y+2,290+m*3,559+n*3,Y+6,290+m*3,QP)
            c.s(559+n*3,Y+7,290+m*3,PE)
        c.box(585+n,Y+2,313,585+n,Y+5,313,PP)
    c.disk(559,Y+7,290,4.3,Q)
    c.disk(559,Y+8,290,2.4,PU)
    c.post(559,Y+1,291,'south',('缩尺展台','一比十六','旧塔楼','按旧址改造'),'model_story',QP,SL)
    for k in range(-2,3):
        c.box(586+k,Y+2,291,586+k,Y+3+(2-abs(k))*2,291,CT)
        c.s(586+k,Y+4+(2-abs(k))*2,291,OC)
    c.s(585,Y+5,313,PE)
    c.box(556,Y+2,311,562,Y+2,313,AC)
    for k in range(-3,4):
        c.box(559+k,Y+3,312,559+k,Y+5+(3-abs(k))//2,312,DA)
        c.s(559+k,Y+6+(3-abs(k))//2,312,CC)
    c.beacon(573,Y+1,299,QP,OC,8)
    c.post(554,Y+1,299,'west',('模型馆','五件旧藏','灯亮时','别眨眼'),'model_story',DA,OC)
    c.mark(572,300,'木台模型馆','right')

def restore(c):
    for x,z,h,b,m in R.cells((466,195,620,347)):
        if not accept(x,z,h,b,m):continue
        tile=oldstate(b,m)
        if not tile:continue
        y=h+DY-1
        if (x,y,z) in c.signs:continue
        if h==66:
            if x>=603 and 268<=z<=274:continue
            c.s(x,Y,z,tile)
            continue
        if b==57 and h==64:c.s(x,Y-2,z,DI);continue
        if h<67 or b==45:continue
        if x>=617 and 267<=z<=275 and h<=76: continue
        if 551<=x<=593 and 278<=z<=320 and c.get(x,y+1,z)!=AIR:continue
        if 550<=x<=575 and 222<=z<=264 and h<76:continue
        if 520<=x<=536 and 295<=z<=310 and b==7: c.s(x,y,z,tile);continue
        if 512<=x<=536 and 278<=z<=291 or 485<=x<=501 and 276<=z<=287:
            c.s(x,y,z,tile);continue
        if 505<=x<=536 and 243<=z<=273 and h>=72:
            c.s(x,y,z,tile);continue
        if 519<=x<=536 and 219<=z<=238 and h>=73:
            c.s(x,y,z,tile);continue
        if h>=68 and c.get(x,y-1,z)==AIR and c.get(x,y,z)==AIR:continue
        if c.get(x,y,z)==AIR or h>=76:c.s(x,y,z,tile)
    c.record('round',466,195,620,347,DY,accept)

def build():
    import satellite
    c=City(3);c.scope('四相环城',467,195,629,347)
    paving(c);plaza(c);east(c);merchant(c);garden(c);south(c);restore(c)
    satellite.append(c)
    c.tag_spawn();c.validate()
    return c
