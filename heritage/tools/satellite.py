"""Three remote vignettes of world_dev. The station's footprint and farm use the survey.
A waypoint survives for the meeting room, but none of the underground geometry does.
"""
from blueprint import *
from market import shuttle
STATION=Site('cross')
F=Site('balloon')

def cross_accept(x,z,h,b,m):
    return h>=190 and 680<=x<=835 and 134<=z<=266 and b not in (0,3)
def farm_accept(x,z,h,b,m):
    return h>=69 and 848<=x<=900 and 364<=z<=433 and b in (5,12,24,35,44,98,123,126,163,169)
def station(c):
    c.scope('轨道站',682,134,835,266,193)
    y=193
    roof={(x,z):(h,b,m) for x,z,h,b,m in STATION.cells() if cross_accept(x,z,h,b,m)}
    panels={(x,z) for x,z,h,b,m in STATION.cells(off=8) if b==101 and h==200 and 680<=x<=835}
    # The recorded solar wings use thin iron frames, with parallel gaps between rows.
    # Door-less connector tubes fill the breach between the original western modules.
    def module(x,z):
        return (x,z) in roof and (x,z) not in panels or 702<=x<=738 and 196<=z<=200 or 777<=x<=781 and 142<=z<=254 or 689<=x<=832 and 196<=z<=200
    def top(x,z):
        h,b,m=roof.get((x,z),(201,155,0))
        return min(207,max(200,h-1))
    for x,z in area(682,134,835,266):
        if (x,z) in panels and not module(x,z):
            c.s(x,198,z,'blue_stained_glass');c.s(x,199,z,straight('iron_bars',False))
            continue
        if not module(x,z):continue
        h,b,m=roof.get((x,z),(201,155,0))
        ceiling=top(x,z)
        border=any(not module(x+d,z+e) for d,e in DIRS.values())
        floor=(SL if (x+z)%6==1 else QB) if (x==779 or z==198) else (PR if border else IR if (x+z)%4 else QC)
        c.s(x,y-2,z,PO if border else IR);c.s(x,y-1,z,PB if border else PO)
        c.s(x,y,z,floor)
        c.clear(x,y+1,z,x,ceiling-1,z)
        if border:
            c.box(x,y+1,z,x,ceiling,z,QP)
            if (x+z)%6:c.box(x,y+2,z,x,ceiling-2,z,'light_blue_stained_glass')
            else:c.s(x,y+5,z,SL)
        else:
            for dx,dz in DIRS.values():
                if module(x+dx,z+dz) and top(x+dx,z+dz)<ceiling:
                    c.box(x,top(x+dx,z+dz),z,x,ceiling-1,z,QP if (x+z)%4 else CY)
        cap=oldstate(b,m) or QB
        if b==1 and m==6:cap='polished_andesite'
        if b==78:cap='snow_block'
        if b in (22,78) and h>209:
            c.box(x,ceiling,z,x,h-2,z,IR)
            c.s(x,h-1,z,cap)
        else:c.s(x,ceiling,z,cap)
        if not border and (x+z)%8==0:c.s(x,ceiling-1,z,VE)
    for x in (684,688,758,762,828,832):
        for a,b in ((191,197),(199,208)):
            for z in arange(a,b):
                if not module(x,z): c.s(x,198,z,IR)
    # Photometric rods line the longitudinal windows. Cut small holes where the tile has snow gaps.
    for lo,L,hi,H in [(690,197,832,199),(778,142,780,254)]:
        c.clear(lo,y+1,L,hi,y+4,H)
        for x,z in area(lo,L,hi,H):
            if c.get(x,y,z)==AIR:c.s(x,y,z,QB)
            if c.get(x,y+7,z)==AIR and c.get(x,y+8,z)==AIR:c.s(x,y+7,z,'glass')
    # Dock, transit return, an understated flight deck and four small science exhibits.
    c.post(777,y,201,'north',('轨道站','主舱 → 会议室','旧信标转接','右键前往'),'jump|411|13|176|old_station',BP,SL,'dark_oak','cyan',True)
    c.post(781,y,201,'north',('轨道站','返回四相环城','东门候机坪','右键返航'),'jump|609|109|278|',BP,VE,'dark_oak','lime',True)
    c.post(781,y,195,'south',('一号台','北端观景','南端发射井','门外是真空'),'station_story',BP,OC)
    c.post(777,y,195,'south',('二号台','东翼授时','西翼实验室','右键读说明'),'science_story',BP,PE)
    c.mark(779,198,'主舱  ·  会议室接驳','right')
    for x,z,from_dir,name,a in [(779,145,'south','观景窗','star_view'),(779,251,'north','发射井','launch'),
                                  (694,198,'east','西翼实验室','science_story'),(830,198,'west','东翼授时台','clock_story')]:
        c.post(x,y,z,from_dir,(name,'轨道记录','零号观测员','右键读取'),a,PB,VE)
        c.mark(x,z,name,'left' if x<779 else 'right')
    for x,z,side in ((779,176,1),(779,220,1),(746,198,-1),(800,198,-1)):
        for n in (-4,4):
            a,b=(x+n,z) if side==1 else (x,z+n)
            for m in range(-3,4):
                u,v=(a,b+m) if side==1 else (a+m,b)
                c.s(u,y+1,v,PO)
                c.s(u,y+2,v,LB if m else VE)
                if abs(m)==3:c.box(u,y+3,v,u,y+5,v,IR)
    for i,j in ((779,198),(692,198),(779,152),(779,245),(822,198)):
        c.s(i,y-3,j,SL);c.s(i,y-4,j,'end_rod[facing=down]')
    c.record('cross',682,134,835,266,0,cross_accept)

def meeting(c):
    x,z,y=411,176,12
    c.scope('空间站会议室',400,165,422,187,12)
    for i,j in circle(x,z,11):
        r=hypot(i-x,j-z)
        border=r>9.6
        c.box(i,y-2,j,i,y+9,j,PO)
        if border:
            c.box(i,y+1,j,i,y+6,j,PB if (i+j)%5==0 else BL)
            if (i+j)%5:
                c.box(i,y+2,j,i,y+5,j,CY)
                if r>10.3:c.box(i,y+2,j,i,y+5,j,'tinted_glass')
            else:c.s(i,y+4,j,SL)
        else:
            c.clear(i,y+1,j,i,y+7,j)
            c.s(i,y,j,PR if r>8.5 else QB if r>6.5 else (CC if r>4 else SL) if r>3 else SB)
            c.s(i,y+7,j,PE if 3.5<=r<=4.5 else PR)
            if 4.55<=r<=6.1 and abs(i-x)>1 and abs(j-z)>1:
                c.s(i,y+1,j,'dark_oak_slab[type=top]')
                c.s(i,y,j,DA)
            if 6.1<r<7.5 and abs(i-x)>2 and abs(j-z)>2 and (i+j)%2==0:
                face=('east' if i>x else 'west') if abs(i-x)>abs(j-z) else ('south' if j>z else 'north')
                c.s(i,y+1,j,stair('dark_oak',face))
    c.post(411,y,183,'north',('空间站会议室','411 · 13 · 176','旧图标记','右键读纪要'),'old_station',QP,VE,'dark_oak','cyan',True)
    c.post(411,y,169,'south',('上行接驳','返回轨道站','高度 194','右键出发'),'jump|779|194|198|',PB,VE)
    c.post(404,y,176,'east',('紧急出口','四相环城','直接回城','右键启程'),'jump|543|109|271|',PB,OC)
    c.post(418,y,176,'west',('备用接驳','沙庭东农庄','黑紫伞棚','右键启程'),'jump|856|109|415|',PB,PE)
    c.mark(411,176,'旧图唯一的具名标记','left')

def farm(c):
    y=108
    c.scope('沙庭东农庄',847,364,900,433)
    # Surviving roof shapes and the exact checkerboard parasol represented in the screenshot.
    for x,z,h,b,m in F.cells((848,364,900,433)):
        if x==848 and z>=391:continue
        tile='sandstone'
        if h==71 and b in (12,24,169,98):tile=oldstate(b,m)
        if h==71 and b in (2,3,60):tile='grass_block' if b==2 else 'dirt'
        if h==71 and b==12:tile='sand'
        if z>=420 and (x<866 or x>877):tile='grass_block'
        edge=x in (849,900) or z in (364,433)
        c.base(x,y,z,tile,S,edge,edge)
        if edge:
            c.s(x,y+1,z,CH)
            if z%6==0 or x%6==0 and z in (364,433):
                c.s(x,y+2,z,OC)
                c.s(x,y+3,z,slab('stone_brick'))
            else:c.s(x,y+2,z,slab('stone_brick'))
    c.underside([(854,368),(894,368),(854,427),(894,427)],y-4,(PB,S,PO),11)
    # Open barn, two interior aisles, and a visitor's covered kitchen.
    for lo,L,hi,H,edge_dir in ((850,365,860,389,'south'),(860,365,888,380,'south'),(876,404,895,418,'west')):
        wall_height=9 if L<400 else 4
        for i,j in perimeter(lo,L,hi,H):
            door=(edge_dir=='west' and i==lo and abs(j-411)<=2) or (edge_dir=='south' and j==H and abs(i-(lo+hi)//2)<=2)
            if j<381 and i in (860,861):continue
            if door:continue
            corner=(i in (lo,hi) and j in (L,H)) or (i+j)%5==1
            c.box(i,y+1,j,i,y+wall_height,j,'stripped_dark_oak_log' if corner else OA)
            if not corner:c.box(i,y+2,j,i,y+min(5,wall_height-1),j,'white_stained_glass')
            elif wall_height>6:c.s(i,y+6,j,OC)
        for i,j in area(lo+1,L+1,hi-1,H-1):
            c.s(i,y,j,OA)
            if i%5==2 and j%5==3:c.s(i,y,j,OC)
            if i%6==1 and j%6==0:c.s(i,y+wall_height-1,j,OC)
    for x,z,h,b,m in F.cells((848,364,900,433)):
        if b in (163,126,5) and h>=75:
            top=h+37
            c.s(x,top,z,oldstate(b,m))
            if z in (364,365,380,381,389,390,403,404,418,419) or x in (848,849,861,875,896):
                base=y+(9 if z<400 else 4)
                if top>base:c.box(x,base,z,x,top-1,z,AC)
    for x,z in ((853,371),(878,369),(884,374),(891,411)):
        c.box(x,y+1,z,x+1,y+2,z+1,'hay_block')
        c.s(x,y+3,z,lamp())
    # Reproduce a few productive rows with decorative ripe crops. Do not run farm clocks in town.
    for x,z in area(867,387,893,402):
        if x in (871,880,889):
            c.s(x,y,z,'coarse_dirt')
            c.s(x,y+1,z,slab('birch'))
        elif x%5==4:
            c.s(x,y,z,LB);c.s(x,y-1,z,SL)
        else:
            c.s(x,y,z,'moss_block')
            c.s(x,y+1,z,'pumpkin' if (x+z)%4==0 else leaf('azalea'))
    for x,z in perimeter(866,386,894,403):
        c.s(x,y+1,z,'stone_brick_slab')
    for x in (866,894):
        for z in (386,391,397,403):
            c.bollard(x,y,z,CH,OC,2)
    for x in (872,875):
        c.s(x,y+1,426,'crafting_table')
    for x in range(850,865):
        c.s(x,y+1,420,straight('oak_fence'))
    for z in range(421,433):
        c.s(865,y+1,z,straight('oak_fence',False))
    for x,z in ((852,428),(860,425),(888,425),(894,428)):
        c.tree(x,y,z,4)
    # Preserve the parasol's observed layout at its original X/Z coordinates.
    for x,z,h,b,m in F.cells((850,413,854,417)):
        assert b==35
        c.s(x,h+37,z,oldstate(b,m))
    c.box(852,y+2,415,852,y+5,415,'oak_fence')
    for x,z in ((851,414),(851,416),(853,414),(853,416)):
        c.s(x,y+4,z,'oak_fence')
    for z in (414,416):c.s(852,y+1,z,stair('stone_brick','south' if z==416 else 'north'))
    c.s(851,y+1,415,slab('stone_brick'))
    c.s(853,y+1,415,slab('stone_brick'))
    c.s(852,y+1,415,'rail[shape=east_west]')
    c.post(855,y,418,'north',('黑紫伞下','还记得矿车吗','旧照在夜里','右键留影'),'old_balloon',CH,PE,'dark_oak','pink',True)
    c.post(860,y,418,'north',('返程','四相环城','东门候机坪','右键启程'),'jump|609|109|283|',PB,SL)
    c.post(861,y,412,'south',('星港直达','轨道站主舱','免费往返','右键启程'),'jump|779|194|198|',PB,VE)
    c.post(856,y,393,'south',('沙庭东农庄','旧影中的农田','橙色屋脊','右键读游记'),'farm_story',DA,OC)
    c.post(887,y,411,'west',('稻草人茶室','屋檐下','有旧时的灯','右键坐一会'),'tea_story',DA,OC)
    c.mark(852,415,'黑紫伞棚  ·  旧照点','left')
    c.mark(860,418,'返程与转接','right')
    c.mark(875,393,'瓜田','right')
    c.mark(888,411,'稻草人茶室','right')
    c.mark(869,373,'老谷仓','left')
    c.record('balloon',848,364,900,433,38,farm_accept)

def append(c):
    station(c);meeting(c);farm(c)
