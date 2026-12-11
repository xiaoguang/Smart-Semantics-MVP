# 第二层阅读与纠正：程序和模型的职责边界

状态：设计原文已清理；生产实施仍停止。本次不修改代码、Schema、原件、状态或已采用决定。以下当前目标取代旧“错一类再补一个修订/核对合同”的路线；后文各旧版本只读认证历史产物，不授权恢复旧计划。

## 当前目标：准确交材料，允许模型读错

程序准确组织首轮原答、必要源码、调用/实参/条件、所引用的完整定义和已有明确决定。第二轮模型阅读这些实际内容，判断有哪些本体、关系及各自条件，哪些指标/维度/规则及其声明作用对象，可以提出不同意见、修订建议、未识别或未知。程序不自动CORRECT，也不因这些意见启动新的语义采用或全记录准入流程。不得预定实体类别、唯一父对象、关系条数、公式、数量、方向或必须得到ACCEPT。

模型核对也可能错。原答错误、复核错误和分歧均可保存并准确展示；保存成功不等于业务正确。新模型结果和意见可忠实保存并正式发布；这不表示已核真值，也不因语义未全对阻止链路结束。模型失败不自动证明框架缺功能，也不自动生成补文、重读、纠正、依赖审阅或生产任务。允许在明确范围和预算内缩小材料、改善粒度/提示或增加阅读，并保留原失败，不承诺读对。

## 当前输入、处理、模型判断与交接

| 步骤 | 输入 | 程序处理 | 模型判断与输出 | 保存/下一消费者 |
| --- | --- | --- | --- | --- |
| 首轮交接 | 已存准确证据及真实来源 | 按现有寻址和权限取材料，保调用/条件/实参及必要完整定义 | 识别本体、关系、指标/维度/规则及作用对象，允许为空或未知 | 原请求、原答、引用及原状态完整保存 |
| 第二轮精读 | 首轮原答、必要原文、实际引用定义、已有决定 | 准确回取引用，不用业务规则改写内容；可有界分组但保必要语境 | 用通用阅读意见说明实际已读范围、支持/不同意/未知及理由；可提出有据修订 | 意见与原答分别保存；不复制多套全记录与字段接受台账 |
| 保存/显示 | 实际回答、明确已接受决定 | 只核可解析结构、实际键/引用存在、来源/权限、前像和忠实保存；可机械投影准确已接受决定 | 程序不替模型判断业务真假，也不由两答一致升级“已核正确” | 原始/新意见/已接受范围/未决分别可读，再交下一轮必要材料 |

实际新入口和既有通用识别/阅读意见合同的具体接线由根实施设计确定；本文不创立新协议、状态框架、公共Agent或文件集合。任何意见接受仅指其明确范围，未知不能变成新任务，部分采用不能冒充整对象已审。

## 必须撤出新路径的机制及真实消费者

下表是设计要求撤出的代码行为；**代码尚未移除**。不是删除历史合同、旧原答或已采用决定的授权。

| 机制 | 为什么撤出新路径 | 未移除的消费者/后续代码清理责任 |
| --- | --- | --- |
| `recordReview`、全部`semanticChecks`及全部`knownIssueDispositions=RESOLVED`共同否决每个atom | 把局部意见强行变成整记录全对，产生重复且冲突的业务台账 | `OntologyRefinementMaterial.scopedLiveV2ReviewIssues`、`nativeMemberRecordReviewResults`及相关回答Schema/提示；Loop和Composition的消费也要同步清理 |
| 递归要求typed引用、from/to/owner的整记录均`EFFECTIVE` | 关系读取被无关行为/属性绑住，并自动扩大任务 | `OntologyReviewedComposition.projectIssueGuidedMembership`、`collectNativeRepairDependencies`及整值投影消费者；保准确引用解析，不保语义资格递归 |
| 8种native修订合同×9种current-validation策略的增长路线 | 为每类错答叠专用Schema、提示、Issue重核和接受策略，不能收敛 | `OntologyRecordCorrectionPolicy.reopenNativeRepair`；Material策略谓词/prepare/回读；Composition Goal/采用；Runtime冻结/再生；旧Reader严格分派仅为历史 |
| COMPLETE/空stageRefs触发summary专修 | 程序用阶段形状替代业务阅读并产生新任务 | `currentSummaryDiagnostics`、`mechanicalSummaryIssueDispositions`、`reviewedNativeSummaryRevision`、`completeNativeRevision`及summary Policy/提示 |
| 只改direction且仅cardinality未决的专门slice例外 | 用字段组合决定何种业务拒绝可绕过，后续错误又需另一例外 | `sourceDirectionSlice`及累计入口；既有已接受决定保留，未通过的方向意见不自动采用 |
| UI_CURRENT+callState+单operand专门组合 | 把一份模型错答升级为四owner、专属权限/结构槽/候选规则 | Policy两种local-call-state标识，Material、Composition `withLocalCallStateRepairContract`/诊断及Runtime selector；详见15.8 |

旧8合同准确标识：`ontology-native-record-repair-policy`、`ontology-native-record-repair-with-source-operands`、`ontology-native-record-repair-with-source-expressions`、`ontology-native-record-repair-with-summary-completeness`、`ontology-native-record-repair-with-expression-and-known-issues`、`ontology-native-source-direction-repair-policy`、`ontology-native-record-repair-with-local-call-state`、`ontology-native-record-repair-with-local-call-state-and-source-operand`。

旧9策略准确标识：`evidence-and-references`、`reference-closed-claim-checks`、`source-compared-actual-use`、`mechanically-grounded-actual-use`、`record-specific-actual-use`、`schema-scoped-actual-use`、`citation-grounded-actual-use`、`citation-location-and-business-support`、`program-located-citation-support`。这些字符串不是新的支持矩阵；只登记当前仍存在的历史分派，不能再扩组合。

## 保留与历史只读的边界

保留寻址、原文回取、准确引用及来源认证、权限/前像、原始请求/raw/解析答保存、已占用次数和失败记录。保留已明确接受决定的确定性投影，不让调用者自填verified。保留模型意见本身，包括错误或拒绝；“有无识别/关联/声明作用对象”可以由实际结构报告，不能进一步裁定其应为哪种业务答案。

下面保留真实实验、旧合同来源和已采用决定，以便准确解释和重开历史产物。旧专用合同只在这个范围使用，不进入新阅读或新结果；尚未完成的旧路线没有因本次清理变成必做任务。新代码迁出尚未实施，真实新生成、保存/第二轮交接的验证也未在本次运行。

## 五、一条真实错误的零模型推演：收款客户端点

> 历史只读：本节记录旧版本的实现、原决定或当时未完成的设计。旧合同只用于认证其原产物；其中旧实施目标、校验门和调用安排不再约束新阅读，不据此继续接线。

本例选财务而非库存，使用既有Luna原答，不手工写业务后像。

**原始错误。** “收款主表归属客户”关系的carrier是organId，但结构终点指向结算账户。原请求中的页面L25—34为客户/organId/cusList，L107—116为收款账户/accountId/accountList；两种角色的关键区分材料已经存在。

**真实纠正。** 原Luna第三次纠正仅提出`/toEntityRef`改为准确客户地址，并替换`/evidence/0`。没有修改其他业务字段。

**真实独立核对。** 另一次Luna请求检查了实际提案，明确认定organId是客户归属字段，接受这两处修改。原CHECK的recordReview为空，不能解释为它完成了后来的全记录审阅。

**真实采用与本次推演。** 正式目录中存在ADOPTED修订。本次只读推演从真实raw提取PATCH，按原Policy的端点映射、连续源码回取及前像约束重建：

- 前像摘要为`6bb3744502411e5e2c2a5ca5bc8d8be5ca100d9caffb71d640b01bb2bd674f5c`。
- 后像摘要为`4911954e6ea25218a79c6bea7539a33bb1b2be601d7357d57fad4650ba6c709d`，与当前正式原生值完全相同。
- 仅端点和一个引文改变，其余11个顶层字段逐值相同。
- CORRECT与CHECK的必要上下文逐值一致，两个raw均与保存response一致，CHECK审的正是该实际提案。

本轮推演是读取文件并复核确定性变换，没有执行Java生产方法或新模型调用。证据为[真实原答推演回执](../../../.workspace/second-layer-thin-redesign-readonly-20261111/finance-existing-answer-trace.json)，含原件绝对路径、SHA、原核对内容及逐项检查。

**能证明：** 既有证据下，一次定向纠正和一次独立核对曾实际修好这个客户端点并正式采用。这不是手工补答案。

**不能证明：** 客户/收款对象全部内容已审、关系所有字段均正确，或本次新设计已经生产贯通。当前关系仍被端点整记录资格挡在有效集合之外；这是当前消费者规则的实物，并不否定端点修订已采用，也不能单靠本次回放证明应无条件取消所有依赖门。

新方案的目标是保留这份真实有限修复，不再为该结论先审无关对象行为；尚无覆盖的新结论不能借它自动采用。

## 六、跨业务反证，防止只针对财务成立

> 历史只读：本节记录旧版本的实现、原决定或当时未完成的设计。旧合同只用于认证其原产物；其中旧实施目标、校验门和调用安排不再约束新阅读，不据此继续接线。

以下是当时设计的业务反例与未通过边界，仅解释原结果；不转成新程序的预期答案矩阵，也不要求针对每例增写语义校验。

- 采购：同一请求内候选地址可解析但实际是供应商；地址存在不能让订单来源关系通过。诊断误称商品也不能覆盖实际定义。
- 退货：两端指同一个混合对象，改引文不能算边界修复；需要读取明确两个身份及各自角色。若原有限PATCH不能表达，则准确报告不支持的修改，而不是先扩整套执行器。
- 计算：引用已有金额仍不能作单价；核对必须读实际组成。币种未知只有在阻断当前声称的计算时才是硬阻断。
- 条件：查询筛选不能替代保存校验；不因conditions为空就宣称无过滤，也不因此要求把整个SQL重抄进所有对象。
- 非本系统反例：员工参与两个项目不能被强制唯一父；设备两个查看入口不能复制身份；账户币种未证不能自动推可换算。这些场景不使用管伊佳ID或名称规则。

## 七、方法门、生产接线与影响边界

> 历史只读：本节记录旧版本的实现、原决定或当时未完成的设计。旧合同只用于认证其原产物；其中旧实施目标、校验门和调用安排不再约束新阅读，不据此继续接线。

### 先验证方法

当时完成了真实旧正例追踪与代码审查，并以一个真实目标作为定向纠正方法门。该历史安排不再要求新阅读先CORRECT、独立CHECK和证明业务修好才能保存/结束；原方法成功与失败仍按各自原答报告。新路线只做获准范围内普通READ及第二轮意见，不为追求成功继续加合同。

采购已完成一次四调用的提示单因素对照：原输入和Schema不变，A原提示、B仅补对象引用的一致性说明，各两次；B两份仍产生矛盾，三个非空新关系全部选中对象与实际引用不一致，四份均Schema合法。该有限方案未通过，不据此继续接生产。不能固定相信别名再覆盖完整引用，因为一份B的别名也错；单次选择合同本轮未测试，不能宣布已证明有效。实际证据和边界见[采购提示与Schema对照](../../reviews/procurement-prompt-schema-minimal-contrast-20261111.md)。没有新采用，原暂停状态保持。

随后已授权的[单次选择最小对照](../../reviews/procurement-single-selection-minimal-contrast-20261111.md)新增两次真实读取，使用现有格式生产者和引用解析器。一次未答并误称输入缺候选定义；一次两端选对、程序引用一致，但字段引用与业务承接方向混用。只关闭该非空样本的机械映射检查，不关闭业务修复或生产迁入门；不重复编号已消除不能推出对象选择、方向及完整含义正确。没有采用新答，不为此启动全面材料、纠正或展示整改。

现有程序回取须在实验实际复用，而非继续要求模型重抄quote和文件编号。[行范围后继实验](../../reviews/procurement-line-evidence-review-experiment-20261111.md)已通过正式JAR方法调用证实该分工：模型只返回受限代码单元和包内起止行，程序回取连续原文、文件绑定与物理位置；不新增源码或跨段拼接。真实首组的13段字面回取、限定业务判断及原关系角色保持通过，选段支持理由仍不完整，因此该组失败、五组重复未启动。此失败保持，不被后继成功覆盖。后续获准的程序预先定位方法已完成六组，见第八节；两者不是同一冻结输入。回取成功不能强制语义接受；不看READ的盲核对也不能认证READ的逐项选段。

类型和方向约定的[六次对照](../../reviews/procurement-relation-direction-minimal-contrast-20261111.md)也未得到完整一致关系。用户已批准[角色事实薄实验](../../../docs/plans/procurement-relation-role-facts-thin-experiment.md)：分开引用与承接，模型每个事实只选择一次角色，程序据此生成表达；先一读一核，通过后再重复五组，最多十二次。角色及字段的源码正确性必须另核，不把程序生成表达的一致性当作识别成功。本次授权及后继预算单独留存，实验不修改生产，也不恢复原计划。

中性正反例可以补合同反例，不能代替这个真实目标。方法门未通过，不扩展Publisher、预算继任、恢复或HTML。拿不准时先根因诊断；不因已投入代码而继续接线。

### 方法通过后才冻结最小生产差异

原设计曾预列Material、Loop、Composition、Runtime及Policy/Publisher/Reader的有限采用改造。该当前实施义务已撤下，不再以模型纠正方法是否读对作为继续建设语义采用分支的触发器。

已实现的定位、同版本定义交付及其保存/读取保留；尚未迁入的旧字段接受、资格凭据、组合策略和整记录解除方案不自动继承为新任务。根代码设计只确定普通READ、第二轮意见的必要准备/保存/读取接点，不新建Patch或业务采用框架。

### 上下文、内存与结果保护

当前财务原请求为233,838B，含6条上下文记录、198个源码单元；这只是已保存基线，不是所有材料都必要的证明，也不是本轮重新精简证据的授权。

新方案不扩大源码或首轮材料。目标、引用定义及正文只呈现一次；程序认证登记留程序侧。模型不再复制完整机械问题台账或多份整记录结论。尚无新实现，不能给出上下文或RSS下降百分比。

Java只处理选定目标及其必要上下文，不恢复全量父链或全批任务。正式来源认证保留，同次复用已核绑定，新进程重新核验。未来实测前不能宣称内存目标已过。

四条修复、三对采用、七条事实及全部原答、来源、失败和历史额度保持；局部采用不能删除其他错误，也不能把候选变成NO_LINK。生产化后逐值比较非目标结果，数据正确性先于展示。

## 八、已有结论的程序定位复核

> 历史只读：本节记录旧版本的实现、原决定或当时未完成的设计。旧合同只用于认证其原产物；其中旧实施目标、校验门和调用安排不再约束新阅读，不据此继续接线。

生产规范以[程序定位已有依据详细设计](program-located-existing-claim-review.md)为准，[四类代码差距](../../reviews/program-located-existing-claim-code-gap.md)及[最薄实施验收计划](../../plans/program-located-existing-claim-review-implementation.md)配套。该子计划属于原父计划，未恢复原整批或关闭旧纠正任务。

[六组实验](../../reviews/procurement-program-located-review-experiment-20261111.md)已证明：对既有关系和明确范围的定义对应，程序恢复已有原句／位置并保留上下文后，十二份新Luna回答均作出与源码一致的限定判断，且角色保持。仅复核已有事实，不要求模型重新填写同一批行号，不预填业务答案。

生产迁入必须保留三种不同结果：程序的物理位置核验、两份模型的业务意见、已有机制下的正式采用。首批只保存有界复核回执，不由AGREED自动改业务值、整对象资格或全局判同。新PATCH核对继续读取实际修改，不能被盲核对替代。

原程序定位协议的四类有限接线、隔离发布/新JVM重开与旧件守恒已通过，其迁入验收为零新增模型。后继真实错端点门曾失败，端点说明表示及定义交付分离又分别完成有限方法验证，不能合称整套业务纠正已完成。新的[定义交付生产规范](definition-delivery-and-business-unknowns-design.md)要求已知准确原定义先程序回取、模型判断语义、真实菜单选择与未知分离；新协议的四类接线及正式重开已通过本轮30个唯一直接检查，四次真实Luna又取得限定错端点检测/正确关系支持，不计全体自由语义或业务纠正通过，未复用旧17项检查关门。

## 旧方案当时的完成边界

> 历史只读：本节记录旧版本的实现、原决定或当时未完成的设计。旧合同只用于认证其原产物；其中旧实施目标、校验门和调用安排不再约束新阅读，不据此继续接线。

已完成：代码取舍审查、真实财务原答前后像推演、独立核对/采用链原件核验、已有结论程序定位的六组方法实验及四类有限工程迁入、定义交付/菜单/同版本回取的后继方法验证及生产规范。各项实际范围与证据由拥有设计维护。

未完成且未宣称完成：新采用语义的生产实现及其余业务修复/全系统正确性。定义交付协议的工程迁入、四次真实Luna限定正反例及正式发布重开已通过；原错误未改，坏例附带方向建议未一致。原定位协议真实错端点失败与后继方法通过分别保留；不把已有工程重新列成待做，也不把新实验当生产已具备。原整记录设计不按现状继续扩大实施，所有方法成功只覆盖各自实际范围。

## 九、实填错端点到真实纠正：分开引用角色与业务承接

> 历史只读：本节记录旧版本的实现、原决定或当时未完成的设计。旧合同只用于认证其原产物；其中旧实施目标、校验门和调用安排不再约束新阅读，不据此继续接线。

**状态：G0/G1零模型核查通过，获准的一次真实纠正及一次实际后像CHECK已完成；核心角色通过，整后像未通过，未生产接线或采用。** 本节继续原纠正设计；不覆盖已完成的定义交付六步，也不据其四次只读回答宣称新后像已存在。[本次逐字段原件核查](../../../.workspace/relation-role-correction-design-20261112/input-answer-consumer-trace.json)与[后继验证计划](../../plans/relation-role-correction-and-adoption-validation.md)分别保存事实及未来通过条件。

### 9.1 本次方向分歧能证明到哪里

实际835cc…记录的同一前像含有以下内容，并非模型没有收到订单定义：

| 实际输入位置 | 原值 | 表达的方向或问题 |
| --- | --- | --- |
| businessName | 采购订单作为采购入库来源单据 | 用订单为来源、入库为承接用途来命名 |
| relationKind | REFERENCE | 当前记录登记为引用关系 |
| meaning | 采购入库通过link_number引用采购订单number | 字段在入库，引用订单编号 |
| carrier | link_number；context为采购入库主表 | 已有持有字段的业务上下文 |
| fromEntityRef / toEntityRef | 供应商 / 采购入库单 | 实填起点不是文字中的订单，两端也不按字段引用角色排列 |
| cardinality.from.scope / to.scope | 采购订单 / 采购入库单 | 又沿用了来源到承接的命名次序，不能随便换端点后宣称整条一致 |

READ和盲CHECK都返回CONTRADICTED并指出供应商错端点。READ在businessUnknowns中建议“起点应为采购订单”，CHECK理由按“采购入库单引用采购订单”解释。前者建议与输入的来源单据命名次序相同，后者与输入的字段引用含义相同；这是可核的文本对应，**不是已经证明模型内部究竟因哪句产生该建议**。

原件：[实际READ请求及捕获](../../../.workspace/definition-delivery-production-migration-20261112/real/bad/actual-calls/read/outcome.json)、[READ原答](../../../.workspace/definition-delivery-production-migration-20261112/real/bad/actual-calls/read/raw-response.txt)、[盲CHECK原答](../../../.workspace/definition-delivery-production-migration-20261112/real/bad/actual-calls/check/raw-response.txt)。合同与消费接点为[Material.prepareProgramMaterialRequest](/Users/yexiaoguang/Documents/ErpMock/ontology-from-source/src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyRefinementMaterial.java:946)和[Composition.existingClaimReceipts](/Users/yexiaoguang/Documents/ErpMock/ontology-from-source/src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyReviewedComposition.java:1915)。

已证的任务边界是：本次只问旧记录是否成立，不生成修改。真实Schema只接conclusion/reason/materialRequests/businessUnknowns，没有可采用的角色或PATCH；提示也明确“不生成关系后像”。Composition.existingClaimReceipts仅比较conclusion生成AGREED，并始终NOT_APPLIED。两份CONTRADICTED一致，没有证明两份附带改法一致。这是只读合同的准确行为，不能把它改成同意即采用。

本次输入已有EXISTING_RELATION_REFERENCE和REFERENCE，不能说完全没有类型提示。更早的六次真实对照还证明，追加明确方向说明仍能被模型填反。因此本方案不把所有错答归因于一句提示缺失，也不继续追加提示、补采源码或扩大包。模型最初漏核的心理原因和新纠正能否稳定成功仍未证明。

### 9.2 两种事实分别认定

| 事实 | 通用角色及方向约定 | 本例的通俗说明 | 不能自动推出 |
| --- | --- | --- | --- |
| 字段引用 | 持有引用字段的对象 → 被字段引用的对象 | 入库单保存关联订单编号，按该编号找订单 | 数据库外键、编号全局唯一、一对一或实际完成入库 |
| 业务承接 | 提供业务输入的用途 → 使用该输入办理后续业务的用途 | 订单可作为入库的来源单据 | 实际写入已发生、审批必经、状态回写或同一字段反向引用 |

两个方向可以相反，不能共用一份未说明含义的from/to。首轮合同已经分别有reference和handoff，本轮不增加第三层或重做第一层。当前准确目标登记为REFERENCE，且carrier/meaning描述字段引用；新纠正只修这个引用事实。若模型认为类型本身没有依据，返回不支持/未决，不被强迫选一个方向。业务承接保留原有独立事实或候选，不塞进此次引用修订，也不借这次改动自动发布一条新承接关系。

### 9.3 最小纠正单元：一个引用事实，不是只换一个编号

旧角色实验用一份字段持有对象/被引用对象选择，由程序机械展开端点及字段方向；一次选择消除了重复填址的构造矛盾，但不证明选对角色。原始角色回答、实际展开changes和独立核对保持原件，后继已接受的FIELD_REFERENCE_CORE只在原范围重建。

撤下因一次端点修改继续签发 cardinality/limitations 权限、规定一组必要业务字段必须原子修好的当前目标。旧角色、方向、范围和数量意见仍分别保留；程序不为新关系选择角色，也不由字段变化推定需要改哪些业务值。新普通READ和第二轮意见可以报告不一致或未知，不自动进入旧CORRECT→CHECK→采用循环。

### 9.4 独立核对必须核这份修订

本次盲CHECK复核旧记录，不能认证未来尚不存在的修改。纠正后复用原CORRECT→CHECK分支：新的独立请求读取**当前前像、程序合成的实际后像、准确差异、同源材料和同一方向约定**。独立指另一次真实请求，不是故意隐藏要核的提案。

核对只需回答本条修订是否有据：实际字段持有者是谁、被引用对象是谁、字段与角色是否吻合、名称/方向/附带范围是否一致；以及是否还有影响本次结论的具体缺项。复用现有atomicReviews与有限问题，避免再造多套同义台账。保留语义REJECT/NEEDS_SOURCE；不得因为地址存在、引文有效或两答相同而强制ACCEPT。

### 9.5 受保护采用与最小生产差额

新CORRECT及CHECK先成为保存候选。现有native采用器重核准确前像、角色到引用的展开、权限、来源、真实raw、实际提案/后像及独立接受，只安装已接受的这一次修订；发布和Reader重开复用同一计算。来源身份、关系ID和非目标兄弟保持；旧错值及旧复核意见从历史可查。改成与另一条关系相同端点，不构成SAME或自动消重依据，也不删除正确例。

本轮只读CONTRADICTED不能直接送入adoptSavedPatch。后者是另一种旧current-record PATCH协议，要求PATCH候选及专用接受记录；本题应复用native修订链，不能为图方便混用收据。

| 既有职责 | 方法通过后可能需要的最小改动 |
| --- | --- |
| OntologyRefinementMaterial | 明确字段引用的角色合同及一次展开；针对实际后像的有限CHECK，同步准备与恢复；原盲复核不变 |
| OntologyRecordCorrectionPolicy | 本目标必要角色/基数/限制字段的有限类型和权限，不开放任意路径；已有前像/菜单/锁定字段保护保持 |
| OntologyRecordCorrectionLoop | 复用CORRECT及看提案的CHECK；只传本次必要问题，不再要求新盲READ取得同一问题单 |
| OntologyReviewedComposition | 准确签发本题有限权限，认证角色展开和采用；CHECK与采用/重开用同一审阅单位，不让整对象无关未审统一否决 |
| OntologyConfiguredRuntime | 复用现有native准备/执行/查询分派，冻结新合同、范围和原预算，不新建调度体系 |

这五个职责是候选差额，不是已承诺五文件改完必过。Publisher/Store/Reader保持现有五文件及重建入口，只有先行形状探针证明不能消费时才提交准确额外缺口。方法门前不做生产接线。没有证据采集、首轮Schema、全局身份判同或HTML修改。

### 9.6 验证顺序和通过边界

先零模型核合同/权限及正确兄弟，再在单条真实835cc…目标上做一次Luna纠正和一次读取实际后像的独立CHECK。通过业务方法门后才薄迁入生产，并经正式发布、新JVM重开核当前值和全部来源。不得用d529…正确关系替代坏目标，也不让旧四次只读回答冒充新纠正。

后续方法门获用户明确批准2次启动，已实际执行并终态。派发前原Store认证了稳定目标前三轮和已登记但未使用的追加轮，纠正占用原第4轮；两次启动共用准确后继授权，未换协议重置历史。第4轮和本次2额度现在均已使用，不得再次当作可用。没有失败自动重试。

程序可保证引用忠实于选择、范围和来源一致；真实Luna仍须证明角色选对、字段有据及核对能拒绝错误。两次通过不能证明全系统稳定，失败保留实际原答后先诊断，不叠提示或展开下游。

新合同只调整角色表示和有限修订权限，不增加源码正文或第二层历史。实际出站字节须逐字段对照，必要材料不删、原定义不重复嵌套；Java只处理单目标后像和小映射，不加堆、不缓存祖先大树。旧父首次认证数分钟/数GiB的成本仍单列，本设计不能宣布解决。四修复、三对采用、七事实、原答来源及旧账本全部守恒。


## 十、真实角色纠正实验后的当前边界

> 历史只读：本节记录旧版本的实现、原决定或当时未完成的设计。旧合同只用于认证其原产物；其中旧实施目标、校验门和调用安排不再约束新阅读，不据此继续接线。

[本次交付](../../reviews/relation-role-correction-trial-20261112.md)证明：实际835cc…错误记录已有一份真实Luna角色修订，从供应商/入库改为本用途入库CURRENT/订单PARTICIPANT；程序按同一次选择生成一致表达。针对这份实际后像的独立Luna给了ACCEPT。两次调用及整个后像保留，没有采用，也不以该ACCEPT称整记录正确。

### 10.1 方法通过部分与未通过部分

准确角色及引用字段有原文支持；新增holder.maximum=KNOWN 1却没有完整计数口径。实际输出格式只分holder/referenced，没有明确固定谁、数谁、计数对象是选择记录/编号/查询实体及适用路径。B1565取选中行第一个并发出编号，B1569实际接收，支持该选择器的单条来源；B1569亦明确订单可多次入库。B1635/B1637有应用层编号重复校验，不能说完全没有唯一性保护，但仍不能自动升级所有路径的全局唯一。

因此本次并未确认实际发生多匹配，数量1不能一概判为真实错误；它的声明范围没有闭合，CHECK整体接受过宽。角色修正有据不被撤回，整后像门保持未通过，不修改原验收标准收口。Sol/ultra诊断的事实经主执行者实际原文复核，不把诊断原句直接当业务事实。

### 10.2 最薄后继设计，不实施

“派发前核清连带影响”不等于“让模型重填所有连带字段”。端点修订一期只要求本结论的角色、引用字段及必要说明；不强制重新判断两侧基数。未审旧数量继续保持原件/候选，不能因为新端点已核就把它的旧scope或新增1带入有效事实。

正式采用须准确表达已接受的引用角色面向与未接受的数量面向。若现有消费者不能无歧义保存这种边界，方法结果留候选，先固定准确差额；不手动把KNOWN改UNKNOWN，不删掉不利字段后宣称整个后像已过，也不重新审两个对象全部行为。确需修数量时才把固定端、计数端、对象粒度及执行范围列成一个明确问题；这不是给本次请求事后追加解释。

该边界只在修订、核对和采用消费者处校准，不扩证据采集、首轮Schema、全量重读、预算框架或HTML。本轮不再调用Luna验证此后继建议，不将设计调整写成已经迁入或已被真实验证。

## 十一、只采用已核引用核心，未证数量独立保留

> 历史只读：本节记录旧版本的实现、原决定或当时未完成的设计。旧合同只用于认证其原产物；其中旧实施目标、校验门和调用安排不再约束新阅读，不据此继续接线。

**状态：本节有限采用已实现，真实来源认证、正式发布、新JVM重开及查询通过。** 新增项目模型调用为0；准确运行、五文件和守恒证据见[生产交付](../../reviews/scoped-reference-core-adoption-production-delivery-20261112.md)。本节是第十节的有限采用细化，由[后继验证计划](../../plans/scoped-reference-core-adoption-validation.md)跟踪；旧G2整后像未过及全部失败事实保持，不将分项采用升级为整记录通过。

### 11.1 目标与已有实现差距

目标是让正式结果准确回答：这条记录的字段持有者、被引用对象及引用方向已采用，但基数尚未采用。原始回答、含KNOWN 1的完整候选及旧错误不能被删除或改成UNKNOWN。

可选做法及取舍：

| 做法 | 取舍 |
| --- | --- |
| 直接应用全部六字段或给整记录EFFECTIVE | 不采用。会将未证数量一起放入有效结果。 |
| 换端点、保留旧cardinality并只在说明里提醒 | 不采用。旧数量scope按旧角色排列，消费者仍可能错读。 |
| 对同一recordRef另存明确的已采用引用核心，原数量保候选 | 本设计选择。不编新业务值，不强行把整份原生记录升级为已审。 |

原真实目录由`recordPool`、`effectiveMembership`和`candidateMembership`表达整记录状态。`projectNativeRepairSession`应用一整份changes，`projectIssueGuidedMembership`再用整条后像摘要和整记录核对判定有效。这些旧分支保持原合同；新分支通过`acceptedReferenceCores`及`candidateSourceIndex`独立表达分项采用，不给旧member改状态。旧`adoptSavedPatch`另有完整PATCH及接受格式，也不直接消费本次roles原答。

### 11.2 接受单位：一个封闭的FIELD_REFERENCE_CORE

一个核心必须同时包含：准确目标recordRef、冻结用途范围、字段持有者的具体引用、被引用对象的具体引用、原承载字段及持有者指向被引用者的方向。两端和方向不可拆开独立接受；名称/含义若需展示，只使用本次实际程序展开的同一角色表达。

本例只能从真实纠正`roles.fieldHolderKey`和`roles.referencedEntityKey`查回原entity-menu及完整定义，核值摘要和准确task/category/path。字段取CHECK实际后像中未变的carrier，不能从中文名称猜一条连接。来源定义只是本次身份上下文，不升级该对象全部属性和行为；不判另一用途的同名对象全局相同。

本例拟接受的是“采购入库持有link_number并引用订单”的字段方向，不是把“订单先发生、入库后发生”的业务承接方向混进同一字段。通用规则按关系类型及角色生成表达，框架不含采购名称/ID分支。真实依据分别见[纠正原答](../../../.workspace/relation-role-correction-trial-20261112/roles/correct/raw-response.txt)、[核对原答](../../../.workspace/relation-role-correction-trial-20261112/roles/check/raw-response.txt)、[核对实际所见后像](../../../.workspace/relation-role-correction-trial-20261112/proposed-after.json)及[原文独立回查](../../../.workspace/relation-role-correction-trial-20261112/sol-claims-independent-source-check.json)。这些文件仍是原件，不是本轮生成的新接受记录。

若端点定义在当前父中仅经历已有正式采用的引文修复，不能因完整摘要变化就判身份失效。原捕获定义仍绑定原SHA；当前定义须由已认证父中的准确ADOPTED修改记录证明连续性：前后SHA、既有引用槽、只涉及类型化evidence叶、独立核对及完整当前值全部对应。旧NATIVE_REPAIR日志的changes保存的是定位选择器`{unitRef,startLine,endLine}`，不是已回取的引文；当前定义保存`{sourceRef,quote,contextBefore,contextAfter}`。父Reader已按旧合同完成定位回取和五文件重算，本分支只在同一准确evidence槽核准定位/来源对应、复用已认证当前引文，再比较整个定义；不能直接把定位对象塞回定义，也不重复实现旧回取器。业务名称、角色、判别表达式、条件或其他业务字段有变化且未核清时拒绝；不使用“删除所有evidence后比较”的泛化捷径，不重新审阅端点全部行为。该见证只保留已核身份上下文，不产生新的业务答案。

本次核心不包含数量、可选性、全部条件、动作、结果或完整生命周期。它只断言指定用途中的这条字段引用，不断言所有实例必经、实际完成写入或全局唯一。若某个未决内容会改变核心的身份/字段/实际成立范围，不能靠标成数量候选避开；必须拒绝该核心或明确限定已有证据所支持的用途。

### 11.3 原答、核对与有限接受的来源

原始CORRECT、CHECK和完整后像保持原字节。程序从结构化角色按固定规则提取核心，不解析reason去猜哪些句子正确，也不把Sol诊断当业务原答。提取不增加业务事实：其角色、引用、字段及范围必须都已包含在真实CHECK所见输入中。

旧CHECK的整体ACCEPT保持为原模型意见，**不是现成的字段级接受决定**。正式采用另需一份具名的有限接受记录，沿已有冻结作者和接受文件的信任边界保存：

- 选择类型固定为`FIELD_REFERENCE_CORE`，不能外部任意给JSON路径切碎一条事实。
- 绑定当前正式父、当前目标前像、稳定身份、真实CORRECT/CHECK的run/task、请求指纹、raw/outcome摘要及完整CHECK后像摘要。
- 绑定固定提取规则及核心摘要，明确排除cardinality和本轮未审面向，并引用已有源码复核的范围依据。
- 登记真实接受者、实际接受时间及本次采用授权引用；不能伪装原模型当时已经签过分项接受。
- 该记录只选择接受范围，不允许提交新的业务端点、数量、引文或文字后像。

设计阶段未签发接受；本轮实施在用户批准的准确范围内，核当前前像及来源后已登记一次有限接受，文件只选择原答摘要和采用范围，不填写后像。无需模型再读，也不要求用户重写业务答案。文件自报author/verified、旧整体ACCEPT或本设计文档本身都不授予采用权。接受授权缺失时返回`SCOPED_ACCEPTANCE_REQUIRED`，不得自动派发模型补一份“接受”。

### 11.4 准确认证实验捕获，不冒充旧原生协议

本次真实回答使用实验合同，正式读取必须显式识别该已登记形状，并走有限的保存材料认证：

1. 从声明的已注册journal/run/task读取真实STARTED、raw及终态；核请求指纹与实际请求文件规范字节，raw与response一致。
2. 核实验manifest、冻结文件清单、官方Provider绑定、原授权、已占用第4轮及两次终态；核准确目标和当前前像。不能仅相信workspace中的“passed”报告。
3. 按原entity-menu定义地址及值摘要重新认证角色；原必要正文与来源沿既有Reader核验，不能以目录名字或自报来源SHA替代。
4. 重算当时完整后像及差异，核其SHA与CHECK实际输入相同，再提取本次核心；原CHECK并未看过新的有限发布格式，不将它改称新格式核对。
5. 认证新的有限接受记录后，才产生内部构造的已核核心对象。外部不能传一份手写核心加verified标记。

原目标仍有旧`QUOTE_MISMATCH`问题，不能因为采用核心就将整记录问题标为解决。核心来源必须准确绑定本次已见且由程序回取的物理正文/位置，证明字段及角色对应；旧错引只保历史/候选。只有全文存在、却不能定位本结论的来源时不得签发核心；也不能把数量歧义当理由放宽字段和作用范围。C0分别登记原错引状态与本次核心的有效来源，不要求Luna重新标行号。

本次CHECK在原实验中按物理请求键登记普通启动，logicalRequestKey等于该物理键；它不是正式native核对任务的逻辑身份。必须沿本次捕获合同核准原STARTED、请求指纹及原starts/observed/finished事件，不能用正式native逻辑键拒绝真原答，也不能改历史键放行。CORRECT仍核原稳定目标及已占用追加轮。旧完整账本已有文件先核齐，再复用既有认证；缺文件不初始化补写，不预占或创建新段。

这个入口只接受本轮实际合同族及明示注册的保存材料，不建通用导入框架，不扫描其它运行/聊天或任意本机目录，不补字段后假装旧NATIVE_REPAIR。找不到原请求、拥有者、raw、权限或同源定义时，保存准确断点，不改原件放行。

已核的具体来源边界：这次实验拥有原PrivateModelJobResultStore中的STARTED/raw/outcome和预算终态，但没有正式RunStore的run-state或发布checkpoint。适配器必须按明确的实验捕获来源读取这些真实对象；不能要求一个不存在的正式模块收据后卡住，也不能补造run-state或搬运原答冒充正式CORRECT会话。真正正式的是后续新采用run及其五文件，其来源映射指回这两份真实实验捕获。

### 11.5 正式保存：同一身份、分开的事实状态

派生视图新增封闭的引用核心成员及候选数量索引；字段名在实现时作为显式语义契约冻结，不使用随意JSON Patch。设计数据如下：

| 结构 | 内容及作用 |
| --- | --- |
| 已采用核心 | 同一targetRecordRef、core摘要、两端具体引用/身份上下文、承载字段、用途范围、方向规则、接受及来源引用；状态ADOPTED |
| 原完整候选 | 保留原835cc…记录、真实纠正完整后像及各自SHA/来源；不因核心接受变成整记录已核 |
| 数量候选 | 指向原cardinality及新答cardinalityByRole/完整候选cardinality的准确位置和摘要；原断言如KNOWN 1不改，采用状态NOT_ADOPTED、审阅状态SCOPE_UNRESOLVED |
| 有限采用见证 | 旧完整后像SHA、核心SHA、投影规则、接受者及接受范围、excluded面向；证明“采用核心”不是“接受整个原后像” |

有效查询只按核心返回新的两端和引用方向。查询基数须明确返回“没有已采用基数”及候选引用，不能返回1、0、默认一对一或伪造UNKNOWN原答。需要数量的下游计算在此明确停止，不能把字段未出现当零值。

原recordPool及原数量可以保持来源/候选身份，但**不能仍作为当前有效关系的回退答案**。当前有效与来源候选必须分开读取：前者返回本次核心，后者可看历史供应商错误和原数量；不能产生两条并存的“当前有效835cc…”关系。下游若要求完整旧原生记录而不支持局部值，返回`PARTIAL_VALUE_NOT_SUPPORTED`，不暗中拼回旧供应商或未审数量。

具体公开接点仍是现有CLI `artifact --key ONTOLOGY_CATALOG`，不假装已有CURRENT_ACCEPTED/SOURCE_CANDIDATE查询键，也不新增公共枚举。新内层契约明确保存`derivedView.acceptedReferenceCores`与候选来源索引，Reader认证后返回该目录；每个核心带唯一targetRecordRef、分项状态和未采用数量的引用。Composition提供同一有类型的有效核心解析方法，供执行后的断言及Reader重开校验使用。查找该准确target时只能命中一份已采用核心；原recordPool是来源候选，不参加缺字段回填。现有旧`issueGuidedViewForMembership`只支持整记录，不能直接用于新内层结构；本计划不修改Renderer，要求完整旧值的导出/消费对这个新分支明确拒绝，不静默返回旧图或拼造完整记录。旧格式原有读取与导出保持。

核心及两端身份上下文有自身有限成员资格，不把整记录塞入原`effectiveMembership`，不递归提升两个对象的全部行为。整体审阅状态仍为部分，原WITHHELD/CONTRACT_INVALID等不升级。覆盖统计分别报告整记录、已采用核心及未采用数量，不能混分母。

### 11.6 正式执行、发布和独立重开

复用原CLI和执行体系，增加显式的saved-only有限采用意图；没有READ/CORRECT/CHECK任务列表，没有Provider调用、预占、初始化预算、创建后继授权或重试。认证已经完成的第4轮允许在额度耗尽后采用，不要求还有下一轮。

准备阶段冻结当前父、唯一目标、两次保存捕获、来源、提取规则和有限接受；执行在同一已核上下文内派生一次并原子发布。沿既有五文件地址：

- catalog保存核心成员、候选数量引用及明确分项状态；不复制全份模型请求或源码。
- refinement保存有限接受及采用/未采用回执；原整体ACCEPT和数量未通过边界均可追溯。
- source-map保存核心到真实角色原答、CHECK实际后像、准确定义与物理来源的映射；私有正文和任意reason不直接公开。
- coverage报告本次采用核心、未采用面向和零启动，不继承成“本次又阅读两次”。
- admission保留原准入边界，不将部分采用提升为全目录通过。

五文件集合继续复用，但**现有native发布/重开入口不能原样接入本次实验捕获**：Publisher的`publishNativeFirstReadingReviews`只接收`VerifiedNativeReviews`，其构造和Reader回调依赖正式handoff、run及native会话。本次原答没有这些会话，不能用假run或放宽旧工厂解决。

在Composition内部增加来源认证后才能构造的有限采用载体；Publisher增加只消费该载体的显式重载/分支，复用原子安装和五文件安全检查。Reader增加对应认证回调/分支，重新生成并比较五文件，不能把新载体冒充`VerifiedNativeReviews`。Runtime按新saved-only冻结选择准确接入二者。这是四个现有职责中的有限适配，不增加执行框架或模型阶段。

新私有意图、推导recipe和内层派生结构使用独立语义名称；旧冻结输入继续输出旧字节。外层优先沿现有issue-guided publication family，须在实施C0明确证明其注册策略、生产者语义和Core门能合法承载该新recipe/内层结构，不能只测旧native Reader入口。如果必须新增外层producer/schema/策略，先给出准确接点及兼容差额，不悄悄扩Store或更改历史策略。五文件集合不变不等于Publisher/Reader无需修改。

结束写进程后，新JVM从冻结意图、真实原答、有限接受和同源来源重算核心、排除数量和五文件，逐值比较发布值。它不能只相信ADOPTED标记，也不能要求再次调用Luna。重复采用同一核心幂等；前像/父/来源或接受漂移拒绝，正确兄弟不受影响。

### 11.7 实施边界、负担与保留事项

代码核查确认至少需要接通四个既有拥有者，不再把Publisher/Reader零修改作为主路线：

| 拥有者 | 必要职责 |
| --- | --- |
| OntologyReviewedComposition | 显式认证实验捕获、固定核心提取、有限接受验证、分项成员/当前有效投影、候选数量及五文件重算；旧整记录采用路径保持 |
| OntologyConfiguredRuntime | saved-only冻结/执行/重开分派、准确接受与来源引用、零任务/零预算副作用；当前查询不得回退旧原生值 |
| OntologyCatalogPublisher | 显式接收有限采用载体，复用五文件原子安装；不要求补造原实验的正式native会话 |
| OntologyArtifactReader | 从冻结选择重建有限采用载体，重算五文件；现有ONTOLOGY_CATALOG返回明确的核心/候选分项结构，整记录消费者不回填 |

Material、Loop、旧Policy与Store保持：本轮不产生模型请求，也不申请cardinality编辑权。外层格式/策略拥有者是否确需增加变更由C0固定，不凭薄计划跳过。既有`OntologyCurrentPatchAcceptance`只复用其前像/作者/接受模式，不直接复用它的旧PATCH输入。代码接点见Composition的`VerifiedNativeReviews`/`documentsNativeFirstReadingReviews`/`issueGuidedViewForMembership`、Publisher的`publishNativeFirstReadingReviews`、Reader的`forNativeFirstReadingReviews`/`readNativeFirstReadingReviews`及Runtime的`configuredArtifactReader`；不把方法存在误当成已支持本次来源和分项值。

新增资料只含单目标核心、小型采用/排除回执及原件引用，无新增模型上下文。不会重新组织证据或恢复全批历史；同次认证复用，新进程重新核来源。旧父首次认证约数分钟/数GiB的成本仍在，本设计不承诺资源下降，不加堆或缓存祖先大树。

正式运行`analysis-run:2fd16cf16d5fd81f9b184715c4932ec1eb55ba96c5271a49af7c521ee354bdd7`已经发布原五文件；独立JVM重新认证并返回同字节目录。准确835cc…核心为ADOPTED，三处基数来源均为NOT_ADOPTED/SCOPE_UNRESOLVED；旧原生候选及OPEN错引不改。除schema和两项分项结构外，父派生视图逐值保持，四修复、三对采用、七事实及其原件保持，原账本无增量。相同端点不自动判同或消重。

本轮生产只改Composition、Runtime、Publisher、Reader四类，沿用原外层policy及五文件；Material、Loop、Store、采集和Renderer未改。正式构建与19项直接检查通过，其中10项覆盖新分支、9项为既有整记录核对回归。真实正例的认证不等于所有伪造捕获反例都已执行；未逐项运行的所有者/raw/发布篡改、重复采用及换名换序验收见交付中的验证边界。不同后继父再次采用尚无通用合并能力，不将其描述为已验证的增量幂等。

## 十二、当前业务续接：保留已采用分项，补齐准确表达式槽

> 历史只读：本节记录旧版本的实现、原决定或当时未完成的设计。旧合同只用于认证其原产物；其中旧实施目标、校验门和调用安排不再约束新阅读，不据此继续接线。

**状态：用户已批准本节薄实施，进行中。** 已完成准确measure表达式与summary组合合同正反验证；一条真实金额基础量通过Luna纠正及独立后像核对（第三普通轮次），已在正式647609…采用发布，新JVM独立重开进行中。没有恢复旧运行或重跑395/407项。属于原P2/P3/P5/P6及H4/H5的后继，不覆盖第十一节已完成的采购核心采用、旧失败或父计划暂停。执行清单见[当前六步实施计划](../../plans/current-business-continuation-implementation.md)，核查与限制见[设计证据](../../reviews/current-business-continuation-design-audit-20261112.md)。

### 12.1 固定真实起点和业务判断

直接已采用父为`analysis-run:2fd16cf16d5fd81f9b184715c4932ec1eb55ba96c5271a49af7c521ee354bdd7`，目录SHA`227f297ff7c415424a9173e0f3ca273c771bf18eccc0b2582bf7caa3c9b1c39d`。其原native上下文为`analysis-run:d02f6d6fe716858cb65806903a9a16e611fc39ebebcb7a39412c3fc13597070c`；后者只能作为已认证的内部执行组件，不能绕过最新父而丢掉新采用。

| 项目 | 当前正式事实 | 本节处置 |
| --- | --- | --- |
| 835cc…采购字段引用 | FIELD_REFERENCE_CORE已ADOPTED；入库持有link_number并引用同用途订单 | 保持，不重新纠正或消耗该目标轮次 |
| 同条关系基数 | 原cardinality、CORRECT和CHECK三处原值仍NOT_ADOPTED/SCOPE_UNRESOLVED | 未证，不是新的确认错端点；不强填1、0或UNKNOWN，不为闭合台账启动新阅读 |
| 采购链其他用途候选 | 有正确端点，也有含义指请购、实际两端仍指订单等未验收记录 | 按准确用途逐项核；不能把一条核心采用推广到全链，也不把所有自环都判错 |
| 退货37d19… | 两端仍指泛化库存单据；新退货具体类型已有效，但未绑原关系 | 确认的关系边界/端点问题；只核准确两端和直接依据，不重造类型 |
| 财务2648b5… | 客户端点已改对，关系DEPENDENCY_NOT_EFFECTIVE；收款主表及客户为SEMANTIC_REVIEW_PENDING | 正确值保持；剩余是有限身份/角色审阅与采用，不再制造相同CORRECT |
| 库存指标db77… | 数量乘原文单价、逐条口径已采用；五节点闭包均有效 | 保持，不重跑这些节点 |
| 库存基础量59da… | 基线第二输入错指不存在的measures/2；真实round3与独立CHECK后，正式647609…已采用源码单价，revision8c091…；summary由Luna改为PARTIAL | 当前金额组成修正已发布；币种、舍入、默认含义仍为限制；独立Reader及守恒完成前不关闭本项 |

实际记录及状态由[正式摘录](../../../.workspace/current-business-continuation-design-20261112/current-business-record-excerpts.json)机械提取，名称和ID只是回归输入，不进入生产规则。原完整835cc…候选的OPEN错引保持，不影响另有准确来源认证的已采用核心，也不因此宣称整记录已正确。

### 12.2 续接差集：保存处置、准备资格和派发权分开

最新目录407项中，271项保存为SUCCEEDED、132项阻断、4项Provider失败。SUCCEEDED及结构合法不等于业务全部正确。132项为：43R容量、5R无字面候选、2R来源归属未解、2R用途对未解、18B空绑定菜单、62B缺前置。4项失败为2R和2C。精确成员、指纹、来源checkpoint及逐项缺口见[136项差集](../../../.workspace/current-business-continuation-design-20261112/continuation-difference.json)。

18B的已有准备回执绑定14个成功R的输入/回答指纹，availableBindingCount为0，当前应零派发；这不表示业务NO_LINK。43R和62B不能直接换算成105次模型调用：须先由现有Preparer/准备审计补当前回执，核容量、具体缺失前置和真实菜单。9项候选/归属阻断保留原状态，不能任意加对象。4项失败须核已有重发授权的目标与条件，不从续接名称自动获得重试权。

旧407与当前407仅233个taskRef相同，双方各174不同。旧75预核仅重合9项，旧43准备仅重合13项；重合项指纹不等或未记录，不能当当前准确准备或可复用回答。在本轮已核证据内，精确保存回答覆盖为0；未泛扫未声明run，不扩大成“全journal没有答案”。二层纠正及采购核心不是首轮缺答的替代响应。

逐任务状态必须至少区分：原保存处置、当前准备结果、精确可复用原答、语义仍待判断、依法不得派发。未来请求指纹在真实准备前为空。旧账本及三轮/已发生追加轮次只读；封段余额不重新加回。上轮设计审计派发为0；本次实施已批准真实局部方法，按现有不可变后继段及稳定目标历史执行。136项准备审计仍为零派发，不据局部批准自动获得全范围启动权。

本轮已实际尝试现有正式inspect。前两次分别因调用者误选后继投影配置、未传原Node环境声明而在逐任务前拒绝；原配置及Node/helper五项摘要均存在且匹配，无需据此修改程序。补齐准确原配置与Node声明后，第三次到达`requireRepreparedFrozenReference`：已认证原冻结与当前重建冻结规范值不等，136项均NOT_REACHED；0Provider、0预占、原状态SHA前后一致。真实栈和私有回执见核查报告，不能将这次共享拒绝分摊成136个业务错误或136份准备成功。

有界差异诊断已确认：只有`/outputControls/schemaBundleSha256`和`/useExecution/resourceDigests/schemaBundleSha256`不同。摘要绑定三个Java类资源；共用WireContract及UseResponse扩展后字节变化，原冻结仍绑定旧实现。对原规范JSON仅在隔离内存替换这两个摘要，整件SHA恰等于真实再准备结果，排除其他字段差异。不得改旧摘要放行，也不能将此解释为136项源码缺失。先使用已保留、整SHA及历史构建回执可认证的完整旧正式JAR核`HISTORICAL_REPLAY`资格；当前新实现的`CURRENT_READINESS`及请求指纹另行认证，二者不得互代。实际诊断见[读取差异报告](../../../.workspace/current-business-continuation-implementation-20261112/current-frozen-difference-diagnosis.md)。

S0分两条独立资格：A为已有正式记录/原答及必要出处的局部业务修复；B为136项未答首轮任务的再准备/派发。上述共享门只阻断B，没有证据否定A的已认证材料。S1小型携带与S4准确槽方法验证可独立进行，不能为等待全部136重建而再次阻塞已有充分材料的真实局部修正；B未过仍不能关闭全范围验收。

### 12.3 累计交接的最薄选择

| 选择 | 推导与取舍 |
| --- | --- |
| 只放宽Runtime父类型检查 | 不足。随后仍要求nativeReviewBinding及native派生值；会在Composition/发布/Reader再次拒绝 |
| 退回旧native父继续，最后手工贴回核心 | 不采用。直接父身份与有限接受/来源断链，模型也可能重读旧供应商为当前值 |
| 用已认证的native组件处理新目标，并携带已认证的有限核心 | 本节方案。复用现有工厂及五文件，新增的是同一当前上下文的明确分项，不增加阅读层或执行框架 |

新私有选择拟用`native-review-with-retained-reference-cores`，新推导recipe拟用`issue-guided-native-reviews-with-retained-reference-cores`；旧冻结和字节算法不改。`schemaVersion`继续承担精确格式选择，名称不使用无意义的数字后缀。

Runtime须把saved-core frame保留为真实直接父，认证其冻结中指向的native组件；不能把它伪装成native frame。Composition复用`openSavedReferenceCore`及其已核载体，认证一次后消费为小型、不可外造的保留见证；native语义继续由原VerifiedNativeReviews承担。两者在本次操作内共用已核父交接，不建立祖先大树Map，不重复恢复全批。

内部接口由Composition拥有的`VerifiedNativeContinuation`承担，只由`openNativeContinuation(nativeComponent, retainedFacetAuthority, exactParent, expectedDigests)`构造；普通JSON或自报verified不能构造它。输出包括准确直接父、native组件身份、核心/数量候选/有限接受及来源引用、受影响检查。首次retainedFacetAuthority来自现有VerifiedSavedReferenceCore；后继来自Reader已认证的同型carrier，均保留原接受及来源。S1已先写直接反例并在Composition增加该接口和五文件推导函数；Publisher/Reader/Runtime尚未接线，不能据此声称正式后继可达或业务修复通过。

新目录仍是原五文件，内层明确区分`nativeProjection`与`acceptedReferenceCores`、`candidateSourceIndex`及`retainedCoreBinding`。native正文只存一份，外层分项不回填原recordPool。当前编辑使用认证后的native组件；对835cc…不得从该原生候选取完整“当前关系”，只能取已核核心，要求整值的操作继续明确拒绝。相关阅读如需此上下文，应由Material交接有限当前事实和另行标识的历史候选；不向无关任务发送携带回执或历史请求。

新内层名字固定为`ontology-native-view-with-retained-reference-cores`，native内容只在`nativeProjection`保存一次。carrier新增`currentCorrections(...)`和`withNativeResult(verifiedNewNative)`两个内部入口：前者核真实新catalog及其native/retained绑定后，复用原current构造的内部纯处理；不能抽取JSON后伪装VerifiedCatalogRead，旧入口的完整比较不放宽。后者在本轮native处理结束后核影响、保留分项并产生同型新carrier。proof的sourceRun/checkpoint/catalogRef始终指真实直接父，native组件身份另列。

Runtime须处理三类有限frame：原native走原规；首次saved-core按其冻结base认证native组件及有限核心；后继已经是新recipe时，由新Reader认证carrier再推进其当前native组件。旧源接受引用继续指原出处，不将每个后继改称新的业务采用。新Publisher/Reader共同重算同型recipe，使“旧native→首次saved-core→新carrier→第二个carrier”可连续验证；每步处理后释放父载体，不累存祖先树。

四个输出责任不能遗漏：catalog保存分开的当前事实；source-map和refinement保留原接受/来源链；coverage分别统计本次与继承、整记录与分项；admission保持真实未决。Publisher和Reader都走同一Composition重算，不只复制数组或相信ADOPTED。旧native及saved-core读取各守原合同，新选择才启用此分支。

### 12.4 保留规则与冲突边界

无关金额等修订不得改变采购核心、有限接受、三处数量引用及其摘要。核心依赖固定为准确目标、两端身份、carrier、实际用途范围及来源；不递归拉入端点所有行为。

若本次候选触及这些依赖而没有合法新接受，隔离该候选并保留原有效结果，登记`RETAINED_CORE_IMPACT_NOT_REVIEWED`；正确独立目标继续。不得盲目保留为“新定义已核”，也不得直接删旧核心。整记录升级须有明确替代决定；本计划不靠采用基数或整体状态来消掉这种冲突。

读取策略是：先查该分项是否已有有效值，再明确区分原件/候选；禁止缺字段回填旧供应商或未审数量。相关模型输入也须遵守，不能只在发布末尾保留而在阅读阶段仍给错误当前值。对独立任务，携带层的默认新增模型字节为0。

### 12.5 基础量表达式与摘要修订：旧合同只读

撤下为 measures/metrics、SOURCE_EXPRESSION 和 summary 问题继续扩组合合同的目标。现有 `ontology-native-record-repair-with-expression-and-known-issues`、source-operands/source-expressions 与 summary-completeness 已有实现和历史回答时，只由各自原读取器认证；不能用本节为新错答开放新的字段组合。

旧 `COMPLETE` 且 `stageRefs` 为空的诊断保留为历史检查结果，不能自动签发 summary anchor、强制降为 PARTIAL、补阶段或产生一次纠正任务。新阅读把实际摘要、已声明阶段和原文一同交模型，模型可以保留未知、指出冲突或提出修订；程序只检查引用存在、权限、实际前后值和忠实保存。若模型仍读错，保存这次错答。

59da…后继已经采用且 EFFECTIVE 的事实见13.1；该已有采用不撤销，也不成为其他量必须得到相同公式、状态或阶段的模板。

### 12.6 已做与待做的输入输出推演

本轮已经用正式Jar实际调用当前消费者，见[探针](../../../.workspace/current-business-continuation-design-20261112/current-consumer-probes.json)：

1. 最新真实partial视图→旧整记录投影：明确拒绝PARTIAL_VALUE_NOT_SUPPORTED。
2. 准确旧native父→旧投影：可读，但没有已采用引用核心；证明退回旧父不是结果保持。
3. 真实已通过metric权限→Policy：可重开。
4. 同一权限形状按真实measure身份/前像/路径做隔离配对→Policy：仍被拒绝。只改变权限描述，没有给出新业务操作数或答案，也没有发行授权。

本轮另机械抽取[拟议交接形状](../../../.workspace/current-business-continuation-design-20261112/retention-handoff-shape.json)：直接父仍为2fd…，native组件仍为d02…，核心897B、数量索引828B、原binding4897B和接受1014B各保原值；没有源码正文、模型请求或新任务。它是设计样例，**不是可执行计划或已经通过的新工厂**。

后续实施须先完成小型正例/负例：新carrier保留与相关变更拒绝；measure准确槽合法及越权拒绝；operand和summary共存；旧metric合同及既有真实后像保持。然后只为一条真实未修基础量或退货关系取得新的Luna纠正及实际后像CHECK，方法有效后才累计采用。盲核对不能接受未看过的新后像。

### 12.7 修改、资源与正式完成门

预计仅六个既有Java职责，不新增公共Agent/CLI、Store或框架：

| 文件 | 必要差额 |
| --- | --- |
| OntologyConfiguredRuntime | 精确新选择、双组件父认证/冻结与读写分派；旧分支原规则 |
| OntologyReviewedComposition | 有限carrier、相关影响检查、typed operand配对消费、唯一五文件推导及数据展示适配 |
| OntologyRefinementMaterial | 分项当前上下文、measure操作数菜单/Schema、summary组合和机械问题重核 |
| OntologyRecordCorrectionPolicy | 封闭根/序号角色配对，新组合权限及结构守恒，旧权限严格读取 |
| OntologyCatalogPublisher | 显式消费新已核载体，复用原五文件及原子发布 |
| OntologyArtifactReader | 由原件重算两个组件和五文件，不丢核心、不拼整值 |

新模型表示/权限产生新指纹，旧raw、配置和历史实现身份不改。新source-expression回答仍恢复既有首轮原生表达式结构，不增加首轮operand种类。额外消费者若在小型探针中拒绝，先报告准确接点/设计，不悄悄扩模块。

完整证据仍由程序认证；无关任务不增加LLM正文或携带历史。上述小型探针512MiB堆、约2.984秒/437MiB RSS含源码启动编译，不是完整链性能结果。新携带部分约7.6KB是字段计量，不是未来完整wire或净内存收益。旧父数分钟/数GiB认证成本保持为已知负担；不加堆、不缓存祖先树、不减少来源核验，不承诺性能降幅。

新代码先定向RED→GREEN、scripted Provider实际请求、有限正式发布及新JVM；真实模型、数据正确、来源、正式准入、显示各自验收。四修复/三对采用/七事实、已有效库存五节点、财务正确端点、采购核心及全部原件/额度均须保持。原136处置有准确缺口和真实后继证据才改变，不用局部业务通过补全缺答。

最终仍沿既定模板。只在数据门之后，由认证后的分项/整值生成展示DTO；部分关系须标采用范围、只展示已核字段，端点可作身份上下文而不升级整对象，未证数量不补默认。完整值接口继续拒绝部分值。现Renderer不支持时保留明确显示缺口，不能导出旧父图冒充新结果，也不把HTML工作提前当业务修复。

新查询的接点必须固定：Composition有类型核心读取同时识别准确新内层与原saved-core内层；不能把前缀相同视为兼容。Reader新recipe的ONTOLOGY_CATALOG返回新结构，完整值键仍先检查部分值并明确拒绝。HTML分支不能再调用旧`issueGuidedViewForMembership`处理整个新wrapper；由Composition的`continuationPresentation(verifiedCarrier,purpose)`从认证后的native有效投影和有限核心生成临时展示DTO，再调用现有`htmlFreshCandidateView`。DTO沿用records/objects/relations/overviewGraph、normalizedRecords以及field-reference/referenceDirection/adoptionState/limitations等既有字段；没有cardinality，不将显示上下文加入正式effectiveMembership。此是数据适配，不改布局或Renderer。小型串行后继测试同时核查询不丢核心、整值拒绝和DTO不回填旧供应商/未证数字；现有Renderer不足时先报告具体拒绝，不顺带扩大。

### 12.8 真实方法已通过后的有限采用接点

真实单条方法已经取得新的Luna CORRECT及实际后像CHECK：第一份业务提案将数量重复作金额第二输入，CHECK准确拒绝；既有`liveReplayFeedback`将该真实拒绝交回普通第三轮，Luna选择源码中的`di.unit_price`并给出连续依据，CHECK接受实际“数量×单价”的后像。摘要PARTIAL及缺口来自Luna原答，不是程序默认修改。对应原件在当前实施目录的`single-measure-permitted-provider`与`single-measure-feedback-round3`；首次sandbox启动失败、两份业务提案及核对全部保留，不将环境失败算模型业务误读，不将方法通过称正式采用。

该方法使用既有Loop/ModelStore保存，尚不是AnalysisRunStore正式分析run。现`nativeSavedCorrectionRechecks.savedCheck`要求正式旧run拥有者并按另一个seed生成CHECK地址；不能把方法run补造成旧分析run、给真实CHECK换名，或通过再核对一次绕开。新增接点仍限定原Runtime/Composition职责：新continuation选择可声明`nativeSavedMethodPairs`，只消费已完成的准确goal/report及source ModelStore run/budget；它只采用，不派发、预占或申请第四轮。

私有计划使用明确选择`nativeViewContinuation="native-review-with-retained-reference-cores"`、`nativeExpressionRepairContract="ontology-native-record-repair-with-expression-and-known-issues"`；冻结配置使用`ontology-execution-native-review-with-retained-reference-cores`。`nativeSavedMethodPairs`是带SHA的本机声明文件，不含业务后像。声明逐目标固定：recordRef、stableIdentity、sourceRun、原goal/report文件及摘要、原sourceBudget descriptor、预期当前SHA和CORRECT/CHECK精确任务/指纹/捕获摘要。读取只允许当前可信journal内的真实原件；未完成STARTED、缺原答、错原件或权限漂移均拒绝。

新carrier.currentCorrections先发行真实当前父权限。Composition在该上下文内重核保存goal的原anchor、完整当前前像、实际直接上下文、准确允许槽和来源；不得因目标已用三轮而将认证已有合法回答变成申请round4。复用带budget的`reopenScopedLiveSessions`、`authenticateNativeCorrectionTarget`的原件/轮次/完成证明和原`projectNativeRepairSession(...retainedProtection)`，内部产生后继native能力，再由carrier包回采购核心。不能只公开投影helper或相信外部ACCEPT状态。只为冻结的当前目标开放该分支，不递归升级归属对象的全部行为。

当前选择七项不含59da，但它已经在已认证native目录及同一库存用途的材料中。新分支仅对明确声明、原anchor/当前前像/问题均能再核的记录增加本次操作目标；累计原选择与结果保持，不能以换名单重置历史，不因此新增READ。若记录不在已认证材料范围，准确报告材料缺口。正式发布run、原native组件run和ModelStore方法owner分别保存，不能混写。

正式报告的新启动始终为0；历史pair的两次启动另列继承。来源预算只重开，不创建新段。Reader按同一冻结选择、真实goal/report及来源预算重新认证并重算五文件；正确的ModelStore方法run即使没有AnalysisRunStore记录也可按此精确合同采用，旧savedCheck拥有者规则保持。直接验收须含该合法正例、假run/task/raw/权限/前像/完成证明拒绝及采购核心保持；模拟正例不能代替本次真实pair正式采用。

Runtime源码接线限定在原文件内：精确三选择及新冻结schema仍映射原NATIVE_FIRST_READING_REVIEW内部kind，旧模式保持字段/正数预算规则；新模式固定零派发，只开放四个JSON键，整值及HTML继续拒绝。NativeReviewScopePreparation仅加可选carrier并保留旧构造；先一次重建旧native，再由prepareSavedReferenceCore的reader重用入口核有限核心，后继只收元数据帧、向前消费同型carrier。采用在Provider构造前分支，history/source预算仅重开，正式报告新启动0及历史2分列；本次文件目标可在已注册材料内独立于旧七个seed，读取声明时须与currentRecordTargets准确相等。Composition接点已有五项直接测试GREEN；Runtime直接测试及真实正式prepare/execute/新JVM仍待主代理串行验证。此接线不减少原父认证成本，不加堆、不缓存祖先cap、不改旧冻结实现身份门，也不把136准备缺口列为局部采用前置。

S1的Composition实现边界：原`currentCorrections`继续消费真实Reader能力并核原catalog/完整native派生值；新入口复用其认证后的共同准备段，proof保存真实直接父及另列native摘要。carrier仅开放普通当前CORRECT，保存接受/来源的小型有限authority；20处native能力克隆传播同次保护。普通字段、原生PATCH及类型采用在写当前view前用同一保护隔离相关冲突，末端`withNativeResult`再核守恒；五文件沿`documentsNativeContinuation`共同推导。当前4项直接测试首先已由主代理取得缺消费者接点的RED；纯投影和空authority拒绝测试不等于真实capability正例、正式C1/C2保存重开或语义通过。新查询分派、精确新frozen、展示DTO和真实后继链仍须后续接线/验证，新增项目模型调用0。


### 保存方法原答的规范值边界

新保存方法pair接点必须区分JSON数值与Jackson内部节点类型。原始raw.actualBytes由捕获器创建LongNode，规范JSON文件重开后小整数可能成为IntNode；它们规范字节相同，不能因内部类型差异拒绝真实原答。仅此新接点先比较完整实际会话与保存会话的规范摘要，并核两份捕获的准确拥有者、任务、raw、响应及指纹，再向既有认证helper交接实际重读会话。不得替换原文件、跳过历史轮次/完成预算认证，也不改变旧helper的历史规则。直接反例与合法第三轮正例见OntologySavedRepairMethodPairsTest。


### 保存方法采用的私有定位与公开回执

`sourceGoal.file`和`sourceReport.file`仅属于私有冻结选择，正式目录和source-map不可携带本机路径。认证完成后，公开binding使用`ontology-saved-native-method-pair-receipts`，保存目标、真实ModelStore拥有者、当前前像、goal/report内容摘要、两份捕获及预算身份；私有文件由冻结计划继续准确定位，新JVM必须重新读取核验。不能通过放宽公开安全检查完成发布。新零派发模式只接受可转int的整数0，任意大整数截断不得伪装零调用。两处均有直接RED再最小修复，不改变原真实回答或业务后像。

### 12.9 退货方法的有界准备门

基础量647609…已正式采用，独立Reader返回同字节目录，且2385个非目标业务值及全部受保护原件保持；因此退货前像、旧采用类型及财务正确端点继续以该真实当前结果为准，不退回旧父。

下一步只用真实当前值及原LOCAL/REFERENCE的冻结候选范围，零模型调用实际消费者。先记录准确拒绝，再作最小修改，不能根据静态推测直接补接口。当前发现的三个独立接点如下。

1. **派生定义与原阅读用途分开。** 已采用具体类型保留其`definitionRef`；它由已认证的`originRecordRef`取得真实原LOCAL用途，不伪造一个有原capture的派生任务，也不把新类型改回旧泛化对象。应传递记录到原用途的明确绑定，Material和Handoff共用同一规则。先验证真实派生类型是否在准备阶段误被要求提供独立原任务的`businessUses`。
2. **直接来源候选与同一选择器分开。** 使用当前任务已经冻结的`endpointScopes/selectedSource/candidateIdentityDefinitions`，按准确task/category/path回取同版本定义与出处。它们是供模型判断的候选，不能按名称换号、强制判同，不能要求先审完对象全部行为才能进入本关系候选菜单。既有“同一物理SOURCE_SELECTION”桥保持原义，不把不同页面的直接来源关系伪装成相同选择点。先验证原K2候选在真实准备中是否缺失。
3. **后继策略复用同一追加轮资格。** Composition及Material已通过`usesMechanicallyGroundedActualUseStrategy`支持后继检查策略；真实零模型准备发现Loop仍仅认旧字符串。四个直接用例已先取得RED：两处当前策略期望4却为3，旧策略及其余拒绝边界通过。Loop现只将该一行接到同一既有helper，主代理已串行核实24项直接及关联检查GREEN。原授权、稳定目标三次历史、唯一追加slot、真实预算及未知STARTED检查全部保留，不新增额度机制、不降回旧策略。测试复用合法Store绑定，核错stable/无descriptor/未知策略仍3、假descriptor不能派发及唯一slot不得变第五轮。Loop是对原六文件起步范围的唯一新增接点，职责与业务范围均不扩大；直接机制通过仍不代表退货业务方法或正式采用已通过。

第4授权先在完整已认证上下文中核原授权及四份历史机制原答，再过滤本条CORRECT出站材料。用于历史认证的库存原件不成为退货阅读任务，也不进入退货LLM。方法准备、合法派发、业务独立核对及正式采用分别验收；有一项缺口时不启动模型凑结果。新增调用遵照最新正常速度要求，历史fast原件不修改。

实际Refiner入口另发现同一旧策略判断遗漏：`verifyRecordCorrectionAttempt`仍只认原mechanically-grounded字符串，虽Loop、Composition、Material已共用策略家族，真正执行仍在Provider前拒绝。六个直接用例已取得一失败的RED：旧策略通过，后继策略合法token被拒。仅将该处同样接到`usesMechanicallyGroundedActualUseStrategy`；descriptor、scope、stable/round和Store唯一slot校验完全不变。此为第八个已有生产类的一行接线，不增加许可、Schema或执行框架。历史Gate读取继续精确限定旧合同，不随新派发规则放宽。两次隔离启动器拒绝均无Provider启动、无预占及第四slot；拒绝回执保留，不计成Luna业务失败。

#### 显式原用途与冻结候选交接

本轮新增有限选择`frozen-endpoint-definitions-with-use-origins`；仅在Composition已核当前能力下使用，旧选择的输入、提示、Schema及指纹保持。输入为准确目标、原REFERENCE任务和该任务冻结的selectedSource地址，不包含预选端点或业务后像。沿该REFERENCE的endpointScopes取全部匹配comparison，按typed地址唯一回取当前定义及真实用途、出处；本例有6＋3个实体候选，不能按名称缩成两项。它们仍是候选，不改成全对象已接受。

派生类型保持原definitionRef，经已接受的originRecordRef回取真实原LOCAL用途；不伪造派生任务capture、不改Handoff。Composition在sourceMap保存小型nativeRecordContexts索引；Material从它生成recordContexts附录，分别表示ACCEPTED_DERIVED_TYPE、FROZEN_ENDPOINT_CANDIDATE和ORIGINAL_RECORD_CONTEXT。每项绑定当前值摘要和真实useTaskRef，候选另保范围及原问题；不复制定义正文或原始历史。内部records仍为recordRef/category/value/nativeRef四键，回答仍只选择一次recordRef。

Material恢复时重算并逐值比较附录，拒绝删改或无选择的伪附录，再还原原内部值。来源别名和included来源筛选共用真实useTaskRef；不能只修用途字段却漏原出处。新增选择只增加必要资格说明及冻结范围内候选，不扩大权限、轮次或预算，不改采集、首轮Schema、Store或Renderer。先验证中性正反例及真实输入→Material→Policy，成功才启动一对正常速度CORRECT/CHECK；方法未通过不先扩正式采用。

隔离探针需区分主业务recordPool和auxiliaryRecords。原sourceObservations等辅助记录只要在已认证handoff和当前auxiliaryRecords中前像准确，就保留为来源上下文，不能因不在主pool误报丢失，也不能借此升级接受状态。探针报告中缺失字段写明确null/未提供状态，不把Jackson MissingNode作为规范JSON值。

#### 已发生追加轮的零启动采用

2026-11-13真实退货CORRECT及实际后像CHECK已通过，afterSHA为1362fc5cdbf2bc46e780d5038a670781e5f8df5eea903692d2bf0c7af1629541；两次均Luna/low/default、fastMode=false。原三轮保留，已有唯一第四slot已占；后续只能认证采用，不能再准备第五轮。正式采用尚待，不把CHECKED写成ADOPTED。

现有Store及完成证明已覆盖第4轮，最薄差额只在Composition：普通1—3分支保持；只对恰4且由原Store重开的准确SupplementalCorrectionBinding放行。先核token到实际两次启动预算的连续性；在当前权限重建的局部group副本上绑定该已认证descriptor，继续调用nativeCorrectionGoals(currentQuota=false)，以当前原件、前像、候选范围和问题重建同一Policy；不占新slot、不重审Gate、不接受外部布尔标记。Loop重新读取两份真实原答，原authenticateNativeCorrectionTarget核原anchor、三轮历史、第四slot的owner/task/fingerprint及两次完成证明，再走原有限投影和采购核心保护。

原注册追加许可首次创建时仍由原Runtime认证授权/Gate；本轮只重开已经存在的注册、原anchor和完整三轮历史，并核实际派发预算连续性，不重新登记许可。sourceGoal/report私有地址仍只存在冻结声明中，公开只保存摘要和原ModelStore拥有者。第5轮、错descriptor、无真实完成、错前像/权限/来源继续拒绝。新JVM沿同一采用器重算，正式发布新增调用为0。

Runtime沿已有nativeEndpointContext文件入口按准确声明schema分派旧同一选择器桥或新冻结候选入口，两个合同的资格规则互不借用；未来新计划显式serviceTier=default，并选择现有`nativeContextSourceProjection=included-task-aliases`（同时限定实际included用途的正文）。没有改采集、首轮输出、Store、Publisher格式或Renderer。真实修订可ADOPTED不等于引用端点全对象已EFFECTIVE；现成员资格仍对完整对象递归设门，该限制准确保留，不通过修无关行为引文扩本轮范围。

零派发累计分支必须同样消费该endpoint声明，不能只在旧current-corrections分支接上。另将此零派发分支的历史读取身份与当前速度分开：仍要求相同model和reasoning，允许新配置显式default而原父冻结为fast。该分支已由plan固定tasks为空、maxNewStarts=0，不创建Provider；原父按原fast字节认证，两份方法回答按各自真实normal配置认证。不得改原冻结或据此放宽实际派发的速度/模型检查。两个Runtime直接反例已RED，分别为未接新声明分派和旧父fast导致当前normal零启动被拒。

同一入口的Parser亦须允许已有SeparatedFileDeclaration形状的nativeEndpointContext；实际首次start在旧continuation禁用名单拒绝，退出2、无run或模型副作用。新增直接反例复现后，仅移除此一项禁止；声明本身仍须由完整文件摘要、准确schema、当前能力及REFERENCE范围认证。其他禁止项与零预算保持。不能只改执行分派而忘记对应准备门。

#### 类型上下文与冻结候选的确定次序

正式f526…的采用在NATIVE_SAVED_METHOD_PERMISSION_DRIFT拒绝，原答及当前值保持。失败进程未保存expectedWire，不能声称已捕获其唯一差异。Sol/ultra独立复核及真实纯模块对照已证明另一项直接原因：相同C1、相同scope、原出处和注册token，以“先冻结候选、再当前类型”或“先当前类型、再冻结候选、再当前类型”调用真实函数，得到相同16项端点集合，唯一wire差异是已接受类型在菜单中的位置。前者wire/input逐值等于本次真实Luna请求，后者不等；记录、锁定清单及问题ID亦随之变化。中性7项用例中该非交换正例RED，旧6项保持。

规范化限定在新marker：nativeRepairContext只将本次确经ADOPTED/独立ACCEPT、origin已注册及前像等值核验的类型行，按view.typeDefinitions原顺序放在普通/冻结候选行之后。移动原行，保留值、nativeRef及knownIssues；不按名称或derived前缀排序，不排序路径、条件、操作数或源码。withFrozenEndpointScopeContexts在合入候选后完成同一既有当前上下文投影，再认证原用途。这样准备与采用用同一顺序；本次实际“候选后类型”的请求须逐字不变，无需新Luna。

保持wire及完整context的严格相等，不改为集合宽松或子集放行。先验证真实模块两顺序修后wire/input与已捕获请求完全相同，再进行一次必要的正式验证。若仍出现其他差异，现有私有失败回执仅补固定字段差异名及双方摘要，不存正文或把差异名写进公开reasonCode；不再盲跑大父链排字段。

### 12.10 新增采购成员：先取真实材料，不先建设整条新入口

当前基线为正式f875…及独立目录SHA `7d9a274c7ca9a45e2ab3db98baf5976e7b5beb2de854504d1e3a4909f7ec37ed`。退货37d…已ADOPTED且新JVM重开通过，基础量59da…及采购835cc…核心保持。相关守恒见[退货交付](../../reviews/current-return-formal-adoption-delivery-20261113.md)。三条其余采购候选不是这两条已修记录，也没有已认证的本成员审阅；普通历史各0/3不等于已有共享启动额度。

以下是已回源码和保存原件核到的准备差额，不是新的Luna业务答案：

| 目标形状 | 已有材料／已证限制 | 下一步界限 |
| --- | --- | --- |
| LOCAL 968ab…，入库引用来源 | 原5a52…用途与冻结f23…/K17的currentTask一致，完整候选5项已存 | 可先验证一个真实fullGoal；身份形状相容不等于Material、派发或修法通过 |
| REFERENCE ea8349…，请购来源绑定 | 原目标属于R67…，selectedSource属于LOCAL c3d…；两份真实businessUses不同 | 现冻结候选入口要求二者同task，直接拒绝；不能把R改成LOCAL或移用它的用途 |
| LOCAL 342b6…，联合来源主张 | K6/K7与四个已存REFERENCE scope的物理选择身份逐值相同；候选实体自身没有该SOURCE_SELECTION用途 | 现target↔candidate实体桥不等于target↔REFERENCE scope桥。不能按同名代替，也不能把一个终点改对就宣布双来源主张全部修复 |

342b6…的现有限Policy可修既有单端点、载体和获准文本／出处，但不能拆成两关系、增加双来源端点或新造联合对象。真实关系应如何表达仍须阅读裁决，开发者不先选一个业务答案。上述来源不是缺源码，不触发重新采集或首轮Schema改造。

**G0仅做一个968模块探针。** 复用真实SelectedCanonicalOutcomeReader、源码Reader及Handoff，按原f23/K17的全部typed定义确定所需原LOCAL和REFERENCE任务，完整核其发布来源、原scope receipt、用途和源码。用现有ScopePlanner和exact-member选择生成真实fullGoal，不能先把五项候选塞入输入后再说旧输入缺失。再调用现有纯追加成员问题准备、separate-diagnostics投影和真实READ Material，逐项记录候选、用途、别名、源码、权限、scopeTaskRefs、实际请求／Schema／提示／指纹及精确拒绝。

探针的C2值仅用于逐字段原生SHA核对；不得从公开值补造丢失字段，不反射创建Verified类型，不生成业务后像、Member ACCEPT、预算预占或正式currentSource权限。已有原句与准确来源由程序回取，Luna尚不参与。835cc…核心及其准确两端若不在本题真实引用范围，携带增量为0；若有关，必须观察原core、未证数量和旧候选资格如何实际进入材料，不凭名字判断相关，也不自动写入新材料字段。

**有条件的生产差额。** 代码已有`VerifiedNativeReviews.reviewAdditionalCurrentMembers`，可为明确新增成员生成无字段写权限的MEMBER_REVIEW；它认证旧native published值。最新`VerifiedNativeContinuation`合法持有已认证当前组件、直接父proof和同一retainedProtection，但正式入口目前只支持saved-pair采用；不能把combined目录截出nativeProjection后冒充旧认证值。若真实方法需要，在原Composition内复用追加准备私有段并提供有限carrier委托；先验证当前view/采用/来源守恒，不先扩Runtime live、Publisher或新发布格式。是否需要冻结候选B接点须待真实fullGoal：现B拒绝appendReviews只说明该调用链不支持，不能据此预列必改。

**真实方法与正式接线分开。** 不再把整记录Member READ/CHECK认作端点纠正的业务必需前置。真实模块核查表明，这只是当前Composition目标收集器的入口耦合；已有`appendIssueGuidedRepairGoal`接受未确认`DECLARED_REVIEW_QUESTION`，NativePolicy只需准确前像、原anchor和有限权限。先以实际模块准备直接CORRECT，不造Member ACCEPT，不写期望端点。Luna自行提出修订后，复用现有Policy生成实际后像并独立CHECK。当前CHECK仍要求完整后像接受；只有真实回答证明它因未改字段阻断时，才评估接受单位，不先建设新facet、live入口或发布格式。方法通过后才接正式采用／发布／新JVM。

**已执行的G0及无答边界。** 原fullGoal虽只问968，却带原LOCAL37记录、642出处；五个冻结候选原先未进入出站，现有纯追加方法可补齐全部五项。READ输入790,392B、Schema60,207B，两LOCAL出处交集640片，故不能把整包主要开销归给五个候选。正常速度READ实际发生1次，owner676057…，终态无业务答案，raw为`max_output_tokens`；CHECK未启动，目标普通纠正历史仍0/3。不能把它说成业务错答、Schema拒绝或自动重试。内部无答原因尚未证明。完整记录／来源与本题必要材料应分开，直接CORRECT也须核其出站范围，不能只换stage而仍全带整任务。19／26片机械引用候选不是语义充分性上限。详见[根因核查](../../../.workspace/current-business-continuation-implementation-20261112/procurement-968-direct-correction-root-sol.md)。

**直接CORRECT的纯模块推演已通过，不等于真实修法通过。** 使用同一已核G0材料和未确认问题，既有private目标工厂可生成准确72d27…前像、11项端点候选、普通第1轮及有限叶子权限。未创建Member接受或业务后像。原工厂仍取原task全部641片，且未选择`nativeIncludedTaskSourceProjection`时漏掉候选task独有页面片段；这在零模型交叉检查中被发现并留存拒绝，未派发。后继显式沿已有两task来源投影，完整保留两方候选原出处。

本题有界来源试点按准确记录的已有alias定位物理文件，再保留这些文件在已认证packet中的全部完整slice；不改原文、不把旧错引当正确出处。K17的选择组件不能靠名称补入：核原捕获6fa644…，用已有列展开模块取实际selectionRefs K17、DIRECT_CALL L11583及from/to unit，再映射原alias与物理来源，将调用、接收组件和页面回填全文一并保留。K17原定义仅作为locked原上下文，不授修改权限、不增加问题目标、不移其诊断到968、更不授ACCEPT。实际CORRECT Material为13记录（本关系、11对象、K17）、151完整片段，input301,693B／Schema16,965B；本题前像、候选、问题、用途和非来源业务字段逐值保持。完整认证packet仍保留。上述量是模块准备实测，不是语义充分性证明、Provider性能实测或正式工厂已自动具备此投影的声明；真实Luna仍可提出缺文或拒绝。先经原Loop的实际派发前检查，再用真实CORRECT和实际后像CHECK判断方法，不能据此预建新发布或弱化整记录门。

所有后续模型设置统一正常速度：业务Luna/low、诊断Sol/ultra，均default、fastMode=false；历史fast原件不改。G0本身新增模型0，上述单次READ另行计账；不恢复136项或395/407批次。实际调用前核冻结输入、准确当前值、完整scopeTaskRefs、真实共享预算及目标历史；旧无答段余1次不能支付完整纠正对，不覆盖其失败。正式旧父认证与小型选读、模型时间分开计量。不承诺新包大小、内存下降或固定调用数一定修好。完整当前量、退货、采购核心、基数、原答及来源是每个后继门的保护输入。

**真实直接纠正尚未完整通过。** owner fca3b0…使用正常速度实际CORRECT及实际后像CHECK两次，普通第1轮、新段a04547…2/2均终态；总54.516秒、RSS326,414,336B/2GiB。模型自行把to从入库自环改到833…采购订单0d4…，from仍为当前入库，表达式和未证数量保持；程序后像e88b939…由真实CHECK接受。但其`/evidence/0`选择PurchaseIn单元304，程序准确回取为税率列；同包LinkBillList单元304才是旧取单号原句。CHECK把前者误说成后者的业务支持，完整支持门失败，不采用、不发布，不手工纠正原答。端点选择正确与来源支持失败分别登记，不能因为引文失败又说端点仍选错。

本试点的准备缺口是从G0原map派生，漏掉正式Runtime原有`current.validateCurrentRecords(...)`及其`nativeCurrentValidation`、当前诊断承接，故没有启用既有当前记录的结构化语义／来源支持核对；不是生产完全没有能力。既有NativeRepair并非没有程序定位：`quoteLocations`在同一原输入中唯一恢复LinkBillList的304，实际零模型调用旧位置约束消费者拒绝本次错误unit，并接受程序恢复的字面位置，新增调用0；这只证明已有字面机制能拦本例，不证明该句足以支持整项业务，也不采用程序探针后像。

当前`citation-location-and-business-support`与旧`citation-grounded-actual-use`不可互换：前者保留atomic语义判断，允许准确证据槽提出支持不足，并由程序合并机械连续性；后者约束旧quote位置、对纯引文改动固定atomic机械结果，不能因其能拦坏unit就倒退选它替代当前支持合同。前者本身也不能仅靠程序保证税率行不被模型误说成引用依据。下一步先复用正式currentContext的认证/策略组装，核实际CORRECT与CHECK表示、问题及合法修改入口；明确程序定位的有限接点和未证明的语义门，不补行号重试、不以缺字段拒绝旧答冒充语义修复。只读成功合同与CORRECT合同不同，必要差额记录后再决定真实调用。完整上下文、原捕获、候选及旧策略历史保持，不动采集或首轮Schema。真实证据在[方法与支持回执](../../../.workspace/current-business-continuation-implementation-20261112/real-procurement-inbound-direct-normal-method/business-source-verdict.json)及同目录`existing-location-dispatch-probe.json`。

### 12.11 程序定位与当前核对的有限组合

用户已批准接回现有定位及当前核对，再完成同一条真实采购关系。仅组合既有职责，不增加定位器、纠正器、预算、采集或存储机制。旧策略与原答的读取保持原规则。

**明确选择与兼容。** 在现有`currentRecordValidation`选择器增加语义值`program-located-citation-support`。它沿用当前`citation-location-and-business-support`的实际后像、逐主张核对、未知保留、机械问题派生及业务REJECT；不启用旧grounded的atomic常量接受或删除evidence问题位置。新选择进入原冻结和真实请求指纹，旧值的Schema／提示不变。首批生产变更仅在Material与直接测试验证组合；正式目标／材料登记只在真实方法通过后按下述共同接点接线。

**定位仍由现有程序计算。** 基于准确前像和原许可`citationUnits/codeUnits`，复用`NativeRepairTarget.quoteLocations`枚举已有原句精确范围；另保留每个已登记完整连续codeUnit的既定范围作为可选新依据，不强制包含旧quote。不拼接离散片、不按名称找对象，不把旧句存在当成它足以支持业务。模型只在这组程序范围中选择：响应仍为既有`unitRef/startLine/endLine`，起止由Schema常量给定，不让模型跨文件抄同一数字行号。有限菜单用同一`$defs`共享，覆盖changes引文、statement及各类CHECK的evidence。不能只修一个slot的Schema而留共同消费者任意取位。

**消费同一范围。** Material生成Schema、恢复实际后像、原答解析和核对消费均重算相同范围集合；未登记位置、来源／前像漂移或错误unit拒绝。程序回取不改变业务值，原raw保持；模型仍可对任一evidence槽报告`BUSINESS_SUPPORT_INSUFFICIENT`等既有问题，atomic或whole拒绝不被程序改成接受。准确位置与业务支持分别验收。

**正式采用的已有差额。** 968不在当前七scope的可操作成员中；现Member驱动权限收集和saved权限重建不能直接产生本题goal。复用现有精确scope选择及未确认`DECLARED_REVIEW_QUESTION`：只登记明确目标、原anchor、当前前像、冻结候选和具名问题，不造Member接受。方法准备和正式保存权限重建必须调用同一有限目标/材料准备函数，严格wire及输入相等保持。当前workspace的13记录/151片选择需通过现有同源有限菜单在正式计划冻结、验证和重建，不能照抄保存Policy或回到整任务642片。Runtime只接这项显式选择；Publisher/Reader继续复用原五文件及采用重算。

**先验收最小集。** 用实际错unit304提案验证Schema及实际后像消费拒绝；由程序恢复的合法位置可通过机械门；同菜单另一完整unit可作为新依据，证明没有强制旧文字；业务REJECT及正确兄弟保持；旧两策略请求保持。随后以正常速度Luna做本目标下一合法CORRECT及实际后像CHECK，不手写答案。真实方法通过才做正式采用接线和大数据验证。新Schema、宽引文后像、CHECK输入字节及RSS分别计量；完整unit可能加大引文，不能用输入缩小承诺存储或准确率收益。


#### 12.11.1 原句定位的槽归属与旧请求兼容

两轮真实后继（普通round2/3）都选对两端，但主出处填入条件的DepotItem320，独立核对拒绝其支持完整含义；两端已选对不能说成再次选错。实际Schema让主evidence与condition evidence共用154项菜单（151完整unit和三处旧句位置），该菜单错误允许把条件的精确匹配当主出处。这是确定的程序许可串用，不能证明模型内部为何这样选，也不能据此宣布所有业务失败只由它引起。原ordinary三轮现已用完，未采用968。

仅修既有Material的范围选择，不增定位/采集机制。新准备显式绑定`nativeProgramCitationSelection=slot-owned-locations`，旧缺省仍按当时共享菜单重建原请求。每个写入槽只允许：本槽旧句的程序准确位置，或原许可内已有完整连续unit。读取核对证据仍可使用全部已交接上下文；主证据不能借条件槽的单行位置，反之亦然。Schema和实际后像认证使用同一逐槽计算，公用完整unit通过$defs共享；源码、问题、输出字段形状、提示与业务语义接受规则不变。不固定某个业务ID/行号，不强制选旧句或强制ACCEPT。

最小反例用不同旧句的主证据/条件两槽：互借精确单行必须在CORRECT Schema和CHECK实际后像前拒绝；各自匹配及另一完整unit合法。用真实两份L320回答重现，并核四份旧current与本次四份共享菜单请求仍逐字节重建。零模型通过后，是否可派发仍须分别核稳定目标额度，不能改run或将普通第三轮改名取得第四轮。正式接线继续等真实完整方法通过，未决基数保持。


#### 12.11.2 追加许可认证跨已封授权段的原三轮

用户已准确批准968仅追加一次，原三轮不重置。实际登记在Provider前被Store拒绝：三个真实CORRECT分别保存在a045…、664a…、353959…连续不可变后继段，原origin有准确run/task/fingerprint；现requireSupplementalHistory却只在登记段单个state查三个key。所有三次均有observed/finished且共享准确stable逻辑身份，不是历史缺失。没有新模型启动、第四slot或有效allowance写入。

最小修复仅在现PrivateModelJobResultStore的requireSupplementalHistory复用既有readingBudgetDispatchLineage与existingReadingBinding：从当前登记budget沿精确授权父链有界追溯（既有64限制），认证limits、authorization、seal及父零inFlight/固定snapshot，祖先已封不可写，当前state沿原锁复用。对每个原origin，准确physical key必须只在一份获准祖先state有reservation，再由其同份state核finished、logical及必要observed；不跨state拼接事件。兄弟、后代、其他Store、漂移、未知终态均拒绝。仍重算原snapshot＋顺序origins的baseHistorySha256；descriptor、旧bytes、普通三轮和唯一第四slot不变。

不增加预算段迁移/导入机制，不复制或重新记账历史，不以合并事件集合放行。直接反例：三轮分属连续授权段可登记与只读重开；另一预算分支不能采用其历史；已封祖先finished/观察/快照漂移拒绝；原单段、追加派发到后继及禁止第五轮保持。先通过这些定向检查，再对本条已批准追加做一次真实纠正/核对；方法未过仍不铺正式采用。


#### 12.11.3 已通过真实方法的正式登记与同值重建

唯一追加轮bf3d1c…已取得真实CORRECT和实际后像CHECK：端点由入库自环改为入库引用准确冻结订单，主出处为LinkBillList304、条件为DepotItem320；模型自行收窄为保存所选订单号及条件性状态更新，atomic/whole/两端均接受，remaining为空，后像SHA5b883a…，未证基数保持。该方法随后由正式ca04b5…采用、发布及新JVM独立查询通过，5b883a…后像、未证基数和2385非目标值／状态守恒；本条ADOPTED与整图WITHHELD/端点整对象待核分别报告。正式交付见[真实采购采用回执](../../reviews/current-procurement-inbound-formal-adoption-delivery-20261113.md)。

正式接线仍只薄改Composition与Runtime，不碰Publisher/Reader格式。Runtime在原native continuation计划增加SeparatedFileDeclaration `nativeDeclaredRepairQuestions`，仅允许当前零启动保存采用模式和显式program定位/slot-owned选择；当前父、材料声明及原scopeTaskRefs认证不减。外部声明只有来源run、准确catalogSHA、sourceBasisKey和具名问题；每题绑定recordRef、当前nativeValueSha256、DECLARED_REVIEW_QUESTION、有限字段问题、原已认证sourceUnitRefs及lockedContextRefs。问题不包含应选业务后像，完整Policy不由外部提供。

Composition在既有CurrentContext增加有限登记：认证父run/catalog/sourceKey、准确当前前像/可读原记录，复用ScopePlanner生成的精确职责及mergeAdditionalMemberReviewScopes，保留原职责/原correctionSeeds，只令本次operationTargets指向明确目标，appendReviews=false。fullGoal生成使用现有Material，既有FrozenEndpointScope把全部冻结候选加入；随后现有当前诊断认证和策略承接。

登记核验的期望用途必须经过相同的既有投影。正式START的准确私有trace已定位到新verifier的taskContext相等检查；真实原捕获零模型探针确认两任务的唯一表示差异为`businessUses`。旧父按`includeUseContext=false`保存的directory没有该字段，现代Material已通过`handoff.withAuthenticatedUseContexts`把认证原用途加到出站副本；缓存G0则用`includeUseContext=true`，因此未覆盖此旧目录／新投影组合。Composition只从认证directory复制小型expected taskContexts，按所选表示复用同一认证投影后与supplied完整相等比较。不得回写旧directory、补改supplied、忽略字段或放宽为子集。既存同scope的操作副本沿原currentCorrections用途认证链核验，旧原件保持。

同一私有builder服务当前方法准备和saved权限重建：从已认证group按声明筛选已存在完整unit及对应sourceBodies，保留原序，在Policy/question哈希前完成；每项必须在该group及原packet中逐值/正文摘要一致。剥离声明中的材料选择后，将原具名问题交现appendIssueGuidedRepairGoal，原anchor由拥有者恢复。lockedContextRefs只从同group原记录恢复原值、nativeRef和任务上下文，按原序追加为锁定只读行（复现实测K17合同）；不变成Member、主目标或接受项。prepareScopedLive复核最终值。

saved采用只对该显式登记问题绕开Member驱动收集器，仍检查已完成补充轮、准确Policy与12项完整输入相等、真实raw/CHECK和原Store账本；不复制保存Policy或按子集放行。新增职责发布时scopePlanSha256必须随真实scope计划更新，当前父proof保持。保留已有adoptSavedRepairMethodPairs→carrier.withNativeResult→正式五文件路径。独立Reader由同一Runtime声明/同一builder重新核验，旧无该选择的结果保持原规则。

直接用例先证明：无Member的明确当前问题能形成同值有限goal；来源/前像/范围/问题/选择unit漂移拒绝；只读上下文不能获写权；旧路径和补充第四轮仍严格认证。实际BF3数据先调用真实模块比较builder与捕获Policy/12字段完全一致，再运行正式准备/采用发布/新JVM查询；不得为修单个差异反复启动大父链。所有方法成功与正式采用状态分别登记，未知基数和非目标值不提升。


<a id="six-closeout-design"></a>
## 十三、父计划六项收尾：准确续接、候选桥与有限采用

> 历史只读：本节记录旧版本的实现、原决定或当时未完成的设计。旧合同只用于认证其原产物；其中旧实施目标、校验门和调用安排不再约束新阅读，不据此继续接线。

**状态：本节初版以ca04为历史设计基线；后续F1准备、EA及342两采购修复已正式完成，当前累计基线为297741，不能将下面历史表中的未修值当成当前值。** 原准备、失败、暂停和真实修复均保留。2026-11-14补充的78旧答、MIXED、单包容量和F3实际消费者验证见[13.8](#zero-model-continuation-design)；该轮只有零模型隔离探针和文档更新，没有生产修改或新业务采用。本节承接第十二节及[六项实施增补](../../plans/current-business-continuation-implementation.md#six-closeout-checklist)，不替代原计划，也不重新实施已经通过的基础量、退货和968修复。

### 13.1 本节证据、当前值及不得混报的状态

本节初版固定正式run `analysis-run:ca04b5d1f2f87ad108a3bcb70718b025e922288bf79289fe264a5c8153bc15d8`，目录SHA `7f045cd66dc71a26c31fa679ccc6fd8f7f8d71618bad0cd188319b441d2fa876`。完整引用见[正式交付](../../reviews/current-procurement-inbound-formal-adoption-delivery-20261113.md)。当时[零模型核查](../../../.workspace/current-plan-six-closeout-design-20261113/saved-evidence-and-contract-check.json)核了两条未修记录、六份原捕获文件摘要、四个冻结scope、原准备失败回执及当前Schema bundle；没有签发新的Verified能力或执行资格。下表保留这一历史时点；EA/342的当前采用以后文实际状态和297741交付为准。

| 当前事实 | 正式状态及其边界 |
| --- | --- |
| 968ab…入库引用订单 | 真正ADOPTED，后像5b883a…，真实CHECK及新JVM同字节；基数未改。两个端点的旧行为引文未闭，因此不在整对象有效集合 |
| 835cc…原供应商错端点 | 已接受引用核心53df…保持；旧完整候选、三份数量来源及NOT_ADOPTED/SCOPE_UNRESOLVED保持。不能从旧候选重新拼出有效完整关系 |
| 37d…退货引用出库 | 真正ADOPTED/1362fc…；出库端点旧行为引文仍OPEN，不能说端点修订未发生或整图全通过 |
| 59da…基础量与db77…指标 | 前者8c091…已采用且EFFECTIVE；后者及原四依赖保持。不是本节的新阅读成果 |
| 2648…收款归属客户 | 原491195…修订及原PATCH/CHECK已采用；两端旧引文已CLOSED，缺整对象接受。数量说明另有未裁决的内部不一致 |
| ea8349…请购来源关系 | 原答与当前原生值完全相同、没有本条amendment。实际采购订单自环，文字与所附条件引文不一致，不能归为仅展示问题 |
| 342b6…采购联合来源关系 | 原答与当前原生值完全相同、没有本条amendment。说明销售订单或请购单来源，终点却是采购订单明细；如何准确表达两种来源尚无新语义裁决 |

本轮核查属于保存数据/静态门证据，不能写成“两个新目标已通过Material、Factory、Refiner准备”。上一正式交付的4270原件/6226账本锚/15输入守恒继续引用；本轮不假称重新全扫了这些原件。工程可执行、真实修订、分项采用、整图准入分别记录。

### 13.2 F1：续接差集与当前准备，不伪造旧实现重现

**已经证明的断点。** 原联合run3e981…的136项审计在逐任务准备前拒绝；原frozen615845…与已保存重建值仅两处schemaBundleSha256不同。原bundle为3a968…，当前正式包仍重算为cb63…；原回执的非截断差异及仅替换两处摘要的散列推演吻合。三份共享class扩展改变实现身份，不能据此认定所有实际模型材料都变了。旧ad2…完整JAR虽有原bundle，却不支持本run冻结种类，不能再靠轮换JAR或替换class文件解决。

**最薄选择。** 保留原`requireRepreparedFrozenReference`严格全等及原历史读取。对“当前准备资格”使用现有inspect/Preparer的明确只读意图，与“同一旧冻结原样重现”分开；不新建任务/恢复框架。拟增`--preparation-audit-mode current-readiness`，原参数默认仍是原有严格规则；只有实际实现并测试后Capabilities才宣告新值。

| 环节 | 输入 | 处理/输出 |
| --- | --- | --- |
| 历史认证 | 原run/request/frozen、sourceBasis、Store、原task范围、现有原答/回执 | 按原合同核原件、拥有者、来源和原指纹；不声称加载旧实现重新执行 |
| 当前准备 | 已认证历史拥有者、程序生成的目标差集、当前明确规则和实际前置 | 调原Preparer得到新的准备值、当前实现摘要及请求指纹；新旧SHA同时保留，不把当前SHA写入旧frozen |
| 逐项分类 | 保存处置、实际当前准备、准确原答、依赖 | `HISTORICAL_RESULT_INPUT`、已有精确复用、真正缺答、输入改变、合法零派发、缺前置、容量或未到达，分别记录；这些分类不是新的采用或派发许可 |
| 有界回执 | 上述绑定和分类 | 在既有私有审计Store保存准确引用、摘要和缺项，不附整棵manifest/原文/raw；供现有artifact/inspect查找 |

拟议当前准备回执至少含：审计意图、原run/request/frozen引用及SHA、当前实现资源摘要、选择taskRef、逐项kind/旧处置/旧指纹/当前prepared引用与指纹/缺前置/原答匹配引用，以及`executionAuthorized=false`。没有实际准备的字段为缺项，不填推测SHA。新回执若不符合旧载荷，使用独立语义合同，不能往旧回执塞字段后按旧schema读取。

136项保存处置由43容量、62缺前置、9候选/用途/来源、4失败及18空绑定组成。18项空绑定仅证明当时没有合法菜单，不能变成NO_LINK；前置改变时才重准备。其余118项也不等于118次新阅读，先沿真实依赖和原答匹配去重。271个保存成功不等于271个业务结论都正确。旧407与当前407并非相同成员，旧43/75准备不能直接挪用。

准备输出不创建新cohort、不预占、不封段、不改变run状态。旧原答可在原身份下作为历史语义输入；只有原指纹/模型/材料/Schema等确切符合现有复用规则才能精确复用，不能把可见正文相同当成新任务答案的身份证明。

**验收。** 旧严格模式仍拒新旧实现摘要漂移；新意图能产真实当前准备回执、Provider和预算增量0。错来源/Store/范围/前置继续拒；单个任务失败不伪装整批成功，未知STARTED不能重发。若完整认证仍缺前置，只停止本支，不阻断已具备材料的局部纠正。

### 13.3 F2：两条采购的准确候选桥及表达能力门

**真实来源，不是采购规则。** ea的原身份为REFERENCE67d…，其自身comparison-1指向LOCAL c3d…/K16；原binding的sourceEntityKey=entity-1、currentEntityKey=entity-4，而relation两端都落到后者。342原身份为LOCAL78aa…；K6/K7与四个保存REFERENCE scope存在准确物理对应：

| 原目标选择 | REFERENCE scope（均comparison-1） | scope的来源选择 | 完整候选数 |
| --- | --- | --- | ---: |
| 78aa…/K6 | 41cf4ec… | c3d…/K15 | 6 |
| 78aa…/K6 | d552dd6… | 833c…/K24 | 4 |
| 78aa…/K7 | 67d54a8… | c3d…/K16 | 3 |
| 78aa…/K7 | 315d4fc… | 833c…/K25 | 5 |

对应按现有Handoff的八字段`original/pageContext/pageSha256/pagePath/instanceKey/actualArguments/formalParameters/argumentBindings`逐值核清；K6/K7是不同调用点且参数不同，不得互借。物理相同只证明选择调用对应，不证明两个用途本体全局相同。原REFERENCE中的scene错误等诊断保留，不能据候选桥把整份原R升级为有效。

**现有消费者的两个具体限制。** Composition的`appendFrozenEndpointScopeCandidates`把关系原task与selectedSource/currentTask要求相同；外层`withFrozenEndpointScopeContexts`又按target去重。故不能仅删same-task判断，也不能给342写四条重复target。现有sharedSelection的target↔实体候选绑定不等于target↔REFERENCE scope的绑定。

**拟议最小接法。** 仍在现有Composition当前上下文/冻结候选消费者内分派两种已证形状：

1. REFERENCE产生的目标：从原nativeRef、原response位置和它自身已认证comparison取得归属，核该comparison的准确selectedSource及完整候选。不改目标为LOCAL，不接别的comparison；无法唯一对应则拒绝。
2. LOCAL目标：以其准确sourceObservation选择为左端、scope实际选择拥有者为右端，用已有捕获/physical correspondence认证。调用`sharedSelectionOrigins`时必须先用真实上游表示做纯模块探针，不能把REFERENCE身份改成LOCAL。原REFERENCE自身也可携带已认证SOURCE_SELECTION。整对task可能有K6/K7多个匹配，必须先按本项targetSelection与scope.selectedSource/selectionKey过滤，再要求唯一；不能沿旧整task size==1前提直接接入。全八字段、左右选择和原调用位置/实参都匹配才接入scope。
3. 一个目标可绑定有限多个scope。保留旧单scope格式及其字节；新私有声明采用语义合同`ontology-native-source-selection-scope-bindings`，每target一项，内含scope列表。每项明确referenceTaskRef、comparisonRef、selectedSource，以及需要跨用途时的targetSelection；来源证明由程序从认证捕获计算，不接受外部“已验证”标志。
4. 全部scope先独立认证，再合入全部必要候选。只按准确typed地址及当前definition SHA识别重复；同地址不同值拒绝。保留各scope原顺序及各用途出处；同一候选跨scope的多份归属在程序侧保存，不能借去重跳过其中一份认证。
5. Material先继续消费现有七字段候选附录；程序侧scope证明不直接塞入附录扩大模型合同。多来源若不能无损映射成现合同，先固定真实拒绝和最小字段差额，不静默删归属或任取一个scope。准备与saved采用重建须经同一确定次序、Policy及12项输入全等。
6. 新私有文件沿既有SeparatedFileDeclaration冻结。当前Runtime的frozenEndpointScopeDeclaration只接受两种旧schema，已确认新语义声明会在default拒绝；故F2必需在该既有switch增加准确分派，并由同一Composition候选消费者核新闭合集合。文件可冻结不等于消费者已分派。旧入口/旧声明不追改，不另建runtime；没有证据不改采集、首轮Schema、Handoff分析算法或全局存储。

**必须先核现有修订权限。** ea除了端点，还要核条件文字与引文矛盾；现scopedText条件修改要求`fieldOperationBindings`，工厂需问题operationRefs指向真实完整actions。现在尚未对本目标实际准备证明它具备该绑定，不能承诺“只添一个fieldPath就能修”。342现NATIVE_REPAIR仅准现有端点、carrier、获准描述/条件动作结果文本和出处；不能新增关系、第二终点、联合对象、条件，不能改mechanism/limitations/cardinality。

**表达能力门及停止条件。** 先零模型准备两个准确目标，核当前前像、完整候选、用途、操作绑定、允许字段和实际Schema，明确是`PREPARABLE`还是具体缺项。真实修法如需先裁决两来源表达，后续由一次有限阅读/独立核对给意见，不预填应拆两条。若结论需要拆分/新增字段或scope不能表达，就固定一条真实提案的合同拒绝，另列最小有界设计与工时；不删掉一个来源、不强改其他文本凑现合同，也不铺后续发布。

每条方法须核业务事实、实际地址/字段方向、主与条件出处及非目标保持。已有准确问题可直接CORRECT，再核实际后像；不能用另一个正确关系代替。方法通过才沿已实现saved-method采用、一次累计发布及新JVM重建，不重新实现968已通过主链。

### 13.4 F3：旧整对象资格与有限身份凭据的设计撤下

真实旧消费者 `projectIssueGuidedMembership` 仍要求所有依赖 EFFECTIVE；`MEMBER_REVIEW` 仍核完整 definition，`withExistingClaimReview` 的回执为 NOT_APPLIED。这些是当前代码事实，不再是新结果的前置规则。

撤下为解除这条递归门而建设 `IDENTITY_FOR_THIS_RELATION` 私有资格、逐端点凭据和新的分项认证协议的目标。关系读取只需要准确两端定义、用途、各自条件和原状态；模型对本次实际主张给通用阅读意见，不用先把端点全部属性或行为审成 EFFECTIVE，也不把一份意见扩成整对象正确。

2026-11-14的零模型核查确认 EA719、9685b883、退货1362fc 原CHECK有当前后像、actualUseReadback、semanticChecks 和完整 recordReview，六个端点定义SHA与当时目录相同；finance旧答只有PATCH意见及自由reason。原件保持，不能补写finance的结构化接受，也不能把三份较全旧答认证为新阅读已经完成。见13.8原核查。

### 13.5 F4：基数专门修订不再是当前任务

撤下因为端点/方向改动就必须追加两侧 cardinality 权限、数量方法门及专门采用例外的目标。数量是模型可以声明的关系内容；允许未知、多条关系及各自条件。程序不按固定端、业务类别或“通常一对多”计算应答，不要求某个预定数值。

旧 native Policy 没有普通 cardinality 白名单；旧 savedReferenceCardinality 与 native maximum 的值形状不同。这些实际合同差异仍用于旧件严格读取，不能改原答、补零或借文本PATCH转型。已有未采用数量及 SCOPE_UNRESOLVED 原样保存；新生成复用通用识别/阅读意见，不为本项再建基数修订协议。

### 13.6 F5/F6：最小续接、一次累计验收与完成边界

F1逐项准备成立后，才按物理角色节点生成依赖图/有限预算：历史已有答、已修局部值、零派发、READ/CHECK、必要CORRECT/CHECK及失败均区分。预算读取沿原Store/稳定目标；已封余额不重用，原3/3＋1不重置。当前968和835已耗尽，不因新版本、模式或run再获轮次。本节没有新的派发授权或固定总调用数。

F5只做真正缺结论的合法职责；缺答不变NO_LINK，已有独立正确信息不反复阅读。新首轮输出若改变，只沿真实依赖重新准备第二轮；局部纠正不冒充已补齐首轮任务。F1未过不阻断独立F2/F3，F2方法未过不展开其合同下游，F3未过不提升整对象。

F6以最新累计结果发布一次，结束写进程后用新JVM认证五文件、原答、CHECK、范围、来源和账本。逐值核835核心/未证数量、968后像、59da/退货/财务已修值、非目标记录、四修复/三对/七事实保护实物及其原状态；不重新定义golden。数据通过后才用既定模板验图及点击，候选与已采用分项分别展示，不拼旧图。业务错答、真实缺证、缺接受和仅未验收分列。

正常有限批复用同次认证，准备/一次累计执行发布/独立读取按操作安排，不按记录重开大JVM。Java17和现4GiB堆不自动增加；记录输入/Schema/回答、读取量、墙钟及RSS，不缓存祖先大树、不减来源核验。现三过程约467/638/593秒只是该输入实测，不当作新功能性能保证。只跑直接相关测试，无全仓套件、395重读或新源码分析。

**后续已核约束。** F1已完成；78个依赖原答可作为历史输入，但合法R关系为0。旧MIXED调用分派和容量表示需要薄修，不能因此承诺F5只剩接线。实际空B菜单、原定义交付及逐门续接规则见13.8；没有合法binding时保持无菜单及原诊断，不派发、不推NO_LINK。

### 13.7 最小文件边界、推演及验收

| 现有职责 | 最小拟改内容 | 条件与不改内容 |
| --- | --- | --- |
| OntologyConfiguredRuntime | F1显式当前准备意图与旧严格模式分开；私有回执、准确来源/范围/新旧身份；F2新声明准确分派 | 不改旧frozen/全等门；F2只在现有schema switch接一条新语义分派，冻结复用原路径；不调用Provider |
| SourceAnalysisCliCapabilities | 仅对实际实现的F1参数/查询说明能力与无状态副作用 | 不预告未实现能力；CLI摘要若现合同不足另固定直接差额 |
| OntologyReviewedComposition | F2双形状/多scope准确认证、同序合入、权限重建；F3有限身份/关系消费 | 不按名称去重、不制造Member接受，不新增业务后像；先真实材料门 |
| OntologyRefinementMaterial | F3必要时独立有限身份READ/CHECK合同；保现证据/无坐标判断/旧完整Member语义 | F2优先原七字段附录，无法无损表达先拒；旧请求不追改 |
| OntologyRecordCorrectionPolicy（条件） | 仅确需native数量修订时有限typed权限/apply，与Material/Composition共用类型 | 当前仅核口径不改此类；不通用JSON Patch |
| Publisher/Reader/发布门/Loop/CLI摘要拥有者（条件） | 仅真实小探针证明新回执/冻结/输出不能重建时，按确切合同配套 | 不预批全部文件；不把新载荷塞旧schema，不另建运行/预算框架 |

**负担约束。** F1不发LLM；F2补完整必要候选可能增加模型输入，多scope的候选登记总数不等于同数量的新实体或全文副本，去重只能按认证身份/值且保全部用途。实际出站逐项计候选定义、必要源码、前置和Schema新增字节，程序证明/哈希/账本不随之发送；不能为控体积截候选，也不能因此附全目录或全历史。F3只带本关系实际两端和必要出处，不从端点递归恢复祖先/全部任务；新回答合同的上下文与Schema开销须实测，不承诺识别率或RSS下降。没有证据要求改变上游采集、重新组织全部首轮材料或新增阅读层。

依次推演：保存值/原答→候选与操作归属→真实Material/Factory/Scope零派发→允许范围内的真实提案及实际后像CHECK→采用→Publisher→新JVM Reader→同一查询/视图。当前已完成前两项的保存数据及静态拒绝核查，**尚未完成两新目标和新有限身份的真实准备/采用门**。推演用隔离副本与中性scripted Provider，不伪造Verified类型；合法正例和错误隔离均须有实际返回。若正确业务答案不能表达，就在该模块门停止，不继续堆预算、恢复或HTML接线。

未来测试优先复用：OntologyPreparationAuditCliTest、OntologyFrozenConfigurationCanonicalContractTest、OntologyFrozenRepreparationDiagnosticTest、OntologyNativeFrozenEndpointContextTest、OntologySharedSelectionOriginTest、OntologyNativeRecordContextsMaterialTest、OntologyNativeIssueRepairTest、OntologySavedRepairMethodPairsTest、OntologySavedReferenceCoreProjectionTest和正式artifact/新JVM夹具。仅补：旧严格/新当前准备分离、REFERENCE自身comparison归属、多selection多scope及交叉参数、操作绑定缺失、同址异值、同序权限重建、实际native有限身份来源、弱主张误核、部分身份不提升整对象、native基数真实类型及旧合同拒绝。本轮未运行这些测试。


<a id="zero-model-continuation-design"></a>
### 13.8 零模型核查后的最薄续接：先保历史，再证明合法关系可用

**最初零模型核查边界（实施前）。** [实物验证报告](../../reviews/current-continuation-zero-model-validation-20261114.md)完成了真实保存值→实际生产纯消费者的调用。代码未改，Provider、预算、业务及run状态写入均为0。此处是生产整改设计，不是新采用结果。当前297741的EA719、342两个子关系、835引用核心、968、库存、退货、财务已有修订及四修复/三对/七事实全部保持；基数、整对象和全局判同未随本轮核查升级。

#### A．先区分三个输入身份

| 输入 | 程序做什么 | 输出及直接消费者 | 不允许的推断 |
| --- | --- | --- | --- |
| 原78份outcome/raw/started、原snapshot与来源 | 按原拥有者、原fast身份、范围和原合同认证；逐份消费释放 | 合法历史语义输入，交既有Prerequisites及B的端点出处消费者 | SUCCEEDED或结构合法不等于所有记录可用 |
| 当前normal请求 | 按当前实际材料/Schema/提示/配置另算身份 | 当前准备回执及以后真正的新调用；与旧答是否精确复用另判 | 旧fast不改成normal；当前审计未保存完整current字节，不能说只改了速度 |
| 原合法记录/旧诊断 | 保留逐记录validReferences及原问题 | Assembler仅从准确scene的合法关系建立availableBindings | 12份合同完整不等于业务已审；66份不完整不整体升级 |

78份为70R+8C。实际合法记录346条中332条计算、14条其他R类别，relations为0；26份R提出的53个binding仍被原检查隔离。引用问题、scene、owner等不能一概当业务错误，也不能一概忽略。优先使用原捕获认证，不要求它先命中新请求缓存；完整来源仍由正式入口核，不以本轮纯值探针代替。

#### B．MIXED按原合同认证完整范围，再选择所需记录

原联合3e981的`readingKind=null`是合法MIXED：含R/C/B阶段及一个LOCAL前置。现有Reader的混合header/coverage检查已接受真实值，错stageKinds拒绝；Runtime和Executor却把null当COMPUTATION，随后要求无前置、只核C成员。这是已经由原元数据与真实控制流证明的程序限制。

最小接线仍在`resolveScopedCatalogPrerequisite`与`authenticateScopedBusinessPriors`：

1. 从已认证request、冻结拥有者及发布profile区分LOCAL、REFERENCE、COMPUTATION、MIXED，不凭null推单类。
2. MIXED复用已有`reopenScopedCatalog`合同，核全部原stage、前置、scope receipt、manifest、发布者、逐成员kind及完整输出成员摘要。旧null和原request字节保持。
3. **完整认证后**才投影本次B准确依赖的合法R/C记录；不能只核R/C子集却沿用整个联合输出摘要。原失败/缺答B不成为新语义前置，不能重复登记同一task。
4. 复用现`PrerequisiteRun`的五项引用；没有证据要求改RunInputs、发布格式或Store。下一正式查询仍重新认证来源，不能缓存旧目录大树。

直接测试须同时有真实混合正例、旧单类正例、错stage/前置/来源/重复task拒绝；再走正式B完整准备入口。本轮只完成header/Codec/值/菜单消费者，没有执行完整新B来源基础认证。

#### C．不能把“接得上”当成“有合法关系”

真实B `0011db44…`准确依赖LOCAL9828、LOCALc0e7、R0b455及C62ab。现Assembler实际返回空菜单，因为R comparison-3既无binding，也无法从合法relations取记录。旧R说缺候选定义；实际631,310B输入中五个完整定义已交付，原提示与Schema都允许判断/选择。不能改采集来补已有定义，也不能把它解释成合同禁止选择。模型内部没有利用定义的原因尚未证明。

因此F5下一道业务方法门必须缩到**一条真实来源选择：已有输入→真实关系结论→原Validator合法记录→实际B菜单**。若仅错源且能机械恢复，先按程序定位生成准确候选，并沿已有语义接受规则处理；若缺sourceMatches、关系、handoff或赋值等业务判断，后续需要有限真实阅读/纠正及独立核对，程序不得补写。

第二层已采用关系不自动成为第一层该comparison的完整绑定：它未必覆盖来源匹配、交接、字段赋值及scene。只有准确原地址/位置/作用范围和逐项接受都能对应，才论证复用；不得按名称找一个正确关系补回原raw。方法门未通过时，停止相关B派发和后续接线，继续独立F3/容量工作；不将缺答变NO_LINK。

后续预算重新区分旧合法前置、原隔离记录、43容量、9选择/来源、4真实旧失败、80个B的实际依赖和18空菜单。类别数不能直接相减成为调用数。当前旧800段算术余额11已封，实际可派0；本轮无新授权/预占，三轮/3＋1和已耗用追加保留。

#### D．超限先减机械重复，不删业务

真实2502a752含13个LOCAL前置，原呈现1,141,397 UTF16，硬上限1,048,576。输出Schema105,692B另传，不计这个UTF16门；字节门10,000,000B原未超。308个正文文本无完整重复，先验629,129B包含必要业务回答，现投影已省63,604B，不得再算收益或整块删前置。

隔离表示共享13个重复901次的task地址，并将754条证据重复的四字段名集中为列头，**保每个原值及顺序**：完整UTF16变1,036,178，净省105,219（约9.22%），余量12,398。真实Factory容量函数接受；逆变换恢复完整input与依据SHA相同。旧restoreReading拒绝新表示，生产尚不支持。

实施前再次核对发现：上述Python原型按任何名为taskRef/evidence的字段递归替换，超过本设计的注册路径要求。因此105219 UTF16只是原型结果，不是生产承诺；须先在真实单包上按封闭合同路径重测，包含必要格式说明仍过容量门才进入六处接线。业务自定义字段即使同名同形，也不参与。原件不回写，订正与新测量另存。

注册路径前门的最终表示明确将30个引用位模式、48个证据槽模式放入模型输入，并说明仅这些位置使用编码；业务自定义同名字段保持原意。13个地址900处引用及754条证据可逆编码，当前task原值保持。完整逆变SHA仍为b0090867…；连路径声明和292 UTF16说明后的呈现算术为1,043,099，余量5,477。较早未把路径边界显式交给模型的192字说明版本保留，但不作为实施目标。此为单包隔离表示门，不是Factory、来源授权、正式冻结或Luna理解验收；真实实现须再次计量。证据：[显式路径实包投影](../../../.workspace/current-source-selection-method-implementation-20261114/z2-registered-capacity/registered-capacity-declared-paths-report.json)。

拟在原Projection拥有者注册语义规则`ontology-model-reading-with-shared-prior-references`，延续现模型表示/完整认证依据分离：

- 字典只替代已登记的task引用字段与typed引用中的task分量；任意同字面业务文本不做全局替换。证据列式化仅作用于准确四键形状，额外/缺键、null、缺失和重复用途须无损表达或保原形。
- 严格记录字典/列形、原依据SHA、模型表示SHA及变换计量；恢复检查索引、形状、拥有者、每个值、数组顺序、重复操作数及出处。不能以“恢复了大部分字段”通过。
- Factory准备、快照恢复、收据重核和Validator均从同一恢复结果消费完整依据；模型仅收新表示。取得新指纹，旧rule、旧原答和旧摘要严格保持。
- 同步Runtime的配置/冻结规则、FrozenSourceRouting的流式选择、ExecutionContext及Executor的准确规则分派。已有多处只认旧reading常量，不能只改Projection/Factory。语义格式说明若新增，计入真实UTF16再验；余量不足就拒绝，不提上限。
- Publisher/Checkpoint Reader优先沿已有Factory验证入口工作，不预改格式。小夹具正式写入/新JVM如果揭示必须改其他消费者，先固定实际拒绝和最小协议差额再追加。

**本轮实现及验证状态。** 已按上述六个既有职责接通新规则，并保旧规则严格分派。新规则在冻结中额外绑定独立shared-prior-reading提示摘要，normalizedConfig声明、流式routing、执行上下文、当前预算冻结和历史前置核验使用同一选择；旧规则不新增该摘要字段。程序同时校验TASK/RECORD封闭scope分支，未知形状不借同名字段编码。实际脚本Provider四阶段、正式发布及新JVM回读通过；74项直接检查最终通过。完整当前采用和业务未随此工程通过升级。

真实2502包以正式JAR调用同一容量函数：新呈现1,043,260 UTF16、上限1,048,576，含453单位新说明及路径表，余5,316；模型input1,149,178B。完整依据SHA d8d114cb…与原值相同、sourceMap不变、输出Schema不变。512MiB堆模块进程1.77秒/RSS292,134,912B；未构造Provider、未恢复整manifest、未重新认证完整材料授权。详见[方法与工程交付](../../reviews/source-selection-method-to-binding-menu-20261114.md)。其余42包与真实Luna新表示语义门未验，不能将单包模块/小夹具成功当全范围当前准备通过。

每个任务按需展开，逐份释放，不保78份完整outcome及sourceMap副本、不构造全批manifest。该单包恢复证明不等于Luna理解不退化；其他42包先有界测量后分类，不能宣布43项均已可派发，也不能为吞下最大包无界扩大上下文。

#### E．F3优先消费原完整核对，物理定位不扩大接受

旧核查事实保留：EA719、9685b883、退货1362fc原CHECK具有当前后像、两端actualUseReadback、semanticChecks和recordReview；六个端点定义SHA与当时目录相同。finance491仅有PATCH意见与自由reason，不能补写接受。968的5b883后像、778aaa CHECK及d0f1ae raw均保留；原amendment没有完整保存actualUseReadback。

Z3零模型复核发现旧helper在native relation=null时返回空；若直接放开四个端点路径，`projectIssueGuidedMembership`会把968/退货整行含原quantity推成EFFECTIVE。该结论来自隔离依赖收集及源码分支推演，不表示生产发布已经发生。原retained-core仅支持其特定实验来源，不能伪装成三条旧native的现成载荷。

原设计据此提出新的有限角色载荷/收据分支。**这项新增资格与采用接线目标现已撤下。** 递归整对象门从新READ/意见发布路径退出，不再通过建设另一种身份凭据修补。旧已接受关系/核心仍按准确原合同重建；原未采用数量、scene及behavior问题照存，不因地址准确或旧模型同意变为整对象已审。三个旧behavior引文可唯一定位只证明物理回取，不触发新审阅/修改任务。

#### F．最少接点、负担和逐门继续条件

| 已定位现有文件 | 最小职责 | 实施边界 |
| --- | --- | --- |
| OntologyConfiguredRuntime | 原MIXED分派与完整成员认证；新投影配置/冻结绑定 | 复用旧入口，不改旧request和旧frozen，不新建框架 |
| PersistedOntologyRunExecutor | MIXED正式前置消费；历史语义与新请求身份分开；新投影执行/恢复规则 | 保来源/状态/逐记录隔离，不因有raw升级全部记录 |
| OntologyModelEvidenceProjection | 新可逆地址/证据表示及严格反解 | 正文、业务值、诊断、权限和顺序不删 |
| OntologyRequestFactory | 选择规则、实际出站、收据/指纹及捕获恢复共用 | 旧规则严格；容量按实际提示单位，不单看JSON大小 |
| OntologyFrozenSourceRouting、OntologyUseExecutionContext | 流式冻结及执行规则精确传递/准入 | 已有常量分支的有限扩展，不增存储格式或公共Agent方法 |
| OntologyReviewedComposition | 当时拟议旧CHECK有限角色消费；该新增资格/采用目标现撤下 | 仅保历史已接受决定重建，不改Member/基数，不把NOT_APPLIED当采用 |

这是分支合计七个**候选生产职责**，本轮一个也未修改；不要求先把七个全部接完才验证业务方法。旧答R2恢复已具备，不重复实现。Material、Loop、Publisher、Reader、发布门仅在有限载荷/现合同真实拒绝后追加；来源选择本身缺业务结论时先走已有真实方法，未证明前不预列整套新调用链。

验收顺序：历史/混合正反例 → 单包编码/恢复及实际出站 → 有限旧角色正反例 → 一条真实合法binding方法 → 精确受影响差集和预算 → 累计发布/新JVM。独立分支可准备用例，Java重型串行；只跑直接相关测试。前三类零模型工程通过不能冒充第四类语义通过。

生产实施条件估时：混合/历史2—4小时；表示及选择器3—5小时（只含本包和直接测试）；F3有限消费2—4小时，正式新载荷差额另列；单条binding方法准备1—2小时、未来模型另计。其他42包、缺结论范围和正式合同尚未闭合，不给整个F5固定完工数。实测上下文、读取/解析次数、耗时和RSS；无加堆、全局物化、祖先缓存或来源核验减项。零模型只能证明信息恢复和程序检查守恒，不能证明新Luna答案稳定正确。

#### G．已授权实施的方法门：复用现有候选核实分支，不重发必失败的R2

用户已批准先一条真实来源选择、慢速Luna阅读/独立核对，再必要生产接线。方法仍只验B0011db44、R0b455的comparison-3；R原任务实际包含三个comparison及四个LOCAL前置，保同一task身份时不得删成一个comparison。其他场景的新输出只保存候选，不自动升级或覆盖现297741。

派发前进一步核实：该场景的五个来源实体、三个当前实体及K1观察均因旧QUOTE_MISMATCH不在validReferences。R2的sceneIdentityValid/endpointValid要求这些前置已合法，因此**仅让模型改选项仍不可能产生合法binding**。这不是新的采集缺失；现有corroborationEligible第二种规则已经允许对这组仅受准确旧引文问题影响的候选重新核实。复用现`ontology-use-reference-v3-corroboration-v2`及完整单元菜单，不硬改validReferences、不伪造已审标记、不新增首轮回答Schema。

隔离方法准备从真实R2捕获恢复完整basis，逐值保正文、原LOCAL回答和诊断；调用现发行evidence units、按body登记菜单、候选核实、Projection、Schema/Prompt、容量及指纹拥有者。菜单登记会给body增加程序字段，故核正文守恒时只剥离本次确定新增菜单后比较，不能将合法登记误判为源码改变。该材料副本不冒充完整Runtime的新来源资格。方法通过后再决定是否需要公开的有限捕获准备入口，不能先恢复整个技术基础来做单条试验。

独立核对的单位必须是**本次实际binding**：sourceMatches、实际两端及方向、reference字段、handoff、sourceEffects和各自条件。现existing-claim核对只接受relation本体/两实体对应，不能拿它的SUPPORTED宣布整个binding通过。方法先在隔离副本使用程序按真实新输出枚举的准确问题位置及原值，核对输出仅有SUPPORTED/CONTRADICTED/UNRESOLVED及理由，不产生PATCH、不给正确答案。完整原材料只交一份，程序已核的定义存在、出处登记及地址解析不再由模型重新填写。此有限只读核对格式是方法验证载荷，不是已经注册的生产合同；若方法有效，才在原核对职责做最薄迁入。

先冻结实际新请求及核对规则，通过禁止Provider的准备检查，再沿现不可变后继段为本批READ/CHECK各留一个物理启动、总2次、并发1，default/fastMode=false。旧链叶76a079…已用1/1且无在途；保持原31个entryIds、sourceBasis、全部三轮/3＋1。禁止挪用旧封段算术余额或自动重发。新READ经原Validator和snapshot后，真实B assembler只替换准确R依赖，其余LOCAL/C原值不变；独立CHECK通过且实际菜单正确才算方法门通过。原答存在但Validator无合法关系、关系支持不足或菜单仍为空，分别保存真实原因，不进入全量下游或HTML。

**格式根因门的实际订正。** 首次normal READ没有业务回答，raw为max_output_tokens且生成token为0。Sol/ultra及根任务独立核实际Schema：45个enum节点共1254值，731个unitKey与372个旧sourceRef同时保留，均真实可达、无可共享完整enum、无重复完整证据登记。它已违反[官方1000枚举上限](https://developers.openai.com/api/docs/guides/structured-outputs?api-mode=responses)，现`requireProviderCompatible`仅核关键词/形状，未核总预算；不是答案太长的证据，也未证明远端唯一内因。

方法副本的最薄等价修法只替换有限unitKey叶的编码：从同一已登记731个字符串自动按精确长度分三组，有限字面trie pattern加minLength=maxLength，模型仍返回原字符串/原字段。其余Schema还原后整值一致，所有正文/输入/提示不变，枚举总数降523；实际Networknt已接受731个原选择并拒15431个非成员/边界/换行控制。长度守卫用于跨实现防额外尾字符，不依赖某个正则引擎的`$`行为。当前生产拥有者许可缺maxLength，真实门准确拒绝；本次仍只在隔离适配器验证新编码，不宣称生产已具备，不为跑方法先改全套冻结/发布。新Schema取得新指纹，原失败/原Schema原件保留。原阶段唯一剩余1槽不与新必要READ/CHECK的2槽相加：沿准确后继授权封掉旧余量，保留原失败和全部历史；这是已证根因编码改变后的必要方法复验，不是原样重发。若格式/方法通过，再论证原WireContract及明确新规则选择、派发前总预算门的最小生产差额。


**业务方法与合同桥接的实际门。** 等价Schema的新真实R3回答已返回，不再是格式阻断；但comparison-3的entity-14实际为采购订单，READ和CHECK却都当作候选生产页的请购单，引用查询按钮片段，原Validator合法relation为0。完整源码、准确K1和定义已经交付，不能据其错误理由声称必须重采。程序没有错映射entity-14，也不能接受模型自己声称的“缺定义”。这两份原答保持；不沿该同形大任务继续叠提示。

后继单K1角色方法使用自己的实验身份，程序从准确selection实参、获准同页单元唯一定位原调用，旁置8个原候选完整定义，261份原正文完整保留。两次慢速Luna分别阅读同一输入，盲CHECK不看READ；两答共同选择entity-14、entity-5、CURRENT_REFERENCES_SOURCE、linkNumber、number。经原Frozen Source的事件发出和实际接收代码独立验收，有限核心是采购入库单linkNumber接收所选采购订单number，不是数据库写成功、唯一性或基数证明。READ声称缺明细被实发定义反证；赋值放条件、CHECK额外明细均不自动接受。

这项有限通过不等于原完整R3/B可用：原B拥有者只消费准确comparison的合法relationRef及其sourceMatch、entityChecks、原前置和来源证明；不能开发者把角色JSON拼入旧R3、手写YES/CONFIRMED、复用坏handoff或伪造Verified。下一道门是把真实方法原答交实际消费者，精确记录最小合同差额；可以沿现纠正合同让模型形成真实后像，或在有据设计后新增明确有限合同，但两者都必须保原raw身份与接受范围。当前方法启动累计5（1格式失败＋R3两次未通过＋单K1角色两次），不是此前3次上限仍未变化；每次新必要方法用独立不可变授权后继，原历史与失败保持，不复用封段余额。

**角色方法到现有消费者的必要交接。** Sol/ultra复核实际Factory491/514及B筛选代码后，优先选择已有correctionFeedback职责：交两份真实角色原答、准确K1物理卡、旧真实R3及原Validator问题，均作为待核线索；模型重新形成一份真实R3原答，不由程序填YES/CONFIRMED、端点或handoff。提示只复用现有feedback资源，不逐例加业务提示；全部原comparison、源码、LOCAL值及R3回答Schema保持。方法preflight已验证实际Provider输入含逐值相同feedback，777759 UTF16、828880输入字节，未超原容量。

本次是新的隔离交接身份，不冒充已认证nativeTarget；正式Factory的nativeTarget与SCOPED_READING_PROJECTION组合仍明确拒绝，列为通过方法后才可处理的准确生产差额。若新真实R3目标relation合法，原B本来允许消费部分有效Snapshot，无须为了identity/handoff全部合法扩大方法门；独立CHECK仍需核本次实际要使用的业务分项。两者必须分开报告。新必要READ/CHECK另留2次、并发1，累计方法物理上限7，保前5次和封段历史；不是重发相同请求，也不重置原Native纠正轮次。

**桥接减量及已知失败边界。** 首次桥接的隔离helper在Provider前复制整个launcher文件导致512MiB堆不足；仅helper改为流式同算法SHA后通过，不加堆、不改生产。随后一次物理尝试被本地沙箱拒绝app-server初始化，保失败并计账；正确权限下的新尝试仍在生成前max_output_tokens，0token。其Schema与已成功返回业务原答的版本逐字相同(93fe119…)，未触发本地1048576 UTF16门，不能再宣称是同一枚举问题或唯一token根因。

Sol/ultra与根任务核出feedback55418B中包含无关旧comparison和完整程序校验台账，并重复了base已有的8个完整定义。后继方法保持全部base、3comparison、全部源码、4LOCAL、实际角色两原答和精确K1物理卡逐值不变；模型只交本目标旧comparison、原typed引用和原显示字段，完整定义仍可在原LOCAL逐值回取并核SHA。旧全raw/validation私有保留，名称不能参与重绑。已证这类程序台账/重复表示可去除；未证明减量一定解决远端错误。新身份继承准确预算后继，只为必要READ/CHECK留2槽（方法累计上限9，前7次含失败均保留），不复用旧剩余1槽、不重置目标历史。失败不原样再发；业务与B菜单门仍须实际通过。

**Z4有限方法门实际通过与迁入边界。** 精简桥接的真实R3取得1条合法`/comparisons/comparison-3/bindings/0/relation`；新实际后像CHECK接受所选source/entity/current、关系及handoff，拒绝错targetIdentity。随后新进程从真实保存raw重核完整旧报告，原B0011 recipe经实际`SnapshotIndex/assembleScopedRelationBinding`得到`availableBindings`大小1，方向为当前入库到来源订单，两端和原共同字段核心准确。原B值从0到1，不是手拼候选或替代业务例；边界见[方法验收](../../reviews/source-selection-method-to-binding-menu-20261114.md)。累计9次物理尝试均终态；758生产、17当前正式实物、6374原历史文件摘要保持。此时尚未改生产。

必须分开有限关系与完整binding：targetIdentity错误、非选中候选理由错名、数量scope/可选性及全保存路径没有随合法关系升级。实际B只将合法relation及所选端点/来源证明列入菜单，不要求整R3 contractComplete；本方法不伪装整reference合法，不自动批准B执行/全局采用。后续按原Z1–Z3做已批准必要接线；Z3若没有能保存有限旧接受的正式载荷，按原门保留准确差额，不升级整行绕过，也不先增加发布格式。

**Z1在改动前核准的准确分派。** 原3e981的run-state确为FINISHED，run-output executionComplete=true/contractComplete=false；保现FINISHED门不动。readingKind=null并不总是MIXED：原纯计算/null仍须沿计算Reader且没有LOCAL前置。按现Executor既有isScopedMixedCatalog语义判断CATALOG＋null＋完整selectedTaskRefs里存在REFERENCE或BUSINESS_BINDING；不能用affected子阶段（可能仅C）误判原混合producer。Runtime同一准确谓词，保原savedKind=null和原prerequisiteRuns。

仅MIXED走原reopenScopedCatalog和严格MIXED header/stageKinds认证；纯C走reopenScopedComputation。阶段为全nonLOCAL或准确已冻结affected集合，逐outcome.kind必须等于manifest对应任务kind；不能假设都REFERENCE，也不能容纳LOCAL进catalog。错stage、错范围、重复task、错来源/摘要仍拒绝。直接反例复用OntologyUseConfiguredRuntimeTest现有默认混合全链fixture，在已完成parent后新起准确B continuation，start穿Runtime、execute穿Executor；纯C/null控制来自现KindContract夹具，不另造存储框架。

**Z1真实configured纵切先发现的共同协议接线差额。** 新测试复用原MIXED父流程，先订正夹具过期的URN期望后，父发布仍在Factory587拒绝，尚未到B child。保留一次测试tmp并读取现有私有execution observation，取得准确堆栈：Factory.requireScopedRelationResultBinding→Publisher.validateMixedScopedOutcomes→Executor.executeScopedMixedCatalog。正式1659个classes与原JAR逐字一致，排除混载；无新业务调用。

Sol/ultra进一步核同一父冻结：v38/DISTINCT/null声明selected-quotes catalog；三份实际R的prepared outputSchema却都是R2。Publisher按同一DISTINCT规则重建selected-quotes，Schema字节必异，准确触发同一Factory587。原因在Executor.prepareScopedReference普通分支硬编码R2；单类REFERENCE已按现forOrdinaryReading选择，affected也已有准确binding.referenceProtocol。最薄修法只将普通分支也改为`ReferenceReadingCapability.forOrdinaryReading(binding.firstLayerValidationPolicy()).referenceProtocol()`；旧validation-v2仍选R2，affected不变。提示/Schema内容和选择规则不另改，Publisher全等式保持。由同一真实CLI用例先验证父可完成，再验证B child两读取门；不能把早先父失败算mixed读取已复现，也不能为绕过问题换semantic配置或手改答案。

**Z1发布/重开必须同义分派：确定性必要追加Reader。** Runtime/Executor修正后新child准备通过；fixture新增JSON模式与affected coverage-v3策略须在首次start前按既有fixture备齐，这是测试装配差额，不修改生产门。随后实际执行到发布，在现有私有观察取得精确Reader1074→reopenScopedComputation365→Publisher752堆栈，证明第三个相同误分派。此时才按用户既有确定性修复授权追加OntologyCheckpointReader.reopenBusinessPriors；不追加Publisher、不放宽policy、不新增格式。

Reader只用已核payload的coverage完整finalTaskRefs与当前manifest分派null：含R/B走原reopenScopedCatalog，纯C保持reopenScopedComputation。该线索不替代认证；随后必须完整重核MIXED header/coverage/results/source-map、stageKinds、前置、source/evidence/manifest与projection。MIXED的priorKind=null须对应selection.kind=null；全actual refs及原prior.outcomeTaskRefsSha256含C/R/B，重复检查保持。每行kind核manifest对应成员，mixed禁LOCAL；C格式检查依据实际行kind。只对L/R/C建立可用snapshot，使用actual kind；parent旧B仍保在完整认证outcomes/VerifiedPrerequisite，不删摘要成员或伪造当前B来源。

Z1直接configured纵切已通过，最终26项相关检查通过；正式Java17 package完成，三个既有拥有者之外无class变化。旧正式JAR保留，17当前实物和6374旧历史逐文件摘要保持。具体证据见[方法及接线交付](../../reviews/source-selection-method-to-binding-menu-20261114.md)。

这完成的范围是B准备→执行→发布→直接artifact新进程回读。另一个旧Refinement.readScopedCatalog会拒prior B，且无跨旧/新B shadow；该后继输入投影差额按真实依赖另核，不在本轮顺带改OntologyRefinementInput或NativeHandoff。当前Native caller不自动展开全部prior，没有证据要求增加通用shadow。Z3有限输出门和Z2另一大包保持原状态。

## 当前准备与两采购先行实施接线

> 历史只读：本节记录旧版本的实现、原决定或当时未完成的设计。旧合同只用于认证其原产物；其中旧实施目标、校验门和调用安排不再约束新阅读，不据此继续接线。

已批准按[先行执行计划](../../plans/current-readiness-and-procurement-execution.md)实施P0–P4，保留前文全部原状态。当前P0进行中，P1/P2直接反例准备；真实启动和新业务发布0。F1基础修改范围订正为Runtime、Capabilities、Executor及Factory：实际R2历史控制需准确只读恢复，当前normal准备与旧fast原答分开。F2仍沿Composition/Runtime接真实归属和多scope；Material/Policy等不预改。新current-readiness回执不能用于收口。逐门状态由新执行计划及progress记录，不将本次批准写成已通过。

### 当前准备与多scope的实现约束

历史控制按保存prepared、原执行身份、原firstLayerValidationPolicy、原raw和完整报告重核；当前请求显式normal独立准备。Factory新增准确R2只读分支，旧R3方法保持。当前冻结可与旧实现摘要不同，但来源、原冻结完整字节、manifest逻辑身份、任务范围、原前置及Store仍须认证。历史R可用于当前B的材料准备，必须单列historical/current依赖及条件预算，不能标作新normal已完成。新回执保存executionAuthorized=false，收口只接受原严格审计合同。

新候选声明在合并前逐项核REFERENCE、comparison、selectedSource；跨用途另核targetSelection对应的物理事实。准确selection过滤后必须唯一，不能要求整对任务只有一个匹配。认证后按目录次序组装，typed地址及当前定义SHA相同才复用定义，保留所有用途上下文和登记正文。原七字段模型附录保持；全部scope见证保存在程序sourceMap的nativeEndpointScopeOrigins中，不代表业务判同或接受。错误scope不污染原输入。

这次仅改变既有同源材料的认证及组装，不改采集、首轮Schema、旧提示、旧原答和账本。正常运行仍4GiB；请求大小、准备及重开资源分别计量。定向测试通过不等于两个真实目标准备或业务修复通过。


### F1实际预算回执的封段边界

实际current-readiness回执已完成136项准备并认证旧R2控制；旧cohort快照的800减789得到11，但该段已有sealed-by-campaign.json，不能再派发。Store原有准入会拒绝封段，本次仅订正当前只读回执：保留historicalArithmeticRemainingStarts，另报frozenCohortSealPresent和currentDispatchRemainingStarts；封段时现有共享上限和纠正上限均为0，executionAuthorized仍为false。旧严格回执字节语义保持。这里不寻找后继段、不创建预算、不修改原快照；新调用须另核本批准确后继授权。

### F2真实操作上下文的最小补接

真实ca04b5来源已认证。ea8349在`withDeclaredCurrentRepairQuestions`的lockedContext检查拒绝：声明引用的保存动作确实存在于认证目录，但关系阅读组只带了该用途的对象定义，没有动作记录。联合来源342b6的四scope与实际Refiner零派发入口已通过；这不证明其单记录合同足以表达两种来源。

修复仅在现有Composition声明接点补入缺少的只读操作，不增加材料发现或模型任务。条件为：声明明确将该记录列为lock及相应条件/动作/结果文字的operationRefs；认证原记录及nativeRef类别均为actions；其用途已属于实际组的scopeTaskRefs且已有taskContexts；该用途认证为readable。完整当前值来自既有currentNativeValue，不从公开精简投影补造。保留原验证状态、问题及已有原始锚，加入正常动作行并更新当前索引。若已有同名记录却native地址或当前值不一致则拒绝，不覆盖。

不使用会标作objects的端点导入器，不导入新用途或源码，不将动作加为可写目标或已接受记录。后续仍由原nativeRepairContext、fieldOperationBindings及lockedRecordRefs消费。准备与正式采用重建走相同接点，原有已在组中的上下文保持。非动作、缺认证、组外用途或并非明确操作绑定的lock继续拒绝。

代价仅增加明确需要的现有动作定义及其问题/锚元数据，预计为数KB，实际请求另计。Schema、提示、采集、首轮、Provider、预算及发布格式不变；不以整动作已审或其附带说明正确为前提。先验证真实缺项的最小正例和错范围/错来源反例，再重做真实材料准备；仍不预写业务后像。

### F2必须验到真实CORRECT输入的用途保持

实际342零模型准备进一步核到：新scope基础组包含11份用途上下文，但旧纠正构造器仅按24条记录的所属用途重建taskContexts，真实CORRECT请求只剩5份，丢掉4个REFERENCE及2个当前选择用途。881份登记源码正文则全部保持。只验基础组或七字段附录会漏掉这一步，不能因此宣布材料交接完整。

仅在同一Composition纠正构造器补齐用途集合：保留原记录所属用途，再对本题实际included候选读取已认证nativeEndpointScopeOrigins中的referenceTaskRef、currentTaskRef及candidateTaskRef。每个用途必须已在原实际scopeTaskRefs和base.taskContexts内，且含已认证businessUses；不存在、错误作用范围或候选当前摘要不一致时拒绝。按原认证组的次序复制所需上下文。不会导入新的任务、源码或旧树，也不通过增加自由字段扩大权限；旧分支没有这些scope见证时保持原构造。

验收以Material实际出站及Refiner禁止派发入口为准：全部11份上下文及原881份正文保持，两条采购关系分别检查；不能只检查内部base。Schema与提示不变，预计仅增加此前漏交的6份用途说明，精确字节数由新实际请求报告。此门未通过前不调用Luna。

### 当前准备与采购先行批的实际验收边界

### 输出格式重复分支的有限修正

用户在2026-11-14明确要求修复本次max_output_tokens并继续执行。实际失败请求中，完整单元引用Schema有647个封闭三字段分支：unitRef固定，startLine固定，endLine固定。对“除unitRef外的整个Schema完全相同”的分支分组为59组，同组unitRef改为原值enum；逆向展开后与原647个完整分支多重集合完全相等。其余Schema、问题、源码、模型及提示不变，实际失败格式206426B可整理为75246B。此为已证的等价冗余消除，尚不能单靠离线结果宣称消除服务报错。

最小接点仅Material的原citationSchema构造及Runtime的现有selector校验。既有nativeProgramCitationSelection增加准确值slot-owned-grouped-ranges；原slot-owned-locations及无selector分支严格保留原Schema字节，以便历史原答、冻结、原请求和CHECK按原规则重开。新值仍使用原逐槽定位权限，只对共享完整单元定义分组，不把主引文及条件旧精确位置混成一个通用菜单。分组不得分别合并unitRef和endLine，否则会生成从未认证的组合。

每组保持原出现次序，只包含原unitRef；单项继续const。若大组触及实际Provider枚举限制，按原顺序有界分片，不能截候选。新选择进入已有plan/sourceMap及请求Schema指纹，正式采用与Reader通过同一Material再生；不是把新格式冒充旧请求。Policy的精确unitRef/行范围成员核验、业务支持及权限检查不变。输入正文不增，Schema减少；增加的内存仅为当前有限范围分组，不恢复历史树，不加Java堆。

验证先直接RED，再最小实现：旧选择的实际Schema不变，新选择逆向展开等价；不同endLine、同物理文件不同范围不可交叉；主槽不能借条件槽；实际Material和Refiner请求通过，旧raw保持。用户的继续授权覆盖根因格式变化后的必要真实验证；沿原共享6段，不新建预算，原两次失败和普通2/3保持，下一次CORRECT为原第三轮，之后实际后像CHECK仍计账。真实返回后才能判运输是否修复，业务内容仍须独立核对和源码核验；两者不能互相替代。浏览器操作没有授权，不开展HTML或浏览器工作。

current-readiness、R2历史控制恢复、多scope/REFERENCE自身归属及确定组装已经实现；136项直接检查、真实136任务处置与独立回执查询通过。最终真实准备证明ea操作绑定可读，342四scope/11用途进入实际CORRECT，原881份正文/单元保持。详见[交付记录](../../reviews/current-readiness-and-procurement-delivery-20261113.md)。

表达能力须先于派发：一个原记录同时声明两类目标，但合同仅可选一个既有终点、锁定机制及数量范围仍含两类时，不能只改成其中一类而称完整纠正。342没有已识别的联合类型，不自动按名称合并，也不从描述文字制造新对象。需拆关系、第二目标或新类型时，先固定合同差额及业务审阅，现分支保留原件。

Provider启动或返回失败不等于业务方法通过或失败。ea前两次分别为OS权限失败、获准重发后的max_output_tokens，均没有response；原始失败、请求、raw和轮次保持。等价分组后，真实普通第三轮CORRECT和实际后像CHECK均结构有效，本次未再出现max_output_tokens。该事实证明这组格式可以实际返回，不证明所有同名远端错误皆由分支冗余造成。

第三轮CHECK拒绝所选主引文只覆盖linkApply赋值，却承载明细linkId说明；同一已交付完整单元1—484已含linkId赋值，不能误报缺材料。按最新用户自主完成授权，沿原liveReplayFeedback准备一次现有supplemental第四轮，使用共享6次中的剩余2次。原三轮与所有失败不重置，不改源码、提示、回答合同、Policy及前像，不删锁定mechanism中的linkId以规避核查。分组格式实际返回报告仅作这次有限续接的运维依据，不冒称旧四证业务机制gate通过；正式saved-method消费准确已注册token及原答，仍独立认证历史、来源和权限。只有实际业务后像及源码核对通过才能采用。

本条历史被动关系名称及两侧基数scope允许请购单→采购订单表达。后继“字段持有者→被引用者”约定不能在锁定名称/scope不变时仅反转端点再宣布一致；本批保留历史合同，不迁移方向规范或升级基数。浏览器及HTML不在本批范围。

实际验收已完成：Luna沿原CHECK反馈选择既有完整代码单元，第四轮CORRECT及实际后像CHECK接受719d0bda…；正式99d7abd2…零调用采用发布，新JVM读取返回同一native值、最新修订ADOPTED。4270原件、6226旧账本/锚及其他保护文件共10628份保持；2385条非目标记录及342完整状态不变。四个基数UNKNOWN/null及锁定字段未改，成员未自动提升EFFECTIVE，整体WITHHELD保留。真实业务修订、来源守恒、正式工程完成分别有[交付证据](../../reviews/current-readiness-and-procurement-delivery-20261113.md)。342两来源合同差额及父计划其他义务不由本条通过自动关闭。

<a id="relation-set-repair-design"></a>
## 十四、混写关系的集合纠正：复用多关系阅读，完整替代旧主张

> 历史只读：本节记录旧版本的实现、原决定或当时未完成的设计。旧合同只用于认证其原产物；其中旧实施目标、校验门和调用安排不再约束新阅读，不据此继续接线。

**当前状态：D0—D4已完成，真实297741发布、新JVM同字节重开及守恒见[正式交付](../../reviews/reviewed-relation-set-replacement-delivery-20261114.md)。** 本节归属第十三节F2后继，EA719已采用保持；342旧混写关系已SUPERSEDED，由两条EFFECTIVE引用及七个已核附面替代。实施初期曾停在D0/D1、99d7当前能力认证未过，随后真实CORRECT/CHECK及采用门逐项完成，原失败和早期只读边界保留。当前结论不是根据代码存在或本节推演得出；基数、全局身份与父计划其余任务仍未关闭。2026-11-14后继零模型核查见13.8，不产生新的业务修改或Provider调用。

### 14.1 需要订正的限制及实际接点

业务可以有多条联系，不能因纠正入口只会改一个终点，就强迫阅读只保留一个关联对象。单条二元事实有一组端点，与整次阅读只能返回一个终点，是两件不同的事。

| 已核实现 | 可以复用 | 不能冒充的能力 |
| --- | --- | --- |
| `OntologyUseWireContract.ontology`及REFERENCE的`bindings`数组 | 首轮一次输出多个对象/关系 | 不代表当前单条修订已经能增删关系 |
| `OntologyRefinementMaterial`的`RELATION_FACT`、`RELATION_FACET`、`items[]` | 二轮多分项表达、程序原子化、逐项独立CHECK | 旧FACT仅ASSOCIATION/PART_WHOLE；旧FACET只能指向输入已有关系 |
| `prepareNativeMemberReviewGoals`及Material的member选择 | 原完整记录核查继续严格保留 | 342实际READ只交一条MEMBER_REVIEW，不能改个任务名就宣称复用了多关系阅读 |
| `NATIVE_REPAIR`、Policy.apply、`projectNativeRepairSession` | 原单条前像、锚、有限修改与保存原答认证 | 当前只接受一条repair atom，不能产生关系集合或撤下旧混写记录 |
| Composition的typed采用、`attachNativeAdoptedRecords` | 多事实采用、双raw/源码位置与统一输出 | 当前是追加事实，不是旧关系替代；也不能无损接收新的原生REFERENCE |
| `OntologyReviewedRelationReplacement`、displayGroups | 一对一替代的前像保护、显示归组的保留机制 | 前者仍是一对一，后者不改变业务事实；两者均不能直接解决本问题 |

具体代码：WireContract326—332、Material1022—1048/1345、Loop523—588/631—790、Composition3265/5025/5506/5997/6094/2759。后续行号变动时以方法名为准。

### 14.2 本条真实输入及冻结基线

最新正式父为`analysis-run:99d7abd2b8fca224d745c933945fc17b019644003f494fa6e0a02ecf095a6ef1`，实际导出目录SHA为`2670082fc6458f622196a0722258a742c5f395e827e13c13a8c28b86cccd095e`。不是退回ca04父或改写前次正式结果。

目标342b6的完整地址为`native-record:342b6d91f1251101251471d060bd628cc06037935870df52d4c89e01c32a1969`，当前revision为`d75a4ad3c2455244bb590a7770231818bf98893f61a508db1a597e97714598a8`，原native地址是LOCAL78aa的`relations:/ontology/relations/0`。

| 当前原答字段 | 实际保存值/事实 | 本节怎样使用 |
| --- | --- | --- |
| 名称/含义 | 采购订单关联来源单据；文字说来源销售订单或请购单 | 作为待核原主张，不预填应拆几条 |
| 实际两端 | 采购订单55b172 → 采购订单明细6a53e | 让模型读准确实填定义，不能仅核中文标题 |
| carrier/mechanism | `linkNumber/linkApply`；表头关联字段承载来源编号 | 完整交付，两类字段的语义、归属由Luna判断 |
| conditions | 空数组 | 不把空数组当成已经证明没有条件 |
| 原数量/可选/限制 | from/to最小值原KNOWN0，最大值UNKNOWN；可选true；保留原limitations | 原值原scope完整留存；不得逐子关系复制成新已证结论 |
| 已认证材料 | 四scope、11用途、23对象及原关系、881代码单元 | 复用必要完整定义、调用/实参、源码与来源，未引入新采集 |
| 旧单条CORRECT操作菜单 | questions.operationRefs为空，records只有objects/relations；旧member READ另有两条LOCAL78aa动作 | D0已准确定位13条scope内既有actions，现准备代码按当前值/原锚/用途认证后仅作只读菜单；真实当前准备仍待验证，不能编造operationRef或把条件塞进自由文字绕过 |

原件：[正式当前目录](../../../.workspace/current-readiness-and-procurement-execution-20261113/ea8349-formal-adoption/catalog.stdout)、[342实际CORRECT准备](../../../.workspace/current-readiness-and-procurement-execution-20261113/real-f2-complete-material-preparation/342b6-correct-goal.json)、[既有合同差额](../../../.workspace/current-readiness-and-procurement-execution-20261113/342b6-expression-contract-gap.json)。这些是实际材料，不是本节编写的新答案。

本轮只读扫描当前recordPool中其他记录的`nativeFieldNames`定义：精确三字段native引用和直接recordRef均没有引用342，扫描结果为0；又核当前派生视图，没有scopedRelations层及其已采用附面对342的业务引用。该结论不包括历史、source-map、scope和图选择器，也不是未来输入无入向引用的通用假设。实施时仍必须按正式当前前像及全部当前业务引用消费者重算。

已保存[D0原件清单](../../../.workspace/reviewed-relation-set-replacement-20261114/d0-operation-inventory.json)：13条动作来自准确四scope涉及的任务，其中目标/当前用途5条、候选侧8条。每项登记正式99d7 row/nativeRef/当前SHA、原raw/response及调用用途；原生值按正式`nativeFieldNames`机械取回，与8份实际捕获原答相同，不把public id/name/ownerRef等别名当原生值。342原稳定目标普通历史实见0轮，追加目录不存在；旧共享六次段均已终态、未知STARTED为0、余额0。原source锚、source receipt、当前请求与六份启动的sourceBasis摘要一致。该清单是有限物理文件/值核查，不签发Verified能力、业务接受或新额度。

### 14.3 方案选择与边界

采用**一条准确旧关系的“关系集合纠正”**：Luna自行给出一条或多条关系、各自字段/条件/来源，以及旧主张的逐项去向；另一实际请求核完整集合；程序只在核准后产生一次有限替代。

不采用三条捷径：只反复换原单终点会丢另一类来源；把toRef改数组会让字段、条件与哪个终点对应不清；仅追加新关系或改图会留下原错误记录。也不预建联合对象，不按名称判同，不让模型填写正式全局ID。

复用原两层体系、Material多分项模式、Loop、Refiner、ModelStore、预算、Publisher和Reader。仅新增有限typed子合同，不新增分析层、执行器、通用JSON Patch或独立替代服务。原单条修订及旧member读法继续按旧规则处理。

### 14.4 准备与权限：先证明本次材料能表达修法

在原sourceMap/冻结选择中新增精确选择`nativeRelationRepairMode=reviewed-relation-set-replacement`。Policy内新增`NativeRelationSetTarget`，语义合同名为`ontology-native-relation-set-repair-policy`，不修改原`NativeRepairTarget.apply`含义。

该目标绑定：原sourceBasis/稳定目标/原raw与response、当前父和目标前像、原task/category/path；已认证多scope及对象候选的准确地址/值摘要；只读操作菜单及条件适用范围；必要source/code units；本次允许的分项类型；当前业务入向引用清单与摘要；保护记录摘要。程序持有完整证明，模型只读实际定义、用途、问题和必要出处，不重复发送运维哈希台账。

这是已明确寻址的当前修正问题，不强制先生成一份MEMBER_REVIEW或审完两端整对象才能准备；只核本关系必要身份/角色及来源。沿原declared-current-question准备职责产生集合目标，不把旧member收集器当成所有纠正的必经前置。

23候选和881单元是本夹具的材料计量，不写成框架常量。继续按同源scope组装，K6/K7和四个比较用途分别保留。新关系的端点只从这些准确候选选一次，程序恢复typed引用；不同时让模型填写另一份地址或用名称回绑。

准备先验证操作入口：已有保存/选择动作只有在原task、实际调用/参数、scope和当前值可准确认证时，沿既有lockedContext/operation绑定补入只读菜单。缺省不能借ea的动作名或把它自动升级已审；确实缺绑定则记录哪条条件不可采用。只缺结构性操作登记不重采源码；需要新的业务动作判断时保留缺项，不让程序补答案。

当前实现接点是`NativeCurrentCorrectionContext.prepareRelationSetCorrectionGoal(targetRef,journal)`：在真实当前能力内复用`nativeCorrectionGoals`取得原stableIdentity、准确nextRound及旧Policy，继承当前父99d7的sourceProof，再构造新集合Policy。它只读原历史，不预占、不注册新锚、不新建cohort。新Policy保留baseRepairPolicy，另冻结parentCatalogSha256、准确`referenceTaskRef#comparisonRef`/原任务scope、只读operationRefs、允许复用项及入向引用。原目标的普通/追加历史不会因换模式被重置。

旧locked-action导入的来源、前像及任务范围核验可以复用，但其条件/动作/结果叶权限不能直接借给集合替代。新分支从当前已认证目录及原scope材料准确导入动作：原member材料的`records[].value.definition`与原nativeRef分开认证，再交新材料中的flat native `value`；不能伪造一个旧条件fieldPath来使导入通过，也不能复制公开投影附加字段补原生定义。所有原对象候选、源码、页面/HTTP、调用实参、taskContexts和knownIssues保持，新增动作只读，没有修改该动作或整体采用它的权限。

新材料继续完整交付上述上下文，不退成若干定位句。程序根据实际已填端点及获准定义生成`originalEndpointReadback`、`originalActualUseReadback`，同时复用`citationContexts`和`recordContexts`；CHECK再根据真正集合后像生成`actualRelationReadbacks`。这些是准确字段/用途回读，不是新的业务角色答案。外传readback若与重算值不同即拒绝；不能让模型仅按关系中文名判断“联系存在”，也不经过旧单条后像生成器把新集合改回一条currentRecord。

现行集合合同的引文只输出`unitRef`，程序从同一已冻结单元目录恢复其完整起止范围，再沿已有`base.citation`回取原文。只适用于本分支的完整单元选择，不改变旧局部subrange合同。注册菜单须逐ID唯一；同ID异范围拒绝。881项原完整单元全部保留，分组枚举每组不超过250项；不能按业务名称删出处或把全文缩成定位句。正文、用途、对象、权限及提示保持。

兼容边界：首个集合实现使用`ontology-native-relation-set-repair-policy`及带坐标响应，真实启动在业务生成前失败，raw保留`max_output_tokens`/tokens 0；其914 enum＋173 const=1087，旧成功实际Schema为635＋161=796。官方未明确const是否计入1000枚举，因此不把这一差异宣布为唯一服务根因。Sol／ultra已核881个完整元组与唯一unitRef严格双射，当前可确定的问题是让模型重复输出程序已固定的两坐标。新写用`ontology-native-relation-set-policy-with-program-located-units`及对应unit-reference响应/核对合同；旧tuple、Schema、失败指纹仍严格读取。无需改提示、材料或增加token。

等价证明是经程序lift后的选择约束同构，不是两种raw JSON语言相同：新选择恢复的完整元组须与原集合逐项一致；越界、重复ID和丢单元均拒绝。新请求/提案/atom及派生ID本来取得新身份，不能声称与旧wire同字节。程序回取后的业务字段、范围及出处才作对应守恒比较。参见[Sol／ultra格式核查](../../../.workspace/reviewed-relation-set-replacement-20261114/schema-format-sol-ultra-diagnosis.md)。格式取得回答仍不等于业务修法通过。

#### 核对只审实际证据，不再次生成出处选择

当前已取得真实第三轮集合提案：两个表头引用分别指向请购单和销售订单，两个首次查询条件也分别归属；新增互斥附面的表达式仍把 `isNotEmpty` 写成 `!=null`，存在空串反例。该业务错误与其后独立CHECK的零token格式失败分别报告，不据格式失败否定已经取得的业务改进，也不能整体采用。

已核成功CORRECT与失败CHECK的881单元证据定义逐值相同，CHECK更浅、常量更少，因此尚不能宣布远端格式故障的唯一原因。可以确定的职责重复是：CHECK已收到真实提案及程序回取的证据，却仍被要求在回答中为每条atom及关系再选一份出处；这份新选择不能证明实际审阅了候选原先选中的证据。

新增精确选择 `nativeRelationSetCheckMode=review-bound-source-evidence`，仅CHECK使用 `ontology-native-relation-set-check-response-with-bound-source-evidence`。保持实际提案、整个后像、原选择证据、全部源码和用途；输出仍保逐项决策、端点/字段方向/条件/证据支持性、原字段覆盖、整体裁决及漏答，只撤掉第二套输出 evidence 菜单。原CORRECT及无此选择的历史CHECK严格按原合同读取。程序将输入证据的物理见证单独保存，不伪造模型选择，也不因引文存在而强制ACCEPT。

保存回答后的重核只认证并读取已发生CORRECT，保留原raw、Schema、请求身份及第三轮账本；新CHECK取得自己的合同、task和真实启动，不重发CORRECT、不创建第四轮、不覆盖原失败CHECK。先调用真实Material和Refiner的禁止Provider准备接点，实际输入容量与出处认证通过后才单独派发。此方法门通过前不扩展正式集合采用和发布。

核对粒度须与主张一致：载体槽的列名依据与同一FACT的来源回填/提交依据可以共同支持限定字段角色，不能要求每一条引文各自重复证明整条调用链。不同条件、操作或其他关系的依据仍不可借用。第三轮载体仍选列清单这一事实保留，不谎称已经换选。

#### 核对对象先冻结为已接受的闭合子图

当前第三轮新增的互斥附面不属于旧记录必须保留的正确内容；但旧coverage列表已引用它，不能由开发者事后删项或将whole REJECT改口为通过。新bound-source合同在派发前明确 `replacementReview.subject=INDEPENDENTLY_ACCEPTED_SUBGRAPH`：Luna先逐项判定全部原提案，再判断被接受事实及附面能否闭合并覆盖原主张。拒绝的额外项继续保留候选，不加入当前关系。

程序令A为真实atomic ACCEPT的准确localKey集合；每个ACCEPT附面的全部owner必须是A内事实，不自动提升owner。对每个旧字段f，Luna输出 `coverageReviews[f].acceptedStatementKeys`，记为C_f；原回答的statementKeys记为O_f。程序要求C_f唯一且为A与O_f交集的子集，并保留该字段的ACCEPT/理由和整体对原scope的明确接受。非空不能代替语义判断；错字段、拒绝项、未知key、重复key、任一必要缺口或漏答均拒绝替代。

原端点、字段、含义、关系类型、机制、来源及名称不能借未决标签跳过覆盖。原空容器可由CHECK明确保留空范围；只允许既定/nature、/limitations保留准确原值及未决范围，不能改写为新增关系已经审定。optional/cardinality仍仅在原scope保留，新子项未证状态保持。

原raw、完整提案、原Coverage和所有来源不修改。当前子图只机械保留实际ACCEPT的事实、附面和对应链接；另保存reviewedCoverage及拒绝额外项的准确引用/决定/理由。新CHECK、采用、Publisher与独立Reader须使用同一纯投影重新计算，不相信保存的ADOPTED或selected标签。此为采用单位收窄，不增加阅读层、采集任务或业务规则，也不强制模型必须找到可采用子图。旧whole合同继续按原整组语义读取。

#### 核对键与必要端点身份范围

真实bound-source CHECK已取得原答，但未通过，不能采用。原raw与保存response逐值相同；输入atoms及required保提案顺序，Schema的properties按不透明hash排序。至少四个理由在原答中已挂到另一atom。该排序负担有直接证据，模型内部错挂的唯一原因未证；不能开发者交换理由后采用。

新选择 `review-bound-source-evidence-by-local-claim` 使用独立回答合同 `ontology-native-relation-set-check-by-local-claim`。atomicReviews直接以本份提案唯一localKey（REUSE时为准确existingItemRef）为固定键；程序从原提案严格双射回原atomRef，原hash仍用于私有认证，input.atoms及原提案不改。不按业务名称、同端点或自由文字寻找对应。每字段acceptedStatementKeys菜单进一步限制到原Coverage该字段的准确key集合；旧hash键合同仍保持。

这次两个NEEDS_SOURCE所引用的历史错误实际分别位于请购对象的behavior条件证据和销售对象的behavior证据，不等于两对象的全部身份依据都不存在。其已交付同源材料中，主evidence和discriminator的组件名/业务子类型原句均准确存在。当前通用readback只摘名称、含义、conditions，没有逐槽展示discriminator及主身份证据导航。

仅在新CHECK分支生成endpointClaimContexts：按本次实际recordRef/nativeRef及定义SHA取固定实体角色字段；保完整定义、旧ISOLATED及全部诊断。旧issue按准确原地址转相对路径，标注与这些role claim路径的祖先/子路径重叠；不重叠不等于程序认证业务无影响。逐原evidence使用原task的冻结source别名定位到已经提供的单元，复用程序逐字查找及CRLF/LF对应；零/一/多匹配分别报告。只证明quote的位置，原contextBefore/After及业务支持仍分别未证，不将旧失败改为通过、不拼写新引文、不补采源码。

Luna仍核准确端点的身份/角色、实际字段及表达式；具体行为的旧失败继续保留，不强迫先修完整端点对象，也不因位置存在而强制接受。互斥`!=null`与源码非空检查的反例仍在，不由本修法自动更正或接受。先零模型验证双射、逐槽来源和scope，再仅对同一第三轮已保存回答重核；不派第四轮纠正，不进入D3/D4掩盖方法未过。

#### 模型核对不等待后端先给出语义接受

真实localKey核对已消除理由错挂，但仍把程序生成的semanticAcceptance未建立直接写作拒绝必要端点的理由。原逐槽身份quote准确存在；旧context三元组和behavior错误仍原样保留。可观察的是后端“尚未验收”状态被本次验收当作前置，不宣布它是模型错答唯一内因。互斥表达式另有实际反例，不能声称移除状态就修复了业务。

新显式`nativeRelationSetModelProjection=semantic-claims-with-private-validation-state`只适用于by-local-claim CHECK。PreparedRead.input保完整认证材料；Provider视图仅去生成的semanticAcceptance、recordContexts.qualification及candidateState.recordValidationState。保留逐字段knownIssues、literalStatus、原context未核标签、全部业务UNKNOWN/数量、原定义/后像/源码和提示。沿现quote共享投影拥有者处理，不另造证据层。回读从原sourceMap/原值重建完整结构，仅允许恰为完整结构或该精确投影，真正保存请求仍逐值认证。

CORRECT与CHECK的私有选择在原Loop按stage统一投影，独立重开使用同一个函数，不因移走CHECK专用选择而忽略任意其他来源差异。新明确子图合同中，被拒且非必要的extra不自动触发下一CORRECT；owner、原主张覆盖、必要漏答与整体接受仍由同一Material/Policy门完整核验。旧整组与单条流程保持。

当前三轮已占用。只因真实非null与非空判定的反例确需业务纠正，才可沿用户既有必要追加授权、原Store supplementary-once占用第4槽；不是为修格式重发CORRECT。普通三轮及失败不改，另记本次授权原文/摘要、机制工程门及准确历史。机制门不冒充Luna业务已通过；实际新后像仍须独立CHECK和源码核对。新增两次物理上限以不可变后继段登记，旧余额不退款、不重复算。

### 14.5 输出：多关系事实与同次回答的附面只填一次

沿用现`questionAnswers[questionRef].items[]`、原子化和原答捕获，不规定必须两条。该新分支允许限定扩展的RELATION_FACT与RELATION_FACET，旧合同的字段/枚举不追改。

| 输出部分 | 新分支要求 | 作用 |
| --- | --- | --- |
| 关系事实 | `localKey`、`fromRef`、`toRef`、`relationKind`、`scope`、名称/含义、carrier/mechanism/nature、limitations及证据 | localKey只在本次回答内关联；原生REFERENCE等语义保留，不能降成泛ASSOCIATION |
| 关系附面 | 自身唯一`localKey`、`ownerKeys[]`、`scopeKind`；facet仍为CONNECTION/CONSTRAINT/CONDITION/ACTION/RESULT | 原CONNECTION字段结构及按操作条件继续复用；不能只挂旧342导致新关系没有字段/条件 |
| 字段连接 | 复用`sourceField/targetField/meaning`，归属于唯一owner；必要不同角色分别输出 | 不由程序从说明文字猜字段，不复制到全部子关系 |
| 条件/动作/结果 | 每项独立scope、operationRefs、证据和原文解释；共享条件需明确适用的关系集合 | 条件不因两端相同就合并；查询、保存、删除、撤销不串用 |
| 原主张处置 | 按程序列出的原字段路径逐项给出映射、证据纠正或未决；每项引用具体localKey/附面 | 端点修对不等于原主张完整覆盖；不能默默删去一种来源或限制 |
| 不确定内容 | 原scope下保留的数量/可选/limitations及真实缺项 | 不把父关系的KNOWN0、UNKNOWN或范围文字机械复制成每个子关系的已证数量 |

FACT与FACET的localKey在本答内共同唯一；原字段去向引用明确的key，不靠附面类型或文字找位置。`scopeKind=PER_RELATION`要求一个ownerKey；`RELATION_SET`可引用多个本答关系，但必须给出整组适用范围及操作依据。后者只保存一次联合约束，各子关系引用它，不能自动复制为“各条独立成立条件”。CHECK必须核owner集合的实际含义；联合排斥约束与每条关系各自的筛选条件不可互换。

localKey不是正式ID，也不用于跨回答语义判同。原`RELATION_FACET.ownerRelationRef`保留旧语义，新选择使用明确的局部owner分支；对象菜单不含新关系地址，不虚造原始native地址。**本批禁止给既有/保护关系追加附面。** 既有关系只能以REUSE_EXISTING准确复用其已接受事实及已接受附面快照，绑定原itemRef/值/采用范围；引用权限不等于修改权限。需要增写该关系时，先保为范围外候选，不在本次偷偷改变ea或其他正确结果。

旧字段处置表由程序按已存在结构字段列菜单；对含义/机制这类复合文字，其是否被完整保留仍由Luna与独立CHECK判断，程序不按“或”、字段斜线或业务名自动拆解。允许明确未决，不强迫猜答案。必要主张未覆盖时不能停用旧记录或宣称整组替代完成。

#### 派生定义的封闭字段及未审数量

本分支保留native REFERENCE的类型、字段与出处含义，**不把新分项冒充首轮13字段的完整native关系**。新事实采用独立子合同`ontology-reviewed-derived-relation-definition`；它的definitionRef属于派生目录，旧首轮Validator仍不接收它。数量/可选未审时，不能省略旧必填字段后仍声称是原格式，也不能由程序默认填0、1或UNKNOWN。

| 正式派生字段/位置 | 唯一生产者 | 核验与旧字段去向 |
| --- | --- | --- |
| schemaVersion、recordRef、definitionRef、revision及origin | 程序按已认证提案/位置计算 | 新派生子合同；不指向旧raw的假位置 |
| fromRef/toRef及对应typed端点 | 模型一次选择，程序查准确菜单生成 | 两种表示来源于同一选择，CHECK核实际定义/角色 |
| businessName、meaning、relationKind、scope、mechanism、nature | 本答RELATION_FACT | 原名称/meaning/mechanism分别有映射/纠正理由；没有写死采购规则 |
| carrier | 模型给state、expression、scopeExpression、reason；来源来自该字段绑定的获准引文 | 新派生shape不含模型自由填sourceRef；程序保存准确引文引用，不任选首个证据伪造carrier来源 |
| evidence | 模型选择现有获准依据，程序准确回取 | 位置/连续性与业务支持分开核；不混原主槽及条件权限 |
| connections、constraints、conditions、actions、results | 同答FACET按唯一localKey/owner解析 | PER_RELATION附面归其唯一关系；RELATION_SET联合条件单存，子项只含关联入口 |
| limitations | Luna针对新事实明确的实际限制 | 原limitations不丢：逐项映射或以原scope保留；新限制不是程序生成的缩小主张 |
| optional、cardinality原值与原scope | `retainedOriginalFacets`中逐值复制原记录，标`NOT_TRANSFERRED_TO_NEW_RELATIONS` | 原KNOWN0、UNKNOWN、optional=true完整留存；不能当作任何子关系的已证值 |
| 每个新关系的数量/可选审阅状态 | 程序按本次接受范围记`NOT_REVIEWED_FOR_THIS_RELATION` | 它是审阅范围状态，不是业务数量UNKNOWN、0或1；查询不得把原父值当新值返回 |

其中carrier采用新子合同的封闭shape：`state`、`expression`、`scopeExpression`、`reason`、`evidence[]`；模型按本字段选择获准依据，程序准确回取并持有来源。KNOWN必须有表达式、作用域及依据；UNKNOWN由真实未证理由说明，不生成假字段。它不与FACT总证据的“第一项”自动绑定。CONDITION附面继续使用既有`expression/meaning/evidence`结构，ACTION/RESULT保留文本、operationRefs及依据；程序不从text反解析业务表达式。

本批不授予新数量及可选性断言的采用权。结构化数量修订在程序权限门拒绝；若数量藏进meaning、CONSTRAINT或其他自由文字，独立CHECK须指出其超出接受范围。程序不能靠关键词/正则宣称排除了所有语义量断言；合法方法门必须包含此反例。日后需要子关系基数时走原F4，不在这里新造数量推理机制。

### 14.6 程序后像、稳定地址及独立核对

程序将一份真实提案解析为`currentRelationSet`：保持原记录前像、原始提案、每个事实的唯一地址、已回取typed端点、精确连续引文、各附面owner和scope、原字段去向、保留限制及入向引用处置。程序不填写关系意义、不选择应该拆成几条、不用已给引文存在强制业务接受。

沿现`scopedLiveAtoms`的“原答摘要＋准确位置”生成事实身份；在Policy内为其生成独立的派生关系`definitionRef`，不得伪装旧LOCAL原答已有关系。localKey通过程序表映射到该身份。相同保存原答/位置重开必得同一地址；改变回答内容或顺序是新提案身份，不能冒称跨回答语义判同，也不能据相同端点自动折叠。重复采用同一集合幂等。

CHECK复用现Loop的真实提案核对路径，**读取实际提案与程序组装的整组后像**，不是盲核对一般业务联系，也不是仅看第一条currentRecord。核对分两层：

1. 每条关系及附面：实际端点身份/角色、字段持有者与被引用者、方向、carrier、条件/操作、证据支持；错误附面不能拖走正确独立事实。
2. 整组替代：原混写主张是否完整处理、条件是否串用、是否出现重复或漏项、未证数量/范围是否被扩大、所有准确入向引用是否有合法去向。

REFERENCE按明确的字段持有者→被引用对象约定核新事实；业务承接/事件传递另保各自角色。旧ea、835、968的历史名称/方向不自动标准化，不因本次新约定重写已采用结果。

原whole合同中，逐atom通过而整组不通过时，只保存候选/核对/真实缺项，不修改当前业务结果。新bound-source合同则事先核一个明确接受子图，逐项、owner、原字段语义覆盖及该子图整体均通过，才一次原子替代；不是事后把原whole拒绝改成通过，也不建设任意部分提交调度。新增extra可留候选，原必要主张仍必须完整处理。

候选可审阅与正式可采用分开：新program-located-unit合同允许合法`originalCoverage`未决标签进入实际后像CHECK，原标签/reason不变，程序不改成MAPPED。完整字段、合法枚举、真实localKeys/owners、前像、权限和来源仍是机械门；旧tuple合同仍按旧规则读取。未决是否遗漏必要业务主张，由既有逐字段`coverageReviews`、逐关系审阅及`replacementReview`判定；任一必要项未接受时不得停用旧当前关系或发布为已采用。不能因“保留”的标签选错就阻止第一次语义核对，也不能因候选物化成功宣称业务修好。

本轮真实unit原答已将主关系拆为两个字段引用，但选证据和查询范围存在直接反例：两个FACT只引列清单、明细连接所引mixin不含link、query条件未分请购/销售以及reset。原答原样保留，不能由程序替换成另一个正确单元。接回原round2已存CORRECT后仅派余下CHECK；旧失败报告保留、另存恢复报告，不为改coverage标签再次启动纠正或新额度。

#### 核对材料的重复正文与容量边界

上述CHECK在本机派发前命中`INPUT_CAPACITY_EXCEEDED`，不是Luna核对拒绝：实际保存请求1,103,318B、Schema84,206B，`presentedPrompt`为1,061,598个UTF-16单位，超过既有1,048,576门13,022；raw未取得，但请求/Schema完整保留。原纠正已读取，不得说成再次调用；容量失败占用的reservation不退款、不覆盖。

真实逐字段计量确认`currentRelationSet.evidencePool`三份quote与同一材料的对应`sourceUnits.text`整段逐字节相同，共重复71,847B正文。最薄处理只共享这三份整值：完整认证后的`PreparedRead.input`/本地后像继续保quote；出站模型视图保pool key、sourceRef、location及contexts，用`quoteRef="#/sourceUnits/N/text"`引用对应同源完整text。正文、881单元、提案、atoms、前像及用途均不删改，模型仍能获得全部原文，指针不授予新来源权限。部分range不与完整body相同则继续给完整quote，不拼接或近似共享。

新写私有policy为`ontology-native-relation-set-policy-with-shared-source-quotes`；旧tuple和原unit-reference表现保持严格读法。新的CHECK可见集合用明确的共享quote表现schema，认证回读局部恢复quote后用Policy重算整个后像，再反投影逐值比较实际capture；伪指针、换源、正文/位置漂移及遗漏拒绝。不能只删除request字段后放宽比较，不改Provider容量、不改存储或证据采集。投影改变生成新请求指纹；已发生的容量失败不能被新字节覆盖，下一次合法方法须用准确新身份并保原历史。

本轮只读独立复算已证明仅去重复quote可让同一prompt降到988,682个UTF-16单位，新增精确quoteRef开销须在实际Java出站重新计量；不是token或业务质量收益保证。零模型反投影/全材料守恒及实际入口通过后才继续必要真实方法。来源选择和条件仍有真实错误，不能因容量修复就采用旧提案。

集合分支保存恢复使用同一有限表示认证：程序重算`citationContexts`、`recordContexts`、原实际端点与逐子关系的actual-use readback及`currentRelationSet`，逐值比较后剥离这些程序字段，恢复准确原stage input。该分支正文保持未加行号标签的原文；不能因继承旧材料选择器而进入旧单条PATCH/编号正文还原器。旧单条认证保持原规则。新CHECK不运行旧`recordReview`机械处置填补器，整组/逐关系/覆盖结果由新合同共同认证。

合法`NEEDS_SOURCE`或`UNRESOLVED`提案不是可物化集合：沿现Loop保存真实回答及准确终态后结束本目标，不准备空后像CHECK、不隐式重发、不生成可采用pair。独立读取重新认证该原答和处置。合法`PROPOSE`仍执行实际整组CHECK；中性模拟Provider已经直接覆盖两种终态以及真实Loop的PROPOSE→CHECK→保存pair重开，不将模拟答案称为业务修复。

### 14.7 采用：旧原件留下，错误当前事实被准确替代

复用Composition的saved pair认证与共同投影，在核当前父/前像/真实两答/完整Policy/来源及范围后，对这一旧关系执行一次原子替代：

- 保存`ontology-reviewed-relation-set-replacement`回执：旧recordRef/revision、真实提案/核对/raw准确位置及摘要、程序事实地址、集合摘要、逐字段/附面去向和未决、入向引用处置、接受范围。
- 新关系及附面正式存入既有派生层；补完整native REFERENCE投影及可回取definitionRef。定义只存于替代回执的`after.relations[].definition`，本体成员/当前值/来源索引引用同一份定义；不再复制一套持久化`relationDefinitions`。不能只将ASSOCIATION换标签或只写一个图节点。
- 原342原答、原native地址、锚和revision仍可作历史查询；当前关系入口记`SUPERSEDED_BY_REVIEWED_RELATION_SET`并返回完整替代集合。只在有准确接受回执时停用其当前边，不能因新事实出现就删旧条。
- 未采用时原状态不变。采用后候选/当前目录、scope和typed引用使用同一个替代索引；显式历史查询仍能查看旧错误，不把历史sourceRef替换成新来源。
- 原标量业务引用不能自动变数组或任选第一条。当前定义确有入向引用时，只有其字段合同/权限允许且经Luna和CHECK裁决才更改；不具备条件则旧关系完整替代门仍不通过。scope/图成员是机械选择器，按明确替代集合重建，不能当业务判同。

当前夹具的其他业务定义引用数为0，因此**本例有不修改其他业务记录而完成替代的可行路径**；这不是未来运行的免检条件。已有ea719d、968、835核心、库存量/金额、退货、财务及其他接受值不能被覆盖。若Luna认为与已接受关系等价，只能提出准确复用建议，经同scope、同角色、同条件核对后引用；不按名称或共表合并。

当前引用索引、`nativeRepairContext`、`projectIssueGuidedMembership`、scope成员及source-map均须认识派生关系，而不只认识原目录/derivedTypes。原关系和新关系不得同时作为当前关系重复输出。有限分项接受不等于端点整对象EFFECTIVE或整体准入；原数量/历史引文与WITHHELD边界保持，不借该功能补做F3/F4。

### 14.8 正式写读合同及最少文件

沿用原五文件及当前发布者，新增有语义名称的派生视图/配方组合：`ontology-native-view-with-reviewed-relation-sets`与`native-reviews-with-relation-set-replacements-and-retained-cores`。保存的关系集合回执另有自己的子合同。旧view/recipe/selector及原请求、原答一律严格读取，不改历史摘要放行。

外层五文件schema、artifact类型、policy资源和issue-guided producer继续复用：现registry约束媒体/暴露/封装，并未规定派生视图业务字段。**这不表示可以省去新配方门**：Publisher和Reader各有旧配方/视图字面值检查，必须精确接入新组合，拒绝新旧交叉混搭。不要为省一个文件把新含义冒充旧配方。

| 最少生产文件 | 必要修改 | 保持不改 |
| --- | --- | --- |
| `OntologyRecordCorrectionPolicy` | 新NativeRelationSetTarget；原目标/范围/前像和派生定义地址；有限集合结构核验 | 原叶子apply、原目标稳定身份及三轮计账含义 |
| `OntologyRefinementMaterial` | 明确新选择；复用多items/FACT/FACET，保REFERENCE及完整字段/owner；整组实际后像CHECK与覆盖结果 | 首轮Schema/提示、旧member和单条修订合同、原提示字节 |
| `OntologyRecordCorrectionLoop` | 同一CORRECT/CHECK循环分派集合；传真实整组后像，保存恢复及错误反馈一致 | 现Provider/预算/执行器，原单条CHECK仍看真实单条后像 |
| `OntologyReviewedComposition` | 准备共同目标、认证采用与原子替代；派生关系索引/上下文/引用闭合/scope/source-map；五文件共同重建 | 原保护结果，不建通用替代器或身份服务 |
| `OntologyConfiguredRuntime` | 新选择精确冻结、准备/执行/saved-only/重开共同分派；当前声明与入向范围绑定 | 现CLI命令，不添另一套启动器或运行状态机 |
| `OntologyCatalogPublisher` | 精确接受已认证的新view/recipe组合，调用原五文件安装 | 安装、容量、规范字节、policy及来源核验 |
| `OntologyArtifactReader` | 同一新组合门；继续经Runtime supplier重建后逐文件比较 | 不新造Reader、不信保存的ADOPTED标签、不省原答/来源认证 |

以上为七个已有职责的设计下限，不是七个都先大改。**先做Policy/Material/Loop与真实材料方法门，成功后才做采用和外层接线。** 不改采集、源码分析、首轮Schema/输出、全局存储、Canonical安装器、Renderer或HTML。现Refiner只核准确recordCorrection marker/真实token，可继续复用；Store沿原稳定目标计账，不因新子关系开新三轮。若原有操作认证确有差额，先在G0给准确字段/消费者，不另行泛化采集层。

### 14.9 本条真实错误的完整条件推演

| 步骤 | 使用实际输入 | 预期处理及可证结果 | 当前已做/未做 |
| --- | --- | --- | --- |
| G0当前准备 | 正式99d7、342d75前像、四scope/11用途、23候选/881单元、旧空操作菜单与准确13动作原件、旧原答/历史 | 当前值与旧原答分开；真实来源/权限/入向引用可准确冻结 | D0真实99d7当前认证通过，13动作/23对象/11用途/881单元；原初历史/空段保持，采用前再次认证前像与权限 |
| G1关系集合提案 | 同一原主张及完整材料，不提供正确关系清单 | Luna决定一个或多个事实与字段/条件/来源归属；缺证可准确返回 | 真实Luna第四轮提案已给出两条引用和七个附面；前三轮/失败保持，没有开发者业务后像 |
| G2程序后像 | G1实际原答 | 仅恢复正式引用、精确引文、owner和集合，不改业务内容 | 有界后像、准确地址/来源及字段覆盖由实际原答生成，已通过直接及真实验证 |
| G3独立核对 | 原342＋同源材料＋G1真实提案＋G2整组后像 | 逐事实及整组覆盖通过才有替代资格；发现仍指明细/漏来源/串条件则REJECT | 实际独立CHECK对九项、十一处覆盖及两条角色全部接受，无剩余问题；原不通过核对保持 |
| G4正式采用发布 | 核准两答、前像、权限、入向与来源 | 一个集合回执替代旧342当前入口，新事实可查询；历史原件在 | 正式297741已ADOPTED两条引用及七个附面，旧342 SUPERSEDED；原99d7、EA及其他正确结果保持 |
| G5新JVM重开 | 结束写进程后的正式新run | 重新核两答/位置/派生地址/覆盖，重建相同五文件和查询；非目标不变 | 新JVM实际重新认证通过，查询目录与保存文件同字节；预算和旧原件守恒通过 |

该结构路径现已由真实当前认证、Luna修正/独立核对、正式采用发布及新JVM重开验证，见[交付](../../reviews/reviewed-relation-set-replacement-delivery-20261114.md)。这只关闭本条有限关系集合，不能替代父计划其余业务/基数审阅。首组真实方法不通过就停在G1—G3查根因，不先投入后续发布/恢复工作。不得把上表中的条件后像当成真实模型答案或正式修复结果。

### 14.10 验收、负担与保留项

先用真实材料及中性正反例证明：多事实可表达且同次owner可闭合；只保留一半原主张、仍选明细、字段/条件串用或错误入向对应会拒绝；正确兄弟保持。再做一次真实CORRECT与一次实际整组CHECK；先证明业务方法，后做正式采用/发布/独立重开。当前D0—D4已实际通过，方法原答和全部失败原件保留；正式采用复用本次真实两答，发布/独立重开新增Provider启动0。

本次原六次段已耗尽，不能沿旧余额自动派发；实施时先核342原稳定目标历史与合法共享授权。关系集合修订仍计原342目标的纠正轮次，失败/未知STARTED保持，派生关系ID不赋予新额度。不为此重跑395/407或重置任何3/3＋1历史。

模型仍读同一有限材料，不加全目录、原任务历史或递归请求；必要新增是关系局部key/owner、旧字段去向及整组核对结构。程序证明/哈希台账留后台；正文不因子关系数复制。继续使用已证分组引文Schema，旧精确槽与条件权限保持；捕获实际请求/Schema并报告净增字节。Java仅为所选目标增加索引和替代回执，不能通过缓存祖先大树或降低来源认证实现；Java17/4GiB、重型串行，时间/RSS实测，不预先承诺改善百分比。

保护基线改用正式99d7，按其原件清单再核4270原件、旧账本/来源、四修复、三对、七事实，以及ea719d/968/835等。新当前结果的允许业务差异仅342替代集合与由该准确映射产生的派生记录/状态；其他原业务定义与未证数量逐值保持。历史原件不删、不改；不进行HTML或浏览器验收。实施清单见[关系集合纠正后继计划](../../plans/reviewed-relation-set-replacement-implementation.md)，父计划状态保持。

### 14.11 实际方法门与已保存两答的正式采用合同

真实方法已取得两条FACT、七个FACET；新的独立CHECK对九项、十一处原字段覆盖和两条关系角色均接受，没有剩余问题。源码复核见[实际审计](../../../.workspace/reviewed-relation-set-replacement-20261114/actual-method-pass-source-audit.md)。原三轮与追加一轮、所有失败及拒绝核对均保留；这说明本次有限业务方法成立，不说明已正式采用或整个端点对象已审。

当前核对回答按提案唯一`localKey`认证，程序双射到私有atomRef。有限接受子图必须由实际核对明确接受：原字段只能映射到其原提案覆盖菜单中、且本次原子核对接受的项；关系所引用的附面及owner须闭合。程序只筛选已核项，不重新解释原答或替模型作业务接受。

模型出站将生成的验证诊断与真实业务定义分开。新表示仅移走准确归属已选端点、且路径与本次身份/角色字段严格不相交的生成诊断；真实behavior、原引文、完整正文和相关/未知范围的问题保留，后台仍完整认证。当前实际输入只去掉四份不相交诊断副本；未匹配的订单分类引文仍在。该规则由同一拥有者生成、反投影并重新验证，不接受模型自报的路径范围；旧表示继续按原字节读取。不得由物理引文存在强制语义ACCEPT。

正式采用新私有声明`ontology-saved-native-relation-set-pairs`，沿现`nativeSavedMethodPairs`入口：

- 每目标准确绑定旧recordRef、稳定身份、当前SHA、CORRECT拥有者、原goal文件及摘要；CORRECT和CHECK分别绑定task、输入指纹、outcome/raw对象/response摘要及其真实共享预算描述，CHECK可有独立拥有者。
- Runtime只读认证声明和文件后交现Composition。Composition从原ModelStore分别恢复真实两答、原启动及终态，重新构造实际材料、Schema和源码依据，核原目标锚、权限、当前前像及后继预算关系；不伪造同run或“两次都成功”的历史方法报告。
- 对已完成第四轮执行只认证原追加授权与启动，不要求还有下一轮额度；采用不派发、不预占、不重置历史。新发布run不能当作任一回答的原拥有者。
- 替代回执保存真实提案和独立核对摘要、完整后像及逐项处置；只替换准确旧目标的当前目录行。旧原答/native目录/数量留作历史，其他已采用修改不能被新nativeCorrections覆盖。
- 当前scope只修改已登记typed recordRef数组；同一原位置按实际新关系顺序展开，不能修改文字、task或源码引用。source-map另列派生来源，保留原nativeMemberOrigins；联合附面单存，来源指向其真实嵌套位置及evidencePool。

端点对象的整体审阅与本关系的有限端点角色必须分开。当前独立核对已明确判断本关系的实际两端、方向和支持依据；成员计算不得仅因端点另一个behavior槽的旧引文未过，就把该有限判断倒退成未审。有限角色见证必须与准确关系/端点和本次接受回执一致；缺地址、错owner、未核角色及其他真实业务依赖仍拒绝。端点本身的旧问题、整对象状态和全局WITHHELD不随关系采用升级。替代回执另存程序从实际CHECK材料生成的`endpointDefinitionWitnesses`：每个准确端点仅nativeRef和原生值SHA，不复制整定义、不增加接受标签。成员重建同时核当前地址唯一、值摘要不漂移，以及原localKey对应的真实角色/来源核对接受；只从本关系依赖中扣除这四个已核角色槽。该边界已通过23项直接正反例及真实正式发布/独立重开；端点整对象旧状态保持，不能据此关闭其他业务。

## 15. 来源选择阅读的有限证据单元合同

> 历史只读：本节记录旧版本的实现、原决定或当时未完成的设计。旧合同只用于认证其原产物；其中旧实施目标、校验门和调用安排不再约束新阅读，不据此继续接线。

来源选择的首次正式阅读使用独立的 `SOURCE_SELECTION_READING` 协议身份，参考阅读与混合目录分别冻结各自协议名。它沿用已验证的分组来源单元和既有前置交叉支持材料，但不是已有原生关系记录纠正：首次选择不能要求事先存在合法关系前像。普通阅读和历史协议继续按原合同生成和重开。

新模式的参考输出保留既有完整结构，只将 `evidence.unitKey` 的有限枚举按长度编码为精确前缀树。每个分支同时限定最小与最大长度及匹配表达式，避免尾随换行被正则结束锚误接受；程序签发的每个单元仍是唯一合法选择，其他键不能因此获得权限。该模式在实际完整 Schema 上检查枚举总数不超过 1000；旧 Schema 的读取门不追加强制总数限制。Provider Schema 门仅接受正整数 `maxLength`，并核实同槽最小长度与类型一致。

实际保存的来源选择材料包含 731 个可选单元；等价表示将完整 Schema 枚举计数从 1254 降到 523，保留其他约束。真实消费者对所有合法键及非成员、错误类型的零模型核验见当前工作证据。此处只注册格式能力，正式冻结反馈、执行和发布接线仍须按当前业务收尾计划完成和验证；Schema 合法不证明业务结论或正式采用。

该模式由配置运行时认证冻结来源、原请求、准确任务和比较键及两份真实角色回答，签发仅供内部使用的 `VerifiedSourceSelectionReading`；能力携带来源摘要、原请求摘要、比较键、认证摘要与防御性复制的反馈，不承载业务接受结论，也不伪装为原生记录纠正目标。请求工厂仅在匹配新协议、准确任务、分组来源阅读投影和逐记录问题核验策略时接收能力；反馈进入模型输入，认证身份进入请求指纹。原生纠正与阅读投影的旧禁令保持。受影响任务在完整范围内运行，当前能力只允许新模式使用该阅读投影；其余协议的原范围限制不变。反馈只增加已证的有界目标比较、程序定位及真实角色意见，完整正文和前置值维持原范围，不扩大证据读取权限。


### 15.3 准确受影响成员的来源选择

受影响的混合目录以完整冻结选区、manifest、scope回执和逐份原前置发布及其完整outcome集合摘要为输入。各前置仍先按原合同完整认证；只在构造实际依赖视图时，按本阶段明确声明的`affectedTaskRefs`准确移除同键旧outcome及snapshot。其他前置值保留；本次R/C的可用结果再供本次B使用。新R被阻断或不可用时，该键不回退旧R，依赖B按缺来源阻断。结果仅包含本次阶段成员，完整选区、原前置引用及摘要不因阶段缩小。

Publisher与fresh Reader使用同一来源选择规则，并保留对每个前置、任务、依赖及来源映射的认证。v9受影响混合发布的阶段kind可以是实际R/C/B的非空子集；选读器仍核对已认证receipt、全部行的kind集合、结果与source-map的成员及摘要绑定，才允许合法Step06或Step07前置。历史producer保持原门。不同前置的重复任务仍拒绝；未来若要选择有重叠的多份历史发布，必须另以已认证冻结祖先关系和准确受影响成员证明唯一后继，不能按顺序、时间或相同名称推断。

限定自动化回归先完整发布原混合父项，再对受影响R+B分别使用脚本化Provider，验证两项完成、联合v9发布及fresh Reader重开；这是工程合同验证，不是实际业务阅读或采用。

正式入口使用独立的 `--source-selection-reading` 目标，准确冻结来源范围、原参考阅读和前次候选阅读的输入指纹、真实 READ/CHECK 的启动与原答、程序定位材料及各自预算来源。目标文件只记录事实来源和候选，不给出期望业务答案。运行时先重新认证材料、比较键、角色答案和物理源码范围，再接入同一授权阅读段；新增的800次授权是共享段，首个12次门由实际派发及账本增量限制，不创建另一条预算。受影响的参考与业务绑定共享一个范围，当前参考失败时不得回退旧参考给业务绑定。发布和独立重开仍须验证当前来源和冻结合同，未通过前不宣布正式结果。

本例前次实验阅读把已投影的缺口再次投影；其私有回执不能冒充从原始任务缺口重建的正式投影回执。正式历史阅读器继续严格拒绝该混用。这里仅认证其实际请求、启动、原答和有限候选内容，并与同一原任务材料逐项比较；该次结果结构有效但整体合同未完成，不能作为已接受业务结论。


真实正式请求零模型预检已恢复原 Node、前端依赖目录及两个显式入口，来源和manifest身份认证通过。新800次共享段已绑定，预占、实际启动和在途均为0。原声明指向 `native-formal-frontdeps-v1`，摘要为 `78d286aeec1521499a7f1b0194a095034d20b697cf7e3d6435cc85d6cbd83abc`，包含7项依赖，其中目标引用了 `JEditableTableUtil.js` 与 `util.js`。通过既有 `SOURCE_ANALYSIS_ONTOLOGY_FRONTEND_DEPENDENCIES` 环境入口恢复该准确目录，不能将声明塞入不兼容当前v31策略的配置字段。原完整范围为29个页面入口加两个显式入口，共31个；不能漏传后放宽预算范围检查。共享材料路径的真实Factory预检确认完整模型输入和Schema规范字节、系统提示均与已成功方法相等，实际执行身份为Luna、low、default；冻结配置仅含五字段共享清单引用，保留完整407任务选区且受影响阶段准确为R+B。该检查未调用Provider或取得新业务回答，证据见[共享材料预检](../../../.workspace/current-business-e2e-closeout-20261115/source-factory-shared-materials.json)。

现有 P02 `PROJECT_SOURCE` 只对已保存且按摘要认证的正文切片进行语法投影；其请求包含正文、语言和摘要，不进入前端 `SCAN` 分支，不枚举工作树、重采源码、建立新 HTTP 索引或调用技术采集器。先前将该既有材料投影归为禁止的重新采集是不准确的，现予更正。启动须沿用记录的 `SOURCE_ANALYSIS_FRONTEND_NODE=/usr/local/bin/node` 并核对实际 Node 与固定辅助文件身份；在原范围、4 GiB 限制下完成零模型预检，比较完整出站材料与已证实的成功方法。任何差异须先解释，不能将单独绑定菜单通过当成完整 B 请求。

### 15.3 来源选择复用既有共享材料读写

实物预检确认，新的来源选择分支此前回落到旧载体：冻结调用`manifest.toJson()`展开全部3154个配方，发布旧分支又调用`manifest.canonicalJson()`并整树解析。仅增加同次生成见证、去掉第二次验图，实测仍约340秒、RSS4748251136字节；未证明有足够收益。该见证不作为目标机制保留，相关代码/测试试验及测量原件留存，不能将其通过13项检查宣称为资源目标通过。

目标复用已有`asSharedMaterials()`、内容寻址清单及共享目录，不建设新存储框架。来源、完整逻辑图、逻辑摘要、完整范围回执及历史依赖仍认证；只按指定任务和必要依赖展开材料。新SOURCE私有配置明确使用既有共享材料引用，原v9、普通语义完整发布及旧冻结均按原合同读取，不能把新共享载荷塞进旧v9。

新来源选择配置只改变`policies.output`，同源材料、profile、Node、依赖目录、31个入口、模型和正常速度保持。新不可变策略资源`ontology-source-selection-shared-materials.json`支持既有共享材料目录/结果/来源/准入及准确来源选择范围覆盖；旧策略字节不改。该策略必须伴随准确来源选择目标，不能成为任意受影响任务的放行开关。

继续复用既有语义producer。新增语义覆盖合同`ontology-use-coverage-with-source-selection-scope`，只供已认证SOURCE模式的受影响R+B发布，按原coverage-v3语义核实际执行与完整范围；不能仅按producer、stageKinds或调用者自报字段判为受影响发布。准确SOURCE协议仍位于认证后的私有冻结`orchestration.modelProtocol`，由Runtime/Executor/Publisher共同绑定目标、能力和新覆盖合同；窄读取器在完整正式回执、策略、文件集合认证后识别该合同。旧v9和普通语义coverage-v2保持原分派。

正式装载的直接反例还确认中央五文件合同表未登记来源选择覆盖，须一并闭合。合计八个既有职责和一份新策略：

| 所有者 | 输入、处理和输出 |
| --- | --- |
| Runtime | 新来源选择配置/目标及已有材料；选共享材料，冻结准确引用，独立重开重新认证；不再内联全部旧配方。 |
| UsePublicationContract | 精确登记SOURCE私有共享格式和来源选择覆盖名，提供统一严格判断及策略；不追改历史映射。 |
| UseExecutionContext | 只有SOURCE协议、既定投影与校验规则、准确受影响项可以使用语义共享发布；DTO本身不授源认证权。 |
| PersistedExecutor | 认证SOURCE共享引用、目标、协议、预算与完整范围；执行仅取两项affected，R后B，最多各一次。407仅为完整范围，不能变成407次派发。 |
| CatalogPublisher | 接收真实签发的来源选择能力、准确协议和共享材料清单，复用共享目录序列化，生成来源选择覆盖；没有能力/错范围继续拒绝。 |
| CheckpointReader | 从正式回执核新覆盖、共享清单及v3解析/来源；SOURCE必须提供真实冻结/投影核验器，不能只信公开标签。 |
| SelectedOutcomeReader | 完整回执核后接受相同受影响合同及v3成员/解析见证；保留逐行摘要、raw输入指纹、成员配对和准确选择，不能放宽普通旧格式。 |
| AtomicCanonicalPublicationEngine | 只登记来源选择的精确五文件组合：既有语义producer、共享材料catalog、语义result-v3、新来源选择coverage及原语义source-map/admission；任一文件或schema不符即拒绝，不放宽通用语义分支。安装和重开共用该表。 |

上述共享SOURCE载体已通过限定零模型工程检查：真实Store夹具以明确标记的测试边界对象发布两条依赖阻断结果，并由选读Reader重开；五个直接相关测试类合计30项通过。选读Reader在完整receipt及策略／文件组合认证后，核全部行成员、kind和结果／source-map摘要配对，并重新计算所选R的program resolution与输入指纹；它不独立核验未选行的语义解析。该夹具没有证明真实来源能力签发、成功R回答或完整fresh Reader；真实成功回答、来源检查和独立重开仍是后续门，不能据此宣称业务阅读或采用成功。

以上均是既有第一层保存和读取接点，不动证据采集、首轮业务回答字段、提示、原任务/原答或第二层业务规则。模型出站正文、Schema、提示须继续与已保存成功方法逐规范字节相等；格式身份变化取得新请求指纹。新旧物理文件摘要各自认证，旧逻辑摘要不重写。SOURCE尚无正式发布旧件，不为探针中的未发布载体建立额外兼容格式。

正式执行还须将历史认证与当前调用分别归属。首条真实执行在Provider前暴露两处旧前置比较错误：冻结profile的184项排除方法集合有序保存，旧请求序列化为另一排列；原始字节及摘要各自合法，不能用原始JSON数组相等替代集合语义比较。复用既有严格`sameFrozenProfile`规则，将其集中到现有RuntimeCodec，Runtime和Executor共同调用：字段封闭、三个集合字段的文本/非空/唯一性及其余数值/布尔类型保持，再比较完整强类型profile；原冻结文件SHA与原profileFingerprint仍按原字节独立核验。不得排序重写历史原件，也不得对有序调用、操作数或业务条件套用此规则。

历史campaign必须以该历史冻结`orchestration.budget`构造自己的只读证明，核其完整字段、来源、范围、并发、quota及旧授权/limits；不能拿当前SOURCE的后继cohort去要求旧cohort身份相等。当前新800次证明仍单独验证。只调用既有reopen方法，不初始化、预占、转移旧余额或重置历史。这两处修法只影响认证表示与拥有者，不改变业务输入、提示、Schema、原答或模型调用权限；新增RuntimeCodec职责为复用已有比较规则，不增加另一层流程。

**来源关系方向的有限生产合同。** 真实新joint的R原答选中了采购订单和当前采购入库单，但其 `FIRST_TO_SECOND` 方向与待审原reference的字段持有者角色及既有REFERENCE方向约定冲突。独立方法实验使用同一真实source、同一stable目标及现有9aaa预算的第1次纠正，真实CORRECT选择 `SECOND_TO_FIRST`；程序以原R3 Schema和resolver重算真实后像，独立CHECK对当前入库持有者、采购订单目标和该后像方向给出AGREE。主来源S7562支持该限定结论；CHECK另将S7549错误归为onSearch，该条辅助引用保留为未通过，不能将整答及其全部来源宣称已核通过。实验不构成生产采用，也不使原数量、条件、身份或其余记录得到新认证。

生产沿用现有native repair与CORRECT/CHECK循环，采用独立 `ontology-native-source-direction-repair-policy` schema；只有该schema可将 `/direction` 作为唯一允许修改字段，值仍为原R3方向枚举，旧policy继续严格拒绝此字段。policy保留既有原任务、record、preimage、raw、response和stable身份，并仅新增紧凑 `sourceDirectionContext`：准确bindingPath、两侧原alias及typed实体引用、原binding的reference对象或null、原sourceMap摘要和context摘要。context摘要覆盖除自身外的完整规范内容；它自身不是来源能力，必须由真实Handoff从认证原答和原sourceMap重建，保持原resolver可处理的自环。CORRECT按原pair展示程序生成端点及待审reference，独立CHECK展示真实proposal只改方向后的程序端点和原对象定义；不得把模型填写端点、按名称猜配或自行翻转当作后像。原始R、兄弟记录及全部未授权字段保持，CHECK中被质疑的引用和未决问题原样保留。正式新格式仍需独立RED/GREEN、实际授权内的新CORRECT/CHECK和fresh Reader；上述方法答不能伪装成既有Loop合同或直接进入累计采用。

同一scope内可能有多个方向记录，故模型可见的 `programRefs` 按真实recordRef逐项绑定，READ展示Handoff认证的前像，两端定义仍来自原records；CHECK仅对目标的实际atom生成后像端点。该上下文不增加primary、不授额外编辑或采用权限；模型输入回放须重新计算并核对这些程序读回，不能接受外部修改的前像、后像或引用。

第二次真实执行的内存断点已准确核清：Publisher重开旧MIXED前置时，`CheckpointReader.reopenScopedCatalog`在904行把全部`outcomes.toJson()`集中成`compact`数组，再用完整`encodeCanonical(...).copyToByteArray()`核准入的`responseSetSha256`。旧314项规范数组实测14,427,207B，摘要`9d12150ebfd2513f1f97b42eca31c30d98df393783a9142b7bca34bc80faa593`与旧准入完全相等；该行没有编码650MB清单。实际失败在`ByteArrayOutputStream.ensureCapacity`，说明当时其余驻留值已使堆缺少扩容余量，不能由该栈推出全部存活堆分解。可复验的实际文件路径、逐行上限2MB的原始outcome跨度扫描、字节数与摘要见[有界证据](../../../.workspace/current-business-e2e-closeout-20261115/prior-response-set-digest-evidence.json)和[测量脚本](../../../.workspace/current-business-e2e-closeout-20261115/measure_prior_response_set_digest.py)。脚本没有解析大清单、启动JVM/模型或写运行状态。

该直接热点只在Reader内消除：两处相同的response-set核验逐项调用既有`CanonicalJsonCodec.writeCanonical`，把一个`outcome.toJson()`依原顺序写入SHA-256流，以准确的`[`、`,`、`]`形成原规范数组，不保留全部临时树或整包字节。完整字段、JSON null、转义、Unicode、数组顺序及旧准入摘要不变；旧回执、来源、冻结、范围、原答和独立重开核验均保留，不增加跨拥有者缓存。先由直接RED证明旧汇总分配，再核旧算法摘要等价与字段/顺序变动拒绝，随后相关Store/Reader消费者和实际Java17/4GiB路径；单点流式摘要通过不保证整个4GiB发布或重开已通过。

**同次前置目录手递：性能后继，未实现。** 14.4MB缓冲只是实际失败的最后分配；更广的已证交接问题是同一次SOURCE执行已核过旧目录，发布时仍完整再读。[Executor282](../../../src/main/java/org/sourceanalysis/app/runtime/PersistedOntologyRunExecutor.java#L282)经`requireScopedContext`1460进入`authenticateScopedBusinessPriors`1596，在Provider前核旧run的FINISHED状态、保存请求/输出、冻结配置与历史campaign，并在1667/1680真实重开LOCAL/MIXED；MIXED内部又经[Reader664](../../../src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyCheckpointReader.java#L664)重开其LOCAL前置。Executor1735只留下`AuthenticatedLocal(prior,outcomes)`，未携已核receipt/selection；3752由同一outcomes生成snapshots，3955进入[Publisher789](../../../src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyCatalogPublisher.java#L789)后再按相同prior/source/evidence/manifest完整重开。这个重复调用链已由源码和真实失败栈确认；准确存活堆分解、重复读取字节与时间占比尚未测量，不以14.4MB摘要修正的四项直接检查关闭整体内存义务。

最小后继仅涉及既有Reader、Executor、Publisher三个拥有者，不改ExecutionContext，不新增持久文件格式或全局缓存。输入仍是本次已冻结run、完整prior引用、source basis、evidence、manifest逻辑摘要、完整final scope和准确affected R+B。Reader在首次真实重开全部认证成功的内部签发一个私有构造的不透明载体，输出已核receipt/selection等小元数据及现有outcomes/snapshots的对象引用；不得用可公开构造的checkpoint record、调用者自组record或“verified”标签代替签发。Executor继续完成原保存请求/输出、冻结、campaign、完整范围、旧stage/reading kind及outcome集合核验，且保持其与同一载体的准确配对；沿本次方法局部跨Provider交付，不放进长驻Context或祖先缓存。Publisher消费前再核本run、逐项完整prior reference、source/evidence/manifest、旧stage及本次scope/affected身份，一次消费；缺载体或任一身份不符仍拒绝，旧调用入口保留原fresh重开路径。

实际发布消费者在Publisher795只用receipt的`payloadArtifacts`组成上游引用，881/884只用snapshots/outcomes认证本轮关系及绑定。载体因此不持有旧catalog树、旧manifest实例、`verifiedPayloads`、原JSONL或原冻结大树；只共享已经需要的结果对象，不深复制sourceMap或全部结果。现有outcomes本身带完整sourceMap，体积并不小，不能把“只增加引用”写成“总驻留很小”。独立新JVM仍从正式文件完整认证来源及祖先。验收须先用直接计数Store证明首次完整核验保持而Publisher阶段旧目录重开为0，再核错run/source/evidence/manifest/stage/scope/affected和二次消费拒绝、原规范字节/上游引用/407范围及正确兄弟守恒，最后串行实测Java17/4GiB整链。该后继尚未实施，不阻断冻结`7a3964…`正式JAR的当前真实复验，不要求为文档方案暂停、重建或重复调用本R/B。

**真实Provider无答边界。** 正式run `f7d81e7f5c55f47d4f0df8b98bdf2cccd4a16458ff972eaea633d38307331830` 的R实际启动一次，终态为 `PROVIDER_FAILED`、无response；完整794261B raw保存CLI的 `Incomplete response returned, reason: max_output_tokens` 与 `tokens used 0`。这不是新业务原答或语义错答，也不能据错误名认定唯一远端原因。实际 `preparedSnapshot` 与共享材料预检整个值相等；四个请求字段 `maxOutputBytes/outputSchemaBase64/systemInstructions/untrustedInputBase64` 全等，Schema60338B、输入786804B及提示5828B分别与真实成功thin方法逐字节相同，摘要为 `93fe119b…`、`d0a4fe5f…`、`bfd80f70…`。本次CLI实际回显的输入及提示也匹配，未发现派发回落旧Schema或反向展开。实际Schema含523个enum值、125处const、142个封闭对象及411处全部闭合的引用；这些统计不能代替远端因果证据。准确文件路径、完整摘要、比较字段和统计见[同请求Provider诊断](../../../.workspace/current-business-e2e-closeout-20261115/source-provider-identical-request-diagnosis.json)。

成功thin方法不是旧答复用或脚本答复：真实结果记 `started=1/reused=0`，有独立启动标记、COMPLETE原答及一次预算观察。两条路径使用同一 `forRefinementMaterials` 正常模式、Luna/low/default和同一启动器摘要 `3832e832…`；现有命令构造直接将请求Schema写入 `--output-schema` 指定的临时文件，传相同忽略用户配置、只读及禁用fast的参数。根编排器已确认本次实际Python启动显式设置 `ONTOLOGY_CODEX_HOME=/Users/yexiaoguang/.codex`，与成功方法相同；此事实按当前编排器证明记录，原toolcall可追溯，但启动command文件没有单独保存环境见证，不补造启动事件或据此虚构配置差异。

首个已证差异是Provider返回完整回答还是无答错误；远端最终网络请求、内部输出额度及失败路径未保存，当前没有确定性程序根因。该诊断不授权重发，不先改token上限、Schema或叠加提示。若后续明确决定进行一次完整原Schema加极小中性输入的可达性探针，须单独记录其调用与范围：它改变输入/提示，只能检验当前格式可达性，不能单独证明原业务失败原因，更不能作为本次业务答案。未来仅在已有隔离编排证据中保存启动器摘要、模式、无敏感值的参数及已解析HOME小元数据，不为此新增生产机制。

**SOURCE严格准备审计与中断收口：独立维护门，尚未实现。** f7的严格 `preparation-audit` 保存失败回执 `15a170f0…`，Provider启动和预算预占均为0，运行状态前后摘要相同。实际拒绝点为 `prepareInspectionBindings`：共享文件已由原重开路径完整认证，返回 `SOURCE_SELECTION_READING` 及非空typed manifest，但审计只接收旧 `SHARED_SOURCE_BOUND_FIRST_LAYER_VALIDATION`。这不是来源目标失效或共享正文丢失。仅扩该kind判断还不够：现审计参数漏带原SOURCE目标及affected，重建会在模式配对门拒绝；后续inspection和Executor也仍禁止affected。此维护接线不得阻断已冻结 `7a3964…` JAR的独立真实复验，不把f7暂留RUNNING当作新run权限，也不通过强制改状态完成收口。

最低修改仅落在既有Runtime与Executor，不新增控制权、外层字段或审计格式。Runtime从已经认证的原冻结文件恢复同一SOURCE目标声明、准确路径与SHA、原affected R+B、协议和规则；目标与campaign仍沿既有认证路径核验。仅该准确模式允许受影响审计，其他模式原限制保持。重建继续核完整407选区、manifest/source、原前置引用与stage摘要、原输入强类型值及整个再生成冻结值，最终须通过原 `requireRepreparedFrozenReference`，不能比较字段子集、忽略摘要差异或改用current-readiness。预算只重开已有cohort，不初始化、签发、预占或迁移余额。

Executor的SOURCE审计分派复用真实执行的 `prepareScopedReference`，传同一来源能力、准确协议和原完整范围，禁止经过硬编码R-v2的旧检查准备分支。完整历史前置认证后，在构造可用snapshot与published视图时使用同一exact-affected遮蔽，旧同键R/B不得回填。原四LOCAL及一项C仍按其原拥有者认证并供上下文使用，不因递归准备成为本run的新任务或readyPool成员；SOURCE当前执行阶段仅为原affected两项，完整冻结选区不缩小。

失败R只认证其实际原request、准备指纹、source-map、启动、raw及已结束的失败终态，不作为成功业务控制或有效关系。SOURCE审计应从准确来源能力指向的本次R重建准备，再用既有saved-use检查核与原prepared snapshot完整相同，并核实际启动和raw保存状态；这些只证明准备与终态归属。无response的 `PROVIDER_FAILED` 保持失败，不签发可用REFERENCE snapshot，B必须报告缺新R而阻断，旧成功R不能补菜单。没有终态、仍有未知STARTED、raw不一致或重建指纹漂移则审计不能据此完成。旧模式要求成功控制项的规则不普遍放宽；沿现有任务disposition/savedStatus表达实际状态，不增加成功标签。

该严格审计只产出现有只读回执，`complete`表示认证和处置读取完成，不表示业务成功、发布完成或获得重发权限。中断收口继续独立核实际命令拥有者/退出、无活动拥有者、完整请求与冻结/配置/状态摘要、原预算和原失败原件； `requireClosurePreparationAudit` 继续拒绝current-readiness回执。修正审计后另存新内容地址回执，失败回执不覆盖，后续是否调用仍按已经批准的真实业务范围决定。

直接正反例限定在该门：合法SOURCE共享冻结可按原目标/affected完整再生成，Provider、预算及状态均无增量；错目标SHA/协议/共享引用/affected或任一冻结差异拒绝。实际失败R与其完整准备和raw一致时仅报告失败终态；缺raw、错指纹或未知STARTED不能冒充完成。带旧成功R的前置下，新R失败仍使B阻断，原C只作原上下文；普通旧审计控制及current-readiness禁止收口保持。先在现有准备审计和saved-inspection接点建立这些限定反例，再由实际小冻结/保存终态证明重建，最后独立执行严格审计与既有收口，不用真实模型探测维护代码。

共享SOURCE的限定工程门、实际Factory守恒、d23真实R/B执行发布及正式4GiB独立查询已通过，原失败与内存/Provider边界仍保留；这些结果不证明整批业务正确。不缓存大树、不削减来源认证、不加堆。后续范围仍按实际来源、准确受影响任务和已授权预算决定，单个Schema或格式测试不能替代业务修法。

**本条原始方向修法门：限定通过，尚未正式采用。** 实际d23的原生关系`native-record:b6e1c376…`，稳定身份`76b115c258c0b688870d403cfacc5e8f20c26dc5f84a6e3a6317ae7d67a3ba1f`，位于`/comparisons/comparison-3/bindings/0/relation`。原source alias entity-14为采购订单、current alias entity-5为采购入库；原FIRST_TO_SECOND生成订单到入库，与字段持有者引用订单的主张冲突。[限定方法验收及完整原件SHA](../../../.workspace/current-business-e2e-closeout-20261115/direction-method-acceptance-report.json)复核两次真实正常Luna/low调用：CORRECT选择SECOND_TO_FIRST，独立CHECK实际读取同一提案、程序生成的真实关系后像和重新解析端点，返回AGREE、持有者entity-5及被引用者entity-14。实际journal的started/outcome/raw与捕获逐字相等；共享段由4增至6、在途0，CORRECT仅占原稳定目标第1轮，CHECK不另开纠正轮。完整首轮MODEL输入仍为原SHA d0a4fe5f…11ef，原pair、数量和其他原答字段保持，完整R只修改direction叶；两方向菜单未预填业务答案。

独立源码复核的通过依据是准确S7562所绑定的冻结`PurchaseInModal.vue`/B1569，全文SHA`68ced273e9d6dd24dcb9bd6150de277aba3f59c88399fcffcc295f1d01a5f5fb`。原文459—461行选择采购订单来源，463—487行由`linkBillListOk`接收来源明细并写`info.linkId = info.id`，508—510行将来源单号写入当前表单`linkNumber`，直接支持入库持有字段并引用订单。CHECK辅助S7549实际绑定`LinkBillList.vue`，其页面/函数归属说明有误，不作为本门的通过依据；原答保持、不自动重绑，也不为辅助文字再派发模型。两答使用实验Schema允许的sourceRef加说明字符串，原自动`allCitedUnitsIssued=false`保持，不改称精确unitKey引证全通过；本结论按真实sourceRef归属及冻结源码另行核验。此前unit-25被概括为emit的说明也不准确：其实际连续段为按钮，emit位于unit-26，原R引证不由程序替换。

本门仅支持迁入既定五个已有职责内的薄方向适配：显式具名私有修复表示与有限`/direction`权限，锁定原source/current alias及其准确typed refs；首次native READ/盲CHECK和修后CHECK都给出同一原pair与实际direction的端点读回，采用及独立重开从原pair确定性重投影，不交换当前派生边，也不让模型重填generated地址。旧冻结Policy仍按旧规则严格读取，实验两答不改名冒充旧正式CORRECT/CHECK收据；真实目标/前像/raw/start/预算/实际提案及独立核对认证须保留。现有Loop、Checker、Publisher和Reader重建链继续复用，仅在直接消费者证明具体缺口时再议必要变化。该门不接受targetIdentity、整个R、数量、可选性、条件或其他记录，不签发生产采用权限，也不由一个样本推断通用成功率或模型内部原因。先验证该最小接线，再推进双源累计，不扩采集、首轮Schema、提示叠加或上游整改。

#### 原生增量来源的正式准备合同

私有plan显式选择`nativeSourceSelectionMode=affected-joint-stage`，仅允许issue-guided初始阅读；不与current、continuation、saved-read或新readingCampaign混用。正常入口仍执行旧合同。新入口复用正式CurrentRecordPublicationStore及Handoff的delta认证：完整请求范围、冻结affected阶段和任务依赖闭包分开核验；只选闭包中的真实来源，数量均来自任务图和保存声明，不将本夹具的七项、四LOCAL或两目标写成框架常数。所选primary必须来自本次joint实际阶段。准备与Composition重放都依据私有delta能力使用准确成员选择器，其他同anchor成员只是上下文。

冻结`selectedScope`只有operation/taskRefs；affected成员位于`orchestration.scope.affectedTaskRefs`，不能混用。程序复用有界冻结头读取核全部原字节SHA，读取该准确声明，再与请求、已认证joint阶段、前置回执、完整任务图、捕获和Frozen Reader共同认证；该头自身不签发来源或执行权限。OntologyRunInputs的manifestFingerprint与useManifestSha256也分别按拥有者核验，不将两类摘要相等作为条件。正式准备回执绑定该mode及完整directory/sourcePacket/graph/scopes/goals摘要；新进程按同规则重建。

预算仅从已完整认证的准确joint引用读取；旧LOCAL/MIXED的预算各自保持，不要求它们与新joint同cohort。新增readingMetadata(owner)必须先有该完整引用的认证receipt；旧无参跨拥有者全等规则不变。此入口仅重开已有共享段，plan的run上限可以小于共享段上限，不创建或重置额度。

方向上下文由Handoff重新核真实捕获、sourceMap、原binding及其第一/第二选择后签发；context只包含bindingPath、两alias及typed refs、待审reference、sourceMap摘要和context自身摘要。原始地址解析和新紧凑读回共用两值映射函数，支持自环；首次READ和实际后像CHECK都按recordRef呈现，不能跨记录借角色。只有准确/direction诊断能取得新方向权限；fromRef错误不能被程序猜作方向错误。有限修复保留其他问题，不能捆绑改数量或旧引文，也不提升整记录。

现有正式Java17构建及86项直接检查已通过，包括新policy、CORRECT/CHECK出站读回、有限目标生成和采用重投影、旧native回归及plan解析。真实新native READ出站预检、正式运行与发布/重开仍须另过实物门；实验两答不冒充新生产收据。

### 15.4 双来源累计视图的有限边界

现有native continuation只保留有限核心并以本次nativeProjection替换旧nativeProjection，不能用于累计两个不同首层来源。新有限合同分别认证旧正式部分目录和新首层来源／native READ与CHECK；旧目录由既有ArtifactReader核验五文件后一次性移交，绑定准确目录摘要、run和checkpoint，保留完整旧derivedView及其原有nativeProjection、两项采购采用、有限引用核心和未采用数量。新侧沿已认证handoff、任务图、journal及结果绑定准确选中任务和新native record身份，不能按名称重绑旧记录。

累计视图只保存完整旧部分视图与新来源中明确选中的记录，保持不同原生身份；未证明的重复／相似业务主张仅作为候选，不写入旧成员、覆盖旧ID或推断SAME。第一步只验证来源和保留，`acceptedRelationSlices`为空，不复制整个新handoff或将新行升级为整体有效。后续仅当实际合法派发的独立CHECK及其准确字段、来源证据和现有验证器证明有限主张时，才可加入相应有限slice；原始数量、可选性及无关字段不随端点核对升级。旧F3不是新R目标独立阅读的前置。

新能力必须仅由双来源认证入口签发，不能从调用者传入的JSON制造权限；旧树只保留防御性derivedView与引用／摘要，不持有旧handoff或额外源码树。纯投影不授采用或发布权。未来正式发布须使用新recipe/view并由Publisher及Reader独立核完整五文件与两个来源，原部分视图整本阅读拒绝保持；当前仅设计和限定投影，不表示业务CHECK或正式发布已完成。

未来签发应绑定旧run、checkpoint、正式catalog引用和摘要及其完整derivedView摘要；新侧绑定实际joint checkpoint、来源basis、manifest、完整scope回执、实际stage taskRefs、被选记录身份、native scopePlan和report摘要，以及真实READ／CHECK任务与raw响应身份。stage必须由既有fresh Reader的实际coverage与handoff中同一checkpoint已认证header共同验证，选中记录必须来自该阶段及已核scope；冻结配置的对应检查由现有Runtime入口负责。不能只凭外部传入taskRef列表或可构造的数据对象签发权限。两个来源各自认证，历史兄弟冲突与不明覆盖关系拒绝；结果仍待真实新阅读和独立CHECK决定有限采用内容。

本次首个增量目标的已存manifest显示准确传递闭包为七项：原LOCAL `78aaec…`、`982811…`、`a84d95…`、`c0e75b…`，原MIXED中的COMPUTATION `62ab69…`，以及本次REFERENCE `0b455…`和BUSINESS_BINDING `0011db…`。原MIXED中该计算已保存成功，旧REFERENCE已保存成功，旧BUSINESS_BINDING被依赖阻断；这是原文件观察，仍须通过正式Reader认证。逻辑完整scope及原manifest、回执和前置集合不缩小，实际交接只选取这个闭包，不恢复全部任务raw或把旧业务parent重投影为新来源。

现有native投影和scope规划按typed引用键寻找记录，键不含checkpoint；若把旧B及新R一起混入，同taskRef/category/path可能把旧B的历史依赖误绑到新R。增量交接须在这些消费者之前以已核任务图和各源checkpoint／完整stage／准确prerequisite引用验证每条依赖：同阶段依赖使用同一checkpoint，否则须由依赖方已认证前置准确指向目标checkpoint及完整stage摘要；不能按时间、同名或无证明的兄弟来源推断。已选记录若以typed引用指向另一已选任务，还必须具有该任务的直接声明依赖；同任务内引用允许，未选任务仍按原合同标为未解析。本次七项不含旧B；未通过该条件的增量交接拒绝，不将旧记录改绑或合成新checkpoint。保留原旧业务视图与新来源分开，不把来源核验宣称为业务采用。

**最小正式接线，尚未实现。** 已有的 `projectCumulativeNative` 仅是包内纯投影：深拷贝旧continuation视图，从新native记录池按明确recordRef选出候选，并将 `acceptedRelationSlices` 初始化为空；它不读取Store、不认证任一父项，也不授发布或业务采用权限。`VerifiedCatalogRead` 是绑定原Reader、run、output和catalog摘要的一次性能力，不得从公开JSON构造。当前 `openNativeContinuation` 要求原同一handoff及native组件一致，`prepareNativeReviewScope` 也仍按完整旧first/joint阶段分块；它们均不能直接承载这次跨来源累计，原合同应保持。

| 既有职责 | 本次最小接点及不变量 |
| --- | --- |
| Runtime / 选读 | 以297741的真实run、checkpoint、原冻结配置和原策略构造其既有专用Reader；正常核完整五文件后通过 `readVerifiedCatalog` 一次消费原catalog，校验其正式引用、摘要和完整derivedView摘要。该认证重放既有来源，不重新派发或要求旧采用满足新业务Schema。新侧独立从真实新joint、原LOCAL及原MIXED取得Store认证的 `VerifiedSelection`，用 `authenticateTaskGraph` 和 `authenticateIssueGuidedDelta` 核真实stage、完整scope及上述准确闭包；新R/B是否成功、是否存在可选记录以实际结果为准，失败或B阻断不补造记录。 |
| 新侧native阅读 | 复用现有issue-guided scope planner、真实READ/CHECK、journal与 `openIssueGuidedNativeReviews` 认证实际目标、report、预算及source；从新来源真实产物选择recordRef，不能以旧名称或手工JSON替换。此认证不使旧父重新参与新阅读，旧F3不作为新R阅读前提。 |
| Composition | 以新侧已认证 `VerifiedNativeReviews` 和旧侧 `VerifiedCatalogRead` 签发私有双源能力：旧能力须由 `forNativeContinuation` 专用Reader通过原五文件验证产生，增加受限的一次消费入口，同时核Reader类型、旧私有输入引用、run、output和catalog摘要；Runtime从旧已存请求核私有输入归属。消费后仅保留一份完整旧derivedView防御副本及引用／摘要，不再次持有或恢复旧handoff树。新能力必须为issue-guided，且所选record属于其真实新joint的当前stage；绑定两侧checkpoint和review证据。能力内部调用现有累计纯投影，旧derivedView整体保持，新记录独立且初始为候选；重复或跨源重绑无准确证明时拒绝。`acceptedRelationSlices` 初始为空，不从一般CHECK的自由文本推导采用。 |
| Publisher / Recipe | 为该能力增加明确的累计recipe及对应derivedView检查，复用现有issue-guided producer、五文件地址、策略与安装机制；只接收认证能力，生成catalog、coverage、admission、refinement和source-map，并把两源准确引用列入upstream。旧recipe、旧文件及已证业务结论保持原样；只有现有五文件合同无法表达并被直接验证证明时才另议新增外层Schema。 |
| ArtifactReader / Runtime重开 | 增加仅针对累计recipe的显式验证入口，独立重新认证两源并重建五文件，与完整receipt、upstream、策略和保存字节逐项比较；沿用部分视图的整本阅读拒绝。Runtime冻结新plan中两侧确切引用和选择，并在发布及新进程重开时分别重建能力，不绕过旧Reader的同源约束。 |

#### 首个P2的Runtime输入与准确选读（目标，尚未接通）

沿现有 `ontology-plan-issue-guided-native-review` plan分支，只增加一个语义字段 `cumulativeBusinessParentRun`，值为旧正式业务run `297741…`；该字段的存在选择**新的累计route**，不借用已有 `currentNativeReviewRun` 或 `nativeViewContinuation`。继续使用现有 `firstReadingCheckpoint`、`jointReadingCheckpoint`、`selectedRecordRefs`、`readingBudget`、`serviceTier`、`profile` 和空 `tasks`：前两个分别声明原LOCAL `10ebe…` 和本次新SOURCE联合checkpoint，`selectedRecordRefs` 只能在新联合实际发布后填其R/B所产、准备阅读的准确recordRef，不填业务后像。`cumulativeBusinessParentRun` 与旧同源续接、saved-review、额外阅读源列表互斥；原MIXED checkpoint、七项taskRef闭包及旧父catalog/privateInput引用均不再由人另填。解析时该新字段须封闭校验为run ID，并从旧run的Store输出核旧checkpoint；新冻结格式使用独立累计schema值与现有native-review冻结结构，`separatedBusinessSchema`、`openFrozen`、`validateFrozenNativeReview` 须使plan/冻结schema精确配对，不能让普通issue-guided或旧continuation误入。`validateFrozenNativeReview` 的 `nativePreparation` 仍核目录、source packet、graph、scope、goals、预算与first/joint引用；仅累计分支另核由认证结果生成的旧父run/checkpoint/catalogRef/privateInputRef/完整derivedView摘要和新joint stage摘要，不信plan自报这些值。新run私有输入与旧run私有输入分别由各自已存请求取得，不能把新输入引用套在旧Reader上。

选读从**新联合已存请求和认证发布**开始：Runtime核其 `CATALOG`、当前SOURCE覆盖、完整原scope/manifest/source basis及实际selectedTaskRefs；本例请求与冻结完整范围为407项，准确affected及发布stage为R/B两项，两个层次分别严格认证，不能要求407等于2。`openWithFailedDispositions` 以这两个实际R/B taskRef读取新joint；其`VerifiedSelection.header`及fresh checkpoint/coverage须与同一已存请求和冻结配置的对应来源、manifest、scope及actual stage逐值互证，stage须严格等于冻结affected，再取header中完整 `prerequisiteRuns`。本例其中准确指向原LOCAL和原MIXED；保留原列表及两个父项的完整stage摘要，不按run时间选父，也不增一份手工source清单。现有 `firstReadingCheckpoint` 必须等于该已认证LOCAL引用；从LOCAL的实际manifest用 `authenticateTaskGraph` 取得任务图，由新joint的R/B计算依赖传递闭包，再只按该闭包从已认证LOCAL取四项、从已认证MIXED取一项C。各父的`openWithFailedDispositions`重新核本身完整receipt、header、scope、成员和新joint声明的checkpoint、sourceKey、manifest及完整stage摘要；若旧MIXED还含旧R/B，该两项不入选。来源无法唯一归属、依赖被阻断、实际阶段不为R+B或闭包不正好为七项均停止，不按名称或顺序填补。三份`VerifiedSelection`交给 `authenticateIssueGuidedDelta(selections, graph, newJoint, actualStageTaskRefs, basis, sourceReader, journalRoot, includeUseContext)`，复用其阶段、准确前置和typed依赖来源门；`prepareNativeReviewScope` 在普通first/joint分块前分派这个新分支，不缩小任何首层正式发布的scope。

任务图与这些来源选读明确复用正式native入口已有的 `CurrentRecordPublicationStore`：按来源run的已存请求、准确source basis、冻结元数据和原输出registry分派到拥有者Store，并原样使用其流式visitor验证。实际handoff v2探针误选 `scopedPrerequisiteStore`，该wrapper未转发visitor而落接口默认拒绝；这是探针入口选择问题，不是底层原件损坏或正式native读取故障。v3须与真实native Store入口对齐；不为该误选补生产scoped API、新缓存或全量reopen回退。Source header、任务图、完整scope及actual stage的认证能力保持，取得真实handoff前不得绑定native anchor或派发纠正。首个未完整归档源码的自造guard失败不作确定因果结论，v2已保存407包含目标及认证stage2正确的实证。

七项只是认证的阅读上下文。现有 `OntologySecondReadingScopePlanner.plan(handoff, graph)` 先从它们构造完整scope，再用**已有** `selectExactMemberReviewScopes` 将已声明的 `selectedRecordRefs` 精确限制为**新joint R/B实际记录中的primaryRecordRefs**；四项LOCAL及一项旧C即使与目标共用一个anchor scope，也只移入上下文，不派发各自新的primary READ/CHECK，也不写入累计 `supplementalSourceRecords`。不能在此调用 `selectNativeReviewScopes`：它命中一个primary时会保留同scope其他全部primary。`openIssueGuidedNativeReviews` 当前又在内部重算该宽选择，故累计route须在准备与journal重放两处共用一个窄的准确primary选择模式，复用现有review验证内核；只改Runtime选读而不改重放会使冻结scope与真实READ/CHECK权限漂移。选中record若没有该stage的真实outcome、不是primary、重复、与旧视图地址冲突或没有可读源码，准备即拒绝；若R/B失败或B被阻断导致没有可选record，则保留真实失败，不制造空成功或模型答案。累计重放以**新**joint为首层来源拥有者、以本次二层run为journal READ/CHECK的evidence owner，核同一handoff、准确scopePlan、预算、report和raw capture；旧业务父只在累计组装时出现，旧F3不参与本次READ/CHECK资格。

组装时Runtime按 `cumulativeBusinessParentRun` 重开旧297741的真实请求、输出和冻结配置，使用原 `forNativeContinuation` 专用Reader及其原策略、旧私有输入引用，只调用一次 `readVerifiedCatalog`。Composition的累计入口消费这个Reader签发的 `VerifiedCatalogRead` 一次，按旧run/output/目录SHA核完整五文件、准确旧recipe/view、checkpoint及完整旧derivedView摘要；旧父从此只保留一份防御性视图和引用／摘要，不重新运行旧模型或将旧业务树投到新来源。新侧只接认证的 `VerifiedNativeReviews`、准确joint stage和已选recordRef；私有双源载体调用现有 `projectCumulativeNative`，其首版接受slice数组仍为空。Publisher新增仅接此载体的累计recipe入口，复用issue-guided producer、五文件schema/策略及安装地址，把旧catalog引用、新joint/新review输入和本run私有输入准确列入upstream；五文件明确记录旧完整视图摘要、新stage/选中成员和当前report证据。现有`documentsNativeFirstReadingReviews`可生成新侧五文件骨架，但其中coverage及source-map只描述新handoff，不能被当作旧父已入证。`AtomicCanonicalPublicationEngine`现已登记issue-guided producer的这五种schema；先以实际安装正反例核新recipe是否可沿用，不能只为recipe名预设新增外层schema。ArtifactReader新增累计专用工厂/dispatch，fresh重建双源载体及五文件并逐字节核receipt/upstream/策略/保存值；`configuredArtifactReader`、执行发布、`reopenNativeReview`对应处分派累计route，旧普通route和整本部分视图拒绝保持。

首个直接RED应覆盖：新joint真实header可推出且只推出四LOCAL＋一旧C，旧MIXED同taskRef的R/B不能回退入选；同anchor上旧成员在准备及journal重放都变为context、无新primary任务；旧297741从自身冻结Reader一次消费，新run的privateInput不能代替旧run的；错旧父／错前置摘要／错stage／错recordRef拒绝；累计五文件在fresh Reader重建且任一文件或upstream变动拒绝。成功正例只要求完整旧视图逐值保留、新R/B准确候选及空slice，不要求当前尚未取得的新模型答案或旧业务全局重审。只运行这些直接相关测试。

#### 当前方向分项：历史原答、实现与撤下的例外

正式新来源 `8ea1fb…` 已完成 READ/CHECK/CORRECT/修后CHECK，并已发布和新JVM重开。真实修订只有 `/direction`，原子 ACCEPT，整 recordReview 为 REJECT，remainingIssues 为两侧 cardinality.maximum；原run按旧规则 UNRESOLVED，原五文件、四原答和这个分歧保持。

`sourceDirectionSlice`、`projectCumulativeNative`、`openCumulativeNative`、`publishCumulativeNative` 和 `forCumulativeNative` 的有限代码接点存在，不等于真实双来源累计发布、采用及fresh重开已经完成。首个累计START `0964bb…` 返回QUEUED、physicalStarts=0，约649.970秒、峰值RSS4,025,577,472B；旧父认证热点只作历史性能证据，不能据此扩大缓存/恢复工程。

撤下“唯一 direction 原子接受且整记录只剩 cardinality 拒绝才可签发 slice”的专门新采用规则，以及据此继续双源累计接线的实施目标。新阅读不按字段名裁定哪些业务拒绝可以忽略：通用意见明确实际阅读和修订范围，程序忠实保存其不同意见，机械投影仅依据已经明确接受的决定。原 REJECT 不能变成自动 ACCEPT，已采用的旧关系/核心也不能被回退。

已存在的累计/slice旧合同只在认证相应历史原件时严格读取；不得让新生成或第二轮交接先经过 direction/cardinality 特例。真实双源累计采用和整图正确仍未据本节证明；此未完成事项不自动转成新实施任务。

### 15.5 当前差集的普通阅读准备门

#### 已取得的真实门与未通过的事实

0964bb累计目录已正式发布并由独立新JVM重算五文件：唯一direction slice为SECOND_TO_FIRST，typed持有端为原入库LOCAL、目标为原订单LOCAL；wholeRecordAccepted=false，两侧maximum拒绝保留。旧297完整derivedView逐值一致，17份保护产物与6374份原历史文件无漂移。对应实际采用及守恒回执位于本轮workspace，不能把该有限结论扩大为整记录、全局身份或B的正确性。

同一首批剩余两次由B五成员scope使用，639c19真实READ/CHECK、发布及独立重开通过工程门。READ为1 KEEP/4 NEEDS_SOURCE，CHECK的5个ACCEPT接受这些审阅意见，不接受原始业务值；正式目录仍98候选/0 effective。实际原请求菜单四个callPairs数组为空、validReferenceCatalog无call/query，证明没有可选的已认证调用对应；这不是从UNRESOLVED输出倒推，也不表示前端代码/参数不存在。实发代码确含headerId/mpList/linkType和请求调用；两答将另一个页面初始化片段误当筛选出处，完整事实门不通过。数量减法、金额累加/取负有代码，但分支范围、保存后累计更新、币种及阶段完整性不能随工程通过。原答及错源保留，详见`native-binding-factual-evidence-report.json`；不为辅助引用先铺新发布机制或改HTML。

首条继续条件是安全的真实纠正、有限采用、发布及重开，不新增“全部B原值先已证”的全局前置。R子门已经闭合，B未决不改成通过；P4准备/方法/预算合格后，只可续接与这些B问题无准确依赖且不冲突旧采用的独立成员。B依赖链继续保留候选或阻断。此规则遵守原计划的正确独立项可采用、坏项局部隔离，不授权未准备的批次，也不把零effective误报成业务成功。

P4的历史库存与当前准备必须分开。已定位的78份旧答均能按原身份认证，但其历史回执并未证明任何一份精确匹配当前新请求；43份容量任务均为旧3e拥有的REFERENCE，不能把旧136项回执或本例d23的两项SOURCE stage当作它们的新准备。d23实际只替代已声明的R与B；B的旧空菜单结论已被本次真实非空菜单及新答取代，其他旧成员仍各有准确拥有者。

**历史来源携带不等于新请求缓存命中。** 后续代码/实物核查确认，78份旧答中1份R已由d23准确替代；其余77份为69R、8C，其中12份原合同完整、65份不完整。它们可以申请按原拥有者和原冻结合同认证为历史来源候选，不必伪装成新normal请求；但不能凭库存报告直接签发来源权能或升级业务状态。Provider缓存复用仍要求精确指纹及成功、结构/合同完整。d23的七任务handoff仅涵盖新R和一个旧C，未替其余候选完成全来源认证；必须经已有SelectedReader、Handoff及ScopePlanner的真实消费门取得准确范围，不能把额外76项塞入只允许七节点闭包的delta入口。具体证据为`p4-historical-answer-source-reuse-audit.json`，未通过的诊断和隔离保持。

SOURCE_SELECTION_READING绑定准确的原R2、候选R3、角色阅读／核对及原物理位置。只有pilot的真实材料具备该证明，不能删除其保护、为其他任务填空反馈，或为每项新增角色模型前置。普通GROUPED_SOURCE_UNITS_AND_PRIOR_CORROBORATION入口本来允许null nativeTarget／sourceSelection；当前Factory仅在SOURCE分支使用有限unit编码，普通grouped仍展开逐unit菜单。Executor的普通和affected分派、ScopedBinding对projection／validationPolicy的组合限制，必须分别由实际消费者核对，不能把直接Factory实验称为正式执行已接通。

先做最小零模型容量探针：从43清单按稳定顺序选择一项真实超限任务及一个已有合法对照，认证各自材料、typed前置与来源。A调用实际Executor的普通grouped准备，返回真实准备值或准确容量拒绝；B单独调用已有Factory的grouped加已存在SCOPED_READING表示，明确仅为格式实验。两者均无角色反馈、无Provider、无预算预占。只有真正返回的请求才能计正文、UTF-16、Schema、菜单；容量拒绝前未返回的值不得补造统计，也不得临时提高权限或容量使其通过。若B有完整输出，再仅以现有有限编码替换unitKey叶，逐值证明菜单集合等价、其他Schema和全部业务材料／前置保持。最小门成立后才扩到43项。

若现有入口不能组合，应先固定真实拒绝和最小普通有限协议差额，在已有Capability、Factory、Wire及冻结／Executor回读职责接通。新协议必须不要求pilot反馈，旧SOURCE能力和旧请求字节保持严格；不改采集、业务字段或手填业务答案。离线编码证明不授执行资格，不允许把替代Schema直接派发。正式当前回执必须绑定实际采用的表示、新指纹、准确来源分区与任务依赖，再生成调用角色图。未取得该门前，不宣布43项ready，也不据旧计数估算P5调用量。

首条实物探针进一步限制该方案：06aa是GENERAL_LINK、18份LOCAL前置和两entry，而非SOURCE_SELECTION。真实Executor grouped为2303882 UTF-16，直接Factory SCOPED实验为1923650，均超过1048576；合法控制两路可准备且有限unit菜单集合等价。因此不能先上线普通有限编码后声称解决容量。容量前导出按实际assembler/投影还原，模型输入2070838B、Schema216111B与原拒绝长度一致；因旧回执无输入SHA，只能注明长度匹配而不冒充旧字节摘要相等。366份body文本均不同且均有引用，1778个引用单元登记、18份完整先验和REPORT_ONLY权限均已量化；body额外398694B不是重复代码的证明。下一步只试可还原的单元登记共享和记录列组织，所有业务值、状态、字段、数组顺序及权限原样保留；若不足，先报告实际职责/比较范围差额，不以删指标、抬容量或增加角色反馈隐性放行。

该GENERAL_LINK范围的实际因果链已核准：Planner优先固定同pagePath的具体use配对；两页不匹配时保留entry-pair的左右残余use，generalLinkGapTask将两组全部LOCAL作为前置。Assembler对左6、右12显式双循环，生成72个唯一fixedLinkPairs，实际集合严格等于6×12；technicalGaps同时标记UNRESOLVED_USE_PAIR，72项共享同一entry-pair技术线索。这是完整候选比较范围，不能把fixed字样当成已证业务联系，也不能声称72项可直接删除。若要分题，必须完整覆盖这些比较及各自必要上下文，准确记账并按键重建；若要收窄前置REPORT_ONLY职责，必须明确属于新权限合同而非无损压缩。当前两种改动均未实施，先检验既有数据的无损表示收益。

### 15.6 保留完整范围的有界比较阅读

**用户决定与现有实物。** 用户已选择保留全部范围，按比较分组阅读，不选择收窄首轮权限。现有无损共享实验能还原完整输入SHA `16d95895…`，但加634单位说明后仍有1,805,614 UTF-16单位，未通过1,048,576字符门；字节上限10,000,000B另行核对。该实验报告为 `p4-first-capacity-input-export-v1/lossless-sharing-experiment/report.json`。不能把格式小幅减量或只减少fixedLinkPairs当成解决正文/前置容量。

**先验证实际小片，不先铺执行框架。** 本节是普通GENERAL_LINK的有限分组，不借SOURCE_SELECTION能力，不修改采集或原manifest的任务/前置，不删除旧判断范围。现有Factory/Assembler先认证原完整根材料，再按原比较键、typed前置和实际用途生成分片；调用者不能把随意删掉前置的对象冒充完整根。第一个探针只读已导出的认证材料与Schema，使用中性UNRESOLVED作格式载荷，调用真实解析/校验消费者，不写业务后像、不启动Provider或预算。输入筛选只能依据已存在的use、完整代码单元、正文位置及准确typed依赖；未知闭合关系保留并报告，不能按名称或关键词删源码。

**先取最简单的比较片。** 原REPORT_ONLY是可选报告数组，没有minItems，提示也未要求对481项逐个全面复审；72×481是权限域，绝不是34,632个必答项或调用节点。首先曾测量一组比较仍附18份先验：完整来源保留时，即使再加机器编号共享仍超字符门。这个对照保留，但撤回“每片必须展开18份前置”的过强前提。原提示要求逐场景读取两侧选中定义与源码，正常分组应展开该pair两端完整LOCAL及实际typed/调用/实参/条件依赖；全部pair的上下文合起来覆盖原18份先验，完整根仍在程序侧认证。每片保原481个可选报告权限，未展开目标不能据此算已审。不能只按许可排列要求几千新阅读，也不能只按原JSON大小声称正常上下文选择改变了业务判断范围。

**分清读取职责与汇总职责。** 主关系片拥有原比较键的state/evidence/gaps/bindings；全局entityChecks/entityDetails槽各确定一个拥有者，其他片可读取相同定义但不重复回答。Schema以根完整前置保留原481个REPORT_ONLY目标及原affectedScope选择，再按已签发的比较、输出槽、当前源码单元与实际阅读范围生成子Schema；不能直接从两份可见前置重新生成而悄悄删掉其余报告权限。同一(pair,target)可有多条不同问题，必须保数组顺序和多重性，不能用Map去重。空报告只表示没有报告，不证明所有原记录正确。当前不建设独立报告角色；只有真实片仍不能通过且业务需求有据时再列差额。

**根技术告警与本片材料不同。** PARTIAL_NAVIGATION的原count为根事件数，不能改成本片sourceUnit个数或清零。原根gap按其完整摘要保持；本片通过原use/source归属与Planner相同的有向调用闭包保留实际来源，记录active gap投影和被排除的根引用。旧Projection本已有按输入sourceUnits/useRefs投影gap的机制；不得因为根告警列出其他用途来源就给每片恢复整根正文。原gaps若已投影，须先从准确旧receipt按摘要恢复原声明，再生成新的part投影证明，不复用旧V1 marker。首个稳定pair实物为525个原source单元、350份完整正文、602个原证据unit；两端LOCAL的31个sourceRef均在范围内。相反，保全部18旧答仍只带这些出处，会遗漏27个旧引用，不能称完整18份上下文。

**完整性不等于猜答案。** 分片计划由原数据确定有序比较、全局槽、报告域、上下文及来源；每个主输出槽只能有一个拥有者，每个报告权限组合只能属于一个报告片。覆盖不得缺失，也不能用相同文字或同端点合并。真实回答的unknowns、limitations、unresolvedScope逐份保留；readUseRefs只汇总模型实际声明的集合，不能程序补写“已读”。数组原顺序、null与缺项、路径、字段条件和操作数保持。缺片、重复槽、越界报告、来源漂移在程序聚合前拒绝；语义矛盾仍由既有核对处理，程序不投票或择优。

**原答与程序派生值分开。** 每个物理请求保存自己的输入、Schema、提示、指纹、实际启动、raw及终态。程序按原字段位置回填派生根结果，并保存逐字段/逐数组成员的原raw位置；不新造一份“合并后的Luna原答”或虚构根启动。完整派生结果再交原全根Schema、端点Resolver及Validator。Publisher、Reader和Native Handoff必须能重新认证计划及全部分片原件，单答历史路径继续按原规则读取。

**已证明的生产差额。** TaskExecutor当前用root taskRef的SHA作为唯一jobKey并拒重复taskRef；RoundResultSet、Publisher/CheckpointReader及Handoff的raw匹配均假定每根一份prepared/response/raw。因此现成分块选读不是同根多原答汇总能力。需要在这些实际拥有者处增加明确有限分支，不能只改提示/Factory，亦不能伪造普通OntologyUseJobOutcome使旧消费者通过。最小文件清单在隔离消费者探针后冻结，不预称两三个文件即可完成。

隔离输出探针已经以正式21bf46bc JAR的真实解析器/Resolver验证75全局槽、72比较回填与481可选目标；旧全根Schema拒绝部分回答，重复槽、错owner和未知target拒绝。2.565秒/RSS332267520B，未经过业务Validator或Luna。非owner片省掉其他片的entityChecks时，不能直接取得完整R的corroboration：先逐片核结构与权限，完整汇总后再统一Resolver/Validator，不补造CONFIRMED。稳定首pair拥有其全部七个alias，作为最小方法例；生产全范围仍须核完整拥有者覆盖与失败处置。

有限unit编码可复用已有构件，不能再以格式失败反复派发。实际GENERAL_LINK完整及部分Schema共2621枚举值，已有有限trie构件将其变为843；1778合法选择反展开全等、5334个非成员变体拒绝，其他字段和481目标约束逐字节保持。单pair由实际Factory生成的相同叶对照为775枚举值。这是离线格式等价，不签发SOURCE_SELECTION能力，也不等于远端请求或业务答案已通过；新请求/冻结仍采用明确新身份。

实际第一片的容量/权限模块门已经通过：正式JAR复用原Projection和Factory提示，模型输入623332B、完整呈现602713 UTF-16单位、Schema127629B、含提示/包装/Schema756756B，845枚举值；原REPORT_ONLY target和affectedScope展开后规范字节全等，readUseRefs独立限制为实际两用途。过程2.738秒/RSS329396224B，512MiB堆。模型SHA `12a0f3ee…`、Schema SHA `4815d009…`；两份part投影回执单独保存，不伪装旧V1/Runtime认证。当前只读导出不包含真实manifest Task.recipe，故尚未宣称完整Validator或执行资格。下一步只做同操作来源/manifest/旧答重新认证及确定性分片，再用新Luna验证方法；不因此先投入所有Publisher/Reader修改。

**真实方法的当前失败与受控后继。** 正式Store同操作重开已证明根四文件、18份原答及本片请求可再生；实际normal Luna启动一次后返回max_output_tokens、CLI报告tokens used 0，没有业务JSON，CHECK未启动，预算为13/800且全部终态。完整Schema/成功请求的Sol/ultra诊断没有发现确定客户端违规：1044属性、845枚举、约23038字符串字符、对象深度9，闭合/required/引用可达检查均无已证违例；不能用更复杂或一个长pattern直接宣布服务故障根因。历史上还有同字节SOURCE请求既失败又成功的实物，必须保留远端内因未证。报告为`p4-read-v5-schema-diagnosis.json`。

后继只允许一个有据的机器编号表示候选，先零模型证明再真实验证：由完整根稳定键签发短比较key，模型无需重复维护长散列；只在登记的fixedLinkPairs key/pairKey、linkResults输出键和当前根typed引用路径编解码，原业务文字、旧prior引用、源码、证据及提示不改。72比较双射、481旧目标和602证据权限保持，输入及Schema反向恢复规范字节全等；未界定binding index后缀语言保持。原raw保持模型实际短key，恢复值明确程序派生；旧Resolver/Validator消费恢复后的原位置，不能冒称其为另一份Luna回答。该表示整理不是已证远端修复；一次必要验证成功也只能证明新请求可用，不能倒推旧故障唯一原因。再次失败不得继续猜字段或追加无关提示。 本次短键实测仍失败：实际READ没有返回业务JSON，CHECK未启动，累计14/800均终态；148.316秒/RSS4540944384B，完整诊断保存在`p4-short-pair-real-failure.json`。短键仅是已证可逆表示，未证明修复服务端失败。下一步核实际CLI命令和模型/传输元数据，必要时只做能区分格式可达性与业务输入的最小控制，不继续展开生产汇总。

**远端失败只做可区分原因的控制。** 实际ProcessCommand直接写Schema并送入prompt，没有发送`max_output_tokens`；StructuredProvider的`maxOutputBytes`在返回后检查，不能拿它解释远端token错误。两次子会话使用ephemeral，现存材料没有HTTP状态、request-id或服务端token额度；当前模型缓存晚于失败，不当作启动元数据。Sol/ultra提出按分支停的最多三项Luna控制：先极小中性Schema/输入，成功才用原完整Schema/极小输入，再成功才用极小Schema/原业务输入载荷。每项单独启动并照原800记账，不启CHECK、不生成业务采用；控制指令相同且中性，第三项仅保证业务载荷字节相同，不声称整个原prompt相同。控制成功不代替分组业务方法门，失败后不继续原样重发完整组合。

**输出权限表达的等价整理候选。** 中性控制已证明同路由小格式可返回、原完整格式在小输入下仍失败；具体后台阈值未证。原`targetPriorRef`的222个分支精确允许481个三元组。按相同category与完全相同的有限path集合合并task拥有者，只改变并集表达；不得分别扩大owner和path再做不受限笛卡尔积。隔离候选为46组，复用逐值相同的有限集合并共享三个重复集合，再移除不可达定义，静态为111704B、705属性、968枚举；原为127629B、1044属性、845枚举。模型字段、原raw格式、业务材料、源码与481种选择保持，不增加编号转换器。候选及证明清单在`p4-schema-factored-target-v1/report.json`；先用实际SchemaRegistry核18×14×49全部组合及原解析器，之后才考虑一次同输入/同中性指令的格式控制。实际Java已通过全部12,348组合、15边界及相同机械fixture的旧/候选解析，4.616秒/RSS258519040B；但同输入、同中性指令的格式控制仍失败，9.487秒/RSS328208384B，没有业务原答。此候选只证明逻辑等价，未修复远端失败，不迁入生产；当前17/800全终态。

**只对具体差异做极小复现。** 等价分组没有恢复可达性，不能继续把静态压缩当根因修复。Sol后继核查找到GENERAL可达的`fixedProcess.handoffRefs`为`array(items:null,maxItems:0)`，成功SOURCE无该构造；空封闭对象在两者相同，已排除作为这项差异。真实生成链是`processBody`先引用handoff菜单，菜单不可行时`normalizeSchema`把可空数组归一为null元素与maxItems:0。这能证明构造来源，尚不能证明远端故障。仅安排最多两次独立微控制：先原构造，只有它以同类错误失败后才测string元素/maxItems:0；两者的完整有效语言都只能是空数组，先用真实Java Validator验证15个正反例。原构造能独立成功时就停止该假设；两者均失败也不能宣布null元素是原因。不修改完整业务Schema、采集或业务答案，不自动进入新阅读。原件与依据为`p4-null-item-construct-control-v1/report.json`，每次物理启动照原800记账。 实测两种格式的15个Java正反例通过，原null构造的微请求成功返回唯一允许值，8.249秒/RSS266326016B；string对照未启动。该假设没有复现远端失败，不修改完整业务Schema，当前18/800全终态。

**文件大小控制与合同最小化分开。** 一次独立中性控制把已成功的小Schema仅添加description到127629规范UTF8字节，与原GENERAL文件同大；有效JSON语言仍只有status=OK。生产Wire白名单不接受description，本控制只经通用SchemaRegistry与原Provider，不放宽生产规则。成功最多证明该大小文件可由本地CLI路径读取；未捕获CLI远端包装，不能据此排除编译后grammar负荷。失败也不能直接宣称64KiB上限，因为可能是annotation自身限制。之后如仍需定位，只对真实失败合同做有界分区投影，明确诊断投影并非完整业务合同的等价替代，不能采用其占位输出。

**当前最小失败组合及等价候选。** 实际有界控制证明，关系bindings格式、targetPriorRef的481菜单以及报告其余文字/空值字段均可独立返回；报告affectedScope与evidence各自可返回，但两者不变组合M仍失败。完整证据见`p4-contract-delta-actual-results.json`及`p4-contract-delta-stage-two-results.json`。这些结论只定位当前合同组合，不能外推为业务识别正确或单个枚举有错。Sol与独立源码核查后的最薄候选，只把`scopeRef`中kind=SOURCE的sourceRef583个字符串枚举改为已有finiteChoiceTrie的等长、首尾锚定表示；允许字符串、raw字段、输入、出处、业务权限不变。共享枚举的executionContext等其他消费者保持。先验证全部583成员、近邻/换行/类型反例、其余保留Schema及旧新完整Parser；第二阶段剩余最多两次仅先测M候选，成功才测完整原合同同槽候选。任何未通过都不迁入生产，不构造新targetKey、双Schema或证据采集能力。

实验CHECK使用同一实际材料、实际READ及程序解析的位置，固定核对实体检查、整个pair、整个scopeAssessment及真实非空binding/detail/report/unknown；空报告不生成481项检查。位置由程序确认，含义仍由模型核对。此合同无正式采用权限；支持/反驳须选已发行unit，未决可以明确保留。READ和CHECK是两次独立请求，可在一次操作中复用已完整认证的根及预算，不必在两角色之间再恢复一次旧大链；新进程重开留在正式发布门。

**当前真实方法结果与最小定义投影。** 原GENERAL格式在同一中性输入下使用当前Luna6/low/default已返回，旧5.6对应失败仍保留；仅能确认profile与合同的可达性交互，远端内部原因未证。停止未奏效的Schema因式分解、短键和词表变换，不将它们迁入生产。原623332B真实材料、127629B Schema和原Factory指令随后用Luna6完成READ和实际提案CHECK，同操作271.136秒、峰值RSS3889496064B，均有原答及账本，但事实门未通过：`entity-47`准确指向销售出库单，回答却解释为收入主单；`entity-60`准确指向收入主单，却解释为销售出库。原根、分片、source-map与实际任务路径绑定相同，未见程序换号；CHECK只给typed位置，未明确识别错标签。另有unit-196租户配置被READ错作财务证据，CHECK已指出。新业务值未发布或采用。

最薄后继只改变模型阅读表示，先在隔离文件验证，不改采集、原Schema、Factory指令、原raw、原任务或源目录。程序以已认证`taskRef + category + path`从本片完整旧回答查到原对象，核source-map一致，给每个模型`entityCatalog`项保留原三字段，并并列完整`originalDefinition`。不按名称匹配、不写新对象定义，不将旧候选/状态升级；原前置和源码不删。CHECK复用同一查表结果，在`definitionLocations`中给准确pointer、typedRef及相同完整原定义；实际claim旁只附其机械对应定义，不能填业务判断。严格Factory仍消费原typed目录，该增强值仅进入新模型投影，生成新请求身份。

隔离验收先拒绝错task、错路径、错来源、同task重复前置和实际定义漂移；投影删除增强字段后必须逐规范字节恢复原输入，Schema、指令、bodyStore、引用权限及候选状态保持。七项原定义实测20189B，READ预计增加约3.3%，必须计CHECK增量及字符容量，不声称上下文零增长；不恢复更多旧任务、不加堆或创建全局缓存。然后只做一次原组真实READ与实际提案CHECK，核对象解释与准确原定义、实填端点、出处和未知范围分别成立；不预设两用途必须有关联，也不把两答同意算业务通过。失败先Sol核实际差异，不继续堆提示或展开全部分组接线。方法通过后才冻结通用生产投影与多raw分组的必要接点。

**继续门与预算。** 先证明实际小片容量、原字段/权限覆盖和真实消费者的合法结构与拒绝反例，再冻结必要接线及物理节点数K。首个06aa夹具的72、75、481只作测试期望，不进框架常量。K按实际分片和失败槽计入原800段，不能仍把一根计作一次，也不能把K直接乘二冒充实际二层scope数。新Luna只验证已证明可准备的最小方法；方法未过不扩大43项，P3的B未证仍独立保留。此设计不增加堆、不恢复全批历史、不修改旧摘要或升级WITHHELD。



### 15.7 分组纯值竖切与当前事实边界

定义并列后的一组真实READ/CHECK完成，七个alias的业务解释不再串义，pair仍为UNRESOLVED且bindings为空。过程198.635秒、RSS4101636096B；原Schema/Factory提示保持，READ增加20343B、CHECK增加40686B。此结果证明定义表示方法在该组有效，不证明七实体全部出处或业务子型已核：收入单误选unit-2的mixin出处，实际收入类型文字在已发送B449；Supplier类也不自动证明供应商具体子型。CHECK漏过的这些问题明确保留候选，不授有效业务身份，不为辅助引文再重发整组。

接下来先做不授语义的纯值汇总，复用原Parser/Resolver/Validator；不同时铺满发布链。最小职责为包内分组计划/汇总值及Validator的窄根验证入口。输入是原完整任务、原完整Schema及验证规则、确定分片/槽拥有者、各片真实字段及原raw位置；输出是明确标记程序派生的完整根、逐槽原raw位置及原规则报告。不得伪造一次完整根模型启动或原答，拼接也不赋予CHECK接受或采用权限。

第一组直接检查：至少两片的中性补片与一份真实原答混合时，必须准确标注模拟补片；完整覆盖后交原根Schema/Resolver/Validator。缺片、重复拥有者、错根、错Schema、越权字段或漂移拒绝；unknowns和不同条件/角色不去重，scope只汇总模型实际声明，未读不补成已读。旧单答入口的报告保持。这个单元通过仍不叫正式多raw发布；后续Publisher、Reader与Handoff必须共同认证各片实际started/raw收据，并在新JVM重建。先用真实输入调用这些消费者固定必要差额，再接线，不新增运行框架或扩大证据采集。

#### 完整根验证与实际子请求容量分别检查

完整根Schema认证全部原比较、槽归属及报告权限，是程序重建依据；它在分组模式不发送给Provider。不能先对完整根施加出站枚举上限，从而在分组之前拒绝整个任务。子请求先按确定分组保留完整两侧定义、必要源码、实际引用菜单和不变报告权限，再检查真正出站的Schema、总枚举、字符及字节容量。有限unit编码复用现有编码规则，不扩大可选出处；根Parser继续使用原完整Schema。

零模型43根核查及后继已完整执行：旧15根/79组和28个提前拒绝保留原件；后继先证明成功片model、Schema及投影回执同字节，再在实际子片检查，得到16根/86组通过、27根仍超限。实际剩余26根仅枚举超限、1根同时超字符限制；具体大菜单须由真实失败Schema定位，不能将根的过早门当作全部原因。保存具体菜单和实际限制，不移除业务范围或以放宽Provider门通过。

容量结果只决定物理阅读组数，不授予执行、语义接受或预算。正式接线必须认证各片原始请求、raw、启动及终态，用原根规则重建结果；不得将中性补片当真实回答，或制造一次不存在的完整根模型调用。二层角色数和纠正历史仍从正式结果及依赖重新计算。

实际失败子片的1134枚举中，903项是共享sourceRef有限词表；同一叶只有执行上下文和SOURCE范围两类sourceRef消费者。仅当实际子片仍超过枚举限制时，可复用现有逐长度有限trie编码替代这个共享叶，保全部原字符串与两类消费者的同一语言；不删源、不改报告范围、不prune其他定义。动态解析拥有者和全部引用，要求原叶仅为string+唯一S数字枚举，陌生词法或非sourceRef消费者拒绝。未超限子片保持原规范字节；完整根Schema及旧格式读取保持原值。新出站Schema使用新指纹。

WORK `source-ref-finite-java-proof-v4/report.json`的实际Java/SchemaRegistry/原Parser证明已通过：903成员及非成员/非字符串、两处消费者、1000/1001门槛、其他格式值和成功片保持。实际失败片枚举1134降为231；完整中性值只证明格式，不是业务答、启动收据或采用。所有43根已使用这一精确候选重新测量：35根共399个READ组容量通过，8根剩单比较字符超限992—8897单位，枚举已合法。实际报告为`all-capacity-roots-source-ref-finite-audit-v4/report.json`；新生产请求的模型可达性仍须由真实调用另证，399不是全链调用预算。

### 15.8 P3 UI_CURRENT 与 callState/单操作数组合：停止专用修法

**已核事实。** 真实 B 两条 UI_CURRENT 原答均填 CONFIRMED_DIRECT；当时四份前置的 program callPairs 菜单为空，valid calls/queryResults 为0。原 C 仍有16份queryResults、118份方法及8条未确认/间接调用，因此空确认菜单不证明没有代码、参数或页面算术，43个GENERAL_LINK也不承诺补出确认菜单。旧B Schema本来允许 NOT_APPLICABLE/CANDIDATE/UNRESOLVED 及限定源码表达。

**真实方法。** a178281d 的CORRECT把 callState 改为 UNRESOLVED，并将条件引文指到已给原文371行；CHECK接受这两处修改，但整记录 NEEDS_SOURCE，认为 OTHER/单MEASURE引用没有证明 preNumber减finishNumber。被引LOCAL量实际上是按header_id汇总oper_number的SUM。该结果仅候选发布，没有累计业务采用；原答、错依赖和分歧保留。

**已撤目标。** 不再建设或继续迁入 `ontology-native-record-repair-with-local-call-state` 与 `ontology-native-record-repair-with-local-call-state-and-source-operand`，不为 UI_CURRENT+callState+one-operand 组合签专有owner、诊断权限、候选过滤、结构槽策略或新方法门。上述标识在Policy/Material/Composition/Runtime中已有有限实现，尚未从代码移除；它们只保历史读取，不作为新生成入口。OTHER/OPAQUE与STRUCTURED应作为实际表示交给模型，不能据此让程序决定公式业务上该如何改，更不能为每次CHECK暴露的新问题再加一个组合。

**通用替代。** 程序交实际原量、其实际输入定义、页面原文、调用菜单及原状态；模型可以判断调用未证、公式引用错误、仍未知或保持原结论。若在明确预算内再读，仍用通用阅读意见合同保存原答及新意见。程序只核结构、真实引用、来源/权限及同一当前值的保存，不预写 SUBTRACT、PARTIAL、UNRESOLVED 或强制ACCEPT。读错仍是本次模型失败，不自动追加补采/修法/发布工作。

**机械交接事实。** 曾发现 `nativeSourceSelectionMode=affected-joint-stage` 被整个父binding复制到current而触发 `validateFrozenNativeReview` 拒绝；隔离副本只去旧模式即通过。共同来源/范围与本次意图区分属于确定性组装责任，不能用删除名单逐例放宽合同。其准确代码处理由后续根设计核定，本节不再为P3扩大生产接线或声称正式修复已完成。
