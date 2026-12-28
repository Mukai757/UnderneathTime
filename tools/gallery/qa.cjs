/* Reproducible, offline browser checks. Only this freshly-built local page is opened. */
'use strict';
const {chromium}=require('playwright');
const assert=require('node:assert/strict');
const {pathToFileURL}=require('node:url');
const path=require('node:path');
const page=pathToFileURL(path.join(__dirname,'时空深渊星图画册.html')).href;
const problems=[];
const capture=async(p,tag)=>{
 if(process.env.ART_PROOF)await p.screenshot({path:path.join(process.env.ART_PROOF,tag+'.png')});
};
const tap=async(p,selector)=>p.locator(selector).first().click();
async function waitFor(p,item){
 await p.waitForFunction(current=>{
   const el=document.getElementById('glass');
   return el.dataset.current&&(!current||current===el.dataset.current)&&el.getAttribute('aria-busy')==='false';
 },item);
}
async function open(browser,software=false,touch=false){
 const p=await browser.newPage({viewport:touch?{width:390,height:844}:{width:1060,height:724},hasTouch:touch,isMobile:touch,locale:'zh-CN',offline:true,reducedMotion:'reduce'});
 p.setDefaultTimeout(8500);
 p.on('pageerror',e=>problems.push(String(e.stack).slice(0,390)));
 p.on('console',m=>{if(m.type()==='error')problems.push(m.text().slice(0,260))});
 p.on('request',r=>{if(!r.url().startsWith(page)&&!r.url().startsWith('data:'))problems.push(r.url().slice(0,150))});
 await p.goto(page+(software?'?renderer=canvas':''));
 await waitFor(p,'relics/astrolabe/0');
 if(software)assert.equal(await p.getAttribute('#glass','data-engine'),'canvas');
 return p;
}
async function cameras(p,allSprites=true){
 // Exercise the same clicks as a visitor. Sample independently from the
 // composited, transparent model canvas, before the backdrop is drawn.
 return await p.evaluate(async allSprites=>{
  const target=document.getElementById('glass');
  const frame=()=>new Promise(done=>requestAnimationFrame(done));
  const area=document.createElement('canvas');area.width=84;area.height=64;
  const g=area.getContext('2d',{willReadFrequently:true});
  const shots={},bits=[];
  const click=s=>document.querySelector(s).click();
  const ensure=(pass,what)=>{if(!pass)throw Error(what)};
  async function wait(name){
   for(let i=0;i<120;i++){
    if(target.dataset.current===name&&target.getAttribute('aria-busy')==='false'&&!target.classList.contains('loading'))return;
    await frame();
   }
   throw Error('Missing preview '+name+' got '+target.dataset.current);
  }
  function sample(label,flat){
    const canvas=target.querySelector(flat?'.pixel':'.glass');
    ensure(!canvas.hidden&&canvas.width>0,label+' canvas');
    g.clearRect(0,0,84,64);g.drawImage(canvas,0,0,84,64);
    const raw=g.getImageData(0,0,84,64).data;
    let filled=0,signal=0;
    for(let i=0;i<raw.length;i+=4){
      if(raw[i+3]>127)filled++;
      if(raw[i+3]&&raw[i]+raw[i+1]+raw[i+2]>215)signal++;
    }
    ensure(filled>18&&signal>4,'blank image '+label+' '+filled+' '+signal);
    if(flat)bits.push(label);
    else shots[label]=btoa(String.fromCharCode(...raw));
  }
  for(const section of ['relics','arms','machines','sites','sprites']){
    if(section==='sprites'&&!allSprites)continue;
    click('[data-tab="'+section+'"]');
    const keys=ARCHIVE.groups[section];
    const cards=document.querySelectorAll('#items button');
    ensure(cards.length===(section==='arms'?2:1)*keys.length,section+' shelf');
    const flat=section==='sprites';
    for(const [j,k] of keys.entries()){
      const item=ARCHIVE.index[k];
      cards[section==='arms'?j*2:j].click();
      await frame();
      const n=flat?item.pixels.length:item.forms.length;
      for(let a=0;a<n;a++){
        if(n>1)click('[data-mode="'+a+'"]');
        await wait(section+'/'+k+'/'+a);
        ensure(document.getElementById('name').textContent===item.title,k+' label');
        sample(flat?k+'@'+a:item.forms[a].mesh,flat);
      }
      click('#about');
      const article=document.getElementById('article');
      ensure(article.innerText.includes('underneathtime:'+k),k+' card');
      if(item.sources.length)ensure(article.innerText.includes('制作途径'),k+' source');
      click('#close');
    }
  }
  for(const entry of ARCHIVE.images)ensure(entry.url.startsWith('data:image/png;base64,'),entry.id);
  return {renderer:target.dataset.engine,shots,bits};
 },allSprites);
}
function match(a,b){
 const ids=Object.keys(a.shots);
 assert.equal(ids.length,84);
 assert.deepEqual(ids,Object.keys(b.shots));
 let scores=[];
 for(const key of ids){
   const first=Buffer.from(a.shots[key],'base64'),second=Buffer.from(b.shots[key],'base64');
   let union=0,intersect=0,diff=0,samples=0;
   for(let i=0;i<first.length;i+=4){
     const x=first[i+3]>127,y=second[i+3]>127;
     if(x||y)union++;
     if(x&&y)intersect++;
     if(first[i+3]>240&&second[i+3]>240)for(let j=0;j<3;j++){
       diff+=Math.abs(first[i+j]-second[i+j]);samples++;
     }
   }
   scores.push({key,iou:intersect/union,diff:diff/samples});
 }
 const worst=scores.sort((x,y)=>x.iou-y.iou)[0];
 const most=scores.sort((x,y)=>y.diff-x.diff)[0];
 console.log('Projection checks',a.renderer,b.renderer,'min silhouette IoU',worst.iou.toFixed(3),worst.key,'max mean RGB delta',most.diff.toFixed(2),most.key);
 assert.ok(worst.iou>.76,JSON.stringify(worst));assert.ok(most.diff<53,JSON.stringify(most));
}
async function verifyMeshes(browser){
 const normal=await open(browser);
 const a=await cameras(normal);
 await normal.close();
 assert.equal(a.bits.length,114);
 const cpu=await open(browser,true);
 await capture(cpu,'compatible');
 const b=await cameras(cpu,false);
 await cpu.close();
 assert.equal(b.renderer,'canvas');
 match(a,b);
 console.log('PASS',Object.keys(a.shots).length,'three-dimensional appearances and',a.bits.length,'item views including 8 activated forms');
}


async function signature(p){
 return p.evaluate(async()=>{
   await new Promise(done=>requestAnimationFrame(()=>requestAnimationFrame(done)));
   const el=document.querySelector('#glass canvas:not([hidden])');
   const tile=document.createElement('canvas');tile.width=128;tile.height=96;
   const ctx=tile.getContext('2d',{willReadFrequently:true});
   ctx.drawImage(el,0,0,tile.width,tile.height);
   const values=ctx.getImageData(0,0,tile.width,tile.height).data;
   let a=0,b=0,c=0;
   for(let i=0;i<values.length;i+=4){a+=values[i]*(i%149);b+=values[i+1]*(i%257);c+=values[i+3]}
   return [a,b,c].join('.');
 });
}
async function interaction(browser,software=false){
 const p=await open(browser,software);
 const click=selector=>tap(p,selector);
 const blank=await signature(p);
 await p.waitForTimeout(110);
 assert.equal(await signature(p),blank,'motion preference');
 await click('#light');
 assert.notEqual(await signature(p),blank,'unshaded source');
 await click('#light');assert.equal(await signature(p),blank);
 const drag=await p.locator('#glass').boundingBox();
 const x=drag.x+drag.width*.45,y=drag.y+drag.height*.37;
 await p.mouse.move(x,y);await p.mouse.down();await p.mouse.move(x+93,y+21,{steps:6});await p.mouse.up();
 assert.notEqual(await signature(p),blank,'drag');
 await p.mouse.wheel(0,-107);await p.waitForFunction(()=>document.getElementById('zoom').textContent!=='100%');
 await click('#recenter');assert.equal(await signature(p),blank);
 await p.locator('#glass').press('ArrowUp');assert.notEqual(await signature(p),blank,'keyboard');
 await p.locator('#glass').press('0');assert.equal(await signature(p),blank);
 await click('#focus');assert.equal(await p.locator('#catalog').isVisible(),false);
 await p.keyboard.press('Escape');assert.equal(await p.locator('#catalog').isVisible(),true);
 await click('#next');await waitFor(p,'relics/liber/0');
 await click('#previous');await waitFor(p,'relics/astrolabe/0');
 await click('#rotate');await p.waitForTimeout(210);
 assert.notEqual(await signature(p),blank,'automatic orbit');
 await click('#rotate');await click('#motion');
 await click('[data-tab=arms]');await waitFor(p,'arms/gear_sword/0');
 const bare=await signature(p);
 await p.keyboard.press('v');await waitFor(p,'arms/gear_sword/1');assert.notEqual(await signature(p),bare);
 await click('#swap');await waitFor(p,'sprites/gear_sword/1');
 await click('#motion');
 const bright=await signature(p);await p.waitForTimeout(295);assert.notEqual(await signature(p),bright,'animated icon');
 await click('#motion');await click('#swap');await waitFor(p,'arms/gear_sword/1');
 const blade=await signature(p);await click('#motion');await p.waitForTimeout(380);assert.notEqual(await signature(p),blade,'animated weapon');
 await click('#motion');const paused=await signature(p);await p.waitForTimeout(160);assert.equal(await signature(p),paused);
 await click('#about');await p.waitForSelector('#dialog[open]');
 const ref=await p.getAttribute('#article button.unit','data-ref');
 await click('#article button.unit');await p.waitForFunction(s=>document.getElementById('glass').dataset.current.includes('/'+s+'/'),ref);
 await p.keyboard.press('/');assert.equal(await p.evaluate(()=>document.activeElement.id),'search');
 await p.locator('#search').fill('underneathtime:time_altar');assert.equal(await p.locator('.item').count(),1);
 await p.locator('#search').press('Enter');await waitFor(p,'sites/time_altar/0');await click('#clear');
 await p.locator('#search').fill('探隙镐');await click('.item');await waitFor(p,'arms/gear_pickaxe/0');
 await p.locator('#search').fill('unavailable-id');assert.ok(await p.isVisible('#empty'));
 await click('#clear');await click('[data-tab=machines]');await waitFor(p,'machines/second_producer/1');
 const powered=await signature(p);await click('#motion');await p.waitForTimeout(430);
 assert.notEqual(await signature(p),powered,'machine strip');await click('#motion');
 await click('[data-mode="0"]');await waitFor(p,'machines/second_producer/0');
 await click('[data-tab=sprites]');await click('[data-filter="3"]');
 assert.ok(await p.locator('.item').count()>20);
 assert.ok(await p.evaluate(()=>document.getElementById('glass').dataset.current.includes('module_')));
 await click('#help');await p.waitForSelector('#dialog[open]');await p.keyboard.press('Escape');
 assert.equal(await p.isVisible('#dialog'),false);
 console.log('PASS',await p.getAttribute('#glass','data-engine'),'drag, keys, zoom, light, motion, activated weapon, machine, catalogue and labels');
 await p.close();
}
async function responsive(browser){
 const p=await open(browser);
 const sizes=[[320,660],[360,740],[375,780],[390,844],[430,925],[490,860],[548,840],[641,860],[768,890],[800,850],[801,786],[905,625],[960,687],[1024,768],[1280,720],[1366,768],[1440,900],[1536,922],[1680,1050],[1920,1080]];
 for(const [width,height] of sizes){
  await p.setViewportSize({width,height});
  await p.evaluate(()=>window.scrollTo(0,0));
  const checks=await p.evaluate(async()=>{
   const check=(ok,label)=>{if(!ok)issues.push(label)};
   const issues=[];
   const wait=()=>new Promise(done=>requestAnimationFrame(done));
   const inspect=()=>{
     const els=[document.documentElement,...document.querySelectorAll('#head,.head-actions,#tabs,.title,#display,.console,.inscription,#catalog,.item,.chapter,.finder,.modes,#dialog,#article,.filters')];
     for(const e of els){
      if(!e.clientWidth)continue;
      check(e.scrollWidth-e.clientWidth<3,[e.id||e.className,e.scrollWidth-e.clientWidth]);
     }
   };
   for(const c of ['arms','sites','sprites','machines','relics']){
     document.querySelector('[data-tab="'+c+'"]').click();
     await wait();inspect();
     if(c==='arms'){
       document.getElementById('about').click();inspect();document.getElementById('close').click();
     }
   }
   const rec=id=>document.getElementById(id).getBoundingClientRect();
   check(rec('view').height>=282,'stage height');
   check(rec('glass').width>=318,'stage width');
   if(innerWidth>800)check(document.documentElement.scrollHeight<=innerHeight+2,'desktop page scroll');
   return issues;
  });
  assert.deepEqual(checks,[],width+' '+JSON.stringify(checks).slice(0,495));
  await waitFor(p,'relics/astrolabe/0');
  if([390,1366,1920].includes(width))await capture(p,'collection-'+width);
 }
 await p.close();
 console.log('PASS desktop and mobile layout at',sizes.length,'viewport sizes');
}
async function touch(browser){
 const p=await open(browser,true,true);
 const cdp=await p.context().newCDPSession(p);
 const touch=(type,pairs)=>cdp.send('Input.dispatchTouchEvent',{type,touchPoints:pairs.map(([x,y],id)=>({x,y,id}))});
 const angle=await signature(p);
 await touch('touchStart',[[121,230]]);
 await touch('touchMove',[[176,270]]);await touch('touchEnd',[]);
 assert.notEqual(await signature(p),angle);
 await touch('touchStart',[[150,211],[244,211]]);
 await touch('touchMove',[[86,211],[308,211]]);await touch('touchEnd',[]);
 assert.ok(parseInt(await p.textContent('#zoom'))>170);
 await p.locator('#recenter').tap();await p.locator('[data-tab=sites]').tap();await waitFor(p,'sites/time_altar/0');
 await capture(p,'touch-altar');
 await p.locator('#items .item').nth(1).tap();await waitFor(p,'sites/pedestal/0');
 assert.equal(await p.evaluate(()=>scrollY),0);
 await p.locator('#about').tap();await p.waitForSelector('#dialog[open]');
 await p.locator('#close').tap();await p.close();
 console.log('PASS touch rotation, two-finger zoom, tap navigation and labels');
}


async function resilience(browser) {
 const p=await open(browser);
 const injected=await p.evaluate(()=>{
   const canvas=document.querySelector('#glass canvas.glass');
   if(document.getElementById('glass').dataset.engine!=='webgl')return false;
   const gl=canvas.getContext('webgl');
   const ext=gl.getExtension('WEBGL_lose_context');
   if(!ext)return false;
   ext.loseContext();
   return true;
 });
 if(injected){
   await p.waitForFunction(()=>document.getElementById('glass').dataset.engine==='canvas');
   assert.notEqual(await signature(p),'0.0.0');
   await tap(p,'#next');await waitFor(p,'relics/liber/0');
   assert.notEqual(await signature(p),'0.0.0');
   console.log('PASS WebGL context loss and automatic transition to software rendering');
 }
 await p.goto(page+'?renderer=canvas#sites/time_altar/0');
 await waitFor(p,'sites/time_altar/0');
 await p.evaluate(()=>{location.hash='#arms/gear_sword/1'});
 await waitFor(p,'arms/gear_sword/1');
 await p.evaluate(()=>{location.hash='#invalid/not-in-catalog/2'});
 await waitFor(p,'relics/astrolabe/0');
 await p.close();
 console.log('PASS bookmarked exhibits and invalid link handling');
}

async function run(){
 const browser=await chromium.launch({headless:true,executablePath:process.env.CHROME||undefined,args:['--disable-background-networking','--no-first-run']});
 try{
  await verifyMeshes(browser);
  await interaction(browser,true);
  await interaction(browser);
  await touch(browser);
  await responsive(browser);
  await resilience(browser);
  assert.deepEqual(problems,[]);
  console.log('PASS no external requests, JS exceptions or console errors');
 }finally{await browser.close()}
}
run().catch(error=>{console.error(error);process.exitCode=1});

