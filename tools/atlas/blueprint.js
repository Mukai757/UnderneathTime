let bpKey='spindle',bpY=-1,bpRot=0,bpMode='all',starIndex=0;
const frameNotes={
 spindle:'底板中心用黄铜机壳，上方放时轴耦合器。四角先立一层机壳，顶上各加一块裂隙玻璃。中央留出操作空间。',
 rift_miner:'先铺 5 × 5 底板。四角各立两块机壳，以玻璃封顶。正中心 Y +2 放哭泣的黑曜石，与玻璃同高。留好第一枚虚空晶。',
 distiller:'四角从 Y 0 开始各叠三层黄铜机壳，最顶换裂隙玻璃。在同高的中心放报时钟，正下方两格可留空。',
 clock_tower:'底板之上，四角放玻璃，四边中点放机壳。星辉时钟座在正中，顶上直接叠报时钟。周围布置待加速的设备。'
};
function layerTitle(y){return y===-1?'底板':y===0?'控制层':'Y '+sign(y)}
function gridContent(){
 const k=bpKey,m=F[k], w=2*m.r+1;
 const built=memo.built[k]||[], marked=new Set(built);
 const parts=keys(m.mat), indices=m.cells.flatMap((c,i)=>c[1]===bpY?[i]:[]);
 const done=indices.filter(i=>marked.has(i)).length;
 const tags=Object.fromEntries(parts.map((p,i)=>[p,String.fromCharCode(65+i)]));
 const elements=indices.map(i=>m.cells[i][3]);
 let plane='';
 for(let z=-m.r;z<=m.r;z++)for(let x=-m.r;x<=m.r;x++){
   const i=indices.find(j=>m.cells[j][0]===x&&m.cells[j][2]===z);
   if(i===undefined){plane+='<div class="gridblank"><i></i></div>';continue}
   const p=m.cells[i][3], checked=marked.has(i),msg=nm(p)+' · X '+sign(x)+' / Y '+sign(bpY)+' / Z '+sign(z);
   plane+=`<button class="fieldblock ${checked?'marked':''}" data-act="cell" data-n="${i}" aria-pressed="${checked}" aria-label="${msg}" data-hover="${msg}">${icon(p,32)}<small>${tags[p]}</small>${checked?symbol('check',17):''}</button>`;
 }
 const guide=keys(m.mat).map(p=>{
   const count=elements.filter(a=>a===p).length;
   return count?`<a class="keyitem" href="#item/${p}"><b>${tags[p]}</b>${icon(p,21)} ${nm(p)} × ${count}</a>`:'';
 }).join('');
 return `<div class="layerhead"><b>${layerTitle(bpY)} · 俯视</b><span>${done} / ${indices.length} 已放</span></div>
 <div class="compass"><span class="north">北　−Z</span><span class="west">西</span>
 <div class="floor" style="--w:${w}">${plane}</div>
 <span class="east">东</span><span class="south">南　+Z</span></div>
 <div class="legend">${guide}</div>
 <div class="row end"><small>点格标记放置</small>${ubtn(done===indices.length?'撤销本层':'整层勾选','layerDone','','textbtn')}</div>`;
}
function modelContent(){
 const k=bpKey, built=memo.built[k]||[];
 return `<div class="modelwrap sky"><div class="scenehead"><span>${['东南','东北','西北','西南'][bpRot]}视角</span>${ubtn(symbol('rotate',15)+' 转向','rotate','','btn subtle')}</div>
 <div class="isoview ${bpMode==='split'?'split':''}">${ornament()}${scene(k,{rot:bpRot,yOnly:bpMode==='single'?bpY:null,separate:bpMode==='split',built})}</div>
 <div class="seg">${entries({all:'整体',split:'分层',single:'仅本层'}).map(([v,t])=>ubtn(t,'view',`data-key="${v}" aria-pressed="${bpMode===v}"`,'')).join('')}</div></div>`;
}
function frameParts(){
 const k=bpKey,m=F[k],built=memo.built[k]||[];
 const placed=built.length, left=m.cells.length-placed;
 return `<div class="frameparts">
 ${entries(m.mat).map(([p,n])=>{
   const c=built.filter(i=>m.cells[i][3]===p).length;
   return `<a href="#item/${p}" class="part ${c===n?'done':''}">${icon(p,28)}<span>${nm(p)}</span><b>${c} / ${n}</b></a>`;
 }).join('')}</div>
 <div class="progressrow"><progress max="${m.cells.length}" value="${placed}" aria-label="装配进度"></progress><small>${placed} / ${m.cells.length} 已标记</small></div>
 <div class="flex">${ubtn(symbol('plus',16)+'整座备料','frameAll','','btn primary')}
 ${placed>0&&left>0?ubtn('只备余下 '+left+' 件','frameLeft'):''}
 ${placed>0?ubtn('清除标记','clearFrame','','textbtn'):''}</div>`;
}
function blueprintPage(k){
 if(!has(F,k))k='spindle';
 currentItem=k;bpKey=k;
 const m=F[k],n=m.r*2+1;
 const layers=Array.from({length:m.h+2},(_,i)=>i-1);
 const base=`<a class="btn" href="#item/${k}">控制器配方 ${symbol('right',14)}</a>`;
 return crumb('装配蓝图')+`<div class="framechoices">${frames.map(p=>`<a href="#frames/${p}" class="${p===k?'on':''}">${icon(p,27)}<b>${nm(p)}</b></a>`).join('')}</div>
 <div class="title"><div><h1>${nm(k)}</h1><p>${n} × ${n} 底板　·　${layers.length} 层　·　含控制器共 ${m.cells.length} 块</p></div>${base}</div>
 <div class="paper blueprint">
 <div class="layerbar"><b>从下往上</b><div class="flex">${layers.map(y=>ubtn(layerTitle(y),'layer',`data-n="${y}" aria-pressed="${bpY===y}"`,'')).join('')}</div></div>
 <div class="duo"><div id="view3d">${modelContent()}</div><div id="plane">${gridContent()}</div></div>
 <p class="caption">控制器为原点，东为 +X，南为 +Z。转向仅影响立体图，俯视图始终上北。空白格可留空。</p>
 </div>
 <p class="lead">${frameNotes[k]} 完工后在控制器面板按「检查」确认缺块。</p>
 ${titleRow('整座材料','<small>已放 / 总数</small>')}
 <div id="parts">${frameParts()}</div>
 ${k==='clock_tower'?titleRow('领域运行')+`<div class="sidebarbox"><h3>每秒 720 mB 与 2,400 FE</h3>
 <p>作用范围约 8 格。加速可令附近本体加工机每刻推进 3 刻进度，集时器产量翻倍，也会让农作物生长。时停能减慢普通敌怪，试炼首领不受影响。庇护可为附近玩家提供抗性。</p>
 ${shortLinks(['conduit','hour_producer','space_producer_2'])}</div>`:titleRow('在此制作')+cards(byStation[k]||[])}`;
}
function redrawFrame(focus){
 hideHover();
 for(const el of $$('[data-act=layer]'))el.setAttribute('aria-pressed',Number(el.dataset.n)===bpY);
 $('#view3d').innerHTML=modelContent();$('#plane').innerHTML=gridContent();$('#parts').innerHTML=frameParts();
 if(focus)$(focus)?.focus({preventScroll:true});
}
function changeFrame(action,n,key){
 let values=new Set(memo.built[bpKey]||[]),focus='';
 if(action==='layer'){bpY=n;bpMode='single'}
 if(action==='rotate'){bpRot=(bpRot+1)%4;focus='[data-act=rotate]'}
 if(action==='view'){bpMode=key;focus='[data-act=view][data-key="'+key+'"]'}
 if(action==='cell'){
   values.has(n)?values.delete(n):values.add(n);
   focus='[data-act=cell][data-n="'+n+'"]';
 }
 if(action==='layerDone'){
   const group=F[bpKey].cells.flatMap((c,i)=>c[1]===bpY?[i]:[]);
   const full=group.every(i=>values.has(i));
   for(const i of group)full?values.delete(i):values.add(i);
   focus='[data-act=layerDone]';
 }
 if(action==='clearFrame')values.clear();
 memo.built[bpKey]=[...values];keep();redrawFrame(focus);
}
function controls(){
 const t=TARGET[starIndex],good=t.every((n,i)=>n===memo.dials[i]);
 return `<div class="dialbox sky">${skyDial(starIndex)}<small><i>●</i> 当前　 <em>✧</em> 目标</small></div>
 <div class="controls"><h3>${names[starIndex]} · ${light[starIndex]}</h3><p>内环到外环依次调到 <strong>${t.join('　')}</strong></p>
 ${ring.map((title,i)=>{
   const now=memo.dials[i],a=(12+t[i]-now)%12;
   return `<div class="dialrow"><b>${title}</b>${ubtn('−','tune',`data-n="${i}" data-key="-1" aria-label="${title}减一"`,'round')}<output>${now}</output>${ubtn('＋','tune',`data-n="${i}" data-key="1" aria-label="${title}加一"`,'round')}
    <span class="${a?'':'ok'}">${a?a<=6?'加 '+a+' 格':'减 '+(12-a)+' 格':'已对齐'}</span></div>`;
 }).join('')}
 <div class="flex">${ubtn('三环归零','zero')}${ubtn('示范对齐','align')}</div>
 <p class="${good?'positive':''}" role="status">${good?'已对齐。在游戏中选择对应星象并观测，记录后可再次切换同调。':'上方为 0，顺时针加一。可把三环调到游戏的当前刻度，右侧给出最短步数。'}</p></div>`;
}
function skyPage(a){
 starIndex=limit(a,0,2);currentItem='astrolabe';
 const extra=starIndex===0?'dawn_scroll':starIndex===1?'vigil_scroll':'';
 return crumb('观星助手')+`<div class="title withseal"><i aria-hidden="true" class="folio lens"></i><div><h1>三环观星仪</h1><p>签约后手持星盘，到有自然天光且无顶棚的维度，抬头能看见天空。</p></div>${itemLink('astrolabe')}</div>
 <div class="subnav">${names.map((n,i)=>`<a href="#chart/${i}" class="${starIndex===i?'on':''}">${n}<small>${light[i]}</small></a>`).join('')}</div>
 <section class="paper duo skybox" id="observatory">${controls()}</section>
 <p class="lead">这里可离线试调刻度，进游戏后再按同样的方式观测。记录过的星象不再受时段限制。静夜只需站到 Y 96 以上并露天，白天也可观测。</p>
 ${extra?'<div class="notebox"><p>已持有 '+itemLink(extra)+' 时，也可以在有自然昼夜的世界直接使用，记录'+names[starIndex]+'并同调。</p></div>':''}
 ${titleRow('观测后的仪式',itemLink('time_altar'))}
 <p>每次只同调一种星象，切换后匹配的仪式少付四分之一。费用按次向下取整，余额另留 1 秒。</p>
 ${cards(rowsByType.rite.filter(r=>r.sign===starIndex))}`;
}
function changeSky(action,n,key){
 if(action==='zero')memo.dials=[0,0,0];
 if(action==='align')memo.dials=[...TARGET[starIndex]];
 if(action==='tune')memo.dials[n]=(12+memo.dials[n]+Number(key))%12;
 keep();$('#observatory').innerHTML=controls();
 const suffix=action==='tune'?'[data-n="'+n+'"][data-key="'+key+'"]':'';
 $('[data-act="'+action+'"]'+suffix)?.focus({preventScroll:true});
}
