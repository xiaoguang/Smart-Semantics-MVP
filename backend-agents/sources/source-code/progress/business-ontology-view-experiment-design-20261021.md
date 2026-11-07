# Progress: 业务视角本体薄实验详细设计

- Status: COMPLETE
- Agent role: 实验设计、实物核对与文档审查
- Model: 主会话；本轮业务 Provider 调用为 0
- Started: 2026-10-21
- Last updated: 2026-10-21
- Scope: 新增通用框架的实验详细设计及文档导航；不运行实验、不改生产代码、合同、旧目录和原答。
- Owning plan: 用户要求的“复用现有证据和阅读结果、缺什么再补读、业务本体图”实验设计。
- Approved inputs: 当前 609 定义、来源面向、原 395 任务和 390 候选回答、实际请求及私有映射、已冻结源码；全部只读核对。
- Current branch/worktree: 现有共享工作区，已核 Git 状态；保留所有既有修改。

## Completed

- 读取适用仓库规则和既有两轮整理实验设计。
- 核对当前目录 609 条、52 个对象类型，合并描述实际保存在 sourceFacets。
- 核对现有薄取材入口及销售退货、财务分类和人员遗漏的真实反例。
- 完成业务视角实验详细设计与README导航：通用识别方法、E0—E7输入输出、取材／压缩／补读、阶段合同、提示、业务图、5形态验收、调用预算和迁移边界。
- 独立只读审查并修正3项：完整导航分母、补读后复审预算、逐记录接受的阶段合同。复核未再发现这3处的明确矛盾。
- 直接核3份基线SHA、609／54／222／777展开计数、61原答路径、395任务／31入口／430用途导航；本地链接、JSON示例及调用预算均通过。

## Current state

文档工作已完成，设计待用户审阅；实验尚未实施。覆盖通用对象、动作、规则、关系和分析影响，不将销售退货写成框架模板。未创建Z运行目录，未调用业务Provider，未改生产代码或旧实验。

## Changed files

- 本进度。
- docs/modules/evidence-ontology/business-ontology-view-experiment-design.md。
- docs/modules/evidence-ontology/README.md：仅加实验导航。

## Verification

| Command / check | Result | Boundary |
| --- | --- | --- |
| git status --short | 已核 | 未改既有工作 |
| 当前 canonical 与映射摘要 | 已核 | 只读，不代表语义验收 |
| 当前材料、SourceFacet 与适配入口 | 已核 | 新业务投影尚未实现 |
| 最终文档围栏、JSON示例及3个本地链接 | PASS，0错误 | 文档570行、54751字节；只证明文档机械一致 |
| 3份旧基线SHA及61个原答路径 | PASS | 原件只读、无漂移；不代表全量语义通过 |
| 609节点展开及已保存导航 | PASS | 54合并节点／222facet＋555未合并＝777源定义；395任务／31入口／430用途／29来源选择 |
| 调用预算 | PASS | G=5、P=1时初始11，业务上限38，至多1兼容探针另记；未实发 |
| 独立设计复核 | 已完成 | 仅设计可执行性，不代表实验业务成功 |
| 业务模型、生产测试及全仓测试 | 未运行 | 本轮仅文档 |

## Decisions

- 只交付实验设计；使用新私有视图，原件和正式准入保持。
- 业务范围来自实际用途和材料，框架不预设行业、领域列表或必经审批流程。
- 补读仅处理具名缺口；保留独立正确结果，不重跑原 395 项。

## Blockers

无文档阻断。部分旧 rawResponsePath 有重复目录片段，但61个不同路径均有实物；设计明确原样校验，不猜路径。冻结源码完整basis绑定仍需未来执行沿实际manifest核对。

## Exact next action

交付文档链接和核心设计说明。下一实施任务先审阅设计，再冻结实际导航、scope-plan和请求；不得把当前文档校验称作实验成功。

## Resume checks

先核设计状态和当前基线；文档完成不等于实验通过。执行需另建目录并冻结实际任务清单。

## Plan closeout destinations

- Durable decisions: docs/modules/evidence-ontology/business-ontology-view-experiment-design.md。
- Remaining issues: 新设计的限制、风险与后续实验发现登记。
- Verification and output references: 新设计与本进度的直接核验结果。
