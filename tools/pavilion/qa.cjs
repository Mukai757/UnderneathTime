/* End-to-end checks for the local-only guide. No game or application profile. */
const {chromium}=require('playwright');
const {strict:assert}=require('node:assert');
const fs=require('node:fs');
const path=require('node:path');
const {pathToFileURL}=require('node:url');
const file=path.join(__dirname,'星穹观测台搭建图.html');
const url=pathToFileURL(file).href;
const spec=JSON.parse(fs.readFileSync(path.join(__dirname,'../stellar/pavilion.json'),'utf8').replace(/^\uFEFF/,''));
const [W,H,L]=spec.size;
const [ax,ay,az]=spec.anchor;
const images=process.env.ART_PROOF;
const problems=[];
const tick=p=>p.evaluate(()=>new Promise(r=>requestAnimationFrame(()=>requestAnimationFrame(()=>r()))));
const tap=async(p,s)=>{await p.locator(s).first().click();await tick(p)};
const text=(p,s)=>p.locator(s).innerText();
const checkShot=async(p,name)=>{
  if(!images)return;
  await tick(p);
  await p.screenshot({path:path.join(images,'pavilion-'+name+'.png')});
};
const shape={width:1366,height:768};
async function open(browser,{size=shape,touch=false,privateMode=false}={}){
  const p=await browser.newPage({viewport:size,offline:true,hasTouch:touch,isMobile:touch,locale:'zh-CN'});
  p.setDefaultTimeout(4500);
  if(privateMode)await p.addInitScript(()=>{
    Object.defineProperty(window,'localStorage',{get(){throw new DOMException('Disabled','SecurityError')}});
  });
  p.on('pageerror',e=>problems.push(String(e)));
  p.on('console',m=>{if(m.type()==='error')problems.push(m.text().slice(0,400))});
  p.on('request',req=>{if(req.url()!==url&&!req.url().startsWith('data:'))problems.push('external resource '+req.url().slice(0,90))});
  await p.goto(url);
  await p.waitForFunction(()=>typeof studio!=='undefined'&&studio.disp.length>0);
  await tick(p);
  return p;
}
function quantities(list){
  const count=new Map();
  for(const [x,y,z,i] of list){
    const state=spec.palette[i];
    const amount=state.id.endsWith('_slab')&&state.properties.type==='double'?2:1;
    count.set(state.id,(count.get(state.id)||0)+amount);
  }
  return Object.fromEntries([...count].sort());
}
async function rows(p){
  return p.locator('#stockRows [data-item]').evaluateAll(els=>Object.fromEntries(els.map(row=>[
    row.dataset.item,Number(row.querySelector('strong').textContent.replaceAll(',',''))
  ]).sort()));
}
async function survey(browser){
  const p=await open(browser);
  assert.deepEqual(await p.evaluate(()=>D.blocks),spec.blocks);
  assert.deepEqual(await p.evaluate(()=>D.size),spec.size);
  assert.deepEqual(await p.evaluate(()=>D.anchor),spec.anchor);
  assert.deepEqual(await p.evaluate(()=>D.palette.map(x=>[x.id,x.label,x.props])),
    spec.palette.map(x=>[x.id,x.label,Object.fromEntries(Object.entries(x.properties||{}).map(([k,v])=>[k,String(v).toLowerCase()]))]));
  const all=quantities(spec.blocks);
  assert.deepEqual(await rows(p),all);
  assert.equal(await p.evaluate(()=>studio.disp.length),spec.blocks.length);
  await checkShot(p,'1366');
  await tap(p,'#orb');assert.equal(await p.evaluate(()=>S.orbit),false);
  await tap(p,'#orb');assert.equal(await p.evaluate(()=>S.orbit),true);
  await tap(p,'button[data-view="plan"]');
  for(let y=0;y<H;y++){
    await tap(p,'[data-floor="'+y+'"]');
    assert.deepEqual(await rows(p),quantities(spec.blocks.filter(b=>b[1]===y)),'stock level '+y);
    if(y===3)await checkShot(p,'plan');
  }
  const proof=await p.evaluate(()=>{
    let cells=0,empty=0,sky=0;
    for(let q=0;q<4;q++)for(let y=0;y<H;y++){
      S.turn=q;S.level=y;studio.draw();
      const {ox,oy,unit}=studio.geom;
      for(let z=0;z<L;z++)for(let x=0;x<W;x++){
        const [i,j]=q===0?[x,z]:q===1?[L-z-1,x]:q===2?[W-x-1,L-z-1]:[z,W-x-1];
        const hit=studio.hit(ox+(i+.5)*unit,oy+(j+.5)*unit);
        if(!hit||hit[0]!==x||hit[1]!==y||hit[2]!==z)throw Error('bad hit '+[x,y,z,q]);
        if(hit[3]<0)empty++;
        else cells++;
        if(x===AX&&z===AZ&&y>AY){
          if(hit[3]!==-1||!between(...hit))throw Error('sky occlusion');
          sky++;
        }
      }
    }
    return {cells,empty,sky};
  });
  assert.deepEqual(proof,{cells:4*spec.blocks.length,empty:4*(W*H*L-spec.blocks.length),sky:4*(H-ay-1)});
  await tap(p,'button[data-view="solid"]');
  const stats=await p.evaluate(()=>{
    S.yaw=initialYaw;S.pitch=initialPitch;S.cut='slice';
    const data=[];
    for(let y=0;y<H;y++){
      S.level=y;studio.draw();
      const only=studio.disp.length;
      if(!studio.disp.every(p=>p.b[1]===y))throw Error('wrong slice');
      S.cut='lower';studio.draw();
      const built=studio.disp.length;
      if(!studio.disp.every(p=>p.b[1]<=y))throw Error('wrong lower');
      data.push([only,built]);S.cut='slice';
    }
    return data;
  });
  for(let i=0;i<H;i++)assert.deepEqual(stats[i],[spec.blocks.filter(b=>b[1]===i).length,spec.blocks.filter(b=>b[1]<=i).length]);
  await p.close();
  console.log('PASS input, '+spec.blocks.length+' occupied positions, '+Object.keys(all).length+' stock totals, '+H+' floor lists, '+(proof.cells+proof.empty)+' plan cells, '+(H*2)+' 3D sections');
}
async function input(browser){
  const p=await open(browser);
  const box=await p.locator('#map').boundingBox();
  await p.mouse.move(box.x+190,box.y+180);await p.mouse.down();await p.mouse.move(box.x+310,box.y+222,{steps:7});await p.mouse.up();
  assert(await p.evaluate(()=>Math.abs(S.yaw-initialYaw)>.1));
  await p.mouse.wheel(0,-170);await p.waitForFunction(()=>S.zoom>1.12);
  await tap(p,'#reset');
  const block=await p.evaluate(()=>{
    for(let k=studio.disp.length-1;k>=0;k--){
      const a=studio.disp[k],x=Math.floor(a.x+a.s/2),y=Math.floor(a.y+a.s/2);
      if(y<120||y>studio.h-110)continue;
      if(studio.hit(x,y)===a.b)return [x,y,a.b];
    }
    return null;
  });
  assert(block);await p.mouse.click(box.x+block[0],box.y+block[1]);await tick(p);
  assert.deepEqual(await p.evaluate(()=>S.pin),block[2]);
  await tap(p,'[data-act="toPlan"]');
  assert.equal(await p.evaluate(()=>S.view),'plan');
  assert.equal(await p.evaluate(()=>S.level),block[2][1]);
  await tap(p,'#inspector .dismiss');
  await tap(p,'[data-floor="'+ay+'"]');await tap(p,'#reset');
  await p.keyboard.press('ArrowRight');assert.equal(await p.evaluate(()=>S.turn),1);
  await p.keyboard.press('ArrowUp');assert.equal(await p.evaluate(()=>S.level),ay+1);
  await tap(p,'#compass');
  assert.equal(await p.evaluate(()=>S.turn),0);
  const [x,y]=await p.evaluate(()=>{
    const {ox,oy,unit}=studio.geom;return [ox+(AX+.5)*unit,oy+(AZ+.5)*unit];
  });
  await p.mouse.click(box.x+x,box.y+y);await tick(p);
  assert.match(await text(p,'#inspector'),/向上留空/);
  await tap(p,'#inspector .dismiss');
  await tap(p,'#trace');await tap(p,'#axes');
  assert(await p.evaluate(()=>!S.trace&&!S.axes));
  await p.keyboard.press('f');await tick(p);
  assert(!await p.locator('#paper').isVisible());
  await p.keyboard.press('Escape');await tick(p);assert(await p.locator('#paper').isVisible());
  await tap(p,'[data-panel="points"]');
  assert.deepEqual(await p.evaluate(()=>studio.disp.length),9);await checkShot(p,'targets');
  const offsets=[[0,0,0],[0,0,-2],[2,0,0],[0,0,2],[-2,0,0],[0,-1,-6],[6,5,0],[0,-1,6],[-6,5,0]];
  for(let i=0;i<9;i++){
    const [dx,dy,dz]=offsets[i];
    await tap(p,'[data-target="'+i+'"]');
    const pos=await p.evaluate(()=>[S.view,...S.pin.slice(0,3),MAT[S.pin[3]].id]);
    assert.deepEqual(pos,['plan',ax+dx,ay+dy,az+dz,i===0?'underneathtime:time_altar':i<5?'underneathtime:pedestal':'underneathtime:star_inlay']);
  }
  await tap(p,'#refPoint');await tap(p,'[data-ref="zero"]');await tap(p,'#apply');
  assert.deepEqual(await p.evaluate(()=>coord(D.anchor)),spec.anchor);
  await tap(p,'#originBtn');await tap(p,'[data-ref="world"]');
  const values=[-223,70,3251];
  await p.selectOption('#baseChoice','altar');
  for(let i=0;i<3;i++)await p.fill('#origin'+i,String(values[i]));
  await checkShot(p,'coordinates');
  await tap(p,'#apply');
  assert.deepEqual(await p.evaluate(()=>coord(D.anchor)),values);
  assert.deepEqual(await p.evaluate(()=>coord([0,0,0])),values.map((n,i)=>n-spec.anchor[i]));
  await tap(p,'#helpBtn');
  assert.match(await text(p,'#modalBody'),/先备份存档/);
  assert.equal(await text(p,'#command'),'/place template underneathtime:star_pavilion ~ ~ ~');
  await tap(p,'#seeNine');
  assert.equal(await p.evaluate(()=>S.nine),true);
  await tap(p,'[data-panel="stock"]');
  await tap(p,'[data-cut="all"]');
  await tap(p,'[data-scope="all"]');
  await p.fill('#search','quartz_stairs');
  assert.equal(await p.locator('.stock-item').count(),1);
  await tap(p,'.stock-item');await tap(p,'#selection [data-act="variants"]');
  const stairs=spec.palette.map((s,i)=>[s,i]).filter(([s])=>s.id.endsWith('quartz_stairs'));
  await checkShot(p,'states');
  assert.equal(await p.locator('[data-variant]').count(),stairs.length+1);
  for(const [state,i] of stairs){
    const n=Number(await p.locator('[data-variant="'+i+'"] b').nth(1).innerText());
    assert.equal(n,spec.blocks.filter(b=>b[3]===i).length,'directional count '+i);
  }
  const which=stairs[0][1];
  await tap(p,'[data-variant="'+which+'"]');await tap(p,'[data-act="only"]');
  assert.equal(await p.evaluate(()=>studio.disp.length),spec.blocks.filter(b=>b[3]===which).length);
  await tap(p,'[data-act="seek"]');
  const active=await p.evaluate(()=>S.level);
  assert(spec.blocks.find(b=>b[1]===active&&b[3]===which));
  await tap(p,'#selection .dismiss');await p.fill('#search','');
  await tap(p,'#listBtn');assert((await p.inputValue('#copyArea')).includes('楼梯'));
  await tap(p,'#closeModal');
  await tap(p,'[data-scope="left"]');await tap(p,'#mark');
  assert.deepEqual(await rows(p),quantities(spec.blocks.filter(b=>b[1]!==active)));
  await p.reload();await tick(p);
  assert(await p.evaluate(y=>done.has(y),active));assert.deepEqual(await p.evaluate(()=>coord(D.anchor)),values);
  await tap(p,'#undo');await tap(p,'#clearMarks');await tap(p,'#clearMarks');await tap(p,'#closeModal');
  assert.equal(await p.evaluate(()=>done.size),0);
  await tap(p,'button[data-view="photo"]');
  const views=await p.evaluate(()=>D.views.length);
  assert.equal(views,3);
  for(let i=0;i<views;i++){
    await tap(p,'[data-photo="'+i+'"]');
    await p.waitForFunction(()=>studio.photos[S.photo].naturalWidth>0);
    assert.equal(await p.evaluate(()=>S.photo),i);await checkShot(p,'screen-'+i);
  }
  await p.close();
  console.log('PASS pointer, keys, modes, compass, nine targets, sky column, three references, '+stairs.length+' stair states, list, marks, reload, '+views+' offline game photographs');
}

async function responsive(browser){
  const sizes=[[320,650],[360,640],[375,812],[390,844],[412,915],[430,932],[490,827],[560,800],[600,950],[768,1024],[800,630],[801,700],[900,690],[970,650],[1024,768],[1280,720],[1366,768],[1440,920],[1536,864],[1680,1050],[1920,1080]];
  const p=await open(browser);
  for(const [width,height] of sizes){
    await p.setViewportSize({width,height});await tick(p);
    const failed=await p.evaluate(()=>{
      const errors=[];
      if(document.documentElement.scrollWidth>window.innerWidth+1)errors.push('page overflow');
      if(document.querySelector('#mast').scrollWidth>window.innerWidth+1)errors.push('header overflow');
      for(const s of ['#mast','#action','#layerJump','#timeline','#levels','#counts','#paper','.level-row','#stockRows']){
        const t=document.querySelector(s),b=t.getBoundingClientRect();
        if(b.width===0||b.left< -1||b.right>window.innerWidth+1||t.scrollWidth>t.clientWidth+2)errors.push(s+' overflows '+[b.left,b.right,t.scrollWidth,t.clientWidth]);
      }
      if(!studio.disp.length||studio.unit<5)errors.push('projection clipped');
      if(window.innerWidth>800&&document.body.scrollHeight>window.innerHeight+1)errors.push('unexpected vertical scroll');
      return errors;
    });
    if(failed.length)await checkShot(p,'fail-'+width);
    assert.deepEqual(failed,[],'viewport '+width+' × '+height+' '+failed.join(', '));
    if([360,390,1024,1920].includes(width))await checkShot(p,String(width));
  }
  await p.close();
  console.log('PASS '+sizes.length+' mobile, tablet, desktop and wide views');
}
async function fingers(browser){
  const p=await open(browser,{size:{width:390,height:844},touch:true,privateMode:true});
  const cdp=await p.context().newCDPSession(p);
  const send=(type,coords)=>cdp.send('Input.dispatchTouchEvent',{type,touchPoints:coords.map(([x,y],i)=>({x,y,id:i+1}))});
  await send('touchStart',[[117,301]]);
  for(let i=1;i<=7;i++)await send('touchMove',[[117+13*i,301+i*4]]);
  await send('touchEnd',[]);await tick(p);
  assert(await p.evaluate(()=>Math.abs(S.yaw-initialYaw)>.14));
  await send('touchStart',[[113,310],[246,310]]);
  for(let i=1;i<=6;i++)await send('touchMove',[[113-10*i,310],[246+10*i,310]]);
  await send('touchEnd',[]);await tick(p);
  assert(await p.evaluate(()=>S.zoom>1.4));
  await p.tap('#reset');await p.tap('button[data-view="plan"]');
  await p.tap('[data-floor="'+ay+'"]');await tick(p);
  const [x,y]=await p.evaluate(()=>{
    const box=document.querySelector('#map').getBoundingClientRect();
    const {ox,oy,unit}=studio.geom;
    return [box.x+ox+(AX+.5)*unit,box.y+oy+(AZ+.5)*unit];
  });
  await p.touchscreen.tap(x,y);await tick(p);
  assert.match(await text(p,'#inspector'),/时流祭坛/);
  await p.tap('#mark');assert.match(await text(p,'#meterLabel'),/仅本页/);
  await p.tap('[data-panel="points"]');await tick(p);
  await checkShot(p,'touch-nine');
  await p.tap('[data-target="7"]');await tick(p);
  assert.match(await text(p,'#inspector'),/星砂嵌板/);
  await p.tap('#originBtn');await p.tap('[data-ref="world"]');
  await p.fill('#origin0','-29000000');await p.fill('#origin2','28221237');await p.tap('#apply');
  await tick(p);
  assert(await p.evaluate(()=>document.documentElement.scrollWidth<=window.innerWidth+1));
  await checkShot(p,'touch-plan');
  await p.close();
  console.log('PASS real Chromium touch events, pinch zoom, altar tap, nine locations and blocked local storage');
}
async function run(){
  const browser=await chromium.launch({headless:true,executablePath:process.env.CHROME||undefined,
    args:['--disable-background-networking','--no-first-run']});
  try{
    await survey(browser);
    await input(browser);
    await responsive(browser);
    await fingers(browser);
    assert.deepEqual(problems,[]);
    console.log('PASS no external requests or console errors');
  }finally{await browser.close()}
}
run().catch(e=>{console.error(e);process.exitCode=1});

