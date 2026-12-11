# 仓库共同出处查询双向审计

2026-12-09，范围为 U180 与当前库存计算 `2893bb4e…` 两条已签认定义，从批准声明到正式查询及旧商品回归。工作树为 `codex/source-analysis-import`，基点 `23301a5`，以含本功能的当前工作树和 2026-12-07 的具名 Java 17 构建及保存原件为准。其它仓库只核对各自入口保留。本轮读代码、读原件和作只读复核，文档修订不改变原声明或已批准的验收标准。 [实验回执](../../.workspace/section17-20261129/u180-warehouse-signoff/shared-source-design-probe.json) · [实施计划](../plans/warehouse-shared-source-object-query.md) · [正式验收](../../.workspace/section17-20261129/u180-warehouse-signoff/acceptance-20261207/verification.json)

## 1. 代码到设计与已修正文档

- 正式入口 `inspect` 校验声明及实际 SHA，再开原运行的 `ONTOLOGY_CATALOG`，由 Reader 重建已发布产物核对。仅共同出处声明接收同一次常规原生重开的认证交接，再逐任务解析原关系和冻结引文。两个原关系仍按原端点进入查询，原持久化发布及准入状态沿旧合同。 [CLI 分派](../../src/main/java/org/sourceanalysis/app/adapter/cli/OntologyConfiguredRuntime.java#L882) · [Reader](../../src/main/java/org/sourceanalysis/app/runtime/OntologyArtifactReader.java#L2517) · [原交接](../../src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyNativeReadingHandoff.java#L108) · [输出](../../src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyReviewedComposition.java#L9887)
- 生产详细设计 §17.9 补齐实验前像、调用链、两条原关系及引用坐标、签认粒度、封闭输入、认证接线、输出和验收证据。§17.3 和 §17.8 澄清单声明选择与旧直接关系合同，保留早期离线多组试验的真实结论。签认的时点仅有日期，按现有字段编码，授权由操作者核原件。 [生产详细设计](../modules/evidence-ontology/second-reading-precise-identification-design.md#179-两条原关系的共同物理出处) · [签认精度](../../.workspace/section17-20261129/u180-warehouse-signoff/acceptance-20261207/approval-reference.json)
- Skill 操作参考原只列直接关系及单关系依据，已补共同出处声明、输出形状和具名构建选择。实施计划澄清两项测试各自合同、同号别名反例的任务范围及摘要漂移实际发生在声明。接受的适用范围、库存和权限规则仍可从每侧原答与正式目录独立回查，`scopeByMember` 属于验收报告。 [操作参考](../../skills/source-analysis/references/ontology-analysis.md#query-a-confirmed-object-entry) · [验收计划](../plans/warehouse-shared-source-object-query.md#p0p3-验收结果) · [规则对照程序](../../.workspace/section17-20261129/u180-warehouse-signoff/acceptance-20261207/validate.py#L125)

## 2. 设计反查代码矩阵

| 审计项 | 状态 | 触发、现状及影响 |
| --- | --- | --- |
| 当前声明与两条原关系的精确绑定 | **MATCHED** | 两成员绑定同一运行、目录 SHA 和各自起源。关系的终点必须等于各自声明成员，两个原起点不同，正式端点与原范围地址一致。实测交换两条原关系退出 2。具名声明验收覆盖本对主档定义。 [派生](../../src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyReviewedComposition.java#L9928) · [相关测试](../../src/test/java/org/sourceanalysis/app/artifact/OntologyAllRecordsConfiguredRuntimeTest.java#L191) |
| 共同物理出处与漂移拒绝 | **MATCHED**（列出的反例） | 各自任务的原引用和同一物理切片、连续唯一原句、原文件 UTF-16 坐标及摘要均验证。实测错指针和声明中的 `bodySha256` 漂移退出 2；装配测试还覆盖跨任务同号别名落到另一片段、未登记切片及重复引文。实际归档变更的重开见测试缺口。 [出处解析](../../src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyNativeReadingHandoff.java#L129) · [定向测试](../../src/test/java/org/sourceanalysis/app/artifact/OntologyAllRecordsConfiguredRuntimeTest.java#L194) |
| 只读输出和历史商品兼容 | **MATCHED** | 两原编号独立 JVM 返回同字节。149 个正式对象、150 条正式关系照原记录读取。当前声明索引为 148 入口，两条原关系仍在 10 条结果关系中，其余 12 条仓库各自保留。商品旧格式及结果逐字相同。 [输出](../../src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyReviewedComposition.java#L9897) · [正式验收](../../.workspace/section17-20261129/u180-warehouse-signoff/acceptance-20261207/verification.json) |
| 跨声明成员冲突 | **PARTIAL** | 早期多组离线试验能拒同一记录重复归组。现行 CLI 一次只验证一份声明内的两个成员，分别提交重叠声明时各自求值，无法提供全目录唯一归组保证。当前一对签认的目标照常实现。影响仅在需要统一汇总多份签认时出现。若以后明确要求统一视图，再先定冲突规则与独立反例。 [早期试验](../modules/evidence-ontology/second-reading-precise-identification-design.md#174-真实样本的零模型结果) · [现行选择](../../src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyReviewedComposition.java#L9865) |
| 构建选择和候选目录适用范围 | **REVIEW_NEEDED**（范围外） | 仓库合同已随具名构建验收，默认仍为商品构建。累计及续接 Reader 也不会交出此格式所需的同次原生认证对象，生产分支因此拒绝。当前目标均通过具名构建。若今后要默认启用，或扩至其他发布类型，分别确认用途，再验证对应入口、返回绑定和旧路径。 [启动选择](../../bin/source-analysis#L45) · [Reader 分派](../../src/main/java/org/sourceanalysis/app/adapter/cli/OntologyConfiguredRuntime.java#L7381) |

当前已批准的这对仓库共查未发现可复现的生产功能不匹配。判定为两条定义的共同入口及可追溯依据，权限和运行时数据仍沿客户系统原规则。`decision` 的字段与来源绑定可由程序核验，确认人权限须由操作者核签认原件。 [确认字段](../../src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyReviewedComposition.java#L9847) · [各自查询范围和权限](u180-current-stock-warehouse-signoff.md#签认后仍各自保留的内容)

## 3. 测试缺口

| 未单独正式验证 | 最小证据及预期 |
| --- | --- |
| 引文缺失、非连续和真正的归档字节变化 | 已有反例覆盖指针不存在、重复原句和**声明**摘要漂移。若补测试，先在定向夹具放入存在的引文槽，但使整句在登记片段中不存在，断言失败。再仅对隔离运行副本篡改归档字节，断言 Reader 拒绝且无分组 JSON，真实归档保持原样。 [连续引文检查](../../src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyNativeReadingHandoff.java#L149) · [真实反例清单](../../.workspace/section17-20261129/u180-warehouse-signoff/acceptance-20261207/verification.json) |
| 共同编号、缺省 `--object-ref`、组外原编号 | 代码分支明确，组外原编号有装配层断言，正式 CLI 只实跑了两个已签认原编号。需要扩充正式测试时，前两种应选中同一共同入口，组外原编号应只返回自身及原关系。 [查询分支](../../src/main/java/org/sourceanalysis/app/analysis/knowledge/OntologyReviewedComposition.java#L9887) · [组外夹具断言](../../src/test/java/org/sourceanalysis/app/artifact/OntologyAllRecordsConfiguredRuntimeTest.java#L217) |

## 4. 环境与证据边界

本轮重新以只读方式计算已保存的回执断言，复算冻结文件的 UTF-16 切片与 SHA、原答捕获与端点、两份查询 JSON、商品比较、六份 CLI 退出记录、2,244 份前后快照和具名及默认 Java 17 声明的 JAR 与依赖清单摘要，均与原回执相符。本轮还在临时目录重新计算现有 2,244 份原件的完整摘要清单，与 12 月 7 日验收后快照逐字节相同。原正式运行确实分别启动过独立 JVM。本轮没有重跑 JVM 或直接测试，也没有重放正式发布。没有执行客户系统数据库和租户拦截器。原回执的 `modelStartDelta=0` 及 HTML 摘要相符，本轮也没有发起业务模型调用或更改运行产物。 [原正式回执](../../.workspace/section17-20261129/u180-warehouse-signoff/acceptance-20261207/verification.json) · [正式构建日志](../../.workspace/section17-20261129/u180-warehouse-signoff/acceptance-20261207/java17-build.log) · [定向测试日志](../../.workspace/section17-20261129/u180-warehouse-signoff/acceptance-20261207/direct-tests.log)

## 5. 建议修复顺序

1. 当前按具名构建、已批准声明和正式 Reader 使用。这对仓库的实验到生产接线已有可追溯结果，当前范围无需额外生产修复。
2. 如需扩大验收，先补缺失引文和隔离归档漂移的最小反例，再补查询方式的真实 CLI 验证。通行条件为正例保持，坏例失败且原件守恒。
3. 仅在实际需求出现时讨论默认发布、其它 Reader 类型和多声明统一视图。按各自入口先定明确设计和隔离正反例。当前请求仅交付设计和审计。
