// A miniature relief model. Every visible surface is sampled from the same 32x32
// sprite so icon, item frame, dropped item and both hands agree on the silhouette.
import assert from 'node:assert/strict';
import {mkdirSync,writeFileSync} from 'node:fs';
import {join} from 'node:path';
import {sword,pick,voidDagger,riftDagger} from './orbits.mjs';
import {vestment} from './vestments.mjs';
import {ink,gilt,pearl,stone,frost,lapis,violet} from './moon.mjs';

const weapons={
  gear_sword:[sword,frost,13,18],
  gear_pickaxe:[pick,frost,19,11],
  gear_void_dagger:[voidDagger,violet,11,20],
  gear_rift_dagger:[riftDagger,lapis,11,20],
};
export function equipment(id,lit=false) {
  if(Object.hasOwn(weapons,id)) {
    const [make,p]=weapons[id];
    return [make(lit),p];
  }
  return [vestment(id.slice(5),lit),frost];
}
function pose(rotation,translation,factor=1) {
  return {rotation,translation,scale:Array(3).fill(factor)};
}
const display={
  fixed:pose([0,180,0],[0,0,0]),
  ground:pose([0,0,0],[0,2,0],.5),
  thirdperson_righthand:pose([0,-90,55],[0,4,.5],.85),
  thirdperson_lefthand:pose([0,90,-55],[0,4,.5],.85),
  firstperson_righthand:pose([0,-90,25],[1.13,3.2,1.13],.68),
  firstperson_lefthand:pose([0,90,-25],[1.13,3.2,1.13],.68)
};

// Half-thickness, in model units. Blades have low cutting edges, a raised spine,
// silvered ferrules, a wrapped grip and a stepped gemstone at the crossguard.
export function carving(id,lit=false) {
  const [make,,cx,cy]=weapons[id];
  const base=make(false), sprite=lit?make(true):base;
  const relief=(x,y)=>{
    if(x<0||y<0||x>=32||y>=32||!sprite.get(x,y))return 0;
    if(!base.get(x,y))return .125;
    const distance=Math.abs(x-cx)+Math.abs(y-cy);
    if(distance<=2)return 1.25;
    if(distance<=5)return 1;
    const t=x-y-(cx-cy),across=Math.abs(x+y-31);
    if(x<=7&&y>=24)return .875;
    if(t<0&&across<=3)return .75;
    if(id==='gear_pickaxe') {
      if(distance<=9)return .75;
      if(x<=14&&y>=4&&y<=6&&x>=5)return .5;
      if(x>=25&&x<=27&&y<=26&&y>=16)return .5;
      return .25;
    }
    if(t<=4)return across>11?.375:.625;
    if(id==='gear_void_dagger'){
      if(x>=18&&x<=24&&y>=6&&y<=14&&Math.abs(x-21)+Math.abs(y-10)<=4)
        return Math.abs(x-21)+Math.abs(y-10)<=2?.875:.625;
      return across>=7?.25:.5;
    }
    if(id==='gear_sword'&&Math.abs(x-20)+Math.abs(y-11)<=3)return .75;
    if(id==='gear_rift_dagger')return across<6?.5:.25;
    return across<=2?.5:.25;
  };
  return {sprite,relief};
}

// Merge coplanar rectangles front to back. Free sides are merged into runs,
// and the higher shelf owns each shared wall. This avoids coplanar overdraw.
function carve(id,lit) {
  const {sprite,relief:z}=carving(id,lit),cells=new Set(),out=[];
  function face(uv,depth) {
    const result={uv,texture:'#layer0'};
    if(lit&&(depth===1.25||depth===.125))result.forge_data={block_light:13,sky_light:13,ambient_occlusion:false};
    return result;
  }
  function box(x,y,w,h,d,faces) {
    out.push({from:[x/2,16-(y+h)/2,8-d],to:[(x+w)/2,16-y/2,8+d],faces});
  }
  for(let y=0;y<32;y++)for(let x=0;x<32;x++) {
    const d=z(x,y);
    if(!d||cells.has(x+32*y))continue;
    const usable=(x,y)=>z(x,y)===d&&!cells.has(x+y*32);
    let w=1,h=1;
    while(usable(x+w,y))w++;
    rows:while(y+h<32) {
      for(let i=0;i<w;i++)if(!usable(x+i,y+h))break rows;
      h++;
    }
    for(let j=y;j<y+h;j++)for(let i=x;i<x+w;i++)cells.add(i+j*32);
    box(x,y,w,h,d,{
      south:face([x/2,y/2,(x+w)/2,(y+h)/2],d),
      north:face([(x+w)/2,y/2,x/2,(y+h)/2],d)
    });
  }
  assert.equal(cells.size,sprite.pixels.filter(Boolean).length);
  // Side rims use a contrasting pixel on the lit or dark sprite. Insets prevent
  // texture-atlas sampling across a transparent neighbour on long, thin walls.
  const sample=(list,fallback)=>{
    let i=sprite.pixels.findIndex(p=>list.includes(p));
    if(i<0)i=sprite.pixels.indexOf(fallback);
    assert.ok(i>=0);
    const u=(i%32)/2,v=Math.floor(i/32)/2;
    return [u+.125,v+.125,u+.375,v+.375];
  };
  const rims=[
    sample([stone[2]],ink),sample([pearl[1],stone[3]],ink),
    sample([gilt[3]],ink),sample(weapons[id][1].slice(4),ink)
  ];
  for(const [name,dx,dy] of [['east',1,0],['west',-1,0],['up',0,-1],['down',0,1]]){
    const free=(x,y,d)=>z(x,y)===d&&d>z(x+dx,y+dy);
    for(let j=0;j<32;j++)for(let i=0;i<32;i++){
      const x=dx?j:i,y=dx?i:j,d=z(x,y);
      if(!d||!free(x,y,d))continue;
      let n=1;
      while(free(x+(dx?0:n),y+(dy?0:n),d))n++;
      const uv=d===1.25||d===.125?rims[3]:d===1?rims[2]:rims[name==='east'||name==='down'?0:1];
      box(x,y,dx?1:n,dy?1:n,d,{[name]:face(uv,d)});
      i+=n-1;
    }
  }
  return out;
}

export function makeModel(id,lit) {
  const layer0='underneathtime:item/'+(lit?'gear_flow/':'')+id;
  const model=Object.hasOwn(weapons,id)?
    {gui_light:'front',ambientocclusion:false,textures:{layer0,particle:'#layer0'},display,elements:carve(id,lit)}:
    {parent:'minecraft:item/generated',textures:{layer0}};
  if(!lit)model.overrides=[{predicate:{'underneathtime:gear_active':1},model:'underneathtime:item/'+id+'_active'}];
  return model;
}

export function writeModel(assets,id,lit) {
  const dest=join(assets,'models/item');
  mkdirSync(dest,{recursive:true});
  const model=makeModel(id,lit);
  const {elements,...keys}=model;
  // One box per line keeps patches reviewable and startup overhead small.
  let text=JSON.stringify(keys,null,2);
  if(elements)text=text.slice(0,-2)+',\n  "elements": [\n    '+elements.map(q=>JSON.stringify(q)).join(',\n    ')+'\n  ]\n}';
  assert.deepEqual(JSON.parse(text),model);
  writeFileSync(join(dest,id+(lit?'_active':'')+'.json'),text+'\n');
  return model;
}
