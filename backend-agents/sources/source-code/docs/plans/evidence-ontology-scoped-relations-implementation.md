# 按关系分别约束：薄实施与正式验证子计划

后继语义交接缺口另见[新组成与操作分项薄子计划](evidence-ontology-scoped-semantic-followup-validation.md)。两轮真实修正实验后，已按[新六步计划](evidence-ontology-atomic-repair-production-migration.md)迁入producer-v29，并取得正式发布、独立重开和鼠标实物；见[交付报告](../reviews/evidence-ontology-atomic-repair-production-delivery-20261104.md)。本页T00—T08原有限交付保持；新自动派发与广域语义/性能不因此关闭。

> **执行结果：**获批T00—T08有限工程迁入及正式验收完成；仅运行直接检查，新增开发/审阅/业务模型启动0。下文保留原测试菜单，实际覆盖与未验边界以[交付报告](../reviews/evidence-ontology-scoped-relations-production-delivery-20261103.md)为准，不能把菜单当成全部实跑证据。

## T00—T08执行checklist

| 项 | 状态 | 可核实物 |
| --- | --- | --- |
| T00 来源门 | 完成 | 原Reader、22原单元/25补读单元、raw、准确接受及隔离 |
| T01 有限采用 | 完成 | 无旧relationRef的合法旧关联、规范值摘要及兄弟保护 |
| T02 执行与存储 | 完成 | v33冻结、v28五文件实际发布，准确旧registry |
| T03 统一展示 | 完成 | JSON/Markdown/HTML同层，两端鼠标同itemRef |
| T04 首轮贯通 | 完成 | CLI发布、新JVM、原目录/图逐值守恒 |
| T05 通用合同 | 有限完成 | 三段资源、共享Schema及实际scripted请求/raw/保存；不称新Luna识别 |
| T06 分项消费 | 有限完成 | 27分项及15引文资格分别保存；未审不采用，坏叶隔离 |
| T07 追加历史 | 完成只读认证 | 原3+1、真实request/共享预算/终态对应；授权文字不生成新许可 |
| T08 完整有限交付 | 完成 | run151750b2、新JVM、实际HTML、47个不同直接检查、E01—E20处置 |

原目录与67图JSON、四修复、三对采用及七事实保持。恢复方法次数未直接埋点；FileRead、RSS和耗时分列，不关闭性能或全量语义。七个Java owner、四个资源为实际生产范围。父计划及其DEFER不因此关闭。

**目标：**第二层正式消费已有真实阅读和准确接受决定，分开普通关联、组成约束、条件用途与查看入口；不强制全局唯一父。

**架构：**在现有refinement、ReviewedComposition、Publisher/Reader和Presentation内增加有限新版本分支。保留原v27及contentParent，旧原答按原版认证，新层保存分项资格和来源；不是另建模型/执行/存储框架。

**技术：**Java17、现有Jackson/CanonicalJsonCodec/Schema/Provider、Maven/JUnit5、现有JS交互测试和本机浏览器。

**设计：**[通用薄详细设计](../modules/evidence-ontology/scoped-relation-refinement.md)。**父计划：**[现有八步计划](evidence-ontology-current-thin-production-implementation.md)的关系解释、补读交接、出口与正式贯通部分；本文件不覆盖父计划，不重开已完成项，不关闭其他DEFER。

**先行里程碑与完整合入：**先审阅并实施[单条真实旧关联的纵向子计划](evidence-ontology-single-legacy-association-implementation.md)，纳入四项实验保护后预计6—11有效工时，现已通过正式链路。该轮只采用一个已有主张；后继继续本页的通用阅读合同、分项卡/条件和历史消费，不因首轮收窄而删除。全部适用结论由[详细设计第11节E01—E20](../modules/evidence-ontology/scoped-relation-refinement.md#11实验结论完整合入及实施归属)逐项映射，已迁能力只做守恒。本页原13—21小时为合入前估计，更新总量见下表；执行框按当前实物逐项更新，未完成部分继续保留。首轮计入总量，不相加。

## 固定约束

- 复用现有证据、真实request/raw/response、原接受/隔离；不重跑395或背景2314，不重新分析源码。
- 新增模型调用预算0，包括开发/测试/审阅代理；scripted Provider不是业务识别。意外真实Provider请求必须在启动前拒绝。
- 四修复、三对采用、七事实、全部来源、旧条件/公式/顺序和WITHHELD保持；stock原3+1及其他目标历史不重置。
- 不按名称/表/业务关键词判父，不把本例ID、源单元编号、数组索引或人工判断写成生产规则。实际ID仅可存在于冻结夹具和预期结果。
- 生产来自正式源码/资源/构建产物，禁止tmp/workspace class覆盖；JUnit临时数据目录不等于生产二进制依赖。
- 不改三份历史绑定outer类及旧模板，不数组化contentParent，不开放SAME、不实现时间推理或全实例约束执行。
- plan-v20/config-v33、producer-v28、新scoped-relation合同族及output-policy-v27一次迁移；旧版本严格读取。
- 新plan只允许ADOPT_SAVED_READINGS和空tasks，不为Schema或版本变化重新阅读历史候选。
- 每个工作单元：直接反例失败→最小Java实现→相关检查通过→同步所属设计。重型验证串行，禁止全仓套件。

## Review Focus

1. 同一个对象有多个关联与入口仍保持同一身份；明确排他组成不因“多关联”而失效。对应任务二。
2. 旧整对象接受被后继叶隔离限制；新response不能继承旧接受，SOURCE_CHECKED不得升级ACCEPTED。对应任务二。
3. 只有旧最小关联可采用，而新完整关系卡部分错误时，正确关联不被丢弃，也不夹带新条件。对应任务二/三。
4. 当前基线已含reviewedComposition；删除旧层或退回旧目录可能丢四修复/七事实。对应任务三。
5. HTML扩展有内容而正式Reader丢字段、来源或状态；同端点不同操作/两仓角色被错误折叠。对应任务四/五。

## 六步概览与继续门

| 任务 | 输入→输出 | 通过条件 | 有效工时 |
| --- | --- | --- | ---: |
| 一 基线和采用正例预核 | 当前目录、旧接受、真实补读→冻结清单/允许差异/缺口 | 至少一个旧普通关联的准确原答/接受/来源可闭合；缺前置就停该采用，不造答案 | 0.5—1小时 |
| 二 通用合同和分项采用 | 真实/合成材料→封闭请求、定位、资格与有限投影 | 合法正例能采用，连续引文/值摘要/实际来源/条件与补文范围反例通过 | 6—10小时 |
| 三 正式执行与保存重开 | 有效分项→plan/config、五文件和新JVM读取 | 同一真实原答正式保存重开，具名追加历史不重置，失败不冒充成功 | 5—8小时 |
| 四 同结构展示 | 正式新层→JSON/Markdown/v6 HTML | 关联卡/入口来自正式结构，原图与正确明细不变，候选不伪装接受 | 1—2小时 |
| 五 有限正式验收 | 一次冻结范围→CLI发布/独立导出/守恒与计量 | 真实原答不改，四修复/三采用/七事实/来源保持，真实模型启动0 | 2—4小时 |
| 六 文档与交付 | 回执/差异→当前成熟度/HTML/Backlog | 逐项说明已接、候选、缺审阅/缺证，父计划其余义务不误关 | 纳入各任务 |

合计约**15—25有效工时**，含6—11小时先行里程碑，不叠算。比原13—21增加2—4小时，用于四项明确保护、补文实际消费及已有追加历史的认证反例；没有增加真实阅读、自动语义引擎或新绘图范围。全部是工程接线与验证，模型运行时间为0；不以估计承诺尚未实施的性能收益。首门后据真实合同差异更新，不重复实施已通过部分。

## 实验合入的完成口径

- E01—E20全部有[详细设计归属](../modules/evidence-ontology/scoped-relation-refinement.md#11实验结论完整合入及实施归属)和下面任务/直接反例；历史K01—K45/G01—G25以原总设计和迁移索引作已有机制回归，不重新展开几十项开发。
- 任务一先冻结旧正确结果，任务二/三将新合同与旧准确阅读分项消费，任务四/五正式导出验证；先行单关联通过后只补未完成部分，不重新跑相同任务。
- 源码审阅、模型原答、程序诊断和正式采用分开；新读出候选缺准确接受时保持候选，不能为了“全部合入”手写审阅后像。
- 实验没有证明的全局判同、全生命周期/算法或自动语义审定不被伪装成已验证功能；保留受限补读交接和明确未决。新增真实模型授权不由本计划产生。

## 任务一：冻结当前基线与有据正例

**文件：**更新本计划和`progress/scoped-relations-implementation.md`；运行配置、输入及回执留显式忽略目录，不改旧原件。

**输入：**正式v27 checkpoint/目录，已有四修复/三采用/七事实，本次旧boundary及supplemental实际请求/原答、接受/隔离，冻结来源及累计账本。

本批真实回归定位（仅夹具，不进入框架规则）：

- 正式基线run为`analysis-run:24dcad8571d824dd960b4f8ace0afb60d557fc7bd2795caec3857f1d4a86afa7`，目录SHA为`f877c43bf8eda3676aafcabbd95765fc33ad132e3fa2688286d230a0ce00bd1d`，执行前从配置指定store重新认证。
- 旧W/V、正式handoff和原账本从明确配置的保留模块根读取；不能扫描相邻目录找同名答案。原库存首轮FAILED没有response，仍是完整启动历史的一部分。
- 一次真实补读原答在本仓库忽略目录`.workspace/inventory-membership-supplemental-one-read-20261103/call/response.json`，SHA为`45219b6211709dbf3aa1d96eae4a16e8531d99f8854b88902cdbeed29554a4ce`。同目录raw/actual-request及对应审阅资格同时核，不单独接受response。
- 指定v6参考为保留模块根下`.workspace/ontology-zero-model-catalog-remediation-experiment-20261028/业务本体全景-v6目录与归属核对版.html`，本次只读核SHA为`44490c3c0ff5cc9ddf44eb2c0f29e1452f11b88c18df594cc3cd2fd51ee6c12b`。参考只用于交互与已审内容对照，不是待导入的业务数据。

**输出：**私有`baseline.json`、`answer-provenance.json`、`adoption-menu.json`、`allowed-diff.json`和`missing-prerequisites.json`。scope来自准确当前对象/已有关系，不扫描所有任务或取前395。

- [ ] 重读实际AGENTS、源码/资源版本与git status，核plan-v20/config-v33/producer-v28/output-policy-v27未被并行占用。
- [ ] 认证至少一条旧普通关联：原raw SHA、原准确接受位置、后继隔离、两端、来源单元及适用范围；不能只改状态作正例。旧relationRefs空时明确将新来源派生地址与旧原位置分开。
- [ ] 按E08/E10核规范值摘要、原manifest/sourceMap声明与实际消费及已有准确见证；不能改旧摘要/清单或扫描同名路径放行。按问题成员/操作核生命周期材料，不将当前库存清理借给序列号。
- [ ] 沿E20冻结当前已有属性/维度折叠、主单内容、四量/23增量/36见证等真实载荷和来源；历史605/146只是夹具参考，不反填当前计数或强迫新目录匹配旧数量。
- [ ] 核本次新PART_OF仍无接受决定；固定SOURCE_CHECKED与CANDIDATE边界，不补接受文件。
- [ ] 冻结四修复、三采用、七事实、条件/公式/有序路径、原raw/作者/版本和3+1账本。允许差异仅新来源/资格层、有据旧最小关联地址及详情入口。
- [ ] 先做材料差集与来源只读核查。没有真实正例或作者/前像不闭合时报告精确缺口，不继续堆采用代码；独立合同测试可以继续。

## 任务二：合同、连续原文和受保护分项采用

**生产文件：**

- 修改`src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyRefinementMaterial.java`。
- 修改同目录`OntologyReviewedComposition.java`，保留全部v1接口和行为。
- 新增`src/main/resources/prompts/evidence-ontology/scoped-relations-v1/{common,read,output}.zh.txt`，内容由详细设计第4节装配；不在这里预写业务结论。

**测试：**复用`OntologyReviewedCompositionTest`；新增同包`OntologyScopedRelationMaterialTest`和`OntologyScopedRelationAdoptionTest`。不新增生产测试专用入口。

**Interface：**`prepareScopedRelations(ObjectNode actualInput,ObjectNode sourceMap)`返回既有PreparedRead；`openScopedRelations(...)`返回内部VerifiedScopedRelations；有限纯投影从已认证current view、版本化历史输入、准确决定及VerifiedSourceTextSet生成scopedRelations。

- [ ] **RED：**先写`sourceCheckedClaimWithoutAcceptanceRemainsCandidate`、`acceptedLegacyAssociationWithoutRelationRefCanBeAdopted`、`laterLeafIsolationLimitsWholeObjectAcceptance`，在旧行为缺新分支时观察对应失败。
- [ ] **最小实现：**按原版本分别导入旧boundary和实际supplemental，保留完整raw，不做旧答添字段变新答。新对象/旧对象身份与原业务字段不变。
- [ ] **RED→GREEN：**`multipleAssociationsDoNotRequireOneParent`、`viewEntriesDoNotCloneIdentity`、`declaredExclusiveConstraintIsNotDropped`；使用非客户合成夹具，普通关系不被全局父规则拒绝，声明的排他范围不被抹掉。不因不同整体类型同时存在就假定实例冲突。
- [ ] **RED→GREEN：**`validSiblingSurvivesInvalidCitation`、`ambiguousQuoteDoesNotSelectFirstMatch`、`crlfRecoveryReturnsExactPhysicalSource`、`splicedXmlQuoteCannotBeNormalizedIntoProof`。只复用现有JSON/源码位置，不写通用解析器。
- [ ] **RED→GREEN：**`queryConditionCannotAttachToKnownSaveOperation`、`unknownOperationKeepsOnlyThatFacetCandidate`、`sameEndpointsDifferentRolesStayDistinct`。程序仅对明确操作绑定作判断，不把中文关键词当解释器。
- [ ] **RED→GREEN：**`canonicalValueDigestIsNotBareStringDigest`、`declaredAndConsumedSourceMapsMustHaveAuthenticatedBinding`、`lifecycleSupplementCannotLeakToAnotherObject`：复用Z的真实失败及W来源声明错填/实际消费见证，保留原件，不按方便的目录路径放行。
- [ ] **RED→GREEN：**`sourceConditionIsNotAutomaticallyCompositionConstraint`、`minimalAcceptedAssociationSurvivesUnreviewedRichCard`：V的13条件及E四处源审阅问题作带原位置/作者的夹具，新普通关系可成立而新增条件/当前物理位置/清理效果各自保候选或隔离；不得将夹具原因码写成通用业务规则。
- [ ] 捕获真实PreparedRead.request的提示、输入与Schema；经scripted Provider得到合成回答，并用既有原答捕获/私有保存路径保存。证明闭合同一合同，不把模拟业务称新Luna识别。
- [ ] 新提示三段依次为common＋read＋output；Schema共享定义，固定objectAssessments键由输入生成；未知/重复key及越界引用拒绝。不得出现本例对象ID、源码编号、固定父答案或四条人工隔离路径。
- [ ] **GREEN：**只跑本任务两新类及直接受影响旧类用例；同步详细设计中的实际接口/字段。原整对象接受不使新response自动通过。

计划命令（实施时在显式Java17/toolchains环境串行执行，本轮未运行）：

```bash
mvn -Dtest=OntologyScopedRelationMaterialTest,OntologyScopedRelationAdoptionTest,OntologyReviewedCompositionTest -DskipITs=true test
```

## 任务三：正式执行、版本门及独立重开

**生产文件：**

- `src/main/java/org/sourceanalysis/app/adapter/cli/OntologyConfiguredRuntime.java`
- `src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyCatalogPublisher.java`
- `src/main/java/org/sourceanalysis/app/runtime/OntologyArtifactReader.java`
- `src/main/java/org/sourceanalysis/app/artifact/AtomicCanonicalPublicationEngine.java`
- 新`src/main/resources/org/sourceanalysis/app/artifact/policies/output-policy-v27.json`及现有正式构建的资源注册；旧policy源字节不动。

**Interface：**新增类型化`publishScopedRelations(AnalysisRunId,ArtifactControls,OntologyReviewedComposition.VerifiedScopedRelations,ArtifactReference)`返回OntologyPublication。reader据同一`documentsScopedRelations(...)`核五文件及公开导出，不信保存的verified标签。

**测试：**扩展现有`OntologyReviewedCompositionPlanRuntimeTest`和`OntologyReviewedCompositionArtifactContractTest`；新增`adapter/cli/OntologyScopedRelationRuntimeIntegrationTest`、`runtime/OntologyScopedRelationReaderTest`。仅把当前确实缺的业务链路放进新测试；复用既有source/store夹具，不重造生产存储。

- [ ] **RED：**当前已有reviewedComposition的基线无法进入新受控分支，合法普通关联无法正式安装/重开；观察真实缺口，不通过删旧层使测试通过。
- [ ] **最小实现：**plan-v20/config-v33仅接受ADOPT_SAVED_READINGS和空tasks，绑定真实输入、sourceBasis、当前base、保护清单与版本摘要；延用现有命令，不添加另一套运行器。
- [ ] 按新producer/schema/policy保存原五文件；继承旧WITHHELD和语义状态，分开本次有效/候选/隔离计数。原raw留私有，公开结果不泄漏本机路径、预算或完整原答。
- [ ] **RED→GREEN：**`newScopedFilesCannotInstallAsV27`、`existingV27FactsSurviveNewPublication`、`missingOneFileFailsClosed`、`sourceOrReviewDriftIsRejectedBeforeExecution`。
- [ ] **RED→GREEN：**`scopedExecuteFailureReturnsNonzeroWithoutCheckpoint`、`inspectFailedScopedRunReportsFailureWithoutReexecuting`；沿现有Runtime修改新分支的真实退出/状态，旧当前纠正摘要和其他历史版本保持。
- [ ] **零调用历史认证：**已有一次具名补读的原grant/history/request/raw/共享预算与终态按准确引用封存。复用现有PrivateModelJobResultStore共享预算的只读检查，不复制实验CREATE_NEW旁账做新运行框架，不增加native第四轮或预占。原授权文本只能是历史材料，不能自签新派发权。没有既有规则可认证的授权锚时准确保留授权来源缺口，不把它改成新模型启动许可。
- [ ] **RED→GREEN：**`supplementalHistoryDoesNotResetNativeAttempts`、`savedSupplementCannotAuthorizeAnotherStart`、`unknownSupplementalStartCannotBeResent`；同稳定目标3+1原值保持，换版本/run/task不获额外次数。普通单关联采用不依赖未实现的未来追加启动API。
- [ ] **RED→GREEN：**`freshJvmReopensAdoptedAssociationAndCandidateScopes`、`newlyAdoptedRelationIsInFormalReadingIndex`：真实小型冻结source/store夹具经实际CLI准备/执行/发布，结束写进程后启动新Java17进程查询，核归属/候选/来源以及新旧记录统一索引。不能仅在同JVM关闭store或仅测反射parser就称独立重开；不能让新已采用关系只存在HTML而从正式读取消失。
- [ ] 同次基线认证结果复用，下一进程fresh认证；确认正常路径没有旧Importer/整树重放和客户工具调用。漂移仍拒绝，不靠跳来源换速度。
- [ ] **GREEN：**仅运行上述直接修改的四个测试类；旧v27读取仍通过。示例命令：

```bash
mvn -Dtest=OntologyReviewedCompositionPlanRuntimeTest,OntologyReviewedCompositionArtifactContractTest,OntologyScopedRelationRuntimeIntegrationTest,OntologyScopedRelationReaderTest -DskipITs=true test
```

## 任务四：正式结构统一导出

**生产文件：**`src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyReviewedCompositionPresentation.java`。不改OntologyCatalogRenderer、原模板或它们的历史摘要。

**Interface：**`scopedReading(ObjectNode)`返回ObjectNode，`scopedMarkdown(ObjectNode)`和`scopedHtml(ObjectNode)`返回String；均只消费正式新层。

**测试：**新增同包`OntologyScopedRelationPresentationTest`；按需扩展`src/test/js/ontology-business-view-v6-interaction.test.cjs`的当前直接交互，不重复全库网页测试。

- [ ] **RED：**同一已采用普通关联能在正式JSON查询却不能从HTML打开；新增分项被Markdown遗漏。先观察失败。
- [ ] **最小实现：**沿原v6追加同风格分项详情/入口和角色标识；目标来自正式结构，不出现固定业务ID。NEST无准确采用事实时只展示候选，不隐藏对象。
- [ ] **RED→GREEN：**`jsonMarkdownHtmlExposeTheSameQualifiedItems`、`legacyAssociationEntryDoesNotInventPartOf`、`unknownScopeCannotRedirectGraphEdges`、`originalDetailsAndDistinctParallelRelationsStayClickable`。
- [ ] 原67图节点/边、明细收纳、商品/仓库联系、调出/调入角色保持；本计划不声称新增全部SVG边。原鼠标命中与密集标签不借机重写。
- [ ] 新双向关联入口鼠标必须打开准确itemRef；旧“提供入库来源”误点相邻关系作为已知限制分别记录鼠标/键盘，不借键盘通过宣称全图鼠标通过，不为修展示改业务数据。
- [ ] 只跑新增Presentation类和直接修改JS用例；真实浏览器点击安排在下一任务，不按每条记录启动大Java。

## 任务五：真实有限范围正式验收

**输入：**首门冻结的当前目录、选中旧答/本次真实补读、原接受/隔离、源码及允许差异。不新增模型、不生成新业务答案或接受文件。

**一次冻结批次：**包括当前两个目标及保护基线；读取当前紧凑本体和必要出处，不准备395项。正常真实数据Java进程预算为3个：CLI start准备/冻结、execute发布、独立artifact/导出。若现有调用约束必须额外进程，执行前列用途；失败诊断另计，不隐瞒循环重跑。

- [ ] 通过正式`bin/source-analysis`先查看既有help核语法，再按当前配置生成命令回执；不在计划写一个尚不存在的CLI子命令。
- [ ] 实际start/execute使用现有已登录Provider配置但真实生成入口为拒调守卫；新增物理启动0，原预算/3+1账本逐项不变。把继承历史回答的调用数与本次0分开报告。
- [ ] 正式发布后结束执行JVM；第三个新JVM独立读取精确publication及artifact JSON/Markdown/HTML。保持完整认证，不以HTML字符串能打开替代正式Reader。
- [ ] 对四修复、三采用、七事实、raw/出处/原语义状态、原条件/操作顺序/公式/路径逐值守恒。新关系记录只允许采用表中有接受依据的最小普通关联，新增字段/组成缺审阅继续候选。
- [ ] 以指定v6和最近实验为可订正参考，实际点击对象属性/明细、旧关联入口、连接字段/约束/条件/动作/结果及四修复的准确详情；新入口鼠标须通过，旧SVG限制分账，全部图节点/边对照，不以截图/键盘代替鼠标检查。
- [ ] 记录每进程wall time、峰值RSS、材料/原答读取量、基线重开次数、原文/组织/提示/Schema字节和输出大小。只报本次操作，历史18秒/0.143415MB不是新性能成绩。
- [ ] 分别输出来源通过、结构通过、分项采用、语义未决、批次准入及缺口；同一记录只局部无效不令整批丢失。

## 任务六：交付和父计划回填

- [ ] 更新生产详细设计中的“已实现/设计目标”，保留旧W/V与一次追加的所有原件，实验人工因素不改写成程序已自动发现。
- [ ] 交付版本矩阵、七个主要落点的准确实际改动、直接测试回执、真实publication/独立重开、流程导出的单文件HTML、允许差异和来源守恒。
- [ ] 按E01—E20交付逐项“已迁实现/既有守恒/候选缺审阅/缺证/未验证能力”回执及真实消费者；不能只附实验HTML或把设计已合入说成生产已通过。Backlog保留序列号归属解释、组成条件适用性、新合同真实Luna语义、全局判同/生命周期/约束执行及原性能义务。只按本范围关闭条目，不关闭395全语义或父计划其他DEFER。
- [ ] 用户没有批准实施前，所有复选框保持未执行；没有真实调用，不能说“重新识别通过”。

## 完成判定

必须同时有合法零模型采用正例、候选正确保留、正式五文件及新JVM认证、同结构多出口、保护基线守恒、真实模型启动0。只有拒绝反例、私有函数GREEN或实验HTML可读都不足以完成。新语义缺审阅如实保留，不为完成计划手写答案。
