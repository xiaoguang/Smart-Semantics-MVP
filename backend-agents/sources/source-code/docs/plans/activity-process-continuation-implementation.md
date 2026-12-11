# Activity 与 Process 续接实施及验收清单

**状态为本轮工程验证通过。真实 Activity 保持部分完成，真实 Process 保持阻断。** 本清单接续[原端到端计划 C2／C3](java17-default-and-full-e2e.md#c2c3-剩余范围的收口设计)。生产依据为 [Activity 已保存范围续接与累计](../modules/activity-explanation/saved-scope-continuation.md) 和 [Process 全局判断与有界选材](../modules/business-process-discovery/bounded-process-reading.md)。

目标是把同源 Activity 的准确续接、恢复、累计与重开接到现有 CLI，再让 Process 以完整 Activity 为起点，跨分片发现候选、按候选取材和核对，并由原 Publisher 发布及独立重开。真实 283 条旧活动用于回归和容量证明。程序按实际范围工作，49 包、283 条和本计划所列容量数字都属于夹具。正式业务语义仍由模型阅读给出，工程验收覆盖结构、出处、保存和调度。

## 一、现状、依赖与工量

| 门 | 已有实现及确定差额 | 交付与继续条件 | 有效工时 |
| --- | --- | --- | ---: |
| P0 基线 | 真实推演可复算，过程尚未迁入。原文件、原构建与历史预算可查 | 必要原件、可执行接点和允许写入清单冻结。能够重现当前失败 | 0.5–1 小时 |
| A1 选材目录 | 有完整、精简、最终清空的回退，已读正文先占预算 | 目录优先。真实库存输入保留完整菜单，较大反例有界分页 | 1–2 小时 |
| A2 准确前缀和切片 | 支持整包重试及旧草稿精确 REVIEW。缺只准备下一阶段和恢复保存证明 | 旧前缀逐次核验，区分本地开始、真预占和完成。当前两片精确准备，无历史重发 | 2–4 小时 |
| A3 两份原答恢复 | 有原草稿和子进程绑定认证，现有重开只认核对的原生成功 | 可认证的原答经新私有来源保存后独立重开，真实账本增量 0 | 1.5–3 小时 |
| A4 精确累计与读取 | 原整包覆盖方法不能消费七份部分结果，公开检查只核记录关系 | 复算真实差集。新累计可正式保存并独立认证。未完成范围继续阻断 Process | 3–5 小时 |
| P1 Process 请求与保存 | 分片、合并、核对已有。全局选材重复装大目录，私有 Store 只认两种旧阅读决定 | 全局候选、逐候选选材、紧凑核对实际交接，存储与重放新旧分派准确 | 3–5 小时 |
| P2 各阶段容量 | 已有分片前合并容量，单片及后继实际 Provider 包络仍要覆盖 | 真实大材料参考、实际非空目录、容量正反例及精确回执通过 | 2–3.5 小时 |
| E 正式独立重开 | Activity、Process 各有旧读法和正式 Publisher | 连通新 Step05 路径，结构化结果、全部来源、原账本、历史读取和运行处置一致 | 1.5–3 小时 |

**合计 14.5–26.5 有效小时**，针对生产修改、定向测试和模拟 Provider 正式验收。分段时间是完成该门所需的估计。P0 后用真实编译和正反例更新时间。Process 本地准备及模块测试可与 Activity 续接分别完成。真实 Process 发布依赖 A4 的完整 Activity。重型构建、固定材料验收、新 JVM 比对依次进行。

模型时间与预算另算。原账本 **1,734 预占／1,731 实际观测／1,730 终态，剩 266 次物理启动，四个未结算保持**。266 是物理启动余额。正式补读按最新终态和剩余授权重核并发，历史四个未结算按原规则仍占用相应槽。本清单的实现与模拟验收阶段真实启动为 **0**。本次新请求和模拟 Provider 走 Fast 接口。历史请求按原档位和原身份认证。本次真实新增调用为 0。未来真实验收按届时明确授权和实际角色差集执行。 [余额与零派发守恒](../../.workspace/java17-default-and-full-e2e.eRdtZW/activity-saved-resume/solution-derivation/preservation-check.json)

## 二、逐门实施

### P0 固定真实接点和测试命令

- [x] 记录工作树和 Java 17 正式 JAR、声明、依赖和策略摘要。保留原默认与原回退声明，新验收用准确候选声明及独立运行目录。冻结原 Step05、旧 283 条、七份部分发布、两份捕获、两个中断包和两片容量回执。
- [x] 用保存样本验证三个现行差额。Activity 160,000 配置下库存原装配仍没有目录。六单元旧同名活动可通过仅检查切片名的公开反例。Process 原全局选材在 283 条输入上首片前拒绝。
- [x] 保留真实只读脚本和输出路径。执行单元固定为「先复现直接反例 → 最小实现 → 定向验证 → 更新对应文档」。压测与容量比较使用同一设备、JAR、JDK、4GiB 堆和数据。记录准备次数、字节数、墙钟和峰值 RSS。无法计量的指标明确记录原因。
- [x] 原冻结、策略、材料、原答、公开目录、失败、账本和报告模板的摘要在实现前后比较。允许新增本次隔离准备、运行记录和经过明确验收的派生文件。和旧代码、测试暂存点保持可区分。

P0 已固定现行 Java 17、13 份关键文件、工作树和 5,195 个账本事件。账本摘要和旧四项保持。用已有真实回执重核三条前置反例。由于当前分支含未提交生产文件和真实证据，代码在原分支定向修改，所有新写入验证使用隔离目录、配置和候选安装声明。 [P0 基线](../../.workspace/java17-default-and-full-e2e.eRdtZW/activity-saved-resume/production-continuation-implementation/p0-baseline.json)

证据见 [Activity 原输入与目录](../../.workspace/java17-default-and-full-e2e.eRdtZW/activity-saved-resume/solution-derivation/stock-navigation-probe.json)、[同名测试](../../.workspace/java17-default-and-full-e2e.eRdtZW/activity-saved-resume/solution-derivation/activity-coverage-seam.json)、[Process 原正式拒绝](../../.workspace/java17-default-and-full-e2e.eRdtZW/activity-saved-resume/process-preflight-283-formal.json)。

### A1 调整选材目录及结构合同

- [x] 扩 `ActivityReadingCoordinatorGuardrailTest`，从固定输入进入真实准备和捕获 Provider。复现先填正文导致全目录被移除。用同一原请求模拟完整、短目录、分页和最小形状超限。验证本地临界值、超过 1 B 和 Provider 层独立拒绝。
- [x] 修改 `ActivityReadingCoordinator.readingPlanInput` 与 `addAvailableUnitsToSelection`。优先装入口、已选目录、原范围和可选目录，再尽量装其它已选完整正文。只复用已有完整单元、短字段和冻结页序。较大包无法装入短目录时分页，页保持原编号、顺序与未读范围。
- [x] 历史原包重新打开时按原提示、Schema 和字节验证。新选材结构将 Java 已要求的必需单元非空写入新 Schema，材料缺项继续用 `unknowns` 和未完范围。可执行决定仍由模型给出。只有页状态需要新用法说明时才在 `ActivityPromptCatalog` 增一份新选材资源，旧资源字节保持。
- [x] 实际库存包验收确认完整目录 265 条及十二个入口正文都能出现，原同源正文与已选记录可重开。已有 151,342 B 是按旧出站正文复算的样本值，正式请求有新增状态字段时记录实际差额。原 DRAFT／REVIEW 完整切片和来源对照保持。分页的两个实际输入覆盖完整目录，Provider 捕获看到范围及原材料对应。

接点与测试见 [Coordinator 出站组装](../../src/main/java/org/sourceanalysis/app/analysis/interpretation/activity/ActivityReadingCoordinator.java#L1099)、[加目录及容量](../../src/main/java/org/sourceanalysis/app/analysis/interpretation/activity/ActivityReadingCoordinator.java#L1299)、[现有定向测试](../../src/test/java/org/sourceanalysis/app/analysis/interpretation/activity/ActivityReadingCoordinatorGuardrailTest.java)。

A1 正式代码的真实材料准备已通过。Fast 请求含 265 个可选条目、66 个已选原编号及 52 份完整正文，其中 12 份为入口正文。实际 159,689 B，Provider 保守估算 224,332／256,000，零派发。Java17 定向 36 项通过，覆盖 Java／MyBatis 单元、旧计划重开和目录降级。 [真实准备](../../.workspace/java17-default-and-full-e2e.eRdtZW/activity-saved-resume/production-continuation-implementation/a1-stock-current.json) · [定向测试](../../.workspace/java17-default-and-full-e2e.eRdtZW/activity-saved-resume/production-continuation-implementation/a1-junit-green.log)

### A2 接准确下一步与精确两片

- [x] `ActivityReadingPlanPersistenceTest` 实际保存两页成功导航和第三步本地开始，准备后只交一次新请求给模拟 Provider。相同原答重放零派发，篡改旧请求、缺前缀被拒。已有 `ActivityStageRetryExecutionTest` 保持草稿复用、未知占用禁止自动重发等约束。
- [x] 将原请求／阶段与当前请求准备分开接回 `ActivityReadingCoordinator` 和 `SourceAnalysisExecution`。旧 `--activity-review-resume` 仍用原容量相等约束。由 `SourceAnalysisCli` 传单一 `--activity-continuation` 私有声明，Runtime 按准备／执行／重开及明确目标分派。增加参数及帮助时同步 `SourceAnalysisCliCapabilities`。不改 Provider、账本写入或历史参数。准确旧物理尝试沿用原账本读取，只增加物理键筛选。
- [x] 准备分支验证历史 run、封存合同、计划前缀和原共享账本。用精确的原 taskId、请求摘要和确定逻辑键区分实际派发。准备前后账本和旧运行状态必须一致。使用已有限定接受的授权执行时，仅为声明中第一缺项构造新的 Fast 角色。
- [x] 实物验收 `91167cf1…` 只准备一次下一选材。原两页逐值复用。对 `79e58a574…` 保留真实旧失败与原答，重算 131,124 B 范围的实际派发输入及 Provider 预算，列清是否可直接提限。如果完整范围仍无法派发，只留具体差额和可准备的更小用途，不代模型生成新范围。
- [x] 对同名单据列表和其补充处理这两片，使用已核 160,000 B 续接配置准备准确角色。保存旧来源、当前正文摘要、需要的角色和已有阶段匹配结果。正式准备报告两片的准确缺项。模拟验证原导航续接仅走第一缺项。同名旧片和错误来源由定向反例验证。

接点见 [旧续接约束](../../src/main/java/org/sourceanalysis/app/adapter/cli/SourceAnalysisExecution.java#L1473)、[阶段记录](../../src/main/java/org/sourceanalysis/app/analysis/interpretation/activity/ActivityReadingCoordinator.java#L1337)、[实际预占](../../src/main/java/org/sourceanalysis/app/adapter/cli/SharedReadingBudgetProvider.java#L50)、[恢复与原始证据](../../.workspace/java17-default-and-full-e2e.eRdtZW/activity-saved-resume/solution-derivation/activity-resume-same-scope-proof.json)。

A2 正式 Fast 准备已核三个真实输入。中断包只恢复两个已核决定并准备一个新角色，原本地开始记录在原账本没有预占。两条单据片各准备一对缺角色。DRAFT 实际 124,647 B 和 107,029 B。实现按真实 REVIEW 结构计算保守输入上界为 156,688 B 和 139,070 B。只准备，实际派发为 0。 [原前缀续接回执](../../.workspace/java17-default-and-full-e2e.eRdtZW/activity-saved-resume/production-continuation-implementation/prepare-selection.stdout) · [单据片](../../.workspace/java17-default-and-full-e2e.eRdtZW/activity-saved-resume/production-continuation-implementation/prepare-depot-head-list.guarded-prep.json) · [补充处理片](../../.workspace/java17-default-and-full-e2e.eRdtZW/activity-saved-resume/production-continuation-implementation/prepare-depot-head-list-enrichment.guarded-prep.json)

`79e58a574…` 正式 Fast 准备复用了五次有效决定。新选材正文 153,635 B，通过当前的请求容量验算。原阶段已有失败终态且已占实际额度，结果明确为 `eligible=false`、待派发为 0。这次计算针对选材请求。原 131,124 B 是更早记录的完整待阅读切片，继续按原失败记录保留。当前只把原生历史前缀续到第一缺项。下一次正式选材产生的新决定尚未作为下一次续接或最终片的准备输入。原先因容量没有正式历史计划行的切片，将来取得新阶段对后也需按本次新计划认证累计来源。这两处计入后续真实运行准备。 [失败终态的正式准备](../../.workspace/java17-default-and-full-e2e.eRdtZW/activity-saved-resume/production-continuation-implementation/prepare-selection-finished-negative.formal.stdout) · [只发缺项的模拟测试](../../.workspace/java17-default-and-full-e2e.eRdtZW/activity-saved-resume/production-continuation-implementation/a2-selection-prefix-unit.log)

按原历史任务编号查原账本的物理尝试，避免提高容量或切换档位后漏查旧草稿。配置路径别名和档位变化不能取得第二份派发绑定。当前两片每阶段限定一次，重复请求走重开。四项新增定向回归覆盖旧任务身份、原物理尝试、旧终态识别和等价绑定。 [最终定向测试](../../.workspace/java17-default-and-full-e2e.eRdtZW/activity-saved-resume/production-continuation-implementation/final-direct-formal.log)

### A3 保存可唯一认证的两份捕获核对原答

- [x] 先用 `delete_user_business`、`begin_debt` 两份真实源文件复现只存在原答时，现有正式重开缺原生阶段成功的拒绝。
- [x] `SourceAnalysisExecution` 复用现有捕获草稿的认证路径，认证实际 REVIEW 捕获。`ActivityExplainer` 重用实际 REVIEW 请求构造、原答结构及引用验证。`ActivityJobPrivateResultStore` 与 `ActivityHistoricalReuseResolver` 保存和独立验证新恢复来源。按照原生阶段结果和恢复来源精确分派。现有私有 Store 识别明确的恢复来源，保留原生分派。
- [x] 保存来源、请求与原答摘要、捕获身份、缺原 Provider 终态的事实及目的 run。阶段终态、历史锁和预算不伪造。`begin_debt` 由唯一原子进程路径及五份捕获文件摘要对应。
- [x] 新 JVM 认证目的结果与原稿、原答、原引用相符。错草稿、错 stdin 或 Schema、其它子进程、原件摘要漂移和范围同名但内容不同的反例拒绝。模拟 Provider 在被误派发时硬失败。重开比较账本原字节。

接点见 [原捕获认证](../../src/main/java/org/sourceanalysis/app/adapter/cli/SourceAnalysisExecution.java#L1682)、[旧核对重开](../../src/main/java/org/sourceanalysis/app/analysis/interpretation/activity/ActivityExplainer.java#L339)、[恢复来源保存](../../src/main/java/org/sourceanalysis/app/analysis/interpretation/activity/ActivityJobPrivateResultStore.java#L104)、[严格阶段核对](../../src/main/java/org/sourceanalysis/app/analysis/interpretation/activity/ActivityHistoricalReuseResolver.java#L737)。

两份真实恢复均由新 JVM 独立重开。各保留一条活动，分别有 7 和 5 个引用。实际查询字节与正式发布文件相同。 [恢复及正式查询](../../.workspace/java17-default-and-full-e2e.eRdtZW/activity-saved-resume/production-continuation-implementation/formal-activity-result-audit.json) · [核对恢复定向测试](../../.workspace/java17-default-and-full-e2e.eRdtZW/activity-saved-resume/capacity-relaxation/activity-a3-core/a2-a3-green.log)

### A4 切片级累计及正式准入

- [x] 扩 `ActivityHistoricalReuseResolverTest`、`ActivityRetryPacketScopeTest`、`ActivityPacketCompletionCheckpointTest` 和正式复用 CLI 试验。先验证整包替换会丢活动或阻断共享入口。用真实同名范围复现只凭公开结构可误报完成。
- [x] 在一个职责中聚合真实父发布和源证据。用历史解析器匹配当前最终范围。Runtime 消费准确累计声明，不扩大原整包重试语义。保留所有实际活动、阶段和来源，同身份冲突拒绝，入口覆盖与最终义务分开计算。私有累计证明绑定新正式 run 和发布引用。
- [x] 新 JVM 在续接／累计入口按私有证明重算后，用原 `inspect`、`artifact` 对照正式 `ACTIVITY_COVERAGE` 与 `ACTIVITY_EXPLANATIONS`。累计正式生命周期为 `FAILED`，部分结果仍可查询。用同一真实冻结 run 及隔离私有目录测试缺证明与错证明，过程准入均拒且不会退回历史合同。 [正式查询](../../.workspace/java17-default-and-full-e2e.eRdtZW/activity-saved-resume/production-continuation-implementation/cumulative-mixed-nine.inspect.stdout) · [准入反例](../../.workspace/java17-default-and-full-e2e.eRdtZW/activity-saved-resume/production-continuation-implementation/a4-cumulative-admission-proof-negatives.json)
- [x] 对真实 283 条、七片及实际恢复的原答生成更新差集。按相同源、入口、正文和角色确定复用、约束缺项和真实未完成项。已有导航未结束的仍标缺口。两个同名单据切片的旧活动可查，最终范围只在准确原答匹配时关闭。共享入口的跨包覆盖及旧材料来源逐一守恒。
- [x] 已核待派发为两个冻结切片各一次 DRAFT 和 REVIEW、一份下一选材，共五次 Fast。两份旧核对和累计为零调用。其余范围的实际总量仍未知，包含需先取得下一选材才能生成的切片、明确失败和四个未结算占用。真实 Activity 完整发布须等待所缺答复。未完整的正式累计可查询，Process 准入仍要求完整 Activity。

接点见 [现有整包替换](../../src/main/java/org/sourceanalysis/app/adapter/cli/SourceAnalysisExecution.java#L2615)、[历史阶段与切片匹配](../../src/main/java/org/sourceanalysis/app/analysis/interpretation/activity/ActivityHistoricalReuseResolver.java#L252)、[Activity 正式发布](../../src/main/java/org/sourceanalysis/app/analysis/interpretation/activity/ActivityExplanationCheckpointPublisher.java#L135)、[公开读取职责](../../src/main/java/org/sourceanalysis/app/runtime/BusinessCheckpointArtifactReader.java#L60)、[Process 准入](../../src/main/java/org/sourceanalysis/app/adapter/cli/SourceAnalysisExecution.java#L3030)。

累计初次正式准备调用了旧全批 reuse-only 的祖先重算。历史包 `42aaa7e0…` 的原私有汇总与旧公布内容未满足该重算比较，CLI 如实拒绝。这一历史拒绝保留。新累计认证已签名的原正式基线与精确 Step05，继续逐片验证新纳入的原答、私有阶段和来源，仅重算确切选入范围的覆盖。旧基线的判断按原版本保存并标记其来源。 [原直接拒绝](../../.workspace/java17-default-and-full-e2e.eRdtZW/activity-saved-resume/production-continuation-implementation/cumulative-mixed-seven.prepare.stderr)

真实累计已由正式 CLI 发布 290 条活动，并由新 JVM 独立重开。旧 283 条及表内来源逐值保持，七条新增来自各自正式发布，49 包仍为 11 个完整、38 个未完成。首次独立重开检测到原材料顺序与 Publisher 按包 ID 排序的差异。新实现只按同一包键对齐，所有处置值仍逐项比较，复验使用同一正式输出。 [实际正式累计回执](../../.workspace/java17-default-and-full-e2e.eRdtZW/activity-saved-resume/production-continuation-implementation/a4-published-preservation.json)

最终累计额外纳入两份核对恢复。新 JVM 从实存回执重算并查得 **292 条、1,784 处引用**。对照中原 283 条和此前已累计的七条保持，49 个包状态逐值相同，只有两个入口的反向活动列表各增加一条。累计仍为 `PARTIAL`。 [最终独立重开和出处守恒](../../.workspace/java17-default-and-full-e2e.eRdtZW/activity-saved-resume/production-continuation-implementation/a4-mixed-nine-published-verification.json) · [38 包逐项处置和已知五个角色](../../.workspace/java17-default-and-full-e2e.eRdtZW/activity-saved-resume/production-continuation-implementation/activity-continuation-current-difference.json)

### P1 接 Process 全局判断、逐候选选材及紧凑核对

- [x] 用 `BusinessProcessDiscoveryTest` 实际 Step05 夹具建立反例。保留全局活动覆盖、两个分片的真实成员、最后一个非空文件和原预览场景。先证明旧请求组装超限或历史 Store 拒读新角色。
- [x] 修改 `DefaultBusinessProcessDiscovery`。现有全局任务消费完整短活动索引和当次目录，输出系统判断、全局候选和覆盖意见。将候选材料选取从该输出分出去，每个选材任务固定完整正式 `candidateId`，采用现有阅读请求结构。新下游选材按正式 ID 查找，旧路径仍按原局部键。
- [x] 同一紧凑 A/F/S 导航支持选材和核对。核对继续见当前完整候选、调查上下文、实际读取记录和摘录，预览仍有原位置。结构化字段中的短活动编号准确还原，补文沿现有冻结回取。各候选可共享活动，实际候选保留完整成员和角色。现有全局活动处置冲突继续显式拒绝。
- [x] 在 `BusinessProcessPromptCatalog` 登记全局判断、候选选材和新读法核对三个实际角色及资源。旧选材和核对提示按原任务读取。同步 `PrivateModelJobResultStore.requireDecision` 的准确新任务和阶段组合，按原规范身份保存和重开，拒错误任务／阶段或摘要。现有 Publisher/Reader 按原五文件消费。
- [x] 在 `BusinessProcessPromptV2ContractTest`、`BusinessProcessReadingPipelineTest`、`ProcessReadingDecisionStoreTest` 验证真实 Provider 入站、回转编号、全局候选历史去留、每候选仅一次选材处置、空补文合法、错误或串号结果拒绝、同批保存重新执行零派发、同指纹但保存输入已改动时拒绝且零派发、旧预览和旧契约。多个候选失败先保留私有结果，最后发布逻辑须有完整候选处置，不丢失败项来伪造完成。
- [x] 先验证已有 Step05 模式选择和冻结信息能复现新旧合同。若现有入口没有准确载体，在现有新运行冻结与内部重开处分派，记录该最小接点和旧兼容测试，保持普通 CLI 命令及公开结构。

接点见 [全局与选材](../../src/main/java/org/sourceanalysis/app/analysis/knowledge/DefaultBusinessProcessDiscovery.java#L185)、[选材传给核对](../../src/main/java/org/sourceanalysis/app/analysis/knowledge/DefaultBusinessProcessDiscovery.java#L615)、[现有核对输入](../../src/main/java/org/sourceanalysis/app/analysis/knowledge/DefaultBusinessProcessDiscovery.java#L1210)、[提示分派](../../src/main/java/org/sourceanalysis/app/analysis/knowledge/BusinessProcessPromptCatalog.java#L19)、[存储任务门](../../src/main/java/org/sourceanalysis/app/runtime/modeljob/PrivateModelJobResultStore.java#L3161)。

Process 三个新阶段的 Java 17 定向回归 67 项通过。覆盖真实 Step05 形状、跨片活动、共享冻结文件目录、预览及补文、首片前拒绝、准确重开和同指纹正文变更拒绝。私有阶段注册另有 5 项通过。旧合同仍从原角色读取。Fast 模拟 Provider 已从 Step05 正式格式贯通 Activity 和 Process。新运行冻结明确绑定有界读法及九项实际容量和形状配置。实际产出一条流程及一条来源，五份文件均由新 JVM 查询。无 Provider 的新 JVM 另通过模块 Reader 重验出处和 Markdown。部分 Activity 在 Process 准入处被拒绝且零派发。 [正式 CLI 日志](../../.workspace/java17-default-and-full-e2e.eRdtZW/activity-saved-resume/production-continuation-implementation/final-guarded-process-cli.log) · [模块独立重开](../../.workspace/java17-default-and-full-e2e.eRdtZW/activity-saved-resume/production-continuation-implementation/formal-process-module-reopen.json) · [十次模拟请求与五份正式产物](../../.workspace/java17-default-and-full-e2e.eRdtZW/activity-saved-resume/production-continuation-implementation/fast-process-formal-acceptance.json) [阶段直接验证](../../.workspace/java17-default-and-full-e2e.eRdtZW/activity-saved-resume/capacity-relaxation/process-p1-p2/green.log) · [私有存储验证](../../.workspace/java17-default-and-full-e2e.eRdtZW/activity-saved-resume/production-continuation-implementation/p1-store-green.log)

### P2 真实材料容量及跨分片机械对照

- [x] 在现有 `planCatalogCapacity` 和单阶段调用前使用 `availableInputBytes`，带实际角色、Provider、提示、Schema 和输出预留。首片前算全局装配上界。候选出现后按实得准确材料分别检查选材与 CHECK。后续归并按真实结果再测。覆盖只有一片、使用已保存目录、计长相等、加一字节和固定合并能装但实际候选核对不能装。
- [x] 从真实 283 活动和 686 文件捕获实际准备的三种新出站。核同一 F/S 目录、原路径和阅读记录。全局容量原型最低合法答案余 8,124 B，按旧两份预留计算的 22,173 B 必须用有实际内容的目录测证，也须核受支撑的上界。未证明时首片零派发。实际后续候选超限时在该角色前保存精确原因。按现有执行器行为保留先前成功件，记录同批未完成成员及原占用。此轮维持现有批错误语义，未完成候选有待准备状态。
- [x] 用模拟 Provider 返回具有系统判断、候选变更、角色、上下文、覆盖、来源和未决问题的回答，包含从首片及末片共同组成的结构候选。两个同名不同 ID 各自传递，查到实际 F685 末尾非空文件及冻结区间，F686 空文件保留可查。错 A、F、S、错候选请求和同一活动互相矛盾的处置按结构规则拒绝。
- [x] 记录首片前、跨片结构候选及归并实际本地字节、Provider 保守估算和上界。重新核 4,214 个原映射和 1,723 次实际引用。归并不得因某个超限候选被省略而发布全面完成。 [实际样本的容量和边界](../../.workspace/java17-default-and-full-e2e.eRdtZW/activity-saved-resume/capacity-relaxation/process-split-probe.json)

正式 JAR 用原 283 条真实活动重建六片和 686 文件。全局判断的非空测试正文为 107,642／153,528 B。合并答复为 19,526 B，可用上界为 21,736 B。逐候选选材实测 62,000／142,990 B，核对 108,618／139,208 B。核对可用空间少 1 B 时，在回调前拒绝。跨片结构样本回取了三处准确原文，保留旧 1,723 次来源引用和其中 63 个文件结束游标。旧容量门仍复现超 130,623 B。实物验证耗时 42.71 秒，系统禁止计量器读取内核时钟，峰值 RSS 无数据。此处是容量证明，真实样本的 Activity 尚未完整。 [正式容量测量](../../.workspace/java17-default-and-full-e2e.eRdtZW/activity-saved-resume/production-continuation-implementation/process-real-input-capacity-summary.json) · [完整容量和出处回执](../../.workspace/java17-default-and-full-e2e.eRdtZW/activity-saved-resume/production-continuation-implementation/p2-real-283.json)

### E 正式发布、新 JVM 重开和阶段交付

- [x] 通过现有发布构建步骤生成独立固定声明。正式模拟以同一声明运行准备、执行发布、独立重开。Process 使用真实 Step05 类型的请求通过现有持久执行，避免现有独立重开夹具只命中旧 `BusinessMaterialBuildResult` 路径。扩 `BusinessProcessPublicationTest` 测正式五文件、来源和私有新角色。
- [x] 顺序验收 Activity 的准确部分累计、完整夹具流程和 Process 接受。同源的完整夹具正例允许 Process 正式模拟发布，真实未完成 Activity 必须依旧阻断。真实范围若后续补全，重开后从该真实完整范围做最终准备，按实际候选数和角色预算判断是否能执行。
- [x] 校验独立新 JVM 恢复结果、来源、活动覆盖和准确未决处置。实际出站与私有阶段另以正式捕获及定向重放验证。两套历史公开结果和纯读取继续原样，源文件与共享账本摘要统一对照。主要交付为结构化 Activity、Process、覆盖和出处。页面、模板、采集、首轮本体、业务规则及运行框架均在本实施清单范围之外。 原工作区共核验 13,865 个本批既有文件、3,493 个历史文件和 5,195 个账本事件，差异为零。四个未结算占用及剩余 266 次保持。 [原件、原答与账本对账](../../.workspace/java17-default-and-full-e2e.eRdtZW/activity-saved-resume/production-continuation-implementation/final-history-and-ledger-protection.json) · [正式 JAR 定向测试 60 项](../../.workspace/java17-default-and-full-e2e.eRdtZW/activity-saved-resume/production-continuation-implementation/final-direct-formal.log)
- [x] 更新父计划的活动待补、Process 容量、真实运行准备和阻断原因。工程贯通、真实阶段是否运行、剩余业务含义分别给证据。报告构建、试验命令、结果、旧件守恒、尚未达成判断，并给真实调用差集及上界。

## 三、生产文件清单与相关测试命令

| 文件 | 预计职责 | 范围 |
| --- | --- | --- |
| `ActivityReadingCoordinator.java` | 目录优先、冻结页、前缀复用、下一阶段和新选材结构 | A1/A2 必改 |
| `SourceAnalysisExecution.java`、`SourceAnalysisCli.java`、`SourceAnalysisCliCapabilities.java` | 新声明分派、准备／执行／重开、累计、Process 准入、实际 CLI 帮助 | A2/A4 必改 |
| `ActivityExplainer.java`、`ActivityJobPrivateResultStore.java`、`ActivityHistoricalReuseResolver.java` | 恢复答复、匹配真实切片、重算来源与覆盖 | A3/A4 必改 |
| `PrivateModelJobResultStore.java` | 原账本只读查询区分原物理尝试与后续执行。登记并验证 Process 的新私有阶段 | A2/P1 必改 |
| `DefaultBusinessProcessDiscovery.java`、`BusinessProcessPromptCatalog.java`、`PersistedBusinessProcessRunExecutor.java` | 三类角色及提示、真实容量门，以及现有执行器按冻结身份启用新读法 | P1/P2 必改 |
| Activity 选材提示、Process 三个新提示文件 | 写清确有变化的新任务说明，保留历史资源 | Process 三份必需，Activity 仅确需介绍新页或结构合同 |
| `ActivityExplanationCheckpointPublisher.java`、`ActivityExplanationCheckpointReader.java`、Process Publisher／Reader、`SharedReadingBudgetProvider.java` | 确认现有消费者可直接复用 | 先不列为必改，有生产接点直接拒绝才登记最小差额并验证 |
| 上文对应测试、两个详细设计、原端到端计划 | 直接回归和随实现更新时间、实测值与状态 | 随各门更新 |

命令按阶段从以下直接覆盖范围选取。已有测试编译基线问题时，保留原日志，按当前已验收的 Java 17 直接编译定向测试，再单独执行 Surefire。生产正式验收使用正式 JAR，禁止测试 class 覆盖生产类。

```bash
JAVA_HOME=/Library/Java/JavaVirtualMachines/openjdk-17.jdk/Contents/Home \
  mvn -o -t .mvn/toolchains.local.xml \
  -Dtest=ActivityReadingCoordinatorGuardrailTest,ActivityReadingPlanPersistenceTest,ActivityStageRetryExecutionTest,ActivityHistoricalReuseResolverTest,ActivityPacketCompletionCheckpointTest,ActivityRetryPacketScopeTest,SourceAnalysisReuseOnlyReplayTest test
```

```bash
JAVA_HOME=/Library/Java/JavaVirtualMachines/openjdk-17.jdk/Contents/Home \
  mvn -o -t .mvn/toolchains.local.xml \
  -Dtest=BusinessProcessDiscoveryTest,BusinessProcessReadingPipelineTest,BusinessProcessPromptV2ContractTest,ProcessReadingDecisionStoreTest,BusinessProcessPublicationTest test
```

正式构建沿用已核的 `target/ontology-runtime` 安装方式，测试读入实际声明及摘要。运行入口用 `bin/source-analysis` 配置声明，按实际 `help`、`capabilities` 校对声明字段和可读取产物。Activity 验收先以新增私有声明准备、执行和独立重开，再用 `inspect --run RUN`、`artifact --run RUN --key ACTIVITY_COVERAGE`、`artifact --run RUN --key ACTIVITY_EXPLANATIONS` 读正式结果。Process 使用现有 `execute-step --target repository-knowledge --material-run RUN --technical-config ABS_CONFIG --activity-model-batch ACTIVITY_RUN`，分别记录 Activity 与 Process 的正式新 run，查询 Process 的 safe keys 以实际 `capabilities` 为准。精确候选数、实际运行时间及后续所需模型数在 P0、A4、P2 后分别更新。 [既有正式构建及定向 Surefire 方式](../../progress/java17-b1-b3-engineering.md#final-installation-and-exact-verification-commands)

## 四、封门与正式真实运行资格

Activity 先用零模型认证保存历史。真实待补数量为已确认的选材剩余步骤，加仅缺 REVIEW 与同时缺 DRAFT／REVIEW 的精确角色，扣除可认证恢复和已有终态。真实未知保持占用。当前已准确准备一个下一选材和两个冻结最终片的四个角色，共五次 Fast。另一个已有失败终态的选材准备为不可执行，一次授权不代表已有新读法后续阶段。剩余 38 包中仍有选材未结束、阅读材料超限、原返回无法完成、真实调用失败等处置。这五次是已核准的角色差集，整个项目的缺失量仍无准确上界。

Process 真运行的预算由实际分片与候选决定。对于使用分片合并且有 K 片的范围，目录为 `2K + 2`，再加一次全局判断、每候选一次选材与一次核对、实际需要的 DRAFT／WRITE／RULE_REVIEW，以及有成品时的归并两次。存在已保存准确回答或失败时，从实际角色图重新计算。先取得完整 Activity、全局边界和每个新阶段的真实准备，才能判定原余额是否够用。无自动重发业务错误。

完成报告必须给出正式 Activity 与 Process 文件地址、新 JVM 重开回执、实际未完清单、旧结果和来源守恒，以及是否发生真实调用。单个模拟、容量原型或公开文件查询各自只能关闭对应工程门。

## 五、真实收尾的生产接线和执行门

本节按批准的 Activity → Process 真实收尾计划执行。原第 2 节工程回执与失败记录保持。从正式累计 292 条及原 Step05 续接，所有新业务派发使用 GPT‑6.1 Terra／high／Fast。

| 门 | 修改与正式消费者 | 验收 |
| --- | --- | --- |
| W0 固定实物 | 核实际工作树、已发布 292 条、原 Step05、四个未结算占用、原配置及原答 | 账本、两种中断选择和两种扩大容量切片可区分，保护范围有摘要 |
| W1 精确前缀后继 | CLI 私有声明引用上一正式的选择及准备摘要。协调器从旧阶段到新选择按原序重放，经相同准备逻辑取得下一选择或固定最终片 | 两个连续选择和最终片测试。错运行、错范围、错原答和未知占用拒绝。无重发旧页 |
| W2 精确累计接线 | SLICE 对新正式 run 保存实际计划及准确请求身份。独立重开重算已录阶段。累计按新 run 的冻结材料、计划、阶段和发布值认证，通过准确新计划复算最终片覆盖 | 旧同名片保留，新准确片可关闭原缺项。篡改、错同名和缺 REVIEW 拒绝 |
| W3 容量与共享账本 | Process 复用正式读请求及既有容量规划做独立只读准备。若余额不足，原共享账本按实际角色范围登记并受保护地续段。独立模拟后才启用新额度 | 实际完整 Activity 准入，前一字节容量拒绝，历史快照不变，祖先四项占用仍约束并发 |
| W4 真实 Activity | 先补已核五角色，再按新的正式结果逐项补真实差集。正式累计以及新 JVM 重开通过才转 Process | 原 49 包真实覆盖无未完成项。未决原因和缺失来源明确保留 |
| W5 真实 Process 与独立查询 | 以同一完成后的 Activity 通过预检，按实际请求执行并正式发布，新 JVM 禁用 Provider 重开 | 五份产物、出处、完整处置和账本增量可独立核对。工程完成与业务未知分别报告 |

`adb7bd92…` 的实际预检取两个项目侧限制中的较小值。原配置的 Activity 输入为 160,000 B，扣提示与 Schema 后材料余 155,981 B。Fast 配置按 UTF-8 字节估算的材料余量为 187,325 B。保留旧出站全部正文并补齐新要求的正文，单正文数组需至少 229,965 B，按旧包装计约 264,580 B。使用独立配置把下一步放宽至 320,000 B 本地输入与 384,000 的项目估算容量，历史请求仍按各自原配置重建。实际 Fast 出站为 265,980 B，逐项核到原 30 段及此前要求的 25 段全部送达，Schema 相同。原答正式保存并由新 JVM 重开。原有 15 个切片编号保持，其中三项定义发生变化，按最终范围重新核定哪些既有审核可复用。新原答还索取 11 段此前未送达的冻结正文（目录合计 19,181 B），目录仍保持未完。只有原答确有后续同源正文需求且下一次实际完整送达，才在独立后继配置中增加可用阅读轮次，已派发的历史记录不变。 [实际 Fast 出站、原答和重开](../../.workspace/activity-process-real-continuation/resume-next/wider-activity/adb7bd92.actual-delivery.json)

最终验收分两轮。第一轮在同一冻结来源上续接当前真实运行，保留全部准确旧答及原来源，完成正式 Activity、Process 和独立重开。第二轮在第一轮真实通过后，从源码目录重新执行源码准备与冻结、前端与 Java 采集、持久化分析、材料组装和全部正式模型步骤，直至正式发布和新 JVM 重开。第二轮新建 Store、产物目录和执行身份，重新生成技术材料和 Fast 原答，旧冻结、采集、材料、检查点和原答仅作对照。逐项对照两轮覆盖范围、阶段终态、发布与读取结果，模型内容差异按实际原答记录。已有运行和账本保持。调用次数持续记账，工程故障修正后沿各轮准确持久化状态继续。

当前首趟正式 Activity 为 **402 条、2,607 处来源引用，30／49 包完整，19 包未完**。正式累计和两种查询均已在新 JVM 重开，上一版 394 条逐值一致，累计本身零派发且账本在累计前后逐文件相同。原 152 份切片证明完整携带。财务 `c72b9392…` 的四个准确切片，库存批量更新 `fc24fc6e…` 与财务单据查询 `9b033d37…` 各两个改变的切片均有真实 Fast 草稿、核对及重开，另五个准确旧切片已认证复用。Process 实际执行与从源码独立再跑待 Activity 过门。 [最新正式产物、守恒和新 JVM 回执](../../.workspace/activity-process-real-continuation/resume-next/wider-activity/finance-and-stock-cumulative.verification.json) · [165 份证明的正式准备](../../.workspace/activity-process-real-continuation/resume-next/wider-activity/finance-and-stock-cumulative.prepared.json) · [上一版正式累计](../../.workspace/activity-process-real-continuation/resume-next/wider-activity/current-price-and-adb.verification.json)

未完 19 包逐项核对已重开实际原答、此前实发正文及准确运行配置。仅在存在真正新正文或能证明首次把必要正文同时送达时继续，保留全部终态和范围。最大已验证实发选材输入为 `9ff0eca0…` 的 345,531 B，结果已独立重开，仍列有新正文；单包调整的容量与原配置各自留档。 [19 包下一步声明及摘要](../../.workspace/activity-process-real-continuation/resume-next/wider-activity/remaining-19-next-exact-wave.json) · [最大请求的正式重开](../../.workspace/activity-process-real-continuation/resume-next/wider-activity/next-selection-wave/9ff0eca0.reopen.stdout) · [同一源码实测耗时](../../.workspace/activity-process-real-continuation/resume-next/wider-activity/stage-wall-times-and-current-operations.json)

真实 Process 验收沿用最终 Activity 的正式配置及构建。若使用后继账本，验收同时核完整已封存父段、原四项未结算占用和后继段真实增量。从源码独立重跑时，正式 Activity 覆盖须为 `READY_FOR_PROCESS_EXPLANATION`，完整包集合须严格等于本次 Step05 的集合。完成首趟后启动独立目录，分别认证新源码、材料、模型请求、正式查询和固定模板产物。两趟均有真实 Process 回执后再生成对照。 [首趟正式验收入口](../../.workspace/activity-process-real-continuation/process-first-e2e/README.md) · [从源码独立重跑入口](../../.workspace/activity-process-real-continuation/from-zero-acceptance/README.md)

正式续接已通过原账本的保留校验。历史 1,892 次开始记录、观察、终态及 4 个未结算占用逐文件保持，建立后继时没有新调用。派发配置由后继回执同时绑定共享账本、全局并发和 Provider 并发。实际负例为沿用旧并发 6 的初次配置，28 项预检均在派发前收到 `CONFIGURATION_INVALID`，账本逐值不变。实际正例仅将两处派发配置按已核回执设为 2，原材料、提示、模型、输出设置和已存原答保持。首个已定稿切片完成正式预检、真实草稿与核对、保存及独立重开。三包合计 29 个最终切片，一份准确旧答待复用，其余定稿任务沿同一实际后继配置继续。 [旧账本守恒及后继回执](../../.workspace/activity-process-real-continuation/resume-next/wider-activity/continuation-accounting-successor.executed.json) · [原失败证据](../../.workspace/activity-process-real-continuation/resume-next/wider-activity/successor-config-preparation-rejections/) · [校正配置后的真实独立重开](../../.workspace/activity-process-real-continuation/resume-next/wider-activity/35ce4597-changed-scopes/wait-bill-depot-scope.reopen.stdout)

后继阅读和重开修复的正式构建有 73 项定向检查通过。真实 `adb7bd92…` 连续完整交付 55、66、71 段正文，新增段来自每一次实际原答的请求，三次沿用同一 Schema。最后一次 Fast 输入 298,803 B，原答返回 15 个最终切片且结束选材，已由新 JVM 重开。最终切片须逐值核对原审核范围才可累计。五个此前容量阻断的独立切片均取得正式结果并独立重开，包括 `4c3210a1…` 十条活动的零调用排序修复。 [71 段实发及最终选材](../../.workspace/activity-process-real-continuation/resume-next/wider-activity/adb7bd92.next-requested.actual-delivery.json) · [十条活动重开](../../.workspace/activity-process-real-continuation/resume-next/wider-activity/4c3210a1.entry-group-local-behavior.reopen.stdout) · [五个切片的准确累计入参](../../.workspace/activity-process-real-continuation/resume-next/wider-activity/five-exact-slices.assembly.json)

终态核对失败只在旧草稿覆盖最新准确范围时复用。真实材料价格切片的同名旧草稿缺九个当前必要单元，原核对曾出现 `max_output_tokens`，不作为当前恢复依据。完整 120,916 B 草稿请求已真实 Fast 执行，核对保存且独立重开，四个旧兄弟切片已定位。另一同阶段旧失败的已结束状态和原草稿已认证，后继选材尚未结束且更新了范围定义，须等新的最终范围核定。定向测试证明同范围可以只补紧凑核对，尚无对应的真实最终范围补核对已经通过。 [价格范围差异](../../.workspace/activity-process-real-continuation/resume-next/wider-activity/1a6248f7.material-current-price-scope-boundary.json) · [完整价格切片真实重开](../../.workspace/activity-process-real-continuation/resume-next/wider-activity/1a6248f7.material-current-price.reopen.stdout)

正式累积仍以原始 Activity 发布为基底，携带当前 292 条对应的精确来源声明。后续不把复合目录伪作原生基线。SLICE 的冻结运行请求绑定准确准备摘要，私有阶段保存现行完整计划，后续累计使用此身份且与只读重开共用原件核验。新选材保存真实原答和当时的准备，后继角色对应当时真实任务和同源材料。配置变化不能重启已完成角色。

当前账本余额仍按真实增量记录。后继段若继承未结算占用，先认证原物理尝试 ID 和当时快照，封存父段的新预占并保留未知历史。套用原六槽上限，四项仍占时最多两项新并发。各次派发前认证活动段及祖先，并账时继续按原段读取原尝试。真实作业日志与模拟作业隔离。

W0 已重核原 292 条目录、13 份固定原件和 5,195 个旧账本事件。W1 协调器 42 项定向检查通过，W2 的准备身份与新切片证据通过正式 Java 17 定向检查。W3 的共享账本 31 项用例通过。隔离副本用真实材料累计了 286 条活动，并用新 JVM 独立重开。本次隔离验证在两次选材、三次 DRAFT 和三次 REVIEW 共八次模拟启动后达到该结果，发布和重开共零启动。原 5,195 个事件逐文件核对不变。Process 的只读容量准备已用隔离 Fast 正式 CLI 验证，未创建 run、未写配置、未启动 Provider，且拒绝不完整 Activity。 [W1 定向测试](../../.workspace/activity-process-real-continuation/w1-activity-unit.log) · [W2 定向测试](../../.workspace/activity-process-real-continuation/w2-green.log) · [W1／W2 正式模拟回执](../../.workspace/activity-process-real-continuation/w1-w2-mock-acceptance.json) · [W3 账本定向测试](../../.workspace/activity-process-real-continuation/w3-carry-unit.log) · [W3 正式 Process 模拟](../../.workspace/process-readonly-preflight.5zJ1oA/formal-fast-process-preflight.log)

38 个未完成包中，两个包已有五个已核角色，另四个包产生五份待正式准备的声明，最多涉及八个新角色。其余 32 包按主要阻断归类：六包有准确终态切片但超限，一包有准确切片和原失败终态，六包有已择定的另一套范围但缺对应正式发布，五包选材无进展，七包耗尽原选材轮次，七包只有失败的旧选材。最后七包实发材料都缺入口与方法的编号对应，实际答复合计 54 个切片均未带入口编号。旧失败及额度保留。六个未发布包有 52 对成功私有草稿和核对，其中 21 对覆盖两个包的选择范围。计入覆盖仍须在原配置下重核每对答复，请求、计划、出处和已有正式值的对应都要通过。现有原生累计要求来源发布，捕获核对入口要求原核对未结算，所以这批已结算私有答目前不能直接进入正式累计。 [逐包核查和待准备声明](../../.workspace/activity-process-real-continuation/remaining-readiness/prepare-candidates.json) · [32 包阻断及 21 对原件](../../.workspace/activity-process-real-continuation/remaining-readiness/remaining-32-gates-and-settled-pairs.json)

W4 的第一批真实 Fast 续接已发布并由新 JVM 重开：两次实际选材，两个旧超限切片各一次 DRAFT 和 REVIEW。两个查询产物与正式落盘逐字节一致，累计 **294 条活动、1,818 处引用、12／49 包完整**。原 292 条及来源逐字段相同，不相关包的处置相同。5,195 个原账本事件不变，本批新增六份启动、观察和终态，原四个未结算占用保持。两个已保存选材的同一包仍有未结束范围，答复和理由继续保留。 [真实正式累计和账本回执](../../.workspace/activity-process-real-continuation/real/cumulative-first-actual.verification.json)

后续两个有容量缺项的包共核了七条历史同级切片。两条的实际请求与当前范围和表示相同。三条的最终范围相同，但提高容量会把历史压缩调用行变成带位置、实参等字段的完整调用对象，累计器不能用历史读过的正文证明它们读过新形状。余下两条的旧草稿与最终范围确有差异，同名旧产物继续保留。`material_update` 的最终范围已走独立正式准备，实际 DRAFT 正文为 101,310 B，原 25,968 B 草稿没有重发。涉及整包复算时，以能逐字认证的现行证据为准。补读完成的证据可部分累计，包级覆盖的提升仍需按所有最终范围认证。 [七条同级切片的实际输入与原件](../../.workspace/activity-process-real-continuation/remaining-readiness/two-packet-native-siblings.json)

W4 当前正式累计为 **298 条活动、1,868 处来源引用，12／49 包完整、37 包未完**。六个实际完成的切片均已累计。新 JVM 重开通过，正式查询文件逐字节等于落盘，原 292 条及各自来源逐值相同，无关包的状态相同。共 22 次真实 Fast 启动，对应十次选材、六次 DRAFT、六次 REVIEW，全部终态，无旧逻辑请求重发。原 5,195 个账本事件和四个未结算占用保持。`91167cf1…` 的第四次选材仍报告缺相关正文，所选编号仍为 98、无新增范围，已保存 `READING_PLAN_NO_PROGRESS`。 [正式累计、全部原答和最终账本回执](../../.workspace/activity-process-real-continuation/real/final-real-verification.json) · [选材四次原答和处置](../../.workspace/activity-process-real-continuation/real/selection-continuation-progress.json) · [实际新旧同级材料](../../.workspace/activity-process-real-continuation/real/real-activity-sibling-scope-comparison.json)

W5 已对实际 298 条累计运行 `--process-preflight`，在进入 Process 分片前返回 `PROCESS_DISCOVERY_PARTIAL_ACTIVITY_INPUT`，退出码为 2。前后账本事件、原未结算占用和正式 Activity 逐项相同。该结果确认真实阻断位于 Activity 覆盖门。 [实际 Process 准入回执](../../.workspace/activity-process-real-continuation/real/process-admission-checked.stderr) · [预检后守恒回执](../../.workspace/activity-process-real-continuation/real/post-process-admission-verification.json)

W4 可以独立于 W5 继续。先用真实 `X16` 样本证明，只有下一份选材适用已声明的正文顺序，原请求仍可逐字重开，且同一上一答复仍只有一个派发位置。另一条独立路径从一对已结算的真实草稿和核对开始，以错摘要和错切片为反例，检查只读重算、单次累计及新 JVM 重开。若通过，再按原最终计划认证剩余旧答。每条路径单独记录新请求、对账或原件差额，Process 依实际累计的完整状态进入预检。 [生产接线与直接验收](../modules/activity-explanation/saved-scope-continuation.md)

两份旧选材声明的兼容修复只限历史请求重建。五份实际已完成请求省略 `entries` 表，移除这一字段并重新跑原容量规则后，完整保存事件与五个原输入摘要逐字节匹配。第一份原请求选择历史输入形状，后续只有精确匹配才复用，准备下一未启动阶段时查询原形状的账本键。当前出站仍使用完整入口表。Java 17 定向测试 42 项通过，包含其他字段变化拒绝。单独固定的兼容构建已重开同一份 298 条累计，并分别认证两份、三份旧成功决定。`9ff0eca0…` 的四份新选材把超限范围拆开，最新已无切片超限，但第四次没有再推进，选材未结束。`d81f989a…` 的两份新答都请求 `X16`，两份实发输入及同配置的下一个输入都只有编号和目录，缺已存在的 16,467 B SQL 正文。实际程序也拒绝中途改容量的同链续接。两包均未进入草稿。 [原件逐字节证明](../../.workspace/activity-process-real-continuation/real/older-selection-request-byte-proof.jsonl) · [定向结果](../../.workspace/activity-process-real-continuation/real/older-selection-request-green.log) · [兼容构建原累计重开](../../.workspace/activity-process-real-continuation/real/historical-runtime-existing-activity.reopen.stdout) · [实际 SQL 请求重建](../../.workspace/activity-process-real-continuation/real/d81-selection-x16-request-proof.jsonl) · [容量配置检查](../../.workspace/activity-process-real-continuation/real/d81-selection-capacity-guard-proof.jsonl)

W4 当前共 319 条活动、1,978 处来源引用及 14／49 个完整包。两组范围的 21 对原草稿与核对通过原正式请求、Provider 收据、原答和已结算账本认证，零调用发布及新 JVM 重开。原 298 条活动和出处逐值保留，其他包覆盖不变，两组闭合的旧切片键仍留在历史发布。正式入口拒绝了错原答摘要。另有一次真实 Fast 选材送达 `X16` 的完整 SQL，保存后由新 JVM 重开，原答仍请求其他正文，保留该包未完整。当前累计保留 5,195 个历史记账文件、四个未结算占用，本段累计的 23 个新物理启动均有终态。 [319 条正式累计及对比](../../.workspace/activity-process-real-continuation/resume-next/settled-all.verification.json) · [21 对原答的独立重开](../../.workspace/activity-process-real-continuation/resume-next/settled-all.reopen.stdout) · [正文续接独立重开](../../.workspace/activity-process-real-continuation/real/d81-selection-priority.reopen.stdout)

W4 的三份原超限范围已用本地输入上限 181,000 B 真实执行，每份各一次 Fast 草稿和独立核对，分别正式保存及在新 JVM 重开。原冻结、输出预留、模型和账本沿用原值。累计时仍需核同包旧切片是否与当前最终范围完全对应。这三份阶段保存本身不改变 319 条正式累计的覆盖。 [正式预检、执行与重开](../../.workspace/activity-process-real-continuation/resume-next/capacity-candidates/receipts.bCawFb) · [319 条余下逐包范围](../../.workspace/activity-process-real-continuation/resume-next/activity-remaining-after-settled-publication.json)

W4 保留三道可独立验证的接线。用旧选材答和实际出站材料验证漏送正文，正常阶段已达到上限时只补一次可证明新增正文的选材。用七个已结算旧失败包验证入口映射回填及真正的失败续接，保住 14 个旧成功阶段和全部原答。用有真实尺寸断点的已结束范围验证按原合同替换超限切片，保持其他切片与出处。各包实际终态重新驱动准备、累计和预算。只有 49 个包的正式覆盖闭合后才进入 W5 真实预检与派发。 [七包失败与原 Provider 对账](../../.workspace/activity-process-real-continuation/resume-next/seven-terminal-activity-selection-proof.json) · [旧计划余下可认证原答](../../.workspace/activity-process-real-continuation/resume-next/alternate-finalized/evidence.json) · [当前仍不可执行的容量下界](../../.workspace/activity-process-real-continuation/resume-next/capacity-candidates/oversize-scope-capacity-and-source-boundaries.json)

原生答继续补正文的真实 `adb7bd92…` 已正式重开。新的完整请求送到上一答请求的三段 SQL。为装入这些正文，换出了 11 个之前送到的单元；新答请求这 11 个和另外 14 个单元，维持原 15 片和未结束状态。按实发编码，把已送入的 30 个单元和新请求的 25 个同时装入，正文数组至少 229,965 B，超过该 Provider 配置可用的 187,325 B。只加本地上限无法闭合。原 15 个审核结果仍在累计，不能按新未结束答覆盖或重发。原生已结算失败的 `a1d3dada…` 也已正式重开，新答给 11 个切片各自带回原入口编号，仍报告缺 3 段 SQL 和未解析调用，维持未结束。两次实发均为 Fast，两次原答保留。累计到这一点增加 31 个实发且结算的角色，5,195 个旧记账文件和四个未结算占用保持。 [正文逐值对照和容量算式](../../.workspace/activity-process-real-continuation/resume-next/body-priority-native/adb7bd92.delivery-and-answer.json) · [已结算失败续接独立重开](../../.workspace/activity-process-real-continuation/resume-next/settled-native-selection/a1d3dada.reopen.stdout) · [Fast 实际账本](../../.workspace/activity-process-real-continuation/resume-next/ledger-after-mapped-selection.json)

放宽容量的三片累计以 319 条正式结果的全量原来源，以及这三包的 22 项旧切片出处一并核对。正式准备得到 322 条、16／49 个完整包、零派发。此前 17 包是根据已保存切片的静态预计，现已订正。第三包旧 `batch-add-depot` 已审正文只有 `M15`、`M156`，同名最终范围另需 5 个实际单元，范围说明也变化。旧活动保留，不能借旧判断补足当前 280,761 B 的广范围切片。新修的同包明细继续进入累计，单头范围独立保持待处理。组合构建通过 68 项定向检查。 [322 条零派发正式准备](../../.workspace/activity-process-real-continuation/resume-next/capacity-cumulative/capacity-three-cumulative.prepared.json) · [同名范围的实际差额](../../.workspace/activity-process-real-continuation/resume-next/capacity-cumulative/batch-add-depot-real-scope-gap.json) · [组合定向验证](../../.workspace/activity-process-real-continuation/resume-next/scope-gates-targeted-tests.log)

322 条累计已正式发布并由新 JVM 重开。两种独立查询与正式落盘逐字节一致，2,025 处来源引用，旧 319 条及各字段与出处逐值相同。不相关包的覆盖相同，16 包完整、33 包保留未完成状态。此次累计发布、重开和查询共零派发，原账本事件及四个未结算占用均保持。 [正式发布、来源和账本守恒](../../.workspace/activity-process-real-continuation/resume-next/capacity-cumulative/capacity-three-cumulative.verification.json)

W4 的已结束超限切片定向续选已取得真实 Fast 回执。原十入口合包为 262,753 B。新的范围选择请求为 145,516 B，返回十个独立候选，保持 E1–E10，九片在当前本地约束内，库存查询一片仍为 153,357／127,744 B。原答报告额外未读内容，`finishReading=false`，正式保存及新 JVM 重开后仍为未完成。实际接线允许准确拆分，当前没有把选择候选冒充完成，也没有派发十份草稿和核对。`adb7bd92…` 的原 15 已审片不应因为剩余正文合包超限重读。最小剩余证据试验可从其已认证的 E1→M125→M48 单条调用开始。实际选择器目前仍按整包装配，该包也无法使用仅支持已结束超限切片的替代入口。此试验的单条结果无法证明原 49 包覆盖，更不能放行 Process。 [十入口正式选择和独立重开](../../.workspace/activity-process-real-continuation/resume-next/closed-scope-direct/entry-group-local-behavior.reopen.stdout) · [单条真实剩余证据薄验证](../../.workspace/activity-process-real-continuation/resume-next/body-priority-native/residual-scope-probe.md)

在同一冻结材料与现有投影器下，进一步复算 `adb7bd92…` 的全部 14 个真正未交付正文，保留两个入口完整正文、15 个已审范围及证据摘要、原方法与 SQL 位置、53 条真实调用上下文。完整候选请求为 124,553 B，较本地实际输入容许值还留 31,428 B。上一轮请求的另外 11 个单元均已在历史选择输入及已审核草稿中出现，由已审范围继续提供依据。该结果只证明材料可装入并准确回取。当前 CLI 仍只会从私有声明重建整包输入，既无这组独立待核范围的入口，也没有采用它作全包结束证明。保留现有完整范围及 Process 准入约束。 [14 段原文、输入摘要及来源核验](../../.workspace/activity-process-real-continuation/resume-next/body-priority-native/residual-fixture/adb7bd92-14-bodies.verification.json)

六个已有最终计划、此前确实没有对应完整答复的切片均正式预检通过。六份 Fast 草稿和六份 Fast 核对全部结算，六个独立产物均已用新 JVM 重开。三个受影响包的申报分别列 12、13、11 个最终范围，六个新增范围和另外 30 对历史原答共同交给正式累计复算，最终覆盖以正式结果为准。其中一对原答只有 Provider 与原生格式不同，严格规范 JSON 及真实请求均可核。新固定构建的 68 个定向测试包含等值格式正例、值与 Schema 变化反例。累计准备前的对账保留 5,195 个历史记账文件和四个未结算占用。 [六个切片的真实回执](../../.workspace/activity-process-real-continuation/resume-next/alternate-finalized/prepare) · [三包准确申报](../../.workspace/activity-process-real-continuation/resume-next/alternate-finalized/alternate-finalized-assembly.json) · [实际 Fast 账本](../../.workspace/activity-process-real-continuation/resume-next/alternate-finalized/ledger-before-cumulative.json) · [固定构建测试](../../.workspace/activity-process-real-continuation/resume-next/settled-scope-proof-targeted-tests.log)

358 条累计正式发布及新 JVM 重开均通过，2,264 处来源引用、18／49 个包完整，原 322 条逐值相同。三个受影响包中两个闭合，第三个剩 `account_flow_count` 和 `account_flow_balance` 的输入表示差异。两条旧审核的范围、单元及源码相同，已用原生产压缩方法把新展开的正文逐字节还原成旧审核输入。新私有采用规则只允许该正向对应，历史发布保持当前规则。另已在已有账本读取证明内按一次操作复用已认证结算状态，真实申报中 51 对旧答涉及 102 次精确请求身份核验；重复全账本读取的静态路径由 306 次减为 1 次，阶段实测另计。 [358 条正式守恒报告](../../.workspace/activity-process-real-continuation/resume-next/alternate-finalized/alternate-finalized-cumulative.verification.json) · [两条财务旧输入复现](../../.workspace/activity-process-real-continuation/resume-next/alternate-finalized/official-paid-body-compaction-proof.jsonl) · [账本读取路径对照](../../.workspace/activity-process-real-continuation/resume-next/settled-ledger-read-through/scan-count-evidence.json)

两条财务旧审核的原输入表示已从正式 CLI 累计、发布并在新 JVM 认证。最新 358 条活动文件与上一版逐字节相同，引用仍 2,264 处，完整包增至 19，余 30 包。定向检查 70 项通过。相同源计划和切片声明下，本次准备、执行、重开和两份查询共 642 秒，上次按回执时刻约 1,184 秒，采用规则和账本读取均有变化，以本次实际对照为准。对最新正式结果运行 `--process-preflight`，仍返回退出码 2 和 `PROCESS_DISCOVERY_PARTIAL_ACTIVITY_INPUT`，前后账本完全相同。W5 未真实派发。 [最新正式累计和出处](../../.workspace/activity-process-real-continuation/resume-next/alternate-finalized/retained-body-cumulative.verification.json) · [实际过程计量](../../.workspace/activity-process-real-continuation/resume-next/alternate-finalized/retained-body-cumulative.measurement.json) · [最新真实 Process 准入回执](../../.workspace/activity-process-real-continuation/resume-next/alternate-finalized/retained-body-cumulative.process-preflight.stderr)

三入口旧失败包 `cfbb44cb…` 完成入口表纠正及一次真实缺正文续读，两份 Fast 选材均已保存并独立重开。新答持续保留三条候选，仍报告未完。被反复报告的 `pluginOperator.getPluginFilePaths()` 是冻结 Controller 第 97 行调用的 Maven 依赖方法，已有代码图明确标出没有仓库实现目标。该外部实现边界与真实已有正文的交接分开记录。已验证发布目录仍是 358 条、19 个完整包。现有正式入口对 `adb7bd92…` 的 124,553 B 剩余证据输入尚无对应交接，保持原已审范围和全量准入约束，设计选择待定。 [三入口真实独立重开](../../.workspace/activity-process-real-continuation/resume-next/settled-native-selection/cfbb44cb-next.reopen.stdout) · [外部调用与冻结依赖](../../.workspace/activity-process-real-continuation/resume-next/settled-native-selection/cfbb44cb-frozen-external-call.json) · [剩余 30 包正式处置](../../.workspace/activity-process-real-continuation/resume-next/activity-remaining-after-retained-publication.json)

