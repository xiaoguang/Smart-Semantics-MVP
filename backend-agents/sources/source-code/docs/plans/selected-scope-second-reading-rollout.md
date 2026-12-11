# 按用途精读的生产使用实施计划

> 实施时按本清单逐项核对。用现有生产接口和已保存的真实回执完成有限落地；如发现确定的程序缺口，先记录实际输入、拒绝点和最小接点。

**目标** 让 Skill 能准确执行已获准的选定用途精读：从正式首轮检查点选用途，用显式配置发起两次独立阅读，查询两份正式候选并给出源码依据和未决事项。

**状态** P1—P3 已完成。Skill、操作参考及项目约定已同步，零新增模型调用。正式路径及两个用途的语义结果由既有真实回执和本次离线复核支持。其他用途的识别效果仍待验证。[生产详细设计第11节](../modules/evidence-ontology/second-reading-precise-identification-design.md#11选定用途的生产使用设计) · [原实施清单](second-reading-precise-identification-implementation.md) · [离线端到端推导](../../.workspace/source-scope-second-reading-operational-design-20261120/offline-derivation.json)

## 生产现状与修改范围

| 职责 | 当前实际行为 | 本计划动作 |
| --- | --- | --- |
| 用途选择与材料准备 | `OntologyConfiguredRuntime` 解析已有 `selectedSourceTaskRefs`；`OntologyReviewedComposition` 按准确来源检查清单、恢复材料和原首答。空首答正例正式通过。 | 复用现有接线。在 Skill 中要求选定用途显式列名单，说明怎么取准确来源和冻结身份。 |
| 模型及节奏 | 当前正式二轮可接收配置中的 model/effort，使用正常速度 `default`，双读由现有执行器和共享账本控制。两组 Sol 实际调用已保存。 | 区分首轮默认与经用户明确批准的选定用途 Sol 精读。通过现有配置选择，历史运行仍按原身份重开。 |
| 阅读、两答和正式查询 | `OntologyRefinementMaterial` 认证完整四字段输入及 `LOCAL`，`OntologyRecordCorrectionLoop` 保留同材料的独立两答，Publisher、Store、Reader 已完成真实保存与新 JVM 重开。 | 复用原合同及 JSON 查询；在使用说明中把候选、核对观察和已有采用分开。 |
| 全流程与边界 | Skill 已区分按用途发现新候选与给已有记录写意见。操作参考写明有限 Sol 选法、明确授权范围和三条实际 CLI 命令。 | 使用现有生产接线。本批只改文档，Java、CLI 参数、证据、提示、Schema 和发布格式保持。 |

明确超出本批的三项：联合关系、计算和业务绑定的二轮精读扩展；自动生成 LOCAL 计划或自动选择模型；候选业务采用及显示调整。现有 `ONTOLOGY_REFINEMENT_SOURCE_MENU` 是另一条目录任务入口，不能用它生成 LOCAL 精读声明。真实验证目前覆盖 U110、U10，其他用途在已有规则下单独选择和验证。[目录入口的种类限制](../../src/main/java/org/sourceanalysis/app/adapter/cli/OntologyConfiguredRuntime.java#L8475) · [精读种类限制](../../src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyRefinementMaterial.java#L605)

## 执行清单

### P1．固定边界和操作输入，15—25 分钟

- [x] 核两份正式计划。同一 Java 17 构建、首轮及联合检查点、同源材料和共享账本，两组各选一个准确的 `LOCAL` 任务。
- [x] 核配置示例。使用所选用途自己的 `modelSchemaId` 和 `sourceTaskRef`，用占位符说明实际取值。正例配置均为 Sol／ultra、`serviceTier=default`、单用途两次、并发一，四份真实调用的 `fastMode` 均为 `false`。

### P2．更新 Skill 和工程约定，25—40 分钟

预计需要更新三个说明文件。

- [x] Skill 按用户意图选择已有记录复核或用途级精读，从零运行沿实际支持且获准的范围。[Skill 主说明](../../skills/source-analysis/SKILL.md)
- [x] 操作参考补齐配置、命令和结果字段。三条命令分别与采购、库存的正式命令回执逐参数对上。`ALL_SOURCE_SCOPES` 仍由明确任务名单限范围。两份候选各自保存，`CHECKED` 表示执行处置，`NOT_APPLIED` 表示未采用。[操作参考](../../skills/source-analysis/references/ontology-analysis.md#precise-second-reading-and-independent-candidates)
- [x] 项目约定同步首轮通常 Luna／low、明确授权的选定用途二轮可用 Sol／ultra，以及正常速度和历史身份要求。[项目约定](../../AGENTS.md)

### P3．零新调用验收及更新状态，20—35 分钟

- [x] 核实采购空首答与库存部分首答都进入正式选定用途精读。缺材料、错来源、身份覆盖错误和非 `LOCAL` 的边界以现有代码与直接反例核对。一侧未完成及未知启动的处置来自现有执行逻辑，两个真实样本均为成功双读。[真实材料认证与身份覆盖](../../src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyReviewedComposition.java#L995) · [拒绝反例](../../src/test/java/org/sourceanalysis/app/analysis/knowledge/OntologySourceScopeIndependentReadingTest.java#L115) · [未完成与未知启动](../../src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyRecordCorrectionLoop.java#L1225)
- [x] 核对原包、实发请求、四份原答和正式目录。用现有核验程序只读复算，采购 137 项及 3 项账本历史分段、库存 136 项通过。两份目录分别与当时的新 JVM 输出逐字节一致，两侧候选分别等于自己的原答解析值，已采用业务视图保持。共享账本按 198→200→202 分段，原额度文件、此前事件摘要与两段新增终态匹配。[采购正式回执](../reviews/procurement-sol-formal-second-reading-20261119.md) · [库存正式回执](../reviews/inventory-sol-formal-second-reading-20261120.md)
- [x] 更新原清单的对应项。此次未启动模型、Java 或采集。其他用途的业务效果待验，联合关系、计算、业务绑定的按用途入口仍未支持。[原实施清单](second-reading-precise-identification-implementation.md#选定用途的后继落地)

| 用途 | 离线复核的业务结果 | 正式产物 |
| --- | --- | --- |
| 采购 U110 | 两答均识别出采购订单到来源销售订单，引用 `linkNumber`，可回查可采购剩余数量和采购金额。两份候选分别保留。 | [新 JVM 目录](../../.workspace/procurement-sol-formal-second-reading-20261119/final-catalog.json) |
| 库存 U10 | 两答均识别出单据头、明细、商品各自的关系。单据头去重计数与明细数量汇总分别保留 SQL 依据。 | [新 JVM 目录](../../.workspace/inventory-sol-formal-second-reading-20261120/final-catalog.json) |

三步合计约 **60—100 分钟有效工作**，本计划调用预算为 **0**。这是文档和已有接口的落地及验收工时。以后如批准一个新用途的真实双读，沿用现有共享账本预留两次，实际失败也按原规则记账。现阶段无全量耗时估计，不把两个样本的约 40 分钟、37 分钟作为未来时限。
