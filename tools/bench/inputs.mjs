// Read-only bridge to the production logic, craft data, localisation and pixel art.
import { readFileSync, mkdtempSync, rmSync, existsSync } from 'node:fs';
import { execFileSync } from 'node:child_process';
import { fileURLToPath } from 'node:url';
import { join, dirname, basename, resolve } from 'node:path';
import assert from 'node:assert/strict';
import { catalog } from '../../parts/gear/catalog.mjs';

export const root = dirname(fileURLToPath(import.meta.url));
const main = resolve(root, '../../src/main');
const javaDir = join(main, 'java/cn/mukai/underneathtime/gear');
const assets = join(main, 'resources/assets/underneathtime');
const recipes = join(main, 'resources/data/underneathtime/recipes/gear');
export const read = path => readFileSync(path, 'utf8').replace(/^\uFEFF/, '');
const json = path => JSON.parse(read(path));
const zh = json(join(assets, 'lang/zh_cn.json'));
const vanilla = {
  amethyst_shard:'紫水晶碎片',arrow:'箭',blast_furnace:'高炉',blaze_powder:'烈焰粉',blaze_rod:'烈焰棒',
  blue_ice:'蓝冰',bone:'骨头',book:'书',carrot:'胡萝卜',chain:'锁链',chest:'箱子',clay_ball:'黏土球',
  clock:'时钟',coal:'煤炭',cobblestone:'圆石',compass:'指南针',copper_ingot:'铜锭',diamond:'钻石',
  emerald:'绿宝石',ender_chest:'末影箱',ender_eye:'末影之眼',ender_pearl:'末影珍珠',feather:'羽毛',
  fermented_spider_eye:'发酵蛛眼',flint:'燧石',ghast_tear:'恶魂之泪',glass:'玻璃',glistering_melon_slice:'闪烁的西瓜片',
  gold_ingot:'金锭',gold_nugget:'金粒',golden_apple:'金苹果',golden_pickaxe:'金镐',gunpowder:'火药',
  honey_bottle:'蜂蜜瓶',hopper:'漏斗',iron_ingot:'铁锭',iron_nugget:'铁粒',lantern:'灯笼',lapis_lazuli:'青金石',
  leather:'皮革',magma_cream:'岩浆膏',netherite_ingot:'下界合金锭',obsidian:'黑曜石',piston:'活塞',
  rabbit_foot:'兔子脚',rabbit_hide:'兔子皮',redstone:'红石粉',redstone_torch:'红石火把',rotten_flesh:'腐肉',
  shield:'盾牌',slime_ball:'黏液球',spider_eye:'蜘蛛眼',sugar:'糖',wither_skeleton_skull:'凋灵骷髅头颅'
};
function java(name) {
  const home = process.env.BENCH_JDK || process.env.JAVA_HOME;
  const path = home && join(home, 'bin', name + (process.platform === 'win32' ? '.exe' : ''));
  return path && existsSync(path) ? path : name;
}
function oracle(n) {
  const temp = mkdtempSync(join(root, '.bench-oracle-'));
  const options = { windowsHide:true, encoding:'utf8', maxBuffer:96 * 1024 * 1024, cwd:root };
  try {
    execFileSync(java('javac'), ['-encoding','UTF-8','--release','17','-proc:none','-d',temp,
      ...['Mount','Rune','Circuit'].map(n=>join(javaDir,n+'.java')),join(root,'BenchOracle.java')],options);
    return execFileSync(java('java'),['-cp',temp,'cn.mukai.underneathtime.gear.BenchOracle',String(n)],options);
  } finally {
    // Only remove the temporary directory created by this invocation, inside this tool's root.
    if (dirname(resolve(temp))===root && /^\.bench-oracle-[a-z0-9_-]+$/i.test(basename(temp)))
      rmSync(temp,{recursive:true,force:true});
  }
}
export function inputs(n=0) {
  const gear={}, runes={}, items={}, icons={}, names={}, tests=[];
  for (const row of oracle(n).replace(/[\r\n]+$/,'').split(/\r?\n/)) {
    const [type,key,a,b,c,d,e] = row.split('\t');
    if (type==='constants') assert.deepEqual([+key,+a,+b],[4,8,86400]);
    if (type==='gear') gear[key] = { family:a };
    if (type==='rune') runes[key] = { heat:+a, family:b, passive:c==='true', opposite:d==='-'?null:d, accepts:e.split(',') };
    if (type==='test') tests.push(row);
  }
  function icon(id) {
    const png=readFileSync(join(assets,'textures/item',id+'.png'));
    assert.equal(png.readUInt32BE(16),png.readUInt32BE(20),'Expected a square icon for '+id);
    icons[id]='data:image/png;base64,'+png.toString('base64');
  }
  for (const row of catalog) {
    const recipe = json(join(recipes,row.id+'.json'));
    assert.equal(recipe.type,'minecraft:crafting_shaped');
    assert.equal(recipe.result.item,'underneathtime:'+row.id);
    const label = zh['item.underneathtime.'+row.id];
    assert.equal(label,row.zh);
    const namesByKey = {};
    for (const [key,value] of Object.entries(recipe.key)) {
      const [ns,id] = value.item.split(':');
      assert.ok(ns==='minecraft' || ns==='underneathtime');
      namesByKey[key] = id;
      names[id] = ns==='minecraft'?vanilla[id]:zh['item.underneathtime.'+id];
      assert.ok(names[id],value.item);
    }
    names[row.id] = label;
    const shape = recipe.pattern.map(s=>[...s].map(k=>k===' '?null:namesByKey[k]));
    items[row.id] = { shape, count:recipe.result.count ?? 1 };
    icon(row.id);
    const id=row.id.replace(/^(gear|module)_/,'');
    if (row.id.startsWith('module_')) {
      assert.ok(runes[id],id);
      Object.assign(runes[id], { name:label, text:row.hint, type:row.family });
    } else if (gear[id]) {
      Object.assign(gear[id],{ name:label, text:row.hint });
      icon(row.id+'_active');
    }
  }
  for(const id of ['liber','hourglass_1','time_crystal','star_core','dawn_dial','moon_lens']) icon(id);
  assert.equal(Object.keys(gear).length,8);
  assert.equal(Object.keys(runes).length,34);
  assert.equal(Object.keys(items).length,45);
  assert.ok(Object.values(gear).every(g=>g.name) && Object.values(runes).every(r=>r.name));
  return { data:{gear,runes,items,names,icons}, tests };
}
