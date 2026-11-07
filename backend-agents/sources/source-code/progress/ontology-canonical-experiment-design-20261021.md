# Progress: 统一本体整理实验详细设计

- Status: COMPLETE
- Agent role: 实验设计与真实输入核对
- Model: parent session
- Started: 2026-10-21
- Last updated: 2026-10-21
- Scope: 只写实验详细设计和导航；不改正式代码、正式合同、原实验或图，不启动Provider。
- Owning plan: docs/modules/evidence-ontology/canonical-consolidation-experiment-design.md
- Approved inputs: canonical-consolidation-proposal.md、准确395任务及390候选、已保存请求／源码映射、原图、已核错误反例。
- Current branch/worktree: 当前共享工作区，保留原有改动。

## Completed

- 已核对395选区及候选原件、两条采购与一条销售关系的实际位置。
- 核对sourceUnits／bodyStore／sourceCatalog等真实请求结构，区分原答、normalized candidate与程序组合结果。
- 核对完整重复组：选区内商品51条、仓库45条；背景历史记录不混入分母。

## Current state

实验详细设计已写完并经只读复核；澄清静态配方冻结与真实前答后的完整请求冻结、逐任务核对后放行依赖。未改生产实现或原件，未启动实验。

## Changed files

- 本文件。
- docs/modules/evidence-ontology/canonical-consolidation-experiment-design.md。
- docs/modules/evidence-ontology/canonical-consolidation-proposal.md（仅加实验入口）。

## Verification

| Command | Result | Key output |
| --- | --- | --- |
| git status --short | 已读 | 无清理或覆盖已有工作 |
| 定向读取原JSON和源码 | 已完成 | source引用必须按实际请求定域；关系条件散落于不同子记录 |
| 文档引用与基线检查 | PASS | 13任务锚点均属选区、候选和请求存在；395／390／11824等计数一致 |
| 文档结构及完整性检查 | PASS | 本地链接、围栏、关键设计项与空白检查通过 |
| 独立只读设计复核 | 已完成并修正 | E1不伪造未来前答；E5按任务执行并绑定采用版本 |

## Decisions

- 实验先用同一适配器验证完整样本，再可扩展准确选区；不重跑原395识别。
- 不承诺某个重复数量或单次回答保证正确；验收比较实际原文和真实反例。

## Blockers

无文档阻断；具体新请求容量和任务数应由后续零调用准备实测，不在文档中伪造。

## Exact next action

向用户交付实验设计文档；后续实验执行另按该文档冻结新输入和任务，不把本文当执行完成。

## Resume checks

读取新实验设计；核对其输入来源、范围与当前Git状态。

## Plan closeout destinations

- Durable decisions: canonical-consolidation-experiment-design.md
- Remaining issues: 该文档的边界及失败结论。
- Verification and output references: 该文档真实样本索引及文档检查。
