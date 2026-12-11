# 证据到本体：生产详细设计入口

## 核心分工：模型判断业务，程序准确交接

本体识别遵守[主设计核心边界](../../DESIGN.md#0-核心职责与不可越过的边界)：程序组织准确源码证据供首轮识别，再组织首轮原答、有效决定和必要出处供第二轮精读。细化证据粒度是允许的，穷举语义正确性不是框架职责。

当前规则清理及代码设计由[阅读驱动的结果处理设计](reading-driven-output-design.md)拥有；逐项记录见[移除台账](../../reviews/semantic-output-removal-ledger.md)，验收见[执行计划](../../plans/reading-driven-output-cleanup-implementation.md)和[生产交付](../../reviews/reading-driven-output-production-delivery.md)。原语义移除批次工程及指定历史守恒已通过。后继[11/17固定构建实跑](../../plans/source-to-final-pinned-real-e2e-20261117.md)有75份新首答、639记录及47组完整双阅读，run仍FAILED，22条缺答；不能说新模型完全未测或全范围已通过。

当前三项材料整改统一由[普通两轮阅读材料合同](ordinary-reading-material-contracts.md)、[逐文件台账](../../reviews/ordinary-reading-contract-remediation-ledger.md)及[实施计划](../../plans/ordinary-reading-material-contracts-implementation.md)拥有，九文件已实施、44项直接检查及正式模拟保存/新JVM通过；新从源码真实运行进行中：撤额外相邻抄写义务，紧凑出站，保原编号对应。原程序定位、盲CHECK及历史采用各按原合同保留，不新增业务语义校验。

允许的效果改进包括调整证据粒度、提示词、单次阅读范围和已授权的阅读次数。它们是有界的阅读策略实验，不是增加业务输出约束或专用纠正机制的理由；模型仍读错时如实保留结果，不继续膨胀工程。

1. 模型读错可以就是本次识别错误，不自动推导为缺证、提示缺陷或程序缺功能。不要求每次识别百分之百正确。
2. 通用检查关注本体、关系及其约束、指标、维度和规则是否被识别，以及它们声明的作用对象与准确引用。允许多条联系和不同角色，不要求预定业务答案、特定数量或全局唯一父对象。未识别、未关联和未知分别报告。
3. 不为某个公式、数量族/阶段、实体必须出现、归属或关系输出形状新增特殊校验和纠正分支；不能把模型合理的另一种表达强压成预设答案。字段可解析、引用存在和来源认证不代表程序有权裁定业务含义。
4. 原答、分歧、未知与已核结果分开保存。程序只按准确引用和明确决定投影结果，不自行创造业务公式、量种或关系；不能因两答一致或位置正确强制接受语义。
5. 已有通用核对/纠正保持其授权边界；模型仍读错时如实报告，不为清零错答持续扩权限、扩依赖和模型调用。
6. 已验证的实验先完成必要生产交接，再查看真实识别效果。工程通过不等于业务正确，识别错误也不是无限扩大工程的理由。

下面保留已有实现、历史交付和未完成状态。与本分工冲突的业务专用规则是待审计差距，不能据旧合同继续扩建；此次只更新设计要求，不删除原件、不回滚代码、不恢复执行。

**已有结论复核的新有限设计：** [程序先定位依据、模型只判断业务](program-located-existing-claim-review.md)已有六组真实实验支持；四类有限迁入已接通，隔离正式发布／新JVM重开通过，真实旧件核验通过。配套[代码差距](../../reviews/program-located-existing-claim-code-gap.md)和[最薄实施验收计划](../../plans/program-located-existing-claim-review-implementation.md)限定四个现有类，不改采集／首轮、不重跑395项；本次实施验证不新增模型调用，不以两答一致自动采用。原父计划暂停及未完成状态保持。

**第二层必要材料准备的生产规范已纳入：** [定义交付、程序回取与业务未知](definition-delivery-and-business-unknowns-design.md)拥有当前目标规则：第二层从首版本体和有效决定出发，程序先补齐已获准的准确直接定义，再由模型判断业务；真缺口只选程序登记的菜单，业务未知不自动变补读/采用前置。真实空/非空菜单、错误/正确关系和原值恢复的有限方法验证已通过；**新协议及准备快路已完成生产迁入，四次真实Luna取得限定错例检测/正确例支持并正式发布和独立重开通过**，不覆盖现有有限定位协议的已实施状态，也不关闭旧业务纠正或父计划。

历史链路曾按技术入口形成候选、解释计算/绑定，并完成有限具名纠正和既有回答采用。当前新普通路线只做真实阅读/盲核对和忠实保存，不自动进入这些历史修法。正式零启动引文迁移已发布并通过独立重开和点击验收。语义命名按实际职责，具体旧标识及回执供兼容和历史核验。[语义命名设计](../semantic-naming-design.md) · [实时审阅实测](../../reviews/evidence-ontology-live-second-layer-production-delivery-20261104.md) · [零启动迁移实测](../../reviews/evidence-ontology-zero-start-history-migration-delivery-20261106.md)

**以下为11/09后继407职责的历史边界，不能替代11/17新普通运行：真实部分发布，数据验收未通过。** 原暂停运行已受保护收口，其284次启动等历史仍见[暂停交接](../../reviews/frozen-source-real-e2e-pause-handoff-20261108.md)。后继同源范围由程序生成407职责，首层275次真实启动取得271份结构化回答，132职责因前置／容量等阻断；联合已正式发布。二层163次真实启动取得95份READ及16份CHECK，0次CORRECT，79项CHECK未启动。全批438次启动、443预占、800段余357。正式部分目录FAILED／WITHHELD，真实业务候选HTML已从新JVM导出，不能作为旧已审成果的合格替代。当前只写[共同根因后的详细设计](native-issue-guided-repair.md)和[实施验证清单](../../plans/native-issue-guided-repair-implementation.md)，不改代码、不新增调用；设计并入[原plan](../../plans/frozen-source-real-e2e-unblocking.md#native-issue-guided-repair-checklist)，不关闭H4／H5。

**模型证据与程序内存分离已有有限实现与实测，语义门仍独立。** [逐项重新核查](../../reviews/model-evidence-memory-reverification-20261108.md)查出的全局物化、重复正文及认证耦合已有[分离设计与正式回执](model-evidence-and-memory-separation.md)；共享材料、模型表示、有界历史读取及后继4GiB发布恢复分别按其实际测量报告。可逆投影、存储守恒和局部性能通过，不能证明Luna理解新表示无退化；本次共同根因设计不重做这些优化，也不自动恢复识别。

[当前纠正详细设计](business-view-derivation.md#current-record-correction)明确原稳定锚、历史与当前完整编辑/公开前像的区别。原v25单条已通过，3/3账本不重置；其他来源形状和自动语义审定仍有限。当前实际CLI使用正式Java17构建产物，没有tmp/workspace生产class覆盖。原父计划的构建、减噪、摘要已有限处置；缺已有决定的效果/显示组和其他DEFER不由本轮自动关闭。

当前量说明与关系角色整理已有[有限正式交付](../../reviews/evidence-ontology-quantity-role-refinement-delivery-20261101.md)：四量/指标、七图14条重复角色边整理，四修复/三采用及原件保持；107直接、247守恒、468点击通过。旧历史CONTRACT_INVALID/WITHHELD、全局SAME和未知单位边界不升级。

后续三项已[有限生产接入](../../reviews/evidence-ontology-identity-unit-effect-delivery-20261101.md)：报告v7分开保存跨来源范围、计量边界与操作效果，producer23/recipe13/rule4/evidence3正式发布并独立重开。120直接、193守恒、七图500点击通过；v22完整目录/展示/67图逐项保持，四修复/三采用与原答不丢，新增模型及395派发0。完整父类型等价缺审阅、统一单位/币种不足、库存持久化/撤销与完整算法未证继续开放；无真实正例不启自动可比。拥有[详细设计](business-view-derivation.md#剩余三项跨来源判同计量可比性与业务生效条件待实施薄设计)及[验证计划](../../plans/evidence-ontology-semantic-correspondence-resolution-validation.md#剩余三项薄整改验证计划待实施)区分实现与语义边界。

[量与指标说明、关系角色薄整理](business-view-derivation.md#量与指标说明关系角色整理待实施薄设计)已经producer-v22有限正式接入并被后继继承。库存写入/反审核的原答和源码存在；旧v23核心报告排除了action-result，v24同级readiness已列入但仍未正向评估，不能再统称缺源码。完整类型对应、统一单位/币种与完整算法继续开放。所有实验原件、失败、结论和效果由[迁移保全索引](experiment-document-migration-map.md#未迁实验的结论效果与原件保全)保留。

本设计只描述显式本体分支。默认Activity／Process路径、八步骤和既有公共Agent合同保持；本体阅读不借用默认路径增加隐含模型轮次。

当前普通生产分为两大层：**第一层按真实用途读取准确证据，形成局部本体候选；第二层读取首版实际记录及必要依据，独立精读并保存意见、未知和分歧，不自动纠正或采用。** 第一层的L/R/C/B不是第二层；“两层”也不等于两次模型调用。

## 历史实验与生产交接（不作为继续扩建任务）

[20261028差异矩阵](../../reviews/evidence-ontology-experiment-production-diff-20261028.md)是当时实施前快照，不能作为当前待修清单。**生产已有链路不重做，内部内核不冒称正式采用，实验有限成功不冒称生产已通过。** scoped/refinement/protected的producer v4/v5/v6及private v13/plan-v5/producer-v7历史分支保持严格读取；当前具名分支已至producer-v25，版本内的原限制和样本验收分别保留。剩余工作以本页开头当前矩阵与拥有设计为准。

[业务视图推导详细设计](business-view-derivation.md)保留旧机制、原答和既有采用的来源事实。当前新生成改按[阅读驱动结果设计](reading-driven-output-design.md)组织模型记录与第二轮意见，不让程序计算业务公式、判关系同异或以语义全对作为发布条件。旧目录和决定仍可只读重建，不据此继续扩建。

最新零模型实验给出可复算夹具：54相容组折叠68属性副本，673→605；两维度候选组因原状态不同仍为146；四行字段分层、两说明隔离；27主对象／191关系／19内容、23原句／36见证保持。**这些数不是框架常数，推导依赖完整状态和既有审阅决定，不能只输入精简H显示JSON。** 24项直接、13项交互是私有实验范围；生产迁移的直接检查和正式回放由[八单元迁移计划](../../plans/evidence-ontology-business-view-production-migration.md)单独记录，不能沿用实验通过数。

当时迁移涉及显示别名、具名说明屏蔽、定义引用、内容/父引用及一致投影；这些是历史范围及采用事实，不是当前新增语义处理目标。原缺答菜单、SAME/ISOLATE限制及当时授权保留为历史记录，不据此恢复执行或扩建。当前仅按阅读驱动清理设计另行审阅。

<a id="当前实现和验证边界"></a>
## 各版本有限验证和当前边界

以下按原版本保留有限结果；其中“仍未采用/待接”只解释相应批次，不覆盖后继已经接通的事实。当前剩余项由本页顶部当前矩阵拥有。

**前版v15有限对应已贯通：** [v15交付](../../reviews/evidence-ontology-semantic-correspondence-resolution-delivery-20261101.md)从原已签v11和原答得到1个准确主单表示对应，三条调拨查询边汇到同一当前主单；属性观察分组、请求参数与排序/分页分类单列。四修复、全部原答/来源、5/7历史保持；3项跨旧父类型和4项旧关系同一性仍未采用。48直接检查、正式发布/独立重开及20指定交互核验通过，新增模型0。全图密集命中和完整语义/性能仍开放；后继细节由11.14及其设计拥有。

**当前独立核源与保守对照已贯通：** [设计第十一节](semantic-correspondence-resolution-design.md#十一来源范围与操作的分项资格来源与保守对照已实施)、[验证计划](../../plans/evidence-ontology-semantic-correspondence-resolution-validation.md#待实施分项资格与真实测试缺口)及[v17交付](../../reviews/evidence-ontology-independent-source-qualification-delivery-20261101.md)。大映射流式核摘要并只保留选择材料，封存包装准确跟踪；三条库存old/current来源均通过，父范围和关系同一/互补继续未决。58项直接检查、正式发布、新进程重开和26项实际点击通过；四修复与全部effectiveCatalog对v16保持，原答/来源保留。模型0、395派发0。限定范围及不同条件互补自动采用、全域语义与性能不冒称通过。

**当前来源分派与范围观察已有限贯通：** [详细设计](semantic-correspondence-resolution-design.md#十二保存查询范围引文与背景候选的薄整改仅设计)、[薄验证计划](../../plans/evidence-ontology-semantic-correspondence-resolution-validation.md#待实施范围引文与十候选后续)及[v19交付和HTML](../../reviews/evidence-ontology-scope-citation-source-recovery-delivery-20261101.md)。十个背景候选已有字段依据全部接通，原模型错引/未入桥分别保持；范围观察不强行判同。68直接检查、正式发布/独立重开、42指定点击通过；完整effectiveCatalog、四修复及原答/来源保持。模型0、395派发0；既存已审答案不冒充Luna新回答。

**限定图保真已有限交付：** [第十四节](semantic-correspondence-resolution-design.md#十四已采用目标边的局部替换与其他图边保真有限实施)、[拥有计划](../../plans/evidence-ontology-semantic-correspondence-resolution-validation.md#已采用目标边的局部替换与七图保真有限验收完成)及[交付/HTML](../../reviews/evidence-ontology-scoped-graph-edge-preservation-delivery-20261101.md)。新v21/rule2只处理本图已采用目标，保住两仓角色和计算输入；七图338交互断言、93定向检查、正式发布/独立重开通过。67图非目标边对正确v19不变，四修复、三对采用和全部原答/来源保持；模型/395任务0。旧v20保留为缺陷样本，不用其84/51旧计数替代新验收。全局语义/算法/量说明与性能仍开放。

**前版受保护采用已有限贯通：** [详细设计第十节](semantic-correspondence-resolution-design.md)、[H计划](../../plans/evidence-ontology-semantic-correspondence-resolution-validation.md)及[v16回执](../../reviews/evidence-ontology-protected-correspondence-adoption-delivery-20261101.md)。准确原件/源码及原已有提案支持财务1组限定动作显示归组，195原关系保留、显示194；3父用途共用1题但仍未决，3库存旧关系尚无新已审决定。53直接检查、正式发布及独立重开通过；18项UI中17通过、密集图命中旧问题1项保留。模型0、395派发0，不代表所有业务语义通过。

**当前薄整改已有限贯通：** [正式回执](../../reviews/evidence-ontology-current-view-binding-delivery-20261031.md)记录五文件实现、零业务调用、正式v13发布及新进程重开。五个端点对应分项采用；四关系的字段/方向、全景边和四个准确查询范围可实际点击。三项库存父归属及四项旧关系同一性仍保留，原候选和WITHHELD不升级。旧v6内容、原答和出处保持；新artifact38.495秒/2.385GB，性能义务继续开放。

**2026-10-31独立交接已正式贯通：** [正式回执](../../reviews/evidence-ontology-separated-handoff-delivery-20261031.md)记录v11签发、v12派生、独立重开和实际HTML。正常派生10.709秒／峰值RSS1.551十进制GB；含全档案核验的HTML导出34.395秒／2.470GB，后者超过2GiB目标。指定v6按实际公开投影合同的38项对照通过，23原句及36见证私有原件保持；四条修复保留，当前9个依赖作为独立观察，不按名称合并。没有重跑395项；唯一授权对应审阅后账本保持333/495。全部业务语义统一和正式准入未因此升级。

最新[第二轮三阶段复审](../../reviews/evidence-ontology-three-phase-reaudit-20261025.md)重新全文读取83个本体生产文件、核对本目录103份文档，再按修订设计反查；[首轮13项审计](../../reviews/evidence-ontology-three-phase-audit-20261025.md)保留原范围。当前矩阵增加发布末端失败隔离、审定ADD新形状引用及模型可见块边界三项；多主体给出待审端点机制，不再只列延期。该次审计只修文档。后续生产整改已获批准，当前13个工作单元完成有限工程门；新业务运行和未解决项见[实施计划](../../plans/evidence-ontology-production-remediation-implementation.md)及[实际进度](../../../progress/ontology-production-remediation-20261025.md)，不把静态发现当新业务验收。

用户追加的全仓CLI／命名核对及[阶段交接设计](../source-analysis-stage-orchestration.md)同样按代码模型→文档校准→反向审计执行。该次审计的“仅有局部／catalog／refinement边界”已被后续实施部分替代：本轮已接四种阅读的独立范围调用、准确前置、已保存任务查询、失败／运行中安全状态、JSON能力发现及有限Skill补读接线，并有定向检查。命名按职责整理，旧wire和路由保持；这些工程检查不等于全部业务语义正确或自动补读审定完成。

| 内容 | 当前生产事实 | 尚未证明或尚未实现 |
|---|---|---|
| 证据准备 | 冻结Reader、Step05 v1/v2读取、用途重组、定向补文、正文投影及来源校验已有真实消费者 | 所有必要业务依赖均被选齐尚无全面证明；跨任务正文仍有重复副本 |
| 第一层识别 | 本轮私有v12串联四种阅读及阶段范围；REFERENCE/BUSINESS_BINDING新合同支持逐关系多主体端点，旧合同严格读取，前置／原答／诊断保存 | 完整调用→SQL、完整算法与全部业务语义仍有限；新R仍可出现具体端点错配，不能仅凭类型名称认为成功 |
| 第二层整理 | 历史导入、旧派生/采用和真实READ/CHECK记录保留 | 当前只迁入普通记录/第二轮意见及准确来源；不再把有限关系/类型纠正和整记录有效资格作为新生成必须补齐的能力。旧native-issue设计是历史路线，不是继续实施入口 |
| 第二层直接定义准备（本次生产设计） | 已验证按准确版本查交付、真缺口双答选择及程序原值回取；完整方法及副本/来源守恒有实物 | 新合同、程序准备快路与正式回执已通过30项直接检查及正式发布/独立重开；真实语义门单列，不新增模型层或全量历史恢复 |
| 业务图 | 同一正式目录可展示对象、属性、明细、商品／仓库及关系详情；历史成果和本批候选均有正式导出 | 新候选图混入首轮隔离关系，尚非有效业务图；两个成员索引及显式诊断出口待接。普通字段描述不能自动变成已核关系卡，旧图导出不等于重新识别 |
| 来源与保存 | 真实CLI发布、新进程重开、原答／来源／业务守恒均有有限实物 | v3逐行来源检查不等于全部角色ref集合闭合，也不证明业务语义正确 |
| 内存与耗时 | Codec缓冲、manifest中转所有权、JSONL逐行核验、展示不携raw、同次基线复用，以及v2 Step05重复重开和不可变材料局部证明复用已接生产 | 首层与一次迁移仍有大载荷；正常二层现已移除旧链。artifact RSS仍超目标，不能用execute指标代替 |

Codec批次的匹配对照仍为34.28→18.79分钟、8.577→8.684GB，单独归[Codec交付](codec-thin-implementation-delivery-20261025.md)。后继[读取核验薄整改](read-verification-thin-delivery-20261025.md)已通过36项直接检查及全内容守恒；真实339入口读取进程45.570→23.761秒、RSS3.232→2.188GB，证实局部读取收益。另有零任务refinement控制组15.62→20.39分钟、9.500→8.951GB，但这条路径未调用改动的首层Adapter／Assembler，不能归因于本批优化。两组范围、当前高内存和耗时未解决的结论分开，不用局部收益替代整链。

本轮程序从29个已登记页面入口及2个明确后台入口得到**395项逻辑任务**，成员与历史职责逐项相符，不把395写为框架常数。历史390候选、53条补充及1006份原答保持作来源与语义参照；2314节点是背景技术任务图。本批93 LOCAL→302 CATALOG已结束：fresh typed Reader核得320份回答、73项依赖阻断、2项Provider失败。用户选择沿现有两阶段执行、优先核核心99且不重复调用；后续只作具名补读，不将它们回填为首轮新答案。程序接线、任务处置、记录可审、业务语义审定及正式准入分别判断；当前正式准入仍为`WITHHELD`，不宣称395项语义全部通过。原25项Backlog仍按17项有限关闭／8项开放的准确声明范围管理。

建议阅读顺序：本文 → [两层职责与算法](layered-architecture.md) → [输入合同](source-first-input-contract.md) → [响应合同](source-first-response-contract.md) → [补读纠正合同](reviewed-supplement-contract.md) → [验收](acceptance.md)。[提示设计](prompts.md)说明实际资源职责；冻结资源才决定某次已发送请求的字节。[本轮正式复测交付](production-remediation-delivery-20261027.md)单列实际395处置、327次调用、有限语义、首次空图与自归属窄修回放边界，不以历史v6替代新图。

[v6汇报图](/Users/yexiaoguang/Documents/ErpMock/linguan-prototype-v2/backend-agents/sources/source-code/.workspace/ontology-business-relation-explanation-experiment-20261021/share-20261021/业务本体全景-汇报版-v6.html)是可订正的内容与交互参考，不是模型答案或语义真值。[上一批正式链路HTML](/Users/yexiaoguang/Documents/ErpMock/linguan-prototype-v2/backend-agents/sources/source-code/.workspace/ontology-read-verification-thin-20261025/formal/after/business-ontology.html)保持原来源。[本轮正式候选图](/Users/yexiaoguang/Documents/ErpMock/linguan-prototype-v2/backend-agents/sources/source-code/.workspace/ontology-production-remediation-20261025/formal-real-model/operational-01/delivery-self-owner-fixed-20261027/business-ontology-formal-candidates-details.html)已由新进程正式Reader导出：两份采购补充BUILD共19记录，4对象视图／3关系，公式和关系字段可读；保留两PO用途视图、未正式准入及图中并行边命中余项。它不是全部395项的统一业务图，也不替代旧v6或全范围语义验收。

## 历史两层分离整改（原工程状态保留，不恢复实施）

[业务推导设计第十一节](business-view-derivation.md#十一两层分离独立语义交接与按需证据实施合同与验收边界)和[当时薄计划](../../plans/evidence-ontology-current-business-view-thin-plan.md)记录旧独立交接：正常二层不恢复全部首轮历史，原答/来源/旧采用保留。该性能与材料分离方向仍保留；其中语义派生、纠正和有效资格要求不再是当前路线。原九处接点及小夹具的实际状态按其交付保存，当前设计/实施入口是本文开头的阅读驱动清理，不再有另一份“唯一当前”计划。

[本轮G0回执](../../reviews/evidence-ontology-separated-handoff-g0-20261031.md)确认保存response紧凑约8.04MB（不含全部后继语义/审定/来源索引），原件及四修复保持；旧11操作的87个不同地址在当前集合无直接绑定。相同源码/任务不足以跨来源迁移审定；现按各自命名空间独立保全继续工程，库存三项旧父归属不采用。store专项22项直接检查、来源/归档/原账本及方向映射检查、正式CLI小夹具已通过；真实v11/v12尚未签发，正常路径耗时/内存/旧链恢复次数未测。

本轮验收基线是[业务本体全景-v6目录与归属核对版](/Users/yexiaoguang/Documents/ErpMock/linguan-prototype-v2/backend-agents/sources/source-code/.workspace/ontology-zero-model-catalog-remediation-experiment-20261028/业务本体全景-v6目录与归属核对版.html)的完整业务内容与交互。已有正确内容必须保留，差异需源码支持的等价/改进证明；它不是推导输入。历史汇报版及不同run仍保各自来源，不能互相冒充。仅完成用户另批的1次Luna对应审阅，共享333/495；正式迁移/正常派生继续拒绝Provider，不重跑395项。

## 历史实物与后续修改

[审计后六步整改设计](../../plans/evidence-ontology-audit-remediation-design.md)协调16项当前差异，区分薄修、明确合同迁移及能力限制；该设计后来已获授权并进入[生产实施计划](../../plans/evidence-ontology-production-remediation-implementation.md)。多主体新合同已有有限接线和真实运行，正式新SAME及完整算法证明仍未完成；不得混写为都未开始或都已通过。

实验设计、请求、原答、失败、旧提示／Schema和已发布产物全部保留。[知识归集](experiment-design-consolidated.md)与[逐文档清单](experiment-document-migration-map.md)负责历史来源，不拥有第二份活跃字段合同；历史文中的“最新”“未迁生产”和调用上限只能按其当时批次解释。

[设计清理与代码核对基线](../../plans/evidence-ontology-code-design-reconciliation.md)记录实际冲突、代码读写链和修改位置；其中F01及F03局部的后继完成范围以读取核验交付为准，其它清单不视作已实施，也不授权重跑395或新增业务调用。历次有限验收分别见[两层迁移](two-layer-formal-delivery-20261023.md)、[补读接入](reviewed-supplement-formal-delivery-20261023.md)、[纠正闭环](record-correction-loop-delivery-20261024.md)、[保护与基线复用](production-thin-remediation-delivery-20261024.md)、[M1—M3](memory-thin-implementation-delivery-20261024.md)及[过期包装清理](obsolete-code-cleanup-delivery-20261025.md)。


## 1. 文档分工与依据

| 唯一设计拥有者 | 负责什么 | 不负责什么 |
|---|---|---|
| 本文 | 两层接力、实际接点、版本导航、范围和当前能力 | 不重复维护全部历史批次状态或字段定义 |
| [两层详细设计](layered-architecture.md) | 第一层与第二层职责、统一／业务重建／纠正、投影及执行性能 | 不把内部职责层数当模型调用次数 |
| [输入合同](source-first-input-contract.md) | 用途、选材、补齐、原文块、请求、来源与容量计量 | 不承诺全系统依赖闭包或全局正文单实例 |
| [响应合同](source-first-response-contract.md) | 四kind、引用、记录隔离、保存重开和十类关联 | 不把合法引用当业务语义成立 |
| [提示设计](prompts.md) | 已有提示资源的识别方法、有限任务和装配要求 | 不以文档例句替代真实资源字节 |
| [第二层定义交付与未知分离](definition-delivery-and-business-unknowns-design.md) | 必要直接定义的同版本程序回取、实际出站索引/真实缺口菜单、模型业务未知及只读回执；第13节为生产接线规范 | 限定生产门已通过；不替模型判断语义充分性，不自动纠正/采用，不外推全系统稳定识别 |
| [补读纠正合同](reviewed-supplement-contract.md) | 实际错误、同源补读、具名PATCH、锁、三次总额度和有限采用 | 不开放任意合并、无限补问或自动语义批准 |
| [第二层定向纠正薄设计](targeted-correction-design.md) | 暂停后纠正流程重审、必要检查、可撤前置及真实原答推演；待方法验证 | 不以文档修订恢复运行，不宣称新采用语义已实现 |
| [验收合同](acceptance.md) | 结构、来源、语义、运行、容量和性能的独立判定 | 不让历史fixture通过覆盖新回答 |
| [纠错与退役](corrections.md) | 已否定设计、禁止回归、有限overlay内核 | 不把内核支持的全部决定当正式入口均已启用 |
| [采购贯穿例](walkthrough.md) | 真实原文与识别目标的例子 | 不写进通用框架作为业务答案 |
| [知识归集／来源清单](experiment-design-consolidated.md)／[迁移清单](experiment-document-migration-map.md) | 实验知识、历史实物、当前生产落点 | 不重新规定活跃Schema、提示或执行轮次 |

完成计划和交付报告保留各自原范围。原T00—T12、R0—R8及整入口response-v3/v4/v5不再是当前执行顺序；旧版本严格读取，并不恢复其已退役的目标要求。


### 1.1 实验支持什么

| 机制 | 已有证据 | 结论边界 |
| --- | --- | --- |
| 按真实页面／请求用途分别阅读 | 同一后端入口的14份 LOCAL 保住三个具体采购 CURRENT | 支持这一任务起点；不是14份完整本体均合格 |
| 保留首轮具体定义，后续不重建实体 | 后续联合仍使用请购、订单、入库三个定义 | 保留；不把角色变成替代实体 |
| SOURCE 与候选 CURRENT 固定比较 | 两条目标来源正确对应；不再比较请购和订单是否同型 | 保留；语义 YES 仍要核原文 |
| 当前细节按任务固定归属 | 依赖专读两项共12条当前细节可独立核对 | 支持消除自由 owner 抄错通道；不证明每条语义正确 |
| 独立阅读计算实现 | 实答读出三份目标数量 SQL、换算与主要状态算法 | 保留 C；业务量、指标及完整状态仍未通过 |
| 表示压缩与原答回放 | Vue 展示裁剪、登记移出、正文去重；实际请求／Schema／原答可精确重放 | 保留已测范围；不外推全仓容量或源依赖完备 |

2026-10-18依赖专读实验新增5次 Luna/low，复用3份真实 LOCAL、新 LOCAL 0次。可见完整输入0.298474—0.405269 MB，回答最大0.036363 MB，墙钟142.878秒。五份均 JSON／Schema 合法，整份显式合同通过0份，正式准入全部 WITHHELD。采购40项跨原答含义覆盖18受支持、22部分，另有错误断言；财务统计30项未在该轮验证。**用户认可的是设计方向可以沉淀，不是把这些失败结果追认为正式本体。**

### 1.2 已接入工程、仍待实际语义验证的修正

1. 从同一冻结源补页面字段登记、取值、序列化依赖；源码保真与必要依赖齐全分别验收。
2. 程序附加已确定的 XML 列／参数及精确 Mapper 证明；模型核业务用途和字段流，不重复抄机器已经核对的证明。
3. 查询、调用、实参、变换、分支分别隔离；一个坏分支不能删掉正确 SQL 调用，完整算法另验全部必要路径。
4. 页面量、新增／修改校验量、保存后汇总量、分析建议分开；分析定义不要求页面使用相同公式。
5. 明确定义实物数量、货币金额、记录计数；不再用未解释的 AMOUNT／COUNT 强迫猜测。

## 2. 不变量

- 只读已冻结材料及同一冻结源码；不重跑 JDT、前端分析、SQL分析、客户构建或数据库。不新增通用解析器、执行器、别名／数据流框架。
- 技术索引用于找材料、连位置、保留候选和校验；模型主要读完整相关原文。工具结构不替代业务语义。
- 每次请求内相同正文只发一次，每个页面、请求分支、选择用途和条件单独保留；当前跨任务recipe仍有正文副本，不能把请求内去重说成全局共享。一个接口不等于一个业务主体。
- 具体定义由 LOCAL 拥有；后续引用冻结定义，不自由改名、合并、重建或换端点。共表、同接口、同源码不证明同一种业务。
- CURRENT／SOURCE 是位置角色；“来源对象”不能代替具体类型。业务类型确认不要求知道运行时选了哪张单或有日志。
- 保存引用方向、业务推进方向、计算影响方向分别记录，不从一条边推另一条边。
- 每项模型请求独立、范围预定。第一层冻结任务不隐式补问或重试；第二层仅在显式获授权的recordCorrectionPolicy内做有界PATCH，按稳定记录总三次物理启动及父预算计数。未登记目标不自动扩样、追加审阅或另建总编流程。
- 引用存在、连续原文、Schema、覆盖率、图无环都不等于业务正确。程序不编中文语义判定器或行业词典。
- 原答、失败、冲突和未审范围保留；只有明确准入的闭合记录进入正式业务图。

## 3. 正式流程与每一步输入输出

仍是“局部识别→联合识别”两个业务层次；**内部不再限定每入口／包对各一次调用**。没有新增公共分析步骤。

| 步骤／目的 | 完整输入 | 程序做什么 | 模型做什么 | 输出及下一消费者 |
| --- | --- | --- | --- | --- |
| 用途材料准备 | Step05入口证据、页面／请求目录、Java／Mapper／SQL索引、冻结源、排除配置 | 建用途清单、筛关联候选、补完整依赖、去重复、冻结计划 | 零调用 | 任务清单、源码包、缺口→局部识别／引用核对／计算解释 |
| 局部业务识别（LOCAL） | 一个真实用途及完整前后端相关原文、类型／参数字面值、连接原状态 | 组织原文与短引用，按实际选择恢复准确地址；不规定必须识别出某种实体 | 解释实体、局部关系及来源观察；保留错误、分歧和未知 | 原答、局部候选、来源及处理状态→引用核对／业务绑定 |
| 引用与交接核对（REFERENCE） | 当前与候选用途各自完整真实LOCAL、各自独有源码、共享源码一次、固定SOURCE比较项、机器写绑定 | 固定双方和CURRENT所有权，附真实XML／Mapper证明 | 核类型、回填、传参、路径；解释可选引用与交接 | 来源匹配、字段引用、交接、当前对象细节及缺口→业务绑定／目录 |
| 计算逻辑解释（COMPUTATION） | 同一技术组完整Java／SQL／常量、动态依赖、查询／方法候选，**不带业务答案** | 为查询／调用／变换／路径分配位置，验引文及结构 | 解释过滤、聚合、实参、默认覆盖、返回及条件路径 | 可引用计算记录、有效范围及缺口→一个或多个业务场景 |
| 业务场景绑定（BUSINESS_BINDING） | 本场景完整局部、引用核对及相关计算原答与诊断；完整相关源码 | 交付准确对象定义、计算原答和出处；不规定必须产生哪种量、公式或计算阶段 | 根据材料解释业务量、计算、状态影响及条件，允许未知或错误 | 原答、模型提出的量／指标／规则及状态→第二轮精读与汇总 |
| 候选目录与展示 | 全部任务原结果、有效记录、修订、语义准入和来源 | 稳定ID、精确去重、显式同型／修订、依赖隔离、同结构图文 | 零调用 | 可读本体目录、候选／冲突／缺口、来源、三图 |

L 可保留有支持的其他九类，但不要求每类都有内容。R/C/B有各自输出，不重复填写十套相同台账。C只生成技术计算解释，不是独立业务本体；最终十类由L/R/B贡献，在同一目录中连接。

### 3.1 任务粒度、候选和调度

- 用途来自保存的页面操作、事件／请求分支和来源选择。关联成员必须可定位，不按“采购”名称拆任务。无前端的后端入口保留为 BACKEND_OPERATION，不能漏掉定时等未支持来源，后者明确 Gap。
- 同一页面两个来源选择分别登记；L理解真实用途，R逐来源位置核对。业务允许多个具体主体，目标是逐关系/属性/规则/量明确归属，不能按名称替选。现有第一层旧装配仍会阻断要求唯一CURRENT而无法确定端点的R/B；保留全部原答及独立结果，这项全面多槽改造仍开放。第二层逐记录owner/固定关系及历史导入的有限接通，不等于旧四kind已全部改好。
- 保留原技术重合规则筛跨入口候选；同入口已保存来源选择也产生用途关联候选。两者合并去重，各自保存原因；都不能直接确认业务关系。详细规则见输入合同。
- R以一个来源位置及其1—N个技术候选为范围，每候选固定一个比较／交接槽位。不能自由追加来源候选外的第二段业务。
- C按完整源码集合、必要依赖、技术上下文和合同指纹去重。只有这些相同才共享；同方法名不能共享不同过滤和依赖。候选过宽先报告容量，不能临场切碎方法或删条件。
- L成功的结构记录可进入后续核对，不自动语义接受。某L主实体无效只阻断其依赖R/B；C可独立完成。B以referenceTask＋kindVariant＋candidateKey固定一个场景（来源选择用comparisonKey，一般联系用pairKey），可解释独立有效计算；依赖未成立关系的正式指标继续隔离。
- 跨入口包对复用相同的用途、R/C/B职责，不再另套“一次联合十类”合同。包对无具体来源选择时，只登记被技术线索指向的关系调查；不得伪造SOURCE或确认顺序，输入应明确调查性质，候选仍固定。
- 两轮层次不等于两个请求。实际调用数为冻结任务图中 L、R、C、B 的去重节点数，另报复用、阻断、实际 started 和底层可见重连。339入口／944技术候选对不是新调用数。

### 3.2 前置有效性与终态

JSON／Schema失败使该响应不可作为结构前置，但原答保存。JSON合法后按记录验证，允许完整原答带诊断进入后续作为待核对象，只有 VALID_FOR_REVIEW 记录能进入可审引用地址目录。它包含结构合法、必需缺口已说明的未决观察，不代表SUPPORTED或语义接受；引用合法的错误内容仍不得语义准入。

记录的 UNKNOWN／INVALID 不连带隔离无依赖兄弟。所有任务均保留终态与分母；共享来源／认证／配置故障停止受影响派发，任务局部失败不停止其他独立任务。无重扫、无不确定STARTED重放、无自动换Provider。沿用现有运行终态，不建立另一套恢复系统。

## 4. 工程接点与接口

以下列出当前已接入的主要消费者；它们存在不代表全部业务语义通过。未完成能力以本页成熟度、所属合同和本轮代码核对清单为准，完成计划只保留当时执行依据。字段级有限Java接口由输入合同§8.5／§8.8和响应合同§10.9拥有。在现有包内部修改，不新建公共Agent、并行本体运行时或第九步。

| 现有文件／接点 | 当前职责与内部接点 |
| --- | --- |
| interpretation/ontology/OntologyMaterialAdapter、EvidenceHydrator、ReadingProjector | 准入及投影；prepareUses(corpus)→OntologyUseMaterials，输出材料集合及补齐／删留／缺口回执；具体PreparedUse由RequestFactory按manifest生成 |
| OntologyUseTaskPlanner／UseTaskManifest | 当前生产直接调用plan(corpus,materials,profile)，保存用途、技术包对、来源候选、L/R/C/B配方、依赖和调用分母；旧OntologyTaskPlanner.plan保留历史合同，planUses承担跨包测试／fixture访问，内部Planner保持package-private，本轮清理保留 |
| OntologyRequestFactory／WireContract／SchemaFactory | 新prepareUse(manifest,taskRef,corpus,materials,prerequisites,profile,executionIdentity)→PreparedOntologyUseRequest；旧prepare保持；按kind从同一封闭合同生成实际请求、Schema和解析，不拼v5字段 |
| OntologyResultValidator／ReferenceIndex | 新validate(PreparedOntologyUseRequest,raw)→OntologyUseValidationReport，含逐记录结果、依赖和完整性；executor再生成outcome，不生成业务判断；有限接口见响应合同§10.10 |
| OntologySingleEntryExecutor／PersistedOntologyRunExecutor | 前者是四种已准备本体任务共用执行器；runtime局部识别分支调用它并发布checkpoint。旧entry任务reader保留，类名候选改OntologyTaskExecutor尚未实施 |
| knowledge/OntologyPairDiscovery | 当前按依赖调度全部非LOCAL阅读，计算任务单飞，传真实前置；不全是两个入口的阅读。候选职责名OntologyDiscoveryCoordinator尚未实施，不调用旧Process选择/DRAFT/WRITE |
| BusinessProcessDiscovery／BusinessProcessPublisher | 沿用已有本体typed重载和两个内部Interface；调整本体请求/结果内部DTO，旧Process不变 |
| OntologyCatalogConsolidator／Codec／Publisher | 从十类记录和显式对应生成有效视图；候选与准入分开；不从自然语言相似度合并 |
| runtime/OntologyRuntimeCodec／ArtifactReader／adapter.cli.OntologyConfiguredRuntime | 新合同严格派发、重开、意图与来源校验、实际CLI/artifact输出；不只测试内部函数 |

上表 interpretation 包根为 org.sourceanalysis.app.analysis.interpretation.ontology，knowledge 为 org.sourceanalysis.app.analysis.knowledge。具体完整修改文件和测试归属见实施准备计划。复用现有 Provider、job pool、store、Mapper XML安全读取、JDT结果及冻结源reader；不把 Python 实验脚本当正式运行依赖。

公共Agent仍为 start、executeStep、inspect、artifact、render 五方法；八步骤和key不变。Step05只负责保存技术材料；Step06本体模式产L；Step07本体模式产R/C/B及汇总。默认Activity/Process路径保持原合同。Step08不增加生成器；本体视图走既有 artifact 查询，不借render伪装九章。

### 4.1 用途任务执行的有限接点（当前事实）

`OntologySingleEntryExecutor.executeUses(List<PreparedOntologyUseRequest>, phase)`已处理已准备的同阶段任务并返回独立typed use结果集合；旧`execute(List<PreparedOntologyRequest>, phase)`保持。Java泛型擦除使两个List形状不能仅按参数元素类型重载，故使用明确的方法名，不增加运行框架。LOCAL仍走ontologySingleEntry，R/C/B走ontologyEntryPair；kind独立保存，用户不增加四套模型配置。

P05的调用者`executionIdentity`现由`PreparedOntologyUseRequest`防御复制和保留；P08在任何STARTED写入或Provider调用前，逐项同实际选中的Provider绑定key、quotaScope、runtime identity及经核验的私有启动器摘要核对。现行v5配置没有可核实的服务档字段，内部身份对此记null，不把UI档位写作服务端已确认。当前离线测量的占位身份不得执行。此字段不进入模型材料；已启动调用不换绑定。P08有限Java/JSON形状见本节，实际直接测试及正式运行证据由[正式验证](formal-implementation-verification-20261019.md)拥有。

`OntologyPairDiscovery`增加以UseTaskManifest、实际材料、完整LOCAL结果及选定内部任务为输入的typed分支，按依赖就绪分批调用上述执行器。C按稳定taskRef只启动一次；每个后续请求由实际snapshot重新装配，不能用虚构前置、旧v1 pair容器或失效CURRENT定义。Schema失败阻断结构前置；逐记录失败只影响真正引用该记录的后续，完整原答和诊断仍保留。内部子集供批准的有限核心任务执行，外层入口／包对选择仍经manifest展开，不变成用户自由R/C/B列表。

P08的前置装配隔离仅匹配程序已明确发出的有限局部代码：`CONCRETE_CURRENT_ENTITY_REQUIRED`、`SOURCE_OBSERVATION_NOT_AVAILABLE`、`NO_LITERAL_CANDIDATE`、`UNRESOLVED_USE_PAIR`、`UNRESOLVED_SOURCE_OWNER`、`GENERAL_LINK_PAIR_AMBIGUOUS`、`MISSING_REQUIRED_SOURCE`、`ONTOLOGY_USE_REQUEST_CAPACITY_EXCEEDED`；支持准确裸码及带冒号消息。这些只阻断相应任务及真实依赖，无此依赖的C继续。共享任务图、身份、来源及配置错误仍为fatal，不能被局部隔离吞掉。当前14项P08相关检查通过；真实两处owner未决已局部阻断、两个独立C完成，owner本身仍保留缺口。

同一进程的调度直接传递不可变、实际执行产生的typed结果，不为每个内部消费者重复重开journal；持久边界由P09核对。结构合法但逐记录失败的原答可在本次运行供后续核对，不能作为跨批次完整成功复用；跨批次仍要求contractComplete=true。

新use outcome／round-result使用独立合同并严格读取；round计数只接受范围内的非负整型，不截断小数。outcome读取只接受两种程序已发出的有限`validation`形状：P06/P07完整报告必须具备`diagnostics`、`isolatedRecords`、`algorithmCoverage`、`callPairs`、`derivedOntology`、结构／完成状态、有效引用目录及`WITHHELD`准入；local／dependency失败则是较小的transport形状，不伪造完整报告数组。两种形状都严格检查核心diagnostic字段及引用目录的真实类别／路径，允许diagnostic保留既有额外程序字段。`completeMetadata`的字段、类型、phase、运行身份、请求终态、capture状态及reuse状态同样是封闭P08合同；不确定STARTED不续跑。

同一运行的prepared、source map、Schema和P06/P07报告身份以`CanonicalJsonCodec`的canonical bytes比较，而不以Jackson数值节点类比较；这保留JSON整数语义并避免等值Int/Long重开误判。原答仍须同实际canonical response一致，并用实际captured bytes重跑P06/P07校验；跨批次仍只复用`contractComplete=true`的结果，同批次的结构合法partial snapshot仍可供真实依赖使用。沿用现有job pool、Provider及private journal，不增加重试或恢复框架。P08当时的私有执行测试不能单独证明正式贯通；当前P09的prepared、outcome、checkpoint安装与版本派发，以及v8实际CLI／Step06/07发布链已经接入，范围仍按各阶段正式交付判断。

P09的`OntologyTaskManifest` provenance仅在根对象防护manifest信封保留字段；嵌套来源对象可保留其合法的`schemaVersion`等语义字段。`hostPath`仍在全部嵌套层级禁止，且既有防御复制、canonical解码及完整性检查不放宽。该存储预检修正不改变wire或版本，已通过当前4项保存重开与配置/CLI相关检查；原生全清单容量另验。

## 5. 保存、版本和复用

### 5.1 新合同族

下列use合同族已接入发送、解析、校验、执行、保存和重开；旧合同严格读取，不自动升级。工程接通不等于真实模型回答通过验收。不把私有实验v3/v4/v5混作正式响应版本。

| 层 | 保留的原合同 | 当前use合同 |
| --- | --- | --- |
| 输入／执行profile | 现行OntologyReadingPacket及ontology-response-v1 | ontology-use-input-v1／ontology-use-profile-v1 |
| 任务图 | ontology-task-manifest-v1 | ontology-use-task-manifest-v1 |
| 四种模型响应 | 正式ontology-response-v1；私有实验另有自己的版本 | ontology-local-response-v1、ontology-reference-response-v1、ontology-computation-response-v1、ontology-business-binding-response-v1 |
| 私有准备、结果、checkpoint | 现行prepared/outcome/round-result及旧私有版本 | 已有ontology-use-prepared-v1、ontology-use-outcome-v1、ontology-use-round-result-set-v1；新typed `OntologyUseCheckpoint`是重开值类型，不另造同名JSON文件 |
| 发布／重开 | catalog/round-result/coverage/source-map/admission v1 | ontology-use-catalog-v1、ontology-use-round-result-v1、ontology-use-coverage-v1、ontology-use-source-map-v1、ontology-use-admission-v1 |
| 提示资源 | evidence-ontology下现行四资源 | evidence-ontology/use-first-v1，共同段＋四kind段＋输出段 |
| 配置和外层 | repository-run-config-v5、analysis-run-request-v7、analysis-run-output-v11 | 外层字段保持；新的manifest/profile逻辑绑定和私有配置按model-job-execution-config-v8严格识别；v7旧提案不重用 |

发送、解析、验证、保存、重开、准入、artifact和Renderer必须同时识别准确合同族。不得用新形状写旧schema，或把旧缺字段数据补成新版本。若实施查明保持外层字段无法承载必要逻辑ref，应先更新本设计和所属合同；不能暗改v7/v11。用户YAML不新增模型职责框架，角色序列固定在manifest及profile中。

### 5.1.1 CLI工具准备与外层保持

已核当前OntologyConfiguredRuntime的config-v5：paths只有runStore、preparedSourceArchive、journalDirectory，没有Node或额外前端依赖字段。不能假称新投影已从该配置取得工具，也不能把源码路径写死在程序中。新正式分支在CLI准备时读取明确的本机工具输入：`SOURCE_ANALYSIS_FRONTEND_NODE`为Node绝对可执行文件；可选`SOURCE_ANALYSIS_ONTOLOGY_FRONTEND_DEPENDENCIES`指向只含技术locator的UTF-8目录。后者条目严格为ownerEntryId、triggerUnitId、path、sha256、role、required，对应SourceSupport已有FrontendDependency，不含实体或指标答案。目录须有版本，按实际canonical内容冻结；每条仍由同basis Reader核路径／SHA／触发归属。

这些是CLI私有准备依赖，不是新的公共Agent参数或模型职责配置。config-v5外层及已有字段保持；新私有config-v8冻结工具实际路径、Node/helper/lock摘要、投影限制及locator目录内容／摘要。重开按冻结值核对，不从当前环境悄换工具或目录。缺前端工具时内部在Provider前具名拒绝，无前端用途可记NOT_REQUIRED；但当前公开CLI会将此类错误折成CONFIGURATION_INVALID，**具名公开诊断尚未接通**。不得猜PATH、下载依赖、硬编码采购文件或退回旧前端scan。

现有用户selectedSingleTaskRefs／selectedPairTaskRefs和manifestFingerprint仍绑定原入口级技术清单，保证范围选择不变；private-v8另外绑定实际UseTaskManifest及其摘要、展开范围和依赖。用户不必填写L/R/C/B引用，公共OntologyRunInputs保留原字段；运行时由准确私有版本分派新旧执行。旧private-v6严格走旧合同，不能仅替换常量后按新形状读取。

### 5.1.2 用途结果发布与重开（当前实现）

当前事实（2026-10-19）：v8 configured-runtime、阶段各自controls、v2 checkpoint canonical-wire重开及无literal candidate的任务级阻断已通过直接检查。当前存储4项、用户配置6项、正式CLI/新进程/前端工具漂移8项全通过；元数据兼容及实发字节9项全通过。旧v6仍精确分派旧分支；本轮未重测历史v6实际续跑，不将旧数据自动升级。原生大清单和真实业务语义分别由P11/P13及P12验证。

字段级合同见[响应合同§11](source-first-response-contract.md#11-用途结果保存重开和私有配置合同当前工程已验证)。P08私有`ontology-use-round-result-set-v1`继续是执行DTO；正式三／五文件中结果JSONL用`ontology-use-round-result-v1`，没有类名迁移。Step06/07沿原地址、原文件名与artifactType安装producer `v2`；canonical engine精确放行v1或v2文件全集与对应schema，新的policy registry收录八项v2组合，原v1历史目录严格读取。新`OntologyUseCheckpoint`及`publishUses/reopenUses`是typed入口，旧`publishSingles/reopenSingles`保持旧版本；Step07发布也用`publishUses`，避免List泛型擦除及旧pair DTO混用。

新canonical结果保存真实已解析response、完整P06/P07诊断、实际动态Schema、输入／回答指纹、派发metadata和唯一sourceMap；私有journal保留原始传输回答与完整实发请求。前置快照仅在运行内传递；重开时按冻结sourceBasis、R0 Reader、工具及UseManifest重准备，再从紧凑结果恢复本次L→R/C/B前置，不把已发源码、原答或prepared packet递归放入公共envelope。P10从这份目录读取候选、程序指标来源与依赖，负责同型／修订处理、独立S准入和三图；P09初始准入只有WITHHELD，程序D通过不等于业务语义S通过。

新start的私有冻结配置为`model-job-execution-config-v8`，现有已排队v6继续原分支；execute按保存的准确版本分派，Provider创建前先核v8的真实Node/helper/lock、显式frontend locator、六份提示、Schema资源束、UseManifest/展开选择、source basis和实际launcher SHA。`repository-run-config-v5`的字段、request-v7、output-v11及公共old-task选择不变。无前端用途时工具标`NOT_REQUIRED`；缺Node的具名原因属于内部拒绝，当前公开CLI仍折叠错误，不能称已向用户返回具名诊断。定位目录只含技术path/SHA/owner/role，由同basis Reader核实际文件。保存链只增加内部不可变context注入现有PersistedOntologyRunExecutor，复用pool、private journal和Agent，不设新的恢复服务。

<a id="513-v3本体细化发布与重开有限接通"></a>
### 5.1.3 本体细化的正式发布与重开（有限接通）

T07为第二层细化候选增加独立的`v3` Step07 module 6 发布／重开路径。它固定发布`ontology-catalog.json`、`ontology-refinement.jsonl`、`ontology-coverage.json`、`ontology-source-map.jsonl`和`ontology-admission.json`五件产物；旧`v2`文件和严格读取路径保持原样，不自动升级。catalog不重复嵌入原始细化结果；实际提供的`rawArtifacts`仅写入refinement JSONL，重开时再恢复到typed `EffectiveCatalog`。

该路径先严格重开实际`v2` base checkpoint，并把完整sourceBasis、scope和base checkpoint绑定到五件产物。读取时核对producer、准确文件清单、artifact类型、schema、canonical摘要和绑定值；不使用旧RCB pair-result consolidator。admission仅保留候选／采用状态，`formallyAdmitted`固定为`WITHHELD`，不把历史审计或候选宣称为模型产出、全局语义接受或正式准入。

当前v3发布、严格新旧Reader、真实私有raw导入与v9正式CLI已接通。相关Store、Runtime、Import、History直接测试和固定395范围的真实发布重开分别保留收据；一个业务缺口的新读取及最终阅读图按本次两层计划验收，不将历史整份合同失败或未审候选改写为语义通过。

### 5.1.4 有界历史细化重放（当前合同）

`OntologyRefinementHistory.load(input, manifest, expectedManifestSha256, verifiedSourceTexts)`只接收一个显式、摘要绑定的`ontology-refinement-history-v1`清单。它先核清单自身及每个声明文件的实际字节摘要，再逐字比较完整`sourceBasis`和395职责范围；`taskIndex`是完整范围分母，`uses`只覆盖非`COMPUTATION`职责。它不会遍历目录、刷新实验、读取工作树或调用Provider。

清单可选地绑定一个`ontology-refinement-ancestry-v1`清单。该清单逐项列出历史二层所选raw response、规范化结果、binding、decision及baseline/result的路径、字节数和摘要；加载时逐字节重核全部列项。每个`RAW_RESPONSE`按历史二层taskRef和`HISTORY_RAW_ARTIFACT:<sha256>`诊断以严格UTF-8解码后逐字节回编校验的原始文本保存一次；非法UTF-8或不能回编为原字节的文件失败关闭，不能以Base64或替换字符混写。binding和artifact索引留在`EffectiveCatalog.metadata.historyAncestry`。390首层raw不能代替这组二层raw；capture envelope与response文件的摘要也分别保留，不推定二者相同。

清单只允许有限的关系／分面阶段链：一至两段`RELATION`，随后一至三段`FACET`，合计两至五段。每段都绑定准确baseline、audit和result，audit的`baselineSHA`必须指向该baseline；相邻保存结果用于核对阶段闭合，最终catalog也只是保真对照，不能替代前像和操作。支持的审计操作封闭为`SET_FIELDS`、`ISOLATE_LINK`、`MOVE_PROPERTY`、`SET_PROPERTY_FIELDS`、`ISOLATE_PROPERTY`、`ADD_RECORD`、`ISOLATE_RECORD`和`SET_CONTEXT_FIELDS`；这不是通用Patch解释器。partial `before`逐字段核对，`absentBefore`逐字段确认不存在；过时操作只隔离其准确目标并记录问题，绝不从result或final文件取回改变后的记录。

每个`FROZEN_SOURCE_RANGE`见证必须在调用方已重开的`VerifiedSourceTextSet`中精确匹配路径、文件SHA、行区间和连续quote。见证缺失或不匹配只降级受影响关系／属性的source-reviewed状态并留下问题，不清空无关兄弟或伪造关系。关系卡只按精确`relationRef`补入已存在关系的connections、constraints、actions和outcomes；不会按名称、表或展示角色连接对象。

对象的`sourceFacets`由实际链条重建：`existingRef` → input-index definition key/id → canonical definition id → memberRefs的`originalRef` → 已选`OntologyRefinementInput`记录的精确payload pointer和回答SHA。每个任务的选择先由冻结input-index的`taskIndex[].selectedArtifacts.responsePath`与私有记录`privateMetadata.candidate.normalizedResponse.path`逐路径绑定，再以该candidate SHA与记录／recordKey回答SHA闭合；无私有candidate时只能使用唯一的canonical记录身份。`responsePath`缺失或空字符串明确表示该task没有已保存的候选响应，不制造空候选或把它当成可选择的private记录；只有被member实际引用的record才进入facet解析。不会按private优先、最新时间、名称或显示内容选择。记录／recordKey共享回答SHA不一致仍失败关闭；一个成员的选择、payload pointer或candidate绑定不能闭合时，仅给该facet写入taskRef、category、path和候选fingerprint的具名问题，不丢弃对象或无关facet。

加载器一次性读取`input.records()`建立不可变的record-address索引，并一次性读取input的`sourceSelections`作一致性核对；不得为每个member深复制整个Input。canonical定义上已有的可选facets与终态已有facet均原样保留，不能因有些定义没有facet就假设全部没有；重建的成员facet也不能按名称合并。原始definition、conditions和facts保持为原值；候选、source review与formal admission仍是独立状态。

历史工作目录的原始`scopes`不属于closed catalog根字段，完整保存在`metadata.historyReadingScopes`。`projectionData.businessScopes`只投影其有限浏览字段`key`、`name`、`objectRefs`和由原`recordRefs`逐项改名而来的`recordKeys`；它不声明语义覆盖，也不按名称生成业务分组。布局只可执行清单中的明确`DOCUMENT_DETAIL`决定：parent与detail必须均为既有对象，且其`before`中的identity与existingRef逐项匹配；决定必须带经本冻结历史见证验证的basisRefs以及指向实际relation-card端点的relationRefs／connectionFields。通过后仅把parent标为`DOCUMENT`并写入`detailLineRefs`，把detail标为`DETAIL_LINE`并写入`documentRef`；所有原始属性、sourceFacets、facts和对象记录仍保留。没有满足这些精确条件的决定不应用，绝不由名称、`viewRole`、表或内容猜测主从关系。已接纳的决定作为agent decision保留。该加载器不把历史HTML/v6内容、客户ID或旧答案硬编码成事实，也没有新增业务模型调用。

### 5.2 原始与派生保存

每请求保存：完整实发三段提示、模型输入、Schema、源码映射和补齐／删留回执、准确前置原答、原答文本、事件、规范化解析、分层诊断、派生记录、容量及运行身份。原答在规范化前捕获；不存在的服务端wire不承诺捕获。

模型可见源码、原答及目录各一次。私有prepared对象可引用相同存储正文，不把它整个再嵌进模型metadata重复发送。源文和完整原答可按内容存储去重，但其用途、拥有者及版本不合并。

复用依据包含冻结来源、实际源码／用途、完整前置、提示、Schema、模型／effort／Provider／account、profile、producer和有效输出范围。只复用完整已验证任务，不把孤立C片段或失败R冒充完整业务结果。成功的计算记录可在同一响应内独立消费，不能因此伪造整任务成功。历史原响应及准入决定原版本不变。

修订不是自由JSON Patch：后续提交指向原task/category/record的纠正请求及新证据；旧定义保持。实体主类型改变不能由R/B自由改写，需显式新L任务计划。已有明确修订须处理所有实际依赖，冲突隔离，不按最后写入取胜。

## 6. 正式结果与准入

结果保留十类typed目录及它们的边：实体←身份／属性，关系→具体两端，动作→参与实体／规则，过程→动作／交接／条件，维度→对象／属性／关系，量→对象／计算／阶段，指标→可比量／公式／范围。GENERAL仅可作为明确父类或支持对象，不能替换本次具体端点。

源实现 SOURCE_IMPLEMENTATION、业务解释 BUSINESS_INTERPRETATION、分析建议 ANALYSIS_PROPOSAL 分开。分析建议不是源码报表，也不代表运行成功。候选技术状态、静态关系语义、运行实例未知分别保存。

程序可审、语义已审、正式接受三个集合不同。语义接受必须绑定实际响应、记录范围和依赖，不能拿旧fixture通过自动接受新回答。未审记录可查看候选，不进入正式图。局部接受不宣称完整过程；完整算法仍要求必要默认／异常／空分支覆盖。

第一层P10的正式三图从同一已准入集合生成：对象关系图、动作规则图、维度基础量指标图；未审候选另列。第二层v3业务阅读图则展示同一有效候选目录，保留WITHHELD和问题边界，不是正式准入图。两种展示均只读已有具体对象、属性／明细、关系、条件、动作、量与指标；零模型，不补新关系，不把连通图画成必经生命周期。P10的有限消费者、准入overlay、修订入边与重开接口详见[响应合同§12](source-first-response-contract.md#12-目录修订和展示的有限消费者设计)；该部分22项限定工程检查及新进程脚本重开已通过，真实业务语义未验收。

## 7. 验收顺序与历史容量基线

本节P00—P13及原有限批次计数保留为对应阶段收据；后继395执行、两层迁移及记录闭环分别按上方交付和各自合同判断，不能把下文“当时尚未装配”读成这些有限后继实物不存在。

依次完成：源依赖及投影零模型验证→同合同四任务离线fixture与失败回归→真实冻结实验原答的正式端口重放→保存／重开／artifact／展示→当前目标的有限真实复测→全清单离线容量→另行全量运行。原70／13／30项逐项保留，未测不继承通过。

精确移植实验的部分必须比完整请求／Schema／实际前置字节和同答诊断；正式四kind合同与旧实验不同的部分按**新版本差异**验证，不能要求它与旧失败请求相同，也不能借旧回放宣称新合同已实测。

1 MB＝1,000,000 UTF-8字节。分别记录原文、导航／绑定、提示、Schema、完整LOCAL、R/C前置、实际请求、回答及耗时；合计按真正发送值计算，序列化转义计入，不重复加已嵌入正文。额外报告入口UTF-16字符门与Provider可核实容量；MB不等于模型窗口。隐藏系统／协议未知单列。

历史实验0.405269 MB不是当前系统上限。当前339入口材料2621份正文同源保真；339/944目录展开为401L、1003R、339C、571B，共2314计划节点。完整程序清单324094096B留在程序侧；740个L/C完整请求全部实际准备通过，最大L518187B、C422839B。1574个R/B缺合法真实前置，完整实际大小不可测；有限范围30R／33B亦未装配。不得用旧0.697 MB或1283调用作新上限。超容量时零调用，不自动截断、摘要、改模型或增调用。

P00—P11工程阶段零业务模型；原核心4份业务回答保持旧结论，随后授权继续批次取得34L＋2C原答，不将两个批次重复相加为当前调用数。65个后续节点全部有终态，但包含63项阻断。原17项有限关闭不扩大、8项开放保持，整体业务目标未验收成功。该2026-10-19有限批次的完整结果和138项观测由[正式验证](formal-implementation-verification-20261019.md)拥有。

### 7.1 Schema精简与调用故障的实施结果

按任务保留可达定义、共享完全相同约束，并将B的65个等价修订分支合成13组，保留原字段及合法引用集合。原无源码40KB LOCAL仍报max_output_tokens的问题已定位为`uniqueItems:true`被出站白名单错误放行；移出发送关键字，解析与重开仍严格拒重复。极小`not:{}`不兼容及B重复展开也分别修正，四kind及R两变体均有同Pro实发运输证据。不能由错误名猜成模型上下文或Luna语义能力不足。

该有限批次的36份实际业务回答均完整返回，没有复现该发送阻断；它只证明这一Schema故障在该批次恢复，不证明所有同名max_output_tokens故障均已解决，也不证明业务语义正确。Schema、实际输入、配置限额、Provider字符门、模型窗口、输出预算和Java堆分别记录。隐藏窗口／协议未知时保持未知，不以API key或换模型规避。

字段与版本／指纹由[响应合同§10.12](source-first-response-contract.md#1012-schema精简与pro-provider兼容)拥有；错误分层、账户及实物由[输入合同§6.1](source-first-input-contract.md#61-max_output_tokens故障定位与容量门)和[正式验证](formal-implementation-verification-20261019.md)拥有；原失败和诊断保持，不另建运行框架。


### 当前二层计划生成入口

`inspect --prepare-second-reading-plan` 现在支持 `ordinaryReviewScope: ALL_MODEL_RECORDS`，
从同源首轮／联合正式引用及现有读取预算生成 `READ_CHECK_ONLY` 计划，复用原全记录运行路径。
原单 `sourceTaskRef` 请求保持原单用途计划字节；`omissions` 请求生成独立计划索引：
仅合法保存空 LOCAL 原答和带实际源码 `writingEvidence` 的明确遗漏，按准确 LOCAL task 去重。
各计划仍由现有 Reader/单用途双读消费，候选与 broad opinions 分开，保持 `NOT_APPLIED`。
固定模板只沿原正式 artifact 导出。验证状态及失败门见
[B1–B3 工程进度](../../../progress/java17-b1-b3-engineering.md)。
