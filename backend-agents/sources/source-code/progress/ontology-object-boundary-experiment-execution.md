# Progress: 对象边界薄实验执行

- Status: COMPLETE_EXPERIMENT_LIMITED_PASS_PRODUCTION_HANDOFF_OPEN
- Agent role: root / experiment execution
- Model: inherited main model; business reading Luna/low/fast
- Started: 2026-11-02
- Last updated: 2026-11-02
- Scope: 采购/财务/库存三范围19候选的边界、组成/关联及依据阅读，有限局部纠正和实验图；不修改生产、不跑395。
- Owning plan: docs/plans/evidence-ontology-object-boundary-thin-experiment-validation.md
- Approved inputs: 当前v25及保留原答、snapshot528e、既有ThinModelCall/Provider/预算、原四修复及三对采用。
- Current branch/worktree: codex/rag-frontend-phase-one; all experiment implementation isolated under .workspace/ontology-object-boundary-reading-experiment-20261102; no branch/production changes.

## Completed

- 已读计划和设计；用户已明确批准执行，不再把设计阶段限制当执行阻断。
- 已分工材料预核和额度/fast调用器预核；root负责实验合同、校验、请求及采用/绘图。
- G0完成：19对象、36连续源码单位、19物理文件SHA；预算native334+external37保守371/495，三个新边界目标沿同一cohort31入口范围。
- 实验合同直接RED7失败/1通过，薄实现后10项直接检查通过；生产697文件摘要与四修复/三采用冻结。
- 三初次启动均在Codex状态目录权限处EPERM，模型raw不可用；原失败/额度保留。原目标attempt2经已批准的权限执行，3份Luna/low/fast完整回答到达。
- actual Provider耗时采购20497ms、财务18105ms、库存17349ms；结构采购6/6、财务7/7、库存3/6完整对象通过，正在逐条核语义与局部display缺项。

## Current state

8次新物理启动（3本地入口权限失败＋5完整回答）；三业务19候选审读结束，69个准确位置采用。3条反向组成和2个锁定兄弟改写拒绝，正确位置保留。新HTML已实际打开：对象/明细/关联详情可用；原SVG鼠标错点仍复现，键盘目标正确。10合同、4投影自检、30独立守恒通过。生产697文件、原目录、四修复三采用保持。

## Changed files

- This progress file; W materials/requests/contract/tests/helpers/calls/预算与捕获回执。

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| git status / branch | inspected | unrelated dirty work preserved; experiment-only isolation |
| node module availability | inspected | ajv/jsonc-parser unavailable; reuse strict JSON helper/native checks, no dependency install |

## Decisions

- Ruling: use approved isolated experiment directory in existing checkout, not a new Git worktree — immutable local evidence and untracked module must remain available; no production edits are in scope.
- Run only experiment direct checks, not repository suites; heavy commands serial.
- No manual business after-values; new model decisions and display grouping separately recorded.
- Ruling: selected ThinModelCall requires JSON objects for input/schema, corrected the experiment request assembler before any call; production untouched.
- Ruling: this helper stores original request bytes; speculative canonical mismatch did not occur and no compatibility fix was made.
- Ruling: PART_OF must specify current-object→other-object direction in prompt; current finance reciprocal composition exposes contract ambiguity. Fix generic instruction, not prefill business parent.
- 原文S27确有“赎回序列号”，撤销将该措辞当无据的初步误审；仅表示源码定义状态处理，不推资金赎回。

## Blockers

- 财务/库存历史首次raw不可核，仍明确使用历史导入定义+冻结原文；不称完整raw复现。
- 本次每稳定目标剩1次启动；只用于财务和库存具名真实缺口，采购不再追加。

## Exact next action

实验执行结束。后续生产迁入另行批准，沿本次真实输入/raw/准确位置和保护机制验证；不自动恢复父计划或追加调用。

## Resume checks

- Read this file, live call ledger and exact saved raw before any resume; do not repeat STARTED tasks.

## Plan closeout destinations

- Durable decisions: experiment design and production design linkage only
- Remaining issues: existing evidence-to-ontology backlog
- Verification and output references: experiment W final-report and HTML; all requests/raw retained

## Final verification / handoff

交付：docs/reviews/evidence-ontology-object-boundary-thin-experiment-delivery-20261102.md；W/checks/final-verification.json、conservation-independent.json、browser-verification.json、source-map-resolution.json及public/业务本体边界阅读-薄实验.html。10合同、4投影自检、30独立守恒通过。8物理启动/5完整答/3本地权限失败，剩余问题如实进入设计与backlog；生产父计划未关闭。此进度仅保留生产迁入交接，原实验产物均原位保留。
