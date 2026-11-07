# 新识别薄整改：Implementation Plan

> For agentic workers: use `superpowers:executing-plans` or `superpowers:subagent-driven-development` at implementation time. Complete each direct RED → minimal implementation → GREEN → owner-document update before proceeding.

**Goal:** 在不重跑395项的前提下，修正确定性程序缺口，让少量真实错误经新Luna回答、正式前置、具名接受、发布和重开进入同一业务视图。

**Architecture:** 复用现有材料、单任务工厂、调度、保护、Publisher和Reader。为避免新建多原答合成R协议，受影响的关系任务优先取得完整真实新R回答，直接沿现有有效前置链进入非空B；view修正不冒充该前置。只增加有限关系字段替换及新运行审阅输入，不开放通用JSON Patch或自动SAME。

**Tech Stack:** Java17、现有Jackson／CanonicalJsonCodec、JUnit／Surefire、ChatGPT登录Codex Provider、现有v6 HTML模板。

**Spec:** [根因与整改设计](evidence-ontology-fresh-recognition-thin-remediation-design-20261029.md)。本计划的宽范围实施仍未完成；用户随后仅恢复“四个真实目标的薄实验”，不恢复全方位实施。四个目标现均完成真实Luna、正式产物发布及最终新进程重开导出；四条修正和单据内嵌明细已在实际HTML点击检查。有限结果及尚存候选重复、条件缺项和正式准入边界见[交付核对](../reviews/evidence-ontology-bounded-four-target-delivery-20261030.md)。既有代码盘点与暂停范围见[原暂停交接](../reviews/evidence-ontology-fresh-remediation-handoff-20261030.md)，当前有限机制和实物见[v18设计](evidence-ontology-protected-by-target-correction-v18.md)及所属progress。定向工程检查、有限业务审阅与全395语义验收分别判断。

## 固定边界

- 来源范围沿程序产生的395职责，仅缩小受影响任务及真实前置，不重新规划2314，不重跑JDT／前端／SQL分析或客户构建。
- 使用本次已取得的新原答及冻结材料；更早实验原答／审定图只作逻辑golden，不送入生成请求充当正确后像。
- 旧raw、旧状态、旧配置和旧版本严格读取。新修正不覆盖旧run；当前有效记录与历史原件分开。
- 新业务调用仅在程序门通过后发生：Luna／low／fast，最多6并发，共用495预算，初始已323；收口时starts／observed／finished均327、余168。两个采购目标均3／3，财务与库存未发新增PATCH。每目标累计至多3次，先核既有账本和目标映射，不假设四个目标都还有相同余额。
- 新识别允许多个对象；每条关系／属性／规则／量明确归属。对象名称、同表或同接口不作为自动合并依据。
- 不改HTML模板，不为展示编写业务后像，不以候选可展示代替语义通过或正式准入。
- 只运行新增或直接覆盖修改的测试；重型Reader／编译／E2E串行。历史50／34等GREEN不能当本次验证。
- 单次新增模型调用的完整请求、Schema、原答、模型／速度、耗时、来源及预算必须捕获；原答在程序归一前保存。

## 零模型与必须补读的边界

| 情况 | 零业务模型调用能做什么 | 何时需要Luna |
| --- | --- | --- |
| 空B，当前34次 | Provider前跳过，保存真实上游原因 | 需要补出缺失关系／数量判断；跳过本身不生成业务量 |
| 隐含1MB门、66阻断 | 统一政策、局部计量、保存拒绝门和依赖细因 | 允许发送后仍没有答案，才进入实际阅读；不保证66项都可发 |
| 62条已声明父引用的DETAIL | 验证地址／类别／范围／环，建立候选内容显示映射 | 父归属缺失、矛盾且现有准确原答不足以解决 |
| candidate key／shortKey、未物化对象 | 修发送和消费协议，准确解析已签发对象 | 原答写中文名、未定义key，不能机械确定准确对象时 |
| 合法地址指错对象 | 发现、隔离、保护其它记录 | 重新选择具体端点；程序不能从meaning按名称换地址 |
| 欠款赋值混成身份引用、数量角色不清 | 隔离已确认错误说明，保留正确引用／公式 | 需要重新判断字段角色、条件、口径或补缺失公式 |
| 引文问题 | 原引文在正确连续块唯一命中时，程序回取出处／上下文并保留原始诊断 | 引错方法、错用途或断言本身缺依据，不能只调整定位 |
| 完全重复 | 在完整状态、来源、owner等前置齐备时，复用已核保守折叠 | 语义判同仍有差异；本轮不扩大自动SAME |

“需要Luna”指按本任务不手写业务答案、且已有可核原答不足的情况；不要求对已有正确定义重复调用。单凭中文名称可猜出对象，不构成零模型自动纠正依据。

## Review Focus

1. 图已修好但B仍消费旧R：必须以真实新R的有效引用和endpoint proof作正控，图修正单独不能通过。
2. 新BUILD与旧错关系并排：当前视图必须按准确接受决定替换目标；原件保留，不计为两个有效关系。
3. PARTICIPANT父引用、循环或同名不同对象：不得误折叠／合并。
4. 新版本借机接受旧漂移、扩大额度或来源：必须在Provider前拒绝。
5. 请求容量被拒但无计量，或缺前置冒称缺源码：必须保存具体门、真实task／proof和各部分大小。

## 版本及接口取舍

实现开始先核当前版本占用，再冻结**同一组迁移**：拟用私有config-v16、refinement-plan-v8、producer-v9、新refinement material／response-v3及REFERENCE-v3；有新增受保护view操作时同步新reviewed-view计划版本。无变更的LOCAL／COMPUTATION／BUSINESS_BINDING回答形状和五文件集合保持，旧v1／v2及v8 producer严格分派，不静默重解释。

当前 config-v16 已接入准确 affected 范围，NativeGoal 与单条正式采用使用 config-v17／plan-v8；REFERENCE-v3 的正式派发、发布、独立 Reader、后继非空 B，以及 canonical 采用／重开和绑定篡改检查均有实际 scripted 直接通过。它们不是 Luna 语义结果。rich-parent 的独立认证已通过，完整 rich-child 的 CLI／scripted Provider／采用／重开已直接通过（不代表 Luna 语义成功）；财务／库存错误实际来自 v8 BUILD 槽，必须补既有 protected loop 的准确来源分支，不能伪装成 native R。该有限分支按 [v18 设计](evidence-ontology-protected-by-target-correction-v18.md)统一使用 plan-v9／config-v18／producer-v10、policy-v4及真正 PATCH-v3，并保存共同最终基线。源码出处、实际 raw 与程序生成的规范地址分别记录，不把规范 JSON 冒称模型原答。

**本轮选薄路径：**对原固定用途／场景少量重读，取得完整真实新R回答；必要LOCAL／COMPUTATION前置也只补真实缺项。它可能比一条短补丁多读少量内容，但省去“原R＋补丁→派生R”的新协议、分段证明和另一套前置桥。完整派生R revision约需另6—12小时，明确不并入。

局部重读中的“局部”是指受影响用途／固定关系任务，仍须交出该任务合同要求的真实完整新回答；不把一条短补丁包装成完整R。精确任务过滤不自动派发未知前置，先保存缺项，只有明确进入本轮清单的前置才新增阅读。

### 文件根与职责

以下主类均已有，不另建框架；每单元只改其直接需要的类。

| 根目录（模块相对） | 本轮涉及的已有文件 |
| --- | --- |
| `src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/` | `OntologyRequestFactory.java`、`OntologyUseRequestAssembler.java`、`OntologyUseWireContract.java`、`OntologyUseResponse.java`、`OntologyUsePrerequisites.java`、`OntologyUseJobOutcome.java`、`OntologyResultValidator.java` |
| `src/main/java/org/sourceanalysis/app/analysis/knowledge/` | `OntologyFreshCandidateView.java`、`OntologyRefinementInput.java`、`OntologyRefinementMaterial.java`、`OntologyRefinementOverlay.java`、`OntologyRecordCorrectionLoop.java`、`OntologyRecordCorrectionPolicy.java`、`OntologyReviewedSupplement.java`、`OntologyBusinessViewDerivation.java`、`OntologyCatalogPublisher.java` |
| `src/main/java/org/sourceanalysis/app/runtime/` | `PersistedOntologyRunExecutor.java`、`OntologyRefinementExecutionContext.java`、`OntologyArtifactReader.java` |
| `src/main/java/org/sourceanalysis/app/adapter/cli/` | `OntologyConfiguredRuntime.java`；若既有配置接点不能表达受影响task子集，才扩`SourceAnalysisCli.java` |
| `src/main/resources/prompts/evidence-ontology/` | 增新版本阅读／纠正提示，旧`refinement-v2/`、`use-first-v1/`及`use-first-v2/`资源保持 |
| `src/test/java/org/sourceanalysis/app/` | 下列具名已有测试分属`analysis/knowledge/`、`analysis/interpretation/ontology/`、`artifact/`；`OntologySavedOutcomesOnlyTest`实际位于`analysis/interpretation/ontology/` |

新增有限操作放在已有Derivation／保护owner内部；不拆出通用修改引擎。完整列举消费者是防漏清单，不表示必须重构这些类。

## T0：冻结对照与受影响清单（0.5—1小时）

**文件：**本计划、根因设计及私有W回执；不改生产。

**输入／输出：**本轮395处置、四个补读目标、真实LOCAL／R错误与当前预算 → 准确recordRef／taskRef／scene、原raw／前像摘要、缺项分类、允许字段、依赖和剩余额度。业务名称不承担身份映射。

- [x] 核七份对照文件及原sources、321份完整新原答的实际索引，不把321当主范围成功数。
- [x] 核容量36R＋30B及其余10项；2B缺前置保留具体细因未证，不凭诊断名猜源码缺失。
- [ ] 为四个核心目标及必要前置冻结清单；其它scope仅作来源分母，不派发。
- [x] 冻结当前业务图、记录、公式／操作数／路径顺序、来源及原账本，供后续守恒。

**通过：**每个拟动记录有准确来源与旧前像，调用余额可核；未形成目标身份的项留诊断，不先排模型。

## T1：明细消费与空任务保护（2—3小时）

**Modify：**
- `analysis/knowledge/OntologyFreshCandidateView.java`：`project(Input, EffectiveCatalog)`。
- `analysis/interpretation/ontology/OntologyUseRequestAssembler.java`：`assembleBindingV2(...)`所产availableBindings。
- `runtime/PersistedOntologyRunExecutor.java`：混合执行中加入businessBatch前的非空门。
- `analysis/interpretation/ontology/OntologyUseJobOutcome.java`及对应Publisher／Reader：准确非派发原因／准备证明，沿既有失败／阻断载体，不创造空答成功。

路径均在`src/main/java/org/sourceanalysis/app/`。

**Tests：**`OntologyFreshCandidateViewTest`、`OntologyBusinessViewRendererTest`、`OntologyScopedBindingRequestTest`、`OntologyUseConfiguredRuntimeTest`。

**交接：**Fresh仍返回同一DerivedView结构；可用B仍沿现有PreparedOntologyUseRequest，空B输出明确非派发处置且不消耗启动。

- [ ] RED：LOCAL DETAIL＋已解析父关系仍作为主节点；空availableBindings仍启动Provider。
- [ ] 最小实现：typed类别／范围／无环候选内容映射，保原角色状态、属性／身份、商品仓库边及原始端点；空题Provider前阻断，区分有据NO_LINK。
- [ ] GREEN：父缺失／错类／自指／循环、PARTICIPANT父、并行边／自环、同名不同对象和正确非空B正控。
- [ ] 同步设计；真实34个旧空答状态和raw保持，不改成新成功或删除。

## T2：容量与单任务准备（2—3小时）

**Modify：**`OntologyRequestFactory.java`、`OntologyUseJobOutcome.java`、`PersistedOntologyRunExecutor.java`、`adapter/cli/OntologyConfiguredRuntime.java`；必要时扩展同一个`SourceAnalysisCli.java`的有限task过滤及help／capabilities。

**Tests：**`OntologyUseRequestFactoryTest#measuresActualStructuredRequestAndBlocksBeforeDispatchWithoutTruncation`、`OntologyScopedOwnerGapPersistenceTest`、`OntologySavedOutcomesOnlyTest`及实际CLI范围测试。

**接口：**复用`prepareScopedRelationUse(UseTaskManifest, String taskRef, OntologyEvidenceCorpus, OntologyUseMaterials, OntologyUsePrerequisites, OntologyProfile, ObjectNode executionIdentity, String scopeReceiptSha256, String finalTaskRefsSha256, OntologyUseKind readingKind, String modelProtocol, List<PrerequisiteRun>)`。它需真实材料／前置，blocked outcome本身没有prepared，不能直接当请求重发。

- [ ] RED：profile10MB仍被1MB硬门拒绝；blocked丢计量；单任务选择却准备其它兄弟。
- [ ] 统一可配置字节政策和有实据的Provider门；拒绝前保存源码、组织、提示、Schema、前置、总字节／字符和实际命中门，不复制正文。
- [ ] 冻结可选affectedTaskRefs，只能收窄已生成395范围。CLI若需`--task-ref`，仅传入原范围签发ID；内部私有配置绑定列表，公共Agent五方法与请求外层保持。不沿技术邻居扩大派发。
- [ ] 在同次已核材料上准备指定task；缺snapshot／proof／物理原文分码并附上游原因。只准备不调用Provider。
- [ ] GREEN：1.107598MB实际输入与阈值边界、来源漂移、范围外task、缺前置、旧终态及未知STARTED不重发。

**通过：**66项逐项能得到请求计量或准确缺前置诊断，不能承诺全部可发；不重新准备全395／2314。现有API仍要求已核manifest／corpus／materials，不承诺本单元解决整体内存。

## T3：统一引用及代码单元证据（3—5小时）

**Modify：**`OntologyRefinementMaterial.java`（`responseSchemaV2`的独立新版本分支）、`OntologyRefinementInput.java`、`OntologyRefinementOverlay.java`；REFERENCE侧`OntologyUseWireContract.java`、`OntologyUseRequestAssembler.java`、`OntologyUseResponse.java`、`OntologyResultValidator.java`、`OntologyUsePrerequisites.java`。提示沿原目录增加新版本，旧资源不改。

**Tests：**`OntologyRefinementMaterialV2Test`及新版本对照、`OntologyRefinementInputTest`、`OntologyRefinementOverlayTest`、`OntologyScopedReferenceValidationTest`、`OntologyScopedPrerequisiteIdentityTest`。

**交接：**一个模型可见candidate引用；REFERENCE按实际选择别名和方向生成完整typed地址；新模型raw与程序地址归一分别保存。REFERENCE新完整回答仍须能形成已核snapshot／ReferenceEndpointProof，让后继B真正可用。

**有限补充：**[既有定义的独立复核](../modules/evidence-ontology/reference-prior-corroboration.md)使用现有`entityChecks`／sourceMatches和新R单元证据，为准确绑定重新支持引文不合格的既有端点与选择位置；不改旧L、不扩大全局有效集。不满足明确资格时仍按必要LOCAL重读回退。该接线尚未完成，不能以设计代验收。

- [ ] RED：中文端点可过Schema、有效候选不在根objects被拒、同答局部key未声明、别名与重复完整地址冲突。
- [ ] 新槽不产objects时只允许已签发的对象key；产objects时检查明确局部命名空间及声明闭合。candidate.key是唯一已有对象引用，shortKey不混发；不按名称变换。
- [ ] 已核对象目录同时核类别、task／位置／fingerprint／scope／来源，供Overlay和保存读取；不能仅删除物化守卫。
- [ ] 模型选择代码单元，程序只回取真实连续正文／出处，不根据主张造支持引文。代码单元和必要前端／后端角色来自现有索引；共享代码不误作只属于一页。
- [ ] 各版本发送、解析、raw保存、验证和Reader一致；旧quote／context及旧REF-v2保持原读。新REFERENCE只改地址／证据表达，不增加对象全排列或额外导航轮。
- [ ] 本轮单元引用的新证据形状只进入新REFERENCE／refinement合同；LOCAL／C／B保留旧回答形状，必要补读可增加索引导航但不伪称已经免除旧引文填写。若旧合同实际阻断关键前置且定向读取不能解决，先报告精确接点与改版成本，不默默扩成四kind重写或跳过来源。
- [ ] GREEN：同名不同对象不合并、错类／跨scope／漂移拒绝、没有新定义不能用new key、标识引用与数值赋值不强制混为连接。

## T4：受保护纠正、接受及有效视图（9—14小时）

**Modify：**`OntologyRecordCorrectionLoop.java`、`OntologyRecordCorrectionPolicy.java`、`OntologyReviewedSupplement.java`、`OntologyBusinessViewDerivation.java`、`OntologyFreshCandidateView.java`；`OntologyConfiguredRuntime.java`、`OntologyRefinementExecutionContext.java`、`PersistedOntologyRunExecutor.java`、`OntologyCatalogPublisher.java`、`OntologyArtifactReader.java`。

**Tests：**`OntologyRecordCorrectionLoopTest`、`OntologyRecordCorrectionLifecycleTest`、`OntologyReviewedSupplementTest`、`OntologyBusinessViewDerivationTest`、`OntologyFreshCandidateViewTest`、`OntologyRefinementCanonicalStoreTest`、`OntologyBusinessViewNonzeroV2RuntimeE2ETest`的新版本分支。

**范围限定：**只开放具名关系允许字段替换及已有内容／说明有限操作，不实现任意字段纠错引擎、自动SAME或多原答合成R。完整新R回答可以提供修正提案；它不因格式有效自动被接受。

- [ ] RED：新BUILD只并列旧错关系、v2候选不能正式接受、接受只改HTML而B仍无前置、fresh Reader不重放接受决定。
- [ ] 新纠正输入绑定当前run／目标／fingerprint／前像／允许字段与保护。已有准确原答足够时可零模型核验采用；缺新业务结论时只排指定用途／关系任务，不编正确后像。
- [ ] 以封闭的`ReplaceReviewedRelationFields`操作补现有view内核，限定from／to、方向及连接等计划允许字段。接受须有作者、提案raw指针、来源与前像收据；数组不做通用元素编辑。
- [ ] 当前有效视图替换准确旧目标；旧原件和拒绝记录保私有，正确兄弟、属性、量、公式和顺序保持。图／目录／scope／Markdown共同消费此视图。
- [ ] Publisher保存新raw、程序转换、接受决定及完整来源，Reader独立核验并重放；没有接受决定时提案不生效。WITHHELD不因局部通过整体升级。
- [ ] **B前置正控：**对需要恢复绑定的关系，取得完整真实新R，再经相同验证和新版本endpoint proof进入B。必要LOCAL／C前置只补实际缺项。只修view不能改变旧R.validReferences；不得用BUILD或程序拼接冒充完整R。
- [ ] GREEN：原始raw不变、未接受／错scene／错前像／错来源拒绝、旧边退出有效集合而非原件消失、原正确兄弟保持、换run／版本拿不到第四次启动。

**这一单元是主要工时。** 现有view只有说明隔离／引用已有定义，非零v2仍以未采用BUILD为主；不能将其原样当作通用关系替换链。若实际需新增实体／场景或无法从真实R建立合法前置，保留具体缺口，不临时追加派生R框架。

## T5：正式端到端及少量Luna复测（3—6小时，排队另计）

**文件：**扩展前述正式E2E／存储测试、更新CLI／Skill交接及运行回执；最终由原Renderer导出v6模板HTML，不另写网页数据。

- [ ] 只编译精确修改主类／测试到新隔离build；使用已有依赖及Surefire选择器，不执行全testCompile或全仓套件。每单元保存精确javac参数／实际测试命令、RED和GREEN。
- [ ] 零模型正式正反例：CLI准备→scripted Provider→校验→接受→发布→关闭进程→新进程Reader→artifact／HTML。证明机制，而非业务答案已对。
- [ ] 先核四个目标：采购两处、财务一处、调拨一处。对账后仅缺新结论的目标发Luna／low／fast。已经能准确复用／审定的原答不重复调用；无余额则不发。
- [ ] 捕获Provider实际收到的完整提示、材料、Schema及实际raw。生成输入不得带golden正确后像或旧审定图；不会用exactReuse、scripted或回放代替此门。
- [ ] 独立核源码：采购具体端点及方向、财务身份连接与赋值效果、库存明细／商品／仓库端点；数量只在真实非空B中核基准／累计／本次、粒度／单位及边界。
- [ ] 合格关系前置形成后，只执行实际依赖且非空的B；非空请求、真实新答及正式重开后仍非空三者同时有证。空答成功不计通过。
- [ ] 对比旧golden按逻辑一致／有据改进／回退／未解决分类，不能仅靠生成模型自评。原答、来源和非目标字段按结构严格守恒，不要求新业务文字逐字相同。
- [ ] 每个实际生成目标在启动前冻结理想要求、致命门及剩余轮次：准确端点和操作范围、来源支撑、完整固定项为理想要求；来源／范围漂移、按名称合并、覆盖正确兄弟为禁止通过项。首轮问题必须具名，后续仅修该目标；累计第三次仍未解决即保留原答和缺口，不做第四次，独立任务继续。
- [ ] 导出正式HTML并点击属性／明细／关系详情；记录实际输入／Schema／原答MB、调用数、准备／发布／重开耗时、峰值RSS和打开次数。不以网页大小替代内存。
- [ ] 更新395处置，仅对确实恢复项改新版本当前状态；其余仍有准确理由。不把四个错例通过写成全范围语义通过。

## 必须分开出具的三张回执

| 回执 | 证明什么 | 单独不能证明什么 |
| --- | --- | --- |
| 确定性回放／直接测试 | 来源、合同、保护、替换、明细和空门正确 | 不能证明Luna这次得出正确结论 |
| 真实新生成与局部纠正 | 真调用、真实raw、目标业务结论和接受理由 | 不能证明正式保存／新进程重开一致 |
| 正式发布／fresh Reader／HTML | 相同新raw与决定经正式链产生同一有效视图 | 不能扩大为395项全部语义正确 |

少一张都不能再称“实验成功机制完整迁入”。其中必须包含“只修view时B仍空”的反例与“真实新R→可用前置→非空B”的正例。

### 定向验证命令边界

沿用已成功的隔离`javac → surefire:test`方式，新的构建目录为`.workspace/fresh-recognition-thin-remediation-20261029/`。从既有`business-view-live-e2e-20261028/build-pom.xml`生成新目录绑定的验证POM，源码／依赖／插件不变；不能覆盖旧build或借此运行生命周期。

每单元保存精确主类／测试绝对路径清单，用JDK17的`javac --release 17 -parameters`及既有`target/source-preparation-classpath.txt`、冻结父构建classpath编译清单。只调用目标Surefire goal。例如T1：

```bash
mvn -o -f .workspace/fresh-recognition-thin-remediation-20261029/direct-pom.xml \
  -DskipUTs=false \
  '-Dtest=OntologyFreshCandidateViewTest,OntologyBusinessViewRendererTest,OntologyScopedBindingRequestTest,OntologyUseConfiguredRuntimeTest' \
  surefire:test
```

T2—T5替换为各自列明选择器；仅涉及一个方法时用`Class#method`。失败须核是预期反例，GREEN必须零失败／零错误／未跳过目标检查；不自动扩跑全仓、不以旧报告计本轮通过。此命令为待执行步骤，本计划阶段未生成新POM或运行测试。

## 工时与交付

六单元合计约**20—32有效工时**，正式验证包含在内，模型／服务排队另计；T0—T2先交付约**4.5—7小时**的确定性修正与计量。T1／T2可独立开发，重型验证串行。完成T0—T2后按实际测试和准备耗时更新余量。

这不是395次重读，也不是几小时加提示词。主要新增工作在当前缺少的新答纠正／接受／替换／重开链，以及新R到量绑定的真实前置。若仅修明细、空B和硬门即可更快交付，但不能据此声称关系语义也已修好。

工时风险须明确：blocked项没有prepared，重准备仍需已验证大材料；先以2—4个代表任务检查单任务路径和同次读取计数，再继续其它真实受影响任务。若实际仍逐项重开完整父库，先报告这个具体接口缺口并更新估时，不把剩余逐项准备伪称已完成，也不静默追加全局缓存／存储重构。

最终交付：代码／版本及直接验证、受影响任务与处置、真实请求／raw／来源、正式发布／独立重开、同模板HTML、业务逻辑对照及剩余backlog。本计划不承诺模型零错误，不把未读任务写成无关系，不为了准时省略关键门。
