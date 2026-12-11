# 双向审计整改实施与验证计划

> 执行入口由用户在 Plan 模式触发。执行时按既有规范选用 executing-plans 或 subagent-driven-development。当前已由用户触发。各工作单元按实际验证标记。

**目标**　关闭 A01—A11 在[详细设计](evidence-ontology-bidirectional-audit-remediation-design-20261105.md)所定范围内的生产差异。A10完成实际能力发现和显式配置交接，自动生成本体配置留在范围之外。

**架构**　复用现有技术及本体 Reader、首轮任务冻结、第二层采用、正式 Publisher 和独立重开。首轮 v38 与第二层 v37 为独立私有配置。后者统一发布 producer-v32 和原地址五文件 v5。现有公共 Agent 与 CLI 命令保持。

**技术**　Java17、现有 Canonical Store、Jackson／Schema、JUnit、scripted Provider。正式路径不依赖临时产物或新服务。

## 范围、顺序和估时

- 本计划继承原审计与[详细设计](evidence-ontology-bidirectional-audit-remediation-design-20261105.md)。已交付生产分支和旧真实产物保持原身份。
- 新增业务模型启动为0。现有源码、原答、接受决定和历史额度只读，不重跑395项、JDT、客户构建或源码分析。
- 每个工作单元先固定直接反例，再做最小 Java 变更、定向测试和同步所属设计。未经直接验证的实施项保持待验。
- 每次正式检查记录实际命令、来源、schema／producer、退出码、守恒及未通过原因。重型命令串行；全仓测试另行授权。
- 主要依赖为 P0→P1→P5、P0→P2→P3→P5、P0→P4；最后 P6 核总交付。P2/P3 共用 v37，仅在 P3 走通全部发布消费者后启用新写版本。

| 工作单元 | 审计项 | 预计有效工时 | 完成条件 |
|---|---|---:|---|
| P0 固定对照 | 全部 | 1–2小时 | 版本、证据、反例和授权边界确定 |
| P1 首轮技术交接与校验 | A01、A11、A06 | 4–7小时 | 真实技术引用和请求上下文进入新冻结，旧回放仍可重建 |
| P2 第二层补文与局部失败 | A02、A04、A05 | 6–10小时 | 授权、逐题处置和隔离可确定重建 |
| P3 定向替代与正式存储 | A03，整合A02—A05 | 5–8小时 | 两代正式发布和独立重开，当前依据可查 |
| P4 入口证据失败诊断 | A07 | 2–4小时 | 容量失败真实保存，独立 inspect 可查 |
| P5 CLI 与 Skill | A08—A10 | 3–5小时 | 阶段、版本、查询键和公开交接准确 |
| P6 有限贯通与交付 | 全部 | 2–3小时 | 合同、实发请求、来源与历史守恒回执齐备 |

合计**23–39小时有效工作**，是首次估算。P0根据直接反例、历史夹具和正式构建情况更新。模型阅读时间为0。

## P0　冻结对照与验证入口

- [x] 记录 Git 提交、当前工作树、正式 Java17 与工具链、受保护的生产及样本摘要。核 v37／v38、plan-v24、producer-v32、scope-v3和policy注册的占用；保留预存改动和现有 v23→v37 拒绝反例。
- [x] 固定可读旧技术 Step05 v2、旧首轮结果、已发布 v31 依据及保护回执。记录 r25 在真实 v31 中的两个已采用位置，旧45—54行、新1—103行。正式新旧发布测试使用隔离夹具，历史账本只读。
- [x] 按[审计矩阵](../reviews/ontology-from-source-bidirectional-audit-20261105.md#二代码不匹配矩阵)区分实物和代码路径，固定下列最小触发及定向入口。P0 的基线固定不计为 P1—P6 通过。

基线回执见本工作树的 `.workspace/audit-remediation-20261105/`。Java 17.0.19 离线生产编译通过。普通 Maven 测试编译遇到既有 `EntryCodeCollectorTest` 的符号错误；按 P6 的定向方案使用 Maven 生成 test classpath、Java17 编译直接测试及其必要夹具，再执行 Surefire 选择器。CLI 基线 8 项通过。已固定 Step05 索引、首轮结果及真实 v31 日志、目录、覆盖、准入和 HTML 的摘要。A02 的跨问题补文引用反例、A10 的实际 CLI 菜单广告反例已复现。

| 审计项 | 基线触发与证据 |
|---|---|
| A01／A11 | 实际 Step05 生产夹具的 R1／R2 进入旧持久化版本门被拒；v2 包装内确认请求的 ID 未被带入首轮，实物反例见 `p1-red-a01.log`、`p1-p4-red-a11-a07.log`。 |
| A02 | 同一段物理源码授权给保存问题后，被另一问题引用且未诊断。直接反例见 `p2-red-a02.log`。 |
| A03 | 真实 v31 的 r25 同时保留两个已采用依据，无替代回执。见 `p3-r25-historical-observation.json`。 |
| A04／A05 | 旧正式消费者按完整配对投影，未配对问题缺逐题处置；私有字段检查在整个文档出口拒绝。以这些路径和同批有效兄弟建立隔离夹具，是否可正式保存由 P2／P3 实证。 |
| A06 | 历史曾把一元除法可审列作缺陷并增加公式元数门；按当前职责取消这一业务正确性要求。原测试/实现/报告是旧事实，新生成移除该门，仅读取旧件时保原报告。 |
| A07 | 真实组装夹具超过单入口字节上限，旧 CLI 返回通用退出2。见 `p4-red-capacity-hard.log`。 |
| A08／A09 | 混合阅读原摘要只有通用阶段；旧显式计划查询缺精确历史分派。前者见 `p1-computation-and-p5-mixed-red.log`，后者按旧分派代码及原样 plan-v19／v20／v21 定位。 |
| A10 | 现有实际 `SOURCE_MENU` 查询未列入能力清单。见 `baseline-capabilities.json`、`p5-red-source-menu.log`。 |

## P1　首轮真实技术交接及记录校验

**生产位置**　`PersistenceMaterialReader` 的 Step04 开启和索引解析；`OntologyConfiguredRuntime.prepareEvidence/hydrateTechnicalSupport/prepareScoped/reopenFrozen`；`OntologyUseExecutionPreparation`、`OntologyUseMaterialPreparer`；`OntologyUseExecutionContext.ScopedBinding`、`PreparedOntologyUseRequest`、`OntologyRequestFactory.useFingerprint`、`OntologyResultValidator`。需要确认执行器精确复用、outcome rehydrate 及发布 Reader 仍走各自策略。

- [x] 从正式发布的 R1／R2 和 Step05 v2 启动本体，覆盖准确对应、同源异链、缺半对，以及两个确认请求的字段保留。已有物理调用正控和伪调用隔离保持。三个新反例从实际发布的 Step04 材料分别投影错误索引头、未知描述符和混搭 producer，由同一正式 Reader 拒绝。见 `p1-final-persistence-shape-controls-02.log`。
- [x] 历史完成：在 `OntologyUseRecordValidationP06Test`、`OntologyUseRecordValidationP07Test` 核一元／二元DIVIDE和依赖隔离。这项专用业务校验不再是新生成目标；旧结果不改，新的移除验收改为可解析公式照实保存、真实引用准确、有序输入保持。
- [x] 按设计实现真实版本分派、v2 请求装配和新校验策略。v38 在准备前选择新投影，冻结后重开使用同样策略。旧冻结分派保持原规则，已冻结策略进入新指纹和验证。
- [x] 用正式 `start → execute-step → Step06 发布 → 新 JVM artifact` 核脚本捕获的 `uses[]`、原 requestId、页面、HTTP 和物理源码。直接投影测试另外核有序参数，历史 v16、P08／P09 正控及旧校验规则另测，v38 Step07 四种阶段或依赖也有配置检查。历史 v12／v30 所有既有形状的完整跨策略重放继续保留为验证边界。
- [x] 更新入口证据和首轮输入／响应合同的实际版本和验证范围。

定向测试入口为 `TechnicalAnalysisSourceAdmissionTest` 的上述方法及新增方法，`OntologyUseMaterialPreparationTest`、`OntologyStep05ReopenReuseTest` 的成员反例，`OntologyUseConfiguredRuntimeTest#scopedDefaultSingleExecutesLocalStep06V4AndFreshReaderReopens` 和 `#scopedComputationExecutesWithoutStep06AndPublishesFiveFileStep07V4` 的相关 fixture，以及 `OntologyUseExecutionP08Test#sameRunRetainsTerminalOutcomeAndCrossRunReusesOnlyCompleteExactMaterial`、`OntologyUsePersistenceP09Test#publishesActualLocalOutcomesAsV2ThreeFileCheckpointAndReopensFreshly` 的历史正控。保存新的安全报告，不改旧报告摘要。

**当前验证边界。** 正式保存的合成 R0／R1／R2 和 EntryEvidence v2 已经 `OntologyMaterialAdapter` 与配置运行时读取。同一 R0／R1 的另一有效 R2 被拒绝。实际配置 CLI 完成 start、一次脚本 Provider 执行、Step06 保存和独立 JVM 的 inspect／`ONTOLOGY_TASK_RESULT` 读取，并对照捕获回答。实发捕获证明 requestId、页面、HTTP 和源码可达。两个确认请求、实参、共享页面、身份或页面错误、公式元数及失效依赖由直接测试覆盖。历史 P08／P09、v16 续跑与 v38 四种阶段有定向控制。v12／v30 的完整跨策略重放、坏 Step04 数据的物理存储损坏及真实业务语义不计作已通过。请求、schema、回答、inspect 和任务查询见 `.workspace/audit-remediation-20261105/p1-formal-retained/`。

## P2　第二层授权与逐题处置

定向验证已覆盖授权、旧合同分派、原答和逐题回执。`p2-p3-final-local-green.log` 的67项通过；`p2-scoped-live-loop-final-02.log` 的14项包括实际脚本阅读请求同源补文、纠正使用精确问题／目标／操作授权、独立核对以及重新认证私有日志。额外终态反例从脚本读取日志移去最后一次核对后，不能用更早的核对把该题标成完成，见 `p2-p3-terminal-observation-green.log`。替换被阻断时旧引文保持当前，合格独立兄弟仍可采用；同题接受其他陈述时仍显示依据替换未完成。正式 v32 新 JVM 已验证逐题查询与依据分开。

**生产位置**　`OntologyConfiguredRuntime` 的 scope 冻结、`scopedLiveGoals` 和 `liveNativeInput`；`OntologyRecordCorrectionLoop` 的补文、阶段准备和已有日志重开；`OntologyRefinementMaterial` 的提案／CHECK 引文诊断；`OntologyReviewedComposition` 的逐题处置、公开候选和安全投影。复用 `OntologyBusinessRefiner` 日志和原预算。

- [x] 加冻结合法菜单、仅 SAVE 授权、跨问题引用、跨操作引用、越权 CHECK、菜单有但本轮没取得正文的正反例。正式原生 Loop 的正例从 READ 的缺文请求推进到 CORRECT 和独立 CHECK。
- [x] 加同批完成与未取得完整配对的处置控制，以及可采用兄弟加私有路径坏叶。独立覆盖未知终态、拒绝预约及末次核对丢失；正式两代夹具覆盖合法正向保存。
- [x] 接 v37 的权限映射、`scopeObservations` 和局部公开隔离。用 frozen goal、原补文请求、真实日志／有界执行回执重建。模型材料及公共出口按各自权限读取，授权映射留在私有来源记录。
- [x] 运行 `OntologyScopedLivePlanRuntimeTest`、`OntologyScopedLiveLoopTest`、`OntologyScopedLiveMaterialV2Test`、`OntologyScopedLiveDispatchTest` 和 `OntologyScopedLiveV2AdoptionTest` 直接相关方法。产物级验证由 P3 完成，旧版本保留原分支。

## P3　依据替代及第二层正式发布

**生产位置**　`OntologyConfiguredRuntime` 的 plan-v24／scope-v3／config-v37 严格读取、冻结和 ancestry 认证；`OntologyReviewedComposition` 的准确旧引文选择、未变业务前像及 `evidenceSupersessions`；`OntologyCatalogPublisher`、`OntologyArtifactReader`、`AtomicCanonicalPublicationEngine`、正式 policy 资源及 `OntologyReviewedCompositionPresentation`。业务读取投影及查询按已有统一结构接同一索引。

- 依据替代夹具经正式 Publisher 发布 v31 和 v32。新 JVM 从冻结源、私有原生日志和父目录独立认证，读取六个公开键并拒绝私有来源图。HTML 与同次直接 Reader 逐字节一致。内置浏览器分别打开 CURRENT 和 HISTORICAL，确认各自单元、行号及 READ／CHECK 摘要。详见 `p3-fresh-jvm-05-final-production.log` 和 `.workspace/audit-remediation-20261105/p3-fresh-browser/`。
- 配置式夹具经正式 CLI 从可认证 v34 前代启动 v37，执行实际脚本 READ／CHECK，发布 v32。另起 JVM 按准确计划 inspect、读取目录和准入及导出 HTML。该范围没有允许修改的字段，问题保留 UNRESOLVED，有效目录逐值保持，准入为 WITHHELD。见 `p3-configured-v37-05-exact-inspect.log`。

- [x] 两代小型正式夹具覆盖旧引文、值不变的新依据与独立 CHECK。采用和替代见证的直接反例覆盖错字段、错来源、旧槽错误、重复选择、前像不同及有效兄弟。
- [x] 实现回执、视图、版本门及五文件写读。Reader 从冻结与实际日志重建。A04 未完成题目、A05 安全隔离和有效兄弟的直接测试，以及正式 v32 逐题查询均通过。全失败且无完整配对保留失败出口。
- [x] 新旧正式存储合同的定向检查通过，含 v31 和 v32 五件正例、缺件、错版本、私有来源和合法旧依据。正式准入在两条夹具路径中保持 WITHHELD。
- [x] 从新 JVM 读 v32 artifact 并导出 HTML。对照整个 `effectiveCatalog`、当前与历史依据、非目标对象和关系、四份脚本私有 raw、来源与隔离账本。实际检查当前和历史来源入口。真实旧 r25 用只读对照，不消耗已满额度，不新发真实后继。
- [x] 第二层详细设计记录正式 v37／v32 接通。配置式派发与两代引文替代分别记录。

配置式验收使用独立测试账本。v34 的 reviewFinish 由隔离 Store 中的实际脚本执行记录和剩余额度快照构造，沿原版本合同认证。真实 v31 前代的十次首批额度已经耗尽，本轮只读核验原件。

## P4　容量失败可查

容量回执、BLOCKED 输出、独立查询和 CLI 分派已接线。单入口夹具覆盖单入口字节和整包字节超限、FAILED 独立重开、请求 SHA／问题摘要篡改拒绝，以及三项实际值同时恰好等于上限时成功发布。专用两入口夹具经过正式配置 CLI，实际入口数 2、上限 1、退出码 3，独立 CLI `inspect` 及 Agent 重开同一失败，核得 `FAILED`／`BLOCKED`、单位 `ENTRIES` 和相同回执，无成功 Step05 出版。见 `p4-two-entry-count-cli-02.log`、`p1-p4-p5-acceptance-green.log` 与 `p4-final-capacity-controls.log`。

**生产位置**　`TechnicalAnalysisConfiguredRuntime` 的 ENTRY_EVIDENCE_V2 组装、输出和 FAILED 观察；`RunStoreBootstrap`、`AnalysisRunRegistry`、`FileSystemAnalysisRunRegistry` 的窄 per-run 诊断；CLI 失败摘要。继续用现有 `TechnicalRunOutput`、`TechnicalProblemReference` 和 Agent 状态迁移。

- [x] 在 `TechnicalAnalysisSourceAdmissionTest` 核入口数、单入口字节、整包字节的超限及临界成功用例，含实际独立查询及请求 SHA／问题摘要漂移拒绝。旧技术失败接口由现有控制保留。
- [x] 按设计只捕获两类容量异常，保存绑定回执及 v8 BLOCKED 输出。字节超限组装 exit 3，独立 inspect exit 0 显示 FAILED。不存在成功 Step05 或公开证据键。
- [x] 验证上游引用和内容摘要保持，其他配置／来源错误保持原出口。修订入口证据容量和技术 CLI 文档。

## P5　CLI、能力发现和 Skill

scoped v4 摘要、已核发布收据的查询键映射、v19–v21 精确计划查询、SOURCE_MENU 发现及配置诊断均已接线。实际保存的 v19、v20、v21 以原计划经独立 JVM 查询为 FINISHED／v2，同版本变更计划被拒绝。隔离配置夹具补排队、完成、失败及错版本／归属查询。计算夹具逐一读通 v4 四个整件查询键，混合夹具读取 TASK_RESULT 及 v5 四个整件键。v37 经过正式配置 CLI 发布，v32 六个公开键逐个读取，私有来源图拒绝。普通 inspect 的完成阶段依据已核 producer 版本，第二层不会继承前代的首轮标签。

**生产位置**　`SourceAnalysisCliCommandResult`、`OntologyConfiguredRuntime.inspectOntologySummary` 及 start/execute JSON 分派；`OntologyArtifactReader` 的有限公开路由；`SourceAnalysisCliCapabilities`；`skills/source-analysis` 的本体、技术引用说明。

- [x] 通过 `SourceAnalysisCliCommandResultTest` 与配置运行时的定向检查核首轮各阶段、混合、缺有界阶段依据及无发布结果。历史 v1／v2／v3 摘要有直接回归。隔离真实注册的 v19／v20／v21 查询排队、完成和失败，失败来自单独的隔离运行状态，未启动 Provider。准确计划、错版本归属及变更计划分别验证。
- [x] 在 `SourceAnalysisCliCapabilitiesTest` 加 SOURCE_MENU 发现，并连接已有任务菜单实际 fixture。测试准确任务和错误任务／缺 task-ref。清单摘要不符给出受控诊断，无入队和 Provider。
- [x] 实现 v4 摘要和实际公开 key 分派，复用 receipt/库存。v19—v21经原冻结认证复用紧凑 v2 输出。已更新 capabilities 及 Skill，保留显式配置方式和精确已存输入。
- [x] 用 `OntologyScopedRelationPlanRuntimeTest`、`OntologyBusinessViewImportTest` 及实际配置 CLI 核可读键和私有 SOURCE_MAP 限制。普通 inspect 只用已核发布收据选择输出与阶段，不额外打开配置、原答或材料。更新阶段交接设计。

## P6　有限正式贯通与交付

- [x] 按 Java17 正式构建，相关选择器串行执行。项目已有命令形状如下，每次只取当前工作单元的直接测试。

```bash
JAVA_HOME="$SOURCE_ANALYSIS_JAVA_HOME" mvn -t .mvn/toolchains.local.xml \
  -Dtest='OntologyUseRecordValidationP06Test,OntologyUseRecordValidationP07Test' -DskipITs=true test
```

- [x] 保留不相关 `EntryCodeCollectorTest` 的普通 testCompile 报错。按已有验证流程用实际 test classpath 定向编译直接测试到正式 target，运行相同 surefire 选择器。生产 compile 独立通过。
- [x] 保留正式技术发布到首轮的实发请求、第二层两代发布和独立读取、失败查询、历史摘要及 HTML。隔离目录逐值核对，历史 11 件及 v31 五件逐件验证，原四条修复／三对采用／七条事实保持。执行、合同、业务审阅和正式准入分开。
- [x] 在[交付回执](../reviews/evidence-ontology-bidirectional-audit-remediation-delivery-20261105.md)逐项列出 A01—A11 的实测与范围。Java17 正式编译及 23 项最终定向检查通过，配置贯通用例 37.95 秒。新增业务模型调用为 0。记录已测用例与历史只读校验，客户规模的重复读取及 RSS 继续待测。

P0—P6 有限工程验收完成。各项以本清单及交付回执的实测为准。全范围业务语义复核、自动生成本体配置、真实 v31 迁移及广域性能测试各自保留原边界。
