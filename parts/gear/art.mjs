import {mkdirSync,writeFileSync} from 'node:fs';
import {fileURLToPath} from 'node:url';
import {dirname,join} from 'node:path';
import assert from 'node:assert/strict';
import {hardware,modules} from './catalog.mjs';
import {Canvas,oct,star,flow,lerp,pearl,gilt,frost,violet,stone,ink,dark} from './moon.mjs';
import {armorAtlas,dress} from './armor.mjs';
import {socket,runeFace} from './sigils.mjs';
import {equipment,writeModel} from './model.mjs';

const base=dirname(fileURLToPath(import.meta.url));
const assets=join(base,'../../src/main/resources/assets/underneathtime');
const textures=join(assets,'textures'),folder=join(textures,'item');
const sprites=new Map();
function save(id,sprite) {
  assert.equal(sprite.w,32);assert.equal(sprite.h,32);
  assert.ok(!sprites.has(id)&&sprite.pixels.some(p=>!p)&&sprite.pixels.filter(Boolean).length>60,id);
  sprite.save(join(folder,id+'.png'));sprites.set(id,sprite);
}
for(const [i,{id}] of hardware.entries()){
  if(i<3) {
    save(id,socket(i));continue;
  }
  const [idle]=equipment(id);
  save(id,idle);
  const [lit,palette]=equipment(id,true);
  // Indexers and the offline companion consume a square representative frame.
  // Only equipment model overrides point into the separate animation directory.
  const film=new Canvas(32,32*16),frames=new Set();
  for(let t=0;t<16;t++){
    const image=flow(lit,palette,t);
    assert.ok(image.pixels.every((v,i)=>!!v===!!lit.pixels[i]));
    if(t===0)save(id+'_active',image);
    frames.add(image.pixels.join());
    film.stamp(image,0,t*32);
  }
  assert.equal(frames.size,16);
  const path=join(folder,'gear_flow',id+'.png');
  film.save(path);
  writeFileSync(path+'.mcmeta',JSON.stringify({animation:{frametime:3,interpolate:true}})+'\n');
  for(const power of [false,true])writeModel(assets,id,power);
}
for(const m of modules)save(m.id,runeFace(m));
for(const layer of [1,2])for(const lit of [false,true]) {
  const file='gear_layer_'+layer+(lit?'_active':'')+'.png';
  armorAtlas(layer,lit).save(join(textures,'models/armor',file));
}
assert.equal(sprites.size,53);
assert.equal(new Set(Array.from(sprites.values(),v=>v.pixels.join())).size,sprites.size);

// Illustrated plate. The same cut-out sprites are displayed with no scaling filter.
const grid=new Canvas(312,312);
for(let y=0;y<grid.h;y++)grid.box(0,y,grid.w,1,lerp('172858','0b1128',y/grid.h));
for(let j=0;j<570;j++)grid.p((61*j+7*Math.floor(j/5))%grid.w,(467*j+j*j+13)%grid.h,j%4===0?'445784':'263865');
for(const k of [1,4]) {
  const r=grid.w-k-1,b=grid.h-k-1;
  grid.path([[k+6,k],[r-6,k],[r,k+6],[r,b-6],[r-6,b],[k+6,b],[k,b-6],[k,k+6]],k===1?gilt[3]:stone[3],0,true);
}
for(const x of [5,306])for(const y of [5,306])star(grid,x,y,4,frost);
const all=[...sprites.values()];
function station(x,y,image,lit=false){
  oct(grid,x,y,35,35,5,lit?'223960':'19274c',lit?'50689e':'2f4471');
  grid.line(x+7,y,x+27,y,lit?pearl[3]:stone[3]);
  grid.line(x+7,y+34,x+27,y+34,lit?stone[3]:stone[2]);
  grid.stamp(image,x+2,y+1);
}
for(let i=0;i<32;i++){
  const r=Math.floor(i/8),c=i%8;
  station(9+c*37,9+r*37+(r>=2?4:0),all[i+3],r<2&&c%2===1);
}
for(let i=0;i<18;i++)station(9+i%6*37,161+37*Math.floor(i/6),all[i+35]);
oct(grid,231,161,72,109,6,'162344',stone[2]);
for(const x of [239,294])for(const y of [171,259])star(grid,x,y,2,gilt);
grid.stamp(dress(false,true),231,184);grid.stamp(dress(true,false),267,184);
for(const y of [175,257]){
  grid.line(245,y,288,y,stone[3]);star(grid,266,y,4,frost);
}
grid.line(22,84,289,84,'46577f');
star(grid,155,84,3,gilt);
for(const x of [21,221]){
  grid.line(x,287,x+68,287,'76607a');grid.line(x+11,289,x+57,289,'485477');
  for(const i of [0,34,68])star(grid,x+i,287,i===34?4:2,gilt);
}
for(let i=0;i<3;i++)grid.stamp(all[i],99+i*40,272);
const page=new Canvas(grid.w*4,grid.h*4);page.stamp(grid,0,0,4);
page.save(join(base,'preview.png'));
if(process.env.UT_PROOF) {
  mkdirSync(process.env.UT_PROOF,{recursive:true});
  page.save(join(process.env.UT_PROOF,'gallery.png'));
}
console.log('53 square icons, 8 animated overrides, 8 relief models and 4 armour atlases written.');
