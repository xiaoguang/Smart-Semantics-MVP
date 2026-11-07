# 本体生产设计清理与代码核对

## 1. 本轮结果和边界

本页保留前次静态核对的阅读深度与结论；后继[三阶段审计](../reviews/evidence-ontology-three-phase-audit-20261025.md)已先全文读代码、再校准文档、再反查。不能用后继83文件全文覆盖改写下文原54全文／27方法／2形状的历史记录；当前待修索引见新矩阵，代码修改仍待批准。

> 后继实施状态：本清单是当时的代码审计基线；F01及F03中的“同一不可变corpus完整证明复用”已由[读取核验薄计划](evidence-ontology-read-verification-thin-implementation.md)有限实现并完成36项直接检查及实际保存／重开守恒。F02和F03其它树复制、全局共享等仍开放；受影响Reader局部收益与未命中的refinement控制组分开，不能把本文所有待改项改标完成。

状态：生产详细设计的冲突订正及生产链静态核对已完成；本文第5节是**后续待实施清单**，本轮没有修改生产代码、测试、实际提示词资源、Schema或配置，也没有运行测试、构建、JVM或业务模型。

本轮先整理当前生产owner，再按订正后的合同核对真实生产者、调用方和消费者。阅读范围为83个本体命名的生产Java文件（53,846行的文件清单）：54个全文、27个相关方法、2个保留旧合同形状；另列20个CLI、公共Agent、模型执行、Step05 Reader和canonical存储的实际依赖。逐文件区分阅读深度，不声称逐行审过所有大型文件或整个仓库。覆盖与只读核对实物保存在[本轮目录](../../.workspace/ontology-design-code-reconciliation-20261025/)；没有读取整批大业务产物来重新判395项语义。

当前生产可复用：第一层逐用途L/R/C/B、第二层有限历史归一和具名补充／纠正、正式保存重开及可读业务图已经存在。待修问题集中在若干明确边界，不需要重新实施本体框架。程序接通、有限历史验证、业务语义已审和正式准入仍分开；当前v3准入继续是`WITHHELD`。

## 2. 唯一设计归属

| 内容 | 当前唯一详细owner | 其它文档的职责 |
|---|---|---|
| 总链路、当前能力与导航 | [模块README](../modules/evidence-ontology/README.md) | 仓库README和DESIGN只摘要并跳转 |
| 两层职责、归一、展示、执行及性能边界 | [两层设计](../modules/evidence-ontology/layered-architecture.md) | 本文只记录清理和后续修改，不定义第二套运行合同 |
| 原材料、用途、补文、压缩、依赖及任务 | [输入合同](../modules/evidence-ontology/source-first-input-contract.md) | 历史实验的旧整入口合同不再拥有当前输入 |
| 四kind响应、typed引用、校验与兼容 | [响应合同](../modules/evidence-ontology/source-first-response-contract.md) | 旧版严格读取；不因文档订正自动升级历史回答 |
| 第一层实际提示及方法 | [提示说明](../modules/evidence-ontology/prompts.md)与其六份实际资源 | 资源是实际出站文本；说明中的摘录须一致，运行时不从Markdown生成 |
| 补读、PATCH、三次账本与采用 | [正式补充合同](../modules/evidence-ontology/reviewed-supplement-contract.md)、[纠错边界](../modules/evidence-ontology/corrections.md) | 实验方案保留当时版本；不能绕过正式采用门 |
| canonical、严格UTF-8、字节身份及Codec | [共享canonical合同§1.1](../references/canonical-persistence-identity-contracts.md#11-当前codec的生产详细处理) | 本体两层§11.6说明本模块消费者和有限实测，不复制通用规范 |
| 验收及成熟度 | [验收标准](../modules/evidence-ontology/acceptance.md) | 交付文件保存当时原件、结果与失败，不与现行规范竞争 |
| 知识归集和历史 | [实验总设计](../modules/evidence-ontology/experiment-design-consolidated.md)、[迁移清单](../modules/evidence-ontology/experiment-document-migration-map.md) | 原95份＋3研究与后继7份分别定位；原始冻结副本不重写 |

本轮沿用395是当前保留数据的准确范围，不是framework常量。395逻辑职责、2314背景节点、390私有候选、273早期正式候选、53补充和1006原答分别属于不同计数；不得相加、互相替代或重新展开阅读。当前模型实际配置与历史fast配置也不能改写。

## 3. 已清理的具体冲突

| 旧表述／冲突 | 当前订正 | 核对依据 |
|---|---|---|
| 仓库README仍称L/R/C/B未实施 | 已接v8和checkpoint；v9—v11第二层及v3存储也已接通；业务验收另计 | `OntologyConfiguredRuntime`、`PersistedOntologyRunExecutor`真实分支 |
| P04／早期P08段落把当时“尚未接正式链”当当前状态 | 保留早期测试范围，明确后继实际接线与有限验证 | `executeUses`、`publishUses`、正式Reader及现存交付 |
| 单请求正文一次，被描述成全局任务图只保留一份正文 | P02／请求内去重已实现；P03每任务recipe仍复制完整sourceSet，跨任务共享尚未实现 | `OntologyUseTaskPlanner`构造recipe的路径、`UseTaskManifest.Task.recipe()` |
| 有局部引文问题就全部不能继续阅读 | 唯一具体CURRENT／准确来源观察可带诊断进入`pendingReadingCandidates`；不进入合格引用目录；缺失或歧义仍阻断 | `OntologyUseRequestAssembler.SnapshotIndex` |
| Mapper无方法体问题仍被整体写成未实现 | 已有有限准确Mapper/XML恢复及直接用例；不代表所有调用→SQL及算法覆盖已证明 | Hydrator的`exactMapperBinding`、持久化补文路径 |
| definitionPairs同页一处写尚未生成、后文又写已生成，并误名RequestFactory | 当前已在固定双方CURRENT之间生成同名字面候选，发给R并保存导航；名称不证明同型；实际工厂是OntologyRequestFactory | `OntologyUseRequestAssembler.definitionPairs`及R装配；不是第二层新SAME采用 |
| 历史阶段只允许1—2个FACET | 实际允许1—2 RELATION、1—3 FACET，总计2—5阶段；保留真实五阶段清单 | `OntologyRefinementHistory.readStages/validateStageSequence` |
| 图能展示就意味着正式准入，或把所有图都说成只画准入 | v2/P10三图按已接受引用消费；v3是有效候选阅读图，准入保持WITHHELD | `OntologyUseCatalogConsumer`、Renderer、v3 admission |
| R、B文档中的提示与实际资源不一致 | 六段文档摘录逐一对齐当前资源，R/B文字订正；实际资源／Schema没有改 | 六份use-first-v1资源及RequestFactory装配 |
| 有SAME内核就等于正式支持新SAME采用 | 内核有有限逻辑；正式reviewed supplement仍只准ADD_RECORD；当前relations重绑有启用前缺口 | Overlay与`OntologyReviewedSupplement.validateDecisions` |
| Codec decoder缓冲写作16KiB字节 | 实际16,384个UTF-16字符槽，字符存储约32KiB；JSONL的16KiB字节缓冲是另一处 | `CanonicalJsonCodec.validateUtf8` |
| 把多轮耗时／内存作为同一旧新对照 | 每个交付独立基线；最新Codec匹配对照34.28→18.79分钟、8.577→8.684GB | [Codec交付](../modules/evidence-ontology/codec-thin-implementation-delivery-20261025.md) |
| 已执行计划仍要求“开始实施”；旧Backlog子字段锁仍写“尚不能” | 计划页首标定完成的有限范围；policy-v2有限对象子字段锁已实现，任意数组编辑仍未开放 | 对应交付、CorrectionPolicy和正式采用消费者 |

清理是合并、改正当前事实和标明历史，不删除原答、失败、冻结提示、旧协议或原始实验设计。保留原有章节锚点；历史文档中的当时失败不会被改成通过。

## 4. 重新核对后的实际生产链

下表路径以`src/main/java/org/sourceanalysis/app/`为根。大型文件核对相关完整方法及调用方／消费者，DTO核对字段与构造约束；旧Wire/Consolidator仅核兼容边界，不宣称重做全部历史算法审计。

| 环节 | 实际输入 → 处理 → 输出／消费者 | 当前判定 |
|---|---|---|
| 配置与正式入口 | CLI／公共Agent → `OntologyConfiguredRuntime`冻结配置与来源 → `OntologyUseExecutionContext`或`OntologyRefinementExecutionContext` | 五公共方法和八步骤保持；默认Activity／Process不是本体实现的替代路径 |
| 证据读取 | `OntologyMaterialAdapter` → `EntryEvidenceReader`核step/module、来源、controls、全部entry/index/coverage → corpus | 已接；F01同次重复重开已有限消除，双份payload驻留及全局成本仍见F02；实际收益只限受影响读取路径 |
| 选材和请求 | Hydrator／Preparer／Projector／Planner → 完整相关源码、连接、用途、recipe → RequestFactory及实际Provider | 同源补文、XML闭包、去重复表示已接；不等于独立证明每个业务必要依赖都选齐 |
| 第一层识别 | Executor的LOCAL → PairDiscovery的R/C/B → 原答、结果、记录校验和checkpoint | 已有原答保存、真实前置、复用、独立C及局部隔离；旧唯一CURRENT仍限制关系装配 |
| 第二层导入 | 正式v2、真实私有原答／历史阶段、来源面向 → `OntologyRefinementInput/Import/History` → EffectiveCatalog | 严格版本、来源和历史组合已接；历史采用不等于开放任意新归一决定 |
| 补读和纠正 | 真实记录前像＋具名问题＋同源sourceMenu → `OntologyBusinessRefiner/RecordCorrectionLoop/Policy` → 原答PATCH／诊断／审定提案 | 稳定身份总三次、跨run恢复、policy-v2对象子锁、作者及前像核验已接；不自动发现或审定全部语义错误 |
| 正式采用和保存 | reviewed supplement（仅ADD）＋现有基线 → `OntologyCatalogPublisher`五文件 → canonical安装 | 原53条采用和1006原答保留；来源行SHA／计数核验已接，角色集合闭合见F06 |
| 重开和图 | `OntologyArtifactReader`新进程fresh核验 → ReadingProjection → Renderer | 来源公开标签、属性／明细、商品仓库边、关系卡已接；只用已结构化且有归属的卡，不从普通文字猜业务 |

已实现的M1所有权、M2逐行核验、M3展示不携raw、同次已验证基线传递和最新Codec，不再重复列成“待从零实施”。冻结字节及准确来源仍是后续所有修改的门。

## 5. 后续需要修改的位置及最薄边界

以下编号只用于本次代码核对，不新增或改排原25项Backlog。工时是待实施工程量估计，不包含新增业务模型调用；重型正式对照串行，不用几个小函数测试替代整链验收。

### F01 同次Step05重复重开：先做的性能薄修正

后继状态：这一具名重复重开已有限完成；下列内容保留原审计／估时依据。当前机制及真实339入口对照见[交付](../modules/evidence-ontology/read-verification-thin-delivery-20261025.md)。它没有改F02的全payload驻留，也不说明零任务refinement大链提速。

- **位置：** `analysis/interpretation/ontology/OntologyMaterialAdapter.reopen`（约50行）；`analysis/material/publish/EntryEvidenceReader.reopenV2`（112—120）、私有`reopen`（138—159）。
- **原因：** Adapter已重开step，Reader私有路径再次重开；带expected-input的v2重载为核controls又重开。底层step核验还会访问module。重复不是增加了业务证据。
- **修改边界：** 在Reader私有实现中传递同次已经真实核过的step／module收据，保留公开历史入口fresh行为；不得接受外部任意构造的收据作为核验。保留owner、sourceBasis、controls、module/step一致、所有entry/index/coverage和晚行检查。
- **验收：** 先以真实store计数复现重复；正确v2减少重开，错误owner/basis/controls及末项漂移仍拒绝，v1独立读行为不变；零Provider；再以原数据比完整产物和wall/RSS。
- **收益与工时：** 直接减少同次I/O和重复解析，重开次数可确定验收；不能承诺RSS降到某值。实现0.5—2小时，直接检查0.5—1小时，正式匹配测量另计。

### F02 Step05核验后的全payload保留：先小测再决定

- **位置：** `artifact/AtomicCanonicalPublicationEngine.readVerifiedPayloads`（720—764）、`AtomicAnalysisStepPublicationEngine.readSemanticPayloads`（326—341）、EntryEvidenceReader。
- **原因：** module和semantic-step当前各保留341文件／155,189,617B的完整字节表示；后面还生成JSON树。文件字节数不是堆占用的精确分摊，也不能简单拿两者相减预测峰值。
- **薄方向：** 若F01后profile仍支持，沿已有Reader做私有“完整核验并消费后，释放已无需驻留的原始publication payload”的有界试验；仍逐项读取并核全体entry，保留完整typed corpus、manifest及coverage身份。当前`prepareFoundation/prepareV8`先准备完整清单后展开选区，Reader也用全部entry推导覆盖；**只读取所选entry不是这项薄改**，须随第6节的按选区装载另审。公开返回类型和旧Reader先保持；若必须改通用返回合同或来源可重开语义，停止薄方案。
- **验收与时间：** 必须仍核全部文件、坏hash、坏晚行及范围，不许只核receipt；首个明确路径的探索估2—4小时，能否薄实现据实物决定，直接验证与整链对照另计。收益先报告实际同时存活字节／RSS，不写保证值。

### F03 逐请求重复核全库与防御树副本：归因后窄改

后继状态：仅`OntologyUseMaterials.requireExactOriginalEntries`对同一不可变corpus对象的成功证明复用已完成；不同对象仍全核，Assembler所选引用门保留。Corpus／Preparer／Planner等其它复制尚未修改，不能把F03整项标为完成。

- **位置：** `OntologyEvidenceCorpus`（46—69、115—147）、`OntologyUseMaterialPreparer`（88—107、1758—1760）、`OntologyUseMaterials`（45—75）、`OntologyUseTaskPlanner.Index`（535—569）、`OntologyUseRequestAssembler`（35—42）。
- **原因：** 当前每任务可再次验证originalEntries和复制已有不可变树；源码已证明路径存在，但本轮未测各自累计时间／存活占比。
- **薄方向：** 先给实际同次执行计数；只对真实已验证、准确来源／scope／store绑定的不可变对象复用核验，任务仍核所选引用。新CLI／进程／独立artifact仍fresh，不新增全局缓存，不削弱公开防御副本。
- **时间／收益：** 窄定位0.5—1小时；首个有据重复核验点实现与直接检查约2—4小时。若无法证明异常和所有权等价，保留原路径；不能把消除扫描直接说成全局内存解决。

### F04 旧唯一CURRENT门：影响后续识别完整性

- **位置：** `OntologyUseRequestAssembler.SnapshotIndex.uniqueCurrent`（约1350—1372）、`currentBusinessName/readableEndpoint`，以及与之配套的Planner固定候选、前置容器、Wire和Validator。
- **原因：** 一个用途认出两个具体CURRENT时，程序仍要求恰好一个；它不是把两者泛化，但会让需要固定端点的R/B不发送。当前有限pending路径只解决唯一具体记录有局部诊断，未解决多主体。
- **薄方向：** 后继先为一条关系调查声明准确“当前端点槽／来源观察槽／候选定义槽”，允许同一用途有多个主体；每条属性、规则、量仍有准确owner。只有实际证据能确定槽时装配，不按名称、数量或中文描述猜端点。旧v8严格读取，新增表示和全部消费者须一起受版本绑定。
- **验收／时间：** 正确多主体、方向相反、两个可选候选、角色自相矛盾和真缺端点反例；保住LOCAL及独立C。4—6小时只适合做一个真实失败的有界原型和合同验证，**不承诺这已覆盖旧四kind全面迁移**。新任务不能因改版本重跑395或重置三次账本。

### F05 SAME／ISOLATE启用前的当前类型重绑缺口

- **位置：** `OntologyRefinementOverlay.rewriteRegisteredReferences`（1447—1530）、`referencesFrom/typedDependentClosure`（约1693—1760）；当前EffectiveCatalog在`OntologyRefinementInput`的`FIELDS`使用`relations`。
- **原因：** 内核按`links`处理关系端点，而当前目录类别是`relations`。若未来直接开放SAME，合并对象后可能留下旧关系端点；ISOLATE依赖也可能漏处理。
- **当前影响：** 正式`OntologyReviewedSupplement.validateDecisions`（349—358）仍只允许ADD_RECORD，本轮没有发现现有53条正式采用因这个潜在缺口被破坏。不能只放宽该门。
- **薄方向／时间：** 按当前typed类别补重绑和真实入边闭包，兼容明确支持的旧形状；用EffectiveCatalog形状做SAME和ISOLATE直接反例。约3—5小时实现与直接检查；**开放新SAME正式采用的合同、作者、来源和完整重绑验收另行审阅**，不自动合并同名或共表对象。

### F06 v3来源映射的角色集合闭合

- **位置：** `OntologyArtifactReader.validateRefinementSourceMaps`（550—583）、`OntologyCatalogPublisher`来源构造（776—851）。
- **原因：** 现有程序核每行格式、value SHA、ref唯一及计数；没有独立按base／overlay／supplement等角色推导“必须有哪些ref”的集合闭合检查。合法多余历史来源也不能一概拒绝。
- **薄方向：** 先在现有合同明确必需ref与允许保留ref，写“同数量却替换成员”和合法额外历史成员两个直接反例，再复用现有集合检查。不能仅令catalog所有ref等于source-map全部ref。
- **时间／影响：** 角色合同明确后实现约1—2小时，直接测试另计。这是来源完备性保护，**不是已经发现现有来源SHA不可靠或业务图错配**。

### F07 计算证明：有限补强，保留未验证边界

- **位置：** `OntologyResultValidator`（1201—1263）当前CallPair／状态覆盖；Hydrator与已有Mapper绑定、XML闭包及计算结果消费者。
- **原因：** 有完整源码／合法引文仍不能独立证明准确物理调用→实参→Mapper statement及全部分支。当前程序保守给`CANDIDATE/UNRESOLVED`、`coverageVerified=NOT_VERIFIED`，这不是应删掉的“多余告警”。
- **薄方向：** 只消费已有准确调用位点和Mapper绑定补一条可证明链；拿本次量代累计、金额代数量、后续覆盖和无分批状态等旧反例核对。不写新分析器；不支持的仍保留候选和完整性边界。
- **时间：** 一条已存索引支持的调用链约2—4小时实现，直接检查及原文审定另计；完整状态算法证明不是这个工时承诺。模型语义误读与程序结构证据不足分别记录。

### F08 关系卡与量口径的自动采用仍有限

- **位置：** `OntologyRefinementHistory`、`OntologyReviewedSupplement`、`OntologyReadingProjection`、`OntologyCatalogRenderer`的明确关系／量绑定。
- **原因：** 现有53条结构化补充可以展示字段、条件、动作和结果；新回答的普通字段说明没有同等结构，不能自动变成准确连接或完整量口径。
- **薄方向：** 选具名记录复用原答和实际已发源码，补准确关系ref及分段见证；仅用明确结构进入关系卡／量绑定。缺证保留边界，不为图好看补人事、审批必经或财务影响。不追加统一复读全部候选。
- **时间：** 一个具名跨业务切片先约2—4小时核对，再决定是否需要窄适配；业务语义审定与程序连接检查分开。未选范围不承诺自动正确。

### F09 展示与安全诊断的薄余项

- 六个历史空焦点及并行／折叠关系标签：改`OntologyReadingProjection`和Renderer的导航／标签，保留原记录、属性、关系及来源。一个空焦点＋一条明细资源边的定向UI用例约1—2小时，不补造业务边。
- 错误通道：已有Backlog中的`CONFIGURATION_INVALID/UNKNOWN`外层笼统化和`max_output_tokens`格式故障族仍开放。当前RequestFactory字节／字符门不证明服务错误已解决；后续从真实保存失败做最小诊断保留，不重跑大型证据准备，不把完整capture当业务回答。故障未定位前不承诺修复工时。
- 文档注释：`RepositoryAnalysisAgent`实际五方法，旧Javadoc仍写初始两方法；模块AGENTS还有预期七方法措辞。仅列为后续说明订正，**本轮不改用户指令、不添加API**；真实公共五方法保持。

## 6. 明确暂缓，不混入薄整改

| 项目 | 为何不现在扩大 | 后续边界 |
|---|---|---|
| P03全局共享正文、任务只存引用、先选范围再装载 | recipe仍完整复制sourceSet，确有架构性冗余；影响manifest身份、指纹、存储和兼容，不能假称删几行即可 | 先4—8小时独立调查；完整迁移粗估12—24小时以上且需另计验证。不是本轮承诺或已批准下一步 |
| Publisher约351MB来源／日志整树物化 | 路径存在，但本轮没有独立峰值归因；Reader已有逐行校验不能重写成“从零流式化” | profile证明热点后才提窄改；不新建存储框架 |
| 删除canonical整树副本P2 | 最新采样没有证明优先级；副本承担不修改调用者数据和身份核验 | 保留，不能搭Codec成功便顺手删 |
| 全面自动SAME、完整算法证明、395全语义 | 当前程序与有限实证均不支持“一次工程改造就证明全部正确” | 原Backlog继续开放；不靠换强模型或机械追加阅读掩盖 |

## 7. 原审计建议及后继实施状态

以下为原审计建议，后继有限执行见本页首条状态；不是要求再次执行F01。原建议只先选F01作一个独立工作单元：直接反例→私有同次收据复用→直接通过→相同正式链匹配对照。新增业务调用预算0，复用现有原答、53补充、1006 raw、395选区和原冻结版本；受保护来源、配置和提示摘要不得通过改旧文件“修漂移”。

比较完整五payload、catalog／coverage／admission、source-map、日志原字节、数组顺序及业务图数据／交互，而不是只比较数量或网页截图。记录prepare、execute、独立HTML各自wall、峰值RSS、GC／分配及实际重开次数。新进程与独立读取必须重新验证；错误owner／basis／controls、末项漂移和坏晚行仍拒绝。

F01数据出来后，再决定F02还是F03；不同时把所有候选优化铺开。若优先处理漏识别，则另选F04的单失败原型，先审新合同再实现；不与内存整改混为一次“薄修正”。本文不自动启动任何后续实现。

## 8. 本轮交付与验证口径

交付：合入Codec的生产详细设计、当前文档定位与冲突处置、逐文件／消费者阅读覆盖、F01—F09后续清单及Backlog现状。原25项仍为17项有限关闭、8项开放，不因文档整理扩大关闭。

本轮仅做静态验证：生产／测试／资源文件与开始时SHA对照；六段提示说明与实际资源对齐；当前文档链接、章节及格式检查；原历史文档不在声明处置范围的保持原字节。既有30项Codec检查是前批交付，不声称本轮重新运行；本轮没有新的业务语义或性能测量。

静态回执范围：`src/main`和`src/test`的1,054个文件没有新增、修改或缺失；六段提示说明与六资源一致；102份模块顶层文档全部有迁移定位；原盘点119份文档中21份订正、98份未变，另新增本清单；新增链接及Markdown围栏检查通过。8份当前详细owner另核本地目标，无缺失文件。原始业务文件不属于本轮写入范围，未对几GB历史原件重新计算一遍摘要来冒称新业务验收。

完整静态回执由[本轮实物目录](../../.workspace/ontology-design-code-reconciliation-20261025/)的`verification.json`与`coverage.json`保存。不能从“文档一致”推导“代码缺口已修复”，也不能从“读取了代码”推导“395项业务正确”。
