# 证据到本体：框架代码实施计划

状态：2026-10-16，**13项实施任务及计划内复测／判定已交付；T12业务验收未通过**。T00—T11接线及直接验证完成，T12五单包中2项Provider失败、3份原答合同失败，两包对按合同阻断。[最终实施与验收记录](../modules/evidence-ontology/verification-20261016.md)列明代码检查、真实MB／时间和70＋13＋30项判定。没有自动修复调用或全量运行；业务未验证和不合格项进入backlog，不写成验收通过。后续采购失败诊断复现了T01输出Schema服务不兼容、T05／T11缺Codex字符前置检查及T08私有错误尾部缺失；这些生产补齐项重新纳入待修，见[具体原因及差异](../modules/evidence-ontology/procurement-failure-diagnosis-20261016.md)。

拥有者：[模块详细设计](../modules/evidence-ontology/README.md)、[通用提示词](../modules/evidence-ontology/prompts.md)、[验收矩阵](../modules/evidence-ontology/acceptance.md)、[24项旧设计纠错](../modules/evidence-ontology/corrections.md)。25项backlog均有对应实现任务，不因完成本文而关闭。

后续职责整改与八项开放backlog使用[原文阅读分阶段实施计划](evidence-ontology-source-first-remediation.md)：先在冻结模块输出上验证薄阅读合同、1→3→7任务语义，再正式迁移。本文T00—T12的历史接线与判定保留；“全部来源位置逐项回应”等已确认过宽义务按新计划显式修订，不将旧合同整体照搬为新版本验收，也不借整改重建JDT／数据流平台或自动启动全量。


版本实施核对：另一现有分支已占用entry-evidence-v1/v2、request-v5/v6、output-v9/v10及Step07模块2—5。因此本方案使用request-v7、output-v11、Step07模块6；入口证据复用已发布原合同，不另用同名v1装不同JSON。此版本调整是计划原有“占用先核对再升版”规则的落实。其他分支工作区只读，不整体合并其旧本体流程。

## 1. 实施范围与接口

所有路径相对本模块根`backend-agents/sources/source-code/`。以下缩写只为表格可读，不是新目录：

- `J`＝`src/main/java/org/sourceanalysis/app/`。
- `T`＝`src/test/java/org/sourceanalysis/app/`。
- `O`＝`J/analysis/interpretation/ontology/`，既有interpretation根下的新内部包。
- `K`＝`J/analysis/knowledge/`。
- `F`＝`src/test/resources/ontology/`。

保留八步骤和公共Agent五方法，新增明确intent而非第九步；Step07仍两个深Interface，允许类型明确的重载。旧Activity/Process路径、阶段、retry、schema和reader保持。主设计中的类型名是实现目标；不要求把每个辅助记录拆成浅封装类，优先放所属深模块的嵌套record。

目标内部签名（参数均是冻结逻辑引用或不可变DTO，非公共文件路径）：

```java
// O：正式输入是已安装、按原版本验证的逐入口证据；已发布entry-evidence-v1/v2保持严格原合同，旧capacity包仅显式历史预览/fixture适配。
OntologyEvidenceCorpus OntologyMaterialAdapter.reopen(OntologyMaterialInput input);
OntologyTaskManifest OntologyTaskPlanner.plan(OntologyEvidenceCorpus corpus,
                                             OntologyProfile profile);
OntologyReadingPacket OntologyReadingProjector.project(OntologyEvidenceCorpus corpus,
                                                       OntologyTask task);
PreparedOntologyRequest OntologyRequestFactory.prepare(OntologyReadingPacket packet,
                                                       FirstRoundInputs firstRounds);
OntologyValidationReport OntologyResultValidator.validate(OntologyResponse response,
                                                         PreparedOntologyRequest request);
OntologyRoundResultSet OntologySingleEntryExecutor.execute(OntologySingleRoundRequest request);

// K：给既有Interface增加重载，不改变旧Process签名。
OntologyDiscoveryResult BusinessProcessDiscovery.discover(OntologyDiscoveryRequest request);
OntologyPublication BusinessProcessPublisher.publish(OntologyDiscoveryResult result);
OntologyCatalog OntologyCatalogConsolidator.consolidate(OntologyConsolidationInput input);

// runtime：现有executeStep的显式派发内部调用，单轮一次、轮间有屏障。
OntologyWorkflowResult PersistedOntologyRunExecutor.execute(OntologyExecutionRequest request);
```

`PreparedOntologyRequest`包含最终StructuredModelRequest、动态Schema、short-ref/sourceMap、请求与Schema真实字节、容量结论及fingerprint；不是只有prompt文本。`FirstRoundInputs`在单包为明确NONE，包对为严格两个完整原结果及验证状态，不能为任意list。`OntologyJobOutcome`是本地成功/失败的正常返回值，共享fatal才抛出pool。

## 2. 顺序、接力与验收任务

每任务先写直接行为RED（脚本化Provider、冻结fixture，真实失败原因明确），再最小实现GREEN和必要重构；文档与实现同批更新。测试不得只重复实现的循环/字段，没有消费者的辅助类不单独扩测试矩阵。下文任务条目保留原实施义务；实际直接测试类／命令／结果以最终验收记录为准，不把计划中的类名当已运行测试。

### T00：锁定真实上游，不绕过入口证据前置

- **消费：**[技术entry-evidence合同](../modules/technical-analysis/entry-evidence.md)、真实Step05 reader/store/schema版本与来源合同。
- **改哪里：**复用`J/analysis/material/publish/CodeReadingMaterialReader.java`及技术计划将实现的逐入口reader；新增`O/OntologyMaterialAdapter.java`。不得在本体计划顺手重写JDT、前端HTTP发现器、持久化分析器或四命令流程。
- **产出：**正式输入准入、旧packet显式预览适配、`OntologyEvidenceCorpus`；缺目标上游返回ONTOLOGY_INPUT_CONTRACT_NOT_READY，Provider调用0。
- **RED/GREEN：**`T/analysis/interpretation/ontology/OntologyMaterialAdapterTest.java`：旧多entry边界、错owner/basis/exclusion、缺前端、候选调用不升级、缺正式上游提前拒绝。至少一个测试经真实保存reader而非只new DTO。
- **关闭：**EO-001/002/004，backlog1/8/11/12；旧47/339与新逐入口合同不混写。

### T01：统一DTO、Schema与引用命名空间

- **消费：**T00 corpus、主设计§4/7/8/9/10。
- **改哪里：**新增`O/OntologyResponse.java`（十类及辅助记录）、`OntologyReadingPacket.java`、`OntologyTaskManifest.java`、`OntologySchemaFactory.java`、`OntologyReferenceIndex.java`、`OntologyValidationReport.java`。各自内部记录保留所在owner，不另建一套公共图模型。
- **产出：**生产schema v1；conditions/sourceBindings/valueStages有规范目录；新localId分型且后置闭合；已给材料/位置/首轮ID动态allowlist；十类空数组合法；单包correspondences/amendments固定空。未知不是任意空字符串。
- **RED/GREEN：**`OntologyResponseContractTest`验证发送Schema、解析、保存、重开同字段；排除/未知null、ENTITY/SUBTYPE/ROLE/ATTRIBUTE同定义kind、跨类ID误填、额外键拒绝。测试Fixture包含至少一条十类连接闭包。
- **关闭：**EO-003/004/007/008；backlog14/15/18/19。先封闭类型再写模型执行器。

### T02：确定性技术索引、排除和任务清单

- **消费：**T00 corpus、明确OntologyProfile阈值和排除身份。
- **改哪里：**新增`O/OntologyProfile.java`、`OntologyTaskPlanner.java`；feature/postings可为planner内部实现；不要再启源码分析器。
- **产出：**METHOD/STATEMENT/TABLE集合及倒排、空分母规则、有理数边界、具体共享项频次、排序pairKey、manifest与筛选解释。计划调用数N+P，不自动传递扩对。
- **RED/GREEN：**`OntologyTaskPlannerTest`含5%恰边界、任一方/共同10、排除重叠同时减分母、频次20/21、无交集、同Controller不同entry、同名不同表namespace、重复pair、无序输入确定性。历史试算fixture可重现1,011对，前提取得**准确同源成员清单**；不能用手写count断言代替重算。
- **关闭：**EO-001/011；backlog2—7；保留频次和阈值配置，184/339不进框架常量。

后续保真审计：T03／T04／T05的紧凑表示与范围基线仍需修复，不能以内部类和小夹具已通过认定实验有效行为已落地。具体输入差额、代码链路与成功案例回归要求见[保真核对](../modules/evidence-ontology/experiment-fidelity-audit-20261016.md)。

### T03：完整阅读投影、定向恢复、XML和前端

- **消费：**T00/T02、冻结声明/源码reader、上游FrontendSelection及Mapper资源。
- **改哪里：**新增`O/OntologyReadingProjector.java`；定向恢复和短ref/XML helper作为内部实现。复用或提取`J/analysis/interpretation/activity/ActivityMaterialProjector.java`的纯机械函数、`J/analysis/discovery/MapperXmlResourceView.java`安全读取；提取需旧行为直接回归，不更改Activity选择策略。
- **产出：**完整方法/前端函数回调、实际uses、XML原文闭包；移出重复语法树/诊断但保留状态；精确body去重及sourceMap；hydrationReceipt逐项证明已入请求，不再381全追加。
- **RED/GREEN：**`OntologyReadingProjectorTest`经最终request断言前端正文确实发出；`OntologyXmlClosureTest`覆盖省略this、跨资源include/继承/参数/动态节点、环/缺资源/外部实体；`OntologySourceMapTest`展开原字节、同文不同owner、不混页面、错来源拒绝、unsupported仍保原文。
- **关闭：**EO-002/005；backlog8—13/22。保留完整回调、配置、权限、拒绝和通用类型分支，不能为采购fixture删别的业务。

### T04：位置导航、绑定与阶段合同

- **消费：**T03完整实现、已有语法位置；没有语法时有限词法支持和明确限制。
- **改哪里：**新增`O/OntologySourceLocationIndex.java`；投影器增加位置引用；bindings/stages为T01辅助表。不得把实验inventory.py移成新通用分析器。
- **产出：**程序位置ID/范围、导航支持说明、变量起点、全部已有位置逐项回应合同；模型location→量一套成员关联，程序派生量→位置目录。源路径/材料内行号留程序，不让模型造仓库行号。
- **RED/GREEN：**`OntologyLocationContractTest`：变量起点不等于全集、注释不连接、字符串键弱候选、模板/无括号/回调支持缺口；V11未定义Q导致3错和材料ID误填位置导致2错各有真实拒绝。`OntologyValueStageTest`：local80→form80→form0/debt80不改变local，跨方法/页面同名不得相连。
- **关闭：**EO-004/010，EO-125/126/128等已知回归；backlog16/19/22/23。阶段不是新业务实体；静态与运行未知分开。

### T05：完整通用prompt与最终请求/容量冻结

- **消费：**T01/T03/T04、两侧完整首轮（包对才有）、[四段提示词](../modules/evidence-ontology/prompts.md)。
- **改哪里：**新增四个`src/main/resources/prompts/evidence-ontology/*.zh.txt`、`O/OntologyRequestFactory.java`。同DTO生成Schema和序列化输出，禁止把root HTML文本当运行时依赖。
- **产出：**PreparedOntologyRequest、真实UTF-8计量、输出预留、容量结论与版本指纹；两侧完整首轮+目录+映射同时可用，计量不重复相加。
- **RED/GREEN：**`OntologyPromptContractTest`实际Provider收到同一套通用四段、无采购答案/fixture ID；中性领域fixture复用。`OntologyRequestCapacityTest`：Schema是否已包含只计一次、完整两首轮、输出空间、未知系统开销、超限停止、没有截尾/slice/摘要/extra call。全批次最大输入必须由实际任务集计算；只有样例时明确不能报告全系统最大。
- **关闭：**EO-001/003/007/009/010/011；backlog3/14/21。

### T06：分层校验、原文选择和拒绝泛化

- **消费：**T01/T05原响应、sourceMap、候选/位置/两侧allowlist。
- **改哪里：**新增`O/OntologyResultValidator.java`；source selection/quantity/ordering validators可为内部组件，语义Fixture runner仅在测试范围。
- **产出：**各层diagnostic、分开原文存在/断言支持、候选恰一决定/合并无环/具体端点、表达式元数顺序、量总结及阶段闭合。代码不自动翻译中文、填正确名称或推断任意业务同义。
- **RED/GREEN：**`OntologyResultValidatorTest`/`OntologyEvidenceSelectionTest`：未定义/错类/错task/错side、旧ref映射、连续引文消歧、真实但错用途引用、跨材料错引；泛化合同失败与语义泛化分别标层；不得按黑名单名称判实体。保留V8三个实体与共用订单类型的正例及父类替代端点的反例。
- **关闭：**EO-003—010/012；backlog15—20/23。Schema不合格不能“修一下JSON就入库”。

### T07：计算/比较/规则、条件路径及完整取值回归

- **消费：**T04/T06、完整Java/前端/SQL fixture和精确预期断言。
- **改哪里：**在`OntologyResultValidator`所属实现加入typed expression/guard/stage检查；测试新增`OntologyQuantityContractTest`、`OntologyConditionalOrderTest`。不要另建全语言CFG/别名/符号执行系统。
- **产出：**显式计算和比较分开，量角色/阶段/范围可审；只对有支持的同context SEQUENCE做DAG，分支互斥不造前置，异步安排不造完成全序，跨迭代另验。语法不足保留CONTROL_SUPPORT_INSUFFICIENT。
- **RED/GREEN：**订金ADD仅a/b、limit属于GT；taxRate/taxMoney依赖、累计后再筛选；默认0/后续配置覆盖；V11三条无环假前置全部失败；付款变号、ABS(SUM)、DISTINCT头粒度、forceFlag真条件、未知时间常量和价格后处理。两个采购场景量分别定义且候选派生指标不冒充已有。
- **关闭：**EO-006/009/010及EO-101—130适用项；backlog16/17/19/23。这些有界fixture通过不宣称通用数据流已证明。

### T08：两轮执行、raw捕获、pool结果与精确复用

- **消费：**冻结manifest/request、既有Provider/pool/private store/journal。
- **改哪里：**新增`O/OntologySingleEntryExecutor.java`、`OntologyRoundResultSet.java`、`OntologyJobOutcome.java`；扩`J/runtime/modeljob/ModelJobExecutionConfiguration.java`、`PrivateModelJobResultStore.java`，复用`BoundedModelJobExecutor.java`。在`J/adapter/provider/CodexSubscriptionStructuredProvider.java`的canonicalize前增加既有私有记录使用的受限raw receipt；其他Provider能力如实披露，不做独立网络框架。
- **产出：**新ontology路由，两类taskkind，一任务maxAttempts=1，本地错误正常Outcome、共享fatal抛出，原答/规范JSON/诊断/容量即时不可变保存；exactfingerprint复用、不确定STARTED拒绝；Step06先全终态后安装checkpoint。
- **RED/GREEN：**`OntologyExecutionPolicyTest`/`OntologyResultReuseTest`：无DRAFT/REVIEW/导航/第三轮/自动fallback；局部失败其余继续、共享fatal停止派发并排空；失败只新batch；改prompt/schema/首轮/model/account即不能复用。`OntologyRawResponseCaptureTest`在成功/invalid/预算超限测试捕获先于canonicalize、保留上限和CAPTURE_TRUNCATED；历史无raw不伪造。底层采样重连计数未知不能记0。
- **关闭：**EO-001/012；backlog2/18—21/23。既有Activity retry与Process失败政策不受本体分支影响。

### T09：Step07包对重载、跨轮修订和保守归并

- **消费：**首轮checkpoint、manifest中的可用两侧、T03/T05请求工厂。
- **改哪里：**`K/BusinessProcessDiscovery.java`和`DefaultBusinessProcessDiscovery.java`增加typed重载；新增`K/OntologyDiscoveryRequest.java`、`OntologyDiscoveryResult.java`、`OntologyPairDiscovery.java`、`OntologyCatalogConsolidator.java`。ProcessDiscoveryRequest/Result旧结构不添加假Activity或任意可空联合体。
- **产出：**两侧目录、type对应/新定义/精准amendments、稳定catalogID与revision lineage；执行/合同失败阻断pair，合法但语义错的首轮带状态进入既定纠错包对；无关系合法。修订不仅覆盖实体，还要能显式撤回/替换错误facts、评估、量总结等允许记录，保留原观察/原文；typed redirect/quarantine由程序重算依赖闭包。
- **RED/GREEN：**`OntologyPairDiscoveryTest`/`OntologyCatalogConsolidatorTest`：只两首轮且全字段、左右同类合法ID错side、不同任务E1不混；两具体关系共用订单类型；同型不当同实例；一侧撤回引发依赖隔离；多个pair矛盾不last-write-wins；有条件A-B/B-C不推无条件A-C或必经流程；不新增全局模型归并。
- **关闭：**EO-004/006/007/008/011/012；backlog19/20/23/24。

### T10：出版、重开、语义准入与同结构展示

- **消费：**T09封闭catalog/coverage/来源、响应限定的admission。
- **改哪里：**给`K/BusinessProcessPublisher.java`、`CanonicalBusinessProcessPublisher.java`增typed重载；新增`K/OntologyCatalogCodec.java`、`OntologyCatalogRenderer.java`、`OntologyCheckpointReader.java`、`OntologyPublication.java`。扩既有canonical store的kind/schema/文件白名单；在`J/artifact/AnalysisStepModuleAddress.java`注册Step06/12/ontology-single-recognizer及Step07/6/ontology-catalog-publisher，均新producer v1；新增`J/runtime/OntologyArtifactReader.java`和`BusinessOutputArtifactKey`本体键，不改历史`render(String)`的Step08合同。
- **产出：**主设计§13文件；候选/接受状态、三图和来源展开、确定性重开；fixture准入只限测试响应，不能认可新生产原答。程序排版无模型。无效响应只供失败诊断。
- **RED/GREEN：**`OntologyPublicationRoundTripTest`经真实canonical store安装/重开，错kind/receipt/refs/admission摘要/缺payload拒绝；`OntologyCatalogRendererTest`同条件/unknown/derived性质、typedrefs和修订一致，无Provider调用；`OntologyArtifactQueryTest`仅允许knownkey、maxBytes、pathfree，旧报告render不变。
- **关闭：**EO-011—013；backlog18—20/24/25。没有本体正式kind注册，不能借旧M11/Process保存冒充上线。

### T11：正式配置/状态/CLI的离线贯通与版本兼容

- **消费：**T00—T10，可安装正式入口证据，fake Provider。
- **改哪里：**`J/adapter/cli/SourceAnalysisCli.java`、`SourceAnalysisExecution.java`；`J/runtime/AnalysisExecutionIntent.java`、`AnalysisStepExecutionRequest.java`、`AnalysisRunRequest.java`、`LocalRepositoryAnalysisAgent.java`、`AnalysisRunOutput.java`、`J/artifact/FileSystemAnalysisRunRegistry.java`；新增`J/runtime/PersistedOntologyRunExecutor.java`及其本体输入/输出记录。准确配置/request/output序列化改动和historical reader必须一起交付，不只加CLI开关。
- **产出：**`repository-run-config-v5`本体分支、`model-job-execution-config-v6`冻结profile/checkpoints/manifest；`analysis-run-request-v7`互斥ONTOLOGY_ANALYSIS输入，`analysis-run-output-v11`的ONTOLOGY_SINGLE/ONTOLOGY_CATALOG输出；两个新intent映射Step06/07；独立新batch逻辑owner；已有各schema严格按其原版本读取。当前request-v4/output-v8技术结果不改，生命周期state-v1不伪造新语义别名。若实施前其他工作已占用这些拟定新版本，须先更新owner矩阵再统一升版，不能复用同一schema身份装不同合同。
- **RED/GREEN：**`T/runtime/OntologyWorkflowIntegrationTest.java`及CLI直接合同测试：真实store/reader/fakeProvider贯通，计数N+P无额外调用；排队后改profile/upstream/manifest拒绝；缺正式前置Provider0；首轮全部终态屏障；失败部分结果可查且不自动下一步；新旧输出无串型；单靠源码new对象的测试不能替代这一项。
- **关闭：**25项正式接线门槛。对应Step06/07/模型执行/技术entry文档同步，不改其他Source Agent、前端或共享candidate。

### T12：已授权范围的真实复测与逐项验收

- **消费：**T11通过，冻结原材料、正式prompt/schema/profile和独立验收清单。此前用户允许薄实验不等于本轮文档自动启动全量。
- **执行：**先复现采购、财务、统计指定范围，使用同一正式两轮入口；新profile无A导航/第三轮。完整原答和raw能力、发送字节、输出预留、用时、底层可见记录、失败/引用/语义分别记录。只对已发送且证据在场的项评遗漏/误读。
- **产出：**原采购40、财务统计30、EO已知回归及本次范围验收；设计未通过项不改原答、不追加修复调用。先证明正式pipeline接线，再谈是否扩大到全部入口/1,011对。
- **关闭：**全量完成另需实际全任务清单、所有首轮及可派发包对容量计量、全部终态和范围/语义结论；一次成功不称稳定、普适或因果改善。不拿本地fixture通过认可未审生产输出。

## 3. Backlog到实施任务

| 原ID | 实施任务 | 原ID | 实施任务 |
| --- | --- | --- | --- |
| 1 | T00/T02/T11 | 14 | T01/T05/T06 |
| 2 | T02/T08/T09/T11 | 15 | T01/T06/T09 |
| 3 | T05/T09 | 16 | T04/T06/T07 |
| 4 | T02 | 17 | T06/T07 |
| 5 | T02/T03 | 18 | T01/T06/T08/T10 |
| 6 | T02 | 19 | T01/T04/T06/T07/T09 |
| 7 | T02 | 20 | T06/T08/T10 |
| 8 | T00/T03 | 21 | T05/T08/T12 |
| 9 | T03 | 22 | T03/T04/T12 |
| 10 | T03 | 23 | T06/T07/T12 |
| 11 | T03 | 24 | T09/T10 |
| 12 | T03 | 25 | T10 |
| 13 | T03 | — | — |

24项纠错的ADD/MODIFY/DELETE均通过这些任务实施；删除只针对新路径的错误机制，历史reader/产物不删，不能用类名相似清理其他模块。

## 4. 直接验证及代码审查

未来按改动依赖运行新增/直接覆盖测试，命令示例（串行，不运行全仓suite）：

```bash
mvn -Dtest=OntologyResponseContractTest,OntologyTaskPlannerTest test
mvn -Dtest=OntologyReadingProjectorTest,OntologyXmlClosureTest,OntologySourceMapTest test
mvn -Dtest=OntologyLocationContractTest,OntologyValueStageTest,OntologyConditionalOrderTest test
mvn -Dtest=OntologyPromptContractTest,OntologyRequestCapacityTest,OntologyResultValidatorTest,OntologyEvidenceSelectionTest,OntologyQuantityContractTest test
mvn -Dtest=OntologyExecutionPolicyTest,OntologyResultReuseTest,OntologyRawResponseCaptureTest test
mvn -Dtest=OntologyPairDiscoveryTest,OntologyCatalogConsolidatorTest,OntologyPublicationRoundTripTest,OntologyCatalogRendererTest,OntologyArtifactQueryTest,OntologyWorkflowIntegrationTest test
```

实际实现可合并内聚测试类，但不得丢直接行为义务；新增CLI/store/Provider通路的相关旧测试也要直接覆盖。测试命令只用于当时已存在的类，不能把尚未创建的计划测试写成通过。静态质量检查按当前模块既有命令及修改文件范围运行，不在本设计阶段启动重型验证。

审查聚焦：输入确实进入最终request；新旧模式无串线；ref/stage/condition表闭合；语义检查不假装通用；依赖闭包隔离；raw捕获位置正确；本地失败不意外终止pool；容量不截断；fixture期望不入模；没有额外LLM调用或隐藏扫描；实际artifact可读而不是只保存在临时JSON。

## 5. 设计交付与代码交付分开

原设计交付只完成文档。当前已按后续明确授权开始T00—T12实现与定向验证；25项生产改良按正式接线及验收逐项关闭。代码、接线、合同通过和业务语义通过分别报告，不能互相替代；不提交、推送或启动全量运行。
