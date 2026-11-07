# 以原文为主的本体识别输入合同

状态：**input-v2已私有实现并保真核对，尚未迁入生产。** 当前完整源码／用途集合保持；原技术诊断残留已按[有限修正设计](source-first-index-projection-correction.md)完成私有投影验证（7项、339输入保真与实际容量），正式迁移仍待R6；不将完整候选目录或退役空范围导航告警误称必要连接。目标响应和完整提示由[response-v5详细合同](source-first-response-v5-design.md)拥有。v4两次真实E116均失败、原答按原版本保留；v5私有合同有限验证通过，真实识别门未通过，修正视图E116仍输出不完整，未通过方向门。正式Projector仍是现行v1接口；模型输入的选材、预补齐、readingItems、行式表示和来源不因v5输出职责变化而重做。新增源码另记recoveryAdditions，不能抵消旧源码丢失。输出target为ontology-response-v5／profile-v5，prompt子目录source-first-v4；不重跑JDT／客户构建，不预填业务答案，见[当前验证](source-first-verification-20261017.md)。

首要不变量是完整链条：**索引选定源码 → 调用模型前按实际依赖补齐完整原文 → 第一轮完整单包 → 依既有规则筛选第二轮包对，并带两侧完整源码和两份完整首轮结果**。账目分为“原冻结实发材料的保真”和“调用前新增恢复材料”：旧原文/实际用途始终原样保留；新增项逐个列 `recoveryAdditions`（确切来源、依赖理由、新增字节、原缺口变化），形成新的输入变体。无新增时才可报告旧原文/用途集合相等；有新增时报告旧集合被完整包含及新增清单，绝不称同源码单变量实验。压缩发生在模型输入表示，不以隐藏机器表为由丢条件、用途、XML依赖、候选状态或源码。最终 prompt、材料、Schema、前轮结果/目录逐项量测后才报告整包 MB；不以源码文件大小或 base64 封套代替真实模型可见输入。

## 要解决的问题与实际输入

同一源码既以完整正文出现，又被机器展开成材料、声明、调用、位置、用途和逐变量任务。E116 保存的请求含 **1,319,727 B** 模型可见 prompt＋Schema，其中输入材料 JSON 为 **1,258,310 B**，全部唯一正文的 `exactText` 只有 **201,518 B**。E116 的 339 份材料已共用 303 份正文；再宣称“完整正文去重”可节省一次是重复计数。主要开销是 1,340 条 `sourceLocations`（403,454 B）、1,166 条 `uses`（189,695 B）、526 条 `valueReadingTasks`（120,918 B）和 783 条 `calls`（115,240 B）。位置既含引用锚点，也含词法取值候选；把前者全变成“每位置必答”扩大了模型任务。[实测分解](context-pruning-analysis-20261016.md)和[保真核对](experiment-fidelity-audit-20261016.md)给出边界。

程序需要完整索引来选材、回指、校验及排障；模型需要阅读**完整相关原文、少量跨单元连接、准确用途、短出处和具体未知**。`StringUtil.getArrSum`（E116 `R131/M131/B108`）的原文仅 230 B，却伴随 1 条材料、1 条声明、1 条用途、7 条位置、2 条取值任务，共 3,260 B 的紧凑 JSON 记录；遍历下标 `i` 并非因此自动成为独立业务量。原文中的循环和 `BigDecimal` 求和仍全部可见。[有限核对](verification-20261016/context-pruning-source-example.json)。

输入来自已冻结的 `OntologyEvidenceCorpus`、选定的单入口/包对任务、已保存前端/JDT/持久化资料及已有 `sourceMap`。内部投影保留完整 `originalEntries`、`materialOrigins`、`recoveredOrigins`、位置、调用、声明、页面观察、候选和诊断；新的模型视图只是它的有界投影。最终请求由既有 `OntologyRequestFactory` 装配 prompt、证据 JSON 和 Schema；私有 `sourceMap` 进入指纹与保存链，**不进入模型输入**。模型响应的实际消费者仍是合同解析、引用/原文校验、语义验收及保存/重开，不是这份文档里的示意字段。[现行投影](../../../src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyReadingProjector.java)、[请求装配](../../../src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyRequestFactory.java)。

### 两套保真账目

**基准账**直接解码现行已冻结 `preparedSnapshot.request.untrustedInputBase64`，而非只看 Hydrator 前的原始 entry 或选材计划。用旧 `sourceMap` 的原始 source-unit 身份及旧可见正文，固定每份材料的精确文本、语言、原始用途、条件、参数顺序、候选/解析状态和缺口。目标视图可重新编号，但必须逐项可回指；同文不同用途不合并。旧材料减少即失败，哪怕后来增加更多相关正文。旧机器 owner/call/位置表可不作为模型字段复制，其承载的**独立实际用途**不得丢失。

**补齐账**只记在基准之外、且可从同一已保存来源按明确依赖证明有必要的新材料。私有请求核对回执列 `recoveryAdditions[]`，每项至少给新 `materialRef`、确切原件身份/路径/范围或保存来源引用、触发它的旧材料/调用/statement 依赖、选择理由、原文 UTF-8 字节及最终请求增量字节、原 `technicalGap` 的前后状态。新增正文作为正常 `bodies/sourceUnits/uses` 供模型阅读，但 `recoveryAdditions` 的路径/摘要不入模型。不能把候选 callee 默认全部加进来，也不能以新增弥补基准缺失。若无新增，报告基准正文/独立用途精确相等；若有新增，报告“基准完整包含＋新增项”并给**单独的新输入变体、大小和语义验收**，不得称为只改表示的同源码单变量对照。原缺口若仍未闭合，状态不得自动升级。

## 第一版模型视图

以下是**目标字段名及职责**；实施时须一次确定版本，并同步 prompt、Schema、解析、校验、保存/重开，旧结果继续按旧合同读取。所有短 ID 只在本次冻结请求内有效；后台保存可逆映射，模型不得生成路径、行号、哈希或伪造程序确认状态。

| 字段 | 模型可见的最小内容 | 后台保留、不整表发送 |
| --- | --- | --- |
| `task` | `taskRef/taskKind/entryRefs`；包对另有 `taskSides`。具体入口的路由、页面/请求用途可作为短上下文。 | 原始 entryId、sourceKey、任务计算中间表、运行身份。 |
| `bodies` | `bodyRef/language/exactText`；按语言和原文**精确**去重，文本、换行、注解和条件原样保留。 | 完整源路径、偏移、行号、hash；不得以语义摘要替代正文。 |
| `sourceUnits` | 每个已选材料一行：`materialRef/entryRef/kind/logicalIdentity/bodyRef/availability/candidateState?`。`bodyRef` 只在 `MISSING` 时为 null；`availability` 仅为 `FULL_TEXT/DECLARATION_ONLY/MISSING`。`logicalIdentity` 是源码可核对的短类/方法、前端页面/函数/模板事件、Mapper namespace/statement 身份；同文不同类或用途仍是不同单元。 | JDT 方法键、AST、声明树、sourceUnitId、原始路径/范围、全部位置/调用目录；不另设与 availability 重复的 `bodyPresent`。 |
| `uses` | **独立实际用途**一行，固定 `useRef/entryRef/materialRef/role/purpose/executionContext`；`materialRef` 恰指一份 `sourceUnit`。`executionContext` 是该方法、回调或页面用途的静态作用域身份，不能跨几个不同方法/回调合并；同一正文在不同页面、类型、入口或条件下分别保留 use。 | 现行每材料 `MATERIAL_OWNER` 镜像、每次工具调用的 `JAVA_CALL` use、重复的声明/位置属性；E116 的 1,166 条不原样搬入。 |
| `readingItems` | 按已保存页面/请求/上下文/选择器调用及选定后端操作身份预先登记的**阅读用途**；每项固定字段和构造规则见下文。模型对每项给出建模去向，但程序不预填业务实体名或结论。 | 原始 pageContext/request/observation/selector-call ID 与短 ref 的可逆映射；不把每个 Java 方法、调用、位置或变量变成一项。 |
| `contextLinks` | 每条连接固定 `linkRef/linkKind/fromUseRef/toUseRef/candidateUseRefs/argumentBindings/conditionExpression/resolution/supportMaterialRefs/targetHint`；各字段约束见下文。用于页面事件和参数→请求 URL/负载→Controller→Service/Mapper→XML，及业务量的上游、条件覆盖、观察出口；不列全部 783 条调用。 | 完整 call/site/postings、候选集合及排序、解析诊断。不能把 `UNRESOLVED_REQUEST` 或候选端点升为已执行链。 |
| `technicalGaps` | 唯一输入缺口表：`code/subjectRefs/shortDetail`，涵盖来源缺失、未唯一解析、XML 闭包缺口、未确认连接或静态作用域，并指出受影响的单元/连接；连接本身另保留 `resolution/candidateUseRefs`。 | 长诊断、原异常、私有路径、未进入包的技术日志；模型输出的业务 `unknowns` 是另一合同，不复制这张输入表。 |
| `firstRoundResults`、`priorReferenceCatalog` | **仅包对**：左右两份完整且合同有效的首轮响应对象，附验证状态；跨轮任务/类别/局部 ID 的类型化目录和旧材料→本轮材料映射完整保留。 | 原答 raw 与保存身份仍私有保存；目录不能代替两份完整首轮，不能用摘要或结果片段省容量。 |

`technicalGaps.shortDetail`中的同形调用缺口可复用既有`LOSSLESS_GROUPED_ROWS`表示：`common`保存组内相同字段，`columns`与`rows`保存其余值，行首序号保留原数组顺序；缺字段、null、重复、候选和状态不变。它只压缩说明表示，不增加逐调用作答义务；完整诊断仍由程序私有索引保存。不能直接导入带历史产物写入副作用的试算脚本，应薄复用其已验证纯函数。

`contextLinks` 的 `fromUseRef` 必须指本包一条 use；`toUseRef` 指已给 use 或为 null，不能创造“外部 use”。`candidateUseRefs` 是已给 use 的短 ID 数组，未选候选为空数组。`argumentBindings` 是按原顺序列出的 `{fromExpression,toExpression}` 数组，不臆造形参/实参；`conditionExpression` 是已给源码中的连续条件表达式或 null。`resolution` 原样反映已保存的定位/候选/未解析状态；`supportMaterialRefs` **仅指已给 `sourceUnits`**，支持文字必须能在其 `bodies.exactText` 中找到。`targetHint` 仅在目标未能成为已给 use 时，以代码中的方法、路由或 statement 身份作短提示，否则为 null；缺选中目标时 `toUseRef=null`、保留候选/提示并列 `technicalGaps`，不据提示证明边成立。这些字段都是固定类型，不再引入 `conditionOrArgumentBinding` 一类联合字段或新的 selector DSL。

`FULL_TEXT` 指当前选定源码单元的完整正文已经提供，`DECLARATION_ONLY` 指只有声明原句、不能假称读过实现，二者都须有 `bodyRef`；`MISSING` 则 `bodyRef=null` 且在 `technicalGaps` 解释来源缺失。`supportMaterialRefs` 不得用 `MISSING` 单元证明连接；只有声明的单元也不能证明方法体运行细节。`candidateState` 仅在原恢复材料本身是候选时出现，不再另设与 `resolution` 平行的连接候选状态表。

`sourceUnits` 的逻辑身份负责帮助模型分辨“同名但不同类/页面/作用域”；它不等于用户业务对象身份。`purpose`、`logicalIdentity`、`contextLinks` 只能来自已保存原文/技术观察中的名称、事件、路由、表达式和状态，不预填“采购对象”“最终欠款”等业务解释标签。`uses` 不复刻每一处机器观察：只有独立用途、影响不同业务含义的页面/条件、跨上下文连接两端、以及阶段/绑定需要的可引用执行作用域才进入模型视图。保留 `useRef + executionContext` 让响应中的 `sourceBindings/valueStages/conditions` 可以准确归属；模型不再填写 `sourceBinding.declarationRef`，程序可在后台把事实和引文与**已知**声明绑定，未知保持未知。模型事实应经 `facts → evidenceSelections` 引用 `materialRef + 连续原句 + 消歧上下文`；旧 `valueStages.effectLocationRefs`、`measures.observationExitRefs` 等依赖位置目录的字段，要按统一迁移表改为有出处的 fact/evidence 关联，保留作用域和观察出口的检查，不得仅删目录。新输入不要求完整 `declarationRefs` 或全部 `locationRefs`，也不要求每个位置/变量单独答题。这个响应字段迁移须与[响应合同](source-first-response-contract.md)及整改计划 R0 的统一迁移表同时落地，不能只删输入表而留下旧 Validator 的全位置门槛。

### `readingItems` 的精确合同与来源

`readingItems` 是在模型调用前由已保存证据**确定性登记的阅读问题**，不是程序识别出的业务实体、旧 A 导航的候选答案，也不是响应自报候选清单。每个 `readingItemRef` 在当前请求唯一；私有映射保存它对应的原始入口、`pageContexts.contextId/instanceKey`、`requestUses/candidateRequestUses.request.requestId`、观察/选择器调用 ID 或选定的后端方法身份。稳定排序按 `entryRef → kind → 原始保存身份`，短 ref 的具体编号不携带业务含义。字段全部显式出现，空数组、null 和未记录的条件严格区分。

| 字段 | 类型与精确约束 | 来源和用途 |
| --- | --- | --- |
| `readingItemRef` | 非空、请求内唯一短字符串 | 从保存身份确定性分配，模型原样回指。 |
| `entryRef` | 必须属于 `task.entryRefs` 的短字符串 | 项目所属入口；包对即使同一源码也不得跨左右合并。 |
| `kind` | `PAGE_OPERATION` / `SOURCE_SELECTION` / `REQUEST_BRANCH` / `BACKEND_OPERATION` | 仅表示保存证据中的阅读边界，不规定必须产出某类本体。 |
| `label` | 非空的源码/索引原名短字符串 | 如保存的页面原名/标题、路径＋实例键、事件/选择器调用、request ID/路由或方法签名；只作定位。源码直接写出的业务名称原样保留；不得把程序推断的“该项应定义为某业务实体”等结论填入label。 |
| `parentReadingItemRef` | 同入口已有项的短 ref 或 null；禁止环 | 选择器/请求支路挂在**同一已保存页面身份**下；仅有已确认的请求→处理器连接且唯一时，后端项才可挂在该请求下。候选或多父连接保持 null，关系由 `contextLinkRefs` 与 gap 表达。 |
| `useRefs` | 去重、稳定排序的本入口 `uses.useRef[]`；`READY` 时非空，缺必需原文的阻断项可为空 | 此项实际可读的页面函数/回调/请求/后端实现用途；共享代码在不同页面使用须保留不同 use 和静态作用域，当前记录与来源记录不得合并成一个角色。 |
| `contextLinkRefs` | 去重、稳定排序的本请求 `contextLinks.linkRef[]`，可为空 | 只列此项判断所需的保存连接，包括选择器两端、字段/参数传递与请求候选状态；引用的连接不得靠 `label` 伪造。 |
| `recordedConditions` | 数组；每项恰为 `{expression: string, branch: string, useRef: string|null}`，按保存顺序排列；可为空 | `expression/branch` 逐字取已保存的 `requestConditions`、观察或调用分支，`useRef` 是承载该表达式的**实际已给用途**；原件尚不能唯一对应已给 use 时为 null，并列具体 gap。不得从 request ID 后缀、`if` 名称或业务预期合成条件或 TRUE/FALSE 含义。 |
| `preparationStatus` | `READY` / `MISSING_REQUIRED_SOURCE` | 调用前静态原文预检结果；任一项为后者即阻断整个单包或包对派发。 |
| `missingReasons` | 数组；每项恰为 `{code, sourceIdentity}` 两个非空字符串；`READY` 时必须为 `[]` | `code` 限 `PAGE_BODY_ABSENT`、`SELECTION_BODY_ABSENT`、`REQUEST_BODY_ABSENT`、`BACKEND_BODY_ABSENT`、`REQUIRED_BINDING_SOURCE_ABSENT`、`SOURCE_IDENTITY_MISMATCH`；`sourceIdentity` 是保存的页面/请求/单元/方法原身份。阻断时同时给 `technicalGaps` 可定位的缺口，不用空正文假装已读。 |

一个项可以映射零个、一个或多个最后被模型认定的候选；页面名、方法名和 `kind` 均不自动成为 `objectTypes`。具体本体职责由同次模型依据完整原文和来源边判断，再由[响应合同](source-first-response-contract.md)按**每个输入项恰一结果**验收。`recordedConditions` 只是保存的表达式/分支/出处，不能把 `FALSE` 直接翻译为“创建”或把未确认的 request link 当运行事实。预检把两种失败分开：本地静态判别所需的页面/选择器/请求/后端源码缺失为 `MISSING_REQUIRED_SOURCE`；原文已在包内但跨层关联仍是 `CANDIDATE`、`UNRESOLVED_REQUEST` 或多解时，可为 `READY`，原状态留在连接和 `technicalGaps`，模型不得据此确认实际调用链。

### 作用域与连接的最小表达

`executionContext` 是**冻结请求内稳定的静态作用域短身份**，由选中单元、入口和已证实的具体用途确定；一个代码单元被两个页面使用可有两个 use/context，但不同方法、回调、页面表单或对象状态不得共用一个 context。仅知道同名方法或字段时不得合并，绑定未唯一时在连接的 `resolution` 和 `technicalGaps` 留下不确定性。源码内 `if/else`、循环、赋值顺序、覆盖、默认和结果出口仍由完整正文表达；`contextLinks` 只指出跨材料不能从单段代码直接看出的参数/字段对应及解析状态，不预写“最终金额”“已完成量”或业务规则。`executionContext` 防止 local、form 和持久化对象的同名值被连成一个；它不暗示运行时顺序或同一次执行。顺序断言仍须由模型提供有依据的条件及同一执行上下文，再由程序核对。

### 最小完整单包输入形状

下面是**隔离的单单元合同示意，不是保存过的新请求，也不是完整 E116 阅读项清单**。`exactText` 逐字取自冻结 E116 的 `R131/B108`，共 230 个 UTF-8 字节；短 `taskRef` 省去原任务长 hash。这里将已选的 `getArrSum` 用途作为唯一后端阅读边界示范字段形状；完整 E116 不会因此为每个工具方法另建任务。该单元没有需要展示的跨单元边或输入缺口；真实 E116 的页面到 Mapper 连接见下节，不应从这段求和函数虚构一条边。

```json
{
  "schemaVersion": "ontology-source-first-input-v2",
  "task": {"taskRef": "T1", "taskKind": "SINGLE_ENTRY", "entryRefs": ["E1"]},
  "bodies": [
    {"bodyRef": "B108", "language": "JAVA", "exactText": "public static BigDecimal getArrSum(String[] strings) {\n        BigDecimal sum = BigDecimal.ZERO;\n        for(int i=0;i<strings.length;i++){\n            sum = sum.add(new BigDecimal(strings[i]));\n        }\n        return sum;\n    }"}
  ],
  "sourceUnits": [
    {"materialRef": "R131", "entryRef": "E1", "kind": "JAVA_METHOD", "logicalIdentity": "StringUtil.getArrSum(String[])", "bodyRef": "B108", "availability": "FULL_TEXT"}
  ],
  "uses": [
    {"useRef": "U131", "entryRef": "E1", "materialRef": "R131", "role": "JAVA_METHOD", "purpose": "JAVA_METHOD", "executionContext": "X131"}
  ],
  "readingItems": [
    {"readingItemRef": "I1", "entryRef": "E1", "kind": "BACKEND_OPERATION", "label": "StringUtil.getArrSum(String[])", "parentReadingItemRef": null, "useRefs": ["U131"], "contextLinkRefs": [], "recordedConditions": [], "preparationStatus": "READY", "missingReasons": []}
  ],
  "contextLinks": [],
  "technicalGaps": []
}
```

非空连接也必须完整填写上表十个固定字段，不能用省略字段表示“无条件/无候选”：无条件写 `conditionExpression:null`，无候选写 `candidateUseRefs:[]`，无目标写 `toUseRef:null` 并给 `technicalGaps`。程序验证示例中的 `B108→R131→U131→I1`、`E1` 与 `X131` 可闭合；单包不含 `firstRoundResults/priorReferenceCatalog`。`I1` 要求对**这一已选用途**给去向，不要求把工具函数硬写成实体；有依据时可答 `GENERIC_SUPPORTED`，仅机械实现而无独立业务定义时可答 `EXCLUDED`，证据不足时为 `UNRESOLVED`，并分别给出处/理由。这个示意不把 `getArrSum` 预判为业务量，也不建立“每方法一项”的通用规则。

## 选材、补齐与投影算法

1. **冻结任务与旧实发基准。** 从同一已选 `OntologyTaskManifest` 和 `OntologyEvidenceCorpus` 读取单入口或已选包对，不重新计划入口、不调整包对门槛；以当前 Hydrator 之后的已冻结实发请求及私有来源映射列出旧材料/独立用途，不退回只看 Hydrator 前的 entry。比较按原始 source-unit 身份与精确原文，不只按可能重排的短 `materialRef`；旧正文、用途、条件、参数顺序、解析状态与缺口不得减少。入口的候选业务类型不能在这里确定。
2. **只沿既有依据补全必要原文，另立新增账。** 复用 `OntologyEvidenceHydrator` 对已保存 Java 声明/实际调用的有限恢复，保留 `recoveryAssociation=CANDIDATE`、重载歧义和无法定位的具体 gap；不可把所有可达 callee 全传，也不可把所有 supporting source 全丢。前端复用已保存 source units、事件/参数绑定与 request uses；仅选已有证据指向的页面函数/回调与共享请求单元，保留候选状态。XML 从已选 statement root 依现有 `include/resultMap/extends/parameterMap` 闭包取完整相关片段与动态分支；无法唯一闭合则报告 gap，不把静态 SQL 摘要冒充实现。每份超出旧实发材料的新增项进入私有 `recoveryAdditions`，形成新变体，旧基准保真单独检查。[恢复器](../../../src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyEvidenceHydrator.java)、[XML 闭包](../../../src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyXmlClosure.java)。
3. **从保存身份登记阅读项，再校验必需原文。** 扫描本任务原件中的 `pageContexts`、`requestUses` 与 `candidateRequestUses`，以 `entryId + pagePath + instanceKey/contextId` 建每个实际页面操作的 `PAGE_OPERATION`；即使候选请求的 `pageContexts=[]`，也须由其保存的 `request.pagePath/instanceKey/requestId` 登记页面，不能只遍历 `pageContexts`。在该页面下，已保存观察/选择器调用 ID 指向的来源选择各建 `SOURCE_SELECTION`，同一调用及静态作用域才可合一；每个已保存 request ID/分支身份建 `REQUEST_BRANCH`，保存 `requestConditions` 及承载表达式的实际 use。选定入口 handler 或当前任务明确选作阅读边界的后端操作建 `BACKEND_OPERATION`，**不遍历所有可达方法**。各项的 `useRefs/contextLinkRefs` 仅从确已选材料及保存连接映射；同一共享提交函数在不同页面的 use 分开，当前/来源选择的独立用途分开。父子只依同一保存页面身份或唯一已确认边建立；候选边不造父子。原始 ID→`readingItemRef` 的映射随私有 `sourceMap` 保存。项是否可建具体本体留给模型，同步保留无具体对象的排除路径。
4. **正文一次、独立用途分别。** `bodyRef` 只按 `language + exactText` 共享；材料身份和用途不因同文、同方法名、同 Mapper 或共表而合并。旧记录可合为一个可见 use 的**保守等价键**为 `(existing entryId, sourceUnit identity, page/request/statement identity when given, exact type and condition and ordered arguments, static scope, resolution/candidate state)`；空值与缺字段不同，任一维度缺证据便不猜等价，分别保留独立 use/连接或列具体 gap。程序自己的 `JAVA_CALL` 技术镜像可由 caller 完整原文与必要 `contextLink` 承载，不给每次工具调用新造一个 use；但不同物理调用现场若有独立参数、条件、状态或用途，必须分别可见。`sourceUnits` 引用正文，`uses` 只保留这些独立用途；私有索引仍可按旧 ref 回查。
5. **只投影必要连接和具体缺口。** 从内部 call、前端 observation/request 与持久化 binding 选连接，核对两端均在已选 `sourceUnits`；目标不在已选材料时 `toUseRef=null`，仅留原始代码身份提示和具体 gap，不伪造外部 use。记录实参→形参、请求字段、路由方法、Mapper 方法/statement、XML 依赖、guard 和解析状态。一个模型看不到的关键绑定不能用“已选原文”概括：缺关联时如实标 `UNRESOLVED`，给原文起点及已有候选端，并列入模型可见 `technicalGaps`；不凭路由名字、变量名或类名补业务结论。量值所需条件、默认、舍入、null、单位、过滤、后续覆盖和 local/form/对象阶段必须能从正文及必要跨单元连接重建。
6. **引用、闭包和轻量私有审计。** 每个可见 `materialRef/useRef/bodyRef/linkRef/readingItemRef` 可回指保存来源；每个 `contextLink` 非空端点及支持原文可定位；`technicalGaps` 记录补正文失败、未定关系及影响。原文引句在所指材料内连续且歧义可消解；程序私有定位源范围。旧完整 call/declaration/sourceLocation/valueReadingTask/use 索引原件照旧保存。`sourceMap.omissionReceipt` 只按**记录类别**记原总数、既有保存索引引用/摘要、可见新 ref 的确定映射规则和有限例外清单；不对每个位置建立新状态行、第二套目录或恢复框架。仅当旧记录承载的独立用途、条件、参数或候选状态不能按等价键/映射规则完整落到可见材料时，例外才逐项给旧 ref、受影响新 ref 或 gap；无法解决的实际信息必须升入 `uses/contextLinks/technicalGaps` 或阻断。此处只证明输入保真，不把合法引用或程序索引说成业务断言正确。

投影前对每个项逐一核实判别它所需的**已保存静态源码**：页面表单类型/负载、选择器参数与回调、请求 URL/guard/共享提交、后端 handler 或被选操作，以及实际依赖的绑定单元。缺正文或来源身份不符时，先只从**同一冻结前端源码快照**按已保存 `pagePath/instanceKey/requestId/sourceSha256` 和 source-unit 范围定向取回必要页面函数/回调及其已登记共享请求单元；旧实发材料一字不动，每个新增单元列私有 `recoveryAdditions` 和旧缺口变化。已有准确函数范围时恢复完整函数；若只能准确定位到该冻结页面，可将完整页面作为有界恢复单元，记录实际新增正文及请求大小，不伪称只补了几行。仍无法取得所需正文或核对来源身份时，该项标 `MISSING_REQUIRED_SOURCE`、列具体 `missingReasons/technicalGaps`，在派发前阻断，不以同名页面/路由或静态摘要替代原文。这只是现有保存索引与固定源码的薄适配；不新增 Vue 解析器、JS 解释器、业务分类器，也不重跑完整 JDT/前端采集。**现有保存索引并未普遍导出所有业务分支**：`readingItems` 覆盖可登记的已保存页面、请求、观察和选择器调用，不宣称发现了源码中所有语义分支；正文内未被索引单列的分支仍须由模型阅读，验收继续检查漏报。

上述算法是现有投影、恢复和闭包结果的薄适配；不新增 Java/Vue/SQL 解析器、通用切片器、代码执行或“业务相关性”自动判定。当前 JDT 保存合同能给方法身份、原文、范围和部分绑定，但没有普遍导出的字段读写/完整语句形状，不能凭 `get*` 名称认证纯 getter；若以后有具名窄缺口，只在既有 JDT helper 增最少导出或复用成熟模式工具。[工具与缺口核查](research/jdt-pruning-20261016.md)、[现成工具选择](research/existing-pruning-tools-20261016.md)。

### 无正文Mapper声明的依赖恢复

完整Java方法不代表其持久化依赖已齐全。恢复器对无正文方法只允许以下窄例外：已有Java声明为`METHOD`，唯一所属类型为`INTERFACE`，且冻结持久化索引中存在同`methodKey`的`JAVA_BINDING`。先由现有调用位置／词法导航选中，不能仅因全索引存在绑定就全部导入。声明保持`bodyPresent=false`、恢复关联保持`CANDIDATE`，不递归扫描不存在的方法体。

随后复用已有绑定取出全部候选statementRef，并由现有XML闭包提供每个语句根、动态分支及依赖。内部可保留多个XML资源供跨命名空间查找；模型只读选中根及闭包，不能把内部资源个数当作发送全文数。无绑定的抽象接口不扩展，不伪造方法体，不把候选关联升级成运行时已证实。

调用前按实际选中的绑定逐项核对：已给出对应声明、语句根与可解析依赖；已知必需语句缺失／歧义时记`MISSING_REQUIRED_SOURCE`并阻断Provider，而不是仅检查旧材料没有丢失。无法证明的运行时目标仍为技术缺口，不能因此推断业务关系成立。私有准备记录保留绑定→语句→源码的对应与新增字节，模型不用逐条作答。正例必须使用真实`int method(...);`及`hasBody=false`，并有无绑定反例；带正文的default方法不能代替此验收。

### 可逆行表传输变体（待真实复测）

用户已授权一次减量变体完整E116复测。现有input-v2逻辑合同及短ID不变，`sourceUnits`、`uses`、`contextLinks`在Provider输入中可采用既有可逆行表；旧数组分支仍有效。其他字段（尤其完整正文、readingItems、条件和缺口）、实际三段提示和输出Schema不变。新增SQL依赖先补齐，再压缩，不能发送已知缺原文的旧0.602488 MB候选。

每张表精确形状：`{format:"LOSSLESS_GROUPED_ROWS", rowPrefixColumns:["ordinal"], groups:[{common:{共有字段}, columns:[其余字段名], rows:[[原全局行序号,逐列取值]]}]}`。复用现有分组编码，增加行序号的自描述元数据；不推断业务、不改原文字符串、不合并用途。解码恢复原行顺序、字段是否存在、null、重复行及原值。拒绝非整数／重复／断号的序号、列名重复或与common重叠、行长度不符、未知格式／字段；不猜测修复。

实际发送和保存的是冻结wire输入；解析／校验／引用索引从这份wire解码，必须与私有逻辑快照逐项相等，不能从另一份未校对数组取得允许范围。真实输入的digest与请求指纹包含传输表示，旧请求不被改写或冒充精确复用。Schema仍由同一逻辑输入生成，引用成员、原文和具体业务验收均不放宽。包对仍保留两份完整真实首轮，当前仅复测单包，未新增导航／补读／修复或第三轮。

## E116 的真实连接示例（只解释此包，不写成框架规则）

以下业务词是**阅读保存原文后的事后说明**，只解释 E116 的已知差异与待验收行为；这些事后推断不预填为 `readingItems.label`、程序分类规则或模型输入答案；源码中实际存在的页面标题、文件名、类型值仍原样保留作证据。

冻结 E116 的 `entryRef=E1` 已选原文中，`R283/B257` 是 `PurchaseInModal.vue` 的 `<link-bill-list … @ok="linkBillListOk">`；`R284/B258` 同页 `data()` 给 `url.add='/depotHead/addDepotHeadAndDetail'`，还含具体列、校验及页面默认；`R285/B259` 的 `classifyIntoFormData` 设置 `billMain.type='入库'`、`subType='采购'`，处理金额和 `accountId`，返回 `info: JSON.stringify(billMain)` 与 `rows: JSON.stringify(detailArr)`。这些不是可替换成“采购入库页面”一句摘要的证据。`R1/B1` 是 `DepotHeadController.addDepotHeadAndDetail`，`@PostMapping` 同一路由，`body.getInfo()/getRows()` 交给 `R5` 的 Service；已保存 `C2` 为 `M1→M5`、`C14` 为 `M5→M25`，均标 `LOCATED`。`R25` 是 `DepotHeadMapper.insertSelective(DepotHead)` 声明，持久化 binding `U1147` 标 `EXACT_NAMESPACE_AND_METHOD_ID` 指向 statement `D258`；`R312/B282` 是 `DepotHeadMapper.xml` 的 `insertSelective`，含逐列 `if test="… != null"` 的动态插入。各材料真实来源可由保存的 `sourceMap.materialOrigins` 回指。[E116 保存结果](../../../.workspace/ontology-framework-acceptance-20261016/attempt2/sample-task-map.json)所指任务的 `preparedSnapshot` 是例证，不是新跑客户仓库。

同时，`R258/B235` 的共享 `JEditableTableMixin.request(formData)` 以 `this.url.add`/`post` 提交，编辑时改 `this.url.edit`/`put`；本包多条 `FRONTEND_CANDIDATE_REQUEST` 用途将该单元标为 `CANDIDATE`、`UNRESOLVED_REQUEST`，部分才有关联 pageContext。因此目标 `contextLinks` 可以把“页面 URL/负载”和“共享提交函数”并列给模型，但**不能把这条共享前端边写成已唯一证实的实际请求链**。从页面 `info/rows` 到 Controller 的字段对应有原文，Controller→Service→Mapper→XML 有保存的定位/绑定状态；每条边分别列支撑材料和状态，让模型据此判断业务关系及未知。`P1` 等页面 observation 还带 `defaultDepotId→depotId` 等参数绑定，必要时应保留此具体重命名，而不是只写无名参数数组。[前端/XML 核对](research/evidence-redundancy-20261016.md)。

同一冻结 E116 原件的 `candidateRequestUses` 还列 `PurchaseApplyModal.vue#default` 的请求 ID，但该候选的 `pageContexts=[]`，旧实发阅读包没有请购创建页正文。枚举须先登记此页面和请求项，再依原件的 `pagePath/instanceKey/requestId/sourceSha256` 从**同一冻结前端源码**定向取回必要页面表单/提交实现；若成功，新增原文和用途进入 `recoveryAdditions` 新变体，并重新量测，旧实发基准仍独立保真。若固定源码不可得、身份不符或没有可定位的必需函数，则该项为 `MISSING_REQUIRED_SOURCE` 并阻断，不能写成“请购创建行为已读”。采购订单页现有的请购选择器和 `linkApply` 分支可支持对来源单据的局部判断，却不补足请购创建页本身。[遗漏核对](source-first-generalization-root-cause-20261017.md)。候选请求→handler 尚未确认属于**连接状态**，不能因为 `UNRESOLVED_REQUEST` 就把已具备自身原文的页面项误报为缺源码；两种状态分开保存。

## 单包、包对与完整请求计量

单包输入由 `schemaVersion + task + bodies + sourceUnits + uses + readingItems + contextLinks + technicalGaps`、通用/单包提示和**实际发送的 `ontology-response-v5` 输出 Schema**构成。派发前全部 `readingItems.preparationStatus` 必须为 `READY`；页面、Java、XML 的必要连接均在该单包。没有首轮结果、先验本体答案或旧 A 的候选标签。模型在一次调用中为每个输入项给建模去向，同时生成候选内完整对象定义／引用及其余九类、条件/来源绑定/取值阶段、量与有引文事实；程序负责 ID、输入项覆盖、引句及语义分层核对。`sourceMap`、原始入口、全部内部调用/位置/声明和长诊断只在私有请求记录与验证器可见。

**阅读呈现次序候选（已用于一次失败v3试验，未证明改善）。** 在同一现有字段结构中，按已保存parentReadingItemRef把页面及其来源选择／请求子项相邻排列；按该次序的use→material→body把所读正文首次出现顺序放入正文池，重复正文仍仅一次，剩余材料全部保留。只改变readingItems和bodies两数组顺序，不改任一ID、原句、条件、角色、连接、缺口或任务分母；后端入口仍完整保留，不按采购等业务名称挑材料。用逐ID对象精确相等和全部旧正文hash证明保真。v3候选已由原Java presenter实测总输入0.725763 MB，但真实E116门失败，不能把次序调整称源码压缩收益或成功原因。v5仍保留此输入次序，重新计量完整请求，并由新批次业务门检验，不改历史输入和原答。

包对由既有共享具体项/频率规则在已冻结清单中筛选；输入保留左右两侧同规则的**全部**选中正文、用途、`readingItems`、连接、缺口及未知；相同正文可在**同一包对请求内**精确共享，但两侧各自 `sourceUnit/use/executionContext/readingItem` 不合并。包对 `taskSides` 明示 LEFT/RIGHT 原入口与本轮短 ref 的映射，`readingItemRef` 连同 `materialRef/useRef` 均重新映射并在 typed `priorReferenceCatalog` 保留跨轮对应。另加 `firstRoundResults[LEFT, RIGHT]` 两份**完整实际 `ontology-response-v5` 首轮响应对象及各自判定状态**和 `priorReferenceCatalog` 全部类型化跨轮目录/来源映射、包对提示和实际 Schema。目录方便引用，但不能替代完整首轮文本，也不能删掉首轮中错误或待核的定义；后轮显式对应、修订或撤回，同文、同表、同类名或旧候选都不能让左右 `readingItemResults`/当前与来源角色合并。任一首轮未完整、合同无效或身份不匹配，该对为 `BLOCKED_BY_FIRST_ROUND`；合法但语义待审的首轮可作为待核对象传入，不能当已接受事实。旧版本input-v1/response-v2及input-v2/response-v3、v4原答不能冒充v5首轮。固定两轮、每任务一次调用，没有自动修复或隐藏审阅请求。[验收边界](acceptance.md)、[实际运行](verification-20261016.md)。

### 包对传输的精确形状

复用现有`FirstRoundInputs.toJson()`的有序数组，不把私有适配器内部的`{LEFT: response, RIGHT: response}`直接作为传输合同：

```json
{
  "firstRoundResults": [
    {"side":"left","response":"此处必须是左侧完整v5响应对象，实际不是字符串","validation":{"contractComplete":true,"semanticReviewState":"CANDIDATE_UNREVIEWED","layers":[{"layer":"contract","status":"COMPLETE","issues":[]}],"limitations":[]}},
    {"side":"right","response":"此处必须是右侧完整v5响应对象，实际不是字符串","validation":{"contractComplete":true,"semanticReviewState":"CANDIDATE_UNREVIEWED","layers":[{"layer":"contract","status":"COMPLETE","issues":[]}],"limitations":[]}}
  ]
}
```

上述`response`字符串仅避免在设计中复制整份响应；实装和验收严格要求对象。数组恰两项、先left后right，任务身份不同，响应原值不改；每份响应按各自原冻结input-v2和实际response-v5 Schema重新核对，不能只凭几个根字段或自报`contractComplete`放行。 原input与原Schema都随私有冻结快照保存并传到调用前复验；不发送给包对模型，不得从包对Schema改写taskRef后反推首轮Schema。该反推会丢失首轮自己的约束。私有实验分别以`priorInputs/priorSchemas`携带两侧原值，缺任一侧即阻断；正式接入仍由既有首轮快照与保存消费者提供，不新增公共Agent方法。`validation`固定为现有报告的`contractComplete/semanticReviewState/layers/limitations`四字段投影；不得把派生span目录、ontology-response-projection-v2、长诊断和私有路径重复发给模型。两份首轮的response保持实际原始v5值，不用带反链的程序对象替代。`layers`仍使用既有`layer/status/issues`结构；issue保持`code/targetRef/sourceRefs/expected/actual/severity`。状态和非空诊断只能来自实际保存的报告；`contractComplete=false`在Provider前阻断。`CANDIDATE_UNREVIEWED`不能改称业务已正确；范围有限的人工审阅另在私有验收保存。

`priorReferenceCatalog`复用现有五字段行`{ref,taskRef,category,localId,side}`。`ref`按真实目标排序确定性分配短别名`P1…`，`side`仅left/right；不得重复长摘要。目录逐项从两份完整真实v5响应注册：readingItemResults以真实键登记；businessCandidates为实际内嵌观察路径，objectTypes为DEFINE内definition路径，sourceLinks为所属阅读项内真实路径，facts为真实数组路径；全局九类及其他独立记录沿原身份登记：通常为localId，valueSummaries明确沿既有quantityRef登记，不补造localId。evidenceSelections是程序私有视图，不登记为模型独立类别。不登记typeAssessments、locationReviews或projection。观察／实体／sourceLinks只能修订整个拥有readingItemResults；事实只能修订整个facts记录。完整拥有者及typed依赖见[v5合同§8](source-first-response-v5-design.md#8-包对与唯一修订拥有者)。

`task.taskSides.LEFT/RIGHT`分别固定`taskRef/entryRefs/inputRefMap`；其中`taskRef`是原真实首轮的短任务身份，`entryRefs`是本轮对应入口，`inputRefMap`固定`materialRefs/useRefs/executionContexts/readingItemRefs`四组`{from,to}`数组。`from`属于该侧原冻结输入，`to`属于本轮输入，逐项核对原文、材料和用途/条件保真；不把这张输入映射与prior响应目录混成一张表。正文精确共享时，材料/用途/上下文/阅读项仍各自保留。原始入口和body映射仍在私有sourceMap保存。当前输入项对应先前回应，须显式经该侧映射和typed主键查找，不能按相同I1等字符串猜测。

所有容量数字按 **UTF-8 字节，1 MB＝1,000,000 B** 分项报告：冻结材料 JSON、提示、Schema、请求呈现合计、输出预留与实际回答分开；还报告 Provider 入口使用的字符数及其限制。旧 E116 分项为 1,258,310 B 材料、10,358 B 提示、50,842 B Schema，实际可见合计 1,319,727 B（含 217 B 请求呈现开销）；旧 base64 请求封套为 1,502,922 B，**不是模型原文阅读量**。正文原文 201,518 B 包含在材料 JSON 内，不能再加到总数。旧配置输出预留 1,000,000 B；E116 未获回答，实际输出大小未知，预留不等于实际生成。保存诊断显示旧 E116 在 Codex 入口以 1,253,595 字符超过 1,048,576 字符上限被拒，E114 另有 `$ref` 邻接 `description` 的真实 Schema 兼容错误；本地 MB 低于配置上限不能代替 Provider 字符和 Schema 准入。新合同大小必须重新测量，不沿用旧无损编码候选 **0.570503 MB** 作为新请求实测值。2026-10-17私有候选已实际生成339单包，三组目录可逆行式表示后最大E116为0.725094 MB／676934 UTF-16字符；源码0.355930 MB。944包对缺合法双首轮，完整实际最大输入仍未知，两对E114+E116、E225+E194均被前置阻断；原文并集不能代替上下文。正式R6逐字节对照仍待验。[失败诊断](verification-20261016.md)、[试算限度](context-pruning-analysis-20261016.md)。

新请求的计量回执须逐请求给出下表，而不是只报一个压缩率；先标明“仅旧实发基准”或“基准＋`recoveryAdditions` 新变体”。包对只在**两份真实完整首轮已存在**时报告实际完整输入，否则把材料侧估算与“尚不可实测”分开。

| 分项 | 单包 | 包对 |
| --- | --- | --- |
| 冻结源码原文与用途 | `bodies.exactText` 原字节、`bodies` 序列化、`sourceUnits/uses/readingItems` 各自字节；原文属于材料 JSON 子集 | 左右同口径；共同正文仅本请求内精确去重，左右用途和阅读项分别计入 |
| 新增依赖恢复 | `recoveryAdditions` 的逐项来源/理由/原文与请求增量字节、缺口前后；**未发生则记零**，不是旧基准压缩收益 | 左右分别列新增，不能靠一侧新增抵消另一侧旧材料丢失；新增变体重新计最终完整请求 |
| 连接、缺口与其他材料 | `contextLinks/technicalGaps/task` 各字节、完整材料 JSON 字节；被阻断项的 `missingReasons` 另列预检状态且不伪装已派发请求 | 左右连接与目录、两侧缺口、`priorReferenceCatalog` 各字节；两侧必需原文均须 `READY` |
| 完整首轮 | 不适用，必须为零 | `firstRoundResults[LEFT]` 与 `[RIGHT]` **分别**计真实可见字节，且不得用目录、摘要或预留数替代 |
| 固定包裹 | 实际 prompt 字节、发送 Schema 字节、请求呈现开销、可见总字节/MB、Provider 入口字符数 | 同口径，使用包对 prompt/Schema；不能从两个单包大小相加推断 |
| 输出 | 配置预留与**实际**回答字节/状态分开；失败则实际回答未知或按捕获状态说明 | 同口径；未来回答不能在请求前伪装已知输入 |

全清单先离线构造 **339 个已选单包**的最终 prompt＋材料＋Schema，核对最大字节/字符与保真；**944 个已选包对**的实际最大输入必须等各自两份有效首轮后再测。没有首轮时可报告源码材料侧和输出预留的估算，不能称“实际完整包对最大”。既有两对都 `BLOCKED_BY_FIRST_ROUND`，不能用 E116 单包成功外推第二轮容量。[计划 R7](../../plans/evidence-ontology-source-first-remediation.md)。

三类减量分别计量与验收，不能统称“全记录无损”：

| 类型 | 本版动作 | 验收与可声明结论 |
| --- | --- | --- |
| **信息表示压缩** | 完整正文按精确字节共用、短引用、相同字段/对象的可逆编码；私有索引不重复入模型 | 在**未新增依赖**的旧基准上，对被压缩字段逐项展开相等并验证独立用途、条件、候选状态、来源及依赖不变；新增变体单列其 `recoveryAdditions`，不能把“多了原文”称为旧集合相等。净字节从最终请求测量。 |
| **主动撤销机械作答义务** | 不发送全调用/位置/逐变量任务作为逐项回答表；响应不再要求“每位置恰一 review” | 旧机器表仍在后台，省略回执仅给类别计数/索引摘要/映射规则/异常；对绑定/阶段/观察出口的实际材料与必要连接逐项核对，业务语义以 D/F/S 验收；**不能**声称旧输入/输出全记录往返相等。 |
| **以后逐类省略机械实现** | 第一版为零；仅在已有结构证明、正反例和同样本语义复测后单类开启 | 原文集合已经改变，应单列省略字节、保留映射、受影响单包/包对和语义结果；不得混入前两项收益，更不能以目录名推算。 |

## 后续才考虑的源码正文裁剪

只有第一版对**旧实发基准**完成输入保真，把任何新增依赖变体单列来源、容量与语义，并通过真实 Schema/容量准入、采购/财务/统计语义与两对包的保存重开验收后，才对一个**具体结构类别**提出省略机械正文的实验。空/纯注入构造、经字段/语句绑定证明的直接 accessor、无副作用响应包装、重复 Vue 配置、精确 XML `resultMap` 行式表示或生成 Criteria 模板各自设正反例、净字节与受影响业务断言；每条规则保留私有原文和精确映射。业务默认、校验/拒绝、软删除、权限、金额与税、单位和舍入、null、动态 SQL、请求重命名与后续覆盖出现时保留相应完整实现。不得按包路径、类名、`get*`、框架注解或“生成代码”整类删；E116 无 Spring/MyBatis **内部实现正文**，过滤这类正文直接收益为 **0 B**。Vue/前端复用现有 source-unit/事件输出，XML 复用现有闭包与 SQL 分析；JDT 缺完整语句/字段导出时仅提出具名窄补充，必要时评估 Semgrep/ast-grep，不自建 parser、业务判定器或任意跨方法切片平台。[22 类候选与重叠计数](context-pruning-analysis-20261016.md)。

### R5首批审计结论

首批仅审空构造和仅依赖赋值的注入壳。五包共50次构造材料出现，发现1份76 B空构造候选；没有证明纯注入壳。异常构造的243 B正文包含3条已保存调用，继续完整保留；DTO业务字段赋值、Criteria初始化不能冒充纯注入。

本批两条规则均不启用，实际节省0 B，所有原文保持。原因是空构造只有很小毛收益且未做裁剪后业务消融验证，注入壳的现有事实不足；不为该收益增建分析框架。这个负面决定完成了R5首批取舍，不代表22类都删除或压缩完毕，也不关闭证据容量backlog。决定及已有正反例冻结在私有R5-first-batch-decision.json，后续启用任何裁剪须新直接测试与受影响语义验收。

## 验收和当前成熟度

第一版离线通过只证明：旧 Hydrator 后**实发基准**的正文和独立实际用途无损保留；无新增时旧集合相等，有新增时旧集合完整包含且 `recoveryAdditions` 每项来源、依赖理由、字节和原缺口变化可核；每个由保存 page/context/request/选择器调用/选定后端身份应登记的 `readingItemRef` 恰有可回查来源、实际 use/连接、条件原句和 `READY` 必需原文，缺原文则在派发前阻断；轻量省略回执的类别总数、既有索引摘要、可见映射规则及例外闭合，未复制逐位置状态表；每个 `materialRef/bodyRef/useRef/readingItemRef` 和连接端点可回指；必要页面/请求/Java/XML边、候选状态与具体 gap 未丢；同一新合同可生成发送 Schema、解析并重开；字节/字符/输出预留分别准确计量。接下来必须用真实 Provider 核对兼容性，并对 E116 具体实体与两条来源关系、E114/E116 数量、E225/E194 金额/税及覆盖阶段、E316 时间/动态 SQL/权限做逐项 D/F/S 验收。`readingItems` 覆盖和响应逐项作答只证明**已登记用途得到评估**；它们不证明现有索引已找全业务分支，也不证明 `MODELED_SPECIFIC` 的业务判断正确。合法 JSON、引用闭合、输入缩小及单个 E116 成功都不足以证明语义正确或包对成功；生产保存和重开需对**实际新响应及身份**验收。旧失败原答和冻结请求原样保存，失败不自动补问或新增第三轮。[开放项及矩阵](../../supplements/evidence-to-ontology-improvement-backlog.md)、[整改计划](../../plans/evidence-ontology-source-first-remediation.md)。
