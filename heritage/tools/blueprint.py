"""Sparse columns authored in vanilla 1.20.1 states, compiled once at build time.
All coordinates, including those in screenshots, use X, Y, Z (north is -Z).
Only columns in the generated atlas belong to a town. Omitted land stays natural.
"""
from pathlib import Path
from collections import Counter, defaultdict
from contextlib import contextmanager
from itertools import groupby
from math import ceil,cos,floor,hypot,pi,sin,sqrt
from dataclasses import dataclass
import gzip, io, random, struct
from legacy_surface import Site

BASE=Path(__file__).resolve().parent.parent
RES=BASE.parent/'src'/'main'/'resources'/'data'/'underneathtime'/'structures'/'heritage'
SPAWNS={1:(13,109,364),2:(-134,109,189),3:(543,109,271)}
DIRS=dict(north=(0,-1),south=(0,1),west=(-1,0),east=(1,0))
OPP=dict(north='south',south='north',west='east',east='west')
COLORS='white orange magenta light_blue yellow lime pink gray light_gray cyan purple blue brown green red black'.split()
AIR='air'
Q='smooth_quartz'; QC='chiseled_quartz_block'; QP='quartz_pillar'; QB='quartz_block'
S='stone_bricks'; CH='chiseled_stone_bricks'; SB='smooth_stone'
BL='polished_blackstone_bricks'; BG='gilded_blackstone'; BP='polished_blackstone'; BN='blackstone'
PR='dark_prismarine'; PB='prismarine_bricks'; SL='sea_lantern'; GL='glowstone'
CU='waxed_cut_copper'; CP='waxed_exposed_cut_copper'; CC='waxed_weathered_cut_copper'; CT='waxed_oxidized_cut_copper'
GO='gold_block'; IR='iron_block'; DI='diamond_block'; EM='emerald_block'
OC='ochre_froglight'; VE='verdant_froglight'; PE='pearlescent_froglight'
PU='purpur_block'; PP='purpur_pillar'; AC='acacia_planks'; OA='oak_planks'; DA='dark_oak_planks'; SP='spruce_planks'
AM='amethyst_block'; BS='smooth_basalt'; DB='deepslate_bricks'; DT='deepslate_tiles'; PO='polished_deepslate'
MG='magenta_stained_glass'; CY='cyan_stained_glass'; LB='light_blue_stained_glass'; LG='lime_stained_glass'
GOLD='yellow_stained_glass'; ORA='orange_stained_glass'
def stair(base,facing,top=False):
    return base+'_stairs[facing='+facing+',half='+('top' if top else 'bottom')+']'
def slab(base,top=False):
    return base+'_slab'+('[type=top]' if top else '')
def lamp(hanging=False,soul=False):
    return ('soul_' if soul else '')+'lantern'+('[hanging=true]' if hanging else '')
def leaf(tree='azalea'):
    return tree+'_leaves[persistent=true]'
def arange(a,b):
    return range(min(a,b),max(a,b)+1)
def area(x,z,X,Z):
    for i in arange(x,X):
        for j in arange(z,Z):
            yield i,j
def circle(x,z,r,inner=-1):
    for i,j in area(x-int(r),z-int(r),x+int(r),z+int(r)):
        if inner<hypot(i-x,j-z)<=r:yield i,j
def perimeter(x,z,X,Z):
    for i,j in area(x,z,X,Z):
        if i in (x,X) or j in (z,Z):yield i,j
def corners(x,z,X,Z):
    return ((x,z),(X,z),(x,Z),(X,Z))
def put_facing(b,d):
    return b+'[facing='+d+']'
def connected(b,nswe):
    order=('north','south','west','east')
    return b+'['+','.join(n+'=true' for n in order if n[0] in nswe)+']'
def straight(b,along_x=True):
    return connected(b,'we' if along_x else 'ns')

@dataclass(frozen=True)
class Sign:
    xyz:tuple
    face:str
    action:str
    lines:tuple
    color:str
    glow:bool
    @property
    def front(self):
        x,y,z=self.xyz
        dx,dz=DIRS[self.face]
        return x+dx,y-1,z+dz

class City:
    def __init__(self,world):
        self.world=world
        self.blocks=defaultdict(dict)
        self.ceiling={}
        self.signs={}
        self.gates={}
        self.notes=[]
        self.walk=[]
        self.sites=[]
        self.targets={SPAWNS[world]}
        self.caches=[]
        self.random=random.Random(1000+world)
    def s(self,x,y,z,block):
        assert isinstance(x,int) and isinstance(y,int) and isinstance(z,int)
        assert -64<=y<=319
        self.blocks[x,z][y]=block
    def get(self,x,y,z):
        return self.blocks.get((x,z),{}).get(y,AIR)
    def clear(self,x,y,z,X,Y,Z):
        self.box(x,y,z,X,Y,Z,AIR)
    def box(self,x,y,z,X,Y,Z,b):
        ys=arange(y,Y)
        for i,j in area(x,z,X,Z):
            col=self.blocks[i,j]
            for h in ys:col[h]=b
    def rim(self,x,y,z,X,Y,Z,b):
        for i,j in perimeter(x,z,X,Z):self.box(i,y,j,i,Y,j,b)
    def disk(self,x,y,z,r,b,inner=-1):
        for i,j in circle(x,z,r,inner):
            self.s(i,y,j,b)
    def ring(self,x,y,z,r,b,th=1):
        self.disk(x,y,z,r,b,r-th)
    def cut(self,x,z,ceiling=320):
        self.ceiling[x,z]=ceiling
    def base(self,x,y,z,tile,base=PO,edge=False,deep=False):
        """Floating terraced plinth. The blueprint strictly limits the carve depth."""
        self.cut(x,z)
        self.s(x,y,z,tile)
        self.s(x,y-1,z,base)
        self.s(x,y-2,z,BL if edge else DB)
        if edge or deep:self.s(x,y-3,z,CU if edge else BL)
        if deep:self.s(x,y-4,z,BP)
    def sign(self,x,y,z,face,lines,action='',wood='birch',color='black',glow=False):
        assert len(lines)<=4
        assert (x,y,z) not in self.signs,((x,y,z),lines)
        assert color in COLORS
        self.s(x,y,z,put_facing(wood+'_wall_sign',face))
        self.signs[x,y,z]=Sign((x,y,z),face,action,tuple(lines)+('',)*(4-len(lines)),color,glow)
        if action.startswith('jump|'):
            tx,ty,tz=map(int,action.split('|')[1:4])
            self.targets.add((tx,ty,tz))
    def post(self,x,y,z,face,lines,action='',mat=BL,cap=SL,wood='birch',color='black',glow=False):
        """y is the floor. x,z is the column supporting the outward-facing sign."""
        dx,dz=DIRS[face]
        self.box(x,y+1,z,x,y+2,z,mat)
        self.s(x,y+3,z,cap)
        self.s(x,y+4,z,slab('polished_blackstone'))
        self.sign(x+dx,y+2,z+dz,face,lines,action,wood,color,glow)
    def mark(self,x,z,name,side='right'):
        self.notes.append((x,z,name,side))
    def scope(self,label,x,z,X,Z,y=108):
        self.sites.append((label,x,z,X,Z,y))
    def record(self,site,x,z,x2,z2,shift,accept):
        self.caches.append((site,x,z,x2,z2,shift,accept))
    def tag_spawn(self):
        x,y,z=SPAWNS[self.world]
        self.s(x,y-2,z,'lodestone')
    def validate(self):
        for sg in self.signs.values():
            x,y,z=sg.xyz;dx,dz=DIRS[sg.face]
            assert self.get(x,y,z).split('[')[0].endswith('_wall_sign'),(sg,self.get(x,y,z))
            assert self.get(x-dx,y,z-dz) not in (AIR,'iron_bars','water'),('missing backing',sg)
            assert max(len(line.encode('utf8')) for line in sg.lines)<=29,sg
        for x,y,z in self.targets:
            assert self.get(x,y,z)==self.get(x,y+1,z)==AIR,('obstructed arrival',self.world,(x,y,z),self.get(x,y,z),self.get(x,y+1,z))
            assert self.get(x,y-1,z)!=AIR,('no floor',self.world,(x,y,z))
        for pos in self.blocks:
            assert self.blocks[pos]
        for x,y,z in self.gates:
            assert self.get(x,y,z).endswith('_pressure_plate')
    def stats(self):
        n=len(self.blocks)
        print(self.world,'columns',n,'chunks',len({(x//16,z//16) for x,z in self.blocks}),
              'blocks',sum(b!=AIR for col in self.blocks.values() for b in col.values()),
              'signs',len(self.signs),'arrivals',len(self.targets))
        for site,x1,z1,x2,z2,dy,accept in self.caches:
            studied=0;matches=0;exact=0
            for x,z,h,b,m in Site(site).cells((x1,z1,x2,z2)):
                if not accept(x,z,h,b,m):continue
                if not (st:=oldstate(b,m)): continue
                studied+=1
                col=self.blocks.get((x,z),{})
                if col.get(h+dy-1)==st:
                    matches+=1
                    if all(i<=h+dy-1 or v==AIR for i,v in col.items()):exact+=1
            print(f'  {site}: reference voxels {studied}, kept XYZ + state {matches}, still highest {exact}')
    def underside(self,points,y,materials=(BL,CP,PO),length=15):
        """Octagonal inverted docking spurs."""
        for x,z in points:
            for h in range(length):
                r=max(1,4-h//3)
                for i,j in circle(x,z,r+.35):
                    if self.get(i,y-h,j)==AIR:
                        self.s(i,y-h,j,materials[1] if h in (3,8,12) else materials[h%2*2])
            self.s(x,y-length,z,SL)
            self.s(x,y-length-1,z,'end_rod[facing=down]')
    def planter(self,x,y,z,X,Z,mat='mud_bricks',flower='azure_bluet'):
        for i,j in area(x,z,X,Z): self.s(i,y+1,j,mat)
        for i,j in area(x,z,X,Z):
            self.s(i,y+2,j,leaf('flowering_azalea' if (i+j)%4==0 else 'azalea'))
    def tree(self,x,y,z,height=5,species='azalea',trunk='oak_log'):
        """Compact hand-shaped crown with a high canopy and sightlines beneath."""
        self.box(x,y+1,z,x,y+height,z,trunk)
        for i,j,dy in [(-1,0,0),(1,0,-1),(0,-1,-1),(0,1,0)]:
            self.s(x+i,y+height+dy,z+j,trunk)
            if (x+i+z+j)%2:
                self.s(x+2*i,y+height+dy,z+2*j,trunk)
        for n,r in [(-1,2.1),(0,3.2),(1,3.1),(2,2.4),(3,1.25)]:
            for i,j in circle(x,z,r):
                h=y+height+n
                if self.get(i,h,j)!=AIR:continue
                if hypot(i-x,j-z)>r-.6 and self.random.random()<.27:continue
                choice=species
                if choice=='azalea' and self.random.random()<.36:choice='flowering_azalea'
                self.s(i,h,j,leaf(choice))
    def bollard(self,x,y,z,mat=CH,cap=OC,h=3):
        self.s(x,y+1,z,mat)
        if h>2:self.box(x,y+2,z,x,y+h-1,z,'polished_basalt')
        self.s(x,y+h,z,cap)
        self.s(x,y+h+1,z,slab('polished_blackstone'))
    def kiosk(self,x,y,z,h=2):
        self.box(x,y+1,z,x,y+h,z,CH)
        self.s(x,y+h+1,z,SL)
        self.s(x,y+h+2,z,'lightning_rod')
    def beacon(self,x,y,z,trim=GO,light=SL,high=8):
        # A luminous obelisk, without a beacon BE that can apply effects.
        self.s(x,y+1,z,trim)
        self.s(x,y+2,z,light)
        self.box(x,y+3,z,x,y+high,z,'tinted_glass')
        for i,j in DIRS.values():
            self.box(x+i,y+1,z+j,x+i,y+high-1,z+j,trim)
            self.s(x+i,y+high,z+j,light)
            self.s(x+i,y+high+1,z+j,'end_rod')
        self.s(x,y+high+1,z,trim)
        self.s(x,y+high+2,z,light)
        self.s(x,y+high+3,z,'lightning_rod')

def oldstate(b,m):
    """Compatibility map for observed block IDs. Uncertain or dangerous blocks are replaced."""
    if b==1 and m==6:return "polished_andesite"
    if b==35:return COLORS[m]+'_wool'
    if b==203:return stair('purpur',['east','west','south','north'][m%4],m>=4)
    if b==159:return COLORS[m]+'_terracotta'
    if b==95:return COLORS[m]+'_stained_glass'
    if b==155:return {0:QB,1:QC,2:QP,3:'quartz_pillar[axis=x]',4:'quartz_pillar[axis=z]'}.get(m)
    if b==168:return ['prismarine',PB,PR][m%3]
    if b in (44,126,205):
        if b==44:t=['smooth_stone','sandstone','oak','cobblestone','brick','stone_brick','nether_brick','quartz'][m%8]
        elif b==126:t=['oak','spruce','birch','jungle','acacia','dark_oak'][m%6 if m%8>5 else m%8]
        else:t='purpur'
        return slab(t,m>=8)
    if b==5:return [OA,SP,'birch_planks','jungle_planks',AC,DA][m%6]
    if b in (156,163,164,109,128):
        return stair({156:'quartz',163:'acacia',164:'dark_oak',109:'stone_brick',128:'sandstone'}[b],['east','west','south','north'][m%4],m>=4)
    if b==24:return ['sandstone','chiseled_sandstone','cut_sandstone'][m%3]
    if b==98:return [S,'mossy_stone_bricks','cracked_stone_bricks',CH][m%4]
    if b==170:return 'hay_block' if not m else 'hay_block[axis='+('x' if m==4 else 'z')+']'
    # Lamp is a visual remnant, powered lamp blocks would extinguish on neighbor updates.
    return {1:'stone',4:'cobblestone',7:'bedrock',12:'sand',20:'glass',22:'lapis_block',41:GO,42:IR,
            45:'bricks',49:'obsidian',57:DI,78:'snow_block',89:GL,98:S,123:'redstone_lamp',124:OC,
            133:EM,152:'redstone_block',169:SL,173:'coal_block',174:'packed_ice',201:PU,
            202:PP,206:'end_stone_bricks'}.get(b)

def dump(cities, check=False):
    """Format UTC3. Sorted columns with inclusive RLE endpoints, then signs and plates."""
    palettes={b for c in cities for col in c.blocks.values() for b in col.values()}
    names=[AIR]+sorted(palettes-{AIR})
    idx={k:i for i,k in enumerate(names)}
    f=io.BytesIO()
    def n(fmt,*seq): f.write(struct.pack('>'+fmt,*seq))
    def string(s):
        raw=s.encode('utf-8');n('H',len(raw));f.write(raw)
    f.write(b'UTC3');n('H',len(names))
    for b in names:string(b)
    for c in cities:
        n('hhhI',*SPAWNS[c.world],len(c.blocks))
        for x,z in sorted(c.blocks):
            col=c.blocks[x,z]; low=min(col);high=max(col);ceiling=c.ceiling.get((x,z),high)
            n('hhhhh',x,z,low,high,max(high,ceiling))
            last=low-1
            for state,run in groupby(col.get(y,AIR) for y in range(low,high+1)):
                last+=sum(1 for _ in run);n('hH',last,idx[state])
        n('H',len(c.signs))
        for pos,sg in sorted(c.signs.items()):
            n('hhh?',*pos,sg.glow);string(sg.color);string(sg.action)
            for line in sg.lines:string(line)
        n('H',len(c.gates))
        for pos,action in sorted(c.gates.items()):
            n('hhh',*pos);string(action)
    payload=gzip.compress(f.getvalue(),compresslevel=9,mtime=0)
    path=RES/'cities.utc'
    if check:
        assert gzip.decompress(path.read_bytes())==f.getvalue(), 'cities.utc differs from the generated plan'
    else:
        RES.mkdir(parents=True,exist_ok=True)
        path.write_bytes(payload)
    print('palette',len(names),'raw',len(f.getvalue()),'compressed',len(payload))
