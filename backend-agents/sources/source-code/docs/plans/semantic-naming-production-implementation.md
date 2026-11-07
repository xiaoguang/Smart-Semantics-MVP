# 语义命名生产实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task.

**目标**是让生产代码、当前契约、命令和产物按实际职责命名，同时维持已有运行可读、可核、可按原合同继续的能力。

**架构**采用既有类型和发布读取入口。先完成同一合同下的内部改名和摘要投影，再为新的语义格式启用显式写入。新旧读取、配置、策略和子进程对端先贯通，最后切换新请求默认。设计依据和范围见[语义命名设计](../modules/semantic-naming-design.md)、[审计矩阵](../reviews/semantic-naming-bidirectional-audit.md)、[文件与行号台账](../reviews/semantic-naming-code-inventory.md)。

**技术栈**为 Java 17、现有 CLI、Canonical JSON/JSONL、Maven、JDT 和 Node 工具。

**执行状态**为本轮范围完成。七个工作包的准确实物、定向检查、正式构建、真实旧件回归、语义新件发布、独立重开及 HTML 点击见[实施交付](../reviews/semantic-naming-production-delivery.md)。公开兼容和旧夹具的保留边界单列，不等同全仓业务语义通过。下列复选框按本轮实际范围关闭。

## 开始前的固定门槛

- 冻结有效基线，包括技术产物、Activity／Process 样本、显式本体首轮产物、已发布的两种引文生命周期配方、历史九章、冻结提示、源码、模型原答、前置、来源、账本、收据、图数据及公开查询摘要。
- 保留真实数字、公开接口的实际兼容约定及固定步骤、模块存储地址。旧文件、旧 ID、哈希域、旧已冻结请求、额度和终态保留原身份。生产新格式按实际变化命名。
- 只运行变更直接覆盖的验证。用已保存资料、可控夹具和离线子进程验证。当前计划不包含客户构建、真实 Provider、新模型调用或全批重跑。
- 每批先列精确文件及行为差异，观察正反例，再提交最小改动和验收回执。可独立回滚；默认 writer 的切换必须晚于读取和策略就绪。
- 候选台账每项记录为“改名”“精确兼容”或“语义上已有效”，给出 owner、读写者、原因和验收项。新活动路径剩余版本或空泛名称逐项归零；例外只用于有明确责任方和读取证明的兼容、工具协议和业务数字。

## 生产工作包

### 基线与名字清单

修改范围为现有契约所有者的迁移映射和对应定向测试。读取台账里全部命中，补充反射、服务注册、资源加载、公开类型、文档命令、测试脚本、包名、哈希、外部调用方以及旧地址在索引之外的消费者。

- [x] 对每个精确旧标识登记当前解析规则、生产者、产物文件、读取者、身份影响和拟用名称。把格式、生产者、执行模式与配方分列。
- [x] 核对工作树基线是否可按当前工具编译。若已存在 JDT 测试编译缺口，记录来源并用符合仓库约束的定向方法验证，不把遗留失败归入命名回归。
- [x] 固定旧客户端和回放路径。对没有确定公开消费者或没有完整回放证据的项保留原物理身份，记录阻断和继续条件。

### 源码准备、代码采集和材料

修改 `SourcePreparationConfiguredRuntime`、准备 Publisher／Reader、`PreparedVerifiedSourceTextReader`、`TechnicalAnalysisConfiguredRuntime`、`TechnicalRunOutput`、Java 索引、持久化 Publisher／Reader、`EntryEvidenceContract`、入口证据与阅读包 publisher／reader、`TechnicalArtifactQueryKey`、JDT 和 Node 对端、能力声明与配置模板。对 `SourceLocatorV1`、`SourceExcerptV1` 单列公开 Java 迁移。

- [x] 将来源及阶段内部标签按真实职责改名。拆开“后端采集并可选收集前端”的现行操作与独立前端采集目标。持久化沿准确采集引用，材料沿准确持久化引用，不改实发工具内容。
- [x] 保留现有 CLI 选择器的行为。接通新的语义产品名之前，先用夹具证明其解析、保存、查询、前置消费及旧参数重开。对端协议如需更名，在同一批覆盖 Java 和 helper 两端、资源及工具摘要。
- [x] 用 `SourcePreparationCliTest`、`SourcePreparationContractsTest`、`TechnicalAnalysisConfiguredEntryPointTest`、`TechnicalAnalysisSourceAdmissionTest`、`PersistenceMaterialPublicationTest`、`EntryEvidenceCanonicalStoreContractTest`、`CodeReadingMaterialPublicationTest`、`TechnicalArtifactQueryAgentTest`、JDT helper 契约测试和实际 Node 契约测试定向验证。覆盖错源码、错生产者与载荷组合、错 owner、超限，以及两个材料产品不可互换。

### 默认活动、业务过程及历史报告

修改 `SourceAnalysisExecution`、两种 `RepositoryRunState`、`ActivityPromptCatalog`、`ActivityExplanationCheckpointPublisher/Reader`、`BusinessProcessPromptCatalog`、`DefaultBusinessProcessDiscovery`、`PersistedBusinessProcessRunExecutor`、`CanonicalBusinessProcessPublisher`、`BusinessProcessCheckpointReader`、历史报告 reader 和 renderer 的相关名称及调用方。

- [x] 检查点名称区分历史流程材料与已保存代码阅读材料。提示角色用阅读计划、事实起草、受约束写作、规则核对和归并。兼容读取保留原 job kind、提示路径、字节和摘要。
- [x] 将逐包完成、来源映射、局部引用及私有阶段产物作为实际格式能力来命名。历史报告独立读取与重渲染按其真实路径表达。
- [x] 用现有活动发布与读取用例、`BusinessProcessPublicationTest`、现有过程三阶段及历史重开用例验证。同一已保存材料重开的活动、过程、覆盖、规则、引用和 Markdown 应一致，缺必要范围与跨来源的路径仍按原行为失败。

### 首轮本体、模型作业及额度

修改 `OntologyConfiguredRuntime` 的冻结与协议选择、`OntologyRuntimeCodec`、`OntologyFrozenSourceRouting`、`OntologyMaterialAdapter`、`OntologyUseMaterialPreparer`、`OntologyRequestFactory`、`PersistedOntologyRunExecutor`、`OntologyCheckpointPublisher`、`OntologyCatalogPublisher`、`OntologyArtifactReader`、`OntologyTaskExecutor`、`PrivateModelJobResultStore` 和模型提示资源。对 `ModelRuntimeIdentityV1` 及其调用者单列公开签名迁移。

- [x] 从一个能力选择值派生投影、提示、Schema、资源摘要及前置规则，收敛协议后缀和整数分派。业务职责仍为局部识别、引用核对、计算解释和业务场景绑定，各自保留身份和真实依赖。
- [x] 用 `OntologyRequestFactoryEvidenceProjectionTest`、现有四类用途及执行与发布用例对比实发请求、前置和冻结摘要。用私有 Store 的预算／attempt 用例验证持久化键、历史复用、原答和未知终态一致。错误协议和异源前置必须在实际 Provider 之前拒绝。
- [x] 验证独立计算、单一任务、默认混合、局部阻断、部分结果，以及每条路径的公开产物和下一步真实可用前置。

### 第二层校准、正式发布及展示

修改 `OntologyConfiguredRuntime`、`OntologyReviewedComposition`、`OntologyRefinementMaterial`、`OntologyRecordCorrectionLoop`、`OntologyRecordCorrectionPolicy`、`OntologyCurrentRecordTarget`、`ConfiguredNativeAdoptionVerifier`、业务视图导入和保护、`OntologyCatalogPublisher`、`OntologyArtifactReader`、`OntologyReviewedCompositionPresentation` 及对应资源、反射测试。

- [x] 分别命名实时审阅、已保存回答采用、当前记录纠正及零启动引文迁移。发布格式命名体现引文生命周期等形状能力，配方命名体现产生方式。保有引用定位、依赖、作用范围、逐问题处置、来源与已有语义审阅状态。
- [x] 用 `OntologyScopedLivePlanRuntimeTest`、`OntologyScopedLiveV2AdoptionTest`、`OntologyScopedRelationArtifactContractTest`、`OntologyScopedRelationPresentationTest` 和 `SourceAnalysisCliCommandResultTest` 验证两种配方共用格式，错误配方拒绝，正确兄弟保持可用。执行后必须用独立 JVM 比较产物，再查实际 JSON、Markdown 和 HTML。
- [x] 用真实结算账户迁移及其两份已采用来源做只读回归。冻结规则值和未迁移引文，核四修复、三采用、七事实、全部来源、归档、额度及同一准入。另以离线夹具证明新语义身份能写、能重开，报告与真实历史回归分别列出。

### 持久化身份和新写入切换

修改 `AtomicCanonicalPublicationEngine`、`AtomicAnalysisStepPublicationEngine`、`CanonicalArtifactPolicyRegistry`、`OntologyPublicationSupport`、所有实际 writer／reader、策略资源和 fixture。步骤及模块数字只用于地址与次序。

- [x] 在每个格式族先接精确语义识别、读取和校验，注册正式生产者与文件集合。显式旧 reader 映射接受原身份，错误或未知组合失败。用 `CanonicalArtifactPolicyRegistryContractTest`、`AtomicCanonicalPublicationEngineIdCopyTest` 和对应模块的 contract test 覆盖错误 ID、格式、receipt、缺文件、错误 policy、错路径、并发安装及回滚。
- [x] 新 writer 在后继消费者可用后逐族启用。使用新 run 和明确策略。验证互换格式与配方、错引用与 payload 缺失均无法发布。回滚只关闭新写入，已经产生的新产物仍应可查。
- [x] 先在同一运行做内核核验，再通过独立进程从新发布引用读出准确结果。确认旧产物仍按原规则、字节及完整身份重开。禁止将新写入通过的状态归给旧收据。

### 公开入口对照和端到端收口

修改 `SourceAnalysisCli`、`SourceAnalysisCliCapabilities`、`SourceAnalysisCliCommandResult`、公开 artifact 查询映射、`bin/source-analysis` 相关查找消费者、示例及 `skills/source-analysis`。测试名、样例名及帮助也采用职责名称。

- [x] 根据已核计划、执行意图和结果投影语义阶段。同步真实 CLI、帮助、capabilities、命令示例和 Skill。能力查询成功须能获得该命令的真实产物或具名拒绝；历史、当前和目标路径明确分开。
- [x] 执行离线纵切验收。依次用同源准备 → 采集 → 持久化 → 组装 → 各业务分支 → 发布 → 独立重开。默认活动／过程、显式本体两轮、历史报告三个出口各有样本。复核终态、来源、覆盖、准入和图展示，不按预期目录或成功退出猜测结果。
- [x] 对照迁移清单逐项消除新活动代码、资源、配置及展示中的无意义名称。旧字面量只出现在可说明的兼容位置。检查旧命令及产物、语义身份新写入、输出消费和页面点击结果，保存带运行引用的回执，清点尚待核的外部消费者。

## 启用与停止标准

只完成 Java 内部改名时，以旧字节、身份、请求和结果一致为通过门。启用语义 wire 后，以真实读写、独立重开、全部来源和业务结果守恒为通过门。发布失败、无法证明原身份、发现未知外部消费者、历史原件无法准确重开或需要扩大能力时，停在该批并记录缺口。初期允许仅落地已经证明安全的工作包。新命名切换须等所有计划内生产者与消费者都通过对应验收。


## 完成与保留

原 778 个候选全部有具名处置。新写入只启用已经取得正式发布与独立重开证据的配置，历史工具、技术中间格式、受影响任务、原生纠正及公开 Java 类型按兼容决定保留。没有据此开放新的分析能力。

五项既有 P10 夹具与报告权限冲突、两项 Node 测试缺少原页面、外部客户端兼容和 Skill 模型压力测试仍保留准确边界。观察关系的查看方向标题也保留在 Backlog。源件与新件的业务值、原答、来源及额度已比较保持，不能把这些旧缺口改成通过。完整结论见实施交付和逐文件清单。
