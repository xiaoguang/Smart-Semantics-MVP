# 正常生产第二层阅读闭环：薄实施与真实验证计划

> S0—S5有限实施及真实验收完成，见[正式交付](../reviews/evidence-ontology-live-second-layer-production-delivery-20261104.md)。Java17正式编译、85项直接检查、新Luna阅读/纠正/核对、正式发布、新JVM及实际点击均有实物；10次首批额度已用完。真实补文没有触发，其他类别全语义及原父计划未决不自动关闭。

**Goal：**从现有第一版本体及当前有效决定出发，正式执行第二层新阅读、定向补文、最多三轮局部纠正、独立核对和受保护采用，并由新JVM导出业务图。

**Architecture：**在原refinement目标和现有执行器/Refiner增加有限live协议分支；复用Provider、任务池、原答Store、共享预算及稳定目标三次账本。旧保存原答分支严格保留，不新建运行框架，不扩写整套第一层合同。

**Tech Stack：**现有Java17、Jackson/Networknt Schema、Canonical Store、Frozen Reader、安全SAX和JUnit；不新增依赖。

**Spec：**[生产详细设计第15节](../modules/evidence-ontology/scoped-relation-refinement.md#live-second-layer-production)。属于[父计划](evidence-ontology-current-thin-production-implementation.md)补读/纠正交接及正式贯通的后继，不覆盖[已完成v29迁入](evidence-ontology-atomic-repair-production-migration.md)。

## 一、固定边界和判断标准

- 不重跑395项、不重新分析源码、不展开2314项；第一层结果作为输入，不作为新调用任务表。
- 当前v29及四条修复、三对采用、七条组成事实、所有raw/来源/历史额度为保护基线；最新结果不能退回旧v28替代。
- 不写业务名称、对象ID、预期父对象或正确后像进生产规则；不同业务用同一机制。
- 新调用使用既定Luna/low/fast和已登录ChatGPT Provider，不换强模型；并发不超过原共享/账户限额，首批最多6，稳定且合法才可按既有上限到8。
- 所有物理启动计入原共享池，不能因版本/新run重置；同一纠正目标最多三次，旧三次和追加历史只读认证。未知STARTED不重发。
- 本阶段写文档不等于调用授权；后续实施批准后按冻结范围执行，不再逐条重复确认。预算不足或目标历史耗尽时，停止该目标并报告，不另造授权/预算池。
- 只运行新增或直接覆盖修改的测试；重型编译、大数据CLI和性能计量串行。现有无关testCompile失败不顺带修。
- 不改三份历史绑定outer、旧模板、Provider实现、预算预约语义或公共Agent。13个计划owner复用；实际额外接通原Store的只读已完成启动认证，避免伪造完成收据，不增加预算池。相对本轮起点实际修改9个生产类，见交付差异表。

**验收分开：**旧答迁入已通过；新协议工程通过；真实新调用通过；新业务结论有据；全范围语义正确。前三者不能互相替代。

## 二、修改位置和职责

以下均位于`src/main/java/org/sourceanalysis/app/`，是计划位置，不是已修改事实。

| 位置 | 最薄职责 |
| --- | --- |
| `adapter/cli/OntologyConfiguredRuntime.java` | 新plan/config的范围、模型/预算冻结，原CLI调用与安全JSON摘要 |
| `runtime/OntologyRefinementExecutionContext.java` | 已核scope及live任务上下文，不复制完整历史 |
| `runtime/PersistedOntologyRunExecutor.java` | 调用同一live Loop与原任务池；不复制阶段逻辑到CLI |
| `analysis/knowledge/OntologyRefinementMaterial.java` | READ/CORRECT/CHECK新合同、三段提示、准确解析 |
| `analysis/knowledge/OntologyRefinementSourceMenu.java` | 同源受限补文及物理范围菜单，复用Frozen Reader/SAX |
| `analysis/knowledge/OntologyBusinessRefiner.java` | 新协议真实调用入口，复用call、raw捕获、journal、预算及并发 |
| `analysis/knowledge/OntologyRecordCorrectionLoop.java` | 有界READ/CHECK/CORRECT组织、稳定目标三轮、独立分项继续 |
| `analysis/knowledge/OntologyReviewedComposition.java` | native真实原答/核对认证、覆盖判断及分项采用 |
| `analysis/knowledge/OntologyRefinementOverlay.java` | 已认证有限派生修订及正确兄弟保护，不自动SAME |
| `analysis/knowledge/OntologyCatalogPublisher.java` | 一次累计五文件发布及准确执行/语义状态 |
| `runtime/OntologyArtifactReader.java` | 第一版本体/当前scope认证，fresh重算与原生调用来源读取 |
| `artifact/AtomicCanonicalPublicationEngine.java` | 新producer和五文件版本门 |
| `analysis/knowledge/OntologyReviewedCompositionPresentation.java` | 正式边界、分项、来源和状态的统一出口；旧v6外层保持 |

必要资源：`prompts/evidence-ontology/scoped-live-v1/{common,read,correct,check,output}.zh.txt`及`output-policy-v29.json`；旧资源字节不变。Skill后续修改`skills/source-analysis/references/ontology-analysis.md`，只解释实际命令和状态，不让Skill生成来源证明。初始不新增顶层执行类。

## 三、六步实施与预计工时

| 步骤 | 输入→输出 | 继续门槛 | 有效工时 |
| --- | --- | --- | ---: |
| S0 核清真实范围和合法目标 | 第一层、当前v29、原答/源/账本→准确范围、问题、保护与合法额度回执 | 真实记录可寻址，同源且有可执行正例；否则只报断点 | 0.5—1小时 |
| S1 接通范围、合同及正式派发 | VerifiedLiveScope/固定问题→真实READ/CORRECT/CHECK请求和原生日志 | 新入口真正使用既有Provider调用路径；旧BUILD/PATCH仍严格 | 3—5小时 |
| S2 接通补文和三轮闭环 | 新候选/真实错误/菜单→补文回执、有界新调用及分项结论 | 不恢复全库，不串条件；三次/未知STARTED/额度守恒 | 4—6小时 |
| S3 接通核对采用、发布和fresh | native原答/核对/前像→正式派生决定及五文件 | 新真实收据可采用，不需要改写成实验格式；独立重建通过 | 3—5小时 |
| S4 CLI、Skill和展示检查 | 实际阶段/结果→可解释JSON及v6详情 | 执行/合同/采用/准入分开；查询不重建材料；正确图和来源保持 | 1—2小时 |
| S5 真实有限复测和交付 | 正式产物及合法样本→新Luna原答、采用、fresh、HTML与守恒 | 新READ/核对和真实错误纠正均有新物理调用证据 | 2—4小时 |

合计约**14—23有效工时**；模型与排队另计。数量少不等于只改提示词：真实日志与采用格式、预算继承及独立重开都必须闭合。S0完成后依据实际资料更新估计；不把整个框架的判同、完整算法和存储重构算入本轮。

### S0：真实来源与目标门

**输入：**正式第一层语义检查点、当前v29、已保存第一层/第二层原答、准确采用/隔离、冻结源码菜单、原共享预算和稳定目标历史。

**输出：**私有范围回执，列`firstOntologyCheckpoint/currentViewCheckpoint/sourceBasis/selectedRecordRefs/dependencyRefs/issueAnchors/protectedRefs/historyRefs/remainingBudget`及缺口。引用由Reader认证；旧实验最终HTML、adopted-catalog只作对照，不作为语义输入。

- [x] 用实际Reader签发一条具体记录的当前值、原始锚及同源出处；证明第一层记录到当前派生记录的映射，不按名称配对。
- [x] 从既有错误候选选一个额度合法的真实纠正正例，并登记另一业务范围；不预写正确后像。已耗尽的库存/财务目标不能换名重新选成新目标。
- [x] 区分明确缺源码、已有源码但未选、已有依据但未审阅及超出修改支持；若没有可核原始身份/剩余额度，停止对应实跑门。
- [x] 核当前版本占用、正式Java17/classpath及受保护原件摘要；保存最小来源闭包、源文与旧链认证读取量基线。
- [x] 冻结后续新调用上限和任务范围，不把395写成框架常数，也不把395清单重新发给模型。

这一步不需要生产修改或模型调用；读不到正例不继续扩执行代码碰运气。

### S1：新协议真实派发

**文件：**Runtime、ExecutionContext、PersistedExecutor、Material、BusinessRefiner；新提示资源。详细拟增Interface见设计15.9。

**输入：**Reader生成的VerifiedLiveScope、固定业务问题、所选第一版本体/当前接受项和必要出处。

**输出：**有准确scope/stage/模型/Schema/材料指纹的PreparedRead、原生request/started/raw/outcome；回应按问题覆盖，不需要开发者换格式。

**测试：**扩展`OntologyScopedRelationMaterialTest`、`OntologyBusinessRefinerTest`、`OntologyScopedRelationPlanRuntimeTest`，新建一个贯通测试`adapter/cli/OntologyScopedLiveReadingIntegrationTest.java`，不另造测试Provider框架。

- [x] RED：现有BUILD/PATCH限制确实拒绝新stage；v21空任务分支不能伪装新阅读；补新scope及native stage反例。
- [x] 在新版本中生成READ/CORRECT/CHECK封闭合同；选中属性、规则、量/指标和维度必须得到保留、提案或准确缺口。未支持修改不能静默遗漏。
- [x] 给Refiner增加有限新入口，复用真实call/raw保存/预算，不另建launcher、不改旧分派或把CHECK写成BUILD。
- [x] 模拟Provider捕获**实际**请求：共同＋当前阶段＋输出三段、正文一次、提案一次；模型不读私有prepared包/全局诊断台账。
- [x] 验证漏问题、重复/额外键、错类别、跨scope、错误raw/Schema和输入漂移拒绝；原始raw在解析失败时仍保存。
- [x] GREEN后同步设计；记录真实请求总MB/字符及Schema大小。此门仍不是新Luna验证。

### S2：补文与有界局部纠正

**文件：**SourceMenu、CorrectionLoop、ExecutionContext/PersistedExecutor的直接接点。

**输入：**准确NEEDS_SOURCE或CHECK拒绝、当前目标前像、允许面向/正确兄弟、历史及同源菜单。

**输出：**SupplementReceipt、准确目标的CORRECT/CHECK、逐问题有效/未决状态和真实物理启动数。

**测试：**扩展`OntologyScopedAtomicSourceMenuTest`、`OntologyRecordCorrectionLoopTest`及已有`PrivateOntologyReadingBudgetTest`直接相关用例。先确认实际测试方法及夹具可复用，禁止全仓套件。

- [x] RED：补文选择跨版本/其他对象操作、同一句在不同SQL单元未消歧、第四次/换run/未知STARTED；正确兄弟被错误兄弟抹掉。
- [x] 复用Frozen Reader取已有菜单允许正文/依赖，补前后摘要可核；连续范围由程序回取，不让模型重抄引文。
- [x] 复用同一Loop和预算原语，真实错误含准确目标及允许改动；每个候选只有一次独立CHECK，拒绝项只影响自身及真实依赖。
- [x] 区分缺证与反证：没有组成依据不能自动写永不组成；查询条件不能借给保存/删除，调出/调入角色不能混用。
- [x] 原三次和追加历史不seed成新池；CORRECT型READ同样计三次槽；READ/CHECK及失败都计共享总额，未知STARTED不重发。
- [x] GREEN：目标耗尽仍能采用已存在的合法接受，不会为“采用”准备下一轮；源缺失明确保留，独立任务继续。

### S3：真实原生日志到采用、五文件与fresh

**文件：**Composition、Overlay、Publisher、ArtifactReader、Atomic及新policy。

**输入：**真实native请求及raw/outcome、独立CHECK、准确第一层/当前前像、来源、权限、保护和额度证据。

**输出：**新的VerifiedScoped结果、分项接受/拒绝/缺口、具名替代回执、正式五文件；新JVM能从这些证据重建相同业务结果。

**测试：**扩展`OntologyScopedRelationAdoptionTest`、`OntologyScopedRelationArtifactContractTest`、新LiveReadingIntegrationTest；复用v29真实错owner和公开安全门反例。

- [x] RED：正式started被旧实验适配拒绝；将旧答或自报reviewer塞成新调用；相同job自审；篡改proposal/atoms/原问题前像；无接受修改旧结果。
- [x] 新增native认证适配，直接读取正式Store，不改历史wire，不让操作者转换收据；CHECK来源从实际job及冻结前置导出。
- [x] 编译准确已接受的有限派生决定；原第一版、原答及正确兄弟不改；类型/范围/公式不支持时保候选，不能绕进通用JSON Patch或SAME。
- [x] Publisher、Reader及Atomic同步新版本；覆盖原公开安全门，完整raw/策略/私有路径不进入公开catalog/HTML。
- [x] 原生采用及Store小夹具覆盖漂移反例；关闭writer后的新JVM门由真实正式发布结果验证，不另外建设一套大数据夹具。状态标签不能替代认证。
- [x] 实际发布与新进程的真实新调用验证统一在S5计数，不为每个记录重开或重复发布同一地址。

### S4：CLI、Skill及统一业务图

**文件：**Runtime、Presentation、Skill引用文档及实际相关Renderer测试；旧Renderer outer及v6模板不改。

**输入：**正式stage/job引用、采用及未决结果、既有业务图。

**输出：**能解释当前阶段的结构化摘要、准确下一步引用、同结构JSON/Markdown/HTML。

**测试：**扩展`OntologyScopedRelationPresentationTest`、`SourceAnalysisCliCommandResultTest`及LiveReadingIntegrationTest。

- [x] RED：新读取却显示继承COMPUTATION；FAILED退出成功；原生job未结束却显示已采用；查询触发Provider/全量准备；详情仍硬编码未采用。
- [x] 显示本次READ/CORRECT/CHECK、实际启动/复用/阻断、局部接受与继承准入；正确失败退出，原因能独立读取。
- [x] Skill沿原命令传准确检查点与受限菜单；不能手填source proof、accepted或预期父归属。
- [x] 新接受项在统一详情可查：对象属性/明细；关系字段、条件、约束、动作和结果。新组成与显示收纳分别授权，不因为有边就改父对象。
- [x] 原六类箭头及非目标图边保持，实际鼠标点中准确关系；不能用键盘检查代替鼠标，也不顺带重做SVG布局。

### S5：真实Luna有限复测、正式交付

**输入：**S0合法目标、S1—S4正式构建、原共享预算。旧答仅作来源与逻辑对照；不作新请求精确复用，不注入人工后像或实验最终图。

**输出：**新请求/raw/终态、定向补文、独立核对、采用、正式发布、新进程重开、实际HTML及差异报告。

- [x] G2a：正式CLI执行新的READ和独立CHECK，确认真实Provider、运行身份、start/observed/terminal及计账；有旧答不允许跳过本门新调用。
- [x] G2b：从G0已认证真实错误触发新的CORRECT和独立CHECK，至少一个有据修订能真正采用。没有真实错误或额度不足时该门未通过，不制造错误、不用回放/scripted代替。
- [x] 对实际NEEDS_SOURCE用同源Reader定向补文。若本轮没有真实缺文触发，报告实际补文0；直接反例通过不等于真实补文子门已实跑。
- [x] 核心成立后处理另一个业务范围，仍在原证据及冻结菜单内；验证没有采购/库存/付款名称规则，不能用同一业务换几个ID宣称语义跨系统通过。
- [x] 正常新调用预计4—6次、首批硬上限10：READ/CHECK两次＋最多三轮CORRECT/CHECK六次＋跨业务READ/CHECK两次。所有失败启动均计账，实际清单由S0确定；不得另开补问池。
- [x] 达上限、三轮耗尽或机制阻断时保留准确已接受结果和未决；停止受影响派发并定位。不能一边宣称完成，一边无上限追加修复。
- [x] 通过唯一CLI准备→执行/一次累计发布→新JVM artifact导出。正常大数据目标3个Java进程，额外失败诊断单列；不按每次模型调用起大Java。
- [x] 原v6为内容/交互参考，用源码逻辑裁决新旧结论：一致、有据改进、确认回退、未解决。不要求文字/编号/记录数量相等；保护结果只允许计划明确的目标差异。
- [x] 实际鼠标检查单据属性与明细、关系字段/条件/动作/结果及来源；单文件HTML必须由正式新结果导出，不能导出后手工拼回旧图。
- [x] 报每阶段输入/Schema/输出实际MB、耗时、峰值RSS、Java读取量、实际Provider启动、原预算增量及旧链读取；不以新语义包小声称旧Reader性能问题已解决。

## 四、版本与文件合同

字段纵向实际冻结为plan-v22/config-v35、producer-v30、`ontology-scoped-reading-input-v1`、binding-v3/recipe-v4/view-v3、五文件v3及output-policy-v29；使用v2材料/回答。完整有限分支另冻plan-v23/config-v36、producer-v31、input-v2、binding-v4/recipe-v5/view-v4、五文件v4及output-policy-v30，使用v3材料/回答与scoped-live-v2五份提示。两者均实际发布、fresh；旧原答和资源不改字节，不能把新载荷塞入旧合同。

新计划`mode=READ_REVIEW_ADOPT`不是空任务ADOPT_SAVED_READINGS。未来response SHA在收到真实回答后绑定，不能由操作者预先填写；CHECK原生job明确依赖真实proposal。新公开版本只通过同一Publisher/Reader/Atomic安装门，原文件地址和公共CLI不变。

旧四原答消费没有被废弃：继续读取原实验格式用于历史认证。新正式流程不输出这种实验格式，也不要求再运行实验脚本。历史已完成计划不改状态；新分支不能通过改旧摘要或复制旧class放行。

## 五、重点反例与不扩大事项

新增测试名称均是**计划名称**，不是已存在或已通过声明。每项先在对应真实Interface重现RED，再改该owner，不一次写完所有测试/实现后补“预期失败”记录。

| 工作单元 | 直接测试接点 | 必要新反例/正例（拟增） |
| --- | --- | --- |
| S1 | MaterialTest / BusinessRefinerTest / PlanRuntimeTest | `liveStageActuallyReachesConfiguredProvider`、`legacyBuildCannotMasqueradeAsCheck`、`everyBusinessQuestionHasOneDisposition`、`rawSurvivesInvalidJson` |
| S2 | SourceMenuTest / RecordCorrectionLoopTest / ReadingBudgetTest | `supplementUsesSameFrozenOperation`、`queryConditionDoesNotBecomeSaveGuard`、`renamedReadDoesNotResetCorrectionLimit`、`unknownStartIsNotResent` |
| S3 | AdoptionTest / ArtifactContractTest / LiveReadingIntegrationTest | `nativeProposalAndIndependentCheckCanBeAdopted`、`sameJobCannotCheckItself`、`wrongOwnerExtraPreservesAcceptedReuse`、`freshRebuildRejectsChangedNativeRaw` |
| S4 | PresentationTest / CommandResultTest | `liveStagesDoNotInheritComputationLabel`、`failedLiveExecutionReturnsNonzero`、`adoptedFacetIsClickableAcrossOutputs` |
| S5 | 正式CLI及实际Provider | 新READ/CORRECT/CHECK实发、native采用、新JVM重建和鼠标证据；不能用JUnit通过替代 |

开发命令按项目现有Java17/toolchain，分组串行，只执行当步选择器。例如S1：

```bash
JAVA_HOME="$SOURCE_ANALYSIS_JAVA_HOME" mvn -t .mvn/toolchains.local.xml -Dtest=OntologyScopedRelationMaterialTest,OntologyBusinessRefinerTest,OntologyScopedRelationPlanRuntimeTest -DskipITs=true test
```

若无关EntryCodeCollectorTest的既存testCompile错误仍阻断，先保留错误证据；使用Maven `dependency:build-classpath`得到本次test scope classpath，明确Java17的javac只编相关测试及必需夹具到正式`target/test-classes`，再执行同一选择器的`surefire:test`。不能用旧test class假称新测试已编译，更不能加载workspace/tmp生产class。生产代码仍须独立由Maven compile通过。完整classpath/源码选择和退出码进入本次检查回执。

| 风险 | 必须通过的具体反例 | 归属 |
| --- | --- | --- |
| 空答伪装完成 | 某个固定问题缺回应/只写泛化对象；不能算识别成功 | S1/S3 |
| 来源有而语义过强 | 字段或独立id被推为唯一父/永不组成；拒绝该强结论，保留关联 | S2/S3 |
| 条件跨操作 | 查询过滤被填成保存前提；仓库删除明细检查挂到序列号引用 | S2 |
| 坏额外项吞正确事实 | 真实错owner被拒，但既有正确复用仍能采用 | S3 |
| 先后依赖与类别混淆 | 同批反序、有序路径、自环、跨类别同key与重复操作数 | S1/S3 |
| 来源完整但额度耗尽 | 历史可读/可采用，不准第四次，不换run/协议清账 | S2/S5 |
| 无真实新调用 | 新live运行命中旧缓存或import实验结果，真实门必须失败 | S5 |
| 只测拒绝没有采用 | 合法新native核对能进入目录、fresh和HTML | S3/S5 |
| 祖先读取放大 | 同一scope每个atom都恢复旧链，须计量并阻止新乘法 | S0/S5 |

非本系统夹具复用员工参与多个项目、设备多查看入口、排他组成加普通关联、同端点不同角色；改名/换ID/置换输入后机制结果应一致。它们证明程序通用性，不替代真实Luna业务语义验证。

本轮不做：第一层协议全面迁移、全部来源形状原生PATCH、全局自动SAME、任意新实体/公式的自动采用、全生命周期/算法证明、跨币种换算、全局存储/缓存重构、395重新识别。旧协议唯一CURRENT及SVG密集误命中等仍准确留backlog，不借本计划声称全版本完成。

## 六、交付与完成判定

- Java及资源修改清单、直接RED/GREEN及版本接线。
- 精确第一层→第二层范围、来源/历史/额度、补文和每目标处置。
- 真正新增Luna READ、CORRECT、独立CHECK的请求/raw/终态及共享预算增量；不能只有模型名标签。
- 正式采用/发布、新JVM重开、实际鼠标及v6模板HTML。
- 四修复、三采用、七事实及所有非目标结果/原件守恒；重要机制问题归backlog，保留失败与未知状态。
- 新旧逻辑对照及当前能力矩阵：旧答迁入通过、新调用工程通过、有限新语义通过、仍缺证/未审分别报告。

**只有真实新调用、合法采用正例、fresh和HTML都通过，才关闭本计划。** 文档完成或scripted通过不能关闭；某个子门缺实际触发则单列未验收。原父计划与广域语义、性能义务不因本计划自动关闭。

## 当前状态

**有限计划完成，不是全部业务正确。** 首次v35/v30纵向4次真实调用与原件保留；完整v23/v36/producer-v31补齐五类陈述、准确语义闭包、逐问题处置和后继入口，并再用4次READ/CHECK验证。实际发现一处更新方法引文错位，沿同一稳定目标用剩余2次READ/CHECK纠正；累计10/10，未重跑395。最后run为 `analysis-run:72c247ec5f3c646ce04799149a911823e5c648010893ff0d6f8b2e15d8c2e213`。

| 步骤 | 最终状态和边界 |
| --- | --- |
| S0 | 已核合法字段/规则目标及历史；对象/关系原始身份不足的目标明确只读，不补造对应。 |
| S1 | 新READ/CORRECT/CHECK均真实进入原Provider；五类有限合同有直接测试，旧v35独立导出字节相同。 |
| S2 | 定向菜单、独立核对、同源/操作隔离、三次/未知STARTED保护直接通过；实际补文0，真实补文子门未验。 |
| S3 | native收据直接采用；三次有限正式累计发布及新JVM通过；重复备选隔离，正确兄弟保持。 |
| S4 | CLI、Skill、统一结构与v6实际鼠标检查通过；不顺带改SVG几何。 |
| S5 | 真实新调用、历史错误纠正和新错引纠正通过。其他类型的真实业务语义、全局判同/生命周期/算法不因85项检查关闭。 |

最大实际输入0.098020MB，Schema15,537字节；正式CLI峰值最大约2.58GB。最近正常三阶段193.64/367.86/353.56秒，含JFR；Java FileRead约5.47—5.87GB/进程，不是模型输入或物理磁盘IO。读取量没有随耗时同步增长，未独立证明差异原因；旧链性能仍开放。完整版本、命令、数据守恒、预算及额外只读/失败进程见交付报告，不以小模型上下文宣称性能已解决。
