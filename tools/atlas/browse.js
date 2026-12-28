const aliases={
 time_sand:'时砂 沙', moon_lens:'月亮 鏡片', space_coil:'铜线', brass_plate:'黄铜板', time_diamond:'时钻 小时',
 second_producer:'秒级 集时器 mB', minute_producer:'分级 集时器 mB',
 chronoplasm_bucket:'mb 时间液', time_altar:'祭坛 仪式 魔法', pedestal:'底座 供品',
 chronostice:'花朵 种植',chronostice_petals:'花瓣 采集', liber:'主线 时之书',astrolabe:'曙光 晚潮 静夜 星象 观星',
 echo_seal:'回声卫士',umbra_seal:'无影列车长',abyss_seal:'守夜人',star_loom:'织星',
 spindle:'耦合器 蓝图',distiller:'塔 蓝图',rift_miner:'采矿机 蓝图',clock_tower:'塔 蓝图'
};
const clean=s=>s.toLowerCase().replace(/[\s·_./:~\-]/g,'');
const titleIndex={},useIndex={};
for(const k of allKeys){
 const attrs=[nm(k),id(k),series(k),aliases[k]||'',DB.power[k]?'FE 发电 供能 燃料':'',DB.fluid[k]?'mB 集时产液':''];
 for(const r of byOut[k]||[])attrs.push(label(r),r.id,tabs[r.t]);
 for(const note of DB.extra[k]||[])attrs.push(note[0]);
 titleIndex[k]=clean(attrs.join(' '));
 useIndex[k]=(byOut[k]||[]).map(r=>[r,clean(keys(r.mat).map(a=>nm(a)+' '+id(a)).join(' '))]);
}
let filter='all', searchResults=[], currentItem='', currentMode='home';
const filters={all:'全部',craft:'工作台',mill:'加工',rite:'仪式',wild:'采集',pin:'星标'};
function updateSidebar(resetScroll=false){
 const words=$('#q').value.trim().split(/\s+/).map(clean).filter(Boolean);
 const byUse=$('#uses').checked;
 $('#filters').innerHTML=entries(filters).map(([k,t])=>ubtn(t,'filter',`data-key="${k}" aria-pressed="${filter===k}"`,'filt')).join('');
 searchResults=[];
 for(const k of order){
   if(filter==='pin'&&!memo.pins.includes(k))continue;
   if(filter==='wild'&&!isWild(k))continue;
   const picking=['craft','mill','rite'].includes(filter);
   const rows=useIndex[k].filter(([r])=>!picking||r.t===filter);
   if((picking||byUse)&&!rows.length)continue;
   const hit=rows.find(([r,str])=>words.every(q=>str.includes(q)));
   if(byUse?!hit:!words.every(q=>titleIndex[k].includes(q)))continue;
   const choice=byUse?hit[0]:rows.find(([r])=>words.length&&words.every(q=>clean(label(r)+r.id).includes(q)))?.[0]||rows[0]?.[0];
   searchResults.push({k,r:choice});
 }
 if(!byUse&&words.length){
    const score=k=>[clean(nm(k)),clean(k)].some(p=>p===words.join(''))?0:clean(nm(k)).includes(words.join(''))?1:2;
    searchResults.sort((a,b)=>score(a.k)-score(b.k));
 }
 $('#matches').textContent=searchResults.length+' 项';
 $('#hits').innerHTML=searchResults.map(({k,r})=>{
  const info=byUse||['mill','rite','craft'].includes(filter)?label(r):series(k);
  return `<a class="hit ${currentItem===k?'active':''}" href="${r?route(r):'#item/'+k}" data-key="${k}">
  <span class="hiticon">${icon(k,28)}</span><span><b>${nm(k)}${memo.pins.includes(k)?' <em>★</em>':''}</b><small>${info}</small></span>
  ${(byOut[k]?.length||0)>1?'<span class="variants">'+byOut[k].length+' 式</span>':symbol('right',13)}
  </a>`}).join('')||`<div class="empty"><b>${filter==='pin'?'还没有匹配的星标':'没有找到对应物品'}</b><p>${filter==='pin'?'点物品页右上角的星星可收藏。':byUse?'可尝试只搜一种原料，或取消按原料找产物。':'可以换用简短的中文名，或清除筛选。'}</p>${ubtn('清除筛选','reset')}</div>`;
 if(resetScroll)$('#hits').scrollTop=0;
}
function focusSearch(){
 if(matchMedia('(max-width: 900px)').matches){
  document.body.classList.add('drawer'); $('#drawerbtn').setAttribute('aria-expanded','true');
  $('.page').inert=true;
 }
 $('#q').focus();$('#q').select();
}
function closeSearch(){
 if(document.body.classList.contains('drawer')){
  document.body.classList.remove('drawer');$('#drawerbtn').setAttribute('aria-expanded','false');
  $('.page').inert=false;
  if($('#aside').contains(document.activeElement))$('#drawerbtn').focus({preventScroll:true});
 }
}
function hitReset(){
 $('#q').value='';$('#uses').checked=false;filter='all';updateSidebar(true);
}
function homePage(){
 const starter=[
 ['01','铁镐先行','在 Y 0 至 66 找时砂矿。用紫水晶碎片与时之砂做时之晶体，黄铜压板和空间线圈留作机件。',['time_sand','time_crystal','brass_plate','space_coil']],
 ['02','观测曙光','露天白昼调好三环，记录曙光。时流祭坛四周各隔一格放基座，用时钟引出「第一束光」。',['astrolabe','time_altar','pedestal','moon_lens']],
 ['03','双路供能','月相透镜先做日冕或秒级集时器。燃机放燃料，流体与 FE 一同接入机器，磨制空之尘后再辊压。',['sundial','second_producer','space_producer_0','conduit','time_pulverizer','alloy_press']],
 ['04','向星轨深处','织星机制作时锭。先准备结构件与第一枚星核，再搭时轴耦合器。从永恒之心倒查终点的三条路线。',['star_loom','chrono_ingot','star_core','spindle','eternity']]
 ];
 const quick=[['craft','book',rowsByType.craft.length],['mill','forge',rowsByType.mill.length],['rite','altar',rowsByType.rite.length],['wild','port',keys(DB.extra).length]];
 return `<section class="hero sky">
   <div class="intro"><div class="kicker"><i></i>第十三刻　·　工艺卷</div>
    <h1>从时之砂<span>，</span><br>到永恒之心</h1>
    <p>循着矿脉与星象，让时间在工坊中流动。</p>
    <a href="#item/time_sand" class="btn primary">寻找时之砂 ${symbol('right')}</a>
   </div>
   <a class="artlink" href="#frames/distiller" aria-label="岁月蒸馏塔逐层蓝图"></a>
 </section>
 <div class="quick">${quick.map(([k,it,n])=>`<a href="#index/${k}"><i aria-hidden="true" class="folio ${it}"></i><span><b>${tabs[k]}</b><small>${n} ${k==='wild'?'项':'式'}</small></span>${symbol('right',15)}</a>`).join('')}</div>
 <div class="homecols"><section>${titleRow('第一座工坊','<span class="muted">入门顺序</span>')}
 <div class="flow">${starter.map(([n,t,p,links])=>`<div class="step"><span>${n}</span><div><h3>${t}</h3><p>${p}</p>${shortLinks(links)}</div></div>`).join('')}</div>
 </section>
 <section>${titleRow('装配蓝图')}
 <a class="frontmodel sky" href="#frames/distiller" aria-label="岁月蒸馏塔逐层蓝图">
    ${ornament()}${scene('distiller',{hero:true})}
    <span>岁月蒸馏塔　·　逐层查看 ${symbol('right',14)}</span>
 </a>
 ${titleRow('工坊旁注')}
 <div class="sidebarbox"><h3>三种时间，分开算</h3>
 <p>${symbol('time')} <b>生命秒数</b>　支付仪式与旅行。余额须另留 1 秒。</p>
 <p>${symbol('fluid')} <b>时间流体</b>　以 mB 计，集时器与日冕供应。</p>
 <p>${symbol('fe')} <b>空间能</b>　以 FE 计，由燃机或节拍器供应。</p>
 ${shortLinks(['time_fragment','chronoplasm_bucket','metronome'])}</div>
 <div class="sidebarbox"><h3>从用途反查</h3>
 <p>手上有材料却不知能做什么？在索引勾选「按原料找产物」，或点进物品页看全部去向。</p>
 ${ubtn('试试查「时之砂」','sample','','btn')}</div>
 <div class="sidebarbox"><h3>备料单怎么用</h3><p>在配方旁调整批数并加入备料单。按需拆分中间件，共用原料会自动合并，余量单列。</p>
 <a class="btn" href="#plan">查看备料单 ${symbol('right',14)}</a></div>
 </section></div>`;
}
function indexPage(t,section){
 if(!has(tabs,t))t='mill';
 const list=rowsByType[t];
 let grouped={};
 if(t==='wild'){
   for(const k of keys(DB.extra)) {
     let g=['timesand_ore','deep_time_ore','void_ore','time_sand','time_diamond','void_crystal','chronostice','chronostice_petals','time_fragment'].includes(k)?'野外采集':
       ['hourglass_1','hourglass_2','time_crystal','spectacles','backtrack_compass','wristwatch','grand_watch','fate_pocket_watch'].includes(k)?'宝箱与交易':
       ['chrono_ingot','void_pearl','star_core','midnight','eternity'].includes(k)?'试炼与挑战':'随身与现场';
     (grouped[g]??=[]).push(k);
   }
 }else for(const r of list){
   let group=t==='mill'?nm(r.station):t==='rite'?names[r.sign]:r.out.startsWith('module_')?'刻盘模块':r.out.startsWith('gear_')?'刻盘装备':has(byStation,r.out)||has(F,r.out)||has(DB.fluid,r.out)||has(DB.power,r.out)?'设备与能源':r.loose?'无序合成':'材料与器物';
   (grouped[group]??=[]).push(r);
 }
 const cats=keys(grouped),chosen=cats[Number(section)];
 return crumb(tabs[t])+`<div class="title withseal"><i aria-hidden="true" class="folio ${({craft:'book',mill:'forge',rite:'altar',wild:'port'})[t]}"></i><div><h1>工艺索引</h1><p>${t==='wild'?'从矿层、战利品、村民交易与现场转化找第一份原料。主线奖励也会列在物品页。':'选择产物查看配方，点击原料可继续追溯。'}</p></div></div>
 <div class="subnav">${entries(tabs).map(([a,b])=>`<a href="#index/${a}" class="${t===a?'on':''}">${b}</a>`).join('')}</div>
 <div class="flex picks"><a class="tag ${chosen?'':'on'}" href="#index/${t}">全部 · ${t==='wild'?keys(DB.extra).length:list.length}</a>
 ${cats.map((a,i)=>`<a href="#index/${t}/${i}" class="tag ${chosen===a?'on':''}">${a} · ${grouped[a].length}</a>`).join('')}</div>
 ${t==='mill'&&!chosen?'<div class="notebox"><p>供能与辅助设备</p>'+shortLinks(['second_producer','space_producer_0','conduit','time_binder','relay_station','time_shop','clock_tower'])+'</div>':''}
 ${entries(grouped).map(([title,rows],i)=>{
   if(chosen&&title!==chosen)return '';
   const link=t==='mill'?itemLink(rows[0].station):t==='rite'?`<a href="#chart/${rows[0].sign}" class="btn">观测${title} ${symbol('right',14)}</a>`:'';
   return titleRow(title+' · '+rows.length,link)+(t==='wild'?`<div class="results">${rows.map(k=>`<a href="#item/${k}" class="result">${icon(k,32)}<span><b>${nm(k)}</b><small>${DB.extra[k][0][0]}</small></span>${symbol('right',14)}</a>`).join('')}</div>`:cards(rows));
 }).join('')}`;
}

let runs=1, selected=null, flowSource='minute_producer', powerSource='space_producer_1';
function slot(k,n=1,cls='',caption=''){
 if(!k)return '<span class="slot blank" aria-hidden="true"></span>';
 const msg=nm(k)+(n>1?' × '+n:'')+(caption?' · '+caption:'');
 return `<a href="#item/${k}" class="slot ${cls}" data-hover="${msg}" aria-label="${msg}">${icon(k,36)}${n>1?'<b>'+n+'</b>':''}</a>`;
}
function craftBoard(r){
 return `<div class="craftboard">
 <div class="matrix">${r.slots.map(k=>slot(k,1,r.empty.includes(k)?'mustEmpty':'',r.empty.includes(k)?'必须取空储时':'')).join('')}</div>
 <span>${symbol('right',27)}</span>${slot(r.out,r.n,'output')}</div>
 <p>${r.loose?'无序合成。备齐所示材料即可，摆放位置不限。':'有序合成。照图保持相对位置，空格不放材料。'}</p>`;
}
function millBoard(r){
 return `<div class="machine">
 <div class="feed">${entries(r.mat).map(([k,n],i)=>`<div><small>${i?'B':'A'}</small>${slot(k,n)}</div>`).join('')}</div>
 ${symbol('right',22)}<div class="engine">${slot(r.station,1,'station')}<small>${cnum(r.ticks/20)} 秒</small></div>${symbol('right',22)}${slot(r.out,r.n,'output')}</div>
 <p>${keys(r.mat).length>1?'按 A、B 顺序放入两个输入槽，两份都要消耗。':'原料放在第一个输入槽，第二槽留空。'}${r.station==='reverse_furnace'?'先选「'+modes[r.mode]+'」，中途切换会清空进度。':''}</p>`;
}
function altarBoard(r){
 const cells=Array.from({length:25},(_,i)=>{
   const n=[2,14,22,10].indexOf(i);
   return i===12?slot('time_altar',1,'station','祭坛核心'):n>=0?slot(r.ring[n],1,'offer','一份供物放在时砂基座'):'<span></span>';
 });
 return `<div class="ritual"><div class="ritemat">${cells.join('')}</div>
 <div class="focus"><small>手持</small>${slot(r.hand)}${symbol('right',15)}${slot(r.out,r.n,'output')}<small>产物</small></div></div>
 <p>四个正方向各隔一格放基座，与祭坛同高。图中四份供物可互换位置。</p>`;
}
function millEta(r){
 const t= Math.max(Math.ceil(r.mb/DB.fluid[flowSource])*20,Math.ceil(r.fe/DB.power[powerSource]));
 return `<b>至少 ${duration(t/20)}</b> <span>约 ${duration(t/20+r.ticks/20)} 出第一批</span>`;
}
function estimate(r){
 const options=(d,k)=>entries(d).map(([e,v])=>`<option value="${e}" ${e===k?'selected':''}>${nm(e)} · ${cnum(v)} ${d===DB.fluid?'mB/秒':'FE/刻'}</option>`).join('');
 return `<details class="estimate"><summary>空罐开机要等多久 <small>试算首批</small></summary>
 <div class="fieldpair"><label>时间流体<select id="supply">${options(DB.fluid,flowSource)}</select></label><label>空间能<select id="power">${options(DB.power,powerSource)}</select></label></div>
 <p id="eta">${millEta(r)}</p>
 <p>按两台设备同时稳定供应、每秒 20 刻估算。集时按整秒产出，燃机须有燃料，日冕须晴昼露天。未计管道限速、转运间隔、月相和领域加速。</p>
 ${shortLinks(['conduit','metronome','clock_tower'])}</details>`;
}
function totals(r,n){
 return `<div class="bill">${entries(r.mat).map(([k,c])=>itemLink(k,c*n,'billrow')).join('')}</div>
 ${r.t==='mill'?`<div class="metrics">${displayMoney('fluid',r.mb*n,'mB','时间流体')+displayMoney('fe',r.fe*n,'FE','空间能')+displayMoney('time',r.ticks*n/20,'秒','加工时长')}</div>`:r.t==='rite'?`<div class="metrics">${displayMoney('time',r.life*n,'秒','原价')+displayMoney('fluid',Math.floor(r.life*3/4)*n,'秒','同调后')}</div>`:''}
 <p class="summary">${n} 批${r.station==='paradox_furnace'?'成功时最多':'共得'} <strong>${cnum(n*r.n)}</strong> × ${nm(r.out)}</p>`;
}
function recipePanel(r,rows){
 const warnings=[];
 if(r.empty?.length)warnings.push('需取空储时的物品为 '+r.empty.map(nm).join('、')+'。普通右击先取回余额，橙框标出所需空容器。');
 if(r.station==='paradox_furnace')warnings.push('每次独立有 20% 的概率仅得到 3 枚铁粒，照常消耗全部原料和能量。每次开机前都要清空产物槽。');
 if(has(r.mat,r.out))warnings.push('先备好 '+r.mat[r.out]+' × '+nm(r.out)+' 作为种料。下方按总产量统计，每批净增 '+(r.n-r.mat[r.out])+' 份。');
 if(r.t==='rite')warnings.push('先记录'+names[r.sign]+'，同调后每次花费按原价的 3/4 向下取整。余额另留 1 秒。核心上方通天，同一人放好四份供物，再手持中心材料右击祭坛。');
 let connects='';
 if(r.t==='mill')connects=`<div class="flex">${itemLink(r.station)}${has(F,r.station)?'<a class="btn" href="#frames/'+r.station+'">搭建蓝图 '+symbol('frames')+'</a>':''}</div>`;
 if(r.t==='rite')connects=`<div class="flex">${itemLink('time_altar')+itemLink('pedestal',4)}<a class="btn" href="#chart/${r.sign}">${names[r.sign]}观测 ${symbol('chart')}</a></div>`;
 return `${rows.length>1?`<div class="flex picks variantsel">${rows.map(x=>{
    const duplicate=rows.some(y=>y!==x&&label(x)===label(y));
    return `<a href="${route(x)}" class="tag ${x===r?'on':''}">${label(x)}${duplicate?' · '+nm(keys(x.mat)[0]):''} × ${x.n}</a>`;
 }).join('')}</div>`:''}
 <section class="paper recipe">
 <div class="formula">
   <div class="formulahead"><h3>${label(r)}</h3><small>单批图示</small></div>
   <div class="board">${r.t==='craft'?craftBoard(r):r.t==='mill'?millBoard(r):altarBoard(r)}</div>
   ${connects}
 </div>
 <div class="amounts"><div class="row end"><h3>所需材料</h3><div class="counter">
 <button data-act="menos" aria-label="减少一批">−</button><input id="runs" type="number" min="1" max="99999" aria-label="批数" value="${runs}" inputmode="numeric"><button data-act="more" aria-label="增加一批">＋</button><span>批</span>
 </div></div>
 <div id="bill">${totals(r,runs)}</div>
 ${ubtn(symbol('plus')+'加入备料单','addRecipe','','btn primary wide')}
 </div>
 ${warnings.length?'<div class="cautions">'+warnings.map(violet).join('')+'</div>':''}
 ${r.t==='mill'?estimate(r):''}
 </section>`;
}
function updateRuns(n,type=false){
 if(!selected)return;
 runs=limit(n,1,99999);
 if(!type)$('#runs').value=runs;
 $('#bill').innerHTML=totals(selected,runs);
}
function advice(k){
 let bits=[];
 if(DB.info[k])bits.push(DB.info[k]);
 if(has(DB.capacities,k))bits.push('储时上限 '+duration(DB.capacities[k])+'。潜行右击存入，普通右击取回。可在时间同步器中绑定普通耐久工具。');
 if(has(DB.fluid,k)&&k!=='sundial')bits.push('基础产量 '+cnum(DB.fluid[k])+' mB / 秒。'+(k==='second_producer'?'可在室内运行。':'夜间露天随月相增产，最高加成 50%。')+' 用空桶取出或接入双相导管。');
 if(has(DB.power,k))bits.push('基础产量 '+cnum(DB.power[k])+' FE / 刻。节流模式只烧燃料。增压每刻至多消耗 1 mB，过载至多 100 mB，每 1 mB 可额外压缩 20 刻燃料。');
 if(k.startsWith('module_'))bits.push(DB.info.inlay);
 if(k.startsWith('gear_')&&!I[k].tip)bits.push(DB.info.gear);
 if(byStation[k]&&!['time_altar','pedestal'].includes(k))bits.push('先备齐整批时间流体和空间能。红石会暂停机器，原料和能耗在完成时扣除。');
 return bits.filter(Boolean);
}
function deviceNotes(k){
 const side={
  time_binder:['同步器的三个模式','每次用 60 mB 和 1,200 FE，先清空输出槽。绑定时左格放普通耐久工具，右格放储时器，里面的时间会一起转入。解绑时右格留空，容器带余额退回。修复时换成受损工具和 1 份时之砂，最多修复 256 耐久。',keys(DB.capacities).concat('time_sand')],
  time_sand:['修理工具','在时间同步器的修复模式下，每份砂最多恢复 256 耐久，另需 60 mB 和 1,200 FE。',['time_binder']],
  conduit:['连接生产线','把集时器与燃机直接紧挨耗能机器，或用双相导管连接。排查时先撤掉红石信号，检查供给机停机、空燃料槽和满罐。',['sundial','minute_producer','space_producer_0','time_pulverizer']],
  relay_station:['两端都要供能','发送端占用一个频道，接收端使用对应频道。总共八对频道。一次发出整叠，接收端要能完整放下。两端合计消耗 720 mB 与 9,600 FE。',['conduit']],
  time_shop:['单笔上限','模式可切换为 5 分钟、15 分钟、1 小时或 4 小时。投入回收订单指定的无额外标签物资。若原料足够却不出售，检查单笔限价和主人状态。',['liber','conduit']],
  metronome:['用空手打拍子','连续两次有效点击相隔 17 至 23 刻可保持连击。每次增加一档，最多八档。用导管把 FE 引入加工设备。',['conduit','time_pulverizer']],
  rift_key:['三场试炼','回声卫士、无影列车长、守夜人依次对应三枚封印。首领奖励结算时，要在 48 格内存活并保持签约，另留意落地物品。',['echo_seal','umbra_seal','abyss_seal']]
 };
 if(has(DB.capacities,k))return '<div class="flex tech">'+itemLink('time_binder')+'</div>';
 if(has(DB.fluid,k)||has(DB.power,k))return '<div class="flex tech">'+itemLink('conduit')+itemLink('chronoplasm_bucket')+'</div>';
 if(!has(side,k))return '';
 const [title,text,links]=side[k];
 return titleRow(title)+`<div class="entry"><p>${text}</p>${shortLinks(links)}</div>`;
}
function itemPage(k,i){
 if(!has(I,k))return homePage();
 currentItem=k;
 const rows=byOut[k]||[];
 const r=rows.find(e=>e.idx===Number(i))||rows[0];
 selected=r;
 const notes=DB.extra[k]||[], rewards=DB.rewards[k]||[], uses=byInput[k]||[], output=byStation[k]||[], structures=byFrame(k);
 const extra=advice(k), tip=I[k].tip||'';
 const star=memo.pins.includes(k);
 const prefix=`<div class="crumb"><a href="#home">工艺图录</a>${symbol('right',12)}<span>${series(k)}</span></div>`;
 let nav=has(F,k)?`<a class="btn" href="#frames/${k}">${symbol('frames')}逐层蓝图</a>`:'';
 if(['astrolabe','pedestal','time_altar'].includes(k))nav+=`<a class="btn" href="#chart/0">${symbol('chart')}观星助手</a>`;
 if(notes.length&&r)nav+=ubtn('获取线索','jump','data-key="where"');
 if(output.length)nav+=ubtn('可做 '+output.length+' 式','jump','data-key="processing"');
 if(uses.length)nav+=ubtn('查看用途 '+uses.length,'jump','data-key="usage"');
 const supp=notes.map(([t,p,links])=>`<div class="entry"><h3>${t}</h3><p>${p}</p>${shortLinks(links)}</div>`).join('');
 const award=rewards.length?`<details class="awards"><summary>主线奖励 <small>${rewards.length} 处</small></summary>${rewards.map(([c,t,n])=>`<p>${c} · ${t}<strong>× ${n}</strong></p>`).join('')}</details>`:'';
 return prefix+`<div class="identity"><span class="seal">${icon(k,54)}</span>
 <div><h1>${nm(k)}</h1><code>${id(k)}</code></div>
 ${ubtn(symbol('star',23),'pin',`data-key="${k}" aria-label="收藏${nm(k)}" aria-pressed="${star}"`,'pin')}</div>
 ${tip?'<p class="lead">'+tip+'</p>':''}
 <div class="flex shortcuts">${nav}${ubtn(symbol('plus')+' 按件备料','addItem',`data-key="${k}"`,'btn subtle')}</div>
 ${r?titleRow('制作配方',rows.length>1?'<small>'+rows.length+' 条路线</small>':'')+recipePanel(r,rows):''}
 ${extra.length?'<div class="notebox">'+extra.map(t=>'<p>'+t+'</p>').join('')+'</div>':''}
 ${notes.length||rewards.length?'<div id="where">'+titleRow('获取线索')+'<div class="entries">'+supp+'</div>'+award+'</div>':''}
 ${deviceNotes(k)}
 ${k.includes(':')&&!notes.length&&!rows.length?'<p class="lead">这是原版物品。图录仅列第十三刻新增的来源和用途。</p>':''}
 ${output.length?'<div id="processing">'+titleRow('在此制作 · '+output.length)+cards(output)+'</div>':''}
 ${uses.length?'<div id="usage">'+titleRow('作为原料 · '+uses.length)+cards(uses)+'</div>':''}
 ${structures.length?titleRow('装配用途')+'<div class="results">'+structures.map(a=>`<a class="result" href="#frames/${a}">${icon(a,32)}<span><b>${nm(a)}</b><small>使用 ${F[a].mat[k]} × ${nm(k)}</small></span>${symbol('frames')}</a>`).join('')+'</div>':''}
 ${k==='liber'?shortLinks(['astrolabe','time_sand','time_fragment']):''}`;
}
