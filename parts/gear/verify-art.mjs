// Run after art.mjs. Verify saved PNGs, model references and every step of the
// relief without starting Minecraft. UT_PROOF additionally saves a rotated view.
import assert from 'node:assert/strict';
import {join,dirname} from 'node:path';
import {fileURLToPath} from 'node:url';
import {readFileSync} from 'node:fs';
import {inflateSync} from 'node:zlib';
import {catalog,hardware} from './catalog.mjs';
import {Canvas,lerp} from './moon.mjs';
import {carving} from './model.mjs';
const assets=join(dirname(fileURLToPath(import.meta.url)),'../../src/main/resources/assets/underneathtime');
function json(path){return JSON.parse(readFileSync(join(assets,path),'utf8'));}
function png(file,w,h) {
  const bytes=readFileSync(join(assets,'textures',file+'.png'));
  assert.equal(bytes.readUInt32BE(16),w,file);assert.equal(bytes.readUInt32BE(20),h,file);
  assert.equal(bytes[24],8);assert.equal(bytes[25],6);
  const body=[];
  for(let pos=8;pos<bytes.length-8;) {
    const n=bytes.readUInt32BE(pos);
    if(bytes.toString('ascii',pos+4,pos+8)==='IDAT')body.push(bytes.subarray(pos+8,pos+8+n));
    pos+=12+n;
  }
  const data=inflateSync(Buffer.concat(body));
  assert.equal(data.length,h*(w*4+1));
  const tex=new Canvas(w,h);
  for(let y=0;y<h;y++) {
    const start=y*(w*4+1);
    // This generator writes RGBA rows using PNG None.
    assert.equal(data[start],0);
    for(let x=0;x<w;x++) {
      const pos=start+1+x*4;
      const alpha=data[pos+3];
      assert.ok(alpha===0||alpha===255);
      if(alpha)tex.p(x,y,data.toString('hex',pos,pos+3));
    }
  }
  return tex;
}
function checkMesh(model,id,power) {
  const {relief:z}=carving(id,power);
  const visible=new Set();
  for(const {from:[xa,ya,za],to:[xb,yb,zb],faces} of model.elements) {
    assert.ok(xa>=0&&xb<=16&&xa<xb&&ya>=0&&yb<=16&&ya<yb&&za>=0&&zb<=16&&za<zb);
    assert.equal(za+zb,16);
    for(const [dir,f] of Object.entries(faces)){
      assert.ok(['east','south','north','west','up','down'].includes(dir));
      assert.ok(f.uv.every(v=>v>=0&&v<=16));
      assert.equal(f.texture,'#layer0');
      if(f.forge_data)assert.ok(power&&f.forge_data.block_light<=15);
      if(dir==='south')assert.deepEqual(f.uv,[xa,16-yb,xb,16-ya]);
      if(dir==='north')assert.deepEqual(f.uv,[xb,16-yb,xa,16-ya]);
      for(let j=(16-yb)*2;j<(16-ya)*2;j++)for(let i=xa*2;i<xb*2;i++){
        const key=[dir,i,j].join(':');
        assert.equal(z(i,j),zb-8,key);
        assert.ok(!visible.has(key),key);
        visible.add(key);
      }
    }
  }
  for(let y=0;y<32;y++)for(let x=0;x<32;x++) {
    const d=z(x,y);
    if(!d)continue;
    for(const [dir,h] of [['north',0],['south',0],['west',z(x-1,y)],['east',z(x+1,y)],['up',z(x,y-1)],['down',z(x,y+1)]]) {
      const key=[dir,x,y].join(':');
      if(d>h)assert.ok(visible.delete(key),key);
    }
  }
  assert.equal(visible.size,0);
}
function oblique(model,sprite,yaw,pitch) {
  const s=300,c=new Canvas(s,s),buffer=new Float32Array(s*s).fill(-Infinity);
  const cos=Math.cos(yaw),sin=Math.sin(yaw),a=Math.cos(pitch),b=Math.sin(pitch);
  function point(x,y,z){
    x-=8;y-=8;z-=8;
    const u=x*cos-z*sin,k=x*sin+z*cos;
    return [s*(.5+u/18),s*(.5-(y*a-k*b)/18),y*b+k*a];
  }
  function paint(A,B,C,face,shade) {
    const [x,y,d]=A;
    const dx=B[0]-x,dy=B[1]-y,ex=C[0]-x,ey=C[1]-y;
    const den=dx*ey-dy*ex;
    const [u,v,x2,y2]=face.uv;
    const box=(p,a,b)=>[Math.max(0,Math.floor(p+Math.min(0,a)+Math.min(0,b))),Math.min(s,Math.ceil(p+Math.max(0,a)+Math.max(0,b)))];
    const [xl,xr]=box(x,dx,ex),[yt,yb]=box(y,dy,ey);
    for(let j=yt;j<yb;j++)for(let i=xl;i<xr;i++){
      const px=i+.5-x,py=j+.5-y;
      const h=(px*ey-py*ex)/den,k=(py*dx-px*dy)/den;
      if(h<0||h>=1||k<0||k>=1)continue;
      const z=d+h*(B[2]-d)+k*(C[2]-d);
      if(z<buffer[j*s+i])continue;
      const colour=sprite.get(Math.floor(2*(u+h*(x2-u))),Math.floor(2*(v+k*(y2-v))));
      assert.ok(colour,'A visible face sampled transparent texels');
      c.p(i,j,lerp(colour,'030915',shade));
      buffer[j*s+i]=z;
    }
  }
  for(const {from:[x,y,z],to:[r,t,f],faces:q} of model.elements){
    if(q.south)paint(point(x,t,f),point(r,t,f),point(x,y,f),q.south,0);
    if(q.east)paint(point(r,t,f),point(r,t,z),point(r,y,f),q.east,.22);
    if(q.up)paint(point(x,t,z),point(r,t,z),point(x,t,f),q.up,.08);
  }
  return c;
}
const gallery=new Canvas(1200,600);
gallery.box(0,0,1200,600,'152143');
let count=0,quads=0;
for(const {id} of catalog) {
  const equipment=hardware.slice(3).some(m=>m.id===id);
  for(const lit of equipment?[false,true]:[false]) {
    count++;
    const key=id+(lit?'_active':'');
    const model=json('models/item/'+key+'.json');
    const sprite=png('item/'+key,32,32);
    const layer='item/'+(lit?'gear_flow/':'')+id;
    assert.equal(model.textures.layer0,'underneathtime:'+layer);
    if(equipment&&!lit)assert.deepEqual(model.overrides,[{predicate:{'underneathtime:gear_active':1},model:'underneathtime:item/'+id+'_active'}]);
    else assert.ok(!model.overrides);
    if(lit){
      const film=png(layer,32,512);
      const index=json('textures/'+layer+'.png.mcmeta');
      assert.deepEqual(index.animation,{frametime:3,interpolate:true});
      assert.deepEqual(film.pixels.slice(0,1024),sprite.pixels);
      assert.ok(film.pixels.every((p,i)=>!!p===!!sprite.pixels[i%1024]));
      assert.equal(new Set(Array.from({length:16},(_,t)=>film.pixels.slice(t*1024,(t+1)*1024).join())).size,16);
    }
    const i=hardware.slice(3,7).findIndex(m=>m.id===id);
    if(i>=0){
      checkMesh(model,id,lit);
      quads+=model.elements.reduce((n,b)=>n+Object.keys(b.faces).length,0);
      if(process.env.UT_PROOF)gallery.stamp(oblique(model,sprite,lit?1.08:.62,lit?.27:.29),i*300,lit?300:0);
    } else assert.equal(model.parent,'minecraft:item/generated');
  }
}
for(const layer of [1,2]) {
  const path='models/armor/gear_layer_'+layer;
  const a=png(path,128,64),b=png(path+'_active',128,64);
  assert.ok(a.pixels.every((p,i)=>!!p===!!b.pixels[i]));
  assert.ok(a.pixels.filter((p,i)=>p!==b.pixels[i]).length>16);
}
assert.equal(count,53);
if(process.env.UT_PROOF)gallery.save(join(process.env.UT_PROOF,'relief.png'));
console.log(count+' icons, 128 animation frames, 4 atlases and '+quads+' model faces verified.');
