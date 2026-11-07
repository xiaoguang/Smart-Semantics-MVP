# 限定目标边与图保真：有限生产交付

本轮已完成批准的薄整改：只有当前范围内已采用的目标边可以归组，其余边完整保留；同记录的不同仓库角色、归属和计算输入不再被全局首边覆盖。复用现有证据、原答及审阅，没有手填业务答案、按名称合并、395阅读或新增模型调用。

**有限图变换通过，不等于全部本体语义正确。** 原始准入`WITHHELD`及历史`CONTRACT_INVALID`保持，不由本次程序检查自动改为准入。设计/计划分别由[第十四节](../modules/evidence-ontology/semantic-correspondence-resolution-design.md#十四已采用目标边的局部替换与其他图边保真有限实施)和[图保真验证](../plans/evidence-ontology-semantic-correspondence-resolution-validation.md#已采用目标边的局部替换与七图保真有限验收完成)拥有。

## 实际新结果

正式run：`analysis-run:c5e46358688ebbe4f081b3b75e4d4e435503a7e526426b6a8a70462326113571`。producer-v21、recipe-v11、规则`scoped-reference-rule-v2`；原plan-v15/config-v27、evidence/selection-v1、分项v5及五文件集合不变。

- [正式Java独立导出的单文件HTML](../../.workspace/ontology-scoped-graph-edge-preservation-implementation-20261101/delivery/业务本体全景-目标边保真与角色恢复-20261101.html)
- [结果与来源守恒](../../.workspace/ontology-scoped-graph-edge-preservation-implementation-20261101/delivery/conservation.json)
- [七图实际点击回执](../../.workspace/ontology-scoped-graph-edge-preservation-implementation-20261101/delivery/ui-checks.json)
- [机器交付回执](../../.workspace/ontology-scoped-graph-edge-preservation-implementation-20261101/delivery/delivery-receipt.json)
- [最终文件与文档核对](../../.workspace/ontology-scoped-graph-edge-preservation-implementation-20261101/delivery/final-verification.json)：242个本地链接及10个新增锚点有效；正式HTML字节保持。

HTML逐字节等于本轮独立CLI输出：5,359,483字节，SHA256 `3dd908301a2d3a0752c6ae8c195e33388ad9091b51adb64d704451d55e232bf1`。不是Python生成业务图，也没有导出后手工补图；私有Python/Node仅做测量、差异和浏览器验证。

## 修复及实际样例

| 原缺陷 | 新程序行为及实际结果 |
| --- | --- |
| l247/l254两种角色都被替成调出role-0 | 分别保留role-0/role-1、`depot_id`/`another_depot_id`及各自路径/类别；七图逐项核验 |
| q147→m52被替成重复单据→m52 | 归属边和计算输入分别保留；弹窗按准确edgeKey显示路径，不以同名判断 |
| m59/m4跨图owner及输入串用 | 不再用外图首边，库存/商品/仓库各图保持原上下文 |
| 非目标边随三对采用一起被重写 | 只允许本图准确采用成员归组；当前67图的全部非目标边对v19结构等值且保序 |
| 无唯一/字段不匹配代表时可能猜替代 | 保留原边并在现有issues给出recordRef/graphPath；正确兄弟继续，模板不再用全局别名隐藏保留的成员 |

四条修复和三对已采用联系保持：商品`material_id→id`、调出仓`depot_id→id`、调入仓`another_depot_id→id`；原财务组保持。整个既有对应报告与v20相同，没有为了修图改业务结论或历史状态。

重新派生使用正确v19与原选择/原答/来源，v20留作缺陷对照。全景177→174仅移除三个获准查询副本；除此之外的66个图与v19完全一致，重复边ID为0。七个曾受影响图为全景、商品主数据、商品仓库当前库存记录、调拨出库单、调拨商品行、仓库和调拨场景。这些数量/ID是样本验收，不是代码业务规则。

## 生产修改范围

| 文件 | 本轮职责 |
| --- | --- |
| [OntologyRelationSemanticCompletion](../../src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyRelationSemanticCompletion.java) | 新规则只查本图准确代表，保留非目标、多角色、输入及顺序；保守缺口回执 |
| [OntologyBusinessViewImport](../../src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyBusinessViewImport.java) | 新规则准备/精确重算、规则与producer配对、复用既有字段叶标识校验 |
| [OntologyCatalogPublisher](../../src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyCatalogPublisher.java) | v21/recipe11分派，原五文件和来源绑定保持 |
| [OntologyConfiguredRuntime](../../src/main/java/org/sourceanalysis/app/adapter/cli/OntologyConfiguredRuntime.java) | 新准备选择保真规则，原DERIVE/空任务执行链复用 |
| [OntologyArtifactReader](../../src/main/java/org/sourceanalysis/app/runtime/OntologyArtifactReader.java) | v21读取/依赖门，旧单依赖分支限制不扩大 |
| [AtomicCanonicalPublicationEngine](../../src/main/java/org/sourceanalysis/app/artifact/AtomicCanonicalPublicationEngine.java) | v21五文件硬门，不放宽来源/原子安装 |
| [原v6模板](../../src/main/resources/org/sourceanalysis/app/analysis/knowledge/business-view-v6.html) | 边名/角色用于文字/title/aria，点击用recordRef＋edgeKey；可见性尊重正式图是否保留成员 |
| [既有直接测试](../../src/test/java/org/sourceanalysis/app/analysis/knowledge/OntologyRelationSemanticCompletionTest.java) | 非目标保真、多角色/输入、跨图、错字段/目标/路径、歧义/范围、改名等回归 |

六个生产Java、一份资源、一份测试，共8个源文件有本轮内容差异；1166份源/测试/资源/构建文件集合未增删。没有新生产类、解析器、Provider、图引擎或第一层改造；CatalogRenderer无需修改。

## 测试、正式链与交互证据

- 七个核心反例实际先失败后通过，见私有`red.log`/`field-red.log`与GREEN日志。失效原因为角色/字段/路径内容被覆盖，不是编译或ClassNotFound。
- **93项定向检查通过：** [88项相关三类](../../.workspace/ontology-scoped-graph-edge-preservation-implementation-20261101/release-targeted.log)和[5项旧Importer边界](../../.workspace/ontology-scoped-graph-edge-preservation-implementation-20261101/legacy-boundaries.log)。未运行全仓套件。新旧names、typed引用、未知端点、旧v13有限依赖、公式前像及来源边界保持。
- 另外6个模板函数场景通过：主图/局部已归组、主图/局部未归组、无关图、旧非SCOPED对应；保留的成员不能仅因别名消失。
- **实际点击38条图边，338项交互断言通过，JS错误0。** 七图均分别点击同记录的两角色及适用的owner/input；核真实命中edgeKey、DOM方向、精确字段、有序路径和角色。四修复、单据属性/明细、目录与筛选均可展开。
- 私有验证器先遇SVG innerText、未滚动具体边、隐藏菜单等脚本问题，四个失败样本及坐标诊断保留在ui。以SVG textContent、实际展开菜单、滚动具体边和屏幕命中检查纠正；没有为此重跑Java或修改正式HTML。不能将它们报成模型/业务失败，也不能用force点击隐藏元素冒充可用。
- 本轮由作者自审；按零模型约束没有另开开发/审阅模型，不伪称独立模型审查。

正式CLI走`start→execute-step→独立artifact`，不是scripted Provider或旧HTML回放。完整命令、冻结配置、日志及JFR在本轮`formal-results`。coverage明确`execution.tasks=[]/modelStarts=0`，不拿CLI摘要中的null当0；原scope只是历史来源分母，没有派发395。

## 原答和来源守恒

同层比较原对象、195关系和1578有效记录及其数组顺序，均与v19相等；四修复逐条相等，23已核增量和出处保留。原对应报告与v20全量相等，三对`COMPLEMENTARY/applied=true`、一个`APPLY_VIEW`及财务组保持。币种、量说明、全局父类型同一性等未被擅自补答。

12份历史受保护原件、7份本轮直接基线及150份旧编译文件摘要不变。归档清单与已签v11嵌入的路径/字节/SHA逐项相同；3,654份归档共3,050,064,041字节另以流式SHA核验，漂移0。归档及最终源检查合计约18.869秒，不把它混成Java时间。

旧v20目录、配置、HTML和原classpath保持；新编译输出独立。当前类/模板字节变化要求新规则重新冻结，不改旧摘要接受漂移。本轮没有额外运行旧v20CLI，也不声称新二进制可以替代原绑定执行旧配方；历史原件仍有原验证实现和参数可定位。

## 实际正式耗时与内存

| 操作 | 耗时 | 峰值RSS |
| --- | ---: | ---: |
| 准备 | 32.124秒 | 2,174,881,792字节 |
| 执行与发布 | 30.761秒 | 1,906,728,960字节 |
| 独立重开及全归档核验HTML | 76.597秒 | 2,528,608,256字节 |

正式CLI实际恰3次，均`-Xmx2g`，没有业务重试。合计139.482秒只是正式运行，不是本轮开发总工时。编译/定向测试的小JVM及本地浏览器另记于日志；没有模型调用或源码分析。RSS含堆外，不能把2GiB堆说成进程仅2GB，也不宣称本轮改善整体性能。

## 仍留事项

- 本轮只证明批准范围内图变换保真及交互，不关闭395全语义、全局类型SAME或完整SQL/状态算法证明。
- q147/m52旧口径说明和是否合卡仍未审定；同名不是自动合并依据。现在正确显示基础量→指标联系，不表示已重新审定公式所有业务边界。
- 原密集标签/随机近邻命中及重复加载性能继续由既有Backlog拥有；本次具体边实际点击通过不等于全图所有坐标都不会点到邻线。
- 历史原准入WITHHELD和语义未全审保持。重要机制和测试器经验已回写设计；不恢复旧全量计划，不新增模型读取。
