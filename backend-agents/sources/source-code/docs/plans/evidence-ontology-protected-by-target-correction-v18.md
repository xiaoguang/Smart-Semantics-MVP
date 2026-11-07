# 原 BUILD 记录的受保护局部纠正与共同发布

状态：用户重新授权四目标薄实验，计划未完成。先使用现有代码和收窄输入完成一个真实目标的准备、Luna、核验、发布及独立重开，再继续其余三个并导出既定模板HTML。只允许补完既有修改中的直接阻断，不扩大合同或框架。暂停时实物与代码清单仍见[暂停交接](../reviews/evidence-ontology-fresh-remediation-handoff-20261030.md)，它保持当时状态，不冒充本次新结果。

## 为什么需要这条分支

已保存的四个重点目标有两种真实来源。采购目标对应原 Native R 的具体关系；另两项错误位于后续 BUILD 的 byTarget 槽。原生 R 的 NO_LINK 或 LOCAL 实体不能冒充后两条错误关系。既有 protected loop 只认证旧 v5 顶层 BUILD，现有 material-v3 又只支持 BUILD。直接把后两项目标送进原生关系替换，或把 PATCH 改名为 BUILD，都会丢失前像、修改权限或历史次数。

复用现有保护循环、模型 Provider、来源 Reader、五文件发布和稳定账本，增加明确的版本分派。程序不编写正确业务字段。Luna 只提交已授权字段的新值；程序核来源、前像和锁；接受决定引用真实回答。其他目标和正确兄弟不重生成。

## 一组有限合同

- 新私有 refinement-plan-v9 / execution-config-v18。公开 Agent、CLI、任务种类和已有版本保持。
- 新计划在现有封闭字段之外增加两个必填、可空字段：protectedByTargetCorrection 与 nativeRelationAdoptions。恰好一个非空；两者的tasks均为空。protected分支只从唯一目标的policy recipe准备本次PATCH，不另填重复任务。
- protectedByTargetCorrection 绑定准确父 publication、policy-v4 文件摘要及固定 material/response-v3 协议。nativeRelationAdoptions 绑定一个封闭批采用文件（path/sha256）；不允许任意后像或脚本。
- 新 policy-v4 保留单目标、有限顶层字段许可、已正确子字段锁和已有稳定记录身份。原 BUILD 凭证明确绑定 producer-v8 父结果、原 run/task、targetSlot、recordPath、effective key、完整旧前像摘要，以及真实 started/outcome/raw/input 摘要。计划名、slot、新 run、协议版本不能成为重置次数的盐。
- 旧 policy-v1/v2/v3、plan-v1 至 v8、config-v1 至 v17 的原分支不重解释。旧 SOURCE/GENERAL_LINK、PATCH-v1、BUILD-v2 和原始回答保持原版本。
- 新 producer-v10 使用原五文件集合。protected-by-target 与 native-relation-adoption-v2 是两个明确不同的封闭 schema 族。不是把新字段塞入旧 EffectiveCatalog 的封闭 wire。

### 正式计划与发布载体的闭合字段

以下是v18实施和直接测试共同遵守的wire；不能由测试或实现自行猜补。

- plan-v9沿用`REFINEMENT_PLAN_V5_FIELDS`的全部11个字段，另有`protectedByTargetCorrection`和`nativeRelationAdoptions`，恰好13键。五个旧扩展字段`privateImport`、`historicalReplay`、`reviewedSupplement`、`recordCorrectionPolicy`、`businessViewRecipe`必须为null，`tasks`必须为空。实际PATCH只从已认证policy中选择下一份尚有额度的recipe，不再在tasks重复登记。
- 两个新字段都是可空的既有`RefinementFileReference`（仅`path`、`sha256`），且恰好一个非空。protected字段指向完整policy-v4；adoptions字段指向下面的批接受文件。`baseCatalogCheckpoint`使用plan-v8的准确`moduleReferenceWire`表示。当前父版本由该根字段绑定；原始v8来源由policy的originalBuildReceipt绑定，不再复制父引用到新字段内部。
- plan-v9自身固定protected分支为material-v3／response-v3；无需调用者再填写可矛盾的协议字符串。冻结config-v18仍必须记录并核验实际请求、提示、Schema及policy摘要。scope和budget沿用现有规范排序、摘要和共享预算核验。
- protected产物的五个schema分别为`ontology-protected-by-target-catalog-v1`、`ontology-protected-by-target-log-v1`、`ontology-protected-by-target-source-map-v1`、`ontology-protected-by-target-coverage-v1`、`ontology-protected-by-target-admission-v1`，producer为v10，文件名和artifact type仍沿用原五文件。不能把这些新载体按旧protected-v1读取。
- 去掉既有artifact envelope后的catalog恰好四键：`schemaVersion`、`effectiveCatalog`、`derivedView`、`protectedByTargetCorrection`。前两种业务结构沿用现有类型；不另造图数据。最后一项是程序生成的`ontology-protected-by-target-receipt-v1`，恰好八键：`schemaVersion`、`retainedParentCheckpoint`、完整`policy`、`patchRunId`、完整原版`patchResult`、`patchStartedSha256`、`patchOutcomeSha256`、`patchRawSha256`。taskKey、输入指纹和回答从真实patchResult及私有journal交叉取得，不让调用者另填一份答案。完整父引用与recipe留在各自唯一位置。
- 发布及独立Reader从该收据重开真实父、原v8来源、冻结执行配置和私有PATCH记录，重算取值保护、来源、typed引用、次数及有限采用，然后比较完整effectiveCatalog和derivedView。收据本身不是“已验证”授权。保留WITHHELD；程序采用不冒充业务语义全面审定。失败或不合格PATCH保留原答和处置，不修改父业务记录。
- coverage沿现有v9包装方式仅保留`schemaVersion`、`catalogSha256`；admission为`schemaVersion`、`catalogSha256`、`coverageSha256`。log与source-map使用现有HEADER表示，原答及完整来源仍在正式effectiveCatalog和可重开的父链中。独立Reader必须核五文件、摘要、upstream及实际重算；不能只核HTML或信任HEADER。
- native批文件为`ontology-native-relation-adoption-batch-v2`，恰好`schemaVersion`、`retainedParentCheckpoint`、`adoptions`三键。adoptions为非空、有序的现有单项native接受文件；各项声明同一保留父，目标互不重叠。逐项认证后在同一累积结果应用，不能用最后一份单项结果覆盖前面修改。该分支catalog四键为`schemaVersion`、`effectiveCatalog`、`derivedView`、`nativeRelationAdoptions`；五文件schema沿现有native-relation-adoption族升v2，producer同为v10，保留旧v9/v1独立读取。

当前已接通 plan-v9 的封闭字段校验、scoped-fast start/execute、policy-v4 原目标认证、PATCH-v3、受保护 producer-v10 及配置化独立 Reader。EFFECTIVE 单目标的真实 scripted 请求→私有原答→发布→重开已在 test22 通过；这证明工程通路，不是 Luna 业务正确。来源锚在每份 recipe 的 actualInput/sourceMap 与已核 reading evidence 之间按规范 JSON 比较，不接受自报“已验证”。

ISOLATED来源恢复已通过真实scripted PATCH、有限依赖恢复、正式发布和独立重开（t4-isolated-formal-dependency-test3，54.03秒）。不同目标连续纠正也通过同一正式链（t4-cumulative-origin-anchor-green1，70.69秒），保留前次修改及全部正确兄弟。双真实v8反例先证明：同scope、来源、基线和目标前像仍可能来自不同原答；随后在已重算current wrapper内核对原v8锚，修复后拒绝混入。这两项是工程验证，财务、库存的真实Luna纠正仍须执行。

旧版本及 policy registry 仍严格分派；Publisher 和 Reader 消费配置运行时签发的重算能力，核封闭 wrapper、五文件、摘要、upstream、原答和取值保护。artifact/HTML 工程入口已由 EFFECTIVE 正控验证，真实业务产物及累计最终 HTML 仍未交付。原生批采用和历史后续轮次尚未启用；已有账本不能被当成空历史或获得新额度。

### D1 有限入口与链接字段（实际来源）

直接验证使用 `OntologyRecordCorrectionPolicy.reopenProtectedV4(ObjectNode)`、
`OntologyRefinementMaterial.prepareActualPatchV3(ObjectNode, ObjectNode, Task, VerifiedByTargetOriginal)` 和
`OntologyRecordCorrectionLoop.verifyByTargetOriginal(OpenedScopedRefinementParent, OntologyRecordCorrectionPolicy, PrivateModelJobResultStore)`。
最后一个入口返回不可由外部构造的已核原目标；父对象由 source-aware
`openScopedRefinementParent` 重开真实 v8 后取得，其 `readingEvidence(taskKey)` 只返回
已经完成来源和请求重放校验的该任务证据防御副本。能力绑定逐项核实的候选、完整task与来源材料；端点对象来自同一已核父目录，准备时不得自报或缺少端点菜单。调用者提供的结构化结果不构成此证明。能力同时绑定已核PATCH recipe任务摘要和端点菜单：目标link必须唯一且前像完全一致；对象菜单必须从父目录中准确key唯一命中，完整记录、来源面向和实际scope一致。不能只证明目标关系，却让任意自报对象进入Schema。Factory必须核当前Task与能力签发recipe一致；没有可用objects而请求必填from/to或替换连接时，调用前拒绝，不能生成`enum:[]`的不可回答请求。

签发上述能力前还必须逐recipe核完整来源锚：`recipe.actualInput`与真实`readingEvidence.actualInput`规范相等，`recipe.sourceMap`与真实`readingEvidence.readingResult.metadata.sourceMap`规范相等。仅将Factory输入与同一policy内recipe比较，是自洽而非来源认证。PATCH task菜单和具名错误可以不同；本轮严格复用已保存材料，未获同源Reader独立签证的新正文或映射必须拒绝。这两项独立来源锚负例已在test14及对应修复中通过；它只证明来源绑定，不证明全部业务语义正确。

PATCH-v3 task的`editableConnectionIndices`是新闭合字段，用于生成输出Schema，必须与policy.target签发槽完全相同（含顺序、唯一和范围）；它自身不是授权。旧task不接收该字段。新PATCH使用单独提示资源，明确patch.changes、connectionEdits、null撤销、未签发行和未授权字段保持；旧BUILD提示和指纹保持。验证检查实际发送提示与合法回答能匹配Schema，不能只看Schema包含一个字段名。

policy-v4 保留 v3 单目标字段及历史配方，但必须按真实保存位置分两个闭合origin，不能要求隔离记录具有不存在的effective key。`originalBuildReceipt`共同九键为`priorV8Checkpoint`、`priorRunId`、`taskKey`、`startedSha256`、`inputFingerprint`、`outcomeSha256`、`rawSha256`、`targetSlot`、`recordPath`；`recordPath`准确指向原byTarget槽内records数组。

- `originKind=EFFECTIVE_GENERATED`再有`effectiveKey`、`beforeSha256`，共12键。target沿既有recordKey分支，前像为完整有效行；原直接D1库存型正控采用此分支。
- `originKind=ISOLATED_GENERATED`再有`isolationReason`、`rawRecordSha256`、`isolatedRecordSha256`，共13键。target的recordKey为null、recordPath为原raw指针，originalPreimageSha256为原raw记录的规范SHA。隔离行通过原taskKey+slot、类别、准确raw成员及当前旧版重放唯一对应；隔离行有程序改写时核对应重放，不假设其字节等于raw。不按名称、相似文本或数组下标猜对应。

隔离目标稳定身份继续调用已有identity函数的path分支，始终锚定原BUILD task、来源、原raw路径和原前像。后续物化、换run或版本不能改用新effectiveKey另开额度。EFFECTIVE分支保持原key身份。两个分支均保留原raw及历史状态，不借纠正改写旧v8结果。

当前有限源码已接入 ISOLATED receipt 的封闭字段和 raw 路径身份。source-aware Reader 在现有单次 v8 重放中以私有 trace 复用 Overlay 的 namespace，在实际隔离发生处记录原 BUILD task、slot、类别、raw 指针与 raw SHA 到完整隔离行及其 record SHA／reason 的唯一对应；只有原有目录重放比较通过后，trace 才绑定不可由外部构造的 `OpenedScopedRefinementParent`。旧 artifact 与 v8 结果不变，也不根据最终目录猜碰撞后缀。Root 已在完整中立 fixture 串行通过直接 selector，覆盖 rewrite 后对象、raw-key 明细、精确 pointer／SHA、namespace、isolated row、reason、防御副本及错误 pointer; the isolated menu, minimal dependency restoration and formal execution now pass the dedicated D2 selector (54.03s), independently of the trace-only check.

实际父结果`afdfdfeb…`只有1条新增有效关系：库存单据到明细。财务有6条相关隔离记录，包括主对象的UNKNOWN_TYPED_OWNER、明细的DETAIL_LINE_PARENT_UNRESOLVED、3条关系的UNKNOWN_TYPED_ENDPOINT，以及1条指标的UNKNOWN_TYPED_OPERAND；证据在本轮私有`actual-build-link-target-presence.json`和`actual-finance-quarantine-target-presence.json`。因此原统一effective-only草案已订正，不把中立正控替代这个实际差异。

原“四目标”指四个原阅读场景，不等于四条生成关系。实际原答地址盘点另识别财务一条错误关系和库存三条端点未定义关系；库存已正确的单据包含关系必须保留。该盘点只是待核地址，不是授权或更正答案。每个 policy 仍只绑定一条准确记录及其原稳定身份和独立次数；完成库存某一条不能宣称另外两条已完成，实际次数和共享预算须按已核记录逐项计算。

仅对 `links` 的 policy-v4/PATCH-v3，有限许可可逐字段列出 `from`、`to`、
`referenceDirection`、`businessDirection`，并按下述有限修改槽编辑 `connections`。
方向对象中的 `fromRef`/`toRef` 和新连接中的 `holderRef`/`targetRef` 必须引用已签发对象，
新连接证据必须绑定真实来源单元。`fields` 等其他数组保持整锁。不得修改 key、目标槽或
原有证据身份，不得将新许可扩展到旧 policy 或旧 PATCH。

## 认证原记录和预算

配置端通过 source-aware Reader 取得不可外部构造的已核父上下文。重新核对父 v8 的真实模型原答、输入、source-map、原用途面向和来源材料；沿实际 byTarget 槽定位记录。有效分支必须唯一命中原记录及已登记effective key；隔离分支必须唯一命中真实隔离记录，并独立认证原raw路径及旧版投影来源。不得按名称、索引猜目标，不得用LOCAL实体充当生成关系。

隔离分支修订的是经认证的原raw前像；规范化只应用签发字段及连接槽，随后使用现有slot命名空间、typed候选和来源检查重放受影响记录。只有真正重放成功才产生新的候选，进入具名审阅和采用；仍无法解析的端点继续隔离，不自动升级。旧隔离及原答保留，新增结果记录其修订来源，不抹掉未解决依赖。若财务头的嵌套动作存在合法自引用／前向引用，先以中立反例确认是否为程序消费顺序问题；不能让Luna为了迁就程序删除正确业务操作，也不能假定只修一条关系就能修复所有依赖。这个程序问题单独验收，旧v8 Reader不得静默按新算法重解释历史结果。

实际旧答已给出消费顺序反例：同一槽内首个对象的动作targets引用本对象及随后声明的明细；`validReference`要求它们已经存在于effective.objects，检查发生在对象加入之前。旧财务主对象因此出现UNKNOWN_TYPED_OWNER，继而明细和关系隔离。薄修限定为新受保护分支的原始槽对象依赖重放：从已认证raw及既有typed引用收集本目标所需对象，先登记通过形状/类别/唯一性检查的声明，再核引用；未知或错类引用仍拒绝，并沿真实依赖移除无效候选，直到集合稳定。动作自引用、主单动作指向明细及明细归属主单允许形成这种合法引用环；不能据此允许明细归属自身、归属环或不存在的对象。

复用现有命名空间和对象/明细校验，仅处理实际依赖闭包，不引入通用图分析器、不重放395项、不重写旧v8读取。恢复的内容必须逐字段来自同一原答，新的程序处置保留旧隔离及来源；恢复候选不等于语义已审。中立直接反例须同时覆盖合法自引用/前向引用、未知端点拒绝、正确独立兄弟保持和旧版本行为不变。实现和直接检查尚未完成。

真实目标选择还须区别工程夹具：库存旧答中“主单包含明细”的header_id→id及两种方向已经正确，应完整保留；实际待修的是其它因未定义端点隔离的关系。EFFECTIVE正控不得替代真实错误选择。原BUILD槽的调查目标是LOCAL实体，在槽内首次生成的关系不能仅因来自同一BUILD就算作此前已纠正该关系；历史次数仍须依据准确typed目标、原前像及实际请求认证，而非默认全部占用或全部为零。

一个父结果可有多个正确兄弟，父结果整体作为保留基线，模型只看到本目标和必要材料。保存全部原答，程序检查允许字段之外的完整记录、数组顺序、公式、属性和来源保持。

历史调用必须从原实际 started/outcome/raw、输入用途和槽归属认证，沿现有累计三次锁及原495全局账本计数。已经证明的旧纠正占用不因此前没有 record-attempt 文件而消失；只在核验通过后一次登记，初次生成不冒充已证明的纠正。未知 STARTED、历史遗漏和稳定锚矛盾先拒绝。不同 run、计划或 policy 不获得第四次。

## 真正的 PATCH-v3

新增 PATCH 专用的 v3 准备方法，复用 PATCH TaskSpec、有限 patchSchema、锁及 frozen source recipe。保留 kind=PATCH、准确 target/preimage、round 和允许字段；禁止经 prepareV2 的 BUILD-only 分支转装。

模型只选择实际签发对象引用和连续代码单元，不手抄引文、不写全局目录。准备时使用既有同源 Reader 核真实源码；代码单元保持准确正文、物理范围及用途。缺必需材料则先补既有依赖，仍缺才阻断该目标。

实际发送的三段提示、Schema、材料、原前像、必要旧答、速度和模型配置均冻结并计量。依然使用 Luna/low/fast，既定并发；本目标预算未认证不得派发。

Overlay 与 RecordCorrectionLoop 对 response-v3 明确分派：核签发 key 和单元归属，程序回取连续原文，将规范证据与 untouched raw 分开保存。沿用原前像加实际 PATCH 得到后像，再核允许字段、子字段锁和来源。不能为了接受单位证据而免除来源核验，不能用“模型选择了一个单元”自动证明业务含义。

### 更正依据与旧记录依据分开

`patch.support`是本次修改的依据，不能覆盖或追加到被锁的原`record.support`。新连接replacement内部的support属于已允许的连接槽，可核验后随该槽正规化保存；旧support及未编辑槽保持原序、原值。完整原答继续保存在真实`patchResult`。

优先复用现有`ontology-source-unit-location-v1`物理位置回执。在正式Reader认证原目标、实际PATCH原答和冻结材料后，按签发单元重新生成回执。派生视图在已有`memberEvidence`中增加封闭的程序记录，字段为`schemaVersion=ontology-protected-change-evidence-v1`、`authority=PROTECTED_CHANGE_EVIDENCE`、`kind`、`id`、`changedFieldPaths`、`evidence`、`provenance`、`businessCorrect=false`。kind/id必须对应准确的有效目标；changedFieldPaths来自实际受保护后像差集，evidence为重新核得的位置回执；provenance仅含真实`patchRunId`、`taskKey`、`inputFingerprint`、`rawSha256`。这不增加业务记录字段，不改变原support，不新增文件，不把机械核源称为业务已审。

HTML、Markdown及查询从同一个派生视图读取该关联；在现有详情的来源区展示“本次修改依据”，不把旧引文当成新增字段的依据。独立Reader必须重算并比较这些成员记录，不能信任保存的回执自报。只有同源、正确绑定且实际采用的PATCH才能生成这项派生关联；未采用或未通过的回答仅保留原答和诊断。

当前受限投影从私有 PATCH 验证结果生成上述关联，保留原记录的顶层 support；关系详情按准确 kind/id 展示修改路径和过滤后的来源位置。v10 Publisher/Reader 必须持有配置层签发的 `ConfiguredByTargetCorrectionVerifier`，旧构造器不具备该能力。EFFECTIVE 同父、零既有尝试的中立工程 selector 已经通过真实 scripted PATCH、正式发布、新进程独立重开和 siblings 守恒验证；这不代表真实业务错误已经纠正。ISOLATED and multi-target cumulative formal selectors now pass separately. Historical rounds2/3, native batch adoption and v10 task-result remain unclosed; no live semantic success is inferred.

受保护 PATCH 走 scoped V2 fast 入口，携带已认证 record attempt 和共享阅读预算；任务配置与冻结执行身份均须匹配 fast。旧 normal 入口仍严格拒绝 fast。plan-v9 在 start 和 execute 均经过限定分派及 config-v18 来源校验。

## 连接数组的有限修改槽

旧正确 connection 行可能带有 v2 引文或字符串引用，不能强迫模型按 v3 重新填写，再用全行锁拒绝这些格式变化。policy-v4 对 links 明确签发 `editableConnectionIndices`（原数组中合法、唯一、升序的位置）；未签发行由程序保留，不交给模型重新产生。

PATCH-v3 task 同时携带该有序数组以生成准确schema；它只是待验材料，必须与已认证policy的槽完全相同才可授权。结构正规化仅负责精确覆盖和保留未编辑行，调用者必须先验证replacement的闭合schema、typed引用和真实来源单元，不能把结构组合视为来源证明。

PATCH-v3 的 `patch.connectionEdits` 只包含签发槽，每槽给 `originalIndex` 与 `replacement`：新完整 connection-v3 或 null（删除）。必须准确覆盖槽，不漏、不重复、不额外插入；每槽只允许零或一条替换。原 `patch.changes` 不同时接收完整 connections 数组。新 replacement 才经过 v3 typed引用、连续来源单元和业务审阅；程序在已核原数组的原位置应用槽，保留其他行、相对顺序、原证据与状态。保留旧行不能被重新当作新模型引文校验。

Loop、正式采用和 Reader 使用同一个有限正规化器，先核真实 raw edits 的新来源，再合成规范后像并做前像／权限／锁核验。规范后的完整数组不冒充模型原答。`fields` 等其他数组若尚无对应有限槽，则整个锁住，不为了方便开放数组元素编辑或通用 JSON Patch。

EFFECTIVE目标沿用recordKey=已登记effective key、recordPath=null的稳定身份；ISOLATED目标使用recordKey=null、recordPath=原raw路径及原raw前像摘要。两者都绑定原BUILD任务和来源基准，不能因物化、增加槽、换run或版本改变身份盐。隔离目标的PATCH候选以原recordPath作为本次临时菜单key，record为准确原raw；隔离投影及其摘要单独保留，不能伪造effective key。

原 BUILD 本身提供前像，不能仅凭kind=BUILD便宣称它是一轮纠正；也不能因旧版无record-attempt文件而丢失已发生的纠正。逐条按实际原始输入、固定目标及原始请求／回答核历史关联，记录初次生成与已证明纠正的不同角色；既有占用和未知 STARTED 均不得获得新额度。历史未厘清的目标先不派发，不能静默选择更宽的剩余额度。

针对同槽声明顺序，旧 v8 Overlay 的前像必须保持原样可审计：若 A 的 action targets 同时引用自身与稍后出现的 B，而 B 是 `DETAIL_LINE` 且 `documentRef=A`，旧逐条物化可能先隔离 B、继而隔离 A；同槽独立 C 及有效兄弟仍保留。新受保护投影应从经认证的原 BUILD response 重放依赖闭包，不能通过更改历史 Overlay 或信任 PATCH 自带的重建对象。测试中的 forward-reference opt-in 仅先证明真实 saved v8 parent 的上述隔离和正确兄弟事实；它不是新 `applyV8IsolatedPatch(parent, policy, verifiedOriginal, verifiedPatch)` 语义的通过证据。该 seam 需要实际私有 PATCH 验证能力后再测；未知/错类引用以及 DETAIL_LINE 自引用／归属环须使用独立真实 BUILD 来源夹具，不能靠改写 PATCH response 伪造。

## 正式执行与重开

现有执行器依新冻结协议准备、调用、保存原答并审计，不新增运行框架。首轮错误可在剩余额度内进入最多三次累计局部纠正；每次说明具体错误和可变字段，其他字段仍锁住。失败候选保留，不能当成功采用。

protected-by-target 发布绑定原 v8 父、原槽、实际 PATCH 调用、审计和接受决定。Reader 在新进程中重新认证同一父链、协议和来源，重放相同保护并比较完整 effective 结果与处置。此前已接受的结果和历史 raw 不因本次失败或成功消失。

多个受保护目标按准确父链依次进行，以最新独立重开的完整结果作最终共同基线。原生采购替换在这个共同基线上逐项核前像和证据，再一次生成业务视图，避免后一个覆盖前一个。新批采用文件列出具名且不重叠的既有有限 native 接受项，不包含业务 after-image。重复目标、重叠修改、过期前像或不闭合来源都拒绝；仅重算受影响决定，不重读全部本体。

最后一次发布保存全部已接受修改及完整原始基线，Reader 重放整条有限链；HTML 只读取该正式产物，沿指定 v6 模板。候选和 WITHHELD 保持，不自动提升准入。

## 直接验证及当前成熟度

验证使用真实构造并发布的v8父、真实私有started/outcome/raw和source-aware Reader，模型部分为scripted Provider，不是Luna业务结果。当前报告保存在`.workspace/fresh-recognition-thin-remediation-20261029/reports/`。

| 范围 | 当前报告／状态 |
| --- | --- |
| D1来源锚、slot、前像、完整recipe.actualInput与sourceMap绑定 | test14及对应具名反例通过；来源映射和实际输入必须分别对原父核验 |
| EFFECTIVE实际CLI→PATCH→发布→独立Reader | t4-effective-formal-test22.log通过 |
| ISOLATED原raw→投影映射、自引用／前向依赖闭包与正式接线 | test20、d2-closure-pure-check1、t4-isolated-formal-dependency-test3通过 |
| current-v10／origin-v8、保留兄弟、不同v8原答拒绝 | t4-cumulative-origin-anchor-green1.log通过 |
| output-bound父复用与真实历史次轮 | parent-bound-history-auth-green1.log，2项通过 |
| 无效JSON第一轮实际捕获、次轮仅新调用1次、账本不重置 | history-invalid-json-formal3.log，1项通过 |
| 稳定账本下一recipe、未知／缺终态、第四次拒绝 | ledgercontrols-green2前2项、history-fourth-round-control-green3通过；旧断言消息失误不算生产缺陷 |

不跑全仓或全模块套件。编译失败后旧class运行、0 tests、只读审查、Wire通过都不能代替上述直接验证。scope或来源、任务、原记录、菜单、物理范围、字节或历史发生漂移仍须在Provider前拒绝。当前实际财务准备尚未完成，库存尚无新的PATCH，最终累计发布与HTML仍未验收。

### 实际输入菜单的有限收窄

原始早门隔离未必运行过后续source review。选材前对准确原对象和其原readingResult核验，不能仅凭旧隔离理由宣称来源通过。财务两个可选对象共5个旧quote未定位，其中3个仅LF／CRLF变体可唯一定位，另2个仍不匹配；4个拟纠正关系原行的source review均无诊断。

已有正确canonical／effective候选可继续使用；私有准备器只排除真实source-review失败的可选对象，保留原答、前像、源码、来源图、任务和额度，生成独立新policy／plan摘要。它不得替模型选具体业务端点，不能把名称相同当类型对应。实际依赖、保留连接或原目标若仍不合格，正式门仍拒绝。该收窄在start4处按用户要求中断，尚未证明正式准备通过；不声称已迁入通用自动选材。

## 隔离来源及累计采用的正式接线

`ISOLATED_GENERATED` 的 PATCH 候选使用已认证的原 byTarget raw record，并以原 `recordPath` 作为临时目标 key；稳定身份与前像始终绑定来源、原 BUILD task、类别、原路径和 raw 规范摘要。另行核对原 v8 重放得到的唯一隔离 projection 和其摘要，不能假定它与 raw 字节相同，也不能为了进入现有 effective API 伪造有效 key。原 slot、任务、类别、原始成员与隔离原因均须与真实父结果及私有 started／outcome／raw 一致；匹配不唯一时拒绝。后续生成有效候选不会改变原目标的三次账本身份。

隔离依赖恢复的限定入口为 `OntologyRecordCorrectionLoop.applyV8IsolatedPatch(currentParent, policy, VerifiedByTargetOriginal, VerifiedProtectedPatch)`，返回已有 `EffectiveCatalog`。`VerifiedByTargetOriginal` 需在认证私有 BUILD 时防御性绑定该次真实 byTarget 槽的 records、实际 reading input 和 sourceMap；调用者不能另传 BUILD 或后像。`VerifiedProtectedPatch` 仍须来自同一 policy、原目标和真实私有 PATCH。仅在此新入口调用 `OntologyRefinementOverlay` 的包内有限 helper，复用其 `responseLocalKeyNamespace`、`verifiedV3Candidates`、`v2TypedReferenceFailure`／`postResponseReferenceFailure` 和 `reviewSourceEvidence` 等现有判定；旧 v8 重放入口及算法不变。

新 helper 在临时副本中先登记同一槽内唯一、结构合格的对象及其类型地址，沿已核 PATCH 关系的端点和原记录引用收集最小闭包，然后校验每个对象的类型、已签发来源和实际物理材料，最后才把通过的闭包加入结果。普通 action 对同槽自身及稍后声明对象的合法引用可成立；未知 key、错误类别、重复 key 和缺失物理来源拒绝，`DETAIL_LINE` 的自父级或父链环拒绝。只登记闭包所需行，不把其他隔离结果提升；原 isolated、issues、raw、无关 siblings 及顺序保持。来源位置回执本身不等于业务正确或独立人工审核，继续保留实际状态。现有有限结构 helper `validateRecordedObjectDependencies(catalog, rawObjects, recordedNamespace, requiredRawKeys, verifiedExternalObjects)` 已实现；新增中立单测覆盖主对象自引用及对后续 DETAIL_LINE 的前向引用、有效父级、DETAIL_LINE 自父和父环、未知/错误类别依赖、重复 raw key 与 namespace 地址碰撞。此 helper 只校验传入结构并返回依赖闭包，不签发父能力、来源证明或发布权限；真实来源与同槽 namespace 仍由 source-aware Reader trace 认证。直接结构 selector 尚未编译或运行。

当前源码已接入有限闭包 helper、同次 namespace 传递、已认证 PATCH 的独立投影与显式 ISOLATED 正式分派；对象菜单能力签发前核类型和来源，原未编辑连接不再被强制匹配顶层端点。轻量结构 selector 已由 Root 串行通过，正式 D2 selector 尚待运行；仍限同一 v8 父、无既有尝试，不能据此用于实际业务调用。

实际 PATCH 请求之前还需扩展原目标 capability 的 objects 菜单认证：除现有已核 effective 对象与 canonical 对象外，只能签发同一原 BUILD 槽中唯一的真实 raw 对象及其对应的父 isolated 行，先完成该候选所需依赖、typed 引用和物理来源核验。仅凭 policy 自报的对象或孤立行不能成为端点。当前这一前置能力已有源码，仍待直接验证。

同槽 raw 对象菜单认证已接入，test22 的 D2 正式 fixture 已通过 raw 菜单准备并在 CLI start 的 EFFECTIVE-only guard 停止；这不是依赖闭包通过。source-aware trace selector 已通过原记录、任务/slot/category、namespace projection 与错误 pointer 检查；测试现补了错误 BUILD task 的拒绝断言，待重跑。中立结构 selector 直接验证 self/forward action 与 DETAIL_LINE parent 不是同一类循环，也覆盖无效依赖和 namespace 映射冲突。正式 ISOLATED 发布路径仍需在 Provider 调用前认证所有这些条件。

隔离对象菜单沿实际 BUILD raw 表示：candidate 的 `key` 是同槽原始对象 key，`record` 是该原始对象，`sourceFacets` 绑定真实 readingTask；不把已改写 isolated.record 当作模型原答。Loop 从已核 parent 的私有 trace 验证 raw、实际隔离行与该槽 namespace，并拒绝与其他已签发 key 的碰撞；PATCH 只能返回所签发的键。采用时由不可外造父能力保留的同一次 namespace 配合 Overlay 现有 `rewrite`／`rewriteResponseLocalTypedReferences` 同时正规化对象 key、`documentRef`、action targets 及关系的端点、方向和连接 typed 引用。早门保 raw 的明细父引用因此也映射到同一次 namespace 中的主对象；不能只改 key，也不能按最终目录重新猜后缀。原 raw、隔离行和无关兄弟保持，关联的实际隔离原件不被原位改写。

上述私有 trace 同时覆盖该槽需要的有效与隔离对象，记录它们在原重放中使用的 namespace，而不将 trace 本身当作业务正确证明。对象菜单认证须把 raw 路径、实际投影及来源证据与该 trace 唯一绑定；只有随后通过依赖闭包与类型、来源核验才可签发。

具体传递接点为 `openScopedRefinementParent` → `reopenScopedRefined` → 已有 `validateV2ReadingEvidence`。后者现有单次 `Overlay.apply(typedInput, readings)` 可带可选内部 trace 接收器，沿 `applyBuildV3/V2` 和 `addV2Records` 在 namespace/rewrite 与隔离分支当场记录；一般公开 `apply` 不带接收器，原结果和旧调用不变。Overlay 局部上下文的 task key 是 `<taskKey>:<targetSlot>`，因此地址以 `response-local:<taskKey>:<targetSlot>:<category>:<rawKey>` 为基础，并按原重放状态追加碰撞后缀；不能省略 slot，也不能根据最终目录重算。raw 指针从真实 `byTarget` 槽的原数组类别及下标构造并正确转义，不能将投影类别 `relations` 反推为原数组地址。trace 仅在现有 `sameV2ReadingReplay` 全目录比对通过后绑定父能力；调用者能做的只是有限匹配和取得防御副本，不能自行创建已验证 trace。重复 key、指针或非唯一隔离关联均不签发。

直接测试与 Loop 查询使用 `OpenedScopedRefinementParent.isolatedReplayEvidence(String taskKey, String targetSlot, String category, String rawRecordPath)`，返回防御性 `ObjectNode`；无匹配、多重匹配或非法地址拒绝。该只读返回值恰好十键：`schemaVersion=ontology-v8-isolated-replay-evidence-v1`、`taskKey`、`targetSlot`、投影 `category`、原始 `recordPath`、`rawRecordSha256`、该次重放实际 `namespaceAddress`、`isolatedRecordSha256`（隔离行的 record 规范 SHA）、`isolationReason` 和完整 `isolatedRow`。早门保存 raw key 时也记录当次签发的 namespace 地址；拒绝项若没有唯一 namespace 不生成可用映射。Loop 自己查询已核 parent 并比较完整行与 receipt，不接受外部传回的 JSON 作为能力。该接口的直接 selector 已由 Root 串行通过。

原有 protected loop、执行预算和 record-attempt ledger 继续负责准备、实际 PATCH 和累计次数。PATCH-v3 的每个新引用必须来自本次签发菜单，新 support 只能使用本次已核连续源码单元；先核实际 raw response 的 schema、允许字段、签发连接槽、typed 引用及来源，再由程序将新单元解析为与原 v2 记录兼容的规范来源证据。规范化只替换明确授权的字段和连接槽，逐项复制其余原字段、未改连接、旧引文和旧 support；原 raw answer 与新 PATCH raw 分开保存。不得对保留的旧行重新要求 v3 引文，也不能把程序合成的完整后像当成模型原答。未经物理来源及类型核验的结构合成不能形成候选。

隔离目标的规范化结果必须先经过原有类型、端点和依赖验证，才能产生独立待审候选；仍无法解析的依赖继续隔离。对于相互依赖的主对象、明细和关系，使用真实已签发来源与实际重读结果按依赖验证，不能假定只改一条关系即可使缺失的对象自动物化，也不因一条纠正放行其他隔离记录。父 v8 的历史 isolated、完整 raw、正确 siblings、原状态和顺序仍可追溯；Publisher 与配置的 source-aware Reader 使用同一有限正规化逻辑，独立重开父来源、冻结 policy、实际私有捕获并重算，不能信任保存的后像或已核标记。裸公开 Reader 不从 artifact 自述路径推断私有 journal。

producer-v10 的累计采用分开两个已有引用：policy 的 `originalBuildReceipt.priorV5Checkpoint` 固定为真实 v8 原答来源；plan 的 `baseCatalogCheckpoint` 与本轮八字段 receipt 的 `retainedParentCheckpoint` 指向当前已核父目录（v8 或前一 protected-v10）。不同目标累计不需要增加 wire 字段或复制前轮原答，但必须去除当前实现把两者强制相等的限制，分别认证来源、scope、manifest、真实前置及原始稳定目标。旧 v8 单父行为保持；未知的其他 v10 家族不能被当作 protected 父。

每轮只在已认证 current effective 上应用本轮真实 PATCH。未改目标须仍与其原前像一致；共享依赖若已由前轮物化，只能在地址、完整记录、来源和前轮重算结果一致时复用，不能重复新增或按名称合并。该轮只保存本轮收据和前 checkpoint；独立 Reader 按父运行的实际冻结配置、policy、私有 started/outcome/raw 递归重算，合并经重算得到的 memberEvidence，再核保存视图及五文件 claims。不能把保存的 derivedView 当权威，也不能让后轮只留下自己的证据。每次顶层重开有局部 visited/cycle 检查，并可在这一调用内复用已核的同一 v8 origin capability；不能跨进程缓存或从 artifact 自报路径拼私有 journal。

同目标第2／3次分两种情况。前轮未采用、当前前像仍为原行时，既有 v4 连续 recipes、historicalAttempts 和稳定记录账本可表达后续轮次；派发前逐项认证真实旧捕获及其冻结请求，按账本选择准确 recipe，未知 STARTED 与三次已满均拒绝。失败原答不必伪装成成功，具名错误只说明实际错误位置和类别，不注入正确业务后像。若同目标此前已采用且当前前像已改变，现 v4 每个 recipe 必须携带原前像的约束不适用；本轮不通过盲合并放开，应保留明确边界，另需显式新合同。改变 plan、task、run 或策略版本都不能重置三次额度。

累计直接验证复用同一实际 v8 中立 BUILD 父：从 z 槽有效关系与 a 槽有效关系提取两个不同目标。先发布 z 的 v10，再以该 v10 为 current parent、原 v8 为 a 目标的 `originalBuildReceipt.priorV5Checkpoint` 来源发布下一 v10；新进程重开须同时保留两处修改、正确兄弟、所有原 raw、隔离/issue 行及独立目标账本。另用同一 CATALOG base、source basis、scope 和同一 a 目标实际再运行一次 v8 两任务 BUILD，只让 z 兄弟关系的中立 `meaning` 改变；此替代 v8 与首个 v8 的 a 目标 key/完整前像相同，但 sibling 不同。将替代 v8 的实际 receipt 提供给基于首个 v10 的第二轮计划，必须在 Provider 前因 original-source 错配拒绝。这证明当前 v10 的祖先绑定单独核对，scope/source/target/preimage 相同不能替代原 v8 锚。这个负例多执行一轮两任务 scripted v8（两次中立 fake Provider 调用）；测试时间尚未测量。另需错 current checkpoint、旧前像、父环、未采用坏首轮→准确次轮、未知启动及满额后换计划拒绝。EFFECTIVE、ISOLATED、累计和未采用后续轮次已有各自具名程序报告，不能互相替代，更不能代替真实Luna业务验收。

原生关系采用放在受保护目录整理之后；仅对真正符合采用条件的原生结果，使用 core 现有 replacement 列表在同一已核 current effective 上一次投影，拒绝重复目标和失效前像，并保留既有 protected memberEvidence。没有合格原生结果时保留其原答与诊断，不为完成数量制造采用决定。本节的程序接线以具名报告为准；本轮没有已接受原生修正进入最终结果，不表示业务纠正通过。

累计父的 source、scope、base 和相同目标前像不足以证明同一个 v8 原答：每层已重算 protected-v10 的 receipt 中 `policy.originalBuildReceipt.priorV8Checkpoint` 必须精确等于本轮实际 origin checkpoint。检查在 `openProtectedCurrent` 完成 Reader 重算后、签发 current 能力之前进行，并在递归每层保持；不同 v8 原答即使目标行一致也不能混接。双v8直接反例已确认旧实现错误接受；补门和修后selector已通过t4-cumulative-origin-anchor-green1.log。

v8 原父重开的两处重复验证已完成有限实现及直接验证（`parent-bound-history-auth-green1.log`中的 output-bound selector；单参 parent 计数 selector）。真实财务 start1 在未调用模型时运行3696.45秒后被中断；四份栈样本定位到重复 base 校验和额外 COVERAGE 重放。修后开始同一输入实测，不预先宣称整体耗时或内存收益。第一步，`reopenRefinementPayloads` 的私有重载返回仅在当前调用存活的载体，包含已完整验证的 effective、`scopedInput` 和隔离 trace 所需的已核 catalog 引用；`openScopedRefinementParent` 使用该 `scopedInput` 构造 input，不再次调用 `validateScopedRefinementBase`。保留首轮全部 envelope、coverage、admission、来源、catalog 和 v8 trace 验证，也不额外复制整棵 catalog。第二步，新增有限重载 `openScopedRefinementParent(ModulePublicationReference checkpoint, AnalysisRunId runId, AnalysisRunOutput output)`：在同一次首次验证中核真实 output，再返回同一个 opaque parent，替代 `openProtectedV8Parent` 随后的 `reader.read(... ONTOLOGY_COVERAGE ...)`。已有单参接口和独立 `read` 仍各自新鲜重开；不增加 Reader 或全局缓存。

输出核验必须保留 `read` 的 run/address/module、output kind、single checkpoint、publication checkpoint 和 v8 版本约束。首轮已核 base 的局部小摘要须携带准确 checkpoint、source basis、evidence publication、manifest fingerprint、stage kind、最终及阶段 task refs、实际 outcomes 的 task/kind/status/contractComplete，以及计算混合 scope 完整性所需的已核 LOCAL prerequisite task/status/contractComplete；同时使用已核 coverage 的 refinement execution/contract completeness。按原逻辑复核 manifest 与 final scope、stage 对应和类型、LOCAL 唯一性与完成状态，重算 executionComplete、contractComplete、requiredScopeComplete 和 semanticReviewState 并逐项比较 output。摘要必须从该次 source-aware base 认证结果形成，而非 caller 或 publication 自报；为 v4、v9 基础目录分别复用各自已验证 checkpoint。不存在跨次共享，也不保留第二棵大型树。两步直接检查及output-bound selector均已通过，后者见parent-bound-history-auth-green1.log；不声称整体运行耗时收益。

替代原 coverage 读取时仍须核唯一 payload 的文件名、artifact type、`ontology-refinement-coverage-v2` schema、`application/json` media type、envelope 和规范字节，并保留调用原 `read` 时 `Integer.MAX_VALUE` 的 UTF-8 输出字节上限；不得以只检查声明字段代替这些读取约束。其他公开 `read` 的调用者指定上限和返回内容保持原样。

受保护 v10 的公开 admission 和 coverage 使用同次五文件重开核验的规范 payload，保留实际 reference、schema、media 和调用方 byte limit，并要求 artifact policy 为 `PATH_FREE_COMPLETE_UTF8`；source-map 的 `METADATA_ONLY` 不开放。真实 v18 history selector 已通过 CLI 与 configured Reader 的 admission/coverage 字节、schema、ref、摘要链、byte limit、source-map 拒绝及 WITHHELD 收据核对。

未采用失败后重试以明确选择、独立重算的 current 父链为边界：effective 目标须在该 current 中唯一且完整等于已核原始前像；isolated 目标须仍唯一保留且其 namespace 目标尚未物化。另一条分支即使发布过 WITHHELD 候选，只要没有进入所选父链，也不能因此禁止下一轮；WITHHELD、`NOT_ADOPTED` 或是否有输出文件本身均不足以证明当前目标未改变。对全局稳定身份账本的每个已占用轮，仍必须以真实 origin、persisted run/frozen policy 和私有 started/outcome/raw 独立核对轮次、任务、实际请求、fingerprint、sourceMap 中的目标标记及记录摘要；遗漏、重复、未知 origin、缺终态或满三轮时拒绝。仅真实旧历史需要 sidecar 迁移时才在认证后使用既有 seed；不得根据自报历史或计划名重置。确认连续账本后按 `nextRound` 选择同一冻结 recipe，并在 preflight、执行和 Reader 使用相同轮次与共享预算。round-2 正式CLI、持久账本、实际第二 recipe、发布和独立重开已通过 `protectedV18HistoryRoundTwoUsesActualWithheldAttemptWithoutResettingLedger`；已采用后目标前像改变的下一轮仍需另行明确的协议版本。

历史执行认证与采用认证分开：真实终态的无效 JSON 或失败结果可在其 frozen 请求、私有捕获及账本均准确时计入历史，不要求它先通过 PATCH 结构或投影校验。缺失终态或 raw 证据拒绝；当前 history wire 强制 raw SHA，真实 `NOT_AVAILABLE` 无字节时仍关闭重试，不能伪造摘要。该接线已通过编译、真实 round-2 正控和稳定账本的下一轮／缺终态／第四次拒绝控制；无效JSON专门正式入口反例已通过history-invalid-json-formal3.log（1／0／0，67.32秒），确认真实终态捕获后才能继续次轮；不是业务语义通过。CAPTURE_TRUNCATED 的真实捕获只能用于历史执行与计次核对，不能据此声明完整业务答案可采用。工程检查不代表业务修复通过。

针对这一边界新增 selector `OntologyBusinessViewNonzeroV2RuntimeE2ETest#protectedV18HistoryRoundTwoUsesActualWithheldAttemptWithoutResettingLedger`：同一真实 v8 起点实际执行并发布 round 1，确认其准入仍为 `WITHHELD`；再以同一 v8 checkpoint/effective 作为 round-2 current/origin，policy 携带第一轮真实 run、task、fingerprint、outcome/raw 摘要和连续的两份不同 taskKey recipe。计划与策略文件使用各自持久路径，避免第二轮覆盖第一轮冻结材料；只重发 round-2 任务并检查稳定账本占用轮 `[1,2]`、原 v8 raw/siblings 和第二轮新进程重开。该selector已通过parent-bound-history-auth-green1.log中的具名检查；它证明模拟Provider历史与发布通路，不代替真实业务验收。

不同目标的current/origin分离、protected-v10父递归重算及调用内origin复用已接通并通过双目标正式selector。Reader核对父run声明和精确原v8锚，累计来源依据从已重算父派生视图保留。真实独立v8错源及current摘要漂移均在Provider前拒绝。未采用且前像未变的历史后续轮次已有独立通过报告；已采用同目标的新前像仍关闭，不能把不同目标累计通过扩大为该能力。

## 实测支持的两处复制缩减

真实采购纠正运行的30秒JFR记录保存在当前私有工作区。1441个执行采样中，414个顶部帧为Jackson的数组/对象`deepCopy`；901个采样可定位到`AtomicCanonicalPublicationEngine.validateStandaloneJsonArtifact`的规范化工作。该片段另有一次2.82秒GC暂停。这只证明该时间片的热点，不能当作整轮耗时比例或累计加载次数。

源码确认两处校验仅为了移除顶层`artifactId`而深复制完整JSON：模块envelope校验和standalone校验。当前正式目录包含约325MB任务清单，因此这类复制并非少量元数据操作。最小改动是复制顶层字段容器、共享只读子树，再移除顶层`artifactId`；后续规范编码及完整artifact ID核验完全保持。不得删除嵌套字段、修改输入节点、跳过规范字节/来源摘要核验，也不增加全局缓存、流式解析器或另一个存储格式。

两条仪表化直接反例已证明旧实现各触发一次子树深复制。两处现已改为顶层浅副本后只移除副本的顶层 `artifactId`，规范编码、身份摘要及所有校验保持原合同；合法ID、嵌套篡改拒绝、输入及嵌套字段守恒的two direct post-fix checks passed (canonical-artifact-id-copy-test-green1.log)。新进程正式链继续使用全部旧产物；当前已启动的不可变构建不热替换。此处收益限定为消除两处整树副本，不承诺整个运行下降某个百分比或GB；最终以正式链实测报告。其他重复加载和整树序列化继续单独登记，不借此扩大本轮存储整改。

## 完成标准与边界

此补接线完成须有真实新 PATCH、正式发布、新进程重开与最终 HTML，不能只靠内核或 scripted Provider。旧原答仅作前像和证据，不是手工正确答案。业务语义逐项回到实际源码审阅；机制成立不等于模型必然全对。达累计次数后保留仍未解决项，不暗增修复调用。重要缺口登记在原计划和 backlog。


## 本次薄实验的执行约束与共性经验

- 首条使用immutable build2及`prepared-source-eligible-protected/finance-first-plan-v9.json`；新启动start5，原start4为用户暂停而中断，不是模型失败。仍为Luna／low／fast、同一495账本、每目标至多3次。采购两目标已满，不再读；其余仅财务1项、库存3项。
- `start`成功才读取顶层runId；使用正式`execute-step --target ontology-refinement --run ... --refinement-plan 同一计划 --format json`。PATCH核验与五文件发布在execute内部，不增造采用命令。
- 每条先核实际原答与来源，再新进程读取正式结果。命令摘要的outputs.checkpoint不是完整ModulePublicationReference；后继计划须从真实保存output取得完整引用，保留policy原始v8锚，以最新v10仅作current父。
- 没有充分证据不升级schema、不增加通用能力。出现错误先读已保存请求、raw和准确异常位置，不盲目重复昂贵的完整准备；只有真实业务缺项才用剩余额度具名纠正。
- 代码单元存在不等于支持业务含义；合法地址不等于准确端点；模拟Provider通过不等于Luna通过；WITHHELD发布不等于业务全审通过。每道门分别记录。
- 只向本次阅读提供合格可选菜单，真正被选的依赖仍严格校验。坏可选项、坏目标和必需缺证分别处置，不能一概扩成整批重做。
- 只沿实际正式结果累计，不手写业务后像或HTML数据。最终保留指定v6模板，检查单据属性／明细及关系字段、条件、动作、结果；可用Luna辅助HTML截图OCR，视觉辅助不替代JSON与源码核验，其调用另记。
- 业务进展按真实回答、核验、发布、独立重开、HTML分别报告；开发测试数不能代替业务进度。准备／执行／模型／发布耗时分别计量，不再给未经实测的完成小时保证。


### 本次实际回答触发的受限端点消费补齐

财务round1有完整真实Luna原答，结构有效；其from是签发的canonical候选，原BUILD实际请求中也存在，但不在effective.objects物化；to是已物化生成对象。删除伪造身份连接对本条业务影响关系成立，不能为填满connections强造外键。正式execute最终CONFIGURATION_INVALID、无输出，模型原答保留。

直接反例先核受保护消费链：旧BUILD为v2，`validateRecordedProjectedMembers`沿旧上下文要求关系两端已物化；这与PATCH准备已经准许canonical端点的规则不一致。只有反例实证后才补已有Loop／Overlay两个接点，不能全局让v2信任任意候选，也不能把canonical实体复制进objects制造重复。

有限修法：保留原方法默认严格行为；仅给受保护关系投影提供一组由原请求、完整冻结候选、parent.input canonical menu和实际已认证PATCH共同核实的canonical对象引用。未物化例外只用于这些关系端点；生成对象仍须真实存在，错误类别、作用域、伪造候选或未知引用仍拒绝。无新schema、config、公共Agent或恢复框架。

候选呈现须按实际版本严格比较：原 BUILD v2 的 presented candidate 与 frozen candidate 都保留 `shortKey`；v3 呈现省略该字段。共同认证按版本显式选择比较形状，其余字段及 canonical 来源核验保持完整；不能一律移除或忽略字段。

直接selector为`protectedTypedProjectionAcceptsIssuedCanonicalFromBeforeMaterialization`，复用真实保存的中立v8 BUILD fixture，覆盖canonical from未物化、真实to、空connections与未签发／错类反例。直接 RED 已定位 `UNMATERIALIZED_TYPED_ENDPOINT`；最小受保护投影源码修复已完成，修复后编译和 selector 待串行验证。工程检查不代替实际Luna或正式发布。

原FAILED run不可改标成功，完整原答也不能冒充新的真实调用。优先检查既有复用路径；若没有现成安全恢复，不为本轮另建恢复协议。剩余额度内的局部复核必须明确是程序采用失败后的重试，携带上一轮真实原答而非手工正确答案，共享和稳定目标额度继续累积。其余三项仍待首条完整闭环，不重跑395。


本轮实验启动材料也必须通过同一个 `CanonicalJsonCodec` 与正式 `RefinementPlan.load`／`reopenProtectedV4`。漂亮打印JSON不是该输入合同：一次新round2计划在1.43s、零Provider启动时因非规范字节被拒，错误材料副本保留；仅修实验序列化，不能改生产解析器宽容它。使用生产codec重新核完整计划、policy以及历史outcome规范摘要后才再次启动。异常限定JFR只用于捕获真实失败栈；其启动日志必须关闭并实测stdout为空，不能污染正式JSON输出。仍只有一个生产类发生本次增量修改。

round2准备的8.4分钟单点线程样本处于 `CanonicalJsonCodec.appendCanonical → UseTaskManifest.ManifestWriter.writeJson → UseTaskManifest.<init>/reopen`。这是对真实程序阶段的定位，不能将整个8.4分钟都归给该单次栈，也不能叫模型思考时间。当前不据此扩大性能实施。


### 真实财务目标验证边界（正式发布及独立重开已通过）

真实run `6ed37762fa399b9c471f65d27d108fdbdcf22d24f2d6107d4323b38c5562aade` 已FINISHED，正式execute退出0并保存完整四字段checkpoint；非回放。实际Luna输入470831B、Schema82455B、完整可见输入554238B，完整原答2060B；started／outcome文件跨度11.3917s（不是严格服务端推理时间）。准备3408.6083s，execute6525.0417s，必须分别报告。独立新进程ADMISSION重开也已退出0，耗时2022.1198s，返回ontology-protected-by-target-admission-v1哈希回执；首个真实目标的程序端到端链路通过。业务字段链为Root有作者的有限源码审阅，不等于完整算法或全395语义通过。

新实际模型自行将原错误的金额身份连接替为付款明细`billId → 入库单id`，具体两端保持，原金额回写结果和锁定内容不动。Root核已给完整方法：`setBillId(getDepotHead(billNo).getId())`、随后按`getBillId()`定位单据、`setId(billId)`并`setLastDebt(...)`。这段是有作者标识的源码审阅，不是手工业务后像；正式采用的是原封保存的新Luna PATCH。相比第一轮只删除伪外键，此轮补齐真实字段链，有据改进不要求逐字相同。

代码机制不含付款、采购、billId或仓库名称：只按已签发实体、准确原前像、版本正确的候选表示、类型引用及真实来源工作。其余三个既定库存目标现均已实际调用并分别正式发布：商品、调出仓库、调入仓库；实际新答分别选出 material_id、depot_id、another_depot_id 到相应对象 id 的连接。它们支持该有限机制跨财务／库存复用，仍不能推成全395语义通过。下一目标的独立start已经通过正式Reader重开上一完整publication；最终累计HTML已由新进程正式Reader重开导出，exit0；四条修正均在实际HTML中，已逐条点击核对。产物及剩余问题见[四目标交付核对](../reviews/evidence-ontology-bounded-four-target-delivery-20261030.md)。首条按本次明确承诺另行独立读ADMISSION，其他目标不机械增加冗余artifact查询。

本机只读实测为16GiB物理内存、14.8GiB交换区已用；当时仅一个实验Java。execute中采样提交堆12GiB、已用9.282GiB、FullGC3次，总GC640.758s。此为环境与程序占用边界，不把全部慢归给GC或模型，也不凭此降低堆或跳过核验。运行中的不可变build3不再热替换。

### 四目标薄实验的有限机制结论

- 阅读目标来自原记录准确地址、前像、允许字段及原有错误，不预写业务后像；采用的是保存的真实Luna PATCH。Root核原文的结果带审阅作者，不冒充模型原答。
- 关系连接的是对象类型；同一仓库类型可分别承担调出和调入角色。不能把两个角色建成无定义的新对象，也不能把两条关系因同端点而消掉。
- 模型可选当前具体定义或有准确原始面向的canonical候选；其地址不同不自动表示不同业务对象。本轮只修具名关系端点，未开放按名称判同、自动SAME或全局消重。
- 真实原答已完成、结构合法，不代表后续消费自动正确。必须走同一Consumer、正式Publisher及新进程Reader；本轮暴露并有限修复的是v2/v3候选表示与采用方不一致，非继续增加业务提示。
- 私有计划按正式CanonicalJsonCodec的规范字节生成；漂亮排版或末尾换行导致的准备失败保留原件，不能通过放宽生产核验解决。JFR启动诊断必须从CLI JSON的stdout移开，精确使用既有日志开关，保留stderr诊断。
- 阶段数固定不等于单次快：准备、execute、独立读取仍会核验大型父目录及冻结结构。本轮四次成功回答的完整实发输入均约0.53—0.56MB、原答约1.3—2.1KB，不能将约9GB的Java驻留和十多GB峰值footprint解释成模型上下文。
- 完整checkpoint包含地址及三项publication收据身份，不能用CLI的缩略checkpoint拼接父链。每次下一目标读取真实累计父，最后导出只读最后真实run；不为了验收每个目标机械多做一次完整artifact重开。
- 已失败的第一次财务run、原答及消耗保持；成功的第二次实际调用计入同一稳定目标2/3。两个已3/3的采购目标不发第四次；三个库存目标各1次，不重置495共享上限。

最后导出的实物、实际启动数、每段耗时／峰值RSS、全部原始文件守恒和HTML交互检查，必须在交付回执中单列；上述有限源码审阅不能替代这些最终检查。
