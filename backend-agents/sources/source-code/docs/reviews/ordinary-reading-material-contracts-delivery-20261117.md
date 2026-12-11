# 普通材料合同整改与从源码真实全链：交付

## 完成结论

本批九个既有生产Java owner及一份新说明资源已经实施，44项直接检查通过。[生产范围核对](../../.workspace/source-to-final-contract-remediation-real-e2e-20261117T141031Z/audit/final-production-scope.json)逐个比较实施前1476个文件成员和全部新增src/main文件；[固定构建核对](../../.workspace/source-to-final-contract-remediation-real-e2e-20261117T141031Z/audit/final-fixed-build-verification.json)确认九个编译owner及新资源与最终JAR相同。实际运行暴露的Runtime campaign字段漏传只移动原防御复制位置，另6项直接检查通过；没有增加业务语义校验、改采集器、改首轮/二层回答Schema、改Provider、改预算框架或另做页面。

本次从源码重新冻结、同源官方Maven导出、新前端/Java采集、SQL分析和材料组装，真实完成40 LOCAL＋16 REFERENCE＋17 COMPUTATION＋3 BUSINESS_BINDING，再由48个程序生成范围完成48 READ＋48盲CHECK。写进程结束后，四个独立CLI/JVM读取并导出JSON、覆盖表、Markdown和指定模板HTML。**工程全链已运行结束，识别质量不退化不能宣布通过。** 模型遗漏和分歧原样保存，不以程序补业务答案。

新目录为608条原始模型记录，571条两答共同支持、6条共同未知、31条分歧；全部NOT_APPLIED，目录CANDIDATE_UNREVIEWED，admission WITHHELD。共同支持不是571条已证正确，也没有自动纠正或采用。

## 可直接打开的产物

| 阶段 | 实际文件 | 作用 |
| --- | --- | --- |
| 新源码准备 | [源码结果](../../.workspace/source-to-final-contract-remediation-real-e2e-20261117T141031Z/stores/runs/analysis-run--5ca51dae132f4d5279a5460a800180ac4a1cb1b6b1c9fb15b7e101b67bf010a7/steps/01-verified-source-inventory/source-preparation-result.json) | 719文件：686文本、33媒体；805个清单项，目录名不当作版本证明 |
| 新技术材料 | [正式入口索引](../../.workspace/source-to-final-contract-remediation-real-e2e-20261117T141031Z/commands/13-entry-evidence-index/stdout)、[前端覆盖](../../.workspace/source-to-final-contract-remediation-real-e2e-20261117T141031Z/commands/14-frontend-evidence-coverage/stdout) | 339入口均带限制组装；本轮40请求仍有运行时绑定限制，未借用历史91条索引 |
| 首轮局部结果 | [40份LOCAL](../../.workspace/source-to-final-contract-remediation-real-e2e-20261117T141031Z/stores/runs/analysis-run--1d82bbd4152870e1995b777bd64a6f2844b604a3421de646759fff6bfdc95718/steps/06-flow-interpretation/modules/12-ontology-single-recognizer/ontology-single-results.jsonl) | 412条；真实新请求、Schema/raw/校验报告在同根journal保存 |
| 首轮联合结果 | [联合目录](../../.workspace/source-to-final-contract-remediation-real-e2e-20261117T141031Z/stores/runs/analysis-run--213deacae2c16963889c1dcfc1482fd0dcf6683172864fb78ccca36b0d24405c/steps/07-repository-knowledge/modules/06-ontology-catalog-publisher/ontology-catalog.json) | 36份新回答、196条；3个bindingResults为空也按原形保存 |
| 第二轮最终结果 | [最终JSON](../../.workspace/source-to-final-contract-remediation-real-e2e-20261117T141031Z/exports/final-ontology.json)、[覆盖](../../.workspace/source-to-final-contract-remediation-real-e2e-20261117T141031Z/exports/final-coverage.json) | 608原值＋两份独立意见，主要验收依据 |
| 人可阅读的出口 | [Markdown](../../.workspace/source-to-final-contract-remediation-real-e2e-20261117T141031Z/exports/final-ontology.md)、[固定模板HTML](../../.workspace/source-to-final-contract-remediation-real-e2e-20261117T141031Z/exports/final-ontology.html) | 仅机械展示本次新数据；CLI stdout原字节，无旧答案拼接，无浏览器操作 |
| 来源与运行 | [准确运行ID](../../.workspace/source-to-final-contract-remediation-real-e2e-20261117T141031Z/runs.json)、[导出SHA](../../.workspace/source-to-final-contract-remediation-real-e2e-20261117T141031Z/operational/final-exports.json) | 每阶段由实际返回值续接；不是框架固定运行编号 |

## 三项整改如何被真实消费

1. 普通literal规则已进入76份当前首轮实际systemInstructions。程序仍核源码声明、保留范围及连续原句，不再要求模型复写紧邻前后源码。旧冻结/旧报告按原规则读取。
2. 96份第二轮实发evidenceMaterial逐值等于对应新首轮owner保存的紧凑模型表示，完整basis仍认证。没有为核对重新展开已有共享材料。
3. 1216个两侧输入记录实例都保留category、recordRef、nativeRef、value；准确原数组编号由程序运输，不按名称重新绑定。48对READ/CHECK仅顶层taskRef不同，其余完整输入一致，CHECK未包含本组READ答案。

[实际使用及C01—C13清理审计](../../.workspace/source-to-final-contract-remediation-real-e2e-20261117T141031Z/audit/usage-and-cleanup-current.md)列九owner、CLI、策略、资源和helper的证据等级。class加载不能代替方法调用证明；一次未使用不等于死代码。旧Python/替代页面已退出正式链，公开接口和历史读取仍有保留消费者，本次没有新增完整方法删除资格，不能宣传全项目0冗余。

## 守恒、预算和构建边界

- [最终同run保真](../../.workspace/source-to-final-contract-remediation-real-e2e-20261117T141031Z/audit/current-final-preservation.json)：76份当前首轮raw、608原值与来源、96份二层raw的1216完整意见及task/response摘要与正式JSON相等，差异0。原epoch初批40没有混入最终目录。
- [旧原件守恒](../../.workspace/source-to-final-contract-remediation-real-e2e-20261117T141031Z/audit/final-historical-conservation.json)：7706份声明的受保护文件0漂移，包含已有修复/采用/来源/历史；这是旧件保持，不代表新识别已重新证明全部旧业务结论。
- [模板守恒](../../.workspace/source-to-final-contract-remediation-real-e2e-20261117T141031Z/audit/final-template-and-export-verification.json)：两层非数据字节与指定资源逐字相同，HTML608原值、608双意见记录、来源和任务与JSON相等；四出口都是正式CLI stdout原字节。
- [预算与历史](../../.workspace/source-to-final-contract-remediation-real-e2e-20261117T141031Z/audit/final-budget-and-history.json)：实际共212次业务启动，原批40保留但不用于最终链；当前链172＝76＋96。原40＋1950后继上限＝1990业务额度，另10诊断预留未用；剩余业务1778、在途0、未知启动0、历史计数不重置。
- [构建转换](../../.workspace/source-to-final-contract-remediation-real-e2e-20261117T141031Z/operational/runtime-epoch-transition.json)：用户明确批准两个固定构建阶段。原209 JAR/声明及40答保持；新78cde JAR用于后继首轮/二层/最终导出。1870个JAR条目仅Runtime.class不同。不能称整轮单JAR验收；Skill默认固定构建规则没有被静默改成随意切换。P3真实旧完整目录重开属于第一段209构建；新78cde的额外旧读取实证为一条LOCAL，不能把它冒充全部历史格式动态验证。

原06采集失败、20准备失败、19未获准启动、旧18仅QUEUED均保留，不伪造成功或补写历史。07按所需权限完成新采集；20的配置运输根因经过RED/GREEN及真实prepare再验证后才续接。没有因模型语义错答而自动重发。

## 质量比较与未通过项

[完整三域结论](../../.workspace/source-to-final-contract-remediation-real-e2e-20261117T141031Z/audit/new-old-recognition-comparison.md)按实际输入、原答和正式JSON逐项说明。旧错端点两条在本轮没有对应新答，不能称已经修好；旧22条超限范围本次生成12条并有双答，不等于旧22条逐项修复。

[采购原输入和原答](../../.workspace/source-to-final-contract-remediation-real-e2e-20261117T141031Z/audit/current-joint-summary.md)、[财务/库存逐项旧新比较](../../.workspace/source-to-final-contract-remediation-real-e2e-20261117T141031Z/audit/finance-inventory-recognition-comparison.md)、[五范围机械对比](../../.workspace/source-to-final-contract-remediation-real-e2e-20261117T141031Z/audit/current-five-scope-comparison.json)保留实际请求、源码、typed端点、原答及final位置，不使用HTML判断业务。

- **采购：出现明确输出缺项。** 同一页面调用旧LOCAL有10条，本次全空，且unknowns/unresolvedScope为空。selector、linkNumber回填、preNumber−finishNumber、linkId、purchaseBySaleFlag及Controller根方法确实已交付；不能说成缺代码。同用途其他原答的8条关系不能自动当作补回本条。没有受控对照，不能断言literal策略是唯一原因。
- **财务：计算主干仍在，范围和关系发生变化。** 客户期末应收的preNeed、realDebtMoney、allNeedGet源式及新measure保留；客户实体扩写为客户/供应商，部分旧类别改作其他类别，creator筛选的typed目标新填为组织。后者不因“不是数据库FK”就自动算错误，当前也不能据两答支持认定已正确。付款符号、单位及全账口径未证。
- **库存：部分旧局部关系没有独立重现。** 当前waitBillList实际SQL的单据头—明细、明细—商品连接仍在材料中；旧LOCAL有对应独立实体和关系，本次未完整登记，改成单据—仓库概括。待处理单据计数核心重现，压缩跨行引文改为两段可定位原句是出处表达改善，不足以抵消其他缺项。其他完整XML query中的连接不自动算当前用途的旧正确主张。

608条已有记录都有双意见，但12份全空LOCAL的“漏识别”本身不在ALL_MODEL_RECORDS的记录核对槽内。三锚物理源码/交付正文集合相同，完整捕获输入不同；两个joint对照另有顺序变化或尚未证明准确根成员全等，不能称受控因果实验。没有总体真值集，不报整体准确率。**因此本轮能确认工程和数据保存正确，不能确认新识别不严重退化，也不能把所有缺项归因于单一代码变化。** 后续只能以有界粒度/提示/模型阅读对比提高精度，不增加专用语义规则。

## 资源与剩余Backlog

[逐命令资源](../../.workspace/source-to-final-contract-remediation-real-e2e-20261117T141031Z/metrics/final-resources-and-starts.json)保留33份命令结果和两次失败。关键wall/峰值RSS：新采集5465.86秒/约3.22GiB；新40LOCAL605.16秒/约2.40GiB；联合529.12秒/约4.11GiB；二层1135.05秒/约3.07GiB；四项独立导出分别62.49、63.06、63.38、64.77秒。始终4GiB堆，未加堆。测量是每命令RUSAGE_CHILDREN最大RSS，不是全系统并发总RSS；未记录完整GC或全部底层读取计数，不虚报系统性能百分比。

[Backlog](../supplements/evidence-to-ontology-improvement-backlog.md#本次材料整改真实全链后的明确剩余边界)保留：模型漏识别/分歧、空任务复审边界、默认cohort8与未来硬6配置、原旧JDT内部cause缺证、旧粗失败报告、公开/历史兼容、未测性能字段。它们不自动转成新增代码/调用任务，旧父计划失败/暂停/未决不改。交付未提交或推送用户大工作树。
