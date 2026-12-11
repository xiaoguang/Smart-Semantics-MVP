# 已签认对象共同查询的生产实施计划

本计划承接[二轮生产详细设计第 17.8 节](../modules/evidence-ontology/second-reading-precise-identification-design.md#178-生产同一对象只读查询合同)和[原实施第 17-C 项](second-reading-precise-identification-implementation.md#17-c先确认同一性再验收共同查询入口)。生产目标是在已有安装和查询流程中，以一份可追溯的决定重复查到同一主档入口。首批决定只有商品列表 U28 与进销存 U134。正式目录及两者各自的型号、条码、类别、单位和来源记录均沿原读取方式。

## 已实现的生产入口

| 接点 | 已实现职责 | 部署对应验收 |
| --- | --- | --- |
| `OntologyConfiguredRuntime` | `inspect` 校验决定文件和执行范围，通过原 Reader 重开目录。 | 随正式构建部署，复验默认配置下的查询。 |
| `OntologyReviewedComposition` | 用精确成员和对应关系派生入口。输出原定义、关系和来源。 | 回归两个原编号和同名反例，保持原参考地址。 |
| `SourceAnalysisCliCapabilities` | 宣告现行参数及只读行为。 | 随同构建核对，操作说明使用本节实例。 |
| `OntologyAllRecordsConfiguredRuntimeTest` | 校验成员顺序、错误依据、重复成员、定义摘要和两个同名对象入口。 | 重跑该定向用例，独立 JVM 复查正式目录。 |

**P0—P4 已完成。** 第 17-C 的命名正式构建现在是本工作区默认 Java 17 构建。默认声明摘要为 `09f3d999df82c56e21953033959146c26cd58190c35d94ce0b31760b125dd3b8`，上一版默认声明原字节保留并已成功启动回退查询。 [默认声明](../../target/source-analysis-runtime.properties) · [旧声明](../../target/source-analysis-rollback-before-section17-c.properties) · [切换及回退脚本](../../.workspace/section17-c-default-rollout-20261129/deploy.py)

兼容预检的旧 U338 聚焦计划和旧正式目录逐字节相同。清除构建覆盖后，两个原编号分别在新 JVM 查询，输出彼此及与命名构建的验收原件逐字节相同。三种错误声明退出 2。14 条仓库及两条同名明细各保留独立入口。2,244 份原件摘要一致，账本保持 232，HTML 摘要保持，Skill 查询说明已同步。 [部署验收回执](../../.workspace/section17-c-default-rollout-20261129/verification.json) · [定向测试](../../.workspace/section17-c-default-rollout-20261129/direct-test.log) · [Skill 操作说明](../../skills/source-analysis/references/ontology-analysis.md#query-a-confirmed-object-entry)

## 部署及验收顺序

| 步骤 | 具体操作 | 通过证据 |
| --- | --- | --- |
| P0 核实际决定和构建 | 核对声明、用户决定来源、目录摘要及两成员前像。核命名构建、应用 JAR、运行依赖及模板摘要。把当前默认声明留作回退原件。 | 用户批准固定在一份声明和一个摘要。模板、旧结果和原账本各有比对值。 |
| P1 兼容预检 | 正式 Java 17 下凭候选安装声明核 `capabilities`。用旧 U338 生成同一聚焦计划，从上一版正式运行查 `ONTOLOGY_CATALOG`。只跑第 17-C 的定向测试方法，重型 JVM 串行。 | 两份旧输出与保存原件逐字节一致。定向测试通过，原回退声明能启动 CLI。 |
| P2 切换工作区默认 | 复制已验收 JAR 的原字节到默认声明的同一正式目录。复用现有依赖和模板摘要核验。对已固定的旧默认做比对后原子切换，保留命名构建与旧声明。 | CLI 省略构建路径时选择新 JAR。若后续功能门失败，旧声明可原子恢复，失败回执保留。 |
| P3 新 JVM 回归 | 分别传 U28 和 U134 的原记录地址，比较共同入口、定义、关系端点和来源。再传同名明细替换声明、错误摘要和错运行。用正式原文件清单对照已读目录、原始回答、来源、账本及既有 HTML。 | 两份正常输出逐字节一致，148 个查询入口对应原 149 个对象，150 条原关系保留。相连 14 条业务关系和 1 条依据可查。错误命令退出 2 且无结果。14 条仓库及两条同名明细保持各自入口，账本增量为 0。 |
| P4 操作交付 | 同步 Skill 的查询说明，写清声明及其预期摘要来自具名批准。保存安装、兼容、双查询及回退回执，并链接第 17-C 项。 | 操作者可从原编号重开并定位来源。常规查询仍使用现有发布和原答路径。 |

下一批同一性候选按各自业务范围审阅，另取授权后使用同一只读查询入口。优先核库存分布中的两个主档引用，同时保留权限集合、出库和调入等独立角色。14 条仓库的确认人和证据差额沿[逐项清单](../reviews/duplicate-object-identity-review-20261129.md#14-条仓库逐项清单)。当前商品决定的摘要不能授权这些成员。

## 复验命令

```text
bin/source-analysis --config ABS_CONFIG inspect --run RUN --format json
  --object-group-review ABS_APPROVED_PRODUCT_REVIEW
  --object-group-review-sha256 APPROVED_REVIEW_SHA256
  --object-ref ORIGINAL_OBJECT_REF
```

复验特定构建时通过 `SOURCE_ANALYSIS_RUNTIME_DECLARATION` 传命名声明并用 `SOURCE_ANALYSIS_EXPECTED_RUNTIME_SHA256` 固定。哈希来自已核声明和批准原件。两次新 JVM 分别传两个原编号。将原始运行编号、配置和声明从正式回执传给调用，执行入口与证据模板保持通用。 [本批批准声明](../../.workspace/section17-c-common-object/approved-product.json) · [正式构建声明](../../target/ontology-runtime/source-analysis-section17-c-object-group.properties)
