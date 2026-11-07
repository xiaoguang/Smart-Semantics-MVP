# 原子纠正实验机制迁入生产：薄实施与验证计划

> **For agentic workers:** 获生产实施授权后，使用superpowers:executing-plans逐项执行。本计划已获用户授权并完成有限实施；不据此启动新的真实、开发或审阅模型。每项按直接反例失败→最小Java修改→相关检查通过→同步设计推进。

**Goal:** 从现有正式v28及已发生的两组纠正/核对原答，前向重建已验证语义并一次正式发布，fresh重开与v6 HTML得到逻辑一致结果。

**Architecture:** 复用现有scoped refinement、冻结Reader、叶采用及五文件体系；增加有限保存pair读取、原子合同/来源恢复和准确采用，不新增运行框架。最新实验catalog与HTML只作对照，不能当生产输入。

**Tech Stack:** Java17、现有Jackson/Networknt Schema、JDK安全SAX、CanonicalJsonCodec、正式CLI及定向JUnit/scripted Provider；没有新依赖。

**Spec:** [生产详细设计第14节](../modules/evidence-ontology/scoped-relation-refinement.md#atomic-repair-production-migration)。属于[原父计划](evidence-ontology-current-thin-production-implementation.md)的纠正交接/阅读出口/正式贯通后继，以及[scoped父子计划](evidence-ontology-scoped-relations-implementation.md)E05/E07/E09/E12/E13的语义交接补齐；不覆盖已完成历史，也不自动关闭其他DEFER。

## 范围及排除

- 不重跑395项、JDT/前端/SQL分析或客户构建；不新增业务、开发、审阅模型或子代理调用。
- 只处理现有正式结果和这两组实际纠正/核对；不扩大其他旧回答格式或全局自动纠错。
- 原四修复、三采用、七事实、13原条件、23增量/36见证、原raw/来源/作者、公式/有序路径和WITHHELD保持；两轮实验已有14目标保持。
- 原3+1+2+2历史只读，不预占、seed、observe、finish，不换版本取得新额度。新增Provider访问是失败，不是可选降级。
- 不按名字、共表、同端点合并；不强制唯一父、不自动SAME、不推全生命周期，不把“未证组成”写成绝不组成。
- 不修改三份历史绑定outer、旧v6模板、公共Agent/CLI地址、第一层四kind、Provider、BusinessRefiner、预算Store、启动器或全局存储。
- 当前原S1—S3逐旧字符串资格方案不单独建设；本范围已有真实新原子答，直接消费准确新值与核对。只有未来确有旧字符串补资格需要才另行实施该兼容分支。

## 代码范围与版本

仅8个已有Java文件：

| 文件（均以`src/main/java/org/sourceanalysis/app/`为根） | 本轮职责 |
| --- | --- |
| `analysis/knowledge/OntologyRefinementMaterial.java` | 原子纠正/核对准备与统一解析，旧wire保留 |
| `analysis/knowledge/OntologyRefinementSourceMenu.java` | 已登记同源单元/方法/statement及行范围，不解释业务 |
| `analysis/knowledge/OntologyReviewedComposition.java` | 两类真实saved pair认证、准确寻址/复用、分项采用/替代、文档构造 |
| `adapter/cli/OntologyConfiguredRuntime.java` | 同一空任务采用分支、冻结/运行/查询及受控审阅来源 |
| `analysis/knowledge/OntologyCatalogPublisher.java` | 一次新版本五文件发布，复用已认证token |
| `runtime/OntologyArtifactReader.java` | 新版本fresh认证/重算、同结构三出口 |
| `artifact/AtomicCanonicalPublicationEngine.java` | 精确producer/schema/inventory门 |
| `analysis/knowledge/OntologyReviewedCompositionPresentation.java` | 新边界/分项/解释与状态统一展示，不改图几何 |

新增必要资源：`prompts/evidence-ontology/scoped-atomic-v1/{common,correct,check,output}.zh.txt`及`org/sourceanalysis/app/artifact/policies/output-policy-v28.json`。旧资源字节不改。若8文件外仍需改生产owner，先列具体读写缺口，不顺带扩展。

一次版本组合：plan-v21/config-v34；private input-v3/binding-v2/recipe-v3/view-v2；producer-v29及scoped五文件schema-v2。旧plan-v20/config-v33、producer-v28等严格分派。G0再查编号冲突后冻结整组；不分多轮连续升版。

## 六步及原规划工时（本轮已完成）

| 步骤 | 输入→处理→输出 | 验收门 | 工时 |
| --- | --- | --- | ---: |
| G0 真实输入及历史身份 | 正式v28、两组原答/核对/源/预算→准确依赖和允许差异 | 至少一个新真实正例能从原答定位；前次14菜单能前向重建，否则只报断点 | 0.5—1小时 |
| P1 原子材料与物理位置 | 既有语义/源单元→固定问题内陈述、位置菜单、统一合同 | 真正scripted Provider收到三段请求；原文按范围回取、越界拒绝 | 1.5—2.5小时 |
| P2 认证、复用与受保护采用 | 两组实际pair→准确记录、边界、补充解释、处置与替代 | 合法真实正例采用；错owner/坏叶隔离，正确复用保持 | 3—4.5小时 |
| P3 一次正式发布及重开 | 上述Verified→新冻结、五文件、fresh重算 | 真实CLI到新JVM贯通；旧v28仍读，意外Provider为0 | 3—4.5小时 |
| P4 统一正式出口 | 正式结构→JSON/Markdown/v6 HTML | 两边界及15分项来源可查，状态准确、原67图保持 | 1—1.5小时 |
| P5 真实累计验收 | 保存原答＋准确接受→正式实物与逻辑对照 | 完成下列守恒和点击；报实际耗时/RSS/读量 | 1—2小时 |

合计约**10—16有效工时，规划留量按11—17小时**；没有模型排队时间。估计不代表已通过；G0发现缺前置时停止对应采用，不继续扩代码碰运气。重型验证串行，不为每个记录重开。

## G0：只读核清真实交接

**输入：**正式run`151750b23e1633dc72644d8c609bcc3b4ee0d6ef9ec0f58b5ab728a2965a6545`，两个实验workspace的实际请求/raw/response/terminal、源描述及历史授权/预算。实际路径是操作者配置，不写生产常量。

**输出：**私有`scoped-repair-migration-preflight-v1`回执，含正式base引用/摘要、两种pair格式及依赖、源命名空间、原问题前像、历史地址对应、四原答摘要、许可采用范围与缺口。它不生成业务答案或接受决定。

- [x] 核正式base、旧正确结果及1,312项历史保全。分开“后续允许修改的8个源码/新资源”和“必须零字节变化的业务原件”；不能要求生产实现后所有旧代码SHA仍相同，也不能放宽原答/源保护。
- [x] 证明首轮3新关联/10分项/1解释及当前库存边界能从真实原答与核对重建，不信实验final catalog的ADOPTED字段。
- [x] 证明后继request的14条acceptedRecords逐项有前向结果，原地址/原值/来源可对应，不能按名称替代。
- [x] 当前库存边界原未入实验catalog，必须从首轮真实issue接受恢复；序列号边界从后继原子接受恢复。缺源/缺角色/有冲突明确报告，不手写前像或accepted。
- [x] 两组历史依赖、3+1+2+2、同cohort预算与unknown状态准确，新增派发为0。不能用仅适配native logicalKey的Store方法验证requestKey形式的历史追加。
- [x] 核版本编号、正式Java17/构建产物及历史资源摘要；不使用workspace/tmp class覆盖，不为测试重跑源分析。

G0不过，不实施P2采用分支。独立的小型合同检查可以继续，不能用合成正例冒充真实交接已具备。

## P1：原子材料和源码位置（A01/A02）

**拟新增Interface：**

- `OntologyRefinementSourceMenu.compileAtomicUnits(VerifiedSourceTextSet, ArrayNode registeredUnits): ObjectNode`，返回有限代码单元/物理范围与绑定摘要；不接受任意文件路径或开发者标记的业务用途。
- `OntologyRefinementMaterial.prepareScopedAtomicCorrection(ObjectNode input,ObjectNode sourceMap): PreparedRead`。
- `prepareScopedAtomicReview(ObjectNode input,ObjectNode sourceMap): PreparedRead`。
- `parseScopedAtomic(PreparedRead,ImmutableBytes): ObjectNode`，由实际Schema/版本分派，保留旧parseScopedRelations行为。

**测试位置：**扩展`analysis/knowledge/OntologyScopedRelationMaterialTest.java`；新增同包`OntologyScopedAtomicSourceMenuTest.java`（当前没有独立SourceMenuTest）。复用`OntologyBusinessRefinerTest`的scripted Provider/原答捕获夹具，不改Refiner生产代码。

- [x] RED `nestedItemsNeedNoLocalKeyTable`、`reuseCarriesOnlyExactRecordRef`、`boundaryIsAnIndependentStatement`，旧v1不接受新形状，证明新门真实缺失。
- [x] 最小实现上述接口及三段资源：共同＋纠正/核对＋输出。模型提供业务陈述与所选范围，程序产生地址和原文；不预填父对象/字段答案。
- [x] `twoStatementsWithSameTextRemainAddressable`：列表与计数SQL相同短句可分定位；`crossStatementRangeRejected`、`crlfAndUtf16RangesPreserveBytes`、`sourceHashDriftRejected`。
- [ ] **后续新派发才实施：** 按问题再缩小owner菜单。本轮只用准确已采用关系枚举及subject端点硬检查，不按名称/唯一父；坏owner隔离已验证。此项不改变已发生四原答，也不在ADOPT_SAVED_READINGS里伪称经过新模型实测。
- [x] scripted Provider实际捕获PreparedRead请求、解析并保存模拟原答。历史真实回答只按其当时实际Schema读，不改为新Schema声称兼容。
- [x] GREEN只运行新增方法和直接覆盖旧v1回归；同步详细设计。两种真实新增派发均不在本轮运行。

## P2：真实saved pair认证及采用（A03—A09）

**生产位置：**仅`OntologyReviewedComposition.java`，复用既有VerifiedScopedRelations及私有source/transport/check门。

**拟新增内部处理：**`projectSavedRepairs(ObjectNode current,ObjectNode input,VerifiedSourceTextSet sources,ObjectNode expectedReviewJobs): ObjectNode`及格式私有adapter；新增有限工厂`openScopedRepairs(OntologyArtifactReader,AnalysisRunId,AnalysisRunOutput,ObjectNode input,VerifiedSourceTextSet,ObjectNode expectedReviewJobs,String expectedBaseSha): VerifiedScopedRelations`。旧openScopedRelations/单作者不改；外部不能自构造Verified token。

**测试位置：**扩展`OntologyScopedRelationFacetTest`、`OntologyScopedRelationHistoryTest`、`OntologyScopedRelationAdoptionTest`，只新增直接缺口，不重建旧测试。

- [x] RED `realSavedAtomicShapeCannotBeConsumedAsLegacyV1`，证明不能把新payload塞旧格式。
- [x] 认证raw/response、真实terminal、proposal、实际Schema、源namespace、角色范围及对象前像。`reviewerStringWithoutReviewJobRejected`、`wrongProposalOrSourceRejected`、`sameGenerationCannotReviewItself`、`foreignIssueDecisionRejected`。
- [x] 首轮只读adapter按原规则处理双层决定及失败；后继仅用atomicReviews＋真实覆盖缺口。`reversedPairInputUsesDeclaredDependencies`、`missingPairOrCycleRejected`；不建首轮旧wire的新生成器。
- [x] `exactHistoricalAddressHasOriginWitness`、`sameAliasDifferentOriginRejected`、`acceptedMenuMustMatchFoldedPrefix`；不得导入最终HTML或final catalog补映射。
- [x] 原子地址来自实际raw位置，取文后值另记摘要。`rawAndHydratedDigestAreNotInterchanged`；已有复用不复制记录、不改原作者。
- [x] `acceptedBoundarySurvivesUnrelatedRejectedQuery`、`wrongOwnerExtraDoesNotUndoCorrectReuse`、`requiredRejectedLeafLeavesCoverageGap`、`emptyAnswerDoesNotResolveIssue`。覆盖缺口必须有原题片段，程序不靠中文猜业务充分性。
- [x] `boundedIndependentDecisionIsNotGlobalNoComposition`、`multipleAssociationsDoNotSelectAParent`、`sameEndpointsDifferentRolesRemainDistinct`，复用员工/项目与设备/机构反例并改名/置换ID。
- [x] 准确旧候选替代/历史保存及幂等；两边界、1解释入结构。`repeatedAdoptionIsIdempotent`、`resolvedCandidateDoesNotDeleteAdoptedSibling`。
- [x] `savedTwoPairsDoNotGrantNewStarts`：原3+1+2+2与共享记录不变；失败/unknown不重发。只读认证，不改预算Store。
- [x] GREEN后写逐目标来源及差异回执，不据此称正式Publisher/Reader已通过。

## P3：冻结、一次发布及fresh Reader（A10/A11）

**生产位置：**Runtime、Publisher、ArtifactReader、AtomicCanonicalPublicationEngine及新policy。沿现有空tasks的ADOPT_SAVED_READINGS，8文件外不扩展。

**测试位置：**扩展`OntologyScopedRelationPlanRuntimeTest`、`OntologyScopedRelationArtifactContractTest`；新增`adapter/cli/OntologyScopedAtomicReplayIntegrationTest.java`补真实业务链，而不是再加metadata-only测试。

- [x] RED新plan-v21/config-v34/input-v3不能进入现旧v20/v33门；确认错误kind、版本混搭、任一文件/来源/角色漂移在正式分支被拒。
- [x] Runtime准备冻结actual saved pairs、issue/源范围与资源摘要。plan-v21的expectedReviewJobs逐pair绑定真实纠正/核对请求和issue范围；binding-v2保review bundle及来源摘要，不能用单个旧expectedReviewAuthor替代两个实际作者。仅生成一次认证上下文，不逐atom恢复base。新请求预算0、tasks=[]；失败返回非零且无成功checkpoint。
- [x] 原字节封存私有input/frozen，不仅记录外部文件路径；`freshReadUsesFrozenBytesWithoutExperimentDirectory`、`historicalLauncherNeverExecutes`。移开隔离夹具原输入目录后仍能fresh重开，原共享真实目录不移动；正式源码认证照常执行。
- [x] Publisher由`verified`取得producer/recipe及同一五文件生成结果，旧v28不变；Atomic精确登记v29＋五文件v2，旧policy字节不改。
- [x] Reader新增v29分派和v2绑定，fresh重新认证4原答及必要源并重算五文件，不信保存的verified/ADOPTED标签。`savedAdoptedFlagWithoutProofRejected`、`changedEvidenceAfterPublishRejected`。
- [x] `formalCliPublishesBothSavedPairsWithoutProvider`，关闭writer后新JVM查询，核两边界、15新采用分项、1解释和旧采用；旧v28独立读取保持。
- [x] 记录基线实际重开次数/读量。旧Reader必须核前置时保留并单列，不用“设计要求零”替代实测，不顺带进行全局存储重构。

## P4：统一查询与v6展示（A07/A12）

**生产位置：**`OntologyReviewedCompositionPresentation.java`；保留现有Renderer和v6模板字节。

**测试位置：**扩展`OntologyScopedRelationPresentationTest.java`。如需脚本反例，只把实际新scoped脚本纳入`src/test/js/ontology-business-view-v6-interaction.test.cjs`对应检查；旧模板脚本本身不修改。

- [x] RED `adoptedFacetTextAndStatusAgreeAcrossOutputs`，证明当前固定“尚未采用”文案和不显示text的问题。
- [x] v2 JSON/Markdown/HTML读取同一边界/分项/解释/替代结构，准确地址进index；v1仍按旧版本读取。
- [x] `twoBoundaryDecisionsAreInCatalogAndReadingIndex`、`explanationSupplementDoesNotOverwriteOldAssociation`、`retiredClaimVisibleOnlyAsHistory`。
- [x] 逐对象点击属性/明细、已有与新分项入口、正确SQL/方法依据；并行关系仍点中各自地址。原六类箭头、67图JSON/有序路径、商品/仓库联系保持。
- [x] 不用键盘替代鼠标验收；不把DOM拼入的业务文字作为输入。不顺带修旧密集SVG几何。

## P5：正式累计验收与交付

**输入：**正式v28＋已认证4原答及真实review；**对照：**两轮实验的原件、采用回执和最终HTML，不是HTML业务JSON导入。

- [x] 分层保护代码允许变更与业务原件：源码实现可按本计划变化，旧源码快照/原答/配置/资源/预算和业务结果不能被改摘要放行。
- [x] 先相关直接测试，重型串行。以已配置Java17/toolchain执行：

```bash
mvn -Dtest=OntologyScopedRelationMaterialTest,OntologyScopedAtomicSourceMenuTest -DskipITs=true test
mvn -Dtest=OntologyScopedRelationFacetTest,OntologyScopedRelationHistoryTest,OntologyScopedRelationAdoptionTest -DskipITs=true test
mvn -Dtest=OntologyScopedRelationPlanRuntimeTest,OntologyScopedRelationArtifactContractTest,OntologyScopedAtomicReplayIntegrationTest,OntologyScopedRelationPresentationTest -DskipITs=true test
```

只在所属任务完成时运行对应组，后续无新修改不重复扩跑。无关testCompile失败如实报告，不扩大修其他模块、不靠tmp class冒充正式构建。

- [x] 正式新构建产物经原启动器执行，操作者配置绝对路径，不在框架写客户路径：

```bash
bin/source-analysis --config "$TASK_CONFIG" start --target ontology-refinement --refinement-plan "$TASK_PLAN" --format json
bin/source-analysis --config "$TASK_CONFIG" execute-step --target ontology-refinement --run "$TASK_RUN" --refinement-plan "$TASK_PLAN" --format json
bin/source-analysis --config "$TASK_CONFIG" artifact --run "$TASK_RUN" --key ONTOLOGY_VIEW_HTML --max-bytes 16777216 > "$TASK_HTML"
```

`TASK_RUN`来自本次真实start结果。共3个正常真实数据Java进程；原cmd stdout artifact确实输出contentUtf8。fresh HTML命令内部须完成五文件认证，不另启动395或逐记录查询进程。若确需额外JSON导出第4进程，先列用途并单计。

- [x] 核正式结果从真实4原答前向推导：3新增关联、15新采用分项、1解释、2边界及13原问题处置逻辑一致；数量只用于本夹具。新地址/元数据可不同但须有准确来源映射；错误增量不能因数量匹配放行。
- [x] 原四修复、三采用、七事实、13条件、23/36、有序路径/公式、原对象/属性/明细及全部非目标业务逐值保持。两条错owner继续隔离；不改原模型文字或给旧答补字段。
- [x] 新增真实模型启动、预算写入及395派发均0；历史4次调用与原3+1单列。两次实验均非新正式调用。
- [x] 实际鼠标查看两个边界、5新分项、前10分项逐条核对及旧解释；原67图逐JSON保持，不把抽核写成全图语义重新验收。
- [x] 记录各进程wall/RSS/读取字节、实际基线重开与旧链恢复次数。没有埋点则报未测，不从文件字节推Java堆，不预先承诺降多少GB。
- [x] 交付正式五文件、fresh回执、逻辑/来源对照、可转发单文件HTML、实际计量与剩余Backlog；工程、历史真实审阅复现和全业务正确分别报告。

## 不作为本轮完成条件

新的真实纠正自动调度、自动诊断/补问、全局判同、单位币种比较、完整生命周期/算法证明、唯一父推理、全局存储重构和全395新阅读。Provider/模型能力仍有局部错误，机制必须拒绝坏叶并保正确结果，不能宣称实验使模型零错误。

本计划G0—P5的保存原答迁入已完成，新增业务和开发模型均0。实际依据为正式发布、新JVM重开、守恒及鼠标实物，见[交付](../reviews/evidence-ontology-atomic-repair-production-delivery-20261104.md)。上列测试名是覆盖意图，实际JUnit方法、直接日志及边界以交付回执为准；不声称新真实派发或全部业务语义已正确。

## 完成回执与保留项

| 工作单元 | 实际状态 | 实物 |
| --- | --- | --- |
| G0 | 完成 | 正式v28、四原答、原问题来源、14条前向菜单及只读历史预核 |
| P1 | 完成有限合同 | 代码单元/范围、封闭原子输入输出、实际scripted请求及原答捕获；不开放新派发 |
| P2 | 完成 | 两组真实原答重建，两个边界、15分项、解释和13原问题处置；坏额外项隔离 |
| P3 | 完成 | producer-v29五文件一次成功发布，旧v28保留；首次安全门失败另存 |
| P4 | 完成 | 三出口函数同结构，既定模板详情可点，67图JSON保持 |
| P5 | 完成 | 新JVM实际HTML、来源/结果守恒、21项鼠标记录、JFR及进程计量 |

正常正式链路3个数据JVM；首次失败分支另计2个，JFR汇总工具另计1个轻量JVM。计量工具第一次被沙箱拒绝时未重跑同一准备，保留缺测；不隐去失败次数。最后三个正常进程耗时37.09/40.49/43.31秒、峰值RSS1.09/1.35/1.49GB。旧链每阶段累计Java读取约3.71GB，精确Reader方法调用数未测，保持backlog，不通过少核来源声称性能完成。

原S1—S3旧字符串资格分支与旧双票新生成器不建设；首轮只读兼容。逐问题owner菜单进一步收窄、新真实自动派发、全局判同、单位/币种、完整生命周期/算法证明仍按原边界保留。父计划和历史实验不被覆盖。
