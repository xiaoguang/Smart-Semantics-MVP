# Progress: 源内范围引用与条件范围直接检查

- Status: COMPLETE
- Agent role: 本轮实验直接测试
- Model: Codex subagent
- Started: 2026-10-27
- Last updated: 2026-10-27
- Scope: 仅新增实验 E/direct-checks.mjs 与本进度文件；不改生产、不调用业务模型、不运行全仓或重型测试
- Owning plan: docs/modules/evidence-ontology/experiments/citation-range-condition-scope-thin-design-20261027.md
- Approved inputs: 用户批准的薄实验与固定 range-core API；旧实验 A 的冻结请求、实答及 protocol.mjs；混合换行与 Unicode 的本地小夹具
- Current branch/worktree: codex/technical-analysis-cli-vue-deps；共享 dirty 工作区

## Completed

- 读取模块级 AGENTS.md、上级 backend-agents/AGENTS.md 与 progress/TEMPLATE.md。
- 确认旧 A 中现有 projectReference 投影和真实 referencePath 实答路径。

## Current state

直接检查已写。旧投影真实反例以预期断言 RED 退出；主代理随后在当前实现上 fresh 运行正常检查并报告 8/8 GREEN。本代理未重跑该检查。保留此记录作为未来生产迁入的直接测试交接；实验 GREEN 本身不代表生产迁入或全量语义通过。

## Changed files

- .workspace/ontology-range-citation-scope-experiment-20261027/direct-checks.mjs（本地实验目录受 `.gitignore` 忽略）
- progress/ontology-range-citation-direct-checks-20261027.md

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| `node .workspace/ontology-range-citation-scope-experiment-20261027/direct-checks.mjs --old-projection` | 预期 RED | 退出码 1；`AssertionError` 指出旧 `condition` 字段存在（实际 true、期望 false）；冻结请求、实答及旧模块均成功装载 |
| `node --check backend-agents/sources/source-code/.workspace/ontology-range-citation-scope-experiment-20261027/direct-checks.mjs` | PASS | 语法有效 |
| `node .workspace/ontology-range-citation-scope-experiment-20261027/direct-checks.mjs` | PASS（主代理报告） | 当前代码 fresh 运行 8/8；本代理未重跑 |
| `git check-ignore -v backend-agents/sources/source-code/.workspace/ontology-range-citation-scope-experiment-20261027/direct-checks.mjs` | 确认 | 实验目录按模块 `.gitignore` 忽略；脚本仍在共享工作区可见 |

## Decisions

- 旧投影 RED 只检查来源冻结的 response 和 actual-request；不编辑或回放生成请求。
- 检查程序只验证地址解析和结构保真；地址正确不代表选中的业务语义正确。
- 对重复同句只验证地址导致的正文位置差异，不宣称位置正确等于语义正确。

## Blockers

- 无。

## Exact next action

未来生产迁入前，按当前 API 再评估直接检查的适用范围；本实验没有授权或验证生产迁入。

## Resume checks

- 检查本进度和 `E/direct-checks.mjs` 是否仍是唯一本代理变更。
- 只运行当前直接检查；不调用业务模型或全仓测试。

## Plan closeout destinations

- Durable decisions: owning plan 的当前设计文档
- Remaining issues: 由主代理按薄实验结果记录
- Verification and output references: 本进度与 E/direct-checks.mjs

Keep this handoff while the plan is active. At whole-plan closeout, consolidate
the information above into its durable destinations and remove the temporary
task file; do not archive a second copy of the progress record.
