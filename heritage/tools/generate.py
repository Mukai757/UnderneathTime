"""Compile and validate, using the local subset of legacy surface records."""
from pathlib import Path
from collections import Counter,defaultdict,deque
import argparse
import re
import zipfile
from blueprint import *
import mine_port,terrace,ring

WALK={'air','light_weighted_pressure_plate','rail','azure_bluet','blue_orchid','lily_of_the_valley','fern','purple_carpet'}
def walkable(b):
    key=b.split('[')[0]
    return key in WALK or key.endswith('_wall_sign')

def routes(c,verbose=True):
    """Conservative two-block clearance, no parkour. Test both sides of every transit edge."""
    standing=set()
    height=defaultdict(list)
    for (x,z),col in c.blocks.items():
        for y,b in col.items():
            if walkable(b) or '_fence' in b or 'iron_bars' in b:continue
            if walkable(col.get(y+1,AIR)) and walkable(col.get(y+2,AIR)):
                standing.add((x,y+1,z));height[x,z].append(y+1)
    def flood(dest):
        assert dest in standing,('blocked',dest)
        seen={dest}
        queue=deque([dest])
        while queue:
            x,y,z=queue.popleft()
            for dx,dz in DIRS.values():
                for h in (y,y+1,y-1):
                    q=(x+dx,h,z+dz)
                    if q not in standing or q in seen:continue
                    if h>y and not walkable(c.get(x,y+2,z)):continue
                    if h<y and not walkable(c.get(x+dx,h+2,z+dz)):continue
                    seen.add(q);queue.append(q)
        return seen
    def reachable(sign,seen):
        x,y,z=sign.xyz;dx,dz=DIRS[sign.face]
        for step in (1,2,3):
            i,j=x+step*dx,z+step*dz
            for yy in range(y-2,y+1):
                if (i,yy,j) in seen:return True
            if not walkable(c.get(i,y,j)):return False
        return False
    seen=flood(SPAWNS[c.world]); arrivals={SPAWNS[c.world]}
    while True:
        prior=len(seen)
        for sign in c.signs.values():
            if not sign.action.startswith('jump|') or not reachable(sign,seen):continue
            dest=tuple(map(int,sign.action.split('|')[1:4]))
            if dest not in seen:seen|=flood(dest)
            arrivals.add(dest)
        if len(seen)==prior:break
    missing=[]
    for sign in c.signs.values():
        if reachable(sign,seen):continue
        p=sign.front
        missing.append(sign.xyz)
        if verbose:print('❌ sign',sign.xyz,sign.face,sign.lines[:2],sign.action,'edge',height[p[0],p[2]],'front',c.get(*p))
    for p in c.gates:
        if p not in seen:missing.append(p)
    for p in c.targets:
        if p not in seen:missing.append(p)
    if verbose:print('   reachable standing cells',len(seen),'of',len(standing),'unreachable signs/ports',missing)
    return seen,missing

def fragile(c):
    bad=[]
    for (x,z),col in c.blocks.items():
        for y,b in col.items():
            if b.split('[')[0] not in {'lantern','soul_lantern','rail','flower_pot','amethyst_cluster','light_weighted_pressure_plate'}: continue
            support=col.get(y+(1 if 'hanging=true' in b else -1),AIR)
            if walkable(support) or (support.endswith('_slab') and 'hanging=true' not in b):bad.append(((x,y,z),b,support))
    if bad:print('   unsupported',len(bad),bad[:18])
    return bad

def block_assets(cities,archive):
    import json
    names={b for c in cities for col in c.blocks.values() for b in col.values()}
    with zipfile.ZipFile(archive) as z:
        paths=set(z.namelist())
        for b in sorted(names):
            block,_,spec=b.partition('[')
            name=f'assets/minecraft/blockstates/{block}.json'
            assert name in paths,('no vanilla block',b)
            if not spec:continue
            states=json.loads(z.read(name))
            if 'variants' not in states:continue
            def available(v):
                return dict(pair.split('=',1) for pair in v.split(',') if '=' in pair)
            requested=available(spec[:-1])
            variants=[available(v) for v in states['variants']]
            assert any(all(variant.get(k,v)==v for k,v in requested.items()) for variant in variants), ('no matching variant',b)
    print('Vanilla asset ID and variants check passed:',len(names))

def make():
    return [mine_port.build(),terrace.build(),ring.build()]

if __name__=='__main__':
    ap=argparse.ArgumentParser()
    ap.add_argument('--vanilla-assets',type=Path)
    mode=ap.add_mutually_exclusive_group()
    mode.add_argument('--draft',action='store_true')
    mode.add_argument('--check',action='store_true',help='Verify the tracked city plan without writing it')
    args=ap.parse_args()
    cities=make()
    failures=[]
    for c in cities:
        c.stats()
        _,bad=routes(c);failures+=bad;failures+=fragile(c)
    if args.vanilla_assets:block_assets(cities,args.vanilla_assets)
    if not args.draft:
        assert not failures,'Fix unreachable or unsupported features before exporting.'
        dump(cities,check=args.check)
