# 待审：按阅读项拥有业务观察与来源关系

状态：**方向已获用户批准，继续详细设计及零模型薄实现；尚未实现、未生成Schema、未调用业务模型。** 旧v4严格按原合同保存和拒绝失败原答；当前精确字段、提示和消费者已归[response-v5详细合同](source-first-response-v5-design.md)，本页保留已批准方向与取舍。本页针对[v4两次真实结果](source-first-verification-20261017.md)暴露的输出组织问题提出有限下一步，方向已审阅批准；不把提案当作已证明有效。

## 1. 问题和目标

v4-a1有三个具体采购定义、两个正确指向这些定义的SOURCE观察，但入库关系使用了两个从未声明的候选编号；订单的两种来源又合成一条关系。10个未声明事实被反复引用，另有1个事实编号重复。通用说明减少了一些错误，仍未形成合法完整首轮。

目标是让模型在同一业务现场说明“当前是什么、选中的来源是什么、两者怎样联系”，并引用只登记一次的真实原文事实；程序生成机械编号和反查。具体实体含义、对象同异、方向、字段、条件和计算仍由模型判断，不能由程序按页面名补答案。

这是两项责任调整：**观察与来源关系归阅读项拥有；事实原文只登记一次，引用其实际数组位置，由程序生成事实／选择编号。** 不再继续重复发送整包、要求模型自行修补几十处编号。输入仍是完整源码，不新增源码分析、导航或第三轮。

## 2. 保留与替换

| 当前v4 | 提案 | 原因及界限 |
| --- | --- | --- |
| readingItemResults只是处置；观察另在businessCandidates | 把观察放入其readingItemResults，CURRENT/SOURCE/OTHER/UNKNOWN分别登记 | 输入键仍是分母；不按名称自动判断观察角色 |
| 候选ID和实体ID都由模型自造并反复引用 | 用阅读项、角色、数组位置定位观察；实体定义由拥有它的观察定位 | 程序生成编号，不创造定义或业务同义 |
| 来源关系在全局relations重复选两端 | 来源关系写在本处来源选择项内，用本项currentIndex/sourceIndex及方向定位 | 一个来源选择有自己的边；方向仍由模型明确判断 |
| sourceCandidateRef兼指图起点，SOURCE又指业务原单角色 | 全局关系改fromObservation/toObservation；局部来源边用CURRENT_TO_SOURCE或SOURCE_TO_CURRENT | 避免词义重叠；只改名字不能证明方向正确 |
| 全局facts和evidenceSelections另表声明；各类反复写自由F编号 | facts每项直接带完整原文支持；引用实际facts数组下标，程序生成编号 | 下标越界、缺事实仍失败；不根据错字补事实，也不把引文重复数百遍 |
| 量、条件、绑定、阶段及公式 | 保留其业务信息和原有严格检查；事实端点改由本地支持项定位 | 不用取消口径或默许空式取得通过 |

原v4响应仍失败，不经新投影追认为v5。新提案应直接由模型生成完整新响应，不能先把旧回答人工补好再称实验成功。

## 3. 模型实际提交什么

### 3.1 根字段

根字段共15项：taskRef、readingItemResults、ontology、facts、conditions、sourceBindings、valueStages、quantityComparisons、valueSummaries、orderingClaims、correspondences、amendments、unknowns、conflicts、scopeAssessment。readingItemResults仍按全部输入ID封闭必填；ontology仍为原九类，实体由观察内定义提供。未提及的业务字段继承v4，不暗删口径。

模型不再单独提交businessCandidates或evidenceSelections；候选信息由下面的观察拥有，事实及原文选择同处完整提交，程序建立既有消费者所需的类型化视图。不增加一个公共产物或分析步骤。

### 3.2 每个阅读项结果

| 字段 | 内容与约束 |
| --- | --- |
| disposition/reason/gaps | 保留v4含义；不能用GENERIC或排除冒充具体识别 |
| factIndices | 本项处置依据，指向3.4真实facts数组位置，不自造事实名称 |
| observations | 恰含CURRENT/SOURCE/OTHER/UNKNOWN四个数组；无此角色可空，不写反向表 |
| sourceLinks | 仅SOURCE_SELECTION项有此数组；其他输入项不接受此字段。每条有currentIndex/sourceIndex、orientation及完整业务关系字段，不再写候选两端或readingItemRefs回声 |

SOURCE_SELECTION若声称MODELED_SPECIFIC，必须有具体当前与来源观察以及相应关系；确实无法判断时保留未决，不能只满足数量。这是结构底线，是否认对业务仍单独验收。父项不能代替子项；同一组件的不同选择继续独立。

sourceLinks的业务字段沿用relation的name/meaning/nature/carrier/mechanism/conditionRefs/cardinality/optional/limitations及factIndices；orientation只允许CURRENT_TO_SOURCE/SOURCE_TO_CURRENT。currentIndex/sourceIndex只指本项相应角色数组中的实际位置，不能指向另一项或不存在的观察。其他业务关系留在ontology.relations，使用两个明确ObservationRef。

### 3.3 一个观察

保留v4的observedName、useRefs、typeConditions、availableIdentity、behavior、limitations、decision、reason、behaviorDifferences、decisionConditionRefs；原factRefs/decisionFactRefs改为factIndices/decisionFactIndices。角色及阅读项来自拥有路径，不让模型回声填写candidateRef/observationRole/readingItemRefs。

决定保留六分支及原语义：

- DEFINE_OBJECT内给完整业务定义，删除模型自填的definition.localId及用途回声；用途取观察，定义依据取明确的decisionFactIndices；其余含义、实例、职责、性质、类型、条件、限制保留。父类型明确引用ObservationRef或真实prior对象。
- REFERENCE_OBJECT显式引用已有定义的ObservationRef，或包对中真实prior对象；程序不按同名合并。
- AS_ATTRIBUTE显式引用真实属性定义；不是实体端点。
- MERGE_CANDIDATE显式引用同角色重复观察的ObservationRef；自指、环和越界拒绝。
- EXCLUDE/UNRESOLVED写具体依据、缺口和影响，不生成假对象。

ObservationRef恰为`readingItemRef/role/index`；readingItemRef只能是当前真实输入键，role为四角色枚举，index为实际非负数组位置。示例地址I28/SOURCE/0是定位方式，不能暗含“第一个一定是什么业务”。引用不存在、错角色、错类别或断链继续拒绝。先前结果仍按taskRef/category/localId及冻结目录定位，不混用本轮输入键。

同一业务对象可在I9/CURRENT/0被定义，在I26/SOURCE/0显式引用它；程序沿这个明确引用复用同一定义。没有显式同型就保持分开候选；稳定业务ID仍由现有汇总阶段在合法对应后分配。

### 3.4 facts一次登记，引用真实数组位置

facts是数组，每项恰含useRef、quote、context、observation、limitations。useRef必须是当前真实用途，quote为连续原文，context为空或必要的连续消歧原文，observation说明由此支持的事实。材料和正文由真实use→material→body关系得到，静态作用域取该真实use，不再次要求模型选择materialRef或自造事实编号。facts数组不排序、不插入隐藏项，原始位置冻结保存。

每个事实的当前地址为taskRef＋category=facts＋index（0起算）；模型在本任务用整数index引用，程序登记内部编号。缺失事实、越界、错类型、不连续或用途不符均失败；合法下标仍可能指错业务事实，必须继续断言支持性检查。程序不根据文字或名称猜漏掉的事实。

| v4字段 | 提案字段 | 类型／规则 |
| --- | --- | --- |
| factRefs | factIndices | 整数数组，引用当前真实facts位置 |
| decisionFactRefs | decisionFactIndices | 同上；实际建模决定的依据，不能空造 |
| cardinality.basisRefs | cardinality.basisFactIndices | 同上；基数的真实依据 |
| observationExitFactRefs | observationExitFactIndices | 同上；观察出口的真实原文事实 |
| orderingClaims.fromFactRef/toFactRef | fromFactIndex/toFactIndex | 实际单个事实位置；同点自序、假顺序及跨范围继续拒绝 |
| definition.factRefs | 使用拥有观察的decisionFactIndices | 同一建模决定完整拥有定义；不再重复提交另一套同指向 |

旧合同其他事实字段必须逐个核对后归入同一映射表，不留字符串F编号混用。跨轮事实仍指真实prior目录的typed引用，不把左侧facts[0]当成右侧facts[0]。先前raw数组与当前数组分开；合并、修订只在版本化视图执行，不重排原答使旧下标改变。

### 3.5 先试算，拒绝盲目展开原句

已在保存的v4-a1上做零模型字节诊断，两份均不构成合法v5响应，也未补造10个缺失事实或选择1个重复ID应指哪份事实：

| 表示试算 | 同一compact UTF-8序列化 | 与原结构104018 B相比 |
| --- | ---: | ---: |
| 每次引用都内嵌完整事实及原句 | 193390 B | +89372 B；254次实际可展开引用造成重复，不作为实施首选 |
| 原句仅在facts内登记一次，引用位置 | 100701 B | −3317 B；只反映事实层局部表示，不是完整v5大小 |

原模型回答实际为104032 B，和上述统一序列化基数不同，不能混用。两试算都保留缺失／歧义诊断标记，不是“修好原答”；新观察／关系形状、Schema和真实模型输入尚未计量。试算只支持避免重复原句，不能证明整数引用或新任务能改善识别。

## 4. 程序和模型各负责什么

程序只按真实JSON拥有路径生成观察、实体、关系及支持项的局部身份；校验显式引用链，建立当前十类视图和来源映射。它不从两个同现对象自动连边，不修方向，不猜来源字段，也不补缺失公式。其他九类中的对象引用改为ObservationRef，由程序沿模型的DEFINE/REFERENCE决定解析到实际实体定义。

模型负责所有业务判断及完整定义。无源码支持就留未知；一个统计阅读项可以只形成指标，不强制生成实体。通用父类仍可存在，不能代替已有证据的具体业务。

## 5. 用采购线索说明，发送提示仍须通用

以下只是人工目标示例，不进入模型请求：

1. 请购页的CURRENT观察内定义请购单；订单页CURRENT内定义采购订单；入库页CURRENT内定义采购入库单。
2. 订单选择请购这一项：CURRENT引用订单定义、SOURCE引用请购定义，本项sourceLinks明确CURRENT_TO_SOURCE和linkApply。
3. 入库选择订单这一项：CURRENT引用入库定义、SOURCE引用订单定义，本项sourceLinks明确CURRENT_TO_SOURCE和linkNumber。
4. 同订单页另一来源选择放在另一输入项，不能用一条“销售订单或请购单”的泛化边替代两项。

程序只装配模型实际给出的定义、引用、方向和字段；这些任何一项缺失仍失败。差额／比例、完整数量口径和默认状态保持原验收，不因关系更容易装配就算通过。

## 6. 版本、消费者与最小验证顺序

若本提案获准，使用独立response-v5/profile-v5、source-first-v4提示和projection-v2；outcome/round-result/catalog/source-map/admission同步v5。输入input-v2、固定339/944清单、两轮、公共Agent五方法／八步骤、公共请求／输出和用户配置保持既定版本。私有执行配置v7形状保持、bundle值改变。先核对版本未被占用，不静默改v4字段或重绑旧队列。

consumer覆盖SchemaFactory、Response、Validator、ReferenceIndex、ReportProjection、FirstRoundInputs、PriorReferenceCatalog、Consolidator、Codec、Store、Admission、Renderer、Publisher及CLI装配；保存原答与程序视图分开。prior目录注册真实拥有路径；嵌套记录只有一个修订拥有者，实质依赖按typed目标显式重定向或隔离，不静默替换旧对象。

先在现有模块输出上做私有合同适配，不迁生产：Luna写直接失败测试→最小实现→定向通过→同一份完整E116真实方向门。应覆盖来源漏角色、漏边／越界／方向、同型显式引用、自环、连续引文、坏use、事实缺失／越界／指错、非实体统计、完整双首轮及保存重开。数量／条件／阶段旧回归继续保留。

此提案没有承诺完整响应大小和调用成功率。源码／材料输入不变，Schema须重新测；两种事实表示已做上述局部字节试算；下一步仍须检查观察／关系形状及完整Schema，不能把局部3317 B收益称完整上下文收益。任何私有转换试算都不能当新模型原答或语义通过。

当前只有获准方向和字节诊断，不编写生产实现、不启用未经验证的新合同；后续按已授权工程修正范围完成合同、薄实现及必要门禁复测。完整Schema逐字段迁移及全部读写消费映射要在批准方向后冻结，本文不是已经实现的字段合同。评审应先确定是否接受这两项责任调整；只有通过最小工程门后，另明确一次新E116方向验证范围。未通过仍不扩样、不无限堆提示、不自动启动全量。当前R0—R7未完成项和25项backlog保持开放。
