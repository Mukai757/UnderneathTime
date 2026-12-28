import fs from 'node:fs';
import path from 'node:path';
import {fileURLToPath} from 'node:url';
import {execFileSync} from 'node:child_process';
const mod=fileURLToPath(new URL('../',import.meta.url)), id='underneathtime', root=mod+'src/main/resources/assets/'+id+'/';
const out=(path,obj)=>{fs.mkdirSync(root+path.substring(0,path.lastIndexOf('/')),{recursive:true});fs.writeFileSync(root+path,JSON.stringify(obj,null,2)+'\n')};
const json=(p,obj)=>out(p+'.json',obj);
const names={},en={},zh={};
function locale(key,cn,english) {zh[key]=cn;en[key]=english||cn;}
function label(type,name,cn,en,tip=''){
  names[name]=cn;
  locale(type+'.'+id+'.'+name,cn,en);
  if(tip)locale('tip.'+id+'.'+name,tip);
}
const catalogue=`liber 时之书 Ledger_of_the_Thirteenth_Hour 右击查阅，潜行右击展开航线|随时输入 /ut 可再次查阅
time_sand 时之砂 Time_Sand 地底时砂矿，亦可磨碎紫水晶
space_dust 空之尘 Spatial_Dust 由石英、末影珍珠或末地石磨制
brass_plate 黄铜压板 Brass_Plate 早期可用铜与金粒锤成|空间辊压机能够省料
space_coil 空间线圈 Spatial_Coil 电势与维度的交汇点
time_crystal 时之晶体 Time_Crystal 修复了裂口的时之砂
space_alloy 空间合金 Spatial_Alloy 辊压两铁锭与两空之尘
chrono_ingot 时锭 Chronal_Ingot 织星机把时间钻石缝入空间合金
moon_lens 月相透镜 Moon_Lens 仪式「第一束光」的产物
void_pearl 虚空珠 Void_Pearl 悖论熔炉内用末影珍珠与两份悖论尘
star_core 星核 Stellar_Core 静夜仪式，或挑战无影列车长
spacetime_alloy 时空合金 Spacetime_Alloy 时轴耦合器的稳定产物
orbital_gear 轨道齿轮 Orbital_Gear 用两空间合金和一时之晶体辊压
zenith_prism 天顶棱镜 Zenith_Prism 织星机或静夜仪式均能制成
horizon_plate 视界板 Horizon_Plate 受压的虚空晶与合金
yesterday 昨日 Yesterday 你从一封旧信的末尾读到了它
tomorrow 明日 Tomorrow 送达日期永远比今天早一天
midnight 午夜 Midnight 时轴耦合器缝合昨日与明日的产物
eternity 永恒之心 Heart_of_Eternity 它还在跳动
quiet_dial 静夜定盘 Meridian_Dial 副手持有，夜间获得抗性提升
dawn_dial 曙光定盘 Dawn_Dial 副手持有，白昼获得力量
dusk_dial 晚潮定盘 Tidal_Dial 副手持有，持续获得夜视
dispatch 战忽局车票 Bureau_Ticket 右击免票回一世界，原已免票时不消耗
echo_seal 初响封印 Echo_Seal 一世界野外，主手持钥匙，副手持封印
umbra_seal 无影封印 Umbra_Seal 二世界野外，主手持钥匙，副手持封印
abyss_seal 终站封印 Terminus_Seal 三世界野外，主手持钥匙，副手持封印
void_crystal 虚空晶 Void_Crystal 来自末地矿脉，也能用紫颂果织成
resonant_wire 共振线 Resonant_Wire 用黄铜压板和红石在辊压机生产
light_spool 光线轴 Photon_Spool 织星机内共振线与棱光尘交织
memory_foil 记忆箔 Memory_Foil 辊压一金锭与两棱光尘
void_frame 虚空框架 Void_Frame 用星核与两时空合金耦合
prismatic_dust 棱光尘 Prismatic_Dust 磨碎萤石粉或紫颂果
paradox_dust 悖论尘 Paradox_Dust 磨碎黑曜石
time_fragment 时间碎片 Time_Fragment 右击给生命补充 5 分钟|潜行右击使用整组
time_diamond 时间钻石 Time_Diamond 右击补充 1 小时|挖原版钻石矿有 1/8 概率额外掉落
chronostice_petals 时隙花瓣 Chronostice_Petals 右击暂缓流逝，获得 5 秒速度 III
time_capsule 密封时匣 Time_Capsule 右击给生命补充 6 小时|潜行右击使用整组
stasis_pearl 凝滞珠 Stasis_Pearl 右击令周围 8 格敌怪迟滞 6 秒
dawn_scroll 晨光手稿 Dawn_Script 右击补录曙光并同调
vigil_scroll 观夜手稿 Vigil_Script 右击补录晚潮并同调
return_scroll 返乡卷轴 Return_Scroll 右击返回零世界原点
hourglass_1 简易沙漏 Apprentice_Hourglass
hourglass_2 锁时沙漏 Sealed_Hourglass
hourglass_3 精致沙漏 Refined_Hourglass
wristwatch 机械手表 Mechanical_Watch
grand_watch 精密怀表 Grand_Chronometer
fate_pocket_watch 宿命怀表 Watch_of_Fate 潜行右击记录生命与饥饿|右击重现自身，冷却 5 分钟
backtrack_compass 回溯罗盘 Rewind_Compass 潜行右击绑定复生位置，不可转让|携带时致命伤触发，消耗 1 小时
astrolabe 星盘 Astrolabe 露天观测并同调三道星象
rift_key 裂隙钥匙 Rift_Key 主手右击开启试炼，副手消耗对应封印|须离城 112 格以上，寻找露天平地
anchor 坐标锚定器 Anchor 潜行右击锚定家园，右击付费归家
remote 随身商店 Trader_Remote 右击展开回收清单
time_wand 寒钟杖 Wand_of_Stillness 右击凝滞周围敌怪，消耗 90 秒
phase_wand 越界杖 Phase_Wand 右击跃向 24 格内的落脚点，消耗 30 秒
eternal_watch 永恒怀表 Perpetual_Watch 潜行右击记录，右击回到记录的地点|重现生命，清除状态，冷却 20 秒
memory_locket 回声吊坠 Echo_Locket 右击追寻上次死亡的回声，消耗 10 分钟
time_wings 时之翼 Wings_of_Time 滑翔时疾跑，消耗额外 2 秒推动前进
space_wings 空之翼 Wings_of_Space 滑翔中潜行，消耗额外 2 秒拉升
spacetime_wings 时空之翼 Wings_of_Spacetime 双击跳跃悬空飞行，每秒额外支出 3 秒
chronoplasm_bucket 时间流体桶 Bucket_of_Chronoplasm 流体源接触钻石块后变成钻石矿|不会消耗相邻的钻石块
spectacles 神秘的墨镜 Mysterious_Shades 戴在头上即可抵消生命自然流逝`;
const rows=s=>s.split('\n').map(str=>str.trim().split(' '));
for(let [index,[name,cn,english,...rest]] of rows(catalogue).entries()) {
 label('item',name,cn,english.replaceAll('_',' '),rest.join(' '));
}
const engines=Array.from(fs.readFileSync(mod+'src/main/java/cn/mukai/underneathtime/industry/Kind.java','utf8').matchAll(/([A-Z_0-9]+)\("([^"]+)"/g),m=>[m[1].toLowerCase(),m[2]]);
const englishMachine=['Second','Minute','Hour','Day','Month','Year'].map(t=>t+' Chronometer').concat(['I','II','III','IV','V','VI'].map(t=>'Spatial Dynamo '+t),['Heliostat','Fugue Metronome','Time Pulverizer','Spatial Roller','Paradox Furnace','Counterflow Furnace','Stellar Loom','Temporal Spindle','Rift Miner','Time Binder','Chrono Market','Interworld Relay','Sidereal Clocktower','Distillation Tower']);
const tips=[
 '晴昼且上方露天时每秒产生 12 mB',
 '空手右击跟随节拍，连续命中提高输出|潜行使用打开面板',
 '磨碎紫水晶、石英和矿物等原料',
 '压制线路、板材与异质合金',
 '有两成概率只得到铁粒',
 '切换解构、复矿、还原三种模式',
 '以光为线，编织时锭与棱镜',
 '多方块 · 3×3 底板。时之书可逐层查看',
 '多方块 · 5×5 底板。消耗虚空晶开采',
 '左格放工具，右格放储时器|切换模式可解绑或用时之砂修复',
 '绑定放置者，在其在线时自动回收物资',
 '同一放置者共享八条私人频道|一台发送，一台接收，支持跨维度',
 '多方块 · 加速、时停、庇护三种领域',
 '多方块 · 3×3 底板，分离昨日与明日'
];
for(let i=0;i<engines.length;i++) {
 const [name,cn]=engines[i];
 const tip=i<6?'基础产率 '+[1,60,3600,86400,2592000,31104000][i]+' mB / 秒'+(i?'|露天夜间月光会提高产量':'|空桶右击取液或连接双相导管'):i<12?'产率 '+(8*10**(i-6))+' FE / tick|可储 10000 mB 供燃烧加速':tips[i-12];
 label('block',name,cn,englishMachine[i],tip);
}
for (const [name,cn,eng,tip] of rows(`time_altar 时流祭坛 Time_Altar 空手右击查仪式|四个正方向各隔一格放基座|手持星砂嵌板可预览装饰天球的落点
pedestal 时砂基座 Hourglass_Plinth 手持材料右击放置，再点取回
chronostice 时隙花 Chronostice 成熟后右击采摘花瓣，骨粉可以催熟
station_clock 报时钟 Station_Clock 领域与蒸馏塔的计时核心
conduit 双相导管 Twin_Conduit 相邻传输时间流体和空间能|单次最远搜索六十四根导管
star_inlay 星砂嵌板 Stellar_Inlay 多方块结构底板的四角|在四座基座齐备的祭坛旁手持，查看天球落点
brass_casing 黄铜机壳 Brass_Casing 机器的外壳，多方块的支柱
rift_glass 裂隙玻璃 Rift_Glass 星砂框架的透明观察窗
obsidian_bricks 黑曜砖 Obsidian_Bricks 多方块的承重底板
timesand_ore 时砂矿 Timesand_Ore 铁镐或更高级工具可采集
deep_time_ore 深层时隙晶矿 Chronostice_Ore 钻石镐或更高级工具可采集
void_ore 虚空矿 Void_Ore 在末地岛使用钻石镐开采`))label('block',name,cn,eng.replaceAll('_',' '),tip);
locale('fluid.'+id+'.chronoplasm','时间流体','Chronoplasm');
locale('block.'+id+'.chronoplasm','时间流体','Chronoplasm');
locale('fluid_type.'+id+'.chronoplasm','时间流体','Chronoplasm');
locale('entity.'+id+'.chronarch','裂隙守门者','Chronarch');
locale('tab.'+id,'时空深渊 · 第十三刻','Underneath Time · Hour XIII');
locale('key.'+id+'.journal','展开时之书','Read the ledger');
locale('key.'+id+'.boost','切换绑定工具加速','Toggle bound tool');
for(const [key,cn] of [['world','时砂矿港'],['world_normal','白陶城'],['world_dev','四相环城']])locale('dimension.'+id+'.'+key,cn);
for(let [lang,data] of [['zh_cn',zh],['en_us',en]]) {
 for(let dir of ['gear','compat']){
  const file=mod+'parts/'+dir+'/'+lang+'.json';
  if(fs.existsSync(file))Object.assign(data,JSON.parse(fs.readFileSync(file,'utf8').replace(/^\uFEFF/,'')));
 }
 json('lang/'+lang,data);
}
console.log('Wrote '+Object.keys(zh).length+' translations per core locale.');
if(!process.argv.includes('--locale-only')){
  // Sprites, models, GUI and block animations have dedicated sources.
  const py=process.env.UT_PYTHON||'python';
  const run=file=>execFileSync(py,[file],{stdio:'inherit',cwd:mod});
  for(const key of ['sky','emblems','binding','aether','keepers','vesture','items'])run('tools/observatory/'+key+'.py');
  run('tools/lunarblocks/build.py');
  execFileSync(process.execPath,['art.mjs'],{stdio:'inherit',cwd:path.join(mod,'parts/gear')});
}
