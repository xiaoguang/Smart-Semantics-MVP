# 本体实验与生产：完整链路差异矩阵

状态：**只读代码／实物核对，生产设计已同步；没有实施本矩阵中的迁移。** 范围覆盖当前两大层、必要材料、模型职责、采用、保存、CLI、来源、业务图及性能。不是把历史每个失败Prompt作为一个待实现功能，也不把原实施计划中的已完成项重新报成缺失。

## 判定依据和范围

生产当前仍有正式可执行的本体分支。私有配置v12、scoped目录producer v4、scoped refinement producer v5、protected refinement producer v6分别存在；这些数字属于不同载体，不能以“最新v6”覆盖历史版本或把旧v3概括成全部当前实现。代码行号是本轮工作区定位，后续改动以方法名和快照摘要复核。

本次核对了生产材料／Assembler、Planner、Validator、Refinement／Overlay／ReviewedSupplement、Publisher、Reader、Projection、Renderer和CLI的实际消费者，并对照最新零模型E、H全部业务页、P明细展示、F定向财务、D有限增量、run-4源码审阅及v6模板实物。未运行测试、Provider、395识别、JDT、前端／SQL分析或客户程序。源码、测试、资源、Skill及构建1111文件已在私有只读审计目录冻结，文档收口再核摘要。

成熟度：**已接通**＝实际入口有消费者；**部分**＝只对有限版本、形状或范围有效；**内核**＝代码函数存在但正式采用未开放；**待迁**＝实验有实物，尚无等价生产链；**未证**＝实验亦未通过。工程接通不等于语义已审，语义有限通过不等于正式准入。

下表Java路径相对`src/main/java/org/sourceanalysis/app/`。生产设计的目标算法由[业务视图推导详细设计](../modules/evidence-ontology/business-view-derivation.md)拥有；本表拥有当前差异与实物证据。

## 第一层：证据和首版识别

| 差异／能力 | 生产真实接点及状态 | 实验实物与准确区别 | 生产目标／不该改什么 |
| --- | --- | --- | --- |
| 技术索引选材、冻结补文 | `analysis/interpretation/ontology/OntologyUseMaterialPreparer.prepare:96`、prepareFrontend:151／prepareJava:682／preparePersistence:860，Assembler.assembleInternal:40；已接通 | 实验同样复用冻结材料，没有凭空增加证据。F另外核必要异常helper 746B；不证明所有任务业务依赖都齐 | 保留已有Reader和索引，只补当前主张的直接缺文，不重跑分析器或整库递归补文 |
| 页面生成范围、四类阅读 | `OntologyTaskPlanner.selectFrontendUses:125`、`OntologyUseTaskPlanner.plan:31`；Executor scoped LOCAL:1640、COMPUTATION:1703、REFERENCE:1763、BUSINESS_BINDING:1866；已接通 | 历史395是规则生成范围，E是复用后继目录的零模型投影；二者不是同一层的调用数 | 不把395写常数、不扩背景2314；第二层只读实际结果和具名缺口，别再识别395一次来获得图 |
| 当前生产运行与实验来源集合 | 正式记录为320份结构回答／73前置阻断／2失败，WITHHELD；历史390候选及其原答可作为输入 | E的27主对象／191关系／605属性来自既有实验整理链，含模型原答及有限源码审阅；不是最新320回答自然合并所得 | 用准确run/task/category/path映射区分原答，不能把实验图贴到新运行后声称同批全通过 |
| 多主体、固定具体端点 | Assembler.assembleReferenceV2:318／definitionKeys:383／assembleBindingV2:667；新scoped链有限已接 | 实验不以“恰好一个CURRENT”作为继续阅读门；新R/B也有相应具体端点能力，不能报整项缺失 | 旧uniqueCurrent:1715及旧分支:441/481/795严格保留；新范围逐关系端点，不追改旧答为新协议 |
| 记录隔离和正确兄弟 | `OntologyResultValidator.validate:86`先全答结构、后记录诊断；Overlay.applyBuild:389／addCandidateRecord:562；已接 | 实验保住已识别实体、正确调用和独立关系，不以局部引文／公式错误停止全批 | 来源／身份错误停止受影响范围，语义局部错误不得抹掉无依赖兄弟；整答JSON失败不能假装逐记录解析成功 |
| 原文边界和出处 | Import.verifyPart:205／verifySchema:237、Overlay.reviewSourceEvidence:958；部分已接 | 历史拼接、手写引文和错误单元选择曾反复失败。F/E使用保存块、准确地址和程序回取；E核96旧witness／57文件 | 继续连续物理块、作用域和真实发送正文检查；程序地址合法不证明语义或完整调用链 |
| 计算、数量及值阶段 | 第一层量族、Call/Argument/Transform/Branch及有限引用检查已有代码；完整算法仍有限 | run-4拆12量、E隔离默认回填恒定化、减法说明错边界，含FINITE_AGENT_SOURCE_REVIEW；不是Java已自动找出这些错 | 用明确来源、量种、过滤、粒度、单位、默认／覆盖和阶段；保留NOT_VERIFIED，不拿合法引用作公式正确证据 |

## 第二层：候选整理、补读和采用

| 差异／能力 | 生产真实接点及状态 | 实验实物与准确区别 | 生产目标／限制 |
| --- | --- | --- | --- |
| 完整状态交接 | RefinementInput.canonicalCandidateMenu:782／appendCanonicalCandidateRows:820；已有准确原答菜单 | H显示记录没有完整review；E回取run-4原记录、facet、历史引文状态才可安全分组 | 显示摘要不能当完整推导输入；交接原答＋原状态＋采用范围＋出处，缺项保留局部未决 |
| 当前、旧提案、未采用原答 | 生产能保存历史、原答和有限审定包；部分 | D/F显式分开actual accepted、retainedCandidate、priorUnadopted；采购曾把旧ADD误当已生效 | 下一次阅读由真实采用回执生成current，不从raw里的ADD／YES或文字自行推已采用 |
| 新局部键与候选键 | Overlay.responseLocalKeyNamespace:462／retainGeneratedKeyOrigin:608；部分；Material.reference:737仍允许任意字符串 | 新BUILD曾复用菜单键而被Overlay拒绝；实验固定目标／槽避免目标重复，不能认为只改Prompt已修生产 | 新记录键不与菜单键重叠，同答唯一；Schema、Prompt、Parser、存储同步；旧Prompt／raw不改 |
| 对象同异决定 | Overlay.applyWire:1226／pairDecision:1383／mergeSameObjects:1445；内核 | 旧判同实验与有限源码审阅形成具名决定；当前生产ReviewedSupplement.validateDecisions:342只接受ADD_RECORD | 语义SAME与显示别名分开；先补当前形状引用闭合和传递冲突，不能直接开放内部SAME |
| 跨组同型与条件变体 | 内核有对象sourceFacets与属性变体；正式通路部分 | 采购订单两个用途可归一，来源／当前角色不替类型；具体不同业务仍分开 | 职责、身份、范围、条件和证据判同；不按名称、共表、同方法或同接口决定 |
| 完全重复关系 | Projection.projectWire:37仅按relationKey校验，不是全载荷消重；待迁 | H原230关系按完整相同载荷及既定内容别名投影为191，230原件保留 | 相同两端不同作用继续分开；全载荷、状态、来源与用途相容才作显示别名，不压成“包含” |
| 完全重复属性／维度 | 对象SAME的mergeInheritedProperties:1522不是此能力；待迁 | E93属性候选组134副本，经外部状态切成54组68副本；673→605。两个维度组146保持 | `kind+id`／全载荷仅排id，再核外部状态和冻结基础；代表、成员、原答和各自出处保留 |
| 外部owner单／复数形状 | 生产多个旧／新归属形状有有限消费者，未形成E同一守卫；待迁 | E实际同时出现ownerRef和ownerRefs，不能把4个维度误报来源不可用 | 保留数组，不规定唯一主体。仅沿已批准身份映射核等价，未知形状局部保留 |
| typed重绑和有序数组 | Overlay.rewriteRegisteredReferences:1589／rewriteArray:1637／rewriteMetricOperands:1654；旧形状内核 | H用Set曾破坏8个真实回环；E新别名没有命中图／operands，因此图及操作数全部原值 | 登记每类引用及消费者；未知形状不猜换；path/operands/intermediateRefs保序保重复，不做自由文本替换 |
| 内容入口与主对象 | Projection.projectDocument:122／projectDetailRelation:135／isDetailLineObject:651／ParentIndex.read:712能消费明确历史形状 | P接回3内容46属性；H20原内容变19入口，o90保两facet／14原属性 | 下游可收纳不代表新答能生成。新BUILD objectSchema:494缺kind/documentRef，须同步生成→采用→保存→Reader→投影 |
| 主单与行字段分层 | 既有document/detailLines可显示；新普通properties不会自动分粒度；待迁 | E外层operNumber/depotId/preNumber/finishNumber四项分层；两项引用既有定义，两项只回取页面输入 | 不因key相同跨用途借定义，不把行字段扁平作主单单值；无定义就留缺项，不手造内容对象 |
| 逐字段错误说明隔离 | applyIsolation:2057按记录／依赖隔离；正式审定不收ISOLATE；待迁 | E只隔离quantity meaning与metric meaning，保正确量定义／公式／有序操作数／候选状态 | 增加受限“有效说明屏蔽＋原文保留＋已有definitionRef”，不是任意JSON编辑或整记录删除 |
| 一量一口径、账户公式 | 生产可保存基础量／指标和有限检查，不能自动纠正全部口径 | run-4将首页两金额分开，9账户分量，指标5／4操作数；语义作者为有限源码审阅 | 将既有具名审阅作为输入，检查来源、表达式和依赖；不从公式字符串自动推导正确业务意义 |
| 关系可解释信息 | Material.relationshipSchema:510有meaning/fields/conditions/actions/results；Projection.enrichSupplementRelationDetails:241等部分已接 | 实验卡另区分两端、连接字段／多跳、分层约束、动作、结果和可推边界；一些来自人工源码审阅 | 新合同须可表达准确两字段和阶段，不把普通字段描述猜成完整关系卡 |
| 引用方向与业务方向 | 新BUILD Schema无独立referenceDirection/businessDirection；生产默认只读保存from/to；待迁 | 来源保存向上游、业务承接向下游可相反；两种线索单独证明 | 显式保存两方向及各自依据；一方未证可空，不能在Renderer按中文名称反转 |
| 固定待修槽及来源角色 | PATCH已有目标／字段白名单；F四槽、角色菜单机制尚无等价完整生产装配 | D自由数组重复6条面向；F固定目标／面向消除结构冲突，一次只增7付款事实，收款仍漏异常 | 固定地址由程序拥有；共享Java/XML继续可读，页面角色由已核来源约束；不强制每包唯一对象 |
| 主张直接依赖补齐 | `prepare`、sourceMenu及protected-v3已有有限同源消费者 | F补helper746B，旧16＋新7＝23；收款已给helper仍未补出 | 缺文才补文，材料已给漏读记MODEL_OMITTED；不按工具／异常整类删，不递归追全部框架 |
| 稳定最多三次与局部采用 | CorrectionLoop.audit:60／recordIdentity:110／begin:139；Policy.reopenProtectedV3:82；Executor.executeScopedProtectedCorrection:600；已接有限 | 历史部分实验经逐次授权超过原额度，不可复制成生产默认；E八菜单全部禁用 | 沿真实历史和父预算计数；换名、重开或Schema变化不清零。工程ACCEPTED_FOR_REVIEW仍非businessCorrect |
| 已审包正式采用 | ReviewedSupplement.verify及validateReviewedCitations:973有前像、作者、来源；ADD正式接通 | 实验MOVE_OWNER／字段屏蔽／内容分组等不全是ADD；没有等价正式采用 | 各操作单独typed能力，先保护全闭包再开放，不用增加after或忽略kind绕过ADD-only |
| 问题分类和去重 | 原issues／diagnostics已有；实验三类和已处理历史未全统一；待迁 | 确认错误、真实缺证、旧引文问题、已处理历史分别归档；SOURCE足而Luna漏答另类 | 按稳定记录／主张／字段／范围去重，不能用143提示数当143业务错误；解决项不继续当当前缺口 |

## 发布、读取、图和运行约束

| 差异／能力 | 当前生产事实 | 实验／待迁差异和准确目标 |
| --- | --- | --- |
| 正式发布和重开 | Publisher.publishScopedCatalog:358为v4、publishScopedRefinedInternal:971为v5、publishScopedProtectedRefined:1177为v6；ArtifactReader.reopenRefinementPayloads:783 | 旧／新五文件和真实raw union已有。E的changes/view/deferred等仍是私有文件；新决定、状态、别名和屏蔽必须进同一版本化目录／source-map，不能只附HTML |
| 同一有效视图 | Renderer.htmlRefined:282→ReadingProjection.project→browserDataset:408已有通路 | 尚未消费E精确别名、外部状态和字段屏蔽。对象、属性、明细、关系、公式、维度、范围及导出必须来自同一derivedView |
| HTML公开来源 | Renderer白名单:21有隐私保护 | 不能因此丢每个折叠成员的公开出处／独立状态。私有raw仍私有，公开页只给安全出处和原定义面向，不嵌本机路径 |
| 图的明细与资源边 | 显式DETAIL_LINE→documentRef投影已实现，保原端点 | 新生成分类、内容入口及来源行定义不足；不得因收明细删商品／仓库边，也不能生新边补漂亮图 |
| scope选边 | Renderer.applyScope:398在无显式关系键时可按共同端点补边 | 与实验显式relationRefs目标不同。新视图只用显式选定关系及真实依赖；旧历史仍按旧profile读，不把技术同端点当场景关系 |
| 并行边／自环 | Renderer.layoutVisibleGraph:383已含lane和自环曲线 | 不再列作完全缺失；仍须用最终数据验证每条边可点击命中其自身关系。不同关系不能只因两端相同折为一边 |
| v6模板及所有页签 | 当前Renderer已有自己的SVG／分类／详情，尚非63页v6等价产物 | 指定v6作为可订正模板，先全景、属性／内容和各类列表独立可读；不另创新布局，不用原始记录清单代替本体目录 |
| 数量和完成性口径 | 395处置、320回答、WITHHELD均可查询 | 逻辑任务、物理启动、原答、原定义、主对象、内容、关系定义、图边出现数分别计；4定义／3类型不是4本体 |
| CLI／Skill | SourceAnalysisCli:156、ConfiguredRuntime:305、Capabilities:28、ArtifactReader.readScopedTaskResult:118；已接通 | 新derivedView和补答菜单尚无完整交接。复用同一CLI／artifact查询，输出当前采用／未采用／缺项和准确下一步输入；不把实验build当生产命令 |
| 模型提示／Schema大小 | 当前资源及Schema严格冻结；不同配置／profile精确读取 | 实验固定槽Schema小于宽BUILD，不能只替Prompt。仅所需面向，闭合Schema与消费者同版，不恢复全局事实数字数组／逐位置台账 |
| 性能 | Codec、重复重开和有限材料核验复用已有正式薄改；高RSS／耗时未完全解决 | E零模型HTML6,956,205B并非输入上下文、RSS或全量速度证据。不得承诺折叠68项会降多少GB或多少小时；保持按真实路径计量 |
| 业务答案验证 | 当前有结构、来源、可审和准入区分 | 程序机械回放要求身份／来源／payload守恒；新LLM答案按业务逻辑等价、有据改进、确认回退、未解决比较，不逐字逐句当真值 |

## 作者、验收及不应迁入的做法

实验链的作者必须随输入迁入：`PROGRAM`是寻址、回取、分组、隔离执行和图投影；`REAL_MODEL_ANSWER`是实际Luna原答（F新7＋D旧16＝23）；`FINITE_SOURCE_REVIEW`是开发Agent逐源码审阅及具名接受／拒绝；`HISTORICAL_VIEW`只作参考。不得把这四种来源汇总成“Luna全识别通过”。

以下不是可复用成功机制：一个巨包同时重建所有主线、名称/共表判同、恰好一个CURRENT、所有关系只写包含、技术保存链冒充业务流程、旧未采用提案冒充current、行号存在即业务有证、全方法引用即全分支已读、Set消重有序路径、删除错误词后冒充模型新答、换任务名清额度、把候选状态升为正式准入、将人工审定操作硬编码为某业务规则。

**实验已证的确定性结果：** 同一E输入、同一完整外部状态、同一已审决定和同一投影规则应推导54组68属性折叠、605属性／146维度、4字段分层、2说明隔离、27主对象／191关系／19内容、23原句／36见证及有序路径守恒。**实验未证的自动能力：** 仅凭源码／原答就自动发现并修正全部语义错误，或任何模型必然给出同样结论。生产设计必须显式接收已经保存的审阅决定，或在未来实际语义阅读中形成新的待审决定；不能隐藏这项输入。

本矩阵不授权实现、修改Prompt／Schema／配置、开启SAME或新业务调用。下一轮若实施，先按冻结实物做正式链路零模型对照，再独立验必要真实阅读；不把实验成功当生产已通过。

## 文档交付核对

本次39项能力对照及详细推导已同步到18份现行／实验导航／Backlog文档。1111份生产、测试、资源、Skill与构建文件摘要保持，生产代码／配置修改0，模型调用0，395／分析重跑0；没有运行生产测试或将历史通过计成本次通过。局部链接与新增推导章节锚点核对通过，独立只读审阅已完成。

独立审阅指出原草案漏写E的精确折叠资格，已补“原答／来源／owner可用＋facet=VERIFIED＋无未知引用”，再作完整guard相容分组；同步未核facet反例。其它未发现必须修改项。核对收据存`.workspace/ontology-experiment-production-design-alignment-20261028/verification.json`；该收据是文档核对，不是新执行或准入产物。实际未解决项继续由原Backlog与本矩阵成熟度列拥有，原生产计划仍未恢复。
