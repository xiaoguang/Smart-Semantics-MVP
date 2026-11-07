# 逐用途本体识别：正式响应与消费者合同

状态：四kind合同、校验、保存及有限正式消费者已接入；后继第二层及显式记录纠正另按准确版本消费。Schema精简、uniqueItems/not形状与B分支等价整理已有直接检查及四kind/R变体实际运输证据，旧失败仍保留。运输、有限语义和全395准入分别判断，不据合法Schema或完整回答称语义全通过。历史147KB、离线48—51KB和各批次计数各归其收据，不作当前系统上限。本页替代旧source-first response-v3/v4/v5活跃职责；字段及版本由主设计§5和补读合同拥有。

当前新scoped R/B已支持逐关系多具体端点；旧唯一CURRENT分支严格按旧合同读取。第二层合同由[业务视图推导](business-view-derivation.md)拥有：新增独立的refinement material／response-v2及refinement-v2提示资源，允许单据／明细分类、可空父引用、独立引用／推进方向、有序字段连接及操作范围条件。已有12项直接检查覆盖Java装配后的真实scripted Provider请求、私有保存、固定槽及typed引用；CLI非零阅读仍选择v1，新的v13／plan-v5仅接零阅读派生，不冒称v2新回答的CLI贯通。这也不表示旧v1原答已升级或新模型语义已通过。无效的明细父引用／关系对象引用只隔离相应结构记录；根JSON或根Schema失败仍保原答并拒绝结构成功。只屏蔽错误meaning、保原formula与状态由另外的已审派生决定承担，不任意改写模型回答。实际H/E正式回放状态见迁移计划，不以旧fixture或内部Schema测试代替。

## 1. 共同规则、证据和身份

### 1.1 模型回答与程序结果分开

当前有限续跑R使用`task.correctionPolicy=REPORT_ONLY`，旧结果只提交有精确目标和证据的问题报告；B使用仅限本kind的`DEFERRED_TO_DIAGNOSTICS`，纠错提案数组为空，五量族、指标、条件和状态职责保留，历史诊断不改；`suggestedAction=REPORT_ONLY`且`replacement=null`，不生成替换／撤回提案。未声明策略的旧输入继续FULL_REVISION，未知策略拒绝；旧Schema严格读取不变。这是为解除已实证的修订合同发送阻断而收敛任务义务，不是无损压缩；完整替换能力不据此验收通过，P10不把报告自动升级替换。准确对照和范围见[阅读补充](nonfatal-reading-continuation.md#当前续跑的修订职责收敛)。

用户已明确：引文、计算和局部引用错误不应停止其他本体识别。[非致命阅读补充](nonfatal-reading-continuation.md)的有限装配、Schema及验证消费者已接通；R/B读取明确登记的真实候选不改变原LOCAL，不提高`validReferenceCatalog`，P06引用隔离和P10准入继续生效。原答与诊断可查看。旧v1唯一CURRENT门继续严格保留；新R/B v2的多主体准备、校验和有限目录消费已过直接检查。R-only真实L前置→R派发→v4发布→fresh Reader、真实容量阻断发布及逐R可用LOCAL前置核验均通过直接检查，原两项Important的有限独审已关闭；B的scoped Runtime、R任务级公开查询及实际四kind执行现已接通并有有限保存／fresh Reader检查；本轮93 LOCAL和302 CATALOG也已真实执行，不能将这些工程事实等同于关系和指标已正确。不能因正式图为空否认已有候选，也不能把候选阅读当语义接受。

模型响应共同包含 taskRef（const）、kind（const）、本kind记录、unknowns、scopeAssessment。scopeAssessment只声明本次阅读范围及缺口，没有“自报COMPLETE即可准入”的含义。extra keys拒绝，所有输入固定键恰一回应；未决必须有原因，不用GENERAL补缺项。

程序结果额外包含 responseSchema、requestFingerprint、rawCapture、schemaValidation、recordDiagnostics、validReferenceCatalog、isolatedRecords、completeness、derivedOntology、semanticReview、admission。这些由消费者产生，不让模型填写PASS或自创源身份。

### 1.2 一份必要证据结构

每个独立断言记录自带 evidence[]；每项为 sourceRef、quote、contextBefore、contextAfter。后三者为所指正文的连续片段和必要消歧；上下文允许空。程序仅统一CRLF/LF进行精确匹配，不改缩进、不省略中间代码、不模糊修复。找不到或多处无法消歧则该证据失败。

程序按实际task＋字段路径生成记录和证据身份，不要求模型重复全局facts、正反引用台账、数字下标或连续编号。响应内需要复用的记录用当前任务给定键或Schema规定的局部路径；不让模型枚举factIndices，避免旧数字数组无限续写通道。相同证据的存储可去重，不合并不同断言。

来源地址由程序source map恢复，模型不能写路径、hash、行号、Proof或运行实例。引用合法只是可核，不说明断言被引文支持。引文支持性和业务含义另验。

### 1.3 引用命名空间

| 地址 | 生成者／范围 | 用途 |
| --- | --- | --- |
| useRef、sourceRef、selectionKey、writeBindingKey | 程序，当前输入 | 阅读与机械证明 |
| EntityRef | 程序，LOCAL task＋entity记录路径 | 后续具体实体引用；同名不同task不自动同型 |
| ComparisonKey | 程序，selection＋candidateUse | R固定比较项 |
| QueryRef、CallRef、TransformRef、BranchRef | 程序，C task＋实际结果路径 | B逐条引用；不把BranchRef当QueryRef |
| MeasureRef、MetricRef及其他RecordRef | 程序，实际结果的task/category/path | 目录连接及修订，不用中文名作键 |
| PriorRef | 程序，原task/category/path与原答摘要 | 原记录核对；不同任务同localId仍不同 |

Schema的允许引用目录只来自实际前置中的有效记录。原答全文和无效项仍可见诊断，不能因全文中有这个编号就进入可选目录。引用类型不能互填。

## 2. LOCAL：独立业务用途与具体实体

### 2.1 输入与输出

输入一个真实用途，完整相关页面／事件／请求／后端原文、类型参数、来源选择位置和原连接状态。无历史目标实体。响应 ontology 含十类数组：entities、identities、properties、relations、actions、rules、processes、dimensions、measures、metrics；另有 sourceObservations、categoryDisposition、unknowns。

每类categoryDisposition固定回应 PROVIDED／NOT_FOUND／UNRESOLVED，说明原因；空不是“代码中不存在”。业务实体记录：

| 字段 | 解释 |
| --- | --- |
| businessName、meaning、responsibility | 是什么、处理什么业务；不是仅“某页面对应一张表” |
| role | CURRENT／DETAIL／PARTICIPANT／GENERAL；CURRENT须具体业务含义，不能以通用技术记录替代 |
| modelingKind | BUSINESS_ENTITY／SUBTYPE／BUSINESS_ROLE／GENERAL_SUPPORT；业务角色需独立依据，位置角色不是新实体 |
| discriminator | 原文类型值、页面条件、实际职责及适用范围；不凭状态变化拆实体 |
| instanceLocator | 内部ID／业务编号／组合条件及已知范围；唯一性未知允许 |
| behavior、evidence、limitations | 实例如何被查询、引用、处理；连续原文及边界 |

sourceObservations按本用途输入selectionKey恰一回应：选择的业务类型线索、真实查询参数／条件、回填字段及作用位置、UNKNOWN理由。SOURCE观察不自动新造“某对象来源”实体。

业务可以有多个主体；每条关系/属性/规则/量须有明确归属。当前第一层旧装配在主实体0个或多个时仍保留全部原结果和诊断、阻断要求唯一CURRENT的后续任务；该唯一限制仅保留于旧v1严格分派；新R/B v2已接逐关系多主体端点，不能继续把旧门解释为新合同尚未实现，也不能选名最像的实体。第二层已有逐记录/固定关系的有限路径，详见§15。GENERAL可以作为父类或辅助，但不能成为具体主交接端点。外部引用者看到具体业务名称还须看到其含义和用途，不把仅命名成功当完整识别成功。

### 2.2 冻结实体与后续权限

L实体经结构／原文基础检查后生成冻结EntityRef和完整定义目录。R/B只能确认、否定或提出correctionRequest；不得覆盖定义、改名、改成父类或换一个实体。明确需要新实体／改主定义时，形成带证据的修改请求，交新冻结计划处理，不自动补问。

同一业务类型可在不同任务同时是CURRENT、SOURCE。角色不影响类型身份；显式同型对应可连接两份定义，但不同状态、共表、共代码都不自动触发合并。

## 3. REFERENCE：先比对来源，再解释引用和交接

### 3.1 固定比较双方

输入fixedComparisons[comparisonKey]包含：selectedSource（本来源位置的原文、实参和条件）、candidateCurrent（另一LOCAL完整具体实体）、currentContext（本用途具体实体，仅作上下文）。

模型 comparison 只答 matchesSelectedSource＝YES／NO／UNRESOLVED、reason、evidence、limitations。**比较的是“选择位置所指类型”与“候选具体类型”，不是比较来源实体与当前实体是否相同。**双方身份由输入键拥有，模型不回声填两端ID。

NO或UNRESOLVED隔离依赖该匹配的关系及量，原观察保留。YES仍需原文语义审阅；枚举YES本身不证明同型。

### 3.2 引用、推进与保存分段

每个comparisonKey拥有一个reference、一个handoff、currentDetails、sourceEffects、correctionRequests。关系由reference／handoff专块生成，不另设可自由追加的relations数组。禁止自由追加另一个主交接。

| 输出块 | 主要字段／含义 |
| --- | --- |
| reference | holderSide=CURRENT或SOURCE、fieldPath、targetIdentity、optional、guard、selection、assignment、request、javaBinding、writeBindingKey、state、evidence、gaps |
| handoff | 来源提供什么、本业务怎样利用、业务结果、可选／条件、sourceEvidence；程序由固定SOURCE→CURRENT生成业务推进方向 |
| currentDetails | 固定六键identities／properties／actions／rules／processes／dimensions（身份、属性、动作、规则、局部过程、维度），均必填可空；拥有者始终本任务CURRENT，不允许任意ownerEntityRef |
| sourceEffects | 仅针对SOURCE的明确更新／状态影响，单独槽位；不能把CURRENT动作放进来 |
| correctionRequests | 原task/category/path、问题、证据、建议与受影响范围；不改原答 |

reference箭头由holder→target产生；handoff箭头由SOURCE→CURRENT产生。两者可以相反，不能复用一个direction字段。字段linkId等明细载体与主表业务编号分开，不能互证。

R-v3的私有`issuedEvidenceUnits`在读取保存产物时，必须从重开的任务recipe重新签发，并继续对照准确的冻结物理UTF-16范围。source-map与manifest会经过canonical JSON持久化重开；JSON整数值不携带Java `Integer`／`Long`节点宽度，因此跨这条边界重现登记结构时比较`CanonicalJsonCodec.encodeCanonical`的准确字节，不能用Jackson节点类身份判断漂移。偏移仍保持JSON整数、验证可转换到受支持的范围，并按原值切片；不能改成字符串、浮点数或有损窄化转换来绕过登记核对。canonical相等只证明保存登记重现，不替代后续冻结源码字节验证。

每个保存阶段为 SUPPORTED／UNRESOLVED／NOT_APPLICABLE，附本阶段依据与缺口。选择、赋值、请求、Java绑定、XML写入分别核对；“能选择”不独自证明已保存。

程序从选定writeBindingKey附上完整列／参数／Mapper证明及动态条件；模型不必再抄同一机械证据。模型仍需给页面至请求、当前字段至Java对象的语义及条件依据，不能因XML存在就默认整链通过。技术HTTP候选状态与静态保存机制状态另存，运行实例未知不阻断类型关系。

CURRENT归属通过输入上下文确定；后台规则无需重复引用前端。规则仍须独立的后端实现证据及适用类型／路径条件，不能把公共方法全部规则复制为本业务规则。

一般技术包对调查无SOURCE_SELECTION时，采用同一REFERENCE类别下的GENERAL_LINK变体：固定两个已识别用途，显式报告SUPPORTED／NO_LINK／UNRESOLVED及机制，不允许填写selection回填链。该变体是全量扩展的待验证设计，不继承两个采购来源实验通过。

## 4. COMPUTATION：拆开查询、调用、变换与路径

输入不预置哪个是“采购原量”。按实际候选键分别回应queryResults、methodResults；methodResults内部的calls、transforms、branches分别独立定位。

### 4.1 记录字段

| 记录 | 必填重要信息 |
| --- | --- |
| QueryResult | queryKey、原表达式、聚合／distinct、来源及join、过滤条件及可选guard、groupBy粒度、字段单位未知、null／后处理、动态分支、evidence、gaps |
| CallResult | 所属methodKey、实际调用expression、调用种类DIRECT_MAPPER／INDIRECT_SERVICE／UNRESOLVED、callee候选、实际有序参数与形参对应、返回接收变量、guard、evidence |
| ArgumentResult | 所属CallRef、formal、actualExpression、scope、guard、独立evidence；不编造没出现的参数 |
| TransformResult | 所属methodKey、输入绑定、运算及有序操作数、默认／换算／舍入、结果绑定、后续覆盖、出口、guard、evidence |
| BranchResult | 所属methodKey、condition、true／false／default／empty／early-return、前后关系、效果／返回值、适用阶段、evidence、gaps |
| AlgorithmCoverage | 该方法已观察的分支、未闭合/无效分支、默认／循环／异常／提前退出是否已读；模型自评与程序实际校验分别保存 |

methodKey→queryKey的词法候选仅导航，不等于CallRef已确认。两个独立SQL调用的有效性与同方法另一个else引文分别核对。正确QueryResult可独立引用为SQL定义，不能无调用证据声称某业务执行了它。

### 4.2 逐子记录隔离

    QUERY有效 + 同一CALL有效 + 真实有序参数匹配有效
      + 精确callee→Mapper→statement绑定 → 可审CallPair
    一个BRANCH引文失败 → 仅该BRANCH无效
    其他CALL仍有效；完整算法完整性＝未通过（无独立覆盖依据则NOT_VERIFIED）
    变换失败 → 依赖该变换的量隔离；不影响无依赖的另一SQL

parent method不是原子有效单元。程序不得因一个子项失败从目录删除全部CallPair。与此同时，**保留两条调用不能把完整状态算法判通过**：必要分支清单含失败／缺失项，默认、空集合、零量、缺项、不足、充分、异常等按实际完整方法检查。目录合法pathRef仍可能挂错方法，须检查owner与原证据，不能改用另一方法的path代替。

条件只记录已给源码的局部偏序：SEQUENCE、BRANCH_ALTERNATIVE、ASYNC_SCHEDULES、LOOP_CARRIED、UNKNOWN。可选分支不是汇合后必经前置；异步安排不是完成先后；跨迭代不塞入同次DAG。不新建通用CFG验证器，不用“无环”证明算法正确。

## 5. BUSINESS_BINDING：量、指标和状态回到具体业务

### 5.1 分族后再比较

输出quantityFamilies必须分别说明：

| family | 观察对象与阶段 | 禁止混用 |
| --- | --- | --- |
| UI_CURRENT | 页面当前展示／录入、局部变量／表单字段 | 页面本次输入不冒充累计数据库量 |
| VALIDATION_NEW | 新增路径的比较量／上限／默认 | 不能引用EDIT SQL证明NEW调用 |
| VALIDATION_EDIT | 修改路径，含排除当前记录等过滤 | 不能直接当保存后汇总 |
| POST_SAVE_AGGREGATE | 既有后台聚合及保存后的状态／进度计算 | 不要求等于页面preNumber／finishNumber |
| ANALYSIS_PROPOSAL | 基于可追溯SQL口径定义的分析量／指标 | 不伪装系统已有报表／校验规则，不能绕过未证业务前提 |

每族可空并说明NOT_FOUND／UNRESOLVED。有比较场景时分别给baseline、cumulativeHandled、currentHandling、detailHandled角色；无场景不强造。角色键不代表模型说了就正确。

每个量：businessMeaning、ownerSlot（SOURCE_SELECTION固定场景内为SOURCE或CURRENT；GENERAL_LINK固定场景内为LEFT或RIGHT）、quantityKind、family、role、sourceQueryRef、callRef／callState、sourceBinding、expression、filters、joins、distinct、grain、timeScope、unit、conversions、nullPolicy、default、rounding、postProcessing、valueStages、valueSummary、observationExit、evidence、gaps、nature。LOCAL量以ownerEntityRef归属，不虚构来源场景；未知字段显式未知，不补币种或单位等同。精确叶类型见§10。

quantityKind固定定义：PHYSICAL_QUANTITY＝商品／重量／长度等可度量数量；MONETARY_AMOUNT＝金额；RECORD_COUNT＝记录／事件个数；OTHER＝有明确其他含义；UNKNOWN＝不足判断。COUNT函数不直接决定业务量种，物料数量不填MONETARY_AMOUNT。

### 5.2 可比性与公式

comparison固定本场景baseline和cumulativeHandled，分别核对象范围、来源标识、过滤、粒度、时间、单位换算、量种及阶段。模型给兼容／不兼容／有条件／未决，并逐项说明；程序只核显式结构和依赖，不以非空说明冒充可比。

difference与ratio分别为 EXISTING_IMPLEMENTATION／ANALYSIS_PROPOSAL／NOT_APPLICABLE／INSUFFICIENT_EVIDENCE。只有具备相应角色与可比性时，程序按固定有序模板生成候选：

    差额 = baseline − cumulativeHandled
    办理比例 = cumulativeHandled ÷ baseline

currentHandling不进入以上累计公式；金额与实物量不相减。差额／比例可分别不成立，不能评不适用又另造同两量有效指标。已有公式须独立引用现有计算；通用模板产生的始终是ANALYSIS_PROPOSAL，直到业务语义和口径被接受仍不能改称源码已有。

零分母、空值、负差额、超量、可能超过100%、舍入及不可比单位分别给源码约定／分析建议／未知。不得擅自截为0或100%。分析量不要求页面实际使用同一表达式；但业务来源关系或类型参数未证时，明确前提并隔离依赖它的正式场景指标。

### 5.3 状态、阶段和不同值绑定

stateEffects按固定目标槽位给状态字段、写入阶段、源码常量映射、完整算法引用、条件／默认及结果。不能用比例模板代替状态算法，不能把空集合默认审核当办理完成。

ValueStage包含所绑定变量／对象字段、执行上下文、阶段、适用条件、赋值、后续覆盖、出口和独立证据。局部变量与表单值分别绑定；表单异步改为0不等于此前局部变量变0。配置值未知不免除识别源码静态if／else。

每个实际业务量给一份valueSummary说明完整或PARTIAL及缺口；不要求全部技术变量和位置作答。源码原文完整不代表所有语义分支已读；完整性还需语义验收。

**当前检查边界。** LOCAL与BUSINESS_BINDING共用阶段和汇总的机械检查，阶段先后按数值序号比较。相同绑定、上下文或guard只用于有限的结构核对。条件路径、控制支配、全部出口及算法完整性仍须单独证明。

## 6. 最终十类与互相连接

| 类别／最终字段 | 必须说明／连接 |
| --- | --- |
| 实体 objectTypes | 业务含义／职责、实例处理、具体范围及依据；来自L冻结定义，GENERAL不替具体端点 |
| 身份 identityCandidates | 属于哪个实体、内部ID／业务编号／查询条件、字段组合及已知唯一范围；查询键不直接当全局唯一 |
| 属性 properties | owner、含义、数据类型、状态／分类／值域、默认和读写条件；字段不是自动实体 |
| 关系 relations | 具体两端、关系种类／方向、承载字段／机制、条件、可选性、基数已知范围 |
| 动作 actions | 对象、业务触发、输入／前提、操作、变化、输出、拒绝和副作用 |
| 规则 rules | 作用对象／动作、完整谓词、成立／不成立处理、默认和适用路径；不丢数字／符号 |
| 过程 processes | 业务目标、具体交接、动作、可选／分支／重复、状态和结果；软件保存步骤不是全业务主线 |
| 维度 dimensions | 观察哪个对象、属性／关系来源、筛选／分组用途、粒度／层级及范围；定位一条记录不自动是维度 |
| 基础量 measures | 含义、业务归属、family／role、来源过滤粒度单位、阶段／默认覆盖及出口 |
| 指标 metrics | 业务问题、有序公式／量角色、同范围口径、时间维度及边界、已有或分析性质 |

每条最终记录保留nature＝SOURCE_IMPLEMENTATION／BUSINESS_INTERPRETATION／ANALYSIS_PROPOSAL，以及task、use、条件、证据和语义准入。程序派生反向索引，不让模型维护同义多表。图文共享这套记录，不补本体事实。

## 7. 校验、修订与消费者

校验按source、JSON/Schema、固定键覆盖、typed引用、连续原文、记录有效范围、显式依赖、算法／场景完整性、语义支持、准入分层；详见[验收合同](acceptance.md)。非法JSON/Schema阻断该响应结构消费；合法响应的局部失败逐记录隔离，记录依赖闭包准确传播，兄弟不受牵连。

业务语义接受绑定准确原答、record及依赖。SOURCE未对应到已有具体实体、明明具体却贴GENERAL或伪ENTITY、关系挂错方向、量的同类合法编号指错语义，均不能因为程序通过而准入。程序不猜改，也不添加模型修复调用。

汇总只做精确重复和经过接受的显式同型／修订。保留原始定义与修订来源；跨对冲突保留，不能用最后写入或文本相似度合并。修订处理所有真实入边，重新校验被影响关系、量、指标与条件。错误记录不能通过移入图或反向映射重新激活。

当前正式 use-first 执行／保存链已接入：prepareUse→executeUses→OntologyResultValidator→publishUses；现代任务按 LOCAL／COMPUTATION／REFERENCE／BUSINESS_BINDING 的准确 schemaVersion 派发，并保存 use outcome／published outcome，ArtifactReader 按该合同读取。旧 ontology-response-v1 消费链仍按旧合同保留，新旧不自动补字段升级。历史 P04 的 15 项直接测试只代表当时所列范围；上述接入不等于端到端业务语义已经验收。DTO、Schema、RequestFactory、Validator、目录、checkpoint／outcome、source-map、AdmissionDecision 与 Renderer 必须保持同一版本基础。

标准 scoped config-v38 将 `ontology-use-validation-v2` 与材料投影共同绑定于程序侧准备身份和指纹。它对 LOCAL 的 measure expression、metric formula 及 COMPUTATION 的 transform expression 检查已有操作符元数，并沿实际类型化操作数传播隔离；原答及无关兄弟保留。旧冻结继续按其原校验规则重算，不能以新策略改写历史报告。机械元数检查不证明业务口径正确；正式保存和独立重开的验证状态见整改计划。

## 8. 发送Schema与存储DTO的固定根字段

这是字段注册依据；Schema按§10生成。当前22项聚焦检查、135项消费者检查最终通过，12组1562有限实例新旧判定一致；真实Provider兼容及业务语义仍须单独验收。禁止额外键，根字段均required；数组可空，按输入固定键的对象不得增删key。程序添加的diagnostics／身份／准入不进入模型响应形状。

| kind／schema | 模型根字段（共同taskRef、kind、unknowns、scopeAssessment外） |
| --- | --- |
| LOCAL／ontology-local-response-v1 | ontology{entities,identities,properties,relations,actions,rules,processes,dimensions,measures,metrics}；sourceObservations{selectionKey→observation}；categoryDisposition{十类键→处置} |
| REFERENCE／ontology-reference-response-v1 | kindVariant（const）；entityChecks{输入EntityRef→CONFIRMED/REJECTED/UNRESOLVED及依据}；typeCorrespondences{definitionPairKey→决定}；SOURCE_SELECTION另有comparisons，GENERAL_LINK另有linkResults（见下文） |
| COMPUTATION／ontology-computation-response-v1 | queryResults{queryKey→queryResult}；methodResults{methodKey→{calls,transforms,branches,algorithmCoverage}} |
| BUSINESS_BINDING／ontology-business-binding-response-v1 | quantityFamilies{UI_CURRENT,VALIDATION_NEW,VALIDATION_EDIT,POST_SAVE_AGGREGATE,ANALYSIS_PROPOSAL}；comparisons；stateEffects；correctionRequests |

REFERENCE中currentDetails固定六数组键identities、properties、actions、rules、processes、dimensions；sourceEffects是针对固定SOURCE的效果数组，记录effectKind、meaning、fieldOrAction、conditions、evidence及limitations，不自由填owner。GENERAL_LINK与SOURCE_SELECTION为以kindVariant区分的封闭变体；实际出站Schema不使用oneOf关键字。SOURCE_SELECTION有comparisons{comparisonKey→{comparison,reference,handoff,currentDetails,sourceEffects,correctionRequests}}，不允许linkResults；GENERAL_LINK有linkResults{pairKey→{linkAssessment,leftDetails,rightDetails,correctionRequests}}，不允许comparisons、reference或handoff。leftDetails／rightDetails均为固定六类数组并分别绑定输入左右owner；linkAssessment只有mechanism、state、conditions、evidence、gaps及可选的显式方向，不伪造SOURCE。两变体的key、EntityRef和允许字段都从实际输入生成。未独立验证前不启用GENERAL_LINK全量。

COMPUTATION的QueryResult每个filter／join／group项、Call每个Argument、每个Transform／Branch是独立校验记录；不要把array内一个失败聚合为父method失效。传输数组顺序保留并用于程序地址生成，不要求模型生成全局数字下标。AlgorithmCoverage保留无效／缺失branch，不因仅发布validBranch列表丢掉完整性缺口。

BUSINESS_BINDING任务键包含referenceTask＋kindVariant＋candidateKey，只处理这一处场景。输入contextKey由kindVariant选择封闭变体：SOURCE_SELECTION使用{referenceTask,kindVariant,comparisonKey}；GENERAL_LINK使用{referenceTask,kindVariant,pairKey}，不得交叉填键。candidateKey是程序内部统一称呼，不让模型再次抄写。每family值为{state,measures[],comparisons[],gaps}，state为PROVIDED／NOT_FOUND／UNRESOLVED；每comparison有baselineRole、cumulativeRole、compatibility、difference、ratio、evidence、gaps。根comparisons仅引用实际family内比较路径，不重复生成定义；stateEffects[]使用实际BranchRef及完整性。没有R来源关系的GENERAL_LINK场景不能编造累计角色，按原文支持或不适用处理。

历史2026-10-19的直接消费者验证覆盖固定leftUseRef／rightUseRef与pairKey恢复LEFT/RIGHT，并验证PAGE_OPERATION的entry、路径及冻结sourceLocators，而不是按对象顺序或名称选端点。当前准确配对仍沿该门；残余UNRESOLVED_USE_PAIR另有有限分支：核对冻结两侧用途集合、入口、类型及完整LOCAL依赖后，可装配GENERAL_LINK的残余R；门槛不符才具名阻断。残余R不自动创建B、不消除用途未配对缺口、不证明父范围完整。历史唯一后端配方仍保留GENERAL_LINK_PAIR_AMBIGUOUS阻断。版本和历史请求原字节保持，实际输入细节见[输入合同§8.2](source-first-input-contract.md#82-reference判别变体及定义对应输入)。

scopeAssessment形状固定为{readUseRefs,unresolvedScope,limitations}，不带验收PASS；unknowns每项为{scopeRef,kind,description,affectedRecords}。各业务记录的性质／条件／证据按本页前述合同，DTO生成时不得用“自由JSON”省去字段类型。跨已生成记录的反向目录由程序建立，模型不能维护另一份根facts、locationReviews或factIndices。

## 9. 完整性、精确调用和同型／修订的闭合补充

### 9.1 子项清单有依据才检查缺失

C的query/method固定键不足以证明方法全部分支已解释。程序为已有JDT／前端／导航事实能确定的物理调用、实参、控制条件／出口，提供expectedChildren{owner,kind,anchorRef,support,state}。这些是技术子项，不要求模型重写逐变量／逐位置台账；对应实际业务计算的子项保留覆盖映射，普通无关位置不成为必答项。

原方法只作为补充正文、索引没有完整子项时，不新建CFG／全语言解析器来补保证。模型可报告额外计算分支，程序定位其连续原文；没有独立全集的coverageBasis＝PARTIAL_INDEX或NO_CHILD_INDEX，coverageVerified必须NOT_VERIFIED。模型宣称完整只是declaredCoverage；程序不得以“模型列出的分支全部合法”得出无遗漏。必要默认／空／零／缺项等是否齐全由对应完整方法的S审阅补证；未审不得完整算法准入。

### 9.2 CallPair等级

CallPair至少绑定CallRef、callerMethod、physicalCallEvidence、有序Arguments及其依据、resolvedCallee、statementRef、mapperBindingEvidence、resolutionLevel。DIRECT_MAPPER须是同一实际调用直接到该Mapper方法，且该方法到statement有EXACT_NAMESPACE_AND_METHOD_ID等已有精确绑定。INDIRECT_SERVICE须保留实际中间调用链，不能跳过它把最外层叫直接Mapper。只有词法方法名／候选边、断链或工具未确认时，resolutionLevel为CANDIDATE／UNRESOLVED，不进入“已确认代码依赖”目录。

来源SQL可独立成为可审计算定义；要声称某方法实际用该SQL、或为某业务执行阶段建立量，仍需相应调用等级与参数支持。B读取这些等级，不把两个分别合法但无配对的method/query拼成确认依赖。未确定路径的分析建议须明示前提，不冒充源码既有业务调用。

### 9.3 同型判断的生产者

R的typeCorrespondences按输入definitionPairs固定键回应，字段为decision（SAME_BUSINESS_TYPE／DIFFERENT_BUSINESS_TYPE／UNRESOLVED）、scope、conditions、reason、evidence、limitations；不能生成新实体或换比较两端。它与matchesSelectedSource分开：来源匹配YES只说明选择对应这个候选，不证明该候选与当前实体相同。

程序仅在相同task/entity地址复用时直接复用同一定义。跨L定义合并需R明确同型决定通过D及相应语义准入；有条件同型保留条件，不无条件传递。无decision或未审时保留两份定义及待核状态，S不凭名称或共享代码造对应。

### 9.4 纠正请求不是已应用修订

R/B的correctionRequest统一为targetPriorRef、problem、suggestedAction（REPORT_ONLY／REPLACE_RECORD／WITHDRAW_RECORD）、replacement（同category完整记录或null）、evidence、affectedScope。目标只能是当前完整前置目录中实际存在记录；替代必须遵守固定实体／owner及本类别合同，不得写任意JSON Patch。实体主定义变化只允许REPORT_ONLY并提出新L范围，R/B不能替换实体。

程序验证请求，计算实际入边，保存RevisionProposal；**不因模型提交就应用**。正式修订须有绑定原答／记录／依据的RevisionDecision（ACCEPT／REJECT／NOT_REVIEWED）。ACCEPT来自已核的语义接受元数据，不是新模型调用或逐请求权限弹窗。REPORT_ONLY没有替代物，不能生成有效新事实。

接受REPLACE_RECORD时，程序从真实replacement生成新RecordRef；每条入边明确REDIRECT到仍满足类别／条件的替代，或QUARANTINE。无法闭合的依赖全部隔离，不猜重定向。WITHDRAW_RECORD同理隔离依赖；旧记录不覆盖。S只消费已接受的显式Correspondence／RevisionDecision，不从correctionRequest自然语言制造替代。当前用户接受设计不等于旧失败原答获得RevisionDecision。

## 10. 封闭响应类型、引用与前置快照

本节补齐前述字段的表示，不增加四种任务、根字段、十类目录、模型调用或业务判断职责。P04早期以15项直接测试核对四kind的Schema、解析及typed前置，并纠正Entity多余自引用owner；当时尚未完成正式接线。当前`prepareUse → executeUses → validate → publishUses`及v8正式CLI已接通，旧15项仍只表示当时合同范围，不反推全业务语义通过。既有测试曾同样写错，旧结果不能替代本次合同核对。没有被本节注册的任意JSON、业务自创ID、全局fact数组或全位置台账。

### 10.1 真实依据与消费者边界

已核`OntologyWireContract/SchemaFactory/Response/RequestFactory/FirstRoundInputs/JobOutcome`及`PriorReferenceCatalog/ReferenceIndex/ResultValidator/ValidationReport`。现有Response会在Schema后访问v1的facts/evidenceSelections；FirstRoundInputs严格关闭旧根；PriorReferenceCatalog收集全部旧ID；ValidationReport以任意ERROR判整份不完整；JobOutcome只认旧schema及SINGLE_ENTRY/ENTRY_PAIR。它们不是下面叶合同的隐式实现。新版本明确分派，旧v1字段、字节、严格读取及公共API保留。

已核保留LOCAL的[实际档案](experiments/frontend-use-role-bound-v3-20261018/manifest.json)和最新五份R/C/B的[实际档案](experiments/dependency-reading-v4-20261018/manifest.json)中的原答及实发Schema。保留的是LOCAL十类及类别处置、R固定实体/分阶段保存、C逐SQL过滤及有序调用实参、B角色比较/条件边界这些机制。旧实验自由owner、整方法隔离、AMOUNT/COUNT歧义及只给局部methodRef的状态引用不移植；原失败和WITHHELD原样保留。以下新叶形状不是对旧原答自动升级，也不宣称已由实答验证。

| 字段组 | 直接目标消费者与用途 |
| --- | --- |
| task/kind、固定键、下述所有叶的封闭类型 | WireContract→SchemaFactory→RequestFactory生成实发Schema；Response严格解析/重开；不由Provider猜形状 |
| RecordRef/RefSlot、所有owner、角色、显式依赖 | ReferenceIndex及PriorReferenceCatalog建立准确typed目录；ResultValidator核task/category/path/owner；只向下一R/B暴露有效项 |
| evidence、sourceRef、FieldPath/ValueBinding/ExecutionContext | ResultValidator做连续原文和上下文定位，已有source-map投影恢复来源；Publisher/Renderer显示原文，不执行表达式 |
| LOCAL定义、来源观察、R详情/引用/交接/同型 | 后续R/B读取完整定义和原答；CatalogConsolidator按接受记录映射十类，不能仅按名称合并 |
| Query/Call/Argument/Transform/Branch、模型coverage | ResultValidator逐子记录检查与传播；B消费可用计算；程序coverage保存未闭合项，不以parent method作原子隔离 |
| 量的所有口径/阶段字段、比较各维度、边界、状态 | B解释及ResultValidator核显式引用、角色、公式操作数与依赖；Consolidator连接量/指标/规则；Renderer完整显示口径和未知 |
| correctionRequest/replacement、affectedScope | Validator建立RevisionProposal；Consolidator只处理已接受RevisionDecision及真实入边；Publisher不应用未接受建议 |
| unknowns、categoryDisposition、scopeAssessment、gaps/limitations | ValidationReport及JobOutcome保存阅读范围/局部失败；目录及Renderer展示缺口；不产生PASS或正式准入 |

以下所有字段都归入上表的直接消费者，不新增中文蕴含检查器、CFG、表达式求值器、源码扫描或自动纠错任务。

### 10.2 类型记法、未知和证据

`Text`为非空字符串；`Text[]`可空。`Quote`为非空原文；仅Evidence上下文允许空字符串。`NonNegativeInteger`为大于等于0的整数。`T[]`保持传输顺序；下列`{a:T,b:U}`恰有这些required字段，禁止extra keys。`A + {…}`表示展开A的全部字段，不是嵌套自由对象。`oneOf`分支都封闭。`KeyMap<K,T>`由实际输入K生成逐键properties/required，空K为`{}`。没有引用目录时不用虚假enum值。

所有KeyMap的JSON属性名都是程序在本任务输入给定的字符串key。`entityChecks`这种逻辑上按EntityRef键控的对象，使用输入明确给定的`entityKey→EntityRef`绑定生成属性名；entityKey只是一处固定槽位，不是另一份实体身份。模型原样回应这些key，不自行把RecordRef对象转字符串或按业务名称造key；其他字段中的EntityRef仍用§10.3的typed对象。Schema生成器/typed前置必须取得该绑定，不能只收到一组实体中文名。

```text
Nature = SOURCE_IMPLEMENTATION | BUSINESS_INTERPRETATION | ANALYSIS_PROPOSAL
Evidence = {sourceRef:输入SourceRef, quote:Quote, contextBefore:string, contextAfter:string}
Condition = {expression:Text, meaning:Text, evidence:Evidence[]}
Assertion = {nature:Nature, conditions:Condition[], evidence:Evidence[], limitations:Text[]}
Value<T> = oneOf
  {state:KNOWN, value:T, reason:null}
  {state:UNKNOWN, value:null, reason:Text}
  {state:NOT_APPLICABLE, value:null, reason:Text}
RefSlot<T> = oneOf
  {state:RESOLVED, ref:T, reason:null}
  {state:UNRESOLVED, ref:null, reason:Text}
  {state:NOT_APPLICABLE, ref:null, reason:Text}
Guard = oneOf
  {state:UNCONDITIONAL, conditions:[], reason:null}
  {state:CONDITIONAL, conditions:Condition[1..], reason:null}
  {state:UNRESOLVED, conditions:Condition[], reason:Text}
ExecutionContext = {sourceRef:输入SourceRef, scopeExpression:Text}
FieldPath = {context:ExecutionContext, expression:Text}
ValueBinding = {context:ExecutionContext, kind:BindingKind, expression:Text}
BindingKind = LOCAL_VARIABLE | PARAMETER | OBJECT_FIELD | FORM_FIELD | QUERY_RESULT | RETURN_VALUE | LITERAL
```

ExecutionContext仅定位给定正文中的方法/函数/SQL作用域；不含路径、行号、运行ID。相同expression在不同context或kind不视为同值。未知绑定用`Value<ValueBinding>`的UNKNOWN分支，不制造UNKNOWN变量。Value表示已知/未知的内容；RefSlot表示真实地址是否已建立，两者不能互换。KNOWN布尔值false、数字0和字符串原文字面量均是已知值，不按空值处理。

SUPPORTED断言必须有至少一项可定位evidence；Condition本身至少一项。未决固定槽位可以空证据，但必须有reason/gaps，不能进入已支持断言或正式业务事实目录；结构合法的未决观察仍可有VALID_FOR_REVIEW地址，供下一任务继续核对。`conditions:[]`只表示没有额外声称条件；只有Guard.UNCONDITIONAL才明确声称无局部guard。连续匹配、消歧及兄弟隔离按§1、§4执行；字段有文字仍不证明语义成立。

### 10.3 typed地址、同答引用和空目录

```text
RecordRef = {taskRef:实际TaskRef, category:RecordCategory, path:CanonicalPointer}
RecordCategory = entities | identities | properties | relations | actions | rules | processes
  | processSteps | dimensions | measures | metrics | sourceObservations
  | reference | handoff | linkAssessment | typeCorrespondences | sourceEffects
  | queryResults | queryFilters | queryJoins | queryGroups | calls | arguments
  | transforms | branches | algorithmCoverage | quantityComparisons
  | valueStages | valueSummaries | stateEffects
```

CanonicalPointer是该原响应内**实际记录**的JSON Pointer；对象key按JSON Pointer转义，数组下标为无前导零的十进制，禁止`-`、相对地址、任意后缀。程序由实际路径生成身份。模型不回声填写每条记录自身RecordRef；仅在需要连接时引用本任务Schema允许的局部路径或实际前置目录。数组路径不是另一份数字事实台账。

| typed名称/category | 唯一允许路径族 |
| --- | --- |
| EntityRef/entities | `/ontology/entities/{i}`，只来自L冻结定义 |
| IdentityRef/PropertyRef/ActionRef/RuleRef/ProcessRef/DimensionRef | 对应`/ontology/{category}/{i}`，或R的`/comparisons/{k}/currentDetails/{category}/{i}`、GENERAL_LINK左右Details对应路径；只限这六类，category与实际字段一致 |
| RelationRef/relations | `/ontology/relations/{i}`；R的Reference/Handoff/LinkAssessment按自身地址连接，不能伪造Details下的relations |
| ProcessStepRef/processSteps | 一个ProcessRef路径下的`/steps/{i}` |
| MeasureRef/measures | `/ontology/measures/{i}`或`/quantityFamilies/{family}/measures/{i}` |
| MetricRef/metrics | `/ontology/metrics/{i}`；B指标由程序派生，不伪造模型路径 |
| SourceObservationRef/sourceObservations | `/sourceObservations/{selectionKey}` |
| ReferenceRef/reference、HandoffRef/handoff | `/comparisons/{comparisonKey}/reference`或`/handoff` |
| LinkRef/linkAssessment | `/linkResults/{pairKey}/linkAssessment` |
| CorrespondenceRef/typeCorrespondences | `/typeCorrespondences/{definitionPairKey}` |
| SourceEffectRef/sourceEffects | `/comparisons/{comparisonKey}/sourceEffects/{i}` |
| QueryRef/queryResults | `/queryResults/{queryKey}` |
| FilterRef/queryFilters、JoinRef/queryJoins、GroupRef/queryGroups | 一个QueryRef路径下的`/filters/{i}`、`/joins/{i}`、`/groupBy/{i}` |
| CallRef/calls、TransformRef/transforms、BranchRef/branches | `/methodResults/{methodKey}/calls/{i}`、`/transforms/{i}`、`/branches/{i}` |
| ArgumentRef/arguments | 一个CallRef路径下的`/arguments/{i}` |
| AlgorithmRef/algorithmCoverage | `/methodResults/{methodKey}/algorithmCoverage`；仅表示该方法的覆盖声明，不等于整算法已接受 |
| ComparisonRef/quantityComparisons | `/quantityFamilies/{family}/comparisons/{i}` |
| ValueStageRef/valueStages、ValueSummaryRef/valueSummaries | 一个MeasureRef路径下的`/valueStages/{i}`或`/valueSummary` |
| StateEffectRef/stateEffects | `/stateEffects/{i}` |

表内模板只解释路径形状；不是允许模型任意填`{i}`或`{k}`。Parser/Validator核存在性、实际类别、task、父owner、相应kind和允许前置。当前响应内引用在解析后由真实数组位置核对，不能靠正则通过；输入固定键仍按精确允许集生成Schema。同一原答路径重复使用直接复用身份；相同路径跨task仍是不同记录。

实体/规则/属性等typed名称是RecordRef的受限类型；不另加自由ref字符串。`ComputationRef = QueryRef | CallRef | TransformRef | BranchRef`，每个字段只取明确子集。`PriorRef`也是RecordRef，但只取完整实际前置目录中已存在的原记录；纠正目标可含无效原记录，正式运算引用仍只能取有效目录。缺前置、无有效目录、NOT_APPLICABLE和未决分别走RefSlot分支，不能把字符串`UNKNOWN`当地址，也不能把未知原记录补成有效记录。

ScopeRef封闭为`{kind:TASK,taskRef}`、`{kind:USE,useRef}`、`{kind:SOURCE,sourceRef}`或`{kind:RECORD,recordRef}`。各ref限当前任务/输入/真实前置。`Unknown={scopeRef:ScopeRef,kind:NOT_PROVIDED|NOT_READ|NOT_UNDERSTOOD|CONFLICTING,description:Text,affectedRecords:RecordRef[]}`；不存在的记录用TASK/USE/SOURCE范围说明，不生成悬空affectedRecords。scopeAssessment恰为`{readUseRefs:输入UseRef[],unresolvedScope:Text[],limitations:Text[]}`，readUseRefs不重复，不含完成/验收字段。

### 10.4 LOCAL十类与固定归属的六类正文

`LocalOwned<T>=Assertion+{ownerEntityRef:EntityRef}+T`。R的currentDetails/leftDetails/rightDetails使用`FixedOwned<T>=Assertion+T`，**删除ownerEntityRef字段**，由所在固定槽位恢复owner；不是让模型选一个合法但错误的实体。Details只允许下列Identity/Property/Action/Rule/Process/Dimension正文，不含自由关系数组。

| 类型 | 精确正文键及类型（另加注明的Assertion/owner） |
| --- | --- |
| Entity | `Assertion+{businessName:Text,meaning:Text,responsibility:Text,role:CURRENT\|DETAIL\|PARTICIPANT\|GENERAL,modelingKind:BUSINESS_ENTITY\|SUBTYPE\|BUSINESS_ROLE\|GENERAL_SUPPORT,parentEntity:RefSlot<EntityRef>,discriminator:Discriminator,instanceLocator:Locator,behavior:Behavior[]}` |
| Discriminator | `{typeValues:LiteralCriterion[],pageConditions:Condition[],scope:Text,reason:Text}`；LiteralCriterion=`{expression:Text,value:Text,evidence:Evidence[]}`，value保存原字面表示，不求值 |
| Locator | `{kind:INTERNAL_ID\|BUSINESS_NUMBER\|COMPOSITE_QUERY\|OTHER\|UNKNOWN,fields:FieldPath[],scope:Text,uniqueness:KNOWN_UNIQUE\|NOT_UNIQUE\|NOT_ESTABLISHED,evidence:Evidence[],limitations:Text[]}`；UNKNOWN允许fields空但limitations非空 |
| Behavior | `{operation:Text,inputs:Text[],conditions:Condition[],result:Text,evidence:Evidence[]}`；说明实例处理，不能只重复实体名 |
| IdentityBody | `{fields:FieldPath[],identityKind:INTERNAL_ID\|BUSINESS_NUMBER\|COMPOSITE_QUERY\|OTHER,scope:Text,uniqueness:KNOWN_UNIQUE\|NOT_UNIQUE\|NOT_ESTABLISHED,generation:Value<Text>,usages:Text[]}`；fields至少一项 |
| PropertyBody | `{businessName:Text,meaning:Text,field:FieldPath,dataType:Value<Text>,propertyKind:IDENTIFIER\|STATE\|CLASSIFICATION\|VALUE\|OTHER,valueDomain:LiteralCriterion[],default:Value<Text>,readConditions:Condition[],writeConditions:Condition[]}` |
| Relation | `Assertion+{businessName:Text,meaning:Text,fromEntityRef:EntityRef,toEntityRef:EntityRef,relationKind:REFERENCE\|CONTAINS\|PARTICIPATES_IN\|GENERALIZATION\|OTHER\|UNKNOWN,carrier:Value<FieldPath>,mechanism:Text,optional:Value<boolean>,cardinality:{from:Multiplicity,to:Multiplicity}}` |
| Multiplicity | `{minimum:Value<NonNegativeInteger>,maximum:Value<Maximum>,scope:Text}`；Maximum为`{kind:FINITE,count:NonNegativeInteger}`或`{kind:UNBOUNDED}`；未知不填many代替证据 |
| ActionBody | `{businessName:Text,triggers:Text[],inputs:Text[],preconditions:Condition[],operation:Text,changes:Text[],outputs:Text[],rejection:Value<Text>,sideEffects:Text[],participantEntityRefs:EntityRef[],ruleRefs:RuleRef[]}` |
| RuleBody | `{businessName:Text,predicate:Condition,onSatisfied:Text[],onNotSatisfied:Text[],defaultHandling:Value<Text>,exceptionHandling:Value<Text>,actionRefs:ActionRef[]}`；保留原谓词及数字，不执行谓词 |
| ProcessBody | `{businessName:Text,purpose:Text,scope:Text,steps:ProcessStep[],handoffRefs:HandoffRef[],transitions:Transition[],entryConditions:Condition[],exitConditions:Condition[],result:Text,gaps:Text[]}` |
| ProcessStep | `{meaning:Text,entityRefs:EntityRef[],actionRefs:ActionRef[],conditions:Condition[],stateChanges:Text[],outcome:Text,evidence:Evidence[]}` |
| Transition | `{from:ProcessStepRef,to:ProcessStepRef,relation:SEQUENCE\|BRANCH_ALTERNATIVE\|ASYNC_SCHEDULES\|LOOP_CARRIED\|UNKNOWN,guard:Guard,iterationBoundary:Value<Text>,evidence:Evidence[],limitations:Text[]}`；端点限本process，LOOP_CARRIED需已知迭代边界，其余不强造边界 |
| DimensionBody | `{businessName:Text,meaning:Text,propertyRefs:PropertyRef[],relationRefs:RelationRef[],sourceExpression:Value<Text>,values:Text[],hierarchies:DimensionLevel[],usage:FILTER\|GROUP\|CLASSIFY\|ANALYSIS_PROPOSAL,grain:Text,scope:Text}`；DimensionLevel=`{meaning:Text,sourceExpression:Text,evidence:Evidence[]}`，按已知层级顺序保存 |
| Measure/Metric | 分别为LocalOwned<MeasureBody>及Assertion+MetricBody，精确字段见§10.7；Metric的量引用本任务实际Measure或明确允许的前置，不写ownerEntityRef替代多操作数量口径 |

LOCAL的identities/properties/actions/rules/processes/dimensions均使用LocalOwned的对应Body；关系两端独立。父类型、participants及维度来源只取实际Entity/Property/RelationRef，不能用GENERAL换端点。R FixedOwned Action的participantEntityRefs只补参与者，不改变固定CURRENT/LEFT/RIGHT动作归属。

`categoryDisposition`每值恰为`{state:PROVIDED|NOT_FOUND|UNRESOLVED,reason:Text}`；PROVIDED需该类非空，NOT_FOUND需空，UNRESOLVED可保留已有局部记录但reason说明未闭合范围。`sourceObservations[selectionKey]`恰为`{state:SUPPORTED|UNRESOLVED,selectedBusinessMeaning:Value<Text>,typeClues:LiteralCriterion[],queryParameters:ParameterObservation[],conditions:Condition[],fillbacks:FillbackObservation[],evidence:Evidence[],gaps:Text[]}`；ParameterObservation=`{formal:Text,actualExpression:Text,guard:Guard,evidence:Evidence[]}`；FillbackObservation=`{selectedField:Value<FieldPath>,targetField:FieldPath,purpose:Text,guard:Guard,evidence:Evidence[]}`。未决必须有gaps，不能凭一个SOURCE观察新造实体。

### 10.5 REFERENCE叶、阶段及同型

| 类型 | 精确字段 |
| --- | --- |
| EntityCheck | `{state:CONFIRMED\|REJECTED\|UNRESOLVED,reason:Text,evidence:Evidence[],limitations:Text[]}`；键拥有EntityRef，不再回填实体ID |
| TypeCorrespondence | `{decision:SAME_BUSINESS_TYPE\|DIFFERENT_BUSINESS_TYPE\|UNRESOLVED,scope:Text,conditions:Condition[],reason:Text,evidence:Evidence[],limitations:Text[]}`；键拥有固定definitionPair |
| Comparison | `{matchesSelectedSource:YES\|NO\|UNRESOLVED,reason:Text,evidence:Evidence[],limitations:Text[]}` |
| Reference | `Assertion+{holderSide:CURRENT\|SOURCE,fieldPath:Value<FieldPath>,targetIdentity:RefSlot<IdentityRef>,optional:Value<boolean>,guard:Guard,selection:ReferenceStage,assignment:ReferenceStage,request:ReferenceStage,javaBinding:ReferenceStage,writeBindingKey:RefSlot<输入WriteBindingKey>,state:SUPPORTED\|UNRESOLVED\|NOT_APPLICABLE,gaps:Text[]}` |
| ReferenceStage | `{state:SUPPORTED\|UNRESOLVED\|NOT_APPLICABLE,meaning:Text,sourceBinding:Value<ValueBinding>,targetBinding:Value<ValueBinding>,guard:Guard,evidence:Evidence[],gaps:Text[]}` |
| Handoff | `Assertion+{state:SUPPORTED\|UNRESOLVED\|NOT_APPLICABLE,sourceContribution:Value<Text>,currentUse:Value<Text>,businessOutcome:Value<Text>,optional:Value<boolean>,guard:Guard,sourceEvidence:Evidence[],gaps:Text[]}` |
| SourceEffect | `Assertion+{effectKind:FIELD_UPDATE\|STATE_UPDATE\|ACTION\|OTHER,meaning:Text,fieldOrAction:EffectTarget,gaps:Text[]}`；EffectTarget为`{kind:FIELD,binding:ValueBinding}`或`{kind:ACTION,description:Text}`，owner固定SOURCE |
| LinkAssessment | `{mechanism:Text,state:SUPPORTED\|NO_LINK\|UNRESOLVED,conditions:Condition[],direction:Value<LEFT_TO_RIGHT\|RIGHT_TO_LEFT\|BIDIRECTIONAL\|UNDIRECTED>,evidence:Evidence[],gaps:Text[]}` |

Reference.targetIdentity的owner必须是holderSide的另一固定端；不要求未知的目标标识强填ref。selection/assignment/request/javaBinding分别只判断该阶段，SUPPORTED需证据及其实际适用条件。XML写阶段不要求模型再抄列/参数：程序从已选writeBindingKey附其原机器证明、适用动态条件及验证状态；整体静态保存成立需页面/请求/Java链与该证明闭合。机器写证明不能消除前面未决，HTTP候选状态、运行实例未知另存程序诊断。handoff的sourceEvidence只支持来源贡献，Assertion.evidence支持本次业务利用/结果，不要求机械复制两遍同一引文。

Handoff.SUPPORTED的sourceContribution/currentUse/businessOutcome均须KNOWN且有对应原文；未决则用Value.UNKNOWN及非空gaps。REFERENCE整体SUPPORTED也不能让单个未决必需保存阶段或未闭合writeBinding进入已确认保存关系。程序保留阶段自身结果，不把整链未闭合等同于每个阶段原文失效。

NO/UNRESOLVED来源匹配使依赖这条匹配的Reference/Handoff/量不进入正式关系目录；原始阶段观察及独立CURRENT Details照存。GENERAL_LINK的direction仅声明该机制方向，不推导SOURCE或主生命周期；NO_LINK时direction为NOT_APPLICABLE，未决方向为UNKNOWN。entityChecks及typeCorrespondences各自固定输入键，来源YES与同型决定互不代替。

### 10.6 COMPUTATION原子叶与覆盖

QueryResult、CallResult、TransformResult、BranchResult保留声明状态，`ComputationState=SUPPORTED|UNRESOLVED|NOT_APPLICABLE`；未决/不适用有非空gaps。Argument及各SQL子项仍独立验证，不用父状态代替其证据结果。queryKey/methodKey、Argument所属Call由父路径给定，不在叶中重复自由填ID。

```text
QueryResult = Assertion + {
  state:ComputationState, expression:Value<Text>, aggregation:Value<Text>,
  distinct:Value<boolean>, sources:QuerySource[], joins:QueryJoin[], filters:QueryFilter[],
  groupBy:QueryGroup[], grain:Value<Text>, unit:Value<Text>, nullPolicy:Value<Text>,
  postProcessing:Value<Text>, dynamicBranches:DynamicSqlBranch[], gaps:Text[]}
QuerySource = {expression:Text, alias:Value<Text>, evidence:Evidence[]}
QueryFilter = {predicate:Text, parameters:Text[], guard:Guard, evidence:Evidence[], gaps:Text[]}
QueryJoin = {joinKind:INNER|LEFT|RIGHT|FULL|CROSS|OTHER|UNKNOWN,
  sourceExpression:Text, predicate:Value<Text>, guard:Guard, evidence:Evidence[], gaps:Text[]}
QueryGroup = {expression:Text, meaning:Value<Text>, guard:Guard, evidence:Evidence[], gaps:Text[]}
DynamicSqlBranch = {condition:Text, effect:Text, guard:Guard, evidence:Evidence[], gaps:Text[]}
CallResult = Assertion + {state:ComputationState, expression:Value<Text>,
  callKind:DIRECT_MAPPER|INDIRECT_SERVICE|UNRESOLVED, calleeCandidates:输入CalleeKey[],
  resolvedCallee:RefSlot<输入CalleeKey>, queryRef:RefSlot<QueryRef>, arguments:ArgumentResult[],
  intermediates:IntermediateCall[], receiver:Value<ValueBinding>, guard:Guard, gaps:Text[]}
ArgumentResult = {formal:Value<Text>, actualExpression:Text,
  scope:ExecutionContext, guard:Guard, evidence:Evidence[], gaps:Text[]}
IntermediateCall = {caller:输入MethodKey, callee:输入CalleeKey,
  expression:Text, arguments:ArgumentResult[], evidence:Evidence[]}
TransformResult = Assertion + {state:ComputationState, inputs:ValueBinding[],
  expression:Formula, defaults:Value<Text>, conversions:Conversion[], rounding:Value<Text>,
  resultBinding:Value<ValueBinding>, overwrittenBy:TransformRef[],
  observationExit:Value<ValueBinding>, guard:Guard, gaps:Text[]}
BranchResult = Assertion + {state:ComputationState, condition:Value<Text>,
  branchKind:TRUE|FALSE|DEFAULT|EMPTY|EARLY_RETURN|EXCEPTION|LOOP_BODY|LOOP_EXIT|OTHER,
  ordering:BranchOrder[], effects:Text[], returnValue:Value<Text>,
  applicableStage:Value<Text>, guard:Guard, gaps:Text[]}
BranchOrder = {other:BranchRef,
  relation:SEQUENCE|BRANCH_ALTERNATIVE|ASYNC_SCHEDULES|LOOP_CARRIED|UNKNOWN,
  guard:Guard, iterationBoundary:Value<Text>, evidence:Evidence[]}
```

QueryFilter/Join/Group、Call、Argument、Transform、Branch均有独立地址及检查结果；QuerySource/DynamicSqlBranch的局部失败也保留精确字段路径，不用其父method作隔离单元。数组位置表示实参顺序，不新添position数字字段。零实参为`arguments:[]`；源码参数未知时formal为UNKNOWN，不能补不存在的参数。模型resolvedCallee仅选择输入候选，不产生工具确认；真实CallPair及resolutionLevel由程序按§9.2生成。INDIRECT_SERVICE需完整中间链及每跳原文/参数，链缺失就不能进入确认目录。

BranchOrder的方向始终是**本Branch→other**：SEQUENCE声明本分支效果先于other；ASYNC_SCHEDULES只声明安排，不声明other完成；BRANCH_ALTERNATIVE不产生共同必经前置。两个端点限本method，LOOP_CARRIED必须保留迭代边界。Transform.overwrittenBy指真实后续覆盖，不是自身前置；引用存在仍需独立原文和guard核对，程序不从无环推正确。

Formula只保存明示计算结构，不执行或补推表达式：

```text
Formula = {operator:IDENTITY|ADD|SUBTRACT|MULTIPLY|DIVIDE|SUM|COUNT|MIN|MAX|ABS|NEGATE|ROUND|CONVERT|COALESCE|OTHER|UNKNOWN,
  operands:Operand[], sourceExpression:Value<Text>, explanation:Text}
Operand = oneOf {kind:MEASURE,ref:MeasureRef} | {kind:QUERY,ref:QueryRef}
  | {kind:CALL,ref:CallRef} | {kind:TRANSFORM,ref:TransformRef}
  | {kind:BINDING,binding:ValueBinding} | {kind:LITERAL,expression:Text}
Conversion = {fromUnit:Value<Text>,toUnit:Value<Text>,expression:Text,guard:Guard,evidence:Evidence[]}
```

operands有序。SUBTRACT/DIVIDE恰二项，IDENTITY/ABS/NEGATE恰一项，ADD/MULTIPLY/SUM/MIN/MAX/COALESCE至少一项；COUNT/ROUND/CONVERT按原表达式保存其实际操作数，不猜补隐含参数。OTHER/UNKNOWN不用于程序模板派生。跨多个运算用实际TransformRef连接，不建立另一门可执行语言。C的MEASURE操作数禁用；L无C前置时QUERY/CALL/TRANSFORM引用禁用；B仅选实际可用计算目录。

模型的AlgorithmCoverage恰为：

```text
{declaredCoverage:COMPLETE|PARTIAL|UNRESOLVED, branchRefs:BranchRef[],
 unresolvedCases:Text[], reading:{defaults:CaseReading,loops:CaseReading,
 exceptions:CaseReading,earlyReturns:CaseReading}, limitations:Text[]}
CaseReading = {state:READ|NOT_PRESENT|UNRESOLVED,reason:Text,evidence:Evidence[]}
```

branchRefs只能指本method真实分支；READ/NOT_PRESENT是模型阅读声明，需要相应原文核对，不是程序验证PASS。它不枚举所有变量/位置；默认、空/零/缺项等实际语义分支通过BranchResult及unresolvedCases记录。坏引文、漏项和未决仍留在原答与覆盖诊断。

程序结果单独保存`{methodKey:输入MethodKey,coverageBasis:COMPLETE_CHILD_INDEX|PARTIAL_INDEX|NO_CHILD_INDEX,expectedChildResults:ExpectedChildResult[],validBranchRefs:BranchRef[],invalidBranchRefs:BranchRef[],missingChildKeys:输入ExpectedChildKey[],coverageVerified:VERIFIED|NOT_VERIFIED,limitations:Text[]}`。ExpectedChildResult恰为`{expectedChildKey:输入ExpectedChildKey,recordRefs:RecordRef[],state:COVERED|MISSING|INVALID|UNRESOLVED,reason:Text}`。COMPLETE_CHILD_INDEX仅来自已保存且确知完整的技术子项，不从模型列表反建。其余basis强制NOT_VERIFIED。VERIFIED只证明该物理子项全集覆盖，**完整算法语义与准入仍需独立S接受**；它及CallPair等级不进入模型响应叶。

程序CallPair恰为`{callRef:CallRef,callerMethod:输入MethodKey,physicalCallEvidence:Evidence[],arguments:ArgumentRef[],intermediates:IntermediateCall[],sourceQueryRef:RefSlot<QueryRef>,resolvedCallee:RefSlot<输入CalleeKey>,statementRef:RefSlot<输入StatementKey>,mapperBindingEvidence:Evidence[],resolutionLevel:CONFIRMED_DIRECT|CONFIRMED_INDIRECT|CANDIDATE|UNRESOLVED,gaps:Text[]}`。arguments按原Call顺序且限其真实有效Argument；intermediates保持真实原链。CONFIRMED两级需Query/Callee/Statement全部RESOLVED、物理调用及精确Mapper证明闭合，DIRECT不得带跳过的中间Service。CANDIDATE/UNRESOLVED可保留导航，不进入已确认依赖目录。该结构是Validator从原记录和已有机器绑定产生的结果，不要求模型复写Mapper证明。

当前自动派生的实现边界：Validator只派生DIRECT_MAPPER的候选CallPair，resolutionLevel为CANDIDATE，statementRef仍为UNRESOLVED；algorithmCoverage自动结果为NOT_VERIFIED。上述CONFIRMED等级及完整算法证明仍是目标，不能用已给完整源码、合法CallRef或Mapper候选冒充已经达成。

### 10.7 BUSINESS_BINDING量、角色、比较和状态

`Family=UI_CURRENT|VALIDATION_NEW|VALIDATION_EDIT|POST_SAVE_AGGREGATE|ANALYSIS_PROPOSAL`，固定顺序即此顺序。`QuantityRole=baseline|cumulativeHandled|currentHandling|detailHandled|OTHER`，未知role走Value.UNKNOWN。ownerSlot由B输入变体生成封闭enum：SOURCE_SELECTION只许SOURCE/CURRENT；GENERAL_LINK只许LEFT/RIGHT。LEFT/RIGHT按fixedLinkPair定义恢复已有EntityRef，不转换成SOURCE。L量不含ownerSlot，使用LocalOwned；它未知family时用Value.UNKNOWN，不能为凑族而丢掉有依据的局部量。

```text
MeasureBody = {businessMeaning:Text,
 quantityKind:PHYSICAL_QUANTITY|MONETARY_AMOUNT|RECORD_COUNT|OTHER|UNKNOWN,
 family:Value<Family>,role:Value<QuantityRole>,sourceQueryRef:RefSlot<QueryRef>,
 callRef:RefSlot<CallRef>,callState:CONFIRMED_DIRECT|CONFIRMED_INDIRECT|CANDIDATE|UNRESOLVED|NOT_APPLICABLE,
 sourceBinding:Value<ValueBinding>,expression:Formula,filters:QueryFilter[],joins:QueryJoin[],
 distinct:Value<boolean>,grain:Value<Text>,timeScope:Value<Text>,unit:Value<Text>,
 conversions:Conversion[],nullPolicy:Value<Text>,default:Value<Text>,rounding:Value<Text>,
 postProcessing:Value<Text>,valueStages:ValueStage[],valueSummary:ValueSummary,
 observationExit:Value<ValueBinding>,gaps:Text[]}
BMeasure = Assertion + {ownerSlot:固定变体OwnerSlot} + MeasureBody
ValueStage = {binding:ValueBinding,executionContext:ExecutionContext,
 stage:INITIALIZE|READ|INPUT|ASSIGN|DEFAULT|CONVERT|ROUND|ACCUMULATE|OVERRIDE|RETURN|OBSERVE|UNKNOWN,
 guard:Guard,assignment:Formula,overwrittenBy:ValueStageRef[],
 observationExit:Value<ValueBinding>,evidence:Evidence[],gaps:Text[]}
ValueSummary = {state:COMPLETE|PARTIAL|UNRESOLVED,stageRefs:ValueStageRef[],
 summary:Text,gaps:Text[],runtimeUnknowns:Text[]}
```

每个B族内measure.family必须为KNOWN且value等于所在族；每份valueSummary属于其嵌套量，stageRefs只指该量真实valueStages，不另造量ID。至少一个必要阶段未解释/无效时summary不能COMPLETE，程序仍另存判定；模型COMPLETE不是语义准入。ValueStage.executionContext应与binding实际上下文一致，overwrittenBy限同一真实绑定；跨表单/局部变量的值流要有独立赋值依据，不按同expression自动合并。分析量可callState=NOT_APPLICABLE并引用SQL定义，明确其未证执行前提；已有调用的量需相应有效CallPair及参数，不用RESOLVED CallRef自证。

```text
FamilyResult = {state:PROVIDED|NOT_FOUND|UNRESOLVED,measures:BMeasure[],
 comparisons:QuantityComparison[],gaps:Text[]}
QuantityComparison = {baselineRole:RefSlot<MeasureRef>,cumulativeRole:RefSlot<MeasureRef>,
 compatibility:Compatibility,difference:MetricDecision,ratio:MetricDecision,
 evidence:Evidence[],gaps:Text[]}
Compatibility = {state:COMPATIBLE|INCOMPATIBLE|CONDITIONAL|UNRESOLVED,
 objectScope:CompatibilityAspect,sourceIdentity:CompatibilityAspect,filters:CompatibilityAspect,
 grain:CompatibilityAspect,timeScope:CompatibilityAspect,unit:CompatibilityAspect,
 quantityKind:CompatibilityAspect,valueStage:CompatibilityAspect,
 conditions:Condition[],evidence:Evidence[],gaps:Text[]}
CompatibilityAspect = {state:SAME|DIFFERENT|CONDITIONAL|UNKNOWN,reason:Text,evidence:Evidence[]}
MetricDecision = {state:EXISTING_IMPLEMENTATION|ANALYSIS_PROPOSAL|NOT_APPLICABLE|INSUFFICIENT_EVIDENCE,
 reason:Text,existingFormulaRef:RefSlot<QueryRef|TransformRef|MetricRef>,conditions:Condition[],
 boundaries:Boundaries,evidence:Evidence[],gaps:Text[]}
Boundaries = {zeroDenominator:BoundaryRule,nullValue:BoundaryRule,
 negativeDifference:BoundaryRule,excessOverBaseline:BoundaryRule,
 rounding:BoundaryRule,incomparableUnits:BoundaryRule}
BoundaryRule = oneOf
 {state:SOURCE_CONVENTION,handling:Text,reason:null,evidence:Evidence[1..]}
 {state:ANALYSIS_PROPOSAL,handling:Text,reason:null,evidence:Evidence[]}
 {state:UNKNOWN,handling:null,reason:Text,evidence:Evidence[]}
 {state:NOT_APPLICABLE,handling:null,reason:Text,evidence:Evidence[]}
```

PROVIDED需measures非空；NOT_FOUND两数组空且gaps非空；UNRESOLVED可有局部量并说明未闭合。无比较场景时comparisons为空，不强造四角色。比较两ref都属于本family实际量，role分别为已知baseline/cumulativeHandled，其他三类角色不能冒充；同族有多个不同粒度量时按每个比较显式选择，不靠名称找一个。

根comparisons是ComparisonRef数组，恰一次引用五族内已有比较，保持Family固定顺序及各数组顺序；不重复完整定义、不跨family拼角色。缺角色用UNRESOLVED RefSlot并令相应指标为INSUFFICIENT_EVIDENCE或有依据的NOT_APPLICABLE。KNOWN不同量种阻断差额/比例的有效候选；UNKNOWN口径不由非空说明补成可比。CONDITIONAL需显式条件及其范围；正式指标的前提依赖继续隔离。

EXISTING_IMPLEMENTATION的existingFormulaRef必须RESOLVED到真实有效实现/已有指标；其有序操作数与本比较角色相符。ANALYSIS_PROPOSAL的该ref为NOT_APPLICABLE，由程序分别产生SUBTRACT(baseline,cumulativeHandled)和DIVIDE(cumulativeHandled,baseline)候选。NOT_APPLICABLE/INSUFFICIENT_EVIDENCE不派生该指标；相同两量不能借另一字段绕过否决。boundaries逐项可不适用/未知，不要求源码有零分母方案，也不把分析边界伪装源实现。

LOCAL可识别的MetricBody恰为`{businessQuestion:Text,definitionState:EXISTING_IMPLEMENTATION|ANALYSIS_PROPOSAL|INSUFFICIENT_EVIDENCE,formula:Formula,dimensionRefs:DimensionRef[],scope:Text,timeScope:Value<Text>,grain:Value<Text>,unit:Value<Text>,boundaries:Boundaries,gaps:Text[]}`。量依赖从formula的实际MEASURE操作数恢复，不要求模型再抄一份measureRefs。只有源码实际支持才给EXISTING_IMPLEMENTATION；不足记录可查看，不能当有效指标。

```text
StateEffect = Assertion + {ownerSlot:固定变体OwnerSlot,field:ValueBinding,
 writeStage:Value<Text>,algorithmRef:RefSlot<AlgorithmRef>,branchRefs:BranchRef[],
 scope:FULL_ALGORITHM|PARTIAL_RULE|UNRESOLVED,default:Value<Text>,
 outcomes:StateOutcome[],gaps:Text[]}
StateOutcome = {sourceConstant:Value<Text>,businessMeaning:Value<Text>,
 branchRefs:BranchRef[],evidence:Evidence[]}
```

状态owner/field固定核对到实际端点；branchRefs须属于algorithmRef同一method的实际分支，不能用另一合法方法的path。FULL_ALGORITHM还依赖完整性与对应语义接受，未满足时程序不准入完整算法，原声明保存。PARTIAL_RULE可保留独立分支但不推完整状态机；无算法可核时scope为UNRESOLVED，algorithmRef不可伪造。常量含义未知用Value.UNKNOWN，不能用比例或空集合默认代替业务完成。

### 10.8 封闭纠正union及归属保持

CorrectionRequest按真实targetPriorRef及action生成封闭oneOf；共同字段为`{targetPriorRef:PriorRef,problem:Text,suggestedAction, replacement,evidence:Evidence[],affectedScope:ScopeRef[]}`，evidence至少一项。

| action | replacement唯一合法类型及后果 |
| --- | --- |
| REPORT_ONLY | `null`；保存问题，不生成替代RecordRef |
| WITHDRAW_RECORD | `null`；只生成撤回提案，未接受不隔离原事实 |
| REPLACE_RECORD | target category对应的**完整同类DTO**，不得附任意patch字段；实际接受后生成新记录及显式入边处理 |

封闭replacement union按§10.3全部可替换RecordCategory逐项绑定本节DTO：六类Details→其原LocalOwned或FixedOwned正文、relations→Relation、processSteps→ProcessStep、measures→原L/B Measure、metrics→LOCAL Metric、sourceObservations→SourceObservation、reference/handoff/linkAssessment/typeCorrespondences/sourceEffects→对应R叶、queryResults/queryFilters/queryJoins/queryGroups/calls/arguments/transforms/branches/algorithmCoverage→对应C叶、quantityComparisons/valueStages/valueSummaries/stateEffects→对应B叶。entities全部只许REPORT_ONLY，不生成REPLACE/WITHDRAW分支。生成器对不在实际前置中的类别/记录不生成分支，不接受任意JsonNode。

每个分支targetPriorRef是准确原task/category/path的const；replacement不再提供自由category或owner。父键/query/method/call/族/场景、FixedOwned的隐含owner及L/B显式owner必须与目标上下文相同；ValueStage绑定变化也不得借纠正移到别的量。实体定义、父类及主类型调整均REPORT_ONLY并说明新L范围，不能用其他类别替换掩盖改实体。REPLACE所带新内部引用仍按实际当前前置/局部记录校验，原入边不自动搬到它。

RevisionProposal、RevisionDecision、REDIRECT/QUARANTINE及来源由程序保存，不出现在模型替代记录里。接受REPLACE/WITHDRAW后的依赖闭合沿§9.4；不同任务中同路径不当同目标，未审纠正不能通过图、反向索引或最后写入规则重新激活。


### 10.9 Schema生成、响应读取与前置接口

四kind共用本ontology包内`OntologyUseKind`枚举，其值恰为LOCAL、REFERENCE、COMPUTATION、BUSINESS_BINDING。新`OntologyUseWireContract`拥有本节封闭字段模型；现有`OntologySchemaFactory`增加`forUseTask(kind, taskRef, input)`，由本任务实际input生成Schema。这里的input是本输入合同的模型材料与专属字段，不是private prepared packet；生成器只读取实际sourceUnits/use及固定候选、查询、方法、实体键和真实前置目录，不从历史模型答案补键。

`OntologyUseResponse.parse(rawBytes, schema)`和`reopen(canonicalBytes, schema)`沿用CanonicalJsonCodec与现有JSON Schema库，返回不可变新响应。`kind()`、`toJson()`及`canonicalJson()`均以实际已校验回答为准，JSON/bytes防御复制。四schema的准确$id及kind必须对应；未知schema、旧v1/new-kind混形、重复JSON键、额外字段、遗漏固定键在此拒绝。旧OntologyResponse及旧SchemaFactory入口保持严格旧合同，不能为了兼容新响应而删掉其v1校验。

`OntologyUseResponse`另提供`taskRef()`和`schemaVersion()`（后者来自已核schema身份，不新增模型根字段）。`OntologyRecordRef(taskRef,category,path)`是本包值类型并提供`toJson()`。`OntologyUsePrerequisites.of(List<Snapshot>)`与`none()`构造；Snapshot恰为`taskRef/kind/response/diagnostics/validReferences`，diagnostics为完整ObjectNode，validReferences为真实OntologyRecordRef列表；`snapshots()`和`toJson()`保留完整前置及诊断。重复任务或目录中不存在／错类别原记录拒绝。

Schema绑定的有限目录明确为：`sourceUnits[].unitRef`、`uses[].useRef`、LOCAL的`selectionInventory[].selectionKey`；R的`entityCatalog{entityKey→RecordRef}`、`definitionPairs{key→pair}`以及SOURCE_SELECTION的`fixedComparisons{key→comparison}`或GENERAL_LINK的`fixedLinkPairs{key→pair}`；C的`queryCandidates{key→candidate}`、`methodCandidates{key→candidate}`及`calleeCandidates{key→candidate}`。机器写键来自`writeBindings[].bindingKey`；跨任务可用记录来自`validReferenceCatalog[]`的真实RecordRef。B的`contextKey`按§8严格变体。目录不存在不造虚假enum；固定键在本任务Schema中逐项required。材料准备的useKey在请求uses中明确映射为useRef，不另造身份。

Schema用共享`$defs`复用本节叶类型及允许目录；固定KeyMap按实际key逐项required，不用任意additionalProperties代替。局部RecordRef由task/category/path表示，存在性、父owner和实际类别由新ReferenceIndex校验；Schema不靠任意可匹配正则宣布它已经引用正确。原文连续性、分支先后、具体语义和准入也不归Schema代判。

新`OntologyUsePrerequisites`容纳真实前置taskRef、kind、完整已解析原答、全部诊断及逐记录可审目录。构造时核response实际task/kind与声明一致、任务身份唯一、目录地址确实存在；无效原记录仍在完整原答中，但不进入可用引用目录。它不复用旧FirstRoundInputs.pair，不限制所有任务都有两份前置；各任务是否缺L/R/C由冻结manifest配方核对。构造空前置不伪造LOCAL成功；B必须用真实已保存前置装配。

### 10.10 逐记录证据与依赖校验（设计与当前实现）

现有`OntologyResultValidator`增加`validate(PreparedOntologyUseRequest, ImmutableBytes)`重载，返回独立的`OntologyUseValidationReport`。旧重载和旧报告继续严格处理v1。新报告不能复用旧报告“一个ERROR使整答无可用记录”的处理方式；不另建校验运行框架。

新报告提供`structureValid()`、`contractComplete()`、`issues()`、`validReferences()`、`response()`、`snapshot()`及`toJson()`。`response()`与`snapshot()`返回Optional：坏JSON或Schema没有可消费结构；Schema合法时保留完整`OntologyUseResponse`和原诊断，即使部分记录错误。`snapshot()`只把逐记录通过项放入validReferences，纠正目标仍可从完整原答目录读取。报告的业务语义状态始终为待审或结构无效，程序检查不能自动产生语义接受。

程序报告的`semanticReviewState`取CANDIDATE_UNREVIEWED或STRUCTURE_INVALID；初始`admission.state`为WITHHELD。S是独立的原文语义审阅与准确范围接受，不强制增加用户人工审批步骤；D校验不自动代替S。

`issues()`复用既有`List<OntologyValidationReport.Issue>`的layer/code/targetRef/sourceRefs/expected/actual/severity表示；当前任务的targetRef使用实际记录或字段Pointer，不再发明另一套错误术语。原报告和旧v1状态不改变。

validReferences是VALID_FOR_REVIEW地址目录，**不是已确认业务事实目录**。声明UNRESOLVED或CANDIDATE，但结构、已提供证据、归属和引用合法且必需gaps齐全的观察／调用可以保留，供R/B核对。否则首轮未决会因为没有可引用地址而永久阻断后续。R的来源匹配、引用和交接仍需自己的依据；C只有另行闭合的CONFIRMED CallPair才能支撑已确认代码依赖；正式业务事实仍经单独语义准入。报告不得在diagnostics中再次嵌入完整原答／源码／前置，避免Snapshot已经各保存一次后重复入模。

检查使用实际请求的input与private source-map：sourceRef须属于本任务；引文须在对应body中唯一连续匹配，或由给定前后文消歧；投影正文匹配还须完整落在一个保留原文段内。跨删除区间拼出的真字符串也拒绝。引用存在性从四kind正式记录目录和实际前置恢复，不从JSON Pointer正则推断。证据错误首先归到拥有该字段的最小正式记录；Argument、Branch、Transform各自有身份，不能向整个MethodResult反向扩大错误。

程序从正式运算引用字段登记实际依赖边，沿“依赖者→被依赖记录”检查；失效只沿真实入边传播，引用者失效不会反向撤销正确来源。不得把递归遇见的所有RecordRef一律当运算依赖：correctionRequest.targetPriorRef本来就允许指向无效旧记录，它只是纠正目标，不能因此让问题报告失效，也不能把旧记录恢复为有效。固定owner、场景和SOURCE比较槽由请求恢复，不接受模型重选。Reference整体链未闭合时各阶段原始观察保留；一条状态Branch失败时独立正确Call仍可供后续读取。

报告`toJson()`中`algorithmCoverage`数组保存§10.6程序AlgorithmCoverage，`callPairs`数组保存§10.6程序CallPair，`isolatedRecords`保存当前无效正式地址；它们不复制原答，不自动赋予语义接受。

算法完整性另存：保留模型declaredCoverage、程序coverageBasis及coverageVerified。没有程序已有完整分支清单时，coverageVerified必须NOT_VERIFIED；不会因为模型所列分支全合法而升级。机器XML证明只检查已登记的精确statement、操作、列、参数和动态条件；WHERE、UPDATE或明细写入不能替主表INSERT证明。证据齐全仍不等于字段业务含义已接受。P07在这个报告上补量、公式及阶段检查；P08消费snapshot，P09保存完整报告，P10仅按单独语义准入展示正式业务事实。

当前实现事实（2026-10-18；P06 16项、P07 12项及旧合同30项已定向验证；业务S另验）：`validate(PreparedOntologyUseRequest, ImmutableBytes)`和独立报告已实现。对COMPUTATION的正式`CallResult`，`state`或`callKind`为`UNRESOLVED`时必须保留至少一个非空`gaps`项；缺口缺失只隔离该Call地址并沿已有实际依赖边传播，不撤销独立Query或Call，也不产生语义准入。带合规缺口的未决Call仍是`VALID_FOR_REVIEW`候选，报告仍保持`CANDIDATE_UNREVIEWED/WITHHELD`。

### 10.11 量、公式与值阶段校验（设计与当前实现）

P07沿用§10.10重载和逐记录报告，不增加模型响应字段。程序检查显式family、role、typed引用、量种、公式元数、值绑定和实际依赖；不能从中文名称判断量义，也不重建数据流或CFG。合法但业务量选错的回答仍须S审阅，不能借结构通过准入。

B的每份量family须等于所在族；比较的两条有效量属于同族，已知role分别为baseline和cumulativeHandled。根comparisons与五族内实际比较地址的有序全集一致。currentHandling、detailHandled或跨族引用不能顶替累计角色。已知量种不同、兼容性明确不成立、未知关键口径没有对应前提时不产生有效差额／比例候选；CONDITIONAL必须保留明确条件。相同源码和非空说明均不能把未证口径升级为相同。

报告`toJson().derivedOntology.metrics`保存程序模板产生的候选，每项包含`comparisonRef`、`family`、实际参与量所归属的`ownerRefs`、`nature:ANALYSIS_PROPOSAL`、`operator:SUBTRACT|DIVIDE`、有序`measureRefs`、原比较的`boundaries`及`semanticReviewState:CANDIDATE_UNREVIEWED`。SUBTRACT顺序为baseline、cumulativeHandled；DIVIDE顺序为cumulativeHandled、baseline。仅对应MetricDecision=ANALYSIS_PROPOSAL且前提闭合时产生；NOT_APPLICABLE／INSUFFICIENT_EVIDENCE分别不派生对应项。模板不命名新业务、不夹取零值或100%、不把候选升级成源码报表。EXISTING_IMPLEMENTATION只核实际有效公式引用、元数及能明确核对的有序操作数，不由程序另造实现。

已确认调用量须依赖实际CONFIRMED CallPair，合法CallRef不自证执行；分析量可引用独立SQL定义并声明未证执行前提。valueSummary只引用本量的实际阶段；executionContext与binding.context一致，overwrittenBy须指同一绑定和作用范围，局部变量与表单字段不能按同表达式合并。完整声明依赖失效或缺失阶段时不能计为完整；默认、赋值和后续覆盖仍保留原始各阶段。

Validator从地址末段提取数值序号，在同量、同绑定和同上下文内检查覆盖先后。现有直接用例分别覆盖2指向10和10反指2。位置先后只说明记录的顺序，源码控制路径另行核验。

StateEffect的branchRefs须属于algorithmRef的同一方法；FULL_ALGORITHM还需独立程序覆盖及S语义接受。没有完整技术子项索引时继续NOT_VERIFIED。保留有效PARTIAL_RULE，不用办理比例模板推导空集合默认完成，不从图无环判断条件路径正确。

当前实现事实（2026-10-18；P06 16项、P07 12项及旧合同30项已定向验证；业务S另验）：程序仅从`contextKey.kindVariant`和固定`entityCatalog.entity-1/entity-2`恢复owner，不按对象迭代顺序或业务名称猜测。SOURCE_SELECTION中SOURCE是`entity-1`、CURRENT是`entity-2`（若同一实体被目录去重而没有`entity-2`，两槽均为`entity-1`）；GENERAL_LINK中LEFT是`entity-1`、RIGHT是`entity-2`（同样允许单一去重地址）。`EXISTING_IMPLEMENTATION`继续核对MEASURE的有序typed refs；对于真实C Transform，只在操作符和二元元数精确相符、两个`BINDING`操作数与有序B Measure的已知`sourceBinding.value`结构相等时通过。未知或不匹配不会派生指标，不建立通用数据流或字符串推测。

### 10.12 Schema精简与Pro Provider兼容

当前验收状态：uniqueItems真实触发已定位并修正。生产生成器／出站门不再允许该关键字，parse／reopen本地拒重复。当前92项直接检查通过，旧／新12组1562实例判定一致，源摘要无漂移；不是全合法语言数学证明。原定位批次L、R两变体和C通过而完整B失败；后继§10.13的65→13等价分组已接正式生成器并取得B真实运输，README另记后续有限业务回答。此前740容量、157项及当时核心8未启动均保留原快照含义，不能追认为全仓或全部语义通过。

本节仍是不改变既有十类、L/R/C/B职责、固定实体及typed引用要求的P04/P05依据。`OntologyUseWireContract`现已在同一有限DSL内完成根可达`$defs`裁剪、相同内联叶与复合子树／目录共享、不可能分支传播、typed常量、有限本地`$ref`无环检查及已知Provider形状静态门；该门拒绝未知关键字、动态引用、嵌套标识和未受支持的引用形状。`OntologyRequestFactory.prepareUse`在任何Provider构造前再次执行该门。根已记录577主类编译；最新静态门、复合共享、旧UseContract及私有诊断共22项通过，12组原／新Schema的1562个正反实例判定相同。该阶段正式消费者135项通过、Pro诊断失败且业务未评估；后续真实运输由§10.13及交付更新。结构等价、当前服务可运输和业务验收始终分别判定。实物与数字来自[Schema核对](schema-size-and-contract-audit-20261019.md)及[Provider定位](provider-schema-diagnosis-20261019.md)，不是新的业务验收结果。

**已定位的uniqueItems触发及修正设计。** 当前Pro路线经三组单变量实测确认：scopeAssessment720B带uniqueItems失败／701B去除成功；极小167B失败／148B去除成功；完整39068B失败／39049B仅去除同一关键字成功。生成器错误地在scopeAssessment.readUseRefs附加uniqueItems:true，出站白名单又将其当作可用。错误max_output_tokens不能解释为这几份输入超窗；服务为何返回这个错误名仍未知，不影响触发项已定位。

修正仅两个既有类：OntologyUseWireContract不再生成或放行uniqueItems；OntologyUseResponse.fromParsed在现有Schema结构验证通过后检查scopeAssessment.readUseRefs元素不重复，parse与canonical reopen共用。数组仍受实际useRefs枚举及字符串类型约束，不以去重改写模型答案，重复则整答拒绝；空数组及不重复合法数组仍可接受。四kind、两R变体、字段和响应v1保持；新Schema字节／资源束／请求指纹按实际变化，不复用旧准备。发送、解析、保存使用同一份兼容Schema，唯一性作为明确的本地响应合同约束，不要求Provider编译器承担。旧Schema严格读取继续有效，不重写旧失败或已存正文。

当前实现事实（2026-10-19）：上述两个生产修改已写入指定既有类；本记录只说明代码状态，验证和真实Provider复测仍以本节既有的根维护事实为准。

直接验证必须先看到生成器仍含关键字、Provider门未拒绝、兼容Schema下重复元素可被解析的RED，再看最小GREEN。非空合法use ID与重复ID必须分别覆盖parse／reopen和四kind／R两变体。真实运输复测使用正式生成的新Schema及中性回答，不能只用手工去关键字片段称生产已修复。不更换模型、缩源码、增加业务轮次或修改max_output_tokens。原157项不自动追认为新修正全部通过；本修正92项直接检查及1562实例有限对照已通过，该批次正式生成器L／R／C通过而B失败；后续B分组修正已获真实运输，不改原失败。

**问题与基线。** 旧11802／15671B的A合同主要是主体观察及骨架，不能直接与当前完整LOCAL比较。更贴近的旧逐用途十类LOCAL为请购12676B、入库13563B、订单14458B；旧C为44115B，不能笼统称所有实验Schema都只有12—16KB。旧实答支持具体实体等有限机制，但完整合同和业务语义没有全部通过。

原基线`OntologyUseWireContract.schemaFor`只选择一种根，随后`installDefinitions`装全部93个定义。LOCAL有32—33个、C有40个不可达定义；其余还有大量相同Value／RefSlot分支与目录内联。原147KB不能解释为十类识别的必需体积；该重复现已按本节清理。

| 原冻结任务 | 原实发Schema B | 早期仅移除不可达定义B | 早期再共享完全相同结构B |
| --- | ---: | ---: | ---: |
| 请购LOCAL | 146496 | 72924 | 48348 |
| 订单LOCAL | 146961 | 78271 | 51112 |
| 入库LOCAL | 146843 | 78153 | 51026 |
| 共享COMPUTATION | 164548 | 68132 | 43101 |

后两列是离线候选文件实测，不是正式Provider实收或新系统上限。四份候选解引用结构摘要与原版一致；请购一份的原／去不可达／共享三版各12个解析正反例判定相同。这个证据不足以宣布四kind完整迁移、Pro兼容或业务通过。候选仍含原有不兼容写法。

**输入、处理、输出与消费者。**

| 接点 | 输入 | 应做的修改 | 输出／实际消费者 |
| --- | --- | --- | --- |
| 现有WireContract／SchemaFactory | kind、冻结任务键、实际来源与前置目录、已有封闭叶类型 | 已只发根可达定义；在有限DSL中以`$defs/$ref`共享相同内联叶、复合子树和允许目录；按封闭类型构造器传播空目录与不可能分支 | 一份当前任务的最终动态Schema→RequestFactory，不另设模型合同拼装器 |
| RequestFactory／Provider边界 | 最终Schema、实际三段提示、完整材料／前置、现有模型配置 | 已在出站准备前检查已知Provider兼容形状及既有字节／字符门；准确测量并冻结最终Schema | 同一份最终Schema→实际Provider；完整摘要→指纹与原请求保存 |
| Response／Validator | 实际原答与该次准确出站Schema | 同Schema严格解析，继续原文、引用、归属、条件、量族和依赖检查 | 不改变记录地址、前置可用范围或业务准入 |
| outcome／checkpoint／Publisher／Reader | 准确请求、实际Schema、原答、诊断和原版本 | 持久化并按原Schema重开；新旧指纹不混用 | 完整原答及typed前置→R/B、目录和展示 |

**表示压缩的允许范围。** 删除从当前根无法引用的定义；共享字节相同的状态结构、叶类型及允许目录；只在本生成器已支持且能核对引用作用域的形状上处理。动态引用、嵌套标识、未知关键字或无法证明闭包时，保留并明确阻断／延期，不编新通用Schema优化器。不得遍历业务const值并把其中普通JSON误当Schema。

**不可借压缩改变的内容。** 十类类别、固定输入键、来源观察、具体实体归属、typed引用及允许集合、必要证据和UNKNOWN理由、R固定比较、C子项隔离、B五量族、公式有序操作数、修订依赖及失败保存继续保留。字段29变10等属于职责变化，必须另列用途、消费者和语义验收，不能计入“无损压缩”。旧合同简洁不意味着旧错误可还原。

**兼容修正与压缩分开。** 同一Pro通道已明确拒绝`not:{}`；有限生成器现以内部不可能标记传播必需对象／定义／数组项，最终Schema不输出该标记、`not:{}`、空enum或未类型化常量。无法取值的数组只允许空数组（`maxItems:0`及不可达的类型化占位项）；其`minItems>0`父项保持不可能。UNKNOWN／UNRESOLVED、合法空数组／空映射及准确类型范围仍保留。已证明互斥的闭合对象state/kind/category/taskRef分支及已知锚定JSON Pointer路径以`anyOf`表示；不对任意正则或未来Schema作推断。不能简单删掉禁止条件、换成任意string、加虚假枚举值或把无候选假装有候选。

发送前兼容检查只拒绝已知不可接受的形状或界限，不新增推测服务限制；通过静态检查仍不等于真实Provider已接受。具体诊断与重测保存要求由[输入合同§6.1](source-first-input-contract.md#61-max_output_tokens故障定位与容量门)拥有。

**版本与复用。** 纯表示变化且字段／合法响应集合不变时，是否保留响应字段版本按既有版本机制明确裁决；实际Schema摘要、资源束、请求指纹及冻结配置中的对应身份必须随实际字节变化。改变字段、职责或允许集合则显式按新合同处理。旧请求和已保存Schema不重写；不以Schema逻辑等价复用字节不同的旧模型任务。无效旧原答也不因新Schema变小被追认为有效。

**完成门。** 先复现原字节／反例，再最小修改；核所有四kind、R两变体、空／非空目录及实际完整前置。除结构摘要外，加入非空实体、量、嵌套引用和非法跨task／category正反例；同原答的解析、逐记录隔离、有效前置、保存／新进程重开结果保持。最后核正式Provider捕获的完整请求与准确Schema，另以冻结小范围Pro诊断证明兼容。48—51KB是现有四份离线候选的参考，不是通用上限或免验收门槛；业务质量仍走原70项。

## 11. 用途结果保存、重开和私有配置合同（当前工程已验证）

当前实现状态（2026-10-19）：v2保存／重开、v8冻结及精确v6/v8分派、单运行context和Step06/07接线已通过限定工程检查。Schema整改后重验storage 5项、metadata 9项、configured runtime 8项、configured entry 6项及Provider捕获2项均通过；原失败回执保留。先前JSON数值节点比较及CLI错误捕获问题已修正，不再作为当前待办。实际OntologyArtifactReader已接线；新Java进程从正式脚本发布结果重开5份L Schema、checkpoint和catalog，并读取Markdown／HTML成功，见schema-correction-20261019/fresh-store-command.json及fresh-store-fixture-v1/new-jvm-read-report.json。这是脚本工程验证，不含真实业务模型；旧v6实际续跑未重测，不能扩大结论。无literal candidate仅阻断本任务、coverage使用canonical wire等既有修正继续保持。

### 11.1 边界及版本裁决

P08已经实现的`OntologyUseJobOutcome`、`OntologyUseRoundResultSet`是私有执行DTO，分别严格用`ontology-use-outcome-v1`、`ontology-use-round-result-set-v1`。后者**不改名**；`ontology-use-round-result-v1`专指P09 canonical JSONL的单条／集合发布wire，两者不能互读。P08的`preparedSnapshot`含完整请求、Schema和sourceMap；P09只从它提取一次必要的Schema、sourceMap及指纹，不能把`preparedSnapshot`、前置Snapshot或原答再递归塞入公共产物。完整实发请求和原始传输回答仍在现有私有journal，canonical保存真实已解析response、完整程序diagnostics、运行metadata及可追到来源的sourceMap。无原始回答的失败不得制造`response`。

新Step06地址保持`FLOW_INTERPRETATION/12/ontology-single-recognizer`，新Step07地址保持`REPOSITORY_KNOWLEDGE/6/ontology-catalog-publisher`；**两者producer/moduleVersion均为`v2`**。文件名与数量不变，artifactType沿用现有对应文件的八个类型；每个新schema严格如下。JSON standalone仍由`OntologyPublicationSupport.standalonePayload`加`artifactType`、`artifactId`，JSONL每行自己带`schemaVersion`、`artifactType`、`recordKind`，内容按`CanonicalJsonCodec`编码，行末LF，按taskRef排序，收据最后安装。表中同名schema在两个不同artifactType下是同一wire族，不表示文件可互换。

| 步骤 | 文件（严格全集） | artifactType | schemaVersion |
| --- | --- | --- | --- |
| Step06 | `ontology-task-manifest.json` | `FLOW_INTERPRETATION_ONTOLOGY_TASK_MANIFEST` | `ontology-use-task-manifest-v1` |
| Step06 | `ontology-single-results.jsonl` | `FLOW_INTERPRETATION_ONTOLOGY_SINGLE_RESULTS` | `ontology-use-round-result-v1` |
| Step06 | `ontology-single-coverage.json` | `FLOW_INTERPRETATION_ONTOLOGY_COVERAGE` | `ontology-use-coverage-v1` |
| Step07 | `ontology-catalog.json` | `REPOSITORY_KNOWLEDGE_ONTOLOGY_CATALOG` | `ontology-use-catalog-v1` |
| Step07 | `ontology-pair-results.jsonl` | `REPOSITORY_KNOWLEDGE_ONTOLOGY_PAIR_RESULTS` | `ontology-use-round-result-v1` |
| Step07 | `ontology-coverage.json` | `REPOSITORY_KNOWLEDGE_ONTOLOGY_COVERAGE` | `ontology-use-coverage-v1` |
| Step07 | `ontology-source-map.jsonl` | `REPOSITORY_KNOWLEDGE_ONTOLOGY_SOURCE_MAP` | `ontology-use-source-map-v1` |
| Step07 | `ontology-admission.json` | `REPOSITORY_KNOWLEDGE_ONTOLOGY_ADMISSION` | `ontology-use-admission-v1` |

Step06 manifest正文恰为`UseTaskManifest.toJson()`的已校验完整graph，再由standalone envelope加入两字段；不把旧`OntologyTaskManifest`伪装成新图。`manifestSha256`指**无envelope**的canonical `UseTaskManifest.canonicalJson()`。Step06和Step07结果JSONL的HEADER根键恰为`schemaVersion/artifactType/recordKind/context`；`context`恰为`sourceKey/manifestSha256/selectedTaskRefs/outcomeCount/executionComplete`，其中selectedTaskRefs为本文件实际L或R/C/B任务的升序数组。OUTCOME根键恰为`schemaVersion/artifactType/recordKind/outcome/outcomeSha256/sourceMapSha256`。`outcomeSha256`为canonical outcome对象SHA-256；`sourceMapSha256`为canonical sourceMap对象SHA-256，只有未准备的BLOCKED任务可为null。HEADER及OUTCOME的artifactType须与文件描述符相同，结果集必须与所选manifest任务一一对应，不得漏分母、重复或跨kind。

公共`outcome`对象的固定键为`schemaVersion/taskRef/kind/status/structureValid/contractComplete/inputFingerprint/responseFingerprint/outputSchema/response/validation/completeMetadata`；schemaVersion固定`ontology-use-published-outcome-v1`。`kind`恰为L/R/C/B对应的四个`OntologyUseKind`值；`status`使用P08现有封闭枚举。`outputSchema`为实际发送的canonical动态Schema对象，未准备任务为null；可用response时必须非null且由`OntologyUseResponse.reopen(response canonical bytes,outputSchema)`重验准确$id、taskRef、kind、封闭键及动态目录。`response`是真实回答的规范化对象，结构无效时null；`responseFingerprint`按P08定义为该对象canonical bytes的SHA-256，无回答为SHA-256空字节。`validation`完整保留P06/P07的`diagnostics/isolatedRecords/algorithmCoverage/callPairs/derivedOntology/validReferenceCatalog/admission`及状态，不嵌原答、源码或前置；`completeMetadata`为P08真实派发／Provider身份、开始结束与raw捕获状态，不加入凭空的服务端档位。`inputFingerprint`是P08实发请求及前置的完整指纹。发布时逐项比对P08原outcome及其preparedSnapshot；重开时重算行SHA、response SHA、报告结构和引用目录。不得把`contractComplete=false`转写成成功复用。

Step06的OUTCOME另外在**同一行**有唯一`sourceMap`键（真实准备时Object，未准备时null）；上段所列OUTCOME根键因此在Step06增加此一键，并核其SHA。Step07的OUTCOME没有`sourceMap`键；其独立source-map.jsonl的HEADER根键恰为`schemaVersion/artifactType/recordKind/context`，context恰为`sourceKey/manifestSha256/firstCheckpoint/outcomeCount`；各SOURCE_MAP行根键恰为`schemaVersion/artifactType/recordKind/taskRef/sourceMap/sourceMapSha256`，只为本次R/C/B结果各存一行。Step07不复制Step06的L sourceMap；`firstCheckpoint`是准确Step06 publication reference，Reader通过它取L maps。每个有response的任务必须有真实sourceMap，sourceRef须在对应Map内；未准备任务的Map为null且SHA为null。这样三／五文件已足够恢复本次全部来源，且同一份源码和前置原答不会随依赖扇出重复落入envelope。

两个coverage standalone正文（加envelope前）的固定键为`schemaVersion/metadataSchemaVersion/evidencePublication/sourceBasis/controls/sourceKey/manifestSha256/selectedScope/counts/executionComplete/contractComplete/requiredScopeComplete/semanticReviewState/publicationState/unreviewed/firstCheckpoint`。`metadataSchemaVersion`保持`ontology-publication-metadata-v1`；Step06的firstCheckpoint为null，Step07为准确Step06 reference。`selectedScope`恰为`oldTaskRefs/expandedTaskRefs/expandedSelectionSha256`；oldTaskRefs恰为`{singleTaskRefs:[...],pairTaskRefs:[...]}`，都用旧清单ID升序：Step06的pair数组空，Step07的single数组来自已验证firstCheckpoint、pair数组来自本运行公共选择。expandedTaskRefs是**本文件实际结果**的L或R/C/B节点，SHA为该升序数组的canonical摘要；全依赖闭包另存v8私有`useExecution.expandedTaskRefs`。`counts`恰为`plannedInManifest/selected/outcomes/started/completed/reused/blocked/failed`；后六项从本轮真实P08结果计算，outcomes=selected，plannedInManifest按L或非L节点计。`executionComplete`等于结果集计算值，`contractComplete`要求所有选中outcome contractComplete，`requiredScopeComplete`另要求所需完整原入口／pair范围而非仅当前有限子集。`semanticReviewState`、`publicationState`均为`CANDIDATE_UNREVIEWED`，`unreviewed=true`；D通过也不产生S接受。失败或不完整结果可安装`SUCCEEDED_WITH_GAPS`及具名gap，不能写全成功。新Reader对coverage从冻结输入及实际结果重算，不能只看布尔值。

### 回答指纹与传输原文

`responseFingerprint`与`canonicalResponseSha256`标识规范化JSON回答对象的canonical SHA-256，不标识Provider传输字节。仅由canonical对象计算的摘要不得命名或用作raw-transport认证。若外层合同需要证明传输原文，必须从真实捕获工件及其独立重开结果核对完整字节；canonical对象与自身摘要相等只证明对象身份。

### 11.2 Step07最小目录与准入envelope

P09只交给P10**可定位的候选目录**，不抢做业务同型、修订应用或三图。`ontology-catalog.json`正文固定根键为`schemaVersion/sourceKey/manifestSha256/firstCheckpoint/selectedScopeSha256/publicationState/candidateRecords/programMetrics/proposalRefs/isolatedFailures`。`candidateRecords[]`每项固定`ref/responseFingerprint/sourceMapSha256/semanticReviewState/admissionState`：ref为真实`OntologyRecordRef{taskRef,category,path}`，仅来自该outcome的validReferenceCatalog，另两SHA指向其原答和sourceMap；状态固定`CANDIDATE_UNREVIEWED/WITHHELD`。它是地址目录，记录正文只在对应结果JSONL里。`proposalRefs[]`每项恰为`{taskRef,kind,path,applicationState}`，path是该任务真实response中由正式记录目录登记的typeCorrespondences或correctionRequests的完整JSON Pointer；后者实际可嵌在`/comparisons/<key>/correctionRequests/<n>`或`/linkResults/<key>/correctionRequests/<n>`固定槽内，不能只扫描根数组，applicationState固定`PENDING_REVIEW`；**不改写原定义、入边或目录**。P10决定提议冲突、处理和精确适用范围。`isolatedFailures[]`是`{taskRef,ref,diagnosticCodes}`，ref可为null表示整任务失败，不能产生candidateRecords。三数组按地址稳定排序，重复地址拒绝。

`programMetrics[]`只来自P07 `validation.derivedOntology.metrics`，每项固定`programId/source/comparisonRef/family/ownerRefs/nature/operator/measureRefs/boundaries/dependencies/semanticReviewState/admissionState`。`programId`为`program-metric-`加SHA-256：domain `ontology-program-metric-v1`与taskRef、comparisonRef、operator、有序measureRefs、canonical boundaries逐段长度前缀后求SHA；不能使用模型`OntologyRecordRef.path`或数组序号充当程序ID。`source`恰为`{taskRef,responseFingerprint,validationPointer}`，pointer指向原validation内该项；`dependencies`恰为`{comparisonRef,measureRefs,ownerRefs}`并保留原有序数组，重开核其都是真实有效地址及原P07 metric source。nature固定`ANALYSIS_PROPOSAL`，两状态仍是`CANDIDATE_UNREVIEWED/WITHHELD`；不得把程序公式写成源码已有指标。相同程序ID内容不一致是错误。P10可消费这些候选，S审阅和正式指标归属仍由P10负责。

`ontology-admission.json`正文固定根键为`schemaVersion/catalogSha256/scopeSha256/decision`；decision固定`contractVersion/responseSetSha256/state/reviewBasis/admittedRecordRefs/admittedProgramIds`，本次P09状态恰为`ontology-use-catalog-v1`、实际两轮outcome canonical摘要、`WITHHELD`、`UNREVIEWED`、空数组、空数组。catalogSha256是无envelope目录正文摘要；scopeSha256为manifest SHA、expandedSelection SHA、firstCheckpoint reference的长度前缀组合摘要。P10若有实际、独立且准确绑定response和scope的S审阅，才可以按同合同记录非空准入；P09没有自动接受路径。`OntologyArtifactReader`按producer v1/v2分别调用严格的Codec/Admission分支；v2视图只能从准入集合画正式图，未审候选可单列展示，不能把`CANDIDATE_UNREVIEWED`当accepted。HTML/Markdown和三图的内容与准入规则由P10实现，P09不新增生成器。

### 11.3 最小Java接点和重开路径

新增包内不可变`OntologyUseSelection(oldSingleTaskRefs,oldPairTaskRefs,selectedUseTaskRefs)`：三数组升序无重复，selectedUseTaskRefs须等于`UseTaskManifest.expandSelection`中本发布阶段的L或非L投影，完整闭包另见v8。`OntologyCheckpointPublisher.publishUses(AnalysisRunId,ArtifactControls,AnalysisStepPublicationReference,SelectedSourceBasis,UseTaskManifest,OntologyUseRoundResultSet,OntologyUseSelection)`只收L结果，返回ModulePublicationReference；现有`publishSingles(...)`严格v1。`OntologyCheckpointReader.reopenUses(ModulePublicationReference,SelectedSourceBasis)`返回新`OntologyUseCheckpoint(UseTaskManifest,List<OntologyUsePublishedOutcome>,AnalysisStepPublicationReference,SelectedSourceBasis,ModulePublicationReference,ArtifactControls,OntologyUseSelection)`；现有`reopenSingles(...)`只收v1。`OntologyUseCheckpoint`中的publishedOutcomes是紧凑typed DTO，不能假称它就是含preparedSnapshot的P08 DTO。内部`OntologyUsePublishedOutcome.rehydrate(PreparedOntologyUseRequest)`应在精确重准备后核task/kind、inputFingerprint、实际Schema、response、diagnostics、sourceMap及绑定，再供现有`OntologyPairDiscovery.discoverUses(...)`使用；私有preparedSnapshot只在内存重建，绝不发布。无response的结果保持原status和分母。

`OntologyCatalogPublisher.publishUses(OntologyUseCatalogInput)`接受`OntologyUseCatalogInput(OntologyUsePublicationContext,OntologyUseCheckpoint,UseTaskManifest,OntologyUseRoundResultSet,Map<String,ObjectNode>,OntologyUseSelection)`；其中context固定run、controls、evidence、firstCheckpoint、sourceBasis，Map仅为本轮非L任务的真实sourceMap，返回现有`OntologyPublication`。`CanonicalBusinessProcessPublisher.publishUses(OntologyUseCatalogInput)`只转发，不挤进`publish(OntologyDiscoveryResult)`或改公共Agent。输入类型名和方法名不同，避免Java泛型擦除碰撞。新`OntologyCatalogCodec.recordUseJson/decodeUse`与`OntologyArtifactReader`按producer版本派发；旧`OntologyCatalogCodec.recordJson/decode`和`OntologyAdmissionDecision`的v1闭合检查原样保留。新checkpoint Reader和catalog Reader都要核完整文件集合、类型、schema、receipt producer、上游引用、evidence Step05及sourceBasis。catalog publisher实际用`modules.reopen(firstCheckpoint)`与`steps.reopen(evidence)`收集原有upstream artifact references，按SHA排序后安装；不能用未验证字符串凑出处。

`AtomicCanonicalPublicationEngine.requireExpectedPayloadSet`在**原两个地址**仅接受精确v1或v2的相同三／五文件全集，并在此处按moduleVersion核每个descriptor的上表schema；`ontologyArtifactContract`增加八个新`artifactType + schemaVersion`到原地址／文件的闭合映射。两道检查合起来拒绝v1/v2跨配；仅扩`ontologyArtifactContract`会错误地允许v2 producer装v1 schema。现有`tools/repository-run/ontology-artifact-policy-set-v1.json`、旧registry、receipt及读法不修改；新增`ontology-artifact-policy-set-v2.json`保留旧八项并加上表八项同媒体类型／envelope kind／path-free曝光规则的条目，v8的output policy registry引用新摘要，旧registry仍可重开历史v1。不能只改publisher常量：producer、engine、policy、Publisher、Reader和artifact读法要一起接线。

`PersistedOntologyRunExecutor.execute`在重开已保存私有配置后按精确v6/v8走两个内部分支，不猜输出形状。v8由配置根注入一次`OntologyUseExecutionContext(corpus,materials,useManifest,expandedSelection,frontendToolIdentity,providerExecutionIdentity)`；这是包内单运行不可变值，不增公共Agent方法、不在每个R/C/B操作重开同一journal。Step06对当前选中的旧single ID展开完整用途闭包，但只运行其中L并发布v2 checkpoint；Step07用firstCheckpoint冻结的旧single ID加本运行选中的旧pair ID重新展开完整闭包，重开该checkpoint，用同冻结basis/工具重准备L材料并校验compact结果，过滤出闭包所需L结果交`discoverUses`，再运行R/C/B并发布v2 catalog。未选pair不会被一个single选择暗中选入；该single已登记的来源调查仍会进入Step07。`OntologyConfiguredRuntime.executeStep`在Provider构造前核v8配置和源／工具漂移并把已准备context交executor；Provider仍由现有`ModelJobExecutionConfiguration`和pool建立一次。公共`AnalysisRunRequest v7`、`AnalysisRunOutput v11`、`OntologyRunInputs`、五Agent方法、用户config-v5字段和旧old-task选择均不变。P10的十类合并、语义准入与图文消费者另行接在这份typed结果上。

当前P10 reader修正（2026-10-18）：v2 catalog的`firstCheckpoint`是`ontology-publication-metadata-v1`嵌套record，而不是`OntologyRuntimeCodec`的扁平wire。实际fresh reader RED显示通用Jackson无法实例化其sealed `ModulePublicationAddress`。reader现只核固定四字段及嵌套`AnalysisStepModuleAddress`的固定四字段，以具体受注册模块约束的地址和标量包装重建该reference，随后仍交由`OntologyCheckpointReader.reopenUses`作完整first-checkpoint canonical核验；不扩展Jackson默认、多态或旧v1读取。当前P10直接检查22/22通过；新Java进程已重开新Schema的脚本发布结果并读取catalog、Markdown及HTML。它们是工程证据，不构成真实业务语义通过。

<a id="114-私有model-job-execution-config-v8与精确派发"></a>
### 11.4 私有冻结配置与精确派发

新start默认写v8，旧已排队run的v6只能走原路径。`OntologyConfiguredRuntime.reopenFrozen`先按reference SHA核canonical字节，再读取`schemaVersion`：v6须严格原`FROZEN_FIELDS`和原准备／reader；v8须严格保留原九根键（`schemaVersion/normalizedConfig/profile/sourceBasis/upstreamRefs/selectedScope/manifest/outputControls/modelSettings`）再加唯一`useExecution`，任何未知版本、额外／缺失字段、v6内容冒用v8、v2 checkpoint交v6或v1 checkpoint交v8均在Provider前拒绝。不自动升级、回退、重写旧配置或改旧选择ID。start的外层selectedSingleTaskRefs／selectedPairTaskRefs仍存原`OntologyTaskManifest` ID与旧manifestFingerprint；新展开图只在v8私有数据及v2覆盖中出现。

v8的`useExecution`固定根键为`useManifest/useManifestSha256/materialFingerprint/expandedTaskRefs/expandedSelectionSha256/frontendTool/frontendLocators/resourceDigests/executionBinding`。`useManifest`为完整canonical`UseTaskManifest.toJson()`；当前P03每个配方的sourceSet实际含所选完整正文，不能假称只有索引。E116现有35节点图实测12,831,592字节，该程序侧图与单次模型可见输入分开计量；跨配方正文去重仍属容量待办，不能为缩小私有配置改写请求正文或伪造可重开manifest，`useManifestSha256`为其canonical bytes SHA；`materialFingerprint`必须等于该图内同值且重准备P02材料再计算一致。`expandedTaskRefs`为`expandSelection`所得全部L/R/C/B升序闭包，`expandedSelectionSha256`为该数组canonical bytes SHA：SINGLE用当前old single ID和空pair；CATALOG用firstCheckpoint中已核old single ID和当前old pair ID。私有旧`profile`、`sourceBasis`、`upstreamRefs`、`normalizedConfig`、`outputControls`继续保存；v8的`modelSettings`固定`maxConcurrentJobs/provider/launcherRealPath`三键，其中provider沿原v5已校验非secret形状，新分支重开时逐字节核当前重算值。不能把巨大`OntologyUseMaterials.input`、prepared packet或前置原答塞入v8。

`frontendLocators`只有两种精确形状：`{state:"NOT_REQUIRED"}`或`{state:"PRESENT",directory:"<canonical absolute path>",schemaVersion:"ontology-frontend-dependencies-v1",entries:[...],fileSha256:"<sha>",canonicalSha256:"<sha>"}`。环境`SOURCE_ANALYSIS_ONTOLOGY_FRONTEND_DEPENDENCIES`在PRESENT时指向一个目录，该目录只读取固定文件`frontend-dependencies.json`，不遍历任意源目录；文件正文固定`{schemaVersion:"ontology-frontend-dependencies-v1",dependencies:[{ownerEntryId,triggerUnitId,path,sha256,role,required}]}`，无其他键，entries为其规范排序后的实际列表，fileSha256为UTF-8文件原字节SHA，canonicalSha256为规范正文SHA。未提供可选目录且没有显式补充依赖时，locator标NOT_REQUIRED；它不免除已有前端正文的Node投影。ownerEntryId/triggerUnitId必须属于同basis已保存入口／前端单元；path必须是R0相对安全路径；`PreparedVerifiedSourceTextReader`从同一`SourcePreparationReader`及archive重开，`OntologySourceSupport.fullFile(path,sha256)`核每条真实文件字节及effective exclusions。required且不能读者在模型调用前失败，非required缺失保留P02 Gap，不能从checkout扫描。有前端正文却没有显式Node工具时不能靠`NODE_FRONTEND_PROJECTOR_NOT_CONFIGURED`继续正式运行。

`frontendTool`在NOT_REQUIRED时恰为`{state:"NOT_REQUIRED"}`；否则固定`state/declaredNodeExecutable/nodeExecutable/nodeSha256/helperEntry/helperEntrySha256/helperMain/helperMainSha256/packageJsonSha256/packageLockSha256/timeoutMillis/maxStdoutBytes`。Node由`SOURCE_ANALYSIS_FRONTEND_NODE`显式绝对文件路径取得；`declaredNodeExecutable`保存该输入的规范绝对路径，`nodeExecutable`保存其realpath，重开同时核两者对应及文件摘要；`helperEntry`是仓库现有`tools/frontend-syntax-helper/src/main.cjs`，`helperMain`是它实际require的`tools/frontend-syntax-helper/main.cjs`，包和lock来自同目录。所有路径存解析后的realpath，保存实际文件SHA，重开在调用Node前逐项核，原输入路径若重新指向别处也阻断；依赖按现有lock固定且不得联网安装，实际可执行依赖若缺失即具名阻断。projection只读同basis `VerifiedSourceTextSet`，不从当前checkout找业务源码。v8的`resourceDigests`固定六个提示名（`common.zh.txt/local.zh.txt/reference.zh.txt/computation.zh.txt/business-binding.zh.txt/output-contract.zh.txt`，均在`prompts/evidence-ontology/use-first-v1/`）到各自原字节SHA的映射，并含`schemaBundleSha256`（实际`OntologyUseWireContract`/`OntologySchemaFactory`/`OntologyUseResponse`资源束的长度前缀摘要）；每任务发布outcome还保存实际动态outputSchema。`outputControls.promptBundleSha256`从六个按固定顺序的原字节长度前缀组合计算，`schemaBundleSha256`取此新束；`toolchainSha256`从原证据toolchain SHA和上述Node/helper/package/lock身份作长度前缀摘要，NOT_REQUIRED时按明确标记作同法摘要；不沿用旧四资源摘要。

`executionBinding`恰为P08已核五字段`providerBindingKey/quotaScope/runtimeIdentity/launcherSha256/serviceTier`；runtimeIdentity恰为`upstreamProvider/model/reasoningEffort/sandbox`。configured runtime从v5 provider.executable的**实际realpath文件字节**和已声明model/effort/quota生成，serviceTier在当前v5没有可核字段时为JSON null；冻结真实launcher path在私有`modelSettings`的非secret旁字段并核其SHA，不能使用P05占位值。Provider构造后将同一对象交`ModelJobProviderBinding(...,ontologyUseExecutionIdentity)`；P08在STARTED或Provider调用前再与prepared.executionIdentity精确相等检查。返回Provider runtime identity另核；没有实际回执不能写“服务端确认Fast”。不保存凭证或Codex home内容。

### 11.5 有限直接验收

controls按阶段分别绑定：本体输出使用实际六提示、动态Schema束和工具链身份，上游Step05保留自身controls，两者无需相等。核对本体receipt与自身coverage／冻结配置，核对Step05准确publication及其不可变receipt和来源身份；不得拿本体输出controls强求等于Step05。直接夹具必须至少有一例二者不同，防止同值夹具掩盖正式接线失败。

P09测试只用冻结fixture及scripted Provider；模型／客户工具调用为**none**。先写行为RED，再实现。`OntologyT10CanonicalStoreContractTest`覆盖v2三／五文件与producer/policy正反组合、真实response＋diagnostics＋L与R/C/B sourceMap、失败分母、tamper SHA、v1严格仍可读；不测试一个空假目录。`OntologyWorkflowIntegrationTest`覆盖install→关闭store→新`RunStoreHandle`/reader→v2 checkpoint→catalog→`OntologyArtifactReader`，并核不经语义审阅时admission空、指标只为程序候选。`OntologyConfiguredEntryTest`或同边界直接测试覆盖v8 start→新进程对象execute/reopen/artifact、Node/helper/lock/locator/launcher**实际文件SHA漂移在任何Provider STARTED前阻断**、旧v6已保存run仍走v1。v8还核同basis准备材料及manifest/展开SHA，准确已选择旧ID、first checkpoint依赖、六提示和动态Schema身份；不用客户端假填准备JSON通过测试。无新完整套件或真实外部运行。

<a id="116-scoped-首层-v4-发布与重开目标"></a>
### 11.6 逐用途首层发布与重开目标

当前混合阶段的 Executor 分派已实现、尚未编译或验证：先认证真实 LOCAL 前置，在共享 scoped budget 下执行 C／就绪 R，再以实际同次 R 结果及真实依赖快照准备并执行 B，最后将按 native stage 排序的结果及绑定交给现有 Publisher。现有 `publishScopedCatalog` 仍拒绝 null `readingKind`；混合 Publisher／Reader 尚待实现和验证，B 公共 alias-assignment 复审仍未闭合。此状态不表示混合链路通过；本次 businessCalls=0。

当前 Reader API 实现：`OntologyCheckpointReader.reopenScopedComputation` 只接受独立 Step07 scoped COMPUTATION v4，返回真实 native manifest、紧凑 outcomes、sourceBasis、已核 receipt 和同次重开的五份已核 payload；它核五文件、选区及原生依赖图、真实 Step05 上游与 coverage／候选／未审准入绑定。source-map 与每个阶段 outcome 一一对应，未准备的 blocked outcome 使用显式 null map／SHA。根任务 `verification/scoped-computation-reader-source-map-green` 直接验证通过 1/1，覆盖 fresh Reader、错误 basis、重新签名的 native-stage 篡改及 blocked null source-map 行／计数。`LocalRepositoryAnalysisAgent` 与 `OntologyArtifactReader` 已接入 scoped C artifact 查询，先重开并核对保存的 basis、evidence、manifest fingerprint 和 outcome 派生状态，再从同次已核 payload 返回四个 raw key：`ONTOLOGY_CATALOG`、`ONTOLOGY_COVERAGE`、`ONTOLOGY_SOURCE_MAP`、`ONTOLOGY_ADMISSION`；不支持 scoped Markdown／HTML。此接线尚待根任务编译及直接验证，不宣称查询已验收。

当前实现状态（2026-10-25）：限定 scoped LOCAL 的 start→execute→Step06 v4 发布→独立新 JVM Reader 与错误 basis 反例，以及直接 Agent null-context 和缺少 v4 policy 的 Provider 前拒绝，由 `verification/scoped-local-v4-cli-and-preflight-green` 通过 3/3；RunOutput 与 v4 coverage 的 flag 一致性由 `verification/scoped-local-v4-flag-consistency-green` 通过 1/1。有限 Runtime 复审 `development/scoped-local-v4-runtime-sol-review-01/final.txt` 无 Critical／Important，业务调用为 0。公共 Reader 使用 receipt、native graph 和 Step05 evidence 核对范围及来源，不能独立证明页面来源覆盖完整或业务充分性。公共 v12／intent／LOCAL strict legacy 已由根 `verification/scoped-output-v12-seven-green` 通过 7/7；Step07 scoped C fresh Reader 的直接验证已通过，scoped C 四个 raw artifact 查询与 blocked fresh Reader 已由 `verification/scoped-computation-complete-query-and-legacy-controls` 限定验证。

本节定义显式页面范围的新首层纵切目标；限定 C 的执行、发布和 Reader API 已实现，公共 v12／intent／LOCAL strict legacy 已由根 `verification/scoped-output-v12-seven-green` 通过 7/7；Step07 scoped C fresh Reader 已由根任务直接验证；scoped C 四个 raw artifact 查询与 blocked fresh Reader 已由 `verification/scoped-computation-complete-query-and-legacy-controls` 限定验证。现有 Step06／Step07 producer `v1/v2` 与 Step07 refinement `v3` 按上文原有封闭合同严格读取，不接受本节的新形状；新 scoped 首层在原 Step06 地址与三文件、原 Step07 地址与五文件发布 `moduleVersion=v4`。canonical engine 的地址／版本／文件全集、artifactType／schemaVersion 组合及 policy registry 必须一起增加精确 v4 分派，不放宽其他 producer。其文件名和 artifactType 与§11.1对应文件一致，v4 组合的 schemaVersion 分别为：Step06 `ontology-use-task-manifest-v2`、`ontology-use-round-result-v2`、`ontology-use-coverage-v2`；Step07 `ontology-use-catalog-v2`、`ontology-use-round-result-v2`、`ontology-use-coverage-v2`、`ontology-use-source-map-v2`、`ontology-use-admission-v2`。`v3` refinement 的五文件和 reader 分派不占用此版本，不能借 refinement 格式保存首层结果。

| 正式首层阶段 | 模块与结果文件 | OUTCOME 行的 `outcomeWireVersion`／内层紧凑结果 | 结果内实际响应 |
|---|---|---|---|
| scoped LOCAL／独立 C | producer `v4`、`ontology-use-round-result-v2` | `ontology-use-published-outcome-v1`，原封闭字段 | L/C response-v1 |
| staged R／B／含 R/B 的默认 CATALOG | 同一 producer `v4` 与五文件、同一 result-v2 封装 | **仍为** `ontology-use-published-outcome-v1`，原封闭字段；不得仅换版本标签 | R/B 任务的实际 response-v2；同批 C 仍用 C response-v1，逐任务依 kind／Schema 严核 |

外层 `v2` 指新发布载体与结果文件的 schemaVersion，不表示已存在新的 PublishedOutcome-v2 codec；只有嵌套模型响应的 R/B 合同真正升到 v2。旧 producer v1/v2 与 C-only v4 Reader 各自保持原有封闭版本／kind 门，不得因外层字段相同而接收 staged R/B。

当前权威 P03 graph 实际只有 `ontology-use-task-manifest-v1`，不能换一个 `schemaVersion` 字符串冒充 manifest-v2。此纵切的 **v2 carrier** 明确内含一份未改写的 `nativeManifestV1` 对象及其 `nativeManifestSha256`；Reader 必须以 `UseTaskManifest.reopen(ObjectNode)` 重开内层 v1、核其 canonical SHA、sourceKey 与 materialFingerprint。Step06 的 `ontology-task-manifest.json` standalone 正文封闭为 `{schemaVersion,nativeManifestSha256,nativeManifestV1}`；Step07 的 `ontology-catalog.json` standalone 正文在 catalog-v2 中内含同样一份 `nativeManifestV1`，以其 `manifestSha256` 保存**同一个 nativeManifestV1 canonical SHA**，**不增加第六文件**。两个字段名分别属于 Step06 wrapper 与 Step07 catalog，摘要算法和内层对象完全一致；Publisher 在已核私有 v12 上确认它们等于 `useExecution.useManifestSha256`，公共 fresh Reader 无须也不得读取私有 v12，而是独立重开内层图并核公共 receipt／coverage／Step05 evidence 上游及 sourceBasis。两者是不同 run 的各一份发布，单个 run／载体内不复制第二棵 manifest，也不以 `manifest.toJson()` 读取旧映射；构造、canonical 编码与 fresh reopen 的峰值内存须单列实测。将来真正的 manifest-v2 graph 必须连 planner、typed reopen、fingerprint 和消费者原子迁移，本节不声称已迁移图本体。

v4 Step06／07 `ontology-use-round-result-v2` JSONL 的 HEADER `context` 封闭为 `{sourceKey,manifestSha256,scopeReceiptSha256,operation,readingKind,prerequisiteRuns,selectedTaskRefs,outcomeCount,executionComplete}`；`operation` 为 SINGLE／CATALOG，`readingKind` 可为 JSON null 或显式单一 kind。`selectedTaskRefs` 是本文件实际阶段的升序任务集，须等于 coverage 的 `stageTaskRefs`：从完整 `finalTaskRefs` 依 native manifest 按 Operation 的默认 kind 集或显式 kind 精确求交。OUTCOME 行保留准确 `outcome/outcomeSha256/sourceMapSha256`，Step06 行另有唯一 `sourceMap`；增加 `outcomeWireVersion`，首个 LOCAL／COMPUTATION 纵切只允许内层完整 `ontology-use-published-outcome-v1`，按现有 `OntologyUsePublishedOutcome.reopen` 核实发 Schema、response、诊断、身份和 SHA。新外层 result-v2 不把旧内层 outcome 改标签；新 staged R/B 由新 Reader 分支按实际 kind、response-v2 Schema、指纹、来源和前置核验既有 PublishedOutcome-v1 的封闭字段，未接通的阶段仍在 Provider 前拒绝。Step07 `ontology-use-source-map-v2` HEADER `context` 封闭为 `{sourceKey,manifestSha256,scopeReceiptSha256,operation,readingKind,prerequisiteRuns,firstCheckpoint,outcomeCount}`，其 `operation` 与 coverage 和 result HEADER 一致，`readingKind` 同样可为 null；C-only 的 `firstCheckpoint` 必须为 JSON null，SOURCE_MAP 行逐本次结果核准确 source map 与 SHA。

当前 C-only publisher 以实际结果数填写 source-map HEADER，并按 taskRef 升序为每个结果写一行：未准备的 BLOCKED 结果的 `sourceMap` 和 `sourceMapSha256` 均为显式 JSON null；已准备结果必须有真实 map，其 SHA 与结果 OUTCOME 一致。上述根任务的直接 P09 检查覆盖该修正。

v4 coverage-v2 正文沿§11.1的来源、controls、计数、完整性和准入字段，`selectedScope` 改为封闭 `{mode,receipt,scopeReceiptSha256,explicitLegacyTaskRefs,finalTaskRefs,finalTaskRefsSha256,stageTaskRefs,stageTaskRefsSha256}`；另加 `operation/readingKind/prerequisiteRuns`，`readingKind` 可为 JSON null，`firstCheckpoint` 对独立 LOCAL／C 都是 null。`finalTaskRefs` 是 v8/v12 冻结的完整选区升序数组，`finalTaskRefsSha256` 绑定其 canonical 内容；`receipt` 是唯一一份原始 typed selector 对象，`explicitLegacyTaskRefs` 是排序后的显式旧 task refs；Publisher 从已验证 materials、v12 和 request 获取它们并绑定 Step05 上游。原页面候选 receipt 可因旧显式限制而大于最终选区，因此分别绑定 receipt SHA 与最终数组／SHA，不要求 receipt.taskRefs 等于 finalTaskRefs。公共 fresh Reader 对 receipt 作 canonical hash 并核对 `scopeReceiptSha256`，检查其与 native graph 的 task、entry 和 dependency 结构；仅将显式旧 ref 映射用于允许的候选收窄，再按实际依赖重新闭包，核完整 `finalTaskRefs` 及其 SHA，并按 operation 与默认或显式 kind 重算 `stageTaskRefs` 及其 SHA；native manifest 和实际 stageTaskRefs 共同证明阶段 kind 集。Reader 同时核公共 module receipt、Step05 evidence／sourceBasis／native graph 和 payloads，无须私有 v12，也不在查询时重新 preparation、projection 或 analysis。正式 v4 Step06／07 的 checkpoint 在这些验证完成后才暴露有限 `verifiedScopedSelection`：原 coverage 中已核的 `scopeReceiptSha256`、`finalTaskRefs`、`stageTaskRefs`、可为 null 的 `readingKind`；载体自身存在才表示 scoped 已核，旧 v2 checkpoint 的该载体为 null，不能由 outcomes 或 manifest 反推最终范围。跨 run 使用 Step06 前置时，运行时必须把这份实际发布范围与已保存 public request-v8 的 receipt、最终选区、LOCAL 阶段和 kind 以及 private v12 冻结身份逐项比对；两份各自合法但范围不同的请求与发布物不得混接。该公共 receipt／graph 检查不能独立证明生产者原始 PAGE_OPERATION 及 aliases 已包含每一次前端使用，也不能证明业务充分性；其来源由 Publisher 已验证的 materials、v12 与 Step05 上游共同见证。当前 LOCAL 的 `requiredScopeComplete` 在 RunOutput 与 v4 coverage 中均沿用全部后台 LOCAL 的既有分母；所选阶段成功另行判断，两者都不表示完整逻辑 395 范围已处理。未来 JSON summary 必须分别说明所选阶段的完成情况及分母、395 范围的处置、后台覆盖情况；本次设计不修改 flag。catalog-v2 正文封闭为 `{schemaVersion,sourceKey,manifestSha256,nativeManifestV1,firstCheckpoint,prerequisiteRuns,operation,readingKind,scopeReceiptSha256,selectedScopeSha256,publicationState,candidateRecords,programMetrics,proposalRefs,isolatedFailures}`，其中 `readingKind` 可为 JSON null，operation、kind 与 coverage 和 result HEADER 一致；C-only 的 firstCheckpoint/null 与前置空数组都是真实无前置，且没有 Step06。`ontology-use-admission-v2` 保持 `{schemaVersion,catalogSha256,scopeSha256,decision}`，其中 scopeSha256 必须覆盖 manifest、完整范围、operation、nullable readingKind、实际 stage kind 和准确前置集合；候选仍 WITHHELD，不由工程保存产生业务准入。

其中，catalog-v2 的 `selectedScopeSha256` 是实际 Step07 `selectedScope.stageTaskRefs` 的 canonical SHA；完整选定页面／依赖闭包另由 `selectedScope.finalTaskRefsSha256` 单独标识。

默认多kind CATALOG 的消费保持另一已保存 SINGLE→LOCAL Step06 和本次 CATALOG→非LOCAL Step07 两run，不制造同run双checkpoint。`modelProtocol=urn:sourceanalysis:ontology-scoped-catalog-v2` 仅是已冻结批次标识；逐任务依真实kind分派 C-v1／R-v2／B-v2、输入-v2／指纹-v3 与 native `dependencyTaskRefs`。现有 `OntologyDiscoveryCoordinator` 的依赖就绪／局部阻断循环可复用顺序语义，但其历史 `prepareUse`／未带共享预算的入口不能原样消费新scoped请求；受限新通道必须取真实已核LOCAL publication及本次先完成的R/C，调用现有scoped Factory、fast Provider与同一预算台账。混合的v4五文件须有封闭stage profile及实际stageKinds／stageTaskRefs；只把旧C/R/B-only的 `readingKind` 换成null不构成混合证明。Publisher与fresh Reader分别逐kind核实际Schema、前置与来源；旧单kind形状严读，独立兄弟在部分依赖阻断时仍保真实outcome。

混合 profile 的批准目标字段是：仅在此分支，catalog、coverage、result HEADER 的 `context`、source-map HEADER 的 `context` 各在各自既有封闭字段集合上增加 `stageProfile` 和 `stageKinds`；`stageProfile` 精确为 `MIXED_CATALOG`，`stageKinds` 是按字符串升序、去重的实际 native stage kinds，stage 为 `finalTaskRefs` 中全部 C/R/B。混合 source-map HEADER 同时保留 R/B 形状中的 `stageTaskRefsSha256`；`readingKind` 为 JSON null，`firstCheckpoint` 为 JSON null。混合 admission 的 `scopeSha256` 对封闭对象 `{manifestSha256,scopeReceiptSha256,finalTaskRefsSha256,stageTaskRefsSha256,operation,readingKind,stageProfile,stageKinds,prerequisiteRuns}` 求 canonical hash，不带单 kind 的 `stageKind`。旧 C-only null／显式 C、R-only、B-only 形状不增加这两个字段。`plannedInManifest`／`requiredScopeComplete` 沿全部后台非 LOCAL 任务分母，不能以选中 stage 完成冒充全部范围完成。

当前实现与验证状态：默认混合 Executor 已在真实 LOCAL 前置后派发 C/R/B 并到达 Publisher 原单kind门（`W/diagnostics/mixed-executor-a-exact-publisher-gate`）；混合 Publisher 的封闭profile和实际结果绑定现已编辑，但尚待根任务编译、五文件安装及独立 fresh Reader 直接验证，不能当已交付格式。混合 Reader 必须先独立核每个同阶段 R/C 的公开响应、诊断及 typed refs，才允许其作为 B 前置，并沿现有 B owner 重建检查；B 的同 LOCAL alias-order 联合篡改先真实 RED、后两直接控制2/2 GREEN。normal Sol 复审提出不同 LOCAL 之间全局别名编号互换的待验证风险，独立真实Store反例已写但尚未执行；B身份保护未验收。

已完成的R/B发布还需公开结果查询。旧四个整件artifact键用于完整已核文件；新的受限`ONTOLOGY_TASK_RESULT`键必须带现有`ArtifactQuery.taskRef`，从准确run的fresh v4 Reader已核本阶段outcome中返回单任务状态、响应Schema／诊断或阻断原因及不可变来源引用，不增加第六文件、任意路径选择或第二query DTO。`maxBytes`只允许整件返回或拒绝，不截断；不带taskRef的旧构造及旧键保持。查询FINISHED结果不重备corpus／materials或模型输入、不调Provider；运行中尚无已核任务分母则只报真实run生命周期和未知计数，不为进度轮询重开大型manifest或猜百分比。混合消费者和此任务键仍是目标，不能据现单kind正控宣布已上线。

下一 R/B 扩展沿同一个 Step07 v4 五文件载体和真实 manifest DAG，不新增第六件或改写旧 C-only v12：默认 CATALOG 的 stage 是最终选区中全部 C/R/B，显式 kind 仅执行该 kind；混合阶段的 `modelProtocol` 冻结批次标识 `urn:sourceanalysis:ontology-scoped-catalog-v2`，实际逐任务响应仍分别为 C-v1／R-v2／B-v2。catalog／coverage／result／source-map 的 `prerequisiteRuns` 必须与公共 v8、私有 v12 中已核准确 publication references 一致；每个目标的模型可见 snapshot 只含其真实 `dependencyTaskRefs`，即使前置 checkpoint 还有其他 outcome。Publisher 在发布时验结果的真实 prepared 指纹、响应版本、来源与准确前置，并对既有 PublishedOutcome-v1 封闭字段中的实际 R/B response-v2 按其 Schema 与 kind 精确解码；fresh Reader 依公共引用重开所需前置、图与五件内容，独立核 stage refs／结果／来源，不能仅比自述摘要。缺、重复、歧义、未就绪或跨来源的依赖在 Provider 前拒绝或形成现有具名阻断，不把 C 伪装为 LOCAL，也不把多个主体笛卡尔扩任务。当前生产已接通 L/C，R-only与B-only分别已通过真实 v4 发布和 fresh Reader 正控；B 的来源身份保护仍在限定验收，默认多kind Executor 分派已实现但尚未验证，混合 Publisher／Reader 仍为目标，不能把单kind正控说成全链已有能力。I1 实际 RED `verification/scoped-source-b-owner-swap-real-store-red` 先真实发布并重开 L/C/R/B v4，再把一个不同的 SOURCE/CURRENT owner 替换为另一真实 owner 并重签五文件；fresh Reader 错误接受该发布。当前限定修复从已核 R 有效关系、场景目录及实际 LOCAL 定义重建 B `availableBindings` 并逐项比对，阻断行保持原语义；根任务 `verification/scoped-source-b-owner-current-three-consumers-first-green` 显式编译当前 Publisher／Reader／DTO 后，原真实 L/C/R/B 发布与重开、重签 owner 替换拒绝同一 selector 1/1 通过且源码无漂移。限定独立复审 `W/development/scoped-b-public-owner-reader-sol-review-01/final.txt` 发现另一项 Important：当时的 Reader 只比同一 LOCAL 的具体定义集合，未独立重算程序签发的别名到定义映射；若把真实 R 的两个别名和 B owner 一并重签，既有 B-only 换位拒绝不能证明该联合篡改会拒绝。根任务 `W/verification/scoped-rb-alias-single-cross-binding-real-check` 已编译测试，并在真实 L/C/R/B 前置与原 fresh Reader 正控通过、被篡改 R 自身可 fresh reopen 的条件下，观察到安装并重签的 R+B 五文件联合别名与 owner 换位被 fresh B Reader 错误接受；原 B-only owner 篡改控制通过。Reader 的 `verifyBusinessMembers` 现保留集合、目录和 catalog 检查，并将正整数规范 `entity-N` 按数值排序后与 LOCAL 完整具体定义目录顺序比较；编号不要求从 1 开始。此修复尚待根任务直接 GREEN 和独立复审，B 有限验收及默认混合阶段均未闭合。

新的 public request-v8 与 private config-v12 使用[输入合同§2.1.3](source-first-input-contract.md#213-scoped-kind-与真实前置的统一-v8v12-合同)同一 `readingKind/prerequisiteRuns`；Publisher 只从已核 request／实际 v12、实际 P08 outcome 和真实前置导出 v4 字段，不相信手填 coverage。公共 fresh Reader 不依赖也不读取私有 v12：它使用公共 receipt／coverage／evidence／sourceBasis、内层 native graph 与 payload hashes，核 module producer、精确三／五文件、最终范围及依赖闭包、真实 stage taskRefs、结果和来源映射，再重算相互绑定；只让行内自报 hash 互相吻合仍不足。LOCAL 用 Step06 v4 发布真实 L；无依赖 COMPUTATION 用既有 P08 C 执行器但直达 Step07 v4，Publisher 不要求 first checkpoint，fresh Reader 从 catalog-v2 内的 v1 graph 及五文件重建并验证，不在运行时或公共产物制造空 Step06。直接反例须包含 C-only 指向错误 Step05 来源，以及虽重新签出合法 canonical hash 但与真实 receipt／sourceBasis／stage 不符的篡改。目标 `LocalRepositoryAnalysisAgent` 只有经独立验证的 v4 Reader 才能为新 scoped catalog 结果提供 artifact 查询；`OntologyArtifactReader` 的 v4 JSON 查询在返回前必须验证 catalog-v2、coverage、result、source-map、admission 及公共 Step05／basis／native graph，旧 v1/v2／refinement v3 分支保持严格。新 `reopenScopedCatalog` 第一段只接显式 REFERENCE、真实非空 LOCAL 前置与 R-v2 回答；它从已核 coverage 返回 owned R outcomes 和 scope，并把每份真实重开的前置 publication 目录与 typed L outcomes 成对返回，供后续层保留 L 定义，绝不把 L 标为本次 R 执行。既有 `reopenScopedComputation` 只接纯 C、空前置，拒绝 R/B。将来默认 readingKind 为 null 时须从冻结的实际 stageKinds 严格分派，不能凭 null 自行选分支，也不添加未核的 profile 标签。显式 B-only 必须允许调用者列出真实 L/R/C 多份前置 publication，逐份核请求／公示范围并逐任务只取声明的 deps；缺任一真实前置不得自动递归派发。当前 C v4 入口和实际四键 raw 查询已通过限定直接验证；R Reader/Publisher/Executor 的真实整链、容量阻断发布及逐任务可用LOCAL前置核验已有限通过；R/B逐版本公开任务查询仍待接，B-only实际执行与fresh Reader正控已通过但来源身份保护尚未全部验收。需要 first checkpoint 的旧 v2 catalog 合并／refinement／渲染消费者不得接受新 null-first 结果或伪装可用。R/B 后续核真实阶段和显式 `prerequisiteRuns` 重开的前置：**每个目标**只选 manifest `dependencyTaskRefs` 指定的 outcomes，再构造恰等于该目标 deps 的 typed snapshots；前置 checkpoint 中其余真实 outcome 可共存但不发送给此任务，选中的每个 C 必须有实际 `dependencyTaskRefs=[]`；stage refs 是冻结 final refs 与实际 kind 的交集，不能使用旧 pair 映射。新 scoped RequestFactory 把正式 `ontology-use-input-v2` 和 `ontology-use-request-fingerprint-v3` 绑定到 kind、scope、真实前置、Schema、提示和执行身份，不能沿旧 `fingerprint-v2` 的 prepare 冒充新版。L 与 C 的实际执行、发布、fresh Reader 和 C 四键查询已经通过直接验证；R-only真实整链与fresh Reader已有限通过但公开任务查询待接；B-only已有真实L/R/C前置与response-v2消费者的限定正控；默认混合批次仍须在实际前置、分kind消费者与封闭profile接通前于Provider前明确拒绝，不截断默认阶段。

统一公共 output-v12 的目标形状、v11/v12 精确解码、registry 绑定与 scoped intent 前置校验以[输入合同§2.1.3](source-first-input-contract.md#213-scoped-kind-与真实前置的统一-v8v12-合同)为准：scoped SINGLE 仅指向真实 Step06，scoped CATALOG 仅指向真实 Step07 且 singleCheckpoint 为 null；旧输出仍为严格 v11。此处不增加 public request／config 版本；公共 v12／intent／LOCAL strict legacy 已由根 `verification/scoped-output-v12-seven-green` 通过 7/7，scoped C 的 fresh Reader 直接验证已通过，scoped C 四个 raw artifact 查询与 blocked fresh Reader 已由 `verification/scoped-computation-complete-query-and-legacy-controls` 限定验证。

## 12. 目录、修订和展示的有限消费者设计

本节是P10实施合同；当前22项直接检查通过，新Java进程脚本保存重开和图文读取通过，实际模型语义仍未通过。复用P09的五文件、紧凑原答、manifest及来源，不新增模型步骤、公共Agent方法、配置版本或独立运行框架。旧v1汇总、Codec及Renderer保持精确分派。

### 12.1 同一个不可变目录视图

现有`OntologyCatalogConsolidator`增加`consolidateUses(OntologyUseCheckpoint,UseTaskManifest,List<OntologyUsePublishedOutcome>,ObjectNode catalog,ObjectNode admission)`，输入为已核checkpoint、本轮manifest、完整非L紧凑结果及P09目录／准入正文，返回不可变`OntologyUseCatalogView`；每份紧凑结果自身已带实际source map，不重复传prepared packet。视图提供防御复制`toJson()`，统一保存十类业务记录、技术辅助记录、已解析边、同型对应、修订及冲突、候选／隔离／接受集合、来源。Renderer的`markdownUse(view)/htmlUse(view)`、artifact查询及三图只消费这个视图；不得各自重新猜实体或重建一份模型结论。

Step07的紧凑candidateRecords目前只登记R/C/B贡献；消费者必须通过准确firstCheckpoint同时装载L贡献。实际记录目录取各原答的`validReferenceCatalog`，不能拿响应中任意后代对象充当业务记录。保留全部原始定义及原答摘要；十类展示归类来自实际合同位置，不来自中文名称或表名猜测。C的Query/Call/Branch等是辅助依据，不冒充业务实体。

为避免展示阶段重新猜owner，P05装配器在程序侧source map附`useFirstEntityCatalog`及`useFirstFixedOwners`，分别保存**实际输入已有**entityCatalog和按comparisonKey或pairKey逐槽记录的CURRENT/SOURCE或LEFT/RIGHT typed地址；无该字段的任务不伪造空业务归属。它们不重复进入模型输入，不保存prepared packet或递归前置；Publisher和Reader核其地址属于该manifest及实际有效L目录。v2消费者还核它们与manifest配方、L CURRENT及本次引用完全一致，不能仅相信存在一个合法编号。缺定位信息时保留候选及具名缺口，不能猜入正式图。

`OntologyArtifactReader`增加内部v2分支及接收`CanonicalAnalysisStepArtifactStore`的构造重载，现有仅modules构造继续用于旧v1；v2在缺少核对上游所需store时明确拒绝。重开时核五文件inventory、producer/schema组合、envelope与行摘要、coverage、实际R/C/B和source map、firstCheckpoint及其L结果、manifest、候选与proposal目录、准入绑定；不能仅相信目录记录了某个合法ID。正式CLI构造时传已有modules和steps，不新建store。实际configured CATALOG raw-artifact RED（`verification/p11-actual-configured-cli-red-v1-receipt.json`）已确认三处既有`run`／`inspect`／`artifact`构造遗漏steps；当前三处仅改为传入已有`stores.evidenceSteps()`，不改变CLI参数、公共API或store生命周期。当前正式CLI直接检查通过；新Schema的脚本结果新进程读取通过。

### 12.2 准入只接受准确绑定的审阅

P09默认`WITHHELD`、`reviewBasis:"UNREVIEWED"`及两个空admitted数组保持原样。P10增加明确的审阅分支，`decision.state`为`SOURCE_REVIEWED`或`USER_REVIEWED`时，`reviewBasis`为封闭对象：

```json
{
  "kind": "SOURCE_REVIEW",
  "recordDecisions": [{"ref": {"taskRef": "...", "category": "...", "path": "/..."}, "decision": "ACCEPT"}],
  "programDecisions": [{"programId": "program-metric-...", "decision": "ACCEPT"}],
  "correspondenceDecisions": [{"ref": {"taskRef": "...", "category": "typeCorrespondences", "path": "/typeCorrespondences/..."}, "decision": "ACCEPT"}],
  "revisionDecisions": []
}
```

kind仅`SOURCE_REVIEW/USER_REVIEW`，与state对应；decision仅`ACCEPT/REJECT/NOT_REVIEWED`。四数组按实际地址升序、禁止重复／额外键／未知引用，未列项视为未审。`catalogSha256/scopeSha256/responseSetSha256`必须按P09真实发布值重算相等；其中firstCheckpoint绑定L原答，responseSetSha256绑定实际R/C/B紧凑结果，不额外发明另一套摘要。程序指标使用独立programId，不能伪造模型记录地址。

`admittedRecordRefs/admittedProgramIds`必须恰为审阅决定、有效依赖及冲突规则算出的闭合集合；外部填充数组或模型声称已确认都不能绕过此计算。技术引用要求有效且有准确来源；业务实体及业务依赖要求已接受，不能借已接受的关系重新激活无效／未审的实体。准入结果作为候选目录的overlay，原L定义不改写。Publisher增加内部`publishUses(OntologyUseCatalogInput input,ObjectNode reviewDecision)`重载，reviewDecision是完整封闭准入正文并先核实际摘要及计算结果，默认路径仍完全未审；新审阅保存到新运行地址，不覆盖不可变历史。

### 12.3 具体实体与固定业务归属

具体实体定义仅从L取出；R/B无重建或覆盖实体权限。SOURCE_SELECTION的CURRENT/SOURCE，GENERAL_LINK的LEFT/RIGHT，均按实际manifest配方、固定候选和L的有效具体CURRENT重建对应；重用现有装配规则的有限helper，不从输出数组位置、名称或共享接口推断。SOURCE观察与候选实体相同，不等于当前实体与来源实体相同。

L的身份、属性、规则、动作、过程、维度、量及指标保留其显式实体引用；R的currentDetails继承固定CURRENT；B的family内ownerSlot继承准确场景两端。程序指标保留P07 comparison、有序measure和具体owner依赖。端点缺失、仍是GENERAL/ROLE或归属不明确时，隔离该记录及真实依赖，其他独立记录保留。

同型合并仅允许真实R `typeCorrespondences`中的固定定义对，并且记录有效、对应决定被独立ACCEPT、decision为无条件`SAME_BUSINESS_TYPE`。稳定选最小实际地址作为展示代表，同时保留各L定义和来源。有条件SAME只保留限定边，不做无条件union；对未隔离的无条件SAME先构造假定等价组，若已接受DIFFERENT的两个实际定义均在同一组，记录真实对应引用并隔离该组所有无条件SAME，再从剩余SAME计算代表。直接对冲突也隔离SAME并保留DIFFERENT约束；原具体定义和独立组不受影响。隔离的对应不进入正式图的SAME边。无明确对应时绝不按同名、共表或共后端合并。

早期装配器的definitionPairs曾为空；当前P10已接有限候选入口，不能称全部同型候选已经覆盖：只在本R任务已冻结范围、真实前置中的两个不同LOCAL具体CURRENT定义，其businessName字面值完全相同且非空时，登记待核对定义对；仅规范空白，不做同义词或语义分类。字段固定为`leftDefinition/rightDefinition/candidateBasis/leftBusinessName/rightBusinessName`，candidateBasis明确为`EXACT_NAME_LITERAL_NOT_PROOF`，另外两字段保留原字面值。相同实际地址不重复提问。候选按typed地址排序编号，并保存在程序source map的`useFirstDefinitionPairs`供fresh reader精确核对。字面相同只触发候选，不是同型结论；实际R仍须独立回答，S仍须独立接受。不满足此有限支持时为空，不凭空补全全仓映射，也不追加调用。

### 12.4 修订是提议，不能暗改首轮

提议地址沿用P09实际位置：R在`/comparisons/<key>/correctionRequests/<n>`或`/linkResults/<key>/correctionRequests/<n>`，B按其实际合同登记。未审／REJECT／REPORT_ONLY不改原记录。revisionDecision封闭字段为`proposalRef/proposalResponseFingerprint/targetPriorRef/decision/incomingActions`；proposalRef恰为P09已登记的`{taskRef,kind,path}`提议tuple，不能伪造不存在的correctionRequests记录类别；targetPriorRef才是OntologyRecordRef。decision仅`ACCEPT/REJECT/NOT_REVIEWED`，摘要绑定提议原答。incomingActions每项为`dependentRef/fieldPointer/action`，fieldPointer相对该dependentRef指向的完整记录，action仅`REDIRECT/QUARANTINE`；必须恰为真实引用位置。REDIRECT使用提议中已由原合同验证的替代内容，不能在审阅决定里另写业务答案。

当前实现事实（2026-10-19；P10直接检查22/22通过）：P10视图的`proposalRefs[]`逐项保留P09实际`taskRef/kind/path`、原答`responseFingerprint`、固定`PENDING_REVIEW`状态及一份原始`correction`正文。它按提议地址稳定排序，覆盖未审、REJECT和REPORT_ONLY提议；不重复source map或请求包，也不据此自动应用修订。`correction.targetPriorRef`仍是原始记录地址；仅单独的`derivedContributions[].derivedContributionId`标识已接受替代产生的派生贡献。

REPLACE_RECORD产生独立稳定的目录贡献，地址由提议地址、替代位置与原答摘要形成；其source仍指真实提议，不能冒充模型已输出一个不存在的record ID，也不写入承诺真实响应地址的admittedRecordRefs；派生贡献的接受由准确绑定的revisionDecision及依赖闭合共同决定，视图另存其derived contribution ID。WITHDRAW将原贡献标失效。两者都保留原记录及审阅决定。实体修订只能REPORT_ONLY并留下新L任务缺口，不能由R/B重写。

替代记录必须满足相同类别、固定上下文、原Schema和证据约束。逐项核实际入边：已明确且合法的REDIRECT生效，明确QUARANTINE或遗漏处理的实际依赖隔离并沿真实依赖传播；不波及无关兄弟记录。不得把提议的target或affectedScope当操作依赖。冲突修订不以最后写入取胜，全部保留冲突状态。全部决定和入边处理持久化在reviewBasis，fresh reader重建同一结果，不能只在进程内打补丁。

修订证据不能凭整份回答的`contractComplete`推定有效：`correctionRequests`不属于可引用记录目录，当前P06对目录记录的检查不自动覆盖这些提议。P10应用修订时，必须以准确任务配方中的正文／材料范围及原投影映射，复用连续原文与消歧检查，检查提议及替代正文中的所有证据；只检查quote和sourceRef非空不合格。缺此核对时保留提议并隔离，不得生成接受的派生贡献。原Schema已限定的类别和owner不另造规则，Schema之外的引用和上下文约束仍须核对。当前坏引文反例已在P10直接检查验证；该检查不等于全部真实原答的语义正确。

纠正目标可以是实际前置中已保存、但未通过记录检查的原记录。其地址须在该前置的完整记录目录及实际回答中存在，并受原响应Schema约束；不能只因它不在`validReferenceCatalog`就使整个目录或视图读取失败。此类目标及提议保留原答和诊断，不进入有效业务记录或图；其他正确记录继续可读。来源不明、并非该任务前置、类别或路径不存在的目标仍拒绝。修订准入与证据核对独立进行，不把“目标存在”当成“目标有效”。

当前实现事实（2026-10-19；P10 invalid-prior 修正及直接检查通过）：消费者仍仅以`validReferenceCatalog`填充候选业务记录、准入、依赖、公式和三图。对一个`REPORT_ONLY`提议的非有效目标，它依次核对：提议任务的实际manifest直接`dependencyTaskRefs`包含目标task，目标前置的实际类型化原回答中含有该类别/路径的完整记录，以及已存响应Schema对该提议的绑定。它只作修订地址，不写回有效索引。`REPLACE_RECORD`和`WITHDRAW_RECORD`仍需要有效记录准入；不能借此类报告例外越过原有门禁。

### 12.5 依赖与三图

依赖提取只处理四种合同中的明确typed引用和固定owner，复用P06有限字段规则；需要共享时提取有限helper供两端使用，不创建数据流框架或自然语言判定器。技术辅助依赖与业务归属分开；未知、失效或冲突引用不能进入正式图。程序指标的量依赖也参与闭合，无法准确重定向则隔离该指标，不伪造响应引用。显示相同实体代表不丢失原记录地址、适用条件、来源及修订历史。

来源目录按任务共享一次，记录只保存引用与摘要，不能把整份source map或originalEvidence复制到每条记录。图文展开记录已有连续引文和准确位置；大来源正文沿既有source-map artifact读取，不在每个图节点重复嵌入。新图文仍受实际输出字节上限约束，超限明确失败，不暗截断。

三图均从同一已接受集合生成：实体／身份／属性／关系图，动作／规则／过程图，维度／量／指标图；有向引用保存与业务推进方向按实际记录分别展示，不把图连通解释为必经流程。未审候选、未知及冲突单列可查看，默认正式图为空。名称缺失显示稳定地址，HTML及Mermaid分别转义。Markdown/HTML详情展开实际记录、来源、阶段、边界及ANALYSIS_PROPOSAL性质，展示零模型调用。

直接验收覆盖：默认零准入但候选可读；具体三实体贯穿两关系和量；SOURCE比较不误合CURRENT；明确SAME、条件SAME及矛盾对应；三种全局摘要漂移；未审提议无效；替代／撤回及遗漏入边隔离；程序指标独立ID；全新store重开和同结构三图；旧v1严格可读。只运行直接覆盖当前修改的测试。

### 10.13 修订分支等价整理（有限运输已验证）

完整B在移除uniqueItems后仍被Pro拒绝；并非业务源码大小导致。29次本轮中性诊断中，第29份候选把correctionRequest的65个分支按“除targetPriorRef外完全相同”分成13组，将每组的完整目标引用放入targetPriorRef.anyOf。保留原字段、闭合对象、动作、replacement、拥有者约束和完整三元引用；不分别合并task/category/path枚举，不允许不同拥有者或不同替换类型交叉组合。按分配律重新展开后的65分支与原集合完全一致。

候选Schema97282→75798B，同一Pro／Luna-low／Fast中性请求已成功；正式生成器已接入，实际产出75554B，完整中性请求76854B，6.691秒返回903B合格回答。服务内部具体编译限制仍未知。减少defs至145／146、缩短名称、仅合并两个动作均无效，不纳入实现。根已实见分组RED，正式生成器修正后当前10项Schema检查通过、12组1562个实例新旧判定一致；不把运输成功计为业务语义验收。XML范围审阅修正完成后还需完整当前定向检查及原生重准备。

## 13. 细化阅读的连续原文定位（当前有限实现）

本节定义第一层 L/R/C/B 响应合同之外的程序侧阅读定位值，不改变旧 Evidence、旧响应 Schema 或其 contextBefore/contextAfter 要求。它不是模型输出合同，也不独立验证源码字节。

`OntologyRefinementMaterial.locateQuote(sourceMap, quote, hint)`只在 `originalBodies` 与注册 `readingBlocks` 中搜索原样 quote。Java `String` 索引即 UTF-16 code-unit offset：CRLF、代理对和非 BMP 字符都不转换、不规范化。一次匹配只有在完整落入**同一个**允许的 projected segment 时才返回；跨省略接缝的文本即使拼接后相邻，也没有 location。

每个返回行保留 path、SHA-256、`projectedStartOffsetUtf16`、`startOffsetUtf16`、`sourceStartOffsetUtf16`、`lengthUtf16`及对应 sourceRef/blockRef 别名。物理去重以 path/SHA/source-range offset/length 为准；多个 use/source 别名附在同一物理命中，而多个不同物理命中全部返回，绝不取第一个。`projectedStartOffsetUtf16`是 original body 内的精确匹配位置；`startOffsetUtf16`是映射后的绝对冻结源 UTF-16 位置，`sourceStartOffsetUtf16`保留同一物理坐标以维持 source-range 读者。三者都不是行号或 UTF-8 字节偏移。

仅与现有 `sourceRef#blockRef` 完全相等的 hint 可以约束候选；此比较使用可见的外部 hint 形式，不使用内部 registration map key。任意 `path:offset` 或其它未注册文本不构成新的可信 location 协议，仍保留全部物理命中；当约束后唯一命中时，返回行保留 `originalHint`，但不制造 hint 到位置的映射。该 helper 只复用 source-map/locator 的已登记信息；实际来源字节核验仍由已有 frozen-source Reader 边界负责。

## 14. 细化原答的精确联合与重开

**原答与任务分母不得混用。** 以下精确联合只处理真实已捕获原答，不要求每个物理启动虚构一个完整回答。当前Executor在Overlay之后仍要求每个requestStarted任务有COMPLETE raw；已结束的局部失败若为NOT_AVAILABLE／CAPTURE_TRUNCATED，会在发布前再次抛错，独立兄弟不能据此称已保全至交付。AUD-14仍待改：完整成功答严格核原字节，已结束局部失败保真记录终态／捕获状态及实际私有原件，成功声明缺raw或来源漂移继续拒绝；未知STARTED不重试、不算已完成，共享来源／认证失败不降格。失败处置的保存、coverage及Reader必须一起验收，不能只测Refiner列表。详见[整改设计](../../plans/evidence-ontology-audit-remediation-design.md)。

`OntologyRefinementInput.rawArtifacts` 是程序拥有的输入根，不是模型回答字段。v3 发布将输入 raw 与拥有 runtime 已实际捕获、随 `EffectiveCatalog.rawArtifacts` 提供的 raw 做有限精确联合；身份严格为 `(taskRef, diagnostic)`。每个输入身份必须仍在 effective 数组中，且 `rawBytes` 完全相同。effective 可以有输入中不存在的新身份，但 Publisher 不产生、补写或猜测任何 raw。

两侧每一项都严格只有 `taskRef`、`diagnostic` 与 `rawBytes` 三个非空文本字段。输入内、effective 内的重复身份一律拒绝；effective 对已有输入身份替换字节也拒绝。该检查不排序 effective 数组：接受后的实际顺序就是保存顺序。

发布时每个已接受 raw artifact 原样、只在 `ontology-refinement.jsonl` 的一个 `RAW_ARTIFACT` 行中快照一次；`ontology-catalog.json` 不保存 raw。coverage 的 raw 数量与该日志一致。fresh reader 按日志中的实际顺序重建全部 raw，再核每行哈希、数量及 catalog/coverage 绑定。此存储边界不改变业务记录、准入或 v1/v2 producer。

## 15. 实验知识合入：具体对象、关系与计算的语义边界

本节将[实验总设计K10–K17、K22–K23、K34](experiment-design-consolidated.md)作为生产目标和验收原则。现有四kind的实际字段仍由前述合同拥有；旧唯一CURRENT装配限制尚未全面多槽化，不能仅改本文便宣称新Schema/代码已支持。第二层的多实体、逐记录owner及固定关系绑定已有有限正式路径，二者分开验收。

| 记录 | 必须交付的业务内容 | 消费与拒绝边界 |
|---|---|---|
| 具体对象与身份 | 独立业务含义、职责/实例范围、标识及属性/行为；内部ID、业务编号、查询条件分别记录 | L冻结具体定义；CURRENT/SOURCE只是角色。后续只能引用或具名提修订，不能改成通用单据、把具体类型只留在维度 |
| 多主体归属 | 同一用途可识别多个对象；每条属性/规则/量有准确owner，关系有确定两端 | 不按名称或描述挑唯一主体；旧装配门只阻断依赖唯一端点的请求，不证明业务只有一个主体，不得丢其原答和独立C |
| 来源匹配 | 来源位置所指静态类型对候选L定义，另记本用途上下文和路径 | 不比较来源与当前业务是否同型；运行时选中哪条实例未知不妨碍确认类型；GENERAL_LINK不冒充来源选择 |
| 关系 | 引用持有者及被引标识、具体字段链、条件、动作、结果；业务推进方向另存 | 可选择不等于已保存；保存不等于状态/库存/现金已发生。固定比较/场景之外不自由追加上游业务 |
| C记录 | Query过滤/聚合/分组、真实Call/实参、Transform、Branch、默认/覆盖/返回与支持范围 | 异常分支和有效调用分别隔离；有真实调用与实参/Mapper证明才认执行绑定。独立SQL定义可留，不能据其存在断言被执行 |
| 量与状态 | 对象、角色、量种、粒度/单位、过滤/时间、页面/新增/修改/保存后阶段、初值与后续覆盖 | 本次不代累计、金额不代数量、整单不代来源行，局部变量不等同表单覆盖；缺全路径索引时完整算法继续NOT_VERIFIED |
| 指标与维度 | 有序且可比的操作数、公式与边界；维度说明观察对象、来源、粒度/范围及实际/建议用途 | 一条公式合法不等于连接了正确量；源码已有计算与ANALYSIS候选分开，不从比例推断空分批默认完成 |

旧四kind须先通过整答JSON/Schema，才按记录隔离证据、typed引用和语义问题，保住正确独立兄弟；整答JSON/Schema失败仍阻断该响应结构消费，不能以本节绕过。第二层逐记录提案按其显式合同校验和隔离，不自动给旧坏答补成合法响应。对真实typed owner、端点、公式操作数及阶段依赖隔离；自由文本、快照或模型自列dependsOn不用于扩大闭包。记录结构合法、引用存在、引文连续、语义成立、正式准入五层分别保存。

已实施的有限续读不得遗漏：结构合法L中，仅被局部检查隔离的唯一具体CURRENT及准确selectionKey来源观察，可由现有Assembler/Wire以`pendingReadingCandidates(state=UNVERIFIED_PRIOR_CANDIDATE)`供固定R/B阅读；不能加入`validReferenceCatalog`或自动通过P06/P10。不存在、歧义、多CURRENT、GENERAL或错任务仍保留受影响缺口，不按名字补端点。不同页面的技术残余组合也只能用冻结左右用途及完整真实LOCAL，允许NO_LINK/UNRESOLVED，不按页面不同直接判无联系。

R的REPORT_ONLY与B的DEFERRED_TO_DIAGNOSTICS是显式收敛附加修订职责：前者仅报告准确旧问题且replacement为null，后者correctionRequests必须为空；旧FULL_REVISION保持原分派。不能把该职责改变叫无损压缩，更不能让P10从REPORT_ONLY自动造replacement。后继二层具名PATCH是另一显式合同，其采用与作者单独核对。

具体定义须贯穿后续关系、属性、规则、量和指标；仅输出三个正确名字但关系接“通用单据”，仍未达到具体建模目标。同样，尚未取得后续回答是执行/前置问题，不能算模型已读后泛化。实际流程片段可保留，不能把共享保存方法、可选来源或可选校验写成业务必经全序。

二层归一、关系解释、明细投影及所有附属内容的语义要求由[layered-architecture§10](layered-architecture.md#10-第二层生产算法与业务图的完整语义合同)拥有；新补丁的原答作者、前像及采用由[补读合同](reviewed-supplement-contract.md)拥有，不新增另一套响应版本或自动语义判定器。

## 16. 多主体逐关系归属（本轮已批准目标，准备路径有限验证，消费未完成）

本节落实生产整改的准确端点目标，旧§10四kind v1读写保持。只在显式scoped input-v2／fingerprint-v3协议下启用新的REFERENCE和BUSINESS_BINDING response-v2；LOCAL、COMPUTATION响应保持v1。不得用旧uniqueCurrent门、实体名称或后台用途替代模型在固定上下文内的准确选择。代码接通前仍拒绝新协议派发，不把设计写入当成已支持。

**固定候选。** 一个真实用途可有多个具体实体。Assembler从固定owner／candidate LOCAL的全部`BUSINESS_ENTITY`／`SUBTYPE`定义登记准确typed ref及所属用途、原角色、证据和valid／pending性质，不能只按`CURRENT`角色筛选。角色是原回答的线索，不是排他槽；以现有`modelingKind`区分：`BUSINESS_ROLE`／`GENERAL_SUPPORT`不作具体端点；`role`只保留原值，不借角色标签推断具体业务是否正确，业务泛化仍须语义核对。SOURCE仍是固定`sourceObservations/<selectionKey>`观察，不要求运行时实例编号。完整首轮原答只发送一次，另附小型地址目录；不产生实体全排列或新增导航调用。

**REFERENCE来源选择。** `fixedComparisons`每个既定comparison保存`selectedSource`、candidateKey／selectionKey以及`candidateDefinitions`、`currentDefinitions`的有限catalog键。响应`comparisons.<key>`封闭为`{sourceMatches,bindings,correctionRequests}`：sourceMatches按候选具体定义键逐一给YES／NO／UNRESOLVED及原有理由、依据和边界；bindings为零或多条`{sourceEntityKey,currentEntityKey,relation,reference,handoff,sourceEffects}`。sourceEntityKey必须是本comparison得到YES的候选；currentEntityKey来自本owner用途。relation准确两端必须等于选出的具体定义集合，字段引用方向与业务推进方向分别核对。关系路径为`/comparisons/<key>/bindings/<index>/relation`，继续使用`relations`类别。未决可无绑定，不能把来源实体与当前实体是否同型当成来源匹配。

用于成立绑定的YES来源匹配须有该比较自己的有效原文，空数组不能支持该绑定。`reference.holderSide`若为CURRENT，已解析的`targetIdentity`必须属于该绑定SOURCE；若为SOURCE，则必须属于该绑定CURRENT。身份属于另一条绑定中合法实体也不能通用放行；尚未解析的身份保留其原未决性质，不强迫补造标识。错身份只隔离相应reference及真实依赖；身份自身依据失效也沿已登记依赖隔离reference，不删除独立正确relation和细节。

**REFERENCE一般联系。** 保留recipe准确的PAGE_OPERATION leftUseRef／rightUseRef／pairKey和原技术成员门；每侧附该用途全部具体定义。`linkResults.<pairKey>`封闭为`{state,evidence,gaps,bindings,correctionRequests}`，state为HAS_BINDINGS／NO_LINK／UNRESOLVED；每条binding为`{leftEntityKey,rightEntityKey,relation,linkAssessment}`。NO_LINK必须零绑定。页面固定对不能换成同entry后台用途，旧没有页面固定对的技术recipe仍走其准确历史路径。

同一binding的`linkAssessment.state=NO_LINK`与其关系成立相矛盾，须隔离该binding及其真实依赖，不能仅因根state为HAS_BINDINGS而接受；其他独立绑定及细节保持。程序检查这种显式矛盾，不由结构合法推导业务必然成立。

**细节的归属。** R根`entityDetails`按本任务固定两侧具体定义的catalog键并集保存原有六类细节，键本身决定owner；SOURCE_SELECTION包括候选来源和当前用途两侧，GENERAL_LINK包括固定左右两侧。空数组表示没有新增该类细节，不强制重抄前置已有定义。不依靠唯一CURRENT或全局entity-1／entity-2。v2的`typeCorrespondences`固定为空，不借此开放新的SAME／ISOLATE正式采用，也不按同名合并。独立细节不因另一条关系未决被删除。

**BUSINESS_BINDING。** 输入保留准确contextKey和完整真实前置一次；新增`availableBindings`有限目录，只包含本comparison／pair在R的validReferences中实际存在的`relations`路径及已核两端。输出`bindingResults`与目录具有相同固定键，每项为`{bindingRef,quantityFamilies,comparisons,stateEffects,correctionRequests}`；bindingRef由Schema固定为相应R记录。五量族及SOURCE／CURRENT或LEFT／RIGHT ownerSlot均只在该binding内解释。每条基础量、规则、状态和派生指标依赖准确R绑定和具体owner；坏绑定仅隔离自身及真实后继。目录可为空并明确缺口，不补造关系。

`availableBindings.<bindingKey>`封闭为`{relationRef:RelationRef,owners:{SOURCE:EntityRef,CURRENT:EntityRef}}`，一般联系则owners键恰为LEFT／RIGHT；场景只在已有`contextKey`保存一次。bindingKey由准确R relation路径稳定排序后生成，不依赖模型实体名或数组外的全局编号。B source-map保存相同`availableBindings`及程序侧`useFirstReferenceOrigins.<referenceTaskRef>={sourceKey,inputFingerprint,responseFingerprint,sourceMapSha256}`，不复制R原答。模型输出的bindingRef是该项relationRef，不能换成同任务的另一条合法关系。所有基础量地址位于`/bindingResults/<bindingKey>/quantityFamilies/<family>/measures/<index>`，比较、状态等同理保留bindingKey前缀；当前合法引用须核同一binding，不能以另一个场景的量补位。

**R到B的程序交接。** 五字段`OntologyUsePrerequisites.Snapshot`及其模型输入表示保持不变；新B准备另从同一次已核R outcome取得小型程序侧端点证明。证明只保留R任务、sourceKey、真实输入／回答指纹、原source-map摘要及`useFirstEntityCatalog`、`useFirstEndpointCatalog`两份有限目录，不复制R正文、整张source-map或另一份原答。构造时核Snapshot与实际R outcome的身份、回答及有效地址一致；摘要只是原件定位，不能把调用者自填摘要当来源证明。B按自己recipe的准确R任务和comparison／pair读取有效关系，核所选SOURCE观察及YES决定、或固定PAGE_OPERATION左右用途，再对照原LOCAL具体定义恢复每条绑定的两端。两端在同一个LOCAL时，模型角色不能按任务号、业务名称或关系方向猜测；程序签发的`entity-*`别名仍须按原LOCAL已核具体定义目录顺序及跨场景去重规则独立重算，不能只比定义集合后相信可重签R目录自述的别名分配。缺少或不一致的端点证明按具名前置缺口阻断该B准备，不能转成空目录或NO_LINK。P10及fresh Reader须从完整已保存R source-map、R／L原记录独立重建同一有限投影，核对B保存的`availableBindings`和R来源标识。此交接不新增模型轮次或实体组合任务。

**已发布R的前置桥。** 同run沿已有私有JobOutcome建立有限端点目录；跨run必须使用已核Reader返回的PublishedOutcome建立等价目录，不能捏造private preparedSnapshot。新增`withPublishedReferenceEndpointProofs(List<Snapshot>, List<OntologyUsePublishedOutcome>)`只核实际typed回答、原诊断、validReferences、来源图和真实输入／回答指纹，并从实际sourceMap计算摘要；仍不复制正文或另一份回答。公开产物真实性由其拥有的Reader先核，新工厂本身不是receipt读取器。两种入口在相同实际R内容下产生相同B材料和身份。新接口已显式编译、3项直接检查通过，有限独审无C/I：完整B材料、来源图、组织回执、Schema及指纹等价，局部失效R兄弟不触发整份丢弃；重复、诊断／有效引用不符、缺回答及错误版本拒绝，同源身份在Factory再核。测试最后一项曾误取其他comparison的首条关系，现按实际B场景订正，未据此修改生产。正式Runtime消费仍另验，不以本接口充当publication认证。

**固定来源观察的候选连续性。** SOURCE B的contextKey额外保留程序已核的selectionKey及selectedSource准确地址（仅一次，不复制正文）。即使所选场景没有有效关系、目录为空，原LOCAL观察因局部引文问题处于pending时仍保留在pendingReadingCandidates；不放进validReferenceCatalog，不据此生成业务关系。Wire只准这处固定选择且确为真实LOCAL的pending观察，不能任意追加别的LOCAL来源。SOURCE B声明useRefs必须与Planner实际闭包精确一致：候选用途、当前用途、原R的selectionUseRef，以及本B已声明COMPUTATION依赖所带用途的去重并集。后两类是选择／计算技术上下文，不能当作额外关系端点。只要求前两项的窄修已被原5项B正控证伪；不修改Planner、任务身份、395职责或旧测试来迎合错误校验。依赖任务核对不能替代用途成员核对。旧B v1与GENERAL无此新增来源字段。两项真实反例与原5项B准备正控现均通过；初版误用两端用途集合导致的3项旧正控失败已按实际Planner闭包修复，未改旧测试或任务生成。有限独审已确认原两项P2关闭且无新C/I；此结论仅限准备，不代表正式R/B已执行。

**跨run前置身份。** 新R/B的正式准备使用显式重载，另收现有公开`OntologyRunInputs.PrerequisiteRun`的已排序完整列表。每项准确绑定实际run、publication、sourceKey、useManifest摘要及该publication的真实outcome任务集合摘要；Factory核形状、顺序、同源及manifest一致，实际Reader核来源。这份有限目录进入v3请求指纹的`scope.prerequisiteRuns`，不复制进模型正文，不以目录本身替代真实首轮回答。旧无此参数的准备入口保留空列表的准确历史身份；旧LOCAL/C请求也保持。新增前置、更换publication或摘要漂移会改变新请求身份并在正式重开前检拒绝未授权漂移。批次多kind标识只用于冻结调度分派，每个模型请求仍绑定本任务真实C-v1/R-v2/B-v2协议。该重载与共同编码已显式编译，3项直接检查及B消费6项通过：空目录沿用旧指纹，来源publication变化仅改请求身份，不改模型正文。Runtime真实读取与实际消费另验，不能由此宣称接线已完成。

**程序检查及保存。** Schema复用现有叶、typed ref和共享`$defs`，不按实体组合生成分支；程序再核固定观察、候选归属、YES决定、两端、场景和依赖。R／B的新准确路径须同时进入前置record目录、source-map、Validator、P10、published outcome、fresh Reader和图。P10按相同recipe与原LOCAL重建有限目录，不重新走uniqueCurrent、按名definitionPair或重选BACKEND_OPERATION。旧v1严格按其原路径读取；未知ID、错kind、额外固定comparison和篡改source-map拒绝。结构合法不等于业务成立，候选不自动准入。

**采用依赖与计算原件。** SOURCE关系必须依赖固定选择的原LOCAL观察。观察处于pending可以继续阅读，但它未获采用时，关系及实际B后继不能绕过依赖闭包进入正式业务图；独立根级实体细节不因此删除。独立R-v2关系及根级entityDetails在接受前，须核实际R source-map的sourceKey与输入manifest的sourceKey精确一致；缺失、null或不同均拒绝。B的来源标识须同时核实际R source-map的sourceKey、manifest及保存的origin，重新计算一个摘要不能掩盖来源键漂移。独立R的这一有限来源检查经真实外国来源键反例及修后9项内核直接检查通过，有限Sol复审无新增Critical／Important；其中同LOCAL双角色正控使用native Planner真实R及准确candidate的B，确认SOURCE/CURRENT仍各自明确，不代表完整语义正确或已有395数据受损。新v2派生指标的采用对照实际validationPointer下的原计算，完整核同family、operator、boundaries、各typed引用、source身份、性质及programId；沿用Publisher的同一ID算法，不只核引用合法。消费者核的是尚未加审阅展示层的原目录，不能把后续展示状态当计算原件。这三项有真实反例及修后7项有限内核通过、独立复审关闭原三项缺口且无新C/I；旧P10五项控制随后通过。固定PAGE_OPERATION的NO_LINK另有1项所有权检查通过：待核LOCAL定义仍可准确定位，实际valid目录不被扩充，缺有效owner时依赖闭包拒绝采用，不把所有权可定位写成业务已审。该PAGE NO_LINK检查不证明有正向GENERAL业务关系；同LOCAL双角色另由上述真实候选内核正控覆盖，正式发布与fresh Reader仍分别验收。

B的机械检查直接使用真实`bindingResults`记录路径，不伪造v1回答或丢掉前缀后重新验证。比较清单、五量族和指标派生逐binding处理；一个清单错序不能压掉另一binding的合法指标。当前量及公式的本任务量引用限同一binding，C中的合法共享计算仍可引用。阶段／覆盖、数量类别、基准／累计角色、单位与粒度检查复用已有有限规则。owner从该binding的`availableBindings.owners`取，不回退到全局entity-1／entity-2；派生指标保留准确bindingRef、comparisonRef、measureRefs和ownerRefs，性质仍为分析候选。Validator核实际输入与程序侧有限目录一致、所依赖R记录仍有效及两端基本约束；准确R别名及来源角色的独立复核由持有完整R source-map的P10／fresh Reader完成，不能以单个摘要冒充原件。

**直接验收目标。** 同用途多实体及错角色标签不再整体阻断；错误来源观察、跨用途端点及GENERAL替代仅隔离坏绑定；固定页面对不漂移；同场景两绑定的量和指标分别归属；脚本Provider→正式保存→新进程Reader→目录／图保留准确地址与来源。旧LOCAL／C及R／B v1保持。每项新Schema实测字节，不接受先前约147KB的分支膨胀回归；本节没有新增模型轮次，实际逻辑任务仍由原范围规则生成。

**混合目录发布当前实现。** 对默认 `readingKind=null` 且所选最终范围含 R 或 B 的阶段，Publisher 按真实 C/R/B 任务生成 `MIXED_CATALOG`、排序后的 native `stageKinds` 及对应 admission scope；LOCAL 来自重新打开并核验的前置发布，同次 R/C 是当前发布拥有的结果。B 的端点载体从实际依赖快照和本次 R outcome 重建，再绑定其准备和结果；不可用前置只阻断实际依赖任务。根任务已在真实混合 CLI 脚本分派后安装五文件，原 fresh Reader 因单 kind 字段门禁拒绝。当前 Reader 已按混合 profile 增加四处字段、范围和 admission 绑定的重算，并先核同次 C/R 再以真实 LOCAL 与同次结果校验 B；根任务以现四个消费者的保存类路径实际运行默认混合 CLI，确认 C/R/B 派发、五文件 v4 安装和 fresh Reader 完整 selector 1/1 通过（`W/diagnostics/mixed-current-reader-corrected-navigation`）；当前新启动的正常速度身份也经同一真实混合 CLI／v4 五件／fresh Reader selector 1/1 验证（`W/verification/scoped-mixed-normal-runtime-provider-save-fresh-reader-green`）。跨 LOCAL 的联合重签反例经私有准确栈确认由现有原R回答别名到角色目录门拒绝；这不等于395用途语义已审。

**当前有限事实。** 同 LOCAL 的 R+B 别名与 owner 联合重签反例已由根任务取得真实行为 RED；Reader 的同 LOCAL 数字别名顺序窄修已通过两个直接 selector 2/2；正常速度 Sol 复审提出的跨 LOCAL 别名换位推断已经用独立真实L/C/R/B出版物检验：伪R独立fresh Reader通过、同R各B的origin/hash与五件重签闭合，伪B在`verifyBusinessBindings`由原R回答alias无法命中固定角色成员目录而拒绝（`W/diagnostics/cross-local-key-rename-origin-closed-final-gate`）；保key换value则由LOCAL成员集合拒绝。因此此额外推断已撤回，无跨LOCAL生产补丁，B有限工程身份门可接受，不扩大到全体业务语义。新R准备、Schema/提示、两侧细节并集、地址目录及记录级Validator已通过12项直接检查；YES空依据、目标身份归属、GENERAL内部NO_LINK矛盾、失效身份依赖已有真实反例修复及有限独审。旧v1的22项控制在最后一行v2修复前通过。三个中性R夹具当时的Schema分别34896、36601、28558字节，完整可见输入54846、68501、46957字节；这是小夹具实测，不是业务请求或系统上限。B准备5项与后来固定SOURCE观察pending、准确selection/C用途闭包2项反例合计7项通过，有限独审关闭两项P2。B消费6项通过，仅POST_SAVE_AGGREGATE中性量族实际有量，其他四族NOT_FOUND；旧P07的15项与Rv2的4+3项随后复核通过，有限独审无C/I。跨binding公式操作数及失效prior R已有两项新增直接回归，与原六项合计8/8通过，无生产修改：另一绑定的量不能充当本绑定公式输入；完整R回答仍在但该关系已不在validReferences时，其B事实隔离，正确兄弟量和指标保持。这是已有机械规则的回归覆盖，不扩大为全部量族或业务语义通过。早期中性B样本Schema47956字节、完整可见输入120736字节是新增固定来源位置字段前的历史测量，不作当前上限。P10新R/B准确归属与Publisher保留指标bindingRef及来源／指标保护已显式编译，最新9项有限内核检查全部通过，有限独审无新增Critical／Important，旧P10五项控制此前通过；GENERAL固定页面仅NO_LINK归属／pending依赖闭合1项，同LOCAL双角色已由native Planner真实候选正控覆盖，均不扩大为正式Runtime或语义准入。根级entityDetails由全局具体定义和仍有效场景支持时，不能因一条场景关系错误删除；真正全局alias错配隔离相关细节。R-only 与 B-only 的有限正式 Runtime、Store 安装及 fresh Reader 正控已有记录；同LOCAL联合篡改修复与默认混合真实脚本链均有直接核验；任务级公开查询、失败后状态、全范围业务语义仍待验证。
