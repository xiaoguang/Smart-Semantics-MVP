# 阅读准备取证、悬置运行收口与空绑定保护

## 目标、依据和当前成熟度

本设计是[原真实端到端计划](../../plans/frozen-source-real-e2e-unblocking.md)的前置子设计。依据[零模型核查](../../reviews/frozen-source-continuation-eligibility-audit-20261109.md)，先取得未启动关系任务的准确准备结果，再安全结束已中断的运行、阻止普通批次空绑定派发，最后计算有限补读和独立核对预算。**真实来源/控制指纹及43项准备已通过；43项均为原Provider字符门阻断。普通空B正式发布及独立重开的隔离工程门已通过；真实悬置运行未收口、完整预算未闭合，不授权新的模型调用。**

框架处理的是准确run、任务、冻结配置和依赖，不识别本例业务名称或固定数量。43、57、123、9及407均为本次真实回归夹具，不能进入生产规则。

现有能力与缺口分开：

- Factory、Assembler和只读REFERENCE准备入口已接通；真实控制样本和43项旧规则准备已通过。当前只读入口已有限覆盖原范围REFERENCE／COMPUTATION／BUSINESS_BINDING及准确依赖；本轮真实75目标完成并复用旧43回执。新的模型表示未在此重做预览，不把旧规则回执变成新请求。
- TaskExecutor的准确保存结果只读入口已实现，复用原指纹、raw和报告重核及未知STARTED拒绝；不另写认证。
- Runtime已有FAILED运行的saved-only恢复。本轮已接显式收口及共用操作锁；真实原命令／配置／run与工具会话退出已找到，但当前代码未接历史记录且精确OS字段仍缺，RUNNING尚不符合现有资格；`FileSystemAnalysisRunRegistry.transition`只核预期状态再原子替换文件，不是带原状态摘要的跨进程比较交换。
- 普通B的Executor、Reader及Publisher已接通同一空菜单证明，并通过隔离发布／新JVM；真实历史9份空回答及原额度保持。相同正式批次空B／非空B组合已由中性三入口夹具经正式发布与新JVM读取通过；不外推为全部业务语义正确。
- 新模型表示和共享材料已有实现及零模型验证；不在本轮重做编码器、Planner、Store或Reader。

本轮采用现有准备链、JDK文件锁与已有预算核验、saved-only恢复。直接重启旧命令会混淆历史与新启动；新建恢复状态机或部分目录发布格式超出需要，均不采用。

## 输入和保护对象

输入来自原run的正式请求、冻结配置、来源与清单、已发布LOCAL前置、私有started/outcome/raw及共享账本。上次审计JSON用于定位任务和预期结果，**不作为可执行资格证明**。

所有入口重新核run与请求摘要、Store及journal拥有者、sourceBasis/sourceKey、冻结配置、原范围、依赖和策略。不接受外部JSON的`verified=true`或审计状态代替认证。只能选原范围中的准确任务，查询不得扩展到技术邻居或重新生成背景任务图。

本例保护：四条修复、三对采用、七条组成事实、4,270份原件、历史失败、全部来源和原答、284次已用额度及稳定目标三次/已发生追加历史。前置记录的合同检查未全通过，不等于正文不存在；程序仍按原资格决定可读候选与可引用记录，不整体删除，也不扩大引用权限。

## 准备取证：只准备，不执行

### 准确的阅读输入

Runtime读取原请求和原冻结拥有者，复用现有上下文组装。仅选中的待核关系任务生成完整请求；原全范围摘要仍来自原范围，**不能把43项查询子集当成原407项执行范围重算请求指纹**。本例需要的84份LOCAL原结果按真实依赖认证；不恢复旧业务目录全链。

全局职责、公共正文、来源及逻辑摘要认证保留；只流式核必要全局值，不能声称完全不读取背景元数据。任务逐一准备、计量并释放，不常驻43份完整请求。旧格式如需一次完整冻结认证，必须单独计量并同次复用；路由小元数据不能冒充完整授权。已有共享拥有者只有经正式逻辑身份/物理身份验证后才能使用，不能仅凭normal25等测量报告替换旧冻结文件。若现有四文件接线不足以保持这些条件，先报告具体缺口，不重建大树缓存或扩写Codec。

历史取证固定使用原profile、提示、Schema、投影和验证规则。已实现的现行精简表示可另做`CURRENT_READINESS`预览，但必须独立标识规则及指纹；不能把新表示的成功写成旧请求原本可发送，也不能把旧原答写成读过补齐后的新材料。43项历史取证为必做，现行预览仅复用已有支持，不另加裁剪能力。

### 程序动作与输出

沿原Factory和Assembler处理一个任务，返回下列一种结果。没有Provider、任务池、预算预占、生命周期转换或业务发布的可达分支。

| 准备结果 | 必须保存的事实 | 允许的结论 |
|---|---|---|
| `READY_SAVED_TERMINAL` | 准确请求指纹、保存终态、raw/验证一致性 | 可供后续saved-only重新认证；不等于业务正确 |
| `READY_MISSING_OUTCOME` | 完整准备通过、准确指纹、没有保存outcome或started | 确实缺新回答；禁止补造阻断 |
| `UNCERTAIN_STARTED` | started存在但无可认证终态 | 禁止重发和自动收口恢复 |
| `BLOCKED_CAPACITY` | Factory原容量异常及全部计量、实际值和上限 | 当前准备到该容量门失败；不是token或历史首次失败原因的推断 |
| `BLOCKED_SOURCE_OR_DEPENDENCY` | 准确材料/依赖及原检查原因 | 只阻断受影响任务；不推成NO_LINK |
| `ERROR` | 安全定位、私有异常引用、未完成阶段 | 诊断未闭合，不能伪装成合法准备阻断 |

引用槽、固定候选、单侧或多用途等异常继续使用现有有限分类；未知异常不归为“缺证”。共享来源或配置错误在任务循环前拒绝；明确任务内错误可以逐项报告，保证其余独立取证结果可保存。

`ontology-use-preparation-audit`私有回执至少包含：

- 身份：runId、requestSha256、stateSha256AtRead、冻结引用/SHA、sourceBasis/sourceKey、原范围摘要、查询任务集合摘要、实现产物SHA。
- 任务：taskRef、kind、recipe逻辑摘要、准确依赖及其response/原件摘要、实际准备规则、结果和失败阶段。
- 请求：成功时的fingerprint、输入/Schema/提示摘要；容量异常在指纹生成前发生时fingerprint为空并注明阶段，不能补造一个指纹。
- 计量：正文、真实前置、组织信息、提示、Schema、完整可见UTF8、入口UTF16单位，以及命中门与上限。直接使用Factory已有`measurements`和`CapacityExceededException.preparationReceipt()`，不写第二套容量公式。
- 边界：Provider启动0、预算事件增量0、状态/原件前后摘要、读取/配方展开数量、耗时。完整源码和原答用准确引用，不在回执再嵌一份。

回执写入独立私有审计phase，内容寻址、不可覆盖；原模型job、冻结文件和状态不动。stdout只给安全结构化摘要与auditRef，不泄漏绝对私有路径、完整原答或异常栈。新进程可按准确auditRef查询，但查询保存回执不等于再次认证它仍可执行。共享认证失败时整份诊断未完成，尚未处理的成员标NOT_REACHED，不制造逐任务准备失败。

新取证未完成返回非零；准确保存回执的查询成功返回0，即使回执本身`complete=false`。查询完成、取证通过和恢复资格分别表达，不能用失败回执的状态冒充查询失败或恢复成功。

43项最终必须都有一条实际结果；11项原表示下界和32项未知只是审计参照，不是预填期望。Factory若先发现来源问题，保存真实首次失败阶段；若在容量门失败，保存完整实际计量。

<a id="interrupted-run-close"></a>

## 受保护收口：结束中断，不伪造成功

### 当前事实与目标接口

**完整launch／exit路径生产接线和隔离验收完成；原预核未消费历史工具记录，真实写状态分支未执行。** Runtime保留FAILED、未发布、scoped首轮的saved-only限制，新增显式收口、共用本地run操作锁及私有意图／结果／拒绝回执。隔离夹具已证明实际退出CLI拥有者可收口、幂等重复、saved-only发布和独立读取；不能据此写成真实旧运行已收口。[重新核查](../../reviews/historical-execution-evidence-reassessment-20261109.md)现已找到原命令／配置／run／工具退出对应；精确host／processStart仍缺，现有代码不接历史材料，所以RUNNING继续不动。后述历史接受与正常观察是待实施设计，不是已通过资格。

`inspect`只取证；显式收口只把已中断的准确RUNNING转换为FAILED，保留原run、原请求和全部私有结果。收口不派发、不重排队、不发布，也不意味着业务成功。saved-only仍是后续独立显式意图。

沿现有CLI接入；准确收据查询不恢复全库、不重新授予资格：

```text
execute-step --target ontology-catalog --run RUN
             --close-interrupted true --preparation-audit-ref AUDIT_REF
             --expected-state-sha256 SHA
             --closure-evidence ABSOLUTE_PRIVATE_DECLARATION --format json

execute-step --target ontology-catalog --run RUN
             --saved-outcomes-only true --format json
```

首批正例针对已有旧scoped CATALOG混合载体，包括旧首层验证配置、授权campaign配置及同源前端保存配置；完整冻结摘要再生规则不变。其他已支持读法保持，不因本次补丁宣称所有冻结形状都支持有界恢复。SINGLE、refinement、非本机拥有者不进入新增收口／有界分支。既有其他读取与saved-only格式按原合同保留，不宣称已经有界优化；选中本次有界分支后认证失败必须拒绝，不能退回旧大树放行。原公共Agent和公开输入输出不增加路径；`closure-evidence`与已有CLI计划文件一样只在配置适配层消费。

两个意图不能混用；收口拒绝时非零退出，原状态不动。收口操作成功可退出0，但JSON必须显示`operation=close-interrupted-run`、`lifecycleState=FAILED`、`businessPublicationCreated=false`，不能打印成功业务checkpoint。准确查询旧收据可以退出0，同时说明历史资格及当前状态不同。

### 收口证据的接受规则

私有声明仅列原记录的准确文件位置及SHA、期望run／状态／请求／冻结引用和原拥有者信息；不嵌源码或原答，不接受外部`verified=true`。使用已有有界私有JSON和文件声明核验，拒绝符号链接、路径逃逸、漂移、额外未支持字段；Runtime自身核验后才能产生内部资格值。文件路径不得进入公开JSON。

| 输入或情形 | 可接受的证明 | 判定与限制 |
|---|---|---|
| 原运行身份 | 原Store读取的run／requestRef、请求字节SHA、冻结ref／SHA、sourceBasis和原范围，与审计准确对应 | 任一不符拒绝；不能用43查询子集代替原完整范围 |
| 原拥有者与退出 | 原启动／执行记录能将准确run与命令／配置、主机及进程身份对应，退出观察引用同一执行；当前进程与拥有者检查可以完成 | 不要求历史机器签名；PID数值、一个布尔`processExited`或一段自然语言本身不足以通过 |
| 历史运维观察 | 原暂停收据、线程转储、request定位、退出日志等逐件核摘要和彼此对应，保留其作者和“观察”性质 | 可以作为运维证据；不能冒充源码或Provider认证。旧启动对应尚未核清时返回NEEDS_OWNER_CONFIRMATION，不能写FAILED |
| 活动、PID复用不明、权限不足、另一执行者、异地主机 | 明确现时观察或无法完成检查 | 分别拒绝或标OWNER_CHECK_UNAVAILABLE；不能把无法查看当成已退出 |
| 原因未知 | 已核清旧执行终止，但没有精确应用异常或OOM记录 | 不阻止运维收口；原异常原因继续UNKNOWN，不制造OOM或用户终止结论 |
| 已启动任务终态 | 原预算与原started／outcome／raw按旧核验规则对应，在途0，无未知STARTED | 缺未知终态拒绝收口；未启动但缺回答不阻止FAILED收口，却阻止完整saved-only发布 |

本例不只有退出观察与CLI线程栈：原工具完整命令、配置／run及会话完成事件也已找到。此前“原命令缺失”的判断订正；当前仍需的是历史材料接受接线、明确运维范围，以及现时所有权检查，而非让旧运行补写新格式。不能向旧收据补字段后声称它当时已记录，也不能把本轮自写的核查报告变成认证收据。若现有材料确实不能闭合，输出准确断点；需要另行的人工运维确认时交用户决定。本修订**不默认增加人工兜底放行、强制收口或自签拥有者通道**，也不因此阻断独立预算整理。

### 受保护执行、状态和私有回执

首批生产接线在Runtime及Capabilities。下列有限私有职责不构成公共API或新框架：

1. `performInterruptedRunClose`消费原Store请求、准确声明及当前观察；`validateInterruptedOwnerBindings`核原命令／配置／主机／起始时间／退出对应，`verifyInterruptedOwnerNow`核现时本机进程。声明的原件逐项SHA绑定，额外字段拒绝；现时枚举受限返回OWNER_CHECK_UNAVAILABLE，不跳过检查。所有权与源码、预算认证分别核验。
2. `acquireOntologyRunOperation`按真实Store／journal身份和run生成现有journal下的独立操作锁。支持的CLI执行、收口和saved-only恢复在公共入口单次获取，覆盖早返回与异常路径，finally释放；收口函数不再次加锁。锁不能借用模型预算的`reservation.lock`，不接受任意锁路径、符号链接或外部“已持锁”布尔值。
3. 锁内重读原状态字节SHA、请求、当前拥有者、来源、预算及终态；与锁前预期不符就拒绝。锁只约束这些支持的本地CLI操作，不宣称它能锁住旧执行者、任意外部Store调用或其他主机。
4. 将准确前像、source／scope／budget引用、退出观察和允许动作写成不可覆盖的私有意图；再调用原`RunStoreBootstrap.transitionAnalysisRun(RUNNING, FAILED)`，验证准确后状态并写结果。Runtime不写状态JSON，不复制Registry Writer，不增加FAILED→QUEUED。
5. 结果收据只包含操作结果、前后状态／请求摘要、资格及来源引用、预算前后摘要和新增模型／预占／业务发布均0；原模型raw、失败和配额事件不写。

意图身份绑定Store/run、原请求／冻结／状态、证据集合和实际预算快照，不靠时间、run换名或业务名称区分。私有意图、结果、拒绝回执由现有私有Store保存；不塞入本体五文件，不新增发布格式。按准确audit／closure引用查询，不扫描全部journal。

| 再次操作或中断位置 | 预期行为 |
|---|---|
| 尚无意图，仍是原RUNNING | 完整核验后执行一次 |
| 只有意图，状态仍为原前像 | 显式再次操作先重核所有资格；不能静默接管或重发任务 |
| 完整结果存在且准确对应FAILED | 幂等返回已认证结果，不再转换，不再写预算 |
| 已FAILED但缺结果收据，或前后像无法归因 | 返回RESULT_UNCERTAIN及原件引用；不能仅凭FAILED伪造成功收据或连续重试转换 |
| 原状态／请求／预算漂移、未知STARTED或已有输出 | 拒绝，无新增状态写入 |

支持范围限于可核本机拥有者和可靠本地文件锁。没有全局租约、授权服务或新的恢复状态机。两个新JVM争同run、意图后及转换后中断、重复提交都必须有直接反例。

### 已实现范围及真实资格

此前真实材料核查止于预核，未对真实run执行close命令，不能描述成已经发生的真实CLI拒绝。该预核仅覆盖项目摘要，现已在原工具记录找到准确命令／配置／run及会话退出；原OS主机／精确起始时间未找到。现有代码仍只支持完整观察，历史接受待实施。旧NEEDS_OWNER_CONFIRMATION收据保持原件，用新的核查说明订正解释；RUNNING及原答不动。

有界saved-only先用最多1MiB前缀选择准确格式；该选择不是认证，也不生成权限。旧首层验证／授权／保存前端配置进入同一完整字节及逻辑SHA再生；其他原已支持格式仍进入原读取合同。分派反例证明：有正确schema字符串但错误完整SHA仍被后续认证拒绝；符号链接、目录等非正规文件不作为配置。真实大数据计量使用原有只读取证入口，末次兼容修正只调整saved-only分派，不增加第四次真实Java。

### 私有运维收据与查询

收口声明采用封闭字段：runId、原request／frozen／configuration／state的SHA，launch与exit原件的绝对位置和SHA。launch须含准确命令、主机、PID及processStartInstant；exit绑定同一执行和launchSha256。它们是运维观察，不是源码或模型回答；不得事后补写历史证明。原件缺失或旧观察字段不足时保留NEEDS_OWNER_CONFIRMATION。

`inspect --run RUN --closure-ref REF --format json`只查询准确的`ontology-interrupted-close:`或`ontology-interrupted-close-refusal:`引用。成功记录重新核intent内容地址、当前request／frozen和result绑定；拒绝记录重新核自身内容地址。输出历史收口是否完成及当前生命周期，明确`freshExecutionQualification=false`。转换后缺结果显示CLOSURE_RESULT_UNCERTAIN，不能凭FAILED重造成功收据。

### 收口与保存恢复的门分开

RUNNING→FAILED只确认中断结束。未启动项若存在READY_MISSING_OUTCOME，可以收口，但不允许零调用生成完整业务目录；若所有原职责都有准确终态或原规则可重建阻断，才允许后续显式saved-only。

保存的容量失败不等于NO_LINK，原9份空B不被改成新阻断；合同／语义／WITHHELD保持。资格失败交付明确拒绝；缺答交付准确缺答清单，不为图补造回答或部分发布格式。

<a id="historical-execution-evidence"></a>

## 历史命令记录接受：接线中，真实收口待验

### 为什么增加这个接点

[重新核查](../../reviews/historical-execution-evidence-reassessment-20261109.md)已找到原命令和完成事件，配置／run及工具会话对应可核；不是所有启动材料都丢失。现有收口器只接受完整launch／exit观察，未消费这些历史记录。原Java的精确host／processStartInstant仍未找到，不得从elapsed或工具时间补成“原始事实”。

采用两种输入、同一受保护收口：完整生产观察继续原认证；旧运行可提出有限历史命令接受。拒绝改旧状态文件、重签旧摘要、制造launch、通用shell解释器及另一套恢复框架。历史接受不提高任何业务记录、来源或模型答案的语义状态。

### 通用输入与准确权限

沿现有`--closure-evidence`私有文件增加语义格式`ontology-historical-command-close-evidence`；原格式严格保留。新增格式只涉及私有运维材料，不修改公开Agent、原冻结或本体五文件。

| 输入组 | 必备内容及作用 |
| --- | --- |
| 原运行绑定 | 准确run、原Store身份、request／configuration／frozen／expected-state摘要、已有完整准备审计ref |
| 原命令完成记录 | 原始结构化记录的有界字节与SHA、准确记录位置、执行会话、原command数组、cwd、开始／完成观察及真实退出码；保留工具来源 |
| 辅助原件 | 原调用／工具返回、暂停／进程观察、线程记录及其SHA；会话号和OS PID分字段 |
| 当前历史绑定接受 | 明确运维作者、接受时刻、批准计划／操作引用、被接受的完整command摘要、准确run／配置摘要及本地Store范围；这是现在作出的运维决定，不冒充当时已有记录 |
| 现时保护 | 本机独立操作锁、完整状态／来源／scope／预算认证、无活动执行者、无未知STARTED、无已有业务输出 |

原件提取是当前Agent／已有工具的只读动作。只保留相关原始记录和准确锚，生产不扫描几百MB聊天、不识别聊天ID、不依赖Codex目录或调用LLM来认证。复制件保存原记录字节和提取时间，不能把转换后的JSON标为原件。

对有结构化argv的记录，复用本项目CLI参数规则机械核run／target／配置。**本例的command是shell包装字符串**：不在Java中解释shell，不按字符串包含run就授权。由明确的历史运维绑定接受完整命令摘要及该次CLI调用的run／配置；程序只核已接受的准确值、原结构化完成记录及当前Store。没有这项接受、命令中存在无法消歧的多次执行、开始／完成记录不对应时，返回NEEDS_HISTORICAL_EXECUTION_REVIEW；不默认为可收口。

该接受必须属于用户批准执行范围中的明确运维动作；外部JSON中`reviewed=true`或任意author字符串不是独立授权。执行前准备可读的接受清单，批准计划绑定其内容摘要及准确目标；没有批准的清单只作提案。它不包含业务后像，不让人手写本体答案。

历史host未知时保留`historicalHostKnown=false`。只有该Store已被明确纳入“本机单机执行、非共享运行目录”的受控运维范围，并且现时枚举权限足够时，才可使用历史命令接受；范围无法确认、共享／多机执行或活动者不可见时仍拒绝。不能把本地路径本身当成“从未在异地主机执行”的证明。本例用户已于2026-11-09明确确认该Store一直仅本机使用、无其他机器或共享盘执行者；该部署前提已知，不再重复询问。通用框架仍逐部署确认，不把本例事实写成生产常量。用户确认不补造精确历史host／start，也不替代历史运维接受、现时锁内核验或后续执行批准。

### 私有历史输入的具体编码及信任边界

Runtime读取封闭的`ontology-historical-command-close-evidence`：原run/request/frozen/configuration/state摘要、实际Store身份摘要、`completion`、`supportingRecords`与`acceptance`。`completion.record`保存准确原件路径与SHA；六个有界JSON Pointer仅选择command数组、工具会话、退出码、完成状态、开始和完成毫秒字段。程序不解释shell或聊天，原件均仍按原字节核验。辅助记录仅作已接受原件的摘要认证，不声称程序自行解释了日志中的每个语义。

`acceptance`重复绑定准确运行与Store摘要，保存当前作者、时刻、用户批准引用、完整command的规范JSON摘要、会话、退出及时间值、单个前台执行审阅结果、局限操作与准确CLI参数。当前本地运维调用者是信任边界：作者字符串不是独立身份证明，程序也不能凭JSON验证远端聊天授权。当前Agent只在用户已批准的精确操作内制作该接受；声明和采用摘要进入持锁intent，漂移仍拒绝。历史OS字段未知继续未知，工具会话不冒充PID。

当前代码接线已加入，三个直接历史认证反例RED→GREEN；真实锁内收口、旧合同回归及集中E2E仍待验证。当前接受文件及源码基线保存于`.workspace/historical-execution-and-real-e2e-production-20261109/`，不能将此处的“接线”写成真实收口已经发生。

### 拟定的有限接线

仅在Runtime增加私有`authenticateHistoricalCommandExecution(...)`，输出私有`VerifiedInterruptedExecution`：准确运行绑定、原件摘要、观察种类、退出／未知事实、已接受的操作范围。完整launch／exit分支同样输出该类型；不得由外部调用者构造已验证对象。

1. 读取封闭声明与每份有界原件，拒绝符号链接、非正规文件、漂移、越界选择和多余字段。命令完成记录必须能准确归属被接受的原命令；失败退出不等于业务FAILED已经落盘。
2. 对原件中的结构化字段做逐值匹配；shell语义只来自明确接受的当前运维绑定，不伪称程序恢复了历史OS身份。原日志与当前接受分别保存作者和时间。
3. 使用原`acquireOntologyRunOperation`进入锁内；重新核状态、源、完整冻结与逻辑SHA、准确scope、原任务终态和现时活动者。新接受不能绕过任何后续门。
4. 共用原intent→Store RUNNING→FAILED→result流程。intent绑定证据种类及接受摘要；原格式的身份算法保持，新格式不得冒充旧intent。缺结果仍不确定；已转换不自动saved-only、不发Provider。
5. 查询显示`evidenceKind`、`historicalFacts`、`currentOperationalDecision`和真实生命周期，隐藏本机路径／完整命令；未知host、原异常原因和未执行恢复不被抹掉。

**本例的门：**原命令／配置／run／会话退出已找到；精确OS字段缺失、历史接受分支及当前运维接受尚未执行。能否收口要由新分支通过直接正反例和真实锁内检查后判断，本设计不把发现原件改写为已获资格。

<a id="normal-run-observation"></a>

## 正常运行观察：生产者接线、正式验证中

### 输入、记录与消费者

在现有`execute(configFile, operation, options, ...) → executeStep`及分离二层执行的共同外层接入，不改bin启动器、不增加守护进程。Runtime已经掌握准确配置路径、解析后的run／intent和Store；通过同一次执行上下文向私有观察接点传递，不扫描进程命令行猜配置。

使用现有PrivateModelJobResultStore保存`ontology-run-observation`私有阶段。一次CLI操作生成一个独立的观察attempt地址，区别业务任务、模型启动槽和纠正稳定身份；观察不会给任何目标增加额度。观察至少绑定：

- run、Store身份、request／configuration／frozen摘要、intent及真实实现产物标识；不嵌manifest、原答、环境变量或密钥。
- 当前JVM实际host／PID／ProcessHandle起始时间和观察时间；不可用就写准确缺项，不能从工具会话号补造PID。
- 原始CLI参数仅保存安全的解析后操作字段及准确私有配置引用；认证所需值不进入公开JSON或模型输入。
- `LAUNCH_OBSERVED`、`EXECUTION_ENTERED`、`COMMAND_RETURNED`分别是实际观察，不作为模型任务或发布成功状态。

最外层捕获LAUNCH并落盘；LAUNCH只证明启动了CLI，不能证明获得run执行权。绑定原QUEUED前像（或既有合法FAILED恢复前像），由原Store转换后，在当前coordinator调用实际执行器的接点保存EXECUTION_ENTERED及准确RUNNING后像。一次被拒绝的重复execute不能凭新LAUNCH替换旧owner，也不能靠“最新观察”接管旧RUNNING。正常返回／受控异常保存COMMAND_RETURNED及实际返回码、生命周期和已有失败引用。JVM自己返回之前不能证明OS已经退出，所以不命名为PROCESS_EXITED。意外终止可能没有RETURNED；不得依赖finally保证异常退出收据。

若生产观察无法取得关键身份或无法保存，在新实际执行／Provider前准确失败，保留已写诊断，不产生静默无观察的新运行。普通inspect、artifact和历史查询不制造启动观察。本轮收口目标仍限已有scoped CATALOG；保存其他本体阶段的正常观察不等于自动开放其收口。观察与新用户请求／业务指纹分开，不改旧冻结，旧回放和来源认证保持。

### 观察的保存和独立查询

一次CLI执行使用独立attempt，在`ontology-run-observation`阶段保存三个规范内容地址事件。正常返回及已保存观察的受控失败JSON均给出`executionObservationRef`；受控失败的完整stack仅保存在私有事件，公开只给固定安全code，不携带路径或堆栈。没有成功保存的观察不伪造可查引用。`inspect --run RUN --observation-ref REF --format json`只读该地址、准确请求及其launch／entered父引用，不恢复全库、不制造新观察、不预占预算。公开结果仅给安全阶段、返回码与准确引用；不公开配置路径、完整命令或环境。

`ontology-observed-operation-close-evidence`私有声明引用该run实际Store中的LAUNCH与EXECUTION_ENTERED，分别核原件、内容地址、attempt、PID／起始、配置／请求／冻结及QUEUED→RUNNING前后像。缺RETURNED时不反造历史退出码；现时进程与原预算终态仍须共用原收口核验。新LAUNCH无ENTERED不能接管旧拥有者。原完整launch／exit及历史命令接受分支保持独立规则。

幂等恢复比较的是**规范字节**与摘要，不比较Jackson数值节点的Java类型：历史PID由Long编码后重读成Int，值未变不能据此误报收口不确定。只有文件、摘要或绑定值确实不符才拒绝；转换后缺结果的真实不确定窗口继续保留。

### 中断后的判定

- 原生产LAUNCH与EXECUTION_ENTERED及原状态转换已准确绑定，现时PID不在、可见执行者检查通过且预算终态齐备时，可产生**本次退出状态观察**，时间是现在；不补造历史exitCode或退出时刻。原异常原因仍UNKNOWN。
- PID仍活跃、起始身份不可核、另有同run执行者、观察不可读或未知STARTED时拒绝，不终止任何进程。
- 历史没有生产LAUNCH的情况只能走前述历史接受，不把新生产者用于反填旧记录。
- 所有分支共用同一锁、来源、原Store转换和不确定结果规则；不增加自动重发、FAILED→QUEUED、全局租约或跨主机恢复。

### 确认的最少生产文件与测试

必改`OntologyConfiguredRuntime`（历史输入分派、观察生产与共用认证）和`SourceAnalysisCliCapabilities`（准确帮助及副作用说明）。现有Store、Registry、执行器、Provider、发布／Reader、本体合同和模板复用；不预批其他生产文件。

直接测试扩展`OntologyInterruptedRunOperationTest`、`OntologyPreparationAuditCliTest`和`OntologyUseConfiguredRuntimeTest`：历史正例、错run／配置／命令／会话、缺接受、shell歧义、范围不明、观察Producer实际落盘、父进程结束测试自有子进程后无RETURNED、PID／权限／未知STARTED拒绝、幂等与两个JVM竞争。补`rejectedSecondInvocationCannotReplaceOriginalOwner`验证拒绝的新LAUNCH不能顶替旧执行者；测试生成观察不能替代“正常CLI自己写观察”的证明。

真实端到端范围、模型预算和集中业务验收由[原生二层设计](native-first-reading-live-handoff.md#concentrated-real-e2e-acceptance)拥有，执行顺序及工时见[后继薄计划](../../plans/historical-execution-and-real-e2e-acceptance.md)。本次已批准按后继计划实施；没有通过的门继续待验，文档修订不改变旧RUNNING或预算。


<a id="bounded-saved-outcome-recovery"></a>

## 有界saved-only恢复：复用已经通过的认证

### 当前实际读取链与风险

整改前路径为`executeStep → OpenedStores.reopenFrozen → reopenFrozen(Path, ref) → Files.readAllBytes → parseStrictJson → validateFrozen... → preflightExecutor → recoverSavedPublication`。对本例内嵌大清单的旧冻结，会先物化约650.7 MB文件及JSON树；后续同次复用不能消除第一次大树。这是整改前控制流风险，不是已实测的又一次OOM。当前支持的混合CATALOG saved-only先进入`recoverBoundedSavedCatalog → prepareForInspection`，不会先调用该通用整树读取。隔离正例通过，真实旧run因拥有者／缺答前置不足没有进入恢复。

只读取证的`readPreparationFrozenHeader → prepareForInspection → 完整冻结SHA再生`已通过真实来源／控制指纹门。最薄修改是在同一Runtime抽取共用认证，把它接到支持的旧scoped CATALOG saved-only分支，不能只降低某个字节计量或再次扩大堆。

### 准确输入、输出和消费者

| 接点 | 输入 | 输出及消费者 |
|---|---|---|
| Runtime旧载体判别 | 原请求的冻结ref，流式有界头部；只用于判别 | 支持的旧内嵌载体进入有界认证。头部不是授权；其他形状保持原准确分派，未知不得降级 |
| 共用有界认证 | 原配置声明、整个冻结全部字节、同源Reader、原任务／材料、提示／Schema／profile与资源绑定 | 内部`Prepared`及类型化manifest；再生原完整逻辑值／SHA，`inputs(originalFrozenRef)`与原请求一致。保留原407身份，不生成新请求替换旧件 |
| Executor装配 | 上述同次认证结果、原准确LOCAL等前置和输出策略 | 复用现有原准备／验证和`withSavedOutcomesOnly`。不得把manifest重新转成全局ObjectNode塞回FrozenConfiguration；不为预算小字段再次reopen旧件 |
| 逐项保存核验 | 精确旧任务、输入指纹、started／outcome／raw／报告及依赖 | 原终态或原规则阻断；READY_MISSING_OUTCOME、未知STARTED和不支持结果形状拒绝完整发布 |
| 原Publisher／Store／Reader | 完整终态及合法阻断、原来源与控制 | 沿现有五文件发布／读取；不新增producer、模型协议或部分目录 |

材料清单仍按现有共享拥有者和有序引用保存；认证所需全局逻辑字节可以流式核，但只所需任务展开，不恢复全量历史业务目录。瞬态认证载体只在本次持锁操作存活，不建立祖先大树缓存；新CLI／新JVM重新认证。公开getter仍防修改。

有界认证必须在`stores.reopenFrozen`的大载体入口前分派；后续preflight、前置策略和Executor构造都须消费类型化结果，不能再回到旧大树。复用取证分支的完整SHA／请求／来源校验，不让空manifest占位或外部header充当授权。

本轮模型调用为0。即使有遗漏的可发送任务，saved-only也只能报告SAVED_OUTCOME_REQUIRED；任何Provider、任务池派发、预算预占被访问都使测试失败。正确失败原答和合法阻断照旧保存，结果不因执行结束自动准入。

## 普通批次空绑定保护与历史兼容

只在B已完成正式准备后检查该场景的`availableBindings`。新派发没有有效关系时，统一使用已有`OntologyUseJobOutcome.blockedNoValidatedBindings`及其来源/计量回执，不创建模型job、不预占、不尝试缓存伪装答案。

修改Executor内普通/局部B的两处派发接点，覆盖affected集合为空和非空；不通过端点数量、名称或粗粒度R状态猜关系。非空有效关系、完整计算前置仍走原派发。

**已保存结果优先于新派发保护。** 同run准确已保存终态先由TaskExecutor原核验认证；历史9份成功但空的B仍是9次历史回答，不能替换成新阻断、删除raw或回收额度。saved-only按原冻结规则重建和读取，不按新空菜单规则重写旧结果。新规则只决定尚未发生的派发；无法证明准确旧结果时拒绝，不用旧路径绕过新保护。

单条坏关系保持隔离，其他合法独立关系仍可进入B。空菜单必须区分上游未决、关系隔离及已接受NO_LINK；本轮不自动把保存的模型NO_LINK提升为业务接受。

## 最小生产接点

原首批四个已有Java文件，另配定向测试和文档。用户已依次批准两个旧LOCAL读取接点、CheckpointReader及CatalogPublisher，当前共八个生产文件；新生产文件或新发布格式仍先记录真实阻断和设计变化，不边实现边扩张。

| 文件 | 最小职责 | 不承担的工作 |
|---|---|---|
| `adapter/cli/OntologyConfiguredRuntime.java` | 解析只读取证和显式收口意图；认证原配置/上下文；操作互斥、收口与预算摘要；分开恢复资格和业务状态 | 不复制任务装配、校验、模型或发布算法 |
| `runtime/PersistedOntologyRunExecutor.java` | 抽取复用原任务准备接点；逐项准备回执；普通空B保护及历史结果优先 | 只读方法不调用execute、不要求先改RUNNING状态、不创建执行配置/Publisher |
| `analysis/interpretation/ontology/OntologyTaskExecutor.java` | 给已有`existingUse`核验提供只读入口，复用准确指纹、raw/报告及未知STARTED检查 | 不调用Provider、缓存复用、预算预占或写outcome |
| `adapter/cli/SourceAnalysisCliCapabilities.java` | 宣告实际新增选项、只读/写状态区别及可查回执 | 不宣告尚未实现的命令或业务通过 |

原首批保持Factory、Assembler、共享清单、Publisher、Reader、Canonical策略、Store格式、提示及模型Schema；后经逐项授权，仅追加上述四个读取／发布接点。Factory、Assembler、策略、Store格式、提示及模型Schema仍不改。JSON审计是私有运维回执，不塞进旧五文件或旧冻结合同。输出摘要在Runtime现有JSON出口组织；不为它升级公共Agent合同。

有限新增内部接口建议：

- Executor的`inspectScopedPreparation(AnalysisRunId runId, List<String> taskRefs)`消费已认证的现有执行上下文，返回有界`ObjectNode`回执；不走要求RUNNING的`execute`。
- TaskExecutor的`inspectSavedUse(PrivateModelJobResultStore store, AnalysisRunId expectedRun, String phase, PreparedOntologyUseRequest prepared)`返回`Optional<OntologyUseJobOutcome>`，先核Store/run/phase，随后复用既有保存结果核验。
- Runtime私有收口方法只消费自身认证产生的资格值；外部auditRef和退出材料不能直接构造“资格通过”。

<a id="segmented-continuation-budget"></a>

## 分段预算：有界方案可交付，未来实际次数不预言

本次文档和后续零启动整改均不建立campaign、不封段、不预占、不启动模型。原407上限／284消耗／123剩余及三次／3＋1为本例账本事实，不能成为框架常数；旧速度和旧原答身份保持。

### 已知集合与当前缺口

| 集合 | 本例已有事实 | 仍需输出 |
|---|---|---|
| F | 57个失败，含52R／5C；失败已占额度 | 准确历史失败认证、当前准备处置及是否仍缺结论；不自动重试57次 |
| A | 43R全部原Provider字符门阻断、原规则可派发0 | 如需新表示，只用当前已实现的投影准备，并另存规则／指纹／容量回执；不改旧43结论 |
| B | 71未启动分27失败前置／42空或隔离前置／2未启动前置；另9份历史空B | 逐项联结准确R／C、有效非空菜单、旧终态与接受决定；不按空数组或模型NO_LINK免除任务 |
| S | 47个问题R影响51个B，只是候选分母 | 用正式Reader认证的首轮交接和既有ScopePlanner产生具名阅读／独立核对范围；不按名称分组，不机械产生47次阅读 |
| P | 稳定目标三次及已发生追加历史不变 | 具名问题、可改范围、真实历史剩余额度、依赖和最多三轮CORRECT／CHECK节点；未出现的新错误只能列条件池 |

当前联合run没有正式output，故本次尚不能宣称其私有原答已经成为`VerifiedNativeHandoff`。满足owner／生命周期及全部原职责门后才能尝试saved-only交接；已有正式且同源的独立输入可以单独规划。本轮未尝试真实发布。若完整交接仍缺答，保留准确待交接成员和不可执行草案，不把手工拼接的私有JSON交给Planner充当正式输入。

### 具体接线和输出

1. Runtime复用原冻结／预算核验和私有Store，确认已有limits、初始化及事件目录后读取快照；只读查询不能因缺目录隐式初始化cohort。交付`budgetSourceRef`、快照SHA、已消耗／结束／在途／余额及稳定目标历史，不分配新额度。
2. Executor复用正式Factory和TaskExecutor只读认证。当前审计支持本次相关REFERENCE／COMPUTATION／BUSINESS_BINDING及准确声明的依赖处置，不追加LOCAL新阅读、技术邻居或背景全量任务。已保存指纹优先，不重跑模型；当前表示预览与历史规则回执分开。
3. 现有`OntologyNativeReadingHandoff`和`OntologySecondReadingScopePlanner`只消费正式认证的所选记录、有效决定、用途／操作和必要出处；不恢复全批历史。范围草案不是授权，缺接受不能用开发者业务判断补成决定。
4. Runtime以现有JSON报告输出确定集合、条件池及证据引用；不新建预算规划器、授权Store或语义裁决系统。本轮未修改现有Planner／Provider／预算Store，仅在原执行器输出只读预算回执；确需其他生产文件或新发布格式时先报告。

每个候选或节点至少登记：准确来源任务／范围、物理角色、依赖、历史请求及raw引用、准备规则和结果、已存在时的准确fingerprint、复用身份、稳定纠正目标和历史余量、触发条件、准备／接受缺项，以及是否已获执行授权。未来输入未齐时fingerprint保持空，使用独立的逻辑定位，不造物理请求身份。

处置区分：REUSE_SAVED、PREPARED_REQUIRES_AUTHORIZATION、BLOCKED_PREPARATION、AWAITING_PREREQUISITE、AWAITING_REVIEW、AWAITING_AUTHENTICATED_HANDOFF、UNCERTAIN_STARTED。READY和当前授权数分开；本轮授权数及物理启动数始终0。

### 当前有界预算回执

准备审计保存`continuationBudget`：原cohort快照、实际余额、当前准备节点数／阶段分母，以及readyPool、conditionalPool、blockedPool。READ角色按准确taskRef及角色产生稳定节点地址；每个未来重试都须新冻结执行意图和独立授权，不改旧终态。独立核对与纠正池在缺正式交接、具名问题或稳定历史时保持不可执行，明确需补的输入；不造目标或额度。`scopeFullyCovered`只表示首层准备处置的节点覆盖，不代表全部业务审阅通过。所有角色总开销受原共享余额约束，本轮executionAuthorizedStarts、预占和派发均为0。

### 预算算法和完成判据

- 按实际物理节点集合去重，角色覆盖首轮补答、二层阅读、独立核对、纠正及纠正核对；任务名或run／版本变化不构成新纠正目标。共享C、已认证原答和同一已计节点不重复加。
- 确定池逐项可核；条件池写成员／范围、触发前提、剩余轮数和有限启动上限。每轮纠正及其独立核对都计物理启动，失败已占本节点一次，只有确实追加启动才另计。
- 未来分段提案的硬上限不得超过当时原共享余额，同时受稳定目标剩余额度限制；未获授权不冻结为可执行批次。额外启动、改run或把纠正改叫阅读都不能刷新上限。
- 不以未知新答案为由无限等待总数。报告分别给`budgetSafety`、`scopeCoverage`、`dispatchAuthorization`及已知／条件成员；可以交付“预算有界、范围有待审、授权为零”的方案，但不能称全部业务问题已覆盖。
- 不能形成准确范围的成员明确排除在当前可执行池之外，列出再次规划的输入条件；不得填0冒充不需要，也不得用null总数掩盖已有可核成员。
- 原169＝57＋43＋69仅为旧条件集合上界，未含全部核对／纠正，保留历史说明，不作为新申请、必然费用或完整预算。新方案用实际角色节点及条件池计数，不能机械套旧公式。

未来若另获真实调用许可，Provider兼容性选择一个仍必需的失败目标作首个门，计入其正常补答节点；本轮不执行，不宣称`max_output_tokens`已修复。未知未来修正次数通过条件池和硬上限管理，不靠预言模型成功率。

## 端到端推导与继续门

取证出口只依赖认证输入和正式Factory；没有执行器或预算对象可以派发，所以即使READY也产生0调用。两种准备表示不共用身份，旧失败原因不会被新回执覆盖。收口只改变中断生命周期，不产生语义结果；缺答保留，不伪装完整识别。空B保护位于新job构造前，历史终态仍按原核验，因此既防止新空调用又保留历史。有效业务记录只有原发布链能写入，新审计不能修改它们。

据此，本轮可验证的是准备事实、状态安全、派发保护和预算可计算性。若出现缺答，正式全链仍不具备恢复条件；这属于正确的门结果，不能为收口而扩大实施。本轮不关闭新表示语义、Provider兼容性、两个owner归属、全局判同或既有SVG鼠标误命中。

## 验证、资源与完成边界

直接反例必须覆盖：错误任务/范围/来源；旧范围407被查询43替换导致的指纹漂移；两类容量门；未知准备异常；已保存失败/raw缺失的准确处置；未知STARTED；活动拥有者/PID复用/缺权限；并发收口、重复收口、状态前像或账本漂移；普通空B零派发、非空正例、旧9份空回答和正确兄弟不变。

已通过的真实T0／T1不重做。本轮正常真实数据三个Java额度已用完，串行实际用于两次75目标只读审计和一次新JVM准确收据查询；第一次计时包装sysctl失败，第二次在额度内补齐RSS。真实收口资格未过，未执行close、saved-only或新HTML导出，没有第四次真实Java。第二次审计195.897秒／RSS4,926,701,568B；查询1.072秒／RSS88,129,536B，后者不重新认证全部来源。实测和最终JAR的差别及限定见交付，不声称整个系统性能通过。收口与恢复仍是不同显式意图，无祖先大树缓存或来源豁免。

测试和隔离scripted Provider不调用真实Luna。小夹具必须证明合法非空路径、合法收口和发布/重开正例，而不只证明拒绝。真实数据则按准备结果分支验收，不用小夹具替代真实43项取证。

最终分别报告：43项准备事实是否闭合；收口是否具备/执行；历史保存恢复是否具备/完成；空B保护是否通过；预算是否完整；四修复/三对/七事实与原答来源守恒。设计与实际成熟度分开；当前实施接点、通过记录及未决门以本文链接的实施报告为准，不把接口设计当作全链已通过。

## 有界旧配置认证的实施约束

原始配置可能保留阅读campaign声明，而规范化配置不再包含它。只读准备从原始配置和已保存声明重新调用现有材料/范围生产者；流式核对旧冻结的全部字节，跳过全局manifest树，仅留有界头部。新生成的完整头部加类型化manifest流必须重现原整个冻结摘要，并重现原Inputs。不能仅凭头部、旧测量回执或所选43项的摘要授权。

审计使用原请求冻结的前置引用；在任务准备前仍由Executor正式认证LOCAL checkpoint、来源、原答和范围。该分支不调用普通执行，不持久化空manifest占位，不创建campaign或调用配方。控制样本与43项同一正式进程串行处理，先控制后取证；控制失败时未触达成员列NOT_REACHED。接口显式传入runId，以免把上下文误绑其他运行。

前置策略接线也属于本次只读链。实测发现`scopedPrerequisiteStore→bindScopedPolicy`只为取得前置发布策略，却调用旧整树`reopenFrozen`，在4GiB堆内OOM。审计专用接线必须对每个已选前置流式核全部旧字节，并以已重新生产、认证的同源逻辑manifest重现该前置完整冻结摘要。得到的私有瞬态证明再进入原source-bound、scoped、资源、策略及请求/输出检查；仅替代manifest的恢复方式，不能跳过旧校验，也不能让外部头部或布尔值充当认证。普通历史/执行读取路径保持。

## 当前继续门与发布兼容边界

真实T0此前分别在Runtime旧前置配置整树恢复、Canonical旧LOCAL清单整树核验OOM。前者已在原四文件内改为有界认证；后者及PublicationSupport后继整树读取获准薄改后，真实控制指纹和43项准备通过。旧LOCAL的`ontology-task-manifest.json`仍为649926632B，不能将其解释为43份模型请求正文；未扩大堆或跳过正式发布核验。

代码核对确认，原Reader和Publisher都仅在affected分支接受同形`NO_VALIDATED_BINDINGS`回执。两项消费者经分别授权后已接通普通分派：Reader为第七个生产文件，Publisher为第八个。两端仍调用已有完整证明，不增加格式、策略或业务含义。普通专用、混合及语义命名路径已通过隔离CLI发布和新JVM重开；真实旧RUNNING未收口，不能由此声称它已经发布。

### 普通空绑定采用的受限接线

`NO_VALIDATED_BINDINGS`是现有`ontology-use-published-outcome-v1`的`BLOCKED_BY_DEPENDENCY`记录，附现有准备回执；不增加字段、文件、wire形状或新的业务结论。`affectedVersion`决定阶段选区和coverage形状，不证明菜单是否为空。将其用作该准备回执的唯一采用资格，会使普通批次的新保护无法保存。

普通专用B与混合批次均可调用同一`verifyEmptyBusinessBinding`，但只在依赖齐备、B未有回答且普通阻断规则不匹配时使用。保留原终态/原答优先。Reader必须逐项重建：准确R原答及来源摘要→当前候选/场景→具体实体成员→本场景全部有效关系→应有菜单。完整菜单必须确实为空；声明计数0、合法引文或模型NO_LINK本身均不足以通过。缺前置、错来源、跨场景、非空菜单伪装为空、坏测量及多余业务载荷仍拒绝。

仅接普通分派，不改变容量回执、其他kind、来源认证、旧规范字节和范围含义。Reader正反例通过只是读取能力；发布端同样通过后，才在原已批准Executor中撤下临时发布围栏，让两个现有派发点共用原空绑定构造器；不保留已无调用用途的布尔开关或新格式。

验证先用隔离夹具：普通专用B、普通mixed、已支持affected与语义命名旧读取；实际Publisher/Store五文件→独立JVM读取→artifact查询。正确非空兄弟仍执行scripted Provider，空B的物理启动/预占为0，历史准确空回答及未知STARTED规则保持。只修本批直接测试的旧消费者接线，不扩跑全仓。当前真实407运行不因小夹具通过就收口或新发布。

### 正式纵切发现的发布端前置

Reader两处普通分派经过RED→GREEN，五项直接检查通过；但真实小夹具的普通专用B、mixed与语义命名普通B仍在正式发布失败。核代码确认`OntologyCatalogPublisher`的专用与mixed消费者也以affected标志限制`verifyEmptyBindingPreparation`。此前读取接点清单漏列该写端，不能据Reader通过宣布普通发布成功。

发布端已有完整证明：从真实认证前置重新调用正式Factory，再逐值比输入、sourceMap、指纹、计量和准确阻断结果。用户已明确批准第八个文件Publisher，实际只改两处条件，让依赖齐备的B消费同一证明；不改容量等其他回执，不增加schema、producer或文件。正式纵切通过后已撤下Executor临时发布围栏及其无用布尔参数，准确历史终态仍优先。该授权不包含第九个生产文件或新发布格式。

发布切换门至少包括：现有Reader正反例；普通专用/混合/语义命名实际CLI→Publisher→五文件→独立JVM；已支持affected空B和R3非空正例；预算预占及任务目录零增量；历史九份空回答与原保护清单不变。只修改当前测试必须使用的投影Verifier接点及新的空项断言，不削弱来源认证。失败日志保留；尚未通过的普通用例不能被换名或排除后算作通过。

43项实际处置已闭合为原Provider字符门阻断，完整输入1,478,097—3,638,037B；原1,048,576 UTF-16代码单元上限不改。来源/控制门通过不等于可派发或可恢复目录。普通空绑定及受保护收口的隔离工程门已通过；真实收口、真实整批saved-only资格及完整未来预算仍未通过。尚未取得的权限与采用门不能由小夹具或容量回执替代。实际224.205秒、RSS5,195,259,904B，只证明4GiB堆完整通过，不证明总体内存或耗时目标关闭。

### 核查工具的写入边界

核对脚本也必须把输入当原件。读入路径和报告输出路径使用不同变量；报告只能写入本次明确的工作目录，写前检查归属，首次报告使用排他创建，不在遍历原件的变量上调用写入。每份报告保留准确输入清单及摘要，不能修改基线以接受漂移。

本轮辅助脚本曾因路径变量复用，把报告写入原预算的空锁文件；这是代理错误，不是外部漂移。错误字节已另存，在独占POSIX锁内仅恢复预先认证的原空字节，未隐藏修改时间；原预算JSON事件、原答和状态未改。完整4,270原件复核随后通过。错误、恢复收据及失败复核必须继续保留，不能表述为“所有原件从未被写入”。详见实施报告。

## 已批准的旧LOCAL读取纵切

先只处理两个读取接点，目的仍是原T0/T1，不触发收口、模型或普通B新发布。输入为原已安装LOCAL模块及descriptor、原旧清单字节、现有严格Reader；输出必须是相同的类型化`UseTaskManifest`及原模块身份。

### PublicationSupport拥有载体解析和规范字节证明

最初两文件追加授权仅包含`AtomicCanonicalPublicationEngine`、`OntologyPublicationSupport`，用于原T0/T1；该次授权本身不包含普通B。随后Reader／Publisher分别另获批准并通过本文前述发布纵切，不能追溯把这些接点算作最初授权已包含。

在现有载体代码内增加有限旧清单读取：仅接受已登记的`FLOW_INTERPRETATION_ONTOLOGY_TASK_MANIFEST`旧格式及准确五字段`artifactId/artifactType/schemaVersion/nativeManifestSha256/nativeManifestV1`。保持未知字段、重复键、缺项、错误类型及尾随内容拒绝，不给任意JSON开放宽松流式路径。

`nativeManifestV1`由既有`UseTaskManifest.reopen(JsonParser)`消费，逐任务释放临时JSON，以现有正文字典保存材料。保留原逻辑清单摘要与内外身份核对。用同一个类型化清单写入器和有序外层字段，逐块比较原始规范字节；不能只比业务值或SHA声明，也不能先把旧件转换成共享格式。已有共享载体和其他格式仍走原分派。

该路径供`scopedUseManifest`直接返回类型化清单，消除其后续`validatedStandaloneDocument→parseCanonicalUseManifest→整树`。不新增独立解析器、缓存或Writer。

### Canonical拥有正式安装件认证

只在现有旧本体清单分支复用Core已有的逐token规范字节及artifactId证明，替代`validateStandaloneJsonPayload→parseStrictPayload`的整树；业务载体形状与类型化值由PublicationSupport独立认证。descriptor、artifactId、media、schema、完整规范字节、大小、SHA及模块收据验证保持。其余artifact不得因文件大或字段名称相似借用该分支。

Core和业务Reader分别保留自己的认证职责，可以重复流式检查；本轮先消除大树和整段数组副本，不让一个可伪造的“verified”标记替代核验，也不建立跨进程认证缓存。小型旧格式夹具以原DOM路径作为规范字节/值的对照，真实大件不再运行旧DOM作oracle。

### 端到端继续门

1. 直接反例：旧小载体合法正例；错误descriptor/逻辑摘要/来源，重复键、额外字段、非规范UTF8/字段顺序、尾随值及缺文件；共享格式和其他JSON分派不变。
2. 小型正式模块发布后独立重开，类型化清单逐值、顺序与逻辑身份一致；证明没有调用大载体的通用整树入口。
3. 同输入Java17/4GiB运行原只读CLI：完整旧冻结与当前清单认证→LOCAL正式重开→控制请求原指纹→43项逐一准备。只有到达Factory的条目才产生准备结论。
4. 用独立新JVM查询回执；未通过项如实保留。状态、407范围、原答、账本及4/3/7保护清单保持，模型启动0。

预计两个接点及直接验证3—5有效小时，真实准备/查询另实测。目标是通过原继续门，不提前承诺RSS比例或43项都可发送。需要第三处以上读取修改或旧指纹仍不匹配时，报告具体门，不修改旧摘要放行。

普通B已另经Reader／Publisher合同审查及正式纵切通过，不因这两处旧LOCAL流式读取本身而开放。没有新增冻结规则或producer；以后若需此类变化，先更新准确合同和兼容计划，不能把新形状塞入旧发布，不能只验证拒绝或直接删除affected限制。

## 本轮正式交付边界

[生产交付与逐门证据](../../reviews/interrupted-run-close-budget-production-delivery-20261109.md)记录最终49项直接验证、三个实际数据进程、189项相关处置及守恒。真实run保持RUNNING；四修复、三对、七事实、4,270原件及原账本均保持。工程接通不等于真实收口、完整二层预算或新模型语义验收。

## 共享材料格式的零派发准备认证

运维准备核查必须与正式执行支持同一已实现的共享材料格式，不能把旧内联manifest的有界重建算法套到新共享引用。usesSharedSourceBodyConfiguration限定的两种现行格式先经OpenedStores.reopenFrozen完整认证，使用其中已核manifest、完整小冻结及真实前置重建当前prepareScoped；inspection仍只bindFrozen已有预算。旧格式继续逐字流式重建旧manifest身份，新共享格式保准确引用并比较完整冻结规范值、原SHA、inputs及sourceBasis。文件格式识别只是路由，不是来源证明。共享文件漂移、错误来源／范围或资源仍拒绝，原答、预算、运行状态、配置及冻结不改。

直接门为同一生产CLI的共享正文／共享导航两族合法准备正例，以及新进程共享文件漂移拒绝。audit不能调用Provider、预占、创建新cohort或封段；只允许本次私有审计回执。真实初次拒绝保留，不能覆写后声称从未失败。此门通过才能以该审计支持本批受保护收口。

同一次准备后的scopedPrerequisiteStore绑定也按旧内联／真实共享族分派。带currentManifest的旧分支继续旧整值流式证明；共享前置由原Reader认证其完整Frozen、共享文件及公开策略，再与当前已认证manifest核完整逻辑SHA及sourceKey。普通无currentManifest调用维持原行为。未知格式不得借此进入旧kind，错误共享引用及当前／前置任务图不匹配均拒绝。该规则供audit／saved-only／后续采用共用，不在一个入口手填“已验证”标记。

有限直接验证已通过25项：共享正文与共享导航两族均由正式CLI先取得真实scripted R控制回答，再完成准备核查；核查前后Provider次数、整个budget文件摘要及run状态字节不变。共享文件漂移后独立CLI拒绝。原“必须有已保存结构合法R作为控制”规则保留，不能为了让空的测试准备通过而削弱。实际首次audit拒绝及小夹具构造失败均保留，不冒充真实来源缺口或新Luna结果。真实数据audit／收口／发布仍需单列实测门。


## 已授权后继段与原稳定纠正历史的双重身份

新额度继续使用现有authorized campaign，不扩建预算框架。当前获准本次剩余可用20；原800的11余额由原seal停止派发，不叠加20，旧limits／事件不改。来源和原三轮属于历史budget，当前新启动属于准确child dispatch budget；二者不得共用一个替换后的cohort值。

Store的稳定anchor和三轮／slot4按全局stable目录保存，无需迁移。普通历史仍按原来源核；追加descriptor／allowance.json保留old cohort。对于明确注册、正确source／entry范围、正确journal root及父seal的直接后继，现有verify／reserve接点可以新增有限分支；同段原分支保持。不能仅放宽cohort相等，也不能复制allowance或伪写slot的旧cohort。

继任第四槽预占固定按parent budget→child budget→stable目录锁顺序；锁外认证现有grant／seal并在锁内重核不可变摘要。原三轮和baseHistorySha256使用parent state；容量与reservation使用child state。slot仍唯一原目录，cohortId记真实child。slot读取可在锁内核小型不可变grant／seal／limits，禁止在持预算／stable锁时调用会重新拿预算锁的reopen／campaign binder。占位不等于已执行；真实completed起点按slot.actual child及run冻结认证。旧slot占用、未知STARTED、第五次、非直属／错root／错source、并发竞争均拒绝，失败不退额度。

Runtime START可以按显式私有计划绑定现有后继段，execute和Reader只重开；历史frames各按自己的冻结budget恢复。子段总容量20与某run的实际maxNewStarts分开。当前publication标当前child cohort；priorNativeReview和旧任务owner／私有配置仍指原源budget。旧READ的savedNativeProposal.sharedBudget也按历史身份核验，新CHECK才扣child；不得将旧start复制进新段或伪改旧map。

先扩已有预算、Refiner／Loop的直接用例：真实原三轮→child20→受保护第四槽→保存重开，原事件不变；旧段seal、无注册或错误后继、双JVM单槽、旧起点与新计账不混用。正式授权创建与实际Luna派发在这些门通过后进行。该支持不授权新的业务范围或额外纠正轮次。

后继派发在历史父锁内复算priorSnapshot；封存段的observed／finished只允许既有同字节事件幂等，不接受迟到新事件。否则派发与独立重开的父快照谓词会不一致。未封存段原行为保持；不抹历史事件或回收失败额度。

### 多次已授权后继与原第四槽的有界衔接

原800段→已授权20段用尽后，若再获明确授权，实际派发段会是原历史段的后继之子；它不是原历史的直接子。单层绑定不能因此重签allowance或重新获得第四槽。只扩现有Store三个接点：派发资格、原段到叶段的操作锁、既存slot的cohort认证。无授权时只做隔离测试，不创建真实新段。

在现有64层上限内，只读恢复准确祖先链：逐边核root、source、entries、limits、原grant、单一后继seal及直接父快照。不得在已有锁内调用会重新取得锁或创建文件的reopen/bind。按最老原段→中间段→当前叶段→稳定目标的固定顺序持锁；每个已封存父段的inFlight必须为0，快照与其直接子授权一致。只有叶段扣实际启动，中间未用余额不加总。slot仍全局唯一，记录实际派发段；旧三次与原allowance不改。读取旧slot时同样验证该有限祖先链，不能因为当前换段允许第五次。

直接反例先证明合法孙段目前拒绝，再证明合法采用可派发一次且保存重开零新增；错误source/root/entries、错seal/父快照、循环／越界均拒绝，旧直接子路径保持。新增真实授权及启动独立于工程通过，不能从这些测试推导执行许可。
