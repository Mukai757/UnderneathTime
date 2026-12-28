"""Build one offline browser index for the four isometric plates and the shop signs."""
from pathlib import Path
import json
import argparse
import runpy
import atlas
from blueprint import BASE,SPAWNS
from market import OFFERS
from generate import make

def payload():
    cities=make()
    pics=['01-mine-port','02-terrace','03-ring','04-orbit']
    viewports={}
    maps=[]
    for number,p in atlas.pages.items():
        town=cities[min(number,3)-1]
        spots=[]
        for idx,rect,angle,height in p['shots']:
            viewports[number,idx]=atlas.View(town,idx,rect,angle,height,1)
        for idx,x,z,dx,dz,title,note,y in p['spots']:
            v=viewports[number,idx]
            u,w=v.citypoint(x,z,y)
            spots.append(dict(name=title,note=note,x=x,z=z,px=round(u),py=round(w),mx=round(u+dx),my=round(w+dz)))
        maps.append(dict(id=number,title=p['title'],pic=pics[number-1]+'.png',sub=p['sub'],origin=p['origin'].replace('   /   ','  '),source=p['source'],accent=p['accent'],spots=spots))
    goods=[]
    for offer in OFFERS.values():
        entry=dict(title={'dark_oak_log':'深色橡木原木','acacia_log':'金合欢原木','quartz':'下界石英'}.get(offer.key,offer.label),
                   key=offer.registry,count=offer.amount,seconds=offer.seconds,old=offer.legacy,kind=offer.mode,shops=[])
        for city in cities:
            matching=[sg for sg in city.signs.values() if sg.action==offer.action]
            assert len(matching)<=1
            if not matching:
                entry['shops'].append(None);continue
            sign=matching[0]
            x,y,z=sign.xyz
            vx,vy=viewports[city.world,0].citypoint(x,z)
            entry['shops'].append(dict(x=x,y=y,z=z,px=round(vx),py=round(vy)))
        goods.append(entry)
    assert len(goods)==25 and sum(sum(v is not None for v in g['shops']) for g in goods)==45
    return {'maps':maps,'goods':goods}

def build(preview=None):
    template=(BASE/'tools'/'field_guide.html').read_text(encoding='utf-8')
    embed=runpy.run_path(str(BASE.parent/'tools/atlas/artbook.py'))['include']
    template=embed(template).replace('/*__LOCAL__SHEET__*/',(BASE/'tools'/'lunar_guide.css').read_text('utf-8'))
    # Original 1280x720 city views from our own client, in map order. Keep
    # the illustrated edition reproducible without a client, save or profile.
    photos=json.loads((BASE/'tools'/'sightings.json').read_text('utf-8'))
    assert len(photos)==3 and all(s.startswith('data:image/webp;base64,') for s in photos)
    template=template.replace('/*SIGHTINGS*/',json.dumps(photos,separators=(',',':')))
    assert template.count('/*ATLAS_JSON*/')==1
    data=payload()
    for m in data['maps']:
        assert (BASE/'guide'/m['pic']).is_file()
    source=template.replace('/*ATLAS_JSON*/',json.dumps(data,ensure_ascii=False,separators=(',',':')).replace('<','\\u003c'))
    path=BASE/'guide'/'三城导览.html'
    if preview:
        path=Path(preview)
        path.parent.mkdir(parents=True,exist_ok=True)
        source=source.replace('<head>','<head>\n<base href="'+(BASE/'guide').resolve().as_uri()+'/">')
    path.write_text(source,encoding='utf-8')
    print('Browser index:',path.name,'bytes',path.stat().st_size,'landmarks',sum(len(m['spots']) for m in data['maps']))

if __name__=='__main__':
    args=argparse.ArgumentParser()
    args.add_argument('--preview',type=Path,help='write a separate local proof page without changing any maps')
    build(args.parse_args().preview)
