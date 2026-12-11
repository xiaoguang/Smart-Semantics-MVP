# 应用、HTTP入口与页面请求发现

> 2026-09-29目标：后端`collect-code`仍在同一JDT会话完成Step02/03；前端拆为独立`collect-frontend`，只发现请求和源码单元，不依赖后端清单。HTTP请求→entryId匹配归Step05组装（R4）。四操作尚未实施；旧合并三命令已经生成固定源码材料，但调用准确性未通过。[技术总设计](../modules/technical-analysis/README.md) · [运行合同](../modules/technical-analysis/cli-and-runtime.md) · [前端详细设计](../modules/technical-analysis/frontend-http-discovery.md)。

> 模型批次解耦（已实现）：全入口分母属于固定技术来源，不按模型批次重新发现。模型新批次复用材料中的入口处置；模型漏解释不改写为 Spring 或导航缺口。唯一执行合同见[模型执行 §7](../modules/model-job-execution.md)。本次未修改本步骤算法或产物。

> [总体设计](../DESIGN.md)；固定 key：application-discovery，目录：steps/02-application-discovery/。本步骤运行时模型调用为 0。

## 1. 为什么存在

后续Java导航需要准确的起始方法。Step02从固定源码识别Spring route/handler/参数及Mapper候选，建立完整入口分母。后端先核对编译环境；独立前端操作保存页面请求，Step05再关联入口。前端与后端共享源码身份，不共享运行owner；不恢复strict Flow或Fact。

它回答技术触发点在哪里，不替方法起业务名称，也不把Controller当业务参与者。语义意义留给后续业务解释；已定位入口交Step03收集Java方法和调用，再由Step05组织阅读材料。这里不生成旧五图。

在新的业务过程发现路线中，入口分母继续作为 Activity coverage 和最终 process coverage 的基准。Step07 可以把同一入口的 Activity 用于多个候选过程，但不能创造未发现入口，也不能因为某个入口没有进入主流程就让它从分母消失。`@RequestMapping` 未指定 HTTP method 是合法 unrestricted 映射，不再作为业务过程缺口。

## 2. 输入与处理

### 2.1 后端与独立前端的职责

后端输入为明确R0及官方classpath/effective-POM/JDK选择，完整交接见[依赖合同](../modules/technical-analysis/dependency-preparation.md)。Java只提取已经求值的设置并核对来源、JAR、JDK和绑定，不下载或猜配置。

后端顺序：重开R0 → 提取/核对环境 → 保存环境及就绪module5 → 打开JDT session/catalog → Spring入口与Mapper候选 → 发布Step02 → 同session交Step03。已知环境错误阻断；diagnosticCoverage未确认披露后允许导航，不编造“全仓无错误”。

独立前端采集使用同一已准备源码，但不需要Java环境、后端入口或Step02步骤receipt。它在现有application-discovery/module6地址保存不含后端匹配的前端请求索引，包含请求、实例和源码单元，**不含ENTRY_LINK**。这是操作拆分，不新增第九个Step或公共Agent。

独立后端采集目标不再要求前端发布，入口行的声明定位与 Spring 规则保持。后端Step02的profile、entries、mapper、capability及receipt照常保存；环境/就绪有独立module5引用，不再以“完整Step02必含前端八文件”作门禁。

下游：Step03消费准确entry/catalog；Step04消费后端Mapper线索和导航；Step05同时取得R1请求与R2入口做有限HTTP匹配。前端工具失败不能删除后端结果，后端依赖不足也不能阻止独立前端发现。正式R4缺少后端发现结果时不能把它当0入口成功。

### 2.2 当前已实现的后端发现

技术配置可选`java.frameworkDiscovery: admitted-module-classpath`，从已经准入的模块classpath检查有限标准API锚；新profile身份绑定能力摘要，报告使用`application-capabilities-from-admitted-classpath`。readiness、同源inventory、有序JAR及模块来源一并核验，真实Graph输入Reader和CAPABILITY_REPORT查询已接新格式。旧配置仍走原POM规则，旧格式严格读取；这不是依赖求解或JAR行为证明。配置、策略及验收边界见[可移植性设计](../modules/technical-analysis/portability-remediation.md)。

输入为Step01 verified source view、静态工程画像与JDT catalog。配置/POM/XML共用现有读取器，Java声明/参数/注解来自[JDT Interface](../modules/java-code-engines/contracts-and-configuration.md)。当前生产JDT-only，JavaParser仅严格历史读取，不再有待接线的第二生产引擎。只读清单文本，不执行客户构建或应用。

| 模块 | 输入 → 工作 → 输出 |
| --- | --- |
| ApplicationProfileDetector | POM/config静态画像 + 选定engine catalog → Java/Spring MVC/MyBatis signals → profile |
| SpringHttpEntryDiscoverer | profile + 中立AnnotationView/MethodDeclarationView → route/methodCondition/handler → 全入口及处置；不再自建JavaParser |
| MapperCapabilityCataloger | 同一catalog + 安全XML/config → Mapper/statement候选与定位；Java读取不得绕回未选引擎 |
| ApplicationDiscoveryPublicationSpecifier | 已完成不可变结果 → 合并完整分母、序列化并原子安装 → 四文件步骤 publication（就绪两文件在独立module5） |

M2/M3共享immutable profile/catalog，不重复解析Java。Mapper catalog只记录静态候选；现有可证明的Java→XML绑定保留为技术增强，不能因为尚无SQL绑定就不交付Java方法。发布器不重跑发现。JDT仅提供Java语法/导航，Spring route仍是一份公共规则，不因工具内部划分改变HTTP合同。

## 3. Spring RequestMapping 的明确合同

@RequestMapping 省略 method 与 method={} 都是合法 Spring MVC 映射，不得仅因没有 HTTP verb 标 GAP。类级没有 method 限制表示 unrestricted，不是未知。HTTP method conditions 的 class/method combine 规则如下：

| 类级 condition | 方法级 condition | 有效 condition |
| --- | --- | --- |
| 空或未指定 | 空或未指定 | UNRESTRICTED |
| {GET} | 空或未指定 | EXPLICIT {GET} |
| 空或未指定 | {POST} | EXPLICIT {POST} |
| {GET} | {POST} | EXPLICIT {GET,POST}，并集 |
| {GET,POST} | {POST} | EXPLICIT {GET,POST}，并集 |

这是 Spring RequestMethodsRequestCondition.combine 的集合行为，不要盲目求交集。@GetMapping 等组合注解相应提供显式 method condition。GET 的 HEAD 支持和框架的 OPTIONS 处理是 HTTP 框架行为，不据此发明新的 handler、GET 默认值或多个业务活动。

依据：[Spring RequestMapping 文档](https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-controller/ann-requestmapping.html)，[HEAD/OPTIONS 说明](https://docs.spring.io/spring-framework/reference/web/webmvc/mvc-controller/ann-requestmapping.html#requestmapping-head-options)，[Spring 5.3.39 RequestMethodsRequestCondition.combine](https://github.com/spring-projects/spring-framework/blob/v5.3.39/spring-webmvc/src/main/java/org/springframework/web/servlet/mvc/condition/RequestMethodsRequestCondition.java#L88-L106)。

### 3.1 最小目标字段

单值 `method` 不能完整表达 unrestricted/集合，不能把 ANY 或空串偷偷当成 HTTP verb。当前实现已在每个 EntryPoint 与 `entry-points.jsonl` 写入下面 required 的 `methodCondition`。现有 `method` 仅保留为由该对象导出的展示文本；下游必须读取 `methodCondition`，不能从展示文本推断条件。缺少该对象的输入会被新读取器拒绝：

~~~text
methodCondition: {
  kind: UNRESTRICTED | EXPLICIT,
  methods: RequestMethod[]
}
~~~

UNRESTRICTED 要求 methods=[]；EXPLICIT 要求非空、去重并按稳定枚举顺序 GET、HEAD、POST、PUT、PATCH、DELETE、OPTIONS、TRACE 排序。RequestMethod 只取这八个枚举值。class/method 原始注解 excerpts 与 route parts 继续保存，effective methodCondition 进入 entry identity；由 source/组合规则计算，不由模型修改。

同一 route/handler 的方法集合是一个入口条件，不按每个 verb 复制业务活动。一个 handler 关联多个真实 route 时仍按明确 route identity 记录，Step07 可解释多入口对应同一活动。该字段随新生成产物一同出现；读取旧单值、缺少 `methodCondition` 的输入不会被静默解释为 unrestricted。

入口还必须保存 `methodKey` 与 `methodRange`。前者是 catalog 的跨引擎稳定声明键；后者是完整声明的 `SourceRange(startOffsetUtf16,lengthUtf16,startLine,endLine)`。两者进入 `entryId` framed identity并共同使 Step03/05 在同名重载中选择准确方法；`handler`/FQN/方法名只供展示，不能代替选择键。入口发现与发布分别以带声明键及声明范围的契约注册。应用配置、能力与 Mapper 维持各自合同。准确历史格式和读写分派见[技术运行合同](../modules/technical-analysis/cli-and-runtime.md#5-版本与兼容)。所有直接 reader、artifact policy 和 fixture 同步拒绝旧 entry wire，不以缺字段回退。

### 3.2 已修复的真实例子

UserController#getOrganizationUserTree 和 MaterialCategoryController#getMaterialCategoryTree 使用无 method 的 RequestMapping。此前它们会被误标限制；发现器现已将省略或空 method 的映射保存为准确 route/handler/UNRESTRICTED 入口，并继续保留相同完整 discovery site 分母。固定来源Step01–05验收已完成，实际范围见取材交付；fixture不替代业务语义验收。

## 4. 输出示例与下一消费者

以下是**目标阅读投影，不是历史单值入口格式 或本轮运行产物**：

~~~json
{
  "handler": "UserController#getOrganizationUserTree",
  "methodCondition": {"kind": "UNRESTRICTED", "methods": []},
  "reason": "RequestMapping has no explicit method condition",
  "nextConsumer": "Step03 indexes the handler; Step05 assembles its source context"
}
~~~

正式 entry 还必须含准确 route、class/method route parts、handler signature、参数和原始注解 excerpts，不能用本例省略的 route 作为 fixture。财务例的 GET /accountHead/getFinancialBillNoByBillId 则为 EXPLICIT ["GET"]；这项来自 @GetMapping，不能推广成所有没有 method 的默认值。

| 文件 | 内容与用途 |
| --- | --- |
| application-profile.json | 语言/框架静态 signals、配置及 capability profile |
| entry-points.jsonl | 带完整声明定位的入口清单。全部入口、route parts、method condition、handler、参数、`methodKey` 与完整声明 `methodRange` |
| mapper-catalog.jsonl | Mapper Java/XML 候选，尚不宣布唯一绑定 |
| capability-report.json | 每个发现 site 的处置、明确限制、全入口分母 |
| application-discovery-receipt.json | 同源 inputs/controls、四项 semantic descriptors 与状态 |

Step03复用entry/catalog identities进行JDT导航，不重新发现入口。Step05按完整分母保存可读材料或具体未收集原因；目标Step06直接消费新材料并逐范围解释Activity，不重新解析route或建立另一入口分母。

## 5. 技术、来源与完整性

route 必须依据能静态读取的 class/method 注解合并，保留每部分的准确的冻结源码摘录；动态表达式或真正歧义的 mapping 写带定位 Gap，不用名称、注释或 LLM 猜 route。不存在类级 prefix 时按实际注解语义处理，不能凭空补 DepotHead 的类级路由。

Mapper XML 标准 DOCTYPE 允许声明，但外部 DTD、general/parameter entity、schema 与网络解析必须禁用；不能保证这些设置则 fatal。config/catalog 路径只解析到 Step01 inventory，禁止外部文件。源码定位、canonical 身份、public request 继承 [公共接口附录](../references/inherited-public-and-module-contracts.md)，存储继承 [Canonical 合同](../references/canonical-persistence-identity-contracts.md)。

完整分母守恒：

~~~text
reachableDiscoverySites = supported ⊎ unsupported ⊎ ambiguous ⊎ overLimit
discoveredEntries = supportedEntries ⊎ gappedEntries ⊎ reasonedExclusions
allSiteIds = exactDisjointUnion(shardSiteIds)
~~~

一个入口成功不能关闭其他未处置入口。当前已完成发现且0入口时，仍保存四项semantic文件和receipt，用NO_ENTRY_DISCOVERED说明范围；后端还须保存实际就绪报告；独立前端另有自己的运行，不计入后端完成条件。**Java准入阻断而未执行发现不是0入口结果**，只能发布独立报告，不能伪造完整Step02。hash/reference正确但漏掉合法unrestricted entry仍是功能错误。

## 6. 保存、复用、预算与失败

同进程消费者复用已验证 immutable source/discovery view；各模块结果和步骤产物仍保存。跨磁盘、新进程、导入边界核验 identity/hash/schema/ref/basis；重新读取源码验证所读字节，不能每个模块都重新遍历并校验全仓。

预算覆盖 AST/XML nodes、配置条目、entries/catalog/site 数与深度。unsupported/动态 route 是局部 Gap；unrestricted method 不在此列。来源漂移、schema/ref 冲突、重复身份、catalog 引用断裂、XML 安全策略失败、coverage 不守恒或安装错误 fatal。保留上游完成产物，不补扫或改写旧 run。

## 7. 当前实现与最小测试

JDT catalog 路线已经实施：配置选择 JDT 后，ApplicationProfileDetector 与 SpringHttpEntryDiscoverer 消费同一 JDT session 的中立 catalog，当前入口保存 `methodKey + SourceRange`，JDT 路径不调用 JavaParser。固定 jshERP 注册与财务入口以及自包含 Spring/MyBatis 运行均已直接验收。当前生产已退役JavaParser Adapter；历史配置/结果只作精确读取，不再恢复第二阶段生产接线。

JDT Core 的 recovered binding 不能当成已解析的限定名。例如缺少外部 Spring classpath 时，JDT 可能恢复出当前 package 下的 `RequestMapping`；helper 只接受非 recovered 的 binding，随后由 catalog 使用显式 import 或 JDT LS 导航恢复真实身份。仍无法确认时保留候选和 `ANNOTATION_IDENTITY_UNRESOLVED`，不能按 simple name 猜测。

ApplicationProfileDetector、SpringHttpEntryDiscoverer、MapperCapabilityCataloger及步骤publisher/executor已有实现；不是仅package骨架。固定材料的入口数量以其准确publication及[取材交付](../supplements/jdt-persistence-reading-materials-delivery.md)为准，不把不同历史运行的计数当成本次结果。省略method、`method={}`、显式方法集合及类/方法条件组合已有直接回归；它们不证明所有Spring动态变体都能静态发现。

省略method、method={}、类有限制+方法空及显式并集由`HttpMethodCondition`、发现器、发布/读取器及直接测试共同覆盖。GET不增HEAD/OPTIONS活动。保留route定位、全入口分母及XML安全测试，发布不重跑发现。已保存阅读包曾用于生成418条新Activity；业务完成性由Step06维护，现有合并前端路线已有51条请求/关联；本次独立前端和组装匹配仍待实施，不能沿用旧运行宣称新合同通过。
