# Activity 已保存范围续接与累计发布

状态为**已验证旧前缀、新选材、原切片核对恢复和已结算草稿／核对的正式累计**。最新固定 Java 17 结果有 358 条活动、2,264 处来源引用，保留上次 358 条活动的全部字节和出处。两条财务旧审核经准确输入证明计入覆盖，49 个包中 19 个完整、30 个未完成。累计、正式发布、新 JVM 重开及 Process 准入检查均为零调用。详见[实施和后续资格](../../plans/activity-process-continuation-implementation.md)和[正式累计回执](../../../.workspace/activity-process-real-continuation/resume-next/alternate-finalized/retained-body-cumulative.verification.json)。本设计隶属[原端到端计划](../../plans/java17-default-and-full-e2e.md#c2c3-剩余范围的收口设计)。

## 1. 输入、输出和现有接点

| 输入 | 来自哪里 | 输出以及谁消费 |
| --- | --- | --- |
| 精确的冻结 Step05 发布、源码与包清单 | 已有 CLI、Reader、运行请求及存储声明 | 同一份可认证材料交给选材、DRAFT、REVIEW、累计发布和新 JVM |
| 原配置、计划请求、按顺序保存的原答和阶段事件 | 私有任务记录、Provider 捕获和原共享账本 | 原选材前缀、准确的下一角色、可复用或仍未完成的范围 |
| 旧正式 Activity 和明确选入的部分发布 | 各自运行与检查点的原读取器 | 完整保留的活动和出处，以及按照当前最终范围重算的覆盖 |
| 恢复的核对原答 | 原请求、已验证草稿及可唯一归属的实际 Provider 捕获 | 一个有独立来源的核对恢复结果，原历史事件保持 |
| 当前明确选定的续接档位 | 完整认证后的现有配置。本批验证使用 Fast | 新请求和新指纹，仍受原共享账本的占用、余量及并发上限约束 |

`ActivityReadingCoordinator` 已有原材料编号、分页、选择校验、历史计划恢复和切片组装。`ActivityExplainer` 已有 DRAFT、REVIEW、精确旧草稿补核对及原答校验。`ActivityHistoricalReuseResolver` 已能按原请求和当前切片匹配阶段对。现有精确补核对 CLI 认证一个旧草稿，按原切片发布部分结果。已有累计入口仍按整包替换。后面的设计把复用集中到这些接点，沿用原执行器、私有 Store、Activity Publisher 及公开文件格式。 [选材](../../../src/main/java/org/sourceanalysis/app/analysis/interpretation/activity/ActivityReadingCoordinator.java#L79) · [历史阶段匹配](../../../src/main/java/org/sourceanalysis/app/analysis/interpretation/activity/ActivityHistoricalReuseResolver.java#L252) · [现有 CLI](../../../src/main/java/org/sourceanalysis/app/adapter/cli/SourceAnalysisExecution.java#L1473) · [整包累计](../../../src/main/java/org/sourceanalysis/app/adapter/cli/SourceAnalysisExecution.java#L2615)

## 2. 先给目录留空间，再补已选正文

### 2.1 真实反例与设计依据

用真实库存包前五次原选择重建末次实发请求，原请求总长 127,604 B，包含 51 份选中单元的正文，但可选目录为 0。仅提高本地限额到 160,000 B，现有程序把选中的正文增到 55 份，请求成为 159,626 B，可选目录仍为 0。原因在现有顺序：`readingPlanInput` 尽量填满已选正文，随后 `addAvailableUnitsToSelection` 才试加完整目录、精简目录，最终可能删除可选目录。

保留原请求已发送的 51 份正文，先留出空间放两份原导航页中的 265 个不同条目，再加相同的提示和 Schema，实测 151,342 B，余 8,658 B。使用原页分组的后备用例分别为 147,676 B、159,821 B，两页覆盖全部 265 个编号且保住 12 个入口正文。目录优先可以解决这个样本，分页只在更大输入的精简目录也不能装入时启用。 [真实 Java 重建](../../../.workspace/java17-default-and-full-e2e.eRdtZW/activity-saved-resume/solution-derivation/stock-navigation-probe.json) · [完整目录优先](../../../.workspace/java17-default-and-full-e2e.eRdtZW/activity-saved-resume/solution-derivation/stock-first-reserve-full-menu.json)

### 2.2 组装规则

1. 现有协调器一次生成当前选材输入。先放入口说明、需要理解当前用途的入口正文、原冻结的短编号、已选择单元的完整定位目录、当前切片定义、缺项与历史页状态。
2. 尝试完整可选目录。每个条目保留原编号、名称、归属和正文大小。全目录超限时，先尝试已有编号和名称格式。两种都超限时，按已冻结导航顺序给出有界目录页，保留当前页、总页数和未展示范围，页内编号仍指向原材料。若单个页也太大，按同一顺序切小目录页。最小请求也过不了容量门时留准确失败和材料范围。
3. 目录固定后，用余量按现有确定顺序装入其它已选完整正文。不能装入的整段正文在导航请求里标明，编号和原出处继续在目录中。突出的入口源码、原选择和当前范围不能被可选正文挤掉。最终 DRAFT 仍从冻结材料回取所选完整单元和必要调用边界。REVIEW 仍附实际 DRAFT。
4. 无论目录是完整、精简还是有后续页，程序只说明材料可见性、页范围和编号是否存在。阅读负责选择要看什么及是否结束。达到轮数或容量上限时，未完范围保持未完。旧提示、Schema、原页与历史请求按旧规则重开。只有新提示确需介绍页状态时才新增相应资源并绑定新出站合同。

容量逐请求核对 UTF-8 实际尺寸、提示、Schema 和当前 Provider 估算。原 DRAFT／REVIEW 本地约束仍按真实输入加草稿输出预留。当前两个单据切片的 160,000 B 配置仅用于这次续接准备。历史冻结和框架默认配置继续用原值。 [两片容量和实际原字节](../../../.workspace/java17-default-and-full-e2e.eRdtZW/activity-saved-resume/capacity-relaxation/verification.json)

选材编号已经登记时，正文仍可能留在冻结材料中。`d81f989a…` 的两份真实请求和下一份同配置准备均可准确重建。`X16` 在选中清单及目录里，真实 16,467 B SQL 正文均没有进入 `completeUnits`。程序先保入口正文和目录，再按原顺序装入其他正文。再次请求一个已在选中集合里的编号不改变它的装入顺序。现有续接校验把阅读容量与原配置绑定，单独提高本地上限会在组装前拒绝，且会同时改变切片容量口径。后来若补读这一项，先用实际组装证明必要正文已经可见，保住旧请求身份及原始答复。 [实际请求重建](../../../.workspace/activity-process-real-continuation/real/d81-selection-x16-request-proof.jsonl) · [两份原答](../../../.workspace/activity-process-real-continuation/real/d81-selection-x16-raw-proof.json) · [正式构建的容量配置检查](../../../.workspace/activity-process-real-continuation/real/d81-selection-capacity-guard-proof.jsonl)

下一次选材可显式声明 `bodyOrder=REQUESTED_MISSING_FIRST`。上一份已保存选材来自专用续接时，通过 `priorSelection` 指定。没有该引用时，复算认证的原选材前缀，从最后一份成功选材的原答与实发请求确定缺正文。输入取上一答的 `requestedUnitKeys` 和上一请求的完整正文编号。入口和导航目录先装入，再按原答顺序优先装入请求过但未送到的完整单元，随后补其他可选单元。来源映射、提示和 Schema 保持。没有可新送达正文时拒绝。普通位置耗尽且原导航已完成时，显式补交允许紧接最后普通位置，要求至少一段此前未送到的正文实际装入。已有尝试和原完成答复不通过此入口重发。准备摘要绑定新出站规则，同一位置仍共用派发锁。逐次重开使用各自冻结的正文顺序和容量，省略该字段的历史请求照原顺序重建。

每次保存的选择按它自己绑定的配置重建，变动只作用于尚未执行的下一份请求。导航页数、切片数和输出限制沿用原规则。若上一份请求明确因容量裁剪，原答又列有未收到的同源正文，放宽下一份请求的有效容量时必须证明新请求同时含上次实际收到的所有完整正文及新要求的同源正文。真实出站给齐 55 段后，`adb7bd92…` 的原答仍提出 11 段新的同源证据需求。若此时原导航已经完成且已到原轮次末尾，可用新配置增加后续轮次，只准备紧邻的下一步，仍须同时交付原正文与新请求的正文。重复索取已经交付的正文、缺少允许回取的 material 或交付不全均在派发前报出。旧配置的原终止位置不变。新请求沿用原问题和回答结构。已有事实、来源和独立核对按原保存证明读取，只有新上游回答或执行范围确有变化才准备对应下游角色。

`d81f989a…` 新请求正文为 155,541 B，正式准备摘要与隔离推演一致，完整包含 16,467 B 的 `X16` 材料单元。新 Fast 原答没有再请求该编号，仍报告其他方法和 SQL 正文缺项，选材保持未结束。这证明一次明确请求的材料得到交付，整包覆盖继续按实际阶段判断。 [正式准备回执](../../../.workspace/activity-process-real-continuation/real/d81-selection-priority.prepared.json) · [实物差异](../../../.workspace/activity-process-real-continuation/real/d81-selection-x16-priority-proof.jsonl) · [真实执行回执](../../../.workspace/activity-process-real-continuation/real/d81-selection-priority.execute.stdout)

## 3. 从原选择前缀准备准确下一步

### 3.1 准备和执行的区别

普通整包重试以新配置产生新任务键，可能从头选材。续接沿用现有 `execute-step --target flow-interpretation --material-run RUN --technical-config ABS_CONFIG`。私有声明选项 `--activity-continuation ABS_DECLARATION` 与整包重试、旧 `--activity-review-resume` 互斥。声明的操作为准备、执行或独立重开，目标是下一选择、精确切片、捕获核对或累计发布。准备使用禁用 Provider 的同一组装逻辑，给出准确目标、可核声明及请求摘要。执行只能消费准确准备结果，新的目的 run、原账本和同一冻结材料全部绑定。捕获核对、累计和重开始终走零派发路径。

1. 用原 run、原冻结配置、准确 Step05 发布、packet、原计划合同和原账本认证历史。原请求重建使用原分页、原短编号和原输入投影。按阶段顺序验证真实保存的请求、原答与有效决定。止于首个未确认阶段，保留后续材料供查，不跨缺项拼接历史。
2. 用该前缀还原选材集合、作用域、页序和已有问题。当前容量只用于未来请求。入口、必要单元、作用域文本、已选出处和实际正文有差异时产生新的准备身份。原答只能在其原已认证范围对应的角色上复用。正常档和旧 Fast 记录各按实发身份认证。
3. 按准确角色和原账本证据给出下一步。无预占且无实际 Provider 捕获时，依已有成功前缀准备一次新阶段。存在预占但缺终态时保留待核状态，不重发。存在已结束失败时保留原失败及原因，只有已有明确可重发范围才准备后继尝试。已保存准确有效答复进入复用。准备结果包含成员、执行意图、当前出站请求及摘要、原账本引用和失败原因。准备结果没有派发权限。
4. 按准确目标分派。已有草稿的精确 REVIEW 沿用 `--activity-review-resume` 的同档位、同容量合同。新 `SLICE` 接受旧计划中已冻结、两角色都缺的确切片，按 DRAFT→夹带实际 DRAFT 的 REVIEW 执行。新 `NEXT_SELECTION` 从原生旧前缀准备第一缺项。后继选材或切片以 `priorSelection` 的准确 run 和准备摘要重开各步实发请求、原答、冻结配置、账本和结果。最终片与原计划定义相等时仍核原任务身份。提升容量后新完成的切片有独立正式 run 及计划摘要，累计用 `kind=CONTINUATION` 引用，通过原阶段及发布核验后才关闭准确最终义务。原锁和账本规则保护执行，重开不触发模型。

针对未来派发的历史保护按原档位、原容量、原输出格式和原切片重建旧任务身份。读取原生 DRAFT／REVIEW 的已存回应及终态，并按原 run 的物理尝试键查只读账本。历史明确因容量无法形成准确最终片时，旧同名局部片仍保留在历史，不占用新最终片的任务身份。只有在旧最终片、旧失败或历史占用处理清楚后，才准备本批两个缺项。两种选材或切片执行意图按原 run、材料、计划和准确角色共用绑定与锁。配置路径别名、候选档位变化和重复执行不能形成第二份消费。独立重开按已有准备和绑定读保存结果。

### 3.2 两个实物怎样走

| 真实对象 | 核清的输入与状态 | 续接处置和可检查的输出 |
| --- | --- | --- |
| `91167cf1…` | 前两页可复用。续接起点只有 Activity 本地 `STARTED`，旧准确请求在共享账本无预占 | 正式 CLI 依次保存四次 Fast 选材。第二、三次各新增八、五个选择，第四次请求的编号全已在已选清单，无新增范围，保留 `READING_PLAN_NO_PROGRESS` 和原答。旧四个未结算占用保持 |
| `79e58a574…` | 真正启动并保存失败。原答符合实发 Schema，但空 `requiredUnitKeys` 被 Java 拒。两次实际请求都已给 M174，原报告 131,124 B 属于含入口与其它依赖的整片 | 先从原前缀重建整片实际出站材料。它按去除预留后的 127,744 B 本地正文比较仍超 3,380 B。只有确认完整输入与 Provider 估算后才能另选容量或从真实用途重新收窄范围。新结构合同将可执行切片的非空要求写入 Schema，材料不足通过现有 `unknowns` 和未完成范围表达 |
| 单据查询及补充处理两片 | 已有结束的原选材且准确最终定义。正式准备的 DRAFT 为 124,647 B 和 107,029 B，REVIEW 保守上界为 156,688 B 和 139,070 B | 两片各完成一次真实 DRAFT 和 REVIEW，并以精确范围纳入正式累计。旧同名记录继续保留，该包完成性由实际最终范围逐一推回 |

[旧请求和账本实物](../../../.workspace/java17-default-and-full-e2e.eRdtZW/activity-saved-resume/solution-derivation/activity-resume-same-scope-proof.json) · [本地事件写入顺序](../../../src/main/java/org/sourceanalysis/app/analysis/interpretation/activity/ActivityReadingCoordinator.java#L1383) · [真实派发前预占](../../../src/main/java/org/sourceanalysis/app/adapter/cli/SharedReadingBudgetProvider.java#L50)

## 4. 捕获原答的零调用恢复

`delete_user_business` 有退出码 0 及 2,422 B 核对原答。`begin_debt` 有 2,827 B 子进程原答及相符的输入与 Schema，缺父 Provider 的原终态。原校验器能重核两份，现行正式重开则要求原生阶段成功记录。用现有原草稿认证和回复校验处理捕获原答，按真实记录类型单独保存精确证据。 [两份原答回验](../../../.workspace/java17-default-and-full-e2e.eRdtZW/activity-saved-resume/unsettled-validation.json) · [现行阶段认证](../../../src/main/java/org/sourceanalysis/app/analysis/interpretation/activity/ActivityHistoricalReuseResolver.java#L737)

- 绑定原 run、任务、阶段、期次、材料检查点、原始账本及已保存冻结配置。
- 比对实际请求、`actualDraft`、提示和 Schema、预期 Provider 身份、原答摘要及捕获路径。重算现有结构与来源校验，保留实际输出和原处置。子进程捕获必须与原请求、帐号绑定和唯一一次执行对应。只凭原答内容相似或有 stdout 时继续保留缺项。
- `begin_debt` 的父 Provider 未留下终态。实物恢复独立依赖 P0 冻结的原始捕获清单与原子进程路径。程序核对提供的清单所列绑定和文件摘要。原始路径已归档时，仍由捕获清单的可信来历承担证明义务，互相匹配的另一组文件本身不能证明历史来源。
- 私有恢复回执保存上述事实、对应的真实终态是否存在以及正式恢复 destination。独立重开时重核原件与回执。原生阶段状态与原账本改动为零。已有有效恢复保存后再次运行只重开。
- 使用原草稿续接和 Activity 保存职责，无需另建恢复框架。实现时现有原生阶段成功义务继续适用于原生记录，新恢复份额由明确的不同私人处置分派，避免将旧失败补写成成功。

原运行已经完成草稿和核对但没落正式目录时，可通过累计的私有 `SETTLED` 来源声明传入准确包、最终片、原计划、原运行和两次原答。现有认证逻辑逐次核原出站请求、原答摘要、成功终态、已结算账本、原计划和原生保存结果，并从两份原答重算业务活动与来源。Provider 捕获与原生阶段分别保留原字节及原摘要。两份经过各自认证的原答的严格规范 JSON 值相同时可认作同一回答，允许空白和对象字段顺序差异。值、引用、结构或者请求 Schema 变化仍拒绝。(1f6a391f…) 的原草稿为实际捕获 4,928 B、原生保存 4,267 B，规范值相同。通过后作为该片来源直接进入累计，未证范围维持部分完成。累计和新 JVM 重开共用认证，从原账本读取，历史四个未结算占用不参与本分支。 [真实原件证据](../../../.workspace/activity-process-real-continuation/resume-next/alternate-finalized/evidence.json) · [原字节和真实内容反例](../../../.workspace/activity-process-real-continuation/resume-next/alternate-finalized/canonical-settled-green.log)

新选材已有正式终态且可独立重开时，累计计划可声明 `FINAL_SELECTION`，包括原运行、原配置、准确包和计划，以及最近选材的 run 和准备摘要。该路径认证完整前缀、实际答复及新保存的最终选材。已经认证的原草稿和核对按完整范围匹配后可直接计入；范围不一致仍按新范围列缺项，覆盖只能由现有累计规则计算。这样只为新选材发生真实调用时，可以不派发已经完成的草稿和核对。

新增累计可明确声明 `coverageBasis=EXACT_SETTLED_ACTIVITY_SCOPE`。如果当前唯一障碍仅是该片重派容量，且已认证的成品确切对应当前最终片的完整材料、入口及范围，原已完成结果继续计入覆盖，所需派发为零。同名范围变化、缺正文及其他业务阅读缺项继续阻断。旧累计省略该字段，按原规则重建，准备摘要覆盖新选择。

旧选材请求缺入口到方法的映射，且本地以 `RESPONSE_SCHEMA_INVALID` 拒绝的，直接 `NEXT_SELECTION` 可显式指定 `failedSelectionReservationId`。只接受原已结算尝试、实发输入与 Schema、原答及本地失败均认证通过的对应角色。新请求的入口和方法以冻结源材料为准，必须能映射每个原入口并保留相应完整正文。原失败保留，不作为成功前缀；未知或无终态、错包错答、原请求已有映射的尝试拒绝。EXECUTE、REOPEN 及后续累计共用证明，同一角色共用原派发锁。真实七包的旧请求和原答见[原件对照](../../../.workspace/activity-process-real-continuation/resume-next/seven-terminal-activity-selection-proof.json)。

终态 REVIEW 无回答时可用原合格 DRAFT 续接。`--activity-review-resume` 的私有声明提供原计划 `planJobKey` 和 `failedReviewReservationId`，同原 DRAFT 的实际捕获和原身份一起核对。须同时核原成功草稿、同一工作的原核对请求、已结算的物理调用、真实退出以及已认证的空回答。草稿须覆盖该计划最新的准确切片范围，即使历史旧片同名也不能替代。已成功核对或终态不明均拒绝。对旧非紧凑配置，后继 Fast 使用同模型和已有 `compactReviewJson` 提示，原 DRAFT、核对正文、Schema 和输出大小不变。只保存新 REVIEW，原失败和 stderr 保留。重新执行同一声明时认证已保存成果，无新派发；累计沿现有 `RECOVERED` 来源读取两份原件和新回答。这条路径保留旧预派发恢复的规则。真实两个旧失败的 58,554 B 和 80,455 B 请求均收到 `max_output_tokens` 且无最终答案，记录见[原请求与终态](../../../.workspace/activity-process-real-continuation/resume-next/wider-activity/five-native-residual-activity-evidence.json)。

## 5. 累计发布按源事实，完成性按当前最终范围

真实旧目录有 283 条活动和 49 包，其中 11 包完整。最近七份独立发布的 Activity ID 与旧集合无冲突，证据范围与入口有重叠。单据列表同一入口有七条累计旧活动和一条独立恢复活动。历史同名片用六个源码单元，当前最终同名范围需要十七个。现有公开一致性检查仅凭切片名可以接受这个人为错误完成声明。真实旧产物继续保留，新的完成性必须用当前切片的实际输入和已认证答复确认。 [真实累计对照](../../../.workspace/java17-default-and-full-e2e.eRdtZW/activity-saved-resume/solution-derivation/activity-resume-same-scope-proof.json) · [现有检查的直接反例](../../../.workspace/java17-default-and-full-e2e.eRdtZW/activity-saved-resume/solution-derivation/activity-coverage-seam.json)

1. **认证输入所有者。** 累计准备只接受明确列出的旧主检查点、部分发布及当前有效原计划。逐一用所有者策略读取，核同一个冻结来源和准确 Step05 发布，核各自运行、任务、包、入口、切片正文、来源和已保存阶段。范围相同与否以已认证的定义、正文和入口为依据。合法活动同 ID 同值只登记一次，来源关联完整留存。同 ID 异值必须保留原处置并拒绝覆盖，继续独立分支。不同 ID 的活动继续各自保留。
2. **计算覆盖。** 当前计划有终态且关闭了导航后，才可列完整义务集合。每个必需最终范围只用与它实际匹配的审核产物或者现有合规的明确未解释处置。空证据、未读、断点、容量阻断与答复缺失仍有各自处置。公开切片标签只是展示。共享入口要核其在所有相关包的义务。覆盖改为完整必须能从准确范围推回；活动行数、新旧同名或别的切片有未解释条目均不构成当前范围的证明。
3. **保存与独立认证。** 用既有私有结果／回执 Store 保存一个累计派生声明，绑定目的 run、Step05、精确父发布、实际切片证据集合和覆盖推导摘要。公开仍用原 Activity 两个文件和 Publisher。独立 JVM 从已有保存入口重开时，按声明重建并与正式结果比较。私有结果保留原回答顺序，Publisher 对外层活动列表按 `activityId` 排序。重开比较按同一活动身份排列后检查完整值，活动内步骤、有序引用和各对象内容保持严格相等。真实 `4c3210a1…` 的十行活动原先因这一外层顺序差异无法重开。普通历史公开读取继续原规则。对于新累计运行，复用查询／Process 准入接点识别已声明的累计来源并认证其私有证明；仅公开 Reader 的同名检查不能给新累计运行授权。先从现有不可变运行声明或已存执行身份找可认证的累计标记。新运行必须同时能找到这一标记及它指向的证明。缺证明或摘要不符就拒绝新累计认证与 Process 准入，不能因为找不到回执而退回历史分支。如果现有声明无法可靠区分，实施最小的私有身份绑定并补直接反例，公开文件格式不变。

验收同时报告正式输出和完成性。部分累计可发布及查询，它的未完成包正常阻断 Process。全覆盖要求原包和入口的准确集合、每个最终义务及可追溯来源。它说明流程完成和范围有处置，业务解释、遗漏与分歧仍呈现原模型观点。
