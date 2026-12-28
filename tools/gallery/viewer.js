/* The offline gallery never reads a profile and never issues network requests. */
(()=>{
'use strict';
const $=id=>document.getElementById(id), by=(s,r=document)=>[...r.querySelectorAll(s)];
const glyph=name=>'<svg viewBox="0 0 24 24" class="ico" aria-hidden="true"><use href="#ico-'+name+'"/></svg>';
const escape=v=>String(v).replace(/[<>&"']/g,t=>({'<':'&lt;','>':'&gt;','&':'&amp;','"':'&quot;',"'":'&#39;'}[t]));
const clamp=(v,lo,hi)=>Math.max(lo,Math.min(hi,v));
const pad=v=>String(v).padStart(2,'0');
const fmt=v=>Number(v).toLocaleString('zh-CN');
const {index,groups,tabs,images,meshes}=ARCHIVE;
const names={relics:'典藏圣物',arms:'时序武装',machines:'星轨工坊',sites:'祭坛与遗珍',sprites:'物品图鉴'};
const prefixes={relics:'圣物',arms:'武装',machines:'工坊',sites:'遗珍',sprites:'图鉴'};
const labelImage=(url,title='',cls='')=>'<img src="'+url+'" class="'+cls+'" alt="'+escape(title)+'" draggable="false">';
const last={},defaultPose=(section,k)=>section==='sprites'||section==='arms'?0:Math.max(0,index[k].forms.length-1);
let section='relics',key='astrolabe',form=0,filter=0,flat=false,ready=false,serial=0;
let stopMotion=matchMedia('(prefers-reduced-motion:reduce)').matches,orbit=false,light=true,drift=true;
let list=[];
const host=$('glass'),view=$('view'),dialog=$('dialog');
const sky=document.querySelector('.sky');
const state={width:0,height:0,center:.442,aperture:340,zoom:1,t:0,yaw:32,pitch:19,light:true,diameter:400};
let redraw=true,paintSky=true,hero=null;
const forceCPU=new URLSearchParams(location.search).get('renderer')==='canvas';
const lens=Lens.open(host,type=>{host.dataset.engine=type;redraw=true},forceCPU);
by('[data-glyph]').forEach(e=>e.insertAdjacentHTML('afterbegin',glyph(e.dataset.glyph)));
function iconButton(button,icon,label,action){
 button.innerHTML=glyph(icon)+(label?'<span>'+label+'</span>':'');
 button.title=action;button.setAttribute('aria-label',action);
}
const badge=(section,k,id=0)=>{
 const e=index[k];
 if(section==='sprites'||!e.forms.length)return labelImage(images[e.pixels[id]??e.pixels[0]].url,'','pixel-art');
 return labelImage(e.forms[id]?.icon||e.forms[0].icon);
};
const allTabs=Object.keys(tabs);
$('tabs').innerHTML=allTabs.map(c=>'<button data-tab="'+c+'">'+tabs[c]+'</button>').join('');
function levels(c,k){const e=index[k];return c==='sprites'?e.pixels.length:e.forms.length}
const canonical=(c,k,f)=>[c,k,c==='arms'?f:0].join('/');
const paperCategory=k=>k.startsWith('module_')?3:k.startsWith('gear_')?2:1;
function assemble(){
 const query=$('search').value.trim().toLowerCase(),searching=Boolean(query),q=query.split(/\s+/);
 $('clear').hidden=!searching;$('findHint').hidden=searching;
 $('chapter').textContent=searching?'检索结果':names[section];
 $('filters').innerHTML=section==='sprites'&&!searching?['全部','物品','装备','模块'].map((x,i)=>'<button data-filter="'+i+'" aria-pressed="'+(i===filter)+'">'+x+'</button>').join(''):'';
 let choices=[];
 function add(c,k,f=defaultPose(c,k)){choices.push({c,k,f})}
 if(searching){
  for(const [k,e] of Object.entries(index)){
   const string=e.title.toLowerCase()+' underneathtime:'+k;
   if(q.every(w=>string.includes(w)))add(e.home,k);
  }
 }else for(const k of groups[section]){
  if(section==='sprites'&&filter&&paperCategory(k)!==filter)continue;
  if(section==='arms'){add(section,k,0);add(section,k,1)}else add(section,k);
 }
 list=choices;
 $('total').textContent=choices.length+(section==='arms'&&!searching?' 式':' 件');
 $('items').dataset.shelf=searching?'results':section;
 $('items').innerHTML=choices.map(({c,k,f},i)=>{
  const e=index[k],variant=c==='arms'?e.forms[f].label:'',sub=searching?prefixes[c]:variant;
  return '<button class="item" data-list="'+i+'" title="'+escape(e.title+(variant?' · '+variant:''))+'" aria-label="'+escape(e.title+' '+sub)+'">'+
    '<span class="holder">'+badge(c,k,f)+'</span><span class="label">'+escape(e.title)+'</span>'+(sub?'<small>'+escape(sub)+'</small>':'')+'</button>';
 }).join('');
 $('empty').hidden=!!choices.length;
 $('shelves').scrollTop=0;
 mark(!searching);
}
function position(){
 if($('search').value.trim())return list.findIndex(x=>x.k===key);
 const current=canonical(section,key,form);
 return list.findIndex(x=>canonical(x.c,x.k,x.f)===current);
}
function mark(follow=true){
 const search=!!$('search').value.trim(),pos=position();
 by('#tabs button').forEach(b=>b.setAttribute('aria-pressed',String(!search&&b.dataset.tab===section)));
 by('.item',$('items')).forEach((b,i)=>{
  b.setAttribute('aria-current',String(i===pos));
  if(follow&&i===pos&&!singleColumn()){
   const area=$('shelves'),a=area.getBoundingClientRect(),r=b.getBoundingClientRect();
   if(r.top<a.top)area.scrollTop-=a.top-r.top+8;
   if(r.bottom>a.bottom)area.scrollTop+=r.bottom-a.bottom+8;
  }
 });
 let i=pos>=0?pos:groups[section].indexOf(key),n=pos>=0?list.length:groups[section].length;
 $('folio').textContent=pad(i+1);$('pages').textContent=pad(n);
 $('series').textContent=pos>=0&&search?'检索':names[section];
 $('previous').disabled=$('next').disabled=list.length<2;
}
function singleColumn(){return matchMedia('(max-width:800px)').matches&&!document.body.classList.contains('present')}
function updateControls(){
 $('rotate').disabled=flat;
 $('light').disabled=flat;
 $('rotate').setAttribute('aria-pressed',String(orbit&&!flat));
 $('light').setAttribute('aria-pressed',String(light&&!flat));
 iconButton($('motion'),stopMotion?'play':'pause',stopMotion?'播放':'暂停',stopMotion?'继续全部动态':'暂停全部动态');
 iconButton($('light'),light&&!flat?'moon':'sun',light&&!flat?'月光':'原色',flat?'平面图显示原始色彩':'切换月光与原色');
 $('motion').setAttribute('aria-pressed',String(stopMotion));
 document.body.classList.toggle('stopped',stopMotion);
 document.body.classList.toggle('flat-light',!light);
 const touch=matchMedia('(pointer:coarse)').matches;
 $('hint').textContent=touch?(flat?'物品原图　·　双指缩放':'单指旋转　·　双指缩放'):(flat?'物品原图　·　滚轮缩放':'拖动旋转　·　滚轮缩放');
 $('zoom').textContent=Math.round(state.zoom*100)+'%';
 $('minus').disabled=state.zoom<=.5;$('plus').disabled=state.zoom>=2.5;
}
function zoom(v){
 state.zoom=clamp(v,.5,2.5);redraw=true;
 $('zoom').textContent=Math.round(state.zoom*100)+'%';
 $('minus').disabled=state.zoom<=.5;$('plus').disabled=state.zoom>=2.5;
}
function reset(){
 state.yaw=hero?.az||0;state.pitch=hero?.el||0;
 zoom(1);redraw=true;
}
function pause(){stopMotion=!stopMotion;redraw=true;paintSky=true;updateControls()}
function swing(){if(flat)return;drift=false;orbit=!orbit;if(orbit)stopMotion=false;updateControls();redraw=true}
function freeze(){drift=false;if(orbit){orbit=false;updateControls()}}
function turn(h,v){if(flat)return;freeze();state.yaw+=h;state.pitch=clamp(state.pitch+v,-90,90);redraw=true}
function refreshModes(){
 const e=index[key],labels=flat?(e.pixels.length>1?['常态','激活']:[]):(e.forms.length>1?e.forms.map(f=>f.label):[]);
 let out=labels.map((name,i)=>'<button data-mode="'+i+'" aria-pressed="'+(i===form)+'">'+name+'</button>').join('');
 if(e.forms.length&&e.pixels.length)out+='<button id="swap">'+glyph(flat?'box':'grid')+(flat?'立体':'图标')+'</button>';
 $('modes').innerHTML=out;
}
async function display(c,k,f=defaultPose(c,k),preserve=false){
 if(!groups[c]?.includes(k)||!Number.isInteger(f)||f<0||f>=levels(c,k))return;
 const id=++serial;
 const old=section,prior=key;
 section=c;key=k;form=f;last[section]={key,form};
 if(old!==section&&!$('search').value.trim())assemble();
 const object=index[key],tag=object.title;
 flat=section==='sprites';hero=flat?null:object.forms[form];
 if(!preserve||old!==section||prior!==key)reset();
 host.classList.toggle('flat',flat);host.classList.add('loading');host.setAttribute('aria-busy','true');
 host.setAttribute('aria-label',tag+(flat?'，平面物品图，按加减键缩放':'，拖动或用方向键旋转，加减键缩放'));
 ready=false;$('error').hidden=true;
 $('name').textContent=tag;
 $('verse').textContent=flat?'':object.verse;
 $('tip').textContent=object.tip;
 refreshModes();mark();updateControls();
 document.title=tag+' · 时空深渊星图画册';
 const hash='#'+section+'/'+key+'/'+form;
 if(location.hash!==hash)try{history.replaceState(null,'',hash)}catch{}
 try{
  const ok=await lens.open(hero?.mesh,flat?object.pixels[form]:null);
  if(!ok||id!==serial)return;
  ready=true;host.classList.remove('loading');
  host.setAttribute('aria-busy','false');
  measure();redraw=true;
 }catch(err){
  if(id!==serial)return;
  host.classList.remove('loading');host.setAttribute('aria-busy','false');
  $('error').hidden=false;console.error(err);
 }
}
function route(c,k,f,follow=true){
 if(!groups[c]?.includes(k))return;
 $('search').value='';filter=0;
 section=c;assemble();
 display(c,k,f);if(follow)topOfPage();
}
function change(c){
 const x=last[c]||{key:groups[c][0],form:defaultPose(c,groups[c][0])};
 route(c,x.key,x.form);
}
function swap(){
 const obj=index[key];
 if(!obj.forms.length||!obj.pixels.length)return;
 const target=flat?obj.home:'sprites';
 route(target,key,Math.min(form,levels(target,key)-1));
}
function topOfPage(){
 if(singleColumn())window.scrollTo({top:0,behavior:'instant'});
}
function step(direction){
 if(!list.length)return;
 const now=position(),n=now<0?(direction<0?list.length-1:0):(now+direction+list.length)%list.length;
 const item=list[n];display(item.c,item.k,item.f);
}
function galleryClick(n){const t=list[n];if(t){display(t.c,t.k,t.f);topOfPage()}}
$('tabs').onclick=e=>{const b=e.target.closest('[data-tab]');if(b)change(b.dataset.tab)};
$('filters').onclick=e=>{
 const b=e.target.closest('[data-filter]');if(!b)return;
 filter=Number(b.dataset.filter);assemble();
 if(position()<0&&list.length)galleryClick(0);
};
$('items').onclick=e=>{const b=e.target.closest('[data-list]');if(b)galleryClick(+b.dataset.list)};
$('modes').onclick=e=>{
 if(e.target.closest('#swap'))swap();
 const b=e.target.closest('[data-mode]');if(b)display(section,key,+b.dataset.mode,true);
};
$('search').oninput=assemble;
$('search').onkeydown=e=>{
 if(e.key==='Enter'&&list.length){e.preventDefault();galleryClick(0);$('search').blur()}
 if(e.key==='Escape'){e.preventDefault();$('search').value='';assemble();$('search').blur()}
};
$('clear').onclick=()=>{$('search').value='';assemble();$('search').focus()};
$('minus').onclick=()=>zoom(state.zoom/1.2);
$('plus').onclick=()=>zoom(state.zoom*1.2);
$('zoom').onclick=()=>zoom(1);
$('previous').onclick=()=>step(-1);
$('next').onclick=()=>step(1);
$('motion').onclick=pause;
$('rotate').onclick=swing;
$('recenter').onclick=reset;
$('light').onclick=()=>{light=!light;state.light=light;redraw=true;updateControls()};
function full(){
 const on=document.body.classList.toggle('present');
 iconButton($('focus'),on?'shrink':'expand','',on?'返回画册　F':'专注观赏　F');
 window.scrollTo({top:0,behavior:'instant'});measure();
}
$('focus').onclick=full;


function card(title,body){
 $('sheetTitle').textContent=title;$('article').innerHTML=body;
 if(!dialog.open)dialog.showModal();
 dialog.scrollTop=0;
}
function reference(k,name,n){
 const label=escape(name)+(n>1?' × '+fmt(n):'');
 if(!index[k])return '<span class="unit">'+label+'</span>';
 const c=index[k].home;
 return '<button class="unit" data-ref="'+k+'">'+badge(c,k,defaultPose(c,k))+label+'</button>';
}
function detail(){
 const obj=index[key],source=obj.sources;
 let metadata='';
 const label=flat?(obj.pixels.length>1?form?'激活':'常态':'物品图标'):hero.label;
 if(flat){
  const pic=images[obj.pixels[form]];
  metadata=pic.w+' × '+pic.w+' 像素'+(pic.n>1?'　·　'+pic.n+' 帧':'');
 }else{
  const boxes=meshes[hero.mesh],n=boxes.reduce((v,el)=>v+el[8].length,0);
  const count=Math.max(...boxes.flatMap(el=>el[8].map(f=>images[f[1]].n)));
  metadata=fmt(boxes.length)+' 个部件　·　'+fmt(n)+' 个面'+(count>1?'　·　'+count+' 帧':'');
 }
 let body='<div class="mini">'+badge(section,key,form)+'<div><h3>'+escape(obj.title)+'</h3><div class="id">underneathtime:'+key+'</div><div class="meta">'+label+'　·　'+metadata+'</div></div></div>';
 body+='<p class="use">'+escape(obj.desc||obj.tip)+'</p>';
 if(obj.notes.length){
  body+='<h3>寻访</h3>';
  for(const note of obj.notes)body+='<p><b>'+escape(note[0])+'</b>　'+escape(note[1])+'</p>';
 }
 if(source.length){
  body+='<h3>制作途径</h3>';
  for(const row of source){
   body+='<div class="craft"><b>'+escape(row.where)+(row.count>1?'　·　每批 '+fmt(row.count)+' 件':'')+'</b>'+row.mats.map(v=>reference(...v)).join('')+'</div>';
  }
 }
 if(obj.links.length)body+='<h3>可用于制作</h3><div>'+obj.links.map(k=>reference(k,index[k].title,1)).join('')+'</div>';
 if(source.length||obj.links.length)body+='<p class="caption">材料按《第十三刻》独立版的基础配方列出。可点图标查看相关藏品。完整摆法、仪式条件和消耗见《时之书工艺图录》。</p>';
 card('藏品档案',body);
}
function help(){
 const keys=[['← → ↑ ↓','调整视角'],['−　＋','缩小与放大'],['0','重置视角'],['[　]','上一件与下一件'],['空格','暂停或继续动态'],['V','切换形态'],['G','立体与物品图标'],['F','专注观赏'],['/','查找藏品'],['Esc','关闭档案或返回画册']];
 let html='<p>拖动模型或用单指滑动改变视角。滚动鼠标、双指捏合或点击加减号调整大小。双击或点圆箭头可回到初始角度。</p>';
 html+='<h3>看一看另一面</h3><p>点「环视」让藏品自动旋转。「月光」给表面添上明暗，切到「原色」可核对贴图。武装和机器能在名称旁切换状态。点「藏品档案」查看用途、材料与去向。</p>';
 html+='<h3>键盘操作</h3>'+keys.map(([shortcut,action])=>'<div class="key"><div><kbd>'+shortcut+'</kbd></div><span>'+action+'</span></div>').join('');
 html+='<h3>关于这本画册</h3><p>全部模型和图标取自《时空深渊 · 第十三刻》1.20.1 的自制资源。馆内展示 11 件立体圣物、8 式武装和 38 件方块，物品图鉴收入 106 幅像素图。观测台与星环为画册布景，游戏中的环境光、粒子及着色器效果会有所不同。</p>';
 html+='<p class="caption">当前使用 '+(lens.kind==='canvas'?'兼容绘制':'WebGL')+'。全书可在本地离线阅读。窗口过小时可以点右上角的专注按钮。</p>';
 card('观赏指南',html);
}
$('article').onclick=e=>{
 const target=e.target.closest('[data-ref]');if(!target)return;
 const id=target.dataset.ref;dialog.close();route(index[id].home,id);
};
$('about').onclick=detail;$('help').onclick=help;$('close').onclick=()=>dialog.close();
dialog.onclick=e=>{
 const r=dialog.getBoundingClientRect();
 if(e.clientX<r.left||e.clientX>r.right||e.clientY<r.top||e.clientY>r.bottom)dialog.close();
};
document.addEventListener('keydown',e=>{
 if(dialog.open||e.target=== $('search')||e.ctrlKey||e.metaKey||e.altKey||e.isComposing)return;
 if(e.target.closest('button')&&(e.key===' '||e.key==='Enter'))return;
 const handlers={
  ArrowLeft:()=>turn(-10,0),ArrowRight:()=>turn(10,0),
  ArrowUp:()=>turn(0,9),ArrowDown:()=>turn(0,-9),
  '-':()=>zoom(state.zoom/1.2),'+':()=>zoom(state.zoom*1.2),'=':()=>zoom(state.zoom*1.2),
  '0':reset,'[':()=>step(-1),']':()=>step(1),' ':pause,
  f:full,v:()=>{if(levels(section,key)>1)display(section,key,1-form,true)},
  g:swap,'/':()=>{if(document.body.classList.contains('present'))full();$('search').focus()},
  Escape:()=>{if(document.body.classList.contains('present'))full()},
  '?':help
 };
 const act=handlers[e.key]||handlers[e.key.toLowerCase()];
 if(act){e.preventDefault();act()}
});
const active=new Map();
let gesture=null;
function distance(){
 const [a,b]=[...active.values()];
 return a&&b?Math.hypot(a.x-b.x,a.y-b.y):0;
}
host.addEventListener('pointerdown',e=>{
 if(e.button!==0||active.size>=2)return;
 active.set(e.pointerId,{x:e.clientX,y:e.clientY});host.setPointerCapture(e.pointerId);
 if(active.size===2)gesture={zoom:state.zoom,d:Math.max(1,distance())};
});
host.addEventListener('pointermove',e=>{
 const old=active.get(e.pointerId);if(!old)return;
 const x=e.clientX-old.x,y=e.clientY-old.y;
 active.set(e.pointerId,{x:e.clientX,y:e.clientY});
 if(gesture&&active.size===2){zoom(gesture.zoom*distance()/gesture.d);return}
 if(flat||!x&&!y)return;
 const v=clamp(196/state.diameter,.28,.7);
 turn(x*v,y*v);
});
function release(e){active.delete(e.pointerId);if(active.size<2)gesture=null}
for(const name of ['pointerup','pointercancel','lostpointercapture'])host.addEventListener(name,release);
host.ondblclick=reset;
host.addEventListener('wheel',e=>{if(e.ctrlKey)return;e.preventDefault();zoom(state.zoom*Math.exp(-clamp(e.deltaY,-260,260)*.0018))},{passive:false});

/* An animated star dial surrounds the view. The source mesh stays rigid. */
const stars=$('motes'),pen=stars.getContext('2d');
const inner=sky.querySelector('.inner-dial'),ecliptic=sky.querySelector('.ecliptic');
let seed=1942017;
const random=()=>((seed=Math.imul(seed,1664525)+1013904223>>>0)/4294967296);
const dust=Array.from({length:105},()=>[random(),random(),random()*6.28,random()*.7+.4,random()>.7]);
function spark(x,y,r,c){
 pen.fillStyle=c;pen.beginPath();
 pen.moveTo(x,y-r*1.4);pen.lineTo(x+r*.18,y-r*.17);pen.lineTo(x+r,y);
 pen.lineTo(x+r*.18,y+r*.16);pen.lineTo(x,y+r*1.4);pen.lineTo(x-r*.18,y+r*.17);
 pen.lineTo(x-r,y);pen.lineTo(x-r*.18,y-r*.17);pen.closePath();pen.fill();
}
function ambience(){
 const t=state.t,d=state.diameter,w=state.width,h=state.height,x=w/2,y=h*.442;
 pen.clearRect(0,0,w,h);
 const gloss=pen.createRadialGradient(x,y+d*.454,0,x,y+d*.454,d*.12);
 gloss.addColorStop(0,'#93e6ff90');gloss.addColorStop(1,'#93e6ff00');
 pen.save();pen.translate(0,y+d*.454);pen.scale(1,.28);pen.translate(0,-y-d*.454);
 pen.fillStyle=gloss;pen.fillRect(x-d*.2,y+d*.2,d*.4,d*.5);pen.restore();
 for(let i=0;i<dust.length;i++){
   const [u,v,a,s,ice]=dust[i];
   let px=u*w,py=v*h,cycle=.6+.38*Math.cos(a+t*1.9*s),radius=s*1.05;
   if(i<26){
    const rise=(v+t*.041)%1;
    px=x+(u-.5)*d*(.41+rise*.24)+Math.cos(a+t*.85)*d*.016;
    py=y+d*(.452-rise*.59);
    cycle*=Math.sin(Math.PI*rise);radius*=2;
   }
   pen.globalAlpha=cycle;
   const color=ice?'#93e8ff':'#ffebb4';
   if(i%9===0)spark(px,py,radius*2.7,color);
   else{pen.fillStyle=color;pen.beginPath();pen.arc(px,py,radius,0,Math.PI*2);pen.fill()}
 }
 pen.globalAlpha=1;
 for(const [offset,speed,c] of [[0,.105,'#a3e8ff'],[Math.PI,.105,'#ffe9c9']]){
   const a=t*speed+offset-.62,r=d*.496;
   for(let i=0;i<18;i++){
    pen.globalAlpha=.075+i*.035;
    pen.beginPath();pen.arc(x,y,r,a-.021*(18-i),a-.021*(17-i));pen.strokeStyle=c;pen.lineWidth=1.5;pen.stroke();
   }
   pen.globalAlpha=1;spark(x+r*Math.cos(a),y+r*Math.sin(a),5,c);
 }
 inner.setAttribute('transform','rotate('+(-t*1.1)+')');ecliptic.setAttribute('transform','rotate('+t*2.1+')');
}
function measure(){
 state.width=view.clientWidth;state.height=view.clientHeight;
 const d=Math.min(state.width*.78,state.height*.754);
 state.diameter=d;
 state.aperture=d*(flat ? .85 : section==='machines'||section==='sites' ? .87 : section==='arms' ? .88 : .79);
 host.style.setProperty('--diameter',d+'px');view.style.setProperty('--diameter',d+'px');
 const ratio=Math.min(1.55,window.devicePixelRatio||1);
 stars.width=Math.max(1,Math.round(state.width*ratio));stars.height=Math.max(1,Math.round(state.height*ratio));
 pen.setTransform(ratio,0,0,ratio,0,0);
 redraw=true;paintSky=true;
}
let visible=true,previous=0,drawn=-1,skyAt=-1;
function tick(now){
 const dt=previous?Math.min(.11,(now-previous)/1000):0;previous=now;
 if(!visible||document.hidden){requestAnimationFrame(tick);return}
 const move=!stopMotion&&!dialog.open;
 if(move){
  state.t+=dt;
  if(orbit&&!flat){state.yaw+=dt*11;redraw=true}
  if(drift&&!flat){
   state.yaw+=dt*2.5*Math.cos(state.t*.31);
   if(state.t-drawn>1/24)redraw=true;
  }
  if(lens.dynamic&&state.t-drawn>1/24)redraw=true;
  if(state.t-skyAt>1/23)paintSky=true;
 }
 if(paintSky){ambience();paintSky=false;skyAt=state.t}
 if(ready&&redraw&&state.width>0&&state.height>0){
   if(lens.kind==='webgl'||state.t-drawn>1/22||!orbit||!move||active.size||host.dataset.current!==section+'/'+key+'/'+form){
    lens.draw(state);redraw=false;drawn=state.t;
    host.dataset.current=section+'/'+key+'/'+form;
   }
 }
 requestAnimationFrame(tick);
}
if(window.ResizeObserver)new ResizeObserver(measure).observe(view);
if(window.IntersectionObserver)new IntersectionObserver(([entry])=>{visible=entry.isIntersecting;redraw=paintSky=true}).observe(view);
window.addEventListener('resize',measure);
function navigate(){
 const [c,k,f]=location.hash.slice(1).split('/');
 if(Object.hasOwn(groups,c)&&groups[c].includes(k)&&/^[01]$/.test(f)&&+f<levels(c,k))route(c,k,+f,false);
 else route('relics','astrolabe',0,false);
}
window.onhashchange=navigate;
measure();navigate();requestAnimationFrame(tick);
})();

