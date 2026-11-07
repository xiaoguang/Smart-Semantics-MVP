# 单条当前关系：正式CLI真实调用、采用与重开

## 范围与实际结论

承接用户“请你启动cli重跑”的明确授权，本轮仅执行第二层一条“付款明细—最终欠款回写”关系的说明复核。复用既有第一版本体、v24当前目录、两轮原答、准确来源和原共享账本；不重跑395项，不修改生产Java、提示词或Schema。

唯一入口为 `org.sourceanalysis.app.adapter.cli.SourceAnalysisCli`。正式CLI完成start、execute-step、具名采用的start/execute-step，以及新JVM的artifact HTML读取。没有用模拟Provider或回放旧回答冒充新阅读。

| 项目 | 实际结果 |
| --- | --- |
| 新真实模型调用 | Luna／low／fast，1次；原答完整562B，结构诊断为空 |
| 实际模型可见输入 | 431,090B（0.431090MB）；正文输入386,707B，Schema42,418B，系统段1,748B |
| 原稳定身份额度 | 原有2轮保留，追加第3轮；不得再启动第4轮 |
| 正式采用 | `APPLY`，仅修改`meaning`，采用阶段新增模型调用0 |
| 独立重开 | 新Java进程通过正式CLI artifact重新核来源、原答、接受决定及发布物，导出HTML成功 |
| 内容守恒 | 派生视图仅三处同目标的`meaning`镜像变化；所有其他值、数组顺序、图、公式、条件和来源完全相同 |
| 浏览器 | 实际看到新Luna说明、`billId → id`、原条件/动作/结果；采购订单属性和商品行仍能展开 |

真实阅读run：`analysis-run:85fc637269b432d9a8941b5d6d3b42de0001eb5b8adb28556fe5ad4e4f02dfc4`。

正式采用run：`analysis-run:8b0abaf356243d844550e49ccdf3ba60e370343777b43125d099b298da1fee26`。

工作与回执目录：`.workspace/ontology-current-record-correction-subplan-implementation-20261101/cli-live-20261102/`。全部请求、原答、冻结配方、接受声明、失败、命令和指标均保留；新HTML为 `business-ontology-cli-live-20261102.html`。

## 哪些由模型产生，哪些由程序和审阅承担

原说明为“付款明细触发采购入库单据最终欠款回写”。Luna实际返回：

> 付款明细关联业务单据后，在明细写入且单据存在、计算出的本次欠款不为零时，按付款金额更新该采购入库单据的最终欠款（last_debt）。

该文本原样采用，没有人工重写。模型引用本次实发的S11198（`saveDetials`）及S9438（`updateLastDebtByBillId`）。源码确有先写明细，再按billId取业务单据、在单据存在且本次欠款非零时调用最终欠款更新的逻辑；更新方法使用`debt - financialBillPrice`。这次只接受关系说明，不宣称完成全部金额算法、财务关系或业务目录的语义证明。

程序认证当前完整前像、历史、来源和原答，保持端点、连接、原support、条件、公式及正确兄弟；审阅只作具名接受决定。接受声明的作者是明确的operator声明，不冒充用户账户认证，也不是模型自签。

候选发布时为`PENDING_ACCEPTANCE`，旧图保持；具名采用后为`APPLY`。原记录整体候选/准入标签和全目录`WITHHELD`保持，不能将说明字段采用说成整份原答已正式准入。

## 失败、修复与不应误读的状态

首个采用run `analysis-run:3ce2e932ae3ee3f8a77d1112e50caf185775ff7aec35fd5e6f18437537f5ca8d`保留FAILED。原因是本轮输入生成错误：接受声明的`currentCheckpoint`误用了policy内的wire引用，实际接受合同要求metadata引用。两者指向同一原件，但表示不同；生产核验正确拒绝。

修正另存`operator-acceptance-v2.json`及`adopt-plan-v17-v2.json`，直接使用已签候选收据中的准确metadata引用；旧文件/旧失败不修改。回答、权限、端点、历史、候选摘要均未改变，未再次调用Luna。修正后正式采用和独立重开均通过。

发现并保留两个CLI观测缺口：失败的execute-step可以退出0但返回`lifecycleState=FAILED`，不能仅凭进程退出码判断成功；当前纠正摘要仍继承源批次的`COMPUTATION/CONTRACT_INVALID`，不能据此认定本轮PATCH结构失败。当前成功判定取真实run终态、当前纠正收据、原答结构诊断和独立重开，不改旧历史状态来制造成功。这两项留在Backlog，不为本次运行扩大生产修改。

## 实测与守恒边界

所有生产CLI JVM使用Java17、`-Xms128m -Xmx2g`，重型命令串行。

| 操作 | 耗时 | 峰值RSS |
| --- | ---: | ---: |
| 真实新请求start | 31.747秒 | 1,449,021,440B |
| 真实新请求execute-step | 41.004秒 | 1,344,380,928B |
| 首次采用start | 29.996秒 | 991,182,848B |
| 首次采用execute-step，输入格式错误 | 30.580秒 | 793,960,448B |
| 修正后的采用start | 30.812秒 | 790,032,384B |
| 修正后的采用execute-step | 35.640秒 | 884,310,016B |
| 新JVM正式artifact HTML导出 | 31.056秒 | 1,134,956,544B |

合计7次生产CLI JVM、约230.835秒Java执行时间；不包含输入核对、审阅、浏览器和文档时间。并非7次模型调用。峰值约1.45GB，不是全仓容量上限。

原预算目录1,030份既有文件无修改，只新增第3轮attempt/origin和原495共享池的一组start/observed/finished事件。独立采用和导出不再新增启动。完整派生视图逐值比较，仅以下位置的说明变化：

- `/effectiveCatalog/records/1574/meaning`
- `/effectiveCatalog/relations/191/meaning`
- `/presentationData/normalizedRecords/relations/3/meaning`

四条修复、三对采用、23条增量及全部其他来源/计算/图内容因上述逐值守恒而保持。不把这条关系的有限通过扩大为395项语义通过或原大计划全部关闭。
