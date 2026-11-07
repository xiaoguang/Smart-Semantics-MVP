# 本体审计后的生产整改设计

状态：**第二轮设计及生产实施计划已获用户批准，实施中。** 执行范围、版本、阶段CLI和验收由[实施计划](evidence-ontology-production-remediation-implementation.md)统一绑定。用户最新要求所有后续模型调用使用正常速度（default、fastMode=false），关闭fast；历史身份仍严格保留。本文依据[首轮审计](../reviews/evidence-ontology-three-phase-audit-20261025.md)及[第二轮反向审计](../reviews/evidence-ontology-three-phase-reaudit-20261025.md)，协调16项差异的六步整改；能力限制、当前缺陷和未开放入口的风险分别处理。

## 一、目标、方案和不变量

目标是修正确定性的选材／校验／采用缺陷，使已有证据和模型回答可被准确消费；再处理明确端点与性能问题。生产实现仍为现有Java模块，复用Reader、Provider、任务池、版本化存储和业务图，不将Python辅助工具变成运行依赖。

采用**分步薄修、逐步验收**。另外两条路线不采用：仅增加提示词不能修复参数计数、字符串排序和类型衔接；一次重写所有合同／证据存储会扩大迁移风险，也无法确认每项收益。该选择延续用户要求的复用现有材料、不要过度实施。

- 从已登记页面及配置追加入口按原规则生成范围，以原395项职责、390份候选、53条补充及1006份原答作回归与语义参照；数字不是框架常数。相同输入应重现成员，范围漂移须逐项解释，不能退回2314或截前395。
- 开发及离线验证新增业务模型调用为0；正式门槛通过后按已批准实施计划运行生成范围，全部新业务调用共用495次预算，初始6并发、稳定后最多8，同目标累计纠正三次。不运行JDT、前端／SQL分析、客户构建或数据库，不自动换模型或暗增轮次。
- 保留五个公共Agent方法、八步骤、默认Activity／Process路径、三／五文件产物集合及严格旧版本读取。
- 具体业务定义不得被角色、同名、共表或共享接口合并；未授权后续任务不得覆盖L的具体定义。
- 保住正确兄弟、原条件、数组顺序、量角色及来源；候选、机械可审、语义审定和正式准入分开，WITHHELD不能自动升级。
- 每个修改用直接反例证明问题→最小Java修改→相关验证→更新所属设计。未复现的静态推断先修审计判断，不为它编造运行故障。
- 本文协调整改顺序；字段仍由[输入](../modules/evidence-ontology/source-first-input-contract.md)、[响应](../modules/evidence-ontology/source-first-response-contract.md)、[补读采用](../modules/evidence-ontology/reviewed-supplement-contract.md)和[两层设计](../modules/evidence-ontology/layered-architecture.md)唯一拥有。未审设计不写入“当前已实现”。

## 二、六步及其输入输出

### 第一步：冻结可复用基线和影响范围

**输入：** 当前Java类／资源、准确冻结配置、395处置清单、原5入口及2包对、既有请求／原答、53条补充、正式目录和原性能收据。

**处理：** 建立“审计项→方法→实际调用方→测试→受影响结果”的表。区分改变选材、改变判断与只减少重复加载。保存当前摘要、准入状态、完整业务数组与出处；沿用既有工具，不重建一份大证据树。

**输出：** 后续每个修复的准确基线、最小真实反例及可复用原答范围。旧数据没有受影响证据时不能被一律重读。

**验收：** 范围仍是395；原5入口／2包对可定位；模型预算为0；执行前能指出修改会进入哪条真实Java链路。第一层Adapter与第二层refinement的性能基线必须分开。

### 第二步：修可达缺陷，并让隔离贯穿到发布

| 对应审计／修改位置 | 修改设计与原因 | 输入／输出及直接验收 |
|---|---|---|
| AUD-01，`OntologyEvidenceHydrator` | 只在准确物理调用点已有实参数组时优先复用；Support当前没有递归新方法的完整调用索引，不能假装已接入。有限词法回退须保留字面量／括号实参的存在；复用声明catalog已有的varArgs标志，不新建解析器或重跑JDT | 真调用字符串／字符、全括号及嵌套实参不当零参数；零参数不变，假调用忽略。同参数数目的重载保留全部候选，测试须断言准确非空集合，不能以两个零数量相等证明保留。可变参数不能沿用arity等号；候选匹配须覆盖零尾、展开尾和数组实参，仍不证明重载绑定。显式泛型等无可靠事实时未决 |
| AUD-02，同一Hydrator的恢复来源合并 | 对字符串来源键按实际值稳定去重，保留首次次序和不同来源。不能调用“读对象字段”的辅助函数来判断字符串成员 | 同方法由同一上游重复到达只记录一次；不同上游均保留；循环仍终止；正文、调用候选等级及原sourceBasis不变 |
| AUD-03，`OntologyResultValidator.validateValueStage` | 已按真实同量数组整数序号比较，保留绑定／上下文限制；LOCAL与B实际容器共用stage／summary纯机械检查，B专属量规则保留。条件路径证明仍单独保留未证边界 | L/B的2→10允许、10→2拒绝与跨量／异绑定控例已由P06 22/22、P07 15/15直接类核验；完整窗口P06回归同类通过。未知或互斥guard／异步仍不能从数组先后推实际覆盖或完整算法，也不以guard文字相等替代支配证明；未建CFG、未跑业务验证 |
| AUD-04，`OntologyReviewedSupplement`→Overlay→`EffectiveCatalog` | 审定来源`links`到有效`relations`通过明确采用适配；保存原决定／原答地址、规范目标地址及原前像。必须与AUD-15同验当前记录的准确端点、归属和公式字段；只改根字段名不够 | verify→apply→Publisher→新进程Reader→关系抽屉贯通。原决定仍可追原response.links，新目录引用relations；坏端点和不支持形状不能在typed重开时才使所有兄弟失败 |
| AUD-15，审定ADD的当前typed引用保护 | 普通BUILD后验检查与审定ADD不是同一注册表。按原版本及有限封闭形状分派旧／当前记录，不把历史after一律套当前BUILD Schema。复用现有有限检查能力核owners／targets／嵌套formula及真实依赖；未知、矛盾混形不得当有效 | 公式缺量／指对象、rule owners悬空、同批新增依赖、跨类别同key歧义及正确兄弟都有反例。允许类别内须能唯一解析准确记录，不能取第一项。归属／操作数合法不代表业务口径正确；不开放SAME或扫描任意字符串 |
| AUD-14，`PersistedOntologyRunExecutor.appendActualRawArtifacts` | 区分任务已启动与取得完整原答。已结束的局部失败保留真实终态、捕获状态及私有原件；不能要求它伪造COMPLETE才允许独立成功结果发布 | 一成功＋一已结束但NOT_AVAILABLE／CAPTURE_TRUNCATED的受控正式执行能保存正确兄弟并保留失败。共享来源／认证失败仍停止相应范围；未知STARTED不重发、不标成功，不能混同已结束的局部失败 |
| AUD-16，`OntologyUseMaterialPreparer.retainedText`及投影／Validator | 非连续保留段被拼成单一模型文本，quote虽受segment门限制，contextBefore／After却在整拼接body匹配。可见块、可引quote及消歧上下文须同块，复用既有范围／projectBlocks | A、删X、B时模型看到明确分块；跨A/B的quote或before＋quote＋after窗口均拒绝，块内仍可引用。保源码、条件及各用途，不放宽quote，不以新全文追认旧引文 |

**AUD-04的独立属性边界：** 当前有效目录把属性放在具体对象内部。首批不扩展顶层`properties`，也不增加新公开决定类型。整包封闭形状、来源、原答作者及前像继续由verify严格核验；通过只表示这些输入已核，不保证包内每条决定均能采用。对形状合法且来源已核的独立属性ADD，在正式采用桥创建typed目录之前，复用现有Overlay逐决定拒绝和issues／isolated回执，标明不可表示类别，不创建非法properties根；支持的独立兄弟决定可继续，依赖该属性的决定按真实依赖拒绝。错误关系端点同样使用原有逐决定拒绝；契约破损、来源或前像核验失败仍整包拒绝，不能把身份错误吞成普通业务候选。保留完整原包，不返回删掉原答的“成功子集”，不新增验证子系统。对象已有嵌套属性的读取、展示及原授权PATCH保持；自动追加独立属性仍须另审准确owner及嵌套地址，不能冒称已经支持。

AUD-01现成事实的准确边界：`ParameterView.varArgs`已由catalog保存，Hydrator恢复声明也保留它；当前候选索引／过滤却只按参数数量等号，单改实参计数仍可能漏掉可变参数候选。现有Collector能生成POSITIONAL／VARARGS关联，但仅在目标已展开且有实参时产生；缺关联不能当作没有可变参数或真实零参数。Runtime虽已重开JavaCodeIndex，目前只把catalog传给Support，精确call／argumentAssociations仍需窄接线和同源核验。不得把上游类型已有字段写成当前每个入口／递归恢复方法都已持有该事实。

只有准确已核声明末参数varArgs=true时，M个形参、N个实参可按N≥M−1保留候选；单个数组实参仍不证明打包模式或元素类型。旧兼容CallSite构造会补空actualArguments，旧字段解码也可能把缺varArgs折成primitive false：这两种默认值均不能独立证明真实零参数／非可变参数。需由原wire版本、字段存在性及准确源码site证明事实，缺失则沿既有未决／有限回退，不改写旧数据。当前仅确认存在此解码边界，未核历史是否实际有缺字段。

AUD-15的解析边界：有效记录身份是(category,key)，不是全局裸key。现有公式operand只带key，部分targets允许对象或动作；例如measures:q和metrics:q同时存在时，不能从key=q推定哪一个是操作数。有限适配须先在当前有效目录＋本批全部受支持候选上建立准确地址索引，再按来源版本／受支持形状确定允许类别及唯一目标，不能只看当时已物化的记录，否则后到候选会改变先前的唯一性判断。仍有多项则局部隔离该条及其真实依赖，保原答、原ID和独立兄弟，不改ID凑唯一，不以数组首项或名称猜选。同批地址碰撞不能由入库先后决定胜者或覆盖基线。已登记的旧operands／operandKinds／ownerRef夹具仍严格按旧规则读；未知或互相矛盾的混形不静默转换。未来若要模型显式给类别，另审合同，不能借本次薄校验暗改模型Schema。

同批ADD沿现有有限迭代处理，不能假设父记录总排在前面。审定ADD源码在既有非ADD决定之后建立有效目录与全部已解析受支持ADD的地址视图，以允许类别内唯一地址判断当前引用，并要求目标实际物化；准确后置依赖使用既有INVALID_*_REFERENCE码进入有界迭代，歧义及不支持混形局部拒绝。同类别重复ADD均拒绝，不按先后选胜者。原决定索引及接受决定原数组顺序保留。ReviewedSupplement 22/22、Overlay 17/17直接类与生产编译通过，混形复审无本次引入的Critical／Important；这是有限引用内核核验，Publisher／独立Reader链路与正反序更广集合仍待单独验收。

AUD-14先保留当前已有private outcome/raw捕获及稳定预算，不创建假的rawBytes或把截断前缀称完整回答。完整新原答照旧写公共refinement日志；未取得完整原答的任务以可核失败处置进入派生回执，不能静默漏掉分母。公开展示不携raw与私有原件保全仍是两件事；若现有产物形状不能表达必要回执，后续计划必须明确版本迁移，不能暗加旧Schema字段。现Refiner可在raw非COMPLETE时解析reply并返回response，故局部失败例外必须联核真实终态、response／structureValid与捕获状态，不能只按rawStatus或requestEnded放行。成功任务完整raw缺失或摘要漂移仍是来源问题，不能被宽松失败分支吞掉。

未知终态即使恰好留有COMPLETE捕获，也不能因此标为执行已完成；requestStarted、requestEnded、raw完整性、合同有效及语义采用分别对账。当前refinement返回值里的固定完成布尔量不能成为新失败处置的依据，实施计划须列出输出／coverage／Reader如何保持同一含义。

AUD-16的输入表示变化必须具名覆盖Preparer、proof／source-map、Assembler、Schema引用范围、指纹及保存重开。结构化分块优先；若用可见间隔标记作薄投影，标记必须明确不是源码且不得可引用，sent/source坐标分别核验，不能仅插文本而不改原映射。没有可靠分块时可保留已核完整相关源文件并重新检查容量；这不是允许无限追加或静默截断。两种表示都不能冒充旧请求字节未变。

现Validator只把quote起止交给segment门，contextBefore／After仍可跨删段拼接的边界。例如quote完全在B、contextBefore来自A尾，当前可能以假邻接消歧成功。待修须用现有CRLF→原UTF-16映射核整个before＋quote＋after窗口属于同一物理块；间隔标记对quote和上下文均不可用。此为同一AUD-16的校验子缺口，不是已证明历史模型造假或既有全部引文无效。

本步七个工作单元各自有直接验收，不依赖新业务模型回答。测试从最小错误进入真实消费者，不仅断言内部返回列表。合法历史原答继续按原身份保留；修改后再次核验另存新回执，不覆盖旧published outcome。

### 第三步：补来源、范围和采用前保护

**输入：** 现有明确SAME／DIFFERENT决定、真实目录引用、base／overlay／supplement来源映射、选中任务及原处置。

- AUD-06：在旧P10现有等价集合上，检查组内全部已接受DIFFERENT。A同B、B同C、A异C时，冲突组的SAME不能生效，原具体定义与不同约束保留；不按顺序挑一个决定获胜，有条件同型不升级为无条件合并。
- AUD-07：新二层SAME／ISOLATE仍关闭。补真实`relations`、owner、嵌套属性及公式入边的正反例，不能只用旧`links`夹具通过就开放。此步不新增正式合并能力。
- AUD-08：从现有生产者实际写出的角色和引用推导“本次记录必须能找到哪些映射”，核准确值与来源范围；合法历史额外映射可保留。必须先列fresh Reader可独立重建的锚：准确v2 base、已保全private导入证明、review／source receipt及其绑定。不能从待核行自身生成期望值；inputSha256只是摘要，不能还原完整input。载体不足或角色不明保持未证，先定有限持久字段／版本，不伪装已闭合或机械要求所有集合相等。

  首个薄实现以真实v2基线能重建的 `canonical-source-map` 与 `canonical-outcome:<taskRef>` 为准：在现有fresh基线重开时提取准确ref与规范值摘要，随Reader私有同进程绑定传递小型只读索引，不保留第二份大正文，也不增加一次基线读取。Publisher的fresh和已验证绑定两入口使用同一匹配；v3 Reader复用原本已做的基线验证，检查这些已知必需映射存在且值与独立基线一致。合法额外映射继续保留，不能按集合相等删历史私有来源。此实现只证明可重建的canonical角色，不扩大声称private导入或review来源已全部独立闭合；后者载体与Reader能力另列。定向反例要包含行摘要/总数都合法却指错来源的情况，并保留混合来源、已审补充及旧v3正控。本段当前为实施设计，尚非完成证明。

  实施状态：Reader从既有v2重开得到的输入中计算这些角色的值摘要并放入不可变绑定；Publisher两条路径在安装前核必需ref与值，v3 Reader在既有逐行校验中核值及必需ref存在。该代码变更待父任务执行定向验证与独立审查，不能据此宣称完整private／review来源闭合。
- AUD-09：对每个选中逻辑任务登记已有结果、复用、阻断、无候选、有据NO_LINK或缺答，同时保其canonical／private多来源候选和原身份；不能把“一个逻辑处置”变成只许一条原结果。缺回答不伪造为空回答；有据NO_LINK必须来自原结果，不能由“没答”推出。

  本轮有限S3入口固定为 `OntologyRefinementInput.withPublishedStageV2(OntologyRefinementInput base, List<String> finalTaskRefs, List<String> stageTaskRefs, List<OntologyUsePublishedOutcome> publishedOutcomes)`：`base`是既有已装载的来源候选输入，新增工厂只从传入的typed真实已发布outcome复制`taskRef/kind/status/responseFingerprint/responsePresent`，核本阶段outcome taskRef集合恰等于`stageTaskRefs`、阶段属于最终选区且均在冻结scope中；不从null response、空候选或目录记录猜状态。新`ontology-refinement-input-v2`保留v1候选／raw及sourceMap字段，增加封闭的`publishedStage`（`finalTaskRefs`、`stageTaskRefs`、上述状态行）；旧`readCanonical`、v1根键及严格重开不暗增字段。`OntologyRefinementOverlay.apply(input, List.of())`对v2生成`ontology-refinement-catalog-v2`，在`projectionData.taskDispositions`逐`finalTaskRef`保留全部`(sourceKind,taskRef,responseFingerprint,recordKeys)`候选身份：本阶段有真实状态者登记原status与`PRESENT`或`MISSING_RESPONSE`，仅在最终选区但本阶段未执行者记`NOT_IN_STAGE`且无伪造canonical状态。private-only候选仍可在冻结scope/最终选区内；其存在不自动成为已执行canonical结果。有据`NO_LINK`须另从真实原答中的typed证据指针建立，本S3空答/失败测试不据此宣称已证。此工厂只是程序侧有限handoff，不能自行证明外部来源；后续正式Reader须与实际重开的首层receipt及来源核对。

  新v2输入重开及工厂必须核状态与回答存在性一致：`SUCCEEDED/REUSED`应有真实回答，其余`INVALID_CONTRACT/PROVIDER_FAILED/CAPACITY_BLOCKED/UNCERTAIN_STARTED/BLOCKED_BY_DEPENDENCY`不得带可用回答；这与已有私有`OntologyUseJobOutcome.validateState`一致，不把未存于v2的`contractComplete`擅自补成判断。catalog-v2独立重开也要核`publishedStatus`与`PRESENT/MISSING_RESPONSE`相符。每个最终任务的独立`rawArtifacts`仅在该任务处置行保留一次，即使该任务没有候选；各候选仅保自己的`rawParts`、元数据、sourceMap与record身份，不复制任务级raw。raw保全不使缺答变业务答案，旧v1字段与旧PublishedOutcome读取不因本轮收紧。

  当前程序侧已实现显式input-v2/catalog-v2。现有已审补充采用会在catalog-v2的`projectionData`增加具名来源投影字段再重开目录，故该目录只接受原始`candidateRecords/unadoptedRecords/taskDispositions`三键，或三键加齐当前补充采用写出的八个具名字段（`supplementReviewReceipt`为对象，其余为数组）；`supplementOverlayCounts`仅在完整补充组内可选且为对象，任一缺字段或未知字段仍拒。该封闭分支经历真实已审`verify→apply`行为RED和修后直接GREEN；v2阶段状态矛盾、raw-only漏存亦有真实行为RED及修后两项GREEN。根串行完整直接类Input 17/17、Overlay 19/19、ReviewedSupplement 23/23全部通过，无跳过或容器失败；有限独立复审确认三项缺口闭合，未见引入的Critical／Important。这仅接受程序侧S3内核；来源审定包、v5正式持久化和首层v4 Reader交接仍须单独闭合。

  正式第二层目标是**唯一**新refined producer `v5`及配套封闭input-v2/catalog-v2/coverage合同，同时预留已验证Step07首层`v4`的Reader桥；首层`v4`仍是其本身的三／五文件，不改名为refined，也不伪作旧v2。历史refinement input-v1/catalog-v1和producer-v3及Reader严格保持原形。新v5的私有／已审来源角色可引用既有先前正式v3 checkpoint的已验证source-map行作**相同角色和值的连续性锚**，但旧v3本身只对这些非canonical行核自哈希，不能追认原始private／review文件真伪。此前不存在的角色或无独立可重开锚者保留候选／raw／lineage，标未证并保持WITHHELD；不得由待检行自制期望值，也不为此建立新witness publication。v5 Publisher／Reader共享改动须与首层v4所有者串行协调，程序侧S3直接测试不冒充正式持久Reader验收。

  正式接线按现存同一Step07 module地址与五文件Store安装：先由`OntologyCheckpointReader.reopenScopedComputation`核真实v4 receipt、R0/Step05 basis、已保存source-map/outcome与coverage，再从已核`finalTaskRefs/stageTaskRefs/scopeReceiptSha256/readingKind`载体生成input-v2；不能从outcome数量或manifest反推最终范围。新v5 Publisher应在安装前**独立重新打开**同一v4基线，核输入canonical候选、原来源图和task disposition与真实stage/final/status一致，不能只信调用者可构造的checkpoint record；fresh v5 Reader再次重开其命名v4基线并对保存值核同一事实。先允许第二次准确读取，性能量测后才考虑同进程所有权绑定，不提前建缓存。旧`OntologyArtifactReader.openRefinementBase`的v2与旧`publishRefined/reopenRefined`的v3硬门不改标签；新分支只增加独立版本分派、v5 coverage/源图/回执封闭字段，旧结果仍严格重开。直接验收须用现有P09真实Step05＋受控Provider所发布的C v4成功与blocked两种checkpoint，经fresh Store／Reader和已有Overlay走到正式v5五文件安装及再重开；API缺口只能记API RED，不能当行为失败，也不能只测工厂返回即称整链完成。

  具名消费者与版本门：`OntologyRefinementInput`需为v4基线增显式base publication形状且保旧v1形状；`OntologyCatalogPublisher`现两条refined入口仅v2→v3，需单独v5入口；`AtomicCanonicalPublicationEngine.ontologyCatalogFiles`仅准v3 refined五文件，module artifact contract仅准五种refinement v1 schema，故需只给**同地址、同文件名**增v5与对应封闭v2 schema；测试政策注册表亦需准确五条。`OntologyArtifactReader.read/reopenRefined`当前仅按v3派发并核v1 schema，v5必须独立fresh分支，现有导出键仍走其统一Reader。后续配置链的`OntologyConfiguredRuntime.reopenRefinementBase`硬需v2/V8、`inspect`调用旧Reader，`PersistedOntologyRunExecutor`调用旧Publisher，须在Store纵切通过后作为具名版本分派薄接线；`OntologyRunOutput`可保原catalog地址／kind，由实际receipt决定读取分支。上述接线完成前不得把v4当v2、把v5当v3，或将程序侧59项GREEN称正式来源闭合。

  本轮锁定的薄API职责名为`OntologyArtifactReader.openScopedRefinementBase(v4Checkpoint, expectedBasis, scope, budget): OntologyRefinementInput`（仅已核v4且输出input-v2）、`OntologyCatalogPublisher.publishScopedRefined(runId, controls, input, effectiveCatalog): OntologyPublication`（独立重开v4后写正式v5）、`OntologyArtifactReader.reopenScopedRefined(v5Checkpoint): EffectiveCatalog`（fresh重开v5并再核命名v4）。新input-v2的`baseCheckpoint`增加有显式`ontology-refinement-scoped-base-v1`鉴别的封闭v4分支，载真实Step07 v4 reference、Step05 evidence与controls、已核scope receipt SHA、final/stage refs及可空readingKind；旧v1和既有v2-from-old-base分支仍严格，不把v4数据塞进旧`selection`。首个P09直接纵切通过反射准确方法签名可先报告API RED，但最终必须经过真实v4 Store→typed Reader→input-v2→v5安装→fresh Reader及历史v3正控，不能停在工厂返回值。

  C-only首层没有Step06，故构造新scoped input-v2时不能先伪造一个旧v1/Step06 base来调用既有`withPublishedStageV2(base,…)`。新Reader从已核`OntologyScopedComputationCheckpoint`提取真实v4 reference、Step05 evidence/controls、`verifiedScopedSelection`和已核typed outcome及各自sourceMap，再调用知识层有限工厂`OntologyRefinementInput.readScopedCanonical(SelectedSourceBasis, ModulePublicationReference, AnalysisStepPublicationReference, ArtifactControls, OntologyVerifiedScopedSelection, List<OntologyUsePublishedOutcome>, Scope, Budget)`；工厂在内部共用canonical-record和阶段填充／校验逻辑，直接形成带scoped-base鉴别的v2。v4五文件并无旧v2 catalog的公共sourceMap，输入仅保每个真实outcome非空的`canonical-outcome:<taskRef>`来源图，null不伪造空图；既有v1→v2 public工厂保持原合同。工厂不依赖整个运行配置／checkpoint DTO。直接正控必须证明真实C v4基线没有`selection`字段仍可被正式桥接受；旧v1/旧v2基线检查不因此放宽。

  首段生产接线已写入`OntologyArtifactReader.openScopedRefinementBase`和`OntologyRefinementInput.readScopedCanonical`：Reader重新核C v4，Input直接形成封闭scoped-base-v1/input-v2与真实per-outcome来源图；旧v2 opener保原硬门。根任务具名P09已显式编译四生产类和测试，真实C v4→input-v2→Overlay→v5五文件Store安装→fresh `reopenScopedRefined`及通用artifact read 1/1通过；历史v3已审关系发布／fresh Reader独立正控亦1/1通过。该首切只含canonical候选且raw为空。Sol有限审无Critical，指出两处需后继反例的Important。非空raw反例已由根任务证实：现已实现仅按精确final任务key将新增完整raw同时写入全局log与对应task disposition，Overlay核继承raw及完整对应关系，fresh Reader对已核v5 log再次对账；其他refinement读取key仅留全局，投影视图也先核log再丢弃全局raw。根任务联合批次中该具名P09非空raw selector显式编译并1/1通过；同批另一R selector因独立mock问题失败，整批不提升为全GREEN。新增`reviewed-supplement:*` source-map角色若无独立可重开锚，只能标未证，不能靠行自哈希获得已审来源称谓；WITHHELD仍不等于原件真伪已证。当前v5未持久保存可独立重构的完整private／mixed input，Reader对其`inputSha256`保持fail closed。后续Runtime版本分派仍未接，正式持久桥及全部private／review来源闭合均未完成。

  新v5 `ontology-refinement-source-map-v2`每条`SOURCE_MAP`行必需`verificationState`，仅准`MATCHES_REOPENED_BASE`或`UNVERIFIED`。Publisher从自己独立重开的真实v4 input.sourceMaps按精确`ref`及canonical `value`判：相同者标`MATCHES_REOPENED_BASE`，新补充角色／无锚值仍保留原行和正确兄弟，但标`UNVERIFIED`；行内`valueSha256`只核字节，不自证角色。fresh Reader再独立重开v4并重算状态，拒无锚行伪升级，且保原有未知`canonical-source-map`／`canonical-outcome:*`角色拒绝门。此状态只在产物来源元数据，不进入模型正文，也不改变正式`WITHHELD`。`MATCHES_REOPENED_BASE`仅表示与重开的v4发布物相同，不证明原物理源码或审定文件真伪；旧v3 source-map-v1字段严格不变。根任务真实P09在缺状态处取得行为RED，修后显式编译与完整单selector 1/1通过：canonical基线行标`MATCHES_REOPENED_BASE`，真实verify→apply的新增已审对象及来源角色保留为`UNVERIFIED`，fresh Reader拒重签伪升级；旧v3正式已审关系发布／fresh Reader正控另1/1通过。新增已审对象的测试使用明确标识的合成可信SourceTextSet，未独立重开R0原始来源，不能据此宣称新增private/review原件全闭合；两处Important的有限独立复审指出fresh Reader的新边界：重签后的off-final raw日志重复行可能只过自哈希而未过唯一身份核；已有canonical基线ref的值可能被改写并降级为`UNVERIFIED`。两项反例及修复状态见下，已过P09正控不代表全部来源／raw闭合。

  根任务重签Store反例已确认：fresh Reader曾错误接受已知v4来源ref的改值并降级为`UNVERIFIED`。v5 Reader现要求重开基线中已知ref的值与基线canonical值一致，再核状态；无锚新角色仍可为`UNVERIFIED`。此来源降级修复后，具名P09及旧v3正控均已通过。第一条off-final raw重复行反例实际上止于过期admission SHA，不能证明Reader拒绝了重复；完全重签五文件Store的反例证明fresh Reader错误接受重复，强化P09同时证明公开HTML读取也错误接受。现已在v5 `ontology-refinement-log-v2`流式遍历的`RAW_ARTIFACT`行中、条件保留raw之前，要求raw对象恰有非空文本`taskRef`、`rawBytes`、`diagnostic`，并按全流`taskRef + "\u0000" + diagnostic`拒绝重复身份，即使正文相同也拒绝；不保留raw时只存身份集合。外部reading raw仍可全局保留，final任务的精确key对账沿用现有规则；旧v3/v1 log兼容行为不变。根任务`verification/scoped-v5-raw-stream-two-paths-guard-and-old-v3-green`显式编译Reader并通过P09完整full/HTML重签重复拒绝及旧v3正控2/2；有限Sol复审未发现该身份修复引入的Critical/Important。另有既存v5展示读取仍先装配raw后清空返回的内存所有权缺口，归单元12实测／薄修，不能把v5展示称为rawless。

  P09第一条真实Store纵切只验证当前Reader实际已支持的C v4：它核`operation=CATALOG`、COMPUTATION阶段与可空／COMPUTATION `readingKind`。这不是v5永久只准C。后续首层所有者把真实R／B的`SCOPED_CATALOG`产物接入同v4五文件并由独立Reader核相应discriminator、范围与typed结果后，v5新分支应消费该已核载体并再独立重开比较，不能把R／B塞进现有`reopenScopedComputation`或改旧C语义。新scoped-base-v1须留准确已核`operation`及可空`readingKind`；`readingKind`不能反推准备profile，当前C已核载体没有独立profile字段，本纵切不伪造profile一致性。后续Runtime的`OntologyRunOutput.Kind.ONTOLOGY_SCOPED_CATALOG`是具名交接消费者，不能单凭该kind绕Reader的来源门。

  新配置的补读须采用显式`ontology-refinement-plan-v4`，仅用于真实首层Step07 v4基线；旧plan-v1／v2／v3、旧v2基线及refined-v3保持严格读取。v4计划根字段沿现v3封闭清单，每个物理任务的封闭外壳为`{task,sourceMenuReceiptSha256,exactReuse?}`，不收调用者写的`material/actualInput/sourceMap`或路径正文。`task.sourceMenu[]`仍使用现有五元选择地址`shortKey/sourceTaskRef/sourceKey/sourceRef/blockRef`，但只能选择程序先发出的同基准菜单条目。菜单按单任务签发回执，绑定真实v4发布物引用、已核scope receipt与最终任务集、来源basis、物理路径／SHA／UTF-16范围、可见模式和正文摘要；启动时独立重开并重算，先核回执与条目再冻结材料。零任务无需虚构菜单hash。

  菜单发现先于计划提交：现有`artifact --run --key --max-bytes`只通往整份Step07文件和历史视图，既无`--task-ref`也无任务菜单，不能借旧四键宣称已有。目标是在同一只读配置入口新增专用派生菜单键及必需`--task-ref`，由真实已完成run、已核v4 Reader、该task自己的真实published outcome来源图（或Reader已核的前置outcome）及同basis R0构成受限菜单／局部GAP／`sourceMenuReceiptSha256`；仅属于final集合但本阶段无outcome／前置来源图的任务不能凭成员身份取得菜单。这不是第六个Step07文件或任意路径读取。菜单公开`baseCatalogCheckpoint`采用现有公开扁平ModulePublicationReference形状（address直接含runId／step／module），私有plan-v4的metadata reference保持其嵌套`value`严格形状；交接时分别用各自typed decoder，不把两种wire互相宽容解析。Skill只复制已签发的条目与hash，正式`start`再独立重算，形成“发现→选择→冻结→执行”的顺序，不让使用者自行计算未知摘要。只对该任务从已核`sourceLocator/bodyOrigin/projectionSegment`与R0完整文件构造现有`OntologyRefinementMaterial`所需连续块／原正文导航并调用`verifyFrozenSourceRecipe`；物理范围不可证时仅可将该来源已指名、同basis已核的完整文件标为`FULL_FILE_FALLBACK`并计新增字节及现容量，否则留局部GAP。不能拼跨删段正文、引用非源码标记、重建全P02或新写解析器。真实configured C测试夹具的同R0 `Entry.java`全文与其方法sourceSlice包含path、整文件SHA及UTF-16偏移；`OntologyUseMaterialPreparer`据此生成`sourceLocators`，适合作为第一条当前阶段菜单的物理正控。首切复用现有`PreparedVerifiedSourceTextReader.reopen`，它会重开该R0的全部VERIFIED_TEXT文件；菜单仅投影目标任务，不能把读取成本说成按需源码读取，全textset成本留单元12实测。配置CLI的C菜单发现及原零任务续链已有直接selector有限GREEN。非空plan-v4的首个实现仅支持已签发的`LOCATOR_SLICE` BUILD；通过重新签发菜单、核实回执及同basis R0全文，登记连续物理片段并在执行前重新准备材料。其配置CLI非空C／混合及R／B定向selector已通过，证明已选任务的物理来源与补读链，不宣称全部任务语义正确。

  Java直连查询新增了配置回调交接：`ArtifactQuery`封闭规定菜单键必须带taskRef，`CompletedBusinessArtifactReader`保四参函数式读取并增加typed-`ArtifactQuery`默认重载；无配置的默认重载明确拒菜单。`LocalRepositoryAnalysisAgent.businessArtifact`在既有生命周期与输出门后只对带taskRef的菜单调用typed重载，所有无selector旧键直接调用原四参方法。这一直接分派是旧动态代理和函数式Reader的兼容合同；根已显式编译并串行核新typed两项＋旧public四项6/6通过。通用`OntologyArtifactReader`没有R0／配置上下文，也不支持派生菜单键；配置Runtime的私有`configuredArtifactReader`使旧四参委托原Reader，菜单typed分支复用同一已认证C-only `sourceMenu`及maxBytes完整字节核验，配置CLI也经该Agent读取；菜单`ArtifactView`以内容SHA地址、`ontology-refinement-source-menu-v1`版本和`application/json`媒体类型返回，不作为第六个Store文件。根任务已将真正同配置Agent与CLI字节相等、外阶段任务拒绝的C纵切连同旧typed两项、public四项及Refiner十三项显式编译并串行核20/20通过；有限Sol只读复审未见引入的Critical／Important。无R0配置仍由默认Reader拒菜单，不能由旧Reader猜物理路径。R／B单kind菜单及非空正常速度BUILD现有真实配置selector已在 `verification/scoped-protected-lineage-and-selected-kind-refinement-contract-fixed` 通过。

  配置Runtime目标为同一私有config-v12中的显式refinement分支：真实v4基线＋plan-v4，冻结基准／范围／菜单／所选材料／未来调用的模型normal身份，执行后交现有`publishScopedRefined`和fresh Reader；原v12首层分支、V9–V11旧refinement与null/default档位均不暗扩。独立C无Step06及L前置，`firstRoundCheckpoint`保持null；R／B若有L，只能从已核`verifiedPrerequisites`取得，且其旧L定义应作为前置候选保留，不能记作当前阶段执行。首个C-v4／空任务plan-v4配置纵切现已通过真实CLI start／execute、v5五文件发布、独立旧／新策略Store的fresh Reader、inspect及catalog／HTML查询；该零任务单项没有物理补读调用；后续非空正常速度BUILD与R／B消费分别由各自真实配置selector验证，不能借此零任务断言外推。非空物理任务只接受已签发且可由同basis R0核实的`LOCATOR_SLICE` BUILD；其他物理模式仍封闭，定位不能核实时保留局部GAP。新输出策略可与旧v4策略具有不同登记SHA，旧发布物须由其原策略Store独立重开并按其原receipt核身份，新v5发布物须按新策略核身份，不得用新controls伪装旧controls。

  直接Store的scoped-base-v2已核R/B／混合v4基线。配置Runtime的`sourceMenu`／`prepareScopedRefinement`与Executor scoped-refinement门现按真实C或已认证的R/B／混合v4 typed载体分派；混合菜单→正常速度BUILD的同配置真实链已由根任务串行验证；它证明所选混合任务与同源材料、同批次物理调用；R／B各自非空计划另经真实配置定向selector通过，均不外推全部业务语义。后继scope owner的R／B与默认混合`MIXED_CATALOG`仍采用同五文件v4发布，但混合的已核`readingKind`可为null，不能调用`.name()`推成C；扩展须从实际Reader的stageProfile／typed scoped载体和`verifiedPrerequisites`保留真实L／R／C前置定义与原答，再按各自阶段outcome区分本次执行。R／B／混合的封闭Reader／Publisher分派已沿真实v4前置各取直接反例与定向正控，保原C含义和五文件库存；菜单的旧`sourceTaskRef`与新BUILD`taskKey`保持不同身份。

  R／B的真实非空补读测试以`OntologyRunInputs.selectedTaskRefs`的`Set<String>`核成员，不赋予该集合遍历顺序；序列化plan-v4的`selectedTaskRefs`数组仍按规范排序并保持原有顺序断言。该夹具边界只订正测试观察，不改变冻结范围或生产选择。

  R／B非空BUILD的公开v5 catalog只承载原source task的candidate／projection和来源身份；新BUILD的`taskKey`保存在受保护raw及refinement log，不要求公开catalog显示它。测试比较公开与已重开catalog的规范化`projectionData`，原raw／source-map／HTML检查保持。共享预算在普通BUILD后准确新增一次物理启动，在同一夹具继续执行受保护PATCH后累计新增两次；新PATCH的正常速度参数和恰一次Provider请求另有独立断言。

  R／B／混合到v5的最薄形状继续使用当前input-v2／catalog-v2及现有五文件，而给`baseCheckpoint`增加另一个**封闭**scoped-base鉴别`ontology-refinement-scoped-base-v2`，仅登记已核`stageProfile`和有序`priorTaskRefs`，原C的`scoped-base-v1`字节与重开门不放宽。程序只从`OntologyCheckpointReader.reopenScopedCatalog`的`verifiedPrerequisites`取真实前置LOCAL原答／sourceMap；Input的canonical记录可同时保存这些前置候选和当前R own阶段候选，但`publishedStage.outcomes`只含已核own `stageTaskRefs`。本阶段之外的前置任务在`taskDispositions`保持`NOT_IN_STAGE`，不被算作本run执行。Input重开核canonical记录任务集合恰为own stage与已核prior refs的无重复并集，其他final任务可无记录；Publisher和fresh v5 Reader从实际v4基线及其前置重开重建相同Input并核摘要／候选／来源图，拒计划自填prior、重复裸key、错basis或策略。真实R-v4＋已核LOCAL前置的直接测试先在旧C专用Reader门取得行为RED；首个仅`REFERENCE`的封闭Input／Reader／Publisher Store补丁随后通过Root同一真实R发布、v5安装、fresh Reader及伪造前置拒绝1/1，并通过旧Input直接类17/17（`verification/scoped-reference-to-v5-real-prior-bridge-first-green`）。公开v5 artifact读取另以同一真实R-v5发布物取得`reopenScopedComputation`错用的行为RED（`verification/scoped-reference-v5-public-artifact-real-red`）；只在公开读取v5分支按已核`scoped-base-v1/v2`分派C／R的补丁已写，真实R公开读取selector已PASS；合批曾由不相关LOCAL测试的16KB截断夹具失败，Root修后LOCAL两项2/2通过并提升含该Reader的classpath。B真实L+C+R前置到B-v4的独立测试已编译并到达B专属opener真实行为RED（`verification/scoped-business-binding-to-v5-real-typed-priors-assertj-corrected-red`）；同一封闭v2输入扩为B＋已核L/C/R前置的补丁由Root显编并连同R回归／旧Input全类19/19通过（verification/scoped-business-reference-v5-typed-priors-and-old-input-green）；它验证B own阶段、前置候选、v5安装／fresh Reader／公开读取及伪前置拒绝，仅为Store／public有限接线。真实LOCAL→默认混合C/R/B的v4 CLI／五文件／typed Reader正控已在新mixed后缀到达v5 opener行为RED（verification/scoped-mixed-catalog-to-v5-real-owned-and-prior-red）；现有封闭scoped-base-v2工厂已按实际职责更名为readScopedCatalog，MIXED_CATALOG仅在已核nullable kind＋native有序stageKinds下接入，LOCAL prior与own C/R/B独立；Root显编后混合／B／R真实Store＋fresh Reader三项和旧Input17项共20/20通过（verification/scoped-mixed-reference-business-v5-closed-priors-green）。直接Store纵切之外，真实默认混合配置CLI已经通过capabilities／排队可见性、首层五文件、v5零任务保存与fresh Reader；混合任务的已核sourceLocator及同basis R0到公开派生菜单首次取得真实配置拒绝，随后定位为同值profile在存盘与typed请求间的IntNode／LongNode表示差。Runtime仅对具名profile核规范字节，并依靠已核混合Reader而不重复加载整个catalog；该修正经 `verification/scoped-mixed-issued-source-identity-and-profile-green` 显式编译并在真实默认混合CLI同一selector 1/1通过，覆盖实际issued tuple／R0正文、非空正常速度BUILD、同cohort预算、v5 fresh Reader及公开catalog／HTML，零跳过与源码漂移；同值 profile 的IntNode／LongNode按规范字节比对，真正不同值仍须保持拒绝。R／B真实配置菜单、同basis物理来源、正常速度非空BUILD及v5 fresh/public结果，与混合受保护BUILD→PATCH的v6 full/HTML新进程读取，已由 `verification/scoped-protected-lineage-and-selected-kind-refinement-contract-fixed` 三个定向selector 3/3通过；这仍不是395全语义验收。当前plan-v4／config-v12仅接封闭policy-v3受保护分支；旧plan-v3／config-v11的policy-v1/v2和审计入口保持严格；新policy-v3从真实保存BUILD响应、prior-v5有效目录和private started／outcome／COMPLETE raw认证原目标，按冻结配方发正常速度PATCH，保旧正确兄弟、完整raw与review-only决定，不用补后源码追认旧引文。稳定身份由sourceBasisKey、原BUILD task、类别、记录地址和原前像摘要计算，不含新run／plan；实际Refiner在Provider前使用同cohort的`reserveOntologyReadingRecordStart`，新Store直控已核三槽、第四次拒绝且不新增共享预算（`verification/shared-budget-review-fix1-all-seventeen-green`）。真实SOURCE_SELECTION的B-v4/input-v2可提供`measures`记录路径、原值规范摘要和正确兄弟，供policy来源协议前提检查；当前C-v4仅有不被policy接受的计算类别，默认混合夹具的GENERAL／NO_LINK B家族又没有measure，均不得伪造为纠正目标。但现有`OntologyRecordCorrectionLoop.auditOriginalResult`仅承认已保存的refinement BUILD ReadingResult，核其真实request／frozenTask／candidateMenu／原答记录；B首层outcome不能直接冒充该BUILD原答。v12当前真实CLI已核首轮正常速度PATCH、原BUILD前像、完整prior-v5兄弟／raw、v6 fresh Reader和同cohort的BUILD＋PATCH两次物理启动；完整跨run第2／3轮、第四次CLI与unknown STARTED后续仍是有限未验边界，不把Store直控或旧v11结果冒充该整链。

  正常速度只读审查 `development/unit10-v12-protected-patch-continuity-sol-normal-20261026/final.txt` 确认现有纠正入口把原BUILD请求已含同category／key／record的候选当成前提；对BUILD**新生成**的记录，这会迫使无意义的第二次BUILD。旧policy-v1/v2与Loop原入口保持严格，v12新增封闭policy-v3的`originalBuildReceipt`目标字段：含前一真实v5 checkpoint、prior run／BUILD task、started／outcome／raw摘要和输入指纹，policy文件SHA进入v12冻结；这些外部字段只是待核主张，程序在同一认证上下文从前一run真实冻结输出策略Store和已结束运行重开v5及private三收据，形成已核typed receipt，不能凭自填hash证明原答。原答由保存的BUILD响应唯一category／key记录及其已核v5有效候选取得，必须等于三轮PATCH配方的原记录与SHA，并核同v4基线／范围／来源、请求／结构／终态；同次准备／纠正／发布复用这一已核结果，fresh进程独立重核，不重复装配完整原答库。首切只接受未经Overlay改址的具名key，碰撞改址明示不支持，原答不是自动已审语义。新Loop入口无原答审计命中须在Provider前拒绝；旧`begin`不变。受保护输出需同五文件的新封闭publication变体（module-v6），因旧v5 Reader只复原v4基线且不核prior-v5；新Publisher和fresh Reader独立重开prior-v5与原收据，保旧v3/v5严格。最小真实CLI反例先以已核混合v4菜单的空根正控和正常速度的**一条**合成、源码约束BUILD保存真实v5及raw，再按该实际响应生成policy，第二run无重复BUILD而断言plan-v4受保护PATCH零Provider排队，旧null-policy门曾在这个真实前提后产生行为RED；现已核首轮正常速度PATCH、同cohort的BUILD＋PATCH两次物理启动、旧正确兄弟／原答／raw保留、review-only与fresh v6。完整v12跨run三轮／第四次CLI及unknown STARTED仍未在同一配置纵切中直接核。没有真实协议前提时不得手填伪候选，也不得把B首层outcome冒充BUILD。

  当前受控实现把该RED接入为**仅policy-v3**的闭合子分支：`OntologyConfiguredRuntime.authenticateScopedGeneratedOriginals`提供同进程最小绑定（准确prior-v5 reference／Store、完整prior effective catalog、已保存original reading和private result Store），Executor在Provider前重核policy、scope、basis、v4收据、prior-v5 reference和private original。`OntologyRecordCorrectionLoop.beginForScopedGeneratedOriginal`以已保存BUILD的started/outcome/COMPLETE raw和receipt认证真实响应；从该响应唯一选择`(category,key)`，并将其同时与target摘要、prior-v5 effective record及每个已登记recipe的candidate-menu前像核对。它不再把新生成BUILD记录误当作原BUILD请求菜单中的候选，也不构造伪candidate；实际原reading继续作为受保护绑定证据。随后只以空的legacy-original输入启动既有`begin`有限账本，保留v1/v2原审计严格性、三槽稳定账本和第四次Provider前拒绝；recipe/history可按既有至多三轮合同登记，首轮正控仍只发一条normal PATCH。现有`prepare`、stable identity和继承的495 `ReadingBudgetBinding`不变；unknown STARTED、无原答、错误配方、已耗尽或试图继续下一轮均不能走Provider，且绝不重发BUILD。PATCH只形成review proposal，原目标有效对象不自动改写。

  受保护发布是独立module-v6，Store只接受精确五文件库存`ontology-admission.json`、`ontology-catalog.json`、`ontology-coverage.json`、`ontology-refinement.jsonl`、`ontology-source-map.jsonl`，并分别要求`ontology-refinement-protected-{admission,catalog,coverage,log,source-map}-v1`；旧v1/v2/v3/v4/v5库存及schema门不改。它把PATCH结果叠加到已认证的**完整prior-v5 effective catalog**：旧BUILD objects／siblings、raw、source-map、task disposition和无关记录保持规范字节连续，只追加一次PATCH raw、proposal和record-correction receipt。闭合receipt同时登记准确v4和prior-v5 checkpoint、policy target/preimage、original private started/outcome/raw摘要及按实际完整PATCH bytes计算的raw摘要；v6的签名完成／合同位来自实际PATCH而非v4。安装前的publication-time private boundary只读取当前run、该PATCH task的started/outcome/raw：核task/key/kind、source-map与input fingerprint连续性、canonical保存outcome与returned reading、已结束且structure-valid状态，以及COMPLETE raw与即将发布的raw/proposal一致。此私有核验不属于Reader。fresh v6 Reader不读private journal；它独立重开v4和实际prior-v5 policy Store，核两套上游payload、已发布catalog/receipt/target/raw连续性及PATCH proposal与已发布raw response，Markdown/HTML同样先执行这些公开核验再丢弃raw。真实配置policy-v3的保存BUILD／v5→受保护PATCH→v6五文件／fresh Reader／公开catalog和HTML，连同前版克隆与谱系负控，已在 `verification/scoped-protected-lineage-and-selected-kind-refinement-contract-fixed` 的受保护selector通过；旧scoped-v5 P09与v3 source-reviewed及新ReadingBudget三槽控制已在 `verification/protected-v6-old-publication-and-stable-budget-controls` 5/5通过。来源键必须从严格重开的`SelectedSourceBasis`经既有`sourceKeyFor`计算，不能读不存在的`sourceBasis.sourceKey`；Executor入Provider前与fresh v6 Reader的protected receipt两门都使用同一计算，受保护真实selector已通过。

  v6目录连续性须区分必需和可选字段。`EffectiveCatalog`的业务数组中，`objects/detailLines/relations/issues/isolated/quarantined/rawArtifacts`为必需；`decisions/agentDecisions/modelDecisions`等部分数组允许双方缺席。发布器与fresh Reader逐项比较prior-v5和v6时，双方缺席的可选字段视为同一状态，单边缺席或任一实值不等仍拒绝；不能全局放松`sameCanonical`，也不能删除字段检查。真实PATCH发布前的私有只读诊断逐项核对19字段：原业务数组、issues、isolated、quarantined及projectionData的canonical摘要均完全相同；唯有`decisions`和`agentDecisions`双方缺席被现`sameCanonical(null,null)`错误拒绝，且`prior.modelDecisions`缺席而本次为恰一条PATCH数组。两方法的局部可选字段修复已落；下一真实执行在独立的发布schema边界失败，尚未通过fresh Reader。Publisher应先以内部`EffectiveCatalog.VERSION_V2`完成比对，输出五文件前把**独立catalog内容**标为`ontology-refinement-protected-catalog-v1`并据此计算后续摘要；fresh Reader须先严格核v6五件及双上游，再把返回内存的副本还原为内部v2。不得扩大通用standaloneEnvelope或EffectiveCatalog的版本接受集。`sourceMaps`不在`EffectiveCatalog`根字段集合中，其真实载体是独立`ontology-source-map.jsonl`；当前v6已复验v4锚和本版行内摘要，但prior-v5专属的`reviewed-supplement:*`行是否逐项连续仍未证。后续须用真实prior-v5来源行、完整重签的v6五件反例核实，且Publisher和Reader对前版独立来源payload作比较；不能在catalog中虚加不存在的字段，也不能把自签`valueSha256`当成前版连续性证明。 已在现有真实配置受保护执行测试尾部写入克隆五件正控及两条全重签负控：单边新增空`agentDecisions`与未触及兄弟`objects.meaning`漂移，均要求full/HTML新Reader拒绝；全重签单边新增`agentDecisions`与未触及兄弟对象漂移的full／HTML拒绝断言已随受保护真实selector通过；这不证明prior-v5专属补充来源行逐项连续。 受保护原BUILD与PATCH raw守恒从已保存v6 checkpoint经正式Store重开`ontology-refinement.jsonl`核对；公开artifact键不提供原始refinement日志。v5→v6行内容只将封闭`schemaVersion`迁到protected版本，其余原行保持相等。 测试的v4基线和prior-v5原件必须分别用正式Runtime按受保护run已冻结的baseOutputPolicy、prior输出policy选出的Store重开；当前v6 output policy只用于v6目录与重签克隆，不能代读两个旧原件。 Root 的`verification/scoped-protected-v6-prior-run-lineage-real-red`已将主／测试源码编译为零错误；真实受保护v6正控及旧clone／可选`agentDecisions`／兄弟控制均通过，但把`originalBuild.priorRunId`改成另一合法`analysis-run:<sha256>`或JSON `null`后，完整fresh reopen与HTML读取均接受，出现四个拒绝断言失败。这证实fresh Reader遗漏了该独立prior-v5谱系核验；窄Reader修复已随真实受保护selector通过；两个合法异run／null谱系篡改的full与HTML四个拒绝断言均通过。修复只要求`originalBuild.priorRunId`为非空文本且等于独立重开prior-v5 publication的具体`AnalysisStepModuleAddress.runId().value()`。prior-v5专属source-map行连续性仍是独立未证边界。

  真实配置C零任务执行曾在v4完成及v12 refinement冻结后被首层use-context门拒绝；有限修复仅将已冻结的scoped-base input-v2、匹配C范围／来源／Step05、无任务且无补充／纠正策略的refinement分派至v2 Overlay和v5发布。根任务正式双selector已核C-v4→v12零任务→v5整链及R首层独立控制均通过，包含真实fresh读取和HTML；source-state的已知基线匹配、新增无锚来源未证及重签伪升级拒绝另由P09直接纵切确认。C来源菜单按真实C-v4 outcome locator和同basis R0只读签发；菜单选择地址本身不构成来源证明。

  C-v4只读任务菜单已接线，并由配置CLI及同配置Agent实际查询作有限验证。当前只签发本阶段真实outcome的`LOCATOR_SLICE`，其`blockRef`为`locator-slice-v1-`加该任务、sourceKey、unitRef与locator的canonical身份SHA，不表示旧P02块登记；不完整或矛盾的物理定位输出局部GAP。回执绑定已签发事实、已核选择、basis及outcome和sourceMap，输出不含源码正文，超过maxBytes拒绝。当前仍重开整个R0 VERIFIED_TEXT集合，只投影目标任务；全量读取成本留单元12评估。非空计划重新签发菜单时，以旧C-v4基线自身已核的冻结输出策略Store重开基线发布物；新v5配置的输出Store只承载新发布物，Step05证据与R0源码仍各用原有独立Store，不得互换策略来绕过身份校验。非空计划核对菜单，登记可核实的连续片段，冻结实际输入／schema摘要及normal身份，再通过现有refiner和v5发布路径执行；根任务在`verification/scoped-normal-local-computation-refinement-first-integration`显编并以17/17核真实LOCAL/C新正常速度启动、C非空BUILD／同cohort计数及Material／Provider／Refiner直接控。混合阶段的真实菜单→非空normal BUILD→v5 fresh/public链另有`verification/scoped-mixed-issued-source-identity-and-profile-green`有限正控；它不能替代选定单kind REFERENCE／BUSINESS_BINDING。现已在已有真实R-only与B-only配置测试尾部补两条源自各自v4发布物的程序签发菜单→plan-v4 BUILD→v5鲜读／公开结果直接门，尚未编译或运行；若B原夹具没有物理菜单，必须记录真实缺口，不伪造SOURCE_SELECTION。全R0 VERIFIED_TEXT重开成本仍留单元12实测。

  真实非空C计划通过菜单重签与执行冻结后，旧`OntologyBusinessRefiner.execute`的normal速度门暴露独立缺口。已核scoped input-v2＋`OntologyRefinementExecutionContext.scopedFastMaterial`有显式fast入口，要求封闭`model/reasoningEffort/serviceTier/fastMode`且`fast/true`；旧全部normal `execute`重载保持严格。真实配置C非空BUILD执行`FINISHED`，当时的fast启动参数、保存响应、fresh Reader、SourceMap及HTML均通过；此前共享预算直接断言取得真行为RED：原first-layer同cohort物理`reservedStarts`执行前为1，执行后仍为1，预期2。计划任务数不是495证明。有界修复从真实首层C已保存的`orchestration.budget`七字段、同basis/source receipt、配置与已存在journal核身份，沿`OntologyRefinementExecutionContext`私有proof传至Executor；新v12 `refinementExecution.verifiedScope`封闭保留公开七字段，Executor以新refinement runId／`ontology-refinement` phase绑定同一cohort，Refiner以现成`ReadingBudgetBinding`执行当时的fast。根任务显式编译并在真实C纵切核同cohort `reservedStarts/observedStarts`各加一、超继承上限的计划在Provider前拒绝、CLI与Agent同菜单，同时核旧Refiner十三项及查询六项，总20/20通过；有限Sol只读复审未见引入的Critical／Important。此为历史测试速度下当前C的物理计账交接，不是整体495语义验收；旧v9–v11/default路径及C以外阶段未由本测试提升。后续新启动按用户最新覆盖切正常速度：保留相同已核cohort proof和现有normal `ReadingBudgetBinding`重载，`default/false`四键任务、私有executionBinding与实际Provider模式逐字段相等；历史fast冻结件严格按原值读取，若待执行fast任务会调用Provider，须在调用前拒绝并另启normal任务，不得静默改档。该迁移已有真实配置LOCAL与C新启动、非空BUILD的本地Provider argv及Material／Provider／Refiner直接控共17/17通过（`verification/scoped-normal-local-computation-refinement-first-integration`）；这只证明有限新调用机制与同cohort计账，不替代R/B/mixed完整执行或395语义验收。

  新C补读已结束但返回`INVALID_JSON`的实际纵切暴露了独立读取缺口：执行器已准确保存`executionComplete=true`、`contractComplete=false`、完整私有raw及原C基线，但旧v5公共Reader只从原v4 outcome重算，拒绝正确的失败目录。现实现把真实`ScopedRefinementReadings`的两个布尔作为已签v5覆盖文件的封闭新形状，由具名Publisher收到执行器的实际值；新进程先独立重开同basis v4，再合取原基线与补读状态，核输出`executionComplete/contractComplete/requiredScopeComplete/semanticReviewState`。旧v5覆盖文件无该字段时保原严格形状与只从基线得状态，绝不从诊断文字猜`requestEnded`，也不把旧fast完成件改写。现有四参直接发布入口保历史/直接投影旧形状，不宣称新增模型补读完成；真实Executor一律走显式六参状态入口。根任务已以该三类源码快照显编并完整跑通真实C ended-INVALID_JSON的配置启动、私有失败原答/完整raw、v5发布、fresh Reader及新进程catalog/HTML 1/1；P09四参和旧v3正控已另以3/3通过。正常速度合流后另见下文schema无效对象的窄修与真实配置核验；R／B／混合补读仍待分阶段验收。

  非空任务的失败保存已另用真实C补读检验：原v5公共Reader只从旧C基线outcomes重算`executionComplete/contractComplete/requiredScopeComplete`，会误拒已结束而合同失败的新补读目录。现新v5封闭覆盖形状签入真实reading完成与合同位，鲜读先独立重开旧C再合取这两位；已结束`INVALID_JSON`兄弟的私有完整raw、旧正确基线、新目录和新进程catalog／HTML均通过配置纵切。旧v5四参直发形状及v3读取继续按历史合同，不能借新字段追认旧原答或把失败改写成成功。

  正常速度合流的有限Sol审查发现另一个独立合同位：Refiner对可解析但不合schema的对象保留原对象及`metadata.structureValid=false`，旧Executor只看`response.isObject()`会把新v5合同位签成true。真实C配置反例在私有完整原答、schema诊断和正常结束均成立后于`verification/scoped-schema-object-and-task-query-final-capture-red`报该行为RED；窄修仅在`executeScopedRefinementReadings`要求对象及显式boolean-true结构有效，根任务显编并以同一配置selector在`verification/scoped-schema-invalid-object-signed-contract-green`核1/1通过，无跳过／源码漂移。它保持原C和前一成功v5候选、原raw及fresh catalog／HTML；不能据此声称所有业务语义或R／B／混合补读已完成。

**输出：** 有范围、有责任对象的冲突／来源差集／处置回执。不能隔离的原因属于整份合同问题；可定位的坏记录只影响真实依赖，独立正确结果保留。

**验收：** 三节点传递冲突、合法数量下错误来源ref、合法历史多余ref、缺答及原5个无完整B的不同处置均有直接反例。旧记录仍严格读取；新核验不静默改写旧“通过”或旧失败。

### 第四步：设计准确端点绑定，并冻结真实执行档位

**输入：** 原LOCAL全部具体实体、真实用途／关系槽、既有审定定义及准确Provider绑定；不预设存在新的端点绑定载体。

**当前困境：** 固定用途对只指定LOCAL任务，未指定其中哪份实体定义；关系附属量的relationBindings也不是该映射。旧唯一CURRENT门是装配限制。另外已有GENERAL_LINK页面固定对在Assembler按leftUseRef／rightUseRef选择PAGE_OPERATION，P10.expectedOwners却重按entry找BACKEND_OPERATION；即使每页仅一个实体，也可能失去正确端点。原设计只披露并延期多主体，没有完整覆盖这两处问题。

**先修现有固定用途接线：** P10必须与当前Assembler消费同一真实recipe。明确页面对按已核leftUseRef／rightUseRef及依赖定位LOCAL，不可改选同entry的后台用途；旧无固定页面端点的技术对才保留原BACKEND_OPERATION回退。固定字段不完整／side或依赖不匹配仍拒绝，不能借回退绕过。此项可独立于下述多主体新协议验收，不必等待整个新合同；新校验身份、历史重核及准确保存地址仍要列入后续计划。

**最薄目标：在原R请求内选择准确端点，再冻结每条关系归属。** 不新增导航／选端点模型轮，不生成实体全排列，不改L定义：

| 部分 | 输入、输出与实际消费者的目标 |
|---|---|
| 有限候选目录 | Assembler只从本固定用途和原候选用途的真实LOCAL，取具体定义地址task/category/path、原角色、类型条件及证据。不能仅凭CURRENT标签强制只留一份，不从全库按名找对象；未合格但可核读项沿既有pending机制保留性质 |
| R的槽与决定 | 输入继续固定来源选择观察和候选用途；将“所选类型是否对应候选定义”与“本联系的当前／来源端点”分开。新版本回应对本槽给零或多条具体关系绑定，每条绑定有准确两端、条件和原文；不是比较来源实体和当前实体是否同型 |
| 程序的检查 | 只核地址存在、类别、所属用途、固定调查范围与证据定位；不按中文解释代选，不把合法ID当语义正确。未决只限制真实依赖；独立关系和C保留。不能仅删除uniqueCurrent的if后直接传数组 |
| B和目录消费 | B绑定真实R记录／绑定地址及对应场景，量／规则／指标逐条归属；P10、source-map、保存和Reader消费同一映射。不仅expectedOwners，definitionPair及concreteCurrentBusinessName也不能再次通过concreteCurrent唯一门推翻前面选择，后续计划须具名列这些消费者 |
| 版本与范围 | 新输入、Schema、parse、Validator、前置、P10及保存重开须一起迁移；旧v1及历史v8严格保留，新形状不混入旧合同。仍为395原逻辑范围的有据处置，不因多主体展开2314或新增任务笛卡尔积；身份若重算变化须有准确旧→新对应 |

模型仍可能选错合法具体地址，需原文语义核对；本机制去掉的是“识别出多个具体实体就不让继续读”的装配障碍，不能承诺任意模型100%正确。额外上下文只应是有限地址／用途目录，完整LOCAL已存在不能再复制；实际大小必须准备后测量。历史原答是历史输入，不因新合同就成为精确请求缓存。此合同改造与第二步小修分别审阅和排期；本轮目标已获批准；完整纵切接通并通过前仍保持旧门，不能只删除唯一性条件就放开。

**AUD-10设计：** 按用户最新覆盖，后续第一层、第二层及开发/测试/审阅调用均显式选择正常速度（default、fastMode=false），进入冻结执行身份；不得继承不明null档位或只改展示文字。旧serviceTier=null/default/fast原答保留其实际身份，旧已冻结fast请求不能篡改后冒充正常速度；新start生成准确新身份。业务重新识别来自本次明确批准的验证范围，不是仅因档位变化就重读。私有版本迁移须列全发送、解析、保存、重开消费者，不能只换一个常量。

**输出／验收：** 先验两侧PAGE_OPERATION各一具体实体且无backend LOCAL的固定对，现有backend技术对兼容、固定端点不被偷换；再用同用途两个具体对象、角色填错、一个来源对应多个候选、同型比较错侧及一条未决关系的正反例，验证L→R→B→P10→新进程Reader，不只测输入装配。脚本可证明机制控制，不能证明66个历史阻断都已恢复；真实语义改善在本次批准的新阅读后判定。执行档位用假Provider捕获两层新启动的实际`default/false`参数、所选Provider和冻结私有身份逐字段相等，并以正反例拒绝fast/normal相互伪装；直接测试零在线业务调用，历史fast与normal签名件各按原档位读取。

### 第五步：处理有数据支持的内存与耗时成本

**输入：** 同一来源、原答及结果；现有wall／RSS／累计分配及Reader次数收据；本批准确代码路径。

先分别计量准备、材料加载、摘要／来源核验、发布和新进程重开。仅修改实际命中的重复物化／核验点：同进程传递已验证不可变对象，任务引用原有正文／材料身份，必要集合建立一次索引。新进程和独立artifact读取仍完整核验。不能把降低读取次数说成已经减少全部payload驻留。

**AUD-12有限ID检索实验（直接控有限GREEN，整体收益待实测）：** 原五入口LOCAL实际execute历时909.124秒的一次只读线程采样在471.16秒处命中`OntologyUseMaterials.necessaryLink→inputRow`，其已冻结材料含10,372条link；这是重复逐ID线性扫描的具体候选，不是该调用独占471.16秒CPU或整体加速量的证据。首切只处理同一`OntologyUseMaterials`实例上`sourceUnit/body/necessaryLink/use/selection`五个经`inputRow`访问的数组，第一次访问某数组时按现有行序建立`ID→内部ObjectNode引用`，不复制正文、不改变输入规范字节、指纹或wire；构造器与`input()`的deepCopy、每次返回行的deepCopy及来源验证仍保持。索引只在本实例内懒建，以线程安全的一次发布供后续读取；其他范围、别名和依赖遍历不挪入通用缓存。非空查询引用门、每行对象及非空文本键门、缺失返回null、仅查询到重复ID时拒绝。若合法前缀后出现坏行，记录首个坏行的原有`IllegalArgumentException`消息、有效前缀首项与重复ID；查询到在坏行前已重复的目标仍先报重复，其他查询报原坏行，以保持当前逐行检索的失败先后。直接测试用真实Jackson树内的测试专用计数数组观察五字段重复查询的行遍历数，并覆盖目标重复／无关重复／坏行先后／返回深拷贝；计数器不进入生产API。根任务定向RED显编并观察五表各`8×128=1,024`次实际遍历；修复后`verification/materials-five-row-index-and-request-controls`显编并通过新8控及直接相关Factory／物理源码3控，11/11、无源码漂移。正常速度有限Sol复审未见引入的Critical／Important。另一次旧实现同saved LOCAL的fresh artifact读取耗时65.273秒、RSS 5,708,402,688B、输出SHA不变；该读取未证命中`inputRow`热点，不把其后像差异当查找提速。相同输入／配置的后续wall、RSS、分配量与完整结果／来源对照仍待完成；不预报收益。

**AUD-12：同次v4基线只核一次（局部已实施，整体收益待验）。** 以下“当前／候选”描述为整改前调用结构，当前有限实施状态见紧随的Java内存支线；不得据此重新实施。 配置`prepareScopedRefinement`当前先以旧基线冻结policy建立Store，调用私有`reopenRefinementScopedBase`；它经严格`OntologyCheckpointReader`完成一次v4 module重开与Step05、五文件、scope、前置结果核验。紧接着同次调用`OntologyArtifactReader.openScopedRefinementBase`，该公开入口先重开同一v4 module并解析目录作profile分派，再调用同一严格CheckpointReader，再重开一次module。零补读计划中因此至少有三次同一v4 module重开，R／B／混合还重复重开其真实前置；这只证明重复路径。独立preparer整体收据为699.895秒／峰值RSS 6,335,537,152B；profile修复后的真实零补读v5 `start`已`QUEUED`，全进程707.911秒／峰值RSS 8,606,208,000B、业务调用0，所用已保存v4冻结配置文件325,421,301B，新v5冻结配置文件75,958B（`diagnostics/unit12-scoped-start-material-sizes.json`）。这些是文件大小和整进程读数，不能从中分摊重复重开的堆占用、耗时或预测“3→1”收益。候选薄改仅限同一次私有配置准备：在**第一次**已核的typed `OntologyScopedComputationCheckpoint`或`OntologyScopedCatalogCheckpoint`上立即构造现成`OntologyRefinementInput.readScopedCanonical`／`readScopedCatalog`，后者必须保`verifiedPrerequisites`而不能由扁平taskRef重造；随后仍执行原`verifyRefinementInput`及saved request、冻结profile、旧policy/receipt、Step05、scope/final/stage、manifest、预算和来源核验。私有helper可只交回现有扁平metadata及构好的input，不长期持有`verifiedPayloads`，不新增公开绑定、Store、cache或版本。旧`OntologyArtifactReader.OpenedRefinementBase/VerifiedRefinementBase`是明确的v2 first-round绑定，不能冒充v4；公开`openScopedRefinementBase`、Publisher安装前的独立认证及跨进程fresh Reader均保原独立重开。测试先用既有真实C及R／B／混合配置夹具核输入canonical、前置角色、错policy／错scope拒绝与完整零／非空补读，再审调用点确实从三次减至一次；现成测试内`CountingModuleStore`可用于私有helper计数，但它不能独自证明整次Runtime的调用数，不为计数新造生产API或脆弱源码文本断言。正式同条件v5 start前后计量和完整结果／来源守恒通过后才可报告收益，当前profile正确性修复与此优化分开。

**Java内存先行薄支线（2026-10-26已获用户批准）：** [Java内存薄整改设计与计划](evidence-ontology-java-memory-thin-remediation.md)将首批限定为Runtime同次严格Reader结果交接、Overlay方法内一次快照、scoped Publisher封闭对象减少往返三个修改。实际v4五件载荷共357,701,255B，不能与325,421,301B冻结配置混算；同次准备3→1可省两次载荷读取及解析，execute前置也会走此准备方法。独立执行器、Publisher和fresh Reader来源核验不减少，构造器／公共getter防别名、原答及完整业务结果保持。内存与wall降幅尚不可可靠预测；7.0GB RSS／600秒仅为建议准备阶段验收目标，不是测得收益。M1两selector及旧零任务控制已通过；三类薄改合并后C/mixed2/2、M2/M3保护4/4，正常Sol有限独审无引入缺陷。M2快照7→2已实际观察，M3输入2/effective8；后两次包含canonical封套与不可变结果，保留防别名。另一个Overlay raw-only顶层目录遗漏在修改前实现也已复现，按所属设计具名修复，不与既有S3原答缺口混同。同12g正式start／execute／独立inspect／fresh HTML及零模型守恒均通过；8g执行通过；独立HTML Java0但诊断污染使净测量拒绝。7GB RSS目标未达，性能义务保持开放；按已批准薄边界完成稳定性门后继续原plan，不自动扩大全局存储整改。具体RED／GREEN和计量由内存详细设计拥有。

本步不自动实施全局正文共享、按选区加载或全套流式存储。这些会影响指纹、冻结配置和canonical消费者，须先有准确副本与保留者数据，再决定是否值得薄改；现有三类局部优化不重复实施。

**输出：** 每项优化的真实命中、前后wall、峰值RSS、分配量和完整结果／来源守恒。没有改善也保留真实结果，不挑最快样本，不提高堆后宣称根因消失。

**验收：** 相同JDK、堆、输入、配置和计量设置串行比较；Adapter样本与refinement整链分列。正式总耗时及RSS单独判定；当前没有足以承诺未来降到多少GB或快几倍的数据。

### 第六步：正式链路回放与交付

**输入：** 每步通过的Java修改、准确版本分派、现有真实请求／原答／采用决定；先原5入口／2包对，再核现有395项处置。

**处理：** 先使用正式CLI／Agent→校验→Publisher→新进程Reader→HTML，以原答及scripted Provider验证控制；通过后按批准实施计划运行程序生成的业务范围，首批99不额外重复。旧原答只作历史输入和语义参照，不能假称新请求的精确缓存；旧诊断保留，新答案允许有据改进。补文导致新材料时，旧quote只能依据当时确实发送的材料核对，新正文不能追认旧答。

**输出：** 实际改动Java类与Java测试清单、对应失败→通过证据、正式发布／新进程重开回执、业务与来源差异表、当前HTML、395处置及Backlog变化。

**验收：** 未声明修改的业务记录、条件、顺序和来源不变；确有修正的记录逐项具名，不能要求错误结果也字节不变。引文不合法不等于业务错误，Schema通过不等于语义正确；不得把工程完成写成395项全部正确或无泛化保证。未经批准不产生新的业务模型调用。

## 三、16项审计的本批处置

| 审计项 | 本批范围 | 未关闭边界 |
|---|---|---|
| 01—04 | 第2步修准确选材、去重、L/B共用的有限阶段检查及类别适配 | 独立属性自动追加不冒充支持；guard路径和完整算法不因机械阶段检查修复关闭 |
| 05 | 第4步先修现有页面固定对的P10接线，再迁入原R内准确端点绑定的已批准目标合同（尚未实施） | 两段分别验收；新协议不是已有接口，多主体全面消费者及有限语义验证前仍开放 |
| 06 | 第3步补旧P10传递冲突保护 | 不自动语义判同异 |
| 07 | 第3步保持正式关闭并补启用前反例 | 不开放新SAME／ISOLATE |
| 08—09 | 第3步补有限来源差集及范围处置 | 不宣称全业务必要证据自动闭包 |
| 10 | 第4步后续新增调用明确normal/default且关闭fast，实际Provider与冻结私有身份一致；历史fast/null/default各保留原身份 | 不改变历史速度与精确复用事实；待执行旧fast不能暗换为normal |
| 11 | 第5步先命中计量，再做数据支持的薄修改 | 不承诺全局共享／存储迁移或未知性能收益 |
| 12—13 | 第6步核现有有限能力及准确未证范围 | 完整调用→SQL／算法证明、全部自动关系卡不在本批强行补成 |
| 14—15 | 第2步补发布末端局部失败隔离及审定ADD当前typed引用保护 | 与未开放SAME分开，不能用普通BUILD或仅完整原答的测试替证 |
| 16 | 第2步让模型可见块与物理可引用块对齐，完整消歧窗口同块 | 现Validator拒跨段quote但上下文可跨段；不把静态缺口记作模型幻觉或已发生的历史受损 |

原25项Backlog仍按实际声明范围验收。16个审计定位不是16个全新业务缺陷，也不是“全部关闭”的计划；历史17项有限关闭／8项开放不变。

## 四、CLI交接与语义命名的追加设计

用户追加的全仓检查同样按“实际代码模型→文档校准→反向审计”完成，详见[阶段交接设计](../modules/source-analysis-stage-orchestration.md)。它拥有命令能力发现、四kind按冻结范围执行／观察、可解释摘要及准确artifact键、同一Skill串联和分层命名规则；不是把每个helper变成公共命令，也不改变本体识别算法或增模型轮。

当前single缺公共结果视图、FAILED本体不可读、catalog只内部调度引用／计算／绑定、readRequests无调度consumer、main无独立帮助等，都不能靠更新Skill说明假装完成。先按实际存储／来源／预算定义新控制和观察合同，复用现有Agent、执行器、journal与Reader；默认批处理／并发和旧版严格读取保留。

当前正式kind已具完整语义。设计主流程及标题使用职责词；批准后的有限Java类/helper重命名与旧wire／路由／目录身份另计。Prompt即使只去简称也改变新请求指纹，不能冒称历史精确缓存仍同一请求；不为名称变更重跑395。技术现有三命令与尚未实施的四命令分别说明。

## 五、后续计划与批准门

设计与详细实施计划均已获准，按[实施计划](evidence-ontology-production-remediation-implementation.md)推进。第2步各工作单元独立验收；第4步端点合同是明确额外范围，不把它估成删除一行if的小修。设计六步不等于六次测试或六次模型调用。生产事实仍须以直接验证及正式交付订正，不能由批准状态推导已经实现。

生产代码修改在该计划获准后开始。本文已明确的端点及阅读块表示迁移必须在后续计划列全消费者和版本；若另需本文未列明的新增字段、公共方法、新决定类型、模型交互或存储框架，则先修设计及计划，不边执行边扩大。正式通过、有限语义通过和全范围正确分别交付。

### AUD-12当前有限实施状态

M1 C/mixed及旧零任务直接控制通过；M2根快照实测7→2，M3输入2/effective8，其中发布封套与不可变结果保护保留。raw-only旧Overlay顶层目录缺失已用修改前实现复现，本次单独修复，不与先前S3原答问题混同。M4同12g正式发布／重开／HTML已通过，99候选／未采用逐值保持、65个own回答payload和身份保持、34前置保留。单元13有限工程门已完成，单元14尚未开始；8g执行已通过；独立HTML Java0但净测量受诊断污染拒绝，峰值目标仍未达。唯一细节以Java内存薄整改文档及主进度真实回执为准。

### AUD-12实际执行分支补充

M1—M3同堆start耗时595.965→184.177秒，但RSS7.893→8.566GB；execute于GC后11,837MiB/12,288MiB压力下受控终止，原锚与预算保持。线程及真实反例确认同一个Executor→Publisher区间源基线重开6次，而两道独立认证只各需1次。M5/M6复用每道认证自己刚严格核过的checkpoint，不跨边界复用信任、不删除canonical／来源门；细节、实际RED和有限边界由Java内存薄整改文档拥有。该补充仍属于单元12，不产生新本体识别阶段。

### 新版整理入口的审定能力边界

当前scoped plan-v4 Runtime拒绝reviewedSupplement，不能把legacy的verify／applyReviewedAdoption内核写成scoped CLI正式采用已接通。v4公开artifact可查询目录、覆盖、来源和准入，尚不直接输出ONTOLOGY_VIEW_HTML；从受限source-menu生成真实非空BUILD后，v5／受保护v6可生成可读候选HTML。普通Overlay与PATCH均不自动提升业务语义审定或admission。

旧已审图仅作逻辑参照，不暗中导入或按名称合并。正式候选发布、人工逻辑核对、已审采用和正式准入须分别报告；来源、495共享预算及稳定目标三次保持。该能力边界归原18／22／23，不能因零模型工程链成功而关闭。
