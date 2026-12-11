# 普通两轮阅读：引文职责、紧凑材料与原编号交接

状态：**九owner材料整改、正式工程门及本次从源码真实两轮运行已经完成；质量比较独立验收，不保证模型全对。** 44项直接检查及续接修复6项检查通过；新source/技术材料→76份首轮→48组READ/盲CHECK→正式保存→四个新JVM导出均已实际执行。因真实配置字段运输缺口，用户批准由原固定构建209切换到最小修复构建78cde，整轮如实记两段构建。新目录608条记录，CANDIDATE_UNREVIEWED/WITHHELD/NOT_APPLIED保持；旧7706原件0漂移，HTML仅填指定模板数据槽。本文是三项材料整改的唯一当前设计拥有者；[实施计划](../../plans/ordinary-reading-material-contracts-implementation.md)和[逐文件台账](../../reviews/ordinary-reading-contract-remediation-ledger.md)记录逐门证据，真实产物根为`.workspace/source-to-final-contract-remediation-real-e2e-20261117T141031Z/`。

本页材料整改恢复了引文、紧凑表示和原编号运输，没有恢复第二轮发现新候选的输出能力。其“精读/盲CHECK通过”只指现有记录复核实跑；与原完整精确识别目标的差额及未实施方案见[第二轮精确识别设计](second-reading-precise-identification-design.md)。不得把材料工程通过说成补漏能力已经具备。

## 1．目标与不可越过的边界

框架把准确证据交给模型，把首轮实际结果及必要依据交给第二轮；模型判断业务含义。此次修正三个通用程序合同问题：

1. 模型已经给出真实原句，不再额外要求它抄写该句紧邻的前后源码。
2. 程序恢复完整材料用于认证，模型继续读取原有紧凑表示，避免把导航、登记、诊断重新展开后重复发送。
3. 把“原task中哪个数组的第几个记录，对应哪个实体/关系/量”等机械对应关系完整交给第二轮。

不增加业务公式、实体类别、指定端点、唯一父对象、必须识别数量等语义校验。不要求两答一致或全部正确，不自动CORRECT、不自动采用、不递归增加依赖阅读。允许真实未知、错答、分歧、空结果和缺答。引用存在、原文存在、程序定位与业务支持是不同事实。

复用现有执行器、Provider、预算、Store、原生Handoff、Publisher、Reader和固定模板。此次不改采集、首轮或第二轮回答Schema、原五文件地址、页面、Provider限额、预算算法或公共Agent。不恢复全量背景任务，不缓存祖先大树，不加堆。旧原答、已采用结果、来源及累计额度不改。

## 2．实际证据、结论与没有证明的事

### 2.1 整改前的正式基线（历史只读保留）

真实根目录：[固定构建从零运行](../../../.workspace/source-to-final-pinned-real-e2e-20261117/)。其[最终JSON](../../../.workspace/source-to-final-pinned-real-e2e-20261117/exports/final-ontology.json)、[预算及导出实测](../../../.workspace/source-to-final-pinned-real-e2e-20261117/metrics/final-exports-and-budget.json)和[原运行清单](../../plans/source-to-final-pinned-real-e2e-20261117.md)只读保留。

| 实际结果 | 准确解释 |
| --- | --- |
| 首轮75份新回答：L40/R16/C16/B3，639条记录 | 不是395/407项重用，也不是原答案回放；本轮实际范围由新材料生成 |
| 第二轮48范围，47 READ＋47盲CHECK；22记录缺两侧回答 | 一组在Provider前容量拒绝；617记录取得完整双答；未完整覆盖 |
| 555共同支持、18共同未知、2共同反证、42分歧、22缺答 | 意见相同不等于业务正确，575 AGREED不能叫575正确 |
| 169份实际Provider回答、170业务charge | 多1个charge来自已知Provider前拒绝；不是第170份模型回答 |
| run FAILED，正式部分刊物及四个新JVM导出成功 | 查询成功不改生命周期，NOT_APPLIED/WITHHELD不升级 |

证据等级：`CAPTURED_RUN`为已发生原件，`CODE_OBSERVED`为当前源码，`OFFLINE_MECHANICAL`为离线可逆变换，`PROPOSED`为本设计，`NOT_ESTABLISHED`为未证结论。下文不得混用。

### 2.2 三项根因及证据边界

| 问题 | 上游实际交付 → 当前程序处理 → 后果 | 已证范围／未证范围 |
| --- | --- | --- |
| 引文额外义务 | 普通Schema要求quote/context字符串；没有声明context必须逐字相邻 → `validateReadingDriven`仍调用旧strict helper → 原句存在但上下文不是相邻源码时出现QUOTE_MISMATCH | 采购/财务/库存三锚45个诊断目标的原句均在获准保留段，45个完整tuple均不连续；不能推广为638诊断全同因，更不能据此判业务正确 |
| 二层重新展开 | 首轮已保存紧凑输入 → Runtime为认证恢复basis → Composition把恢复后的basis再次作为出站evidenceMaterial → 一组超字符门 | bodyStore相同；sourceUnits/links/前置diagnostics多114968 UTF-16；不是正文都应该删掉或全部二层都该分片 |
| 原编号对应丢失 | 首轮`relations/2.fromEntityRef`指本task的`entities/0` → 全局目录有nativeRef → 二层投影只保category/recordRef/value → 模型看到实体值，却没有原entities/0到该值的对应表 | 原首轮就有错端点，程序没有替换它；丢表是程序交接缺口；补表不保证模型一定看对 |

具体原件与逐源码审计见[引文取证](../../../.workspace/source-to-final-pinned-real-e2e-20261117/audit/citation-context-contract-diagnosis.md)、[容量取证](../../../.workspace/source-to-final-pinned-real-e2e-20261117/audit/ordinary-capacity-cleanup-diagnosis.md)、[引用交接取证](../../../.workspace/source-to-final-pinned-real-e2e-20261117/audit/record-reference-handoff-diagnosis.md)，以及本轮[独立审计目录](../../../.workspace/ordinary-reading-contract-design-20261117/)。

**来源链差额必须保留：** 独立审计发现旧引文诊断登记的`new-old-recognition-comparison.json`摘要与当前该比较文件不一致，原因未证。本轮不改旧摘要或原件以求相等，不把这条复合引用链称为完整认证。三锚6件原始捕获/回答、诊断summary及14份物理源码分别重新核对，仍支持上述有限结论。后续fixture直接绑定各自实际消费原件，不能信任复合报告中的“已核验”文字。

## 3．完整流程与职责

| 环节 | 输入 | 程序动作 | 给下游的输出 |
| --- | --- | --- | --- |
| 首轮请求准备 | 已认证源码/材料、具体用途、调用实参、必要前置 | 原Factory组织输入；新普通引文策略随冻结保存 | 完整必要输入＋原回答Schema＋新普通引文说明 |
| 首轮回答保存 | 真实raw及原模型值 | 解析、真实引用、授权来源与literal检查；不裁定业务真假 | 原答、原值、逐项基础报告及新策略身份 |
| 二层认证准备 | 正式Handoff、所选原outcome、原saved input、原冻结规则 | 认证capture/源/范围；用已有恢复器验证full basis与saved view可逆对应 | 当前操作内一组已核saved view/full basis引用及小型认证元数据 |
| 二层模型请求 | 原记录及直接定义、问题、原生地址、必要证据 | 出站使用已核saved view；准确读法资源；一行一个nativeRef | READ与盲CHECK相同的业务材料，不包含READ答案 |
| 保存/发布/重开 | 两份实际回答、原来源与冻结选择 | 原Loop/Composition/Publisher/Reader重建，核原答与来源 | 原记录、两意见、分歧/缺答；仍NOT_APPLIED |

首轮的“材料认证依据”和“发给模型的表示”继续分开。第二轮不能拿sourcePacket或几句定位句替代完整实验材料，也不能因为模型说缺证就重新采集已经交付的源码。

## 4．首轮引文：撤掉抄写相邻源码的义务

### 4.1 新旧选择及拥有者

已实现普通策略语义名`ontology-reading-driven-literal-evidence-validation`，复用现有普通回答Schema。旧`ontology-reading-driven-basic-validation`及历史strict helper保持原行为；不改旧资源字节。新说明资源路径：

`src/main/resources/prompts/evidence-ontology/reading-driven-records/literal-evidence.zh.txt`

新资源保留原通用输出说明，只澄清quote是可核原句、context是模型自己的说明、程序回取上下文；不塞业务例子或期望答案。原output资源保留。Factory依据明确策略选择资源集合，资源摘要及策略进入新冻结/指纹。不能通过替换旧资源内容，让旧指纹对应新规则。

`ReferenceReadingCapability`、ExecutionContext、Executor、Runtime、Publisher共同认同此策略属于普通阅读。不能只改Validator，否则Factory的Schema/策略配对、重建和发布仍会拒绝。未知策略拒绝。

**新建与重开的选择必须分开：** 新普通`prepareScoped`入口现在默认新literal策略，没有新增外部policy选择器；保存重建的overload显式读取原冻结策略。旧配置/任务重开不能套新默认，旧原件及已排队运行不能换策略继续派发。“缺字段选择旧行为”是下文二层输入表示的兼容规则，不是让新首轮继续默认旧引文规则。正式模拟CLI已验证新建冻结选择；新Luna实际效果由后继E0单列，不以注册新策略代替真实使用。

### 4.2 精确算法

对每个实际声明的evidence槽：

1. 按原结构解析task/sourceRef/quote。引用必须存在于本任务获准材料，不能借另一个任务或全仓同名文件。
2. quote为空、类型错误或声明来源未授权，仍报告准确基础错误。未报告证据不强制模型补造。
3. 只沿原声明来源读取已冻结正文/保留projectionSegments。沿用现有Validator的CRLF→LF机械对应，不新增任意空白、裸CR、SQL格式化或片段拼接容错。
4. quote必须在声明来源的一个真实连续保留段出现。删除间隙两边拼成的字符串、另一文件同文、模型压缩SQL空白不算literal。出现次数**至少1**即可证明原文存在；不额外要求模型给出唯一位置。
5. contextBefore/contextAfter按原Schema字符串保存，**不参与新的literal真假判断**；不重写raw、原字符串或旧摘要。程序回取的上下文仍走既有位置见证，不能写回成“模型原来就这样答”。
6. basic报告只表示原句与来源可核。原记录、业务结论、candidate/adoption及历史隔离值不因这项通过自动升级。

必须分清三层：literal可在多个位置成立；`locationStatus`仍可UNIQUE/AMBIGUOUS/NOT_LOCATED；业务是否受原文支持留给模型。现定位器可能在声明来源无唯一命中时查其他获准unit，这是恢复定位，不可替新策略把错误声明的sourceRef认证成正确。`originalDeclaredSourceMatches=false`也不能单独解释成“错源”，歧义可能使它为false。

### 4.3 直接例子与限制

原句`save(entity);`确在获准方法中，模型context写“保存本单据”：新策略可认quote存在，不能要求“保存本单据”也在源文件；仍不知道该代码是否证明模型整条业务主张。

设计阶段真实三锚88槽的只读复算中，87个文字+保留段成立，另1个库存SQL把源码换行/空白压缩后输出，仍不满足逐字quote；不得顺手改成宽松SQL比较。三个槽有重复实际位置，不能以唯一性继续拒绝文字存在。该Python复算本身不是Java通过证明；后续Java新旧策略与来源反例通过证据见第12节，不能合并成全部88槽均已认证。

### 4.4 历史与新策略验证

保存报告重开按原冻结策略重算，旧strict tuple仍拒绝旧不连续context；新策略重算新报告。共享strict helper及旧`OntologyUseCatalogConsumer`、Composition旧引文审定消费者不动。新策略不能给旧raw换标签后冒充当时已通过。相同old prepared/raw的规范报告、指纹、task/artifact ID逐值保持。

## 5．第二轮：完整认证，紧凑出站

### 5.1 一个新输入表示，合并两项材料修订

在普通ALL_MODEL_RECORDS、READ_CHECK_ONLY私有计划选择新增：

`ordinaryInputRepresentation: saved-model-with-native-record-refs`

此字段**已实现并通过正式模拟保存及新JVM验证**。缺省/缺字段严格选择现有expanded材料及三字段records；null、未知值或在不支持路线使用该值必须拒绝。不能按“看到某个字段就猜新版本”。本次不另造memberReviewContract、不改input/answer Schema名称、不复制Loop及展示出口。实施及正式验证通过后，Skill为新整轮生成的ALL计划显式选择该值；旧保存计划按缺字段原行为重开。生产及重开门通过后，Skill当前整轮计划已显式选择该字段，真实E0按此执行。

新选择进入计划准确白名单、私有binding、goal.sourceMap及scope/task身份；`nativePreparation`已有goalsSha256及promptResourceBundleSha256继续绑定整个新目标与资源，不为同一事实再加平行摘要字段。准备、execute查询和新JVM重建都取同一冻结选择。

### 5.2 所有权与双表示

| 内容 | 拥有者／用途 | 约束 |
| --- | --- | --- |
| 原capture、outcome、task/source/prerequisites | 原Reader/Runtime认证 | 不拿公开精简目录补造已丢材料，不恢复无关任务 |
| `savedMaterialsByTask` | 原任务真实出站input，模型表示 | 必须核原input摘要、capture receipt及准确投影规则 |
| `restoredMaterialsByTask` | 原恢复器生成的full basis | 与原validationBasisSha256、task/kind/范围逐值匹配 |
| 已核输入表示选择与guide集合 | Runtime冻结，Composition向Material传递 | 与原source rule准确配对，不能借其他owner的模型表示 |
| 二层`evidenceMaterial` | Material组装出站 | 新表示使用已核saved view；旧表示仍full basis；其余材料保持 |

采用现有`restoreReadingDrivenInput`，不另建压缩器或“更聪明”的源码筛选器。saved view即使较小，也不得脱离完整认证。正文、页面/HTTP/参数、条件、连接、调用候选、完整必要前置和候选歧义保持；不能把首轮问题/输出指令递归塞入二层。

读法按**原冻结投影规则**精确选择：SCOPED_READING使用既有`compact-reading/common.zh.txt`；SCOPED_SHARED_PRIOR_READING还须`shared-prior-reading/common.zh.txt`；未压缩输入保持原规则。不能把仅支持第一个真实样本写成所有共享投影都已支持。未知规则保准确拒绝，不悄悄fallback成错误读法。二层原review说明不变，只加必要机械格式说明，其实际资源集合进入冻结摘要。

**嵌套根及输出义务必须明确：** 原guide的“输入根”、`taskAddresses`、`referencePaths`、`evidencePaths`原指首轮根；二层saved view放在`/evidenceMaterial`。Material在复用guide前加机械作用域声明：这些读法只解释`/evidenceMaterial`，该子树视作guide的输入根，外层records/nativeRef/问题不在解码范围。原guide关于“回答taskRef”的说明仅解释原首轮材料，不是当前二轮输出义务；第二轮回答仍服从本次固定Schema/taskRef。不得改saved view内路径、重写旧guide资源或用首轮业务指令替代此声明。声明及实际完整systemInstructions进入新请求指纹，新增字符单列；共享前置规则必须有实际出站反例，防止路径误指外层。

### 5.3 必须修到真实构造接点

当前`Material.prepareClaimReviewGoals`在返回前已调用`prepareScopedLive("READ",...)`，而Composition随后才加部分sourceMap字段。新模式必须在此调用**之前**到达Material，不能在准备完成后put字段伪称已生效。

最小接口方案：保留原公开重载，默认精确旧行为；在Material同包新增供Composition使用的重载，显式接收已认证outbound材料、表示元数据及本次需要的既有authority。Composition继续控制来源认证，Material只校机械一致与实际请求构造；不发明可由调用者自签的`verified=true`。新mode相关字段不得只作为未消费的冻结装饰。

Runtime的首次准备与`reopenNativeOrdinaryMaterialContext`重建都要同时取得saved/restored两个Map，并走同一Composition入口；不能初次较小、恢复又变回expanded。已核对象只在本次操作借用，公开返回的必要防御副本保留；不全局缓存材料，不新增第三份full basis。

## 6．第二轮：原编号必须能准确回到实体

### 6.1 机械对应表，不是业务答案表

新表示下每条records行严格四字段：

| 字段 | 来源 | 作用 |
| --- | --- | --- |
| `category` | 已认证原生目录 | 原记录类别，不能按业务名称重分 |
| `recordRef` | 已认证全局稳定记录地址 | 本轮问题及回执引用 |
| `nativeRef` | 同一目录中该记录的原task/类别/路径身份 | 准确说明原数组编号指向哪条记录 |
| `value` | 与目录valueSha256一致的原始值 | 模型要读取的实际定义或关系 |

不增加第二份完整实体目录；只在已有行旁保留原nativeRef。保category/recordRef/value逐值及原排序，不拿global hash排序行号冒充原数组位置。按准确typed地址和原task解析引用，不按名称、共表、SQL外键或相似含义配对。

旧模式继续严格三字段，不能静默接受nativeRef；新模式不能缺字段、跨task换地址或同址异值。Material的准确字段白名单同步。合法地址必须复用已认证原response的`completeRecordDirectory`精确成员，不另写`/ontology/...`专用正则：BUSINESS_BINDING记录本来就在`/bindingResults/<escaped-key>/ontology/...`。本批正式CLI模拟已经实际证明漏掉此前缀会挡住合法B记录；源码路径能取到同值也不等于该路径是正式记录。源目录只能证明映射，不判断该实体是否应成为业务端点。

### 6.2 真实例子：程序能说明什么

一个REFERENCE原答的`entities[0]`名为销售订单。它的两条关系文字分别谈零售退货来源、采购退货来源，但from都指向同一`entities/0`。首轮raw、保存outcome、最终JSON完全一致，错选始于模型原答。

当前二层已有三个实体值，按全局recordRef顺序第2/4/8行为明细、泛业务单据、销售订单，却没有原entities/0→第8行这张表。新表示把原nativeRef并列到第8行，READ/CHECK都能准确查到“实际填的是销售订单”。程序**不**据此判两条业务关系一定应该指向哪张单，也不替模型改端点。

若模型拿到准确映射仍支持错误，保留模型误判；不能因此再加“销售订单不能用于采购退货”的程序规则。原例只是复现材料，不能将这些名称/ID写进生产分支。

## 7．冻结、保存、盲核对与独立重开

| 时点 | 新选择必须进入的位置 | 必须认证／保持 |
| --- | --- | --- |
| start准备 | 两处计划解析白名单、标准化声明、Composition/Material实际输入 | 缺省旧行为；已核source view、nativeRef、mode与guide在第一次prepareScopedLive前存在 |
| 指纹/任务 | plan全文、scope/goal/task标识、sourceMap、goals/resource bundle摘要 | 新表示取得新身份，不给现有旧run替换输入或Schema |
| READ和CHECK | 由同一冻结goal准备业务输入 | 相同记录/映射/材料；CHECK不含READ答复；旧PATCH CHECK行为不变 |
| 执行保存 | 原journal、request/input/Schema/raw/outcome | 无答不补UNKNOWN模型答案；保真实诊断；没有CORRECT或采用 |
| 正式五文件 | 原Composition重建原记录与双意见 | NOT_APPLIED、原基数/条件/端点及已采用父结果保持；两答同错也不改业务值 |
| 新JVM重开 | 原冻结选择→重新认证原source/capture→同一两表示恢复/组装→原journal回答 | 重算全输入、映射、读法及五文件；不只相信保存的“已核”标记，不重新调用Provider |

外层五文件/Publisher/ArtifactReader无需预改：现有普通配方承载新增私有选择，公开目录仍原记录和意见。未来真实消费者若拒绝，记录精确字段/拒绝点及最小差额，再决定是否扩大，不能事先“顺便”改发布格式或页面。

## 8．上下文、内存和运行负担

### 8.1 已测离线数值，不冒充生产效果

| 同一真实输入 | 当前实际prompt，UTF-16 | 紧凑视图＋nativeRef离线投影 | 解释 |
| --- | ---: | ---: | --- |
| 22记录容量样本 | 1,050,336 | 939,687 | 原Provider门1,048,576；联合表示预计余108,889，约少10.5% |
| 同样本仅补22行nativeRef | — | 增3,668 | 不能只报压缩收益，不计必要映射成本 |
| 11行地址样本联合新表示 | 原capture另见审计 | 854,043 | 补nativeRef增1,842；原值/顺序/问题不变 |

详见[联合离线审计](../../../.workspace/ordinary-reading-contract-design-20261117/second-material-audit.json)。数值为Python对原捕获的可逆变换，沿用原等长身份标签与当前说明资源，**尚未包含最终新身份/私有元数据和嵌套根声明的全部开销，也未执行新Java消费者**。原容量单独紧凑计算936019未计nativeRef，不能继续当联合最终数。UTF-16、UTF-8、Schema字节、token和模型计费互不等同。

正式验收必须测Refiner实际发出的完整prompt及单列Schema，不能只测内部input或离线JSON。cap不放宽，不截断材料，不因小幅超限开发通用自动分组器。只有仍超限且明确保留必要依赖的有界分组另作差额设计；现旧GENERAL_LINK/R3多raw分组不冒充普通合同已可用。

### 8.2 Java负担

本方案不新增全局扫描、第二棵目录树、祖先cache、采集阶段、模型角色或默认调用次数。现有认证仍会恢复必要basis，因此**没有已证RSS下降百分比**。目标是避免outbound再使用展开表示及不必要整树复制，不减少来源认证。

实施后记录4GiB堆下准备/两份请求构造/正式发布/新进程重开的墙钟、CPU/GC、峰值RSS、读取字节、恢复次数及正文副本。共享Map/节点只在操作内借用，公开可变返回必须防污染。若4GiB不通过，先定位新增副本，不自动加堆。小fixture RSS不能代表整个旧父链性能。

## 9．其他实际发现：分别处理，不把全部问题扩成新机制

| 项 | 实际发现 | 本批处置 |
| --- | --- | --- |
| R1 已知未派发被粗分为UNKNOWN | Refiner已有INPUT_CAPACITY_EXCEEDED＋requestStarted=false＋raw NOT_AVAILABLE的terminal处理，finished/charge/permit已保存；Loop及Composition报告仍依据requestEnded=false推unknown | 是通用报告语义差额，不是预算或Provider根因。本批先准确列旧三种计数；新报告兼容性门独立列计划，未证明前不改旧classifier/旧报告摘要 |
| J1 三入口JDT_QUERY_FAILED | FunctionController#findRoleFunction、LogController#getList、UserBusinessController#checkIsValueExist；日志材料缺后端导致少一个计算任务 | 零模型只读证据包；内部cause未证，不写Log特例、不重跑全采集、不把缺材当Luna错答。缺底层日志就精确报告缺证 |
| F1 前端40请求均未确认 | runtime host/部署映射未确认，36页面上下文及后端技术材料并非全空 | 记录配置/静态能力边界，不拿旧91请求补新40，不扩大本批采集 |
| O1 ALL_MODEL_RECORDS边界 | 十类ontology数组实际记录参与提问；顶层control/unknown/binding等原样保存但未独立提问 | 明示范围；不伪造记录、不暗扩阅读权限，不声称整个空B回答已二审 |
| C1 metadata/FAILED部分查询 | 原typed Store/metadataNode/Codec已解决引用形状；FAILED部分刊物可通过原Reader独立导出 | 已存在且实跑，不再开发第二套转换器/恢复器；当前Skill说明去重 |
| M1 42分歧、18共同未知、2共同反证和新错端点 | 真实模型意见及原答，部分材料缺口另列 | 不作为必须新增公式/业务校验的需求；效果观察须同条件另列 |
| H1 旧公开/历史路线 | 有独立消费者或冻结字节身份，未执行不等于死代码 | 保C05—C07、旧Reader/资源和原答；本次新增整方法物理删除资格为0 |

R1最小可行顺序：先以真实finished/outcome/raw及原指纹证实已知Provider前拒绝，出具独立只读分类，不改旧canonical报告。若产品需要新生产报告替代UNKNOWN，须显式冻结独立**报告**规则，不能借`ordinaryInputRepresentation`偷换状态算法；至少涉及Loop及Composition生成/重开共同认证。缺元数据、真实已启动未结束仍UNKNOWN，不退款、不重试、不重置额度。该条件项不能拖住三项材料整改。

## 10．设计清理与生产范围

本主设计取代当前分散在`reading-driven-output-design`末节及`source-to-final-all-record-review`末两节的三项新方案；那些文档保留已实现职责和简短接续引用。原T0—T5、N0—N7、历史估算/失败/交付不重写；N4全范围门仍未通过。代码台账记录“现在有什么”和“将来改什么”，不以文档完成勾实施项。

已实施并核scope的联合面是**9个已有Java文件＋1个新说明资源**：Q1七owner，Q2/Q3另加Composition/Material。Loop仅R1新报告条件项涉及，作为第10个条件文件，不暗算为三项必改。旧输出提示/compact及shared-prior读法资源复用，禁止改旧字节。具体行号、现状、消费者及测试见[代码台账](../../reviews/ordinary-reading-contract-remediation-ledger.md)。

不删除整个旧设计库，不按一次类加载率决定死代码，不改被SHA绑定的报告原件。当前索引和backlog以本文及新计划为单一入口；Skill只描述已实现命令，未实现的新字段不能放进可直接执行示例。

## 11．端到端推演与验收边界

1. **当前已做的离线推演：** 三锚按原来源/保留段重算literal及旧tuple；容量样本恢复摘要相等，再只替换模型表示并补nativeRef；映射回原raw且核value摘要，删除新增表示可以恢复原capture。这些原离线结果为OFFLINE_MECHANICAL；后继实际Java及正式模拟回执另见本节末，不能用离线数字替代。
2. **生产前消费者门：** 用准确旧prepared/raw调用现Factory/Validator，复现旧报告；同一raw分别用新策略/旧策略验证。用真实11行及22问调用Composition/Material：当前严格三字段应拒绝额外nativeRef；新重载完成后真实READ/CHECK请求应保同源材料及盲性。不能只测常量或手造近似JSON。
3. **正式工程门：** scripted Provider（任何项目远端派发立即失败）走CLI准备/执行、原Publisher/Store五文件、新JVM查询及固定模板导出。保真值与意见，不要求语义正确；两份模拟错误但结构合法也不得触发自动采用。
4. **历史门：** 旧策略、旧三字段、旧输入/报告及真实旧目录重开同值；四修复、三对采用、七事实、两条采购、未证基数、全部原答/来源/账本保持。新规则产生新run，不能修改原FAILED任务补写“通过”。
5. **真实模型效果门另列：** 如后续获准，用受影响scope一次新READ＋一次盲CHECK观察是否可读、是否仍错。不得预填答案；不以模型全部正确作为工程完成门，不因错答开发新语义校验。P0—P3不含真实调用授权；其后用户已明确批准E0从源码真实全链，实际共212次业务调用，其中初批40仅保留历史、最终链172次。后续不能由本文自动取得新额度。

工程通过必须是新旧身份、必要信息、实际出站、保存与独立重开全链成立。业务正确性只按实际模型意见及原文分别陈述，不以程序PASS、literal存在、两答同意或HTML可用代替。

## 12．当前实施与验证回执

主线P0—P3已通过，对应工作区`.workspace/ordinary-reading-contract-implementation-20261117/`：p0-consumers-red、p0-runtime-plan-metadata-red保存直接反例；p1-p2-direct-green保存37项直接GREEN；p3-business-binding-native-red及p3-actual-preparation-cause保存非空B真实地址遗漏；p3-formal-cli-green保存修正后的7项GREEN（含实际Launcher旧/新mode、blocked兄弟、五文件与新JVM）；p3-template-and-data核指定模板原值/资源/CSS；p3-historical-conservation核7706原件；p3-real-old-jvm-reopen核新JAR重开原真实JSON逐字相等。

实际22问prompt939883 UTF16（已含根说明），旧1050336；这是工程fixture，不当成全系统降幅或Luna改善。真实新root的76份当前首轮全部为新Luna/low/default回答，96份二层回答全部真实终态，0未知启动；预算及运行范围由正式Store和typed checkpoint认证。48组均完成，不再沿用旧17批的22缺答标签。两类数据也不能混为一谈：7706旧原件保持不变，不表示608条新识别已复现所有旧业务修复；采购某同用途LOCAL原来10条、本轮全空，相关页面和Controller确实交付，需在效果对比中明确报告，不能因工程通过宣布无退化。

新正式JSON、覆盖表、Markdown和固定模板HTML均由31—34准确新JVM CLI导出；HTML608原值/意见与JSON相等，两层非数据字节与指定资源完全相同。首轮合同仍保CONTRACT_INVALID；二层完成状态为FINISHED、contract=true、CANDIDATE_UNREVIEWED、WITHHELD、NOT_APPLIED，不自动升级业务准入。实际来源/原答/意见的逐值核对、三域对比与性能分别留在新root的audit和metrics。

## 13．真实消费者暴露的授权字段交接差额

本项是通用配置运输错误，不是模型业务错答、证据缺失或新增预算框架。暴露本项差额时，初批LOCAL40份已完成、新joint尚未派发。预算外层8与用户6的硬并发要求不一致，现有campaign已准确生成1950/6后继段并封父段；旧limits、40次历史与原答保持。不能仅凭执行池6忽略终态未知的物理请求。

### 13.1 已证因果链

1. 新普通材料拥有者输入准确声明`ontology.readingCampaign`，且不需要`frontendDependencyManifest`；这两个字段没有技术上的依赖关系。
2. `normalizeNativeMaterialConfiguration`重组已认证技术输入时，只有存在前端依赖声明才复制campaign。因此本例的`normalizedConfig.ontology`丢失该字段。
3. `prepareScoped`较早已捕获同一准确campaign，并写入冻结顶层`readingCampaign`；共享材料格式也已选定。
4. 既有冻结校验根据normalizedConfig判断是否为授权分支。嵌套字段缺失使其按非授权字段集合核验，拒绝顶层campaign。
5. 实际零Provider探针复现准确首抛：`requireFields`→`validateFrozenSourceBoundFirstLayerValidation:14116`→`prepareScoped:11875`。证据是新root的`operational/scoped-start-probe.stderr`；不能只凭静态API存在宣称可用。20正式准备失败及探针均没有派发模型。

### 13.2 最小修正、影响及验证

- 仅在已有`OntologyConfiguredRuntime.normalizeNativeMaterialConfiguration`内，把campaign的防御复制移出`if (declared)`；frontendDependencyManifest仍按原条件复制。此前已认证的授权原值不改，不增加字段、权限、Schema、Provider、Store或发布格式。
- 没有campaign的旧输入结果保持；原有前端声明加campaign的输入结果保持；新普通材料拥有者没有前端声明但有合法campaign时，嵌套与冻结顶层必须一致。未知字段、错误source/entry/journal/snapshot及新增授权仍由原严格校验拒绝，不删除冻结相等门。
- campaign只在程序私有配置中传递，设计上不进入模型材料。实际候选构建须捕获请求验证正文、提示及Schema没有因此增加，不能仅以代码推测代替。开销仅为既有小授权对象的一份防御副本，不改正文共享、读取粒度或证据采集；不承诺未经实测的百分比收益。
- 先做真实normalizer正反例RED→GREEN，再以同一实际材料运行零Provider全准备及旧结果独立读取。原JAR与声明保留；生产源码的这处修复必然产生新JAR，不能冒充原单构建验收。
- 不同时放宽first/joint预算全等。若采用新构建续接，保持两个正式首轮检查点都来自同一个1950/6子段；初批40份保留历史，后继40份须真实生成并全计账，不挑选最好答案。若严格坚持整轮原JAR，则当前派发被阻断，不能通过改旧字节或伪造前端依赖声明绕过。

该差额已取得实际RED：同材料完整准备首抛14116，三个直接unit中无前端声明的campaign丢失断言失败，另外两个旧分支通过。用户已明确批准最小新固定构建续接，允许记录两个构建阶段；现仅移动Runtime中的campaign防御复制位置。候选正式构建和6项定向检查已通过，1870个JAR条目仅Runtime.class不同。新构建先重开旧LOCAL一条、实际零模型prepare通过，再在同child6真实生成40LOCAL＋36联合＋96二层，共172次，全部终态。初批40次及原JAR保留不选入后继；不回填为整轮单构建。USER完整explicit输入仅是未实跑备选，不作为另一条生产实施路线。
