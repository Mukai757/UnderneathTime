// Browser QA for the offline book. Requires Playwright and an isolated Chromium launch.
// CHROME_PATH may point to a local Chrome executable. No web server or network is needed.
const {chromium}=require('playwright');
const assert=require('node:assert/strict');
const fs=require('node:fs');
const path=require('node:path');
const {pathToFileURL}=require('node:url');
(async()=>{
  const root=pathToFileURL(path.join(__dirname,'时之书工艺图录.html')).href;
  const opts={headless:true,args:['--disable-background-networking','--disable-default-apps','--no-first-run']};
  const exe=process.env.CHROME_PATH||'C:/Program Files/Google/Chrome/Application/chrome.exe';
  if(fs.existsSync(exe))opts.executablePath=exe;
  const browser=await chromium.launch(opts);
  const errors=[];
  try{
    const page=await browser.newPage({viewport:{width:1370,height:900},locale:'zh-CN',offline:true});
    page.setDefaultTimeout(6000);
    page.on('pageerror',e=>errors.push(e.stack||String(e)));
    page.on('console',e=>{if(e.type()==='error')errors.push(e.text())});
    page.on('request',req=>{if(!req.url().startsWith(root)&&!req.url().startsWith('data:'))errors.push(req.url())});
    await page.goto(root);
    const inspect=fn=>page.evaluate(fn);
    const click=s=>page.locator(s).first().click();
    const wait=s=>page.waitForSelector(s);
    const snap=async tag=>{
      if(!process.env.CAPTURE)return;
      const d=process.env.ATLAS_PROOF||path.join(__dirname,'.proof');
      fs.mkdirSync(d,{recursive:true});
      await page.screenshot({path:path.join(d,tag+'.png')});
    };
    const go=async(hash,selector)=>{
      await page.goto(root+hash);
      await page.waitForFunction(([h,s])=>location.hash===h&&document.querySelector(s),[hash,selector]);
    };
    await wait('.hero');
    assert.deepEqual(await inspect(()=>[allKeys.length,R.length,Object.keys(F).length,document.querySelectorAll('.hit').length]),[246,199,4,246]);
    assert.deepEqual(await inspect(()=>TARGET),[[7,11,5],[0,5,0],[5,11,7]]);
    assert.equal(await inspect(()=>[...document.images].every(i=>i.complete&&i.naturalWidth>0)),true);
    await snap('home');
    await page.keyboard.press('/');
    assert.equal(await inspect(()=>document.activeElement.id),'q');
    await page.locator('#q').fill('underneathtime:spindle');
    assert.equal(await inspect(()=>$('#hits .hit').dataset.key),'spindle');
    await page.locator('#q').fill('时之砂');
    await click('#uses');
    assert.equal(await inspect(()=>[...$$('#hits .hit')].some(a=>a.dataset.key==='moon_lens')),true);
    await click('[data-act=filter][data-key=rite]');
    await click('#hits [data-key=moon_lens]');await wait('.ritemat');
    assert.deepEqual(await inspect(()=>[$$('.offer').length,Object.keys(selected.mat).length,selected.sign]),[4,3,0]);
    assert.equal(await inspect(()=>{
      const center=$('.ritemat .station').getBoundingClientRect();
      return $$('.offer').every(el=>{const b=el.getBoundingClientRect();return Math.abs(b.x-center.x)+Math.abs(b.y-center.y)>=1.99*center.width});
    }),true);
    await click('[data-act=pin]');
    await click('[data-act=reset]');
    await click('[data-act=filter][data-key=pin]');
    assert.equal(await page.locator('#hits .hit').count(),1);
    await click('[data-act=reset]');
    await page.locator('#runs').fill('3'); await click('[data-act=more]');
    assert.equal(await inspect(()=>runs),4);
    await click('[data-act=addRecipe]');
    await snap('altar');
    await click('[data-nav=plan]');await wait('.planline');
    assert.deepEqual(await inspect(()=>[calculate().life,calculate().cheaper,calculate().leaf.time_sand]),[240,180,8]);
    await click('#alltuned');
    await click('[data-act=expandCraft]');
    assert.deepEqual(await inspect(()=>[calculate().leaf['minecraft:amethyst_shard'],calculate().leaf['minecraft:redstone'],calculate().life,memo.tuned]),[4,4,240,true]);
    await click('[data-have="minecraft:redstone"]');
    assert.equal(await inspect(()=>memo.checked['minecraft:redstone']),4);
    await page.reload();await wait('.planline');
    assert.equal(await page.locator('[data-have="minecraft:redstone"]').isChecked(),true);
    await click('[data-act=lineInc]');
    assert.equal(await page.locator('[data-have="minecraft:redstone"]').isChecked(),false);
    await click('[data-act=undo]');
    assert.equal(await page.locator('[data-have="minecraft:redstone"]').isChecked(),true);
    await click('[data-act=emptyPlan]');await wait('.starter');
    await click('[data-act=example][data-n="0"]');
    assert.equal(await inspect(()=>memo.lines.length),3);
    assert.equal(await inspect(()=>calculate().leaf.brass_plate),7);
    await click('[data-act=expandCraft]');
    assert.equal(await inspect(()=>calculate().steps.find(s=>s.k==='brass_plate').left),1);
    await snap('planview');
    await click('[data-act=emptyPlan]');
    await click('[data-nav=chart]');await wait('.dial');
    await click('[data-act=zero]');await click('[data-act=tune][data-n="0"][data-key="-1"]');
    assert.equal(await inspect(()=>memo.dials[0]),11);
    for(const i of [0,1,2]){
      await go('#chart/'+i,'.dial');await click('[data-act=align]');await wait('.positive');
      assert.deepEqual(await inspect(()=>memo.dials),await page.evaluate(i=>TARGET[i],i));
    }
    await snap('chart');
    for(const k of ['spindle','rift_miner','distiller','clock_tower']){
      await go('#frames/'+k,'.blueprint');
      await page.waitForFunction(k=>bpKey===k,k);
      const count=await inspect(()=>F[bpKey].cells.length);
      await click('[data-act=rotate]');await click('[data-act=view][data-key=split]');
      await wait('.split');
      const index=await inspect(()=>F[bpKey].h);
      for(let y=-1;y<=index;y++){
        await click('[data-act=layer][data-n="'+y+'"]');
        const actual=await page.locator('[data-act=cell]').count();
        assert.equal(actual,await page.evaluate(y=>F[bpKey].cells.filter(c=>c[1]===y).length,y));
        await click('[data-act=layerDone]');
      }
      assert.equal(await inspect(()=>memo.built[bpKey].length),count);
      await click('[data-act=cell]');
      await click('[data-act=frameLeft]');
      assert.equal(await inspect(()=>memo.lines.at(-1).parts.length),1);
      await click('[data-act=clearFrame]');
      await click('[data-act=frameAll]');
      assert.equal(await inspect(()=>memo.lines.at(-1).parts.length),count);
    }
    await go('#item/eternity','.variantSel, .variantsel');
    assert.equal(await page.locator('.variantsel a').count(),3);
    await click('.variantsel a:nth-child(2)');await wait('.estimate');
    await click('.estimate summary');await page.locator('#supply').selectOption('year_producer');await page.locator('#power').selectOption('space_producer_5');
    assert.match(await page.locator('#eta').textContent(),/12 秒/);
    await snap('machine');
    await go('#item/hourglass_2','.mustEmpty');
    await go('#item/minecraft:iron_ingot','.identity');
    await go('#index/craft','.picks');
    assert.equal(await page.locator('.result').count(),106);
    await go('#index/mill','.picks');
    await page.waitForFunction(()=>document.querySelectorAll('.result').length===73);
    await go('#index/rite','.picks');
    await page.waitForFunction(()=>document.querySelectorAll('.result').length===20);
    await go('#index/wild','.picks');
    await page.waitForFunction(()=>document.querySelectorAll('.result').length===26);
    console.log('PASS interactions / sources / recipes / four frames / star dials / plan / persistence');
    const audit=await inspect(()=>{
      const failures=[];
      const check=(ok,msg)=>{if(!ok)failures.push(msg)};
      const main=$('#article');
      for(const k of allKeys){
        main.innerHTML=itemPage(k);
        check($('h1')?.textContent===nm(k),'无物品 '+k);
        for(const a of $$('main a[href^="#item/"]')){
          const [,target,index]=a.hash.split('/');
          check(Object.hasOwn(I,target)&&(!index||R[Number(index)]?.out===target),'坏链接 '+k+' '+a.hash);
        }
        check(!main.textContent.includes('undefined'),'字段缺失 '+k);
      }
      for(const r of R){
        main.innerHTML=itemPage(r.out,r.idx);
        check(selected===r,'未选配方 '+r.id);
        check($$('.billrow').length===Object.keys(r.mat).length,'用量栏 '+r.id);
        if(r.t==='craft')check($$('.matrix>.slot').length===9,'配方格子 '+r.id);
        if(r.t==='mill')check($$('.feed .slot').length===Object.keys(r.mat).length,'加工 '+r.id);
        if(r.t==='rite')check($$('.ritemat .offer').length===4,'仪式 '+r.id);
        const c=calculate([{kind:'r',ref:r.idx,runs:7}],{});
        for(const [k,n] of Object.entries(r.mat))check(c.leaf[k]===n*7,'用量 '+r.id);
        if(r.t==='mill')check(c.fe===r.fe*7&&c.mb===r.mb*7&&c.ticks===r.ticks*7,'能耗 '+r.id);
        if(r.t==='rite')check(c.life===r.life*7&&c.cheaper===Math.floor(r.life*3/4)*7,'仪式费用 '+r.id);
      }
      const mine=R.find(r=>r.station==='rift_miner'&&r.out==='void_crystal');
      let loop=false;
      try{calculate([{kind:'i',ref:'void_crystal',runs:10}],{void_crystal:mine.idx})}catch{loop=true}
      check(loop,'循环未拒绝');
      return failures;
    });
    assert.deepEqual(audit,[]);
    console.log('PASS 246 item pages / 199 recipes / links / 7-batch costs / cycle prevention');
    await page.reload();
    for(const width of [320,360,390,590,600,768,800,901,980,1024,1151,1366,1600]){
      await page.setViewportSize({width,height:840});
      const overflow=await inspect(()=>{
        const main=$('#article'),bad=[];
        const check=(id,html)=>{
          main.innerHTML=html;
          if(document.documentElement.scrollWidth>innerWidth+1)bad.push(id+' page +'+(document.documentElement.scrollWidth-innerWidth));
          for(const el of $$('.formula,.amounts,.matrix,.ritemat,.dialrow,.compass,.fieldblock,.layerbar,.framechoices,.counter,.quick,.hiticon,.title,.floor,.subnav,.modelwrap,.planline,.substep,.leaf,.identity')){
            if(el.scrollWidth>el.clientWidth+2)bad.push(id+' '+el.className+' +'+(el.scrollWidth-el.clientWidth));
          }
        };
        check('home',homePage());
        for(const k of ['spindle','rift_miner','distiller','clock_tower'])check(k,blueprintPage(k));
        check('sky',skyPage(2));
        check('plan',planPage());
        check('index',indexPage('mill'));
        for(const k of ['hourglass_2','moon_lens','minecraft:deepslate_diamond_ore','midnight','eternity','module_overclock','clock_tower','time_fragment','void_crystal']){
          for(const r of byOut[k]||[])check(k+' '+r.idx,itemPage(k,r.idx));
        }
        return bad;
      });
      if(overflow.length)errors.push('width='+width+' '+overflow.slice(0,20).join(', '));
    }
    await page.setViewportSize({width:375,height:820});
    await go('#home','.hero');
    await snap('mobileHome');
    await click('#drawerbtn');await wait('.drawer');
    await page.locator('#q').fill('月相透镜');await page.keyboard.press('Enter');
    await wait('.ritemat');
    assert.equal(await page.locator('.drawer').count(),0);
    await snap('mobileAltar');
    await go('#frames/rift_miner','.blueprint');
    await click('[data-act=layer][data-n="0"]');
    await snap('mobileBlueprint');
    await go('#plan','.planline');await snap('mobilePlan');
    assert.deepEqual(errors,[]);
    console.log('PASS 13 screen widths / mobile drawer / zero network or console errors');
  }finally{await browser.close()}
})().catch(e=>{console.error(e);process.exitCode=1});
