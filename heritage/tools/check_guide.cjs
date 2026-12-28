/** Data and focus checks for the static browser atlas. No browser, network or npm packages. */
const {readFileSync,existsSync}=require('node:fs');
const {join}=require('node:path');
const {runInNewContext}=require('node:vm');
const assert=require('node:assert/strict');
const folder=join(__dirname,'..','guide');
const page=readFileSync(process.argv[2]||join(folder,'三城导览.html'),'utf8');
const ids=[...page.matchAll(/ id="([\w-]+)"/g)].map(m=>m[1]);
assert.equal(ids.length,new Set(ids).size,'duplicate HTML IDs');
const script=page.match(/<script>([\s\S]*?)<\/script>/)[1];
const element=(id,dataset={})=>({
  id,dataset,hidden:false,style:{setProperty(){}},classList:{toggle(){},add(){},remove(){}},
  children:[],value:id==='town'?'-1':'',textContent:'',firstElementChild:{},toggleAttribute(){},setAttribute(){},
  set innerHTML(value){
    this.content=value;
    this.children=[...value.matchAll(/<button([^>]*)>/g)].map(([,tag])=>
      element('button',Object.fromEntries([...tag.matchAll(/data-([a-z]+)="([^"]+)"/g)].map(([,k,v])=>[k,v]))));
  },
  get innerHTML(){return this.content||''}
});
const dom=Object.fromEntries(ids.map(id=>[id,element(id)]));
const context={
  document:{getElementById:id=>{assert(id in dom,'missing #'+id);return dom[id]},documentElement:element('root')},
  window:{scrollTo(){}},innerWidth:1366,console,assert,exists:name=>existsSync(join(folder,name)),dom
};
runInNewContext(script,context);
runInNewContext(
  'assert.equal(DATA.maps.length,4);assert.equal(DATA.goods.length,25);'+
  'assert.equal(SIGHTS.length,3);for(const p of SIGHTS)assert(p.startsWith("data:image/webp;base64,"));'+
  'for(let p=0;p<3;p++){sight(p);assert.equal(dom.shot.src,SIGHTS[p]);assert.ok(dom.shotName.textContent.startsWith(DATA.maps[p].title));}'+
  'let signs=0,spots=0;'+
  'for(let i=0;i<4;i++){launch(i);const m=DATA.maps[i];assert(exists(m.pic),m.pic);'+
  'assert.equal(dom.landmarks.children.length,m.spots.length);'+
  'for(let j=0;j<m.spots.length;j++){let p=m.spots[j];spots++;'+
  'assert(p.mx>10&&p.mx<2250&&p.my>255&&p.my<1935,JSON.stringify(p));'+
  'focus(j);assert(!dom.pins.children[j].hidden);assert(zoom>1);focus(-1);assert.equal(zoom,1);}}'+
  'DATA.goods.forEach((g,k)=>{g.shops.forEach((s,i)=>{if(!s)return;locate(k,i);signs++;'+
  'assert(!dom.cart.hidden&&!dom.shopPin.hidden);assert.equal(mapIndex,i);assert.equal(dom.cartWhere.textContent,[s.x,s.y,s.z].join("  "));});});'+
  'assert.equal(signs,45);assert.equal(spots,35);'+
  'mode="old";listGoods();assert.equal(dom.results.textContent,"5 种商品");'+
  'dom.find.value="LOG_2";listGoods();assert.equal(dom.results.textContent,"2 种商品");'+
  'dom.find.value="圆石";dom.town.value="0";listGoods();assert.match(dom.goods.innerHTML,/12分12秒/);'+
  'mode="sell";dom.find.value="";listGoods();assert.equal(dom.results.textContent,"5 种商品");'+
  'assert.equal(dom.memCards.children.length,6);console.log("OK",spots,"locations,",signs,"shop positions");',
  context
);
