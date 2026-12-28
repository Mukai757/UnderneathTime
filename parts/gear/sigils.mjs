import { Canvas, dark,ink,stone as S,pearl as P,gilt as G,frost as I,violet as V,lapis as B,lagoon as L,rose as R,
         star,cut,oval,oct,duo,point,lerp,TAU } from './moon.mjs';

const medals={
  logic:{gem:V,edge:V,body:'201944'},
  common:{gem:G,edge:P,body:'292445'},
  blade:{gem:R,edge:R,body:'311b40'},
  pick:{gem:L,edge:I,body:'092944'},
  suit:{gem:B,edge:B,body:'121e4b'}
};
// A few motifs cut wider than the etched marks of the first edition.
const redraw={
  module_copy:'1111100/1000100/1011111/1010001/1111101/0010001/0011111',
  module_regrow:'0000110/0001011/0101010/0111100/0010000/1000001/0111110',
  module_loop:'0011100/0100010/1110001/0100101/1000111/0100010/0011100',
  module_amplify:'0001000/0011100/0111110/1001001/0011100/0101010/1001001',
  module_stability:'0001000/0101010/0111110/0001000/1001001/0111110/0001000',
  module_inversion:'0010000/0111110/1010001/0000000/1000101/0111110/0000100',
  module_repair:'0000110/0000100/0000111/0001100/0011000/0110000/1100000',
  module_challenge:'1001001/1101011/1011101/1111111/0001000/0001000/0111110',
  module_combo:'0100100/1001001/1001001/1111111/1001001/1001001/0100100',
  module_corrosion:'0001000/0010100/0010100/0100010/1100001/1110001/0111110',
  module_reversal:'0011100/0100010/1111001/0101001/0001101/1000010/0111100',
  module_heat:'0001000/0011000/1011010/1111111/1101011/1001001/0111110',
  module_preservation:'1111111/1100011/1100011/1000001/1011101/1011101/1111111',
  module_static_time:'1100011/1011101/0110110/0110110/0110110/1011101/1100011',
  module_speed:'1001000/0100100/0010010/0001001/0010010/0100100/1001000',
  module_haste:'0111100/1000110/0011111/0010010/0100001/1000001/0000000',
  module_purge:'0001000/0101010/0011100/1111111/0011100/0101010/0001000',
  module_lantern:'0011100/0100010/0111110/0101010/0101010/0111110/0001000',
  module_evade:'0000011/0100110/0011000/0110100/1100010/0001101/0011010'
};
export function runeFace(item) {
  const c=new Canvas();
  const a=duo(c);
  const {family}=item;
  const {gem:p,edge,body}=medals[family];
  if(family==='logic') {
    // Delicate suspended amethyst tablet, four cardinal tips.
    c.poly([[15,0],[17,0],[22,6],[27,6],[27,10],[31,15],[31,17],[26,22],[26,26],[22,26],[16,31],[15,31],[10,26],[5,26],[5,21],[0,17],[0,15],[5,10],[5,5],[10,5]],p[1],ink);
    oct(c,4,4,24,24,5,p[2],S[0]);
    oct(c,5,5,22,22,5,p[1],p[4]);
    oct(c,6,6,20,20,4,body,p[2]);
    a.line([[1,15],[5,11],[6,8],[10,6],[15,1]],P[4]);
    a.line([[1,16],[5,20],[6,23],[10,25],[15,30]],P[2]);
    a.line([[4,12],[3,16],[4,19]],p[4]);
    a.line([[9,5],[13,5],[15,3]],p[5]);
    a.line([[10,26],[14,26],[15,28]],G[3]);
    a.pixels(5,5,2,2,p[4]);a.pixels(5,24,2,2,p[3]);
    c.box(15,2,2,3,p[5]);c.box(15,27,2,3,p[3]);
  } else if(family==='common') {
    // A silver eclipse on a thin champagne meridian.
    c.circle(15.5,15.5,14.4,ink);
    c.circle(15.5,15.5,13.4,P[2]);
    c.circle(15.5,15.5,11.9,G[2]);
    c.circle(15.5,15.5,11.1,body);
    oval(c,15.5,15.5,13,13,0,P[5],3.5,5.9);
    oval(c,15.5,15.5,11.5,11.5,0,G[4],1.7,3.5);
    oval(c,15.5,15.5,11.5,11.5,0,P[3],-.7,1.2);
    for(let i=0;i<4;i++) {
      const [x,y]=point(15.5,15.5,13.15,(i+.5)*TAU/4);
      cut(c,x,y,2,2,G,ink);
    }
    for(let i=0;i<4;i++) {
      const [x,y]=point(15.5,15.5,12.8,i*TAU/4);
      cut(c,x,y,3,3,I,S[0]);
    }
  } else if(family==='blade') {
    // A rose-quartz spearhead and two small, swept silver fins.
    c.poly([[15,0],[23,6],[28,4],[28,17],[25,23],[16,31],[15,31],[6,23],[3,17],[3,4],[8,6]],p[1],ink);
    c.poly([[15,2],[22,6],[26,8],[26,19],[15,29],[5,19],[5,8],[9,6]],p[2],p[4]);
    oct(c,6,6,20,20,4,body,p[1]);
    a.poly([[1,4],[8,8],[5,13],[6,20],[3,17]],P[2],ink);
    a.line([[2,6],[6,8],[4,13]],P[5]);a.line([[3,11],[4,16],[6,20]],p[3]);
    a.line([[6,20],[9,24],[15,29]],p[4]);
    a.line([[12,25],[15,27]],G[4]);a.line([[9,6],[15,2]],P[4]);a.pixels(3,14,2,2,p[4]);
    c.box(15,2,2,4,p[5]);c.box(15,26,2,3,p[3]);
  } else if(family==='pick') {
    // An angular aquamarine geode gripped by a split crescent.
    oct(c,0,3,32,26,8,p[1],ink);
    oct(c,2,5,28,22,6,p[2],p[4]);
    oct(c,4,6,24,20,4,body,p[1]);
    a.poly([[1,10],[4,7],[10,3],[13,3],[8,8],[5,12],[4,19],[2,21]],p[2],ink);
    a.line([[1,11],[4,7],[10,4],[7,7],[4,10]],P[4]);
    a.line([[2,13],[3,11],[4,12],[3,17]],p[4]);
    a.line([[3,21],[10,26],[15,26]],P[2]);a.line([[4,21],[10,25]],p[4]);
    a.line([[10,6],[15,5]],G[3]);a.line([[7,26],[12,28],[15,28]],G[2]);
    c.box(14,3,4,3,S[0]);c.box(15,3,2,3,p[4]);c.box(15,26,2,3,p[4]);
    a.pixels(1,15,3,2,P[5]);
  } else if(family==='suit') {
    // Star-guard shield. The deep point locates armour runes by shape alone.
    c.poly([[3,3],[10,4],[15,1],[21,4],[28,3],[29,5],[27,20],[24,25],[15,31],[7,25],[4,20],[2,5]],S[2],ink);
    c.poly([[5,5],[11,6],[15,3],[21,6],[26,5],[25,21],[16,28],[6,21]],body,p[3]);
    a.line([[3,5],[10,6],[15,3]],P[5]);
    a.line([[3,6],[4,14],[6,21],[10,25],[15,29]],P[3]);
    a.line([[5,8],[7,9],[7,12]],p[4]);a.line([[5,19],[8,23],[14,27]],p[4]);
    a.pixels(4,14,2,4,p[2]);a.pixels(4,14,2,2,p[5]);
    c.box(15,3,2,4,G[4]);c.box(15,26,2,3,G[3]);
    a.line([[8,23],[13,25],[15,26]],p[2]);
  } else throw Error(family);
  const glyph=redraw[item.id]?.split('/')??item.glyph;
  for(let pass=0;pass<2;pass++)for(let y=0;y<7;y++)for(let x=0;x<7;x++)if(glyph[y][x]==='1') {
    const a=9+2*x,b=9+2*y;
    if(pass===0)c.box(a-1,b-1,4,4,lerp(body,p[2],.30));
    else {
      const light=y+x<=6;
      c.box(a,b,2,2,light?p[5]:p[4]);
      c.p(a,b,p[6]);
      c.p(a+1,b+1,light?p[4]:p[3]);
    }
  }
  // Keep every 2×2 glyph bit bright enough for a nearest-neighbour 16px sampler.
  return c;
}

export function socket(rank) {
  const c=new Canvas();
  const p=[I,B,V][rank];
  if(rank===0) {
    oct(c,2,2,28,28,7,S[2],ink);
    oct(c,3,3,26,26,6,P[2],P[5]);
    oct(c,5,5,22,22,5,dark,G[3]);
    for(let j=0;j<4;j++) {
      const a=j*TAU/4;
      const [x,y]=point(15.5,15.5,12.6,a);
      cut(c,x,y,3,3,p,ink);
      const [i,k]=point(15.5,15.5,12.8,a+Math.PI/4);
      cut(c,i,k,2,2,G,S[1]);
    }
    c.circle(15.5,15.5,8.2,S[2]);c.circle(15.5,15.5,7.2,S[0]);
    c.box(14,8,2,8,p[5]);c.path([[15,16],[20,19]],p[4],1);c.path([[15,15],[20,18]],p[5]);
    cut(c,15,15,3,3,G,G[2]);c.p(11,16,p[3]);c.p(19,11,p[4]);
  } else {
    const n=rank===1?6:8;
    c.circle(15.5,15.5,12.5,ink);c.circle(15.5,15.5,11.5,P[3]);
    c.circle(15.5,15.5,10.1,S[2]);c.circle(15.5,15.5,8.9,dark);
    oval(c,15.5,15.5,11.3,11.3,0,P[5],Math.PI*.8,Math.PI*1.99);
    oval(c,15.5,15.5,9.2,9.2,0,G[3]);
    for(let j=0;j<n;j++) {
      const a=j*TAU/n;
      const [x,y]=point(15.5,15.5,12.3,a);
      cut(c,x,y,3,3,j%2===0?p:I,S[0]);
      c.p(x,y-1,p[6]);
    }
    cut(c,15,15,5,7,p,p[0]);c.p(16,12,p[6]);c.p(15,19,p[4]);
    if(rank===2) {
      oval(c,15.5,15.5,16,4,-.48,G[3],.1,3.4);
      oval(c,15.5,15.5,16,4,-.48,P[5],1.24,2.74);
      star(c,26,11,2,I);star(c,6,23,2,V);
    } else {
      c.line(8,15,13,15,p[4]);c.line(17,15,22,15,p[4]);c.box(14,14,3,3,p[5]);
    }
  }
  return c;
}
