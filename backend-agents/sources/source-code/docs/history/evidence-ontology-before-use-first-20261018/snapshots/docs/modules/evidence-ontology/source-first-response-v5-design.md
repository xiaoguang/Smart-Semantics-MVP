# response-v5：阅读项拥有观察和来源关系的详细合同

状态：**详细合同已完成并进入零模型薄实现；尚未实现／生成Schema／业务复测。** 用户同时批准可定位的证据、合同和程序设计问题自主修正、验证。本文拥有当前v5增量；[v4合同](source-first-response-v4-design.md)和真实原答保持冻结，不自动升级。[方向与字节试算](source-first-response-v5-review-proposal.md)说明取舍，[当前验收](source-first-verification-20261017.md)保留失败。

## 1. 目的、输入及边界

输入仍为input-v2完整相关源码、真实用途、54等实际输入阅读项及具体缺口；选择和补齐算法不变。第一轮一个入口一次；第二轮筛选包对带完整双首轮一次。固定339／944任务清单、十类业务识别、原70／13／30验收目的、原文／数量／条件／阶段检查保持。

本次只移动输出拥有权：模型在阅读项内写观察及来源关系，程序从真实拥有路径生成编号；事实和原句同处登记一次，其他结论引用实际位置。程序不补实体、关系、方向、公式或业务同义，不按页面名称预填答案。

## 2. 统一结构及继承规则

根恰15字段：taskRef、readingItemResults、ontology、facts、conditions、sourceBindings、valueStages、quantityComparisons、valueSummaries、orderingClaims、correspondences、amendments、unknowns、conflicts、scopeAssessment。objectTypes由观察的真实内嵌定义提供；ontology仍恰有identityCandidates/properties/relations/actions/rules/processes/dimensions/measures/metrics九数组。

本页未明确替换的v4字段、类型、必填、空值和检查全部继承，不能自行删除。模型原答不含businessCandidates或evidenceSelections根字段，不含程序projection。所有对象封闭、所有声明字段required；可空通过明确null分支。严格JSON在转Map前拒绝重复／等价转义键和尾随值。

## 3. 实际输入键拥有阅读结果

readingItemResults按本次每个真实readingItemRef生成封闭必填键，恰一项、不多不少；不靠数组条数或模型自报候选核覆盖。每值：

| 字段 | 完整类型／要求 |
| --- | --- |
| disposition | MODELED_SPECIFIC／GENERIC_SUPPORTED／UNRESOLVED／EXCLUDED |
| factIndices | 当前facts数组下标的整数数组，0起算，不接受字符串、布尔数、负数或越界 |
| reason | 非空说明 |
| gaps | 字符串数组 |
| observations | 封闭对象，恰含CURRENT/SOURCE/OTHER/UNKNOWN四数组，项目为第4节观察 |
| sourceLinks | **仅输入kind=SOURCE_SELECTION的值有此字段**，数组项目见第5节；其他kind禁止此字段 |

一个实体可以跨多个用途复用，但观察分别拥有：新观察用REFERENCE_OBJECT显式引用同一定义，不把不同角色合并。没有对象的统计用途仍可用九类定义构成具体识别。

SOURCE_SELECTION声称MODELED_SPECIFIC时，CURRENT和SOURCE数组分别至少一项；其活跃观察必须具体解析，sourceLinks须覆盖本项每个活跃SOURCE观察。当前对象不能仅借父项隐式出现。若无法给具体观察或关系，不能声称此处具体成功，保留真实未决／通用范围。其他阅读项沿用v4具体识别检查。GENERIC／排除／未决和语义通过分开统计，不强造实体凑数。

## 4. 观察、定义与引用地址

观察的角色和阅读项来自拥有路径，模型不填candidateRef/observationRole/readingItemRefs。公共字段恰为observedName、useRefs、typeConditions、availableIdentity、behavior、factIndices、limitations、decision、reason、behaviorDifferences、decisionConditionRefs、decisionFactIndices（共12项），保留v4原类型。

| decision | 额外必填及语义 |
| --- | --- |
| DEFINE_OBJECT | observationStatus及完整definition；status仍RETAINED/CORRECTED |
| REFERENCE_OBJECT | observationStatus、definitionRef（ObjectRef） |
| AS_ATTRIBUTE | observationStatus、definitionRef（v4真实properties的typed ref） |
| MERGE_CANDIDATE | mergeIntoObservationRef（仅本轮ObservationRef，真实同角色重复观察） |
| EXCLUDE | 不增加假定义／目标 |
| UNRESOLVED | 不增加假定义／目标 |

definition恰11字段：name、meaning、nature、limitations、conditionRefs、modelingKind、baseObjectRef、typeDiscriminatorConditionRefs、businessThing、instanceHandling、responsibility。它的用途取观察useRefs，依据取decisionFactIndices；不另填localId/useRefs/factRefs。modelingKind、nature、类型／父类／职责边界继承v4。baseObjectRef为null或ObjectRef。GENERAL可作OTHER辅助，不能顶替具体当前／来源角色。

ObservationRef恰`{readingItemRef,role,index}`，role四角色枚举，index实际非负整数；readingItemRef必须是本次输入键、对应数组必须有该位置。不存在、类型不符、自指或引用环都拒绝，不猜一个相似名字。

ObjectRef为两种封闭分支之一：本轮ObservationRef；或`{priorRef}`，priorRef为包对目录中真实objectTypes短别名，单包不接受prior分支。它须最终指向真实DEFINE_OBJECT定义；属性、排除、未知、断链不当实体。REFERENCE可跨角色落到同一实体；MERGE仍只能同角色。属性／动作／量等对象引用可以使用显式prior对象，不能因旧检查器暂只接受本轮字符串就省略检查或造一个影子实体。

普通实体引用字段名保留、值型统一ObjectRef：identityCandidate.objectRef、property.ownerObjectRef、action.participantObjectRefs[]、rule.objectRefs[]、dimension.observedObjectRef、measure.objectRefs[]及definition.baseObjectRef。其中base可空，其余沿用原必填／数组规则。不得继续填写旧O/C字符串。

## 5. 来源关系与其他关系

SOURCE_SELECTION每条sourceLink恰：currentIndex、sourceIndex、orientation、name、meaning、nature、useRefs、conditionRefs、factIndices、limitations、carrier、mechanism、cardinality、optional。

currentIndex/sourceIndex只指**本项**CURRENT/SOURCE数组位置；orientation为CURRENT_TO_SOURCE或SOURCE_TO_CURRENT。程序按模型选择的方向产生两端，不根据字段名称自行纠正。业务字段继承v4 relation；cardinality.basisRefs迁为basisFactIndices。不存在的端点、非实体端点、相互矛盾的范围及未覆盖活跃来源仍失败。

模型不在sourceLink写localId、readingItemRefs、direction或候选端点回声。实体名和orientation可确定性渲染方向；不因此补机制、载体或基数。一个阅读项的源分支不能合成另一阅读项的泛化边。

ontology.relations用于其他实际业务关系，保留v4字段但将sourceCandidateRef/targetCandidateRef改为fromObservationRef/toObservationRef（本轮ObservationRef），删除direction字符串；仍由显式两端渲染方向。若引用prior实体，先在本轮声明REFERENCE_OBJECT观察，保留其当前角色和范围。

RelationRef为三种封闭分支：`{kind:GLOBAL,localId}`指本轮全局relation；`{kind:SOURCE_LINK,readingItemRef,index}`指本轮sourceLink；`{kind:PRIOR,priorRef}`指目录真实relations。dimension.relationRefs[]和measure.joinRelationRefs[]使用此型。错类、缺项、越界和未经声明的prior失败。不能按关系名字匹配修复。

## 6. 事实只写一次及完整迁移

facts为数组，每项恰useRef、quote、context、observation、limitations。quote非空连续原文；context为null或必要连续消歧原文；useRef属于本次真实用途；observation非空；limitations为字符串数组。程序沿真实use找材料、正文和静态作用域，不让模型再次选择materialRef或evidenceSelectionRef。每个事实按真实位置登记，facts数组在保存及canonical中不重排。

| v4字段族（递归适用实际记录） | v5字段 | 类型／检查 |
| --- | --- | --- |
| factRefs | factIndices | 当前真实整数下标数组 |
| decisionFactRefs | decisionFactIndices | 同上 |
| cardinality.basisRefs | cardinality.basisFactIndices | 同上 |
| basisFactRefs（orderingClaims） | basisFactIndices | 同上 |
| sourceFactRefs（valueSummaries） | sourceFactIndices | 同上 |
| observationExitFactRefs（measures） | observationExitFactIndices | 同上 |
| fromFactRef/toFactRef（orderingClaims） | fromFactIndex/toFactIndex | 当前真实单下标 |
| facts.factRef/evidenceSelectionRef | 删除 | 事实／选择身份由程序生成 |
| definition.factRefs | 删除重复声明 | 明确使用拥有观察的decisionFactIndices |

实际命中包括观察、九类定义、condition、sourceBinding、valueStage、process.stages、quantityComparison、amendment、correspondence、unknown、conflict、reading结果及上表专门字段。Schema全树检查不得遗留任何FactRef字段；不把普通condition/measure/stage/property引用误改成事实下标。

每个索引严格为整数（JSON布尔不当整数），在0≤index<len(facts)内。原句存在、下标合法仍不证明支持断言；语义验收保留。所有默认、直接输入、税／配置覆盖、空值、单位、完整表达式、量总结、出口和顺序检查继承；空AND、缺操作数、合法位置指错业务量仍失败。

当前factIndices只指当前facts；包对需要本轮断言的依据时按本轮完整源码建立真实当前事实，不把prior下标隐式当当前。prior事实用于显式修订／追溯时按真实typed目录定位。

## 7. 程序编号、校验及内部视图

程序使用实际输出JSONPointer作局部身份，按RFC6901转义阅读键：观察`/readingItemResults/{key}/observations/{role}/{index}`；其定义再加`/definition`；来源关系`/readingItemResults/{key}/sourceLinks/{index}`；事实／选择`/facts/{index}`。类别和taskRef共同区分身份。其他既有定义保留真实localId，全局关系localId不允许以`/`开头，避免与程序拥有路径相撞。对外稳定业务ID仍由合法汇总阶段分配。

当前typed subject/replacement等既有`{taskRef,category,localId}`结构保持；观察／实体／来源关系／事实的localId为上述真实拥有路径。引用是输出地址，不是宿主源码路径。模型主要使用ObservationRef、RelationRef和事实整数；少量typed记录指向必须精确存在，不能据拼写猜测。

流程：严格解析→同一v5Schema→输入键／角色／地址／索引／决定校验→解析显式引用链→按真实支持定位原文→继承条件／量／阶段检查→程序投影→分层验收。错误保留原答，projection为空，阻断合法包对前置／正式图。

薄实现复用已有读取、Schema变换、原文、公式和量检查；程序拥有的内存类型视图不冒充v4模型原答、不以v4标签保存。若旧检查入口无法表示明确的prior对象，只作有直接正反例的有限扩展，不能删检查、猜同义或复制假实体。无新解析器、通用数据流／修复／恢复框架。

projection-v2恰9字段：formatVersion、responseFingerprint、projectionPolicyDigest、observationTargets、readingItemIndex、objectObservationIndex、resolvedRelationEndpoints、definitionOrigins、factOrigins。角色反查来自真实拥有位置；factOrigins记录当前index、真实JSONPointer、use及解析到的原文位置；实体／关系来源指真实拥有路径，不复制定义全文。raw／canonical响应与投影分别保存和重开；canonical不混入程序字段。

| 投影字段 | 精确含义 |
| --- | --- |
| formatVersion | 固定ontology-response-projection-v2 |
| responseFingerprint | 实际严格解析后canonical v5原答的sha256；raw原字节另存 |
| projectionPolicyDigest | 固定代码／策略身份，变化不能复用旧准入 |
| observationTargets | 以真实观察JSONPointer为键；各值含observationRef、resolution（OBJECT/ATTRIBUTE/EXCLUDED/UNRESOLVED）、targetRef（真实typed目标或null）、terminalObservationRef（本轮终点或null）；prior目标保留原任务身份 |
| readingItemIndex | 以输入键为键；各含currentObservationRefs/sourceObservationRefs/otherObservationRefs/unknownObservationRefs/definitionRefs/relationRefs；角色数组用ObservationRef，definitionRefs用typed目标，relationRefs用本轮RelationRef；只按实际声明归属生成 |
| objectObservationIndex | 数组，各含objectRef和observationRefs；只收实际观察，不把属性引用补成新观察 |
| resolvedRelationEndpoints | 数组，各含relationRef（本轮RelationRef：GLOBAL或SOURCE_LINK）、fromObjectRef/toObjectRef（真实typed对象目标）；按模型显式两端／orientation解析 |
| definitionOrigins | 数组，各含definitionRef、ownerRef、jsonPointer；嵌套观察／实体／来源关系owner为整个readingItemResults，其他全局定义owner为自身 |
| factOrigins | 数组，各含index、factRef、jsonPointer、useRef、selectionRef；selectionRef指既有source-map中的真实解析选择，不重复复制文件范围或新建产物 |

所有表确定性排序但不重排raw数组。额外投影字段、伪造拥有路径或对不上同一raw/bundle均失败。先校验模型可引用的v5目录，不能因内部复用视图含额外机器节点就放行外部引用。


## 8. 包对与唯一修订拥有者

两份完整真实v5原答＋各四字段validation保留。每份必须与原input、同一Schema和bundle复验；v4、造首轮、缺一端、仅contractComplete=true均不能放行。当前inputRefMap只重映射本轮来源／用途／reading键，不改prior原答位置。

沿用五字段priorReferenceCatalog（ref/taskRef/category/localId/side）：readingItemResults按真实键；businessCandidates按真实观察路径；objectTypes按DEFINE内definition路径；relations含全局真实localId和sourceLink真实路径；facts按真实facts路径；不登记evidenceSelections类别，因为它已由事实同处拥有、不是模型独立记录；其他类别保持真实记录。派生投影不登记为模型可修订记录。相同下标／键在不同任务、类别、侧别都不同。

观察、内嵌实体、sourceLinks的唯一修订拥有者是**其整个readingItemResults记录**。不得同时独立修订其观察、实体或来源关系；该父记录只允许REPLACE／RETRACT。替代必须指本轮完整readingItemResults。外部实体、候选、事实、关系、阅读声称等实质依赖逐项REDIRECT或QUARANTINE，目标类别及拥有位置分别核对。不能换父记录却让依赖继续指撤回的子定义；也不能用父替代证明同型。facts同样只通过整个事实记录REPLACE／RETRACT，不独立修订其程序派生原文选择；其他根类别的修订继承原约束，原答不覆盖。完整有效依赖图和发布在R6验收，不以少量owner形状检查宣称全部完成。

## 9. 通用提示词（每任务实发三段）

### common.zh.txt

```text
依据已给完整源码及实际用途，识别十类业务定义，不使用行业惯例或未提供的历史答案。

逐readingItem在其结果内登记CURRENT、SOURCE、OTHER、UNKNOWN观察。说明业务事物、实例定位、职责及行为，再当场决定定义、引用、属性、同角色合并、排除或未决。共表不自动合并；状态、页面或名称变化不自动拆实体。具体业务不能仅列成分类维度或被GENERAL父类替代。不同角色可显式引用同一定义，不把两种角色吞成一个观察。

同时核对：对象是什么及其职责；身份的内部ID、业务编号和已知范围；属性与默认；关系的明确两端、方向、字段、机制和条件；动作的输入、前提、变化、输出与拒绝；规则的完整条件及允许、拒绝、默认、异常、权限和配置；过程的真实交接、分支、循环、分批与失败；维度的筛选分组用途和粒度；基础量的来源、过滤、关联、聚合、时间、单位、换算、默认、空值、舍入、后处理和观察出口；指标的业务问题、基础量和有序公式。

对有交接或比较依据且范围、粒度、单位、时间可比的量，分别判断差额和比例是已有实现、派生分析候选、不适用或证据不足；列明零分母、空值和超量边界。向前查量的直接输入，向后查条件赋值、累计和覆盖；局部值、表单值及阶段分开。

实质断言以真实用途及连续原文建立facts，一份原文事实只登记一次。引用合法仍须支持断言。未确认调用、缺源码、歧义和静态／运行未知保留；不补币种、制度、唯一性或实际成功。区分源码已有实现、业务解释和派生分析。只为实际业务结论建立必要事实、条件、绑定和阶段，不逐技术变量作答。
```

### single-entry.zh.txt

```text
本任务SINGLE_ENTRY，一次完成本入口全部已给材料的十类识别。readingItemResults恰用全部输入键；父项不替代子项，共享源码读一次，各用途分别建模。

对每项SOURCE_SELECTION，在本项分别声明当前和选中来源观察。按实际页面调用参数、选项、回调和字段传递辨认具体两端，逐选择写sourceLinks及方向；通用组件返回选中记录不足以独自证明来源类型。缺依据写本项缺口，不把不同来源压成一条泛化边，也不声称具体成功。其他阅读项允许形成真实非实体定义，不按页面数强造实体。

不请求导航、补读或修复对话；correspondences和amendments为空。
```

### entry-pair.zh.txt

```text
本任务ENTRY_PAIR，共读两包完整源码、当前用途及两份完整真实首轮和验证状态。首轮待核对，不自动正确。

按本轮reading键／use登记观察、事实和来源关系；prior使用已给真实typed目录或短别名。当前facts[0]不等于先前facts[0]，左右同键或同下标也不等同。核对业务两端、同型与差异、标识传递、状态／数量／金额影响和可比量；技术重合、同名、共表不证明业务同义。

显式给对应、修订、范围和冲突。观察、实体及sourceLink只通过其整个readingItemResults拥有记录REPLACE/RETRACT；处理所有实质依赖，不只改名字或保留已撤回端点。不裁首轮，不覆盖原答，不新增第三轮。
```

### output-contract.zh.txt

```text
只返回本次ontology-response-v5实际Schema的完整JSON。

readingItemResults用全部输入ID作必填键，每项在observations四角色数组内同处给决定和完整定义／引用；不填候选编号、实体编号或反向表。对象引用使用{readingItemRef,role,index}，包对引用真实prior对象可用{priorRef}。index均0起算，必须有真实位置。六种decision及额外字段按Schema，不另写businessCandidates或ontology.objectTypes。

SOURCE_SELECTION的sourceLinks只用本项currentIndex/sourceIndex和CURRENT_TO_SOURCE或SOURCE_TO_CURRENT指定两端；业务载体、机制、条件及基数完整。其他关系用fromObservationRef/toObservationRef。只有通用或未决结果不能声称MODELED_SPECIFIC。

facts每项直接给useRef、连续quote、必要连续context、observation及limitations；材料由程序沿use定位，不另填materialRef、factRef或evidenceSelectionRef。各factIndices字段引用真实facts数组下标，只有实际已写出的事实可引用；不用F字符串名。正文只登记一次，下标合法仍须业务支持。

其他九类保留全部业务信息和实际readingItemRefs。正式量恰一valueSummary，保留完整输入、操作数、条件、默认、覆盖、阶段和观察出口；所有条件／绑定／属性／量等引用必须真实存在，不能用空操作数或不存在的编号占位。可选条件不写成必经前置，异步安排不证明完成。

原文、公式、下标、完整键或图无环都不等于语义验收通过。缺依据保留具体未知，不虚构定义和来源。宿主路径、行号、hash、源码位置ID及程序投影不填入响应。
```

## 10. 私有API、版本及验收顺序

薄实验继续现有私有接口：make_schema(saved_v1_schema,packet,prior_results=None)、parse_response(raw)、validate_result(packet,response,schema=None,prior_results=None)、assemble_pair(taskRef,leftSnapshot,rightSnapshot)、build_request(packet,schema,instructions,prior_inputs=None,prior_schemas=None)。snapshot仍恰packet/schema/response/validation四字段。复用同一正式Java presenter统计真实MB；私有近似不当实发。

版本：response-v5/profile-v5/source-first-v4/projection-v2；outcome/round-result/catalog/source-map/admission v5；input-v2、私有配置v7形状和公共v7／v11／v5保持。全部消费者按同一bundle迁移，旧原答按原版本读，不生产伪v4中间产物。

先Luna/xhigh写新直接测试、根见RED，再最小实现与GREEN。应覆盖：精确键、重复JSON、两来源不合并、缺源角色／边、反向方向、索引布尔／负／越界、事实只存一次、原文／use、同型显式引用、GENERAL、属性／未知端点、环、九类真实对象／关系引用、完整计算／覆盖／阶段、合法双prior、prior目录及父拥有者修订、raw保存重开。原v4用例不改成放宽版；变化的预期用独立v5测试记录。

完整响应不能稳定正确不预设是代码问题。只有可定位设计／程序缺陷才自主改；普通漏读／误读如无此证据，保留为模型能力或未隔离原因，不虚构“架构根因”无限重试。实际Schema、请求MB及全部来源冻结后才一次Luna/high E116门；通过才原计划E114、采购pair、财务统计，失败仍不扩样。R8不自动启动。
