# 新首轮到第二层真实阅读：通用薄整改设计

## 当前后继设计与执行边界

共同根因后的增量由[问题交接、受保护纠正与有效业务视图](native-issue-guided-repair.md)拥有，[七阶段实施验证清单](../../plans/native-issue-guided-repair-implementation.md)并入原H4／H5，**当前仅完成设计，不改代码、不新增调用、不恢复真实运行**。它补齐准确问题交接、原生关系修正、缺失具体类型的有限补充、量说明保护、独立CHECK及采用；候选与有效成员使用同一正式记录池的两个索引，不以修图代替业务判断。下列早期设计及实跑记录保留其历史身份，不能据此覆盖本节当前状态。

## 原生候选HTML的字段交接修正

本次真实独立重开已通过：正式部分发布保持FAILED／WITHHELD，读取不改变状态或预算。实际鼠标核对又发现两个确定的展示丢失：原生指标保存`businessQuestion`而无`name`，旧浏览器投影丢弃其业务问题；关系保存`carrier.value.expression`，同一旧投影没有传给详情。财务“收款主表归属客户”却指向结算账户的例子则来自真实首轮原答的端点，不能由显示程序猜改。

最小修改仅限`OntologyArtifactReader`的原生HTML出口。完成原有五文件、原答、核对及来源认证后，构造瞬态显示适配：借用已认证的derivedView及记录，按原kind分组传给现有`htmlFreshCandidateView`；只有缺少非空名称且确有业务问题的记录，将原问题逐值作为显示名称。只复制必要包装和这些记录，不复制完整认证树。现有v6模板、Renderer类及历史分支均不修改。连接字段和原生公式由现有fresh显示器展示；源目录、公式、端点、条件、状态及记录数量不变。缺少的动作、结果、归属或审阅不补造。

先加中性夹具反例，核指标名称、连接字段及原生公式，检查输入字节不变、现有名称不覆盖、未知类别不升级、私有原答和路径不泄露。定向检查和正式Java17构建后，新增一次零模型独立导出，用正式Reader重新认证，不直接渲染磁盘JSON冒充来源检查。新HTML另存并实际点击指标及关系；模型启动、预算预占和业务发布增量均为0。该次必要显示复验独立计作第10个真实数据进程，不覆盖第9次成功原件。

此修正只关闭显示交接门。对象重复候选、尚未归属的单据明细、错误财务端点和未完成核对仍是独立未通过项，不能把显示改善称为达到v6语义基线。

## 数据优先的真实闭环恢复：先修确定的派发终态

本轮客户、退货、金额及请购—采购—入库链的问题见[集中数据清单](../../reviews/historical-real-e2e-observed-issues-20261109.md#当前必处理的数据问题先于最终图验收)。先保证问题能进入独立核对和纠正，再检验业务修复；不继续扩展展示。

### 根因校准：不能以成员审读替代业务整理

[新旧通路共同根因核查](../../reviews/native-real-e2e-shared-root-causes-20261110.md)已用实发请求证明：旧成功关系纠正允许准确端点、连接及两类方向的有限修改，并携带具名错误；新原生自动纠正只允许五个直接文本字段。原生清单还没有逐记录携带第一层隔离原因；通用MEMBER_REVIEW不能替代针对已知问题的完整修复。旧机制和新分支能力不等价，不能以标量说明夹具通过关闭关系纠正门。

原生第一版本体需同时保留完整候选及记录级机械状态、原错误、真实依赖；二层需要读取坏记录以纠正，但坏记录不能因此获得有效结果身份。只读候选投影与真正采用后的业务视图分开，不能只在整个run上写WITHHELD而把图中所有记录统称为已识别本体。一个旧隔离记录得到新的有据审阅时，必须明确新决定覆盖哪项问题，不能默默抹掉原失败。

恢复设计先逐能力对照旧的受保护关系纠正合同，复用其准确前像、具体端点菜单、允许连接槽、操作条件、保护兄弟及独立CHECK；不直接给新分支放开任意字段。具体对象边界、语义判同、归组与关系纠正分别列能力，未开放的全局SAME不借此次修复开启。原计划承诺的有限端点修复与尚未支持的全局业务归一不能混成同一“端到端完成”。

本轮共同根因核查及其[详细设计](native-issue-guided-repair.md)已完成，当前不再新增业务派发或展示扩展。容量终态的已开始两类修改已通过10项直接检查，不代表本节根因已解决。后续实施需在原plan逐门补齐真实正例：端点错误、类型边界、量粒度、已有错误被准确交接、正确兄弟保持，以及被隔离记录不会无决定进入有效视图；不得只验证记录可以保存和图可以打开。

### 确知未派发与终态未知分开

`ProcessCodexSubscriptionCommand`的provided-materials容量门在`ProcessBuilder.start`之前执行，因此该分支能明确证明未派发。新执行仅将这个已知分支的reasonCode从泛化的UNKNOWN改为`INPUT_CAPACITY_EXCEEDED`，保留requestStarted=false、requestEnded=false、无raw和原安全诊断；不把“没有请求”伪报为“请求已结束”，也不放宽容量门。

`OntologyBusinessRefiner`仅在该精确代码、未启动、raw不可用三者同时成立时，保存失败后结束此物理预占的并发占用。预占和消耗仍保留，不退款，不自动重发。任何其它UNKNOWN、OUTCOME_UNKNOWN、真实STARTED未终态或出现raw的不一致组合继续占用并如实诊断。原预算Store、锁、终态写入和格式不改。

最小接点为上述两个现有生产类；先扩展既有Provider边界和Refiner派发测试。必须验证容量门没有创建进程，下一独立任务不被永久堵住；预占数保持1、observed为0、inFlight回0；对普通UNKNOWN、真实未结束及其它错误组合不释放。这里是未来调用规则，不回写旧五条UNKNOWN，不擅自补旧终态。旧五项的恢复须另经准确收据、原Provider身份及请求重建认证，不能仅看到false/false就结束。

该规则不改变模型输入、业务答案、采用决定、历史指纹或公开本体格式。通过反例后才用于后继正式构建；新读取策略、保存回答续接及真实预算冻结分别验证。

### 其余恢复前置，尚未以实现代替设计

空菜单需要封闭不适用的Schema分支，不能给空对象集填假对象或把空枚举改成任意字符串；旧实际Schema必须仍可重开。后继材料策略显式冻结，旧默认行为保留。来源材料仅可移走已经由Reader认证、模型无需解读的物理路径与摘要，正文、单元范围及原始引用权限保持。离线测量显示五份大输入仅sourceUnits物理登记约可移走263KB；须核真实完整prompt后判断能否通过原容量门，不把该数字当业务准确性证明。

已获准800次内对必要失败目标各至多一次后继重发，但仍须先认证保存的新答，避免重读正确结果。旧本批已完成READ／CHECK的保存恢复和失败重发必须分别记账；不能为绕过恢复接线而重新派发全部165组。端点错配及具体类型边界不由直接文本PATCH猜改；需精确的关系目标、既有对象身份及独立判断，当前权限不支持时先记录准确缺口，再做有限类型化设计。

状态：**生产原生交接及scripted工程纵切已实现；本次真实全链部分发布，未完成。** 用户已批准[H0—H5真实集中验收](../../plans/historical-execution-and-real-e2e-acceptance.md)。本批407职责已逐项对应93LOCAL和314联合处置；真实新回答271份、Provider失败4项、前置／容量等阻断132项。正式联合发布已在4GiB堆完成，额外恢复新增调用0；同一275份预算事件保持。实际新JVM二层准备通过227.348秒、RSS3,173,933,056B，生产Planner165组，READ／CHECK330槽和纠正预留48槽，共378槽，继承同一800段。二层已有163次实际调用、95份READ及16份CHECK结构合法，0次CORRECT；79项核对未启动。全批累计438次已确认启动、443预占，原800段余额357。正式部分结果保持FAILED／WITHHELD，新JVM读取和显示适配导出通过，但关系纠正、采用及数据验收没有通过，当前按用户要求只写后继设计。

此前暂停批次的284次启动、227份完整回答、57项失败、123项未启动及旧原答／冻结／额度保持为历史，不冒充本批结果；准确原件见[暂停交接](../../reviews/frozen-source-real-e2e-pause-handoff-20261108.md)。其悬置生命周期已按真实历史接受和受保护收口结束，旧历史字节除获准状态字段外不改。

材料/内存机制与真实测量由[分离详细设计](model-evidence-and-memory-separation.md)拥有；共享材料、模型表示及有界历史读取已有有限实证，不再称为“当前仅设计”。新发布消费者的内存门另见该设计7.6—7.8；局部测试不能替代真实4GiB恢复。

**本批既有调用约束：Luna／low／fast、800次共享物理启动上限、最多6并发。** 旧正常速度／fast冻结和原答分别保留当时身份；此处不改任何历史配置或追加授权。用户最新要求本轮不改代码、不新增调用；只有后继设计获实施批准，且准确来源、目标、历史和配对预算门通过，才继续未完成范围，不能凭旧H4授权自动恢复。

本设计处理[真实端到端预检](../../reviews/frozen-source-real-e2e-preflight-20261107.md)查实的三个阻断，执行见[整改及真实验收计划](../../plans/frozen-source-real-e2e-unblocking.md)。它是现有父计划及[实时第二层设计](scoped-relation-refinement.md#live-second-layer-production)的后继，不覆盖已完成的有限验收，也不把历史实验状态改成全链通过。

## 一、目标与取舍

从同一冻结源码重新产生技术材料，实际调用Luna形成首轮本体，再由第二层读取**这次首轮的完整语义、准确原答身份和必要出处**，完成新阅读、独立核对、有限局部纠正、分项采用、正式发布、新JVM重开及HTML对照。

采用“**恢复官方文件交接＋新增原生语义交接分支＋现有Store中的显式新增预算**”。不把新原生结果改名为旧封存历史，不把旧图、实验最终JSON或人工编写的业务后像作为新运行输入。不重新实施Provider、预算服务器、语言分析器或另一个调度框架。

| 可选做法 | 判断 |
| --- | --- |
| 把新首轮配置/原答标成旧封存格式，放宽父版本检查 | 不采用；来源形状、当前前像、作者及额度都会失真，独立重开仍不能成立 |
| 另建整套第二层运行器，复制全部历史进内存 | 不采用；重复已有执行器和来源核验，重新引入大内存问题 |
| 用准确原生来源适配现有实时闭环，并显式区分新授权与旧账本 | 本设计采用；补真正缺少的起点和消费者，旧分支严格保留 |

“完整”指程序生成范围中所有任务/语义成员都有真实处置，不能漏掉属性、规则、维度、基础量和指标；不承诺所有业务结论自动正确。未支持的全局判同、任意公式重写、完整生命周期及算法证明仍保留候选和原因。不能为得到漂亮图自动采用这些内容。

## 二、已核实的阻断和边界

- 正式采集运行`analysis-run:1310bda5b662787c27d919370ff74fe32d3fd8a35aa31e5ecc6956416fd78398`保存了FAILED/BLOCKED，独立读取的具体原因是同源有效POM不可用；classpath原文件也已缺失。源码准备本身可重开。两次操作配置错误另行保留，不能算客户源码或模型错误。
- `OntologyConfiguredRuntime.prepareLiveScope/liveParentVersionAllowed`要求已有特定派生父链；`OntologyArtifactReader.openLiveSecondLayerScope`仍从封存语义及归档原答认证。新首轮不能只换标签进入。
- 原生有限BUILD可接新首轮，但不是完整READ/CHECK/ADOPT。已审视图分支消费已有决定并零启动派生，不能替代新阅读。
- 实时执行Loop、历史会话重建、Runtime和独立采用均含旧十次验收边界；不能只修改外部JSON中的限额。
- 旧共享账本357次原生启动＋37次外部历史＝394/495，余101；旧实时验收子限额10/10已用完。它们不是账号的实际token余额。

## 三、恢复同源Maven交接：先修运行输入，不新写依赖模块

### 输入和产物

输入为已核R0、同源受信任副本、明确模块/目标JDK、同一组Profile/属性/settings选择，以及官方classpath和有效POM两份输出。新输出放在本轮持久运行目录的`maven-exports/`，不能再依赖系统临时目录。该目录是忽略提交的运行数据，不是生产class覆盖目录。

优先使用可独立追溯的同源原件；缺失时才申请两个具名官方导出目标。后续获授权的命令形状为：

```text
mvn -B -N -o -f ABSOLUTE_FIXED_COPY/MODULE/pom.xml
  org.apache.maven.plugins:maven-dependency-plugin:3.11.0:build-classpath
  org.apache.maven.plugins:maven-help-plugin:3.5.2:effective-pom
  -DincludeScope=compile -DexcludeTransitive=false -DoutputEncoding=UTF-8
  -Dmdep.outputFile=ABSOLUTE_RUN/maven-exports/MODULE.compile.classpath
  -Doutput=ABSOLUTE_RUN/maven-exports/MODULE.effective-pom.xml
```

这里的版本是具名第三方工具，不是新项目合同名称。本机帮助插件现有缓存为3.5.2。首先离线尝试；缺缓存或命令失败就保存原日志，不自动转联网、加仓库、改POM或追加compile/test/package/install。Maven可能初始化项目扩展，不能承诺零客户代码副作用。对固定jshERP的现有禁止执行规则，仅在实施批准明确包含上述两个目标时形成具名例外；本设计不授权执行。

两份文件必须采用同一模块和构建选择，分别记录实际退出、日志和摘要。Java继续用`JavaCompilationInputReader`核R0中的POM、源码根、编译级别、实际JAR及目标JDK。不能从旧运行记录手填“已求值”字段，也不能使用中性夹具的输出。

**最少代码：默认0个Java文件。** 只新增本轮配置和导出原件，复用原Reader和三个技术CLI操作；若真实输出暴露新的受支持性问题，先报告，不把Maven适配扩展混入本计划。明确保留属性式编译级别、生成源码等既有技术边界。

## 四、原生语义交接：补齐起点、来源和当前视图

### 交接的数据，而不是历史整树

新增有限拥有者`OntologyNativeReadingHandoff`，消费已核`OntologyScopedCatalogCheckpoint`、现行`OntologyRefinementInput.readScopedCatalog`和首轮目录投影；不得重新解析自然语言推导关系。

| 内容 | 必需字段及作用 |
| --- | --- |
| 来源和范围 | 准确首轮/联合checkpoint、拥有者、sourceBasis、实际任务范围及摘要；区别背景清单和实际派发 |
| 每条语义 | 原生`taskRef + category + JSON Pointer`、原值摘要、完整原值、记录级状态、准确依赖；ID仅由准确身份生成 |
| 原答 | 真实request/started/raw/outcome的已有Store地址及摘要；不是复制整个请求树 |
| 引用 | 源码物理单元、同源文件/块摘要、引文范围和用途/操作；非连续块不得拼成连续引文 |
| 原始→当前映射 | 原生值、无语义推断的展示投影、双向类型化地址映射及各自摘要；公开精简值不充当可编辑原值 |
| 审阅 | 原有机械检查、候选、真实接受、隔离分别携带；来源已核不等于语义已审 |
| 历史参照 | 旧HTML/原答/接受及保护清单的准确引用，限对照；不能预填为本次新模型结论 |

建立一个**未整理、经Reader核验的原生语义起点（准备态）**：按已有十类记录逐条投影；实体映射为对象，属性保留明确owner，关系保留实际端点/角色，公式保留操作数顺序、单位、粒度与条件。对象名字相同不合并，共表不合并，行数据不自动归主单，外键不自动变组成。缺可靠类型化映射的记录留在可读候选区并记录原因，不能静默丢掉。

当前视图尚未有第二层接受时，起点保持候选/原准入状态。没有完整可解析原答的任务保留失败；完整原答内已确认的坏记录及其依赖隔离，独立正确兄弟继续，不能因整份合同状态不佳抹掉所有内容。它是**正式第二层输入**，不是整理成功的业务成果。旧已接受决定只能在准确身份、前像、源码和适用范围全匹配时作为带来源的历史参照，不凭名字贴到新记录上。

### 正式身份与重开

新交接保存准确原生语义和来源索引，绑定首轮发布收据，并由现有准备/冻结产物保存其索引和摘要；不另起一个旧答迁移运行，也不必先制造旧封存检查点。第二层最终结果沿用现有五文件地址，通过新增语义格式登记读取、发布策略及准确producer/recipe。Reader必须可在新进程从新首轮原答和来源重新验证/重建起点及采用后像，而不是只信“已核”标记或操作方写的JSON。

新的实时分支直接接受这个**准确原生起点**，不再要求它伪装成旧`sealingProvenance.archiveInventory`。旧封存分支及其摘要认证完全保留；新旧来源有明确的类型分派，不能相互冒用。新分支首次发布后，后继纠正只读其当前值和必要来源，不重开整批历史链。

### 首轮本身的交接也必须成立

从新Step05经实际Reader取得地址、controls、sourceBasis、入口Schema；由现有Planner在准备阶段产生profile、manifest及范围摘要，冻结后再启动任务。不让使用者手写摘要来“凑齐配置”。接线放在现有Runtime准备路径，不另建CLI入口；如需查看无调用的准备结果，在现有start准备/冻结输出中提供明确回执，排队不等于模型启动。

首轮范围继续用页面登记＋明确追加后台入口＋真实依赖生成，保持全局技术统计口径。395仅为历史成员基线；新成员差异须有来源理由。没有适用的新范围/预算授权时停止派发，不截取前395，也不扩成2314。

## 五、第二层怎样组织阅读：按业务用途分组，按记录纠正

现有`OntologySecondReadingScopePlanner`消费已认证的原生语义与任务图：局部用途固定自身，单用途依赖归同组，多用途与独立计算保留各自职责，缺用途映射显式阻断。Runtime准备接点认证用途、原答、源码和实际预算后才能派发；Planner结果本身不授予语义采用权限。复用现有任务池，不给每条属性/每条图边机械新增一次模型阅读。

1. 以首轮真实局部用途为阅读根，将其准确依赖的关系、计算与绑定归入相关范围；独立计算或无局部归属的跨用途联系另列范围。一个共享结果只保存一次，必要时作为只读上下文引用。
2. 组内包含完整对象定义及其属性、规则、量/指标、维度和相关端点；准确类型化引用缺定义时，仅标记该记录及真实依赖不可直接采用，同组独立成员继续审读，不能将一条坏引用扩成整组阻断；跨组只沿准确依赖补必要上下文，不按文本名称扩展。每个原生语义成员有明确的主审范围；上下文出现次数不算新增身份或重复采用。
3. 新READ可以逐成员给出有据保留、局部问题、缺文或未解决，另给现合同支持的关系/边界/展示提案。增加封闭的逐成员核对与问题段，避免“一条可编辑目标”变成“其余内容没检查”。这只是候选审查，不是批量任意PATCH。
4. 每组真实独立CHECK核本次实际提案、逐成员处置及相同必要出处。READ与CHECK的任务身份及原答分别保存，不能同一次回答自审。
5. 只有确有问题的记录才生成具名纠正目标；沿用当前**每次一个准确编辑目标**及有限字段权限，不开放整组任意改值。纠正后另一次CHECK，正确兄弟不再重读/重写。来源、权限或额度缺失则保留该条，独立范围继续。
6. 新增来源只从问题/目标/操作绑定的同源菜单选取，不新增导航模型调用。问题、允许字段和补文事实可以由程序生成；正确业务后像必须由阅读产生。

组级初读不获得批量`RECORD_FIELD`改值权限：保留和问题是逐成员审阅，新关系/边界是候选主张；改动已有记录值必须转成准确单目标纠正，并先核原三次历史。已耗尽目标只能保留/说明问题，不能借组READ再改一次。

这要求新回答合同覆盖逐成员的审查与具名问题，不能只改Reader让结构通过。新格式选择有意义的名称；旧响应严格按原Schema读取。全局SAME、任意公式结构修订等未支持提案明确保候选，不借本计划悄悄开放。

逐成员审查沿用现有`questionAnswers`及原子核对容器：每个主审记录占一个由程序固定的问题位置，必须产生一个`MEMBER_REVIEW`，表达保留、具体问题、缺文或未解决；其他记录只作只读上下文。它不携带业务后像、不授予`RECORD_FIELD`权限。对象边界和关系等允许主张仍使用已有有限statement形状。独立CHECK逐个核本次真实原子，未核或被拒绝的分项不采用。

原生协议名为`native-first-reading-review`，由Material明确分派；旧协议和资源原字节保留。新动态Schema将记录、对象、原文单元和声明分别放入共享定义，不逐记录复制一套声明Schema；逐成员固定位置只引用同一答复定义。READ/CHECK均发送共同段、当前任务段、输出段，三段实际字节进入请求指纹。该输入与候选核对合同不等于正式采用已接通，正式分派、收据和Reader按P4/P5一并验证。

所有scope和责任映射在派发前冻结。组过大时只按已有物理单元/用途及有据依赖拆分，重算实际scope数和预算；不能运行中无限补问。并行使用既有任务池，首批最多6；同组READ→CHECK→CORRECT串行，同一可写记录不允许两个并发写者。旧Loop当前逐scope同步执行，必须实测新分支的实际并发，不能把配置写6当成已经并行。

## 六、预算：旧账本不动，新授权显式追加

### 当前与未来授权分开

**本轮设计工作新增允许启动数为0。** 旧共享账本仍394/495，旧live验收仍10/10；这101次不能自动计作本次完整重跑的预算，也不授权第四次旧目标纠正。

在原`PrivateModelJobResultStore`增加有限的“获授权的新全链批次”绑定，不新建预算系统。新授权声明含：授权引用/摘要、目的、本次sourceBasis及范围、最大物理启动数、并发上限、旧账本准确引用、原始基线和有效执行阶段。创建/冻结声明不代表程序签发用户授权，必须有实施/运行批准的准确记录；缺授权一律不派发。

新批次在**同一个journal根**下使用由授权摘要绑定的新批次子账本；旧limits、starts、finished、observed和外部历史原字节保留，不复制旧账本、不覆盖旧上限。每次汇总分列：旧占用394、本批新占用、本批余量、已知跨批累计。原始基准cohort与新增批次分别识别；不能把改run、task、版本或journal目录当新授权。

首轮、第二层READ/CHECK、局部纠正、失败启动共用本次总上限。若分阶段补充授权，新增额度记录为引用原批次的不可变追加授权；新增启动绑定准确授权段，汇总为已批准额度之和，不能改初始限额文件。原授权段的启动及重开按当时绑定认证，后续授权不篡改旧收据，也不能把同一追加额给两个兄弟重复使用。同一授权只能生成同一个批次身份；并行兄弟不能各获一个新池。现有文件锁、started/observed/finished原语继续使用；未知STARTED保留占用且不自动重发。旧路径保持旧十次规则；新路径按本批授权及原目标槽位核验，而不是全局删掉所有“10”。

### 授权段在现有Store中的有限落点

`bindAuthorizedReadingCampaign`只消费正式Runtime核过的精确授权JSON及已有预算绑定。授权绑定来源、完整入口集合、规范journal根摘要、稳定authorizationId、前段cohort与准确快照、新增启动数和并发数；授权ID不随run、阶段或版本改变。对应数字未冻结时不派发。

既有limits、starts、observed、finished逐字保留。授权段复用原预算目录和锁，另存准确授权；为前段追加不可变的封口收据，之后前段仍可查询和认证，不能再启动新请求。封口和新增段的绑定在前段锁内完成，避免两个兄弟用同一历史各开一池。后续追加必须引用最新段；不改初始限额，也不重复消耗同一授权。新的limits携带授权摘要和前段快照，事件继续使用现有实际启动、观察及终态原语。稳定纠正目标仍使用原journal根下的同一三次账本。

换run复用同一新增段；改变授权内容会在原段目录触发漂移拒绝。将授权复制到另一个journal根时，根摘要不符，不能获得新额度。独立重开重新检查授权、前段收据和预算，不恢复模型历史树。

### 预算怎样算清

| 符号 | 来源 |
| --- | --- |
| N | 新技术材料实际生成、需重新阅读的首轮逻辑任务数；有据前置阻断单列，不能当已阅读 |
| S | 新首轮语义经ScopePlanner实际生成的主审组数，不是记录数或395的固定倍数 |
| C | 已冻结允许的局部纠正启动总槽位，按每个准确目标真实剩余轮次计算，最多三轮；原耗尽目标为0 |
| F | 单独批准的失败后再次启动余量；初始建议0，未知STARTED不能使用它重发 |
| B | 本次批准的新增物理启动硬上限 |

新阅读和独立核对的基本量为`N + 2×S`；如果纠正均需独立核对，保守预算为`B = N + 2×S + 2×C + F`。补文本身0调用；补文后再次阅读/核对照实计入。复用已保存同批成功终态不再启动，但也不能把历史旧答计为本次新回答。

**目前S与C尚无新材料实测值，不虚构最终B。** 实施后分两道门：先用新技术清单冻结N和首轮数值限额；首轮结束用真实语义冻结S、目标历史及第二层数值限额。若一次批准覆盖总额，两阶段共用该总额，第二阶段仅收窄；若首轮时尚不能给出可信总额，批准中明确第二层暂为0，待准确清单及额度补充批准后再派发。任何情况下都先保存可读数字预算表，不能先花完再解释。

新增授权不清除稳定目标历史。能准确对应既有目标的纠正继续用原identity与三次账本。对应不明时不能编新身份绕过旧额度；该编辑留候选。新首轮的从头识别在新的明确重跑授权下计账，不因此把历史受保护目标重新获得三轮。

## 七、正式采用、保存和展示

正式采用器分别核：原生起点、当前前像、READ、独立CHECK、纠正链、权限、同源材料、真实预算收据和记录依赖。只有允许的分项改变当前视图；单条错误不删除正确兄弟。原始值、候选、已采用后像和未决问题同时可追溯。

复用现行五文件地址发布，采用新的语义合同组合：

| 层 | 拟用语义名称 |
| --- | --- |
| 原生交接 | `ontology-native-first-reading-handoff` |
| 逐组范围 | `ontology-review-scope-from-native-readings` |
| 计划／执行配置 | `ontology-plan-read-review-adopt-native` / `ontology-execution-read-review-adopt-native` |
| 阅读材料／回答 | `ontology-native-reading-review-material` / `ontology-native-reading-review-response` |
| 批次预算声明 | `ontology-authorized-reading-campaign` |
| 发布producer／recipe | `ontology-reviewed-native-readings` / `native-first-reading-with-independent-review` |
| 五文件格式 | `ontology-catalog-from-reviewed-native-readings`、`ontology-coverage-from-reviewed-native-readings`、`ontology-admission-from-reviewed-native-readings`、`ontology-log-from-reviewed-native-readings`、`ontology-source-map-from-reviewed-native-readings`；注册表逐个精确登记，不使用通配规则 |

这些名称待G0核占用后精确登记，不是已存在的可执行合同。旧版本及旧资源字节保留。新合同的Writer、Reader、原子发布门、私有配置路由、首轮Reader白名单必须同批闭合，不把新载荷塞进旧格式。

HTML、Markdown、JSON均消费同一新正式目录，沿用指定v6模板。对象可展开属性和明细，关系可打开业务含义、连接字段、约束、条件、动作和结果。缺依据不补造；同时存在业务方向与字段引用方向时分别展示。新图不手工拼回旧图，未完成项及继承准入独立说明。

## 八、最少生产文件与明确不改的部分

路径均相对`src/main/java/org/sourceanalysis/app/`。以下15个是本设计的最小计划接点，包含2个新有限拥有者，不意味着每个都要重写；已有能力按实际消费者复用。

| 文件 | 必要修改 |
| --- | --- |
| `adapter/cli/OntologyConfiguredRuntime.java` | Step05准备交接、原生起点、范围/授权冻结及实时分派；不在CLI重写Loop |
| `analysis/knowledge/OntologyNativeReadingHandoff.java`（新） | 原生记录/来源/当前视图的有限映射、认证及合同常量；不读取旧整树 |
| `analysis/knowledge/OntologySecondReadingScopePlanner.java`（新） | 从真实用途和类型化依赖生成主审scope、上下文与成员守恒 |
| `runtime/OntologyArtifactReader.java` | 新原生来源准入、当前前像、正式后像重建；旧封存认证保留 |
| `analysis/knowledge/OntologyRefinementMaterial.java` | 新逐成员审查/问题合同，实际发送/解析/独立CHECK同合同 |
| `analysis/knowledge/OntologyRecordCorrectionLoop.java` | 新批次限额、组核对到定向目标、有界纠正和实际并行；历史重建同规则 |
| `analysis/knowledge/OntologyBusinessRefiner.java` | 新协议沿原Provider/原答Store派发，复用任务池，无新启动器 |
| `analysis/knowledge/OntologyReviewedComposition.java` | 认证本次原生READ/CHECK与分项采用；不把原生候选当旧已审事实 |
| `analysis/knowledge/OntologyCatalogPublisher.java` | 准备态交接的冻结绑定及最终新五文件写入，保存未决和真实调用来源 |
| `artifact/AtomicCanonicalPublicationEngine.java` | 新producer/recipe/文件集合/策略准确组合，错误组合拒绝 |
| `runtime/modeljob/PrivateModelJobResultStore.java` | 现有Store内绑定显式授权批次，共享原子预约、原账本与目标历史保持 |
| `runtime/OntologyUseExecutionContext.java` | 携带经认证的新授权绑定；保留旧构造/旧proof编码，不用新可空字段破坏旧字节 |
| `runtime/PersistedOntologyRunExecutor.java` | 首轮执行消费同一授权；不自己另建预算池或派发未选阶段 |
| `analysis/knowledge/OntologyCheckpointReader.java` | 新首轮冻结配置/授权的准确读取与重建，旧规则不漂移 |
| `adapter/cli/OntologyFrozenSourceRouting.java` | 新私有配置的精确来源路由，与Reader/Runtime一致 |

配套为新policy、三段提示/Schema资源、必要配置示例和Skill交接说明。不改`JavaCompilationInputReader`的依赖推导规则，不改Provider实现，不改历史冻结Import/Completion/Renderer外层、旧模板和原资源。若测试证明额外生产消费者确实必须修改，先记录接口与理由、更新本表；不把“薄”当成遗漏消费者的理由。

## 九、性能约束和端到端推导

正常链路：官方Maven文件→新技术三步→新首轮LOCAL/联合→原生语义交接→逐组READ/CHECK→必要纠正/CHECK→一次累计发布→独立重开→模板HTML。

每一箭头必须有准确正式产物和真实下一消费者：技术材料不冒充入口证据；首轮配置不依赖人工生成语义JSON；原生候选不冒充语义接受；核对读本次提案；发布不只存HTML；Reader重建新采用。任一箭头只有脚本转换或旧答回放时，真实全链门不通过。

第二层常驻量应与“语义目录＋在途scope及必要源码”相关，不与全部历史任务图或历史请求树大小相关。同次执行复用已核绑定；跨进程重新认证。正常二层路径旧实验整树恢复次数目标为0，并记录真实调用/读字节证据；新首轮首次认证量单独报告，不能把源码真实性核验删掉换速度。

不预先承诺下降多少GB。现有真实旧图导出约2.70GB只是旧链基线。实施后分别测技术采集、首轮准备/执行、二层准备/执行、发布和独立导出的wall、峰值RSS、读取字节/选中保留字节、实际请求/Schema/回答字节和物理启动数。新旧不能用不同操作混算性能改善。

## 十、真实验收及完成边界

**先离线程序门，再真实全链；两者分别报告。** 离线可用scripted Provider验证交接/拒绝/隔离，但不能关闭真实门。

真实门须满足：新技术产物由正式CLI产生；首轮选中范围实际派发Luna；第二层实际新READ及独立CHECK；有真实问题时实际定向纠正及再CHECK；分项采用；正式发布；结束写进程后新JVM重新核原答、来源及结果；实际鼠标检查新HTML。

如无真实错误或缺文，不故意删材料制造它们；对应子门记“未触发”，不能称真实修正/补文通过。范围中被前置阻断的任务另报，禁止把执行完、图可打开或部分答案正确写成全语义完成。

对照保留完整旧HTML与指定v6参考。第一层与第二层新答按业务职责、身份边界、关系端点/方向/字段、条件/动作、归属、量单位/粒度/公式比较，分逻辑一致、有据改进、确认回退、未解决。文字、编号、顺序可不同；公式操作数、有序路径和条件的语义不能丢。

四条修复、三对采用、七条事实分别列新来源和对照见证。旧产物原字节不变；新图如未重新得到等价的保护结论，必须标缺口并不通过对应守恒门，不能偷偷抄旧答案补齐。当前旧图和新图并列保存，比较JSON及实际点击同一正式目录；不以截图相似代替数据核验。

实施预计约**20—31有效工时**，含有限操作和人工核对；新模型执行、排队与Maven缺缓存等待另计。它比“恢复两个文件”多，因为包含原生起点、分组审查合同、授权消费者和独立重建。精确执行分解和时间更新门见实施计划。

## 当前实现边界

`OntologyNativeReadingHandoff.selectRecords`已消费现有Store签发的`VerifiedSelection`，委托原生完整记录目录保留十类及辅助记录，按准确checkpoint/原始位置/回答摘要生成地址。返回`PUBLICATION_ONLY`，候选状态不升级；不包含整个Schema、准备树或未选清单。它尚未认证完整原生job/raw权限、独立sourceBasis与生命周期，因此不能签发可编辑或可采用资格。

两份真实历史LOCAL经原有流式Reader认证后选出62条，保留行798280字节；程序未打开325MB清单。这个数字是选读材料量，不是进程RSS，也不是已经完成新Luna识别。选读代码/证据在本轮implementation目录保存。当前值投影已增加十类候选的原值保留、准确owner/端点地址及公式输入索引；不按名称归并、不从库存或外键推父归属。它仍是准备态，尚未签发完整source/raw权限。完整映射资格、用途规划、新授权及正式闭环仍待接通。

### 当前直接核验边界

原生交接直接测试已覆盖严格原答比较、私有实发快照与公开结果的区分、同源物理切片核对、身份/属性分类保持及独立正确回答保持。物理切片菜单并非材料充分或业务正确的证明；原始完整请求仍保留，不复制进模型出站输入。真实旧LOCAL两项的原始启动指纹和raw均与正式发布一致；候选投影含49条业务记录，另有一条准确依赖在所选范围外，保持显式缺项。该回执仅证明发布与原答对应，不授予源码已闭合、语义已审或PATCH权限。尚未接通正式新首轮到第二层，不作为全链通过。

### 技术产物驱动的准备输入

新增明确的用户配置 `ontology-reading-from-technical-materials`，保持原公共命令。其ontology必含`materialRunId`和完整profile，可另声明准确的`readingCampaign`及`savedFrontendEvidence`；禁止混入手填的manifest/source/controls证明。程序先独立重开R0，再认证该run的ASSEMBLE_MATERIALS输出及准确Step05发布，从真实描述符取唯一入口格式，委托现有Adapter、补文和Planner生成范围基础。正式冻结仍保存完整普通首轮输入和摘要，不修改历史配置；查询此用户配置不运行准备。该接点需正式技术实物和CLI验证，单元形状通过不代表端到端通过。

原生逐成员协议已接入现有Refiner和Loop的READ/CHECK分派以及类型化局部检查。分组阅读不授予字段修改权限；真正纠正仍需准确单目标合同。此接线仅已做模拟Provider验证，正式Runtime/发布采用尚未完成。

### 原生认证与轻量职责索引

`VerifiedNativeHandoff`只能由内部工厂构造；工厂要求正式冻结源码Reader，重新认证登记文件，分别核原生raw/started、私有实发快照和公开值。返回逐任务可阅读处置及连续物理切片，不把源码有效当语义接受或字段修改许可。相同物理片段共享正文，不同任务用途索引分别保留；同一检查点的不同选读块不能互相覆盖。

用途依赖从正式首轮manifest按Jackson流式读取。只驻留任务职责元数据；大recipe进入摘要流而不变成常驻树。原native清单摘要、发布描述符及独立来源仍核验，不能只相信wrapper里的摘要标签。联合前置按runtime wire与metadata两种明确编码对齐；独立计算无关前置不能强加，普通关系仍须准确LOCAL检查点和成员摘要。上述认证/流式索引已增加直接验证，完整Runtime消费者和真实资料正例尚在实施，不作为端到端通过。

### 用途上下文与授权范围恢复

原任务签发的实体别名、端点候选和已有关系绑定作为每任务一份只读上下文保留；不复制原请求、重复body目录或登记诊断。跨用途根定义作为上下文，不能增加主审身份数或编辑权限。逐成员输入按准确nativeRef包装完整原定义，保留十类和辅助位置。无raw/实发快照/同源切片的成员不能因scope标成readable而被派发。

新原生协议只有在Store认证的新增授权段内，才允许使用该段冻结数值上限。实际启动、会话重开和分项处置重建共用同一上限；历史十次接口保持十次。直接模拟覆盖六组共十二次读取/独立核对及重建，不计为Luna业务调用。原组三次纠正仍需单目标身份；分组READ不授予批量字段修改。

### 新授权首轮的冻结格式

首轮公开结果继续现有已支持的产物格式；预算扩展使用独立私有格式 `ontology-execution-source-bound-authorized-campaign`。它保留完整现行来源对齐规则、实际范围和模型绑定，另冻结 `readingCampaign` 的准确父预算与授权原件。普通历史私有格式不接收该额外字段。轻量来源路由只提供元数据，不认证授权；Runtime及Store必须重新核对父段、根、范围、数值、授权摘要和实际cohort，执行器继续通过同一冻结身份恢复。此格式的来源元数据读取在本轮实施，正式完整配置、真实派发仍待验证。

### 授权预算在执行器中的完整消费

并发证明记录表达已经认证的实际限额，要求 `1 ≤ 本次并发 ≤ 授权并发 ≤ min(8, 启动上限)`；不能要求授权并发必须恰好为8。数值检查不授予额度，真实Store仍按准确cohort、来源、入口、启动数、并发和原journal认证。合法407次／6并发应可表示，旧495次／8上限继续严格读取。

当前执行与前置回答的冻结流式读取共同识别来源绑定、显式新授权及同源旧前端投影三种精确配置形状。只在对应格式接受 `readingCampaign`／`savedFrontendProjection`，旧格式不能夹带新字段。复用见证逐值比对独立Reader重建的corpus provenance；授权用已有Store只读重开原父段和同一子段，核完整授权、来源、成员和限额，不在此创建、预占或补充额度。所有冻结文件仍核全文件摘要及闭合字段集合，不能仅识别格式名即跳过验证。

本轮真实授权准备曾在模型发送前因“授权并发必须等于8”失败，耗时293.92秒、峰值RSS7717445632字节，新增业务启动0。该失败不是上下文或模型语义错误。直接反例修复后，还须通过正式准备、执行及独立读取，不能用构造器测试宣称真实链路完成。

### 独立用途的实际并发入口

`OntologyRecordCorrectionLoop.executeNativeReviewBatch`仅接受有Store认证新增批次、无组级纠正身份的原生READ目标。先完整校验全部目标及READ/CHECK成对上限，再把独立READ交给既有Refiner／BoundedModelJobExecutor；只有结构完整且解析通过的真实提案才进入独立CHECK批次。随后使用同一run的准确任务、指纹及已保存结果恢复既有会话与处置，不新增调度池。会话恢复若发生新物理启动，视为接线错误，不冒充缓存成功。该入口不发组级PATCH，也不取代后续准确记录纠正。

两独立READ的同步门反例验证实际同时进入既有任务池；同一次运行仅有四个物理调用。19项原生材料、旧Loop及预算检查通过。此为scripted工程证据，尚未接入原生正式CLI与发布链，不能算真实Luna或P3全项完成。

### 原生正式计划的精确声明

新`ontology-plan-read-review-adopt-native`声明仅包含`schemaVersion`、`profile=DERIVE_REVIEWED_BUSINESS_VIEW`、`firstReadingCheckpoint`、`jointReadingCheckpoint`、`readingBudget`与空`tasks`。前者必须为正式首轮模块地址，后者必须为正式联合目录地址；不要求或伪造旧封存、旧派生目录、旧归档清单。范围与源身份均由这两个正式拥有者及其真实前置推导，不由调用者提供记录答案。`readingBudget`仅收窄该来源已冻结的授权批次，计划解析本身不授予新额度。Reader、Runtime、采用器和五文件必须消费同一重建输入；仅能解析新计划不代表已能执行或发布。

正式范围规划必须消费`VerifiedTaskGraph`，由现有Canonical Store完整流式核验清单摘要后私有构造；外部JSON即使声称相同manifest摘要也不产生该能力。原有JSON重载仅作不可派发的草案／诊断。与`VerifiedNativeHandoff`共同校准准确checkpoint、来源及清单身份，Runtime冻结其程序重算结果，执行和独立重开再次认证。

### 逐成员确认与业务后像分开

原生`MEMBER_REVIEW`只确认准确原始定义，不修改其业务值。每个成员要求本次真实READ和独立CHECK、准确原始记录地址和原值摘要一致；KEEP必须有自身的ACCEPT及合法引文，拒绝或需补文的成员继续候选，正确兄弟保留。该确定性投影不授予来源／预算能力，正式采用必须先由Store和Frozen Reader认证整对原答及冻结目标。采用确认回执与原始记录分开保存，不能给原始值补一个“已验证”标签后跳过重建，也不把确认定义冒充已经纠正错误字段。

### 正式采用能力的来源门

`openNativeFirstReadingReviews`消费Reader私有构造的原生交接和任务图能力，从真实RunStore重新核联合结果拥有者；重新生成范围、材料及全部固定问题，按同一授权批次恢复READ/CHECK会话和实际未决处置，再从私有Store重取每份原答。现有真实请求认证器重新比较输入、Schema、提示、指纹、原答和物理源码单元；核验成功才构造私有的`VerifiedNativeReviews`。它首先承载逐成员确认，不因此开放尚未接通的关系分项、PATCH或正式发布。

交接仅保留实际核验过的结果／source-map载体与R0元数据引用；任务图另绑定实际manifest载体引用。引用进入新发布上游，原文仍由冻结Reader按需认证；不把全部旧manifest或旧请求整树带入第二层内存。

新五文件的发布策略位于正式资源`artifact/policies/ontology-reviewed-native-readings.json`；每个类型／格式逐个精确注册。`ontology-reviewed-native-readings`仅可由`ontology-execution-read-review-adopt-native`拥有，对应配方固定为`native-first-reading-with-independent-review`。旧producer和旧私有配置不能借新格式进入。该注册不改变旧策略字节；Writer、Atomic及Reader的实测仍是启用新写入的前置。

逐成员确认同样执行公开安全边界：提案或独立核对含本机路径／私有字段时，只在公开投影保留准确目标、摘要和`UNSAFE_PUBLIC_REVIEW_CONTENT`，不复制问题原文。完整原答仍在私有Store。该叶不采用，正确兄弟仍可确认；正式发布前仍检查完整公开文档，不能把“核对ACCEPT”当成允许泄露私有内容。

新五文件由`documentsNativeFirstReadingReviews`从同一采用能力确定性生成：目录保存原生语义视图与确认回执，coverage分开本次实际启动、确认成员、候选及未审定义，admission继续WITHHELD；日志和source-map保存准确来源、原始定义地址、物理切片元数据与输入绑定，不复制全部请求／源码正文。正式Reader须重新生成并逐文件比较，不能只读保存的确认状态。选择性审查不得继承父范围的“全部已审”结论。

覆盖分母必须分开：原生登记成员包括辅助观察，业务定义仅指十类投影。确认／候选业务定义、辅助成员审查、未审业务定义和未审登记成员分别按准确地址去重计数。不能用辅助审查数量扣减业务缺口，更不能将负值钳成零。source-map同时保存全部登记成员的准确原始地址，辅助记录不会因未成为业务节点而丢失来源。

`OntologyCatalogPublisher.publishNativeFirstReadingReviews`只消费上述私有构造的采用能力，要求准确的新策略注册表，沿同一模块地址写原五文件；上游绑定实读的首轮结果、source-map、manifest和R0出处。原子发布门和独立Reader尚未通过前，该方法存在不构成新分支可用的证明。实际启用以隔离存储的真实发布和新进程重建回执为准。

### 原生发布的精确合同门

原子存储将`ontology-reviewed-native-readings`与五个`ontology-*-from-reviewed-native-readings`格式作为单独组合认证。目录、coverage、admission为完整JSON，log及source-map为JSONL；文件集合仍为现有五文件。旧producer不能安装新格式，缺任一文件拒绝。新增策略与旧策略分开，不改旧资源摘要。直接八项合同测试已验证新组合安装、关闭后重开和旧组合保持；真实父结果加隔离scripted审读亦已通过实际Publisher安装。后者不是新Luna识别、CLI贯通或独立JVM语义验证；Reader重建与正式Runtime仍须继续接通。

### 原生Reader重建与失败处置

`OntologyArtifactReader.forNativeFirstReadingReviews`要求私有构造的采用能力和准确冻结输入；每次独立读取均由调用方重新认证原始父结果、实发材料、READ/CHECK、源码和预算，再重新生成原五文件、检查上游、策略公开等级及规范内容。仅拥有合法发布收据不构成语义采用认证。当前已接通目录、coverage、admission和source-map；HTML及正式CLI的原生路径尚未完成，不宣告可用。

原生范围可由Store认证的manifest直接推导其内部摘要，仍逐字节核整个manifest、内部声明摘要及sourceKey，不要求用户手填摘要。旧显式摘要入口保持精确比对。

`openWithFailedDispositions`是独立的原生处置入口：允许认证已发布的前置阻断、容量阻断、终态不明或Provider失败，且只有原件中的Schema、回答、source-map及其摘要都确实为空时才按无回答处置恢复。成功或复用记录不能借此缺来源。旧`open`继续拒绝选择这种空来源记录。失败记录不获得可阅读、引文有效或业务通过状态；用于保证范围分母和失败原因不消失。实际CLI准备同时保留这些任务及其无回答原因，不生成替代业务答案。

### 同源旧前端证据的受认证投影

本轮用户明确选择复用同源旧前端证据，而非增加前端解析能力。新Java／SQL及其Step05保持原件，旧前端请求、页面上下文和必要源码单元从已发布的同源Step05前端面向取得；该Step05已消费原91请求索引。不把旧前端格式重标为新格式，不重发旧技术产物，也不使用旧模型回答生成本次业务答案。

该适配是首轮阅读材料投影，不伪装成新的Step05发布。两个实际Step05须各自通过原Reader、原策略、准确源身份和规范摘要认证；旧材料可以由已保存首轮请求中准确的evidenceInput定位，不读取那份旧业务回答。前端投影必须逐入口按准确entryId和完整入口身份对应；不存在的入口明确阻断，不能按名称或URL猜替代。Java、持久化及其来源逐值保持，新旧前端面向和差集回执分别留存。页面、请求实参、wrapper、回调、源单元和条件均保留；不能仅复制请求URL。

新冻结配置必须明确绑定该投影配方、两个原件及策略、逐入口前后像和结果摘要。正常执行和独立Reader从同一输入重建；公开first-reading请求仍以本次Step05为技术基线，额外前端来源由准确冻结输入及source-map追溯。投影使材料指纹与请求指纹变化，禁止命中旧模型回答冒充新识别。范围重新由投影后的真实页面／用途产生，并逐职责解释与395基线的差异；395不是截取上限。

该受认证投影尚未实施。历史技术运行请求存在旧形状差异，不能通过宽松解码或修改历史JSON绕过；优先使用已经可认证的材料引用及原规范发布。若原材料Reader不能认证，保留断点，不能手写材料补齐。


### Actual saved-frontend preparation and execution boundary

The official CLI prepared 407 selected duties: LOCAL93, REFERENCE203, COMPUTATION31, BUSINESS_BINDING80, across31 entries. Historical395 has the same93 LOCAL and31 COMPUTATION logical duties; SOURCE_SELECTION remains29 REFERENCE and32 binding duties. GENERAL_LINK changes176->174 REFERENCE and34->48 bindings. The exact technical entry-pair sets change146->131 (95 shared,51 removed,36 added); all95 shared technical feature payloads differ. All34 historical general binding duties remain, with14 additional exact-page-use pairs. Member/feature receipts are retained; these changes are not yet a semantic-improvement verdict.

Historical page contexts can list requests from another instance on the same page: the actual PurchaseIn context instance#linkBillList also lists default-instance add/update requests. New exact-instance validation reports REQUEST_PAGE_IDENTITY_MISMATCH. Source authentication does not prove ownership completeness. Do not change instance labels, drop original members, or relax the boundary to force395. Distinguish this source limitation from an actual projection defect before deciding dispatch eligibility.

Saved-frontend configurations allow preparation without a campaign. Execution must require a structurally valid readingCampaign before reaching the existing executor; the Store still authenticates the actual parent, authorization, scope and digests. Missing new authorization must not consume the old394/495 segment. Legacy configurations retain their original behavior. Native second-reading plans choose their own semantic execution format and persisted-parent rule; this routing has direct coverage but full Runtime execution/query is not yet complete.

Current maturity correction: raw/start/prepared/Frozen Reader authentication, opaque task graphs, scope planning, member KEEP adoption, exact five-file Atomic publication and reauthenticated data Reader have direct positive integration evidence. Native CLI preparation and independent inspect now pass; direct formal Publisher/Reader HTML/Markdown export also passes with scripted receipts. Full relation/facet adoption, exact record corrections, complete CLI execution, independent JVM HTML and fresh Luna acceptance remain incomplete. Earlier statements of these mechanisms being wholly absent are superseded by this explicit maturity boundary; no full E2E success is claimed.


### Direction-only first-reading relation projection

REFERENCE direction-only answers select two issued alias keys inside one exact comparison/link binding. The handoff must retain the mechanically resolved typed endpoints as projectionReferences, separate from the unchanged nativeValue and its digest. Resolution uses the exact response pointer, parent binding, that task's source-map entityAliases and the matching endpointScopes membership; no name matching or inference from direction text. FIRST_TO_SECOND / SECOND_TO_FIRST swaps only those two authenticated selected definitions. Missing/ambiguous aliases become a local projection issue; never substitute another same-name definition. Add resolved endpoints to declared dependency references so second-layer context contains the actual types. Existing explicit typed-reference answers remain unchanged.


### Native Runtime frozen execution and readback

The native branch freezes only the verified preparation binding, provider identity, exact source request reference, both parent checkpoints, plan and output controls; it does not duplicate full goals or parent histories. The output registry must be the native five-file registry, explicitly selected by the new configuration. Start authenticates parents and freezes the binding, execute regenerates it before opening the Provider, and artifact readback regenerates it before reopening READ/CHECK and all five files. Existing separated execution, persisted coordinator and model pool own scheduling; no standalone runner is introduced. New native failure is nonzero and never installs success output. Native plan optional readingCampaign uses the existing exact authorization shape and Store, permitting the second phase to bind a separately authorized successor after actual S/C are known; absence grants no extra starts. Queries only reopen already-created budget bindings and cannot create a successor.


### Native output to the unchanged business-view template

The native derived catalog supplies a mechanical presentation: all explicit object addresses become graph nodes; only existing relations with both exact object endpoints become edges. Relation identity, direction and parallel edges remain distinct. Scope graphs use only their assigned primary relations and authenticated primary/context definitions, never infer an edge from co-occurrence. Object property panels use exact ownerRef links; no child ownership is inferred from table names or a CONTAINS label. Rendering consumes this formal derived view through the existing v6 template; no old HTML data is copied. Missing endpoints remain issues and records, not invented links. Native HTML/Markdown keys may be advertised only after the Reader has regenerated all five files and successfully rendered that same catalog.


### Native bootstrap execution selection

A native material-owner declaration contains no caller-selected legacy task arrays. Execute preflight must treat that absence as an empty explicit legacy selection only for the closed validated native declaration and only where an empty selection is allowed. It still independently reopens the technical owner, derives the page scope, regenerates material/manifest and compares the complete frozen configuration. Supplying proof fields or legacy selectors in the native declaration remains invalid. The one-LOCAL independent framework fixture now passes actual configured transport, publication and true contract checks; the broader native workflow is not yet fully accepted.

Native compact report claims retain exact session addresses, question order and task order, while complete raw answers remain in the original private Store. Reconstruction authenticates complete actual sessions and compares the exact compact projection; it cannot accept altered task/question IDs. A projection issue such as unresolved directional endpoints prevents MEMBER_REVIEW KEEP adoption for that record, even when the independent model says ACCEPT. Correct independent members retain their original results.


### Saved page-context membership is not new instance ownership

Additional zero-model comparison found a projection mismatch: old saved contexts are page-level request-ID membership, while the newly projected reading entry had been consumed as exact-instance context. Current-owner duties dropped from27 nonempty historical menus to9, with18 empty new menus. Preserve the old page membership only in the authenticated saved-frontend projection: exact request IDs and page path/hash must match, but the original context instance label is not rewritten and does not become an exact-instance ownership claim. Other-entry members remain in the original source; only actual requests present in the current entry contribute roots. The new native frontend format keeps its strict instance checks. Receipt membership explicitly distinguishes SAVED_PAGE_REQUEST_MEMBERSHIP from REQUEST_ID_MEMBERSHIP. These are technical reading candidates, not business parent/adoption decisions. The actual old index must authenticate every referenced request/page before granting this compatibility mode. Source units are sorted deterministically by exact identity; no purpose is merged because a body is shared.

### Canonical standalone computation headers
The selected-outcome reader accepts the exact existing Publisher shapes: mixed stage profiles, explicit single-kind headers, and standalone COMPUTATION with null or explicit readingKind, empty prerequisites and no stage profile/selection hash. Missing selection hash is permitted only for that independent computation shape. Header pairs, row kinds, receipt inventories, source hashes and actual raw authentication remain mandatory; historical artifacts are never rewritten. This compatibility is not semantic acceptance.

Independent C has no artificial LOCAL dependency: after strict selected-publication authentication, native combination recognizes the original no-profile/null-kind standalone-C header as well as explicit COMPUTATION. Mixed catalogs still require their exact declared LOCAL receipt. The small configured CLI fixture must use no unrelated prerequisites for independent C; earlier failed fixture runs remain FAILED, not retried in place.

### Native statements and finite adoption
The native MEMBER_REVIEW is a separate audit fact, not a replacement definition or a blanket acceptance of every statement in the answer. Additional OBJECT_BOUNDARY, RELATION_FACT, RELATION_FACET and DISPLAY_SUGGESTION atoms must reach the existing typed adoption checks with their exact independent verdicts. MEMBER_REVIEW atoms are excluded from that older typed-item projector rather than mislabeled as unsupported statements. The adapter may translate structural wrappers/addresses, never names or business values. Missing relation authority remains a candidate; it cannot borrow an unaccepted member or a rejected sibling's endpoint. Empty extra-atom sets must leave the original view unchanged except for the member receipts. Positive association adoption is a required direct test before real dispatch; subsequent HTML must consume adopted formal structures, not the raw answer.

原生关系的分项采用已接入现有typed采用器：额外事实逐原子认证；普通关联和组成不借成员KEEP整体放行。关系分项可以引用同一原生关系自己的准确KEEP＋独立ACCEPT，前提是该关系已通过来源、前像和机械端点投影，且两端都在同一准确上下文。这个分支只由native协议进入，不给旧协议增加可伪造的已审菜单标记。缺独立接受的关系仍不能作为分项owner。额外事实、分项和边界保留各自提案、核对、出处；正式图只投影ADOPTED/ACCEPTED/VERIFIED的准确地址。图边范围由其原始目标和scope约束，不因两个对象同现就补边，不按名称或端点消重。

页面兼容复测得到407项（LOCAL93、REFERENCE203、COMPUTATION31、BUSINESS_BINDING80），来源调查29项的归属菜单由18空/9单/2多恢复为27单/2多。157处页面身份错配及18处来源归属缺口消除；PARTIAL_NAVIGATION、未配对用途及非字面量缺口仍保留。两个多用途菜单不能强制取一个。修改后的任务地址有256个变化，属于配方变化，不用旧任务身份冒充新请求的精确缓存。该排队运行未派发模型，真实语义仍未验收。

### 本次状态与继承状态
第二层不能复制首轮的executionComplete、contractComplete、requiredScopeComplete和semanticReviewState。本次原生结果从已认证的报告逐项生成：未知启动使执行未完整；未取得完整提案／核对或未派发的范围不能宣称合同和范围完整；独立正确成员仍能得到PARTIAL_SUPPORTED，正式准入继续WITHHELD。coverage分别保存currentState和inheritedSourceState，来源身份、原首轮状态不改写。Reader用同一个VerifiedNativeReviews重新计算本次输出字段并逐值比较，不能只相信运行输出中的成功标签。模型指出问题但尚未纠正的成员保留候选；范围阅读结束不是全部语义正确。

CLI原生新分支统一报告ONTOLOGY_SECOND_READING，start、execute-step和显式／隐式inspect都读取准确冻结计划及本次报告。physicalStarts、newPhysicalStarts及stageTasks从实际报告投影，不从第一层任务数猜测。尚无报告时明确NOT_RECORDED；处置只公开安全定位、状态和原因，不复制私有原答。本次语义状态来自本次运行输出，正式准入仍WITHHELD；原有CLI分支不改名。查询公开键仍由准确producer收据决定。

### 可阅读与可采用分别设门
真实原答、请求和源码认证决定能否阅读；类型化引用闭合决定能否采用。正式scope的blockedRecordRefs只表示缺少原答／请求／源码权限，不能把一条已认证但引用错误的记录连审读都排除。nonAdoptableRecordRefs另存未闭合或依赖无权限的记录及其真实依赖，原gap不删除。它们可以进入有依据的问题阅读，但Reader重新生成projectionIssues，KEEP或额外主张不能绕过采用门。草案Planner原有阻断回执仍保留；正式Runtime用真实认证重建两套名单，不允许调用者手填readable=true。

### 首批单条纠正配方的有限范围
当前目标生成只接受MEMBER_REVIEW明确的ISSUE及其真实独立ACCEPT，并回到原组所选记录中的完整nativeRef和definition核对前像，不能由公开投影反造。首批复用现有scoped-live-v2 CORRECT／CHECK的有限字段：原定义中实际存在的name、meaning、identity、businessUnit、valueType字符串。一个目标只开放被指出的一个字段，其他记录锁定；原字段路径、字段值摘要、原定义摘要、提案／核对原答摘要一并绑定。它生成问题、权限和引用，不生成业务后像。

稳定身份直接使用已有scopedOriginalIdentity(sourceKey, originalTaskRef, category, originalPath, originalDefinition)，不加入新run或新任务名。准备只读原累计三次账本，不预占；耗尽、历史损坏、无法准确定位、字段不在现有有限能力中分别输出未解决目标。原3＋1历史不被删除或重新授权。公式、数量结构、方向及任意复杂对象改写不能挤进字符串纠正协议；不支持的字段明确保留。实际派发、独立核对、采用和新进程重建仍需后续门验证；目标生成通过不等于纠正已完成。

纠正执行继续复用已有每次最多十启动的会话；单条目标三轮纠正及核对天然最多六启动，不为它另开无限批次。所有目标仍扣同一个已授权全局campaign。预派发必须绑定已有全局native记录锚及准确原始收据；遇旧锚冲突报告问题，不用新的前像摘要重开额度。目标决定与起始轮次在派发前不可变保存，独立重开按实际记录启动／终态、共享预算和目标账本验证这份过去的决定，不能用调用后的usedAttempts重算过去的nextRound。组级原答与局部纠正分别认证，公共计数再累计。有限字段投影与目标决定重建的直接测试已通过；正式CLI、新进程和真实Luna贯通仍须验证。

### 纠正的保存／重建接线（正式接线待贯通验证）
运行内先不可变保存组级initialExecution，并从已认证组级结果生成有限targetDecisions：准确nativeRef、源收据、稳定身份、允许字段、前像摘要、起始轮次、目标配方摘要。分项目标通过原Store全局native锚认证；目标内最多三轮、每轮独立核对，所有物理启动仍扣同一授权campaign。每个目标的局部会话最多六启动，沿用现有十次局部门即可，不另开总额度。

最终report分别保存组级执行和各目标紧凑报告，公共计数累计全部实际调用；模型输入不递归附上report或历史全请求。新JVM先恢复真实组级READ/CHECK，再从相同来源和真实问题重新生成目标权限，按已保存起始决定和实际全局锚／目标账本认证过去的轮次，然后认证每个CORRECT/CHECK的原答、实发源码、允许字段和前后值链。当前usedAttempts可以因后续合法历史增加，不能用它重算过去的startingRound；也不能仅相信保存的quota标签。

受保护采用只把独立ACCEPT的准确字段改动应用到目标完整原定义，比较其他字段逐值不变，再更新正式视图。原成员ISSUE审阅保留为历史，不改写成旧答曾经KEEP；字段修正另存当前采用回执。机械端点／依赖仍未闭合时，只能说该字段已修正，不能把整条记录提升为已审。发布仍一次累计完成，Reader从同一原答／权限重建而非信任HTML数据。

执行组织允许已验证的第一层阅读独立推进，第二层受保护纠正接线并行完成；这不关闭第二层工程门，不允许提前用其候选覆盖旧结果，也不把整链声明为完成。第一层授权只冻结本次程序范围N=407，最多6并发；第二层S/C仍以这次新原答为依据单独冻结，不能挪用旧101次或伪造预留。

### 当前纠正接线的验收状态
`VerifiedNativeReviews`只向已认证的组级目标签发纠正权限；起始轮次、准确源收据及配方摘要在派发前保存。Runtime仍调用已有Loop／Refiner，不自行写业务后像。最终报告分开保存initialExecution、correctionDecisions及逐目标紧凑会话，并累计物理启动。重新读取从原组级问题恢复目标，核全局native锚、之前轮次的原始收据、本次CORRECT/CHECK的实际预算及记录账本，再投影明确字段。原始定义不覆盖，currentDefinitions及amendments分别保存完整当前值和接受依据；非目标记录不变。

隔离CLI夹具可启用显式的脚本问题模式，以真实正式调用传输验证ISSUE→CORRECT→独立CHECK→采用；该模式仅存在测试Responder，不进入业务配置或生产Provider，不作为业务正确性证据。

本轮直接测试已证明一个脚本纠正的允许字段能更新视图、原定义与正确兄弟保持，以及过去起始决定不使用当前usedAttempts重算。正式Runtime和Reader接线已写入，尚不能仅据这些直接测试声称正式全链或新的Luna业务修复成功。复杂引用及公式字段仍明确未支持；缺文未实际触发时，不把定向补文门标成已实跑。

原生第二层的nativePreparation另外绑定实际八份提示资源摘要：组级共同／阅读／核对／输出，以及现有scoped-live-v2共同／纠正／核对／输出。重新准备与执行逐值比较该摘要，和完整来源、目标配方、模型及预算一起形成冻结输入；不因为模型或提示配置变了就重置历史额度。首轮可用独立固定正式JAR推进，第二层构建变化不能改变正在运行的首轮类字节。

### 真实首轮准备的内存阻断：只去掉摘要所需的整块编码
本轮真实execute-step在Provider前以8GB堆失败；栈准确落在OntologyUseMaterials构造时，为sourceMap计算摘要而调用CanonicalJsonCodec.encodeCanonical，ByteArrayOutputStream扩容耗尽堆。此次515.98秒、峰值RSS7942901760字节，实际模型启动／预占均0，运行仍为QUEUED。不是模型窗口错误，也没有业务失败原答可重试。

薄修只在既有CanonicalJsonCodec公开同规则的写入流入口，用相同appendCanonical实现保留字段UTF8排序、数值／Unicode规则和数组顺序；OntologyUseMaterials的全局来源图摘要、组织收据摘要、原材料身份摘要改为DigestOutputStream，不构造整份byte[]及ImmutableBytes副本。原树所有权、完整核验和原摘要定义不改，不新增缓存／解析器／存储格式。先以小值逐字节／摘要等价及有界堆子进程证明，再用同一排队运行和同一授权复验。若后续还有其他实测分配点，再定位，不能据此宣称内存问题全部解决或预先许诺GB收益。

当前小夹具正式门已验证：组级四次脚本调用后，真实生产Loop又完成一次脚本CORRECT与一次独立CHECK，经正式五文件发布、独立JVM重建、HTML导出及对象鼠标点击，显示新字段值。原始定义／ISSUE历史仍在。这证明正式接线，不是新的Luna业务判断；夹具没有关系／属性，不能代替这些交互的验收。机械校验未通过的MEMBER_REVIEW不能授予纠正权限，独立ACCEPT也不能绕过；重复坏分项只登记一次未解决目标。

原生CLI成功发布后，查询菜单来自同一Reader的producer能力清单；尚未发布时不宣告可读结果。公开摘要不包含raw或私有材料，artifact仍独立认证来源和正式五文件。

随后实际线程采样确认已越过摘要分配失败点，但OntologyUseTaskPlanner.Index.from仅为获取入口ID调用corpus.entries().keySet()，触发所有正文的防御复制。薄修直接复用已有corpus.entryIds()；不增加缓存、不改Corpus对外所有权，也不移除真正技术统计所需的正文读取。直接计数反例要求Index阶段零正文复制，并以完整manifest规范字节／摘要相等证明任务范围和身份保持。当前在跑的固定JAR不热替换，此修正用于后继正式构建。

技术统计本身仍必须覆盖所有同源入口，不能先缩小页面范围再计算频次。对同一完整入口ID集合，现有Corpus.entry(id)可逐入口取防御副本，提取有限features后释放，而不需要Corpus.entries()一次保留全量正文副本。对该调用补直接反例和旧技术manifest逐值比较；不改变采集、统计分母、筛选阈值和顺序。此为上述实测复制接点的有限消费修正，不建设全局共享对象／流式存储框架。

第二次真实8GB预备运行已越过摘要构造，随后在UseTaskManifest.Task的配方深拷贝失败（881.59秒、峰值RSS8440868864字节、启动／预占0，仍QUEUED）。实际草案集合在逐个创建不可变Task时，一直保留全部旧recipe，导致同时保留新旧两套全图。最小修正保留Task公开构造器和recipe()的防御拷贝，在私有TaskDraft.freeze成功后立刻释放该草案旧recipe；重复freeze拒绝。TaskDraft仅为本次同步规划私有中间值，不对外或跨线程发布；依赖和展开表只留准确任务引用。测试要求旧树释放、外部和返回值突变不影响Task、原manifest规范字节和摘要不变。不能改成公共调用者可任意传入“已验证对象”的免拷贝入口。

### 冻结前置的载荷生命周期（同一冻结身份，不改变来源认证）
真实8GB预备第三次在零启动、QUEUED时主动结束，1063.70秒、峰值RSS8456785920字节。代码显示旧完整frozen经认证后仍随整个方法保留，与新完整manifest/frozen同时常驻；模型配置回调又只为读取kind捕获旧完整对象。此处只对精确的同源前端／授权campaign合同分支调整所有权。

顺序：既有reopenFrozen完成全格式、来源及引用认证后，用既有规范编码流核原完整根摘要等于准确artifactId及sha；仅从该方法独占的内存树释放useManifest，文件不变。准备仍从认证来源完整重建全部配方，最后流式核整个新根摘要与同一原引用相同，拒绝任一源码、范围、配方、预算、资源漂移。不得只比较轻量元数据或接收外部自造的verified标记。旧合同保留原完整规范值比较。回调只捕获已解析kind，不捕获旧frozen。

直接反例覆盖释放前错误引用不修改树、错误重建配方／来源／范围拒绝、精确合同白名单、旧合同路径不变、完整规范身份与原件保持；随后同一QUEUED运行／同一407预算／8GB堆复验。该优化不保证整体峰值降幅，仍需实际计量。

同次CLI的executeStep已独立认证冻结文件，预检私有重载直接消费这一对象，原七参入口仍保留并执行fresh认证。摘要的阶段类别在释放前从已认证任务图提取成有限枚举集合，结束后不再为它保留整个旧树。requireNativeDispatchCampaign只读认证对象，不调用返回完整防御副本的访问器。正式分支仍执行原全部认证；不引入全局缓存或可外部构造的认证票据。

### 模型结束后的正式发布恢复：零新增启动

真实93项LOCAL均完成新Luna调用并保存完整原答，随后发布失败。只读诊断按原冻结摘要认证650655620字节配置，从实际清单计算正式manifest包649926653字节，超过CLI单产物384000000字节。清单含3154个背景配方，派发仍仅407范围中的93项；背景配方物化另列性能缺口，不在恢复中改冻结身份或重新选择任务。

本体CLI单件限额与既有1000000000字节整份发布总额对齐；总额、文件数、来源、策略、摘要、格式及8GB堆保持。新旧Reader使用同一有限资源边界，仍拒绝超出总额的发布。这不是模型上下文扩容。

原execute-step增加显式`--saved-outcomes-only true`，仅接受FAILED、未保存正式output、有scoped第一层输入的LOCAL/CATALOG。复用Executor.withSavedOutcomesOnly，将其CATALOG限制扩到同一scoped LOCAL；每项仍按原指纹、原答和来源认证，缺答或未知STARTED拒绝，不调用Provider、不预占、不补发。普通execute-step不自动恢复。

保留原失败状态与准确请求引用的私有恢复收据，再用Store期望状态转换FAILED到RUNNING；复用原执行器读取已保存回答并执行原发布，保存output后转FINISHED。失败回FAILED，保留私有失败诊断。原模型STARTED/RAW/OUTCOME和预算不改，恢复摘要与原93次真实识别分开，不能把复用说成又一次新阅读。不手工修改state文件，不复制原答到新run。

验证顺序：真实manifest容量零启动诊断；资源、CLI形状、恢复状态的直接反例；既有saved-only测试证明缺答/未知启动不派发；同一run恢复及93次预算守恒；正式checkpoint可读后继续联合阶段。正常来源、策略和格式核验全部保留。

恢复第一次在660.28秒、峰值RSS8544931840字节发生真正的OOM，位置为AtomicCanonicalPublicationEngine的严格JSON解析。384MB资源门已越过，下一问题是发布方法还保留自己解析的完整nativeManifest/carrier，再交给Store解析同一载荷。薄修将该载荷构造移入既有PublicationSupport的包内工厂，返回只有不可变字节的payload；完整树不逃出工厂。仍使用相同严格编码、完整包和Store校验，不删清单、不换ID、不新增解析器。直接对比旧规范字节、artifactId及manifest摘要。

显式saved-only恢复还须在Error退出时尽力保存私有失败并以Store转换到FAILED，不能留下可误读的RUNNING。已经发生的旧进程OOM，须先确认进程确已退出、准确恢复收据存在、所有本run任务均有结束原答且预算无在途，再通过Store管理接口记录故障并关闭；不是手改state文件或自动重发未知模型任务。历史OOM日志、原答和预算均保留。

同一根因也须检查联合目录：scoped catalog在同一载荷中保存nativeManifestV1，当前却走通用整包深拷贝、编码、framing和重开路径。先用既有512份共享中文源码夹具验证96MB堆的编码边界，且以旧编码器独立核小值规范字节/ID；它只是传输内存夹具，不是业务语义验收。重型检查不与实际大Java进程并行。

只有该反例证实后，复用已存在的nativeManifest封包写入及校验机制，精确扩到既有scoped catalog类型/Schema；不扩到任意JSON。保留严格UTF8、重复键、全字节规范匹配及原framed身份。Publisher在生成不可变字节后释放自己独占解析的nativeManifest副本，原UseTaskManifest和调用方值不改。最少接点为PublicationSupport、CatalogPublisher和AtomicCanonicalPublicationEngine，旧格式保留原路。实际新联合发布和独立Reader仍需验证，不能据此提前关闭工程门。

联合准备的实际栈还定位到bindScopedPolicy为读取sourceBasis、scope、policy等小字段，多次调用FrozenConfiguration.document()复制整份650MB树。限于同类前置元数据消费者：先照常reopenFrozen完整认证，再仅对AUTH/SAVED新格式释放方法独占useManifest；来源、scope、摘要和策略字段保留，真实出版物另由Reader完整认证。私有方法直接读取独占document字段，不调用整树防御访问器。外部防御边界不改，旧格式不裁剪，不增加缓存或把metadata标志当来源证明。正在运行的固定JAR不热替换，后继正式构建使用该修正。

正式联合准备还必须沿EntryEvidenceContract接受当前语义索引身份。真实Step05已被Store按所属策略认证，但CheckpointReader.verifyEvidenceBasis仅列旧index-v1/v2，导致随后拒绝。最小修正只在该已认证产物的精确格式清单加入FRONTEND_CONTEXT_INDEX_SCHEMA；原sourceBasis、snapshot、inventory publication及上游引用比较逐值保留。使用直接下游格式反例及真实Step05独立重开验证，不修改旧产物、策略、摘要或请求。

### 后续调用改用正常速度
本轮用户最新指令优先于原fast运行安排：所有后续新阅读、独立核对、局部纠正使用default服务且fastMode=false；历史93份fast回答及其请求、指纹和额度保持，不重跑。联合第一层使用新冻结配置（不传fast选项），旧失败run及旧frozen不改。预算沿原授权，不因速度变化重置。
原生第二层计划增加可选serviceTier，仅接受fast/default；历史缺字段按原fast解释，新计划明确default。准备、再生、执行及独立Reader从同一计划和Provider绑定生成modelConfiguration；模型工厂的fast参数来自该绑定，不能只改日志标签。现有scoped阅读入口仍禁止历史配方精确复用，按实际闭合配置选择现有normal或fast校验。旧live分支不自动改速，旧原答读取保持。
直接验证须覆盖default/false真正传到Provider绑定、fast旧计划守恒、混合tier/flag及未知tier拒绝、新计划解析后重建一致。正常速度的实际耗时须重新采样，不沿用fast速度作保证。重型编译测试等待当前零启动诊断结束后串行运行。

### 多个来源用途只局部处置，不擅自选择
真实407项中两条SOURCE_SELECTION具有两个currentOwnerUseRefs；每条各有一个B直接依赖。Planner允许保留多个真实根用途，现有generic执行测试也允许将该歧义局部处置；scoped装配器soleText却拒绝非单项，scoped执行／发布／Reader仅证明空owner，未接住多owner，可能在首派前退出整批。零启动诊断已证明预检、冻结预算和完整前置上下文通过，不能把LOCAL整体contractComplete=false解释为整体停止理由。

本轮选择有限处置，不扩多owner业务绑定合同：沿用UNRESOLVED_SOURCE_OWNER，仅对该R及真实依赖B保留未完成，其他独立R/C/B继续；不选第一个、不按同页或名称判同，不删除owner/candidate或改变任务数。现有R交叉积虽可生成comparison键，但B仍按candidateKey及唯一owner定位，单改R不能闭合，完整多owner阅读合同留待后续。

共享纯查询放现有OntologyUseRequestAssembler，Executor的现有四参数classifier、Publisher及Reader共同消费。除已认证manifest及task准确对应外，需REFERENCE/SOURCE_SELECTION、单entry、至少两个非空且规范排序唯一owner；每个owner在该R直接依赖中恰好对应一个LOCAL，LOCAL.currentUseRef、entryIds及唯一useRef准确匹配。该证明只允许保守BLOCKED，不是业务组成或同一性证明。空owner原精确gap证明、单owner及其它未知异常的严格拒绝保留；来源／材料／指纹漂移仍不能降为局部业务歧义。

先用旧P08多owner夹具及现有scoped owner-gap保存重开用例建立RED；复用隔离Publisher／Store／Reader验证R和真实B无Provider调用、独立R/C/B继续，缺根、错entry、重复／空白owner及伪造独立阻断被拒绝。三份冻结Schema class及所有提示资源与原正式JAR逐字节比较。真实正常速度请求另冻结；历史93份原答及原失败不改。此修正不声称本轮两条多owner关系已经识别成功。

现有scoped owner-gap旧集成夹具在修改前即因TECHNICAL_DISCOVERY_SCOPE_UNRECORDED失败，属于已登记旧覆盖夹具冲突；不能伪造发现覆盖让它变绿，本轮不修改该夹具。新增小型直接反例同时检查共享证明、Executor准确分类及Publisher/Reader允许理由，并保留来源漂移拒绝。正式安装及新进程重开仍由本次真实全链验收，不以这些纯查询测试冒充已发布通过。

未知请求装配异常仍严格外抛，不能为了继续而统统降级为缺证。为避免再次只剩公共CONFIGURATION_INVALID而重复大数据预检，在既有私有结果Store的独立ontology-input-preparation命名空间保存taskRef、kind和私有异常栈；不创建模型STARTED/RAW，不预占额度，不进入模型输入或公开HTML。记录失败只作为原异常的suppressed，不替换原异常或改变采用条件；仅在scoped来源关系及混合首批装配的未知IllegalArgumentException路径使用。该薄诊断不建立通用故障分类／重试框架，也不自动重发失败任务。

<a id="concentrated-real-e2e-acceptance"></a>

## 真实本体全链集中验收：后继设计，实施中

### 目标与不扩大范围的取舍

让系统一次集中完成新首层阅读、正式语义交接、二层READ／独立CHECK、必要补文／有界纠正、分项采用、发布、新JVM及HTML检查，并主动交付按根因分组的问题。用户不负责逐条点图找错。

选择复用冻结源码及已认证技术材料，重跑**正式本体识别全链**。不重新执行Maven客户构建、JDT、前端采集或SQL分析，不把它称为“重新采集整个系统”。选择真实新阅读而非saved-only／旧答回放；后者仅用于历史恢复，不能满足本门。

原运行的运维处理按[历史接受和正常观察设计](continuation-preparation-and-recovery.md#historical-execution-evidence)先行。收口不等于修复语义或批准新调用；新的全链有独立、明确的新授权。设计阶段0模型和0状态写入的历史保持；本次IMPLEMENT已批准两文件接线、准确历史收口及800次真实批次，尚未通过的门不算完成。复用当前有限采用能力，不借本轮开放自动全局SAME、任意公式结构替换或完整生命周期证明；发现这类问题集中写设计／Backlog，不能靠一次E2E宣称能力已实现。

### 范围、输入与逐阶段输出

程序继续从已登记页面、真实入口归属、同源材料和显式追加入口生成范围；不手填任务数、不截前407项、不展开3154背景任务作为阅读作业。当前同源样本为407项（LOCAL93／REFERENCE203／COMPUTATION31／BUSINESS_BINDING80），仅是回归值。数量或成员变化必须给出原因和旧→新职责表。

| 阶段 | 输入 | 实际处理及输出 | 下游及继续门 |
| --- | --- | --- | --- |
| 范围及容量预检 | 现有正式技术publication、Frozen Reader、当前共享材料与精简请求规则 | 程序生成成员及依赖；记录新配置／请求身份、正文／前置／组织／提示／Schema／可见UTF8与UTF16大小 | 先验证共享存储和实际出站；旧43容量结果保留，新表示另准备。无法证明完整材料不调用 |
| 首层局部阅读 | 新任务的真实原文和用途 | 新Luna回答、请求／Schema／raw／终态；正式LOCAL发布 | 同批核心成员优先核对；沿现有“先LOCAL，再联合”的两阶段，不为先发核心99新增部分发布／重读 |
| 首层联合及计算 | 新LOCAL、新任务真实依赖、必要源码 | 新REFERENCE／COMPUTATION／BUSINESS_BINDING或准确阻断；正式联合目录 | C独立性、空B保护和NO_LINK边界保持；未调用不得算正确答案 |
| 原生语义交接及二层规划 | 本批两个正式checkpoint、源码及真实raw；既有Reader | VerifiedNativeHandoff和VerifiedTaskGraph；ScopePlanner按真实用途／根及依赖生成S个组和覆盖 | 不从旧HTML、开发者JSON或源代码全树反造语义；第二层只取新首层定义和必要出处 |
| 新二层READ／CHECK | 完整组内定义、准确来源、当前实际提案 | 每组新Luna READ及另一次真实CHECK、逐分项问题和接受／隔离 | 程序引用／权限规则与独立核对共同采用；不把模型自称正确或引文存在当语义正确 |
| 定向补文和局部纠正 | CHECK定位的真实问题、允许同源菜单、当前前像及稳定历史 | 程序补正文；Luna只纠正允许字段，另一次CHECK；最多三轮、正确兄弟保持 | 未触发不造错误；历史耗尽不重置；缺证不推成NO_LINK／永不组成 |
| 正式采用及发布 | 本次真实收据、独立核对、准确接受及依赖 | 既有采用器分项采用、候选保留，原五文件一次累计发布 | 不把模拟收据或实验原答转换为本批真实收据；WITHHELD不自动升级 |
| 独立重开与图 | 新五文件、新请求／raw／CHECK和来源 | 新JVM重新认证并导出既定v6模板HTML；图／JSON／详情比较 | 不能返回旧HTML冒充新导出；公开图不泄漏私有路径／原答 |

旧答及旧已接受成果只作逻辑对照和保留基线，不计本批新回答。旧业务后像不预填给新阅读作为必须照抄的答案；本批已有有效决定明确标为本批决定。旧决定只有准确映射及原接受证明成立才可另行继承，不能按名称匹配；本计划不另建通用映射迁移器。

### 集中发现问题，而非让用户逐条发现

复用现有Validator、ScopePlanner、Loop、采用器、Reader和展示数据，不新建第二套语义裁判或问题管理系统。验收输出是有限报告，不直接生成业务事实。

1. **程序确定性检查。** 这里只核结构、准确归属和一致性，不能机械证明中文业务含义或条件蕴含；这些交真实CHECK及源码审阅。对每条关系核准确端点及定义、方向绑定、连接字段可用性、对象／明细归属、规则／量／指标／维度归属及typed引用闭合；查询、保存、删除、撤销及调出／调入条件不串用。合法多关联、多入口和同端点不同角色保持，不能按名称或边数量消重。
2. **真实独立语义核对。** CHECK看到同一业务范围、必要原文及本次真实提案，逐项判断关系含义、条件、动作、结果、口径及边界。它也是模型判断，不能据此承诺找出所有错误；争议回到原文与规则，不能只让生成模型给自己评分。
3. **正式出口一致性。** 所有关系记录对应正式图边／详情地址，按图类型／方向核箭头；对象点开属性与明细，关系点开字段、约束、条件、动作和结果。隐藏的明细不导致商品／仓库／来源行联系丢失。程序全量比较数据映射，浏览器实际鼠标检查代表样本及所有差异位置；不能用键盘通过冒充鼠标通过。
4. **按共同根因汇总。** 区分确认的程序／材料错误、模型局部错误、真实缺证、尚未验收和仅历史引文问题。每组列受影响记录、真实请求／原答／原文、可接受差异和最小修复；不为每条错误另加一个特例提示词。

确定性问题先复现反例、写所属详细设计、推导准备→发送→采用→发布→重开→图的影响，再列定向修改；获准范围内实施。新生产文件、合同变化或不确定业务取舍集中交用户讨论，不能在验收中扩为几十文件重构。局部模型问题进入已授权纠正；共享来源、机制或授权失败只停止受影响派发，其余独立结果继续保存。

### 物理调用预算：已批准总额与动态分段

本次IMPLEMENT已批准新批次800次、最多6并发及准确历史收口。旧段上限407、已用284、在途0、余额123保持；新段不得将旧余额重复计入。新授权仍须经既有Store精确认证，不能凭文档自行预占。

复用`bindAuthorizedReadingCampaign`的不可变后继授权：同一journal根，准确父段／快照及来源范围；旧limits、starts、observed、finished不改。获准后仅追加既有封段／授权收据；旧余额123仍显示，但被封段后不可再派发，也不与新段重复相加。新批次首层、二层、纠正、核对和失败启动共用同一总额；新run不能刷新总额或旧稳定目标三次／3＋1。

定义N为首层实际生成逻辑任务上限，S为新正式语义产生的可读主审组，C为预算表中本批允许的**纠正轮数**（不是目标数，最终按准确历史和段内限额冻结），F为失败后再次启动槽位：

`所需物理槽位上界 = N + 2×S + 2×C + F`

一次CORRECT及其CHECK最多两槽；只补文0调用，补文后的再读／再核对计入相应槽。失败已消耗一次，F不是退还；未知STARTED禁止用F重发。

**2026-11-09已批准总上限800、最多6并发，F初始0。** 进入二层先保证全部实际S组的2S个READ／CHECK槽；若2S超过余额则集中讨论。否则纠正预留为min(48,余额−2S)向下偶数，预留不足48不阻断基本配对。 模型沿当前仓库新调用配置Luna／low／fast，历史正常／fast身份均不改。开发、诊断及额外审阅模型不在本提案授权中。800是止损上限，不是预计必花800次，也不是保证完成的费用。24轮是预留测算，不是程序里新写的固定常数；二层段冻结为`2S＋实际偶数纠正预留`总槽位，纠正仍受该段总额及每目标原三次约束。实际组级少用槽、需要改变角色分配时记录准确差异，不扩大总额或借此重置目标历史。

| 数字及来源 | 预算含义 |
| --- | --- |
| 当前N=407 | 首层按依赖实际派发，合法NO_LINK后空B等可为0调用；不为凑数强发 |
| 旧正式结果的准备回执曾生成S=155 | [保存的准备绑定](../../../.workspace/frozen-source-real-e2e-implementation-20261107/native-runtime-real-scope-binding.json)，源分母395；是旧目录的准备结果，不是本次新模型结果。仅作量级参考：407＋310＋48＝765 |
| 当前407依赖的结构上界S≤402 | 只读按现有Planner根归组规则、假设每项都有候选所得；不是实际新审阅组，更不是语义接受。此极端下基本槽1211，加48纠正为1259，不可隐瞒 |
| 推荐上限800的继续门 | 若首层用满407且保留48纠正槽，可容纳172个READ／CHECK组；实际少用首层槽时按真实余额再算 |

[结构上界及输入摘要](../../../.workspace/historical-execution-and-real-e2e-design-20261109/scope-budget-upper-bound.json)。规划依据只有小型任务元数据，不恢复背景正文，不给模型增加导航调用。正式S由真实首层、Reader及原Planner生成；不能把本次只读估算当生产结果。

若实际`2S`超过当时原批准余额，在第二层派发前给**一次集中预算差额表**，列S、成员、已花及所缺槽，再确认缩小本轮验收范围或追加总额。不能截取组、按共表／同名强合并、自动扩为上千调用，或在余额不够时仍承诺全范围完成。也可在批准时选择“首层407，二层暂0，待S后定额”的更保守分段方式；不同时启动两种方案。

### 原生技术入口的发布格式分派保护

原生材料配置通过已认证的技术产物生成规范配置；两者必须选择同一发布格式。显式声明前端依赖且输出策略准确为已有共享正文／共享材料策略时，原生配置在执行前预检中也选择该语义格式。判定依据为配置种类、已封闭声明及准确策略引用，不能仅凭文件名或任何调用者标记。旧原生入口未声明该组合时仍按原合同；第二层已审策略不因此改派。

本轮实际LOCAL执行在Provider前被拒绝：准备后的共享材料格式正确，但Runtime对未规范化原生配置执行发布策略预检时仍请求旧格式。没有EXECUTION_ENTERED、模型预占或STARTED。最小修复限定原Runtime的配置格式判定；不修改已冻结配置、策略、Schema或摘要。先用现有配置加载反例证明原生与规范化配置的三个发布Schema一致，兼验旧原生／旧策略不变；再以现有正式CLI小夹具验证执行与新JVM读取。只有重准备逐字一致时才继续当前QUEUED运行，不能重写冻结身份放行。

### 真实验证顺序、性能与继续门

先零模型证明正式新配置采用当前共享存储与精简出站。对已发生的284份旧输入只读可逆投影测量，最大可见986,033B；未准备123项没有实测，新LOCAL回答变化也会改变R／B体积。因此不拿这个最大值给全部新请求作保证，更不能恢复旧1.48—3.64MB的43份请求盲发。每条达到原配置／Provider门时按真实计量阻断，不自动裁剪、扩窗口或改旧摘要。

同批跟踪一个程序选定真实用途的新回答和正式保存，已有首层两阶段发布条件保持。二层复用当前`executeNativeReviewBatch`先READ批、再CHECK批的调度；本计划不假称它支持首对CHECK前只派一组，也不新增波次调度或部分发布。至少一组的新READ／CHECK／采用须逐项给出实际证明；其他组按同一冻结计划处理，不重复阅读。原核心五入口／两包对在成员和语义对照中优先核，不能为它另派一轮相同任务。

若真实小输入再次迅速max_output_tokens，保留准确请求、Schema及终态，不认定为业务难或源码太大。相同合同重复出现机制性拒绝时暂停该受影响kind／阶段并集中设计诊断；其他独立任务不抹掉。没有自动失败重启槽；不能无限重跑或换模型遮盖。

真实数据正常安排八个正式Java进程：历史收口；LOCAL准备／执行；联合准备／执行；二层准备／执行；独立Reader／HTML导出。轻量状态查询、离线测试与失败诊断分列，不冒称总共仅三次。原三次真实进程额度已用完；本次已另批上述八个正常操作。失败诊断单独计数，不能重置模型或稳定目标额度。第二层沿现有批次读取并观察保存结果，不为每组另起大JVM；若后续另要求“先一对通过再扩批”，需要单独设计调度变化，不隐含在本薄计划中。

记录各阶段JDK／正式产物、墙钟、峰值RSS、读取／展开数及模型排队／执行时间。预算快照、inspect与HTML查询不得重新准备全库。第二层只读新第一版本体和必要出处，不恢复全量旧历史；不以增加堆替代重复加载定位。其他祖先链性能及共享存储能力不借本次通过扩大宣称。

### 保护、比较和完成标准

旧原件只读。允许差异仅批准的准确旧run生命周期转换、新运维回执、新授权关联和新运行输出；旧state前后像另存，不改golden来消除差异。旧limits／事件、raw／失败、四修复／三对／七事实及旧HTML保持。旧目录继续有效，新结果独立保存，未经保护验收不替换用户基线。

新旧答案按逻辑一致、有据改进、确认回退、未解决比较，不比逐字、编号或记录数。四修复／三对／七事实在新结果中必须有新的原答／CHECK／源码见证或准确对应；不能把旧答案拷进去算新识别。缺失和确认回退阻止新结果作为合格替代，不删除旧正确结果；工程发布可以WITHHELD保存诊断图，不冒称业务验收通过。

完成门必须同时有真实Luna新首层与二层请求／raw、独立CHECK、至少一个合法分项采用、正式发布、新JVM重核和实际HTML点击。真实错误触发时须记录真实CORRECT／CHECK；没有错误或缺文触发则如实标未触发，不人为制造错误。程序、有限语义、保护基线、图可用性和仍未审范围分别报告，不能由一次模型核对推成“所有连接错误已发现”。


输出内容与交互继续对照[v6目录与归属参考版](/Users/yexiaoguang/Documents/ErpMock/linguan-prototype-v2/backend-agents/sources/source-code/.workspace/ontology-zero-model-catalog-remediation-experiment-20261028/业务本体全景-v6目录与归属核对版.html)及[当前受保护正式HTML](../../../.workspace/model-evidence-memory-production-20261108/measurements/normal27-history-reader-independent/business-ontology.html)；它们是对照，不是新阅读输入或新导出结果。

### 本次真实运行观察的设计反馈

[当前问题及实际证据](../../reviews/historical-real-e2e-observed-issues-20261109.md)区分原生格式预检已修复、CLI摘要缺项、首层引文协议、Provider枚举兼容风险及请求准备编码成本。除已获准Runtime修复外，其余仍是审计／设计候选，不因实跑发现就扩大生产修改。完整程序权限和Provider语法不能混为一个对象；任何紧凑Schema方案必须证明准确候选成员仍被终检，并保留旧冻结、原答及新指纹。当前零token错误未授权重试，第二层及最终真实验收继续。

## 真实二层样本的当前发现（已取证，未扩大生产修改）

来源为本批`analysis-run:8b3329498730c100fb962070a23ac68d5f29856a394cb438039c687ab12d6f03`真实请求与原答。首37份终态中，30份无结构化回答均存在空引用枚举，7份结构合法回答均无空枚举。后继78份终态快照为32份无答／46份结构合法，相关性仍保持；它不是已证明的后台因果。无答原文为max_output_tokens、tokens0，不能称为数量算错、主体泛化或已证上下文溢出。F0保持，不重发失败初读。

代码核清：`OntologyRefinementMaterial.prepareNativeReview`在空对象、关系、操作菜单下仍生成对应finiteEnum及全部五类statement替代项。纯计算审阅没有对象菜单本身合法，不能强造对象、跳过这种scope或塞占位ID。后继通用候选是按实际许可生成有用分支，空nullable引用仅允许null、空引用数组仅允许空数组，移走无消费者的定义；完整程序成员／权限验证保持。必须先证明允许回答集合未扩大、旧冻结及实际保存Schema仍按原规则核验，再作真实有限验证。该类在本轮五类批准范围之外，当前只记录设计方向，尚未修改；不能默认用新Schema重算旧请求或为失败组重置额度。

首个结构合法READ实发828,284B输入＋72,627B Schema，完整可见903,444B；逐字段重编码与原字节长度相同。39条语义对应sourceUnits644项／560,770B、codeUnits644项／168,875B、records72,297B、questions19,852B、allowedChanges5,882B。源码文本283,736B，精确去重后263,924B，只有19,812B文本重复；不能把整个来源包称为重复或无用。sourceRef、unitRef、bodySha与physical定位有单独登记开销，可在未来独立投影设计中核用途，但本轮不动冻结输入、不删出处、不猜可删业务代码。这不是token数、峰值RSS或全165组的最大值。

正式验收还要核：RELATION_FACT本身只表达两端、类型、范围及说明；字段、条件、动作等须通过RELATION_FACET准确挂到已有关系。不能从自由文字或同端点猜出完整关系卡。检查本批实际采用时的连接与归属，不以READ出现某种statement就当成完整业务修复，未触发的形状仅列能力边界。

直接取证文件保存在`.workspace/historical-execution-and-real-e2e-production-20261109/`：`real-native-first-sample-schema-audit.json`、`real-native-first-valid-input-field-bytes.json`和`real-native-first-valid-source-unit-duplication.json`。只读进度入口`native-live-status.py`不启动模型或修改运行状态。

### 本次预检与预算生命周期的实际边界

五个READ在Provider本地prompt长度门拒绝，准确原件与规范身份证明未创建模型进程，但预算保留五个未finished槽，导致后继临时并发拒绝。它们与真正未知STARTED不可混同；本次不改账本或重发。完整证据、最薄终态设计及权限范围见[真实问题表](../../reviews/historical-real-e2e-observed-issues-20261109.md#native预检失败遗留并发槽真实共同根因)。当前基线完整保留，不在运行中修改Refiner／Material或冻结请求。初轮核对后仍由现有Runtime→采用器生成精确纠正目标，不从null组身份推断纠正不存在。

### 正式部分发布不冒充全链成功

本批实际二层已按现有合同发布五文件，但CLI返回2、生命周期FAILED，execution=false、PARTIAL_SUPPORTED、WITHHELD；新目录仍可准确查询。既有artifact入口应独立认证这一准确部分checkpoint并允许诊断HTML，不能将私有脚本的FINISHED断言当成生产读取合同，也不能为导出把FAILED改成功。导出合法性仍由原Reader的来源、raw／CHECK、发布引用及五文件认证决定。零纠正目标及8个未决继续保留，部分HTML不作为v6合格替代。

### H5受保护的部分目录读取：来源不变的公共Agent门（已批准实施）

真实二层返回FAILED并不等于无产物：本批已正式安装完整五文件，checkpoint属于当前run，准入WITHHELD，实际输出声明PARTIAL_SUPPORTED与execution=false。首次独立artifact导出2.530秒退出，未进入大数据Reader；安全日志只有CONFIGURATION_INVALID，不能称为再次OOM。代码确定存在阻断：`LocalRepositoryAnalysisAgent.businessArtifact`的FAILED门只允许部分Activity，拒绝所有本体查询；其后的本体种类／checkpoint自属检查和完整Reader都无法到达。CLI宣告可读的六键与这一公共门不一致。

**最少接点及输入输出：**仅拟追加`runtime/LocalRepositoryAnalysisAgent.java`。保留FINISHED／FAILED两个稳定可读状态、现有Activity例外和其他产物门。在FAILED分支允许带真实当前run目录checkpoint的有限本体目录查询继续进入既有本体种类、自属及Reader认证；缺output、缺checkpoint、错run、未知kind和其他业务键仍拒绝。不用HTML读取改变执行状态，不给缺答补NO_LINK，不开Provider或预算权限。允许的只是读取部分结果，不是新正式准入。

**端到端推导：**CLI原参数→准确run/output→公共Agent有限生命周期门→原kind及checkpoint所属run检查→Runtime按冻结拥有者选择Reader→Reader完整重建首层交接、真实READ/CHECK、逐项采用及五文件比较→原Renderer导出。Reader自身仍要求准确producer、SUCCEEDED_WITH_GAPS、WITHHELD差距、来源／策略／raw／CHECK／预算与当前冻结绑定；不能凭保存标签、普通路径或单个checksum返回结果。公开接口、Schema、五文件、原答、摘要及所有写入保持。

**直接反例与验证：**先在现有Agent测试增加真实部分output＋FAILED、准确本体目录键能到达认证Reader的RED；再最小修正。缺output、错run checkpoint、未知kind、非目录业务键仍拒绝；Reader来源漂移及错误收据仍拒绝，旧FAILED Activity和FINISHED本体保持。隔离脚本Provider负责零业务纵切，任何实际Provider启动即失败。不得删除旧拒绝断言来接受无checkpoint。

**正式复验：**本轮8号独立导出进程已失败并保留日志，修复通过后仅追加一个新JVM导出准确同一部分checkpoint；JDK17、4GiB，不加堆、不新发布、不改FAILED/WITHHELD、新增模型和账本写入0。记录真实Reader到达、来源、原件和预算守恒、HTML字节及实际鼠标检查。没有通过就报告，不用旧图、私有绕过Reader或手拼HTML充数。

**预计1—2有效小时，另计这一次真实Reader耗时。** 用户已明确批准仅追加该第六类和一次零调用独立导出。本门仅开放ONTOLOGY_SCOPED_CATALOG的六个已宣告只读键；更早非分区目录、单独阅读、源菜单、纠正草稿及其他业务键保留原失败状态限制。当前进入直接反例门，未据批准声称已通过。Material空菜单、预检并发槽、八个纠正目标和更广业务语义问题继续分别记入集中问题，不借本门扩大修改或重发模型。

确定性必要修复的执行规则：已批准计划中，先将实物／反例、最小设计及端到端验收补入文档，再直接修复；不再逐文件重复询问。无法确定的业务归属或设计取舍再集中讨论，原模型预算、失败重发及来源保护边界不变。

H5接线当前实测：公共Agent合法部分目录及Reader拒绝传播两项直接RED后，最小六键分支及错owner／缺output／运行中／单独阅读／私有菜单／旧Activity等共14项直接检查通过。新正式Jar只改变Agent及其编译器枚举辅助class；旧所有者、资源与五文件未改。此结果仅证明公共门，真实独立Reader与鼠标回执仍待完成，不能把SPI返回的中性夹具当来源审定。
