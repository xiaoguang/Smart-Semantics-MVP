# 实验知识到生产设计的逐文档覆盖清单

## 当前完整归集与生产迁移边界

原G01—G20及逐文档表保留历史位置。本轮从留存索引214条出发，补扫74个工作目录，得到2,687份文档位置和2,966份代码/脚本位置；这些含重复快照/开发提示/验证工具/旧实现，不能称为独立实验数。逐文件的修改前摘要、原件角色、知识族、生产拥有处和迁移状态在`.workspace/ontology-experiment-production-design-reconciliation-20261101/`登记；自动文件归类只用于导航/完整性，不当作逐份语义审阅或已迁入证明。

实施前[代码对照](../../reviews/evidence-ontology-experiment-production-reconciliation-20261101.md)以31组职责定位15项差异；当前紧凑v24已正式发布并独立重开，准确处置及实测见[本轮交付](../../reviews/evidence-ontology-current-thin-production-delivery-20261101.md)。新增K41—K45、G21—G25和生产实施部分给出输入输出、最少接点及继续门，缺审阅的能力不因文档归集而完成。原盘点分母、原件、代码和模型原答不被新分母回写。新交付单独加入保全索引；当前拥有设计的摘要按实更新，历史原件哈希不改。

| 后继家族 | 覆盖原件/成功与失败机制 | 知识去向 | 当前实施边界 |
| --- | --- | --- | --- |
| G21 固定增量审读与权威边界 | generic-type-relation、authority-delta、bound-financial等原prepare/core/project、请求/原答；current只读、候选只给未决、固定面向/角色及直接helper | K20/K28—K34/K41；实施差异07/09 | 槽/保护已接；通用current/候选装配和问题到策略仍部分，不能迁自由数组或客户特例 |
| G22 四目标真实纠正及两层封存 | 真实Luna原答、具名连接PATCH、v11交接/后继Importer及源审阅；保存/独立重开实物 | K30—K34/K41；差异09/10 | 四修复保留；零模型整理不冒称新识别；普通catalog与阅读投影出口分开 |
| G23 来源分项、限定读写采用和精确图边 | 原对应审阅、旧记录来源追踪、三采用、v19—v21、七图边断言；端点/父范围/操作分项 | K21/K24/K42/K43；差异01—03/05/06 | 三对限定采用已接；主单/行效果显示重叠仍需操作比较，不能按名字/端点消重 |
| G24 量说明、角色及业务就绪 | q146/q147/m51/m52准确原答；v22四投影/七图；v23三类报告；现有单位换算和库存保存/反审核源码 | K23/K44；差异01/04—06 | 保已有公式/角色；转换代码不等于汇总可比，写入代码存在不等于当前分支已评估。报告false不伪报无证据 |
| G25 生产核对、性能、Codec与可使用出口 | A—E/M1—M3/Codec测量、同次核验、版本消费者、CLI/Skill、实际点击及本次只读矩阵 | K35—K40/K45；差异10—15 | 局部测量按原输入/路径保留；全系统上限未证，先实测再扩；历史摘要标签/Skill缺口归当前实施 |

留存分四种用途：①当前生产拥有文档继续原位更新；②历史设计/证伪方案不重写、明确原版本；③请求/Schema/原答/源审阅/失败/测量是带作者和范围的依据，不变成代码业务常量；④开发分发提示、工具、vendor/复制代码只保复现位置，不视作新业务设计。所有未知迁移状态保持未核，不以COMPLETE字样或脚本存在推已生产。

本轮维护原索引五份当前拥有设计的现摘要，增加当前审计报告；原207份历史文档、两份既有交付（含v23）与全部实验代码不改。修改前owner副本和索引快照在本轮私有目录，避免更新设计抹掉历史推导依据。原3654项签名归档仍沿原清单，不为归集再复制3GB，也不启动全量恢复/模型/395。具体本轮摘要检查由`design-reconciliation-receipt.json`记录。

本清单是文档迁移对照，不是新的执行协议。原盘点为95份模块顶层Markdown和3份research；顶层另有8份归集、诊断与交付文档，当前103份的定位见第五节，不把原历史分母改写为103。知识归纳见[实验总设计](experiment-design-consolidated.md)，现行职责见[生产主设计](README.md)。本清单只管理文档归属，不拥有源码／Schema／提示资源／模型配置的变更或调用授权；同期实现按各交付的准确范围判断。

### 对象边界及关系分别约束的增量合入

2026-11-03后继W/V/Z/E四轮的设计覆盖由[关系整理详细设计第11节E01—E20](scoped-relation-refinement.md#11实验结论完整合入及实施归属)拥有，[完整实施计划](../../plans/evidence-ontology-scoped-relations-implementation.md)给出每项消费者和直接反例，[单关联先行计划](../../plans/evidence-ontology-single-legacy-association-implementation.md)只确定执行顺序、不删除其余适用机制。四轮交付、归档代码、实际request/raw/review/失败/预算仍原位保留；不复制最终HTML业务数据成为生产输入。

增量包括身份/组成/普通关联/显示分离、一次事实双向访问、条件与生命周期选材范围、原大位置接受和后继叶隔离、规范JSON值摘要、声明与实际sourceMap对应、连续引文分型、最小关联分项采用、完整卡语义边界、历史3+1、CLI失败及鼠标/键盘分账和紧凑二层性能。已迁能力只守恒，未证实语义保候选；固定业务ID/手写后像/强选父/历史重置等证伪做法明确禁用。文档合入不代表代码已迁，原分母和通过范围不回写。

两轮真实定向修正由[生产细化第14节](scoped-relation-refinement.md#atomic-repair-production-migration)及[原子迁入子计划](../../plans/evidence-ontology-atomic-repair-production-migration.md)拥有。原request/raw/review/失败/预算及3+1+2+2历史保持。问题内陈述、程序寻址、范围取文、一次原子核对与覆盖及错owner隔离，现已在producer-v29有限迁入并正式发布、独立重开。程序从正式v28及四原答前向重建，没有导入实验最终catalog；两边界和旧解释确实进入正式结构。仅修改8个已有Java owner，无新模型、无395派发；[实际交付](../../reviews/evidence-ontology-atomic-repair-production-delivery-20261104.md)记录保护、失败及性能遗留。原实验仍是历史原件，不因迁入改写。

## 一、生产权威与历史边界

生产权威为README、layered-architecture、输入、响应、提示、验收、纠错及reviewed-supplement合同；walkthrough是贯穿例，不作模型答案。下面历史设计中的MUST、待审、不改生产、旧调用上限及旧失败按当时版本解释；后继已接通状态由生产权威和交付更新，不用改写历史正文。原始frozen设计/代码/提示/Schema/原答/日志不移动、不删除、不重写。

## 二、知识家族

| 家族 | 范围 | 总设计知识 | 生产章节 |
|---|---|---|---|
| G01 | 证据冗余、保真审计和初始实测 | K01–K09、K38–K40 | 输入§3/4/6/10、验收§9 |
| G02 | 早期source-first及已退役v4/v5 | K02–K17、K39 | 输入§10、响应§15、提示§10、纠错§6 |
| G03 | 场景边界与来源流程拆分 | K10–K17 | 响应§3/15、提示§10、验收§9 |
| G04 | 事实归属和源码范围身份 | K01/K08/K11/K20/K26/K34/K37 | 输入§9/10、响应§13/15、两层§10 |
| G05 | 具体主体与平铺交付 | K10–K13、K17 | 响应§2/15、提示§10、纠错§6 |
| G06 | 实体/主业务/局部/静态语义分阶段 | K10–K17、K23 | 总流程§3、响应§15、提示§10 |
| G07 | 真实前端用途、固定角色和依赖专读 | K03–K05、K10–K17 | 输入§2/3/10、响应§3–5/15、验收§9 |
| G08 | 材料边界、多主体和逐记录整改 | K08/K11/K26/K28–K39 | 输入§9/10、响应§15、补读合同、验收§9 |
| G09 | 395执行、原始候选图与非致命继续 | K11/K26/K34–K39 | 总流程§3/7、输入§10、两层§11、验收§9 |
| G10 | Schema表示与Provider根因 | K38–K40 | 输入§6/10、响应§10.12/10.13、验收§8/9 |
| G11 | 跨用途与跨组归一 | K18–K23、K26–K27、K33–K34 | 两层§10、纠错§4/6、验收§9 |
| G12 | 业务视角与定向修正 | K18–K30、K33–K34 | 两层§10、补读合同、提示§10、验收§9 |
| G13 | 零模型有据回放 | K20/K26/K28–K29/K33–K34 | 两层§10、纠错§4/6、补读合同 |
| G14 | 归一和问题分层 | K18–K27、K33–K34 | 两层§10、响应§15、验收§9 |
| G15 | 关系解释及五类附属记录核对 | K22–K30、K33–K34 | 两层§10、响应§15、补读合同、验收§9 |
| G16 | 业务量缺口补读及具名采用发布 | K23/K28–K34/K36–K40 | 补读合同、两层§11、提示§10、验收§9 |
| G17 | 稳定记录三次闭环与重复加载 | K28–K34、K36–K40 | 补读合同生产闭环、两层§11、验收§9 |
| G18 | 两层正式迁移交付 | K18–K40 | 两层§5/10/11、总流程§5、补读合同 |
| G19 | 原生材料、有限正式与容量收据 | K01–K09、K35–K40 | 输入§6/10、两层§11、验收§9 |
| G20 | Ontology业务概念研究 | K10/K18/K24–K25 | 两层§10、响应§15、实验总设计§1 |

## 三、逐文档处置

每行都有家族和生产去向；当前生产文件自身也列入盘点，防止把旧规范段落当未迁实验。已有实验只有历史定位变化，原内容不重写。

| 原文档 | 定位／家族 | 知识归集 | 生产去向 |
|---|---|---|---|
| [README.md](README.md) | P：当前生产权威／贯穿例 | 按总设计覆盖矩阵 | 本文件保持生产职责 |
| [acceptance.md](acceptance.md) | P：当前生产权威／贯穿例 | 按总设计覆盖矩阵 | 本文件保持生产职责 |
| [all-evidence-v2-execution-20261020.md](all-evidence-v2-execution-20261020.md) | G09：实测／交付／审计证据，保留当时分母 | K11/K26/K34–K39 | 总流程§3/7、输入§10、两层§11、验收§9 |
| [business-binding-gap-completion-thin-experiment-20261023.md](business-binding-gap-completion-thin-experiment-20261023.md) | G16：历史实验／提案／提示，保留原版本 | K23/K28–K34/K36–K40 | 补读合同、两层§11、提示§10、验收§9 |
| [business-first-three-stage-experiment-20261018.md](business-first-three-stage-experiment-20261018.md) | G06：历史实验／提案／提示，保留原版本 | K10–K17、K23 | 总流程§3、响应§15、提示§10 |
| [business-first-three-stage-prompts-20261018.md](business-first-three-stage-prompts-20261018.md) | G06：历史实验／提案／提示，保留原版本 | K10–K17、K23 | 总流程§3、响应§15、提示§10 |
| [business-first-three-stage-verification-20261018.md](business-first-three-stage-verification-20261018.md) | G06：实测／交付／审计证据，保留当时分母 | K10–K17、K23 | 总流程§3、响应§15、提示§10 |
| [business-ontology-refinement-thin-experiment-design.md](business-ontology-refinement-thin-experiment-design.md) | G14：历史实验／提案／提示，保留原版本 | K18–K27、K33–K34 | 两层§10、响应§15、验收§9 |
| [business-ontology-relation-explanation-thin-experiment-design.md](business-ontology-relation-explanation-thin-experiment-design.md) | G15：历史实验／提案／提示，保留原版本 | K22–K30、K33–K34 | 两层§10、响应§15、补读合同、验收§9 |
| [business-ontology-view-experiment-design.md](business-ontology-view-experiment-design.md) | G12：历史实验／提案／提示，保留原版本 | K18–K30、K33–K34 | 两层§10、补读合同、提示§10、验收§9 |
| [business-ontology-view-targeted-repair-experiment-design.md](business-ontology-view-targeted-repair-experiment-design.md) | G12：历史实验／提案／提示，保留原版本 | K18–K30、K33–K34 | 两层§10、补读合同、提示§10、验收§9 |
| [business-ontology-zero-model-replay-experiment-design.md](business-ontology-zero-model-replay-experiment-design.md) | G13：历史实验／提案／提示，保留原版本 | K20/K26/K28–K29/K33–K34 | 两层§10、纠错§4/6、补读合同 |
| [call-driven-395-execution-report-20261020.md](call-driven-395-execution-report-20261020.md) | G09：实测／交付／审计证据，保留当时分母 | K11/K26/K34–K39 | 总流程§3/7、输入§10、两层§11、验收§9 |
| [candidate-graph-view.md](candidate-graph-view.md) | G09：历史实验／提案／提示，保留原版本 | K11/K26/K34–K39 | 总流程§3/7、输入§10、两层§11、验收§9 |
| [canonical-consolidation-experiment-design.md](canonical-consolidation-experiment-design.md) | G11：历史实验／提案／提示，保留原版本 | K18–K23、K26–K27、K33–K34 | 两层§10、纠错§4/6、验收§9 |
| [canonical-consolidation-proposal.md](canonical-consolidation-proposal.md) | G11：历史实验／提案／提示，保留原版本 | K18–K23、K26–K27、K33–K34 | 两层§10、纠错§4/6、验收§9 |
| [canonical-cross-group-experiment-design.md](canonical-cross-group-experiment-design.md) | G11：历史实验／提案／提示，保留原版本 | K18–K23、K26–K27、K33–K34 | 两层§10、纠错§4/6、验收§9 |
| [context-pruning-analysis-20261016.md](context-pruning-analysis-20261016.md) | G01：历史实验／提案／提示，保留原版本 | K01–K09、K38–K40 | 输入§3/4/6/10、验收§9 |
| [corrections.md](corrections.md) | P：当前生产权威／贯穿例 | 按总设计覆盖矩阵 | 本文件保持生产职责 |
| [dependency-reading-v4-experiment-20261018.md](dependency-reading-v4-experiment-20261018.md) | G07：历史实验／提案／提示，保留原版本 | K03–K05、K10–K17 | 输入§2/3/10、响应§3–5/15、验收§9 |
| [dependency-reading-v4-prompts-20261018.md](dependency-reading-v4-prompts-20261018.md) | G07：历史实验／提案／提示，保留原版本 | K03–K05、K10–K17 | 输入§2/3/10、响应§3–5/15、验收§9 |
| [dependency-reading-v4-verification-20261018.md](dependency-reading-v4-verification-20261018.md) | G07：实测／交付／审计证据，保留当时分母 | K03–K05、K10–K17 | 输入§2/3/10、响应§3–5/15、验收§9 |
| [entity-use-two-stage-experiment-20261018.md](entity-use-two-stage-experiment-20261018.md) | G06：历史实验／提案／提示，保留原版本 | K10–K17、K23 | 总流程§3、响应§15、提示§10 |
| [entity-use-two-stage-prompts-20261018.md](entity-use-two-stage-prompts-20261018.md) | G06：历史实验／提案／提示，保留原版本 | K10–K17、K23 | 总流程§3、响应§15、提示§10 |
| [entity-use-two-stage-verification-20261018.md](entity-use-two-stage-verification-20261018.md) | G06：实测／交付／审计证据，保留当时分母 | K10–K17、K23 | 总流程§3、响应§15、提示§10 |
| [evidence-ownership-corrective-design.md](evidence-ownership-corrective-design.md) | G08：历史实验／提案／提示，保留原版本 | K08/K11/K26/K28–K39 | 输入§9/10、响应§15、补读合同、验收§9 |
| [evidence-ownership-thin-experiment-20261020.md](evidence-ownership-thin-experiment-20261020.md) | G08：历史实验／提案／提示，保留原版本 | K08/K11/K26/K28–K39 | 输入§9/10、响应§15、补读合同、验收§9 |
| [evidence-ownership-thin-v2-experiment-20261020.md](evidence-ownership-thin-v2-experiment-20261020.md) | G08：历史实验／提案／提示，保留原版本 | K08/K11/K26/K28–K39 | 输入§9/10、响应§15、补读合同、验收§9 |
| [experiment-fidelity-audit-20261016.md](experiment-fidelity-audit-20261016.md) | G01：实测／交付／审计证据，保留当时分母 | K01–K09、K38–K40 | 输入§3/4/6/10、验收§9 |
| [five-entry-two-pair-closeout.md](five-entry-two-pair-closeout.md) | G19：实测／交付／审计证据，保留当时分母 | K01–K09、K35–K40 | 输入§6/10、两层§11、验收§9 |
| [formal-implementation-verification-20261019.md](formal-implementation-verification-20261019.md) | G19：实测／交付／审计证据，保留当时分母 | K01–K09、K35–K40 | 输入§6/10、两层§11、验收§9 |
| [frontend-use-joint-verification-v2-20261018.md](frontend-use-joint-verification-v2-20261018.md) | G07：实测／交付／审计证据，保留当时分母 | K03–K05、K10–K17 | 输入§2/3/10、响应§3–5/15、验收§9 |
| [frontend-use-joint-verification-v2-prompts-20261018.md](frontend-use-joint-verification-v2-prompts-20261018.md) | G07：实测／交付／审计证据，保留当时分母 | K03–K05、K10–K17 | 输入§2/3/10、响应§3–5/15、验收§9 |
| [frontend-use-role-bound-v3-experiment-20261018.md](frontend-use-role-bound-v3-experiment-20261018.md) | G07：历史实验／提案／提示，保留原版本 | K03–K05、K10–K17 | 输入§2/3/10、响应§3–5/15、验收§9 |
| [frontend-use-role-bound-v3-prompts-20261018.md](frontend-use-role-bound-v3-prompts-20261018.md) | G07：历史实验／提案／提示，保留原版本 | K03–K05、K10–K17 | 输入§2/3/10、响应§3–5/15、验收§9 |
| [frontend-use-role-bound-v3-verification-20261018.md](frontend-use-role-bound-v3-verification-20261018.md) | G07：实测／交付／审计证据，保留当时分母 | K03–K05、K10–K17 | 输入§2/3/10、响应§3–5/15、验收§9 |
| [frontend-use-two-round-experiment-20261018.md](frontend-use-two-round-experiment-20261018.md) | G07：历史实验／提案／提示，保留原版本 | K03–K05、K10–K17 | 输入§2/3/10、响应§3–5/15、验收§9 |
| [frontend-use-two-round-prompts-20261018.md](frontend-use-two-round-prompts-20261018.md) | G07：历史实验／提案／提示，保留原版本 | K03–K05、K10–K17 | 输入§2/3/10、响应§3–5/15、验收§9 |
| [frontend-use-two-round-verification-20261018.md](frontend-use-two-round-verification-20261018.md) | G07：实测／交付／审计证据，保留当时分母 | K03–K05、K10–K17 | 输入§2/3/10、响应§3–5/15、验收§9 |
| [layered-architecture.md](layered-architecture.md) | P：当前生产权威／贯穿例 | 按总设计覆盖矩阵 | 本文件保持生产职责 |
| [local-first-three-stage-experiment-20261018.md](local-first-three-stage-experiment-20261018.md) | G06：历史实验／提案／提示，保留原版本 | K10–K17、K23 | 总流程§3、响应§15、提示§10 |
| [local-first-three-stage-prompts-20261018.md](local-first-three-stage-prompts-20261018.md) | G06：历史实验／提案／提示，保留原版本 | K10–K17、K23 | 总流程§3、响应§15、提示§10 |
| [local-first-three-stage-verification-20261018.md](local-first-three-stage-verification-20261018.md) | G06：实测／交付／审计证据，保留当时分母 | K10–K17、K23 | 总流程§3、响应§15、提示§10 |
| [local-subject-flat-delivery-experiment-20261017.md](local-subject-flat-delivery-experiment-20261017.md) | G05：实测／交付／审计证据，保留当时分母 | K10–K13、K17 | 响应§2/15、提示§10、纠错§6 |
| [local-subject-flat-prompts-20261017.md](local-subject-flat-prompts-20261017.md) | G05：历史实验／提案／提示，保留原版本 | K10–K13、K17 | 响应§2/15、提示§10、纠错§6 |
| [local-subject-flat-verification-20261017.md](local-subject-flat-verification-20261017.md) | G05：实测／交付／审计证据，保留当时分母 | K10–K13、K17 | 响应§2/15、提示§10、纠错§6 |
| [local-subject-ontology-experiment-20261017.md](local-subject-ontology-experiment-20261017.md) | G05：历史实验／提案／提示，保留原版本 | K10–K13、K17 | 响应§2/15、提示§10、纠错§6 |
| [local-subject-prompts-20261017.md](local-subject-prompts-20261017.md) | G05：历史实验／提案／提示，保留原版本 | K10–K13、K17 | 响应§2/15、提示§10、纠错§6 |
| [local-subject-thin-verification-20261017.md](local-subject-thin-verification-20261017.md) | G05：实测／交付／审计证据，保留当时分母 | K10–K13、K17 | 响应§2/15、提示§10、纠错§6 |
| [local93-error-audit-20261020.md](local93-error-audit-20261020.md) | G08：实测／交付／审计证据，保留当时分母 | K08/K11/K26/K28–K39 | 输入§9/10、响应§15、补读合同、验收§9 |
| [native-material-verification.md](native-material-verification.md) | G19：实测／交付／审计证据，保留当时分母 | K01–K09、K35–K40 | 输入§6/10、两层§11、验收§9 |
| [nonfatal-reading-continuation.md](nonfatal-reading-continuation.md) | G09：历史实验／提案／提示，保留原版本 | K11/K26/K34–K39 | 总流程§3/7、输入§10、两层§11、验收§9 |
| [palantir-ontology-reference-20261021.md](palantir-ontology-reference-20261021.md) | G20：已存定义研究，不冒充生产十分类 | K10/K18/K24–K25 | 两层§10、响应§15、实验总设计§1 |
| [procurement-failure-diagnosis-20261016.md](procurement-failure-diagnosis-20261016.md) | G01：历史实验／提案／提示，保留原版本 | K01–K09、K38–K40 | 输入§3/4/6/10、验收§9 |
| [prompts.md](prompts.md) | P：当前生产权威／贯穿例 | 按总设计覆盖矩阵 | 本文件保持生产职责 |
| [provider-schema-diagnosis-20261019.md](provider-schema-diagnosis-20261019.md) | G10：历史实验／提案／提示，保留原版本 | K38–K40 | 输入§6/10、响应§10.12/10.13、验收§8/9 |
| [record-correction-loop-delivery-20261024.md](record-correction-loop-delivery-20261024.md) | G17：实测／交付／审计证据，保留当时分母 | K28–K34、K36–K40 | 补读合同生产闭环、两层§11、验收§9 |
| [record-correction-loop-experiment.md](record-correction-loop-experiment.md) | G17：历史实验／提案／提示，保留原版本 | K28–K34、K36–K40 | 补读合同生产闭环、两层§11、验收§9 |
| [reviewed-supplement-contract.md](reviewed-supplement-contract.md) | P：当前生产权威／贯穿例 | 按总设计覆盖矩阵 | 本文件保持生产职责 |
| [reviewed-supplement-formal-delivery-20261023.md](reviewed-supplement-formal-delivery-20261023.md) | G16：实测／交付／审计证据，保留当时分母 | K23/K28–K34/K36–K40 | 补读合同、两层§11、提示§10、验收§9 |
| [scene-bound-ontology-experiment-20261017.md](scene-bound-ontology-experiment-20261017.md) | G03：历史实验／提案／提示，保留原版本 | K10–K17 | 响应§3/15、提示§10、验收§9 |
| [scene-bound-prompts-20261017.md](scene-bound-prompts-20261017.md) | G03：历史实验／提案／提示，保留原版本 | K10–K17 | 响应§3/15、提示§10、验收§9 |
| [scene-bound-replay-verification-20261017.md](scene-bound-replay-verification-20261017.md) | G03：实测／交付／审计证据，保留当时分母 | K10–K17 | 响应§3/15、提示§10、验收§9 |
| [scene-bound-stage-contract-20261017.md](scene-bound-stage-contract-20261017.md) | G03：历史实验／提案／提示，保留原版本 | K10–K17 | 响应§3/15、提示§10、验收§9 |
| [scene-bound-verification-20261017.md](scene-bound-verification-20261017.md) | G03：实测／交付／审计证据，保留当时分母 | K10–K17 | 响应§3/15、提示§10、验收§9 |
| [schema-size-and-contract-audit-20261019.md](schema-size-and-contract-audit-20261019.md) | G10：实测／交付／审计证据，保留当时分母 | K38–K40 | 输入§6/10、响应§10.12/10.13、验收§8/9 |
| [source-distinction-flow-experiment-20261017.md](source-distinction-flow-experiment-20261017.md) | G03：历史实验／提案／提示，保留原版本 | K10–K17 | 响应§3/15、提示§10、验收§9 |
| [source-distinction-flow-verification-20261017.md](source-distinction-flow-verification-20261017.md) | G03：实测／交付／审计证据，保留当时分母 | K10–K17 | 响应§3/15、提示§10、验收§9 |
| [source-first-generalization-root-cause-20261017.md](source-first-generalization-root-cause-20261017.md) | G02：历史实验／提案／提示，保留原版本 | K02–K17、K39 | 输入§10、响应§15、提示§10、纠错§6 |
| [source-first-index-projection-correction.md](source-first-index-projection-correction.md) | G02：历史实验／提案／提示，保留原版本 | K02–K17、K39 | 输入§10、响应§15、提示§10、纠错§6 |
| [source-first-input-contract.md](source-first-input-contract.md) | P：当前生产权威／贯穿例 | 按总设计覆盖矩阵 | 本文件保持生产职责 |
| [source-first-native-capacity-addendum.md](source-first-native-capacity-addendum.md) | G19：历史实验／提案／提示，保留原版本 | K01–K09、K35–K40 | 输入§6/10、两层§11、验收§9 |
| [source-first-probe-20261016.md](source-first-probe-20261016.md) | G01：历史实验／提案／提示，保留原版本 | K01–K09、K38–K40 | 输入§3/4/6/10、验收§9 |
| [source-first-response-contract.md](source-first-response-contract.md) | P：当前生产权威／贯穿例 | 按总设计覆盖矩阵 | 本文件保持生产职责 |
| [source-first-response-v4-corrective-addendum.md](source-first-response-v4-corrective-addendum.md) | G02：历史实验／提案／提示，保留原版本 | K02–K17、K39 | 输入§10、响应§15、提示§10、纠错§6 |
| [source-first-response-v4-design.md](source-first-response-v4-design.md) | G02：历史实验／提案／提示，保留原版本 | K02–K17、K39 | 输入§10、响应§15、提示§10、纠错§6 |
| [source-first-response-v5-corrective-addendum.md](source-first-response-v5-corrective-addendum.md) | G02：历史实验／提案／提示，保留原版本 | K02–K17、K39 | 输入§10、响应§15、提示§10、纠错§6 |
| [source-first-response-v5-design.md](source-first-response-v5-design.md) | G02：历史实验／提案／提示，保留原版本 | K02–K17、K39 | 输入§10、响应§15、提示§10、纠错§6 |
| [source-first-response-v5-review-proposal.md](source-first-response-v5-review-proposal.md) | G02：历史实验／提案／提示，保留原版本 | K02–K17、K39 | 输入§10、响应§15、提示§10、纠错§6 |
| [source-first-supplement.md](source-first-supplement.md) | G02：历史实验／提案／提示，保留原版本 | K02–K17、K39 | 输入§10、响应§15、提示§10、纠错§6 |
| [source-first-verification-20261017.md](source-first-verification-20261017.md) | G02：实测／交付／审计证据，保留当时分母 | K02–K17、K39 | 输入§10、响应§15、提示§10、纠错§6 |
| [source-owned-facts-baseline-20261017.md](source-owned-facts-baseline-20261017.md) | G04：历史实验／提案／提示，保留原版本 | K01/K08/K11/K20/K26/K34/K37 | 输入§9/10、响应§13/15、两层§10 |
| [source-owned-facts-experiment-20261017.md](source-owned-facts-experiment-20261017.md) | G04：历史实验／提案／提示，保留原版本 | K01/K08/K11/K20/K26/K34/K37 | 输入§9/10、响应§13/15、两层§10 |
| [source-owned-facts-prompts-20261017.md](source-owned-facts-prompts-20261017.md) | G04：历史实验／提案／提示，保留原版本 | K01/K08/K11/K20/K26/K34/K37 | 输入§9/10、响应§13/15、两层§10 |
| [source-owned-facts-verification-20261017.md](source-owned-facts-verification-20261017.md) | G04：实测／交付／审计证据，保留当时分母 | K01/K08/K11/K20/K26/K34/K37 | 输入§9/10、响应§13/15、两层§10 |
| [source-scope-identity-experiment-20261017.md](source-scope-identity-experiment-20261017.md) | G04：历史实验／提案／提示，保留原版本 | K01/K08/K11/K20/K26/K34/K37 | 输入§9/10、响应§13/15、两层§10 |
| [source-scope-identity-prompts-20261017.md](source-scope-identity-prompts-20261017.md) | G04：历史实验／提案／提示，保留原版本 | K01/K08/K11/K20/K26/K34/K37 | 输入§9/10、响应§13/15、两层§10 |
| [source-scope-identity-verification-20261017.md](source-scope-identity-verification-20261017.md) | G04：实测／交付／审计证据，保留当时分母 | K01/K08/K11/K20/K26/K34/K37 | 输入§9/10、响应§13/15、两层§10 |
| [static-semantics-prompts-20261018.md](static-semantics-prompts-20261018.md) | G06：历史实验／提案／提示，保留原版本 | K10–K17、K23 | 总流程§3、响应§15、提示§10 |
| [static-semantics-revision-20261018.md](static-semantics-revision-20261018.md) | G06：历史实验／提案／提示，保留原版本 | K10–K17、K23 | 总流程§3、响应§15、提示§10 |
| [static-semantics-thin-experiment-20261018.md](static-semantics-thin-experiment-20261018.md) | G06：历史实验／提案／提示，保留原版本 | K10–K17、K23 | 总流程§3、响应§15、提示§10 |
| [static-semantics-thin-verification-20261018.md](static-semantics-thin-verification-20261018.md) | G06：实测／交付／审计证据，保留当时分母 | K10–K17、K23 | 总流程§3、响应§15、提示§10 |
| [two-layer-formal-delivery-20261023.md](two-layer-formal-delivery-20261023.md) | G18：实测／交付／审计证据，保留当时分母 | K18–K40 | 两层§5/10/11、总流程§5、补读合同 |
| [verification-20261016.md](verification-20261016.md) | G01：实测／交付／审计证据，保留当时分母 | K01–K09、K38–K40 | 输入§3/4/6/10、验收§9 |
| [walkthrough.md](walkthrough.md) | P：当前生产权威／贯穿例 | 按总设计覆盖矩阵 | 本文件保持生产职责 |
| [research/evidence-redundancy-20261016.md](research/evidence-redundancy-20261016.md) | G01：历史实验／提案／提示，保留原版本 | K01–K09、K38–K40 | 输入§3/4/6/10、验收§9 |
| [research/existing-pruning-tools-20261016.md](research/existing-pruning-tools-20261016.md) | G01：历史实验／提案／提示，保留原版本 | K01–K09、K38–K40 | 输入§3/4/6/10、验收§9 |
| [research/jdt-pruning-20261016.md](research/jdt-pruning-20261016.md) | G01：历史实验／提案／提示，保留原版本 | K01–K09、K38–K40 | 输入§3/4/6/10、验收§9 |

## 四、其它保留来源

- [归并前历史快照](../../history/evidence-ontology-before-use-first-20261018/README.md)与其manifest保留25份原字节。旧入口和被替代的v4/v5要求只作证伪/来源证据，不重新成为活跃合同。
- 模块experiments下设计/源码/提示冻结副本及workspace中的请求/raw/outcome/测量，由上述各家族设计的原链接继续定位；它们是原始证据，不再批量复制进生产设计。
- 仓库根ontology-luna-experiment与v3—v11等早期实验，由验收合同和原验证文档引用；根目录/桌面的旧两步HTML是历史讲解材料，不作为现行L/R/C/B或两大层调用上限。
- framework/source-first-remediation/use-first/two-layer/supplement/record-loop六份原实施计划保留各自执行、版本和验收范围，不承担当前活跃字段合同。本次合并的文档计划另见[归集计划](../../plans/evidence-ontology-experiment-knowledge-consolidation.md)。
- 原25项、EXP-01—29、CG-01—15及EO-F等Backlog编号继续由[Backlog](../../supplements/evidence-to-ontology-improvement-backlog.md)和两层设计§6拥有；本次未关闭、重排或合计这些条目。

## 五、后继实测的合入（不改原95份＋3研究清单的历史分母）

| 后继文档 | 合入内容 | 生产owner |
|---|---|---|
| [A—E正式交付](production-thin-remediation-delivery-20261024.md) | policy-v2对象子锁、同次已核基线传递、公开来源及准确有限验收 | 补读合同；两层§11.2；验收§9；实验K41 |
| [内存加载诊断](memory-loading-diagnosis-20261024.md) | 程序侧实际材料规模、所有权、逐行校验与未实施边界 | 输入§10.5；两层§11.4；实验K42–K44 |
| [M1—M4正式交付](memory-thin-implementation-delivery-20261024.md) | 27项检查、实际失败与修复、全内容守恒及整体性能未达目标 | 两层§11.4–11.5；验收§10；纠错§7；实验K43–K45 |
| [Codec正式交付](codec-thin-implementation-delivery-20261025.md) | 30项有限检查、匹配基线提速及峰值RSS未改善，P2未实施 | 共享canonical合同§1.1；两层§11.6；验收§11；实验§6.2 |
| [薄方法清理交付](obsolete-code-cleanup-delivery-20261025.md) | 五个便捷入口删除及真实消费者／历史摘要保留；不承担性能修复 | 当前README及原清理计划；不新增生产协议 |
| [实验总设计](experiment-design-consolidated.md) | 全家族机制、成功与证伪结论归集 | 知识总入口，具体规范仍由对应生产owner拥有 |
| [本迁移清单](experiment-document-migration-map.md) | 原95份、3研究及后继8份定位 | 文档索引，不拥有执行或业务语义合同 |
| [读取核验薄整改交付](read-verification-thin-delivery-20261025.md) | P1／P2真实路径、36项检查、控制组未命中教训及局部收益／全局余项 | 输入§10.6；两层§11.7；验收§12；实验§6.3 |

活跃规范已合入上述owner；诊断／交付仍拥有实测值与原件路径，不能删除或改成成功样本。后继清理只按[实际调用与位置计划](../../plans/evidence-ontology-obsolete-code-cleanup.md)执行；历史提示、原答、冻结版本和失败均不属于待删代码。


## 未迁实验的结论、效果与原件保全

当前拥有设计的事实订正另见[父计划剩余详细设计](production-closeout-design.md)和[执行checklist](../../plans/evidence-ontology-current-thin-production-implementation.md#剩余五步执行checklist)。v25具名单条真实CLI已完成，旧材料门的“尚无第三轮/尚未贯通”只作历史；正式构建仍有tmp覆盖依赖。此次仅维护当前设计拥有者并保留编辑前副本，207份历史文档和全部实验请求/原答/失败不改。新的构建/减噪/摘要设计不能登记为已迁代码或业务已审，缺决定的效果/显示组仍DEFER。

**保全要求**：所有尚未完整迁入生产的实验，其设计、实际输入、提示/Schema、模型原答、失败、采用/拒绝决定、最终结果、效果和局限继续保留原位。已迁入的也不因此删除。整理设计文档只能订正当前导航/成熟度，不能清掉失败或把原答覆写成后继正确答案。HTML只是效果见证，不能替代可重算的材料和决定。

本次只做设计留存核对，未重新执行实验。`.workspace/ontology-quantity-role-refinement-design-20261101/baseline.json`登记159份既有实验相关/交付文档的编辑前摘要、64个既有ontology工作目录、17份关键原件及当前生产文件；同目录`retained-experiments-index.json`进一步覆盖全部本体模块Markdown及本体计划/审计/交付，共212份文档，分列207份保留原文档和5份本次当前设计拥有者。未复核迁移状态保持未核，不能一律称待实施或已实施。目录登记不冒充其中全部文件本轮已逐一重哈希；原3,654项已签归档清单和上轮全SHA回执原位保留，不为索引复制3GB或全量恢复历史。

### 每项结论必须留下什么

| 项目 | 必须保留的内容 |
| --- | --- |
| 机制与问题 | 为什么改、处理什么、原来何处失败；核心输入和实际消费者 |
| 可复现输入 | 准确run/来源、原答与指针、原提示/Schema/模型配置；脚本/代码版本和相应核验摘要 |
| 实际结论/效果 | 真正执行的步骤与样本、修改前后及保留内容、调用/时间/内存；未测的写未测，证伪结果同样保留 |
| 生产成熟度 | 仅设计、实验有限通过、有限接入、正式链路验证或已证伪分别登记；迁入设计不等于已迁代码 |
| 后续实施依据 | 所属生产设计、已迁/未迁接点、真实验证回执、仍缺什么；不能只留最终HTML |
| 采用来源 | 模型原答、程序处理和源码审阅分别记作者/出处；旧提案未采用不能升级为当前结果 |

尚未核清迁移状态的文档先登记“迁移状态未复核、原件保留”，不按文件日期、COMPLETE字样或最新HTML推断已经落生产。保全索引不是新的业务状态协议或另一套归档系统。

### 本轮需要继续携带的关键结论

| 机制/原件入口 | 已观察效果与边界 | 当前生产状态、后续接点 |
| --- | --- | --- |
| [目录零模型实验](experiments/zero-model-catalog-remediation-thin-design-20261028.md)及原目录changes/verification | 样本54组68属性显示副本折叠、605属性/146维度、23增量保持；不同状态或未审同名副本没有强合 | 有限接入按既有交付；不能据此认为跨组/所有重复均已解决。Derivation/Importer现有精确回放保留 |
| [跨组归一实验](canonical-cross-group-experiment-design.md)及对应原请求/原答 | 有跨组对应候选及独立不同概念；原材料和冲突保留。不把样本判同推为所有类型同一 | 全局SAME未开放；后续必须核新回答的准确重绑/冲突闭包，不能按名称合并 |
| [量说明与角色新设计](business-view-derivation.md#量与指标说明关系角色整理待实施薄设计)；原build-b-d605原答及已签facet | 原答已分数量/金额，后继共同说明混入单卡；当前4投影/7图角色整理已正式验证 | **有限迁入**。[交付](../../reviews/evidence-ontology-quantity-role-refinement-delivery-20261101.md)；Importer定向依据、SemanticCompletion逐字段投影、Renderer一致消费，原冲突及全局判同保持 |
| [跨来源范围、计量与生效条件](business-view-derivation.md#剩余三项跨来源判同计量可比性与业务生效条件待实施薄设计)；既有表示/范围决定、四量原答、已审卡和冻结见证 | 已有合法表示对应可复用，查询范围不等于类型全等；没有真实统一计量正例；空VERIFIED动作不能补出库存写入 | **有限迁入**。[交付](../../reviews/evidence-ontology-identity-unit-effect-delivery-20261101.md)保存3类型/范围、4计量边界、7局部效果面向；120直接/193守恒/500点击及正式重开。未审全局等价、单位币种、完整算法/写入撤销与原冲突继续保留 |
| [三对限定采用交付](../../reviews/evidence-ontology-scoped-read-write-adoption-delivery-20261101.md)及[七图保真交付](../../reviews/evidence-ontology-scoped-graph-edge-preservation-delivery-20261101.md) | 三对读写采用成立；四修复/原件保持；v21恢复两仓角色及计算输入，93直接/338交互有限通过 | 已有限生产验证；不得回退。后续角色组织已有有限交付，原字段/条件不丢；未审或外部状态不同的成员仍不能全局合并 |
| [补读纠正合同](reviewed-supplement-contract.md)及原真实PATCH/原答/三次账本 | 具名局部纠正与正确兄弟保护有真实采用例；失败、未采用答案和稳定三次计数继续保留 | 有限能力保持；完整量口径、全算法、未知单位或所有语义不能借此宣布自动正确 |
| [性能交付](memory-thin-implementation-delivery-20261024.md)及后继正式计量 | 所有权/逐行核验等有限收益与整体未达性能目标都保留；不同路径数据不能混用 | 性能仍开放；本轮不实现、不以新小图声称GB级下降 |

完整早期家族/逐文档清单继续由本文件原表拥有；新增私有索引只补准确文件保全和本轮机制定位，不替代那些原设计。后续生产修改必须从“原件＋本项结论＋当前生产设计”开始，记录真正迁入范围；未实现或未验收的效果不能被一句“已归集”消除。

对象边界W／单次组成V／库存零模型Z／一次补读E的后继有限迁入由[scoped-relation设计](scoped-relation-refinement.md)和[正式交付及E01—E20表](../../reviews/evidence-ontology-scoped-relations-production-delivery-20261103.md)拥有。旧合法普通关联已采用，补读分项与3+1历史按原版本认证、保存，CLI发布/新JVM/实际HTML通过；新组成、完整关系卡未审部分仍候选。47不同直接检查、新模型启动0，原件不删。此行不把历史实验全部语义或未来真实新合同阅读标为已验。

本轮量/角色有限迁入的结果、效果及限制追加到保全索引；212份既有文档与64个原目录不删除，原索引快照另存交付目录，当前拥有文档摘要按现状更新。历史207份原件内容保持；新正式交付单独登记，不把当前拥有文档的维护当作重写实验原答。
