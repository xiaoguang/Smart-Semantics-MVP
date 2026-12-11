# 语义规则移除台账：设计清理与代码接点

范围：设计清理及本轮批准的生产实施已完成；普通协议、基础检查、正式写读及只读双阅读已通过定向测试和新JVM验证。旧原件及真实运行状态保持。依据为[核心职责](../DESIGN.md#0-核心职责与不可越过的边界)和[阅读驱动详细设计](../modules/evidence-ontology/reading-driven-output-design.md)，实际证据见[生产交付](reading-driven-output-production-delivery.md)。

## 1. 必须移除的机制与替代方式

| 编号 | 从新生成移除什么 | 为什么移除 | 新方案及保留内容 | 主要代码接点 |
| --- | --- | --- | --- | --- |
| M01 | 按运算符判公式必须几个输入 | 程序在判模型公式对错，超最简单结构 | 保原表达式和有序输入；只核真实引用 | ResultValidator.validateFormula、旧Wire合同 |
| M02 | 强制五量族和固定量角色 | 把一种输出组织强加所有系统 | 普通记录及模型自己的说明/关联，允许空或未知 | UseWireContract.familyResult、UsePrerequisites、Consumer |
| M03 | 基准减累计/累计除基准的固定模板及自动指标 | 程序产出业务公式 | 只保存模型实际给出的指标，不补指标 | Validator.validateQuantityComparison/deriveBusinessMetrics |
| M04 | 量种与八方面可比性业务门 | 程序代替模型判口径 | 单位/币种/过滤/粒度证据保留，由模型阅读判断 | Validator.compatibleForProgramCandidate |
| M05 | 阶段覆盖顺序及COMPLETE必有指定阶段 | 过度拟合一种计算表达 | 声明、阶段和缺口照实保存，不强补/降级 | Validator.validateValueStage/validateValueSummary |
| M06 | FULL_ALGORITHM程序认证门 | 把有限技术覆盖当业务算法正误裁判 | 技术覆盖作为材料，模型结论和限制另存 | Validator.validateStateEffect/deriveAlgorithmCoverage |
| M07 | 指定实体类别、CURRENT及CONFIRMED/YES才能读关系 | 强迫输出指定形态，可能挡住复杂/未知关系 | 本体/关系实际识别和准确地址检查，不预定实体类别 | Validator、UseResponse.referenceV3Checks、Assembler |
| M08 | 程序判分支/顺序/循环的业务语义 | 技术采集标签被当业务结论 | 保调用/控制/条件原文和技术观察，模型判断 | 旧Validator控制语义分支 |
| M09 | 仅某些错引/嵌套字段形状可重新阅读 | 每类错答扩一个准入例外 | 任意准确问题均可组织获准证据，有限阅读，不按错误形态筛 | UseRequestAssembler.corroborationEligible |
| M10 | 局部修改必须整记录、所有问题同时正确 | 修订单位与验收单位混淆，推动专用修法扩建 | 新路径普通READ/独立意见，保存错误和分歧，不自动CORRECT | Material、Loop、Composition |
| M11 | 依赖对象整体EFFECTIVE的递归剔除 | 把实际引用可用变成全对象先正确 | 真实地址存在和意见状态分开，未审不删掉关联 | Composition.projectNativeMembership、UseCatalogConsumer |
| M12 | 8类native修订合同与9种语义策略矩阵 | 针对输出/错答形态持续加分支 | 新普通读取拒走这些机制；只读旧已签修订仍按原合同 | Policy、Material、Composition、Runtime |
| M13 | COMPLETE空stageRefs专门诊断/降级/权限/闭环 | 以程序标准修一种模型摘要 | 保存原声明/未知和第二轮意见，不强改PARTIAL | Material.mechanicalSummaryIssueDispositions、Composition |
| M14 | 程序按类型/技术操作签适用、互补、业务类别和折边 | 由程序做本体/关系业务判断 | 细字段、操作和条件证据交模型，已有明确决定可机械显示 | BusinessViewImport、RelationSemanticCompletion |
| M15 | 从操作数继承quantityKind、按MONEY造缺项 | 没有模型结论也补业务解释 | 仅回取原字面值，缺失就未报告 | SemanticCompletion272、280；新路径不调用 |
| M16 | “减法说明混入除法边界”专用导入/显示规则 | 把一个具体错答写成framework规则 | 历史原决定可读，新读取不按这个命名修语义 | BusinessViewImport3716/4972、RetainedViewProjection685–688 |

不能将以上解释为删除全部验证。源码/原答字节、出处、任务、ID、真实引用、一般JSON/类型、权限/预算和保存保护保留；识别了什么类别及其关联可以统计，不预定答案。不把模型原始错答改写为正确，也不通过删除记录隐藏它。

## 2. 本次实际清理的设计文件

原处清理，不只是顶部加声明。历史实现、原答、已发生采用及未完成事实保留，冲突规则退出当前目标。

| 设计文件（docs/modules/evidence-ontology） | 清理机制 | 保留/替代 |
| --- | --- | --- |
| README.md | 固定量职责及旧语义算法入口 | 核心边界、准确实施事实、新清理入口 |
| layered-architecture.md | 原第10章量/公式/语义门与纠错主线 | 两层材料/阅读/意见/发布，历史决定机械重映射 |
| source-first-input-contract.md | M01/M02/M05及问题触发扩建 | 精细源码/调用/实参/条件、来源与容量 |
| source-first-response-contract.md | M01–M08及固定实体/阶段输出义务 | 通用本体/关系/指标/维度/规则，准确引用和未知 |
| prompts.md | 固定五族/角色/差额比例必答模板 | 有界任务说明、必要上下文和阅读策略 |
| nonfatal-reading-continuation.md | 错误形态资格、语义全对后才能继续 | 已保存回答、准确缺答及独立任务保留 |
| reference-prior-corroboration.md | M07/M09 | 按真实范围组织前置，不按模型业务标签放行 |
| acceptance.md | 特定公式/五量/阶段/完整算法程序门 | 工程与语义效果分别报告；历史样本不是预设答案 |
| corrections.md | 固定业务模板继续开发要求 | 退役机制明确，原件/历史不回滚 |
| business-view-derivation.md | M10–M16及当前补建目标 | 普通意见、准确来源、旧接受结果保留 |
| semantic-relation-completion-design.md | M14/M15、技术操作自动业务升级 | 字段/条件细化和模型解释 |
| semantic-correspondence-resolution-design.md | 程序签新适用/互补决定 | 证据组织、旧决定只读回执 |
| targeted-correction-design.md | 整记录/递归和各专用修法续建 | READ/第二轮意见，不自动CORRECT |

另更新AGENTS.md和docs/DESIGN.md核心要求；7份原实施/验证计划在原条款处停止旧语义义务，保历史勾选：current-business-continuation-implementation、current-business-e2e-closeout、两份bidirectional-audit-remediation、semantic-correspondence-resolution-validation、semantic-relation-completion-validation、frozen-source-real-e2e-unblocking。原估时不再当本次剩余工作量。

## 3. 代码是“删什么”还是“历史隔离”

| 处置 | 文件/机制 |
| --- | --- |
| 新执行直接停用、移除业务分派和自动派生；旧规则按原输入身份稳定读取 | ResultValidator、UseWireContract、UseResponse、Assembler及相关新结构/目录/驱动/读写接点；确切16文件见详细设计§7 |
| 新普通读取不可选择；旧已签修订的解析/机械应用保留 | OntologyRecordCorrectionPolicy、旧WireContract、旧summary/direction/expression专用合同 |
| 本批不能直接改class，必须让新路径不调用 | BusinessViewImport、RelationSemanticCompletion、CatalogRenderer及模板；历史evidence包含当前class摘要，改类会使旧重开漂移 |
| 历史结果投影仅读，不给新记录套特例 | RetainedViewProjection减法/除法通道及旧派生决定 |
| 保留并定向回归 | Provider、预算Store、FrozenReader、出处定位、共享正文、普通地址解析、Canonical保存、公共Agent、Renderer/模板 |

历史读取保留不是“新语义规则留一条后门”：新的冻结选择、执行入口和保存/重开必须明确拒绝把新答案套旧合同。纯粹把旧if删掉或一律返回true不合格；它既会破坏旧报告，也可能放过来源/ID错误。

## 4. 原批次差额与已完成的验证边界

已静态追到16个必改现有Java文件，以及3个条件接点：NativeHandoff、UsePublicationContract/策略登记、ArtifactReader。已确认Loop另有material白名单，所以不能少报为15文件。不是“14审计文件全部删除”。

普通合同、四用途正式CLI、五文件发布、完整第二轮CLI、正式JAR独立重开和本轮指定历史守恒均通过；准确范围见[生产交付](reading-driven-output-production-delivery.md)。原48–88有效人时是实施前预算，不是实耗记录；不能从文件比例或测试数量逆推真实人工工时。原父计划仍暂停。

未列作清理对象的历史/实验报告不改成新的设计目标；原始失败和成果保留。本句在实施前表示文档不能替代代码；该原语义移除批次的生产完成状态现归§6。后继11/17真实运行暴露的材料差额由[独立新台账](ordinary-reading-contract-remediation-ledger.md)拥有，不倒写成原16组语义规则仍在新路径生效。

## 5. 设计清理阶段核验（实施前）

实际作业范围为13份相关主设计、7份父计划条款、AGENTS/主设计2个核心入口、新设计/计划/台账3份，以及3个工作交接，共28文件。原处清理后独立复核曾发现旧P4/P5和README“唯一当前”路线仍冲突，已原位取消业务全对前置、停止自动纠正任务并改正历史归属；再次只读复核无剩余重要归属冲突。

文档相关diff检查和28文件空白检查通过，527个本地链接目标存在。3个历史实物链接已改为实际存在的原项目绝对位置，没有移动或复制原件。源码642文件、提示/策略等资源117文件、测试516文件的聚合摘要与清理前相同；未编译、测试、启动JVM或项目Provider，不操作浏览器或运行状态。

保留边界：没有重新审定全部471份文档的每个历史条款，也没有声称整个仓库再无任何残留；本台账拥有本轮已确认机制与当前规范的处理。以后发现相同语义门，沿同一移除原则处理，不为它新增另一种专用修法。

## 6. 生产实施处置

| 移除组 | 新正常路径处置 | 实际证据 |
| --- | --- | --- |
| M01—M06、M08 | 普通Schema及基础Validator不校公式、量族、可比性、阶段或完整算法；不自动造指标 | Contract5、Validation3及任意表达式/重复输入保持 |
| M07、M09 | 按真实目录及来源组织前置，不按类别、YES/CONFIRMED或错答形状筛资格 | Request5、Configured四用途及B空结果 |
| M10—M13 | 只读双阅读；分歧、同错、未知均NOT_APPLIED，不进入CORRECT或递归语义准入 | Claim4、Initial3及实际CLI两答保存与重开 |
| M14—M16 | 新普通投影不调用旧Import/Completion/专用显示修法 | 新旧CLI边界、机械目录守恒及真实旧目录重开 |

16个必改Java接点加1个已证Handoff、7份独立新提示、9个新测试类完成迁入。其余条件接点由正式写读证明无需修改。历史低层API保留，没有宣称每个旧方法都已物理删除；正式配置入口禁止旧语义新start和新execute，历史查询及零派发恢复保持。

最终33项新测试、8项历史测试通过；真实旧目录19,380,855字节完全相同；17指定原件、6,374历史控制文件、117旧资源、516旧测试及3个绑定class保持。真实业务调用和旧run状态增量0。新Luna效果与407全范围父计划未被关闭；[生产回执](reading-driven-output-production-delivery.md)拥有完整实测和边界。
