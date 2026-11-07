# Prepared-source typed reader

状态：定向直接测试 GREEN（`PreparedSourcePublicationTest#preparedSourceTextViewDoesNotExposeExcludedEntryEvenWhenItRetainsBlobReference`，1/1）。

`PreparedVerifiedSourceTextReader` 只通过 `SourcePreparationReader` 的严格 v3 重开读取
`READY` 或 `READY_WITH_EXCLUSIONS` 的来源。它只打开 `VERIFIED_TEXT` 的冻结 blob；带有
历史 blob 引用的 `EXCLUDED_BY_USER` 条目绝不进入 `VerifiedSourceTextSet`。目录来源不伪造
Git mode，文档 media type 固定为 `text/plain; charset=UTF-8`。

为使该投影不猜测路径或 artifact 身份，`SavedSourcePreparation` 带有不可空的
`PreparedSourcePublicationFacts`：发布器从实际安装的 Step payload descriptors 与私有
controls 构造，重开器从严格验证后的 payload descriptors、receipt 与私有事实构造。它不增加
公开载荷或 request-v3/output-v7 wire。
