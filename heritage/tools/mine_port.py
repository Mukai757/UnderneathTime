"""World 1. The dated portal is preserved. The surrounding port is a new composition."""
from blueprint import *
from market import offer,kiosk,shuttle
X,Z,Y=13,364,108

def deck(c):
    # A segmented, eight-sided landing plinth with cast metal expansion joints.
    def contains(u,v):
        return abs(u)<=53 and abs(v)<=51 and abs(u)+abs(v)<=87
    pylons=[]
    for u,v in area(-53,-51,53,51):
        if not contains(u,v):continue
        x,z=X+u,Z+v
        edge=min(53-abs(u),51-abs(v),(87-abs(u)-abs(v))*.707)
        r=hypot(u,v)
        if edge<1:b=BP
        elif edge<2:b=CP
        elif edge<3:b=PO
        elif r<3.5:b=VE if r>2.5 else CC
        elif r<6:b=BL if r>4.4 else CU
        elif r<7.5:b=OC
        elif abs(u)<4 or abs(v)<4:
            b=Q if min(abs(u),abs(v))<2 else (CC if min(abs(u),abs(v))==2 else BP)
        elif abs(u)==4 or abs(v)==4:b=CU
        elif (abs(u)+1)%11==0 or (abs(v)+1)%10==0:b=PO
        elif (u-3)%8==0 and (v-2)%8==0:b=VE
        else:b=S if (u*v-u-2*v)%11 else 'mossy_stone_bricks'
        c.base(x,Y,z,b,PO,edge<2,edge<1 or u%12==0 or v%12==0)
        if edge<1:
            if (x+z)%7==0:
                c.bollard(x,Y,z,BP,OC,2)
                if edge==0 and (x+z)%14==0:pylons.append((x,z))
            else:c.s(x,Y+1,z,CU if (x+z)%2 else BL)
            if 53==abs(u) and v%10==0 or 51==abs(v) and u%10==0:
                c.box(x,Y-7,z,x,Y+2,z,CT)
                c.s(x,Y+3,z,SL)
                c.s(x,Y+4,z,'lightning_rod')
    c.underside(pylons+[(13,364),(13,399),(47,364),(-20,364)],Y-4)
    # Brake stripes and domed root beams.
    for a in (-1,1):
        for i in range(6,46):
            if i in (9,10,11,17,18,19,29,30):continue
            for b in (-1,1):
                c.s(X+b*5,Y,Z+a*i,SL if i%6==3 else CT)
                c.s(X+a*i,Y,Z+b*5,SL if i%6==3 else CT)
    for x,z in [(13,314),(13,414),(-39,364),(65,364)]:
        c.s(x,Y,z,'lodestone')
        c.s(x,Y+1,z,lamp())

def station(c):
    # The coordinates and all four lines are from the actual [Portal] sign in 2018.
    # The new coordinate is displayed on an independent, fixed companion sign.
    for i in (-1,1):
        x=X+i*5
        c.box(x-1,Y+1,355,x+1,Y+3,357,PO)
        c.box(x,Y+1,355,x,Y+11,357,BL)
        c.box(x,Y+3,357,x,Y+9,357,CU)
        c.box(x,Y+4,358,x,Y+8,358,LB)
        c.s(x,Y+2,358,SL);c.s(x,Y+9,358,SL)
        c.box(x-1,Y+10,355,x+1,Y+11,357,CC)
        c.s(x,Y+12,356,'lightning_rod')
        for j in range(1,5):
            c.box(x-i*j,Y+8+j//2,355,x-i*j,Y+9+j//2,357,PR)
            c.s(x-i*j,Y+8+j//2,358,CU)
    c.box(X,Y+10,355,X,Y+11,358,OC)
    c.box(X-3,Y+1,356,X+3,Y+1,356,BP)
    c.box(X-3,Y+2,356,X+3,Y+2,356,CT)
    c.box(X-3,Y+3,356,X+3,Y+3,356,slab('dark_prismarine'))
    c.sign(13,110,357,'south',('[Portal]','world_normal','-134,71,189','6:0:0'),'to_two','oak')
    c.sign(11,110,357,'south',('一八年旧牌','二世界航线','白陶城','右键原牌'))
    c.sign(15,110,357,'south',('新落点','-134,109,189','原票价六小时','按资格减免'))
    c.sign(13,110,355,'north',('矿港旧渡口','路标在背面','石阶通往中央','当心钟摆'))
    c.post(13,Y,350,'south',('时砂矿港','旧港船坞  ←','→ 矿晶温室','南面有商行'),'','polished_basalt',VE)
    shuttle(c,7,Y,368,'north','travel','时砂矿港')
    shuttle(c,19,Y,368,'north','field','林野勘探')
    c.mark(13,357,'旧渡口  ·  二世界','left')
    c.mark(13,364,'潮汐钟盘  ·  抵达','left')
    c.mark(19,368,'中转与出城','right')

def bazaar(c):
    # Two vaulted covered walks, fronting the clock as the player arrives.
    for k in (-1,1):
        x=X+k*14
        mat,mat2=(CC,CT) if k==-1 else (CU,CP)
        face='east' if k==-1 else 'west'
        for z in (371,378,386):
            for xx in (x-k*5,x+k*4):
                c.s(xx,Y+1,z,CH);c.box(xx,Y+2,z,xx,Y+6,z,'polished_basalt')
                c.s(xx,Y+6,z,mat)
                c.s(xx+(1 if xx<x else -1),Y+5,z,lamp(True))
        for u in range(-6,6):
            h=Y+7+(5-abs(u))//2
            for z in range(370,388):
                core=mat if ((z//2)%2) else mat2
                b=core if u not in (0,-1) else ('tinted_glass' if z%3 else OC)
                c.s(x+u,h,z,b)
                if z in (370,387):c.s(x+u,h-1,z,BP)
                if z in (371,378,386):c.box(x+u,Y+6,z,x+u,h-1,z,BP)
                if u in (-6,5):c.s(x+u,h-1,z,mat2)
        items=['coal','raw_iron','raw_gold','redstone','diamond'] if k==-1 else ['bread','torch','cobblestone','glass','time_fragment']
        kiosk(c,x,Y,378,face,items,k==-1)
        label='矿务局' if k==-1 else '补给行'
        c.post(x-k*3,Y,370,'north',(label,'收矿换时间' if k==-1 else '时间买物资','按牌面数量','右键看详情'),'',BP,VE if k==-1 else OC,'dark_oak','lime' if k==-1 else 'yellow',True)
        c.mark(x,378,label,'left' if k==-1 else 'right')
        for z in (371,386):
            c.s(x-k*4,Y,z,OC)
            c.s(x-k*4,Y+1,z,'flower_pot')
        for z in range(372,386):
            c.s(x+k*3,Y,z,OC if z%4==0 else CC)
            if z%4:c.s(x+k*3,Y+1,z,leaf('azalea'))
    for x in (-6,32):
        for z in (369,389):
            c.tree(x,Y,z,5)
            c.ring(x,Y,z,2.5,CP)
    c.post(13,Y,389,'north',('● 矿港钟楼 ●','进门可登楼','楼上有档案','勿碰钟摆'),'','polished_basalt',OC)

def clockface(c,z,front):
    # Thirteen mechanical hour marks. A slim luminous minute hand overlays a brass hour hand.
    cy=Y+25
    for u,v in area(-14,-14,14,14):
        r=hypot(u,v)
        if r>13.7:continue
        isTooth=(abs(u)<=2 or abs(v)<=2 or abs(abs(u)-abs(v))<=2)
        if r>12.2 and not isTooth:continue
        tone=CU if isTooth and r>=11.25 else CP if r>11.25 else PO if r>10.25 else OC if r>9.7 else PR if r>9.1 else BL
        c.box(X+u,cy+v,z,X+u,cy+v,z-front,tone)
        if 11.3<r<=12.1:c.s(X+u,cy+v,z+front,GO)
    for i in range(12):
        t=i*pi/6
        for r in (7.25,8,9):
            u,v=round(r*sin(t)),round(r*cos(t))
            c.s(X+u,cy+v,z+front,SL if i%3 else GO)
    for i in range(7):
        c.s(X-i,cy+i//2,z+2*front,GO)
        c.s(X+(i+1)//2,cy+i,z+3*front,VE)
    c.s(X,cy,z+4*front,OC)
    for q in (-1,1):
        for u in (11,13):
            c.box(X+q*u,cy-17,z,X+q*u,cy-3,z,BP if u==13 else CU)
            c.s(X+q*u,cy-18,z,OC)
            c.s(X+q*u,cy-19,z,'end_rod[facing=down]')

def clocktower(c):
    # A walkable two-storey hall beneath the clock. A brass plumb bob hangs over the inlay.
    for x,z in area(-1,392,27,410):
        c.s(x,Y,z,PR if x in (-1,27) or z in (392,410) else SB if (x+z)%2 else Q)
        if (x-13)**2+(z-401)**2<25:c.s(x,Y,z,CY if (x+z)%2 else VE)
    for x,z in perimeter(0,393,26,409):
        if z in (393,409) and abs(x-13)<=3:continue
        if x in (0,26) and abs(z-401)<=2:continue
        c.box(x,Y+1,z,x,Y+10,z,DB)
        if x in (4,5,6,20,21,22) or z in (396,397,405,406):
            c.box(x,Y+3,z,x,Y+8,z,ORA)
    for x in (0,8,18,26):
        for z in (392,410):
            c.box(x-1,Y+1,z,x+1,Y+2,z,CH)
            c.box(x,Y+2,z,x,Y+12,z,CU)
            c.s(x,Y+6,z,OC)
            c.box(x-1,Y+10,z,x+1,Y+11,z,PO)
            c.s(x,Y+13,z,'lightning_rod')
    c.box(0,Y+11,393,26,Y+11,409,CT)
    c.rim(-1,Y+12,392,27,Y+12,410,BL)
    for x in range(2,25,4):
        for z in (397,405):
            c.s(x,Y+10,z,OC);c.s(x,Y+9,z,lamp(True))
    c.box(13,Y+6,401,13,Y+10,401,'chain')
    for i in (3,4,5):
        c.disk(13,Y+i,401,1.4 if i==4 else 1,GO if i==4 else OC)
    # Balconies for the two lifts.
    for side in (-1,1):
        x=13+10*side
        c.box(x-2,Y+7,398,x+2,Y+7,404,DA)
        c.rim(x-2,Y+8,398,x+2,Y+8,404,CP)
        c.post(x,Y,400,'south',('资料夹层','右键上楼','旧档抄本','免费'),f'jump|{x}|116|402|','polished_basalt',OC)
        c.post(x,Y+7,400,'south',('回到大厅','右键下楼','小心钟摆','免费'),f'jump|{x}|109|402|','polished_basalt',VE)
        c.sign(x,Y+9,394+4,'south',('钟楼日记','开服第一天' if side<0 else '关服那天','矿灯亮了' if side<0 else '有人留在城里','足足八小时' if side<0 else '替我按下保存'),'clock_story' if side<0 else 'clock_end')
        c.s(x,Y+9,397,BL)
        for k in (-1,1):
            c.s(x+k,Y+8,397,'bookshelf')
            c.s(x+k,Y+9,397,'bookshelf')
            c.s(x+k,Y+10,397,'bookshelf')
    for x in (-1,27):
        c.box(x,Y+12,397,x,Y+26,405,PO)
        for z in (397,401,405):
            c.box(x,Y+12,z,x,Y+31,z,CU);c.s(x,Y+32,z,SL);c.s(x,Y+33,z,'lightning_rod')
    c.box(5,Y+12,396,21,Y+33,406,PR)
    c.box(4,Y+34,395,22,Y+34,407,CP)
    for u in range(-8,9):
        c.box(X+u,Y+35,396,X+u,Y+36+(8-abs(u))//2,406,CT)
    clockface(c,394,-1)
    clockface(c,408,1)
    for z in (399,403):
        c.box(13,Y+41,z,13,Y+44,z,PO)
        c.s(13,Y+45,z,OC); c.s(13,Y+46,z,'lightning_rod')
    c.mark(13,402,'停摆钟楼  ·  旧档案','right')

def wharf(c):
    # An ore barge slung from a ribbed gas cell. Rigging ties it to the northern quay.
    cx,cz=-17,335
    for x,z in area(-34,319,0,351):
        if x in (-34,0) or z in (319,351):
            c.s(x,Y,z,PO if (x+z)%5 else OC)
        elif x%6==0:c.s(x,Y,z,'stripped_spruce_log[axis=z]')
        else:c.s(x,Y,z,SP)
    for i in range(-14,15):
        for j in range(-5,6):
            d=(i/15)**2+(j/5.7)**2
            if d>=1:continue
            x,z=cx+i,cz+j
            c.box(x,Y+2,z,x,Y+4,z,DA)
            c.s(x,Y+5,z,OA)
            if d>.69:
                c.s(x,Y+6,z,CP if j else GO)
                if j==-5 and i%3==0:c.s(x,Y+7,z,lamp())
    for i in range(-17,18):
        for j in range(-7,8):
            d=(i/17.5)**2+(j/7.4)**2
            if d>1:continue
            a=round(7.8*sqrt(1-d))
            for h in range(-a,a+1):
                if abs(h)<a and (i/17.5)**2+(j/7.4)**2+(h/7.8)**2<.78:continue
                b=CC if i%6==0 else ('yellow_terracotta' if abs(h)<=1 else 'white_terracotta') if (j+h)%5 else 'smooth_sandstone'
                c.s(cx+i,Y+20+h,cz+j,b)
    for i in (-10,0,10):
        for j in (-3,3):
            c.box(cx+i,Y+6,cz+j,cx+i,Y+15+(2 if i else 0),cz+j,'chain')
            c.s(cx+i,Y+7,cz+j,OC)
    for n in range(5):
        c.box(cx-1,Y+1,cz+10-n,cx+1,Y+n,cz+10-n,BL) if n else None
        c.box(cx-1,Y+n+1,cz+10-n,cx+1,Y+n+1,cz+10-n,stair('spruce','north'))
    c.box(cx-1,Y+5,cz+5,cx+1,Y+6,cz+5,AIR)
    c.box(cx-1,Y+5,cz+4,cx+1,Y+5,cz+5,OA)
    c.box(cx-1,Y+6,cz+4,cx+1,Y+6,cz+4,AIR)
    c.post(cx+3,Y,345,'south',('升空试验','一号载具','走栈桥登船','请勿抛锚'),'','stripped_dark_oak_log',OC)
    c.post(cx+5,Y+5,335,'west',('港务档案','旧服的船','能在天上停吗','右键听故事'),'port_story',CP,OC)
    for i,j in ((-8,1),(-6,-1),(-7,-2),(8,-1),(6,2)):
        c.box(cx+i,Y+6,cz+j,cx+i+1,Y+7,cz+j+1,'raw_copper_block')
        c.s(cx+i,Y+8,cz+j,'raw_iron_block')
    c.mark(cx,335,'旧港船坞  ·  浮空驳船','left')

def glasshouse(c):
    x,z=42,337
    for i,j in area(-13,-13,13,13):
        if i*i+j*j<=169:
            c.s(x+i,Y,z+j,PR if (i*j)%3 else PB)
            if i*i+j*j>143:c.s(x+i,Y,z+j,OC)
            if abs(i)>3 and abs(j)>3 and i*i+j*j<120:
                c.s(x+i,Y,z+j,'moss_block')
                c.s(x+i,Y+1,z+j,c.random.choice(['fern','azure_bluet','lily_of_the_valley','blue_orchid','purple_carpet',AIR]))
    for h in range(1,17):
        r=12 if h<=6 else sqrt(max(0,144-(h-6)**2))
        for i,j in circle(x,z,r+.5,r-.6):
            a,b=abs(i-x),abs(j-z)
            if min(a,b)<=2 and h<=5:continue
            color=CC if a==0 or b==0 or abs(a-b)<=1 else ('white_stained_glass' if h not in (1,6,10,16) else CT)
            c.s(i,Y+h,j,color)
    for h in range(17,20):
        c.disk(x,Y+h,z,(20-h)*2+.3,CC if h==17 else CY)
    c.s(x,Y+20,z,SL);c.s(x,Y+21,z,'lightning_rod')
    for q in (-6,6):
        for t in (-6,6):
            c.tree(x+q,Y,z+t,4)
    for i,j in circle(x,z,3.6):
        h=round(9-hypot(i-x,j-z)*2)+(i+j)%3
        c.box(i,Y+1,j,i,Y+h,j,AM if (i+j)%3 else 'purple_stained_glass')
        c.s(i,Y+h+1,j,PE if h>8 else 'amethyst_cluster')
    c.post(42,Y,342,'south',('矿晶温室','月相与矿脉','同一周期','右键读手记'),'glass_story',PB,PE)
    c.mark(42,337,'悬晶温室','right')

def yards(c):
    # West: crane, openwork winding drums and a suspended ore bucket.
    x,z=-24,364
    for j in range(-9,10,6):
        c.box(x-1,Y+1,z+j,x+1,Y+3,z+j,PO)
        for i in (-1,1):c.box(x+i,Y+4,z+j,x+i,Y+10,z+j,CU)
    for i in (-1,1):
        c.box(x+i,Y+11,z-14,x+i,Y+12,z+15,BL)
        c.box(x+i,Y+13,z-14,x+i,Y+13,z+15,CU)
        for j in range(-13,15,4):c.s(x+i,Y+10,z+j,lamp(True))
    for k in (-12,13):
        c.box(x-1,Y+6,z+k,x+1,Y+11,z+k,'chain')
        c.box(x-2,Y+4,z+k-1,x+2,Y+5,z+k+1,CT)
        c.box(x-1,Y+6,z+k-1,x+1,Y+6,z+k+1,'raw_copper_block')
    for j in (-6,6):
        c.box(-35,Y,364+j,-9,Y,364+j,BL)
        c.box(-35,Y+1,364+j,-9,Y+1,364+j,'rail[shape=east_west]')
        for i in (-34,-29,-13,-10):c.s(i,Y,364+j,OC)
    for i,j in ((-30,372),(-35,358),(-13,373),(-15,378),(-28,348)):
        for x,z in area(i-2,j-2,i+2,j+2):
            h=3-round(hypot(i-x,j-z))
            if h>0:c.box(x,Y+1,z,x,Y+h,z,c.random.choice(['copper_ore','coal_ore','iron_ore','deepslate_copper_ore']))
    c.post(-16,Y,364,'east',('露天吊场','旧时的一世界','靠卖矿谋生','西行见起重机'),'mine_story',BP,OC)
    c.mark(-23,364,'露天吊场','left')
    # East: vaulted ore exchange and a five-stall equipment supply counter.
    for x,z in area(39,353,60,377):
        c.s(x,Y,z,DA if (x+z)%7 else CU)
        h=Y+8+(10-abs(x-49))//2
        c.s(x,h,z,CT if z%5 else CC)
        if x in (39,60) or z in (353,377):c.s(x,h-1,z,BL)
        if z in (354,359,365,371,376):
            c.s(x,h-1,z,CP)
            if x in (40,59):c.box(x,Y+1,z,x,h,z,PO)
            if x in (44,55):c.s(x,h-2,z,lamp(True))
    kiosk(c,51,Y,365,'west',['string','copper_ingot','brass_plate','leather','paper'])
    for z in (356,374):
        c.box(42,Y+1,z,47,Y+1,z,CH)
        for k in (42,44,46):c.s(k,Y+2,z,'anvil[facing=east]')
    c.post(36,Y,362,'west',('工匠铺','五种辅料','入门黄铜压板','沿灯带前进'),'','polished_basalt',VE)
    c.mark(49,365,'工匠铺','right')
    for u in (-33,33):
        for v in (23,37):
            x,z=X+u,Z+v
            for i,j in circle(x,z,8):
                d=hypot(i-x,j-z)
                c.s(i,Y,j,CP if 7<d else PB if d>6 else 'moss_block')
                if 6<d<=7 and i!=x and j!=z:c.s(i,Y+1,j,leaf())
            c.tree(x,Y,z,6,'cherry')
            c.bollard(x-6,Y,z,CH,OC,2)
            c.bollard(x+6,Y,z,CH,OC,2)
    for x,z in [(-32,397),(58,397),(-7,343),(32,348),(57,344),(-32,351),(1,353),(25,353)]:
        c.beacon(x,Y,z,CC,OC,6)

def build():
    c=City(1)
    c.scope('时砂矿港',-40,313,66,415)
    deck(c);station(c);bazaar(c);clocktower(c);wharf(c);glasshouse(c);yards(c)
    c.tag_spawn();c.validate()
    return c
