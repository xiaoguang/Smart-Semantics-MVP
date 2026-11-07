# Progress: 通用对象边界阅读薄实验设计

- Status: COMPLETE
- Agent role: root / experiment design
- Model: inherited main conversation model
- Started: 2026-11-02
- Last updated: 2026-11-02
- Scope: 仅编写实验设计与验证计划；采购、财务、库存三范围；不修改生产代码/资源，不运行模型或395项。
- Owning plan: 本轮用户批准先写实验设计，依据business-view-derivation.md第9.6节；不替代原生产父计划。
- Approved inputs: 当前v25、分层审计、已保存原答、历史输入与同一冻结源码。
- Current branch/worktree: existing codex/technical-analysis-cli-vue-deps; preserve unrelated changes.

## Completed

- 核既有合同缺口及78对象分层审计，选三范围共19候选对象。
- 核采购两份实际raw路径；财务/库存历史raw可追溯性不足，须诚实分层。
- 核可复用ThinModelCall及实验读取/渲染模式；旧批run-one.mjs不能重跑。
- 完成独立设计审查；修复多关联显示单槽、预算快照只读与live计账的两处冲突。
- 完整通用提示、最小合同、三业务输入、正反例、原件保护与阶段计划已保存并检查链接/一致性。

## Current state

设计和验证计划已交付准备；实际实验适配和三范围模型阅读尚未执行。独立身份与状态性质分轴，支持多个关联详情入口；当前新增业务调用0、生产修改0。

## Changed files

- This progress file.
- docs/modules/evidence-ontology/experiments/object-boundary-reading-thin-design-20261102.md
- docs/plans/evidence-ontology-object-boundary-thin-experiment-validation.md
- docs/modules/evidence-ontology/business-view-derivation.md: experimental link and orthogonal boundary/nature clarification
- docs/supplements/evidence-to-ontology-improvement-backlog.md: design-only link, no closure

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| existing code/contracts and exact saved-input inspection | inspected | LOCAL parent candidate exists; refinement DOCUMENT/DETAIL_LINE too narrow |
| bounded material/source/runner inventory | inspected | same snapshot blobs; no new capture; generic thin caller available |
| independent builder review | addressed | multiple RELATED_PANEL entries; live quota versus read-only receipts clarified |
| local document link and requirement consistency | PASS | explicit scope, prompt, 3 initial reads, <=9 theoretical starts, preservation and positive semantic gate |

## Decisions

- 不把人工parent、v6最终图或旧显示组当模型预期答案。
- 首批三业务各一任务，不逐对象新增阅读，不预设库存归仓库。
- 原raw保持；模型只读相关完整对象定义和必要原文，历史主张与源码事实分开。
- 无真实调用/实现授权在本轮被执行；执行计划列出预算但不消耗额度。

## Blockers

- 财务/库存原答来源不完整，未来G0先定位；若无法定位，不冒充raw或首轮真实输出复现。

## Exact next action

等待实验执行指令；从G0核材料与额度开始，不修改生产、不预填parent、不启动395项。

## Resume checks

- Recheck source hashes, model/account/budget selection and strict scope before an approved experiment run.

## Plan closeout destinations

- Durable decisions: docs/modules/evidence-ontology/experiments/object-boundary-reading-thin-design-20261102.md
- Remaining issues: existing source/semantic backlog, not auto-closed by experiment design
- Verification and output references: docs/plans/evidence-ontology-object-boundary-thin-experiment-validation.md
