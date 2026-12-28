# 第十三刻 · 开发入口

Minecraft Java 1.20.1 / Forge 47.4.10 / JDK 17。玩法文本与协作说明用简体中文，内置语言文件保持中英文键一致。当前 modId 为 underneathtime。

## 开始一次工作

1. 先看 [交接记录](docs/HANDOFF.md)、[TODO](TODO.md) 和 [测试手册](docs/TESTING.md)，再读任务涉及的 [源码地图](docs/ARCHITECTURE.md)。确认当前分支、最近提交与未提交改动。
2. 查任务编号并认领，优先选择互不写入同一生成文件的任务。独立分支或 worktree 开发，工作流见 [CONTRIBUTING](CONTRIBUTING.md)。阅读 [设计取舍](docs/DECISIONS.md) 区分待修问题、候选玩法与主动替换的旧机制。
3. 首次运行 `python tools/check.py`，再按修改范围跑 `./gradlew build` 或 `./gradlew -Pqa runGameTestServer`。Windows 换用 `.\gradlew.bat`。首次使用需要 JDK 17、Node.js 24 和 Python 3.12，纯 JAR 构建只需 JDK。

## 容易出错的边界

- 服务端决定余额、奖励、交易与传送。Relay 里的客户端请求必须在服务端核验。机器单位分别是 mB、FE 和游戏刻，玩家余额是整秒。交易与消耗要保留最后一秒。
- 玩家持久字段、维度、物品 ID、故事 flag、模块名及顺序都有存档兼容影响。不直接改掉 61 个标志。改动前准备迁移与回归，必要时联动 [整合包](https://github.com/Mukai757/TomorrowLoop) 的任务、注册表快照与锁定提交。
- 修改生成源，重建其负责的资源，核对实际差异，避免一次无目的全量重绘。城市蓝图和星穹模板都能用只读命令核验。不要对现有玩家世界做结构实验。
- src/preview、src/jeiAudit、src/gametest 和整合包探针仅用于开发。生产包必须包含 JEI 兼容类，不得携带测试或整合包代码。整合包的两个专用参数需要 TomorrowLoop 下的 mod 子模块布局。
- 完成时更新 [交接记录](docs/HANDOFF.md)，写清操作、验证、已知限制和下一步。不要提交本地运行目录、原始日志、玩家存档或第三方运行文件。
