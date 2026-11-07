# 本体收尾：当前纠正 CLI 工作单

父计划：[evidence-ontology-current-thin-production-implementation](../docs/plans/evidence-ontology-current-thin-production-implementation.md)；合同：[production-closeout-design 第六节](../docs/modules/evidence-ontology/production-closeout-design.md#六当前纠正cli本次结果与继承状态分开)。

`OntologyCurrentPatchAcceptance.precheckDeclaration` 使用正式 metadata 解码器、独立作者及计划声明中的候选／前像摘要做纯声明早检，不构造 Candidate 或 Decision。完整 `verify` 复用声明解析，仍检查真实候选、policy、收据和路径权限。Runtime 在分配 run 及打开大材料前检查声明和 acceptance 文件 SHA，并在重准备时重做早检；跨包只通过 `OntologyCurrentRecordCorrection` 的窄转发，不授采用权。

v29 的 start、execute 和显式绑定 plan 的 inspect 使用 v3 摘要；普通 inspect 保留 v1，v16/v28 保留 v2。成功摘要选读正式 v25 日志并核验保存绑定，失败摘要使用 run 和原计划 SHA 绑定的私有控制收据，不传播异常消息或伪造模型启动。父 output 不可读取时继承状态留空；非 FAILED 终态若存在控制收据、或收据 run／计划 SHA 不符时拒绝。失败 execute 返回 2，成功读取失败状态的 inspect 返回 0。

隔离正式产物的八项 CLI 摘要／终态控制和七项接受声明直接测试通过；早期 13 项结果见 `W/cli-green-01.log`，其中 `W=.workspace/ontology-parent-closeout-implementation-20261102`。正式产物还独立读取既有 v25 并验证显式 plan 的 v3 inspect。此证据覆盖限定实现和已有出版物的读取，没有新建业务纠正运行或验证真实模型语义；未进行业务模型调用、395 派发或源码重分析。最终整体验收状态由父计划汇总。
