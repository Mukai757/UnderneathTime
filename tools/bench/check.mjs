import assert from 'node:assert/strict';
import { inputs } from './inputs.mjs';
import { create } from './model.mjs';
import { describe } from './effects.mjs';

const n=Number(process.argv[2]||4200);
assert.ok(n>0 && n<=20000 && Number.isSafeInteger(n));
const { data,tests } = inputs(n);
const m=create(data), verified=new Set(), marks=new Set();
assert.equal(tests.length,8*n);
const near=(x,y)=>assert.ok(Math.abs(+x- +y)<1e-8, x+' != '+y);
for(const line of tests) {
  const [,mount,depth,pieces,ench,s,limit,steps,load,cost,b,p,a,h,v]=line.split('\t');
  const seq=s?s.split(','):[];
  assert.equal(m.fit(mount,+depth,seq),'');
  const c=m.run(seq,ench==='1',+pieces);
  near(m.limit(+depth,seq),limit);
  for(const [k,e] of Object.entries({steps,load,cost,blade:b,pickaxe:p,armour:a})) near(c[k],e);
  assert.equal(c.history.map(r=>r.note+':'+r.out).join(','),h);
  for(const i of c.history) marks.add(i.note);
  const lv=v?v.split(','):[];
  assert.equal(Object.keys(c.levels).length,lv.length);
  for(const value of lv) {
    const [key,power,grade]=value.split(':');
    near(c.levels[key],power);near(c.grades[key],grade);
    const effect=describe(key,c.levels[key],c.grades[key],{id:mount},String,String);
    assert.ok(effect.short && effect.detail && !/undefined|NaN/.test(JSON.stringify(effect)));
    verified.add(key);
  }
}
if(n>=3000) {assert.equal(verified.size,29);assert.equal(marks.size,5);}
assert.equal(m.keys.join(','),'copy,regrow,loop,amplify,stability,inversion,repair,overclock,greed,execution,challenge,launch,rift,combo,aura,corrosion,crush,reversal,transport,heat,width,byproduct,convert,knowledge,preservation,static_time,shield,speed,haste,purge,lantern,magnet,evade,jump');
const state=m.fresh();
assert.equal(m.outfit(state).here.boost,3.42);
assert.equal(m.outfit(state).here.cost,1);
assert.equal(m.materials(state).plates,4);
assert.equal(m.materials(state).total.brass_plate,5);
assert.equal(m.materials(state).total.time_fragment,2);
for(const sample of m.examples) {
  m.apply(state,sample);
  assert.equal(m.fit(sample.id,sample.depth,sample.seq),'');
  assert.deepEqual(m.decode(m.encode(state)),state);
  const bill=m.materials(state);
  assert.equal(bill.plates,1+sample.seq.length+sample.depth);
  assert.equal(bill.extra,bill.plates%2);
}
assert.equal(m.outfit(state).pieces,4);
const full=m.outfit(state);
near(full.guard,1-.8**3*.77); // The chestplate's inversion consumes 3 heat.
assert.equal(full.preservation,2);
near(full.chance,1/3);
assert.throws(()=>m.decode('UT1:<script>'));
assert.throws(()=>m.decode(m.encode(state).slice(0,-2)+'xx'));
assert.ok(m.fit('sword',0,['width']));
assert.ok(m.fit('pickaxe',0,['overclock','overclock']));
assert.ok(m.fit('boots',0,['amplify','jump','speed']));
const pick=m.fresh();
m.apply(pick,m.examples[1]);
const best=m.rank(m.outfit(pick).here,'cost')(100);
assert.equal(best.tested,6);near(best.result.pickaxe,3.42);assert.equal(best.result.cost,1);
m.apply(pick,m.examples.find(x=>x.seq.length===8));
const all=m.rank(m.outfit(pick).here,'boost')(50000);
assert.equal(all.tested,40320);assert.ok(all.done);
console.log('JAVA ↔ JS PASS',tests.length,'layouts,',verified.size,'effect types,',marks.size,'slot states,',
  m.examples.length,'examples,',all.tested,'permutations,',Object.keys(data.items).length,'recipes');
