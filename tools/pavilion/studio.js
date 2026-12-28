// Orthographic tiles, measured grids and a camera for the offline survey.
const clamp=(n,a,b)=>Math.min(b,Math.max(a,n));
const tau=Math.PI*2;
const [W,H,L]=D.size;
const [AX,AY,AZ]=D.anchor;
const MAT=Tiles.materials;
const byLayer=Array.from({length:H},()=>[]),grid=new Map();
const code=(x,y,z)=>(y*L+z)*W+x;
for(const cell of D.blocks){
  byLayer[cell[1]].push(cell);
  grid.set(code(...cell),cell);
}
const at=(x,y,z)=>grid.get(code(x,y,z));
const important=D.targets.map(pos=>at(...pos)),imp=new Set(important);
const specialYs=new Set(important.map(b=>b[1]));
const between=(x,y,z)=>x===AX&&z===AZ&&y>AY;
function onPlan(x,z,a){
  return [[x,z],[L-1-z,x],[W-1-x,L-1-z],[z,W-1-x]][a];
}
function offPlan(u,v,a){
  return [[u,v],[v,L-1-u],[W-1-u,L-1-v],[W-1-v,u]][a];
}
function range(id){return Array.from({length:id},(_,i)=>i)}
function trail(g,pts,stroke,width=1,closed=false){
  g.beginPath();g.moveTo(...pts[0]);for(let j=1;j<pts.length;j++)g.lineTo(...pts[j]);
  if(closed)g.closePath();
  g.strokeStyle=stroke;g.lineWidth=width;g.stroke();
}
function circle(g,x,y,r,stroke,fill=null,line=1){
  g.beginPath();g.arc(x,y,r,0,tau);
  if(fill){g.fillStyle=fill;g.fill()}
  if(stroke){g.strokeStyle=stroke;g.lineWidth=line;g.stroke()}
}
function burst(g,x,y,r,fill){
  const pts=range(16).map(i=>{
    const a=i*tau/16,len=i%2===1?r*.18:i%4===0?r:r*.51;
    return [x+Math.cos(a)*len,y+Math.sin(a)*len];
  });
  Tiles.polygon(g,pts);g.fillStyle=fill;g.fill();
}
function backplate(cv,w,h,ratio){
  if(cv.width===Math.round(w*ratio)&&cv.height===Math.round(h*ratio))return;
  cv.width=Math.round(w*ratio);cv.height=Math.round(h*ratio);
  const g=cv.getContext('2d');g.scale(ratio,ratio);
  let seed=7341;
  const rand=()=>((seed=(seed*48271)%2147483647)/2147483647);
  const radial=(x,y,r,stops)=>{
    const grad=g.createRadialGradient(x,y,2,x,y,r);
    stops.forEach(([p,c])=>grad.addColorStop(p,c));g.fillStyle=grad;g.fillRect(0,0,w,h);
  };
  radial(w*.51,h*.42,Math.max(w,h)*.68,[[0,'#284c73'],[.42,'#142f54'],[1,'#09152f']]);
  radial(w*.82,h*.18,w*.56,[[0,'#60528433'],[1,'#36438300']]);
  radial(w*.22,h*.68,w*.55,[[0,'#23638b33'],[1,'#15375d00']]);
  for(let i=0;i<w*h/1020;i++){
    const x=rand()*w,y=rand()*h;
    g.globalAlpha=.22+rand()*.7;
    if(i%31===0){burst(g,x,y,2.5+rand()*3,'#e7f4ff')}
    else circle(g,x,y,.24+rand()*.8,null,'#bde7ff');
  }
  g.globalAlpha=1;
  for(const [x,y,scale,pts] of [
    [.075,.23,.1,[[0,0],[.36,.34],[.89,.05],[1,.56],[.36,.34],[.48,.96]]],
    [.8,.33,.115,[[0,.76],[.33,.41],[.94,.5],[.78,0],[.33,.41]]],
    [.08,.8,.13,[[0,0],[.23,.32],[.57,.12],[.87,.5]]]
  ]){
    const r=Math.min(w,h*1.6)*scale,line=pts.map(([u,v])=>[x*w+u*r,y*h+v*r]);
    trail(g,line,'#a7d2ff44',.8);
    line.forEach(([u,v],i)=>i%3===0?burst(g,u,v,4.5,'#e4eaffba'):circle(g,u,v,1.4,null,'#b8d6f8aa'));
  }
}
function compass(cv,degrees){
  const size=cv.clientWidth;if(!size)return;
  cv.width=cv.height=size*2;
  const g=cv.getContext('2d');g.scale(size/50,size/50);g.translate(50,50);
  circle(g,0,0,33,'#d8b77cbb','#081d3b8c');
  circle(g,0,0,28,'#a4caf558');
  g.font='bold 13px "Microsoft YaHei",sans-serif';g.textAlign='center';g.textBaseline='middle';
  for(let j=0;j<48;j++){
    const a=degrees+tau*j/48,dx=Math.sin(a),dy=-Math.cos(a);
    if(j%12===0){
      g.fillStyle=j===0?'#ffe3a0':'#d5eaff';g.fillText(['北','东','南','西'][j/12],dx*42,dy*42+1);
      const len=j===0?30:24;
      for(const t of [1,-1]){
        Tiles.polygon(g,[[dx*len,dy*len],[7*t*dy,-7*t*dx],[0,0]]);
        g.fillStyle=j===0?(t>0?'#ffdf9d':'#d8a855'):(t>0?'#99b7d5':'#486588');g.fill();
      }
    }else trail(g,[[dx*32,dy*32],[dx*(j%3===0?27:30),dy*(j%3===0?27:30)]],'#eac284aa',1);
  }
  circle(g,0,0,4,'#ffd998','#123252',1.4);
}
function dial(g,project,radius,scale,focus){
  const [cx,cy]=project(0,0,0);
  const pt=(angle,r=1)=>project(Math.sin(angle)*radius*r,0,-Math.cos(angle)*radius*r);
  const a=pt(0),b=pt(Math.PI/2);
  const rx=Math.max(1,Math.hypot(a[0]-cx,b[0]-cx)),ry=Math.max(1,Math.hypot(a[1]-cy,b[1]-cy));
  const grad=g.createRadialGradient(0,0,.1,0,0,1);
  grad.addColorStop(0,'#409ed64a');grad.addColorStop(.62,'#1b517e1c');grad.addColorStop(.96,'#1228575c');grad.addColorStop(1,'#639cba12');
  g.save();g.translate(cx,cy);g.scale(rx,ry);g.fillStyle=grad;g.beginPath();g.arc(0,0,1,0,tau);g.fill();g.restore();
  for(const [r,color,n] of [[1.03,'#deb87f77',1],[1,'#d0f2ff8a',1],[.93,'#83c4e966',.8],[.78,'#8bd0ff35',1],[.5,'#8bd0ff35',1]]){
    const pts=range(144).map(i=>pt(i*tau/144,r));trail(g,pts,color,n,true);
  }
  for(let j=0;j<144;j++){
    const a=j*tau/144;
    trail(g,[pt(a,j%9===0?.92:.97),pt(a)],j%9===0?'#f0c585bb':'#b2d9ee88',j%9===0?1.6:.7);
    if(j%18===0){
      const [x,y]=pt(a,1.03);burst(g,x,y,clamp(scale*.35,3,7),'#ffdda1');
    }
  }
  for(let i=-Math.floor(radius);i<=Math.floor(radius);i++){
    const r=Math.sqrt(radius*radius-i*i);
    for(const swap of [false,true]){
      const line=swap?[project(i,0,r),project(i,0,-r)]:[project(r,0,i),project(-r,0,i)];
      trail(g,line,i===0?'#bce9ff77':i%5===0?'#88ccff44':'#88ccff16',i===0?1:.6);
    }
  }
  if(focus)return;
  const caption=['北','东','南 · 入口','西'];
  for(let i=0;i<4;i++){
    const [x,y]=pt(i*Math.PI/2,1.11);g.font='bold 11px "Microsoft YaHei",sans-serif';
    g.fillStyle=i===2?'#ffe2a2':'#9bbade';g.textBaseline='middle';g.textAlign='center';
    if(i===2){g.fillStyle='#122547dd';g.fillRect(x-31,y-8,62,16);g.fillStyle='#ffe2a2'}
    g.fillText(caption[i],x,y);
  }
}
class Studio{
  constructor(canvas,sky,needle,state,coord){
    this.cv=canvas;this.sky=sky;this.needle=needle;this.st=state;this.coord=coord;
    this.cache=new Map();this.photos=[];this.disp=[];this.tick=0;
    new ResizeObserver(()=>this.request()).observe(canvas);
    for(const view of D.views){
      const image=new Image();this.photos.push(image);
      image.onload=()=>this.request();image.src=view.src;
    }
  }
  request(){
    if(!this.tick)this.tick=requestAnimationFrame(()=>{this.tick=0;this.draw()});
  }
  draw(){
    const {cv,sky,st}=this,w=this.w=cv.clientWidth,h=this.h=cv.clientHeight;
    if(!w||!h)return;
    const ratio=this.ratio=Math.max(1,Math.min(2,window.devicePixelRatio||1));
    backplate(sky,w,h,ratio);
    if(cv.width!==sky.width||cv.height!==sky.height){cv.width=sky.width;cv.height=sky.height}
    const g=this.g=cv.getContext('2d');
    g.setTransform(ratio,0,0,ratio,0,0);g.clearRect(0,0,w,h);
    if(st.view!=='photo')compass(this.needle,st.view==='plan'?st.turn*Math.PI/2:st.yaw);
    if(st.view==='photo')this.drawPhoto();
    else if(st.view==='plan')this.drawPlan();
    else this.drawModel();
  }
  box(){
    const {st,w,h}=this,small=w<570;
    const safeTop=st.view==='plan'?(w/h>1.74&&w>=910?14:small?68:78):small?55:28;
    const safeBottom=(st.pin||st.filter)?(small?128:108):small?62:59;
    const area=Math.max(110,h-safeTop-safeBottom);
    return {cx:w/2+st.pan[0],cy:safeTop+area/2+st.pan[1],ww:w-(small?18:38),hh:area};
  }
  drawPhoto(){
    const {st,w,h,g}=this,img=this.photos[st.photo];
    if(!img||!img.naturalWidth)return;
    const size=Math.min(w/img.naturalWidth,h/img.naturalHeight)*st.zoom;
    const a=size*img.naturalWidth,b=size*img.naturalHeight;
    g.drawImage(img,(w-a)/2+st.pan[0],(h-b)/2+st.pan[1],a,b);
  }
  eligible(){
    const {st}=this;
    if(st.nine)return important;
    if(st.cut==='all')return D.blocks;
    if(st.cut==='slice')return byLayer[st.level];
    return D.blocks.filter(b=>b[1]<=st.level);
  }
  drawModel(){
    const {g,w,h,st,ratio}=this,area=this.box(),cam=Tiles.camera(st.yaw,st.pitch);
    const blocks=this.eligible();
    const points=blocks.map(b=>{
      const [x,y,z]=b;return {b,pt:cam.screen(x,y,z),depth:cam.depth(x,y,z)};
    });
    const low=st.nine?AY-1.55:st.cut==='slice'?st.level-.6:-.58,r=st.nine?7.65:Math.max(W,L)*.568;
    let minx=Infinity,miny=Infinity,maxx=-Infinity,maxy=-Infinity;
    const extend=([x,y],m)=>{minx=Math.min(minx,x-m);maxx=Math.max(maxx,x+m);miny=Math.min(miny,y-m);maxy=Math.max(maxy,y+m)};
    for(const p of points)extend(p.pt,1.06);
    // Retain the footprint even for sparse layers. A lone beacon must stay
    // above its real position when moving between floor sections.
    extend(cam.screen(AX,low,AZ),0);
    for(let j=0;j<16;j++){
      const a=j*tau/16;
      extend(cam.screen(AX+r*Math.sin(a),low,AZ+r*Math.cos(a)),0);
    }
    if(st.nine)extend(cam.screen(AX,AY+6.3,AZ),1);
    const unit=this.unit=Math.min(area.ww/(maxx-minx+.5),area.hh/(maxy-miny+1.8))*st.zoom;
    const ox=area.cx-(minx+maxx)/2*unit,oy=area.cy-(miny+maxy)/2*unit;
    const project=([x,y])=>[ox+x*unit,oy+y*unit];
    const spot=(x,y,z)=>project(cam.screen(x,y,z));
    const ground=(x,y,z)=>spot(AX+x,low+y,AZ+z);
    dial(g,ground,r,unit,st.nine);
    if(st.nine)this.guides(spot);
    const sample=clamp(Math.ceil(unit*ratio*1.42),24,300),key=[cam.s,cam.u,cam.c,sample].join(':');
    if(key!==this.tilesKey){this.cache.clear();this.tilesKey=key}
    this.disp=[];
    const target=st.filter;
    const lit=p=>st.variant!==null?p.b[3]===st.variant:MAT[p.b[3]].id===target;
    points.sort((a,b)=>(target?+lit(a)-(+lit(b)):0)||a.depth-b.depth);
    if(st.cut==='slice'&&!st.nine&&st.level>AY){
      this.lightColumn(spot,unit,st.level-.56,st.level+.43);
    }
    const pin=st.pin;
    let pinned=null;
    let orb=st.orbit&&!st.nine&&!target&&!pin&&st.cut!=='slice'&&(st.cut==='all'||st.level>=AY+5);
    const coreDepth=cam.depth(AX,AY+5,AZ);
    for(const p of points){
      if(orb&&p.depth>coreDepth){this.armillary(spot,unit);orb=false}
      const {b}=p,[x,y]=project(p.pt),i=b[3];
      if(x<-unit||y<-unit||x>w+unit||y>h+unit)continue;
      if(!this.cache.has(i))this.cache.set(i,Tiles.tile(i,cam,sample));
      const {cv,span}=this.cache.get(i),s=unit*span;
      const sprite={x:x-s*.5,y:y-s*.5,s,b,cv};
      if(target&&!lit(p)){
        if(st.only)continue;
        g.globalAlpha=.135;
      }
      g.drawImage(cv,sprite.x,sprite.y,s,s);g.globalAlpha=1;
      this.disp.push(sprite);
      if(pin===b)pinned=sprite;
    }
    if(orb)this.armillary(spot,unit);
    if(st.nine)this.annotations(spot,unit);
    if(pinned){
      const {cv,x,y,s}=pinned;g.drawImage(cv,x,y,s,s);
      this.lines(spot,pin);
    }
  }
  armillary(spot,unit){
    // Decorative projection only. This is a sketch of the visible in-game
    // instrument, never part of the list of placeable blocks.
    const g=this.g;
    const center=(x=0,y=0,z=0)=>spot(AX+x,AY+5+y,AZ+z);
    const [u,v]=center();
    if(u+6*unit<0||v+6*unit<0||u-6*unit>this.w||v-6*unit>this.h)return;
    const band=(r,x,y,thick,trim,tint)=>{
      const at=(a,l=r)=>center(...x.map((k,i)=>(k*Math.cos(a)+y[i]*Math.sin(a))*l));
      const pts=range(80).map(i=>at(i*tau/80));
      if(trim)trail(g,pts,'#693f26ab',Math.max(1,unit*thick+1.35),true);
      trail(g,pts,tint,Math.max(.76,unit*thick),true);
      if(trim){
        trail(g,pts,'#fff2bc',Math.max(.5,unit*thick*.32),true);
        for(let i=0;i<64;i++){
          const a=i*tau/64;
          if(i%8===0)burst(g,...at(a),Math.max(2.4,unit*.28),'#fff4c9');
          else trail(g,[at(a,r-.16),at(a,r+.07)],'#ffe9a0',Math.max(.5,.025*unit));
        }
      }
    };
    const X=[1,0,0],Y=[0,1,0],Z=[0,0,1];
    const glow=g.createRadialGradient(u,v,.01,u,v,unit*3.3);
    glow.addColorStop(0,'#aaffffcc');glow.addColorStop(.44,'#45b3ff5e');glow.addColorStop(1,'#398bfa00');
    circle(g,u,v,unit*3.3,null,glow);
    band(5.47,X,Y,.162,true,'#edb75c');
    band(5.24,X,Y,.042,false,'#ffecb1cf');
    band(4.31,Z,Y,.056,false,'#ffca69db');
    band(3.89,X,[0,.70,-.714],.039,false,'#ffeec6d9');
    band(4.75,[.91,0,.415],[-.388,.355,.851],.113,true,'#f7c26d');
    const top=center(0,1.99),bottom=center(0,-1.99),radius=unit*.83;
    const rim=[[u-radius,v],[u-radius*.22,v+radius*.45],[u+radius*.55,v+radius*.25],[u+radius,v]];
    for(let i=0;i<3;i++)for(let j=0;j<2;j++){
      Tiles.polygon(g,[rim[i],rim[i+1],j?bottom:top]);
      g.fillStyle=(j?['#198fd3','#55dfff','#26a8dc']:['#67dfff','#e4ffff','#a8efff'])[i];g.fill();
      g.strokeStyle='#caffffb7';g.lineWidth=.5;g.stroke();
    }
    band(1.53,X,[0,.22,.976],.041,false,'#e5ffffde');
    for(const tip of [center(0,5.47),center(5.39),center(-5.39)])burst(g,...tip,.52*unit,'#fff0b2');
  }
  guides(spot){
    const g=this.g;
    const core=important.slice(1,5),stars=important.slice(5);
    for(const [group,col] of [[core,'#7ae6ffbb'],[stars,'#ffd489ca']]){
      for(const b of group){
        const [x,y,z]=b;
        trail(g,[spot(AX,AY,AZ),spot(x,AY,z)],col,1.15);
        if(y!==AY){
          g.setLineDash([4,4]);trail(g,[spot(x,AY,z),spot(x,y,z)],col,1.2);
          g.setLineDash([]);circle(g,...spot(x,AY,z),3,col);
        }
      }
    }
    g.setLineDash([5,4]);trail(g,core.map(b=>spot(...b)),'#aaceff77',.9,true);g.setLineDash([]);
    this.lightColumn(spot,this.unit,AY+.5,AY+6);
  }
  lightColumn(spot,unit,y0,y1){
    const g=this.g,start=spot(AX,y0,AZ),end=spot(AX,y1,AZ),r=unit*.36;
    g.fillStyle='#78eaff20';g.fillRect(end[0]-r,end[1],r*2,start[1]-end[1]);
    g.setLineDash([3,4]);trail(g,[start,end],'#96ffff',1.25);g.setLineDash([]);
    burst(g,...end,7,'#dfffff');
  }
  annotations(spot,unit){
    const g=this.g;
    const tag=(text,x,y,col)=>{
      g.font='bold 12px "Microsoft YaHei",sans-serif';g.textAlign='center';g.textBaseline='middle';
      const w=g.measureText(text).width+12;
      g.fillStyle='#071836e0';g.fillRect(x-w/2,y-10,w,20);g.fillStyle=col;g.fillText(text,x,y+.5);
    };
    const [tx,ty]=spot(AX,AY+6,AZ);tag('向上留空',tx,ty-15,'#adffff');
    for(let i=5;i<=8;i++){
      const pos=D.targets[i],[x,y]=spot(...pos);
      tag(pos[3]+' '+(pos[1]===AY-1?'−1':'＋5'),x,y+unit*.74+10,'#ffe1a7');
    }
  }
  lines(spot,b){
    const g=this.g,[x,y,z]=b;
    const plane=f=>[[-1,-1],[1,-1],[1,1],[-1,1]].map(([u,v])=>spot(x+u*.54,y+f*.54,z+v*.54));
    const a=plane(-1),c=plane(1);
    g.save();g.shadowColor='#31dcff';g.shadowBlur=7;
    for(const p of [a,c])trail(g,p,'#acffff',1.7,true);
    a.forEach((pt,j)=>trail(g,[pt,c[j]],'#c9ffffdd',1.25));g.restore();
    const [u,v]=spot(x,y+.55,z);trail(g,[[u,v-3],[u,v-22]],'#ffe2a7',1.6);burst(g,u,v-22,8,'#fff3cb');
  }

  drawPlan(){
    const {g,w,h,st}=this,{cx,cy,ww,hh}=this.box(),q=st.turn;
    const nu=q%2?L:W,nv=q%2?W:L,m=w<520?16:24;
    const shifted=st.zoom>1||Math.abs(st.pan[0])+Math.abs(st.pan[1])>2;
    const topEdge=shifted?Math.min(w<570?70:95,h*.21):0;
    const bottomEdge=shifted?h-((st.pin||st.filter)?(w<570?128:112):58):h;
    const far=st.axes&&this.coord([0,0,0]).some(v=>Math.abs(v)>=10000);
    const extra=far&&!shifted?Math.max(0,66-(w-ww)/2-m):0;
    const unit=this.unit=Math.min((ww-m*2-extra)/nu,(hh-32)/nv)*st.zoom;
    const ox=cx+(extra-nu*unit)/2,oy=cy-nv*unit/2;
    const west=st.axes&&(shifted||far)?(far?61:25):0;
    const north=topEdge+(st.axes&&shifted?17:0);
    this.geom={ox,oy,unit,nu,nv,q,west,north,bottomEdge};
    const pos=(x,z)=>{const [i,j]=onPlan(x,z,q);return [ox+i*unit,oy+j*unit]};
    const dimX=nu*unit,dimZ=nv*unit;
    g.save();g.beginPath();g.rect(west,north,w-west,bottomEdge-north);g.clip();
    g.save();
    g.shadowBlur=28;g.shadowColor='#050c2388';
    g.fillStyle='#0d2241f7';g.fillRect(ox,oy,dimX,dimZ);g.restore();
    const drawCell=(b,faded=false)=>{
      const [x,y,z,i]=b,[left,top]=pos(x,z),a=left+unit/2,d=top+unit/2;
      if(left>w||top>h||left+unit<0||top+unit<0)return;
      const meta=MAT[i],match=st.variant!==null?i===st.variant:st.filter&&meta.id===st.filter,small=unit<10.4;
      const pad=Math.min(1.7,unit*.067);
      if(faded){
        g.fillStyle='#7895bd38';g.fillRect(left+pad,top+pad,unit-2*pad,unit-2*pad);
        trail(g,[[left+pad,top+unit-pad],[left+unit-pad,top+pad]],'#bfdbff36',1);
        return;
      }
      if(st.filter&&!match&&st.only)return;
      g.globalAlpha=!st.filter||match?1:.23;
      g.fillStyle=meta.color;
      g.fillRect(left+pad,top+pad,unit-pad*2,unit-pad*2);
      if(match||imp.has(b)){
        g.strokeStyle=match?'#75ffff':b[1]===AY?'#f1fffa':'#ffdd79';
        g.lineWidth=clamp(unit/10,1,2.8);g.strokeRect(left+.5,top+.5,unit-1,unit-1);
      }
      const color=meta.ink;
      if(meta.k.endsWith('_stairs')){
        g.save();g.translate(a,d);g.rotate((q+meta.angle)*Math.PI/2);
        const s=unit*.275;
        const points=[[0,-s],[s*.94,0],[s*.34,0],[s*.34,s],[-s*.34,s],[-s*.34,0],[-s*.94,0]];
        Tiles.polygon(g,points);g.fillStyle=color;
        if(meta.props.half==='top'){
          g.strokeStyle=color;g.lineWidth=clamp(unit*.055,.77,2.4);g.stroke();
        }else g.fill();
        g.restore();
      }else if(meta.k==='end_rod'){
        const t=meta.props.facing==='down'?1:-1;
        circle(g,a,d,unit*.26,color,null,clamp(unit*.066,.75,2.4));
        trail(g,[[a-unit*.11,d-unit*.07*t],[a,d+unit*.085*t],[a+unit*.11,d-unit*.07*t]],color,clamp(unit*.08,.75,2.4));
      }else if(!small||imp.has(b)||meta.k.endsWith('_slab')){
        g.fillStyle=color;
        g.font='bold '+clamp(unit*.65,6,28)+'px "Microsoft YaHei",sans-serif';
        g.textAlign='center';g.textBaseline='middle';g.fillText(meta.mark,a,d+.45);
      }
      g.globalAlpha=1;
    };
    for(const [n,xAxis] of [[nu,true],[nv,false]]){
      for(let i=0;i<=n;i++){
        const t=xAxis?ox+unit*i:oy+unit*i;
        const pts=xAxis?[[t,oy],[t,oy+dimZ]]:[[ox,t],[ox+dimX,t]];
        trail(g,pts,i%5===0?'#83b8e460':'#b4deff2e',i%5===0?1:.6);
      }
    }
    g.strokeStyle='#dabc80b3';g.lineWidth=1;g.strokeRect(ox,oy,dimX,dimZ);
    if(st.trace&&st.level>0)for(const b of byLayer[st.level-1]){
      if(!at(b[0],st.level,b[2]))drawCell(b,true);
    }
    // The axes always intersect the altar, independent of numeric reference.
    const [ax,az]=pos(AX,AZ);
    g.setLineDash([3,4]);
    trail(g,[[ax+unit*.5,oy],[ax+unit*.5,oy+dimZ]],'#6bd5ff99');
    trail(g,[[ox,az+unit*.5],[ox+dimX,az+unit*.5]],'#6bd5ff99');
    g.setLineDash([]);
    byLayer[st.level].forEach(b=>drawCell(b));
    if(st.level>AY){
      g.strokeStyle='#6fe7ff';g.lineWidth=1.4;g.strokeRect(ax+.4,az+.4,unit-.8,unit-.8);
      g.fillStyle='#103255';g.fillRect(ax+1,az+1,unit-2,unit-2);
      burst(g,ax+unit*.5,az+unit*.5,unit*.45,'#97eeff');
    }
    if(st.pin&&st.pin[1]===st.level){
      const [x,y]=pos(st.pin[0],st.pin[2]);
      g.lineWidth=3;g.strokeStyle='#07152c';g.strokeRect(x-.9,y-.9,unit+1.8,unit+1.8);
      g.strokeStyle='#ffde81';g.lineWidth=1.9;g.strokeRect(x-.9,y-.9,unit+1.8,unit+1.8);
      const t=unit*.5;
      for(const [dx,dy] of [[0,-1],[1,0],[0,1],[-1,0]]){
        trail(g,[[x+t+dx*(t+2),y+t+dy*(t+2)],[x+t+dx*(t+9),y+t+dy*(t+9)]],'#ffe591',2.3);
      }
    }
    g.restore();
    // Edge scales retain their world axis name when the plan is rotated.
    if(st.axes){
      g.font='10px ui-monospace,Consolas,monospace';g.textAlign='center';g.textBaseline='middle';
      const visible=(z,n)=>z>=0&&z<n;
      for(const [n,along] of [[nu,true],[nv,false]]){
        const idx=(along!==!!(q%2))?0:2;
        const axis=idx===0?'X':'Z';
        const labels=range(n).map(i=>{
          const [x,z]=offPlan(along?i:0,along?0:i,q);
          return this.coord([x,st.level,z])[idx];
        });
        const maxWidth=Math.max(...labels.map(k=>g.measureText(k+'').width));
        const stride=along?Math.ceil((maxWidth+7)/unit):Math.ceil(13/unit);
        const block=stride<=1?1:stride<=2?2:stride<=5?5:10;
        const ox1=along?ox:clamp(ox-8-maxWidth/2,maxWidth/2+1,w-maxWidth/2-1);
        const oy1=along?clamp(oy-10,topEdge+(shifted?7:13),bottomEdge-14):oy;
        for(let j=0;j<n;j++){
          const number=labels[j];
          if(number%block!==0)continue;
          const x=along?ox1+(j+.5)*unit:ox1,y=along?oy1:oy1+(j+.5)*unit;
          if(!visible(x,w)||!visible(y,bottomEdge)||along&&x<west+maxWidth/2||!along&&y<north+3)continue;
          if(ox<maxWidth+4&&!along||oy<4&&along){
            g.fillStyle='#061934e3';g.fillRect(x-maxWidth*.5-2,y-6,maxWidth+4,12);
          }
          g.fillStyle=number===0?'#ffe098':'#bcdaff';g.fillText(number+'',x,y);
        }
        const dx=along?ox+dimX+9:ox1,dy=along?oy1:oy+dimZ+10;
        if(visible(dx,w)&&visible(dy,bottomEdge)&&dy>topEdge){g.fillStyle='#f3ce8c';g.fillText(axis,dx,dy)}
      }
    }
    const compassLabels=['北','东','南 · 入口','西'];
    for(let i=0;i<4;i++){
      const dir=(q+i)%4,hor=dir%2===0;
      const x=hor?cx:dir===1?ox+dimX+16:ox-16;
      const y=!hor?cy:dir===2?oy+dimZ+12:oy-11;
      if((dir===0||dir===3)&&st.axes)continue;
      if(x<west+8||x>w-8||y<north+10||y>bottomEdge-6)continue;
      g.fillStyle='#e7c994';g.font='bold 11px "Microsoft YaHei",sans-serif';
      g.textAlign='center';g.textBaseline='middle';g.fillText(!hor&&i===2?'南':compassLabels[i],x,y);
    }
  }
  hit(x,y){
    const st=this.st;
    if(st.view==='plan'){
      if(!this.geom)return null;
      const {ox,oy,unit,nu,nv,q,west,north,bottomEdge}=this.geom;
      if(x<west||y<north||y>bottomEdge)return null;
      const u=Math.floor((x-ox)/unit),v=Math.floor((y-oy)/unit);
      if(u<0||u>=nu||v<0||v>=nv)return null;
      const [a,b]=offPlan(u,v,q),cell=at(a,st.level,b);
      if(cell&&st.only&&st.filter&&(MAT[cell[3]].id!==st.filter||st.variant!==null&&cell[3]!==st.variant))return null;
      return cell||[a,st.level,b,-1];
    }
    if(st.view!=='solid')return null;
    for(let i=this.disp.length-1;i>=0;i--){
      const p=this.disp[i],u=(x-p.x)/p.s,v=(y-p.y)/p.s;
      if(u<0||u>=1||v<0||v>=1)continue;
      const cv=p.cv,pixel=cv.getContext('2d').getImageData(Math.floor(u*cv.width),Math.floor(v*cv.height),1,1).data;
      if(pixel[3]>15)return p.b;
    }
    return null;
  }
  center(b,zoom=2.45){
    const st=this.st;
    st.pan=[0,0];st.zoom=zoom;
    this.draw();
    if(st.view==='plan'){
      const {ox,oy,unit,q}=this.geom;
      const [u,v]=onPlan(b[0],b[2],q);
      const {cx,cy}=this.box();
      st.pan=[cx-(ox+(u+.5)*unit),cy-(oy+(v+.5)*unit)];
    }
    this.request();
  }
}

