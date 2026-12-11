# 技术分析：前端、后端、持久化独立采集，按入口组装

当前三操作链的默认产品为阅读包。技术配置 v3 加显式 `--product entry-evidence-v2` 可按入口正式发布并重开 JSON。固定源码旧三操作已有材料，调用准确性仍有缺口。下文独立前端与后端采集、组装时再匹配是已确认的四操作设计目标。

更换同技术栈系统时，应先查[技术适用条件与失效边界](../../reviews/framework-applicability-and-failure-boundaries.md)。Maven设置、框架信号、有限前端封装、动态SQL及真实业务范围分别验收；同为Java／Spring／MyBatis／Vue不构成完整覆盖或语义正确承诺。

固定封装名、已解析传递依赖的能力识别及静默漏采已单列为必须修复的程序问题，见[通用薄设计](portability-remediation.md)和[执行验证计划](../../plans/technical-analysis-portability-thin-remediation.md)。新设计复用当前合并技术链，不以四独立操作已完成为前提；只扩有限静态绑定、准确能力报告和程序侧范围解释。有限生产实现和正式接线已经落地，最终定向验收回执由交付报告记录；不把其他语言/动态执行等明确能力边界一并列成待修bug。

该有限生产关闭已通过两个中性项目的真实JDT/Node、官方直接及传递依赖、原生CLI发布、新JVM读取和首轮实际请求交接；旧业务原答/来源/额度保持。具体新修复、16项Java及25项Node检查、实际导出HTML和未关闭边界见[生产验收回执](../../reviews/technical-analysis-portability-production-acceptance.md)。

## 1. 本次只解决什么

源码准备不变。将前端解析从现有 collect-code 拆出，形成四个独立操作；最终按后端 entryId 保存完整机器可读JSON，不再按编号顺序把12个入口混成容量包。修正已确认的错误调用归属、正常外部调用误报、重要前端单元遗漏、SQL排序投影遗漏和过期文档。

技术采集与组装零业务LLM调用，不解释“采购→入库→付款”的业务生命周期；不执行客户应用、JS、动态MyBatis/OGNL或数据库。保存静态关系和完整原文，不承诺所有运行时分支都被静态证明。

## 2. 目标运行关系

```text
R0：prepare-source（已有；固定原文、有效范围、排除）
 ├── R1：collect-frontend
 │       Vue/JS页面、实例、请求和完整源码单元
 │       不需要后端入口、Maven、JDT
 │
 └── R2：collect-code（只负责后端）
         外部Maven输出→实际JDT环境→后端入口→Java调用
              ↓
         R3：analyze-persistence --code-run R2
             Mapper绑定、XML、SQL及限制
              │
 R1 ──────────┴──→ R4：assemble-materials
                       --frontend-run R1 --persistence-run R3
                       请求与后端入口匹配
                       → 每entryId一份JSON＋总目录＋前端覆盖
```

R1–R4是本文运行角色，不是重排现有Step01–08、不是固定真实runId。R1与R2可独立执行；R3只依赖R2；R4同时依赖R1和R3，并沿R3取得准确R2。操作顺序不代表业务步骤。保留唯一 source-analysis 可执行程序，共五项源码/技术操作（已有prepare-source＋本次四项）。

外部Maven仍由用户或获准Agent执行官方build-classpath、effective-pom；Java只读取输出及明确JDK选择，不负责下载、依赖求解、审批或猜配置。独立前端不被Maven缺项阻断。

## 3. 现有工具与我们需要写的最小适配

| 现成能力 | 本轮保留/薄适配 | 明确不造的系统 |
| --- | --- | --- |
| Maven官方导出 | 后端确定性读取classpath、有效POM和目标JDK | 下载器、仓库管理、父POM/BOM求值 |
| JDT LS/Core | 原声明与导航；读取逐调用真实绑定，纠正嵌套错归并区分外部边界 | Java编译器、调用分派器、全文件诊断完成证明 |
| vue-eslint-parser | 既有有限Vue2模式，独立运行及必要源码单元选择 | 通用JS解释器、完整Vue运行时、客户npm脚本 |
| MyBatis安全XML/JSqlParser | 原文/结构/静态SQL；补现有ORDER BY投影 | 动态SQL穷举、OGNL执行、SQL parser |
| 原canonical store/Agent/Skill | 多运行准确引用、每入口JSON、受限变长文件集合 | 第二套证据数据库、后台审批和恢复框架 |

已有工具依据见[工具复用决策](../../supplements/technical-tool-reuse-decision.md)、[前端parser研究](../../supplements/frontend-http-parser-research.md)、[SQL工具研究](../../supplements/mybatis-dynamic-sql-parser-tools-research.md)。JDT新增绑定适配与Lombok验证的具体依据见[JDT模块](../java-code-engines/jdt-engine.md)。复杂支持不足时报告或延期，不以“没找到工具”为由自行重造。

## 4. 设计责任唯一归属

| 文档 | 拥有的合同 |
| --- | --- |
| [运行、配置、版本与Skill](cli-and-runtime.md) | 四命令、运行关系、保存查询、历史兼容与版本 |
| [外部Maven交接](dependency-preparation.md) | 已有编译输入，不因前端拆分重新开发 |
| [Java就绪](java-readiness.md) | 后端来源/JDK/JAR检查、诊断未知政策 |
| [前端采集](frontend-http-discovery.md) | 独立源码→请求/完整单元，不在此匹配后端 |
| [JDT引擎](../java-code-engines/jdt-engine.md) | 逐调用绑定、错误归属修正、外部/未知/失败 |
| [Step04](../../analysis-steps/04-proven-code-facts.md) | XML/SQL及ORDER BY保存 |
| [Step05](../../analysis-steps/05-business-flows.md) | 组装步骤、前后端匹配及消费者 |
| [入口证据合同](entry-evidence.md) | 每entry JSON内容、路径、目录、范围和存储约束 |
| [修改/撤换清单](../../plans/technical-analysis-cli-and-vue-cleanup-design.md) | 当前代码到目标的差异、先后依赖、退出条件 |
| [真实例子与目标走读](../../supplements/vue-to-sql-walkthrough.md) | 历史已生成数据与目标输出逐步对照 |

## 5. 当前实现与本轮差距

| 能力 | 已核实当前事实 | 本轮差异 |
| --- | --- | --- |
| 源码准备、排除 | 已完成并有直接验证 | 不重做 |
| Maven交接 | 内嵌下载路线已删除；官方输出v2进入固定源码JDT环境 | 保留，不新增执行Maven代码 |
| 后端JDT | 固定源码339入口，旧正式结果332收集/7失败 | 修具名嵌套错边；外部分类；重新验收，不伪造全过 |
| 前端 | 旧合并R1有51请求/51关联，采购请求进入旧R3 | 独立R1，去后端依赖，匹配移R4，补必要单元 |
| 持久化 | 旧R2已有573条statement，完整XML及部分SQL | 独立操作保留；补排序投影并显式传递新Java基础 |
| 组装 | 旧R3有47包、339入口、51前端处置；2条请求容量未选。显式v2产品按入口发布，已有定向发布及重开夹具 | 将独立前端采集与后端链交给目标R4组装 |
| 超时缓存 | 等待超时不再永久缓存为失败；43项直接测试及迟到响应验证 | 保留，不重复开发 |
| JDT长等待 | 七入口跨会话都曾返回；一次仍6成功/1超时，稳定性未通过 | 有界复验，具体调度根因未确认 |
| Lombok | 已含依赖不等于LS/Core识别生成成员 | 仅成熟方案核对、具名验证；不自造处理器 |
| 旧路线 | plan-materials与内嵌Maven已退出 | 核对实际剩余消费者，保留必要历史reader |
| Activity/Step07 | 旧326/新418及历史来源保留 | 新入口材料未适配则模型启动前拒绝，不生成 |

原固定运行、数量及误关联详见[验收记录](../../supplements/technical-analysis-fixed-source-acceptance.md)；后续七入口实验见[查询失败实验](../../supplements/jdt-definition-query-failure-experiment.md)。这些旧身份绝不改名成新R1–R4输出。

## 6. 本轮验收与停止范围

必须通过：四操作独立和准确来源、每入口材料发布重开、具名错边不进入确定调用、正常外部调用不冒充缺口、重要前端单元/排序不丢、历史结果不变、零业务模型调用。

Lombok与间歇长等待独立报告：通过、未通过、尚未确定原因。允许诚实的未解析/不支持；不允许已确认的错误边作为正确证据。不能以文件齐全宣布准确性全过，也不能为宣称全过而临时增加通用分析系统。

本轮止于第五步。业务质量、模型长材料策略、跨版本增量复用以及参数化SQL执行不纳入。此次是设计文档工作，不授权运行工具或实施代码。
