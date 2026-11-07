# 当前业务视图：分项采用、字段投影与图同步的薄整改设计和验证计划

状态：**五文件有限实施、正式发布／独立重开／实际HTML已验收。未证父归属、旧关系同一性及性能义务仍保留。** 当前进度归`progress/current-view-binding-implementation-20261031.md`。本文承接[两层推导设计第十一节](../modules/evidence-ontology/business-view-derivation.md#十一两层分离独立语义交接与按需证据实施合同与验收边界)，只修该有限交付的三个交接缺口，不恢复更早的大范围实施计划。

## 一、目标、边界和已证实根因

目标：在保住首版本体、四条真实修复及全部来源的前提下，让**独立可采用的端点对应进入视图，关系字段完整呈现，采用结果同步进入实际图与场景**。父归属、旧关系同一性没有证明时，仅保留该项，不拦独立正确结果。

固定边界：复用已签发v11和已有Luna原答／审阅，不重做SEAL、不重跑395、不重跑分析器、不新增模型调用；不按名称／共表合并、不开放全局SAME、不手填业务结论。公共Agent、八步骤、CLI命令、模型提示与响应Schema、既定v6模板保持。正式准入仍为WITHHELD，显示采用不等于原记录正式准入。

### 实际问题与修改理由

| 实际问题 | 现有证据／代码事实 | 本轮改变及其作用 |
| --- | --- | --- |
| 新对应提案没有消费者 | Runtime写PROPOSAL_NOT_APPLIED，Import也只接受该状态；正常派生不消费其端点／父绑定 | 保留旧提案原状态，另存有限采用计划；分项选择提案，避免把“模型提出”当“已采用” |
| 三项库存父绑定证据过宽 | 查询固定subType=调拨；旧父定义要求type=出库且subType=调拨。Luna给出了父绑定，但未证明后一个条件 | 父归属独立验证。商品／仓库目标定义对应可独立判断；不能因父归属未过而一起停，也不能借目标对应反推父归属 |
| 四关系字段在导出时消失 | 原件connections含holderField／holderRef／targetIdentityField／targetRef，两种方向含fromRef／toRef；Publisher旧白名单丢掉这些键 | 新版在已知typed位置保留六字段，机械适配既定模板需要的source／target；不让模型重新写字段 |
| 目录有新记录，主图没有新边 | 当前派生追加四关系／九依赖，但沿用旧overviewGraph／scopes／scenarios；实际graph没有current命名空间节点或边 | 在同一DerivedView内由采用后的准确引用同步生成图、成员及展示引用，不在HTML里补图 |
| 旧验证没有发现字段缺失 | 38项主要对照旧v6；四关系比较又使用相同有损公开投影，能够同时丢字段而比较通过 | 新增从真实私有原件直接断言公开字段／实际详情的检查，不能只比较Publisher自己的期望投影 |

这些事实见[实际交付回执](../reviews/evidence-ontology-separated-handoff-delivery-20261031.md)、[G0有限审阅](../reviews/evidence-ontology-separated-handoff-g0-20261031.md#有限对应审阅的范围与回执)及原件。当前图保住了旧正确内容，但不等于新旧全部统一；本文不将该现状改写成已经采用。

## 二、真实输入与三种分离决定

输入只从实际publication、已冻结配置和原答引用读取；v6 HTML仅用于验收，不能作为推导数据。既有输入：

- v11语义交接：`analysis-run:e531a9a7f23a90e2a19f8876503d655c4a14f9e1b0453da96fa2ca66502fc255`，准确引用见[semantic-handoff-reference.json](../../.workspace/ontology-separated-handoff-implementation-20261031/formal/semantic-handoff-reference.json)。
- 唯一已授权对应审阅的[真实原答](../../.workspace/ontology-separated-handoff-implementation-20261031/review-call/raw-response.bin)、已核来源及其作者／指纹／SHA；不发第二次审阅。
- 当前v12实际结果及[HTML](../../.workspace/ontology-separated-handoff-implementation-20261031/delivery/business-ontology-separated-formal-20261031.html)，作为前后对照，不作为新业务答案。
- 四条受保护记录的完整私有payload及原PATCH／出处；395范围、账本333/495及稳定三次额度保持。

每条关系的决定分开保存和应用：

| 决定面向 | 输入 | 能改变什么 | 不能由它推导什么 |
| --- | --- | --- | --- |
| ENDPOINT_DEFINITION | 当前关系、FROM或TO端点、已有提案位置、准确旧定义和证据 | 仅本目标端点的视图定义对应 | 不产生全局实体别名；不证明明细属于某主单或旧关系同一 |
| CONTENT_PARENT | 内容端点、原父／目标父、明确来源与适用条件 | 该内容面向在本用途下的父归属；可据此折叠图端点 | 不改变原行身份、不丢商品／仓库／来源行联系，不因名字相似建立归属 |
| RELATION_IDENTITY | 两条关系、字段路径、角色、用途、条件及动作 | 本轮只登记DEFER或REJECT，保留是否相同的结论 | 本轮不新增APPLY消重，不把同端点／同字段当同一业务关系 |

每项处置为APPLY／DEFER／REJECT。APPLY仅作用于派生视图；旧raw、原定义／关系、原candidate/adopted状态和PROPOSAL_NOT_APPLIED保持。未明确选择的提案默认DEFER。两端都可以映射到同一仓库类型，调出与调入角色、字段和关系地址仍分开；类型对应不表示运行时两个仓库实例相同。

### 父归属的有限核对

先复用现有同源页面／请求／调用及SQL索引，定向核对缺少的范围条件；只取已登记冻结材料，不扫描全仓或新增补读系统。程序只执行已有可核的结构事实或已审决定，不建设通用条件推理器，不从一段中文自动证明范围包含。

若仍不能证明新用途满足旧父约束，CONTENT_PARENT保持DEFER。可以保留当前内容及其查询用途，独立采用有据的商品／仓库目标对应；**不得改SQL、放宽旧定义，或把所有查询结果都挂到旧出库主单。** 本轮不承诺零模型解决所有父归属。

## 三、采用计划与可信交接

新增一个小型`ontology-current-view-adoption-plan-v1`。这是显式采用输入，不是模型新答，不接受自报verified:true。完整规范计划保存一次，正式catalog仅放摘要及处置计数；旧提案及前像仍从v11定位。

计划至少包含：

- 准确handoffCheckpoint、原对应审阅outcome SHA及规则版本。
- 每项decisionId、targetRecordRef及expectedRecordSha256；当前端点槽位；facet和disposition。
- 原提案的准确proposalPointer；目标定义／父内容引用及其前像SHA；适用用途引用和已有evidenceRefs。
- 选择来源与审定理由引用；不能让执行器凭字段名字制造采用结论。

前像摘要用规范JSON；原文件物理SHA另命名，不能混用。start经现有冻结配置保存计划规范正文、原文件摘要及准确引用；execute核实实际选定文件与冻结内容。正式私有log/source-map保存规范计划及来源绑定，fresh Reader不依赖一个可以随意修改的外部计划路径。

实施前先产出可审的采用清单：哪些已有提案拟APPLY、证据是什么、哪些DEFER。**批准实现本文不等于自动接受全部模型提案。** 结构、出处、前像、范围校验通过也不等于程序证明全部业务含义；需要新语义判断而无现成结论者保留DEFER，不发模型。

只接受已登记的有限提案位置和类型化引用，不引入通用JSON Patch或任意指针写入。错前像、错目标、未知位置、条件冲突时只拒绝该决定及其真实依赖；共享来源／交接漂移则停止受影响范围。未受影响的正确兄弟保持。

**实施接线明确项：** 为防调用者把一项正确提案套到另一条关系，计划另引用原审阅input。只核已签inventory所绑定的原声明（本例约2MB元数据）与其中一个小JSON（本例668KB），验证targetKey→currentRecord.key／currentRelationRef，再检查当前前像及提案位置。按既有受控路径／长度／SHA规则读取，不核其他3654项原件或恢复旧链。完整出处声明仅进私有采用计划，公开catalog只有摘要；不把清单字节认证当成语义审定。

## 四、字段投影与同一业务视图

### 四关系字段：原件到实际详情

新公开投影只在明确位置保留六键：connections内的holderField／holderRef／targetIdentityField／targetRef，以及referenceDirection、businessDirection内的fromRef／toRef。不要全局放行任意字段，也不能公开私有路径、完整raw或源码。

再用准确端点定义机械生成既有模板的连接列：source＝持有端点的显示名称＋holderField，target＝目标定义的显示名称＋targetIdentityField；名称只用于文字显示，身份与绑定仍用准确ref。同一条记录同时保typed端点及模板列；条件、动作和结果直接来自原答或已审决定，不补想象内容。两种方向分别保留，不用顶层图方向覆盖引用方向。

真实夹具的独立断言必须检查billId、material_id、depot_id、another_depot_id到各自id，且billId不能被last_debt替代。上述名称只用于夹具，不能成为框架代码分支。旧v12的公开算法保持原样，不能为修新版而让旧Reader重算结果发生变化。

### 采用必须更新所有实际消费者

Import从一次已核输入形成一个DerivedView，统一更新：

1. effectiveCatalog的objects／relations／records及完整内容、属性、字段说明。
2. presentationData.normalizedRecords及其实际成员／来源映射；保已有23条增量与36见证。
3. overviewGraph的nodes／edges／nodeMappings／角色及路径；同端点不同角色、动作或条件的边各保地址。
4. scopes的members／objects／records／view，以及scenarios的objects／relations／steps／view；只加入该采用决定范围内的成员，不因为两个对象同场出现就造边。

父归属APPLY时，明细收进准确主单，图边可折叠到主单，但保实际引用端点、intermediateRefs、行身份、商品／仓库及路径。父归属DEFER时，不强接旧主单；已有字段关系可以在原查询用途范围按实际内容端点展示，不计为新增独立主本体，不借显示变换声称父归属已证。

端点定义采用只让该端点复用已有定义，不删除原候选及未映射用途。旧关系同一性未采用时，保旧／新记录与用途差异，不按名称消重；必要的并行边保留。HTML、Markdown和查询消费同一视图，不另维护网页专用数据。

## 五、最少文件与版本

路径相对`src/main/java/org/sourceanalysis/app/`。**五个生产文件必改；测试及实际policy/config另计。** 不因发现其他Backlog顺手扩大。

| 文件 | 最少修改 |
| --- | --- |
| analysis/knowledge/OntologyBusinessViewImport.java | 核有限采用计划，分项应用和处置；更新同一DerivedView的目录／图／范围；增加新版fresh重算，保旧算法 |
| adapter/cli/OntologyConfiguredRuntime.java | 解析和冻结新小计划／摘要；将已签v11和采用计划交给现有回调；零任务、拒绝Provider，保早分派与档案门 |
| analysis/knowledge/OntologyCatalogPublisher.java | 新版六键投影及模板列，私有采用计划与成员来源；准确五文件发布，旧v12投影不变 |
| runtime/OntologyArtifactReader.java | 新producer早分派、独立重开并重放同一计划；校验保存视图与公开结果，不恢复旧链 |
| artifact/AtomicCanonicalPublicationEngine.java | 新producer、五文件inventory及schema的准确组合准入；旧组合保持 |

`OntologyRetainedViewProjection`仅在必须复用其已存在typed改写助手时作为一个条件文件，不能放宽旧eligible；若另需修改文件，先说明实际调用缺口，不能暗增。Context、PersistedExecutor、store接口／FS、Codec、CLI main、Renderer及v6模板不作为必改项。

采用一个统一的新组合，避免原地改变旧合同：

| 范围 | 当前保持 | 本轮拟新增 |
| --- | --- | --- |
| 首版语义交接 | producer-v11／semantic-handoff family-v1 | 不变，不重新SEAL |
| 正常计划／私有配置 | refinement-plan-v10／config-v19 | refinement-plan-v11／config-v20；新增adoptionPlan文件引用＋摘要 |
| 业务派生 | recipe-v2／producer-v12／current-business-view五文件family-v1 | recipe-v3／producer-v13／current-business-view五文件family-v2 |
| 采用输入 | 无独立消费者 | ontology-current-view-adoption-plan-v1 |

新DERIVE仍tasks=[]、沿既有profile；五文件名称和module#6地址不变。新增的是版本分派，不增加另一套运行框架。实际output policy JSON、冻结引用、发送／保存／Reader／Atomic同步登记新family，不能只改Java常量。旧config-v19、v11、v12、原答、历史Schema和提示严格按原版本读取。

**旧依赖策略与新发布策略分开：** 新family-v2使当前output registry从34项扩为39项；旧v11 receipt仍绑定其owner frozen-v19中的准确原registry。不能用39项策略重开旧receipt，也不能放松Atomic的registry引用相等检查。Runtime复用已有`sealHistoricalOutputStore`，仅重开该owner的小型frozen-v19并核政策摘要；执行只读所声明的v11，发布仍用当前策略。查询仅路由准确的新view checkpoint与唯一旧handoff checkpoint，未知引用拒绝；HTML全档案门使用同一Reader。不得调用递归prerequisite/history恢复助手。本轮不另增store框架或执行合同版本。

**读取JSON的权限合同：** 采用计划是普通非可执行JSON；`realRegularFile`的boolean表示是否要求可执行，必须为false，另明确拒绝原文件符号链接，物理SHA和冻结规范正文仍分别核验。

## 六、薄实施顺序与输入输出

以下为**已批准实施顺序**；每项完成须有当前直接检查及正式回执，不能因表中存在就标为已实现。

| 步骤 | 输入→工作→输出 | 继续条件 | 预计有效工时 |
| --- | --- | --- | ---: |
| 冻结和分项清单 | 已签v11／四修复／原提案→列每项APPLY或DEFER及依据→小型采用计划、保护清单 | 不预填新业务答案；父归属无证默认DEFER | 0.5—1小时 |
| 字段与分项派生 | 原件及采用清单→先写失败用例、最小Import／Publisher修改→完整字段与同一视图 | 独立端点不被父归属阻断；实际模板列完整 | 2—3小时 |
| 正式版本接线 | 新计划／recipe→Runtime、Reader、Atomic同步→新版本可冻结／发布／fresh重算 | 旧v12仍按原字节重开；新来源／摘要漂移拒绝 | 1.5—2.5小时 |
| 正式三命令及交付 | 已签v11＋冻结计划→start、execute、独立artifact→实际HTML、守恒及性能回执 | Provider启动0；来源、图、实际详情通过；保留未证项 | 1—1.5小时 |

合计约**5—8有效工时**，不是模型阅读时间，也不是保证时限。正式机器时间暂留10—30分钟观察窗口；已有正常execute10.709秒／artifact34.395秒只是对照，不能承诺新版相同。直接测试小进程另计；不允许重新启动32分钟级SEAL来完成本轮。

## 七、验证计划：从实际原件到实际HTML

每个代码工作单元按“直接反例失败→最小实现→通过→同步设计”；只运行直接相关selector，重型命令串行，不跑全仓suite。复用真实四PATCH及原答，不把最终HTML数据当golden输入。

### 零模型直接验证

主要扩展现有测试：`analysis/interpretation/ontology/OntologyBusinessViewImportTest.java`、`adapter/cli/OntologySeparatedBusinessViewPlanTest.java`、`artifact/CanonicalModuleArtifactStoreTest.java`。新方法为后续新增selector，不冒称已有测试。

- `appliesEndpointWithParentDeferred`：端点APPLY、父DEFER；目标定义引用生效，源内容不提升到旧父，正确关系继续保留。
- `rejectsScopeWideningAndKeepsSibling`：仅有一种范围条件不能满足另一个旧父；拒绝父绑定，独立商品／仓库绑定保持。不运行通用条件推理。
- `keepsEndpointBindingSeparateFromRelationIdentity`：端点相同但用途／条件不同，不合并旧新关系；两仓库角色不混。
- `projectsRealTypedConnectionFieldsToHtml`：期望直接取私有原件的六键及已核字段，不调用同一公开投影生成期望；实际发布dataset及模板连接列完整，四字段／两方向可检查。
- `updatesAppliedRelationsAcrossViews`：同一采用结果同时出现在目录、准确scope／scenario及graph；只存在目录而无应有图边必须失败。父DEFER不进入更窄旧业务场景。
- `reopensOldV12WithoutChangingItsProjection`：新代码仍重开实际旧v12并保持旧投影；新v13不能混用旧family。
- `rejectsChangedPlanAndReplaysCapturedPlan`：错前像／摘要／提案位置／定义／来源／权限范围拒绝；新进程使用正式存下的规范计划重放，不依赖调用者自造已核对象。
- 四修复原件、原字段／公式／操作数／正确兄弟／作者／准入状态均保持；不同数量的中性夹具也能运行，框架无四任务、395或业务名称常数。

### 正式验证：三次正常CLI，不重做迁移

沿现有`SourceAnalysisCli`，使用新config／plan：

1. `start --target ontology-refinement --refinement-plan <新plan-v11> --format json`：只冻结引用、计划及准确输入；不启动模型或旧链。
2. `execute-step --target ontology-refinement --run <start实际runId> --refinement-plan <同一新plan> --format json`：从v11派生，按新producer发布，保存真实终态、原输出和诊断。
3. **新进程** `artifact --run <同一runId> --key ONTOLOGY_VIEW_HTML --max-bytes 20000000`：Reader独立重算、核catalog／log／source-map／coverage／admission后，原字节导出单文件HTML。全档案守恒按已冻结验收开关执行，不恢复旧语义树。

不复用旧回答来冒充新模型调用；本轮本来就是零模型确定性采用／显示修复。Provider用拒绝调用实现；共享启动前后均须333/495、稳定三次账本不变。若意外需要模型，阻断并报告，不自动扩大授权。

### HTML与守恒检查

- 在实际导出的全景和有关业务页，从关系目录打开四条新关系，看到连接字段、两端、条件作用范围、动作和结果；不能只看旧图上的同名关系。
- 点击实际图中的已采用边，核relationKey、端点和字段与该记录一致。对调出／调入并行边分别验证，不能用Enter成功掩盖鼠标点错；既有模板命中问题若仍发生，单独未通过，不擅改模板。
- 单据仍可看属性和内容行；商品、仓库、来源行联系保持。父归属DEFER应明确体现在采用回执与场景范围中，不伪装已接旧主单。
- 旧v6及当前正确视图的605属性／146维度、23增量／36见证、主业务／内容／条件／公式等保持；数量只作夹具断言。允许受审采用引起的视图数量变化，必须列成员差异，不能只比总数。
- 全部四修复私有payload、raw／作者／出处摘要、失败与未采用记录及来源核验保持；新增的只是计划、视图映射和采用回执。public不泄本机路径／完整raw。
- 每次正式命令记录墙钟、峰值RSS、交接读取次数／字节和旧链恢复迹象。对照10.709秒／1.551GB及34.395秒／2.470GB；不以增堆或跳来源核验换通过，不把本轮当作既有artifact内存问题已修复。

## 八、通过标准与明确不能宣称的结果

本轮通过要求：四字段从实际原件到实际详情不丢；可独立采用的端点对应生效；父归属独立处置；采用后图／范围／目录一致；正式发布、独立重开、旧版读取及原件守恒通过，新增模型启动0。

如果父归属仍无证，合格结论应为“端点及字段已修，旧父归属仍DEFER”，不是“所有三项已经统一”。没有采用清单或缺必要语义决定时仅交付能独立完成的部分，不能用代码猜答案。自动全局SAME、全部关系消重、395全语义验收、完整算法证明及全局内存优化不在本轮。

最终交付：五文件范围的实际修改清单、有限采用／保留处置表、直接测试回执、正式三命令与新进程重开记录、程序生成HTML、原件／来源守恒、真实性能及剩余Backlog。本文的设计完成不等于这些代码或验收已经完成。

## 本计划的当前交付状态

五文件及两个直接测试已完成；最新11项JUnit、实际来源探针和正式start/execute/fresh artifact通过。运行`analysis-run:2b6943d185b21b180b57914b483d7fcb9337ccc7a258581f97cfc850be4137a0`的四关系实际点击已核，APPLY5/DEFER7；不重跑395，业务调用0。完整实物与边界由[正式回执](../reviews/evidence-ontology-current-view-binding-delivery-20261031.md)拥有。三父归属、四关系同一性、全语义和性能义务继续留Backlog；不因本计划执行完成关闭它们。
