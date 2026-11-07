# Progress: 程序原文证据与静态／运行未知分离实验

- Status: COMPLETED_BOUNDED_EXPERIMENT_WITH_ACCEPTANCE_FAILURE
- Agent role: root设计／调试／审阅；Luna/xhigh测试；Terra/xhigh薄实现
- Started: 2026-10-17
- Scope: 现有模块输出上的私有薄实验；完整E116、E114及合法双首轮联合；不改正式模块，不执行客户构建或JDT。
- Owning plan: docs/plans/evidence-ontology-source-first-remediation.md；本次增量设计docs/modules/evidence-ontology/source-owned-facts-experiment-20261017.md。
- Approved inputs: 用户批准上轮所述实质整改、完整真实证据、必要提示词／合同修改，沿用gpt-5.6-luna/low。旧失败原答只读；不注入HTML答案。
- Current branch/worktree: codex/technical-analysis-cli-vue-deps；既有大量修改保留。

## Current state

有界实验全部终态：E116与E114两个完整Luna/low任务已返回（138.697／82.345秒），分别31／13合同错误；合法双首轮缺失，联合明确阻断且未调用。三个采购ENTITY有独立定义，正式关系及量／指标未通过。采购40项人工语义2通过、15部分、18失败、5未建立，均未准入；财务统计30项不在范围。正式R6／R8未启动，不新增关闭backlog。

## Verification

19/19直接测试通过（30.590秒）；全339原字段与源码、Schema恢复、传输往返和29来源caller一致。正式Java presenter实测最大E116 0.831882MB，E114 0.488443MB；本次未压缩源码。新原答、Schema、请求及适配器指纹均保持，两个失败原答保存重开复现同一诊断。70语义／13合同／30历史逐项状态见实验acceptance-final.json；不冒充全历史回归重跑。

## Decisions

- 冻结新profile，原答不改；程序派生旧校验视图单独保存，不冒充模型响应。
- 不重建parser／数据流／调度／存储框架；复用现有scope、sourceMap、源码和旧校验。
- 完整单包与合法pair最多3个新业务任务，各一次；不自动修补后重试。
- 所有body、用途、阅读项保持；新增源证据目录单独计量，不能宣称压缩收益。
- 两个单包均运行；任一非法，联合记录阻断；结构、候选具体性和语义正确分别报告。

## Continuation boundary

本次实验执行与报告完成，完整本体语义验收失败；不自动追加修复模型调用，不将无效首轮送pair。后续设计须先解决具体定义向关系／量传播及机械跨表引用装配负担，再按新版本冻结完整请求验证。本次不能外推全量正确或宣称正式迁移完成。

## Plan closeout destinations

- Durable decisions: docs/modules/evidence-ontology/source-owned-facts-experiment-20261017.md
- Remaining issues: docs/supplements/evidence-to-ontology-improvement-backlog.md
- Verification/output: .workspace/source-owned-facts-20261017/及docs/modules/evidence-ontology/source-owned-facts-verification-20261017.md。
