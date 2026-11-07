# 实验成果迁入生产：实施与正式验收回执

状态：八单元生产迁移的正式零业务模型CLI回放及独立fresh Reader／E业务对照已完成；最终HTML已从同一正式运行独立导出并完成页面核对。实际run已结束，但保留历史汇总合同无效、正式准入仍为`WITHHELD`，不宣称395项语义通过。依据为[八单元实施计划](../plans/evidence-ontology-business-view-production-migration.md)及[生产推导设计](../modules/evidence-ontology/business-view-derivation.md)。

## 实际实现和边界

| 单元 | 当前可核实现 | 验证范围 |
| --- | --- | --- |
| 完整历史交接 | 同源PreparedReader、父checkpoint、原答／原状态、模型终态／raw／Schema、有限审阅决定及显式依赖 | 1217旧记录映射经正式父链回放；六条历史key不一致保留held，不改原指针；fresh Reader核私有memberEvidence的3518条成员／来源血缘记录（含原图边），全部原件保留 |
| 受保护派生 | private config-v13、plan-v5、摘要／父链／scope／旧预算绑定；旧版本限制不放宽 | 实际全配方由CLI准备／执行，产出run及v7 checkpoint；没有新增业务模型启动 |
| 有限操作 | 关系显示分组、内容入口分组、具名字段隔离、引用既有定义、字面行输入及已审类型视图 | 前像、原载荷及来源保护；不开放自动SAME或任意JSON Patch |
| 保守属性／维度消重 | 全载荷仅去id、完整原状态／已核facet守卫、typed地址及全部实际显示消费者 | 54属性组／68副本；嵌套全局对象记录、重复路径和图边原载荷有直接反例 |
| v2新回答合同 | Java工厂→scripted Provider→原答保存→Schema与固定槽→v2 Overlay候选 | 12直接检查；CLI非零业务阅读仍为v1，新的零阅读分支不被冒称v2新回答生成通路 |
| 保存与重开 | producer-v7／schema-v3五文件，公开业务字节与完整私有血缘分别保存 | 新进程fresh Reader重开实际checkpoint，核公开投影与保存字节、原记录及E业务对照；WITHHELD保持 |
| 同一业务视图 | V6模板、HTML／Markdown／查询共同读派生视图，明确关系范围及所选图边详情 | 6Java检查＋真实模板脚本交互；中间对象／多跳／重复项／23原句均有直接覆盖 |
| 实际正式链路 | 现有CLI准备、零模型执行、发布、新进程重开及artifact | run已`FINISHED`，五文件、独立对照及实际HTML导出和页面检查均有回执；SVG指针重叠限制单列 |

## 输入与确定性对照

输入为H原始业务视图／P完整呈现面向、run-4原记录／facet／出处、原始请求及响应、冻结源码和已批准审阅决定。E最终view-data／payload仅作输出比较，从未用作基线或业务后像。

同生产内核的non-acceptance probe已对真实材料得到69对象面向、191关系、1565显示记录；54相容属性组折叠68副本，605属性／146维度，27主对象／19内容入口保持。E的objects、relations、records、scopes、scenarios及overviewGraph逐项一致；presentation除按已有决定隔离两处meaning叶外，与E完整呈现数据一致。该probe有真实PreparedReader和配置的saved-job store，但刻意跳过较慢的父链重开且不发布，因此不等于正式验收。

23条保留原句另核四个历史请求／完整raw／终态／Schema／已采用收据和36处原文。旧模型答案、程序变换、有限源码审阅三类作者不混写。全文SHA与片段bodySHA、物理行与历史显示行标签分别处理，不靠补写业务答案纠正出处。

## 本轮新发现及已修机制

- 全局records中的20个对象副本漏做嵌套typed别名重绑；已补同一消费者并以直接反例验证，不能仅凭605／146计数判断一致。
- 同一relationKey的多条图边需按edge key打开，保各自角色、连接字段及已有有序路径；不从共同端点或名称新增联系。
- 原91个BUILD／PATCH与四个增量阅读的95份终态均核类型、raw／canonical字节数及时间；生产新增对应守卫，不能只信SUCCEEDED字符串。
- 旧source-map原82份合计约1.72GB，另需声明父map；使用现有Jackson按文件严格流式核摘要、保有限来源／origin元数据，不常驻全部原字节和完整树。43MB样本缩为约181KB摘要只说明该局部存储形状，不是整链RSS改进结论。
- 公共页只带业务字段、安全来源及状态；原始raw、出处路径、全部审阅决定保私有。23原句若无准确当前范围／关系映射，按原声明范围独立列出，不猜挂到另一个业务关系。

## 直接验证和环境

- JDK17生产编译通过；仅本批25个Java文件按精确绝对路径使用现有Spotless／JDK26工具JVM格式化，应用与测试仍为Java17。
- 格式化后49项直接Java检查通过，0失败／0跳过；实际V6脚本交互文件1项通过，覆盖所选边、多跳及23条独立原句点击。
- 首次正式启动发现实际历史来源图还有数组profile；新增1个边界用例RED→GREEN，并复测全部5个物理Importer用例。当前共50个不同直接Java用例有通过记录；新增边界和输入层六个用例在最终兼容修正后复测通过，不把重复运行相加成更多用例。
- 不运行全仓测试、不重跑JDT／前端／SQL分析或客户构建；不重派395项，不新增业务模型RPC。测试中的scripted Provider不算真实业务阅读。
- 既有完整testCompile受未改的EntryCodeCollectorTest编译问题限制；本批使用隔离构建和明确测试源编译，再运行具名Surefire选择器。未将该环境边界写成本体实现失败。
- Skill官方quick_validate脚本因现有Python环境缺PyYAML未能执行；原frontmatter未改，命令参考依实际解析器及正式CLI核对，不为文档校验新增安装或网络依赖。

## 正式回执与最终HTML

正式零业务模型CLI以`formal-config-v7.json`和`formal-plan-v5-acceptance-v4.json`启动，run为`analysis-run:1bdbaa9e1f2322638c8332f00388cd774473447024efd4e20341aeaf0f75fe3d`。start返回`QUEUED`，execute返回`FINISHED`。producer-v7 checkpoint见`formal-publication-reference.json`；其模块receipt为`module-receipt:c7d538ae936e684a016614ee30972e75d32e82f0ecd3ba9ccb9f8b07efead903`，SHA-256为`e565b52f6c31d89dce0703d4864b05b971e2a99d5a26f02b651f4c2ae30dce7e`。实际五文件为`ontology-catalog.json`、`ontology-refinement.jsonl`、`ontology-coverage.json`、`ontology-source-map.jsonl`、`ontology-admission.json`。

独立新进程的`final/formal-comparison-receipt.json`记录`freshReader=true`、`eExactBusinessComparison=true`、`allOriginalRecordsPreserved=true`、`businessModelStarts=0`，计数为私有重开派生视图memberEvidence的3518条成员／来源血缘记录（包括保留的原图边，不是source-map JSONL行数或本体数）、69对象面向、191关系、1565显示记录、56范围、6情景。此为已存产物的确定性业务对照；E始终只作为结果比较，未作为派生输入。运行覆盖范围是395个task ref，不能由结构一致推出395项语义正确。

两个合同旗标位于不同层级，不合并解读：`final/ontology-coverage.json`的`refinementExecutionComplete=true`、`refinementContractComplete=true`描述这次零任务v3 refinement制品自身；`analysis-runs/<run>/run-output.json`的`ontologyOutput.executionComplete=true`、`ontologyOutput.contractComplete=false`、`ontologyOutput.requiredScopeComplete=false`、`ontologyOutput.semanticReviewState=CONTRACT_INVALID`描述保留的历史汇总结果。`final/ontology-admission.json.states`仍是`formallyAdmitted=WITHHELD`、`sourceReviewed=NOT_ASSERTED`。因此正式迁移链路成功、原业务答案边界保持，但全范围语义合同未通过。

| 正式命令阶段 | 实际耗时 | maximum resident set size | peak memory footprint |
| --- | ---: | ---: | ---: |
| start-v2（全配方准备） | 383.10秒 | 8,975,409,152字节 | 9,374,683,136字节 |
| execute（零业务模型、发布） | 677.34秒 | 8,840,396,800字节 | 9,377,239,040字节 |
| fresh Reader／E对照 | 207.10秒 | 8,321,613,824字节 | 9,351,933,952字节 |
| 独立CLI HTML导出 | 612.67秒 | 8,747,728,896字节 | 9,395,347,456字节 |

这些是各命令日志的实测值，两种内存指标分别列示；不是全局性能改善的证明。首次真实CLI在准备中因已声明的旧`business-view-person-discovery-v1`数组来源profile而退出2，耗时442.85秒，未产生run或模型调用。入口补上该明确旧版本的流式摘要读取后，同一e216 recipe没有删改材料，生产引用预检547辅助引用／515物理文件通过；随后才完成上述正式链路。此经历说明局部source probe不能代替正式入口。

正式CLI artifact命令已退出0，输出[业务本体全景－生产派生版HTML](../../.workspace/business-view-production-migration-20261028/share/业务本体全景-生产派生版.html)，5,016,101字节（5.016101 MB），SHA-256 `ff684349fdaf21bf200b9cfc0a0980cd01b05429c198ae127a027e9b23fb6896`。它从同一run／checkpoint读正式目录生成，不导入最终E数据、不手工补业务后像。脚本和样式内嵌、无外部资产，无本机私有路径或raw；完整原件继续保私有。

实际IAB页面检查覆盖全景＋6场景＋56主题共63次视图打开，标题0错配、0空图；调拨范围13个类别按钮均切到相应目录。采购订单可展开属性和商品行；请购承接关系可见linkApply及明细linkId、多跳路径、选择条件、动作和结果；财务引用卡可见bill_id→id及已保留条件；调出／调入关系目录分别打开depot_id和another_depot_id。类型视图的3个明确审阅类型有内联详情，不冒充已对27主对象完成类型判同；23条原句有独立详情。缩放改变viewBox，适应画布恢复；关闭、主导航和主题展开实测可用。完整页面检查并不等于1565条业务语义逐条通过。

**本轮新发现的展示限制：** 密集SVG中，鼠标点击一个连线组的几何中心或标签，可能命中覆盖其上的邻线／节点。实际调拨检查曾想选“指定调出来源仓库”，却命中另一角色或金额节点；针对准确edge key按Enter和关系目录点击均打开正确记录，说明此例是布局／命中问题，未观察到端点数据被改写。不把脚本直接派发元素事件的GREEN冒充鼠标可达性全部通过。此问题列入展示backlog，本批未为此修改已冻结生产资源或重做业务决定。

独立守恒收据`final-conservation-receipt.json`核132份受保护历史输入、4个正式输入及1467个冻结编译产物均0漂移；14个生产源码与冻结一致。26个测试／生产源文件中仅运行后修订的ActualReplayTest有已说明差异，用于修正未来可选测试的比较入口；不能说该完整opt-in方法本轮已运行。原代码基线中16个授权变更另列，不当成历史证据损坏。早期Agent progress中尚留的RED／IN_PROGRESS已由最终具名GREEN收据取代，最终本批50个不同Java检查为当前事实；临时交接文件按所属计划清理，不清理任何原答或运行数据。实际页面收据为`final/html-acceptance-receipt.json`，当次模板脚本复测为`final-delivery-script-check.log`。

## 仍开放

八项补答菜单不派发；六条旧key映射保留待具名复核。新的v2非零CLI装配与提案发布交接、自动语义判同／全自动纠错、完整调用→SQL／算法证明、395全语义、密集SVG鼠标命中及全局性能仍开放。工程通过、有限实物一致及全部业务正确分别判断，不互相替代。
