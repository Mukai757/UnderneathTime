"""Asset lint, model-state coverage, AABB and oriented plane tests, stdlib + Pillow."""
from __future__ import annotations

import itertools
import json
import math
from shape import *

AXES={'north':(2,-1),'south':(2,1),'up':(1,1),'down':(1,-1),'west':(0,-1),'east':(0,1)}
EPS=1e-6


def sub(a,b):return tuple(x-y for x,y in zip(a,b))
def dot(a,b):return sum(x*y for x,y in zip(a,b))
def normalize(x):
    length=math.sqrt(dot(x,x));return tuple(i/length for i in x)


def transform(value,rot,is_vector=False):
    if not rot:return tuple(value)
    i='xyz'.index(rot['axis']);a=(i+1)%3;b=(i+2)%3
    origin=(0,0,0)if is_vector else rot['origin']
    basis=list(sub(value,origin))
    c=math.cos(math.radians(rot['angle']));s=math.sin(math.radians(rot['angle']))
    basis[a],basis[b]=basis[a]*c-basis[b]*s,basis[a]*s+basis[b]*c
    return tuple(x+y for x,y in zip(origin,basis))


def bounds(parts):
    corners=[]
    for e in parts:
        corners.extend(transform(v,e.get('rotation'))for v in itertools.product(*zip(e['from'],e['to'])))
    return [min(p[i]for p in corners)for i in range(3)]+[max(p[i]for p in corners)for i in range(3)]


def planes(part):
    rot=part.get('rotation')
    for face in part['faces']:
        axis,s=AXES[face]; normal=[0,0,0];normal[axis]=s
        n=transform(normal,rot,True)
        spans=list(zip(part['from'],part['to']))
        spans[axis]=[spans[axis][1 if s==1 else 0]]
        corners=[transform(v,rot) for v in itertools.product(*spans)]
        tangents=[normalize(sub(corners[i],corners[0]))for i in (1,2)]
        # Same-facing parallel planes only; touching opposite interior faces are fine.
        key=tuple(round(t,5)for t in (*n,dot(n,corners[0])))
        yield key,face,corners,tangents


def overlaps(a,b):
    ca,ta=a;cb,tb=b
    for axis in ta+tb:
        pa=[dot(p,axis) for p in ca];pb=[dot(p,axis)for p in cb]
        if min(max(pa),max(pb))-max(min(pa),min(pb))<=EPS:return False
    return True


def collisions(parts):
    grouped={}
    for i,part in enumerate(parts):
        for axis,face,corners,tangent in planes(part):
            others=grouped.setdefault(axis,[])
            for j,other in others:
                if overlaps(other,(corners,tangent)):yield i,j,face
            others.append((i,(corners,tangent)))


def required():
    result={'brass_casing','bottom','conduit','dark_machine','deep_time_ore','timesand_ore','void_ore','rift_glass',
            'obsidian_bricks','chronoplasm_flow','chronoplasm_still','chronostice','chronostice_ripe','station_clock','star_inlay'}
    for k in ENGINES:
        result.update(k+'_'+s for s in ('face','side','top','face_on'))
    return result


def validate(pack,show=False):
    assert len(ENGINES)==26 and len(set(BLOCKS))==39
    assert required()<=set(pack.png)
    assert len(required())==119
    assert {p.split('/')[-1]for p in pack.json if p.startswith('blockstates/')}==set(BLOCKS)
    assert {p.split('/')[-1]for p in pack.json if p.startswith('models/item/')}==set(BLOCKS)-{'chronoplasm'}
    def resolve(r):
        assert r.startswith(NS)and ('models/block/'+r.removeprefix(NS)) in pack.json,r
        return r.removeprefix(NS)
    def image(r):
        assert r.startswith(NS)and r.removeprefix(NS) in pack.png,r
        return r.removeprefix(NS)
    used={'chronoplasm_flow'}
    reached=set()
    for k in BLOCKS:
        state=pack.json['blockstates/'+k]
        if k=='conduit':
            parts=state['multipart']
            assert len(parts)==7
            assert all(any(x.get('when')=={d:'true'}for x in parts)for d in ALL)
            for x in parts:reached.add(resolve(x['apply']['model']))
            for n in range(64):
                enabled=[d for i,d in enumerate(ALL) if n&(1<<i)]
                assert len([p for p in parts if not p.get('when')or next(iter(p['when']))in enabled])==1+n.bit_count()
        else:
            variants=state['variants']
            reached.update(resolve(v['model'])for v in variants.values())
            if k in ENGINES:
                assert len(variants)==8
                for n,d in enumerate(SIDES):
                    for flag,on in [('true','_on'),('false','')]:
                        v=variants['facing='+d+',lit='+flag]
                        assert v['y']==n*90 and resolve(v['model'])==k+on
            elif k=='chronostice':assert set(variants)=={'ripe=true','ripe=false'}
            else:assert set(variants)=={''}
    assert reached=={p.split('/')[-1]for p in pack.json if p.startswith('models/block/')}
    conflicts=[];total=count=0;stats={}
    for path,model in pack.json.items():
        if not path.startswith('models/'):continue
        k=path.split('/')[-1]
        if model.get('parent','').startswith('underneathtime:'):
            assert resolve(model['parent'])==k
        palette=model.get('textures',{})
        used.update(image(t)for t in palette.values())
        if 'elements'not in model:continue
        parts=model['elements'];count+=len(parts)
        limits=bounds(parts)
        assert min(limits)>=-EPS and max(limits)<=16+EPS,(path,limits)
        if k in ('time_altar','pedestal'):assert abs(limits[4]-14)<EPS
        if k=='chronostice_ripe':assert limits[4]==14
        if k=='chronostice':assert limits[4]==9
        if k=='conduit_core':assert limits==[5,5,5,11,11,11]
        nfaces=sum(len(e['faces'])for e in parts)
        stats[k]=(len(parts),nfaces,limits[4])
        total+=nfaces
        for obj in parts:
            if 'rotation' in obj:
                rot=obj['rotation']
                assert rot['axis']in ('x','y','z') and rot['angle']in ANG
            assert all(a<b for a,b in zip(obj['from'],obj['to']))
            for direction,face in obj['faces'].items():
                assert direction in ALL and face['texture'].startswith('#')and face['texture'][1:]in palette
                uv=face['uv']
                assert len(uv)==4 and 0<=min(uv) and max(uv)<=16 and uv[0]!=uv[2] and uv[1]!=uv[3],(path,uv)
                assert face.get('rotation',0)in (0,90,180,270)
                if 'cullface'in face:
                    axis,sgn=AXES[direction];assert 'rotation'not in obj
                    assert obj['from'if sgn<0 else 'to'][axis]==(0 if sgn<0 else 16)
                if 'forge_data'in face:
                    assert 0<=face['forge_data']['block_light']<=15
                    assert 0<=face['forge_data']['sky_light']<=15
        hits=list(collisions(parts))
        if hits:conflicts.append((path,hits))
    if show:
        for k,v in conflicts:
            if not k.endswith('_on'):print('Same plane',k,v[:15])
        print('Unreferenced',set(pack.png)-used)
        print('Heaviest pieces',sorted(stats.items(),key=lambda kv:kv[1][1],reverse=True)[:4])
    assert not conflicts,conflicts[:1]
    assert not set(pack.png)-used
    assert all(k+'_face_on'in pack.anim for k in ENGINES)
    for k,img in pack.png.items():
        w,h=img.size
        assert w in (16,32,64) and h%w==0
        assert (h>w)==(k in pack.anim)
        assert img.getbbox(),k
        if h>w:
            key=pack.anim[k]['animation']
            assert key['frametime']>0 and type(key['interpolate'])is bool
            frames=[img.crop((0,i*w,w,(i+1)*w)).tobytes()for i in range(h//w)]
            assert len(set(frames))==len(frames),(k,len(set(frames)),len(frames))
    assert len({pack.png[k+'_face'].tobytes() for k in ENGINES})==26
    assert len({pack.png[k+'_top'].tobytes() for k in ENGINES})==26
    print('Verified',len(BLOCKS),'blockstates,',len(reached),'block models,',len(BLOCKS)-1,'item models,',
          len(pack.png),'textures,',len(pack.anim),'animations,',count,'boxes,',total,'faces.')


def readback(pack,root=ASSETS):
    for rel,data in pack.json.items():
        assert json.loads((root/(rel+'.json')).read_text('utf8'))==data,rel
    for key,img in pack.png.items():
        file=root/'textures/block'/(key+'.png')
        with Image.open(file)as actual:
            assert img.size==actual.size and img.mode==actual.mode and img.tobytes()==actual.tobytes(),key
        meta=file.with_suffix('.png.mcmeta')
        if key in pack.anim:assert json.loads(meta.read_text('utf8'))==pack.anim[key]
        else:assert not meta.exists(),meta
    print('On-disk references, PNG pixels and animation metadata match the generator.')
