// Procedural 32-pixel engraving tools. No source texture or external artwork is imported.
import fs from 'node:fs';
import path from 'node:path';
import zlib from 'node:zlib';
export function color(hex) {return (typeof hex==='string'?parseInt(hex.replace('#',''),16):hex)>>>0;}
export function tint(c,delta) {
 let n=color(c);return [16,8,0].reduce((out,k)=>out|(Math.min(255,Math.max(0,Math.round((n>>k&255)+delta)))<<k),0);
}
export function mix(a,b,t) {
 a=color(a);b=color(b);
 return [16,8,0].reduce((out,k)=>out|(Math.round((a>>k&255)*(1-t)+(b>>k&255)*t)<<k),0);
}
export const tau=Math.PI*2;
function chunk(label,value) {
 const name=Buffer.from(label),data=Buffer.concat([name,value]),four=v=>{let w=Buffer.alloc(4);w.writeUInt32BE(v>>>0);return w;};
 let c=0xffffffff;
 for(let byte of data){c^=byte;for(let j=0;j<8;j++)c=c&1?(0xedb88320^(c>>>1)):c>>>1;}
 return Buffer.concat([four(value.length),data,four(c^0xffffffff)]);
}
export class Pixel {
 constructor(w=32,h=w) {this.w=w;this.h=h;this.v=new Uint8Array(4*w*h);}
 pt(x,y,c,a=255) {
  x=Math.round(x);y=Math.round(y);
  if(x<0||x>=this.w||y<0||y>=this.h)return this;
  let i=(x+y*this.w)*4,rgb=color(c);this.v[i]=rgb>>16;this.v[i+1]=rgb>>8;this.v[i+2]=rgb;this.v[i+3]=a;
  return this;
 }
 get(x,y){x=Math.round(x);y=Math.round(y);if(x<0||y<0||x>=this.w||y>=this.h)return [0,0];let i=(x+y*this.w)*4;return [(this.v[i]<<16)|(this.v[i+1]<<8)|this.v[i+2],this.v[i+3]];}
 line(x,y,u,v,c,w=1) {let n=Math.ceil(Math.max(1,Math.abs(u-x),Math.abs(v-y)));for(let i=0;i<=n;i++)this.fill(Math.round(x+(u-x)*i/n-(w-1)/2),Math.round(y+(v-y)*i/n-(w-1)/2),w,w,c);return this;}
 fill(x,y,w,h,c,a=255){for(let i=0;i<w;i++)for(let j=0;j<h;j++)this.pt(x+i,y+j,c,a);return this;}
 stroke(x,y,w,h,c){return this.fill(x,y,w,1,c).fill(x,y+h-1,w,1,c).fill(x,y,1,h,c).fill(x+w-1,y,1,h,c);}
 oval(x,y,r,ry,c,wall=100,a=255) {
  for(let i=Math.floor(-r);i<=Math.ceil(r);i++)for(let j=Math.floor(-ry);j<=Math.ceil(ry);j++) {
   const t=(i/r)**2+(j/ry)**2,u=wall>=Math.min(r,ry)?2:(i/(r-wall))**2+(j/(ry-wall))**2;
   if(t<=1.02 && u>=1)this.pt(x+i,y+j,c,a);
  }
  return this;
 }
 ring(x,y,r,c,w=1){return this.oval(x,y,r,r,c,w);}
 dot(x,y,r,c){return this.oval(x,y,r,r,c);}
 gem(x,y,r,h,c){
  for(let j=-h;j<=h;j++){
   let span=Math.round(r*(1-Math.abs(j/h)));
   for(let i=-span;i<=span;i++){
    let d=i===-span&&j<=0?85:i<0?j<0?46:14:i>0?j<0?-12:-43:40;
    this.pt(x+i,y+j,tint(c,d));
   }
  }
  return this.line(x-r,y,x,y-h,tint(c,84)).line(x,y+h,x+r,y,tint(c,-60));
 }
 star(x,y,r,c){this.line(x-r,y,x+r,y,c).line(x,y-r,x,y+r,c);if(r>2)this.fill(x-1,y-1,3,3,c);return this.pt(x,y,0xffffff);}
 poly(c,...points) {
  const n=points.length;
  for(let y=0;y<this.h;y++) for(let x=0;x<this.w;x++){
   let inPoly=false;
   for(let i=0,j=n-2;i<n;j=i,i+=2) {
     let a=points[i],b=points[i+1],u=points[j],v=points[j+1];
     if ((b>y)!==(v>y) && x<(u-a)*(y-b)/(v-b)+a) inPoly=!inPoly;
   }
   if(inPoly)this.pt(x,y,c);
  }
  for(let i=0;i<n;i+=2)this.line(points[i],points[i+1],points[(i+2)%n],points[(i+3)%n],c);
  return this;
 }
 rim(c=0x0d1425) {
  let p=new Pixel(this.w,this.h);
  for(let x=0;x<this.w;x++)for(let y=0;y<this.h;y++)if(this.get(x,y)[1])p.fill(x-1,y-1,3,3,c);
  p.blit(this);this.v=p.v;return this;
 }
 blit(p,x=0,y=0,scale=1,reflect=false){
  for(let i=0;i<p.w;i++)for(let j=0;j<p.h;j++){
    let [c,a]=p.get(i,j);if(a)this.fill(x+(reflect?p.w-1-i:i)*scale,y+j*scale,scale,scale,c,a);
  }
  return this;
 }
 save(file) {
  let header=Buffer.alloc(13);header.writeUInt32BE(this.w);header.writeUInt32BE(this.h,4);header[8]=8;header[9]=6;
  let raw=Buffer.alloc((1+4*this.w)*this.h);
  for(let j=0;j<this.h;j++)raw.set(this.v.subarray(j*4*this.w,(j+1)*4*this.w),j*(1+4*this.w)+1);
  const fileBytes=Buffer.concat([Buffer.from([137,80,78,71,13,10,26,10]),chunk('IHDR',header),chunk('IDAT',zlib.deflateSync(raw,{level:9})),chunk('IEND',Buffer.alloc(0))]);
  fs.mkdirSync(path.dirname(file),{recursive:true});fs.writeFileSync(file,fileBytes);return this;
 }
}
