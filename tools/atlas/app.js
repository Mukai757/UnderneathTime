function hideHover(){$('#hover').hidden=true}
function hover(ev){
 const el=ev.target.closest?.('[data-hover]');
 if(!el||ev.pointerType==='touch'){hideHover();return}
 const n=$('#hover');
 n.textContent=el.dataset.hover;n.hidden=false;
 const x=Math.min(ev.clientX+13,window.innerWidth-n.offsetWidth-8);
 const y=ev.clientY+n.offsetHeight+30>window.innerHeight?ev.clientY-n.offsetHeight-14:ev.clientY+17;
 n.style.left=Math.max(5,x)+'px';n.style.top=Math.max(5,y)+'px';
}
function draw(){
 closeSearch();hideHover();
 const [mode,k,i]=location.hash.slice(1).split('/');
 if(mode==='article'){$('#article').focus();return}
 currentMode=mode||'home';currentItem='';runs=1;selected=null;
 bpMode='all';bpRot=0;bpY=-1;
 const page=$('#article');
 let html='';
 if(mode==='item'&&has(I,k))html=itemPage(k,i);
 else if(mode==='index')html=indexPage(k,i);
 else if(mode==='frames')html=blueprintPage(k);
 else if(mode==='chart')html=skyPage(k);
 else if(mode==='plan')html=planPage();
 else{currentMode='home';html=homePage()}
 page.innerHTML=html;
 document.title=($('#article h1')?.textContent||'第十三刻')+' · 时之书工艺图录';
 $$('#nav [data-nav]').forEach(a=>{
   if(a.dataset.nav===(currentMode==='item'?'index':currentMode))a.setAttribute('aria-current','page');
   else a.removeAttribute('aria-current');
 });
 updateSidebar();window.scrollTo(0,0);
 if(currentMode!=='home')page.focus({preventScroll:true});
}
function act(el){
 const {act:a,key:k,n:v}=el.dataset,n=Number(v);
 if(a==='drawer'){document.body.classList.contains('drawer')?closeSearch():focusSearch();return}
 if(a==='close'){closeSearch();return}
 if(a==='reset'){hitReset();$('#q').focus();return}
 if(a==='sample'){hitReset();$('#q').value='时之砂';$('#uses').checked=true;updateSidebar(true);focusSearch();return}
 if(a==='filter'){filter=k;updateSidebar(true);return}
 if(a==='pin'){
   memo.pins=memo.pins.includes(k)?memo.pins.filter(j=>j!==k):[...memo.pins,k];
   el.setAttribute('aria-pressed',memo.pins.includes(k));keep();updateSidebar();
   toast(memo.pins.includes(k)?'已收藏 '+nm(k):'已取消收藏');return;
 }
 if(a==='jump')$('#'+k)?.scrollIntoView({block:'start'});
 if(a==='menos'||a==='more')updateRuns(runs+(a==='more'?1:-1));
 if(a==='addRecipe')addLine({kind:'r',ref:selected.idx,runs});
 if(a==='addItem')addLine({kind:'i',ref:k,runs:1});
 if(a==='frameAll'||a==='frameLeft'){
   const parts=F[bpKey].cells.flatMap((c,i)=>a==='frameAll'||!memo.built[bpKey]?.includes(i)?[i]:[]);
   if(parts.length)addLine({kind:'f',ref:bpKey,parts,runs:1});
 }
 if(currentMode==='frames'&&['layer','layerDone','view','rotate','cell','clearFrame'].includes(a))changeFrame(a,n,k);
 if(currentMode==='chart'&&['zero','align','tune'].includes(a))changeSky(a,n,k);
 if(currentMode==='plan')handlePlan(a,n);
}
function install(){
 $('#emblem').innerHTML='<i></i>';$('#find>span').innerHTML=symbol('search',18);
 $$('#nav a').forEach(a=>a.insertAdjacentHTML('afterbegin',symbol(a.dataset.nav,18)));
 $('#drawerbtn').insertAdjacentHTML('afterbegin',symbol('search'));
 $('#q').addEventListener('input',()=>updateSidebar(true));
 $('#q').addEventListener('keydown',e=>{
   if(e.key==='Enter'&&!e.isComposing&&$('#hits .hit'))$('#hits .hit').click();
 });
 $('#uses').addEventListener('change',()=>updateSidebar(true));
 document.addEventListener('input',e=>{if(e.target.id==='runs')updateRuns(e.target.value,true)});
 document.addEventListener('change',e=>{
   const x=e.target;
   if(x.id==='runs')updateRuns(x.value);
   if(x.id==='power'||x.id==='supply'){
     flowSource=$('#supply').value;powerSource=$('#power').value;$('#eta').innerHTML=millEta(selected);
   }
   if(x.dataset.line!==undefined){if(!commitPlan(changes(Number(x.dataset.line),x.value)))showPlan()}
   if(x.dataset.pick)changePick(x.dataset.pick,x.value);
   if(x.dataset.have)changeHave(x);
   if(x.id==='alltuned'){memo.tuned=x.checked;keep();showPlan()}
 });
 document.addEventListener('click',e=>{
   const button=e.target.closest?.('[data-act]');
   if(button){act(button);return}
   const link=e.target.closest?.('a[href^="#"]');
   if(link){
     if(link.classList.contains('skip')){e.preventDefault();$('#article').focus();return}
     closeSearch();
     if(link.hash===location.hash&&!e.ctrlKey&&!e.metaKey){e.preventDefault();window.scrollTo(0,0)}
   }
 });
 document.addEventListener('pointermove',hover);
 window.addEventListener('scroll',hideHover,{passive:true});
 window.addEventListener('blur',hideHover);
 window.addEventListener('hashchange',draw);
 matchMedia('(max-width: 900px)').addEventListener('change',closeSearch);
 document.addEventListener('keydown',e=>{
   if(e.key==='Escape'){if(document.body.classList.contains('drawer'))closeSearch();else $('#q').blur();return}
   if(e.key==='/'&&!e.ctrlKey&&!e.metaKey&&!e.altKey&&!e.target.matches('input,textarea,select')){
     e.preventDefault();focusSearch();
   }
   if(e.key==='Tab'&&document.body.classList.contains('drawer')){
     const controls=$$('#aside input,#aside button,#aside a').filter(n=>n.offsetWidth);
     if(e.shiftKey&&document.activeElement===controls[0]){e.preventDefault();controls.at(-1)?.focus()}
     if(!e.shiftKey&&document.activeElement===controls.at(-1)){e.preventDefault();controls[0]?.focus()}
   }
 });
 keep();draw();
}
install();
