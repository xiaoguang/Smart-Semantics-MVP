# 证据到本体：框架代码详细设计

状态：2026-10-18，**正式业务验收仍未通过。** 最新[依赖阅读v4实验](dependency-reading-v4-verification-20261018.md)完成5次Luna/low：2归属/保存、1共享计算、2业务绑定，原LOCAL新增0。具体实体保留，当前细节不再交换实体ID；C读出目标三SQL及主要状态语义。但保存证明、整方法过度隔离、UI量与独立分析量混淆、表单登记证据边界仍未解决。输入0.298474—0.405269 MB，墙钟142.878秒；16直接测试和5精确复放不等于语义成功。采购40标准的所需含义为18受支持／22部分，另有错误断言，不能拼成完整正确本体；财务统计30不在范围，全部准入WITHHELD。[当前实验设计§7](dependency-reading-v4-experiment-20261018.md#7-实验后结论保留机制与待修改合同)明确保留机制及已证伪/待改合同。第二轮内部拆分改变调用结构，不能沿用1283次全量调用估计。正式Java、339／944全量及财务统计未验收，无新Backlog关闭。

前版[角色固定联合实验v3](frontend-use-role-bound-v3-verification-20261018.md)新增9次、输入0.369298—0.431998 MB及失败原样保留；其三具体CURRENT与主交接改善不追认为完整业务验收。v4在此后新增5次，不能算在旧批中。

前版[逐前端用途两轮实验](frontend-use-two-round-verification-20261018.md)14个LOCAL＋9个JOINT、输入最大0.309154／0.412972 MB及23份复放保持原样；其来源比错角色、自由交接与累计量失败不追认通过。本版9次与前版23次分开计，共32次；未追加修复或第三轮。此前[主业务先行失败](business-first-three-stage-verification-20261018.md)与档案也保持原样。

上一[静态语义实际结果](static-semantics-thin-verification-20261018.md)保持：A／诊断B各一次Luna/low，完整输入0.572221／0.652048 MB；三采购当前实体具体，但来源孤立角色化，0关系／量／指标／规则。A的16条观察状态合同失败仍保留，B不追认原门通过。原输入、提示、Schema、脚本、原答和删留范围均已冻结归档。正式模块未改，没有新增Backlog关闭，339／944、真实联合及正式迁移仍未验收。

此前[原scope实际验证](source-scope-identity-verification-20261017.md)A/B各一次，输入0.772371／0.856023 MB，原文未裁；三采购当前类型有定义，但SOURCE未绑定、交接SELECTION_ONLY、九类空并有同型环／链。[实验设计及已验证机制](source-scope-identity-experiment-20261017.md)、[实际提示](source-scope-identity-prompts-20261017.md)、[flat对照](local-subject-flat-verification-20261017.md)及[原A/B](local-subject-thin-verification-20261017.md)保持原样，不用新实验覆盖旧失败。

此前[静态语义识别设计修改及容量审计](static-semantics-revision-20261018.md)中，不要求运行实例／日志、按实际断言核证、移出226条提取器登记、合并出处、精简Vue展示继续保留；M3逐scope定义及M4逐scope十类在原实验失败，现已退役。完整压缩删留和当前阶段分工见最新三段实验设计§2—§6，旧两段设计保留为失败实物，不再混用两套要求。旧0.660853／0.634254 MB仍只是历史试算。

已实现来源准入、十类封闭合同、固定筛选、完整阅读投影、通用提示词、引用／候选／计算检查、失败保存、两轮执行、typed跨轮引用、保守修订、保存／重开／三图。真实339入口重开，184项排除后按既定规则得到944包对。直接测试、真实5单包＋2包对终态及70／13／30项判定见[实施与验收报告](verification-20261016.md)：3份原答合同失败、2项Provider失败、两包对前置阻断；具体采购实体及场景本次未验证，不宣称完整语义通过。随后同字节诊断复现了Codex字符门槛与Schema服务兼容两处缺陷，生产修复仍待完成，见[失败诊断](procurement-failure-diagnosis-20261016.md)。另已查明同入口输入膨胀来自紧凑表示迁移缺口及位置义务扩大，不能用实验任务不同来解释，见[保真核对](experiment-fidelity-audit-20261016.md)。[采购贯穿例子](walkthrough.md)是合同说明。

补正文只复用冻结Java索引v2/v3、持久化索引的严格v1/v2读取和冻结源文；旧producer不升级、不重新运行JDT或源码扫描。旧Activity／Process和历史原答保持各自版本。

上下文减量已进一步完成[现成工具与22类候选审计](context-pruning-analysis-20261016.md)：复用JDT／Vue／XML／SQL既有能力，先压缩重复表示，再按明确结构审查技术样板，不新增通用业务无关分类／切片框架。五包离线可逆试算保留全部记录、源码和Schema，E116总输入从1.319727降至0.570503 MB；这是待接入、待模型阅读验证的表示候选，尚非正式输入大小或业务验收。构造器及工具／异常路径正文仅占很小部分；位置锚点与强制取值评审义务仍须分开修正，不能凭变短宣称解决。

后续整改的完整要求见[补充修改设计](source-first-supplement.md)，按[分阶段计划](../../plans/evidence-ontology-source-first-remediation.md)推进：先保持同一批完整原文，薄适配减少模型输入和逐技术位置回应义务；第1次真实采购调用验证服务与方向，最多3个任务验证采购两轮，再扩为5单包＋2包对，方向成立后才正式迁移和逐类裁剪。[一个E116私有薄实验](source-first-probe-20261016.md)已执行：服务接受、输入缩小，具体实体仍泛化且引用失败，尚不能进入采购包对。生产迁移未实施；字段迁移、四份提示资源（每次实发三段）、验收与版本已在补充设计及两份输入／响应合同中明确，不能只隐藏位置目录让旧门禁继续执行。全量339／944单独验收，不由小样本代替。

## 1. 目标、边界和事实

对一个E116薄实验的页面业务类型泛化，已完成[与V8对照的根因复查](source-first-generalization-root-cause-20261017.md)：按页面用途的覆盖约束丢失，模型自报候选又自行闭合，不能代替具体业务定义的完整识别。该诊断未修改生产合同或运行新模型。

用户确认的页面／用途覆盖继续使用input-v2；当前response-v5／profile-v5／source-first-v4把观察及来源关系放回真实输入项，事实只登记一次、程序生成身份。源码不因输出合同变化重做。新详细合同已冻结并进入零模型验证；旧v4测试和失败原答保留，不充当v5通过。

目标是从冻结的入口证据识别十类业务定义：对象（业务实体）、身份（对象标识）、属性、关系、动作、规则、过程、维度、基础量、指标。第一轮读一个入口，第二轮读规则筛出的两个入口及其两份完整首轮结果；程序随后保守汇总、保存和展示。不要求每类非空，不要求每次包对产生新关系，不把调用图当业务过程。

| 当前代码事实 | 本设计的增量 |
| --- | --- |
| `CodeReadingMaterialReader.reopen/reopenTechnical`能核对并重开旧材料；`VerifiedSourceTextReader`读取冻结原文 | 新入口证据适配、阅读投影及恢复回执；不重跑builder/JDT/Node/SQL分析器 |
| 当前`code-reading-material-set-v1/v2`可合多个entry；旧固定来源47容量包、339入口处置 | 一entry一识别任务；正式新路径消费[目标entry-evidence-v1](../technical-analysis/entry-evidence.md)，本分支已复用严格v1/v2 reader；原339份v2及独立R0核对通过，ontology adapter已接入 |
| Activity投影/短引用/XML依赖、Provider、pool、私有store、canonical发布机制已有 | 复用机制；现有Activity投影未输出frontendSelection，且仍输出重复语法表示，不能直接认定满足本页 |
| Step06已有Activity DRAFT/REVIEW及可配置retry；Step07已有过程选择/检查/三阶段 | 新显式`EVIDENCE_ONTOLOGY_V1`模式；这些旧阶段不成为本体任务的隐含前置或附加调用 |
| Step07实际协调类是`DefaultBusinessProcessDiscovery`，若干文档模块名不是Java类 | 在现有`analysis.interpretation`、`analysis.knowledge`下实现本页内部职责，不另建`analysis.ontology`根、公共Agent或第九步 |
| 当前公共Agent实际有start、executeStep、inspect、artifact、render五个方法 | 保持这些方法；本页“校验/追溯”是内部能力和查询结果，不谎称已有validate/trace公共方法 |
| 既有store有特定文件/schema白名单、精确复用校验 | 增加本体专属kind、schema、reader；不能把本体JSON强塞Activity/Process schema |

339入口、1,011包对、1,350计划请求来自历史试算，其原临时明细尚未重获。当前对准确R4 v2来源、184项排除及既定门槛独立重算为944包对、1,283计划请求；两者差异仍待核对，不修改门槛凑数。它们不是通用常数，也不是325材料包、418Activity的同一分母。首轮实验E116可识别多种实体，不能理解为“一个包只有一个对象”。

## 2. 设计原则与不变量

1. **原文与结构互补。** Java/前端/SQL工具确定位置、调用、绑定和候选；模型解释业务意义。读取原文不废弃工具结果，工具结果也不等于业务解释。
2. **范围在调用前冻结。** 一个入口或一个保留包对，完整必要实现；不自由选题、扩包、按本体类别另开请求。超容量明确停止，不静默截断。
3. **正文精确去重，用途分别保存。** 技术正文去重不是业务实体合并；相同方法可服务不同页面、类型、调用用途。
4. **具体观察必须有建模去向。** 页面/参数/实现支持的具体业务类型必须形成可引用定义或明确排除/未知，不能只藏在“当前/来源单据”的描述中。
5. **有条件的结论保持有条件。** 类型判别、页面限制、保存路径、数量范围、分支/异步上下文都属于定义，不得汇总后丢失。
6. **类型、实例、阶段分开。** 同业务类型不等于同一单据实例；同变量名不等于同一值；表单后续置零不改变先前局部变量。
7. **程序查合同，不冒充理解任意业务。** 合法ID、逐字引文、覆盖率、无环、自报完整都不能代替断言支持性及业务验收。
8. **原响应不可变，错误不自动修好。** 失败/部分候选可查，正式库和图只接受明确合格的闭合范围。不得暗增修复、审阅、润色或第三轮调用。
9. **framework不含示例答案。** 类别、算法、Schema、提示词、准入规则通用；采购/财务/统计只在fixture和验收中。路径排除和阈值为随数据冻结的配置。

## 3. 八步内的接线与模块

本体模式是既有Step06/07的**显式替代分支**，不是先跑旧Activity/Process再额外识别。默认未选本体模式时，旧行为、产物、模型身份与读取不变。Step01—05不增加LLM；Step08不恢复生成器。

```text
Step05保存的入口证据及其冻结来源
  → 纯程序：准入、技术索引、包对筛选、任务清单、阅读投影
Step06 EVIDENCE_ONTOLOGY_V1：每入口一次 SINGLE_ENTRY 请求 → 首轮结果/诊断
Step07 EVIDENCE_ONTOLOGY_V1：每个保留包对一次 ENTRY_PAIR 请求
  → 纯程序：校验、显式修订应用、保守归并、封闭发布、重开、展示
```

| 内部Module/目标位置 | 主要输入 | 工作与输出 | 实际消费者 |
| --- | --- | --- | --- |
| `OntologyMaterialAdapter`，`analysis.interpretation.ontology` | 明确kind的Step05 publication、来源basis | 验证一entry边界，读冻结材料→`OntologyEvidenceCorpus` | 计划器/投影器 |
| `OntologyTaskPlanner`，同上 | corpus、筛选profile | 技术集合/倒排/排除/筛选→`OntologyTaskManifest` | Step06执行器、Step07包对分支 |
| `OntologyReadingProjector`，同上 | corpus、单包/包对任务 | 定向恢复、正文去重、XML闭包、短ref、位置导航→`OntologyReadingPacket`及私有sourceMap | RequestFactory、校验器 |
| `OntologyRequestFactory`，同上 | packet、通用prompt、Schema、首轮原结果（包对才有） | 同一DTO生成输入/Schema/容量记录→不可变完整request | 既有StructuredModelRequest/Provider |
| `OntologySingleEntryExecutor`，同上 | 冻结manifest、请求、既有job基础设施 | 一任务一次请求、原答保存及校验→`OntologyRoundResultSet` | Step07包对分支 |
| `OntologyResultValidator`，同上 | 原答、Schema、允许引用、packet | 分层诊断及显式适用范围→`OntologyValidationReport` | 执行器/Publisher/审查 |
| `OntologyPairDiscovery`，`analysis.knowledge`内部实现类 | manifest、两包材料、两份完整首轮、允许目录 | 一包对一次请求→配对结果、对应和修订 | 汇总器 |
| `OntologyCatalogConsolidator`，`analysis.knowledge` | 两轮不可变结果和校验、准入决定 | 精确去重/稳定ID/显式对应与修订→封闭`OntologyCatalog`或带缺口候选 | 既有Publisher的本体重载 |
| `OntologyCatalogCodec/Renderer`，`analysis.knowledge` | catalog、sourceMap、coverage | JSON重开验证、确定性文字/三图/来源展开 | 现有artifact的本体键及用户审查；内部Renderer不借公共Step08 render |

这些是深模块的内部实现名，不额外创建外部可调用的Interface。保留Step07两条内部Interface：给`BusinessProcessDiscovery`新增`discover(OntologyDiscoveryRequest)`重载，给`BusinessProcessPublisher`新增`publish(OntologyDiscoveryResult)`重载；现有Process签名与构造行为保留。`DefaultBusinessProcessDiscovery`的新重载委托内部包对实现，**不**调用旧过程目录/选题/DRAFT/WRITE/RULE_REVIEW。`CanonicalBusinessProcessPublisher`的新重载委托本体codec/publisher规则，不把本体伪装成过程catalog。

组合根增加`PersistedOntologyRunExecutor`，通过现有`executeStep`派发；输入输出仅逻辑publication/batch引用。给现有`AnalysisExecutionIntent`增加`RECOGNIZE_ENTRY_ONTOLOGY`（Step06）和`RECOGNIZE_PAIR_ONTOLOGY`（Step07），方法数量不变。排队时在`model-job-execution-config-v6`冻结`ontologyProfile=ontology-profile-v1`、source basis、Step05 checkpoint、manifest及首轮checkpoint（包对分支必需）；配置YAML增为`repository-run-config-v5`的本体分支，历史版本保持。当前工作树已有execution-config-v5和repository-run-config-v4身份；其他现有实现分支还占用request-v5/v6、output-v9/v10及Step07模块2—5，所以本设计改用request-v7/output-v11和Step07模块6。不能覆盖这些身份；上述新本体版本已按原合同接线。

现有`AnalysisRunRequest`新增互斥`ONTOLOGY_ANALYSIS`分支及`OntologyRunInputs`，对应保存schema `analysis-run-request-v7`：operation（SINGLE/CATALOG）、Step05 publication、profile/schema/prompt/budget/artifact-policy逻辑ref、冻结manifest ref；ENTRY_PAIR另需firstRoundCheckpoint。请求的其他analysis/source-preparation/technical分支为空，source basis沿用已有强类型字段。不借旧`ReaderCandidateRound`、candidateSeries、假Activity或假九章输入拼凑本体请求。纯程序计划在排队完成前保存为不可变逻辑artifact，provider不参与。

`AnalysisStepExecutionRequest.upstreamRunId`对本体首轮指Step05拥有者，对包对轮指准确首轮batch；必须与排队记录一致。ontology intent拒绝`exactMaterialId`，子集只能在新batch排队前显式冻结manifest；旧Activity/Process intent不能携本体profile混跑。execute时重新核对intent/profile/upstream/checkpoint/manifest摘要；不允许临时换配置改变范围，`ONTOLOGY_QUEUED_INPUT_MISMATCH`在Provider前拒绝。

Step06本体结果不构造ReviewedActivity；Step07本体请求不要求假Activity。新增类型不进入共享Source Agent合同，不修改其他Agent/前端。相关状态、artifact kind、序列化和CLI选择必须同一个实施任务贯通；只写内部类不算接线完成。

## 4. 输入准入、范围与身份

配置CLI在分派出口统一刷新输出和错误流，artifact查询的非空产物必须实际写到终端；StringWriter不证明进程缓冲已刷新。观察操作仍为零Provider。

本体Codex专用进程禁用用户工具／应用配置；命令结构为`codex --no-daemon --ask-for-approval never exec --ignore-user-config ...`。`--ignore-user-config`属于`exec`，不能放在全局参数区。旧Provider构造路径保持原命令；本体命令除模拟回归外，须用本机离线`--help`核对语法。命令进程退出不能自动当成模型已经推理。

### 4.1 允许来源

正式新模式只接受已安装、按其原合同可重开的`entry-evidence-index-v1/entry-evidence-v1`或已发布的v2，以及完全一致的source basis/有效排除版本。v1和v2不是混读的字段并集。所选版本的正式读取与准入尚未完成时，在Provider初始化前返回`ONTOLOGY_INPUT_CONTRACT_NOT_READY`。不能把旧47容量包当339份正式入口文件。

历史实验复现实验适配器可显式消费旧`CodeReadingMaterialSet`，但只能使用已保存的entry-owned成员/调用/前端use，输出带`LEGACY_RECONSTRUCTED`和实际材料限制；多entry无法准确分摊的材料列歧义，不复制成“已证明同属”。此适配器仅fixture/显式历史预览，不自动走正式发布，不另采集代码。原实验Python不进入运行器。

来源损坏、错snapshot、错排除版本、错owner或引用指向不同R2/R3时阻断；普通局部未收集、未展开、候选或unsupported保留具体限制。`sourceRunId`为材料拥有者；新`modelBatchId`为本次输出拥有者，两者不可互换。

### 4.2 身份分层

| 身份 | 生成者与范围 | 禁止混用 |
| --- | --- | --- |
| entryId/methodKey/statementId/pageInstance/requestUse | 上游技术材料 | 名字相同不能代替身份 |
| taskKey | 程序，来源+profile+entry或排序后pair | 不是业务对象ID |
| materialRef/useRef/locationRef | 程序，在一个实际request中可逆短编码 | 材料、用途、位置不能互填；不跨任务裸拼S1 |
| candidateRef/factRef/十类localId | 模型在当次Schema许可命名空间内登记 | 编号存在不证明结论成立 |
| taskScopedRef | 程序，`{taskKey, category, localId}` | 跨轮引用必须带任务及类别 |
| catalogId | 程序从已接受定义及显式对应生成稳定映射 | 不以中文名、表名或字段名作全局实体键 |

输入短编号不暴露主机路径、哈希、runId或Provider控制。完整映射留后台，并与请求原字节、Schema和版本共同保存。正文内原字符串保持原样，不改写客户源码。

## 5. 纯程序计划：技术索引和两轮任务

### 5.1 数据结构和规则

`TechnicalFeature(kind, identity)`的kind为METHOD/STATEMENT/TABLE；同一技术项在一个entry内去重。所有调用位置仍保留，不用“不同方法数”替代原调用记录数。索引由已保存材料建立，不能声称目前Java已有此包对倒排实现。

```text
F(e) = entry去重技术项集合 − profile明确排除集合
postings(feature) = 包含该项的entry集合
freq(feature) = |postings(feature)|
A = |F(left)|，B = |F(right)|，C = |F(left) ∩ F(right)|
数量门槛 = (A>0且C/A≥0.05) 或 (B>0且C/B≥0.05) 或 C≥10
具体线索 = 共享未排除STATEMENT或配置认定的Service/Mapper METHOD，freq≤20
保留包对 = 数量门槛 且 具体线索
```

比较使用整数交叉乘法/有理数，不用浮点舍入改变边界。空分母比例为NOT_APPLICABLE，不置0/100%。排除作用于分子与双方分母。TABLE身份要保留数据库/schema已知范围，未知命名冲突不强合。Service/Mapper所属依据优先上游声明角色；specificMethodPathFragments保存显式路径条件，未配置则为空；历史路径条件作为显式配置保存，不在通用框架硬编码产品路径。

历史记录配置排除184个不同METHOD（97构造、84路径方法、9指定服务方法、6重叠），曾报告1,011对/57,291组合。当前同一R4 v2及明确配置重算为944对/57,291组合；历史明细未复现，不能把1,011当本次程序结果；不是删除184份原文，不排除权限/缓存/会话/异常规则。`freq≤20`是当次配置，不因仓库更大偷偷按比例放宽。

通过postings生成有交集的无序候选，按entryId排序规范化pairKey；每对一次，保存A/B/C、两比例、具体共同项及freq、规则版本、排除配置。零交集无需枚举调用；最坏候选仍可能O(n²)，不承诺线性。范围大则纯程序流式统计/存储，不能截断并称全部筛选。

### 5.2 Manifest

`ontology-task-manifest-v1`必须保存：准确上游引用、sourceBasis、profile及摘要、排除集合及原因、全部entry任务及来源限制、pair任务及上述入选依据、总组合/选中/涉及entry分母、排序、计划调用数、未纳入原因、producer版本。每entry一个首轮任务，pair依赖准确两个首轮taskKey。

筛选与首轮模型互不依赖，manifest先冻结；首轮不另让模型自由提出主题。`N+P`为计划上层请求数。可用首轮指完整响应且合同有效：执行/容量失败、INVALID_CONTRACT、响应未完整或STARTED不确定会使有关包对标`BLOCKED_BY_FIRST_ROUND`，不拿摘要或缺半边结果照跑。合同合法但语义待审、部分支持或已知语义错误的完整原结果，仍可带其全部判定作为**被核对对象**进入已计划包对，以便明确修订；它不因此变成已接受事实。失败、已开始不确定和容量停止都保留分母。

不做未经证实的关系传递扩张；A-B与B-C入选不自动新增A-C。一次包对可识别多种关系/规则/场景；单包也可以识别多端关系。没有业务联系允许输出`NO_BUSINESS_LINK_SUPPORTED`及理由。

## 6. 阅读投影：完整实现、最小重复

### 6.1 OntologyReadingPacket：现行v1与新模型视图

下表是当前v1已发送字段，不是要求新模型视图继续发送的目录。目标输入改为`task/bodies/sourceUnits/uses/readingItems/contextLinks/technicalGaps`，包对再带完整双首轮与typed目录；全调用／声明／位置／逐变量表留程序内部，字段规范见[输入合同](source-first-input-contract.md)。

| 字段 | 重要内容 |
| --- | --- |
| task | SINGLE_ENTRY/ENTRY_PAIR、实际entry短ref、范围与限制；无宿主位置 |
| entries/uses | HTTP用途、handler身份；页面实例/事件/请求实参与后端匹配状态；CURRENT/SOURCE只作观察位置 |
| bodies | 一份完整Java方法/前端函数及必要页面上下文/完整XML节点闭包；`bodyRef+language+exactText` |
| materials | 方法/类/完整单元身份→bodyRef；共享正文不吞掉owner |
| calls/bindings | caller、准确位置ref、有序参数、候选目标、展开/解析状态与必要原因 |
| statements | 完整动态原文、命名空间、参数/结果/依赖、SQL分析状态和明确限制 |
| sourceLocations/valueReadingTasks（仅现行v1可见） | 可定位语法/读写候选及变量起点；新目标移入内部索引，不据此派发逐位置／逐变量模型任务 |
| dictionaries/refCatalog | 可无损展开的符号及允许ref；类别清楚；程序保存完整反向映射 |
| hydrationReceipt/limitations | 模型只见恢复项短ref、何种实现及实际缺口；后台保存完整来源/依据/精确范围 |
| firstRoundResults（仅包对） | 当前两份完整真实结果及验证状态、两侧丰富引用目录和旧材料→本请求材料映射 |

### 6.2 定向补齐与去重

以已经保存的entry成员、方法调用/候选、前端request-use和Mapper绑定为起点；取理解本任务已选实现所需的完整方法、声明、字段/常量及XML。用`JavaDeclarationCatalog`/`EntryCodeContext`和冻结reader查原文；`supportingSources`在上游存在不等于Packet已经包含，必须把**实际进入请求**的条目记回执。

恢复边界不自由扫描全仓：只沿已登记身份/依赖；遇到缺正文、候选不明或来源不一致，记录`MISSING_BODY/UNRESOLVED_BINDING/SOURCE_MISMATCH`。来源损坏阻断；非必需材料的普通缺口保留PARTIAL。输入阅读项判别所必需的页面、选择、请求或后端正文缺失时，先按同一冻结源码定向补齐；仍缺则标`MISSING_REQUIRED_SOURCE`，在Provider前按局部输入失败保存，零模型调用。已有完整本地源码而跨层连接未确认，则保留候选连接，不因此否定本地直接表达的业务类型。程序不以方法名猜业务依赖，不调用JDT补结构。原E116定向21项正文共7,450字节；不是追加全部381登记项。

正文按精确UTF-8文本去重，保留各material identity/use/bodyRef，不能仅凭hash认同正文；恢复或导出时核对原字节。删除发给模型的重复签名/参数/注解树、完整控制树/返回树、重复日志/长路径/哈希；它们仍在上游/私有记录可查。保留完整方法里的注解、参数、控制语句和返回代码，不删实际语义。

前端保留真实页面用途、完整选中函数、内部回调、已保存必要上下文和请求链；多页面共接口、多请求共函数、动态URL/参数未知各自保留。不能只给按钮标签或接口名后声称页面已充分进入模型。上下文/单元/请求ref必须闭合。

XML从已保存调用（包括省略`this.`）、声明和绑定得到候选根，按namespace+id递归include、resultMap/extends、parameterMap及已有依赖；检测环并保留完整定义，动态if/choose/foreach/bind及列值/公式不得摊平成一份假运行SQL。根无法确定时保留完整已选资源或明确缺口；不能只认已登记statement清单就宣布闭包。复用`MapperXmlResourceView.parseSavedRawSource`及已有安全读取机制，不执行MyBatis/数据库，不新增SQL分析器。

逐调用区分正常外部边界、候选多解、未展开、工具查询失败；SQL unsupported仍有原文可读。精简诊断不把这些状态统称UNKNOWN或删掉。筛选排除不会驱动正文删除，所有相关通用业务分支保留。

### 6.3 位置导航的职责

优先复用已有JDT/前端语法位置和原文；缺少结构时可用声明支持范围的保守词法定位，保存`navigationKind/support/limitations`。变量起点不是位置全集；字符串形式对象键/getter参数只是弱候选。不能把实验ASCII词法脚本写成全JavaScript控制流分析器；模板、正则、多行/无括号控制等未支持时明确限制。

现行v1由程序产生`sourceLocations`并发送短locationRef；新目标将此目录及范围留程序内部。模型只用已给materialRef/useRef及连续原句／消歧上下文选择来源，程序解析真正span；不让模型制造位置ID、行号、声明ID或源路径。已有条件／循环／回调结构可供程序校验，不预填业务意义。

完整正文只一份；必要跨材料连接与用途短引保留。**撤销模型逐登记位置回应和逐数值变量任务**，不以每fact或每引文必填读写表替代。模型仍完整阅读已给实现，为实际报告的业务断言／量／规则建立必要事实、条件和阶段；默认、后续覆盖及观察出口继续验收。历史90/90只表示旧登记清单全回应，不证明识别完整。

## 7. 统一输出合同与提示词

程序从同一合同生成发送Schema、解析／保存／重开检查；当前精确字段和四份通用提示见[v5合同](source-first-response-v5-design.md)。每任务实发common＋single或pair＋output三段；[prompts.md](prompts.md)仅保留已实现v1。最终仍十类，程序只收模型实际完整定义。

### 7.1 Envelope与共同字段

v5原答15根字段；readingItemResults按输入键封闭必填，每项拥有四角色观察，SOURCE_SELECTION另有本项sourceLinks。对象在观察内同处决定／完整定义；不再填全局businessCandidates、evidenceSelections或ontology.objectTypes，不回声填写候选／实体编号。

facts每项同处给真实use、连续quote、必要context及业务观察；所有factIndices族引用实际0起算位置。程序核真实用途／原文并生成身份；合法下标仍可能指错业务事实，断言支持性另验。当前对象引用用ObservationRef，prior对象用明确目录；关系指模型明确两端／方向，不凭共同项造边。

其余九类继续保留localId/name/meaning/nature/useRefs/conditionRefs/factIndices/limitations及readingItemRefs和完整业务字段；nature区分源码、业务解释与派生建议，不表示运行成功或可信度。conditions、sourceBindings、valueStages保留完整表达式、绑定、作用域、默认／覆盖与阶段；事实字段统一迁移，不再要求源码位置／声明ID。

### 7.2 十类的必须信息

| 类别 | 最少业务合同；未知值用明确null/unknown并说明依据缺口 |
| --- | --- |
| objectTypes（最终视图） | 取观察内模型完整definition：业务事物、职责、实例处理、modelingKind、baseObjectRef、typeDiscriminatorConditionRefs；观察反查由程序派生，具体类型可独立引用 |
| identityCandidates | objectRef、字段/组合表达式、内部ID/业务编号/查询条件角色、生成/传入/保存/查询/更新用途、已知唯一范围与依据；唯一性未知允许 |
| properties | ownerObjectRef、字段/表达式、业务含义、dataType、状态/分类/数值角色、值域/默认、读写条件；不用属性冒充维度/实体 |
| relations | 模型给具体候选两端及方向、载体、机制、条件、基数；程序沿显式决定解析typed实体端点，不凭共同项造关系 |
| actions | 参与对象、触发、输入、前提、操作、输出/变化、拒绝/副作用、实际路径与规则ref |
| rules | 作用动作/对象、完整谓词、成立/不成立处理、异常/默认、先后/配置/循环适用条件；源码规则与分析约定分开 |
| processes | 场景、内联stages（localId/name/useRefs/actionRefs/conditionRefs/factIndices）、进入/退出、动作/交接、条件转移/分支/重复/并行/异步、结果/缺口；仅片段就标片段 |
| dimensions | 观察对象、propertyRefs/relationRefs、取值/层级、实际筛选/分组/观察用途、粒度/范围/nature；单条定位键不自动成为维度 |
| measures | 对象/角色/来源绑定、表达式、粒度、聚合、过滤/关联/去重、时间、单位/换算、null/默认/舍入/后处理、观察出口与阶段 |
| metrics | businessQuestion、existing/proposed性质、有序公式与operandRefs、基础量、粒度/范围/单位、筛选/时间/边界、比较评估ref；来源公式及分析候选分开 |

规则、动作、关系、流程可互引，量/指标可引用维度和对象；必须按目标类别检查。没有证据的岗位、币种、租户唯一性、外部到货/付款成功、真实运行值保留未知。

引用类别固定如下：`actions.inputRefs/outputRefs`和`rules.configurationRefs`指`sourceBindings`；`rules.loopConditionRefs`及`metrics.filterConditionRefs`指`conditions`；`metrics.comparisonRefs`指`quantityComparisons`。新目标将量出口改为`measures.observationExitFactIndices→facts`，不再使用v1的observationExitRefs→输入位置。动作参与实体另用`participantObjectRefs`，不得把实体ID塞进值绑定引用；动态定义在响应登记后检查。

汇总先应用撤销／替换及依赖隔离，再按仍有效的对应建立实体等价组。依赖包括嵌套判别条件、过程阶段／转移、读写条件、直接量输入、比较评估和顺序依据。被撤销记录保持独立历史及来源，不作有效组代表；程序输入位置不可由模型修订，观察出口不虚构成可撤销的模型定义。

## 8. 拒绝泛化：观察、判断、定义的闭合

起点必须是程序已冻结的`readingItems`，不是模型自报候选集合。输入项来自真实页面／本入口操作／已记录来源选择／请求分支或后端入口；原文及必要依赖在调用前补齐。输出`readingItemResults`先对该集合恰一处置，再检查当前／来源／其他候选到定义和具体端点。缺项、多项、重复、错entry／side均拒绝；不能因模型只报“单据主表”就让具体页面用途消失。普通技术use、每个方法、变量或位置不自动成为阅读项；程序索引未登记的语义分支仍由模型在已有项下阅读解释。

观察在实际readingItemResult的CURRENT/SOURCE/OTHER/UNKNOWN数组内，记录名称、用途、真实类型条件、身份／行为及factIndices；角色与阅读项由拥有位置确定。一个业务类型在不同角色可有多个观察，通过显式引用落到同一定义；名称不是实体身份。

六种决定见[v5合同§4](source-first-response-v5-design.md#4-观察定义与引用地址)：DEFINE_OBJECT同处给11字段完整定义；REFERENCE_OBJECT引用实际观察／prior实体；AS_ATTRIBUTE引用真实属性；MERGE只合并同角色重复观察；EXCLUDE／UNRESOLVED保留依据和缺口。程序生成拥有路径身份，模型不给自由候选／实体编号。SOURCE_SELECTION还须在本项分别给当前、来源及完整sourceLinks，不能用父项或通用边覆盖。

缺决定或完整定义、断链、错类别／任务／角色、GENERAL冒充具体端点均拒绝。SUBTYPE需有基础对象及判别；ROLE必须是有业务语义的类型，CURRENT／SOURCE本身不是实体。反链由程序沿唯一显式决定生成，程序不自动选“最像”的对象，也不从候选名称造定义。

**防泛化的可执行边界：**程序能查输入清单精确覆盖、候选角色反链、具体定义／端点闭合和GENERAL不能冒充MODELED_SPECIFIC；不能用名称黑名单识破所有伪ENTITY或虚假排除。清单已回应、具体建模声称与F/S已审成功分开统计。语义验收核对具体类型、职责、选择和编号传递；把已支持具体类型仅列作分类维度或父类说明，仍判失败。候选HTTP链未确认不抹掉直接局部静态业务；系统保留真实未决和失败，不承诺模型永不泛化。

采购贯穿例子（只作fixture）：V8独立生成请购单、采购订单、采购入库单三个具体SUBTYPE；可共用单据父类。`订单→请购`使用linkApply，`入库→订单`使用linkNumber；两关系引用同一个订单**类型**定义。父类、当前单据/来源单据说明不能替代这三个定义。此类型链不证明某张请购实际经过订单和入库，也不证明三步必经。

## 9. 基础量、公式与完整取值

### 9.1 绑定与表达式

`SourceBinding`由`materialRef/useRef+scope+expression+factIndices`定位；已保存语法声明身份仅供程序做唯一对应，不再要求模型填写。同名不同方法／页面／对象实例不能连；绑定可定位不证明业务同义。量有`selfBindingRefs`与`directInputBindings`，自己的输出变量不能混作直接输入。

公式用有序`ExpressionNode(operator, operands, resultBindingRef?, conditionRefs)`表示常量、绑定、量引用和子表达式。区分ADD/SUBTRACT/MULTIPLY/DIVIDE/ABS/SUM/ROUND/CONVERT/COALESCE等；不把所有数值操作压成二元。比较谓词GT/EQ等与数值式分开，THROW/REJECT是规则动作。变量/常量和操作数个数/顺序由Schema与后置校验核对；复杂不支持的表达式保留完整原文、UNKNOWN_OPERATOR和限制，不臆测。

示例：订金校验`a+b>limit`的ADD直接输入为a、b；limit只属GT的比较另一端，不能列成第三个加法输入。`abs(sum(each_amount))`不等于`sum(abs(each_amount))`。格式化、除100、fixed2、转数值及null回退保持顺序；付款`0-input`是变号，输入负时输出可正，不写成“必为负”。

### 9.2 按完整实现识别业务量，按事实与阶段总结

新目标不向模型派发全量`valueReadingTasks`。模型在同一次响应中沿完整实现检查实际业务量：声明／初值→直接输入及上游→条件赋值／聚合／换算→后续覆盖→返回／比较／表单／保存／显示出口；继续登记本范围有依据的新量和事实，不追加调用。技术下标或某个位置被索引不自动构成业务任务。

目标合同删除`locationReviews`，不再要求每个输入位置恰一解释。模型对实际报告的业务量用facts、conditions、sourceBindings及valueStages说明赋值／累计／覆盖／出口；不按每个原句重新生成另一套必答表。新事实由原文选择定位，不编位置ID。

每正式measure仍恰一`valueSummary`：`quantityRef/sourceFactIndices/stageRefs/staticStatus/staticGaps/runtimeUnknowns/summary`。程序从已报告基础量、stage、binding、condition的facts→selection→span生成反向出处，不再消费locationReviews或effectLocationRefs；不能确认的分类保留unclassified。派生结果位于`OntologyValidationReport`／来源投影包装层，不回写原答，不补造事实，也不声称覆盖这个量在全仓库的全部位置。COMPLETE必须有出口依据，PARTIAL可保留未闭合出口并说明staticGaps。

`staticStatus=COMPLETE_WITHIN_PROVIDED_SCOPE/PARTIAL`只是待核自评。`staticGaps`记录缺正文/绑定未定/语义未明，`runtimeUnknowns`记录实际输入/配置/数据库值未知。运行开关未知不免除已给静态if/else规则识别。原文不全不能报静态完整；90位置已回应也不能证明剩余正文没有遗漏。

### 9.3 阶段量不能混写

`ValueStage`最低包含`bindingRef, owner/use, executionContext, applicableConditions, assignment/effect refs, observationKind`。同一表单字段不同阶段可作为一个量的多个明确stage；局部变量与表单字段不能共用一个selfBinding，须独立量或明确有向赋值关系。不要为阶段值新建业务实体。

例：优惠后100、订金20时，局部计算80→写表单80→配置回调开启时表单0、旧表单80转欠款（假设期间无其他编辑）。最后局部变量仍80。S129与S134是不同实现/用途，不能拼成一次已发生运行。

### 9.4 条件偏序替代裸先行清单

新目标把必要`orderingClaims`置于根，以实际报告的量／规则作subject，用`fromFactIndex/toFactIndex/relation/guardConditionRef/basisFactIndices/iterationBoundary`表达局部偏序，不再用输入位置端点或每位置嵌套。v3枚举为`SEQUENCE/BRANCH_ALTERNATIVE/ASYNC_SCHEDULES/LOOP_CARRIED/UNKNOWN`，旧`SEQUENCE_WITHIN_GUARD`仅用于v1读取。互斥无先后边，异步安排不证明完成全序，跨迭代不进同次DAG，UNKNOWN不证明顺序。无附加条件的有依据直线顺序可用null guard；有条件端点须保留完整真实条件，不能用null消除可选性。上下文从事实材料／use及stage核对，静态短身份相同不证明同一次运行；精确字段见[响应合同](source-first-response-contract.md)。

程序核对ID、方向、自环/同上下文无环、guard引用、分支归属；已有语法能判定可选分支时，拒绝把它标无条件必经。语法不足则`CONTROL_SUPPORT_INSUFFICIENT`待审，不另建通用CFG/别名/并发分析器，不因“图无环”认可时序。循环前次迭代不塞进普通无环序列；异步只证明安排/回调内顺序，不能按源码位置给并发结果强排序。

分支汇合只要求适用路径自己的先行位置；显式保留else/默认、零次循环、early return/throw、跳过可选分支。V11三个反例必须拒绝：累计不必经过可选税重算；安排回调不必扣过订金；优惠后量可使用默认0优惠额而不经过非零分支。可选步骤“若发生则在前”不等于“后一步必须先发生它”。语义正确仍需要fixture/审阅，不能由局部DAG自动证明。

### 9.5 可比量与派生指标

`quantityComparisons`只能来自有证据的比较/交接场景；两量分别定位业务含义、角色、对象范围、粒度、单位和时间。相似SQL不合并当前办理量与累计完成量。对difference和ratio分别记录`EXISTING_IMPLEMENTATION/ANALYSIS_PROPOSAL/NOT_APPLICABLE/INSUFFICIENT_EVIDENCE`、理由、条件、准确metricRef或null。

同源单、同商品、可比单位才可提出原量−累计办理量及累计办理量÷原量；零分母、空值、超量/负差额、可能超100%、单位换算条件单列。它们不能替代状态算法，也不能冒充系统已有报表。只枚举有业务场景的比较，不遍历全部数值字段组合。程序模板可生成**隔离候选**，但只有本轮模型已有可比量判断且验收支持时才形成识别定义，不为模板再加一轮。

采购验收必须分开整单`SUM(oper_number)`与来源明细`SUM(basic_number)`、原量/当前量/累计量、来源明细ID/类型过滤/排除当前/反换算；两个场景的差额比例各自独立。维度的warehouse不能从“入库有关”自动推广到未按仓库统计的整单查询。

## 10. 跨包、跨轮及不同本体类别的关联

### 10.1 一次结果内

十类均使用typed ref：实体←标识/属性，关系→两实体/候选，动作→对象/规则，过程→动作/交接/转移，维度→对象/属性/关系，量→对象/维度/绑定，指标→量/表达式/维度。用法和条件跟随每个定义，不只保留在顶层文字。完整性校验对每条边检查类别、owner、存在与允许范围。

### 10.2 两包联合输入与对应

包对输入：去重后的两包完整材料、必要恢复和缺口、**两份完整首轮真实结果**、验证状态、五字段typed prior目录（ref/taskRef/category/localId/side），以及两份首轮材料ref到本次材料ref的可逆映射。字典/目录不能替代完整首轮正文；输入字节只计算真实出现一次的内容。

`correspondences`分别记录`SAME_BUSINESS_TYPE/DIFFERENT_BUSINESS_TYPE/UNKNOWN`，左右object ref严格来自各自首轮objectTypes允许集；保留条件、依据和差异。具体类型同型不等于实例相同。实例级引用只在关系中据字段传递/保存/查询机制记录，缺唯一性/运行事实不宣称同一实例。

次轮可：确认/否定技术关联；补充新定义；复用已有定义；说明跨对象场景；提出对首轮的精准修订。不能只重写一段正确文字而让错误旧定义仍有效。

### 10.3 修订与汇总

amendments保留targetTaskScopedRef、operation、replacementRecordRef、reason、factIndices、dependentRefActions。v5内嵌观察、实体及sourceLinks共同由整个readingItemResults拥有，只能对父记录完整REPLACE／RETRACT；facts及其原句由整个事实记录拥有。其他全局定义保留原修订约束。真实typed引用区分类别、任务、路径；当前输入映射不混为prior身份。原答不覆盖，具体依赖按实际类别显式REDIRECT或QUARANTINE，完整规则见[v5合同§8](source-first-response-v5-design.md#8-包对与唯一修订拥有者)。

类型/业务端点改变用完整替代定义，不任意JSON Patch。dependentRefActions仅允许对实际入边提出typed REDIRECT或QUARANTINE；程序从封闭引用表重新计算受影响依赖并核对，不能让模型发明任意恢复图、伪造依赖或漏掉受影响引用。每个受影响依赖明确转向或隔离，不能仅修名称。原首轮不覆盖，形成effective视图和修订来源。局部记录替换仍须重新验证候选映射、量总结、事实／阶段／顺序依赖闭合，不再要求全位置回应，不得用撤回绕过必需业务处置。

汇总器只做：

1. 按task/category/localId建立确定性catalogId和原始映射；精确相同、同来源/用途/条件/口径的重复定义可复用，保留全部证据。
2. 应用通过合同和语义准入的明确对应/修订。SAME_BUSINESS_TYPE仅在同适用范围、明确等价且无冲突时建立类型等价类；有条件边不做无条件传递。
3. A-B、B-C对应冲突或多个不同修订时保留冲突，不按最后写入覆盖。不把两个pair合成一个新的未经模型阅读的长流程。
4. 不做基于名称/表名/文本相似度的语义合并；没有显式同型依据时保留两定义和unknown link。已知重复可显示“待同型核对”，不偷偷新增全局模型归并轮。
5. 关系/规则/量/指标使用重定向后的确定catalog refs；修改导致依赖失效时整个依赖闭包隔离。结论附条件、来源和revision lineage，不生成新事实。

两条采购类型关系可形成可读链；流程仍须有顺序/交接依据。类型路径、可选关系、重复分批、同实例路径和三步必经分别表达，不能由画图自动升级。

## 11. 校验、验收与准入

`OntologyValidationReport`分层保存`layer/status/issues[{code,targetRef,sourceRefs,expected,actual,severity}]`，不能只有一个通过率。

| 层 | 程序能确定什么 | 不能替代什么 |
| --- | --- | --- |
| 来源/静态保真 | basis、原文、XML闭包、用途/候选/短ref闭合、实际请求纳入项 | 全仓运行行为和业务完整性 |
| JSON/Schema | 类型、枚举、必填、null条件、禁止额外键、局部ID唯一 | 内容真实具体 |
| 输入用途与业务记录闭合 | 每个输入阅读项恰一处置、角色候选归属／定义／具体端点闭合，每正式量恰一总结；v3无技术位置全覆盖门禁 | 伪具体或排除合理性、索引未登记语义无遗漏、所有数值都应成为量 |
| 引用与结构 | task/category/side/owner、操作数、映射/修订依赖、阶段字段、guard存在/局部约束 | 同类合法ID指对业务量、真实先后 |
| 原文对应 | 连续引文存在、精确范围与选择消歧 | 引文支持该条断言 |
| 语义支持与完整 | fixture/人工审查的具体断言、类型、作用范围、量口径、条件、阶段及修订 | 一次样例外推所有仓库/模型 |

硬合同失败为`INVALID_CONTRACT`，保留原答/诊断，不能作为有效首轮或正式结果；Provider未完整返回不解析成空成功。合同通过但语义未经审查为`CANDIDATE_UNREVIEWED`；明确缺口为`PARTIAL_SUPPORTED`；错误断言为`REJECTED_SEMANTICS`；只有**明确范围、版本和证据**的准入审查可设`ACCEPTED_WITHIN_SCOPE`。模型自报不能写这些准入状态。

新设计不伪造一个能自动判断任意中文蕴含的Java校验器。生产默认发布可查候选/coverage，不把未知审查状态显示为已验收本体；正式接受目录必须有对应的`OntologyAdmissionDecision`（原文审查或既有用户认可结论，精确指向实际响应摘要、范围及合同版本），零额外LLM。fixture判定只接受该冻结测试范围，不能据测试通过自动认可新生产回答。局部接受需依赖闭包也接受，不能只摘正确句子掩盖失败批次。这里是结果验收元数据，不新增逐请求弹窗或运行许可流程。

完整运行至少区分`executionComplete/contractComplete/requiredScopeComplete/semanticReviewState/publicationState`。某包对修正成功不使首轮原答自动合格；有效视图显示修订，原始状态保留。全批次缺口、筛选未查包对和解析器限制始终可见。详细门禁和冻结70项语义清单见[acceptance.md](acceptance.md)。

## 12. 模型调用、容量、并发和失败

请求由`StructuredModelRequest`承载taskkind/instructions/实际JSON/outputSchema/output limit。既有路由`ontologySingleEntry/ontologyEntryPair`在配置、taskkind、Provider、private store、journal和capacity处显式注册，不借Activity阶段／retry。现行实现合同为v1；新目标使用`ontology-profile-v3`与私有冻结bundle，具体input／response／prompt／publication版本见[补充设计§12](source-first-supplement.md)，并同步[模型执行owner](../model-job-execution.md)。旧配置／已排队任务不静默改绑，不改变公共五方法或用户配置结构。

固定profile：一个任务一个上层请求，`maxAttempts=1`；无导航/补读模型、独立review、修复、润色、第三轮或自动换模型/账户/服务。复用已有pool全局+Provider/account并发，同任务无阶段循环。本版选择明确的**轮间屏障**：Step06全部任务有终态并安装首轮checkpoint后，显式Step07重开它执行可用包对；不增加跨step流式调度架构。总时长与单次延迟分别报告。

`CapacityMeasurement`在派发前对**最终序列化请求**计量：prompt、材料、实际首轮结果、目录、输出Schema；分别保存`requestUtf8Bytes/schemaUtf8Bytes/combinedInputUtf8Bytes/providerEnvelopeKnownBytes/unknownOverhead/declaredOutputReserve/actualResponseUtf8Bytes`。防止Schema已在request中又加一次。1 MB=1,000,000字节；UTF-8 MB不是模型窗口单位。Provider有实际tokenizer/窗口能力时按其真实合同预检；仅UTF8_BYTE_ESTIMATE不能宣称精确tokens或兼容所有模型。

首轮派发前测全体首轮请求；次轮依赖真实首轮结果，完成后再测全体实际可派发包对。输出空间独立预留，实际回答不能代替未来上限。超容量标`CAPACITY_BLOCKED`，保存实际大小/模型声明限制和缺口；不截正文/首轮结果、不自动切slice。后续如要拆包须另改设计和调用上限，不能隐入本profile。

历史测量仅作回归：采购阅读0.405752 MB；联合阅读0.608407 MB（不含首轮/prompt/schema）；V4实发最大单包0.452460 MB、包对0.892656 MB；含本次实际回答最大包对0.947213 MB。V11局部一次输入0.509282 MB、回答0.083895 MB。全系统最大值仍须全清单实际投影和首轮后测量，51包XML线索、全部1,011对未完成重打包；不能用原始JSON大小/局部样例宣称系统上限。

保存STARTED后调用，原答/错误即时保存；不确定STARTED不得自动重放。**Provider原答捕获已实现**：`CodexSubscriptionStructuredProvider`在解析/canonicalize前通知raw观察者；本体执行器写入私有job记录，canonical业务JSON另存。真实配置入口直接绑定此Provider，避免旧日志包装丢失raw回调。保留的是Provider实际可见回答UTF-8，不承诺不可见服务端wire字节。其它Provider按能力披露；超过保留上限标CAPTURE_TRUNCATED并记录已知长度，不以截断数据作有效结果。成功、非法JSON和超预算有直接回归，历史缺raw不补造。

上层planned/started/completed/blocked/failed/reused与底层provider transport sampling/reconnect/fallback分别记账；上层一次不能冒充底层一次。V5有底层重连，不能沿用“所有实验零后端重试”。不额外构建网络恢复框架。

局部容量/合同/语义失败保留本任务、阻断不合法依赖，其他独立任务继续；共享来源/配置/认证故障停止该故障域新派发，已开始合法任务排空保存。现有`BoundedModelJobExecutor`遇job抛异常会停止新派发，因此本体job内部须将本地失败捕获为正常返回的`OntologyJobOutcome`，只有共享fatal向pool抛出；不改全局pool既有含义。人工明确创建新batch才能重新尝试失败范围；精确成功复用需source basis、scope、prompt、schema、profile、request、两首轮、model/effort/provider/account/service全部匹配，不能只比entryId。原批次/不确定任务不覆盖，不重扫源码。

## 13. 保存、重开、展示与版本

复用`PrivateModelJobResultStore`和canonical store的机制，新增本体专属schema/白名单/精确reader，而非复用既有reviewed-process完成判据。当前已注册v1产物照原合同读取；下表是本版**待实现的新目标**，版本归属统一见[补充设计§12](source-first-supplement.md#12-保存版本与精确复用)。仓库policy-set仍按artifactType/schemaVersion严格排序，由既有CLI loader生成canonical registry：

| 归属 | 目标内容/版本 |
| --- | --- |
| Step06新本体kind | `ontology-task-manifest.json`（manifest-v1）、`ontology-single-results.jsonl`（round-result-v5）、`ontology-single-coverage.json`（coverage-v1，未改变语义时沿用） |
| Step07新本体kind | `ontology-catalog.json`（catalog-v5）、`ontology-pair-results.jsonl`（round-result-v5）、`ontology-coverage.json`（coverage-v1，未改变语义时沿用）、`ontology-source-map.jsonl`（source-map-v5）、`ontology-admission.json`（admission-v5） |
| 私有job记录 | job-outcome-v5、input-v2／response-v5／profile-v5及source-first-v4提示身份；实际request、输入readingItems和原始来源登记、原始键结果及独立私有projection-v2、short-ref map、hydration、capacity、raw response、分层validation、失败、准确fingerprint；复用已有不可变存储布局 |
| artifact按需派生的展示 | `ONTOLOGY_VIEW_MARKDOWN/ONTOLOGY_VIEW_HTML`、其中三张图；由上述同一catalog及有效修订视图确定性生成，不另保存一套事实 |

已实现canonical地址为Step06 `FLOW_INTERPRETATION/12/ontology-single-recognizer`和Step07 `REPOSITORY_KNOWLEDGE/6/ontology-catalog-publisher`，当前producer均v1，当前source-map/admission为`ontology-source-map-v1/ontology-admission-v1`；这些是既有实现事实，不表示上表v5目标已接入。新版本仍在现有`AnalysisStepModuleAddress`注册，按补充设计统一迁移writer／reader／policy／receipt，不新增步骤或公共方法。类型分别以`FLOW_INTERPRETATION_ONTOLOGY_*`、`REPOSITORY_KNOWLEDGE_ONTOLOGY_*`限定，不占用历史M11/Process schema身份。receipt登记准确文件/schema集合，私有raw/job不混入公共payload。普通catalog和coverage文件数固定，不为每个task新造公共文件树。

新请求v7顶层固定为`schemaVersion/requestKind/ontologyInputs/selectedSourceBasis`；输出v11顶层固定为`schemaVersion/ontologyOutput`，旧业务checkpoint字段不进入本体输出分支。显式互斥，无旧M11占位。

新增`analysis-run-output-v11`的互斥`ONTOLOGY_SINGLE/ONTOLOGY_CATALOG`输出分支，保存Step05/manifest/首轮/包对checkpoint及明确完成状态；当前v8技术结果和旧v3—v7按原schema读。`analysis-run-state-v1`生命周期不增加模型状态别名，细分本体状态保存在本体输出。source/material owner与模型输出owner分开，旧记录不补写。重开必须核对receipt/schema/文件白名单/sourceMap/refs/admission摘要/确定性render，同一输入结果可重复。

本体查询给现有`BusinessOutputArtifactKey`增加版本明确的本体键，由`artifact(ArtifactQuery)`派发`OntologyArtifactReader`读取/派生，保持path-free/maxBytes及限定kind。当前公共`render(String)`只允许Step08报告，`RenderedDocumentReference`也固定报告地址；**本版不改它的返回合同，不借它伪造本体文档**。本体Renderer是内部确定性实现，HTML/Markdown通过本体artifact键获取；未来若泛化公共render必须另定版本，不属于本次目标。

候选和已接受视图各有清楚状态；无效响应仅私有诊断/失败展示，不进入业务图。候选图若提供需显式选择并标未验收，不能看起来像正式结论。图上的条件/可选性/unknown/derived性质不可省略；程序排版不添实体、关系、必经步骤、岗位或指标。来源可展开到确切use/material/span，不以相同表路径替代单项依据。

参考HTML中的本体部分是展示目标；前四节人工讲解、100/60/40例值不要求模型自动复原，不当业务运行事实。现有HTML是演示，不是正式runtime reader。root设计/HTML在本轮增加技术设计导航，技术合同以本页及其owner为准。

## 14. 当前验收结论和交付门槛

| 实验结论 | 可以沉淀什么 | 不可以宣称什么 |
| --- | --- | --- |
| 原实验/V3/V4：提示词、Schema、两轮可在有限样例执行 | 两轮合同、完整材料、类别/引用/容量实测与语义分层 | 全量1,350请求已完成；目标HTML全识别成功 |
| V6/V7：逐用途11/11仍泛化、当前量误当累计 | 用途覆盖必须连接具体定义，量角色另验 | 逐项回应=识别成功 |
| V8：三个采购实体与两具体关系独立生成 | candidate→assessment→definition→relation闭合，复用同一个订单类型 | 引用/公式都正确；模型以后绝不泛化 |
| V9：局部式/旧引文改善，上游税与后续覆盖漏读 | 绑定、计算/比较/规则分开；完整前后读任务 | 15变量回应=完整取值 |
| V10：更复杂多层trace仍漏读并增引用错 | 删除模型维护多套双向图；静态/运行未知分开 | 全部LOCAL_ONLY能免除静态分支识别 |
| V11：主要税/配置遗漏补出；5引用错、旧断言退化、假前置、阶段混写 | 位置导航、单向引用、guarded偏序、阶段量、证据支持性门禁 | 90/90、25自报COMPLETE、无环=整体通过 |

V9—V11读取V8实体定义而非重新生成，不能称连续验证“实体问题永久解决”。V11完整结果为PARTIAL_NOT_ACCEPTED；新guarded偏序/阶段合同是针对暴露缺陷的**待实现、待复测**设计，不是又一次已通过实验。

实现完成门槛：纯程序合同测试→正式CLI/store/Provider fake的两轮离线贯通→冻结材料的语义验收→明确范围的真实模型复测→全量容量与运行验收分别报告。单元测试不证明LLM语义正确，真实样例不证明全仓稳定。每项修改的直接测试及旧设计删除边界见[实施计划](../../plans/evidence-ontology-framework-implementation.md)、[纠错清单](corrections.md)；本次实施与复测见[验收报告](verification-20261016.md)。25项backlog中17项有限直接验证关闭，8项因输入保真、Schema真实兼容、语义或全量范围不足保留；不把关闭数解释为识别准确率。原设计交付记录保留为历史范围。

正式出版的文件列表按canonical store的UTF-8文件名顺序安装。JSON业务内容先交给出版封装统一添加artifactType／artifactId；模型原答不含这些存储字段。现行v1量的位置反向目录收录其已引用证据、逐位置成员关联和声明的取值阶段；新v3只从本量的facts→evidenceSelections→原文span及stage派生目录，不再消费逐位置成员表，两版均不把其他材料的同名变量自动并入。

`repository-run-config-v5`通过现有CLI进入本体分支，配置根字段为`schemaVersion,paths,policies,source,ontology,modelJobs`。四份policy分别用于证据、技术材料、冻结源码和本体输出；不把不同生产者的controls强制设成相同。排队前冻结私有`model-job-execution-config-v6`并将其内容摘要写入v7请求；执行前比较当前配置、清单和上游，再创建Provider。start／inspect／artifact不创建Provider。局部样本全部终态、合同通过和全清单范围完成分别记录，不能互相替代。该配置入口、冻结队列和Provider透传已实现并直接验证；真实复测失败及边界见[报告](verification-20261016.md)。

技术导航精简保持完整正文与已保存范围：数值变量按语句登记候选，同一变量在已识别初始化／计算之后的读取仍保留；纯ID查询不因参数为整数而单独扩展取值任务。提供的引用允许集集中在Schema的`$defs`，使用处通过`$ref`引用；空目录继续使用原有字段／空数组约束。业务页面名称、实参及请求分支属于保留材料，诊断和重复语法树留私有sourceMap。
跨包无条件同型关系先检查整个连通组：若同一组内另有明确异型结论，则保留各自原定义并隔离该组相互矛盾的对应关系，不任意选部分合并；有条件关系不自动参与无条件传递。
