"""Public offer book. Decimal values denote elapsed seconds, counts are per click."""
from blueprint import *
@dataclass(frozen=True)
class Offer:
    key:str
    label:str
    amount:int
    seconds:int
    mode:str='buy'
    legacy:bool=False
    @property
    def registry(self):
        return self.key if ':' in self.key else 'minecraft:'+self.key
    @property
    def cost(self):
        d,t=divmod(self.seconds,86400);h,t=divmod(t,3600);m,s=divmod(t,60)
        return ''.join(str(i)+u for i,u in zip((d,h,m,s),'天时分秒') if i)
    @property
    def sign(self):
        name='[TimeBuy]' if self.mode=='buy' else '[TimeSell]'
        return (name,f'{self.label}×{self.amount}',('旧价 ' if self.legacy else '')+('购入' if self.mode=='buy' else '售出'),self.cost)
    @property
    def action(self):
        return '|'.join((self.mode,self.registry,str(self.amount),str(self.seconds)))

# Resale is restricted to vanilla commodities. Amounts are per posted lot.
OFFERS={o.key.split(':')[-1]:o for o in (
    Offer('cobblestone','圆石',64,732,legacy=True),
    Offer('dark_oak_log','深色橡木',64,54000,legacy=True),
    Offer('acacia_log','金合欢',64,54000,legacy=True),
    Offer('bone','骨头',64,90000,legacy=True),
    Offer('ender_pearl','末影珍珠',16,432000,legacy=True),
    Offer('bread','面包',8,600),
    Offer('torch','火把',32,480),
    Offer('glass','玻璃',32,1200),
    Offer('flower_pot','花盆',4,300),
    Offer('sea_lantern','海晶灯',8,7200),
    Offer('amethyst_shard','紫水晶碎片',16,2400),
    Offer('copper_ingot','铜锭',16,1800),
    Offer('paper','纸',24,1200),
    Offer('string','线',16,1200),
    Offer('leather','皮革',8,2400),
    Offer('underneathtime:time_fragment','时间碎片',4,1800),
    Offer('underneathtime:brass_plate','黄铜压板',4,3600),
    Offer('coal','煤炭',16,180,'sell'),
    Offer('raw_iron','粗铁',8,480,'sell'),
    Offer('raw_gold','粗金',8,900,'sell'),
    Offer('redstone','红石粉',32,300,'sell'),
    Offer('emerald','绿宝石',8,600,'sell'),
    Offer('lapis_lazuli','青金石',32,300,'sell'),
    Offer('quartz','石英',16,300,'sell'),
    Offer('diamond','钻石',1,1800,'sell'),
)}
def offer(c,x,y,z,face,key):
    o=OFFERS[key]
    c.sign(x,y,z,face,o.sign,o.action,'birch' if o.mode=='buy' else 'bamboo')

def shuttle(c,x,y,z,face,kind,subtitle='',mat=BL):
    if kind=='travel':
        lines=('◆ 中转站 ◆',subtitle,'右键看航线','各界共用')
    elif kind=='field':
        lines=('◇ 出城 ◇',subtitle,'免费到野外','右键启程')
    else: raise ValueError(kind)
    c.post(x,y,z,face,lines,kind,mat,SL if kind=='travel' else OC,'dark_oak','cyan' if kind=='travel' else 'yellow',True)

def kiosk(c,x,y,z,face,buy,sell=False):
    """One-sided counter, sign centers at three-block intervals."""
    dx,dz=DIRS[face]
    assert len(buy)%2==1
    for i,key in enumerate(buy):
        offset=(i-len(buy)//2)*3
        px,pz=x+offset*abs(dz),z+offset*abs(dx)
        mx,mz=abs(dz),abs(dx)
        for j in [-1,0,1]:
            k,l=px+j*mx,pz+j*mz
            c.s(k,y+1,l,PO if not j else BL)
            c.s(k,y+2,l,CC if sell else CU)
            c.s(k,y+3,l,SL if j==0 else (PB if sell else CP))
            c.s(k,y+4,l,slab('polished_blackstone'))
            c.s(k+dx,y+1,l+dz,slab('polished_blackstone',True))
        offer(c,px+dx,y+2,pz+dz,face,key)
