// Shared pigments for pearl, starstone and cold, cut crystals. No external art.
import {Canvas} from './pixel.mjs';
export {Canvas};
export const ink='080e27', dark='101a39';
export const stone=['111831','202c54','354775','566ba1','8eabe1','cad7f8'];
export const pearl=['35426b','596a9c','8799c4','b3c4e1','d8e3f7','eef4ff','ffffff'];
export const gilt=['422d46','77516a','a37b63','d8b77c','f5db9f','fff1cd','fffdec'];
export const frost=['111e4b','213e79','376eae','55addb','83dfff','cefbff','faffff'];
export const violet=['281c51','453282','7561c4','ae91ec','d4c6ff','eee7ff','fffaff'];
export const lapis=['11214b','233776','365cb4','7092e8','94c8ff','d6e9ff','fcfeff'];
export const rose=['3a1e48','66295d','a64e82','dc8eac','ffbacc','ffe6ea','fffdfe'];
export const lagoon=['0b2847','154066','237c9b','36b8ce','7ce5ee','c3ffff','f9ffff'];
export const tarn=['121638','272c59','494877','716e9d','aaa9cf','d4d4ed'];
export const TAU=2*Math.PI;
export const lerp=(a,b,t)=>{
  t=Math.max(0,Math.min(1,t));
  return [0,2,4].map(i=>Math.round(parseInt(a.slice(i,i+2),16)*(1-t)+parseInt(b.slice(i,i+2),16)*t).toString(16).padStart(2,'0')).join('');
};
export const point=(x,y,r,a)=>[Math.round(x+Math.sin(a)*r),Math.round(y-Math.cos(a)*r)];
export function star(c,x,y,r=2,p=frost) {
  if(r>=3) {
    const l=Math.max(1,Math.floor(r*.51));
    c.line(x-l,y-l,x+l,y+l,p[2]);c.line(x-l,y+l,x+l,y-l,p[3]);
    c.circle(x,y,r*.46,p[4]);
  }
  c.line(x-r,y,x+r,y,p[3]);c.line(x,y-r,x,y+r,p[4]);
  c.line(x-r+1,y,x+r-1,y,p[5]);c.line(x,y-r+1,x,y+r-1,p[5]);
  c.p(x,y,p[6]);
}
export function oval(c,x,y,w,h,a,color,start=0,end=TAU) {
  let old;
  for(let t=start;t<end;t+=.025) {
    const i=Math.cos(t)*w,j=Math.sin(t)*h;
    const pt=[Math.round(x+i*Math.cos(a)-j*Math.sin(a)),Math.round(y+i*Math.sin(a)+j*Math.cos(a))];
    if(old)c.line(...old,...pt,color);
    old=pt;
  }
}
export function cut(c,x,y,rx,ry,p=frost,edge=ink) {
  const pts=[[x,y-ry],[x+rx,y],[x,y+ry],[x-rx,y]];
  c.poly(pts,p[1],edge);
  if(rx<2||ry<2) {c.p(x,y,p[5]);return;}
  const top=y-ry+1,bottom=y+ry-1,left=x-rx+1,right=x+rx-1;
  c.poly([[x,top],[x,y],[left,y]],p[5]);
  c.poly([[x,top],[right,y],[x,y]],p[3]);
  c.poly([[x,bottom],[left,y],[x,y]],p[4]);
  c.poly([[x,bottom],[right,y],[x,y]],p[2]);
  c.p(x-1,y,p[6]);c.p(x,y-1,p[5]);c.p(x,y,p[4]);
  if(ry>=4)c.line(x,y-2,x,y+1,p[5]);
}
export function oct(c,x,y,w,h,b,body,edge) {
  const r=x+w-1,t=y+h-1;
  c.poly([[x+b,y],[r-b,y],[r,y+b],[r,t-b],[r-b,t],[x+b,t],[x,t-b],[x,y+b]],body,edge);
}
export function duo(c,axis=15.5) {
  const reflect=pts=>pts.map(([x,y])=>[2*axis-x,y]);
  return {
    poly:(pts,col,outline)=>{c.poly(pts,col,outline);c.poly(reflect(pts),col,outline);},
    line:(pts,col,t=0)=>{c.path(pts,col,t);c.path(reflect(pts),col,t);},
    pixels:(x,y,w,h,col)=>{c.box(x,y,w,h,col);c.box(2*axis-x-w+1,y,w,h,col);},
    dot:(x,y,col)=>{c.p(x,y,col);c.p(2*axis-x,y,col);}
  };
}
export function mirror(c) {
  const m=new Canvas(c.w,c.h);
  for(let y=0;y<c.h;y++)for(let x=0;x<c.w;x++)m.p(y,x,c.get(x,y));
  return m;
}
export function copy(c) {
  const out=new Canvas(c.w,c.h);out.pixels=c.pixels.slice();return out;
}
export function mirrorStroke(c,pts,col) {
  c.path(pts,col);
  c.path(pts.map(([x,y])=>[31-y,31-x]),col);
}
// Ambient sheen slides down the light-facing facets without moving alpha boundaries.
export function flow(base,p,frame,period=16) {
  const c=copy(base);
  const phase=frame/period;
  for(let y=0;y<c.h;y++)for(let x=0;x<c.w;x++) {
    const pos=y*c.w+x,a=base.pixels[pos];
    if(!a||a===ink||a===dark)continue;
    const k=(y-x*.55+95)/45-phase;
    const v=k-Math.round(k);
    const glint=Math.max(0,1-Math.abs(v)*10);
    const luma=parseInt(a.slice(0,2),16)*.23+parseInt(a.slice(2,4),16)*.6+parseInt(a.slice(4,6),16)*.17;
    const gleam=Math.sin(TAU*(phase+(x+y)*.015))*.5+.5;
    if(luma<116) c.pixels[pos]=lerp(a,p[3],glint*.22);
    else if(gilt.includes(a)) c.pixels[pos]=lerp(a,gilt[6],glint*.75);
    else if(luma>=220) c.pixels[pos]=lerp(a,p[4],gleam*.21*(1-glint));
    else {
      c.pixels[pos]=lerp(lerp(a,p[4],gleam*.19),p[6],glint*(.6+.35*glint));
    }
  }
  return c;
}
