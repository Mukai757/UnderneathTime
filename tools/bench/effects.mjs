// Trigger descriptions follow Armour, Harvest, Quarry, Melee, Blink, Gear and TimeLedger.
// L is the continuous power after clamping. G is the integer grade for discrete effects.
export function describe(r,L,G,device,fmt,percent) {
  const tier=['','Ⅰ','Ⅱ','Ⅲ'][G];
  const kind=device.id;
  const guard=['helmet','chestplate','leggings','boots'].includes(kind);
  const pick=kind==='pickaxe';
  const plus=(b,m,a)=>guard?'减伤增加 '+fmt(a*L)+' 个百分点':(pick?'挖掘':'近战')+'倍率 +'+fmt((pick?m:b)*L);
  const row=(short,detail,extra='')=>({short,detail,extra});
  switch(r) {
    case 'overclock':return row(plus(.20,.45,2.5),'每点强度提高主效果。超过强度上限的指令仍会产生热量。');
    case 'inversion':return row(plus(.08,.14,1),'只转化已经积累的热。吸热量与转化后的收益分开计算，收益最多按 8 点热计。');
    case 'repair':return row('每 '+[0,10,5,3][G]+' 秒可修 1 耐久','装备受损且处于加速状态时，按角色计时周期检查。剩 1 耐久时需先手动修理。','每次修复耗 '+(25-5*G)+' 秒');
    case 'greed':return row('每点实伤约存 '+fmt(3**(L-1))+' 秒','直接命中敌怪，取实伤、敌怪剩余生命和 20 的最小值，乘上系数后四舍五入。单次最多 180 秒。');
    case 'execution':return row('击杀存 '+Math.round(40*L-20)+' 秒','直接击杀敌怪或裂缝追击致死时生效。力场击杀不计。');
    case 'challenge':return row('普通敌怪击杀有 0.8% 概率触发','直接或裂缝击杀凋灵、末影龙时必定判奖。用目标最大生命 × 4，最多取 1200，再乘 '+fmt(L)+' 并四舍五入，最多 7200 秒。受单件容量限制。');
    case 'launch':return row('命中时向上推力 +'+fmt(.33+.14*G),'直接命中敌怪时附加竖直推力。实际浮空高度取决于碰撞与目标状态。','每次耗 '+15*G+' 秒');
    case 'corrosion':return row('施加虚弱 '+tier+'，持续 '+(3+G)+' 秒','仅对受到直接攻击伤害的敌怪施加。免疫或已有更强状态时，持续效果可能不同。','每次耗 '+10*G+' 秒');
    case 'rift':return row(percent(L/3)+' 概率追加 '+percent(.25*L)+' 伤害','敌怪活过本次直击时判定。12 刻后仍须存活、持同一把刀剑、同维度且相距不超过 32 格。追击以本次实伤为基数，受目标防御影响。','每次排入追击耗 '+4**G+' 秒');
    case 'combo':return row('首击 ×0.7，十层 ×'+fmt(.7+.5+.5*L),'同一把刀剑，相邻计入的命中间隔 6 至 60 刻可叠一层，最多 10 层。每层额外 +'+fmt(.1*(.5+.5*L))+' 倍，乘在近战倍率上。过快命中不叠层。','每次参与连击耗 '+G+' 秒');
    case 'aura':return row((G+1)+' 格内波及最多 5 只敌怪','范围以被击目标为中心，波及可见且非友方的其他敌怪，每只按实伤的 '+percent(.2+.2*G)+' 发起攻击。不会再触发其他攻击模块。','每只耗 '+2**G+' 秒');
    case 'crush':return row('每次粉碎存 '+Math.round(3**(L-1))+' 秒','石头、圆石、深板岩、深板岩圆石、下界岩及末地石，对应无标签掉落物会消失。实际移除掉落才存时，每个方块结算一次。');
    case 'reversal':return row(percent(.12*L)+' 概率返还 1 耐久、20 秒','开采矿石，有实际掉落、无精准采集且未掉出原矿方块时判定。不会复制原方块。');
    case 'byproduct':return row(percent(.25*L)+' 概率获得一粒副产物','矿石有实际掉落、无精准采集且未掉出原矿方块时判定。成功后等概率获得铁粒或金粒。','成功耗 5 秒');
    case 'transport':return row('将掉落物送入末影箱','按实际进入的物品数量扣费，余额或空间不足的部分留在地面。','每件耗 '+(10-2*G)+' 秒');
    case 'heat':return row('将粗铁、粗铜、粗金直接烧成锭','只处理没有标签的对应掉落。每个掉落堆叠单独付费，整组转换，数量不变。','每组耗 '+(20-5*G)+' 秒');
    case 'width':return row(['','1×3 连采','3×3 平面连采','3×3×3 立体连采'][G],'按视线主轴展开，只尝试可触及、允许开采且状态相同的方块。方块实体除外。潜行改单挖。','每个额外成功采下的方块耗 5 秒，最多 '+[0,10,40,130][G]+' 秒');
    case 'convert':return row('每点实伤约存 '+fmt(2**L)+' 秒','伤害来源为敌怪时，本件按实伤与 20 的较小值乘上系数，再四舍五入。免伤时没有实伤收益。');
    case 'knowledge':return row('每点经验存 '+Math.round(3*2**L)+' 秒','潜行获取经验时消耗可转化的经验。各件按装备遍历顺序分配经验，剩余空间不足一个整点时跳过。');
    case 'preservation':return row('贡献 '+fmt(L)+' 点保存强度','全身完好护甲先合计，再向下取整，最多 4 级。每级减少死亡比例损失的 15%，实际损失依死亡情境而定。');
    case 'static_time':return row('贡献 '+fmt(L)+' 点静态时间','全身完好护甲合计，最高 3 点。1、2、3 点时每秒分别有 25%、约 33.33%、50% 概率暂停生命计时。无法抵扣刻盘耗时、购买、传送或死亡。');
    case 'shield':return row(percent(.03*L)+' 概率免疫一次伤害','仅适用于未绕过护甲和无敌保护的伤害。若本件已闪避，则不再判定护盾。','成功耗 20 秒');
    case 'speed':return row('疾跑获得速度 '+tier,'加速时每秒检查。疾跑刷新 35 刻状态，不与其他件的同名状态直接叠级。');
    case 'haste':return row('获得急迫 '+tier,'加速时每秒尝试刷新 45 刻急迫。基础挖掘倍率读数不包含药水、附魔和方块状态的影响。');
    case 'purge':return row('每秒 '+percent(.08*L)+' 概率净化','找到一个有害状态时尝试移除，未找到则不扣费。','触发移除耗 9 秒');
    case 'lantern':return row('潜行获得 15 秒夜视','保持潜行可刷新。更高强度不会进一步延长时间。');
    case 'magnet':return row('牵引范围向外 '+fmt(2*L)+' 格','每秒搜索扩张后的包围盒，最多牵引 10 个可见且允许拾取的掉落实体。距离不足 1 格、属于其他玩家或仍处于拾取冷却的物品跳过。','每次牵引耗 3 秒');
    case 'evade':return row(percent(.15*L)+' 概率闪避弹射物','先判定闪避，再判定本件护盾。绕过护甲或无敌保护的伤害不触发。','成功耗 '+10*G+' 秒');
    case 'jump':return row('潜行起跳竖直速度 +'+fmt(.15+.075*L),'加速时另减免 '+fmt(1.5*L)+' 格摔落距离。减免不额外收费，实际跳跃高度受地形和其他效果影响。','每次强化起跳耗 '+8*G+' 秒');
    default:throw Error('缺少效果说明 '+r);
  }
}
