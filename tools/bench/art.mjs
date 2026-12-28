import { Canvas,point,star,cut,lerp,oval,TAU,pearl as P,gilt as G,frost as I,
         violet as V,stone as S,ink,duo } from '../../parts/gear/moon.mjs';
import { join } from 'node:path';
import { readFileSync } from 'node:fs';
import { root } from './inputs.mjs';

// An open observatory carried by two banks of stairs. The centre of the orrery
// is the equipment anchor in the responsive layout and in exported pictures.
export function backdrop() {
  const w=208,h=184,x=104,y=85;
  const c=new Canvas(w,h);
  let seed=713194;
  const rand=()=> (seed=(Math.imul(seed,1664525)+1013904223)>>>0) / 4294967296;
  function glow(cx,cy,r,col,power) {
    for(let i=Math.max(0,cx-r);i<=Math.min(w-1,cx+r);i++)
      for(let j=Math.max(0,cy-r);j<=Math.min(h-1,cy+r);j++) {
        const d=1-Math.hypot(i-cx,j-cy)/r;
        if(d>0)c.p(i,j,lerp(c.get(i,j),col,d*d*power));
      }
  }
  function ray(cx,cy,r,p=I) {
    glow(cx,cy,4*r,p[3],.65);
    star(c,cx,cy,r,p);
  }
  for(let j=0;j<h;j++)for(let i=0;i<w;i++) {
    const a=(j+Math.sin(i*.09)*3+rand()*3)/h;
    let col=a<.68?lerp('090d27','314787',a/.68):lerp('314787','cdabdf',(a-.68)/.32);
    const ridge=28+Math.sin(i*.044)*8+Math.sin(i*.20)*2.8+i*.41;
    const m=Math.cos(j*.41+i*.018)+Math.sin(j*.124-i*.13)*.7+rand()*.76;
    const distance=Math.abs(ridge+m*4-j);
    const f=Math.max(0,1-distance/(31+Math.sin(i*.25)*5));
    col=lerp(col,i>98?'7187e7':'7773d0',f*f*(.61+rand()*.4));
    if(f>.4&&rand()>.96)col=lerp(col,'d7f1ff',f*rand()*.76);
    c.p(i,j,col);
  }
  glow(11,32,57,'587afd',.27);glow(184,106,62,'b46ecd',.5);
  for(let j=0;j<350;j++)c.p(rand()*w,rand()*142,lerp('2a5484',j%6?'a9dcff':'ffe2b3',rand()));
  // Narrow moon, star clusters and the Golden Bough asterism.
  c.circle(20,23,9,G[3]);c.circle(20,23,8,G[5]);c.circle(23,20,8,'273767');
  glow(16,25,21,'fff4c7',.27);
  const chain=[[157,9],[177,19],[190,12],[198,34],[174,38],[177,19]];
  c.path(chain,'546caa');
  for(const [i,j] of chain)ray(i,j,1);
  for(const [i,j,r] of [[18,48,2],[146,13,1],[8,12,1],[39,16,2],[15,72,1],[193,44,2],[180,83,1],[166,22,1],[82,6,1]])ray(i,j,r);
  c.line(158,30,170,24,'5579ac');c.line(158,30,162,28,I[4]);ray(158,30,1);
  for(let k=0;k<3;k++){
    let drift=0;
    for(let i=0;i<w;i++) {
      drift=drift*.68+rand()*2.5-1.25;
      const a=Math.round(117+13*k+Math.sin(i*.067+1.8*k)*9+Math.abs((i+11*k)%49-24)*.39+drift);
      c.box(i,a,1,h-a,['534e96','333d7e','202d59'][k]);
      c.p(i,a,['b2b8f7','8790d1','50619d'][k]);
    }
  }
  for(let i=0;i<9;i++){
    const xx=Math.round(i*26+rand()*8-3),yy=Math.round(114+rand()*17);
    c.box(xx-3,yy,7,23,'233563');c.box(xx-2,yy,2,20,'5872ae');
    c.box(xx-4,yy-1,9,2,P[3]);c.p(xx,yy-4,I[5]);c.line(xx,yy+3,xx,yy+8,G[3]);
  }
  const ring=(d,col)=>oval(c,x,y,d,d,0,col);
  const pos=(a,d)=>point(x,y,d,a);
  // Semi-transparent, curved armillary bands enclose an indigo lens.
  for(let i=x-70;i<=x+70;i++)for(let j=y-70;j<=y+70;j++){
    const d=Math.hypot(i-x,j-y);if(d>70)continue;
    const plate=d<54?lerp('254884','101d42',d/54):'172856';
    c.p(i,j,lerp(c.get(i,j),plate,d<54?.86:.61));
  }
  ring(71,'56669d');ring(69,P[3]);ring(66,'4b5d97');
  ring(62,'8e7c80');ring(61,G[4]);ring(59,'53547c');
  ring(54,'8099c9');ring(52,'334672');ring(44,'3a568b');
  for(let n=0;n<64;n++){
    const a=n*TAU/64;
    c.line(...pos(a,n%4===0?62:64),...pos(a,65),n%4===0?G[4]:P[3]);
    if(n%8===0){
      const p=pos(a,54);
      c.line(...p,...pos(a+TAU*3/8,54),'476297');
      c.line(...p,...pos(a-TAU*3/8,54),'334b7f');
      c.poly([pos(a,59),pos(a+.06,54),pos(a,43),pos(a-.06,54)],'5f7fb1',P[3]);
      c.line(...pos(a,46),...pos(a,56),G[5]);c.p(...p,I[6]);
    }
  }
  oval(c,x,y,84,25,-.53,'a28a7c',0,Math.PI);
  oval(c,x,y,84,25,-.53,'52669a',Math.PI,TAU);
  for(let k=0;k<8;k++) {
    const a=k*TAU/8,[u,v]=pos(a,68),r=k%2?4:6;
    c.poly([pos(a,78),pos(a+.11,68),pos(a,57),pos(a-.11,68)],ink,P[3]);
    c.poly([pos(a,76),pos(a+.077,68),pos(a,60),pos(a-.077,68)],S[2],G[3]);
    cut(c,u,v,r-1,r+2,k%2?V:I,ink);ray(u,v,1);
  }
  for(let k=0;k<178;k++){
    const a=rand()*TAU,d=rand()*48;
    c.p(...pos(a,d),lerp('2f5890','a8eae9',rand()*.73));
  }
  for(const [u,v] of [[-34,-25],[30,29],[34,-18],[-37,16],[-5,-43],[20,37]])ray(x+u,y+v,1,I);
  ray(26,104,3,G);ray(181,64,3,I);
  // Fluted marble pylons with loose, two-tone crystal pendants above their capitals.
  const pillar=(xx,yy,s,p)=>{
    const slab=(dy,rx,depth,col)=>c.box(xx-rx*s,yy+dy*s,rx*s*2+1,s*depth,col);
    slab(0,5,36,ink);
    const widths=[P[3],P[4],P[5],P[3],S[3],S[1],S[2],P[2],S[3]];
    widths.forEach((col,k)=>c.box(xx+(k-4)*s,yy,s,32*s,col));
    c.box(xx,yy+2*s,s,14*s,G[3]);c.box(xx+s,yy+2*s,s,13*s,P[5]);
    for(const y0 of [0,18,28]){
      slab(y0-1,6,3,ink);slab(y0,6,1,P[2]);slab(y0,4,1,P[5]);slab(y0+1,5,1,G[3]);
    }
    slab(-3,7,2,S[2]);slab(-4,8,1,P[5]);slab(-2,7,1,G[3]);slab(-5,5,1,P[2]);
    for(const side of [-1,1]){
      c.line(xx+side*4*s,yy-15*s,xx+side*6*s,yy-5*s,P[5]);
      c.line(xx+side*4*s,yy-14*s,xx+side*3*s,yy-7*s,G[3]);
      c.line(xx+side*6*s,yy-5*s,xx+side*4*s,yy-7*s,S[2]);
    }
    cut(c,xx,yy-12*s,3*s,6*s,p,S[2]);glow(xx,yy-12*s,9*s,p[3],.36);
    ray(xx,yy-19*s,s,p);cut(c,xx,yy+5*s,2*s,3*s,p,S[2]);
    slab(23,8,3,S[1]);slab(23,8,1,P[3]);slab(25,8,1,G[2]);
  };
  for(let i=0;i<10;i++){
    const u=i*8,v=146+3*i;
    for(const sx of [u,199-u]) {
      c.box(sx,v,10,36,'192447');c.box(sx,v,10,1,P[3]);
      c.box(sx,v+1,10,1,S[2]);c.box(sx,v+5,10,1,G[2]);
    }
  }
  pillar(34,139,1,V);pillar(174,138,1,I);
  pillar(8,116,2,I);pillar(200,116,2,V);
  for(let i=0;i<w;i++){
    const j=Math.round(175-Math.abs(i-x)*.18+Math.sin(i*.124)*3+rand()*3);
    c.box(i,j,1,h-j,'0f1734');
    if(rand()>.74)c.p(i,j-rand()*6,'5d76bd');
  }
  for(let j=h-23;j<h;j++)for(let i=0;i<w;i++)
    c.p(i,j,lerp(c.get(i,j),'0b122a',(j-h+24)/24));
  const path=join(root,'observatory.png');c.save(path);
  return 'data:image/png;base64,'+readFileSync(path).toString('base64');
}
