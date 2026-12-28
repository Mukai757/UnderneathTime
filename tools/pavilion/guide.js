const $=id=>document.getElementById(id),all=sel=>Array.from(document.querySelectorAll(sel));
const icon=(id,flip=false)=>'<svg aria-hidden="true"'+(flip?' class="flip"':'')+'><use href="#u-'+id+'"/></svg>';
const pad=i=>String(i).padStart(2,'0'),fmt=i=>Number(i).toLocaleString('en-US');
const escapeText=s=>String(s).replace(/[&<>"']/g,m=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[m]));
const key='ut-pavilion-2-'+D.key;
const storage={layers:[],ref:'altar',origin:[0,0,0]};
let persistent=true;
try{
  const prev=JSON.parse(localStorage.getItem(key)||'null');
  if(prev&&Array.isArray(prev.layers))storage.layers=prev.layers.filter(y=>Number.isInteger(y)&&y>=0&&y<H);
  if(prev&&['altar','zero','world'].includes(prev.ref))storage.ref=prev.ref;
  if(prev&&Array.isArray(prev.origin)&&prev.origin.length===3&&prev.origin.every(x=>Number.isInteger(x)&&Math.abs(x)<31000000))storage.origin=prev.origin;
}catch(e){persistent=false}
const done=new Set(storage.layers);
function save(){
  try{
    storage.layers=[...done].sort((a,b)=>a-b);
    localStorage.setItem(key,JSON.stringify(storage));
    persistent=true;
  }catch(e){persistent=false}
}
const initialYaw=-.54,initialPitch=.52;
const S={view:'solid',cut:'all',yaw:initialYaw,pitch:initialPitch,turn:0,
  nine:false,panel:'stock',only:false,filter:null,variant:null,pin:null,level:byLayer.findIndex((b,y)=>!done.has(y)),
  orbit:true,trace:true,axes:true,zoom:1,pan:[0,0],photo:0,scope:'all'};
if(S.level<0)S.level=0;
function coord(pos,ref=storage.ref){
  return pos.slice(0,3).map((x,i)=>ref==='altar'?x-D.anchor[i]:ref==='world'?x+storage.origin[i]:x);
}
const cname=()=>({altar:'祭坛',zero:'原点',world:'世界'})[storage.ref];
const sign=v=>v>0&&storage.ref==='altar'?'+'+v:v+'';
const xyz=p=>coord(p).map(sign).join(' , ');
const markY=y=>'Y '+sign(coord([0,y,0])[1]);
const studio=new Studio($('map'),$('sky'),$('dial'),S,coord);
const stock=new Map();
const stateCounts=MAT.map((m,index)=>({...m,index,count:0,layers:range(H).map(()=>0)}));
for(const b of D.blocks){
  const p=MAT[b[3]];
  if(!stock.has(p.id))stock.set(p.id,{...p,index:b[3],count:0,layers:range(H).map(()=>0),variants:new Set()});
  const rec=stock.get(p.id);
  rec.count+=p.amount;rec.layers[b[1]]+=p.amount;rec.variants.add(b[3]);
  const state=stateCounts[b[3]];
  state.count+=p.amount;state.layers[b[1]]+=p.amount;
}
const items=[...stock.values()].sort((a,b)=>b.count-a.count||a.index-b.index);
const highlighted=()=>S.variant!==null?stateCounts[S.variant]:stock.get(S.filter);
const remaining=it=>it.layers.reduce((n,k,i)=>n+(done.has(i)?0:k),0);
const total=items.reduce((n,it)=>n+it.count,0);
const fmtQty=n=>n<64?n+' 个':Math.floor(n/64)+' 组'+(n%64?' ＋ '+(n%64):'');
const scopeName=()=>({all:'整座',layer:'第 '+pad(S.level+1)+' 层',left:'未建楼层'})[S.scope];
const countFor=it=>S.scope==='layer'?it.layers[S.level]:S.scope==='left'?remaining(it):it.count;
const qtyAt=y=>items.reduce((n,t)=>n+t.layers[y],0);
function visibleItems(search=true){
  const needle=search?$('search').value.trim().toLowerCase():'';
  return items.filter(it=>countFor(it)>0&&(!needle||[it.id,it.label,it.family].some(v=>v.toLowerCase().includes(needle))));
}
function notify(text,ms=2400){
  const el=$('hint');clearTimeout(notify.timer);el.textContent=text;el.hidden=false;
  notify.timer=setTimeout(()=>{el.hidden=true},ms);
}
function pills(name,val){
  all('[data-'+name+']').forEach(b=>{if(b.tagName==='BUTTON')b.setAttribute('aria-pressed',String(b.dataset[name]===val))});
}
function pressed(id,v){$(id).setAttribute('aria-pressed',String(!!v))}
function coordinates(){
  $('refLabel').textContent=' · '+cname();
  $('refPoint').innerHTML=icon('mark')+cname()+'坐标';
}
function makeLevels(){
  const max=Math.max(...byLayer.map(b=>b.length));
  $('levels').innerHTML=byLayer.map((row,i)=>{
    return '<button data-floor="'+i+'" class="'+(specialYs.has(i)?'key-floor':'')+'" style="--t:'+Math.max(9,Math.round(Math.sqrt(row.length/max)*100))+'%"><span class="bar"></span><span class="num">'+pad(i+1)+'</span></button>';
  }).join('');
}
function updateLevels(){
  const y=S.level,it=highlighted();
  $('level').textContent=pad(y+1);
  const special=y===AY?'祭坛':specialYs.has(y)?'嵌板':'';
  $('layerText').innerHTML='<span>'+markY(y)+'</span><i></i><span>'+fmt(byLayer[y].length)+' 格</span>'+(special?'<b>'+special+'</b>':'');
  $('prev').disabled=y===0;$('next').disabled=y===H-1;
  $('mark').lastElementChild.textContent=done.has(y)?'本层已建':'标记已建';pressed('mark',done.has(y));
  for(const el of $('levels').children){
    const i=+el.dataset.floor;
    el.setAttribute('aria-current',String(i===y));
    el.classList.toggle('complete',done.has(i));
    el.classList.toggle('unlit',!!it&&!it.layers[i]);
    el.classList.toggle('lit',!!it&&!!it.layers[i]);
    const keyName=i===AY?' · 时流祭坛和基座':specialYs.has(i)?' · 星砂嵌板':'';
    el.title='第 '+(i+1)+' 层 · '+markY(i)+' · '+(it?it.label+' × '+it.layers[i]:byLayer[i].length+' 格')+keyName+(done.has(i)?' · 已建':'');
    el.setAttribute('aria-label',el.title);
  }
  const n=done.size;
  $('meterLabel').innerHTML='已建 <b>'+n+' / '+H+'</b> 层'+(!persistent?' · 仅本页':'');
  $('progress').firstElementChild.style.width=(100*n/H)+'%';
}
function updateRows(reset=false){
  const wrapper=$('stockRows'),saved=reset?0:wrapper.scrollTop;
  const full=visibleItems(false),list=visibleItems(),current=full.reduce((sum,item)=>sum+countFor(item),0);
  const row=(n,desc)=>'<div><b>'+n+'</b><span>'+desc+'</span></div>';
  $('counts').innerHTML=row(fmt(current),S.scope==='all'?'方块用量':S.scope==='layer'?'本层用量':'还需方块')+row(full.length,'种材料')+row(S.scope==='all'?H:S.scope==='left'?H-done.size:pad(S.level+1),S.scope==='layer'?'当前层':'层');
  let text='';
  for(const item of list){
    const variants=[...item.variants].filter(i=>countFor(stateCounts[i])>0);
    const n=countFor(item),extra=variants.length>1?variants.length+' 种放法':(item.variants.size>1?MAT[variants[0]].how:item.family);
    const sub=n>=64?fmtQty(n):extra;
    const glyph=item.k.endsWith('_slab')?'上/下':item.k.endsWith('_stairs')?'↑⇧':item.mark;
    const chip=S.view==='plan'?'<span class="plan-chip" style="background:'+item.color+';color:'+item.ink+'">'+escapeText(glyph)+'</span>':'';
    text+='<button class="stock-item" data-item="'+item.id+'" aria-pressed="'+(S.filter===item.id)+'" title="'+escapeText(item.label+' · '+item.id+' · '+fmtQty(n)+' · 高亮所在位置')+'">'+
      '<img width="38" height="38" alt="" src="'+Tiles.icon(item.index)+'">'+
      '<span><b>'+escapeText(item.label)+'</b><small>'+escapeText(sub)+'</small></span>'+chip+'<strong>'+fmt(n)+'</strong></button>';
  }
  if(!text){
    if(!full.length)text='<p class="none">'+(S.scope==='left'?'全部楼层已经标记完成。':'这一层没有需要放置的方块。')+'</p>';
    else text='<p class="none">没有匹配的材料。<br>试试名称、类别或方块 ID。<br><button id="clearQuery">清除搜索</button></p>';
  }
  wrapper.innerHTML=text;wrapper.scrollTop=saved;
  let foot='点材料高亮位置 · 64 个计为 1 组';
  if($('search').value.trim())foot='匹配 '+list.length+' 种 · 共 '+fmt(list.reduce((n,t)=>n+countFor(t),0))+' 个';
  if(S.scope==='left'&&!$('search').value.trim())foot='按未标记楼层合计，不读取游戏背包';
  $('stockFoot').textContent=foot;
  $('listBtn').disabled=!list.length;
}
function points(){
  const card=i=>{
    const t=D.targets[i],focus=t[1]===S.level;
    const unit=i===0?'时流祭坛':t[3]+(i<5?'基座':'嵌板');
    return '<button class="point'+(focus?' here':'')+'" data-target="'+i+'" title="'+unit+' · 在蓝图中定位"><b>'+unit+
      '</b><span>'+xyz(t)+'</span><small>'+pad(t[1]+1)+' 层</small></button>';
  };
  $('locations').innerHTML='<h3>仪式只用五块</h3><p>四座时砂基座与祭坛同高。沿四个正方向走两格，和祭坛之间各空一格。</p>'+
    '<div class="xyz-label">坐标按 X、Y、Z 排列 · 点一行看蓝图</div>'+range(5).map(card).join('')+
    '<div class="sky-warn">'+icon('spark')+'祭坛正上方整列留空，直通天空。</div>'+
    '<h3>装饰天球 · 另加四块</h3><p>从祭坛往北、南各 6 格再下 1 格。东、西各 6 格再上 5 格。星砂嵌板只控制天球外观。</p>'+
    [5,6,7,8].map(card).join('');
}
function syncView(){
  for(const field of ['view','panel','cut','scope'])pills(field,S[field]);
  $('stage').dataset.view=S.view;
  $('compass').hidden=S.view==='photo';$('left').hidden=$('right').hidden=S.view==='photo';
  $('cut').hidden=S.nine||S.view!=='solid';$('planTools').hidden=S.view!=='plan';
  $('targetTools').hidden=!S.nine;
  $('orb').hidden=S.view!=='solid'||S.nine||!!S.filter||!!S.pin||S.cut==='slice'||(S.cut==='lower'&&S.level<AY+5);
  pressed('orb',S.orbit);
  $('photoTools').hidden=$('photoCaption').hidden=S.view!=='photo';
  $('dim').hidden=S.view==='photo'||S.nine;
  if(S.view==='photo'&&D.views.length){
    const view=D.views[S.photo];pills('photo',String(S.photo));
    $('photoCaption').innerHTML='<b>'+escapeText(view.heading)+'</b><span>'+escapeText(view.caption)+'</span>';
  }
  $('dim').textContent=S.view==='plan'?('第 '+pad(S.level+1)+' 层 · '+markY(S.level)+' · '+cname()+'坐标'):
    S.cut==='all'?D.size.join(' × ')+'  格  ·  南向入口':
      ((S.cut==='lower'?'第 01 — ':'第 ')+pad(S.level+1)+' 层  ·  '+markY(S.level));
  $('trace').disabled=S.level===0;pressed('trace',S.trace);pressed('axes',S.axes);
  $('stock').hidden=S.panel!=='stock';$('points').hidden=S.panel!=='points';
  pressed('justNine',S.nine);
  $('justNine').innerHTML=icon('mark')+(S.nine?'恢复全景':'只看九处');
  $('action').classList.toggle('photos',S.view==='photo');
  $('quickFive').hidden=S.nine||S.view==='photo';
  $('motionHint').textContent=S.view==='plan'?'拖动平移 · 点格查坐标':S.view==='solid'?'拖动旋转 · 滚轮缩放':'';
  $('scale').textContent=Math.round(S.zoom*100)+'%';
  $('out').disabled=S.zoom<=.56;$('in').disabled=S.zoom>=8;
}
function selection(){
  const pick=$('selection'),hint=$('inspector');
  const sel=highlighted(),pin=S.pin;
  pick.hidden=!sel||!!pin||S.view==='photo';hint.hidden=!pin||S.view==='photo';
  const close='<button class="dismiss" data-act="dismiss" aria-label="取消选择">'+icon('close')+'</button>';
  if(!pick.hidden){
    const text='本层 '+sel.layers[S.level]+' · 共 '+sel.count;
    const details=S.variant===null?'':'<span class="how">'+escapeText(sel.how)+'</span>';
    const variants=stock.get(sel.id).variants.size>1?'<button class="aside-btn" data-act="variants" title="按放置状态统计和高亮">放法</button>':'';
    pick.innerHTML='<img alt="" src="'+Tiles.icon(sel.index)+'"><div><b>'+escapeText(sel.label)+'</b>'+details+'<small>'+text+'</small></div>'+variants+
      '<button class="aside-btn" data-act="seek" title="转到下一处有该材料的楼层">'+(sel.layers[S.level]?'下处':'定位')+'</button>'+
      '<button class="aside-btn" data-act="only" aria-pressed="'+S.only+'">'+(S.only?'恢复':'单看')+'</button>'+close;
  }
  if(!hint.hidden){
    const [x,y,z,i]=pin,m=MAT[i],air=between(x,y,z);
    let title=air?'向上留空':m?m.label:'空位';
    const note=air?'祭坛上方不可封顶':m?m.how:'';
    const blank=air?'✧':'◇';
    hint.innerHTML=(m?'<img alt="" src="'+Tiles.icon(i)+'">':'<span class="air">'+blank+'</span>')+
      '<div title="'+escapeText(m?m.id+' '+JSON.stringify(m.props):title)+'"><b>'+escapeText(title)+'</b>'+
      (note?'<span class="how">'+escapeText(note)+'</span>':'')+
      '<small>'+cname()+' · '+xyz(pin)+'  ·  '+pad(y+1)+' 层</small></div>'+
      (S.view!=='plan'?'<button data-act="toPlan" class="aside-btn">看本层</button>':m?'<button data-act="pick" class="aside-btn">同类</button>':'')+close;
  }
}
function render(resetList=false){
  $('hot').hidden=true;syncView();coordinates();updateLevels();updateRows(resetList);points();selection();studio.request();
}
function camera(reset=true){
  S.zoom=1;S.pan=[0,0];
  if(reset){S.yaw=initialYaw;S.pitch=S.nine?.57:initialPitch;S.turn=0}
  syncView();studio.request();
}
function noSelection(){
  S.pin=null;S.filter=null;S.variant=null;S.only=false;
}
function orient(v){
  if(v==='photo'&&!D.views.length)return;
  if(S.view===v&&!S.nine)return;
  const old=S.view;
  S.view=v;S.nine=false;
  if(v==='photo')noSelection();
  else if(S.pin&&S.pin[3]<0)S.pin=null;
  else if(v==='plan'&&S.pin)S.level=S.pin[1];
  else if(v==='solid'&&old==='plan')S.cut='all';
  camera(false);render();
}
function setLevel(y,reveal=true){
  if(y<0||y>=H)return;
  const justNine=S.nine;S.level=y;S.pin=null;S.nine=false;
  if(S.view==='photo'||justNine){S.view='plan';camera()}
  else if(S.view==='solid'&&S.cut==='all'&&reveal)S.cut='lower';
  if(S.panel==='stock'&&S.scope==='all'&&!S.filter)S.scope='layer';
  render(true);
}
function mark(y){
  const was=done.has(y);
  if(was)done.delete(y);else done.add(y);
  save();render();
  notify((was?'撤销第 '+pad(y+1)+' 层标记':done.size===H?'全部楼层已建成':'第 '+pad(y+1)+' 层已建')+(persistent?'':' · 仅本次打开有效'));
}
function showTarget(b){
  S.view='plan';S.level=b[1];S.nine=false;S.pin=b;
  S.filter=null;S.variant=null;S.only=false;S.pan=[0,0];S.zoom=1;
  render(true);studio.center(b,b[1]===AY?2.7:2.32);syncView();
  scrollToDrawing();
}
function scrollToDrawing(){
  if($('stage').getBoundingClientRect().top<0&&window.innerWidth<=800)window.scrollTo({top:0,behavior:'instant'});
}
function setMaterial(id){
  const same=S.filter===id;
  noSelection();
  if(!same){
    S.filter=id;S.nine=false;
    if(S.view==='photo'){S.view='solid';camera()}
    if(S.view==='plan'&&!stock.get(id).layers[S.level])locate(false);
    else if(S.view==='solid'&&S.cut!=='all'&&!stock.get(id).layers[S.level])S.cut='all';
  }
  render();scrollToDrawing();
}
function locate(next=true){
  const t=highlighted();if(!t)return;
  const available=range(H).filter(j=>t.layers[j]&&(S.scope!=='left'||!done.has(j)));
  const y=available.find(j=>j>=S.level+Number(next))??available[0];
  if(y===undefined){notify('未建楼层中没有这项材料');return}
  S.level=y;S.view='plan';S.nine=false;S.pin=null;camera(false);render();
}
function nine(show=true){
  S.pin=null;S.nine=show;S.view='solid';S.cut='all';
  S.level=AY;noSelection();camera();render();scrollToDrawing();
}
function turn(n){
  if(S.view==='plan')S.turn=(S.turn+n+4)%4;
  else if(S.view==='solid')S.yaw+=n*Math.PI/2;
  else if(D.views.length)S.photo=(S.photo+n+D.views.length)%D.views.length;
  if(S.view==='plan'){
    const [x,y]=S.pan;S.pan=n>0?[-y,x]:[y,-x];
  }
  syncView();studio.request();
}
function zoom(factor,x=null,y=null){
  const old=S.zoom,target=clamp(old*factor,.56,8);
  const [a,b]=S.pan,{cx,cy}=studio.box();
  if(x===null){x=studio.w*.5;y=studio.h*.5}
  const px=S.view==='photo'?studio.w*.5+a:cx,py=S.view==='photo'?studio.h*.5+b:cy;
  S.pan=[a+(px-x)*(target/old-1),b+(py-y)*(target/old-1)];S.zoom=target;
  syncView();studio.request();
}

const dialog=$('modal');
const template='/place template underneathtime:star_pavilion ~ ~ ~';
function openModal(title,html){
  $('modalTitle').textContent=title;$('modalBody').innerHTML=html;
  if(!dialog.open)dialog.showModal();$('modalBody').scrollTop=0;
}
async function sendCopy(text,button){
  const label=button.textContent;
  try{
    if(!navigator.clipboard)throw Error('clipboard unavailable');
    await navigator.clipboard.writeText(text);button.textContent='已复制';
  }catch{
    const area=$('copyArea');
    if(area){area.select();button.textContent='已选中，请手动复制'}
    else {
      const range=document.createRange();range.selectNodeContents($('command'));
      const selection=getSelection();selection.removeAllRanges();selection.addRange(range);
      button.textContent='请手动复制';
    }
  }
  setTimeout(()=>{button.textContent=label},2600);
}
function listModal(){
  const chosen=visibleItems(),sum=chosen.reduce((s,item)=>s+countFor(item),0);
  const list=['星穹观测台 · '+scopeName()+' · '+chosen.length+' 种 · '+sum+' 个'];
  if($('search').value.trim())list.push('筛选条件  '+$('search').value.trim());
  for(const it of chosen){
    const n=countFor(it);
    list.push('□ '+it.label+' × '+n+(n>=64?'  （'+fmtQty(n)+'）':''));
    if(it.variants.size>1)for(const i of it.variants){
      const amount=countFor(stateCounts[i]);
      if(amount)list.push('    '+MAT[i].how+'  '+amount);
    }
  }
  openModal('备料清单','<p>跟随当前材料范围与搜索条件，按每组 64 个折算。</p>'+
    '<textarea id="copyArea" spellcheck="false" readonly></textarea><div class="row-end"><button class="blue" id="copyList">复制清单</button></div>');
  $('copyArea').value=list.join('\n');$('copyList').onclick=()=>sendCopy($('copyArea').value,$('copyList'));
}
function variantDialog(){
  const it=stock.get(S.filter);if(!it||it.variants.size<2)return;
  const row=(v,i)=>'<button data-variant="'+i+'" aria-pressed="'+(i===S.variant)+'"><span>'+
    escapeText(i===null?'全部放法':v.how)+'</span><b>'+v.layers[S.level]+'</b><b>'+v.count+'</b><b>'+remaining(v)+'</b></button>';
  const guide=it.k.endsWith('_stairs')?'实心箭头表示正放，空心箭头表示倒放，箭头指向楼梯厚端。':
    it.k.endsWith('_slab')?'上半格要贴顶，下半格要贴地。':'圈中的尖角提示末地烛朝上或朝下。';
  openModal(escapeText(it.label)+'的放法','<p>'+guide+'点一行可单独高亮这项放法。</p>'+
    '<div class="variants"><div><span>方块状态</span><span>'+pad(S.level+1)+' 层</span><span>整座</span><span>还需</span></div>'+
    row(it,null)+[...it.variants].map(i=>row(stateCounts[i],i)).join('')+'</div>');
  dialog.querySelector('.variants').onclick=e=>{
    const b=e.target.closest('button');if(!b)return;
    const value=b.dataset.variant;
    S.variant=value==='null'?null:Number(value);dialog.close();
    const picked=highlighted();
    if(S.scope==='left'&&!remaining(picked))S.scope='all';
    if(S.view==='plan'&&!picked.layers[S.level])locate(false);
    if(S.view==='solid'&&S.cut!=='all'&&!picked.layers[S.level])S.cut='all';
    render();
  };
}
function origins(){
  const anchor=D.anchor;
  openModal('坐标参照与换算',
    '<p>方位按未旋转模板计算，向东 X 增加，向南 Z 增加，向上 Y 增加。旋转图纸只改变观看方向。</p>'+
    '<div id="refs" class="pills"><button data-ref="altar">以祭坛为零</button><button data-ref="zero">模板原点</button><button data-ref="world">世界坐标</button></div>'+
    '<form id="coordForm"><div id="world" hidden>'+
      '<label class="anchor-choice">输入所选位置的世界坐标<select id="baseChoice"><option value="zero">模板西北底角</option><option value="altar">时流祭坛</option></select></label>'+
      '<div class="number-row">'+['X','Y','Z'].map((a,i)=>'<label>'+a+'<input type="number" id="origin'+i+'" step="1"></label>').join('')+'</div></div>'+
    '<p class="subtle" id="refMessage"></p><div id="refTable"></div>'+
    '<div class="row-end"><button class="blue" type="submit" id="apply">使用这组坐标</button></div></form>');
  let mode=storage.ref,origin=storage.origin.slice(),base='zero';
  const inputs=range(3).map(i=>$('origin'+i));
  const update=()=>{
    pills('ref',mode);
    $('world').hidden=mode!=='world';
    const vals=inputs.map(el=>el.valueAsNumber);
    const valid=vals.every(k=>Number.isInteger(k)&&Math.abs(k)<=30000000);
    if(valid)origin=vals.map((k,i)=>k-(base==='altar'?anchor[i]:0));
    $('apply').disabled=mode==='world'&&!valid;
    const table=$('refTable');
    if($('apply').disabled){$('refMessage').textContent='请填写有效的整数方块坐标。';table.innerHTML='';return}
    const display=p=>p.map((k,i)=>mode==='zero'?k:mode==='altar'?k-anchor[i]:k+origin[i]);
    const y0=display([0,0,0])[1],y1=y0+H-1;
    $('refMessage').textContent=mode==='zero'?'模板原点是最西北、最底层的角格，正好对应未旋转放置命令的起点。':mode==='altar'?
      '祭坛为 (0, 0, 0)。例如北基座是 (0, 0, −2)，入口位于南侧。':
      (y0< -64||y1>319?'高度超出原版主世界常见范围，请另选高度。':'按未旋转结构换算。若有镜像或游戏内旋转，请先恢复默认朝向。');
    table.innerHTML=[['模板西北底角',[0,0,0]],['时流祭坛',anchor],['模板东南顶角',D.size.map(k=>k-1)]].map(([name,pos])=>
      '<div><span>'+name+'</span><b>'+display(pos).join(' , ')+'</b></div>').join('');
  };
  const preset=()=>{inputs.forEach((el,i)=>el.value=origin[i]+(base==='altar'?anchor[i]:0));update()};
  $('refs').onclick=e=>{const b=e.target.closest('[data-ref]');if(b){mode=b.dataset.ref;update()}};
  $('baseChoice').onchange=e=>{base=e.target.value;preset()};
  inputs.forEach(el=>el.oninput=update);
  $('coordForm').onsubmit=e=>{
    e.preventDefault();if($('apply').disabled)return;
    storage.ref=mode;storage.origin=origin;save();render();dialog.close();
    notify('现以'+cname()+'为坐标参照');
  };
  preset();
}
function progressDialog(){
  const ylist=[...done].sort((a,b)=>a-b);
  const already=ylist.reduce((n,y)=>n+qtyAt(y),0);
  openModal('建造进度','<p>共 '+fmt(total)+' 份材料，已标记楼层用去 '+fmt(already)+' 份。可以逐层标记或撤销。工具不读取游戏存档。</p>'+
    '<div id="progressGrid">'+range(H).map(i=>'<button data-toggle="'+i+'" aria-pressed="'+done.has(i)+'">'+pad(i+1)+'</button>').join('')+'</div>'+
    '<p class="subtle">'+(persistent?'进度和坐标只保存在当前浏览器的本地存储中。移动本文件、更换浏览器或清空浏览数据后，标记可能失效。':'此浏览器不允许本地存储。标记在关闭页面后会消失。')+'</p>'+
    '<div class="row-end"><button id="clearMarks" '+(done.size?'':'disabled')+'>清空标记</button><button id="toNext" class="blue" '+(done.size===H?'disabled':'')+'>前往首个未建层</button></div>');
  $('progressGrid').onclick=e=>{const b=e.target.closest('button');if(b){mark(+b.dataset.toggle);progressDialog()}};
  $('clearMarks').onclick=e=>{
    if(e.target.dataset.yes!=='true'){e.target.dataset.yes='true';e.target.textContent='确认清空？';return}
    done.clear();save();render();progressDialog();
  };
  $('toNext').onclick=()=>{
    const y=range(H).find(k=>!done.has(k));if(y===undefined)return;
    dialog.close();noSelection();S.scope='layer';S.panel='stock';S.view='plan';S.nine=false;
    camera();setLevel(y);scrollToDrawing();
  };
}
function help(){
  openModal('搭建须知',
    '<section class="callout"><h3>观测台是一座可选的外观模板</h3><p>仪式结构只需 <b>1 座时流祭坛 ＋ 4 座时砂基座</b>。四座基座同高，东西南北各距祭坛两格，祭坛正上方整列留空。建筑用料不影响仪式。实际举行仪式仍要满足观测、供物和时间条件。</p>'+
    '<button id="seeNine" class="blue">查看祭坛与天球位置</button></section>'+
    '<h3>从西北底角开始</h3><p>预留东西 '+W+' 格、南北 '+L+' 格、高 '+H+' 格的空地。正门向南。用「坐标」输入西北底角或祭坛的世界坐标，再打开「分层蓝图」。从第 01 层向上搭建，点柱条换层，柱高表示该层方块数量。悬空处可用临时垫块，完工后拆掉。</p>'+
    '<p>点材料高亮所在楼层和具体位置。「还需」扣除已标记楼层，不扣背包库存。全景下点方块可去对应楼层，蓝图中点一格查坐标与放法，点空格查看留空位置。</p>'+
    '<h3>怎样读图</h3><dl>'+
    '<dt>↑ ／ ⇧</dt><dd>楼梯箭头指向厚端，实心为正放，空心为倒放。图纸转向时箭头也会转。</dd>'+
    '<dt>上 ／ 下</dt><dd>台阶贴顶或贴地。末地烛用圆圈里的尖角标记朝上或朝下。</dd>'+
    '<dt>✦</dt><dd>金底星形为星砂嵌板。蓝色空心格中的星表示祭坛上方的位置，必须留空。</dd>'+
    '<dt>暗斜线</dt><dd>本层不用放方块，斜线对应下一格高度的支撑参照，可在左上角关闭。</dd>'+
    '<dt>淡蓝轴线</dt><dd>两条线交于祭坛中心。切换数字坐标参照点不会移动这两条线。</dd></dl>'+
    '<h3>关于装饰天球</h3><p>再放 4 块星砂嵌板可点亮金色天球。南北嵌板比祭坛低一格，东西高五格。垫块材料可自选。请靠近祭坛，保证周边区块已加载，粒子效果高于「最少」。</p>'+
    '<h3>在空白测试区放置整座模板</h3>'+
    '<p class="warning">先备份存档。模板会覆盖它占用的格子，避开已有建筑、容器与玩家。图纸中未放置方块的格子不会自动清空，祭坛上方仍需自行检查。</p>'+
    '<p>创意模式下有权限时，可用结构方块的加载模式指定 <code>underneathtime:star_pavilion</code>。也可在有权限的空白测试区执行以下命令，当前位置为模板西北底角，结构沿 +X、+Y、+Z 生成。</p>'+
    '<div class="cmd"><code id="command">'+template+'</code><button id="copyCmd">复制</button></div>'+
    '<h3>视角与快捷键</h3><p>拖动立体沙盘旋转。按住 Shift 拖动、右键拖动或用双指平移。蓝图与实景可直接拖动。滚轮或双指捏合缩放。点指南针恢复北向。</p>'+
    '<p>方向键 ↑ ↓ 换层，← → 转向，＋ − 缩放，0 复位。数字 1、2、3 切换立体、蓝图和实景。F 展开图纸，Esc 收起，斜杠搜索用料。</p>'+
    '<p class="subtle">示意图按模板坐标绘制。材质、明暗与花叶均作简化，游戏会按相邻方块调整部分楼梯转角。天球的动态效果请以游戏为准。</p>');
  $('seeNine').onclick=()=>{dialog.close();S.panel='points';nine()};
  $('copyCmd').onclick=()=>sendCopy(template,$('copyCmd'));
}
$('modal').addEventListener('click',e=>{if(e.target===dialog){
  const b=dialog.getBoundingClientRect();
  if(e.clientX<b.left||e.clientX>b.right||e.clientY<b.top||e.clientY>b.bottom)dialog.close();
}});
$('closeModal').onclick=()=>dialog.close();
$('helpBtn').onclick=help;$('originBtn').onclick=$('refPoint').onclick=origins;
$('listBtn').onclick=listModal;$('undo').onclick=progressDialog;

function rotateNorth(){
  S.yaw=0;S.turn=0;S.pan=[0,0];studio.request();notify('已恢复北上南下');
}
function focus(force){
  const f=typeof force==='boolean'?force:!document.body.classList.contains('focus');
  document.body.classList.toggle('focus',f);pressed('focus',f);
  $('focus').title=f?'退出展开图纸 (Esc)':'展开图纸 (F)';
  studio.request();
}
function showHot(cell,x,y){
  const el=$('hot');
  if(!cell){el.hidden=true;return}
  const m=MAT[cell[3]],name=m?m.label:between(...cell)?'向上留空':'空位';
  const sub=m&&m.how?' · '+m.how:'';
  el.innerHTML='<b>'+escapeText(name+sub)+'</b><span>'+cname()+' · '+xyz(cell)+'</span>';
  el.hidden=false;
  el.style.left=clamp(x+13,5,studio.w-el.offsetWidth-5)+'px';
  el.style.top=clamp(y-el.offsetHeight-12,4,studio.h-el.offsetHeight-5)+'px';
}
function chooseCell(b){
  if(!b){S.pin=null;render();return}
  if(S.pin&&S.pin[0]===b[0]&&S.pin[1]===b[1]&&S.pin[2]===b[2]){S.pin=null;render();return}
  S.pin=b;S.level=b[1];S.only=false;S.filter=null;S.variant=null;
  render();
}
$('map').addEventListener('contextmenu',e=>e.preventDefault());
$('map').addEventListener('wheel',e=>{
  e.preventDefault();$('hot').hidden=true;
  const b=$('map').getBoundingClientRect(),n=e.deltaY*(e.deltaMode===1?16:1);
  zoom(Math.exp(-clamp(n,-180,180)*.0018),e.clientX-b.left,e.clientY-b.top);
},{passive:false});
const pointers=new Map();
let moved=false,mate=false,drag=null;
function pointer(e){
  const b=$('map').getBoundingClientRect();
  return [e.clientX-b.left,e.clientY-b.top];
}
function pair(){
  const [[x,y],[u,v]]=[...pointers.values()];
  return {x:(x+u)*.5,y:(y+v)*.5,d:Math.max(2,Math.hypot(x-u,y-v))};
}
$('map').onpointerdown=e=>{
  $('hot').hidden=true;
  if(!pointers.size){
    moved=false;mate=false;
    drag={start:pointer(e),pan:e.button!==0||e.shiftKey||S.view!=='solid'};
  }
  pointers.set(e.pointerId,pointer(e));$('map').setPointerCapture(e.pointerId);
  if(pointers.size>=2){mate=true;moved=true}
  $('map').classList.add('dragging');
};
$('map').onpointermove=e=>{
  const p=pointer(e);
  if(!pointers.has(e.pointerId)){
    if(!pointers.size&&e.pointerType==='mouse')showHot(studio.hit(...p),...p);
    return;
  }
  const a=pointers.get(e.pointerId),two=pointers.size===2,before=two?pair():null;
  pointers.set(e.pointerId,p);
  if(two){
    const now=pair();zoom(now.d/before.d,before.x,before.y);
    S.pan[0]+=now.x-before.x;S.pan[1]+=now.y-before.y;
    studio.request();return;
  }
  if(mate)return;
  if(!moved&&Math.hypot(p[0]-drag.start[0],p[1]-drag.start[1])<3)return;
  const dx=p[0]-a[0],dy=p[1]-a[1];moved=true;
  if(drag.pan||e.shiftKey){S.pan[0]+=dx;S.pan[1]+=dy}
  else {S.yaw-=dx*.008;S.pitch=clamp(S.pitch+dy*.006,.12,1.47)}
  studio.request();
};
function stop(e){
  if(!pointers.has(e.pointerId))return;
  pointers.delete(e.pointerId);
  if(!pointers.size){
    $('map').classList.remove('dragging');
    if(!moved&&!mate&&e.type==='pointerup'&&e.button===0&&S.view!=='photo')chooseCell(studio.hit(...pointer(e)));
    drag=null;
  }
}
$('map').onpointerup=$('map').onpointercancel=$('map').onlostpointercapture=stop;
$('map').onpointerleave=()=>{$('hot').hidden=true};
$('compass').onclick=rotateNorth;
$('left').onclick=()=>turn(-1);$('right').onclick=()=>turn(1);
$('in').onclick=()=>zoom(1.28);$('out').onclick=()=>zoom(1/1.28);
$('scale').onclick=()=>camera(false);$('reset').onclick=()=>camera();$('focus').onclick=()=>focus();
$('prev').onclick=()=>setLevel(S.level-1);$('next').onclick=()=>setLevel(S.level+1);
$('layerJump').onclick=()=>orient('plan');$('mark').onclick=()=>mark(S.level);
$('levels').onclick=e=>{const b=e.target.closest('[data-floor]');if(b)setLevel(+b.dataset.floor)};
$('trace').onclick=()=>{S.trace=!S.trace;syncView();studio.request()};
$('orb').onclick=()=>{S.orbit=!S.orbit;syncView();studio.request()};
$('axes').onclick=()=>{S.axes=!S.axes;syncView();studio.request()};
$('search').oninput=()=>updateRows(true);
$('stockRows').onclick=e=>{
  const b=e.target.closest('[data-item]');if(b)setMaterial(b.dataset.item);
  else if(e.target.id==='clearQuery'){$('search').value='';updateRows(true);$('search').focus()}
};
$('locations').onclick=e=>{const b=e.target.closest('[data-target]');if(b)showTarget(important[+b.dataset.target])};
$('justNine').onclick=()=>nine(!S.nine);$('toHouse').onclick=()=>nine(false);
$('quickFive').onclick=()=>{S.panel='points';nine(true)};
$('stage').addEventListener('click',e=>{
  const b=e.target.closest('[data-act]');if(!b)return;
  switch(b.dataset.act){
    case 'dismiss':noSelection();render();break;
    case 'only':S.only=!S.only;render();break;
    case 'seek':locate();break;
    case 'variants':variantDialog();break;
    case 'toPlan':showTarget(S.pin);break;
    case 'pick':setMaterial(MAT[S.pin[3]].id);break;
  }
});
for(const b of all('button[data-cut]'))b.onclick=()=>{
  S.cut=b.dataset.cut;S.pin=null;S.pan=[0,0];S.zoom=1;
  if(S.scope!=='left')S.scope=S.cut==='all'?'all':'layer';render(true);
};
for(const b of all('button[data-view]'))b.onclick=()=>{
  const v=b.dataset.view;
  if(v!==S.view&&S.scope!=='left'&&!S.filter)S.scope=v==='plan'?'layer':'all';
  orient(v);
};
for(const b of all('button[data-panel]'))b.onclick=()=>{
  const panel=b.dataset.panel;
  if(S.panel===panel)return;
  S.panel=panel;
  if(panel==='points'){noSelection();$('points').scrollTop=0;nine(true)}
  else if(S.nine)nine(false);else render();
};
for(const b of all('button[data-scope]'))b.onclick=()=>{
  S.scope=b.dataset.scope;syncView();updateRows(true);
};
const actual=document.querySelector('button[data-view="photo"]');
if(!D.views.length)actual.hidden=true;
$('photoTools').innerHTML=D.views.map((img,i)=>'<button data-photo="'+i+'">'+escapeText(img.title)+'</button>').join('');
$('photoTools').onclick=e=>{const b=e.target.closest('[data-photo]');if(b){S.photo=+b.dataset.photo;camera()}};
window.addEventListener('keydown',e=>{
  if(e.ctrlKey||e.metaKey||e.altKey||dialog.open)return;
  if(e.target.matches('input,textarea,select,[contenteditable]')){
    if(e.key==='Escape')e.target.blur();return;
  }
  switch(e.key.toLowerCase()){
    case 'arrowleft':turn(-1);break;case 'arrowright':turn(1);break;
    case 'arrowup':setLevel(S.level+1);break;case 'arrowdown':setLevel(S.level-1);break;
    case '+':case '=':zoom(1.28);break;case '-':zoom(1/1.28);break;
    case '0':camera();break;case '1':orient('solid');break;
    case '2':orient('plan');break;case '3':orient('photo');break;
    case 'f':focus();break;
    case 'escape':
      if(document.body.classList.contains('focus'))focus(false);
      else if(S.pin||S.filter){noSelection();render()}
      else if(S.nine)nine(false);
      break;
    case '/':
      focus(false);S.panel='stock';if(S.nine)nine(false);else render();
      $('search').focus();$('search').select();break;
    default:return;
  }
  e.preventDefault();
});
makeLevels();render();

