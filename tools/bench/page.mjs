// App controller. All input comes from local buttons or the bounded UT1 format.
export function mountBench(data,M,describe) {
  'use strict';
  const {gear,runes,icons,names,items}=data;
  const $=id=>document.getElementById(id);
  const svgPaths={
    help:'M21 12a9 9 0 1 1-18 0a9 9 0 1 1 18 0 M9.5 9a2.5 2.5 0 1 1 4 2l-1.5 1v1.5 M12 16.5v.1',
    share:'M9 12l5-5m0 0h-4m4 0v4 M6 7H4v13h13v-6 M13 4h7v7',
    save:'M4 3h13l4 4v14H4z M8 3v6h8V3 M8 21v-7h9v7',
    bookmark:'M5 3h14v18l-7-4-7 4z', box:'M3 6h18v4H3z M5 10v10h14V10 M10 14h4',
    undo:'M8 5L3 10l5 5 M3 10h12a5 5 0 0 1 0 10h-4',
    redo:'M16 5l5 5-5 5 M21 10H9a5 5 0 0 0 0 10h4',
    close:'M5 5l14 14M19 5L5 19',down:'M6 9l6 6 6-6',left:'M14 5l-7 7 7 7',right:'M10 5l7 7-7 7',
    details:'M6 4h12v16H6z M9 8h6 M9 12h6 M9 16h4',
    trash:'M4 6h16M6 6l1 15h10l1-15 M9 6V3h6v3 M10 10v7 M14 10v7',
    copy:'M9 9h11v12H9z M5 15H3V3h11v2',plus:'M4 12h16M12 4v16',
    check:'M4 12l5 5 11-11',search:'M18 11a7 7 0 1 1-14 0 7 7 0 1 1 14 0 M16 16l5 5',
    edit:'M5 15L16 4l4 4L9 19l-5 1z M14 6l4 4',
    spark:'M10 4l2.2 6.8L19 13l-6.8 2.2L10 22l-2.2-6.8L1 13l6.8-2.2z M18 2v6 M15 5h6',
    heat:'M12 2c2 4-4 6 2 10 2-2 2-4 2-5 4 4 6 12-3 14-9 1-11-9-6-13 0 3 1 3 2 3-1-4 2-5 3-9z',
    time:'M21 12a9 9 0 1 1-18 0a9 9 0 1 1 18 0 M12 6v6l4 2',
    sand:'M6 3h12 M6 21h12 M7 3v4l5 5-5 5v4 M17 3v4l-5 5 5 5v4',
    arrow:'M3 12h17M14 6l6 6-6 6',
    download:'M12 3v13m-5-5 5 5 5-5 M4 16v5h16v-5',
    photo:'M3 4h18v16H3z M6 16l4-5 4 4 2-2 5 5 M16 9v.1',
    switch:'M5 8h14L15 4 M19 16H5l4 4',
    log:'M6 4h12v16H6z M9 9h6 M9 13h6 M9 17h3',
    warn:'M12 3L2 20h20L12 3z M12 9v5 M12 17v.1'
  };
  const icon=k=>`<svg aria-hidden="true" class="ico" viewBox="0 0 24 24"><path d="${svgPaths[k]}"/></svg>`;
  const art=(id,size=32,extra='')=>`<img alt="" draggable="false" class="art ${extra}" width="${size}" height="${size}" src="${icons[id]}">`;
  const safe=s=>String(s).replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
  const btn=(act,v,body,cls='',title='',attr='')=>`<button type="button" data-act="${act}" data-v="${safe(v)}" class="${cls}" ${title?'aria-label="'+safe(title)+'" title="'+safe(title)+'"':''} ${attr}>${body}</button>`;
  const pressed=t=>'aria-pressed="'+!!t+'"';
  const lock=t=>t?'disabled':'';
  const slug=(id,active)=>'gear_'+id+(active?'_active':'');
  const fmt=(n,p=4)=>String(Number(n.toFixed(p)));
  const pct=n=>fmt(100*n,3)+'%';
  const times=n=>fmt(n)+'×';
  const duration=sec=>[Math.floor(sec/3600),Math.floor(sec/60)%60,sec%60].map(v=>String(v).padStart(2,'0')).join(':');
  const label=(id,c)=>M.armours.includes(id)?pct(c.armour):times(c[gear[id].family]);
  const order=(seq)=>seq.map(r=>runes[r].name).join(' → ') || '空刻盘';
  const heat=n=>n===0?'0':fmt(n,3);
  const storageKey='underneathtime.workbench.1';
  let persist=true,storageTip='';
  function get(key) { try{return localStorage.getItem(storageKey+key);}catch{persist=false;return null;} }
  function store(key,value) {
    try{localStorage.setItem(storageKey+key,value);return true;}
    catch{persist=false;return false;}
  }
  let state=M.fresh(),archive=[];
  try {
    const saved=get('.workspace');if(saved)state=M.decode(saved);
  } catch {storageTip='上次配装无法读取，已加载入门样例';}
  try {
    const arr=JSON.parse(get('.archive')||'[]');
    if(Array.isArray(arr)) for(const item of arr) {
      if(!item || typeof item.name!=='string' || item.name.length>40 || typeof item.code!=='string')continue;
      try {archive.push({name:item.name,code:M.encode(M.decode(item.code))});}catch{}
    }
  } catch {}
  let build,d,k,id,chosen=-1,category='all',needle='',tab='summary',hintRune='',billAll=false;
  let undo=[],redo=[],noticeTimer=0,drag=null,dialogTick=0,pending=null;
  const noteLabel={CONFLICT:'相斥',PARTIAL:'部分相斥',NO_SOURCE:'无来源',COLD:'无热可转',OK:''};
  const categoryNames={logic:'指令',common:'通用',pick:'采掘',blade:'刀剑',suit:'护甲'};
  const generic={pickaxe:'挖掘匹配方块时生效，需能用这把镐正确开采。',blade:'近战加成只对直接命中的敌怪生效。',armour:'单件减伤与其他加速护甲乘算。绕过护甲或无敌保护的伤害除外。'};
  function status(message,kind='') {
    const t=$('toast');t.textContent=message;t.className='visible '+kind;
    clearTimeout(noticeTimer);noticeTimer=setTimeout(()=>t.className='',3400);
  }
  function modal(title,html,wide=false) {
    dialogTick++;
    $('dialog').className=wide?'wide':'';
    $('dialogTitle').textContent=title;
    $('dialogBody').innerHTML=html;
    if(!$('dialog').open)$('dialog').showModal();
    $('dialogBody').scrollTop=0;
  }
  function dismiss() {dialogTick++;$('dialog').close();}
  function edit(fn,opts={}) {
    const before=M.encode(state);
    const next=M.decode(before);
    fn(next);
    const code=M.encode(next);
    if(before!==code) {
      undo.push(before);if(undo.length>80)undo.shift();redo=[];
      state=next;store('.workspace',code);
    }
    if(opts.reset || id!==state.focus) resetCursor();
    if(opts.pick!=null) chosen=opts.pick;
    if(opts.tabs)tab=opts.tabs;
    render();
    if(opts.msg)status(opts.msg);
  }
  function revert(backwards) {
    const [from,to]=backwards?[undo,redo]:[redo,undo];
    if(!from.length)return;
    to.push(M.encode(state));const code=from.pop();
    state=M.decode(code);store('.workspace',code);resetCursor();render();
  }
  function resetCursor() {
    chosen=-1;needle='';category='all';hintRune='';tab='summary';
  }
  const titleFor=(r,ix)=> (ix>=0?'已装入第 '+(ix+1)+' 槽。':'')+runes[r].name+' · '+runes[r].text;
  const warnInfo=line=>{
    if(line.note==='NO_SOURCE') return '没有可重放的指令。将它移到有实际效果的模块后。';
    if(line.note==='COLD') return '前方没有热量。把反转放到超频等发热模块后。';
    if(line.note==='CONFLICT'||line.note==='PARTIAL') {
      const pairs=[...new Set(line.ops.filter(o=>o.status==='CONFLICT').map(o=>runes[o.r].name+'与'+runes[runes[o.r].opposite].name))];
      return pairs.join('、')+'相斥。在两者之间装入稳定可以解除。';
    }
    return '';
  };
  const hotSlots=()=>d.history.filter(h=>h.note!=='OK');
  function render() {
    const control=document.activeElement;
    const remembered=control?.matches('button:focus-visible')?control.dataset:null;
    build=M.outfit(state);d=build.here;k=d.k;id=d.id;
    if(chosen>=k.seq.length)chosen=-1;
    $('stage').innerHTML=stageHTML();
    $('work').innerHTML=workHTML();
    $('warehouse').innerHTML=catalogHTML();
    updateRunes();
    drawAnalysis();
    $('saveState').textContent=persist?'更改自动保存在本机':'浏览器禁止保存，请导出分享码';
    $('saveState').classList.toggle('warn',!persist);
    if(remembered?.act) {
      const el=[...document.querySelectorAll('[data-act]')].find(e=>e.dataset.act===remembered.act && e.dataset.v===remembered.v);
      el?.focus({preventScroll:true});
    }
  }
  function stageHTML() {
    const label=gear[id].name;
    const artHere=art(slug(id,d.enabled),120,'artifact');
    const n=M.mounts.indexOf(id);
    return `<div class="landscape ${d.enabled?'':'sleeping'}">
      <div class="orbit" aria-hidden="true"><i></i><i></i><i></i></div>
      <div class="object" style="--shine:url('${icons[slug(id,d.enabled)]}')">${artHere}</div>
      ${btn('switch',M.mounts[(n+7)%8],icon('left'),'side prev','上一件装备')}
      ${btn('switch',M.mounts[(n+1)%8],icon('right'),'side next','下一件装备')}
      <span class="nameplate">${label}</span>
      </div><div class="gearbar" role="group" aria-label="切换装备">${M.mounts.map(g=>{
        const here=g===id,wear=build.worn.includes(g);
        const title=gear[g].name+(M.armours.includes(g)&&!wear?' · 切换并穿上':'');
        return btn('switch',g,art(slug(g,build.devices[g].enabled),32),`gear ${here?'current':''} ${wear?'worn':''}`,title,pressed(here));
      }).join('')}</div>`;
  }
  function workHTML() {
    const worn=M.armours.includes(id);
    const active=d.enabled;
    const b=active?label(id,d):worn?'0%':'1×';
    const head=gear[id].name;
    const durationText=duration(d.duration);
    const slice=hotSlots();
    let text=chosen<0?'点模块装入，点两槽互换。选中可拆下。':runes[k.seq[chosen]].text;
    const bad=chosen>=0&&d.history[chosen].note!=='OK';
    if(bad)text=warnInfo(d.history[chosen]);
    const switchLabel=!d.attached?'未穿戴':!k.sec?'无储时':active?'加速中':'已暂停';
    const buttons=M.armours.map(a=>btn('wear',a,art('gear_'+a,23),'tiny-gear '+(build.worn.includes(a)?'current':''),
      (build.worn.includes(a)?'脱下':'穿上')+gear[a].name,pressed(build.worn.includes(a)))).join('');
    return `<div class="work-head">
      <div class="title"><h2>${head}</h2><span class="type">${worn?'护甲':'主手'}</span></div>
      <div class="head-act">${btn('samples','',icon('bookmark')+'配装样例'+icon('down'),'secondary sample-btn')}
      ${btn('power','',`<span class="tgl"></span>${switchLabel}`,'power '+(active?'on':''),'切换加速',pressed(active))}</div>
    </div>
    <div class="metrics">
      <div class="metric primary"><span>${icon('spark')}${M.dim(id)}</span><strong id="boost">${b}</strong></div>
      <div class="metric flame"><span>${icon('heat')}热负荷</span><strong id="heat">${d.load}</strong></div>
      <div class="metric"><span>${icon('sand')}每秒消耗</span><strong id="cost">${d.drain}<small> 秒</small></strong></div>
      <div class="metric life"><span>${icon('time')}基础续航</span><strong id="duration">${durationText}</strong></div>
    </div>
    <div class="conditions">
      ${btn('time','',`${art('hourglass_1',23)}<span>储时 <b>${k.sec.toLocaleString('en-US')}</b> 秒</span>${icon('edit')}`,'reserve','设置储时')}
      ${btn('enchant','',`<span class="square">${k.ench?icon('check'):''}</span>原版附魔`,'enchant '+(k.ench?'on':''),'切换原版附魔',pressed(k.ench))}
      <div class="toggles"><span>护甲 <b>${build.pieces}/4</b></span>${buttons}</div>
    </div>
    <div class="order-header">
      <div class="order-title"><h3>刻盘顺序</h3><span id="capacity">${k.seq.length} / ${d.max}</span></div>
      <div class="capacity" aria-label="可用基础槽位">${[0,1,2].map(n=>btn('depth',n,(4+n*2)+'槽',n===k.depth?'active':'',
        ['四槽 · 初始','六槽 · 需要六槽扩环','八槽 · 需要先装六槽扩环再装八槽星轨'][n],pressed(n===k.depth))).join('')}</div>
      <div class="replace">
        ${btn('undo','',icon('undo'),'icon-only','撤销','aria-keyshortcuts="Control+Z" '+lock(!undo.length))}
        ${btn('redo','',icon('redo'),'icon-only','重做','aria-keyshortcuts="Control+Shift+Z" '+lock(!redo.length))}
        ${btn('clear','',icon('trash')+'<span>清空</span>','text','清空本件模块',lock(!k.seq.length))}
      </div>
    </div>
    <div class="slots count-${d.max}" style="--slots:${d.max};--mobile-slots:${d.max===6?3:Math.min(4,d.max)}">
      ${Array.from({length:d.max},(_,i)=>slotHTML(i)).join('')}
    </div>
    <div class="belt">
      ${chosen>=0?`<div class="tools">${btn('left','',icon('left'),'icon-only','前移一槽',lock(chosen===0))}
        ${btn('right','',icon('right'),'icon-only','后移一槽',lock(chosen===k.seq.length-1))}
        ${btn('remove',chosen,'拆下','text remove','拆下'+runes[k.seq[chosen]].name)}</div>`:''}
      <span class="context ${bad?'warn':''}">${text}</span>
      ${slice.length?btn('inspectSteps','',icon('warn')+slice.length+' 处提示','warning','查看槽位提示'):''}
      ${btn('rank','',icon('spark')+'顺序试算','opt','穷举当前模块顺序',lock(k.seq.length<2))}
    </div>
    ${d.enabled&&k.sec<d.cost?'<p class="warn footnote">储时不足一秒费用，下次结算时加速会暂停。</p>':''}`;
  }
  function slotHTML(i) {
    const line=d.history[i],num=String(i+1).padStart(2,'0');
    const count=' <small class="ordinal">'+num+'</small>';
    if (!line) return btn('empty',i,count+icon('plus')+'<span class="slot-name">待装入</span>','slot empty','到模块仓装入下一枚模块');
    const r=line.rune;
    const warn=line.note!=='OK';
    const info=warn?noteLabel[line.note]:r==='amplify'?'全盘 ×3':`热 ${line.out}`;
    return btn('slot',i,count+art('module_'+r,48)+`<span class="slot-name">${runes[r].name}</span><span class="reading">${info}</span>`,
      `slot ${chosen===i?'selected':''} ${warn?'issue':''}`,`第 ${i+1} 槽 · ${runes[r].name}。${warn?warnInfo(line):runes[r].text}`,
      'draggable="true" '+pressed(chosen===i));
  }
  const allowed=()=>M.keys.filter(r=>runes[r].accepts.includes(id));
  function catalogHTML() {
    const all=allowed();
    const families=['all',...new Set(all.map(r=>runes[r].type))];
    return `<div class="warehouse-head"><h3>模块仓 <small>${all.length} 枚可用</small></h3>
      <label class="find">${icon('search')}<input id="search" type="search" maxlength="40" placeholder="查找模块" aria-label="按名称或效果查找模块" value="${safe(needle)}"></label></div>
      <div class="filters">${families.map(f=>btn('filter',f,f==='all'?'全部':categoryNames[f],f===category?'active':'','',pressed(f===category))).join('')}
        <span class="legend">${icon('heat')} 初始热量</span>
      </div><div class="rune-grid" id="runeGrid"></div>
      <div class="preview" id="preview"></div>`;
  }
  function updateRunes() {
    const list=allowed().filter(r=>(category==='all'||category===runes[r].type)&&
      (runes[r].name+runes[r].text+'module_'+r).toLowerCase().includes(needle.trim().toLowerCase()));
    $('runeGrid').innerHTML=list.map(r=>{
      const rune=runes[r], ix=k.seq.indexOf(r);
      const error=ix>=0?'':M.fit(id,k.depth,[...k.seq,r]);
      const flag=ix>=0?'#'+(ix+1):rune.heat?'+'+rune.heat:'';
      return btn('install',r,
        `<span class="tag">${flag}</span>${art('module_'+r,44)}<span>${rune.name}</span>`,
        `rune ${ix>=0?'loaded':''} ${ix===chosen&&chosen>=0?'highlight':''} ${error?'restricted':''} ${rune.heat?'warm':''}`,
        titleFor(r,ix)+(error?' '+error:''),pressed(ix>=0));
    }).join('')||`<div class="none">没有匹配的模块。${btn('resetSearch','','显示全部','text')}</div>`;
    info(hintRune&&allowed().includes(hintRune)?hintRune:k.seq[chosen]||list[0]||allowed()[0]);
  }
  function info(r) {
    hintRune=r;
    const a=runes[r],i=k.seq.indexOf(r);
    const reason=i<0?M.fit(id,k.depth,[...k.seq,r]):'';
    $('preview').innerHTML=`${art('module_'+r,42)}
      <div><h4>${a.name}<small>${categoryNames[a.type]} · ${a.passive?'无需加速':'加速效果'}${a.heat?' · 热 +'+a.heat:''}</small></h4>
        <p>${a.text}${reason?`<span class="warn"> ${reason}</span>`:''}</p></div>
      ${btn('recipe','module_'+r,'配方'+icon('right'),'text','查看'+a.name+'合成配方')}`;
  }
  function drawAnalysis() {
    const pages={summary:['效果',summaryHTML],trace:['逐槽',traceHTML],suit:['全身',suitHTML],materials:['备料',billHTML]};
    $('analysis').innerHTML=`<nav class="tabs" aria-label="配装分析">
      ${Object.entries(pages).map(([key,entry])=>btn('tab',key,entry[0],key===tab?'active':'','',pressed(key===tab))).join('')}
    </nav><div class="analysis-body">${pages[tab][1]()}</div>`;
  }
  function moduleLine(r) {
    const L=d.levels[r],G=d.grades[r], item=describe(r,L,G,d,fmt,pct);
    const off=!d.attached || (!runes[r].passive&&!d.enabled);
    return `<details class="effect ${off?'offline':''}"><summary>
      ${art('module_'+r,31)}<span><b>${runes[r].name} <em>${fmt(L)}${d.raw[r]>L+1e-7?' · 上限':''}</em></b>
        <span>${off?'未启用 · ':''}${item.short}</span></span>${icon('down')}</summary>
      <div class="more">${item.detail}${item.extra?' <b>'+item.extra+'。</b>':''}
        ${d.raw[r]>L+1e-7?`展开强度 ${fmt(d.raw[r])}，有效上限 ${fmt(L)}。`:''}
        <div>${runes[r].passive?'常驻效果':'需要加速'} · 强度 ${fmt(L)} · 整数阶 ${G}</div>
      </div></details>`;
  }
  function summaryHTML() {
    const kind=gear[id].family, on=d.enabled;
    const calc=kind==='armour'?[20,2.5,1]:kind==='pickaxe'?[1.4,.45,.14]:[1.4,.2,.08];
    const [base,ov,inv]=calc;
    const value=x=>fmt(x)+(kind==='armour'?'%':'');
    const eq=[value(base)+' 基础'];
    if(d.levels.overclock)eq.push(value(ov*d.levels.overclock)+' 超频');
    if(d.levels.inversion)eq.push(value(inv*d.levels.inversion)+' 反转');
    const combo=d.levels.combo;
    const warning=hotSlots();
    return `<div class="summary-box"><strong>${on?'加速后':'启用后'}${M.dim(id)} <b>${label(id,d)}</b></strong>
      <div class="formula">${eq.join(' ＋ ')}</div>
      <p>${generic[kind]}${gear[id].text||''}</p>
      ${combo?`<p>若连击扣费成功，首击 ${times(d.blade*.70)}，十层 ${times(d.blade*(1.2+.5*combo))}。</p>`:''}
      <p>每秒消耗 ${d.cost} 秒，基础 ${d.base} ＋ 热 ${d.load} − 套装抵扣 ${Math.min(d.damp,d.load)}。</p></div>
      ${warning.length?btn('inspectSteps','',icon('warn')+'第 '+warning.map(h=>h.slot+1).join('、')+' 槽需留意'+icon('right'),'warning wide-warning'):''}
      <p class="minor">点开模块查看触发条件及额外费用。</p>
      ${Object.keys(d.levels).map(moduleLine).join('')||'<p class="muted">当前没有生效的数值模块。空刻盘也能开启基础加速。</p>'}
      <p class="footnote">续航按本件储时除以每秒消耗后取整。修复、连击和传输等额外费用、耐久与补时均未计入。</p>`;
  }
  function traceHTML() {
    const lines=d.history.map(h=>{
      const warn=!!noteLabel[h.note];
      const output=`热 ${heat(h.from)} → ${heat(h.to)}`;
      let explanation='';
      if(warn)explanation=warnInfo(h);
      else if(h.rune==='amplify')explanation='全盘强度和热量乘三，槽数减半。本槽不产生可复制的指令。';
      else if(h.rune==='loop')explanation='按原顺序重放此前展开的全部指令，各自重新检查冲突。';
      else if(h.rune==='copy')explanation='重放上一槽的展开指令，重复热量。';
      else if(h.rune==='regrow')explanation='重放上一槽的展开指令，强度保留 34%，新增热量归零。';
      return `<div class="trace-line ${warn?'trouble':''}">
        <div class="trace-title"><b>${h.slot+1}</b>${art('module_'+h.rune,25)}${runes[h.rune].name}
        <em>${noteLabel[h.note]}</em><span>${output}</span></div>
        ${explanation?`<p>${explanation}</p>`:''}
        ${h.ops.map(op=>{
          const why=op.status==='CONFLICT'?'相斥，跳过':op.status==='COLD'?'无热可转':
            op.r==='stability'?'清除冲突并降热':op.r==='inversion'?'转化 '+fmt(op.add):'强度 +'+fmt(op.add);
          return `<div class="step ${op.status==='OK'?'':'warn'}"><span>${runes[op.r].name} · ${why}</span><span>${heat(op.before)} → ${heat(op.after)}</span></div>`;
        }).join('')}
      </div>`;
    }).join('');
    return `<div class="summary-box"><strong>展开 ${d.steps} 道指令 <b>最终热量 ${d.load}</b></strong>
      <p>逐条按实际热量运算。槽位热量读数和最终计费才向上取整，最多计 36 点。已跳过 ${d.skips} 道相斥指令。</p></div>
      ${lines||'<p class="muted">先在模块仓点一枚模块。</p>'}
      <p class="footnote">顺序决定刻盘的有效强度。实战与采矿触发时，游戏会按事件本身的处理顺序扣费。</p>`;
  }
  function suitHTML() {
    const active=build.worn.filter(g=>build.devices[g].enabled).length;
    return `<div class="summary-box"><strong>主手与护甲 <b>合耗 ${build.total} 秒 / 秒</b></strong>
      <p>穿戴 ${build.pieces} 件，每件设备抵消至多 ${d.damp} 点热。${active} 件加速护甲乘算减伤 ${pct(build.guard)}，不含原版护甲和随机免伤。</p>
      <p>保存 ${build.preservation} 级，死亡比例损失降低 ${15*build.preservation}%。静态时间暂停生命计时的概率为每秒 ${pct(build.chance)}。</p></div>
      ${[state.hand,...M.armours].map(g=>{
        const v=build.devices[g];
        return `<div class="suit-row">
          ${btn('switch',g,art(slug(g,v.enabled),30)+gear[g].name,'text','切换到'+gear[g].name)}
          <span>${v.enabled?v.drain+' 秒 / 秒':v.attached?'暂停':'未穿'}</span>
          ${g===state.hand?'<i>主手</i>':btn('wear',g,v.attached?'脱下':'穿上','secondary')}
        </div>`;
      }).join('')}<p class="footnote">点击护甲名称可穿上并编辑。四件套在生命值 ≤ 6 点时，若胸甲加速且能额外支付 60 秒，会尝试提供 6 秒再生 Ⅱ 和抗性 Ⅰ，冷却 90 秒。</p>`;
  }
  function billHTML() {
    const bill=M.materials(state,billAll?build.selected:[id]);
    const list=Object.entries(bill.total).sort((a,b)=>b[1]-a[1]);
    const recipes=Object.entries(bill.crafts.reduce((m,{id,batches})=>{m[id]=(m[id]||0)+batches;return m;},{}));
    return `<div class="bill-head">${btn('bill','one','仅本件',billAll?'':'active')}${btn('bill','all','主手与已穿护甲',billAll?'active':'')}</div>
      <p>共用 ${bill.plates} 块刻盘基板，按每次产 2 块计算，余 ${bill.extra} 块。点图标查看配方。</p>
      <div class="crafts">${recipes.map(([g,n])=>btn('recipe',g,art(g,32)+(n>1?'×'+n:''),'',names[g]+' · 合成 '+n+' 次')).join('')}</div>
      <div class="totals">${list.map(([g,n])=>`<div><span>${names[g]}</span><b>×${n}</b></div>`).join('')}</div>
      <p class="footnote">按从零制作装备、扩槽和模块汇总。基板已拆成原料，合金等中间品未展开。以核心模组配方为准，整合包内可用 JEI 核对。</p>`;
  }
  function samples() {
    const list=M.examples.map((s,i)=>({...s,i})).sort((a,b)=>(b.id===id)-(a.id===id));
    modal('套用配装样例',`<p>选择一项替换对应装备。样例默认开启加速、无原版附魔、储时 1 小时。其他装备保留，可以撤销。</p>
      <div class="samples">${list.map(s=>btn('sample',s.i,`${art(slug(s.id,true),46)}
        <div><b>${s.title}</b><span>${gear[s.id].name} · ${4+2*s.depth} 槽</span>
        <div class="row-icons">${s.seq.map(r=>art('module_'+r,27)).join('')}</div>
        <p>${s.note}</p></div>`,'sample',s.title+' · '+order(s.seq))).join('')}</div>`,true);
  }
  function timeModal() {
    modal('调整本件储时',`<p>这是一份离线假设，不会修改游戏余额。单件容量为 86,400 秒。</p>
      <label class="field">储时（秒）<input id="seconds" type="number" min="0" max="86400" step="1" inputmode="numeric" value="${k.sec}"></label>
      <div class="btn-row">${[[0,'取空'],[60,'+1 分'],[600,'+10 分'],[3600,'+1 时'],[86400,'存满']].map(([n,s])=>btn('clock',n,s,'secondary')).join('')}</div>
      <p id="timePreview"></p>
      <p class="muted">游戏内转入后生命余额至少需保留 60 秒。取空会关闭加速。基础续航按每秒 ${d.cost} 秒计算，忽略触发费用和补时。</p>
      <div class="actions">${btn('confirmTime','','应用储时','primary-btn')}</div>`);
    validateTime();
  }
  function validateTime() {
    const n=$('seconds').valueAsNumber;
    const ok=Number.isInteger(n)&&n>=0&&n<=86400;
    $('timePreview').textContent=ok?'可支付 '+duration(Math.floor(n/d.cost))+' 的基础加速，余 '+n%d.cost+' 秒。':'请输入 0 至 86,400 的整数。';
    $('dialog').querySelector('[data-act=confirmTime]').disabled=!ok;
  }
  function recipe(g) {
    const item=items[g];
    const rows=item.shape;
    const padY=rows.length===1?1:0,padX=rows[0].length===1?1:0;
    const materials={};
    const table=Array.from({length:9},(_,i)=>{
      const m=rows[Math.floor(i/3)-padY]?.[i%3-padX];
      if(!m)return '<span></span>';
      materials[m]=(materials[m]||0)+1;
      return `<span>${icons[m]?art(m,23):''}${names[m]}</span>`;
    }).join('');
    const orig=g.replace('module_','');
    modal(names[g]+' · 工作台',`<div class="recipe">
      <div class="table">${table}</div>${icon('arrow')}<div>${art(g,54)}<b>×${item.count}</b></div></div>
      <p>${Object.entries(materials).map(([r,n])=>names[r]+' ×'+n).join('、')}</p>
      <p>${runes[orig]?.text||''}</p><p class="muted">核心模组默认配方。整合包若调整过材料，请以游戏内 JEI 为准。</p>
      <small>underneathtime:${g}</small>`);
  }
  function explainHelp() {
    modal('刻盘使用说明',`<div class="chapter">
      <h3>从左向右装配</h3>
      <p>先选装备。点模块仓装入，连续点两个已装槽位可交换顺序。也能拖动、前移、后移，右键或点「拆下」取出。同一件上每种模块只能装一枚。点「逐槽」可看指令展开。</p>
      <p>游戏内主手持装备，潜行右击打开刻盘。初始四槽，依次装入六槽扩环与八槽星轨可扩容。网页允许试算不同规格，不会在游戏中降级或返还材料。</p>
      <h3>指令与副作用</h3>
      ${[
        ['copy','复制上一槽展开后的全部指令，热量也复制。紧跟在循环后会重放整段。'],
        ['regrow','断尾再生只重放上一槽的 34% 强度，不再加热。触发费用仍根据整件最终强度或整数阶结算。'],
        ['loop','循环从第一槽开始，重放之前展开的指令一次。被跳过的指令也会重新检查相斥。'],
        ['amplify','强化装在任何位置都让全盘指令强度、产热与散热能力变成三倍。总槽位减半，自身占一槽，不能被重放。'],
        ['stability','稳定每点强度消去最多 3 热，再清空相斥记录，之前已生效的强度保留。'],
        ['inversion','反转每点强度吸收最多 4 热。反转放在热源之后，既能降低消耗，又能增加主效果。']
      ].map(([r,n])=>`<p class="manual-rule">${art('module_'+r,34)}<span><b>${runes[r].name}</b>　${n}</span></p>`).join('')}
      <p>四组相斥为贪婪与挑战、裂缝与力场、粉碎与热能、转化与时空护盾。先执行的一方占优。稳定只能隔开先后两段，不能追回已经跳过的效果。</p>
      <h3>储时与强度</h3>
      <p>多数数值强度上限 3，保存上限 4，反转上限 8。连续效果按实际强度计算，整数阶向下取整，有效时至少一阶。读数最多显示四位小数，内部按完整精度计算。</p>
      <p>按主手与已穿装备单独扣费。每秒基础消耗 1 秒，有原版附魔则为 2 秒，每两件完好的守时者护甲再抵消 1 点热。基础续航不包括命中、挖矿、修理等额外开支。每件独立储时，生命余额不会自动补入。</p>
      <p>试算假定耐久至少有 2 点。最后 1 点耐久时，装备停机并失去自身属性。刻盘基板可修 512 点，时间同步器配时之砂可修 256 点。</p>
      <h3>关于配装台</h3>
      <p>配装台只做离线计算。伤害、状态、掉落、环境保护和实际收益取决于游戏内事件。数值参考时空深渊 1.20.1 核心模组 1.0.0。</p>
      <p>更改仅保存在本机浏览器。复制 HTML 或换浏览器时，请另存分享码。分享码可在另一份配装台导入，不能直接写入游戏存档。</p>
      </div>`);
  }
  function rankDialog() {
    const options=[['cost','每秒消耗最少，保留所有现有效果强度'],['boost','优先提高'+M.dim(id)],
      ...k.seq.filter(r=>!['amplify','copy','regrow','loop','stability'].includes(r)).map(r=>[r,'优先提高「'+runes[r].name+'」强度'])];
    modal('顺序试算',`<p>保留本件的所有模块，逐一检查排列顺序。试算只比较刻盘数值，不估算实战伤害和触发次数。</p>
      <label class="field">选择比较目标<select id="goal">${options.map(([v,s])=>`<option value="${v}">${s}</option>`).join('')}</select></label>
      <div id="rankView"></div>`);
    calculate();
  }
  function calculate() {
    const token=++dialogTick, goal=$('goal').value, step=M.rank(d,goal);
    pending=null;
    function renderOne() {
      if(dialogTick!==token || !$('dialog').open || !$('rankView'))return;
      const b=step(1100);
      if(!b.done) {
        $('rankView').innerHTML=`<p>已检查 ${b.tested.toLocaleString()} / ${b.size.toLocaleString()} 种排布</p><progress max="${b.size}" value="${b.tested}"></progress>`;
        requestAnimationFrame(renderOne);return;
      }
      const same=b.order.join()===k.seq.join();
      const result=b.result;
      pending=b.order;
      const changes=k.seq.filter(r=>Math.abs((result.levels[r]||0)-(d.levels[r]||0))>1e-7)
        .map(r=>runes[r].name+' '+fmt(d.levels[r]||0)+' → '+fmt(result.levels[r]||0));
      $('rankView').innerHTML=`<p class="kicker">已比较 ${b.size.toLocaleString()} 种排布</p>
        <div class="summary-box rank-result"><strong>${same?'当前顺序已满足目标':'建议顺序'}</strong>
        <div class="row-icons">${b.order.map(r=>art('module_'+r,35)).join('')}</div>
        <p>${order(b.order)}</p>
        <p>${M.dim(id)}　${label(id,d)} → ${label(id,result)}<br>每秒消耗　${d.cost} → ${result.cost} 秒<br>相斥跳过　${d.skips} → ${result.skips} 道</p>
        <p>${changes.length?changes.join('　'):'各模块有效强度不变。'}</p></div>
        <p class="muted">${goal==='cost'?'仅比较所有已生效强度不下降的排布。':'其他效果可能下降。'}同分时优先减少空转和换位。强度改变也可能改变触发费用。</p>
        <div class="actions">${btn('cancel','',same?'返回':'保留当前','secondary')}
        ${same?'':btn('applyRank','','应用顺序','primary-btn')}</div>`;
    }
    renderOne();
  }
  const showArchive=()=>{
    modal('本机方案簿',`<p>保存全部 8 件装备、主手、护甲穿戴和各自储时。打开方案后可撤销。</p>
      <div class="save-row"><input aria-label="方案名称" id="saveName" maxlength="40" placeholder="方案名称" value="${safe(gear[id].name+' · '+(k.seq.length?runes[k.seq[0]].name:'空刻盘')+' '+(archive.length+1))}">
      ${btn('record','','保存当前','primary-btn')}</div>
      <p class="muted">${persist?'方案只保存在本机浏览器。换设备前请导出分享码。':'本机存储不可用。暂存方案仅在当前页面有效，请另存分享码。'}</p>
      <div class="records">${archive.map((a,i)=>{
        const saved=M.decode(a.code),g=saved.focus;
        return `<div class="record">${art(slug(g,true),36)}
          <div><b>${safe(a.name)}</b><p>${gear[g].name} · ${order(saved.kits[g].seq)}</p></div>
          ${btn('load',i,'打开','secondary')}${btn('forget',i,icon('trash'),'icon-only','删除方案')}</div>`;
      }).join('')||'<p class="none">方案簿还是空的。给第一套配装起个名字吧。</p>'}</div>`);
  };
  function saveArchive(){
    const saved=store('.archive',JSON.stringify(archive));
    showArchive();
    if(!saved)$('saveState').textContent='仅当前页面暂存，请导出分享码';
    return saved;
  }
  function sharing() {
    modal('分享与导入',`<p>整套分享码包含 8 件装备。对方可在这份离线配装台中导入。</p>
      <label class="field">当前分享码<textarea readonly id="outCode" rows="3" spellcheck="false">${M.encode(state)}</textarea></label>
      <div class="btn-row">
        ${btn('copy','',icon('copy')+'复制分享码','primary-btn')}
        ${btn('file','',icon('download')+'保存文本','secondary')}
        ${btn('image','',icon('photo')+'保存配装图','secondary')}
      </div>
      <p class="minor" id="copyState" role="status">文本包含顺序与备料清单。配装图展示当前装备。</p>
      <hr><label class="field">导入整套方案<textarea id="inCode" maxlength="65536" spellcheck="false" rows="3" placeholder="粘贴 UT1 分享码或导出的文本"></textarea></label>
      <div class="btn-row">
        ${btn('chooseFile','','读取文本文件','secondary')}<input type="file" id="fileInput" accept=".txt,text/plain" hidden>
        ${btn('import','','应用导入方案','primary-btn','','disabled')}</div>
      <p id="importStatus" class="minor" role="status">导入后可撤销。分享码不能直接写入游戏。</p>`);
  }
  function inspectImport() {
    let message='',valid=false;
    try {
      const s=M.decode($('inCode').value),g=s.focus;
      message=gear[g].name+' · '+order(s.kits[g].seq)+'。将替换整套配装，可撤销。';valid=true;
    } catch(e) {message=$('inCode').value.trim()?e.message:'等待粘贴分享码。';}
    $('dialog').querySelector('[data-act=import]').disabled=!valid;
    $('importStatus').textContent=message;
    $('importStatus').classList.toggle('warn',!valid);
  }
  async function copyCode() {
    const box=$('outCode'),stateEl=$('copyState');
    let ok=false;
    if(navigator.clipboard?.writeText) try {await navigator.clipboard.writeText(box.value);ok=true;}catch{}
    if(!ok) {
      box.focus();box.select();
      try {ok=document.execCommand('copy');}catch{}
    }
    stateEl.textContent=ok?'分享码已复制。':'浏览器未允许自动复制。请复制已选中的文字，或选择「保存文本」。';
  }
  function download(file,blob) {
    const a=document.createElement('a');
    const url=URL.createObjectURL(blob);
    a.href=url;a.download=file;a.click();
    setTimeout(()=>URL.revokeObjectURL(url),30000);
  }
  function textFile() {
    const rows=[M.encode(state),'','时空深渊 · 时序刻盘配装台','复制首行可在离线配装台还原整套装备。',''];
    for(const g of M.mounts) {
      const v=build.devices[g];
      rows.push(gear[g].name+'　'+(g===state.hand?'主手':v.attached?'已穿戴':'备用')+'　'+(4+v.k.depth*2)+' 槽　'+
        (v.k.ench?'有':'无')+'原版附魔　储时 '+duration(v.k.sec),order(v.k.seq),
        '加速时'+M.dim(g)+' '+label(g,v)+'，热负荷 '+v.load+'，当前每秒消耗 '+v.drain+' 秒。','');
    }
    const bill=M.materials(state,build.selected);
    rows.push('主手与已穿护甲备料','包含扩槽，基板已按每次合成两块折算。');
    for(const [g,n] of Object.entries(bill.total)) rows.push(names[g]+' ×'+n);
    rows.push('','假定装备完好。每秒消耗不含额外触发和补时，实际结果以游戏事件为准。');
    download('时序配装-'+gear[id].name+'.txt',new Blob(['\uFEFF'+rows.join('\r\n')],{type:'text/plain;charset=utf-8'}));
  }
  async function imageFile() {
    const source={...icons,back:data.scene,sky:data.firmament,corners:data.edges}, current=d, pieces=build.pieces, g=current.id, code=M.encode(state);
    const err=$('copyState');
    const needed=['back',slug(g,d.enabled),...k.seq.map(r=>'module_'+r),'sky','corners'];
    const imgs=await Promise.all(needed.map(async key=>{
      const img=new Image();img.src=source[key];await img.decode();return img;
    }));
    const canvas=document.createElement('canvas');
    canvas.width=1280;canvas.height=810;
    const c=canvas.getContext('2d');
    c.imageSmoothingEnabled=false;
    const rect=(x,y,w,h,col)=>{c.fillStyle=col;c.fillRect(x,y,w,h);};
    const text=(s,x,y,size,color='#eef4ff',max=1100,mono=false)=>{
      c.fillStyle=color;c.font=(mono?'500 '+size+'px Consolas,monospace':'600 '+size+'px "Microsoft YaHei","PingFang SC",sans-serif');
      c.fillText(s,x,y,max);
    };
    c.drawImage(imgs.at(-2),0,0,1280,810);
    const overlay=c.createLinearGradient(0,0,860,810);
    overlay.addColorStop(0,'#09122590');overlay.addColorStop(.5,'#0e1a3dd2');overlay.addColorStop(1,'#0b1634ef');
    rect(0,0,1280,810,overlay);
    c.strokeStyle='#d8b77c';c.lineWidth=2;c.strokeRect(16,16,1248,778);
    c.strokeStyle='#667ba9';c.strokeRect(23,23,1234,764);
    for(let i=0;i<4;i++){
      const a=i%2,b=Math.floor(i/2);
      c.drawImage(imgs.at(-1),a*64,b*64,64,64,12+1192*a,12+722*b,64,64);
    }
    rect(37,37,418,370,'#657aa5');
    c.drawImage(imgs[0],38,38,416,368);c.drawImage(imgs[1],168,130,156,156);
    text('时空深渊    /    时序刻盘配装台',500,91,26,'#f3d6a2');
    text(gear[g].name,500,161,48);
    text('加速'+M.dim(g)+'   '+label(g,current),500,236,38,'#91e3ff');
    text('热负荷 '+current.load+'    加速消耗 '+current.cost+' 秒 / 秒    基础续航 '+duration(current.duration),500,299,26);
    text('储时 '+current.k.sec+' 秒   ·   '+(current.k.ench?'有':'无')+'原版附魔   ·   '+(4+2*current.k.depth)+ ' 槽规格   ·   护甲 '+pieces+' 件',500,357,22,'#b2c4d9');
    const n=current.max,w=Math.min(202,Math.floor(1170/n)),x=(1280-w*n)/2;
    for(let i=0;i<n;i++) {
      const ox=x+i*w;
      const r=current.k.seq[i],warn=r&&current.history[i].note!=='OK';
      rect(ox+4,435,w-8,163,warn?'#d18c86':r?'#829ace':'#435786');
      rect(ox+6,437,w-12,159,'#101c39');
      rect(ox+w/2-18,435,36,2,r?'#ecd098':'#758cbd');
      text(String(i+1).padStart(2,'0'),ox+16,466,15,'#b8cdea');
      if(r)c.drawImage(imgs[i+2],ox+w/2-40,450,80,80);
      c.textAlign='center';
      text(r?runes[r].name:'空槽',ox+w/2,569,24,warn?'#ffab76':'#ebf1f5',w-16);
      c.textAlign='left';
    }
    text('以上为完好装备加速时的本件数值。每秒消耗不含触发与补时，实际效果受使用环境影响。',60,649,21,'#bdcfea');
    rect(60,672,1160,1,'#6078a2');
    text('整套分享码',60,705,22,'#f3d6a2');
    text(code,60,750,17,'#dceaff',1155,true);
    const blob=await new Promise(res=>canvas.toBlob(res,'image/png'));
    if(blob)download('时序配装-'+gear[g].name+'.png',blob);
    else err.textContent='配装图未能生成，请保存文本。';
  }
  function exchange(a,b) {
    if(a===b||a<0||b<0||a>=k.seq.length||b>=k.seq.length)return;
    hintRune=k.seq[a];
    edit(s=>{const v=s.kits[id].seq;[v[a],v[b]]=[v[b],v[a]];},{pick:b});
  }
  function remove(i) {
    if(i<0 || i>=k.seq.length)return;
    const r=k.seq[i];hintRune=r;
    edit(s=>s.kits[id].seq.splice(i,1),{pick:-1,msg:'已拆下'+runes[r].name+'，可撤销'});
  }
  function setting(key,value) {edit(s=>s.kits[id][key]=value);}
  function install(r) {
    if(!allowed().includes(r))return;
    info(r);
    const existing=k.seq.indexOf(r);
    if(existing>=0) {chosen=existing;render();status('已装在第 '+(existing+1)+' 槽，可换位或拆下');return;}
    const reason=M.fit(id,k.depth,[...k.seq,r]);
    if(reason) {status(reason,'caution');return;}
    edit(s=>s.kits[id].seq.push(r),{pick:k.seq.length});
    const note=d.history.at(-1);
    if(note.note!=='OK') status(warnInfo(note),'caution');
    else status('已装入'+runes[r].name+'　·　热 '+d.load+'　·　加速消耗 '+d.cost+' 秒 / 秒');
  }
  function act(action,v) {
    const n=Number(v);
    switch(action) {
      case 'switch':
        edit(s=>M.focus(s,v),{reset:true});
        break;
      case 'wear':
        edit(s=>s.kits[v].wear=!s.kits[v].wear);
        break;
      case 'power':
        if(!d.attached) {setting('wear',true);break;}
        if(!k.sec) {timeModal();break;}
        setting('on',!k.on);break;
      case 'enchant':setting('ench',!k.ench);break;
      case 'depth': {
        const problem=M.fit(id,n,k.seq);
        if(problem) {status(problem,'caution');break;}
        setting('depth',n);break;
      }
      case 'slot':
        if(chosen<0 || chosen===n) {chosen=chosen===n?-1:n;hintRune=k.seq[n];render();}
        else exchange(chosen,n);
        break;
      case 'empty':
        category='all';needle='';chosen=-1;render();$('warehouse').scrollIntoView({block:'nearest'});
        status('在模块仓点一枚未安装的模块，依次填入下一个空槽。');break;
      case 'left':exchange(chosen,chosen-1);break;
      case 'right':exchange(chosen,chosen+1);break;
      case 'install':install(v);break;
      case 'remove':remove(n);break;
      case 'clear':hintRune='';edit(s=>s.kits[id].seq=[],{pick:-1,msg:'本件已清空，可撤销'});break;
      case 'undo':revert(true);break;
      case 'redo':revert(false);break;
      case 'filter':category=v;hintRune='';render();break;
      case 'resetSearch':needle='';category='all';hintRune='';render();break;
      case 'tab':tab=v;drawAnalysis();break;
      case 'inspectSteps':
        tab='trace';drawAnalysis();$('analysis').scrollIntoView({block:'nearest'});break;
      case 'bill':billAll=v==='all';drawAnalysis();break;
      case 'recipe':recipe(v);break;
      case 'samples':samples();break;
      case 'sample':dismiss();edit(s=>M.apply(s,M.examples[n]),{reset:true,msg:'已套用「'+M.examples[n].title+'」，可撤销'});break;
      case 'help':explainHelp();break;
      case 'time':timeModal();break;
      case 'clock':
        $('seconds').value=n===0?0:Math.min(86400,Math.max(0,Math.floor($('seconds').valueAsNumber||0))+n);validateTime();break;
      case 'confirmTime': {
        const sec=$('seconds').valueAsNumber;
        if(!Number.isInteger(sec)||sec<0||sec>86400)break;
        dismiss();edit(s=>{s.kits[id].sec=sec;if(!sec)s.kits[id].on=false;});break;
      }
      case 'rank':rankDialog();break;
      case 'applyRank':if(pending){dismiss();edit(s=>s.kits[id].seq=[...pending],{pick:-1,tabs:'trace',msg:'已应用新顺序，可撤销'});}break;
      case 'archive':showArchive();break;
      case 'record': {
        const value=$('saveName').value.trim().slice(0,40);
        if(!value){$('saveName').focus();return;}
        archive.unshift({name:value,code:M.encode(state)});
        const ok=saveArchive();$('saveName').value='';$('saveName').placeholder=ok?'方案已保存，可继续新建':'仅本页暂存，请另存文本';break;
      }
      case 'load':
        dismiss();edit(s=>Object.assign(s,M.decode(archive[n].code)),{reset:true,msg:'已载入方案，可撤销'});break;
      case 'forget':
        modal('删除本机方案',`<p>确定删除「${safe(archive[n].name)}」？当前正在编辑的配装不受影响。</p>
          <div class="actions">${btn('archive','','取消','secondary')}${btn('confirmForget',n,'删除方案','secondary remove')}</div>`);break;
      case 'confirmForget':archive.splice(n,1);saveArchive();break;
      case 'share':sharing();break;
      case 'copy':copyCode();break;
      case 'file':textFile();break;
      case 'image':imageFile().catch(()=>{if($('copyState'))$('copyState').textContent='未能绘图，请保存文本。';});break;
      case 'chooseFile':$('fileInput').click();break;
      case 'import':{
        try {
          const s=M.decode($('inCode').value);dismiss();edit(t=>Object.assign(t,s),{reset:true,msg:'导入成功，可撤销'});
        }catch{inspectImport();}
        break;
      }
      case 'cancel':dismiss();break;
    }
  }
  $('brandArt').innerHTML=art('gear_socket',42);
  $('headerTools').innerHTML=
    btn('help','',icon('help')+'<span>玩法说明</span>','head-help','玩法说明')+
    btn('archive','',icon('save')+'<span>方案簿</span>','secondary','保存与管理方案')+
    btn('share','',icon('share')+'分享<span>与导入</span>','primary-btn','分享与导入');
  $('closeModal').innerHTML=icon('close');
  document.addEventListener('click',event=>{
    const button=event.target.closest('button[data-act]');
    if(button&&!button.disabled)act(button.dataset.act,button.dataset.v);
    if(event.target===$('dialog')) {
      const b=$('dialog').getBoundingClientRect();
      if(event.clientX<b.left||event.clientX>b.right||event.clientY<b.top||event.clientY>b.bottom)dismiss();
    }
  });
  document.addEventListener('contextmenu',event=>{
    const button=event.target.closest('.slot[data-act=slot]');
    if(button) {event.preventDefault();remove(+button.dataset.v);}
  });
  for(const eventName of ['mouseover','focusin'])document.addEventListener(eventName,e=>{
    const b=e.target.closest('[data-act=install]');
    if(b && hintRune!==b.dataset.v && (eventName==='focusin'||matchMedia('(hover:hover)').matches))info(b.dataset.v);
  });
  document.addEventListener('input',e=>{
    if(e.target.id==='search') {needle=e.target.value;hintRune='';updateRunes();}
    if(e.target.id==='seconds')validateTime();
    if(e.target.id==='inCode')inspectImport();
  });
  document.addEventListener('change',async e=>{
    if(e.target.id==='goal')calculate();
    if(e.target.id==='fileInput') {
      const file=e.target.files[0];if(!file)return;
      const token=dialogTick;
      try {
        if(file.size>65536)throw Error();
        const content=await file.text();
        if(dialogTick===token && $('inCode')){$('inCode').value=content;inspectImport();}
      }catch {
        if(dialogTick===token && $('importStatus')) {
          $('inCode').value='';inspectImport();$('importStatus').textContent='请使用配装台导出的小型文本文件。';
        }
      }
    }
  });
  document.addEventListener('keydown',e=>{
    if(e.key==='Enter'&&e.target.id==='saveName'){e.preventDefault();act('record','');return;}
    if(e.key==='Enter'&&e.target.id==='seconds'){e.preventDefault();act('confirmTime','');return;}
    if($('dialog').open||e.target.matches('input,textarea,select'))return;
    const key=e.key.toLowerCase();
    if((e.ctrlKey||e.metaKey) && ['z','y'].includes(key)){e.preventDefault();revert(key==='z'&&!e.shiftKey);}
    else if(e.key==='Escape' && chosen>=0){chosen=-1;render();}
    else if(e.key==='Delete' && chosen>=0)remove(chosen);
  });
  document.addEventListener('dragstart',e=>{
    const b=e.target.closest('[data-act=slot]');if(!b)return;
    drag=+b.dataset.v;e.dataTransfer.effectAllowed='move';e.dataTransfer.setData('text/plain',runes[k.seq[drag]].name);
  });
  document.addEventListener('dragover',e=>{
    const b=e.target.closest('[data-act=slot]');if(drag===null||!b)return;
    e.preventDefault();e.dataTransfer.dropEffect='move';b.classList.add('over');
  });
  document.addEventListener('dragleave',e=>e.target.closest('[data-act=slot]')?.classList.remove('over'));
  const endDrag=()=>{drag=null;document.querySelectorAll('.slot.over').forEach(el=>el.classList.remove('over'));};
  document.addEventListener('drop',e=>{
    const b=e.target.closest('[data-act=slot]');
    if(drag!==null&&b){e.preventDefault();exchange(drag,+b.dataset.v);}endDrag();
  });
  document.addEventListener('dragend',endDrag);
  $('dialog').addEventListener('cancel',()=>{dialogTick++;});
  render();if(storageTip)status(storageTip,'caution');
}
