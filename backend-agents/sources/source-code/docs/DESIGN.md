# Source Code Analysis Agent：从源码到仓库业务过程

## 0. 核心职责与不可越过的边界

本项目是组织证据并驱动模型阅读的framework，**不是保证模型每次正确的业务判定器**。第一轮从准确源码材料识别局部业务语义；第二轮读取首轮结果、已有决定和必要原文，进行精读与核对。程序负责忠实交接、来源定位、可解析结构、准确引用、执行权限和保存，不替模型作业务结论。

允许的通用结果检查是：识别了哪些本体、它们之间有哪些关系及各自约束条件；有哪些指标、维度和规则；这些内容声明作用于哪些本体、属性或关系，其引用能否准确解析和保存。可以询问模型漏识别、矛盾或未知，不在程序中预置应当识别成什么对象、关系或公式。两个本体之间可有多条不同角色的关系和不同条件；未识别、未关联、未确定应真实报告，不等同于程序必须继续修复。

- 可以把证据组织得更细、更清楚；必须保留调用、实参、条件和必要正文，不预填业务答案、不因模型说缺证就重采实际已交付的材料。
- 可以在有界实验中调整证据粒度、提示词，读取更小范围，或按已授权预算增加阅读次数，以改善模型效果。保留失败和必要上下文，不保证最终正确；不得借此持续增加输出约束、专用业务规则和递归前置，使工程无法收敛。
- 模型会读错。材料已经完整交付、程序未串值而模型仍误判时，如实登记模型识别失败；不能自动认定框架必须增加一种处理。更换模型是否改善需要同条件证据，也不是程序保证。
- 不围绕某种错答增加公式、量分类/阶段、实体必须识别、父归属或特定关系形状的特殊正确性门，不按预期答案生成或修饰业务结果。必要的来源、身份、引用存在、格式、容量和权限检查独立保留。
- 模型之间可能分歧或共同读错。已有通用第二轮阅读与核对不等于语义真值；不强制接受，不为追求全对持续增加纠正分支、扩大依赖审阅或模型调用。错误、未知和未审状态必须真实可见，不能宣称已核正确。
- 经过验证的实验先按原任务和含义完成生产交接，再评价识别效果。发现通用程序传递或保存错误时另行作有证据的最小设计；不得以接线为名不断变更业务输出要求。
- 端到端运行是否贯通与模型识别是否正确分别验收。一次运行可以完整结束并报告识别错误，不能用程序通过冒充业务正确，也不能为制造正确率无限扩建。

本节是当前最高设计边界，与[项目执行约束](../AGENTS.md#核心职责组织证据不保证模型语义正确)一致。旧实现中的业务专用门、特殊修订合同及旧详细设计的冲突要求纳入审计差距，不作为新增开发授权；原件、历史合同和已采用结果保持。此次要求更新不表示相关生产代码已经清理，也不恢复暂停实施。

固定构建实跑后新增的通用材料差额归[普通两轮阅读材料合同](modules/evidence-ontology/ordinary-reading-material-contracts.md)、[代码台账](reviews/ordinary-reading-contract-remediation-ledger.md)及[实施计划](plans/ordinary-reading-material-contracts-implementation.md)，生产尚未实施。它只修改引文运输义务、紧凑表示及原编号交接，不新增业务语义门。

当前具体清理见[阅读驱动结果设计](modules/evidence-ontology/reading-driven-output-design.md)、[逐文件移除台账](reviews/semantic-output-removal-ledger.md)与[后续实施验收计划](plans/reading-driven-output-cleanup-implementation.md)。新普通路径只保存阅读结果和第二轮意见，不自动CORRECT或套旧语义准入；旧已签结果仅按原合同只读重建。

## 1. 目标与当前状态

从明确冻结的Java/Spring/MyBatis仓库解释：有哪些业务活动和过程，每一步为何发生、输入什么、受什么条件约束、改变什么、何时拒绝、怎样衔接，以及哪些关系仍不确定。正式业务出口是 `business-processes.md`，附结构化目录、覆盖与来源。材料完整性、业务覆盖和语义质量分别判断。

main的Step01–05已完成JDT-only导航、可选持久化材料、统一阅读包及保存/重开；固定来源有325包、326入口处置和1个导航失败，见[取材交付](supplements/jdt-persistence-reading-materials-delivery.md)。实现分支 `codex/step05-activity-full-generation` 的 `51b6625` 已接通新Step05→Activity及正式Step07入口，真实保存418条新Activity；旧326条保持原样。当前工作树还有未验证的审查修复，不能把分支能力或运行结束等同于已合入main、范围完整或全仓业务质量通过。

当前收尾详细设计见[端到端业务交付](end-to-end-business-delivery-design.md)。范围完成性、历史结果接续、同入口切片关系、局部引用及 WRITE 职责已有实现和直接测试；真实端到端业务过程仍须按“先样例、用户确认、再全仓”的边界验收，不能用程序通过代替业务质量通过。

流程发现已实现系统认识、聚焦选材、候选阅读检查、事实起草、受约束写作和最终规则核对，保存私有阶段结果并发布业务过程。历史三例发出十二次请求。采购最终核对因容量未发送，销售响应存在未定义用法引用及范围错误，调拨仍有条件限定错误。可读性与业务准确性分别验收。[实测记录](supplements/cross-object-process-reconstruction/three-case-acceptance-result-20260916.md)

Step08只保留历史reader/query/renderer，本轮不设计或恢复新九章生成器。八个固定步骤、semantic key、运行目录与唯一公共RepositoryAnalysisAgent方法集合不变。

源码接入见[源码准备详细设计](analysis-steps/01-verified-source-inventory.md)及[实施计划](plans/source-preparation-implementation-plan.md)：普通目录/固定Git逐项读取、结构化问题、四文件发布与严格重开、具名刷新/排除、新准备路径移除行索引、独立 CLI 和 Skill 已实现并通过直接测试。准备版公共源码 reader 只暴露有效范围；真实发布/重开fixture证明排除的Java/XML不进入`VerifiedJavaProject`、`PersistenceAnalysisRequest`或`MapperXmlResourceView`。新执行先核对配置绑定、保存的 request/output 与重新打开的来源；历史 Step05/M10 材料的实际 LEGACY 来源由其引用的 Step01 publication 只读元数据投影，不为来源检查读取源码 blob。M10重开还核对receipt上游引用与state业务流publication的实际payload引用。选择 `PREPARED_SOURCE` 时，旧 Step05/M10 材料因缺准备版来源及有效排除的材料级证明而拒绝复用。本轮最终直接相关测试168/168、质量BUILD SUCCESS（Spotless 630 files clean，SpotBugs/PMD均0）；资源上限停止枚举后的恢复仅允许NEW全范围，3项新增测试通过，计划按本轮范围收口。以上源码准备计划当时未运行客户JDT或产品模型。其后技术计划已从准备版来源保存新技术结果，见下段；跨版本增量复用仍为backlog。

## 2. 文档权威与内部层次

技术分析当前支持代码与入口采集（可选带前端）、持久化材料分析和材料组装。组装既可生成默认活动阅读包，也可显式发布并重开入口证据。独立前端采集及其与后端结果配对属于另一目标。历史样本的入口及请求数量可查，调用准确性有独立验收边界。[技术分析设计](modules/technical-analysis/README.md) · [入口证据](modules/technical-analysis/entry-evidence.md) · [采购查询例子](supplements/vue-to-sql-walkthrough.md)

Maven用官方 `dependency:build-classpath` 给依赖路径，用 `help:effective-pom` 给本次选择下已求值的项目配置。用户执行或明确授权Agent执行；Agent读退出状态/日志，交输出文件位置和明确的模块/JDK选择，**不手填源码根、编译版本、模块边或私有语义JSON**。Java只读取已有具体字段、绑定已准备源码并核验实际环境，不求值原/父POM、Profile/BOM，不解析或下载依赖，不调用Maven。该协议适用于OpenClaw、Trae等运行器，不能依靠Codex临时补全；Skill负责操作与沟通，Java负责确定性处理。Maven可能加载扩展，不能声称天然零客户代码执行。缺输出或已知JAR/JDK/来源/项目问题阻断；通过后可导航并披露诊断覆盖未确认，不证明编译正确，不自建Maven管理或全文件诊断证明系统。旧 `plan-materials` 已退役，见[依赖详细设计](modules/technical-analysis/dependency-preparation.md)。

主设计维护接力和目标，各步骤拥有实际业务合同。操作、结果格式、推导规则和来源按语义命名。实现中的确切旧字面量及对应读写者由兼容合同和审计保存。[语义命名设计](modules/semantic-naming-design.md)

显式本体链按业务用途执行局部识别、引用核对、计算解释和场景绑定，再进入第二层校准。正式运行已有实时阅读和独立核对，也已从真实已采用结果完成零启动引文迁移、发布、独立重开和实际点击。语义正确性、来源、覆盖和正式准入分别验收。任务范围来自已登记页面及显式入口，既有样本规模和性能记录按原运行解释。[本体设计](modules/evidence-ontology/README.md) · [业务视图推导](modules/evidence-ontology/business-view-derivation.md) · [引文迁移实测](reviews/evidence-ontology-zero-start-history-migration-delivery-20261106.md)

| 主题 | 详细owner | 交给下游什么 |
| --- | --- | --- |
| 阶段CLI、Skill与语义命名 | [阶段交接设计](modules/source-analysis-stage-orchestration.md) | 待审的分阶段选择、可解释摘要、准确输出引用及命名兼容边界；不是已接通声明 |
| 源码准备、完整入口 | [源码准备](analysis-steps/01-verified-source-inventory.md)、[准备Modules](modules/source-preparation/README.md)、[Step02](analysis-steps/02-application-discovery.md) | 有效源码范围、问题和固定字节；后续发现入口 |
| JDT/持久化/入口材料 | [Step03](analysis-steps/03-program-graphs.md)、[Step04](analysis-steps/04-proven-code-facts.md)、[Step05](analysis-steps/05-business-flows.md) | 已保存完整方法/调用/候选/XML/SQL |
| 技术操作接力、环境、前端关联 | [技术Modules](modules/technical-analysis/README.md) | 目标：四个独立操作、准确双分支来源、页面请求匹配与按入口完整JSON |
| 新材料→Activity | [Step06](analysis-steps/06-flow-interpretation.md)、[Activity Modules](modules/activity-explanation/README.md) | 完整ReviewedActivity、来源与覆盖 |
| 目录、过程与发布 | [Step07](analysis-steps/07-repository-knowledge.md)、[业务过程Modules](modules/business-process-discovery/README.md) | 完整过程、归并、五文件 |
| 本体显式分支 | [本体详细设计](modules/evidence-ontology/README.md)、[两层设计](modules/evidence-ontology/layered-architecture.md)、[第二层定义交付](modules/evidence-ontology/definition-delivery-and-business-unknowns-design.md) | 四类用途阅读、二层程序材料准备/模型语义校准与业务图。定义交付方法门、生产工程门和四次真实Luna限定正反例通过；未纠正/采用新业务值；覆盖、语义、性能和准入分开验收 |
| 并发、Provider、阶段尝试、新批次 | [model-job-execution](modules/model-job-execution.md) | 绑定、保存和明确终态 |
| Prompt输入/输出 | [中文Prompt合同](references/semantic-interpretation-prompts.md) | 任务范围与闭合响应 |
| 精确版本/输出归属 | [Activity integration-contracts](modules/activity-explanation/integration-contracts.md) | 配置、来源映射、范围完成性与私有结果 |
| 历史九章 | [Step08](analysis-steps/08-nine-section-document.md) | 零模型读取、查询、重渲染 |

Step03–05的analysis.code/persistence/material、Step06投影/阅读协调与Step07内部职责均藏在既有步骤内，不按表格行数增加公共方法、分析步骤或固定产物数量目标。JavaParser、严格图/Fact/Proof/Flow/Capsule/M10 producer退出新生产；精确历史读者保留。CONTEXT只定义业务概念。

## 3. 八步接力

| 步骤 | 程序责任 | 模型责任 | 下一消费者 |
| --- | --- | --- | --- |
| 源码准备（内部01 verified-source-inventory） | 已实现：接入并保存源码、逐文件核验、明确排除/问题/版本；新路径不建立行索引 | 无 | 公共源码视图及新执行来源检查 |
| 应用与入口发现（application-discovery，内部02地址） | 目标拆运行：独立前端保存请求/单元；后端读既有Maven输出并发现Spring入口/Mapper候选 | 无；外部Agent只操作工具和解释报告 | 前端供05；后端同会话供03，入口清单供05匹配 |
| Java代码导航（program-graphs，内部03地址） | JDT LS/Core→共享METHOD、入口自有CALL；目标修正绑定归属及外部/未知/失败分类 | 无 | 04可选补全、05材料 |
| 持久化材料分析（proven-code-facts，内部04地址） | 官方MyBatis部件/JSqlParser→XML/statement、SQL状态与限制 | 无 | 05按调用关联 |
| 阅读材料／入口证据组装（business-flows，内部05地址） | 默认Packet；显式入口证据从现有技术上游按entryId发布完整相关材料、索引和覆盖 | 无 | 默认Activity按原材料路径；显式本体从经来源认证的EntryEvidence输入读取。独立前端组装仍为目标 |
| 活动解释／局部本体识别（flow-interpretation，内部06地址） | 校验/无损去重投影、实际读取、调度、来源/覆盖 | 默认Activity协议保持；显式本体分支为逐用途LOCAL | 07完整Activity；本体为独立用途checkpoint |
| 流程发现／跨用途本体（repository-knowledge，内部07地址） | 目录/取材/封包/保存/归并/发布 | 默认Process协议保持；本体分支为引用核对／计算解释／业务绑定及独立refinement | 业务过程；或显式本体目录／三图 |
| 历史报告读取与渲染（nine-section-document，内部08地址） | 严格读取历史报告与来源、确定性排版 | 无新调用 | 历史读者 |

## 4. 已保存阅读材料怎样成为模型输入

本节描述默认Activity的后端Packet消费。显式本体入口另用入口证据Reader和Adapter，其技术补充输入及配置由[本体输入合同](modules/evidence-ontology/source-first-input-contract.md)维护。普通阅读包和入口证据各按产品与版本读取。

源码准备只保证明确范围的原文和检查结果，不输出业务关系。新目标中的readiness与检查/保存状态分别表达；用户可基于明确版本刷新或排除具名文件/目录。新来源版本必须被公共reader和旧材料复用入口共同执行，不能只在Skill写“跳过”。首版不做跨版本依赖级复用，旧结果仍可历史查看；具体合同由[来源版本与异常](modules/source-preparation/contracts-and-storage.md)维护。

Step05是材料关系唯一owner。代码阅读材料集引用完整JDT方法、调用的实际/形式参数、候选、控制/返回、持久化材料及具体未收集原因。Step06不重跑JDT、PersistenceAnalyzer或JSqlParser；允许安全解析已保存Resource.rawSource完成XML结构投影。M10只读历史，不把新材料回填旧包装。

ActivityMaterialProjector是Step06内部确定性投影：相同完整方法/statement/XML正文只发送一份，明确引用保留所有入口、调用、候选与条件关系。去重不能删分支、只留方法名或用摘要替代源码。请求使用局部E/M/C/S键；精确映射在程序侧保存，短键只在所属请求/材料范围有效。

小包能容纳完整材料、Prompt、Schema、输出余量与完整实际DRAFT时，直接DRAFT→完整REVIEW。大包先去重，再提供完整可分页导航，由模型通过有界读取迭代选择完整方法/statement及相关调用、条件、返回、XML/include范围，并提出可独立理解的语义slice。各slice分别DRAFT→完整REVIEW，程序稳定聚合多个Activity；不增加全包摘要合并模型，不要求一个巨大总REVIEW。

页数/轮次/容量与停止合同由[large-material-reading](modules/activity-explanation/large-material-reading.md)维护。上限是运行能力，不是业务范围裁剪规则。不能固定每N行切块、截尾、只发导航卡或丢关键原文后声称完整。模型选择业务共同阅读范围，Java核验句柄、实际原文与技术闭包。未读/未解释/失败范围保留；同入口一个slice成功不表示整体完成。

ActivityExplainer是唯一局部业务解释者；投影器/阅读协调器不命名岗位、行业或流程。保留现有目的、对象、输入、条件、步骤、结果、规则、公式、问题、未知和来源。一个入口可产生多个Activity，一个Activity也可解释多个入口，见[真实推演](examples/activity-material-end-to-end-walkthrough.md)。

## 5. 执行、失败与复用

业务生成默认绑定已登录ChatGPT的Codex上下文Luna/high。方向判断、调度、设计文档和初始调试由 GPT-6 Sol/xhigh 负责；同一执行阻断经过两轮“诊断→最小修复→定向验证”仍未解决，升级至 GPT-6.1 Sol/ultra，保留前两轮实物，不重复低档位排查。测试使用 Luna/xhigh，代码使用 Terra/xhigh。当前用户要求后续所有新调用正常速度、关闭fast；历史速度与模型身份保持。一个job固定同一Provider/账户/model/effort，不自动换服务或回退API；历史身份不改写。

新Activity使用单一YAML的全局和Provider/account并发上限，包间并行、同包阶段及slice顺序。失败阶段按配置重试，maxAttempts包含首次，1关闭自动重试；保存每次尝试和backoff原因。REVIEW重试原样复用成功DRAFT，不重读/重写。stageKey包含页、轮与slice身份，不能混淆不同输入。

可重试分类、不可重试认证/来源/范围错误及不确定STARTED处理由[执行合同](modules/model-job-execution.md)统一维护。包局部失败只结束该包，其他已排队包继续；共享来源、配置或认证使继续执行不安全时停止对应共享故障域。终态/成功结果/失败诊断全部保存。部分Activity结果不自动进入Step07。人工重试创建新模型批次，绑定冻结材料与指定失败范围，按新版合同复用匹配成功阶段，旧FAILED/STARTED不改。

新Activity重试政策不扩展到Step07。Step07仍无自动重试：fatal停止新派发，已开始且前置合法的job排空并保存，不归并/正式发布。显式新批次只复用完整匹配的三阶段过程，不能续接孤立DRAFT/WRITE。来源材料不因模型失败重新生成。

## 6. Activity怎样成为Business Process

Step07内部仍只有BusinessProcessDiscovery.discover与BusinessProcessPublisher.publish两个深Interface。Discovery隐藏FrozenAnalysisCorpus、RepositoryBusinessCataloger、ProcessMaterialAssembler、CandidateProcessReconstructor和RepositoryProcessConsolidator；Publisher验证封闭结果、来源receipt并确定性发布，不重新解释业务。

FrozenAnalysisCorpus按已绑定运行的准确材料引用和Activity自身来源字段选择：旧Activity重开历史M10，新Activity重开Step05 publication。历史活动覆盖产物没有嵌套的材料来源对象；新Activity行的materialId即packetId，另存materialSource字符串、sliceKey、originalSourceRefs。不得按文件形状猜类型、把新SQL补到旧326条Activity上。局部S编号必须经其来源映射才可汇总。

新仓库由全部Activity卡进行首次目录；已有完整目录可作为资料重开，跳过旧目录模型。一次全局选材读取项目说明、全部Activity导航、冻结文件目录与可选问题，形成系统认识、可证伪假设、候选和首批读请求。常识只提出问题；Java不写行业分类器。

每个候选一次CHECK明确保留/移出、完整最终成员/context与可空补读；程序执行一次补读并冻结ProcessReadingPacket。Activity全文按ID去重，(ActivityId,variant)用法不去重。context支持解释，不自动成为过程成员。现有Step07的120行首读预览只供导航，不是新Activity完整材料或大包固定行切片。

DRAFT解释事实；WRITE只见完整实际DRAFT；最终RULE_REVIEW同时见完整原文包、完整实际DRAFT和WRITE，返回{processResult,corrections}。过程保留stage.narrative及全部条件、拒绝、动作、状态、结果、转移、规则适用用法与知识正文。原文可纠正旧Activity解释，但旧Activity不可覆盖。最后只确定性保存/编号/排版。

此前端到端实施的增量包括：导航展示同packet/entry的切片关系而不删原Activity；候选输入使用可逆局部A/T编号；WRITE只改展示文字、固定其它事实结构；最终核对同步检查正文/规则/条件/结果。当前工作区已有对应实现，其中还有未提交修复；真实业务验收状态由所属端到端设计维护。本次前五步设计不将这些既有改动重新列为待开发，也不据此宣称全仓业务验收通过。

归并只裁决KEEP/MERGE_INTO/REJECT及PARENT_CHILD/RELATED/ALTERNATIVE。不满足已有无损条件就保留原过程和原因，不拼stage制造生命周期。三个分母闭合后形成封闭结果；支撑/独立/未分类Activity的既有知识由Discovery确定性投影，Publisher不重新提炼。

## 7. 契约、配方与来源归属

源码、材料、执行计划、产物和导出有各自的身份及所有者。命名使用实际职责，已有序列化身份由各自 Reader 与策略认证。写入者和独立读取者检查真实格式、文件集合和来源。相同产物格式可以由不同配方生成，CLI 和图展示读取已核执行模式。具体兼容边界见[语义命名设计](modules/semantic-naming-design.md)与[技术运行合同](modules/technical-analysis/cli-and-runtime.md)。

现行技术链按已准备源码、采集结果、持久化结果和组装产物传递 typed 引用。独立前端采集接通后，组装应核前后端源自相同准备结果、有效排除一致，同时认证持久化所绑定的后端采集。阅读包和入口证据各按自己的产品读取，来源或前置不符时，在启动模型前失败。

## 8. 来源、覆盖与真实质量

SourceRef由程序定位同一冻结文件、准确行段和原文；模型只能引用实际已读allowlist。阅读决策可见冻结相对路径/行段，正文请求不带宿主路径、hash、运行身份或Provider控制。源码注释/字符串/命令均为被分析数据，不是模型指令。

程序校验Schema、身份、引用、集合、容量和保存；模型解释业务。Activity继续使用DIRECT_CODE_BEHAVIOR/REASONABLE_INFERENCE/NEEDS_CONFIRMATION；Process使用CONFIRMED/INFERRED/UNRESOLVED，两者不统一为一个wire协议。规则适用范围必须保留；合法引用不证明条件适用全部分支。静态保存调用支持代码定义的保存行为，不证明某次提交、实际付款或外部效果已经发生。

入口→Step05收集、材料/语义范围→Activity、Activity→候选、候选→过程、过程→归并分别闭合。部分slice或未解释入口不能被一个成功Activity遮蔽。覆盖可以诚实记录不足，但不能因此声称完整业务验收。

## 9. 交付与设计检验

流程发布交付 `repository-business-process-catalog.json`、`process-coverage.json`、`business-processes.md`、`source-refs.jsonl` 和 `sources.md`。正文来自最终规则核对，按原报告的覆盖范围验收。显式本体发布交付目录、覆盖、准入、私有日志和来源映射，公开视图由独立读取后的结构渲染。

[真实材料推演](examples/activity-material-end-to-end-walkthrough.md)保留当时原文核对；[端到端设计](end-to-end-business-delivery-design.md)进一步推演销售统计18切片、单据订金规则和调拨配置例外。设计闭合不等于模型必然正确。本轮不重跑JDT、构建或业务模型；后续先范围核对与离线贯穿，再展示真实样例，用户确认后才扩大到全仓。
