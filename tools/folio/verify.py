"""Black-box checks of the packaged, independently sampled 1.20.1 sheets."""
import argparse
from io import BytesIO
from zipfile import ZipFile
from hashlib import sha256
from pathlib import Path
from collections import Counter
import json

from PIL import Image, ImageStat

ROOT='assets/minecraft/textures/gui/container/'
FURNACES=('furnace','blast_furnace','smoker')
IDS=('inventory','generic_54','crafting_table','shulker_box','hopper','dispenser',
     'anvil','brewing_stand','grindstone') + FURNACES
PALETTE={
    'bag':(35,52,80),'hot':(42,60,90),'plate':(159,182,210),
    'result':(49,75,116),'craft':(37,56,95),'chest':(39,56,93),
}
TITLES={
    'inventory':(97,57),'crafting_table':(29,61),'generic_54':(8,134),
    'shulker_box':(8,134),'hopper':(8,134),'dispenser':(26,125),
    'anvil':(60,95),'brewing_stand':(26,125),'grindstone':(8,103),
    **{k:(26,125) for k in FURNACES}
}
EXTRA={
    'inventory':[(8,8,1,4,'plate'),(77,62,1,1,'plate'),(98,18,2,2,'craft'),(154,28,1,1,'result')],
    'crafting_table':[(30,17,3,3,'craft'),(124,35,1,1,'result')],
    'shulker_box':[(8,18,9,3,'chest')],
    'hopper':[(44,20,5,1,'chest')],
    'dispenser':[(62,17,3,3,'chest')],
    'anvil':[(27,47,1,1,'craft'),(76,47,1,1,'craft'),(134,47,1,1,'result')],
    'brewing_stand':[(17,17,1,1,'craft'),(79,17,1,1,'craft'),(56,51,1,1,'craft'),
                     (79,58,1,1,'craft'),(102,51,1,1,'craft')],
    'grindstone':[(49,19,1,1,'craft'),(49,40,1,1,'craft'),(129,34,1,1,'result')],
    **{k:[(56,17,1,1,'craft'),(56,53,1,1,'craft'),(116,35,1,1,'result')] for k in FURNACES}
}


def load(path):
    assert set(TITLES)==set(IDS)
    assert set(EXTRA)|{'generic_54'}==set(IDS)
    def png(data,dim):
        im=Image.open(BytesIO(data))
        assert im.format=='PNG' and im.mode=='RGBA' and im.size==(dim,dim)
        im.load()
        return im
    with ZipFile(path) as z:
        expected={ROOT+k+'.png' for k in IDS}|{'pack.mcmeta','pack.png'}
        assert len(z.infolist())==len(expected) and set(z.namelist())==expected
        assert z.testzip() is None
        assert json.loads(z.read('pack.mcmeta'))['pack']['pack_format']==15
        png(z.read('pack.png'),256)
        return {k:png(z.read(ROOT+k+'.png'),1024) for k in IDS}


def take(im,scale,x,y,w,h):
    return im.crop(tuple(i*scale for i in (x,y,x+w,y+h)))


def luminance(color):
    def channel(v):
        t=v/255.
        return t/12.92 if t<=.04045 else ((t+.055)/1.055)**2.4
    return sum(channel(x)*weight for x,weight in zip(color,(.2126,.7152,.0722)))


def text_ratio(cut,ink,light=False):
    colors=cut.getcolors(maxcolors=cut.width*cut.height)
    assert min(c[3] for _,c in colors)==255
    back=(max if light else min)(luminance(c) for _,c in colors)
    fore=luminance(ink)
    return (fore+.05)/(back+.05) if light else (back+.05)/(fore+.05)


def check_page(im,scale,key,nrows,counts):
    if key=='generic_54':
        # ContainerScreen's second blit starts at v=126 for every number of rows.
        cut=17+nrows*18
        composed=Image.new('RGBA',(176*scale,(cut+96)*scale))
        composed.paste(take(im,scale,0,0,176,cut))
        composed.paste(take(im,scale,0,126,176,96),(0,cut*scale))
        im=composed
        regions=[(8,18,9,nrows,'chest')]
        base=103+18*(nrows-4)
        label_y=20+18*nrows
    else:
        h={'hopper':133,'shulker_box':167}.get(key,166)
        im=take(im,scale,0,0,176,h)
        base=51 if key=='hopper' else 84
        regions=EXTRA[key].copy()
        label_y=39 if key=='hopper' else 72
    mid=im.height//scale
    assert take(im,scale,4,4,168,mid-8).getchannel('A').getextrema()==(255,255)
    regions.extend([(8,base,9,3,'bag'),(8,base+58,9,1,'hot')])
    for x,y,cols,rows,kind in regions:
        for row in range(rows):
            for col in range(cols):
                u,v=x+18*col,y+18*row
                face=take(im,scale,u,v,16,16)
                assert face.getchannel('A').getextrema()==(255,255)
                median=ImageStat.Stat(face).median[:3]
                assert max(abs(a-b) for a,b in zip(median,PALETTE[kind]))<11,(key,u,v,kind,median)
                counts[kind]+=1
    x,w=TITLES[key]
    readings=[text_ratio(take(im,scale,x,6,w,8),(64,64,64))]
    if key!='inventory':
        readings.append(text_ratio(take(im,scale,8,label_y,47,8),(64,64,64)))
    assert min(readings)>=4.5,(key,nrows,readings)
    return min(readings)


def check_progress(sheet,scale):
    cut=lambda x,y,w,h:take(sheet,scale,x,y,w,h)
    assert cut(176,255,14,1).getbbox() is None
    bar=cut(176,14,25,16)
    flame=cut(176,0,14,13)
    # getBurnProgress() + 1 always draws the first column, even while idle.
    assert take(bar,scale,0,0,1,16).getbbox() is None
    for k in range(1,25):
        assert take(bar,scale,k,0,1,16).getbbox(),('missing cook progress',scale,k)
    for k in range(13):
        assert take(flame,scale,0,k,14,1).getbbox(),('missing flame row',scale,k)


def test(art):
    counts=Counter()
    least,clock=21.,21.
    for scale in (1,2,3,4):
        samples={k:im.resize((scale*256,scale*256),Image.Resampling.NEAREST) for k,im in art.items()}
        for k,im in samples.items():
            for rows in range(1,7) if k=='generic_54' else [0]:
                least=min(least,check_page(im,scale,k,rows,counts))
        for key in FURNACES:check_progress(samples[key],scale)
        inventory=samples['inventory']
        for y,w in ((166,120),(198,32)):
            assert take(inventory,scale,4,y+4,w-8,24).getchannel('A').getextrema()==(255,255)
        clock=min(clock,text_ratio(take(inventory,scale,28,166+16,75,8),(127,127,127),True))
        assert clock>=4.5
        assert text_ratio(take(inventory,scale,28,166+6,75,8),(255,255,255),True)>=7.
        for key in ('anvil','grindstone'):
            cross=take(samples[key],scale,176,0,28,21)
            assert any(color[0]>180 and color[1]<130 and color[3] for _,color in cross.getcolors(65536))
        anvil=samples['anvil']
        assert take(anvil,scale,0,166,110,16).tobytes()!=take(anvil,scale,0,182,110,16).tobytes()
        for y in (166,182):
            assert text_ratio(take(anvil,scale,3,y+4,103,8),(255,255,255),True)>7.
        brew=samples['brewing_stand']
        for h in [29,24,20,16,11,6]:
            assert take(brew,scale,185,29-h,12,h).getbbox()
        for y in range(27):assert take(brew,scale,176,y,9,1).getbbox()
        for x in range(18):assert take(brew,scale,176+x,29,1,4).getbbox()
    print('12 atlases / 17 layouts / GUI scales 1-4, slot samples',sum(counts.values()),dict(counts))
    print('Worst label and timer contrast',round(least,2),round(clock,2))


if __name__=='__main__':
    parser=argparse.ArgumentParser()
    parser.add_argument('file',type=Path,help='ZIP to inspect')
    args=parser.parse_args()
    test(load(args.file))
    print('PASS',sha256(args.file.read_bytes()).hexdigest())
