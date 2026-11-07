# 限定读写对应采用：生产交付与验证

本轮有限实施完成：生产程序从既有原件、类型事实和已审字段依据生成一个用途适用决定，采用三对库存保存／查询互补关系。正式发布、独立重开、v6模板导出和实际点击均通过。没有新增业务、开发或审阅模型调用，没有重跑395项，没有手工补业务答案或按名称合并。

**这是限定范围的对应采用，不是全局本体SAME，也不证明全部业务语义正确。** 原正式准入`WITHHELD`、旧提案和历史状态保持。拥有设计为[第十三节](../modules/evidence-ontology/semantic-correspondence-resolution-design.md#十三业务类型查询用途与读写对应采用有限实现)，拥有验证计划为[限定采用部分](../plans/evidence-ontology-semantic-correspondence-resolution-validation.md#业务类型查询用途与读写对应采用有限验收完成)。

## 实际输入、决定和业务效果

基线为正式v19 `analysis-run:e36b201960c26586a0fe2c88f93b06fa43ed49eb1d871a4e324859c103ad5f0e`，沿用原已签v11交接。程序核对封存请求、原答、准确成员及字段/动作审阅卡，不解析参考HTML灌入当前结果。

G0确认：保存用途r2已有`type=出库/subType=调拨`，查询用途r3已有`subType=调拨`；r3完整SQL与当前查询见证逐字一致。较宽查询在该已知业务类型中适用，不等于其结果集与全部保存实例相等。类型范围三处共核一次，不要求运行时具体选中了哪张单据。

| 实际旧关系与新查询 | 有来源的连接机制 | 本轮正式结果 |
| --- | --- | --- |
| 商品引用l7与当前商品查询 | `jsh_depot_item.material_id → jsh_material.id` | `COMPLEMENTARY`，已采用；保留条码及商品扩展等额外保存事实 |
| 调出仓引用l252与当前调出仓查询 | `jsh_depot_item.depot_id → jsh_depot.id` | `COMPLEMENTARY`，已采用；调出角色保持 |
| 调入仓引用l253与当前调入仓查询 | `jsh_depot_item.another_depot_id → jsh_depot.id` | `COMPLEMENTARY`，已采用；不能与调出角色折叠 |

共享用途决定为`APPLY_VIEW`，三对`applied=true`，原财务显示组保留。新主比较、采用回执和业务投影一致。保存校验与动作、查询日期/权限筛选、排序分页控制分别显示，不合成共同业务前置。业务全景边数177→174，仅组织这三对；原195条关系及独立查询视角仍保留。

旧“尚未判同”不再阻断已经成立的有限联系；`TYPE_IDENTITY=NOT_REQUESTED`、`QUERY_RESULT_COVERAGE=NOT_VERIFIED`仍是准确边界。保存与查询没有被发明为新的业务推进动作。

## 最小生产改动及消费者

| 既有位置 | 本轮职责 |
| --- | --- |
| [OntologyBusinessViewImport](../../src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyBusinessViewImport.java) | 正式选择→归档类型/字段/审阅事实；精确前像、来源与资源绑定；受保护上下文；独立重开重算 |
| [OntologyRelationSemanticCompletion](../../src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyRelationSemanticCompletion.java) | 有限类型适用、字段/目标/角色比较、逐对采用、局部拒绝及业务范围内图投影 |
| [OntologyConfiguredRuntime](../../src/main/java/org/sourceanalysis/app/adapter/cli/OntologyConfiguredRuntime.java) | 原DERIVE分支准备和执行；准确base/handoff交接；显式归档核验及正式导出 |
| [OntologyCatalogPublisher](../../src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyCatalogPublisher.java) | 新封闭版本、准确上游回执及既有五文件保存 |
| [OntologyArtifactReader](../../src/main/java/org/sourceanalysis/app/runtime/OntologyArtifactReader.java) | 新分派和受限依赖重开，保留旧分支限制 |
| [AtomicCanonicalPublicationEngine](../../src/main/java/org/sourceanalysis/app/artifact/AtomicCanonicalPublicationEngine.java) | 新producer接受门，不绕过原子安装及来源核验 |
| [OntologyCatalogRenderer](../../src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyCatalogRenderer.java) | 读取同一正式分项报告，不在展示端自行判同 |
| [原v6模板](../../src/main/resources/org/sourceanalysis/app/analysis/knowledge/business-view-v6.html) | 沿用布局、六类箭头；补分项采用、保存/查询独立操作和条件 |

实际新增差异：七个既有生产Java类、一份模板、三份直接测试。源码基线集合1166份未增删，11份有本轮内容变化；没有新增执行框架、源语言解析器、模型Schema或提示变更。历史可逆JSON仅按其既有协议恢复，SQL使用已有DOM/JSqlParser，不重跑源码分析。

私有plan15/config27、recipe10/producer20、分项报告v5、`ontology-scoped-reference-evidence-v1`统一接通；原五文件集合和旧版本严格读取不变。调用方只选准确引用，不提交预写SAME/COMPLEMENTARY。事实在执行及重开时从已验证基线重算并精确比较，绑定规则实际类与模板摘要；外部不能自造VerifiedScopedReferenceContext。

## 验证实物与准确通过范围

- **G0：** [事实核对](../../.workspace/ontology-scoped-read-write-adoption-implementation-20261101/g0-audit.json)与生产事实生成分开。G0不是采用答案，也不作为生产结论输入。
- **84项直接检查通过：** [最终输出](../../.workspace/ontology-scoped-read-write-adoption-implementation-20261101/release-targeted-green.log)。三个直接修改测试类为OntologyRelationSemanticCompletionTest、OntologySeparatedBusinessViewPlanTest、OntologyBusinessViewRendererTest；另精确运行ImporterTest的五个直接相关边界方法，没有运行全仓套件。
- **正反例：** 合法决定实际采用；条件分列；同名/改名不影响身份判断；错字段/前像/角色/类型与缺审阅不采用；坏兄弟不抹正确项；原DIFFERENT不被新失败降成UNRESOLVED；nodes与真实nodeRefs两种图形状都覆盖。原旧Reader、有限依赖、字段和方向引用回归保持。
- **正式正例：** 实际CLI准备→执行发布→退出→独立CLI重开导出。不是反射夹具或复用预写HTML冒充正式采用。
- **51项实际点击通过：** [点击回执](../../.workspace/ontology-scoped-read-write-adoption-implementation-20261101/delivery/ui-checks.json)。检查全景、目录、箭头筛选、三个目标SVG边的真实指针命中及选中标题、保存/查询字段与条件、单据属性/明细、第四条财务修复和页面异常。不是仅检查DOM存在，也没有合成DOM事件冒充点击。
- **作者自审：** 核对新旧版本门、规则冻结、明确冲突保护、真实图结构和独立artifact消费者。按本轮零模型约束没有调用独立开发/审阅模型，不把作者自审称为独立模型审查。
- **交接文档：** 六份拥有设计、计划、导航、Backlog及本回执的240处本地链接目标存在，相关源码/资源/测试/文档的`git diff --check`通过；HTML仍与最终独立CLI输出逐字节一致。

最初额外选择的旧边界测试未编译而报告ClassNotFound；定向编译该测试及所需测试辅助后五项通过。失败日志保留。测试输出中的SLF4J缺Provider提示不影响断言；测试库输出的指令性文字未被当作任务指令。

## 正式结果、HTML与来源守恒

最终发布：`analysis-run:41bbe8a73fb2a0eadc9052f01deae38b14b05f458fa53262fca1629cf06f7461`。

- [正式链路实际导出HTML](../../.workspace/ontology-scoped-read-write-adoption-implementation-20261101/delivery/业务本体全景-限定读写对应采用-20261101.html)
- [机器交付回执](../../.workspace/ontology-scoped-read-write-adoption-implementation-20261101/delivery/delivery-receipt.json)
- [结果及来源守恒](../../.workspace/ontology-scoped-read-write-adoption-implementation-20261101/delivery/conservation.json)
- [库存业务图截图](../../.workspace/ontology-scoped-read-write-adoption-implementation-20261101/delivery/库存业务图-限定对应.png)
- [保存/查询独立操作截图](../../.workspace/ontology-scoped-read-write-adoption-implementation-20261101/delivery/保存与查询-字段及独立条件.png)

HTML为独立正式artifact进程stdout的逐字节副本，5,359,179字节，SHA256 `d70698c8301f67a06180b32e3aba6cab2523636a71beb925ef6da1a71af7c417`。没有导出后手工修图。

与v19比较：78个对象表示（其中27个主业务对象）、195条原关系、1578条其余原记录的内容、顺序、出处及四条修复不变；除新对应报告和受保护图投影外，其余视图字段不变。12份受保护原件SHA保持；3654项封存归档共3,050,064,041字节逐文件SHA保持，漂移0。新覆盖回执任务为空、modelStarts=0。全部已有原答、作者、历史状态和准入保留，不把执行成功写成全语义通过。

## 实际耗时、内存与运行次数

| 最终正常CLI阶段 | 耗时 | 峰值RSS |
| --- | ---: | ---: |
| start：准备并冻结事实 | 34.944秒 | 2.101GB |
| execute：受保护采用并正式发布 | 30.415秒 | 2.058GB |
| 独立artifact：全归档核验并导出HTML | 72.038秒 | 2.425GB |

均使用`-Xmx2g`，RSS为进程实测、非Java堆占用；测量取独立单子进程的resource.getrusage，不把网页进程替代正式CLI。最终正常路径三次约137秒，仅表示正式运行时间，不是本轮开发工时。

**本轮实际11次CLI启动，其中10次峰值超过1GB，不是总共只调用三次。** 首轮包含一次`--run-id`误用（真实参数为`--run`，约1秒解析失败，无执行）和一次独立HTML旧归档路由失败；真实nodeRefs投影修正后第二套三次；明确冲突保护补齐后最终第三套三次。全部准确argv、JFR、stdout/stderr及测量在[formal-results](../../.workspace/ontology-scoped-read-write-adoption-implementation-20261101/formal-results)保留。中间最高RSS约2.487GB，没有使用12GB堆或重读395。小型编译/直接测试进程另属验证，不混充业务阅读任务。

## 重要机制结论及仍留Backlog

- **原菜单漏项不是无关系。** 三个旧候选原先不在审阅菜单，不能把NO_PROVEN当成已审NO_LINK。现在依已有类型/字段/审阅事实生成新主题决定，旧提案保持。
- **完整源与受信面向分工。** batchInsert含foreach，已有有限写绑定提取不支持；本轮不另写解析器、不编造新增写证明，采用已有已审连接/约束/动作面向及冻结见证。
- **真实数据形状必须贯通。** 初始夹具只有nodes，正式图主要使用nodeRefs；补真实反例后重新正式发布，不能以夹具通过代替正式图正确。
- **独立导出仍有消费者门。** 新plan有效的base引用与原handoff字段分开，旧全归档辅助函数误取空字段导致NPE，以JFR定位后修正；未撤销全归档核验。发布通过不代表artifact全部路径已通过。
- **新拒绝不能毁旧决定。** 新对失败不得把已有明确DIFFERENT改成UNRESOLVED；真实反例RED→GREEN后最终重验，正确三对及四修复保持。
- **仍未覆盖：** 复杂类型/转换范围、无审阅时自动语义判断、完整调用→SQL/状态算法证明、准备端全部缺口的逐记录隔离、395全语义。原全局类型身份未请求、查询结果覆盖未证明，正式WITHHELD保持。
- **仍有性能和交互义务：** 显式归档导出仍存在同进程重复重开，未埋点得到准确次数，不宣称本轮已解决整体加载性能。密集边文字仍拥挤；q147基础量和m52指标同名“调拨金额合计”，保留各自定义，未以名称合并。目标点击通过不等于全图布局全部解决。
- **进程处置：** 用户截图中的PID89708两次只读核查均已不存在，未发送终止信号，不能谎称执行了kill；本轮正式Java及浏览器验证进程均已结束。

上述保留项由[Backlog对应章节](../supplements/evidence-to-ontology-improvement-backlog.md#current-view-source-scope-operation-qualification)及[性能边界](../supplements/evidence-to-ontology-improvement-backlog.md#current-view-scoped-adoption-performance-boundary)拥有。未恢复其他全量计划或开放新模型任务。
