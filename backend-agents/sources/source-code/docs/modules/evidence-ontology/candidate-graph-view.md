# 本体候选图展示

本页保留历史395任务／390候选原记录图及当前生产Projection／Renderer事实，不能把开头原记录图的11824节点等计数当最新业务本体数。新增目标由[业务视图推导§九](business-view-derivation.md#九同一视图正式版本和html)拥有，当前差异见[矩阵](../../reviews/evidence-ontology-experiment-production-diff-20261028.md)。未据本轮文档修改Renderer或生产数据。

目标为指定v6模板读取同一DerivedView：全景首位，主对象／原定义／内容／关系／图边出现次数分别计，所有列表与详情统一应用已核显示别名和说明处置；不能只消重顶层records、对象属性表仍重复。按显式relationRefs选范围，缺关系清单不按共同端点补业务边；当前Renderer已有并行lane和自环，并非从零缺图能力。历史图与新派生图分profile读取，不追改旧产物。

以下“页面与数据”“已生成结果”只描述历史原记录候选图；当前T06及新增生产目标在后文和上述owner分开说明。原始数据和报告只读。

## 页面与数据

私有实验graph/index.html复用本地G6 5.1.1绘制节点与线；graph-data.js从准确选区的report/tasks逐项生成。全部十类6294条和辅助5530条保留，不把背景2314历史页计入；初始显示实体关系，类别/搜索/邻域可访问全部记录。

节点身份是taskRef/category/path。实体端点、ownerEntityRef、量指标的typed引用按原地址解析；B的ownerSlot只有在同一次真实请求contextBindings的bindingKey明确时才能映射实体。短key仅在同任务同回答唯一时解析，量族/index按实际路径，不按名字猜；歧义保留。readingCoverage不能作为业务连线。正文嵌套只产生标为结构包含的线，不伪装成业务关系。每条连线保留种类、原字段及记录来源，引用方向与业务推进方向分开。

实体间关系直接连线并能打开实际关系记录；NO_LINK不画正向业务边，未决/有问题的候选明确标注。属性、身份、维度、动作、规则、量和指标按实际owner归属连实体；没有归属不隐藏、也不造默认实体。已核实语义问题与原机械隔离、范围受限分别标记，全部候选仍未正式准入。

## 已生成结果与边界

实际输出11824节点、17415条边，覆盖十类6294条和19类辅助5530条；实体461个。属性1020条中843条有完整typed owner并已连实体，其余短key归属按原件保留待核，不能为展示猜挂。导出共记录879处未唯一解析的短归属/量引用（包含重复及嵌套场景），不是879个已确认业务错误；12096条原typed引用目标完整，二者分别计量。程序结构包含与显示快捷边增加的连线单列种类，不代表新的模型发现。默认业务视图只沿显式实体关系、真实归属和量操作数探索；全部类型才能展开技术记录引用与嵌套。

全部11824节点/17415边已实际在浏览器显示；大图密集时通过中文搜索、一跳/两跳及分类查看。原119份保存实物摘要一致，无新增模型、分析或生产写入。

## 验证与保存

直接测试同名异址实体不合并、实际owner方向、错误关系不被默默修复、负向关系不造边、短key歧义和量族引用。生成后对账十类、辅助及选区成员；浏览器检查缩放/搜索/点线详情/属性展开和全量访问。只测本次展示，不运行Java、来源分析、模型或全仓套件。原119份保存实物保持摘要不变。

## T06 当前阅读投影与离线 renderer

公开 typed seam `OntologyReadingProjection.project(EffectiveCatalog)` 只委托现有 `projectWire(ObjectNode)`：输入为已经生效的目录；内核只按 `objects[]` 中显式 `kind: DOCUMENT`／`kind: DETAIL_LINE`，或原有独立 `detailLines[]` 中的明细、`detailLineRefs[]`、明细的 `documentRef`，以及 `relations` 或 `links` 中实际给出的 `lineRef`／端点投影。存在时保留实际 `role`，但缺少该字段本身不删除一个有明确父单据和端点的行关系。它不根据名称、同商品、表名、人物、仓库文本或 `viewRole` 推断对象、父单据、行角色或业务因果。

- 输出只有一个阅读结构：非单据、非显式明细的 `objects`、含精确从属 `detailLines` 的 `documents`、保留完整解释字段的 `relations`，以及 `graph.nodes/edges`、`issues`、`isolated`。显式明细不会同时作为顶层本体对象；完整对象、单据、明细和关系只在这些顶层阅读存储中深复制，故 facets、keys、definition/properties、`sourceFacets`、provenance、业务含义、connection fields（包括原多跳 path）、约束、条件、动作、结果和资源链接不会被阅读层摘要丢失。
- `graph.nodes` 仅为轻量引用，最多携带 `key`、`name`、`kind`、`role`；它不深复制 `detailLines`、properties、证据或对象详情。`graph.edges` 仅携带 `relationKey`、投影 `from/to`、有则保留的 `role`、`lineRef` 及 `originalFrom/originalTo`；详细关系仍由顶层 `relations` 的 `relationKey` 查找。图边逐一保留关系行：仅当实际端点已登记为 `DETAIL_LINE` 且有唯一显式父单据时，该端点替换为该父单据；另一个端点独立按同一规则处理，非明细端点保持原键。明细行不作为独立的顶层本体节点，因此同商品的两行不会因显示折叠而作笛卡尔连接；调拨的源／目标仓库仅沿各自显式 role/端点保留。
- 找不到唯一有效父单据、端点，或输入已标为 `ISOLATED`／`QUARANTINED` 的记录会留在 `issues`／`isolated`，不进入 active graph。一个明细行的父单据冲突只隔离该行及其依赖关系，不改变其它明细的映射。既有 `issues`、`isolated`、`quarantined` 也会保留为可查询记录；投影不修复、不重命名、不升级不确定 field flow 为业务关系。
- 字面布尔值 `mechanismBackground: true` 是唯一的共享实现背景展示标记。带该标记的对象与关系仍完整保留在顶层 `objects`／`documents`／`relations`，供追溯和只读详情使用；它们既不被删除也不被语义合并。此类对象不进入 `graph.nodes`，带标记的关系、以及原始任一端点带该标记的关系不进入 `graph.edges`。这里没有名称、表、路径、`viewRole` 或业务词典推断；未标记的商品、单据、未映射退货候选、SKU 和数值上下文维持原投影行为。

`OntologyCatalogRenderer.markdownRefined(EffectiveCatalog)` 与 `htmlRefined(EffectiveCatalog)` 都只消费这一个 projection，不能各自建立第二张业务图。HTML 是自包含静态页：先显示实际计数的总览，再只为目录中出现的类型、关系、规则、量、指标、维度建立可用 tab；图节点可打开对象属性和按实际 `documentRef`／`ownerRef`／`owners` 找到的从属明细，图边可打开原关系、字段绑定、约束、条件、动作、结果及原路径。来源、候选、隔离和管理问题仅在 disclosure 中保留；它不制造人工审批联系、不隐藏未知或私有问题类别，也没有外部 CDN、模型调用或写入动作。

### T06 可读 SVG 页面设计

`htmlRefined` 的阅读面以“全景”总览开始，随后将类型、本体、关系、动作、规则、数量、指标、维度、过程和结果作为互不混同的工作列表。只有投影中已存在的类别才显示。若投影显式提供可安全展示的业务范围或焦点及其精确记录引用，页面才提供范围选择；不得以名称、类型文本或业务词典分类。

首屏图为服务端按 `graph.nodes` 和 `graph.edges` 生成的内嵌 SVG。SVG 根是有标签的 group，且每个可点击节点以实际 `data-node-key`、每条边以实际 `data-relation-key` 作为可键盘触发的 button；因此不会把可交互子项压成只有一个无子项的图像语义。节点或边从图中打开详情后，页面会将该详情滚动到当前可见区域。任一已显式登记父单据的明细端点按投影显示为该父单据；详细原始端点只在关系详情中展示。页面提供缩放、平移和适配，键盘可以打开节点或关系。节点详情显示属性／properties 和其真实归属的 `detailLines`，并保留商品、仓库、数量等精确引用；关系详情显示人员可读端点、保存的引用方向和已保存的业务方向（各自仅在记录提供时显示），以及业务含义、connectionFields／fields／connections、约束、条件、动作／actionRefs、结果／outcomes 和 originalPath。它不补造审批、方向或结论。范围选择的空值“全部已投影记录”明确清除范围，不得按数值转换成第一个范围。

浏览器数据集由这一份投影一次性建立为有限的业务字段 allowlist，而不是把投影 JSON 原样放入 HTML。它保留对象 properties、明细、关系字段连接、约束、条件、动作和结果的完整实际形状，也保留候选、采纳、来源审核、正式状态的相互独立显示；不会为了显得确定而去除业务规则。它绝不嵌入 `rawArtifacts`、`sourceFacets`、`fullSourceRecords`、路径元数据、私有任务／候选元数据或其它根元数据。问题／来源 disclosure 仅按可读类别、消息和引用分组，不能成为私有 JSON 字节的转储。所有动态文本使用 DOM `textContent`；嵌入 JSON 对 `<`、`>`、`&`、U+2028 和 U+2029 转义。该页面没有外部脚本、样式、CDN 或运行时框架。

主工作列表和首屏 SVG 只称为业务本体，故从其中排除显式背景对象和显式背景关系。背景对象、背景关系与其定义／properties 进入同一只读管理 disclosure，并提供访问保存详情的按钮；它们仍加入浏览器有限 record map，以便公式或 owner 的现有 key 引用显示名字。背景记录走与主记录相同的 allowlist，绝不因此放开 raw、`sourceFacets`、路径或私有元数据；数值上下文即使是背景也保留其定义与 properties，只改变展示位置而不删改记录。

总览中的“来源与历史记录”只计可读的 issues／隔离记录，不把它们归类为待核业务结论。管理 disclosure 默认折叠；当常用消息字段缺失时，它可显示已 allowlist 的 `code`、`description` 或 `problem`，但不显示路径、raw、完整 provenance 或历史 metadata。

已保存的范围导航优先读取 `projectionData.businessScopes`，并为历史读取保留顶层 `businessScopes`；两处相同非空 `key` 只出现一次，绝不按名称合并。浏览器范围记录严格限于 `key`、`name`、`objectRefs` 与 `recordKeys`，只影响列表和图的可见集合，不会把 `projectionData`、来源路径或其它私有元数据写入页面。范围内列表仍只按原始 `objectRefs`／`recordKeys` 筛选；图中节点则是该范围已声明对象，加上已选关系（关系 key 在范围内，或其两个原始端点都在范围内）的精确端点。端点展示闭包不会反向选出与共享商品、人员或其他对象相连的关系。SVG group 使用实际 `hidden` 属性控制可见性，不依赖 SVG 的 `hidden` expando；范围变化、清除范围和“适配视图”都按当前实际可见的 SVG 节点边界加留白重设视口。图的固定可视窗口为约 560px 高、100% 宽；缩放和平移仍保留且不改变任何本体关系。`仓库`、`来源明细`、`数量`、`所属单据`、`商品`、`明细`、`记录标识`、`说明`、`字段`仅作为这些通用字段名的阅读标题；保存的字段路径和值保持原样。

当前直接合同覆盖同商品两行、双仓调拨、对象属性和关系详情、同名对象、显式 `DOCUMENT`／`DETAIL_LINE` 对象布局、无 role 但端点有效的行关系，以及图节点／边不重复嵌入详情的轻量投影。正式 publication/reopen、CLI HTML 和浏览器检查仍由后续 T07/T08 工作及根协调者串行验证；renderer 不是语义纠正器。

详细信息按业务名称显示：通用结构键映射为中文，单据／所属明细角色采用中文标签；属性内部编号不作为主内容行出现，但保留内部引用。对属性的引用按原有准确key查名称，不按名称合并，属性仍归属于原本体，不变成独立业务图节点。状态、来源和准入的事实保留；展示清理不升级语义结论。
