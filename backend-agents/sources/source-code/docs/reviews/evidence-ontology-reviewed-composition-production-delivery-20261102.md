# 七条已有组成事实：G0—G2正式迁入交付

本次完成[有限验证计划](../plans/evidence-ontology-object-boundary-thin-experiment-validation.md#stock-lifecycle-production-preflight)的G0—G2。G3关闭，原父计划未关闭。新增模型启动为0，没有重跑395项，没有新增业务判断或重置历史三次额度。

## 输入、处理和实际输出

输入为最新v25正式目录、19对象准确前像、原Luna请求/完整raw/结构化回答、已有署名接受位置和冻结源码。原W/V目录只读。程序读取原接受位置中的PART_OF，经来源、范围、端点、前像及冲突检查，派生正式组成事实；没有导入最终HTML、按名称合并或人工填父对象。

| 已采用的局部组成 | 实际原答 | 程序行为 |
| --- | --- | --- |
| 采购订单商品行属于采购订单 | `boundary-procurement-attempt-2`，o161→o146 | 精确原答位置采用；主单和行两个方向共享一条事实 |
| 请购单商品行属于请购单 | 同上，o172→o167 | 不因共用保存实现合并三种主单 |
| 采购入库商品行属于采购入库单 | 同上，o209→o188 | 另一条重复组成提案保留在原raw和拒绝表，不重复生成事实 |
| 付款明细属于付款单 | `boundary-finance-attempt-3`，o77→o70 | 保留正确子向提案，不自动翻转错误主向提案 |
| 收入明细属于收入单 | 同上，o83→o79 | 原条件顺序及归属保留，不声称组成条件全部已核 |
| 收款明细属于收款单 | 同上，o90→o86 | 三条财务反向提案继续拒绝，不抹掉正确兄弟 |
| 商品扩展记录属于商品 | `boundary-stock-attempt-3`，o20→o379 | 保留已审局部组成；默认库存查询/条码保存条件不升级为组成前提 |

这七条来自原Luna回答；准确接受/拒绝由旧署名源码审阅提供；程序做认证、有限派生、保存和展示。没有新Luna判断。当前库存、序列号的普通关联继续存在，两个父归属槽仍为null，没有预设归仓库或必不归仓库。

G0补查登记52个源码单位范围：47原单元和5生命周期补查登记，其中原S30 SQL复用。新增非复用正文6921B，复用正文范围529B；源码由28个同源路径的正式冻结Reader认证。批量序列号创建调用链不填仓库、DDL允许NULL，作为后续审阅材料保留；这不是新的归属决定，也不冒充旧模型已读。私有输入1285989B封存原传输字节、前像、原审阅和范围；本次没有模型上下文。

## 生产修改和版本

新增生产类：

- `analysis/knowledge/OntologyReviewedComposition.java`：原位置认证、有限组成、局部隔离和同一五文件序列化；内部Verified由真实Reader签发。
- `analysis/knowledge/OntologyReviewedCompositionPresentation.java`：结构化阅读、Markdown和既定v6对象详情消费同一组成层。

修改四个已有生产类：`OntologyConfiguredRuntime`、`OntologyCatalogPublisher`、`OntologyArtifactReader`、`AtomicCanonicalPublicationEngine`。新增`output-policy-v26.json`，旧策略不改。三个新增直接测试类覆盖有限投影、正式存储合同和私有计划解析；另复用四类当前纠正回归。

实际统一版本为plan-v19/config-v32、producer-v27、`ontology-reviewed-composition-recipe-v1`、`ontology-reviewed-composition-{catalog,coverage,admission,log,source-map}-v1`。保持五文件地址、公共Agent/CLI外层和旧严格读取；未占用父计划预留版本，未变更新Luna提示/输出Schema。Import、SemanticCompletion和Renderer三个历史outer class摘要逐项保持。

## 正式链路与独立读取

完成run：`analysis-run:24dcad8571d824dd960b4f8ace0afb60d557fc7bd2795caec3857f1d4a86afa7`。

实际操作是正式启动器：start→execute-step→五文件安装→关闭进程→新的CLI JVM读取artifact。HTML、结构化阅读、Markdown分别独立重开。使用正式`target/ontology-runtime/classes`及依赖jar，没有tmp/workspace class覆盖；显式Java17，2GiB堆上限。

| 操作 | 实测秒数 | 峰值RSS字节 |
| --- | ---: | ---: |
| 成功start | 32.697 | 998760448 |
| 成功execute-step及发布 | 36.411 | 1010429952 |
| 独立HTML读取/导出 | 43.337 | 1095151616 |
| 独立结构化阅读 | 66.515 | 1143599104 |
| 独立Markdown读取 | 35.379 | 1160429568 |

正常start/execute/HTML三步合计112.445秒；增加两种独立读取验证后合计214.339秒。每项是独立子进程指标，不把它们相加称内存；本组最大RSS约1.16GB（约1.08GiB）。这不是与旧12GB任务的同操作A/B性能试验，不能据此宣称全系统内存降幅。早期失败诊断、编译、测试和浏览器耗时不混入上述正常链路。本轮另有3次失败链的CLI启动（42.451/34.630/33.941秒）及2次定位Java调用；它们的原日志保留，不算成模型调用，也不隐藏在正常成功数据中。

五文件新目录5350894B，HTML5570059B。HTML是正式artifact原字节拷贝，SHA为`236a99cb6d7ef2d6a760b6aba03c5d656d72c100e6bf968a7f4675639c95052f`，不是导出后拼业务数据。结构化层位于`dataset.reviewedComposition`，与HTML的`reviewed-composition-data`及Markdown14种措辞一致。

## 验证与守恒

- 39项直接检查通过，未运行全仓套件。最终正式Maven编译通过；新调用、源码分析、客户构建、数据库均为0。
- 原derivedView去除新增reviewedComposition后与父目录逐值相同，包含原effectiveCatalog、67图、属性、公式、条件、路径、四条修复、三对已采用操作联系及状态。
- 948项保护清单中944个原件SHA不变，4项变化是获准的生产接线Java。旧W/V、全部原raw/请求/审阅、原目录和来源保留。三个历史outer字节身份保持。
- native `ontology-started.json`文件本次前后均334且摘要逐项相同；这是本次可观察文件分母，不重写旧native342历史声明。原边界实验8次启动、采购2/3、财务3/3、库存3/3不变，无新预占。
- 新目录7事实、14说明、4原提案拒绝、2父归属未决与旧审阅精确对应。原关联条件完整保留，状态明确为未自动认定组成约束；没有因字面合法就声称业务语义全对。
- 整批原CONTRACT_INVALID及WITHHELD继承保留。FINISHED表示本次零模型派生执行完成；不是原395项全部语义正确或正式准入。

## 实际HTML点击

使用正式导出HTML在隔离Chromium中真实点击，不注入业务数据或直接调用渲染函数。CUA新标签会话不可用，普通沙箱也拒绝Chromium Mach端口；经本机浏览器/localhost许可后完成检查。失败日志保留。

- 七事实主/子两端14次点击：可见同一factRef、说明、原条件和准确出处；主对象可见属性和所属明细。
- 两库存问题双端4次点击：继续显示尚未认定组成归属，没有新增父对象。
- 四条修复关系4次点击：字段、条件、动作、结果可见。三条库存修复通过已采用显示组l7/l252/l253进入其准确原记录，不将“列表只显示组主记录”误报成结果丢失。
- 页面脚本错误0；原v6模板和图数据保持。原密集标签及SVG鼠标关系误命中仍属独立Backlog，本次没有修模板几何，不声称所有图线点击已全面验收。

## 重要失败和已修接线问题

第一次真实准备被H1/H2历史形状阻断。根因是把无objectRef的RAW_MODEL_RECORD误当对象定义；已分开历史上下文和已认证源证明，并补直接反例。不能通过给旧记录补造objectRef放行。

第一次execute发布失败，run `analysis-run:519af4a5495c552a538834527a48488253fe336fae8cb08ac936214443f0e371`保持FAILED，无输出。根因是新upstream引用未遵守canonical store的ID/SHA排序要求；已观察直接反例RED，修正元数据顺序后GREEN。未排序业务数组、未修改旧摘要或放宽来源门。新零任务run不消耗/重置模型额度。

本次同时观测到旧CLI该分支run FAILED时exitCode可能仍为0，故验收同时核lifecycleState和checkpoint。退出码薄修另列Backlog，不借本范围扩展CLI。

## 保留义务与交付位置

两个库存的有限父范围、原条件的组成适用性、o92共用结构、新v2自主阅读、全局判同、完整算法和鼠标命中仍未完成。G3不授权、不启动第四次阅读，不把缺决定说成源码不存在。

全部请求、原答、失败及原W/V仍原位。新实物集中于`.workspace/ontology-composition-production-handoff-20261102/`：`g0-*.json`、`plan-v19.json`、`completed-run.json`、CLI逐次metrics、`conservation-receipt.json`、`direct-test-summary-final.json`、`browser-receipt.json`及原失败日志。

可转发单文件：`.workspace/ontology-composition-production-handoff-20261102/public/业务本体全景-七条组成正式采用-20261102.html`。本次有限工程迁入完成，不关闭原父计划和未决业务义务。
