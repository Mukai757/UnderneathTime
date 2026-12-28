"""Compose UT Folio from first-party linework. Writes only the requested output."""
from __future__ import annotations

import argparse
from hashlib import sha256
from io import BytesIO
import json
from pathlib import Path
from zipfile import ZipFile, ZipInfo, ZIP_DEFLATED

from PIL import Image
from pen import OUT
import pages
import workshop


def png(im):
    buf=BytesIO()
    im.save(buf, format='PNG', compress_level=9)
    return buf.getvalue()


def atlas(parts):
    page=Image.new('RGBA',(256*OUT,256*OUT))
    used=[]
    for x,y,drawing in parts:
        rect=(x,y,x+drawing.w,y+drawing.h)
        assert 0<=x<rect[2]<=256 and 0<=y<rect[3]<=256
        for a,b,r,d in used:
            assert x>=r or y>=d or rect[2]<=a or rect[3]<=b, (rect,(a,b,r,d))
        page.paste(drawing.baked(), (x*OUT,y*OUT))
        used.append(rect)
    return page


def leaves():
    result={
        'inventory':atlas([(0,0,pages.inventory()),(0,166,pages.buff(True)),(0,198,pages.buff(False))]),
        'crafting_table':atlas([(0,0,pages.crafting())]),
        'generic_54':atlas([(0,0,pages.storage())]),
        'shulker_box':atlas(workshop.shulker()),
        'hopper':atlas(workshop.hopper()),
        'dispenser':atlas(workshop.dispenser()),
        'anvil':atlas(workshop.anvil()),
        'brewing_stand':atlas(workshop.alchemy()),
        'grindstone':atlas(workshop.grindstone()),
    }
    for kind in workshop.FURNACES:
        result[kind]=atlas(workshop.furnace(kind))
    return result


def package(leaves):
    manifest={'pack':{'pack_format':15,'description':{'text':'时空深渊 · 星图工坊','color':'#f9d99d',
        'extra':[{'text':'\n月白星岩与蓝金书页  /  1.20.1','color':'#bceaff'}]}}}
    contents={
        'pack.mcmeta':(json.dumps(manifest,ensure_ascii=False,indent=2)+'\n').encode('utf-8'),
        'pack.png':png(pages.cover().baked()),
    }
    for k,im in leaves.items():contents['assets/minecraft/textures/gui/container/'+k+'.png']=png(im)
    buf=BytesIO()
    with ZipFile(buf,'w') as output:
        for name,data in contents.items():
            info=ZipInfo(name,(2026,12,20,0,0,0))
            info.create_system=3
            info.external_attr=0o100644<<16
            output.writestr(info,data,compress_type=ZIP_DEFLATED,compresslevel=9)
    return buf.getvalue()


def region(src,x,y,w,h):
    return src.crop(tuple(v*OUT for v in (x,y,x+w,y+h)))


def chest(src,rows):
    cut=rows*18+17
    display=Image.new('RGBA',(176*OUT,(cut+96)*OUT))
    display.paste(region(src,0,0,176,cut))
    display.paste(region(src,0,126,176,96),(0,cut*OUT))
    return display


def face(src,moves=(),height=166):
    visible=region(src,0,0,176,height)
    for x,y,w,h,u,v in moves:
        visible.alpha_composite(region(src,u,v,w,h),(x*OUT,y*OUT))
    return visible


def proof(images,out):
    out.mkdir(parents=True,exist_ok=True)
    def plate(name,images):
        w=sum(i.width+24*OUT for i in images)
        h=max(i.height for i in images)+24*OUT
        view=Image.new('RGBA',(w,h),'#333e54')
        x=12*OUT
        for im in images:
            view.alpha_composite(im,(x,12*OUT))
            x+=im.width+24*OUT
        view.convert('RGB').save(out/(name+'.png'))
        for zoom in (1,2):
            reduced=view.resize((w*zoom//OUT,h*zoom//OUT),Image.Resampling.NEAREST)
            reduced.convert('RGB').save(out/(name+'-'+str(zoom)+'x.png'))
    inv=images['inventory']
    plate('inventory',[region(inv,0,0,176,166),region(inv,0,166,120,32),region(inv,0,198,32,32)])
    plate('crafting',[region(inv,0,0,176,166),region(images['crafting_table'],0,0,176,166)])
    plate('chests',[chest(images['generic_54'],k) for k in (1,3,6)])
    plate('storage',[face(images[k],height=h) for k,h in (('hopper',133),('dispenser',166),('shulker_box',167))])
    furnace=[images[k] for k in workshop.FURNACES]
    hearth=[face(a,[(56,49-m,14,m,176,13-m),(79,34,n,16,176,14)])
            for a,m,n in zip(furnace,(13,7,3),(23,12,5))]
    plate('hearth',hearth)
    a,b,g=[images[k] for k in ('anvil','brewing_stand','grindstone')]
    plate('instruments',[face(a,[(59,20,110,16,0,182)]),face(b),face(g)])
    instruments=[face(a,[(59,20,110,16,0,166),(99,45,28,21,176,0)]),
                 face(b,[(97,16,9,16,176,0),(63,14,12,29,185,0),(60,44,12,4,176,29)]),
                 face(g,[(92,31,28,21,176,0)])]
    plate('instruments-live',instruments)
    # Reference sheet of all twelve backgrounds using the actual blit regions.
    tiles=[face(inv),face(images['crafting_table']),chest(images['generic_54'],3),
           *hearth,instruments[0],instruments[1],face(g),
           face(images['shulker_box'],height=167),face(images['dispenser']),face(images['hopper'],height=133)]
    whole=Image.new('RGBA',(1168,1460),'#111a32')
    for n,tile in enumerate(tiles):
        x=20+388*(n%3)
        y=22+358*(n//3)
        reduced=tile.resize((tile.width//2,tile.height//2),Image.Resampling.NEAREST)
        whole.alpha_composite(reduced,(x,y))
    whole.alpha_composite(region(inv,0,166,120,32).resize((240,64),Image.Resampling.NEAREST),(808,1370))
    whole.alpha_composite(region(inv,0,198,32,32).resize((64,64),Image.Resampling.NEAREST),(1068,1370))
    whole.convert('RGB').save(out/'folio-overview.png')
    pages.cover().baked().save(out/'cover.png')


def main():
    parser=argparse.ArgumentParser()
    parser.add_argument('--output',type=Path,help='Explicit output ZIP path')
    parser.add_argument('--proof',type=Path,help='Optional isolated review directory')
    parser.add_argument('--check',action='store_true',help='Compare against an existing ZIP, do not replace it')
    args=parser.parse_args()
    if not args.output and (not args.proof or args.check):parser.error('Specify --output or --proof')
    if args.output and args.output.suffix.lower()!='.zip':parser.error('The output must have a .zip extension')
    images=leaves()
    payload=package(images)
    with ZipFile(BytesIO(payload),'r') as archive:
        assert archive.testzip() is None
        assert 'pack.mcmeta' in archive.namelist()
    if args.proof:proof(images,args.proof)
    if not args.output:
        print('Only proof images written')
        return
    if args.check:
        if args.output.read_bytes()!=payload:raise SystemExit('ZIP does not match source files')
    else:
        args.output.parent.mkdir(parents=True,exist_ok=True)
        temporary=args.output.with_suffix('.zip.part')
        with temporary.open('xb') as f:f.write(payload)
        temporary.replace(args.output)
    print(args.output,len(images),'atlases',len(payload),'bytes',sha256(payload).hexdigest())


if __name__=='__main__':main()
