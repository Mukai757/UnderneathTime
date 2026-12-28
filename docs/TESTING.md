# 构建与测试

## 只编译模组

64 位 JDK 17，JAVA_HOME 指向 JDK 根目录。仓库自带 Gradle 8.14.3 Wrapper、ForgeGradle 6.0.54 与生成后的资源，使用官方 1.20.1 映射。命令从本仓库根目录执行。Windows PowerShell 将 ./gradlew 换成 .\gradlew.bat。

~~~sh
./gradlew --version
./gradlew build
./gradlew -Pqa runGameTestServer
~~~

首个命令确认使用 Java 17。第二个命令会构建并重映射 build/libs/underneathtime-1.20.1-1.0.0.jar。普通 build 的 Gradle test 没有 Java 单元测试集，不能替代第三条里的 22 项 Forge GameTest。

- 首次编译需要联网。默认从 Maven 获取 JEI 的 common-api 和 forge-api 15.75.0.244。已有本地接口包可追加 `-PjeiDir=/path/to/jei`，目录中应有 jei-1.20.1-common-api-15.75.0.244.jar 与 jei-1.20.1-forge-api-15.75.0.244.jar。API JAR 不装入运行实例。
- `--offline` 只能使用已经存在的 Gradle、Forge、映射和依赖缓存。Forge 的 downloadMCMeta 仍可能访问上游。若已有完整的同版开发缓存及 build/downloadMCMeta/version.json，GameTest 可追加 `--offline -x downloadMCMeta -x downloadAssets`。没有缓存时不要跳过。
- 开发客户端用 `./gradlew runClient`。需要 JEI 时看 [兼容说明](../parts/compat/README.md)。调试参数 -Ppreview、-PwithJei 和 -PnoJei 不作为正式构建参数。整包的 -Prailway 与 -PpackAudit 分别运行，见整包仓库。

## 不开游戏的快速验证

使用 JDK 17、Python 3.12、Node.js 24。可用 Python 虚拟环境。快速命令不下载任何游戏文件。

~~~sh
python tools/check.py
python -m pip install -r requirements-dev.txt
python tools/check.py --assets
python tools/check.py --jar build/libs/underneathtime-1.20.1-1.0.0.jar
~~~

| 改到哪里 | 需要补跑的检查 |
| --- | --- |
| 刻盘、模块、伤害与热量 | `node tools/bench/check.mjs 8500`，核对 68,000 种布局。再跑 Forge GameTest |
| 城市 | `python heritage/tools/generate.py --check`，核对通路、支撑和生成数据。省略 --check 会重写城市文件 |
| 星穹与搭建图 | `python tools/stellar/build.py --check` 和 `python tools/pavilion/audit.py`，另见 [搭建图](../tools/pavilion/README.md) |
| 书与贴图 | [工艺图录](../tools/atlas/README.md)、[星图画册](../tools/gallery/README.md)、[界面包](../tools/folio/README.md) 各有独立步骤 |
| 剧情、物品和配方 | 更新故事稳定性测试，联动 TomorrowLoop 子模块及整包严格核验。老存档要测迁移 |

## 一次手工冒烟测试

在新建隔离实例里只放核心。进普通生存世界，确认 /ut 可用且签约前不扣时。选择生存者，出城收集 8 根原木，回收应增加 480 秒。做一台秒级集时器，遮顶后仍产液。用同种材料检验带余额的沙漏不能参与升级。保存退出，再进入时核对身份、余额与任务状态。涉及 JEI 时再在另一实例中装 JEI 和 MezzConfig 对照。使用独立世界和备份，测试脚本只针对临时实例。
