# JEI 可选集成

实现位于 `src/main/java/cn/mukai/underneathtime/compat/`。JEI 通过自己的插件标记发现入口，主模组注册、事件与界面不引用 JEI。没有安装 JEI 时仍可使用书内图录和机器内置配方页。

如选用 JEI Forge 15.75.0.244，请一起安装对应 1.20.1 的 Mezz Config。该版 JEI 的 `META-INF/mods.toml` 要求 `mezz_config` 版本至少为 0.6.10 且低于 1.0.0，开发环境选用 0.7.6。`mezz_config_gui` 可选。

## 游戏内查看

- 在 JEI 中按 R 查询产物，按 U 查看原料用途。在控制器上按 R 可查询逐层搭建图。悬停色格查看相对坐标，材料槽标注对应颜色和总数。
- 点击机器内部进度条，或生产机面板的产率行，打开相关 JEI 类别。
- 祭坛的中央金框是手中材料，外围四个紫框各是一份基座供物。记录星象后可以跨时段举行仪式，仍需保持中心露天。
- 悖论熔炉分列 20% 失败结果和 80% 目标产物。逆流熔炉标出具体模式。高阶配方显示整批所需 mB 与 FE，实际消费在完成时结算。
- 同步器页以常见工具示意绑定、解绑和修理。回收订单页使用书内交易阶位与基准价，主城木牌另有报价。

## 数据来源

加工配方由 `Plans` 驱动，仪式引用 `Rites`，多方块坐标引用 `Frames`，回收报价读取 `Market.LOTS`。野外掉落、村民交易、宝箱概率和试炼奖励参照 `Relics`、`Lumen`、`Eclipses`、`Chronarch` 与世界生成数据。若修改这些来源的常量，应同步调整 `Atlas` 与 `language.mjs`。

共 15 个分组。当前收录 73 个加工配方、20 个仪式、5 张搭建图、20 种野外获取、12 个同步器示例、3 场试炼、14 台生产设备和 16 种回收订单，共 163 页。另有装备、模块、容器等物品说明。

## 生成和验证

运行 `node language.mjs` 生成中英文翻译片段，构建时合并到主语言文件。正式代码曾分别使用 JEI Forge 15.75.0.244 与通用 API 15.20.0.100 编译检查。接入方式参见 [JEI 针对 Minecraft 1.20.1 的开发说明](https://github.com/mezz/JustEnoughItems/wiki/Getting-Started-%5BMinecraft-1.19.2-and-1.20.1%5D)。

`IndexAudit.java` 为额外验证源码。将其放入独立测试副本的 `src/gametest/java/cn/mukai/underneathtime/compat/` 后，启用 `-Pqa` 运行 Forge GameTest。它检查实际注册、配方歧义、输入输出、模式、容量、仪式材料、坐标与材料计数。该测试运行时不需要安装 JEI，也不检查客户端绘制。

`JeiAudit.java` 仅用于开发时验证客户端。启用 `-Ppreview -PwithJei` 并通过 `-PjeiDir` 指定包含两份 API、JEI 完整版与 Mezz Config 的目录，运行 `runClient`。进入测试存档后，检查日志中的 `JEI PREVIEW PASS`，确认 15 类和 163 页均可建立可交互布局，另有 5 次原料或成品反查。正式发布不包含这个测试插件。
