# Java 17 默认构建与全链验收

本计划承接[第二轮精读实施计划](second-reading-precise-identification-implementation.md)、[固定构建验收计划](source-analysis-runtime-selection-implementation.md)和[从源码端到端计划](source-to-final-real-e2e-implementation.md)。覆盖 `ontology-from-source` 的本体识别、Activity 与业务过程两条生产链。运行范围由新采集结果产生。历史运维状态及旧报告只读。

| 关口 | 实际输入、实施与输出 | 通过证据 | 预计时间 |
| --- | --- | --- | --- |
| A1 旧流程兼容 | 原默认与已验收 JAR 对同一批旧首轮、精读、Activity 和历史报告使用正式 CLI | 两套构建均按原合同打开历史结果，核对具体产物字节或报告摘要。拒绝不属于旧构建的较新合同不计为回归 | 约 5–15 分钟机器时间 |
| A2 可回退地切换 | 保留旧 JAR、原声明及依赖清单。用已验收构建的声明安装器将同一 JAR 注册为默认，保持固定模板摘要 | 默认与已验收 JAR 摘要相同；显式回退声明仍能启动原构建，回退前后均验证字节 | 约 5 分钟 |
| A3 U110 默认入口 | 去掉构建选择覆盖，以原 U110 选择生成聚焦计划，使用默认构建实际请求组装器准备首读和盲读，在新 JVM 读取原目录与来源 | 计划、两角色各自的输入、提示、Schema、任务身份及目录和来源映射逐字一致。原答、出处与账本摘要守恒，新增派发 0，业务值 `NOT_APPLIED` | 约 5–15 分钟机器时间 |
| B1 同源技术材料接入 Activity/Process | Activity 接收准确新 Step05 材料 run，由 `CodeReadingMaterialReader` 认证材料、上游及源版本。Process 从同一材料与准确 Activity run 读取 | 合法的新多 run 技术产物能驱动 Activity/Process；错源、无效回执、覆盖不全被区别报告。旧 M10 与保存 state 继续使用原路径 | 预计 3–5 有效小时 |
| B2 统一 Fast 调用与实际派发预算 | 在现有配置、Provider 及账本建立两条分支共用的本次限额。程序保留申请模型、档位、真实结果、失败／未知及保存来源 | 发出的 Terra fast 调用记录可核；模拟活动、流程、本体一起扣同一新额并受 6 个槽约束，明确拒绝错源、重复、无配额与未授权降档；历史配置兼容 | 预计 3–6 有效小时 |
| B3 第二层范围及 Skill 交接 | 从当前已认证首轮检查点生成全记录核对计划。用途级遗漏用现有独立精读计划，对所有本次选中用途正式保存两份答复。Skill 只传 CLI 返回的准确编号 | 真实消费者模拟运行均可独立重开。两层、两条产品分支通过同一份新构建声明；固定模板资源原字节匹配。旧选择生成的聚焦计划字节不变 | 预计 3–5 有效小时 |
| C1 新源码与真实可达性 | 新目录及账本。正式 CLI 冻结源码、同源 Maven 依赖导出、前端与 Java、持久化和两个 Step05 产物。执行一次真实最小 Terra fast 调用控制 | 所有技术消费者读取本批正式产物，真实模型和 fast 档位可用，记录准备和可达性结果 | 暂估 1.5–3 小时墙钟。上次同源正式采集实际耗时 5,466 秒，本次仍须实测 |
| C2 两条新业务链 | 活动与过程、首轮 LOCAL 与联合 R/C/B、二层已有记录核对、用途级遗漏定向双读。只执行实际生成成员 | 完成或逐范围有准确失败、缺证、未执行处置。保存实际请求、原答、独立意见及来源，覆盖不足不伪造成功 | 首批完成后按各类实际耗时、依赖与余额估算，暂以小时计 |
| C3 独立重开与正确目标对照 | 新 JVM 读取两条业务链、原始结果和出处；本体沿固定模板正式导出，过程查询正式产物。用同一份索引登记普通二轮结果和独立遗漏候选 | 官方查询、发布值、来源和调用账本一致。逐项说明业务观察以及失败根因，旧原答和有效结论保留 | 预计 1–3 有效小时 |

Phase A 使用 Java 17、原正式材料和只读消费者，不改生产代码，也不调用模型。原安装可通过独立的同目录回退声明启动。只有 Phase A 已通过，才进入本计划授权的新生产接线和后续全链运行。Phase B 如需要新的构建，单独固定声明用于 Phase C，默认已验收 U110 构建仍由其本地声明拥有。

## 默认构建验收

A1–A3 已通过。两套构建分别重开同一批真实历史首轮任务、U110、U111、Activity、过程知识和 Step08 报告，六组输出全部逐字节一致。部分历史观察配置引用的 JDT 1.56 已不在本机。隔离副本只换用现存 JDT 安装来完成 CLI 配置加载，对 Activity 和过程知识选择产物回执声明的原策略注册表。读取不启动 JDT 或 Provider，保存的旧配置、策略和产物没有修改。[旧件主核验](../../.workspace/java17-default-and-full-e2e.eRdtZW/compatibility.json) · [首轮及过程知识补核](../../.workspace/java17-default-and-full-e2e.eRdtZW/compatibility-extra.json)

默认声明选择已验收 JAR `a6b7e010…`，固定模板和依赖摘要与切换前一致。旧声明 `f4a4592f…` 字节保存在 `target/source-analysis-rollback-before-u110.properties`，已用 Java 17 正式入口显式启动原构建。回退时可将 `SOURCE_ANALYSIS_RUNTIME_DECLARATION` 指向该文件，并以该文件摘要固定 `SOURCE_ANALYSIS_EXPECTED_RUNTIME_SHA256`，保留正确 `SOURCE_ANALYSIS_JAVA_HOME`。

使用无构建覆盖的正常启动入口重新生成了真实 U110 聚焦计划，首读与盲读的输入、提示、Schema 及各自任务标识全部与正式原件逐字节相同。独立进程读取的目录和来源映射也与正式原件一致，3,493 个受保护文件保持。保留独立候选 `NOT_APPLIED`，新增 Provider 派发、正式业务发布均为 0。[本地默认声明](../../target/source-analysis-runtime.properties) · [回退声明](../../target/source-analysis-rollback-before-u110.properties) · [正式验证回执](../../.workspace/java17-default-and-full-e2e.eRdtZW/verification.json)

## 接线及验证责任

- `SourceAnalysisCli`、`SourceAnalysisExecution` 和现有材料 Reader 接入新 Step05 直接路径。以同源但不同正式运行拥有者作为合法正例。异源、错步骤、未完成活动覆盖是应拒绝的反例。旧已保存状态按拥有者原路径读取。
- `RepositoryRunConfiguration`、`SourceAnalysisExecution` 及现有 Codex Provider 接入当前 Activity/Process 的显式 `fast` 与项目读取账本。`OntologyConfiguredRuntime` 只登记确有必要的本轮并发选择、可验证账本引用和计划选项。当前本体派发已有账本扣费，公共边界补接时防止二次扣费。以实际请求和实际记账为验收依据。
- read-only 计划生成器为现有记录核对生成同源父引用。用途级已有结果空、具体遗漏证据和焦点继续由现有单用途机制处理，按准确 LOCAL 任务去重。两份模型请求独立。保存意见、新候选、拒绝和覆盖，保持原来不同产物身份。
- 生成的新全记录计划显式选用现行 `ordinaryInputRepresentation=saved-model-with-native-record-refs`。既有计划省略此字段时继续按它原有的展开合同读取。通过实际 Provider 请求核对原编号和记录的对应仍在、紧凑材料未还原为整包重复正文。此项沿用[既有 Skill 合同](../../skills/source-analysis/references/ontology-analysis.md#existing-record-all-record-review-and-fixed-exports)。
- `SourceAnalysisCliCapabilities`、`skills/source-analysis/` 及各产物所有者文档与实际可达入口一起更新。优先用直接契约测试，一次只跑一批重型命令。禁止借此增加业务公式、指定身份、角色或关系判断的专用程序规则。

### 两条分支共用账本的认证规则

本体的预算身份包含本体程序生成的入口集合。Activity 材料的覆盖来自技术索引，包含没有进入本体页面用途的入口与未采集处置。实际旧本体账本有 17 个入口，均在同源技术索引的 339 个入口中。旧 Activity 验收读取的是另一批 326 个覆盖记录，只能说明 Activity 的覆盖口径，不能把两个数量当成本次将生成的范围。要求两个业务集合逐项相等会拒绝合法共用预算。

两条分支应重开同一准确 journal、cohort、来源摘要、原账本登记的本体范围及已保存限额。本体继续核对本体范围。Activity 和 Process 则分别从各自已认证的材料拥有者、检查点和同一 `SelectedSourceBasis` 核对任务来源。正例应包含两份不同覆盖集合，反例应拒绝材料拥有者、source basis、journal 或已存限额不符。入口差异本身无需重组材料或另发预算。

本次 2,000 次及 6 并发应由指定批次的授权／冻结限额约束。原普通首轮初始化 `min(8, maxStarts)` 在 2,000 次时会产生 8 槽，必须让本批首轮正式初始化使用显式授权的 6 槽，再交真实执行路径复用。配置校验只检查运行参数满足已核账本，不把 2,000 或 6 固化成框架对所有任务的规则。保留历史冻结限额及原派发识别。 [只读诊断及代码位点](../../.workspace/java17-default-and-full-e2e.eRdtZW/shared-budget-diagnostic-result.md)

## 全链范围及评价标准

本体独立验收以正式本体结果为终点。从新的原始 Java 和前端源码输入执行 `prepare-source`、前端和 Java 采集、MyBatis／SQL 分析以及 `entry-evidence` 整理。使用程序生成的 `frontend-registered` 范围执行首轮 LOCAL 与联合关系、计算、业务绑定，再执行二轮全记录精读与独立核对。按正式遗漏入口保留新范围实际可生成的候选。活动和业务流程各有独立输入输出，对本体发布没有数据前置关系。此处范围的完成性与全局任务清单的覆盖分开报告。

开跑前用已通过实验原件对照实际出站材料、提示和 Schema，再用正式 CLI 模拟派发核实接线和固定模板。随后固定同一 Java 17 JAR、依赖和声明，从源码正式重新执行，所有真实模型角色使用 GPT-6.1 Terra／high／Fast。代码、构建和模型合同在正式验收过程中保持固定。新 JVM 独立读取目录、覆盖、来源映射和固定视图，并保留未通过的真实检查或未决业务结论。 [本体独立运行入口](../../.workspace/activity-process-real-continuation/from-zero-acceptance/README.md)

最新本体重跑的开跑验证已通过。旧正式构建在同一延迟夹具上复现前端超时，新正式构建采用 30 秒等待并成功保留相同来源。与已验收构建相比，615 份本体相关类、提示、资源和公开 CLI 内容逐字节一致，用两份实际实验捕获和模拟 Provider 验证首轮交接、独立二轮及固定模板。15 项定向检查全部通过，旧安装默认声明和依赖列表保持。独立重跑使用新目录，不用任何旧分析输出或模型答复。 [失败重现](../../.workspace/activity-process-real-continuation/resume-next/ontology-frontend-window.XJ5YoznY/red-existing-build.log) · [开跑前定向检查](../../.workspace/activity-process-real-continuation/resume-next/ontology-frontend-window.XJ5YoznY/green-source-ontology-tests-absolute.log) · [本体资源对照](../../.workspace/activity-process-real-continuation/resume-next/ontology-frontend-window.XJ5YoznY/installed-ontology-engine-comparison.json) · [新运行目录](../../.workspace/ontology-source-to-final-fast-20261128T233341Z/)

一份新固定源码、两个材料产物、一个新账本。先准确绑定实际生成范围，再限 2,000 次物理启动和最多 6 并发。各生产角色的真实派发、项目内可达性和诊断控制都扣同一总额；实际失败也计入，未知进程保留占用。调试用 GPT-6.2 Sol，编码用 GPT-6.1 Sol，业务阅读及盲核对用 GPT-6.1 Terra。原 C1/C2 调用使用 Fast，用户要求恢复后的新调用统一使用正常档。真实业务调用的推理配置为 `high`，单次时限 60 分钟。账号可达性和实际档位由各批回执证明。已保存真实回答可按原身份重开。补读不会隐式切档或重发既有语义错答。

冻结源码，重新采集前端、Java、MyBatis／SQL，再组装两个产物。客户构建只执行具名的离线依赖导出与 effective POM，不执行其编译、测试、打包。模型阶段从新材料读取。正式保存结束后，用新进程重开并导出 JSON、覆盖、Markdown 及既定模板 HTML。整个业务执行固定一个新构建和 Java 17、4GiB 堆。先用结果与源码评估正确性，再导出，浏览器不参与。

直接对照目标是采购 U110 的 `linkNumber`、明细 `linkId`、`unitId` 赋值与数量价格边界，U111 的 `linkApply` 与写入条件，财务金额计算、库存头／明细／商品及数量、销售退货与出库边界，并以实际 Activity／过程证据核同一业务触发、条件和结果。只有新材料含准确用途与足够源码时才作业务结论。输入、原答、正式字段和冻结源码连同列证，分别说明工程连通、覆盖及是否符合目标。读取超限、运行失败、材料缺失、模型漏答分开记录。保留旧四修复、三对采用、七条事实和全部原始依据，新增二层候选保持未采用。

## 生产接线验收与实跑状态

### 11 月 28 日本体独立重跑

从源码准备到最终运行回执耗时 **2 小时 5 分 23 秒**，本地时间 20:03 至 22:09。整趟使用同一正式 Java 17 JAR `2ec7a806…`。前端、Java、MyBatis／SQL 和入口证据均为本轮生成。Java 采集耗时 85 分 20 秒，339 个入口中 338 个完成。`GET /role/allList` 的 JDT 定位失败保留在回执，未进入本次 17 个页面关联后端入口的冻结范围。实际完成 40 个 LOCAL、16 个关系、17 个计算和 3 个业务绑定任务。二轮 76 组均有首读及独立盲核对，账本的 228 次启动均可按实际原答逐条核对。新 JVM 成功获取五份产物，目录、覆盖与来源逐字节符合正式发布，HTML 静态模板与固定构建逐字节相同，重开新增启动为 0。 [技术回执](../../.workspace/ontology-source-to-final-fast-20261128T233341Z/technical-runs.json) · [正式验收和命令计量](../../.workspace/ontology-source-to-final-fast-20261128T233341Z/acceptance-formal-ontology.json) · [Fast 调用账本对照](../../.workspace/ontology-source-to-final-fast-20261128T233341Z/acceptance-fast-ledger.json)

一键无人值守验收保留未通过。启动器先因比较旧清单的文件系统设备编号拒绝本次新清单。逐项核证 719 份源码正文、路径、摘要及物理位置，只发现设备编号变化，随后使用本轮正式摘要续接。结尾启动器又要求普通阅读具有专项阅读才写入的独立 Provider 日志，故外层保留 `INCOMPLETE`。正式 CLI 的所有已执行命令返回 0，已按普通阅读保存的实际原答、模型身份、两份独立输入及精确账本事件核验。后续修正外层时应保持两种阅读各自的证明合同，源码比较应区分真实正文变化和设备编号变化。 [原启动器结果](../../.workspace/ontology-source-to-final-fast-20261128T233341Z/ontology-release.json) · [源码逐文件核对](../../.workspace/ontology-source-to-final-fast-20261128T233341Z/source-handoff-equivalence.json) · [同构建续接](../../.workspace/ontology-source-to-final-fast-20261128T233341Z/technical-handoff-continuation.json)

无人值守复验只修外层的两个判断。源码交接按受信基线比较规范化清单，仅排除系统分配的设备编号，保留 inode、路径、内容摘要和顺序，再绑定实际归档清单的原始摘要。收尾从正式保存的模型结果和原答重算物理调用键，逐项对齐启动、观察和完成事件，同时要求两份独立原答及五个真实 CLI 读取结果。普通任务缺少专项日志是合法正例，错档、无原答、未结算事件、错源和损坏文件是拒绝反例。先用 11 月 28 日的实际输入重验两个接点，再从原始源码在新目录运行同一条 Fast 命令，等待它自行输出五份正式产物并返回 0。单独重验已有业务结果不重新派发，也不替这次新运行验收。

业务主干按新旧实际输入和原答对照。新结果 896 条，旧 908 条。采购订单到来源销售订单的单头关系读出，财务客户和金额主干保持，库存待入库的明细到商品以及库存流水中的部分关系漏答。八个核对用途的正文集合、出处和提示一致，正文顺序和新运行引用编号有差异，无法用本次对照单独归因。两答共同支持 894 条，分歧 1 条，共同反证 1 条，状态均未自动采用，正式准入仍为 `WITHHELD`。 [业务对照](../../.workspace/ontology-source-to-final-fast-20261128T233341Z/business-comparison.md) · [正式本体 JSON](../../.workspace/ontology-source-to-final-fast-20261128T233341Z/exports/ontology.json) · [固定模板 HTML](../../.workspace/ontology-source-to-final-fast-20261128T233341Z/exports/ontology.html)

### 11 月 29 日一键复验通过

修复后的启动器在新目录从原始源码完整执行，自动交接技术产物并通过最终验收。整条命令从本地时间 11 月 28 日 22:42:53 跑到 11 月 29 日 01:00:20，耗时 **2 小时 17 分 27 秒**。启动器退出 0，正式回执为 `COMPLETE`。固定 Java 17 JAR 与启动时一致，命令中途没有人工续接。首轮 76 项和第二轮 76 组首读及盲核对合计 228 次真实 Fast 调用。新 JVM 重开五份正式产物，未新增派发。目录、覆盖与来源和发布物逐字节一致，固定模板静态字节均一致。 [一键命令日志](../../.workspace/ontology-unattended-fix-verification/live-20261129T021253Z/launcher.log) · [验收回执](../../.workspace/ontology-source-to-final-unattended-20261129T021253Z/ontology-release.json) · [正式重开核验](../../.workspace/ontology-source-to-final-unattended-20261129T021253Z/acceptance-formal-ontology.json)

范围仍为相同的 17 个后端入口。`GET /sequence/buildNumber` 的 JDT 定位超时处于选定范围及依赖之外。首轮有一条原答引文失配，原程序隔离该条后继续。新目录保存 901 条候选，898 条双答支持、3 条分歧，全部保留原候选状态。抽查确认库存「明细 → 商品」和请购单到自身明细的关系恢复，财务有一条关系方向与上轮不同。自动验收只确认工程链路，业务准入仍为 `WITHHELD`。 [技术回执](../../.workspace/ontology-source-to-final-unattended-20261129T021253Z/technical-runs.json) · [原答与正式值对照](../../.workspace/ontology-source-to-final-unattended-20261129T021253Z/acceptance-source-to-raw-comparison.json) · [最终 JSON](../../.workspace/ontology-source-to-final-unattended-20261129T021253Z/exports/ontology.json) · [固定模板 HTML](../../.workspace/ontology-source-to-final-unattended-20261129T021253Z/exports/ontology.html)

B1–B3 已通过定向工程验收。完整 Activity 经正式 Process 入口发布并从新 JVM 重开，未完成的 Activity 在派发前被拒绝。首轮 Fast 冻结并重开同一六槽预算。二轮生成、遗漏路由、既有单用途计划及固定模板出口均有直接用例。进一步核对了 A/P 原始答复、运行记录和实际预算事件的对应，以及全记录的紧凑材料和原地址交接。工程测试使用替身 Provider。四个旧配置测试用同一方法在已验收的 `a6b7e010…` 复现了相同失败，作为既有结果保留。标准 Maven 测试编译仍受既有测试源码错误影响，本次采用已核直接编译和定向 Surefire。 [工程接线与旧用例核对](../../progress/java17-b1-b3-engineering.md) · [追加定向验收](../../.workspace/java17-default-and-full-e2e.eRdtZW/two-gaps-verification.json)

首份真实运行固定 Java 17 JAR `c1cd1e12…` 和声明 `abb66689…`。源码冻结正式返回 `READY`，719 个文件中 686 个为已验证文本，0 个排除及未处理项。离线 Maven 两项目标实际退出为 0。代码采集在前端 helper 扫描阶段以 `FRONTEND_SYNTAX_TOOL_TIMEOUT` 结束，耗时 95.594 秒。保留失败 run 和全部实际材料，业务调用为 0。 [新源码冻结回执](../../.workspace/source-to-final-java17-terra-fast-20261122T173932Z/commands/01-source/stdout) · [固定声明](../../target/ontology-runtime/source-analysis-full-e2e-20261122T173932Z.properties) · [采集错误](../../.workspace/source-to-final-java17-terra-fast-20261122T173932Z/commands/05-collect-code/stderr)

对照探针从本次已冻结的源索引及正文重新构造 Java 工具的单条协议请求，逐个核定 307 份脚本内容的摘要。同一 Node 与 helper 有 13.179 秒及 8.786 秒的成功测量，输出均为 307 条文件处置、40 条请求及 261 条诊断。历史成功构建在此前采集中的相关 40 个前端类字节一致。本次真实失败证明 10 秒路径被触发，原进程耗时集中于哪个操作尚未测到。按最小方案，先在正式作业环境用完整数据验证当前 10 秒限制。该控件用时 6.49 秒并完整返回，现以原 JAR、原 R0 和已验证依赖执行一次新的正式 `collect-code`，保留先前 `FAILED` 运行。若正式再失败才重新考虑显式的 `frontend.syntaxTimeoutSeconds`，其默认及历史身份保留，范围、匹配及输出上限保持。 [同源 Node 实测](../../.workspace/java17-default-and-full-e2e.eRdtZW/node-syntax-control/result.json) · [只读诊断](../../.workspace/java17-default-and-full-e2e.eRdtZW/frontend-timeout-diagnostic-result.md) · [正式作业环境复核](../../.workspace/source-to-final-java17-terra-fast-20261122T173932Z/commands/05a-node-preflight/result.json)

原构建的正式重试已进入 339 个 Java 入口的导航。本次新冻结与 11 月 17 日从零运行的冻结清单逐字节一致，覆盖 719 个常规文件和 86 个目录。最终业务比较仍需按实际请求与交付正文对齐用途。已从本次冻结副本复核采购、请购写入、财务、库存和退货的对照点，供最终原答和保存值逐项核对。 [正式采集进度](../../.workspace/source-to-final-java17-terra-fast-20261122T173932Z/commands/05b-collect-code/stderr) · [冻结清单摘要](../../.workspace/source-to-final-java17-terra-fast-20261122T173932Z/acceptance-source-manifest-comparison.json) · [源码对照点](../../.workspace/source-to-final-java17-terra-fast-20261122T173932Z/acceptance-source-baseline.md)

新技术链已正式保存并重开。339 个 Java 入口全部完成，采集 5,796.486 秒、峰值 RSS 4,140,015,616 字节。持久化分析 37.511 秒，普通技术阅读材料 87.876 秒，入口证据 118.658 秒，两份材料均为 `READY`。 [技术阶段的全部运行引用](../../.workspace/source-to-final-java17-terra-fast-20261122T173932Z/technical-runs.json)

首个业务 `start` 在入队前退出码为 2，未写预算或派发。固定构建的原准备函数还原具体拒绝点为 `nodeToolPreparation` 缺 `SOURCE_ANALYSIS_FRONTEND_NODE`。运行编排原来只在技术子进程传递 Node。正式业务命令现在接收本轮技术阶段成功回执中相同的 Node 可执行路径，保留同一固定 JAR、同一材料及原失败回执。 [原拒绝回执](../../.workspace/source-to-final-java17-terra-fast-20261122T173932Z/commands/22-local-start/stderr) · [直接异常链](../../.workspace/java17-default-and-full-e2e.eRdtZW/exact-fresh-prepare.stderr)

C1 已通过。同一 JAR 接收已核 Node 声明后实际入队成功。真实 GPT-6.1 Terra High Fast 控制返回 `{"ready":true}`，实际调用 5.306 秒，实发参数、输入与 Schema 摘要、原答、运行终态和同一账本相符。账本为 2,000 次、六槽，控制消耗一次。首轮从 17 个入口生成 76 个任务，含 LOCAL 40、REFERENCE 16、COMPUTATION 17、BUSINESS_BINDING 3。其他两层与 Activity／Process 范围按各自正式产物生成。 [首轮入队](../../.workspace/source-to-final-java17-terra-fast-20261122T173932Z/commands/22b-local-start-with-node/stdout) · [控制实际请求](../../.workspace/source-to-final-java17-terra-fast-20261122T173932Z/fast-routing-control/request.json) · [控制原答](../../.workspace/source-to-final-java17-terra-fast-20261122T173932Z/fast-routing-control/raw.json) · [控制终态](../../.workspace/source-to-final-java17-terra-fast-20261122T173932Z/fast-routing-control/outcome.json) · [共享账本](../../.workspace/source-to-final-java17-terra-fast-20261122T173932Z/fast-routing-control/ledger.json)

C2 的本体分支已完成真实调用和保存。LOCAL 实际获取 40 份非空原答并保存正式检查点，执行 232.098 秒，峰值 RSS 2,789,482,496 字节。联合阶段 36 份原答全部取得并保存，执行 315.106 秒，峰值 RSS 4,241,575,936 字节。36 条运行结果均成功，计算任务之一把 `and dh.organ_id=s.id` 填作连续原文，实发正文没有该片段。隔离的维度及原答同时保留，联合目录 `CONTRACT_INVALID`、准入 `WITHHELD`，其他记录按原校验。二轮正式准备生成 76 组全记录核对。两个采购缺口另做定向候选，客户期末应收公式已有本轮联合计算记录。 [LOCAL 正式结果](../../.workspace/source-to-final-java17-terra-fast-20261122T173932Z/commands/25-local-execute/stdout) · [联合正式结果](../../.workspace/source-to-final-java17-terra-fast-20261122T173932Z/commands/27-joint-execute/stdout) · [首轮实发和原答对应](../../.workspace/source-to-final-java17-terra-fast-20261122T173932Z/acceptance-first-layer-evidence.json) · [二轮全记录计划](../../.workspace/source-to-final-java17-terra-fast-20261122T173932Z/all-record-plan.json)

全记录二轮保存 76 对、152 份新原答，执行 635.475 秒，峰值 RSS 3,472,850,944 字节。两角色实际输入除独立任务编号外一致，提示一致，原编号映射保留。908 个既有记录意见中有 7 组分歧、2 组共同未知和 2 组共同反证，全部 `NOT_APPLIED`。正式 CLI 新进程重开目录、覆盖、来源映射，取得同字节输出。固定内外 HTML 模板的非数据字节一致，来源与目录相符。 [真实双答核验](../../.workspace/source-to-final-java17-terra-fast-20261122T173932Z/acceptance-ordinary-pairs.json) · [正式目录和模板核验](../../.workspace/source-to-final-java17-terra-fast-20261122T173932Z/acceptance-formal-ontology.json) · [新旧八个用途的原答与材料对照](../../.workspace/source-to-final-java17-terra-fast-20261122T173932Z/acceptance-source-to-raw-comparison.json)

采购定向双读共新增四次 Terra Fast 启动。两组的计划、正式保存、目录／覆盖／来源映射新 JVM 重开均通过。每组两次实际出站的输入、提示和 Schema 完全相同，答复分别保留为未采用候选。请购来源一组补齐四个真实端点、`linkApply` 与 `link_id` 和 Mapper 写入条件；销售来源一组仍有明细端点错误或缺失，且未重现历史聚焦答复读出的 `UnitId` 装配缺口。 [定向实发与原答](../../.workspace/source-to-final-java17-terra-fast-20261122T173932Z/targeted-acceptance-capture-audit.json) · [业务和旧版对照](../../.workspace/source-to-final-java17-terra-fast-20261122T173932Z/business-comparison.md)

Activity 原固定构建实际运行 1,679.597 秒，49 包中 10 包完成，339 个入口中 76 个完成，259 条已审活动已正式保存并逐字节导出。662 次物理启动中 660 次有非空输出，另两次 REVIEW 报 `max_output_tokens` 且响应为零字节。已有直接证据的程序故障涉及 15 包。13 包的 `READING_PLAN` 未交完整材料已有的入口键、方法键和触发对应。另两包在最终目录状态加入时越过 128,000 字节上限。定向反例在原构建失败，修复后 38 项检查通过。新的固定构建只变更 `ActivityReadingCoordinator` 及内嵌类，原构建和默认回退仍可重开历史。 [真实输出与故障](../../.workspace/source-to-final-java17-terra-fast-20261122T173932Z/acceptance-activity-original.json) · [代码与正式构建比对](../../.workspace/java17-default-and-full-e2e.eRdtZW/activity-entry-installed-diff.json) · [详细设计](../modules/activity-explanation/large-material-reading.md#独立选材请求的入口键对应表)

同一账本下的单包复验先通过原覆盖字节重开，正式续接读取在派发前发现一项跨切片覆盖矛盾。四个切片的已审活动引用同一入口，另一个切片记为未解释，原覆盖聚合将四个活动 ID 清空。目标包属于另一范围。覆盖聚合和类型化读取已修正，44 项直接用例通过，旧无派发拒绝回执保留。后继构建从原目录读取该入口的四条互反引用并保留原未解释记录。新批固定构建与原运行及默认构建分开。 [实物反例](../../.workspace/source-to-final-java17-terra-fast-20261122T173932Z/activity-typed-reopen-mismatch.json) · [定向检查](../../.workspace/java17-default-and-full-e2e.eRdtZW/activity-partial-checkpoint-green.log) · [多切片读写合同](../modules/activity-explanation/large-material-reading.md#多切片覆盖与正式续接)

后继单包实际执行 326.260 秒。四次计划均交付 12 条入口对应，包含 `E1 → M107 → DELETE /tenant/deleteBatch`，最终请求完整字节分别为 125,384 和 125,899，均在原上限内。12 个切片分别取得真实草稿和核对，新增 12 条活动，原 259 条逐值保持，其他 48 个包的覆盖逐值保持。历史入口的四个反向引用恢复，仍保留未解释记录。选中包的计划仍有 `READING_NOT_FINISHED`，所以仍是 10 个完整包和 39 个不完整包。正式 Process CLI 在 40.447 秒返回 `PROCESS_DISCOVERY_PARTIAL_ACTIVITY_INPUT`，零新启动。项目同一账本 923 次全部终态，余 1,077 次，最高六槽。 [实发输入与独立重开](../../.workspace/source-to-final-java17-terra-fast-20261122T173932Z/activity-corrected-capture-audit.json) · [续接和 Process 准入](../../.workspace/source-to-final-java17-terra-fast-20261122T173932Z/activity-mixed-coverage-followup.json)

独立新 JVM 使用同一正式 CLI 从后继完整检查点恢复 49 个包的类型化覆盖。故意选择此前完整且不在失败范围的包，程序在读取和范围推导后返回准确的 `ACTIVITY_RETRY_PACKET_NOT_FAILED`，耗时 43.334 秒，新增运行记录及 Provider 启动均为 0。第一次探针缺少该配置明确声明的 `ONTOLOGY_CODEX_HOME` 环境，保留其零调用拒绝回执。该门独立于字节导出，验证包含兼容恢复行的新检查点能进入真实续接消费者。 [类型化重开回执](../../.workspace/source-to-final-java17-terra-fast-20261122T173932Z/commands/72-activity-full-typed-reopen-zero-dispatch/result.json)

**当前整体验收 A1–A3、B1–B3、C1 通过，共 7／9。** C2 已有本体和部分 Activity 正式结果，Process 仍缺完整 Activity。C3 的本体正式查询、固定模板和 Activity 独立重开有据，Process 尚无新产物。现有 CLI 不指定包时会选择 41 包，其中 14 包有已定位程序故障，另外 27 包涉及阅读未完成、选材容量、明确未知或 Provider 失败等，含本次已修入口交接但仍有阅读缺口的目标包。批量继续会混入既有约束要求保留的终态及处理边界。继续前按正式覆盖和私有出处逐包确定可续接成员，核实选材范围、已有切片和剩余物理预算，再进入完整 Process 的真实运行和独立新进程验收。重新计算了 3,493 个历史文件摘要，并核实四修复、三对采用、七事实及两采购采用对应的旧正式发布。 [准确剩余范围和账本](../../.workspace/source-to-final-java17-terra-fast-20261122T173932Z/activity-process-residuals-current.json) · [历史完整清单](../../.workspace/java17-default-and-full-e2e.eRdtZW/protected-after-activity-followup.json) · [两个旧正式发布](../../.workspace/source-to-final-java17-terra-fast-20261122T173932Z/acceptance-protected-publications-baseline.json)

## 修复 REVIEW 输出格式后复跑 C2/C3

用户明确要求在修复后重跑 C2 两条真实业务链，以及 C3 正式发布、独立重开及对照。C1 已验收的两个材料拥有者仍是唯一输入，原 Store 和所有原答保持。单变量 Fast 复验新增两次，原 923 次终态账本追加到 925 次，2,000 次上限余 1,075 次。 [本次格式实测](../../.workspace/source-to-final-java17-terra-fast-20261122T173932Z/activity-output-format-control/verification.json) · [Activity 合同](../modules/activity-explanation/integration-contracts.md#review-的紧凑-json-输出)

定向验证后，以新正式固定构建读取原材料。新首轮、第二轮、Activity 及满足覆盖条件后的 Process 都使用新正式运行号，业务回答走真实 Terra High Fast，原 cohort、源范围及六槽保持。C1 固定的历史构建与本批运行固定构建各按实物核验。完整度以实际终态和覆盖判断。C3 用独立 JVM 读取新正式目录，与前批的范围、有效记录、失败、来源、固定模板及账本逐项比较。

**本轮状态为用户要求暂停。** 2026-11-22 18:38:59（Newfoundland）停止编排和 Activity JVM 的继续派发。首轮 76 份及二轮 76 对均已正式保存。Activity 已有 220 份成功 REVIEW，实际已保存结局未复现 `max_output_tokens`。共享账本为 1,718 个预留、1,715 个已观察、1,714 个终态，四个占用待结算，余 282 次可预留。Process 和 C3 尚未开始。运行记录本身仍为 `RUNNING`，暂停是进程层状态。明确恢复后继续核现有尝试，再决定该运行的结局。 [暂停交接](../../.workspace/source-to-final-java17-terra-fast-20261122T173932Z/c2-c3-activity-compact-review/pause-handoff.md) · [冻结时的运行和账本数据](../../.workspace/source-to-final-java17-terra-fast-20261122T173932Z/c2-c3-activity-compact-review/pause-handoff.json)

## 正常速度续接

用户要求继续且后续所有真实调用使用正常速度。旧 Fast 原答和运行身份继续作为历史证据。恢复时已核实暂停的 Activity 进程退出，原运行没有正式 Activity 检查点。私有阶段原答继续保存，原未结算的尝试保持占用。先完成可以独立重开的本体 C3。专项用途补读由现有计划明确冻结 `serviceTier=default`，共用原账本。

Activity 与 Process 的正常档接线沿用现有带观察的正常材料 Provider。新配置在原 provider 声明中明确写 `serviceTier: default`，与 Fast 一样核完整同源材料、共享账本以及路由和并发。历史声明省略该字段的路径和规范字节保持。验证从现有 CLI 同源材料用例证明正常档实际使用 `--disable fast_mode`、保存对应原答和账本证据、正式发布后由新进程重开。随后以正式覆盖、未结算的尝试与剩余额度判断真实 Activity/Process 的续接资格，分别记录工程通过和真实业务状态。

**C3 本体正式重开通过。** 五个独立 Java 17 CLI 命令输出本体、覆盖、来源映射、Markdown 和 HTML。前三份逐字节等于发布内容，HTML 的固定内外模板非数据部分逐字节匹配，来源与目录一致。878 条双读意见均保持 `NOT_APPLIED`，其中 862 条双方支持、5 条双方反证、11 条分歧。原批次 13,865 份保护文件完整复核一致。 [正式核验](../../.workspace/source-to-final-java17-terra-fast-20261122T173932Z/c2-c3-activity-compact-review/acceptance-formal-ontology.json) · [保护原件核验](../../.workspace/source-to-final-java17-terra-fast-20261122T173932Z/c2-c3-activity-compact-review/normal-resume-protection.json) · [本轮业务对照](../../.workspace/source-to-final-java17-terra-fast-20261122T173932Z/c2-c3-activity-compact-review/business-comparison.md)

**C2 两个采购用途的真实正常档补读与 C3 定向候选重开通过。** 两个用途各发生一次首读和一次盲读，提供的业务输入与 Schema 在每组内部均相同。四份实发回执证明 Terra high、`serviceTier=default`、`fastMode=false`，四份原答逐份核对后保持独立候选。两组均已发布并由新 JVM 重开目录、覆盖和来源映射。销售订单来源的明细方向更清楚，但本路径 `UnitId` 未赋值导致不换算这一事实两答仍未读清。请购来源两答均认出头与头、明细与明细的方向，以及编辑时 null 保留原值与空串写入的区别。独立的归属边仍未单列，缺字段的边界在原答对照中保留。账本增加四个已观察、已结束的预留，余 278 次，原四个未知保持。 [四次请求、原答和重开](../../.workspace/source-to-final-java17-terra-fast-20261122T173932Z/c2-c3-activity-compact-review/normal-focused-acceptance/summary.json) · [事实对照](../../.workspace/source-to-final-java17-terra-fast-20261122T173932Z/c2-c3-activity-compact-review/business-comparison.md#正常档定向精读)

**C2 Activity 与 Process 恢复门未闭合。** 退出的 Activity 留有 565 份已捕获的调用请求和 563 份成功终态，其中 220 份为 REVIEW。两份已捕获请求没有结束回执，连同另外两项保留账本占用。最新 run 没有正式 Activity 检查点，当前 CLI 需要原配置和排队状态才能执行指定 run，历史整包承接需要已有正式检查点。先前正式 Activity 只有 49 包中的 10 包完整，Process 已在派发前返回 `PROCESS_DISCOVERY_PARTIAL_ACTIVITY_INPUT`。现有混合续接门不接受一次默认重试所选的全部 41 包，只有其中 16 个逐包满足其已有所有权和范围条件。41 包相同范围历史实测 488 次，当前余 278 次。实测数用于判断重跑风险，准确续接费用取决于能认证的旧包。余下两项为认证中断产物并补足 Activity 覆盖，然后生成和独立重开真实 Process。 [最新私有回执及账本](../../.workspace/source-to-final-java17-terra-fast-20261122T173932Z/c2-c3-activity-compact-review/normal-resume-activity-audit.json) · [先前正式覆盖及 Process 回执](../../.workspace/source-to-final-java17-terra-fast-20261122T173932Z/activity-process-residuals-current.json)

正常档配置、共享预算、Activity／Process 纵切和历史 Fast 回归通过 27 项定向检查。纵切使用替身 Provider 并经正式 `bin/source-analysis` 进入已打包 Java 17 构建。正式声明器按合同拒绝了自定义打包目录，最终使用既有的 `target/ontology-runtime` 生成独立声明，原默认、原运行声明及依赖文件均核摘要保持。 [正常档构建声明](../../target/ontology-runtime/source-analysis-normal-continuation.properties) · [正式入口测试](../../.workspace/java17-default-and-full-e2e.eRdtZW/normal-activity-formal-test.log)

### Activity 零调用恢复与剩余执行条件

原 563 份成功 Provider 返回已与实发请求、Schema、原答和私有阶段记录对应。保存了合格阶段终态的有 560 份，包括 120 选材、221 草稿、219 核对。其余包含 1 份被原 Schema 拒绝的选材和 2 份未完成阶段结算的原答。在另外两个未结算尝试的原子进程目录找到了响应。实发输入及 Schema 摘要与 Provider 请求记录一致，响应文件与子进程标准输出一致。四份原答都用原 Step05 切片、原 Schema 和正式 Activity 校验器重验通过。原阶段终态与四个预算占用保持原值。 [563 份对账](../../.workspace/java17-default-and-full-e2e.eRdtZW/activity-saved-resume/received-stage-audit.log) · [子进程回执](../../.workspace/java17-default-and-full-e2e.eRdtZW/activity-saved-resume/unsettled-child-receipt.json) · [阶段重验](../../.workspace/java17-default-and-full-e2e.eRdtZW/activity-saved-resume/unsettled-validation.json)

首包通过原 Activity 执行器复核计划、10 对草稿与核对，并由原 Publisher 保存。独立的新 JVM 两项 CLI 导出与发布原件、回执摘要一致。第二包在旧正式目录内无已完成切片，可沿用现有承接逻辑累计发布 12 条活动，保留旧 271 条原值和其他 48 包逐值一致。累计结果 283 条，11 包完整、38 包未闭合。另两个新完整候选与旧局部计划的切片不同，首包的独立证明与旧正式值均保留。两个验证运行都保留整体覆盖未完成状态。 [两次正式发布与重开](../../.workspace/java17-default-and-full-e2e.eRdtZW/activity-saved-resume/verified-activity-publication.json)

38 包中 18 包有本次正式冻结计划，20 包没有走完本次选材。已冻结清单里的 5 个未启动切片，按原职责需 10 次草稿和核对。两份恢复的未结算草稿可作为正常档核对的来源，各需一次核对。12 个必需切片缺少可提交的材料，9 个选材计划仍未收尾，部分问题重叠。当前执行器的整体运行身份绑定档位，容量重核只重新解释已保存选择，无法把中断选材接着执行。因此 12 次是可逐项指明的后续请求，完整范围的总数仍要按实际剩余计划计算。后续真实派发只用正常档，四项保留占用后原六槽最多再并发两项，原总额余 278。 [按包余项与原预算](../../.workspace/java17-default-and-full-e2e.eRdtZW/activity-saved-resume/residual-before-orphan-validation.json)

Process 另有独立阻断。用刚独立重开的 283 条活动调用正式合并输入编码和容量校验，仅活动卡片和空分片占位就达 620,142 字节，上限为 256,000 字节。实际来源和分片结果会继续增加字节。现有流程会先派发分片，合并阶段才失败。继续前应在同一个 Process 所有者验证合并是否能直接使用跨分片判断必需字段和准确引用，并在首个分片前校验真实容量。Activity 侧先让原选材按冻结状态进到下一缺项，并以独立引用验证恢复的草稿与正常档核对。现阶段这两条仍待接线，真实派发为 0，C2／C3 的完整 Activity 和 Process 验收仍开放。 [真实卡片容量门](../../.workspace/java17-default-and-full-e2e.eRdtZW/activity-saved-resume/process-merge-lower-bound.json)

### 两处阻断的薄设计与验收计划

本节接续 C2／C3。以正式累计 Activity 的 283 条记录、49 包覆盖和原共享账本为基线。程序负责原件认证、材料组装、容量和引用核验、预算及保存，模型判断业务。验收顺序为 Activity 真实草稿的模拟续接、Process 的首片前容量门、两次正常档真实 REVIEW，最后重算续接差集。

#### Activity 按原切片只补核对

当前 `ActivityExplainer.explainMaterial` 总是先生成草稿，再把草稿放进 `actualDraft`，且要求两阶段具有同一运行身份。换到正常档后作业指纹变化，保存的草稿无法直接命中。最小方案是在同一个执行器增加一个带来源的核对入口，复用现有 REVIEW 组装、Schema、Provider 和来源校验。

| 真实样本 | 草稿认证与确切用途 | 复用现有组装得到的待发送 REVIEW |
| --- | --- | --- |
| `stock_movement_sources`，材料包 `6be50697…8d572a39`，原 DRAFT 占用 `2855521c…` | 已核 Provider 请求和完成回执。原答 4,114 B，SHA `d40eb446…`，覆盖 `E8` | 同一切片正文加实际草稿，`missingEntryKeys=[]`。正文 81,586 B，SHA `5ae98c79…`，Schema 2,422 B |
| `depot-head-list`，材料包 `8d6eb2ff…ed0e61ba`，原 DRAFT 占用 `6d1381f3…` | 原子进程 stdin、Schema 与保存请求摘要一致，原答与标准输出一致。原答 3,308 B，SHA `855c74ba…`，覆盖 `E1` | 同一切片正文加实际草稿，`missingEntryKeys=[]`。正文 81,246 B，SHA `9a0d1044…`，Schema 2,368 B |

两份草稿已用原 Activity 校验器重验。上表用现有组装规则离线重建，两个 REVIEW 正文均在 128,000 B 的输入门内。正式验收仍应从实际 Provider 入口捕获这两份请求并比较。第二份对应旧计划实际发出的切片，与旧正式目录的八个已核切片以及本包较大的最终切片均有不同输入。新核对仅改变所选切片的阶段处置，原八个切片、库存计划的未结束状态及其他容量缺口继续保留。 [原答和切片身份](../../.workspace/java17-default-and-full-e2e.eRdtZW/activity-saved-resume/unsettled-validation.json) · [子进程原件核对](../../.workspace/java17-default-and-full-e2e.eRdtZW/activity-saved-resume/unsettled-child-receipt.json)

1. 由现有 CLI 冻结准确原运行、共享账本、正式 Step05 和原选材回执、材料包、切片及其实际正文摘要、原 DRAFT 请求与 Schema、草稿原字节及对应证据。用现有 `reopenSaved` 重建原切片，按实际正文确认。相同切片名对应不同正文时保留各自身份。
2. 通过现有私有运行记录，把每个原切片的 REVIEW 绑定到一个固定目的 run，记录原草稿证据和正常档身份。重复执行从同一目标恢复。已有有效 REVIEW 时直接校验、保存或重开。已派发且缺终态时保留占用。来源漂移、重复目的 run 和无法唯一定位的切片均在 Provider 前拒绝。
3. 用历史身份认证草稿并组成原样 `actualDraft`，用 `serviceTier=default`、`fastMode=false` 的现有 Provider 只执行 REVIEW。新私有证据保存旧草稿来源和新 REVIEW，两份身份、输入和摘要分别归属。DRAFT 的 `STARTED` 与 `SUCCESS` 仍由原运行拥有。普通同一身份的成对路径沿用原规则。
4. 重开时按原来源重验草稿，核对实际 REVIEW 的 `actualDraft`、新阶段回执和正式结果。验证同时覆盖私有阶段溯源和独立 JVM 的公开查询。原 Publisher、公开格式和完整度规则继续使用。本次续接发布独立的部分结果，以原累计批次回执定位基线。旧切片和新切片都保留，各自按冻结正文寻址。其中 depot 的旧八个切片继续从旧正式基线读取，当前门不以片名覆盖或合并。正式累计阶段仍须按准确差集处理。

首批依次处理 `stock_movement_sources` 和 `depot-head-list`，每个最多一次物理启动，合计 **2 次 REVIEW，0 次 DRAFT，0 次重新选材**。确认尚无正常档 REVIEW 且材料摘要一致后才派发。其余 5 个未启动切片在材料和分工保持时需要 **另 10 次**。选材未闭合和缺材料切片按真实范围另算，重叠问题按同一切片和角色去重。两答重开后再用准确差集判断是否需要改 `ActivityReadingCoordinator` 的选材续接。本门复用它现有的计划读法。

#### Process 在首个分片前验证完整容量

现行 `discoverCatalog` 在 `discoverCatalogShards` 返回后才检查目录合并。283 条正式记录的原编码下界为 620,142 B，上限 256,000 B。补全实际来源组后，空分片答案的原卡片正文约 985 KB。后续 `materialSelectionInput` 还会给每个导航卡重复附来源组。仅重复来源组就约 365 KB。全局选材也要在首个真实分片前有明确容量处置。 [真实原编码拒绝](../../.workspace/java17-default-and-full-e2e.eRdtZW/activity-saved-resume/process-merge-lower-bound.json)

1. **保留完整材料，给合并一个紧凑索引。** 分片继续读取完整活动内容。全局合并卡保留每项的局部引用、原名称、原用途和原包分组位置，同时发送已核分片目录。在现有 `DefaultBusinessProcessDiscovery` 中按确定排序生成局部引用与正式 `activityId` 的双向表，关联原材料包、入口、切片和来源位置。只在业务领域成员、候选成员和活动处置等结构化字段转换引用。恢复正式地址后进入原解析、覆盖和取材，局部引用只用于模型往返。模型继续判断跨片候选和归类。同名不同活动及同组不同来源始终各自可追溯。
2. **在首片前算上所有分片答案和首答。** 对每片及全局合并准备两阶段的实际 Schema、提示和响应限额。设 `B` 为全局合并空结果数组的规范字节，`S` 为分片数，`L_i` 为每片允许进入合并的最大规范 REVIEW 字节，`D` 为合并草稿最大规范字节。合并 DRAFT 输入上界为 `B + sum(L_i) + S - 1`，REVIEW 再加草稿与字段包装 `D + 15`。各片也核自己的草稿预留。沿用每请求输出限额挡过大回复，按规范字节复核每份保存值并保留原答和失败。把这些字节、真实提示、Schema、Provider 开销、推理及输出预留交现有容量估算器，同时核 CLI 实际输入边界。任一必要请求超出可证明边界时，在首片前返回容量处置，分片预约为零。
3. **全局选材复用同一份对应。** 选材仍须覆盖原引用权限。先用已有结构归并重复的来源组，真实文件菜单和有作用的描述按现消费者保留。用完整文件菜单和有界目录答案计算选材的固定字节与动态预留。如果仍超限，应在首片前报告准确差额。严禁截去活动、凭名称合关系或删除真实来源来凑容量。

**283 条的离线测量。** 283 个局部引用均能恢复原活动和入口，核对了 35 个实际含活动的包和 4,214 次活动至原来源位置的对应。紧凑合并固定正文为 **62,470 B**。按活动局部引用复算合并 Schema 为 **7,559 B**。用实际材料试算，6 片分别为 52、56、51、52、49、23 条。按每片输出预算 13,000 B、合并输出预算 32,000 B，合并 DRAFT／REVIEW 正文上界分别为 **140,475／172,490 B**，现配置的合并 REVIEW 保守估算为 **245,982**，最大片 REVIEW 估算为 **255,521**。最小结构完整的合并答复为 17,545 B。这些数字只证明离线容量有一组可行配置，生产容量门按实际出站重新测量，示例值不写入框架常量。跨片阅读效果和下游选材仍要验收。 [正式 Activity 原件](../../.workspace/java17-default-and-full-e2e.eRdtZW/activity-saved-resume/cumulative-ACTIVITY_EXPLANATIONS.stdout)

#### 最少修改文件与验收顺序

| 待实施步骤 | 最少生产接点 | 通过标准 |
| --- | --- | --- |
| 1. 冻结 Activity 两个续接目标 | `SourceAnalysisCli.java` 传递既有执行命令的明确续接意图，`SourceAnalysisExecution.java` 认证来源、唯一目的 run 和共享账本，`SourceAnalysisCliCapabilities.java` 同步帮助 | 用两份真实原草稿及旧账本验证。错包、错同名切片、错正文、异源账本、已有未知 REVIEW 均在 Provider 前拒绝。旧 CLI 保持原规则 |
| 2. 只执行并重开 REVIEW | `ActivityExplainer.java` 复用组装和 REVIEW，`ActivityJobPrivateResultStore.java` 保存两阶段的准确来源，`ActivityHistoricalReuseResolver.java` 独立重开时认证旧草稿和新核对 | 替身 Provider 见各目标准确一次正常 REVIEW，输入和 Schema 逐字核对，无 DRAFT 或选材。先核一个真实包并保存、再由新 JVM 验证公开结果及私有来源。重复执行和已有有效审核消耗零调用，原四项与旧成果守恒 |
| 3. Process 先验容量及可逆索引 | `DefaultBusinessProcessDiscovery.java` 负责容量及局部引用。沿现有请求的 `instruction` 指明全局索引及分片目录的用途，沿用旧读取、Publisher 和输出格式 | 用 283 条复现旧拒绝，准备 DRAFT、REVIEW、选材的完整出站输入和边界反例。超限时 0 个分片调用和 0 预算增量。合法样本能跨片组织候选，保全同名不同活动及同包各自来源。全部正式活动恰好各有一个处置，发布再由新 JVM 逐项核覆盖、活动和来源 |
| 4. 正式真实验收 | 沿用现有正常 Provider、共享 Store、Publisher、Reader 和冻结材料 | Activity 模拟接线和 Process 零派发检查完成后，按用户明确授权独立补两次真实 Activity REVIEW，留存原答和阶段判断，用新 JVM 重开。真实 Process 仍须等待 Activity 全范围覆盖完成且最新正式材料的合并、选材前置均通过 |

各门先复现现有拒绝，再做最小实现和定向验证。测试优先扩展 `ActivityStageRetryExecutionTest`、`ActivityHistoricalReuseResolverTest`、`ActivityRetryPacketScopeTest`、`BusinessProcessReadingPipelineTest` 和 `BusinessProcessPublicationTest`。Process 容量用例覆盖刚好达到限额、加 1 字节、合并草稿能放下但核对放不下，以及合并通过但选材超限。引用用例覆盖越分片、重复处置及同一局部引用反解到异源。原 Store 和出版格式承担正式保存。

Process 只有在实际分片数和后续候选确定后才能冻结预算。若为 6 片，目录阶段为 **14 次**，再加一次全局选材，候选核对、深入写审及归并另按实际结果计算。14 次属于此次容量示例。两次 Activity 核对后原账本余 **276 次**，保留四项占用后最多再并发 **2** 个，读取旧件和独立重开都为零调用。

#### 实施验收状态

- [x] 旧 Activity CLI 没有精确续接入口，旧 Process 在合并超限前已派发首片。两项直接反例均复现。
- [x] Activity 核心 21 项、正式构建的 CLI 27 项定向检查通过，覆盖草稿进入 REVIEW、原答追溯、幂等、按正文区分同名切片及未知状态拒绝。首轮真实材料模拟暴露冻结配置的整数表示差异，原摘要和规范字节一致。生产核验沿用规范字节比较。 [实际冻结对照](../../.workspace/java17-default-and-full-e2e.eRdtZW/activity-review-resume-validation/frozen-config-diagnosis.txt) · [CLI 测试](../../.workspace/java17-default-and-full-e2e.eRdtZW/activity-review-resume-validation/formal-cli-focused-tests.log)
- [x] Process 八项定向检查通过，包括多分片正式发布、新 JVM 重开、合并和选材容量、超限零派发、同名活动对应及覆盖和来源守恒。此项使用隔离模拟数据。 [定向验证](../../.workspace/java17-default-and-full-e2e.eRdtZW/activity-saved-resume/process-preflight-targeted.log) · [边界验证](../../.workspace/java17-default-and-full-e2e.eRdtZW/activity-saved-resume/process-preflight-boundaries.log)
- [x] 两份真实草稿经正式 CLI 及模拟 Provider 各执行一次正常档 REVIEW。两个请求正文与 Schema 摘要均与上表一致。两个部分发布各保存 1 条活动，分别关联 4 和 5 处来源。新 JVM 重开及公开查询逐字节一致。最终构建拒绝把其他子进程的捕获绑定到 depot 草稿，拒绝发生在 Provider 前。隔离账本恰增两次终态模拟记录。实际账本、四个未结算占用及旧累计 283 条活动保持。 [正式模拟回执](../../.workspace/java17-default-and-full-e2e.eRdtZW/activity-review-resume-validation/isolated/mock-proof.json) · [错误来源反例](../../.workspace/java17-default-and-full-e2e.eRdtZW/activity-review-resume-validation/isolated/wrong-child.stderr)
- [x] 283 条活动的准备检查发现已有来源兼容缺口，发生在 Process 容量检查之前。活动实际引用 1,723 次，63 次来自 11 份完整 Mapper 文件，保存端行号都是从 1 到物理行数加 1。Step05 的完整资源以 LF 数加 1 保存区间，Process 行表在文件以 LF 结束时没有末尾空行。处理限定在 Process 现有消费者。只有完整资源的材料正文与认证冻结全文逐字相同，且差额恰为该末尾位置时才兼容，继续保存原来源编号和原区间。任意越界继续拒绝。 [真实来源清单](../../.workspace/java17-default-and-full-e2e.eRdtZW/activity-saved-resume/process-preflight-283-authenticated-projection.json)
- [x] 固定 Java 17 构建真实重开 Step05 和 283 条正式活动。4,214 个已登记原编号映射匹配，1,723 次实际引用全部回到原文件和行范围，含 63 次末尾游标。生成 6 个分片。合并草稿／核对按最低回答预留需要 100,816／118,942 B，低于各自可用的 196,185／196,397 B。全局选材仅固定部分已有 253,826 B，可用 123,203 B，尚未加目录回答就超限 130,623 B。程序在首片前准确拒绝，Provider 派发为 0。真实 Process 仍须解决全局选材容量，并满足 Activity 全覆盖准入。最终构建仅 Process 类字节相较 Activity 模拟构建变化，Activity 原验收可复用。 [283 条正式容量回执](../../.workspace/java17-default-and-full-e2e.eRdtZW/activity-saved-resume/process-preflight-283-formal.json) · [来源与编号核对](../../.workspace/java17-default-and-full-e2e.eRdtZW/activity-saved-resume/process-283-source-link-audit.json) · [构建差异](../../.workspace/java17-default-and-full-e2e.eRdtZW/activity-review-resume-validation/build/activity-mock-build-continuity.txt)
- [x] 按原切片各执行一次正常档真实 REVIEW，正式发布并由各自的新 JVM 重开。两份实际 Provider 请求与此前核准的原切片 REVIEW 正文和 Schema 一致。真实原答与私有成功记录逐值一致，独立导出与公开发布文件逐字节一致。原稿、引用关联及原账本历史项保持。 [正式真实回执](../../.workspace/java17-default-and-full-e2e.eRdtZW/activity-review-resume-validation/real/real-proof.json)

先前自动审批将“Process 门通过”解释为真实选材也能进入执行。当时全局选材仍超限且 Activity 尚未完整，审批拒绝了真实派发。派发前的本地脚本参数错误和该次审批拒绝均未进入 Provider。用户随后明确授权在 Process 继续阻断时，单独对 `stock_movement_sources` 和 `depot-head-list` 两个原切片各执行一次正常档 REVIEW。此轮执行前账本核实为 1,722 次预占、1,719 次实际观测、1,718 次终态，历史四项未结算保持，剩余 278。 [派发前账本核对](../../.workspace/java17-default-and-full-e2e.eRdtZW/activity-review-resume-validation/real/ledger-after-explicit-authorization-before-start.json)

| 已发布的原切片 | 正式结果 | 仍未完成的范围 |
| --- | --- | --- |
| `stock_movement_sources` | 1 条活动「多仓库库存数量与金额汇总」，4 处引用已对回 Step05 文件和行范围。本切片已核对完成 | 整包仍未完成，原选材仍为 `READING_NOT_FINISHED` |
| `depot-head-list` | 1 条活动「查询单据列表」，5 处引用已对回 Step05 文件和行范围 | 后续同名切片为 124,377 字节，仍超过 95,744 字节的本片上限。整包仍未完成 |

账本从 1,722 次预占、1,719 次实际观测、1,718 次终态变为 **1,724／1,721／1,720**。三项都只增加两次正常档 REVIEW。DRAFT、选材、独立重开和 Process 新增派发均为 0。对账确认 5,159 个历史事件、22 份受保护原件和原四项未结算占用保持。旧累计目录仍为 283 条活动、49 个包中 11 个完整。此次两份部分发布各自保留。

两次 REVIEW 结束时已能算清的缺项为 **10 次**。库存包的 `account_statistics`、`current_user_depots`、`material_info`、`material_exists` 和单据包的 `account-batch-status` 已准备且从未启动，每个还需一份 DRAFT 和一份 REVIEW。该差集是下一步五片续接的输入。 [当时的差集、来源与续接预算](../../.workspace/java17-default-and-full-e2e.eRdtZW/activity-review-resume-validation/real/current-continuation-budget-after-normal-reviews.json)

#### 五个未启动原切片续接

用户授权上述五片各一次正常档 DRAFT 和 REVIEW，最多 10 次，沿用原账本。原计划阅读器重建两个完整的已保存计划，定位五个切片并核对每片正文摘要、所属包和旧任务键。历史请求索引及旧阶段记录均无这五个切片的 DRAFT 或 REVIEW。五片的正文加最大 REVIEW 预留均在原输入门内，原计划及来源未改写。 [历史和范围核对](../../.workspace/java17-default-and-full-e2e.eRdtZW/activity-saved-resume/five-prepared-live/manifest.json) · [固定构建的零调用准备](../../.workspace/java17-default-and-full-e2e.eRdtZW/activity-saved-resume/five-prepared-live/preflight.json)

本轮使用固定 Java 17 构建的原 Activity 阶段执行器、Provider、账本、Publisher 和 Reader。一次性本地续接入口只把已经验证的原切片交给执行器。每个阶段仅允许一次，第二阶段必须携带本次的实际草稿。它逐切片保存正式部分结果，原累计目录继续可查。新 JVM 阶段禁用 Provider。普通整包重试和 Process 均未纳入执行入口。

| 原切片 | 正式保存的活动 | 核实的文件和行范围引用 |
| --- | --- | ---: |
| `account_statistics` | 结算账户统计 | 8 |
| `current_user_depots` | 查询当前用户仓库列表 | 7 |
| `material_info` | 按商品扩展标识查询商品信息 | 5 |
| `material_exists` | 检查商品是否存在 | 6 |
| `account-batch-status` | 批量设置账户启用状态 | 14 |

五个原切片均正式发布并由新 JVM 独立重开。共保存 5 条活动，40 处引用对回原材料的文件和行范围。DRAFT 与 REVIEW 各 5 次，均为正常档、各阶段仅一次，原答完整保留。账本从 1,724／1,721／1,720 变为 **1,734／1,731／1,730**，余额 **266 次**。旧四项未结算占用保持，新 JVM 重开前后的全账本事件摘要相同。选材和 Process 新增派发为 0。 [独立重开](../../.workspace/java17-default-and-full-e2e.eRdtZW/activity-saved-resume/five-prepared-live/reopen.json) · [原答、来源和账本核验](../../.workspace/java17-default-and-full-e2e.eRdtZW/activity-saved-resume/five-prepared-live/live-proof.json)

这五片的 10 个已知缺失阶段全部从差集中移除。五份部分发布和旧 283 条累计目录各自保留。两个包的其他范围仍有选材、缺材料和容量问题，其中后续同名 `depot-head-list` 仍超限。续接总量仍待从剩余计划和材料确定。Process 保持阻断。 [更新后的差集及续接预算](../../.workspace/java17-default-and-full-e2e.eRdtZW/activity-saved-resume/five-prepared-live/current-continuation-budget-after-five-prepared.json)

### C2／C3 剩余范围的收口设计

本段保留实际证据与父门。执行状态见[逐门实施与验收清单](activity-process-continuation-implementation.md)，生产细节见 [Activity 续接与累计](../modules/activity-explanation/saved-scope-continuation.md) 和 [Process 全局判断与有界阅读](../modules/business-process-discovery/bounded-process-reading.md)。真实 Fast Activity 续接从 292 条起步，最新发布 358 条、2,264 处来源引用，新 JVM 重开通过。两条旧审核经原输入表示核验后，49 包中 19 个完整、30 个未完成。Process 的模拟正式 CLI 发布和独立重开已通过。最新真实 358 条目录在首个 Process 调用前拒绝，账本无增量。C2／C3 的全范围真实验收保持开放。 [最新 Activity 正式累计、重开及账本](../../.workspace/activity-process-real-continuation/resume-next/alternate-finalized/retained-body-cumulative.verification.json) · [最新真实 Process 准入](../../.workspace/activity-process-real-continuation/resume-next/alternate-finalized/retained-body-cumulative.process-preflight.stderr) · [Process 正式模拟](../../.workspace/java17-default-and-full-e2e.eRdtZW/activity-saved-resume/production-continuation-implementation/final-guarded-process-cli.log)

保留上面的真实失败和部分发布。先通过实际输入准备容量门，再按准确材料重建累计 Activity，最后单独处理 Process 的全局选材和候选核对。以下设计不改变上游采集、业务回答格式、模型语义检查、正常档 Provider 或历史账本。

真实收尾按[后继实施门 W0—W5](activity-process-continuation-implementation.md#五真实收尾的生产接线和执行门)执行，使用同一冻结材料和已发布的 292 条 Activity。

#### 一、Activity 正文容量只在本次续接配置放宽

原正常档 Activity 的本地输入总额 128,000 B，扣 32,000 B 最大草稿和 256 B 核对包装，得到正文上限 95,744 B。旧计划的最后一次选择明确保存了 (124,377) B 的单据查询片和 (106,724) B 的查询后处理片。旧拒绝分别超出 28,633 B 和 10,980 B。使较大的正文连同原预留装下所需的本地最小值是 (124,377 + 32,000 + 256 = 156,633) B。

本次单独派生续接配置，`business.activity.maxModelInputBytes` 从 128,000 改为 160,000。正文上限为 127,744 B。保留输出预留、旧冻结、原配置、Process 配置和 Provider 的既有容量估算。配置只交给本次准确范围，旧运行继续用旧配置认证。放宽会改变新任务指纹，普通整包重试会按新身份找计划，存在重新选材和重发的风险。不能以该命令替代准确切片续接。 [续接配置](../../.workspace/java17-default-and-full-e2e.eRdtZW/activity-saved-resume/capacity-relaxation/depot-reading-160000.json)

固定 Java 17 构建零模型重开同源 Step05、旧冻结和原选材，重现两条旧拒绝。现有 `reassessSavedCapacity` 在新配置下重建三个最终切片，原两条容量拒绝均消失。两个新准备正文分别与旧配置算出的正文逐字节相同。加上模型任务说明后实际 DRAFT 输入是 124,647 B 和 107,029 B。加原草稿和包装预留后的 REVIEW 输入保守上界是 156,903 B 和 139,285 B，均小于 160,000 B。现有 Provider 容量估算中，两份 REVIEW 上界分别为 226,396 和 208,817，均小于保持的 256,000。容量准备通过，尚未执行新阅读或发布。普通整包派发继续保持原门。 [固定构建的容量核验](../../.workspace/java17-default-and-full-e2e.eRdtZW/activity-saved-resume/capacity-relaxation/verification.json)

#### 二、Activity 先还原差集，再做有界续接

283 条旧正式活动覆盖 49 包，旧累计目录 11 包完整、38 包未完整。此前七片曾分别发布。本轮已与另外两份恢复的旧核对一起累计到正式目录，共 292 条。以下是原缺项分布及历史阶段计数。38 个旧未完整包中，18 个有本次保存计划，其中 9 个计划未结束。12 个没有可提交正文的最终切片分布于其中 6 个包，和未结束计划可能重叠。其余 20 个没有本次最终计划。9 个有旧完成片但本次未启动选材，9 个无旧完成片且本次也未启动，2 个已尝试但未形成最终计划。563 份 Provider 成功中有 560 份通过并保存为本地有效阶段，包括 120 份选材、221 份草稿、219 份核对。阶段计数和最终切片、活动条数分别计，实际调用数需要按准确相符的角色重算。 [旧差集原件](../../.workspace/java17-default-and-full-e2e.eRdtZW/activity-saved-resume/residual-before-orphan-validation.json) · [七片后的核对](../../.workspace/java17-default-and-full-e2e.eRdtZW/activity-saved-resume/five-prepared-live/current-continuation-budget-after-five-prepared.json)

1. **先用旧身份认证，再写准确差集。** 以同一个 Step05 发布和材料摘要为准，逐包登记有证据的最终计划、入口、切片编号、实际正文摘要、请求和答复阶段。按历史配置验证旧请求，不因本次容量或速度改变拒绝旧件。当前 `depot-head-list` 是直接反例，旧完成片与当前最终片同名，但选入的源码和范围不同。保留旧完成片和出处，当前最终片必须以自己的请求和结果关闭。可直接复用已保存的准确 DRAFT／REVIEW 对。只有准确草稿、缺核对的，准备 REVIEW。已准备且两个角色都缺的，准备 DRAFT 再带实际草稿做 REVIEW。
2. **按实际共享账本状态续接两个中断包。** `91167cf1…` 的两页可以按旧输入认证。第一个补选有本地 `STARTED`，用已经认证的原绑定、请求和派发规则重算唯一逻辑键后，原账本无对应预占，Provider 调用目录也无该任务。此项停在调用共享 Provider 之前，可在明确执行下一步时按一次正常档新调用记账。存在真实预占却没有终态的四个原占用保持，均禁止重发。`79e58a574…` 前三页及随后两次可以复用，最后一次有真实终态。实际原答通过发送的 JSON Schema，但空 `requiredUnitKeys` 被 Java 拒绝。此时原请求已经包含 M174 代码，真正超限的是带入口和依赖的完整切片 131,124 B。它比现有 127,744 B 正文额度还大 3,380 B。先准备这一闭包的实际输入、核对应预留与 Provider 容量，再决定是否单独放宽或由阅读选择更小的真实范围。继续让空证据进入现有未决输出，机械的非空要求与 Schema 对齐，旧原答和拒绝保留。 [现行选材派发](../../src/main/java/org/sourceanalysis/app/analysis/interpretation/activity/ActivityReadingCoordinator.java#L1337) · [共享预占门](../../src/main/java/org/sourceanalysis/app/adapter/cli/SharedReadingBudgetProvider.java#L50) · [两份真请求、失败与账本复核](../../.workspace/java17-default-and-full-e2e.eRdtZW/activity-saved-resume/solution-derivation/activity-resume-same-scope-proof.json)
3. **先给可选目录留空间，再装入已读正文。** 固定 JAR 用旧 Step05 和前五次原选择逐字重建库存最后一次实发输入。旧输入 127,604 B，有 51 份可见源码，目录为 0。直接放宽重新组装得到 159,626 B，多放了四份已读正文，可选目录仍为 0。沿用旧 51 份完整正文，把两份原导航页的 265 条原编号、名称、归属和大小放回，计原提示、Schema 后共 151,342 B，完整目录先装可行。程序保留入口源码及全部已读单元的准确索引、原选材定义和 Step05 原文，再用余量放已读正文。只有完整目录及编号精简目录确实超限时才复用现有页。已用真实目录测试 168 与 97 两页，分别 147,676 与 159,821 B，合计恰好覆盖目录且保持 12 个入口正文。目录确认仅表示材料可选，是否结束继续来自阅读。 [实际 Java 重建及两页反例](../../.workspace/java17-default-and-full-e2e.eRdtZW/activity-saved-resume/solution-derivation/stock-navigation-probe.json) · [完整目录优先的实物推演](../../.workspace/java17-default-and-full-e2e.eRdtZW/activity-saved-resume/solution-derivation/stock-first-reserve-full-menu.json)

**两份已有原答走零调用恢复。** `delete_user_business` 的核对有退出码 0 和 2,422 B 原答。`begin_debt` 有 2,827 B 原答及能对应的子进程输入和 Schema，原 Provider 终态仍缺。两份已用原校验器回验，旧原生成功回执仍缺。扩展时，由现有续接入口核原草稿、`actualDraft`、请求、Schema、源码、捕获身份和原答，单独保存可认证的恢复来源。尤其对 `begin_debt`，无法唯一对应原请求时保留阻断。原四个未结算占用及历史状态原样保留。先拿两份实际原答验证成功、错草稿和错捕获三条路径，新 JVM 重开不得读取 Provider 或改旧账本。最小接点从 `ActivityHistoricalReuseResolver`、`ActivityExplainer` 和既有 Runtime 接线核起，优先复用现有 Publisher 和 Reader。 [原答回验](../../.workspace/java17-default-and-full-e2e.eRdtZW/activity-saved-resume/unsettled-validation.json) · [现有硬性阶段证明](../../src/main/java/org/sourceanalysis/app/analysis/interpretation/activity/ActivityHistoricalReuseResolver.java#L737)

**正式累计要以切片为单位、以最终范围事实算入口覆盖。** 当前 `carryForwardCompletePackets` 整包替换且要求共享入口所属包同时入选。实物对照中，最近七片有七个不同活动 ID，和旧 283 条活动无 ID 冲突，但入口及材料范围有重叠。以单据列表为例，旧累计该入口已有七条，另有一条恢复活动。保留这些行仍为 `ANALYZED_WITH_GAPS`。实际公开一致性检查拿六个源码单元的旧同名成果，可以通过专为反例构造的“十七个单元最终范围已完成”，因为该门只见切片名，没有正文身份。累计生产路径必须先复用 `ActivityHistoricalReuseResolver` 的阶段与切片匹配，对比实际正文、入口和来源，再由已核的最终范围生成覆盖。旧结果及准确回执保留可查。新范围未得到匹配回应时保持未闭合。公开格式先沿用现有 Publisher 和 Reader，独立重开累计结果还须经同一私有来源证明，不能只核公开切片名。验收含同名不同正文、共享入口及重复入账三种反例。 [现有整包接点](../../src/main/java/org/sourceanalysis/app/adapter/cli/SourceAnalysisExecution.java#L2615) · [实际公开检查反例](../../.workspace/java17-default-and-full-e2e.eRdtZW/activity-saved-resume/solution-derivation/activity-coverage-seam.json)

**计账。** 已确定两份已有核对原答可先走零调用认证。两个放宽后能准备的最终片，只有查完准确现有 DRAFT／REVIEW 阶段才可报上限，若二者均从未启动则是四次，不能按名称借旧答案。其余包用角色图逐个去重，分别列明可复用、缺合法回答、未知占用和程序阻断。最新原账本为 1,734 次预占、1,731 次实际观测、1,730 次终态，余 266 次，四个历史占用保持。当前容量准备和方案推演新增派发为 0。

#### 三、Process 保留全局判断，拆开全局导航和具体文件选择

Process 有两个独立前置。第一是旧累计 Activity 尚未完成，真实 CLI 继续拒绝准入。第二已在 283 条真实活动静态重开：合并用紧凑卡后，已测最低 DRAFT／REVIEW 正文 100,816／118,942 B，小于对应可用空间。全局选材固定正文却有 253,826 B，对应可用正文只有 123,203 B，尚未带目录回答就超出 130,623 B。即使把 64,000 B 输出预留人为去掉，固定正文仍超 66,623 B。选材还要留目录输出和覆盖理由的空间，因此不能凭紧凑合并过门或单抬一个数去开真调用。 [正式容量回执](../../.workspace/java17-default-and-full-e2e.eRdtZW/activity-saved-resume/process-preflight-283-formal.json)

1. **先复用现成对照表和单份 Schema 枚举。** Process 已有活动短编号和 F 文件编号。全局卡保留真实名称、用途和必要的候选关系上下文，来源组只登记一次，原 Activity、来源、文件路径和行号留在既有认证材料。重复 Schema 菜单沿现有核对 Schema 的 `$defs` 表示。同一编号始终对应同一正式对象或文件。用真实 283 条重建双向表，保存全部 4,214 个已登记映射与 1,723 次实际引用。以实际出站输入、Schema、预留和 Provider 估算复测，读法仍装不下时继续下一步。 [现行全局选材构造](../../src/main/java/org/sourceanalysis/app/analysis/knowledge/DefaultBusinessProcessDiscovery.java#L325) · [来源复核](../../.workspace/java17-default-and-full-e2e.eRdtZW/activity-saved-resume/process-283-source-link-audit.json)
   **离线重建的决策证据。** 签名校验过的文件归档和正式活动可以复现 253,826 B。导航卡数组 132,416 B，文件菜单 109,122 B，三份项目说明 11,780 B，其余包装 508 B。保留全部原字段的行列编码试算仍需 128,452 B，尚未计说明和目录答案。现有算法计算选材正文时还必须留全量活动回退理由 (77 × 283 = 21,791) B，以及两份最小合并答案 (2 × 18,111) B，因此原合同的固定底座必须不超过 (123,203 − 21,791 − 36,222 = 65,190) B。公用枚举节省 13,046 B，允许的固定底座变为 78,236 B。可逆编码方案仍超出 50,216 B。原候选核对的目录加菜单，在候选只有一个已包含活动时至少为 567,459 B，未计候选正文、源码和 Schema。这两处都需要用实际请求重新验收。 [可复算的离线证据](../../.workspace/java17-default-and-full-e2e.eRdtZW/activity-saved-resume/capacity-relaxation/process-navigation-reconstruction.json)

2. **整个系统和跨片候选仍由一次全局视角判断。** 现有目录合并已给模型全局 Activity 索引和分片目录。继续由全局阶段提出系统理解、跨分片候选及调查问题，保留现有候选、归属和处置范围。具体查哪些文件再依已有候选和上下文分批组织。一个候选及其已引用活动、角色和上下文整体交给同组，即使它跨原分片。每个已有候选及每个覆盖处置只有一个负责的批次，其余视角可以读作上下文。文件导航依真实需求有界分组或翻页，全部认证文件在可选目录，源码按已选编号和原范围取回。目录未穷尽或新增跨组问题要能明确表示，并进入可准备的后继项。程序继续校验成员和来源有效，模型决定实际业务含义。
3. **同一导航表示也交给候选核对。** 现有 `READING_CHECK` 会给每个候选再次附上所有未在本包中的活动导航卡和 686 个文件。修完选材，如果下游继续接收原巨大导航，仍会在后面超限。通用改动应由 `DefaultBusinessProcessDiscovery` 共享同一个紧凑导航构造。当前候选完整正文和源码保持，其他活动保留可查询索引。先在真实 283 条材料上生成候选数量下界与多活动候选反例，测实际核对阶段，防止跨组活动及源码丢失。最终归并另按实际候选结果量测，现阶段不预报失败。 [候选核对输入](../../src/main/java/org/sourceanalysis/app/analysis/knowledge/DefaultBusinessProcessDiscovery.java#L1279)
4. **证明前后都能装下再派发。** 首片之前验证分片 DRAFT／REVIEW、全局合并、选材和有界候选核对的固定开销与允许最大动态部分。保留完整角色与相同源权限。模拟正例必须让第一个分片的活动和最后分片的活动在同一个候选中进入正确源码，然后正式保存并由新 JVM 重开。负例包含超过一字节、错误文件、跨组重复处置，以及前一阶段能装入但后续阶段超限。无可证明的预留时返回准确差额，首片 Provider 和预算增量为 0。接线首先限定在现有 Process 所有者及其现有请求构造，既有来源读取、Publisher、Reader 优先复用。 [目前首片前的容量推导](../../src/main/java/org/sourceanalysis/app/analysis/knowledge/DefaultBusinessProcessDiscovery.java#L1370)

**分组的实际推演及剩余门。** 以 283 条真实活动、686 份真实文件、正常档原 Provider 配置构造请求并复算。全局导航加必需预留为 146,278／154,402 B，余 8,124 B。单候选选材 57,143／143,735 B。核对若重复全局详细导航为 144,088／140,599 B，超 3,489 B。核对只展开候选并为其他活动保留准确简洁导航时为 103,519／140,599 B。用第 1 与第 2 片两条正式活动组成结构正例，折回旧回答格式后，固定 JAR 的既有选材和核对解析器都保留两端及文件范围，错误活动编号拒绝。原文件编号目录覆盖最后一项，真实源码回取确认两处原引用及一处额外文件范围。该正例验证格式、容量和引用，仍须做新的正式请求组装、运行保存与新 JVM 重开。按现有上游两份回答预留方案，真实单份合并目录需在 22,173 B 内才能使用该全局配置。此处只用最低合法输出通过，尚无符合正式需要的真实目录回答可验证。正式准备必须按最大可接收的规范字节留量，并在各候选已形成后，按其实际内容检查相应请求。不能以一个小候选的余量为其他候选保证。 [实物容量回执](../../.workspace/java17-default-and-full-e2e.eRdtZW/activity-saved-resume/capacity-relaxation/process-split-probe.json) · [固定 Java 17 的真实解析器回执](../../.workspace/java17-default-and-full-e2e.eRdtZW/activity-saved-resume/solution-derivation/process-parser-probe.json)

**收尾顺序。** 先核 Activity 回执并组准确差集，随后验证目录、两份原答和累计的接点，再计算真正必须补的正常档角色。Process 的零模型容量验证可独立推进，真实执行继续保持阻断，直到拿到完整 Activity 累计和实际可通过的准备输入。283 条上的六片只是已有样本。若仍为六片，目录阶段的 14 次可先计算，后续需加实际选材组、每候选的实际核对和起草写审，以及可能的全局归并。原 266 次余额不能据此宣告足够。
