# 双向审计整改详细设计

本设计处理[双向审计 A01—A11](../reviews/ontology-from-source-bidirectional-audit-20261105.md#二代码不匹配矩阵)，保留此前[生产整改计划](evidence-ontology-production-remediation-implementation.md)和[第二层有限交付](../reviews/evidence-ontology-live-second-layer-production-delivery-20261104.md)的历史范围。设计推导和实测分开记录，当前验收状态见[实施清单](evidence-ontology-bidirectional-audit-remediation-20261105.md)及[交付回执](../reviews/evidence-ontology-bidirectional-audit-remediation-delivery-20261105.md)。

## 1. 目标与边界

- 让真实技术产物可按准确版本进入首轮。模型收到的确认请求必须包含原页面、请求、参数和对应源码。
- 首轮只隔离有明确结构或依赖问题的记录。第二层保住可用依据、独立核对、局部失败及正确兄弟。正式视图区分有效依据和旧历史。
- 让 CLI 的阶段、失败和可读产物与实际保存状态一致。Skill 继续用显式本体配置及准确上游引用。A10 本轮选择修能力发现和交接说明，保持现有配置准备边界。自动生成本体配置属于另外的功能。
- 沿用 Java、现有解析器、Provider、五个公共 Agent 方法、八个步骤和正式存储。默认 Activity／Process、旧材料、旧请求、旧 Schema／提示、原答、源码、接受记录和额度账本按既有版本读取。
- 不重跑395项或源码分析，不新增业务模型调用，不迁移或改写已发布结果。拟验证采用正式入口和隔离的 scripted Provider。当前真实第二层历史额度照旧。合同、业务语义、正式准入仍分别报告。

## 2. 首轮输入和校验

### 2.1 持久化补充按准确产物版本读取（A01）

入口是 `OntologyConfiguredRuntime.prepareEvidence → hydrateTechnicalSupport`。保留导航与持久化引用同时给出或同时为空的条件。空对沿原有限材料路径。非空时先从认证过的 EntryEvidence v2 provenance 取得准确的 applicationDiscovery、navigation 和 persistence，对照输入引用和当前准备版身份。Step05 声明这条上游链时，同源的另一条有效链也不能代替它。历史材料缺这组三元证明时沿历史合同，不能用缺字段放行新配置。

在现有 `PersistenceMaterialReader` 增加限于技术补充用途的严格分派入口。以已核 Step04 载荷描述和正文头部共同选择准确组合。当前 Step04 的认证描述符为 `persistence-material-index-v1` 时只接受正文 producer `persistence-analysis-v2`，对应 module v2 的实际产物。描述符为 `persistence-material-index-v2` 时只接受 `persistence-analysis-v3`，对应历史 module v3。分派依据是已核 Step04 描述符与头部，沿用现有技术 step store。两条路径共用现有前序核验，另核索引正文声明的导航引用与已核 receipt 一致，以及 snapshot 属于选定准备版。未知或混搭版本硬拒绝。禁止先试 v3 再吞异常退回旧读取。输出仍为原 `PersistenceMaterialIndex`，由现有 `OntologySourceSupport` 接收。

**端到端推导。** 技术组装的 R0／R1／R2 保存引用已由 Step05 Reader 认证；严格分派接受当前真实版本而保持原上游门。配置本体 `start` 可据该同一链构建并冻结语义任务；`execute-step` 重开同一冻结记录并重验引用。扩展现有真实组装夹具跑到本体执行、发布和独立查询。需实跑同源异链、错误 header、错版本、两引用缺一和历史 v3 正例。仅 Adapter 返回 corpus 不算通过。

### 2.2 按已核请求结构装配真实用途（A11）

`OntologyUseExecutionPreparation.prepareSourceAligned` 把已认证入口产品交给 `OntologyUseMaterialPreparer`。新规则按产品版本读取 v2 的 `frontend.requestUses[].request` 与 `frontend.candidateRequestUses[].request`。两类使用内层的 `requestId/pagePath/sourceSha256/instanceKey/httpMethod/rawUrlExpression/argumentBindings`，外层 resolution、源码单元与上下文引用按原类别保留。确认项不降成候选，候选项也不升级。用真实 requestId 和文件身份核页面成员；确认项缺身份或串页形成可定位准备缺口，不能以数组位置冒充真实身份。保留旧合同的平铺读法。相同文件中的不同请求及来源用途仍独立，参数顺序保持。

**端到端推导。** 实际 Step05 生产者与 Reader 保留嵌套确认项，Preparer 解包后交由 `OntologyUseRequestAssembler.selectedUses` 选入实发请求。测试检查 Provider 捕获的内容和源码闭包，至少两个不同请求的参数、页面、代码单元互不串用。修复会改变受影响材料摘要、任务身份、选区和请求指纹。冻结和重开都先选新旧准备规则，再重算这些身份；不能把新任务当成旧缓存命中。比较同一保存基线的旧新职责和依赖差异。395是历史样本分母，数量变化须能指到实际受影响用途。

### 2.3 逐记录校验公式与实际依赖（A06）

对新首轮执行，扩展 `OntologyResultValidator` 的已有记录分派和依赖传播。按 wire 已存在的字段检查 LOCAL `measures[].expression`、`metrics[].formula` 与 COMPUTATION `transforms[].expression`。复用已有元数谓词，DIVIDE／SUBTRACT恰两项、IDENTITY／ABS／NEGATE恰一项，既有一项以上规则照用。当前合同仍允许的其他操作不由此推断新元数。仅将已登记的 MEASURE／QUERY／CALL／TRANSFORM 类型化操作数注册为依赖，按原相对命名空间或真实前置解析，BINDING／LITERAL 不被当成记录地址。操作数顺序及重复保持。存在但无效的实际依赖使依赖者降为隔离；原始响应、结构合法性与无关兄弟保持。程序仍不能从元数推出业务口径正确。

历史精确复用和 `OntologyUsePublishedOutcome.rehydrate` 会重算旧报告，所以报告规则必须由原准备身份选择。新私有冻结配置拟用 **v38**，`firstLayerRules` 精确绑定 `materialProjection` 与 `validationPolicy`。新标准 scoped 入口选新两项；显式 affected 入口沿被选择的已认证任务与前置身份，要求沿原身份回放时用旧规则，新的来源重建和校验只能随 v38 冻结，禁止把旧地址直接当成新地址。旧 v12／v16／v30 和非 scoped 路径保持各自规则及指纹字节。新规则在准备请求的内部身份与 `OntologyRequestFactory.useFingerprint` 明确参与绑定。新版本标记进入 `PreparedOntologyUseRequest` 的程序侧绑定，不进入模型提示或回答。公开 outcome/发布合同在形状兼容时保持，旧公开 Reader 核已保存报告，旧私有 replay 按已核旧策略重算。新发布再以新冻结策略复核；摘要不能靠调用方自由传入。

**端到端推导。** 执行器用已冻结请求处理实际 raw，记录校验后依赖传播，再由 Step06／07 Publisher 保存原答引用与报告。新 JVM 独立读到相同报告和可用兄弟。测试用一元 DIVIDE、正确二元及已隔离的真实操作数贯穿。另保存一条在旧规则下确实获可审状态的一元旧样本，验证旧回放严格等值，新规则单独隔离。旧／新交叉复用必须拒绝。若旧报告无法按其原版本重建，应在该门定位，不能改旧摘要。

## 3. 第二层采用、来源与发布

采用**一组后继版本**覆盖 A02—A05。拟用 plan-v24／scope-v3／config-v37，native input-v3／binding-v5／recipe-v6／view-v5，producer-v32、原五文件地址的合同 v5、output-policy-v31。版本在当前源和资源中未被生产分支占用，实施首步再核。现有 scoped-live-v2 的模型材料、回答、提示和 schema保持，新增授权、选择和执行观察均为私有冻结内容。v22／v35／v30及 v23／v36／v31 按原 writer／reader 及 canonical 规则重开；新分支允许经完整认证且适用的 v34／v35／v36 与 v37 前代，祖先逐个按其自身协议核历史额度，v23 的原父版本门保持。新版本只在同一正式发布链完整注册后启用。

### 3.1 补文单元保留引用授权（A02）

在现有 `scopedLiveGoals` 与 `OntologyRecordCorrectionLoop` 准备绑定中，把正文与权限分开。初始已选物理单元保留冻结 scope 权限。补入单元只保存一份正文，授权关系绑定到实际菜单项、经验证的提出轮次、questionRef、允许目标和操作集合。菜单操作必须属于问题的操作集合，授予的范围以菜单为上限。按 `missingSources` 的现有问题级表示处理，目标或操作无法由冻结问题和菜单唯一约束时保留缺证，禁止扩大补文授权。已知操作的陈述使用其操作引用，只有可由问题唯一确定的操作才可从上下文恢复。空操作不覆盖任意操作。

`OntologyRefinementMaterial` 按同一 atom 的问题、目标及操作分别检查提案和 CHECK 的引用，先核物理边界再核授权；CHECK 使用其核对的实际 atom，不能换成另一问题。投影和 fresh Reader 调同一检查。重开按真实前序回答、批准补文和冻结菜单重建新增单位、顺序及权限，再核阶段请求和私有绑定摘要；冻结菜单中存在但该轮未补入的正文没有引用授权。跨问、跨操作或超行生成具名 atom 诊断，合法兄弟保留。

**端到端推导。** A 的补文进入后续请求，但 A 与 B 仍有不同授权。B 即使给出物理存在的行并获 CHECK 接受，也不能通过采用和重开。合法 A 必须能采用。对照测试还要覆盖未实际补入菜单项、多目标不明确、非法 CHECK 和正常跨轮重开。

**实施状态。** 私有授权映射按 atom 检查并重建前序补文，旧无映射合同保持原分支。v24／v37 声明及冻结读取、旧引文见证、v32 五文件 policy／存储和 Reader 分派、当前／历史依据索引及逐题观察已接通。隔离配置 CLI 从已认证 v34 前代派发实际脚本 READ／CHECK，保存 v32 并由新 JVM 查询。实际补文、两代引文替代及其独立重建使用另一个隔离验收范围。独立 v3 Reader 入口只接受冻结目标、原生任务及逐题观察重建一致的输入。范围 Reader 从同一次已核父目录计算旧引文见证，其余重复读取和未测性能列在[待办](../supplements/evidence-to-ontology-improvement-backlog.md#live-second-layer-production-gap)。

### 3.2 定向替代旧依据（A03）

本轮限于已认证的 RECORD_FIELD 依据纠正。plan-v24 的 scope 内可声明 `evidenceReplacements`，成员为 `questionRef`、`oldItemRef` 和 `oldCitationIndex`。冻结程序从已核父目录读取准确旧 atom 和引文槽，解析旧提案任务、原答位置、raw/response/value 摘要、引文摘要及当前目标字段前像。操作者不能提供替代业务值。拒绝不存在、无来源、歧义、非当前引用和重复选择。

新问题需恰有一个符合该字段、权限、前像和引文范围的已接受陈述，并有独立 CHECK。依据纠正要求新值等于已核当前字段值，比较规范值；此分支不写业务字段。输出正式 `evidenceSupersessions` 回执，将准确旧引文槽绑定到新 atom、有效新引文和两组来源见证。未替代的有效引文保持。旧接受、原答和可追溯位置仍在历史。当前有效依据索引通过回执计算，拒绝一对多替代、环、已退出当前的槽位和跨字段对应。JSON、Markdown、HTML及条目查询消费同一索引。

已核旧槽对应的问题若被阻塞、未取得完整配对或没有可采用的目标字段陈述，则保留该槽为当前依据并按该问题的实际观察显示未解决；独立有效兄弟仍可采用。替代问题中的字段陈述在改写业务值之前先核对旧记录、字段、当前值与所选引文；字段或值不符、或只重复同一旧引文的 atom 以 `EVIDENCE_REPLACEMENT_MISMATCH` 局部隔离。同题的其他已接受陈述不能单独将依据替代标成已解决：此时处置为部分完成，并记录 `EVIDENCE_REPLACEMENT_UNRESOLVED`。缺少问题观察、旧槽无效、重复选择或多个可采用替代仍拒绝，不能将未发生的替代记为历史。

**端到端推导。** CLI 冻结的是具体旧引文身份，采用器验证新提案、CHECK 和未变业务值，Publisher 保存回执；fresh Reader 用原件重建并逐件比较，展示把被替代引文移入历史区。验收检查整个 `effectiveCatalog` 相等、其他依据保持以及旧引文仍可查。使用 r25 的旧45—54行与新1—103行作为来源断言，通过两代正式存储夹具验证。已发布 v31 自身按原协议保留，真实 lineage 的首批10次已用完。本计划的正例用 scripted Provider 和隔离账本。现有真实页面仍显示旧历史形态，实际数据后继发布另有审批和额度要求。

### 3.3 发布保留每个冻结问题的实际处置（A04）

`OntologyRecordCorrectionLoop` 及现有日志读取返回完整的已核配对和逐 scope/阶段观察。新 `liveNativeInput` 保存 `scopeObservations`，逐项绑定冻结 scope/question、预期任务、指纹和当前运行证据。具名状态至少区分冻结缺口／未派发、当次预约拒绝且无 STARTED、已启动终态未知、已结束但无有效响应、已完整核对。额度原因取当次冻结上限或真实预约回执，不能用后来变化的共享账本反推。raw 完整和终态完整分别核验。对仅有 outcome、仅有 STARTED 和两者齐备的记录分别认证。已完整核对或在已核配对后停止的状态要求该 scope 的最后一次任务就是已重建配对中的 CHECK；之前曾有成功配对不能证明后续单独提案已完成。写入与重开都使用原冻结目标和实际已保存的证据，虚构结束态或缺问题拒绝。

混合运行中可采用的 A 继续发布，B 的全部问题由其观察生成 `UNRESOLVED` 与准确原因，覆盖、目录及展示共享同一题目集合。无完整可采用配对的全失败运行沿现有失败与 inspect 边界，并在可核控制回执里保留逐题处置。共享鉴权、来源和存储故障继续硬停止。未知 STARTED 保留并禁止重发。

**端到端推导。** 冻结问题提供分母，日志证明发生了什么，Publisher 写入回执，独立 Reader 重算并核对。故 B 缺答不会在 A 成功发布时消失，也不会被误记成 CHECKED 或已采用。

### 3.4 隔离不能公开的模型陈述（A05）

新投影在将 atom 放入公开候选或有效记录前，调用 Publisher 已有公开安全检查的同一判定。违规叶只输出有限原因 `PUBLIC_CONTENT_UNSAFE`、安全任务／atom／记录地址和摘要。正文、字符串、原始返回和本机路径留在私有原答。无法安全投影的内容不因删掉路径而成为可采用值。父目录、结构身份、来源或存储错误仍整件拒绝，Publisher 最终全树检查继续硬门。

同一安全边界适用于 v37 的公开 CLI 执行摘要。逐范围处置和补文回执只投影现有公开字段，并使用当前业务视图的同一安全判定处理文本标识。保留安全的状态、原因和摘要，私有原始日志仍按原记录认证。测试同时给出含本机路径的输入及独立安全记录，核前者经公开投影去除、后者仍可定位。v35／v36 的历史输出合同保持。

**端到端推导。** 合法兄弟进入正式目录，违规叶可定位但不进入公开正文，所以最终安全门可以接受结果。fresh Reader 重放原答生成同样的隔离；输出五文件、JSON、Markdown、HTML 均找不到原私有路径，私有 raw 字节保持。用真实 Publisher 验证这组性质，而非只检查内存候选对象。

## 4. CLI、失败和 Skill

### 4.1 容量失败可查询（A07）

在显式 EntryEvidence v2 组装的已核上游之后，只捕获 `EntryLimitExceededException` 与 `CapacityExceededException`。使用 RunStore 既有 per-run 私有原子写入模式保存有界 `technical-entry-evidence-failure-v1`。回执包含运行与请求 SHA、准确来源及 R2 绑定、有限原因、limit／actual／unit，单入口超限才携带合法 entryId。问题引用通过现有 `TechnicalProblemReference` 绑定正文摘要。无成功材料的 `TechnicalRunOutput` 保持既有 v8 形状，写入 `CHECKS_INCOMPLETE/BLOCKED` 及空成功产物，持久化请求 v5 仍表明产品为入口证据。v9 成功分支不变。

`LocalRepositoryAnalysisAgent` 已将保存的技术 BLOCKED 置 FAILED；assemble 返回现有阻断语义退出 3 和安全报告。独立 `inspect --run … --format json` 从准确 run、请求、问题引用和私有回执重核，成功查询返回 0，仍显示 FAILED。失败 JSON 使用 `source-analysis-technical-blocked-result-v1`，在既有摘要字段之外提供有限容量数字，保留现有正常摘要与默认读取。无入口、索引或前端覆盖成功键；旧 R1 blocked 路径照旧。其他异常维持原退出语义。

**端到端推导。** 三种容量异常均在安装前产生。仅保存真实失败，既有 Agent 终态迁移生效，独立查询能重开该诊断。验证三个超限门、刚好等于限额、错误回执、无成功目录和上游不变。

### 4.2 真实阶段、公开键与精确计划查询（A08、A09）

- 新 scoped 运行的结构化摘要拟使用 `source-analysis-command-result-v4`，采用实际固定 kind 或已认证阶段集合。单一 kind 按其实际名称。多种 kind 为 `ONTOLOGY_CATALOG_MIXED`。只有运行意图而无法廉价证实阶段集合时用 `ONTOLOGY_SCOPED_CATALOG`，不将空选择直接解释成计算或混合。v4 的 `requiredScopeComplete` 保留原已保存含义，即生成范围及实际前置的完整性。新摘要使用 `SAVED_SCOPED_SELECTION_COVERAGE` 描述此字段，派生结果使用继承范围语义。未知完成态仍为 null。既有默认文本及历史 v1/v2/v3 专用语义保持。
- 普通 inspect 对已知派生结果按保存的 Producer 和已核 receipt 库存派生公共键，和 `OntologyArtifactReader` 的可读路由共用有限映射。无成功产物不列整件查询键。需要正文才能区分且没有有界认证信息时保守省略，避免仅为显示摘要重开大目录。v31/v32 等派生目录公开目录、覆盖、准入、Markdown、HTML、业务阅读。私有 SOURCE_MAP 保持私有。真实首轮目录继续按其版本公开允许的键。
- v19→frozen-v32／producer-v27、v20→frozen-v33／producer-v28、v21→frozen-v34／producer-v29。带准确计划的 `inspect` 增加有限分派，核 run 的冻结配置、完整规范计划及 SHA，再复用 start/execute 已用的紧凑 v2 构造器。v16、v17、v22、v23和后继 v24 各按原或新增专用合同。不同版本、不同冻结计划或实际 owner 不符拒绝。已保存 FAILED 可查询，不被改写成成功。

**端到端推导。** 解析器与实际冻结阶段共用语义，摘要从保存引用发现正式可读产品，查询再由对应 Reader 验证。必须真正读取每个宣告的键，验证 C-only、省略 kind 的混合及独立 R/B，并检查查询无 Provider、无需重新准备材料。无关运行即使提交同版本合法计划也不能通过对应检查。

### 4.3 能力发现和现行交接说明（A10）

`SourceAnalysisCliCapabilities` 列出实际可调用的 `ONTOLOGY_REFINEMENT_SOURCE_MENU`，准确标明它与 TASK_RESULT、CORRECTION_DRAFT 三个键需要 `--task-ref`，以及需要已发布、归属准确的任务和支持的目录版本。仅广告已实装的精确计划 inspect 版本。Skill 从保存结果使用准确引用继续；模型 `readRequests` 仍是提案。

技术摘要的 runId 与查询键继续用于定位。显式配置仍要求已验证的 Step05 引用、owner、独立来源与 controls、entry schema，以及本体 profile 和经同源材料核对的 manifestFingerprint。导航和持久化引用同时给出时，交同一实际上游链。Skill 使用项目现有的已准备配置并说明缺的字段，不能从报告路径、入口名称或 runId 拼造引用、摘要和 profile。CLI 保留 `SOURCE_ANALYSIS_FAILED:CONFIGURATION_INVALID` 和退出2。只追加有限原因 `ONTOLOGY_REQUIRED_INPUT`、`ONTOLOGY_TECHNICAL_SUPPORT_PAIR_REQUIRED`、`ONTOLOGY_MANIFEST_FINGERPRINT_MISMATCH`，缺项只带允许的字段名，队列和 Provider 均不启动；不输出本机路径、配置原件或秘密。

**端到端推导。** 有配置的受支持路线可从技术结果经保存引用进入本体准备，A01 的夹具证明完整的真实上游交接。缺配置时解释明确，菜单从发现到实际查询可执行。**本轮验收是显式配置交接可用。** 完全由公开技术 stdout 生成本体配置仍是功能边界，不能用 README 或这次测试宣称该能力已实现。

## 5. 受保护的验证结果

- 每个差异先取得定向反例。无法在真实可达路径复现时，更新审计结论，暂停对应修改。
- 串行完成正式 Java17 编译和直接测试。正式链复用小夹具与已保存原件，通过 CLI、scripted Provider 捕获、Publisher、独立新 JVM Reader、artifact 及 HTML 验收。四条修复、三对采用、七条组成事实、非目标业务值、原答、出处和历史额度保持。仍为 WITHHELD 的结果不升级。
- 分别报告新旧编解码及重开、局部隔离、实发源码与请求、显示差异。真实业务语义和大范围性能属于已有验收边界。逐项记录实际读取次数，避免以全面重开支撑每条查询。
