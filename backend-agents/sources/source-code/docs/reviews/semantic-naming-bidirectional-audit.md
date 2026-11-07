# 全项目语义命名双向审计

审计基线为 `codex/source-analysis-import` 的 `71e7b8d` 及其当前工作树，含既有未提交生产改动和正式零启动引文迁移。范围是独立仓库 `ontology-from-source`。文件和行号按现有代码定位，设计的目标语义名在[命名设计](../modules/semantic-naming-design.md)，生产落地在[实施计划](../plans/semantic-naming-production-implementation.md)。

## 基线风险与反查矩阵

从 CLI、冻结配置和真实运行反向追踪到格式所有者，再沿修订后的命名设计检查生产接点。下表保留实施前的风险及触发依据，用于核对迁移保护；当前实现和本轮验证在后面的实施矩阵分开记录。链接中的审计行号只代表当时基线，当前位置以具名拥有者为准。

| 风险与结论 | 实际代码、触发与影响 | 最小生产改动与验证 |
| --- | --- | --- |
| 高 · 版本字面量参与身份 | `schemaVersion`、类型、地址、文件名、生产者和策略摘要进入校验、内容 ID 或发布根。全局替换会使已有收据、来源、缓存或重开失配。位置：[OntologyPublicationSupport.java](../../src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyPublicationSupport.java#L108)、[AtomicCanonicalPublicationEngine.java](../../src/main/java/org/sourceanalysis/app/artifact/AtomicCanonicalPublicationEngine.java#L1079)、[CanonicalArtifactPolicyRegistry.java](../../src/main/java/org/sourceanalysis/app/artifact/CanonicalArtifactPolicyRegistry.java#L80)、[AnalysisStepKey.java](../../src/main/java/org/sourceanalysis/app/artifact/AnalysisStepKey.java) | 先给内部读写职责命名。兼容 reader 保有精确旧字面量和字节。新格式走独立身份并先接读取、策略和发布闭包。反例篡改收据、策略和格式，观察拒绝及无安装 |
| 高 · 共用产物格式，执行职责不同 | 实时审阅与零启动历史迁移共用 producer `v32` 和目录格式 `v5`。配方和拥有者区别两者。普通查询先按生产者猜作实时，再由已冻结迁移计划覆盖。位置：[OntologyReviewedComposition.java](../../src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyReviewedComposition.java#L1426)、[SourceAnalysisCliCommandResult.java](../../src/main/java/org/sourceanalysis/app/adapter/cli/SourceAnalysisCliCommandResult.java#L95)、[OntologyConfiguredRuntime.java](../../src/main/java/org/sourceanalysis/app/adapter/cli/OntologyConfiguredRuntime.java#L3585) | `v5Documents` → `usesCitationLifecyclePublicationContract`，`v3LiveLayer` → `hasCitationLifecycleIndex`。CLI 根据已核真实归属与配方投影操作。用两种合法拥有者和互换配方的反例核 `inspect`、新 JVM 和 HTML |
| 高 · 请求语义、提示与额度耦合 | 运行冻结用协议后缀推断资源选项，再传数字。请求工厂另按字符串选择真实提示、Schema 与上下文。额度及尝试键含固定哈希域。改变字面量可能提交另一种请求、丢复用或产生重复启动。位置：[OntologyConfiguredRuntime.java](../../src/main/java/org/sourceanalysis/app/adapter/cli/OntologyConfiguredRuntime.java#L7910)、[OntologyRequestFactory.java](../../src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyRequestFactory.java#L351)、[PrivateModelJobResultStore.java](../../src/main/java/org/sourceanalysis/app/runtime/modeljob/PrivateModelJobResultStore.java#L1296) | 用一个按能力命名的类型选择投影、提示、Schema、资源摘要。保有实际提示字节和旧路径绑定。按旧冻结重建请求和摘要，对比账本，验证未知协议在 Provider 之前被拒绝 |
| 高 · 生产者与载荷代数独立 | 跨运行持久化写入使用生产者 `v2` 与索引 `v1`，Java 索引写入与读取也存在不同组合，入口证据生产者和载荷代号不相同。位置：[PersistenceMaterialPublisher.java](../../src/main/java/org/sourceanalysis/app/analysis/persistence/publish/PersistenceMaterialPublisher.java#L153)、[PersistenceMaterialReader.java](../../src/main/java/org/sourceanalysis/app/analysis/persistence/publish/PersistenceMaterialReader.java#L161)、[JavaCodeIndexPublicationSpecifier.java](../../src/main/java/org/sourceanalysis/app/analysis/code/publish/JavaCodeIndexPublicationSpecifier.java#L126)、[EntryEvidenceContract.java](../../src/main/java/org/sourceanalysis/app/analysis/material/publish/EntryEvidenceContract.java) | 显式登记格式、生产者与来源组合，各写各的语义名。禁止推断版本后缀应相同。用真实跨运行来源和错误拥有者、错误格式组合验证 |
| 高 · 公开输入和工具对端 | `--product entry-evidence-v2`、`CODE_READING_MATERIALS_V2`、工具协议和 Java 公开记录在实际解析、序列化或摘要中使用。位置：[TechnicalArtifactQueryKey.java](../../src/main/java/org/sourceanalysis/app/runtime/TechnicalArtifactQueryKey.java)、[SourceLocatorV1.java](../../src/main/java/org/sourceanalysis/app/evidence/SourceLocatorV1.java#L6)、[SourceExcerptV1.java](../../src/main/java/org/sourceanalysis/app/evidence/SourceExcerptV1.java#L10)、[前端工具](../../tools/frontend-syntax-helper/main.cjs)、[JDT 工具协议](../../tools/jdt-syntax-helper/src/main/java/org/sourceanalysis/tools/jdtsyntax/JdtSyntaxProtocol.java#L9) | 选项、Java 调用者及子进程协议先有双端合同与兼容策略，再换新入口。历史原封存工具和所需路径依赖按实际哈希核验。真实 JDK、Maven、Vue 和依赖的版本继续表达外部兼容要求 |
| 中 · 阶段序号重载 | 现行 `R1` 指代码与入口采集，目标技术设计的同一编号指独立前端采集。能力发现明确独立采集尚未接通。位置：[TechnicalAnalysisConfiguredRuntime.java](../../src/main/java/org/sourceanalysis/app/adapter/cli/TechnicalAnalysisConfiguredRuntime.java#L536)、[SourceAnalysisCliCapabilities.java](../../src/main/java/org/sourceanalysis/app/adapter/cli/SourceAnalysisCliCapabilities.java#L53)、[技术运行合同](../modules/technical-analysis/cli-and-runtime.md#L3) | Java 内部、文档、CLI 输出及 Skill 按实际职责统一。新拓扑另立验收。确保能力广告、CLI 参数、输入引用与实际接收者一致 |
| 中 · 泛化分支与数字类型 | `RepositoryRunStateV3` 是历史流程材料检查点，`RepositoryRunStateV4` 是代码阅读材料检查点。首轮、第二层也有 `current/full/native/protected` 等同词不同义分支。位置：[LegacyFlowMaterialRunStateCodec.java](../../src/main/java/org/sourceanalysis/app/adapter/cli/LegacyFlowMaterialRunStateCodec.java)、[SavedCodeReadingMaterialRunStateCodec.java](../../src/main/java/org/sourceanalysis/app/adapter/cli/SavedCodeReadingMaterialRunStateCodec.java)、[OntologyRefinementMaterial.java](../../src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyRefinementMaterial.java#L203)、[OntologyArtifactReader.java](../../src/main/java/org/sourceanalysis/app/runtime/OntologyArtifactReader.java#L2100) | 改为实际 checkpoint 或具体能力名。带类型的审阅选材、同字段后继验证、受保护目录派生分别命名。同步反射测试、资源路径、错误码映射和旧格式解码 |
| 中 · 文档将历史状态写作当前 | 活动步骤仍将逐包完成情况说成目标，实际 Writer 已产出。过程步骤把历史私有三阶段保存格式当现行格式。本体早期“只采用已有阅读”和“旧引文仍在当前”的叙述属于相应历史阶段。位置：[ActivityExplanationCheckpointPublisher.java](../../src/main/java/org/sourceanalysis/app/analysis/interpretation/activity/ActivityExplanationCheckpointPublisher.java#L123)、[DefaultBusinessProcessDiscovery.java](../../src/main/java/org/sourceanalysis/app/analysis/knowledge/DefaultBusinessProcessDiscovery.java#L2069)、[正式引文迁移](evidence-ontology-zero-start-history-migration-delivery-20261106.md) | 已在步骤设计及本体设计校准。保留准确历史，当前只陈述真实消费者和对应验证范围。进程完成与业务准入单独展示 |

## 名称对照和变更所有者

| 当前名称或职责 | 拟用名称与处理范围 |
| --- | --- |
| `R0_REOPEN_LIMITS`、`r0Source`、技术 `R1/R2/R3/R4` | `PREPARED_SOURCE_REOPEN_LIMITS`、`preparedSource`、按实际采集／持久化／组装角色命名。先确认每个引用是输入还是拥有者 |
| `SourceLocatorV1`、`SourceExcerptV1`、`ModelRuntimeIdentityV1` | 公开 Java 签名保留。未知外部二进制消费者未被证明可迁移；外围职责名称已明确，不新增同形空壳替代类型 |
| `RepositoryRunStateV3`、`RepositoryRunStateV4` | `LegacyFlowMaterialRunStateCodec`、`SavedCodeReadingMaterialRunStateCodec` |
| 首轮协议后缀及整数选择 | 按实际选择职责区分原入口阅读、已投影用途阅读、同源对齐用途阅读及定向任务重读。资源选择区分基于证据单元、带先验佐证及分组证据加先验佐证。涉及 `OntologyUseMaterialPreparer`、`OntologyRequestFactory`、冻结逻辑、任务执行器、checkpoint 发布和读取 |
| `FrozenVersion.V35`、`V36`、`V37`、`V39` | `SCOPED_LIVE_REVIEW`、`SCOPED_LIVE_DEPENDENCY_AND_REVIEW`、`SCOPED_LIVE_CITATION_REPLACEMENT`、`ADOPTED_CITATION_HISTORY_MIGRATION`。旧字面量仅由兼容分派读取 |
| `prepareScopedLiveV2`、`scopedLiveV2Issues`、`selectScopedLiveRecordsV2` | `prepareTypedScopedReview`、`validateTypedScopedProposalIssues`、`selectScopedReviewRecordsWithCompositionRoles`。同时核对纠正策略、目标地址、依赖、同源补文和来源索引 |
| Activity 与 Process prompt 路径和样例编号 | `ActivityPromptCatalog`、`BusinessProcessPromptCatalog` 使用阅读计划、事实起草、受约束写作、规则核对、无损归并等语义别名。已保存提示正文及路径保留，现有 job kind 按原契约识别 |
| 策略资源、构建、模板、Skill、测试 | 生产策略按真实文件集合和合同能力命名。模板按用法分组，工具协议双端同改，测试名描述正反例。原件和专门兼容夹具仍按准确身份保存。具体路径含全量候选索引 |

## 已校准的设计

- [项目总设计](../DESIGN.md)、[项目入口](../../README.md)及八步主设计采用职责命名。文档区分当前三操作、独立采集目标、默认活动／过程和显式本体两轮。仍可在专门兼容参考中查精确格式。
- [技术运行合同](../modules/technical-analysis/cli-and-runtime.md)用独立采集角色重写目标交接。原草案与当前入口证据有编号重合，目标配置因此单列语义身份。
- [阶段交接](../modules/source-analysis-stage-orchestration.md)和[第二层设计](../modules/evidence-ontology/scoped-relation-refinement.md)分别说明操作、产物及推导规则。旧版本事实仍留在其历史或兼容说明。仍具兼容作用的链接锚点可以被原链接引用。
- 活动覆盖与业务过程私有保存的现状已根据实际 Writer 和 Reader 更新。原零启动迁移实测是已有路径的基线，未将目标命名标为生产完成。

## 实施与验收矩阵

| 范围 | 当前代码与已获得证据 | 保留边界 |
| --- | --- | --- |
| 内部职责 | 两个保存材料 codec、准确引用能力枚举、冻结配置职责及技术交接引用已改名。递归私有名检查与真实交接直接测试通过 | 公开 Java 签名、固定目录、哈希域和历史 wire 保留。两个冻结 Schema 拥有者恢复精确源码，七个私有旧名是兼容例外 |
| 准备和技术材料 | 语义源码 CLI 发布、独立重开、实际技术消费者及本体 Adapter 通过。入口产品有独立语义格式和准确策略，旧产品保持。技术引用改名后的 13 项检查通过 | 采集与持久化中间旧格式、Node／JDT 对端和外部依赖版本继续按原合同。独立前端采集没有因此新增 |
| 默认 Activity／Process | 活动实际 CLI 零调用采用并由新 JVM 读取；显式来源模式对不合格旧请求仍拒绝。过程有真实 Canonical Store 发布及独立 JVM 检查；持久执行器的 scripted 纵切另核 | 原来源合同与输出命名分别选择。不补写历史 sourceBasis，不把测试 Provider 称为真实业务阅读 |
| 首轮本体 | 语义局部、引用、计算和绑定各有发布及实际前置消费。混合阶段完整交接、原答／来源逐值检查和新 JVM 查询通过。两个格式共享同一稳定额度的回归通过 | 模型 wire、提示、Schema 与原生清单保持。受影响任务和原生纠正继续原合同。程序解析的回答格式独立登记，不声称所有历史变体均启用新写入 |
| 第二层本体 | 两种配方共用准确生命周期格式。语义历史迁移已从真实来源正式发布、独立重开和导出。语义实时配方在隔离的实际发布／新 JVM 重建中与原视图相等 | 原 BUILD／PATCH 和全部旧来源按原身份认证。当前业务状态维持 WITHHELD／CONTRACT_INVALID，不自动准入 |
| CLI／Skill | capabilities 的 13 项检查通过，实际任务查询、当前／历史引文读取和 source menu 沿已核消费者。Skill 使用语义职责及准确返回引用 | 旧 CLI 参数保持。未新增模型 Agent 压力测试；不把静态说明当作新增能力 |
| 实物守恒 | 正式 Java17 构建的旧件与语义新件各自 inspect／HTML 对照通过，完整 HTML 字节相同。旧原答、来源及账本按守恒脚本核对 | 最后正式构建、两份实际 HTML 鼠标点击及全部来源／原件守恒已通过，[实施交付](semantic-naming-production-delivery.md)提供准确回执 |

## 未通过与外部边界

五个旧目录消费夹具在 REPORT_ONLY 请求中提交 REPLACE_RECORD，原 Schema 正确拒绝。原装配及 Schema 与本轮前代码归一比较一致。该夹具冲突保留为测试债务，不弱化权限，也不记作命名测试通过。

公开 Java 类型和外部脚本没有完整外部客户端样本，所以保留原签名及精确旧值。内部反射、资源读取和实际运行则按各自定向用例与真实旧件验证。全仓业务语义、真实模型重新阅读和 Skill Agent 压测均不在此次零模型范围。

## 文件索引、覆盖和证据

[代码候选台账](semantic-naming-code-inventory.md)列出了所有扫描命中的文件、类别和行号，包括生产资源、测试、Vue 和 JDT helper、脚本、配置、构建及 Skill。扫描用于枚举显式版本、阶段序号和常见空泛职责名。逐个候选结合实际写入及消费者归类，不能把命中数当作必须改名的文件数。词法上无迹可循的语义歧义以实际引用链和公开输出复查，已确认的改点以上表为准。

原 778 个候选全部在[执行清单](semantic-naming-execution-checklist.md)逐项处置，并保留消费者、身份及测试边界。没有通过增加运行或放宽校验来关闭缺口。新命名实现、真实旧件回归与隔离的新格式验收分别列示。最终批次、产物和守恒结论见[生产实施交付](semantic-naming-production-delivery.md)；历史基线仍见[原正式交付](evidence-ontology-zero-start-history-migration-delivery-20261106.md)。
