# 补读、核对与具名采用合同

## 目的和边界

新增的显示别名、内容分组、引用已有定义及说明字段隔离由[业务视图推导§四—§七](business-view-derivation.md)规定，**仍属待实施目标**。当前本合同的正式决定依旧只接受ADD_RECORD，内部applyWire支持其它操作不构成对外放行。未来每种操作要用准确前像、作者和范围经同一验证／采用／保存／Reader／投影链；不能将实验changes.json直接塞进宽内核绕过本合同。

PROGRAM、真实模型原答、有限源码审阅与历史展示分别留血缘；导入已核历史决定不等于程序自动判业务正确。已采用的局部范围与旧未采用提案分开交给下一次阅读，所有正确兄弟及旧原答保持；新补答菜单默认未派发，不因其存在自动启动模型或刷新预算。

让已有本体在缺少数量、条件或实际动作结果时，可以定向补读、保存模型建议、核对原文，再采用准确的局部记录。补读不重新识别全部入口，也不因一条错误删除独立正确结果。

复用正式refinement入口、SourceReader、Provider、任务池、private journal、Overlay、Publisher、ArtifactReader及Renderer。保持原公共Agent方法、八步骤及现有v3产物；不增加业务名称分支、分析器或另一套运行框架。下述来源和前像检查属于程序职责，业务含义的审定仍须单列，不能把Schema通过当成业务正确。

## 输入及准确基线

私有`ontology-refinement-plan-v2`保留v1字段，只增加`reviewedSupplement`，值为null或`{path,sha256}`，冻结为config-v10。显式记录纠正使用plan-v3/config-v11，增加`recordCorrectionPolicy:{path,sha256}`；policy-v1严格保留记录身份、有限配方、必要源码子集和真实历史。policy-v2不改变稳定身份、任务锚、原前像身份、三轮账本、plan-v3/config-v11或既有PATCH schema，只在冻结配方中一致的原候选上允许有限的已有对象子字段锁。各版本精确分派，v9/v10不自动升级或接受新计划。原有scope、任务、预算、Provider和模型配置继续生效。

审定包`ontology-reviewed-supplement-v1`有以下封闭顶层字段：

- `baselineSha256`、`sourceBasisKey`：准确目录内容与冻结源码身份。
- `readings`、`rawCaptures`：实际历史ReadingResult及完整原始回答捕获，按taskKey绑定。
- `verifiedSourceReceipts`：物理文件、SHA、UTF-16起点和长度、连续引文、同源身份。
- `decisions`：有限ADD_RECORD决定；保存审定前像、准确原答位置、采用后像、理由和依据。
- `businessScopes`、`relationBindings`：显示用途及关系到量、指标、规则、影响的显式地址。
- `receipt`：已有正式基线引用、真实保存日志的身份和来源核对说明。

`receipt.baselineCatalogCheckpoint`若存在，必须由既有ArtifactReader重开该准确正式v3结果，并核对sourceBasis、scope、baseCheckpoint和原答绑定。引用无效则拒绝，不能退回更早历史或仅修改摘要来对齐。未提供此元数据的历史审定包继续已有历史重建分支。

输入中的`receipt.savedReadings`逐项保存taskKey、priorRunId、inputFingerprint、outcomeSha256、rawSha256。正式CLI从同一已配置private journal重开真实outcome和raw，核对全部值及原始回答字节；仅让包内response与另一份包内raw自洽不够。

## 程序处理及输出

`OntologyReviewedSupplement.verify(package, baseline, sourceTexts)`保留历史调用，先检查封闭合同、准确基线、实际原答、前像位置及源码见证，生成typed审定对象。具备纠正策略的调用使用`verify(package, baseline, sourceTexts, policy)`：有真实PATCH时，已认证`reviewBefore`必须以来源、原任务、kind、记录key/path及原前像精确匹配一个登记目标，并复用纠正审计的合成后像锁检查；无PATCH但匹配一项或多项登记目标的Agent审定ADD，逐个登记锁位置比较完整采用后像（包括字段删除）；无PATCH且没有匹配登记目标的Agent ADD仍按历史审定合同处理；真实PATCH无匹配或多匹配不能绕过保护。锁变化以稳定`LOCK`诊断拒绝。policy-v1历史锁路径可按数组下标读取；policy-v2仍只接受对象路径，拒绝数组下标或通配遍历。已有runtime策略绑定分支在无policy时保留三参数历史校验，有policy时调用四参数重载；它先对准确历史基线应用审定包，再追加本次新模型候选，顺序不能颠倒，否则新增草稿会改变审定绑定的基线摘要。

非空`reviewBefore`必须由`readingTaskKey`及`readingRecordPath=/response/类别/位置`准确定位，逐值相等；无前像的新增必须明确为null。正文范围相对已经切出的阅读块计算，不能再叠加文件偏移。物理`sourceRef`是`path#UTF16起点`，与单次模型输入的J_BASE等局部别名分开。全部采用后像中的嵌套引文都必须来自其实际发送块；模型修改不能凭空增加材料。

来源标识还须区分作用域：`sourceBasisKey`及`task.sourceMenu[].sourceKey`绑定冻结来源身份；采用后像的`{sourceKey,quote}`则引用本次实际发送块的局部`shortKey`。后者必须命中`PreparedRead`发送的`sources[].blocks[].sourceKey`及其正文，不能填入全局来源身份，即使引文文本碰巧相同也不能替代。测试与生产都按真实准备结果取该局部地址，不按变量名字猜含义。

采用经过既有有限Overlay内核；受支持类别的无效新增保存拒绝诊断，正确兄弟记录保留。审定`links` ADD的canonical桥要求`from`和`to`均存在、为非空白文本且引用已登记对象，再以原类别执行既有引用检查，以canonical `relations`地址检查重复并插入准确后像；不完整或无效端点逐决定拒绝，正确审定的兄弟记录保留。已接受决定保留原`targetKind`、原答位置和`reviewBefore`，`projectionData.supplementRefinementMappings`另记录原答位置、原前像摘要及`relations`目标；没有原位置或前像时对应值为null。旧`applyWire`仍保留原有顶层`links`语义。审定独立`properties` ADD在typed根构造前逐条以`UNREPRESENTABLE_EFFECTIVE_CATEGORY`拒绝，独立正确兄弟保留；已有对象的嵌套properties和经授权的PATCH仍保留。已贯通类别的Publisher将审定回执、原文见证及采用血缘写入正式source-map和coverage，正式目录及新原答由现有Reader重开；审定links映射已通过同P09基准的实际v3发布及独立句柄Reader正控；新版本Runtime及全范围业务语义仍分别验收。正式准入仍单独保存；这些情况不证明现有53条量／指标／规则／影响补充受损。

ReadingProjection仅按`relationBindings`的准确relationKey和recordRefs装配关系详情，在投影副本中展示相关量、指标、规则及影响。旧canonical关系逐值保持，不按名称、相同owner或共表猜测场景，不由网页私有补丁填充业务。

**审定ADD的有限引用保护：** Overlay在既有非ADD决定之后，以有效目录和全部已解析、受支持的同批ADD建立`(category,key)`地址视图。当前`owners`指向对象，受支持的`targets`在对象／动作中唯一解析，当前指标的`formula.operands[].key`在量／指标中唯一解析；跨类别同key以`AMBIGUOUS_OPERAND_REFERENCE`拒绝。地址视图用于判断唯一性，实际引用仍要求目标已物化；准确后置依赖通过既有有限迭代等待，未能物化则拒绝依赖者。同类别重复ADD均拒绝，不能由入库顺序选胜者。拒绝保留原决定索引，独立正确兄弟仍可采用。

旧`ownerRef`、类别专属复数归属及顶层`operands`／`operandKinds`的纯旧形态继续走历史检查，不强制套当前BUILD Schema；任何类别的当前`owners`与旧`ownerRef`或`appliesTo`并存、当前公式与旧`appliesTo`或旧操作数并存等混形拒绝。检查只覆盖登记的有限引用字段及受支持的嵌套关系／动作，不解析公式语义，不证明业务口径或关系真实；`applyWire`的非审定路径不变。当前规则归属、指标公式、后置批内依赖、跨类别裸key歧义及两项混形反例已由ReviewedSupplement 22/22、Overlay 17/17直接类和Overlay编译核验；scoped复审关闭已发现的混形问题，也不证明原53条补充有错。

同一P09来源基准及检查点的合成可信源正控已覆盖审定`links`关系的`verify`→`apply`→正式v3 Publisher→关闭写入句柄后新句柄Reader重开。重开后的`relations`、原有对象和关系、原决定、来源receipt／映射／reading的规范JSON字节，以及原有与新增原答均守恒。可信源测试文档取自该P09已保存`bodyOrigins.range.text`和路径，并与P03中性源码夹具精确匹配；该测试没有独立重开Prepared SourceArchive，也没有验证正式CLI、新进程来源门或关系详情展示。

**当前未完成项：** verify继续整包严格核身份／来源／前像／作者；通过不表示每个after都可采用。正式CLI的独立源库存重开、新进程Reader及关系详情同验仍待后续工作；AUD-14终态失败问题也仍开放。不能吞掉来源错误，也不开放新SAME。见[复审AUD-04／15](../../reviews/evidence-ontology-three-phase-reaudit-20261025.md)。

## 模型局部纠正及作者区分

新纠正复用已有PATCH：输入是真实错误记录、具名问题、允许变化字段、前像摘要和必要同源源码。不发送Agent已审正确后像，不改变其他实体或关系。模型请求、Schema、原答、诊断和实际大小先进入原有journal；提案未审定前不直接替换已采用结果。

纠正任务必须固定本次要解释的用途和具体源码使用位置。错误草稿、旧记录编号和名称不能充当正确业务口径的依据；相邻两个合法计算尤其需要用实际赋值／调用位置分别定位。问题数据中可给出已登记sourceKey及其准确连续源码锚，保留完整方法与依赖供核对；这是定位要求，不是预填正确业务后像。已经核对正确的归属、端点等字段不再授权重写，白名单只放有错误的字段。policy-v1保留原规则：锁路径的顶层字段不得与允许替换字段重叠，但锁路径本身可继续深入数组，按Jackson `JsonNode.at`定位。policy-v2可同时锁定不允许替换的顶层字段（如`/owners`）及允许字段下冻结原对象已有的子字段（如`/businessUnit/symbol`）；父锁`/businessUnit`仍与允许替换冲突而拒绝。v2的JSON Pointer只接受严格`~0`/`~1`转义、已有对象子字段；不接受不存在子字段、穿越数组的索引或通配遍历。数组只能作为v2锁路径终点，并按整个数组比较。当前程序证明来源、PATCH作者及机械字段不变性；业务目标是否对应仍由具名原文审定单独确认，不能因为引文真实或机械接受就认定引用了正确的业务量。

PATCH 的封闭 `patch` 对象要求 `support` 及任务 `allowedFields` 中的每一个字段，仍拒绝额外字段；因此新请求的 schema 摘要会更新，但历史保存的请求和 schema 不被改写。

`MODEL_LOCAL_CORRECTION`采用决定分别记录：

- `readingTaskKey/readingRecordPath`定位旧错误记录。
- `evidenceReadingTaskKey`定位实际新回答及补读材料。
- `correctionRecordPath=/response/patch`定位真实PATCH；BUILD则是准确新记录位置。

程序把真实旧记录和实际允许字段补丁机械合成definition，并要求facet.definition逐值相等。采用后像的业务值也须与该definition相等，只允许程序生成自己的canonical记录地址。不能只写一个“模型纠正”标记，再把人工正确业务内容塞入同一记录。

Agent审定、模型候选、实际模型纠正、程序生成地址分别保存。原文引用、前像和作者一致性通过仍不等于业务正确；阶段、单位、范围、条件和真实调用路径另行核对。显式记录策略现可把准确对应的原结果或旧答、机械问题、必要同源范围及实际上一答，交给后继PATCH；每稳定记录总共最多三次物理启动，已核历史计入，不是原答后再追加三次。稳定记录账本跨重开、任务名及计划名保持，旧历史不重复采用，正确兄弟保留。它不自动发现全部业务缺口，也不自动审定业务含义。具体接口及实物见[记录纠正薄实验](record-correction-loop-experiment.md)。

每次真实预约另存不可变origin，重开先按真实run/task/fingerprint核对前一轮started及outcome。机械合格不追加；未知终态或旧占用无origin不猜测重试；明确失败才使用剩余额度。历史审计不受“次数已满”限制，问题须带原任务和轮次；最新有效结果与业务采用状态分开。该机制的[正式有限验收](record-correction-loop-delivery-20261024.md)已保留原53采用决定和1006原答，零新增业务启动。审计从不可变原前像复制，再仅以实际PATCH出现的顶层记录字段替换而得到有效后像；未出现字段保持不变，`support`除非自身受锁否则不参与PATCH锁比较。正式采用在相同锁位置同时核对该机械有效后像和完整`decision.after`，因此替换父对象删除受锁子字段或在采用后像手改受锁子字段都会拒绝，提供受锁子字段原值的兄弟字段修改可以继续审计。这个共享机械检查不生成模型后像、不开放SAME/ISOLATE或非ADD采用，也不自动采用未审补丁。

## 直接验证和当前范围

直接用例覆盖：错误前像、原文范围、嵌套引文、悬空量依赖、实际PATCH作者一致性、独立正确结果保留、明确关系绑定、旧版本及新版本空审定包执行。真实验收另检查发布、独立进程重开、关系抽屉和真实Luna纠正，不能用scripted回放代替真实模型能力结论。

本次只验证三个已批准场景，不重跑395项。计划、实物路径、真实调用数与逐项结论见[正式接入计划](../../plans/evidence-ontology-supplement-formal-integration.md)及[正式交付记录](reviewed-supplement-formal-delivery-20261023.md)。全量自动发现缺口、自动语义审定和全局内存优化不属于本次完成范围。

## 生产记录闭环的字段、状态与实际消费者

本节拥有[实验总设计K28–K34](experiment-design-consolidated.md)的生产细节，不再以实验文档为活跃协议。已有实现是`OntologyRecordCorrectionPolicy`、`OntologyRecordCorrectionLoop`以及原Refiner/Store/ConfiguredRuntime/PersistedExecutor；不新增公共Agent方法、独立纠正执行器或业务名称规则。

### 策略和真实材料

plan-v3的`recordCorrectionPolicy:{path,sha256}`绑定封闭policy-v1或policy-v2；根字段为`schemaVersion/sourceBasisKey/targets`。v1保持原有按锁路径顶层字段判定重叠的规则、Jackson `JsonNode.at`锁位定位和序列化；v2保留同一wire目标字段及稳定身份计算，只增加上述有限已有对象子字段锁验证。每个目标保存：

| 字段 | 生产含义 |
|---|---|
| stableIdentity、originalTaskKey | 冻结来源、真实原阅读、类别/记录定位和原前像摘要形成稳定身份；原任务锚定候选readingTaskKey，缺该面向时按实际taskRef核验，不能给自由字符串重置预算 |
| category、recordKey或recordPath | 指向准确原记录，key/path恰选一种，不由名称匹配 |
| originalPreimageSha256 | 各轮共同的原前像；上一坏PATCH不升级为新基线或新身份 |
| lockedFields、allowedPatchFields | 保护正确字段、限定本次修改；v1按锁路径顶层字段拒绝与允许替换字段重叠，锁位仍可深入数组；v2只允许冻结原对象中、允许顶层字段下的有限已有对象子字段锁，数组整值锁定 |
| recipes | 最多三份连续轮次配方，每份有round、taskTemplate、actualInput、sourceMap、requiredSourceBlocks及namedErrors |
| historicalAttempts | 按真实启动次序保存priorRunId/taskKey/inputFingerprint/outcomeSha256/rawSha256，最多三份；raw摘要针对实际捕获UTF-8，不是外层JSON文件 |

必要源码是子集，不要求把库存全部发出。Material以现有冻结SourceReader验证物理字节和范围；registered block、sourceMenu选择与实际请求逐项核对。程序只向模型投影业务相关正文、必要目录和具名错误，完整Task/配置/物理来源保存在私有元数据。找不到已声明必需源码时零Provider，不用后补正文追认旧回答当时拥有依据。

### 发现、补文与稳定记录三次总启动

Loop按可准确对应的原结果、旧真实回答和本轮PATCH发现连续引文、锁定字段及结构问题；业务目标错配可登记明确源码使用位置，但程序不自动证明量/单位含义。先查实际发送块和同源父范围，再按已登记locator从Reader补文。下一轮保存并携准确JSON位置、错误引文/字段及实际上一坏补丁，明确其为不可信草稿；原前像与未授权兄弟保持。

`OntologyBusinessRefiner.execute`在精确复用之后、真实Provider预约点调用Store的稳定记录与父预算预约；历史经真实outcome/raw/指纹验证后幂等导入，不重复计入父计划。每稳定记录最多三次物理启动，失败启动计数，并受原400启动/6并发限制；旧实验“初答后三次”不迁入此额度。历史满额仍审计，不因为不能继续调用就不检查错误。

每次新预约写不可变`ontology-refinement-record-origin-v1`，指向真实run/task/inputFingerprint；保留旧v1计数事件。重开通过origin核started、终态、实际请求/原答和来源，不能只用occupiedSlots推下一轮：

| 观测／状态 | 后继行为 |
|---|---|
| 尚无占用、材料及策略可准备 | PENDING，准备第一轮，不代表已经Provider启动 |
| 前轮机械合格 | AWAITING_REVIEW，不追加；此机械状态不能撤销已存在的语义采用 |
| 已占用但origin缺失/无确定终态 | UNRESOLVED_TERMINAL等具名未决，不猜测重试 |
| 已结束且有明确机械失败、额度未满 | 携实际失败准备下一轮，保持同一记录身份 |
| 已满三次且仍坏 | EXHAUSTED_REPLAY_ONLY，无第四次；保存原答和诊断 |
| 来源、账本或历史回执不符 | 具名拒绝/未决，仅阻断受影响目标，不把它误报成模型业务能力 |

占用额度、已观察到的调用终态和语义采用是不同事实。实际回执保存countedPhysicalStarts、occupiedAttemptSlots及nextRound，最终调用数仍以真实start/outcome对账；历史问题带原task/round，不能当当前新业务错误。某轮nextRound为0时不可再索引配方，避免满额被误报缺源码。

### 采用、发布和不变性

新PATCH先由原Overlay保留为提案，不因Schema/引文通过自动覆盖正式记录。实际模型作者须能用真实旧前像与实际允许PATCH机械合成definition，且与采用后像逐值一致；同一有效后像检查同时用于纠正审计与policy-aware正式采用。Agent原文审定仍单列，程序只生成地址/映射，不能把手填after叫模型纠正。

`PersistedOntologyRunExecutor`在同一有界分支驱动begin/advance和原Refiner，最新结果由原Publisher保存；旧历史只审计，不重复overlay已采用PATCH。正式机制不依赖实验脚本。新进程Reader核五文件、来源与raw并重建当前结构，Renderer只用显式relationBindings展示附属量/规则/指标，不按owner猜关系归属。

验收必须包含：真实错引、合法引文却错目标位置、已锁owners、缺依赖但库存存在、三次坏答终止、成功后跨run不重试、真实预约后终态不明不重试、删历史清单/改计划名不重获额度、无origin旧槽拒绝推测、原53补充/1006原答和正确兄弟守恒。隔离scripted可证明控制，但不能说Luna新识别正确；真实模型语义仍以原答与具名原文审定为依据。
