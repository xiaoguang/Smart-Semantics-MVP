# Source-preparation readers: directory GREEN

状态：Task 2 已经 root 定向格式核验、六类直接测试25/25及限定复审关闭；本文保留实现方当时的 GREEN 证据，不表示源码准备发布、派生操作、CLI 或后续分析已经完成。

## 已确认边界

- 已阅读适用 `AGENTS.md`、Task 2 brief、reader seam 决策、当前目录 flow test 和 root 记录的目录 RED。
- root 已确认该 RED 因缺少 directory reader、无跟随访问与 blob staging seam 而失败；本工作单元不重跑 Maven。
- 本单元只在 `org.sourceanalysis.app.capture.preparation` 新增内部 reader/IO 类型，并在 `capture.localgit` 复用受限对象会话。没有客户扫描、网络、JDT、模型调用、旧 Git capture、Activity 或其他下游改动。

## 当前实施状态

- 已建立内部 `SourceOriginReader`、`DirectorySourceAccess` 和 begin/write/complete/close blob seam。
- 已完成普通目录 reader：真实 JDK no-follow final-component access、根/输出边界、已知目录祖先检查、`.git` 与精确 user exclusion、局部失败的 sibling continuation、结构化 issue、资源中止、读前/后属性比较，以及不跟随 symlink 的目录枚举。
- 已完成实际 private staged blob sink；逐段 no-follow 验证/创建 staging 目录后才写入，完成写才返回 blob reference。共享 byte checker 按 chunk 计算 SHA-256、长度、UTF-8/NUL 分类，保留原始 bytes，不建行索引。
- 已用 Java 17 对新增生产类型作定向 `javac` 编译到临时目录，成功。
- root 的首次目录 Maven flow run 曾因 macOS `@TempDir` 的 `/var` alias 被 output-ancestor no-symlink rule 正确拒绝而停止；Luna 仅将 fixture 规范到 physical root，生产安全条件未放宽。
- root 已确认目录基础 GREEN：`task-2-directory-green-2.log` 记录 `mvn -Dtest=DirectorySourcePreparationTest test`，6 tests、0 failures、0 errors，20.953s。

## 验证与后续

- 目录测试的 Maven RED/最终 GREEN 均由 root 串行执行；本文件只记录当前实现事实。root 已授权这次限定 RED 的三项最小 production 修复；本 agent 不运行 Maven。
- 文件尝试数和实际已读输入字节独立于已接受的保存内容计入资源控制；汇总仍只统计已验证内容。未由当前 RED 覆盖的资源语义不在本次修改中推断。

## Git reader GREEN（当前）

- Git reader/object-session 的初始 test-compile RED 已由新增内部类型关闭；本工作单元的最新直接 RED 是本文件第 34 行所列的三个行为断言。
- 本阶段只实现 `capture.localgit` 中复用 legacy 安全约束的 internal object session，以及 preparation package 中的 Git reader；不改变旧 `LocalGitCommitCaptureAdapter` v1 bytes、text disposition、identity、receipt 或 manifest。
- 受限命令 timeout 必须覆盖 stdout 的实际消费；session/blob close 或早拒绝必须终止并等待其 owned subprocess。新 Git reader 的 attempts/实际已读 bytes 将按已澄清规则计入限额。目录 budget 与 byte-checker C0 争议保持冻结，等待它们各自的直接 RED。
- 完成后将更新 `task-2-implementation-report.md`，列明准确生产文件、测试覆盖、未执行项和未触及的后续步骤。

## 限定 RED 后的生产修复

- root 已确认 14 个限定测试中恰有 3 个预期失败、无 error：Git 在已耗尽字节限额时拒绝零字节 blob；Git 在输入与 writer close 同时失败时遗漏输出问题；目录未知子项问题错误地标为 FILE。
- Git reader 现在保留文件数限制，但在输入字节恰好达到上限时仍打开并验证零字节 blob；非零 blob 仍由实际剩余字节拒绝。writer 在任何已开始的读取结果记录前关闭；输入读取与 close 同时失败会在同一 `UNAVAILABLE` 项中保留 source-read 与 output 问题，并中止结果。
- Directory reader 的未知子项仍为 `Kind.UNKNOWN` 并进入 `unknownSubtrees`；其问题改为 `DIRECTORY/LIST_DIRECTORY`，提供文件和目录两种刷新/排除动作。普通已知文件读取失败仍为 `FILE/READ_INPUT`。
- root 当时确认限定 Maven GREEN：14/14 测试通过，0 failures、0 errors。本 agent 未运行 Maven；之后 root 已完成定向格式核验、25/25 直接测试和限定复审，见 `source-preparation-execution.md`。
- 只修改 `GitSourceOriginReader`、`DirectorySourceOriginReader`、本模块当前事实和本 progress；未修改测试、JDT、Activity、Process、model、DB 或旧 Git capture 路径。
