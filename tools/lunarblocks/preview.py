"""Optional, local-only CPU preview & z-plane diagnostic for our generated cuboids.

This is not the game's renderer. Images are orthographic references for the artist.
Requires numpy in addition to the generator's Pillow.
"""
from __future__ import annotations

import math
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw, ImageFont

from shape import NS, ALL, Model, ENGINES, MUNDANE

CORNERS={
    # vectors begin at UV top left and then move right and down.
    'north':((1,1,0),(0,1,0),(1,0,0)),
    'south':((0,1,1),(1,1,1),(0,0,1)),
    'west':((0,1,0),(0,1,1),(0,0,0)),
    'east':((1,1,1),(1,1,0),(1,0,1)),
    'up':((0,1,0),(1,1,0),(0,1,1)),
    'down':((0,0,1),(1,0,1),(0,0,0))
}
NORMALS={'north':(0,0,-1),'west':(-1,0,0),'south':(0,0,1),'east':(1,0,0),'up':(0,1,0),'down':(0,-1,0)}


def rotate(rotation):
    if not rotation:
        return np.eye(3),np.zeros(3)
    axis=rotation['axis'];theta=math.radians(rotation['angle'])
    a=math.cos(theta);b=math.sin(theta)
    if axis=='x':matrix=[[1,0,0],[0,a,-b],[0,b,a]]
    elif axis=='y':matrix=[[a,0,b],[0,1,0],[-b,0,a]]
    else:matrix=[[a,-b,0],[b,a,0],[0,0,1]]
    return np.asarray(matrix),np.asarray(rotation['origin'])


def unit(v):
    return np.array(v)/np.linalg.norm(v)


def camera(az,el):
    a,b=math.radians(az),math.radians(el)
    forward=unit([-math.cos(b)*math.sin(a),math.sin(b),-math.cos(b)*math.cos(a)])
    right=unit([-math.cos(a),0,math.sin(a)])
    down=unit(np.cross(right,forward))
    return np.array([right,down,forward])


def stage(model,pack,frame=1,az=32,el=26,size=360,scale=.041,conflicts=None):
    out=np.zeros((size,size,4),np.uint8)
    zbuf=np.full((size,size),-100.)
    who=np.full((size,size),-1)
    view=camera(az,el)
    sun=unit([.38,1,-.5])
    source={}
    if not isinstance(model,list):model=[model]
    for part in model:
        if isinstance(part,str):part=pack.json['models/block/'+part]
        elif isinstance(part,Model):part=part.as_dict()
        for i,body in enumerate(part['elements']):
            rot,origin=rotate(body.get('rotation'))
            v0,v1=np.array(body['from']),np.array(body['to'])
            for side,paint in body['faces'].items():
                normal=rot@np.array(NORMALS[side])
                if np.dot(normal,view[2])<=.00001:continue
                verts=v0+np.array(CORNERS[side])*(v1-v0)
                transformed=(verts-origin)@rot.T+origin
                display=(transformed-8)@view.T
                display[:,:2]=(display[:,:2]*scale+.5)*size
                p0,p1,p2=display;u=p1-p0;v=p2-p0
                corners=np.array([p0,p1,p2,p0+u+v])
                left,top=np.maximum([0,0],np.floor(corners.min(axis=0)[:2]).astype(int))
                right,bottom=np.minimum([size,size],np.ceil(corners.max(axis=0)[:2]).astype(int))
                if right<=left or bottom<=top:continue
                det=u[0]*v[1]-v[0]*u[1]
                x=np.arange(left,right)+.5-p0[0]
                y=np.arange(top,bottom)[:,None]+.5-p0[1]
                tx=(x*v[1]-y*v[0])/det
                ty=(u[0]*y-u[1]*x)/det
                depth=p0[2]+u[2]*tx+v[2]*ty
                region=np.s_[top:bottom,left:right]
                prev=zbuf[region]
                ok=(tx>=0)&(tx<1)&(ty>=0)&(ty<1)&(depth-prev>=-1e-7)
                if not ok.any():continue
                k=part['textures'][paint['texture'][1:]].removeprefix(NS)
                if k not in source:
                    im=pack.png[k]
                    n=im.width
                    idx=frame%(im.height//n)
                    source[k]=np.asarray(im.crop((0,idx*n,n,(idx+1)*n)))
                tex=source[k]
                for _ in range(paint.get('rotation',0)//90):tx,ty=ty,1-tx
                m=tex.shape[0]
                a,b,c,d=paint['uv']
                sx=np.clip(np.floor((a+(c-a)*tx)*m/16).astype(int),0,m-1)
                sy=np.clip(np.floor((b+(d-b)*ty)*m/16).astype(int),0,m-1)
                ys,xs=np.nonzero(ok)
                color=tex[sy[ys,xs],sx[ys,xs]].copy()
                alpha=color[:,3]>64
                if not alpha.any():continue
                ys,xs=ys[alpha],xs[alpha];color=color[alpha]
                factor=.62+.4*max(.02,sun@normal)+max(0,normal[1])*.07
                if not body.get('shade',True):factor=1.0
                if 'forge_data'in paint:factor=max(factor,.7+.3*paint['forge_data']['block_light']/15)
                color[:,:3]=np.clip(color[:,:3]*factor,0,255)
                if conflicts is not None:
                    same=np.abs(prev[ys,xs]-depth[ys,xs])<1e-6
                    for j in np.unique(who[region][ys[same],xs[same]]):
                        count=np.count_nonzero(same&(who[region][ys,xs]==j))
                        if count>10:conflicts.append((i,int(j),side,count))
                prev[ys,xs]=depth[ys,xs]
                who[region][ys,xs]=i
                out[region][ys,xs]=color
    return Image.fromarray(out)


def contact(pack,keys,out,cols=4,size=320,**kw):
    rows=(len(keys)+cols-1)//cols
    h=size+34
    art=Image.new('RGBA',(cols*size,h*rows),'#0f182e')
    text=ImageDraw.Draw(art)
    try:font=ImageFont.truetype('consola.ttf',min(17,size//16))
    except OSError:font=ImageFont.load_default()
    checks={}
    for index,name in enumerate(keys):
        issues=[]
        label=name if isinstance(name,str)else 'conduit line'
        model=stage(name,pack,size=size,conflicts=issues,**kw)
        if issues:checks[label]=issues[:9]
        x=index%cols*size;y=index//cols*h
        text.rectangle((x+3,y+3,x+size-3,y+h-3),fill='#1b263e',outline='#2f4262')
        art.alpha_composite(model,(x,y))
        text.text((x+size/2,y+size+6),label,font=font,fill='#e1cfac',anchor='mm')
    path=Path(out)
    path.parent.mkdir(parents=True,exist_ok=True)
    art.convert('RGB').save(path)
    print('Preview',path.name,'overlapping faces',checks)
    return checks


def textures(pack,names,path,size=124,cols=8,frame=0):
    out=Image.new('RGBA',(size*cols,size*((len(names)+cols-1)//cols)),'#142238')
    for i,n in enumerate(names):
        im=pack.png[n]
        w=im.width;k=frame%(im.height//w)
        tile=im.crop((0,w*k,w,w*(k+1))).resize((size-4,size-4),Image.Resampling.NEAREST)
        out.alpha_composite(tile,((i%cols)*size+2,(i//cols)*size+2))
    out.convert('RGB').save(path)


if __name__=='__main__':
    import argparse
    from build import create
    parser=argparse.ArgumentParser()
    parser.add_argument('output',type=Path)
    args=parser.parse_args()
    pack=create()
    out=args.output
    contact(pack,ENGINES,out/'engines.png',cols=5,size=250)
    contact(pack,[k+'_on'for k in ENGINES],out/'active.png',cols=5,size=250,az=14,el=10)
    contact(pack,[k for k in MUNDANE if k not in ('chronoplasm','conduit')]+[
        'chronostice_ripe',['conduit_core','conduit_north','conduit_west','conduit_up']],out/'decor.png',cols=4,size=240)
    textures(pack,[k+'_face' for k in ENGINES],out/'badges.png',140,6)
    textures(pack,[k+'_face_on' for k in ENGINES],out/'badges-on.png',140,6)
    textures(pack,[k+'_top' for k in ENGINES],out/'tops.png',140,6)
