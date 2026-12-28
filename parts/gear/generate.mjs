import { catalog, modules } from './catalog.mjs';
import { ui } from './ui.mjs';
import { writeModel } from './model.mjs';
import { fileURLToPath } from 'node:url';
import { dirname, join } from 'node:path';
import { mkdirSync, readFileSync, writeFileSync } from 'node:fs';
import assert from 'node:assert/strict';
const here = dirname(fileURLToPath(import.meta.url));
const root = join(here, '../../src/main/resources');
const namespace = 'underneathtime';
const data = join(root, 'data', namespace);
const assets = join(root, 'assets', namespace);
const write = (file, content) => {
  mkdirSync(dirname(file), { recursive: true });
  writeFileSync(file, JSON.stringify(content, null, 2) + '\n');
};
const idOf = value => value.startsWith('mc:') ? value.replace('mc:', 'minecraft:') : namespace + ':' + value;
const lang = { zh_cn: {}, en_us: {} };
function translate(key, zh, en) {
  assert.equal((zh.match(/%s/g) ?? []).length, (en.match(/%s/g) ?? []).length, 'Unmatched placeholders for ' + key);
  assert.ok(!(key in lang.zh_cn));
  lang.zh_cn[key] = zh.replace(/%(?!s)/g, '%%');
  lang.en_us[key] = en.replace(/%(?!s)/g, '%%');
}
const seen = new Set();
const recipes = [[], [], [], []];
const blocks = ['brass_plate', 'time_diamond', 'chrono_ingot', 'spacetime_alloy'];
for (const item of catalog) {
  const { id, zh, en, hint, english, shape, ingredients, count, stage } = item;
  const title = 'item.' + namespace + '.' + id;
  translate(title, zh, en);
  if (hint) translate(title + '.tip', hint, english);
  const key = {};
  for (const [symbol, input] of Object.entries(ingredients)) {
    assert.ok(shape.some(row => row.includes(symbol)), 'Missing key ' + symbol);
    key[symbol] = { item: idOf(input) };
  }
  for (const row of shape) {
    assert.ok(row.length === shape[0].length && row.length <= 3);
    for (const char of row) assert.ok(char === ' ' || key[char], 'Missing ingredient ' + char);
  }
  for (const mirror of [false, true]) {
    const rendered = JSON.stringify(shape.map(row => (mirror ? Array.from(row).reverse() : Array.from(row)).map(c => key[c]?.item ?? '')));
    if (!mirror) assert.ok(!seen.has(rendered), 'Conflicting recipe ' + id);
    seen.add(rendered);
  }
  const recipe = { type: 'minecraft:crafting_shaped', category: 'equipment', pattern: shape, key,
    result: {item: idOf(id), count} };
  write(join(data, 'recipes', 'gear', id + '.json'), recipe);
  recipes[stage].push(idOf('gear/' + id));

  const hand = ['gear_sword', 'gear_pickaxe', 'gear_void_dagger', 'gear_rift_dagger'].includes(id);
  const active = hand || ['gear_helmet', 'gear_chestplate', 'gear_boots', 'gear_leggings'].includes(id);
  if (active) {
    for (const lit of [false, true]) writeModel(assets, id, lit);
  } else {
    write(join(assets, 'models/item', id + '.json'), {
      parent: 'minecraft:item/generated', textures: {layer0: idOf('item/' + id)}
    });
  }
}
for (const [stage, list] of recipes.entries()) {
  write(join(data, 'advancements/recipes/gear', 'stage_' + stage + '.json'), {
    parent: 'minecraft:recipes/root',
    criteria: { obtained: {trigger: 'minecraft:inventory_changed', conditions: { items: [{items: [idOf(blocks[stage])]}] } } },
    requirements: [['obtained']],
    rewards: {recipes: list}
  });
}
for (const [key, [zh, en]] of Object.entries(ui)) translate('dial.' + namespace + '.' + key, zh, en);
for (const [locale, table] of Object.entries(lang)) write(join(here, locale + '.json'), table);
const code = readFileSync(join(here, '../../src/main/java/cn/mukai/underneathtime/gear/Rune.java'), 'utf8');
const names = Array.from(code.matchAll(/\b([A-Z_]+)\(\d+\)/g), match => 'module_' + match[1].toLowerCase());
assert.deepEqual(names, modules.map(m => m.id));
for (const mod of modules) assert.equal(mod.glyph.every(line => /^[01]{7}$/.test(line)) && mod.glyph.length === 7, true, mod.id);
assert.equal(new Set(modules.map(m => m.glyph.join(''))).size, modules.length);
console.log(catalog.length + ' recipes. ' + modules.length + ' inlays. ' + Object.keys(lang.zh_cn).length + ' strings per language.');
