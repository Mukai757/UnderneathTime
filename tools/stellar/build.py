"""Original optional astronomical observatory, Minecraft 1.20.1.
No imported game files. Coordinates relative to the altar in X,Z; absolute in Y.
Write a block-only, non-carving template and the portable survey for the handbook.
"""
from pathlib import Path
from math import hypot, atan2, cos
from collections import Counter
import gzip, json, struct, sys

HERE=Path(__file__).resolve().parent
NBT=HERE.parents[1]/'src/main/resources/data/underneathtime/structures/star_pavilion.nbt'
SIZE=(35,23,35)
ANCHOR=(17,5,16)
G={}
M={}
def material(id,name,color,family='石作'):
    if ':' not in id:id='minecraft:'+id
    M[id]=(name,'#'+color,family)
    return id
Q=material('smooth_quartz','平滑石英块','f6f3e7')
B=material('quartz_bricks','石英砖','eceade')
P=material('quartz_pillar','石英柱','e2e1da')
CH=material('chiseled_quartz_block','錾制石英块','e6dccb')
S=material('smooth_quartz_stairs','平滑石英楼梯','eeecdf')
L=material('smooth_quartz_slab','平滑石英台阶','ebebdf')
C=material('calcite','方解石','dfdfe4')
DK=material('polished_deepslate','磨制深板岩','434258','基座')
D=material('deepslate_tiles','深板岩瓦','2d3047','基座')
DD=material('polished_deepslate_slab','磨制深板岩台阶','46495d','基座')
BLUE=material('lapis_block','青金石块','214b9f','镶嵌')
AU=material('gold_block','金块','ffce55','镶嵌')
T=material('waxed_cut_copper','涂蜡的切制铜块','c98158','镶嵌')
E=material('sea_lantern','海晶灯','bcf8eb','灯火')
ROD=material('end_rod','末地烛','fffbe4','灯火')
GL=material('light_blue_stained_glass','淡蓝色染色玻璃','6dbcef','镶嵌')
AZ=material('flowering_azalea_leaves','盛开的杜鹃树叶','76985a','花园')
LEAF=material('azalea_leaves','杜鹃树叶','59864c','花园')
SOIL=material('dirt','泥土','8e644a','花园')
FLOWER=material('cornflower','矢车菊','5683f0','花园')
DAISY=material('oxeye_daisy','滨菊','fbf6d6','花园')
AZALEA=material('flowering_azalea','盛开的杜鹃花丛','a476aa','花园')
INLAY=material('underneathtime:star_inlay','星砂嵌板','e7be69','观测')
ALTAR=material('underneathtime:time_altar','时流祭坛','71ddea','观测')
PED=material('underneathtime:pedestal','时砂基座','6f9cdc','观测')
DIR=('north','east','south','west')
def put(x,y,z,key,**state):
    p=(x+ANCHOR[0],y,z+ANCHOR[2])
    assert all(isinstance(v,int) and 0<=v<limit for v,limit in zip(p,SIZE)),(p,key)
    if key is None:
        G.pop(p,None)
        return
    opt={P:{'axis':'y'},ROD:{'facing':'up'},AZ:{'distance':'7','persistent':'true','waterlogged':'false'},
         LEAF:{'distance':'7','persistent':'true','waterlogged':'false'},
         S:{'waterlogged':'false','half':'bottom','shape':'straight'},
         L:{'type':'bottom','waterlogged':'false'},DD:{'type':'bottom','waterlogged':'false'}}.get(key,{})
    opt.update(state)
    G[p]=(key,tuple(sorted(opt.items())))
def step(x,y,z,f,up=False):
    put(x,y,z,S,facing=DIR[f%4],half='top' if up else 'bottom')
def facing(x,z):
    return (2 if z<0 else 0) if abs(z)>=abs(x) else (3 if x>0 else 1)
def disk():
    # Raised dais over an open, hollow platform. The eight rays are inlaid in the floor.
    for x in range(-16,17):
        for z in range(-16,17):
            r=hypot(x,z)
            a,b=sorted((abs(x),abs(z)))
            if r>15.48:continue
            if r<=7.32:
                if r>=5.9:
                    put(x,3,z,D if r<6.55 else B)
                if r<1:stone=CH
                elif a==0:stone=E if b==2 else T if b in (1,5) else B
                elif a==b:stone=E if b==3 else BLUE
                elif r<2.34:stone=BLUE
                elif r<3.56:stone=D
                elif r<4.57:stone=Q
                elif r<5.60:stone=B if a>1 else C
                elif r<6.5:stone=DK
                else:
                    step(x,4,z,facing(x,z))
                    continue
                put(x,4,z,stone)
                continue
            c=abs(cos(atan2(z,x)*4))
            stone=C if (x*3+z)%7==2 else Q
            if 8.95<r<=9.86:stone=D if c<.9 else T
            elif 10.5<=r<12.9:stone=B
            elif 13.45<r<14.4:stone=DK if a!=0 else B
            elif r>=14.4:stone=Q
            if a==0 or (a==b and b<=9):
                stone=E if b in (6,10,13) else T if b==9 else CH if b==11 else Q
            if a==1 and b in (8,11,12):stone=BLUE
            if a==2 and b in (8,10,12):stone=CH
            if a==4 and b in (9,12):stone=E
            put(x,3,z,stone)
            if 13.22<=r:
                put(x,2,z,DK if r<14.4 else B)
                if r<14.6:
                    put(x,1,z,B if a%4!=0 else CH)
                    if a in (0,1,5,6,9,10):put(x,0,z,DK)
                elif a%3==1:put(x,1,z,L,type='top')
            elif 8.2<r<9.24 or 10.7<r<11.5:
                put(x,2,z,B)
            if r>14.45 and a>=4 and not (z>0 and abs(x)<=6):put(x,4,z,L)
    # Approach and a gold-inlaid line on both sides of the staircase.
    for i in range(4):
        z=18-i
        for x in range(-5,6):
            for y in range(i):put(x,y,z,B if abs(x)>3 else DK)
            if abs(x)<=3:step(x,i,z,0)
            else:
                put(x,i,z,T if abs(x)==4 else Q)
                put(x,i+1,z,L if abs(x)==4 else CH)
    for side in (-1,1):
        for z in (18,15):
            x=side*5;y=18-z+2
            put(x,y,z,E);put(x,y+1,z,CH);put(x,y+2,z,ROD)
    put(0,5,0,ALTAR)
    for x,z in ((2,0),(-2,0),(0,2),(0,-2)):put(x,5,z,PED)
    for z in (-6,6):put(0,4,z,INLAY)
def planter(x,z,kind):
    put(x,3,z,SOIL);put(x,4,z,kind)
def garden():
    for s in (-1,1):
        for t in (-1,1):
            for i in range(5):
                x,z=10-i,7+i
                for j in range(2):
                    if j==0:planter(s*x,t*z,[AZALEA,FLOWER,DAISY,FLOWER,AZALEA][i])
                    else:
                        put(s*x,3,t*(z+1),B);put(s*x,4,t*(z+1),LEAF if i%2 else AZ)
            for x,z in [(9,11),(8,12),(11,9),(12,8)]:
                put(s*x,4,t*z,AZ if x%2 else LEAF)
                put(s*x,3,t*z,LEAF)
                if x%2:put(s*x,2,t*z,AZ)
        for i in range(3):
            x=s*(6+i);z=13-i
            put(x,5,z,LEAF if i==1 else AZ)
            put(x,4,z,LEAF)
            for j in range(2+int(i==1)*2):put(x,4-j,z+1,AZ if j%3==0 else LEAF)
        for z in (-2,-1,0,1,2):
            planter(s*14,z,[AZALEA,FLOWER,DAISY,FLOWER,AZALEA][z+2])
    for z in (-12,12):
        for x in (-4,4):
            put(x,4,z,CH);put(x,5,z,E);put(x,6,z,CH);put(x,7,z,ROD)
def column(x,z,h):
    # Four quarter-corbels leave each shaft slim at eye level.
    for i,j in ((0,0),(-1,0),(1,0),(0,1),(0,-1)):
        put(x+i,3,z+j,B)
        put(x+i,4,z+j,CH if (i or j) else Q)
        if i or j:
            step(x+i,5,z+j,facing(i,j))
            step(x+i,h-2,z+j,facing(i,j),True)
            put(x+i,h-1,z+j,B)
            put(x+i,h,z+j,CH if (i+j)>0 else Q)
            put(x+i,h+1,z+j,L)
    for y in range(5,h+1):
        put(x,y,z,P)
    for y,key in [(5,T),(6,E),(h-3,T),(h-2,E),(h-1,CH),(h,AU),(h+1,E),(h+2,GL),(h+3,ROD)]:
        put(x,y,z,key)
def arch(x,z,dx,dz,width,base):
    for i in range(1,width):
        a,b=x+dx*i,z+dz*i
        v=min(i,width-i)
        high=(0,1,3,4,4,5,5)[min(6,v)]
        y=base+high
        for h in range(y-1,y+2):put(a,h,b,CH if h==y else B)
        put(a,y-1,b,E if v in (1,4) else Q)
        put(a,y,b,BLUE if v in (1,2) else B)
        put(a,y+2,b,L)
        if abs(dx)+abs(dz)==1 and v<4:
            step(a,y-2,b,facing(dx if i*2<width else -dx,dz if i*2<width else -dz),True)
        if i*2==width:
            for j,k in ((-2,E),(-1,CH),(0,AU),(1,CH),(2,E),(3,ROD)):
                put(a,y+j,b,k)
        if v==2:
            put(a,y-3,b,ROD,facing='down')
def halls():
    for s in (-1,1):
        column(s*12,6,12)
        column(s*12,-6,12)
        column(s*6,-12,13)
        arch(s*12,-6,0,1,12,12)
        arch(s*12,-6,-s,-1,6,12)
        for z in (-6,6):
            put(s*13,6,z,E)
            for j in range(5):put(s*14,5-j,z,AZ if j%3==1 else LEAF)
        # The two inner pillars are the mechanical trunnions of the celestial globe.
        for dx,dz in ((-1,0),(1,0),(0,-1),(0,1)):
            step(6*s+dx,5,dz,facing(dx,dz))
            step(6*s+dx,9,dz,facing(dx,dz),True)
        for y,k in [(4,B),(5,CH),(6,P),(7,P),(8,P),(9,T),(10,INLAY),(11,L)]:
            put(s*6,y,0,k)
        put(s*6,10,1,GL);put(s*6,10,-1,GL)
        for j in (-1,1):
            put(s*6+j,10,0,CH)
        for z in (-4,4):
            put(s*9,4,z,CH);put(s*9,5,z,E);put(s*9,6,z,GL);put(s*9,7,z,ROD)
    arch(-6,-12,1,0,12,13)
    # The highest pin of the north arch is a navigator's reference.
    put(0,22,-12,ROD)
    for s in (-1,1):
        for x,z in [(2,-15),(11,-10),(14,5),(14,-5),(11,10)]:
            put(s*x,4,z,B);put(s*x,5,z,E);put(s*x,6,z,ROD)

def build():
    G.clear()
    disk();garden();halls()
    slots=sorted(set(G.values()))
    idx={k:i for i,k in enumerate(slots)}
    palette=[dict(id=id,label=M[id][0],color=M[id][1],properties=dict(props),family=M[id][2])for id,props in slots]
    cells=[[x,y,z,idx[G[x,y,z]]] for x,y,z in sorted(G,key=lambda p:(p[1],p[2],p[0]))]
    assert not any(x==17 and z==16 and y>5 for x,y,z in G)
    assert {p for p in G if G[p][0]==INLAY}=={(11,10,16),(23,10,16),(17,4,10),(17,4,22)}
    assert {p for p in G if G[p][0]==PED}=={(15,5,16),(19,5,16),(17,5,14),(17,5,18)}
    assert [p for p in G if G[p][0]==ALTAR]==[ANCHOR]
    for (x,y,z),(id,props) in G.items():
        if id in (FLOWER,DAISY,AZALEA): assert G.get((x,y-1,z),('air',))[0]==SOIL,(x,y,z,id)
    return dict(size=SIZE,anchor=ANCHOR,palette=palette,blocks=cells)

def int32(n):return struct.pack('>i',n)
def st(s):
    data=s.encode('ascii')
    return struct.pack('>H',len(data))+data
def named(id,key,payload):return bytes([id])+st(key)+payload
def taglist(id,items):
    items=list(items)
    return bytes([id])+int32(len(items))+b''.join(items)
def vector(name,coords):return named(9,name,taglist(3,map(int32,coords)))
def material_tag(m):
    raw=named(8,'Name',st(m['id']))
    if m['properties']:
        data=b''.join(named(8,k,st(v))for k,v in m['properties'].items())+b'\x00'
        raw+=named(10,'Properties',data)
    return raw+b'\x00'
def template(spec):
    palette=taglist(10,map(material_tag,spec['palette']))
    data=taglist(10,(vector('pos',(x,y,z))+named(3,'state',int32(index))+b'\0'for x,y,z,index in spec['blocks']))
    body=named(3,'DataVersion',int32(3465))+vector('size',SIZE)+named(9,'palette',palette)+named(9,'blocks',data)+named(9,'entities',taglist(10,[]))
    return gzip.compress(named(10,'',body+b'\x00'),compresslevel=9,mtime=0)

def main():
    d=build()
    files={NBT:template(d),HERE/'pavilion.json':(json.dumps(d,ensure_ascii=False,separators=(',',':'))+'\n').encode()}
    for file,binary in files.items():
        if '--check' in sys.argv:
            assert file.is_file()
            if file==NBT:assert gzip.decompress(file.read_bytes())==gzip.decompress(binary)
            else:assert file.read_bytes()==binary
        else:
            file.parent.mkdir(exist_ok=True,parents=True)
            file.write_bytes(binary)
    counts=Counter(v[0]for v in G.values())
    print('Star pavilion',SIZE,'blocks',len(G),'materials',len(counts),'states',len(d['palette']))
    print(', '.join(f'{M[id][0]}×{v}' for id,v in counts.most_common()))
if __name__=='__main__':main()
