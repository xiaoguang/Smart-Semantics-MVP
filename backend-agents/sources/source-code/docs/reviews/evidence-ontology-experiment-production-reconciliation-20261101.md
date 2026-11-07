# 实验机制与当前生产代码：迁入和剩余差异矩阵

## 本次结论和范围

本文件先核清producer-v23与指定v6的差异，随后按已批准八步骤进行薄迁入；当前紧凑分支为private plan-v16/config-v28、producer-v24。新增业务模型调用及395派发为0，原答不变。正式发布、独立重开、守恒和七图500实际点击已通过；准确实物、计量及未决能力见[本轮交付](evidence-ontology-current-thin-production-delivery-20261101.md)。旧矩阵和审计继续保留历史，不能直接当当前待修项。

实施前按职责归并为31组机制（16组有限实现、14组部分实现、1组范围验收未完成），定位15项独立差异。本轮新增紧凑语义派生、结构化阅读和准确CLI消费；其余证据/审阅依赖不因为新版本而自动完成。以下原31组用于接点定位，当前处置由下表覆盖；不沿用旧成熟度合计冒充新验收。15项不是15个已确认业务错误或15次模型调用。

盘点入口包含原留存索引214份文件、74个工作目录。补扫得到2,687份Markdown位置和2,966份代码/脚本位置（2,304种不同代码载荷）；其中有历史快照、开发模型分发提示、生成结果、供应商文件和验证工具，**不是2,687份独立设计，更不是阅读任务数**。原件全留，按角色与机制登记，不照搬这些文件到生产，也不声称逐字审阅全部开发对话或全部脚本。91份本体命名生产Java建立文件/方法索引，精读下表实际接点与调用方、代表实验实现、拥有设计及正式回执；没有声称通读全仓。

可复核盘点位于`.workspace/ontology-experiment-production-design-reconciliation-20261101/`，包含逐文件摘要、实验代码、知识去向、实际接点和只改文档的守恒回执。原库存/量源码本次仅定向读取现有冻结文件，不重新分析源码。历史v23的120直接、193守恒、500点击作为既有有限证据引用，**不是本轮新运行结果**。

## 实验代码怎样与生产对应

主要实际生产接点（相对本仓库，具体锚行及摘要见私有`source-evidence-map.json`）：

- [UseRequestAssembler](../../src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseRequestAssembler.java)：`assembleReferenceV2`完整具体定义目录与旧uniqueCurrent分支并存；不能抹平版本。
- [EvidenceHydrator](../../src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyEvidenceHydrator.java)：已存actualArguments、候选/可变参数及源范围；不是重跑JDT。
- [BusinessViewDerivation](../../src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyBusinessViewDerivation.java)：`derive/applyReviewedDecisions/deriveFiniteReviews`，已审状态/来源与精确载荷分开。
- [BusinessViewImport](../../src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyBusinessViewImport.java)及[RelationSemanticCompletion](../../src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyRelationSemanticCompletion.java)：`prepareBusinessReadinessFacts`选面向；`appendBusinessReadinessAssessments`未启写入/反向效果正向证明，构成本次真实差异。
- [RefinementMaterial](../../src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyRefinementMaterial.java)及[RecordCorrectionPolicy](../../src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyRecordCorrectionPolicy.java)：v2目标槽、原答形状和实际PATCH/子字段权限，不能笼统称“合同没接”。
- [CatalogRenderer](../../src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyCatalogRenderer.java)及[ArtifactReader](../../src/main/java/org/sourceanalysis/app/runtime/OntologyArtifactReader.java)：`quantityReadingRecord`/私有阅读dataset与`readSeparatedBusinessView`原catalog直接输出，缺的是明确结构化阅读出口。
- [ConfiguredRuntime](../../src/main/java/org/sourceanalysis/app/adapter/cli/OntologyConfiguredRuntime.java)及[Skill说明](../../skills/source-analysis/references/ontology-analysis.md)：当前版本消费者、零阅读摘要和旧Skill能力说明需分开核，不从命令名猜实现。

| 实验族及实际代表实现 | 实验证明的机制 | 当前生产接点 | 不直接迁入的内容 |
| --- | --- | --- | --- |
| source-first／逐用途系列；原冻结adapter及prepare脚本 | 技术索引只选材，完整必要原文调用前补齐；按真实用途区分业务 | `OntologyMaterialAdapter`、`OntologyEvidenceHydrator`、`OntologyUseMaterialPreparer`、`OntologyUseRequestAssembler` | 客户方法名/固定业务答案、381条全文整体追加、失败的逐位置作答合同 |
| canonical／跨组归一系列；原提案、审阅和投影脚本 | 同异需身份/职责/范围；保完整source facets、条件和冲突 | `OntologyRefinementOverlay`有内核；正式`OntologyReviewedSupplement`仍受限，后继仅准确表示/端点/限定用途采用 | 不因旧Python/JS出现SAME便开放全局合并，不复制几千候选全排列 |
| `ontology-zero-model-catalog-remediation-experiment-20261028/project.mjs` | 完整载荷＋外部状态相容的属性/维度显示折叠；行字段归内容；叶说明隔离 | `OntologyBusinessViewDerivation.derive/applyReviewedDecisions/deriveFiniteReviews`及Importer核源 | 实验夹具里的具体ID和数值不变成规则；不能把最终view-data.json当首次识别输入 |
| `ontology-v6-alignment-thin-experiment-20261027/build-view.mjs` | v6布局、交互和业务说明是输出参考 | 原`business-view-v6.html`及`OntologyCatalogRenderer`，后继v23正式导出 | 手工采购对应/修图仅是有作者的历史参考，不能当通用自动判同成功 |
| `ontology-generic-type-relation-thin-experiment-20261027/contracts.mjs`及prepare/project | 固定比较范围，让真实Luna提出对应和关系说明；保留未通过提案 | `OntologyRefinementMaterial`的目标槽、角色、引用和完整原答消费者，四目标真实修复已有正式实物 | 一次工程校验通过不等于业务正确；尚未采纳的旧正确文字不得作为current |
| `ontology-business-reading-authority-delta-experiment-20261027/core.mjs` | current、候选、只读事实、具名增量必须分开；不能修小缺口时重写整卡 | 现有targetSlots、PATCH锁、SourceMenu及采用保护部分覆盖 | 自由双数组、旧错候选整段回灌、全目标共享无角色证据菜单是失败机制 |
| `ontology-bound-financial-reading-experiment-20261027/core.mjs` | 固定目标/面向槽；只投未决候选；补当前主张的直接helper；原16＋新7条原句留存 | v2固定槽/角色有正式消费者；通用的只读current及主张依赖投影仍有差异，见差异07 | 财务名字/source-3等夹具身份不写入框架；23条原句是数据输入，不是代码答案 |
| run-4 `BusinessRelationExplanation.java`、`BusinessFacetAudit.java`及源卡 | 关系解释、数量/账户公式、条件/规则归属可经有限源码审阅订正 | Importer保存作者/原件/前像，DerivedView使用既有审阅；不把源码审阅冒充Luna | 手工审阅结论不能冒充框架自动发现；模型原答、程序处理和源审阅分开 |
| 四目标真实Luna纠正及v11—v23后继实际Java/CLI | 完整材料交接、准确来源锚、限定端点/读写采用、精确图边替换、量阅读投影 | Importer、SemanticCompletion、Publisher、Reader、Runtime及Atomic门均有有限正式通路 | 不重跑395；不把零模型回放当真实重新识别；新分支不能跳过旧边保真/角色/量机制 |
| 内存/Codec/Reader测量及私有计量脚本 | 所有权、流式核验、同次已核对象、精确字节复用；命中实际路径后比较 | 原Codec/Reader/Context等已有薄改；两层封存交接路径已接 | `/usr/bin/time`包装、JFR/截图工具不迁业务内核；局部收益不外推全链，全局共享和按需加载仍有限 |

脚本、提示和快照的SHA重复只用于文档/代码保全登记，**不用于判同业务本体**。

## 31组机制的基线定位模型（v23；本轮变化见下表）

“已有实现”均为有限范围，不包含全语义自动正确；“部分”表示已有可用部分，不能当成整组要重写。

| 机制 | 实际生产事实／关键消费者 | 状态 | 剩余差异 |
| --- | --- | --- | --- |
| 01 冻结来源、索引和入口材料交接 | 冻结Reader、EntryEvidenceAssembler/Publisher、MaterialAdapter接正式入口 | 已有实现 | 来源/选材自洽不证明全量必需材料全集 |
| 02 调用前补相关完整源码及XML依赖 | Hydrator实参/可变参数/稳定来源去重、Preparer/XmlClosure已有；不运行新分析器 | 部分 | 08；仅对具体主张追必要依赖，不扩全程序数据流 |
| 03 证据噪音和表示减量 | 正文去重、相关XML、目录与程序侧证明已有；Assembler仍发送technicalGaps | 部分 | 11；不按工具/异常/缓存整类删 |
| 04 页面驱动范围、独立计算和请求复用 | TaskPlanner/UseTaskPlanner、ScopeSelection和Runtime已接；395是历史回归而非硬编码 | 已有实现 | 14；范围变化列成员差异，不回2314 |
| 05 具体局部业务与十类识别 | UseRequestAssembler/RequestFactory及L结果正式保存 | 已有实现 | 不保证模型每次正确，不以共用Controller合并业务 |
| 06 多实体、固定比较和具体端点 | 新REFERENCE/BINDING按完整定义目录与逐关系选择核端点；旧uniqueCurrent仅旧协议路径 | 已有实现 | 不能再把旧协议限制当成新路径全面缺失；新业务语义仍审 |
| 07 计算调用、参数、变换、条件和阶段 | C记录、LOCAL/BINDING机械阶段检查已接；数值顺序修复不等于源码支配/完整算法 | 部分 | 08 |
| 08 五量族和有据派生候选 | B区分本次/基准/累计/来源行、实物/金额等，分析指标非源码报表 | 部分 | 04；结构合法不等于操作数业务可比 |
| 09 物理分段引用及记录级隔离 | 引用块/归属检查、正确兄弟和实际typed依赖处理有正式消费者 | 已有实现 | JSON/Schema整体不合法仍不能直接当结构前置 |
| 10 原答、作者、状态和前像 | Importer/CorrectionLoop/ReviewedSupplement分别保PROGRAM、真实模型和源审阅 | 已有实现 | 不清历史冲突，不把WITHHELD升级 |
| 11 Schema、Provider故障和真实请求计量 | 闭合字段、固定槽及已知不兼容形状修正；max_output_tokens不自动归为窗口超限 | 已有实现 | 14；未知Provider故障与业务失败仍分开 |
| 12 两层封存语义交接 | SemanticHandoff/CurrentBusinessView只读已保存语义、决定和必要出处 | 已有实现 | 正常路径不应恢复全395执行历史，完整原件另核 |
| 13 主对象、内容、商品/仓库/人员联系 | 明细收内容但保行身份、字段和原路径；图中资源边保留 | 已有实现 | 附属行是否独立有业务身份按证据判断，不按表名统一删 |
| 14 属性/维度完整状态折叠 | Derivation以完整载荷/状态/来源分组，54组68副本为夹具结果 | 已有实现 | 不同条件/来源未审者仍分别保留 |
| 15 已审归属、已有定义引用和叶说明隔离 | 受限projection操作+前像/作者/出处核验，原正确公式/操作数保持 | 已有实现 | 旧任意MOVE/ISOLATE内核不因此全部开放 |
| 16 跨来源类型与查询用途对应 | v23复用已采用表示；查询用途适用范围可用，全类型等价仍未接受 | 部分 | 02 |
| 17 同一/互补与不同业务关系 | 三对字段读写COMPLEMENTARY已采用；角色相同的限定显示组有消费者 | 部分 | 03；不代表主单/明细同效果已全面整理 |
| 18 关系卡及两种方向 | 含义、字段/多跳、条件、动作、结果、字段引用/业务方向可保存重开 | 已有实现 | 普通描述不能自动变准确关系卡；07/08限制仍在 |
| 19 精确图边替换及角色/计算输入保真 | 目标graph/edge逐条替换，67图保真、七图角色整理已有正式结果 | 已有实现 | 15；不按同端点去掉不同角色 |
| 20 一量一说明阅读投影 | q146/q147/m51/m52从真实原答/已核输出取得覆盖；raw不改 | 已有实现 | 不是全部量自动语义纠错 |
| 21 单位/币种/粒度可比性 | 当前仅缺项/来源继承，automaticComparabilityEnabled为false，无正向分支 | 部分 | 04；未声明币种不能默认，已有单行换算不等于跨行可加 |
| 22 查询、保存写回与反向业务效果 | 查询守卫/拒绝条件有分面；新评估只选field-reference/condition/observation，写入/撤销证明位默认false | 部分 | 01、05、06；不能把未评估说成缺源码或不存在 |
| 23 固定面向增量与证据角色 | targetSlots/sourceRoles、受限PATCH及连接编辑槽已有；非所有BUILD都走完整只读current/候选投影 | 部分 | 07 |
| 24 按问题选材、补读和策略提案 | 同源菜单、稳定目标、有界任务已有；没有从任意错误自动派生合格纠正policy的CLI | 部分 | 09 |
| 25 三次额度、实际PATCH及复杂字段锁 | 稳定身份/历史/未知STARTED/前像合成和policy子字段保护有消费者 | 已有实现 | 不等于自动业务审定，不能改名拿第四次 |
| 26 同一有效业务视图的机器输出 | HTML/Markdown共用私有businessBrowserDataset；普通CATALOG返回原canonical字节，量投影需另读报告 | 部分 | 10；原始catalog保真是正确行为，缺的是明确的阅读出口 |
| 27 问题分类、历史与当前分项状态 | 原审阅/引文/采用保留，v23增加3类分项；没有完整通用的已知有证/未审/未评估/不适用归一 | 部分 | 01、09 |
| 28 五文件发布、独立读取和版本继承 | 当前v23严格安装/重开，继承v22字段/67图，旧版本准确分派 | 已有实现 | 新能力必须同时改发送/保存/读取/展示，不只加版本号 |
| 29 CLI/Skill分阶段语义 | capabilities/阶段/查询已有；零阅读整理仍返回COMPUTATION，Skill的派生导出说明仍主要停v5/v7 | 部分 | 13 |
| 30 实际性能和材料生命周期 | Codec/同次核验/已验证基线/封存语义路径有有限收益，整体共享和按需生命周期未完成 | 部分 | 12；先计量，不能以新小图证明全系统低内存 |
| 31 实验—正式业务逻辑对照与容量 | v23是有限零模型复现；先前fresh识别有真实原答/局部问题，不是全395语义通过 | 验收未完成 | 14、15；不以文件数、图相同或旧原答逐字相同判断 |

## 15项差异的本轮准确处置

第二层正常路径只读取第一层已保存语义、准确已有决定和必要出处标识；不恢复395任务、历次请求或原始源码树。原件完整核验/保留与全部常驻内存是两回事。只读纠正提案也只针对明确选中的已保存任务，不借提案重新组装全部证据。

| 差异 | 本轮接通及验证 | 仍保留的边界 |
| --- | --- | --- |
| 01 分项状态 | 新同级readiness-v1明确保存结果可用、源码未选、尚未评估和查询不适用；原核心report-v7完全保持 | 未评估不能写成已证明，也不能概括成没有源码 |
| 02 类型/查询归属 | 复用三项已有限定对应及其原决定 | 无完整身份/职责/范围决定，不开放新全局SAME |
| 03 主单/行级同效果 | 原主单概括、行级路径、独立条件和七图角色全部保持 | 没有已接受操作同一决定，不按端点自动分组 |
| 04 计量可比性 | 四量投影和已有量/单位事实保持；缺币种、统一单位及范围证明分别记录 | 本批无跨单位/币种正例，不建转换平台或改SUM |
| 05 保存写回 | action-result进入新增就绪候选；逐记录保前像摘要和未评估状态 | 保存语义结果存在不是参数→SQL→写回完整证明 |
| 06 反向效果 | 查询不适用与其他操作未评估分开；原条件不动 | 精确反向调用链、完整算法仍需有界核查及审阅 |
| 07 只读current及权限 | 新阅读出口消费已有有效视图；原PATCH子字段、正确兄弟、额度回归保持 | 旧BUILD未全面改投影；生成关系不能改标为原生R关系 |
| 08 按需调用/SQL证明 | 未触发缺前置的源码重分析；已有材料/见证原位保留 | 不新增CFG/数据流框架，未审与确缺分别留存 |
| 09 诊断提案 | 实际validator诊断→精确字段/影响关系的非执行草案；接准确已保存任务的只读消费者 | 草案不授权PATCH；原BUILD收据、稳定身份、同源菜单和额度另核；无回答不是无问题 |
| 10 结构化阅读 | BUSINESS_READING明确来源/版本，与HTML共用量覆盖；原CATALOG不改 | 不复制全部原答或私有prepared packet到模型输入 |
| 11 模型材料噪音 | 新第二层不带解析树、历次请求及全部原答树 | 第一层technicalGaps等减噪未改；旧请求指纹不变 |
| 12 加载热点 | 明确handoff/当前结果各一次；旧历史树不物化；同条件artifact约84s/2.52GB→5.6s/0.86GB | 76MB旧handoff仍暂存已核字节；不宣称常量内存或全系统上限 |
| 13 CLI/Skill | 零模型派生明确stage、0启动、继承范围和公开输出；普通inspect不恢复大配置 | 仅已核v16/v28分支用摘要v2，旧命令v1不变 |
| 14 覆盖/容量 | 原目录、条件、顺序守恒；正式重开及零模型执行通过 | 395全语义及真实双前置最大请求未新验收，不回放冒充新识别 |
| 15 图点击 | 七图500实际点击，内容/字段/角色/量输入及无JS错误通过 | 不证明密集全景任意像素命中或全局语义正确 |

## 实施前15项接点和继续条件

编号仅用于追踪差异，不是新生产阶段。下表保存实施前问题与最薄接点，已授权并执行的部分以上表及正式交付为准；资料/审阅不满足继续门的分支保留，不通过增造业务答案关闭。

| 差异 | 当前证据／根因 | 最薄修改和验收 | 实际接点 |
| --- | --- | --- | --- |
| 01 分项状态不能把未评估当缺证 | v23 `persistenceProven/reversalProven/completeAlgorithmVerified`初始化false；没有正向证明分支。资料存在、尚未审阅和确实缺文混在“未证”概括中 | 保存sourceAvailability、review/proof状态及具体操作范围；旧boolean按“已证明?”严格解释，不倒填旧版。真实写入正例与查询NOT_APPLICABLE同时通过 | Importer.prepareBusinessReadinessFacts；SemanticCompletion.appendBusinessReadinessAssessments；Publisher/Reader/Renderer |
| 02 业务类型对应与查询用途归属 | 旧原答是`type=出库 AND subType=调拨`，不是两类集合；查询只观察subType。已有表示映射不等于业务类型同一 | 先支持有证的“此用途观察哪一业务类型”限定对应；类型判同另要身份/职责/范围决定和typed入边检查。不以查询全集相同为前提，不立即开放任意SAME | Importer、SemanticCompletion；受保护adoption plan；Overlay仅复用已核内核 |
| 03 同一业务效果的主单/明细层整理 | v6及新图都有l17主单→库存、l255明细→库存，折叠明细后主图形成并行重叠；当前主要整理字段角色 | 用同一操作/效果、真实调用/范围和已审决定形成显示组；保主单概括、行级路径和各自条件，不删除原边，不仅按端点/名字合并 | SemanticCompletion的displayGroups；ReadingProjection/Renderer、原v6模板 |
| 04 计量可比性的限定正例 | 原答/源码区分oper_number、basic_number和all_price；有单行比例换算，但本批统计SUM(oper_number)没有统一单位证明，币种未声明 | 固定比较双方，验证已有单位/币种绑定、商品范围、粒度/期间及已审转换；没有真实正例则只交缺口，不建换算平台，不改原公式 | Importer的quantityCandidates；SemanticCompletion.quantityComparability；Validator/量口径消费者 |
| 05 库存/余额等保存写回的正向评估 | 原答e1/e2、l255及冻结updateCurrentStockFun已有更新/插入依据；新7面向选材排除了action-result | 按语义效果/已审来源选择已有PERSISTED_CHANGE和相应动作关系，核触发、参数、定位键及更新/插入，形成有范围正例；通用于余额/状态写回，不写死客户方法名 | Importer、SemanticCompletion的effectCandidates及相应报告消费者 |
| 06 反审核、删除等状态变化的后续效果 | 冻结batchSetStatus在状态更新后、强审核开启时重算库存；删除也有重算。图有反审核动作，但未明确接完整效果条件 | 区分反审核、删除、作废和事务异常回滚。只按已有操作证据串状态→过滤/重算→写回，保每条守卫，不造“负数直接冲销” | 同05，复用现有动作/规则/结果、source units和记录引用 |
| 07 通用current/候选/面向权限交接 | 固定槽已实现；实验F只投未决片段、已采用内容只读、证据角色限定没有在所有BUILD统一强制 | 在现有TaskSpec/targetSlots内冻结允许变化面向；current只读，候选只取准确未决位置。未知主张依赖先补正文，禁止根据中文猜页或重写已核事实 | RefinementMaterial、SourceMenu、ConfiguredRuntime、BusinessRefiner及现有提示/Schema |
| 08 调用/SQL/条件证明的按需闭合（条件实施） | 显式XML节点可读不等于include闭包、调用实参与statement、完整算法已经证明 | 仅对05/06等具体主张缺的直接证据使用既有Reader/DOM/索引；资料齐但未审列清。确无现成事实时保持未证，不新建全程序CFG/数据流框架 | Hydrator、XmlClosure/XmlWriteBindings、SourceLocationIndex、已有C校验 |
| 09 问题→补读/纠正提案的通用入口 | 真实四目标可执行；任意错误到准确policy/目标槽仍需外部准备。历史问题和当前未决不能混用 | 机械问题由现有诊断生成具名提案，业务分歧需显式审阅；提案经来源/前像/权限和稳定三次门后才运行，不自动反复补问 | CorrectionLoop/Policy、RefinementSourceMenu、ConfiguredRuntime、现有CLI |
| 10 明确的结构化阅读结果出口 | Reader非HTML/MD直接返回原canonical字节；仅Renderer私有投影把四量fieldOverrides应用到阅读记录 | 保原CATALOG不变，复用同一投影提供明确的记录/类别级阅读数据；准确返回来源和规则版本，不能让机器用户自行猜覆盖规则。是否需要新artifact键先审合同，不常驻复制整目录 | Renderer的private dataset逻辑、既有ReadingProjection、ArtifactReader/CLI |
| 11 证据减量的最后一段 | 已有去重/相关原文，但technicalGaps和其它程序登记仍进入模型输入；全项目不是都已压到样本大小 | 先对实际请求分项计量；移纯机械解析诊断/重复出处，保必要调用未证边界和业务原文；逐项字节收益和源/依赖守恒。不按工具/异常/缓存整类删 | UseMaterialPreparer、UseRequestAssembler、ReadingProjector、RequestFactory |
| 12 重复装配/加载的生命周期（条件实施） | 存在全目录/多层deepCopy及整体材料常驻；旧优化各有不同路径收益，v23约2.428GB RSS不是全系统上限 | 同输入/入口先测打开次数、分配和RSS；只命中后改同次重用/所选闭包，独立读取仍fresh，不减来源核验；没有热点数据先不改 | MaterialAdapter/UseMaterials、ExecutionContext、Reader/Publisher及Codec既有接点 |
| 13 CLI/Skill语义和能力描述对齐 | 当前整理tasks为空但摘要stage为COMPUTATION；Skill尚未充分描述v23封存派生/分项采用 | 沿现有operation/profile和真实输出解释“零阅读整理”，queryableKeys与Reader一致；Skill使用真实版本/引用，不教手填证明或重建全史。若需外层字段变更先审合同 | ConfiguredRuntime/命令结果投影；source-analysis Skill及阶段交接owner |
| 14 容量/业务逻辑覆盖（验证先行） | 正式零模型回放、四真实修复和有限点击均不证明395全部语义正确，也不能说明缺前置包对最大输入 | 复用保存请求/原答逐项处置、逻辑一致/有据改进/回退/未解决；缺真实前置明确记未实测，不为验收重跑395，不默认新增模型 | 已有语义清单/coverage/请求计量；实际缺口决定后续有限任务 |
| 15 密集并行边任意点击（验证先行） | 历史有点标签命中邻边；500次选择可命中点通过不等于全景任意标签均不重叠 | 先复现实际密集反例，再决定是否分离文字/命中层；同端点不同角色保持，不改v6布局创新或用名称合并规避 | 原模板与现有JS/浏览器交互测试 |

## 正确的实施顺序与继续门

不是把15项一并开工。近期先从01、02、03、05、06这些真实结果缺口开始；04只有有真实可比正例/声明才推进，真无币种可继续交未知。07/09/10/13随后补通用使用链；11/12和14/15按真实计量/验收排期，08仅补当前主张需要的证据。

先保存v23、四修复、三采用、原答和源审阅的准确摘要，逐操作列允许差异，再写直接反例。每个改动是已有生产类内的有限能力，不新增判同平台、单位平台、谓词求解器、运行框架或客户专用规则。

具体输入、输出、接点、测试和正式CLI验证由[生产设计实施部分](../modules/evidence-ontology/business-view-derivation.md#实施差异与后续生产整改)拥有。本矩阵同时保存实施前推导和当前处置；原v7/v21/v23等回执不被重写。缺证或缺审阅的能力继续按当前处置表保留。
