# T01：OntologyRefinementInput 行为测试

- 状态：测试已写，等待 root 串行跑 RED；本任务未运行测试、构建或业务模型。
- 范围：仅 `OntologyRefinementInputTest` 与 `src/test/resources/refinement-v1/` 的最小交接 fixture。

## 固定 API 建议

生产入口沿计划保留：

```java
OntologyRefinementInput readCanonical(
    OntologyUseCheckpoint first,
    List<OntologyUsePublishedOutcome> joint,
    ObjectNode sourceMap,
    Scope scope,
    Budget budget)

OntologyRefinementInput importPrivateV2(
    OntologyRefinementInput base,
    ImportReceipt receipt)
```

测试先要求两个小型 wire 适配，避免在测试里复制真实 store／checkpoint 装配：

```java
static OntologyRefinementInput readCanonicalWire(
    ObjectNode first, List<ObjectNode> joint, ObjectNode sourceMap,
    Scope scope, Budget budget)

static OntologyRefinementInput importPrivateV2Wire(
    OntologyRefinementInput base, ObjectNode receipt)
```

正式入口必须保持 typed 边界：`readCanonical` 只接受已由旧 Reader 验证的
`OntologyUseCheckpoint`，`importPrivateV2` 只接受冻结的 `ImportReceipt`。上面的两个
`*Wire` 仅是 T01 的已验证 typed 值到内部值的测试适配，不能让任意 `ObjectNode` 冒充正式
checkpoint，也不是通用导入平台。

`Scope` 至少保存 scope fingerprint 与准确 taskRef allowlist；`Budget` 至少保存 plan ID、最大启动数、最大并发和已用启动数。输入 `toJson()`／静态 `reopen(ObjectNode)` 用于保存后新进程等价性断言。

`sourceBasis` 是冻结源码身份，沿 private import 原样保留，不能写成来源枚举。来源种类使用
`inputOrigin`（输入级别）与每条记录的 `sourceKind`，本测试固定为
`CANONICAL_PUBLICATION`、`PRIVATE_EXPERIMENT_V2` 或导入后的 `MIXED`。

## 覆盖行为

1. canonical L 与 joint REFERENCE 多主体同时进入 `SourceRecord` 目录，保留 task/category/path/fingerprint、旧验证和两个主体。
2. `PRIVATE_EXPERIMENT_V2` 与 canonical 来源共存；复合 R
   `ontology-use-reference-0405624805b315a95005a7a4e52ec3408ec0912b6418ae288bdc89130b1a8b15`
   只投影其真实 `physicalReadingLineage.parts` 中的 `part-01`、`part-02`（原 R 共 5 个
   physical parts，fixture 显式记录总数与选择的两个 ID），并绑定各自 raw path、摘要 key
   和父答请求身份；`dependencyTaskRefs` 仍是 R 的前置依赖，不伪装成 part，也不新增两个
   LOCAL record，不生成 whole raw。
3. 坏 JSON 只进入 raw artifact 与诊断，不生成 typed record。
4. 导入 taskRef 越过冻结 scope 时拒绝。
5. `toJson()`→`reopen()` 保留旧验证与独立定义 payload，且多主体记录不丢。

## Fixture 来源

所有 fixture 都明确标记为 synthetic projection：它们只投影已核对字段，不声称是完整实物
formal checkpoint 或完整原答。`canonical-base.json` 与 `joint-multi-subject.json` 保留
冻结 sourceBasis 身份、准确 record key、来源和旧验证；`private-import-receipt.json` 依据实际
R 的 `physicalReadingLineage.parts`、`summary.selectedArtifacts`、`dependencyTaskRefs`、
`sourceMapPath`、`citationMapPath`、`referenceMapPath` 与 `readingScope` 形状裁剪。复合
REFERENCE 使用实际 `rawResponsePath.exists=false` 的报告形状，并把两个物理 part 的 raw
地址／摘要／父答身份单独保存；fixture 不复制全量原答或源码。

测试文件使用反射装载新类，使当前缺少生产类型时得到运行期 RED，而不是编译错误；root 需在 Terra 实现中保持上述方法名／参数合同或同步测试适配。

## 批量私有交接补充

现有单复合 receipt 的 `parts`／`composites` 语义保留；新增批量 receipt 只在同一
`ImportReceipt` 中增加 `items` 数组。item 的封闭种类为 `SINGLE_RESPONSE` 或
`COMPOSITE_REFERENCE`。普通 item 保存一个 normalized payload，并在同一 item 保存
`raw`、`actualRequest`、`normalizedResponse`、`schema`、`sourceMap` 及
`sourceIdentity`（路径、字节数和摘要来自 T00 冻结基线）；复合 item 只列逻辑 task 与
真实 `partIds`，物理 part 仍从原 receipt 的 `parts` 读取。测试继续调用现有
`importPrivateV2Wire(base, receipt)`，使一次导入同时得到两个普通候选和复合 R；不新增导入平台。

普通 item 的 `schema` 是同一 `actual-request.json` 的 `/schema` 指针，保留 request
容器身份；不把 `validation-continuous-quote-v1.json` 冒充输出 Schema。`raw`、
`actualRequest`、`normalizedResponse`、`schema`、`sourceMap` 均显式保留实际文件的
`exists` 与摘要。为验证 canonical/private 同 task 共存而加入的同 task 条目是
`SYNTHETIC_LOGICAL_ALIAS`，只验证来源不覆盖行为，不宣称其与 canonical 是真实一一身份匹配。

新增 RED 覆盖：一个真实 LOCAL 与一个真实 COMPUTATION 候选的 normalized payload、原答、
实际请求、Schema 和 source map 都可读，且不出现在 R 的 `rawParts`；另一个批量 item 与
canonical task 同 task 时，canonical 与 PRIVATE 两条来源记录都保留，source selection 不
隐式覆盖。候选 task 与 artifact 身份取自
`.workspace/ontology-two-layer-implementation-20261023/baseline/scope-and-reuse-receipt.json`；
fixture 仍是字段投影，不复制完整原答或源码。

scope 越界用例保留完整 `part-01`、`part-02`，同步把 root `logicalTaskRef`、composite
`taskRef` 和两份 part 的 `logicalTaskRef` 改成同一个 scope 外 task，确保命中真正的 scope
拒绝，而不是先因 selected part 不完整失败。

## T03 预算交接补充

预算测试继续放在本类，使用反射接入已有 `PrivateModelJobResultStore` 的最薄新接缝：

```java
ObjectNode reserveOntologyRefinementStart(
    String planId, String requestKey, int maxStarts, int maxConcurrency)
void finishOntologyRefinementStart(String planId, String requestKey)
ObjectNode ontologyRefinementBudget(String planId)
```

`planId` 固定跨 run/phase；每次 `requestKey` 是新的 64 位十六进制物理调用身份。四个
行为覆盖小上限与 400/401 边界、不同 run/phase 重开后的持久计数和 STARTED 重放拒绝、
并发上限 6 的释放后续用，以及两个独立 store 竞争最后一槽时恰好一个成功并拒绝
`maxStarts`/`maxConcurrency` 漂移。测试使用 `@TempDir` 和短 `CyclicBarrier`，不睡眠、
不启动模型；缺少类或方法会转成明确 AssertionError 的 RED。

## T01 多复合批量闭包补充

新增 `private-batch-multiple-composites.json` 只作为
`SYNTHETIC_MULTI_COMPOSITE_IMPORT_RECEIPT_PROJECTION`，不是完整 formal checkpoint 或完整
原答。它把同一冻结 `sourceBasis` 下的两个真实复合任务放进一次
`ontology-refinement-import-receipt-v2`：

- R1 保留现有 `ontology-use-reference-0405624805…` 的 `part-01`／`part-02`；
- R2 使用实际 `ontology-use-reference-3ccd25570804…` 的 `part-01`／`part-02` 物理元数据，
  包括真实 `logicalTaskRef`、raw/request/candidate 路径、字节数、摘要、parent-answer
  request 身份和调查 keys；R2 复合元数据来自其实际 report 的 request、composite
  response、validation、source-map、citation-map 和 reference-map。

两个复合任务的物理 part ID 都按实际保存为 `part-01`／`part-02`，归属由每个 part 的
`logicalTaskRef` 与各自 composite 的有序 `selectedPhysicalPartIds` 闭合；依赖
`dependencyTaskRefs` 只保留在其 composite，不被导出成 LOCAL `rawParts`。R2 的真实
`physicalPartCount` 为 3，本测试选择其中 2 个，且不伪造 whole raw。

v2 根只允许 `schemaVersion`、`inputOrigin`、`experimentVersion`、`scopeFingerprint`、
`sourceBasis`、`sourceScope`、`parts`、`composites`、`items` 及可选原答 artifact／fixture
标识；v1 根级 `logicalTaskRef`、part count／selection、dependency、part order 和组合
规则均不再放在 v2 根。每个 composite 自带自己的 part count、selection 和 dependencies。
测试还修改 `sourceBasis.snapshotId` 为另一冻结身份，要求一次导入直接拒绝，防止私有
来源覆盖 canonical 冻结源码身份。

本轮只做静态 fixture／断言核对；按委托约束未运行测试、构建或模型调用。

## T01 associations category 闭包

`private-batch-multiple-composites.json` 的 R1 composite item 现在保留一个真实 GENERAL_LINK
投影：`normalizedPayload.linkResults[general-link-11658…]/associations/0`。其
`recordDirectory` 使用完全相同的 JSON Pointer，`category=associations`，并以 composite
实际 `selectedArtifacts.candidate` 的 path、bytes、sha256、exists 元数据作为
`normalizedResponse`。测试要求一次 private import 生成该 record key，response fingerprint
保留，且 `reopen` 后仍可读；fixture 仍标为 synthetic projection，不复制完整 candidate。

该新 refinement 目录 category 不扩展旧 `OntologyRecordRef.CATEGORIES`；测试同时要求旧的
`new OntologyRecordRef(..., "associations", ...)` 继续拒绝，避免改变旧 wire 语义。

`.workspace/ontology-two-layer-implementation-20261023/verification/ValidateActualImportReceipt.java`
是极薄诊断入口：读取给定 receipt，调用 `new OntologyRefinementInput.ImportReceipt`，只输出
items/composites/parts 数量与 success；可选 report 参数仅记录失败根因和简要计数，不代表正式
CLI 已通过。

## T01 recordDirectory 闭包补充

新增 `private-record-directory-item.json` 只投影已核对的真实 LOCAL 任务
`ontology-use-local-305dbffc8c243ef1ed68fedda889fb50a4f8588de19fd19c4f626ab401d31384`：
它的旧 `report/tasks/<taskRef>.json` 中确有 `records[].ref` 的两个 `entities` 和一个
`relations`，三条路径也确实存在于该任务保存的 normalized candidate。fixture 只复制这三
个实际对象和必要 artifact 身份，仍标为 synthetic projection，不声称是完整 formal
checkpoint 或完整原答。

测试约定普通 `SINGLE_RESPONSE` item 的最小扩展为：

```json
{
  "recordDirectory": [
    {"taskRef": "...", "category": "entities", "path": "/ontology/entities/0"},
    {"taskRef": "...", "category": "entities", "path": "/ontology/entities/999"}
  ],
  "legacyValidation": {
    "validationPath": ".../validation-continuous-quote-v1.json",
    "validationSha256": "...",
    "admissionState": "WITHHELD",
    "validReferenceCatalog": []
  }
}
```

`recordDirectory` 的合法项只在其 JSON Pointer 能解析到 normalized payload 的实际对象时
转成 `recordKeys`，每项补上同一 `normalizedResponse.sha256`；坏路径只产生 item 局部
diagnostic（本测试要求保存在 private metadata 的 `recordDirectoryDiagnostics`），不能伪造
key 或使有效兄弟消失。`legacyValidation` 与已有 `validation` artifact 路径／摘要必须随
candidate 保留。复合 item 也携带空的 `recordDirectory`，以证明该可选字段对
`COMPOSITE_REFERENCE` 不改变其真实 physical parts 语义。

为修复独立 Material fixture 的物理不一致，`material-quotes.json` 中 `S-quote-second` 的
`sourceStartOffsetUtf16` 与 projection 均为 15，两个 `sourceLocators.range.lengthUtf16`
均为 31；期望物理偏移保持 9、25。另有独立非零起点 fixture 断言投影 1 映射物理 101。
此为 fixture 修正，不放宽生产定位校验。

本轮仍只做静态测试／fixture／进度修改，未运行测试、构建或业务模型。
