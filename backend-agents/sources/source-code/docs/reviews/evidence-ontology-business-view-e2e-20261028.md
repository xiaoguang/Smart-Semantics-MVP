# 已有证据与原答的正式E2E复跑回执

状态：**本次复用原答的正式E2E已执行结束，发布、独立重开、来源／内容对照及HTML交付完成。** 发现一项CLI摘要阶段标签错误，尚未改生产代码；历史业务合同和准入边界均保持。当前结果不代表重新调用Luna完成全新识别，也不代表395项全部语义通过。

## 本次范围与正式运行

沿用[已完成迁移计划](../plans/evidence-ontology-business-view-production-migration.md)，从同一冻结来源、历史证据／原答／审阅决定，经现有Java `bin/source-analysis`完成能力发现、准备排队、执行发布、状态查询和artifact导出；另由独立新Java进程经生产Reader核完整私有来源和公开投影。395是来源任务分母，plan-v5新增阅读tasks为空；不重跑源码分析或395项阅读，实际新增业务模型启动为0。所有新增开发／审查调用fast；历史原答的真实配置不改。

新run：`analysis-run:d307af5809a65f9b2ca8ba1ba63bb79814193ea870630abdf3af09bd2af2bf24`。使用原冻结formal-config-v7、plan-v5-acceptance-v4及e216配方；重复start产生独立新run，没有覆盖旧run。E最终输出仅作比较，不作派生输入，不手工补业务后像。

新发布地址为repository-knowledge／ontology-catalog-publisher／module6／上述run，receipt为`module-receipt:7e9fb2eb56281fce0bf549f3eceffd0e6e3f31b7f6c6b71af271386a81d1448e`，SHA-256 `67fbcb1f05d54bbb45d52d1aace1e4b0bf0f18056ce223acc5a88548bf44ea53`。producer-v7实际安装原五文件：catalog、refinement、coverage、source-map、admission。准确引用保存在本轮publication-reference.json。

## 实际结果与守恒

- 执行返回FINISHED；新进程Reader及E内容对照通过，旧原件全部保留。实际69对象面向中有27主对象、19内容入口；191关系、1565显示记录、605属性、146维度、56主题及6场景保持。不能把对象面向或来源条目数当作业务主对象数。
- 1674原始记录、23条原句及36见证保持；私有重开派生视图的memberEvidence有3518条成员／来源血缘记录，包括原图边；这不是source-map JSONL行数。来源／原答、模型作者、有限源码审阅及程序操作分别保留。
- 新旧公开catalog、coverage、admission逐字节一致。新HTML也与此前正式HTML字节一致，但有独立的新run发布收据，未把旧run改名冒充新run。
- 全604个当前Java生产源码，经初始完整源基线＋最终迁移覆盖逐项核对，0未知／缺失／漂移；54份当前资源与使用的构建逐字节一致，1467个冻结编译产物、4个正式输入及132个受保护历史输入无漂移。测试辅助类按当前修订源码单独编译为JDK17隔离类，应用编译产物不改；未跑全仓testCompile／测试。
- 整个新run的model-jobs目录不存在，计划新任务／业务预算均为0。共享预算账本不含逐run事件身份，因此不伪造其逐run差额，也不重置历史累计额度。

本次无新模型请求，“模型输入上下文MB”不适用。HTML文件大小是发布文件大小，与模型上下文、Java堆分别计量。

## 执行、合同、语义和准入分别判定

| 层次 | 实际状态 | 含义 |
| --- | --- | --- |
| 本次执行 | FINISHED／executionComplete=true | 新运行及发布结束 |
| 本次零阅读细化合同 | refinementExecutionComplete=true、refinementContractComplete=true | 新派生产物自身完整 |
| 保留的父业务范围 | contractComplete=false、requiredScopeComplete=false、semanticReviewState=CONTRACT_INVALID | 历史缺项／无效状态未被迁移覆盖 |
| 正式准入 | WITHHELD；sourceReviewed=NOT_ASSERTED | 程序一致性通过不自动变成业务审定通过 |
| 新模型实时识别 | 未执行 | 本轮不证明非零v2 CLI读取／采用通路已开放 |

## 实际耗时与内存

重型命令显式JDK17、最大堆8GB，严格串行；两次轻量inspect单独设最大堆512MB，其代码路径只读取状态／已存请求／终态输出，没有重准备材料。

| 命令阶段 | 实际耗时 | 最大RSS（字节） | 峰值footprint（字节） |
| --- | ---: | ---: | ---: |
| 正式准备／排队 | 430.72秒 | 8,728,829,952 | 9,375,633,408 |
| 执行／发布 | 769.48秒 | 8,558,931,968 | 9,388,441,600 |
| 独立重开／内容对照 | 242.96秒 | 7,679,393,792 | 9,350,803,456 |
| 独立HTML查询导出 | 556.22秒 | 8,794,775,552 | 9,399,365,632 |
| 准备期间状态查询 | 1.13秒 | 87,236,608 | 74,063,872 |
| 终态查询 | 0.94秒 | 88,657,920 | 75,489,280 |

四个重阶段合计1999.38秒，约33分19秒；从首个CLI启动到本轮验收收据约38.63分钟，含阶段间核对。两次查询只需约1秒／87—89MB RSS，不用该局部值代替整链内存。

本轮使用同一实现，没有新增性能修正；不同运行的时间／RSS波动不能当作优化A/B。高内存、父结果重复重开和HTML查询再次核验大基线仍开放。没有通过取消来源检查、截断数据或改小范围换性能。

## 实际单文件HTML及页面检查

[业务本体全景－E2E复跑版](../../.workspace/business-view-e2e-20261028-01/share/业务本体全景-E2E复跑版.html)：5,016,101字节（5.016101MB），SHA-256 `ff684349fdaf21bf200b9cfc0a0980cd01b05429c198ae127a027e9b23fb6896`。直接来自新run的正式artifact查询；脚本和样式内嵌，无外部资产、私有本机路径或raw。旧HTML保留，预览副本仅做逐字节复制。

新IAB标签实际载入新文件，默认全景首位；重新点击全部13类别目录，计数依次为主对象27、内容19、观察9、支持14、关系191、属性605、动作127、规则192、基础量175、指标46、维度146、过程6、影响8。采购订单唯一目录入口可展开属性及商品行；请购承接卡可见linkApply／linkId、约束、动作和结果；付款引用卡可见bill_id及条件；调拨目录分别打开depot_id与another_depot_id及各自条件，没有互换。页面检查没有新增业务结论。

此前63视图打开／范围标题／非空图及脚本回执，在HTML完全相同的前提下复用；不写成这次又逐页重做了63次。密集SVG指针命中邻线／节点的已知限制仍在，目录选择和聚焦Enter可准确定位；本次没有改布局或用业务数据变更掩盖展示问题。

## 新发现：CLI结构化摘要的阶段标签错误

本次start、execute-step和inspect的真实JSON均把已知ontology-refinement标成stage=COMPUTATION，scope覆盖也按后台计算描述。实际新run-request与此前成功run的JSON完全一致：ONTOLOGY_ANALYSIS／CATALOG、395来源任务及同一冻结v13配置；plan-v5新阅读tasks为0。运行目标与派发没有排错。

根因是SourceAnalysisCliCommandResult只按scoped CATALOG粗分阶段，没有消费实际refinement目标／受绑定计划。通用薄修应使摘要从真实操作目标或已核配置获取语义阶段／覆盖标签，并补scoped refinement JSON反例；保持现有request／output和历史结果，不依据错误标签反向改派任务。该问题影响CLI／Skill对阶段的解释，未观察到本次本体结果回退。已登记backlog，本次不修改生产代码。

## 保留边界和实物

八项补答菜单、六条历史key映射、v2非零CLI新阅读／提案发布、自动语义判同及完整算法证明继续开放；395全语义未验收。来源材料选择的充分性不能仅靠结果一致证明。

本轮全部输入引用、CLI JSON／stderr、计量、校验类、正式五文件安装引用、三份公开载荷副本及独立Reader收据、HTML及浏览器回执保存在`.workspace/business-view-e2e-20261028-01/`。核心回执为e2e-receipt.json、publication-reference.json、final/formal-comparison-receipt.json、html-preflight.json、browser-check.json；final内含私有原件，不能作为公开预览目录。本轮仅public share目录用于预览，不改生产源码／资源、旧原答或既有正式输出。
