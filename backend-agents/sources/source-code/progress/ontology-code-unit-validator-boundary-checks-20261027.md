# Progress: 代码单元验证边界隔离直接检查

- Status: COMPLETE
- Agent role: 边界回归直接测试
- Model: Codex subagent；本任务业务模型调用 0（实验调用额度已用完）
- Started: 2026-10-27
- Last updated: 2026-10-27
- Scope: 仅新增 `.workspace/ontology-code-unit-operation-experiment-20261027/validator-boundary-checks.mjs`、本进度文件，以及该直接入口生成的 `checks/` 日志；旧 E、13 个 program-freeze 文件、生产与适配实现均只读
- Owning plan: `docs/modules/evidence-ontology/experiments/operation-evidence-closure-thin-design-20261027.md`
- Approved inputs: 主代理指定的旧 `protocol.mjs`、现有真实 request/raw/catalog 及冻结实验材料；默认入口将导入主代理后续提供的 `safe-protocol.mjs`
- Current branch/worktree: `codex/technical-analysis-cli-vue-deps`；共享 dirty 工作区

## Completed

- 已核对仓库及 source-code Agent 作用域规则、`progress/TEMPLATE.md` 与 owning plan。
- 已登记本任务唯一新增脚本和限定范围；不会调用模型或运行旧实验及全套检查。
- 已新增 `validator-boundary-checks.mjs`：仅读取 scope-a 冻结 request/raw/catalog，每个反例都克隆 raw；覆盖格式错误局部隔离、同源错 callee、准确双目标基线和根 scope 全局阻断。
- 已按要求运行旧 `protocol.mjs` 入口，真实 RED 4 项中 2 项失败：畸形 target 触发 TypeError；错 callee 未被识别。准确原答和根 scope 阻断两项通过。
- 已使用同一脚本运行主代理的默认 `safe-protocol.mjs` 入口，4/4 GREEN。

## Current state

指定的适配边界直接检查完成。实际旧版与安全入口使用相同输入和断言；安全入口保持兄弟 target 可用、拒绝错 callee，并保留准确基线与根 scope 阻断。

## Changed files

- progress/ontology-code-unit-validator-boundary-checks-20261027.md
- `.workspace/ontology-code-unit-operation-experiment-20261027/validator-boundary-checks.mjs`
- `.workspace/ontology-code-unit-operation-experiment-20261027/checks/validator-boundary-checks-old.json`
- `.workspace/ontology-code-unit-operation-experiment-20261027/checks/validator-boundary-checks-safe.json`

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| `node .workspace/ontology-code-unit-operation-experiment-20261027/validator-boundary-checks.mjs --old` | RED，退出码 1 | 2 PASS / 2 FAIL；TypeError 与缺少 `CALL_TARGET_MISMATCH`；`checks/validator-boundary-checks-old.json` |
| `node .workspace/ontology-code-unit-operation-experiment-20261027/validator-boundary-checks.mjs` | GREEN，退出码 0 | 4 PASS / 0 FAIL；`checks/validator-boundary-checks-safe.json`；业务调用 0 |

## Decisions

- 真实旧实验 JSON 仅用于构造克隆反例，不更改 request/raw/catalog 或冻结材料。
- 错 callee 使用 catalog 中已知的非对应方法身份；业务词不参与规则，地址与身份均从现有材料机械导出。
- `--old` 与默认安全适配共用同一脚本和判定断言；不在测试中伪造预写业务答案。

## Blockers

- 尚需确认旧 `protocol.mjs` 的导出接口和真实原答文件映射；默认 `safe-protocol.mjs` 由主代理实现。

## Exact next action

直接测试及 RED→GREEN 交接完成；后续由主代理纳入实验报告，不改 safe/core/protocol。

## Resume checks

- 只读本进度、assigned N 中的真实输入与 protocol/unit catalog；仅写本进度、validator-boundary-checks.mjs 与其 checks 日志。
- 不改原 direct-checks/core/protocol/生产、calls 或 program-freeze 文件；不调用模型，不重跑旧实验或重型检查。

## Plan closeout destinations

- Durable decisions: owning experiment design
- Remaining issues: 主代理记录安全适配后的结果
- Verification and output references: N/checks 下本直接检查日志

Keep this handoff while the plan is active. At whole-plan closeout, consolidate
the information above into its durable destinations and remove the temporary
task file; do not archive a second copy of the progress record.
