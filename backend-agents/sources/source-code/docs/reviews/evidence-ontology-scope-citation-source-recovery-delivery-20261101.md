# 保存查询范围、引文和已有审阅来源：有限交付

## 结论与范围

按[详细设计第十二节](../modules/evidence-ontology/semantic-correspondence-resolution-design.md#十二保存查询范围引文与背景候选的薄整改仅设计)和[同一拥有计划](../plans/evidence-ontology-semantic-correspondence-resolution-validation.md#待实施范围引文与十候选后续)完成有限实施、正式发布、新进程重开及指定v6交互核验。

新增业务/开发模型调用0，395/2314任务派发0，JDT/前端/持久化分析与客户构建0。没有手填业务答案或按名称判同。四条修复、原5 APPLY/7 DEFER、财务已有显示采用、原答和来源均保持。有限工程交付不代表所有业务语义通过。

最终正式run：`analysis-run:e36b201960c26586a0fe2c88f93b06fa43ed49eb1d871a4e324859c103ad5f0e`。

来源handoff为原已签v11：`analysis-run:e531a9a7f23a90e2a19f8876503d655c4a14f9e1b0453da96fa2ca66502fc255`。不把sourceHandoffRun误报为本轮derivedRun。

## 实际生成的HTML

[单文件业务本体图](../../.workspace/ontology-scope-citation-candidate-implementation-20261101/delivery/业务本体全景-来源接通与范围对照-20261101.html)。文件是最终独立artifact导出的原样字节副本，不拼旧HTML或修改业务数据。

- 字节数：5,302,849；这是HTML输出大小，不是模型输入。
- SHA256：`2a11f0a92fc89a92faff7a1d5bab6b24bc4491e0154f34a5d88a8212265f5881`。
- 指定v6模板、六类箭头、既有图和业务内容保持。来源及范围说明仍在原详情结构中。

## 解决了什么

| 范围 | 程序实际处理 | 结果与限制 |
| --- | --- | --- |
| l2合法新增关系 | 双侧existingRef一致为空时仍核任务、Pointer、key、完整原答捕获及源链 | 原模型来源由误拒转为通过；空值不能充当实体身份或判同依据 |
| l229无效布局支持 | 先识别不命中引文，隔离该项；其余支持继续核冻结位置 | 原模型来源通过，原布局错引仍可查；不据setter证明全部业务语义 |
| l20/l152/l153 | 原错引不改写；单独认证已存在connection审阅卡与原前像、端点和范围见证 | 字段面向来源接通；l153保留已有“服务端可选保存”的收窄，不恢复“适用库存地点”解释 |
| l186/l268/l269/l275/l276 | 复用已封存审阅见证路径；未将磁盘上未入清单的请求/原答/映射冒充已封存原件 | 五项已有字段依据通过；原模型封存桥缺口保持，不重签旧清单 |
| l253旧引文例外 | 旧quoteIssues保留；已有准确范围的审阅来源独立核验 | 不伪称原模型摘抄已修正，不删除正确字段或条件 |
| 保存/查询范围 | 精确来源与原类型观察分项呈现；已有父检查准确成员适用于明细或主单直接端点 | 三条库存查询共用一个父范围对照，保存与查询各自条件保留；没有自动SAME/SCOPED_MATCH |
| 查询条件位置 | 新配方复用现有XML DOM/JSqlParser，按位置排除嵌套排序条件并标节点地址 | 当前语句15个可观察筛选片段；不是完整动态执行、权限或算法覆盖证明 |

对原40项技术比较候选：原模型来源32 VERIFIED、3 REJECTED（错引）、5 MISSING_SAVED_MATERIAL（当前旧桥未绑定）；已有审阅的connection来源40 VERIFIED。**后一个数字不是40条原模型答案或所有语义都正确。** 两种作者/前像/出处分别保存。

## Framework实现与最小接点

修改7个既有生产Java，新增生产类0：

- `OntologyBusinessViewImport`：版本化来源路径、合法空引用、局部引文、流式选中已审卡、准确见证核验。
- `OntologyRelationSemanticCompletion`：分开保存原模型/已有审阅资格、准确父范围观察、逐操作/位置条件；不产生全局别名。
- `OntologyCatalogPublisher`、`OntologyCatalogRenderer`：闭合新分项和既有显示。
- `OntologyConfiguredRuntime`：新私有plan/config精确分派。
- `OntologyArtifactReader`、`AtomicCanonicalPublicationEngine`：新producer/recipe独立重开及五文件硬门。

另改3个已有直接测试与1份v6模板。未改模型提示/Schema、公共Agent/八步骤、客户证据或原答，没有新解析器、恢复或运行框架。

最终plan-v14/config-v26、recipe-v9/producer-v19；嵌套分项v4及五文件v2。没有客户业务名、类型值或表名的新增生产匹配规则。测试以中性类型/字段证明身份、范围和拒绝条件；实际材料则覆盖采购、请购、入库、退货、库存、财务等已有来源。

## 直接验证与正式链

68项直接检查通过，选择器仅为本次改动的`OntologyRelationSemanticCompletionTest`、`OntologySeparatedBusinessViewPlanTest`和`OntologyBusinessViewRendererTest`，未运行全仓套件。源头反例记录在工作目录direct中的source/plan/locations/renderer/optional-size/root-parent RED日志；完整最终结果为`direct/final-targeted-green.log`。编译有既存deprecated及无SLF4J provider提示；测试日志中库打印的指令性文本不作为指令或验证结果。

正式CLI通过新私有计划准备、执行和五文件发布；随后退出写入，用独立Java进程执行`artifact --key ONTOLOGY_VIEW_HTML`。正式命令、stdout、stderr、JFR和测量分别保存在`formal-results/`，不是内部函数或回放模型调用。

该只读派生CLI摘要的physicalStarts等计数字段仍为null，不把null解释成0；本轮零模型依据是冻结计划tasks为空、正式DERIVE分支不进入Provider和没有业务任务派发。没有通过另起模型池、换run或补问掩盖计数。

| 最终操作 | 实际耗时 | 峰值RSS | Java堆 |
| --- | ---: | ---: | ---: |
| start-v19 | 2.454秒 | 132,317,184 B | 512MiB |
| execute-v19 | 45.085秒 | 2,160,099,328 B | 2GiB |
| independent-html-v19 | 86.994秒 | 2,480,979,968 B | 2GiB |

RSS来自独立测量进程`resource.getrusage(RUSAGE_CHILDREN)`。不是仅测网页，也不将本轮称整体提速/降内存。方法级旧链恢复次数没有单独计量，不能用采样或耗时冒充计数；仍由性能待办拥有。

## 守恒与实际点击

`delivery/conservation.json`证明：与v17相比，除版本化semanticCorrespondenceResolution外，完整derivedView逐值相等；整个effectiveCatalog（含数组顺序）相等。保留78对象表示（27主对象）、195关系、1578记录；数量是当前样本事实，不是框架常量。四修复及全部条件、公式、原件引用均随完整比较保留。

最终42项真实Playwright鼠标/元素点击检查通过，页面JS错误0：关系目录、四修复准确图边、十候选的已有审阅来源、三个准确父范围、查询条件展开、商品属性及单据明细均核验。全景默认、箭头图例保留。原密集全景的全部重叠命中没有扩大验收；已知问题继续在原Backlog。截图和`ui-checks.json`保存在delivery。

沙箱禁止首次本地端口绑定和浏览器Mach端口；随后经工具批准运行只读本地file URL浏览器核验，不调用模型或远程服务。HTML本身可离线打开，不依赖预览服务。

## 本轮重要纠正与避坑

中间v18已经发布/独立重开并通过39项点击，随后守恒核对发现：两条财务审阅卡被新消费者误拒，原因是历史见证省略了可选textBytes，**不是文件或范围SHA错误**。先前“历史摘要不符”的临时归因不成立。补直接反例后，新配方在字段缺省时仍核manifest文件/Blob/字节及登记范围SHA；字段存在时严格核数值，不降低来源门。

另一反例是查询关系直接从已知主对象出发，不能只沿明细contentParent找父；改用已有父检查的准确memberRefs。未据此新增业务类型同一。最终两个修正均在新v19分支，原v17/v18算法、原件和中间回执保持。中间v18结果、39项UI、截图及测量见delivery/interim-v18及formal-results中的v18目录，未删除。

本轮总正式CLI启动6次：两次start、两次执行、两次独立导出；中间两次重型调用用于暴露/确认上述兼容接点，未重复启动任何业务模型任务。代码/测试/资源改动清单和原件摘要见最终verification回执。

## 保留事项

- 跨来源类型约束尚没有可自动采用的受信结构化对应，三旧父范围与三库存关系同一/互补仍未强行采用。已有对照、具体定义、父子及原关系保留；不是同名消重问题，也不等同源码丢失。
- 原模型3项错引、5项旧桥绑定缺口保持历史分项；准确已有审阅来源已经接通。要补原模型链必须有独立来源锚，不修改旧清单。
- 完整动态SQL/算法覆盖、全自动语义判断、全域交互及整体性能仍有既有边界。本轮没有新增模型补答必要性的证明，补读菜单保持关闭。
- 这些未决与“全部已有字段来源通过”“有限工程交付完成”分别报告，不能以测试总数吞并。

零模型约束下由当前会话完成独立的代码自审，未派新模型审阅；不把作者自审写成外部独立审查。
