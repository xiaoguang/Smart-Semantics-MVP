# Progress: 实体绑定冻结与分场景识别实验设计

- Status: COMPLETE
- Agent role: 设计／调试／审阅
- Model: GPT-6 Sol / xhigh
- Started: 2026-10-17
- Scope: 文档与上次实现基线记录；本轮不实现、不运行业务模型，不处理上下文精简、联合阅读和正式迁移。
- Owning plan: docs/plans/evidence-ontology-source-first-remediation.md；拟议增量实验设计在docs/modules/evidence-ontology/scene-bound-ontology-experiment-20261017.md。
- Approved inputs: 用户要求解决1—4、解释原因、记录上次实现和实验设计；第5暂不优化但保留检查；第6延期。
- Current branch/worktree: codex/technical-analysis-cli-vue-deps；既有工作区修改保留。

## Completed

- 核对真实原答、owned adapter、v5来源关系合同及实际投影消费者。
- 发现并向用户纠正旧审阅错误：sourceLinks本就是合法关系拥有者，已有SOURCE_LINK＋GLOBAL端点解析，不能要求在ontology.relations重复。
- 两个只读审阅分别核对实体／关系和计算／分支可复用结构；没有运行测试或业务模型。

## Current state

设计交付完成：上次实现基线105行、实验设计212行、指纹manifest和原适配器逐字节文本副本已保存。旧报告纠正SOURCE_LINK/GLOBAL容器解释；模块导航和backlog同步。新流程未实施，新增业务调用0，生产代码改动0。

## Changed files

- docs/modules/evidence-ontology/scene-bound-ontology-experiment-20261017.md
- docs/modules/evidence-ontology/source-owned-facts-baseline-20261017.md及同名JSON
- docs/modules/evidence-ontology/experiments/source-owned-facts-baseline-20261017/owned_adapter.py.txt
- docs/modules/evidence-ontology/source-owned-facts-verification-20261017.md
- docs/modules/evidence-ontology/README.md
- docs/supplements/evidence-to-ontology-improvement-backlog.md
- 本progress文件；静态核对回执在原实验workspace新增scene-design-documentation-check.json。

## Verification

- git status --short已检查；不运行代码测试／重型验证。
- 文档静态核对通过：30项原工件／依赖指纹匹配，代码文本副本匹配，原prompt／完整request／raw答复不变；新文档相对链接、代码围栏通过。
- 独立只读审阅发现历史依赖锁定边界不足：补录7个直接依赖／presenter文件指纹，并明确仅是设计时记录、不追认历史锁定；旧receipt不变。
- 两段预算、延期范围和证伪条件均已检查；未将结构保证或文档设计说成业务实测成功。

## Decisions

- 第5机械引用问题不优化，也不删除现有阻断／原答保存。
- 第6上下文精简、联合阅读、正式接入均延期；新增实验目录大小仍需调用前正常实测，不实施压缩。
- 不重建关系提升、语言解析、数据流或状态机框架；复用已实现SOURCE_LINK解析。
- 两阶段是待审实验变化，不能写成既有“每包一次／两轮”已保持不变。

## Blockers

无文档阻断。后续实际实施／模型执行不属于本轮请求。

## Exact next action

交付本设计。未来若执行，先E0旧原答零模型复放及新阶段RED/GREEN，再按明确范围执行完整E116最多2次Luna/low；不在本轮自动启动，也不做压缩、包对或正式迁移。

## Plan closeout destinations

- Durable decisions: docs/modules/evidence-ontology/scene-bound-ontology-experiment-20261017.md。
- Remaining issues: docs/supplements/evidence-to-ontology-improvement-backlog.md。
- Verification/output: 基线manifest与本设计文档；旧原答和代码保持不变。
