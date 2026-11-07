# 本体读取与核验性能薄整改实施计划

状态：P0—P4限定工作已完成，读取局部收益及守恒通过；全局内存与整链吞吐目标仍未解决。依据[最新代码核对F01—F03](evidence-ontology-code-design-reconciliation.md)，只改同次重复读取和不可变材料重复核验；不开展其它正确性改造。

## 范围与不变合同

固定395逻辑范围、53条补充、1006原答及现有正式链；业务新增调用0，不重跑395／2314或客户分析。五公共方法、八步骤、默认Activity／Process、提示／Schema、输出格式、全部来源／canonical门及历史身份保持。正常速度开发调用，遵守Luna测试／Terra生产／Sol设计诊断分工。重型命令串行，只运行直接覆盖测试，不commit／push／reset。当前dirty checkout依赖未入库实现和准确冻结class，保留原状，修改前留精确快照。

## P0—P4及完成门

| 项 | 实施与输出 | 验收 | 预计有效时间 |
|---|---|---|---:|
| P0 | 冻结源树、配置、提示／Schema身份与classpath；相同正式CLI运行旧侧 | 零业务守卫，wall/RSS/GC/JFR及来源／产物准确可定位 | 30—45分钟 |
| P1 | Reader私有核验结果附带controls；Adapter v2不先重复重开；v1原路径保留 | Adapter v2显式step reopen 3→1，严格Reader 2→1；全部拒绝门保留 | 1—2小时 |
| P2 | 材料实例只复用同一不可变corpus对象的成功完整核验 | 首次／不同对象重新核验，失败不登记，并发单飞；逐任务所选引用门保持 | 1.5—2.5小时 |
| P3 | 正式新侧准备／执行发布／inspect／新进程HTML，与旧侧比较；先核入口是否命中优化，另用真实Adapter覆盖受影响路径 | 全五payload和日志／业务／来源／图守恒，独立fresh与WITHHELD保持；控制组与受影响路径性能分开 | 45—90分钟 |
| P4 | 更新生产设计、Backlog和交付，给出正式HTML | 已实现／收益／未完成分别说明，不扩大原17项有限关闭 | 15—30分钟 |

合计4—7.25小时规划估计，开发服务排队及额外故障排查另计。不能将历史18.79分钟／8.684GB当本轮新旧A/B的旧侧。

## 精确实现边界

P1只改`EntryEvidenceReader`和`OntologyMaterialAdapter`：私有核验结果携目录与本次已验证controls，不暴露可由外部构造的可信收据；严格v2复用该结果，Adapter v2依赖严格Reader。独立sourceBasis核验先于业务消费；原owner／controls／basis／module-step一致／所有entry／index／coverage及末项坏数据仍拒绝。公共方法／Directory和通用store保持；新命令／进程fresh。Reader自己的显式module reopen不为追求数字而删除，底层store内部重开另计。

P2只改`OntologyUseMaterials.requireExactOriginalEntries`的局部成功记忆：最近成功corpus用准确对象身份比较，单实例有界、不序列化、不静态缓存。完整核验同步，成功后登记；不同对象即使sourceKey和内容相同也重核；失败不登记。Materials与corpus现有防御复制保持，不新增材料副本。Assembler仍逐任务检查basis、所选源码和引用及真实前置；新进程重新做完整核验。

F02只在同次正式计量中调查原始publication字节的实际驻留／生命周期；仍读取并核验全部entry，保持typed corpus／manifest／coverage。只读选中entry及变更存储返回合同不在本轮；若需要这些才可释放，记录后续设计，不临时扩范围。

## 直接测试与正式比较

- P1先用计数store包装复现重复；正确v2目录相同而调用降3→1；错误owner／controls／来源、坏末项／coverage／module一致性仍拒绝；v1保持。
- P2用不可变corpus的真实相等性比对证明重复全核验消失；同对象多次／并发、不同实例相同sourceKey、错误另一corpus、首轮失败、对外副本篡改均覆盖。不新增模型可见字段或公共监控API。
- 先直接RED再Terra最小实现，再同批GREEN。只测本次Reader／Adapter／材料／装配及对应fresh Reader消费者，不跑全仓。
- 正式CLI用相同Java17／Xmx12g／config／plan／GC/JFR，旧新串行，分别记录prepare、execute、inspect和独立HTML。计量和对照工具复用上批，不增加业务差异allowlist。
- 完整比五payload字节、来源映射、含1006原答的日志、53采用及lineage、全部业务值／条件／引用／数组顺序、图dataset与交互；新run元数据及公开来源标签仅按既有核对规则处理。WITHHELD不自动准入。

## 当前执行状态

- [x] P0准确基线与实测
- [x] P1 RED／实现／GREEN
- [x] P2 RED／实现／GREEN
- [x] P3正式发布／重开／守恒与性能
- [x] P4设计／Backlog／HTML／交付

原答和失败不修改、不清理。所有实物保存于`.workspace/ontology-read-verification-thin-20261025`。最终先把结论合入生产设计和Backlog，再删除仅本计划具名progress，不建立第二份progress归档。

当前直接验证：旧代码24项检查中7项按预期RED（P1四项、P2三项）；同一批新代码24／24 GREEN，另9项具名现有消费者通过，加3项现有首层配置CLI用例，共36项唯一直接检查。包括v2／v1、独立fresh／漂移拒绝、来源与controls、coverage、六线程单飞、不同同源对象重核、失败不登记、防御副本、真实请求及旧工作流／manifest重开。源码仅三个具名生产类及两个新增测试，十九份首个实际加载的受保护class／prompt保持原SHA；Schema／提示／配置未改。旧新正式保存／重开及全内容守恒通过，不把直接检查当全395语义验收。

诊断边界：v2 Adapter的错误controls现在由严格Reader拒绝，内部诊断可由`ONTOLOGY_MATERIAL_INVALID`变为`ENTRY_EVIDENCE_READER_INVALID`，同时多处错误时先遇到的Reader错误可能变化；接受／拒绝条件不放宽，v1路径保持。该变化如实记录，不新增失败分类框架。

## 最终结果与验证路径订正

正式零任务ontology-refinement控制组实际未进入首层Adapter／Assembler。该对照完成了真实发布、新进程重开及全五payload／来源／日志／业务图守恒；15.62→20.39分钟、9.500→8.951GB保留为未命中改动的控制观察，不能归因本批优化。已额外补真实canonical store／冻结请求的339入口Adapter路径：显式step3→1，完整入口及provenance摘要相同，读取进程45.570→23.761秒、RSS3.232→2.188GB。首层实际CLI另3项通过，合计36直接检查，0业务模型调用。

本计划的“减少重复读取／证明”完成；整链全局高内存与吞吐继续Backlog。F02只完成receipt／JFR及生命周期核对，没有改payload返回合同、按选区读取或全局共享。不追加运行挑选好数据。完整实物和准确边界由[交付](../modules/evidence-ontology/read-verification-thin-delivery-20261025.md)拥有。
