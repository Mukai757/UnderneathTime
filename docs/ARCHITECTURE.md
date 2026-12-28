# 从一秒生命到一座工厂

[Java 包根](../src/main/java/cn/mukai/underneathtime) 下的 UnderneathTime 初始化注册、玩法、网络和事件。下表以该包为基准。客户端负责视图和请求，结算由服务端完成。

| 要改的内容 | 先找这里 | 要一起检查 |
| --- | --- | --- |
| 新人契约、自然扣时、死亡、旁观与回归 | TimeLedger、UTCommands | 玩家持久键 UnderneathTime，克隆、切维度、保护期与最后一秒 |
| 银行、买卖与交通 | Market、Transit、heritage/LegacyMarket | Relay、客户端 Journal、旧牌报价和限额 |
| 故事、旧服记忆、挑战与结局 | Story 和 [chronicle.txt](../src/main/resources/underneathtime/chronicle.txt) | [稳定标志表](../tools/story-ids.json)、原生成就、整包 FTB |
| 时间容器、怀表、救命罗盘 | Relics、EmptyVessel、Registry | 合成升级、NBT、冷却与容器存量 |
| 集时器、燃机与物流 | industry/Kind、Engine、Plans、Frames、Conduit、Ports、Parcels | EngineMenu、client/EngineScreen、配方图录与 JEI |
| 观星、仪式、试炼 | magic/Celestial、Rites、Pedestal、Chronarch、Eclipses | client/Observatory、OmenPainter、RiteBloom，低粒子提示 |
| 装备与模块 | gear/Mount、Rune、Circuit、Dial、GearEvents | Melee、Harvest、Quarry、Armour，离线配装台与装备任务 |
| 三城和建筑 | heritage/TownPlan、HeritageFeature、CityProtection | [城市生成器](../heritage/tools/generate.py)、木牌与落点 |
| JEI 展示 | compat/AbyssJei 及各 Card | 可选依赖隔离。未安装 JEI 的客户端也应正常加载 |

## 三条常见调用链

**交易**　玩家在 Journal 点选，Relay 的 Request 传操作号、槽位和报价。服务端重新取状态与实际价格，通过 Market 或 Transit 扣减并返回视图。余额以 long 存储，交易禁止扣到零。修改网络格式时同步协议号和两端。

**故事**　chronicle.txt 一行八列依次为章节、flag、图标、标题、提示、奖励秒数、奖励物品和数量。Story 接收拾取、合成等事件并使用 f_ 前缀持久化。七章最后一个标记为 ending。TomorrowLoop 的任务生成器还会读取这份表，不能只改书中显示的文字。

**机器**　Kind 列出档位，Engine 执行服务端生产和存取，Plans 定义工艺，Frames 验证多方块。自然集时器即使在屋内也能运行。日冕需要可见天空、白天且当地没有降雨。分级及以上集时器可获得露天月光加成。年档使用 360 天，不能照搬挂机游戏的 365 天。

## 哪些文件应该编辑

| 生成输入 | 输出或使用方 | 修改后验证 |
| --- | --- | --- |
| [tools/data.mjs](../tools/data.mjs) | 核心数据、配方和生成配置 | 检查 git diff，重跑核心测试 |
| [parts/gear](../parts/gear/README.md) | 装备模型、贴图、配方与语言片段 | verify-art.mjs、CircuitTest、配装台 |
| [方块工具](../tools/lunarblocks/README.md) | 方块状态、贴图、动画、模型 | build.py --check |
| [三城蓝图](../heritage/tools/blueprint.py) 和 surface.npz | UTC3 压缩列数据 cities.utc | generate.py --check，依赖 NumPy |
| [星穹结构](../tools/stellar/build.py) | pavilion.json 与 star_pavilion.nbt | 搭建图、audit.py、三张参考图 |
| [刻盘配装台](../tools/bench/README.md) | 离线 HTML，使用独立的 JS 解释器 | check.mjs 使用 Java 结果对照 |

**独立边界**　主模组不依赖另外两个仓库。整合包以子模块固定本仓库的一次提交，附属在其 pack/parts/railway 中。更新整合包时先发布核心的兼容提交，再更新子模块并重建任务。
