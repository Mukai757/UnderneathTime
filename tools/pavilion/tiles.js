// Small orthographic block drawings shared by the model and the stock list.
// Each state gets its own tile. No imported textures, models or network code.
const Tiles=(()=>{
const white='#fffde9',navy='#263961',brass='#f5c675',ice='#90f2ff';
const clamp=(n,a,b)=>Math.min(b,Math.max(a,n));
const rgb=hex=>[1,3,5].map(i=>parseInt(hex.slice(i,i+2),16));
const shift=(hex,k)=>{
  const [r,g,b]=rgb(hex),t=1-k;
  return 'rgb('+[r*k+14*t,g*k+28*t,b*k+74*t].map(v=>clamp(Math.round(v),0,255))+')';
};
const ink=hex=>{const [r,g,b]=rgb(hex);return r*.28+g*.62+b*.10>157?'#14294b':'#ffffff'};
const shortNames={
  smooth_quartz:'平',quartz_bricks:'砖',quartz_pillar:'柱',chiseled_quartz_block:'錾',
  calcite:'方',polished_deepslate:'磨',deepslate_tiles:'瓦',lapis_block:'青',gold_block:'金',
  waxed_cut_copper:'铜',sea_lantern:'灯',end_rod:'烛',light_blue_stained_glass:'璃',
  flowering_azalea_leaves:'花',azalea_leaves:'叶',dirt:'土',cornflower:'矢',oxeye_daisy:'菊',
  flowering_azalea:'丛',star_inlay:'✦',time_altar:'祭',pedestal:'基'
};
const cnDir={north:'北',west:'西',east:'东',south:'南',up:'上',down:'下',x:'东西',z:'南北',y:'竖直'};
const angles={north:0,east:1,south:2,west:3};
function recipe(item){
  const k=item.id.split(':')[1],p=item.props,c=item.color,parts=[];
  // Local coords start in the lower north-west corner. A box may carry
  // a surface motif, which only decorates it and never changes its bounds.
  const box=(x,y,z,a,b,d,co=c,type='')=>parts.push([x/16,y/16,z/16,a/16,b/16,d/16,co,type]);
  const tier=(m,y,b,co,type)=>box(m,y,m,16-m,b,16-m,co,type);
  const cube=type=>tier(0,0,16,c,type);
  let mark=shortNames[k]||item.label[0],how='';
  if(k.endsWith('_slab')){
    const top=p.type==='top',dbl=p.type==='double';
    tier(0,top?8:0,top||dbl?16:8,c,'slab');
    how=dbl?'双层 · 放两块':top?'上半格 · 贴顶':'下半格 · 贴地';
    mark=dbl?'双':top?'上':'下';
  }else if(k.endsWith('_stairs')){
    const high=p.half==='top',a=angles[p.facing]||0;
    const y=high?0:8;
    tier(0,8-y,16-y,c);
    // The arrow points to the full-height half (Minecraft's "facing").
    const front=[[0,0,16,8],[8,0,16,16],[0,8,16,16],[0,0,8,16]];
    const [x,z,b,d]=front[a],shape=p.shape||'straight';
    if(shape==='straight')box(x,y,z,b,y+8,d);
    else {
      const [u,v,w,t]=front[(a+(shape.endsWith('left')?3:1))%4];
      if(shape.startsWith('inner')){
        box(x,y,z,b,y+8,d);
        const [x2,z2,b2,d2]=front[(a+2)%4];
        box(Math.max(x2,u),y,Math.max(z2,v),Math.min(b2,w),y+8,Math.min(d2,t));
      }else box(Math.max(x,u),y,Math.max(z,v),Math.min(b,w),y+8,Math.min(d,t));
    }
    mark=high?'⇧':'↑';
    how=(high?'倒放':'正放')+' · 厚端朝'+cnDir[p.facing]+({inner_left:' · 内左角',inner_right:' · 内右角',outer_left:' · 外左角',outer_right:' · 外右角'}[shape]||'');
  }else if(k==='end_rod'){
    const axis=p.facing||'up',rev=['down','north','west'].includes(axis);
    const stick=(m,y,t,col)=>{
      if(rev)[y,t]=[16-t,16-y];
      if(axis==='east'||axis==='west')box(y,m,m,t,16-m,16-m,col);
      else if(axis==='north'||axis==='south')box(m,m,y,16-m,16-m,t,col);
      else tier(m,y,t,col);
    };
    stick(5.5,0,2,'#b0a3b1');stick(6.8,2,16,c);how='朝'+cnDir[axis];
  }else if(k==='time_altar'){
    tier(0,0,2,brass);tier(.6,2,4,white);tier(2,4,11,navy);tier(1,11,13,brass);
    tier(0,13,14,'#e3f3ff');tier(2,14,15,navy);tier(3.5,15,15.5,c,'star');
    for(const x of [1,12])for(const z of [1,12])box(x,4,z,x+3,11,z+3,white);
    how='上方见天 · 整列留空';
  }else if(k==='pedestal'){
    tier(1,0,2,navy);tier(1,2,3,brass);tier(2,3,4,white);tier(4,4,10,white,'flute');
    tier(3,10,11,navy);tier(2,11,12,brass);tier(1,12,13,'#fff9e9');tier(3,13,14,c,'star');
    how='与祭坛同高 · 中间隔一格';
  }else if(k==='star_inlay'){
    tier(0,0,16,navy,'star');how='可选 · 金色天球';
  }else if(['cornflower','oxeye_daisy','azure_bluet'].includes(k)){
    tier(7,0,9,'#74a45b');box(4,4,7,8,6,9,'#80aa59');box(8,5,7,12,7,9,'#6a9b47');
    tier(5,8,11,c);tier(6.5,11,12,k==='cornflower'?navy:brass);how='栽在泥土上';
  }else if(k==='flowering_azalea'){
    tier(6,0,6,'#775634');tier(.5,6,16,'#67904d','blossom');how='栽在泥土上';
  }else if(k.endsWith('_leaves')){
    cube(k.startsWith('flowering')?'blossom':'leaf');how='手动放置的树叶';
  }else if(k.includes('glass'))cube('glass');
  else if(k.endsWith('_pillar')){cube(p.axis==='y'?'flute':'cross');how=cnDir[p.axis||'y']+'轴向'}
  else if(k==='chiseled_quartz_block')cube('frame');
  else if(k.endsWith('bricks')||k.endsWith('tiles'))cube('brick');
  else if(k.includes('copper'))cube('tile');
  else if(k==='gold_block')cube('metal');
  else if(k==='sea_lantern')cube('lamp');
  else cube('');
  return {...item,k,parts,mark,how,ink:ink(item.color),angle:angles[p.facing]||0};
}
const materials=D.palette.map(recipe);
function camera(yaw,pitch){
  const s=Math.sin(yaw),c=Math.cos(yaw),v=Math.cos(pitch),u=Math.sin(pitch);
  return {s,c,v,u,
    screen:(x,y,z)=>[x*c-z*s,(x*s+z*c)*u-y*v],
    depth:(x,y,z)=>(x*s+z*c)*v+y*u};
}
function polygon(ctx,pts){
  ctx.beginPath();ctx.moveTo(...pts[0]);
  for(let i=1;i<pts.length;i++)ctx.lineTo(...pts[i]);ctx.closePath();
}
function decorate(g,type,side){
  if(!type)return;
  g.fillStyle='rgba(24,40,79,.18)';
  const rect=(x,z,w,h)=>g.fillRect(x,z,w,h);
  const frame=(m,width=1)=>{
    rect(m,m,width,16-m*2);rect(16-m-width,m,width,16-m*2);
    rect(m,m+0,16-2*m,width);rect(m,16-m-width,16-2*m,width);
  };
  if(type==='brick'){
    rect(0,7,16,1);rect(4,0,1,7);rect(11,8,1,8);
  }else if(type==='cross'||type==='tile'){
    rect(0,7,16,1);rect(7,0,1,16);
  }else if(type==='flute'){
    if(side==='y')frame(2);
    else for(let x=2;x<16;x+=4)rect(x,0,1.4,16);
  }else if(type==='frame'){
    frame(2);frame(5);rect(7,7,2,2);
  }else if(type==='metal'){
    frame(.65,.6);g.fillStyle='#fffaaf66';rect(1,1,1,14);rect(2,1,13,1);
  }else if(type==='glass'){
    g.fillStyle='#d5faffc9';frame(0,.75);rect(3,6,1,2);rect(4,4,1,2);rect(5,3,2,1);
  }else if(type==='lamp'){
    g.fillStyle='#37949774';frame(0,2);g.fillStyle='#fffffcb5';rect(5,5,6,6);
  }else if(type==='star'){
    g.fillStyle=brass;frame(0,1);
    if(side==='y'){
      const dot=[];
      for(let i=0;i<16;i++){
        const r=i%2===1?2.7:(i%4===0?7.5:5.3),a=i*Math.PI/8;
        dot.push([8+Math.cos(a)*r,8+Math.sin(a)*r]);
      }
      polygon(g,dot);g.fill();g.fillStyle=ice;rect(6.8,6.8,2.4,2.4);
    }else{rect(0,7,16,2);rect(6,5,4,6)}
  }else if(type==='leaf'||type==='blossom'){
    for(let j=0;j<20;j++){
      g.fillStyle=(j%2?'#14342747':'#b9de6738');
      rect(j*7%14,(j*11+2)%14,2.3,2.3);
    }
    if(type==='blossom'){g.fillStyle='#fdacd9';rect(2,3,3.5,3);rect(12,6,2.5,3);rect(7,11,3,3)}
  }
}
function tile(index,cam,unit,flat=false){
  const item=materials[index],cv=document.createElement('canvas');
  const span=flat?1.03:1.88;
  cv.width=cv.height=Math.ceil(unit*span);
  const ctx=cv.getContext('2d',{willReadFrequently:true});
  const mid=cv.width/2,scale=cv.width/span;
  const {s,c}=cam,ff=(x,y,z)=>cam.screen(x-.5,y-.5,z-.5);
  const sorted=item.parts.map(p=>[p,cam.depth(p[0]+p[3]-1,p[1]+p[4]-1,p[2]+p[5]-1)]).sort((a,b)=>a[1]-b[1]);
  for(const [[x,y,z,a,b,d,col,type]] of sorted){
    const brightness=type==='lamp'||type==='glass'? .57 : 1;
    const face=(side,points,tone)=>{
      const pts=points.map(p=>ff(...p).map(q=>mid+q*scale));
      const [v0,h,,v1]=pts;
      ctx.save();
      const shade=shift(col,1-brightness*(1-tone));
      if(type==='glass')ctx.globalAlpha=side==='y'?.58:.4;
      polygon(ctx,pts);ctx.fillStyle=shade;ctx.fill();
      ctx.strokeStyle=shade;ctx.lineWidth=Math.max(.42,Math.min(1.3,unit*.032));ctx.stroke();
      if(type){
        ctx.setTransform((h[0]-v0[0])/16,(h[1]-v0[1])/16,(v1[0]-v0[0])/16,(v1[1]-v0[1])/16,...v0);
        decorate(ctx,type,side);
        ctx.setTransform(1,0,0,1,0,0);
      }
      if(type!=='glass'&&Math.abs(tone)<1.12){
        polygon(ctx,pts);ctx.strokeStyle=side==='y'?'#0c1b411a':'#0d1b3b25';
        ctx.lineWidth=Math.max(.28,Math.min(1.3,unit*.02));ctx.stroke();
      }
      ctx.restore();
    };
    const xi=s>0?a:x,zi=c>0?d:z;
    if(!flat&&Math.abs(s*cam.v)>.001)face('x',[[xi,b,z],[xi,b,d],[xi,y,d],[xi,y,z]],s<0?.71:.67);
    if(!flat&&Math.abs(c*cam.v)>.001)face('z',[[x,b,zi],[a,b,zi],[a,y,zi],[x,y,zi]],c<0?.83:.89);
    if(cam.u>.001)face('y',[[x,b,z],[a,b,z],[a,b,d],[x,b,d]],1.035);
  }
  return {cv,span};
}
const icons=new Map();
function icon(index){
  if(!icons.has(index))icons.set(index,tile(index,camera(-.61,.53),52).cv.toDataURL());
  return icons.get(index);
}
return {materials,camera,tile,polygon,icon,cnDir};
})();

