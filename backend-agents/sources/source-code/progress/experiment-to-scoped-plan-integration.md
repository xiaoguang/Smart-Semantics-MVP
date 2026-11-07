# Progress: 实验机制完整并入关系整理设计与计划

- Status: COMPLETE_DOCUMENTATION_ONLY
- Agent role: 主Agent，设计与计划归集
- Started: 2026-11-03
- Last updated: 2026-11-03
- Scope: 按用户要求合入与最终目标一致的实验机制、失败教训及验收；只修改文档，不改生产/测试/Schema/提示/配置，不调用模型。
- Owning plan: docs/plans/evidence-ontology-scoped-relations-implementation.md
- Approved inputs: 实验总设计及迁移索引、最近W/V/库存零模型/一次补读交付、实际源码和当前两个子计划。
- Current branch/worktree: codex/source-analysis-import；保留全部已有修改。

## Completed

- 核对既有K01—K45/G01—G25归集，不把历史已迁能力重复立项。
- 发现四项需落实到单关联验收：规范值摘要、声明/实际来源一致、FAILED退出码、新入口鼠标与旧SVG命中分账。
- 核到PrivateModelJobResultStore已有共享预算API；实验SupplementalBudgetBridge只是一次授权旁账，不当成已实现通用生产能力。

## Current state

详细设计第11节E01—E20、单关联四项保护及完整实施任务已合入。保留先一条旧关联的里程碑；区分已实现守恒、本轮代码接线、已有原答缺审阅及需未来授权的真实新识别。生产仍v27，全部新实施框未勾选。

## Changed files

- docs/modules/evidence-ontology/scoped-relation-refinement.md：20组增量对应、7类禁用做法及未证明结论的流程。
- docs/plans/evidence-ontology-single-legacy-association-implementation.md：四项保护到真实反例，首轮估计6—11小时。
- docs/plans/evidence-ontology-scoped-relations-implementation.md：全部适用机制到任务/消费者，整体估计15—25小时且包含首轮，不重做既有能力。
- docs/modules/evidence-ontology/business-view-derivation.md：9.6.5同步合入归属。
- docs/modules/evidence-ontology/experiment-document-migration-map.md：新增增量导航，历史清单及分母保持。
- docs/supplements/evidence-to-ontology-improvement-backlog.md：文档已归集/生产未实施边界，未关闭原待办。

## Verification

- git diff --check通过；6文档新增/相关本地引用、围栏、E01—E20编号和全部执行框未勾选检查通过。
- 1217个src/main、src/test、.mvn及pom/启动器文件清单摘要保持332519765be67017604852d651c92865bc831bd69101d5aef6d317442c7acc36；无生产/测试/资源/构建改动。
- 仅文档自检；未运行Java、编译、JUnit、浏览器、Provider、预算预占或正式发布，未重跑395。
- 自检：首轮不消费supplemental新主张；完整计划消费历史追加但不授权新启动；候选缺接受不被自动采用；值摘要/来源映射/失败退出/新旧鼠标计量均有直接反例。

## Decisions

- 合入完整机制不等于采用全部候选；合法引用不是语义接受，源审阅不是模型输出。
- 不复制实验业务ID/固定错误位置到生产，不重置3+1，不为新合同发模型。
- 不把“无法零模型证明新结论”解释为删除该设计；记录实际输入、机制、继续条件和保留状态。

## Exact next action

交付合入后的设计与实施清单；待实施授权后先跑单关联G0，原父计划和完整子计划保持原关系，不开放新模型调用。

## Plan closeout destinations

- Durable decisions: docs/modules/evidence-ontology/scoped-relation-refinement.md
- Remaining issues: 同一完整计划及Backlog按实际状态保存。
- Verification and output references: 本进度记录；本轮无正式发布实物。
