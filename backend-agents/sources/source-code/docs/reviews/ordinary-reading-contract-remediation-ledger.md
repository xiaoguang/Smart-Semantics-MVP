# 普通阅读材料整改：实际代码、设计清理与实施台账

状态：**九文件主线已实施并通过正式零模型门；真实E0进行中。** 主设计：[普通两轮阅读材料合同](../modules/evidence-ontology/ordinary-reading-material-contracts.md)。执行顺序、工时及验收归[实施计划](../plans/ordinary-reading-material-contracts-implementation.md)。本表依据当前脏工作树及固定构建真实运行，不能以HEAD或历史计划的行号冒充当前实现。

## 1．口径与证据

- `EXISTING_PROVED`：现有实现且有指定实际证据；不计作新增工作。
- `DESIGNED_NOT_IMPLEMENTED`：仅新设计，不代表已改代码或通过消费者。
- `VERIFIED_SCOPED`：指定范围实际Java/正式工程门通过；不表示真实业务全对。
- `MISSING_EVIDENCE`：有限事实成立，进一步原因缺证；不能先估修复已经可行。
- `MODEL_RESULT_NOT_ACCEPTED`：真实模型结果/意见，不等同于程序必修。
- `OUT_OF_SCOPE_CURRENT_CONTRACT`：当前合同明确没有该范围。
- `HISTORICAL_READ_ONLY`：旧原件/资源/接口按精确身份保留。

实际摘要/源码位置见[引文审计](../../.workspace/ordinary-reading-contract-design-20261117/quote-contract-audit.md)、[材料审计](../../.workspace/ordinary-reading-contract-design-20261117/second-material-audit.md)及[范围审计](../../.workspace/ordinary-reading-contract-design-20261117/scope-and-document-audit.md)。原设计阶段只读审计不证明生产可用；后继Java17正式构建、44项直接检查、Launcher模拟保存/新JVM、旧目录重开及7706原件核对已通过。真实E0技术三操作及正式覆盖查询已通过；首次06 FAILED保持，07按所需权限完成339入口采集。纯配置助手的v9来源字段读取已按完整basis全等证明修正，没有改变生产/JAR。新scope76=40L/16R/17C/3B，初批40份LOCAL已保存，后因原cohort默认8与物理6限制不符，经原API封父并建1950/6后继。用户已批准最小新固定构建续接；Runtime仅修复campaign字段运输，6项直接检查通过，1870个JAR条目仅该类不同。新child下40份LOCAL、36联合、48READ/48盲CHECK及四新JVM导出均完成；608原值/1216意见0差异、旧7706文件0漂移，工程通过但不能确认识别无严重退化。实际结果与清理使用见[最终交付](ordinary-reading-material-contracts-delivery-20261117.md)。技术范围和实际启动证明归新root audit/operational，不把工程通过当真实效果。

## 2．最少生产修改：九个现有Java拥有者

下列源码均在`src/main/java/org/sourceanalysis/app/`，链接为实际文件。行号为本轮读取锚点，实现时先重新确认上下文，不按旧号机械修改。

| 号／实际文件 | 当前实现及直接接点 | 目标与范围 | 实际消费者／验收 | 状态 |
| --- | --- | --- | --- | --- |
| J01 [OntologyResultValidator](../../src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyResultValidator.java:138) | 新旧普通策略共用精确分派；新literal只核声明来源内连续原句，旧策略及公共strict tuple helper保留 | 仅新literal策略分支；授权source内真实连续保留quote至少1处；context不强制逐字。公共strict helper不改，不判业务语义 | 实际PreparedUse/raw→完整新旧validation；45目标、额外SQL、重复位置、错源/删段反例；旧报告逐值一致 | VERIFIED_SCOPED |
| J02 [OntologyRequestFactory](../../src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/OntologyRequestFactory.java:66) | 策略常量/支持集合、prepare/restore和提示资源选择；1165 readingPrompts按源投影规则选择guide | 登记一个新普通引文策略，成对Schema/资源；新指纹、旧恢复保留。Q2复用现有恢复/资源规则，不新增压缩算法 | 真正生成请求/捕获恢复、readiness及保存结果校验；Schema同值，旧指纹不变、新策略不可假冒旧结果 | VERIFIED_SCOPED |
| J03 [ReferenceReadingCapability](../../src/main/java/org/sourceanalysis/app/analysis/interpretation/ontology/ReferenceReadingCapability.java:54) | forOrdinaryReading通过共享精确谓词接收原普通策略及新literal策略 | 准确接收新普通策略，普通证据投影/先验行为不倒回旧语义规则 | LOCAL/R/C/B计划选择及合法能力；未知/旧专用策略误配仍拒绝 | VERIFIED_SCOPED |
| J04 [OntologyUseExecutionContext](../../src/main/java/org/sourceanalysis/app/runtime/OntologyUseExecutionContext.java) | 执行上下文对validationPolicy及普通合同精确分派 | 冻结/恢复同一新策略；不改budget、范围和来源权限 | 原Factory→实际Context→Executor→保存重建；错选择/跨来源拒绝 | VERIFIED_SCOPED |
| J05 [PersistedOntologyRunExecutor](../../src/main/java/org/sourceanalysis/app/runtime/PersistedOntologyRunExecutor.java) | 准备/执行/保存重建已有普通策略判断 | 三条路径精确接收新策略；不复制一个新执行器，不改失败重发许可 | 正式首轮合法非空及错误兄弟发布，旧捕获恢复；Provider零远端 | VERIFIED_SCOPED |
| J06 [OntologyCatalogPublisher](../../src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyCatalogPublisher.java) | 普通联合发布分派及新旧结果认证 | 与Factory/Executor同一新普通策略；复用原五文件和基础报告 | 实际Publisher/Store，新JVMReader按冻结策略重核；旧文件、准入及业务值保持 | VERIFIED_SCOPED |
| J07 [OntologyConfiguredRuntime](../../src/main/java/org/sourceanalysis/app/adapter/cli/OntologyConfiguredRuntime.java:2466) | 首轮规则/冻结核对含validateUseTaskConfigurationContents；二层2598准备与4640重建均开saved/restored；16754/16810两层plan白名单；2631 nativePreparation资源束 | Q1新普通start默认literal、旧冻结显式原策略；Q2/Q3新ordinaryInputRepresentation严格分派；两Map及同一mode传Composition，guide进现有摘要；无新CLI命令或假许可 | start/execute/inspect/artifact实际流程；新JVM重建同值；旧缺字段行为不变；未知/错路线/null模式拒绝 | VERIFIED_SCOPED |
| J08 [OntologyReviewedComposition](../../src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyReviewedComposition.java:808) | 认证原捕获及basis并组装actual owner；旧入口三字段，新mode四字段/nativeRef及原生目录成员核验；准备/重开同一路径绑定表示 | 同一入口认证saved view/full basis及原生映射，生成四字段行；准备/重开共用；在Material首次构造前传mode与authority | 真实11/22行输入→Material→Loop→原五文件；无名字匹配/端点修饰/新采用；同址异值及跨任务拒绝 | VERIFIED_SCOPED |
| J09 [OntologyRefinementMaterial](../../src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyRefinementMaterial.java:598) | 首次prepareScopedLive前已接mode及authority；旧模式basis/三字段，新模式saved view/四字段/准确guide；定位仍用完整basis | 保旧重载精确行为；新同包重载在701前接收basis/modelEvidence/mode/authority；新模式严格四字段、按原rule附正确guide并限定/evidenceMaterial输入根及本轮输出义务；定位用basis、出站用saved | 真正READ和blind CHECK请求捕获；全部业务材料、引用与权限保持；旧三字段严格读；不篡改quote或物理位置 | VERIFIED_SCOPED |

**资源R01：** 新`src/main/resources/prompts/evidence-ontology/reading-driven-records/literal-evidence.zh.txt`，说明literal与程序上下文职责，已创建并经实际Factory/CLI验证。旧`output.zh.txt`、`compact-reading/common.zh.txt`、`shared-prior-reading/common.zh.txt`保持字节，后两份按准确源rule复用。资源摘要/策略必须实际用于请求，不能只登记常量。模拟正式链的reservation/charge仅在隔离Store正常产生；生产/历史账本不增加，不能绕过正式预算门声称零预占。

Q2与Q3是一套新二层输入表示，不能各收一次“新合同/新保存/新重开”工作量。Q1七文件加J08/J09合计九Java；资源不是第十个Java。下节条件报告项才可能增加第十个Java Loop。

## 3．其他发现逐项处置，不混成主链重构

| 号／类别 | 当前事实 | 处理及最小差额 | 状态 |
| --- | --- | --- | --- |
| R1 通用报告 | [Loop:875](../../src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyRecordCorrectionLoop.java:875)计数及1224观察、Composition6912把已知容量拒绝归unknown；Refiner已有terminal finished/保charge/释放permit；旧report无独立版本且重开严格比较 | 本批必做准确只读事实表，保持旧canonical计数。若实施新报告解释，先过兼容合同门；仅增加Loop作为第10条件owner，不能修改Provider/Store或偷改旧报告。独立只读overlay优于替换旧报告，不按材料mode切换状态 | DESIGNED_NOT_IMPLEMENTED（解释资料已具备；生产报告条件项未实施） |
| J1 技术缺证 | 三个准确JDT_QUERY_FAILED，LogList缺后端，少一个计算task | 只读零运行证据包；有cause才设计修复。日志缺失就留准确缺项，不造Log规则、不重采。无已证必改Java | MISSING_EVIDENCE |
| M1 模型错答 | 首轮有错端点；已给错源信息模型仍误读；两答也会共同支持错误 | 保原答/分歧，允许有界粒度/阅读策略试验；不加业务正确性门，不因本次补表承诺稳定正确 | MODEL_RESULT_NOT_ACCEPTED |
| O1 复审范围 | ALL_MODEL_RECORDS只覆盖十类数组；空记录任务的顶层unknown/scope/binding未单独出题 | 现范围明示，不自动扩大、伪造记录或加任务 | OUT_OF_SCOPE_CURRENT_CONTRACT |
| C01 构建固定 | 正式声明/JAR、全CLI pin和固定模板已经真实运行 | 保持，不重新开发启动器/页面 | EXISTING_PROVED |
| C02 引用/查询运输 | typed metadata往返和FAILED部分Reader查询已实跑；Skill有重复文字 | 仅清当前说明；原接口不是缺功能，不新增解析fallback | EXISTING_PROVED |
| C03 历史/公开消费者 | C05—C07旧API及历史Reader有保留资格，原class/template摘要绑定 | 维持旧准确身份；本轮没有新增整类/整方法删除资格 | HISTORICAL_READ_ONLY |
| E01 复合报告摘要差额 | 引文诊断所记比较JSON摘要与当前比较文件不等；三锚原件另核一致 | 原件/旧声明都保留；新fixture独立绑定所消费字节，不把整条报告引用链当通过。原因未证，不靠改SHA放行 | MISSING_EVIDENCE（有限引文结论另有独立原件支持） |

R1的最小证据条件：准确started marker与outcome指纹一致、raw NOT_AVAILABLE、response=null、requestStarted/Ended=false、唯一INPUT_CAPACITY_EXCEEDED、真实finished可认证。不是只看一个false标志；缺元数据、未知STARTED或远端可能已启动仍保未知。只读事实表或overlay没有退还额度、启动或恢复权限。

## 4．设计清理清单：一个主设计，保留各自历史

| 文件／段落 | 本轮文档动作 | 不做什么 |
| --- | --- | --- |
| [新主设计](../modules/evidence-ontology/ordinary-reading-material-contracts.md) | 集中三项算法、输入输出、冻结/恢复/负担、证据及限制 | 不再复制到多个设计末尾 |
| [reading-driven-output-design](../modules/evidence-ontology/reading-driven-output-design.md) | 保原语义清理已实施职责；§7明确原批次；末节引文提案缩成状态及主设计链接 | 不重写原50–90h历史估算，不让它充当新剩余量 |
| [source-to-final-all-record-review](../modules/evidence-ontology/source-to-final-all-record-review.md) | 保现行API、来源、十类范围；新模式四字段/双表示已实现，当前状态统一引用主设计及工程回执 | 不把新模式套给旧计划，不改旧三字段说明；真实效果单列 |
| [本体模块索引](../modules/evidence-ontology/README.md)／[总设计](../DESIGN.md) | 当前入口及历史时点订正，链接新主设计/台账/计划 | 不抹掉旧运行438次/407等历史，不将它当当前运行 |
| [原模板清理计划](../plans/approved-template-and-cli-cleanup.md) | T0—T5原状态保持；Q后继缩成单一新计划入口，并按实际门登记Q工程通过 | 不把已完成模板工作重复计费，不把Q工程通过写成真实识别通过 |
| [固定构建运行计划](../plans/source-to-final-pinned-real-e2e-20261117.md) | 保N4未过及实际FAILED，后继链指新计划 | 不继续原run、不修改旧账本/预算或失败状态 |
| [可达性清理表](source-to-final-cli-reachability-and-cleanup-20261117.md) | C01—C13及历史方法资格保持，当前Q摘要引用新主设计 | 不按单次未调用/没加载就删代码 |
| [原语义移除台账](semantic-output-removal-ledger.md) | 原阶段标题/当前后继指向准确 | 不把新运输差额倒称旧语义移除未完成 |
| [改进backlog](../supplements/evidence-to-ontology-improvement-backlog.md) | 当前三材料项、报告条件项、JDT缺证、范围及模型结果分别列清 | 不把11/16的69/9/2改成11/17的42/18/2，不恢复旧纠正扩建 |
| [Skill当前指引](../../skills/source-analysis/references/ontology-analysis.md) | typed引用、inspect、FAILED/charge等重复段各留一份；已验证新plan选择进入新整轮示例，职责链接不变 | 不把新字段加进旧保存计划，不新造命令 |
| 旧delivery、旧run audit/metrics/commands/raw/HTML、冻结与SHA登记 | 只读，新增文档准确引用 | 不用“清理干净”为名修改、删除或覆盖历史证明 |

本轮“清理”指移除重复/冲突的当前设计描述；生产代码的行删除或接口收缩须后续按实际消费者证明。没有证据就不列物理删除，尤其不能删除为历史重建服务的strict helper/资源。

## 5．测试和验收拥有者

| 实际现有测试位置 | 后续只增加/运行的直接覆盖 |
| --- | --- |
| `analysis/interpretation/ontology/OntologyReadingDrivenValidationTest` | 新旧literal策略、context不抄写、重复位置、空/假quote、错误source、删段及正确兄弟 |
| `.../OntologyReadingDrivenRequestTest`、`OntologyReadingDrivenRoutingTest` | 策略/资源/Schema配对、四种用途的冻结与请求，不恢复语义业务门 |
| `.../OntologyReadingDrivenInputRestorationTest` | 现有投影规则及共享前置恢复、full/model摘要、旧恢复结果 |
| `analysis/knowledge/OntologyReadingDrivenClaimReviewTest`、`OntologyReadingDrivenInitialClaimTest` | 四字段/三字段、准确nativeRef、same-material blind pair、正常分歧及NOT_APPLIED |
| `artifact/OntologyReadingDrivenConfiguredRuntimeTest`、`OntologyAllRecordsConfiguredRuntimeTest` | CLI冻结/执行、实际Provider请求捕获、正式五文件、新JVMReader及旧默认 |
| `analysis/interpretation/ontology/OntologyReadingDrivenPublicationTest`、`OntologyReadingDrivenBindingPublicationTest` | 新策略正式发布/准确菜单/普通历史读取；不把格式合法当业务正确 |
| `analysis/knowledge/OntologyReadingDrivenPresentationTest` | 仅验证固定模板和JSON原值，禁止页面功能/样式修改 |
| R1条件项：`OntologyRecordCorrectionLoopTest`及现有Runtime查询测试 | 若做新只读overlay，旧canonical报告完全不变，已证拒绝/真实未知分别认证 |

以上是原验证拥有者清单，实际本批执行44项检查详见主设计§12，不表示表列每个测试类都全跑；不能把同目录全部旧测试算本批必跑。按修改实际影响选方法或类，串行Java17/4GiB，禁止全仓套件。验收分开保存：旧身份、信息守恒、实际消费者、正式重开、资源/性能、模型效果。

## 6．实施后更新规则

每条只在直接反例、最小实现及相关检查通过后更新状态，并登记准确commit/worktree、源码/资源SHA、实际请求、报告及run引用。出现原范围外消费者或第五种材料变换，先写精确差额与端到端影响，不扩成新分析层。任何测试通过都不能替代实际采用或业务真值；本批本来就不自动采用。
