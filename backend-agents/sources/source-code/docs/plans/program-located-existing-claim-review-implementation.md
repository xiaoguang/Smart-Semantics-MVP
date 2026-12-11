# 程序定位已有依据：最薄生产迁入与验收计划

> 实施者按 `superpowers:executing-plans` 逐项执行；薄实施已获批准。四个生产类已接通，17项Java17定向检查通过；正式隔离发布及新JVM读取通过。真实材料只读准备与守恒核对均通过；五步完成，边界见[交付报告](../reviews/program-located-existing-claim-production-delivery-20261111.md)。仅按本轮证据更新检查框，不覆盖父计划状态。执行证据保存于 `.workspace/program-located-existing-claim-production-20261111/`。

**目标：** 将六组实验通过的“程序先定位已有依据、模型只作有界业务判断”接入现有第二层，原样保存结果，正式重开可验证；不把有限意见自动升级为业务采用。

**架构：** 使用已有VerifiedNativeHandoff／当前已核父结果、Material、Loop、Refiner、预算Store、Publisher和Reader。新契约只选择已有结论复核；旧新提案／PATCH核对保持原规则，不另建执行器。

**技术：** 正式Java17、Jackson规范Codec、现有JSON Schema和定向JUnit、Maven／Surefire；不使用tmp或workspace生产class覆盖。

**依据：** [生产详细设计](../modules/evidence-ontology/program-located-existing-claim-review.md) · [实际代码差距](../reviews/program-located-existing-claim-code-gap.md) · [六组真实实验](../reviews/procurement-program-located-review-experiment-20261111.md)。

## 归属和约束

- 本计划属于[原两轮职责计划](reading-responsibilities-evidence-validation-implementation.md)E4和[低耦合计划](low-coupling-claim-review-implementation.md)的有限后继。原暂停、失败、已完成和未完成状态不变，不关闭原G5/G6。
- 复用现有证据、十二份实验原答、已接受决定及当前正式结果；四修复、三对采用、七条事实及全部来源、旧失败和账本保持。
- 不重跑395／407项，不新增业务、开发、诊断或审阅模型调用，不重新分析源码或客户构建。真实共享预算、原三次及追加历史只读。
- 不手补业务值，不按名称／共表／同端点合并，不改旧raw、提示、配置或摘要。新请求产生新指纹。
- 只实现已有关系的字段引用复核及明确范围内的定义对应；不扩自由关系生成、新组成、全局判同、自动纠正、自动采用和HTML。
- 先直接反例失败，再最小实现、相关检查通过、同步设计。仅跑本次直接相关测试，重型命令串行。

## 审查重点

本轮复核新增四项验收：原材料调用／实参／写入／前置逐值交接；精确原句与完整上下文分别记录；重叠切片按文件及绝对物理位置去重；有限回执不得报告业务采用。五步预计8—13有效小时，不扩大四个生产类或上游模块。实验绑定的首轮字段引用与父计划中另一条错误联合关系分别登记，不能互相冒充修复。

1. 旧文件标注错误，原句却能在获准源码找到：只能新增定位见证，不能修改旧证据或自动授予语义接受。
2. 同一原句跨文件、用途或操作出现：不得任选第一个，也不得按正文相同混淆来源。
3. 新盲核对不应读READ，但旧PATCH核对必须读提案／后像；执行和恢复不能选择不同规则。
4. 一对模型意见一致，只代表一致，不升级对象、全记录、关系条件或准入；先前已接受结果保持。
5. 新JVM须重算物理位置、问题范围及真实capture，不能相信保存的“已核”或新schema标签。

这些要求分别由下面定位、Loop和正式重开任务的反例覆盖，不能以静态审查代替测试。

## 修改范围和实际接口

首批仅四个已有生产Java文件，路径前缀`src/main/java/org/sourceanalysis/app/`：

| 文件 | 最少职责 |
| --- | --- |
| `analysis/knowledge/OntologyRefinementMaterial.java` | 限定问题的程序定位、模型表示、无坐标Schema、原值解析及新旧严格分派 |
| `analysis/knowledge/OntologyRecordCorrectionLoop.java` | 同问题盲CHECK的准备／执行／保存恢复，保留旧提案CHECK与预算 |
| `analysis/knowledge/OntologyReviewedComposition.java` | 从真实父结果取当前值、认证两次capture、形成有限回执、五文件与重开共用 |
| `adapter/cli/OntologyConfiguredRuntime.java` | 新contract及问题菜单闭合冻结、当前父结果和准确执行／查询分派 |

实际接口如下，均在四个已批准类内：

- Material：包内`prepareExistingClaimReviewGoals(records, packet, material, menu, modelConfiguration, basis)`返回现有目标数组；仅由Composition的`NativeCurrentCorrectionContext.withExistingClaimReview`在认证当前父值及原请求capture后调用。未开放外部“已验证”DTO。
- Material：在现有`prepareScopedLive`／`parseScopedLive`内按新contract分派。程序定位结果保持内部拥有者私有构造，不开放外部“已验证”DTO。
- Loop：私有`prepareBlindExistingClaimCheck(ObjectNode frozenGoal)`，签名不接收READ回答；正常、恢复和完成会话重建共同调用。
- Composition：包内有限比较函数消费已认证的READ／CHECK及相同冻结目标，返回`AGREED/DISAGREED/INCOMPLETE`回执；不提供新的业务adopt入口。

新增四份小型私有提示：`src/main/resources/prompts/evidence-ontology/existing-claim-review/{common,read,check,output}.zh.txt`。历史提示字节保留，Schema由实际Material生成。

Handoff、Refiner、预算Store、Publisher、Reader、Canonical引擎、Renderer和第一层均保持。G0若发现必须增加第五个生产文件或新顶层发布合同，先给具体断点和最小修订，不能一边扩展一边继续原估计。

## 第一步：固定真实输入并验证正式接点（1—2小时）

**输入：** 最新可认证当前父结果、目标记录／原生引用、来源包、现有决定、历史额度；六组实验请求／原答／逐组验收及SHA。

**输出：** 一个真实关系及两个限定定义问题的准确绑定、保护清单、来源位置及正式合同可达性回执；不派发。

- [x] 保存当前工作树和正式Java17／JAR／策略身份，不将其他dirty改动算成本次修改。
- [x] 用当前正式Reader认证父结果，确认取的是当前后像而非原BUILD或公开精简值；源任务、taskSourceAliases和必要切片可定位。不能核到当前前像则明确阻断该目标。
- [x] 将实验问题映射到准确原生记录、范围及原问题，不按名称配对；没有受支持父形状时报告边界，不另造导入器。
- [x] 先写直接反例：当前Material拒绝无坐标业务回答、Loop恢复要求actualProposal，新盲请求不能直接通过旧路径。保持这些失败回执。
- [x] 核既有五文件集合、策略和绑定容器是否承载安全嵌套回执，并保存当前Reader对未实施新contract的拒绝反例。新分派未实现的拒绝是待修项，不是材料门失败；正式重建正例放在第四、五步。若必须变更顶层格式，先冻结差距，不能改旧schema放行。
- [x] 核旧冻结是否绑定改动类／提示字节；旧摘要无法按正式机制恢复时，阻断该兼容项，不复制class或改旧摘要。

**继续条件：** 材料足够、准确旧结果可保持，四个接点可以承载新有限回执。不能以研究JSON或最终HTML代替正式输入。

## 第二步：接通程序定位与最小模型合同（2—3小时）

**文件：** Material及四份新提示；复用Handoff、现有回取函数及连续段规则。

**输入：** 第一阶段已认证父对象、有界问题菜单及现有模型配置。

**输出：** 冻结READ和盲CHECK所需的相同业务材料；完整私有定位见证；无坐标业务回答Schema。

- [x] 在`OntologyProgramLocatedEvidenceTest`覆盖`existingClaimReviewRetainsFullMaterialAndDoesNotAskForCoordinates`和`preparedExistingClaimGoalsKeepCurrentValueAndFullHistoricalContextSeparate`，断言新contract下无unitRef/startLine/endLine/quote输出字段，源正文与必要用途逐值保留；旧contract请求字节不变。运行该测试，先观察失败。
- [x] 新增直接测试`OntologyProgramLocatedEvidenceTest`：原位置有效；旧错标唯一恢复；零／多匹配；相同正文不同文件／用途；跨删段；CRLF；错SHA、前像和操作范围；公开副本修改不污染已核值。控制例用现有非业务词及改名夹具，不写采购判断。
- [x] 在Material实现任务内定位与逐题providedEvidence，私有sourceMap保留原声明、候选与物理见证；代码正文共享，不恢复全批任务或祖先树。新contract须在首次builder／prepare校验前进入，不能在旧builder失败后再补字段。
- [x] 增加新封闭材料／回答语义合同；保留原任务身份封套，问题只能逐一给结论、理由、限制。提供材料不自动成为正确答案；未定位项如实保留。
- [x] 新提示仅说明职责与输出，业务问题由菜单给出；不含采购路由、CGDD、具体对象ID或预定结论。
- [x] 捕获实际送给scripted Provider的请求，检查不是只生成一个没有消费者的内部对象；跑新增及直接覆盖测试转绿。

**验收：** 正确位置可用、歧义不被任选、当前值及旧语义保持；无必需材料丢失，模型不再计算原坐标。此门是工程，不声称新生产请求已获Luna验证。

## 第三步：接通盲核对及同一恢复规则（1.5—2.5小时）

**文件：** Loop；Material沿用第二步合同。

**输入：** 冻结目标及同一程序依据；两次独立任务身份。

**输出：** 原生Store中的READ／CHECK原请求、raw、终态及同题会话；恢复新增启动为0。

- [x] 扩展`OntologyScopedLiveLoopTest`：`existingClaimBlindCheckExcludesReadBeforeAndAfterRestore`及已有`rejectedReadReceivesNamedCorrectionAndAnotherIndependentCheck`、`auditedCorrectionRebuildsEveryStageAndItsScopeObservation`；缺答由Material有限回执测试覆盖。新旧两类CHECK必须都覆盖，先见新例失败。
- [x] 新contract的CHECK由冻结目标准备，不附actualProposal／atoms／本组READ文字；READ与CHECK业务内容及程序依据逐值相同。
- [x] 仍走原Refiner和共享预算，每组一读一核，不自动CORRECT、重发或增加轮次；未知STARTED及缺答保留。
- [x] 执行、completed-only恢复、fresh重建调用同一分派；保存完再恢复，不得发第二遍或因恢复组装不同输入而拒绝合法正例。
- [x] 在隔离预算Store验证模拟请求记录数为2、恢复新增为0；真实历史账本不写入。
- [x] 确认旧READ提案CHECK及CORRECT后像CHECK不受影响，定向测试转绿。

**验收：** 新模式真盲、旧修改核对仍看修改，恢复不重复请求；不把盲核对说成检查了READ全部解释。

## 第四步：有限回执、计划冻结与正式重建（2—3小时）

**文件：** Composition及Runtime；不改Publisher或Reader。

**输入：** 当前父结果、声明问题、程序依据、实际保存的两份调用收据。

**输出：** 新contract冻结配置、按题复核回执及原五文件；业务值、成员、未审面向和WITHHELD保持。

- [x] 扩展`OntologyNativeMaterialConfigurationTest#programLocatedContractRequiresCurrentParentAndExactQuestionDeclaration`，结合Loop私有sourceMap篡改和有限回执测试：新选择及问题菜单精确绑定；旧选择不接受新字段；错误currentNativeReviewRun／旧raw伪装新收据／私有路径注入在Provider前拒绝。
- [x] 新选择要求`nativeMemberReviewContract=existing-claims-with-program-located-evidence`、`reviewPhase=READ_CHECK_ONLY`、`nativeReadingRepresentation=use-and-source-context`，准确`currentNativeReviewRun`及问题文件声明；禁止与自动纠正、savedNativeProposal及旧whole合同混搭。
- [x] 在`OntologyProgramLocatedEvidenceTest#finiteAgreementCannotAdoptBusinessValuesAndMissingPairRemainsIncomplete`及正式CLI测试中验证业务值不变；中性改名测试覆盖不同角色／操作条件。意见相反、缺答和范围未知不能强制接受。
- [x] Composition用同一配置认证raw、任务／调用拥有者、前像、范围和来源，重算位置；有限回执写`pairState`与`adoption=NOT_APPLIED`。不调旧整成员提升函数或递归审阅无关对象。
- [x] 五文件只增加设计规定的安全回执／摘要；不把完整源码、绝对路径、raw或认证大树放入公开catalog。原私有witness及原答继续保存。
- [x] Runtime的准备、执行、inspect和artifact重建使用同一选择；未知contract拒绝，未实施能力不写入帮助或Skill。
- [x] 定向测试转绿，核对旧配置／提示／原答和旧正式产物仍按原分派读取；不是改资源摘要使它通过。

**验收：** 合法有限正例实际能保存；不能只测试拒绝。业务目录不因本轮复核新意见发生变化，确认不把两份一致升级为ADOPTED或整对象已审。

## 第五步：正式零模型纵切与交付（1.5—2.5小时）

**输入：** 正式构建产物、已保存真实资料／原答、隔离CLI夹具和新契约。

**输出：** 工程贯通、真实旧件守恒、性能及剩余门分别报告。

- [x] 用现有CLI中性夹具和scripted Provider执行准备→READ／盲CHECK→保存→发布→结束写进程→新JVM读取。使用`OntologyUseConfiguredRuntimeTest#programLocatedExistingClaimPublishesAndReopensWithoutAdoptingBusinessValues`，复用现有configured native fixture；私有值泄漏和有限状态由Material直接测试覆盖，不新增生产测试开关。
- [x] 十二份真实实验回答保留作golden：只逐值提取结论、理由及限制，离线映射到新问题地址；正式中性纵切使用明确SCRIPTED的UNRESOLVED回答，不冒充真实业务判断。不能把它们登记为新Luna原生收据或新增实际采用。
- [x] 独立重开必须重算当前前像、程序定位及两个调用身份；伪造AGREED、缺raw／文件、错Store、错source、错范围、错误拥有者和新旧合同混搭均拒绝；下一独立读取发现真实漂移。
- [x] 用非本系统夹具验证员工多个项目关联、设备多个查看入口、相同两端不同角色、查询／保存条件不能串用；改名、改ID和换序后，映射回原语义结果保持。
- [x] 真实当前目录和历史原答只读认证，对照四修复、三对采用、七事实及原保护索引；非目标业务值、条件、有序路径、重复操作数、来源和账本保持。明确已有获准生命周期差异，不重写golden。
- [x] 正式执行测试仅使用隔离模拟Provider；真实核验只调`prepareNativeReviewScope(..., mayBindCampaign=false)`，不构造Refiner或进入执行；离线投影不打开Store或Provider。真实账本新增文件与字节变化均为0，不存在补读、诊断或预占。
- [x] 记录实际请求884,377 B，原材料正文保留一份，逐题引用；正常真实读取2次、额外所选历史请求1份、墙钟和峰值RSS有回执。旧父链内部读取与恢复次数未新增计数器，明确未测，不将额外请求次数冒充全链次数。不得加堆、去核验或缓存祖先树。本轮不承诺整个系统降内存，也不顺带重做历史Reader。
- [x] 更新设计、四文件差异、测试及原plan状态；新业务自动采用和真实生产新请求语义门继续保留，不能用scripted或旧答回放关闭。

**真实数据进程：** 正常两次，串行：G0原正式目录读取，G1新JVM认证同一当前父结果并准备问题；另有一次新计划因非规范JSON被早检拒绝，未进入来源读取，失败单列。小型隔离CLI发布／重开另计，不按记录反复起大进程。已有历史重开成本单列，未达资源门时不擅自加堆或扩上游。

## 定向验证命令和通过标准

明确使用Java17与`.mvn/toolchains.local.xml`，先仅编译本次四类、资源及新增／直接相关测试，再按任务运行方法选择器。实际通过的总选择器为：

```sh
JAVA_HOME=/path/to/java17 mvn -o -t .mvn/toolchains.local.xml '-Dtest=OntologyProgramLocatedEvidenceTest,OntologyScopedLiveLoopTest#existingClaimBlindCheckExcludesReadBeforeAndAfterRestore+rejectedReadReceivesNamedCorrectionAndAnotherIndependentCheck+auditedCorrectionRebuildsEveryStageAndItsScopeObservation,OntologyNativeMaterialConfigurationTest#programLocatedContractRequiresCurrentParentAndExactQuestionDeclaration+issueGuidedPlanUsesExactScopeAndCannotCreateAnotherCampaign,OntologyUseConfiguredRuntimeTest#programLocatedExistingClaimPublishesAndReopensWithoutAdoptingBusinessValues' surefire:test
```

不得以Surefire读取旧test-classes的通过结果代替当前编译。若现有JDT测试编译阻断，保存原错误，使用既有正式Java17定向编译路径，不改生产源码或将workspace class加到生产启动classpath。没有新增测试的方法不加入无关全仓套件；具体方法选择器由上述任务指定。

完成分三列：**工程闭环通过、旧真实结果守恒通过、新生产请求的真实语义验证待授权**。正式客户业务调用及真实账本增量必须均为0。没有新业务值采用，就如实报告未新采用，而不是用新schema或发布成功充当修复。

## 工时与完成边界

| 步骤 | 有效工时 |
| --- | ---: |
| 真实材料及接点门 | 1—2小时 |
| 程序定位和无坐标合同 | 2—3小时 |
| 盲核对及恢复 | 1.5—2.5小时 |
| 有限回执与计划／重建 | 2—3小时 |
| 正式零模型验收与交付 | 1.5—2.5小时 |
| **合计** | **8—13小时** |

工时用于四个已有类的正式接线、兼容和直接测试，不包含新模型等待或其他业务修复。第一道门后按真实接口拒绝和构建实况更新；若要扩四类或修改发布合同，先列确定差距，不继续以本估计许诺。

最终交付代码与资源差异、直接反例、实际请求、原答保全及有限回执、正式隔离发布／独立重开、真实目录守恒和计量。当前状态以本页验收表及[交付报告](../reviews/program-located-existing-claim-production-delivery-20261111.md)为准；父计划暂停和未完成义务保留。

## 当前验收状态

| 门 | 状态与证据 |
| --- | --- |
| 当前真实父结果、准确记录及旧材料 | G0通过；当前后像与原BUILD分开；真实原请求850,426 B与实验材料相同 |
| 定位、盲核对、有限回执 | 已实现；17项直接检查通过；不同意见／缺答不强行接受 |
| 正式隔离CLI和新JVM | 已通过；业务视图逐值不变，`NOT_APPLIED`；新观察指向本次两份回答 |
| 最终新正式构建、真实材料交接及保护原件 | 已通过：原材料逐值相同，6,458原件及4,665当前预算文件核对；新预算文件0 |
| 新生产请求的真实Luna语义 | 零调用迁入当时未执行；后继已做一组真实错端点READ/盲CHECK，READ发现、CHECK误接受，门失败，不关闭父计划。见[回执](../reviews/program-located-wrong-endpoint-real-review-20261111.md) |
| 后继实填端点说明方法实验 | 获准的4次Luna/low/fast完成一组真实坏例及一组真实正确例，限定端点判断通过；两份坏答仍误报缺定义。只改变表示，749生产文件未改，没有纠正/采用/新正式发布；不覆盖上行失败，不等于新表示已生产迁入。见[实验回执](../reviews/linked-endpoint-real-experiment-20261112.md) |

不把原G5/G6、另一条错端点采购关系或全系统语义正确性标成完成。本子项没有HTML整改，也没有采用新业务值。

## 后继方法验证：定义交付与业务未知

本项是后继设计推演，不修改上述17项工程验收或父计划状态。[详细设计](../modules/evidence-ontology/definition-delivery-and-business-unknowns-design.md)。

- [x] 写完整输入/输出、职责及四个未来生产接点；Sol/ultra审查与失败后复核，撤掉多余坐标回填。
- [x] 首版2次真实失败保留；修订22项零模型及4项中性控制、Provider400兼容边界有证据。
- [x] 最终Luna/low/fast坏READ/盲CHECK和正确例READ/盲CHECK完成，端点及菜单限定门通过；全部7次物理启动保留，没有改原账本额度。
- [x] 真实消费者验证新协议被旧Parser拒绝，派生旧意见只读NOT_APPLIED；旧原答、业务及来源守恒。
- [ ] 自由业务未知全部语义清楚：坏盲CHECK“完整来源订单定义未证明”仍含糊，未审，不作为物理缺证事实。
- [x] 新协议生产迁入、限定真实Luna正反例及正式发布/重开：由后继生产迁入子计划完成，见其交付，不改变本方法实验当时未实施的事实。
- [ ] 真实业务纠正/采用及全系统正确性：仍未关闭。

[交付和全部请求/原答](../reviews/definition-delivery-design-validation-20261112.md)。不开展HTML，不自动恢复原全量计划。

## 后继方法补验：真实非空菜单与程序准备快路

后续生产工作由已批准的[定义交付生产迁入子计划](definition-delivery-production-migration.md)单独追踪。旧五步及17项工程检查保持原状态；新合同、程序回取、正式CLI多代预算接线和4次真实只读验收已经完成；准确错例被两答指出，正确例被两答支持，正式发布/独立重开通过。见[后继交付](../reviews/definition-delivery-production-migration-delivery-20261112.md)。不据此关闭原业务纠正或父计划。

- [x] 不重跑已过的空菜单组，准确撤去同版本目标及其两处副本，保留另一同名定义，原件不改。
- [x] 新增2次Luna/low/fast READ/盲CHECK，两答均选中真实缺口，不按同名换号；累计研究9启动（此前7保留）。
- [x] 从保存原值恢复相同业务输入/提示/Schema，正式JAR目录由60回61；旧原答不能冒充新任务，无新调用。
- [x] 零模型推演证明准备阶段可直接回取已有准确来源，既有业务records保持；生产不应增加先问模型要不要定义的步骤。
- [x] 设计方法门有限通过，749生产、6,458原件及4,573原预算文件守恒。
- [x] 后继生产接线、限定真实只读正反例及正式发布重开已完成，本方法补验当时仍为零生产改动。
- [ ] 真业务纠正/采用及所有自由语义仍未通过；坏例附带方向建议未一致，NOT_APPLIED保持。

[完整设计](../modules/evidence-ontology/definition-delivery-and-business-unknowns-design.md) · [补验回执](../reviews/definition-delivery-completion-validation-20261112.md)。不覆盖原未决或父计划暂停状态。
