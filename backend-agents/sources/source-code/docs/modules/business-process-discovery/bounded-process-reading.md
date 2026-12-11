# Process 全局判断与有界选材、核对

状态为**生产接线与 Fast 模拟正式发布及新 JVM 重开已通过**。已用正式 Java 17 构建对实际 283 条活动的新旧容量、同源文件目录与生产消费者进行零真实调用复验。每项证据见[实施验收](../../plans/activity-process-continuation-implementation.md)。正式 Process 仍要求已认证的完整 Activity 和同一 Step05；部分累计只供诊断、材料推演和零模型准备。

## 1. 现状与证明

现有 `DefaultBusinessProcessDiscovery` 按活动分片起草和核对，再全局合并。对分片路径，首片前已有合并及一次全局选材的容量门。选材把所有活动、文件索引、完整项目说明和候选一并送给模型。稍后每个候选的 `READING_CHECK` 又展开候选外其它活动来源组与全部文件。已有短活动编号与冻结文件选择器可以复用。 [现有分派](../../../src/main/java/org/sourceanalysis/app/analysis/knowledge/DefaultBusinessProcessDiscovery.java#L185) · [选材](../../../src/main/java/org/sourceanalysis/app/analysis/knowledge/DefaultBusinessProcessDiscovery.java#L288) · [候选核对](../../../src/main/java/org/sourceanalysis/app/analysis/knowledge/DefaultBusinessProcessDiscovery.java#L1210) · [容量门](../../../src/main/java/org/sourceanalysis/app/analysis/knowledge/DefaultBusinessProcessDiscovery.java#L1358)

真实 283 条 Activity 的原全局选材固定正文 **253,826 B**，可用 **123,203 B**。紧凑行和公用 Schema 枚举的离线方案，在算入目录回答与回退预留后仍超 50,216 B。原核对形状若候选只有一个活动，仅候选之外的导航和文件就至少 567,459 B。容量根因涉及两个出站消费者。 [正式阻断回执](../../../.workspace/java17-default-and-full-e2e.eRdtZW/activity-saved-resume/process-preflight-283-formal.json) · [正文归因与原核对下界](../../../.workspace/java17-default-and-full-e2e.eRdtZW/activity-saved-resume/capacity-relaxation/process-navigation-reconstruction.json)

将职责切成全局发现和对已冻结候选的文件选择后，按正常档现有 Provider 配置推演：

| 假设出站请求 | 实际编码及该次推演预留 | 可用正文 | 可用余量 |
| --- | ---: | ---: | ---: |
| 全局导航加最低目录答案及回退预留 | 146,278 B | 154,402 B | 8,124 B |
| 只给一个完整候选选材，含全部 686 文件及 1,280 个原出处定位 | 57,143 B | 143,735 B | 86,592 B |
| 核对仍重复较丰富的全局导航 | 144,088 B | 140,599 B | 超 3,489 B |
| 核对只展开当前完整候选，其它活动用可定位的简洁索引 | 103,519 B | 140,599 B | 37,080 B |

第一个与第二个分片的真实活动组成一个结构测试候选。它回转到准确 Activity ID，固定 Java 17 的现有选材和核对解析器均接受该结构，保有两端和角色，越界活动编号被拒。原冻结文件的三段出处可由程序按编号和范围回取，包含目录末尾的非空文件。结构样本没有宣称两条活动的业务联系，容量也只证明这一组准备形状。 [请求容量与回取](../../../.workspace/java17-default-and-full-e2e.eRdtZW/activity-saved-resume/capacity-relaxation/process-split-probe.json) · [已有 Java 消费者](../../../.workspace/java17-default-and-full-e2e.eRdtZW/activity-saved-resume/solution-derivation/process-parser-probe.json)

## 2. 生产输入输出

沿用现有 `BusinessProcessDiscovery.discover` 及正式 CLI，使用已有分片、合并、执行器、私有结果和发布器。在正式 Step05 新运行启用新私有读法。保存原任务合同选择、精确提示、Schema、请求和身份。旧冻结、旧私有阶段和旧公开目录沿其原合同读取。普通读取和独立导出仍取正式保存结果。

| 阶段 | 实际输入 | 实际输出与下一消费者 |
| --- | --- | --- |
| 已有分片与全局合并 | 分片保有自己的完整活动。合并看全局活动短编号以及各审过的分片目录 | 原标准化目录。包含候选、活动处置及作用范围，可提出跨片候选 |
| 全局判断 | 原目录、完整项目说明、原焦点问题、完整全局活动索引。活动卡含短编号、名称、用途、模型已识别的业务对象与术语、材料包及位置 | 保存 `systemAssessment`、`candidateChanges`、`oldCandidateDecisions`、`changedActivityDispositions`。候选保留名称、用途、范围、全部成员角色、上下文、问题。此阶段决定全局候选和旧候选保留或替换 |
| 每个完整候选选材 | 冻结的正式 `candidateId`、该候选所有成员和上下文、认证的完整 F 文件目录与 S 定位索引。F 保留能准确恢复的路径、行数、大小和原媒体类型，S 绑定准确原出处 | 现有 `initialReadingRequests` 结构加准确 `candidateId`，包括零项的明确处置。程序按候选批准的文件／范围读回原文，再交现有核对。结构扩回旧私有消费类型后复用取材 |
| 现有候选核对的新材料读法 | 当前完整包、成员角色、调查问题、阅读记录、实际摘录、原预览提示。其它活动只给索引与归属，用与选材同一份 F／S 目录供补读 | 保留现有核对输出字段、活动用法、保留的记录、补文请求和未决问题。只在结构化活动字段把短编号还原为正式 ID，再交现有核对解析及原文回取。最终完整包继续交 DRAFT、WRITE、RULE_REVIEW |
| 保存及独立重开 | 如上各次真实请求、结果和来源，现有原文及候选读包 | 现有 Process 公开五文件、活动处置和原出处，使用原 Publisher 与 Reader。同一候选使用同一真实结果键 |

不同候选可共享同一 Activity。每份选材结果只属于一个确定的 `candidateId`。全局判断负责新建、保留或替换候选，候选选材只负责找到该候选要读的材料。选材可在现有执行器按一个候选或多个完整候选组织批次。首个实现以一个候选作为容量与所有权单元，避免增加分页调度层。一个候选的活动成员与上下文即使来自多个分片也整组传递。

候选核对仍可提出成员、用途和活动处置的变化，沿用 `MaterialSelection.catalogWith` 的现有准确合并及冲突处理。全局处置依实际 Activity ID 唯一，存在冲突时保留实际意见并报告处置失败，禁止按哪个线程先完成决定。全局目录仍保留原分片与合并的职责。只有当对应批次准备完整，才执行真实阅读。 [既有旧候选解析](../../../src/main/java/org/sourceanalysis/app/analysis/knowledge/DefaultBusinessProcessDiscovery.java#L412) · [现有核对解析](../../../src/main/java/org/sourceanalysis/app/analysis/knowledge/DefaultBusinessProcessDiscovery.java#L1304) · [处置合并](../../../src/main/java/org/sourceanalysis/app/analysis/knowledge/DefaultBusinessProcessDiscovery.java#L4298)

目录共享表示是机械映射。内部程序按已认证来源确定短编号，短编号、范围与来源一一可回到原件。没有确切编号时照原规则拒绝，不按名称换号。选材和核对用相同索引摘要。关系、条件和其它业务含义继续由模型判断，程序只查结构、来源及允许的引用。

## 3. 两级容量门与实测要求

1. **首片前测已知范围与上界。** 沿 `availableInputBytes` 核实际角色、提示、Schema、配置限制、Provider 开销、推理及输出预留。保留分片和合并的现有 DRAFT／REVIEW 上界关系。若沿用当前算法，设全局请求可用正文为 `room`，固定正文为 `base`，原活动覆盖回退预留为 `fallback`，允许的单份合并规范回答上界为 `floor((room − base − fallback) / 2)`，同时受原合并和输出上限约束。两份预留覆盖起草和核对合并后的动态内容。实物形状中该上界为 22,173 B，最低结构答复为 18,111 B。**最低结构答复可装入只证明存在容量形状**。定向模拟需用内容非空、包含成员、状态、旧候选处置和问题的回答测证，还要验证最大接收上界。达不到时在首片前返回实际字节和压缩／分组差额。
2. **角色派发前核实际装配。** 全局判断拿到真实合并目录后再用真实规范字节检查。候选形成后，在其选材前核完整成员、目录及 Schema，核对前再按实得原文测其真实正文和 Schema。对当前尚未知的候选，首片前只能核固定开销和已冻结的选择上界。任何具体候选超限时，在该角色前保存准确失败。当前执行器遇异常会停止派发同批待处理任务，等待已开始任务返回，再报告失败。最小实现保留已保存角色，列明确切阻断项及未完成的兄弟候选，并保留没有终态的原占用。未具备完整处置时不发布完整目录。候选数、实际来源范围、最终合并正文不预先假定用户夹具大小，最后归并另按真实成品测量。
3. 单片也进入新选材与核对容量门。已认证的旧保存目录按旧冻结规则加载，可作为新读法明确指定的起点；新阶段创建新的有界角色请求身份，加载已完成的同身份角色不产生重发。普通旧流程及真实未知角色保留原规则。

每一角色沿用现有构造、返回值校验与私有 Store。现已登记 `PROCESS_GLOBAL_ASSESSMENT`／`process-global-assessment`、`PROCESS_CANDIDATE_MATERIAL`／`process-candidate-material` 和 `PROCESS_BOUNDED_READING_CHECK`／`process-bounded-reading-check` 三组任务及私有阶段。存储对新类别使用准确的阶段组合键，旧任务继续原规则。新 Step05 运行把角色合同与实际有效的 Process 容量、输出和形状配置冻结。重开或显式读取前件时核原配置。新路径的零派发容量拒绝为受保护的私有处置。 全局沿现有 repositorySummary 路由，候选选材与核对沿同一 processGroup 及实际候选序号。新范围的私有结果依规范字节和真实身份重开后，才交同一公开 Publisher。现有 Store 对任务类型有明确门，实施必须覆盖这一接点。 [提示选择](../../../src/main/java/org/sourceanalysis/app/analysis/knowledge/BusinessProcessPromptCatalog.java#L19) · [私有结果认证](../../../src/main/java/org/sourceanalysis/app/runtime/modeljob/PrivateModelJobResultStore.java#L3161)

同一角色保存后依完整输入指纹、原 Provider 身份、任务与阶段复用。新模式还要比较保存的出站 `input` 和重建请求的规范字节，再解析原答。同键声明存在但实际输入不同，留认证错误，不能用新派发掩盖。`singleDecision` 目前只在显式来源批次查已完成的决定。新模式的保存恢复先查准确目的批次可复用结果或已认证的显式来源，再考虑派发。独立重开硬禁 Provider。未知物理启动保持原预算行为，实际新增的选材角色计入同一项目账本。

正式 CLI 的 `execute-step --target repository-knowledge --process-preflight` 读取指定 Step05 和完整 Activity，复用正式 Process 请求组装和容量判断。回执包含两个输入 run、分片、已知角色及物理启动上界。此命令不创建执行 run、不登录 Provider、不预占额度。容量回执只证明当前配置能准备该请求，正式执行仍要认证实际账本，并在候选明确后逐次测量出站请求。未完成的 Activity 仍在准入前被拒。 [只读准备与 Fast 模拟正式纵切](../../../.workspace/process-readonly-preflight.5zJ1oA/formal-fast-process-preflight.log)

正式构建的同源 283 条实测分为六片。一个带内容的合并答复为 19,526 B，上界为 21,736 B。全局判断正文 107,642／153,528 B，逐候选选材 62,000／142,990 B，候选核对 108,618／139,208 B。同一核对请求可用正文少 1 B 时在回调前拒绝。真实引用及来源分别保存，正式 Fast 模拟产出的一条流程和一处出处已在无 Provider 的新 JVM 重验。真实 283 条样本仍是部分 Activity，容量结果不给予真实 Process 执行资格。 [容量实际回执](../../../.workspace/java17-default-and-full-e2e.eRdtZW/activity-saved-resume/production-continuation-implementation/process-real-input-capacity-summary.json) · [独立重开](../../../.workspace/java17-default-and-full-e2e.eRdtZW/activity-saved-resume/production-continuation-implementation/formal-process-module-reopen.json)

## 4. 开销与边界

本方案复用冻结源码和已保存 Activity。全局只建一份编号表，候选每次序列化自身正文和共用导航。其它活动的展开、文件全文枚举和旧原答全树重开均省去。新增的候选选材阶段每个待读候选可能增加一次实际阅读，所以缩小单次输入与总调用量分别计。使用现有并发和阶段结果存储，避免在所有候选待执行前同时构造完整请求副本。峰值内存、读取次数和时间按实际正式纵切计量，没有本轮实测收益可承诺。

## 5. 端到端通过条件

- 真实 283 条材料先完成零模型输入及来源守恒检查，保留 4,214 个原编号映射与 1,723 次实际引用，包括 Mapper 末尾游标和末尾实际文件。
- 模拟 Provider 实际收到全局和候选请求。特意让来自首片和末片的真实范围进入同一候选。选材和核对各自保存准确请求、返回、原文定位与结果，且错误 A、F、S 引用或缺／重复候选结果拒绝。
- 用同一批候选对照完整目录和紧凑导航。旧重复导航的超限维持，紧凑请求证明正例通过。覆盖单片、已保存目录、当次实际边界与加一字节。
- 走现有 Step05 正式 CLI、执行器、Publisher 和 Reader。写进程结束后用新 JVM 独立重开私有来源和五文件，一次比较相同活动、角色、原因、直读原文和引用。结论只来自实际取材和结构化结果，HTML 不参与验收。
- 真运行仍先等完整的 Activity 累计、真实全局目录的有效容量证明与独立授权。在队列规模确定后再给出调用节点、准确数量和闭环耗时。
