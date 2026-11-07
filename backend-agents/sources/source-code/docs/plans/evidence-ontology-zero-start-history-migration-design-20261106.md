# 已采用原答的零启动依据迁移设计与验证计划

状态为**指定真实范围已验收**。72 项定向测试通过。真实两代 v31 经正式 CLI 发布 v32，独立 JVM 重开及 Chromium 点击通过。详见[正式验收与守恒回执](../reviews/evidence-ontology-zero-start-history-migration-delivery-20261106.md)。

目标是在已认证的当前业务目录上，将**一个确切旧引文槽**从当前依据移入历史。保留业务字段、旧采纳记录、原答、原文及原来源路径。真实验收使用现有两代 v31，新增模型启动 0，395 项重跑 0，沿用正式 CLI、发布存储和 HTML。入口按记录、字段、采纳项和引文下标工作，框架不含客户记录 ID 或领域专用规则。

## 1. 已核真实正例

| 角色 | 正式发布和已采用原答 | 已核关系 |
| --- | --- | --- |
| 旧采用 | v31 `483d6e9f…`，`native:atom:bc4d6f7d…`，规则 `r25.meaning` | 提案原答 `16c63b068323…`，独立 CHECK 原答 `2ac59c25e295…`，决议 ACCEPT。证据索引 1 是更新方法内第 45–54 行。索引 0 是新增方法的另一条引用，单独保留。 |
| 后继采用 | v31 `72c247ec…`，`native:atom:a7a34632…`，同一规则和字段 | 提案原答 `921edb442f46…`，独立 CHECK 原答 `47b2865bb62e…`，决议 ACCEPT。索引 1 是同一更新方法内第 1–103 行，索引 0 是新增方法内第 1–102 行。 |
| 当前目录 | 后继发布 `72c247ec…`，父目录摘要绑定 `483d6e9f…` | 规范 JSON 值满足 `old.after == successor.before`、`successor.after == current.meaning`，且本例 `old.after != current.meaning`。两次更新方法材料对应同一快照、同一路径、同一文件摘要和物理行范围 1321–1423。 |

同一字段的三版内容可概括为：**采购入库单的交易单据必须具备结算账户** → **指定采购／销售子类型在两种账户方式都缺失时拒绝新增或更新** → **明确为采购、采购退货、销售和销售退货，并列出 `accountIdList` 为空且 `accountId` 为 `null` 的准确条件**。前两次已采用结果已经完成这两次改值；迁移前后均保留第三版的完整原值，不再修改规则文字、适用范围或拒绝条件。

本设计核过两代 `acceptedAmendments`、目录、四份 raw 的摘要、实际 JSON Pointer 和 CHECK 决议。完整引用以[旧采用回执](../../.workspace/live-second-layer-production-20261104/v36/formal/conservation-receipt.json)、[后继采用回执](../../.workspace/live-second-layer-production-20261104/v36-citation-correction/formal/conservation-receipt.json)及[来源核验回执](../../.workspace/real-v31-verification-20261106/source-and-raw-provenance-receipt.json)为准。[真实 v31 守恒清单](../../.workspace/real-v31-verification-20261106/record-and-archive-verification.json)给出四修复、三对采用和七条事实的准确地址及值摘要。回执用于定位与对照，实施时以 RunStore、原生日志和冻结源码重新认证。

现有 plan-v24/config-v37 是实时替换。它要求本次运行的原生 READ／CHECK，至少申请一次启动，还要求旧采用值和新提案值都等于当前字段。真实额度已用满 10／10。改旧原答、放宽同值门或以历史任务冒充本次任务，均会破坏旧合同。只改 HTML 则无法得到可独立重开的正式证据索引。因此选择独立的零启动迁移配方，复用 v32 存储、逐文件重算和展示。

## 2. 输入、验证及投影

### 2.1 选择和冻结

新增私有计划 `ontology-refinement-plan-v25`，保持原 `DERIVE_REVIEWED_BUSINESS_VIEW` profile，模式 `MIGRATE_SCOPED_EVIDENCE_HISTORY`。复用 `semanticHandoffCheckpoint`、`baseViewCheckpoint`、`expectedBaseCatalogSha256`、空 `tasks`。新增一个 `evidenceHistorySelection` 对象，含 `oldAdoptionCheckpoint`、`oldItemRef`、`oldCitationIndex`、`successorItemRef`、`successorCitationIndex`。首版每个计划处理一个旧槽，当前正式目录同时作为后继采用发布。该目录须是已完成 producer-v31/config-v36，旧采用发布须是它的直接正式父发布，且使用同一 handoff 和冻结来源。此有限首版覆盖相邻两代中的同字段迁移，包括同批出现其他字段修改的情况。跨多代、v30 缺具名 itemRef、候选、跨字段和异源保持待后续设计。

调用者提供选择，程序从已核发布计算前后值、原答位置、源坐标和证明摘要。闭合字段集合拒绝调用者填入 raw、字段值、CHECK、来源摘要替代件或 `readingBudget`。新冻结 `model-job-execution-config-v39` 保存规范计划、准确父发布和原 owner 引用、来源与存储控制、选中证明摘要；保留原来用于读取的历史配置引用。版本名称当前未占用，实施启动前复核。配置中如有原 Provider 设置，只沿历史读取合同处理，迁移分支不进入 Provider 认证、任务准备、预约或循环。

### 2.2 单一证明函数

1. **认证发布与出处。** 用原 `configuredArtifactReader` 重开当前 v31 与准确旧 v31。沿原冻结身份、实际父目录和两代原生执行收据，读取各自 READ／CHECK、raw、请求及冻结单元。复用 `reopenScopedLiveSessions`、`verifyLiveNative` 和原生日志认证。核两组各自独立的原答、owner、正式完成收据、目录和原答摘要、原 Pointer、提案 atom 与 CHECK 的 ACCEPT。旧项必须是旧发布相对其直接父的新增已采用项，后继项必须是当前发布相对旧发布的新增已采用项。先由当前 v31 Reader 按原路径重算并核验祖先。确认该链后，对直接父和父的直接父只按准确收据重取已认证的目录字节，用于读取这两个采用差量，不再各自重跑整条祖先链。用已认证目录及其原生执行中同一 `itemRef` 的来源证明，不接受仅凭层内标签、调用者摘要或任务前缀认定归属。认证器返回带身份的内部材料给投影，同一操作内复用已打开的目录，保持既有源码及原答核验。
2. **验证同字段链。** 两项必须唯一、同一 `recordRef` 和字段，均来自原 `RECORD_FIELD` 的已采用分项，旧项在当前累积列表仍与原发布逐值一致。按真实采用顺序，两项在同字段序列相邻，后继项为该字段当前最后一次采用。比较完整规范 JSON 值，要求 `old.after == successor.before` 和 `successor.after == current[field]`，并核类型化和通用记录的别名一致。缺值、冲突、插入中间修改或后继已被再次修订均拒绝。允许旧值与当前值不同。
3. **验证精确引文。** 校验两个下标和各自真实请求中的引文条目，解析到同一冻结文件、同一物理源码单元及同一字段用途。后继引文须不同且覆盖所选旧引文物理范围，范围来自正式源码 Reader，短 `unitRef` 相等不足以判定。选择本身由具名计划限定，范围包含只用作机械约束，不据此自动发现业务错误或提升审阅等级。本例旧索引 1 → 后继索引 1。确认旧槽尚未退役，后继槽有效且仍为当前。拒绝缺失、错行、异源、重复、循环或位置歧义。
4. **构造受限投影。** 从当前正式目录深拷贝派生视图，唯一业务可见变化是引文生命周期。生成现有 `evidenceSupersessions` 记录，用真实后继问题引用及两项/旧槽摘要，`newEvidence` 只载所选后继引文，旧新两组原答位置完整保留。重用现有证据索引构造，将指定旧槽标 `HISTORICAL`，后继槽为 `CURRENT`，未选槽继续当前。无 `itemRef` 的早期记录继续沿原入口展示并保留来源，禁止合成地址。`liveAmendments`、候选、引用、原答案和原处置全部按原值保留。`currentQuestionDispositions` 复制原 `liveQuestionDispositions`，表示继承的题目状态，本次没有新题目。比较完整 `effectiveCatalog`、其余派生层和 67 图的有序 JSON，差异越界拒绝。

失败以可公开的阶段和原因退出，例如 `EVIDENCE_HISTORY_PARENT_MISMATCH`、`EVIDENCE_HISTORY_UNAUTHENTICATED_ADOPTION`、`EVIDENCE_HISTORY_VALUE_CHAIN_MISMATCH`、`EVIDENCE_HISTORY_CITATION_MISMATCH`、`EVIDENCE_HISTORY_SLOT_ALREADY_RETIRED`。准备阶段拒绝无效计划，执行在安装前再次验同一证明。发布失败沿原生命周期保留 FAILED 和原因，不公布成功 checkpoint。重复提交对同一个不可变 v31 的同一选择，导出相同派生结果，原发布不被覆盖。已 FINISHED 的同一 run 使用查询，已经迁移的父版本或已退役槽拒绝再次迁移。

## 3. 最少生产改动和可达链

保留 producer-v32、原五文件地址、`ontology-scoped-relation-*-v5` 及 output-policy-v31。迁移使用新的私有输入 `ontology-scoped-evidence-history-input-v1` 和公开 `ontology-scoped-relation-recipe-v7` 区分计算方式。私有输入绑定两次采用的正式发布、已核原生身份和字段链见证。原 v37 的 recipe-v6、输入、绑定和重开保持各自合同。新配方使用同一 v5 输出形状及绑定位置：`inputSha256` 绑定证明，`sourceProjectionSha256` 绑定两段经认证的物理来源声明，`scopeObservationsSha256` 绑定空数组。任务列表为空，三项启动计数均为 0。两代历史任务只通过原答身份及出处引用，`historicalOutput` 继承当前 v31。模块上游复用已核来源引用、当前目录及私有冻结引用，再登记实际旧采用目录引用。无需增加公开文件或暴露私有源图。

| 文件 | 拟改接点 |
| --- | --- |
| [OntologyConfiguredRuntime.java](../../src/main/java/org/sourceanalysis/app/adapter/cli/OntologyConfiguredRuntime.java) | plan-v25 分派、v39 闭合冻结和严格读取。用同一 prepare 在 start、execute 和 `configuredArtifactReader` 重算；调用原分离执行器及发布器。带计划 inspect 核准确 run/plan。普通 inspect 仅对已认证的 v32 收据读取 owner 冻结的版本分派，区分 v37 实时阅读与 v39 历史迁移，查询阶段不重建原答链。 |
| [OntologyReviewedComposition.java](../../src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyReviewedComposition.java) | 增加前述迁移证明及投影入口，构造内部 `VerifiedScopedRelations`。拆开「v5 输出形状」与「实时执行认证」判断，复用五文件生成和索引，明确零启动。维持旧配方验证、证据保护和安全检查。 |
| [OntologyArtifactReader.java](../../src/main/java/org/sourceanalysis/app/runtime/OntologyArtifactReader.java) | 结构化业务阅读用 v5 输出形状选择 Schema，复用 `readScopedRelationView` 对上游引用、五件载荷、发布和继承状态重新认证并逐件比较。无需新 Reader 类。 |
| [SourceAnalysisCliCommandResult.java](../../src/main/java/org/sourceanalysis/app/adapter/cli/SourceAnalysisCliCommandResult.java) | 在已核分派后生成明确的历史迁移阶段及本次零启动摘要。计划精确查询可用既有 compact v2 形状，普通查询保持 v4 形状，均使用 `ONTOLOGY_EVIDENCE_HISTORY_MIGRATION`。QUEUED／FAILED 不宣告可读业务产物。 |
| [OntologyReviewedCompositionPresentation.java](../../src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyReviewedCompositionPresentation.java) | 沿用 v5 的 `evidenceIndex` 和同一 detail。按**引文槽**分列当前及历史，混合状态的旧采用项只将目标槽显示为历史。迁移显示沿用历史问题、历史原答及相应标签。Markdown、结构化阅读和 HTML 对同一正式索引消费。 |

以上为预计 5 个生产 Java 文件。`OntologyCatalogPublisher.publishScopedRelations` 已按 Verified 对象生成五件并交既有原子安装，`AtomicCanonicalPublicationEngine` 已验 v32 五件 v5；保持这些消费者现有行为。Skill、阶段交接及能力文档在实现后同步，若实现选择在能力清单公告 plan-v25，再将相应元数据与实际 CLI 一起验证。范围内不更改 Provider、预算 Store、源分析器、提示或模型 Schema。

正式链为 `start --target ontology-refinement --refinement-plan PLAN` → `execute-step --target ontology-refinement --run RUN --refinement-plan PLAN` → 原 Publisher 正式安装 → 新 JVM `artifact --run RUN --key ONTOLOGY_VIEW_HTML --max-bytes 16777216`。使用同一配置及明确的正式 Java17 classpath。执行和新进程读取均重新核父链和见证，Reader 用重算结果验证五件内容。正式 HTML 只用该 Reader 的返回值。准入保持 `WITHHELD`，语义状态和范围完整性沿 v31 继承。

## 4. 验证步骤与通过门槛

| 顺序 | 验证对象与做法 | 通过标准 |
| --- | --- | --- |
| 1. 基线 | 固定真实两代运行、正式目录、冻结源码、两组原答及 11 月 6 日校验回执。记录旧 HTML 内嵌数据、四／三／七、有序 67 图、5 件发布、76 个来源位置、已登记原答和共享账本前像。 | 证据完整。同字段值链、准确后继与两个索引明确。基线漂移先报告，保留原件。 |
| 2. 证明与投影 | 扩展 `OntologyScopedLiveV2AdoptionTest` 的正式采用证明用例。用两个已采用版本组成改值链，通过后仅转一个槽。定向反例包括值链断、跨字段、错误父、非本代采纳、缺真实原答或独立 CHECK、错下标／物理单元、换源、已退役和有效兄弟保护。保留原实时同值替代负控。 | 正例仅变目标引用状态，精确输出历史和当前条目，所有业务值及兄弟不变。反例在公开发布前失败。 |
| 3. 小型正式贯通 | 复用 `OntologyBusinessViewImportTest` 的持久配置和新 JVM 夹具、`OntologyScopedRelationArtifactContractTest` 的五件验证、CLI 摘要和展示测试。用已保存夹具建立两代，不在迁移阶段派发。加 Provider 入口计数哨兵、冻结计划篡改、来源漂移、旧 reader/recipe 和私有访问拒绝。 | start→execute→独立读取真正运行。查询只宣告已支持键，成功 0 次启动，错误分支无发布。v37 同值正负控及旧 v31 重开通过。 |
| 4. 真实一次发布 | 在受控正式配置和原归档只读输入上，串行运行一次 start 和一次 execute，保存命令、退出码、发布 receipt、共享账本及相关任务启动和终态文件前后摘要。用指定真实 r25 两代输入。 | 新 run 的正式 module receipt 为 v32、五件 v5、recipe-v7，正式状态为成功派生且准入 WITHHELD。新 `execution.tasks=[]`，启动、尝试、未知启动均为 0。原 357 个原生记录及 37 个外部历史记录与前像相符，无新预约、STARTED 或模型终态记录。 |
| 5. 独立重开和 HTML | 原执行 JVM 退出后，用新 JVM 的 artifact 完整验证五件并导出一次，保存实发 HTML 和 SHA。与 v31 导出按嵌入区比较，打开 r25 当前和历史依据，核证原答定位。其他查询键在小型正式贯通中逐个实际读取，真实范围只用一次完整导出及轻量 inspect。 | 旧 `wflo-head-update::source` 45–54 仅出现在历史槽，新 1–103 为当前。旧项索引 0、其他依据和所有历史位置仍可查。四条修复、三对采用、七条组成事实及各自条件、67 图、76 个有序来源位置、1,692 条成员来源和完整 `effectiveCatalog` 逐值守恒。原答、已登记归档及旧五件 SHA 不变，页面和产物与本次真实 run 绑定。 |

性能独立记录三段正式命令耗时、RSS、祖先读取次数及导出大小。真实 v31 独立导出基线为 447.248 秒，峰值 RSS 2,226,106,368 字节。新配方每次认证先走一次原 v31 Reader，再按收据读取两个已核目录和四份原答，不能按隔离夹具耗时估真实规模。重型验证串行，先用小型正反例过门，再做真实一次发布和独立重开。

验收分开记为程序链通过、真实指定迁移通过、历史产物守恒。实现后交付真实发布、重开、HTML 和逐项守恒回执。现有语义审阅及正式准入状态不由本次迁移升级。
