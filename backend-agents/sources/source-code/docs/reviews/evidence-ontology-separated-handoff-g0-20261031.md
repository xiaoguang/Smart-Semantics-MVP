# 独立语义交接：G0实物核对

## 当前判定

原G0零调用诊断已确认：**原件可达、已有修复保护通过；旧决定不能直接套当前新答。** 后续经用户授权，仅增加1次四目标对应审阅，已取得完整Luna原答；Schema与原答捕获独立检查通过，业务适用性仍按子项核对。独立保全路线的工程继续门已通过，轻量读取三处实现及20项直接检查已通过；正式交接/视图发布/HTML仍未通过，不把诊断或新提案称为交接producer已实现。

规格为[生产设计第十一节](../modules/evidence-ontology/business-view-derivation.md#十一两层分离独立语义交接与按需证据新目标设计未实施)和[当前计划](../plans/evidence-ontology-current-business-view-thin-plan.md)。机器回执及只读脚本均在`.workspace/ontology-separated-handoff-implementation-20261031/g0/`；代码与v6基线位于同目录的`../baseline/`。

## 实际规模与守恒

| 数据 | 本轮实物 | 边界 |
| --- | --- | --- |
| 来源任务 | 冻结395个taskRef逐项一致；LOCAL 93、REFERENCE 205、COMPUTATION 31、BUSINESS_BINDING 66 | 不展开背景2314，不等于395份答卷 |
| 第一层原答 | 319份outcome：317成功、2 Provider失败；另76项阻断无outcome | 317成功中228份contractComplete=false；不等于228份业务错误 |
| 完整模型response | 紧凑UTF-8计量8,040,831字节，状态/引用另约1,441,922字节 | 含scope、未知、类别处置及实际计算事实；不是最终handoff大小，仍需后继语义、审定和来源索引 |
| 历史传输 | outcome文件382,616,223字节；preparedSnapshot紧凑计量372,056,251；sourceMap 180,787,862；request 190,920,152字节 | 有嵌套重叠，不能相加；sourceMap内含必要位置/连接，不能整类删除 |
| 冻结源码 | 719个blob共9,607,166字节，其中686文本7,024,082字节，逐一大小/SHA一致 | 是本批捕获范围，不是客户所有系统的总量；字节诊断不等于本轮正式Reader认证 |
| 原模型档案 | 969个started/outcome/raw文件429,816,715字节逐一一致 | 预算也有969个小文件，属于另一文件集，不能冒充原答核验 |
| 当前全部模型文件 | 332个已存任务各有started/outcome/raw，共996文件468,687,512字节，已另存当前摘要清单 | 包括后继补答及失败回答；不能称996次调用，也不虚构后9任务的历史hash基准 |
| 旧审定输入 | 实际冻结e216d31e…配方903个文件引用，共2,568,879,454字节，SHA全部一致 | 流式核字节，不同时载入历史全文，不等于新旧记录的语义映射 |
| 四真实PATCH | 捕获字节SHA、解析response、input fingerprint及当前记录变更值一致 | 原SOURCE_REVIEWED、NOT_ADOPTED、NOT_FORMALLY_ADMITTED保持；不升级全部业务语义 |

第一层回答来自实际`902e04e5…` LOCAL和`49dafae4…` catalog；`afdfdfeb…`是后继四个fresh refinement job，不能混为395份第一层回答。旧390份实验候选属于另一历史输入集合，其数量不改写来凑当前统计。

字段/类型/数量与逐任务路径/摘要见`g0/semantic-inventory.json`；原答守恒见`original-artifact-conservation.json`，冻结源码见`frozen-source-byte-conservation.json`，旧输入见`old-reviewed-input-conservation.json`。

## 完整字段去向

| 实际内容 | 交接去向 | 禁止做法 |
| --- | --- | --- |
| response全部字段，包括十类定义、scope/unknowns/sourceObservations/categoryDisposition和计算事实 | 每份原答完整语义存一次，以run/task/原答指纹定位；保Query/Call/Argument/Transform/Branch实际结构 | 仅抽名称；丢未知、空绑定或effects后宣称完整 |
| 执行/validation状态、作者、输入/原答指纹、原key/路径、缺回答处置 | 精确状态与typed血缘；搬运不升级审定或准入 | 无回答变NO_LINK，结构成功变业务已审 |
| aliases、物理位置/分段、bodyOrigins、写绑定和条件 | 命名空间准确的受控来源菜单；按需核原件及SourceEntry | 混用各任务同名S编号，删必要连接或分段边界 |
| originalBodies、bodyOrigins.range.text、preparedSnapshot/request/旧配置全文 | 原档案完整保留；常规交接不复制全文/大树，受控同源回取 | 删除原件，或转成字符串/base64继续全量携带 |
| 旧审定计划、定义、23事实/见证及原状态 | 按原来源保存；准确证明目标、前像和范围对应后才作用于新记录 | 用旧HTML数据当推导，按名称/共表/数组位置迁移 |
| 四实际PATCH及其回执 | 当前权威增量完整保留，与旧来源分别寻址 | 退回旧错误连接，或用未采用旧提案覆盖实际PATCH |

这是字段设计及诊断，不是生产抽取器已通过保真的声明。

## 为什么暂不能接统一视图

旧正式v7冻结配方`.workspace/business-view-production-migration-20261028/retained-review-recipe-e216d31e7c58.json`绑定父`9e010e43…`，有1217条原记录证据和11项有限操作。当前父是四PATCH后的`9d6d1d9a…`。两者任务/源码相同，答卷与记录版本却不同。

当前完整有效地址集合有2563个key，aliases为0。旧11项操作累计要求93个引用、去重87个，在当前集合中直接解析0个。因此不能无身份转换直接重放；这不证明旧业务定义错误，也不证明不存在可补证对应。

实际例子：旧第9项`QUARANTINE_MEANING`只获准处理旧指标`new-local-metric-remaining-quantity-this-handoff`的`/data/normalizedRecords/metrics/0/meaning`。当前相似位置对应`raw-record-v1-b7b0ccde…`，且没有`meaning`字段；它不是另一段错误说明，也不是显式null。不能将路径前缀换成`/presentationData`就按“第一个指标”隔离说明。这个例子只否定索引搬运，不能证明新旧业务逻辑不同；不适用的旧错误修正也不是当前新增业务错误。

旧v6的27主类型、19内容、6场景和23事实可按原答及原审定继续保存，不能自动附着到当前新答/四修复上。当前原端点、生成端点及不同审阅状态也不能按名字合并。逐操作证据为`g0/decision-coverage.json`及同名md。

**缺的是受认证的跨来源记录对应与适用决定，资料没有丢。** 可从已有指针补机械寻址；若需要判断不同答卷是否同一业务定义，只能列具名审阅缺项，不能从同源码/同任务创造SAME，也不能将当前统一视图验收改成仅重放旧图。

### 四目标定点补证

补查使用正确的旧关系入口：`retainedEvidence.run4OriginalReviewedRecords`指向的199条links、provenanceByRef、relationGroups、端点和547个auxiliaryEvidence。不能只查1217条recordEvidence，因为该表只有属性、规则、量、维度和指标，没有links；查错表会误报缺关系。

| 当前修复字段 | 旧support原文提到该字段的links数 | 实际能证明的范围 |
| --- | ---: | --- |
| billId | 4 | 旧l91通过原build/scope/recordPointer可回查；旧DepotHeadService区间[74271,74865)确实含当前74738位置。但l91为NOT_CONFIRMED，未有当前新端点和旧定义的已审对应；AccountItem另一个旧区间不含本次位置 |
| material_id | 12 | 共享Mapper原文的候选，未证唯一身份、用途、前像或对应决定 |
| depot_id | 12 | 同上；不能因同文件把调出/调入或不同业务角色认同一关系 |
| another_depot_id | 3 | 有字段原文候选，未闭合本次目标位置、端点和旧审定范围 |

计数是**原文命中候选**，不是已确认关系数。旧候选17个端点中16个有existingRef，但都指向旧定义；不是当前新端点的通用别名。整体acceptedReview=false也不能否定局部字段正确，故不将这些候选全判业务错误。缺的仍是准许对当前版本采用的准确对应，不是新四PATCH字段修复失败。

`g0/four-target-bridge-link-candidates.json`保存候选、旧原指针和已有见证；`four-target-bridge-report.md`说明范围。没有为寻找对应而重开1.53GB候选私有source maps、运行Java或新增模型，也没有从宽源码区间推导SAME。`view-correspondence-menu.json`逐项保旧27主类型、20个原内容入口（已有分组后19）、6场景及23事实的原引用和未闭合状态；这些是旧输入/候选目录，不是新业务答案。

## 四修复与性能边界

`g0/four-patch-conservation.json`保完整当前payload、实际modelPatch、原字节SHA、run/task及已定位sourceReview。本轮核对付款连接为`billId`，三条库存连接为`material_id`、`depot_id`、`another_depot_id`，值来自真实Luna原答和已发布记录。库存空条件没有补写，独立未审候选没有删除。

G0大Java调用为0，但**新正常路径耗时/峰值RSS/旧链恢复次数均为NOT_RUN**；不能用本次没启动Java冒充正常路径恢复次数已降至0。≤5分钟/≤2GiB仍待正式测量。8.04MB也不包含全部旧审定及后继语义，不能当最终包容量。2.57GB旧文件需留档，不应重新常驻正常二层。

## 继续条件与避坑

五项计划中G0核对完成、统一视图继续门未通过；九个生产接点及两个条件适配未修改，正式迁移/发布/独立重开/HTML未启动。先需要：旧原答/记录路径与摘要→准确当前记录/前像；决定的作者/范围/状态；四PATCH与同目标旧决定的优先序。可机械闭合者才重绑，需新语义判断者保为审阅缺项；本轮不发新业务模型、不写业务后像。这不是认定零模型机械补证永远不可能，也不是要求所有旧操作强行适用于新答。新视图的类型/内容/关系归属若仍需判断，就不能跳门投入全套接线。

实际output policy registry JSON也是必需资源，九个Java接点不是完整文件总数；需同时登记v11/v12各五文件合同并冻结新hash，不改旧policy。目前无v11/v12签发。

输入必须按**实际冻结路径＋摘要**核验：e216…配方有903个文件引用；当前无后缀别名8385…只有857个，少46个。不能核可变别名后声称实际执行输入完整。903个真实引用现已全部核对一致。

## 有限对应审阅的范围与回执

用户批准的唯一新增审阅使用既有ChatGPT登录Provider、gpt-5.6-luna/low/fast；共享账本由332增至333，started/observed/finished均333，没有重开旧纠正额度。请求源码、定义及原答均来自已存原件，未预填业务答案。

模型输入668,340字节、提示3,006字节、Schema7,340字节；原回答与实际捕获逐字段相等，并通过既有networknt Draft2020-12验证。运行21.101秒、诊断进程最大RSS237,875,200字节，**这不是新正式二层路径的性能测量**。完整请求、原答、绑定、原件投影清单及回执在`../review-call/`私有目录。

模型给出8个端点对应提案；提案与已有旧关系是否相同分开处理。财务旧观察提案把字段引用和欠款写回混用，不能据此消重或替换旧关系。其他端点及内容归属须核实际条件、原记录和旧facet；不因JSON合法就自动采用，不改四PATCH。正常工程阶段继续零新增业务调用。

## 工程继续门与语义未决分别处理

旧v7已有语义、原11决定和当前完整回答/状态可分别签发保全，没有查到共享来源或字段缺失的硬阻断。旧决定只作用于其自己的记录。正常路径可继续实施，不能宣称新旧395业务已全部归一。

财务内容定义可在保留CONTENT角色及其原父的前提下被引用；SAME_DEFINITION并不要求目标一定是主业务本体。付款选择用途的采购入库类型已由MoneyOutModal原文及保存位置闭合，不要求通用Service所有用途都只处理采购入库。商品及两端仓库定义可作本目标有限对应。

库存三项父归属提案暂不采用：AllocationDetail的实际参数只固定subType=调拨，沿真实Controller/Service到Mapper仍无type=出库过滤；旧父定义另要求出库/调拨。不得用旧父约束文字代替当前来源已经满足条件的证明；四个实际PATCH及当前原关系、字段、端点与状态分别保留，不激活到旧父图，不生成全局别名或泛化主对象。财务旧关系消重提案也不采用；旧新关系独立保留。

只修正过严核验与不适用子项，不手工补业务答案。v6完整内容与交互、正常执行性能仍须正式链路实测。
