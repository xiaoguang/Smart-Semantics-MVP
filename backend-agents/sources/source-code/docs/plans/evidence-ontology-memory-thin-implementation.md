# 本体内存三项薄修改实施计划

> **状态：M1—M3及正式M4验证已完成，结果守恒；整链内存与耗时目标未达。** [交付](../modules/evidence-ontology/memory-thin-implementation-delivery-20261024.md)保留27项检查和回退实测；后继Codec的匹配对照由[独立交付](../modules/evidence-ontology/codec-thin-implementation-delivery-20261025.md)拥有，不能拼接不同批次的数字。下面是已执行计划，不重新启动整改或模型调用。

> 执行方式：按测试驱动和分工开发逐项完成，直接失败→最小实现→通过→同步当前设计；用户已批准实施，不重复请求确认。

**目标：** 减少清单中转副本、逐行核验来源/日志、展示不携raw全文，在同一正式准备/执行/发布/重开链对比wall和峰值RSS。

**设计依据：** [实际加载诊断及已批准M1—M4](../modules/evidence-ontology/memory-loading-diagnosis-20261024.md)。现有Java17/Jackson/canonical writer、Provider、Reader和Publisher直接复用，不新建运行框架。

## 全局约束

- 固定395职责，复用原证据、53条补充、1006原答；新增业务模型调用0，不重跑395/2314或源码分析。
- 所有canonical/UTF-8/重复键/断尾/逐value SHA/集合/来源/范围/基线/图及索引闭合检查保持。不能只验证receipt/header。
- 旧产物不改、不迁版本；旧List解析、public defensive getter、完整reopenRefined继续服务原消费者。新行为仅是内部同次只读所有权和有界校验/展示装配。
- 三次稳定身份额度和正常速度配置不变；开发模型按Luna测试/Terra生产/Sol方向及审阅，业务与开发计账分开。
- 当前未跟踪实现及冻结数据为必要基线，留在既有checkout，不创建缺失它们的新worktree；不commit/push/reset。只运行直接覆盖用例，重型串行。
- 不实施可选Step05验证-only、新global字典、存储格式、全量按需任务库或广泛canonical编码重构。

## 直接验收重点

1. manifest返回/recipe getter的外部修改不反向污染内部身份；原坏图仍拒绝。
2. JSONL行跨读取缓冲、严格UTF-8、CRLF/空行/无末尾LF/重复键/非canonical都与旧入口同判。
3. 来源地图重复ref/坏hash/数量错/错basis等不因逐行释放而漏检。
4. HTML/Markdown不携raw正文，但仍逐条核全部raw/地址；完整基线读取仍保留1006 raw并可纠正。
5. 原业务全数组/条件/顺序/引用、53/1006和source-map原字节保持；正式执行性能和网页性能分别验收。

## 任务

### Task 1：M1 清单内部只读所有权

主要接点：`OntologyPublicationSupport`的manifest读取、`OntologyCheckpointReader.reopenUses`、`UseTaskManifest`内部canonical写出。优先增加一个返回已核typed manifest的内部读取接点，在它拥有的parsed树上处理envelope，去掉两份仅中转的整树深复制；原standaloneDocument保持其防御返回。内部writer不再经复制recipe的Task.toJson；对外toJson/recipe等仍防御。

- [x] Luna添加直接行为/身份/隔离负例，明确新接点缺失的RED；不写计时阈值或脆弱私有字段断言。
- [x] root串行确认RED，Terra最小实现，再测通过。新6项＋原6项manifest直接检查通过，证据在本轮verification/m1-*；正式性能见已完成M4，收益与回退分别报告。
- [x] 审阅spec/质量，核全部原身份与拒绝条件，更新当前设计。fresh M1任务审阅两项PASS，正式324MB旧原件的跨版本身份已随M4通过。

### Task 2：M2 来源映射与日志逐行核验

主要接点：`ImmutableBytes`只读流、`OntologyPublicationSupport`增量canonical JSONL遍历、`OntologyArtifactReader`v3校验。每行复用原canonical解析和检查；回调结束可释放行。旧返回List的入口保留。不得暴露可修改backing array；不新增2.45MB硬门，该数字仅是现有最大行实测。

- [x] Luna添加只读流/增量遍历/与旧解析接受拒绝等价及source-map坏行反例；root确认RED。独立真实发布fixture另行通过，避免缺入口掩盖样例错误。
- [x] Terra实现stream及Reader校验，保持全部header/行hash/ref/计数/归属检查，root串行GREEN。最终27项直接检查全部通过（含transferTo不可变回归）。
- [x] 审阅并更新真实消费者合同，覆盖现有原件及新负例，不把无大List等同业务正确。fresh M2/M3 spec／质量PASS；实际存量大原件已在M4守恒核对通过。

### Task 3：M3 展示不携raw正文

主要接点：`OntologyArtifactReader.readRefined`与refinement log读取。HTML/Markdown走验证所有raw和决定地址、仅装配业务目录的private分支；完整public reopenRefined仍复原全部raw用于后续纠正。无需改变浏览器Schema或当前图内容。

- [x] Luna通过实际artifact/完整重开设计等价与raw损坏负例，root确认缺入口RED；完整2raw及晚行样例本身通过旧Reader。
- [x] Terra最小接线，root串行GREEN；审阅raw数量/历史可查性、独立读取fresh和版本兼容。
- [x] 更新设计与backlog，不删除技术状态或旧重复业务属性来制造性能/正确性通过。实际v3 Reader分派已审阅，完整公开reopen仍保raw。

### Task 4：M4 正式对比、守恒及交付

- [x] 冻结旧classpath和源/产物SHA，使用同一plan、policy-v2、配置及零generation guard运行旧代码：start→execute-step→inspect→独立artifact HTML。准确收据为`.workspace/ontology-memory-thin-implementation-20261024/baseline-native-report.json`；这是before基线，不是优化结果。
- [x] 仅编译/测试受影响生产文件及直接用例；保存每次RED/GREEN、源码和实际首个classpath类定义。final-transfer-safe-green 27／27，final-runtime-code-manifest绑定7相关源／首类定义。
- [x] 新代码同样正式运行，分别报告准备、执行发布、独立HTML的wall和macOS wait4最大RSS；JFR诊断数据不代正式A/B。
- [x] 对账catalog/coverage/admission全值、业务数组/条件/顺序/引用、53补充/1006原答、source-map字节、HTML dataset及图；正式准入WITHHELD保持。1006原答另比整份实际refinement日志字节／SHA及顺序，不能仅比coverage数量。
- [x] 重要发现更新诊断/当前设计与backlog，写交付及更新HTML链接，精确清理当前计划临时progress，保留全部原件。

约3.25—5.25有效小时为原规划，正式实际耗时及收益另报；1—3GB下降仅估计，不作为已验证事实。若只改善网页，须明确正式execute未改善，不能扩做未批准的大重构或偷偷削减来源检查。

## 预检与当前状态

M1/M2共享PublicationSupport，M2/M3共享Reader，生产修改依次合入；测试作者可提前写独立类。重型运行全部由root串行。输入/接口/Schema/业务流程无冲突；开发授权与用户“零业务模型”不矛盾，两类调用单独记录。

当前：四项实施／验证工作均完成。真实RED、最终27项直接检查及最终审阅通过；正式before和最终after均完成准备／发布／独立重开。全部业务／原答／来源／图守恒，0新业务调用。正式峰值仅8.842→8.260GB（降6.6%），准备＋执行耗时25.50→49.76分钟（增95.2%），**整体性能目标未达成**；独立HTML省内存不能代替正式执行收益。旧不安全流候选因修复中断并保留，未续跑或混入最终数据。实际报告和HTML由[交付记录](../modules/evidence-ontology/memory-thin-implementation-delivery-20261024.md)拥有，不扩大395语义或原Backlog关闭。
