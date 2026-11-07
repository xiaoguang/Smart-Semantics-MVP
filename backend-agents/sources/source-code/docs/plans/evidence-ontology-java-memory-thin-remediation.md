# Java内存薄整改：设计与实施计划

状态：**先行薄改工程门已通过；12g正式链与守恒通过；8g读取Java0，HTML测量因诊断污染拒绝；≤7.0GB峰值目标未达**。本支线已并入原14项计划的单元12，作为单元13正式交付及单元14真实业务阅读的前置门。本支线不重跑395项、不重新分析源码，业务模型预算为0；按用户要求继续原plan，未达峰值目标留在backlog，准确状态见第九节及主进度。

**Goal：** 减少同次准备的重复读取和派生发布的中间树副本，在保留完整结果、原答和独立来源核验的条件下，使现有零模型正式交付稳定完成。

**Architecture：** 沿用当前Reader、Input、Overlay、Publisher和canonical store。只改变同次已核对象的私有交接、方法内部的快照次数和不可变typed对象的重复往返；不引入缓存、存储格式、公开信任对象或另一套执行器。

**Tech Stack：** Java 17、现有Jackson与不可变合同、已有定向Jupiter测试、现有CLI计量包装器。

**Spec：** 本文件设计段；来源为`docs/plans/evidence-ontology-audit-remediation-design.md`的AUD-12、既有内存诊断及当前生产调用链。本文是AUD-12的有限实施子计划，不另定义本体业务合同。

## 一、真实基线及其边界

| 数据 | 实际值 | 可以证明什么 |
|---|---:|---|
| 本次旧v4冻结配置 | 325,421,301B | 冻结配置本身很大，区别于模块文件 |
| v4 `ontology-catalog.json` | 325,360,688B | 每次Reader需处理的大目录 |
| results / source-map / coverage / admission | 2,866,821 / 29,200,642 / 272,480 / 624B | 一次模块重开不只读目录 |
| 一次完整v4模块重开的五件载荷 | **357,701,255B** | 两次冗余打开约多读715,402,510B载荷，尚不含文件封装与前置 |
| 已完成的真实v5 start | 707.911秒；峰值RSS 8,606,208,000B | 可作为同操作的历史参考，不能代替同环境A/B |
| 未完成的真实v5 execute | 3023.036秒；峰值RSS 7,786,106,880B；exit137 | SIGKILL、无正式输出；不能当成功耗时基线或直接证明OOM |
| 同进程此前native sample | physical footprint约12.8G | 与RSS、堆大小不同，不混算降幅 |

另外一份同材料、不同SHA的约325MB冻结文件，已流式分解出2314份`taskRecipe.sourceSet`合计316,020,893B。它证明历史表示重复很重，但不能冒充本次文件逐字节分解，更不能用磁盘字节直接计算Java堆占用。2314属于后台目录记录，本轮没有2314次新阅读。

原件定位：`.workspace/ontology-production-remediation-20261025/diagnostics/codex-java-memory-readonly-20261026.md`、`diagnostics/unit12-scoped-start-material-sizes.json`、`performance/actual-frozen-byte-parts-01/parts.json`、`formal-real-model/operational-01/measurements/original-five-v5-start-profile-fixed-02/`与`original-five-v5-execute-profile-fixed-02/`。不重试已终止但持久状态仍为RUNNING的旧run。

## 二、选择的做法和暂不采用的做法

起始选择**三个局部去重**：准备阶段复用首次严格Reader结果；Overlay方法内复用一次detached快照；Publisher删除封闭typed对象的无效构造往返。实际执行栈又支持M5／M6在Executor和Publisher各自认证内部去重，详见第九节。

暂不采用两条更大路线：

- 全局正文引用化、按选区保存manifest：潜在收益更大，但涉及冻结身份、旧版重开及多个消费者，不属于这轮薄改。
- 降低堆上限、换GC或继续增堆：没有消除副本，可能只是更早失败或把压力转给系统。先在相同堆与JDK下比较，再验证较小堆能否完整完成。

不修改`CanonicalJsonCodec`、`ImmutableBytes`或共享canonical引擎；不另写解析器。观测沿用现有耗时／RSS收据，并使用JDK内置GC日志；必要时才加有上限的JFR profile，记录线程、分配及GC证据，不制造新的监控模块。[JDK 17诊断工具说明](https://docs.oracle.com/en/java/javase/17/troubleshoot/diagnostic-tools.html)。

## 三、三个薄修改

### M1：同一次准备只构建一次已核输入

**位置：** `OntologyConfiguredRuntime.prepareScopedRefinement`、`reopenRefinementScopedBase`和现有私有`RefinementScopedBase`。

**当前：** 私有strict Reader已核v4，随后又调用公开`openScopedRefinementBase`；公开入口先重开一次，再调用strict Reader重开一次。同一次准备有三次完整v4模块打开。

**修改：** 第一次strict Reader得到真实typed C或Catalog checkpoint时，即调用已有`OntologyRefinementInput.readScopedCanonical`／`readScopedCatalog`构造输入。私有返回值只带既有必要metadata与构好的Input，交给后续`verifyRefinementInput`；不保整份verified payload字节，也不把typed checkpoint长期存入运行Context。R/B/mixed必须从该次Reader的`verifiedPrerequisites`取前置，不能用扁平taskRef重造。

**保留：** R0、旧run终态、Store和旧policy、frozen profile、manifest、scope、final/stage、真实prior、预算及配置摘要核验。source-menu原五参数路径不制造假scope或预算。公开Reader独立调用保持fresh。执行器和Publisher各自的独立来源检查也保留。

**收益可以计算的部分：** 每次`prepareScopedRefinement`，目标v4模块打开由3降为1；约715.4MB重复载荷读取及两次相应目录解析不再发生。start与execute的preflight都会调用这一准备方法，各自受益；不是跨进程共享，也不是省去两份325MB冻结配置。

**直接验收：** 复用已写的C／mixed薄测试，先观察真实API RED，再实施。比较新Input与原公开Reader构造的完整canonical字节、前置及来源；现有CountingModuleStore核私有交接一次打开，另核真实Runtime不再走第二opener。helper计数不能冒充整次CLI所有读取次数。

**实施证据：** C与mixed先取得缺少七参数重载和`input()`的准确API RED，再由首次strict Reader构造Input；Catalog保留真实`verifiedPrerequisites`，五参数source-menu保持。`java-memory-m1-handoff-green-20261026`两个selector 2/2，完整Input、私有交接及正式发布／fresh Reader保持。最终整合与正式计量状态统一见第九节。

### M2：Overlay不为读取少数字段复制整个输入

**2026-10-26 实施状态：** 协调器记录的直接计数 RED（
`verification/java-memory-m2-m3-copy-budget-red-20261026/receipt.json`）在修改前观察到
`apply(input, empty)` 的输入根快照为 7，而目标为 2；main 与两项直接测试均编译成功，
仅两项复制预算断言失败。随后仅在本段指定的两个私有方法实施一次 detached 输入快照：
baseline 从该快照读取 scope、checkpoint 和 records，精确绑定从该快照读取 schema、scope、
raw 和 dispositions。未修改业务测试的断言或夹具；`java-memory-m2-m3-preservation-green-20261026` 显编成功、四selector 4/4、无漂移，已包含相同raw-only反例。正式性能状态统一见第九节。

**直接对照补充：** `java-memory-m2-m3-copy-budget-green-20261026` 已实际观察输入根快照由7降至2，完整输出及防别名检查通过。该轮raw-only旧控制失败，经 `java-memory-m2-old-raw-only-isolation-20261026` 用修改前Overlay独立复现同一 `CATALOG_DISPOSITIONS_MISMATCH`，确认不是减副本造成的回退：旧baseline只在逐任务处置里复制原答，顶层raw目录却为空，与精确绑定要求冲突。本次在已有快照构造baseline时，将已验证的原始raw数组一次防别名复制到顶层；逐任务保留不变，不删检查、不伪造候选。有效raw-only从旧错误拒绝变为完整保留，是具名纠错例外；其他本体及来源仍要求逐值守恒。沿用该真实旧反例验证，不改夹具掩盖失败。

**位置：** `OntologyRefinementOverlay.baselineFromInput`、`requireExactBinding`。

**当前：** 两方法分别调用3次、4次`input.toJson()`；每次都会完整deepCopy。`baselineFromInput`在已有快照外又经`input.records()`复制一批记录。

**修改：** 每个方法入口只取一份局部detached快照，后续只读地从它取schema、scope、checkpoint、raw和记录。baseline记录可从该快照读，但放入候选和unadopted结构时仍按原合同作必要防别名复制。

**保留：** `Input.toJson()`公共返回深拷贝、Input构造隔离、最终EffectiveCatalog隔离、candidate/unadopted两种输出视图及所有业务字段。不能直接把内部可变树暴露给调用者，也不删除输出中的raw、条件、规则或记录。

**收益可以计算的部分：** 上述两方法合计全树快照由至少7次降为2次，并去掉一次只读遍历前的逐记录副本。它主要减少分配和GC，不能假设七份树同时存活或按次数计算峰值下降。

**直接验收：** 既有baseline dispositions与raw-only反例；补输入／返回值被外部修改仍不影响原对象的保护。旧／新Overlay在相同真实Input及空reading上，完整输出canonical字节相同；有合法PATCH和坏兄弟时局部隔离保持。

### M3：Publisher省去封闭对象的重复往返

**2026-10-26 实施状态：** 同一 RED 回执在 scoped Publisher 的真实 R-v4/source/LOCAL
prior 路径观察到输入根快照为 7，而目标为 2；发布在该断言之前已完成，effective 根快照的
实际计数尚未观测。随后仅在 `publishScopedRefinedInternal` 实施：input 与 effective 各取
一次 detached wire，绑定后重开一次 typed bound catalog，交给 Overlay 完整绑定检查，再取得
bound 的 detached 发布工作树。独立 Reader／receipt 重开与后续核验未改；同四selector 4/4通过，包含真实R-v4/LOCAL prior发布与fresh v5 Reader。正式性能状态统一见第九节。

**计数目标校正：** 首轮GREEN记录输入快照已为2，但测试静态估计effective为6、实际为8。`java-memory-m3-necessary-copy-trace-20261026` 的有界测试栈确认，额外两次分别是canonical发布封套与不可变公开结果的防别名复制，均必须保留；测试预算改为实测8，不为迎合预估删正确性保护。临时栈输出已撤销。此计数只证明方法路径分配次数，不证明全链路峰值降低；修改前effective次数没有被实际RED观测，不能把静态估计写成事实。

**位置：** `OntologyCatalogPublisher.publishScopedRefinedInternal`。

**当前：** 已验证的final Input和EffectiveCatalog，仍各自`toJson→reopen→toJson`；绑定effective后又重复构造与复制。

**修改：** 对已封闭、构造时已验证的typed Input／EffectiveCatalog各取一次detached快照。绑定effective后仍作一次完整`EffectiveCatalog.reopen`，把同一个已核bound对象交给Overlay完整绑定检查，再取后续发布所需工作树。只删除对象自身重复往返，不借typed对象跳过实际外部文件验证。

**保留：** Publisher独立fresh base Reader及receipt；source/scope/budget/checkpoint/stage、canonical records/maps、完整输入hash、raw union、upstream及安装核验。保留`catalog = effective.deepCopy(); catalog.remove(rawArtifacts)`，否则会删坏原raw。保留Overlay工作树隔离和公共对象的防别名复制。旧v2/v3路径不挪用为v4信任绑定。

**直接验收：** 同一已存C、R及mixed前置的零补读v5发布／新进程重开，正确结果与原答逐值一致；错Store、错来源、错scope、伪prior及原文件漂移照旧拒绝。测试只覆盖直接受影响选择器。

## 四、明确不能删除的内容

| 保留项 | 原因 |
|---|---|
| 独立CLI、Publisher安装前、独立artifact Reader的来源认证 | 不能把另一次／另一进程的验证当作当前文件仍合法 |
| public getter、构造器及可写目标树的必要deepCopy | 防止修改返回对象污染原输入或另一用途 |
| 原答、来源图、条件、公式、量口径、失败与准入状态 | 属于本体内容及追溯合同 |
| 历史frozen、现有版本严格解码、完整hash和配置绑定 | 不改旧SHA以接受新实现，不删历史数据来提速 |
| 本轮输出中既有candidate／unadopted等视图 | 即使有内容重复，也不能暗改输出合同 |

本轮不做跨阶段全局缓存，不删除背景manifest，不改变395职责生成，不打开SAME／ISOLATE，不改变提示、Schema或模型配置。

## 五、性能预估与关闭门

**确定性工作量减少：** M1局部打开3→1，载荷读取少约715.4MB／次准备；M2上述快照7→2；M3减少封闭对象自身的往返复制。三项不能简单相加成GB收益。

**GB与时间暂不能可靠预测：** 目前没有分阶段存活量和分配剖分，不能从少两次读取推导峰值下降比例。为使验收具体，提出准备阶段的目标：同条件成功start峰值RSS≤7.0GB（相对历史8.61GB约下降19%）、耗时≤600秒（相对707.911秒约下降15%）。这是本支线建议的验收目标，不是已测或有证据保证的预期。还须同时报告physical footprint、GC与主机交换状态，不能用更重的压缩／交换制造RSS下降。

**整条execute：** 原进程50分钟后被终止，不存在可用的成功耗时基线。当前不能负责任地承诺12.83GB降到某个确定值、或称execute会按同样比例提速。目标是在不增堆条件下完成发布／fresh重开，并在后续8GiB堆正控完成；physical footprint另列，不能用Xmx当进程总内存。

**验收分开判定：** 薄改工程门要求正确性与来源保持、冗余工作实测减少，并完成正式execute／发布／独立重开。7.0GB是性能目标，未达则原12／21内存义务继续开放，不能把有限工程通过写成性能达标。按用户“先做薄改、然后一并完成原plan”的已批准范围，完成正式链与8g稳定性控制后可继续原395职责阅读，不为达到GB目标自动扩大到全局存储重构。若机器负载无法对齐，只报告观测值，不宣称因果降幅。

## 六、原薄改实施顺序（已实施；M5／M6见第九节）

实施采用`直接反例失败→最小Java修改→相关检查通过→同步文档`；只运行新增或直接覆盖本改动的用例。重型命令全部串行。

| 步骤 | 输入与修改 | 输出／验收 | 预计有效工时 |
|---|---|---|---:|
| M0 冻结对照和观测 | 原已FINISHED v4、真实Input／raw／来源、当前已验证classpath；补计数、GC和前后摘要 | 保存操作与文件清单、完整golden；不重复跑旧被终止run、不启动Provider | 0.5—1小时 |
| M1 减少同次重开 | 仅Runtime私有交接；复用已写C／mixed测试 | Input完整相等，准确prior／scope／来源拒绝保持，局部打开3→1 | 1—1.5小时 |
| M2 减少Overlay快照 | 仅Overlay两个私有方法 | 同Input得到同完整输出；原输入、raw、正确兄弟及防别名保护保持 | 0.5—1小时 |
| M3 减少Publisher往返 | 仅scoped Publisher；独立Reader不动 | 正式发布和fresh重开保持，错来源／Store／scope仍拒绝 | 0.5—1小时 |
| M4 正式计量和守恒交付 | 小型定向控后，新建零Provider验证run绑定同一旧v4；执行／发布／新进程重开／HTML | before/after分阶段耗时、RSS、GC、读取次数与全字段守恒；不得只测网页 | 1.5—2.5小时 |

**合计4—7小时有效工作**，包括代码、直接验证和受控正式计量；机器持续交换或新终止会增加等待，该情形须重新报告，不能按小样本速度保证时限。不另发开发／业务调用前，按现有角色与授权执行；业务调用预算固定0。

### 精确测试接点

- `OntologyUseConfiguredRuntimeTest#scopedComputationExecutesWithoutStep06AndPublishesFiveFileStep07V4`。
- `OntologyUseConfiguredRuntimeTest#scopedDefaultCatalogExecutesActualMixedDependencyStage`。
- `org.sourceanalysis.app.analysis.interpretation.ontology.OntologyScopedRefinementPriorBridgeTest#realReferenceV4PreservesVerifiedLocalPriorThroughZeroReadingV5`，准确方法已只读核实。
- `OntologyRefinementOverlayTest#baselineDispositionsRetainAllCandidateSourcesAndFailureWithoutAnswer`。
- `OntologyRefinementOverlayTest#rawOnlyFinalTaskKeepsUnparsedEvidenceWithoutCandidate`及现有具名PATCH／局部隔离／引用保护中直接受影响的用例。
- 旧v5/v3及独立Reader漂移的现有直接控制；不运行整仓测试、不把旧v2已核绑定直接套到v4。

## 七、证明没有丢本体、原答和来源核验

1. **输入一致：** M1构造的Input与原公开Reader的完整canonical字节一致；sourceBasis、scope/final/stage、prior、预算和全部来源不缩减。
2. **本体结果一致：** 相同Input和既有reading得到的对象、属性、关系、规则、维度、基础量、指标、条件、数组顺序和处置逐值一致。此次没有新模型答案，因此不用“语义相似”替代程序结果守恒。
3. **原答完整：** 原文件清单、SHA、字节和引用集合前后保持；未解析raw-only、失败原答与历史三次账本都不能消失。395作为原范围分母保留，不派发395任务；旧1006原答及53补充只按原适用基线核锚，不声称原99基线自身含全部1006份。
4. **来源仍会拒错：** 错source／scope／Store／policy／prior必须拒绝；新进程对实际漂移仍fresh核验。来源检查的反例与性能正控分开，不能因速度改善放宽拒绝条件。
5. **正式结果可用：** 新验证run输出经原CLI发布，再由新进程读取catalog、coverage、source-map、raw与admission，生成HTML。run／publication自身身份变化仅允许逐项具名的执行元数据差异，不泛化忽略业务字段。
6. **失败不重试：** 原`ecd79d5e…`仍保存异常现场；新的零Provider计量run失败也保留终态与诊断，不自动重发、不追加业务读取，不借换run重置预算。

## 八、观测和停止扩大的规则

先复用已有外层计量，再在同一受控命令记录准备／执行／发布／独立重开边界。GC日志不输出全文到聊天；需要分配证据时只加一个有磁盘上限的JFR profile，标明采样开销，不用采样事件数量冒充精确分配总量。不默认生成多GB heap dump。

before与after采用相同JDK17、旧基线、scope、Input、Store策略、模型禁用配置及堆上限；主机负载、交换空间与其他进程占用同列。before历史值只作参考；本轮同条件旧版start已成功595.965秒／RSS7,893,413,888B，GC暂停254次／65,757.66ms、最大GC后存活10,388MiB，来源锚和启动账本保持（performance/java-memory-thin-before-start-20261026.json）。因此after必须首先与这一新before比较，不能挑较慢的旧历史值计算收益。仅在能受控完成时补一次同环境对照；不为了凑对照再等旧execute被杀。after先在原堆条件完成，再另作8GiB稳定性正控，不能混两种堆的结果计算优化百分比。

M1—M6后峰值目标仍未达；共享正文引用、全manifest按需加载、流式存储等较大修改留在backlog，不在本计划里自动实施。后续若再提出薄改，须由阶段／分配证据支持，不能由复制次数推断GB。每个新重型计量进程设30分钟观察上限（只用于本支线零Provider验证，不改变生产运行策略）；达到上限时保存已收集记录，受控结束该验证进程，标未完成且不自动重试。不能在缺乏观测时连续重试50分钟的大进程。

## 九、交付和状态

用户已批准本支线薄改后继续原14项计划；单元12／13／14仍分别核验，395职责语义不因零补读通过而获准入。工程正确性、性能目标和业务语义分别判定。当前回执均留在`.workspace/ontology-production-remediation-20261025/`，这里仅保留一份状态表和必要边界。

| 门 | 当前实际结果 | 不能据此推出 |
|---|---|---|
| M1—M3局部去重 | Runtime同次v4重开3→1；Overlay输入根快照7→2；Publisher必要effective副本保留8次。`java-memory-m2-m3-preservation-green-20261026` 4/4，C/mixed整合2/2。三类正常Sol有限审查79.416秒无Critical／Important／Minor。 | 复制次数不是峰值RSS或语义审定。raw-only纠错保留原raw，不放宽来源。 |
| M5—M6独立执行／发布认证 | 当前四类显编，`java-memory-m5-m6-source-boundaries-green-20261026`五selector 5/5，真实Executor→Publisher基线打开6→2；`java-memory-m5-m6-c-mixed-controls-20261026` 2/2。正常Sol 49.693秒有限复审无Critical／Important／Minor。 | 每个认证边界仍各自fresh核验；直接控和审阅不能代替正式大材料计量。 |
| M4最终12GiB正式零补读 | 同一旧v4锚的新run `6f74f37c…`：start 161.801秒／RSS8,860,753,920B；execute 553.375秒／RSS8,931,983,360B；独立inspect成功，fresh HTML 768.802秒／RSS8,559,456,256B。全部原锚及共享账本保持，业务模型0。`performance/java-memory-final-conservation-20261026.json` 的`passed=true`：own65（其中29真回答）、真实LOCAL prior34、候选与未采用逐值99、source/evidence/原v4 base controls/scope及上游五件守恒。 | 零BUILD没有自动采用；业务数组为空不是丢99，也不是最终业务图。新v5 output controls随发布策略变化；正式Reader核来源，私有守恒摘要不能替代它。 |
| 8GiB不同堆稳定性控制 | 实际`-Xmx8g` start 174.107秒／RSS8,624,590,848B；execute-02 FINISHED 636.310秒／RSS8,066,928,640B；独立inspect通过；HTML命令Java0，1220.652秒／RSS8,817,385,472B，但stdout前混入59,116B线程转储，包装器按非HTML起始正确拒绝，回执保留NOT_CLEAN_DO_NOT_RETRY。未发送终止信号。 | 不与12GiB before混算代码降幅；8GiB这份HTML流不能作正式净交付，不能以它声称全测量通过。12GiB净正式链仍为交付依据。 |
| 同条件性能目标 | 公平before start 595.965秒／RSS7,893,413,888B；M1—M3 after start 184.177秒／RSS8,565,891,072B（耗时减69.10%，RSS增8.52%）；M5—M6最终start见上。建议的≤7.0GB准备阶段RSS目标未达。 | 薄工程门通过后，内存峰值义务仍在backlog开放；不能用旧3023秒失败execute计算提速，不能以不同堆或单次采样证明内存因果。 |

计量包装器复用`measure_zero_v5.py`，只增加私有白名单`--max-heap 12g|8g`及实际堆／脚本SHA回执，不改生产接口或495共享预算。公平同堆对照见`performance/java-memory-thin-start-comparison-20261026.json`；旧exit137的`ecd79d5e…`未重试。其后一次受控压力execute为828.897秒、Java143、RSS9,593,368,576B，保留为未完成诊断而非成功基线。8GiB execute-01因GC目录未建在JVM创建前0.132秒exit1；修目录后使用新标签execute-02，旧回执保留，不能写成业务重试。

原生观测边界：12GiB过程采样physical footprint约12.8G，8GiB一次采样约8.7G；它们既不是最终全阶段RSS，也不能相减成代码收益。原M4约3分54秒时vmmap physical footprint12.3G、同刻ps RSS6,467,145,728B；45秒／32MiB JFR只支持下述M5执行栈定位，不能把采样权重当精确分配或存活量。最终12GiB output-v12仍是execution=true、contract=false、requiredScope=false；零补读不改变原审定结论。

### M5：以实际执行栈为依据的一个后续薄切口

**启用原因：** 同12g准备阶段RSS目标未达、execute原生footprint仍约12.4G。45秒JFR命中 `PersistedOntologyRunExecutor.executeScopedCatalogRefinement:328 → OntologyArtifactReader.openScopedRefinementBase:576/585` 的模块读取、规范验证及重复解析。采样首线程第一项权重异常巨大，不能用原始weight和宣称45秒分配171GB；仅把实际栈与源码读写链作为定位依据，权重以sanity-check注明采样边界。

**根因与最小修改：** Executor此方法第310行已经通过本次独立的strict `reopenScopedCatalog` 得到真实verified checkpoint，却在第327—329行为重建Input再走公开Reader；公开Reader先重开判profile，再调用strict Reader重开。故Executor内部又有同一基线3次打开；M1只处理Runtime，未处理这一执行分支。仅将该比较的期望Input改为从方法里刚严格核过的 `verified` 用现有 `OntologyRefinementInput.readScopedCatalog(verified, input.scope(), input.budget())` 重建，继续逐值比较完整wire。不删前面的严格独立Reader，不复用Runtime跨边界收据，不改Publisher与fresh Reader，不新建信任对象或全局缓存。COMPUTATION已直接用其verified checkpoint，不额外改。

**新增位置与边界：** 第四个具名生产类仅改 `runtime/PersistedOntologyRunExecutor.java` 的这一私有方法；此前三个薄改保持。这是M4未达峰值目标后由实际执行栈支持的单元12薄切口，不启动业务阅读。

**测试边界：** 真实scoped catalog夹具包装既有Store，先取得同一次Executor源基线多读反例，再核完整Input、真实prior、wrong-source拒绝、正式发布及独立重开；未为测试新增生产API。直接与正式终态见第九节状态表。

**收益边界：** 可确定少两次同基线完整载荷读取及其解析，不能承诺GB下降。M5之前的12GiB after保留当时epoch及采样标志，不将本修改追写到旧回执；新epoch另行计量，未重发未知STARTED，也未追加模型。

### M6：同一独立发布认证内部也只重开一次

**实际证明：** `java-memory-m5-executor-reopen-red-20261026` 的真实R-v4/真实LOCAL prior/正式Executor→Publisher用例，main/test显编成功，准确源reference计数实际6（期望先行M5后4），其他执行已成功。受控终止前线程位于 `Publisher.publishScopedRefinedInternal → openScopedRefinementBase → strictReader.reopenScopedCatalog → reopenBusinessPriors`。Publisher第999行公开opener内部两次重开，随后1012行仅为receipt又完整重开一次；与Executor同样属于**各自认证内部重复**。

**修改：** 在原Publisher内增加有限私有辅助方法，按已有scoped-base v1/v2分别用strict C/Catalog Reader独立重开一次；由刚核过的typed checkpoint构造完整Input，同时取其真实 `verifiedCheckpointReceipt()`。仅以私有小返回值交接完整Input wire与receipt，不携带整份module payload／manifest，不新增公开信任对象。保持原source/scope/selection/v4 receipt的全部条件；用这一实际receipt执行原 `matchesCheckpointReceipt`、controls与v4检查。去掉公开opener的判profile重开，以及只取receipt的第二次完整reopen；不删除发布前的独立认证。旧v2/v3路径不改。

**准确门槛：** 同一真实计数用例在完整Executor→Publisher区间由6降至2：Executor fresh strict1次、Publisher fresh strict1次；后续fresh artifact Reader仍独立核验，不计入该区间。准确输入／raw／prior及错来源拒绝保持。M5与M6按同一“独立认证内去重”小工作单元实施；仅改Executor一个比较及Publisher当前方法／私有辅助，未改Reader、canonical store、ImmutableBytes或Codec。

**完成后的保留项：** `java-memory-m5-m6-source-boundaries-green-20261026`还核过真实R-v4／LOCAL前置、篡改前置拒绝、Input2／effective8必要副本、原答与防别名。正常Sol的审查范围是这两个切口，不是全模块或本体语义复审。原压力终止run及失败现场保持；正式零补读已另起新run，具体结果与仍开放的峰值目标只按第九节状态表判定。

### artifact诊断的输出流边界

8GiB HTML容量对照中的jcmd attach超时，目标JVM将Full thread dump写到stdout，随后正常输出完整HTML并Java0退出。原94370B文件保留，HTML从偏移59116起35254B；不删除前缀后冒称原始正式导出通过。全部原锚、config／plan／policy及启动账本保持。进程在受控停止尝试前已退出，未发信号，不能记为SIGTERM、OOM或本体读取失败。观察诊断只支持这一测量边界；以后artifact stdout是载荷时避免attach触发线程转储，12GiB已成功的净正式Reader／HTML不重跑。

本薄支线的工程修改与12GiB正式守恒门已完成；内存RSS目标未达、8GiB净HTML测量未通过继续记原12／21。按用户要求继续原14项plan的真实阅读，保留既有12GiB业务运行配置；不能从这次99项派生链推广395项可用8GiB。没有新增业务模型调用，后续仍先核程序范围再实际执行。

## 后续菜单准备的重复读取边界

本轮正式补读发现：单次准备已独立验证v4基线和同源文本，但签发每个不同来源任务的菜单时仍重新读取同一基线和文本。现有`issuedMenus`仅避免同一来源任务多个块的重复认证，不消除不同来源任务间的重复。真实单任务非空排队579.915秒、峰值9,244,766,208B；两个来源任务的聚焦排队806.846秒、峰值9,834,897,408B。任务与选材并不相同，这两个数字不能作为同条件性能收益或回退的因果证明。

后续薄切口是仅在一次调用内复用已核基线与文本，菜单逐项身份、物理范围、文件哈希、receipt和冻结配方仍逐项核对；公开菜单查询、新CLI及独立Reader继续fresh。不得引入跨运行缓存、外部自造核验收据、改旧来源摘要或减少来源检查。本切口仅有只读定位，尚未生产实施或量化收益；本轮先完成已启动业务交付，不再插入性能开发。详细只读位置及测试接点保存在本轮workspace的`briefs/unit14-refinement-menu-same-invocation-reuse-note.md`。
