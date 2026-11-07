# 本体两层轻量迁移：实施与验证计划

> **状态：本计划限定395范围的正式接线、原答迁移、发布重开和有限业务图交付已完成；不等于395项语义全通过。** 实物见[两层交付](../modules/evidence-ontology/two-layer-formal-delivery-20261023.md)。当前字段／能力边界由模块详细设计拥有；本页后续保留原任务与当时检查，不作为再次展开任务或读取395项的指令。

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans，逐任务实施。每项先复现直接反例，再最小实现、直接验证、同步文档。本文已获执行授权；当前程序接线和直接检查见下方执行状态，最终交付另以正式运行及交付实物为准。

**Goal:** 复用页面筛选后的395任务、现有证据与原答，让生产取得首版可读候选，再以正式第二层完成业务整理、具名纠错及可读图，并通过同一正式链路复测。

**Architecture:** 保留现有第一层L/R/C/B及旧合同；从真实checkpoint、结果和来源构成版本化可读交接。第二层复用现有Provider、任务池、审阅overlay、发布和Reader，只增加有限业务阅读、具名前像决定及展示投影。v6作为可订正的输出参照，客户ID及历史审定答案不写入框架。

**Tech Stack:** 现有Java 17、Jackson、JSON Schema校验、冻结源码Reader、ModelJob执行与canonical store；图及离线HTML复用现有Renderer与已验证的本地SVG展示机制，不引入新运行框架。

**Spec:** [两大层设计](../modules/evidence-ontology/layered-architecture.md)，并以其链接的正式输入／响应合同、实验实物和当前25项Backlog为依据。

## 当前执行状态（2026-10-23）

| 任务 | 当前状态 | 可核证据与边界 |
|---|---|---|
| T00—T03 | 已实现并完成直接验证 | 准确395清单、双来源交接、连续块、逐记录隔离；保留390候选及全部旧终态 |
| T04—T07 | 已实现并完成直接验证 | BUILD/PATCH、明确同异及具名决定、业务投影、v3五文件、私有v9和正式CLI；不替代旧四kind全面多槽整改 |
| T08 | 已完成相关零业务调用贯通 | 当前源码56/56相关测试通过，真实请求5次独立进程重建稳定且历史输入字节精确还原；包括两次CLI运行的精确原答复用、canonical重开、正常速度和类别引用检查。更早相关84项组合的唯一夹具断言已独立纠正验证 |
| T09 | 本次范围执行完成 | 正式V5 FINISHED；390历史候选沿用、395逐项有处置。一个真实缺口累计2次物理启动取得1份完整正常速度原答，最终回放精确复用、零新启动；原5个旧B仍无完整旧合同回答 |
| T10 | 本次交付完成，语义及展示余项保留 | 正式四类artifact新进程导出、单文件HTML、138项验收范围、395处置、v6差异与Backlog均已保存；106范围／10类按钮实际核对，6历史空焦点及3条v6结算展示边仍明确保留 |

原任务下的检查项是验收要求，不能从`FINISHED`或候选总数推定逐项语义通过。当前正式准入不因程序测试自动增加。源材料常驻、重复读取等全局整改按用户要求留在Backlog。

本次最终实物、准确运行ID与未关闭边界见[正式迁移交付](../modules/evidence-ontology/two-layer-formal-delivery-20261023.md)。T00—T10的有限实施与处置已经执行完成；没有声称全仓业务语义、旧四kind多槽或全局内存整改完成。下文保留设计验收要求及原规划工时，实际是否通过按交付映射逐项判断。

## Global Constraints

- 公共Agent五方法、八步骤、默认Activity／Process路径保持；不重跑JDT、前端／SQL分析、客户构建或数据库。
- 只消费同冻结源、真实已保存结果；完整源码按当前用途闭包读取，不为减量删业务条件、算法或真实前答。
- 原395选区、原390候选、原失败、复合R的part原答及旧v6均保留；新派生结果另存版本。
- 只运行新增或直接覆盖修改的测试，重型验证串行；不运行全仓套件，不自动提交或推送Git。
- 沿用已登录ChatGPT Provider、当前模型配置及最多6并发；不改用API key或强模型，不创建第二套调度／恢复／源码分析器。
- 全部新增开发、测试、调试、审阅、业务阅读及PATCH调用使用正常速度：service_tier=default，关闭fast_mode。沿用既定模型和推理档位；历史fast记录不改写，配置改变不冒称精确调用复用。
- 第一层旧合同不能通过删除字段或改原答冒充新合同通过。未知在途STARTED不重发，失败保留真实错误。
- 真实源／摘要／选区／认证故障停止受影响派发；局部语义错误不阻断独立结果，修正最多3次且受整批物理预算约束。

## Review Focus

1. 只读Step07目录会漏L定义、又被旧有效目录删掉可读候选：T01必须穿过实际checkpoint/results验证。
2. 两个CURRENT、空关联、NO_LINK、BLOCKED和解析失败并非同一状态：T03／T06不得从reason或程序门槛补造关系。
3. 相同原句有多个用途别名、两个真实位置或跨裁剪接缝：T02分别处理物理定位和用途支持，不能取首个命中。
4. SAME传递链与DIFFERENT冲突、同商品多行和双仓：T05／T07保留差异及行粒度，不能按名字或共表压平。
5. 新实体／量／解释卡在保存后丢失，或全局预算被part／复核重置：T04／T08／T09用真实消费者和新进程证明。

## 一、范围与计数：冻结395，不退回几千任务

| 分母 | 本计划准确含义 |
|---|---|
| **395** | 页面筛选后31个后端入口的第一层逻辑任务：93L＋205R＋31C＋66B |
| **390** | 已有候选：93L＋205R＋31C＋61B；其中48个R是实际part组合，没有单份whole raw |
| **5** | 无B候选的原终态，不统一当模型失败，也不为了凑齐答案强制变YES |
| 原五入口／两指定包对的**99** | 第一层任务子集34L＋30R＋2C＋33B；是395内子集，不额外加99 |
| 实验的另一个**99** | 后续业务阅读范围，不是第一层99任务；用于第二层范围参考，不预排99次新读 |
| v6的**63页** | 1全景＋6场景＋56主题，是展示导航，不是63次识别 |
| **2314** | 背景任务索引，仅查找，不是本计划派发范围；11824记录也不是阅读任务数 |

范围原件：`.workspace/ontology-use-implementation-20261018/all-evidence-v2-20261020/execution-scope-selected395.json`，文件SHA256为`119fce711a5a516354468c763b3ebe02fa7ec4beba07a5d3842a1c19f5ff94ab`；准确taskRef数组摘要为`25ffdc239f55175572b27c91ca505861e9aa2d9ba8ef3647eed5fc949b40eddc`。

必须从此allowlist读取descriptor。`report/tasks/`实际含2314份JSON，不能glob整个目录派发。新任务地址若随版本变化，保存旧395逻辑职责→新地址的准确映射，禁止通过重新展开全339入口恢复成2314。

首批99以`.workspace/ontology-use-implementation-20261018/schema-trigger-diagnosis-20261019/semantic-continuation-v1/catalog-frozen-scope-audit-v4.json`为准确成员依据，SHA256为`caea829b7a96a980cf13a084686a91caa9df40b337014590be786296ee8f63ae`；99均属395且依赖闭合。首批97候选＋2无B；其余296为293候选＋3无B。不使用补SQL前旧finite-scope-manifest的同名99。

### 已批准的精简验证修订（优先于下文旧工时合计）

T00—T07及T10的实现内容保持，T08／T09按以下顺序执行。实现工时与验证窗口分别统计，不再将旧36—59h说成验证时间。

| 阶段 | 输入／输出和继续条件 | 预计时间 |
|---|---|---:|
| T08离线检查 | 原证据、原答和直接修改测试→首批请求／合同／局部隔离／保存正确；零业务模型 | 1—2h |
| T09正式首批 | 真CLI／Provider／发布／新进程重开→先核心再原99，已有可用答复用，核心不重复 | 2—4h，排队另计 |
| T09其余296 | 首批成立后逐项复用／修正／补文／保留无关系→全395有可核处置 | 离线和实际新增调用分别实测 |
| T10交付 | 正式目录／图／原答→单文件HTML、v6差异、395处置及backlog | 沿用T10工时 |

3—6h仅为有限验证窗口，不含生产迁移，不保证395全语义在此窗口完成。新调用仅针对实际受影响或缺答案的业务闭包；合同／速度变化不能触发390全重读。没有具名疑点不机械追加adequacy／review；无关系不为凑数变YES。首批完成前不启动其余296的新增业务阅读。

## 二、轻量边界：这次修什么，哪些不先重做

### 第一层本次必修

1. 完整交接L/R/C/B真实结果、源码位置及阻断状态，不能只交紧凑catalog或正式已接受图。
2. 阅读块与原文边界一致；对新读取合同使用必要短QUOTE，由程序做精确定位、物理出处去重及诊断。
3. 提供逐记录可读视图：局部错引、多个CURRENT或其它记录出错，不抹掉已保存独立定义和联系；可读不等于已通过旧合同或已准入。
4. 固定页面筛选范围、结果复用和物理调用账；避免再次为每任务物化／核验整个背景图。

### 第一层本次不先重构

不把旧R/B全部改成多association、多binding新合同，不同时改四kind所有Schema和消费者。旧R/B因uniqueCurrent等限制未生成的结果仍真实记录为BLOCKED／未读，**由第二层的新读取合同接收具体多主体、用途和证据后识别**，不将BLOCKED翻成NO_LINK或成功。

完整旧R/B多槽迁移仍属原15等Backlog，不因本计划闭环而关闭。全局正文存储／延迟加载重构也保留；本计划仅修本选区直接触发的重复准备和编码。此边界是避免先投入旧方案数十小时跨合同重构，不是宣称旧限制消失。

### 第二层本次迁入生产

统一记录身份和来源；有据同异／条件变体；业务职责重建；逐关系明确端点和字段；具名前像修订及兄弟保全；有限量／公式归属检查；语义、引文、历史问题分层；单一有效目录驱动对象、明细、关系详情和图。

这些是通用机制。`o146/a139/p418`等ID、当前父子清单、31条具体补关系、8个具体动作是带来源的样本决定和回归资料，不是生产常量。已有有据决定可以回放验证，不注入新模型提示充当答案。

## 三、接点与新增文件

以下路径相对`src/main/java/org/sourceanalysis/app/`。优先扩现有类，不为四个职责层各建一套运行框架。

| 位置 | 本次职责 |
|---|---|
| `runtime/OntologyArtifactReader.java`及`analysis/knowledge/OntologyCheckpointReader.java` | 严格重开正式两阶段首版及来源；私有实验由明确版本的只读适配进入新交接，不塞入旧reader |
| `analysis/interpretation/ontology/OntologyUsePrerequisites.java`、`OntologySourceSupport.java`、`OntologyUseMaterials.java`、`OntologyReadingProjector.java` | 完整记录目录、连续块、同源补文与小范围读取；旧Wire不变 |
| 新`analysis/knowledge/OntologyRefinementInput.java` | 不可变交接、范围、任务及预算的小型嵌套record；准确旧记录键、原验证、来源和前置 |
| 新`analysis/knowledge/OntologyRefinementMaterial.java` | 围绕一个业务问题准备有关候选、必要原答、连续原文及Schema／提示；输出冻结请求 |
| 新`analysis/knowledge/OntologyBusinessRefiner.java` | 薄执行接点，复用现有BoundedModelJobExecutor／Provider／私有原答存储；不造新任务池 |
| 新`analysis/knowledge/OntologyRefinementOverlay.java` | 校验决定来源、前像和typed依赖，生成一个有效业务目录；不在Java里推断中文业务 |
| 新`analysis/knowledge/OntologyReadingProjection.java` | 纯展示角色、明细归属、分面、双方向和只读参照闭包；不改业务定义 |
| 现有`OntologyUseCatalogConsumer`、`OntologyCatalogConsolidator`、`OntologyCatalogPublisher/Codec/Renderer`、RuntimeCodec及canonical policy | 新旧分派、决定落地、保存重开及同结构图文 |
| 现有`adapter/cli/OntologyConfiguredRuntime.java`、`SourceAnalysisCli.java`及`runtime/PersistedOntologyRunExecutor.java`／`OntologyRuntimeCodec.java` | 接通实际refinement入口和v9私有分派；不增加公共Agent方法或第九步骤 |

新提示置于本体资源下独立`refinement-v1/`：共同业务方法、统一／重建任务、具名PATCH、输出合同。一次只发共同段＋当前任务＋输出段，不重放全部历史实验提示。

### 有限新接口与版本

`OntologyRefinementInput`必须携带base checkpoint/catalog引用和摘要、395范围摘要、sourceBasis、完整原答地址、准确记录键、旧验证及未读范围。它是派生值，不给第一层另加一个公共artifact。来源必须区分`CANONICAL_PUBLICATION`与`PRIVATE_EXPERIMENT_V2`：273正式候选从严格旧Reader读取；390实验候选按其实际版本和保存索引只读导入，不能说正式checkpoint已包含390份，也不能让旧Schema重验失败后偷偷改原答。

私有导入收据绑定原范围、每份实际请求／Schema／原答及摘要、实际采用候选、source map、当时消费的父候选版本、part顺序和组合规则。闭包共享去重保存，不给每任务递归复制全部前置。48个复合R保留各part，不制造一份“模型完整原答”；坏JSON只保留raw及诊断。正式与私有同taskRef有冲突时保留两来源及明确选用依据，不直接覆盖。导入支持仅限已有实验版本，不造通用导入平台。

第二层仅有两种模型任务：`BUILD`（围绕一个实际业务闭包，联合做必要归一与业务重建），`PATCH`（明确目标、错误和允许变化范围）。S1的精确索引和S4不调用模型；确需语义同异的对象在相关BUILD中核对，不先做全仓两两比较。

模型回答使用新`ontology-refinement-response-v1`，只提交当前包内的业务定义／有据决定／具体缺口。每一对象引用与每一关系端点使用本次固定候选或本次新定义的准确key；来源key按实际阅读块生成枚举。程序生成最终记录地址，模型不维护全局数字数组或引用复用链。

新增定义、新旧对应、类型拆分、属性／规则／量归属移动、关系解释和隔离都通过版本化决定表达。决定包含目标、预期原值摘要、来源原答／引用、适用范围和实际依赖；无证同型、错误类别引用、前像漂移或必要依赖未闭合则不采纳对应决定。统一代表仅统一地址和标签，原定义、事实、条件及出处按`sourceFacets`或等价变体结构完整保留；下游读全部有关面向，不能用代表摘要替代。

沿现有Step07发布一个**另有地址的派生版本**，use producer v3。它使用下列新五文件集合，不保留无消费者的旧`pair-results`空壳；旧v1/v2五文件读取保持原样。下列合同已接通正式CLI、Publisher及新进程Reader，准确有限验收见上方交付。

| v3文件 | 内容与分母；继承方式 |
|---|---|
| `ontology-catalog.json` | `ontology-refinement-catalog-v1`：有效定义、完整来源面向、具体端点和解释、原记录对应及投影；不是旧RCB outcome紧凑目录 |
| `ontology-refinement.jsonl` | `ontology-refinement-log-v1`封闭行种类：计划头、导入、真实新原答、决定、问题。正式base用精确publication引用；私有原答／part及组合来源按原字节快照一次，不能只依赖工作目录路径。模型每次仅取相关内容 |
| `ontology-coverage.json` | `ontology-refinement-coverage-v1`：分别计395旧职责处置、390输入来源、第二层逻辑任务、全部物理启动及语义已核；各分母不可混用 |
| `ontology-source-map.jsonl` | `ontology-refinement-source-map-v1`：旧记录与新决定的实际原答、连续见证和sourceBasis对应；可复用已验证正式base地址，私有来源需具备持久可读的准确记录和摘要 |
| `ontology-admission.json` | `ontology-refinement-admission-v1`：逐记录候选／采用／隔离及真实依赖；不继承旧默认空准入为第二层语义结论 |

v3的ArtifactType沿用现有`REPOSITORY_KNOWLEDGE_ONTOLOGY_CATALOG/COVERAGE/SOURCE_MAP/ADMISSION`，按上表新Schema和producer版本分派；仅新日志使用`REPOSITORY_KNOWLEDGE_ONTOLOGY_REFINEMENT`。不另造四个`REFINEMENT_*`目录类型，不保留旧PAIR_RESULTS空文件。新增独立policy-set-v3包含旧规则与这五个新Schema，历史policy文件字节不变。

只复制正式产物尚未持有的必要私有原答一次，不复制全局技术图／全量源码，也不为每个BUILD再存一份全库。新Reader按producer v3及新inventory分派，不走强制旧manifest/RCB outcome的v2分支。第一层旧三／五文件、四kind响应及公共request/output／用户config保持原版本。

**实际CLI入口：** 在现有configured route增加`--target ontology-refinement --first-round-model-batch <真实Step06运行ID> --refinement-plan <计划文件>`，沿用现有start／execute-step／inspect／artifact。计划文件使用`ontology-refinement-plan-v1`，包含准确正式base catalog引用、可选私有实验导入收据、395选区摘要、BUILD／PATCH范围和整批预算。它不是把任意文件夹作为正式本体，也不能缺失真实Step06前置。

该target继续映射公共`CONSOLIDATE_ONTOLOGY`及`OntologyRunInputs.Operation.CATALOG`；配置v5字段不扩展，实际新增意图冻结在私有v9的`refinementExecution`。开始准备时先识别新target，不能先走`prepareV8`及旧R/B装配；执行时先按已绑定v9 mode分派，再进入旧catalog默认分支。refinement计划摘要另存，不覆盖公共字段原`manifestFingerprint`含义。新target缺计划、旧target误带新计划、base不属同源、冻结后参数漂移均在Provider前拒绝。不能只加内部方法而没有CLI可到达路径。

本次有限计划文件的封闭根字段为`schemaVersion/planId/baseCatalogCheckpoint/scope/budget/privateImport/historicalReplay/tasks`：`schemaVersion=ontology-refinement-plan-v1`；scope保存准确fingerprint与taskRefs；budget仅含maxStarts和maxConcurrency（最高400、6，已用计数从共享journal读取）；privateImport及historicalReplay为null或准确`{path,sha256}`。前者绑定已核私有v2收据，后者绑定有限历史第二层重放清单；不接受一个任意目录自动搜集业务。tasks为本次实际未答义务的BUILD/PATCH配方，沿T05 Task合同。空任务表示明确零新增阅读的沿用，不等于模型又完成了一轮。模型与正常速度由现有v5选项和私有v9绑定，不能由被读材料改变。

私有v9绑定base、导入摘要、scope、新资源／Schema摘要及预算；原v8及更早分派保留。canonical inventory严格核新五文件并拒缺项；不得只替换版本常量，不得把新回答塞入旧四kind的pair-results冒充R/B回答。

### 有限历史回放的真实原答边界

第一层390候选／part原答与第二层历史阅读分开登记。第二层79对象不是单次模型回答：原99个选定BUILD及其REVIEW、3个局部替换BUILD、11份修正决定、41份零调用决定共同形成其版本链。只绑定已选中实物，不扫描所有旧调用，不因保存来源而重新调用模型。

有限history manifest可选`ancestry:{path,sha256}`绑定`ontology-refinement-ancestry-v1`。该索引逐项登记`artifacts[{kind,taskRef,path,sha256,bytes}]`和真实选用`bindings`，种类仅为原答、规范化回答、审阅绑定、决定、选用收据及基线／结果。加载时核实际字节；原答按真实历史任务身份与SHA保存一次。该索引证明来源及选用链，不把所有记录自动提升为语义通过。派生目录保留完整第一层raw，并允许增加已核第二层raw；不能用严格数组全等抹掉新增原答。

既有v5具名语义纠正另冻结为有限FACET回放阶段，只复用当前`SET_FIELDS/ADD_RECORD`词汇及真实源码见证，不为此新建运行框架。私有适配必须记录report字段到raw字段的显式映射，以实际run-4记录作前像；没有可靠映射的项保留为具名待办，不强制达到v6数量。不得将已确认的销售出库归属错配重新带入最终业务图。

汇报v5的文字清理与对象／关系筛选只属于展示副本，不能当原始业务前像。现有具名纠正若迁入，须明示原字段到目标字段的映射、准确前像与源码见证；没有映射的内容继续保留候选或展示边界。明细父子使用独立具名决定，不把商品扩展或字典数据自动当作单据明细。

### 新旧产物的规则表边界

v3产物使用新输出规则表，旧v2基线仍必须用其原规则表严格重开。Publisher沿用已有inputModules／outputModules分离；Reader增加可显式提供旧base模块store的重载，原两参数行为不变。私有v9绑定并保存实际旧规则表字节与摘要，来源为真实base已冻结配置，核对其registryRef；新进程据此构造旧base Reader。不得放松canonical store的规则表身份相等检查，也不以“新表包含旧条目”推定兼容，不建立通用规则表迁移框架。

### 有限历史重放的实物边界

历史第二层不能把最终JSON直接标成正式语义结论。当前实物链为：run-1关系基线及关系修订 → run-3父输出 → run-4的36项facet修改。136项关系修订已经被run-3、run-4继承，不得再对run-3重复执行；两份操作清单按各自baselineSHA分别核对。字段级before、absentBefore与嵌套properties必须按原形核对，不能直接伪装成新Overlay所需的完整记录前像。

`historicalReplay`仅绑定有限清单：395 input-index、609定义原件及准确ID对应、各祖先输出、两份审计及各自见证、最终对照输出和显式布局决定。读取边界核全部所声明文件的实际字节／摘要，并通过既有SourcePreparationReader／PreparedSourceArchive核见证；不扫描任意目录，也不再安排61／86／99组历史模型。最终对照输出只用于检查重放保真，不能单独证明业务正确。

保留每个existingRef及referenceMap关联的完整合并前definition、facts、members、条件和出处，不以最终o*摘要替代原定义。当前实际input-index含395准确职责；uses覆盖364非计算职责，余31个COMPUTATION不强造用途。历史99阅读闭包单独计数。已核旧图中的446依据待核、536隔离记录及962隔离support继续按各自范围保留，不能把日志数量等同业务错误率，不能被导入过程自动“修好”。

布局只接受显式有据的DOCUMENT／DETAIL_LINE父子决定；viewRole=DETAIL、名称含“明细”和共表均不足以决定收进哪张单据。商品／仓库／来源行联系须保留原端点、原行键和连接字段；缺父子依据的条目保留原状并列具体缺口，不凭展示目标补业务。

### 相邻任务使用的最小Java接点

以下为拟新增签名，不是当前已有API；五个类都位于上表`analysis/knowledge/`，不引入第二套源码Reader或调度器：

| 类与签名 | 重要内容及下一消费者 |
|---|---|
| `OntologyRefinementInput.readCanonical(OntologyUseCheckpoint first, List<OntologyUsePublishedOutcome> joint, ObjectNode sourceMap, Scope scope, Budget budget)` → `OntologyRefinementInput` | `Scope`保存选区摘要／准确职责，`Budget`保存计划ID／总额／并发／已用计数；结果保存完整记录目录与来源角色→材料准备 |
| `OntologyRefinementInput.importPrivateV2(OntologyRefinementInput base, ImportReceipt verified)` → `OntologyRefinementInput` | `ImportReceipt`含上述真实版本及解释闭包；只读适配保留原答身份，不创建旧typed outcome→同一材料准备 |
| `OntologyRefinementMaterial.prepare(OntologyRefinementInput input, Task task, OntologySourceSupport source)` → `PreparedRead` | `Task`明确BUILD／PATCH、问题、候选／目标、允许字段和依赖；`PreparedRead`保存实际提示／input／Schema、摘要、MB及完整字符数→现有模型job |
| `OntologyBusinessRefiner.execute(OntologyRefinementInput input, List<PreparedRead> tasks)` → `List<ReadingResult>` | 注入既有执行器／Provider；`ReadingResult`保留请求身份、raw及解析／局部诊断→决定消费者 |
| `OntologyRefinementOverlay.apply(OntologyRefinementInput input, List<ReadingResult> results)` → `EffectiveCatalog` | 当前定义、来源面向、明确决定、依赖、问题及未处理范围→持久化与投影 |
| `OntologyReadingProjection.project(EffectiveCatalog catalog)` → `ObjectNode` | 仅布局角色、对象明细及关系解释的阅读数据→现有Renderer |

`Scope/Budget/ImportReceipt/Task/PreparedRead/ReadingResult/EffectiveCatalog`为`OntologyRefinementInput`内有限嵌套值类型；wire用封闭Schema而非任意动态字段。新Builder／getter复用既有不可变值模式，不增加通用DTO转换框架。Publisher新增准确的`publishRefined`重载消费同一`EffectiveCatalog`及真实阅读／决定记录；v3 Reader从新五文件和base/import重建，不能复用旧`usePairOutcomes/validateUseCoverage/consolidateUses`解释新格式。

## 四、实施步骤与时间

下列实现任务的工时为单人等效有效开发／直接验证工时，包含相关文档。T00—T07约29—47h，T10交付1—2h；T08/T09另按已批准的精简窗口执行：离线1—2h、首批2—4h（排队另计），其余296离线及真实增量分别实测。原36—59h混合合计不继续作为当前验证估时。这是有限两层迁移，不含完整旧R/B多槽重构、全局内存重做或全仓新识别。

| 任务 | 主要输入 | 输出与验收 | 工时 |
|---|---|---|---:|
| T00 冻结选区和迁移差异 | 395清单、390候选、5终态、v6、现有源码及实验决定 | 精确范围／版本／消费者表；48复合R与31受限候选单列；不把目录2314当派发范围 | 1—2h |
| T01 接通首版完整交接 | 正式checkpoint／目录，实验390候选及part原件 | 双来源可读输入含L、原答、旧验证和未读范围；新进程重开相同；旧admission不改 | 4—6h |
| T02 修阅读边界与定位 | 实际projectionSegments、原文和现有错引样本 | 连续块、短QUOTE精确定位、物理出处／用途区分；原文并集保真、错误不被自动当业务支持 | 6—10h |
| T03 局部可读与物理预算 | 真实独立记录、五无B、多CURRENT、已存请求与Provider诊断 | 可读记录／真实依赖诊断、有限缺口；最多6并发与跨阶段总预算生效；旧终态不翻写 | 2—4h |
| T04 第二层统一和修订 | 真实首版候选、有关原答、已核决定反例 | 新决定合同和确定性overlay；同异、归属、条件变体及逐记录修改可追溯，正确兄弟不丢 | 5—8h |
| T05 第二层必要阅读 | 当前有关业务闭包、未解决问题、完整相关原文 | 仅scripted Provider捕获BUILD／PATCH请求和fixture回答；真实业务调用统一T09 | 4—6h |
| T06 业务阅读投影 | 唯一有效本体及解释／归属决定 | 单据—商品—仓库保持联系；对象展开明细；关系字段、条件、动作、结果；图不偷偷纠错 | 3—5h |
| T07 正式发布与重开 | base／私有导入、新原答、决定包和投影 | v3新五文件派生版可安装、跨进程读取；来源漂移拒绝，旧版本不变、图文同一结构 | 4—6h |
| T08 正式离线贯通 | scripted Provider＋首批真实失败样本／选区 | 从实际CLI／Agent执行到artifact／图；先99范围，模型调用0；无隐藏范围／调用 | 1—2h |
| T09 正式真实复测 | 同一正式装配及范围内实际缺口 | 核心→原99→其余296；只对受影响/缺答新增读，3轮内具名修正及实际计量 | 首批2—4h，其余实测 |
| T10 交付和Backlog更新 | 正式产物、逐项验收、v6对照 | 新正式业务图与离线HTML、差异和未决表；按实际范围关闭事项，不把工程通过当全语义通过 | 1—2h |

首个风险检查点为T01结束：从真实首版结果进入一个可重开的候选视图，**不先写完所有新类再发现交接漏L**。T01的4—6小时已计入合计，T00先行。若此处来源、角色或重开语义不成立，保留证据并先修该接点，不启动模型批次。

### T00：冻结及清点

- [ ] 写范围反例：395唯一ID及1314依赖闭合；掺入任何范围外ID拒绝；48复合R无whole raw也能如实登记。
- [ ] 用实际文件验证预期失败后，生成`scope-and-reuse-receipt.json`，绑定上述摘要、候选来源和5项终态；不修改原件。
- [ ] 区分精确请求复用、历史候选沿用、验证fixture。合同／提示／Schema／真实前置变了就不能命中精确调用缓存。
- [ ] 同步输入／响应／保存／Renderer和canonical消费者迁移表；保留旧P00—P13历史计划。
- [ ] 生成验收映射：原70项语义、13层合同、30项历史回归、25项新增反例逐项对应新职责、实物及直接测试。旧合同检查不生搬到新格式；不适用项明确范围与替代检查，不静默删除。

### T01：完整首版交接

- [ ] 扩`OntologyCatalogConsumerP10Test`／`OntologyUsePersistenceP09Test`直接用例：只读catalog会漏L；两个CURRENT保持两个；BLOCKED无原答；坏JSON仅有raw引用；受限候选仍可读。
- [ ] 从`OntologyUseCheckpoint.publishedOutcomes()`及Step07真实outcome装配新输入，记录键包含`taskRef/category/path/responseFingerprint`；不以P10已接受图作唯一输入。
- 正式交接入口使用`OntologyArtifactReader.readRefinementBase(catalogCheckpoint, expectedBasis, scope, budget)`；复用旧v2五文件、封套、coverage、first checkpoint、source-map和typed joint校验，停在旧准入合并前。`baseCheckpoint`必须显式保存真实Step07`catalogCheckpoint`地址和摘要；不能只保留Step06或把它藏入任意sourceMap。现有五参数`readCanonical`保留，正式Reader使用带catalog引用的准确重载。目录source-map以已核payload身份／摘要收据传入，逐outcome完整source-map继续各自保留；不传空占位。
- [ ] 给`PRIVATE_EXPERIMENT_V2`写独立只读适配和真实fixture：390不混成273，48复合R逐part保留，旧Schema不能解析的真实结构不能伪装正式outcome。相同记录从两来源出现时只按准确请求／原答／位置映射，名字不去重。
- 实施中的批量边界已核实：单复合R的导入收据不能覆盖48个不同R。派生导入收据v2以`sourceBasis/scope/sourceScope/items/composites/parts`绑定有限批次；每个复合R分别携带有序part身份、数量和真实前置，不设一个全局R身份。旧单R收据v1保持严格读取。普通342份的实际normalized payload与48份复合回答均须可读，路径和摘要本身不代表已读文件验证。
- [ ] 拿实际保存材料执行“保存→关store→新进程重开”，核内容、角色、sourceBasis和摘要；旧contractComplete／validReferences／admission均不改。
- [ ] 输出小型输入索引和问题地址，不把所有原答和源码深复制进每个任务。更新两层交接设计。

### T02：连续块与精确引用

- [ ] 先写真实接缝、共享物理来源多用途、错hint唯一命中、多物理命中、CRLF／非BMP、跨块拼句反例。
- [ ] 用已有Reader、projectionSegments及sourceLocators生成完整连续块，保留block→原文映射；明确省略边界，不把两段装成一段连续原文。
- [ ] 新第二层引用仅给允许材料内的直接QUOTE；唯一位置可生成规范出处并保留原hint，多物理位置不取首个；位置合法与用途支持分别保存。程序做直接出处去重，不恢复被证伪REUSE循环。
- [ ] 原第一层Wire v1仍按原字段严格读。新合同不要求模型重复contextBefore/After；不能删旧字段后声称旧回答通过。
- [ ] 实际完整输入包含的源码并集与旧相关保留段相同，新增必要正文单列；移走重复语法表示、登记状态和诊断不移走原文里的业务拒绝／默认／配置条件。

### T03：独立记录继续及一次预算

- [ ] 用原`fd5b49`及多CURRENT样本复现：整答其它位置越界不应让已存在独立关联从“可阅读候选”消失。
- [ ] 复用completeRecordDirectory枚举完整结构记录，生成带旧验证的可读视图；只沿真实typed依赖标记影响，不把无效条件删掉后留下无条件规则。
- [ ] 不改旧uniqueCurrent／expectedOwners的语义；无R原答时交manifest真实用途、selection、候选侧和证据配方，第二层直接准备材料，不再调用旧R/B装配触发同一个阻断。
- [ ] 用现有持久journal和冻结计划ID记录物理启动扣额；initial、审查、part、PATCH、探针／运输恢复共用一个总账，不新建恢复平台。测试第401次启动前拒绝、并发峰值≤6、未知STARTED不自动重发；关进程再开仍保留已扣额度及未决预占，多个worker争抢最后一槽不能超额。
- 实码核对：现有`PrivateModelJobResultStore`有原答和STARTED保存，现有`BoundedModelJobExecutor`只限制一次execute的并发，没有跨run／phase总启动预算。仅在原journal增加按稳定planId的原子预占和完成记录；保留未决STARTED占额，不增设过期、接管或自动恢复系统。
- [ ] 仅用现有流式摘要、一次重开、小收据及选区准备移走直接重复物化。记录堆峰值／RSS／墙钟，不先进行全局存储改造。

### T04：统一与具名决定

- [ ] 用历史真实反例写新overlay测试：SAME／DIFFERENT冲突、条件同型、属性移归属、金额错接数量、无批准删除兄弟、原值／来源漂移。
- [ ] 实现保留、明确同型、限定拆分、补充／替代、归属移动和隔离的封闭决定集；每个决定有准确目标和前像，新增定义依赖本次真实原答和原文。
- [ ] 重写实际入边、owner和公式操作数，坏决定仅影响自身及必要依赖；未修改记录逐值保持。词相似、同表、相同方法不构成合并依据。
- [ ] 加“顶层definition空、业务含义只在来源面向”反例：合并前后完整原定义、事实、条件和出处守恒，后续BUILD、fresh reopen和详情实际读到全部有关面向，不能只保留代表名／摘要。
- [ ] 将v5的业务修正作为有来源回归决定，不作为生产if(ID)。全量替换fixture中的task／对象／关系ID后，结果按映射等价。
- [ ] 模型／Agent／用户决定的来源分别保存；Java只校验和应用，不冒充业务语义判断者。

### T05：必要业务阅读

- 实施接线的最小内部`Task`保留`taskKey/kind/question/scopeTaskRefs/candidateMenu/sourceMenu/recordKinds`；候选菜单指向准确记录及完整来源面向，源码菜单指向已登记连续块。PATCH另绑定`targetKind/targetKey/preimageSha256/allowedFields/namedErrors/round`，轮次不超过3。这些是既有输入的冻结配方，不增加公共请求字段。
- BUILD只在封闭Schema中列本任务实际需要的类别，复用旧业务阅读的`name/meaning/support`、对象`identity/properties`、关系`from/to/conditions/mechanism`、动作及多对象`owners`等字段，不复制全部历史PLAN/BUILD/REVIEW流程。PATCH只回答允许字段和本条支持／缺口，不让模型复写before、全量目录或全局数字数组。程序从已绑定前像生成实际overlay决定；新增定义使用有真实原答、已核连续来源及准确归属的`ADD_RECORD`，不能靠现有仅修改已有记录的PATCH冒充新增。
- 已核的新来源先登记为本次来源收据；不得让模型任填一个新sourceKey就成为合法依据。历史实验结果作为候选或有来源的审定输入，和新`ontology-refinement-response-v1`严格区分。没有实际未答义务时明确零调用沿用。
- [ ] 新任务只由实际未答义务或待核同异生成，每包可含多个有关记录；固定候选、问题、允许材料和调用数。
- [ ] 首个BUILD输入从正式Reader恢复，先复现新候选／来源旧裸键串绑、来源变CURRENT、只识别通用单据的输入或返回反例。
- [ ] 装配一次共同段＋BUILD或PATCH段＋封闭输出合同；实体及关系各侧key使用真实菜单枚举，绝不发历史答案／v6实体清单作为期望输出。
- [ ] 复用现有Provider接口和任务池，仅以scripted Provider／捕获验证请求；本项零真实业务调用，真实发送统一T09。原答先保存再解析；JSON／Schema失败与业务局部错误分开。PATCH指明具体错误、目标、允许字段和现有证据，未授权其它定义保持。
- [ ] 仅缺正文时同basis定向补读；本地源码读取不必另做一次模型“是否够用”调用。确需模型判不足则列为预算内任务，不给每包机械附加审查。
- [ ] 不重新执行canonical 61组、cross-group86组、业务99范围全部历史调用；已有有效结果按来源和实际消费者复用。

### T06：单一结构的业务图

- [ ] 基于v6真实反例验证：收起商品行后主单仍接商品／仓库；同商品两行不同来源或仓库不交叉配对；调拨两仓角色分别定位字段。
- [ ] 新projection只消费S3有效目录的内容归属、关系分面、业务推进／保存引用方向与解释；不再在前端构建时修业务事实。
- [ ] 单据详情显示全部属性和从属内容；关系显示业务含义、字段、多跳原路径、约束／分层条件、动作、结果。来源参照的独立保存／审核不进入当前业务动作目录。
- [ ] 当前范围全景／场景／主题逐页检查；无相关证据的人员、商品、仓库或流程不硬连。公共汇报可折叠行政问题，私有问题和出处不得删除。

### T07：正式持久化与新进程

历史run-4业务图只能以`HISTORICAL_CANDIDATE`输入。其Source/Agent审计决定按准确基线摘要、前像、来源见证和明确选择重新应用，不能复制HTML的固定ID修补，也不能把`formalAdmission=0`改成全部语义通过。`EffectiveCatalog`表示本次已应用的目录状态；必须分别保存`candidate/adopted/sourceReviewed/formallyAdmitted`，允许展示明确采用的候选，同时保留未审和隔离。395职责处置与历史99阅读闭包分别计量，通过原`input-index.taskIndex`、准确记录映射及祖先收据建立对应；不能直接用99替代395的完成分母。

- [ ] 新producer的五文件安装／重开、缺refinement文件拒绝、base或原答摘要漂移拒绝、旧三／五文件严格读取的测试先失败。私有导入完成后移开原实验目录，新进程仍可读采用事实和实际原答；不要求重新执行旧私有脚本。
- [ ] 扩Publisher／Codec／Reader／RuntimeCodec及`AtomicCanonicalPublicationEngine.ontologyArtifactContract`与对应inventory，明确派生publication的base地址，禁止旧v1升级冒充新答。
- [ ] `ontology-refinement.jsonl`保存真实原答及决定地址，source map附必要来源，admission区分候选／已审；正式图只消费明确采纳记录，候选和问题仍能单独查看。
- [ ] 新Java进程通过现有artifact查询得到相同有效定义、映射、解释、隔离及投影；导出HTML、目录和三图使用同一view。
- [ ] 从新CLI target真正排队并冻结v9，执行到发布；新进程重开预算及剩余额度，再争抢最后一槽。旧target、新旧mode及互斥参数的错误组合均在Provider前失败。

### T08：零模型正式贯通

- [ ] 扩现有`OntologyConfiguredProviderCaptureTest`、`OntologyUseConfiguredRuntimeTest`、`OntologyT10CanonicalStoreContractTest`及直接覆盖的reader测试，不跑全仓。
- [ ] 用scripted Provider从真实CLI／Agent路径执行“选区→交接→阅读→决定→发布→退出→fresh reopen→artifact→图”。scripted回答必须标为fixture，不登记为模型成功。
- [ ] 先核99准确成员的工程回放，保留97候选与2无B真实状态；395全局只冻结成员／来源索引，不在首批前启动其余296新增阅读。首批后继续其余回放，390候选、5终态、48复合R、31受限全部逐项有去向；不强求旧答变成新合同合法回答。
- [ ] 核实际Provider捕获的完整指令／input／Schema／原文／前答与冻结配方一致；超协议能力明确报告，不能先删材料后称通过。
- [ ] 比较v6输出要求与新有效目录；旧原件SHA不变、无范围外派发、无隐藏Provider调用，才进入T09。

### 直接测试位置与执行约束

新增测试限定于`src/test/java/org/sourceanalysis/app/analysis/knowledge/`下`OntologyRefinementInputTest`、`OntologyRefinementMaterialTest`、`OntologyRefinementOverlayTest`、`OntologyReadingProjectionTest`；分别承接T01—T06的新增类型与反例。已有测试沿用前文P06/P07/P09/P10和CLI／artifact类，不复制一套旧测试。

每项先新增该失败方法，使用本模块明确Java17 toolchain执行`mvn -Dtest=<该类>#<当前方法> test`；预期先为本次反例失败，实现后同一方法通过，再运行该类直接覆盖的修改方法。T08仅指定上述CLI／artifact及新reader相关类串行验证。命令中的类／方法必须实际存在；不以编译错误或未找到测试冒充红灯。计划编写阶段不运行这些命令。

### T09：从正式链路重新实验

- [ ] 先跑395内的原核心8职责：3L＋2R＋1C＋2B；能精确复用者标复用，新请求才实际调用。发生旧多CURRENT阻断时如实保留，并用新第二层任务核同一业务范围，不能统计成旧R/B成功。
- [ ] 第二层先覆盖采购、退货、财务／统计3—4个真实业务闭包及1—2个跨范围同异候选，预计4—6个初始BUILD；缺乏真实义务则不凑数。核主要具体类型、关系、量及来源后继续。
- [ ] 扩到原五入口E114/E116/E194/E225/E316及两对E114＋E116、E194＋E225；其99第一层任务是395子集。核心与其它已取得新结果不重复。
- [ ] 继续处理395范围：先利用已有结果，再仅对真实变化或缺口按20—40逻辑项一批新增阅读；第二层按实际业务闭包合组，不因每个原记录都存在就新建任务。
- [ ] 按具名目标最多3次局部PATCH；到上限保留当前正确部分、错误和真实缺证。没有回答不能用程序门槛证明业务不存在；预算耗尽未完成的范围如实记录，不冒称全成功。
- [ ] 所有新模型结果均从正式请求装配、Provider、决定消费者、canonical发布、新进程Reader和真实图经过，不在实验脚本中手工拼出“正式通过”。
- [ ] 依T00映射逐项核原验收，另加双来源导入、来源面向不丢、多主体逐关系归属及收明细不丢资源联系四类新检查。重点分别核三个采购类型／两来源关系、退货与库存／往来影响、财务账户／欠款及统计口径；缺角色或外部审批事实不得用通用流程补齐。

### T10：交付与关闭范围

- [ ] 输出新正式业务本体、决定与来源映射、问题分层、可读离线HTML及v6差异：哪些保留、纠正、仍缺、仅展示变化。
- [ ] 分别报告395工程处置、已有候选沿用、新调用、局部修正、语义已核和正式准入；不把390旧候选或63页面数改称全部语义正确。
- [ ] 按原Backlog实际义务关闭：完整旧R/B多槽、全局内存／存储、未证外部审批／实物／到账等不随本计划关闭。
- [ ] 保存全部请求、原答、Schema、指纹、决定、拒绝原因、实际MB与耗时；同步两层设计、当前计划和原Backlog，清理仅本计划明确创建的临时进度文件。

## 五、模型调用与时间：不再隐含放大

**395是需要处置的既定逻辑范围，不是必须新调用395次。** 先冻结395来源索引，再通过正式首批99，随后完成其余296回放；复用390候选，没有新业务问题不重读。历史395曾被材料审查、复核、part和修正放大成5039次派发，因此本次另设**新增物理Provider启动总上限400次**，不是再给每层400，也不是计划跑满400。

此总额包括：第一层需要验证的新生成、第二层BUILD、明确审查／补充、PATCH、part、中性Schema探针、运输失败后的另次启动。失败也扣额；各part和initial／Named修正共用父计划预算，同一目标最多3次，不另开三轮池重置。源码Reader本地读取与scripted Provider不计业务调用，另记次数。

T03后冻结精确初始任务和预留额，T09每批冻结真实新增配方。400次是防范围膨胀的本计划上限，不代表400次足以证明所有业务全对。若要395全部重新生成再逐份模型复核，最低790次，和本计划轻量复用路线不相容，不自动执行。

| 时间项 | 计划估计与更新办法 |
|---|---|
| 工程及直接验证 | T00—T07约29—47有效工时，T10约1—2h；仅直接修改测试，共享接点串行；与精简验证窗口分别记录 |
| 首个正式离线交接 | T00的1—2h后，T01约4—6h；计入总工时，不再另加 |
| 有限验证 | T08离线1—2h，T09首批2—4h，合计3—6h；正常速度，服务排队另计，不含生产迁移 |
| 其余296核对 | 离线复用和真实增量分别记录；按新增任务N及正常速度实测更新，不能把3—6h当395全语义审完承诺 |

实际估时使用：

`运行墙钟≈准备＋max(真实依赖关键路径耗时, Σ各类新物理调用数×该类实测耗时/有效并发)＋保存与核验`。

先按各类已完成样本的p50/p90、有效并发及PATCH率估计；每20个终态更新。最多6并发不等于有效并发6。预计超过上一次上界25%，或30分钟无有效进展时，及时报告具体环节、当前分母和新估计，不重置起算时间。

## 六、验收矩阵与不应扩大之处

| 门槛 | 必须证明 | 不代表什么 |
|---|---|---|
| G1 证据 | 同源、连续块、正确用途、必要补文、实发完整一致 | 不自动证明业务解释正确 |
| G2 首版交接 | L/R/C/B及未读范围完整；旧验证、raw、part及来源不改 | 不代表旧阻断已有关系答案 |
| G3 第二层决定 | 无名称自动合并；具体类型、端点、归属、条件、量与真实依赖一致；逐记录采用 | 结构合法不能代替语义核查 |
| G4 正式消费 | 真Provider捕获、v3新五文件安装、双来源可读、fresh reopen、CLI、artifact、目录及图同结构 | 内部函数或私有HTML回放不能单独算正式通过 |
| G5 业务与阅读 | 采购等跨业务反例；关系五项说明；明细属性和资源联系；非致命问题分层 | 不强求与v6数量、名字或全部旧断言一致 |
| G6 范围及性能 | 395及依赖映射、≤6并发、物理预算≤400、实际字节／字符／Schema／回答／耗时与准备内存可核 | 不用网页大小当上下文，不用-Xmx当RSS，不声称全339／944完成 |

v6参照SHA256：`024187dc8625194dd513711ad49fdc93944d970d8764e43cf39dfd2cb2393e6a`；文件在`.workspace/ontology-business-relation-explanation-experiment-20261021/share-20261021/业务本体全景-汇报版-v6.html`。当前基线为可订正的输出和交互要求，不复制其固定ID、固定数量、隐藏问题后的整齐程度来判断语义成功。

新Provider错误必须区分本地策略字节门、实际传输字符门、Schema／格式、服务容量、无回答和真实模型窗口；`max_output_tokens`不按名字一律解释为上下文超限。优先用保存请求及最小结构反例debug，不为此重建全部证据，也不自动换模型或强制拆出数百part。

## 七、计划自审与执行交接

本计划覆盖两层设计的证据、三工作层首版、S1—S4、完整交接、原25项归属及v6参照。明确延期：旧四kind全面多槽重构、全局存储／延迟加载、框架外部业务事实及全仓新识别。T00—T10是新的有限迁移，不将旧P00—P13的有限关闭改写成未做或全部语义成功。

实施前按表读取现有代码与实物；各项的版本、候选key、输入／输出与下一消费者必须一致。先T00/T01的真实小闭环，再按T02—T08零模型接线，最后T09正式真实复测及T10交付。除本计划明确范围外，不扩大为重新执行所有历史实验阶段。

计划静态基线已核：T00—T10共11项；395范围原件及v6的实际字节／SHA一致；395唯一成员、93/205/31/66分型及1314依赖已核。本地链接全部存在，原25条仍17有限关闭、8开放。私有导入、正式入口、新产物消费者、来源面向保全、零模型接线及跨进程预算已有直接检查及真实正式链路证明；当前有限执行和交付完成，实际结论由上方正式交付及delivery收据负责。不得把原静态核对、候选保全或FINISHED计作全语义通过。
