# 协作开发

1. 先读 [AGENTS.md](AGENTS.md) 和 [交接记录](docs/HANDOFF.md)。从 [TODO.md](TODO.md) 选一个 UT 编号，在已有 Issue 上认领，或者用任务模板记录负责人、依赖和计划改动的文件。并行开发请按模块避开同一生成器及其输出。
2. 从最新 main 创建独立分支，如 `codex/ut-001-repro`。多人或多个 AI 同时工作建议分别使用自己的 clone 或 Git worktree。先检查 `git status --short`，保留他人的未提交改动。
3. 先补可复现的用例，修改源文件，随后再生受影响的派生文件。检查 `git diff --stat` 和 `git diff --check`。只暂存目标文件，避免格式化无关大文件。
4. 按 [验证手册](docs/TESTING.md) 运行相关检查，提交时写清任务号、兼容影响与结果。开草稿 PR，在合入时再勾选任务。未完的工作写清当前分支、复现步骤、下一次应运行的命令。
5. 公共问题请用最小的虚构数据复现。不要上传完整日志、个人进度、令牌或账号信息。仓库权利说明见 [NOTICE.md](NOTICE.md)。
