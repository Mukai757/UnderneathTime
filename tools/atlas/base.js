'use strict';
const $ = q => document.querySelector(q);
const $$ = q => [...document.querySelectorAll(q)];
const DB = JSON.parse($('#data').textContent);
const {items:I,recipes:R,frames:F,icons:ART,targets:TARGET} = DB;
const allKeys=Object.keys(I), frames=Object.keys(F);
const names=['曙光','晚潮','静夜'], light=['露天白昼','露天夜晚','露天且 Y ≥ 96'];
const ring=['内环','中环','外环'], modes=['解构','复矿','还原'];
const tabs={craft:'工作台',mill:'机器加工',rite:'祭坛仪式',wild:'材料来源'};
const typeLabel={craft:'合成',mill:'加工',rite:'仪式'};
const rowsByType=Object.fromEntries(Object.keys(tabs).map(t=>[t,R.filter(r=>r.t===t)]));
const has=(o,k)=>Object.prototype.hasOwnProperty.call(o,k);
const nm=k=>I[k].name, id=k=>k.includes(':')?k:'underneathtime:'+k;
const entries=Object.entries, keys=Object.keys;
const cnum=v=>Number(v).toLocaleString('zh-CN',{maximumFractionDigits:2});
const sign=n=>n>0?'+'+n:String(n);
const limit=(n,lo,hi)=>Math.max(lo,Math.min(hi,Math.floor(Number(n)||0)));
const escapeText=x=>String(x).replace(/[&<>"']/g,c=>({'&':'&amp;','<':'&lt;','>':'&gt;','"':'&quot;',"'":'&#39;'}[c]));
const duration=s=>[s>=3600?Math.floor(s/3600)+' 小时':'',s%3600>=60?Math.floor(s%3600/60)+' 分':'',s%60||!s?cnum(s%60)+' 秒':''].filter(Boolean).join(' ');
const byOut={},byInput={},byStation={};
for(const [index,r] of R.entries()){
  r.idx=index;
  (byOut[r.out]??=[]).push(r);
  for(const k of keys(r.mat)) (byInput[k]??=[]).push(r);
  if(r.station) (byStation[r.station]??=[]).push(r);
}
byStation.pedestal=rowsByType.rite;
const byFrame=k=>frames.filter(a=>k in F[a].mat);
const early=['liber','time_sand','time_crystal','brass_plate','space_coil','time_fragment','time_diamond','astrolabe','time_altar','pedestal','moon_lens','sundial','space_producer_0','conduit','time_pulverizer','alloy_press','space_alloy','star_loom','chrono_ingot','rift_key','star_core',...frames,'eternity'];
const order=[...new Set([...early,...allKeys])];
const isWild=k=>has(DB.extra,k);
const series=k=>k.startsWith('module_')?'刻盘模块':k.startsWith('gear_')?'刻盘装备':has(DB.fluid,k)?'流体来源':has(DB.power,k)||k==='metronome'?'空间能源':k.includes(':')?'原版':has(F,k)?'多方块':has(byStation,k)?'工艺设备':has(DB.capacities,k)?'储时器':'第十三刻';
const route=(r)=>'#item/'+r.out+'/'+r.idx;
const label=r=>r.t==='craft'?(r.loose?'无序合成':'工作台'):r.t==='rite'?names[r.sign]+' · '+r.name:nm(r.station)+(r.station==='reverse_furnace'?' · '+modes[r.mode]:'');
const planKey='ut.atlas.1';
let memo={pins:[],lines:[],expand:{},checked:{},built:{},tuned:false,dials:[0,0,0]};
let hasStorage=true;
try{
  const raw=JSON.parse(localStorage.getItem(planKey)||'null');
  if(raw){
    memo.pins=raw.pins.filter(k=>has(I,k));
    memo.lines=raw.lines.filter(s=>validLine(s));
    for(const [k,i] of entries(raw.expand)) if(has(I,k)&&Number.isInteger(i)&&R[i]?.out===k) memo.expand[k]=i;
    for(const [k,n] of entries(raw.checked)) if(has(I,k)&&Number.isSafeInteger(n)) memo.checked[k]=n;
    for(const k of frames) if(Array.isArray(raw.built[k])) memo.built[k]=[...new Set(raw.built[k].filter(i=>Number.isInteger(i)&&F[k].cells[i]))];
    memo.tuned=!!raw.tuned;
    if(raw.dials?.length===3&&raw.dials.every(Number.isInteger)) memo.dials=raw.dials.map(d=>limit(d,0,11));
  }
}catch{hasStorage=false;}
function validLine(s){
 if(!s||!Number.isSafeInteger(s.runs)||s.runs<1||s.runs>99999)return false;
 if(s.kind==='r')return Number.isInteger(s.ref)&&!!R[s.ref];
 if(s.kind==='f')return has(F,s.ref)&&s.parts?.length>0&&s.parts.every(i=>Number.isInteger(i)&&F[s.ref].cells[i]);
 return s.kind==='i'&&has(I,s.ref);
}
function keep(){
  $('#bagn').textContent=memo.lines.length;
  try{localStorage.setItem(planKey,JSON.stringify(memo));hasStorage=true}catch{hasStorage=false}
}
let toastTimer;
function toast(t){
 const node=$('#toast');node.textContent=t;node.classList.add('on');
 clearTimeout(toastTimer); toastTimer=setTimeout(()=>node.classList.remove('on'),2500);
}
const art={
 home:'M3 10 12 3 21 10 M5 9V21H19V9 M10 21V14H14V21',
 index:'M3 4H10V11H3Z M14 4H21V11H14Z M3 15H10V21H3Z M14 15H21V21H14Z',
 frames:'M2 7 12 2 22 7 12 12Z M2 12 12 17 22 12 M2 17 12 22 22 17',
 chart:'M12 2V22 M2 12H22 M5 5 19 19 M5 19 19 5 M20 12A8 8 0 1 1 4 12A8 8 0 1 1 20 12 M12 7 17 12 12 17 7 12Z',
 plan:'M7 5H4V22H20V5H17 M8 3H16V7H8Z M8 12H16 M8 17H13',
 search:'M17 10A7 7 0 1 1 3 10A7 7 0 1 1 17 10 M15 15L22 22',
 right:'M3 12H21 M15 6 21 12 15 18',
 back:'M20 12H4 M10 6 4 12 10 18',
 star:'M12 2 15 9 22 10 17 15 18 22 12 18 6 22 7 15 2 10 9 9Z',
 fluid:'M12 2C10 6 5 11 5 15A7 7 0 1 0 19 15C19 11 14 6 12 2Z M8 14Q7 17 11 18',
 fe:'M14 2 4 14H12L10 22 21 9H13Z',
 time:'M21 12A9 9 0 1 1 3 12A9 9 0 1 1 21 12 M12 6V12L16 14',
 rotate:'M4 11A8 8 0 1 1 7 18 M4 5V11H10',
 check:'M4 12 10 18 20 6',
 copy:'M9 9H20V21H9Z M5 16H4V3H15V5',
 plus:'M5 12H19 M12 5V19',
 leaf:'M4 20Q7 12 15 9 M6 17Q0 4 21 3Q20 22 6 17Z',
 remove:'M6 6 18 18 M6 18 18 6',
 undo:'M3 5V12H10 M4 11C7 2 21 4 21 14Q21 21 12 21',
};
function symbol(type,sz=17){
 return `<svg class="sym" width="${sz}" height="${sz}" viewBox="0 0 24 24" fill="none" stroke="currentColor" stroke-linecap="round" stroke-linejoin="round" stroke-width="1.7" aria-hidden="true"><path d="${art[type]}"/></svg>`;
}
// These simple geometric marks are original notation for vanilla ingredients.
const marks={
 block:'M2 5 8 2 14 5 8 8Z M2 5V11L8 14V8 M14 5V11L8 14',
 raw:'M2 7 5 3 10 2 14 6 13 12 7 14 2 11Z M2 7 7 8 10 2 M7 8V13 M7 8 14 6',
 gem:'M2 6 5 3H11L14 6 8 14Z M2 6H14 M5 3 6 6 8 14 10 6 11 3',
 ore:'M2 3H14V14H2Z M4 10H7V12H4Z M9 5H12V8H9Z M5 5H6V6H5Z M10 11H11',
 ingot:'M2 9 5 5 12 3 14 7V10L7 13 2 12Z M2 9 7 10 14 7 M7 10V13 M7 10 5 5',
 orb:'M14 8A6 6 0 1 1 2 8A6 6 0 1 1 14 8 M5 7Q5 5 8 5',
 dust:'M1 12 5 8 8 7 10 9 13 10 15 13H2Z M5 4H7V6H5Z M11 2H12V3H11Z M10 6H11',
 pick:'M3 14 11 5 M4 3H9L13 7V12L10 7Z',
 tome:'M2 5 9 2 14 5 7 8 2 5V11L7 14 14 11V5 M7 8V14 M9 10 12 9',
 star:'M8 1 10 6 15 8 10 10 8 15 6 10 1 8 6 6Z M3 3 4 4 M12 4 13 3 M12 12 13 13 M3 13 4 12',
 sun:'M8 14V8 M8 13 4 10 M8 13 12 10 M11 5A3 3 0 1 1 5 5A3 3 0 1 1 11 5 M3 5H4 M12 5H13',
 rod:'M2 13 12 2 14 4 4 14Z M5 10 7 11 M9 6 11 7',
 bottle:'M6 2H10V6L13 9V12L11 14H5L3 12V9L6 6Z M4 10H12 M6 4H10',
 eye:'M1 8Q8 0 15 8Q8 16 1 8Z M10 8A2 2 0 1 1 6 8A2 2 0 1 1 10 8',
 clock:'M14 8A6 6 0 1 1 2 8A6 6 0 1 1 14 8 M8 4V8L11 9',
 food:'M8 5Q14 3 14 8Q13 14 8 14Q3 14 2 8Q2 4 8 5Z M8 5 7 2 M9 4 11 2',
 craft:'M2 4H14V14H2Z M2 8H14 M7 7H9V10H7Z M5 2H11',
 curio:'M3 3H13L12 10 8 14 4 10Z M8 5V11 M5 7H11'
};
function icon(k,sz=28){
 const it=I[k];
 if(DB.portraits[k])return `<img class="pixel portrait" src="${DB.portraits[k]}" width="${sz}" height="${sz}" alt="" aria-hidden="true" draggable="false">`;
 if(ART[k])return `<img class="pixel" src="${ART[k]}" width="${sz}" height="${sz}" alt="" aria-hidden="true" draggable="false">`;
 const start=`<svg aria-hidden="true" width="${sz}" height="${sz}" viewBox="0 0 16 16" class="glyph">`;
 if(it.mark)return start+`<path d="${marks[it.mark]}" stroke="#${it.tint}" fill="#${it.tint}" fill-opacity=".26" stroke-width="1" stroke-linejoin="round"/></svg>`;
 return start+`<path fill="#233743" stroke="#e0b466" stroke-width=".8" d="${k==='pedestal'?'M4 2H12V4H10V11H12V13H14V15H2V13H4V11H6V4H4Z':'M2 5H14V8H12V11H14V14H2V11H4V8H2Z'}"/><path fill="#60ecd9" d="M8 0 11 3 8 6 5 3Z"/><path d="M6 8H10M5 12H11" stroke="#c4915e"/></svg>`;
}
const itemLink=(k,num='',cls='chip')=>`<a class="${cls}" href="#item/${k}">${icon(k,22)}<span>${nm(k)}</span>${num?'<b>× '+cnum(num)+'</b>':''}</a>`;
function shortLinks(arr){return `<div class="flex">${arr.map(k=>itemLink(k)).join('')}</div>`}
function titleRow(s,extra=''){return `<div class="heading"><h2>${s}</h2><i></i>${extra}</div>`}
function crumb(title,parent=''){return `<div class="crumb"><a href="#home">工艺图录</a>${parent?symbol('right',12)+parent:''}${symbol('right',12)}<span>${title}</span></div>`}
function recipeCard(r){
 const alternatives=r.t==='mill'&&byOut[r.out].some(other=>other!==r&&other.station===r.station);
 const via=alternatives?' · '+nm(keys(r.mat)[0]):'';
 return `<a class="result" href="${route(r)}">${icon(r.out,32)}<span><b>${nm(r.out)}${r.n>1?' × '+r.n:''}</b><small>${label(r)}${via}</small></span>${symbol('right',14)}</a>`;
}
const cards=list=>`<div class="results">${list.map(recipeCard).join('')}</div>`;
const ubtn=(txt,act,more='',cls='btn')=>`<button class="${cls}" data-act="${act}" ${more}>${txt}</button>`;
function displayMoney(k,num,unit,name){return `<span class="stat ${k}">${symbol(k,16)}<span><small>${name}</small><b>${cnum(num)} ${unit}</b></span></span>`}
const violet=(t)=>`<p class="advice">${t}</p>`;
const fmtSum=(list)=>list.reduce((a,b)=>a+b,0);
const total=(obj)=>fmtSum(Object.values(obj));
