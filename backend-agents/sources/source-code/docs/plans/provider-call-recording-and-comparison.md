# 调用记录补齐与采购／库存最小对照执行计划

> 实施时使用executing-plans或等效逐门流程：直接反例失败 → 最小实现 → 直接相关检查通过 → 同步设计。**实施完成：限定四个生产文件，最多8次Luna/low/正常速度，先A4、完整性门通过再B4。**

**目标：** 保留真实CLI调用边界，比较直接Provider与正式CLI在相同业务包和显式调用条件下的表现，发现具体差额或明确仍缺哪些信息。

**架构：** 原Process可选观察 → 原Provider逐请求绑定 → Runtime已有私有Store阶段记录。正式本体保存/读取不变，不新增日志服务、HTTP Provider、调度器或语义校验。

**技术栈：** Java17、现有CanonicalJsonCodec/PrivateModelJobResultStore、fake executable和JUnit、固定正式JAR与本机Codex CLI；4GiB堆。

**依据：** [薄详细设计](../modules/provider-call-recording-and-comparison.md)；后继于[已完成的实验协议保真](precise-second-reading-experiment-fidelity-implementation.md)。原计划的工程完成和业务未决不覆盖。

## 固定边界

- 不改证据采集、首轮/二层业务input、system prompt、输出Schema和原模型包，不重跑395项。
- 不因空答、错端点或两答分歧增加专用校验、自动纠正/采用或补调到正确。
- 保留旧结果、原答、来源及账本；旧运行不补造调用记录，不改变其准入。
- 只修改下列四个生产文件；Shared Provider SPI、Command接口、Refiner/Loop/Store/Publisher/Reader保持。
- 本计划不加`--json`或采样设置、不换HTTP/SDK；没有实际取得的远端信息继续UNAVAILABLE。
- 本次实施授权最多8次；派发前仍核当前共享余额。只读能力检查本身不增加执行授权。

## 修改文件与消费关系

| 生产文件（均相对src/main/java/org/sourceanalysis/app/） | 交付 |
| --- | --- |
| `adapter/provider/CodexSubscriptionCallRecord.java`（新） | 不可变REQUEST/OUTCOME载体，诊断有界、字段完整性清楚 |
| `adapter/provider/ProcessCodexSubscriptionCommand.java` | 实际启动前和删除临时目录前发观察；原进程行为保持 |
| `adapter/provider/CodexSubscriptionStructuredProvider.java` | 可选逐请求observer factory，原方法及preflight一次语义保持 |
| `adapter/cli/OntologyConfiguredRuntime.java` | 仅当前native/shared路径安装sink，绑定准确started/attempt，复用既有阶段记录 |

直接测试扩展现有`ProcessCodexSubscriptionCommandTest`、`CodexSubscriptionStructuredProviderTest`、`OntologyProvidedMaterialsProcessBoundaryTest`、`OntologyPreciseSecondReadingConfiguredRuntimeTest`、`OntologySourceScopeIndependentReadingTest`。Store方法未改，不因此跑完整Store或全仓套件。

关键接缝：Process→Provider传不可变观察；Provider以实际StructuredModelRequest建立每次observer；Runtime以真实run/journal/shared和started绑定native task；存储用`write/readStageAttemptRecord(...,"provider-call",1,"request|outcome",...)`。不要把providerBindingKey `ontology-codex`当作实际预算phase `ontology-refinement`。没有ThreadLocal、全局“当前任务”或按返回答案猜角色。

## T0：先证实消费者和记录落点，零模型

预计0.5—1有效小时。

- [x] 固定当前四个源码前像、正式JAR/依赖声明、当前CLI路径/SHA/版本、两题金样、原run/共享预算和历史保护清单。原实验旧二进制缺失不补造。
- [x] 在隔离小夹具，用真实Store已有阶段接口写request/outcome；新JVM读取并核准确run/task，确认同目录的原outcome/raw及正式Reader不受额外阶段目录影响。
- [x] 用fake executable输出已知JSON和stdout/stderr，经实际Process调用证明当前成功路径丢失这些诊断；反例必须是实际缺记录，不以未定义新API导致编译失败冒充行为失败。
- [x] 明确失败链：观察异常若逃出generate，现有Refiner会把已完成调用误作不确定。先固定该消费者证据，后续测试要求观察异常隔离。
- [x] 输出消费者接点回执；缺必需接点时先订正四文件范围与工时，不开始真实对照。

## T1：适配器侧车与兼容，零模型

预计1.5—2.5有效小时。

**文件：** 三个Provider文件；前述前三个测试类。

**接口：** 增加Provider专属重载：

```java
forRefinementMaterials(CodexSubscriptionProfile profile,
    Function<StructuredModelRequest, Consumer<CodexSubscriptionCallRecord>> observerFactory)
```

- [x] 先写并观察缺少成功REQUEST/OUTCOME的反例，再实现可选观察；旧构造、原工厂、command注入及无观察者模式不变，不重复preflight。
- [x] fake进程逐字捕获真实stdin/Schema及有序argv。开/关观察对同一请求的调用参数、返回JSON、失败分类完全相同；只允许临时路径不同，原路径与对应文件摘要都保留。
- [x] 验成功、非零退出、无输出、启动失败、超时已结束/未知、中断、非法JSON、超限响应；记录真实状态，不新造可靠错误分类或重试。
- [x] 验CLI version获取失败、观察factory/写入异常；尤其成功业务回答仍按原方式保存/释放真实终态，诊断不把它改成UNKNOWN_STARTED。
- [x] 验1MiB首尾诊断、截断/完整区分、不可变载体；不额外复制整份响应/源码，不声称旧临时文件全程已有磁盘上限。
- [x] 不加CLI参数或用户提示，不读取认证秘密；旧调用/原83项结果不因侧车字段迁移。

## T2：Runtime正式绑定、保存及新JVM，零模型

预计1—2有效小时。

**文件：** Runtime及既有正式CLI/完整金样测试。

- [x] 只在当前source-scope/native/shared执行接点传observer；旧modelConfiguration重载继续原行为，不扩所有历史调用。
- [x] 首先通过真实started取得taskKey/kind/inputFingerprint，按原Store方法生成同一物理attempt key，保存到原task的provider-call/attempt-1。错run、任务、来源、重复而不同的记录不得串接。
- [x] REQUEST仅表示准备调用；OUTCOME才保存实际PID/退出/结束观察。原生任务号与模型输出号分开，不把新阶段目录当业务reviewed结果。
- [x] 运行记录失败只使本批对照证据不完整，不改业务回答/账本事实。现有批次不新增逐条熔断，完成当前最多4个冻结请求后停止下一批；不重发补日志。
- [x] 模拟Provider/进程走正式CLI→现有Publisher/Store→新JVM；核两侧车/started/raw/正式candidate准确对应，原五文件和公开输出不夹带日志。
- [x] 真正进入模拟Provider的两题input/prompt/Schema/presentedPrompt仍对原实验逐字一致；两答仍独立NOT_APPLIED，不因有日志升级采用。
- [x] 固定新Java17正式构建，独立重开旧183及c363，JSON同原件；读旧记录不生成新观察、模型启动或预算事件。

零模型门证据：[适配器39项](../../.workspace/provider-call-recording-implementation-20261119/t1-cwd-green.json)，[正式CLI及Store两项](../../.workspace/provider-call-recording-implementation-20261119/t2-final-green.json)。各次重复运行不叠加计数，共41个独立用例。初始行为失败原件分别为`t0-observer-behavior-red.log`和`t0-native-sidecar-red.log`。Sol/ultra对四文件静态复核未发现实质缺陷；摘要仅为提示，真实门仍独立核原请求/raw/账本。

## T3：同包真实对照，先4次再4次

准备0.5—1有效小时；模型执行/排队另计。

### 统一控制与预算

- 已批准最多**8次物理模型启动**，A4＋B4，全部Luna/low/default、fastMode=false、并发1。失败启动也计入，不额外重发，不改旧三轮/追加轮。`--version`和login status是本地预检，另记OS进程数，不冒充模型阅读。
- 两路线使用同一个新固定正式JAR、同一CLI realpath/SHA/版本、同一必要环境、同一业务包。执行前再次核现有cohort及实际余额，不初始化新cohort，也不把余额当执行授权。
- 不复制/替换应用里的CLI。每批前后核实际文件；发现与共同基线不同则停止对照，保留已得回答，不能偷偷重算基线放行。
- 不更改已有Model输入或原答文件；原两实验和已采用结果只读。CLI的临时路径、调用时间、进程号不同原样报告，不冒称全部远端上下文相同。

### A：新的隔离直接Provider驱动，最多4次

- [x] 实施时在独立工作目录写具名诊断伴随驱动，复用旧实验的请求、原答保存和预算接口；不修改已按SHA绑定的旧实验Java/manifest；该驱动只用于本次诊断，不注册为生产替代入口。
- [x] 以新固定Provider观察入口直接调用相同金样；角色本地jobKey/物理键各自唯一，模型输出号不变。不能按模型输出号把两个角色写进同一日志槽。
- [x] 串行顺序固定为采购READ→库存READ→采购盲读→库存盲读，与B原生批次顺序一致。
- [x] 只检查记录、基本格式/引用及原答保存；人工判断另列，不把“出现36条”作为继续门。第一批完整性通过才开始B；记录缺口/未知STARTED/额度问题则停止，不补调用。

A4真实门已通过：[独立完整性回执](../../.workspace/provider-call-recording-implementation-20261119/a-gate.json)。四份原答及记录在同目录`route-a/roles/`，均已结束，原共享段184→188，无未知STARTED。采购READ31／盲读0、库存READ16／盲读0；数量不是正确率，未新增语义检查或采用。

### B：正式CLI/native路径，最多4次

- [x] 从原首轮/联合正式来源生成两题准确计划，maxNewStarts=4、maxConcurrency=1；用已有start和execute-step，不重新首轮识别。
- [x] 顺序沿原READ批后CHECK批，不修改Loop；CHECK看不到本组READ。完成后一次正式发布，结束写进程，新JVM查ONTOLOGY_CATALOG及私有侧车。
- [x] 核实际命令参数、stdin/Schema摘要、CLI身份、环境摘要、状态及输出文件摘要；逐份raw等于自身公开candidate，旧derivedView/原件/来源/账本保持。

A、B前后顺序不是统计随机实验；本次不再追加反序8次。时间或远端更新仍可能影响结果，结果表必须保留这个限制。正常真实对照为A伴随驱动1个JVM、B准备/执行/读取3个JVM；兼容门另2个旧结果读取JVM，小型测试及Codec整理另列，重型命令串行。

## T4：对照、来源守恒及交付

预计0.5—1有效小时。

- [x] 新JVM/离线读取侧车，核每条run/native task/物理attempt/原请求/raw归属，不信保存的“已完整”标记。
- [x] 分别列两路线两次回答的实体/关系/指标等实际结果。人工按本答数组查关系地址，再对照文字及必要源码，区分内部错号、未知和业务判断；不生成程序语义规则、不手改答案。
- [x] 逐项核原保护清单：两采购采用、四修复、三对、七事实及全部指定原答/来源/账本。新候选不覆盖旧有效值，不产生自动采用。
- [x] 输出调用记录、完整请求对照、A/B原答、正式B目录/新JVM回执、差异矩阵、准确调用增量和wall/RSS/磁盘保留量。
- [x] 结论按设计第8节归类；条件相同而原答仍错，记录回答端不稳定，不宣称已证明唯一CLI或模型内部原因。缺未公开上下文就明确未证，不再追加读取试到正确。
- [x] 更新原计划当前后继状态，历史工程完成/失败和业务未决保持；不开展HTML工作。

## 验收总门与停止条件

| 门 | 通过标准 |
| --- | --- |
| 工程观察 | 有界真实调用记录与原请求/raw/账本准确对应；不改变业务调用或预算事实 |
| 协议保真 | 模拟实际出站与金样逐字一致；真实保存值再核同包；输入和Schema无额外字段 |
| 正式保存/兼容 | 模拟新保存/独立重开；旧183/c363同字节，新B正式目录等于其真实原答 |
| 最小真实比较 | 最多8次且有准确终态，差异与未观测字段都公开；不强迫语义全对 |
| 守恒 | 旧原件/采用/来源/账本不漂移，新回答仍各自NOT_APPLIED |

派发前来源、CLI身份、预算或完整包核对失败：零业务调用，报告具体差额。执行中程序失败/记录缺口：保留原答及真实终态，停止下一批；现有批次不会因本计划取得新的逐条熔断能力。模型答空/错号本身不触发修法。工程门失败交Sol/ultra读取已有材料诊断，不另开Provider诊断任务或Luna试错。

**当前工作量估计4—7.5有效小时，模型/排队另计。** 以四文件范围和现成阶段Store为前提，T0后更新。前批4次实测305.805秒只能作参考，八次不保证同速；既有每次1800秒超时下，串行八次最多可等待4小时（另有准备/存储时间）。不以估算代替完成回执。

当前实现与验证证据保存在[实施目录](../../.workspace/provider-call-recording-implementation-20261119/)。日志取得字段不保证能穿透CLI或服务端。**记录补齐、调用路线同条件与模型业务正确是三个不同判定。**

## 完成状态

本轮T0—T4已完成，准确交付见[报告](../reviews/provider-call-recording-comparison-delivery-20261119.md)。41项直接检查、旧183/c363及新940严格读取、八答原件均通过。保留初次相对config失败；仅订正命令。原共享184→192，无重发。

该完成只指观察、保存、比较及守恒；空答和未知保留。

## 后继采购证据粒度实验

用户另行批准的整包/完整查询单元各两次已执行，四答均为空候选；只缩小证据未验证出改善，不迁入生产、不追加调用。[范围、真实原答与源码核对](../reviews/procurement-evidence-granularity-experiment-20261119.md)保留该负结果，本计划原八次对照状态不变。
