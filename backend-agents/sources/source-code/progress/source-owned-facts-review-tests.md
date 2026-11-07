# Source-owned facts review tests — 2026-10-17

身份：Luna/xhigh 测试作者；本轮只新增直接回归测试，不实现生产修复。

范围：新增 `.workspace/source-owned-facts-20261017/test_owned_review.py`，共 3 个测试；复用 `test_owned_adapter.py` 的 importlib、`_case`、`_pair_validation` 和 `_pair_response` helpers。覆盖：

1. 真实旧 `decisionFactIndices` 描述变体的新旧 Schema 往返与旧歧义消除。
2. 双侧 prior source bank 的 `bodyRef` 与 `useRef` 顺序篡改必须被 `validation_packet` 和 `validate` 拒绝。
3. 双侧 prior fact 的原始任务地址、owner 和 raw JSON Pointer 映射。

约束：未修改 `owned_adapter.py`、旧测试、adapter、prompt 或生产模块；未调用模型、网络或客户代码；按请求未运行测试。开始工作时工作区已有其他未提交改动，本轮未触碰。
