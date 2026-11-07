# 原文优先的本体响应合同 v3（冻结版本参考）

状态：**v3冻结参考，不是当前输出合同。** 当前目标由[response-v5详细合同](source-first-response-v5-design.md)拥有；[v4合同](source-first-response-v4-design.md)及两次真实失败原答按原版本保留。v5方向和详细设计已获批准，正在私有零模型验证；尚未正式迁入。本文保留旧字段及明确继承的业务约束，不允许把旧原答改标为新版本；连续原文、数量、条件、阶段和支持性门不因版本变化放宽。

## 1. 结果仍是完整业务本体，来源位置改由程序维护

**具体输入。** 目标模型输入标识为 `ontology-source-first-input-v2`，响应为 `ontology-response-v3`，profile 为 `ontology-profile-v3`，提示资源为 `prompts/evidence-ontology/source-first-v2/{common,single-entry,entry-pair,output-contract}.zh.txt`。一次任务阅读冻结的页面/请求、Java 方法与声明、前端业务片段、相关 XML/SQL 的完整原文及其具体用途。模型视图含 `sourceUnits`、`uses`、`contextLinks`、`bodies`、`technicalGaps`，并有从已保存页面／请求／上下文／选择器调用／入口身份枚举的 `readingItems`；它不把模型推断的实体名或任意 Java 位置当成输入清单项。每项保留 `readingItemRef/entryRef/kind/label/parentReadingItemRef/useRefs/contextLinkRefs/recordedConditions/preparationStatus/missingReasons`，其中条件只转录保存的表达式、分支和 useRef，不由程序解释业务分支。**不发送全量 declaration/location 表或逐变量任务表。** 程序内部保留 JDT/词法索引、来源映射及清单生成出处；完整正文和具体业务分支不能因加入清单而裁掉。包对仍给双方材料、**两份同一新合同的完整首轮响应及验证状态**和 typed prior 目录；固定两轮、每任务一次请求，不增补读／修复模型调用。

**固定顺序。** 冻结证据先经既有技术索引选择当前入口及必要的页面/请求/方法/SQL连接，再沿已登记依赖**定向预补齐完整原文**，构造 `readingItems` 并在派发前检查其必需原文和指向的 use；若必需来源仍缺失，阻断该任务模型调用并保存具体缺口，不能靠模型给缺源码项填 `UNRESOLVED` 代替预检。通过预检后作一次完整单包十类本体识别；已筛选包对才阅读双方完整相关源码与**两份完整首轮结果**，作一次跨入口核对／修订。跨层 `contextLink` 尚未解析时，应保留其候选状态与 gap；这本身不抹掉页面原文中直接可见的局部静态类型、条件或来源用途。可逆表示压缩、撤销机械作答义务及后续机械正文省略分别记账验收，不能都称旧记录无损。输入／Schema／引用通过仍不证明业务语义正确。

**模型动作。** 对输入每个 `readingItem` 恰写一条 `readingItemResults`，分别交代当前、来源、其他角色的候选，实际关系、事实和未解缺口；同一次输出继续直接生成对象、身份、属性、关系、动作、规则、过程、维度、基础量、指标十类定义，以及 `businessCandidates → typeAssessments → definitionRef → relations` 的闭合、typed `conditions/sourceBindings/valueStages`、公式/量口径、比较与派生性质、未知、冲突、对应和修订。十类允许空数组，但有证据的具体类型、条件、默认、阶段和量不能缩成泛称或仅有技术索引。模型对实质断言建 `evidenceSelections`，引用**已给材料短 ref＋实际 useRef＋连续原句 quote＋必要的连续消歧 context**；`facts`指向这些选择。模型不填写位置编号、声明编号、路径、行号、哈希或运行确认结果。

**程序动作和下游。** 程序先验证材料与 use 的真实归属，再在该材料保存的完整正文中逐字寻找 quote；若重复，context 必须本身是原文连续片段、包含该 quote，且只选出一处。解析出 `materialRef/useRef/startOffsetUtf16/lengthUtf16` 的私有 source span，再结合原有 sourceMap 定位文件/范围；若恰好唯一落入已保存的位置或声明，可附原 ID，**不能反向要求模型编 ID，也不能凭变量名补造位置/声明**。`facts → evidenceSelections → resolved spans` 服务校验、来源展开及程序派生的量位置目录。已有 [`OntologyReportProjection`](../../../src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyReportProjection.java) 提供 quote 解析雏形，但仍依赖 v1 的位置回应和阶段位置字段；目标须更换这些消费者。原文存在、引文对应本条断言、业务含义正确是三层不同验收。

失败时保留原答和具体来源/引用诊断，不能把无法唯一定位的选择算成功，也不能靠该段以外另有正确原文豁免错引。若静态证据仍不完整，使用 `unknowns`、`staticGaps`、`runtimeUnknowns` 和 `scopeAssessment` 标明范围；程序不替模型判断请购与订单是否同一业务类型、量的业务角色或指标是否有依据。

## 2. 目标字段与命名空间

新响应 Schema ID 为 **`ontology-response-v3`**，与生产 v1、失败私有 v2 并列按保存合同严格读取。v3 顶层有 `taskRef/evidenceSelections/facts/conditions/sourceBindings/valueStages/businessCandidates/typeAssessments/quantityComparisons/valueSummaries/correspondences/amendments/unknowns/conflicts/ontology/scopeAssessment`，以及 `orderingClaims` 和新增的 **`readingItemResults`**；无 `locationReviews`。`ontology` 内十个类别和模型输出的业务定义保持。`correspondences/amendments` 首轮仍为空、包对才允许；`valueSummaries` 仍对每个**正式报告**的基础量恰一份。新合同中不提供模型可写的 `locationRef`/`declarationRef` enum。

下表列出全部 v1 模型输出中直接依赖位置或声明、以及被删除的 `locationReviews` 子字段。这里的 `factRef` 均指**本响应 `facts.factRef`**；它再指本响应的 `evidenceSelections.selectionRef`，并非源码位置 ID。`materialRef/useRef` 则只能取本次输入的允许集。

| v1 输出字段／命名空间 | v3 位置与约束 |
| --- | --- |
| `evidenceSelections.locationRef`（输入 `sourceLocations.locationRef` 或 null） | **删除**；保留 `selectionRef/materialRef/useRef/quote/context`。程序解析精确 span，优先用非空连续 quote；重复时 context 唯一消歧。原文定位结果仅在私有派生出处，不回填模型 JSON。 |
| `businessCandidates.locationRefs[]`（输入位置） | **删除**；复用已有 `businessCandidates.factRefs[] → facts → evidenceSelections`，候选的类型条件继续走 `typeConditions[] → conditions`。不把每个源码类型名自动生成候选；每个已报告候选仍恰一 `typeAssessment`。 |
| `sourceBindings.declarationRef`（输入 `declarations.declarationRef` 或 null） | **从模型输出删除**；`materialRef/useRef/expression/scope/bindingKind/factRefs` 保留。程序仅在保存的声明身份与已选事实能**唯一且直接**对应时附私有 `resolvedDeclarationRef`；否则留未解析/未知，不按同名跨方法或页面推断，也不新造符号解析器。 |
| `valueStages.effectLocationRefs[]`（输入位置） | **删除，不新增 `effectFactRefs`**；已有 `valueStages.factRefs[]` 指向实际声明、赋值、读取、比较或观察出口的事实。`bindingRef/useRef/executionContext/applicableConditionRefs/observationKind` 保留；条件背景由 `applicableConditionRefs → conditions.factRefs` 给出。`executionContext` 只能选本次 `uses` 提供的静态短身份，不是运行实例 ID。对有业务作用的阶段至少有可定位的事件事实；词法导航生成的每个变量不要求成为阶段。 |
| `valueStages.observationKind` 与 v1 `locationReviews.effectKinds[]` | 保留单一 `observationKind` 字段，必要时扩充枚举以区分 `DECLARATION/INITIALIZE/ASSIGNMENT/ACCUMULATE/OVERWRITE/READ/COMPARE/WRITE/RETURN/DISPLAY/PERSIST/UNKNOWN`；不再按位置另给一套 effectKinds。一个阶段若包含不同效果，拆成有依据的不同业务量阶段，而非把可选路径合成必经。 |
| `measures.observationExitRefs[]`（输入位置） | 改为 **`measures.observationExitFactRefs[]`**（本响应事实）；明确是返回、比较、表单、保存或显示等实际出口的事实子集，不因某段被登记为位置就称观察出口。宣称 `COMPLETE_WITHIN_PROVIDED_SCOPE` 的正式量必须有可定位出口证据；`PARTIAL` 可为空，但必须在 `valueSummary.staticGaps` 说明缺口。`stageRefs`、表达式、self/direct 输入、默认、单位、舍入、后处理等口径字段继续保留。 |
| `locationReviews[]` 的 `locationRef/decision/explanation` | **整表删除**。私有位置目录仍可查询；模型只为报告的业务断言建事实/定义/必要未知，不对全体位置标 relevant/context/not relevant。未报告位置不能自动判无关或证明完整。 |
| `locationReviews[].readBindings/writeBindings/quantityRefs/conditionRefs` | 无逐位置替代字段。程序从**已报告**的 `sourceBindings`、`valueStages.bindingRef/factRefs/applicableConditionRefs`、`measures.stageRefs`、条件/规则的 typed 引用及解析的 span 派生反向目录。派生目录说明索引可查，不证明依赖方向或业务量口径正确；不能补造缺失的模型事实。 |
| `locationReviews[].executionContext` | 无逐位置重复。`valueStages.executionContext` 只引用输入 `uses` 的稳定静态身份，程序以事实对应的材料/use 核对；**相同短身份也不证明同一次运行**。跨方法、异步回调、页面实例不得凭名称拼成一次执行。 |
| `locationReviews[].orderingClaims[]` | 移为可为空的根 `orderingClaims[]`，每项有唯一 `localId` 和 typed `subjectRef={taskRef, category:"measures"|"rules", localId}`。单包只可指本任务定义；包对可指当前或 prior 目录中真实存在的两侧定义，若补充/纠正 prior 顺序，须通过 `amendments` 明确其去向，不暗改旧结果。只有正式报告的量/规则需要且事实支持顺序时才写；不是每位置、每变量、每两个事实都必须比较。过程顺序仍由 `processes.stages/transitions` 表达，不混用量阶段 ID。 |
| `orderingClaims.fromLocationRef/toLocationRef`（输入位置） | 改为 **`fromFactRef/toFactRef`**（本响应事实），两事实须属于当前 subject 的证据/阶段/谓词依赖闭包，或由包对的明确 amendment 连接到 prior subject；均须解析到具体原文，不允许裸位置或跨无关 use 的事实。包对可在本次原文中新建事实作排序依据，但不能复写 prior 定义。量阶段由其 `factRefs` 和 `stageRefs` 连接，规则由其 `factRefs/conditionRefs` 连接。 |
| `orderingClaims.guard`（条件 ID）与 `relation=SEQUENCE_WITHIN_GUARD` | 改名 **`guardConditionRef`**，nullable，非空时只指本响应 `conditions.localId`；新合同顺序种类简记为 **`SEQUENCE`**。无附加条件且有控制依据的直线先后允许 null；端点若受分支、配置、循环等条件约束，必须引用实际完整 guard，不能用 null 抹掉可选路径，也不能造无证据的恒真条件。无法确认则 `UNKNOWN` 或不作 claim。`BRANCH_ALTERNATIVE/ASYNC_SCHEDULES/LOOP_CARRIED/UNKNOWN` 继续分开。 |
| `orderingClaims.executionContext`（模型重复的自由文本） | **删除**；程序从两端事实的材料/use 及相关 stage 的静态上下文身份核对。即使身份相同，也只说明所属实现片段相同，不能单靠它认定同次运行或必经顺序；顺序仍要有控制/guard 原文依据。异步安排不能推出跨回调全序。证据不足则不作先后断言或标 `UNKNOWN`。 |
| `orderingClaims.basisRefs[]`（事实 ID） | 改名 **`basisFactRefs[]`**（本响应事实），须支持所声称的方向/条件，而非仅证明两句原文都存在。`iterationBoundary` 保留；`LOOP_CARRIED` 必须标明迭代边界。 |
| `orderingClaims.relation=SEQUENCE_WITHIN_GUARD`（v1） | v3统一改为 **`SEQUENCE`**，搭配nullable `guardConditionRef`表达无附加条件或实际条件下的顺序；其他枚举为`BRANCH_ALTERNATIVE/ASYNC_SCHEDULES/LOOP_CARRIED/UNKNOWN`。旧枚举仅在v1读取，不混入新Schema／Validator／prompt。 |

### v3 精确响应增量：逐阅读项去向

以下为相对上述原文优先输出的**完整新增字段合同**，不是额外模型阶段或单独答案表。根 `readingItemResults` 必须是数组；每项恰有以下字段，不用自由格式的“已覆盖”摘要替代：

| 字段 | 类型与含义 |
| --- | --- |
| `readingItemRef` | 非空短 ID；必须且只能取本次输入 `readingItems[].readingItemRef`。本响应中唯一，作为该结果的主键。 |
| `disposition` | 恰为 `MODELED_SPECIFIC`、`GENERIC_SUPPORTED`、`UNRESOLVED`、`EXCLUDED` 之一。是本项证据处置，不是全入口或全仓完整性宣告。 |
| `currentCandidateRefs` | `businessCandidates[].candidateRef` 数组；候选的 `observationRole=CURRENT`，且其 `readingItemRefs` 包含本项。 |
| `sourceCandidateRefs` | 同上，`observationRole=SOURCE`。来源类型和当前类型是不同观察出现，即使后来映射到同一个真实定义也不合并候选出现。 |
| `otherCandidateRefs` | 同上，候选的 `observationRole=OTHER` 或 `UNKNOWN`；原候选仍保留实际 role，`UNKNOWN` 不被此数组重解释成 `OTHER`。 |
| `relationRefs` | 本响应 `ontology.relations[].localId` 数组；本项确有关系证据时指向实际定义，并核对两端候选与具体 objectType 映射。无关系依据时为空，不能为满足清单制造一条关系。 |
| `factRefs` | 本响应 `facts[].factRef` 数组；支持本项处置、角色、类型条件或关系的可定位原文事实。缺证据时可为空，但不能以空事实声称具体建模或有依据的排除。 |
| `reason` | 非空、具体说明当前处置的文字；不得只复述枚举或程序技术状态。 |
| `gaps` | 字符串数组，列本项尚未闭合的具体静态材料、关联、角色、类型判别或业务语义缺口；无缺口时为空。运行实例未知须与静态缺口分开。 |

`businessCandidates` 每项新增**非空** `readingItemRefs[]`，只可引用本次输入的阅读项。候选仍保留 `candidateRef/observationRole/typeConditions/factRefs` 等既有字段；`typeConditions` 仍指 `conditions`，事实仍经本响应 `facts → evidenceSelections → materialRef/useRef/quote/context` 取原文。一个候选可服务多个确有相同观察的阅读项，但每个阅读项和角色出现都须在 `readingItemResults` 反向列出；若同类型在当前与来源角色分别出现，须建两个候选，各自通过恰一 `typeAssessment`，可在证据支持下映射到**同一个** `objectTypes` 定义。一个页面可有多操作、多分支、多来源和多定义；清单数目不等于实体数目，不按“一页一实体”强制分配。

Schema 的 `readingItemRef` 允许集合取**本次已冻结输入清单**，并分别约束 `businessCandidates.readingItemRefs[]` 和 `readingItemResults[].readingItemRef` 的元素。Schema 可约束字段类型、枚举、非空候选阅读项引用及允许 ID，但不把“ID 在 enum 内”误当覆盖：后置 Validator 用输入清单集合与结果集合做**多重集精确相等**检查，漏项、重复项、外来项均拒绝。它还检查候选角色数组与 `businessCandidates.readingItemRefs/observationRole` 双向一致、每个候选恰一 `typeAssessment`、保留／纠正／合并的 typed 定义闭合、关系端点与候选映射一致、每条事实引文唯一定位。清单项可被评为未知或排除，故精确覆盖仅证明**逐项处置**，不证明业务建模成功。

`MODELED_SPECIFIC` 仅在本项有依据的当前／来源角色分别落到具体 `objectTypes`（`modelingKind=ENTITY/SUBTYPE/ROLE` 中确有区别的业务类型），实际来源关系落到以这些具体定义为端点的 `relations`，且条件、事实与本项用途一致时成立。无来源关系证据的页面操作可以独立形成一个具体定义；同一种订单的新建与修改两项可以各有候选而共用同一定义。真正的共用父类可有 `objectTypes.modelingKind=GENERAL`：仅作为支持定义时 `candidateRefs=[]`；若确有一个被报告的通用父类候选，v3 新增 `typeAssessments.modelingDecision=GENERAL` 与之对齐，其 `RETAINED/CORRECTED` 评估只属于 `GENERIC_SUPPORTED` 阅读项，不能充当 `MODELED_SPECIFIC` 的当前或来源端点。只有父类或“单据主表／关联单据”层级的证据时用 `GENERIC_SUPPORTED` 并说明尚缺的判别；无法确定则 `UNRESOLVED`，有事实证明本项在本次业务本体范围外才 `EXCLUDED`。这三者均不得计为具体建模成功；不能因页面标题、类型名、请求路径或表名自动排除或保留。

结构校验不能识破一个被模型命名为 `ENTITY`、实际却只有通用“单据”语义的伪具体定义，也不能凭 `EXCLUDED` 标签证明排除合理。语义验收必须回看本项原文中的静态类型条件、职责、来源选择及编号传递，核对模型的具体定义与关系是否匹配；错误名称、漏掉独立业务类型、虚构关系或用未解析 API 链否定已可直接读取的页面类型，都判业务语义失败。程序不新增按名称猜业务的分类器或模型答案修复器。该检查复用现有来源投影、校验和人工／固定样本验收边界。

`orderingClaims`的事实端点是**业务解释的局部偏序断言**，不是程序给模型的全部源位置列表。一个事实只记录原句及其观察；是否先于另一事实、是否经过可选分支、是否同次执行仍须审查代码控制条件。程序只做可确定的 ref/owner/context/控制支持与环检查，不把词法先后当成语义前置。没有足够依据就不创建 claim；`valueSummary.staticGaps` 说明对正式量未能闭合的静态阶段，不能用 `COMPLETE_WITHIN_PROVIDED_SCOPE` 自报掩盖。

输入侧的旧 `sourceLocations[]`、`declarations[]`、`valueReadingTasks[]`（含旧 `seedRef/locationRefs`）以及 `OntologyReadingPacket.locationRefs/declarationRefs` 仅作**程序私有索引**；`OntologyValueNavigation` 的词法数字候选是导航，不是模型必须逐变量回答的业务清单。`OntologyRequestFactory → OntologySchemaFactory/OntologyWireContract` 不再把这两套 ID 作为可填输出 enum；`OntologyResultValidator` 与 `OntologyReportProjection` 可读私有目录作验证和出处展开，但不能反向要求输出登记项全覆盖。若某旧 ID 根本没有唯一对应，不制造 v3 同名假 ID。此处也涵盖 `OntologyReferenceIndex/FirstRoundInputs/PriorReferenceCatalog` 中 v1 `locationReviews.locationRef` 分类及汇总器对该类的依赖；全部由 v3 的事实／根顺序断言合同替换。逐项恰一的对象是**外部冻结的 `readingItems`**，不是所有技术位置或词法变量。

## 3. 保留的业务结构与响应示意

v3不降低防泛化和口径合同。每个已报告 `businessCandidate` 恰一评估；保留、纠正者链接同类别实际定义，合并链无环且指向终点，关系两端必须等于具体候选映射的 `objectTypes`。 `objectTypes.candidateRefs`也逐项反查候选的最终评估：经合并链解析后的实际definitionRef必须等于本定义，不能只检查候选ID存在。共有父类或兄弟类型不得重复认领已落到另一具体定义的同一候选；支持父类可有空candidateRefs，继承另以明确类型关系表达。此检查不靠名称判断业务含义。具体业务类型不能被共表、同文或“当前/来源”位置代替；状态通常是属性，查询键不证明全局唯一。规则保留谓词与成立/拒绝/默认处理；过程保留条件分支、循环、异步和同实例证据边界。正式量仍区分自身绑定、直接输入、条件、阶段、默认/覆盖、单位/换算/舍入/后处理、观察出口；比较只针对有业务依据的两量，分别判差额和比例的已有实现、分析建议、不适用或证据不足。`SOURCE_IMPLEMENTATION/BUSINESS_INTERPRETATION/ANALYSIS_PROPOSAL` 不得混写，派生指标不冒充已有报表或运行成功。

下面仅展示**局部字段形状**，不是一份可直接发送的完整响应或真实 jshERP 事实；其余十类定义、条件表达式及量口径字段仍按本合同填写。假设输入 `R7/U7` 确实拥有这段连续原文，并且保存的控制依据支持所写 guard：

```json
{
  "evidenceSelections": [
    {"selectionRef":"S1","materialRef":"R7","useRef":"U7","quote":"amount = row.getAmount();","context":"if (enabled) { amount = row.getAmount(); }"},
    {"selectionRef":"S2","materialRef":"R7","useRef":"U7","quote":"return amount;","context":"return amount;"}
  ],
  "facts": [
    {"factRef":"F1","evidenceSelectionRef":"S1","observation":"条件成立时覆盖本次金额","limitations":[]},
    {"factRef":"F2","evidenceSelectionRef":"S2","observation":"当前方法返回该局部金额","limitations":[]}
  ],
  "valueStages": [
    {"localId":"V1","bindingRef":"B1","useRef":"U7","executionContext":"CTX7","applicableConditionRefs":["C1"],"observationKind":"OVERWRITE","factRefs":["F1"]},
    {"localId":"V2","bindingRef":"B1","useRef":"U7","executionContext":"CTX7","applicableConditionRefs":[],"observationKind":"RETURN","factRefs":["F2"]}
  ],
  "orderingClaims": [
    {"localId":"O1","subjectRef":{"taskRef":"T1","category":"measures","localId":"Q1"},"fromFactRef":"F1","toFactRef":"F2","relation":"SEQUENCE","guardConditionRef":"C1","basisFactRefs":["F1","F2"],"iterationBoundary":null}
  ],
  "ontology": {"measures":[{"localId":"Q1","stageRefs":["V1","V2"],"observationExitFactRefs":["F2"]}]}
}
```

`C1`、`B1`、`Q1` 的完整 typed 记录以及十类其它数组在真正响应中必须存在。`CTX7` 是输入 `uses` 提供的**静态片段身份**，不证明两事实属于同一运行实例。若 return 不一定发生在该赋值之后，不能用上述 claim；应保留分支与静态缺口。程序解析 S1/S2 的准确 span，未登记旧位置 ID 也不妨碍引用；若 quote/context 无法唯一定位，整条依赖不能作为已验证出处。

下例也是**可独立解析的局部 JSON 片段，不是一份完整 v3 响应或真实客户代码**。假设输入清单确有两个页面操作 `RI_CREATE/RI_UPDATE`，并且两段假想原文分别由 `R1/U1`、`R2/U2` 提供；新建和修改各有一个观察候选，却都映射到同一个有证据的订单类型 `O_ORDER`。其余候选、定义、事实的合同必填字段及十类数组在真实响应中仍必须齐全。此例位于设计文档，不写入通用 prompt 作为行业答案。

```json
{
  "taskRef": "T_DEMO",
  "readingItemResults": [
    {"readingItemRef":"RI_CREATE","disposition":"MODELED_SPECIFIC","currentCandidateRefs":["BC_CREATE"],"sourceCandidateRefs":[],"otherCandidateRefs":[],"relationRefs":[],"factRefs":["F_CREATE"],"reason":"此操作按明确类型值新建订单","gaps":[]},
    {"readingItemRef":"RI_UPDATE","disposition":"MODELED_SPECIFIC","currentCandidateRefs":["BC_UPDATE"],"sourceCandidateRefs":[],"otherCandidateRefs":[],"relationRefs":[],"factRefs":["F_UPDATE"],"reason":"此操作修改同一业务类型的订单","gaps":[]}
  ],
  "evidenceSelections": [
    {"selectionRef":"S_CREATE","materialRef":"R1","useRef":"U1","quote":"form.kind = 'order';","context":"form.kind = 'order';"},
    {"selectionRef":"S_UPDATE","materialRef":"R2","useRef":"U2","quote":"form.kind = 'order';","context":"form.kind = 'order';"}
  ],
  "facts": [
    {"factRef":"F_CREATE","evidenceSelectionRef":"S_CREATE","observation":"新建操作写入订单类型","limitations":[]},
    {"factRef":"F_UPDATE","evidenceSelectionRef":"S_UPDATE","observation":"修改操作写入订单类型","limitations":[]}
  ],
  "businessCandidates": [
    {"candidateRef":"BC_CREATE","observationRole":"CURRENT","readingItemRefs":["RI_CREATE"],"typeConditions":[],"factRefs":["F_CREATE"]},
    {"candidateRef":"BC_UPDATE","observationRole":"CURRENT","readingItemRefs":["RI_UPDATE"],"typeConditions":[],"factRefs":["F_UPDATE"]}
  ],
  "typeAssessments": [
    {"candidateRef":"BC_CREATE","candidateDisposition":"RETAINED","modelingDecision":"ENTITY","definitionRef":{"taskRef":"T_DEMO","category":"objectTypes","localId":"O_ORDER"}},
    {"candidateRef":"BC_UPDATE","candidateDisposition":"RETAINED","modelingDecision":"ENTITY","definitionRef":{"taskRef":"T_DEMO","category":"objectTypes","localId":"O_ORDER"}}
  ],
  "ontology": {"objectTypes":[{"localId":"O_ORDER","name":"订单","modelingKind":"ENTITY","candidateRefs":["BC_CREATE","BC_UPDATE"]}]}
}
```

## 4. 校验、消费与版本边界

### 服务Schema与程序成员资格检查

服务Schema和解析、保存使用同一份实际Schema。所有`const/enum`标量节点明确声明类型；字符串和null不能只依赖标准JSON Schema推断。复用服务明确支持的`anyOf`表示既有互斥标签联合：operand的四个`kind`互不重叠，typed引用的任务／类别分支也按已知身份互斥；须证明替换后接收集合等价，不能将任意有交集的`oneOf`盲换为`anyOf`。

材料／用途／执行上下文及prior局部记录ID不在服务Schema反复展开大枚举，复用既有非空`id`定义。阅读清单采用有限前置约束：`readingItemResults.minItems=maxItems=N`，N来自本次唯一输入项数；在全Schema总枚举值不超过1000时，仅在共享`providedReadingItems`定义枚举一次全部阅读ID，候选反链和结果字段复用它。超出剩余枚举预算则回到原非空id，保留固定N与后置成员核对，不截断清单或增调用。数量和允许ID均不能阻止重复ID占位，原`OntologyResultValidator`仍执行输入多重集精确相等、归属、角色、具体定义和连续引文检查。静态业务性质等小枚举保留；不采用“实验弱校验、正式强校验”。最近E116仅回应23／54而Schema通过，证明此前只留后置数量检查存在生成约束缺口；本项最小修正先做直接RED／GREEN，不能据此宣称语义改善。

Provider前检查实际生成Schema的已知服务限制；本轮核对的官方限制包括总枚举值不超过1000、对象字段总数不超过5000、对象封闭且字段均required，以及不支持`not/allOf/if/then/else/dependentRequired/dependentSchemas`。标准AJV编译通过不能代替服务兼容检查。2026-10-17首次E116的实际Schema有1855枚举值，且48个标量节点缺type；首次因type被服务拒绝、无业务回答；直接回归后以兼容Schema重发原请求，服务已接受并返回，但程序与语义验收仍失败，见[当前有限验证](source-first-verification-20261017.md)。不把Schema接受或底层重连隐藏成一次成功识别。[官方Structured Outputs子集](https://developers.openai.com/api/docs/guides/structured-outputs?api-mode=responses)说明上述服务限制；现有代码与实际诊断决定本模块如何前置阻断。

单包`amendments/correspondences`继续`maxItems=0`，其中不可到达的`priorTaskScopedRef`不用服务不支持的`not:{}`占位，改用`type:null`；只有在上述两个根数组仍强制为空且没有其他可达引用时，整个响应的接受集合才等价。包对仍使用真实prior引用，不能套用该空占位。对象节点不保留为测试夹具额外注入的`items`；测试直接取真实`objectType`定义，不让测试便利改变模型合同。这两项不增加可回答记录、不删除业务字段，须直接验证空数组限制、根接受集合及原先断言保持。

| 层/现有消费点 | v3 必须执行的动作与失败界线 |
| --- | --- |
| `OntologyWireContract`、`OntologyResponse.parse/reopen` | 同一 `ontology-response-v3` Schema 约束上述字段、顶层数组、十类定义、允许集合、`GENERAL` kind/decision 和条件类型；从 `ontology-source-first-input-v2` 的 `readingItems/sourceUnits/uses` 给出清单、材料、用途、静态上下文允许集。避免服务拒绝的 `$ref` 并列 `description`。严格 JSON、唯一局部 ID、无额外模型位置字段；Schema 合法不等于业务正确。 |
| `OntologyResultValidator` 与来源投影 | 先以冻结 `readingItems` 和响应 `readingItemResults` 做主键多重集精确覆盖，再核候选 `readingItemRefs` 非空/归属/角色反链、处置与实际定义/关系闭合；不把 `GENERIC_SUPPORTED/UNRESOLVED/EXCLUDED` 当具体成功。逐 selection 检查材料/use 所有权、连续原句、唯一消歧；再核 facts/conditions/bindings/stages/量/指标/orderingClaims 的类别、引用、作用域和表达式元数。`valueStages.factRefs`须属于其 use 的已选事件，`measures.observationExitFactRefs`须是该量或其阶段事实的已报告出口子集；`COMPLETE_WITHIN_PROVIDED_SCOPE` 必须有出口事实，`PARTIAL` 可缺出口但须明确静态缺口。跨轮 subject 须属于真实 prior 目录且有明确 amendment。删除 `packet.locationRefs` 全量恰一校验；`valueSummaries`仍对正式量恰一，静态缺口与运行未知分开。程序解析出的 span 只证明可定位，断言是否由该句支持仍需语义核对。 |
| `OntologyReportProjection` | 由已报告 fact→selection→span 与 stage/measure/condition 生成来源和量反向目录，不能继续遍历 `locationReviews` 或 `effectLocationRefs`。可沿用唯一匹配到的内部旧位置 ref，但缺旧 ref 时仍保留解析出的 exact span；不生成假位置 ID。`assignment/use/unclassified` 只能依据模型报告的 stage kind 与事实，未涉及的后台锚点不算已读。 |
| `OntologyReferenceIndex`、`FirstRoundInputs`、`PriorReferenceCatalog`、`OntologyCatalogConsolidator` | 注册根 `orderingClaims.localId`，另注册 `readingItemResults` 类别并以 **`readingItemRef`** 作结果主键和 typed 入边；既有 typed ref 形状 `{taskRef,category,localId}` 中，此类别的 `localId` 必须装入真实 `readingItemRef`。移除 `locationReviews` 类别及依赖。pair 的左右两份**完整 v3 首轮响应**必须各带全部 `readingItemResults`、验证状态，按已冻顺序传入；prior 目录分别收录两侧真实任务／类别／键，不用摘要替代完整结果。输入 `readingItems` 的旧→本轮 ref 映射与 prior `readingItemResults` 的 `{taskRef,category:"readingItemResults",localId:readingItemRef}` 索引是**两张不同映射**：前者指本轮阅读对象，后者指旧回答，不以同名 ref 推定同一记录或合并两侧。pair 中若补充、限制、替换或撤销 prior 项结果，须用 `amendments.targetTaskScopedRef` 明确指向旧主键，用 `replacementRecordRef`（适用时）指向本轮同类别完整替代，并交代所有受影响候选／定义／关系依赖的去向；不能静默覆盖、把旧 `UNRESOLVED` 改称已成功，或为历史缺字段制造回答。顺序断言、量总结的旧记录修订同样闭合。 |
| 保存、准入、查询和渲染 | 请求指纹绑定实际模型视图、四份提示资源中的实发内容、v3 Schema、profile、清单和两份完整首轮；原答先捕获，失败不自动重试/修补。`OntologyAdmissionDecision`、catalog publisher、artifact reader 当前硬编码 `ontology-response-v1`，新批次必须显式识别 v3；若外层任务结果、catalog、source-map 或派生量／阅读项目录改变序列化形状或不变量，则分别升版本并更新读者，不能以 v1 标签写新形状。三图和说明只读被接受的同一结构，按阅读项处置显示具体成功与未闭合项，不凭派生索引增添业务结论。 |

**历史不重写。** 旧原始响应、校验报告、私有模型记录、catalog、任务结果和发布物按其原合同 Schema／摘要／准入范围严格保留。现行生产 v1 与失败私有 input-v1/response-v2 皆不能补造 `readingItemResults`、重标 v3、按新规则追认或进入 v3 包对充当首轮。新实验与正式迁移使用同一目标 `ontology-source-first-input-v2`＋`ontology-response-v3`＋`ontology-profile-v3`＋`source-first-v2` 组合；由冻结请求的 Schema `$id`、prompt 资源和私有 prepared snapshot 合同标记选择读法。不能用更宽的实验 Validator 放行，再声称正式合同一致。新输入清单、prompt 或 Schema 变化会改变指纹，旧任务不能冒充新合同的精确复用。无需新增用户配置框架、公共 Agent 方法或分析步骤。即使外层形状未变，读者也必须按嵌入合同严格派发，不能让旧 reader 将 v3 内容作为 v1/v2 接受；主设计的版本矩阵应列齐所有实际保存与查询消费者。

**直接验收门槛。** 先用同一冻结包证明完整正文、用途、XML 动态分支、短 ref/出处和字段缺省保真，并验证必需来源缺失时在调用前阻断；再证明每个冻结阅读项恰一结果、候选角色反链、真实具体定义与关系端点闭合，同时无逐锚点/逐数值变量输出义务且正式量的默认、上游、覆盖、出口可用 facts/stages 表达。随后分别看 Provider/Schema/字符/输出准入、JSON/typed 引用、引文对应、业务语义；真实两轮至少核 E116 的三个具体实体和两来源关系、E114＋E116 包对的两场景数量/差额/比例及修订、财务保存/欠款和统计时间/过滤/去重口径。须有负例：清单 100% 回应但仅有 GENERAL 父类、伪装 ENTITY 的通用“单据”、或把明确页面类型以未解析 API 为由标 EXCLUDED，均不得通过具体语义验收。容量下降、程序可逆映射、Schema/引用通过或自报 `COMPLETE` 都不能代替证据足够与业务语义通过。E116 私有薄实验只执行其中有限范围且失败，完整消费者与两轮检查尚未通过。

## 校验实现补充边界

关系端点不能只比较`localId`。程序沿候选合并链找到最终保留定义，核对完整`{taskRef, category:"objectTypes", localId:端点}`；同名局部ID指向属性等其他类别必须拒绝，合法合并不得误拒。此检查只证明类型与引用闭合，不证明业务关系的原文含义。

包对输入允许未被必需阅读项使用的可选`availability=MISSING, bodyRef=null`材料，保留缺失状态和私有来源。只有此情形可保留null；FULL_TEXT／DECLARATION_ONLY缺bodyRef仍拒绝。任一必需阅读项为MISSING_REQUIRED_SOURCE仍阻断，不得因可选缺口放宽。
