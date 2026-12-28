// A user-selected recipe graph is expanded in topological order. Shared demand is
// accumulated before batch rounding. Recipe outputs never silently cancel seeds.
let undoPlan=null;
function lineInfo(s){
 const i=s.ref;
 if(s.kind==='r'){
   const r=R[i]; return {k:r.out,mat:r.mat,product:r.n,href:route(r),txt:label(r),r};
 }
 if(s.kind==='f'){
   const m=F[i],mat={};
   for(const j of s.parts){const k=m.cells[j][3];mat[k]=(mat[k]||0)+1}
   return {k:i,href:'#frames/'+i,mat,product:1,txt:s.parts.length===m.cells.length?'整座结构':'余下结构 '+s.parts.length+' 件'};
 }
 return {k:i,href:'#item/'+i,mat:{[i]:1},product:1,txt:'直接备料'};
}
function sane(n){
 if(!Number.isSafeInteger(n)||n<0)throw new Error('数量超过精确计算范围，请减少批数或分开备料。');
 return n;
}
function ingredients(dst,src,runs){
 for(const [k,n] of entries(src))dst[k]=sane((dst[k]||0)+n*runs);
}
function calculate(lines=memo.lines,select=memo.expand){
 let mb=0,fe=0,ticks=0,life=0,cheaper=0,risks=0;
 const raw={},steps=[],leaf={},empty=new Set();
 function spend(r,n){
   if(r.t==='mill'){
     mb=sane(mb+r.mb*n);fe=sane(fe+r.fe*n);ticks=sane(ticks+r.ticks*n);
     if(r.station==='paradox_furnace')risks+=n;
   }else if(r.t==='rite'){
     life=sane(life+r.life*n);cheaper=sane(cheaper+Math.floor(r.life*3/4)*n);
   }else r.empty.forEach(k=>empty.add(k));
 }
 for(const s of lines){
   const {mat,r}=lineInfo(s);
   ingredients(raw,mat,s.runs);
   if(r)spend(r,s.runs);
 }
 const order=[],open=new Set(),finished=new Set();
 function visit(k){
   if(open.has(k))throw new Error('材料会循环依赖「'+nm(k)+'」。请保留一项直接备料。');
   if(finished.has(k))return;
   open.add(k);
   if(has(select,k)){
     const r=R[select[k]];
     if(!r||r.out!==k||r.station==='paradox_furnace')throw new Error('此工艺无法用于确定性拆分。');
     for(const sub of keys(r.mat))visit(sub);
   }
   open.delete(k);finished.add(k);order.push(k);
 }
 for(const k of keys(raw))visit(k);
 const req={...raw};
 for(const k of order.reverse()){
   const need=req[k];
   if(has(select,k)){
     const r=R[select[k]],batches=Math.ceil(need/r.n);
     spend(r,batches);ingredients(req,r.mat,batches);
     steps.push({k,r,batches,need,left:sane(batches*r.n)-need});
   }else leaf[k]=need;
 }
 return {raw,steps:steps.reverse(),leaf,mb,fe,ticks,life,cheaper,risks,empty:[...empty]};
}
function commitPlan(lines,expand=memo.expand,refresh=true){
 let calc;
 try{calc=calculate(lines,expand)}catch(e){toast(e.message);return false}
 undoPlan={lines:memo.lines,expand:memo.expand,checked:{...memo.checked}};
 memo.lines=lines;
 memo.expand=Object.fromEntries(calc.steps.map(({k,r})=>[k,r.idx]));
 for(const k of keys(memo.checked))if(calc.leaf[k]!==memo.checked[k])delete memo.checked[k];
 keep(); if(refresh)showPlan();return true;
}
function addLine(s){
 const list=memo.lines.map(l=>({...l}));
 const same=list.find(v=>v.kind===s.kind&&v.ref===s.ref&&String(v.parts)===String(s.parts));
 if(same){
    if(same.runs+s.runs>99999){toast('同一项最多 99,999 批，已保留原数量。');return}
    same.runs+=s.runs;
 }else list.push(s);
 if(commitPlan(list,memo.expand,false))toast('已加入备料单 · '+nm(lineInfo(s).k)+' × '+cnum(s.runs*lineInfo(s).product));
}
function fillSample(i){
 const a=i===0?['astrolabe','time_altar','pedestal']:['space_producer_0','sundial','time_pulverizer','alloy_press','conduit'];
 const lines=a.map(k=>({kind:'r',ref:byOut[k].find(r=>r.t==='craft').idx,runs:1}));
 commitPlan(lines,{});
}
function planChoices(k,current){
 const routes=(byOut[k]||[]).filter(r=>!has(r.mat,k)&&r.station!=='paradox_furnace');
 if(!routes.length)return '';
 return `<select class="chooser" data-pick="${k}" aria-label="${nm(k)}的备料方式"><option value="">直接备料</option>${routes.map(r=>{
   const diff=routes.some(x=>x!==r&&label(x)===label(r));
   return `<option value="${r.idx}" ${current===r.idx?'selected':''}>${label(r)}${diff?' · '+nm(keys(r.mat)[0]):''} × ${r.n}</option>`;
 }).join('')}</select>`;
}
function planEntry(s,index){
 const q=lineInfo(s);
 return `<div class="planline">
 <a class="result" href="${q.href}">${icon(q.k,30)}<span><b>${nm(q.k)} × ${cnum(q.product*s.runs)}</b><small>${q.txt}</small></span></a>
 <div class="counter">
 ${ubtn('−','lineDec',`data-n="${index}" aria-label="减少${nm(q.k)}" ${s.runs===1?'disabled':''}`,'')}
 <input type="number" min="1" max="99999" inputmode="numeric" aria-label="${nm(q.k)}数量" data-line="${index}" value="${s.runs}">
 ${ubtn('＋','lineInc',`data-n="${index}" aria-label="增加${nm(q.k)}"`,'')}<span>${s.kind==='r'?'批':s.kind==='f'?'座':'件'}</span>
 </div>
 ${ubtn(symbol('remove',18),'removeLine',`data-n="${index}" aria-label="移除${nm(q.k)}"`,'mini')}</div>`;
}
function changes(s,n){return memo.lines.map((line,i)=>i===s?{...line,runs:limit(n,1,99999)}:line)}
function expanded(s){
 const {k,r,batches,need,left}=s;
 return `<div class="substep"><a href="${route(r)}" class="result">${icon(k,28)}
 <span><b>${nm(k)} × ${cnum(need)}</b><small>${cnum(batches)} 批 · ${left?'余 '+cnum(left)+' 件':'刚好用完'}</small></span></a>${planChoices(k,r.idx)}</div>`;
}
function leafRow([k,n]){
 const checked=memo.checked[k]===n;
 return `<div class="leaf ${checked?'done':''}">
 <input type="checkbox" data-have="${k}" aria-label="备齐${nm(k)}" ${checked?'checked':''}>
 <a href="#item/${k}" class="billrow">${icon(k,25)}<span>${nm(k)}</span><b>× ${cnum(n)}</b></a>${planChoices(k)}
 </div>`;
}
function planPage(){
 const lines=memo.lines;
 const undo=undoPlan?ubtn(symbol('undo',16)+' 撤销','undo'):'';
 const start=crumb('备料单')+`<div class="title withseal"><i aria-hidden="true" class="folio train"></i><div><h1>工坊备料单</h1><p>合并相同材料，逐步拆到你想准备的层级。</p></div><div class="flex">${undo}${lines.length?ubtn('清空','emptyPlan'):''}</div></div>`;
 if(!lines.length)return start+`<div class="paper starter"><div>${icon('liber',70)}<h2>从一套小工程开始</h2><p>在任一配方或装配蓝图点「加入备料单」，也可以载入下方示例。</p></div>
 <div class="examples"><button data-act="example" data-n="0">${icon('astrolabe',44)}<b>观星套件</b><small>星盘、时流祭坛、四座基座</small></button>
 <button data-act="example" data-n="1">${icon('alloy_press',44)}<b>双路供能</b><small>燃机、日冕、磨粉机、辊压机和导管</small></button></div></div>`;
 const c=calculate(),all=entries(c.leaf),done=all.filter(([k,n])=>memo.checked[k]===n).length;
 const money=`<div class="metrics large">
 ${c.mb?displayMoney('fluid',c.mb,'mB','时间流体'):''}
 ${c.fe?displayMoney('fe',c.fe,'FE','空间能'):''}
 ${c.ticks?displayMoney('time',c.ticks/20,'秒','加工时间合计'):''}
 ${c.life?displayMoney('time',memo.tuned?c.cheaper:c.life,'秒','仪式生命消耗'):''}</div>`;
 return start+`<div class="paper list">${lines.map(planEntry).join('')}</div>
 ${c.life||c.fe||c.ticks||c.mb?money:''}
 ${c.life?'<label class="tuneflag"><input id="alltuned" type="checkbox" '+(memo.tuned?'checked':'')+'> 每次仪式前均切到对应同调，另留 1 秒</label>':''}
 ${c.risks?violet('有 '+c.risks+' 批悖论熔炉试制，每批有 20% 概率失败。本单按尝试次数备料，不保证产量。'):''}
 ${c.empty.length?violet('先取空以下容器的储时，再放入合成格。'+c.empty.map(nm).join('、')+'。'):''}
 ${titleRow('采购与采集',`<small id="checkcount">备齐 ${done} / ${all.length} 项</small>`)}
 <div class="flex">${ubtn('展开工作台原料','expandCraft')}${c.steps.length?ubtn('收起全部拆分','collapse'):''}${ubtn(symbol('copy',16)+'复制清单','copyPlan','','btn primary')}</div>
 <p>逐项选择制作方式。展开会合并各处需求后按整批取整。需要自用种料或可能失败的工艺只能单独加入。</p>
 <div class="paper list leaves">${all.map(leafRow).join('')}</div>
 ${c.steps.length?titleRow('中间件制作顺序')+'<div class="paper list">'+c.steps.map(expanded).join('')+'</div>':''}
 <div class="notebox"><p>只计消耗的材料。机器、祭坛和燃料要另备，蓝图则已含控制器。各目标按独立订单核算，已列成品不会自动抵消其他订单的原料。加工时长按 20 刻 / 秒相加，未计收集与搬运。</p>
 <p>${hasStorage?'本页勾选会保存在当前浏览器。数量变化后需要重新核对。':'当前浏览器禁用了本地存储，关闭前请复制清单。'}</p></div>
 <textarea id="copyout" readonly hidden aria-label="可手动复制的备料单"></textarea>`;
}
function showPlan(){ $('#article').innerHTML=planPage() }
function changePick(k,value){
 const plan={...memo.expand};
 if(value==='')delete plan[k];else plan[k]=Number(value);
 if(!commitPlan(memo.lines,plan))showPlan();
}
function changeHave(el){
 const c=calculate(),k=el.dataset.have;
 if(el.checked)memo.checked[k]=c.leaf[k];else delete memo.checked[k];
 el.closest('.leaf').classList.toggle('done',el.checked);
 $('#checkcount').textContent='备齐 '+entries(c.leaf).filter(([a,n])=>memo.checked[a]===n).length+' / '+keys(c.leaf).length+' 项';
 keep();
}
function autoCraft(){
 const select={...memo.expand};
 for(let i=0;i<allKeys.length;i++){
   const c=calculate(memo.lines,select);
   let did=false;
   for(const k of keys(c.leaf)){
     const r=byOut[k]?.find(x=>x.t==='craft'&&!has(x.mat,k));
     if(!r)continue;
     try{calculate(memo.lines,{...select,[k]:r.idx}); select[k]=r.idx;did=true}catch{}
   }
   if(!did)break;
 }
 if(keys(select).length===keys(memo.expand).length){toast('没有可继续展开的工作台配方。');return}
 commitPlan(memo.lines,select);
}
function planText(){
 const c=calculate(),text=['第十三刻 · 工坊备料单',''];
 for(const s of memo.lines){
   const q=lineInfo(s);
   text.push(nm(q.k)+' × '+q.product*s.runs+'　'+q.txt+(q.r?' '+s.runs+' 批':''));
 }
 text.push('','采购与采集');
 for(const [k,n] of entries(c.leaf))text.push((memo.checked[k]===n?'☑ ':'□ ')+nm(k)+' × '+n);
 if(c.steps.length)text.push('','中间件制作顺序');
 for(const s of c.steps)text.push(label(s.r)+'　'+s.batches+' 批 '+nm(s.k)+'，余 '+s.left);
 if(c.fe||c.mb)text.push('','加工消耗 '+c.mb+' mB，'+c.fe+' FE。累计 '+duration(c.ticks/20)+'。');
 if(c.life)text.push('仪式消耗 '+(memo.tuned?c.cheaper:c.life)+' 秒'+(memo.tuned?'（已同调）':'')+'，另留 1 秒。');
 if(c.empty.length)text.push('先取空储时　'+c.empty.map(nm).join('、'));
 if(c.risks)text.push('含 '+c.risks+' 批悖论试制，每批失败概率为 20%。');
 text.push('设备、燃料和运输另备。每项独立计算。');
 return text.join('\n');
}
async function copyPlan(){
 const s=planText();
 try{await navigator.clipboard.writeText(s);toast('已复制备料单。')}
 catch{
   const node=$('#copyout');if(!node)return;
   node.value=s;node.hidden=false;node.focus();node.select();
   toast('浏览器限制剪贴板，已选中文字，可手动复制。');
 }
}
function handlePlan(a,n){
 if(a==='example')fillSample(n);
 if(a==='emptyPlan')commitPlan([],{});
 if(a==='undo'&&undoPlan){
   memo.lines=undoPlan.lines;memo.expand=undoPlan.expand;memo.checked=undoPlan.checked;undoPlan=null;keep();showPlan();
 }
 if(a==='lineDec'||a==='lineInc')commitPlan(changes(n,memo.lines[n].runs+(a==='lineInc'?1:-1)));
 if(a==='removeLine')commitPlan(memo.lines.filter((_,i)=>i!==n));
 if(a==='expandCraft')autoCraft();
 if(a==='collapse')commitPlan(memo.lines,{});
 if(a==='copyPlan')void copyPlan();
}
