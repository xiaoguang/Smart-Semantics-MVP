# 原文优先的正式输入合同

## 当前输入职责：准确组织证据并驱动有限阅读

程序依据真实冻结源码、用途、调用/实参/条件和来源组织材料；保留精细取证、连续阅读块、去重复和准确定位。模型从材料识别本体、关系及其约束、指标、维度、规则和它们声明作用的对象，可以读错、未知或没有结果。程序只做最简单JSON/字段基本类型、实际引用、来源/权限及预算保护，不预定业务对象、公式、角色或数量。

第二轮只需实际首轮原答、本范围必要原文和已有意见；完整机器审计仍在程序侧。允许在既定预算内缩小单次证据、改善粒度/提示或多组织几次阅读，不因一次错答自动追加任务。新生成不执行旧固定量族、元数、阶段完整性、实体类别或特定诊断重核资格规则；旧格式仍按原冻结只读认证，不能把文档目标写成代码已移除。

输入/提示/响应改变时准确形成新请求身份，保存实际原答和意见；旧原答、Schema、来源和摘要保持。后续实施须同时覆盖Assembler、RequestFactory、Runtime/Executor、Prerequisites/Validator、Publisher及checkpoint/artifact Reader；不另建业务修复框架。

## 历史只读认证／既有首轮实现与待移除规则

### 最小共同机制修复：保留已发现的全部不同问题

以下记录清理前共同机制工作及实物，不构成本轮代码实施或新调用授权。追加最多22次的许可保留为上限，尚未启动；模型调用仅用于根因修复后的必要差异验证。旧32次研究结果、失败和原账本不改。

新的零模型探针使用两份本次新原答与原正式JAR，保存于`.workspace/reading-responsibilities-controlled-trial-20261110/root-mechanism-minimal/probe-results.json`。两份原历史回答的验证报告均精确复现。采购的正常全检查只保留该关系的QUOTE_MISMATCH；单独执行同一真实端点检查得到BINDING_INVALID，说明不是“没有端点检查”，而是已有检查发现的问题被同记录首次invalid规则遮蔽。财务同一指标先验引文只报错引、先验引用只报不存在的量。这是跨类别的同一程序断点，不是业务ID规则。

既有首轮整改在Validator及规则冻结接线中新增`ontology-use-validation-with-distinct-record-issues`，保留旧`ontology-use-validation-v2`及null规则原行为。新规则的invalid记录集合仍唯一；issues收集所有实际执行检查发现的不同问题，按完整Issue值去重并保留发现顺序。不得宣称发现所有语义错误。其中曾沿用公式元数及依赖等旧检查；元数及业务形状限制现列为待移除，新生成不再运行，真实引用与来源检查保留。

RequestFactory、Runtime、FrozenSourceRouting、UseExecutionContext和PersistedExecutor共同支持精确规则值。新准备冻结新规则并形成新指纹；恢复／独立读取从旧冻结准确取原规则，不按当前默认重算。未知规则拒绝。模型输入、提示、Schema、原文和引用权限均不改变；旧原答不冒充新指纹下的调用。五文件及公开接口形状不新增，诊断数组已有表达能力。

验收先用中性小夹具证明同记录的错引和不存在引用都能报告、重复问题不重复、正确兄弟与有效／隔离记录集合保持；再用上述真实原答对比旧／新规则。必须先观察反例失败再最小实施。旧配置／报告／指纹兼容另验；定向编译测试串行，不运行全仓、不启模型、不改运行状态。

直接反例已完成RED→GREEN；完整诊断及下述归属交接合计73项直接检查通过，含共享配置准备、发布与新JVM读取的小夹具。相对本单元前冻结SHA，十个已有生产文件合计新增119行、删除24行，其他既有改动不计入。当前为正式target/classes定向编译验证，发布JAR仍为此前版本，尚未宣称完整生产交付。固定相同前置时，请求正文、提示、Schema与原规则逐值相同，规则进入新指纹；新首轮报告增加真实问题后，其前置诊断及后继指纹可能改变，不能混淆这两种比较。

后续边界：二层已知问题生成与关闭主要支持引文修复，完整问题送达不等于权限与整记录复核已接通。当前目标不再为每种业务错答补齐该语义闭环；一般阅读意见可保存，来源、引用和实际传递问题按真实断点处理，不新增第三层或恢复全量历史树。

#### 同一根因链的必要归属交接

新报告复核暴露出Owner与Field混用：Validator在`invalidate(relation, ..., bindingPath, ...)`中知道准确关系owner，但只保存问题位置bindingPath。Handoff按问题位置与记录路径做前缀匹配，bindingPath在关系记录上层，不能找到该owner；另一方面子记录问题也可能被误挂给其父记录。不能为此猜业务归属或把问题指针改成更方便匹配的位置。

新规则报告另存程序侧`recordDiagnosticOwners:[{diagnosticIndex,recordRef}]`，保留准确owner和真实问题位置；无准确owner的全局诊断仍无归属，不强配。old/null规则不写此字段。索引绑定去重后的诊断顺序，owner必须是同任务、确实存在且在本报告隔离目录内的正式记录；重复索引、越界、跨任务或未知记录拒绝。私有结果及正式source-map保留并由重开复验，不能外部自造已验证标记。

Handoff消费此准确映射；有声明则只送该记录，不再向父记录前缀扩散；没有声明的旧报告沿旧读取规则，不改旧结果。映射不存在／无效不能回退猜配，仍明确隔离。程序归属索引不进入LLM：在现有Prerequisites.Snapshot拥有者处统一排除此纯机器侧字段，完整原报告在Store保留；published-reference证明比较使用同一投影。不能每个调用方另写一套删字段，也不能删除实际问题内容。

为闭合这条直接断点，必要接点追加UseValidationReport、UseJobOutcome、UsePrerequisites、NativeReadingHandoff四个已有职责（总计十个生产文件，不另建模块）。先扩直接反例验证准确owner能跨保存重开交给二轮且正确兄弟保持，再实现。新诊断子形状由新冻结规则选择；旧报告形状严格保持，新私有Reader显式识别两个形状。正式发布和独立重开验证前不算生产通过。

真实模块复验见本批`root-mechanism-minimal/probe-results-after-code.json`：采购绑定问题保留原位置`bindings/0`，准确owner为其下`relation`；财务缺量分别归于实际基础量和指标。两份旧原答的原验证报告精确重现，新规则下有效／隔离记录集合保持。采购程序报告4129→9238B、财务15627→43897B，包含新增问题和程序owner索引；owner索引不进入模型前置。此测量不是完整模型请求或生产性能结果，也不证明二轮已经纠正这些问题。

#### 普通关系只选择一次端点，保留原引用方式

实际同一采购原答的alias选择与完整typed引用矛盾。程序已有检查，但让模型维护两套地址本身仍是可消除的输出负担。已有SOURCE_UNITS／GROUPED能力同时捆绑单次端点选择、单元式引文及候选佐证，不能为修第一件事直接启用全部能力。真实组装模块探针中，启用整组会给本例未压缩输入增加192853B、Schema增加10707B，主要是新增引用目录；不是最终出站测量，不能直接外推token或识别率。

薄改只分离端点表达：新语义能力`SELECTED_ENDPOINTS_WITH_QUOTES`使用原scoped输入、原候选状态、原引文结构及权限。模型只输出已发菜单的双方key及`FIRST_TO_SECOND`／`SECOND_TO_FIRST`；关系内不再重复填写`fromEntityRef`／`toEntityRef`。程序从准确私有端点目录解析方向，复用已有ReferenceResolution载体及下游typed引用，不按名称或业务表推断。新回答使用独立语义Schema身份，不能把这种raw冒充旧双地址回答；旧Schema、原答及冻结按原协议重开。

生产接线先沿ReferenceReadingCapability、UseWireContract、RequestFactory、UseResponse、ResultValidator、UsePrerequisites核模型请求及解析，再沿Runtime／Executor／ExecutionContext核正常准备、冻结和执行。ArtifactReader、CheckpointReader及目录／派生消费者中现有v3判断逐处区分“程序解析端点”和“单元引文”，只改实际需要解析端点的接点，不扩大证据权限，不整体替换所有版本判断。提示只说明选择和方向，不预填任何业务选择。新写入绑定新协议、Schema及提示摘要；旧产物不能因当前默认切换而改变。

独立读取补充门：新回答沿现有携带outputSchema的多态OUTCOME保存，不新增五文件字段；读取器不能仅凭已知URN接受它。既有ScopedProjectionVerifier须认证所属run及准确冻结；有界FrozenSourceRouting保留modelProtocol、validationPolicy两个小值，正常批次以二者区分新旧Schema。新语义回答没有该认证器、协议不对应、旧冻结或重算Schema不等时必须拒绝。程序端点解析与引用权限分开，不能把该分支接入专用于单元式引文的旧关系替换授权；新关系纠正仍须已有具名权限与独立核对。

正式零模型纵切必须覆盖协议选择的全部拥有者：正常Runtime准备、Executor派发、Publisher重新认证都从同一ReferenceReadingCapability规则取得普通关系协议，不能从发布行布局或配置年代猜测。真实中性CLI反例先后定位到资源核验只认旧普通分支、Publisher把普通分支重算为旧双地址请求；两者属于本轮新能力接线缺口，不是新的模型错答根因。通过该最小正式门前，不派发真实业务调用；不靠放宽来源、指纹或请求比较通过。

直接验收：同一两端选择不可能生成互相矛盾的第二套地址；非法key、错误固定场景和越权引用仍拒绝；反向关系、自环及不同角色保持。正文、用途、调用、前置及来源不变；不新增单元目录或正文读取。实际Factory出站与Schema须计量，新请求指纹必须改变。先用中性反例及真实材料的模块I/O验证，再在最小正式目标上做新Luna阅读和独立核对。此机制仅消除表示矛盾，不保证模型会选择正确业务对象，后者仍须独立业务核对。

当前整记录重核探针也有明确边界：真实财务Luna已采用PATCH回填旧首轮后，引文仍被拒绝。原首轮前端正文包含19段物理保留区和NON_SOURCE_GAP，新PATCH引用同源原文件的完整连续范围；不得仅反转源编号就宣称已经重核。后续重核必须分别认证旧未改依据和本轮准确补文／引文，不能扩大旧出处权限，也不必重做源码采集。现阶段只有隔离探针，不是新增业务采用。

2026-11-10已批准[对照先行实施计划](../../plans/reading-responsibilities-evidence-validation-implementation.md)。先冻结事实及四业务32次以内真实对照，不先展开整套二轮补救。该批准不恢复6819整批运行，也不重做源码采集。

实际[有限对照](../../reviews/reading-responsibilities-controlled-trial-20261110.md)未满足推广门：10 READ＋10 CHECK新答，另6次环境失败计账未重发，完整两次重复未达。B采购漏答、财务悬空及库存同输入不同结果均保留；A和B都改善主单边界不能归因于B。邻接源编号不进入生产默认请求。已确定的引用问题与单次端点表示差额分别保留；计算业务规则不再列为程序保证正确的待修门，不以更清楚索引声称模型语义已改善。研究CHECK错误索要recordType/jsonPointer不属于真实首轮证据合同；代码引用实际使用category/path，确定性引用存在性由程序检查。

首轮从一个具体用途及必要调用链识别局部对象、关系、属性、规则、量／公式，输出候选、明确未知、完整问题和出处。局部识别、引用核对、计算解释、业务绑定均属首轮；第二轮在此基础上核跨用途边界、联系与口径，定向纠正、独立核对、采用，不再恢复全部源码与历史。

已核实首轮程序缺口：UseCheck.invalidate仅在invalid集合首次加入该记录时追加issue，错引先发生会遮住后续不存在量的引用。原93份回答中31份有本答不存在的实体／量引用；92份含错引检查不能据此算业务错误率，145条数量完整性诊断也须另核契约与业务语义。正式修改须新规则、新指纹，旧报告按旧规则保留；invalid记录与不同问题列表分开，不因同记录重复而吞错，正确兄弟保持。

普通关系阅读同时填写别名／完整端点会发生互相矛盾；既有单次选择、程序解析能力应沿正常配置接入，旧冻结保留。程序消除地址矛盾不能替模型判断具体业务角色。邻接源编号仅是候选呈现：正文不变、索引来自准确sourceUnits，旧投影拒绝新增字段，因此先真实对照再决定迁入，不能修改旧映射迁就错引。

完整程序台账留程序侧，模型只读必要用途、问题和出处。旧业务完整性约束及valueSummary阶段标签从新生成要求移除；保留实际原值、未知和来源，不为凑标签虚构阶段。当前阶段只证明机械断点及I/O可达性，尚未证明新Luna理解改善。

本文件拥有证据准备、选材和容量职责；下文具体`ontology-use-input-v1`及后继版本保留各自历史合同，业务资格门不作为新目标。当前实现与版本见[主设计](README.md)。历史私有v8与公共request-v8的L/C有限交付保持；后继私有v12已接scoped REFERENCE／BUSINESS_BINDING、准确多主体端点和共享预算的正式消费者，不能再描述为尚未接通。各阶段实际语义与容量仍由所属收据限定，历史740个L/C准备结果不作当前全系统结论。模型只读原文及必要连接，完整技术分析结构留在已有材料产物。旧input-v2／response-v5 reader不自动接收本合同；源码保真、选材充分和业务语义分别验收。

第二大层还必须交接准确原答、原审阅／采用范围、历史处置和来源，不能只传精简显示记录；数据及实际消费要求见[业务视图推导§三](business-view-derivation.md#三交接数据每个结论能找到原答状态与来源)。这些状态主要供程序核验，不要求把全部审计／原答树再次喂给模型。新一次补读仅装配本目标的必要材料、current与待修面向，实际出站只出现一次；不能用追加全库台账替代缺少的具体调用／异常依赖。

**待实施的后继合同：**[模型证据与程序审计分离](model-evidence-and-memory-separation.md)将“完整前置/诊断原件保持”与“模型实际可见表示”分开。本文现行四kind仍把完整前置诊断放入input，Validator与Schema也消费该input；不能按新设计直接删旧字段。只有新规则完成发送、目录授权、校验、保存及独立重开后，才可用简洁投影替代出站中的机器台账。原件保持不变不意味着每个模型请求必须重复全文；状态的业务/证据边界不能随诊断文字一起消失。当前原全链暂停，不启用新表示。

版本分支说明：本文scoped四kind的private config-v12仍按原合同读取；新的零阅读业务视图派生使用独立private config-v13／具名plan-v5，核完整历史输入及已审决定后发布producer-v7。v13不放宽v12／旧plan-v4的privateImport限制，也不重派原395职责。新material／response-v2的固定槽只发送目标面向、请求类别和来源角色，准确目标引用留私有source-map；完整历史状态用于程序核验而非重复作为模型阅读材料。具体闭合字段与成熟度见[业务视图推导](business-view-derivation.md)。

## 1. 输入、拥有者与输出

历史有限续跑R请求在`task`明确登记`correctionPolicy=REPORT_ONLY`；新B登记`correctionPolicy=DEFERRED_TO_DIAGNOSTICS`且纠错提案数组为空；旧五量族、指标、状态和完整前置当时保持，与对应提示和动态Schema共同冻结；保留真实原文、完整前置和问题报告，不要求本次生成旧记录的完整replacement。缺字段的历史输入保持FULL_REVISION，策略未知则拒绝。修复发送不重跑已完成的12GB全局证据准备：实际已保存请求复核来源、任务和证据字节后，只更新明确记录的策略、提示、Schema与新请求指纹；尚未具备真实前置的B不得伪造回答。详细边界由[阅读补充](nonfatal-reading-continuation.md)拥有。

非致命继续阅读的既有Assembler、动态Schema及验证消费者以`pendingReadingCandidates`登记原诊断，原`validReferenceCatalog`保持。旧CURRENT/类别/诊断资格只供历史分派认证；新阅读按实际存在、来源、范围和权限组织原记录，不因GENERAL、多主体或旧业务校验失败而失去阅读资格，也不按名称猜选端点。可读不等于语义正确或正式接受，详见[阅读补充](nonfatal-reading-continuation.md)。

输入必须明确绑定 Step05 publication、冻结源basis、Java索引、可选持久化索引及其准确版本、前端请求目录、有效排除配置。不猜文件形状，不从本机任意checkout补文，不由坏源运行自动触发重扫。

首轮技术补充按已认证的 Step04 描述符和正文 producer 精确分派：index-v1 对应 `persistence-analysis-v2`，index-v2 对应 `persistence-analysis-v3`；共同校验 R0／R1／R2 祖先、索引声明的导航引用和 source snapshot。EntryEvidence v2 已声明的 application discovery、navigation 和 persistence 必须与补充材料同链。标准 scoped 新执行使用冻结 config-v38 的 `firstLayerRules`，以 v2 规则解包 EntryEvidence v2 的确认及候选请求，保持 requestId、页面身份、请求字段和有序参数；确认请求缺身份、页面上下文身份不符形成准备缺口。同一页面上下文可以属于多个准确匹配的请求，每个请求仍保有独立用途。旧 v12／v16／v30 仍按原准备规则重开。真实保存的合成技术夹具已经配置 start、脚本化执行与独立 JVM inspect／任务结果查询，查询结果与实际捕获回答一致；它使用测试前端全跨度投影器及 fake Provider，只证明有限交接，不证明业务语义。其余负例和历史跨策略重放状态见[整改计划](../../plans/evidence-ontology-bidirectional-audit-remediation-20261105.md)。

程序产出 PreparedUse 与 UseTaskManifest，含：

| 字段 | 重要内容／消费者 |
| --- | --- |
| sourceBasis、upstreamRefs | 源快照、排除和产物身份；仅程序准入／重开可见 |
| entryInventory | 每入口材料位置、可用／未收集理由；覆盖分母不丢失 |
| useInventory | useKey、entry成员、页面／事件／请求分支、来源选择项、字面参数、真实匹配状态 |
| bodyStore、sourceUnits | P02材料及单次模型请求内去重；每身份保留用途／来源，不把同文当同实体。当前P03各任务recipe仍保存完整sourceSet正文，跨任务全局单实例尚未实现，归原12／21 |
| dependencyReceipt | 已提供、定向补入、可选缺口、必需缺失；每项说明触发依赖和实际字节 |
| compressionReceipt | 去重复表示、Vue展示移出、正文裁剪分别记录，原始与最终字节可核 |
| candidateIndex | 技术重合、字面请求匹配等候选；保存机制、成员和未确认状态 |
| tasks | L/R/C/B kind、输入用途、前置任务、源码集合、构造配方、合同及提示版本 |
| preparationState | READY／MISSING_REQUIRED_SOURCE／INVALID_SOURCE_SHA／PARTIAL_INDEX；表示 P02 准备结果，不冒充全局运行终态。请求容量与不可接受 basis 由各自请求准备／验证路径报告，不作为该字段的额外枚举值。 |

所有新增正文回到同一 source map 和实际请求，不只在磁盘存在就算已经给模型。补齐先于对应请求；模型运行中不另启工具导航或补读对话。

## 2. 用途清单：接口不是唯一业务起点

### 2.1 清单构造

1. 取保存的 pageContext、requestUses、candidateRequestUses 的并集，按原始身份定位页面、业务事件和请求分支。不能因 pageContext 为空删掉一个有真实请求的用途。
2. 同一用途的请求包装、回调及选择成员按已有relatedSources／scope／连接登记归组。成员有冲突或多归属时保留缺口，不按名称猜。
3. 页面操作根形成 LOCAL；同一页面不同业务操作／独立请求路径分别保留，原技术身份重复别名仅程序去重。页面标签本身不能自动造一个新实体。
4. 每个来源选择保留独立 selectionKey、所属use、真实参数、条件、回填位置。一个页面两个来源选择不能合并为一个来源角色。
5. 后端入口没有前端时形成 BACKEND_OPERATION LOCAL，保留“未观察到前端”的限制。unsupported来源独立记Gap，不伪造页面。
6. 记录每个原前端阅读项到用途根的映射；遗漏、重复冲突、未处理页都保留。登记覆盖不代表源码语义全集。

实验中的14个 PAGE_OPERATION 根、53项前端阅读、后台I54只是固定E116输入的实际数量；不得写死在算法或Schema里。每用途中保留局部明细和参与者，主交接采用模型实际识别及其条件；程序不强制主实体标签或业务名称，泛化可作为识别效果问题如实报告。

#### 2.1.1 页面驱动的已存任务选区

已实现的 `OntologyTaskPlanner.selectFrontendUses` 接收同源同材料身份的 P02 和已存 UseTaskManifest，以及显式追加的入口集合。它只从 `useInventory` 的 `PAGE_OPERATION` 根取 useKey，按完全相同的 alias 在 `sourceMap.aliases.uses` 查找唯一、角色同为 `PAGE_OPERATION` 且有非空 entryId 的归属。缺失、重复、冲突、角色不符或格式错误均保留带 useRef 的缺口，不从页面名称、路径或共享后端猜归属；不同页面用途各自查找，即使它们共享后端。显式追加入口与页面入口排序取并集；未知追加入口仍保留在选区并登记缺口，不制造归属。

选区时 planner 只复制这两个有限的归属数组并读取缓存身份，不读取完整正文或原始入口材料。

直接任务来自已存清单：entryIds 非空且每个成员均在入口并集中的任务全部入选，不限制 kind，独立 COMPUTATION 也适用。随后只沿实际 dependencyTaskRefs 递归补齐，记录每个补入任务的直接父任务；最终任务为直接任务与依赖闭包的并集，排除项为完整已存清单减去最终集合。不会重新计算技术索引或沿技术邻居扩张，也不改写任务及 recipe。

结果提供排序的 typed 列表和防御复制的紧凑回执，绑定 sourceMap SHA 与 manifest fingerprint，并记录页面／追加／并集入口、直接任务、依赖及父任务、最终与排除任务和缺口。当前生产已实现 planner 级选区；CLI 冻结与新请求接线仍在实施。

#### 2.1.2 页面选区进入统一冻结合同（实施中）

新入口由显式 `start --scope frontend-registered` 选择。公共 `repository-run-config-v5` 仍保留原两个选区数组字段；旧显式模式的非空 SINGLE 门和旧 v7 请求／v8 冻结严格不变。仅新 scope 模式可用空数组表示没有旧任务限制；非空的目标对应旧任务集只能把程序生成的页面范围收窄，不能扩大。`--include-entry` 是唯一追加非页面入口的方式；未登记、缺失或歧义归属保留 gap 并在模型前阻断，不按名称补齐。完整技术索引与已存 use manifest 不因选区缩小而重算。

页面范围在同源 `OntologyUseExecutionPreparation.prepareSourceAligned` 得到 `OntologyUseMaterials` 与 `UseTaskManifest` 后调用 `selectFrontendUses`。该 typed 回执保存完整页面候选及其依赖／差集；没有旧显式限制时，候选任务就是最终任务。有非空旧 SINGLE 限制时，仅用旧映射求允许的直接任务集合，与页面候选直接任务相交，再沿真实 `dependencyTaskRefs` 补闭包。原候选回执保持不变，最终任务另存于 v8 请求、`useExecution.expandedTaskRefs` 和 `selectedTaskRefsSha256`；重开须重新推导交集及闭包并逐项比较，不能仅比任务总数或自述哈希。最终 use task refs 经 `UseTaskManifest.task(ref)` 取真实任务；不能把默认页面范围送入旧 `expandSelection(single,pair)`，因为旧映射会漏独立 COMPUTATION。准备期可暂持未解析的范围请求，最终排队请求必须持具体非空任务、已核材料／清单身份和回执；空范围、身份不符及缺口在 Provider 前失败。

非空旧限制通过现有 `expandSelection(explicitLegacyTaskRefs, [])` 取得允许的 use-task 集，避免为读取旧映射复制整个 manifest；仅用该集合与页面直接任务相交后重算依赖闭包。v12 独立重开使用分段 canonical 校验，验证封闭字段、摘要和身份；preflight 从已存范围与预算重新准备，并使用已存 frontend tool／locator 身份。当前公共配置的旧 SINGLE 限制必须与冻结限制一致，重新生成的完整冻结文件、引用、请求及来源基准均须相等。此校验不执行 scoped 任务；scoped LOCAL/C 的私有选区绑定准入、真实执行及发布已通过直接验证；R-only真实L前置、R-v2执行/发布及fresh Reader也已有限通过；共享预算证明及现有Store/Provider转发有独立针对性检查。B/default与全部来源补读仍未接通。

本轮统一未发布的私有 `model-job-execution-config-v12`，只设一份封闭根字段：旧公共配置、来源、manifest、outputControls、modelSettings、selectedScope，再加 `useExecution`、`refinementExecution` 与 `orchestration`；use 与 refinement 按分支恰好一个为非空。`orchestration` 固定承载以下职责，后续 kind／前置／协议／预算直接填同一字段表，不另增旁路 v12：

| 字段 | 冻结含义与首波边界 |
| --- | --- |
| `scope` | 封闭字段 `mode=FRONTEND_REGISTERED`、排序的 `includeEntryIds`、`explicitLegacyTaskRefs`、完整 `ontology-use-scope-selection-v1` `receipt`、`selectedTaskRefsSha256`；重开逐一核身份、成员、闭包与摘要。 |
| `readingKind` | 可为 `null`，表示按 `Operation` 保留默认 DAG 阶段；显式值仅从正式 `OntologyUseKind` 四值选一个。LOCAL 和独立 COMPUTATION 已通过限定真实消费者验证；R/B 仍待实际前置和响应 v2。 |
| `prerequisiteRuns` | 首波为空数组且拒绝 CLI 传入前置；后续每项绑定真实已存 run／checkpoint／来源身份，不从“最新”推断。 |
| `modelProtocol` | 排队／冻结／预检与实际 LOCAL、COMPUTATION 消费者按各自响应 v1 URN 绑定；模型可见输入 v2、输出 v12／公开 v4 产物已有限定直接验证，R/B 待响应 v2。 |
| `budget` | 新 scope 模式冻结封闭字段 `maxStarts`、`maxConcurrency`、`quotaScope`、`cohortId`、`sourceBasisSha256`、`completeGeneratedEntryIds`、`cohortMaxConcurrency`。`--max-starts N` 是通用正总额；`maxConcurrency` 是本次 `maxConcurrentJobs` 的实际有效池，必须满足 `maxConcurrency<=cohortMaxConcurrency`，不得静默截断；同一 cohort 的上界按 `cohortMaxConcurrency=min(8,maxStarts)` 冻结，不能因有效池变化重置额度。cohort 由已核 `SelectedSourceBasis` 的规范 SHA 和页面选择器完整有序 `entryIds`（kind、旧限制和核心子选前）通过既有 Store 工厂推导，排除 run／kind／提示／最终任务；来源、入口、总额或上界漂移在 Provider 前拒绝。旧模式预算合同不变。直接 scoped Agent 在读取 corpus／创建配置前，还必须从持久化请求引用重开该 journal 中的 v12 文件，以完整文件 SHA、原始 journal 真实路径和七字段预算绑定 typed proof 与已重算的来源／页面／cohort。该检查每次 scoped execute／直接 Agent 调用额外顺序读取一次完整冻结文件，流式跳过大型 manifest，不额外物化整份 manifest；它不证明端到端内存问题已解决，后续性能单元须计量此 I/O。LOCAL/C 的 Runtime→现有 Store/Provider 预算转发、两项直接 Agent 篡改拒绝和八项新旧控制已通过定向行为验证；R/B 与 scoped refinement 消费者尚未接入。 |
| `identity` | 封闭字段 `sourceKey`、`materialFingerprint`、`useManifestSha256`、`scopeReceiptSha256`、`executionBindingSha256`；与已有冻结 `executionBinding`／`modelSettings` 逐一相等验证，不以路径或名字替代。 |

新公开 `analysis-run-request-v8` 在 `OntologyRunInputs` 第十项保存可空的有限 `ScopedSelection(mode, receiptSha256, readingKind, prerequisiteRuns)`；旧九参构造委托 null，继续编码严格 v7。只有非空 ScopedSelection 进入 v8，其 `selectedTaskRefs` 代表最终非空 use task refs，不能制造旧 singleton refs 绕过门。完整回执保存在 v12 `orchestration.scope`，v8 持回执 canonical SHA、最终任务及 kind／前置身份；准备期的未解析范围只留内部、不可作为排队请求保存。新请求／私有冻结／独立重开的身份、任务成员和回执摘要必须同验；排队／冻结／预检与 LOCAL/C 的限定执行消费者已通过直接验证，R/B 仍未接通。

当前实现进度：请求 v7/v8 编解码、scoped start、v12 独立重开、真实来源／证据／技术准备、页面用途选择与旧任务显式收窄均已接线；非空旧限制的两入口真子集反例已通过。CLI 支持 scope、追加入口、通用 `--max-starts` 与 `--reading-kind`；start 不启动 Provider，preflight 重推候选／闭包并核冻结身份。LOCAL Step06 和无假 Step06 的独立 COMPUTATION Step07 已通过实际 scripted 执行、v4 发布、fresh Reader 和公开 raw 查询；旧 v11 single→catalog→JSON／Markdown／HTML 正控同轮通过。私有上下文缺失会在来源加载与 Provider 前拒绝。历史 370／395 typed 对账由 6GB Java harness 精确通过，但不证明端到端吞吐或容量改进；新共享预算的 v12 Runtime 转发、直接 Agent 冻结预算／原 journal 拒错及有限兼容控制已通过定向验证；R-only真前置／响应v2有限纵切已通过；B/default、核心99到完整395的同scope优先执行及公开任务查询仍未完成，业务调用保持关闭。

<a id="213-scoped-kind-与真实前置的统一-v8v12-合同"></a>
#### 2.1.3 按用途阅读及真实前置的统一合同

现有 scoped public request-v8 与 private frozen config-v12 保持唯一封闭请求／配置版本；scoped request-v8 以第十项 `ScopedSelection` 一次性扩成封闭的 `mode/receiptSha256/readingKind/prerequisiteRuns`；现仅含两字段的内部暂存请求不是对外历史版本。`readingKind` 可为 JSON null，表示所请求 `Operation` 的默认阶段；非 null 时只取现有 `OntologyUseKind` 四值之一，精确收窄到该单一 kind。`prerequisiteRuns` 是按准确 module publication reference 排序去重的有限数组；每项同时绑定来源 run ID、checkpoint reference、sourceKey、useManifestSha256 及该 checkpoint 实际 outcome taskRef 集的 canonical SHA。CLI 的 `--prerequisite-run` 仅用于定位已存 run，不能把用户所写 run 名称直接当成果证明；排队前从已保存 checkpoint 和 receipt 重开填上述值，preflight 在 Provider 前再独立重开核对。公共 v8 与私有 v12 `orchestration.readingKind/prerequisiteRuns` 逐项相等；v12 的统一 `identity`、`scope` 与 `useExecution` 同时绑定最终 taskRefs 和原页面候选回执，不能只验个数或自述 SHA。旧九参构造、null scope 的 v7 exact 字段和旧 first-round 规则不变。

scoped run 保留现有 manifest DAG 的默认批处理：`selectedTaskRefs` 是最终冻结的完整选区，非空旧显式限制可将原页面候选回执收窄；执行阶段从该集合按真实 manifest 任务和所请求 Operation 求精确交集。`readingKind=null` 时，`Operation.SINGLE` 的默认阶段是实际选中的全部 LOCAL，`Operation.CATALOG` 的默认阶段是实际选中的全部非 LOCAL（COMPUTATION／REFERENCE／BUSINESS_BINDING）；非 null 则再精确收窄为指定单一 kind。显式 LOCAL 只可配 SINGLE，显式 C／R／B 只可配 CATALOG。默认 CATALOG 不得静默截成 C、伪造已有 L checkpoint，或要求拆成四次 Skill 运行。LOCAL 走 Step06，`firstRoundCheckpoint=null`、`prerequisiteRuns=[]`。C 走 Step07，必须核每个选中 C 的 `dependencyTaskRefs=[]`；真正 C-only 阶段允许 `firstRoundCheckpoint=null` 与空前置，不产生 Step06。当前 `OntologyPairDiscovery.discoverUses` 可用空 LOCAL 结果执行这类 C，新的 scoped 发布和 Reader 须独立支持无 firstCheckpoint 的真实 Step07。R／B 对每个目标 task 抽取且只抽取 manifest `dependencyTaskRefs` 指定的真实 snapshots，所得 taskRef 集必须恰等于该目标 deps；一个真实前置 checkpoint 可另有不相关 outcome，例如完整 93L checkpoint 内合法 R 只需两条 L，不能因此拒绝该 checkpoint，也不能把其余 91 条发入此任务。所取记录的 kind、来源、manifest、响应和有效记录目录逐项核验；缺、重、歧义、未就绪在 Provider 前拒绝或按既有具名依赖阻断，不从最近一次运行、相同名称或技术邻居推断，也不为多主体做 Cartesian 扩任务。

新 scoped CLI 的 `--reading-kind` 只作可选的精确单 kind 收窄；省略时使用所请求 Operation 的默认阶段，不以缺少 kind 拒绝。首波目标为默认 SINGLE 的 LOCAL、显式 C，以及实际阶段仅含 C 的默认 CATALOG；LOCAL 与独立 C 的限定端到端验证均已通过；默认 CATALOG 阶段含未就绪 R/B 或显式 R/B 时，在真实前置和 response-v2 接通前于 Provider 前拒绝，不能截断为 C。`--reading-kind` 与 Operation 不兼容或在旧模式使用 `--reading-kind` 仍拒绝。`orchestration.modelProtocol` 对 L/C 绑定其实际 v1 response 合同，R/B 后续绑定真实 v2 合同；其余 `scope/budget/identity` 字段沿本节已冻结的单一 v12 表。显式 scoped `prepareSourceAligned` 只在新入口调用：模型可见 `ontology-use-input-v2` 是原 kind 专属输入的封闭字段加根 `schemaVersion`，原 `task/bodyStore/sourceUnits/uses/necessaryLinks/technicalGaps` 与 kind 专属字段仍由现有装配器生成，分隔段只标示已核物理删段，不注入 run ID、客户路径、历史答案或伪造前置。新 `ontology-use-request-fingerprint-v3` 在原 v2 预像的 manifest、完整 input/sourceMap/组织收据、准确 prerequisites、提示、Schema、profile 与 executionBinding 之外，另绑定已冻 `scopeReceiptSha256`、最终任务摘要、`readingKind`、真实前置 checkpoint 列表及协议版本；重新准备的实际出站 input/Schema/提示字节与指纹必须一致。旧 prepare、旧 input 形状及 fingerprint-v2 不被改写。scoped LOCAL 的直接 Agent null-context 拒绝与缺少 v4 policy 的 preflight 拒绝已在 Provider 前通过限定验证。新 scoped 首层发布合同及独立重开版本门见[响应合同§11.6](source-first-response-contract.md#116-scoped-首层-v4-发布与重开目标)。

下一 scoped R/B 接线的封闭协议选择是：实际阶段仅含单一 kind 时，`orchestration.modelProtocol` 保存该 kind 的真实响应 URN（L/C 为 v1，R/B 为 v2）；默认 CATALOG 的实际阶段同时含多个 kind 时，保存批次标识 `urn:sourceanalysis:ontology-scoped-catalog-v2`。批次标识只表示按 native manifest 中每条任务的 kind 精确分派 C-v1／R-v2／B-v2，并非模型回答协议，不得直接传给单条模型请求。准备、冻结、独立 preflight 必须根据已冻最终 refs、Operation、nullable readingKind 与 native kind 集重新推导该封闭值；不接受任意字符串，也不把只有 C 的旧 v12 无前置分支暗改成混合批次。R/B 的每个已存前置引用和实际 publication／outcome 身份同时保存在 public v8 与 private v12，Factory 的新 v3 指纹也须绑定相同有序引用；只在请求中记引用而在实际准备时丢掉它，不算接通。

版本资源按实际将执行的 kind 冻结和重核：旧 L/C 分支继续沿现有 `use-first-v1` 六资源；仅 R 的新阶段使用 v1 `common.zh.txt`、v2 `reference.zh.txt` 与 v2 `output-contract.zh.txt`，仅 B 使用同一 v1 common、v2 `business-binding.zh.txt` 与 v2 output contract。新阶段 `resourceDigests` 用带版本目录的封闭键（如 `use-first-v2/reference.zh.txt`），以免两个 `output-contract.zh.txt` 冲突；实际 C/R/B 混合的准确资源集合是 v1 common／computation／output-contract 加 v2 reference／business-binding／output-contract，R-only 与 B-only 分别只取 v1 common 加对应 v2 kind／output-contract。混合阶段冻结各实际 kind 所需资源的确定性并集及实际 response-v2 schema／wire 代码摘要；排队和 Provider 前 preflight 对 exact key 集、原字节、摘要、阶段 kind→协议映射作同一核验。旧仅 C v12 的 v1 资源全集、未带版本目录的键及摘要必须按原分支精确重开，不因新增 R/B 放宽或升级。当前生产只接通 L/C；R/B 和混合阶段在上述身份、资源及消费者接通前继续于 Provider 前拒绝。

目标公共输出采用一个 `analysis-run-output-v12` 分支，不新增第二种 public request 或 private config。`OntologyRunOutput.Kind.ONTOLOGY_SCOPED_SINGLE` 只允许真实 Step06 `singleCheckpoint` 非 null、`catalogCheckpoint=null`；`ONTOLOGY_SCOPED_CATALOG` 只允许真实 Step07 `catalogCheckpoint` 非 null、`singleCheckpoint=null`。这两个 scoped kind 仅编码为 output-v12，`ontologyOutput` 仍是原有封闭字段集合，以 kind 与准确 reference 区分阶段。旧 `ONTOLOGY_SINGLE`／`ONTOLOGY_CATALOG` 保持 output-v11，旧 CATALOG 的 first checkpoint 必须非 null；v11 decoder 明确拒绝 scoped kind 和 first checkpoint 为 null 的旧 CATALOG，v12 decoder 明确拒绝旧 kind 和错误 checkpoint 形状。不制造 Step06、不自动升级、不宽容旧 wire。output-v12 的严格分派与 LOCAL／C scoped 路径已通过直接验证；R/B 混合阶段仍未实现。

`FileSystemAnalysisRunRegistry` 必须按精确 discriminator 保存并重开 output-v12，且将其匹配到 `scopeSelection` 非 null 的公共 request-v8：Operation 正确、`firstRoundCheckpoint=null`，并精确核对 output-run owner、evidence、sourceBasis 和 manifest identity。旧请求与 v11 output 继续严格精确匹配 first checkpoint；scoped v8 请求不得通过旧 v11 ontology output 完成。

旧 `AnalysisExecutionIntent.CONSOLIDATE_ONTOLOGY` 继续强制 `upstreamRunId` 非 null；新 `CONSOLIDATE_SCOPED_ONTOLOGY` 仅表示 scoped CATALOG，要求 `upstreamRunId=null` 且无 first checkpoint。`ConfiguredRuntime` 仅在 v12 preflight 之后创建新 intent；直接 Agent／Executor 的请求形状检查在 Provider／corpus 前依据保存的公共 scope／v8 核验该 intent。不放宽旧 intent 构造器或通用执行路径。

### 2.2 技术关联规则（保留）

每入口去重技术项为 METHOD／STATEMENT／TABLE。先排除配置项，再令A、B为双方项数，C为交集数：

    数量门槛 = (A>0 且 C/A≥5%) 或 (B>0 且 C/B≥5%) 或 C≥10
    具体线索 = 至少一个共同且未排除的 STATEMENT
               或声明角色／显式配置认定的 Service、Mapper METHOD
               并且该具体项的出现频率≤20
    入选 = 数量门槛 且 具体线索

阈值属于冻结profile配置；比例用整数交叉乘法。排除同时影响分子和双方分母；空分母为不适用。构造／工具／异常路径的技术项可用于筛选排除，**不因此删除其源码中的业务规则**。

已有同源重算为339入口、184个不同METHOD排除、944技术包对；旧1,011明细未复现。它们是数据结果，不是框架常数。postings只产生有交集的无序对，保存共同项和频次，不传递扩张A-C，不把未入选判成无业务关系。

### 2.3 来源用途候选（保留有限机制）

同一接口内部的来源选择不依赖跨入口包对门槛。读取已有SOURCE实参和候选CURRENT的字面赋值：字段／形参定位唯一且可比时，以精确字面或完整token包含产生候选。动态、冲突、缺共同字段、无候选都明确未决。不得用行业词典、中文业务名、子串凑匹配。

实际例子的 type、subType 来自保存输入，不是通用框架固定键。相同字面不证明SQL集合语义、实体同型或调用成功；只有模型结合原文可判断业务匹配。一个来源位置有N个候选，就保留N个固定比较项，不由程序按名称选胜者。

技术包对与来源候选合并清单、保留各自理由，不混同分母。跨入口中只有一般共同项而无来源选择者，进入明确的 GENERAL_LINK 调查，不能伪装SOURCE_SELECTION；这一全量扩展尚未在最新实验验收，正式迁移须单列反例和容量。

## 3. 调用前补齐：两种保真分别验收

- **原文保真**：模型实际收到的每份正文与其冻结来源一致，去重可还原原身份。
- **依赖齐全**：理解本任务关键断言所需的声明／调用／字段流／SQL已提供，缺失被明确识别。

保住旧413份正文不能自动证明第二项。早期实验冻结前端有回填及formValue拼装，未包含两个来源字段的登记依据；该历史输入缺口不能沿用为当前失败原因。当前P02已通过正式Reader补齐同basis页面、mixin及表单工具，五入口677份正文与全339入口2425份正文保真均已核对；这些检查仍不自动证明所有依赖和业务语义完整。

### 3.1 定向补齐步骤

| 起点 | 必须读取的依赖 | 结束／失败 |
| --- | --- | --- |
| 页面事件或来源选择 | 业务标签、实际事件条件、选择调用、完整回调、所写字段 | 缺声明／回调按保存位置从同冻结源补；不可定位则缺口 |
| 表单字段→请求 | 注册／声明、取值集合、合并和序列化、实际请求参数、事件至提交调用 | 动态非字面不自动判噪音；不能仅有setFieldsValue就认已传入 |
| Controller／Service | 完整方法、实际实参／形参、被用字段／常量、必要调用或实现候选 | 候选与已定位分开；不按同名方法造边 |
| Mapper方法 | 保存的声明、namespace+id、准确Mapper绑定及XML根 | 已确认绑定附机器来源；候选不升级精确 |
| XML根 | 完整动态语句、include、resultMap/extends、parameterMap、相关列／值及依赖 | 环保留；根未定保留已选完整资源或阻断必需用途 |
| 数量／状态候选 | 完整计算者、调用实参、完整SQL、默认／异常／返回、后续赋值／覆盖 | 词法候选不等于已证明完整调用链；不足不声称完整算法 |

源码读取复用 VerifiedSourceTextReader、已保存声明范围、前端语法结果和安全XML树。不重新运行JDT或PersistenceAnalyzer，不增加通用JS解释器／CFG。原索引不能定位依赖时记录 INDEX_DEPENDENCY_GAP；不得用想象补源码。必需正文补不齐标 MISSING_REQUIRED_SOURCE，对受影响任务零调用；非必需缺口允许部分阅读，但相关结论不得声称闭合。

`OntologyEvidenceHydrator`使用同源已核源码的有限词法回退识别物理调用及实参数量：字符串／字符字面量、全括号及嵌套实参保留存在性，注释不计作实参，注释或字符串内的调用形状不作为调用。恢复来源方法键按字符串值去重并保留首次顺序和不同来源；调用来源、循环终止及原源码证据仍保留。词法候选始终是未确认的 `CANDIDATE`，不是已证明的调用绑定；本单元不证明历史业务材料已修复。背景见[反向审计](../../reviews/evidence-ontology-three-phase-audit-20261025.md)。

**有限的已保存物理调用事实桥：** 配置入口从同一已保存 Step03 publication 重开 `JavaCodeIndex`，按准确 entry 将非空 `actualArguments` 的轻量 CallSite 投影到 Support；不传整个索引、目标图或重新运行 JDT。前端依赖副本保留这张表。直接恢复按 entry、callKey、callerMethodKey、`METHOD` 和 navigation UTF-16 位置匹配；递归恢复按当前 entry、callerMethodKey 和 token 位置匹配。使用前验证 caller 的唯一 catalog 所属及已核源码、site 在声明内、navigation 在 site 内、源码切片与保存表达式及调用名一致，并检查实参序号连续。只有非空实参才提供数量；候选仍受既有接收者和直接观察门约束，保留全部同量候选、`CANDIDATE` 和真实保存 callKey，不证明派发绑定。缺失或无效事实继续使用词法回退，对泛型构造类型参数含逗号的无法可靠计数情形保留 `UNRESOLVED_GENERIC_CONSTRUCTOR_ARITY` 缺口。此桥不证明 CallPair 到 SQL 或完整调用依赖。

Reader 目前只对 CALL 的 `observations` 作版本字段门；typed 空 `actualArguments` 可能来自旧兼容默认，不能证明真实零实参。旧缺字段解码的 primitive `varArgs=false` 也不能证明非可变参数；提升这些事实仍需原 CALL／METHOD wire 的字段存在性证据和独立测试。历史缺字段数量未核。

声明catalog末参数 `varArgs=true` 时，M个形参的候选允许N≥M−1个实参，包括零尾、展开尾和单个数组实参；其他声明按形参数量精确匹配，不以typeText是否有省略号猜测。此匹配不证明数组打包方式、元素类型或重载绑定。旧兼容构造补出的空actualArguments和旧缺字段解码的primitive false，均不独立证明零实参／非可变参数；将零实参／非可变参数提升为事实须核原wire版本、字段及物理site，不把默认值升为事实。历史实际缺字段的数量本轮未核。

### 3.2 机器写证明的有限支持

机器写目录只收录能够精确核对的语法：静态INSERT；动态INSERT中相同条件、相同顺序的一一列／参数叶节点；简单SET字段赋值。复用安全XML解析，禁用外部DTD／实体／网络。必要动态条件原文完整保留，不构造假运行SQL。

WriteBinding至少含 bindingKey、operation、statementRef、propertyPath、column、columnEvidence、valueEvidence、guard、mapperLink、entryCallContext。程序选定后直接附原始两侧证明；模型引用bindingKey，不再逐项抄同一列／值／Mapper三份证明。

SELECT／WHERE不算写；字段名同不证明值相同。算术SET、nested choose、条件错位、多候选、作用域不明等不自动推断，保留原文和不支持原因。已有XML绑定只证明该语句怎样写，不证明页面值已传到该语句。JAVA_CALL的from是方法拥有者时，不能当物理调用点；仍核完整原文里的调用和实参。

新增／修改分别确定：本例add路径用insertSelective，不能拿update语句证明新增。前端HTTP原记录为UNRESOLVED_REQUEST时保留此技术状态；静态业务机制可单独解释，但不宣称技术边被工具精确确认或运行成功。

## 4. 证据压缩的正式规则

| 动作 | 移出模型上下文 | 必须保留 |
| --- | --- | --- |
| 删除重复表示 | 同正文的重复签名／注解树／控制树／返回树、重复出处目录 | 完整原文中的签名、条件、返回；一份必要导航及各用途身份 |
| Vue展示投影 | 纯样式、图标、排版wrapper及展示装饰 | 页面／业务名称、事件、请求URL／方法／实参、类型字面值、来源选择及回填、表单字段登记／取值／序列化、业务条件／校验／计算／默认覆盖 |
| 提取器登记移出 | NON_LITERAL_ASSIGNMENT等诊断条目、哈希、主机路径、运行目录、长报错 | 实际动态代码和未知位置，逐调用必要候选／未展开／工具失败状态 |
| XML闭包 | 与本任务根无关的整份资源重复内容 | 相关完整语句及依赖、if/choose/foreach/bind、过滤／关联／公式及列值条件 |
| 精确去重 | 相同UTF-8正文副本、重复原答嵌入、重复静态allowlist | 身份别名、左右用途、条件、拥有者和可逆映射 |
| 机械源码裁剪 | 只在已有结构证明时考虑空构造、纯依赖赋值壳 | 初始化校验、默认配置、异常拒绝、缓存权限等业务影响；事实不足不启用 |

不以“框架类／工具／异常／缓存／Spring／MyBatis”整类删正文。注入壳可能机械，事务、校验、权限、默认、拒绝分支则可能有业务意义。压缩必须报告实际净收益；已有小构造正文不能宣称是主要减量源。不新建分析框架，不再把已移出的诊断换名重新发给模型。

## 5. 四种已有模型包与当前证据组织

**阅读边界：** 第一层默认`prepare`保留历史拼接表示；显式`prepareSourceAligned`才在物理删段处插入可见的非源码分隔，相邻保留段无分隔。Validator按既有CRLF归一化及原UTF-16坐标核对完整`contextBefore + quote + contextAfter`窗口：窗口必须处于同一物理连续保留块，分隔不可作为引文或消歧上下文；投影坐标和来源坐标均连续且bodyRef、path、SHA相同的多个段可构成一个块。无投影段的原文沿用既有规则。此检查只验证物理证据，不证明语义，也不追认旧答；显式模式的物理分块与完整引用窗口19+22项直接检查已通过，scoped LOCAL实际准备、指纹及v4保存纵切也已通过。该有限核验不证明全体来源充分或业务语义正确。版本及容量边界见[整改设计](../../plans/evidence-ontology-audit-remediation-design.md)。

已有四kind模型输入使用task、bodyStore、sourceUnits、uses、necessaryLinks、technicalGaps及其专属字段；下表记录旧精确形状，不能用其中固定端点/有效目录排除新阅读的实际原答。当前继续保留正文、必要连接及精确来源，业务字段按模型实际结果表达。短ref不含宿主路径、hash、runId或Provider控制；源码内真实字符串原样保留。私有source map保存完整来源和精确span。

| kind | 专属输入 | 明确排除 |
| --- | --- | --- |
| LOCAL | 一个use的原阅读项、CURRENT类型上下文及本用途SOURCE位置；完整共享后端一次 | HTML答案、历史实体答案、全包业务主线、每变量作答表 |
| REFERENCE | 当前及候选各自完整LOCAL／诊断；fixedComparisons、currentContext、sourceScope、writeBindings；双方原文及共享一份 | 旧JOINT成功答案、自由端点／owner、来源候选外的新交接 |
| COMPUTATION | 完整后端组、queryCandidates、methodCandidates、真实技术边及状态 | 业务实体、人工原量／累计量标签、验收目标SQL答案 |
| BUSINESS_BINDING | 两方完整LOCAL、对应完整R、相关完整C及全部诊断；可用记录目录；本场景原文 | 仅摘要、隔离记录作为合法operand、另一个场景的关系或量 |

**历史只读认证／旧实现待移除：** LOCAL/B旧Validator曾共用阶段绑定、覆盖先后、COMPLETE必要DEFAULT/OVERRIDE、公式和量比较检查。这些不能当作最简单结构检查，现从新生成要求移除。新模型只保存实际计算/条件/阶段解释和引用，缺阶段或未知可保留；程序仍准确核实际地址和来源。数组顺序/guard文字不证明控制流或完整算法，本轮未改旧代码。

候选方法/SQL目录从已保存身份、SQL结构及可解释词法线索产生。正文包含SUM等只代表LEXICAL_CANDIDATE；DIRECT_MAPPER必须有直接调用依据，INDIRECT_SERVICE保留中间调用，无法闭合为UNRESOLVED。实验的17查询／15方法不是正式固定数量，也不证明通用依赖闭包。

两份LOCAL分别保留 task/category/record 地址。旧材料ref→本请求source ref，与旧结果record→priorRef是两张不同映射，不能按同名B1或E1拼接。完整原答包括错误项和原诊断。旧可选目录曾仅纳valid记录；新阅读保留实际存在的未核记录及原状态，目录资格不代替来源/权限检查。

**多主体历史目标及旧字段边界：** 原设计在固定用途/来源槽内登记各side实体地址，R提供关联而B消费该关联；新生成只要求这些引用实际存在、来源/权限准确，不要求具体类别或固定关系形状。不再用全用途只有一个CURRENT替代逐关系归属。原选择观察与候选类型的对应仍单独核对，不能改成比较来源和当前实体是否相同。L定义不重写、不按名称选端点、不新增全排列任务；Assembler、Wire、记录目录、Validator、P10、source-map及Reader需同版本迁移。旧冻结及实际多主体消费者按各自已有收据读取；文档清理不等于代码语义门已移除，原设计边界见[整改设计第4步](../../plans/evidence-ontology-audit-remediation-design.md)。

**现有页面固定对的独立接线缺口：** Assembler已按recipe.leftUseRef／rightUseRef和EXACT_PAGE_PATH核具体PAGE_OPERATION用途，P10.expectedOwners的GENERAL_LINK分支却按entry另找BACKEND_OPERATION。两侧各一具体实体时也可能失配，不能全部解释成多CURRENT。待修目标是P10消费同一准确固定用途，旧无页面端点技术对才保留原backend回退；固定字段缺失、side或依赖错配不允许借回退绕过。此项与多主体新协议分开验收，尚未实施。

## 6. 冻结、复用和上下文计量

初次调用前冻结所有构造配方、源码集合、合同、Schema生成器和提示。依赖真实前置的R/B请求在前置出现后，由同一已冻结构造器生成并再次封存；不得先用占位原答测容量后冒充实发。私有重开包可以引用前置packet，但不能把packet递归嵌入模型input造成重复。

每请求分项计量：原文、组织信息、实际完整LOCAL、R/C前置、三段提示、Schema、完整模型input、Provider入口UTF-16字符、实际回答、耗时。完整可见输入为真正发送的指令＋input＋Schema UTF-8字节；每部分只算一次，序列化转义计入。输入＋实际回答另列，不当未来输出预留。隐藏系统／协议不知则明确未知。

    plannedCalls = distinct(LOCAL tasks) + distinct(REFERENCE tasks)
                 + distinct(COMPUTATION tasks) + distinct(BUSINESS_BINDING tasks)
    toDispatch = plannedCalls − exactReusableTasks − preCallBlockedTasks

这不是全仓常数；candidatePairCount、useCount、readingItemCount、callCount分别报告。原339／944不能当新调用数。输入在配置字节／字符限制或Provider可核容量之外时零调用，标具名失败，不静默裁剪、不用摘要替完整原答、不换模型。全清单实际容量须等完整真实前置存在；缺前置只报估算和缺项。

### 6.1 max_output_tokens故障定位与容量门

`max_output_tokens`是本次实际报错文本，**当前不能把它写成已证实“输入上下文超过上限”**。P05现已在`prepareUse`的Provider前准备路径复核最终Schema已满足已知有限兼容形状；此代码改动没有新增模型调用或改变原任务终态。串行编译及157项直接检查最终通过，新进程保存重开通过；全740实际L/C重测通过，最大0.422182／0.314073MB。后续单变量诊断已确认uniqueItems:true触发；生成及预检修正、parse/reopen本地拒重复后，实际正式生成器L／R两变体／C均通过。该诊断批次完整B曾有独立组合失败；后继精确分支分组已接正式生成器，并取得四kind及R两变体的运输实物，见响应合同§10.13和README故障状态。不能把运输成功称业务语义通过。原26次中性请求/业务0及失败收据仍保留当时含义。

**实际输入与已证事实。** 原采购LOCAL完整可见请求分别为0.431053、0.525014、0.526044MB，含实际提示、材料、Schema及包装；三个请求均失败且没有业务回答。C为0.435141MB，报的是模型服务容量不足。后来不放业务源码，仅1340B文字＋同一原始146496B Schema，也复现max_output_tokens；84B文字＋103B简单Schema成功。126B的极小Schema带not:{}时，同一已登录Pro通道明确400 invalid_json_schema。原Schema与极小反例的错误不同，不能保证只修正not就解决全部原始失败。

**必须区分的故障层。**

| 观测 | 能确认什么 | 不能据此断言什么 |
| --- | --- | --- |
| Java全图准备OOM，零Provider | 程序内存／重复表示问题 | 模型窗口不足或业务识别失败 |
| 完整请求超过已知本地字节／字符门 | 调用前容量不满足，必须零Provider | 更大模型或删源码就一定解决 |
| max_output_tokens，无业务回答 | 上游返回不完整；保留准确错误、请求和诊断 | 单凭名称判输入超窗、生成预算、模型能力或Schema具体根因 |
| invalid_json_schema及明确不支持位置 | 该Schema形状在本Provider被拒绝 | 所有合法JSON Schema或所有模型都不支持 |
| Selected model is at capacity | 本次模型服务容量错误 | 本请求上下文太大、识别发生泛化或账户必须用API key |

1MB字节门、Provider入口UTF-16字符门、模型的输入／输出／推理窗口和Java堆是不同限制。MB不能直接换算为模型窗口；服务隐藏指令／协议未知须列未知。本模块的`maxOutputBytes`是返回文件的字节上限，不能描述为已向上游设置max_output_tokens；CLI的tokens used0也不替代已核的服务用量。

**排查顺序。** 沿准确冻结请求核Provider真正收到的材料、Schema及命令／模型／effort／身份；先检查工程与合同，再与真实成功实验比任务职责和实际出站形状。必要的隔离诊断用无业务源码的最小文字，分别检查普通输出、简单Schema、准确失败Schema及一个确定差异；每个变量和预期事先记录。不把重复失败叫业务复测，不靠改模型、扩大窗口或继续删业务原文掩盖不兼容。不循环试改，无依据的限制保持未知。

**记录要求。** 复用既有私有请求、raw、outcome和观察文件，至少保留任务kind、准确请求／Schema／提示摘要及字节、实际材料与前置、模型／effort／认证方式、声明与实测服务档、命令退出／耗时、Provider是否启动、准确错误原文、诊断是否截断及回答是否存在。实际上游token用量或生成上限有回执才填写，否则null／未知。提供材料模式的已完成失败现在对stdout及stderr各保留至多1MiB（前／后各512KiB，保留既有截断标记）；它仍是私有诊断，非提供材料路径、实际结构化回答优先级以及超时／I/O生命周期不变。文件保留门与截断情况显式说明，不把限长摘要标为完整服务响应，更不承诺取得未观测的服务端wire。不读取或保存凭证。

**账户与调用范围。** 沿用用户已登录的Codex／ChatGPT Pro账户，保持每个冻结任务的模型和effort；Fast请求与实际档位分开记。没有API key要求，也没有API fallback。此前8次中性传输诊断与原4次业务请求分别计数，沙箱前置阻断的2次命令不计模型调用；测试短回答不能成为L/R/C/B的业务前置。

**继续门。** [响应合同§10.12](source-first-response-contract.md#1012-schema精简与pro-provider兼容)的有限表示及兼容修正已接入，仍须核当前正式出站Schema、指纹和保存／重开；根维护的静态检查及独立小诊断通过后，才可按新冻结的有限业务复测范围执行。第一层原冻结批次不自行扩样；第二层仅在显式策略/预算内有限纠正，不恢复339／944全量，不将工程或诊断成功当业务识别通过。

## 7. 当前成熟度及分期实现收据

以下P01/P02等段落保留当时直接验证范围，不能作为后来正式消费者全部未接的结论。当前完整请求、有限两层CLI发布/重开及记录闭环已经分别验收；既有395正式产物的完整守恒已有有限核对；全仓选材充分、全部业务语义和真实全清单R/B容量仍开放，最新分母由README与交付拥有。

P01已接通原目录保留：`OntologyMaterialAdapter.reopen`在既有`provenance`中保存完整`entryDirectory`及按原顺序解析的全部`frontendCoverage`，含HEADER、未匹配和候选记录；不按已匹配入口过滤。原入口JSON、独立basis检查及无页面入口均保留。此元数据留在程序侧，不因此进入模型input。现有`OntologyEvidenceCorpus`的防御复制和`withSourceSupport`继续保留它们。两项新增直接断言先失败，最小实现后与既有独立basis测试共3项通过；这只验收读取保留，不代表用途重组、依赖补齐或实发守恒已通过。

P02已有新`prepareUses`材料准备实现：保留不同来源选择、按原requestId归属、同源完整文件恢复、完整文件与旧片段坐标分别保存、消费Hydrator新增Java/Mapper/XML、原清单显式entry归属。有限Vue投影现已通过显式工具构造器接入同一条准备链；完整导航诊断移到程序侧，输入保留必要范围状态，正文按实际连续段映射回冻结源码。最新直接验证为13项Java（10项材料准备、3项定向恢复／诊断）及5项实际Node投影行为全部通过，含Object.assign有限声明、必需缺页及真实字节核算；此前3项Java工具边界、2项旧适配器保护也已通过。**该P02阶段尚未验收XML机器写证明、五入口全身份守恒、CLI配方及完整实发；后继已有有限写绑定、实际请求/正式CLI接通，不能把本句当全局当前未接线状态。全部支持形状与全清单语义仍未验收。**这些通过不代表正式本体执行已接通或业务语义已通过。

前一版未裁剪E116候选经原生Reader重开后，整个材料集合实测0.851103MB（源码纯文本0.501475MB，正文JSON0.542068MB，其余组织信息0.309035MB）；尚无Vue裁剪、显式补充前端依赖、单用途闭包、提示、Schema或真实前置，且包含待纠正组织表示，不能作为单次LLM上下文上限。其761条技术导航缺口占0.167552MB，暴露出诊断登记仍过多进入input；压缩接线须把完整诊断留程序侧，只保留任务必要未知状态。冻结实物在本次实施workspace的capacity-current-candidate；后续版本重新实测，不沿用此数冒充完成值。

该阶段私有实验已验证用途拆分、展示／登记减量、共享正文、精确实际请求回放；当时待迁移的是新任务图、前端定向依赖补齐、机器写证明消费、逐子记录有效范围及新量族合同。后继已有上述机制的有限正式接通和交付，当前仍待全面/全量验收的范围按README、两层设计及本合同§10分别列出。全339／944未验收，不承诺新上限。

直接验收包括：页目录有项但正文缺失；同页两来源；非字面赋值诊断移出但原文保留；注册依赖补不齐零调用；XML列值错位不入机器目录；WHERE／更新语句不冒充新增写；候选边不升级；同文用途仍分开；C共享只对准确相同输入；模型input不递归携带私有packet。保真、完备、语义按[验收合同](acceptance.md)分别判断。

## 8. 证据重新组织的交付形状（实施必交）

这是I1的完整交付，不是只改提示词。程序首先读取原证据，生成组织回执，再从回执构造四种实际阅读包。输入材料产物保持原样，新投影属于本体分支。

| 原材料 | 新组织位置 | 给模型的内容 | 留程序的内容 |
| --- | --- | --- | --- |
| 页面／请求／scope目录 | useInventory与selectionInventory | 本用途业务名称／事件、类型、请求参数及必要对应 | 全仓目录、原成员归属、匹配过程／候选集合 |
| Vue原文件和函数 | FRONTEND_CONTEXT／EVENT／SELECTION／FORM_BINDING／REQUEST sourceUnits | 对应完整业务代码和必要声明，纯展示不发 | 语法树、布局删留范围、原source身份与字节 |
| Java声明／调用／实现候选 | BACKEND_IMPLEMENTATION sourceUnits＋necessaryLinks | 完整相关方法、真实实参及必要候选状态 | 重复签名树、全控制／返回结构、调用查询诊断 |
| Mapper／XML／SQL | PERSISTENCE sourceUnits、writeBindings、calculationCandidates | 完整动态XML闭包、精确写绑定、必要计算导航 | SQL完整分析结构、无关资源和证明定位细节 |
| 843事实等旧导航 | 一份sourceUnits＋necessaryLinks短目录 | 仅实际阅读／定位所需；原状态和关键缺口 | 完整技术事实／反向索引，不逐条让模型作答 |
| 历史LOCAL／新R/C原答 | taskPrerequisites | 当前任务必须的完整原答及全部诊断，各一次 | private packet／run／hash／事件和重复正文 |

SourceUnit保存unitRef、role、bodyRef、useRefs、selectionRefs、technicalState；role仅表示材料职责，不预填“原量／累计量”或实体答案。NecessaryLink的目标是保from/to、kind、原确认状态及已有实参／条件依据；当前Preparer的JAVA_CALL只投from/to及resolution／candidateState，尚未把原call的全部实参／物理site接入，不能把目标写成当前已具备。BodyStore仅bodyRef、language、text；完整SourceLocator留私有映射。

组织回执为：

    OrganizationReceipt {
      sourceBasis, originalInventory,
      useMembership[originalItem -> useKey + selectionKey? + reason],
      sourceSelection[sourceIdentity -> unitRef + bodyRef + uses + inclusionReason],
      recoveredSources[triggerRef + frozenLocator + byteCount],
      movedOut[representationKind + originalRef + reason + byteCount],
      unresolvedDependencies[ownerUse + neededRole + reason + required],
      taskSourceSets[taskKey -> exact unit/body/link keys],
      fidelityChecks, completenessChecks, actualMeasurements
    }

sourceSelection的inclusionReason只能是已有成员／已保存调用／声明依赖／XML依赖／前端参数或字段流依赖／明确补充候选，不可按业务名称手选。未确认边不会因为被选进请求就变确认。

首批正式迁移保留实验已验证的共享后端集合及其“调用闭合／补充候选”区别；不能为了变小悄删旧实验证据，再把旧成功结论当新输入验收。后续确定性缩小须有变更回执、字节差异及受影响断言复测。也不能把这一集合的359数目写成通用取材规则或认定它们每项对每个页面都有业务作用。

完整请求冻结时，taskSourceSets必须与实际序列化bodyStore核对：少源、错用途、重复正文、补文只存未发送均拒绝。原文保真、实际已知依赖交接和识别效果分别报告。证据组织按真实映射及实际请求验收，模型识别可失败或未知；不能把JSON可解析当证据准确，也不能要求程序补救到语义全对才结束。

### 8.1 全量原材料守恒，不只核前端

originalInventory须覆盖该冻结输入的全部前端阅读项、后台核心／补充材料、原正文身份、已保存连接和声明依赖，不只覆盖页面清单。每个原身份必须且只能有一个顶层处置：RETAINED（列实际task及sourceRef集合）、PROJECTED（列新业务代码范围／原文和移出表示）、MOVED_PROGRAM_SIDE（结构／诊断非源码及理由）、DEFERRED_WITH_GAP（明确未处理范围与阻断结论）。每个正文的每次使用仍可出现在多个任务，不在处置清单重复计数。

对每任务保存closureReceipt：根用途／方法、原成员、已保存依赖、补充候选、实际入模sourceRefs、未入模项及原因。原核心方法、计算候选或后续覆盖不允许无理由丢失。原补充源码未证明调用关系时仍标补充，不按“已无用”直接删。若从索引无法知道还有未展开依赖，coverageBasis标PARTIAL_INDEX，不能宣称通用依赖闭包已证明。

发送前核对三组集合：原身份处置无遗漏／重复；taskSourceSets与closureReceipt完全一致；closureReceipt与实际request的sourceUnits/bodyStore一致。新增正文有同一basis且单列，不拿额外正文伪造原清单覆盖。这个检查是程序守恒，不证明所有隐含业务依赖已发现；不足由具体Gap和语义审阅承担。

出处坐标分别保存：模型body对应的实际完整正文范围，原unit在原文件中的范围，以及投影后每个连续保留段的范围。完整文件替代方法片段时，body locator必须覆盖全文，原片段范围留在原身份映射；不能让全文沿用旧片段坐标。每个originalInventory身份还须显式绑定所属entry；相同methodKey和JSON Pointer跨入口不是同一份登记。

归属只按明确requestId、准确物理单元或显式候选建立。先解析已有请求根，再判断是否需要独立页面操作；来源选择不因instanceKey不同自动成为页面操作根。未知引用不挂全入口，未归属unit不挂第一个用途。无法归属仍保留原材料并报告缺口；范围匹配按完整path/SHA/kind/start/length比较，不用前缀或子串。

定向Hydrator返回的新增Java、Mapper、XML材料是本次实际取材集合的一部分，须单列补齐身份和字节；原清单仍只登记原输入。原persistence为空不能跳过恢复出的新持久化材料。XML依赖、必需正文或归属未闭合时，准备状态必须反映对应缺口；一般提示不一律升级全局阻断，但未分类缺口不得默认READY。记录缺口的状态影响与受影响范围，后续任务只阻断真实依赖。

### 8.2 REFERENCE判别变体及定义对应输入

**已有字段与旧合同只读认证：** 以下SOURCE_SELECTION/GENERAL_LINK及definitionPairs记录已有配方和消费者，不要求新模型用固定CURRENT或业务类别获得资格。

SOURCE_SELECTION：task.kindVariant固定此值，含sourceScope、fixedComparisons（selectedSource对candidateCurrent）、currentContext、writeBindings及可空definitionPairs；禁止fixedLinkPairs。来源选择仍按原候选，不把definitionPairs等价判断当来源对应的替代。

GENERAL_LINK：task.kindVariant固定此值，只含fixedLinkPairs（pairKey→leftUse/leftEntity、rightUse/rightEntity、technicalReason）及可空definitionPairs，不含sourceScope、fixedComparisons或虚假写链。左右细节各自固定owner。跨入口多用途不能退回“每入口一个通用业务对象”；须按下述固定用途配方展开。该全量扩展缺真实验收，先有中性正反例及原生用途准备检查，未验证前不得启用全量；它不继承采购来源实验结论。

**多用途技术包对的固定范围（原生失败后的最小修正设计）**：

- 旧入口包对只负责范围选择和技术入选理由。程序按两端已有PAGE_OPERATION的准确非空`pagePath`相等，且各自有该页面的已核出处，冻结逐用途调查对；同页多个请求分别保留，不跨页面做笛卡尔组合。同页仅为调查线索，模型仍可判NO_LINK或UNRESOLVED。
- 每组R配方保存`pairTaskRef`、`pairKey`、`leftUseRef`、`rightUseRef`和`pairingClue`，依赖两份准确L；B重复相同固定两端，依赖对应R和这两处用途实际相关的完整C。不得从全部L里再猜两端。旧父包对的展开清单包含全部实际子任务，调用数据此统计。
- 两端均只有一个BACKEND_OPERATION且没有页面匹配时，保留既有单一后端配方；混合页面／后端且不能固定用途时，不强造实体或随机选页面。
- 未配对用途不静默丢弃。每个父包对最多增加一个明确的 `UNRESOLVED_USE_PAIR` REFERENCE 节点，保存两端实际未配对用途及理由，仍计入覆盖分母。当前装配器仅在残余成员、类型、端点及依赖集合与冻结输入严格相符时允许该残余 REFERENCE 读取；不满足有限门槛时在 Provider 前阻断。该读取不证明用途已配对，不自动创建对应 B，也不能因部分用途配对成功或残余 R 可读就把父范围报为完整。没有任何用途对时也保留缺口。
- 上述配方与缺口使用现有v1 manifest的内部recipe、gaps和任务终态，不增加另一套manifest或模型合同。旧manifest严格按保存字节读取，不自动重规划；新任务身份与manifest摘要改变时，旧首轮不得冒充新前置。配置冻结及保存重开沿用已有精确摘要检查。

真实材料静态核对：E114＋E116有8个共同页面、12组候选用途对及6个未匹配E116用途；E225＋E194目前没有准确用途对。这些是待验证的规划输入事实，不是业务关系识别结论，也不是新增模型调用通过记录。

当前实现事实（本次静态代码校准）：有准确同页 PAGE_OPERATION 的技术包对逐对冻结 pairTaskRef、pairKey、左右 useRef 与 EXACT_PAGE_PATH 线索，只接入相应 LOCAL 与相关 COMPUTATION。混合／多用途范围保留一个 UNRESOLVED_USE_PAIR REFERENCE 节点及实际未配对 use refs；当前装配器可在精确残余成员、端点和依赖集合全部闭合时装配残余 R，否则在 Provider 前阻断。该节点不创建对应 B，不消除未配对缺口，也不使父范围完整。两侧各唯一 BACKEND_OPERATION 且没有页面候选时仍读取既有后端配方。P05 重新核对 aliases、入口归属、PAGE_OPERATION、源定位器、线索、LOCAL 依赖及 B 的闭包，不按排序或第一处推断端点。以上只说明代码分支，不表示真实材料或端到端语义已通过。
P05的invalid-SHA路径（原2026-10-19记录；不将其当时待验状态替代当前代码）：PAGE_OPERATION没有实际通过的源定位器时，规划器仅在已有的精确作用域内接受`MISSING_REQUIRED_SOURCE`，或`SOURCE_SHA_MISMATCH`+
`INVALID_SOURCE_SHA`这一对已产生的缺口/准备影响。它仍要精确匹配页面路径与SHA、entry、use及相关selection或source unit；该页不进入已核验页面集，因此不参与页面配对。当前`OntologyUseRequestAssembler`在局部请求准备时以`INVALID_SOURCE_SHA`阻断任务，实际请求工厂为`OntologyRequestFactory`，没有另一个`OntologyUseRequestFactory`类。其他缺口、畸形定位器或配置漂移仍失败关闭。

旧definitionPairs实际只容纳本任务固定双方LOCAL中不同具体CURRENT定义；该业务筛选不迁入新生成。既有程序只对businessName规范空白后字面完全相同者生成`EXACT_NAME_LITERAL_NOT_PROOF`候选；名称相同只是邀请核对，模型仍须独立判断业务同型，不自动建立同型决定。不把SOURCE观察直接与CURRENT列作同型，不扫描全部首轮，不另启全局合并调用。其它真实身份或共享实例线索不据本字段宣称已有自动候选生成能力。

P10有限可达入口及其当前状态见[响应合同§12](source-first-response-contract.md#12-目录修订和展示的有限消费者设计)：当前`OntologyUseRequestAssembler.definitionPairs`已生成上述有限候选，写入本次R输入；entityCatalog及逐comparison/pair的固定owner、definitionPairs同时保存在程序侧source map。没有候选时为空对象；不因同名自动合并，不把prepared packet递归保存或重复发给模型。第一层P10已接受对应与第二层新SAME正式采用是不同消费者，后者仍未开放。

### 8.3 正式准备接口及现有索引的有限能力

新分支由`OntologyReadingProjector.prepareUses(corpus)`返回不可变`OntologyUseMaterials`；旧`project`两个入口继续保持旧合同。新材料集合提供`sourceKey()`、`input()`、`organizationReceipt()`、`sourceMap()`防御复制；其中`input`只含本文规定的正文、用途及必要连接，后两份是程序侧产物。`sourceMapSha256()`和`organizationReceiptSha256()`是构造时从完整canonical值计算的全局身份，不是任务子集摘要。P03从这份相同材料集合展开任务，不建立另一份实验选材器。各任务在发送前由同一集合核对实际source／body集合；仅有私有source-map而实际input缺文仍须拒绝。

准备阶段的`input`含`bodyStore`、`sourceUnits`、`useInventory`、`selectionInventory`、`necessaryLinks`及`technicalGaps`；task字段在任务装配时产生。`organizationReceipt.preparationState`报告READY或具名阻断；`originalInventory`逐项列原identity／JSON位置、处置及目标sourceRef，`recoveredSources`与`movedOut`分别记录实际UTF-8字节，不能用新增全文抵销旧材料遗漏。用途根取页面操作和请求实例的并集，正文身份与用途身份分别处理。

现有Step05已经保存前端unit、pageContext、请求用途和coverage，优先复用它们。目标上游frontend产物为v3，而现`FrontendHttpIndexModulePublisher.reopen`只认v1；不得把新版本喂给旧reader。需要超出Step05的索引信息时，必须明确受限版本读取；未使用完整上游索引时不得声称已经消费它。已验证源码Reader和已有Java／持久化重开继续复用。

前端依赖有两种准确来源：已有unit／连接中的技术locator；已冻结、带触发identity的补充源码locator。后者由`OntologySourceSupport`接收，记录所属入口、触发unit、相对路径、SHA、材料职责及是否必需；只声明补充候选，不证明调用已解析。路径、SHA和范围都回到相同verified source集合核对。没有准确范围时读完整已验证文件；不从本地checkout、文件名业务词或新正则解析器猜依赖。已知页面／unit的完整文件可补登记与同文件提交分支；外部helper没有locator则保留INDEX_DEPENDENCY_GAP，必需时阻断。

这不承诺索引已包含所有隐含依赖。当前前端v3未保存IMPORT目录；不能把现成parser重新运行说成“只重开旧索引”。本计划采用已有材料及明确技术locator的有限准备路径，不重跑上游前端发现／HTTP分析、不新增通用解析器。由输入缺少locator导致的阻断属于工程／材料问题，不能归因模型，也不以硬编码采购文件绕过。

当前最新原生Reader五入口测量及原材料守恒见[原生材料核验](native-material-verification.md)：E116整份材料集合为0.663441MB，唯一源码0.493938MB；E114为0.493831MB、E194为0.032480MB、E225为0.164293MB、E316为0.045733MB。上下文字符串引用和正面XML状态已修复；当前新增边界回归继续处理真实方法身份、歧义归属及写证明出处。此数未含额外前端依赖locator、提示、Schema及真实前置，不是单次请求或系统最大值。旧0.851103MB和0.681815MB实物保留于对应目录，不作为当前值。

布局删留及CURRENT字面候选需要时，薄适配现有`NodeFrontendSyntaxTool`和已安装的`vue-eslint-parser`，增加独立的正文投影operation：输入仅为已由Java核对basis／SHA／范围的exact bodies；输出仅为原文范围、字面赋值及明确不支持项，不调用既有scan／FrontendHttpDiscoverer，不遍历工作树，不产生HTTP_REQUEST、frontend publication或运行客户JS。它是本次新增的材料投影，不能宣称这些结果原已保存。复用现有helper进程超时／输出限制，版本和代码摘要进入冻结配方。

原实验`extract_literals.cjs`不能原样充当正式保证：只接受`=`，拒绝把`+=`等复合赋值当类型字面值；按实际函数／词法拥有者区分变量，同名跨函数不串绑；条件、冲突、动态值保留未知。新投影结果逐范围回查原文，非连续模板片段分别保存，不拼成连续引文。不能可靠投影时保留完整已验证文件并检查容量；必要候选仍无法定位时保留Gap。这里复用成熟语法树作有限取材，禁止另建JS解释器、控制流或数据流框架。

### 8.4 选定正文投影的薄适配合同

正式接点为现有`NodeFrontendSyntaxTool.project(VerifiedSourceTextSet, List<FrontendSourceProjection.Slice>)`；新增`FrontendSourceProjection`只拥有该有限输入／结果，不拥有扫描、入口匹配、业务判断或调度。`Slice`精确字段为`bodyRef/path/sourceSha256/range/language`。Java先从给定verified集合读取准确范围，校验文件SHA及UTF-16边界，再发送正文；来源缺失、摘要冲突、越界、重复bodyRef在启动进程前拒绝。原`scan`及其协议保持，不借用它生成投影。

进程请求为`frontend-source-projection-request-v1`，含`operation=PROJECT_SOURCE`及`bodies[{bodyRef,language,exactText,bodyDigest}]`；不发送客户文件系统位置。响应`frontend-source-projection-v1`中每个bodyRef恰一次，含相同bodyDigest、`retainedSpans/movedSpans/assignments/unsupported`。Span为`{startOffsetUtf16,lengthUtf16,kind}`；LiteralAssignment为`{ownerKey,target,value,sourceSpan,conditional}`，value仅JSON标量；Unsupported为`{code,span,detail}`。ownerKey只定位正文内词法拥有者，不是业务实体。结果DTO提供不可变列表及防御性标量JSON副本。

复用现有固定`tools/frontend-syntax-helper/main.cjs`、Node进程、parser及锁文件身份；逻辑放入既有受摘要覆盖的helper，不引入未计摘要的脚本。投影默认上限为序列化请求2 MiB、stdout 2 MiB、stderr 16 KiB、10秒；请求限额在spawn前检查，实际配置及摘要进入私有冻结配方。超限不截断；超时、输出膨胀和协议损坏保留具名诊断。布局不支持时可以全文回退，必需字面候选不可恢复时相关R/B仍阻断。

JS完整业务函数保留全文。Vue仅移出AST确认的style块或静态装饰属性；事件、ref、业务文字、字段登记、所有动态指令、校验及计算保留，未能可靠判定的属性保留。retained与moved范围必须恰好分割原正文，无重叠、遗漏或切开UTF-16代理对；UTF-8字节分别从原文切片实算。每个连续保留段各有来源范围；展示拼接不形成新连续引文。

字面投影只登记同一词法拥有者内对象初始化／直接非computed成员的`=`赋值；value支持字符串、布尔、null及JavaScript安全整数，以符合既有canonical JSON的整数约束；非整数／非安全整数保留原文并标不支持，不四舍五入或转成另一类型。复合赋值、动态RHS、正则／BigInt、跨函数同名或未知拥有者不提升为确定字面值。conditional仅为语法条件标志，不证明执行、最终取值或完整路径。`NON_LITERAL_ASSIGNMENT`等Unsupported留程序侧，实际动态源码仍保留。P03只使用有原文范围且无冲突的有限候选，不把这些技术候选写成实体或已确认业务关系。


### 8.5 正式任务图的有限生成接点

当前生产由`OntologyUseExecutionPreparation`调用包内`OntologyUseTaskPlanner.plan(corpus, materials, profile)`，返回不可变`UseTaskManifest`。`OntologyTaskPlanner.planUses`仍是跨包测试／fixture可访问的公开转发桥，内部Planner的类和方法保持package-private，本轮清理不删桥或扩大接口；旧`OntologyTaskPlanner.plan`继续返回旧任务图，不改历史形状。新manifest拥有稳定任务身份、各入口到用途的展开、技术候选、固定来源候选、任务依赖、源码集合和构造摘要；不保存占位模型回答。四kind在本ontology包内共享一个有限枚举，任务不是新公共Agent方法。

P03原生回归还必须覆盖这一边界：P02可以按`language + exactText`把两个入口的相同物理正文合并为一个`bodyRef`，有限前端投影也可以把该正文中的一个字面赋值登记为一行`literalNavigation`，但该行的`unitRefs`、`useRefs`和`selectionRefs`仍可能属于两个不同入口。P03在构造`LiteralFact`前须按真实unit/use/selection归属分区；共享正文或相同字面不构成跨入口CURRENT候选。入口A的候选不得进入入口B，且未知body、unit、use、selection引用仍须沿既有失败关闭路径拒绝。真实P02 `actualProjectionProjector`路径的17项定向运行已记录16项通过及一项实际planner RED（`verification/p03-shared-literal-native-red-v3-receipt.json`）：旧实现错误要求该行只映射一个入口。当前修正先核全部传入引用，再按unit的准确入口分别产生LiteralFact，仅留下属于该入口的unit/use/selection引用；root的GREEN复核仍待执行。GENERAL_LINK的backend-only限制仍是独立后续范围。

LOCAL节点只取PAGE_OPERATION／BACKEND_OPERATION根，SOURCE_SELECTION是其独立调查位置而非额外实体识别根。先对每用途的字面赋值保留准确owner、target和原文范围；条件赋值、同名多owner、同字段冲突不提升为固定值。共同字段取该入口可比较CURRENT用途都具备的、无冲突字段与SOURCE形参的交集，使用全部这些字段，不手选type/subType或业务词。相同字段多个来源目标时保留未决。SOURCE表达式只有可无歧义恢复的原始字面值才参与；不能直接去掉引号后假装完整解释JS转义。有限支持之外保留原表达式和Gap。

匹配只允许准确值或字符串逗号分隔后完整token相等，禁止任意子串；保留1—N候选和逐字段理由。它只说明值得比较，不确认同型或来源关系。无可比字段、无候选、动态值、冲突分别保存，不按名称补候选，也不让缺候选位置从分母消失。跨入口技术对仍调用旧已验证技术筛选，并保存原共同项/频次；GENERAL_LINK与SOURCE_SELECTION使用不同配方。

SOURCE原表达式的首批字面有限读取只接受不含转义的完整单／双引号字符串、true／false／null及安全整数；带反斜线、模板插值、调用、变量、复合表达式均保留原文并标未支持，不自行重建JavaScript解释器。CURRENT取已核Node标量，不重新解释源码。字段名只取准确成员末段；多个对象／owner使相同字段归属不唯一时不提升为固定候选。此限制须在manifest缺口及分母中可见，不把未支持表达式标成无业务关系。

每个REFERENCE固定来源位置或技术对及候选；每个BUSINESS_BINDING固定referenceTask＋variant＋candidateKey，不再自由追加交接。COMPUTATION只按完整后端正文身份、依赖、技术上下文、合同与提示配方完全相同共享；方法名相同或SQL文字近似均不够。任务指纹必须覆盖准确材料与真实前置配方，任务生成阶段可以冻结前置taskRef，只有前置原答出现后才能冻结实际完整请求。输出包括计划节点数、依赖阻断数、精确可复用数和实际派发数；原339＋944不充当新调用数。

原入口选择由旧singleton taskRef准确映射到入口范围后展开L，原pair taskRef准确映射到跨入口技术候选后展开该对调查，用户无需知道内部R/C/B ID。选择无对应、重复或来源版本漂移均拒绝；CATALOG处理已选首轮范围内登记的来源调查及明确选择的跨入口对，不擅自扩到全部技术对。

新Java清单接口固定为`UseTaskManifest`：`sourceKey()`、`tasks()`、`task(taskRef)`、`toJson()`、`canonicalJson()`、`fingerprint()`及`reopen(canonical)`。节点`Task`含taskRef、kind、entryIds、useRefs、dependencyTaskRefs和防御复制的recipe；recipe只保存真实用途、候选、准确source／body／link集合和前置任务地址，不含占位回答或业务实体答案。清单按`ontology-use-task-manifest-v1`保存，绑定旧技术清单摘要、准确材料摘要、原入口／包对展开目录和完整节点图。排序／摘要必须独立于Map插入顺序；重开核封闭版本、派生值、重复／悬空依赖及环，不自动升级旧清单。其材料摘要仍是旧的精确前像：完整P02 input及只保留`sourceKey`、`aliases`、`bodyOrigins`、`sourceLocators`、`projectionSegments`、`literalNavigation`、`projectionUnsupported`的source map；仅存在的字段写入，JSON null照旧保留。该摘要由`OntologyUseMaterials`以内部拥有的JSON构造并缓存一次，不能混入新短回执的全局摘要。

2026-10-19的实际339/944全清单重开在6GB中暴露了P09内存缺陷：raw manifest入口不得以额外canonical编码／重开复制图。已通过原生6GB及正式CLI验收的有限修正保持上述v1字节与拒绝语义：raw bytes先走现有严格JSON解析，typed逻辑一次核封闭字段、版本、图、派生计数和integrity，再将完整原transport SHA-256比对缓存canonical SHA；已canonical解码的冻结配置／artifact子对象以同一逻辑核验，不能修改调用方ObjectNode，也不能成为宽松bytes读取。此内部重开入口不增加公共Agent合同、版本或迁移；空白、字段顺序、换行或额外元数据仍在raw transport边界拒绝。此前150项检查没有被用作原生证明；旧277.9MB图及当时740请求的原收据保持。当前补SQL后324094096B图、740个新L/C请求、同6GB正式保存／重开、CLI私有v8冻结及新进程漂移门均有独立实物；v8仅固定边界分片、每值仍用原codec，严格transport及旧v6门保持。业务语义未通过、1574个R/B缺合格真实前置，详见正式验证及原生容量补充。

`expandSelection(selectedSingleTaskRefs,selectedPairTaskRefs)`返回准确选择及依赖闭包，未知或重复引用拒绝；返回节点仍保留kind，Step06只派发L，Step07派发R/C/B。入口选择展开其真实L和已登记来源调查，不因此选中其他跨入口技术对；包对只展开该准确候选。R依赖真实两端L，B显式依赖本场景L/R/C，C不依赖业务答案。后续模型结果不能改变既定节点数，缺候选位置进入清单缺口而不是被删除。

每节点source集合由已有unit用途归属、原成员和准确必要连接产生。L取一个CURRENT用途及其SOURCE观察所需原文；R取固定双方及来源位置原文的并集；C取完整后端技术组；B取本固定场景并集。正文按body身份去重，各unit与用途不合并。C共享指纹包含完整后端正文身份、依赖及原技术状态，而不是只比较方法名或返回类型。P05在同一集合上装配查询／方法导航、真实前置及最终请求，不通过另一个实验取材器重新选择。


### 8.6 正文投影接入同一正式材料准备链

现有Projector保留无参构造；增加`OntologyReadingProjector(NodeFrontendSyntaxTool)`显式注入已配置工具。同一个`prepareUses`先完成同源补齐，再对选定前端正文调用有限project operation，最后产生同一材料集合；不得用另一个实验选材器产出更小输入。无工具时保留全文并记录未投影，不冒充已完成布局压缩或字面导航；正式新配方绑定实际工具摘要及配置。

一个body只投影一次，原unit的用途、条件和原身份映射继续分别保留。默认历史模式仍拼接非连续保留段；显式source-aligned模式在每个物理删段处插入固定可见的非源码分隔，并在回执记录模式、分隔和实际物理块数。私有sourceMap的每段投影UTF-16坐标包含分隔造成的偏移，并映射到准确的冻结源范围、path、SHA及替代来源；分隔本身没有来源映射。完整引文和消歧上下文须在同一物理连续块内。原完整正文和locator留程序侧用于还原和字节核对，模型不重复携带。Node的Unsupported及NON_LITERAL_ASSIGNMENT只留组织回执，实际动态代码仍在保留正文中。此有限入口不声明Runtime、Schema、指纹或保存重开迁移已完成。

完整Hydrator导航诊断（例如逐调用UNSUPPORTED_RECEIVER、NO_MATCHING_REPOSITORY_CANDIDATE及重复解释）保存于程序侧回执，不以technicalGaps重新逐条发给模型。入模只保留影响当前阅读的缺口，使用短unit/use引用；同类未展开状态按实际范围合并，必要时保留数量，原调用和未确认边仍可在技术索引精确展开。正面的DECLARED/RESOLVED_STATIC登记不装成业务缺口。必需源码缺失、精确绑定未决及归属冲突的实际影响不得因去诊断而丢失；程序阻断仍依据完整回执，模型看到的简短状态不能把候选升级为确认。

程序侧`literalNavigation`保存实际bodyRef、ownerKey、target、原始标量值、原文span、条件标志及准确unit/use成员。`Object.assign`的已有对象初始化语法允许作为有限声明线索；仍不解释参数或执行它。只接受准确Object.assign调用形状且Object未被局部遮蔽；一般工厂调用、跨owner同名及冲突不提升为固定字面候选。源码赋值事实与“最终取值已经证明”分开。

回执实算原始唯一正文UTF-8字节、恢复正文总字节、移出布局字节、最终保留正文、组织信息及完整准备input序列化字节。原文新增和压缩收益分别计，metadata不能用0占位。此处完整input仍是材料集合，不含任务三段提示、响应Schema和真实前置；P05再报告完整请求，不拿此数代替最终上下文。

请求目录声明了页面，但必需页面正文在同basis无法恢复时标MISSING_REQUIRED_SOURCE；用途保留在清单中，后续对应调用阻断。不能把它降为普通提示后让LOCAL在缺页情况下宣称完成。无前端观察的BACKEND_OPERATION不是这种缺页情况。

### 8.7 实物引用与机器写目录的实现边界

`candidateRequestUses[].pageContexts`既可能保存完整对象，也可能保存顶层`pageContexts`的contextId字符串。字符串是引用，不是新的上下文或页面操作。程序按同入口准确contextId解析，保留引用本身的originalInventory处置及目标用途；未知引用明确延期，不生成空页面，不把字符串传给对象分支。独立对象仍按准确身份处理，不用名称合并。已声明／静态解析成功的XML依赖不应作为缺口：`DECLARED`及`RESOLVED_STATIC`是已保存的技术状态，来源仍存程序侧；真正缺失、歧义、循环和不支持状态继续保留，不能把候选绑定升级为运行确认。

P02的机器写目录存于程序侧`sourceMap.writeBindings`，不增加材料集合六字段。P05按当前R任务取其实际相关项放入请求`writeBindings`。每项至少保存`bindingKey`、`entryId`、`operation`（INSERT／UPDATE）、`statementRef`（实际PERSISTENCE sourceUnit）、`table`、`propertyPath`、`column`、`columnEvidence`、`valueEvidence`、`guard`、`mapperLink`及`entryCallContext`。两份Evidence均为同一实际XML单元内的连续原文；不生成或执行最终SQL。guard使用明确NONE或原始条件列表，不解释条件真假。

仅在原持久化绑定为`EXACT_NAMESPACE_AND_METHOD_ID`、Java方法和XML根唯一且原文已入当前集合时生成机器写项。mapperLink记录实际PERSISTENCE_BINDING链接及原candidateNature；这只确认声明关联，不抹掉其静态限制。entryCallContext记录入口及用途、Mapper方法引用和`state:NOT_VERIFIED`，除非已有物理调用点另经P06核对；Mapper声明不能冒充entry到Mapper调用已证实。

methodKey是索引生成的不透明身份，真实JDT常为`method:sha256`；禁止从它解析“类名#方法名”。方法名取实际声明记录，限定名取同basis类型目录中准确methodKey成员／拥有者及已有绑定；简单declaringType不能冒充FQN。已给精确技术关联仍核其真实字段一致性，缺少限定拥有者时报告未核，不按文件名或名字后缀猜。测试须覆盖这种真实wire形状，不能只用可解析的人造签名键。多入口共享声明／XML时正文可复用，写证明的入口用途不可被全局bindingKey去重丢弃。

有限语法只覆盖：无动态元素的`INSERT INTO 简单表名 (简单列列表) VALUES (#{属性路径[,jdbcType=…]}列表)`；恰好两份对应trim列／值列表且每个叶的原if条件、顺序、数量严格一致的动态INSERT。动态INSERT的列trim固定为`prefix="(" suffix=")" suffixOverrides=","`，值trim的`suffix`及`suffixOverrides`相同，且只接受两个有限拼写之一：(1) 值trim的`prefix="("`，两份trim之间只有独立（大小写无关）的`VALUES`文本；(2) 值trim的`prefix="values ("`（大小写无关），两份trim之间只有空白。两种拼写都不允许重复／混用`VALUES`。以及UPDATE中SET的简单`列 = #{属性路径}`叶。直接受guard的UPDATE叶，以及不含子元素的`<set>`内唯一直接UPDATE赋值，均可在唯一赋值后的一个尾逗号后保留换行／空白；后者由MyBatis `<set>` 语义去除尾逗号。静态UPDATE末尾逗号仍不构成写证明。条件中除原样比较外不解释OGNL，保留原始单／双引号和空白。动态同名重复列、列值数目或条件不一致、trim前缀／后缀混用、独立`VALUES`重复、nested choose／foreach／bind／include、`${}`、算术或函数值、复杂目标表及无法唯一对应的叶均不产该项，附`sourceMap.writeBindingDiagnostics`，原文和其他独立已核写项仍保留。WHERE仅用于限制更新行，不能从WHERE抽出写绑定；SELECT和DELETE不生成这些写项。UPDATE目录必须保持UPDATE，不能替代INSERT证明。此能力复用已有安全XML树及实际源码片段，只增加有限提取，不运行MyBatis动态SQL、不重跑分析器、不建立通用SQL解析器。


### 8.8 实际请求装配的有限Java接点

此节细化已批准的请求装配，不改变四类职责或公共Agent。现有`OntologyRequestFactory`增加`prepareUse(manifest,taskRef,corpus,materials,prerequisites,profile,executionIdentity)`，返回独立的`PreparedOntologyUseRequest`；旧`prepare(OntologyReadingPacket,FirstRoundInputs,profile)`保持旧合同。`executionIdentity`是程序提供的准确Provider／模型／推理强度／服务档／启动器身份，不是模型材料；P08接入实际调度绑定，不能用任意默认值冒充已登录Provider。

`PreparedUse`保存当前manifest节点、仅本节点实际源码闭包的input、防御复制的私有来源映射和task receipt。完整`originalEntries`及丰富organization receipt只保留在全局`OntologyUseMaterials`，不随每个task复制。task receipt严格为九字段：`schemaVersion`、`sourceKey`、完整`globalSourceMapSha256`、完整`globalOrganizationReceiptSha256`、`entryIds`、`sourceUnitRefs`、`useRefs`、`selectionRefs`、`bodyRefs`；它不是Provider输入。私有source map只保留这些实际引用可达的aliases、body/source origin、locator、projection、literal navigation、unsupported、write binding及对应诊断，再按既有规则追加use-first反查目录。`PreparedOntologyUseRequest`保存该packet、实际`StructuredModelRequest`、完整指纹及分项计量，并提供防御复制的Schema。它们不是新的运行框架。P05不重跑取材器；只从P02和P03已冻结的正文、用途、连接和真实前置装配。

闭包有明确方向：可补当前用途所需的后端／共享函数依赖，不因所有页面连到同一后端而反向把其他CURRENT页面一起塞入LOCAL。不同SOURCE选择及其条件保留；歧义成员不转换为确定归属。材料指纹、sourceKey或真实前置任务集合不一致时在Schema／Provider前拒绝。直接存储反例还暴露一个材料充分性边界：部分合成夹具`p03Scoped`虽可生成SOURCE R候选，owner LOCAL的实际`selectionInventory`却为空，正确的空观察回答无法产出该R后续所需的选择观察；带真实页面→picker `DIRECT_CALL`物理成员的完整夹具才提供对应LOCAL输入。正式全范围准备须用现有材料差集和具名GAP逐项核对SOURCE候选所需的LOCAL观察是否确实进入实际请求，缺项只阻断受影响依赖并记录原因；这一夹具发现本身不证明历史395或客户材料存在同类缺口，也不授权新建全面闭包框架。

前置按manifest实际依赖及准确来源取得，不造LOCAL/COMPUTATION成功或伪前置；同一原答只交一次。新阅读目录登记实际存在记录和原状态，不以旧`validReferences`业务资格删掉可读内容，完整诊断留程序侧、模型只见本目标必要意见。旧R的唯一`role=CURRENT`、类别与GENERAL排除以及`pendingReadingCandidates`规则属于历史只读认证／旧实现待移除；后继多主体已有有限消费者的事实保留，但新路径也不再强制其业务类别。地址缺失或歧义如实记录，不按名称猜选。

C的查询、方法、callee目录从当前完整后端组及已有技术身份／SQL分析／有限词法线索产生，保留候选等级；不从历史模型答案、HTML目标或固定行业函数名补键。目录是有限阅读导航，不新增逐变量或每个控制位置的作答义务；无法证明分支全集时明示`NOT_VERIFIED`。

缩小C导航不能只找“数值变量赋值时出现算术符号”：直接返回算术表达式，以及调用相关汇总／计算实现后进行数量比较、决定默认和状态的方法，仍可能是计算阅读根。计算词法匹配先复用Hydrator的注释／字符串掩码，避免Javadoc、行／块注释、字符或字符串字面量充当源码计算；既有文本块标记仍由Hydrator按不支持处理。沿已有保存调用边补相关候选，区分真实解析与候选等级；不因此把所有方法升级计算义务，也不新建解析／数据流工具。纯机械实现可以不列为计算根，完整共享证据正文仍保留。导航覆盖未知与原文缺失分别记录。

实际六份提示资源位于`src/main/resources/prompts/evidence-ontology/use-first-v1/`；文档说明职责和初版文本，运行时从资源读取，每次只装配共同段、当前kind段、输出段。资源变更必须同步版本／摘要及实际请求，不在运行时从Markdown生成提示。准备类不得递归进入input。请求指纹域为`ontology-use-request-fingerprint-v2`，覆盖完整manifest canonical SHA、实际task及recipe、实际input、有限task source map及其中与packet私有receipt相同的`preparationReceipt`、完整真实前置、三段资源、Schema、profile、executionIdentity及实际presented prompt；旧指纹保留为历史，不冒充改变后程序快照的复用。正文、组织信息、LOCAL前置、R/C前置、提示、Schema、Provider附加包装、完整可见UTF-8字节和入口UTF-16字符分别计量；各分项按真实JSON位置计算，不使用零占位掩盖开销。先完成完整请求，再同时应用profile限额、可见输入严格小于1,000,000字节和已知入口字符门；超限零调用，不截断或换模型。

分项字节的准确含义：`taskPrerequisitesJsonUtf8Bytes`为实际前置数组完整canonical字节（含括号／逗号，字段不存在时0）；LOCAL与R/C快照桶各计实际快照对象，桶和不冒充完整数组。`modelOrganizationJsonUtf8Bytes`为inputJson实际字节扣除完整bodyStore数组和完整前置数组后的余数，保留字段名／对象标点等包装开销。`privateOrganizationReceiptUtf8Bytes`只量程序侧回执，不计入模型上下文；旧`organizationReceiptUtf8Bytes`若保留只能作为此私有值的别名。完整可见大小直接取实际presentedPrompt加Schema，不把这些分项重复相加；指纹也须覆盖实际presentedPrompt的Provider附加包装。

**容量目标与实现差异：**上段“严格小于1,000,000字节”是设计目标，当前`OntologyRequestFactory.enforceUseCapacity`仅执行profile字节限额及1,048,576 UTF-16门，且按`>`比较。当前及已核历史profile均为10,000,000B；不是本轮新临时放大。284份实发中20份超过十进制1MB。不得把设计目标写成已经执行的保护；后继应先落实完整请求减量及预检，再显式绑定所选容量策略，不能只调小阈值制造更多阻断。字节、UTF-16与服务token窗口分别计量。


旧Java材料的source可能只有path／range／text而没有文件SHA。已有同basis Reader可以核得实际文件身份，不能把缺旧SHA直接当作源码不存在或Mapper身份不符。准入必须核Reader实际文本、保存范围、catalog方法和类型所属；显式提供但不符的SHA仍拒绝。不解析不透明methodKey，也不按类名／路径后缀猜所属。此真实wire差异已由五入口原生重开暴露，单测须覆盖缺SHA及错误显式SHA两个分支。

### Mapper依赖补齐的有限实现

调用前闭包必须包含已选Java方法调用的、具有已保存Persistence JavaBinding的无方法体Mapper接口声明，以及该绑定指向的完整XML语句及依赖。不能用hasBody=false排除这类声明；也不能把接口声明当实际实现正文或已确认Java分派。只在声明归属INTERFACE且有精确已存绑定时开放定向恢复，其他无方法体声明不自动展开。

2026-10-19的旧输入曾缺三个数量SQL，根因是Hydrator按无方法体过滤Mapper声明。当前`recoverable`与`exactMapperBinding`已经按上述精确条件恢复声明及关联XML；现有`OntologyDirectedHydrationTest`保留无方法体绑定的两项直接回归。本轮只核对代码与已有测试，未重新执行该批业务请求；不把实现存在当作每份历史C输入已经补齐。新增正文仍需重新冻结对应输入、来源和容量，旧输入保持。

## 9. 双来源交接与连续阅读块（当前有限实现）

本节是第一层 L/R/C/B 以外的派生交接与阅读导航；不改变四种旧请求、旧 Schema、旧验证或旧准入。它不产生模型请求，也不将私有候选伪装为正式 checkpoint outcome。

### 9.1 `OntologyRefinementInput` 的双来源交接

`readCanonical(...)`只接收已由既有 Reader 重开的 typed checkpoint/outcome，保存 sourceBasis、范围、预算、真实 record key、旧验证及来源角色。它不从 catalog 反推 L，也不为私有 payload 生成旧 `validReferenceCatalog`：仅已由旧生产者实际登记的目录项可进入 `recordKeys`。

私有导入是有限的 `ImportReceipt`，不打开声明的路径、不读取原答字节，也不以 path/SHA 本身声称内容已验证；调用方必须先在其拥有的冻结边界完成验证。历史 `ontology-refinement-import-receipt-v1` 保持单复合 R 的封闭必填根和原有行为。它可选带 `items`：其中 ordinary `LOCAL`／`COMPUTATION` 与该唯一 composite 的 `COMPOSITE_REFERENCE` 都须通过同一有限 item 校验，且 item 中的 composite task 集必须恰为该单复合 R；这不放松任何 v1 必填字段、part 顺序或闭包。实际批量使用独立的 `ontology-refinement-import-receipt-v2` 根：

```text
schemaVersion, inputOrigin, experimentVersion, scopeFingerprint,
sourceBasis, sourceScope, parts, composites, items
```

其中 v2 仅 `rawArtifacts` 与 `fixtureKind` 可选；其 `items` 和 `sourceBasis` 仍是必填。sourceBasis 保留输入的原始 JSON 形状：只接受完整且严格的 RuntimeCodec 平面 wire 或 PublicationSupport typed metadata wire，并由各自既有 typed codec 解码、回写核对。canonical base 与私有 receipt 比较解码后的完整 `SelectedSourceBasis`（含 prepared source publication、schema／policy refs、snapshot 和 scope），不以两种合法 JSON 封装的字面相等代替身份比较；未知或矛盾字段拒绝，且不会重写保存的原 wire。单独登记的 `sourceScope` SHA 不替代该比较。每个 composite 自带 task、kind、依赖、物理总数及**有序** selectedPhysicalPartIds；可选的 `selectedPhysicalPartCount` 若出现必须等于该数组长度，缺省时直接由该数组得出，绝不补写伪造源字段。物理 part 的身份是 `(logicalTaskRef, partId)`，不同复合 R 可合法各有相同的 `partId`；part 不能跨复合 R 混用。v2 的 `sourceMapPath` 必须是非空的已验证声明；没有单一合并图时 `citationMapPath`、`referenceMapPath` 可以显式为 null。这个窄例外不改变 v1 对三个路径的严格要求。v2 的简短 import summary 只保留版本、来源、实验／范围／sourceBasis／sourceScope和 item/composite/part 计数，不重复任何 candidate payload。

`items`是一次导入的有限候选清单：

- `SINGLE_RESPONSE`保留完整 `normalizedPayload` 和其 `raw`、`actualRequest`、`normalizedResponse`、`schema`、`sourceMap`、`sourceIdentity` 声明。`schema`始终是同一 actual-request 容器的`/schema`，其 digest 与请求容器 digest 分别保留，不能由 validation 文件替代。可选的 `validation` 是封闭的 candidate-artifact 元数据（`path`、`bytes`、`sha256`、`exists`），实际 `exists`／字节／摘要均保留；`legacyValidation`、`legacyAdmission`、`outcomeMetadata`保持实际旧验证身份。显式 `legacyAdmission`（包括 null 或非文本原值）原样保留；只有它缺席时，才原样复制已知 `legacyValidation.admissionState`，绝不默认、升级或推断 admission。旧 v1 descriptor 的三字段形状仍限于该历史 descriptor 位置；带 `exists` 的当前 descriptor 按同一 candidate-artifact 形状读取。
- `COMPOSITE_REFERENCE`以实际 logical task 和有序 partIds 连接该 R 的物理 part；不会制造 whole raw。若实际 item 提供 `normalizedPayload`，原样保留；每个 part 的 raw、Schema 状态及父答身份仍在 part 记录中。其可选 `normalizedResponse` 优先提供 response fingerprint；否则只读取 composite `selectedArtifacts.candidate.sha256`，不猜造摘要。它也可带与普通 item 相同的 `validation` 和旧验证元数据，适用相同的显式优先、缺席时才复制 `legacyValidation.admissionState` 规则。

可选 `recordDirectory` 只能采用实际 descriptor `records[].ref`。程序以实际 payload 的 task/category/JSON Pointer 和已保存 response fingerprint 生成 record key；payload 找不到的指针只在该 private record 写 `RECORD_PATH_NOT_FOUND` 诊断，不删除其它目录项。目录中的 `associations` 是本 refinement 输入的有限补充类别：它保留准确 key，但不写回或扩展旧 L/R/C/B category wire；其余类别继续经过旧类别与 canonical JSON Pointer 校验。`normalizedPayload` 和 `recordDirectory`不会在 `privateMetadata.candidate` 重复保存。

canonical/private 同 taskRef保留两条记录，并建立未选择的 source selection；不得按名称、taskRef或 sourceScope 自动覆盖。普通 private payload 保留给后续阅读，但不递归复制请求／源码，也不由此推造旧合同记录目录。坏 JSON 继续只作为 raw artifact 加诊断。

### 9.2 连续阅读块的派生输入

`OntologyRefinementMaterial.projectBlocks(actualInput, sourceMap)`是包内、零 I/O 的 T02 导航投影。它按每个已注册 `(sourceRef, blockRef)` 产生独立行，保留 `bodyRef`、`originalBodyRef`、完整 text、language、role、useRefs、selectionRefs及必要 path/SHA/UTF-16 范围。共享同一 body 的不同 source/use 别名仍是不同使用行；它不在此处声明请求级正文只存一次。

投影只接受 sourceMap 中对应的 reading block 和连续 range；它不会跨 projection omission 拼接正文。显式 `originalBodies` 优先；未裁剪正文可以从同一已保存 source map 的 `bodyOrigins.range.text`，再在必要时从该已注册 locator 的 `range.text` 恢复。显式 sourceRange 的 body/path/SHA/source-start 保持优先；缺少这些已保存字段时才用相同 body origin 或 locator 的 path、`sourceSha256`／`sha256`、物理 start 加 projected start 补齐。仍不能得到正文或物理范围即拒绝，绝不读文件、合成正文或扩展范围。诊断、注册状态、source facts 及其它组织回执不进入该阅读行。该投影使用已保存的 source-map/locator 元数据供后续物理 basis 检查，但不独立读取或验证冻结源字节。

## 10. 实验知识合入：选材、复用与容量的生产边界

本节拥有[实验总设计K01–K09、K35–K39](experiment-design-consolidated.md)的生产输入约束；不新增字段合同或源分析器。来源保真、必要依赖齐全、实际发送一致及业务语义是四项独立检查，任何一项不能代替另外三项。

### 10.1 原材料到实际出站的守恒

`OntologyMaterialAdapter`保留原入口目录、前端覆盖和全部原材料身份；Hydrator/SourceSupport按现有索引从同一冻结Reader取文；Projector/RefinementMaterial生成可读连续块；RequestFactory/Material将最终真实材料、提示和Schema交给Provider。每个原材料须有保留、投影、仅程序侧或明确缺口的处置，缺页面不能让整个入口消失。

用途是页面操作/请求分支/来源选择的业务位置，正文是可共享的实现。pageContext为空而request目录有页面仍须登记；同页两来源各自有选择身份；无前端则保留后端用途。正文去重不得合并用途、条件、参数或对象。候选调用和请求的未确认状态留给索引消费者，不能用这种状态抹掉已经直接提供的局部业务证据。

调用前逐项核对声明必需范围、实际选择集合和真实请求正文。第一层按现有taskSourceSets、closureReceipt及bodyStore/sourceUnits对账；第二层补读才按requiredSourceBlocks→sourceMenu→actualInput对账，不能给旧四kind虚构sourceMenu字段。同源文件在库存中、sourceMap里有登记，不等于模型收到。有限XML闭包保留动态条件与依赖；机器写绑定只提供已证明的列/参数/guard/Mapper落点，不能由WHERE、修改SQL或明细写入推断新增主表引用。缺必需正文时受影响请求零Provider；未知复杂表达式保留边界，不猜测。

守恒审计必须先按实际合同展开等价压缩表示：例如`necessaryLinksTable`不能因不是数组而被记为导航漏发；真实父任务的sourceSet绑定也不能当作凭空新增材料。源码只存一份时，source-map没有重复原文不等于缺源码：按冻结body身份、登记字节范围及SHA定位正文，再用投影UTF-16范围与原物理范围逐段核对，不向模型重复追加全文来满足审计。

相同文本可以跨不同物理文件共用bodyRef，单个bodyOrigin不必等于每个source unit自身的文件位置；两者路径不同不能自行认定别名或缺文，须分别对照同冻结版本、各自准确范围及真实发送文本。本轮核心97请求核到754次相同XML片段共享正文，双侧实际范围均相等；连同52,595次保存原文和8,147次冻结body核对，共61,496次源码块匹配。计数含跨任务重复。审计结果必须仍分开报告原身份守恒、声明依赖守恒、字面连续性与业务充分性；前三者通过不生成第四项证明。准确范围和回执由[本轮交付](production-thin-remediation-delivery-20261024.md)拥有，不新增一套闭包框架。

### 10.2 模型材料和程序审计分开

模型读完整相关方法、前端业务逻辑、必要SQL及少量连接/出处。签名、控制树、返回树、调用登记若只是原文的另一份表达，不重复发；NON_LITERAL_ASSIGNMENT等分析诊断、主机路径、哈希、运行目录及重复来源台账留程序侧。无信息的“正在识别/不能确定”登记不成为阅读项；真实缺文只说明具体缺少的实现或连接，不能伪装已确认。

Vue保留业务名称/字段含义、事件、条件、校验、计算和请求/参数；确认纯样式、图标、布局才移走。工具、异常、缓存、会话和Spring/MyBatis不能按目录整类删除：幂等、权限、租户、业务拒绝、默认和动态SQL可能直接影响语义。空构造/仅注入壳须由已有结构及正反例证明纯机械后启用，不因减量新造解析框架。

工具取舍沿用[现成工具调研](research/existing-pruning-tools-20261016.md)：已有JDT、前端及XML/SQL结果优先；语法形状和可达路径不自动证明业务无关。Repomix压缩/签名地图会省实现、循环或条件，Aider导航也不等于读完；ast-grep/Semgrep只作有位置候选，跨方法切片工具仍需独立建模成本。当前不安装或重跑这些工具，不另建解释器，也不执行动态OGNL取得一个假定的唯一SQL。是否引入工具须先证实既有索引的具名缺口。

精简先核实际出站，不能删本来没发的东西来声称收益。原E116未发第三方Spring/MyBatis实现正文；自己的事务方法、XML与业务Vue片段仍有关联。研究中可逆表示从1319727B降至570503B，仅证明零模型逐项往返等价，不证明新表示已被模型读懂；构造器等候选字节可重叠，不与表示收益重复相加。完整XML已有共享，BaseResultMap、动态条件、列/参数映射不作机械噪声整类删除。实际净收益须扣新导航/字典开销，不能把重复行上界写成可删字节。

裁剪后各段独立连续，保留原文坐标；禁止跨删除区间拼成新的“连续原文”。模型的sourceKey+quote映射到实际出站block，再核物理来源。唯一命中只证明定位，不证明业务断言成立；多命中/范围互斥仍需准确用途，不能全局REUSE链或递归补引用。历史LF展示/摘要与CRLF原文件仅按已记录兼容映射核旧摘要，新quote仍用原始连续文本；不全局去空白或规范化后假称原字节一致。

### 10.3 有限分组、调用去重和历史沿用

技术重合筛选只产生调查候选；具体来源选择与一般技术联系分别装配，后者不制造选择/回填。先固定用户选中的用途及真实依赖闭包，再统计L/R/C/B不同节点；C仅当完整源码、依赖、上下文和合同相同才共享。业务用途不同不能仅凭共后端而合成一次识别。

395是当前有限逻辑范围；2314是背景任务图基线，不是新派发范围。历史390候选作为有来源的输入，与精确请求复用不同：后者重核实际提示、Schema、正文、真实前置、任务/配置/Provider及完整raw指纹，漂移不得偷偷转新调用。逻辑任务、复用、阻断、局部纠正和物理启动分别计数；独立就绪任务沿用6并发，不把R/B有依赖的步骤同时乱发。

### 10.4 容量与故障的不可混淆项

每请求报告正文、组织、提示、Schema、完整真实前置、包装、总UTF-8字节及Provider入口UTF-16字符；MB按十进制，回答另列。只有真实双前置齐备才报告R/B完整实测值，不能用源码大小或占位结果替代。后台catalog/source-map/manifest及Java堆另计，不算模型上下文。

实验取消自设1MB或加倍私有字符门的历史授权，不会改变真实CLI/Provider入口能力。生产仍保留已知门，超限零调用，不截断源码、不用摘要替完整原答、不自动换模型。已知1048576字符限制是相应Provider路线事实，不是所有模型常数；未知隐藏协议/窗口不编数字。

max_output_tokens、invalid_json_schema、服务capacity、权限/IPC、返回文件字节门和Java OOM分层记录。无源码中性输入也能复现的失败，先查实际Schema/运输而非业务能力。Schema只做根可达裁剪和等价子树复用；支持关键字、required、typed枚举及本地重复检查都继续有效。原失败保留，以最新对应冻结形状的运输回执更新事实，不把一次B失败写成永久不支持B。

本节机制的当前范围见README、两层交付和记录闭环交付；原全清单R/B容量、共享正文/按选定范围加载及全局性能义务继续开放。

### 10.5 程序侧大材料的读取合同，不扩大模型输入

manifest、source-map、raw日志与JVM内存分别属于程序侧来源／复用／校验；不因文件大就把它们全塞模型，也不因不进模型就删掉后台验证。当前M1—M3的typed只读清单、逐行canonical校验、展示不携raw由[两层§11.4—11.5](layered-architecture.md)维护，实际输入、任务身份、全部源码和原答不变。已核payload仍保留其规范字节，逐行解析不表示整条链只占一行内存。

正文、组织、提示、Schema、真实前置与完整请求的实发计量继续按§10.4；本轮程序内存整改没有证明模型上下文缩小或识别准确率上升。清理旧producer／getter前还须核其冻结类／资源摘要和历史消费者，不能以无当前模型调用为由删除材料、历史重开或兼容入口。

<a id="106-同次v2读取与不可变原材料核验的有限复用"></a>
### 10.6 同次读取与不可变原材料核验的有限复用

当前`EntryEvidenceReader`以私有`CheckedRead(Directory, ArtifactControls)`传回同次已核目录／controls，严格v2不再额外重开step。`OntologyMaterialAdapter`的v2走严格Reader，独立准备版来源仍先核；v1保留原前置step检查。module仍单独重开并与step核全部payload，owner／sourceBasis／controls／entry/index/coverage及末项不省。公开签名／Directory不变；新命令、新进程和独立Reader仍fresh。v2 Adapter的controls不符改由Reader拒绝，内部code可能由ONTOLOGY_MATERIAL_INVALID变为ENTRY_EVIDENCE_READER_INVALID，v1与公开CLI失败通道保持。

`OntologyUseMaterials.requireExactOriginalEntries`在同一材料实例内同步执行：null先拒绝，仅`lastVerifiedCorpus == corpus`命中；不同corpus即使sourceKey／内容相同也全核。逐entry原文及完整ID集合全部通过才登记一个transient引用，失败不污染前次成功；不复制更多正文，不持久化、不建全局缓存。Assembler仍每任务核basis、选中source/body/用途与真实前置，不能把这一局部证明扩展成“所有材料永不重核”。正式Context本来持有材料和corpus；其它调用者单独长期持有材料时的生命周期继续列有限边界。

36项直接检查及真实339份冻结入口读取逐项摘要已通过，[本批交付](read-verification-thin-delivery-20261025.md)区分首层受影响读取、零任务refinement发布控制和scripted CLI。实发模型材料、任务清单、输出及原答没有因此改变；源文本选齐与语义正确仍另验。

### 历史只读认证：首轮公式原始字段

首轮旧formula的原始表达式分支是`LITERAL.expression`，而非`LITERAL.value`；`repair-with-source-expressions`及旧错误编码policy保持其准确版本。读取旧原答仍核真实Schema、源码定位和表达式，不改旧摘要。此事实不要求新模型使用该公式树或程序验证元数/量义，也不授权继续扩展操作数纠正机制。
