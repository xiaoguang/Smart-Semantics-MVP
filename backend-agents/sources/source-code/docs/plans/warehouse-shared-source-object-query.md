# 以两条原关系和共同冻结出处查询已签认对象

2026-12-01，项目用户确认 U180（`a21c59b4…`）和当前库存计算（`2893bb4e…`）这两条定义指向同一仓库主档。签认范围仅限本次正式目录内的主档定义。两个库存行、原关系、查询范围及权限条件各自保持。新只读合同在三个既有生产类内实施，沿用正式 CLI 入口。 [签认范围及正式记录](../reviews/u180-current-stock-warehouse-signoff.md) · [本轮证据回执](../../.workspace/section17-20261129/u180-warehouse-signoff/shared-source-design-probe.json)

## 真实材料推演

| 原关系 | 已核实的端点 | 原关系引用 |
| --- | --- | --- |
| `201093a4…` | U180 库存行 `74b0f63e…` → U180 仓库 `a21c59b4…` | U180 原答 `/ontology/relations/1/evidence/0` 中的 `S12514` |
| `bd89b57e…` | 计算库存行 `e048e998…` → 计算记录仓库 `2893bb4e…` | 计算原答 `/ontology/relations/1/evidence/0` 中的 `S12514` |

程序在两份原始捕获中分别验证关系的摘要、原始类型化两端和引文。两次 `S12514` 均定位到同一冻结快照内 `MaterialMapperEx.xml` 的同一物理片段，文件 SHA、UTF-16 范围、片段 SHA 一致。关系所引句在该片段内唯一连续，均落在 XML 第 846 行、原文件 UTF-16 偏移 `38999`、长度 `78`。正式来源映射也登记了这个物理片段。原式用 `mcs.depot_id=d.id` 关联 `jsh_depot`。人确认主档同一，程序核对该确认引用的两个关系和出处是否真正对应。 [原关系和偏移实测](../../.workspace/section17-20261129/u180-warehouse-signoff/shared-source-design-probe.json) · [冻结 SQL](../../.workspace/ontology-source-to-final-unattended-20261129T021253Z/maven-source-copy/jshERP-boot/src/main/resources/mapper_xml/MaterialMapperEx.xml#L841)

本轮扫描了正式目录的 150 条关系，两条仓库之间的直接关系数为零。现有 `ontology-object-group-review` 继续要求已登记直接关系的两个类型化端点等于批准的两个成员。给旧入口只传其中一条库存关系，仍应拒绝。 [现有直接关系检查](../../src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyReviewedComposition.java#L9877)

## 最薄的合同和接点

保持同一 `inspect --object-group-review` 调用方式。为这类依据增加一个封闭声明格式 `ontology-object-group-review-with-shared-source`。原格式及其错误路径保持原有行为。新格式复用运行、目录摘要、具名决定及两个成员前像校验。新 `evidence` 固定含两项，各自声明成员原地址、一条原关系的完整起源和原关系内的引文指针 `/evidence/<index>`。再固定期望的共同物理来源引用、片段摘要、原文件引文范围和引文摘要。声明中使用来源引用和摘要，正文从已认证材料读取。

1. **`OntologyConfiguredRuntime`** 沿现有正式 `ONTOLOGY_CATALOG` Reader 打开目录。仅新格式需要在本次 Reader 的既有原生核验回调取得同一次重开的 `VerifiedNativeReviews`。先完成现有发布物、原答和来源校验，成功返回才把它交给查询派生。全程一次 Reader 重开，凭据限本次操作。没有已认证的原生重开结果就拒绝。 [CLI 的声明接点](../../src/main/java/org/sourceanalysis/app/adapter/cli/OntologyConfiguredRuntime.java#L882) · [现有发布校验](../../src/main/java/org/sourceanalysis/app/runtime/OntologyArtifactReader.java#L2517)
2. **`OntologyNativeReadingHandoff`** 在认证过的交接对象上增加窄查询。按原关系地址和指针取得原答引文，从原关系所属任务的 `taskSourceAliases` 解析到 `codeUnits`、`sourceUnits`，同时校验任务可读、原答锚及任务对该出处的登记。逐条验证原文中唯一、连续的匹配位置。只返回两处物理和引文元数据，复用本次已认证的材料，避免复制整个材料包。现有公开来源映射能证明物理片段存在，任务内别名仍由该认证对象解决。 [任务别名及原文认证](../../src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyNativeReadingHandoff.java#L1314)
3. **`OntologyReviewedComposition`** 使用两条不同的正式关系，每条必须准确指向自己声明的一个成员，且两端与原类型化引用一致。两个库存行仍是两个原记录。要求两个引文落在同一冻结快照、文件、物理片段和确切引文位置，并逐项核对声明摘要。然后复用现有共同入口计算。新查询输出在 `identityEvidence` 中返回两条原关系的引用以及共同出处，正式关系内容仍逐条出现在正常的关系列表中。沿用公开输出检查，公开结果只含相对出处和现有引用，原答正文沿原授权入口回查。 [现有入口及原关系输出](../../src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyReviewedComposition.java#L9872)

这次接线涉及三个现有生产类和一个现有定向测试类。目录格式、Publisher、正式 Reader 的原校验、账本以及 HTML 无需改动。输入校验以成员、关系和物理来源为准，避免把仓库名称、表名或案例 ID 写进程序。新格式独立标识输出，旧直接关系输出保留原字节合同。 [测试接点](../../src/test/java/org/sourceanalysis/app/artifact/OntologyAllRecordsConfiguredRuntimeTest.java)

## 实施及验收顺序

| 步骤 | 实施和通过条件 |
| --- | --- |
| P0 冻结两边前像及直接反例 | 用本回执生成仅覆盖这两条定义的具名声明与预期 SHA，固定旧目录和商品查询原件。先证明旧格式收到任一库存关系时拒绝，另确认该关系不能被改造为直接对应关系。 |
| P1 打通认证与最小正反例 | 在现有定向测试扩展新旧正例。用两条原关系和同段、同处引文证明新格式可通过。错误端点或所属任务、相同 `S` 号但不同物理位置、相同文字但不同片段、引文缺失、不连续或不唯一、摘要漂移、重复成员都应拒绝。实际覆盖与待补反例见审计。旧直接依据缺失或端点不符仍拒绝。 |
| P2 正式 CLI 与独立新 JVM | 用固定 Java 17 正式构建，两条仓库原编号分别查询，同一声明下的两个结果逐字节相同。两个库存行、两条原关系、各自规则和出处可分别回查。当前目录仍为 149 对象和 150 关系，只有本次声明的查询视图为 148 个入口，其余 12 条仓库各有原入口。再用旧商品声明核对输出与发布验收值逐字节一致。只跑直接测试，重型查询串行。 |
| P3 守恒及部署记录 | 比较原目录、原答、正式来源、账本及 HTML 摘要。新增模型调用为 0。记录真正拒绝原因和独立重开结果，再按既有正式构建流程处理部署。 |

## P0—P3 验收结果

- **P0 和 P1 通过。** 旧直接关系合同收到一条库存关系后退出 2。旧直接关系和新共同出处各一项定向测试通过。正式 CLI 执行三份独立反例，交换两条库存关系、改错引用指针及改错声明中的片段摘要均退出 2，且无部分查询结果。定向测试另验证两个不同任务的同号别名对应不同物理片段、未登记片段、重复引文、原定义摘要漂移及缺少认证结果。 [定向测试](../../.workspace/section17-20261129/u180-warehouse-signoff/acceptance-20261207/direct-tests.log) · [正式反例和实测耗时](../../.workspace/section17-20261129/u180-warehouse-signoff/acceptance-20261207/verification.json)
- **P2 通过。** 两个原编号在独立 JVM 中退出 0，耗时分别为 88.009 秒和 82.440 秒，JSON 逐字节相同。共同入口返回两份原定义和全部 10 条相连原关系。两条库存行仍各指向自己的仓库编号，逐份核对两答的适用范围和各自四条原规则。正式目录保持 149 个对象、150 条关系，本签认查询返回 148 个入口，另 12 条仓库定义各有原入口。商品旧声明以同一具名构建重开，与旧发布验收输出逐字节一致。 [U180 查询](../../.workspace/section17-20261129/u180-warehouse-signoff/acceptance-20261207/warehouse-from-u180.stdout) · [计算记录查询](../../.workspace/section17-20261129/u180-warehouse-signoff/acceptance-20261207/warehouse-from-computation.stdout) · [旧商品查询](../../.workspace/section17-20261129/u180-warehouse-signoff/acceptance-20261207/product-unchanged.stdout)
- **P3 通过。** 2,244 份受保护原件与上一版回执、当前验收前后逐摘要一致。账本开始、观察、结束各为 232。模型启动增量和新增关系数均为 0，原 HTML SHA-256 相同。正式 Java 17 构建以具名声明交付，本次保持工作区默认构建。 [Java 17 构建日志](../../.workspace/section17-20261129/u180-warehouse-signoff/acceptance-20261207/java17-build.log) · [原件、规则和账本回执](../../.workspace/section17-20261129/u180-warehouse-signoff/acceptance-20261207/verification.json)

## 补充正式查询验收

2026-12-09，以同一具名 Java 17 构建分别查询共同编号、省略 `--object-ref`、按 U244 组外原编号查询及旧商品回归。四项独立 JVM 均退出 0。前两项与 U180 基线逐字节相同，U244 返回一个原定义和五条原相连关系，原端点和出处逐值相符。查询索引为 148 项，其余 12 条仓库均为独立入口。旧商品输出逐字一致，2,244 份旧原件及 HTML 摘要保持，旧账本开始、观察、结束各为 232，本阶段模型启动增量 0。 [四项正式验收回执](../../.workspace/warehouse-query-extended-20261209.TbtH6i/verification.json)

## 上一次从源码运行与续接基线

固定仓库具名 Java 17 构建，在独立新目录冻结原始源码并完成 Java／前端、MyBatis／SQL 及入口证据。新 Java 扫描处理 339 个入口，335 个成功、4 个定位失败，这 4 个入口均不在本次模型实际选择的 17 个端点中。第一轮 LOCAL 40、REFERENCE 16、COMPUTATION 17、BUSINESS_BINDING 3 次。第二轮 76 组首读和盲核对，合计 228 次真实调用全为 GPT‑6.1 Terra／high／Fast，账本全部结算。没有空 LOCAL 需额外阅读。 [新技术产物回执](../../.workspace/ontology-warehouse-fresh-20261209T014501Z/technical-runs.json) · [Fast 全角色与正式产物核验](../../.workspace/ontology-warehouse-fresh-20261209T014501Z/ontology-release.json)

**上次正式 CLI 全链续接通过，一键无人值守未通过。** 编排完成扫描与首轮后，在第二轮计划生成命令已退出 0 的情况下，因只接受旧 `saved-model-with-native-record-refs` 而退出 1。当前构建生成的是 `saved-model-with-native-record-refs-and-endpoint-definitions`。保存原失败回执，验真同一计划和 76 个已有调用后，直接以正式 CLI 用原样计划续接。续接退出 0，发布后五项产物由独立 JVM 重开，读回新增调用 0。正式发布验收回执为 `COMPLETE`。从启动到续接验收约 2 小时 18 分。原失败脚本和回执作为历史证据保存。 [原一键失败日志](../../.workspace/warehouse-query-extended-20261209.TbtH6i/e2e-launcher.log) · [正式续接日志](../../.workspace/warehouse-query-extended-20261209.TbtH6i/e2e-continuation.log)

采购与财务样本主干可回查。待入库样本仍有原答漏识别和错端点，均未采用。新 HTML 两层模板的非数据字节与旧样本逐字节一致，内外两层的 865 条原记录与新 JSON 实值相同。旧 2,244 份受保护原件、旧账本和 HTML 前后摘要保持。 [业务样本核对](../../.workspace/ontology-warehouse-fresh-20261209T014501Z/business-sample-comparison.md) · [HTML 出口核验](../../.workspace/ontology-warehouse-fresh-20261209T014501Z/template-readback-verification.json) · [旧件最终快照](../../.workspace/warehouse-query-extended-20261209.TbtH6i/protected-after-e2e.json)

## 当前一键入口与正式验收

一键编排在保存 CLI 生成的二轮计划后、进入正式 `start` 前，接收 Java 已支持的两个精确表示。计划原字节直接传给 CLI。未知、缺失或非字符串的表示终止本次编排，既不进入二轮入队，也不进入空答补读。其余计划认证继续由正式 CLI 承担。旧、新两份真实计划和错误格式覆盖普通 Python 与 `-O` 两种运行方式，各通过 5 项零业务调用检查。 [一键入口](../../.workspace/activity-process-real-continuation/from-zero-acceptance-plan-formats-sol/run.sh) · [计划接线](../../.workspace/activity-process-real-continuation/from-zero-acceptance-plan-formats-sol/fresh-business-rerun.py#L46) · [普通回归](../../.workspace/warehouse-oneclick-regression-20261209.pZTTo5/zero-dispatch-regression.log) · [优化模式回归](../../.workspace/warehouse-oneclick-regression-20261209.pZTTo5/zero-dispatch-optimized.log)

新目录的正式验收于 2026-12-09 13:26 至 15:30 以一条命令完成，历时 **2 小时 3 分 54 秒**。固定同一具名 Java 17 构建，全程使用本次重新冻结、采集并整理的材料。从二轮计划生成、入队到执行、累计发布均由原命令完成，退出码为 `0`。首轮为 40 次局部识别、16 次关系阅读、17 次计算阅读、3 次业务绑定。二轮为 76 次首读和 76 次盲核对，共 **228 次新调用**，全部为 6.1 Terra／xhigh／Fast，均已结算。正式回执为 `COMPLETE`，五项产物各经独立 JVM 读回，账本增量为 0。 [一键阶段日志](../../.workspace/warehouse-oneclick-regression-20261209.pZTTo5/launcher.log) · [退出码](../../.workspace/warehouse-oneclick-regression-20261209.pZTTo5/launcher.exit) · [技术产物](../../.workspace/ontology-warehouse-oneclick-20261209T052616Z/technical-runs.json) · [完整正式回执](../../.workspace/ontology-warehouse-oneclick-20261209T052616Z/ontology-release.json)

最终 JSON 保存 1,190 条模型记录，二轮意见均为 `NOT_APPLIED`，业务准入为 `WITHHELD`。本次待入库用途恢复「待入库单据 → 单据明细 → 商品」，「明细按仓库筛选」的实际起点也与原文一致。另一个库存流水用途的商品关系仍缺目标实体，已单列为未决。固定模板的内外层非数据字节与旧件一致，页面数据逐值对应正式目录。9,777 个受保护文件的前后摘要一致，覆盖旧运行及失败日志、旧脚本、生产 Java、HTML 资源和默认构建声明。 [正式 JSON](../../.workspace/ontology-warehouse-oneclick-20261209T052616Z/exports/ontology.json) · [正式 HTML](../../.workspace/ontology-warehouse-oneclick-20261209T052616Z/exports/ontology.html) · [库存问题核对](../../.workspace/ontology-warehouse-oneclick-20261209T052616Z/inventory-recognition-review.md) · [模板回执](../../.workspace/ontology-warehouse-oneclick-20261209T052616Z/template-readback-verification.json) · [保护范围与摘要](../../.workspace/warehouse-oneclick-regression-20261209.pZTTo5/protected-after.json)

## 正式 CLI 重开方式

从项目根目录运行。验收固定具名 Java 17 构建，按 `--object-ref` 传 U180 或当前库存计算的完整原编号。已有默认构建可继续服务原商品入口。

```bash
proof="$PWD/.workspace/section17-20261129/u180-warehouse-signoff/acceptance-20261207"
config="$PWD/.workspace/ontology-source-to-final-unattended-20261129T021253Z/second-reading.json"
export SOURCE_ANALYSIS_JAVA_HOME=/Library/Java/JavaVirtualMachines/openjdk-17.jdk/Contents/Home
export SOURCE_ANALYSIS_FRONTEND_NODE=/usr/local/bin/node ONTOLOGY_CODEX_HOME="$HOME/.codex"
export JAVA_TOOL_OPTIONS="-Xmx4g -Djava.io.tmpdir=$proof/java-tmp"
export SOURCE_ANALYSIS_RUNTIME_DECLARATION="$PWD/target/ontology-runtime/source-analysis-warehouse-shared-source.properties"
export SOURCE_ANALYSIS_EXPECTED_RUNTIME_SHA256=c5a8650c3e35118fbfe81d51d7707f6903e67787c2222b57e18f29612b48c3fe
bin/source-analysis --config "$config" inspect \
  --run analysis-run:9ade5a6bf1fd05cb2fb6e2b1ec8f642acde9c5a21e5683f2e96cf430332f50c9 --format json \
  --object-group-review "$proof/approved-warehouse.json" \
  --object-group-review-sha256 "$(cat "$proof/approved-warehouse.sha256")" \
  --object-ref native-record:a21c59b428aac30b0736c919b8d9ce14594282a1bd7515ad91b4816ea9bc3f07
```

计算记录的完整原编号为 `native-record:2893bb4ef214320e88d58acd8b094a72eb0456d10bd9e13154f38cc3ce414845`。 [具名正式构建](../../target/ontology-runtime/source-analysis-warehouse-shared-source.properties) · [批准声明](../../.workspace/section17-20261129/u180-warehouse-signoff/acceptance-20261207/approved-warehouse.json)

商品和仓库分别使用自己的批准声明。本批只验证这一对仓库，既有商品决定与其他仓库各自保持。 [完整生产设计](../modules/evidence-ontology/second-reading-precise-identification-design.md#179-两条原关系的共同物理出处) · [专题双向审计](../reviews/warehouse-shared-source-bidirectional-audit.md)
