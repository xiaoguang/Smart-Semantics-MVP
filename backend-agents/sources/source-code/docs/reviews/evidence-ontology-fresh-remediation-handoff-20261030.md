# 新识别薄整改：暂停交接、问题与后续修改位置

状态：**用户要求暂停，计划未完成**。本文件覆盖2026-10-29启动的T0—T5及其v18有限补接线；不替代历史完整Backlog。停止后只盘点、保存和同步文档，不继续生产修改、测试或业务调用。

## 实际停止位置与业务结果

- 财务正式`start`在Provider之前被SIGINT停止，退出130，运行148.7866秒。对应`protected-finance-start4-launch.json`。这是用户要求暂停，不计业务调用失败，也不声称准备通过。该Java进程已退出；没有继续执行这个计划。
- 共享账本为327 starts／327 observed／327 finished，上限495，剩余168。起始为323，本轮新增4次物理启动：3份完整Luna回答、1次本地Codex初始化失败。失败也计次。
- 两个采购目标各3／3，不能第四次启动。最新回答没有形成可接受的最终修正：一份结构／合同通过但选择了不支持所述结论的代码单元；另一份有不存在的identity引用和错引Vue开头模板的问题。不能把完整回答或CLI退出0写成业务通过。
- 财务1个目标、库存3个目标尚未取得新的PATCH回答。私有菜单与完整证据已准备；不等于正式准备或采用通过。
- **没有发布包含本轮合格修正的最终累计结果，没有生成本轮新最终HTML。** 现有20261028真实Luna端到端HTML保留，它不是本轮完成品。
- 原始969份模型产物（323套started／outcome／raw，共429,816,715字节）的收口复核见私有`receipts/requested-pause-preservation.json`；新4次启动的文件另行保留。原源码、旧配置、失败原答和旧图不覆盖。

## 计划状态，不能被工程测试替代的验收

| 工作 | 已有实物 | 尚未完成 |
| --- | --- | --- |
| T0基线与目标 | 来源、原答、395范围及共享账本；生成记录真实原址 | 最终采用后的全量守恒回执 |
| T1明细及空任务保护 | 明细投影、嵌套查找、空B处置的直接检查；有限正式模拟链路 | 实际最终HTML中的单据—明细—商品／仓库交互验收 |
| T2容量及受影响任务 | 66项未派发逐项拆分：1R可准备、35R入口字符门、30B没有可用关系前置；小范围执行路径 | 不代表这66项已完成，不批量重跑它们 |
| T3来源与关系合同 | R3代码单元引用、原答保存、真实前置；有限正式发布及重开测试 | 真实Luna仍会选错单元；整页补齐后的角色标签仍有问题 |
| T4保护与采用 | EFFECTIVE、ISOLATED、累计父、失败后次轮、来源和账本的定向程序检查 | 财务／库存真实PATCH的选择、来源、采用及最终累计验收 |
| T5真实交付 | 4次真实启动及完整诊断，已保存不可变构建和全部输入 | 财务／库存补读、正式采用、独立重开、实际生成HTML；计划未完成 |

## 生产改动数量与归因边界

相对`receipts/source-baseline.json`已登记的源码摘要，**28个生产Java文件发生变化**。另外5个Java文件、7个提示资源未列入该起始清单，单凭缺项不能证明它们本轮新建；20个已登记提示资源保持原摘要。

完整逐文件位置、基线／当前SHA、当前整文件行数、编译清单成员见[代码盘点](evidence-ontology-fresh-remediation-code-inventory-20261030.md)。没有保存可独立确认的所有原源码字节前像，故**不报告虚构的增删行数**。`main-sources.args`的27项是某次编译输入，不是改动总数，也不是所有最新源文件均已编译的证明；后续还有明确的定向编译回执。

这轮生产实现是Java。`.workspace`下Python用于输入选择、启动与计量；Java诊断helper调用现有核验方法。它们不是新增的本体识别引擎，不能把私有准备器输出冒充生产Reader签发的能力。当前工作区另有大量旧改动，未重置、提交或归为本轮新增。

## 接口与版本交接

本轮受限路径使用原v8 BUILD作为来源父，policy-v4、plan-v9、私有执行config-v18和PATCH-v3；新受保护目录按v10路径发布／重开，五文件集合保持。原生R3及旧v1／v2读取另有分派，不把旧原答改标新版本。当前实际准备使用immutable `live-protected-v18-build2`，不能直接把工作区最新class热替换进去。公共CLI、Provider及Agent复用；Python选择回执不是正式验证能力。

## 已验证机制及必须保留的边界

| 机制 | 已验证内容 | 不得扩大成什么结论 |
| --- | --- | --- |
| 受保护PATCH | 原目标、前像、来源、允许字段、连接槽绑定；正确兄弟保持 | 任意JSON Patch或自动业务纠错 |
| 原生R与生成BUILD来源区分 | 不同来源使用准确原答、slot、路径及独立认证 | 给生成记录伪造原生R地址 |
| 隔离对象依赖恢复 | 真实raw→投影映射、先建立有限命名空间再核闭包；保留合法自引用／前向引用 | 取消对象类别、所属单据或来源检查 |
| 累计结果 | 当前v10与原始v8分离；逐层核确切原始锚；第二个目标不抹第一个 | 同scope／同目标就能拼接不同BUILD原答 |
| 失败重试 | 实际started／outcome／raw及冻结请求认证；无效JSON可计入失败历史；账本选下一recipe | 必须先有成功回答才能重试，或换run重置三次 |
| 来源引用 | v3模型选择签发单元，程序定位；修改依据和旧记录依据分开 | 选中一个合法代码单元就证明业务含义正确 |
| 公开查询 | v10 admission／coverage保持PATH_FREE边界；source-map仍不公开 | 出现admission文件就自动正式准入 |
| 窄复制修复 | 两处只移除顶层artifactId的操作不再深复制整棵树；摘要核验保持 | 整体内存／速度问题已经解决 |
| 同次父复用 | 单次已核父及output claims复用；独立读取仍fresh | 全局缓存、自报收据或跳过来源重开 |

## 当前财务阻断：证据、流程与最小处理

程序在准备关系纠正时，先尝试物化菜单中的全部isolated对象。两个可选对象的旧引文有5处不能准确定位，于是在发给Luna之前抛出`dependency source evidence invalid`。

- 付款明细3处：旧答是LF，冻结XML为CRLF；仅换行形式变换后的诊断均能唯一定位。这是已实测的格式差异，尚未放宽正式定位规则。
- 付款主单2处：原引文及LF／CRLF变体均不能定位，不能归为重复注册或单纯换行问题。没有修写原答来让它通过。
- 原父的早门隔离理由并未覆盖这些后续来源错误。不能只看旧`isolationReason`就断言已核来源，须对准确原行和其原readingResult做同一source review。
- 四个真正拟纠正的关系原行均已单独运行原source review，诊断为空。这只说明其旧引文可定位，不说明待改字段或新业务结论已正确。
- 财务菜单还包含既有canonical／effective候选。私有准备器仅按真实source-review失败移除上述两个**可选**候选，未按名称合并、未替Luna指定端点、未编造后像。完整原答、旧隔离状态、目标原行、所有源码及其映射保持。
- 新菜单为32项（旧34项删2项）。新policy和plan另存、重新计算摘要，原文件未改，stableIdentity与额度不变。`prepared-source-eligible-protected/menu-selection-receipt.json`保存差集。正式验证尚未完成：start4在用户暂停时停止。

后续不能据此取消校验：若PATCH或未编辑字段仍依赖被移除的原对象，闭包仍须拒绝；若真正必需的对象无合格来源，应补其准确依据或保留缺口。canonical候选的采用必须由模型选择准确key，不能靠名称替换。原目标自身引文、实际PATCH来源及所有保留连接仍分别核验。

## 耗时与内存实物

| 操作 | 总耗时 | 模型部分 | 内存与判定 |
| --- | ---: | ---: | --- |
| 第一采购最后一次准备／执行 | 2708.58／4485.72秒 | 23.748秒 | 执行maxRSS 8,529,879,040B；footprint 13,904,678,912B；语义未采用 |
| 第二采购最后一次准备／执行 | 1776.13／3861.61秒 | 24.519秒 | 执行maxRSS 7,267,131,392B；footprint 13,910,474,752B；合同及引文有错 |
| 财务start1 | 3696.45秒后中断 | 0调用 | maxRSS 8,862,777,344B；footprint 13,836,021,760B |
| 财务start3 | 1167.09秒，配置失败 | 0调用 | maxRSS 8,829,845,504B；footprint 13,797,367,808B |
| 财务诊断probe | 1223.64秒，同一失败 | 0调用 | 定位到旧对象source review；maxRSS 8,776,196,096B |
| 财务新菜单start4 | 148.79秒，用户暂停 | 0调用 | 未完成准备，不能用于前后性能比较 |

RSS、footprint、堆用量和系统swap是不同指标。起始读取约209.55MB目录、217.60MB来源图及约325MB导航／任务清单，多轮解析、规范编码、校验和副本会远超序列化文件大小；它们不是一次给模型的上下文。新采购实际输入约0.80—0.83MB，Schema约0.054—0.063MB。

两处重复读取已缩减，计数夹具单次读取7→4；该结果不能替代完整流程性能。上述失败或中断操作也不能与成功全流程比较后宣称改善。性能仍开放，后续须比较同一输入、JDK、堆设置和完整操作；不通过减少核验换速度。

## 坑、处理方法及后续生产模块

路径均相对`src/main/java/org/sourceanalysis/app/`。优先级是恢复前必须明确的依赖顺序，不是本次继续实施授权。

| 问题／陷阱 | 本次处理与当前边界 | 后续位置与验证 |
| --- | --- | --- |
| 旧菜单中无关坏引文阻断新阅读 | 私有准备器收窄可选菜单；正式校验不放宽；尚未走完真实准备 | `analysis/knowledge/OntologyRecordCorrectionLoop`、`OntologyRefinementOverlay`、`adapter/cli/OntologyConfiguredRuntime`：若迁入自动选材，应区分候选来源可用性与实际选中依赖；必需坏依赖仍拒绝 |
| CRLF／LF导致准确含义的引文拒绝 | 已诊断3处，不改旧raw | `OntologyRefinementMaterial`、`OntologySourceSupport`、`OntologyResultValidator`：有限换行映射须保物理范围、摘要和唯一性，禁止任意去空白或拼接 |
| 补整页后仍标FUNCTION，模型错读头部 | 已记录真实采购unit-117为312字符Vue开头；未改冻结输入 | `OntologySourceSupport`及其hydrator／material消费者：角色按真实单元，原方法只作上下文；签发完整、可区分的方法／条件单元 |
| 有效引用不代表语义成立 | 两采购末轮均保持不采用且封顶 | `OntologyRequestFactory`／`OntologyUseWireContract`／`OntologyResultValidator`及具名语义审阅：检查所选单元能支持字段、动作和条件，不能用存在性代替 |
| 早门先隔离，后续根因未见于旧issue | 已复核实际raw与来源；不改历史状态 | Overlay记录级诊断与候选准备：区分早门原因和新发现，不误报“证据已通过” |
| 多目标累计抹掉先前正确结果／混接同scope原答 | 双目标及异原v8反例通过 | Reader、Publisher、`PersistedOntologyRunExecutor`、`OntologyRefinementExecutionContext`：真实四目标累计尚待；每层原v8锚和前像必须保留 |
| 格式失败不能续跑／重试额度重置 | invalid-JSON正式模拟次轮和三次门通过 | `ConfiguredByTargetCorrectionVerifier`、Loop、`PrivateModelJobResultStore`：NOT_AVAILABLE无raw字节仍关闭，未知STARTED不得重发；已采用后改变前像的同目标下一轮仍需另定协议 |
| 旧新版本并发迁移账本 | 本轮受控无旧派发并发；不宣称通用保证 | Runtime／PrivateStore：若恢复旧版并行派发，须先有共同fence／准入核验；禁止靠改run或policy取新额度 |
| 重复整库载入、校验、编码 | 两处父复用及两处浅复制已直接验证；整体未解决 | `OntologyArtifactReader`、`OntologyRefinementInput`、`OntologyCatalogPublisher`、Runtime、Executor、`AtomicCanonicalPublicationEngine`：先记录调用次数、live对象和分段耗时，薄修真实热点，不建新存储框架 |
| 公共错误过粗，重复花20分钟才能定位 | 私有observer暴露准确栈；不向公开输出泄漏源码／路径 | CLI／Runtime：后续可增加安全问题码和私有诊断引用，不能公开认证秘密；不能把debug wrapper说成业务成功 |
| 本地账户库启动失败误作模型能力或容量 | 893字节stderr已保存，计次；改在授权host环境启动 | Provider配置／启动器：保留实际命令和环境绑定，不能自动换模型／API key |
| `max_output_tokens`一概解释成上下文超限 | 本轮不以错误字符串推断容量；保存请求、Schema及原始失败 | Provider／RequestFactory：后续按真实服务响应和格式诊断，不为一个泛化错误重做整批证据 |
| Schema编号、JSON数字表示误拒绝 | IntNode／LongNode语义等价使用现有canonical字节比较；改值仍拒 | Material／Validator／Reader：保留对应反例；不依赖普通JsonNode表示完全相等 |
| HTML详情和公开键宣称超出实际消费 | v10 admission／coverage查询已接；最终HTML未生成 | `OntologyCatalogRenderer`、`OntologyFreshCandidateView`、Reader、CLI artifact：核DETAIL_LINE到所属单据的真实数据通路及queryableKeys；保持指定v6模板 |
| 测试夹具错误混作生产缺陷 | 修过角色反例、错误兄弟选择、无效预算、异常消息预期等 | 测试归属见验证清单；0 tests、失败编译后旧class运行不能算通过；重型验证串行 |
| 多级classpath可能遮蔽新class | 保存不可变build2及完整classpath，运行中不热替换 | 恢复前核来源SHA、class覆盖顺序及最近定向编译，不能只看main-sources.args；不要求为此跑全仓套件 |
| 估时把未贯通开发算成少量阅读 | 明确撤回4小时／6—11小时等完成承诺 | 后续进度按真实“已回答／已采用／已发布／已重开／已绘图”分开；未知机制工时不摊成固定四步，不用测试数代替业务进度 |

## 验证清单与真实回答的区别

详见[验证交接](evidence-ontology-fresh-remediation-verification-20261030.md)。关键结果：EFFECTIVE、ISOLATED及双目标累计的正式模拟链路通过；output-bound／history两项通过；invalid-JSON次轮正式selector为1／0／0（67.32秒）；稳定账本的下一轮、未知终态、第四次拒绝均有准确报告。早先ledger报告3项中1个错误断言由后续单项GREEN闭合。

没有跑全仓或整个模块测试。模拟Provider证明接线，不证明Luna答案正确；完整source review证明定位，不证明业务含义；发布WITHHELD不等于正式语义准入。当前最后一个用户请求只有收口记录，没有授权继续额外修复或补读。

## 保存位置及未来恢复顺序

私有工作区：`.workspace/fresh-recognition-thin-remediation-20261029/`。原真实运行：`.workspace/business-view-live-e2e-20261028/`。不删除任一工作区、原journal、请求、schema、raw、诊断、manifest或冻结构建。

关键索引：

- `receipts/requested-pause-preservation.json`：停止、共享预算、原969文件和旧HTML守恒。
- `reports/production-change-inventory-at-pause.json`：代码逐文件前后摘要；`receipts/source-baseline.json`为起始摘要。
- `live-protected-v18-build2/`及其freeze receipt：当前真实准备采用的不可变class／资源／classpath。
- `receipts/protected-reading-evidence/`：两个原BUILD的完整真实阅读证据；`prepared-protected/`保存原策略；`prepared-source-eligible-protected/`保存只收窄菜单的未完成准备。
- `reports/protected-finance-object-source-diagnostics2.jsonl`及`source-eligibility-*-target.jsonl`：5处旧对象引文和4个原目标的实际定位结果。
- `reports/live-protected-finance-start*.out/.err`与launch receipts：每次成功／失败／中断的真实命令、耗时和内存；相对config路径那次0.06秒参数错误不是性能样本。
- `receipts/native-feedback-4ccd-actual-result.json`、`native-feedback-4ccd-evidence-menu-review.json`及原journal：采购原答和具体未采用原因；不存在第四次额度。
- 旧图：`.workspace/business-view-live-e2e-20261028/share/业务本体全景-真实Luna端到端-20261028.html`，保持原样。

只有用户重新授权继续后：先核现场、构建及稳定账本；再验证已准备的收窄菜单，而不是重跑395；一个目标真实通过后正式发布、独立重开并核原答／兄弟守恒；再处理独立库存目标；最后从累计正式结果导出v6 HTML。任一目标无合格结果就保留明确缺口，不手工代填、不无限修、不把未采用回答包装成业务成功。若仍是机制错误，先报告具体阻断及必要改动范围，不再次给无证据的几小时完成保证。
