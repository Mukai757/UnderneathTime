"""Write Minecraft 1.20.1 models from boxes, explicit UVs and Forge face shading.

Texture names deliberately keep the original resource paths. +Y points up; the player
at the north face looks in the +Z direction. Angles use Minecraft's y-axis convention.
"""
from __future__ import annotations
from dataclasses import dataclass
from pathlib import Path
import json

from PIL import Image

HERE=Path(__file__).resolve().parent
ASSETS=HERE.parents[1]/'src/main/resources/assets/underneathtime'
NS='underneathtime:block/'
TOP='up'
DOWN='down'
SIDES=('north','east','south','west')
ALL=(*SIDES,'up','down')
COLLECTORS=tuple(n+'_producer' for n in ('second','minute','hour','day','month','year'))
BURNERS=tuple(f'space_producer_{i}' for i in range(6))
WORKS=('sundial','metronome','time_pulverizer','alloy_press','paradox_furnace','reverse_furnace',
       'star_loom','spindle','rift_miner','time_binder','time_shop','relay_station','clock_tower','distiller')
ENGINES=(*COLLECTORS,*BURNERS,*WORKS)
MUNDANE=('time_altar','pedestal','timesand_ore','deep_time_ore','void_ore','obsidian_bricks','brass_casing',
         'star_inlay','station_clock','rift_glass','chronostice','conduit','chronoplasm')
BLOCKS=(*ENGINES,*MUNDANE)
ANG=(0,22.5,45,-22.5,-45)
PLAIN='lun_moonstone'
SHADOW='lun_nightstone'
VEIL='lun_shadowstone'
AURUM='lun_gild'
STEEL='lun_silver'
AQUA='lun_flux'
FACET='lun_crystal'
ARMS='lun_shaft'
UV=(0,0,16,16)


def neat(x):
    return int(x) if x==int(x) else round(x,4)


@dataclass(frozen=True)
class Coat:
    name:str
    uv:tuple=(0,0,16,16)
    rot:int=0
    light:int=0


def tex(n,uv=UV,rot=0,light=0):
    if isinstance(n,Coat):
        return Coat(n.name,n.uv if uv==UV else uv,rot or n.rot,light or n.light)
    return Coat(n,uv,rot,light)


def band(i, start=0,end=16, light=0, rot=0):
    # Eight continuous strips on one 64×64 detail atlas.
    return Coat('lun_bands',(start,i*2,end,i*2+2),rot,light)


def rotation(y=45,x=8,z=8):
    return ('y',y,(x,8,z))


def back(box):
    x,y,z,u,v,w=box
    return (x,y,16-w,u,v,16-z)


class Model:
    def __init__(self,particle=SHADOW,layer=None):
        self.particle=particle
        self.layer=layer
        self.pieces=[]
        self.extra={}

    def box(self,b,mat=PLAIN,*,top=None,base=None,front=None,side=None,faces=None,skip=(),
            spin=None,shade=True,cull=False,light=0):
        lo,hi=b[:3],b[3:]
        assert len(b)==6 and all(-16<=v<=32 for v in b) and all(x<y for x,y in zip(lo,hi)),b
        el={'from':list(map(neat,lo)),'to':list(map(neat,hi))}
        if spin:
            axis,angle,origin=spin
            assert axis in ('x','y','z') and angle in ANG
            el['rotation']={'origin':list(map(neat,origin)),'axis':axis,'angle':angle,'rescale':False}
        if not shade:el['shade']=False
        values={face:mat for face in ALL}
        if top:values['up']=top
        if base:values['down']=base
        if front:values['north']=front
        if side:values.update(east=side,west=side)
        if faces:values.update(faces)
        for s in skip:values.pop(s,None)
        stored={}
        for face,value in values.items():
            if not value:continue
            coat=tex(value)
            q={'texture':coat.name,'uv':list(map(neat,coat.uv))}
            if coat.rot:q['rotation']=coat.rot
            if cull is True or (type(cull)in (tuple,set,list)and face in cull):
                q['cullface']=face
            lum=max(light,coat.light)
            if lum:q['forge_data']={'block_light':lum,'sky_light':lum,'ambient_occlusion':False}
            stored[face]=q
        assert stored,b
        el['faces']=stored
        self.pieces.append(el)
        return self

    def slab(self,y,h,inset,mat=PLAIN,top=None,**kwargs):
        return self.box((inset,y,inset,16-inset,y+h,16-inset),mat,top=top,**kwargs)

    def strip(self,x,y,z,w,h,d,mat=PLAIN,**kwargs):
        return self.box((x-w/2,y,z-d/2,x+w/2,y+h,z+d/2),mat,**kwargs)

    def panel(self,x1,y1,x2,y2,z,paint,depth=.25,edge=SHADOW,**kwargs):
        return self.box((x1,y1,z,x2,y2,z+depth),edge,front=paint,skip=('south',),**kwargs)

    def inset(self,y,d,mat,**kwargs):
        return self.box((d,y-.125,d,16-d,y,16-d),mat,skip=(*SIDES,'down'),**kwargs)

    def solid(self,mat,**kwargs):
        return self.box((0,0,0,16,16,16),mat,cull=True,**kwargs)

    def as_dict(self):
        keys={}
        elements=[]
        for raw in self.pieces:
            new={**raw,'faces':{}}
            for face,entry in raw['faces'].items():
                name=entry['texture']
                key=keys.setdefault(name,'m'+str(len(keys)))
                new['faces'][face]={**entry,'texture':'#'+key}
            elements.append(new)
        out={'parent':'minecraft:block/block','textures':{'particle':NS+self.particle,**{v:NS+k for k,v in keys.items()}},
             'elements':elements}
        if self.layer:out['render_type']='minecraft:'+self.layer
        out.update(self.extra)
        return out


class Pack:
    """Staging in memory makes generation independent of previous image contents."""
    def __init__(self):
        self.json={}
        self.png={}
        self.anim={}

    def image(self,key,source):
        assert key not in self.png,key
        self.png[key]=source if isinstance(source,Image.Image) else source.img

    def film(self,key,frames,frametime=4,interpolate=True):
        images=[a if isinstance(a,Image.Image) else a.img for a in frames]
        n=images[0].width
        assert len(images)>1 and all(img.size==(n,n)for img in images)
        strip=Image.new('RGBA',(n,n*len(images)))
        for i,frame in enumerate(images):strip.paste(frame,(0,n*i))
        self.image(key,strip)
        self.anim[key]={'animation':{'frametime':frametime,'interpolate':interpolate}}

    def model(self,key,model):
        path='models/block/'+key
        assert path not in self.json
        self.json[path]=model.as_dict()if isinstance(model,Model)else model

    def state(self,key,obj):
        assert key in BLOCKS and 'blockstates/'+key not in self.json
        self.json['blockstates/'+key]=obj

    def icon(self,key,template=None):
        assert key in BLOCKS and key!='chronoplasm'
        self.json['models/item/'+key]=template or {'parent':NS+key}

    def ordinary(self,key,obj,item=True):
        self.model(key,obj)
        self.state(key,{'variants':{'':{'model':NS+key}}})
        if item:self.icon(key)

    def machine(self,key,off,on):
        self.model(key,off)
        self.model(key+'_on',on)
        variants={}
        for active in (False,True):
            for angle,direction in enumerate(SIDES):
                variants['facing='+direction+',lit='+str(active).lower()]={'model':NS+key+('_on' if active else ''),'y':angle*90}
        self.state(key,{'variants':variants})
        self.icon(key)

    def dump(self,base=ASSETS):
        def write(path,encoded):
            path.parent.mkdir(parents=True,exist_ok=True)
            if not path.exists()or path.read_bytes()!=encoded:
                path.write_bytes(encoded)
        for k,obj in sorted(self.json.items()):
            destination=base/(k+'.json')
            # Keep equivalent state selectors / item aliases byte-for-byte unchanged.
            if destination.exists() and not k.startswith('models/block/'):
                if obj==json.loads(destination.read_text('utf-8')):continue
            if 'elements' in obj:
                header={a:b for a,b in obj.items()if a!='elements'}
                data=json.dumps(header,ensure_ascii=False,indent=2)[:-2]+',\n  "elements": [\n'
                data+=',\n'.join('    '+json.dumps(b,ensure_ascii=False,separators=(',',':'))for b in obj['elements'])+'\n  ]\n}'
            else:data=json.dumps(obj,ensure_ascii=False,indent=2)
            write(destination,(data+'\n').encode('utf-8'))
        from io import BytesIO
        for k,png in sorted(self.png.items()):
            stream=BytesIO();png.save(stream,format='PNG',compress_level=9)
            write(base/'textures/block'/(k+'.png'),stream.getvalue())
            if k in self.anim:
                data=json.dumps(self.anim[k],indent=2)+'\n'
                write(base/'textures/block'/(k+'.png.mcmeta'),data.encode('utf-8'))
        return len(self.json),len(self.png),len(self.anim)
