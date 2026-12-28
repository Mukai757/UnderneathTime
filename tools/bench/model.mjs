// The numerical core stays free of DOM APIs. build.mjs inlines this same function in the HTML.
export function create(data) {
  const { runes, gear, items } = data;
  const mounts = Object.keys(gear), keys = Object.keys(runes);
  const alphabet = 'ABCDEFGHIJKLMNOPQRSTUVWXYZ01234567';
  const armours = mounts.filter(id=>gear[id].family==='armour');
  const examples = [
    ['pickaxe','回热循环',0,'overclock inversion loop','把超频产生的热量反转，再重放一次。'],
    ['pickaxe','先冷后热',0,'inversion overclock loop','反转提前一格，看看空转怎样改变耗时。'],
    ['pickaxe','断尾轻装',0,'overclock regrow reversal','借用超频的 34% 强度，保留回溯的被动收益。'],
    ['pickaxe','整面开采',1,'crush stability heat width copy transport','稳定隔开粉碎和热能。复制增广，开出 3×3 的平面。'],
    ['pickaxe','四槽强芯',2,'amplify overclock inversion width','先升级八槽。强化把超频的热和反转的吸收上限都提升到 12。'],
    ['pickaxe','立体寻矿',2,'width copy byproduct overclock inversion loop regrow transport','连采、转热和传输并用。预留足够储时支付每个方块的费用。'],
    ['sword','初次出城',0,'greed combo rift','贪婪为刻盘补时，连击需要持续命中敌怪。'],
    ['sword','刃上双星',1,'greed combo rift stability aura loop','用稳定隔开裂缝和力场。留意循环开头的冲突。'],
    ['sword','相斥试验',0,'greed challenge loop','两个冲突模块先后登场。试着在中间放入稳定。'],
    ['sword','满弦斩击',2,'overclock combo inversion copy execution rift stability loop','对照连击首击和十层倍率，留意追击费用。'],
    ['void_dagger','潜影',0,'execution overclock inversion regrow','跃迁靠匕首本身。超频负责提升近战倍率。'],
    ['rift_dagger','迟滞回声',1,'combo corrosion rift copy regrow inversion','缓慢和疲劳来自匕首，腐蚀再令敌怪虚弱。'],
    ['helmet','星夜寻路',0,'lantern haste static_time stability','潜行时照明，开采时急迫。稳定抵消前三点热。'],
    ['chestplate','牵星',1,'convert stability shield magnet inversion regrow','用稳定分隔转化与护盾。磁力按实际牵引计费。'],
    ['leggings','守时',0,'preservation copy evade static_time','常驻的保存减轻死亡损失，加速后有机会闪避投射物。'],
    ['boots','轻步',0,'jump speed knowledge stability','潜行起跳，疾跑加速，潜行拾取的经验可转为储时。']
  ].map(([id,title,depth,seq,note])=>({id,title,depth,seq:seq.split(' '),note}));
  const limit = (depth,seq) => (4+2*depth)/(seq.includes('amplify')?2:1);
  const roundHeat = n => Math.min(36,Math.ceil(Math.max(0,n)-1e-6)) || 0;
  const grade = n => n>0?Math.max(1,Math.floor(n+1e-6)):0;
  const maxLevel = r => r==='inversion'?8:r==='preservation'?4:3;
  const dim = id => ({ blade:'近战倍率', pickaxe:'挖掘倍率', armour:'单件减伤' })[gear[id].family];
  const whole = (v,min,max) => Number.isInteger(v) && v>=min && v<=max;
  const fit = (id,depth,seq) => {
    if (!Object.hasOwn(gear,id) || !whole(depth,0,2) || !Array.isArray(seq)) return '装备或槽位规格错误';
    if (new Set(seq).size!==seq.length) return '同一件装备不能安装两枚相同模块';
    if (seq.some(r=>!Object.hasOwn(runes,r) || !runes[r].accepts.includes(id))) return '存在与这件装备不兼容的模块';
    const max=limit(depth,seq);
    if (seq.length>max) return (seq.includes('amplify')?'强化后共 '+max+' 槽，强化本身也占一槽。':'只有 '+max+' 个槽位。')+
      '请先拆下 '+(seq.length-max)+' 枚模块'+(seq.length<=(seq.includes('amplify')?4:8)?'或扩槽':'')+'。';
    return '';
  };
  function run(seq,ench=false,pieces=0,trace=true) {
    const factor=seq.includes('amplify')?3:1;
    const prefix=[],active=new Set(),raw={},history=[];
    let last=[],heat=0,skips=0,empty=0,coldCount=0;
    for(let slot=0;slot<seq.length;slot++) {
      const rune=seq[slot];
      let current;
      switch(rune) {
        case 'copy': current=last;break;
        case 'regrow': current=last.map(op=>({...op,p:op.p*.34,h:0}));break;
        case 'loop': current=prefix.slice();break;
        case 'amplify': current=[];break;
        default: current=[{r:rune,p:factor,h:runes[rune].heat*factor,source:slot}];
      }
      const from=heat;
      const ops=trace?[]:null;
      let blocked=0,cold=false;
      for(const op of current) {
        const {r,p,h}=op,other=runes[r].opposite,before=heat,prev=raw[r]||0;
        let status='OK';
        if (other && active.has(other)) {
          blocked++;status='CONFLICT';
        } else if (r==='stability') {
          heat=Math.max(0,heat-3*p);active.clear();
        } else if (r==='inversion') {
          const count=Math.min(heat,4*p);
          if (count<=0) {cold=true;status='COLD';coldCount++;}
          heat-=count;raw[r]=prev+count;
        } else {
          heat+=h;raw[r]=prev+p;active.add(r);
        }
        if(trace) ops.push({...op,before,after:heat,status,add:(raw[r]||0)-prev});
      }
      const note=!current.length?(rune==='amplify'?'OK':'NO_SOURCE'):
        blocked===current.length?'CONFLICT':blocked>0?'PARTIAL':cold&&current.length===1?'COLD':'OK';
      skips+=blocked;
      if(note==='NO_SOURCE') empty++;
      if(trace) history.push({slot,rune,ops,from,to:heat,out:roundHeat(heat),note});
      prefix.push(...current);
      last=current;
    }
    const levels={},grades={};
    for(const r of Object.keys(raw)) if(raw[r]>0) {
      levels[r]=Math.min(raw[r],maxLevel(r));grades[r]=grade(levels[r]);
    }
    const over=levels.overclock||0,inv=levels.inversion||0;
    const blade=1.4+.20*over+.08*inv, pickaxe=1.4+.45*over+.14*inv, armour=.20+.025*over+.01*inv;
    const load=roundHeat(heat),damp=Math.min(2,Math.max(0,Math.floor(pieces/2)));
    const base=ench?2:1,cost=base+Math.max(0,load-damp);
    return {factor,steps:prefix.length,heat,load,damp,base,cost,raw,levels,grades,blade,pickaxe,armour,history,skips,empty,coldCount};
  }
  function kit(sample) {
    return { depth:sample.depth,seq:[...sample.seq],ench:false,on:true,sec:3600,wear:false };
  }
  function fresh() {
    const kits={};
    for(const id of mounts) kits[id]=kit(examples.find(s=>s.id===id));
    return {focus:'pickaxe',hand:'pickaxe',kits};
  }
  function focus(state,id) {
    state.focus=id;
    if(armours.includes(id)) state.kits[id].wear=true;
    else state.hand=id;
  }
  function apply(state,sample) {
    state.kits[sample.id]=kit(sample);
    focus(state,sample.id);
  }
  function outfit(state) {
    const worn=armours.filter(id=>state.kits[id].wear),pieces=worn.length;
    const selected=[state.hand,...worn];
    const devices={};
    let total=0,remaining=1,preserve=0,still=0;
    for(const id of mounts) {
      const k=state.kits[id],attached=selected.includes(id);
      const enabled=attached && k.on && k.sec>0;
      const c=run(k.seq,k.ench,pieces);
      if(enabled) total+=c.cost;
      if(worn.includes(id)) {
        preserve+=c.levels.preservation||0;still+=c.levels.static_time||0;
        if(enabled) remaining*=1-c.armour;
      }
      devices[id]={...c,id,k,attached,enabled,drain:enabled?c.cost:0,
        duration:Math.floor(k.sec/c.cost),max:limit(k.depth,k.seq),boost:c[gear[id].family]};
    }
    still=Math.min(3,still);
    const chance=still<=1?still/4:still<=2?.25+(still-1)/12:1/3+(still-2)/6;
    return {worn,pieces,total,selected,devices,guard:1-remaining,
      preservation:Math.min(4,Math.floor(preserve+1e-6)),still,chance,here:devices[state.focus]};
  }
  function materials(state,ids=[state.focus]) {
    const total={},crafts=[];
    function add(id,n=1) { total[id]=(total[id]||0)+n; }
    function include(id,batches=1) {
      crafts.push({id,batches});
      for (const row of items[id].shape) for(const m of row) if(m) add(m,batches);
    }
    for(const id of ids) {
      const k=state.kits[id];
      include('gear_'+id);
      if(k.depth>=1) include('gear_extension');
      if(k.depth>=2) include('gear_ascension');
      for(const mod of k.seq) include('module_'+mod);
    }
    const plates=total.gear_socket??0,per=items.gear_socket.count;
    delete total.gear_socket;
    const batches=Math.ceil(plates/per);
    if(batches) include('gear_socket',batches);
    return {total,crafts,plates,extra:batches*per-plates};
  }
  // UT1 is a complete eight-device snapshot. The trailing decimal detects typing mistakes.
  const checksum = s => String([...s].reduce((sum,c,i)=>(sum+c.charCodeAt(0)*(i+1))%997,0)).padStart(3,'0');
  function encode(state) {
    const parts=['UT1',''+mounts.indexOf(state.focus)+mounts.indexOf(state.hand)];
    for(const id of mounts) {
      const k=state.kits[id], flags=(k.on?1:0)+(k.ench?2:0)+(k.wear?4:0);
      const error=fit(id,k.depth,k.seq);
      if(error) throw Error(error);
      if(!whole(k.sec,0,86400) || (!armours.includes(id) && k.wear) || (k.sec===0 && k.on)) throw Error('储时或穿戴状态不合法');
      parts.push(''+k.depth+flags+k.sec.toString(36).toUpperCase()+'.'+k.seq.map(r=>alphabet[keys.indexOf(r)]).join(''));
    }
    const body=parts.join(':');
    return body+':'+checksum(body);
  }
  function decode(text) {
    if(typeof text!=='string' || text.length>65536) throw Error('请使用配装台分享码或它导出的文本');
    const code=text.trim().split(/\r?\n/)[0].trim().toUpperCase();
    const p=code.split(':');
    if(p.length!==11 || p[0]!=='UT1' || !/^[0-7][0-3]$/.test(p[1])) throw Error('需要一行以 UT1 开头的完整分享码');
    if(checksum(p.slice(0,-1).join(':'))!==p.at(-1)) throw Error('分享码校验未通过，请重新复制整行');
    const state={focus:mounts[+p[1][0]],hand:mounts[+p[1][1]],kits:{}};
    if(!armours.includes(state.focus) && state.hand!==state.focus) throw Error('主手状态不一致');
    mounts.forEach((id,i)=>{
      const m=/^([012])([0-7])([A-Z0-9]{1,4})\.([A-Z0-7]{0,8})$/.exec(p[i+2]);
      if(!m) throw Error('装备字段不完整');
      const flags=+m[2];
      state.kits[id]={depth:+m[1],seq:[...m[4]].map(c=>keys[alphabet.indexOf(c)]),
        sec:parseInt(m[3],36),on:!!(flags&1),ench:!!(flags&2),wear:!!(flags&4)};
    });
    if(encode(state)!==code) throw Error('数据不完整，请重新导出');
    return state;
  }

  // Every candidate is legal because the physical modules and depth never change.
  // The energy policy cannot sacrifice any currently active level. Other policies may.
  function* orders(seq,pos=0) {
    if(pos===seq.length) {yield seq;return;}
    for(let i=pos;i<seq.length;i++) {
      [seq[pos],seq[i]]=[seq[i],seq[pos]];
      yield* orders(seq,pos+1);
      [seq[pos],seq[i]]=[seq[i],seq[pos]];
    }
  }
  function better(a,b) {
    for(let i=0;i<a.length;i++) if(Math.abs(a[i]-b[i])>1e-8) return a[i]>b[i];
    return false;
  }
  function rank(device,goal='cost') {
    const {k,id}=device, family=gear[id].family;
    const seq=[...k.seq], all=orders(seq);
    const size=seq.reduce((n,_,i)=>n*(i+1),1);
    const keep=Object.entries(device.levels);
    const best={tested:0,order:[...seq],size,values:null,result:device,done:false};
    function step(batch=500) {
      for(let n=0;n<batch && !best.done;n++) {
        const it=all.next();
        if(it.done) {best.done=true;break;}
        best.tested++;
        const c=run(it.value,k.ench,device.damp*2,false);
        if(goal==='cost' && keep.some(([r,x])=>(c.levels[r]||0)+1e-8<x)) continue;
        const delta=it.value.reduce((d,r,i)=>d+(k.seq[i]!==r?1:0),0);
        const issues=c.empty+c.skips+c.coldCount;
        const values=goal==='cost'?[-c.cost,c[family],-issues,-c.load,-delta]:
          goal==='boost'?[c[family],-c.cost,-issues,-delta]:
          [c.levels[goal]||0,-c.cost,c[family],-issues,-delta];
        if(!best.values || better(values,best.values)) {
          best.order=[...it.value];best.values=values;best.result=c;
        }
      }
      return best;
    }
    return step;
  }
  return { mounts,keys,armours,examples,kit,fit,limit,run,dim,maxLevel,fresh,focus,apply,
    outfit,materials,encode,decode,rank };
}
