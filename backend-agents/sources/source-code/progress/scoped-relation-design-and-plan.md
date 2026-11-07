# Progress: 按关系约束的详细设计与实施验证计划

- Status: COMPLETE_DOCUMENTATION_ONLY
- Started: 2026-11-03
- Scope: 文档设计与计划；不修改生产/测试/提示/Schema，不启动模型或395任务，不发布业务结果。
- Owning design: docs/modules/evidence-ontology/business-view-derivation.md
- Parent plan: docs/plans/evidence-ontology-current-thin-production-implementation.md
- Inputs: 用户确认的“关系分别约束，不强制全局唯一父”、官方研究、实际代码及已存原答/审阅/来源。

## Current state

通用详细设计与六步实施验证子计划完成，已挂入生产设计9.6.5和原父计划。原9.6.4/实验回执保持，当前生产仍v27；新版本只是设计预留。生产源码和docs精确版本串预核未见其他plan-v20/config-v33占用，实施首门还须重查。

## Decisions

- Ruling: 本轮不新增任何模型，包括开发/审阅子代理；使用writing-plans自检，不能称独立模型审查。
- Ruling: 新设计不数组化contentParent，不升级既有PART_OF为UML排他组合，不构建时间推理器或全局存储框架。
- Ruling: 新接受状态必须认证作者、原答、前像及范围；不将人工选中的实验问题位置写成程序规则，不因零模型预算就伪造新接受决定。

## Exact next action

交付两份文档供审阅；不启动实施。原raw/来源与当前3+1历史保持，不增加模型调用、不运行395或生产测试。

## Completed and outputs

- docs/modules/evidence-ontology/scoped-relation-refinement.md：阅读输入输出、三段提示、分级校验、分项采用、私有/公开版本、七个生产owner、保存/重开/多出口和性能边界。
- docs/plans/evidence-ontology-scoped-relations-implementation.md：六步未执行清单、真实正例/来源门、精确落点、直接反例/测试、正式零模型贯通、工时与交付。
- 同步生产主设计9.6.5、原父计划、实验14.4、采用评估及Backlog导航；不覆盖既有完成/DEFER或把实验作为生产已通过。

## Self-review

- 覆盖身份/关联/组成/排他/显示；contentParent保持；类型和实例约束不混用，不实现时间推理。
- 本次正式mode仅ADOPT_SAVED_READINGS/空tasks；新请求只scripted工程验证，不新增真实调用、不将历史响应改形状冒充新答。
- 既有接受和后继叶隔离共同消费；SOURCE_CHECKED不自动ACCEPTED；合法关联正例和候选保留均有测试。
- 新采用关系在统一正式item索引可查，不能只存在HTML；不增加未批准SVG边，原67图及正确明细保持。
- 验收区分同JVM测试、小夹具、真实新JVM及业务语义；三份历史绑定outer类/旧资源不改。
- 不新增开发/审阅代理，纯文档自检；未称独立模型审查。

## Verification

git diff --check通过；新两文档6个本地链接、1个锚点、围栏、7个生产owner路径核验通过；全部计划执行框未勾选。1264生产源码/测试/构建/资源文件摘要保持。没有编译、测试、Provider或正式发布。
