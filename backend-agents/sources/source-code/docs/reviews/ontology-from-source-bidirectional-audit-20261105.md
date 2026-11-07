# ontology-from-source 双向审计

## 一、已修正文档

| 文档 | 已校准的事实 |
|---|---|
| [AGENTS.md](../../AGENTS.md)和[审计提示词](ontology-from-source-bidirectional-audit-prompt.md) | 确定的文档事实可直接修正。需要用户裁定的设计分歧弹窗确认。代码问题先写详细设计，沿正式链路推导，再列计划，由用户在 Plan 模式触发执行。 |
| [项目说明](../../README.md)、[总体设计](../DESIGN.md)、[公共与继承合同](../references/inherited-public-and-module-contracts.md)、[源码准备](../modules/source-preparation/README.md) | 分开默认技术阅读包、已可显式生产的入口证据v2，以及仍待实施的独立前端采集。历史Packet的来源限制继续适用于原合同。 |
| [Step05](../analysis-steps/05-business-flows.md)、[技术总览](../modules/technical-analysis/README.md)、[入口证据](../modules/technical-analysis/entry-evidence.md)、[技术CLI](../modules/technical-analysis/cli-and-runtime.md)、[Skill技术参考](../../skills/source-analysis/references/technical-analysis.md) | 当前生产者、三操作的显式产品、实际版本、查询键、默认产品与独立四操作目标分别记录。入口证据v2的发布及Adapter交接有现有直接夹具，完整配置交接另见A01与A10。 |
| [本体分层](../modules/evidence-ontology/layered-architecture.md)、[首轮响应合同](../modules/evidence-ontology/source-first-response-contract.md) | 分开入口证据产品和本体投影。LOCAL与BUSINESS_BINDING已共用阶段检查，数值序号比较已有正反例。阶段顺序仍不足以证明源码控制路径或算法完整性。 |
| [阶段交接](../modules/source-analysis-stage-orchestration.md) | v17显式计划的v3摘要、受限材料菜单和具名补文已有入口。普通inspect及模型提案的自动派发另有边界。发布任务查询与无出版物状态查询使用不同读取路径。 |
| [第二层详细设计](../modules/evidence-ontology/scoped-relation-refinement.md)、[v31交付](evidence-ontology-live-second-layer-production-delivery-20261104.md) | 当前Loop逐scope执行。实际修正已经补入正确引文，累计HTML还将旧错引与新引文同时列为采用来源。准确替代回执仍待实现。 |

本次用正式入口、消费者、测试源码和保存实物校准现状。已批准的设计目标、历史产物和验收门保持原身份。未发现需要先由用户裁定才能修正的文档事实。

## 二、代码不匹配矩阵

P1表示可能阻断正确的正式交接，或使不适用的依据进入当前结果。P2表示局部正确性、失败处置或可查询性偏差。P3表示交接发现能力缺口。除A03有正式实物复核，其余为可达路径上的静态反例，尚未执行。表内为MISMATCH；部分能力和未核范围另列于第四节。

| 编号 | 合同与实际位置 | 触发、影响及最小修复方向 |
|---|---|---|
| **A01 · P1** 技术持久化版本交接 | [入口证据合同](../modules/technical-analysis/entry-evidence.md)要求准确上游。[技术运行 1152–1169](../../src/main/java/org/sourceanalysis/app/adapter/cli/TechnicalAnalysisConfiguredRuntime.java)发布并按原合同打开Step04 module v2、index-v1。[本体运行 7406–7412、7448–7469、8168–8196](../../src/main/java/org/sourceanalysis/app/adapter/cli/OntologyConfiguredRuntime.java)接收成对的导航与持久化引用，却只调[持久化Reader 194–198、263–268](../../src/main/java/org/sourceanalysis/app/analysis/persistence/publish/PersistenceMaterialReader.java)的module v3／index-v2读法。 | 把当前正式组装实际用过的R1/R2引用交给本体补充读取，`start`在Provider前拒绝。两引用均空可以走无补充路径，已有入口证据Adapter正例依然成立。按认证receipt分派严格读法，继续核确切R0、发现和导航上游。 |
| **A02 · P1** 补文授权变成scope内通用依据 | [第二层§15.5、15.7](../modules/evidence-ontology/scoped-relation-refinement.md)要求按问题及操作限制。[补文Loop 852–873](../../src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyRecordCorrectionLoop.java)校验申请者后把单元加入共享材料，[Material 429–484](../../src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyRefinementMaterial.java)按全局单元及物理行校验。重开在[Loop 800–821](../../src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyRecordCorrectionLoop.java)只核单位属于冻结菜单。 | A合法请求仅给保存问题的补文，B的撤销陈述和CHECK也能引用该单元。正文可共享，允许引用的范围必须随问题、目标和操作保留，提案、CHECK、采用和重开用同一限制。真实有限验证未触发补文，尚无实际串用证据。 |
| **A03 · P1** 已纠正依据仍以当前来源展示 | [第二层§15.8](../modules/evidence-ontology/scoped-relation-refinement.md)要求准确替代回执。[采用 169–175、317–325](../../src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyReviewedComposition.java)复制旧层并追加，[展示 27–34、172–190](../../src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyReviewedCompositionPresentation.java)把两条都列为采用。[最终正式HTML](../../.workspace/live-second-layer-production-20261104/v36-citation-correction/formal/public/business-ontology-live-second-layer-final-20261104.html)内嵌数据可复核。 | r25的业务说明已收窄且保持正确。旧更新方法45–54行的错引与新1–103行同时可点，两个候选均为ADOPTED，无具名替代回执。新决定准确绑定旧atom、任务、位置和摘要，只替换相应公开依据。旧原答及接受记录留在历史。 |
| **A04 · P2** 未完成scope丢失逐题处置 | [第二层§15.8、15.15](../modules/evidence-ontology/scoped-relation-refinement.md)要求公开可定位处置。[本体运行 2100–2105、2135–2142](../../src/main/java/org/sourceanalysis/app/adapter/cli/OntologyConfiguredRuntime.java)的摘要有scope结果，正式输入主要交接sessions和任务。[采用 176–223、535–573、991–1002](../../src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyReviewedComposition.java)从已完成READ/CHECK对生成逐题处置和覆盖。 | A成功，B缺依赖、额度不足或未完成独立核对时，发布能保留A，B的固定题目和原因未随正式目录交接。以冻结问题和可核的运行处置补齐分母，执行状态与业务结论分开。 |
| **A05 · P2** 已隔离的路径型陈述阻断正确兄弟发布 | [第二层§15.8、15.15](../modules/evidence-ontology/scoped-relation-refinement.md)要求局部隔离。[采用 285–316、347–395](../../src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyReviewedComposition.java)把整份陈述放入公开候选。[Publisher 1753–1763、2611–2618](../../src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyCatalogPublisher.java)在安装前全树检查私有路径。 | 一条正确陈述与一条被拒绝但包含本机路径的陈述同批时，公开候选仍触发整批拒绝。最后一道公开安全门本身正确。局部公开投影只为坏叶输出安全原因与可查地址，完整原答留私有。 |
| **A06 · P2** 部分首轮公式缺少元数和隔离依赖检查 | [首轮响应§10](../modules/evidence-ontology/source-first-response-contract.md)约束元数及依赖。[wire 767–775、1135–1143、1248–1296](../../src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseWireContract.java)的共享公式允许普通操作数数组。[Validator 364–401、835–856、915–955、1197、1229、1624–1644](../../src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyResultValidator.java)的专门公式规则只覆盖部分B量和阶段；LOCAL指标未登记对其操作数记录的有效依赖。 | 其余字段均合法的LOCAL指标或计算Transform可提交一元DIVIDE。指标也可引用同回答里已被隔离的量，地址存在却缺可用依据。沿各真实公式字段调用现有机械检查，登记已有typed依赖，只隔离坏记录及实际依赖。 |
| **A07 · P2** 入口组装容量失败不可查询 | [入口证据§8](../modules/technical-analysis/entry-evidence.md#8-容量异常与保存)要求具名失败报告。[Assembler 62–68](../../src/main/java/org/sourceanalysis/app/analysis/material/EntryEvidenceAssembler.java)及[Publisher 192–198、551–575](../../src/main/java/org/sourceanalysis/app/analysis/material/publish/EntryEvidencePublisher.java)拒绝容量超限。[技术运行 300–306、2908–2928、2977–2981](../../src/main/java/org/sourceanalysis/app/adapter/cli/TechnicalAnalysisConfiguredRuntime.java)折为配置错误，FAILED观察路径只认有输出的采集。 | 合法R2配过小的入口、总字节或数量额度，组装安全停止，操作者拿不到可查询的具名原因。沿现有运行失败通路保存限额、实测和run引用，禁止成功publication。 |
| **A08 · P2** CLI摘要阶段和可读键失真 | [阶段交接设计](../modules/source-analysis-stage-orchestration.md)要求真实阶段和可查询引用。[摘要 34–52、65–78](../../src/main/java/org/sourceanalysis/app/adapter/cli/SourceAnalysisCliCommandResult.java)把scoped CATALOG统一标作COMPUTATION，统一宣告SOURCE_MAP。[v31 Reader 2227–2231](../../src/main/java/org/sourceanalysis/app/runtime/OntologyArtifactReader.java)不公开该键。 | R、B及混合执行可能被Skill当作计算。普通inspect对部分派生目录宣告不可读键。按保存kind及已核publication合同投影阶段和公开键。历史摘要仍按原解释。 |
| **A09 · P2** v19–v21同计划无法查询紧凑摘要 | [阶段交接设计](../modules/source-analysis-stage-orchestration.md)要求保存阶段能观察。[本体运行 2342–2347、2497–2505](../../src/main/java/org/sourceanalysis/app/adapter/cli/OntologyConfiguredRuntime.java)的start/execute支持紧凑摘要；[同类 3389–3434](../../src/main/java/org/sourceanalysis/app/adapter/cli/OntologyConfiguredRuntime.java)的精确计划inspect只特判v17、v22/v23，后续只认v16。 | 有效v19–v21计划可以启动并返回摘要，用同计划查询却退出2。核原冻结计划后复用已有摘要构造器，保留计划漂移拒绝。 |
| **A11 · P2** 确认请求在首轮装配时丢失页面与参数 | [本体输入§2.1](../modules/evidence-ontology/source-first-input-contract.md)要求保持请求身份及实际参数。[入口Publisher 276–280、306–317](../../src/main/java/org/sourceanalysis/app/analysis/material/publish/EntryEvidencePublisher.java)对确认行和候选行均保存嵌套`request`。[首轮准备 220–232、336–365、470–489](../../src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseMaterialPreparer.java)仅对候选行解包。 | Reader已接纳的MATCHED_UNIQUE行交给正式首轮准备后，页面、HTTP方法与参数取不到，退化成数组位置身份，无法按真实requestId接页面上下文。按已准入wire解析两种行，保留历史平铺形状与候选状态，核实正向成员。现有客户动态地址样本是否命中确认形状仍未核。 |
| **A10 · P3** 能力发现和跨阶段输入只交了一部分 | [阶段交接设计](../modules/source-analysis-stage-orchestration.md)要求可交给下一步的准确引用。[能力目录 28–33](../../src/main/java/org/sourceanalysis/app/adapter/cli/SourceAnalysisCliCapabilities.java)漏报已有`ONTOLOGY_REFINEMENT_SOURCE_MENU --task-ref`，见[解析 11654–11659](../../src/main/java/org/sourceanalysis/app/adapter/cli/OntologyConfiguredRuntime.java)。[技术摘要 89–135](../../src/main/java/org/sourceanalysis/app/adapter/cli/SourceAnalysisCliCommandResult.java)只交运行ID与键；[本体入口 7424–7469](../../src/main/java/org/sourceanalysis/app/adapter/cli/OntologyConfiguredRuntime.java)还要typed publication、独立来源／控制项及manifest摘要。 | Skill能按已知命令取得菜单，也能消费已有正确配置。单凭技术命令摘要无法直接准备完整本体配置。能力广告须与解析器一致；缺少的版本化交接由程序生成，或明确标注必须使用的现有外部准备输入。 |

## 三、测试缺口

以下用例以现有测试入口为首选，模拟Provider覆盖实际发送与保存。每项都检查正确兄弟和历史读取，避免只证明拒绝有效。

| 对应项 | 可复用的现有测试 | 要补的正反例和观察点 |
|---|---|---|
| A01、A07、A10、A11 | [TechnicalAnalysisSourceAdmissionTest](../../src/test/java/org/sourceanalysis/app/adapter/cli/TechnicalAnalysisSourceAdmissionTest.java)的v2发布、fresh Reader、Adapter和三键查询；[SourceAnalysisCliCapabilitiesTest](../../src/test/java/org/sourceanalysis/app/adapter/cli/SourceAnalysisCliCapabilitiesTest.java)的能力目录检查 | 用同一夹具实发技术结果交给本体`start`，实际前置配对可冻结，异源、错导航和错误版本拒绝；同一夹具的确认行经过prepareSourceAligned后保留requestId、页面、HTTP方法、实参和context，历史平铺及候选行各按原合同读取；各容量失败可按run查询且无成功产物；Skill能从公开交接得到下一步所需引用，菜单广告形状能实际解析。 |
| A02、A04、A05 | [OntologyScopedLiveLoopTest](../../src/test/java/org/sourceanalysis/app/analysis/knowledge/OntologyScopedLiveLoopTest.java)、[OntologyScopedLiveV2AdoptionTest](../../src/test/java/org/sourceanalysis/app/analysis/knowledge/OntologyScopedLiveV2AdoptionTest.java)、[v31五文件测试](../../src/test/java/org/sourceanalysis/app/artifact/OntologyScopedRelationArtifactContractTest.java) | 用正式可接受菜单夹具验证同一单元对获准问题可引用，跨问题、跨操作引用及越权CHECK局部拒绝，重开重验。另加成功A与未完成B、干净项与私有路径坏叶，核覆盖、可读原因及原答隔离。 |
| A03 | [第二层原生采用测试](../../src/test/java/org/sourceanalysis/app/analysis/knowledge/OntologyScopedLiveV2AdoptionTest.java)及现有正式v31两代结果 | 两代发布及新进程重开后，当前引用只有后继；旧任务及源件仍可追溯。错前像、越权替代、重复替代及无关字段均不得改动。HTML当前和历史分别点查。 |
| A06 | [P06记录校验](../../src/test/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseRecordValidationP06Test.java)、[P07量与公式](../../src/test/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyUseRecordValidationP07Test.java) | LOCAL指标和COMPUTATION Transform的一元DIVIDE拒绝、二元通过；存在但已隔离的量不能成为有效指标依据。无依赖的正确计算和原答仍保存。阶段2／10用例继续通过。 |
| A08、A09 | [现有摘要测试](../../src/test/java/org/sourceanalysis/app/adapter/cli/SourceAnalysisCliCommandResultTest.java)、[scoped计划测试](../../src/test/java/org/sourceanalysis/app/adapter/cli/OntologyScopedRelationPlanRuntimeTest.java) | R、B、混合及派生目录分别用真实CLI路径检查；逐一实际读取宣告的键。v19–v21相同计划通过start、execute、独立inspect；修改计划内容拒绝，旧v1/v2/v3历史解释保持。 |

## 四、环境边界

- **代码基线**为 `codex/source-analysis-import` 的 `71e7b8d8182fd3128591264dbd60f16cd4c87069` 加用户已有工作树。先核状态，保留已存在的生产改动。审计只改文档。
- **三段交接已追到实际消费者。** 技术段核冻结Reader、排除、Maven输出绑定、合并采集、持久化、Step05两种产品；第一层核材料适配、配置补充读取、任务依赖、记录校验、正式保存；第二层核v23/v36/v31的READ／CHECK／CORRECT、补文、预算、采用、五文件、独立Reader和视图。另查公共五方法、默认Activity／Process的材料分派、历史Step08及CLI／Skill交接。公共五方法的Java头注释仍称两个公开操作，属于只读代码注释偏差，后续可与A08一起校准。
- **PARTIAL。** 现有直接夹具支持入口证据生产和Adapter读取；A01尚缺带真实上游的配置纵切。第二层已有正式有限闭环，不覆盖真实补文、多scope失败投影和全部业务形态。独立scope并发及并发兄弟run的额外预约约束仍是能力边界。首轮精确复用存在于执行器，标准配置CLI没有跨批原答复用的公开选项；`--first-round-model-batch`用于真实前置读取。
- **实物抽样。** 独立读取并解析保存的正式HTML内嵌数据。文件5,715,552字节，SHA-256为 `e81b1837ef6faa48e8487d5e774aeb062e96f6734309aaa9ac00bc502780a133`，与历史回执一致。r25旧atom前缀`bc4d6f7d`与新`a7a34632`均在累计结果中标为ADOPTED。既有85项直接测试及10次实际启动来自[历史正式交付](evidence-ontology-live-second-layer-production-delivery-20261104.md)，不是本轮实跑。
- **REVIEW_NEEDED。** 本次核验按上述链路定向覆盖，未逐条复核全部395项、所有历史producer和Reader组合、客户源码的全部静态调用准确性或图鼠标交互。未启动构建、JVM、测试、客户分析或业务模型。只读代码、直接测试源码、有限历史回执、正式HTML和文档差异可作为本报告证据。耗时、RSS和全范围语义通过均未重测。

## 五、建议修复顺序

下表保留审计时的修复顺序与待验证判断。后续整改依据[详细设计与端到端推导](../plans/evidence-ontology-bidirectional-audit-remediation-design-20261105.md)及[实施与验证计划](../plans/evidence-ontology-bidirectional-audit-remediation-20261105.md)执行，实际结果见[交付回执](evidence-ontology-bidirectional-audit-remediation-delivery-20261105.md)。

以下是待审的最小设计和验证路径。每步先固定正式输入、可接受变化和历史分派，再沿实际生产消费者推导并列出验证。具体新版本、改动范围和命令应写入各自实施计划，交用户在 Plan 模式触发。

| 顺序 | 详细设计与端到端推导 | 继续门槛 |
|---|---|---|
| 1. 修技术交接 A01、A11及必要的A10引用交付 | 从已保存的R0、导航和R2 receipt取准确版本及上游。由现有本体配置路径选择严格Reader，向同一技术补充投影交接。首轮准备按该产品的实际包装投影确认及候选请求，保留成员及原值。CLI通过已核技术输出交接后继所需引用，manifest仍由程序按原输入生成并核摘要。默认Packet及历史v3读取保持。 | 正式技术发布→带真实引用的本体start→冻结重开成立。异源、错上游和未支持版本仍在Provider前拒绝。 |
| 2. 封住第二层补文和历史替代 A02、A03 | 冻结菜单选择留下单元到问题、目标及操作的授权映射。原文共用，提案、独立核对、采用及fresh Reader按同一映射核引文。另以旧atom、前像、确切原答和独立核对构造定向替代回执，当前视图仅排除已明确替代的旧依据。两类回执版本单列，旧原答和历史publication照旧读取。 | 合法补文可采用，越权引用只隔离其真实依赖；真实r25旧依据可独立追溯，当前出口仅显示有效后继。存储和HTML由同一已核状态生成。 |
| 3. 补局部守恒 A04、A05、A06 | 冻结问题集合提供覆盖分母，现有终态提供具名原因；坏叶公开投影收窄为安全定位，私有原答保全。首轮复用已有公式谓词和typed依赖传播，正确独立记录照常交给Publisher。 | 混合失败能正式发布并独立重开，缺答仍标缺答，未核记录不提升准入，未知引用和私有内容最终拒绝。 |
| 4. 补可观察性 A07–A10 | 在现有运行记录保存有界失败摘要，由inspect按准确保存合同读取。能力发现、阶段标签和公开artifact键从真实路由与已核产物导出。Skill沿返回引用继续，历史状态保留原意义。 | 真实失败可查且无成功产物；实际可读键均能打开；同计划查询、错误计划及独立读取反例齐备。 |

实施阶段先用直接反例锁定缺口，再做最小修改和定向测试。正式验证复用已存证据、原答及准确上游，用小夹具验证可达链路，用现有真实正式结果复核来源与业务守恒。确认错误、缺证和仅未验收分别报告。新增模型、395项重读和全仓测试需要独立范围与授权。
