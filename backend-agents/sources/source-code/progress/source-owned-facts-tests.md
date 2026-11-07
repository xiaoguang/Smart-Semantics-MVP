# Source-owned facts RED tests

日期：2026-10-17

## 范围

- 已先读取 `docs/modules/evidence-ontology/source-owned-facts-experiment-20261017.md`。
- 复用 `.workspace/source-distinction-flow-20261017/test_flow_adapter.py` 的 `_standard_case()`、`_distinction_packet()`，并通过 `importlib` 读取旧 `flow_adapter.py` 及旧 scope/bindings 形状。
- 仅新增 `.workspace/source-owned-facts-20261017/test_owned_adapter.py`；未实现或修改 `owned_adapter.py`，未修改生产代码、旧夹具、Schema、历史原答或 HTML。

## 测试覆盖

共 12 个聚焦行为测试：

1. `prepare` 的无损、幂等、uses 顺序、scope 支持索引及共用 callee 场景。
2. 缺失/空正文不造 source fact，篡改 source fact 必须阻断。
3. 新 Schema、typed gaps/unknowns 及精确 `legacy_schema` 回退。
4. `validation_view` 的精确正文重建、索引保留和机械 gap 投影。
5. 合成事实地址映射及 `validate` 保存映射。
6. 前缀/追加尾事实引用同时可校验，且不自动标记 semantic review。
7. `UNRESOLVED` 对静态缺口、语义歧义与运行未知的区分。
8. `MODELED_SPECIFIC` 运行未知、GENERAL、错误 scope binding 和越界引用。
9. 原始 response 字符串、派生 view/map 的保存重开，以及输入/Schema/原答漂移阻断。
10. 双首轮新 response、四字段 validation、prior source facts 和映射后当前 source facts 的 pair 保真。
11. 非法首轮不能进入 pair。
12. prior 程序 source fact 的 amendment 必须返回 `PROGRAM_SOURCE_FACT_IMMUTABLE`。

## RED 状态

本轮没有运行测试。当前目标文件 `.workspace/source-owned-facts-20261017/owned_adapter.py` 不存在；测试会以显式 `AssertionError` 报告缺失目标/API，交由根执行 RED 后再交 Terra 实现。未调用网络、模型或客户程序。
