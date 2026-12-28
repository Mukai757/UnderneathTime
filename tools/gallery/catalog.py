"""The illustrated collection, read directly from the project's own game assets.

Neither a game installation nor a profile is needed. The JSON consumed by the
browser has the same boxes, per-face UVs, rotations and animation sheets as the
resource pack. Only material and face names are interned for the offline page.
"""
from __future__ import annotations

from collections import Counter, defaultdict
from functools import lru_cache
from pathlib import Path
from base64 import b64encode
from types import SimpleNamespace
import re
import sys
import json
import runpy
from PIL import Image

HERE=Path(__file__).resolve().parent
MOD=HERE.parents[1]
ASSET=MOD/'src/main/resources/assets/underneathtime'
TOOLS=HERE.parent
sys.path[:0]=[str(TOOLS/'atlas'),str(TOOLS/'lunarblocks')]
from artbook import as_uri
from preview import stage
from shape import ENGINES

ALMANAC=runpy.run_path(str(TOOLS/'atlas/build.py'))
SIDES=('north','east','south','west','up','down')
RELICS=('astrolabe','liber','eternity','time_crystal','star_core','void_crystal',
        'hourglass_1','hourglass_2','hourglass_3','time_wand','phase_wand')
ARMS=('gear_sword','gear_pickaxe','gear_rift_dagger','gear_void_dagger')
SITES=('time_altar','pedestal','chronostice','conduit','rift_glass','star_inlay',
        'station_clock','brass_casing','obsidian_bricks','timesand_ore','deep_time_ore','void_ore')
UT='underneathtime:'
TAB={'relics':'圣物','arms':'武装','machines':'工坊','sites':'遗珍','sprites':'物品'}
# Small exhibition labels. Descriptions and fabrication details are sourced
# independently from the live language bundle, recipe data and recipe tables.
VERSES={
    'astrolabe':'转过最外一道金环，黎明就和深夜对上了刻度。',
    'liber':'翻到空白的那一页，纸上有一行明天才会写下的字。',
    'eternity':'最后一颗星熄灭以后，仍有一处微小的脉搏。',
    'star_core':'剥开长夜的外壳，里面还藏着一缕赤金的光。',
    'time_crystal':'把散落的秒针捡起来，封在一颗冰蓝的晶体里。',
    'void_crystal':'透过紫色的切面，能看见末地的岛屿倒悬在天上。',
    'hourglass_1':'第一粒沙落下前，记得先许一个很短的愿望。',
    'hourglass_2':'银框锁住了流沙，也锁住了黄昏前的一个小时。',
    'hourglass_3':'雾紫的沙丘积成一夜。倒转它，天就快亮了。',
    'time_wand':'杖尖一声清响，追兵的脚步在冰蓝月色中缓下来。',
    'phase_wand':'隔着一道峡谷，杖尖已经碰到了彼岸的草叶。',
    'gear_sword':'剑脊分开两道光。一道落在此刻，一道落在上一秒。',
    'gear_pickaxe':'岩层里传来轻微回声，那是另一条矿脉的方向。',
    'gear_rift_dagger':'羽翼般的短刃划过去，伤口比脚步先抵达。',
    'gear_void_dagger':'握紧刃柄。再睁眼，刚才站过的地方已在身后。',
    'time_altar':'把四件供物交给四方的夜色，中央的刻线会逐一亮起。',
    'pedestal':'石台上空着的一小块地方，刚好能盛住一份愿望。',
    'chronostice':'午夜之前，花瓣先记住了下一轮月相。',
    'second_producer':'最小的刻度是一滴水。第一滴落进银槽时，工坊醒了。',
    'minute_producer':'短针走过一格，塔外正好飘过一小片云。',
    'hour_producer':'沙漏两端各有一座小小的金山，轮流升起，又轮流落下。',
    'day_producer':'金色的日盘留在机匣正面，到了夜晚也不肯落下。',
    'month_producer':'石框托起一轮新月，弯钩里悬着一颗蓝星。',
    'year_producer':'外环已绕过四季，正中的星还停在最初的位置。',
    'space_producer_0':'给第一簇火苗留一条缝，就有了第一座炉膛。',
    'space_producer_1':'两点金光越过炉沿，像一列刚驶出隧道的车。',
    'space_producer_2':'火的颜色渐渐变浅，倒映在两侧的石壁上。',
    'space_producer_3':'热浪掀开了第一层冷雾。炉膛深处还有一层。',
    'space_producer_4':'炉心收拢了焰尖，把热量藏进一圈细亮的刻痕里。',
    'space_producer_5':'最后一座炉子点燃的时候，远远望去，像一扇开在天上的窗。',
    'sundial':'晴天时，斜针的影子是工坊里最安静的指针。',
    'metronome':'石台上的摆锤一来一回，连远处的钟声也跟上了拍子。',
    'time_pulverizer':'两根辊轴咬住晶簇。一小片夜色散成了砂。',
    'alloy_press':'压头落下，铜片上留住了第一圈光。',
    'paradox_furnace':'掌炉人总在开炉前抛一枚硬币，听它有没有落地。',
    'reverse_furnace':'从火焰的尽头往回看，原料还完整地躺在起点。',
    'star_loom':'细丝在星光里交错，梭子每次折返，都带回一点夜色。',
    'spindle':'两条轨道从相反的方向转来，在中心相遇。',
    'rift_miner':'钻头朝向脚下，指针却指着一片遥远的星群。',
    'time_binder':'旧工具上磨去的刻痕，沿着书页的纹路重新显出来。',
    'time_shop':'天平的一边放着矿石，另一边落下了几粒时间。',
    'relay_station':'两座相隔一整个世界的站台，等着同一声铃响。',
    'clock_tower':'钟声传过石阶。离开这座塔的人，都忍不住回头看一眼。',
    'distiller':'玻璃颈上凝出两滴露。一滴藏着昨日，一滴映着明日。',
    'conduit':'沿着发亮的细线，可以一路找到工坊的心脏。',
    'rift_glass':'站在窗前，会看见玻璃边缘藏着一圈极细的星光。',
    'star_inlay':'工匠在石板的中心嵌进一颗星，给站台标出四角。',
    'station_clock':'钟盘绕完十二个刻度，还有一刻留给迷路的人。',
    'brass_casing':'金属只露出极薄的一道边，衬着月白色的石面。',
    'obsidian_bricks':'看起来最暗的砖，能托住最明亮的星仪。',
    'timesand_ore':'在普通的石纹之间，找一道不随火把摇曳的光。',
    'deep_time_ore':'出了最后一条矿道，深色的岩壁里仍有一点亮。',
    'void_ore':'岛屿的影子下，紫色晶脉连成了一片小小的夜空。'
}
OTHER={
    'gear_sword':'可在刻盘中装入战斗模块的长剑。',
    'gear_pickaxe':'可在刻盘中装入采掘模块的镐。',
    'gear_helmet':'守时者套装的头盔。可在刻盘中装入适配模块。',
    'gear_chestplate':'守时者套装的胸甲。可在刻盘中装入适配模块。',
    'gear_leggings':'守时者套装的护腿。可在刻盘中装入适配模块。',
    'gear_boots':'守时者套装的战靴。可在刻盘中装入适配模块。'
}

def text(p):return p.read_text(encoding='utf8')
def read(p):return json.loads(text(p))
def compact(data):return json.dumps(data,ensure_ascii=False,separators=(',',':'))
def at(src):
    assert src.startswith(UT) and re.fullmatch(r'[a-z_0-9/]+',src[len(UT):]),src
    return src[len(UT):]

def model(file):return read(ASSET/'models'/(file+'.json'))


@lru_cache(maxsize=None)
def sprite(id):
    path=ASSET/'textures'/(id+'.png')
    with Image.open(path)as im:
        return im.convert('RGBA')


class Library:
    def __init__(self):
        self.images=[]
        self.codes={}
        self.meshes={}

    def tex(self,id):
        if id in self.codes:return self.codes[id]
        path=ASSET/'textures'/(id+'.png')
        w,h=sprite(id).size
        assert w>0 and h%w==0 and h<=2048,id
        speed,fade=0,False
        if h>w:
            meta=read(path.with_suffix('.png.mcmeta'))['animation']
            assert set(meta)<={'frametime','interpolate'},id
            speed,fade=meta.get('frametime',1),meta.get('interpolate',False)
            assert speed>0
        image={'id':id,'url':'data:image/png;base64,'+b64encode(path.read_bytes()).decode('ascii'),
               'w':w,'n':h//w,'t':speed,'blend':fade}
        i=len(self.images);self.images.append(image);self.codes[id]=i
        return i

    def geometry(self,file,body):
        if file in self.meshes:return file
        materials=body['textures']
        output=[]
        for el in body['elements']:
            start,end=el['from'],el['to']
            assert all(-16<=x<y<=32 for x,y in zip(start,end)),(file,start,end)
            turn=el.get('rotation',{})
            spin=None
            if turn:
                assert not turn.get('rescale',False)
                spin=[*turn['origin'],'xyz'.index(turn['axis']),turn['angle']]
            faces=[]
            for name,face in el['faces'].items():
                tex=face['texture']
                for _ in range(4):
                    if tex.startswith('#'):tex=materials[tex[1:]]
                    else:break
                tile=self.tex(at(tex))
                uv=face['uv']
                assert len(uv)==4 and all(0<=u<=16 for u in uv)
                n=face.get('rotation',0)
                lit=max(face.get('forge_data',{}).get(k,0) for k in ('block_light','sky_light'))
                assert 0<=lit<=15 and n in (0,90,180,270)
                faces.append([SIDES.index(name),tile,*uv,n//90,lit])
            output.append([*start,*end,spin,int(el.get('shade',True)),faces])
        assert output
        self.meshes[file]=output
        return file

    def thumbnail(self,body,az,el,wide):
        mats={}
        for id in body['textures'].values():
            if id.startswith('#'):continue
            k=id.removeprefix('underneathtime:block/')
            mats[k]=sprite(at(id))
        im=stage(body,SimpleNamespace(png=mats),frame=0,az=az,el=el,size=268,scale=1/wide)
        box=im.getbbox()
        assert box and min(box[:2])>0 and max(box[2:])<268,box
        obj=im.crop(box)
        obj.thumbnail((128,128),Image.Resampling.LANCZOS)
        thumb=Image.new('RGBA',(132,132))
        thumb.alpha_composite(obj,((132-obj.width)//2,(132-obj.height)//2))
        return as_uri(thumb,lossless=True,method=4)

    def form(self,key,slot,file,src,az,el,wide,label):
        body=src.get('base',src)
        mesh=self.geometry(file,body)
        thumb=self.thumbnail(body,az,el,wide)
        return dict(mesh=mesh,icon=thumb,label=label,az=az,el=el)

    def objects(self,k):
        raw=model('item/'+k)
        cards=[]
        if k in RELICS:
            assert raw.get('loader')=='forge:separate_transforms'
            paper=raw['perspectives']['gui']
            pose=(22,14,25)
            if k=='liber':pose=(21,15,25)
            elif k in ('phase_wand','time_wand'):pose=(21,11,29)
            elif k.startswith('hourglass_'):pose=(27,16,24)
            elif k in ('eternity','astrolabe','star_core'):pose=(33,18,23)
            cards.append(self.form(k,0,'item/'+k,raw,*pose,'手持'))
            paper=at(paper['textures']['layer0'])
        elif k in ARMS:
            paper=at(raw['textures']['layer0'])
            second=at(raw['overrides'][0]['model'])
            assert second=='item/'+k+'_active'
            alt=model(second)
            for ix,(file,src) in enumerate((('item/'+k,raw),(second,alt))):
                cards.append(self.form(k,ix,file,src,202,12,26,('常态','激活')[ix]))
        else:
            paper=at(raw['textures']['layer0'])
        images=[self.tex(paper)]
        if raw.get('overrides'):
            next_model=model(at(raw['overrides'][0]['model']))
            images.append(self.tex(at(next_model['textures']['layer0'])))
        return cards,images

    def block(self,k):
        if k=='conduit':
            # This is the six-way item representation used by the mod itself.
            return [self.form(k,0,'item/conduit',model('item/conduit'),33,24,30,'六面连接')]
        state=read(ASSET/'blockstates'/(k+'.json'))['variants']
        if k in ENGINES:
            forms=[(at(state['facing=north,lit='+s]['model']),label) for s,label in
                   [('false','待机'),('true','运转')]]
        elif k=='chronostice':
            forms=[('block/chronostice','幼株'),('block/chronostice_ripe','盛放')]
            assert {at(s['model'])for s in state.values()}=={f for f,_ in forms}
        else:
            files=set(at(s['model'])for s in state.values())
            assert len(files)==1
            forms=[(files.pop(),'原貌')]
        pose=(32,24,33)
        if k in ('time_altar','pedestal'):pose=(31,36,34)
        if k=='chronostice':pose=(10,7,27)
        return [self.form(k,i,file,model(file),*pose,name) for i,(file,name) in enumerate(forms)]


def make():
    def info(prefix):
        return {k.split('.')[-1]:v for k,v in loc.items() if re.fullmatch(prefix+r'\.underneathtime\.[a-z_0-9]+',k)}

    loc=read(ASSET/'lang/zh_cn.json')
    item=info('item');blocks=info('block')
    assert len(item)==106 and set(blocks)==set(SITES+ENGINES+('chronoplasm',))
    names={**item,**blocks}
    names.update({k:v[0]for k,v in read(TOOLS/'atlas/vanilla.json').items()})
    archive=read(TOOLS/'atlas/notes.json')
    entry=defaultdict(list)
    for r in [*ALMANAC['crafting'](),*ALMANAC['processing'](),*ALMANAC['rites']()]:
        key=r['out']
        if key.startswith('minecraft:'):continue
        where={'craft':'工作台','mill':names.get(r.get('station')),'rite':'仪式「'+r.get('name','')+'」'}[r['t']]
        mats=[[k,names[k],n] for k,n in r['mat'].items()]
        entry[key].append(dict(where=where,mats=mats,count=r['n']))
    relics=text(MOD/'src/main/java/cn/mukai/underneathtime/Relics.java')
    caps=dict(re.findall(r'case "(hourglass_[123]|grand_watch|wristwatch)"\s*->\s*(\d+)',relics))
    assert len(caps)==5
    graph=defaultdict(set)
    for k,rows in entry.items():
        for r in rows:
            for src,_,_ in r['mats']:graph[src].add(k)
    lib=Library()
    archive_ids=list(item)
    groups={
        'relics':list(RELICS),'arms':list(ARMS),'machines':list(ENGINES),
        'sites':list(SITES),'sprites':archive_ids
    }
    hats=list(dict.fromkeys([*RELICS,*ARMS,*ENGINES,*SITES,*archive_ids]))
    index={}
    for k in hats:
        tip=loc.get('tip.underneathtime.'+k)or loc.get('item.underneathtime.'+k+'.tip') or OTHER.get(k)
        if k in caps:tip='可储存 '+format(int(caps[k]),',')+' 秒。潜行右击存入，平常右击取回。'
        desc=loc.get('jei.underneathtime.info.'+k,'')
        assert tip or desc,k
        tip=(tip or desc).replace('|','。')
        if tip[-1]not in '。！？':tip+='。'
        category=next(c for c,items in groups.items() if k in items)
        if k in blocks:forms,papers=lib.block(k),[]
        else:forms,papers=lib.objects(k)
        relations=sorted((v for v in graph[k] if v in hats and v!=k),key=hats.index)
        index[k]=dict(title=names[k],home=category,tip=tip,verse=VERSES.get(k,''),
                      desc=desc if desc!=tip else '',sources=entry[k],links=relations,notes=archive.get(k,[]),
                      forms=forms,pixels=papers)
    assert len(index)==144 and len(lib.meshes)==84,len(lib.meshes)
    return dict(index=index,groups=groups,tabs=TAB,images=lib.images,meshes=lib.meshes)


def verify(db):
    index,meshes,images=db['index'],db['meshes'],db['images']
    assert {f['mesh']for e in index.values() for f in e['forms']}==set(meshes)
    counts=Counter()
    used=set()
    for tab in db['groups']:
        keys=db['groups'][tab]
        assert len(set(keys))==len(keys)
        for id in keys:
            e=index[id]
            assert e['tip'] and e['title']
            if tab=='sprites':assert e['pixels']
            else:assert e['forms']
            assert all(k in index for k in e['links'])
            for p in e['pixels']:used.add(p)
            for f in e['forms']:
                assert f['icon'].startswith('data:image/webp;')
    for file,boxes in meshes.items():
        counts['boxes']+=len(boxes)
        for box in boxes:
            assert len(box)==9 and box[8]
            for face in box[8]:
                counts['faces']+=1
                used.add(face[1])
    assert used==set(range(len(images)))
    counts.update(meshes=len(meshes),images=len(images),sheets=sum(i['n']>1 for i in images))
    return dict(counts)

if __name__=='__main__':
    db=make()
    print(verify(db))
    print('Embedded data:',len(compact(db).encode())//1024,'KiB')

