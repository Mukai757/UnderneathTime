"""Build the standalone guide from the mod's own Java tables, recipes & sprites.
Python 3.10+, Pillow and NumPy. Run python build.py from any directory.
A changed table schema must be reviewed before regenerating the book.
"""
from __future__ import annotations

from collections import Counter
from pathlib import Path
from base64 import b64encode
import json
import re
import sys

from PIL import Image
from types import SimpleNamespace
from artbook import as_uri,include

HERE = Path(__file__).resolve().parent
MAIN = HERE.parents[1] / 'src/main'
JAVA = MAIN / 'java/cn/mukai/underneathtime'
RES = MAIN / 'resources'
ASSET = RES / 'assets/underneathtime'
DATA = RES / 'data/underneathtime'
OUT = HERE / '时之书工艺图录.html'
UT = 'underneathtime:'


def read(p: Path) -> str:
    return p.read_text(encoding='utf-8')


def get(p: Path):
    return json.loads(read(p))


def key(resource: str) -> str:
    val = resource.removeprefix(UT)
    assert re.fullmatch(r'(minecraft:)?[a-z0-9_]+', val), resource
    return val


def png(path: Path) -> str:
    return "data:image/png;base64," + b64encode(path.read_bytes()).decode('ascii')


def illustrated_models(models):
    """Render the exact block JSON used in game, including four blueprint views."""
    sys.path.insert(0,str(HERE.parent/'lunarblocks'))
    from preview import stage
    from shape import ENGINES
    icons={};tiles={}
    materials=SimpleNamespace(png={})
    for k in [*ENGINES,'time_altar','pedestal','conduit']:
        file='conduit_core' if k=='conduit'else k
        model=get(ASSET/'models/block'/(file+'.json'))if k!='conduit'else get(ASSET/'models/item/conduit.json')
        for resource in model['textures'].values():
            name=resource.split('/')[-1]
            if name not in materials.png:
                with Image.open(ASSET/'textures/block'/(name+'.png'))as img:
                    materials.png[name]=img.convert('RGBA')
        assert model.get('elements'), '先运行 lunarblocks 生成器'
        thumb=stage(model,materials,frame=0,az=28,el=23,size=208,scale=.0435)
        icons[k]=as_uri(thumb.resize((104,104),Image.Resampling.LANCZOS),lossless=True,method=4)
        if k in models:
            tiles[k]=[as_uri(stage(model,materials,frame=0,az=45+r*90,el=30,size=182,scale=1/26),
                             lossless=True,method=5)for r in range(4)]
    return icons,tiles


def crafting():
    for file in sorted((DATA/'recipes').rglob('*.json')):
        t = get(file)
        recipe_id = file.relative_to(DATA/'recipes').with_suffix('').as_posix()
        loose = t['type'] == 'minecraft:crafting_shapeless'
        if loose:
            sequence = t['ingredients']
            cells = [*sequence, *([None] * (9-len(sequence)))]
        else:
            assert t['type'] == 'minecraft:crafting_shaped'
            pattern = t['pattern']
            h, w = len(pattern), len(pattern[0])
            assert max(w, h) <= 3 and all(len(s) == w for s in pattern)
            cells = [None] * 9
            for y, row in enumerate(pattern):
                for x, c in enumerate(row):
                    if c != ' ':
                        cells[3*(y+(3-h)//2)+x+(3-w)//2] = t['key'][c]
        assert len(cells) == 9
        empty = set()
        for c in filter(bool, cells):
            assert set(c) <= {'type', 'item'} and c.get('type', 'underneathtime:empty_vessel') == 'underneathtime:empty_vessel'
            if 'type' in c:
                empty.add(key(c['item']))
        cells = [key(it['item']) if it else '' for it in cells]
        res = t['result']
        yield dict(id=recipe_id, t='craft', out=key(res['item']), n=res.get('count', 1),
                   mat=dict(Counter(filter(bool, cells))), slots=cells, loose=loose, empty=sorted(empty))


def processing():
    s = read(JAVA/'industry/Plans.java')
    assert 'add(TIME_PULVERIZER,a,1,"",0,v,n,80,m,f);' in s
    table = s.split('static {', 1)[1].rsplit('}', 2)[0]
    metal = re.search(r'for \(String metal:new String\[\]\{(.*?)\}\) \{(.*?)\}', table, re.S)
    assert metal and metal[1] == '"iron","gold","copper"'
    # Expand only the three literal metal substitutions in the mod source.
    expanded = []
    for metal_id in json.loads('['+metal[1]+']'):
        rows = metal[2].strip().splitlines()
        assert rows[0].strip() == 'String base="minecraft:"+metal+"_ingot";'
        for row in rows[1:]:
            expanded.append(row.replace('base', '"minecraft:'+metal_id+'_ingot"')
                              .replace('"+metal+"', metal_id).replace('"+metal,', metal_id+'",'))
    table = table[:metal.start()] + '\n'.join(expanded) + table[metal.end():]
    for line in table.splitlines():
        line = line.strip().split('//', 1)[0].strip()
        if not line:
            continue
        if line.startswith('grind('):
            a, out, n, mb, fe = json.loads('[' + line.removeprefix('grind(').removesuffix(');') + ']')
            station, na, b, nb, ticks, mode = 'time_pulverizer', 1, '', 0, 80, 0
        else:
            match = re.fullmatch(r'add\(([A-Z_]+),(.+)\);', line)
            assert match, line
            station = match[1].lower()
            a, na, b, nb, out, n, ticks, mb, fe, *flags = json.loads('[' + match[2] + ']')
            assert len(flags) <= 1
            mode = flags[0] if flags else 0
        mat = {key(a): na}
        if nb:
            mat[key(b)] = nb
        assert len(mat) == (1 + bool(nb))
        yield dict(id='mill/'+station+'/'+str(mode)+'/'+'/'.join(i.replace(':', '~') for i in mat), t='mill',
                   station=station, mat=mat, out=key(out), n=n, ticks=ticks, fe=fe, mb=mb, mode=mode)


def rites():
    src = read(JAVA/'magic/Rites.java')
    rows = re.findall(r'^\s*rite\((.+?)\)', src, re.M)
    assert len(rows) == 20
    for i, row in enumerate(rows):
        name, sign, hand, n, e, s, w, cost, out, count = json.loads('[' + row + ']')
        ring = list(map(key, [n, e, s, w]))
        yield dict(id=f'rite/{i+1}', t='rite', name=name, sign=sign, hand=key(hand), ring=ring,
                   mat=dict(Counter([key(hand), *ring])), out=key(out), n=count, life=cost, station='time_altar')


def frames():
    src = read(JAVA/'industry/Frames.java')
    for rule in ('int r=kind==Kind.CLOCK_TOWER || kind==Kind.RIFT_MINER?2:1',
                 'corner?Registry.INLAY:center?Registry.CASING:Registry.BRICK',
                 'case SPINDLE->2;case DISTILLER->4;case RIFT_MINER->3;default->1;',
                 'y==h-1?Registry.GLASS:Registry.CASING', 'new Cell(0,2,0,()->Blocks.CRYING_OBSIDIAN)',
                 'new Cell(0,3,0,Registry.SEAL)', 'new Cell(0,1,0,Registry.SEAL)',
                 'new Cell(v,0,0,Registry.CASING)', 'new Cell(0,0,v,Registry.CASING)'):
        assert rule in src, rule
    result = {}
    for k, r, h, total in [('spindle',1,2,18),('rift_miner',2,3,39),('distiller',1,4,27),('clock_tower',2,1,35)]:
        cells = [(0,0,0,k)]
        for x in range(-r,r+1):
            for z in range(-r,r+1):
                corner = abs(x) == abs(z) == r
                middle = x == z == 0
                cells.append((x,-1,z,'star_inlay' if corner else 'brass_casing' if middle else 'obsidian_bricks'))
                if corner:
                    for y in range(h):
                        cells.append((x,y,z,'rift_glass' if y == h-1 else 'brass_casing'))
        if k=='clock_tower':
            cells.append((0,1,0,'station_clock'))
            cells.extend((x,0,z,'brass_casing') for x,z in [(2,0),(-2,0),(0,2),(0,-2)])
        if k=='rift_miner':
            cells.append((0,2,0,'minecraft:crying_obsidian'))
        if k=='distiller':
            cells.append((0,3,0,'station_clock'))
        assert len(set(c[:3] for c in cells)) == len(cells) == total
        result[k] = dict(cells=cells, r=r, h=max(c[1] for c in cells),
                         mat=dict(Counter(c[3] for c in cells)))
    return result


def sources():
    rewards = {}
    for line in read(RES/'underneathtime/chronicle.txt').splitlines():
        if line.startswith('#') or not line.strip():
            continue
        chapter, flag, icon, title, hint, credit, item, count = line.split('|')
        if item and item not in ('-', 'minecraft:air') and int(count)>0:
            rewards.setdefault(key(item), []).append([chapter, title, int(count)])
    return rewards


def compile_book():
    recipes = [*crafting(), *processing(), *rites()]
    totals = Counter(r['t'] for r in recipes)
    assert totals == {'craft':106,'mill':73,'rite':20}, totals
    assert len({r['id'] for r in recipes}) == len(recipes)
    models = frames()
    rewards = sources()
    lang = get(ASSET/'lang/zh_cn.json')
    prefix = 'jei.underneathtime.info.'
    info = {k[len(prefix):]:v for k,v in lang.items() if k.startswith(prefix) and '%' not in v}
    icons = {}
    items = {}
    for path in sorted((ASSET/'models/item').glob('*.json')):
        k = path.stem
        if k.endswith('_active'):
            continue
        name = lang.get('item.underneathtime.'+k) or lang.get('block.underneathtime.'+k)
        assert name, k
        items[k] = dict(name=name)
        tip = lang.get('tip.underneathtime.'+k) or lang.get('item.underneathtime.'+k+'.tip')
        if tip:
            items[k]['tip'] = tip.replace('|','。').replace('%%','%').rstrip('。')+'。'
        for file in [f'item/{k}',f'block/{k}',f'block/{k}_face']:
            asset = ASSET/'textures'/(file+'.png')
            if asset.exists():
                icons[k] = png(asset)
                break
        if k in models:
            for face in ['top','side']:
                icons[k+'_'+face] = png(ASSET/'textures/block'/f'{k}_{face}.png')
    assert len(items) == 144 and set(items)-set(icons) == {'time_altar','pedestal'}
    portraits,models3d=illustrated_models(models)
    required = {'minecraft:iron_nugget','minecraft:diamond_block','minecraft:emerald', *rewards}
    for row in recipes:
        required.update([row['out'], *row['mat']])
        if 'station' in row:
            required.add(row['station'])
    for model in models.values():
        required.update(model['mat'])
    vanilla = get(HERE/'vanilla.json')
    for k in sorted(required-set(items)):
        assert k.startswith('minecraft:') and k in vanilla, k
        name, mark, color = vanilla[k]
        items[k] = dict(name=name, mark=mark, tint=color)
    source = read(JAVA/'industry/Kind.java')
    fluid = {k.lower(): int(rate) for k, rate in re.findall(r'([A-Z]+_PRODUCER)\("[^"]+",\d,(\d+)\)', source)}
    power = {k.lower(): 8*10**int(level) for k, level in re.findall(r'(SPACE_PRODUCER_\d)\("[^"]+",(\d)\)',source)}
    assert len(fluid)==len(power)==6 and '8*Math.pow(10,tier)' in source
    fluid['sundial'] = 12
    capacities = dict((k, int(value)) for k,value in re.findall(r'case "([a-z0-9_]+)"->(\d+);',
                       read(JAVA/'Relics.java').split('int capacity(',1)[1].split('default->0',1)[0]))
    assert len(capacities) == 5
    sky = read(JAVA/'magic/Celestial.java')
    assert 'Math.floorMod((index+1)*5+(ring+1)*(ring+2)+ring*index,12)' in sky
    targets = [[((i+1)*5+(r+1)*(r+2)+r*i)%12 for r in range(3)] for i in range(3)]
    notes = get(HERE/'notes.json')
    assert set(notes).issubset(items), set(notes)-set(items)
    assert all(it in items for entries in notes.values() for title, detail, links in entries for it in links)
    data = dict(recipes=recipes, frames=models, items=items, icons=icons, portraits=portraits, models3d=models3d, capacities=capacities,
                rewards=rewards, info=info, extra=notes, fluid=fluid, power=power, targets=targets)
    print(f"独立版 · {totals['craft']} 工作台 · {totals['mill']} 加工 · {totals['rite']} 仪式 · 4 座结构 · 144 本体物品 · {len(items)-144} 原版关联物品")
    return data


def main():
    data = compile_book()
    compact = json.dumps(data,ensure_ascii=False,separators=(',',':')).replace('</', '<\\/')
    script = '\n'.join(read(HERE/f) for f in
                      ['base.js','scenes.js','browse.js','blueprint.js','planner.js','app.js'])
    template=include(read(HERE/'template.html'))
    html = template.replace('/*__STYLE__*/',read(HERE/'style.css')+read(HERE/'lunar.css')).replace(
                '/*__SCRIPT__*/', script).replace('/*__DATA__*/',compact)
    assert compact in html
    if '--check' in sys.argv:
        assert OUT.exists() and read(OUT)==html, '导出内容已失效，请重新生成图录'
    else:
        OUT.write_text(html,encoding='utf8',newline='\n')
    print(f'{OUT.name} · {len(html.encode("utf8"))/1024:.0f} KiB')


if __name__ == '__main__':
    main()
