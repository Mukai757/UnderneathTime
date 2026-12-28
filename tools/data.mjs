// Data definitions for the stand-alone mod. Only writes owned entries so the city and equipment generators remain independent.
import fs from 'node:fs';
import path from 'node:path';
import {fileURLToPath} from 'node:url';
const src=fileURLToPath(new URL('../src/main/resources/',import.meta.url));
const id='underneathtime',root='data/'+id+'/',asset='assets/'+id+'/';
const write=(file,value)=>{const p=path.join(src,file+'.json');fs.mkdirSync(path.dirname(p),{recursive:true});fs.writeFileSync(p,JSON.stringify(value,null,2)+'\n')};
const to=(file,value)=>write(root+file,value);
const ut=x=>id+':'+x;
const mc=x=>'minecraft:'+x;
const full=x=>x.includes(':')?x:ut(x);
const ns=x=>x.startsWith('$')?mc(x.slice(1)):full(x);
for (const [name,settings,fixed] of [['world','overworld'],['world_normal','large_biomes'],['world_dev','overworld','cherry_grove']]){
  const biome_source=fixed?{type:'minecraft:fixed',biome:mc(fixed)}:{type:'minecraft:multi_noise',preset:'minecraft:overworld'};
  to('dimension/'+name,{type:'minecraft:overworld',generator:{type:'minecraft:noise',biome_source,settings:mc(settings)}});
}
function feature(name,config,placement,biomes,step) {
  to('worldgen/configured_feature/'+name,config);
  to('worldgen/placed_feature/'+name,{feature:ut(name),placement:[...placement,{type:'minecraft:biome'}]});
  to('forge/biome_modifier/'+name,{type:'forge:add_features',biomes:'#minecraft:'+biomes,features:ut(name),step});
}
for(const [name,size,count,y1,y2,tag] of [
 ['timesand_ore',7,9,0,66,'stone_ore_replaceables'],
 ['deep_time_ore',3,2,-62,-4,'deepslate_ore_replaceables'],
 ['void_ore',6,12,2,80,'end_stone']
]) {
 const end=name==='void_ore';
 const target=end?{predicate_type:mc('block_match'),block:mc(tag)}:{predicate_type:mc('tag_match'),tag:mc(tag)};
 feature(name,{type:mc('ore'),config:{discard_chance_on_air_exposure:0.12,size,targets:[{state:{Name:ut(name)},target}]}},
  [{type:mc('count'),count},{type:mc('in_square')},{type:mc('height_range'),height:{type:mc('uniform'),max_inclusive:{absolute:y2},min_inclusive:{absolute:y1}}}],
  end?'is_end':'is_overworld','underground_ores');
}
feature('chronostice',{type:mc('flower'),config:{feature:{feature:{type:mc('simple_block'),config:{to_place:{type:mc('simple_state_provider'),state:{Name:ut('chronostice'),Properties:{ripe:'true'}}}}},placement:[{type:mc('block_predicate_filter'),predicate:{type:mc('matching_blocks'),blocks:mc('air')}}]},tries:17,xz_spread:5,y_spread:3}},
 [{type:mc('rarity_filter'),chance:11},{type:mc('in_square')},{type:mc('heightmap'),heightmap:'MOTION_BLOCKING'}],'is_overworld','vegetal_decoration');
const kinds=Array.from(fs.readFileSync(path.join(src,'../java/cn/mukai/underneathtime/industry/Kind.java'),'utf8').matchAll(/([A-Z_0-9]+)\("([^"]+)"/g),m=>[m[1].toLowerCase(),m[2]]);
if(kinds.length!==26) throw Error('Kinds: '+kinds.toString());
const blocks=[...kinds.map(k=>k[0]),'conduit','time_altar','pedestal','brass_casing','star_inlay','obsidian_bricks','rift_glass','station_clock','chronostice','timesand_ore','deep_time_ore','void_ore'];
const tags=(file,values)=>write('data/minecraft/tags/blocks/'+file,{replace:false,values:values.map(ut)});
tags('mineable/pickaxe',blocks.filter(b=>b!=='chronostice'));tags('needs_stone_tool',blocks.filter(b=>!['chronostice','timesand_ore','deep_time_ore','void_ore','rift_glass'].includes(b)));
tags('needs_iron_tool',['timesand_ore']);tags('needs_diamond_tool',['deep_time_ore','void_ore']);
to('tags/fluids/chronoplasm',{replace:false,values:[ut('chronoplasm'),ut('flowing_chronoplasm')]});
for (const [tag,value] of Object.entries({ores:['timesand_ore','deep_time_ore','void_ore'],'ingots/chrono':['chrono_ingot'],'ingots/spacetime':['spacetime_alloy'],'ingots/space':['space_alloy'],'dusts/space':['space_dust'],'dusts/time':['time_sand']}))
 write('data/forge/tags/items/'+tag,{replace:false,values:value.map(ut)});
for (const b of blocks) {
 const drop=({timesand_ore:'time_sand',deep_time_ore:'time_diamond',void_ore:'void_crystal'})[b];
 const stone={type:mc('item'),name:ut(b)};
 const entries=drop?[{type:mc('alternatives'),children:[{...stone,conditions:[{condition:mc('match_tool'),predicate:{enchantments:[{enchantment:mc('silk_touch'),levels:{min:1}}]}}]},
  {type:mc('item'),name:ut(drop),functions:[{function:mc('apply_bonus'),formula:mc('ore_drops'),enchantment:mc('fortune')},{function:mc('explosion_decay')}]}]}]:[stone];
 to('loot_tables/blocks/'+b,{type:mc('block'),pools:[{rolls:1,entries,...(drop?{}:{conditions:[{condition:mc('survives_explosion')}]})}]});
}
to('loot_modifiers/relics',{type:ut('relics'),conditions:[]});
const adv=(name,icon,title,description,parent,goal=false)=>to('advancements/'+name,{
 ...(parent?{parent:ut(parent)}:{}),display:{icon:{item:full(icon)},title:{text:title},description:{text:description},
 frame:goal?'challenge':'task',show_toast:true,announce_to_chat:goal,hidden:false,...(parent?{}:{background:'minecraft:textures/block/deepslate_tiles.png'})},
 criteria:{sealed:{trigger:'minecraft:impossible'}},requirements:[['sealed']]});
const steps=fs.readFileSync(path.join(src,'underneathtime/chronicle.txt'),'utf8').trim().split(/\r?\n/).filter(l=>!l.startsWith('#')).map(l=>l.split('|'));
let chapterRoot='story/sign';
steps.forEach(([chapter,key,icon,title,hint],i)=>{
 const start=i>0 && steps[i-1][0]!==chapter;
 const parent=i===0?null:start?chapterRoot:'story/'+steps[i-1][1];
 if (start) chapterRoot='story/'+key;
 adv('story/'+key,icon,title,chapter+' · '+hint,parent,['echo','umbra','abyss','ending'].includes(key));
});
const story=fs.readFileSync(path.join(src,'../java/cn/mukai/underneathtime/Story.java'),'utf8');
let mem=0;
for(const [,key,title,hint] of story.matchAll(/new Memory\("([^"]+)","([^"]+)","([^"]+)"/g)){
 adv('memory/'+key,['minecraft:paper','minecraft:map','minecraft:compass','time_fragment'][mem%4],title,hint,'story/sign');mem++;
}
for (const [key,label,icon,values] of [['survive','持续挑战','minecraft:clock',['在线 2 小时','在线 50 小时','在线 300 小时']],['rich','生存保障','time_diamond',['余额达到三天','余额达到三十天','余额达到六个月']],['stone','矿产狂魔','gear_pickaxe',['挖石一千次','挖石一万次','挖石五万次']]]) {
 for (let i=1;i<=3;i++) adv('challenge/'+key+i,icon,label+' '+i,'挑战者 · '+values[i-1],i===1?'story/sign':'challenge/'+key+(i-1),i===3);
}
const ownRecipes=[];
const ing=x=>{if(x.startsWith('#'))return {tag:x.slice(1)};const name=ns(x);return /^(underneathtime:)(hourglass_[123]|wristwatch|grand_watch)$/.test(name)?{type:'underneathtime:empty_vessel',item:name}:{item:name}};
function shape(out,num,pattern,dict,alias=out) {
 let rows=pattern.split('/');
 let symbols=new Set(pattern.replaceAll('/','').replaceAll(' ',''));
 let key={};
 for (const s of symbols) {if (!dict[s]) throw Error(alias+' symbol '+s);key[s]=ing(dict[s]);}
 if (rows.some(s=>s.length!==rows[0].length || s.length>3) || rows.length>3) throw Error('bad recipe '+out);
 let rec={type:mc('crafting_shaped'),category:'misc',pattern:rows,key,result:{item:ut(out),count:num}};
 ownRecipes.push(alias);
 to('recipes/chronicle/'+alias,rec);
}
function mix(out,count,...inputs) {
 ownRecipes.push(out);
 to('recipes/chronicle/'+out,{type:mc('crafting_shapeless'),category:'misc',ingredients:inputs.map(ing),result:{item:ut(out),count}});
}
const k={
 A:'$amethyst_shard',B:'brass_plate',C:'$copper_ingot',D:'time_diamond',E:'$ender_pearl',F:'time_fragment',G:'$gold_ingot',H:'hourglass_1',I:'$iron_ingot',J:'$diamond',K:'$clock',L:'moon_lens',M:'space_alloy',N:'$netherite_scrap',O:'$obsidian',P:'$glass',Q:'$quartz',R:'$redstone',S:'time_sand',T:'time_crystal',U:'space_coil',V:'void_pearl',W:'resonant_wire',X:'brass_casing',Y:'orbital_gear',Z:'chrono_ingot',a:'star_core',b:'$book',c:'$compass',d:'$diamond_block',e:'$ender_eye',f:'void_frame',g:'$gold_nugget',h:'horizon_plate',i:'$iron_block',j:'$piston',l:'light_spool',m:'midnight',n:'$netherite_ingot',o:'$crying_obsidian',p:'$paper',q:'zenith_prism',r:'$redstone_block',s:'spacetime_alloy',t:'time_capsule',u:'void_crystal',v:'$blaze_rod',w:'$stick',x:'$glass_bottle',y:'$stone_bricks',z:'$lapis_lazuli'
};
function craft(out,pattern,count=1,extra={},alias=out){shape(out,count,pattern,{...k,...extra},alias);}
mix('liber',1,'$book','$redstone');
mix('time_sand',2,'$amethyst_shard','$redstone');
mix('time_crystal',1,'time_sand','time_sand','time_sand','time_sand','$amethyst_shard');
mix('time_fragment',2,'time_crystal','$gold_nugget','$redstone');
mix('brass_plate',2,'$copper_ingot','$copper_ingot','$gold_nugget','$gold_nugget');
craft('time_diamond','FFF/FJF/FFF');
craft('hourglass_1','www/PSP/www',1,{S:'$sand'});
craft('hourglass_2',' B /PHP/ T ');
craft('hourglass_3','BLB/PHP/BDB',1,{H:'hourglass_2'});
craft('wristwatch',' M /UKU/ M ');
craft('grand_watch','ZlZ/YKY/ZlZ',1,{K:'wristwatch'});
craft('space_coil','CRC/RIR/CRC',2);
craft('brass_casing',' B /BIB/ B ',2);
craft('astrolabe',' B /AcA/ B ');
craft('pedestal','BBB/ y /yyy',4);
craft('time_altar','TKT/ByB/yyy');
craft('time_binder','BHB/UXU/BIB');
craft('conduit','PPP/CUC/PPP',12);
craft('sundial',' B /BLB/yyy');
craft('metronome',' R /BXB/yKy',1,{X:'$note_block'});
craft('obsidian_bricks','OO/Oy',8);
craft('rift_glass','PPP/PTP/PPP',8);
craft('station_clock','BWB/MKM/BWB',2);
craft('star_inlay',' B /BSB/ B ',4,{S:'$glowstone_dust'});
craft('space_producer_0','BUB/CXC/BFB',1,{F:'$furnace'});
craft('second_producer','PLP/BKB/TXT');
let levels=['second','minute','hour','day','month','year'];
const rings=[['M','T','Y'],['Z','D','l'],['h','Z','u'],['s','a','q'],['f','s','m']];
for (let i=1;i<6;i++) {
 let [a,b,c]=rings[i-1];
 craft(levels[i]+'_producer','aba/cpc/aba',1,{a:k[a],b:k[b],c:k[c],p:levels[i-1]+'_producer'});
 craft('space_producer_'+i,'aca/bpb/aUa',1,{a:k[a],b:k[b],c:k[c],p:'space_producer_'+(i-1)});
}
craft('time_pulverizer','BIB/jXj/BUB');
craft('alloy_press','BjB/IXI/BUW',1,{W:'$redstone'});
craft('star_loom','MWM/LXL/MYM');
craft('paradox_furnace','OZO/UFU/MYM',1,{F:'$blast_furnace'});
craft('reverse_furnace','lDl/MFM/YZY',1,{F:'paradox_furnace'});
craft('spindle','huh/ZYZ/MaM');
craft('rift_miner','shs/uzu/MaM',1,{z:'$diamond_pickaxe'});
craft('time_shop','hWh/lcl/BXB',1,{c:'$chest'});
craft('relay_station','hEh/YXY/hEh',2);
craft('clock_tower','qlq/YKY/hah',1,{K:'station_clock'});
craft('distiller','sqs/hah/YXY');
craft('rift_key','  T/ U /Bw ',1);
craft('anchor','MUM/ c /MMM');
craft('remote','BpB/RcR/ U ');
craft('return_scroll',' p /FpF/ p ',2);
craft('time_wand','  D/ v /B  ');
craft('phase_wand','  V/ v /M  ');
craft('stasis_pearl',' F /TET/ F ',3);
craft('memory_locket','lZl/TcT/lZl');
craft('spectacles','BBB/POP',1,{P:'rift_glass',O:'star_core'});
craft('chronostice',' F / S / w ',1,{w:'$dandelion'});
craft('space_dust',' R / E / R ',2);
craft('yesterday','ttt/tEt/ttt',1,{E:'$echo_shard'});
craft('void_crystal',' g /gVg/ g ',1,{g:'$popped_chorus_fruit'});
craft('time_capsule','DDD/DxD/DDD');
to('advancements/recipes/chronicle',{criteria:{book:{trigger:mc('inventory_changed'),conditions:{items:[{items:[ut('liber')]}]}}},rewards:{recipes:ownRecipes.map(v=>ut('chronicle/'+v))}});
console.log({steps:steps.length,memories:mem,machines:kinds.length,blocks:blocks.length,crafting:ownRecipes.length});
