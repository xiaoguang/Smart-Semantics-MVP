# 独立前端技术阶段设计进度

状态：本轮文档完成并已与主合同整合；未运行客户 Maven/JDT/前端helper、数据库、模型或测试，未改生产代码。实现尚未开始。

- 范围：`docs/modules/technical-analysis/frontend-http-discovery.md` 明确新 R1 前端无后端入口、`frontend-http-index-v2` 无 `ENTRY_LINK`，以及 R4 按入口匹配、单入口 JSON 和全仓请求覆盖；`docs/supplements/vue-to-sql-walkthrough.md` 以采购订单关联请购单查询区分人工原文走读、旧同运行、历史已生成的技术 R0/R1/R2/R3 与新目标 R1/R2/R3/R4。
- 核对：旧固定技术 R0 `73d2c60e…`、R1 `a4f749d1…`、R2 `54915741…`、R3 `4291ab98…` 的本地保存文件；旧 R1 module 6 有 307 FILE、51 HTTP_REQUEST、51 ENTRY_LINK、68 SOURCE_UNIT。采购请求 `PurchaseOrderModal.vue:20386` 保存四个 PASSED、第五 NOT_PASSED，旧 ENTRY_LINK 为 MATCHED_UNIQUE，旧 R3 该请求 SELECTED。
- 差距：旧 R1 把后端匹配写在 frontend discoverer；旧 R3 Builder 依赖唯一链接且将最多 12 入口混成 packet。旧前端 SOURCE_UNIT 仅包含 mixin `loadData` 90–114 行，尚未单独选入 `getQueryParams` 115–143 行。新 matcher、v2 索引、每入口 JSON 及独立 CLI 尚未实施。
- 已与主合同统一：未知必需路由条件不判唯一；候选与确定requestUses分开；容量超限R4失败、不削减正文；摘要沿用receipt；DISABLED R1是合法且必须显式引用的上游。准确字段及存储规则由entry-evidence.md、cli-and-runtime.md拥有，本记录不另建合同。
- 约束：保存历史 run/产物身份，不重写已完成结果；同一 R0、有效排除、owner/receipt 必须严格核验。零业务 LLM。没有生成式产品内容。
