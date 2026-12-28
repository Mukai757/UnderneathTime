import { readFileSync, writeFileSync } from 'node:fs';
import { join } from 'node:path';
import { inputs,root,read } from './inputs.mjs';
import { create } from './model.mjs';
import { describe } from './effects.mjs';
import { mountBench } from './page.mjs';
import { backdrop } from './art.mjs';

const { data }=inputs();
data.scene=backdrop();
for(const name of ['firmament','edges']){
  const path=join(root,'../../src/main/resources/assets/underneathtime/textures/gui',name+'.png');
  data[name]='data:image/png;base64,'+readFileSync(path).toString('base64');
}
const title='时序刻盘配装台';
const html=`<!doctype html>
<html lang="zh-CN">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width,initial-scale=1,viewport-fit=cover">
<meta http-equiv="Content-Security-Policy" content="default-src 'none'; style-src 'unsafe-inline'; script-src 'unsafe-inline'; img-src data:; base-uri 'none'; object-src 'none'; form-action 'none'">
<meta name="theme-color" content="#101a39">
<link rel="icon" type="image/png" href="${data.icons.gear_socket}">
<title>${title} · 时空深渊</title>
<style>${read(join(root,'bench.css'))}</style>
</head>
<body>
<img id="nightSky" alt="" aria-hidden="true">
<header class="wrap masthead">
  <div class="brand"><div id="brandArt"></div><div><p>时空深渊 <span>·</span> 第十三刻</p><h1>${title}</h1></div></div>
  <div class="menu" id="headerTools"></div>
</header>
<main class="wrap">
  <noscript>配装计算需要启用浏览器的 JavaScript。无需联网。</noscript>
  <section class="console pane" aria-label="配装工作台">
    <div id="stage"></div><div id="work"></div>
  </section>
  <section class="columns">
    <div class="pane" id="warehouse"></div>
    <div class="pane" id="analysis" aria-label="配装分析"></div>
  </section>
</main>
<footer class="wrap"><span id="saveState"></span><span>离线试算 · Minecraft 1.20.1 · 核心 1.0.0</span></footer>
<dialog id="dialog" aria-labelledby="dialogTitle">
  <div class="dialog-head"><h2 id="dialogTitle"></h2><button class="icon-only" type="button" id="closeModal" data-act="cancel" aria-label="关闭"></button></div>
  <div id="dialogBody"></div>
</dialog>
<div id="toast" role="status" aria-live="polite"></div>
<script>
(() => {
  'use strict';
  const DATA=${JSON.stringify(data).replaceAll('<','\\u003c')};
  document.getElementById('nightSky').src=DATA.firmament;
  for(const key of ['scene','edges'])
    document.documentElement.style.setProperty('--'+key,'url("'+DATA[key]+'")');
  const Model=(${create.toString()})(DATA);
  (${mountBench.toString()})(DATA, Model, ${describe.toString()});
})();
</script>
</body>
</html>
`;
writeFileSync(join(root,title+'.html'),html,'utf8');
console.log('Built',title+'.html',Buffer.byteLength(html),'bytes');
