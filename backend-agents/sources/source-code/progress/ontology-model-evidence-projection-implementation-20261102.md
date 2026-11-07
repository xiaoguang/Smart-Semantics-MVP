# 本体模型证据投影：实施工作单

父计划：[evidence-ontology-current-thin-production-implementation](../docs/plans/evidence-ontology-current-thin-production-implementation.md)；合同：[production-closeout-design 第五节](../docs/modules/evidence-ontology/production-closeout-design.md#五第一层出站减噪改表示不改识别职责)。

纯 `OntologyModelEvidenceProjection` 只处理已观测且形状闭合的 `PARTIAL_NAVIGATION`／`PARTIAL_INDEX`，按真实 sourceUnits 和 uses 缩减机械引用；未知、复杂或无法证明的情况保持原样。返回独立输入和逐项私有回执，记录原／新摘要、位置、字节及移出理由；回执不包含自身摘要或最终 fingerprint。业务原文、来源、用途、真实前置和原始 recipe 不改变。

标准 scoped 新 start 冻结 v30 和明确 ruleVersion；旧 v12 普通 use／refinement 重准备及 v16 affected 保持原表示。三个 scoped Factory 入口在原材料门之后投影，私有回执与实际输入进入既有指纹。配置消费者向第一层及第二层 Publisher、Reader 和执行器传入同一有限认证能力；从持久 run、checkpoint、冻结引用、scope 和已保存 prepared outcome 核对绑定，并按 manifest 原 gap 与已选 unit/use 重算回执。旧 Reader 没有认证能力时拒绝新回执；回调实例内的并发安全缓存只复用已核冻结元数据，不建立全局缓存。已有无 prepared 的 blocked 状态保持原合同。

定向验证使用 `W=.workspace/ontology-parent-closeout-implementation-20261102`：

- `W/projection-green-final.log`：七项纯投影测试通过。四份实际保存输入的净减少为 LOCAL 671、REFERENCE 536、COMPUTATION 1150、BUSINESS_BINDING 217 UTF-8 字节，非 gap 字段逐值一致。
- `W/configured-projection-run-05.log`：四 kind Factory、两项 v30 冻结元数据闭合及 LOCAL 正式 CLI 保存／新 JVM 独立重开通过。
- `W/configured-projection-run-07.log`：mixed、COMPUTATION、REFERENCE 三项配置级用例及第二层认证重开 3/3 通过。脚本化测试 Provider 不代表真实模型语义验证。
- 原合同及 Reader／Publisher 直接回归 28/28 通过；主代理串行完成正式编译与验证。未调用业务模型、未派发 395、未重跑源码分析。

本工作单记录有限正式链路，不将输入字节减少当作语义效果；最终整体验收状态由父计划汇总。
