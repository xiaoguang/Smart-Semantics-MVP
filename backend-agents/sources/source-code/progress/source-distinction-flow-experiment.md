# Progress: 来源区别保留的完整薄实验

- Status: COMPLETE_WITH_REJECTED_RESULTS
- Agent role: root设计／调试／审阅；Luna/xhigh测试；Terra/xhigh薄实现
- Started: 2026-10-17
- Scope: source-code模块文档及新增私有实验；不改正式生产模块、不重跑JDT、不执行客户代码。
- Owning plan: docs/plans/evidence-ontology-source-first-remediation.md；本次范围见 docs/modules/evidence-ontology/source-distinction-flow-experiment-20261017.md。
- Approved inputs: response-v5/r7-index-v1-prepared-01中冻结E116、E114及全339离线投影；旧结果只读。
- Current branch/worktree: codex/technical-analysis-cli-vue-deps；大量既有修改保留，不reset/clean/commit/push。

## Completed

- 核对339份现有请求均已计量；E116包含14主表单／54阅读项，不能截取采购片段冒充完整接口包。
- 核对SOURCE_SELECTION共享组件／上下文目录但调用现场不同，须按fromUseRef与调用位置区分。
- 当前用户授权完整薄实验、调整必要提示词，业务模型明确改为gpt-5.6-luna/low；授权持续工作，同时要求控制复杂度。

## Current state

本次6步均有终态，业务未通过。17／17直接测试；全339原字段／正文及Schema基线保真，29来源现场精确对应。Luna/low E116 42.763秒／0.787881 MB返回，三个采购文字候选分开但facts为空、98错误；E114 29.407秒／0.456198 MB返回，44项未决且scope索引错误。真实联合前置阻断，业务派发2、返回2、合法0、准入0、自动修复0。本次没有压缩源码。完整70／13／30状态见acceptance-final.json；报告已同步，R3／R6及全量义务未通过。

## Changed files

- 本进度、薄实验设计及backlog待办；后续私有目录 .workspace/source-distinction-flow-20261017/。

## Verification

已有只读核对；11项直接测试RED，真实业务调用0。根在实现前核对中性夹具，确认“错误来源”原用例实际上指向同一实体的别名（两种引用v5均合法且canonical target相同），不能据此要求误拒；另有actual/formal方向、JS片段语言和未决依赖夹具错误。原件／锁／diff／审阅证据保留于authored-tests-before-fixture-review、fixture-preimplementation-audit.json、fixture-correction.diff。有限纠正只恢复真实方向、独立错误对象、未知依赖及语言标签，断言目的不放宽；修正后仍11项RED。Terra不得修改测试。预计剩余：实现20—40分钟，离线10—20分钟，业务15—30分钟，验收10—20分钟。

## Decisions

- 复用既有v5十类合同和检查，新增最薄的来源区别输入／映射约束；不创建通用解析、业务分类、调度或恢复框架。
- 完整请求由同一个正式Java presenter序列化；最终请求、Schema、prompt、原答、检查及保存重开分别保留hash。
- 有限样本不能保证全量语义；正式迁移必须复用薄实现或证明请求逐字节、同一原答诊断与投影等价。
- 不自动修补原答、不自动追加模型调用、不扩大到R8。

## Blockers

无。模型登录／启动能力须在真实派发前核对；失败保留准确分类。

## Exact next action

本次有限实验无待执行任务。原整改后续先审阅本次真实失败：静态业务类型被误当运行实例，增加导航仍未解除整包一次完整输出依赖。不能将本实验计为正式R6迁移成功，不能自动扩样／修复／R8。精简待办仍开放。交付见docs/modules/evidence-ontology/source-distinction-flow-verification-20261017.md。

## Resume checks

检查git status；读取本文件与设计；核对旧冻结文件hash，确认无重复业务派发。

## Plan closeout destinations

- Durable decisions: docs/modules/evidence-ontology/source-distinction-flow-experiment-20261017.md
- Remaining issues: docs/supplements/evidence-to-ontology-improvement-backlog.md
- Verification and output references: 新私有实验目录中的最终报告与设计验收节。
