# Progress: 代码单元与操作范围直接检查

- Status: COMPLETE
- Agent role: 本轮实验直接测试
- Model: Codex subagent；业务生成模型调用 0
- Started: 2026-10-27
- Last updated: 2026-10-27
- Scope: 仅新增 `.workspace/ontology-code-unit-operation-experiment-20261027/direct-checks.mjs`、本进度文件及运行后 `checks/` 中的直接检查日志；不改旧 E、生产或其他文件
- Owning plan: `docs/modules/evidence-ontology/experiments/operation-evidence-closure-thin-design-20261027.md`
- Approved inputs: 用户批准的代码单元薄实验和固定 `unit-core.mjs` 接口；旧范围实验 E 只读；本地不同符号小型 fixtures
- Current branch/worktree: `codex/technical-analysis-cli-vue-deps`；共享 dirty 工作区

## Completed

- 已核对共享工作区状态，保留现有改动。
- 已读取代码单元操作证据闭合设计与相关进度；确认新实验 E 尚不存在。
- 已向主代理确认 `partitionTargetIssues` 与 `unit-core.mjs` 的导出位置、解析结果字段及全局错误的目标阻断行为。
- 已新增直接检查脚本，使用不同符号的本地 fixture，不包含预写业务答案。

## Current state

测试编写子任务完成。直接检查包含单元 SHA／偏移／连续分段及完整原文回取、额外手填字段拒绝、真实方法身份与 CONTINUOUS_SOURCE 区分、目标局部隔离与根级阻断。当前 `unit-core.mjs` 尚未提供，主代理实现后可重跑同一入口验证 GREEN。

## Changed files

- progress/ontology-code-unit-operation-direct-checks-20261027.md
- `.workspace/ontology-code-unit-operation-experiment-20261027/direct-checks.mjs`
- `.workspace/ontology-code-unit-operation-experiment-20261027/checks/direct-checks.json`（本次 RED 执行记录）

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| `node .workspace/ontology-code-unit-operation-experiment-20261027/direct-checks.mjs` | 预期 RED | 退出码 1；`RED_EXPECTED_MISSING_MODULE`；日志记录在新 E/checks；业务调用 0 |

## Decisions

- 测试符号与名称使用不同于旧业务数据的合成小夹具，不手填采购答案或旧行号。
- 复用旧 E 的 `indexSource` 只构造测试所需的源索引；旧 E 保持只读。
- 所有地址、摘要、UTF-16／UTF-8范围均由小型测试正文及程序计算；模型输入不在本任务中构造。

## Blockers

- 无；解析字段名及 `UNIT_FIELDS_ONLY`、`SOURCE_BODY_DRIFT`、`CROSS_SEGMENT_UNIT`、`CALL_TARGET_MISMATCH` 均已按主代理接口对齐。

## Exact next action

主代理实现 `unit-core.mjs` 后运行新 E 的直接检查并反馈 GREEN；本代理不运行额外检查。

## Resume checks

- 仅检查本进度及新 E/direct-checks.mjs 与新 E/checks。
- 不读取或编辑其他实验文件，除只读访问旧范围实验 E 以加载 `indexSource`。
- 不调用业务模型、不运行全套或重型检查。

## Plan closeout destinations

- Durable decisions: owning experiment design
- Remaining issues: 主代理按实际实验结果记录
- Verification and output references: 新 E 的 direct-checks.mjs 与 checks 直接检查日志

Keep this handoff while the plan is active. At whole-plan closeout, consolidate
the information above into its durable destinations and remove the temporary
task file; do not archive a second copy of the progress record.
