# 正式设计的保留、修改与退役

当前机制和边界以[15项当前处置](../../reviews/evidence-ontology-experiment-production-reconciliation-20261101.md#15项差异的本轮准确处置)及[业务视图推导](business-view-derivation.md)为准；20261028矩阵保留为实施前历史。已接受的有限显示别名、具名叶说明处理、已有定义引用及后继紧凑视图已有正式消费者，但不是开放任意SAME/ISOLATE。下面Overlay/ADD/PATCH的各版本限制继续保持，不能仅放宽kind或正则，让实验结果绕过来源、前像、正确兄弟和依赖闭合。

本表是当前设计纠错入口，详细字段由[主设计](README.md)、[输入](source-first-input-contract.md)、[响应](source-first-response-contract.md)和[提示](prompts.md)拥有。过去设计原文已[按原字节保存](../../history/evidence-ontology-before-use-first-20261018/README.md)，不删除实验或改写历史失败。退役的是后续实施要求，不是说当时程序／请求从未存在。

`OntologyCorrectionDraft` 可把单个实际校验报告或保存的 use outcome 中的程序诊断投影为只读 `ontology-correction-draft-v1`。它保留诊断原字段和原答指纹，以记录目录及完整 JSON Pointer 定位具体字段；固定关系场景的矛盾只可关联同一 binding 内的 linkAssessment 和 relation，binding 本身的含糊错误保持阻断，不传播到兄弟记录。没有可用原答或诊断格式不合法时明确阻断，不返回误导性的空草案。当前 use 校验器只产生 `ERROR`，草案对其他 severity 一律拒绝；未来若增加警告类别，须明确版本化支持，不能静默忽略。此草案始终 `dispatchAllowed=false`：来源原文、原始稳定身份、预算及来源执行身份未核验时分别保留阻断状态；已保存诊断不等于语义事实或完成历史重放。调用方必须先用精确发布收据和选定任务证明保存行来源。当前业务视图没有保存可直接读取的逐任务校验报告，本轮未从该视图生成新的机械诊断草案，不能据此断言没有业务错误；不能据此编造草案或声称纠错闭环已完成。原生首次纠错的反馈、原始 BUILD 收据与预算授权仍由既有独立门控制，不因草案放行。

## 1. 原24项的当前处置

| 稳定ID | 过去问题／应保留目的 | 当前处置与正式落点 |
| --- | --- | --- |
| EO-C01 | 概念模块当实际类或虚构公共方法 | 保留：五个公共方法、八步骤；主设计§4列真实接点，当前接入与验证范围由正式验证记录 |
| EO-C02 | 339入口、材料包、Activity和单文件分母混用 | 保留：入口、用途、包对、内部任务分别计量；输入§1/6 |
| EO-C03 | 每入口／每包对一次回答视为不可变 | **修改**：局部／联合两层保留，内部L/R/C/B显式任务；撤销N+P调用上限，主设计§3 |
| EO-C04 | 技术共用直接判业务关系 | 保留筛候选；来源用途候选与技术包对分别计；输入§2 |
| EO-C05 | 登记有381项就整批追加正文 | 删除批量追加；按同冻结源必要依赖定向补，输入§3 |
| EO-C06 | 源码外再塞重复语法树／签名／返回树 | 删除重复表示；完整相关原文与各用途保留，输入§4 |
| EO-C07 | 静态SQL或已列语句替代完整动态XML | 保留相关语句和依赖；机器列值匹配只支持明确子集，输入§3 |
| EO-C08 | 有前端字段就等于实际请求链已给 | 修改：字段登记／取值／序列化补齐独立验收；不靠源码份数证明齐全 |
| EO-C09 | 用途观察、候选、具体实体相互替代 | 修改：L拥有具体定义，来源观察不造实体，R固定对应；撤销v3/v5单次全包决定链 |
| EO-C10 | 不知道全局唯一性就不能识别实体 | 保留：定位与唯一范围分开，运行实例未知不阻断类型 |
| EO-C11 | 自身变量、输入和业务角色混写 | 保留：量源、角色、阶段各自明确；响应§5 |
| EO-C12 | 计算、比较、拒绝和派生指标混为一条 | 保留分别建模；固定角色模板只产分析建议，不替状态算法 |
| EO-C13 | 全量语法位置当模型必答台账 | **删除**逐位置／逐变量回应；必要证据内联，程序编号，响应§1 |
| EO-C14 | 裸编号跨task/category拼接、多套反向目录 | 保留typed引用及程序派生反向索引；删除数字事实下标枚举义务 |
| EO-C15 | 无环／词法先后证明业务必经 | 保留条件偏序、可选／循环／异步和独立语义审阅 |
| EO-C16 | 局部变量与表单最终值混写 | 保留不同绑定、阶段、覆盖及出口；响应§5.3 |
| EO-C17 | 运行未知和静态缺口混淆 | 保留静态类型、机制、条件识别；删除要求日志／具体单号的强制条件 |
| EO-C18 | 引文存在即支持断言 | 保留连续性、归属、支持性分别验；程序不做通用语义裁判 |
| EO-C19 | 原文MB等于完整上下文／模型窗口 | 保留实际请求、Schema、完整前置、回答、字符门分别测量 |
| EO-C20 | 把新结果塞入旧Activity／Process合同 | 保留新本体合同族精确派发；复用旧执行设施，不建第二运行时 |
| EO-C21 | 失败后自动补问／换模型／修JSON | 删除隐式修复，保留原答和准确终态；新显式职责不是重试 |
| EO-C22 | 名称相似或最后写入就全局合并 | 保留精确重复、显式同型／修订及冲突；确定性展示 |
| EO-C23 | 没有消费者的复杂多层trace | 删除双向业务依赖图／全技术位置解释；只保留实际消费的记录依赖和来源映射 |
| EO-C24 | 结构／保真／语义／全仓混作一个通过 | 保留分层关闭；设计采纳不关闭正式语义／容量义务 |

## 2. 后续实验新增纠错

| ID | 原失败及根因 | 正式修改 | 为什么可行／验证边界 |
| --- | --- | --- | --- |
| EO-C25 | 一次全包识别主体并组织全流程，公共保存覆盖具体主线 | L按真实页面用途独立阅读；后续R/B引用冻结实体，不自由重建 | 实验中三个具体CURRENT保住；限制覆盖通道，不保证任意文字语义 |
| EO-C26 | 同型比较左端不明确，比成请购与订单 | 每comparison固定selectedSource与candidateCurrent，currentContext独立 | 两目标匹配实答改善；YES仍审语义 |
| EO-C27 | 两合法实体枚举仍可把当前动作挂来源 | currentDetails归属由用途固定，sourceEffects单列 | 12条当前细节有限结果支持；规则适用性另查 |
| EO-C28 | 有后台引用就声称主表保存；机器证明又让模型重复抄 | 精确WriteBinding由程序附原XML／Mapper证据；模型核字段流和分支 | 机器写绑定与正式Reader补齐已接入；事实不用模型重复生成。缺表单依赖仍阻断相应证明，原有限批次30R无合格前置；后继关系补读的有限采用见补读合同，关系语义未通过 |
| EO-C29 | 一分支引文错导致整个B132及两正确SQL调用丢失 | 查询／调用／参数／变换／分支各自有效；完整算法另验 | B132准确反例已直接验证：正确独立调用保留、坏分支隔离、完整算法不冒认通过。新有效目录依赖传播缺口EO-F04另保留开放，不声称全部依赖已闭合 |
| EO-C30 | UI字段、新增／修改校验、保存后汇总和分析口径挤一槽 | 五量族、阶段及独立可比性；分析口径不要求等于页面字段 | 五量族及12项直接检查已接入；仍需业务来源、单位及粒度证明。原有限批次33B依赖阻断；后继三场景补读已有限补齐，不视为全部B语义通过 |
| EO-C31 | AMOUNT／COUNT没有清楚语义 | 定义PHYSICAL_QUANTITY／MONETARY_AMOUNT／RECORD_COUNT等 | 消除合同歧义；不能靠改枚举证明模型已不误分 |
| EO-C32 | 所有正文保真被当依赖齐全 | 两套回执；字段登记、取值、序列化定向读取 | 缺口可定位并在调用前报告，不再全部归模型；已在既定补读场景正式使用；全清单必要依赖闭包未全验 |
| EO-C33 | 私有packet、原答、导航重复嵌入，实验和正式输入不等价 | 一份必要导航；源码和真实前置各一次；新版本差异与等价回放分开 | 可由实际请求字节验证；全清单容量仍需实测 |

## 3. 明确退役的活跃合同

以下旧文件不再拥有目标字段或提示：source-first-supplement、source-first-index-projection-correction、source-first-response-v4-design及addendum、source-first-response-v5-design/review-proposal/addendum；其入口改为退役指引，原文保存在历史清单。旧T00—T12及R0—R8计划不再是当前执行顺序。

历史实验设计、实发提示和验证报告仍保留实际版本，不删除其失败条款证据；经实验否定的要求不能因仍在历史文件就重新引入正式实现。已完成use-first、two-layer、supplement和record-loop计划保留各自执行收据；活跃规范按README、两层设计、输入/响应、提示、补读及验收合同分工，不把完成计划当下一轮规范。未通过项仍在backlog。

## 4. 第二层具名决定的确定性 overlay 内核（T04 当前实现）

`OntologyRefinementOverlay.applyWire(ObjectNode baseline, ArrayNode decisions)`是已实现的包内确定性内核：复制输入后修改，不按名称、表名或自由文本推断业务，不调用模型。后继typed `apply`、PersistedExecutor、Publisher、Reader和阅读投影已有限接通，并非仍待接线；内核本身不承担I/O或语义审定。下述T04字段约束保持，正式消费/范围见README及两层交付。

### 输入、处理与输出

- 基线是带 `key` 的目录数组（至少可含 `objects`、`properties`、`links`、`measures`、`metrics`，也可含其他同形类别）。决定共同要求非空 `decisionId`、有限 `kind`、`targetKind`、`targetKey`、非空 `basisRefs`，并以基线各记录 `sourceFacets[].basisRefs` 为实际证据注册表。未知证据、目标、类别或前像不会改动有效记录。
- 决定集接受 `SAME`、`DIFFERENT`、`PATCH_FIELDS`、`MOVE_OWNER`、`ISOLATE` 和 `ADD_RECORD`。`SAME`/`DIFFERENT` 只比较两个明确的对象，要求有按基线顺序排列的左／右端和完整 pair `before`；先检查整个 SAME 连通分量，再阻止其中受 `DIFFERENT` 约束的合并，避免由输入顺序制造传递合并。
- 有效 `SAME` 以目录中的首个对象为代表，按原目录顺序拼接全部 `sourceFacets`，并在 `refinementMappings` 保存别名到代表的可追溯映射。对象的精确嵌套 `properties[]` 也按原对象／原属性顺序完整保留；同一嵌套 property `key` 的不同原值仍作为并列变体保留，另以 `INHERITED_PROPERTY_KEY_CONFLICT` issue 明示，绝不按名称或 key 选一覆盖。原定义、事实、条件和证据面向不从代表摘要推断或删除。
- `PATCH_FIELDS` 要求完整、精确的 `before` 和同 key 的 `after`；原有 `sourceFacets`、`definition`、`facts`、`conditions`、`basisRefs` 不可借 PATCH 改写。`MOVE_OWNER` 保留既有单数 `ownerRef` 路径；也支持显式 `ownerField` 的已登记复数路径。两种路径都要求完整 `before` 和精确的 `ownerBefore`，新端点必须是目录中现存对象。复数移动以完整、有序的 `ownerBefore[]`／`ownerAfter[]` 替换指定字段，不删除同级字段、公式 operands 或其他 owner。
- `ISOLATE` 要求具名理由、精确前像与证据。它将目标及源目录中实际 typed 依赖的闭包放入 `quarantined`，每个保留记录带 `isolationReasons` 和 `quarantineProvenance`。决定中任意 `dependsOn` 声明不参与传播，因此不能隔离无关兄弟。
- `ADD_RECORD` 只可写入封闭的目录类别，且必须给出新 `targetKind`／`targetKey`、`before: null`、同 key 的完整 `after` 和已登记的 `basisRefs`；它不能覆盖基线或同批已采纳 key。新增记录保留完整 `sourceFacets`、definition、facts、conditions 及原字段；每个已登记的 typed owner、link endpoint、property ref 与 metric quantity operand 都在当时有效目录中核对。新增项按可用 typed 依赖反复排入：坏新增只拒绝自身及最终不可用的依赖项，独立的正确新增不丢失；不按名称合并。
- `ADD_RECORD` 的新增 basis 只能指向原有 source facet，或基线中由程序拥有的 `verifiedSourceReceipts`。后者每行必须正好含 `basisRef/sourceRef/quote/path/sha256/startOffsetUtf16/lengthUtf16/verification/sourceBasisKey`，使用 `CONTINUOUS_RAW_MATCH`，并在基线提供 `sourceBasisKey` 时匹配它。内核只核这份已登记元数据，不打开原文件或相信决定内伪造的 receipt；连续原文证明仍须由 Material／Reader 在此前边界生成。采纳决定本身保留在 `decisions`，拒绝带原因码留在 `rejectedDecisions`；本内核不保存或伪造新的模型 raw。
- 返回值保留基线的 schema／metadata／数组和既有 `issues`；新增或追加已采纳的 `decisions`、带原因码的 `rejectedDecisions`、隔离记录、`refinementMappings` 与更新后的 `counts`。拒绝项只进入 `rejectedDecisions`，不会让先前有效记录进入 quarantine。

### 当前受支持的 typed 引用边界

内核只读取、校验或重写下列已登记字段，且保持数组顺序：所有记录的 `ownerRef -> objects`；`measures`、`metrics`、`actions` 的 `owners[] -> objects`；`rules` 的 `appliesTo[] -> objects`；`effects` 的 `targets[] -> objects`；`links` 中的 `from`、`to -> objects` 和 `propertyRefs -> properties`；`metrics` 中按同位置 `operandKinds` 声明的 `operands -> measures|metrics`。因此金额／数量公式不能把对象当操作数。只有上述 category/field 对参与 SAME 重写、MOVE_OWNER 或隔离依赖闭包；`sourceFacets`、任意快照、`arbitraryRef`、证据原文和其他自由文本绝不做递归替换。

复数移动的 `ownerField` 不是自由字段：`owners` 只适用于 `measures`、`metrics`、`actions`，`appliesTo` 只适用于 `rules`，`targets` 只适用于 `effects`。其它类别或字段被拒绝；内核不会由模型、名称或记录形状猜测根对象或归属字段。

任意对象拆分及未登记的引用字段仍不属于这个有限内核。typed `OntologyRefinementInput`/`EffectiveCatalog`及保存/重开、发布/阅读由已接通的外层消费者拥有，不能由纯内核测试代替正式验收；T04原收据仅保留当时范围，最新范围见两层和记录闭环交付。

上述注册表描述旧T04形状，不能当成当前普通BUILD和审定ADD共用完整检查的证明。当前ADD已接受的rules／effects.owners及metric.formula.operands[].key与该表不一致；缺字段时旧检查可能跳过真正引用。AUD-15须在现有有限采用桥补准确类别、归属及操作数核对，并处理同批真实依赖；不扫描任意字符串。AUD-04的links→relations还必须保留原答地址与准确采用地址，根字段改名不能替代这些检查。详见[补读合同](reviewed-supplement-contract.md)。

**当前形状限制：** 上述内核的端点重绑和部分依赖扫描使用早期`links`字段；当前有效目录使用`relations`。新正式审定包仍只允许ADD_RECORD，所以不能仅放宽`validateDecisions`就启用SAME／ISOLATE。开放前必须用真实目录形状补端点、归属、量／指标及入边闭包的直接正反例；原历史重放与当前53补充不因此改写。具体位置与后续顺序见[代码核对清单](../../plans/evidence-ontology-code-design-reconciliation.md)。 另有当前ADD-only路径的类别不一致：审定包类别门允许links与顶层properties，内核原类追加后却不能通过EffectiveCatalog封闭根重开。此项可达失败与尚未开放SAME的重绑缺口分别记录；现有审定补充测试未覆盖这两个新增类别。

### 有限历史回放的第五阶段边界

`OntologyRefinementHistory` 是读取既有冻结实物的有限适配器，不是可扩展的
历史工作流。它只接受至少一个 `RELATION` 和至少一个 `FACET`，最多两个
`RELATION` 后接最多三个 `FACET`，因而既保留既有四阶段链，也可重放一份已
哈希绑定的第五个 FACET 纠正阶段。每一阶段仍逐一核对 schema、baseline、
result、hash、前像、来源见证与零 Provider 调用；这个上限不授权发现、重排或
追加新的历史阶段。

历史对象的 `existingRef` 为 `null` 或空字符串时，表示该对象没有可用于旧定义
目录查找的 canonical ref。回放保留该对象的完整当前字段、候选状态与 provenance，
不作旧目录查找，也不凭此断言来源已核实、语义不适用或对象无效。非空但无法解析的
`existingRef` 仍产生原有的具名未解析问题。

回放从最终冻结目录只复制 `historicalIssueDispositions`、`provenanceByRef`、
`relationEvidenceByRef`、`refinementTypedChanges`、`facetAuditReceipt` 与
`sixGroupReceipt` 到 `metadata.historySourceMetadata`。每个历史阶段的 witness 另按
`(stageIndex, key)` 保存到 `metadata.historyWitnesses`，只保留原范围 quote、行范围、
摘要与本次实际校验标记，不保留 audit 目录路径或完整来源内容。两者只为后续 canonical
安装后的来源展开和历史读取提供已冻结索引：不构成语义采纳、不进入模型或浏览器 payload，
也不把继承诊断数量解释为当前业务错误数。

## 5. T05 读取结果的本地隔离与持久复用

`OntologyBusinessRefiner` 的输入仍是已冻结的 `PreparedRead`、其精确请求／Schema 和受 400 次启动、最多 6 并发约束的预算；这里不增加 Provider、重试或公共合同。Provider 的原始回答在严格 JSON 解析和 Schema 校验前已写入私有 raw 收据。

严格 JSON 且为对象、但不满足封闭 Schema 的回答现在保留其未改写的解析 `ObjectNode`：结果带
`ONTOLOGY_REFINEMENT_RESPONSE_SCHEMA_INVALID`，并将 `metadata.structureValid` 置为 `false`。该记录没有被清洗、补写或准入，后续记录级隔离消费者可依据原始形状处理它。畸形 JSON、非对象回答、raw 捕获不一致和其他传输失败仍没有可保留的对象，`response` 保持 `null`。

每次新完成的 `ReadingResult` 写入私有 canonical journal 后，调用方立即重开该已持久化 wire；已完成任务的复用也走相同重开路径。因此首次返回和随后复用具有相同的有限 JSON 数值节点与字段形状，不改变 raw 回答字节，也不会为复用调用 Provider。未知的仅 STARTED／仅 raw 记录仍以不确定状态返回，不自动重发。

直接消费者是本地 `ReadingResult` 返回列表与私有 outcome journal；T05自身不审定业务语义。后继正式Executor/Overlay/Publisher/Reader已有限接通，当前验收见两层及记录闭环交付；原T05阶段测试/执行状态保留为当时范围，不再表示整个生产接线未完成。

**补读调度的当前边界：** 模型响应的readRequests目前只有Schema，没有形成“提案→补源→冻结新任务→执行”的通用consumer。当前补文由外部明确plan／recipe驱动，recordCorrectionPolicy只处理已登记目标及预置轮次；两者均不能写成完全自主补读。待审CLI／Skill交接见[阶段设计](../source-analysis-stage-orchestration.md)，未接通前不能只改Skill说明冒称自动化完成。

**AUD-14 当前契约：** Executor只对已启动、已结束且响应为null、结构无效、诊断码非空的局部失败放行非COMPLETE raw；metadata状态及raw回执的状态、实际字节数和保留上限必须与私有捕获一致，私有outcome的完整canonical JSON字节必须与传入结果一致。该失败保留私有outcome与raw，不发布伪造的完整原答；截断前缀仍为私有，已有Overlay承载任务诊断，独立成功结果的COMPLETE raw仍按原路径发布。仅STARTED的未知状态即使已有COMPLETE raw也拒绝，成功结果缺私有raw仍是完整性错误。直接内核8项通过；配置入口的中性双BUILD材料测试又真实走过start、execute-step、私有outcome/raw、正式发布、新句柄Reader及新进程HTML：一个空合法回答的完整原答和原有目录保留，另一个已确认终止的短超时无raw失败保留私有状态与公开任务诊断，不发布假完整raw。该配置测试是有限合同及原业务保全正控，不证明新业务语义或客户运行已完成。

## 6. 全实验合并后的禁止回归项

以下由[实验总设计§7](experiment-design-consolidated.md#7-已证伪或不得复用的设计)沉淀为生产拒绝项，实验原字节和失败不删除。

| 不得恢复 | 必须使用的生产机制 |
|---|---|
| 一次读共享接口并自组全业务主线；不断加“拒绝泛化”要求 | 按真实用途L定义、固定来源槽R、完整计算C、本场景B；二层业务重建仍具体 |
| 全局事实下标、数字数组、逐位置重复作答 | 程序地址/映射、必要短引用，模型给业务记录；不让定位项数量变问答数量 |
| 全部恢复全文追加单包、递归prepared或重复原答目录 | 精确任务闭包；正文一次、用途分别；实际请求计量 |
| 因缺运行实例否认静态类型或引用机制 | 类型、静态联系、条件与某次运行事实分开 |
| 名称/共表/共代码/同端点直接合并 | 有据同异、条件变体、冲突阻断及所有typed入边处理 |
| 真实引文即业务正确；整答结构合法后仍因单条坏记录丢弃全部 | 先过整答JSON/Schema，再按实际目标/阶段审定及真实依赖局部隔离；第二层按其逐记录合同处理 |
| 多CURRENT当业务必有错误；按名称替选端点 | 保留多个具体定义、逐关系绑定；旧四kind未支持范围明确列出 |
| 旧review签新复合结果，Agent后像标MODEL_LOCAL_CORRECTION | 原前像+实际模型PATCH机械合成，作者/来源/采用分开 |
| 只按剩余次数重开；换任务名再三次 | 稳定记录预算+不可变origin+前轮真实终态，失败/历史占位同账 |
| 放宽实验门即假设Provider无限；把max_output_tokens全判超窗 | 真实字节/字符/Schema/运输分层门，最小单变量诊断 |
| 性能修改先重排严格匹配/跳过fresh核验 | 保持接受和异常行为，复用同进程已验证对象，实际A/B及漂移反例 |
| 美化图就删明细/商品/仓库边或编审批/结算边 | 同结构显式关系投影、对象明细及关系卡，缺依据保留准确边界 |

这些拒绝项不授权全面重构旧四kind、实现全局缓存、自动语义审定或重跑395；实际未完成项继续使用原Backlog编号与关闭范围。

## 7. 程序材料所有权与代码退役的禁止回归

- `InputStream`返回类型不能证明不可变；批量transferTo不得向外部write暴露owned数组。保留已复现的对抗性RED及当前标准FilterInputStream修复，不换成整份字节复制或新流框架。
- 逐行核验必须走到EOF，坏晚行／坏hash／重复ref／数量不符仍拒绝。旧List入口仍有首轮和历史消费者，不能随流式实现一起删。
- 展示不携raw不等于不核raw；公开完整重开及后续纠正仍要保全部原答。图数据相同、读取次数变少和工程通过都不是全链性能达标。
- 删除文档旧要求不等于可删除旧Java分支。v6仍有精确执行者；旧提示、Schema类字节和v8六资源进入冻结摘要。没有直接调用不能排除公开接口、动态装配或历史摘要依赖。
- 对无用包装、测试专用桥、历史兼容和未证明项分别处理。先迁实际消费者，保校验和拒绝行为；不因清理自动升版本、重写历史、再派395任务或扩大SAME／多主体合同。

精确文件、方法、消费者、删除门槛与直接检查见[清理计划](../../plans/evidence-ontology-obsolete-code-cleanup.md)。本节合入的是已证实机制和边界；[C01—C04清理交付](obsolete-code-cleanup-delivery-20261025.md)已完成五个便捷方法删除、现有测试helper迁移、14项直接检查及冻结摘要核对，C05—C09保持。M1—M4整体内存／吞吐问题仍开放。
