# 四目标产物与v6业务图：输出层级差异核对

## 纠正后的结论

新文件确为真实四目标累计publication的独立Reader导出，来源和四个PATCH没有造假；但它是fresh候选投影，不是实验版第二层整理后的业务本体图。**四目标执行链通过；用户指定v6业务输出标准未通过。** 上次仅核字段、端点及点击可用，不足以把整图作为对齐v6的交付。

本次只读核对HTML数据、源码及当前浏览器画面；未改生产、未改两份HTML、未跑Java、未派发业务模型。

## 实物对照

参照：`.workspace/ontology-zero-model-catalog-remediation-experiment-20261028/业务本体全景-v6目录与归属核对版.html`。其外层data是采购定向核对，完整业务图在historicalHtmlBase64内，不能只数外层3个typeViews。完整数据69个对象面向：27业务主体、19内容、9观察、8参考、3上下文、2支持、1技术；全景显示37个节点，6个业务场景。191条关系、23条已核Luna增量、19个内容入口及属性去重/归属处理均有实物。

新文件：`.workspace/fresh-recognition-thin-remediation-20261029/share/业务本体全景-四目标真实纠正-20261030.html`。顶层395对象全部缺displayRole，全景直接395节点；商品52份、仓库40份、采购订单8份。同名计数仅说明重复展示，不作为语义合并决定。scenarios/typeViews/typeRelations/latestReviewed均为空；memberEvidence仅有本次4条修正；只内嵌1份明细。四条修正正确存在不能补足这些差异。

不能把两个不同识别批次的属性/关系数量差直接称为逐条丢失，也不能据此断言这些候选已被泛化。可直接确认的是：新分支没有生成和消费旧实验的二层业务展示结构。

## 代码根因

1. OntologyRecordCorrectionLoop.projectProtectedPatchView（1102）调用OntologyFreshCandidateView.project(parent.input(), effective)，重新生成fresh投影；1103—1107从前一derived只保留memberEvidence，没有继承/重新运行整套第二层业务视图整理。
2. OntologyFreshCandidateView.projectWire（243—249）只分类复制normalizedRecords，不产生业务typeViews、整理关系、latestReviewed及业务场景。已有projectWithLocalDetailContent（253—257、338—416）能处理LOCAL已知的DETAIL归属，但当前protected分支没有调用；这只能解释部分明细缺口，不能替代全部归一。
3. OntologyBusinessViewImport.deriveRetained、OntologyRetainedViewProjection、OntologyBusinessViewDerivation的既有受审/归一消费链没有被本条v10通路调用。
4. OntologyCatalogRenderer.htmlFreshCandidateView（296—310、325）确实使用business-view-v6.html，但只渲染传来的fresh数据；businessBrowserDataset（648—650）读取不存在的typeViews/typeRelations/latestReviewed，按空数组展示。模板复用不能证明整理机制复用。
5. 正式Reader重算和哈希一致证明存储/来源自洽，不能证明选用了正确的业务输出层级。当前导出目标能成功，不代表已过v6业务图内容验收。

## 后续修正边界（本次未实施）

应在实际新原答及四条已发布PATCH之上执行已批准的第二层归一、内容归属、关系卡、已核事实及来源闭合，再从该派生业务目录导出；候选原件留详情，不能把全体候选当业务全景。不能按名称消重、直接拼旧HTML答案、把旧ID上的23条事实未经来源重绑贴到新ID，也不能只换CSS或只调用一个明细折叠方法就声称完成。

先做一个能证明业务输出层级和真实前置交接的零模型范围核对；缺少真实已核决定时明确保留，而不是默认自动SAME。首个继续门应同时核主对象分类、内容归属、关系端点与详情、业务场景、已核事实及来源；不是仅四条字段或模板哈希。无需为这个展示/交接缺口重读395项。
