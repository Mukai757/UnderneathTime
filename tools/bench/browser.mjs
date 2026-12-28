import { createRequire } from 'node:module';
import { fileURLToPath, pathToFileURL } from 'node:url';
import { dirname, join } from 'node:path';
import { mkdirSync, readFileSync, writeFileSync } from 'node:fs';
import assert from 'node:assert/strict';
const require=createRequire(import.meta.url);
const { chromium }=require('playwright');
const dir=dirname(fileURLToPath(import.meta.url));
const source=pathToFileURL(join(dir,'时序刻盘配装台.html')).href;
const target=process.env.UT_PROOF||join(dir,'.views');
const snaps=process.argv.includes('--screens');
if(snaps) mkdirSync(target,{recursive:true});
const errors=[];
const browser=await chromium.launch({headless:true,executablePath:process.env.BENCH_BROWSER||undefined,
  args:['--disable-background-networking','--disable-component-update','--no-first-run']});
async function make(width,height,touch=false,privateMode=false) {
  const ctx=await browser.newContext({viewport:{width,height},deviceScaleFactor:1,
    isMobile:touch,hasTouch:touch,locale:'zh-CN',offline:true,acceptDownloads:true});
  if(privateMode) await ctx.addInitScript(()=>Object.defineProperty(window,'localStorage',{get(){throw new Error('blocked');}}));
  const page=await ctx.newPage();
  page.on('request',req=>{if(!req.url().startsWith('data:')&&!req.url().startsWith('blob:')&&req.url()!==source)errors.push(req.url());});
  page.on('pageerror',e=>errors.push(e.stack));
  page.on('console',e=>{if(e.type()==='error')errors.push(e.text());});
  page.setDefaultTimeout(4000);
  await page.goto(source);
  if(errors.length)throw Error(errors.join('\n'));
  await page.waitForSelector('#boost');
  await page.evaluate(async()=>{await document.fonts.ready;await Promise.all([...document.images].map(img=>img.decode()));});
  return page;
}
async function inspect(page,label) {
  const layout=await page.evaluate(()=>{
    const boxes={};
    for(const id of ['stage','work','warehouse','analysis','runeGrid']) {
      const b=document.getElementById(id).getBoundingClientRect();
      boxes[id]=[b.x,b.y,b.width,b.height].map(Math.round);
    }
    const clipped=[...document.querySelectorAll('button:not(.slot),.metric,.slot-name,.tag,.reading,.context,.type,h2,h3,.chip,.recipe,.brand')].filter(el=>
       el.clientWidth>1&&el.scrollWidth>el.clientWidth+1).map(el=>[el.className,el.textContent.slice(0,48),el.clientWidth,el.scrollWidth]);
    return {boxes,overflow:document.documentElement.scrollWidth-innerWidth,clipped};
  });
  console.log(label,JSON.stringify(layout));
  if(snaps)await page.screenshot({path:join(target,label+'.png'),fullPage:true});
  return layout;
}
const get=(p,act,v)=>p.locator('[data-act="'+act+'"]'+(v===undefined?'':'[data-v="'+v+'"]'));
const click=(p,act,v)=>get(p,act,v).filter({visible:true}).first().click();
const value=(p,id)=>p.locator('#'+id).innerText();
const shots=async()=>{
  for(const [w,h,mobile] of [[1400,930,false],[1024,768,false],[390,844,true],[320,680,true]]) {
    const p=await make(w,h,mobile);
    await inspect(p,'home'+w);
    if(w===390||w===1024){
      await click(p,'samples');await click(p,'sample',5);
      await click(p,'tab','trace');
      await inspect(p,'long'+w);
    }
    await p.context().close();
  }
};
const download=async(p,act)=>{
  const [file]=await Promise.all([p.waitForEvent('download'),click(p,act)]);
  return {name:file.suggestedFilename(),bytes:readFileSync(await file.path())};
};
async function exercise(p) {
  await p.evaluate(()=>{
    Object.defineProperty(navigator,'clipboard',{value:{writeText:async text=>{window.benchCopied=text;}}});
  });
  const check=async (boost,h,c,capacity)=>{
    for(const [field,want] of Object.entries({boost,heat:String(h),cost:c+' 秒',capacity})) {
      assert.equal((await value(p,field)).replace(/\s+/g,''),String(want).replace(/\s+/g,''),field);
    }
  };
  await check('3.42×',0,1,'3/4');
  assert.equal(await p.locator('.gearbar button').count(),8);
  assert.ok(await p.evaluate(() => {
    const sky=document.getElementById('nightSky');
    return sky.naturalWidth>1000 && [...document.querySelectorAll('img.art')].every(x=>x.naturalWidth===x.naturalHeight&&x.naturalWidth>0)
      && getComputedStyle(document.querySelector('.object'),'::after').maskImage.startsWith('url("data:image/png');
  }));
  await p.emulateMedia({reducedMotion:'reduce'});
  assert.equal(await p.locator('.orbit').evaluate(e=>getComputedStyle(e).animationName),'none');
  assert.equal(await p.locator('.object').evaluate(e=>getComputedStyle(e,'::after').display),'none');
  await p.emulateMedia({reducedMotion:'no-preference'});
  await click(p,'slot',0);await click(p,'slot',1);
  await check('2.86×',4,5,'3/4');
  await click(p,'inspectSteps');
  assert.equal(await p.locator('.trace-line').count(),3);
  assert.match(await value(p,'analysis'),/无热可转/);
  await click(p,'rank');
  await p.waitForSelector('[data-act=applyRank]');
  await click(p,'applyRank');
  await check('3.42×',0,1,'3/4');
  await click(p,'undo');await check('2.86×',4,5,'3/4');
  await click(p,'redo');await check('3.42×',0,1,'3/4');
  await click(p,'install','amplify');
  await check('3.42×',0,1,'3/4');assert.match(await value(p,'toast'),/强化/);
  await click(p,'depth',2);await click(p,'install','amplify');
  await check('3.87×',0,1,'4/4');
  await click(p,'install','amplify');await check('3.87×',0,1,'4/4');
  await click(p,'remove',3);await check('3.42×',0,1,'3/8');
  await click(p,'clear');await check('1.4×',0,1,'0/8');
  await click(p,'install','overclock');await click(p,'install','regrow');
  await check('2.003×',4,5,'2/8');
  await click(p,'enchant');await check('2.003×',4,6,'2/8');
  await click(p,'wear','helmet');await click(p,'wear','chestplate');
  await check('2.003×',4,5,'2/8');
  await click(p,'time');await p.fill('#seconds','86401');assert.ok(await get(p,'confirmTime').isDisabled());
  await p.fill('#seconds','61');await click(p,'confirmTime');
  assert.equal(await value(p,'duration'),'00:00:12');
  await click(p,'power');await check('1×',4,0,'2/8');await click(p,'power');
  await click(p,'switch','sword');
  assert.equal(await get(p,'install','width').count(),0);
  assert.equal(await get(p,'install','greed').count(),1);
  await click(p,'samples');await click(p,'sample',8);
  assert.ok(await p.locator('.issue').count()>0);
  await click(p,'tab','trace');assert.match(await value(p,'analysis'),/相斥/);
  await click(p,'switch','pickaxe');await check('2.003×',4,5,'2/8');
  await click(p,'tab','materials');
  await p.locator('[data-act="recipe"][data-v="gear_pickaxe"]').click();
  assert.equal(await p.locator('.table span').count(),9);
  await click(p,'cancel');
  await click(p,'bill','all');assert.match(await value(p,'analysis'),/基板/);
  await click(p,'tab','suit');assert.match(await value(p,'analysis'),/穿戴 2/);
  await p.fill('#search','反转');assert.equal(await p.locator('.rune').count(),1);
  await p.fill('#search','找不到模块');await click(p,'resetSearch');
  await click(p,'filter','logic');assert.equal(await p.locator('.rune').count(),4);
  await click(p,'filter','all');
  await click(p,'archive');
  await p.fill('#saveName','<b>测试 & 特殊字符</b>');await click(p,'record');
  assert.equal(await p.locator('.record b').first().innerText(),'<b>测试 & 特殊字符</b>');
  await click(p,'cancel');await click(p,'clear');
  await click(p,'archive');await click(p,'load',0);
  await check('2.003×',4,5,'2/8');
  await p.reload();await p.waitForSelector('#boost');
  await p.evaluate(()=>Object.defineProperty(navigator,'clipboard',{value:{writeText:async text=>{window.benchCopied=text;}}}));
  await check('2.003×',4,5,'2/8');
  await click(p,'share');
  const code=await p.locator('#outCode').inputValue();
  await click(p,'copy');
  assert.equal(await p.evaluate(()=>window.benchCopied),code);
  const txt=await download(p,'file'),png=await download(p,'image');
  assert.match(txt.name,/\.txt$/);
  assert.equal(txt.bytes.toString().trim().split(/\r?\n/)[0],code);
  assert.equal(png.bytes.readUInt32BE(16),1280);assert.equal(png.bytes.readUInt32BE(20),810);
  if(snaps)writeFileSync(join(target,'share.png'),png.bytes);
  await p.fill('#inCode',code+'x');assert.ok(await get(p,'import').isDisabled());
  await click(p,'cancel');await click(p,'clear');await click(p,'share');
  await p.locator('#fileInput').setInputFiles({name:txt.name,mimeType:'text/plain',buffer:txt.bytes});
  await click(p,'import');await check('2.003×',4,5,'2/8');
  await click(p,'archive');await click(p,'forget',0);await click(p,'confirmForget',0);
  assert.equal(await p.locator('.record').count(),0);
  await click(p,'cancel');
  await click(p,'time');await click(p,'clock',0);await click(p,'confirmTime');
  await check('1×',4,0,'2/8');
  await click(p,'help');assert.match(await value(p,'dialogBody'),/指令与副作用/);await p.keyboard.press('Escape');
  await click(p,'samples');await click(p,'sample',5);
  await click(p,'rank');await p.locator('#goal').selectOption('boost');
  await p.waitForSelector('.rank-result');assert.match((await value(p,'rankView')).replace(/,/g,''),/40320/);
  await click(p,'cancel');
}
async function layout(p,label) {
  const failures=await p.evaluate(()=>{
    const errors=[];
    if(document.documentElement.scrollWidth>innerWidth+1)errors.push('page overflow');
    for(const el of document.querySelectorAll('button:not(.slot),.slot-name,.reading,.metric,.title,.gearbar,.totals div,#dialogBody,.tags,.belt,.actions,.record,.recipe,.trace-title,.capacity')) {
      if(el.clientWidth>1 && el.scrollWidth>el.clientWidth+1) errors.push([el.className,el.textContent.slice(0,25),el.scrollWidth-el.clientWidth]);
    }
    for(const el of document.querySelectorAll('.slot-name,.reading,.ordinal,.tag,.brand h1,.metric strong,.metric>span,.rune>span,.slot img,.work-head h2')) {
      const r=el.getBoundingClientRect(),pr=el.parentElement.getBoundingClientRect();
      if(r.width>1 && (r.left<pr.left-1||r.right>pr.right+1)) errors.push(['bounds',el.className,el.innerText]);
    }
    return errors;
  });
  if(failures.length)errors.push([label,failures]);
}
async function responsive(p){
  const widths=[320,360,390,432,540,620,740,741,768,820,915,1024,1140,1280,1536];
  for(const i of [0,5,9,13]){
    await click(p,'samples');await click(p,'sample',i);
    if(i===9)await click(p,'wear','chestplate');
    for(const width of widths) {
      await p.setViewportSize({width,height:760});await layout(p,'sample='+i+' w='+width);
    }
  }
  for(const width of [320,390,1024]) {
    await p.setViewportSize({width,height:720});
    for(const key of ['summary','suit','trace','materials']){
      await click(p,'tab',key);await layout(p,'tab '+key+' '+width);
    }
    for(const action of ['samples','archive','rank','share','time','help']){
      await click(p,action);await layout(p,'dialog '+action+' '+width);
      await p.locator('#closeModal').click();
    }
  }
}
async function allChecks(){
  const p=await make(1320,850);
  await exercise(p);
  await click(p,'samples');await click(p,'sample',0);
  await get(p,'slot',0).dragTo(get(p,'slot',1));
  assert.equal(await value(p,'boost'),'2.86×');
  await get(p,'slot',0).click({button:'right'});
  assert.match(await value(p,'capacity'),/2 \/ 4/);
  await responsive(p);await p.context().close();
  const phone=await make(390,844,true);
  await exercise(phone);
  await get(phone,'slot',0).tap();await get(phone,'slot',1).tap();
  assert.match(await get(phone,'slot',1).innerText(),/增广/);await phone.context().close();
  const offline=await make(390,800,true,true);
  await click(offline,'clear');await click(offline,'install','copy');
  assert.match(await value(offline,'saveState'),/禁止保存/);
  await click(offline,'share');assert.match(await offline.locator('#outCode').inputValue(),/^UT1/);
  await offline.context().close();
}
try{
  if(snaps)await shots();
  await allChecks();
  assert.deepEqual(errors,[]);
  console.log('Browser PASS · offline desktop, touch, blocked storage, full UT1, text + PNG, 60 viewports and 18 dialogs');
}finally{await browser.close();}
