# 阅读驱动的本体结果：语义规则移除详细设计

状态：语义规则移除的原生产批次已完成，下述原验收描述仅归该批次。普通合同、正式路由、五文件保存/读取和只读双阅读通过33项新增、8项历史定向测试及正式JAR独立重开；真实旧目录逐字节保持。未恢复旧运行或新增真实业务模型调用，原语义移除实施批次当时未新增Luna阅读；后继固定构建实跑及材料差额另见本文末节。本文取代旧设计中“程序保证模型业务答案正确”的当前目标，不重写历史原件、合同、失败和已采用结果。

依据：[主设计核心边界](../../DESIGN.md#0-核心职责与不可越过的边界)、[审计实证](../../reviews/semantic-output-overconstraint-audit.md)、[逐文件移除台账](../../reviews/semantic-output-removal-ledger.md)。后续实施见[执行与验收计划](../../plans/reading-driven-output-cleanup-implementation.md)，原父计划保持暂停。


当前职责订正：本页已实现的普通第二轮是已有记录只读复核，不能代表原两层目标中的完整本体精确识别。“不自动采用/不由程序判业务”不禁止Luna发现并正式保存新候选。恢复范围精读与候选输出的未实施薄方案见[第二轮精确识别设计](second-reading-precise-identification-design.md)；现有CLI行为、旧合同和历史验收仍按本页原实现读取，不因目标修订自动启用新模式。
## 1. 要解决什么

当前问题不是“模型还可能读错”。模型会错，模型核对也会错，框架不保证全部语义正确。需要移除的是：程序先规定五量族、基准/累计公式、必须有阶段的摘要、实体类别和整记录接受等答案形状，再因不满足这些要求增专用合同、递归依赖审阅和纠正。

目标只有三项：准确组织证据并驱动首轮；准确组织首轮结果和必要原文并驱动第二轮；把模型输出、意见、未知及失败忠实保存、发布和重开。最简单结构检查不变成业务判定。

可以评价“识别了哪些本体、关系及其约束，指标/维度/规则关联了什么”；不能规定必须识别为某张单、某种父子、某条关系或特定公式。两个对象可有多条不同角色、条件的关系。未识别或读错是结果，不自动成为新开发任务。

## 2. 保留、移除与历史读取

| 类别 | 处理 |
| --- | --- |
| 冻结源码、真实用途/页面/请求、调用实参、相关完整实现、SQL/XML、各操作条件及出处 | 保留，按问题组织到更细粒度，不重新采集 |
| 同源正文共享、准确地址解析、定义就地展示、出处回取、可逆压缩、有界分组 | 保留；不能丢上下文、改变出处或合并业务身份 |
| JSON解析、基本字段类型、任务归属、记录键唯一、真实引用、来源字节、权限/预算和保存完整性 | 保留；仅说明数据可读取和忠实传递 |
| 公式元数/固定差额比例、量族与阶段、量种可比性、实体类别/确认标签门、FULL_ALGORITHM业务认证 | 移出新生成，不再以此拒绝模型原值或产生新指标 |
| 整记录所有问题必须关闭、依赖对象必须整体EFFECTIVE、8种专用纠正合同和9种语义检查策略 | 新普通阅读不再进入；不自动CORRECT，不扩任务补救错答 |
| 程序APPLY_VIEW/COMPLEMENTARY、量种继承、按技术操作签业务类别、减法/除法错答特例 | 新路径不得调用；原事实和模型意见可作为材料 |
| 已发生、准确绑定的旧采用/修订/程序派生结果 | 保留为历史事实，按旧合同只读认证和机械重建；不能用来认证新模型答案 |

“移除”首先指彻底移出新生成、核对、结果组织及发布的可达路径。部分旧代码因历史字节身份不能现在删源码，必须有精确历史入口和拒绝新派发的测试；不能用“兼容”把它继续留作新答案的语义门。审计台账逐项区分物理删除候选、关闭新调用以及只读保留。

## 3. 两轮输入、处理和输出

| 阶段 | 实际输入 | 程序职责 | 模型职责 | 输出和消费者 |
| --- | --- | --- | --- | --- |
| 证据准备 | 已冻结源码、正式技术材料、请求/参数、选定范围 | 精确选材、去重复、保必要上下文和物理出处；不预判业务结论 | 无新增判断 | 有界证据及缺项→首轮 |
| 首轮 | 具体用途及必要调用链，必要已有定义 | 发请求；基本解析、真实地址映射；保存原答和失败 | 识别本体、关系/约束、指标、维度、规则等；允许空/未知/错误 | 模型记录、准确来源、结构诊断→第二轮 |
| 二轮准备 | 首轮实际记录、必要直接定义、已有明确决定及同源出处 | 组织本题材料，避免整批历史/无关正文；不按业务标签挡住可读记录 | 无 | 冻结问题与完整必要上下文→两次阅读 |
| 当前已实现的二轮只读复核 | 相同冻结问题及业务材料 | 复用现成READ与独立阅读；第二份不偷看第一份答案；记真实请求/raw | 对已有记录给支持/矛盾/未知意见；尚非完整精确识别 | 两意见、分歧、未知/缺答→保存发布 |
| 发布和重开 | 原答、模型记录、阅读意见、旧已采用结果和各自来源 | 完整性、来源、身份和映射核验；重开还原同一结果 | 无 | 正式目录/查询；语义效果另报 |

新路径没有“发现一处模型错误→选择新的专用修法→整对象/全依赖核对→再扩权限”的步骤。允许用户批准范围内调整提示、缩小单次证据或增加有界阅读，不承诺因此一定正确，不自动使用旧模型额度或恢复旧任务。

### 为什么不直接删掉所有旧类

直接删除旧Validator/Policy或改旧Import/Completion会破坏保存报告或class身份重现，已有源码证据见§6；继续让新答案通过旧语义规则又违反核心目标。因此选择在原驱动内用一个普通读取能力分流：新答案只作基础检查，旧件只读认证。不为每一种业务错答添加新模式，不建立第二套执行器或Store；现有只读投影足够，不额外加Module。

## 4. 首轮最简单输出及实际消费者

### 4.1 复用记录种类，不复用专用量形状

可复用`OntologyUseWireContract.ontology()`已有的十类记录骨架：entities、identities、properties、relations、actions、rules、processes、dimensions、measures、metrics。不是十类均须有内容，也不强制每个实体必须有指标/规则。

实际Provider若要求固定对象键，未报告内容使用获准的空数组或null表示；这属于运输结构，不要求模型虚构记录。完整实发Schema须在当前Provider合同下验证，不因“可选”二字引入不支持的Schema关键字，也不为降低格式复杂度删必要业务证据。

不能原样复用其`measureBody()`：现有family、role、callState、valueStages/valueSummary等强制业务形状仍在。新协议中保基本名称/说明、模型声明的关联、条件和来源，业务细节允许可选描述；不要求特定量族、角色、公式运算符/输入数或计算阶段。模型确实报告的表达式、阶段和单位原样保存，不由程序补齐、计算或认证。

B保留实际`bindingResults[key]`及准确`bindingRef`作为原材料范围，在其内部使用十类`ontology`记录，替代五量族根。空结果合法。保binding不等于承认其中关系语义正确，也不要求它生成新对象。来源范围不因新格式而丢失。

首轮LOCAL/REFERENCE/COMPUTATION/业务绑定仍是原驱动下的阅读用途，不新加分析层或重新采集。新读取选择普通结构规则，不继承旧实体角色门、公式语义门或自动指标生成。实际新协议必须以能力命名并纳入冻结指纹；不能给新形状套旧schema身份。

### 实施中的准确普通合同

新输出使用四个独立的`ontology-<kind>-reading-driven-response`身份及`ontology-reading-driven-basic-validation`策略。非绑定任务在`ontology`下保留十类数组；业务绑定在准确的`bindingResults[key].bindingRef`下保存同样的`ontology`。每类允许空数组。普通记录保存名称、说明、有序真实关联、条件、出处、限制及模型自己报告的明细；关系另存可为null的真实两端，不从文字猜端点。表达式、单位、阶段可以由模型作为明细声明，不由程序设定答案模板。

基础Validator只检查存在的typed引用和实际提供引文的连续源码匹配；不要求填满证据、不检查公式业务含义、不自动生成指标或计算阶段。新Schema和新策略须成对，旧Schema不能换个策略标签冒充新结果。新前置信封单独保存准确Schema身份；旧信封字节不改。

### 4.2 静态调用链已发现的硬接点

- Factory的`prepareScopedRelationUse`513–516及551–562只接B旧protocol，`requireScopedRelationResultBinding`632–656再重建；必须同步精确新协议。
- `OntologyUsePrerequisites.completeRecordDirectory`238–255及457–493按五量族枚举B记录。不改这里就会丢新记录或拒绝；新目录遍历准确十类路径，不按业务含义筛选。
- `OntologyUseCatalogConsumer.addRecords`361–375拒非LOCAL的entities，`fixedOwnerAvailable`1060–1096回到旧ownerSlot。新普通记录按明确owner引用保存，不能由固定槽推业务所有者。
- `PersistedOntologyRunExecutor`3168–3180、3651–3656、3908–3920字面传旧B协议；准备、执行和重建须共用同一冻结选择。
- `OntologyCatalogPublisher`964–988、1412–1450及`OntologyCheckpointReader`783–800硬编码B旧协议；Reader1365–1416还有sourceMatch YES和BUSINESS_ENTITY/SUBTYPE门。新结果不能再过这些语义门。

这些是源码证据，不是已执行新协议的通过回执。实现前以实际上游值走小型消费者门，不能先铺全链再发现记录路径不支持。

<a id="5-第二轮直接复用现有只读能力"></a>

## 5. 已实现的只读复核能力及其职责限制

已有的可复用链：

`OntologyRefinementMaterial.usesReadOnlyClaimReview`563–565 → `prepareClaimReviewGoals`580–667 → Loop的`prepareBlindExistingClaimCheck`583–595 → 只读CHECK后结束（749）→ Composition的`reopenExistingClaimReviews`1878–1916及`existingClaimReceipts`1920–1975。

现有回执已经使用`adoption=NOT_APPLIED`和`pairState=AGREED/DISAGREED/INCOMPLETE`，不需另造纠正框架。意见相同只是相同，不能自动改模型原记录、赋业务正确标签或新增有效关系。

两个准确差额：Material587–588只接LOCAL/REFERENCE，需在独立新合同下支持新普通记录；Loop1407–1419有四个material版本白名单，须识别新普通envelope，不得改写为旧scoped修订材料。旧合同字节和历史分派不变。

问题只面向实际记录与声明，允许未答/未知/缺答保存；不能为了形式上的“完整核对”强迫所有阶段、数量、动作、端点行为都回答正确。程序可登记哪个任务返回了什么，不能替模型判断证据业务充分性。

## 6. 来源、原件与旧身份：不可忽略的限制

### 6.1 旧已签修订仍须还原

Composition5875–5944已经沿原请求/原Policy核两答，按原前像和真实changes机械生成已签后像，并保存raw/response及before/after摘要。这条历史读取保留；不把新普通模型记录送入旧NativeRepairTarget，也不根据新意见反改旧采用。

旧首轮`OntologyTaskExecutor.verifyStoredUseRaw`527–546和`OntologyUsePublishedOutcome.rehydrate`209–231会重算原validation并比较。新结构规则不能覆盖旧规则入口，否则原件会出现假漂移。旧规则只为认证旧保存值，不能再给新执行选择。

### 6.2 有三个旧类直接被历史字节证明绑定

`OntologyBusinessViewImport.prepareScopedReferenceEvidence`1058–1067把Import、SemanticCompletion及部分旧合同的Renderer.class/template摘要写入证据；`deriveScopedReferenceBusinessView`1158–1162重建全evidence比较，旧目录重开2748会再调用。**保旧方法但改class字节仍会破坏重开。**

因此本次不改这些旧类和模板，不删除其历史重建逻辑。新生成在Runtime/现有Composition/Publisher接点选择普通记录及只读意见，不调用旧自动语义派生。不新增兼容运行框架，不复制旧class进tmp或覆盖正式class。正式编译后须核冻结class/template字节；不一致即停止该切换，不改旧SHA放行。

首轮Schema三类的情况不同：Runtime新准备12731–12736/12801–12808取class摘要；当前已核历史检查13832–13877只校保存schemaBundle格式，未见与当前class重新比较。可在保持旧Schema/提示/validation输出的条件下增加新分派，但仍须真实旧件回归，不能据静态检索保证所有旧入口都无差额。

## 7. 最小代码范围

以下是原语义移除批次的16个生产接点清单；该批次已实施，实际处置由原生产交付与移除台账拥有，不是本次待改文件清单。不是14个审计文件全部重写。每项只改其明确职责，不拆巨大类、不另造全局验证框架。

| 文件 | 必须做的事 |
| --- | --- |
| interpretation/ontology/OntologyUseWireContract | 新普通结构，移除新生成的五量族/特定阶段等义务；保旧Schema生成 |
| interpretation/ontology/OntologyUseResponse | 新精确Schema身份与基本解析，旧parse/reopen原规则 |
| interpretation/ontology/OntologyUsePrerequisites | 新十类记录路径目录，真实引用闭合 |
| interpretation/ontology/OntologyResultValidator | 新路径只做最简单结构/引用/来源检查；不作16组语义规则或自动派生；历史按原策略 |
| interpretation/ontology/OntologyUseRequestAssembler | 按实际来源/范围组织材料，不按实体业务标签和错答形状筛资格 |
| interpretation/ontology/OntologyRequestFactory | 协议/Schema/提示和请求指纹精确分派 |
| interpretation/ontology/ReferenceReadingCapability | 登记普通阅读能力，不借旧corroboration语义门 |
| runtime/OntologyUseExecutionContext | 保存/重开同一新冻结选择 |
| runtime/PersistedOntologyRunExecutor | 三处准备/执行/重建入口选同一新协议 |
| adapter/cli/OntologyConfiguredRuntime | 新路径精确冻结/驱动，拒新派发选择旧专用修法；历史读取保持 |
| knowledge/OntologyUseCatalogConsumer | 保存非LOCAL普通记录，按真实地址而非整记录EFFECTIVE保关联 |
| knowledge/OntologyCatalogPublisher | 新协议正式发布，不以模型语义全对作为安装条件 |
| knowledge/OntologyCheckpointReader | 精确新旧读取及来源认证，新结果不重跑旧语义门 |
| knowledge/OntologyRefinementMaterial | 新普通记录/问题材料，复用定位和必要上下文；只读两意见 |
| knowledge/OntologyRecordCorrectionLoop | 新只读envelope分派并结束，不自动CORRECT或新语义修法 |
| knowledge/OntologyReviewedComposition | 复用已有只读投影/回执，保存原模型记录和意见；不自动采用或跑整记录依赖语义门 |

条件接点已有直接反例：实际正式普通REFERENCE发布后，`NativeReadingHandoff.selectRecords`沿旧无身份目录API返回0条，而原答中实际有10条记录（`OntologyReadingDrivenPublicationTest#selectedOrdinaryReferenceRecordsReachTheSecondReadingDirectory`）。因此仅将该处改为基于已认证`OntologyUseResponse`的typed目录遍历，不改来源认证、记录值或作用范围。其余两个条件接点仍须实测，不能预改。

三个原条件接点：NativeReadingHandoff的新目录/范围；UsePublicationContract及对应策略登记的新精确载荷；ArtifactReader的普通读取/查询。先用真实小型正式写读证明，只有失败接点才补最小修改。若不得不改变外层文件格式或中央登记，先列准确差额，不把它藏成16文件以内。

原P4的多份raw分组正式保存/重开/Handoff尚未实现，属于父计划独立待办，不暗算入这里的16文件或50–90小时。保留其证据缩小/共享/范围组织知识，但新普通合同不能直接借用旧GENERAL_LINK的业务输出门。此次完成只表示移除语义兜底并走通有界普通样本，不表示原407差集及全部大包已端到端完成。

旧OntologyWireContract、RecordCorrectionPolicy、BusinessViewImport、RelationSemanticCompletion、RetainedViewProjection不作为本批新功能修改位置；通过新路径不可达和历史只读证明其退出新生成。Renderer和模板、采集/源码/前端/SQL分析、Provider、预算Store、Canonical存储、公共Agent不预改。

## 8. 验收重点：程序不能偷偷替模型作答

1. 同一对象对可有多条不同角色关系、任意模型给定的条件；不得因同端点、词语或未证基数删边/补边。
2. 模型未产本体或没关联指标/规则：报告未识别/未关联，不生成预期对象、不自动重读。
3. 相同结构的不同公式、角色、量种、阶段文字或空/未知值：均忠实保存，不自动加差额/比例、继承量种或制造语义ERROR。
4. 给两份内容错误但基本结构合法的模拟意见：即使两答相同，也不能改旧采用、自动标业务正确或生成新修订。
   例如关系文字称“订单”，实际选择的是菜单中真实存在的供应商：程序保其实际选择，不私自换成订单；第二轮可以指出或再次误判。结构可保存不等于业务正确，不把它新增为“订单端点专用校验”。
5. 不存在的记录地址、源码漂移、任务/拥有者/原答不符仍准确阻断相关结构交接；原raw保存，不串到其他对象，不静默丢兄弟。
6. 正式Publisher/Reader及新JVM得到同一普通模型结果/意见；不是只测试内部对象。所有旧原答、validation、已签后像、已有采购/四修复/三对/七事实保持。
7. 有界证据组织的正文/定义/调用/实参/条件逐值保持；不扩大模型输入、全局物化或恢复祖先大树。实际输入、耗时、RSS和读取次数在获准实施后记录，不预承诺性能比例。

测试只新增/调整直接断言，历史断言移到准确旧协议测试，不为“清理”重写golden。这段是原设计的验收要求；原批次的实现/定向验收已完成，后续真实取证见固定构建运行清单。真实阅读用于观察表示效果及运输，不把某条业务答案必须正确当完成门；末节后继策略已有44项直接检查及正式模拟发布/独立重开，真实新运行另按新计划核验。

## 9. 原批次工作量估计与可信度（历史，不作当前剩余量）

已有代码逐消费者核查后，去重工作包为：新结构/基础校验10–18小时；执行路由10–18；发布/读取8–14；二层普通阅读/意见8–16；定向验收/历史守恒9–16；实际合同文档和交付核验3–6。**合计48–88有效人时，对外规划约50–90小时，中间情形65–75小时，信心中低。** 本次已经完成的设计清理不再计入剩余实施量；最后文档包只指实现后的事实及验收同步。

三个条件接点若确需额外修改，暂估另4–12小时；这是风险项，不预先算已做、也不承诺一定为0。上界不是保证；预计约7–12个8小时工作日，非自然日完成日期。模型排队和另行批准的真实阅读等待不在有效人时内。

这不是“几个字段删除”的工时，也不是全仓重构。主要工作在真实旧身份保留、新结构经过目录/执行/写读消费，以及停止自动语义链后仍能发布完整模型结果。不能用文件占比、测试数量或已花时间逆推准确小时。

估计依据和先收敛的不确定性见实施计划。此前把额外投影/兼容重复加算成60–110的草算已去重，不采用；不再为已有Composition只读投影新建模块。未经实现和计时不能保证精确钟点，也不能把本估计写成已经验证的工期。

## 实施期间的新派发边界

普通新首轮只通过精确冻结的scoped路径进入新合同；新二轮只接受准确的普通只读意见合同及`READ_CHECK_ONLY`。非scoped旧首轮、旧affected专用修法、source-selection/native-correction及旧语义修订的新启动明确拒绝，返回`LEGACY_READING_MODE_READ_ONLY`。已排队旧任务也不能通过普通execute-step重新派发；原件查询、重开及既有零派发saved-only恢复保持原规则。历史查询与按原身份重开不改。该限制不评判旧业务答案，也不改变任何已保存运行。本批未恢复旧运行或授权旧模型派发。

普通B的前置认证仍核准确任务、原答与来源；只在精确新B策略/Schema下消费真实关系目录，不要求旧`sourceMatches=YES`或旧发布端点语义证明。旧合同的证明路径不变。Publisher、Reader及Executor三个准备/重建接点须共用这条分派；不能依据sourceMap自报标记、任一前置新旧形状或业务名选择校验规则。

旧P10 Consumer的实施接点已按真实调用链收窄：scoped Publisher/Reader不调用它，只有旧目录汇总读取调用。新R/C/B完整候选地址和值已由正式五文件和Native目录验证保真，所以不再复制一个普通投影器。P10在进入旧实体类别、ownerSlot及EFFECTIVE规则前按精确新协议拒绝误路由；旧合同仍走原逻辑。该明确拒绝不是对新业务答案判错。


### 普通只读双阅读的实际交接约定

普通首轮发布后，Runtime从已认证Handoff和所选原请求生成同一份问题材料；无需先伪造一个旧“已审业务父”。只读READ和CHECK分别保存原答，CHECK不包含READ答案。Composition重新认证两份回答、准确问题和出处，五文件只增加意见回执，`derivedView`原值不变，`adoption=NOT_APPLIED`。覆盖统计使用实际`modelRecords.count`，不把普通记录伪装成旧EFFECTIVE成员。

保存的模型输入若采用共享导航或共享前置投影，不能直接作为要求完整`sourceUnits`／`necessaryLinks`的二轮材料。Runtime须在原捕获及冻结规则认证后，把准确manifest、原taskRef、实发模型输入、source-map和实际前置交给Factory恢复入口；该入口复用原投影收据核验，恢复与原`PreparedUse.input()`摘要完全相同的完整依据，再核普通地址权限。不能从模型标签猜规则、从压缩列手造任务，或重写保存原答。普通REFERENCE材料保留实际`taskPrerequisites`，不要求仅旧语义合同使用的`writeBindings`；旧材料要求按原分支保持。对应有界实施与验证状态见[正式材料恢复与两层运行验证](../../reviews/source-to-final-real-e2e-delivery-20261116.md)。

额度继续沿用已认证的首轮共享cohort；普通只读双阅读不要求为了进入第二层再建“追加授权段”。Runtime的本次上限、共享余额、并发和保存启动认证均保留。Loop的执行和重开共用准确普通合同分派；旧native修订仍按旧campaign规则认证。两层不能各创建一个相同上限的兄弟预算。

空结果也是首轮的合法回答：普通REFERENCE没有关系时，B可以返回空`bindingResults`，不进入旧`NO_VALIDATED_BINDINGS`语义资格门。整个首轮没有记录时，第二层准备明确返回`ONTOLOGY_READING_DRIVEN_NO_RECORDS_TO_REVIEW`，发生在范围选择、预算绑定、run排队和Provider前；它不改首轮成功状态，也不制造“没有业务关系”的结论。空问题菜单仍由已有材料入口保持零目标，不补答案。


## 固定构建实跑后的引文职责清理

状态：**后继策略已生产接通，正式零模型门通过，真实新运行进行中。** 原普通策略保历史逐字相邻context硬门；新普通start默认literal策略。新要求撤掉此额外抄写义务，保授权source内的真实连续quote，位置与业务判断分开；旧strict helper/报告按原冻结身份保留。

唯一详细规则由[普通两轮阅读材料合同§4](ordinary-reading-material-contracts.md#4首轮引文撤掉抄写相邻源码的义务)拥有；七个引文owner与另外两项联合为九Java＋一新资源，见[代码台账](../../reviews/ordinary-reading-contract-remediation-ledger.md)。实施、实际请求、历史重开和正式验收只在[新计划](../../plans/ordinary-reading-material-contracts-implementation.md)逐门登记，不在本页复制另一份策略或工时表。45个样本不能外推全部638诊断同因；复合报告SHA差额及已独立核对的原件边界见主设计§2。
