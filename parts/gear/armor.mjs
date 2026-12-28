import { Canvas, ink, dark,stone as S,pearl as P,gilt as G,frost as I,violet as V,lapis as B,
         cut,star,oval,duo,lerp } from './moon.mjs';

// Unfolded 64 × 32 humanoid armour net at 2 texels per model unit. Each panel is
// painted on a clipped local surface so the mirrored arm and leg islands stay clean.
function plane(w,h,body) {
  const c=new Canvas(w,h);
  if(body)c.box(0,0,w,h,body);
  return c;
}
function shade(c,f) {
  const s=new Canvas(c.w,c.h);
  s.pixels=c.pixels.map(p=>p?lerp(p,ink,f):null);
  return s;
}
function flip(c) {
  const s=new Canvas(c.w,c.h);
  for(let y=0;y<c.h;y++)for(let x=0;x<c.w;x++)s.p(c.w-1-x,y,c.get(x,y));
  return s;
}
function twinkle(c,x,y,active) {
  const p=active?I[5]:I[3];
  c.box(x-1,y-1,4,4,I[2]);c.box(x,y-2,2,6,p);c.box(x-2,y,6,2,p);
  c.box(x,y,2,2,active?I[6]:I[4]);c.p(x-1,y-1,G[4]);c.p(x+2,y+2,G[2]);
}
function helm(c,lit) {
  const glow=lit?I[5]:I[3];
  const cap=plane(16,16,P[2]),capA=duo(cap,7.5);
  capA.line([[0,2],[5,4],[5,11],[0,13]],S[2],1);
  capA.line([[0,2],[5,5],[5,10],[0,13]],P[5]);
  capA.pixels(2,5,2,6,P[3]);capA.line([[0,1],[5,4],[7,4]],G[3]);
  capA.line([[0,14],[5,11],[7,11]],G[3]);
  cap.box(6,0,4,16,S[1]);cap.box(7,0,2,16,S[3]);
  cap.box(7,11,2,5,G[3]);twinkle(cap,7,7,lit);
  c.stamp(cap,16,0);
  const base=plane(16,16);
  base.box(0,0,16,2,S[0]);base.box(0,2,2,14,S[0]);base.box(14,2,2,14,S[0]);
  c.stamp(base,32,0);
  const brow=plane(16,16),a=duo(brow,7.5);
  brow.box(0,0,16,4,P[2]);brow.box(0,0,16,1,P[5]);
  a.poly([[0,1],[4,1],[7,5],[7,7],[3,5],[0,6]],P[4]);
  a.line([[0,4],[3,4],[7,7]],S[1]);a.line([[0,3],[3,3],[7,6]],G[3]);
  a.line([[0,2],[3,2],[6,4]],P[6]);
  a.poly([[0,4],[2,6],[2,10],[3,13],[2,15],[0,15]],P[2],S[1]);
  a.line([[0,5],[0,12],[2,14]],P[4]);a.line([[1,6],[1,9]],glow);
  a.pixels(6,0,2,5,S[1]);a.line([[5,0],[7,3]],G[4]);
  brow.box(7,0,2,7,G[3]);brow.box(7,2,2,3,glow);
  c.stamp(brow,16,16);
  const temple=plane(16,16,S[1]);
  temple.box(0,0,16,5,P[3]);temple.box(0,0,16,1,P[5]);
  temple.poly([[0,2],[6,3],[10,6],[15,6],[15,12],[11,9],[6,9],[3,6]],P[2]);
  temple.path([[0,1],[6,2],[10,5],[15,5]],P[5]);
  temple.path([[0,3],[6,4],[10,7],[15,7]],G[3]);
  temple.path([[2,6],[6,7],[10,10],[13,10],[15,12]],S[3]);
  temple.path([[3,9],[6,10],[10,13],[14,13]],P[2]);
  temple.box(0,12,2,4,P[3]);temple.box(0,5,2,5,P[4]);temple.box(5,6,2,8,S[0]);
  temple.path([[3,9],[6,14],[9,12]],G[3]);
  cut(temple,6,8,3,4,I,S[1]);temple.p(7,8,glow);
  temple.line(10,15,15,15,ink);
  c.stamp(temple,32,16);c.stamp(flip(temple),0,16);
  const back=plane(16,16,S[1]),b=duo(back,7.5);
  back.box(0,0,16,5,P[3]);back.box(0,0,16,1,P[5]);
  b.line([[0,6],[5,7],[7,10]],P[3],1);
  b.line([[0,5],[5,6],[7,9]],P[5]);
  b.line([[0,7],[5,8],[7,10]],G[3]);
  b.line([[0,11],[4,11],[7,14]],P[2]);
  b.line([[0,14],[3,14],[4,15]],G[3]);
  b.line([[5,0],[7,5]],S[3]);back.box(7,0,2,8,G[3]);twinkle(back,7,5,lit);
  c.stamp(back,48,16);
  // The helmet's outer layer floats clear of the eye opening.
  const crest=plane(16,16),o=duo(crest,7.5);
  o.poly([[3,0],[7,2],[7,6],[6,4]],G[3]);
  o.line([[4,0],[7,3]],P[5]);crest.box(7,0,2,6,glow);
  crest.box(6,1,4,2,I[4]);crest.box(7,1,2,2,I[6]);
  c.stamp(crest,80,16);
  const fin=plane(16,16);
  fin.poly([[3,6],[11,0],[14,0],[10,4],[9,6],[5,9]],P[3],S[2]);
  fin.path([[4,6],[11,1],[13,1]],P[6]);fin.path([[7,6],[11,5]],G[4]);
  fin.path([[3,6],[8,4],[12,3]],glow);
  c.stamp(fin,96,16);c.stamp(flip(fin),64,16);
}
function belt(c,lit) {
  c.box(0,19,c.w,5,S[1]);c.box(0,20,c.w,2,P[2]);c.box(0,22,c.w,1,G[3]);
  if(c.w===16) {
    c.box(5,19,6,5,G[2]);c.box(6,19,4,4,S[1]);
    c.box(7,20,2,3,lit?I[5]:I[3]);c.box(6,21,4,1,lit?I[6]:I[4]);
  }
}
function jacket(c,lit) {
  const glow=lit?I[5]:I[3];
  const top=plane(16,8,P[3]);
  top.box(1,1,14,6,S[1]);top.box(3,0,10,8,S[2]);top.box(0,6,16,2,G[3]);
  top.line(0,0,15,0,P[4]);
  c.stamp(top,40,32);c.stamp(plane(16,8,S[1]),56,32);
  const body=plane(16,24,S[1]),a=duo(body,7.5);
  a.poly([[0,0],[3,0],[7,5],[7,11],[0,8]],P[2]);
  a.line([[0,0],[2,0],[6,4]],P[5]);
  a.line([[0,2],[3,3],[6,6]],G[3]);
  a.line([[0,4],[4,6]],P[4],1);a.line([[0,4],[4,6]],P[6]);
  a.line([[0,7],[4,9],[7,10]],P[3]);a.line([[0,8],[4,10],[7,11]],G[3]);
  a.poly([[0,10],[3,12],[7,15],[7,18],[2,16],[0,14]],P[2],S[1]);
  a.line([[0,11],[4,13],[7,15]],P[5]);a.line([[0,13],[4,15],[7,17]],P[3]);
  a.line([[0,15],[4,17],[7,19]],G[3]);a.line([[0,16],[4,18]],S[3]);
  a.line([[2,11],[3,9],[4,7]],S[0]);a.pixels(0,8,2,2,glow);
  a.pixels(6,0,2,4,dark);
  a.line([[3,0],[6,3],[7,4]],P[4]);a.line([[4,0],[7,3]],G[4]);
  a.line([[2,8],[7,3]],S[1]);a.line([[2,8],[7,13]],S[1]);
  a.line([[3,8],[7,4]],G[4]);a.line([[3,8],[7,12]],G[3]);
  a.line([[4,8],[7,5],[7,11]],I[2]);
  a.pixels(5,6,1,1,I[4]);a.pixels(5,10,1,1,I[4]);
  body.box(7,1,2,18,G[2]);twinkle(body,7,8,lit);
  body.box(7,4,2,10,glow);body.box(7,7,2,3,I[6]);body.box(7,15,2,2,glow);belt(body,lit);
  c.stamp(body,40,40);
  const side=plane(8,24,S[1]);
  for(let i=0;i<3;i++) {
    const t=5*i;
    side.poly([[0,t],[4,t+1],[7,t],[7,t+3],[4,t+4],[0,t+3]],i===0?P[2]:S[2]);
    side.path([[0,t],[4,t+1],[7,t]],i===0?P[5]:P[2]);
    side.path([[0,t+3],[4,t+4],[7,t+3]],i===1?G[3]:S[0]);
  }
  side.box(3,7,2,2,glow);belt(side,lit);
  c.stamp(side,32,40);c.stamp(flip(side),56,40);
  const back=plane(16,24,S[1]),b=duo(back,7.5);
  b.poly([[0,0],[5,0],[7,5],[7,11],[0,7]],P[2]);
  b.line([[0,1],[3,1],[7,5]],P[5],1);
  b.line([[0,3],[3,3],[7,7]],G[3]);
  b.line([[0,4],[4,6],[7,9]],P[4]);
  b.line([[0,6],[4,9],[7,11]],P[3]);
  b.line([[0,8],[4,12],[7,13]],G[3]);
  b.line([[1,12],[4,15],[7,16]],S[3]);
  b.line([[1,17],[3,15],[5,17],[7,18]],P[2]);
  oval(back,7.5,10,5.4,5.4,0,S[0]);oval(back,7.5,10,4.4,4.4,0,G[3]);
  back.circle(7.5,10,3.7,S[1]);back.box(7,1,2,4,S[3]);
  twinkle(back,7,9,lit);back.box(7,11,2,6,glow);belt(back,lit);
  c.stamp(back,64,40);
}
function sleeves(c,lit) {
  const top=plane(8,8,P[2]);top.box(1,1,6,6,P[4]);top.box(2,2,4,4,P[1]);
  top.box(3,3,2,2,G[4]);c.stamp(top,88,32);c.stamp(plane(8,8,S[1]),96,32);
  for(let i=0;i<4;i++) {
    const arm=plane(8,24,S[1]),a=duo(arm,3.5);
    arm.box(0,0,8,8,P[2]);arm.box(0,0,8,2,P[5]);
    a.poly([[0,1],[3,3],[3,7],[0,5]],P[4]);a.line([[0,3],[3,5]],P[5]);
    a.line([[0,6],[3,8]],G[3]);a.line([[0,7],[3,9]],S[0]);
    a.line([[0,9],[3,11]],P[2]);a.line([[0,11],[3,13]],S[3]);
    a.line([[0,14],[3,15]],G[2]);
    arm.box(0,15,8,6,P[2]);arm.box(0,16,8,2,P[4]);arm.box(0,21,8,1,G[3]);
    arm.box(0,20,8,1,S[2]);arm.box(0,22,8,1,S[0]);arm.box(0,23,8,1,null);
    arm.box(2,15,4,6,S[1]);arm.box(3,16,2,5,lit?I[4]:I[2]);
    arm.box(2,17,4,2,lit?I[5]:I[3]);
    if(i===0) {
      twinkle(arm,3,4,lit);arm.box(3,1,2,3,G[3]);
      arm.box(3,16,2,4,lit?I[6]:I[4]);
    }else if(i!==2){
      arm.box(3,4,2,3,lit?I[5]:I[3]);arm.box(3,10,2,2,I[3]);
    }
    c.stamp(i===2?shade(arm,.24):arm,80+8*i,40);
  }
}
function greaves(c,lit) {
  for(let i=0;i<4;i++) {
    const beltFace=plane(i%2?16:8,24);
    beltFace.box(0,17,beltFace.w,2,S[2]);belt(beltFace,lit);
    c.stamp(beltFace,[32,40,56,64][i],40);
  }
  c.stamp(plane(16,8,S[0]),56,32);
  c.stamp(plane(8,8,S[1]),8,32);c.stamp(plane(8,8,S[0]),16,32);
  for(let i=0;i<4;i++) {
    const leg=plane(8,24,S[1]),a=duo(leg,3.5);
    leg.box(0,0,8,3,S[2]);leg.box(0,1,8,1,P[2]);
    a.poly([[0,2],[3,3],[3,10],[0,7]],P[2]);a.line([[0,3],[3,5]],P[4]);
    a.line([[0,5],[3,7]],G[3]);a.line([[0,7],[3,9]],S[1]);
    a.line([[0,8],[3,10]],P[2]);a.line([[0,10],[3,12]],S[3]);
    leg.box(0,14,8,1,P[2]);leg.box(0,15,8,1,G[3]);
    leg.box(0,19,8,1,S[2]);leg.box(0,22,8,1,P[2]);
    if(i===1) {
      leg.box(2,2,4,6,S[1]);leg.box(3,3,2,5,lit?I[4]:I[2]);
      a.line([[0,12],[2,10],[3,10]],G[3]);a.line([[0,13],[2,15],[3,15]],G[4]);
      twinkle(leg,3,12,lit);
    } else if(i===0) {
      leg.poly([[0,1],[7,1],[6,9],[3,13],[0,9]],P[2],S[1]);
      leg.path([[1,2],[5,3],[5,7],[3,10],[1,6]],P[5]);
      leg.path([[1,8],[3,11],[5,9]],G[3]);leg.box(3,3,2,5,lit?I[5]:I[3]);
    }
    c.stamp(i===2?shade(leg,.25):leg,8*i,40);
  }
}
function sabatons(c,lit) {
  const base=plane(8,8,S[0]);base.box(1,1,6,6,S[1]);base.box(1,1,6,2,S[2]);
  c.stamp(base,16,32);
  for(let i=0;i<4;i++) {
    const boot=plane(8,24),a=duo(boot,3.5);
    boot.box(0,14,8,10,S[1]);boot.box(0,14,8,1,G[3]);boot.box(0,15,8,1,P[4]);
    boot.box(0,18,8,3,P[2]);a.line([[0,18],[3,19]],P[4]);
    boot.box(0,21,8,1,G[3]);boot.box(0,22,8,1,S[2]);boot.box(0,23,8,1,S[0]);
    if(i===1) {
      a.line([[0,16],[3,18]],S[2]);boot.box(2,15,4,3,I[2]);boot.box(3,15,2,4,lit?I[5]:I[4]);
      boot.box(1,19,6,1,P[5]);boot.box(2,22,4,1,lit?I[4]:I[2]);
    } else if(i===0) {
      boot.poly([[0,10],[5,13],[7,17],[4,19],[0,15]],P[3],S[2]);
      boot.path([[0,11],[4,14],[6,16]],P[5]);boot.path([[0,13],[4,16]],G[3]);boot.box(4,16,2,3,lit?I[5]:I[3]);
    }
    c.stamp(i===2?shade(boot,.25):boot,8*i,40);
  }
}
export function armorAtlas(layer,lit=false) {
  const c=new Canvas(128,64);
  if(layer===1) {helm(c,lit);jacket(c,lit);sleeves(c,lit);sabatons(c,lit);}
  else if(layer===2)greaves(c,lit);
  else throw Error('Unknown gear layer '+layer);
  return c;
}

// A flat dressing form used to inspect face coverage and mirrored UV orientation.
export function dress(back,lit) {
  const c=new Canvas(36,65);
  const face=(t,sx,sy,w,h,x,y,mirror=false)=>{
    for(let i=0;i<w;i++)for(let j=0;j<h;j++) {
      const v=t.get(sx+i,sy+j);
      if(v)c.p(x+(mirror?w-1-i:i),y+j,v);
    }
  };
  const base=armorAtlas(1,lit),legs=armorAtlas(2,lit);
  c.box(10,0,16,16,'be805b');
  if(!back) {
    c.box(12,8,4,2,'eff6fd');c.box(20,8,4,2,'eff6fd');
    c.box(14,8,2,2,'433867');c.box(20,8,2,2,'433867');c.box(15,12,6,2,'633d36');
  }
  face(base,back?48:16,16,16,16,10,0);face(base,back?112:80,16,16,16,10,0);
  face(base,back?64:40,40,16,24,10,16);
  for(let j=0;j<2;j++){
    face(base,back?104:88,40,8,24,2+j*24,16,!!j);
    face(legs,back?24:8,40,8,24,10+j*8,40,!!j);
    face(base,back?24:8,40,8,24,10+j*8,40,!!j);
  }
  return c;
}
