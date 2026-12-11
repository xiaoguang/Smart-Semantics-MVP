# 冻结源码续接前置：薄实施与验证计划

> 执行时使用 `superpowers:executing-plans` 按检查框推进。用户已批准本子计划实施。本轮生产接线和49项直接验证完成；真实写状态资格缺原owner证据，保持RUNNING，模型调用预算0。本子计划不替代原P0—P6，不自动恢复真实模型派发。

**目标：**零模型取得未启动关系任务的准确准备回执，安全收口已中断运行，补齐普通批次空绑定保护，再输出可核的局部补读/核对预算。

**架构：**Runtime拥有认证、CLI意图和收口；Executor复用原准备路径并阻止空派发；TaskExecutor复用保存结果认证；继续使用现有Store、Publisher、Reader和共享账本。诊断回执不是业务目录，也不能授予执行权限。

**技术：**Java17、现有Jackson/规范JSON、JDK文件锁、Frozen Reader及定向JUnit；真实模型启动0。

**设计：**[详细设计](../modules/evidence-ontology/continuation-preparation-and-recovery.md)。

**核查输入：**[续接资格报告](../reviews/frozen-source-continuation-eligibility-audit-20261109.md)、[407项清单](../../.workspace/continuation-eligibility-audit-20261109/task-continuation-inventory.json)、[123项未启动清单](../../.workspace/continuation-eligibility-audit-20261109/unstarted-task-inventory.json)、[旧预算及条件集合](../../.workspace/continuation-eligibility-audit-20261109/call-budget.json)。这些是定位输入，不能替代正式认证。

## 实际执行状态

[前轮实施报告](../reviews/frozen-source-continuation-remediation-implementation-20261109.md)及[本轮收口／预算交付](../reviews/interrupted-run-close-budget-production-delivery-20261109.md)分别拥有各轮实物。原清单继续保留；以下状态不把条件步骤改为已完成。

| 步骤 | 当前状态 | 真实剩余门 |
|---|---|---|
| T0 | **真实来源/控制指纹通过** | 收口拥有者/互斥资格另由T2锁内重新核验，不把审计引用当许可 |
| T1 | **真实43项处置及独立查询通过** | 43项均原PROVIDER_INPUT_UTF16容量阻断；原规则可派发0，改变表示须另准备及新身份 |
| T2 | **工程接通、真实材料门未过** | 隔离CLI正例、双JVM竞争、幂等、不确定结果及有界恢复通过；原命令／配置／run与会话退出已找到，但历史接受未接、精确OS字段未存；未执行close，RUNNING保持 |
| T3 | **普通空B及同批空／非空B发布重开通过** | 前轮保护保持；本轮补齐三入口中性组合夹具；历史9份空答和消耗不变，不外推语义通过 |
| T4 | **189相关任务处置及有界条件预算已交付** | 新审计75、复用43、联结71B；ready0／conditional57READ，正式S／P及核对／纠正输入未齐，123不是已证明够用的完整预算 |
| T5 | **最终49项、真实审计／新JVM查询及守恒通过；条件发布跳过** | 4,270原件、2,217运行／账本元数据与1,931预算文件集合保持；真实收口／发布／新图未执行，父计划未关 |

### 追加读取接点的授权与剩余边界

用户已明确批准仅追加Canonical的旧清单流式核验和PublicationSupport的旧清单流式恢复，继续T0/T1；原四文件范围由此增加为六个。两处已实现并完成真实门，最薄方向、反例与实测见实施报告。Reader获准作为第七文件后，纵切又确认Publisher两处同样限制。用户已批准Publisher作为第八文件，仅改两处条件，完整复用既有Factory证明；普通专用、mixed及语义命名发布／新JVM通过，临时围栏已移除。若还需新producer／冻结规则或第九文件，仍先报告。

此前9—13小时估计以四文件接线足够为前提，该前提未成立；不能继续拿它作全部剩余工作的承诺。

## 固定约束

- 不重跑395/407项，不重新技术采集、源码分析或客户构建；不新增业务、开发、诊断或审阅模型调用。模拟Provider使用隔离存储，计数单列。
- 原run、冻结配置、提示、Schema、原答、失败和额度原件不改；不恢复异常STARTED、不建新campaign、不重置三次或原3＋1。
- 保住四条修复、三对采用、七条事实和全部来源；不按名称/共表/外键合并，不手工补业务答案。
- 全局来源和逻辑身份认证保留；不展开未选完整配方、不常驻43份请求，不重复恢复旧历史目录。首次旧冻结认证若必须完整读取，应如实计量，不拿路由元数据代替。
- 每个代码单元执行直接反例失败→最小Java实现→相关检查通过→同步设计。只跑直接覆盖测试，重型命令串行；生产class来自正式Java17产物，不以tmp/workspace class覆盖。
- 原计划仍暂停。本计划内获准后的显式收口可写FAILED及私有运维回执；只读准备不得写生命周期、outcome或预算事件。真实读取/核对预算只生成方案，不执行。

## 需重点验证的五类输入

| 输入/风险 | 负责步骤与预期 |
|---|---|
| 查询子集43项错误替代原全范围身份 | T1：仍用原407范围摘要，已有请求控制样本指纹相同 |
| 请求准备成功却没有保存答案 | T1/T2：READY_MISSING_OUTCOME；可以明确中断FAILED，不能零启动发布完整目录 |
| 状态、账本、退出证据或执行者发生变化 | T2：锁内重新核对，拒绝；原Store不能被误称为摘要CAS |
| 新空绑定保护覆盖历史9份终态 | T3：先认证准确历史结果；历史回答/消耗保持，新空任务零派发 |
| 未决、隔离、模型NO_LINK被混为“无需调用” | T4：分别列集合及原因，只对已接受无关系免B，不补造结论 |

## 原步骤、输入输出和历史估计

本表保留最初工作分解和估计，不能作为当前剩余工时；原完成状态见上表及清单。最新剩余接线、继续门与7—12.5小时估计见文末“剩余薄实施工时与继续门”，不重复计算已通过的T0／T1。

| 步骤 | 输入与最小处理 | 交付及验收 | 有效工时 |
|---|---|---|---:|
| T0 冻结接点与可达正例 | 核原run/冻结/来源、实际退出观察、284次终态及额度；用一个已有请求验证原准备身份可再生 | 保护清单、准确G0及阻断。不能重现旧指纹/认证来源时先报告，不继续堆恢复代码 | 0.5—1小时 |
| T1 逐任务只读准备 | 复用Factory/Assembler和准确LOCAL前置；增加无派发准备入口及保存结果只读认证 | 43条实际回执，明确READY/缺答/容量/来源/未知；Provider和预算增量0 | 3—4小时 |
| T2 受保护中断收口 | Runtime增加显式意图、有限操作锁、锁内前像/所有权/账本复核；继续用原Store转换 | 合法正例RUNNING→FAILED；活动/漂移拒绝；重复操作幂等；是否可saved-only恢复另外判断 | 2—3小时 |
| T3 普通空绑定保护 | 两处B派发统一空菜单保护，准确已保存终态优先 | 普通/局部空B均零派发；合法非空正例、正确兄弟及历史9份回答保持 | 1—1.5小时 |
| T4 计算有限续接预算 | 联结57失败、43准备、71未启动B、9历史空B及47个关系前置；原账本只读 | 逐项复用/候选/缺证/需阅读清单、实际物理启动公式、余额与短缺；不预占、不启动 | 0.5—1小时 |
| T5 正式有限验收与交付 | 正式CLI、独立新JVM、来源/原答/额度及当前正式图守恒 | 各门分别报告；符合资格才saved-only发布/导出，否则交付FAILED及准确缺答，不制造新业务图 | 1.5—2小时 |

**约8.5—12.5有效工时，按9—13小时安排。** 没有模型运行时间。估计以G0可认证、四文件接线足够为前提；T0后按实际接点更新，不把原几十小时估计重新相加。退出所有权缺证只延期收口；独立的准备和空绑定保护可继续。未知机制缺口先列明，不扩大为全局恢复改造。

## 首批四个生产文件及追加读取接点

| 生产文件（均为src/main/java/org/sourceanalysis/app下） | 拟改接点 | 验证接点 |
|---|---|---|
| `adapter/cli/OntologyConfiguredRuntime.java` | `Arguments/Operation`、`executeStep`、`requireSavedPublicationRecovery`旁新增显式收口、配置与上下文认证、私有JSON摘要；原恢复资格不放宽 | 扩展`OntologySavedPublicationRecoveryTest`；新增`OntologyPreparationAuditCliTest` |
| `runtime/PersistedOntologyRunExecutor.java` | 提取复用混合准备循环的有限prepare-one接点；新增只读`inspectScopedPreparation`；B派发约2986、3280行改保护及历史优先 | 扩展`OntologyUseConfiguredRuntimeTest`中本次具名方法；新增`OntologyPreparationAuditTest` |
| `analysis/interpretation/ontology/OntologyTaskExecutor.java` | 在`existingUse`旁提供无配置/无派发的`inspectSavedUse`，复用原raw/报告重核和未知STARTED规则 | 新增`OntologyTaskExecutorSavedInspectionTest`；复用现有真实原答夹具 |
| `adapter/cli/SourceAnalysisCliCapabilities.java` | 只宣告已接通的inspect取证和显式收口选项，明确状态副作用 | 扩展`SourceAnalysisCliCapabilitiesTest` |

复用而不改：`OntologyRequestFactory`的准备/容量异常、Assembler的来源及端点检查、`OntologyUseJobOutcome.blockedNoValidatedBindings`、已有预算Store、五文件格式、模型Schema及提示。Publisher／Reader经单独授权只补普通分派，原证明和格式保持。定向验证可选现有`OntologyUseRequestFactoryTest`和`OntologyScopedBindingRequestTest`方法，不为复用重写它们。

用户另行批准`AtomicCanonicalPublicationEngine`及`OntologyPublicationSupport`两个旧LOCAL读取接点，详见上述追加授权与详细设计。其他新增生产文件或新存储/模型合同若成为必需，仍先说明真实阻断、最小变化及工时，补设计再实施；不以“薄修复”名义扩展范围。

## T0：先过材料门

- [x] 用现有核查实物建立边界摘要；核run、原请求、冻结、来源、原清单407成员及43子集，确认子集没有被加入新任务或技术邻居。
- [x] 选原191个联合终态中的一个已有请求作为控制样本，只用于验证原Factory身份可再生；它不成为新增阅读职责。核原profile、规则、提示、Schema、完整前置及原范围摘要，生成相同请求指纹。
- [x] 核原284次启动全部终态、在途0、剩余123及历史稳定目标；只使用原核验/读取能力，不调用bind/reserve创建新预算。
- [x] 已区分历史退出观察与执行所有权，准确缺项见本轮real-closure-evidence-assessment.json；预核NEEDS_OWNER_CONFIRMATION，未尝试真实close，未写状态。
- [x] 更新本节G0结果、可继续分支和估计。控制样本不能认证时停止对应历史再准备分支，明确需要哪一消费者，而不是更改旧摘要。

收口预核见`close-owner-evidence-precondition.json`：暂停收据记录run/PID/退出观察，线程转储只记录PID及CLI栈，request定位只证明run与文件。不能用三者的描述性拼接冒充程序认证的原命令／配置所有权。该门未闭合时按本计划停止收口分支；来源／控制、准备和空B等独立项继续。没有把未知退出原因认定为OOM，也没有执行状态转换。

## T1：零模型取得实际准备回执

**接口：**Executor `inspectScopedPreparation(AnalysisRunId runId, List<String> taskRefs)`读取已认证现有上下文，输出小型JSON；不得调用要求RUNNING的`execute`。TaskExecutor静态只读入口消费Store/run/phase/PreparedRequest，返回准确保存终态或空；未知STARTED抛明确拒绝。旧执行和该入口共享一套existingUse认证规则。

- [x] 有界认证、缺源／未知、容量及缺保存回答分别复用OntologyPreparationAuditTest、原Factory与TaskExecutor直接反例；完整覆盖接点和实际测试名见最终49项回执，不使用原拟定方法名冒充已运行。
- [x] 准备、混合C／B、路由及运维意图均有直接RED→GREEN日志；历史失败保留，完整来源失败不伪造逐任务准备结果。
- [x] 在Executor提取原循环的prepare-one共享接点，保持原参数、检查顺序及异常分类。只读循环逐项准备并立即释放；未知异常生成ERROR而不是合法阻断。共享认证失败则整份不完整，未到达成员列NOT_REACHED，不伪造43条任务准备失败。
- [x] 在TaskExecutor增加只读认证入口；先核Store/run/phase，复用原指纹、raw、校验报告检查。测试成功/Provider失败终态、错误来源/指纹、raw不符、未知STARTED及未保存可发送任务。
- [x] Runtime `inspect --preparation-audit true --audit-task-ref ... --format json`及按`--preparation-audit-ref`查询接线和私有内容寻址回执；不创建队列run或执行配置。首批REFERENCE已通过；本轮有限扩展为scoped CATALOG原R／C／B与真实依赖，参数和capabilities逐项一致，重复/未知/非原范围/不支持kind拒绝。查询已有回执不得重建材料。
- [x] 复用Factory现有`configuredCapacityFailureCarriesExactBoundedPreparationReceipt`和`providerCharacterLimitFailureReportsUtf16GateAndRetainsMeasurements`，验证实际异常计量进入审计，不计算第二套门。指纹生成前容量失败不补造fingerprint。
- [x] 跑上述定向检查GREEN，并同步详细设计当前成熟度。

**真实验收：**在一次正式Java进程中核43项旧规则准备结果，输出43条回执、总览和准确auditRef。11项下界只作参照，实际最先失败阶段以本次原规则准备为准。可发送而无回答必须报告READY_MISSING_OUTCOME。对现行精简表示的预览单列，不改变旧回执或旧请求身份。

<a id="protected-close-and-bounded-recovery"></a>

## T2：明确、受保护地收口和有界保存恢复

<a id="protected-close-and-bounded-recovery"></a>

依据[详细设计](../modules/evidence-ontology/continuation-preparation-and-recovery.md#interrupted-run-close)。原T0／T1、父P0—P6及历史失败保持。本轮仅继续修改Runtime、Capabilities及PersistedExecutor三处，不新增第九生产文件。

- [x] 原退出收据、线程记录、请求／配置及状态逐件核摘要；此前未查原工具记录；后续已找到准确命令／配置／run／会话退出。精确OS字段未存、历史接受未接，预核报告不是实际close拒绝，异常原因UNKNOWN。
- [x] 封闭声明核准确run/request/frozen/config/state与launch/exit对应；当前host／PID／起始身份、权限和其他活动执行者检查保持。PID不在及自报verified不授予资格。
- [x] execute、close及saved-only共用独立run操作锁；锁覆盖早返回／异常，预算锁不变。隔离两个CLI JVM竞争只一次非幂等转换；不将竞争close误认成旧活动worker。
- [x] 锁内认证后先存intent，原Store RUNNING→FAILED，再存result；重复操作幂等。缺result或写结果失败保留CLOSURE_RESULT_UNCERTAIN，不反造收据。准确close查询无派发／状态副作用。
- [x] 支持的旧scoped CATALOG在通用全树前进入原完整字节／逻辑SHA认证；类型化manifest继续交接。前缀只路由，其他已支持语义格式保持原Reader；来源漂移及非正规文件拒绝，不降级放行。
- [x] 实际测试用`OntologyInterruptedRunOperationTest`、`OntologyPreparationAuditTest`及`OntologyUseConfiguredRuntimeTest`中的protectedClose、mixedSavedOnly与semanticSavedRecovery方法替代原拟定名称；最终准确名单见49项回执。
- [ ] **真实收口未执行：**准确原命令／配置／run／会话退出现已找到；历史接受接线和精确OS字段仍缺，保持RUNNING；不得用程序正例、缺PID或新写声明替代历史证据。
- [ ] **真实saved-only未执行：**owner／生命周期未过，普通源及回答处置也不能由审计授予完整发布资格。无强制通道，不自动扩大文件或格式。

## T3：挡住新空绑定，保留历史答案

- [x] 前轮Executor／Reader／Publisher共用原空菜单证明，准确旧终态优先；本轮不重做其生产修改。
- [x] 本轮`mixedEmptyAndNonemptyBindingSiblingsPublishAndReopenTogether`用三中性共享入口，在同批实际Publisher／Store发布空B与非空B，新JVM查询通过。正确兄弟不因空菜单丢失。
- [x] 真实9份旧空B由原Factory及保存认证重核，raw／指纹／response／SUCCEEDED与启动消耗保持。它们不是新阻断，也不自动表示业务语义正确。
- [x] 原准确TaskExecutor及Factory反例保留；最终本轮49项不是前轮24项的累计重复计数。原拟定ordinaryMixed等名称不作为本轮已运行证据。

## T4：零派发处置与分段预算

- [x] 原43容量回执复用；新75目标（57失败、9其余R、9旧空B）经完整原冻结和Factory核查；相关189项逐一有处置，另218项不受本清单影响。查询子集不替换原407身份。
- [x] 71未启动B按准确依赖逐项联结为27失败／42空或隔离／2未启动；不是新准备71个完整B请求。未审NO_LINK不升级，不造非空菜单。
- [x] 现有终态／raw／指纹优先。56次max_output_tokens和1超时仍为57失败，服务原因本轮未解决；缺源与未知异常分开。读取不建run、不派发、不预占、不发布。
- [x] 原cohort及事件只读认证：407上限、284启动／观察／终态、在途0、余额123。新预算事件0；原三次和3＋1历史不重置。
- [x] 按准确taskRef及READ角色去重：ready0、conditional57、blocked9。每个条件READ上限1，仍需新请求冻结／诊断与明确授权；全部角色总额受当时原共享余额限制。
- [x] 预算安全、节点范围与执行授权分别报告；本轮授权／预占／启动0。`scopeFullyCovered`仅指首层准备闭包，本次91／314，不是二层业务覆盖。
- [x] 正式交接不足时交付不可执行草案：S／P、独立CHECK、CORRECT及其CHECK缺准确问题／字段／稳定历史，不能用私有JSON造VerifiedNativeHandoff。57READ不是完整新增调用总数，123未被证明足够。
- [ ] 完整未来S／P及纠正预算待正式交接；本轮不执行原ScopePlanner新分派或建立campaign。旧169仅历史条件集合，不作新申请。

[准确逐项处置和分段预算](../../.workspace/continuation-close-budget-production-20261109/zero-dispatch-dispositions-and-segmented-budget.json)。新表示未在此额外准备，旧43失败不能被当前表示静默覆盖。

## T5：正式验收、计量和交付

- [x] 正式Java17构建、定向编译／Surefire最终同次49项全过，无全仓套件。准确类／方法、SHA及构建日志见[交付](../reviews/interrupted-run-close-budget-production-delivery-20261109.md)。
- [x] 隔离scripted CLI完成合法收口、saved-only发布及新JVM重开；同批空／非空B与旧／语义路由兼容通过。未使用真实模型或手写业务修复。
- [x] 正常真实数据三进程已用完：第一次75审计完成但计时包装受sysctl限制；第二次同输入补齐RSS195.897秒／4.93GB；第三次新JVM准确收据查询1.072秒／88.13MB。旧43不重做，无第四次真实Java。
- [x] 4,270原件及四修复／三对／七事实守恒；2,217运行／账本文件及1,931预算文件集合保持。历史脚本误写空锁及排他恢复保留披露，本轮未写原件。
- [x] 原有HTML字节和业务数组保持；无新发布资格，不复制旧图冒充新导出。未进行新图点击验收，既有SVG鼠标误命中不随本轮关闭。
- [x] 最终JAR在实测后补语义路由兼容，最终49项通过；相关只读方法和消费者字节一致，无第四次真实复测，不声称整个最终JAR性能重测。
- [ ] 真实收口、真实saved-only发布／新HTML仍缺上述前置；没有将条件跳过标成实际通过。

## 工时与完成判定

原获批剩余范围估计7—12.5有效小时（收口证据0.5—1、受保护收口／有界恢复3—5、处置1.5—2.5、预算1—2、交付1—1.5），保留为规划估计，不以模型等待或工时估计替代证据。现生产接线、零派发核对和条件分支交付完成；补证等待及未来真实阅读不在该估计内。

最终交付见[本轮报告](../reviews/interrupted-run-close-budget-production-delivery-20261109.md)：三个生产差异、最终49项、原件与账本、189项处置、三次实际进程及来源／性能边界齐备。真实旧run仍RUNNING，不具备本轮真实发布条件。工程通过、材料门未通过、真实恢复未执行、全部语义未验分别报告；父计划不关闭、不自动重试57／123／395／407项。

## 后继设计引用

原命令缺失判断已由[重新核查](../reviews/historical-execution-evidence-reassessment-20261109.md)订正。[历史接受、正常观察和真实集中验收计划](historical-execution-and-real-e2e-acceptance.md)待批准执行，不替代本页已完成工程门或原失败。本页真实收口／发布仍未执行。
